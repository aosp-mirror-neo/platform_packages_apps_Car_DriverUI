/*
 * Copyright 2024 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import com.google.protobuf.gradle.id
import com.google.protobuf.gradle.protobuf

plugins {
    kotlin("android")
    id("com.android.application")
    id("aaosApps.buildLogic")
    id("com.google.protobuf")
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.designcompose)
    id("jacoco")
}

aaosAppsBuildCfg { jdkToolchain.set(17) }

// Protobuf generator
protobuf {
    protoc { artifact = libs.protobuf.protoc.get().toString() }
    plugins {
        id("grpc") { artifact = libs.grpc.gen.java.get().toString() }
        id("grpckt") { artifact = libs.grpc.gen.kotlin.get().toString() + ":jdk8@jar" }
    }
    generateProtoTasks {
        all().configureEach {
            builtins { id("java") { option("lite") } }
            plugins {
                id("grpc") { option("lite") }
                id("grpckt") { option("lite") }
            }
        }
    }
}

var applicationID = "com.android.car.driverui"

android {
    namespace = applicationID

    defaultConfig {
        applicationId = applicationID
        minSdk = 32
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments +=
            mapOf("clearPackageData" to "true", "coverage" to "true")
        vectorDrawables.useSupportLibrary = true

        ksp { arg("appfunctions:aggregateAppFunctions", "true") }
    }

    signingConfigs {
        create("platformAosp") {
            val googleCert = gradle.extra["platformAospCertPath"].toString()
            storeFile =
                if (file(googleCert).exists()) file(googleCert)
                else file(gradle.extra["platformAospCertPath"].toString())
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("platformGoogle") {
            val googleCert = gradle.extra["platformGoogleCertPath"].toString()
            storeFile =
                if (file(googleCert).exists()) file(googleCert)
                else file(gradle.extra["platformGoogleCertPath"].toString())
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    flavorDimensions += listOf("device")
    productFlavors {
        create("default") {
            dimension = "device"
            isDefault = true
        }
        create("emulator") { dimension = "device" }

        if (file(gradle.extra["platformAospCertPath"].toString()).exists()) {
            create("platformAosp") {
                dimension = "device"
                signingConfig = signingConfigs.getByName("platformAosp")
            }
        }
        if (file(gradle.extra["platformGoogleCertPath"].toString()).exists()) {
            create("platformGoogle") {
                dimension = "device"
                signingConfig = signingConfigs.getByName("platformGoogle")
            }
        }
    }
    // Update signingConfigs.getName("platformAosp") below or change flavor to platformRelease
    // to test DriverUI on Cuttlefish
    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("platformAosp")
            enableAndroidTestCoverage = true
            isTestCoverageEnabled = true
        }
    }

    buildFeatures {
        compose = true
        viewBinding = true
        aidl = true
    }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}

dependencies {
    implementation(libs.designcompose)
    ksp(libs.designcompose.codegen)

    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha08")
    implementation("androidx.appfunctions:appfunctions-service:1.0.0-alpha08")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha08")

    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))

    // Display Safety proto files
    protobuf(files("proto"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.coil.compose)
    implementation(libs.compose.material)
    implementation(libs.compose.material.icons.extended.android)
    implementation(libs.compose.material3)
    implementation(libs.compose.runtime.livedata)
    implementation(libs.compose.runtime.livedata)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.grpc.kotlin.stub)
    implementation(libs.grpc.okhttp)
    implementation(libs.grpc.protobuf.lite)
    implementation(libs.grpc.stub)
    implementation(libs.material)
    implementation(libs.protobuf.kotlin.lite)

    implementation(project(":car-media-common"))
    implementation(project(":car-apps-common"))
    implementation(project(":car-telephony-common"))
    implementation(project(":car-app-card-host-lib"))
    implementation(project(":car-app-card-lib"))

    // SDV-Gateway client library. Includes gRPC functionality on top of the SDK stub.
    implementation(files("src/main/libs/libsdvgatewayclient-java.jar"))
    // Stub of the SDV-Gateway client library without gRPC dependencies.
    // The actual implementation is installed in the location
    // /apex/com.android.sdv.gateway.client/javalib/libsdvgatewayclient-java-sdk.jar
    compileOnly(files("src/main/libs/libsdvgatewayclient-java-sdk.jar"))

    compileOnly(files(project.extra["lib_car_system_stubs"].toString()))
    compileOnly(files(project.extra["lib_system_stubs"].toString()))

    // This is temporary, It will be replaced with unbundle stubs when available.
    compileOnly(files("displaycompat-service-stubs.jar"))

    debugImplementation(libs.compose.ui.tooling)
    androidTestCompileOnly(files(project.extra["lib_car_system_stubs"].toString()))
    androidTestCompileOnly(files(project.extra["lib_system_stubs"].toString()))

    // Test libs
    androidTestImplementation(libs.androidx.espresso.core) {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation(libs.androidx.espresso.contrib) {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation(libs.androidx.espresso.intents) {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation(project(":car-testing-common")) {
        exclude(
            group = "org.mockito"
        ) // Also exclude mockito-core from testing-common if it has old one
    }
    androidTestImplementation(libs.hamcrest)
    androidTestImplementation(libs.androidx.junit)
    // androidTestImplementation(libs.mockito.core) // Removed
    androidTestImplementation(
        "org.mockito.kotlin:mockito-kotlin:4.1.0"
    ) // Downgraded for dexmaker compatibility
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.google.truth)
    androidTestImplementation(
        libs.dexmaker.mockito.inline.extended
    ) // Restored for final class mocking
    // androidTestImplementation(libs.mockito.android) // Removed
    androidTestImplementation(libs.androidx.arch.core.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation("org.jetbrains.kotlin:kotlin-reflect:2.1.10")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
    testImplementation(
        "org.mockito.kotlin:mockito-kotlin:5.4.0"
    ) // Use explicit version compatible with JVM
    testImplementation(libs.google.truth)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.runner)
    testImplementation(libs.androidx.test.rules)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation(files(project.extra["lib_car_system_stubs"].toString()))
    testImplementation(files(project.extra["lib_system_stubs"].toString()))
    testImplementation(libs.mockito.inline)
    testImplementation(files("displaycompat-service-stubs.jar")) // Needed for Cluster spying
}

android {
    packaging {
        resources {
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE-notice.md"
            pickFirsts += "META-INF/services/org.mockito.plugins.MockMaker"
            pickFirsts += "META-INF/*.kotlin_module"
        }
    }
}

tasks.register<JacocoReport>("manualCoverageReport") {
    group = "Reporting"
    description = "Generates Jacoco coverage report from manual coverage.ec"

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val debugTree =
        fileTree("${layout.buildDirectory.get()}/tmp/kotlin-classes/platformGoogleDebug")
    val mainSrc = "${project.projectDir}/src/main/java"

    sourceDirectories.setFrom(files(mainSrc))
    classDirectories.setFrom(
        fileTree(layout.buildDirectory) {
            include("**/tmp/kotlin-classes/platformGoogleDebug/**")
            include("**/intermediates/javac/platformGoogleDebug/**")
            exclude(
                "**/R.class",
                "**/R$*.class",
                "**/BuildConfig.*",
                "**/Manifest*.*",
                "**/*Test*.*",
            )
        }
    )
    executionData.setFrom(
        files(
            "${layout.buildDirectory.get()}/coverage.ec",
            fileTree(buildDir)
                .include(
                    "outputs/unit_test_code_coverage/platformGoogleDebugUnitTest/testPlatformGoogleDebugUnitTest.exec"
                ),
            fileTree(buildDir).include("jacoco/testPlatformGoogleDebugUnitTest.exec"),
            fileTree(buildDir)
                .include("outputs/code_coverage/debugAndroidTest/connected/*coverage.ec"),
        )
    )
}

dependencies { androidTestImplementation(files("src/main/libs/libsdvgatewayclient-java-sdk.jar")) }

android { defaultConfig { multiDexEnabled = true } }

dependencies { androidTestImplementation("androidx.multidex:multidex:2.0.1") }

afterEvaluate {
    println("Final testInstrumentationRunner: " + android.defaultConfig.testInstrumentationRunner)
}
