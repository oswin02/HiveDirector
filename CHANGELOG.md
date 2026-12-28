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

## [0.42.0] – 2026-12-28

### Deutsch

#### Neu

- Ist die Sync-Datei beschädigt, kannst du sie auf dem Bildschirm „Synchronisation“ mit „Sync-Datei neu aufbauen“ aus den Daten dieses Handys neu schreiben. Die anderen Geräte fügen ihre Daten bei ihrer nächsten Synchronisation hinzu.
- Liegt das Datum des Handys vor der letzten Synchronisation eines anderen Geräts, weist ein Hinweis der Synchronisation darauf hin.
- Grünland-Temperatursumme: Neue Richtwerte für Blüten gibt es für Leberblümchen (Märzenblümchen), Haselnuss, Huflattich, Salweide (Palmkätzchen) und Schneeheide (Erika). Bei Stationen ab 1500 m Höhe zeigt der Verlauf über das Jahr auch die Alpenrose; ihr Wert ist als ungefähr gekennzeichnet.

#### Behoben

- Eine Änderung gilt erst als synchronisiert, wenn sie in der Sync-Datei steht. Bricht eine Synchronisation vorher ab, schreibt die nächste die Änderung nach; sie geht nicht mehr verloren.
- Eine ältere Konfliktkopie im Sync-Ordner überschreibt keine neuere Änderung mehr.
- Ein unerwarteter Fehler während der Synchronisation schließt die App nicht mehr. Die App zeigt „Synchronisation unterbrochen“ und versucht es beim nächsten Mal erneut.
- „Business-Ordner trennen“ entfernt keine Einträge mehr, die noch nicht im Ordner sind; der Ordner bleibt dann verbunden. Beim Trennen eines Personenordners bleiben Einträge anderer Personen, die noch in keinem Ordner sind, auf dem Handy.
- Die Sync-Datei und Fotos werden erst unter einem vorläufigen Namen geschrieben, sodass ein abgebrochenes Schreiben sie nicht mehr beschädigt. Ein abgeschnittenes Foto im Ordner wird neu geschrieben.
- Ein Gerät, das länger als 180 Tage nicht synchronisiert hat, bringt inzwischen gelöschte Einträge nicht mehr zurück.
- Eine Löschung mit falsch gestellter Uhr des Handys wird nicht mehr rückgängig gemacht.
- Ein Foto, das während einer Synchronisation hinzugefügt wird, wird nicht mehr als verwaist gelöscht.

### English

#### New

- When the sync file is damaged, "Rebuild sync file" on the "Sync" screen writes it anew from this phone's data. The other devices add their data at their next sync.
- When the phone's date lies before the last sync of another device, a sync notice says so.
- Growing degree sum: There are new guide values for the blooms of liverleaf, hazel, coltsfoot, goat willow and winter heath. For stations at 1500 m or higher, the course over the year also shows Alpenrose; its value is marked as approximate.

#### Fixed

- A change counts as synced only once it is in the sync file. When a sync stops before, the next one writes the change; it is no longer lost.
- An older conflict copy in the sync folder no longer overwrites a newer change.
- An unexpected error during a sync no longer closes the app. The app shows "Sync interrupted" and tries again next time.
- "Disconnect business folder" no longer removes entries that are not in the folder yet; the folder then stays connected. When a person folder is disconnected, entries of other persons that are not in a folder yet stay on the phone.
- The sync file and photos are written under a temporary name first, so a write that is cut off no longer damages them. A cut-off photo in the folder is written again.
- A device that has not synced for more than 180 days no longer brings back entries deleted meanwhile.
- A deletion made while the phone's clock was wrong is no longer undone.
- A photo added during a sync is no longer removed as an orphan.

## [0.41.0] – 2026-12-15

### Deutsch

#### Neu

- Im Fahrtenbuch kannst du „Wohnort“ als Start oder Ziel wählen. Eine Adresse wird nicht gespeichert. Aktualisiere alle Geräte, die zusammen synchronisieren.

#### Behoben

- Der Scan-Button verdeckt auf dem Telefon keine Meldungen mehr: „Rückgängig“ ist gut erreichbar.
- Der Ton beim Scannen richtet sich jetzt nach der Medien-Lautstärke, nicht mehr nach der Benachrichtigungs-Lautstärke. Bei Lautlos oder Vibration bleibt er aus.

### English

#### New

- In the logbook you can choose "Home" as start or destination. No address is stored. Update all devices that sync together.

#### Fixed

- The scan button no longer covers messages on phones: "Undo" is easy to reach.
- The scan tone now follows the media volume instead of the notification volume. It stays off when the phone is silent or set to vibrate.

## [0.40.0] – 2026-12-04

### Deutsch

#### Neu
- **Neue Königinnen aus der Zuchtserie** (erweiterte Ansicht): Mit **Königinnen anlegen** machst du aus den geschlüpften Königinnen neue Einträge, mit Zuchtmutter und Jahrgang und bei einer Belegstelle mit Begattung und Drohnenvolk. Ein legendes Begattungskästchen bietet **Königin anlegen**, die Seite der Königin nennt ihre Serie, und eine Völkerbildung mit Weiselzelle kann eine Zuchtserie nennen, sodass du am neuen Volk gleich seine Königin anlegst.
- **Belegstellen** im Bereich **Zucht** (erweiterte Ansicht): Du trägst Belegstellen mit Drohnenvolk, Saison, Öffnungszeiten, Treffpunkt, Gebühr, Leitung und Regeln selbst ein. Eine Zuchtserie kann eine Belegstelle nennen: Die Aufgaben zum Bringen und Holen der Begattungskästchen fallen auf Öffnungstage und enthalten Zeiten, Treffpunkt und Regeln, das Eierprüfen fällt auf den Tag des Holens, und die Seite der Serie zeigt die Gebühr für ihre Kästchen.
- **Zuchtserien** im Bereich **Zucht** (erweiterte Ansicht): Du trägst den Umlarvtag ein, siehst alle Termine der Serie und bekommst für jeden Schritt eine Aufgabe, vom Vorbereiten des Pflegevolks bis zum Prüfen auf Eier. Schritte lassen sich abschalten und um Tage verschieben. Verschiebst du den Umlarvtag, wandern die offenen Aufgaben mit. Eine Serie kannst du aufgeben oder löschen.
- **Begattungskästchen** in der Zuchtserie: Du fügst mehrere auf einmal hinzu, als Beuten vom Typ Begattungskästchen oder mit freien Nummern, mit dem Tag des Zusetzens, und hältst fest, ob sie offen, legend oder ausgefallen sind; die legenden Königinnen werden daraus gezählt. Die Seite der Beute eines Kästchens führt zu ihrer Serie, und wo du eine leere Beute für ein Volk wählst, steht dabei, wenn sie gerade als Begattungskästchen dient.
- **Zählen in der Zuchtserie**: Du trägst angenommene, verdeckelte, geschlüpfte und legende Königinnen ein und siehst Annahme- und Erfolgsquote, bei der Wahl eines Jahres auch die Summen. Die App weist dich darauf hin, wenn Anbrüter oder Pflegevolk nicht aktiv sind, eine Behandlung oder Wartezeit in die Zuchttage fällt oder das Volk der Zuchtmutter von der Zucht ausgeschlossen ist.

### English

#### New
- **New queens from a rearing series** (extended view): **Create queens** turns the hatched queens into new entries, with breeder queen and year, and with mating and drone colony when the series used a mating station. A laying mating nuc offers **Create queen**, the page of a queen names her series, and a colony formation with a queen cell can name a series, so you create the queen right on the new colony.
- **Mating stations** in the area **Breeding** (extended view): enter stations with drone colony, season, opening times, meeting point, fee, warden and rules. A rearing series can name a station: the tasks to bring and fetch the mating nucs fall on opening days and hold the times, meeting point and rules, looking for eggs falls on the day of fetching, and the page of the series shows the fee for its nucs.
- **Rearing series** in the area **Breeding** (extended view): enter the day of grafting, see every date of the series and get a task for each step, from preparing the finisher to looking for eggs. Steps can be switched off and moved by days. If you move the day of grafting, the open tasks move with it. A series can be called off or deleted.
- **Mating nucs** in a rearing series: add several at once, as hives of the type mating nuc or with free numbers, with the day the cell or queen was given, and note whether each is open, laying or failed; the laying queens are counted from them. The page of a nuc's hive leads to its series, and where you choose an empty hive for a colony it says when the hive is serving as a mating nuc.
- **Counting in a rearing series**: enter the cells accepted and capped and the queens hatched and laying, and see the acceptance and success rate, and the totals when you choose a year. The app points out when the starter or finisher is not active, a treatment or withdrawal period falls into the rearing days, or the colony of the breeder queen is excluded from breeding.

## [0.39.0] – 2026-12-03

### Deutsch

#### Verbessert
- Die App ist deutlich kleiner.
- Beim Scannen mehrerer Etiketten hintereinander bestätigt das Handy jeden Scan jetzt mit einer längeren, besser spürbaren Vibration und zusätzlich mit einem kurzen Ton. Ist das Handy auf lautlos oder Vibration gestellt, bleibt der Ton aus.

### English

#### Improved
- The app is considerably smaller.
- When you scan several labels in a row, the phone now confirms each scan with a longer, easier to feel vibration and a short tone. The tone stays off when the phone is silent or set to vibrate.

## [0.38.0] – 2026-12-02

### Deutsch
#### Neu
- Die Grünlandtemperatursumme schätzt, wann der nächste Richtwert für eine Blüte erreicht wird: Auf der Karte der Station steht statt „noch 62,5“ ein Datum mit „ca.“, in der Kursansicht dazu die Spanne zwischen dem frühesten und dem spätesten Datum. Grundlage sind die früheren Jahre, die auf dem Handy liegen (nach **Mit dem Vorjahr vergleichen**).

#### Behoben
- Eine Station der Grünlandtemperatursumme, die du durch Wischen entfernt hast, kommt mit **Rückgängig** wieder zurück.

#### Verbessert
- Im Kalender wechselst du den Monat jetzt auch durch Wischen: nach links zum nächsten, nach rechts zum vorigen Monat.

### English
#### New
- The growing degree sum estimates when the next guide value for a bloom will be reached: the card of a station shows a date with "approx." instead of "62.5 to go", and the course view adds the range between the earliest and the latest date. It is based on the earlier years held on the phone (after **Compare with last year**).

#### Fixed
- A station of the growing degree sum that you removed by swiping now comes back with **Undo**.

#### Improved
- In the calendar you can now also change the month by swiping: to the left for the next month, to the right for the previous one.

## [0.37.1] – 2026-11-29

### Deutsch

#### Behoben
- Diese Version bringt die Neuerungen von 0.37.0, die nicht ausgeliefert wurde: die Karte der Bienenstände mit „Auf Karte wählen“, die Wetterstationen auf der Karte, „Bienenstand in der Nähe“, das Behandlungsregister mit den üblichen Symbolen oben und die Kommas in Zahlenfeldern.

### English

#### Fixed
- This version brings what is new in 0.37.0, which was never delivered: the map of the apiaries with "Choose on map", the weather stations on a map, "Apiary nearby", the treatment register with the usual symbols at the top, and commas in German number fields.

## [0.37.0] – 2026-11-29

### Deutsch

#### Neu
- Karte: In der Übersicht der Stände zeigt das Karten-Symbol alle Bienenstände mit Koordinaten auf einer Karte, mit der Zahl der aktiven Völker. Stände, an denen eine Durchsicht überfällig oder eine Aufgabe offen ist, haben eine andere Form mit Ausrufezeichen. Ein Tipp auf einen Stand öffnet seine Völker oder die Navigation.
- Beim Bearbeiten eines Bienenstands setzt du mit „Auf Karte wählen“ die Position durch Tippen auf die Karte.
- Die Karte lädt ihre Bilder von OpenStreetMap, nur solange sie offen ist; vor dem ersten Mal sagt dir die App das. Ohne Verbindung bleiben die Markierungen sichtbar. Unter Einstellungen löschst du den Karten-Zwischenspeicher.
- Wetterstationen auf der Karte: Bei der Wahl einer Station zeigt das Karten-Symbol alle Stationen und dazu deine Bienenstände. Ein Tipp auf eine Station zeigt die Entfernung zum nächsten Bienenstand und, wenn schon geladen, die Temperatursumme des Jahres; dort wählst oder entfernst du sie.
- Bienenstand in der Nähe: Überall, wo du einen Bienenstand wählst, wählt ein Tipp auf das Standort-Symbol den nächsten Stand im Umkreis von 500 m. In der Übersicht der Stände öffnet das Symbol direkt die Völker dieses Standes.

#### Verbessert
- Behandlungsregister: Einen Arzneimittelkauf erfasst du mit dem „+“ oben, das PDF gibst du mit dem Teilen-Symbol oben weiter, und das Jahr wechselst du mit „‹ Zurück“ und „Weiter ›“, wie in den anderen Listen.

#### Behoben
- In deutscher Sprache zeigen die Felder für Mengen in kg (Schleuderung, Honigentnahme auch beim Scannen, Wabengewicht des Beutentyps), für den Wassergehalt und für die Werte der Laboranalyse beim Öffnen ein Komma statt eines Punkts.
- Beim Bearbeiten eines Körung-Ergebnisses zeigen die Felder für Cubitalindex, Hantelindex und Diskoidalverschiebung in deutscher Sprache ein Komma statt eines Punkts.

### English

#### New
- Map: in the list of apiaries the map symbol shows all apiaries with coordinates on one map, with the number of active colonies. Apiaries with an overdue inspection or an open task have a different shape with an exclamation mark. Tap an apiary to open its colonies or to navigate there.
- When you edit an apiary, "Choose on map" sets its position by a tap on the map.
- The map loads its images from OpenStreetMap, only while it is open; the app tells you before the first time. Without a connection the markers stay visible. In the settings you can delete the map cache.
- Weather stations on a map: when you choose a station, the map symbol shows all stations along with your apiaries. Tap a station to see the distance to the nearest apiary and, if already loaded, this year's degree sum; choose or remove it right there.
- Apiary nearby: wherever you choose an apiary, one tap on the location symbol chooses the nearest apiary within 500 m. In the list of apiaries the symbol opens the colonies of that apiary directly.

#### Improved
- Treatment register: you record a medicine purchase with the "+" at the top, pass on the PDF with the share symbol at the top, and change the year with "‹ Previous" and "Next ›", as in the other lists.

#### Fixed
- In German, the fields for amounts in kg (extraction, honey removal also while scanning, comb weight of the hive type), for the water content and for the values of the lab analysis now show a comma instead of a point when opened.
- When you edit a Körung result, the fields for the cubital index, the Hantel index and the discoidal shift show a comma instead of a point in German.

## [0.36.0] – 2026-11-28

### Deutsch

#### Neu
- Grünland-Temperatursumme: Unter Mehr zeigt die App für Wetterstationen in Südtirol, wie weit die Wärmesumme des Jahres ist und welche Blüte gerade ansteht (Forsythie, Birke, Kirsche, Apfel und Löwenzahn). Du wählst bis zu 5 Stationen, die nächsten zu deinen Bienenständen stehen oben. Die Temperaturen holt die App vom Open Data Hub Südtirols, in kleinen Schritten mit Pausen; der Fortschritt ist zu sehen, und ohne Verbindung zeigt sie, was schon geladen ist. Ein Tipp auf eine Station zeigt den Verlauf über das Jahr, und mit „Mit dem Vorjahr vergleichen“ legst du das letzte Jahr daneben. Unter dem Verlauf stehen Richtwerte für Blüten (Forsythie, Birke, Kirsche, Apfel und Löwenzahn): wann die Summe sie erreicht hat oder wie viel noch fehlt.
- Einstellungen: „Heruntergeladene Wetterdaten löschen“ entfernt die geladenen Temperaturen wieder.
- Die Seite eines Volks lässt sich nach links und rechts wischen: zum nächsten und zum vorigen Volk der Liste, aus der du kommst, in ihrer Reihenfolge. Ebenso wischst du von einem Bienenstand zum nächsten, in der Reihenfolge der Übersicht.
- Kalender: Unter Fällig wechselst du oben zwischen **Übersicht** und **Kalender**. Der Kalender zeigt einen Monat mit Punkten für alles, was an einem Tag ansteht, oder eine Agenda ab heute. Er enthält deine eigenen Termine, zum Beispiel die Versammlung des Vereins oder die Wanderung zur Kastanie, mit Beginn, Ende, Uhrzeit und Bienenstand oder Volk, und dazu alles Fällige: Durchsichten, ablaufende Wartezeiten, offene Auswinterungen und Aufgaben. Der Filter nach Bienenstand und „Nur meine“ gelten auch hier.
- Die tägliche Benachrichtigung zählt Termine mit, die an dem Tag beginnen, und kommt auch an einem Tag nur mit Terminen. Ein Tipp darauf öffnet dann den Kalender.

#### Verbessert
- Der Scan-Knopf steht jetzt auch auf der Seite eines Volks und einer Beute. Du scannst das nächste Etikett, ohne erst zur Liste zurückzugehen.
- Fällig: Offene Auswinterungen und ablaufende Wartezeiten stehen wie die Durchsichten je Bienenstand in einer Zeile, mit der Zahl der Völker. Ein Tipp zeigt die einzelnen Völker. Nach dem Einwintern vieler Völker bleibt die Liste so übersichtlich.

### English

#### New
- Growing degree sum: Under More the app shows, for weather stations in South Tyrol, how far the warmth sum of the year is and which bloom is current (forsythia, birch, cherry, apple and dandelion). You choose up to 5 stations, the ones nearest to your apiaries come first. The app fetches the temperatures from the Open Data Hub of South Tyrol, in small steps with pauses; you see the progress, and without a connection it shows what is already loaded. Tapping a station shows the course over the year, and "Compare with last year" puts last year next to it. Below the course are guide values for blooms (forsythia, birch, cherry, apple and dandelion): when the sum reached them or how much is still to go.
- Settings: "Delete downloaded weather data" removes the loaded temperatures again.
- The page of a colony can be swiped to the left and right: to the next and the previous colony of the list you came from, in its order. In the same way you swipe from one apiary to the next, in the order of the overview.
- Calendar: Under Due you switch at the top between **Overview** and **Calendar**. The calendar shows a month with dots for everything on a day, or an agenda from today on. It holds your own events, for example the meeting of the association or the migration to the chestnut, with start, end, time and apiary or colony, and everything that is due: inspections, ending withdrawal periods, open out-winterings and tasks. The filter by apiary and "Only mine" apply here too.
- The daily notification counts the events that start that day, and also comes on a day with only events. Tapping it then opens the calendar.

#### Improved
- The scan button is now also on the page of a colony and of a hive, so you can scan the next label without going back to the list.
- Due: Open out-winterings and ends of withdrawal periods now appear in one row per apiary, like inspections, with the number of colonies. Tap it to see the single colonies. After in-wintering many colonies the list stays easy to read.

## [0.35.0] – 2026-11-27

### Deutsch

#### Neu
- Fütterung: Auf der Seite des Volks hältst du mit **Fütterung** fest, was du gegeben hast – Zuckerlösung, Invertsirup, Futterteig, Honig, Pollenersatz oder anderes, mit Produkt und Menge in Litern oder Kilogramm. Auf Wunsch erinnert dich die App ans Nachfüttern. Das Volk zeigt, was es dieses Jahr bekam, und eine Liste nach Jahren fasst die Mengen je Futter zusammen.
- Vorlagen gibt es jetzt auch für Fütterungen: als Schnellaktion, für ausgewählte Völker am Bienenstand und beim Scannen von Beute zu Beute.

#### Verbessert
- Fotos und Belege laden sich nicht mehr alle aufs Telefon: Die App lädt selbst nur die dieser und der letzten Saison (einstellbar in der Synchronisierung: letzte 3 Jahre oder alle). Ältere zeigen „Zum Laden antippen“.

#### Geändert
- „Über die App“ und der Store-Eintrag sagen nichts mehr darüber, wie lange es Sicherheitsupdates gibt.

### English

#### New
- Feeding: on the page of a colony, **Feeding** records what you gave – sugar syrup, invert syrup, fondant, honey, pollen substitute or other, with product and amount in litres or kilograms. If you like, the app reminds you to feed again. The colony shows what it was fed this year, and a list by year adds up the amounts per feed.
- Templates now also exist for feedings: as a quick action, for the colonies selected at an apiary and when scanning hive after hive.

#### Improved
- Photos and receipts no longer all load onto every phone: the app loads by itself only those of this and last season (changeable in sync: last 3 years or all). Older ones show "Tap to load".

#### Changed
- "About" and the store listing no longer say how long security updates are provided.

## [0.34.0] – 2026-11-26

### Deutsch

#### Verbessert
- Bei **Bewertung hinzufügen** der Zuchtbewertung wählst du zuerst, was du festhältst: Frühjahr, Einwinterung, Auswinterung oder Von der Zucht ausgeschlossen. Du siehst nur die Felder, die dazu gehören, und die Werte kommen in die Bewertung des Jahres. Die Erinnerung „Auswinterung offen“ öffnet gleich die Auswinterung.
- Die Noten der Zuchteigenschaften (Sanftmut, Wabensitz, Schwarmtrieb) und der Zuchtbewertung (Frühjahrsentwicklung, Volksstärke) wählst du jetzt an einer Skala, die neben jeder Note ihre Bedeutung zeigt. Zwischenwerte tippst du als kleinen Punkt zwischen zwei Noten. Die Beschreibung der Schwarmtrieb-Noten folgt dem Leitfaden.
- Fotos und Belege sind nicht mehr in der Android-Sicherung, damit sie nicht den Platz der Einträge aufbrauchen. Sie kommen aus dem Sync-Ordner zurück. Wird die Datenbank sehr groß, zeigt die Seite Synchronisation einen Hinweis, dass der Sync-Ordner deine Sicherung ist.
- Der Honigbestand zeigt eine Charge ohne Bestand nur noch 90 Tage nach ihrer letzten Änderung. Danach verschwindet sie aus der Liste und bleibt über die Ernte erreichbar.
- Einen Eintrag für Arbeitszeit oder eine Fahrt, den du für eine andere Person gemacht hast, kannst du auf deinem Gerät weiter ändern und löschen. Auf anderen Geräten kann ihn nur die Person selbst ändern.
- Bei Arbeitszeit und Fahrten wählst du die Person selbst. Die Person, die das Gerät benutzt, ist schon ausgewählt. Eintragen geht auch, wenn unter Personen noch niemand „Das bin ich“ ist.

#### Behoben
- Eine beschädigte Kopie der Sync-Datei im Ordner bremst die Synchronisation nicht mehr bei jedem Durchgang aus, und der Hinweis darauf kommt nicht mehr jedes Mal wieder.

### English

#### Improved
- **Add assessment** of the breeding assessment first asks what you record: spring, in-wintering, out-wintering or excluded from breeding. You see only the fields that belong to it, and the values go into the assessment of the year. The reminder "out-wintering open" opens the out-wintering directly.
- The scores of the breeding traits (gentleness, calmness on the comb, swarming tendency) and of the breeding assessment (spring development, colony strength) are now picked on a scale that shows what each score means next to it. In-between values are a small point between two scores. The descriptions of the swarming scores follow the guide.
- Photos and receipts are no longer in Android's backup, so they do not use up the room of the entries. They come back from the sync folder. When the database becomes very large, the Sync page shows a notice that the sync folder is your backup.
- The honey stock shows a batch with no stock only for 90 days after its last change. After that it leaves the list and stays reachable through the harvest.
- A working-time entry or a trip you made for another person can still be changed and deleted on your device. On other devices only that person can change it.
- For working time and trips you choose the person yourself. The person using the device is already selected. You can also record them when nobody is set as “This is me” under People yet.

#### Fixed
- A damaged copy of the sync file in the folder no longer slows down every sync, and the notice about it no longer returns every time.

## [0.33.0] – 2026-11-24

### Deutsch

#### Neu
- Auf dem Bildschirm Synchronisation kannst du zusammengeführte Kopien der Sync-Datei aus dem Ordner löschen, nach einer Rückfrage, die sagt, wie viele Dateien gelöscht werden. Die App löscht nie von selbst.
- Legt deine Speicher-App bei gleichzeitigem Speichern auf zwei Telefonen eine Kopie der Sync-Datei an (z. B. „hivedirector-bees (1).json.gz“), führt die App sie jetzt ebenfalls zusammen, und nichts geht verloren. Die Hinweise der letzten Synchronisation sagen, wie viele Kopien zusammengeführt wurden. Eine beschädigte Kopie wird ausgelassen und ebenfalls gemeldet.

### English

#### New
- On the sync screen you can delete merged copies of the sync file from the folder, after a question that says how many files go. The app never deletes anything on its own.
- If your storage app makes a copy of the sync file when two phones save at the same time (for example "hivedirector-bees (1).json.gz"), the app now merges it too, so nothing is lost. The notices of the last sync say how many copies were merged. A damaged copy is left out and reported as well.

## [0.32.1] – 2026-11-24

### Deutsch

#### Verbessert
- Die App ist jetzt als Testversion bei Google Play erhältlich.

### English

#### Improved
- The app is now available as a test version on Google Play.

## [0.32.0] – 2026-11-22

### Deutsch

#### Neu
- Zeitraum der Ansicht **Fällig**: Im Menü **⋮** stellst du unter **Zeitraum anzeigen** ein, für wie viele Tage im Voraus Fälliges und wie viele Tage erledigte Aufgaben du sehen willst. Später Fälliges ist dann ausgeblendet, eine Zeile darunter sagt, wie viele Einträge es sind.

### English

#### New
- Display period of **Due**: In the **⋮** menu, **Display period** sets how many days ahead you see due items and how many days of done tasks. Items due later are hidden; a line below says how many.

## [0.31.0] – 2026-11-21

### Deutsch

#### Neu
- Durchsichten überspringen: Bei **Fällig** entfernst du eine fällige Durchsicht mit dem **✕**, ohne eine einzutragen. Bei einem Bienenstand mit mehreren Durchsichten überspringst du alle fälligen auf einmal. Die nächste Durchsicht ist erst nach dem Intervall fällig, in der Winterruhe an deren Ende.
- Durchsichts-Erinnerungen ausschalten: Im Menü **⋮** bei **Fällig** schaltest du alle Erinnerungen an Durchsichten aus, etwa für die Winterpause. Beim Einschalten gilt alles bisher Fällige als übersprungen.

### English

#### New
- Skip inspections: In **Due** you remove a due inspection with the **✕** without recording one. For an apiary with several inspections you skip all due ones at once. The next inspection is due only after the interval, or at the end of the winter rest.
- Switch inspection reminders off: In the **⋮** menu of **Due** you switch off all reminders for inspections, for example for the winter break. Switching on again counts everything that was due as skipped.

## [0.30.6] – 2026-11-21

### Deutsch

#### Neu
- Winterruhe: In den Einstellungen kann ein Zeitraum der Durchsichtsintervalle auf **Winterruhe** stehen. Darin ist keine Durchsicht fällig und es kommen keine Erinnerungen; die erste Durchsicht danach ist am letzten Tag der Winterruhe fällig. Voreingestellt ist die Winterruhe von November bis Ende Februar; wer seine Zeiträume schon selbst gespeichert hat, fügt sie dort hinzu.
- Waben und Zargen: Auf der Seite eines Volks trägst du mit **Waben und Zargen** ein, was du gegeben oder genommen hast, auch ohne Durchsicht: Waben, Mittelwände, Brut- und Futterwaben, Baurahmen und Honigräume, jeweils mit + und −.
- Die Seite eines Volks zeigt, wie viele Honigräume und Baurahmen im Volk sind.
- Drohnenbrut geschnitten: Wenn du einen Baurahmen einhängst oder Drohnenbrut schneidest, erinnert dich die App auf Wunsch nach 7 Tagen ans nächste Schneiden.

#### Verbessert
- Die gegebenen und genommenen Waben stehen nicht mehr in der Durchsicht, sondern bei **Waben und Zargen**. Was du schon in Durchsichten eingetragen hast, übernimmt die App dorthin. In Vorlagen für Durchsichten gibt es die Waben nicht mehr.
- „Von der Zucht ausgeschlossen“ steht jetzt bei der Zuchtbewertung des Volks statt bei den Varroa-Tests, denn die Gründe sind Brutkrankheiten.

### English

#### New
- Winter rest: in the settings, a period of the inspection intervals can be a **Winter rest**. No inspection is due in it and no reminders come; the first inspection after it is due on its last day. By default the winter rest runs from November to the end of February; if you saved your own periods, add it there.
- Combs and boxes: on the page of a colony, **Combs and boxes** records what you gave or took, also without an inspection: combs, foundation, brood and food combs, drone frames and honey supers, each with + and −.
- The page of a colony shows how many honey supers and drone frames the colony has.
- Drone brood cut: when you hang in a drone frame or cut drone brood, the app can remind you after 7 days to cut it again.

#### Improved
- Combs given and taken are no longer part of the inspection but of **Combs and boxes**. What you already entered in inspections is moved there. Inspection templates no longer hold combs.
- "Excluded from breeding" now sits with the breeding assessment of the colony instead of the Varroa tests, since its reasons are brood diseases.

## [0.30.3] – 2026-11-21

### Deutsch

#### Neu
- HiveDirector ist jetzt Open Source unter der Apache-Lizenz 2.0, kostenlos, ohne Werbung und ohne In-App-Käufe.
- Ansicht: In den Einstellungen wählst du zwischen **Vereinfacht** (voreingestellt) und **Erweitert**. Die erweiterte Ansicht zeigt zusätzlich den Bereich Business und die Zuchtfunktionen (Varroa-Tests, Beurteilung, Körung, Merkmale, Ertrag und Stammbaum). Deine Einträge bleiben in beiden Ansichten erhalten. Wer schon Business- oder Zuchtdaten auf dem Telefon hat, startet einmalig in der erweiterten Ansicht.

#### Verbessert
- Der Hinweis, dass der Bereich Business später kostenpflichtig wird, entfällt.

### English

#### New
- HiveDirector is now open source under the Apache License 2.0, free of charge, without ads and without in-app purchases.
- View: in the settings you choose between **Simplified** (the default) and **Extended**. The extended view also shows the business area and the breeding functions (Varroa tests, assessments, Körung, traits, yield and pedigree). Your records stay in both views. A phone that already holds business or breeding data starts once in the extended view.

#### Improved
- The note that the business area will become paid later is gone.

## [0.30.2] – 2026-11-20

### Deutsch

#### Neu
- Durchsicht: Wie auf der Stockkarte trägst du unter „Gegeben + / genommen −“ mit je einem Tipp ein, wie viele Waben, Mittelwände, Brutwaben und Futterwaben du gegeben oder genommen hast. Der Verlauf des Volks zeigt es kurz, etwa „+2 MW · −1 BW“, und auch Vorlagen können es enthalten.

#### Verbessert
- Seite eines Volks: Die häufigen Aktionen stehen jetzt ganz oben – Durchsicht erfassen, darunter Behandlung, Aufgabe und Entnahme, die nächste fällige Durchsicht und deine Schnellaktionen. Darunter die offenen Aufgaben und neu „Zuletzt“ mit den letzten fünf Einträgen am Volk in einer Liste. Königin, Varroa-Tests, Beurteilung und Völkerbildung stehen weiter unten.
- Verlauf eines Volks: Durchsichten und Behandlungen zeigen jetzt auch Stand und Person.
- Beuten hierher scannen: Jeder Scan gilt sofort. Beuten anderer Stände wandern ab heute hierher, neue Etiketten werden gleich als Beute mit Volk an diesem Stand angelegt, mit dem Beutentyp des Etiketts. So richtest du einen Stand mit Etiketten auf Vorrat in einem Durchgang ein. Am Ende zeigt die App, wie viele Beuten gewandert und wie viele neu sind; das Formular zum Wandern entfällt.
- Aufgabe anlegen: Du wählst zuerst bei „Betrifft“, ob die Aufgabe ein Volk, einen Bienenstand, einen Honigbehälter oder nichts betrifft, und siehst dann nur noch die passende Auswahl statt aller drei Felder.

### English

#### New
- Inspection: as on a hive card, under "Given + / taken −" you note with one tap each how many combs, foundation sheets, brood combs and food combs you gave or took. The history of the colony shows it briefly, for example "+2 foundation · −1 brood combs", and templates can hold it too.

#### Improved
- Colony page: the frequent actions are now at the top – record inspection, below it treatment, task and removal, the next inspection due and your quick actions. Below them the open tasks and the new "Recent" with the latest five entries at the colony in one list. Queen, Varroa tests, assessment and colony formation are further down.
- Colony history: inspections and treatments now also show the apiary and the person.
- Move hives here by scan: every scan takes effect at once. Hives of other apiaries move here from today, new labels become a hive with a colony at this apiary right away, with the hive type of the label. So you set up an apiary with labels printed in advance in one go. At the end the app shows how many hives moved and how many are new; the migration form is no longer needed.
- Adding a task: you first choose under "About" whether the task is about a colony, an apiary, a honey container or nothing, and then see only the matching choice instead of all three fields.

## [0.30.1] – 2026-11-20

### Deutsch

#### Verbessert
- Scannen: Scannst du in der Völkerliste eines Bienenstands ein neues Etikett, ist dieser Stand für die neue Beute schon gewählt.

### English

#### Improved
- Scanning: when you scan a new label from the colony list of an apiary, that apiary is already chosen for the new hive.

## [0.30.0] – 2026-11-19

### Deutsch

#### Neu
- Betriebsanleitung: Unter „Mehr“ öffnet „Betriebsanleitung“ die vollständige Anleitung der App als PDF, in der Sprache der App, auch ohne Verbindung. Sie führt Schritt für Schritt durch alle Bereiche, von den ersten Schritten bis zur Honigernte, den Königinnen und der Synchronisation, mit Bildern.

### English

#### New
- User manual: under "More", "User manual" opens the complete manual of the app as a PDF, in the language of the app, also without a connection. It leads step by step through all areas, from the first steps to the honey harvest, the queens and the sync, with pictures.

## [0.29.0] – 2026-11-19

### Deutsch

#### Neu
- Völkerbildung: Auf der Seite eines aktiven Volks bildest du mit „Volk bilden“ ein neues Volk, und im Bereich „Zucht“ findest du denselben Eintrag „Völkerbildung“. Du wählst die Art (Brutableger, Flugling, Kunstschwarm, Kehrschwarm, Schwarm eingefangen, Zukauf, Paketbienen), das Datum, bei einem Ableger das Muttervolk und die entnommenen Brut- und Futterwaben, beim Zukauf von wem oder woher. Das neue Volk kommt in eine vorhandene leere Beute oder in eine neue, und du gibst ihm eine Weiselzelle, eine Königin aus der Liste oder eine neue Königin. Alles wird in einem Schritt gespeichert, das Muttervolk bleibt unverändert. Das Volk trägt die Herkunft der gewählten Art.
- Gebildete Völker: Im Bereich „Zucht“ zeigt „Gebildete Völker“ alle Völkerbildungen, neueste zuerst, mit Datum, Art, Muttervolk und neuem Volk; du filterst nach Jahr und Art. Auf der Seite einer Völkerbildung änderst du Datum, Waben, Herkunft und Notizen oder löschst den Eintrag, das Volk bleibt. Die Seite eines Volks zeigt, wie es entstand (mit Tipp zum Muttervolk), und welche Völker aus ihm gebildet wurden.
- Völker vereinigen: Mit der Art „Völker vereinigen“ im selben Formular nimmst du ein Volk in ein anderes auf. Du wählst das Volk, das bleibt, und das Volk, das aufgenommen wird, und, wenn beide eine Königin haben, welche bleibt. Das aufgenommene Volk endet als „vereinigt“ und räumt seine Beute, die Königin, die nicht bleibt, wird als ersetzt eingetragen, die andere führt das bleibende Volk.
- Folgeaufgaben: Beim Bilden und Vereinigen legt der Schalter „Folgeaufgaben anlegen“ (standardmäßig an) Aufgaben für das Volk an, zum Beispiel „Prüfen, ob die Königin angenommen wurde“ nach drei Tagen oder „Nach Eiern schauen“ nach zwei bis fünf Wochen. Sie gehören dir, nennen das Volk und erscheinen bei den Aufgaben.

#### Verbessert
- Neue Leiste unten: „Bienen“ (mit dem Umschalter „Völker | Stände“ ganz oben), „Fällig“, „Zucht“, „Business“ und „Mehr“. In „Zucht“ findest du die Königinnen, die Völkerbildung und die gebildeten Völker, mit der Zahl der aktiven Königinnen und der Völker dieses Jahres; sie stehen nicht mehr im Menü der Völkerliste. „Zucht“ ist für alle frei.

### English

#### New
- Colony formation: on the page of an active colony you form a new colony with "Form colony", and the same entry "Colony formation" is in the area "Breeding". You choose the kind (brood split, flying split, artificial swarm, shaken swarm, swarm caught, purchase, package bees), the date, for a split the mother colony and the brood and food combs taken, for a purchase from whom or where. The new colony goes into an existing empty hive or a new one, and you give it a queen cell, a queen of the list or a new queen. Everything is saved in one step, the mother colony stays as it was. The colony gets the origin of the chosen kind.
- Formed colonies: in the area "Breeding", "Formed colonies" shows all colony formations, newest first, with date, kind, mother colony and new colony; you filter by year and kind. On the page of a formation you change the date, the combs, the source and the notes or delete the entry, the colony stays. The page of a colony shows how it was formed (tap to the mother colony) and which colonies were formed from it.
- Follow-up tasks: when forming or merging, the switch "Create follow-up tasks" (on by default) adds tasks for the colony, for example "Check that the queen was accepted" after three days or "Look for eggs" after two to five weeks. They are yours, name the colony and show up with the tasks.
- Merging colonies: with the kind "Merge colonies" in the same form you take one colony into another. You choose the colony that stays and the colony that is merged in and, when both have a queen, which one stays. The merged colony ends as "merged" and empties its hive, the queen that does not stay is recorded as replaced, and the other heads the colony that stays.

#### Improved
- New bar at the bottom: "Bees" (with the switch "Colonies | Apiaries" at the very top), "Due", "Breeding", "Business" and "More". "Breeding" holds the queens, the colony formation and the formed colonies, with the number of active queens and of colonies formed this year; they are no longer in the menu of the colony list. "Breeding" is free for everyone.

## [0.28.0] – 2026-11-19

### Deutsch

#### Neu
- Königinnen: Eine Königin ist jetzt ein eigener Eintrag mit Jahrgang und Zeichenfarbe, Zuchtbuchnummer, gezeichnet und geschnitten, Rasse, Linie, Herkunft, Status mit Datum, Mutter (eine eigene Königin oder ein Text), Vater, Begattung und Notizen. Auf der Seite eines Volks siehst du seine Königin und die früheren Königinnen mit ihren Daten; dort fügst du eine neue Königin hinzu oder wechselst sie. Eine Königin setzt du in ein anderes Volk um, ohne dass ihre Daten verloren gehen, und beim Wechsel sagst du, ob die alte ersetzt, tot, verloren oder verkauft ist. Die Seite einer Königin zeigt ihren Stammbaum über bis zu fünf Generationen und die Völker, die sie geführt hat. Alle Königinnen findest du im Menü „⋮“ der Völkerliste. Was bisher beim Volk zur Königin stand, übernimmt die App als Königin dieses Volks; dafür steht es nicht mehr im Formular des Volks.
- Varroa-Tests: Am Volk erfasst du einen Nadeltest (geprüfte und nach 24 Stunden ausgeräumte Zellen, mit dem Anteil in Prozent) und einen Puderzuckertest (Gewicht mit Bienen, Leergewicht und gezählte Milben, mit Bienenzahl und Befall in Prozent). Die Tests stehen mit Datum, Ergebnis und der Königin des Tages beim Volk und auf der Seite der Königin. Ein Volk kannst du mit Grund (Kalkbrut, Steinbrut, anderer Grund) von der Zucht ausschließen und die Markierung wieder entfernen; sie steht am Volk und bei der Königin.
- Zuchteigenschaften: Bei jeder Durchsicht kannst du Sanftmut, Wabensitz und Schwarmtrieb von 1 bis 4 in halben Schritten bewerten; die vier Stufen sind beim Erfassen beschrieben. Die drei Werte gibt es auch in den Vorlagen und Schnellaktionen. Am Volk siehst du über der Durchsichtsliste den Durchschnitt von Sanftmut und Wabensitz des Jahres mit der Zahl der Bewertungen und den niedrigsten Schwarmtrieb; bei weniger als 4 Bewertungen steht der Hinweis, dass der Leitfaden 4 bis 5 verlangt.
- Ertrag: Am Volk siehst du den Honigertrag der letzten drei Jahre mit Entnahmen, mit dem Quotienten zum Durchschnitt aller Völker des Betriebs in dem Jahr; steckt eine Schätzung aus Waben darin, steht „etwa“. Auf der Seite der Königin stehen die Erträge ihrer Völker in den Jahren, in denen sie sie führte.
- Zuchtbewertung: Am Volk legst du je Jahr eine Bewertung an: Frühjahrsentwicklung und Volksstärke zu Beginn der Frühtracht (1 bis 4 in halben Schritten) sowie die besetzten Wabengassen bei der Einwinterung und bei der Auswinterung im Frühjahr danach. Daraus rechnet die App die Winterfestigkeit (Auswinterung geteilt durch Einwinterung) mit einer Stufe von 1 bis 4. Die Bewertungen stehen am Volk und auf der Seite der Königin, die es in dem Jahr geführt hat.
- Töchter: Die Seite einer Königin listet ihre Töchter, also die eigenen Königinnen, die sie als Mutter haben; ein Tipp öffnet die Tochter.
- Körergebnis: Auf der Seite einer Königin erfasst du das Ergebnis einer Körung: Datum, Art (volle Körung oder Teilkörung), die Zahl der Individuen je Probe, die Mittelwerte von Cubitalindex, Hantelindex und Diskoidalverschiebung und die gezählten Individuen je Klasse für Haarlänge, Filzbinde, Hornecken und Haarfarbe. Die App rechnet die Anteile in Prozent und zeigt jedes Merkmal mit seiner Grenze und deren Quelle als „innerhalb der Grenzen“ oder „außerhalb der Grenzen“; eine Zulassung spricht sie nicht aus. Die Ergebnisse stehen neueste zuerst auf der Seite der Königin, darunter die Zuchteigenschaften der Völker, die sie geführt hat.
- Körbericht: An ein Körergebnis hängst du bis zu drei Körberichte an (von einer Körstelle oder selbst erstellt), als Foto mit der Kamera der App oder als Bild oder PDF aus deinen Dateien. Die Königinseite zeigt, wie viele Berichte ein Ergebnis hat. Löschst du das Ergebnis oder die Königin, verschwinden ihre Berichte mit.
- Auswinterung offen: Hat ein Volk bei der Zuchtbewertung eine Einwinterung, aber noch keine Auswinterung, steht in der Übersicht „Fällig“ der Eintrag „Auswinterung <Jahr> offen“, fällig am 1. März des Folgejahres. Ein Tipp öffnet die Bewertung, in der du die besetzten Wabengassen nachträgst. Die tägliche Benachrichtigung zählt den Eintrag mit.

#### Verbessert
- Einheitliche Bedienung im Business-Bereich: Neues legst du überall mit „+“ oben rechts an, und das Teilen-Symbol daneben heißt „Als CSV teilen“, „Als PDF teilen“ oder „Als ZIP teilen“. Seltener gebrauchte Seiten wie Honigbestand, Produkte, Kunden, Fahrzeuge und Unterkategorien findest du im Menü „⋮“.
- Monate und Jahre blätterst du überall mit derselben Zeile „‹ Zurück“ – Zeitraum – „Weiter ›“, die Summen stehen direkt darunter.
- Produkte und Kunden öffnest du mit einem Tipp in der Liste und bearbeitest sie auf einer eigenen Seite; dort schaltest du sie auch aktiv oder inaktiv, siehst beim Kunden seine Verkäufe und löschst sie. Fahrzeuge und Unterkategorien öffnest du ebenfalls mit einem Tipp.
- Der Hinweis, dass der Business-Ordner noch nicht verbunden ist, steht jetzt einmal auf der Business-Startseite statt bei Verkauf und Einnahmen und Ausgaben; die Hinweise dort sind nicht mehr rot.
- Eine Position eines Verkaufs ist kürzer: Menge, Preis und Steuersatz stehen in einer Zeile. Die Warnung, dass eine Charge zu wenig auf Lager hat, ist nicht mehr rot und sagt, dass du trotzdem speichern kannst.
- Preise mit Cent stehen beim Bearbeiten mit zwei Nachkommastellen, also „6,50“ statt „6,5“.
- In den Auswertungen teilst du jede Tabelle über das Menü „⋮“ ihres Abschnitts.
- Ein Lagerartikel bearbeitest du über den Stift oben rechts; dort schaltest du ihn auch aktiv oder inaktiv und löschst ihn. Auf seiner Seite bleibt nur „Buchen“.

#### Behoben
- Eine Charge in der Honigernte zeigt die Meldung „Keine Analyse in diesem Jahr“ nur noch einmal.

### English

#### New
- Queens: a queen is now a record of her own with her year and marking colour, stud-book number, marked and clipped, breed, line, origin, status with its date, mother (one of your queens or a text), father, mating and notes. The page of a colony shows its queen and the earlier queens with their dates; there you add a new queen or change her. You move a queen to another colony without losing her data, and when you change the queen you say whether the old one was replaced, died, got lost or was sold. The page of a queen shows her pedigree over up to five generations and the colonies she headed. All queens are in the "⋮" menu of the colony list. What a colony said about its queen so far becomes the queen of that colony; it is no longer part of the colony form.
- Varroa tests: On a colony you record a needle test (cells tested and cleared after 24 hours, with the share in percent) and a powdered sugar test (weight with bees, empty weight and mites counted, with the number of bees and the infestation in percent). The tests show with their date, result and the queen of that day on the colony and on the queen's page. You can exclude a colony from breeding with a reason (chalkbrood, stonebrood, other) and remove the mark again; it shows on the colony and on the queen.
- Breeding traits: At every inspection you can rate gentleness, calmness on the comb and swarming tendency from 1 to 4 in half steps; the four scores are described while you record. The three values are also in the templates and quick actions. On a colony, above the inspection list, you see the year's average of gentleness and calmness with the number of ratings and the lowest swarming tendency; with fewer than 4 ratings a hint says the guide asks for 4 to 5.
- Yield: On a colony you see the honey yield of the last three years with a removal, with the quotient to the average of all colonies of the operation in that year; an estimate from combs in it shows as "about". On a queen's page you see the yields of her colonies in the years she headed them.
- Breeding assessment: On a colony you add an assessment per year: spring development and colony strength at the start of the early flow (1 to 4 in half steps), and the occupied bee streets at the in-wintering and at the out-wintering the following spring. The app calculates the winter hardiness (out-wintering divided by in-wintering) with a score from 1 to 4. The assessments show on the colony and on the page of the queen that headed it in that year.
- Daughters: The page of a queen lists her daughters, the own queens that have her as their mother; tap one to open it.
- Körung result: On the page of a queen you record the result of a Körung: date, kind (full or partial Körung), the number of individuals per sample, the means of the cubital index, hantel index and discoidal shift, and the individuals counted per class for hair length, felt band, shell marks and hair colour. The app calculates the shares in percent and shows each trait with its limit and the source of the limit as "within the limits" or "outside the limits"; it does not approve a queen. The results show newest first on the page of the queen, followed by the breeding traits of the colonies she headed.
- Körung report: You attach up to three Körung reports to a Körung result (from a Körstelle or made by yourself), as a photo taken with the camera of the app or as an image or PDF from your files. The page of the queen shows how many reports a result has. If you delete the result or the queen, their reports go with them.
- Out-wintering open: If a colony has an in-wintering but no out-wintering in its breeding assessment, the Due overview lists "Out-wintering <year> open", due on 1 March of the following year. Tap it to open the assessment and enter the occupied bee streets. The daily notification counts it.

#### Improved
- The same handling throughout the business area: you add something new with "+" at the top right, and the share symbol next to it says "Share as CSV", "Share as PDF" or "Share as ZIP". Pages used less often, such as honey stock, products, customers, vehicles and subcategories, are in the "⋮" menu.
- You page through months and years with the same row "‹ Previous" – period – "Next ›" everywhere, with the sums right below it.
- Products and customers open with a tap in the list and are edited on a page of their own, where you also mark them active or inactive, see a customer's sales and delete them. Vehicles and subcategories open with a tap as well.
- The note that the business folder is not connected yet is now shown once on the business start page instead of on Sales and Income and expenses; the notes there are no longer red.
- A line of a sale is shorter: quantity, price and rate stand in one row. The warning that a batch has too little on stock is no longer red and says that you can still save.
- Prices with cents show two decimals while editing, "6.50" instead of "6.5".
- In the evaluations you share each table from the "⋮" menu of its section.
- You edit a stock item with the pencil at the top right, where you also mark it active or inactive and delete it. Its page keeps only "Book".

#### Fixed
- A batch in the honey harvest shows the message "No analysis this year" only once.

## [0.27.1] – 2026-11-17

### Deutsch

Version 0.27.0 wurde nicht veröffentlicht; 0.27.1 enthält alle ihre Neuerungen: Verkauf mit Produkten und Kunden, Einnahmen und Ausgaben, Lager, Business-Ordner, Honigbestand pro Charge und Auswertungen.

#### Neu
- Verkauf: Unter „Business“ legst du Produkte an (eine Glasgröße einer Honigsorte oder losen Honig pro Kilogramm, mit Preis für Endkunden und auf Wunsch für Wiederverkäufer) und Kunden. Einen Verkauf trägst du mit Datum, Kunde oder ohne, und Positionen aus Produkt, Charge, Menge und Preis ein; den passenden Preis schlägt die App vor. Verkäufe zählen als Einnahmen aus Honigverkauf, in der Monatsliste und im Export.
- Einnahmen und Ausgaben: Unter „Business“ hältst du fest, was du bezahlt und eingenommen hast, mit Datum, fester Kategorie, eigenen Unterkategorien, Bruttobetrag und auf Wunsch einem Steuersatz, der Netto und Steuer anzeigt. Die Monatsliste zeigt Einnahmen, Ausgaben und Ergebnis und lässt sich nach Art und Kategorie filtern. Bei einem Einkauf von Material, Futter oder Behandlungsmitteln wählst du den Artikel und die Menge; sie kommen gleich ins Lager. An jede Buchung hängst du bis zu fünf Belege als Foto oder PDF. Zum Weitergeben exportierst du einen Zeitraum (Monat, Quartal, Jahr oder zwei Daten) als ZIP-Datei mit Tabelle, Bericht und allen Belegen für den Steuerberater. Die App schreibt keine Rechnungen.
- Lager: Unter „Business“ führst du Material wie Gläser, Deckel, Etiketten, Futter und Behandlungsmittel mit Menge, Einheit, Mindestbestand und einem Text, wo es liegt. Du buchst Zu- und Abgänge oder zählst nach; die App bucht den Unterschied als Korrektur. Beim Abfüllen wählst du Glas, Deckel und Etikett, und der Bestand sinkt um die Zahl der Gläser. Artikel unter dem Mindestbestand zeigt die Startseite von Business an.
- Business-Ordner: Unter „Sync“ verbindest du einen eigenen Ordner für die Geschäftsdaten des Betriebs, den nur bekommt, wer Geld, Kunden und Preise sehen soll. Trennst du ihn, werden diese Daten von diesem Handy entfernt; der Ordner behält sie. Wurde er 14 Tage nicht synchronisiert, weist der Bereich Business darauf hin.
- Honigbestand: Unter „Verkauf“ zeigt „Honigbestand“ pro Charge, wie viel loser Honig und wie viele Gläser je Größe noch da sind, und die Summen je Honigsorte und Glasgröße. Der Bestand wird aus Ernte, Abfüllungen, Verkäufen und Korrekturen berechnet. Kunde, Produkt und Charge wählst du bei vielen Einträgen aus einer Liste mit Suche; Chargen mit Bestand stehen oben. Bei einem Verkauf schlägt die App die älteste Charge mit Bestand vor und warnt, wenn eine Zeile mehr nimmt, als da ist; du kannst trotzdem speichern. Bruch, Eigenverbrauch, Geschenke, Verluste und Inventur erfasst du als Korrektur; bei der Inventur gibst du die gezählte Menge ein, die App bucht die Differenz. Jede Charge hat eine Seite mit Bestand, Verkäufen und Korrekturen und kann die Verkäufe an Kunden als CSV teilen, wenn eine Behörde danach fragt. Die Seite eines Kunden zeigt seine Verkäufe mit Produkt und Charge. Von der Charge in der Honigernte kommst du über „Bestand und Verkäufe“ zu dieser Seite und von dort zurück zur Charge und zu Abfüllungen ohne Glasgröße. Ist ein Bestand negativ, sagt die App, was das bedeutet. Wurde ein Produkt, Kunde oder eine Charge gelöscht, zeigt der Verkauf „Gelöschtes Produkt“, „Gelöschter Kunde“ oder „Gelöschte Charge“.
- Auswertungen: Unter „Business“ zeigt „Auswertungen“ die Kennzahlen eines Jahres, mit Jahresauswahl und Filter nach Bienenstand: Honigertrag pro Volk und Bienenstand mit den letzten Jahren, Winterverluste (1. November bis 31. März, vereinigte Völker getrennt), Behandlungen pro Mittel, Arbeitszeit pro Tätigkeit und Bienenstand, Einnahmen und Ausgaben pro Monat und Kategorie, Kosten pro Kilogramm Honig, Verkäufe pro Produkt und Kunde und der Honigbestand von heute. Wählbar ist jedes Jahr, in dem es Einträge gibt. Bei vielen Völkern zeigt die Tabelle pro Volk die 20 besten mit „Alle zeigen“, das Diagramm die 10 stärksten Bienenstände. Zu Ertrag, Winterverlusten, Arbeitszeit und Einnahmen und Ausgaben gibt es einfache Diagramme, und jede Tabelle lässt sich als CSV teilen. Fehlen Daten, sagt die Seite warum, zum Beispiel dass der Betriebsordner nicht verbunden ist.

### English

Version 0.27.0 was not published; 0.27.1 contains everything it brought: sales with products and customers, income and expenses, stock, the business folder, honey stock per batch and evaluations.

#### New
- Sales: under "Business" you add products (a jar size of a kind of honey, or loose honey by the kilogram, with a price for consumers and, if you like, for retailers) and customers. You enter a sale with its date, a customer or none, and lines of product, batch, quantity and price; the app suggests the matching price. Sales count as income from honey sales, in the month list and in the export.
- Income and expenses: under "Business" you keep what you paid and received, with date, fixed category, own subcategories, gross amount and, if you like, a VAT rate that shows net and tax. The month list shows income, expenses and result and can be filtered by type and category. For a purchase of material, feed or treatment products you choose the item and the quantity, and they go into the stock at once. You attach up to five receipts to a booking, as a photo or a PDF. To hand them over you export a period (month, quarter, year or two dates) as a ZIP file with a table, a report and all receipts for your tax advisor. The app writes no invoices.
- Stock: under "Business" you keep material such as jars, lids, labels, feed and treatment products with quantity, unit, minimum stock and a text where it lies. You book items in and out or count them; the app books the difference as a correction. When you fill honey you choose the jar, lid and label, and the stock goes down by the number of jars. The Business start page points out items below their minimum.
- Business folder: under "Sync" you connect a folder of its own for the business data of the operation, which only those get who are to see money, customers and prices. Disconnecting it removes this data from this phone; the folder keeps it. When it has not synced for 14 days, the Business area points it out.
- Honey stock: under "Sales", "Honey stock" shows per batch how much loose honey and how many jars of each size are left, and the totals per kind of honey and jar size. The stock is calculated from the harvest, fillings, sales and corrections. With many entries you pick customer, product and batch from a list with a search; batches with stock come first. When you enter a sale, the app suggests the oldest batch with stock and warns when a line takes more than there is; you can still save. You enter breakage, own use, gifts, losses and an inventory as corrections; for an inventory you enter what you counted and the app books the difference. Each batch has a page with its stock, sales and corrections and can share its sales to customers as a CSV when an authority asks. A customer's page shows its sales with product and batch. From the batch in the honey harvest, "Stock and sales" leads to this page, and from there back to the batch and to fillings without a jar size. When a stock is negative, the app says what that means. When a product, customer or batch was deleted, the sale shows "Deleted product", "Deleted customer" or "Deleted batch".
- Evaluations: under "Business", "Evaluations" shows the key figures of a year, with a choice of year and a filter by apiary: honey yield per colony and apiary with the last years, winter losses (1 November to 31 March, merged colonies shown separately), treatments per product, working hours per activity and apiary, income and expenses per month and category, cost per kilogram of honey, sales per product and customer, and today's honey stock. Every year that has records can be chosen. With many colonies the table per colony shows the 20 best with "Show all", and the chart the 10 strongest apiaries. Yield, winter losses, working hours and income and expenses have simple charts, and every table can be shared as a CSV. When data is missing, the page says why, for example that the business folder is not connected.

## [0.27.0] – 2026-11-17

### Deutsch

#### Neu
- Verkauf: Unter „Business“ legst du Produkte an (eine Glasgröße einer Honigsorte oder losen Honig pro Kilogramm, mit Preis für Endkunden und auf Wunsch für Wiederverkäufer) und Kunden. Einen Verkauf trägst du mit Datum, Kunde oder ohne, und Positionen aus Produkt, Charge, Menge und Preis ein; den passenden Preis schlägt die App vor. Verkäufe zählen als Einnahmen aus Honigverkauf, in der Monatsliste und im Export.
- Einnahmen und Ausgaben: Unter „Business“ hältst du fest, was du bezahlt und eingenommen hast, mit Datum, fester Kategorie, eigenen Unterkategorien, Bruttobetrag und auf Wunsch einem Steuersatz, der Netto und Steuer anzeigt. Die Monatsliste zeigt Einnahmen, Ausgaben und Ergebnis und lässt sich nach Art und Kategorie filtern. Bei einem Einkauf von Material, Futter oder Behandlungsmitteln wählst du den Artikel und die Menge; sie kommen gleich ins Lager. An jede Buchung hängst du bis zu fünf Belege als Foto oder PDF. Zum Weitergeben exportierst du einen Zeitraum (Monat, Quartal, Jahr oder zwei Daten) als ZIP-Datei mit Tabelle, Bericht und allen Belegen für den Steuerberater. Die App schreibt keine Rechnungen.
- Lager: Unter „Business“ führst du Material wie Gläser, Deckel, Etiketten, Futter und Behandlungsmittel mit Menge, Einheit, Mindestbestand und einem Text, wo es liegt. Du buchst Zu- und Abgänge oder zählst nach; die App bucht den Unterschied als Korrektur. Beim Abfüllen wählst du Glas, Deckel und Etikett, und der Bestand sinkt um die Zahl der Gläser. Artikel unter dem Mindestbestand zeigt die Startseite von Business an.
- Business-Ordner: Unter „Sync“ verbindest du einen eigenen Ordner für die Geschäftsdaten des Betriebs, den nur bekommt, wer Geld, Kunden und Preise sehen soll. Trennst du ihn, werden diese Daten von diesem Handy entfernt; der Ordner behält sie. Wurde er 14 Tage nicht synchronisiert, weist der Bereich Business darauf hin.
- Honigbestand: Unter „Verkauf“ zeigt „Honigbestand“ pro Charge, wie viel loser Honig und wie viele Gläser je Größe noch da sind, und die Summen je Honigsorte und Glasgröße. Der Bestand wird aus Ernte, Abfüllungen, Verkäufen und Korrekturen berechnet. Kunde, Produkt und Charge wählst du bei vielen Einträgen aus einer Liste mit Suche; Chargen mit Bestand stehen oben. Bei einem Verkauf schlägt die App die älteste Charge mit Bestand vor und warnt, wenn eine Zeile mehr nimmt, als da ist; du kannst trotzdem speichern. Bruch, Eigenverbrauch, Geschenke, Verluste und Inventur erfasst du als Korrektur; bei der Inventur gibst du die gezählte Menge ein, die App bucht die Differenz. Jede Charge hat eine Seite mit Bestand, Verkäufen und Korrekturen und kann die Verkäufe an Kunden als CSV teilen, wenn eine Behörde danach fragt. Die Seite eines Kunden zeigt seine Verkäufe mit Produkt und Charge. Von der Charge in der Honigernte kommst du über „Bestand und Verkäufe“ zu dieser Seite und von dort zurück zur Charge und zu Abfüllungen ohne Glasgröße. Ist ein Bestand negativ, sagt die App, was das bedeutet. Wurde ein Produkt, Kunde oder eine Charge gelöscht, zeigt der Verkauf „Gelöschtes Produkt“, „Gelöschter Kunde“ oder „Gelöschte Charge“.
- Auswertungen: Unter „Business“ zeigt „Auswertungen“ die Kennzahlen eines Jahres, mit Jahresauswahl und Filter nach Bienenstand: Honigertrag pro Volk und Bienenstand mit den letzten Jahren, Winterverluste (1. November bis 31. März, vereinigte Völker getrennt), Behandlungen pro Mittel, Arbeitszeit pro Tätigkeit und Bienenstand, Einnahmen und Ausgaben pro Monat und Kategorie, Kosten pro Kilogramm Honig, Verkäufe pro Produkt und Kunde und der Honigbestand von heute. Wählbar ist jedes Jahr, in dem es Einträge gibt. Bei vielen Völkern zeigt die Tabelle pro Volk die 20 besten mit „Alle zeigen“, das Diagramm die 10 stärksten Bienenstände. Zu Ertrag, Winterverlusten, Arbeitszeit und Einnahmen und Ausgaben gibt es einfache Diagramme, und jede Tabelle lässt sich als CSV teilen. Fehlen Daten, sagt die Seite warum, zum Beispiel dass der Betriebsordner nicht verbunden ist.

### English

#### New
- Sales: under "Business" you add products (a jar size of a kind of honey, or loose honey by the kilogram, with a price for consumers and, if you like, for retailers) and customers. You enter a sale with its date, a customer or none, and lines of product, batch, quantity and price; the app suggests the matching price. Sales count as income from honey sales, in the month list and in the export.
- Income and expenses: under "Business" you keep what you paid and received, with date, fixed category, own subcategories, gross amount and, if you like, a VAT rate that shows net and tax. The month list shows income, expenses and result and can be filtered by type and category. For a purchase of material, feed or treatment products you choose the item and the quantity, and they go into the stock at once. You attach up to five receipts to a booking, as a photo or a PDF. To hand them over you export a period (month, quarter, year or two dates) as a ZIP file with a table, a report and all receipts for your tax advisor. The app writes no invoices.
- Stock: under "Business" you keep material such as jars, lids, labels, feed and treatment products with quantity, unit, minimum stock and a text where it lies. You book items in and out or count them; the app books the difference as a correction. When you fill honey you choose the jar, lid and label, and the stock goes down by the number of jars. The Business start page points out items below their minimum.
- Business folder: under "Sync" you connect a folder of its own for the business data of the operation, which only those get who are to see money, customers and prices. Disconnecting it removes this data from this phone; the folder keeps it. When it has not synced for 14 days, the Business area points it out.
- Honey stock: under "Sales", "Honey stock" shows per batch how much loose honey and how many jars of each size are left, and the totals per kind of honey and jar size. The stock is calculated from the harvest, fillings, sales and corrections. With many entries you pick customer, product and batch from a list with a search; batches with stock come first. When you enter a sale, the app suggests the oldest batch with stock and warns when a line takes more than there is; you can still save. You enter breakage, own use, gifts, losses and an inventory as corrections; for an inventory you enter what you counted and the app books the difference. Each batch has a page with its stock, sales and corrections and can share its sales to customers as a CSV when an authority asks. A customer's page shows its sales with product and batch. From the batch in the honey harvest, "Stock and sales" leads to this page, and from there back to the batch and to fillings without a jar size. When a stock is negative, the app says what that means. When a product, customer or batch was deleted, the sale shows "Deleted product", "Deleted customer" or "Deleted batch".
- Evaluations: under "Business", "Evaluations" shows the key figures of a year, with a choice of year and a filter by apiary: honey yield per colony and apiary with the last years, winter losses (1 November to 31 March, merged colonies shown separately), treatments per product, working hours per activity and apiary, income and expenses per month and category, cost per kilogram of honey, sales per product and customer, and today's honey stock. Every year that has records can be chosen. With many colonies the table per colony shows the 20 best with "Show all", and the chart the 10 strongest apiaries. Yield, winter losses, working hours and income and expenses have simple charts, and every table can be shared as a CSV. When data is missing, the page says why, for example that the business folder is not connected.

## [0.26.0] – 2026-11-16

### Deutsch

#### Neu
- Kontakte der Bienenstände: Halte zu jedem Bienenstand fest, wem der Grund gehört, mit Name, Telefonnummer und Notizen. Ein Kontakt kann zu mehreren Bienenständen gehören. Im Bearbeiten des Bienenstands wählst du einen Kontakt, legst gleich einen neuen an oder entfernst ihn; Name und Nummer kannst du aus den Telefonkontakten übernehmen. Auf der Seite des Bienenstands rufst du mit einem Tipp an oder kopierst die Nummer.
- Unter „Bienenstände“ findest du im Menü „Kontakte“ alle Kontakte mit Suche und ihren Bienenständen, und du kannst die Bienenstände nach Kontakt filtern. Hat ein anderer Kontakt dieselbe Nummer, weist die App beim Speichern darauf hin.

#### Behoben
- Änderungen an Laboranalysen, Abfüllungen, Wiederverflüssigungen und Reinigungen, die auf einem anderen Gerät gemacht wurden, übernimmt der Sync jetzt auch für Einträge, die schon auf diesem Handy sind. Änderungen an diesen Einträgen auf diesem Handy starten jetzt den Sync.

### English

#### New
- Contacts of the apiaries: keep who owns the land under each apiary, with name, phone number and notes. One contact can belong to several apiaries. In the apiary's edit you choose a contact, create a new one right there or remove it; name and number can be taken from the phone's contacts. On the apiary's page one tap calls the number, another copies it.
- Under "Apiaries" the menu has "Contacts" with all contacts, a search and their apiaries, and you can filter the apiaries by contact. When another contact has the same number, the app points it out on saving.

#### Fixed
- The sync now takes over changes to lab analyses, fillings, re-liquefyings and cleanings made on another device also for entries already on this phone. Changes to these entries on this phone now start the sync.

## [0.25.0] – 2026-11-16

### Deutsch

#### Neu
- Honigqualität für das Qualitätszeichen Südtirol: Lege bei einer Charge die Honigart fest und schalte „Qualitätszeichen Südtirol“ ein. Zu jeder Charge erfasst du Laboranalysen mit Wasser, HMF, Diastase, Zucker, Säuren, Wasserunlöslichem und Leitfähigkeit samt Laborbericht als Foto oder PDF. Jeder Wert zeigt gleich, ob er im Grenzwert liegt (nach dem Pflichtenheft, ohne Zeichen nach den gesetzlichen Werten). Die Charge zeigt das Ergebnis der letzten Analyse und weist darauf hin, wenn in diesem Jahr noch keine Analyse vorliegt.
- Bei einer Schleuderung kannst du den Wassergehalt vom Refraktometer eintragen. Die App prüft ihn gegen den Grenzwert der Charge und zeigt bei mehreren Schleuderungen in einem Behälter den Mittelwert.
- Abfüllungen einer Charge: Trage Datum, Anzahl der Gläser, die Etikettennummern von der EOS (von bis) und die Glasgröße ein. Die App fragt nach, wenn die Etikettennummern nicht zu den Gläsern passen oder bei einer anderen Abfüllung schon vergeben sind.
- Wiederverflüssigung: Halte fest, auf wie viel Grad du den Honig erwärmt hast und mit welchem Gerät. Über 40 °C weist die App darauf hin, dass der Honig das Pflichtenheft nicht mehr erfüllt. Bei einer Charge mit Qualitätszeichen erscheint außerdem ein Hinweis, wenn der Honig länger als zwei Jahre im Behälter lagert.
- Reinigungsprotokoll für den Schleuderraum: Halte fest, was du gereinigt hast (Raum, Geräte, Bodenplatten, Gläser, Auftaugerät) und womit, und was du kontrolliert hast (Handtücher und Seife, Papierkorb, Rost, Deckel). Die Mittel früherer Reinigungen stehen zur Auswahl. Bei den Schleuderungen und Abfüllungen einer Charge siehst du die Reinigungen des Tages und kannst eine ergänzen; bei einer Charge mit Qualitätszeichen weist die App darauf hin, wenn an diesem Tag weder Raum noch Geräte gereinigt wurden.
- Betriebsheft für das Qualitätszeichen: Unter „Honigernte“ erzeugt „Betriebsheft“ für ein Jahr ein PDF zum Teilen und Ausdrucken, in zwei Teilen nach den Formularen: das Herstellerregister (Völker, Chargen mit Herkunft, Schleuderungen, Analysen, Abfüllungen mit Etikettennummern, Behandlungen) und das HACCP-Betriebsheft (Reinigungen und Wiederverflüssigungen), jeweils mit Unterschriftszeile.

### English

#### New
- Honey quality for the Qualitätszeichen Südtirol: set the kind of honey of a batch and switch on “Quality mark South Tyrol”. For each batch you record lab analyses with water, HMF, diastase, sugars, acids, water-insoluble matter and conductivity, with the lab report as a photo or PDF. Every value shows at once whether it is within the limit (by the Pflichtenheft, by the legal values without the mark). The batch shows the result of the latest analysis and points out when there is no analysis yet this year.
- For an extraction you can enter the water content read from the refractometer. The app checks it against the limit of the batch and, with several extractions in one container, shows the mean.
- Fillings of a batch: enter the date, the number of jars, the label numbers from the EOS (from to) and the jar size. The app asks when the label numbers do not match the jars or are already used by another filling.
- Re-liquefying: note to how many degrees you warmed the honey and with which device. Above 40 °C the app points out that the honey no longer meets the Pflichtenheft. For a batch with the quality mark it also warns when the honey has been in its container for more than two years.
- Cleaning log for the extraction room: record what you cleaned (room, equipment, floor plates, jars, melting device) and with what, and what you checked (towels and soap, waste bin, rust, lids). The agents of earlier cleanings are offered. At the extractions and fillings of a batch you see the cleanings of that day and can add one; for a batch with the quality mark the app points out when neither the room nor the equipment was cleaned on that day.
- Operation book for the quality mark: under “Honey harvest”, “Operation book” makes a PDF of a year to share and print, in two parts after the forms: the producer register (colonies, batches with their origin, extractions, analyses, fillings with label numbers, treatments) and the HACCP operation book (cleanings and re-liquefyings), each with a line for the signature.

## [0.24.0] – 2026-11-13

### Deutsch

#### Neu
- Bei Behandlungen für viele Völker wählst du jetzt einmal „Arzneimittel aus“ dem Kauf: im Formular für mehrere Völker, beim Anwenden einer Vorlage auf ausgewählte Völker und beim Scannen mit einer Behandlungsvorlage. Jede Behandlung der Runde nennt dann diesen Kauf. Die Auswahl erscheint nur, solange Käufe erfasst sind; beim Scannen kommt dafür ein Schritt vor der Kamera.
- Neuer Bereich „Business“ in der unteren Leiste, vorerst als Vorschau: Er wird später Teil eines kostenpflichtigen Abos, alles rund um deine Bienen bleibt kostenlos.
- Zeiterfassung im Bereich Business: Erfasse deine Arbeitszeit mit Tätigkeit, Stand oder Volk und Notizen, von Hand oder mit einer Stoppuhr. Du siehst die Stunden pro Monat oder Jahr mit Summen nach Tätigkeit und Stand und kannst sie als CSV teilen. Die App erfasst nur, was du einträgst, keinen Standort.
- Sync mit Personenordnern: Die Arbeitszeiten und Fahrten einer Person können in einem eigenen Ordner liegen, den du auf dem Sync-Bildschirm pro Person verbindest. So sieht nur, wer den Ordner bekommt, die Einträge dieser Person.
- Fahrtenbuch im Bereich Business: Lege Fahrzeuge an (mit Kennzeichen, bei Nichtgebrauch inaktiv) und erfasse Fahrten mit Strecke oder Kilometerständen, Start, Ziel und Zweck. Den Kilometerstand am Start schlägt die App vom letzten Ziel des Fahrzeugs vor, die letzten Zwecke stehen zur Auswahl. Du siehst die Fahrten pro Jahr mit Summen pro Fahrzeug, filterst nach Fahrzeug oder Person und teilst sie als CSV oder PDF. Es ist die eigene Aufzeichnung des Betriebs, kein amtliches Fahrtenbuch.

### English

#### New
- For treatments of many colonies you now choose "Medicine from" the purchase once: in the form for several colonies, when applying a template to selected colonies and when scanning with a treatment template. Every treatment of the round then names that purchase. The choice only shows while purchases are recorded; when scanning, there is one step before the camera for it.
- New area "Business" in the bottom bar, as a preview for now: it will become part of a paid subscription later, everything about your bees stays free.
- Time tracking in the Business area: record your working time with activity, apiary or colony and notes, by hand or with a timer. You see the hours per month or year with totals by activity and apiary and can share them as CSV. The app records only what you enter, no location.
- Sync with person folders: the working hours and trips of a person can lie in a folder of their own, which you connect per person on the sync screen. That way only those who get the folder see that person's records.
- Logbook in the Business area: add vehicles (with licence plate, inactive when no longer used) and record trips with a distance or odometer readings, start, destination and purpose. The app suggests the start reading from the vehicle's last trip, and the latest purposes are there to pick from. You see the trips by year with totals per vehicle, filter by vehicle or person and share them as CSV or PDF. It is the operation's own record, not an official logbook.

## [0.23.0] – 2026-11-12

### Deutsch

#### Neu
- Fotos bei der Inspektion: Nimm bis zu 10 Fotos direkt in der App auf oder wähle sie aus der Galerie. Die Fotos erscheinen als kleine Bilder im Formular, lassen sich im Vollbild ansehen, teilen und entfernen, und der Verlauf des Volks zeigt, wie viele Fotos eine Inspektion hat.
- Behandlungsregister unter „Mehr“: Erfasse den Kauf deiner Arzneimittel mit Produkt, Wirkstoff, Charge, Lieferant und Menge und hänge bis zu 5 Belege an, als Foto mit der Kamera, als Bild oder als PDF aus dem Speicher deines Handys. Bei einer Behandlung wählst du „Arzneimittel aus“ dem Kauf. Das Register zeigt ein Jahr mit allen Behandlungen und Käufen und lässt sich als PDF teilen, mit den Bildbelegen. Es ist deine eigene Aufzeichnung, nicht das amtliche Register.
- Mit der Synchronisation sehen auch deine anderen Geräte die Fotos. Ohne Sync-Ordner weist die App einmal darauf hin, dass die Fotos mit dem Handy verloren gehen.

### English

#### New
- Photos for inspections: take up to 10 photos right in the app or choose them from the gallery. The photos show as small pictures in the form, can be viewed full screen, shared and removed, and the colony history shows how many photos an inspection has.
- Treatment register under "More": record the purchase of your medicines with product, active ingredient, batch, supplier and quantity and attach up to 5 receipts, as a photo from the camera, or as an image or PDF from your phone's storage. In a treatment you choose "Medicine from" the purchase. The register shows one year with all treatments and purchases and can be shared as a PDF, with the image receipts. It is your own record, not the official register.
- With sync, your other devices see the photos too. Without a sync folder, the app tells you once that photos are lost with the phone.

## [0.22.0] – 2026-11-12

### Deutsch

#### Neu
- „Über die App“ zeigt jetzt das Impressum und sagt, wie lange es kostenlose Sicherheitsupdates gibt: mindestens fünf Jahre nach dem Erscheinen einer Version und so lange, wie die App im Store ist. Dort steht auch, dass die Behandlungen in HiveDirector nicht das amtliche Register der Tierarzneimittel sind. Das Impressum gibt es auch auf hivedirector.app.
- Vor dem ersten Scan fragt die App, ob die Scan-Bibliothek von Google Angaben zu ihrer Nutzung senden darf. Ohne deine Zustimmung bleibt die Kamera aus, alles andere funktioniert weiter. In den Einstellungen unter „Scannerdaten“ nimmst du die Zustimmung jederzeit zurück.

### English

#### New
- "About" now shows the legal notice and says how long security updates are free of charge: at least five years after the release of a version, and as long as the app is in the store. It also says that the treatment records in HiveDirector are not the official record of veterinary medicines. The legal notice is on hivedirector.app too.
- Before the first scan, the app asks whether Google's scanning library may send data about its use. Without your agreement the camera stays off and everything else keeps working. In the settings under "Scanner data" you can withdraw your agreement at any time.

## [0.21.0] – 2026-11-08

### Deutsch

#### Neu
- Jede Kameraansicht hat ein Taschenlampen-Symbol. So lassen sich Etiketten auch am Abend, im Schatten oder im Bienenhaus scannen. Beim Öffnen ist die Lampe aus.
- Ein Stand zeigt über seinen Völkern die offenen Aufgaben, die ihn betreffen, etwa Mähen oder den Zaun richten. Im Menü des Stands legst du eine neue an, der Stand ist dann schon eingetragen.
- Aufgaben können einen Honigbehälter nennen, etwa „Rühren“ oder „Abfüllen“. Ein Tipp auf einen Behälter in der Liste öffnet ihn: mit der Charge darin, seinen offenen Aufgaben und „Aufgabe hinzufügen“. Auch die Charge zeigt die Aufgaben ihres Behälters, solange sie darin ist.

### English

#### New
- Every camera view has a torch symbol, so labels can be scanned in the evening, in shade or in a hive house. The torch is off when the view opens.
- An apiary shows its open tasks above its colonies, such as mowing or mending the fence. Its menu adds a new one with the apiary already chosen.
- Tasks can name a honey container, such as stirring or bottling. Tapping a container in the list opens it, with the batch in it, its open tasks and "Add task". The batch shows the tasks of its container as long as it is in it.

## [0.20.0] – 2026-11-08

### Deutsch

#### Neu
- Am Zielstand bringst du Beuten von mehreren anderen Ständen auf einmal her: Im Menü des Stands „Beuten hierher scannen“ wählen, die Beuten scannen und mit „Fertig“ die Wanderung öffnen, in der dieser Stand und das heutige Datum schon gewählt sind. Gewandert wird erst beim Speichern.

### English

#### New
- At the target apiary you bring hives from several other apiaries at once: pick "Move hives here by scan" in the apiary's menu, scan the hives and open the migration with "Done", with this apiary and today's date already chosen. Nothing moves until you save it.

## [0.19.0] – 2026-11-07

### Deutsch

#### Neu
- Jeder Beutentyp kann eine eigene Etikettengröße haben, zum Beispiel kleinere Etiketten für Begattungskästchen. Werden Etiketten verschiedener Größe zusammen gedruckt, bekommt jede Größe eigene Seiten.
- Jeder Beutentyp hat einen eigenen Präfix für Etiketten auf Vorrat, etwa DA- für Dadant oder BK- für Begattungskästchen. Wählst du beim Drucken auf Vorrat einen Typ, steht sein Präfix schon im Feld.
- Neu sind Behältertypen wie Eimer oder Fass, mit Präfix und Etikettengröße. Jedem Behälter kannst du einen Typ geben.
- In den Einstellungen der Etiketten lässt sich wählen, dass neue Etiketten nur mit HiveDirector lesbar sind. Ihr QR-Code ist dann kürzer, größer und robuster gegen Schmutz; die normale Handykamera öffnet die App damit aber nicht. Beide Arten von Etiketten liest die App immer.

#### Verbessert
- Die Etiketten zeigen im farbigen Bereich ein Wabenmuster in Größe echter Bienenwaben.
- Der QR-Code sitzt in der Mitte des Etiketts. Oben steht groß die Beutennummer, darunter der Name der Beute; ohne Namen steht die Nummer mittig über dem QR-Code. Der Beutentyp steht als schmale Leiste am linken Rand, von unten nach oben gelesen, und macht den QR-Code größer.
- Auch auf kleinen Etiketten bleibt der QR-Code mittig; die Nummer wird dafür kleiner.
- Die Zeile mit dem App-Symbol passt jetzt auch auf kleinere Etiketten, sie wird dafür niedriger.
- Die Ansicht einer Beute zeigt keinen QR-Code mehr; er nahm viel Platz ein und wird ohnehin vom Etikett gelesen.

### English

#### New
- Every hive type can have its own label size, for example smaller labels for mating nucs. When labels of different sizes are printed together, each size gets its own pages.
- Every hive type has its own prefix for labels in advance, such as DA- for Dadant or BK- for mating nucs. When you pick a type for labels in advance, its prefix is already filled in.
- New container types, such as bucket or barrel, with a prefix and a label size. You can give each container a type.
- In the label settings, new labels can be made readable with HiveDirector only. Their QR code is then shorter, bigger and sturdier against dirt, but the phone's normal camera does not open the app with it. The app always reads both kinds of labels.

#### Improved
- Labels show a honeycomb pattern in the coloured area, with cells the size of real honeycomb.
- The QR code sits in the middle of the label. The hive number stands large at the top with the hive's name below it; without a name the number stands centred above the QR code. The hive type is a narrow strip along the left edge, read from the bottom up, which makes the QR code bigger.
- On small labels too the QR code stays in the middle; the number gets smaller for it.
- The line with the app icon now fits smaller labels too; it is shorter there.
- The hive view no longer shows the QR code; it took much room and is read from the label anyway.

## [0.18.1] – 2026-11-06

### Deutsch

Version 0.18.0 wurde nicht veröffentlicht; 0.18.1 enthält alle ihre Neuerungen: Honigentnahme beim Volk, Schleuderungen, Behälter mit Etiketten und bearbeitbare Beutentypen.

#### Behoben
- Eine Honigentnahme zeigt beim Volk neben dem Datum, wer den Honig entnommen hat.
- Während die App den Standort des Bienenstands sucht, sagt der Bildschirmleser das an.

### English

Version 0.18.0 was not published; 0.18.1 contains everything it brought: honey removal at the colony, extractions, containers with labels and editable hive types.

#### Fixed
- A honey removal shows on the colony, next to its date, who removed the honey.
- While the app looks for the apiary's position, screen readers say so.

## [0.18.0] – 2026-11-06

### Deutsch

#### Neu
- Behälter: Unter „Mehr“ → „Honigernte“ → „Behälter“ legst du Behälter an (Eimer, Fass …), benennst sie um und löschst sie. Beim Anlegen einer Charge kannst du einen freien Behälter angeben, auch durch Scannen seines Etiketts. Mit „Behälter geleert“ wird er wieder frei, und die Charge merkt sich ihren Behälter und das Leerdatum. Die Behälter haben QR-Etiketten (auch auf Vorrat, z. B. „Eimer-001“ bis „Eimer-010“): Das Scannen öffnet die Charge im Behälter, bei einem freien Behälter eine neue Charge, und ein Etikett ohne Behälter bietet an, ihn anzulegen. Die Handykamera öffnet die App mit dem Link.
- Schleudern: In der Honigernte unter „Mehr“ siehst du oben „Noch nicht geschleudert“ mit den Entnahmen, die auf die Schleuderung warten, nach Stand sortiert. In einer Charge erfasst du mit „Schleuderung erfassen“ Datum, Person, die geschleuderten Entnahmen und die tatsächliche Menge in kg, vorbelegt mit der Schätzung der Entnahmen. Eine Charge kann mehrere Schleuderungen enthalten; ihre Summe ist die Summe der Schleuderungen. Bringen Entnahmen eine andere Sorte mit als die Charge, fragt die App, ob die Sorte der Charge geändert wird. Beim Volk steht bei einer Entnahme jetzt der Code der Charge. Löschst du eine Charge oder eine Schleuderung, warten die Entnahmen wieder auf die Schleuderung.
- Entnahmen scannen: Im Menü „⋮“ der Völkerliste (auch am Stand) und bei der Honigernte unter „Mehr“ startest du einen Durchgang für die Honigentnahme. Datum, Person und Sorte stellst du einmal ein, dann scannst du das Etikett einer Beute, gibst die vollen Waben oder die kg ein und speicherst; sofort kannst du die nächste Beute scannen. Beuten ohne Volk oder mit einem Typ ohne Entnahme melden sich mit einem Hinweis. Am Ende zeigt eine Übersicht, bei welchen Völkern du etwas entnommen hast, und „Alle rückgängig“ löscht den ganzen Durchgang. Scannst du ein Volk im selben Durchgang nochmal, auch nach anderen Völkern, kannst du seine Waben noch ändern.
- Honigentnahme am Volk: Auf der Seite des Volks erfasst du mit „Entnahme erfassen“, wie viel Honig du genommen hast, mit Datum, Person, Sorte und den vollen Waben aus dem Honigraum (halb gefüllte zählst du zusammen) oder der gewogenen Menge in kg. Die Waben stellst du mit „+“ und „−“ ein. Aus den Waben und dem Gewicht einer vollen Honigwabe des Beutentyps schätzt die App die Menge und zeigt sie schon beim Eingeben; im Feld für die gewogene Menge steht sie als Vorschlag, den du überschreiben kannst. Bei Ablegerkasten und Begattungskästchen gibt es den Knopf nicht. Die Entnahmen stehen beim Volk und im Verlauf; bearbeiten und löschen kannst du sie dort.
- Alle Beutentypen kannst du in den Einstellungen unter „Beutentypen“ bearbeiten, auch Dadant, Zander und die anderen: Name, Etikettenfarbe, ob Honig entnommen wird (bei Ablegerkasten und Begattungskästchen standardmäßig nicht) und das Gewicht einer vollen Honigwabe. „Auf Standard zurücksetzen“ macht Änderungen an einem vorgegebenen Typ rückgängig. Die Änderungen gelten auf allen Handys des Betriebs.
- Wo du Völker oder Beuten auswählen kannst, steht in der Titelleiste ein Papierkorb: Er fragt einmal mit der Anzahl nach und löscht dann alle ausgewählten Einträge oder keinen. Enthält die Auswahl Beuten mit einem Volk, wird nichts gelöscht, und die App sagt, bei wie vielen ein Volk wohnt.
- In der Völkerliste des Bereichs „Völker“ wählst du Völker jetzt wie am Bienenstand durch langes Drücken aus, auch von mehreren Ständen: Behandeln, Aufgabe, Vorlage und Wandern gelten dann für alle ausgewählten Völker. Im Menü „⋮“ wählt „Alle angezeigten wählen“ die aktiven Völker, die die Liste mit Suche und Filtern zeigt.
- Du siehst am Bienenstand, was heute schon durchgesehen ist: Ein Volk mit einer Durchsicht von heute trägt ein Häkchen, oben steht „7 von 24 heute durchgesehen“, und der Filter „Heute offen“ zeigt nur die Völker, die noch fehlen. Welches Volk du als Nächstes aufmachst, entscheidest du: antippen, Etikett scannen oder mehrere auswählen.

#### Verbessert
- In der Vorlagenliste markiert ein kleiner Blitz hinter dem Namen, welche Vorlagen Schnellaktionen sind; die Kästchen entfallen, weil sie wie eine Auswahl aussahen. Ob eine Vorlage eine Schnellaktion ist, stellst du mit dem Schalter „Als Schnellaktion anzeigen“ in der Vorlage selbst ein.
- Gleiche Dinge sind überall am gleichen Platz: Löschen steht im Bearbeiten-Formular (bei Volk und Beute nicht mehr auf der Detailseite) und fragt immer zuerst nach, auch bei Beutentypen und Ernteeinträgen. In der Völkeransicht ist nur „Durchsicht erfassen“ ein gefüllter Knopf, „Behandlung“, „Aufgabe“ und „Wandern“ sind umrandet. Speichern und Abbrechen haben in den Dialogen überall denselben Text, und die Einstellungen bestätigen das Speichern mit „Gespeichert“.
- „Etiketten auf Vorrat“ steht in der Beutenliste jetzt als kleiner Drucker in der Titelleiste und nicht mehr als Eintrag oben in der Liste.
- In der Beutenliste wählst du wie bei den Völkern: „Alle angezeigten wählen“ im Menü „⋮“, und „Etiketten drucken“ steht in einer Leiste unter der Titelleiste. Für alle Beuten eines Standes filterst du nach dem Stand und wählst alle angezeigten; Suche und Filter bleiben beim Auswählen sichtbar. „Stand wählen“ und der Knopf „Typ“ für mehrere Beuten entfallen; den Typ stellst du in der Beute selbst ein.
- Neue Bereiche unten: „Völker“ und „Stände“ sind getrennt, und jeder zeigt, was sein Name sagt. „Völker“ zeigt alle Völker nach Stand gruppiert, „Stände“ immer die Übersicht der Bienenstände, auch mit nur einem. Die Beuten findest du unter „Mehr“. Die App öffnet den Bereich, den du zuletzt benutzt hast; beim ersten Start „Völker“ (bis zu drei Stände) oder „Stände“.
- Der Scan-Knopf ist jetzt auch auf der Völkerliste eines Bienenstands da, wo du am meisten scannst, nicht nur auf den Startseiten der Bereiche.
- Das „+“ zum Anlegen eines Bienenstands steht jetzt wie überall oben rechts in der Leiste, nicht mehr als runder Knopf unten rechts.
- Die Völkerliste eines Bienenstands ist aufgeräumt: Oben stehen nur noch „Navigieren“ (bei Ständen mit Koordinaten) und „+“, alles andere (Stand bearbeiten, Stand wandern, Alle aktiven wählen, Per Scan wählen, Mit Vorlage scannen) ist im Menü „⋮“. Die Knopfreihe über der Liste entfällt.
- Im Bienenstand-Formular nehmen zwei Symbole in der Titelleiste die Position vom Handy (Standort-Symbol) oder aus der Zwischenablage (Einfügen-Symbol); die breiten Knöpfe entfallen.
- Der „Durchgang“ mit „Speichern und weiter“ ist entfallen, weil die Reihenfolge der Durchsichten am Stand deine Sache ist. Nach dem Speichern einer Durchsicht bist du wieder in der Völkerliste.

### English

#### New
- Containers: under "More" → "Honey harvest" → "Containers" you add containers (bucket, barrel …), rename and delete them. When you start a batch you can name a free container, also by scanning its label. "Container emptied" frees it again, and the batch remembers its container and the day it was emptied. Containers have QR labels (also in advance, e.g. "Eimer-001" to "Eimer-010"): scanning opens the batch in the container, for a free container a new batch, and a label without a container offers to create it. The phone's camera opens the app with the link.
- Extracting: in the honey harvest under "More", "Not extracted yet" at the top lists the removals waiting for the extraction, by apiary. In a batch, "Record extraction" takes the date, the person, the extracted removals and the real amount in kg, preset with the estimate of the removals. A batch can hold several extractions; its total is their sum. If removals bring another honey type than the batch, the app asks whether the type of the batch changes. At the colony, a removal now shows the batch code. If you delete a batch or an extraction, its removals wait for the extraction again.
- Scan removals: in the "⋮" menu of the colony list (also at an apiary) and in the honey harvest under "More" you start a run for honey removal. You set date, person and honey type once, then scan the label of a hive, enter the full combs or the kg and save; the next hive can be scanned at once. Hives without a colony or of a type without removal give a notice. At the end a summary shows which colonies you took honey from, and "Undo all" deletes the whole run. If you scan a colony again in the same run, also after other colonies, you can still change its combs.
- Honey removal at the colony: on the colony page, "Record removal" notes how much honey you took, with date, person, honey type and the full combs of the honey chamber (add up half-full ones) or the weighed amount in kg. You set the combs with "+" and "−". From the combs and the weight of a full honey comb of the hive type the app estimates the amount and shows it while you type; in the field for the weighed amount it appears as a suggestion that you can overwrite. Nucleus boxes and mating nucs have no such button. The removals show on the colony and in its history; edit and delete them there.
- You can edit every hive type in the settings under "Hive types", also Dadant, Zander and the others: name, label colour, whether honey is removed (by default not from nucleus boxes and mating nucs) and the weight of a full honey comb. "Reset to defaults" undoes the changes to a predefined type. The changes apply on all phones of the operation.
- Where you can select colonies or hives, the top bar has a trash can: it asks once with the number and then deletes all selected entries or none. If the selection holds hives with a colony, nothing is deleted and the app says how many have one.
- In the colony list of the area "Colonies" you select colonies by a long press, as at an apiary, also from several apiaries: Treat, Task, Template and Migrate then apply to all selected colonies. In the "⋮" menu, "Select all shown" selects the active colonies the list shows with its search and filters.
- At an apiary you see what is already inspected today: a colony with an inspection from today carries a tick, the top says "7 of 24 inspected today", and the filter "Open today" shows only the colonies still missing. You decide which colony to open next: tap it, scan its label or select several.

#### Improved
- In the template list, a small bolt after the name marks the templates that are quick actions; the checkboxes are gone because they looked like a selection. You set whether a template is a quick action with the switch "Show as quick action" in the template itself.
- The same things are in the same place everywhere: Delete is in the edit form (no longer on the detail page of a colony or hive) and always asks first, also for hive types and harvest entries. On the colony page only "Record inspection" is a filled button; "Treatment", "Task" and "Migrate" are outlined. Save and Cancel have the same text in all dialogs, and the settings confirm saving with "Saved".
- "Labels in advance" is now a small printer in the title bar of the hive list, no longer an entry at the top of the list.
- The hive list selects like the colonies: "Select all shown" in the "⋮" menu, and "Print labels" stands in a bar below the title bar. For all hives of an apiary you filter by the apiary and select all shown; the search and filters stay visible while selecting. "Select apiary" and the "Type" button for several hives are gone; you set the type in the hive itself.
- New areas at the bottom: "Colonies" and "Apiaries" are separate and each shows what its name says. "Colonies" shows all colonies grouped by apiary, "Apiaries" always the overview of the apiaries, even with only one. You find the hives under "More". The app opens the area you used last; at the first start "Colonies" (up to three apiaries) or "Apiaries".
- The scan button is now also on the colony list of an apiary, where you scan most, not only on the start screens of the areas.
- The "+" for a new apiary is now at the top right of the bar, like everywhere else, no longer a round button at the bottom right.
- The colony list of an apiary is tidier: the top shows only "Navigate" (for apiaries with coordinates) and "+"; everything else (edit apiary, migrate apiary, select all active, select by scan, scan with template) is in the "⋮" menu. The row of buttons above the list is gone.
- In the apiary form two symbols in the title bar take the position from the phone (location symbol) or from the clipboard (paste symbol); the wide buttons are gone.
- The "round" with "Save and next" is gone, because the order of the inspections at the apiary is up to you. After saving an inspection you are back in the colony list.

## [0.17.0] – 2026-11-05

### Deutsch

#### Neu
- Position eines Bienenstands vom Handy: „Aktuelle Position verwenden“ im Bienenstand-Formular trägt Breiten- und Längengrad ein. Der Standort wird nur auf diesen Tipp hin abgefragt, nie im Hintergrund. Vorher erklärt die App, wozu sie ihn braucht; mit nur dem ungefähren Standort weist sie darauf hin, dass die Position um einige Kilometer abweichen kann. Findet das Handy innerhalb von 30 Sekunden keine Position, sagt die App es und lässt die Koordinaten, wie sie waren.
- „Koordinaten einfügen“ im Bienenstand-Formular liest Breiten- und Längengrad aus der Zwischenablage, zum Beispiel von einem Punkt, den du in Google Maps gedrückt gehalten und dessen Koordinaten du kopiert hast.
- Orte aus einer Karten-App teilen: Teile einen Ort an HiveDirector, wähle einen Bienenstand oder einen neuen, und seine Koordinaten sind im Formular eingetragen. Das klappt bei Links, in denen die Koordinaten stehen (geo-Links, OpenStreetMap, lange Google-Maps-Adressen), und bei Kurzlinks von Google Maps: Dafür fragt die App einmal bei Google nach, wohin der Link führt (nur wenn du teilst, mit Internet). Gelingt das nicht, zeigt die App, wie du die Koordinaten kopierst.
- „Navigieren“ bei Bienenständen mit Koordinaten (in der Völkerliste und in der Übersicht): öffnet die Karten-App deiner Wahl mit dem Standort. Der Datenschutzhinweis sagt jetzt auch, wie die App mit dem Standort und mit geteilten Kurzlinks umgeht.

### English

#### New
- Position of an apiary from the phone: "Use current position" in the apiary form fills in latitude and longitude. The location is asked for only on this tap, never in the background. The app first explains why it needs it; with only the approximate location it says that the position may be off by some kilometres. If the phone finds no position within 30 seconds, the app says so and leaves the coordinates as they were.
- "Paste coordinates" in the apiary form reads latitude and longitude from the clipboard, for example from a point you pressed in Google Maps and whose coordinates you copied.
- Sharing places from a map app: share a place to HiveDirector, choose an apiary or a new one, and its coordinates are filled into the form. This works for links that contain the coordinates (geo links, OpenStreetMap, long Google Maps addresses) and for Google Maps short links: the app asks Google once where the link leads (only when you share, needs the internet). If that fails, the app shows how to copy the coordinates.
- "Navigate" for apiaries with coordinates (in the colony list and in the overview): opens the map app of your choice at the location. The privacy note now also says how the app handles the location and shared short links.

## [0.16.0] – 2026-11-05

### Deutsch

#### Neu
- Vorlagen für Behandlungen, Aufgaben und Durchsichten unter „Mehr“: anlegen, bearbeiten, löschen und in die gewünschte Reihenfolge bringen. Die Wartezeit einer Behandlungs-Vorlage trägst du selbst vom Beipackzettel ein; die App schlägt keine vor.
- Schnellaktionen: Markierst du eine Vorlage als Schnellaktion, erscheint sie als Knopf auf der Seite eines aktiven Volks, unter „Durchsicht erfassen“. Ein Tipp speichert die Behandlung, Aufgabe oder Durchsicht sofort, mit „Rückgängig“. Fehlt einer Behandlungs-Vorlage die Wartezeit, öffnet sich das ausgefüllte Formular. Mehr als vier Schnellaktionen findest du unter „Weitere Aktionen“.
- Im Durchsichtsformular füllt „Aus Vorlage füllen“ die leeren Felder mit den Werten einer Vorlage; was du schon eingetragen hast, bleibt.
- Vorlage für mehrere Völker: Wähle in der Völkerliste eines Bienenstands Völker aus und tippe auf „Vorlage“. Jedes Volk bekommt seinen Eintrag, und eine Zusammenfassung zeigt, wer ihn bekommen hat. Fehlt einer Behandlungs-Vorlage die Wartezeit, trägst du sie einmal für alle ein.
- „Mit Vorlage scannen“ (in der Vorlagenliste und im Bienenstand): Scanne Beute für Beute, und jedes Volk darin bekommt sofort seinen Eintrag, mit kurzem Vibrieren. Beuten ohne Volk und schon erfasste Völker zeigen einen Hinweis. „Alles rückgängig“ in der Zusammenfassung nimmt die Einträge zurück, außer denen, die du inzwischen geändert hast.

#### Verbessert
- Zeilen, die man antippen kann, etwa die Beute auf der Seite eines Volks oder das Volk auf der Seite einer Beute, stehen jetzt auf einer farbigen Karte mit Symbol und Pfeil.

### English

#### New
- Templates for treatments, tasks and inspections under "More": add, edit, delete and put them in the order you like. You enter the withdrawal days of a treatment template yourself from the product label; the app never suggests them.
- Quick actions: a template marked as quick action appears as a button on the page of an active colony, below "Record inspection". One tap saves the treatment, task or inspection at once, with "Undo". If a treatment template has no withdrawal days, the filled form opens instead. More than four quick actions are under "More actions".
- In the inspection form, "Fill from template" fills the empty fields with the values of a template; what you already entered stays.
- Template for several colonies: select colonies in the colony list of an apiary and tap "Template". Each colony gets its record, and a summary shows who got it. If a treatment template has no withdrawal days, you enter them once for all.
- "Scan with template" (in the template list and in an apiary): scan hive after hive, and each colony in it gets its record at once, with a short vibration. Hives without a colony and colonies already recorded show a notice. "Undo all" in the summary takes the records back, except the ones you changed meanwhile.

#### Improved
- Rows you can tap, such as the hive on a colony's page or the colony on a hive's page, now stand on a coloured card with an icon and an arrow.

## [0.15.2] – 2026-11-05

### Deutsch

#### Behoben
- Die Tastatur verdeckt Eingabefelder und den Speichern-Knopf unten auf einer Seite nicht mehr, z. B. bei den Etiketten in den Einstellungen. Solange die Tastatur offen ist, macht die Leiste unten Platz.

### English

#### Fixed
- The keyboard no longer covers fields and the save button at the bottom of a page, e.g. the labels in the settings. While the keyboard is open, the bar at the bottom makes way.

## [0.15.1] – 2026-11-05

### Deutsch

- Diese Version bringt alle Neuerungen von 0.15.0, das nicht erschienen ist: Beutentypen mit eigener Farbe, die neuen farbigen Etiketten mit Einbuchtungen für Heftzwecken und den Beutentyp beim Vorab-Druck.

### English

- This version brings everything new in 0.15.0, which was not published: hive types with their own colour, the new colourful labels with notches for thumbtacks, and the hive type when printing labels in advance.

## [0.15.0] – 2026-11-05

### Deutsch

#### Neu
- Jede Beute kann einen Typ haben: Dadant, Zander, Deutsch Normalmaß, Langstroth, Ablegerkasten, Begattungskästchen oder ein eigener Typ. Detailseite und Beutenliste zeigen ihn, und die Liste lässt sich nach Typ filtern.
- Eigene Beutentypen legst du in den Einstellungen an, benennst sie um oder löschst sie, solange keine Beute sie hat. Jedes Handy des Betriebs bekommt sie mit dem Abgleich.
- In der Beutenliste bekommen alle ausgewählten Beuten auf einmal einen Typ, oder er wird entfernt.
- Neue, farbige Etiketten: Jedes Etikett ist in der Farbe seines Beutentyps gefüllt, oben steht der Name groß, in der Mitte der QR-Code auf Weiß, darunter Nummer und auf Wunsch der Typ, unten das App-Symbol mit „Verwaltet mit HiveDirector · hivedirector.app“. An jeder Ecke ist eine weiße Einbuchtung für eine Heftzwecke. Die Schrift ist je nach Farbe schwarz oder weiß und wird bei langen Namen kleiner, bleibt aber lesbar. Eigenen Typen gibst du in den Einstellungen eine Farbe; Typzeile und App-Zeile schaltest du dort ein und aus.
- Beutenname und Beutennummer nehmen höchstens 20 Zeichen auf, eigene Beutentypen ebenso, damit sie aufs Etikett passen. Etiketten sind mindestens 40 mm groß.
- Beim Vorab-Druck von Etiketten wählst du den Beutentyp. Die Etiketten tragen seine Farbe, und beim ersten Scan ist er für die neue Beute schon ausgewählt.

### English

#### New
- Every hive can have a type: Dadant, Zander, Deutsch Normalmaß, Langstroth, nucleus box, mating nuc or an own type. The hive's detail and the hive list show it, and the list can be filtered by type.
- You add, rename and delete own hive types in the settings, deleting only while no hive has them. Every phone of the operation gets them with the sync.
- In the hive list, all selected hives get a type at once, or have it removed.
- New, colourful labels: each label is filled with the colour of its hive type, with the name in large letters at the top, the QR code on white in the middle, the number and, if you like, the type below it, and the app icon with "Managed with HiveDirector · hivedirector.app" at the bottom. Each corner has a white notch for a thumbtack. The text is black or white depending on the colour and gets smaller for long names, but stays readable. You give own types a colour in the settings, where you also switch the type line and the app line on and off.
- Hive names and numbers take at most 20 characters, as do own hive types, so they fit on the label. Labels are at least 40 mm in size.
- When printing labels in advance, you pick the hive type. The labels show its colour, and at the first scan it is already picked for the new hive.

## [0.14.1] – 2026-11-05

### Deutsch

- Diese Version bringt alle Neuerungen von 0.14.0, das nicht erschienen ist: Beute und Volk beim ersten Scan einrichten, kürzere Detailseiten mit dem neuen Verlauf und zusammengefasste Aufgaben im Tab „Fällig“.

### English

- This version brings everything new in 0.14.0, which was not published: setting up hive and colony at the first scan, shorter detail screens with the new history, and grouped tasks in the Due tab.

## [0.14.0] – 2026-11-05

### Deutsch

#### Neu
- Wer ein neues Etikett zum ersten Mal scannt, legt die Beute jetzt gleich mit ihrem Volk an: Ein neues Volk ist vorgewählt, ein Volk ohne Beute lässt sich auswählen, oder die Beute bleibt leer. Nach dem Speichern öffnet sich das Volk, bereit für die Durchsicht.
- Eine leere Beute bietet „Volk einsetzen“ an: ein neues Volk mit dieser Beute oder ein vorhandenes Volk ohne Beute ab einem Datum.
- Wo du eine Beute für ein Volk auswählst, gibt es einen Scan-Knopf: Das Etikett scannen genügt, ein unbekanntes Etikett legt die Beute dabei an.

#### Verbessert
- Die Detailseite eines Volks bleibt auch nach Jahren übersichtlich: Oben stehen die offenen Aufgaben, darunter die letzten drei Durchsichten, die laufenden und diesjährigen Behandlungen, die Ernte dieses und des letzten Jahres und die letzten drei Beuten. „Alle anzeigen“ öffnet den neuen Verlauf mit allem, was zum Volk erfasst ist, nach Jahren gegliedert.
- Die Detailseite einer Beute zeigt die letzten drei Belegungen und Bienenstände; „Alle anzeigen“ zeigt den Rest.
- Im Tab „Fällig“ stehen nur noch die Aufgaben, die in den letzten 14 Tagen erledigt wurden; „Alle erledigten anzeigen“ öffnet die ganze Liste.
- Eine Aufgabe für mehrere Völker eines Bienenstands steht im Tab „Fällig“ in einer Zeile, offen wie erledigt. Ein Tipp zeigt die einzelnen Völker; sie lassen sich einzeln oder alle auf einmal abhaken.
- Beim Etikettendruck bleibt die App auch bei vielen Etiketten bedienbar. Die Vorschau entsteht im Hintergrund, sobald du beim Eintippen von Präfix oder Bereich kurz innehältst. Bis sie fertig ist und während das PDF erstellt wird, zeigt die App das an, und Teilen und Speichern warten so lange.

#### Behoben
- Ein Volk ohne Namen zeigt die Beute nicht mehr als leer an, und in ihrem Verlauf steht es nicht mehr als gelöscht.

### English

#### New
- Scanning a new label for the first time now sets up the hive together with its colony: a new colony is preselected, a colony without a hive can be picked, or the hive stays empty. After saving, the colony opens, ready for the inspection.
- An empty hive offers "Put in colony": a new colony in this hive, or an existing colony without a hive from a date.
- Wherever you pick a hive for a colony, there is a scan button: scanning the label is enough, and an unknown label creates the hive on the way.

#### Improved
- A colony's detail stays clear after years of records: the open tasks come first, then the latest three inspections, the treatments running or started this year, the harvest of this and last year and the latest three hives. "Show all" opens the new history with everything recorded for the colony, by year.
- A hive's detail shows the latest three placements and apiaries; "Show all" shows the rest.
- The Due tab lists only the tasks done in the last 14 days; "Show all done" opens the full list.
- A task for several colonies of one apiary is one row in the Due tab, open and done. A tap shows the single colonies, which can be ticked one by one or all at once.
- Printing labels keeps the app responsive, also with many labels. The preview is prepared in the background as soon as you pause typing the prefix or range. Until it is ready, and while the PDF is created, the app shows that it is working, and sharing and saving wait for it.

#### Fixed
- A colony without a name no longer makes its hive look empty, and it no longer shows as deleted in the hive's history.

## [0.13.0] – 2026-11-04

### Deutsch

#### Neu
- Auf Tablets und Chromebooks stehen die Bereiche in einer Leiste am linken Rand, mit dem Scan-Knopf oben. Listen, Formulare und Detailseiten bleiben angenehm schmal und mittig, statt sich über die ganze Breite zu ziehen. Beim Drehen, beim Ändern der Fenstergröße oder im geteilten Bildschirm bleibt alles offen, auch was du gerade eingibst.

#### Verbessert
- Ein Sync, bei dem sich nichts geändert hat, ist jetzt viel schneller: Die App erkennt die Sync-Datei wieder und muss sie nicht neu einlesen.

#### Behoben
- Im Durchgang führt „Speichern und weiter“ wieder zum nächsten Volk. Bisher sprang es eines weiter und zählte das übersprungene Volk als durchgesehen.
- „Das bin ich“ und „Noch im Betrieb“ bei den Personen sowie die Hintergrundfarben in den Einstellungen schaltest du jetzt mit einem Tipp auf die ganze Zeile um, nicht nur auf das kleine Kästchen oder den Schalter.

### English

#### New
- On tablets and Chromebooks the areas sit in a rail at the left edge, with the scan button at its top. Lists, forms and detail pages stay at a comfortable width in the middle instead of stretching across the screen. Turning the tablet, resizing the window or using split screen keeps everything open, including what you are typing.

#### Improved
- A sync where nothing changed is much faster now: the app recognises the sync file and does not read it in again.

#### Fixed
- In a round, "Save and next" leads to the next colony again. Before, it jumped one further and counted the skipped colony as inspected.
- "This is me" and "Still working in the operation" for people, and the wallpaper colours in the settings, now change with a tap anywhere on the row, not only on the small checkbox or switch.

## [0.12.0] – 2026-11-02

### Deutsch

#### Neu
- Unter „Mehr“ → „Personen“ trägst du ein, wer im Betrieb arbeitet. Wer nicht mehr dabei ist, markierst du als „nicht mehr im Betrieb“: Die Person wird nicht mehr angeboten, bleibt aber bei ihren Einträgen stehen.
- „Das bin ich“: Jedes Handy merkt sich, wer es benutzt. Neue Durchsichten, Behandlungen und Aufgaben bekommen diese Person, du kannst sie jeweils ändern. Die Verläufe zeigen neben dem Datum, wer es war.
- Aus Erinnerungen werden Aufgaben: Eine Aufgabe kann zu einem Volk oder zu einem ganzen Bienenstand gehören und eine zuständige Person haben. „Fällig“ zeigt Stand und Person dazu.
- „Nur meine“ in „Fällig“ zeigt nur deine Aufgaben und die ohne Person; Durchsichten und Wartezeiten bleiben immer sichtbar. Die tägliche Benachrichtigung hält sich daran.
- Durchgang durch einen Stand: In der Völkerliste eines Stands startest du einen Durchgang. Die App öffnet Volk für Volk nach Beutennummer eine neue Durchsicht und zeigt, wo du bist („Volk 7 von 24“). „Speichern und weiter“ und „Überspringen“ führen zum nächsten Volk; scannst du eine Beute des Stands, springt der Durchgang zu ihrem Volk. Am Ende siehst du, welche Völker durchgesehen und welche übersprungen wurden.
- Mehrere Völker auf einmal: In der Völkerliste eines Stands wählst du Völker mit langem Drücken und Tippen aus, alle aktiven auf einmal oder per Scan Beute für Beute; jedes gescannte Volk bestätigt eine kurze Vibration. Für die Auswahl erfasst du eine Behandlung oder eine Aufgabe mit einem einzigen Formular; jedes Volk bekommt seinen eigenen Eintrag. Die Wartezeit gibst du dabei einmal ein, vorbelegt ist sie nie.
- Die QR-Codes auf den Etiketten sind jetzt Links: Die normale Handykamera öffnet HiveDirector direkt mit dieser Beute, ohne dass du zuerst die App öffnest. Etiketten von früher werden nicht mehr erkannt, drucke sie neu.
- Wandern: In der Völkerliste eines Stands wanderst du mit dem ganzen Stand oder mit den ausgewählten Völkern, im Beuten-Detail mit einer einzelnen Beute. Du wählst einen bestehenden oder neuen Bienenstand und das Datum; die Beuten ziehen mit ihren Völkern um. Kamen alle Beuten am selben Tag vom selben Stand, steht „Zurück nach …“ schon bereit.
- Jede Beute zeigt, an welchen Bienenständen sie wann stand. Durchsichten, Behandlungen und Ernten zeigen den Stand, an dem das Volk an jenem Tag stand.

#### Verbessert
- Den Bienenstand einer Beute änderst du jetzt durch Wandern mit Datum, nicht mehr im Formular der Beute; so bleibt ihr Verlauf erhalten.
- Die Datenschutzerklärung steht jetzt unter hivedirector.app/privacy und nennt Personen, Aufgaben und die Webseite der QR-Links; der Hinweis unter „Über“ erwähnt die Webseite.
- Die Sync-Datei hat ein neues Format für Personen, Aufgaben und die Bienenstände der Beuten. Die Datei von Version 0.11 wird gelesen und umgestellt; Handys mit 0.11 bitten danach um ein Update.

### English

#### New
- Under "More" → "People" you enter who works in the operation. Mark someone who has left as "no longer in the operation": they are not offered any more but stay on their records.
- "This is me": each phone remembers who uses it. New inspections, treatments and tasks get this person, which you can change for each of them. The histories show who it was next to the date.
- Reminders become tasks: a task can belong to a colony or to a whole apiary and have a person in charge. "Due" shows the apiary and person with it.
- "Only mine" in "Due" shows only your tasks and those without a person; inspections and withdrawal periods always stay visible. The daily notification follows it.
- Rounds through an apiary: start a round in the colony list of an apiary. The app opens a new inspection colony by colony in hive number order and shows where you are ("Colony 7 of 24"). "Save and next" and "Skip" lead to the next colony; scanning a hive of the apiary jumps to its colony. At the end you see which colonies were inspected and which were skipped.
- Many colonies at once: in the colony list of an apiary, select colonies with a long press and taps, all active ones at once, or by scanning hive after hive; a short vibration confirms each scanned colony. For the selection, one form records a treatment or a task, and each colony gets its own record. You enter the withdrawal period once; it is never filled in for you.
- The QR codes on the labels are links now: the phone's normal camera opens HiveDirector right at that hive, without opening the app first. Older labels are no longer recognised; print them again.
- Migrating: in the colony list of an apiary, migrate the whole apiary or the selected colonies; in the hive detail, a single hive. Pick an existing or a new apiary and the date; the hives move with their colonies. When all hives came from the same apiary on the same day, "Back to …" is already picked.
- Every hive shows at which apiaries it stood and when. Inspections, treatments and harvests show the apiary where the colony stood that day.

#### Improved
- You now change a hive's apiary by migrating it on a date, no longer in the hive's form, so its history is kept.
- The privacy policy is now at hivedirector.app/privacy and covers people, tasks and the website of the QR links; the note under "About" mentions the website.
- The sync file has a new format for people, tasks and the apiaries of the hives. The file of version 0.11 is read and converted; phones with 0.11 then ask for an update.

## [0.11.0] – 2026-11-02

### Deutsch

#### Neu
- Neuer Bereich „Stände“ unten: eine Übersicht aller Bienenstände mit der Zahl der Völker, überfälligen Durchsichten und laufenden Wartezeiten, Stände mit Überfälligem zuerst. Ein Tipp zeigt die Völker des Stands, von dort bearbeitest du den Stand. Die Übersicht führt auch zu allen Völkern und allen Beuten. Wer nur einen Stand hat, landet wie bisher direkt bei den Völkern.
- Völker- und Beutenliste haben ein Suchfeld und einen Filter nach Bienenstand.
- Ein Volk braucht keinen Namen mehr: Ohne Namen zeigt die App es unter der Nummer seiner Beute.
- „Fällig“ fasst die Durchsichten eines Bienenstands in einer Zeile zusammen, mit der Zahl der Völker und dem frühesten Datum; ein Tipp zeigt die Völker. Jede Gruppe zeigt, wie viel sie enthält, und „Fällig“ lässt sich nach Bienenstand filtern.
- Beim Etikettendruck wählst du mit einem Tipp alle aktiven Beuten eines Bienenstands aus.

#### Verbessert
- Nummern und Namen werden so sortiert, wie man sie liest: V-2 vor V-10. Innerhalb eines Stands stehen die Völker nach Beutennummer.
- Statt einer Benachrichtigung pro fälligem Eintrag kommt nur noch eine am Tag, die alles zusammenfasst, etwa „12 Durchsichten an 2 Ständen · 1 Wartezeit endet“. Ein Tipp öffnet „Fällig“.
- Lange Auswahllisten für Beuten, Völker und Stände öffnen sich sofort und haben ein Suchfeld.
- HiveDirector bleibt auch mit Hunderten Bienenständen und Tausenden Völkern schnell: Listen und „Fällig“ bauen sich im Hintergrund auf, die App reagiert dabei weiter.
- Die Synchronisation geht viel schneller und überträgt nur noch einen Bruchteil der Daten: Die Sync-Datei ist jetzt komprimiert und wird nur geschrieben, wenn sich etwas geändert hat. Sie heißt jetzt `hivedirector-bees.json.gz`; die alte Datei `hivedirector-sync.json` wird nicht mehr gelesen, deine Einträge auf dem Handy bleiben erhalten.

### English

#### New
- New area "Apiaries" at the bottom: an overview of all apiaries with the number of colonies, overdue inspections and running withdrawal periods, apiaries with something overdue first. A tap shows the colonies of the apiary, from where you edit the apiary. The overview also leads to all colonies and all hives. With only one apiary you land on the colonies as before.
- The colony and hive lists have a search field and a filter by apiary.
- A colony no longer needs a name: without one, the app shows it by the number of its hive.
- "Due" puts the inspections of one apiary in one row, with the number of colonies and the earliest date; a tap shows the colonies. Each group shows how many items it holds, and "Due" can be filtered by apiary.
- When printing labels, one tap selects all active hives of an apiary.

#### Improved
- Numbers and names are sorted the way you read them: V-2 before V-10. Within an apiary, colonies are sorted by hive number.
- Instead of one notification per due item there is one a day that sums everything up, e.g. "12 inspections at 2 apiaries · 1 withdrawal period ends". A tap opens "Due".
- Long pickers for hives, colonies and apiaries open at once and have a search field.
- HiveDirector stays fast with hundreds of apiaries and thousands of colonies: lists and "Due" are built in the background while the app keeps responding.
- Sync is much faster and transfers only a fraction of the data: the sync file is now compressed and only written when something changed. It is now called `hivedirector-bees.json.gz`; the old file `hivedirector-sync.json` is no longer read, your records on the phone stay.

## [0.10.1] – 2026-11-02

### Deutsch

#### Neu
- Version 0.10.0 ist nicht erschienen; diese Version bringt ihren Fehlerbericht unter „Mehr“ → „Über“: HiveDirector merkt sich auf dem Handy, was schiefgegangen ist und welche Schritte davor kamen, ohne Inhalte deiner Einträge. Du kannst den Bericht ansehen, mit dem Entwickler teilen oder löschen.

### English

#### New
- Version 0.10.0 was not released; this version brings its error report under "More" → "About": HiveDirector notes on the phone what went wrong and the steps before it, without content of your records. You can look at the report, share it with the developer or delete it.

## [0.10.0] – 2026-11-02

### Deutsch

#### Neu
- Unter „Mehr“ → „Über“ gibt es einen Fehlerbericht: HiveDirector merkt sich auf dem Handy, was schiefgegangen ist und welche Schritte davor kamen, ohne Inhalte deiner Einträge. Du kannst den Bericht ansehen, ihn mit dem Entwickler teilen, etwa per E-Mail, oder löschen. Die App verschickt ihn nie von selbst.

### English

#### New
- "More" → "About" now has an error report: HiveDirector notes on the phone what went wrong and the steps before it, without content of your records. You can look at the report, share it with the developer, e.g. by e-mail, or delete it. The app never sends it by itself.

## [0.9.0] – 2026-11-01

### Deutsch

#### Neu
- HiveDirector zeigt sich in eigenen Honigfarben. Wer lieber die Farben des Hintergrundbilds hat, schaltet sie unter „Mehr“ → „Einstellungen“ ein.
- Die Völkerliste zeigt jedes Volk als Karte: die Königin als farbiger Kreis mit ihrem Jahr, wann die letzte Durchsicht war, die Stärke und Hinweise auf eine laufende Wartezeit oder eine fällige Durchsicht.
- „Fällig“ ordnet alles nach „Überfällig“, „Diese Woche“ und „Später“, mit einem Symbol je Art und dem Datum samt Wochentag.
- Die Seite eines Volks beginnt mit Königin, Beute, Bienenstand und Status auf einen Blick; die Angaben darunter stehen in zwei Spalten.
- „Mehr“ hat jetzt eine Titelleiste wie die anderen Bereiche.
- Unter „Mehr“ → „Einstellungen“ wählst du, ob HiveDirector hell, dunkel oder wie das System aussieht – etwa hell in der Sonne am Bienenstand.

#### Behoben
- Im Querformat reicht die Titelleiste bis an den Rand, und die Liste unter „Mehr“ lässt sich scrollen, sodass alle Einträge erreichbar sind.

### English

#### New
- HiveDirector comes in its own honey colours. If you prefer the colours of your wallpaper, switch them on under "More" → "Settings".
- The colony list shows each colony as a card: the queen as a coloured circle with her year, when the latest inspection was, the strength, and notes on a running withdrawal period or a due inspection.
- "Due" sorts everything into "Overdue", "This week" and "Later", with an icon per kind and the date with its weekday.
- A colony's page starts with its queen, hive, apiary and status at a glance; the facts below stand in two columns.
- "More" now has a title bar like the other tabs.
- Under "More" → "Settings" you choose whether HiveDirector looks light, dark or like the system – light in the sun at the apiary, for example.

#### Fixed
- In landscape the title bar reaches the edge of the screen, and the list under "More" scrolls, so every entry can be reached.

## [0.8.0] – 2026-11-01

### Deutsch

#### Neu
- Eigenes App-Symbol: eine Beute auf Honiggelb, ab Android 13 auch passend zu den Farben deines Designs.
- „Mehr“ → „Über HiveDirector“ zeigt die Version, die Lizenz, was mit deinen Daten geschieht und welche Bibliotheken anderer Anbieter die App unter welcher Lizenz enthält.

#### Verbessert
- Beim Umzug auf ein neues Handy und in der Android-Sicherung kommen alle Einträge und Einstellungen mit. Den Ordner für die Synchronisation wählst du auf dem neuen Handy neu, so bleiben die beiden Handys für die Synchronisation getrennt.
- Einheitlichere Texte: Fehlermeldungen sprechen dich durchgehend an, und die Hinweise der Synchronisation verwenden dieselben Begriffe wie der Rest der App.

#### Behoben
- Passt nur ein Etikett auf die Seite, steht in den Einstellungen jetzt „1 Etikett pro Seite“.

### English

#### New
- Its own app icon: a hive on honey yellow, from Android 13 on also in the colours of your theme.
- "More" → "About HiveDirector" shows the version, the license, what happens with your data and which third-party libraries the app contains under which license.

#### Improved
- Moving to a new phone and Android's backup carry all records and settings. On the new phone you choose the sync folder again, so the two phones stay apart for the sync.
- More consistent wording in messages and sync notices.

#### Fixed
- When only one label fits on the page, the settings now say "1 label per page".

## [0.7.0] – 2026-11-01

### Deutsch

#### Neu
- Synchronisation: Unter „Mehr“ → „Synchronisation“ wählst du einen Ordner, z. B. in Google Drive, Nextcloud oder OneDrive. Alle Handys und Tablets, die denselben Ordner nutzen, sehen dieselben Daten, auch mehrere Imker eines Betriebs. Ein Konto ist nicht nötig, und ohne Ordner arbeitet die App wie bisher nur auf dem Handy.
- Die App synchronisiert beim Öffnen, 5 Sekunden nach einer Änderung und auf Knopfdruck. Die Seite zeigt Ordner, letzte Synchronisation und Status.
- Haben zwei Geräte denselben Eintrag geändert oder wurde ein Eintrag gelöscht und anderswo noch geändert, sagt dir die App, welcher Eintrag betroffen ist. Wird ein gelöschtes Volk oder eine gelöschte Charge anderswo noch geändert, kommen sie samt ihren Einträgen zurück.
- Die Hinweise der letzten Synchronisation bleiben auf der Seite, bis die nächste sie ersetzt. Solange du sie nicht gelesen hast, zeigt „Mehr“ einen Punkt.
- Zwei Beuten mit derselben Nummer, die über die Synchronisation entstehen, bleiben beide erhalten und zeigen eine Warnung.
- Ist der Ordner nicht mehr erreichbar, die Sync-Datei beschädigt oder von einer neueren App-Version, sagt die App das und lässt deine Daten unverändert.

### English

#### New
- Sync: under "More" → "Sync" you choose a folder, for example in Google Drive, Nextcloud or OneDrive. All phones and tablets that use the same folder see the same data, also several beekeepers of one operation. No account is needed, and without a folder the app works on the phone only, as before.
- The app syncs when you open it, 5 seconds after a change and when you tap "Sync now". The page shows the folder, the last sync and the state.
- When two devices changed the same record, or a record was deleted and changed elsewhere, the app tells you which record. A deleted colony or batch that was changed elsewhere comes back with its records.
- The notices of the last sync stay on the page until the next sync replaces them. While you have not read them, "More" shows a dot.
- Two hives with the same number that arise through sync are both kept and show a warning.
- When the folder cannot be reached, the sync file is damaged or comes from a newer app version, the app says so and leaves your data unchanged.

## [0.6.0] – 2026-11-01

### Deutsch

#### Neu
- QR-Etiketten drucken: In der Beutenliste lange auf eine Beute drücken, weitere antippen, dann „Etiketten drucken“. Die App erstellt ein PDF mit QR-Code und Namen jeder Beute zum Teilen oder Speichern.
- Gedruckt wird auf normalem A4-Papier. Die Etiketten liegen Kante an Kante, ein Schnitt trennt zwei Nachbarn. Auseinanderschneiden, mit Abstand auf die Laminierfolie legen, laminieren und mit Folienrand ausschneiden, dann zum Beispiel mit Heftzwecken an der Beute befestigen.
- Etiketten auf Vorrat: für Beuten, die es noch nicht gibt, z. B. V-001 bis V-024. Die Beute wird angelegt, wenn du ihr Etikett zum ersten Mal scannst. Ist die Nummer inzwischen vergeben, legt die App nichts an und sagt dir, welche Beute sie hat.
- Etikettengröße, Seitenrand und Abstand stellst du in den Einstellungen ein. Die App setzt so viele Etiketten auf eine Seite, wie passen.
- Beute scannen: Der Scan-Knopf öffnet die Kamera. Lebt ein Volk in der Beute, öffnet sich das Volk mit „Durchsicht erfassen“ ganz oben, sonst die Beute. Erkannt wird auf dem Handy, ohne Internet.
- Bevor Android nach der Kamera fragt, erklärt die App, wozu sie sie braucht.

### English

#### New
- Print QR labels: in the hive list, long-press a hive, tap more, then "Print labels". The app creates a PDF with the QR code and name of each hive to share or save.
- The labels are printed on plain A4 paper, edge to edge, so one cut separates two neighbours. Cut them apart, spread them on the laminating pouch, laminate them and cut them out with a foil margin, then fix them to the hive, for example with thumbtacks.
- Labels in advance: for hives that do not exist yet, e.g. V-001 to V-024. The hive is created when you scan its label for the first time. If the number has been taken meanwhile, the app creates nothing and tells you which hive has it.
- Label size, page margin and gap are set in the settings. The app puts as many labels on a page as fit.
- Scan a hive: the scan button opens the camera. If a colony lives in the hive, its page opens with "Record inspection" at the top, otherwise the hive opens. Codes are read on the phone, without internet.
- Before Android asks for the camera, the app explains why it needs it.

## [0.5.0] – 2026-11-01

### Deutsch

#### Neu
- Honigernte unter „Mehr“: Jede Schleuderung ist eine Charge mit Chargennummer und Schleuderdatum, auf Wunsch mit Schleuder, Honigsorte und Notizen. Eine Chargennummer gibt es nur einmal. Die Liste zeigt die Chargen, die neueste zuerst, mit der Gesamtmenge.
- In einer Charge trägst du die Mengen in kg ein, mit Komma oder Punkt, je Volk oder für die ganze Schleuder. Mit „Speichern und nächster“ erfasst du viele Völker hintereinander.
- Die Seite eines Volks zeigt seine Honigernte pro Charge und pro Jahr.

### English

#### New
- Honey harvest under "More": each extraction is a batch with a batch code and an extraction date, optionally with extractor, honey type and notes. Each batch code is used only once. The list shows the batches, newest first, with their total.
- In a batch you enter the amounts in kg, with a comma or a point, per colony or for the whole extractor. "Save and next" lets you enter many colonies one after another.
- A colony's page shows its honey harvest per batch and per year.

## [0.4.0] – 2026-11-01

### Deutsch

#### Neu
- Behandlungen erfassen: auf der Seite eines Volks „Behandlung erfassen“ tippen. Beginn, Mittel und Wartezeit laut Packungsbeilage sind nötig, Ende, Dosis und Notizen freiwillig. Die Wartezeit ist leer, bis du sie selbst einträgst.
- Solange eine Wartezeit läuft, zeigt die Seite des Volks deutlich „Wartezeit bis …“. Gezählt wird ab dem Ende der Behandlung, ohne Ende ab dem Beginn.
- Eigene Erinnerungen, zum Beispiel „Honigraum aufsetzen“: mit Titel und Datum, auf Wunsch für ein Volk und mit Notizen. Abgehakte Erinnerungen stehen getrennt unter „Erledigt“ und lassen sich wieder öffnen.
- Der Tab „Fällig“ zeigt alles, was ansteht: die nächste Durchsicht jedes aktiven Volks, das Ende von Wartezeiten und deine Erinnerungen, nach Datum sortiert, Überfälliges zuerst.
- Benachrichtigungen: Am Tag, an dem etwas fällig ist, meldet die App jede Durchsicht, jedes Ende einer Wartezeit und jede Erinnerung einzeln, zur Uhrzeit aus den Einstellungen (anfangs 8:00). Ein Tipp öffnet das Volk oder die Erinnerung. Alles läuft auf dem Handy, ohne Server.
- Bevor Android nach der Erlaubnis für Benachrichtigungen und Wecker fragt, erklärt die App, wozu sie sie braucht. Ohne Erlaubnis siehst du alles Fällige weiterhin im Tab „Fällig“.
- Einstellungen unter „Mehr“: Uhrzeit der Benachrichtigungen, Durchsichtsintervall nach Saison mit frei wählbaren Zeiträumen und der Stand der Erlaubnisse.

### English

#### New
- Record treatments: tap "Record treatment" on a colony's page. Start date, product and the withdrawal period from the product label are needed; end date, dose and notes are optional. The withdrawal period stays empty until you enter it yourself.
- While a withdrawal period runs, the colony's page clearly shows "Withdrawal period until …". It is counted from the end of the treatment, or from its start without an end date.
- Your own reminders, for example "Add honey super": with a title and a date, optionally for a colony and with notes. Ticked-off reminders are listed apart under "Done" and can be opened again.
- The Due tab shows everything coming up: the next inspection of every active colony, the ends of withdrawal periods and your reminders, sorted by date, overdue first.
- Notifications: on the day something is due, the app reports each inspection, each end of a withdrawal period and each reminder on its own, at the time from the settings (8:00 at first). A tap opens the colony or the reminder. Everything runs on the phone, without a server.
- Before Android asks for permission to show notifications and set alarms, the app explains why it needs them. Without the permission, everything due still shows in the Due tab.
- Settings under "More": time of notifications, inspection interval by season with periods of your choice, and the state of the permissions.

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
