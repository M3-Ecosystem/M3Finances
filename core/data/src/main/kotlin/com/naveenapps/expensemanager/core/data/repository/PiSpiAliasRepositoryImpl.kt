package com.naveenapps.expensemanager.core.data.repository

import com.naveenapps.expensemanager.core.database.dao.PiSpiAliasDao
import com.naveenapps.expensemanager.core.database.entity.PiSpiAliasEntity
import com.naveenapps.expensemanager.core.model.PiSpiAlias
import com.naveenapps.expensemanager.core.repository.PiSpiAliasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PiSpiAliasRepositoryImpl(
    private val dao: PiSpiAliasDao,
) : PiSpiAliasRepository {
    override fun observeAliases(): Flow<List<PiSpiAlias>> =
        dao.observeAll().map { rows -> rows.map(PiSpiAliasEntity::toModel) }

    override suspend fun getAliases(): List<PiSpiAlias> =
        dao.getAll().map(PiSpiAliasEntity::toModel)

    override suspend fun saveAlias(alias: PiSpiAlias) {
        dao.upsert(alias.toEntity())
    }

    override suspend fun setPrimaryAlias(id: String) {
        dao.setPrimary(id, System.currentTimeMillis())
    }

    override suspend fun setAliasOrder(ids: List<String>) {
        dao.updateOrder(ids)
    }

    override suspend fun deleteAlias(id: String) {
        dao.deleteById(id)
    }
}

private fun PiSpiAliasEntity.toModel() = PiSpiAlias(
    id = id,
    displayName = displayName,
    institutionId = institutionId,
    institutionName = institutionName,
    institutionCategory = institutionCategory,
    phone = phone,
    shid = shid,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPrimary = isPrimary,
    sortOrder = sortOrder,
)

private fun PiSpiAlias.toEntity() = PiSpiAliasEntity(
    id = id,
    displayName = displayName,
    institutionId = institutionId,
    institutionName = institutionName,
    institutionCategory = institutionCategory,
    phone = phone,
    shid = shid,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPrimary = isPrimary,
    sortOrder = sortOrder,
)
