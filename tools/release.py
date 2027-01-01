"""Build and validate the two assets of a public Frida Print release."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]
REPO = "miri2577/FridaPrint"
PACKAGE = "de.fridaprint.atelier"
APK = "FridaPrint.apk"
INDEX = "version.json"


def config():
    tree = ElementTree.parse(ROOT / "AndroidManifest.xml").getroot()
    ns = "{http://schemas.android.com/apk/res/android}"
    name = tree.attrib[ns + "versionName"]
    code = int(tree.attrib[ns + "versionCode"])
    if (tree.attrib["package"] != PACKAGE or not 1 <= code <= 2100000000 or
            not re.fullmatch(r"[0-9]{1,6}(?:[.][0-9]{1,6}){1,2}", name)):
        raise ValueError("Android-Paket oder Versionsnummer ungültig")
    return dict(packageName=PACKAGE, versionCode=code, versionName=name,
                apkUrl=f"https://github.com/{REPO}/releases/download/v{name}/{APK}")


def run(*cmd):
    return subprocess.check_output(cmd, cwd=ROOT, text=True).strip()


def verify(apk, meta):
    bt = Path(os.environ.get("BUILD_TOOLS") or (Path(os.environ["ANDROID_HOME"]) / "build-tools/35.0.0"))
    info = run(bt / "aapt2", "dump", "badging", apk).splitlines()[0]
    expected = "package: name='{packageName}' versionCode='{versionCode}' versionName='{versionName}'".format(**meta)
    if not info.startswith(expected):
        raise ValueError("Falsches Paket oder falsche Version")
    report = run(bt / "apksigner", "verify", "--print-certs", apk)
    fingerprints = re.findall(r"^Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-f]{64})$", report, re.M)
    if fingerprints != [(ROOT / "signer.sha256").read_text().strip()]:
        raise ValueError("Falscher Signierschlüssel")


def files(apk, directory):
    apk = apk.resolve()
    meta = config()
    if not 0 < apk.stat().st_size <= 48 * 1024 * 1024:
        raise ValueError("Ungültige APK-Größe")
    verify(apk, meta)
    directory = directory.resolve()
    directory.mkdir(exist_ok=True, parents=True)
    dest = directory / APK
    if apk != dest:
        shutil.copyfile(apk, dest)
    meta["sha256"] = hashlib.sha256(dest.read_bytes()).hexdigest()
    index = directory / INDEX
    index.write_text(json.dumps(meta, indent=2) + "\n")
    return dest, index


def publish(apk, index):
    meta = json.loads(index.read_bytes())
    version = meta["versionName"]
    tag = "v" + version
    commit = run("git", "rev-parse", "HEAD")
    if run("git", "status", "--porcelain", "--untracked-files=no"):
        raise ValueError("Lokale Änderungen zuerst einchecken")
    repo = json.loads(run("gh", "api", f"repos/{REPO}"))
    if repo["full_name"] != REPO or repo["visibility"] != "public":
        raise ValueError("Öffentliches Zielprojekt nicht bestätigt")
    main = run("gh", "api", f"repos/{REPO}/commits/main", "--jq", ".sha")
    if commit != main:
        raise ValueError("Nur der aktuelle Stand von main darf veröffentlicht werden")
    releases = json.loads(run("gh", "release", "list", "-R", REPO, "--exclude-drafts",
                              "--exclude-pre-releases", "--limit", "1", "--json", "tagName"))
    if releases:
        prev = json.loads(run("gh", "release", "download", "-R", REPO, "-p", INDEX, "-O", "-"))
        if prev["packageName"] != PACKAGE or int(prev["versionCode"]) >= meta["versionCode"]:
            raise ValueError("Keine neue Version oder falsches Paket")
    # gh creates a draft, uploads both assets, then publishes it. Existing tags are protected.
    if run("gh", "api", f"repos/{REPO}/git/matching-refs/tags/{tag}", "--jq",
           f'.[] | select(.ref=="refs/tags/{tag}") | .ref'):
        raise ValueError("Dieser Tag ist bereits vergeben")
    notes = ("Für Android ab Version 9. FridaPrint.apk herunterladen und öffnen. "
             "Installierte Versionen können mit derselben Signatur aktualisiert werden. "
             "Updateprüfung über das Logo unter „Für Erwachsene · Drucker & mehr“. "
             "Ein Tipp auf Drucken startet den Bluetooth-Druck direkt. Druckerstatus und Farbwahl findest du im Erwachsenenbereich.")
    print(run("gh", "release", "create", tag, apk, index, "-R", REPO, "--target", commit,
              "--title", f"Frida Print {version}", "--latest", "--notes", notes))
    latest = json.loads(run("gh", "api", f"repos/{REPO}/releases/latest"))
    if latest["tag_name"] != tag or {a["name"] for a in latest["assets"]} != {APK, INDEX}:
        raise RuntimeError("Veröffentlichung konnte nicht bestätigt werden")
    if json.loads(run("gh", "release", "download", "-R", REPO, "-p", INDEX, "-O", "-")) != meta:
        raise RuntimeError("Online-Version weicht ab")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--apk", type=Path, default=ROOT / "build" / APK)
    p.add_argument("--output", type=Path, default=ROOT / "build/release")
    p.add_argument("--publish", action="store_true")
    args = p.parse_args()
    pair = files(args.apk, args.output)
    if args.publish:
        publish(*pair)
