package com.example.caprichoapp.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object LoginRoute

@Serializable
data object OnboardingRoute

/** Crear cuenta o ingresar con correo y contraseña (se abre desde el Login). */
@Serializable
data object AccountRoute

// ---- Pestañas de la barra inferior ----
@Serializable
data object HistoryRoute
@Serializable
data object GoalsRoute
@Serializable
data object HomeRoute
@Serializable
data object ProfileRoute
@Serializable
data object SharedRoute

// ---- Grupos compartidos ----
@Serializable
data class SharedGroupRoute(val groupId: String)

// ---- Flujo de Predicción ----
@Serializable
data object PredictCaprichoRoute

// ---- Estrategia de ahorro ----
@Serializable
data class StrategyRoute(val goalId: String)
