<!--suppress HtmlDeprecatedAttribute -->

<p align="center">
  <img alt="header" src="https://shieldcn.dev/header/transparent.svg?title=MineKot+Toolchain&amp;subtitle=Gradle+convention+plugin%2C+Detekt+host%2C+and+MineKot+utility+libraries.&amp;logo=false&amp;mode=dark&amp;font=jetbrains-mono" />
</p>

<p align="center">
  <a href="https://kotlinlang.org/"><img alt="Kotlin" src="https://shieldcn.dev/badge/KOTLIN-v2.5.0.svg?font=jetbrains-mono&amp;split=true&amp;logo=kotlin&amp;logoColor=ffffff&amp;color=7F52FF&amp;valueColor=ffffff&amp;labelTextColor=ffffff" /></a>
  <a href="https://gradle.org/"><img alt="Gradle" src="https://shieldcn.dev/badge/GRADLE-v9.9.4.svg?font=jetbrains-mono&amp;split=true&amp;logo=gradle&amp;logoColor=ffffff&amp;color=38b3c2&amp;valueColor=ffffff&amp;labelTextColor=ffffff" /></a>
  <a href="https://adoptium.net/temurin/releases/"><img alt="JDK" src="https://shieldcn.dev/badge/JDK-v21.svg?font=jetbrains-mono&amp;split=true&amp;logo=eclipseadoptium&amp;color=dd891d&amp;valueColor=ffffff&amp;labelTextColor=ffffff" /></a>
  <img alt="Detekt" src="https://shieldcn.dev/badge/DETEKT-v2.0.0--alpha.6.svg?font=jetbrains-mono&amp;split=true&amp;logo=ri%3ATbBrandKotlin&amp;color=f2f2f2&amp;valueColor=f2f2f2&amp;labelTextColor=18181b" />
</p>

<p align="center">
  <img alt="License" src="https://shieldcn.dev/badge/LICENSE-Apache%20v2.svg?size=xs&amp;font=jetbrains-mono&amp;split=true&amp;logo=ri%3AFaBalanceScale&amp;color=007EC6&amp;valueColor=ffffff&amp;labelTextColor=ffffff" />
</p>

### Overview

`minekot-toolchain` is MineKot's Gradle convention plugin, `minekot-inspections` Detekt host, and core utility library suite.

By default, `org.minekot.toolchain` configures Java/Kotlin JVM conventions, MineKot repositories, `minekot-kotlin`, `minekot-testing`, and Detekt linting. Heavy features (`serialization`, `io`, `coroutines`, `atomic`, `reflection`, `adventure`, `codegen`, `publishing`, `shadow`, `ciCd`) are opt-in.

#### Libraries

- **`minekot-kotlin`:** Typed cancellation-safe `Result` catching (`runCatchingTyped`, `runCatchingOf`, `runCatchingCancellable`), `Result` combinators, UUID/enum parsing, validation, `retry`, `mapParallel`, `ManagedScope`, `OnceGate`/`CloseGate`/`AtomicState`, safe `Path` helpers (`writeTextAtomic`, `resolveSafe`, `copyDirectoryMissingOnly`), reflection helpers, JSON config/migrations, and `@JsonDsl` (`buildJson`, `buildJsonArray`, `AbstractJsonDocument`).
- **`minekot-testing`:** `Result` assertions and temporary project/Gradle fixtures (`useTestProject`, `createGradleProject`).
- **`minekot-adventure`:** Component layout (`joinLines`, `joinWords`, `keyValueComponent`, `toBulletComponent`), MiniMessage parsing/placeholders/tag validation, Adventure JSON, and ANSI helpers.
- **`minekot-codegen`:** KotlinPoet render models, expression/statement trees, and KSP symbol/annotation/file helpers.

---

### Quick Start (Gradle Kotlin DSL)

```kotlin
plugins {
    id("org.minekot.toolchain") version "x.y.z"
}

minekotToolchain {
    toolchainVersion = "x.y.z"
    serialization {
        enabled.set(true)
    }
    adventure {
        enabled.set(true)
    }
}
```

DSL values can also be supplied as Gradle project properties. Build script values override property conventions:

```properties
minekotToolchain.toolchainVersion=x.y.z
minekotToolchain.dependencyGroup=org.minekot
minekotToolchain.build.javaVersion=21
minekotToolchain.serialization.enabled=true
minekotToolchain.repositories.releasesUrl=https://maven2.minekot.org/releases
minekotToolchain.repositories.snapshotsUrl=https://maven2.minekot.org/snapshots
```

---

### Tasks & Properties

```shell
./gradlew mineKotInit
./gradlew mineKotFormat
./gradlew check
./gradlew mineKotSmokeTest
```

- **`mineKotInit`:** Writes missing project files and codestyle files into the project root.
- **`mineKotFormat`:** Runs Detekt with `autoCorrect = true` across project sources.
- **`check`:** Runs compilation, unit tests, `detektMain`/`detektTest`, and `verifyMineKotCodestyle`.
- **`mineKotSmokeTest`:** Aggregates `check` and `verifyMineKotCodestyle`.

---

### CI/CD & Dynamic Rules

Root projects can opt into typed CI/CD tasks (`minekotToolchain.ciCd.enabled = true`):

```kotlin
minekotToolchain {
    ciCd {
        enabled.set(true)
        supportedVersions.set(listOf("1.21.8", "1.21.9"))
        publicationProjects.set(listOf(":api", ":core"))
        expectedArtifacts.set(listOf("paper.jar", "velocity.jar"))
        requiredEvidenceItems.set(listOf("fabric-1.21.8", "neoforge-1.21.8"))
    }
}
```

Toolchain is also the Gradle/Detekt host for `minekot-inspections`. It embeds tested generation `1.0.5` with manifest SHA-256 `8fcd59e187879079139e165a732978b3a92202a611c7d811e15a454f3cd33d80` (opt-in via `lint.rules.enabled = true`). Use `lint.rules.lock(version, manifestSha256)` to pin another generation atomically.

---

### License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
