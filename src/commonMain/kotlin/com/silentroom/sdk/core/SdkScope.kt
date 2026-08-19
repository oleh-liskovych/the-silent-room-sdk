package com.silentroom.sdk.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.coroutines.CoroutineContext

/**
 * The scope the SDK's own long-lived work runs in — the socket connection and the state stores that
 * follow it. A [SupervisorJob] keeps one failing collector from tearing the rest down.
 *
 * Owned by the client facade; [close] ends everything the SDK started.
 */
internal class SdkScope : CoroutineScope {

    private val job = SupervisorJob()

    override val coroutineContext: CoroutineContext = job + Dispatchers.Default

    fun close() {
        cancel()
    }
}