package com.majasociet.nafusitemobileapp.features.addresses.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.AddressRepository
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Address
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import com.majasociet.nafusitemobileapp.shared.connectivity.ConnectivityRepository
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Shows the saved addresses and handles delete and "make default". The list updates live. */
@HiltViewModel
class AddressesViewModel @Inject constructor(
    private val repository: AddressRepository,
    private val connectivity: ConnectivityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AddressesState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<AddressesEffect>()

    /** One-time effects for the screen, such as a toast. */
    val effects: Flow<AddressesEffect> = _effects.flow

    private var observeJob: Job? = null

    init {
        observe()
        viewModelScope.launch {
            connectivity.observeIsOnline().collect { online -> _state.update { it.copy(isOffline = !online) } }
        }
    }

    /** Starts loading again after a failure. */
    fun retry() = observe()

    /** @param address the address the customer wants to delete; asks for confirmation first */
    fun onDeleteRequested(address: Address) = _state.update { it.copy(pendingDelete = address) }

    /** The customer backed out of deleting. */
    fun onDeleteDismissed() = _state.update { it.copy(pendingDelete = null) }

    /** The customer confirmed: deletes the pending address. */
    fun onDeleteConfirmed() {
        val address = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            repository.delete(address.id).report()
        }
    }

    /** @param id id of the address to make the default */
    fun onSetDefault(id: String) {
        viewModelScope.launch {
            repository.setDefault(id).report()
        }
    }

    /** Tells the customer about a failure, or that a change is saved and waiting for the connection. */
    private suspend fun Result<WriteOutcome>.report() {
        onSuccess { if (it == WriteOutcome.QUEUED) _effects.send(AddressesEffect.ShowMessage(SAVED_OFFLINE_MESSAGE)) }
        onFailure { _effects.send(AddressesEffect.ShowMessage(it.userMessage)) }
    }

    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeAddresses()
                .catch { exception -> _state.update { it.copy(isLoading = false, error = exception.userMessage) } }
                .collect { list -> _state.update { it.copy(isLoading = false, error = null, addresses = list) } }
        }
    }
}
