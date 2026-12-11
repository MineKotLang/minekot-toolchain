package org.minekot.kotlin.common

import kotlin.coroutines.cancellation.CancellationException
import kotlin.reflect.KClass

/**
 * Captures only declared recoverable exceptions in a [Result].
 *
 * Cancellation, fatal JVM failures, and undeclared exceptions are always rethrown.
 *
 * @param recoverableExceptions Exception types that represent recoverable outcomes.
 * @param block Operation to execute once.
 * @return Successful value or declared recoverable failure.
 */
inline fun <Value> runCatchingTyped(
    vararg recoverableExceptions: KClass<out Throwable>,
    block: () -> Value,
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
 * Captures only recoverable exceptions of type [Recoverable] in a [Result].
 *
 * Cancellation, fatal JVM failures, and other exception types are always rethrown.
 *
 * @param block Operation to execute once.
 * @return Successful value or declared recoverable failure.
 */
inline fun <reified Recoverable : Throwable, Value> runCatchingOf(
    block: () -> Value,
): Result<Value> =
    try {
        Result.success(block())
    } catch (failure: Throwable) {
        if (failure.isUnrecoverable() || failure !is Recoverable) {
            throw failure
        }
        Result.failure(failure)
    }

/**
 * Returns whether this throwable represents cancellation or a fatal JVM [Error].
 *
 * @return True when the failure must never be swallowed into a [Result].
 */
fun Throwable.isUnrecoverable(): Boolean =
    this is CancellationException || this is Error
