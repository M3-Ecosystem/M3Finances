package com.naveenapps.expensemanager.feature.installmentplan.create

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class InstallmentPaymentAdvisorTest {
    private val today = Date(1_800_000_000_000L)

    @Test
    fun `refunds are excluded from payment rhythm`() {
        val history = listOf(
            InstallmentPaymentSample(100.0, Date(today.time - 14L * DAY), false),
            InstallmentPaymentSample(100.0, Date(today.time - 7L * DAY), false),
            InstallmentPaymentSample(900.0, Date(today.time - 3L * DAY), true),
        )

        val result = InstallmentPaymentAdvisor.calculate(
            targetAmount = 1_000.0,
            netPaidAmount = 200.0,
            deadline = null,
            history = history,
            today = today,
        )

        assertNotNull(result.usual)
        assertEquals(100.0, result.usual!!.weeklyAmount, 0.001)
        assertNull(result.deadline)
        assertNull(result.accelerated)
    }

    @Test
    fun `deadline and accelerated scenarios are calculated separately`() {
        val deadline = Date(today.time + 90L * DAY)
        val result = InstallmentPaymentAdvisor.calculate(
            targetAmount = 1_000.0,
            netPaidAmount = 400.0,
            deadline = deadline,
            history = emptyList(),
            today = today,
        )

        assertNull(result.usual)
        assertNotNull(result.deadline)
        assertNotNull(result.accelerated)
        assertEquals(600.0 / 90.0 * 7.0, result.deadline!!.weeklyAmount, 0.01)
        assertEquals(600.0 / 60.0 * 7.0, result.accelerated!!.weeklyAmount, 0.01)
    }

    @Test
    fun `short deadline uses a realistic accelerated target`() {
        val deadline = Date(today.time + 10L * DAY)
        val result = InstallmentPaymentAdvisor.calculate(
            targetAmount = 500.0,
            netPaidAmount = 100.0,
            deadline = deadline,
            history = emptyList(),
            today = today,
        )

        assertNotNull(result.deadline)
        assertNotNull(result.accelerated)
        assertEquals(result.deadline!!.weeklyAmount * 1.25, result.accelerated!!.weeklyAmount, 0.01)
    }

    @Test
    fun `completed target has no recommendations`() {
        val result = InstallmentPaymentAdvisor.calculate(
            targetAmount = 500.0,
            netPaidAmount = 500.0,
            deadline = Date(today.time + 10L * DAY),
            history = emptyList(),
            today = today,
        )

        assertNull(result.usual)
        assertNull(result.deadline)
        assertNull(result.accelerated)
    }

    private companion object {
        const val DAY = 86_400_000L
    }
}
