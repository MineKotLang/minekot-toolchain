plugins {
    `java-library`
    id("org.minekot.toolchain")
}

val customConfig by configurations.creating

minekotToolchain {
    common {
        configuration(configurations.api)
    }
    coroutines {
        enabled = true
    }
    adventure {
        enabled = true
        configuration(configurations.compileOnly)
    }
    codegen {
        enabled = true
        configuration(customConfig)
    }
    testing {
        configuration(configurations.testRuntimeOnly)
    }
}

tasks.register("printDependencyConfigurations") {
    val apiDeps = configurations.getByName("api").dependencies.map { it.name }
    val implDeps = configurations.getByName("implementation").dependencies.map { it.name }
    val compileOnlyDeps = configurations.getByName("compileOnly").dependencies.map { it.name }
    val customDeps = configurations.getByName("customConfig").dependencies.map { it.name }
    val testRuntimeDeps = configurations.getByName("testRuntimeOnly").dependencies.map { it.name }
    doLast {
        println("API=" + apiDeps.joinToString(","))
        println("IMPL=" + implDeps.joinToString(","))
        println("COMPILE_ONLY=" + compileOnlyDeps.joinToString(","))
        println("CUSTOM=" + customDeps.joinToString(","))
        println("TEST_RUNTIME=" + testRuntimeDeps.joinToString(","))
    }
}
