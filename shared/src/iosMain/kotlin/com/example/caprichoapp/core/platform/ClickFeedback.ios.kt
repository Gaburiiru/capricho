package com.example.caprichoapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

/**
 * Sonidos cortos del sistema: iOS no los reproduce si el interruptor de silencio está activado.
 * Sin verificar en un iPhone: puede que haya que cambiar los números por otros sonidos.
 */
private const val SOUND_BLIP = 1104u     // click de teclado
private const val SOUND_SUCCESS = 1057u  // "tink"
private const val SOUND_DELETE = 1155u   // tecla de borrar

@Composable
actual fun rememberClickFeedback(soundEnabled: Boolean): ClickFeedback {
    val sound = rememberUpdatedState(soundEnabled)
    return remember {
        val light = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
        val notification = UINotificationFeedbackGenerator()
        ClickFeedback { sfx ->
            when (sfx) {
                Sfx.Success -> notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
                else -> light.impactOccurred()
            }
            if (sound.value) {
                AudioServicesPlaySystemSound(
                    when (sfx) {
                        Sfx.Blip -> SOUND_BLIP
                        Sfx.Success -> SOUND_SUCCESS
                        Sfx.Delete -> SOUND_DELETE
                    },
                )
            }
        }
    }
}
