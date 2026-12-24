"""Cuts the layers of a skin set out of the artist's flat skin, texel for texel (F2.4, D935).

Run:  python -B tools/skins/cut_layers.py [set ...] [--assets <ProjectNublar-Assets folder>]
Sets: see SETS. With no set it cuts all of them. Then run cut_sheets.py for the checks and the pictures.

base.png is the whole painted animal, so a layer that is not drawn never leaves a hole. Every other layer holds exact
copies of its texels, and a texel is in one of them at most. The head quills of the Sorna raptor and the open frill of
the Dilophosaurus are in their own layers only. Texels of the flat skin that no face of the mod's model shows are left
out. A layer that is the same for both sexes goes once into the folder shared.
A block (4 x 4 texels) goes to a layer by its colour (OKLab) and by the body part that shows it.
"""
import argparse
import math
import re
from collections import Counter
from pathlib import Path

import numpy as np
from PIL import Image

from cuboid_render import load_bb, load_geo

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "common/src/main/resources/assets/projectnublar"
TX = RES / "textures/entity"
MOCKUPS = ROOT / "docs/mockups/skins"
SIDES = ("east", "west")


def find_assets():
    """The ProjectNublar-Assets folder that lies beside or above this checkout"""
    for folder in Path(__file__).resolve().parents:
        if (folder / "ProjectNublar-Assets").is_dir():
            return folder / "ProjectNublar-Assets"
    return None


def load(path):
    return np.asarray(Image.open(path).convert("RGBA"))


def oklab(rgb):
    c = np.asarray(rgb, float) / 255
    c = np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
    lms = np.cbrt(c @ np.array([[.4122214708, .2119034982, .0883024619], [.5363325363, .6806995451, .2817188376],
                                [.0514459929, .1073969566, .6299787005]]))
    return lms @ np.array([[.2104542553, 1.9779984951, .0259040371], [.7936177850, -2.4285922050, .7827717662],
                           [-.0040720468, .4505937099, -.8086757660]])


def cells(face):
    """The blocks (row, column in the 256 x 256 UV) of a face as a grid from the face's top-left corner"""
    u, v, w, h = face["rect"]
    us = list(range(math.floor(min(u, u + w) + 1e-6), math.ceil(max(u, u + w) - 1e-6)))
    vs = list(range(math.floor(min(v, v + h) + 1e-6), math.ceil(max(v, v + h) - 1e-6)))
    us, vs = us[::-1] if w < 0 else us, vs[::-1] if h < 0 else vs
    return [[(b, a) for a in us] for b in vs]


def block(c):
    return np.s_[c[0] * 4:c[0] * 4 + 4, c[1] * 4:c[1] * 4 + 4]


# ---- what goes where: the layer of a block, or None for the body colour, which stays in the base ----
# L = lightness 0 to 1, a = green (-) to red (+), b = blue (-) to yellow (+)

HEAD = re.compile("head|snout|jaw|eye_|cheek|crest")
EYE = re.compile("forehead|eye_")
CLAW = re.compile("^claw|^toeClaw")
FINGER = re.compile("Finger")
FOOT = re.compile("^foot|^toe(Left|Right)")
ARM = re.compile("^bicep|^forearm")
UNDER = re.compile("^belly|^chest|^pubis|^shoulderUnder|^tailLower|^throat|^jawLower|^head2|^neckFlap")


def raptor_female(bone, face, row, col, L, a, b):
    if CLAW.search(bone) or (bone.startswith("foot") and face == "north" and row and L < .4 and a < .02):
        return "claws"
    if HEAD.search(bone):
        if bone.startswith(("teeth", "cheek")) or (a > .05 and b > .015 and L > .5):
            return "mouth"
        if a > .018 and L < .66 and re.search("forehead|eye_|^head$", bone):
            return "eyesockets"
    if FOOT.search(bone) or FINGER.search(bone) or (bone.startswith("ankle") and row >= 5 and L < .77):
        return "feet"
    limit = .55 if UNDER.search(bone) else .7 if ARM.search(bone) or HEAD.search(bone) else .775  # with the faded marks
    if L < limit and a < (.014 if L < .7 else .006):
        return "stripes"
    if UNDER.search(bone) or (face == "down" and re.search("^hips|^tail[123]", bone)):
        return "belly"
    if ARM.search(bone) or HEAD.search(bone) or bone.startswith(("neck", "ankle", "tail4")):
        return None
    return "belly" if (a > .0105 and b < .017) or (bone == "tail3" and a > .0065 and b < .0125) else None


def raptor_male(bone, face, row, col, L, a, b):
    if bone.startswith("quills"):
        return "quills"
    if CLAW.search(bone) or (bone.startswith("foot") and face == "north" and row and L < .4 and a < .02):
        return "claws"
    if HEAD.search(bone):
        if bone.startswith(("teeth", "cheek")) or (a > .06 and b > .02 and L > .52):
            return "mouth"
        if EYE.search(bone) and b < -.015 and L < .45:
            return "eyesockets"
    if b < .004 and L > .5:
        return "blue"
    if FOOT.search(bone) or FINGER.search(bone) or (a > (.045 if bone in ("tail3", "tail4") else .052) and L < .52):
        return "red"
    if L < .385 and a < .022:
        return "stripes"
    if L > .56:
        return "belly"
    return "stripes" if a < .012 else None


def dilo_details(bone, face, row, L, a, b):
    if bone.startswith("teeth"):
        return "teeth"
    if CLAW.search(bone) or (bone.startswith("foot") and face == "north" and row and L < .36 and a > -.003):
        return "claws"
    if bone.startswith("cheek"):
        return "mouth"
    inside = (bone.startswith("jawLower") and face == "up") or (bone in ("jawUpper1", "jawUpper2", "head") and face == "down")
    if inside and (a > .02 or b < -.003) or (bone.startswith(("jawLower", "eye_")) and a > .05 and b < .035 and L > .4):
        return "mouth"
    return None


def dilo_jptg(bone, face, row, col, L, a, b):
    if bone.startswith("frill"):
        if a > .035:
            return "frillsred"
        return "frillsgreen" if face == "south" and b > .015 and .275 < L < .5 else "frills"
    detail = dilo_details(bone, face, row, L, a, b)
    if detail:
        return detail
    if a > .025 and L < .5:
        return "pattern"
    if b < .017 and L > .5:
        return "whiteoutline"
    if L > .63:
        return "belly"
    return "back" if L < .335 and re.search("^thigh|^calf|^ankle|^foot|^jaw|^snout", bone) else None


def dilo_jp_male(bone, face, row, col, L, a, b):
    if bone.startswith("frill"):
        return "frillsred" if a > .08 and math.degrees(math.atan2(b, a)) < 54 else "frills"
    detail = dilo_details(bone, face, row, L, a, b)
    if detail:
        return detail
    if a > .035 or (re.search("^crest|^head$|^eye_", bone) and a > .012):
        return "red"
    if FINGER.search(bone):
        return "belly" if face == "south" else "red"
    if bone.startswith(("ankle", "foot")):  # the pads and the dark lines between them; the green of the foot is body
        return "red" if a > .002 and L < .6 else None
    if re.search("^thigh|^calf|^snout|^jawUpper", bone) and L < .465 and (b > .027 or bone in ("snout4", "jawUpper2")):
        return "back"
    if L < (.46 if bone.startswith("tail") else .43):
        return "pattern"
    return "belly" if L > .625 else None


RAPTOR = "assets/dinosaurs/velociraptor/"
DILO = "assets/dinosaurs/dilophosaurus/textures/showcase/"
SETS = {
    "velociraptor-sorna-female": dict(
        title="Velociraptor Sorna, female",
        model=RAPTOR + "models/velociraptor_adult_JP3.bbmodel", rule=raptor_female,
        flat=RAPTOR + "textures/showcase/JP3/velociraptor_adult_female_JP3.png", out=TX / "velociraptor/sorna/female",
        geo="velociraptor_sorna", shared=("claws", "mouth"),
        small=8,
        layers=["belly", "stripes", "eyesockets", "feet", "claws", "mouth", "nostrils", "eyes"]),
    "velociraptor-sorna-male": dict(
        title="Velociraptor Sorna, male",
        model=RAPTOR + "models/velociraptor_adult_JP3.bbmodel", rule=raptor_male,
        flat=RAPTOR + "textures/showcase/JP3/velociraptor_adult_male_JP3.png", out=TX / "velociraptor/sorna/male",
        geo="velociraptor_sorna", shared=("claws", "mouth"),
        layers=["belly", "red", "stripes", "blue", "eyesockets", "claws", "mouth", "nostrils", "eyes", "quills"]),
    "dilophosaurus-jptg": dict(
        title="Dilophosaurus JPTG, one body for both sexes",
        model="dilophosaurus", rule=dilo_jptg, flat=DILO + "jptg/dilophosaurus_adult_JPTG.png",
        open=DILO + "jptg/dilophosaurus_adult_JPTG_frillopen.png", out=TX / "dilophosaurus/jptg/shared",
        layers=["back", "belly", "pattern", "whiteoutline", "mouth", "nostrils", "teeth", "eyes", "claws",
                "frills", "frillsgreen", "frillsred"]),
    "dilophosaurus-jp-male": dict(
        title="Dilophosaurus JP male, from the JWD skin",
        model="dilophosaurus", rule=dilo_jp_male, flat=DILO + "jwd/dilophosaurus_adult_JWD.png",
        open=DILO + "jwd/dilophosaurus_adult_JWD_frillopen.png", out=MOCKUPS / "dilophosaurus-jp-male",
        layers=["back", "belly", "pattern", "red", "mouth", "nostrils", "teeth", "eyes", "claws",
                "frills", "frillsred"]),
}
OWN_ONLY = re.compile("^quills|^frill")  # parts that are in their own layers and not in the base


def model_faces(spec, assets):
    if spec["model"].endswith(".bbmodel"):
        faces = load_bb(assets / spec["model"])
    else:
        faces = load_geo(RES / f"geckolib/models/entity/{spec['model']}.geo.json")
    return [f for f in faces if f["rect"][2] and f["rect"][3]]


def layer_file(spec, layer):
    """Where a layer of a set lies: in the folder of the set and sex, or in the folder shared beside it"""
    folder = spec["out"].parent / "shared" if layer in spec.get("shared", ()) else spec["out"]
    return folder / f"{layer}.png"


def on_model(spec):
    """True for a texel that a face of the mod's own model shows. The model of the artist has some faces more."""
    shown = np.zeros((1024, 1024), bool)
    for f in load_geo(RES / f"geckolib/models/entity/{spec.get('geo', spec['model'])}.geo.json"):
        u, v, w, h = (4 * x for x in f["rect"])
        (left, right), (top, bottom) = sorted((u, u + w)), sorted((v, v + h))
        shown[math.floor(top + 1e-4):math.ceil(bottom - 1e-4), math.floor(left + 1e-4):math.ceil(right - 1e-4)] = True
    return shown


def painted(spec, assets):
    """The artist's flat skin (of the Dilophosaurus: the one with the open frill)"""
    return load(assets / spec.get("open", spec["flat"]))


def is_eye(rgb):
    """True for a texel of the eyeball: the coloured ring, the pupil or the white spot"""
    L, a, b = oklab(rgb)
    return b > .08 or a > .095 or L > .93 or (L < .25 and b < .01)


def groups(grid, names, label):
    """The groups of blocks of one layer on a face that touch at a side, each with the layers round it"""
    left = {(i, j) for i, line in enumerate(grid) for j, c in enumerate(line) if names[c] == label}
    while left:
        todo, group, around = [left.pop()], [], set()
        while todo:
            i, j = todo.pop()
            group.append(grid[i][j])
            for y, x in ((i - 1, j), (i + 1, j), (i, j - 1), (i, j + 1)):
                if (y, x) in left:
                    left.remove((y, x))
                    todo.append((y, x))
                elif 0 <= y < len(grid) and 0 <= x < len(grid[0]) and names[grid[y][x]] != label:
                    around.add(names[grid[y][x]])
        yield group, around


def tidy(faces, names, small):
    """A few stray blocks of body colour in the belly, of belly in the body colour or of the dark back on the side of the
    thigh go to the paint round them."""
    for f in faces:
        for group, around in list(groups(cells(f), names, "back")):
            if len(group) < 3 and f["bone"].startswith("thigh"):
                for c in group:
                    names[c] = "pattern" if "pattern" in around and "whiteoutline" not in around else None
        for label, other in () if HEAD.search(f["bone"]) else (("belly", None), (None, "belly")):
            for group, around in list(groups(cells(f), names, label)):
                if len(group) < small and other in around and (small > 3 or around == {other}):
                    for c in group:
                        names[c] = other


def mirrored(bone):
    """The bone on the other side of the body, the bone itself if it is in the middle, or None for a right bone"""
    if bone == "thighLeft":
        return ("thighRight", "legUpperRight")
    if bone == "jawLower1B":
        return ("jawLower1C",)
    for left, right in (("Left", "Right"), ("left", "right"), ("LSorna", "RSorna")):
        if left in bone:
            return (bone.replace(left, right),)
        if right in bone:
            return ()
    return (re.sub("L$", "R", bone),)


def same_on_both_sides(tex, faces, names):
    """Two mirrored blocks of the same paint get the same layer. Returns how many had two layers."""
    by, changed = {(f["bone"], f["face"]): cells(f) for f in faces}, 0
    for (bone, side), grid in by.items():
        for twin in mirrored(bone):
            other = by.get((twin, {"east": "west", "west": "east"}.get(side, side)))
            if other is None or len(other) != len(grid) or len(other[0]) != len(grid[0]):
                continue
            for line, twin_line in zip(grid, other):
                for c, d in zip(line, twin_line[::-1]):
                    near = abs(tex[block(c)][..., :3].astype(int) - tex[block(d)][::, ::-1, :3]).max() <= 8
                    if near and names[c] != names[d]:
                        names[d] = names[c]
                        changed += 1
    return changed


def cut(spec, tex, faces):
    """({layer: 1024 x 1024 bool}, the bool of the base)"""
    take = {n: np.zeros((1024, 1024), bool) for n in spec["layers"]}
    base, names, details = np.zeros((1024, 1024), bool), {}, {}
    for f in faces:
        own = bool(OWN_ONLY.search(f["bone"]))
        for i, line in enumerate(cells(f)):
            for j, c in enumerate(line):
                if c in names:
                    continue
                seen = tex[block(c)][..., 3] > 0
                base[block(c)] = seen & (not own)
                colours = Counter(map(tuple, tex[block(c)][seen][:, :3].tolist()))
                if len(colours) > 1 and not own and not f["bone"].startswith("teeth"):  # a block with an eye or nostril
                    if EYE.search(f["bone"]):
                        details[c] = "eyes", [k for k in colours if is_eye(k)]
                    else:
                        details[c] = "nostrils", [k for k in colours if k != colours.most_common(1)[0][0]]
                skin = [k for k, _ in colours.most_common() if c not in details or k not in details[c][1]]
                names[c] = spec["rule"](f["bone"], f["face"], i, j, *oklab(skin[0])) if skin else None
    tidy(faces, names, spec.get("small", 3))
    spec["evened"] = same_on_both_sides(tex, faces, names)
    for c, name in names.items():
        seen, rest = tex[block(c)][..., 3] > 0, np.zeros((4, 4), bool)
        if c in details:
            layer, colours = details[c]
            for k in colours:
                rest |= (tex[block(c)][..., :3] == k).all(-1)
            take[layer][block(c)] = rest & seen
        if name:
            take[name][block(c)] = seen & ~rest
    return take, base


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("sets", nargs="*", metavar="set", help=", ".join(SETS))
    parser.add_argument("--assets", type=Path, default=find_assets())
    args = parser.parse_args()
    for name in args.sets or SETS:
        spec = SETS[name]
        tex = painted(spec, args.assets)
        take, base = cut(spec, tex, model_faces(spec, args.assets))
        shown = on_model(spec)
        for layer, mask in [("base", base), *take.items()]:
            mask = mask & shown
            out = np.zeros_like(tex)
            out[mask] = tex[mask]
            file = layer_file(spec, layer)
            file.parent.mkdir(parents=True, exist_ok=True)
            Image.fromarray(out).save(file)
            print(name, layer, int(mask.sum()), "texels")


if __name__ == "__main__":
    main()
