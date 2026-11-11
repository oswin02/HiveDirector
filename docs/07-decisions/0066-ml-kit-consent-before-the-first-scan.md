# 0066 – ML Kit Only After Consent Before the First Scan

Date: 2026-11-11. Status: accepted. Extends QR-20 and QR-21.

## Context
The scanner uses Google ML Kit ([QR-20](../02-features/qr-codes-and-labels.md)). ML Kit sends device and usage data for diagnostics to Google and uses Firebase Installations, which stores a random ID per installation ([Google's data disclosure](https://developers.google.com/ml-kit/android-data-disclosure?hl=de)). The privacy policy already says so. Research on 2026-11-11 found no documented switch to turn this off; the only way found is an unofficial workaround through reflection, which can break with every ML Kit update. Whether storing the ID needs consent under Art. 5(3) of the ePrivacy Directive is not settled by the sources found; the careful reading is that it does. The app is not yet public.

## Decision
- Before the first scan, together with the explanation of the camera permission, the app asks for consent to the data ML Kit sends to Google. Without consent, no camera view opens and the app does not use ML Kit (QR-55).
- The consent can be withdrawn in the settings (QR-56). The answer lives on the device, outside the sync file and the Android backup, like the other device state ([ADR 0026](0026-android-backup-without-device-state.md)).
- The privacy policy, the privacy note of the about screen (AB-05) and the answers about data safety in the Play Console describe this.

## Alternatives
- **Switch the telemetry off through the reflection workaround:** keeps the scanner free of questions, but relies on internals of an obfuscated library and can silently stop working. Rejected.
- **Decode the camera image with ZXing and drop ML Kit:** no data goes to Google and no consent is needed; ZXing is already in the app for the QR images ([ADR 0006](0006-library-choices.md)). More work, and speed and reliability in poor light would have to be tested. Rejected for now; stays the way out if the consent proves to be a nuisance.
- **Google's code scanner from Google Play services:** the same data collection by Google. Rejected.
- **No consent, relying on the privacy policy alone:** the least effort, but if the ID needs consent the app would collect it unlawfully. Rejected.

## Consequences
- The scanner needs a first-use screen and a stored answer; every camera view checks the answer.
- ML Kit must not run before the answer is yes. The implementation checks, on a device, that the app sends nothing to Google before it (for example by watching the network traffic) and, if ML Kit starts by itself at app start, stops that.
- A beekeeper who declines cannot scan, and the flows that offer scanning must stay usable by hand.

## Check
On 2026-11-11, in the emulator (Android 17 with Google Play services, debug build, fresh data): after the app had run for one minute and then stayed on the consent screen for two minutes, the app's network use stayed at zero bytes and the log showed no ML Kit, camera or telemetry activity of the app. After the beekeeper agreed, ML Kit started, the camera opened and, about 40 seconds later, the app sent a request to `firebaselogging.googleapis.com` (2.1 kB sent, 5.9 kB received). The check shows destinations and volume, not content, and ran on one system image; repeat it when ML Kit is updated.
