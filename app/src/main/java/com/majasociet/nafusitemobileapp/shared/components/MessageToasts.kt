package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import kotlinx.coroutines.flow.Flow

/**
 * Shows each message from a ViewModel as a toast while this composable is on screen.
 */
@Composable
fun MessageToasts(messages: Flow<String>) {
    val context = LocalContext.current
    LaunchedEffect(messages) {
        messages.collect { ToastUtils.show(context, it) }
    }
}
