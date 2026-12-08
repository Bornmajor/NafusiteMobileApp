package com.majasociet.nafusitemobileapp.shared.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceFormatterTest {

    @Test
    fun `formats price below one thousand without separator`() {
        assertEquals("KES 950", formatPrice(950))
    }

    @Test
    fun `formats price with thousands separator`() {
        assertEquals("KES 12,500", formatPrice(12_500))
    }

    @Test
    fun `formats zero`() {
        assertEquals("KES 0", formatPrice(0))
    }
}
