package com.majasociet.nafusitemobileapp.shared.firebase

import com.google.android.gms.tasks.Task
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WriteOutcomeTest {

    @Before
    fun setUp() = mockkStatic("kotlinx.coroutines.tasks.TasksKt")

    @After
    fun tearDown() = unmockkStatic("kotlinx.coroutines.tasks.TasksKt")

    @Test
    fun `a write the server confirms is synced`() = runTest {
        val task: Task<Void> = mockk()
        coEvery { task.await() } returns mockk()

        assertEquals(WriteOutcome.SYNCED, task.awaitOrQueue())
    }

    @Test
    fun `a write that is never confirmed is queued after the timeout`() = runTest {
        val task: Task<Void> = mockk()
        coEvery { task.await() } coAnswers { awaitCancellation() }

        assertEquals(WriteOutcome.QUEUED, task.awaitOrQueue())
        assertTrue(testScheduler.currentTime >= SERVER_ACK_TIMEOUT_MS)
    }

    @Test
    fun `a write the server refuses in time is a failure, not queued`() = runTest {
        val task: Task<Void> = mockk()
        coEvery { task.await() } throws IllegalStateException("Permission denied")

        val result = runCatching { task.awaitOrQueue() }

        assertTrue(result.isFailure)
    }
}
