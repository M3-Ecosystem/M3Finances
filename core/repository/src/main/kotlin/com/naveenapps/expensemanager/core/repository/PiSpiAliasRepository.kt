package com.naveenapps.expensemanager.core.repository

import com.naveenapps.expensemanager.core.model.PiSpiAlias
import kotlinx.coroutines.flow.Flow

interface PiSpiAliasRepository {
    fun observeAliases(): Flow<List<PiSpiAlias>>
    suspend fun getAliases(): List<PiSpiAlias>
    suspend fun saveAlias(alias: PiSpiAlias)
    suspend fun setPrimaryAlias(id: String)
    suspend fun setAliasOrder(ids: List<String>)
    suspend fun deleteAlias(id: String)
}
