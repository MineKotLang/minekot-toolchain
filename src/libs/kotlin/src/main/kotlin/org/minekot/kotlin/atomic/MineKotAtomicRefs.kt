package org.minekot.kotlin.atomic

import kotlinx.atomicfu.AtomicRef

/**
 * Updates this atomic reference and returns the previous value.
 *
 * @param transform Function that computes the next value.
 * @return Value stored before the update.
 */
inline fun <Value> AtomicRef<Value>.getAndUpdate(transform: (Value) -> Value): Value {
    while (true) {
        val current = value
        if (compareAndSet(current, transform(current))) {
            return current
        }
    }
}

/**
 * Updates this atomic reference and returns the new value.
 *
 * @param transform Function that computes the next value.
 * @return New value stored in this reference.
 */
inline fun <Value> AtomicRef<Value>.updateAndGet(transform: (Value) -> Value): Value {
    while (true) {
        val current = value
        val updated = transform(current)
        if (compareAndSet(current, updated)) {
            return updated
        }
    }
}

/**
 * Updates this atomic reference only when [predicate] matches the current value.
 *
 * @param predicate Predicate for the current value.
 * @param transform Value transform.
 * @return Updated value, or null when [predicate] returned false.
 */
inline fun <Value> AtomicRef<Value>.updateIf(
    predicate: (Value) -> Boolean,
    transform: (Value) -> Value,
): Value? {
    while (true) {
        val current = value
        if (!predicate(current)) {
            return null
        }
        val updated = transform(current)
        if (compareAndSet(current, updated)) {
            return updated
        }
    }
}
