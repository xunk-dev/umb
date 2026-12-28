import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ANDROID = "{http://schemas.android.com/apk/res/android}"
TOOLS = "{http://schemas.android.com/tools}"
ALLOWED_PERMISSIONS = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
    "android.permission.WRITE_EXTERNAL_STORAGE",
}
FORBIDDEN_PERMISSIONS = {
    "android.permission.READ_MEDIA_IMAGES",
    "android.permission.READ_MEDIA_VIDEO",
    "android.permission.READ_MEDIA_AUDIO",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.SYSTEM_ALERT_WINDOW",
}


def manifests():
    for path in sorted(ROOT.glob("*/src/main/AndroidManifest.xml")):
        yield path


def check(path, errors):
    name = path.relative_to(ROOT)
    for node in ET.parse(path).getroot().iter():
        value = node.get(ANDROID + "name", "")
        removal = node.get(TOOLS + "node") == "remove"
        if node.tag.startswith("uses-permission") and not removal:
            if value in FORBIDDEN_PERMISSIONS:
                errors.append(f"{name}: permission {value} is forbidden")
            elif value not in ALLOWED_PERMISSIONS:
                errors.append(f"{name}: permission {value} is not on the allowed list")
        if node.tag == "application" and node.get(ANDROID + "allowBackup") == "true":
            errors.append(f"{name}: allowBackup must be false")


def main():
    errors = []
    for path in manifests():
        check(path, errors)
    for error in errors:
        print(error)
    print(f"manifest: {len(errors)} problem(s)")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
