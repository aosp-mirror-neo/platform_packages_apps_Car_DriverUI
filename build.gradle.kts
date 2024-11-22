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

apply(plugin = "com.android.designcompose")

plugins {
    kotlin("android")
    id("com.android.application")
    id("aaosApps.buildLogic")

    alias(libs.plugins.ksp)
    alias(libs.plugins.designcompose)
    alias(libs.plugins.protobuf)

    id("buildSrc.jdk.jdk21")
}

// Protobuf generator
protobuf {
    protoc { artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}" }
    plugins {
        id("grpc") { artifact = "io.grpc:protoc-gen-grpc-java:1.65.1" }
        id("grpckt") { artifact = "io.grpc:protoc-gen-grpc-kotlin:1.4.1:jdk8@jar" }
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

@Suppress("UnstableApiUsage")
android {
    namespace = applicationID

    defaultConfig {
        applicationId = applicationID
        minSdk = 32
        targetSdk = project.extra["aaosLatestSDK"].toString().toInt()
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

    sourceSets {
        named("main") {
            jniLibs.srcDir("jniLibs")
        }
    }

    buildTypes { getByName("debug") { signingConfig = signingConfigs.getByName("debug") } }

    buildFeatures {
        compose = true
        viewBinding = true
        aidl = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = project.properties["composeCompilerVersion"].toString()
    }
}

dependencies {
    val grpc = "1.65.0"

    implementation(libs.designcompose)
    ksp(libs.designcompose.codegen)

    val composeBom = platform("androidx.compose:compose-bom:2023.06.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Display Safety proto files
    protobuf(files("proto"))

    // Libraries needed for SDV-Gateway
    implementation(files("src/main/libs/libsdvgatewayclient-java.jar"))

    implementation("androidx.activity:activity-compose:1.7.2")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.legacy:legacy-support-v4:1.0.0")
    implementation("androidx.lifecycle:lifecycle-service:2.6.1")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.6.1")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("com.google.android.material:material:1.9.0")
    implementation("io.grpc:grpc-protobuf-lite:$grpc")
    implementation("io.grpc:grpc-okhttp:$grpc")
    implementation("io.grpc:grpc-stub:$grpc")
    implementation("io.coil-kt:coil-compose:2.4.0")

    implementation("io.grpc:grpc-kotlin-stub:1.4.1")
    implementation(libs.protobuf.kotlin.lite)

    // Material
    implementation("androidx.compose.material:material-icons-extended-android:1.6.8")
    implementation("androidx.compose.material3:material3:1.2.1")

    implementation(project(":car-media-common"))
    implementation(project(":car-apps-common"))
    implementation(project(":car-telephony-common"))
    implementation(project(":car-app-card-host-lib"))
    implementation(project(":car-app-card-lib"))

    compileOnly(files(project.extra["lib_car_system_stubs"].toString()))
    compileOnly(files(project.extra["lib_system_stubs"].toString()))

    // This is temporary, It will be replaced with unbundle stubs when available.
    compileOnly(files("displaycompat-service-stubs.jar"))

    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestCompileOnly(files(project.extra["lib_car_system_stubs"].toString()))
    androidTestCompileOnly(files(project.extra["lib_system_stubs"].toString()))

    // Test libs
    androidTestImplementation("androidx.test.espresso:espresso-core:3.4.0") {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.4.0") {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.4.0") {
        exclude(group = "org.checkerframework", module = "checker")
    }
    androidTestImplementation("org.hamcrest:hamcrest:2.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.3")
    androidTestImplementation("androidx.test:core:1.5.0")
    androidTestImplementation("androidx.test:rules:1.5.0")
    androidTestImplementation("androidx.test:runner:1.5.0")
    androidTestImplementation("com.android.support.test:runner:1.0.2")
    androidTestImplementation("com.google.truth:truth:1.1.3")
    androidTestImplementation("com.linkedin.dexmaker:dexmaker-mockito-inline-extended:2.28.1")
}
