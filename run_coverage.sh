#!/bin/bash
set -e # Exit immediately if a command exits with a non-zero status

# --- Argument Parsing ---
ADB_DEVICE_FLAG=""
while getopts ":s:" opt; do
  case ${opt} in
    s)
      ADB_DEVICE_FLAG="-s $OPTARG"
      ;;
    \?)
      echo "Invalid option: -$OPTARG" >&2
      exit 1
      ;;
    :)
      echo "Option -$OPTARG requires an argument." >&2
      exit 1
      ;;
  esac
done

if [ -z "$ADB_DEVICE_FLAG" ] && [ -n "$ANDROID_SERIAL" ]; then
  ADB_DEVICE_FLAG="-s $ANDROID_SERIAL"
fi

# --- Configuration ---
# Calculate the repo root relative to this script (assuming script is in packages/apps/Car/DriverUI)
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
REPO_ROOT="$SCRIPT_DIR/../../../.."
# gradlew is in packages/apps/Car/libs/aaos-apps-gradle-project
GRADLE_DIR="$SCRIPT_DIR/../libs/aaos-apps-gradle-project"
GRADLE_WRAPPER="./gradlew"
OUTPUT_DIR="$REPO_ROOT/out/aaos-apps-gradle-build/driver-ui"
APK_PATH_MAIN="$OUTPUT_DIR/outputs/apk/platformGoogle/debug/driver-ui-platformGoogle-debug.apk"
APK_PATH_TEST="$OUTPUT_DIR/outputs/apk/androidTest/platformGoogle/debug/driver-ui-platformGoogle-debug-androidTest.apk"
COVERAGE_FILE_DEVICE="/data/user/10/com.android.car.driverui/files/coverage.ec"
COVERAGE_FILE_LOCAL="$SCRIPT_DIR/coverage.ec"
COVERAGE_FILE_DEST="$OUTPUT_DIR/coverage.ec"
REPORT_PATH="$OUTPUT_DIR/reports/jacoco/manualCoverageReport/html/index.html"

# --- Step 1: Build ---
echo "========================================"
echo "    Building DriverUI APKs"
echo "========================================"
# Run gradle from the directory where settings.gradle.kts lives
(cd "$GRADLE_DIR" && "$GRADLE_WRAPPER" clean :driver-ui:assemblePlatformGoogleDebug :driver-ui:assemblePlatformGoogleDebugAndroidTest)

# --- Step 2: Install ---
echo "========================================"
echo "    Installing APKs"
# echo "DEBUG: ADB Flags: $ADB_DEVICE_FLAG"
echo "========================================"
echo "Installing Main APK..."
adb $ADB_DEVICE_FLAG uninstall --user 10 com.android.car.driverui || true
adb $ADB_DEVICE_FLAG uninstall --user 10 com.android.car.driverui.test || true
adb $ADB_DEVICE_FLAG install --user 10 -r -g -t "$APK_PATH_MAIN"
echo "Installing Test APK..."
adb $ADB_DEVICE_FLAG install --user 10 -r -g -t "$APK_PATH_TEST"

# --- Step 3: Run Tests ---
echo "========================================"
echo "    Running Instrumented Tests"
echo "========================================"
# Temporarily disable 'exit on error' because tests might fail (e.g. strict mocking)
# but we still want to collect coverage from the passing ones.
set +e
adb $ADB_DEVICE_FLAG shell am instrument -w -r --user 10 \
    -e coverage true \
    -e package com.android.car.driverui \
    com.android.car.driverui.test/androidx.test.runner.AndroidJUnitRunner
TEST_EXIT_CODE=$?
set -e

echo "Tests finished with exit code: $TEST_EXIT_CODE"

# --- Step 4: Extract Coverage ---
echo "========================================"
echo "    Extracting Coverage Data"
echo "========================================"
echo "Restarting ADB as root to access app data..."
adb $ADB_DEVICE_FLAG root
adb $ADB_DEVICE_FLAG wait-for-device

echo "Pulling coverage file..."
adb $ADB_DEVICE_FLAG pull "$COVERAGE_FILE_DEVICE" "$COVERAGE_FILE_LOCAL"

# Verify file exists and is not empty
if [ ! -s "$COVERAGE_FILE_LOCAL" ]; then
    echo "ERROR: Extracted coverage file is empty or missing. Check device logs."
    exit 1
fi

echo "Copying coverage file to build directory..."
cp "$COVERAGE_FILE_LOCAL" "$COVERAGE_FILE_DEST"

# --- Step 5: Generate Report ---
echo "========================================"
echo "    Generating HTML Report"
echo "========================================"
(cd "$GRADLE_DIR" && "$GRADLE_WRAPPER" :driver-ui:manualCoverageReport --rerun-tasks)

# --- Step 6: Open Report ---
echo "========================================"
echo "    Success! Report generated."
echo "========================================"
echo "Report path: $REPORT_PATH"

if command -v xdg-open &> /dev/null; then
    xdg-open "$REPORT_PATH"
else
    echo "Open the file above in your browser to view the report."
fi
