package org.minekot.kotlin.common

/**
 * Standard MineKot failure with optional cause.
 *
 * @param message Failure message.
 * @param cause Failure cause.
 */
class MineKotFailure(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

/**
 * Converts a nullable value into a [Result].
 *
 * @param message Message used when this value is null.
 * @return Successful result containing this value, or a failed [MineKotFailure] result.
 */
fun <Value : Any> Value?.toResult(message: String): Result<Value> =
    if (this == null) {
        Result.failure(MineKotFailure(message))
    } else {
        Result.success(this)
    }

/**
 * Maps this result failure to a [MineKotFailure] with additional context.
 *
 * @param message Context message used when this result failed.
 * @return Result with an identical success value or wrapped failure.
 */
fun <Value> Result<Value>.withContext(message: String): Result<Value> =
    fold(
        onSuccess = { value -> Result.success(value) },
        onFailure = { cause -> Result.failure(MineKotFailure(message, cause)) },
    )

/**
 * Maps a result failure.
 *
 * @param transform Failure transform.
 * @return Result with identical success or transformed failure.
 */
inline fun <Value> Result<Value>.mapFailure(transform: (Throwable) -> Throwable): Result<Value> =
    fold(
        onSuccess = { value -> Result.success(value) },
        onFailure = { cause -> Result.failure(transform(cause)) },
    )

/**
 * Collects successful result values or returns the first failure.
 *
 * @return Successful value list or first failure.
 */
fun <Value> Iterable<Result<Value>>.collectResults(): Result<List<Value>> {
    val values = mutableListOf<Value>()
    for (result in this) {
        result.fold(
            onSuccess = { value -> values.add(value) },
            onFailure = { cause -> return Result.failure(cause) },
        )
    }
    return Result.success(values)
}

/**
 * Partitions results into successful values and failures.
 *
 * @return Pair of successful values and failures.
 */
fun <Value> Iterable<Result<Value>>.partitionResults(): Pair<List<Value>, List<Throwable>> {
    val values = mutableListOf<Value>()
    val failures = mutableListOf<Throwable>()
    for (result in this) {
        result.fold(
            onSuccess = { value -> values.add(value) },
            onFailure = { cause -> failures.add(cause) },
        )
    }
    return values to failures
}
