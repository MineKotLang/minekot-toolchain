// -------===={ Project Configuration }====-------

rootProject.name = "minekot-toolchain"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
enableFeaturePreview("STABLE_CONFIGURATION_CACHE")
enableFeaturePreview("GROOVY_COMPILATION_AVOIDANCE")
enableFeaturePreview("NO_IMPLICIT_LOOKUP_IN_PARENT_PROJECTS")

// -------===={ Subprojects }====-------

include(":plugin")
include(":kotlin")
include(":testing")
include(":adventure")
include(":codegen")

rootProject.children.forEach {
    it.projectDir = file("src/${it.name}")
}

// -------===={ Plugin Management }====-------

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        mavenLocal()
    }
}

// -------===={ Plugins }====-------

plugins {
    id("com.gradle.develocity") version "4.6.2"
}

// -------===={ Plugin Configuration }====-------

develocity {
    buildScan {
        termsOfUseUrl = "https://gradle.com/help/legal-terms-of-use"
        termsOfUseAgree = "yes"
        publishing.onlyIf { true }
    }
}
