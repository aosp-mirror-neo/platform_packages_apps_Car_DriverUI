*All additions to this file must be as brief as possible in order to preserve model context.*

# DriverUI

This directory contains the DriverUI project, which is a submodule of the AAOS Gradle project. DriverUI uses `aaos-apps-gradle-project` to run Gradle tasks.

## Working Directory (**HUMANS READ THIS**)

When working with changes that affect multiple projects, gemini must be launched from `packages/apps/Car` so it can write to all files. To work with Cluster_gen.kt it should be launched from main repo folder.

## Automotive Design Compose for UI

DriverUI uses Automotive Design Compose library that allows converting Figma Designs to Compose UI.
-   `src/main/java/com/android/car/driverui/MainActivity.kt`: The main entry point for the application.
-   `src/main/java/com/android/car/driverui/figma/cluster/Cluster.kt`: Contains all UI nodes from Figma and binding to the nodes and states.

## Building

To build DriverUI, use the following commands from the `aaos-apps-gradle-project` directory:

-   **Build:** `./gradlew :driver-ui:build`
-   **Assemble Debug:** `./gradlew :driver-ui:assembleDebug`

Follow the same pattern for other Gradle tasks.

## Formatting

All code must be formatted with `ktfmt`. To format the code, run the following command from the `aaos-apps-gradle-project` directory:

```bash
./gradlew :driver-ui:ktfmtFormat
```

Run this command after making changes and before trying to build.

## Commit Messages

Commit messages should follow this format:

```
A brief, one-line summary

A more detailed description of the changes.

Bug: [Bug number]
Test: [How you tested the change]
Relnote: [Release note, or "N/A"]
```

## Note

Don't run Gradle project-wide builds or tests unless specifically asked to. It's better to run tasks specific to `driver-ui`. Do not run `lint` tasks, as most of the project does not pass lint checks.
