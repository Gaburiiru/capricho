package com.example.caprichoapp.feature.shared

import com.example.caprichoapp.core.platform.AppSounds
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.caprichoapp.core.invite.InviteLinks
import com.example.caprichoapp.domain.model.InvitePreview
import com.example.caprichoapp.domain.model.SharedGroup
import com.example.caprichoapp.domain.repository.SharedGroupRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SharedGroupsUiState {
    data object Loading : SharedGroupsUiState
    data class Error(val message: String) : SharedGroupsUiState
    data class Success(val groups: List<SharedGroup>, val myUserId: String) : SharedGroupsUiState
}

sealed interface SharedGroupsDialog {
    data object None : SharedGroupsDialog
    data object Create : SharedGroupsDialog
    data class Join(val initialCode: String = "") : SharedGroupsDialog
    data class ConfirmJoin(val code: String, val preview: InvitePreview) : SharedGroupsDialog
}

class SharedGroupsViewModel(
    private val repository: SharedGroupRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SharedGroupsUiState>(SharedGroupsUiState.Loading)
    val uiState: StateFlow<SharedGroupsUiState> = _uiState.asStateFlow()

    private val _dialog = MutableStateFlow<SharedGroupsDialog>(SharedGroupsDialog.None)
    val dialog: StateFlow<SharedGroupsDialog> = _dialog.asStateFlow()

    /** Hay un pedido en curso (crear, buscar código, unirse): los botones se deshabilitan. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Error del diálogo abierto. */
    private val _dialogError = MutableStateFlow<String?>(null)
    val dialogError: StateFlow<String?> = _dialogError.asStateFlow()

    /** Grupo a abrir (recién creado o al que se acaba de unir). */
    private val _openGroup = Channel<String>(Channel.BUFFERED)
    val openGroup: Flow<String> = _openGroup.receiveAsFlow()

    init {
        load()
    }

    /** [silent]: recarga sin pasar por "cargando" (al volver de un grupo). */
    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            val myId = repository.currentUserId()
            if (myId == null) {
                _uiState.value = SharedGroupsUiState.Error("No hay una sesión activa")
                return@launch
            }
            if (!silent || _uiState.value !is SharedGroupsUiState.Success) {
                _uiState.value = SharedGroupsUiState.Loading
            }
            repository.getGroups()
                .onSuccess { _uiState.value = SharedGroupsUiState.Success(it, myId) }
                .onFailure {
                    // Una actualización en segundo plano que falla no borra la lista que ya se ve
                    if (!silent || _uiState.value !is SharedGroupsUiState.Success) {
                        _uiState.value = SharedGroupsUiState.Error("No se pudieron cargar tus grupos")
                    }
                }
        }
    }

    fun onCreateClick() = openDialog(SharedGroupsDialog.Create)

    fun onJoinClick() = openDialog(SharedGroupsDialog.Join())

    fun dismissDialog() {
        if (_busy.value) return
        _dialog.value = SharedGroupsDialog.None
        _dialogError.value = null
    }

    /** Desde la confirmación, volver a escribir otro código. */
    fun backToJoin(code: String) = openDialog(SharedGroupsDialog.Join(code))

    fun createGroup(name: String) {
        if (name.isBlank() || _busy.value) return
        runAction(fallbackError = "No se pudo crear el grupo. Probá de nuevo.") {
            repository.createGroup(name).onSuccess { groupId ->
                AppSounds.success()
                closeAndOpen(groupId)
            }
        }
    }

    /** Busca a qué grupo lleva un código (o un link pegado) y pide confirmación. */
    fun lookUpInvite(raw: String) {
        val code = InviteLinks.parse(raw)
        if (code == null) {
            _dialog.value = SharedGroupsDialog.Join(raw)
            _dialogError.value = "El código tiene ${InviteLinks.CODE_LENGTH} letras y números."
            return
        }
        if (_busy.value) return
        if (_dialog.value !is SharedGroupsDialog.Join) _dialog.value = SharedGroupsDialog.Join(code)
        runAction(fallbackError = "No se pudo buscar el código. Revisá tu conexión.") {
            repository.previewInvite(code).onSuccess { preview ->
                when {
                    preview == null -> {
                        _dialog.value = SharedGroupsDialog.Join(code)
                        _dialogError.value = "Ese código no existe. Revisá que esté bien escrito."
                    }
                    preview.alreadyMember -> closeAndOpen(preview.groupId)
                    else -> _dialog.value = SharedGroupsDialog.ConfirmJoin(code, preview)
                }
            }
        }
    }

    fun confirmJoin(code: String) {
        if (_busy.value) return
        runAction(fallbackError = "No te pudiste unir. Probá de nuevo.") {
            repository.joinGroup(code).onSuccess { groupId ->
                AppSounds.success()
                closeAndOpen(groupId)
            }
        }
    }

    private fun openDialog(dialog: SharedGroupsDialog) {
        _dialogError.value = null
        _dialog.value = dialog
    }

    private fun closeAndOpen(groupId: String) {
        _dialog.value = SharedGroupsDialog.None
        _dialogError.value = null
        load(silent = true)
        _openGroup.trySend(groupId)
    }

    private fun runAction(fallbackError: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _busy.value = true
            _dialogError.value = null
            block().onFailure { _dialogError.value = it.sharedMessage(fallbackError) }
            _busy.value = false
        }
    }
}
