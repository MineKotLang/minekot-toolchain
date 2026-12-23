plugins {
    id("org.minekot.toolchain") version "+"
}

minekotToolchain {
    lint {
        autoCorrect = true
        buildUponDefaultConfig = true
    }
}

kotlin {
    sourceSets.test {
        kotlin.srcDir(layout.buildDirectory.dir("generated/ksp/test/kotlin"))
    }
}

tasks.register<dev.detekt.gradle.Detekt>("detektGeneratedProbe") {
    source(layout.buildDirectory.dir("generated/ksp/test/kotlin"))
}
