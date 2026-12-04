#!/usr/bin/env python3
"""Generate the icon pack's appfilter.xml from tools/app_map.json.

Usage:
    python3 tools/make_appfilter.py

Why a script (appfilter.xml's own note): hand-editing hundreds of entries
does not scale. The map file is the source of truth; appfilter.xml is the
generated artifact — never hand-edit it.

Schema (tools/app_map.json):
    {
      "icons": [
        { "package": "com.example.app", "activity": "com.example.app.Main",
          "icon": "ic_girih_star" },
        ...
      ]
    }
  * "activity" is optional; without it the entry is package-level.
  * "icon" must name a drawable in iconpack/src/main/res/drawable/.

HONEST CAVEAT: the appfilter format is community-documented (Nova/ADW
lineage), not officially published. Component names change with app updates
and resolve differently per host launcher — validate every entry empirically
before a release. The two sample entries shipped in app_map.json are
examples, not guarantees.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
MAP = ROOT / "app_map.json"
OUT = ROOT.parent / "iconpack" / "src" / "main" / "res" / "xml" / "appfilter.xml"

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!--
    GENERATED FILE — do not hand-edit.
    Source of truth: tools/app_map.json. Regenerate: python3 tools/make_appfilter.py

    Maps third-party app components to this pack's drawables (Nova/ADW
    "appfilter" format). Component names are community-documented and must
    be validated empirically per host launcher before every release.
-->
"""


def component_of(entry: dict) -> str:
    package = entry["package"].strip()
    activity = entry.get("activity", "").strip()
    if not package:
        raise ValueError(f"entry missing package: {entry!r}")
    if not activity:
        return f"ComponentInfo{{{package}/}}"
    return f"ComponentInfo{{{package}/{activity}}}"


def main() -> int:
    data = json.loads(MAP.read_text(encoding="utf-8"))
    entries = data.get("icons", [])

    lines = [HEADER, "<resources>"]
    for entry in entries:
        name = entry.get("icon", "").strip()
        if not name:
            raise ValueError(f"entry missing icon: {entry!r}")
        lines.append(
            f'    <item component="{component_of(entry)}" drawable="{name}" />'
        )
    lines.append("</resources>")

    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Wrote {len(entries)} entr{'y' if len(entries) == 1 else 'ies'} to {OUT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())