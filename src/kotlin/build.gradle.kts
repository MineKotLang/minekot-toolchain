plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
    `maven-publish`
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.kotlin.reflect)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.io.core)
    api(libs.kotlinx.io.bytestring)
    api(libs.kotlinx.serialization.json)
    api(libs.kotlinx.atomicfu)
    testImplementation(libs.kotlinx.coroutines.test)
}
