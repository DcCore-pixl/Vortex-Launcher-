# Building the Vortex Launcher APK

The dashboard UI is merged on `arena/5d975c80-vortex-launcher`. To get an
installable APK you need an Android toolchain: this UI cannot be compiled inside
a network-restricted sandbox, because the Gradle build has to fetch the Android
Gradle Plugin, AndroidX, JitPack widgets and the prebuilt JRE bundles.

## Option A — GitHub Actions (no local setup)

1. Push the branch (already done) or open a pull request against `v3_openjdk`.
2. `Android CI` (`.github/workflows/android.yml`) runs on every push and builds:
   - `app-debug.apk`
   - `app-debug-noruntime.apk` (no bundled JRE)
3. Download from the run's **Artifacts** section, or from
   `https://github.com/DcCore-pixl/Vortex-Launcher-/actions`.

Note: the "Upload onto the Google Play testing track" step is guarded by
`github.repository_owner == 'PojavLauncherTeam'`, so it is skipped on this fork.
Nothing else in the workflow is fork-specific.

## Option B — Local build

```bash
git clone https://github.com/DcCore-pixl/Vortex-Launcher-.git
cd Vortex-Launcher-
git checkout arena/5d975c80-vortex-launcher

# JDK 17+ for the app, JDK 8 compatible output for jre_lwjgl3glfw
export JAVA_HOME=/path/to/jdk-17

# 1. The launcher downloads the LTW renderer AAR at build time
cd app_pojavlauncher/libs
wget https://github.com/PojavLauncherTeam/LTW/releases/latest/download/ltw-release.aar
cd ../..

# 2. JRE 8 / 17 / 21 bundles (large, downloaded from CI artifacts)
#    https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/actions
#    place them at:
#      app_pojavlauncher/src/main/assets/components/jre       (jre8-pojav)
#      app_pojavlauncher/src/main/assets/components/jre-new   (jre17-pojav)
#      app_pojavlauncher/src/main/assets/components/jre-21    (jre21-pojav)

# 3. Generate the locale list, then build
bash scripts/languagelist_updater.sh
./gradlew :jre_lwjgl3glfw:build
./gradlew :app_pojavlauncher:assembleDebug
```

The APK lands in `app_pojavlauncher/build/outputs/apk/debug/`.

Without the JRE bundles from step 2 the build still succeeds, but the resulting
APK only runs versions whose runtime is installed on the device — that is what
the CI's "without runtime" artifact is.

## Requirements

| Tool | Version |
|---|---|
| JDK | 17 (21 also works, CI uses 21 for the jar modules) |
| Android SDK | platform 34, build-tools 34.0.0 |
| NDK | 25.2.9519653 |
| Gradle | wrapper (8.11) — use `./gradlew` |
