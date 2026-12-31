"""Makes the iOS texts from Android's strings.xml plus strings.json, which has what exists only here."""
import json
import plistlib
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

IOS = Path(__file__).resolve().parent.parent
RES = IOS.parent / "app/src/main/res"
FOLDERS = {"en": "values", "id": "values-in", "zh-Hans": "values-zh"}


def ios(text):
    """Android escapes and formats, as iOS writes them."""
    text = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m[1], 16)), text or "")
    text = text.replace("\\n", "\n").replace("\\'", "'").replace('\\"', '"').replace("\\@", "@")
    return re.sub(r"%(\d\$)?([sd])", lambda m: f"%{m[1] or ''}{'@' if m[2] == 's' else 'lld'}", text)


def main():
    own = json.loads((IOS / "Tools/strings.json").read_text(encoding="utf-8"))
    out = IOS / "Generated"
    shutil.rmtree(out, ignore_errors=True)
    names = None
    for language, extra in own.items():
        root = ET.parse(RES / FOLDERS.get(language, f"values-{language}") / "strings.xml").getroot()
        texts = {s.get("name"): ios(s.text) for s in root.iter("string")}
        texts |= {name: ios(text) for name, text in extra.items()}
        names = names or set(texts)
        if names != set(texts):
            sys.exit(f"{language}: texts differ from English: {sorted(names ^ set(texts))}")
        plurals = {p.get("name"): {
            "NSStringLocalizedFormatKey": "%#@n@",
            "n": {"NSStringFormatSpecTypeKey": "NSStringPluralRuleType", "NSStringFormatValueTypeKey": "lld",
                  **{i.get("quantity"): ios(i.text) for i in p}},
        } for p in root.iter("plurals")}
        folder = out / f"{language}.lproj"
        folder.mkdir(parents=True)
        for name, content in {
            "Localizable.strings": texts,
            "Localizable.stringsdict": plurals,
            "InfoPlist.strings": {"NSFaceIDUsageDescription": texts["face_id"]},
        }.items():
            (folder / name).write_bytes(plistlib.dumps(content))
    print(f"{len(own)} languages, {len(names)} texts")


main()
