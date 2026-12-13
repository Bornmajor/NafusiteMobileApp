package com.majasociet.nafusitemobileapp.features.settings.domain.model

/** How the app picks its colours: follow the phone, or always light or dark. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        /** Parses the stored text, falling back to [SYSTEM] for anything missing or unrecognised. */
        fun fromValue(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
