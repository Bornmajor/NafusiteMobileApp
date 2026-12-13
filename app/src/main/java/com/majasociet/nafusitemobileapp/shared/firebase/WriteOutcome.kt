package com.majasociet.nafusitemobileapp.shared.firebase

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** How a write to Firebase ended from the customer's point of view. */
enum class WriteOutcome {
    /** The server confirmed the change. */
    SYNCED,

    /** The change is saved on the phone and will reach the server when the connection returns. */
    QUEUED,
}

/** How long to wait for the server before treating a write as queued. */
const val SERVER_ACK_TIMEOUT_MS = 3_000L

/**
 * Waits for the server to confirm a write, but only for [timeoutMs].
 *
 * Firebase applies a write to the phone's own copy straight away, so lists already show it. The task only
 * completes once the server confirms, which can take forever offline. Waiting that long would leave a Save
 * button spinning, so after the timeout the write counts as queued. If the server later refuses it, the local
 * copy reverts by itself.
 *
 * @param timeoutMs how long to wait for the server
 * @return [WriteOutcome.SYNCED] if the server answered in time, otherwise [WriteOutcome.QUEUED]; a refusal that
 * arrives in time is thrown
 */
suspend fun Task<Void>.awaitOrQueue(timeoutMs: Long = SERVER_ACK_TIMEOUT_MS): WriteOutcome =
    // A Void task succeeds with null, so the block returns true to tell success from a timeout
    if (withTimeoutOrNull(timeoutMs) { await(); true } == true) WriteOutcome.SYNCED else WriteOutcome.QUEUED
