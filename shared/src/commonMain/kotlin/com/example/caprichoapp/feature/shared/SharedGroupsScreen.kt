package com.example.caprichoapp.feature.shared

import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.text.style.TextOverflow
import com.example.caprichoapp.core.designsystem.components.SkeletonList
import com.example.caprichoapp.core.designsystem.components.SheetOption
import com.example.caprichoapp.core.designsystem.components.PixelSheet
import com.example.caprichoapp.core.designsystem.components.AddButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonSize
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.core.invite.InviteInbox
import com.example.caprichoapp.core.invite.InviteLinks
import com.example.caprichoapp.core.network.ReconnectEffect
import com.example.caprichoapp.domain.model.InvitePreview
import com.example.caprichoapp.domain.model.SharedGroup
import org.koin.compose.viewmodel.koinViewModel

/** Pestaña "Compartidos": los grupos del usuario, crear uno o unirse con un código. */
@Composable
fun SharedGroupsScreen(
    onOpenGroup: (String) -> Unit,
    viewModel: SharedGroupsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val dialogError by viewModel.dialogError.collectAsStateWithLifecycle()
    val currentOnOpenGroup by rememberUpdatedState(onOpenGroup)

    LaunchedEffect(viewModel) {
        viewModel.openGroup.collect { currentOnOpenGroup(it) }
    }
    // Invitación que llegó por link. La toma la pantalla (no el ViewModel) para que solo se
    // consuma cuando Compartidos está visible: el ViewModel sigue vivo con la pestaña en segundo plano.
    val pendingInvite by InviteInbox.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingInvite) {
        if (pendingInvite != null) InviteInbox.consume()?.let(viewModel::lookUpInvite)
    }
    // Al volver de un grupo (gastos nuevos, saliste) los saldos de la lista se actualizan
    var showAddOptions by remember { mutableStateOf(false) }
    // Los saldos cambian cuando otros cargan gastos: se actualizan al volver a la app y cada tanto
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.load(silent = true)
                delay(30_000)
            }
        }
    }
    ReconnectEffect { viewModel.load(silent = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Es el título más largo de la barra: en pantallas chicas se achica en vez de partirse
                Text(
                    text = "COMPARTIDOS",
                    style = CaprichoTheme.pixelText.title.copy(fontSize = 22.sp),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp),
                )
                Text(
                    text = "Gastos y metas en grupo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(12.dp))
            // Sin grupos ya están los botones grandes de "Crear un grupo" y "Unirme con código"
            val currentState = uiState
            AddButton(
                contentDescription = "Crear o unirme a un grupo",
                onClick = { showAddOptions = true },
                visible = currentState is SharedGroupsUiState.Success && currentState.groups.isNotEmpty(),
            )
        }

        Spacer(Modifier.height(Spacing.HeaderToContent))

        when (val state = uiState) {
            is SharedGroupsUiState.Loading -> SkeletonList(rows = 3)

            is SharedGroupsUiState.Error -> MascotMessageState(
                mood = MascotMood.Sad,
                messages = listOf("Uy, no pude traer tus grupos."),
                detail = "Revisá tu conexión y probá de nuevo.",
                action = {
                    PixelButton(text = "Reintentar", onClick = { viewModel.load() }, modifier = Modifier.fillMaxWidth())
                },
            )

            is SharedGroupsUiState.Success -> if (state.groups.isEmpty()) {
                MascotMessageState(
                    mood = MascotMood.Happy,
                    messages = listOf(
                        "Todavía no estás en ningún grupo.",
                        "Creá uno y compartí el link de invitación.",
                        "O sumate al de alguien con su código.",
                    ),
                    action = {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.ButtonGap)) {
                            PixelButton(
                                text = "Crear un grupo",
                                onClick = viewModel::onCreateClick,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PixelButton(
                                text = "Unirme con código",
                                onClick = viewModel::onJoinClick,
                                variant = PixelButtonVariant.Secondary,
                                showArrow = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(Spacing.Section),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.groups, key = { it.id }) { group ->
                        GroupCard(group = group, myUserId = state.myUserId, onClick = { onOpenGroup(group.id) })
                    }
                }
            }
        }
    }

    // El "+" pregunta primero: crear uno nuevo o sumarse al de alguien
    if (showAddOptions) {
        PixelSheet(title = "Nuevo grupo", onDismiss = { showAddOptions = false }) {
            SheetOption(
                icon = PixelIcon.Plus,
                title = "Crear un grupo",
                detail = "Armás uno y mandás el link de invitación.",
                onClick = {
                    showAddOptions = false
                    viewModel.onCreateClick()
                },
            )
            SheetOption(
                icon = PixelIcon.Code,
                title = "Unirme con código",
                detail = "Te sumás al grupo de alguien con su código de 6 letras.",
                onClick = {
                    showAddOptions = false
                    viewModel.onJoinClick()
                },
            )
        }
    }

    when (val d = dialog) {
        SharedGroupsDialog.None -> Unit
        SharedGroupsDialog.Create -> CreateGroupDialog(
            busy = busy,
            error = dialogError,
            onConfirm = viewModel::createGroup,
            onDismiss = viewModel::dismissDialog,
        )
        is SharedGroupsDialog.Join -> JoinGroupDialog(
            initialCode = d.initialCode,
            busy = busy,
            error = dialogError,
            onConfirm = viewModel::lookUpInvite,
            onDismiss = viewModel::dismissDialog,
        )
        is SharedGroupsDialog.ConfirmJoin -> ConfirmJoinDialog(
            preview = d.preview,
            busy = busy,
            error = dialogError,
            onConfirm = { viewModel.confirmJoin(d.code) },
            onBack = { viewModel.backToJoin(d.code) },
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun GroupCard(group: SharedGroup, myUserId: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    val balance = group.balanceOf(myUserId)
    val memberCount = group.activeMembers.size

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = group.name.uppercase(),
                style = CaprichoTheme.pixelText.title.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (memberCount == 1) "Solo vos · invitá a alguien" else "$memberCount personas",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            BalanceLine(balance)
        }
        PixelIconImage(
            icon = PixelIcon.ArrowRight,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(width = 10.dp, height = 12.dp),
        )
    }
}

/** "Te deben $X" en verde, "Debés $X" en rojo o "Estás al día". */
@Composable
internal fun BalanceLine(balanceCents: Long, modifier: Modifier = Modifier) {
    val (text, color) = balanceTextAndColor(balanceCents)
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = color,
        modifier = modifier,
    )
}

@Composable
internal fun balanceTextAndColor(balanceCents: Long): Pair<String, Color> = when {
    // Menos de 50 centavos se redondea a $0: se considera al día
    balanceCents >= 50 -> "Te deben ${balanceCents.centsText()}" to CaprichoTheme.impact.good
    balanceCents <= -50 -> "Debés ${balanceCents.centsText()}" to MaterialTheme.colorScheme.error
    else -> "Estás al día" to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun CreateGroupDialog(
    busy: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    PixelDialog(
        onDismiss = onDismiss,
        title = "Nuevo grupo",
        actions = {
            PixelButton(
                text = if (busy) "Creando..." else "Crear grupo",
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        PixelTextField(
            value = name,
            onValueChange = { name = it },
            label = "Nombre del grupo",
            placeholder = "Ej: Depto, Viaje a Bariloche...",
            maxLength = 40,
            capitalization = KeyboardCapitalization.Sentences,
        )
        Text(
            text = "Después te doy un link para invitar a los demás.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogError(error)
    }
}

@Composable
private fun JoinGroupDialog(
    initialCode: String,
    busy: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember(initialCode) { mutableStateOf(initialCode) }
    PixelDialog(
        onDismiss = onDismiss,
        title = "Unirme a un grupo",
        actions = {
            PixelButton(
                text = if (busy) "Buscando..." else "Buscar grupo",
                onClick = { onConfirm(code) },
                enabled = code.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "Cancelar", onClick = onDismiss)
        },
    ) {
        PixelTextField(
            value = code,
            onValueChange = { code = it },
            label = "Código de invitación",
            placeholder = "Ej: K7Q2MX",
            // Entra también el link entero si lo pegan
            maxLength = 80,
            capitalization = KeyboardCapitalization.Characters,
            isError = error != null,
        )
        Text(
            text = "Son ${InviteLinks.CODE_LENGTH} letras y números. Está en el mensaje de invitación; también podés pegar el link.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogError(error)
    }
}

@Composable
private fun ConfirmJoinDialog(
    preview: InvitePreview,
    busy: Boolean,
    error: String?,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    PixelDialog(
        onDismiss = onDismiss,
        title = "Te invitaron",
        actions = {
            PixelButton(
                text = if (busy) "Uniéndome..." else "Unirme al grupo",
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            PixelTextButton(text = "No, gracias", onClick = onBack)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainerHighest, PixelCutShape(3.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = preview.name.uppercase(),
                style = CaprichoTheme.pixelText.title.copy(fontSize = 18.sp, lineHeight = 24.sp),
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (preview.memberCount == 1) "1 persona" else "${preview.memberCount} personas",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        Text(
            text = "Al unirte, los demás van a ver tu nombre y los gastos y aportes que cargues en este grupo.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogError(error)
    }
}

@Composable
internal fun DialogError(error: String?) {
    if (error == null) return
    Text(
        text = error,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
