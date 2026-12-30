import com.android.build.api.dsl.androidLibrary
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.vanniktech.mavenPublish)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinSerialization)
}

group = "io.github.littlesurvival"
version = providers.gradleProperty("yamiboApiVersion").getOrElse("2.0.5")

kotlin {
    jvm()
    androidLibrary {
        namespace = "io.github.littlesurvival"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        withJava() // enable java compilation support
        withHostTestBuilder {}.configure {}
        withDeviceTestBuilder { sourceSetTreeName = "test" }

        compilations.configureEach { compilerOptions.configure { jvmTarget.set(JvmTarget.JVM_11) } }
    }
    iosArm64()
    iosSimulatorArm64()
    // linuxX64 removed — Compose Multiplatform does not support Linux native targets.

    sourceSets {
        commonMain.dependencies {
            implementation(libs.ktor.client.core)
            implementation(libs.okio)
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)

            // Compose Multiplatform
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
        }

        commonTest.dependencies { implementation(libs.kotlin.test) }

        jvmTest.dependencies { implementation(libs.ktor.client.mock) }

        androidMain.dependencies { implementation(libs.ktor.client.okhttp) }

        getByName("androidHostTest").dependencies { implementation(kotlin("test-junit")) }

        iosMain.dependencies { implementation(libs.ktor.client.darwin) }

        jvmMain.dependencies { implementation(libs.ktor.client.cio) }
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (!project.providers.gradleProperty("skipSigning").isPresent) {
        signAllPublications()
    }

    coordinates(group.toString(), "yamibo-api", version.toString())

    pom {
        name = "yamibo-api"
        description = "Kotlin Multiplatform client for the Yamibo REST API."
        inceptionYear = "2026"
        url = "https://github.com/LittleSurvival/yamibo-api"
        licenses {
            license {
                name = "yamibo-api Non-Commercial License"
                url = "https://github.com/LittleSurvival/yamibo-api/blob/v${project.version}/LICENSE"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "littlesurvival"
                name = "littlesurvival"
                url = "https://github.com/LittleSurvival"
            }
        }
        scm {
            url = "https://github.com/LittleSurvival/yamibo-api"
            connection = "scm:git:https://github.com/LittleSurvival/yamibo-api.git"
            developerConnection = "scm:git:ssh://git@github.com/LittleSurvival/yamibo-api.git"
        }
    }
}
