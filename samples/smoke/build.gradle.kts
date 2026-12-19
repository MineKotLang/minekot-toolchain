plugins {
    id("org.minekot.toolchain")
}

description = "MineKot Java 21 smoke"

minekotToolchain {
    lint {
        autoCorrect = false
        configFile.set(layout.projectDirectory.file("config/detekt/minekot.yml"))
    }
}
