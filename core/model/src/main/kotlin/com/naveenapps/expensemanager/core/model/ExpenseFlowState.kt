package com.naveenapps.expensemanager.core.model

import androidx.compose.runtime.Stable

@Stable
data class ExpenseFlowState(
    val income: String = "",
    val expense: String = "",
    val balance: String = "",
    val trendText: String = "—",
    /** -1 = negative, 0 = zero, 1 = positive. */
    val balanceSign: Int = 0,
)
