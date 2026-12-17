# Sync und Sicherung

Die App arbeitet vollständig auf deinem Telefon und braucht keine Verbindung. Mit der **Synchronisation** hältst du mehrere Telefone auf demselben Stand und sicherst deine Daten außerhalb des Telefons. Sie ist freiwillig.

## Die Synchronisation einrichten

1. Öffne **Mehr** → **Synchronisation**.
2. Tippe auf **Ordner wählen** und wähle im Dialog von Android einen Ordner, zum Beispiel in Google Drive oder Nextcloud. Dasselbe tust du auf jedem weiteren Telefon mit demselben Ordner. Ein Konto bei HiveDirector brauchst du nicht.
3. Die App synchronisiert von jetzt an selbst.

<!-- screen: Sync -->

![Die Synchronisation](../../screenshots/de/phone/13-sync.png)

Die Seite zeigt den **Ordner**, die **Letzte Synchronisation** und den **Status**: **Bereit**, **Synchronisiert …** oder **Fehler**. Mit **Jetzt synchronisieren** startest du sie von Hand, mit **Anderen Ordner wählen** wechselst du, mit **Ordner trennen** beendest du sie.

Die App synchronisiert, wenn du sie öffnest, fünf Sekunden nach der letzten Änderung und auf Wunsch von Hand. Fotos und Belege liegen als **Anhänge** neben der Sync-Datei im Ordner.

**Welche Fotos und Belege sich selbst laden:** Wähle auf dem Sync-Bildschirm unter **Fotos und Belege selbst laden** zwischen **Diese und letzte Saison** (Standard), **Letzte 3 Jahre** oder **Alle**. Ältere Fotos und Belege zeigen „Zum Laden antippen“; tippe darauf, um sie aus dem Ordner zu laden. Eine geladene Datei bleibt auf dem Telefon. Der Sync-Bildschirm zählt die, die auf ein Antippen warten. Die Auswahl gilt nur für dieses Telefon.

> **Achtung:** Ohne Sync-Ordner gehen deine Daten mit dem Telefon verloren, wenn es kaputt geht, auch Fotos und Belege, und ebenso, wenn du die App deinstallierst. Android sichert Einträge und Einstellungen zusätzlich in deinem Google-Konto, aber nicht den Sync-Ordner. Du wählst den Ordner nach einem Telefonwechsel neu aus.

## Wenn etwas zusammenpasst oder nicht

Hast du auf zwei Telefonen dasselbe geändert, behält die App die jüngere Änderung und sagt es dir unter **Hinweise der letzten Synchronisation**. Solche Hinweise bleiben stehen, bis die nächste Synchronisation sie ersetzt. Solange es ungelesene gibt, zeigt „Mehr“ einen Punkt.

Speichern zwei Telefone fast gleichzeitig, legt manche Speicher-App eine Kopie der Sync-Datei im Ordner an, zum Beispiel `hivedirector-bees (1).json.gz`. Die App liest solche Kopien bei der nächsten Synchronisation mit und führt sie wie die Datei selbst zusammen. Unter **Hinweise der letzten Synchronisation** steht, wie viele Kopien zusammengeführt wurden. Eine Kopie, die beschädigt ist oder eine neuere App braucht, lässt die App aus und meldet das dort; die Synchronisation läuft trotzdem weiter. Auf dem Bildschirm **Synchronisation** erscheint dann **Zusammengeführte Kopien löschen** mit der Anzahl. Tippst du darauf, fragt die App nach und sagt, wie viele Dateien aus dem Ordner gelöscht werden; erst nach **Löschen** geht es los. Eine Kopie, die sich seit dem Zusammenführen geändert hat, bleibt stehen. Von selbst löscht die App nie eine Datei im Ordner.

Typische Hinweise:

- **Gelöscht und danach geändert:** Das Element bleibt erhalten.
- **Auf zwei Geräten gleichzeitig geändert:** Nur eine Änderung wurde übernommen.
- **Zwei offene Belegungen oder überschneidende Belegungen:** Prüfe sie am Volk und beende eine.
- **Länger als 180 Tage nicht synchronisiert:** Es können Daten fehlen. Was andere Geräte inzwischen gelöscht haben, verschwindet auch von diesem Telefon; was du hier inzwischen geändert hast, bleibt.
- **Das Datum dieses Handys scheint falsch:** Das Datum des Telefons liegt vor der letzten Synchronisation eines anderen Geräts. Prüfe Datum und Uhrzeit in den Einstellungen des Telefons.

Zeigt die App **Verbindung verloren**, hat Android den Zugriff auf den Ordner entzogen oder der Ordner wurde verschoben. Wähle den Ordner neu. Deine Daten auf dem Telefon bleiben unverändert. Ist die Sync-Datei beschädigt oder stammt von einer neueren App, schreibt die App nichts hinein und zeigt eine Meldung.

Eine Änderung gilt erst als synchronisiert, wenn sie in der Sync-Datei steht. Bricht eine Synchronisation vorher ab, etwa weil der Ordner nicht beschrieben werden konnte, bleibt deine Änderung auf dem Telefon und die nächste Synchronisation schreibt sie. Zeigt die App **Synchronisation unterbrochen**, hat ein unerwarteter Fehler die Synchronisation gestoppt; deine Änderungen bleiben auf dem Telefon, die nächste Synchronisation versucht es erneut, und der **Fehlerbericht** nennt die Ursache.

Ist die Sync-Datei beschädigt, erscheint auf dem Bildschirm **Synchronisation** **Sync-Datei neu aufbauen**. Tippst du darauf, fragt die App zuerst; nach **Sync-Datei neu aufbauen** ersetzt sie die beschädigte Datei durch eine neue mit den Daten dieses Telefons. Die anderen Telefone fügen ihre Daten bei ihrer nächsten Synchronisation hinzu. Die App schreibt die Sync-Datei zuerst unter einem vorläufigen Namen und benennt sie um, wenn sie vollständig ist; ein abgebrochenes Schreiben beschädigt die Datei deshalb nicht.

## Weitere Ordner für Business

Für den Bereich Business gibt es eigene Ordner, damit nur lesen kann, wer den Ordner in der Speicher-App erhält:

- **Business-Ordner verbinden:** für Buchungen, Kunden, Produkte und Verkäufe. Jedes Telefon mit diesem Ordner sieht alles.
- **Personenordner verbinden:** für die Arbeitszeiten und Fahrten einer Person. Wähle vorher unter **Mehr** → **Personen** **Das bin ich**.

<!-- screen: Sync folders -->

Mit „Business-Ordner trennen“ entfernst du die Geschäftsdaten von diesem Telefon, der Ordner behält sie. Ein Telefon, das nie getrennt wird, behält den letzten Stand. Solange Business-Einträge auf diesem Telefon noch nicht im Ordner sind, entfernt die App nichts und lässt den Ordner verbunden: Tippe auf **Jetzt synchronisieren** und trenne danach erneut.

Trennst du einen Personenordner und entfernst die Einträge der anderen Personen, bleiben die Einträge, die noch in keinem Personenordner sind, auf dem Telefon; die App sagt, wie viele.

## Android-Sicherung und ein neues Telefon

Android sichert Einträge und Einstellungen in deinem Google-Konto, wenn du die Sicherung in den Android-Einstellungen nicht abgeschaltet hast. Ein neues Telefon bekommt sie zurück, aber nicht den Sync-Ordner und nicht den Stand der Synchronisation. Du wählst den Ordner neu, und das Telefon zählt als neues Gerät.

Fotos und Belege sichert Android nicht. Sie kommen aus dem Sync-Ordner zurück, sobald du ihn wieder verbunden hast; bis dahin zeigen sie „Wird geladen“. Wird die Datenbank sehr groß (nach einigen Jahren in einem großen Betrieb), zeigt die Seite **Synchronisation** einen Hinweis: Die Android-Sicherung trägt die Einträge dann vielleicht nicht mehr, und der Sync-Ordner ist deine Sicherung. Verbinde ihn, wenn du es noch nicht getan hast.
