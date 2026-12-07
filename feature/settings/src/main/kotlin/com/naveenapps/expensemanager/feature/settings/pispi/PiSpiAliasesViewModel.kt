package com.naveenapps.expensemanager.feature.settings.pispi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naveenapps.expensemanager.core.model.PiSpiAlias
import com.naveenapps.expensemanager.core.repository.PiSpiAliasRepository
import com.naveenapps.expensemanager.core.navigation.AppComposeNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PiSpiAliasesState(
    val aliases: List<PiSpiAlias> = emptyList(),
    val isLoading: Boolean = true,
)

class PiSpiAliasesViewModel(
    private val repository: PiSpiAliasRepository,
    private val appComposeNavigator: AppComposeNavigator,
) : ViewModel() {
    private val _state = MutableStateFlow(PiSpiAliasesState())
    val state = _state.asStateFlow()

    init {
        repository.observeAliases().onEach { aliases ->
            _state.update { it.copy(aliases = aliases, isLoading = false) }
        }.launchIn(viewModelScope)
    }

    fun close() = appComposeNavigator.popBackStack()

    fun save(
        id: String?,
        displayName: String,
        institutionId: String,
        institutionName: String,
        institutionCategory: String,
        phone: String,
        shid: String,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = id?.let { key -> _state.value.aliases.firstOrNull { it.id == key } }
            repository.saveAlias(
                PiSpiAlias(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    displayName = displayName.trim(),
                    institutionId = institutionId,
                    institutionName = institutionName,
                    institutionCategory = institutionCategory,
                    phone = phone.trim(),
                    shid = shid.trim(),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    sortOrder = existing?.sortOrder ?: ((_state.value.aliases.maxOfOrNull { it.sortOrder } ?: -1) + 1),
                )
            )
        }
    }

    fun setPrimary(id: String) {
        viewModelScope.launch { repository.setPrimaryAlias(id) }
    }

    fun setAliasOrder(ids: List<String>) {
        viewModelScope.launch { repository.setAliasOrder(ids) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteAlias(id) }
    }
}
