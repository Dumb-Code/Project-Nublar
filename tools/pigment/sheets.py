"""Draws the picture sheets of F2.4 from the game's tables, the painted layers and the pattern generator.

Run from the repository root:  python -B tools/pigment/sheets.py looks <species> <set or -> <sex> <out.png>
                               python -B tools/pigment/sheets.py patterns <out.png>
                               python -B tools/pigment/sheets.py stacks <out.png>
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import patterns as pt  # noqa: E402
import species as sp  # noqa: E402
import step  # noqa: E402
from draw import FRONT, HEAD, INK, SIDE, View, board, text  # noqa: E402
from surface import Surface  # noqa: E402

NAMES = {"tyrannosaurus_rex": "Tyrannosaurus rex"}
LOOKS = "albino amelanistic leucistic piebald hypomelanistic isabelline ino vitiligo melanistic erythristic xanthic axanthic anerythristic cyan".split()
SETS = {"": "Nublar", "sorna": "Sorna", "jw": "Jurassic World", "jptg": "JPTG"}
# The layers that a white patch leaves alone: everything that is not skin.
NO_PATCH = ("eyes", "mouth", "teeth", "nostrils", "claws", "toes", "horn", "quills")


class Animal:
    def __init__(self, species, texture_set, sex):
        self.key = (species, texture_set, sex)
        self.layers = sp.layers_of(*self.key)
        model = sp.model_file(*self.key)
        self.surface = Surface(model)
        self.body = pt.Body(self.surface, sp.parents_of(model), self.surface.blocks_of(self.layers["eyes"][..., 3]))
        data = json.loads((sp.ART / f"pigment/{species}.json").read_text())["skins"]
        self.skin = next(s for s in data if (s["set"], s["sex"]) == (texture_set, sex))
        self.alpha = sp.stack(self.layers)[..., 3] >= 26

    def title(self):
        species, texture_set, sex = self.key
        return f"{NAMES.get(species, species.capitalize())}, {SETS[texture_set]} {sex}"

    def view(self, size, head=False):
        if not head:
            return View(self.surface.faces, size, SIDE, self.alpha)
        eye = np.mean(self.body.eye_points, 0)
        length = self.body.back_of_head - self.body.muzzle
        return View(self.surface.faces, size, HEAD, self.alpha, eye + [0, -0.1 * length, -0.12 * length], 1.7 * length)

    def draw(self, shown=(), patch=None, strength=1.0, rule="add"):
        """patch: the strength of each block."""
        grid = None if patch is None else np.kron(self.surface.grid(patch), np.ones((4, 4), np.uint8))
        done = {}
        for name, rgba in self.layers.items():
            at = rgba[..., 3] > 0
            colours, where = np.unique(rgba[at][:, :3], axis=0, return_inverse=True)
            where = where.ravel()
            coat = step.recolour(self.skin, name, colours, list(shown), strength, rule)
            texels = coat[where]
            if grid is not None and not name.startswith(NO_PATCH):
                pair = np.column_stack((colours[where], grid[at]))
                both, back = np.unique(pair, axis=0, return_inverse=True)
                back = back.ravel()
                # the coat colour of each different pair of painted colour and patch strength
                first = np.zeros(len(both), int)
                first[back] = where
                texels = step.patched(self.skin, name, both[:, :3], coat[first], both[:, 3])[back]
            out = rgba.copy()
            out[at, :3] = np.clip(np.rint(texels), 0, 255)
            done[name] = out
        return sp.stack(done)


def pattern(animal, kind, seed, seeds=None, coverage=None):
    (low, high), (least, most) = pt.RANGES[kind]
    seeds = seeds or (low + high) // 2
    return pt.patch_mask(animal.body, kind, seed, seeds, coverage or round((least + most) / 2, 3))


def with_frill(animal, view):
    """The Dilophosaurus shows its open frill only in a clip: the sheet has a picture of one half in the corner."""
    faces = [f for f in animal.surface.faces if f["bone"].startswith("frill") and "Right" in f["bone"]]
    if animal.key[0] != "dilophosaurus":
        return view.draw
    corner = View(faces, (190, 190), FRONT, animal.alpha)

    def draw(skin):
        image = view.draw(skin)
        image.paste(corner.draw(skin), (4, 206))
        return image

    return draw


def looks(species, texture_set, sex, out):
    animal = Animal(species, "" if texture_set == "-" else texture_set, sex)
    size = (760, 400)
    draw = with_frill(animal, animal.view(size))
    tiles = [("Unchanged", draw(animal.draw()))]
    for name in LOOKS:
        patch = pattern(animal, {"piebald": "extremities", "vitiligo": "face_first"}[name], 11) if name in ("piebald", "vitiligo") else None
        tiles.append((name.capitalize(), draw(animal.draw([name], patch))))
    board(animal.title(), tiles, 3, size).save(out)


def row(animal, seeds, size):
    side, head = animal.view(size), animal.view(size, True)
    skins = [animal.draw()] + [animal.draw(patch=pattern(animal, kind, seeds)) for kind in pt.KINDS]
    names = ["Unchanged", *(k.replace("_", " ").capitalize() for k in pt.KINDS)]
    return [(f"{n}", side.draw(s)) for n, s in zip(names, skins)] + [("", head.draw(s)) for s in skins]


def patterns(out):
    size = (560, 330)
    old = Image.open(sp.ROOT / "docs/mockups/2026-12-21-pigment-patterns-approved.png").convert("RGB")
    parts = []
    for key, seed in ((("tyrannosaurus_rex", "", "male"), 21), (("triceratops", "", "female"), 21), (("brachiosaurus", "sorna", "male"), 7)):
        animal = Animal(*key)
        parts.append(board(f"{animal.title()}: the generator, seed {seed}", row(animal, seed, size), 7, size))
    width = parts[0].width
    old = old.resize((width, round(old.height * width / old.width)), Image.Resampling.LANCZOS)
    sheet = Image.new("RGB", (width, 64 + old.height + sum(p.height for p in parts)), INK)
    text(sheet, 20, 34, "Approved on 2026-12-21", 30)
    sheet.paste(old, (0, 64))
    y = 64 + old.height
    for part in parts:
        sheet.paste(part, (0, y))
        y += part.height
    sheet.save(out)


PAIRS = (("albino", "axanthic"), ("melanistic", "erythristic"), ("hypomelanistic", "xanthic"))


def stacks(out):
    size, parts = (620, 340), []
    for key in (("tyrannosaurus_rex", "", "male"), ("triceratops", "", "female")):
        animal, tiles = Animal(*key), []
        view = animal.view(size)
        for first, second in PAIRS:
            tiles += [(first.capitalize(), view.draw(animal.draw([first]))), (second.capitalize(), view.draw(animal.draw([second])))]
            tiles.append(("A: both, the rule of the plan", view.draw(animal.draw([first, second]))))
            tiles.append(("B: both, the second keeps its own colour", view.draw(animal.draw([first, second], rule="own"))))
        parts.append(board(f"{animal.title()}: two conditions at once", tiles, 4, size))
    sheet = Image.new("RGB", (sum(p.width for p in parts), parts[0].height), INK)
    x = 0
    for part in parts:
        sheet.paste(part, (x, 0))
        x += part.width
    sheet.save(out)


if __name__ == "__main__":
    {"looks": looks, "patterns": patterns, "stacks": stacks}[sys.argv[1]](*sys.argv[2:])
