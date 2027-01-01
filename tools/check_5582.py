#!/usr/bin/python3
"""Lokalen BlueZ-Status lesen, ohne Scan, Kopplung oder Verbindungsaufbau."""
import re
import sys

SPP = "00001101-0000-1000-8000-00805f9b34fb"
MODEL = re.compile(r"silver[ _-]?gear[ _-]?5582|silver[ _-]?gear|hprt|(?<!\d)5582(?!\d)", re.I)
APP_NAME = re.compile(r"silvergear[ _-]?5582(?:[ _-].*)?", re.I)


def status(value):
    return "unbekannt" if value is None else ("ja" if value else "nein")


def report(objects):
    adapters = [obj["org.bluez.Adapter1"] for obj in objects.values()
                if "org.bluez.Adapter1" in obj]
    if not adapters:
        return "BlueZ meldet keinen Bluetooth-Adapter."
    lines = ["Bluetooth eingeschaltet: " + status(any(a.get("Powered") for a in adapters))]
    count = 0
    for obj in objects.values():
        device = obj.get("org.bluez.Device1", {})
        name = device.get("Name", "")
        # Nur die Modellbezeichnung ausgeben, auch bei Seriennummern im Namen.
        match = MODEL.search(name) or MODEL.search(device.get("Alias", ""))
        if not match:
            continue
        count += 1
        services = {uuid.lower() for uuid in device.get("UUIDs", [])}
        live = device.get("Connected") and device.get("ServicesResolved")
        spp = "gemeldet" if SPP in services else "nicht aufgeführt"
        lines.extend([
            f"Kandidat {count} – Namensbestandteil: {match.group()}",
            "Gekoppelt: " + status(device.get("Paired")),
            "Verbunden: " + status(device.get("Connected")),
            "SPP (Bluetooth Classic, 0x1101): " + spp +
            (" (Dienste aufgelöst)" if live else " (nur lokaler Stand, aktuell unbestätigt)"),
            "Name passt zum Filter von Frida Print: " +
            status(bool(APP_NAME.fullmatch(name)) if name else None),
        ])
    if not count:
        lines.append("Kein passender Name in der lokalen Geräteliste. Kein Scan durchgeführt.")
    return "\n".join(lines)


def main():
    try:
        import dbus
    except ImportError:
        sys.exit("Das Python-Modul dbus fehlt. Bitte /usr/bin/python3 verwenden.")
    try:
        bus = dbus.SystemBus()
        bluez = bus.get_object("org.bluez", "/", introspect=False)
        objects = bluez.GetManagedObjects(dbus_interface="org.freedesktop.DBus.ObjectManager")
    except dbus.DBusException as error:
        sys.exit("BlueZ nicht erreichbar. Geräte unbekannt. " + str(error.get_dbus_name()))
    print(report(objects))


if __name__ == "__main__":
    main()
