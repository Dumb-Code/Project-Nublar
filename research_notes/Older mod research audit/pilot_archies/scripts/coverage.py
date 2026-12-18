"""Check that every file in a group manifest maps to a ledger row or to Plumbing.

A file is covered when its path appears in a row's Source cell (with or
without :lines), when a cited folder (ending in /) contains it, or when the
Plumbing list names it. Usage: python coverage.py <pilot folder> [GROUP...]
"""
import re
import sys
from pathlib import Path


def parse(ledger):
    text = ledger.read_text(encoding="utf-8")
    rows, cited = 0, set()
    plumbing = set()
    section = "table"
    for line in text.splitlines():
        if line.startswith("## Plumbing"):
            section = "plumbing"
            continue
        if line.startswith("## "):
            section = "other"
            continue
        if section == "table" and re.match(r"\|\s*[A-Z]-\d{3}", line):
            rows += 1
            cells = [c.strip() for c in line.strip().strip("|").split("|")]
            if len(cells) >= 4:
                for part in re.split(r";\s*", cells[3]):
                    part = part.strip().strip("`")
                    part = re.sub(r":[\d,\-– ]+$", "", part)
                    if part:
                        cited.add(part)
        elif section == "plumbing" and line.lstrip().startswith("- "):
            path = re.split(r"\s+[—-]\s+", line.lstrip()[2:], maxsplit=1)[0].strip().strip("`")
            plumbing.add(path)
    return rows, cited, plumbing


def covered(path, cited, plumbing):
    if path in cited or path in plumbing:
        return True
    return any(c.endswith("/") and path.startswith(c) for c in cited | plumbing)


def main(folder, groups):
    folder = Path(folder)
    groups = groups or sorted(p.stem for p in (folder / "manifests").glob("[A-Z].txt"))
    total_missing = 0
    for g in groups:
        manifest = (folder / "manifests" / f"{g}.txt").read_text().split("\n")
        manifest = [m for m in manifest if m]
        ledger = folder / "ledger" / f"{g}.md"
        if not ledger.exists():
            print(f"{g}: no ledger")
            total_missing += len(manifest)
            continue
        rows, cited, plumbing = parse(ledger)
        missing = [m for m in manifest if not covered(m, cited, plumbing)]
        n_plumb = sum(1 for m in manifest if m in plumbing or any(p.endswith("/") and m.startswith(p) for p in plumbing))
        print(f"{g}: files {len(manifest)}, covered {len(manifest) - len(missing)}, plumbing {n_plumb}, rows {rows}, missing {len(missing)}")
        for m in missing[:50]:
            print(f"   missing: {m}")
        total_missing += len(missing)
    print("PASS" if total_missing == 0 else f"FAIL: {total_missing} files not covered")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
