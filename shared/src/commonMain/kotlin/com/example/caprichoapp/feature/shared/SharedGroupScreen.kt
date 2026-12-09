package com.example.caprichoapp.feature.shared

import com.example.caprichoapp.feature.receipt.ScannedReceiptNote
import com.example.caprichoapp.feature.receipt.ScanTicketButton
import com.example.caprichoapp.feature.receipt.ReceiptScannerDialog
import com.example.caprichoapp.domain.receipt.ArcaReceipt
import com.example.caprichoapp.core.designsystem.components.SkeletonList
import com.example.caprichoapp.core.designsystem.components.PixelTabs
import com.example.caprichoapp.core.designsystem.components.PixelTab
import com.example.caprichoapp.core.designsystem.components.SheetOption
import com.example.caprichoapp.core.designsystem.components.PixelSheet
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.components.MascotMessageState
import com.example.caprichoapp.core.designsystem.mascot.MascotMood
import com.example.caprichoapp.core.designsystem.pixel.PixelAmountField
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonSize
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelChip
import com.example.caprichoapp.core.designsystem.pixel.PixelConfirmDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton
import com.example.caprichoapp.core.designsystem.pixel.PixelProgressBar
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.core.invite.InviteLinks
import com.example.caprichoapp.core.network.ReconnectEffect
import com.example.caprichoapp.core.platform.rememberTextSharer
import com.example.caprichoapp.core.util.formatThousands
import com.example.caprichoapp.core.util.plusAmount
import com.example.caprichoapp.domain.calculator.SharedBalanceCalculator
import com.example.caprichoapp.domain.model.SharedExpense
import com.example.caprichoapp.domain.model.SharedGoal
import com.example.caprichoapp.domain.model.SharedGroup
import com.example.caprichoapp.domain.model.Transfer
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private enum class GroupTab { Expenses, Goals }

/** Detalle de un grupo: saldos, quién le debe a quién, invitación, gastos y metas. */
@Composable
fun SharedGroupScreen(
    groupId: String,
    onNavigateBack: () -> Unit,
    viewModel: SharedGroupViewModel = koinViewModel(key = "shared-group-$groupId", parameters = { parametersOf(groupId) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val dialogError by viewModel.dialogError.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onNavigateBack)
    var tab by rememberSaveable { mutableStateOf(GroupTab.Expenses) }
    var showOptions by remember { mutableStateOf(false) }
    // Escaneo del QR de ARCA para cargar un gasto del grupo con la fecha y el total del ticket
    var scanning by remember { mutableStateOf(false) }
    var scannedReceipt by remember { mutableStateOf<ArcaReceipt?>(null) }
    LaunchedEffect(dialog) { if (dialog == SharedGroupDialog.None) scannedReceipt = null }
    val share = rememberTextSharer()

    LaunchedEffect(viewModel) { viewModel.left.collect { currentOnBack() } }
    ReconnectEffect { viewModel.load(silent = true) }

    val success = uiState as? SharedGroupUiState.Success
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PixelIconButton(
                icon = PixelIcon.ArrowLeft,
                contentDescription = "Volver",
                onClick = onNavigateBack,
                buttonSize = 48.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = success?.group?.name?.uppercase() ?: "GRUPO",
                    style = CaprichoTheme.pixelText.title.copy(fontSize = 20.sp, lineHeight = 26.sp),
                    color = colors.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val count = success?.group?.activeMembers?.size
                if (count != null) {
                    Text(
                        text = if (count == 1) "Solo vos por ahora" else "$count personas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Invitar y salir quedan guardados acá: no hace falta verlos cada vez que se entra
            if (success != null) {
                PixelIconButton(
                    icon = PixelIcon.More,
                    contentDescription = "Opciones del grupo",
                    onClick = { showOptions = true },
                    buttonSize = 48.dp,
                )
            }
        }

        Spacer(Modifier.height(Spacing.HeaderToContent))

        when (val state = uiState) {
            is SharedGroupUiState.Loading -> SkeletonList(rows = 2, withSummary = true)

            is SharedGroupUiState.Error -> MascotMessageState(
                mood = MascotMood.Sad,
                messages = listOf("Uy, no pude abrir este grupo."),
                detail = state.message,
                action = {
                    PixelButton(text = "Reintentar", onClick = { viewModel.load() }, modifier = Modifier.fillMaxWidth())
                },
            )

            is SharedGroupUiState.Success -> GroupContent(
                group = state.group,
                myUserId = state.myUserId,
                tab = tab,
                onTabChange = { tab = it },
                onShareInvite = { share(InviteLinks.shareMessage(state.group.name, state.group.inviteCode)) },
                onOpen = viewModel::open,
                onScan = { scanning = true },
            )
        }
    }

    val group = success?.group ?: return
    val myUserId = success.myUserId

    if (scanning) {
        ReceiptScannerDialog(
            onScanned = { receipt ->
                scanning = false
                scannedReceipt = receipt
                viewModel.open(SharedGroupDialog.AddExpense)
            },
            onDismiss = { scanning = false },
        )
    }

    if (showOptions) {
        PixelSheet(title = group.name, onDismiss = { showOptions = false }) {
            InviteCode(group.inviteCode)
            SheetOption(
                icon = PixelIcon.Share,
                title = "Invitar",
                detail = "Mandá el link: al tocarlo se abre Capricho y se suma al grupo.",
                onClick = {
                    showOptions = false
                    share(InviteLinks.shareMessage(group.name, group.inviteCode))
                },
            )
            SheetOption(
                icon = PixelIcon.Exit,
                title = "Salir del grupo",
                detail = if (group.activeMembers.size == 1) "Sos la única persona: el grupo se borra." else null,
                tint = colors.error,
                onClick = {
                    showOptions = false
                    viewModel.open(SharedGroupDialog.Leave)
                },
            )
        }
    }
    when (val d = dialog) {
        SharedGroupDialog.None -> Unit
        SharedGroupDialog.AddExpense -> AddExpenseDialog(
            peopleCount = group.activeMembers.size,
            busy = busy,
            error = dialogError,
            scanned = scannedReceipt,
            onScan = { scanning = true },
            onConfirm = { title, cents -> viewModel.addExpense(title, cents, scannedReceipt?.date) },
            onDismiss = viewModel::dismissDialog,
        )
        SharedGroupDialog.AddGoal -> AddSharedGoalDialog(
            busy = busy,
            error = dialogError,
            onConfirm = viewModel::addGoal,
            onDismiss = viewModel::dismissDialog,
        )
        is SharedGroupDialog.Contribute -> ContributeDialog(
            goal = d.goal,
            busy = busy,
            error = dialogError,
            onConfirm = { viewModel.contribute(d.goal, it) },
            onDismiss = viewModel::dismissDialog,
        )
        is SharedGroupDialog.Settle -> PixelConfirmDialog(
            title = "Saldar cuentas",
            message = "¿Ya le pagaste ${d.transfer.amountCents.centsText()} a ${group.memberName(d.transfer.toUserId)}? " +
                "Se anota el pago y esa deuda queda en cero.",
            confirmText = if (busy) "Anotando..." else "Sí, ya le pagué",
            onConfirm = { viewModel.settle(d.transfer) },
            onDismiss = viewModel::dismissDialog,
            destructive = false,
            enabled = !busy,
            error = dialogError,
        )
        is SharedGroupDialog.DeleteExpense -> PixelConfirmDialog(
            title = if (d.expense.isSettlement) "Borrar pago" else "Borrar gasto",
            message = "¿Borrar \"${d.expense.label(group)}\" de ${d.expense.amountCents.centsText()}? Las cuentas se recalculan para todos.",
            confirmText = "Borrar",
            onConfirm = { viewModel.deleteExpense(d.expense) },
            onDismiss = viewModel::dismissDialog,
            enabled = !busy,
            error = dialogError,
        )
        is SharedGroupDialog.DeleteGoal -> PixelConfirmDialog(
            title = "Borrar meta",
            message = "¿Borrar \"${d.goal.title}\" y todos sus aportes? Lo ven todos los del grupo y no se puede deshacer.",
            confirmText = "Borrar",
            onConfirm = { viewModel.deleteGoal(d.goal) },
            onDismiss = viewModel::dismissDialog,
            enabled = !busy,
            error = dialogError,
        )
        SharedGroupDialog.Leave -> {
            val balance = group.balanceOf(myUserId)
            val warning = when {
                balance <= -50 -> " Todavía debés ${balance.centsText()}: la deuda sigue anotada aunque te vayas."
                balance >= 50 -> " Todavía te deben ${balance.centsText()}: la deuda sigue anotada aunque te vayas."
                else -> ""
            }
            val last = group.activeMembers.size == 1
            PixelConfirmDialog(
                title = "Salir del grupo",
                message = if (last) {
                    "Sos la última persona del grupo: al salir se borra con todos sus gastos y metas."
                } else {
                    "Vas a dejar de ver \"${group.name}\". Podés volver con el mismo código.$warning"
                },
                confirmText = if (busy) "Saliendo..." else "Salir",
                onConfirm = viewModel::leave,
                onDismiss = viewModel::dismissDialog,
                enabled = !busy,
                error = dialogError,
            )
        }
    }
}

@Composable
private fun GroupContent(
    group: SharedGroup,
    myUserId: String,
    tab: GroupTab,
    onTabChange: (GroupTab) -> Unit,
    onShareInvite: () -> Unit,
    onOpen: (SharedGroupDialog) -> Unit,
    onScan: () -> Unit,
) {
    val alone = group.activeMembers.size == 1
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(Spacing.Section),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Recién creado: lo primero es invitar
        if (alone) item(key = "invite") { InviteCard(group.inviteCode, highlighted = true, onShare = onShareInvite) }

        item(key = "summary") { SummaryCard(group, myUserId) }

        if (group.transfers.isNotEmpty()) {
            item(key = "accounts-title") { SectionTitle("Cuentas") }
            items(group.transfers, key = { "t-${it.fromUserId}-${it.toUserId}" }) { transfer ->
                TransferRow(
                    transfer = transfer,
                    group = group,
                    myUserId = myUserId,
                    onSettle = { onOpen(SharedGroupDialog.Settle(transfer)) },
                )
            }
        }

        item(key = "tabs") {
            PixelTabs(
                tabs = listOf(
                    PixelTab(GroupTab.Expenses, PixelIcon.History, "Gastos", group.expenses.count { !it.isSettlement }),
                    PixelTab(GroupTab.Goals, PixelIcon.Goals, "Metas", group.goals.size),
                ),
                selected = tab,
                onSelect = onTabChange,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        when (tab) {
            GroupTab.Expenses -> {
                item(key = "add-expense") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(
                            text = "Agregar gasto",
                            onClick = { onOpen(SharedGroupDialog.AddExpense) },
                            icon = PixelIcon.Plus,
                            showArrow = false,
                            modifier = Modifier.weight(1f),
                        )
                        // Atajo: escanear el QR de ARCA del ticket
                        PixelIconButton(
                            icon = PixelIcon.Camera,
                            contentDescription = "Escanear ticket",
                            onClick = onScan,
                            buttonSize = 52.dp,
                        )
                    }
                }
                if (group.expenses.isEmpty()) {
                    item(key = "no-expenses") { EmptyHint("Todavía no hay gastos. Cargá lo que pagaste y se reparte solo.") }
                }
                items(group.expenses, key = { it.id }) { expense ->
                    ExpenseRow(
                        expense = expense,
                        group = group,
                        isMine = expense.paidBy == myUserId,
                        onDelete = { onOpen(SharedGroupDialog.DeleteExpense(expense)) },
                    )
                }
            }

            GroupTab.Goals -> {
                item(key = "add-goal") {
                    PixelButton(
                        text = "Nueva meta",
                        onClick = { onOpen(SharedGroupDialog.AddGoal) },
                        icon = PixelIcon.Plus,
                        showArrow = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (group.goals.isEmpty()) {
                    item(key = "no-goals") { EmptyHint("Sin metas todavía. Armá una para ahorrar entre todos (un viaje, algo para la casa...).") }
                }
                items(group.goals, key = { it.id }) { goal ->
                    SharedGoalCard(
                        goal = goal,
                        group = group,
                        canDelete = goal.createdBy == myUserId,
                        onContribute = { onOpen(SharedGroupDialog.Contribute(goal)) },
                        onDelete = { onOpen(SharedGroupDialog.DeleteGoal(goal)) },
                    )
                }
            }
        }

    }
}

@Composable
private fun cardModifier(): Modifier {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    return Modifier
        .fillMaxWidth()
        .background(colors.surfaceContainerHigh, shape)
        .border(2.dp, colors.outlineVariant, shape)
        .padding(16.dp)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = CaprichoTheme.pixelText.tag.copy(fontSize = 12.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}

/** Tu saldo, lo gastado en total y el saldo de cada persona. */
@Composable
private fun SummaryCard(group: SharedGroup, myUserId: String) {
    val colors = MaterialTheme.colorScheme
    Column(cardModifier(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "TU SALDO",
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            color = colors.onSurfaceVariant,
        )
        val (text, color) = balanceTextAndColor(group.balanceOf(myUserId))
        Text(
            text = text,
            style = CaprichoTheme.pixelText.title.copy(fontSize = 20.sp, lineHeight = 26.sp),
            color = color,
        )
        Text(
            text = "Entre todos gastaron ${group.totalSpentCents.centsText()}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        if (group.activeMembers.size > 1) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant))
            group.activeMembers.forEach { member ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (member.userId == myUserId) "${member.name} (vos)" else member.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val balance = group.balanceOf(member.userId)
                    Text(
                        text = when {
                            balance >= 50 -> "+${balance.centsText()}"
                            balance <= -50 -> "−${balance.centsText()}"
                            else -> "al día"
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            balance >= 50 -> CaprichoTheme.impact.good
                            balance <= -50 -> colors.error
                            else -> colors.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferRow(transfer: Transfer, group: SharedGroup, myUserId: String, onSettle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val from = group.memberName(transfer.fromUserId)
    val to = group.memberName(transfer.toUserId)
    val amount = transfer.amountCents.centsText()
    val iPay = transfer.fromUserId == myUserId
    val text = when {
        iPay -> "Le debés $amount a $to"
        transfer.toUserId == myUserId -> "$from te debe $amount"
        else -> "$from le debe $amount a $to"
    }
    // Solo se puede saldar con alguien que sigue en el grupo
    val canSettle = iPay && group.activeMembers.any { it.userId == transfer.toUserId }
    Row(
        modifier = cardModifier(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (iPay) FontWeight.Bold else FontWeight.Normal),
            color = if (iPay) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (canSettle) {
            PixelButton(text = "Saldar", onClick = onSettle, size = PixelButtonSize.Compact, showArrow = false)
        }
    }
}

@Composable
private fun InviteCard(code: String, highlighted: Boolean, onShare: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlighted) colors.primaryContainer else colors.surfaceContainerHigh, shape)
            .border(2.dp, if (highlighted) colors.primary else colors.outlineVariant, shape)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (highlighted) "INVITÁ A ALGUIEN" else "CÓDIGO DE INVITACIÓN",
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            color = if (highlighted) colors.primary else colors.onSurfaceVariant,
        )
        Text(
            text = code,
            style = CaprichoTheme.pixelText.display.copy(fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = 4.sp),
            color = colors.onSurface,
        )
        if (highlighted) {
            Text(
                text = "Mandale el link: al tocarlo se abre Capricho y se suma al grupo.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        PixelButton(
            text = "Compartir link",
            onClick = onShare,
            variant = if (highlighted) PixelButtonVariant.Primary else PixelButtonVariant.Secondary,
            size = if (highlighted) PixelButtonSize.Regular else PixelButtonSize.Compact,
            showArrow = false,
            modifier = if (highlighted) Modifier.fillMaxWidth() else Modifier,
        )
    }
}

/** Código de invitación grande, para dictarlo si el link no anda. */
@Composable
private fun InviteCode(code: String) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHighest, shape)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "CÓDIGO DE INVITACIÓN",
            style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp),
            color = colors.onSurfaceVariant,
        )
        Text(
            text = code,
            style = CaprichoTheme.pixelText.display.copy(fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = 4.sp),
            color = colors.onSurface,
        )
    }
}

private fun SharedExpense.label(group: SharedGroup): String =
    if (isSettlement) "Pago a ${group.memberName(splitAmong.firstOrNull().orEmpty())}" else title ?: "Gasto"

@Composable
private fun ExpenseRow(expense: SharedExpense, group: SharedGroup, isMine: Boolean, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val payer = group.memberName(expense.paidBy)
    val detail = if (expense.isSettlement) {
        "$payer le pagó a ${group.memberName(expense.splitAmong.firstOrNull().orEmpty())} · ${expense.spentAt.shortDate()}"
    } else {
        val share = SharedBalanceCalculator.shares(expense.amountCents, expense.splitAmong.size.coerceAtLeast(1)).last()
        val each = if (expense.splitAmong.size > 1) " · ${share.centsText()} c/u" else ""
        "Pagó $payer · ${expense.spentAt.shortDate()}$each"
    }
    Row(
        modifier = cardModifier(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (expense.isSettlement) "Saldo de cuentas" else expense.title ?: "Gasto",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (expense.isSettlement) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = expense.amountCents.centsText(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
        )
        if (isMine) {
            PixelIconButton(
                icon = PixelIcon.Trash,
                contentDescription = "Borrar",
                onClick = onDelete,
                variant = PixelButtonVariant.Danger,
                buttonSize = 40.dp,
            )
        }
    }
}

@Composable
private fun SharedGoalCard(
    goal: SharedGoal,
    group: SharedGroup,
    canDelete: Boolean,
    onContribute: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(cardModifier(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = goal.title.uppercase(),
                style = CaprichoTheme.pixelText.title.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canDelete) {
                PixelIconButton(
                    icon = PixelIcon.Trash,
                    contentDescription = "Borrar meta",
                    onClick = onDelete,
                    variant = PixelButtonVariant.Danger,
                    buttonSize = 40.dp,
                )
            }
        }
        PixelProgressBar(
            progress = goal.progress,
            color = if (goal.isAchieved) CaprichoTheme.impact.good else colors.primary,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${goal.savedCents.centsText()} de ${goal.targetCents.centsText()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (goal.isAchieved) "¡ALCANZADA!" else "Falta ${goal.remainingCents.centsText()}",
                style = if (goal.isAchieved) CaprichoTheme.pixelText.tag else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (goal.isAchieved) CaprichoTheme.impact.good else colors.onSurface,
            )
        }
        goal.savedByMember.forEach { (userId, cents) ->
            Text(
                text = "${group.memberName(userId)} puso ${cents.centsText()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        if (!goal.isAchieved) {
            PixelButton(
                text = "Aportar",
                onClick = onContribute,
                icon = PixelIcon.Plus,
                variant = PixelButtonVariant.Secondary,
                showArrow = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AddExpenseDialog(
    peopleCount: Int,
    busy: Boolean,
    error: String?,
    onConfirm: (title: String, amountCents: Long) -> Unit,
    onDismiss: () -> Unit,
    scanned: ArcaReceipt? = null,
    onScan: (() -> Unit)? = null,
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    // Al volver del escáner se completa el monto sin borrar el nombre
    LaunchedEffect(scanned) { if (scanned != null) amountText = scanned.amountPesos.toString() }
    val amount = amountText.toLongOrNull() ?: 0L
    val valid = title.isNotBlank() && amount > 0 && !busy

    PixelDialog(
        onDismiss = onDismiss,
        title = "Gasto del grupo",
        actions = {
            PixelButton(
                text = if (busy) "Guardando..." else "Guardar gasto",
                onClick = { onConfirm(title, amount.pesosToCents()) },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        if (scanned != null) ScannedReceiptNote(scanned) else if (onScan != null) ScanTicketButton(onClick = onScan)
        PixelTextField(
            value = title,
            onValueChange = { title = it },
            label = "¿Qué pagaste?",
            placeholder = if (scanned != null) "Ej: Coto, Farmacity..." else "Ej: Super, Nafta, Alquiler...",
            maxLength = 40,
            capitalization = KeyboardCapitalization.Sentences,
        )
        PixelAmountField(value = amountText, onValueChange = { amountText = it }, label = "¿Cuánto?")
        Text(
            text = if (peopleCount > 1 && amount > 0) {
                val each = SharedBalanceCalculator.shares(amount.pesosToCents(), peopleCount).last()
                "Lo pagaste vos y se reparte entre las $peopleCount personas: ${each.centsText()} cada una."
            } else if (peopleCount > 1) {
                "Lo pagaste vos y se reparte en partes iguales entre las $peopleCount personas del grupo."
            } else {
                "Lo pagaste vos. Cuando se sumen otras personas, los gastos nuevos se reparten entre todos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogError(error)
    }
}

@Composable
private fun AddSharedGoalDialog(
    busy: Boolean,
    error: String?,
    onConfirm: (title: String, targetCents: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toLongOrNull() ?: 0L

    PixelDialog(
        onDismiss = onDismiss,
        title = "Meta del grupo",
        actions = {
            PixelButton(
                text = if (busy) "Guardando..." else "Crear meta",
                onClick = { onConfirm(title, amount.pesosToCents()) },
                enabled = title.isNotBlank() && amount > 0 && !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        PixelTextField(
            value = title,
            onValueChange = { title = it },
            label = "Nombre de la meta",
            placeholder = "Ej: Vacaciones, Heladera...",
            maxLength = 30,
            capitalization = KeyboardCapitalization.Sentences,
        )
        PixelAmountField(value = amountText, onValueChange = { amountText = it }, label = "¿Cuánto quieren juntar?")
        DialogError(error)
    }
}

private val QuickContributions = listOf(5_000L, 10_000L, 50_000L)

@Composable
private fun ContributeDialog(
    goal: SharedGoal,
    busy: Boolean,
    error: String?,
    onConfirm: (amountCents: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toLongOrNull() ?: 0L

    PixelDialog(
        onDismiss = onDismiss,
        title = "Aportar",
        actions = {
            PixelButton(
                text = when {
                    busy -> "Guardando..."
                    amount > 0 -> "Aportar $${amount.formatThousands()}"
                    else -> "Aportar"
                },
                onClick = { onConfirm(amount.pesosToCents()) },
                enabled = amount > 0 && !busy,
                icon = PixelIcon.Plus,
                showArrow = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        Text(
            text = "Para \"${goal.title}\" · falta ${goal.remainingCents.centsText()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        PixelAmountField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "¿Cuánto ponés?",
            initiallyExpanded = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickContributions.forEach { extra ->
                PixelChip(
                    text = "+${extra.formatThousands()}",
                    selected = false,
                    onClick = { amountText = amountText.plusAmount(extra) },
                )
            }
        }
        DialogError(error)
    }
}
