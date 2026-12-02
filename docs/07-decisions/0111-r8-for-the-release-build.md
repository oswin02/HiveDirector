# 0111 – Shrink and Obfuscate the Release Build with R8

Date: 2026-12-02. Status: accepted.

## Context
The release build was not minified. The Play Console reported obfuscation at 0 %. From February 2027 Google Play asks for at least 25 % optimisation, obfuscation and shrinking from apps with 10 MB of DEX code or more; apps below that can lose visibility and publishing options ([technical quality requirements](https://support.google.com/googleplay/android-developer/answer/17492799)). So far R8 was only a backlog idea ([#146](https://github.com/oswin02/HiveDirector/issues/146)). The owner approved the plan on 2026-12-02.

## Decision
- The release build runs R8 with code shrinking, optimisation, obfuscation and resource shrinking. The debug build and the tests stay as they are.
- The app's own keep rules are in `app/proguard-rules.pro` and stay few: the names of the screen keys, which the error report shows (ER-08), line numbers in stack traces, and the constructors of the ML Kit component registrars: the library creates them by reflection, its own rule keeps only the classes, and the scanner crashed when the camera started (found in the emulator on 2026-12-02). Otherwise the libraries bring their own rules.
- A name that is stored or read back is written as text in the code and never taken from a class name.
- `tools/dex-check.py` reads the App Bundle and fails the release when one of the three values is below 25 % or a protected name was renamed. The nightly CI builds the release bundle and runs the same check, so a broken R8 build shows before a tag.
- Every GitHub release carries the mapping file of its version, `HiveDirector-X.Y.Z.mapping.txt`. Google Play takes it from the App Bundle.
- Before the first minified release the release build is walked through in the emulator, signed with the debug key through the Gradle property `HIVEDIRECTOR_SIGN_WITH_DEBUG_KEY`.

## Alternatives
- **Leave the build as it is:** nothing can break, but Google Play may limit the app from February 2027. Rejected.
- **Shrink and optimise without obfuscation:** stack traces stay readable, but Google asks for obfuscation too. Rejected.
- **Keep all class names of the app:** readable reports without a mapping file, but the obfuscation value would depend on how much of the code is library code. Rejected.
- **Read the values only in the Play Console:** no script to keep, but a problem shows only after the upload, and the Play Developer Reporting API offers no such values. Rejected.

## Consequences
- The app gets smaller.
- Stack traces in an error report are readable only with the mapping file of that version (`retrace`).
- A missing keep rule shows only in the release build, not in the tests.
