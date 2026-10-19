# HiveDirector – Anforderungen

Stand: 19.10.2026. Quelle: Abstimmung mit dem Projektinhaber.

Dieses Dokument ist die verbindliche Grundlage für alle Arbeiten im Repository. Bei Widersprüchen zwischen Code und diesem Dokument gilt das Dokument, bis es ausdrücklich geändert wird.

## Technik
- Plattform: Android nativ, Kotlin
- UI: Jetpack Compose
- Mindestversion: Android 12 (API 31)
- Lokale Datenhaltung: Room-Datenbank auf dem Gerät, funktioniert offline
- Benachrichtigungen: lokal geplant, ohne Server
- App-Name: HiveDirector
- Paketname: de.oswaldpitscheider.hivedirector
- Signierung: eigener Keystore, Schlüssel und Passwörter liegen außerhalb des Repos (Passwörter über gradle.properties im Home-Verzeichnis)

## Testgetriebene Entwicklung (TDD)
- Strikter Ablauf: Rot, Grün, Refactor. Jede Funktion startet mit einem fehlschlagenden Test.
- Geschäftslogik (Merge, Fristen, Intervalle, Validierung, QR-Format, Etikett-Layout): JVM-Unit-Tests.
- Room-Abfragen und Migrationen: Robolectric mit In-Memory-Datenbank. Jede Migration hat einen Test gegen die alte Schema-Version.
- Compose-UI-Tests: nur für die MVP-Abläufe (Kontrolle erfassen, Volk anlegen, Erinnerung setzen, Etikett drucken), eingeführt zusammen mit dem jeweiligen Bildschirm.
- Sync-Tests: gegen eine Dateiattrappe.
- Bibliotheken: JUnit 5, MockK, Turbine, kotlinx-coroutines-test, Robolectric, Compose-UI-Testrahmen.
- Ein Arbeitsschritt gilt erst als fertig, wenn `./gradlew test` grün läuft.

## Datenhaltung und Sync
- Kein eigenes Backend. Der Sync läuft über eine JSON-Datei im Cloud-Speicher des Nutzers.
- Anmeldung: nur die Standard-Anmeldung des jeweiligen Cloud-Speichers, keine eigenen Konten.
- Format: JSON, lesbar und versionierbar.

### Merge-Regeln
- Jeder Datensatz hat eine feste UUID, einen Änderungszeitstempel (UTC) und einen Versionszähler, der bei jeder Änderung um eins steigt.
- Höhere Version gewinnt. Bei gleicher Version entscheidet der spätere Zeitstempel. Bei gleichem Zähler und Zeitstempel entscheidet die Geräte-ID.
- Konflikt Löschung gegen Änderung: Eine Änderung nach der Löschung hebt die Löschung auf. Ist die Löschung neuer, bleibt der Eintrag gelöscht. In beiden Fällen zeigt die App einen Hinweis.
- Tombstones (gelöschte Einträge) bleiben 180 Tage erhalten und werden danach endgültig entfernt. Ein Gerät, das länger als 180 Tage nicht synchronisiert hat, bekommt beim nächsten Sync einen Hinweis, dass Daten fehlen könnten.

### Anbieter zum Start
- Google Drive, Zugriff über das Storage Access Framework (SAF). Keine Drive-API und keine eigene OAuth-Anmeldung.
- Lokaler Ordner über SAF. Damit funktionieren auch Nextcloud- und OneDrive-Apps, die einen Ordner bereitstellen.
- Ordnerauswahl über den Systemdialog. Die Berechtigung wird dauerhaft gespeichert.
- Läuft die Berechtigung ab oder wird der Ordner verschoben, zeigt die App „Verbindung verloren“ und fragt nach einem neuen Ordner. Lokale Daten bleiben unverändert.
- Synchronisation beim Öffnen der App, nach jeder Änderung und auf Wunsch manuell.

### Später
- Nextcloud / WebDAV direkt
- Dropbox und OneDrive mit eigener SDK-Anbindung

## Erinnerungen
- Kontrollintervalle pro Volk einstellbar, mit einem Standardwert für die Saison (z. B. 7 bis 14 Tage). Werte in den Einstellungen, nicht fest im Code.
- Fälligkeit: letzte Kontrolle plus Intervall.
- Behandlungen werden mit Datum und Wartezeit erfasst. Die Wartezeit gibt der Nutzer aus dem Produktetikett ein, die App legt sie nicht selbst fest.
- Ab Android 12 braucht die App die Berechtigung für exakte Alarme. Die App erklärt dem Nutzer, warum sie gebraucht wird.

## Bienenstöcke und QR-Codes
- Jeder Bienenstock wird über einen QR-Code identifiziert.
- Inhalt des QR-Codes: Stocknummer und UUID, getrennt durch ein Trennzeichen. Format: `HD|<Stocknummer>|<UUID>`, z. B. `HD|V-2026-014|3f2a…`. Das Format ist im Code zentral definiert und hat Unit-Tests für Erzeugung und Lesen.
- Die UUID entscheidet beim Scannen. Die Stocknummer dient als lesbare Kontrolle für den Menschen.
- Beim Anlegen eines Stocks erzeugt die App automatisch den QR-Code.
- Export als PDF: A4-Bogen mit einem Raster. Anzahl pro Seite und Etikettengröße sind einstellbar, passend zu handelsüblichen Etikettenbögen.
- Auf jedem Etikett stehen der QR-Code und der Stockname.
- Scannen im Stock: In-App-Scanner über CameraX und Google ML Kit Barcode Scanning. Das Scannen läuft auf dem Gerät. Dafür braucht die App die Kamera-Berechtigung, die beim ersten Scan erklärt wird.
- Ein Scan öffnet den zugehörigen Stock. Ist der Code unbekannt oder gehört er zu einem anderen Format, zeigt die App einen klaren Hinweis und legt keinen Eintrag an.

## Funktionsumfang (MVP)
1. Stockverwaltung: Völker und Stöcke anlegen, Standort, Herkunft, Status, QR-Code
2. Stockkontrollen (Durchsicht): Datum, Volksstärke, Brut, Weisel, Futter, Notizen je Kontrolle
3. Honigernte: Erntemengen je Volk oder Schleuder, Datum, Chargen
4. Erinnerungen: lokale Benachrichtigungen für nächste Kontrollen oder Behandlungen
5. QR-Codes: Erzeugen, Export als PDF-Etikettenbogen, Scannen im Stock

## Sprache
- Deutsch und Englisch von Anfang an
- Weitere Sprachen später: alle Texte in Ressourcen auslagern, keine fest eingebauten Strings
