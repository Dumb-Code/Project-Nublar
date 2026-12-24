"""Fits the skin of one model onto the other model of the species (D809).

    python -B tools/skins/refit.py [brachiosaurus] [velociraptor] [--assets <ProjectNublar-Assets>]

Brachiosaurus: writes the body layers of the four skins into textures/entity/brachiosaurus/ (on_brachiosaurus_sorna
and sorna/on_brachiosaurus) and the sheets docs/mockups/skins/brachiosaurus-refit-<sex>.png.
Velociraptor: a try on flat skins only. It writes docs/mockups/skins/raptor-try/ and velociraptor-refit-try.png.
With no species both run. The same input gives the same files. A failed check stops the run before it writes.
The method is in refit_lib.py. The tables below say where the cubes of the two models do not pair one to one.
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image

from refit_lib import (SIZE, Model, build_map, compare_sheet, load_bbmodel, load_geo, load_skin, move, panel, rect,
                       stack, texels)

ROOT = Path(__file__).resolve().parents[2]
MOD = ROOT / "common/src/main/resources/assets/projectnublar"
TX = MOD / "textures/entity"
MODELS = MOD / "geckolib/models/entity"
SHEETS = ROOT / "docs/mockups/skins"
SEXES = ("female", "male")
NO = None


def find_assets():
    for folder in Path(__file__).resolve().parents:
        if (folder / "ProjectNublar-Assets").is_dir():
            return folder / "ProjectNublar-Assets"
    raise SystemExit("ProjectNublar-Assets not found, give it with --assets")


def rows(count, *source):
    """An index list along y written from the top of the cube down (index 0 is the bottom)."""
    return [NO if r is NO else count - 1 - r for r in source][::-1]


def middle(model, *names):
    return np.mean([model.cubes[n]["R"] @ ((model.cubes[n]["lo"] + model.cubes[n]["hi"]) / 2) + model.cubes[n]["t"]
                    for n in names], axis=0)


# ---------------------------------------------------------------- checks

def check(T, layers, sources, texel_map, detail, own, skip=lambda n: False):
    """layers and sources: the same stack before and after. detail and own: the detail layers and the whole skin of
    the drawn model. A texel that is clear in its own skin too (the gaps between the teeth) may stay clear, and so may
    a base texel that is clear on the source under another layer (two rows on the forearms of the Nublar male)."""
    on_uv = np.zeros((SIZE, SIZE), bool)
    for n, cube in T.cubes.items():
        for d in cube["uv"]:
            on_uv[texels(cube, d)] = True
    for name, layer in layers.items():
        assert not (layer[..., 3] > 0)[~on_uv].any(), f"stray texel in {name}"
        have, want = (np.unique(x[x[..., 3] > 0], axis=0) for x in (layer, sources[name]))
        assert {tuple(c) for c in have} <= {tuple(c) for c in want}, f"new colour in {name}"
    body = stack(layers.values())
    assert np.array_equal(body, move(texel_map, stack(sources.values()))), "stack differs"
    mx, my = texel_map
    base_gap = (layers["base"][..., 3] < 255) & ((mx < 0) | (sources["base"][my, mx, 3] == 255))
    solid = ((body[..., 3] == 255) & ~base_gap) | (detail[..., 3] == 255) | (own[..., 3] < 255)
    for n, cube in T.cubes.items():     # faces that other cubes hide count too: a clip can show them
        for d in cube["uv"]:
            bare = 0 if skip(n) else (~solid[texels(cube, d)]).sum()
            assert not bare, f"{n} {d}: {bare} bare texels"


# ---------------------------------------------------------------- Brachiosaurus

B_NAMES = {"hips": "Pubis", "Hips_Cube": "hips", "body_breathing": "body", "shoulder1_breathing": "shoulder",
           "ChestCubee": "chest", "tail1#1": "tailUnder", "crestFemale1": "crest1", "crestFemale2": "crest2",
           "crestFemale4": "crest4", "crestFemale5": "crest5", "crestMale1": "crest1", "crestMale2": "crest2",
           "crestMale3": "crest4", "crestMale4": "crest5"}     # Nublar cube -> Sorna cube
# The two belly cubes have other lengths on each model. Their rows pair by place along the body, so that a stripe
# that ends on the belly still meets its other half on the flank.
B_ON_NUBLAR = {
    "belly": [("belly", {1: rows(29, *range(3, 18))})],
    "belly2": [("belly", {1: rows(29, *range(16, 29), *[NO] * 8), 2: list(range(9))}),
               ("belly2", {1: rows(14, *[NO] * 13, *range(2, 10))})]}
B_ON_SORNA = {
    "belly": [("belly", {1: rows(15, 2, 1, 0, *range(13), *[NO] * 13)}),
              ("belly2", {1: rows(21, *[NO] * 16, *range(13)), 2: [*range(9), 7, 6, 5]})],
    "belly2": [("belly2", {1: rows(21, *range(12, 21), 19, 18, 17, 16, 15)})]}
# The planes behind the corners of the mouth are clear on the Sorna skins. They show when the Nublar jaw opens, and
# they have the colour of the jaw beside them there.
B_FACES_ON_NUBLAR = {(n, d): ("jawLower1", d) for n in ("cheekLeft", "cheekRight") for d in ("east", "west")}
B_LAYERS = {"nublar": {"female": ("base", "belly", "back"), "male": ("base", "belly", "back", "blue")},
            "sorna": {s: ("base", "red", "belly", "stripes") for s in SEXES}}
DETAILS = ("eyes", "mouth", "nostrils", "toes")


def crest_of(sex):
    other = "crestMale" if sex == "female" else "crestFemale"
    return lambda n: not n.startswith(other)


def brachiosaurus(assets):
    art = assets / "assets/dinosaurs/brachiosaurus"
    nublar = Model(load_geo(MODELS / "brachiosaurus.geo.json"), [crest_of(s) for s in SEXES])
    sorna = Model(load_geo(art / "models/brachiosaurus_adult_JP3.geo.json"))
    paths = {("nublar", s, l): TX / f"brachiosaurus/{s}/{l}.png"
             for s in SEXES for l in (*B_LAYERS["nublar"][s], *DETAILS)}
    for s in SEXES:
        for i, l in enumerate((*B_LAYERS["sorna"][s], *DETAILS), 1):
            paths["sorna", s, l] = art / f"textures/_skins/jp3_{s}/brachiosaurus_adult_{s}_JP3_{i}_{l}.png"
    skin = {k: load_skin(p) for k, p in paths.items()}

    def pile(which, sex, names):
        return stack([skin[which, sex, l] for l in names])
    body = {(w, s): pile(w, s, B_LAYERS[w][s]) for w in B_LAYERS for s in SEXES}
    detail = {(w, s): pile(w, s, DETAILS) for w in B_LAYERS for s in SEXES}

    maps, log = {}, []
    both, lines = build_map(nublar, sorna, [body["sorna", s] for s in SEXES], B_NAMES, B_ON_NUBLAR,
                            B_FACES_ON_NUBLAR)
    maps["sorna", "female"] = maps["sorna", "male"] = both
    log += ["Sorna skin on the Nublar model", *lines]
    for s in SEXES:
        names = {v: k for k, v in B_NAMES.items() if crest_of(s)(k)}
        # The top of crestMale3 has no paint: its lower side stands in.
        maps["nublar", s], lines = build_map(sorna, nublar, [body["nublar", x] for x in SEXES], names, B_ON_SORNA,
                                             {("crest4", "down"): ("crestMale3", "up")} if s == "male" else {})
        log += [f"Nublar {s} skin on the Sorna model", *lines]

    out, moved = {}, {}
    folder = {"nublar": TX / "brachiosaurus/on_brachiosaurus_sorna", "sorna": TX / "brachiosaurus/sorna/on_brachiosaurus"}
    for w in B_LAYERS:
        drawn, own = (sorna, "sorna") if w == "nublar" else (nublar, "nublar")
        for s in SEXES:
            source = {l: skin[w, s, l] for l in B_LAYERS[w][s]}
            layers = {l: move(maps[w, s], x) for l, x in source.items()}
            check(drawn, layers, source, maps[w, s], detail[own, s], stack([body[own, s], detail[own, s]]),
                  lambda n: drawn is nublar and not crest_of(s)(n))
            moved[w, s] = stack([*layers.values(), detail[own, s]])
            for l, x in layers.items():
                out[w, s, l] = x
    for (w, s, l), x in out.items():
        twin = out.get((w, "male" if s == "female" else "female", l))
        shared = twin is not None and np.array_equal(x, twin)
        path = folder[w] / ("shared" if shared else s) / f"{l}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(x).save(path)
        print(path.relative_to(ROOT), int((x[..., 3] > 0).sum()))

    def show(model, sex, tex):
        cubes = {n: e for n, e in model.cubes.items() if crest_of(sex)(n)}
        head, flank = middle(model, "head1"), middle(model, "belly2") + (0, 8, -8)
        close, wide = (290, 230), (440, 330)
        return panel(cubes, tex, 890, [
            [("left", "left", 4.6, None, None), ("front", "front", 4.6, None, None), ("back", "back", 4.6, None, None)],
            [("right", "right", 4.6, None, None), ("front left", "front left", 3.1, (330, 560), middle(model, "belly2") + (0, 32, 4))],
            [("top", "top", 4.6, None, None)],
            [("left flank", "left", 7.5, wide, flank), ("right flank", "right", 7.5, wide, flank)],
            [("head left", "left", 19, close, head), ("head right", "right", 19, close, head),
             ("head front left", "front left", 19, close, head)]])
    for s in SEXES:
        compare_sheet([(f"Nublar {s} on its own model", show(nublar, s, stack([body["nublar", s], detail["nublar", s]])),
                        "the same skin on the Sorna model", show(sorna, s, moved["nublar", s])),
                       (f"Sorna {s} on its own model", show(sorna, s, stack([body["sorna", s], detail["sorna", s]])),
                        "the same skin on the Nublar model", show(nublar, s, moved["sorna", s]))],
                      SHEETS / f"brachiosaurus-refit-{s}.png")
    return log


# ---------------------------------------------------------------- Velociraptor, a try

V_BODY = {"female": ("base", "belly", "back", "stripes", "head", "feet"),
          "male": ("base", "belly", "yellow", "stripes", "head", "feet")}
V_DETAILS = ("claws", "mouth", "nostrils", "eyes")
V_OWN = ("crest", "teeth", "claw", "toeClaw")       # the drawn model keeps its own paint here
V_EYES = [("eye_Left", "west"), ("eye_Right", "east"), ("forehead", "west"), ("forehead", "east")]
V_NOSTRILS = [("jawUpper2", "west"), ("jawUpper2", "east")]
V_MOUTH = [("jawUpper1", "down"), ("jawUpper2", "down"), ("forehead", "down"), ("head2", "up"),
           *((n, "up") for n in ("jawLower1", "jawLower1B", "jawLower1C", "jawLower1D", "jawLower2", "jawLower3"))]


def along_z(*parts):
    return [(m, {2: index}) for m, index in parts]


# The two muzzles have the same count of rows from the nose to the brow, but cut them into cubes at other places.
# So the rows pair by their order along the muzzle. The skull cubes `head` and `headA` / `head_a` swap names.
V_ON_SORNA = {
    "head_a": [("head", {})], "head": [("headA", {})], "jawLower7b": [("jawLower6b", {})],
    "snout3": along_z(("snout3", [0, 1, 2, NO, NO, NO]), ("snout2", [NO, NO, NO, 0, 1, NO]), ("snout1", [NO] * 5 + [0])),
    "snout2": along_z(("snout1", [0, 1])), "snout1": along_z(("snout1", [2, 3, 4])),
    "jawUpper1": [("jawUpper1", {1: [0, 1], 2: [0, 0, 1, 2, 3, 4, 5]})],
    "jawLower2": along_z(("jawLower2", [0, 0, 1, 2, 3, 4])),
    "jawLower1": along_z(("head2", [0, 1])), "head2": along_z(("head2", [2])),
    "jawLower1B": [("jawLower1B", {0: [0]})], "jawLower1C": [("jawLower1C", {0: [2]})],
    "neck5": [("neck5", {1: list(range(1, 8)), 2: [2, 3]})],
    "neck4": [("neck4", {1: list(range(1, 8))})], "neck3": [("neck3", {1: list(range(1, 7))})]}
V_ON_NUBLAR = {
    "head": [("head_a", {})], "headA": [("head", {})], "jawLower6b": [("jawLower7b", {})],
    "snout3": along_z(("snout3", [0, 1, 2])), "snout2": along_z(("snout3", [3, 4])),
    "snout1": along_z(("snout2", [0, 1, NO, NO, NO]), ("snout1", [NO, NO, 0, 1, 2])),
    "jawUpper1": along_z(("jawUpper1", [1, 2, 3, 4, 5, 6, 6])),
    "jawLower2": along_z(("jawLower2", [1, 2, 3, 4, 5])),
    "jawLower1": along_z(("jawLower1", [0, 1])),
    "head2": along_z(("jawLower1", [0, 1, NO]), ("head2", [NO, NO, 0])),
    "jawLower1B": [("jawLower1B", {0: [0, 0, 0]})], "jawLower1C": [("jawLower1C", {0: [0, 0, 0]})],
    "neck5": [("head_a", {1: [NO] * 7 + [0], 2: [1, 2, NO, NO]}),
              ("neck5", {1: [0, 0, 1, 2, 3, 4, 5, 6], 2: [0, 0, 0, 1]})],
    "neck4": [("neck4", {1: [0, 0, 1, 2, 3, 4, 5, 6]})], "neck3": [("neck3", {1: [0, 0, 1, 2, 3, 4, 5]})]}
# Faces that are clear on the source because another cube hides them there: painted from a neighbour face.
V_FACES_ON_NUBLAR = {("eye_Left", "up"): ("forehead", "up"), ("eye_Right", "up"): ("forehead", "up"),
                     ("jawLower1B", "down"): ("jawLower1D", "down"), ("jawLower1C", "down"): ("jawLower1D", "down"),
                     ("head", "north"): ("forehead", "north")}
V_FACES_ON_SORNA = {("eye_Left", "up"): ("forehead", "up"), ("eye_Right", "up"): ("forehead", "up"),
                    ("jawLower1B", "down"): ("jawLower1D", "down"), ("jawLower1C", "down"): ("jawLower1D", "down"),
                    ("head", "north"): ("forehead", "north"),
                    ("eye_Left", "east"): ("eye_Left", "west"), ("eye_Right", "west"): ("eye_Right", "east")}


def without(cubes, skin, faces):
    """The skin with the eyes or nostrils taken out of these faces, and a mask of the texels they had.

    A cell of plain skin has one colour. A cell with a second colour holds a part of the detail: the commonest
    colour is the skin, and in a cell that the pupil fills it is the lower corner away from the pupil."""
    out, mask = skin.copy(), np.zeros((SIZE, SIZE), bool)
    for n, d in faces:
        q = rect(cubes[n], d)
        for y in range(q[1] // 4 * 4, q[3], 4):
            for x in range(min(q[0], q[2]) // 4 * 4, max(q[0], q[2]), 4):
                cell = out[y:y + 4, x:x + 4]
                colours, count = np.unique(cell.reshape(-1, 4), axis=0, return_counts=True)
                if len(colours) > 1:
                    plain = (colours[count.argmax()] if count.max() >= 7 else cell[3, 0 if d == "west" else 3]).copy()
                    mask[y:y + 4, x:x + 4] = (cell != plain).any(2)
                    cell[:] = plain
    return out, mask


def velociraptor(assets):
    art = assets / "assets/dinosaurs/velociraptor"
    nublar = Model(load_geo(MODELS / "velociraptor.geo.json"))
    sorna = Model(load_bbmodel(art / "models/velociraptor_adult_JP3.bbmodel"))
    layer = {(s, l): load_skin(TX / f"velociraptor/{s}/{l}.png") for s in SEXES for l in (*V_BODY[s], *V_DETAILS)}
    flat = {("nublar", s): stack([layer[s, l] for l in (*V_BODY[s], *V_DETAILS)]) for s in SEXES}
    flat.update({("sorna", s): load_skin(art / f"textures/showcase/JP3/velociraptor_adult_{s}_JP3.png") for s in SEXES})
    clean, mask = {}, {}
    for s in SEXES:
        clean["sorna", s], mask[s] = without(sorna.cubes, flat["sorna", s], V_EYES + V_NOSTRILS)
        clean["nublar", s], _ = without(nublar.cubes, stack([layer[s, l] for l in V_BODY[s]]), V_EYES + V_NOSTRILS)

    def kept(n):
        return n.startswith((*V_OWN, "quills"))
    maps, log = {}, []
    for w, T, S, parts, faces in (("nublar", sorna, nublar, V_ON_SORNA, V_FACES_ON_SORNA),
                                  ("sorna", nublar, sorna, V_ON_NUBLAR, V_FACES_ON_NUBLAR)):
        maps[w], lines = build_map(T, S, [clean[w, s] for s in SEXES], {}, parts, faces, kept)
        log += [f"{w} raptor skin on the other model", *lines]
    out = {}
    for s in SEXES:
        x = move(maps["nublar"], clean["nublar", s])
        own = [(n, d) for n in sorna.cubes if n.startswith(V_OWN) for d in sorna.cubes[n]["uv"]]
        for n, d in own + [f for f in V_MOUTH if f[1] in sorna.cubes[f[0]]["uv"]]:
            x[texels(sorna.cubes[n], d)] = flat["sorna", s][texels(sorna.cubes[n], d)]
        x[mask[s]] = flat["sorna", s][mask[s]]
        out["nublar", s] = x
        x = move(maps["sorna"], clean["sorna", s])
        # The right side of the upper lip has a clear column on the source: it takes the left side.
        cubes = nublar.cubes
        right, left = texels(cubes["jawUpper2"], "east"), texels(cubes["jawUpper2"], "west")
        x[right] = np.where(x[right][..., 3:] == 0, x[left][:, ::-1], x[right])
        for d in ("up", "down"):        # the clear row at the back of the same cube takes the row before it
            ix = texels(cubes["jawUpper2"], d)
            face = x[ix]
            order = range(1, len(face)) if d == "up" else range(len(face) - 2, -1, -1)
            for r in order:
                face[r] = np.where(face[r][:, 3:] == 0, face[r - 1 if d == "up" else r + 1], face[r])
            x[ix] = face
        for n in cubes:
            if n.startswith(V_OWN):
                for d in cubes[n]["uv"]:
                    x[texels(cubes[n], d)] = flat["nublar", s][texels(cubes[n], d)]
        out["sorna", s] = stack([x, *(layer[s, l] for l in V_DETAILS)])
    for (w, s), x in out.items():
        T, own = (sorna, "sorna") if w == "nublar" else (nublar, "nublar")
        on_uv = np.zeros((SIZE, SIZE), bool)
        for cube in T.cubes.values():
            for d in cube["uv"]:
                on_uv[texels(cube, d)] = True
        x[~on_uv] = 0
        for (n, d), seen in T.visible.items():
            ix = texels(T.cubes[n], d)
            bare = ((x[ix][..., 3] < 255) & (flat[own, s][ix][..., 3] == 255) & seen).sum()
            if bare and not n.startswith("quills"):
                print(f"bare: {w} {s} {n} {d} {bare}")
        path = SHEETS / "raptor-try" / f"{w}_{s}_on_{'velociraptor_sorna' if w == 'nublar' else 'velociraptor'}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(x).save(path)
        print(path.relative_to(ROOT), int((x[..., 3] > 0).sum()))

    def show(model, tex):
        head = middle(model, "eye_Left", "eye_Right") + (0, -1.5, -4)
        close = (290, 230)
        return panel(model.cubes, tex, 890, [
            [("left", "left", 5.4, None, None), ("front", "front", 5.4, None, None)],
            [("right", "right", 5.4, None, None), ("back", "back", 5.4, None, None)],
            [("top", "top", 5.4, None, None)],
            [("head left", "left", 17, close, head), ("head right", "right", 17, close, head),
             ("head front", "front", 17, close, head)],
            [("head front left", "front left", 17, close, head), ("head front right", "front right", 17, close, head),
             ("head top", "top", 17, close, head)]])
    compare_sheet([(f"{w.title()} {s} on its own model", show(a, flat[w, s]),
                    f"the same skin on the {o} model (the crest, eyes and mouth are the {o} model's)", show(b, out[w, s]))
                   for w, a, o, b in (("nublar", nublar, "Sorna", sorna), ("sorna", sorna, "Nublar", nublar)) for s in SEXES],
                  SHEETS / "velociraptor-refit-try.png")
    return log


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("species", nargs="*", help="brachiosaurus, velociraptor (both when left out)")
    parser.add_argument("--assets", type=Path)
    parser.add_argument("--log", action="store_true", help="print every index list that is not a plain copy")
    args = parser.parse_args()
    refits = {"brachiosaurus": brachiosaurus, "velociraptor": velociraptor}
    for name in args.species or refits:
        lines = refits[name](args.assets or find_assets())
        if args.log:
            print("\n".join(lines))
