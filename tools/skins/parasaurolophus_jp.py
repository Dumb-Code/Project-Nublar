"""Two changes to the JP skins of the Parasaurolophus, after import_skins.py has copied the artist's files.

Run from the repository root: python -B tools/skins/parasaurolophus_jp.py
1. The female's "color" layer has a red paint and a yellow one. A recolour gives a layer one hue, so each paint gets a
   layer of its own, "red" and "yellow": a player can pick both, and the patch keeps its two colours (lead, 2026-12-29).
2. No layer paints a part of the underside of the lower jaw. Each of those texels gets the nearest painted colour of its
   own face, in the layer that has it (lead, 2026-12-29). The rest of each file stays as the artist made it.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path[:0] = [str(Path(__file__).resolve().parents[1] / "pigment")]
import species as sp  # noqa: E402
import step  # noqa: E402
from surface import load_faces  # noqa: E402

FOLDER = sp.TX / "parasaurolophus"
JAW = ("jawLower1", "jawLower2")
RED_BELOW = 30  # the hue in OKLab, in degrees: the red paints have 13 to 17, the yellow and orange ones 44 to 91


def save(path, rgba):
    Image.fromarray(rgba).save(path)


def split_the_patch():
    source = FOLDER / "female/color.png"
    if not source.exists():
        return
    rgba = sp.read(source)
    lab = step.oklab(rgba[..., :3] / 255.0)
    red = np.degrees(np.arctan2(lab[..., 2], lab[..., 1])) % 360 < RED_BELOW
    for name, at in (("red", red), ("yellow", ~red)):
        out = np.where((at & (rgba[..., 3] > 0))[..., None], rgba, 0).astype(np.uint8)
        save(FOLDER / f"female/{name}.png", out)
        print(name, (out[..., 3] > 0).sum(), "texels")
    source.unlink()


def paint_the_chin(sex):
    layers = {n: rgba.copy() for n, rgba in sp.layers_of("parasaurolophus", "", sex).items() if not n.startswith("crest_")}
    solid = sp.stack(layers)[..., 3] >= 26
    changed = {}
    for face in load_faces(sp.MODELS / "parasaurolophus.geo.json"):
        if face["bone"] not in JAW:
            continue
        u, v, w, h = (4 * n for n in face["uv"])
        (left, right), (top, bottom) = sorted((round(u), round(u + w))), sorted((round(v), round(v + h)))
        holes = np.argwhere(~solid[top:bottom, left:right])
        if not len(holes):
            continue
        painted = np.argwhere(solid[top:bottom, left:right]) + (top, left)
        if not len(painted):  # a whole face: the paint of the jaw beside it
            painted = np.argwhere(solid[top - 4 : bottom + 4, left - 4 : right + 4]) + (top - 4, left - 4)
        for y, x in holes + (top, left):
            near = painted[((painted - (y, x)) ** 2).sum(1).argmin()]
            name = next(n for n, rgba in reversed(layers.items()) if rgba[(*near, 3)] >= 250)
            layers[name][y, x] = layers[name][tuple(near)]
            changed[name] = changed.get(name, 0) + 1
    for name in changed:
        save(sp.layer_file("parasaurolophus", "", sex, name), layers[name])
    print(sex, "chin:", changed or "nothing to paint")


if __name__ == "__main__":
    split_the_patch()
    for one in ("female", "male"):
        paint_the_chin(one)
