# Changelog

What is new in each version of HiveDirector, for the people who use the app. Each version is described in German first, then in English. The section of a version becomes the notes of its GitHub release.

Was es in jeder Version von HiveDirector Neues gibt, für alle, die die App verwenden. Jede Version ist zuerst auf Deutsch, dann auf Englisch beschrieben.

<!--
How to write entries (docs/04-architecture/tech-stack-and-build.md#release-notes):
- Add every user-visible change under [Unreleased], in both the Deutsch and the English part.
- Groups: #### Neu / #### New, #### Verbessert / #### Improved, #### Behoben / #### Fixed. Leave out empty groups.
- Say what users see or can do. No module names, class names or issue numbers.
- No entries for build, CI, refactoring, tests or documents.
- Before tagging vX.Y.Z: rename [Unreleased] to [X.Y.Z] – YYYY-MM-DD and add a new empty [Unreleased] above it.
- Every finished milestone with entries here becomes the next minor version 0.Y.0 (docs/07-decisions/0019-release-at-milestone-end.md).
-->

## [Unreleased]

## [0.3.0] – 2026-10-31

### Deutsch

#### Neu
- Durchsichten erfassen: auf der Seite eines Volks „Durchsicht erfassen“ tippen. Nur das Datum ist nötig, es steht schon auf heute. Volksstärke und Futtervorrat von 1 bis 5, Waben mit Brut, Stifte, offene und verdeckelte Brut, Königin gesehen, Weiselzellen, Verdacht auf Weisellosigkeit und Notizen sind freiwillig. Was du nicht angeschaut hast, bleibt einfach leer.
- Die Seite eines Volks zeigt alle Durchsichten, die neueste zuerst, mit den wichtigsten Werten. Ein Tipp öffnet eine Durchsicht zum Ändern oder Löschen.
- Die Seite eines Volks zeigt, wann die nächste Durchsicht fällig ist, und ob sie überfällig ist. Das Datum passt sich an, sobald du eine Durchsicht erfasst, änderst oder löschst.

#### Verbessert
- Den Jahrgang der Königin wählst du jetzt aus einer Liste der letzten Jahre, jeweils mit der passenden Zeichenfarbe, statt ihn einzutippen.
- Felder für ganze Zahlen, wie Brutwaben und Durchsichtsintervall, öffnen den Ziffernblock.
- Bildschirmleser lesen das Datumsfeld beim Erfassen einer Durchsicht und beim Umsetzen eines Volks mit Bezeichnung und Datum vor.

### English

#### New
- Record inspections: tap "Record inspection" on a colony's page. Only the date is needed, and it is already set to today. Colony strength and food stores from 1 to 5, frames with brood, eggs, open and capped brood, queen seen, queen cells, queenless suspected and notes are optional. Whatever you did not look at simply stays empty.
- A colony's page lists all its inspections, newest first, with the key values. Tap one to change or delete it.
- A colony's page shows when the next inspection is due, and whether it is overdue. The date updates as soon as you record, change or delete an inspection.

#### Improved
- You now pick the queen's year from a list of recent years, each with its marking colour, instead of typing it.
- Fields for whole numbers, such as brood frames and the inspection interval, open the number pad.
- Screen readers read out the date field, with its label and date, when you record an inspection or move a colony.

## [0.2.0] – 2026-10-31

### Deutsch

#### Neu
- Leiste unten mit den Bereichen Völker, Beuten, Fällig und Mehr. Jeder Bereich merkt sich, wo du zuletzt warst.
- Scan-Knopf auf jeder Startseite, um eine Beute per QR-Code aufzurufen. Der Scanner selbst und der Bereich Fällig kommen in späteren Versionen.
- Die App passt ihre Farben an das Farbschema des Geräts an, hell und dunkel.
- Bienenstände anlegen, ändern und löschen, unter Mehr. Beim Löschen bleiben die Beuten erhalten. Koordinaten dürfen mit Komma oder Punkt eingegeben werden.
- Beuten anlegen, ändern und löschen, im Bereich Beuten. Jede Beute zeigt sofort ihren QR-Code, welches Volk gerade darin wohnt und wer früher darin gewohnt hat. Eine belegte Beute lässt sich nicht löschen oder ausmustern; die App sagt warum.
- Völker anlegen, ändern und löschen, im Bereich Völker. Ein neues Volk kann direkt in eine freie Beute einziehen. Die Liste ordnet die Völker nach Bienenstand und zeigt die Farbe der Königin; „Alle“ zeigt auch tote, vereinigte, verkaufte und abgegangene Völker. Jedes Volk zeigt seine Beute und in welchen Beuten es bisher gewohnt hat.
- Völker umsetzen: neue Beute und Tag wählen, auch rückwirkend. Ein Volk ohne Beute lässt sich auf dieselbe Weise in eine Beute setzen. Die App verhindert, dass zur selben Zeit zwei Völker in einer Beute oder ein Volk in zwei Beuten steht.

#### Verbessert
- Die App nutzt den ganzen Bildschirm, ohne die zusätzliche Titelleiste oben.

#### Behoben
- Sind die Einstellungen der App beschädigt, lässt sich trotzdem weiter speichern. Die Einstellungen beginnen dann wieder mit ihren Standardwerten; Bienenstände, Beuten und Völker bleiben erhalten.

### English

#### New
- Bar at the bottom with the areas Colonies, Hives, Due and More. Each area remembers where you were.
- Scan button on every start page to open a hive by its QR code. The scanner itself and the Due area come in later versions.
- The app adapts its colours to the device's colour scheme, light and dark.
- Create, change and delete apiaries, under More. Deleting an apiary keeps its hives. Coordinates may be entered with a comma or a point.
- Create, change and delete hives, in the Hives area. Every hive shows its QR code right away, which colony lives in it now and which lived in it before. An occupied hive cannot be deleted or retired; the app explains why.
- Create, change and delete colonies, in the Colonies area. A new colony can move straight into a free hive. The list sorts colonies by apiary and shows the queen's colour; "All" also shows dead, merged, sold and absconded colonies. Every colony shows its hive and which hives it lived in before.
- Move colonies: choose the new hive and the day, also in the past. A colony without a hive is put into one the same way. The app prevents two colonies in one hive, or one colony in two hives, at the same time.

#### Improved
- The app uses the whole screen, without the extra title bar at the top.

#### Fixed
- If the app's settings are damaged, saving still works. The settings start again from their defaults; apiaries, hives and colonies are kept.

## [0.1.0] – 2026-10-30

### Deutsch

#### Neu
- Erste Testversion zum direkten Installieren auf Android 12 oder neuer. Die App startet und zeigt ihren Namen, hat aber noch keine Funktionen.
- Die App ist für Deutsch und Englisch vorbereitet und folgt der Sprache des Geräts.

### English

#### New
- First test version for direct installation on Android 12 or newer. The app starts and shows its name, but has no features yet.
- The app is prepared for German and English and follows the language of the device.
