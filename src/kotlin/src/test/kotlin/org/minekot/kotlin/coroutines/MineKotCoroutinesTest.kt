package org.minekot.kotlin.coroutines

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.coroutines.ContinuationInterceptor
import kotlin.time.Duration.Companion.milliseconds

class MineKotCoroutinesTest {
    @Test
    fun `cancellable catching captures failure and rethrows cancellation`() = runTest {
        val result = runCatchingCancellable {
            error("boom")
        }
        assertTrue(result.isFailure)

        var threwCancellation = false
        try {
            runCatchingCancellable {
                throw CancellationException("cancelled")
            }
        } catch (_: CancellationException) {
            threwCancellation = true
        }
        assertTrue(threwCancellation)
    }

    @Test
    fun `launch catching helper routes failure`() = runTest {
        var captured = false
        val job = launchCatching(onFailure = { captured = true }) {
            error("boom")
        }

        job.join()

        assertTrue(captured)
    }

    @Test
    fun `timeout result captures timeout`() = runTest {
        val result = withTimeoutResult(1.milliseconds) {
            delay(10.milliseconds)
            "minekot"
        }

        assertTrue(result.isFailure)
    }

    @Test
    fun `supervisor helper keeps sibling alive`() = runTest {
        var siblingCompleted = false
        val failing = launchSupervised(onFailure = {}) {
            error("boom")
        }
        val sibling = launch {
            siblingCompleted = true
        }

        failing.join()
        sibling.join()

        assertTrue(siblingCompleted)
    }

    @Test
    fun `flow result helper captures emitted values and failure`() = runTest {
        val values = flow {
            emit("minekot")
            error("boom")
        }.asResultFlow().toList()

        assertEquals("minekot", values.first().getOrThrow())
        assertTrue(values.last().isFailure)
    }

    @Test
    fun `managed scope closes backing job`() = runTest {
        val managed = managedScope(coroutineContext[ContinuationInterceptor] as kotlinx.coroutines.CoroutineDispatcher)

        managed.close()

        assertFalse(managed.scope.coroutineContext[Job]!!.isActive)
    }

    @Test
    fun `retry helper retries until success`() = runTest {
        var attempts = 0
        val result = retry(attempts = 3) {
            attempts += 1
            if (attempts < 2) error("again")
            "minekot"
        }

        assertEquals("minekot", result.getOrThrow())
        assertEquals(2, attempts)
    }

    @Test
    fun `parallel map preserves input order`() = runTest {
        val result = listOf(1, 2, 3).mapParallel(parallelism = 2) { value ->
            value * 2
        }

        assertEquals(listOf(2, 4, 6), result)
    }
}
