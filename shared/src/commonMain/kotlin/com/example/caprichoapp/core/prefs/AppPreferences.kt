package com.example.caprichoapp.core.prefs

import com.example.caprichoapp.domain.model.PixelAvatar
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias que viven solo en este teléfono: el avatar elegido y si suenan los botones.
 * No van a Supabase porque son gustos del dispositivo y no hace falta una migración.
 */
object AppPreferences {
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_AVATAR = "pixel_avatar"

    private val settings: Settings by lazy { Settings() }

    private val _soundEnabled by lazy { MutableStateFlow(settings.getBoolean(KEY_SOUND, true)) }
    val soundEnabled: StateFlow<Boolean> get() = _soundEnabled.asStateFlow()

    private val _avatar by lazy { MutableStateFlow(PixelAvatar.fromKey(settings.getStringOrNull(KEY_AVATAR))) }
    val avatar: StateFlow<PixelAvatar> get() = _avatar.asStateFlow()

    fun setSoundEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_SOUND, enabled)
        _soundEnabled.value = enabled
    }

    fun setAvatar(avatar: PixelAvatar) {
        settings.putString(KEY_AVATAR, avatar.key)
        _avatar.value = avatar
    }
}
