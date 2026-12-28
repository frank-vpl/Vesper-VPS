"""Run from any directory. Check all locale keys and application resource references."""
from pathlib import Path
from xml.etree import ElementTree as XML
import re

main = Path(__file__).resolve().parents[1] / "app/src/main"
for path in main.rglob("*.xml"):
    XML.parse(path)

def keys(path):
    names = [entry.attrib["name"] for entry in XML.parse(path).findall("string")]
    assert len(set(names)) == len(names), f"Duplicate resources in {path}"
    return set(names)

baseline = keys(main / "res/values/strings.xml")
languages = sorted(main.glob("res/values*/strings.xml"))
for path in languages:
    assert keys(path) == baseline, (path, keys(path) ^ baseline)
for path in main.rglob("*"):
    if path.suffix not in {".java", ".kt", ".xml"}:
        continue
    used = set(re.findall(r"(?:R\.string\.|@string/)(\w+)", path.read_text()))
    assert not used - baseline, (path, used - baseline)
print(f"XML and string references OK. {len(baseline)} keys across {len(languages)} locales.")
