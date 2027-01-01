# Updates über GitHub Releases

## Auf dem Handy

1. Lade [FridaPrint.apk](https://github.com/miri2577/FridaPrint/releases/latest/download/FridaPrint.apk) herunter und installiere sie. Bei einer bestehenden Installation von Version 1.0 bleibt der bisherige Entwurf beim Aktualisieren erhalten. Eine Deinstallation löscht lokale Daten.
2. Tippe oben auf **Frida Print**. Wähle in 1.1 **Für Erwachsene · GitHub-Updates** und ab 1.2 **Für Erwachsene · Drucker & mehr → GitHub-Updates**. Wähle **Prüfen**. Die App greift erst dann auf GitHub zu.
3. Bei einer neuen Version kannst du **Laden** wählen. Nach der Prüfung wählst du den Speicherort. Öffne anschließend die gespeicherte APK und bestätige das Update in Android. Wenn Android die Installation aus dieser Quelle blockiert, entscheide mit einem Erwachsenen über die Freigabe für die verwendete Datei-App.

Die App nutzt den öffentlichen [Release-Kanal](https://github.com/miri2577/FridaPrint/releases/latest). Ein Konto oder ein Token ist für den Download entbehrlich. Der Download startet erst auf Wunsch. Der Android-Installationsdialog bleibt unter deiner Kontrolle.

## Ablauf der Prüfung

* Die App ruft `https://github.com/miri2577/FridaPrint/releases/latest/download/version.json` per HTTPS ab. Nur das als „Latest“ markierte stabile Release wird angeboten.
* Die Datei enthält Paketname, Versionscode, Versionsname, SHA-256 und die zum festen Tag gehörende APK-Adresse. Die App akzeptiert nur den vorgesehenen Pfad im Repository `miri2577/FridaPrint` und die GitHub-Downloadserver.
* Nur ein höherer Android-Versionscode bietet ein Update an. Die App prüft vor dem Speichern die Prüfsumme, Paketkennung, Version und Signatur der APK gegen die installierte App. Android prüft die Signatur erneut bei der Installation.
* Der öffentliche Fingerabdruck der offiziellen Signatur liegt in [signer.sha256](signer.sha256). Selbst signierte Builds haben einen anderen Schlüssel und brauchen ihren eigenen Updatekanal.

## Neue Version veröffentlichen

Beide Dateien eines Releases tragen immer die Namen `FridaPrint.apk` und `version.json`. Das Tag ist `v` gefolgt von `versionName`, zum Beispiel `v1.1`. Für jede Folgeversion sowohl `versionCode` als auch `versionName` in AndroidManifest.xml erhöhen. Den Stand prüfen und nach main übertragen. Die Veröffentlichung legt einen neuen Tag an.

### Prüflauf ohne Signierschlüssel

**Actions → Android-Build prüfen → Run workflow** führt die Tests aus und baut die unsignierte APK. Das Artefakt dient der Prüfung und kann erst nach Signierung mit dem Originalschlüssel als Update installiert werden. Dieser Lauf veröffentlicht kein Release.

### Über GitHub Actions

1. Unter **Settings → Secrets and variables → Actions** zwei Repository-Secrets anlegen. `ANDROID_KEYSTORE_B64` enthält den vollständigen ursprünglichen PKCS12-Schlüssel in Base64, `ANDROID_KEYSTORE_PASSWORD` das zugehörige Passwort. Beide bleiben geheim. Eine gesicherte Kopie des Originalschlüssels und seines Passworts außerhalb des Projekts aufbewahren.
2. Unter **Actions → Frida Print → Run workflow** den Branch main wählen. Ohne Veröffentlichung entsteht ein Testartefakt. Für einen öffentlichen Release die Option **Als öffentliches GitHub-Release veröffentlichen** aktivieren.
3. Der Workflow ist auf manuellen Start im Hauptprojekt auf main beschränkt. Der Build überprüft den Fingerabdruck vor der Veröffentlichung. Nur die beiden Release-Dateien werden hochgeladen. Die Signierdaten sind weder für Testläufe aus Pull Requests noch für Forks vorgesehen.

### Auf einem vertrauenswürdigen Rechner

Die lokale Veröffentlichung funktioniert auch ohne GitHub-Actions-Secrets. Du benötigst das Android SDK wie im README, Python 3, Git und die GitHub CLI mit Schreibzugriff auf das Repository. Setze `KEYSTORE` auf den Pfad zum Originalschlüssel. Das Passwort kann in der zugehörigen Datei mit der zusätzlichen Endung `.pass` liegen. Bewahre beide außerhalb des Repositorys auf.

```bash
./build.sh
python3 tools/release.py
```

Der zweite Befehl erzeugt nach der Signaturprüfung die beiden Dateien im Ordner `build/release/`. Nach dem Test veröffentlicht folgender Befehl vom aktuellen Stand des Hauptbranches aus beide Dateien zusammen.

```bash
python3 tools/release.py --publish
```

Anschließend auf [Releases](https://github.com/miri2577/FridaPrint/releases) den Tag, beide Dateien und die Markierung „Latest“ prüfen. Eine bereits vergebene Versionsnummer oder einen bereits bestehenden Tag lehnt das Skript ab.

### Bereits lokal signierte APK über GitHub Actions veröffentlichen

Bei diesem Verfahren bleibt der Signierschlüssel auf dem eigenen Rechner. Der Workflow liest die APK aus dem Zweig `release/v<Versionsname>` und prüft sie mit dem Code aus main. Nur eine korrekt signierte APK mit passendem Paketnamen und identischer Version wird akzeptiert. Der öffentliche Release verweist auf den getesteten Stand von main.

1. Den aktuellen Stand von main mit dem ursprünglichen Schlüssel bauen. Mit `python3 tools/release.py` die Signatur und Paketdaten lokal prüfen.
2. Für die neue Version einen eigenen Zweig erstellen. Darin ausschließlich die fertige signierte APK als `release/FridaPrint.apk` hinzufügen. Der Beispielzweig für Version 1.1 ist `release/v1.1`. Das Verzeichnis und die Datei sind öffentlich. Keine Schlüssel oder Passwörter hinzufügen.
3. Unter **Actions → Signierte APK veröffentlichen → Run workflow** den Zweig **main** auswählen und starten. Die Versionsdatei entsteht aus den geprüften APK-Daten und dem Manifest auf main.
4. Den erfolgreichen Lauf und die beiden öffentlichen Dateien prüfen. Die zusätzliche Kopie im Release-Zweig ist für das Herunterladen von Updates entbehrlich.
