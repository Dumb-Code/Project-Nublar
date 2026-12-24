"""Writes the table part of docs/art/f2.4-art-manifest.md: each layer file per set and sex, in drawing order.

Run from the repository root:  python -B tools/skins/manifest.py
The text above the line "<!-- tables -->" is written by hand and stays. It also checks each file: 1024 x 1024 RGBA,
and prints the count of texels that lie on no face of the model.
"""
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve()
sys.path[:0] = [str(HERE.parent), str(HERE.parents[1] / "pigment")]
import species as sp  # noqa: E402
from set_palettes import DETAILS, SETS_TEXT, fitted  # noqa: E402
from surface import load_faces, uv_mask  # noqa: E402

FILE = sp.ROOT / "docs/art/f2.4-art-manifest.md"
AGENT = {("velociraptor", "sorna"): "cut by code from the artist's skin", ("dilophosaurus", "jptg"): "cut by code from the artist's skin"}
MARK = "<!-- tables -->"


def kind(layer):
    if layer == "eyelids":
        return "eyelids"
    if layer.startswith("horn"):
        return "horn"
    return "detail (fixed)" if layer in DETAILS else "colour"


def horns(species, texture_set, sex):
    if species != "triceratops":
        return []
    end = "_v2" if sex == "male" and not texture_set else ""
    return [f"horn{n}{c}{end}" for c in ("", "_grey", "_black") for n in range(1, 5)] + [f"horn{n}_yellow" for n in range(1, 5)]


def main():
    tracked = set()
    lines = [MARK]
    for key in sp.SKINS:
        species, texture_set, sex = key
        mask = uv_mask(load_faces(sp.model_file(*key)))
        lines += ["", f"### {species}, {SETS_TEXT[texture_set]}, {sex}", "", f"Model: `{sp.model_file(*key).name.split('.')[0]}`", "", "| # | Layer | File | Role | Shared | Made by |", "| --- | --- | --- | --- | --- | --- |"]
        names = [n for n in sp.SKINS[key] if not n.startswith("horn")] + horns(*key)
        rows = [(n, sp.layer_file(*key, n)) for n in names]
        for n in range(len(rows)):
            if rows[n][0].endswith("_yellow"):
                rows[n] = (rows[n][0], sp.TX / f"triceratops/shared/{rows[n][0]}.png")
        lid = sp.layer_file(*key, "eyelids")
        if key[:2] == ("velociraptor", ""):
            lid = sp.ROOT / f"docs/mockups/skins/velociraptor-eyelids/{sex}/eyelids.png"
        if lid.exists():
            rows.append(("eyelids", lid))
        rows += [(f"{n} (on {m})", p) for n, (m, p) in fitted(*key).items()]
        folder = sp.TX / species / texture_set
        for other in sorted(folder.glob("on_*")):
            if species in ("brachiosaurus", "velociraptor"):
                rows += [(f"{n} (on {other.name[3:]})", p) for n in sp.SKINS[key] if n != "quills" for p in (other / sex / f"{n}.png", other / "shared" / f"{n}.png") if p.exists()]
        for n, (layer, path) in enumerate(rows, 1):
            image = sp.read(path)
            assert image.shape == (1024, 1024, 4), path
            on = layer.partition("(on ")[2].rstrip(")")
            where = uv_mask(load_faces(sp.MODELS / f"{on}.geo.json")) if on else mask
            stray = int(((image[..., 3] > 0) & ~where).sum())
            if stray:
                print(path.relative_to(sp.ROOT).as_posix(), "stray texels:", stray)
            made = "an agent" if on or (layer == "eyelids" and species not in ("gallimimus", "triceratops")) else AGENT.get(key[:2], "the artist")
            if path.is_relative_to(sp.ROOT / "docs"):
                made += " (approved, for Task 27 to copy)" if layer == "eyelids" else ": cut by code from the artist's JWD skin (approved, for Task 27 to copy)"
                made = made.replace("the artist: ", "")
            base = sp.TX if path.is_relative_to(sp.TX) else sp.ROOT
            tracked.add(path)
            lines.append(f"| {n} | {layer} | `{path.relative_to(base).as_posix()}` | {kind(layer.split(' ')[0])} | {'yes' if path.parent.name == 'shared' else 'no'} | {made} |")
    head = FILE.read_text(encoding="utf8").split(MARK)[0] if FILE.exists() else ""
    FILE.write_text(head + "\n".join(lines) + "\n", encoding="utf8", newline="\n")
    print(len(tracked), "files")


if __name__ == "__main__":
    main()
