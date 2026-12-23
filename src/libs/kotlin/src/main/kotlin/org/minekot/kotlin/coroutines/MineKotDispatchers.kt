package org.minekot.kotlin.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.ContinuationInterceptor

/**
 * Requires that the current coroutine is executing on [expected].
 *
 * @param expected Expected dispatcher.
 */
suspend fun requireDispatcher(expected: CoroutineDispatcher) {
    require(currentCoroutineContext()[ContinuationInterceptor] == expected) {
        "Coroutine is running on the wrong dispatcher."
    }
}
