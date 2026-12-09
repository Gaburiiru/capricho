package com.example.caprichoapp.feature.profile

import com.example.caprichoapp.core.prefs.AppPreferences
import com.example.caprichoapp.core.designsystem.pixel.PixelSwitch
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.components.AvatarPickerSheet
import com.example.caprichoapp.core.designsystem.components.AvatarFrame
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.caprichoapp.core.designsystem.components.LowSalaryConfirmDialog
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.pixel.PixelAmountField
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.core.util.formatThousands
import com.example.caprichoapp.domain.model.Profile
import com.example.caprichoapp.domain.validation.SalaryError
import com.example.caprichoapp.domain.validation.TextError
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileScreen(
    profile: Profile?,
    onProfileSaved: (Profile) -> Unit,
    onSignOut: () -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val cardShape = remember { PixelCutShape(3.dp) }
    val avatar by AppPreferences.avatar.collectAsState()
    val soundEnabled by AppPreferences.soundEnabled.collectAsState()
    var pickingAvatar by remember { mutableStateOf(false) }

    if (pickingAvatar) {
        AvatarPickerSheet(
            current = avatar,
            onSave = {
                AppPreferences.setAvatar(it)
                pickingAvatar = false
            },
            onDismiss = { pickingAvatar = false },
        )
    }

    LaunchedEffect(profile) {
        viewModel.initFromProfile(profile)
    }

    state.lowSalaryToConfirm?.let { low ->
        LowSalaryConfirmDialog(
            salary = low,
            onConfirm = { viewModel.onConfirmLowSalary(onProfileSaved) },
            onDismiss = viewModel::onDismissLowSalary,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Section),
    ) {
        // Avatar propio (Capi ya aparece en el resto de la app). Al editar se achica para que entre "Guardar"
        AvatarFrame(
            avatar = avatar,
            size = if (state.isEditing) 72.dp else 116.dp,
            onEdit = { pickingAvatar = true },
        )

        if (!state.isEditing) {
            if (profile != null) {
                Text(
                    text = profile.shownName.uppercase(),
                    style = CaprichoTheme.pixelText.title.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh, cardShape)
                        .border(3.dp, colors.outline, cardShape)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = "SUELDO MENSUAL",
                        style = CaprichoTheme.pixelText.tag,
                        color = colors.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$ ${profile.monthlySalary.toLong().formatThousands()}",
                        style = CaprichoTheme.pixelText.display.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = colors.onSurface,
                    )
                }

                // Ajustes del teléfono
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh, cardShape)
                        .border(3.dp, colors.outline, cardShape)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PixelIconImage(
                        icon = if (soundEnabled) PixelIcon.SoundOn else PixelIcon.SoundOff,
                        tint = if (soundEnabled) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.width(22.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "SONIDO",
                            style = CaprichoTheme.pixelText.tag,
                            color = colors.primary,
                        )
                        Text(
                            text = "Blip al tocar botones. No suena con el teléfono en silencio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    PixelSwitch(checked = soundEnabled, onCheckedChange = AppPreferences::setSoundEnabled)
                }

                Spacer(Modifier.height(Spacing.ContentToActions - Spacing.Section))

                PixelButton(
                    text = "Editar mi perfil",
                    onClick = { viewModel.startEditing(profile) },
                    icon = PixelIcon.Edit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PixelTextButton(text = "Cerrar sesión", onClick = onSignOut)
        } else {
            // Modo edición
            Text(
                text = "EDITAR MI PERFIL",
                style = CaprichoTheme.pixelText.title.copy(fontSize = 20.sp),
                color = colors.primary,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHigh, cardShape)
                    .border(3.dp, colors.outline, cardShape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    PixelTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre completo",
                        placeholder = "Tu nombre real",
                    )
                    state.nameError?.let { err ->
                        val msg = when (err) {
                            TextError.BLANK -> "El nombre no puede estar vacío."
                            TextError.TOO_LONG -> "El nombre es demasiado largo."
                        }
                        Text(msg, color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Column {
                    PixelTextField(
                        value = state.nickname,
                        onValueChange = viewModel::onNicknameChange,
                        label = "Apodo (opcional)",
                        placeholder = "Cómo querés que te llame Capi",
                    )
                    state.nicknameError?.let { err ->
                        val msg = when (err) {
                            TextError.BLANK -> ""
                            TextError.TOO_LONG -> "El apodo es demasiado largo."
                        }
                        if (msg.isNotEmpty()) {
                            Text(msg, color = colors.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Column {
                    PixelAmountField(
                        value = state.salary,
                        onValueChange = viewModel::onSalaryChange,
                        label = "Sueldo mensual ($)",
                        // Teclado plegado: se abre con "Editar" y la pantalla no arranca larguísima
                        initiallyExpanded = false,
                    )
                    state.salaryError?.let { err ->
                        val msg = when (err) {
                            SalaryError.INVALID, SalaryError.NOT_POSITIVE -> "Ingresá un sueldo válido mayor a 0."
                            SalaryError.TOO_LARGE -> "El sueldo supera el máximo permitido."
                        }
                        Text(msg, color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                state.saveError?.let { err ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.errorContainer, PixelCutShape(2.dp))
                            .padding(10.dp),
                    ) {
                        Text(err, color = colors.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.ContentToActions - Spacing.Section),
                verticalArrangement = Arrangement.spacedBy(Spacing.ButtonGap),
            ) {
                PixelButton(
                    text = if (state.isSaving) "Guardando..." else "Guardar cambios",
                    onClick = { viewModel.onSave(onProfileSaved) },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )

                PixelTextButton(
                    text = "Cancelar",
                    onClick = { viewModel.cancelEditing(profile) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
