package org.minekot.kotlin.coroutines

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.minekot.kotlin.common.isUnrecoverable
import kotlin.reflect.KClass
import kotlin.time.Duration

/**
 * Captures failures from [block] in a [Result], always rethrowing cancellation and fatal JVM errors.
 *
 * @param block Operation to execute.
 * @return Successful result or captured failure.
 */
suspend inline fun <Value> runCatchingCancellable(block: suspend () -> Value): Result<Value> =
    try {
        Result.success(block())
    } catch (failure: Throwable) {
        if (failure.isUnrecoverable()) {
            throw failure
        }
        Result.failure(failure)
    }

/**
 * Captures only declared [recoverableExceptions] from [block] in a [Result], rethrowing cancellation,
 * fatal JVM errors, and undeclared exceptions.
 *
 * @param recoverableExceptions Exception types that represent recoverable outcomes.
 * @param block Operation to execute.
 * @return Successful result or declared recoverable failure.
 */
suspend inline fun <Value> runCatchingTyped(
    vararg recoverableExceptions: KClass<out Throwable>,
    block: suspend () -> Value,
): Result<Value> {
    require(recoverableExceptions.isNotEmpty()) {
        "At least one recoverable exception type is required."
    }
    return try {
        Result.success(block())
    } catch (failure: Throwable) {
        if (failure.isUnrecoverable() || recoverableExceptions.none { type -> type.isInstance(failure) }) {
            throw failure
        }
        Result.failure(failure)
    }
}

/**
 * Runs [block] with a [timeout] and captures [TimeoutCancellationException] (and non-fatal failures) in [Result],
 * while preserving external coroutine cancellation.
 *
 * @param timeout Maximum duration to wait.
 * @param block Operation to execute.
 * @return Successful value or captured failure.
 */
suspend inline fun <Value> withTimeoutResult(
    timeout: Duration,
    crossinline block: suspend () -> Value,
): Result<Value> =
    try {
        Result.success(withTimeout(timeout) { block() })
    } catch (timeoutFailure: TimeoutCancellationException) {
        Result.failure(timeoutFailure)
    } catch (failure: Throwable) {
        if (failure.isUnrecoverable()) {
            throw failure
        }
        Result.failure(failure)
    }

/**
 * Retries [block] up to [attempts] times with [wait] between failed attempts.
 *
 * External coroutine cancellation and fatal JVM errors abort immediately.
 *
 * @param attempts Maximum attempts.
 * @param wait Delay between failed attempts.
 * @param block Operation to execute.
 * @return Successful result or last failure.
 */
suspend inline fun <Value> retry(
    attempts: Int,
    wait: Duration = Duration.ZERO,
    block: suspend () -> Value,
): Result<Value> {
    require(attempts > 0) {
        "attempts must be positive."
    }
    var lastFailure: Throwable? = null
    repeat(attempts) { index ->
        runCatchingCancellable { block() }.fold(
            onSuccess = { value -> return Result.success(value) },
            onFailure = { cause ->
                lastFailure = cause
                if (index < attempts - 1 && wait > Duration.ZERO) {
                    delay(wait)
                }
            },
        )
    }
    return Result.failure(requireNotNull(lastFailure))
}

/**
 * Maps values concurrently with a maximum [parallelism] bound.
 *
 * @param parallelism Maximum concurrent operations.
 * @param transform Value transform.
 * @return Mapped values in input order.
 */
suspend fun <Input, Output> Iterable<Input>.mapParallel(
    parallelism: Int,
    transform: suspend (Input) -> Output,
): List<Output> = coroutineScope {
    require(parallelism > 0) {
        "parallelism must be positive."
    }
    val semaphore = Semaphore(parallelism)
    map { input ->
        async {
            semaphore.withPermit {
                transform(input)
            }
        }
    }.awaitAll()
}
