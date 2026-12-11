plugins {
    id("com.android.application") version "8.7.2"
    id("org.jetbrains.kotlin.android") version "2.0.21"
}

android {
    namespace = "com.weartak.plugin.appteamplate"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.weartak.plugin.omniblast"
        minSdk = 30
        targetSdk = 34
        val pipelineIid = System.getenv("CI_PIPELINE_IID")
        val commitSha = System.getenv("CI_COMMIT_SHA")
        val gitlabCi = System.getenv("GITLAB_CI") == "true"
        if (gitlabCi || pipelineIid != null || commitSha != null) {
            val iid = pipelineIid?.toIntOrNull()
            require(iid != null && iid in 1..9999) {
                "CI_PIPELINE_IID must be an integer from 1 to 9999"
            }
            require(commitSha != null && commitSha.matches(Regex("[0-9a-f]{40}"))) {
                "CI_COMMIT_SHA must be a full lowercase commit SHA"
            }
            versionCode = 590 * 10000 + iid
            versionName = "5.9.0-p$iid+${commitSha.take(8)}"
        } else {
            versionCode = 2
            versionName = "5.9.0"
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            if (gradle.extra.has("takArtifactoryUrl")) {
                it.systemProperty("robolectric.dependency.repo.id", "takArtifactory")
                it.systemProperty("robolectric.dependency.repo.url", gradle.extra["takArtifactoryUrl"]!!)
                it.systemProperty("robolectric.dependency.repo.username", gradle.extra["takArtifactoryUser"]!!)
                it.systemProperty("robolectric.dependency.repo.password", gradle.extra["takArtifactoryPassword"]!!)
            }
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set(3)
        }
    }
}

apply(from = rootProject.file("gradle/weartak-sideload-debug.gradle"))
apply(from = rootProject.file("gradle/weartak-sideload-production.gradle"))

dependencies {
    debugImplementation(files("libs/weartak-plugin-sdk-debug.aar"))
    releaseImplementation(files("libs/weartak-plugin-sdk-release.aar"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
}
