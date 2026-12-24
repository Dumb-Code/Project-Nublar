"""Draws eyelids: the shape of the eyes layer a step off the skin colour beside the eye, with a line in strong contrast where the lid closes.

Run from the repository root:  python -B tools/skins/eyelids.py
Writes eyelids.png beside the eyes layer of each skin below, and the sheet docs/mockups/skins/eyelids.png.
The mod's own eyelids of the Nublar raptor lie on an old place of the UV map. This tool replaces no file, so the new
ones go to docs/mockups/skins/velociraptor-eyelids/.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "pigment"))
import species as sp  # noqa: E402
from draw import HEAD, View, board  # noqa: E402
from step import less_chroma, oklab, to_rgb  # noqa: E402
from surface import load_faces  # noqa: E402

DRAFTS = sp.ROOT / "docs/mockups/skins"
SKINS = [k for k in sp.SKINS if k[0] in ("tyrannosaurus_rex", "velociraptor", "dilophosaurus", "brachiosaurus") and k != ("dilophosaurus", "jptg", "male")]
LID, LIGHTEST, LINE = 0.07, 0.44, 0.09  # OKLab lightness: the lid against the skin, the least of a lid, the closing line


def faces_of(faces):
    for f in faces:
        u, v, w, h = (4 * n for n in f["uv"])
        x, X, y, Y = *sorted((round(u), round(u + w))), *sorted((round(v), round(v + h)))
        if X > x and Y > y:
            yield f, np.s_[y:Y, x:X]


def lid_and_line(skin):
    """The lid is a step lighter than the skin (darker on a pale skin), and its closing line is nearly black, so the line
    never blends in. On a dark skin the lid goes up until the line shows on it."""
    light = skin[0] - LID if skin[0] > 0.6 else max(skin[0] + LID, LIGHTEST)
    return [np.rint(to_rgb(less_chroma(np.array([[value, *(skin[1:] * share)]])))[0] * 255).astype(int) for value, share in ((light, 1), (LINE, 0.3))]


def lids(eyes, skin, faces):
    """skin: the stacked skin without its eyes layer."""
    out, eye, done = np.zeros_like(eyes), eyes[..., 3] >= 128, set()
    for face, box in faces_of(faces):
        at = eye[box]
        if not at.any() or str(box) in done:
            continue
        done.add(str(box))
        near = np.zeros_like(at)
        ys, xs = np.nonzero(at)
        near[max(0, ys.min() - 3) : ys.max() + 4, max(0, xs.min() - 3) : xs.max() + 4] = True
        near &= ~at & (skin[box][..., 3] == 255)
        colours, count = np.unique(skin[box][near][:, :3], axis=0, return_counts=True)
        if not len(colours):
            continue
        lab = oklab(colours / 255.0)
        alike = np.sqrt(((lab[:, None] - lab[None]) ** 2).sum(2)) < 0.07
        most = (alike * count).sum(1).argmax()  # the largest group of like colours, then its commonest one
        lid = colours[np.where(alike[most], count, 0).argmax()]
        lid, line = lid_and_line(oklab(lid[None] / 255.0)[0])
        part = out[box]
        part[at] = [*lid, 255]
        # The lid closes on the lowest straight row of three texels or more. Down is the model's down, not the map's.
        turned = abs(face["r"][1]) > abs(face["d"][1])
        down = (face["r"][1] < 0) == (face["uv"][2] > 0) if turned else (face["d"][1] < 0) == (face["uv"][3] > 0)
        rows = [n for n, amount in enumerate(at.sum(0 if turned else 1)) if amount >= 3]
        row = rows[-1 if down else 0]
        low = np.zeros_like(at)
        low[np.s_[:, row] if turned else row] = True
        low &= at
        part[low] = [*line, 255]
        out[box] = part
    return out


def main():
    tiles = []
    for species, texture_set, sex in SKINS:
        layers = sp.layers_of(species, texture_set, sex)
        faces = load_faces(sp.model_file(species, texture_set, sex))
        lid = lids(layers["eyes"], sp.stack({n: v for n, v in layers.items() if n != "eyes"}), faces)
        folder = sp.TX / species / texture_set / sex
        if texture_set == "jptg":  # one skin for both sexes
            sex, folder = "shared", folder.parent / "shared"
        folder = sp.DRAFTS.get((species, texture_set, sex), folder)
        if (species, texture_set) == ("velociraptor", ""):
            folder = DRAFTS / "velociraptor-eyelids" / sex
        folder.mkdir(parents=True, exist_ok=True)
        Image.fromarray(lid).save(folder / "eyelids.png")
        whole = sp.stack(layers)
        shut = sp.stack({**layers, "eyelids": lid})
        eye_faces = [f for f, box in faces_of(faces) if (layers["eyes"][box][..., 3] >= 128).any()]
        side = max(eye_faces, key=lambda f: (f["p"] + f["r"] / 2 + f["d"] / 2)[0])
        centre = side["p"] + side["r"] / 2 + side["d"] / 2
        wide = {"tyrannosaurus_rex": 22, "velociraptor": 13, "dilophosaurus": 14, "brachiosaurus": 16}[species]
        view = View(faces, (420, 300), HEAD, whole[..., 3] >= 26, centre, wide)
        name = f"{species.split('_')[0].capitalize()} {texture_set.upper() if texture_set == 'jptg' else texture_set.capitalize() or 'Nublar'} {sex if sex != 'shared' else 'both sexes'}"
        tiles += [(name, view.draw(whole)), ("asleep", view.draw(shut))]
        print(name, int((lid[..., 3] > 0).sum()), "texels")
    board("Eyelids: awake and asleep", tiles, 6, (420, 300)).save(DRAFTS / "eyelids.png")


if __name__ == "__main__":
    main()
