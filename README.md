<!--
 * Copyright 2025 The Android Open Source Project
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
  -->

# DriverUI using Automotive Design for Compose

## Introduction

The DriverUI is a reference implementation of the Android Instrument Cluster2 API using [Automotive Design for Compose](https://github.com/google/automotive-design-compose) and replaces the [Instrument Cluster1 API](https://source.android.com/docs/devices/automotive/displays/cluster_api) based implementation. Cluster2 doesn't use the InstrumentClusterRenderingService and requires Android 15 to build and run.

## Getting Started

### External
DriverUI is available as part of unbundled codebase, which can be accessed from **ub-automotive-master** branch.

```shell
mkdir ub-automotive-master && cd ub-automotive-master
repo init -u https://android.googlesource.com/platform/manifest -b ub-automotive-master
repo sync -cq
```
See [Integration guide]([https://source.android.com/docs/automotive/unbundled_apps/integration]) for more info about unbundled and Google source.

### Internal
Unbundled codebase from development(internal) branch **main-car-apps-dev**. This branch is internal to Google and is used for DriverUI development.

```shell
mkdir main-car-apps-dev && cd main-car-apps-dev
repo init -u sso://googleplex-android.git.corp.google.com/platform/manifest -b main-car-apps-dev -g car-apps-gradle && repo sync -cq
```

## Building the DriverUI

In Android Studio, import the following gradle file:

`packages/apps/Car/libs/aaos-apps-gradle-project/build.gradle`

This is the main gradle project with all unbundled apps including DriverUI. Build the project using gradle.

```shell
# To build only DriverUI module of aaos-apps-gradle-project use
./gradlew :driver-ui:assemble
```
After a successful build, the DriverUI apk is available at:
`out/aaos-apps-gradle-build/driver-ui/outputs/apk/default/debug/driver-ui-default-debug.apk`

DriverUI code is available at:
`packages/apps/Car/DriverUI`

**Note**: All the gradle tasks are run via aaos-apps-gradle-project as DriverUI is a submodule of main gradle project.


### Building with a released version of Automotive Design for Compose

- Gradle will use the version specified for `designcompose` in `packages/apps/Car/libs/aaos-apps-gradle-project/gradle/libs.versions.toml`.
- Automotive Design for Compose releases can be found [here](https://github.com/google/automotive-design-compose/releases)

DriverUI releases are built and tested with the designcompose version in `packages/apps/Car/libs/aaos-apps-gradle-project/gradle/libs.versions.toml`.
Using any other version may result in unexpected build or runtime errors.


## Setting DriverUI as the default Cluster Activity.

DriverUI runs as a privileged app in Android and is automatically started by AAOS. DriverUI uses `ClusterHomeManager(Cluster2)` to interact with CarService.

See ClusterHomeSample [Documentation](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/Car/Cluster/ClusterHomeSample/README.md) and [Code](https://cs.android.com/android/platform/superproject/main/+/main:packages/apps/Car/Cluster/ClusterHomeSample/) to update RRO configurations to run DriverUI as default Cluster App.

## Figma sample documents for DriverUI

You can find sample Figma documents for the DriverUI in the codebase at `packages/apps/Car/DriverUI/src/main/assets/DriverUI.fig`. Import this file into Figma to access and modify the designs.

## Setting your Figma access token in the DriverUI

Append **--user 0** to the command listed in the [Live Update Setup](https://google.github.io/automotive-design-compose/docs/live-update/setup#FigmaTokenWithAdb) instructions.  This is needed because the DriverUI runs as system user (i.e. user ID 0).

Example:

```shell

adb shell am startservice -n "com.android.car.driverui/com.android.designcompose.ApiKeyService" -a setApiKey -e ApiKey $FIGMA_ACCESS_TOKEN --user 0

```

## Testing and Coverage

DriverUI includes a script to run instrumented tests and generate code coverage reports.

### Running Tests with Coverage

To run tests and generate a coverage report, use the provided script from the `packages/apps/Car/DriverUI` directory:

```shell
./run_coverage.sh
```

This script performs the following steps:
1.  **Build**: Compiles the app and test APKs (`assemblePlatformGoogleDebug` and `assemblePlatformGoogleDebugAndroidTest`).
2.  **Install**: Installs both APKs to the connected device (user 10).
3.  **Run Tests**: Executes instrumented tests with coverage enabled.
4.  **Extract Coverage**: Pulls the `coverage.ec` file from the device.
5.  **Generate Report**: Creates a Jacoco HTML report.

The report will be available at:
`out/aaos-apps-gradle-build/driver-ui/reports/jacoco/manualCoverageReport/html/index.html`

### Manual Test Execution

You can also run tests using Gradle directly from the `aaos-apps-gradle-project` directory:

```shell
./gradlew :driver-ui:connectedPlatformAospDebugAndroidTest
```