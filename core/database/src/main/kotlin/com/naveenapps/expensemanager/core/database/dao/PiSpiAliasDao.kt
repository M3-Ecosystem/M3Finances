package com.naveenapps.expensemanager.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.naveenapps.expensemanager.core.database.entity.PiSpiAliasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PiSpiAliasDao {
    @Query("SELECT * FROM pi_spi_alias ORDER BY display_name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<PiSpiAliasEntity>>

    @Query("SELECT * FROM pi_spi_alias ORDER BY display_name COLLATE NOCASE ASC")
    suspend fun getAll(): List<PiSpiAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alias: PiSpiAliasEntity)

    @Query("DELETE FROM pi_spi_alias WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pi_spi_alias")
    suspend fun deleteAll()
}
