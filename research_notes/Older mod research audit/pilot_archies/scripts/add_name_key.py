"""Append a Yarn name key to each ledger: every intermediary name it uses, translated.

Usage: python add_name_key.py <pilot folder> <mappings.tiny> <GROUP> [GROUP...]
Only the named groups are touched, so agents editing other ledgers are safe.
Replaces an earlier key section if one is there.
"""
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from yarn_lookup import load  # noqa: E402

HEAD = "## Yarn name key (generated)"


def main(folder, tiny, *groups):
    if not groups:
        sys.exit("Name your group letter as the last argument, e.g. ... mappings.tiny C. Nothing was changed.")
    names = load(tiny)
    for ledger in [Path(folder) / "ledger" / f"{g}.md" for g in groups]:
        text = ledger.read_text(encoding="utf-8").split("\n" + HEAD)[0].rstrip()
        ids = sorted(set(re.findall(r"\b(?:class|method|field)_\d+\b", text)),
                     key=lambda s: (s.split("_")[0], int(s.split("_")[1])))
        if not ids:
            ledger.write_text(text + "\n", encoding="utf-8")
            continue
        rows = [f"| {i} | {names.get(i, ('?', '', 'not found'))[1] or '-'} | {names.get(i, ('?', '', 'not found'))[2]} |" for i in ids]
        key = [HEAD, "", "Yarn 1.21.1+build.3 names for the intermediary ids in this ledger. Where a row's own guess differs, the key is right.", "",
               "| Intermediary | Owner | Yarn name |", "|---|---|---|"] + rows
        ledger.write_text(text + "\n\n" + "\n".join(key) + "\n", encoding="utf-8")
        print(f"{ledger.name}: {len(ids)} names")


if __name__ == "__main__":
    main(*sys.argv[1:])
