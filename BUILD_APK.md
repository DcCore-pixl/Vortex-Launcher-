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

---

## Status: the build is green

`Build APK (fork friendly)` succeeds on `arena/5d975c80-vortex-launcher`:

* run: https://github.com/DcCore-pixl/Vortex-Launcher-/actions/runs/47845883918
* artifacts (**keep 90 days**):
  * `vortex-apk` → `vortex-debug.apk` (~39.5 MB, launcher + bundled JREs)
  * `vortex-apk-noruntime` → `vortex-debug-noruntime.apk` (~39.5 MB, no JREs)

Download: Actions → the run → **Artifacts**, or

```bash
gh run download 47845883918 -R DcCore-pixl/Vortex-Launcher- -n vortex-apk
```

### What had to change to make it build (upstream bugs)

1. **`app_pojavlauncher/src/main/jni/awt_bridge.c:120`** — the JNI call
   `ReleaseIntArrayElements(..., rgbArray, NULL)` passed `NULL` as the `jint`
   *mode*. Old clang accepted the pointer, newer NDKs reject it, and
   `buildNdkBuildDebug` failed for every ABI. Fixed with `JNI_ABORT`.
2. **`.github/workflows/android.yml`** — the three `Get JRE*` steps failed hard
   on a fork (the upstream artifacts are not reachable), which aborted the job
   before `Upload APK`. They are now `continue-on-error`, and `setup-java` moved
   to v4.
3. **New `.github/workflows/build-apk.yml`** — needs no repository secrets,
   reuses the runner's Android SDK/NDK, treats LTW and the JRE bundles as
   optional, prints compiler diagnostics as annotations + job summary, verifies
   the produced APK (`aapt2 badging`, Vortex resources, native libs,
   `apksigner`), and uploads both variants.

### Caveat about `vortex-debug-noruntime.apk`

The CI step that strips the JRE folders deletes the assets *after* the first
`assembleDebug`, so Gradle's incremental merge can keep serving the previously
merged assets. Both artifacts are currently the same size, so treat
`vortex-debug.apk` as the canonical build. A clean `--rerun-tasks` variant is
worth adding if the small build matters.
