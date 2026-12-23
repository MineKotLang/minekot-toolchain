plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
    `maven-publish`
}

dependencies {
    api(projects.kotlin)
    api(libs.junit.jupiter)
    api(libs.kotlin.test)
    api(libs.kotlin.test.junit5)
    api(libs.kotlinx.coroutines.test)
    api(libs.mockk)
}
