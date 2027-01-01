# Frida Print

**Ein Fotoatelier für Kinder und Familien mit Android und dem SilverGear 5582.** Male Sterne um dein Foto, setze einen Astronauten in die Ecke und schreibe „Ab ins All!“ dazu. Speichere deinen Rahmen einmal und verwende ihn für jedes neue Foto wieder.

**[Frida Print herunterladen (APK)](https://github.com/miri2577/FridaPrint/releases/latest/download/FridaPrint.apk)** · [Alle 50 Vorlagen ansehen](docs/vorlagen.png) · [Neue Versionen](https://github.com/miri2577/FridaPrint/releases)

<p align="center">
  <img src="docs/atelier.png" width="31%" alt="Ein Bergsee mit Sonne, Regenbogen und dem Schriftzug Abenteuer! in Frida Print">
  <img src="docs/mappe.png" width="31%" alt="Zehn Themen in der Vorlagenmappe, von Tiere bis Jahreszeiten">
  <img src="docs/malen.png" width="31%" alt="Weltraumrahmen mit selbst gemalten Sternen, Astronaut und dem Text Ab ins All!">
</p>

## Dein erstes Bild

1. **Foto aussuchen.** Nimm mit der Kamera ein Foto auf oder wähle eins aus deiner Galerie. Du kannst es drehen, verschieben und vergrößern.
2. **Rahmen gestalten.** Tippe auf **Vorlagen → Öffnen** und wähle eines von 50 Motiven. Oder starte mit **Leeres Blatt**. Mit dem Finger kannst du malen, radieren und Sticker verschieben. Unter **Text** findest du drei Schriften.
3. **Noch einmal verwenden.** Tippe auf **Vorlagen → Speichern → In meine Mappe**. Frida Print speichert die Zeichnung ohne Foto. Probiere sie gleich mit einem anderen Bild aus.
4. **Bild mitnehmen.** Über **Frida Print → Foto speichern** sicherst du das fertige Bild als JPEG. Mit **Als PNG sichern** kannst du deinen transparenten Rahmen auf ein anderes Gerät übertragen.

Die zehn Themen sind **Tiere, Natur, Am Meer, Weltraum, Zauberwelt, Geburtstag, Unterwegs, Sport, Hobbys und Jahreszeiten**. Tippe auf das Logo **Frida Print**, um die Hilfe zu öffnen.

## Drucken mit dem SilverGear 5582

Ab Version 1.2 reicht ein Tipp auf **Drucken**. Das aktuelle Bild wird direkt per Bluetooth an den 5582 gesendet. Es gibt keine weitere Bestätigung. Der Druck verbraucht ein Blatt. In Version 1.1 gilt noch der bisherige Ablauf.

Ein einziger gekoppelter 5582 wird automatisch gewählt. Bei mehreren Geräten fragt Frida Print einmal nach und merkt sich die Wahl. Ist der gespeicherte Drucker nicht mehr gekoppelt, wähle den gewünschten Drucker erneut. Die Einrichtung findest du unter **Frida Print → Für Erwachsene · Drucker & mehr**. Nach der ersten Kopplung zurück zum Bild gehen und auf **Drucken** tippen.

| SilverGear 5582 | Format |
| --- | --- |
| [Passende Nachfüllkartusche](https://silvergear.eu/de/nachfullungen-fur-mobilen-fotodrucker-20-nachfullungen/) | 54 × 82 mm Papier |
| Bildfläche | 54 × 72 mm |
| Bilddatei | 640 × 860 Pixel |

## Installation und Updates für Erwachsene

Frida Print läuft ab **Android 9**. Öffne die [aktuelle APK](https://github.com/miri2577/FridaPrint/releases/latest/download/FridaPrint.apk) auf dem Handy und bestätige die Installation. Wenn du noch Version 1.0 hast, installiere die neue APK direkt darüber, damit deine Vorlagen erhalten bleiben.

In 1.1 findest du die Updateprüfung unter **Frida Print → Für Erwachsene · GitHub-Updates → Prüfen**, ab 1.2 unter **Frida Print → Für Erwachsene · Drucker & mehr → GitHub-Updates → Prüfen**. Dafür brauchst du kein GitHub-Konto. Die App prüft die heruntergeladene Datei und die Signatur. Du entscheidest, ob du das Update installierst.

## Datenschutz

Das Fotoatelier funktioniert offline, ohne Werbung und ohne Analyse-SDKs. Entwürfe und Vorlagen bleiben im lokalen App-Speicher. Sichere wichtige Vorlagen vor einer Deinstallation als PNG. Beim Fotografieren öffnet sich die Kamera-App. Beim Direktdruck sendet Frida Print das Bild per Bluetooth an den gewählten Drucker.

Nur wenn du die Updateprüfung oder den Download startest, verbindet sich Frida Print mit GitHub und dessen Downloadservern. Dabei fallen übliche Verbindungsdaten wie die IP-Adresse an. Fotos und Vorlagen bleiben auf deinem Gerät.

## Technische Hinweise

Frida Print ist ein unabhängiges Projekt. Die Basis-APK von SilverGear Print 1.0.5-intl diente zur Untersuchung der Schnittstellen. Hersteller-Code, Farbprofile und Original-APK sind im Projekt nicht enthalten.

Ab 1.2 kann Frida Print den Drucker direkt in der App suchen. Android 9 bis 11 benötigen für die Suche eine Standortfreigabe. Ab Android 12 ist die Berechtigung für Geräte in der Nähe erforderlich. Sie überträgt drei unkomprimierte Farbkanäle mit angenäherten Farbwerten. Empfangsbestätigungen belegen den Datentransfer. Bei einem Abbruch zuerst den Drucker prüfen, um doppelte Ausdrucke zu vermeiden.

## Lokale Testversion für Android

Unter Linux baut `./tools/test-phone.sh --wifi` eine separate **Frida Print Test** und installiert sie mit ADB über WLAN. Ab Android 11 in den Entwickleroptionen WLAN-Debugging aktivieren. Bei der ersten Kopplung die Adresse aus „Gerät mit Kopplungscode koppeln“ und anschließend den Code im Terminal eingeben. Für die Verbindung die Adresse mit Port von der Hauptseite „WLAN-Debugging“ verwenden. Für USB stattdessen `--install` verwenden. Ohne Argument entsteht nur die APK unter `build/phone-test/FridaPrint-Test.apk`. Falls SDK-Werkzeuge fehlen, fragt das Skript vor dem Download der Kommandozeilenwerkzeuge von Google nach.

Unter **Frida Print → Für Erwachsene · Drucker & mehr** kannst du Drucker koppeln und über **Drucker & Status** den Status abfragen oder einen anderen Drucker auswählen. **Druckfarben** speichert die Farbwahl. Standard ist D mit helleren, kräftigeren Farben und klarerem Gelb. **Farben vergleichen …** erstellt nach Bestätigung eine eigene Vergleichsseite mit allen vier Varianten. Die normale Drucktaste druckt immer nur das aktuelle Bild.

### Druckerstatus und Fortschritt

Vor jeder Bildübertragung prüft die Test-App den Status erneut. Bei einer Störung oder ausbleibender Statusantwort sendet sie keine Bilddaten. Der Drucker kann unter anderem fehlendes Papier, Papierstau, eine fehlende Kartusche, Farbbandprobleme und einen schwachen Akku melden. Die Statusabfrage zählt keine verbleibenden Blätter. Manche Fehler kann der Drucker erst beim Einziehen erkennen.

Die 18 Blöcke zeigen den Datentransfer an. Für Gelb, Magenta, Cyan und Laminieren zeigt Frida Print jeweils die vom Drucker gemeldete Phase an. Der Hinweis „Druck abgeschlossen“ erfordert eine gesonderte Erfolgsmeldung. Bleibt diese innerhalb von zwei Minuten nach dem Transfer aus, am Gerät prüfen, ob das Bild bereits gedruckt wurde. Die App wiederholt den Auftrag nicht automatisch.

## Lokaler Build

Benötigt werden JDK 17 oder 21, das Android SDK mit Plattform 35 und Build Tools 35.0.0, Bash, zip und OpenSSL. ANDROID_HOME muss auf das SDK zeigen. Mit `./build.sh` entsteht `build/FridaPrint.apk`. `python3 tools/portable.py build/FridaPrint.html` erstellt die Browserfassung.

**Schlüssel für Updates aufbewahren.** Der erste Build ohne eigenen Schlüssel erzeugt eine lokale Datei unter `~/.android/fridaprint.p12` und ein eigenes Passwort in der separaten Datei `fridaprint.p12.pass`. Für die mitgelieferte Version brauchst du genau die zu diesem Build gehörenden Dateien. Über KEYSTORE und FRIDAPRINT_PASS kannst du sie in einem neuen Arbeitsbereich wieder einbinden. Der öffentliche SHA-256-Fingerabdruck des Zertifikats steht in `signer.sha256`. Ein neuer Schlüssel führt dazu, dass Android ein Update der vorhandenen Installation ablehnt.

## GitHub Releases

Die App prüft die Versionsdatei und die signierte APK aus den öffentlichen GitHub-Releases dieses Projekts. [UPDATES.md](UPDATES.md) beschreibt die Prüfungen und den Ablauf für neue Versionen.

## Prüfungen

* `python3 tests/atelier.py` mit Playwright, Pillow und Chromium prüft zehn Kategorien, 50 unterschiedliche Vorschaubilder, Malen, Korrekturen, Sticker, Text, Speichern, Wiederöffnen, zwei Fotos und den transparenten Export.
* `python3 -m unittest discover -s tests -p 'test_*.py'` prüft die Veröffentlichung anhand nachgebildeter GitHub-Antworten.
* Die Java-Tests für die Druckdaten mit nachgebildeten Antworten sowie für die GitHub-Downloads lassen sich mit den Befehlen aus `.github/workflows/release.yml` ausführen.

## Quellen

Das [Beispielfoto](https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=1500&q=85&fit=crop&fm=jpg) stammt von Unsplash und unterliegt der [Unsplash-Lizenz](https://unsplash.com/license). Die Schriften DM Sans, Caveat und Fraunces stammen aus Google Fonts. Die jeweiligen SIL-OFL-Lizenztexte liegen im Ordner assets.
