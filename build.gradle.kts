import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

plugins {
    base
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}

val libraryGroup = providers.gradleProperty("GROUP").get()
val libraryVersion = providers.gradleProperty("VERSION_NAME").get()

subprojects {
    group = libraryGroup
    version = libraryVersion

    pluginManager.withPlugin("maven-publish") {
        extensions.configure<PublishingExtension> {
            repositories {
                mavenLocal()
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/maceip/rikkaui-promptkit")
                    credentials {
                        username = System.getenv("GITHUB_ACTOR")
                            ?: findProperty("gpr.user") as String?
                        password = System.getenv("GITHUB_TOKEN")
                            ?: findProperty("gpr.key") as String?
                    }
                }
            }
            publications.withType<MavenPublication>().configureEach {
                pom {
                    url.set("https://github.com/maceip/rikkaui-promptkit")
                    licenses {
                        license {
                            name.set("Apache-2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                        license {
                            name.set("MIT (PromptKit port)")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }
                    developers {
                        developer {
                            id.set("maceip")
                            name.set("Ryan")
                        }
                    }
                    scm {
                        url.set("https://github.com/maceip/rikkaui-promptkit")
                        connection.set("scm:git:git://github.com/maceip/rikkaui-promptkit.git")
                        developerConnection.set("scm:git:ssh://git@github.com/maceip/rikkaui-promptkit.git")
                    }
                }
            }
        }
    }
}
