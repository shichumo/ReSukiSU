package org.bakasu.bakasu.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bakasu.bakasu.data.kpm.KpmRepository
import org.bakasu.bakasu.domain.model.KpmCommandResult
import org.bakasu.bakasu.domain.model.KpmStatus

data class KpmUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isBusy: Boolean = false,
    val available: Boolean = false,
    val status: KpmStatus = KpmStatus(),
    val errorMessage: String? = null,
    val runTarget: String? = null,
    val runOutput: String? = null,
    val isRunning: Boolean = false,
)

sealed interface KpmUiEvent {
    object LoadSuccess : KpmUiEvent
    object LoadFailed : KpmUiEvent
    object UnloadSuccess : KpmUiEvent
    object UnloadFailed : KpmUiEvent
}

class KpmViewModel(private val repository: KpmRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(KpmUiState())
    val uiState: StateFlow<KpmUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<KpmUiEvent>()
    val events: SharedFlow<KpmUiEvent> = _events.asSharedFlow()

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        if (_uiState.value.isBusy || _uiState.value.isRefreshing) return
        _uiState.update {
            it.copy(isLoading = initial, isRefreshing = !initial)
        }
        viewModelScope.launch {
            repository.getStatus().onSuccess { status ->
                _uiState.update {
                    it.copy(
                        status = status,
                        available = true,
                        errorMessage = null,
                        isLoading = false,
                        isRefreshing = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        available = false,
                        errorMessage = error.message.orEmpty(),
                        isLoading = false,
                        isRefreshing = false,
                    )
                }
            }
        }
    }

    fun loadFromUri(uri: Uri) {
        runBusyOperation(KpmUiEvent.LoadSuccess, KpmUiEvent.LoadFailed) {
            repository.loadFromUri(uri)
        }
    }

    fun unload(name: String) {
        runBusyOperation(KpmUiEvent.UnloadSuccess, KpmUiEvent.UnloadFailed) {
            repository.unload(name)
        }
    }

    private fun runBusyOperation(
        success: KpmUiEvent,
        failure: KpmUiEvent,
        operation: suspend () -> KpmCommandResult,
    ) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = runCatching { operation() }.getOrElse {
                KpmCommandResult(false, "", it.message.orEmpty())
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = if (result.success) it.errorMessage else result.errorMessage.ifBlank { null },
                )
            }
            _events.emit(if (result.success) success else failure)
            if (result.success) refresh()
        }
    }

    fun openRunDialog(name: String) {
        _uiState.update { it.copy(runTarget = name, runOutput = null, isRunning = false) }
    }

    fun closeRunDialog() {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(runTarget = null, runOutput = null) }
    }

    fun runModule(args: String) {
        val target = _uiState.value.runTarget ?: return
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(isRunning = true, runOutput = null) }
        viewModelScope.launch {
            val result = runCatching { repository.run(target, args) }.getOrElse {
                KpmCommandResult(false, "", it.message.orEmpty())
            }
            val output = if (result.success) {
                result.stdout.ifBlank { result.stderr }
            } else {
                result.errorMessage
            }
            _uiState.update { it.copy(isRunning = false, runOutput = output) }
        }
    }
}
