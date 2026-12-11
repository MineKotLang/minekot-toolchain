package org.minekot.kotlin.atomic

import kotlinx.atomicfu.atomic

/**
 * Atomic one-shot gate.
 */
class OnceGate {
    private val triggered = atomic(false)

    /**
     * Attempts to enter this gate once.
     *
     * @return True only for the first caller.
     */
    fun tryEnter(): Boolean =
        triggered.compareAndSet(expect = false, update = true)

    /**
     * Returns true when this gate has already been entered.
     *
     * @return Triggered state.
     */
    fun isEntered(): Boolean =
        triggered.value

    /**
     * Resets this gate so it may be entered again.
     */
    fun reset() {
        triggered.value = false
    }
}

/**
 * Atomic close gate.
 */
class CloseGate {
    private val closed = atomic(false)

    /**
     * Closes this gate once.
     *
     * @return True for the caller that closed it.
     */
    fun closeOnce(): Boolean =
        closed.compareAndSet(expect = false, update = true)

    /**
     * Returns true when this gate is closed.
     *
     * @return Closed state.
     */
    fun isClosed(): Boolean =
        closed.value

    /**
     * Requires this gate to be open.
     */
    fun requireOpen() {
        check(!closed.value) {
            "Gate is closed."
        }
    }
}
