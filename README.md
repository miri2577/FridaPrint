# Frida Print

Kinderfreundliches Fotoatelier für Android ab Version 9. Die App ist ein eigenständiges Projekt für den SilverGear 5582. Sie enthält 50 Vorlagen in zehn Themenwelten, eine lokale Vorlagenmappe und einen Editor zum Malen.

**[Android-App herunterladen](https://github.com/miri2577/FridaPrint/releases/latest/download/FridaPrint.apk)** · [Releases](https://github.com/miri2577/FridaPrint/releases) · [Alle 50 Vorlagen](docs/vorlagen.png)

<img src="docs/atelier.png" width="275" alt="Frida Print mit Beispielbild, Malwerkzeugen und Vorlagen">

## Installieren und aktualisieren

Öffne die heruntergeladene `FridaPrint.apk` auf dem Android-Gerät und bestätige die Installation mit einem Erwachsenen. Ist Version 1.0 installiert, installiere Version 1.1 einmal auf diesem Weg darüber. Ab Version 1.1 öffnet **Frida Print → Für Erwachsene · GitHub-Updates → Prüfen** die Suche nach der neuesten stabilen Version. Dazu brauchst du kein GitHub-Konto. Die APK bleibt auch ohne Updateprüfung nutzbar.

## Erste Schritte

1. Wähle **Foto → Kamera** oder **Galerie**. Du kannst dein Foto verschieben, vergrößern und drehen. Für ein leeres Blatt tippe auf das Blatt mit dem Plus.
2. Unter **Vorlagen → Öffnen** findest du die Themen. Wähle ein Motiv. Das aktuelle Foto bleibt erhalten. Der Pfeil oben macht den letzten Schritt rückgängig.
3. Unter **Malen** bestimmst du die Stiftbreite und die Farbe. Der Radierer lässt das Foto stehen. Unter **Sticker** und **Text** kannst du Motive hinzufügen, antippen, verschieben, drehen, vergrößern und löschen.
4. **Vorlagen → Speichern → In meine Mappe** merkt sich die Zeichnung ohne Foto. **Als PNG sichern** erzeugt eine transparente Datei für ein anderes Gerät. Eine importierte PNG ist eine flache Bildebene. Für ihre Transparenz ist die Bilddatei selbst maßgeblich.
5. Über **Drucken → Zu SilverGear Print** öffnest du die [App des Herstellers](https://play.google.com/store/apps/details?id=nl.karsten.silvergear.print). Verbinde dort den Drucker, prüfe den Beschnitt und bestätige den Druck. Falls die Übergabe ausbleibt, speichere das Foto und wähle es in SilverGear Print aus.

## Datenschutz und Hilfe

Ein Tipp auf **Frida Print** oben öffnet die Hilfe und die Updateprüfung für Erwachsene. Der aktuelle Entwurf mit Foto und die separat benannten Vorlagen liegen im lokalen App-Speicher. Vor dem Löschen der App wichtige Designs als PNG sichern. Die Android-Dateiauswahl gewährt Zugriff auf die ausgewählte Datei. Beim Fotografieren wird die installierte Kamera-App geöffnet. Für den Druck erhält SilverGear Print nach Auswahl nur das fertige Bild. Die Verarbeitung in dieser App liegt beim Hersteller.

Frida Print nutzt keine Werbung oder Analyse-SDKs. Die manuelle Updateprüfung und der Download verbinden sich mit GitHub und dessen Downloadservern. Sie übertragen die üblichen Verbindungsdaten wie die IP-Adresse. Fotos und Vorlagen bleiben dabei auf dem Gerät. Das WebView lädt den Editor aus den App-Dateien. Die eigenständige HTML-Datei eignet sich zum Ausprobieren im Browser. Sie bietet lokalen JPEG- und PNG-Export. Die Speicherung hängt dort vom Browser und vom Speicherort der HTML-Datei ab.

## Drucken und Kompatibilität

Die statische Untersuchung der signierten Basis-APK von SilverGear Print 1.0.5-intl aus dem APKPure-Archiv ergab das Profil SilverGear_5582, 640 × 860 Rasterpunkte und 54 × 72 mm Bildfläche. Der Karton nennt das gesamte Papier mit 54 × 82 mm. Die Bildübergabe verwendet Android ACTION_SEND mit image/jpeg, EXTRA_STREAM, ClipData und einer vorübergehenden Lesefreigabe. Die Original-APK, ihr Quellcode, Farbprofile und Herstellerbilder sind kein Teil des Projekts.

Der direkte Bluetooth-Test ist für Erwachsene. Verwende ihn nur mit einem in Android gekoppelten 5582, der aktuell frei ist. Android 12 und neuer fragen nach der Berechtigung für Geräte in der Nähe. Der Test sendet erst nach Auswahl und Bestätigung ein Bild. Die Eingabe wird in die Druckfläche eingepasst und in drei unkomprimierten Farbkanälen übertragen. Die Farbwerte sind eine Näherung ohne das gerätespezifische Farbprofil. Die Bestätigung aller Datenblöcke belegt den Empfang. Weder Papiertransport noch Ausdruck wurden mit einem echten Gerät verifiziert. Bei einer Unterbrechung zuerst das Gerät prüfen, um einen doppelten Ausdruck zu vermeiden.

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
