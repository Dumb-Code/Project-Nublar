"""Paints the raptor's fitted layers: the crest of each set on the other model, and the head quills on the Nublar model.

Run from the repository root:  python -B tools/skins/raptor_parts.py
Writes velociraptor/sorna/on_velociraptor/<sex>/crest.png, velociraptor/on_velociraptor_sorna/<sex>/crest.png,
velociraptor/sorna/on_velociraptor/male/quills.png and the sheet docs/mockups/skins/velociraptor-crests.png.
A crest has a dark paint and a coloured paint. Each keeps its light and dark and takes the colour of the same paint of the crest that the
body has of its own, so the new crest matches the animal it sits on. Quills keep their colours.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(1, str(Path(__file__).resolve().parents[1] / "pigment"))
import step  # noqa: E402
from refit import MODELS, SEXES, SHEETS, TX, V_BODY, V_DETAILS, middle  # noqa: E402
from refit_lib import Model, build_map, compare_sheet, load_geo, load_skin, move, panel, stack, texels  # noqa: E402

RAPTOR = TX / "velociraptor"
# Up to this lightness a colour of the crest is its dark paint. The Nublar female's browns are nearly as dark as her
# black, so for her the chroma tells them apart.
DARK = {("sorna", "female"): ("light", 0.50), ("sorna", "male"): ("light", 0.40), ("nublar", "female"): ("chroma", 0.02), ("nublar", "male"): ("light", 0.35)}
END = {"nublar": "Nublar", "sorna": "Sorna"}


def crest_mask(model, end):
    out = np.zeros((1024, 1024), bool)
    for name, cube in model.cubes.items():
        if name.startswith("crest") and name.endswith(end):
            for side in cube["uv"]:
                out[texels(cube, side)] = True
    return out


def is_dark(key, lab):
    by, limit = DARK[key]
    return (lab[:, 0] if by == "light" else np.hypot(lab[:, 1], lab[:, 2])) <= limit


def matched(crest, source, own, target):
    """crest: the fitted crest in the colours of its set. own: the texels of the crest that the body has."""
    out, at = crest.copy(), crest[..., 3] > 0
    lab, theirs = step.oklab(crest[at][:, :3] / 255.0), step.oklab(own[:, :3] / 255.0)
    dark, other = is_dark(source, lab), is_dark(target, theirs)
    low, high = np.median(lab[dark], axis=0), np.median(lab[~dark], axis=0)
    low_to, high_to = np.median(theirs[other], axis=0), np.median(theirs[~other], axis=0)
    way = (lab[:, 0] - low[0]) / (high[0] - low[0])
    way = np.where(way < 0.25, 0, np.where(way > 0.75, 1, way))[:, None]  # a texel between the two paints stays between them
    lab[:, 0] += (low_to - low + way * ((high_to - low_to) - (high - low)))[:, 0]
    lab[:, 1:] = (low_to + way * (high_to - low_to))[:, 1:]  # the body's own two colours, with the crest's light and dark
    out[at, :3] = np.rint(np.clip(step.to_rgb(step.less_chroma(lab)), 0, 1) * 255)
    return out


def main():
    models = {"nublar": Model(load_geo(MODELS / "velociraptor.geo.json")), "sorna": Model(load_geo(MODELS / "velociraptor_sorna.geo.json"))}
    flat, crests = {}, {}
    for s in SEXES:
        flat["nublar", s] = stack([load_skin(RAPTOR / s / f"{n}.png") for n in (*V_BODY[s], *V_DETAILS)])
        flat["sorna", s] = load_skin(RAPTOR / f"sorna/{s}/base.png")
    quills = load_skin(RAPTOR / "sorna/male/quills.png")
    for w, o in (("sorna", "nublar"), ("nublar", "sorna")):  # the crest of w on the model of o
        S, T = models[w], models[o]
        # Both sides of the head take the same rows.
        parts = {"crest1BLNublar": [("crest1LNublar", {1: [0], 2: [1]})], "crest1BRNublar": [("crest1RNublar", {1: [0], 2: [1]})]}
        parts |= {n: [(n, {1: [0, 1, 2, 3, 4, 5]})] for n in ("crest1LSorna", "crest1RSorna")}
        parts = {n: v for n, v in parts.items() if n.endswith(END[w])}
        fit, log = build_map(T, S, [flat[w, s] for s in SEXES], {}, parts, skip=lambda n: not (n.startswith("crest") and n.endswith(END[w])))
        print(f"{w} crest on the {o} model", *log, sep="\n  ")
        for s in SEXES:
            crest = matched(move(fit, flat[w, s]), (w, s), flat[o, s][crest_mask(T, END[o])], (o, s))
            crest[~crest_mask(T, END[w])] = 0
            crests[w, s] = crest
            path = (RAPTOR / "sorna/on_velociraptor" if w == "sorna" else RAPTOR / "on_velociraptor_sorna") / s / "crest.png"
            path.parent.mkdir(parents=True, exist_ok=True)
            Image.fromarray(crest).save(path)
            bare = crest_mask(T, END[w]) & (crest[..., 3] == 0)
            print(path.relative_to(TX), int((crest[..., 3] > 0).sum()), "texels, bare", int(bare.sum()))
    head = lambda n: n.startswith("quills") and int(n[6:]) <= 12  # noqa: E731
    fit, log = build_map(models["nublar"], models["sorna"], [quills], skip=lambda n: not head(n))
    moved = move(fit, quills)
    print("quills:", int((quills[..., 3] > 0).sum()), "->", int((moved[..., 3] > 0).sum()), *log, sep="\n  ")
    Image.fromarray(moved).save(RAPTOR / "sorna/on_velociraptor/male/quills.png")

    def look(o, s, crest=None, extra=None):
        skin = flat[o, s].copy()
        if crest is not None:  # the bake leaves out the body's own crest
            skin[crest_mask(models[o], END[o])] = 0
        return stack([x for x in (skin, crest, extra) if x is not None])

    def show(o, tex, side="left"):
        m = models[o]
        centre, close = middle(m, "eye_Left", "eye_Right") + (0, 1, 1), (430, 330)
        return panel(m.cubes, tex, 890, [[(side, side, 22, close, centre), (f"front {side}", f"front {side}", 22, close, centre)]])

    blocks = []
    for s in SEXES:
        own = quills if s == "male" else None
        blocks.append((f"Nublar {s}, own crest", show("nublar", look("nublar", s)), "with the Sorna crest, in the body's crest colours", show("nublar", look("nublar", s, crests["sorna", s]))))
        blocks.append((f"Sorna {s}, own crest", show("sorna", look("sorna", s, extra=own)), "with the Nublar crest, in the body's crest colours", show("sorna", look("sorna", s, crests["nublar", s], own))))
    blocks.append(("Nublar male with head quills", show("nublar", look("nublar", "male", extra=moved), "right"), "with the Sorna crest and head quills", show("nublar", look("nublar", "male", crests["sorna", "male"], moved), "right")))
    compare_sheet(blocks, SHEETS / "velociraptor-crests.png")


if __name__ == "__main__":
    main()
