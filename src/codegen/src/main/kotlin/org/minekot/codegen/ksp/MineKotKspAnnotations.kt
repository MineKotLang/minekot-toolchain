package org.minekot.codegen.ksp

import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.squareup.kotlinpoet.ClassName
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1

/**
 * Typed reference to an annotation argument available without loading the annotation class.
 *
 * @property annotationType Annotation class name.
 * @property name Argument name.
 */
data class MineKotKspArgument<Value>(
    val annotationType: ClassName,
    val name: String,
)

/**
 * Creates a typed annotation argument reference.
 *
 * @param name Argument name.
 * @return Typed argument reference.
 */
fun <Value> ClassName.argument(name: String): MineKotKspArgument<Value> =
    MineKotKspArgument(this, name)

/**
 * Reads a named annotation argument.
 *
 * @param name Argument name.
 * @return Argument value, or null.
 */
fun KSAnnotation.argument(name: String): Any? =
    arguments.firstOrNull { argument -> argument.name?.asString() == name }?.value

/**
 * Reads a typed named annotation argument.
 *
 * @param name Argument name.
 * @return Argument value, or null when absent or wrong type.
 */
inline fun <reified Value> KSAnnotation.typedArgument(name: String): Value? =
    argument(name) as? Value

/**
 * Reads an annotation argument identified by its declared property.
 *
 * @param property Annotation property.
 * @return Argument value, or null.
 */
fun <AnnotationType : Annotation> KSAnnotation.argument(
    property: KProperty1<AnnotationType, *>,
): Any? = argument(property.name)

/**
 * Reads a typed annotation argument identified by its declared property.
 *
 * @param property Annotation property.
 * @return Argument value, or null when absent or wrong type.
 */
inline fun <AnnotationType : Annotation, reified Value> KSAnnotation.typedArgument(
    property: KProperty1<AnnotationType, Value>,
): Value? = typedArgument(property.name)

/**
 * Finds an annotation by type.
 *
 * @param annotationType Annotation type.
 * @return Matching annotation, or null.
 */
fun KSAnnotated.findAnnotation(annotationType: KClass<out Annotation>): KSAnnotation? =
    findAnnotation(ClassName.bestGuess(annotationType.kspName()))

/**
 * Finds an annotation by class name.
 *
 * @param annotationType Annotation class name.
 * @return Matching annotation, or null.
 */
fun KSAnnotated.findAnnotation(annotationType: ClassName): KSAnnotation? =
    annotations.firstOrNull { annotation ->
        annotation.isAnnotation(annotationType)
    }

/**
 * Returns whether this annotation has a class name.
 *
 * @param expectedType Annotation class name.
 * @return True when qualified names match.
 */
fun KSAnnotation.isAnnotation(expectedType: ClassName): Boolean =
    annotationType.resolve().declaration.qualifiedName?.asString() == expectedType.canonicalName

/**
 * Finds an annotation by type.
 *
 * @return Matching annotation, or null.
 */
inline fun <reified AnnotationType : Annotation> KSAnnotated.findAnnotation(): KSAnnotation? =
    findAnnotation(AnnotationType::class)

/**
 * Returns whether this symbol has an annotation type.
 *
 * @param annotationType Annotation type.
 * @return True when annotation is present.
 */
fun KSAnnotated.hasAnnotation(annotationType: KClass<out Annotation>): Boolean =
    findAnnotation(annotationType) != null

/**
 * Returns whether this symbol has an annotation class name.
 *
 * @param annotationType Annotation class name.
 * @return True when annotation is present.
 */
fun KSAnnotated.hasAnnotation(annotationType: ClassName): Boolean =
    findAnnotation(annotationType) != null

/**
 * Returns whether this symbol has an annotation type.
 *
 * @return True when annotation is present.
 */
inline fun <reified AnnotationType : Annotation> KSAnnotated.hasAnnotation(): Boolean =
    hasAnnotation(AnnotationType::class)

/**
 * Reads a typed annotation argument from a symbol.
 *
 * @param argument Typed argument reference.
 * @return Argument value, or null when annotation or argument is absent or wrong type.
 */
inline fun <reified Value> KSAnnotated.typedArgument(argument: MineKotKspArgument<Value>): Value? =
    findAnnotation(argument.annotationType)?.typedArgument(argument.name)

/**
 * Reads a typed referenced argument from this annotation.
 *
 * @param argument Typed argument reference.
 * @return Argument value, or null when absent or wrong type.
 */
inline fun <reified Value> KSAnnotation.typedArgument(argument: MineKotKspArgument<Value>): Value? =
    typedArgument(argument.name)

/**
 * Reads a required typed annotation argument from a symbol.
 *
 * @param argument Typed argument reference.
 * @return Argument value.
 */
inline fun <reified Value> KSAnnotated.requiredArgument(argument: MineKotKspArgument<Value>): Value =
    requireNotNull(typedArgument(argument)) {
        "Missing ${argument.annotationType.simpleName}.${argument.name} annotation argument."
    }
