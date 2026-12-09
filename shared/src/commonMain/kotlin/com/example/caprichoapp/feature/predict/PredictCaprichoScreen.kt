package com.example.caprichoapp.feature.predict

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.mascot.Mascot
import com.example.caprichoapp.core.designsystem.mascot.MascotMood
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelChipGroup
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.pixel.PixelNumericKeypad
import com.example.caprichoapp.core.designsystem.pixel.PixelPillGroup
import com.example.caprichoapp.core.designsystem.pixel.PixelPillOption
import com.example.caprichoapp.core.designsystem.pixel.PixelProgressBar
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.core.designsystem.pixel.PixelTypewriterText
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiCard
import com.example.caprichoapp.core.util.amountFontSizeSp
import com.example.caprichoapp.core.util.formatAmount
import com.example.caprichoapp.core.util.formatPercentCapped
import com.example.caprichoapp.core.util.formatThousands
import com.example.caprichoapp.domain.model.Category
import com.example.caprichoapp.domain.model.Durability
import org.koin.compose.viewmodel.koinViewModel

// Estimaciones para repartir el alto del paso 1 entre la tarjeta del monto y el teclado
private val AmountCardEstimate = 184.dp
private val CompactAmountCardEstimate = 124.dp
private val CardKeypadGap = 16.dp
private val CompactCardKeypadGap = 12.dp
private val KeypadRowGaps = 30.dp // 3 separaciones de 10.dp

// Por debajo de este alto disponible, la tarjeta del monto pasa a su versión compacta (sin la marca
// y con el número más bajo) para que el teclado entero entre sin scrollear y el monto siga a la vista
private val CompactAmountBelow = 420.dp

// Alto fijo de la zona del monto: la carcasa nunca cambia de tamaño, solo el texto de adentro
private val AmountDisplayHeight = 60.dp
private val CompactAmountDisplayHeight = 44.dp

@Composable
fun PredictCaprichoScreen(
    onNavigateBack: () -> Unit,
    viewModel: PredictCaprichoViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            // Sin barra inferior en esta pantalla: los botones no deben quedar bajo la barra de gestos
            .navigationBarsPadding()
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
    ) {
        HeaderProgress(
            step = state.step,
            onBackClick = {
                if (state.step > 1) viewModel.onPreviousStep() else onNavigateBack()
            },
        )

        Spacer(Modifier.height(Spacing.HeaderToContent))

        AnimatedContent(
            targetState = state.step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
        ) { currentStep ->
            when (currentStep) {
                1 -> StepAmount(
                    rawAmount = state.rawAmount,
                    onDigitClick = viewModel::onDigitInput,
                    onClearClick = viewModel::onClearInput,
                    onDeleteClick = viewModel::onDeleteInput,
                    onNext = viewModel::onNextStep,
                    isValid = state.amount > 0.0,
                )
                2 -> StepInstallments(
                    selected = state.installments,
                    onSelected = viewModel::onInstallmentsSelected,
                    onNext = viewModel::onNextStep,
                    isValid = state.installments >= 1,
                )
                3 -> StepTiming(
                    selected = state.timing,
                    onSelected = viewModel::onTimingSelected,
                    onNext = viewModel::onNextStep,
                    isValid = state.timing != null,
                )
                4 -> StepDurability(
                    selected = state.durability,
                    onSelected = viewModel::onDurabilitySelected,
                    onNext = viewModel::onNextStep,
                    isValid = state.durability != null,
                )
                5 -> StepResult(
                    diagnosis = state.diagnosis,
                    rawAmount = state.rawAmount,
                    isGoalSaved = state.isGoalSaved,
                    isExpenseSaved = state.isExpenseSaved,
                    canSaveAsExpense = state.canSaveAsExpense,
                    onSaveGoalClick = { viewModel.showSaveGoalDialog(true) },
                    onSaveExpenseClick = { viewModel.showSaveExpenseDialog(true) },
                    onFinish = onNavigateBack,
                )
            }
        }
    }

    if (state.showSaveGoalDialog) {
        SaveGoalDialog(
            summary = "$ ${state.rawAmount.formatAmount()} · " +
                if (state.installments > 1) "${state.installments} cuotas" else "Contado",
            isSaving = state.isSavingGoal,
            errorMessage = state.goalSaveError,
            onDismiss = { viewModel.showSaveGoalDialog(false) },
            onConfirm = { title -> viewModel.saveAsGoal(title) },
        )
    }

    if (state.showSaveExpenseDialog) {
        SaveExpenseDialog(
            summary = "$ ${state.rawAmount.formatAmount()} · Contado",
            categories = state.categories,
            isSaving = state.isSavingExpense,
            errorMessage = state.expenseSaveError,
            onDismiss = { viewModel.showSaveExpenseDialog(false) },
            onConfirm = { title, category -> viewModel.saveAsExpense(title, category) },
        )
    }
}

/** Botón volver a la izquierda y progreso centrado: el indicador no se corre por el botón. */
@Composable
private fun HeaderProgress(
    step: Int,
    onBackClick: () -> Unit,
) {
    val shape = remember { PixelCutShape(2.dp) }
    val barShape = remember { PixelCutShape(1.dp) }
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Botón volver: 48dp de área táctil y flecha dibujada (la fuente pixel no trae "◄")
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .clip(shape)
                .background(colors.surfaceContainerHigh, shape)
                .border(2.dp, colors.outline, shape)
                .clickable(role = Role.Button, onClickLabel = "Volver", onClick = onBackClick),
            contentAlignment = Alignment.Center,
        ) {
            PixelIconImage(
                icon = PixelIcon.ArrowLeft,
                tint = colors.onSurface,
                modifier = Modifier.width(14.dp),
            )
        }

        Column(
            modifier = Modifier.width(168.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "PASO $step DE 5",
                color = colors.primary,
                style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(5) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .background(
                                if (index < step) colors.primary else colors.surfaceContainerHighest,
                                barShape,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Estructura común de los pasos: pregunta arriba, ayuda opcional,
 * contenido que ocupa el espacio sobrante y botón fijo abajo.
 */
@Composable
private fun StepLayout(
    title: String,
    /** Botón fijo abajo (la acción del paso). Null si las acciones van dentro del contenido. */
    button: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    hint: String? = null,
    /** Si es true, el título y el contenido scrollean juntos y solo el botón queda fijo abajo. */
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val header: @Composable () -> Unit = {
        Text(
            text = title.uppercase(),
            color = titleColor,
            style = CaprichoTheme.pixelText.title,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (hint != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(16.dp))
    }

    Column(modifier.fillMaxSize()) {
        if (scrollable) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                header()
                content()
            }
        } else {
            header()
            Column(Modifier.weight(1f).fillMaxWidth(), content = content)
        }
        if (button != null) {
            Spacer(Modifier.height(16.dp))
            button()
        }
    }
}

// Paso 1: Monto
@Composable
private fun StepAmount(
    rawAmount: String,
    onDigitClick: (Char) -> Unit,
    onClearClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onNext: () -> Unit,
    isValid: Boolean,
) {
    val formatted = rawAmount.formatAmount()

    StepLayout(
        title = "¿Cuánto cuesta tu capricho?",
        button = {
            PixelButton(
                text = "Continuar",
                onClick = onNext,
                enabled = isValid,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            val compact = viewportHeight < CompactAmountBelow
            val cardEstimate = if (compact) CompactAmountCardEstimate else AmountCardEstimate
            val gap = if (compact) CompactCardKeypadGap else CardKeypadGap
            // Las teclas crecen en pantallas altas; en las bajas se achican hasta un mínimo tocable
            // y, solo si aun así no entra, la pantalla scrollea
            val keyHeight: Dp = ((viewportHeight - cardEstimate - gap - KeypadRowGaps) / 4)
                .coerceIn(42.dp, 72.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AmountCard(amountText = "$ $formatted", compact = compact)
                Spacer(Modifier.height(gap))
                PixelNumericKeypad(
                    onDigitClick = onDigitClick,
                    onClearClick = onClearClick,
                    onDeleteClick = onDeleteClick,
                    keyHeight = keyHeight,
                )
            }
        }
    }
}

@Composable
private fun AmountCard(amountText: String, compact: Boolean) {
    val pixel = CaprichoTheme.pixelText
    val size: Float = amountFontSizeSp(amountText.length).toFloat().let { if (compact) it * 0.8f else it }

    TamagotchiCard(
        Modifier.fillMaxWidth(),
        brand = if (compact) null else "CAPRICHO",
        showControls = false,
    ) { colors ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 8.dp else 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "MONTO ESTIMADO",
                color = colors.lcdInk.copy(alpha = 0.8f),
                style = pixel.tag,
            )
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            // Zona de alto fijo: al cargar dígitos solo se achica el texto, nunca la carcasa
            Box(
                modifier = Modifier.fillMaxWidth()
                    .height(if (compact) CompactAmountDisplayHeight else AmountDisplayHeight),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = amountText,
                    color = colors.lcdInk,
                    style = pixel.display.copy(fontSize = size.sp, lineHeight = (size * 1.15f).sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// Paso 2: Modalidad / Cuotas
@Composable
private fun StepInstallments(
    selected: Int,
    onSelected: (Int) -> Unit,
    onNext: () -> Unit,
    isValid: Boolean,
) {
    val options = listOf(
        PixelPillOption(1, "1", "Contado"),
        PixelPillOption(3, "3", "Cuotas"),
        PixelPillOption(6, "6", "Cuotas"),
        PixelPillOption(12, "12", "Cuotas"),
        PixelPillOption(18, "18", "Cuotas"),
        PixelPillOption(24, "24", "Cuotas"),
    )

    StepLayout(
        title = "¿Cómo lo vas a pagar?",
        hint = "Elegí en cuántos pagos lo hacés.",
        button = {
            PixelButton(
                text = "Siguiente",
                onClick = onNext,
                enabled = isValid,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        PixelPillGroup(
            options = options,
            selectedOption = selected,
            onOptionSelected = onSelected,
            modifier = Modifier.fillMaxSize(),
            columns = 2,
        )
    }
}

// Paso 3: Afectación Temporal
@Composable
private fun StepTiming(
    selected: CaprichoTiming?,
    onSelected: (CaprichoTiming) -> Unit,
    onNext: () -> Unit,
    isValid: Boolean,
) {
    val options = listOf(
        PixelPillOption(
            CaprichoTiming.THIS_MONTH,
            "Este mes",
            "Impacta en tu presupuesto de este mes",
        ),
        PixelPillOption(
            CaprichoTiming.NEXT_MONTH,
            "El mes que viene",
            "Entra en el resumen o la tarjeta del próximo mes",
        ),
        PixelPillOption(
            CaprichoTiming.UNKNOWN,
            "No sé todavía",
            "Todavía no tenés certeza de la fecha de cobro",
        ),
    )

    StepLayout(
        title = "¿Afecta este mes o el que viene?",
        hint = "Así sabemos en qué presupuesto pega.",
        button = {
            PixelButton(
                text = "Siguiente",
                onClick = onNext,
                enabled = isValid,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        PixelPillGroup(
            options = options,
            selectedOption = selected,
            onOptionSelected = onSelected,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// Paso 4: Durabilidad
@Composable
private fun StepDurability(
    selected: Durability?,
    onSelected: (Durability) -> Unit,
    onNext: () -> Unit,
    isValid: Boolean,
) {
    val options = listOf(
        PixelPillOption(
            Durability.FLEETING,
            "Fugaz / efímero",
            "Ej: salidas, alfajores, comida, eventos",
        ),
        PixelPillOption(
            Durability.MEDIUM,
            "Duración media",
            "Ej: ropa, calzado, accesorios de uso común",
        ),
        PixelPillOption(
            Durability.HIGH,
            "Alta durabilidad",
            "Ej: heladera, zapatillas pro, electrodomésticos",
        ),
    )

    StepLayout(
        title = "¿Cuánto tiempo te va a durar?",
        hint = "Pensá cuánto lo vas a disfrutar.",
        button = {
            PixelButton(
                text = "Predecir mi capricho",
                onClick = onNext,
                enabled = isValid,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        PixelPillGroup(
            options = options,
            selectedOption = selected,
            onOptionSelected = onSelected,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

// Paso 5: Diagnóstico / Resultado
@Composable
private fun StepResult(
    diagnosis: CaprichoDiagnosis?,
    rawAmount: String,
    isGoalSaved: Boolean,
    isExpenseSaved: Boolean,
    canSaveAsExpense: Boolean,
    onSaveGoalClick: () -> Unit,
    onSaveExpenseClick: () -> Unit,
    onFinish: () -> Unit,
) {
    if (diagnosis == null) return

    val colors = MaterialTheme.colorScheme
    val formattedTotal = rawAmount.formatAmount()
    val formattedMonthly = diagnosis.monthlyPayment.toLong().formatThousands()

    val mood = when {
        diagnosis.salaryImpactPercent >= 150.0 -> MascotMood.Crazy
        diagnosis.salaryImpactPercent >= 100.0 -> MascotMood.Panicked
        diagnosis.salaryImpactPercent >= 50.0 -> MascotMood.Worried
        diagnosis.verdict == RecommendationVerdict.GREAT_CAPRICHO -> MascotMood.Happy
        diagnosis.verdict == RecommendationVerdict.MODERATE_RISK -> MascotMood.Thinking
        else -> MascotMood.Sad
    }
    // El impacto se pinta con el semáforo del tema, igual que en el resto de la app
    val impactColor = when (diagnosis.verdict) {
        RecommendationVerdict.GREAT_CAPRICHO -> CaprichoTheme.impact.good
        RecommendationVerdict.MODERATE_RISK -> CaprichoTheme.impact.warning
        RecommendationVerdict.HEAVY_CAPRICHO -> CaprichoTheme.impact.heavy
    }
    val impactCaption = when (diagnosis.verdict) {
        RecommendationVerdict.GREAT_CAPRICHO -> "Entra cómodo en tu mes"
        RecommendationVerdict.MODERATE_RISK -> "Es manejable, pero ojo"
        RecommendationVerdict.HEAVY_CAPRICHO -> "Pesa bastante en tu sueldo"
    }

    StepLayout(
        title = "Diagnóstico",
        titleColor = colors.primary,
        scrollable = true,
        // Sin botones fijos: el diagnóstico es para leerlo entero, así que las acciones van al
        // final del scroll y la pantalla le da todo el alto a los datos
        button = null,
    ) {
        // Scrollea todo junto: título, mascota, impacto, datos, metas y, al final, las acciones
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.Section, Alignment.Top),
        ) {
            // La mascota y su mensaje en una sola fila para ahorrar alto
            TamagotchiCard(Modifier.fillMaxWidth(), brand = null, showControls = false) { lcd ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Mascot(mood = mood, modifier = Modifier.size(84.dp))
                    PixelTypewriterText(
                        text = diagnosis.mascotMessage,
                        style = CaprichoTheme.pixelText.lcd.copy(fontSize = 13.sp, lineHeight = 19.sp),
                        color = lcd.lcdInk,
                        // Alto fijo de 5 líneas: la tele del diagnóstico mide siempre lo mismo
                        minLines = 5,
                        maxLines = 5,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // El dato principal, bien grande y con su semáforo
            ResultHero(
                percentText = "${diagnosis.salaryImpactPercent.formatPercentCapped()}%",
                caption = impactCaption,
                progress = (diagnosis.salaryImpactPercent / 100.0).toFloat(),
                color = impactColor,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile("Costo total", "$ $formattedTotal", Modifier.weight(1f))
                if (diagnosis.isInstallment) {
                    StatTile("Pago mensual", "$ $formattedMonthly", Modifier.weight(1f))
                } else {
                    StatTile("Forma de pago", "Contado", Modifier.weight(1f))
                }
            }

            if (diagnosis.goalImpacts.isNotEmpty()) {
                GoalImpactSection(diagnosis.goalImpacts)
            }

            ResultActions(
                isGoalSaved = isGoalSaved,
                isExpenseSaved = isExpenseSaved,
                canSaveAsExpense = canSaveAsExpense,
                onSaveGoalClick = onSaveGoalClick,
                onSaveExpenseClick = onSaveExpenseClick,
                onFinish = onFinish,
                modifier = Modifier.padding(top = Spacing.ContentToActions - Spacing.Section),
            )
        }
    }
}

/** Acciones del diagnóstico: guardar como meta (principal), como gasto y volver al inicio. */
@Composable
private fun ResultActions(
    isGoalSaved: Boolean,
    isExpenseSaved: Boolean,
    canSaveAsExpense: Boolean,
    onSaveGoalClick: () -> Unit,
    onSaveExpenseClick: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Meta y gasto son excluyentes: guardado uno, el otro queda deshabilitado
    val alreadySaved = isGoalSaved || isExpenseSaved

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.ButtonGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PixelButton(
            text = if (isGoalSaved) "Meta guardada" else "Guardar como meta",
            onClick = onSaveGoalClick,
            enabled = !alreadySaved,
            icon = if (isGoalSaved) PixelIcon.Check else null,
            showArrow = !isGoalSaved,
            modifier = Modifier.fillMaxWidth(),
        )
        PixelButton(
            text = if (isExpenseSaved) "Gasto guardado" else "Guardar como gasto",
            onClick = onSaveExpenseClick,
            enabled = canSaveAsExpense && !alreadySaved,
            variant = PixelButtonVariant.Secondary,
            icon = if (isExpenseSaved) PixelIcon.Check else null,
            showArrow = false,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!canSaveAsExpense) {
            Text(
                text = "Como gasto solo se guarda si es al contado",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PixelTextButton(text = "Volver al inicio", onClick = onFinish)
    }
}

@Composable
private fun ResultHero(
    percentText: String,
    caption: String,
    progress: Float,
    color: Color,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, color, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "IMPACTO EN TU SUELDO",
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            color = colors.onSurfaceVariant,
        )
        Text(
            text = percentText,
            style = CaprichoTheme.pixelText.display.copy(fontSize = 34.sp, lineHeight = 40.sp),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PixelProgressBar(progress = progress, color = color, height = 10.dp)
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun GoalImpactSection(impacts: List<GoalImpactInfo>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    // Lista común (no lazy): la pantalla entera scrollea y las metas son pocas.
    // Ordenada de la meta más afectada a la menos.
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "ASÍ AFECTA A TUS METAS",
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            color = colors.primary,
        )
        impacts.forEach { GoalImpactRow(it) }
    }
}

/** Una meta: su nombre y, debajo, cuánto te falta hoy vs. cuánto te faltaría con el capricho. */
@Composable
private fun GoalImpactRow(impact: GoalImpactInfo) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    // Si después del gasto te falta el 100% o más, perdés todo lo que ya avanzaste.
    val heavy = impact.gapAfterPercent >= 100.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, if (heavy) CaprichoTheme.impact.warning else colors.outlineVariant, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PixelIconImage(
            icon = PixelIcon.Goals,
            tint = if (heavy) CaprichoTheme.impact.warning else colors.onSurfaceVariant,
            modifier = Modifier.width(18.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = impact.goalTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            GapLine(
                label = "Hoy te falta",
                value = "${impact.gapNowPercent.formatPercentCapped()}%",
                valueColor = colors.onSurface,
            )
            GapLine(
                label = "Con este capricho",
                value = "${impact.gapAfterPercent.formatPercentCapped()}%",
                valueColor = if (heavy) CaprichoTheme.impact.warning else colors.onSurface,
            )
        }
    }
}

/** Una línea "etiqueta ........ valor", para comparar el hoy con el después. */
@Composable
private fun GapLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

/** Guardar el capricho (al contado) como gasto: nombre y categoría; el monto ya lo tenemos. */
@Composable
private fun SaveExpenseDialog(
    summary: String,
    categories: List<Category>,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, Category) -> Unit,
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
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember(expenseCategories) {
        mutableStateOf(
            expenseCategories.firstOrNull { it.name == "Otros" }
                ?: expenseCategories.first(),
        )
    }
    val colors = MaterialTheme.colorScheme
    val canSave = title.isNotBlank() && !isSaving

    PixelDialog(
        onDismiss = onDismiss,
        title = "Guardar como gasto",
        actions = {
            PixelButton(
                text = if (isSaving) "Guardando..." else "Guardar gasto",
                onClick = { if (canSave) onConfirm(title, selectedCategory) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        Text(
            text = summary,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        PixelTextField(
            value = title,
            onValueChange = { title = it },
            label = "¿En qué lo gastaste?",
            placeholder = "Ej: Zapatillas, Cena...",
            maxLength = 40,
        )
        PixelChipGroup(
            label = "Categoría",
            options = expenseCategories.map { it to it.name },
            selected = selectedCategory,
            onSelected = { selectedCategory = it },
        )
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = colors.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SaveGoalDialog(
    summary: String,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    val canSave = title.isNotBlank() && !isSaving

    PixelDialog(
        onDismiss = onDismiss,
        title = "Guardar como meta",
        actions = {
            PixelButton(
                text = if (isSaving) "Guardando..." else "Guardar meta",
                onClick = { if (canSave) onConfirm(title) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        Text(
            text = summary,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        PixelTextField(
            value = title,
            onValueChange = { title = it },
            label = "¿Cómo la llamamos?",
            placeholder = "Ej: Zapatillas, Viaje...",
            maxLength = 30,
        )
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = colors.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }

    Column(
        modifier = modifier
            .background(colors.surfaceContainerHigh, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
