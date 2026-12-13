package com.majasociet.nafusitemobileapp.shared.connectivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Feeds the connection strip shown at the top of every screen. */
@HiltViewModel
class ConnectionViewModel @Inject constructor(
    connectivity: ConnectivityRepository,
) : ViewModel() {

    /** What the strip shows now. */
    val banner: StateFlow<ConnectionBannerState> = connectivity.observeIsOnline()
        .toBannerState()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ConnectionBannerState.HIDDEN)
}
