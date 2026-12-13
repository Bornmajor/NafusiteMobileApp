package com.majasociet.nafusitemobileapp.features.profile.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {
    @Test
    fun `one name gives one letter`() {
        assertEquals("A", initialsOf("Amina", ""))
        assertEquals("A", initialsOf("amina", "  "))
    }

    @Test
    fun `first and last name give two letters`() {
        assertEquals("AO", initialsOf("Amina", "Otieno"))
        assertEquals("OM", initialsOf("osborne", "mangaro"))
    }

    @Test
    fun `only the first two names count`() {
        assertEquals("MA", initialsOf("Mary Anne", "Wanjiru"))
        assertEquals("MW", initialsOf("Mary", "Wanjiru Kamau"))
    }

    @Test
    fun `extra spaces and symbols are ignored`() {
        assertEquals("AO", initialsOf("  Amina ", "  Otieno "))
        assertEquals("AO", initialsOf("(Amina)", "'Otieno"))
    }

    @Test
    fun `no name gives nothing`() {
        assertEquals("", initialsOf("", ""))
        assertEquals("", initialsOf("  ", " "))
    }

    @Test
    fun `only a last name still gives its letter`() {
        assertEquals("O", initialsOf("", "Otieno"))
    }
}
