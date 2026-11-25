package com.naveenapps.expensemanager.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.naveenapps.expensemanager.core.database.entity.PiSpiAliasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PiSpiAliasDao {
    @Query("SELECT * FROM pi_spi_alias ORDER BY is_primary DESC, display_name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PiSpiAliasEntity>>

    @Query("SELECT * FROM pi_spi_alias ORDER BY is_primary DESC, display_name COLLATE NOCASE ASC")
    suspend fun getAll(): List<PiSpiAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alias: PiSpiAliasEntity)

    @Query("UPDATE pi_spi_alias SET is_primary = 0")
    suspend fun clearPrimary()

    @Query("UPDATE pi_spi_alias SET is_primary = 1, updated_at = :updatedAt WHERE id = :id")
    suspend fun markPrimary(id: String, updatedAt: Long)

    @Transaction
    suspend fun setPrimary(id: String, updatedAt: Long) {
        clearPrimary()
        markPrimary(id, updatedAt)
    }

    @Query("DELETE FROM pi_spi_alias WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pi_spi_alias")
    suspend fun deleteAll()
}
