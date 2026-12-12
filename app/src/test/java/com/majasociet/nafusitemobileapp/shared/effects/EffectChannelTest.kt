package com.majasociet.nafusitemobileapp.shared.effects

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EffectChannelTest {

    @Test
    fun `an effect sent before anyone collects is delivered later`() = runTest {
        val effects = EffectChannel<String>()

        effects.send("Added to cart")

        effects.flow.test {
            assertEquals("Added to cart", awaitItem())
        }
    }

    @Test
    fun `effects arrive in the order they were sent`() = runTest {
        val effects = EffectChannel<Int>()
        effects.send(1)
        effects.send(2)
        effects.send(3)

        effects.flow.test {
            assertEquals(1, awaitItem())
            assertEquals(2, awaitItem())
            assertEquals(3, awaitItem())
        }
    }

    @Test
    fun `each effect is delivered only once`() = runTest {
        val effects = EffectChannel<String>()
        effects.send("once")

        effects.flow.test {
            assertEquals("once", awaitItem())
            expectNoEvents()
        }
        effects.flow.test {
            expectNoEvents()
        }
    }
}
