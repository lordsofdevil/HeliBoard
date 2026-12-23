"""Stops the build if the finished APK is not what we expect.

Usage: python3 check_apk.py path/to/app.apk
"""
import os
import re
import subprocess
import sys
from pathlib import Path

PACKAGE = "helium314.keyboard.globe"

# Everything the official HeliBoard 4.2 has. Nothing else is allowed.
ALLOWED_PERMISSIONS = {
    "android.permission.READ_CONTACTS",
    "android.permission.READ_USER_DICTIONARY",
    "android.permission.RECEIVE_BOOT_COMPLETED",
    "android.permission.VIBRATE",
    "android.permission.WRITE_USER_DICTIONARY",
    # Added by the androidx library, also in the official app. It is private to this app, so its
    # name starts with our package name.
    PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}


def read_manifest(apk):
    """Returns the manifest inside the APK as text."""
    versions = Path(os.environ["ANDROID_HOME"], "build-tools").glob("*/aapt2")
    aapt2 = max(versions, key=lambda p: [int(n) for n in re.findall(r"\d+", p.parent.name)])
    command = [aapt2, "dump", "xmltree", "--file", "AndroidManifest.xml", apk]
    return subprocess.run(command, check=True, capture_output=True, text=True).stdout


def find_problems(manifest):
    """Returns a list of everything that is wrong. An empty list means the APK is fine."""
    problems = []

    package = re.search(r'A: package="([^"]+)"', manifest)
    if not package or package[1] != PACKAGE:
        problems.append(f"wrong package name: {package and package[1]}")

    # each part starts with the name of one manifest element
    elements = re.split(r"^\s*E: ", manifest, flags=re.MULTILINE)
    requests = [e for e in elements if e.startswith("uses-permission")]
    if not requests:
        problems.append("found no permissions at all, so the check itself is broken")
    for request in requests:
        name = re.search(r':name\(0x01010003\)="([^"]+)"', request)
        if not name or name[1] not in ALLOWED_PERMISSIONS:
            problems.append(f"permission not allowed: {name[1] if name else request}")

    if "android.permission.INTERNET" in manifest:
        problems.append("INTERNET permission found")

    for value in re.findall(r":debuggable\(0x0101000f\)=(\S+)", manifest):
        if value != "false":
            problems.append("the app is debuggable")

    return problems


if __name__ == "__main__":
    found = find_problems(read_manifest(sys.argv[1]))
    for problem in found:
        print("ERROR:", problem)
    if found:
        sys.exit(1)
    print("APK check passed")
