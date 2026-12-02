# Files for hivedirector.app

- `index.html`: the start page, what HiveDirector is, with the link to Google Play (QR-34).
- `404.html`: served by static hosting for every unknown path; for a label link `/h/<UUID>` opened without the app it explains the hive label, with the same link (QR-34). Both pages show German on German phones and English elsewhere.
- `legal/index.html`: the legal notice (Impressum) in German and English, linked from both pages above (AB-07). It names the provider like the about screen (AB-06).
- `security/index.html` and `.well-known/security.txt`: how to report a vulnerability, in German and English, and the machine-readable contact (RFC 9116). Renew the `Expires` date of `security.txt` at every release ([cyber resilience](../docs/06-quality/cyber-resilience.md)).
- `icon.png`: the store icon, copied from `fastlane/metadata/android/en-US/images/icon.png`.

The QR codes on the labels link to `https://hivedirector.app/h/<hive UUID>?n=<hive number>` ([ADR 0038](../docs/07-decisions/0038-qr-code-is-a-link.md)). For Android to open these links directly in HiveDirector (QR-26), the domain must serve [`.well-known/assetlinks.json`](.well-known/assetlinks.json) at exactly `https://hivedirector.app/.well-known/assetlinks.json`, with the content type `application/json` and without a redirect.

## Certificate fingerprints
`.well-known/assetlinks.json` lists the SHA-256 fingerprints of the Play App Signing keys (the current and the previous one), written as `AB:CD:…` (32 pairs). Fingerprints are public; the keystores and their passwords never go into any repository. The debug build is not listed on purpose: its links open the app only after allowing it under "Open by default" in Android's app settings.

A new key (Play Console under *Test and release → App integrity → App signing*) is added here and in the website repository. The live file is the one in the website repository `oswin02/HiveDirector_website`; the website repository also holds files that differ from this folder (`privacy/`, `CNAME`), so copy single files there, never the whole folder. `python3 tools/web-check.py` compares both and names every file that differs.

## Check
After publishing, Google's checker should list the app:
`https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https://hivedirector.app&relation=delegate_permission/common.handle_all_urls`

On the phone, after installing the app from Google Play: `adb shell pm get-app-links de.oswaldpitscheider.hivedirector` shows `hivedirector.app: verified`.

## GitHub Pages
A public repository with the content of this folder works, with `hivedirector.app` set as the custom domain. GitHub Pages leaves out folders starting with a dot unless the repository contains an empty `.nojekyll` file at its root; this folder has one.
