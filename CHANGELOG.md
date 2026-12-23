# Changelog

## [Unreleased]

### Features

- Aggregate subproject `mineKotFormat` and `verifyMineKotCodestyle` tasks onto the root project's `mineKotFormat` and `verifyMineKotCodestyle` tasks.
- Add the `minekot-lang` (`:lang`) library (`org.minekot.lang`) with `i18n4k` dictionary helpers, reloadable external overrides, and Adventure/MiniMessage integration.
- Add the `lang { ... }` DSL block and `generateMineKotI18n` task to generate type-safe `i18n4k` bundles in consumer projects.
- Standardize subproject main resources to `src/assets/<subproject>` (replacing `src/main/resources`) and group library subprojects under `src/libs/`.

### Fixes

- Avoid scanning subproject directories under `src/` in the root project's `mineKotFormatDetekt` task.

### Dependency updates

- Update KSP to `2.3.16` and KotlinPoet to `2.5.0`.

## 2.0.1 - 2026-12-16

### Features

- Add typesafe `configuration(configurations.compileOnly)` / `configuration(customConfig)` overrides (supporting `Configuration` and `NamedDomainObjectProvider<Configuration>`, defaulting to `implementation` / `testImplementation`) on `common`, `reflection`, `serialization`, `io`, `coroutines`, `atomic`, `codegen`, `testing`, and `adventure` toolchain blocks.

### Fixes

- Ignore `.intellijPlatform` directories in `verifyMineKotCodestyle` so IntelliJ Platform sandbox artifacts do not trigger repository codestyle failures.

## 2.0.0 - 2026-12-11

### Breaking / Architecture

- Consolidate the 13 utility library modules into 4 (`minekot-kotlin`, `minekot-testing`, `minekot-adventure`, `minekot-codegen`), remove 1-line stdlib/Adventure/`atomicfu` wrappers, drop `MineKot` function-name prefixes, and enforce typed, cancellation-safe `Result` catching (`runCatchingTyped`, `runCatchingOf`, `runCatchingCancellable`).
- Add `@JsonDsl` (`buildJson`, `buildJsonArray`, `AbstractJsonDocument`) with `kotlinx.serialization` support in `minekot-kotlin`.
- Simplify `org.minekot.toolchain` by removing `plugin/lint-rules`, `mineKotAssist*`, and the staged `K2JVMCompiler` + KSP pipeline (`mineKotFormat` now runs Detekt `autoCorrect` directly); flip heavy features to opt-in (`false` by default) and generate default versions from `libs.versions.toml`.
- Remove `gradle.properties` caching/parallel/configure-on-demand enforcement from `verifyMineKotCodestyle`.
- Organize subprojects under `src/` (`:plugin`, `:kotlin`, `:testing`, `:adventure`, `:codegen`) with type-safe project accessors while preserving published Maven coordinates.

### Dependency updates

- Update the verified build baseline to Gradle 9.9.4, Kotlin 2.5.0, Detekt 2.0.0-alpha.6, KSP 2.3.15, KotlinPoet 2.4.0, kotlinx.serialization 1.13.0, kotlinx.io 0.9.3, JUnit 6.1.3, CommonMark 0.33.0, Develocity 4.6.1, and `minekot-inspections` 1.0.3.

## 1.3.6 - 2026-09-12

### Dependency updates

- Update the verified build baseline to Gradle 9.7.1, Kotlin 2.4.20, Detekt 2.0.0-alpha.6, KSP 2.3.12, KotlinPoet 2.4.0, JUnit 6.1.3, CommonMark 0.30.0, and Develocity 4.5.1.
- Adapt staged KSP configuration to the 2.3.12 model and validate backing fields and context parameters explicitly.

### Internal changes

- Move concrete inspection roadmap ownership to `minekot-rules` and shared SPI/adapter ownership to `minekot-inspections`; retain only Gradle/Detekt host and repository-wide checks here.
- Embed signed rules generation `1.0.5` as the tested opt-in default and retain atomic project override locks.
- Resolve published inspection dependencies from MineKot Maven in the standalone composite-build smoke project.

## 1.3.5 - 2026-08-11

### Fixes

- Exclude direct named numeric call arguments from `MagicNumber` while retaining positional and nested-expression findings.
- Apply build-script plugin ordering only to `build.gradle.kts`, preserving valid `settings.gradle.kts` plugin-management layout.
- Enable safe Detekt autocorrection by default and correct comment spacing and alignment without failing the corrected run.

### Tests

- Cover named and positional numeric arguments, build and settings script ordering, automatic comment correction, and original-source diagnostic paths for `.mkot.kts` resources.

## 1.3.4 - 2026-08-09

### Fixes

- Disable the readability-negative `Indentation` and `NoConsecutiveBlankLines` inspections.
- Exclude generated build output from every regular Detekt task, including consumer-defined tasks.
- Report staged formatter findings against repository-relative original source paths instead of `build/tmp` mirrors.

### Internal changes

- Organize custom lint implementation into core, formatting, language, practices, and structure packages without changing rule IDs.

## 1.3.3 - 2026-08-03

### Fixes

- Exclude generated build sources from handwritten codestyle analysis while retaining compilation validation.
- Disable noisy outer-instance qualification findings by default; retain stricter semantic analysis as opt-in.
- Align standalone comments with neighboring code during deterministic formatting.
- Omit absent optional directories and original-module build outputs from staged classpaths so warnings-as-errors and Gradle producer validation do not block formatting; ignore processor-free KSP tasks that cannot generate staged output.
- Deduplicate KSP source and library views before processors generate declarations during isolated staged validation.

## 1.3.2 - 2026-08-03

### Fixes

- Exclude companion-object constants and functions from outer-instance receiver findings inside nested lambdas.

## 1.3.1 - 2026-08-03

### Fixes

- Restrict explicit nested-scope findings to implicit outer class and object members, excluding safe-qualified calls and DSL lambda receivers.

## 1.3.0 - 2026-07-30

### Breaking changes

- Remove semantic-review receipt tasks and extension properties; `check` now contains deterministic verification only.
- Reject Kotlin Multiplatform projects explicitly until target-specific staged compilers are supported.

### Features

- Add typed `mineKotRunCatching` boundaries that preserve cancellation, fatal errors, and unrelated failures.
- Add compiler-analysis Detekt rules for bounded API, coroutine, Adventure text, and nested-receiver checks.
- Compile formatter and assisted-fix staging per Kotlin/JVM compilation with original compiler options, plugins, classpaths, generated-source producers, and associated staged outputs.
- Add explicit staged-generator contracts and a KSP 2.3.10 adapter with isolated formatter and assisted outputs.

### Fixes

- Require formatter corrections to converge after one pass and remain byte-identical on the second pass.
- Reject unsafe generated-source provenance, generated KSP Java, concurrent formatter edits, and stale assisted source snapshots before publication.
- Keep staged compiler registration lazy and replace original associated-compilation outputs without scheduling original compile or KSP tasks.
- Align bundled codestyle verification with MineKot's two-space YAML indentation standard.
- Parse the release version from canonically spaced Gradle properties before publishing.
- Run compilation-aware Detekt tasks from `check` so Analysis API rules receive source-set classpaths.

### Deprecations

- Disable heuristic `KotlinxPreference`; use resolved API preference checks while compatibility remains.

## 1.2.1 - 2026-07-22

### Fixes

- Exclude `.agents` and `.codex` metadata from repository codestyle verification.
- Bootstrap current-version artifacts locally before CI and release verification.

## 1.2.0 - 2026-07-22

### Features

- Add disabled-by-default typed CI/CD conventions for metadata, changelog, release evidence, artifact bundles, checksums, Maven preflight, staging, and publication.
- Move default MineKot repository URLs to `https://maven2.minekot.org`.
