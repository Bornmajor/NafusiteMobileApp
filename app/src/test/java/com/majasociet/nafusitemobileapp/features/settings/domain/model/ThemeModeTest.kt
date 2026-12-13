package com.majasociet.nafusitemobileapp.features.settings.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `stored names are parsed`() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromValue(it.name)) }
    }

    @Test
    fun `missing or unknown values fall back to system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("PURPLE"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue(""))
    }
}
