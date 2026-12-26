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
4. **Bild mitnehmen.** Über **Drucken → Foto speichern** sicherst du das fertige Bild als JPEG. Mit **Als PNG sichern** kannst du deinen transparenten Rahmen auf ein anderes Gerät übertragen.

Die zehn Themen sind **Tiere, Natur, Am Meer, Weltraum, Zauberwelt, Geburtstag, Unterwegs, Sport, Hobbys und Jahreszeiten**. Tippe auf das Logo **Frida Print**, um die Hilfe zu öffnen.

## Drucken mit dem SilverGear 5582

Wähle **Drucken → Zu SilverGear Print**. Das fertige Bild wird an die [Hersteller-App für Android](https://play.google.com/store/apps/details?id=nl.karsten.silvergear.print) übergeben. Wähle dort den Drucker, prüfe die Vorschau und bestätige den Druck. Falls die Übergabe ausbleibt, speichere das Foto und öffne es in SilverGear Print über die Galerie.

**Direktdruck per Bluetooth ist experimentell.** Der Test für Erwachsene soll den 5582 direkt aus Frida Print ansprechen. Die Übertragung wurde bisher mit simulierten Druckerantworten geprüft. Der Test am echten Gerät steht aus. Farben und Ränder können abweichen. Ein Test kann ein Blatt verbrauchen.

| SilverGear 5582 | Format |
| --- | --- |
| [Passende Nachfüllkartusche](https://silvergear.eu/de/nachfullungen-fur-mobilen-fotodrucker-20-nachfullungen/) | 54 × 82 mm Papier |
| Bildfläche | 54 × 72 mm |
| Bilddatei | 640 × 860 Pixel |

## Installation und Updates für Erwachsene

Frida Print läuft ab **Android 9**. Öffne die [aktuelle APK](https://github.com/miri2577/FridaPrint/releases/latest/download/FridaPrint.apk) auf dem Handy und bestätige die Installation. Wenn du noch Version 1.0 hast, installiere die neue APK direkt darüber, damit deine Vorlagen erhalten bleiben.

Ab Version 1.1 findest du die manuelle Updateprüfung unter **Frida Print → Für Erwachsene · GitHub-Updates → Prüfen**. Dafür brauchst du kein GitHub-Konto. Die App prüft die heruntergeladene Datei und die Signatur. Du entscheidest, ob du das Update installierst.

## Datenschutz

Das Fotoatelier funktioniert offline, ohne Werbung und ohne Analyse-SDKs. Entwürfe und Vorlagen bleiben im lokalen App-Speicher. Sichere wichtige Vorlagen vor einer Deinstallation als PNG. Beim Fotografieren öffnet sich die Kamera-App. Bei der Übergabe zum Drucken erhält SilverGear Print das fertige Bild.

Nur wenn du die Updateprüfung oder den Download startest, verbindet sich Frida Print mit GitHub und dessen Downloadservern. Dabei fallen übliche Verbindungsdaten wie die IP-Adresse an. Fotos und Vorlagen bleiben auf deinem Gerät.

## Technische Hinweise

Frida Print ist ein unabhängiges Projekt. Die Basis-APK von SilverGear Print 1.0.5-intl diente zur Untersuchung der Schnittstellen. Hersteller-Code, Farbprofile und Original-APK sind im Projekt nicht enthalten.

Für die Bildübergabe nutzt Frida Print Android ACTION_SEND mit image/jpeg, EXTRA_STREAM, ClipData und einer vorübergehenden Lesefreigabe. Der Bluetooth-Test setzt einen bereits in Android gekoppelten 5582 voraus. Ab Android 12 ist die Berechtigung für Geräte in der Nähe erforderlich. Die App sendet erst nach Auswahl und Bestätigung. Sie überträgt drei unkomprimierte Farbkanäle mit angenäherten Farbwerten. Empfangsbestätigungen belegen den Datentransfer. Bei einem Abbruch zuerst den Drucker prüfen, um doppelte Ausdrucke zu vermeiden.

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
