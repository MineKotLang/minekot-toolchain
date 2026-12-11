plugins {
    id("org.minekot.toolchain")
}

val projectJavaVersion = 21

description = "MineKot Java ${projectJavaVersion} smoke"

minekotToolchain {
    build {
        javaVersion = projectJavaVersion
    }
    lint {
        enabled = true
        autoCorrect = false
        buildUponDefaultConfig = false
        configFile.set(layout.projectDirectory.file("config/detekt/minekot.yml"))
    }
}
