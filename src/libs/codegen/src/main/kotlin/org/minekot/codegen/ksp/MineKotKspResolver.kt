package org.minekot.codegen.ksp

import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.*
import com.squareup.kotlinpoet.ClassName
import kotlin.reflect.KClass

/**
 * Returns valid symbols with an annotation.
 *
 * @param annotationName Fully qualified annotation name.
 * @return Valid annotated symbols.
 */
fun Resolver.annotatedSymbols(annotationName: String): Sequence<KSAnnotated> =
    getSymbolsWithAnnotation(annotationName).filter(KSAnnotated::isValidSymbol)

/**
 * Returns valid symbols with an annotation.
 *
 * @param annotationType Annotation type.
 * @return Valid annotated symbols.
 */
fun Resolver.annotatedSymbols(annotationType: KClass<out Annotation>): Sequence<KSAnnotated> =
    annotatedSymbols(ClassName.bestGuess(annotationType.kspName()))

/**
 * Returns valid symbols with an annotation class name.
 *
 * @param annotationType Annotation class name.
 * @return Valid annotated symbols.
 */
fun Resolver.annotatedSymbols(annotationType: ClassName): Sequence<KSAnnotated> =
    annotatedSymbols(annotationType.canonicalName)

/**
 * Returns valid symbols with an annotation.
 *
 * @return Valid annotated symbols.
 */
inline fun <reified AnnotationType : Annotation> Resolver.annotatedSymbols(): Sequence<KSAnnotated> =
    annotatedSymbols(AnnotationType::class)

/**
 * Returns valid, qualified-name-unique class declarations with an annotation.
 *
 * @param annotationName Fully qualified annotation name.
 * @return Valid annotated class declarations.
 */
fun Resolver.annotatedClasses(annotationName: String): Sequence<KSClassDeclaration> =
    getSymbolsWithAnnotation(annotationName)
        .filterIsInstance<KSClassDeclaration>()
        .filter(KSAnnotated::isValidSymbol)
        .distinctDeclarations()

/**
 * Returns valid class declarations with an annotation.
 *
 * @param annotationType Annotation type.
 * @return Valid annotated class declarations.
 */
fun Resolver.annotatedClasses(annotationType: KClass<out Annotation>): Sequence<KSClassDeclaration> =
    annotatedClasses(ClassName.bestGuess(annotationType.kspName()))

/**
 * Returns valid class declarations with an annotation class name.
 *
 * @param annotationType Annotation class name.
 * @return Valid annotated class declarations.
 */
fun Resolver.annotatedClasses(annotationType: ClassName): Sequence<KSClassDeclaration> =
    annotatedClasses(annotationType.canonicalName)

/**
 * Returns valid class declarations with an annotation.
 *
 * @return Valid annotated class declarations.
 */
inline fun <reified AnnotationType : Annotation> Resolver.annotatedClasses(): Sequence<KSClassDeclaration> =
    annotatedClasses(AnnotationType::class)

/**
 * Returns valid function declarations with an annotation.
 *
 * @param annotationName Fully qualified annotation name.
 * @return Valid annotated function declarations.
 */
fun Resolver.annotatedFunctions(annotationName: String): Sequence<KSFunctionDeclaration> =
    getSymbolsWithAnnotation(annotationName)
        .filterIsInstance<KSFunctionDeclaration>()
        .filter(KSAnnotated::isValidSymbol)
        .distinctDeclarations()

/**
 * Returns valid function declarations with an annotation.
 *
 * @param annotationType Annotation type.
 * @return Valid annotated function declarations.
 */
fun Resolver.annotatedFunctions(annotationType: KClass<out Annotation>): Sequence<KSFunctionDeclaration> =
    annotatedFunctions(ClassName.bestGuess(annotationType.kspName()))

/**
 * Returns valid function declarations with an annotation class name.
 *
 * @param annotationType Annotation class name.
 * @return Valid annotated function declarations.
 */
fun Resolver.annotatedFunctions(annotationType: ClassName): Sequence<KSFunctionDeclaration> =
    annotatedFunctions(annotationType.canonicalName)

/**
 * Returns valid function declarations with an annotation.
 *
 * @return Valid annotated function declarations.
 */
inline fun <reified AnnotationType : Annotation> Resolver.annotatedFunctions(): Sequence<KSFunctionDeclaration> =
    annotatedFunctions(AnnotationType::class)

/**
 * Returns valid property declarations with an annotation.
 *
 * @param annotationName Fully qualified annotation name.
 * @return Valid annotated property declarations.
 */
fun Resolver.annotatedProperties(annotationName: String): Sequence<KSPropertyDeclaration> =
    getSymbolsWithAnnotation(annotationName)
        .filterIsInstance<KSPropertyDeclaration>()
        .filter(KSAnnotated::isValidSymbol)
        .distinctDeclarations()

/** Removes duplicate source and library views of one declaration while retaining local declarations independently. */
internal fun <DeclarationType : KSDeclaration> Sequence<DeclarationType>.distinctDeclarations():
        Sequence<DeclarationType> = distinctBy { declaration ->
    declaration.qualifiedName?.asString() ?: declaration
}

/**
 * Returns valid property declarations with an annotation.
 *
 * @param annotationType Annotation type.
 * @return Valid annotated property declarations.
 */
fun Resolver.annotatedProperties(annotationType: KClass<out Annotation>): Sequence<KSPropertyDeclaration> =
    annotatedProperties(ClassName.bestGuess(annotationType.kspName()))

/**
 * Returns valid property declarations with an annotation class name.
 *
 * @param annotationType Annotation class name.
 * @return Valid annotated property declarations.
 */
fun Resolver.annotatedProperties(annotationType: ClassName): Sequence<KSPropertyDeclaration> =
    annotatedProperties(annotationType.canonicalName)

/**
 * Returns valid property declarations with an annotation.
 *
 * @return Valid annotated property declarations.
 */
inline fun <reified AnnotationType : Annotation> Resolver.annotatedProperties(): Sequence<KSPropertyDeclaration> =
    annotatedProperties(AnnotationType::class)

/**
 * Finds a class declaration by runtime type.
 *
 * @param type Runtime type.
 * @return Class declaration, or null.
 */
fun Resolver.classDeclaration(type: KClass<*>): KSClassDeclaration? =
    classDeclaration(ClassName.bestGuess(type.kspName()))

/**
 * Finds a class declaration by class name.
 *
 * @param type Class name.
 * @return Class declaration, or null.
 */
fun Resolver.classDeclaration(type: ClassName): KSClassDeclaration? =
    getClassDeclarationByName(getKSNameFromString(type.canonicalName))

/**
 * Finds a class declaration by runtime type.
 *
 * @return Class declaration, or null.
 */
inline fun <reified Type : Any> Resolver.classDeclaration(): KSClassDeclaration? = classDeclaration(Type::class)

/**
 * Returns whether a runtime type is declared by current source compilation.
 *
 * @param type Runtime type.
 * @return True when type has a containing source file.
 */
fun Resolver.hasSourceClass(type: KClass<*>): Boolean =
    classDeclaration(type)?.containingFile != null

/**
 * Returns whether a class name is declared by current source compilation.
 *
 * @param type Class name.
 * @return True when type has a containing source file.
 */
fun Resolver.hasSourceClass(type: ClassName): Boolean =
    classDeclaration(type)?.containingFile != null

/**
 * Returns whether a runtime type is declared by current source compilation.
 *
 * @return True when type has a containing source file.
 */
inline fun <reified Type : Any> Resolver.hasSourceClass(): Boolean =
    hasSourceClass(Type::class)
