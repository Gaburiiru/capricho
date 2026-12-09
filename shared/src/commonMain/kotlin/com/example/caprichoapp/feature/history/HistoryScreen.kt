package com.example.caprichoapp.feature.history

import com.example.caprichoapp.feature.receipt.ScannedReceiptNote
import com.example.caprichoapp.feature.receipt.ScanTicketButton
import com.example.caprichoapp.feature.receipt.ReceiptScannerDialog
import com.example.caprichoapp.domain.receipt.ArcaReceipt
import com.example.caprichoapp.core.designsystem.components.SkeletonList
import com.example.caprichoapp.core.designsystem.components.SharedBadge
import com.example.caprichoapp.core.designsystem.components.AddButton
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.components.MascotMessageState
import com.example.caprichoapp.core.designsystem.components.PeriodBar
import com.example.caprichoapp.core.designsystem.components.PeriodSheet
import com.example.caprichoapp.domain.model.MyShare
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.caprichoapp.core.network.ReconnectEffect
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.mascot.Mascot
import com.example.caprichoapp.core.designsystem.mascot.MascotMood
import com.example.caprichoapp.core.designsystem.pixel.PixelAmountField
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonSize
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelChip
import com.example.caprichoapp.core.designsystem.pixel.PixelChipGroup
import com.example.caprichoapp.core.designsystem.pixel.PixelConfirmDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton
import com.example.caprichoapp.core.designsystem.pixel.isDarkTheme
import com.example.caprichoapp.core.designsystem.pixel.PixelTag
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiCard
import com.example.caprichoapp.core.util.formatPercentCapped
import com.example.caprichoapp.core.util.formatThousands
import com.example.caprichoapp.core.util.today
import com.example.caprichoapp.domain.model.Category
import com.example.caprichoapp.domain.model.Expense
import com.example.caprichoapp.domain.model.ExpenseKind
import com.example.caprichoapp.domain.model.Durability
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = koinViewModel(),
    onOpenGroup: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var showAddDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var showPeriodSheet by remember { mutableStateOf(false) }
    // Escaneo del QR de ARCA: si hay un ticket leído, el alta de gasto viene con fecha y total
    var scanning by remember { mutableStateOf(false) }
    var scannedReceipt by remember { mutableStateOf<ArcaReceipt?>(null) }
    val todayDate = remember { today() }

    // Al navegar a la pantalla se refresca siempre el sueldo y los gastos actualizados
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    // Si falló por falta de internet, al volver se recargan los gastos
    ReconnectEffect(onReconnected = viewModel::refresh)

    // Los diálogos se cierran recién cuando el guardado salió bien
    LaunchedEffect(state.savedCount) {
        if (state.savedCount > 0) {
            showAddDialog = false
            editingExpense = null
            scannedReceipt = null
        }
    }

    val openAddDialog = {
        viewModel.clearSaveError()
        showAddDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GASTOS",
                    style = CaprichoTheme.pixelText.title.copy(fontSize = 22.sp),
                    color = colors.primary,
                )
                Text(
                    text = "Historial y control de egresos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            // Con la lista vacía ya está el botón grande de "Agregar mi primer gasto"
            val showActions = !state.isLoading && !state.hasNoExpensesAtAll
            if (showActions) {
                // Atajo: escanear el QR de ARCA de un ticket y cargar el gasto con fecha y total
                PixelIconButton(
                    icon = PixelIcon.Camera,
                    contentDescription = "Escanear ticket",
                    onClick = { scanning = true },
                    buttonSize = 48.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            AddButton(
                contentDescription = "Agregar gasto",
                onClick = openAddDialog,
                visible = showActions,
            )
        }

        Spacer(Modifier.height(12.dp))

        // Período: las flechas lo recorren y el botón de filtros abre el resto de las opciones
        PeriodBar(
            period = state.period,
            today = todayDate,
            onShift = viewModel::shiftPeriod,
            onOpenFilters = { showPeriodSheet = true },
        )

        // Personales / Compartidos: solo si el usuario está en algún grupo
        if (state.hasGroups) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseSource.entries.forEach { source ->
                    PixelChip(
                        text = source.label,
                        selected = state.source == source,
                        onClick = { viewModel.setSource(source) },
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.HeaderToContent))

        // El error de carga va arriba: con la lista vacía quedaba fuera de la pantalla
        state.error?.let { message ->
            ErrorBanner(message)
            Spacer(Modifier.height(12.dp))
        }

        if (state.isLoading) {
            // Esqueleto con la forma de la pantalla: el resumen y algunas filas
            SkeletonList(rows = 3, withSummary = true)
        } else if (state.hasNoExpensesAtAll) {
            EmptyHistoryState(onAddClick = openAddDialog)
        } else {
            val totalSpent = state.totalSpent
            // Sin filtro de fechas se compara contra el sueldo; con filtro se muestra solo el gasto del período
            val salary = if (state.comparesWithSalary) state.monthlySalary else 0.0
            val percentOfSalary = if (salary > 0.0) (totalSpent / salary) * 100.0 else 0.0
            val categoryTotals = state.categoryTotals
            val palette = categoryPalette()
            // Lo compartido siempre va en rosa (el color de los grupos); las categorías usan el resto de la paleta
            val sharedColor = colors.secondary
            val categoryColors = remember(categoryTotals, palette, sharedColor) {
                val personal = categoryTotals.keys.filter { it != HistoryUiState.SHARED_CATEGORY }
                val personalPalette = palette.filter { it != sharedColor }
                personal.mapIndexed { index, name -> name to personalPalette[index % personalPalette.size] }.toMap() +
                    (HistoryUiState.SHARED_CATEGORY to sharedColor)
            }

            // El resumen es parte de la lista: todo se desplaza junto y queda más lugar para los gastos
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Spacing.Section),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "summary") {
                    SummaryCard(
                        total = totalSpent,
                        monthlySalary = salary,
                        periodLabel = if (state.comparesWithSalary) null else state.period.label(todayDate),
                        percentOfSalary = percentOfSalary,
                        categoryTotals = categoryTotals,
                        categoryColors = categoryColors,
                        onClick = { showDetailDialog = true },
                        onClearPeriod = viewModel::clearPeriod,
                    )
                }
                if (state.entries.isEmpty()) {
                    item(key = "empty-period") {
                        Text(
                            text = "No hay gastos en este período.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        )
                    }
                }
                items(
                    state.entries,
                    key = { entry ->
                        when (entry) {
                            is HistoryEntry.Personal -> "p-" + entry.expense.id.ifBlank { entry.expense.title ?: "sin-id" }
                            is HistoryEntry.Shared -> "s-" + entry.share.expenseId
                        }
                    },
                ) { entry ->
                    when (entry) {
                        is HistoryEntry.Personal -> {
                            val expense = entry.expense
                            ExpenseRow(
                                expense = expense,
                                categoryColor = categoryColors[expense.categoryName] ?: colors.primary,
                                onEdit = {
                                    viewModel.clearSaveError()
                                    editingExpense = expense
                                },
                                onDelete = { expenseToDelete = expense },
                            )
                        }
                        is HistoryEntry.Shared -> SharedShareRow(
                            share = entry.share,
                            categoryColor = categoryColors[HistoryUiState.SHARED_CATEGORY] ?: colors.primary,
                            onClick = { onOpenGroup(entry.share.groupId) },
                        )
                    }
                }
            }

            if (showDetailDialog) {
                ExpenseDetailDialog(
                    totalSpent = totalSpent,
                    monthlySalary = salary,
                    percentOfSalary = percentOfSalary,
                    categoryTotals = categoryTotals,
                    categoryColors = categoryColors,
                    onDismiss = { showDetailDialog = false },
                )
            }
        }
    }

    if (showPeriodSheet) {
        PeriodSheet(
            current = state.period,
            today = todayDate,
            onApply = { period ->
                viewModel.setPeriod(period)
                showPeriodSheet = false
            },
            onDismiss = { showPeriodSheet = false },
        )
    }

    if (showAddDialog) {
        ExpenseDialog(
            initialExpense = null,
            categories = state.categories,
            isSaving = state.isSaving,
            saveError = state.saveError,
            onDismiss = {
                viewModel.clearSaveError()
                showAddDialog = false
                scannedReceipt = null
            },
            onSave = viewModel::addExpense,
            scanned = scannedReceipt,
            onScan = { scanning = true },
        )
    }

    if (scanning) {
        ReceiptScannerDialog(
            onScanned = { receipt ->
                scanning = false
                scannedReceipt = receipt
                viewModel.clearSaveError()
                showAddDialog = true
            },
            onDismiss = { scanning = false },
        )
    }

    editingExpense?.let { expense ->
        ExpenseDialog(
            initialExpense = expense,
            categories = state.categories,
            isSaving = state.isSaving,
            saveError = state.saveError,
            onDismiss = {
                viewModel.clearSaveError()
                editingExpense = null
            },
            onSave = viewModel::updateExpense,
        )
    }

    expenseToDelete?.let { expense ->
        PixelConfirmDialog(
            title = "Eliminar gasto",
            message = "¿Querés eliminar \"${expense.title ?: expense.categoryName}\" por $${expense.amount.toLong().formatThousands()}?",
            confirmText = "Eliminar",
            onConfirm = {
                viewModel.deleteExpense(expense.id)
                expenseToDelete = null
            },
            onDismiss = { expenseToDelete = null },
        )
    }
}

/**
 * Colores de las categorías del gráfico. En oscuro se usan tonos claros (400); en claro, tonos más
 * profundos (600) porque el amarillo/celeste pastel casi no se distinguía del papel (1,5:1 a 2:1).
 */
@Composable
private fun categoryPalette(): List<Color> = if (isDarkTheme()) {
    listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        Color(0xFF38BDF8),
        Color(0xFFFBBF24),
        Color(0xFFA78BFA),
        Color(0xFFFB923C),
        Color(0xFF2DD4BF),
    )
} else {
    listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        Color(0xFF0B7FB8),
        Color(0xFFD97706),
        Color(0xFF7C5CE0),
        Color(0xFFE2631A),
        Color(0xFF0E9F8E),
    )
}

/** Color del "sueldo libre" en los gráficos. */
@Composable
private fun freeBalanceColor(): Color = if (isDarkTheme()) Color(0xFF0EA5E9) else Color(0xFF0284C7)

@Composable
private fun EmptyHistoryState(onAddClick: () -> Unit) {
    MascotMessageState(
        mood = MascotMood.Thinking,
        messages = listOf(
            "Todavía no cargaste gastos.",
            "Con tus gastos armamos tu estrategia de ahorro.",
        ),
        action = {
            PixelButton(
                text = "Agregar mi primer gasto",
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

private fun Double.formatPercentage(): String {
    if (this <= 0.0) return "0%"
    if (this < 0.05) return "<0,1%"
    // +0,05 para redondear (formatPercent trunca); puntos de miles y tope en ">999%"
    return "${(this + 0.05).formatPercentCapped().removeSuffix(",0")}%"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryCard(
    total: Double,
    monthlySalary: Double,
    /** Si no es null hay un filtro de fechas: se muestra el período en vez del sueldo, con un botón para volver. */
    periodLabel: String?,
    percentOfSalary: Double,
    categoryTotals: Map<String, Double>,
    categoryColors: Map<String, Color>,
    onClick: () -> Unit,
    onClearPeriod: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(4.dp) }
    val freeColor = freeBalanceColor()

    val hasSalary = monthlySalary > 0.0
    val freeSalary = (monthlySalary - total).coerceAtLeast(0.0)
    val freePercent = if (hasSalary) (freeSalary / monthlySalary * 100.0) else 0.0
    val chartBase = if (hasSalary) maxOf(monthlySalary, total) else categoryTotals.values.sum()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Sueldo estilo billetera (sin solapamientos)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (periodLabel != null) "PERÍODO" else "SUELDO",
                        style = CaprichoTheme.pixelText.tag,
                        color = colors.primary,
                    )
                    Text(
                        text = when {
                            periodLabel != null -> periodLabel
                            hasSalary -> "$ ${monthlySalary.toLong().formatThousands()}"
                            else -> "Sin configurar"
                        },
                        style = CaprichoTheme.pixelText.display.copy(fontSize = 20.sp, lineHeight = 24.sp),
                        color = colors.onSurface,
                        maxLines = if (periodLabel != null) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                if (periodLabel != null) {
                    // Vuelve al mes en curso con la tarjeta del sueldo (no borra nada)
                    PixelIconButton(
                        icon = PixelIcon.Reset,
                        contentDescription = "Volver al mes actual",
                        onClick = onClearPeriod,
                        buttonSize = 40.dp,
                    )
                } else if (hasSalary) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "LIBRE",
                            style = CaprichoTheme.pixelText.tag,
                            color = freeColor,
                        )
                        // Porcentaje y monto en dos líneas: en pantallas chicas no le quitan lugar al sueldo
                        Text(
                            text = freePercent.formatPercentage(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = freeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$${freeSalary.toLong().formatThousands()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = freeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Gasto total y porcentaje: si no entran en una línea, el porcentaje pasa abajo
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Gasto total:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = "$ ${total.toLong().formatThousands()}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }
                if (hasSalary) {
                    Text(
                        text = "${percentOfSalary.formatPercentage()} del sueldo",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary,
                    )
                }
            }

            // Barra horizontal estilo línea de tiempo/presupuesto (ordenada por mayor gasto)
            BudgetProgressBar(
                categoryTotals = categoryTotals,
                categoryColors = categoryColors,
                chartBase = chartBase,
                hasSalary = hasSalary,
                freeSalary = freeSalary,
                freeColor = freeColor,
            )

            // Indicador al pie
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Toca para ver gráfico y detalle",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = "Ver más ↗",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun BudgetProgressBar(
    categoryTotals: Map<String, Double>,
    categoryColors: Map<String, Color>,
    chartBase: Double,
    hasSalary: Boolean,
    freeSalary: Double,
    freeColor: Color,
    modifier: Modifier = Modifier,
) {
    val shape = remember { PixelCutShape(2.dp) }
    val emptyColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(shape)
            .background(emptyColor),
        onDraw = {
            if (chartBase <= 0.0) return@Canvas

            val barWidth = size.width
            val barHeight = size.height
            var currentX = 0f

            categoryTotals.entries.forEach { entry ->
                val segmentWidth = ((entry.value / chartBase) * barWidth).toFloat()
                if (segmentWidth > 0f) {
                    drawRect(
                        color = categoryColors[entry.key] ?: emptyColor,
                        topLeft = androidx.compose.ui.geometry.Offset(currentX, 0f),
                        size = androidx.compose.ui.geometry.Size(segmentWidth, barHeight),
                    )
                    currentX += segmentWidth
                }
            }

            if (hasSalary && freeSalary > 0.0) {
                val freeWidth = ((freeSalary / chartBase) * barWidth).toFloat()
                if (freeWidth > 0f) {
                    drawRect(
                        color = freeColor,
                        topLeft = androidx.compose.ui.geometry.Offset(currentX, 0f),
                        size = androidx.compose.ui.geometry.Size(freeWidth, barHeight),
                    )
                }
            }
        },
    )
}

@Composable
private fun ExpenseDetailDialog(
    totalSpent: Double,
    monthlySalary: Double,
    percentOfSalary: Double,
    categoryTotals: Map<String, Double>,
    categoryColors: Map<String, Color>,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val emptyChartColor = colors.outlineVariant
    val freeColor = freeBalanceColor()

    val hasSalary = monthlySalary > 0.0
    val freeSalary = (monthlySalary - totalSpent).coerceAtLeast(0.0)
    val freePercent = if (hasSalary) (freeSalary / monthlySalary * 100.0) else 0.0
    val chartBase = if (hasSalary) maxOf(monthlySalary, totalSpent) else categoryTotals.values.sum()

    PixelDialog(
        onDismiss = onDismiss,
        title = "DESGLOSE DE GASTOS",
        onClose = onDismiss,
        actions = {
            PixelButton(
                text = "Cerrar",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerLowest, PixelCutShape(2.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (hasSalary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Sueldo:", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Text("$${monthlySalary.toLong().formatThousands()}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Gasto total:", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Text("$${totalSpent.toLong().formatThousands()} (${percentOfSalary.formatPercentage()})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                }
                if (hasSalary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Sueldo libre:", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Text("$${freeSalary.toLong().formatThousands()} (${freePercent.formatPercentage()})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = freeColor)
                    }
                }
            }

            Canvas(
                modifier = Modifier.size(150.dp),
                onDraw = {
                    if (chartBase <= 0.0) {
                        drawArc(
                            color = emptyChartColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = true,
                        )
                        return@Canvas
                    }

                    var startAngle = -90f
                    categoryTotals.entries.forEach { entry ->
                        val sweep = ((entry.value / chartBase) * 360.0).toFloat()
                        drawArc(
                            color = categoryColors[entry.key] ?: emptyChartColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                        )
                        startAngle += sweep
                    }

                    if (hasSalary && freeSalary > 0.0) {
                        val freeSweep = ((freeSalary / chartBase) * 360.0).toFloat()
                        drawArc(
                            color = freeColor,
                            startAngle = startAngle,
                            sweepAngle = freeSweep,
                            useCenter = true,
                        )
                    }
                },
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categoryTotals.entries.forEach { entry ->
                    val share = if (hasSalary) {
                        entry.value / monthlySalary * 100.0
                    } else {
                        if (chartBase > 0.0) entry.value / chartBase * 100.0 else 0.0
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(categoryColors[entry.key] ?: colors.primary),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.key,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$${entry.value.toLong().formatThousands()} · ${share.formatPercentage()}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                if (hasSalary && freeSalary > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(freeColor)
                                .border(1.dp, colors.outlineVariant),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sueldo libre",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$${freeSalary.toLong().formatThousands()} · ${freePercent.formatPercentage()}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = freeColor,
                        )
                    }
                }
            }
        }
    }
}

/** "2026-10-08" -> "08/10" */
private fun LocalDate.shortDate(): String {
    val iso = toString()
    return "${iso.substring(8, 10)}/${iso.substring(5, 7)}"
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    categoryColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = expense.title ?: expense.categoryName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$${expense.amount.toLong().formatThousands()}",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = colors.primary,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(categoryColor))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${expense.categoryName} · ${expense.spentAt.shortDate()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        PixelIconButton(
            icon = PixelIcon.Edit,
            contentDescription = "Editar gasto",
            onClick = onEdit,
            buttonSize = 40.dp,
        )
        PixelIconButton(
            icon = PixelIcon.Trash,
            contentDescription = "Eliminar gasto",
            onClick = onDelete,
            variant = PixelButtonVariant.Danger,
            buttonSize = 40.dp,
        )
    }
}

/**
 * Mi parte de un gasto de un grupo. No se edita desde acá (es del grupo): tocarla abre el grupo.
 */
@Composable
private fun SharedShareRow(
    share: MyShare,
    categoryColor: Color,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    // Igual que un gasto personal: "■ categoría · fecha", con el grupo como categoría.
    // Quién pagó y el total del grupo se ven al tocarla (abre el grupo).
    val detail = "${share.groupName} · ${share.spentAt.shortDate()}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = share.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$${((share.myShareCents + 50) / 100).formatThousands()}",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = colors.primary,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(categoryColor))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SharedBadge()
    }
}

/** Alta y edición de un gasto: solo nombre, monto y categoría. */
@Composable
private fun ExpenseDialog(
    initialExpense: Expense?,
    categories: List<Category>,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    /** Ticket leído con el QR de ARCA: completa el monto y usa su fecha. */
    scanned: ArcaReceipt? = null,
    /** Si no es null (alta de gasto), se ofrece escanear un ticket desde el formulario. */
    onScan: (() -> Unit)? = null,
) {
    val expenseCategories = categories.ifEmpty {
        listOf(
            Category(name = "Vivienda"),
            Category(name = "Comida"),
            Category(name = "Transporte"),
            Category(name = "Salud"),
            Category(name = "Ropa"),
            Category(name = "Juegos"),
            Category(name = "Otros"),
        )
    }

    var title by remember(initialExpense) { mutableStateOf(initialExpense?.title ?: "") }
    var amountText by remember(initialExpense) {
        mutableStateOf(initialExpense?.amount?.toLong()?.takeIf { it > 0 }?.toString() ?: "")
    }
    var selectedCategory by remember(initialExpense, expenseCategories) {
        mutableStateOf(
            expenseCategories.firstOrNull { it.id == initialExpense?.categoryId }
                ?: expenseCategories.firstOrNull { it.name == initialExpense?.categoryName }
                ?: expenseCategories.firstOrNull { it.name == "Otros" }
                ?: expenseCategories.firstOrNull()
                ?: Category(name = initialExpense?.categoryName ?: "Otros"),
        )
    }

    // Al volver del escáner se completa el monto sin borrar el nombre que ya se había escrito
    LaunchedEffect(scanned) {
        if (scanned != null) amountText = scanned.amountPesos.toString()
    }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val valid = title.isNotBlank() && amount > 0.0

    PixelDialog(
        onDismiss = onDismiss,
        title = if (initialExpense != null) "Editar gasto" else "Nuevo gasto",
        actions = {
            PixelButton(
                text = when {
                    isSaving -> "Guardando..."
                    initialExpense != null -> "Guardar cambios"
                    else -> "Agregar gasto"
                },
                onClick = {
                    if (!valid || isSaving) return@PixelButton
                    val defaultDate = scanned?.date ?: today()
                    // El tipo y la durabilidad ya no se piden: se conservan los de un gasto existente
                    val finalExpense = (initialExpense ?: Expense(amount = amount, spentAt = defaultDate)).copy(
                        title = title.trim(),
                        amount = amount,
                        categoryId = selectedCategory.id.ifBlank { initialExpense?.categoryId },
                        categoryName = selectedCategory.name,
                        kind = initialExpense?.kind ?: ExpenseKind.ONE_OFF,
                        durability = initialExpense?.durability ?: Durability.MEDIUM,
                        spentAt = initialExpense?.spentAt ?: defaultDate,
                    )
                    onSave(finalExpense)
                },
                enabled = valid && !isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        if (scanned != null) {
            ScannedReceiptNote(scanned)
        } else if (onScan != null && initialExpense == null) {
            ScanTicketButton(onClick = onScan)
        }
        PixelTextField(
            value = title,
            onValueChange = { title = it },
            label = "Nombre",
            placeholder = if (scanned != null) "Ej: Coto, Farmacity..." else "Ej: Alquiler, Súper...",
            maxLength = 40,
        )
        PixelAmountField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "Monto",
        )
        PixelChipGroup(
            label = "Categoría",
            options = expenseCategories.map { it to it.name },
            selected = selectedCategory,
            onSelected = { selectedCategory = it },
        )
        if (saveError != null) {
            Text(
                text = saveError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = message,
        color = colors.onErrorContainer,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.errorContainer, PixelCutShape(3.dp))
            .padding(12.dp),
    )
}
