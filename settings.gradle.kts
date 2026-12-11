pluginManagement {
    repositories {
        val takUser = listOf("ARTIFACTORY_CONSUME_USER", "ARTIFACTORY_USER", "TAK_USERNAME")
            .firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) }
        val takPass = listOf("ARTIFACTORY_CONSUME_PASSWORD", "ARTIFACTORY_PASSWORD", "TAK_PASSWORD")
            .firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) }
        if (takUser != null && takPass != null) {
            maven {
                name = "takArtifactory"
                url = uri("https://artifacts.tak.gov/artifactory/maven-release")
                credentials {
                    username = takUser
                    password = takPass
                }
            }
            println("takArtifactory for plugins: enabled")
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

val takArtifactoryUrl = "https://artifacts.tak.gov/artifactory/maven-release"
val takUser = listOf("ARTIFACTORY_CONSUME_USER", "ARTIFACTORY_USER", "TAK_USERNAME")
    .firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) }
val takPass = listOf("ARTIFACTORY_CONSUME_PASSWORD", "ARTIFACTORY_PASSWORD", "TAK_PASSWORD")
    .firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) }
if (takUser != null && takPass != null) {
    gradle.extra["takArtifactoryUrl"] = takArtifactoryUrl
    gradle.extra["takArtifactoryUser"] = takUser
    gradle.extra["takArtifactoryPassword"] = takPass
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (takUser != null && takPass != null) {
            maven {
                name = "takArtifactory"
                url = uri(takArtifactoryUrl)
                credentials {
                    username = takUser
                    password = takPass
                }
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "weartak-plugin-omniblast"
include(":app")

