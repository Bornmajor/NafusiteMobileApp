package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Makes a form scrollable and keeps it clear of the on-screen keyboard, so a focused field and the
 * content below it can always be reached.
 *
 * The app draws edge to edge, so the window is not resized for the keyboard and a screen has to make room
 * itself. Apply this to the form's column. Do not stack it on a parent that already pads for the keyboard
 * (for example `safeDrawingPadding()`), or the space is counted twice: pass `withImePadding = false` there.
 *
 * @param withImePadding whether to also pad for the keyboard; false when a parent already does
 * @return the modifier with scrolling (and keyboard padding) added
 */
@Composable
fun Modifier.formScroll(withImePadding: Boolean = true): Modifier {
    val scrollState = rememberScrollState()
    val padded = if (withImePadding) this.imePadding() else this
    return padded.verticalScroll(scrollState)
}
