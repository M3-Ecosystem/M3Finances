package com.naveenapps.expensemanager.core.model

data class PiSpiAlias(
    val id: String,
    val displayName: String,
    val institutionId: String,
    val institutionName: String,
    val institutionCategory: String,
    val phone: String,
    val shid: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPrimary: Boolean = false,
    val sortOrder: Int = 0,
)
