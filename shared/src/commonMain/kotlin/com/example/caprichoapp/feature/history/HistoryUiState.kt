package com.example.caprichoapp.feature.history

import com.example.caprichoapp.core.util.today
import com.example.caprichoapp.domain.model.Category
import com.example.caprichoapp.domain.model.Expense
import com.example.caprichoapp.domain.model.MyShare
import com.example.caprichoapp.domain.model.PeriodFilter
import com.example.caprichoapp.domain.model.PeriodKind
import kotlinx.datetime.LocalDate

/** Qué gastos se muestran: todos, solo los personales o solo mi parte de los compartidos. */
enum class ExpenseSource(val label: String) {
    ALL("Todos"),
    PERSONAL("Personales"),
    SHARED("Compartidos"),
}

/** Una fila de la lista: un gasto personal o mi parte de un gasto de un grupo. */
sealed interface HistoryEntry {
    val date: LocalDate
    val amount: Double

    data class Personal(val expense: Expense) : HistoryEntry {
        override val date get() = expense.spentAt
        override val amount get() = expense.amount
    }

    data class Shared(val share: MyShare) : HistoryEntry {
        override val date get() = share.spentAt
        override val amount get() = share.myShareCents / 100.0
    }
}

data class HistoryUiState(
    val isLoading: Boolean = false,
    val expenses: List<Expense> = emptyList(),
    val categories: List<Category> = emptyList(),
    val monthlySalary: Double = 0.0,
    val error: String? = null,
    /** Hay un alta o edición de gasto en curso. */
    val isSaving: Boolean = false,
    /** Error del último intento de guardar; se muestra dentro del diálogo. */
    val saveError: String? = null,
    /** Se incrementa en cada guardado exitoso para que la pantalla cierre el diálogo. */
    val savedCount: Int = 0,
    /** Período elegido; por defecto, el mes en curso. */
    val period: PeriodFilter = PeriodFilter.of(PeriodKind.MONTH, today()),
    val source: ExpenseSource = ExpenseSource.ALL,
    /** Mi parte de los gastos de mis grupos (todas las fechas; se filtran con [period]). */
    val shares: List<MyShare> = emptyList(),
    /** Si el usuario está en algún grupo: recién ahí tiene sentido el filtro Personales/Compartidos. */
    val hasGroups: Boolean = false,
) {
    /** Lo que se ve con el período y el origen elegidos, del más nuevo al más viejo. */
    val entries: List<HistoryEntry> by lazy {
        val personal = if (source == ExpenseSource.SHARED) emptyList() else {
            expenses.filter { it.spentAt in period }.map { HistoryEntry.Personal(it) }
        }
        val shared = if (source == ExpenseSource.PERSONAL) emptyList() else {
            shares.filter { it.spentAt in period }.map { HistoryEntry.Shared(it) }
        }
        (personal + shared).sortedByDescending { it.date }
    }

    val totalSpent: Double by lazy { entries.sumOf { it.amount } }

    /** Total por categoría; lo compartido va todo junto como "Compartidos". */
    val categoryTotals: Map<String, Double> by lazy {
        entries
            .groupBy { entry ->
                when (entry) {
                    is HistoryEntry.Personal -> entry.expense.categoryName
                    is HistoryEntry.Shared -> SHARED_CATEGORY
                }
            }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }
    }

    /**
     * Sin filtro de fechas (el mes en curso) se muestra la tarjeta del sueldo; con cualquier otro
     * período se muestra el gasto de ese período, con un botón para volver al mes en curso.
     */
    val isPeriodFiltered: Boolean get() = period != PeriodFilter.of(PeriodKind.MONTH, today())

    val comparesWithSalary: Boolean get() = !isPeriodFiltered

    /** No hay ningún gasto en ninguna fecha (ni personal ni compartido). */
    val hasNoExpensesAtAll: Boolean get() = expenses.isEmpty() && shares.isEmpty()

    companion object {
        const val SHARED_CATEGORY = "Compartidos"
    }
}
