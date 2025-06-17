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
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("platformAosp") {
            storeFile = file(gradle.extra["platformAospCertPath"].toString())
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
    }
    // Update signingConfigs.getName("platformAosp") below or change flavor to platformRelease
    // to test DriverUI on Cuttlefish
    buildTypes { getByName("debug") { signingConfig = signingConfigs.getByName("debug") } }

    dexOptions { javaMaxHeapSize = "6g" }

    buildFeatures {
        compose = true
        viewBinding = true
        aidl = true
    }
}

dependencies {
    implementation(libs.designcompose)
    ksp(libs.designcompose.codegen)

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

    // Stub of the SDV-Gateway client library. The actual implementation is installed in the
    // location /apex/com.sdv.google.gateway.client/javalib/libsdvgatewayclient-java-sdk.jar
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
    androidTestImplementation(project(":car-testing-common"))
    androidTestImplementation(libs.hamcrest)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.google.truth)
    androidTestImplementation(libs.dexmaker.mockito.inline.extended)
    androidTestImplementation(libs.androidx.arch.core.testing)
}
