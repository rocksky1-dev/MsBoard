plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.rocksky.msboard"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.msboard.shivam"
        minSdk = 24
        targetSdk = 34
        versionCode = ((System.currentTimeMillis() / 1000L) - 1700000000L).toInt().coerceAtLeast(100)
        versionName = "1.0.${System.getenv("GITHUB_RUN_NUMBER") ?: "1"}"

        vectorDrawables {
            useSupportLibrary = true
        }

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        }
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("msboard-fixed.keystore")
            storePassword = "msboard123"
            keyAlias = "msboard"
            keyPassword = "msboard123"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = false
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("com.google.mlkit:digital-ink-recognition:18.1.0")
    implementation("org.apache.commons:commons-compress:1.26.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}

tasks.configureEach {
    if (name == "preBuild") {
        doFirst {
            val resDir = file("src/main/res")
            if (resDir.exists()) {
                resDir.walkTopDown().filter { it.isFile && it.extension.equals("webp", ignoreCase = true) }.forEach { webp ->
                    val stem = webp.nameWithoutExtension
                    listOf("jpg", "jpeg", "png").forEach { ext ->
                        val dup = file("${webp.parentFile.absolutePath}/$stem.$ext")
                        if (dup.exists()) dup.delete()
                    }
                }
            }
        }
    }
}
