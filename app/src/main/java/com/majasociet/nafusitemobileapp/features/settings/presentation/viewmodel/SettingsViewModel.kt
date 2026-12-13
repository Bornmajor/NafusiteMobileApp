package com.majasociet.nafusitemobileapp.features.settings.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import com.majasociet.nafusitemobileapp.features.settings.domain.repository.SettingsRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One-time events of the settings screens. */
sealed interface SettingsEffect {
    /** @param text message to show, such as a failure to save */
    data class ShowMessage(val text: String) : SettingsEffect
}

/**
 * UI state of the settings.
 *
 * @param themeMode the chosen theme, or null until it has been read from the phone
 */
data class SettingsState(val themeMode: ThemeMode? = null)

/** Reads and changes the app settings kept on the phone. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<SettingsState> = repository.themeMode
        .map { SettingsState(themeMode = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState())

    private val _effects = EffectChannel<SettingsEffect>()

    /** One-time effects for the screen. */
    val effects: Flow<SettingsEffect> = _effects.flow

    /** @param mode the theme the customer picked; saved on the phone and applied straight away */
    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode).onFailure { _effects.send(SettingsEffect.ShowMessage(it.userMessage)) }
        }
    }
}
