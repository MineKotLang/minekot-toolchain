plugins {
    id("org.minekot.toolchain")
}

minekotToolchain {
    repositories {
        mavenLocal.set(true)
    }
    lang {
        enabled.set(true)
    }
}
