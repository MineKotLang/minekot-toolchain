package org.minekot.kotlin.coroutines

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.minekot.kotlin.common.isUnrecoverable

/**
 * Converts this flow into a flow of [Result] values, rethrowing fatal JVM errors.
 *
 * @return Result flow.
 */
fun <Value> Flow<Value>.asResultFlow(): Flow<Result<Value>> =
    map { value -> Result.success(value) }
        .catch { cause ->
            if (cause.isUnrecoverable()) {
                throw cause
            }
            emit(Result.failure(cause))
        }

/**
 * Collects this flow and captures non-cancellation failures in [Result].
 *
 * @param collector Value collector.
 * @return Collection result.
 */
suspend fun <Value> Flow<Value>.collectResult(collector: suspend (Value) -> Unit): Result<Unit> =
    runCatchingCancellable {
        collect { value ->
            collector(value)
        }
    }
