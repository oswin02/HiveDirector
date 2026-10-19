# HiveDirector – Arbeitsregeln für Claude Code

Android-App für die Imkerei (Kotlin/Gradle).

## Kontext
- Die verbindlichen Anforderungen stehen in `docs/Anforderungen.md`. Lies sie vor jeder Aufgabe, die Funktionen, Datenmodell, Sync oder Erinnerungen betrifft.
- Bei Widersprüchen zwischen Code und Anforderungen die Anforderungen als Maßstab nehmen und den Konflikt benennen.

## Testgetriebene Entwicklung (TDD)
- Jede Funktion startet mit einem fehlschlagenden Test (Rot), dann folgt die minimale Implementierung (Grün), danach das Aufräumen (Refactor).
- Vor der Implementierung den roten Testlauf zeigen. Ein Test, der nicht zuerst fehlschlägt, zählt nicht.
- Geschäftslogik wird mit JVM-Unit-Tests getestet. Sie dürfen keinen Emulator und kein Gerät brauchen.
- Room-Abfragen und Migrationen werden mit Robolectric und einer In-Memory-Datenbank getestet, ebenfalls ohne Emulator. Jede Migration braucht einen Test gegen die alte Schema-Version.
- Compose-UI-Tests gibt es nur für die MVP-Abläufe (Kontrolle erfassen, Volk anlegen, Erinnerung setzen). Sie werden zusammen mit dem jeweiligen Bildschirm eingeführt.
- Sync wird gegen eine Dateiattrappe getestet, nicht gegen einen echten Cloud-Speicher.
- Bibliotheken: JUnit 5, MockK, Turbine, kotlinx-coroutines-test, Robolectric, Compose-UI-Testrahmen.
- Der Build muss mit `./gradlew test` grün laufen, bevor eine Aufgabe als fertig gilt.

## Vorgehen
- Vor jeder Änderung an Dateien einen kurzen Plan vorlegen und auf Freigabe warten.
- Nach der Umsetzung kurz zusammenfassen, welche Dateien geändert wurden.
- Keine Dateien löschen, ohne vorher ausdrücklich nachzufragen.

## Git
- Commits nur auf ausdrücklichen Wunsch erstellen.
- Niemals pushen. Push macht der Nutzer selbst.
- Commit-Nachrichten auf Deutsch oder Englisch, konsistent mit der bisherigen Historie.

## Sensible Daten
- Keystores, `google-services.json`, `local.properties`, `.env`, `secrets.properties` und Zertifikate (`*.pem`, `*.p12`) nicht lesen, nicht ausgeben und nicht in Commits aufnehmen.
- API-Schlüssel, Passwörter und Tokens nie in Quellcode, Logs oder Beispielen hinterlassen. Stattdessen Platzhalter verwenden.
- Falls ein Geheimnis versehentlich im Code auftaucht, nicht weiterverwenden und den Nutzer informieren.

## Build
- Build und Tests über `./gradlew` ausführen.
