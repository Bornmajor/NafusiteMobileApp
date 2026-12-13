package com.majasociet.nafusitemobileapp.features.settings.domain.model

import android.app.UiModeManager
import org.junit.Assert.assertEquals
import org.junit.Test

class NightModeTest {
    @Test
    fun `each theme choice maps to its Android night mode`() {
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, ThemeMode.SYSTEM.toNightMode())
        assertEquals(UiModeManager.MODE_NIGHT_NO, ThemeMode.LIGHT.toNightMode())
        assertEquals(UiModeManager.MODE_NIGHT_YES, ThemeMode.DARK.toNightMode())
    }
}
