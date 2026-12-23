import org.gradle.api.plugins.BasePlugin
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.language.jvm.tasks.ProcessResources

val projectJavaVersion = 21

if (project != rootProject) {
    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
        mavenLocal()
        maven("https://maven2.minekot.org/releases")
        maven("https://maven2.minekot.org/snapshots")
    }

    pluginManager.apply(BasePlugin::class.java)

    val publishedArtifactName = if (project.name == "plugin") {
        "minekot-toolchain-gradle-plugin"
    } else {
        "minekot-${project.name}"
    }

    pluginManager.withPlugin("base") {
        extensions.configure<BasePluginExtension> {
            archivesName.set(publishedArtifactName)
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
            toolchain {
                languageVersion.set(JavaLanguageVersion.of(projectJavaVersion))
            }
            sourceSets.named("main") {
                resources.setSrcDirs(listOf(rootProject.layout.projectDirectory.dir("src/assets/${project.name}")))
            }
        }

        tasks.withType<JavaCompile>().configureEach {
            enabled = false
        }

        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        tasks.named<ProcessResources>("processResources") {
            from(rootProject.layout.projectDirectory.file("LICENSE"))
            from(rootProject.layout.projectDirectory.file("NOTICE"))
        }
    }

    pluginManager.withPlugin("maven-publish") {
        val mavenUser = providers.gradleProperty("MINEKOT_MAVEN_USERNAME")
            .orElse(providers.environmentVariable("MINEKOT_MAVEN_USERNAME"))
        val mavenPass = providers.gradleProperty("MINEKOT_MAVEN_PASSWORD")
            .orElse(providers.environmentVariable("MINEKOT_MAVEN_PASSWORD"))

        extensions.configure<PublishingExtension> {
            if ((plugins.hasPlugin("java") || plugins.hasPlugin("java-library")) && !plugins.hasPlugin("java-gradle-plugin")) {
                publications.create("mavenJava", MavenPublication::class.java) {
                    from(components["java"])
                    artifactId = publishedArtifactName
                }
            }

            repositories {
                maven {
                    name = "minekot"
                    url = uri(
                        if (version.toString().endsWith("SNAPSHOT")) {
                            "https://maven2.minekot.org/snapshots"
                        } else {
                            "https://maven2.minekot.org/releases"
                        },
                    )
                    credentials {
                        username = mavenUser.orNull
                        password = mavenPass.orNull
                    }
                }
            }

            publications.withType<MavenPublication>().configureEach {
                pom {
                    name.set(publishedArtifactName)
                    description.set("MineKot toolchain artifact ${project.path}")
                    url.set("https://github.com/MineKotLang/minekot-toolchain")
                    licenses {
                        license {
                            name.set("Apache License 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    organization {
                        name.set("MineKot")
                        url.set("https://foss.minekot.org")
                    }
                    developers {
                        mapOf(
                            "minekot" to "MineKot Team",
                            "guavadealer" to "GuavaDealer",
                        ).forEach { (devId, devName) ->
                            developer {
                                id.set(devId)
                                name.set(devName)
                                organization.set("MineKot")
                                organizationUrl.set("https://foss.minekot.org")
                            }
                        }
                    }
                }
            }
        }

        tasks.withType<PublishToMavenRepository>().configureEach {
            doFirst {
                if (repository.name == "minekot") {
                    require(mavenUser.isPresent && mavenPass.isPresent) {
                        "MineKot Maven publish requires MINEKOT_MAVEN_USERNAME and MINEKOT_MAVEN_PASSWORD."
                    }
                }
            }
        }
    }
}
