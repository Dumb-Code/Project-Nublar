"""Pick a 10 % sample of each group's text files for the coverage review.

Binary files (.png, .ogg, .nbt) and translation files are skipped. At least
2 files per group. Seeded, so the sample can be re-drawn.
Usage: python sample.py <pilot folder> <seed>
"""
import math
import random
import sys
from pathlib import Path

SKIP = (".png", ".ogg", ".nbt")


def main(folder, seed):
    folder = Path(folder)
    rnd = random.Random(int(seed))
    out = []
    for m in sorted((folder / "manifests").glob("[A-Z].txt")):
        files = [f for f in m.read_text().split("\n") if f and not f.endswith(SKIP)
                 and not ("/lang/" in f and not f.endswith("en_us.json"))
                 and not ("/guidebook/" in f and f.endswith(".xml") and not f.endswith("en_us.xml"))]
        n = max(2, math.ceil(len(files) * 0.10))
        pick = sorted(rnd.sample(files, min(n, len(files))))
        out.append(f"## {m.stem} ({len(pick)} of {len(files)} text files)")
        out += [f"- {p}" for p in pick] + [""]
    (folder / "coverage_review_sample.md").write_text("\n".join(out), encoding="utf-8")
    print("\n".join(l for l in out if l.startswith("##")))


if __name__ == "__main__":
    main(*sys.argv[1:])
