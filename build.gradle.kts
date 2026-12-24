plugins {
    kotlin("multiplatform") version "2.0.21"
    kotlin("plugin.serialization") version "2.0.21"
    id("com.android.library") version "8.2.0"
    id("io.gitlab.arturbosch.detekt") version "1.23.8"
    id("org.jetbrains.kotlinx.kover") version "0.9.1"
    id("org.sonarqube") version "6.0.1.5171"
    id("maven-publish")
}

sonar {
    properties {
        property("sonar.projectKey", "oleh-liskovych_the-silent-room-sdk")
        property("sonar.organization", "oleh-liskovych")
        property("sonar.host.url", "https://sonarcloud.io")
        // Main and test sources must be disjoint sets, or Sonar refuses to index.
        property("sonar.sources", "src/commonMain,src/androidMain,src/iosMain,src/jsMain")
        property("sonar.tests", "src/commonTest")
        property("sonar.exclusions", "**/build/**")
        // Feed Detekt's findings into the Sonar dashboard alongside Sonar's own rules.
        property(
            "sonar.kotlin.detekt.reportPaths",
            "build/reports/detekt/detekt.xml"
        )
        // Kover emits JaCoCo-compatible XML; coverage is measured by the android
        // release unit-test run (common + android code).
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            "build/reports/kover/reportRelease.xml"
        )
    }
}

kover {
    reports {
        verify {
            // Don't fail `build`/`check`: the dedicated CI `coverage` job is the
            // single enforcement point. Locally this prints a warning instead.
            warningInsteadOfFailure = true
            rule("Minimum line coverage") {
                minBound(providers.gradleProperty("coverageMinLine").get().toInt())
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    // The plain `detekt` task doesn't know KMP source-set layout; point it at all of src/.
    source.setFrom(files("src"))
}

group = "com.silentroom"
// Defaults to a -SNAPSHOT version (see gradle.properties); the release workflow
// overrides it with -PsdkVersion=<x.y.z> derived from the git tag.
version = providers.gradleProperty("sdkVersion").get()

kotlin {
    androidTarget {
        publishLibraryVariants("release")
        compilations.all {
            kotlinOptions {
                jvmTarget = "17"
            }
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "SilentRoomSDK"
        }
    }

    js(IR) {
        browser()
        nodejs()
        binaries.library()
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("io.ktor:ktor-client-core:3.0.3")
                implementation("io.ktor:ktor-client-content-negotiation:3.0.3")
                implementation("io.ktor:ktor-serialization-kotlinx-json:3.0.3")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
                implementation("io.insert-koin:koin-core:4.0.0")
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation("io.ktor:ktor-client-mock:3.0.3")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
            }
        }

        val androidMain by getting {
            dependencies {
                implementation("io.ktor:ktor-client-android:3.0.3")
            }
        }

        val iosX64Main by getting
        val iosArm64Main by getting
        val iosSimulatorArm64Main by getting
        val iosMain by creating {
            dependsOn(commonMain)
            iosX64Main.dependsOn(this)
            iosArm64Main.dependsOn(this)
            iosSimulatorArm64Main.dependsOn(this)
            dependencies {
                implementation("io.ktor:ktor-client-darwin:3.0.3")
            }
        }

        val jsMain by getting {
            dependencies {
                implementation("io.ktor:ktor-client-js:3.0.3")
            }
        }
    }
}

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/oleh-liskovych/the-silent-room-sdk")
            credentials {
                // In Actions these come from the built-in token; locally from
                // ~/.gradle/gradle.properties (gpr.user / gpr.key).
                username = System.getenv("GITHUB_ACTOR")
                    ?: providers.gradleProperty("gpr.user").orNull
                password = System.getenv("GITHUB_TOKEN")
                    ?: providers.gradleProperty("gpr.key").orNull
            }
        }
    }
}

android {
    namespace = "com.silentroom.sdk"
    compileSdk = 34
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
