"""Puts the artist's eyelid drawing on the eyes of the skins that have no lid on today's model.

The artist drew one lid for every animal (ProjectNublar-Assets: Big Eatie and Little Eatie, Velociraptor Sorna,
Triceratops, Gallimimus): the shape of the eye in a dark tone of the skin, a lighter bulge, dark corners and a dark
crease under the bulge. DRAWING is that lid, 5 x 5 as on Big Eatie. The Sorna raptors keep the artist's three colours and the
Nublar raptors the artist's crease; the other lids take the tones of the drawing on the skin beside the eye.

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
DRAWING = ["EEEEE", "EBBBE", "CBBBC", "ECCCE", "EEEEE"]  # edge, bulge, crease; a round eye has no corners
TONES = {"B": 0.94, "E": 0.77, "C": 0.58}  # the lightness of each paint against the skin
LIFT, LIFT_TO = 0.08, 0.42  # on a dark skin the bulge goes lighter than the skin, up to this, so the crease shows
OWN = {  # the artist's colours of the same animal
    ("velociraptor", "sorna", "female"): {"B": "371e1e", "E": "2a1818", "C": "211212"},
    ("velociraptor", "sorna", "male"): {"B": "2e2e39", "E": "23232b", "C": "1b1b21"},
    ("velociraptor", "", "female"): {"C": "160e0b"},
    ("velociraptor", "", "male"): {"C": "160e0b"},
}


def faces_of(faces):
    for f in faces:
        u, v, w, h = (4 * n for n in f["uv"])
        x, X, y, Y = *sorted((round(u), round(u + w))), *sorted((round(v), round(v + h)))
        if X > x and Y > y:
            yield f, np.s_[y:Y, x:X]


def on_skin(skin):
    """{paint: colour in OKLab} of a lid on a skin colour."""
    light = {n: skin[0] * tone for n, tone in TONES.items()}
    light["B"] = max(light["B"], min(skin[0] + LIFT, LIFT_TO))
    return {n: less_chroma(np.array([[value, *skin[1:]]]))[0] for n, value in light.items()}


def blobs(eye):
    """The connected groups of texels of the eyes layer, as sets of (y, x)."""
    left = set(zip(*(n.tolist() for n in np.nonzero(eye))))
    while left:
        group, todo = set(), [left.pop()]
        while todo:
            y, x = todo.pop()
            group.add((y, x))
            for near in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
                if near in left:
                    left.remove(near)
                    todo.append(near)
        yield group


def skin_beside(skin, eye, group):
    """The commonest colour of the largest group of like colours round an eye."""
    ys, xs = np.array(sorted(group)).T
    box = np.s_[max(0, ys.min() - 3) : ys.max() + 4, max(0, xs.min() - 3) : xs.max() + 4]
    colours, count = np.unique(skin[box][~eye[box] & (skin[box][..., 3] == 255)][:, :3], axis=0, return_counts=True)
    lab = oklab(colours / 255.0)
    alike = np.sqrt(((lab[:, None] - lab[None]) ** 2).sum(2)) < 0.07
    most = (alike * count).sum(1).argmax()
    return colours[np.where(alike[most], count, 0).argmax()]


def lids(key, eyes, skin, faces):
    """skin: the stacked skin without its eyes layer."""
    out, eye = np.zeros_like(eyes), eyes[..., 3] >= 128
    for group in blobs(eye):
        ys, xs = np.array(sorted(group)).T
        inside = [f for f, box in faces_of(faces) if box[0].start <= ys.min() and ys.max() < box[0].stop and box[1].start <= xs.min() and xs.max() < box[1].stop]
        if not inside:
            continue
        colours = {n: np.rint(to_rgb(c[None])[0] * 255).astype(int) for n, c in on_skin(oklab(skin_beside(skin, eye, group)[None] / 255.0)[0]).items()}
        colours |= {n: list(bytes.fromhex(c)) for n, c in OWN.get(key, {}).items()}
        drawing = np.array([list(row) for row in DRAWING])
        if (np.ptp(ys), np.ptp(xs)) != (4, 4):  # not an eye: a stray patch of the eyes layer
            drawing = np.full((np.ptp(ys) + 1, np.ptp(xs) + 1), "E")
        # The crease lies toward the model's down, not the map's.
        face = inside[0]
        turned = abs(face["r"][1]) > abs(face["d"][1])
        down = (face["r"][1] < 0) == (face["uv"][2] > 0) if turned else (face["d"][1] < 0) == (face["uv"][3] > 0)
        drawing = drawing if down else drawing[::-1]
        drawing = drawing.T if turned else drawing
        for y, x in group:
            out[y, x] = [*colours[drawing[y - ys.min(), x - xs.min()]], 255]
    return out


def main():
    tiles = []
    for species, texture_set, sex in SKINS:
        layers = sp.layers_of(species, texture_set, sex)
        faces = load_faces(sp.model_file(species, texture_set, sex))
        lid = lids((species, texture_set, sex), layers["eyes"], sp.stack({n: v for n, v in layers.items() if n != "eyes"}), faces)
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
