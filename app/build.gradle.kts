// AetherDSP v0.2.1 Alpha
// ARM64 Rootless Android DSP
// Based on RootlessJamesDSP

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")

    id("com.google.devtools.ksp") version AndroidConfig.kspVersion

    id("dev.rikka.tools.refine") version AndroidConfig.rikkaRefineVersion

    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.0"
}

android {

    val supportedAbis = setOf("arm64-v8a")

    compileSdk = AndroidConfig.compileSdk

    namespace = "me.timschneeberger.rootlessjamesdsp"

    project.setProperty(
        "archivesBaseName",
        "AetherDSP-v0.2.1-alpha"
    )

    defaultConfig {

        targetSdk = AndroidConfig.targetSdk

        versionCode = 3
        versionName = "0.2.1-alpha"

        manifestPlaceholders["label"] = "AetherDSP"

        manifestPlaceholders["crashlyticsCollectionEnabled"] = "false"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "COMMIT_COUNT",
            "\"${getCommitCount()}\""
        )

        buildConfigField(
            "String",
            "COMMIT_SHA",
            "\"${getGitSha()}\""
        )

        buildConfigField(
            "String",
            "BUILD_TIME",
            "\"${getBuildTime()}\""
        )

        buildConfigField(
            "boolean",
            "PREVIEW",
            "false"
        )

        buildConfigField(
            "boolean",
            "PLUGIN",
            "false"
        )

        // Native audio engine

        externalNativeBuild {

            cmake {

                arguments.addAll(
                    listOf(
                        "-DANDROID_ARM_NEON=ON",
                        "-DNO_CRASHLYTICS=1"
                    )
                )

                cFlags.add(
                    "-std=gnu11 " +
                    "-Wno-incompatible-pointer-types " +
                    "-Wno-implicit-int " +
                    "-Wno-implicit-function-declaration"
                )
            }
        }

        // ARM64 architecture

        ndk {
            abiFilters += supportedAbis
        }
    }

    // Build configurations

    buildTypes {

        getByName("debug") {

            applicationIdSuffix = ".debug"

            versionNameSuffix = "-${getCommitCount()}"

            manifestPlaceholders[
                "crashlyticsCollectionEnabled"
            ] = "false"
        }

        getByName("release") {

            manifestPlaceholders[
                "crashlyticsCollectionEnabled"
            ] = "false"

            isMinifyEnabled = false

            isShrinkResources = false

            signingConfig = signingConfigs.getByName("debug")
        }

        create("preview") {

            initWith(getByName("release"))

            buildConfigField(
                "boolean",
                "PREVIEW",
                "true"
            )

            versionNameSuffix = "-${getCommitCount()}"

            matchingFallbacks.add("release")

            manifestPlaceholders[
                "crashlyticsCollectionEnabled"
            ] = "false"
        }
    }

    // Product variants

    flavorDimensions += "version"
    flavorDimensions += "dependencies"

    productFlavors {

        // Preferred lightweight dependency variant

        create("fdroid") {

            dimension = "dependencies"

            buildConfigField(
                "boolean",
                "FOSS_ONLY",
                "true"
            )
        }

        // Retained for source compatibility

        create("full") {

            dimension = "dependencies"

            buildConfigField(
                "boolean",
                "FOSS_ONLY",
                "false"
            )
        }

        // AetherDSP Rootless Edition

        create("rootless") {

            dimension = "version"

            applicationId = "com.aetherdsp.audio"

            manifestPlaceholders["label"] = "AetherDSP"

            minSdk = 29

            buildConfigField(
                "boolean",
                "ROOTLESS",
                "true"
            )

            buildConfigField(
                "boolean",
                "PLUGIN",
                "false"
            )
        }

        // Original root flavor

        create("root") {

            dimension = "version"

            applicationId = "james.dsp"

            manifestPlaceholders["label"] = "JamesDSP"

            minSdk = 26

            buildConfigField(
                "boolean",
                "ROOTLESS",
                "false"
            )

            buildConfigField(
                "boolean",
                "PLUGIN",
                "false"
            )
        }

        // Original plugin flavor

        create("plugin") {

            dimension = "version"

            minSdk = 26

            buildConfigField(
                "boolean",
                "ROOTLESS",
                "false"
            )

            buildConfigField(
                "boolean",
                "PLUGIN",
                "true"
            )
        }
    }

    // Source directories

    sourceSets {

        getByName("debug").res.srcDirs(
            "src/debug/res"
        )
    }

    // ARM64-specific APK generation

    splits {

        abi {

            isEnable = true

            reset()

            include("arm64-v8a")

            isUniversalApk = false
        }
    }

    // Android lint

    lint {

        abortOnError = false

        checkReleaseBuilds = false

        disable += "ObsoleteSdkInt"
    }

    // Java configuration

    compileOptions {

        sourceCompatibility = JavaVersion.VERSION_17

        targetCompatibility = JavaVersion.VERSION_17
    }

    // Kotlin configuration

    kotlinOptions {

        jvmTarget = "17"
    }

    // Android build features

    buildFeatures {

        viewBinding = true

        buildConfig = true

        aidl = false

        renderScript = false

        shaders = false
    }

    // Native CMake configuration

    externalNativeBuild {

        cmake {

            path = file("src/main/cpp/CMakeLists.txt")

            version = "3.22.1"
        }
    }
}

dependencies {

    // Kotlin

    implementation(
        "org.jetbrains.kotlin:kotlin-reflect:2.0.20"
    )

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0"
    )

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.1"
    )

    implementation(
        "org.jetbrains.kotlinx:kotlinx-serialization-json:1.5.0"
    )

    // AndroidX

    implementation(
        "androidx.core:core-ktx:1.15.0"
    )

    implementation(
        "androidx.appcompat:appcompat:1.7.0"
    )

    implementation(
        "androidx.lifecycle:lifecycle-livedata-ktx:2.8.7"
    )

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7"
    )

    implementation(
        "androidx.constraintlayout:constraintlayout:2.2.0"
    )

    implementation(
        "androidx.recyclerview:recyclerview:1.3.2"
    )

    implementation(
        "androidx.navigation:navigation-fragment-ktx:2.8.4"
    )

    implementation(
        "androidx.navigation:navigation-ui-ktx:2.8.4"
    )

    implementation(
        "androidx.preference:preference-ktx:1.2.1"
    )

    implementation(
        "androidx.databinding:databinding-runtime:8.7.3"
    )

    implementation(
        "androidx.work:work-runtime-ktx:2.10.0"
    )

    implementation(
        "androidx.mediarouter:mediarouter:1.7.0"
    )

    // Material UI

    implementation(
        "com.google.android.material:material:1.9.0"
    )

    // Dependency injection

    implementation(
        "io.insert-koin:koin-android:3.3.3"
    )

    // Firebase dependencies
    // Included only in the original Full variant

    "fullImplementation"(
        platform(
            "com.google.firebase:firebase-bom:33.7.0"
        )
    )

    "fullImplementation"(
        "com.google.firebase:firebase-analytics-ktx"
    )

    "fullImplementation"(
        "com.google.firebase:firebase-crashlytics-ktx"
    )

    "fullImplementation"(
        "com.google.firebase:firebase-crashlytics-ndk"
    )

    // Web API compatibility

    implementation(
        "com.google.code.gson:gson:2.11.0"
    )

    implementation(
        "com.squareup.retrofit2:retrofit:2.11.0"
    )

    implementation(
        "com.squareup.retrofit2:converter-gson:2.11.0"
    )

    implementation(
        "com.squareup.retrofit2:converter-scalars:2.9.0"
    )

    // Logging

    implementation(
        "com.jakewharton.timber:timber:5.0.1"
    )

    implementation(
        "com.github.bastienpaulfr:Treessence:1.0.0"
    )

    // File handling

    implementation(
        "org.kamranzafar:jtar:2.3"
    )

    implementation(
        "com.squareup.okio:okio:3.6.0"
    )

    // Room database

    val roomVersion = "2.6.1"

    implementation(
        "androidx.room:room-runtime:$roomVersion"
    )

    ksp(
        "androidx.room:room-compiler:$roomVersion"
    )

    implementation(
        "androidx.room:room-ktx:$roomVersion"
    )

    // Live programmable DSP editor

    implementation(
        project(":codeview")
    )

    // Shizuku API

    implementation(
        "dev.rikka.shizuku:api:${AndroidConfig.shizukuVersion}"
    )

    implementation(
        "dev.rikka.shizuku:provider:${AndroidConfig.shizukuVersion}"
    )

    // Backup file access

    implementation(
        "com.github.tachiyomiorg:unifile:17bec43"
    )

    // Root-specific dependencies

    "rootImplementation"(
        "com.github.topjohnwu.libsu:core:5.0.4"
    )

    // Existing platform compatibility libraries

    implementation(
        "dev.rikka.tools.refine:runtime:${AndroidConfig.rikkaRefineVersion}"
    )

    implementation(
        "org.lsposed.hiddenapibypass:hiddenapibypass:4.3"
    )

    compileOnly(
        project(":hidden-api-refined")
    )

    implementation(
        project(":hidden-api-impl")
    )

    // Debug utilities

    debugImplementation(
        "com.squareup.leakcanary:leakcanary-android:2.10"
    )

    debugImplementation(
        "com.plutolib:pluto:2.0.9"
    )

    "previewImplementation"(
        "com.plutolib:pluto-no-op:2.0.9"
    )

    releaseImplementation(
        "com.plutolib:pluto-no-op:2.0.9"
    )

    debugImplementation(
        "com.plutolib.plugins:bundle-core:2.0.9"
    )

    "previewImplementation"(
        "com.plutolib.plugins:bundle-core-no-op:2.0.9"
    )

    releaseImplementation(
        "com.plutolib.plugins:bundle-core-no-op:2.0.9"
    )

    // Testing

    testImplementation(
        "junit:junit:4.13.2"
    )

    androidTestImplementation(
        "androidx.test.ext:junit:1.2.1"
    )

    androidTestImplementation(
        "androidx.test.espresso:espresso-core:3.6.1"
    )
}

// End of AetherDSP application configuration
