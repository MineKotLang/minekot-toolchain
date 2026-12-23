package org.minekot.kotlin.reflection

import org.minekot.kotlin.common.toResult
import kotlin.reflect.KAnnotatedElement
import kotlin.reflect.full.findAnnotation

/**
 * Returns an annotation of type [AnnotationType] on this element as a [Result].
 *
 * @return Successful annotation or failure when missing.
 */
inline fun <reified AnnotationType : Annotation> KAnnotatedElement.annotationResult(): Result<AnnotationType> =
    findAnnotation<AnnotationType>().toResult("Missing annotation ${AnnotationType::class.simpleName}.")

/**
 * Returns true when this element has an annotation of type [AnnotationType].
 *
 * @return True when annotation exists.
 */
inline fun <reified AnnotationType : Annotation> KAnnotatedElement.hasAnnotation(): Boolean =
    findAnnotation<AnnotationType>() != null
