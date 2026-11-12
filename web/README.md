# Files for hivedirector.app

- `index.html`: the start page, what HiveDirector is, with the link to Google Play (QR-34).
- `404.html`: served by static hosting for every unknown path; for a label link `/h/<UUID>` opened without the app it explains the hive label, with the same link (QR-34). Both pages show German on German phones and English elsewhere.
- `legal/index.html`: the legal notice (Impressum) in German and English, linked from both pages above (AB-07). It names the provider like the about screen (AB-06).
- `security/index.html` and `.well-known/security.txt`: how to report a vulnerability, in German and English, and the machine-readable contact (RFC 9116). Renew the `Expires` date of `security.txt` at every release ([cyber resilience](../docs/06-quality/cyber-resilience.md)).
- `icon.png`: the store icon, copied from `fastlane/metadata/android/en-US/images/icon.png`.

The QR codes on the labels link to `https://hivedirector.app/h/<hive UUID>?n=<hive number>` ([ADR 0038](../docs/07-decisions/0038-qr-code-is-a-link.md)). For Android to open these links directly in HiveDirector (QR-26), the domain must serve [`.well-known/assetlinks.json`](.well-known/assetlinks.json) at exactly `https://hivedirector.app/.well-known/assetlinks.json`, with the content type `application/json` and without a redirect.

## Before publishing
Replace the two placeholders with the SHA-256 fingerprints of the certificates, written as `AB:CD:…` (32 pairs):

- `RELEASE_OR_PLAY_APP_SIGNING_SHA256`: for an app installed from Google Play, the fingerprint of the **app signing key** in the Play Console under *Test and release → App integrity → App signing*. For a release APK installed directly, the fingerprint of the upload key: `keytool -list -v -keystore <release keystore> -alias <alias>`. Both may be listed, separated by commas.
- `DEBUG_SHA256`: the debug build, `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`, or `./gradlew :app:signingReport`.

Fingerprints are public; the keystores and their passwords never go into this repository.

## Check
After publishing, Google's checker should list both apps:
`https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https://hivedirector.app&relation=delegate_permission/common.handle_all_urls`

On the phone, after installing the app: `adb shell pm get-app-links de.oswaldpitscheider.hivedirector.debug` shows `hivedirector.app: verified`.

## GitHub Pages
A public repository with the content of this folder works, with `hivedirector.app` set as the custom domain. GitHub Pages leaves out folders starting with a dot unless the repository contains an empty `.nojekyll` file at its root; this folder has one.
