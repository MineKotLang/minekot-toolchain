package org.minekot.kotlin.atomic

import kotlinx.atomicfu.atomic

/**
 * Stores a value once atomically.
 */
class OnceValue<Value> {
    private val reference = atomic<Value?>(null)

    /**
     * Stores the value when empty.
     *
     * @param value Value to store.
     * @return True when stored.
     */
    fun setOnce(value: Value): Boolean =
        reference.compareAndSet(expect = null, update = value)

    /**
     * Returns the stored value, or null when unset.
     *
     * @return Stored value, or null.
     */
    fun get(): Value? =
        reference.value
}

/**
 * Thread-safe atomic state holder.
 *
 * @param initial Initial state.
 */
class AtomicState<Value>(initial: Value) {
    private val reference = atomic(initial)

    /**
     * Returns the current state.
     *
     * @return Current state.
     */
    fun get(): Value =
        reference.value

    /**
     * Stores a new state.
     *
     * @param value New state.
     */
    fun set(value: Value) {
        reference.value = value
    }

    /**
     * Atomically updates state and returns the new state.
     *
     * @param transform State transform.
     * @return New state.
     */
    fun update(transform: (Value) -> Value): Value =
        reference.updateAndGet(transform)
}
