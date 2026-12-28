#!/usr/bin/env python3
"""Generate Hiddify/Veloce-style GitHub release notes for Vesper VPS.

Usage: release_notes.py <version> <owner/repo>
Prints Markdown: Highlights (from CHANGELOG.md section for the version)
plus a Downloads table with badge links and per-asset download counters.
"""

import re
import sys
from pathlib import Path


def highlights(version):
    candidates = [Path("CHANGELOG.md"), Path(__file__).resolve().parent.parent / "CHANGELOG.md"]
    text = next(c for c in candidates if c.exists()).read_text(encoding="utf-8")
    match = re.search(
        rf"^## \[{re.escape(version)}\][^\n]*\n(.*?)(?=^## \[|\Z)",
        text,
        re.M | re.S,
    )
    if not match:
        return f"Vesper VPS {version}."
    body = match.group(1).strip()
    body = re.sub(r"^---\s*$", "", body, flags=re.M).strip()
    return body or f"Vesper VPS {version}."


def main():
    version, repo = sys.argv[1].lstrip("v"), sys.argv[2]
    asset = f"Vesper-VPS-{version}-universal.apk"
    url = f"https://github.com/{repo}/releases/download/v{version}/{asset}"
    badge = "https://img.shields.io/badge/APK-Universal-101719?logo=android"
    count = (
        f"https://img.shields.io/github/downloads/{repo}/v{version}/{asset}"
        "?displayAssetName=false&label=%20&color=green"
    )
    lines = [
        "# Highlights",
        highlights(version),
        "",
        "## Downloads",
        "",
        "**Download based on your device:**",
        "",
        "**بر اساس دستگاه خود دانلود کنید:**",
        "",
        "<table>",
        "<thead><tr><th>OS</th><th>Download</th><th>Downloads</th></tr></thead>",
        "<tbody>",
        "<tr>",
        "  <td>Android</td>",
        f'  <td><a href="{url}"><img src="{badge}" alt="APK-Universal"></a></td>',
        f'  <td><a href="{url}"><img src="{count}" alt="downloads"></a></td>',
        "</tr>",
        "</tbody>",
        "</table>",
        "",
        "> [!NOTE]",
        "> One universal APK works on every Android architecture — Vesper VPS",
        "> contains no native libraries. The APK ships with a `.sha256`",
        "> checksum file beside it. Minimum Android version: 6.0.",
        "",
        f"Full changelog: https://github.com/{repo}/blob/main/CHANGELOG.md",
    ]
    print("\n".join(lines))


if __name__ == "__main__":
    main()
