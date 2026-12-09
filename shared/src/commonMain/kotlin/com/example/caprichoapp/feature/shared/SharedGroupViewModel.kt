package com.example.caprichoapp.feature.shared

import kotlinx.datetime.LocalDate
import com.example.caprichoapp.core.platform.Sfx
import com.example.caprichoapp.core.platform.AppSounds
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.caprichoapp.domain.model.SharedExpense
import com.example.caprichoapp.domain.model.SharedGoal
import com.example.caprichoapp.domain.model.SharedGroup
import com.example.caprichoapp.domain.model.Transfer
import com.example.caprichoapp.domain.repository.SharedGroupRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SharedGroupUiState {
    data object Loading : SharedGroupUiState
    data class Error(val message: String) : SharedGroupUiState
    data class Success(val group: SharedGroup, val myUserId: String) : SharedGroupUiState
}

sealed interface SharedGroupDialog {
    data object None : SharedGroupDialog
    data object AddExpense : SharedGroupDialog
    data object AddGoal : SharedGroupDialog
    data class Contribute(val goal: SharedGoal) : SharedGroupDialog
    data class Settle(val transfer: Transfer) : SharedGroupDialog
    data class DeleteExpense(val expense: SharedExpense) : SharedGroupDialog
    data class DeleteGoal(val goal: SharedGoal) : SharedGroupDialog
    data object Leave : SharedGroupDialog

    /** Cómo se reparten los gastos (porcentajes); solo lo edita quien creó el grupo. */
    data object Shares : SharedGroupDialog

    /** Confirmar la limpieza de los gastos del grupo; solo quien lo creó. */
    data object Reset : SharedGroupDialog
}

class SharedGroupViewModel(
    private val groupId: String,
    private val repository: SharedGroupRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SharedGroupUiState>(SharedGroupUiState.Loading)
    val uiState: StateFlow<SharedGroupUiState> = _uiState.asStateFlow()

    private val _dialog = MutableStateFlow<SharedGroupDialog>(SharedGroupDialog.None)
    val dialog: StateFlow<SharedGroupDialog> = _dialog.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _dialogError = MutableStateFlow<String?>(null)
    val dialogError: StateFlow<String?> = _dialogError.asStateFlow()

    /** Se emite al salir del grupo: la pantalla vuelve a la lista. */
    private val _left = Channel<Unit>(Channel.BUFFERED)
    val left: Flow<Unit> = _left.receiveAsFlow()

    init {
        load()
    }

    /** [silent]: recarga sin tapar la pantalla con "cargando" (después de cada cambio). */
    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            val myId = repository.currentUserId()
            if (myId == null) {
                _uiState.value = SharedGroupUiState.Error("No hay una sesión activa")
                return@launch
            }
            if (!silent || _uiState.value !is SharedGroupUiState.Success) {
                _uiState.value = SharedGroupUiState.Loading
            }
            repository.getGroup(groupId)
                .onSuccess { _uiState.value = SharedGroupUiState.Success(it, myId) }
                .onFailure {
                    // Una actualización en segundo plano que falla no borra lo que ya se ve
                    if (!silent || _uiState.value !is SharedGroupUiState.Success) {
                        _uiState.value = SharedGroupUiState.Error(it.sharedMessage("No se pudo cargar el grupo"))
                    }
                }
        }
    }

    fun open(dialog: SharedGroupDialog) {
        if (_busy.value) return
        _dialogError.value = null
        _dialog.value = dialog
    }

    fun dismissDialog() {
        if (_busy.value) return
        _dialog.value = SharedGroupDialog.None
        _dialogError.value = null
    }

    fun addExpense(title: String, amountCents: Long, spentAt: LocalDate? = null) {
        if (title.isBlank() || amountCents <= 0) return
        runAction("No se pudo guardar el gasto") { repository.addExpense(groupId, title, amountCents, spentAt) }
    }

    fun settle(transfer: Transfer) {
        runAction("No se pudo registrar el pago") {
            repository.settleUp(groupId, transfer.toUserId, transfer.amountCents)
        }
    }

    fun deleteExpense(expense: SharedExpense) {
        runAction("No se pudo borrar", sound = Sfx.Delete) { repository.deleteExpense(expense.id) }
    }

    fun addGoal(title: String, targetCents: Long) {
        if (title.isBlank() || targetCents <= 0) return
        runAction("No se pudo crear la meta") { repository.addGoal(groupId, title, targetCents) }
    }

    fun contribute(goal: SharedGoal, amountCents: Long) {
        if (amountCents <= 0) return
        runAction("No se pudo guardar el aporte") { repository.contribute(goal.id, amountCents) }
    }

    fun deleteGoal(goal: SharedGoal) {
        runAction("No se pudo borrar la meta", sound = Sfx.Delete) { repository.deleteGoal(goal.id) }
    }

    /** Limpia los gastos del grupo; quedan los integrantes y las metas. */
    fun resetExpenses() {
        runAction("No se pudo limpiar el grupo", sound = Sfx.Delete) { repository.resetExpenses(groupId) }
    }

    /** Guarda los porcentajes de cada integrante; null = partes iguales. */
    fun saveShares(percents: Map<String, Int>?) {
        runAction("No se pudieron guardar los porcentajes") { repository.setShares(groupId, percents) }
    }

    fun leave() {
        runAction("No se pudo salir del grupo", reload = false, sound = Sfx.Delete) {
            repository.leaveGroup(groupId).onSuccess { _left.trySend(Unit) }
        }
    }

    /** Ejecuta el cambio; si sale bien cierra el diálogo y recarga, si no muestra el error en el diálogo. */
    private fun runAction(
        fallbackError: String,
        reload: Boolean = true,
        sound: Sfx = Sfx.Success,
        block: suspend () -> Result<*>,
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _dialogError.value = null
            block()
                .onSuccess {
                    if (sound == Sfx.Delete) AppSounds.delete() else AppSounds.success()
                    _dialog.value = SharedGroupDialog.None
                    if (reload) load(silent = true)
                }
                .onFailure { _dialogError.value = it.sharedMessage(fallbackError) }
            _busy.value = false
        }
    }
}
