"""Drafts the natural colour palettes of the F2.4 skin sets with tools/palettes/draft_palettes.py (its measures, tiers
and weights), and draws the look sheet: six rolled animals per set and sex (D572).

Run from the repository root:  python -B tools/skins/set_palettes.py [<file name in docs/art/palettes, without .json>]
An entry has the form of look.palettes in a species file. An entry with "model" is a layer that is fitted to that model.
"""
import json
import random
import sys
from pathlib import Path

import numpy as np

HERE = Path(__file__).resolve()
sys.path[:0] = [str(HERE.parents[1] / "pigment"), str(HERE.parents[1] / "palettes")]
arguments, sys.argv = sys.argv, [sys.argv[0], str(HERE.parents[2])]
import draft_palettes as drafter  # noqa: E402
import species as sp  # noqa: E402
from draw import SIDE, View, board  # noqa: E402
from surface import load_faces  # noqa: E402

OUT, SHEETS = sp.ROOT / "docs/art/palettes", sp.ROOT / "docs/mockups/palettes"
DETAILS = {"eyes", "mouth", "nostrils", "teeth", "claws", "toes", "frills", "frillsgreen", "frillswhite", "frillsred", "color"}
SETS_TEXT = {"": "base set", "sorna": "set `sorna`", "jw": "set `jw`", "jptg": "set `jptg`", "jp3": "set `jp3`", "tlw": "set `tlw`"}
FILES = {
    "velociraptor-sorna": ("velociraptor", "sorna", ("female", "male")),
    "velociraptor-nublar-crest": ("velociraptor", "", ("female", "male")),
    "dilophosaurus-jptg": ("dilophosaurus", "jptg", ("female", "male")),
    "dilophosaurus-jp-male": ("dilophosaurus", "", ("male",)),
    "triceratops-sorna": ("triceratops", "sorna", ("female", "male")),
    "brachiosaurus-sorna": ("brachiosaurus", "sorna", ("female", "male")),
    "gallimimus-jw": ("gallimimus", "jw", ("female", "male")),
    "parasaurolophus-jp3": ("parasaurolophus", "jp3", ("female", "male")),
    "parasaurolophus-jw": ("parasaurolophus", "jw", ("female", "male")),
    "parasaurolophus-tlw": ("parasaurolophus", "tlw", ("female", "male")),
}


def colour_layers(key):
    return [n for n in sp.SKINS[key] if n not in DETAILS and not n.startswith(("horn", "crest_"))]


def fitted(species, texture_set, sex):
    """{layer: (model, path)}: the raptor's crest, and the male's head quills, on the other model."""
    if species != "velociraptor":
        return {}
    model = "velociraptor" if texture_set else "velociraptor_sorna"
    folder = sp.TX / "velociraptor" / texture_set / f"on_{model}" / sex
    return {n: (model, folder / f"{n}.png") for n in ("crest", "quills") if (folder / f"{n}.png").exists()}


def entry(layer, sex, path, model, colour_range, above=()):
    """above: the files of the layers over a base; a base texel that one of them repeats is that layer's paint."""

    def texels(_path, _species, _sex, _above=()):
        image = sp.read(path)
        own = drafter.uv_mask(model, sex, image.shape[:2])
        for other in map(sp.read, above):
            own &= ~((other[..., 3] == 255) & (other[..., :3] == image[..., :3]).all(-1))
        image = image[own].astype(float) / 255
        return image[image[:, 3] >= drafter.MIN_ALPHA][:, :3]

    drafter.texels = texels
    start, _, _, palettes, medians = drafter.draft(path, model, sex, colour_range)
    return {"layer": layer, "sex": sex, "median": medians, "palettes": drafter.joined([drafter.palette_json(p, start) for p in palettes])}


def to_rgb(h, s, l):
    c = (1 - np.abs(2 * l - 1)) * s
    k = (np.array([0, 8, 4]) + h / 30) % 12
    return l[:, None] - (c / 2)[:, None] * np.clip(np.minimum(k - 3, 9 - k), -1, 1)


def rolled(rgba, item, colour_range, dice):
    """The layer in one natural roll: every texel takes the rolled hue and moves by the roll minus the median."""
    palette = dice.choices(item["palettes"], [p["weight"] for p in item["palettes"]])[0]
    hue = dice.uniform(*palette["hue"])
    middle = [item["median"]["saturation"], item["median"]["lightness"]]
    roll = [dice.uniform(*palette[k]) for k in ("saturation", "lightness")]
    move = [colour_range * (r - m) / 100 for r, m in zip(roll, middle)]
    out, at = rgba.copy(), rgba[..., 3] > 25
    colours, where = np.unique(rgba[at][:, :3], axis=0, return_inverse=True)
    _, s, l = drafter.exact_hsl(colours / 255.0)
    new = to_rgb(hue, np.clip(s / 100 + move[0], 0, 1), np.clip(l / 100 + move[1], 0, 1))
    out[at, :3] = np.rint(new * 255)[where.ravel()]
    return out


def make(name):
    species, texture_set, sexes = FILES[name]
    file = sp.ROOT / f"common/src/main/resources/data/projectnublar/species/{species}.json"
    colour_range = json.loads(file.read_text(encoding="utf8"))["look"].get("colour_range", 1.0)
    entries, tiles, size = [], [], (430, 260)
    for sex in sexes:
        key = (species, texture_set, sex)
        model, rows = sp.model_file(*key).name.split(".")[0], []
        if name != "velociraptor-nublar-crest":
            names = colour_layers(key)
            files = {n: sp.layer_file(*key, n) for n in names}
            rows = [entry(n, sex, files[n], model, colour_range, [files[m] for m in names[1:]] if n == "base" else ()) for n in names]
        extra = [{**entry(n, sex, path, m, colour_range), "model": m} for n, (m, path) in fitted(*key).items()]
        entries += rows + extra
        if rows:
            layers, dice = sp.layers_of(*key), random.Random(f"{name} {sex}")
            view = View(load_faces(sp.model_file(*key)), size, SIDE, sp.stack(layers)[..., 3] >= 26)
            tiles.append((f"{sex.capitalize()}, as painted", view.draw(sp.stack(layers))))
            for n in range(1, 7):
                skin = {k: v for k, v in layers.items()}
                for row in rows:
                    skin[row["layer"]] = rolled(layers[row["layer"]], row, colour_range, dice)
                # a solid colour layer is laid twice, as in the game
                doubled = {(k, i): v for k, v in skin.items() for i in range(2 if any(r["layer"] == k for r in rows) else 1)}
                tiles.append((f"Roll {n}", view.draw(sp.stack(doubled))))
    OUT.mkdir(parents=True, exist_ok=True)
    text = [json.dumps({k: v for k, v in e.items() if k != "palettes"})[:-1] + ', "palettes": [\n      ' + ",\n      ".join(map(json.dumps, e["palettes"])) + "\n    ]}" for e in entries]
    head = f'{{\n  "species": "{species}", "set": "{texture_set}", "colour_range": {colour_range},\n  "palettes": [\n    '
    (OUT / f"{name}.json").write_text(head + ",\n    ".join(text) + "\n  ]\n}\n", encoding="utf8", newline="\n")
    if tiles:
        SHEETS.mkdir(parents=True, exist_ok=True)
        board(f"{name}: natural colours of clones", tiles, 7, size).save(SHEETS / f"{name}.png")
    print(name, len(entries), "entries")


if __name__ == "__main__":
    for file_name in arguments[1:] or FILES:
        make(file_name)
