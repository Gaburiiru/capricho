package com.example.caprichoapp

import com.example.caprichoapp.core.platform.AppSounds
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.caprichoapp.core.platform.LocalClickFeedback
import com.example.caprichoapp.core.platform.rememberClickFeedback
import com.example.caprichoapp.core.prefs.AppPreferences
import androidx.compose.ui.Modifier
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.di.appModule
import com.example.caprichoapp.core.navigation.AppNavHost
import org.koin.compose.KoinApplication

@Composable
fun App() {
    KoinApplication(application = {
        modules(appModule)
    }) {
        CaprichoTheme {
            // Vibración y "blip" al tocar botones; el sonido se apaga desde Perfil
            val soundEnabled by AppPreferences.soundEnabled.collectAsState()
            val feedback = rememberClickFeedback(soundEnabled)
            // "Salió bien" y "se borró" los avisan los ViewModels al terminar cada acción
            LaunchedEffect(feedback) { AppSounds.events.collect { feedback.play(it) } }
            CompositionLocalProvider(LocalClickFeedback provides feedback) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppNavHost()
                }
            }
        }
    }
}
