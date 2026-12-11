rootProject.name = "smoke"

pluginManagement {
    includeBuild("../..")
    repositories {
        maven("https://maven2.minekot.org/releases")
        maven("https://maven2.minekot.org/snapshots")
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}

includeBuild("../..") {
    dependencySubstitution {
        substitute(module("org.minekot:minekot-kotlin"))
            .using(project(":kotlin"))
        substitute(module("org.minekot:minekot-testing"))
            .using(project(":testing"))
        substitute(module("org.minekot:minekot-adventure"))
            .using(project(":adventure"))
        substitute(module("org.minekot:minekot-codegen"))
            .using(project(":codegen"))
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        mavenCentral()
        maven("https://maven2.minekot.org/releases")
        maven("https://maven2.minekot.org/snapshots")
    }
}
