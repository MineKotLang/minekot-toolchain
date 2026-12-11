package org.minekot.kotlin.coroutines

import kotlinx.coroutines.*
import org.minekot.kotlin.common.isUnrecoverable

/**
 * Managed coroutine scope that cancels on close.
 *
 * @property scope Backing coroutine scope.
 */
class ManagedScope(val scope: CoroutineScope) : AutoCloseable {
    override fun close() {
        scope.cancel()
    }
}

/**
 * Creates a supervised [ManagedScope] on [dispatcher].
 *
 * @param dispatcher Dispatcher used by the scope.
 * @return Managed scope.
 */
fun managedScope(dispatcher: CoroutineDispatcher = Dispatchers.Default): ManagedScope =
    ManagedScope(CoroutineScope(SupervisorJob() + dispatcher))

/**
 * Launches coroutine work and routes non-cancellation failures to [onFailure].
 *
 * @param dispatcher Dispatcher used for execution.
 * @param onFailure Failure handler.
 * @param block Operation to execute.
 * @return Launched job.
 */
fun CoroutineScope.launchCatching(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    onFailure: (Throwable) -> Unit = {},
    block: suspend CoroutineScope.() -> Unit,
): Job =
    launch(dispatcher) {
        try {
            block()
        } catch (failure: Throwable) {
            if (failure.isUnrecoverable()) {
                throw failure
            }
            onFailure(failure)
        }
    }

/**
 * Launches supervised coroutine work and routes non-cancellation failures to [onFailure].
 *
 * @param dispatcher Dispatcher used for execution.
 * @param onFailure Failure handler.
 * @param block Operation to execute.
 * @return Launched job.
 */
fun CoroutineScope.launchSupervised(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    onFailure: (Throwable) -> Unit = {},
    block: suspend CoroutineScope.() -> Unit,
): Job =
    launch(dispatcher) {
        supervisorScope {
            try {
                block()
            } catch (failure: Throwable) {
                if (failure.isUnrecoverable()) {
                    throw failure
                }
                onFailure(failure)
            }
        }
    }
