package com.jarvis.family.ui.commands

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.data.database.DefaultSeed
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.CommandRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CommandsViewModel(application: Application) : AndroidViewModel(application) {
    val repo = AppContainer.get(application).repository
    val rules = repo.commandRules
    val profiles = repo.profiles
    private val _status = MutableStateFlow("")
    val status = _status.asStateFlow()

    fun saveRule(rule: CommandRule) = viewModelScope.launch {
        repo.upsertCommandRule(rule)
        _status.value = "Saved ${rule.displayName}. Authorization enforced immediately."
    }

    fun resetDefaults() = viewModelScope.launch {
        val owner = repo.getOwner()
        DefaultSeed.defaultCommands(owner?.id ?: 1L).forEach { repo.upsertCommandRule(it.toDomain()) }
        _status.value = "Default command permissions restored."
    }
}
