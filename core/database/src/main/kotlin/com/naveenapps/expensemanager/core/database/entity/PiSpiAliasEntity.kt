package com.naveenapps.expensemanager.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pi_spi_alias",
    indices = [Index(value = ["institution_id"])],
)
data class PiSpiAliasEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "institution_id") val institutionId: String,
    @ColumnInfo(name = "institution_name") val institutionName: String,
    @ColumnInfo(name = "institution_category") val institutionCategory: String,
    @ColumnInfo(name = "phone") val phone: String,
    @ColumnInfo(name = "shid") val shid: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_primary", defaultValue = "0") val isPrimary: Boolean = false,
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0,
)
