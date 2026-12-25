"""Draws every layer of the approved sheets again from the game's tables, and prints how far each is off.

Run: python -B tools/pigment/compare_sheets.py <species> <build/concept folder that holds the sheets' layers>
The sheets of the Brachiosaurus and the Triceratops were drawn on the V2 skins; the same paint, laid out for another
model. So the texels come from the V2 files and the colours from the table of today's file.
"""
import struct
import sys
import zlib
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
import json  # noqa: E402

import make_tables as mt  # noqa: E402
import species as sp  # noqa: E402
import step  # noqa: E402


def read16(path):
    """The sheets' layers are 16-bit PNG files with no row filter; Pillow would cut them to 8 bits."""
    data, at, body = path.read_bytes(), 8, b""
    while at < len(data):
        size = struct.unpack(">I", data[at : at + 4])[0]
        kind = data[at + 4 : at + 8]
        if kind == b"IHDR":
            width, height, depth = struct.unpack(">IIB", data[at + 8 : at + 17])
        if kind == b"IDAT":
            body += data[at + 8 : at + 8 + size]
        at += 12 + size
    if depth != 16:
        return sp.read(path) / 255.0
    rows = np.frombuffer(zlib.decompress(body), np.uint8).reshape(height, -1)
    return rows[:, 1:].copy().view(">u2").reshape(height, width, 4) / 65535.0


def pairs(key, concept):
    """(layer in the mod, the painted file of the sheet, folder with one sub-folder per look, file name there)"""
    species, texture_set, sex = key
    names = {k: v for k, v in mt.SHEET_NAMES.get(key, {}).items()}
    if species == "tyrannosaurus_rex":
        for layer in sp.SKINS[key]:
            yield layer, sp.layer_file(*key, layer), concept / "pigment", f"{layer}.png"
        return
    old = mt.script({"brachiosaurus": "make_pigment_brachio", "gallimimus": "make_pigment_galli", "triceratops": "make_pigment_trike"}[species])
    if species == "gallimimus":
        skin = f"{texture_set or 'jp'}_{sex}"
        source, out = old.SKINS / f"{skin[:2].upper()} {sex}", concept / "pigment-galli" / skin
    else:
        skin = f"{'sorna' if texture_set else 'nublar'}_{sex}"
        source = old.SKINS / "/".join(old.SETS[skin]) if species == "brachiosaurus" else old.SKINS / old.SETS[skin][0]
        out = concept / ("pigment-brachio" if species == "brachiosaurus" else "pigment-trike") / skin
    files = {p.stem.split("_")[-1].replace("eyeyelids", "eyelids"): p for p in source.glob("*.png")}
    if species == "triceratops":
        files[sp.SKINS[key][-1]] = old.SKINS / f"horns/Brown/Trike_Brown_Horn1_v{old.SETS[skin][1]}.png"
    for layer in sp.SKINS[key]:
        file = files[names.get(layer, layer)]
        yield layer, file, out, file.name


def main():
    species, concept = sys.argv[1], Path(sys.argv[2])
    tables = json.loads((mt.OUT / f"{species}.json").read_text())["skins"]
    print("mean/largest difference in levels of 255, per look:", " ".join(c[:5] for c in mt.CONDITIONS.values()))
    for skin in tables:
        key = (species, skin["set"], skin["sex"])
        if key == ("tyrannosaurus_rex", "", "female"):
            continue
        for layer, source, folder, name in pairs(key, concept):
            rgba, row = sp.read(source), []
            for old_name, condition in mt.CONDITIONS.items():
                sheet = read16(folder / old_name / name)
                at = (rgba[..., 3] >= (128 if species == "tyrannosaurus_rex" or layer == "eyes" else 26)) & (sheet[..., 3] > 0)
                both = np.column_stack((rgba[at][:, :3], np.rint(sheet[at][:, :3] * 65535)))
                both, count = np.unique(both, axis=0, return_counts=True)
                ours = step.recolour(skin, layer, both[:, :3].astype(np.uint8), [condition])
                off = np.abs(ours - both[:, 3:] / 257).max(1)
                row.append(f"{np.average(off, weights=count):4.1f}/{off.max():3.0f}")
            print(f"{skin['set'] or '-':6}{skin['sex'][:1]} {layer:14}", " ".join(row), flush=True)


if __name__ == "__main__":
    main()
