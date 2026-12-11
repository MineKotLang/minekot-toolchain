plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
    `maven-publish`
}

dependencies {
    api(projects.kotlin)
    api(libs.bundles.adventure)
    testRuntimeOnly(libs.adventure.gson)
}
