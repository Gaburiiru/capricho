package com.example.caprichoapp.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.domain.model.PeriodFilter
import com.example.caprichoapp.domain.model.PeriodKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

private fun PeriodKind.label() = when (this) {
    PeriodKind.DAY -> "Día"
    PeriodKind.WEEK -> "Semana"
    PeriodKind.MONTH -> "Mes"
    PeriodKind.YEAR -> "Año"
    PeriodKind.RANGE -> "Elegir fechas"
}

/**
 * Barra del período: "◀ DICIEMBRE 2026 ▶" y el botón de filtros.
 * Las flechas recorren el período (no avanzan más allá de hoy); el botón abre [PeriodSheet].
 */
@Composable
fun PeriodBar(
    period: PeriodFilter,
    today: LocalDate,
    onShift: (Int) -> Unit,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val canGoBack = period.canShift
    val canGoForward = period.canShift && !period.isCurrentOrFuture(today)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArrowButton(PixelIcon.ArrowLeft, "Período anterior", enabled = canGoBack) { onShift(-1) }
        Text(
            text = period.label(today).uppercase(),
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.5.sp),
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            // Los rangos entre años ("28 dic 2025 – 3 ene 2026") pasan a dos líneas en pantallas chicas
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        ArrowButton(PixelIcon.ArrowRight, "Período siguiente", enabled = canGoForward) { onShift(1) }
        PixelIconButton(
            icon = PixelIcon.Filter,
            contentDescription = "Filtrar por fecha",
            onClick = onOpenFilters,
            buttonSize = 44.dp,
        )
    }
}

@Composable
private fun ArrowButton(icon: PixelIcon, description: String, enabled: Boolean, onClick: () -> Unit) {
    // Siempre visible (deshabilitada si no se puede): el título queda centrado y la barra no salta
    PixelIconButton(
        icon = icon,
        contentDescription = description,
        onClick = onClick,
        buttonSize = 44.dp,
        enabled = enabled,
    )
}

/**
 * Hoja inferior para elegir el período. Cada opción muestra qué período queda ("Hoy", "Diciembre 2026")
 * y se aplica con un toque; "Elegir fechas" pasa a un calendario donde se toca el primer y el último día.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodSheet(
    current: PeriodFilter,
    today: LocalDate,
    onApply: (PeriodFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickingRange by remember { mutableStateOf(false) }
    var rangeStart by remember { mutableStateOf(if (current.kind == PeriodKind.RANGE) current.start else null) }
    var rangeEnd by remember { mutableStateOf(if (current.kind == PeriodKind.RANGE) current.end else null) }
    // Al cambiar de tipo se queda cerca de lo que se estaba mirando
    val anchor = if (today in current) today else current.start

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerHigh,
        shape = PixelCutShape(4.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(colors.outline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Encabezado: en el calendario, la flecha vuelve a la lista de opciones
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pickingRange) {
                    PixelIconButton(
                        icon = PixelIcon.ArrowLeft,
                        contentDescription = "Volver a las opciones",
                        onClick = { pickingRange = false },
                        buttonSize = 40.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = if (pickingRange) "ELEGIR FECHAS" else "VER GASTOS POR",
                    style = CaprichoTheme.pixelText.title.copy(fontSize = 16.sp),
                    color = colors.primary,
                )
            }

            if (!pickingRange) {
                PeriodKind.entries.forEach { kind ->
                    val detail = when {
                        kind != PeriodKind.RANGE -> PeriodFilter.of(kind, anchor).label(today)
                        current.kind == PeriodKind.RANGE -> current.label(today)
                        else -> "Desde un día hasta otro"
                    }
                    PeriodOption(
                        title = kind.label(),
                        detail = detail,
                        selected = current.kind == kind,
                        opensMore = kind == PeriodKind.RANGE,
                        onClick = {
                            if (kind == PeriodKind.RANGE) pickingRange = true else onApply(PeriodFilter.of(kind, anchor))
                        },
                    )
                }
            } else {
                Text(
                    text = when {
                        rangeStart == null -> "Tocá el primer día."
                        rangeEnd == null -> "Ahora tocá el último día (o aplicá solo ese día)."
                        else -> PeriodFilter.range(rangeStart!!, rangeEnd!!).label(today)
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurfaceVariant,
                )
                PixelRangeCalendar(
                    start = rangeStart,
                    end = rangeEnd,
                    today = today,
                    onDayClick = { day ->
                        val start = rangeStart
                        when {
                            // Tercer toque, o antes del inicio: arranca un rango nuevo
                            start == null || rangeEnd != null || day < start -> {
                                rangeStart = day
                                rangeEnd = null
                            }
                            else -> rangeEnd = day
                        }
                    },
                )
                PixelButton(
                    text = "Aplicar",
                    onClick = {
                        val start = rangeStart ?: return@PixelButton
                        onApply(PeriodFilter.range(start, rangeEnd ?: start))
                    },
                    enabled = rangeStart != null,
                    showArrow = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Fila de opción de la hoja: nombre a la izquierda, el período resultante debajo y una marca si está elegida. */
@Composable
private fun PeriodOption(
    title: String,
    detail: String,
    selected: Boolean,
    opensMore: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHighest, shape)
            .border(2.dp, if (selected) colors.primary else colors.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title.uppercase(),
                style = CaprichoTheme.pixelText.tag.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        when {
            selected && !opensMore -> PixelIconImage(PixelIcon.Check, tint = colors.primary, modifier = Modifier.width(18.dp))
            opensMore -> PixelIconImage(
                PixelIcon.ArrowRight,
                tint = if (selected) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.width(10.dp),
            )
        }
    }
}

private val WeekDays = listOf("L", "M", "M", "J", "V", "S", "D")

/**
 * Calendario de un mes con estilo pixel. Marca el rango elegido; los días futuros no se pueden tocar.
 * Las flechas cambian de mes (no más allá del mes actual).
 */
@Composable
fun PixelRangeCalendar(
    start: LocalDate?,
    end: LocalDate?,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val initial = start ?: today
    var month by remember { mutableStateOf(LocalDate(initial.year, initial.month.number, 1)) }
    val currentMonth = LocalDate(today.year, today.month.number, 1)
    val daysInMonth = month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    val leadingBlanks = month.dayOfWeek.ordinal // lunes = 0
    val cellShape = remember { PixelCutShape(2.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHighest, PixelCutShape(3.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PixelIconButton(
                icon = PixelIcon.ArrowLeft,
                contentDescription = "Mes anterior",
                onClick = { month = month.minus(1, DateTimeUnit.MONTH) },
                buttonSize = 40.dp,
            )
            Text(
                text = "${PeriodFilter.MonthNames[month.month.number - 1]} ${month.year}".uppercase(),
                style = CaprichoTheme.pixelText.tag.copy(fontSize = 12.sp),
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            PixelIconButton(
                icon = PixelIcon.ArrowRight,
                contentDescription = "Mes siguiente",
                onClick = { month = month.plus(1, DateTimeUnit.MONTH) },
                buttonSize = 40.dp,
                enabled = month < currentMonth,
            )
        }

        Row(Modifier.fillMaxWidth()) {
            WeekDays.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val cells: List<LocalDate?> = List(leadingBlanks) { null } +
            (1..daysInMonth).map { LocalDate(month.year, month.month.number, it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        if (day != null) {
                            val isEdge = day == start || day == end
                            val inRange = start != null && end != null && day > start && day < end
                            val future = day > today
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(cellShape)
                                    .background(
                                        when {
                                            isEdge -> colors.primary
                                            inRange -> colors.primaryContainer
                                            else -> colors.surfaceContainerHigh
                                        },
                                        cellShape,
                                    )
                                    .then(if (day == today && !isEdge) Modifier.border(2.dp, colors.primary, cellShape) else Modifier)
                                    .alpha(if (future) 0.35f else 1f)
                                    .semantics { contentDescription = "Día ${day.day}" }
                                    .clickable(enabled = !future, role = Role.Button) { onDayClick(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${day.day}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isEdge) colors.onPrimary else colors.onSurface,
                                )
                            }
                        }
                    }
                }
                // Última semana incompleta: celdas vacías para que no se estiren
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
