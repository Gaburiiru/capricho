package com.example.caprichoapp.feature.goals

import com.example.caprichoapp.core.platform.AppSounds
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.caprichoapp.domain.model.Durability
import com.example.caprichoapp.domain.model.Goal
import com.example.caprichoapp.domain.model.GoalStatus
import com.example.caprichoapp.domain.repository.GoalRepository
import com.example.caprichoapp.domain.repository.StrategyRepository
import com.example.caprichoapp.domain.repository.SharedGroupRepository
import com.example.caprichoapp.domain.model.GroupGoal
import com.example.caprichoapp.domain.model.goalsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GoalsViewModel(
    private val goalRepository: GoalRepository,
    private val strategyRepository: StrategyRepository,
    /** Para mostrar las metas de mis grupos. Null en los tests que no la usan. */
    private val sharedGroupRepository: SharedGroupRepository? = null,
) : ViewModel() {

    /** Metas de mis grupos (se muestran con la etiqueta "Compartida"). */
    private val _groupGoals = MutableStateFlow<List<GroupGoal>>(emptyList())
    val groupGoals: StateFlow<List<GroupGoal>> = _groupGoals.asStateFlow()

    private val _source = MutableStateFlow(GoalSource.ALL)
    val source: StateFlow<GoalSource> = _source.asStateFlow()

    fun setSource(source: GoalSource) {
        _source.value = source
    }


    private val _uiState = MutableStateFlow<GoalsUiState>(GoalsUiState.Loading)
    val uiState: StateFlow<GoalsUiState> = _uiState.asStateFlow()

    private val _showAddDialog = MutableStateFlow(false)
    val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    private val _selectedGoalForDetail = MutableStateFlow<Goal?>(null)
    val selectedGoalForDetail: StateFlow<Goal?> = _selectedGoalForDetail.asStateFlow()

    private val _goalToDelete = MutableStateFlow<Goal?>(null)
    val goalToDelete: StateFlow<Goal?> = _goalToDelete.asStateFlow()

    private val _goalToEdit = MutableStateFlow<Goal?>(null)
    val goalToEdit: StateFlow<Goal?> = _goalToEdit.asStateFlow()

    private val _canGenerateStrategy = MutableStateFlow(false)
    val canGenerateStrategy: StateFlow<Boolean> = _canGenerateStrategy.asStateFlow()

    init {
        loadGoals()
    }

    fun loadGoals() {
        loadGroupGoals()
        viewModelScope.launch {
            _uiState.value = GoalsUiState.Loading
            goalRepository.getGoals()
                .onSuccess { goals ->
                    _uiState.value = GoalsUiState.Success(goals)
                    strategyRepository.hasStoredExpenses()
                        .onSuccess { hasExpenses -> _canGenerateStrategy.value = hasExpenses }
                        .onFailure { _canGenerateStrategy.value = false }
                }
                .onFailure { error ->
                    _uiState.value = GoalsUiState.Error(error.message ?: "Error al cargar las metas")
                    _canGenerateStrategy.value = false
                }
        }
    }

    /** Lo compartido es un agregado: si falla, se muestran igual las metas personales. */
    private fun loadGroupGoals() {
        val repo = sharedGroupRepository ?: return
        val myId = repo.currentUserId() ?: return
        viewModelScope.launch {
            repo.getGroups().onSuccess { groups -> _groupGoals.value = groups.goalsFor(myId) }
        }
    }

    fun onAddGoalClick() {
        _showAddDialog.value = true
    }

    fun onDismissAddDialog() {
        _showAddDialog.value = false
    }

    fun onGoalClick(goal: Goal) {
        _selectedGoalForDetail.value = goal
    }

    fun onCloseDetailDialog() {
        _selectedGoalForDetail.value = null
    }

    fun onRequestDeleteGoal(goal: Goal) {
        _goalToDelete.value = goal
    }

    fun onCancelDeleteGoal() {
        _goalToDelete.value = null
    }

    fun onEditGoalClick(goal: Goal) {
        if (goal.isAchieved) return
        _goalToEdit.value = goal
    }

    fun onDismissEditDialog() {
        _goalToEdit.value = null
    }

    /**
     * Guarda los cambios de una meta. El monto objetivo no puede quedar por debajo de lo ya
     * ahorrado (ver [Goal.withEdits]); la pantalla avisa antes, pero acá también se garantiza.
     */
    fun updateGoal(
        goal: Goal,
        title: String,
        targetAmount: Double,
        installments: Int,
        durability: Durability,
    ) {
        if (goal.isAchieved || title.isBlank() || targetAmount <= 0.0) return
        viewModelScope.launch {
            val updatedGoal = goal.withEdits(title, targetAmount, installments, durability)
            goalRepository.updateGoal(updatedGoal)
                .onSuccess {
                    AppSounds.success()
                    _goalToEdit.value = null
                    if (_selectedGoalForDetail.value?.id == updatedGoal.id) {
                        _selectedGoalForDetail.value = updatedGoal
                    }
                    loadGoals()
                }
        }
    }

    fun addGoal(title: String, targetAmount: Double, installments: Int, durability: Durability) {
        viewModelScope.launch {
            val goal = Goal(
                title = title.trim(),
                targetAmount = targetAmount,
                savedAmount = 0.0,
                installments = installments,
                durability = durability,
                status = GoalStatus.ACTIVE,
            )
            goalRepository.addGoal(goal)
                .onSuccess {
                    AppSounds.success()
                    _showAddDialog.value = false
                    loadGoals()
                }
        }
    }

    fun addSavings(goal: Goal, addedAmount: Double) {
        if (addedAmount <= 0.0) return
        viewModelScope.launch {
            val updatedSaved = goal.savedAmount + addedAmount
            val isNowAchieved = updatedSaved >= goal.targetAmount
            val updatedGoal = goal.copy(
                savedAmount = updatedSaved,
                status = if (isNowAchieved) GoalStatus.ACHIEVED else goal.status,
            )
            goalRepository.updateGoal(updatedGoal)
                .onSuccess {
                    AppSounds.success()
                    _selectedGoalForDetail.value = updatedGoal
                    loadGoals()
                }
        }
    }

    fun confirmDeleteGoal() {
        val target = _goalToDelete.value ?: return
        viewModelScope.launch {
            goalRepository.deleteGoal(target.id)
                .onSuccess {
                    AppSounds.delete()
                    _goalToDelete.value = null
                    if (_selectedGoalForDetail.value?.id == target.id) {
                        _selectedGoalForDetail.value = null
                    }
                    loadGoals()
                }
        }
    }
}
