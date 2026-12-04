#!/usr/bin/env python3
"""Ensure archive compilation, modification and original-game attribution survive both locales."""
from pathlib import Path
import xml.etree.ElementTree as ET
import html
urls = [
    "https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142393820",
    "https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142398139",
]
for locale in ("values", "values-ru"):
    root = ET.parse(Path("app/src/main/res") / locale / "strings.xml").getroot()
    about = html.unescape(root.find("./string[@name='about_text']").text)
    for credit in ("dpsmpx", "neon5916", "Hollow Shell", "Gregory Klyushnikov", "Eugene Zinoviev", "Codebrew Software", *urls):
        assert credit in about, (locale, credit)
for name in ("README.md", "MOD_PACKS.md", "community-import/README.md"):
    source = Path(name).read_text(encoding="utf-8")
    for credit in ("dpsmpx", "neon5916", "Hollow Shell", *urls):
        assert credit in source, (name, credit)
print("Archive attribution and original About credits PASS")
