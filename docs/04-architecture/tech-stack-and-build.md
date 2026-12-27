# HiveDirector – Tech Stack and Build

As of: 2026-11-28. Status: binding.

The exact versions live in [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml). This document says what is used and why, not which patch version. When rebuilding, take the newest stable versions and update this list if a major version changes.

## Platform
| Item | Value |
|---|---|
| App name | HiveDirector |
| Application ID / namespace | `de.oswaldpitscheider.hivedirector` |
| Min SDK | 31 (Android 12) |
| Target and compile SDK | Target 37, compile 37.1 (Compose 1.13 needs the minor API level) |
| Java/Kotlin bytecode target | 17 |
| Gradle daemon JVM | 25 (toolchain pinned in `gradle/gradle-daemon-jvm.properties`) |
| License | Apache License 2.0, see `LICENSE` and `NOTICE` ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md)) |

## Libraries
| Purpose | Library | Status |
|---|---|---|
| Language | Kotlin | in place |
| UI | Jetpack Compose (BOM), Material 3, Activity Compose | in place |
| Adaptive navigation | Material 3 adaptive navigation suite (`NavigationSuiteScaffold`) from the Compose BOM, in `:app` ([ADR 0031](../07-decisions/0031-adaptive-navigation-suite.md)); the width limit of the content is `ReadableScaffold` in `:core:ui` | in place |
| Dependency injection | Hilt with KSP; KSP stays at 2.3.12 until [google/ksp#3286](https://github.com/google/ksp/issues/3286) is fixed, because 2.3.13 sometimes generates no code in parallel builds ([#108](https://github.com/oswin02/HiveDirector/issues/108)) | in place |
| Local database | Room with KSP and the Room Gradle plugin, schema exported to `core/data/schemas/` | in place |
| Navigation | Navigation 3 with an app-owned back stack ([ADR 0018](../07-decisions/0018-navigation-3.md)); Lifecycle ViewModel for Navigation 3 for one ViewModel store per screen | in place |
| ViewModels in Compose | Hilt Lifecycle ViewModel Compose (`hiltViewModel`, assisted ids), Lifecycle Runtime Compose (`collectAsStateWithLifecycle`) | in place |
| Device-local settings | DataStore Preferences ([ADR 0006](../07-decisions/0006-library-choices.md)) | in place |
| JSON | kotlinx-serialization-json, JSON elements only, without the compiler plugin ([ADR 0006](../07-decisions/0006-library-choices.md)) | in place |
| Sync folder | AndroidX DocumentFile on the Storage Access Framework ([ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md)) | in place |
| App in the foreground | Lifecycle Process (`ProcessLifecycleOwner`), starts a sync when the app is opened (SY-04) | in place |
| Coroutines | kotlinx-coroutines | in place |
| QR generation | ZXing core, used in `:core:ui` ([ADR 0006](../07-decisions/0006-library-choices.md)) | in place |
| QR scanning | CameraX + Google ML Kit Barcode Scanning, model built into the app ([ADR 0023](../07-decisions/0023-google-play.md)) | in place |
| PDF | `android.graphics.pdf.PdfDocument` (platform API, no extra library) | in place |
| Sharing files | AndroidX Core `FileProvider` in `:core:ui`, two providers ([ADR 0107](../07-decisions/0107-one-file-provider-for-the-cache.md)): `CacheFileSharing` for the files the app makes in its cache (PDF, CSV, ZIP, e.g. labels, register, logbook, bookings, the manual and the error report), `AttachmentSharing` for stored photos, receipts and reports | in place |
| Map | MapLibre Native for Android in `:feature:map` (the map view) and `:core:data` (start-up, cache), with the tiles of the OpenStreetMap server ([ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)) | in place |
| Map tile requests | OkHttp, handed to MapLibre in `:core:data` so that every request names the app ([ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)) | in place |
| Other internet access | `HttpURLConnection` (platform API, no extra library) in `:core:data`: weather data from the Open Data Hub ([ADR 0100](../07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md)) and the look-up of a shared Google Maps short link ([ADR 0052](../07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)) | in place |
| Third-party notices | AboutLibraries Gradle plugin in `:app` and AboutLibraries core in `:feature:about` ([ADR 0027](../07-decisions/0027-third-party-notices-from-build.md)) | in place |
| Software bill of materials | CycloneDX Gradle plugin in `:app` (`cyclonedxDirectBom`, release runtime classpath); the release workflow attaches it to every GitHub release ([ADR 0068](../07-decisions/0068-security-tooling.md)) | in place |
| Dependency checks | Dependabot, weekly, for Gradle and GitHub Actions; minor and patch updates grouped and merged by themselves once the CI is green ([ADR 0129](../07-decisions/0129-dependabot-merges-minor-and-patch-updates.md)); every action pinned by commit SHA ([ADR 0068](../07-decisions/0068-security-tooling.md)) | in place |
| Notifications | `AlarmManager` exact alarms + `NotificationManager` (one alarm per due day, [ADR 0022](../07-decisions/0022-one-daily-alarm.md)) | in place |

### Testing
| Purpose | Library |
|---|---|
| Test framework | JUnit 6 (Jupiter); JUnit 4 vintage engine for Robolectric |
| Test doubles | Hand-written fakes; no mocking library |
| Flow testing | Turbine |
| Coroutines | kotlinx-coroutines-test |
| Android on the JVM | Robolectric, AndroidX Test core and ext-junit |
| DI in tests | Hilt testing |
| Room migrations | Room testing (`MigrationTestHelper`) on Robolectric |
| UI | Compose UI test on Robolectric for the MVP flows; Espresso pinned to a version that runs on current Android in Robolectric |
| Screenshots | Roborazzi on Robolectric, `:app` only ([ADR 0020](../07-decisions/0020-screenshots-per-release.md)); fixed day and IDs ([ADR 0114](../07-decisions/0114-less-repository-growth.md)) |
| Coverage | JaCoCo from Gradle and the Android Gradle plugin, only with `-Pcoverage` ([ADR 0065](../07-decisions/0065-coverage-with-jacoco-on-demand.md)) |

## Build Structure
- Multi-module Gradle build with Kotlin DSL and a version catalog (`gradle/libs.versions.toml`).
- Typesafe project accessors are enabled (`projects.core.model`).
- Shared configuration lives in convention plugins in the included build `build-logic/`:

| Plugin ID | Applies |
|---|---|
| `hivedirector.android.application` | Android app plugin, SDK levels, Java 17, JUnit 6 + Robolectric test setup |
| `hivedirector.android.library` | Android library plugin, same SDK and test setup |
| `hivedirector.android.compose` | Compose compiler plugin, Compose BOM, UI, Material 3, tooling. Apply after one of the two above. |
| `hivedirector.jvm.library` | Kotlin/JVM plugin, Java 17, JUnit 6 test setup |
| `hivedirector.hilt` | KSP, Hilt, Hilt testing |
| `hivedirector.android.feature` | For `feature/*`: the library, Compose and Hilt plugins above, the namespace from the module name, Navigation 3 (`api`), the Compose lifecycle runtime and the Hilt ViewModel for Compose. Dependencies on other modules stay in the module's build file ([ADR 0106](../07-decisions/0106-convention-plugin-for-feature-modules.md)). |

- SDK and JVM levels are defined once in `ProjectConfig` in `build-logic`.
- Kotlin compiler warnings fail the build (`allWarningsAsErrors`), and test compilations opt in to `ExperimentalCoroutinesApi`, both set once in `build-logic` ([ADR 0117](../07-decisions/0117-compiler-warnings-fail-the-build.md)).
- All Android test tasks run on the JUnit Platform; Robolectric gets `--add-exports`/`--add-opens` for `java.base/jdk.internal.access`.
- `gradle.properties`: configuration cache and build cache on, non-transitive R classes, memory sized for an 8 GB machine. No secrets.

## Commands
```bash
./gradlew test            # all JVM and Robolectric tests; must pass before any work counts as done
./gradlew assembleDebug   # debug APK in app/build/outputs/apk/debug/
./gradlew assembleRelease # release APK, signed only if the signing properties exist
./gradlew bundleRelease   # release App Bundle (AAB) for Google Play, signed the same way
./gradlew coverageReport -Pcoverage  # tests with JaCoCo, a coverage report per module (ADR 0065)
```

Command-line builds need `JAVA_HOME` (JDK 17 or newer, e.g. Android Studio's bundled JBR) and `ANDROID_HOME` (Android SDK with platform 37.1).

## Continuous Integration
[`.github/workflows/ci.yml`](../../.github/workflows/ci.yml) runs `./gradlew test` and `./gradlew lintDebug` on GitHub Actions: for every pull request to `main` ([ADR 0123](../07-decisions/0123-ci-for-pull-requests.md)), nightly when `main` changed, in every release and when started by hand ([ADR 0012](../07-decisions/0012-github-actions-ci.md), [ADR 0095](../07-decisions/0095-ci-nightly-on-release-and-manually.md)). A push starts a run only when it belongs to a pull request to `main`; a push to a branch without one starts none, and a new push to a pull request cancels the run that is still going. The work runs in three parallel jobs with limits of their own, `test`, `lint` and `bundle` ([ADR 0115](../07-decisions/0115-ci-in-three-parallel-jobs.md)):

- Ubuntu runner with its preinstalled Android SDK; no `local.properties` and no secrets.
- JDK 25 (Temurin) for the pinned Gradle daemon JVM; bytecode still targets 17.
- Gradle cache and wrapper validation through `gradle/actions/setup-gradle`.
- Job `lint`: Android lint with `./gradlew lintDebug --continue`: an error fails the build, warnings do not. It catches calls to APIs missing on the minimum Android version, which the tests on newer API levels do not.
- Job `test` also runs the manual check and the tests of the helper scripts in `tools/` with `python3 -m unittest discover -s tools`.
- Job `bundle` builds the release App Bundle with R8, unsigned, without the release lint (job `lint` covers it), and checks it with `tools/dex-check.py` ([ADR 0111](../07-decisions/0111-r8-for-the-release-build.md)).
- Test and lint reports uploaded as an artifact when the build fails.

## Release Signing
Keys and passwords never go into the repository. The app module reads these properties from `~/.gradle/gradle.properties`:

```properties
HIVEDIRECTOR_KEYSTORE_FILE=/path/to/your-keystore.jks
HIVEDIRECTOR_STORE_PASSWORD=<store-password>
HIVEDIRECTOR_KEY_ALIAS=<key-alias>
HIVEDIRECTOR_KEY_PASSWORD=<key-password>
```

Without them, the release build is unsigned. For trying the release build on a test device, `-PHIVEDIRECTOR_SIGN_WITH_DEBUG_KEY=true` signs it with the debug key instead.

### Shrinking
The release build runs R8 with code shrinking, optimisation, obfuscation and resource shrinking ([ADR 0111](../07-decisions/0111-r8-for-the-release-build.md)). The app's own keep rules are in [`app/proguard-rules.pro`](../../app/proguard-rules.pro). `python3 tools/dex-check.py <app.aab>` fails when one of the three values is below 25 % or a protected name was renamed. To read a stack trace of a release, run `retrace` of the Android command-line tools with the mapping file of that version.

### Version
`versionName` and `versionCode` default to the values in `app/build.gradle.kts`. The optional properties `HIVEDIRECTOR_VERSION_NAME` and `HIVEDIRECTOR_VERSION_CODE` override them; the release workflow sets them from the tag.

### Debug Build
Debug builds use the application ID `de.oswaldpitscheider.hivedirector.debug` and the name "HiveDirector Debug". They install next to a release build on the same device, with their own data, and never replace it.

### Release from CI
[`.github/workflows/release.yml`](../../.github/workflows/release.yml) builds a signed APK and App Bundle and the SBOM when a tag `vX.Y.Z` is pushed ([ADR 0013](../07-decisions/0013-release-apk-from-ci.md), [ADR 0088](../07-decisions/0088-play-upload-from-the-release-workflow.md)):

1. Checks the tag format and derives `versionName = X.Y.Z` and `versionCode = X * 10000 + Y * 100 + Z`.
2. Takes the release notes for `X.Y.Z` from `CHANGELOG.md` with `tools/release-notes.py` and the Play release notes (`tools/play-notes.py`, at most 500 characters per language); fails if they are missing (see below).
3. Builds the manual PDFs with `tools/manual-build.py` in a job without the signing key ([ADR 0114](../07-decisions/0114-less-repository-growth.md)), then builds `assembleRelease`, `bundleRelease` and `cyclonedxDirectBom` with the signing values from the repository secrets below, passed as `ORG_GRADLE_PROJECT_*` environment variables. It does not run the tests: they run in the CI ([ADR 0050](../07-decisions/0050-release-waits-for-ci-instead-of-testing-again.md)).
4. Fails unless `apksigner verify` accepts the APK, `jarsigner -verify` accepts the App Bundle and `tools/dex-check.py` accepts the R8 result, and unless the APK holds the manual of every language.
5. Runs the CI for the tagged commit as part of the workflow (in parallel with the build) and publishes only when it passed ([ADR 0095](../07-decisions/0095-ci-nightly-on-release-and-manually.md)).
6. Creates a GitHub release with these notes, `HiveDirector-X.Y.Z.apk`, `HiveDirector-X.Y.Z.aab`, a `.sha256` file for each, the mapping file `HiveDirector-X.Y.Z.mapping.txt` the SBOM `HiveDirector-X.Y.Z.cdx.json` and the manuals `HiveDirector-manual-<language>-X.Y.Z.pdf`.

7. Uploads the App Bundle to the internal test track and the closed test track (`alpha`) of Google Play ([ADR 0110](../07-decisions/0110-play-upload-to-internal-and-closed-test.md)), with the Play release notes. It is skipped with a warning when the secret `PLAY_SERVICE_ACCOUNT_JSON` is not set. Promotion to open testing and production is done in the Play Console. If the upload fails, start [`play-upload.yml`](../../.github/workflows/play-upload.yml) in GitHub (Actions, Run workflow) with the tag; it uploads the App Bundle of that release again.

The key of the release keystore is Play's upload key; Google Play signs the installed app with its own key (Play App Signing). The first App Bundle of the app was uploaded by hand, as Google requires. One-time setup for the upload: in Google Cloud enable the "Google Play Android Developer API" and create a service account with a JSON key; in the Play Console (Users and permissions) invite the service account and give it the right to release to testing tracks; set the key with `gh secret set PLAY_SERVICE_ACCOUNT_JSON < key.json` and delete the file.

### Store Listing
The Google Play texts and images live in [`fastlane/metadata/android/`](../../fastlane/metadata/android/), one folder per language (`de-DE`, `en-US`), in the layout of fastlane's `supply` ([ADR 0028](../07-decisions/0028-play-upload-by-hand.md), [ADR 0110](../07-decisions/0110-play-upload-to-internal-and-closed-test.md)): `title.txt` (at most 30 characters), `short_description.txt` (at most 80), `full_description.txt` (at most 4000) and `images/`. `python3 tools/store-check.py` checks the lengths; it runs with the other tool tests. The store screenshots are rendered with `./gradlew recordScreenshots` next to the README screenshots: for phones at 1080 × 2160 pixels, because Google Play allows at most an aspect ratio of 2:1, and for 7-inch and 10-inch tablets at 1200 × 1920 and 1600 × 2560 pixels with the navigation rail (LS-06). The answers for the Play Console forms (data safety, content rating) and the privacy policy are in [`fastlane/play-console.md`](../../fastlane/play-console.md) and [`PRIVACY.md`](../../PRIVACY.md).

| Repository secret | Content |
|---|---|
| `HIVEDIRECTOR_KEYSTORE_BASE64` | The keystore file, base64-encoded |
| `HIVEDIRECTOR_STORE_PASSWORD` | Keystore password |
| `HIVEDIRECTOR_KEY_ALIAS` | Key alias |
| `HIVEDIRECTOR_KEY_PASSWORD` | Key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | JSON key of the Play service account (upload to the internal and closed test tracks) |

The owner sets the secrets with `gh secret set <NAME>` (for the keystore: `base64 -w0 <keystore> | gh secret set HIVEDIRECTOR_KEYSTORE_BASE64`). A release is made at the end of every milestone with user-visible changes, otherwise on request ([ADR 0019](../07-decisions/0019-release-at-milestone-end.md)): `git tag -a vX.Y.Z -m "HiveDirector X.Y.Z"` and `git push github main --follow-tags`.

### Release Notes
The notes of a release come from [`CHANGELOG.md`](../../CHANGELOG.md) and are written for the user of the app, in German and English ([ADR 0014](../07-decisions/0014-release-notes-from-changelog.md)):

- Every user-visible change adds its entries under `## [Unreleased]`, in the `### Deutsch` and the `### English` part, grouped under `#### Neu` / `#### New`, `#### Verbessert` / `#### Improved` and `#### Behoben` / `#### Fixed`.
- Entries say what users see or can do, without module names, class names or issue numbers. Build, CI, refactoring, tests and documents get no entry.
- Before tagging, rename `[Unreleased]` to `[X.Y.Z] – YYYY-MM-DD`, add a new empty `[Unreleased]` above it, commit it. At the end of a milestone, in its closing commit with the next minor version `0.Y.0`, also update the screenshots with `./gradlew recordScreenshots` ([ADR 0020](../07-decisions/0020-screenshots-per-release.md), [ADR 0086](../07-decisions/0086-screenshots-only-at-milestone-end.md)); releases in between keep them.
- `python3 tools/release-notes.py X.Y.Z` prints the notes as the release will show them. It fails if the section is missing, lacks a language or has no entry. Its tests run with `python3 -m unittest discover -s tools`.
- `python3 tools/release-check.py X.Y.Z [<website checkout>]` runs after the tag and before the push ([ADR 0118](../07-decisions/0118-release-check-before-the-push.md)): clean working tree (untracked files too, so everything `recordScreenshots` changes, `fastlane/` included, is in the release commit), complete changelog section, `Expires` of `security.txt` 90 to 366 days ahead, website in sync, annotated tag on `HEAD`. Its tests run with the other tool tests; the script itself needs the tag and the website and runs by hand.

## Files That Never Go Into the Repository
Keystores (`*.jks`, `*.keystore`), `keystore.properties`, `local.properties`, `google-services.json`, `.env`, `secrets.properties`, `*.pem`, `*.p12`. All are listed in `.gitignore`.
