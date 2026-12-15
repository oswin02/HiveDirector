# HiveDirector

Universal beekeeping app for Android: keep track of your hives, colonies, inspections, honey harvests and treatments, right at the apiary. Free and open source under the Apache License 2.0.

> **Status:** version 0.41.0 is out, and the Google Play closed test is running. Colonies, hives with their types, apiaries, inspections, treatments, tasks, people, migration, the honey harvest, coloured QR labels, templates with quick actions, the position of apiaries and navigation to them, the scanner, sync, queens and breeding, the business area, the weather and the calendar all work.

## For users

### What HiveDirector does
HiveDirector covers:

- **Hive management:** create colonies and hives with location, origin and status.
- **Inspections:** record colony strength, brood, queen, food stores and notes for each inspection.
- **Queens and breeding:** follow your queens and their pedigree, form new colonies, and plan rearing series from the day of grafting with mating nucs and mating stations.
- **Honey harvest:** note the honey you take from each colony in full combs or kg, with an estimate from the weight of a comb per hive type; scan hive after hive; record the extractions of a batch, with its containers and their QR labels.
- **Tasks and reminders:** local notifications for the next inspection, the end of a withdrawal period and your tasks, with intervals you set per colony.
- **Working at the apiary:** people and who is in charge, what is inspected today at an apiary, treatments and tasks for many colonies at once, and migrating hives with a history of where they stood.
- **QR codes:** every hive gets a QR code that the phone's camera opens as a link. Print the labels as a PDF on plain A4 paper, also in advance for new hives, and scan a hive's code to open its colony straight away.
- **Tablets and Chromebooks:** a navigation rail at the side and content at a readable width.
- **Maps:** place an apiary by a tap, see all apiaries on one map and choose weather stations there.
- **Large operations:** an overview by apiary, search and filters, natural sorting, one daily notification and a compressed sync file keep a hundred apiaries and a thousand colonies manageable.
- **Business:** working hours with a timer, a logbook of trips (with home as start or destination), sales of honey, income and expenses, material and stock, and the key figures of a year as tables and charts.
- **Weather and calendar:** the growing degree sum of the weather stations of South Tyrol, and events in a month or agenda view beside the due items.

### Screenshots
A selection of the screens. The [full gallery](docs/screenshots/README.md) shows all of them, in English and German, on phones and tablets.

| Colonies | Colony | Inspection | Honey harvest |
|---|---|---|---|
| <img src="docs/screenshots/en-6-colonies.png" width="240" alt="Colonies grouped by apiary"> | <img src="docs/screenshots/en-7-colony-detail.png" width="240" alt="Colony with withdrawal notice, queen colour and next inspection"> | <img src="docs/screenshots/en-8-inspection-edit.png" width="240" alt="Recording an inspection"> | <img src="docs/screenshots/en-11-harvest-batch.png" width="240" alt="Harvest batch with total and entries per colony"> |

### Your data stays yours
- Everything is stored on your phone and works offline.
- No HiveDirector account, no HiveDirector server and no advertising. Google's scanning library (ML Kit) is used only after you agreed before the first scan, and then sends usage and performance data without images to Google; see the [privacy policy](PRIVACY.md).
- Optional sync uses a JSON file in your own cloud storage: Google Drive, or any folder app such as Nextcloud or OneDrive.

### Requirements
- Android 12 or newer
- Languages: German and English

### Installation
The signed APK of every release is attached to its GitHub release. The app is also in a Google Play closed test, see [Testing](#testing).

### Testing
Testers get the app through Google Play, so updates come automatically. Before you switch:

1. **Back up:** Open **More** → **Sync**, choose a sync folder (for example in Google Drive) and tap **Sync now**. Without a sync folder your data is deleted when you uninstall the app, including photos and receipts.
2. Join the tester group: https://groups.google.com/g/hivedirector-tester
3. Open https://play.google.com/apps/testing/de.oswaldpitscheider.hivedirector and tap **Become a tester**.
4. Uninstall the old version, install HiveDirector from Google Play and choose the same sync folder again. Your data comes back.

Please keep the app installed during the test, this is important for it. Questions, bugs and wishes: GitHub issues or hivedirector@proton.me.

### What's new
The [changelog](CHANGELOG.md) lists the changes of every version, in German and English.

## For developers

### Tech stack
- Kotlin, Jetpack Compose with Material 3 and its adaptive navigation suite
- Hilt for dependency injection
- Room for local storage, DataStore for device settings
- Navigation 3
- CameraX and ML Kit for the QR scanner
- MapLibre with OpenStreetMap tiles for the maps
- kotlinx-serialization for the sync file, Storage Access Framework for the sync folder
- Multi-module Gradle build with convention plugins

### Prerequisites
- [Android Studio](https://developer.android.com/studio) (its bundled JDK is enough), or JDK 17 or newer
- Android SDK platform 37

### Building and testing
Open the project in Android Studio, or use the Gradle wrapper:

```bash
./gradlew test              # run all unit tests (JVM and Robolectric, no emulator needed)
./gradlew recordScreenshots # update the README screenshots in docs/screenshots/ (before every release)
./gradlew assembleDebug     # build the debug APK: app/build/outputs/apk/debug/
```

For command-line builds, point Gradle at a JDK and the Android SDK:

```bash
export JAVA_HOME=/path/to/jdk            # e.g. Android Studio's bundled jbr folder
export ANDROID_HOME=$HOME/Android/Sdk
```

### Project structure
| Path | Contents |
|---|---|
| `app/` | Android application: entry point, Hilt setup, bottom bar and navigation, logging of crashes and opened screens |
| `core/model/` | Pure Kotlin domain model, tested on the plain JVM, including the sync file format and the error report |
| `core/data/` | Local database, device settings, the sync run and the error log file (Android library) |
| `core/ui/` | Theme, shared components, QR matrix of the labels, amounts in kg, sharing files and attachments, text pages as PDF |
| `core/testing/` | Fakes and test data shared by the tests of several modules |
| `feature/hives/` | Screens for apiaries, hives, colonies, moving colonies and migrating hives |
| `feature/inspections/` | Inspection screen with its photos, and the next due date and inspection history on the colony page |
| `feature/reminders/` | Treatments, tasks, both for many colonies, the Due tab and the notifications |
| `feature/settings/` | Settings: notification time, season intervals, permissions, labels, people, hive types |
| `feature/harvest/` | Honey harvest: removals per colony, extractions, batches, containers, harvest on the colony page |
| `feature/labels/` | Coloured QR labels as PDF, for selected hives and containers or in advance |
| `feature/scanner/` | In-app QR scanner, the camera for photos, selecting by scan, scanning hive after hive for removals and templates, container labels, labels opened as links |
| `feature/templates/` | Templates for treatments, tasks and inspections |
| `feature/register/` | Treatment register: medicine purchases with receipts, the year view and its PDF |
| `feature/sync/` | Sync screen: folder, state, notices |
| `feature/about/` | About screen: version, license, libraries, privacy note, error report |
| `feature/time/` | Business: working hours with a timer, totals and CSV export |
| `feature/logbook/` | Business: vehicles and trips with totals, CSV and PDF export |
| `feature/sales/` | Business: products, customers, sales of honey and the honey stock with corrections |
| `feature/money/` | Business: income and expenses with categories, VAT and the stock of purchases |
| `feature/stock/` | Business: material and stock, items with bookings, counting, the choice of items in the filling |
| `feature/evaluations/` | Business: the key figures of a year as tables and charts, with CSV per table |
| `feature/weather/` | The growing degree sum of weather stations of South Tyrol: cards, course over the year, choice of stations |
| `feature/queens/` | Queens, breeding records and the pedigree |
| `feature/formation/` | Colony formation: splits and artificial swarms |
| `feature/rearing/` | Queen rearing: rearing series with their dates as tasks, mating nucs, mating stations and the new queens |
| `feature/calendar/` | Events and the month and agenda view beside the due items |
| `feature/map/` | The maps: placing an apiary, all apiaries, the weather stations |
| `build-logic/` | Gradle convention plugins shared by all modules |
| `gradle/libs.versions.toml` | All dependency and plugin versions |
| `tools/` | Helper scripts: issue check, release notes, store text check, app icon generator, checks of the web pages and the security files |
| `web/` | Files for `hivedirector.app`: start page, page for label links, legal notice, security page, `security.txt`, App Links verification |
| `fastlane/` | Google Play store texts and images, answers for the Play Console forms |
| `PRIVACY.md` | Privacy policy, in German and English |
| `SECURITY.md` | How to report a security vulnerability ([cyber resilience](docs/06-quality/cyber-resilience.md)) |
| `.github/` | CI and release workflows, Dependabot configuration |
| `CHANGELOG.md` | Changes per version for users, in German and English; source of the release notes |
| `docs/` | Full project specification: requirements, features, data model, architecture, decisions, roadmap ([start here](docs/README.md)) |

### Release signing
Signing keys never go into the repository. To sign release builds, add these properties to `~/.gradle/gradle.properties` (the values below are placeholders):

```properties
HIVEDIRECTOR_KEYSTORE_FILE=/path/to/your-keystore.jks
HIVEDIRECTOR_STORE_PASSWORD=<store-password>
HIVEDIRECTOR_KEY_ALIAS=<key-alias>
HIVEDIRECTOR_KEY_PASSWORD=<key-password>
```

Without them, `./gradlew assembleRelease` produces an unsigned APK.

### Contributing
Contributions are welcome. [`CONTRIBUTING.md`](CONTRIBUTING.md) describes how the project works: documents first, test first, texts in English and German, and the checks before a pull request. Report security problems as described in [`SECURITY.md`](SECURITY.md).

## License
HiveDirector is open source under the [Apache License 2.0](LICENSE); see also [`NOTICE`](NOTICE). Third-party libraries keep their own licenses and are listed in the app under About → Libraries.
