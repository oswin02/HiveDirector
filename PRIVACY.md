# HiveDirector – Datenschutzerklärung / Privacy Policy

Stand / Effective: 2026-12-04

[Deutsch](#deutsch) · [English](#english)

## Deutsch

### Verantwortlicher
Oswald Pitscheider, Bachtröglweg 55, 39050 Völs am Schlern, Italien, hivedirector@proton.me

### Kurz gesagt
HiveDirector hat kein Konto, keinen eigenen Server und keine Werbung. Der Entwickler erhält keine deiner Daten. Was du in der App erfasst, bleibt auf deinem Gerät, in einem Ordner, den du selbst für die Synchronisation wählst, und in der Android-Sicherung deines Google-Kontos.

### Welche Daten die App verarbeitet
- **Deine Einträge:** Bienenstände (auch Ort und Koordinaten, wenn du sie eingibst), Beuten, Völker, Durchsichten, Behandlungen, Aufgaben und Ernten. Sie werden in einer Datenbank auf deinem Gerät gespeichert.
- **Personen:** die Namen der Personen, die du unter „Personen“ einträgst, und wer welche Durchsicht, Behandlung oder Aufgabe erledigt hat. Trägst du Mitarbeiter ein, informiere sie darüber.
- **Person dieses Geräts:** welche Person das Gerät benutzt („Das bin ich“). Sie bleibt auf dem Gerät.
- **Einstellungen:** z. B. Uhrzeit der Benachrichtigungen, Durchsichtsintervalle und Etikettenformat, auf deinem Gerät.
- **Geräte-ID:** eine zufällige Kennung, die die App bei der ersten Nutzung erzeugt. Sie dient nur dazu, bei der Synchronisation Änderungen deiner Geräte auseinanderzuhalten. Sie wird nicht aus Hardware- oder Kontodaten abgeleitet.

### Synchronisation (freiwillig)
Wenn du einen Ordner wählst, schreibt die App deine Einträge, die Personen und die Geräte-ID komprimiert in die Datei `hivedirector-bees.json.gz` in diesem Ordner. Wo der Ordner liegt, entscheidest du, z. B. auf dem Gerät, in Google Drive, Nextcloud oder OneDrive. Für die Daten dort gelten die Bedingungen deines Speicheranbieters. Alle, mit denen du den Ordner teilst, sehen die Daten.

### Android-Sicherung
Android kann die Einträge und Einstellungen in der Sicherung deines Google-Kontos speichern und beim Wechsel auf ein neues Gerät übertragen. Die Geräte-ID, der Sync-Ordner und die Person dieses Geräts sind davon ausgenommen. Du kannst die Sicherung in den Android-Einstellungen abschalten. Es gelten die Bedingungen von Google.

### Kamera
Die Kamera wird zum Scannen der QR-Etiketten und für Fotos verwendet. Die Erkennung läuft auf dem Gerät. Die Bilder des Scanners werden weder gespeichert noch übertragen. Fotos für Inspektionen und Belege nimmst du auf Tipp mit der Kamera in der App auf, mit derselben Kameraberechtigung; ML Kit von Google ist daran nicht beteiligt.

### Fotos und Belege
Fotos, die du einer Inspektion hinzufügst, und Belege, die du dem Kauf eines Arzneimittels anhängst, werden verkleinert (Fotos auf 1600 Pixel, ohne die Angaben, die die Kamera hinzufügt, etwa Zeit und Ort) und im Speicher der App auf deinem Gerät aufbewahrt. Nutzt du die Synchronisation, werden sie zusätzlich in den Ordner `attachments` neben der Sync-Datei im gewählten Ordner geschrieben, damit deine anderen Geräte sie sehen. Die App sendet sie an niemanden. Ohne Sync-Ordner gehen sie mit dem Handy verloren, sofern die Android-Sicherung sie nicht mitnimmt. Wird ein Foto oder Beleg gelöscht, wird seine Datei vom Handy und nach einer Woche aus dem Sync-Ordner entfernt.

### Arbeitszeiten und Fahrten
Im Bereich Business kannst du Arbeitszeiten pro Person und Fahrten mit einem Fahrzeug erfassen. Sie bleiben auf deinem Gerät und, wenn du die Synchronisation nutzt, in einer Datei pro Person (`hivedirector-person-<person>.json.gz`) in einem Ordner, den du für diese Person wählst; die Fahrzeuge sind Teil der normalen Sync-Datei. Die Datei einer Person können nur die lesen, denen du diesen Ordner in deiner Speicher-App freigibst. Die App erfasst nur, was eingetragen oder mit der Stoppuhr gestartet wird, keinen Standort und keine Uhrzeiten außer bei der Stoppuhr. Die App sendet diese Daten an niemanden. Erfasst du die Stunden von Mitarbeitern, musst du sie unter Umständen darüber informieren und die Nutzung dieser Aufzeichnungen mit ihnen vereinbaren; das kann die App nicht für dich tun.

### Betriebsordner: Buchungen, Lager, Verkäufe
Im Bereich Business erfasst du Buchungen mit Belegen, den Lagerbestand von Material sowie Produkte, Kunden und Verkäufe. Sie bleiben auf deinem Gerät und, wenn du die Synchronisation nutzt, in einer eigenen Datei (`hivedirector-business.json.gz`) in dem Betriebsordner, den du wählst; die Belege liegen als Dateien daneben. Diesen Ordner können alle lesen und ändern, denen du ihn in deiner Speicher-App freigibst, zum Beispiel die Mitarbeiter des Betriebs. Namen, Adressen und Telefonnummern von Kunden bleiben, wenn du sie einträgst, auf deinem Gerät und im Betriebsordner und nirgends sonst; die App sendet sie an niemanden. Die App erstellt keine Rechnungen. Du bist dafür verantwortlich, dass du diese Angaben aufbewahren darfst, und informierst die Kunden darüber.

### Kontakte der Bienenstände
Trägst du zu einem Bienenstand den Namen und die Telefonnummer einer anderen Person ein, etwa des Besitzers des Grunds, bleiben sie auf deinem Gerät und, wenn du die Synchronisation nutzt, in der Sync-Datei im gewählten Ordner, und nirgends sonst; die App sendet sie an niemanden. Übernimmst du einen Kontakt aus dem Telefonbuch, liest die App nur den einen Eintrag, den du in der Auswahl von Android wählst, ohne Berechtigung für die übrigen Kontakte. Ein Tipp auf die Nummer öffnet die Telefon-App mit der Nummer; die App ruft nicht selbst an. Du bist dafür verantwortlich, dass du diese Angaben aufbewahren darfst, und informierst die Person darüber.

Dasselbe gilt für den Namen und die Telefonnummer der Leitung einer Belegstelle, die du im Bereich Zucht einträgst: Sie bleiben auf deinem Gerät und, wenn du die Synchronisation nutzt, in der Sync-Datei im gewählten Ordner, und nirgends sonst.

### Standort
Den Standort deines Handys nimmt die App nur auf, wenn du dafür tippst („Aktuelle Position verwenden“ oder „Bienenstand in der Nähe“), nie im Hintergrund. Öffnest du die Karte für einen Bienenstand ohne Position und hast du die Standortberechtigung schon erteilt, liest die App die letzte bekannte Position, nur um den Kartenausschnitt zu wählen. Er wird nur als Koordinaten des Bienenstands gespeichert und verlässt das Handy nur als Teil des Bienenstands im Sync-Ordner (siehe Synchronisation) und in der Android-Sicherung. Die App sendet den Standort an niemanden. Koordinaten, die du aus einer Karten-App einfügst oder an die App teilst, liest die App aus dem Text; dafür ruft sie nichts aus dem Internet ab. Teilst du einen Kurzlink von Google Maps (`maps.app.goo.gl`) an die App und stehen im Text keine Koordinaten, fragt die App bei diesem Link nach, wohin er führt (höchstens fünf Weiterleitungen, nur zu Adressen von Google), und liest daraus die Koordinaten. Google sieht dabei die IP-Adresse deines Handys und den Link; es gelten die Bedingungen von Google. Die App sendet dabei keine Einträge und keine Angaben über dich. Mit „Navigieren“ übergibt die App die Koordinaten und den Namen des Bienenstands an die Karten-App deiner Wahl; dort gelten deren Bedingungen.

### Karte
Öffnest du die Karte, lädt die App die Kartenbilder (Kacheln) für den gezeigten Ausschnitt vom Server der OpenStreetMap Foundation (`tile.openstreetmap.org`), nur solange die Karte offen ist und nie im Voraus. Der Server sieht den gezeigten Ausschnitt, die IP-Adresse deines Handys, den Namen und die Version der App und die Webseite `hivedirector.app`. Die Position deines Handys, deine Einträge und Angaben über dich sendet die App nicht. Die Kacheln bleiben bis höchstens 100 MB nur auf diesem Handy (nicht im Sync-Ordner, nicht in der Android-Sicherung); du kannst sie in den Einstellungen löschen. Es gelten die Bedingungen und die Datenschutzerklärung der OpenStreetMap Foundation.

### Wetterdaten
Für die Grünland-Temperatursumme holt die App die Temperaturen der Wetterstationen, die du gewählt hast, beim Open Data Hub Südtirols (`mobility.api.opendatahub.com`, NOI Techpark). Sie tut das nur, wenn du den Bildschirm öffnest, nie im Hintergrund. Eine Anfrage enthält die Kennung der Station und das Datum; der Hub sieht dabei die IP-Adresse deines Handys. Die App sendet keine Einträge, keine Bienenstände, keine Koordinaten und keine Geräte-ID; die nächsten Stationen zu deinen Bienenständen berechnet sie auf dem Handy. Die geladenen Tageswerte bleiben nur auf diesem Handy (nicht im Sync-Ordner, nicht in der Android-Sicherung); du kannst sie in den Einstellungen löschen. Für den Hub gelten seine Bedingungen.

### QR-Etiketten und die Webseite hivedirector.app
Ein QR-Etikett enthält einen Link auf `hivedirector.app` mit der Kennung und der Nummer der Beute. Ist HiveDirector installiert, öffnet Android den Link direkt in der App; dabei wird nichts übertragen. Android prüft dazu gelegentlich die Datei `hivedirector.app/.well-known/assetlinks.json`, ohne Angaben über dich. Öffnest du den Link auf einem Gerät ohne App, lädt dein Browser die Webseite. Sie wird über GitHub Pages (GitHub Inc.) und Cloudflare (Cloudflare Inc.) ausgeliefert, die dabei wie jeder Webserver deine IP-Adresse, Browserangaben und den aufgerufenen Link mit Kennung und Nummer der Beute verarbeiten, für den Betrieb und die Sicherheit der Seite. Die Webseite setzt keine Cookies und hat keine Analyse. Der Entwickler wertet diese Angaben nicht aus.

### Google ML Kit
Zum Erkennen der QR-Codes nutzt die App die Bibliothek ML Kit von Google. Die App verwendet sie erst, nachdem du vor dem ersten Scan zugestimmt hast; ohne Zustimmung bleibt die Kamera aus, und alle anderen Teile der App funktionieren weiter. Die Zustimmung speichert die App nur auf diesem Gerät (nicht im Sync-Ordner, nicht in der Android-Sicherung), und du kannst sie in den Einstellungen unter „Scannerdaten“ jederzeit zurücknehmen. Rechtsgrundlage ist deine Einwilligung (Art. 6 Abs. 1 lit. a DSGVO). ML Kit sendet Angaben zu Nutzung und Leistung an Google, etwa Gerätemodell, Android- und App-Version, die verwendete Funktion, Bildformat und Verarbeitungszeit sowie eine zufällige Kennung pro Installation. Bilder und Inhalte der QR-Codes werden nicht übertragen. Google verwendet die Angaben für Diagnose und Statistik und gibt sie nicht an Dritte weiter. Details: https://developers.google.com/ml-kit/android-data-disclosure

### Fehlerprotokoll
Die App protokolliert auf deinem Gerät Fehler, Abstürze und die letzten 50 Schritte davor, etwa welcher Bildschirm geöffnet oder welche Art von Einträgen geändert wurde. Inhalte deiner Einträge, die Geräte-ID sowie Ordner- und Dateiadressen stehen nicht darin. Das Protokoll umfasst höchstens 200 Fehler der letzten 30 Tage, wird nicht synchronisiert und ist nicht Teil der Android-Sicherung. Es verlässt dein Gerät nur, wenn du unter „Über“ den Fehlerbericht selbst teilst, und nur an den Empfänger, den du wählst. Du kannst es dort jederzeit löschen.

### Benachrichtigungen und Wecker
Die App plant Benachrichtigungen für fällige Durchsichten, Wartezeiten und Aufgaben auf dem Gerät. Dabei werden keine Daten übertragen.

### Weitergabe, Speicherdauer, Löschen
Der Entwickler gibt keine Daten weiter, weil er keine erhält. Deine Daten bleiben gespeichert, bis du sie in der App löschst oder die App deinstallierst. Gelöschte Einträge werden für die Synchronisation höchstens 180 Tage als Löschvermerk ohne Inhalt aufbewahrt. Die Sync-Datei in deinem Ordner und die Android-Sicherung löschst du selbst.

### Deine Rechte
Da der Entwickler keine personenbezogenen Daten von dir erhält, kann er sie weder herausgeben noch löschen. Für Daten bei deinem Speicheranbieter, bei Google, GitHub oder Cloudflare wende dich an diese. Du hast das Recht, dich bei einer Datenschutzaufsichtsbehörde zu beschweren, in Italien beim Garante per la protezione dei dati personali.

### Änderungen
Ändert sich diese Erklärung, steht die neue Fassung an dieser Stelle, mit neuem Datum.

## English

### Controller
Oswald Pitscheider, Bachtröglweg 55, 39050 Völs am Schlern, Italy, hivedirector@proton.me

### In short
HiveDirector has no account, no server of its own and no advertising. The developer receives none of your data. What you record in the app stays on your device, in a folder you choose yourself for the sync, and in the Android backup of your Google account.

### Data the app processes
- **Your records:** apiaries (including location and coordinates if you enter them), hives, colonies, inspections, treatments, tasks and harvests. They are stored in a database on your device.
- **People:** the names of the people you enter under "People", and who did which inspection, treatment or task. If you enter staff, tell them about it.
- **This device's person:** which person uses the device ("This is me"). It stays on the device.
- **Settings:** e.g. the time of notifications, inspection intervals and the label layout, on your device.
- **Device ID:** a random identifier the app creates on first use. It only serves to tell the changes of your devices apart during the sync. It is not derived from hardware or account data.

### Sync (optional)
When you choose a folder, the app writes your records, the people and the device ID, compressed, to the file `hivedirector-bees.json.gz` in that folder. You decide where the folder is, e.g. on the device, in Google Drive, Nextcloud or OneDrive. The terms of your storage provider apply to the data there. Everyone you share the folder with sees the data.

### Android backup
Android may keep the records and settings in the backup of your Google account and move them to a new device. The device ID, the sync folder and this device's person are excluded. You can turn the backup off in Android's settings. Google's terms apply.

### Camera
The camera is used to scan the QR labels and to take photos. Recognition runs on the device. Images of the scanner are neither stored nor transmitted. Photos for inspections and receipts are taken with the camera in the app, on your tap, with the same camera permission; Google's ML Kit takes no part in this.

### Photos and receipts
Photos you add to an inspection and receipts you attach to a purchase of a medicine are shrunk (photos to 1600 pixels, without the information the camera adds, such as time and place) and kept in the app's storage on your device. If you use the sync, they are also written to the folder `attachments` next to the sync file in the folder you chose, so your other devices see them. The app sends them to nobody. Without a sync folder they are lost with the phone, unless Android's backup carries them. When a photo or receipt is deleted, its file is removed from the phone and, after a week, from the sync folder.

### Working hours and trips
In the business area you can record working hours per person and trips with a vehicle. They are kept on your device and, if you use the sync, in a file per person (`hivedirector-person-<person>.json.gz`) in a folder you choose for that person; the vehicles are part of the normal sync file. Only those whom you give that folder in your storage app can read a person's file. The app records only what is entered or started with the timer, no location and no times of day apart from the timer. The app sends this data to nobody. If you record the hours of staff, you may have to inform them and agree on the use of these records with them; the app cannot do this for you.

### Business folder: bookings, stock, sales
In the business area you record bookings with receipts, the stock of material, and products, customers and sales. They stay on your device and, if you use the sync, in a file of their own (`hivedirector-business.json.gz`) in the business folder you choose; the receipts are files next to it. Everyone to whom you give that folder in your storage app can read and change it, for example the staff of the operation. Names, addresses and phone numbers of customers, if you enter them, stay on your device and in the business folder and nowhere else; the app sends them to nobody. The app does not create invoices. You are responsible for having the right to keep these details, and you inform the customers about it.

### Contacts of the apiaries
If you enter the name and phone number of another person for an apiary, such as the owner of the land, they stay on your device and, if you use the sync, in the sync file in the folder you chose, and nowhere else; the app sends them to nobody. If you take a contact from the phone's contacts, the app reads only the one entry you choose in Android's picker, without a permission for your other contacts. Tapping the number opens the phone app with the number; the app does not call by itself. You are responsible for having the right to keep these details, and you inform the person about it.

The same applies to the name and phone number of the warden of a mating station that you enter in the area Breeding: they stay on your device and, if you use the sync, in the sync file in the folder you chose, and nowhere else.

### Location
The app takes your phone's location only when you tap for it ("Use current position" or "Apiary nearby"), never in the background. When you open the map for an apiary without a position and have already granted the location permission, the app reads the last known position, only to choose the area shown. It is stored only as the apiary's coordinates and leaves the phone only as part of the apiary in the sync folder (see Sync) and in the Android backup. The app sends the location to nobody. Coordinates you paste from a map app or share to the app are read from the text; nothing is fetched from the internet for this. If you share a Google Maps short link (`maps.app.goo.gl`) to the app and the text holds no coordinates, the app asks that link where it leads (at most five redirects, only to Google addresses) and reads the coordinates from the answer. Google sees your phone's IP address and the link; Google's terms apply. The app sends no records and nothing about you. With "Navigate" the app hands the coordinates and the name of the apiary to the map app of your choice; its terms apply there.

### Map
When you open the map, the app loads the map images (tiles) for the area shown from the server of the OpenStreetMap Foundation (`tile.openstreetmap.org`), only while the map is open and never in advance. The server sees the area shown, your phone's IP address, the name and version of the app and the website `hivedirector.app`. The app does not send your phone's position, your records or anything about you. The tiles stay on this phone only, at most 100 MB (not in the sync folder, not in the Android backup); you can delete them in the settings. The terms and the privacy policy of the OpenStreetMap Foundation apply.

### Weather data
For the growing degree sum, the app fetches the temperatures of the weather stations you chose from the Open Data Hub of South Tyrol (`mobility.api.opendatahub.com`, NOI Techpark). It does so only when you open the screen, never in the background. A request holds the code of the station and the dates; the Hub sees your phone's IP address. The app sends no records, no apiaries, no coordinates and no device ID; it works out the nearest stations to your apiaries on the phone. The downloaded daily values stay on this phone only (not in the sync folder, not in the Android backup); you can delete them in the settings. The Hub's terms apply.

### QR labels and the website hivedirector.app
A QR label holds a link to `hivedirector.app` with the identifier and the number of the hive. With HiveDirector installed, Android opens the link right in the app; nothing is transmitted. For this, Android checks the file `hivedirector.app/.well-known/assetlinks.json` from time to time, without data about you. If you open the link on a device without the app, your browser loads the website. It is served through GitHub Pages (GitHub Inc.) and Cloudflare (Cloudflare Inc.), which, like any web server, process your IP address, browser details and the opened link with the hive's identifier and number, to run and secure the site. The website sets no cookies and has no analytics. The developer does not evaluate this data.

### Google ML Kit
To recognise the QR codes, the app uses Google's ML Kit library. The app uses it only after you agreed before your first scan; without your agreement the camera stays off and all other parts of the app keep working. The app keeps the agreement on this device only (not in the sync folder, not in the Android backup), and you can withdraw it at any time in the settings under "Scanner data". The legal basis is your consent (Art. 6(1)(a) GDPR). ML Kit sends usage and performance data to Google, such as the device model, Android and app version, the feature used, image format and processing time, and a random identifier per installation. Images and the content of the QR codes are not transmitted. Google uses the data for diagnostics and statistics and does not pass it on to third parties. Details: https://developers.google.com/ml-kit/android-data-disclosure

### Error log
The app logs errors, crashes and the last 50 steps before them on your device, such as which screen was opened or which kind of records was changed. It holds no content of your records, not the device ID and no folder or file addresses. The log keeps at most 200 errors of the last 30 days, is not synced and is not part of the Android backup. It leaves your device only when you share the error report under "About" yourself, and only to the recipient you choose. You can delete it there at any time.

### Notifications and alarms
The app schedules notifications for due inspections, withdrawal periods and tasks on the device. No data is transmitted for this.

### Sharing, retention, deletion
The developer shares no data, because it receives none. Your data stays stored until you delete it in the app or uninstall the app. Deleted records are kept for the sync as a deletion marker without content for at most 180 days. You delete the sync file in your folder and the Android backup yourself.

### Your rights
As the developer receives no personal data from you, it can neither hand it out nor delete it. For data held by your storage provider, Google, GitHub or Cloudflare, contact them. You have the right to lodge a complaint with a data protection authority; in Italy, the Garante per la protezione dei dati personali.

### Changes
If this policy changes, the new version is published here with a new date.
