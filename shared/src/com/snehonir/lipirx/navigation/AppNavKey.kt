package com.snehonir.lipirx.navigation

import kotlinx.serialization.Serializable

/**
 * Base navigation key interface for Jetpack Navigation 3 router.
 */
sealed interface NavKey

/**
 * Type-safe destination navigation keys representing primary feature screens.
 */
@Serializable
sealed interface AppNavKey : NavKey {
    /** Maps destination key to route string. */
    fun toRouteString(): String = when (this) {
        Home -> "home"
        ImagePreview -> "image_preview"
        Results -> "results"
        History -> "history"
        Telemetry -> "telemetry"
        Settings -> "settings"
    }

    companion object {
        /** Maps route string back to [AppNavKey] destination. */
        fun fromRouteString(route: String): AppNavKey = when (route) {
            "image_preview" -> ImagePreview
            "results" -> Results
            "history" -> History
            "telemetry" -> Telemetry
            "settings" -> Settings
            else -> Home
        }
    }

    /** Home prescription scan screen destination. */
    @Serializable
    data object Home : AppNavKey

    /** Fullscreen prescription image preview destination. */
    @Serializable
    data object ImagePreview : AppNavKey

    /** Interactive prescription results and pharmacist review destination. */
    @Serializable
    data object Results : AppNavKey

    /** Prescription scan history destination. */
    @Serializable
    data object History : AppNavKey

    /** AgentOps forensic telemetry dashboard destination. */
    @Serializable
    data object Telemetry : AppNavKey

    /** AI provider configurations and settings destination. */
    @Serializable
    data object Settings : AppNavKey
}
