package com.majasociet.nafusitemobileapp.features.settings.domain.model

import android.app.UiModeManager

/**
 * The Android night mode that matches a theme choice. The system uses it to pick `values-night` resources, which is
 * the only way the splash screen, drawn before any of our code runs, can follow the in-app Light, Dark or System choice.
 */
fun ThemeMode.toNightMode(): Int = when (this) {
    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
}
