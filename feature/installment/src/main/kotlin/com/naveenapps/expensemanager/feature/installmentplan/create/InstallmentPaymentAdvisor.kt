package com.naveenapps.expensemanager.feature.installmentplan.create

import java.util.Date
import kotlin.math.ceil
import kotlin.math.max

internal data class InstallmentPaymentSample(
    val amount: Double,
    val date: Date,
    val isRefund: Boolean,
)

internal data class InstallmentAdvice(
    val weeklyAmount: Double,
    val estimatedCompletionDate: Date,
    val explanation: AdviceExplanation,
)

internal data class InstallmentAdviceSet(
    val usual: InstallmentAdvice?,
    val deadline: InstallmentAdvice?,
    val accelerated: InstallmentAdvice?,
)

enum class AdviceExplanation {
    BASED_ON_HISTORY,
    LIMITED_HISTORY,
    REQUIRED_FOR_DEADLINE,
    ACCELERATED_TARGET,
}

internal object InstallmentPaymentAdvisor {
    private const val DAYS_IN_WEEK = 7.0
    private const val EARLY_FINISH_DAYS = 30L
    private const val MAX_HISTORY_ITEMS = 8

    fun calculate(
        targetAmount: Double,
        netPaidAmount: Double,
        deadline: Date?,
        history: List<InstallmentPaymentSample>,
        today: Date = Date(),
    ): InstallmentAdviceSet {
        val remaining = (targetAmount - netPaidAmount).coerceAtLeast(0.0)
        if (remaining <= 0.0) return InstallmentAdviceSet(null, null, null)

        val positivePayments = history
            .asSequence()
            .filter { !it.isRefund && it.amount > 0.0 && !it.date.after(today) }
            .sortedByDescending { it.date.time }
            .take(MAX_HISTORY_ITEMS)
            .toList()

        val usual = estimateUsualPace(remaining, positivePayments, today)

        val daysToDeadline = deadline?.let {
            ceil((it.time - today.time).toDouble() / MILLIS_PER_DAY).toLong()
        }?.takeIf { it > 0L }

        val deadlineAdvice = daysToDeadline?.let { days ->
            val weekly = remaining / days * DAYS_IN_WEEK
            advice(weekly, days.toDouble() / DAYS_IN_WEEK, AdviceExplanation.REQUIRED_FOR_DEADLINE, today)
        }

        val accelerated = if (deadline != null) {
            val acceleratedWeekly = if (daysToDeadline == null) {
                remaining / 30.0 * DAYS_IN_WEEK
            } else if (daysToDeadline > EARLY_FINISH_DAYS) {
                remaining / (daysToDeadline - EARLY_FINISH_DAYS) * DAYS_IN_WEEK
            } else {
                // When a one-month head start is impossible, recommend a measurable
                // 25% increase over the deadline pace rather than an impossible target.
                (remaining / daysToDeadline * DAYS_IN_WEEK) * 1.25
            }
            val acceleratedWeeks = remaining / acceleratedWeekly
            advice(
                acceleratedWeekly,
                acceleratedWeeks,
                AdviceExplanation.ACCELERATED_TARGET,
                today,
            )
        } else {
            null
        }

        return InstallmentAdviceSet(usual, deadlineAdvice, accelerated)
    }

    private fun estimateUsualPace(
        remaining: Double,
        payments: List<InstallmentPaymentSample>,
        today: Date,
    ): InstallmentAdvice? {
        if (payments.isEmpty()) return null

        val chronological = payments.sortedBy { it.date.time }
        val medianAmount = median(chronological.map { it.amount })
        val intervals = chronological.zipWithNext { a, b ->
            ((b.date.time - a.date.time).toDouble() / MILLIS_PER_DAY).coerceAtLeast(1.0)
        }
        val typicalInterval = if (intervals.isEmpty()) 30.0 else median(intervals)
        val weeklyAmount = medianAmount / typicalInterval * DAYS_IN_WEEK
        if (!weeklyAmount.isFinite() || weeklyAmount <= 0.0) return null

        val elapsedDays = ((today.time - chronological.first().date.time).toDouble() / MILLIS_PER_DAY)
            .coerceAtLeast(1.0)
        val recentWindowStart = chronological.last().date.time
        val daysSinceLast = ((today.time - recentWindowStart).toDouble() / MILLIS_PER_DAY)
            .coerceAtLeast(0.0)
        val explanation = if (chronological.size < 2 || daysSinceLast > typicalInterval * 2.0 || elapsedDays < 7.0) {
            AdviceExplanation.LIMITED_HISTORY
        } else {
            AdviceExplanation.BASED_ON_HISTORY
        }
        val weeks = remaining / weeklyAmount
        return advice(weeklyAmount, weeks, explanation, today)
    }

    private fun advice(
        weeklyAmount: Double,
        weeks: Double,
        explanation: AdviceExplanation,
        today: Date,
    ): InstallmentAdvice {
        val safeWeeks = max(weeks, 0.0)
        val completion = Date(today.time + (safeWeeks * 7.0 * MILLIS_PER_DAY).toLong())
        return InstallmentAdvice(weeklyAmount, completion, explanation)
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }

    private const val MILLIS_PER_DAY = 86_400_000.0
}
