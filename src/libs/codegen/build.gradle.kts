plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
    `maven-publish`
}

dependencies {
    api(projects.kotlin)
    api(libs.kotlinpoet)
    api(libs.kotlinpoet.ksp)
    api(libs.ksp.api)
}
