package org.minekot.kotlin.reflection

import org.minekot.kotlin.common.runCatchingOf
import java.util.*
import kotlin.reflect.KClass

/**
 * Loads [ServiceLoader] providers for this class.
 *
 * @param classLoader Class loader used by [ServiceLoader].
 * @return Loaded services result.
 */
fun <Value : Any> KClass<Value>.loadServicesResult(
    classLoader: ClassLoader = Thread.currentThread().contextClassLoader,
): Result<List<Value>> =
    runCatchingOf<ServiceConfigurationError, List<Value>> {
        ServiceLoader.load(java, classLoader).toList()
    }

/**
 * Finds a direct sealed subclass by [simpleName].
 *
 * @param simpleName Subclass simple name.
 * @return Matching subclass, or null.
 */
fun KClass<*>.sealedSubclassNamed(simpleName: String): KClass<*>? =
    sealedSubclasses.firstOrNull { subclass ->
        subclass.simpleName == simpleName
    }
