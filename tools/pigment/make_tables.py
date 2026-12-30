"""Writes the pigment tables of the game, assets/projectnublar/pigment/<species>.json, from the colours of the
approved sheets, and the texel fixtures for PigmentFixturesTest.

Run from the repository root:  python -B tools/pigment/make_tables.py [--compare <folder with the old build/concept>]
--compare draws each layer of the old sheets again from the table and prints the difference per layer and look.
"""
import argparse
import importlib
import json
import sys
from pathlib import Path

import numpy as np

sys.path[:0] = [str(Path(__file__).resolve().parent), str(Path(__file__).resolve().parents[1] / "skins")]
import species as sp  # noqa: E402
import step  # noqa: E402
from eyelids import blobs, on_skin, skin_beside  # noqa: E402
from surface import load_faces, uv_mask  # noqa: E402

OUT = sp.ART / "pigment"
FIXTURES = sp.ROOT / "common/src/test/resources/pigment/fixtures"
# name on the old sheets -> name of the condition in the game
CONDITIONS = {
    "albinism": "albino", "amelanism": "amelanistic", "ino": "ino", "hypomelanism": "hypomelanistic",
    "isabellinism": "isabelline", "melanism": "melanistic", "axanthism": "axanthic", "xanthism": "xanthic",
    "cyanism": "cyan", "anerythrism": "anerythristic", "erythrism": "erythristic", "leucism": "leucistic",
}  # fmt: skip
EYES_ONLY = {"piebaldism": "piebald", "abundism": "abundant", "vitiligo": "vitiligo"}
# The layers that a white patch leaves alone: everything that is not skin.
NO_PATCH = ("eyes", "mouth", "teeth", "nostrils", "claws", "toes", "horn", "snout", "quills")
RED_PUPIL = "55142b"
# The layer of the mod -> the layer of the old sheet, where the names differ.
SHEET_NAMES = {
    ("gallimimus", "", "male"): {"speckle": "body-spots", "green": "cyan", "tail": "light-blue", "pattern": "dark-blue", "body-stripes": "stripes", "claws": "toes"},
    ("triceratops", "", "male"): {"midtone": "mid-tone", "darkercolor": "darker-color", "pattern": "diamond-pattern", "head": "head-details", "spots": "green-spots", "eyesockets": "eye-sockets"},
    ("triceratops", "sorna", "female"): {"darkgreen": "dark-green", "eyesockets": "eye-sockets"},
    ("triceratops", "sorna", "male"): {"midtone": "mid-tone", "darkgreen": "dark-green"},
}  # fmt: skip
ABUNDANT = {
    ("tyrannosaurus_rex", "", "female"): ["pattern"], ("tyrannosaurus_rex", "", "male"): ["pattern"],
    ("gallimimus", "", "female"): ["brown", "tail-stripes"], ("gallimimus", "", "male"): ["pattern"],
    ("gallimimus", "jw", "female"): ["stripes"], ("gallimimus", "jw", "male"): ["body-spots", "leg-spots"],
    ("brachiosaurus", "", "female"): ["back"], ("brachiosaurus", "", "male"): ["back"],
    ("velociraptor", "", "female"): ["stripes"], ("velociraptor", "", "male"): ["stripes"],
    ("velociraptor", "sorna", "female"): ["stripes"], ("velociraptor", "sorna", "male"): ["stripes"],
    ("dilophosaurus", "", "female"): ["pattern"], ("dilophosaurus", "", "male"): ["pattern"],
    ("dilophosaurus", "jptg", "female"): ["pattern"], ("dilophosaurus", "jptg", "male"): ["pattern"],
    ("brachiosaurus", "sorna", "female"): ["stripes"], ("brachiosaurus", "sorna", "male"): ["stripes"],
    ("parasaurolophus", "", "female"): ["stripes"], ("parasaurolophus", "", "male"): ["stripes"],
    ("parasaurolophus", "jp3", "female"): ["black-stripe", "stripes"], ("parasaurolophus", "jp3", "male"): ["black-stripe", "leg-stripes"],
    ("parasaurolophus", "jw", "female"): ["stripes"], ("parasaurolophus", "jw", "male"): ["stripes"],
    ("parasaurolophus", "tlw", "female"): ["brown", "back-striping"], ("parasaurolophus", "tlw", "male"): ["brown"],
}  # fmt: skip


def hex_lab(code):
    return step.oklab(np.array(list(bytes.fromhex(code))) / 255.0)


def script(name):
    module = importlib.import_module(name)
    for folder in sp.ROOT.parents:
        if (folder / "ProjectNublar-Assets").is_dir():
            module.ART = folder / "ProjectNublar-Assets/assets/dinosaurs" / module.ART.name
            module.SKINS = module.ART / module.SKINS.relative_to(module.SKINS.parents[1 if module.SKINS.name == "v2" else 0].parent)
            break
    return module


# ---- the colours of the old sheets: {condition: {layer or part: [L, a, b]}}, curves per condition, gamut rule ----


def rex(key):
    """Per role one colour for both sexes: the middle colours of the approved male sheet. Only hypomelanism, which
    dilutes the animal's own colours, starts from the female's: his lightness step and chroma share on her brown."""
    old = importlib.import_module("make_pigment")
    layers = sp.layers_of("tyrannosaurus_rex", "", "male")
    data = json.loads((sp.ROOT / "common/src/main/resources/data/projectnublar/species/tyrannosaurus_rex.json").read_text())
    middles = {p["layer"]: (p["median"]["saturation"] / 100, p["median"]["lightness"] / 100) for p in data["look"]["palettes"] if p["sex"] == "male"}
    looks = {}
    for name in CONDITIONS:
        looks[name] = {}
        for role, code in zip(old.ORDER, old.COATS[name].split()):
            if role == "eyes" or code == "-":
                continue
            rgba = layers[role]
            texels = rgba[rgba[..., 3] >= 128][:, :3]
            looks[name][role] = np.median(step.oklab(old.tint(texels, code, middles.get(role)) / 255.0), axis=0)
    if key[2] == "female":
        own, diluted = sp.layers_of(*key), looks["hypomelanism"]
        for role in diluted.keys() & own.keys():
            his, hers = (step.middle_of(skin[role], 128) for skin in (layers, own))
            share = np.hypot(*diluted[role][1:]) / max(np.hypot(*his[1:]), 0.01)
            diluted[role] = np.array([hers[0] + diluted[role][0] - his[0], *(min(share, 1) * hers[1:])])
    eyes = {n: old.COATS[n].split()[8] for n in (*CONDITIONS, *EYES_ONLY)}
    return looks, {}, "lightness", eyes, {}, {}


def brachio(key):
    old = script("make_pigment_brachio")
    skin = ("sorna" if key[1] else "nublar") + "_" + key[2]
    files, layers = old.read_layers(*old.SETS[skin])
    solid = {k: v[..., 3] >= (26 if k in old.COAT else 128) for k, v in layers.items()}
    ramps = {k: old.Ramp(v[solid[k]][:, :3]) for k, v in layers.items() if k != "eyes"}
    coat = {k: ramps[k] for k in layers if k in old.COAT}
    legacy = {k: old.Ramp(v[v[..., 3] >= 128][:, :3]) for k, v in layers.items() if k in old.COAT}
    parts = {}
    if "red" in layers:
        # The olive paint of the muzzle. The female has olive around her eyes too (hue 99 to 105): that stays red's.
        hue = [107, 180] if key[2] == "female" else [69, 180]
        rgba = layers["red"]
        for name, olive in (("red", False), ("olive", True)):
            texels = rgba[solid["red"]][:, :3]
            lab = step.oklab(texels / 255.0)
            h = np.degrees(np.arctan2(lab[:, 2], lab[:, 1])) % 360
            coat[name] = old.Ramp(texels[((h >= hue[0]) & (h < hue[1])) == olive])
        parts["red"] = [("olive", hue)]
    looks, curves = {}, {}
    for name in CONDITIONS:
        palette = old.coat_palette(name, skin, coat, legacy)
        looks[name] = {k: palette[k][1] for k in coat}
        for k in old.FEATURES:
            if name in old.FEATURES[k]:
                goal = old.oklab(np.array(old.colorsys.hls_to_rgb(*old.feature_target(name, k, ramps[k].swatch, ramps["base"].swatch))))
                looks[name][k] = ramps[k].tint(goal, name)[1]
        if name == "melanism":
            curves[name] = {"black": [0.30, 0.080] if key[1] else [0.18, 0.152]}
        elif name in old.SHOULDERS:
            curves[name] = {"white": [0.18, 0.152]}
    return looks, curves, "chroma", {n: v[-1] for n, v in old.LOOKS.items()}, parts, {k: r.median for k, r in coat.items()} | {"mouth": ramps["mouth"].median}


def galli(key):
    old = script("make_pigment_galli")
    skin = (key[1] or "jp") + "_" + key[2]
    film, sex = skin.split("_")
    layers = {p.stem.split("_")[-1]: sp.read(p) for p in sorted((old.SKINS / f"{film.upper()} {sex}").glob("*.png"))}
    _, ramps = old.prepare(skin, layers)
    looks, curves = {}, {}
    for name in CONDITIONS:
        looks[name] = {}
        dl = old.LIGHTNESS[name][old.SETS.index(skin)]
        for k, r in ramps.items():
            light, goal = dl, None
            if k in old.FEATURE_KEYS:
                rule = "toes" if k == "claws" else k
                if name not in old.FEATURES[rule]:
                    continue
                lab = old.oklab(np.array(old.colorsys.hls_to_rgb(*old.feature_target(name, rule, r.swatch, ramps["base"].swatch))))
                light, goal = lab[0] - r.median[0], lab[1:]
            else:
                goal = old.look_ab(name, k, r, skin, ramps["base"])
            ab = old.fit_ab(r, old.translate(r.source[:, 0], light)[0], goal)
            looks[name][k] = np.array([r.median[0] + light, *ab])
        black = [0.18, 0.039] if dl in (-0.190, -0.180) else [0.131, 0.058]
        curves[name] = {"white": [0.065, 0.023], "black": black}
    return looks, curves, "chroma", {n: v[-1] for n, v in old.LOOKS.items()}, {}, {k: r.median for k, r in ramps.items() if k not in old.FEATURE_KEYS}


def trike(key):
    old = script("make_pigment_trike")
    skin = ("sorna" if key[1] else "nublar") + "_" + key[2]
    folder, horn = old.SETS[skin]
    layers = {p.stem.split("_")[-1].replace("eyeyelids", "eyelids"): sp.read(p) for p in sorted((old.SKINS / folder).glob("*.png"))}
    layers["horns"] = sp.read(old.SKINS / f"horns/Brown/Trike_Brown_Horn1_v{horn}.png")
    ramps, parts = {}, {}
    for k, rgba in layers.items():
        if k == "eyes":
            continue
        for part, at in old.parts(skin, k, rgba).items():
            ramps[part] = old.Ramp(rgba[at][:, :3])
    if skin == "sorna_male":
        parts["osteoderms"] = [("leg-scales", [100, 160])]
    if skin == "sorna_female":
        parts["eye-sockets"] = [("socket-rim", [55, 82])]
    looks, curves = {}, {}
    for name in CONDITIONS:
        shift = old.shift_for(name, ramps)
        looks[name] = {k: trike_colour(old, name, k, r.median, shift) for k, r in ramps.items()}
        looks[name]["_shift"] = shift
        curves[name] = {"white": [0.084, 0.076], "black": [0.092, 0.039]}
    return looks, curves, "chroma", {n: v[-1] for n, v in old.LOOKS.items()}, parts, {k: r.median for k, r in ramps.items()}


def trike_colour(old, name, role, middle, shift):
    code = old.swatch(name, role)
    goal = middle[1:] if code == "-" else old.lab_code(code)[1:]
    centre = np.array([[old.translate(middle[:1], shift)[0], *goal]])
    old.fit_shadows(centre)
    return np.array([middle[0] + shift, *centre[0, 1:]])


# The part of the approved Tyrannosaurus colours that each layer of these species takes.
LIKE = {
    "velociraptor": dict(base="base", belly="belly", back="back", yellow="yellow", stripes="pattern", head="pattern", feet="feet",
                         red="back", blue="yellow", eyesockets="back", quills="pattern", crest="back"),
    "dilophosaurus": dict(base="base", belly="belly", back="back", pattern="pattern", whiteoutline="belly", red="yellow",
                          frills="yellow", frillsgreen="back", frillswhite="belly", frillsred="base"),
    "parasaurolophus": {
        "greenback": "back", "purpleback": "back", "blackback": "back", "stripes": "pattern", "toes": "claws",
        "dark-spots": "pattern", "spots": "pattern", "leg-stripes": "pattern", "black-stripe": "pattern", "tan-stripe": "yellow", "red": "back",
        "tan-tail": "back", "tan": "back", "dark-yellow": "back", "yellow": "back", "stripe-yellow": "pattern", "back-striping": "pattern",
        "brown": "pattern", "eyesockets": "back", **dict.fromkeys(sp.CRESTS, "pattern"),
    },
}  # fmt: skip
LIKE_JP = {"red": "yellow", "yellow": "yellow"}  # the patch on the neck of the female
# The Lost World Parasaurolophus: its base layer is the cream belly, and the tan flanks are the body.
LIKE_TLW = {"base": "belly", "tan": "base", "tan-tail": "base", "stripe-yellow": "back", "red": "yellow"}
ACCENT_HUES, ACCENT_CHROMA = (15, 98), 0.10  # the yellow, orange and red marks inside the layers of the JP Parasaurolophus
LEAST = {"belly": 0.75, "yellow": 1.0, "back": 0.6, "pattern": 0.8}  # how far its parts at least go from the body's look
SPREAD, MOST = 0.018, 14  # a layer is split until no paint's a and b lie farther than this from its middle, or into fourteen


def paints_in(texels, first, spread=SPREAD, most=MOST):
    """The middle colours of the paints of a layer, the one that grew from `first` (the layer's middle) in front. Fixed start, no chance."""
    lab, count = np.unique(texels, axis=0, return_counts=True)
    lab = step.oklab(lab / 255.0)
    centres = first[None].copy()
    while True:
        for _ in range(30):
            near = ((lab[:, None] - centres[None]) ** 2).sum(2).argmin(1)
            for n in range(len(centres)):
                if (near == n).any():
                    centres[n] = np.average(lab[near == n], axis=0, weights=count[near == n])
        off = np.hypot(*(lab - centres[near])[:, 1:].T)
        light = np.abs((lab - centres[near])[:, 0])
        worst = np.where(count >= 16, np.maximum(off / spread, light / 0.22), 0)
        if worst.max() <= 1 or len(centres) == most:
            return centres
        centres = np.vstack((centres, lab[worst.argmax()]))


def seen_texels(key, layers):
    """{layer: which of its texels no solid layer covers}."""
    above, out = np.zeros((1024, 1024), bool), {}
    mask = uv_mask(load_faces(sp.model_file(*key)))
    for name, rgba in reversed(layers.items()):
        drawn = (rgba[..., 3] >= 26) & (mask if name != "crest" else True)
        out[name] = drawn & ~above if (drawn & ~above).any() else drawn
        if name != "crest" and name not in sp.CRESTS[1:]:  # it lies on the other model; an animal draws one of the three
            above |= rgba[..., 3] >= 250
    return out


def own_paint(key, layers):
    """The middle colour of each layer over the texels that no solid layer covers: a base can hold the whole animal."""
    return {name: middle(layers[name][at][:, :3]) for name, at in seen_texels(key, layers).items()}


def along_the_frill(name, paint, goals, his, ends, bright):
    """The frill moves as one: each paint lies on one line from the look's dark colour to its bright one, as far along
    as its painted lightness lies between the rim and the field. So the artist's gradient and marks stay whole."""
    way = np.clip((paint[0] - ends[0]) / (ends[1] - ends[0]), -0.15, 1.15)
    low, high = goals["pattern"], goals[bright]
    if name != "hypomelanism":
        goal = low + way * (high - low)
        return np.array([np.clip(goal[0], 0.06, 0.97), *goal[1:]])
    share = [(goals[r][0] - his[r][0]) / (1 - his[r][0]) for r in ("pattern", bright)]
    lift = share[0] + min(max(way, 0), 1) * (share[1] - share[0])
    return np.array([paint[0] + (1 - paint[0]) * lift, *paint[1:]])  # its own colours, only lighter


def like_rex(key):
    """Every layer moves to the colour that the approved Tyrannosaurus has for the same part of the body, but not
    farther from the base than its own paint lies from the animal's base. A layer with several paints has a part for
    each. Hypomelanism dilutes the animal's own colours by the Tyrannosaurus' share."""
    rex_looks, _, _, eyes, _, _ = rex(("tyrannosaurus_rex", "", "male"))
    his = {n: step.middle_of(rgba, 128) for n, rgba in sp.layers_of("tyrannosaurus_rex", "", "male").items()}
    layers = with_fitted(key, sp.layers_of(*key))
    own, looks, parts = own_paint(key, layers), {n: {} for n in CONDITIONS}, {}
    like = dict(LIKE[key[0]])
    if key[1] == "jptg":
        like["frills"] = "belly"
    hadrosaur = key[0] == "parasaurolophus"
    if hadrosaur:
        like |= {"": LIKE_JP, "tlw": LIKE_TLW}.get(key[1], {})
    body = own[next(n for n in layers if like.get(n, n) == "base")]
    many = []  # layers whose paint runs through many colours
    if key == ("parasaurolophus", "", "male"):  # his crest files are his whole orange head
        many = sp.CRESTS
        like |= dict.fromkeys(many, "yellow")
    seen = seen_texels(key, layers)
    tones = sorted(("pattern", "back", "base", "yellow", "belly"), key=lambda r: his[r][0])
    skin = {n: like.get(n, n) in tones or like.get(n, n) == "feet" for n in layers}
    frill = [n for n in layers if n.startswith("frills") or (n == "red" and key == ("dilophosaurus", "", "male"))]  # and his crest
    split = {n: paints_in(rgba[seen[n]][:, :3], own[n], *((0.01, 24) if n in (*frill, *many) else ())) if skin[n] and n != "quills" else own[n][None] for n, rgba in layers.items() if n != "eyes"}
    lenders = [n for n in split if skin[n] and n not in (*frill, "crest", "quills", *sp.CRESTS)]
    ends = {}  # the lightness of the dark rim and of the bright field; the crest has its own
    for group in ([n for n in frill if n.startswith("frills")], [n for n in frill if not n.startswith("frills")]):
        if group:
            light = np.concatenate([step.oklab(layers[n][seen[n]][:, :3] / 255.0)[:, 0] for n in group])
            ends |= dict.fromkeys(group, np.percentile(light, (8, 85)))
    for layer, paints in split.items():
        role, skin_layer = like.get(layer, layer), skin[layer]
        parts.setdefault("middles", {})[layer] = rounded(paints[0])
        parts[layer] = [{"role": f"{layer}_{n}", "middle": rounded(c), "nearest": True} for n, c in enumerate(paints[1:], 2)]
        for name in CONDITIONS:
            if role not in rex_looks[name]:
                continue
            goals = rex_looks[name]
            for n, paint in enumerate(paints):
                look = layer if not n else f"{layer}_{n + 1}"
                if layer in frill:
                    looks[name][look] = along_the_frill(name, paint, goals, his, ends[layer], like.get("frills", role) if layer != "red" else role)
                    continue
                part_role, source = role, layer
                if skin_layer and n and abs(paint[0] - paints[0][0]) > 0.2:
                    source = min(lenders, key=lambda o: np.linalg.norm(split[o][0] - paint))  # it runs over into that layer
                    part_role = like.get(source, source)
                if hadrosaur and not key[1] and skin_layer and is_accent(paint, body):
                    part_role = "yellow"
                goal = goals[part_role].copy()
                if name == "hypomelanism":
                    share = (goal[0] - his[part_role][0]) / (1 - his[part_role][0])
                    grey = min(1, np.hypot(*goal[1:]) / max(np.hypot(*his[part_role][1:]), 0.01))
                    goal = np.array([paint[0] + (1 - paint[0]) * share, *(grey * paint[1:])])
                elif skin_layer:
                    if part_role not in ("base", "feet"):
                        far = np.linalg.norm(own[source] - body) / np.linalg.norm(his[part_role] - his["base"])
                        least = LEAST[part_role] if hadrosaur else 0
                        goal = goals["base"] + min(1, max(least, far)) * (goal - goals["base"])
                    if n or hadrosaur:  # its lightness against the layer, as this look treats light and dark
                        tone = lambda light: np.interp(light, [0, *(his[r][0] for r in tones), 1], [max(0.05, goals[tones[0]][0] - 0.12), *(goals[r][0] for r in tones), max(goals[r][0] for r in tones) + 0.02])  # noqa: E731
                        # The Parasaurolophus keeps the order of light and dark of its paints: many of them share a role.
                        goal[0] = np.clip(tone(paint[0]) if hadrosaur else goal[0] + tone(paint[0]) - tone(split[source][0][0]), 0.06, 0.97)
                looks[name][look] = goal
    curves = {n: {"white": [0.084, 0.076], "black": [0.092, 0.039]} for n in CONDITIONS}
    return looks, curves, "chroma", eyes, parts, {}


def is_accent(paint, body):
    """Whether a paint is one of the warm marks: more colourful than ACCENT_CHROMA, and of another hue than the body."""
    hue, own = (np.degrees(np.arctan2(c[2], c[1])) % 360 for c in (paint, body))
    return np.hypot(*paint[1:]) >= ACCENT_CHROMA and ACCENT_HUES[0] <= hue <= ACCENT_HUES[1] and abs(hue - own) > 15


def with_fitted(key, layers):
    """The raptor's crest and quill layers that are fitted to the other model, or the other two crests of the Parasaurolophus."""
    species, texture_set, sex = key
    if species == "parasaurolophus":
        names = [m for n in layers for m in (sp.CRESTS if n == sp.CRESTS[0] else [n])]
        return {n: layers[n] if n in layers else sp.read(sp.layer_file(*key, n)) for n in names}
    if species != "velociraptor":
        return layers
    folder = sp.TX / "velociraptor" / (f"sorna/on_velociraptor/{sex}" if texture_set else f"on_velociraptor_sorna/{sex}")
    return layers | {"crest": sp.read(folder / "crest.png")}


SOURCES = {"velociraptor": like_rex, "dilophosaurus": like_rex, "parasaurolophus": like_rex, "tyrannosaurus_rex": rex, "brachiosaurus": brachio, "gallimimus": galli, "triceratops": trike}


# ---- the table ----


def rounded(lab):
    return [round(float(v), 5) for v in lab]


def middle(texels):
    return np.median(step.oklab(texels / 255.0), axis=0)


def shown_texels(rgba, mask):
    return rgba[(rgba[..., 3] >= 26) & mask][:, :3]


def entry(role, texels, splits=()):
    """One layer: its role and middle colour, and the parts that follow a role of their own."""
    lab = step.oklab(texels / 255.0)
    hue = np.degrees(np.arctan2(lab[:, 2], lab[:, 1])) % 360
    rest, parts = np.ones(len(texels), bool), []
    for name, (low, high) in splits:
        at = (hue >= low) & (hue < high)
        if at.any():
            parts.append({"role": name, "middle": rounded(middle(texels[at])), "hue": [low, high]})
            rest &= ~at
    out = {"role": role, "middle": rounded(middle(texels[rest] if rest.any() else texels))}
    return out | ({"parts": parts} if parts else {})


def eye_entry(texels, shine):
    dark, light = texels.max(1) <= 44, texels.min(1) >= 220
    if shine:  # the Tyrannosaurus: the approved sheet gives the light column of the iris a colour of its own
        at = ~light & (step.oklab(texels / 255.0)[:, 0] >= 0.8)
        out = eye_entry(texels[~at], False)
        out["parts"].append({"role": "iris_light", "middle": rounded(middle(texels[at])), "lightness": [0.8, 1.0]})
        return out
    parts = [("pupil", dark, {"darkest": 44}), ("highlight", light, {"lightest": 220})]
    return {
        "role": "eyes",
        "middle": rounded(middle(texels[~dark & ~light])),
        "parts": [{"role": name, "middle": rounded(middle(texels[at])), **test} for name, at, test in parts if at.any()],
    }


def make_skin(key):
    species, texture_set, sex = key
    looks, curves, gamut, eyes, splits, sheet = SOURCES[species](key)
    names = SHEET_NAMES.get(key, {})
    mask = uv_mask(load_faces(sp.model_file(*key)))
    layers = dict(sp.layers_of(*key))
    lids = sp.layer_file(species, texture_set, sex, "eyelids")
    if lids.exists():
        layers["eyelids"] = sp.read(lids)
    horn_looks = {}
    if species == "triceratops":
        layers = {k: v for k, v in layers.items() if not k.startswith("horn")}
        old = importlib.import_module("make_pigment_trike")
        for colour in ("", "_grey", "_black"):
            for n in range(1, 5):
                layers[f"horn{n}{colour}"] = sp.read(sp.layer_file(species, texture_set, sex, f"horn{n}{colour}"))
        for n in range(1, 5):
            layers[f"horn{n}_yellow"] = sp.read(sp.TX / f"triceratops/shared/horn{n}_yellow.png")
    own = {}
    if species in LIKE:
        own, layers = own_paint(key, with_fitted(key, sp.layers_of(*key))), with_fitted(key, layers)
    table = {}
    for name, rgba in layers.items():
        texels = shown_texels(rgba, mask)
        if name == "crest":  # its faces lie on the other model of the species
            texels = rgba[rgba[..., 3] >= 26][:, :3]
        if name == "eyes":
            table[name] = eye_entry(texels, species == "tyrannosaurus_rex")
        elif name.startswith("horn"):
            table[name] = horn_entry(name, texels, looks, horn_looks, old)
        else:
            role = names.get(name, name)
            table[name] = entry(role, texels, () if own else splits.get(role, ()))
            if name in own:
                table[name]["middle"] = splits["middles"][name]
                if splits[name]:
                    table[name]["parts"] = splits[name]
    today = {p["role"]: np.array(p["middle"]) for e in table.values() for p in (e, *e.get("parts", []))}
    for roles in looks.values():
        for role in sheet.keys() & today.keys() & roles.keys():
            # The sheet was drawn on a file of the same paint with another middle colour (V2 layout): keep its shift.
            roles[role] = roles[role] + today[role] - sheet[role]
    targets = {}
    for name, condition in CONDITIONS.items():
        roles = {k: v for k, v in looks[name].items() if not k.startswith("_") and k not in ("horns", "pale-keratin")}
        roles |= horn_looks.get(name, {})
        used = {e["role"] for e in table.values()} | {p["role"] for e in table.values() for p in e.get("parts", [])}
        if "eyelids" in used and "eyelids" not in roles:
            roles["eyelids"] = roles["base"]  # until the end of make_skin
        targets[condition] = {k: rounded(v) for k, v in roles.items() if k in used} | eye_looks(name, eyes, used)
    for name, condition in EYES_ONLY.items():
        targets[condition] = eye_looks(name, eyes, used)
    skin = {"set": texture_set, "sex": sex, "gamut": gamut, "layers": table, "looks": targets}
    if curves:
        if species in ("brachiosaurus", "gallimimus"):  # on these two sheets the curve bends the coat alone
            skin["straight"] = [r for r in ("mouth", "nostrils", "toes", "claws") if r in used]
        skin["curves"] = {CONDITIONS[n]: c for n, c in curves.items()}
    if "eyelids" in table and "eyelids" not in looks["albinism"]:
        # A lid follows the paint beside the eye: in each look the lid and its crease are made from that paint's new colour.
        like, paint, tones = lid_layer(key, layers)
        names, now = ["eyelids", "lid_crease"], step.oklab(paint / 255.0)
        table["eyelids"] = {"role": names[0], "middle": rounded(tones[0])}
        if len(tones) > 1:
            table["eyelids"]["parts"] = [{"role": n, "middle": rounded(t), "nearest": True} for n, t in zip(names[1:], tones[1:])]
        for name, condition in CONDITIONS.items():
            after = step.oklab(step.recolour(skin, like, paint[None], [condition])[0] / 255.0)
            if len(tones) > 1:
                made = [on_skin(after)[n] for n in ".#"]
            else:  # a lid of the artist keeps its step from the skin
                made = step.less_chroma(np.array([[after[0] * tones[0][0] / now[0], *after[1:]]]))
            for role, tone, new in zip(names, tones, made):
                if name in ("albinism", "amelanism", "ino"):  # no black pigment: the lid is half as far from the skin
                    new = np.array([(new[0] + after[0]) / 2, *new[1:]])
                skin["looks"][condition][role] = rounded(new)
    if key == ("parasaurolophus", "", "male"):
        # In a mixed look a paint moves to the one of the same role in the other set. None of the dark crests has the
        # paints of this orange head, so its roles have names of their own and it keeps its colours.
        own_role = lambda role: f"orange_{role}" if role.startswith("crest_") else role  # noqa: E731
        for paint in (p for e in table.values() for p in (e, *e.get("parts", []))):
            paint["role"] = own_role(paint["role"])
        skin["looks"] = {name: {own_role(role): v for role, v in roles.items()} for name, roles in skin["looks"].items()}
    skin["no_patch"] = [n for n in table if n.startswith(NO_PATCH)]
    skin["abundant_layers"] = ABUNDANT.get(key) or [{"": {"female": "osteoderms", "male": "pattern"}, "sorna": {"female": "darkgreen", "male": "darkgreen"}}[texture_set][sex]]
    return skin


def lid_layer(key, layers):
    """(the layer of the paint beside the eye, that paint, the lid's and its crease's colour in OKLab). A lid of the artist
    has more shades and moves as one: it gives its middle colour alone."""
    eye = layers["eyes"][..., 3] >= 128
    group = next(g for g in sorted(blobs(eye), key=min) if len(g) in (21, 25))
    paint = skin_beside(sp.stack({n: v for n, v in layers.items() if n not in ("eyes", "eyelids", "crest")}), eye, group)
    near = np.zeros_like(eye)
    ys, xs = np.array(sorted(group)).T
    near[ys.min() - 3 : ys.max() + 4, xs.min() - 3 : xs.max() + 4] = True
    found, above = {}, eye.copy()
    for name, rgba in reversed(layers.items()):
        if name not in ("eyelids", "eyes", "crest"):
            for texel in np.unique(rgba[(rgba[..., 3] >= 26) & near & ~above][:, :3], axis=0):
                found[name] = min(found.get(name, 999), int(np.abs(texel.astype(int) - paint).max()))
            above |= rgba[..., 3] >= 250
    lab = [step.oklab(np.array(texel) / 255.0) for texel in {tuple(layers["eyelids"][y, x][:3]) for y, x in group}]
    if len(lab) > 2:
        return min(found, key=found.get), paint, [middle(np.array([layers["eyelids"][y, x][:3] for y, x in group]))]
    crease, lid = sorted(lab, key=lambda c: c[0])
    return min(found, key=found.get), paint, [lid, crease]


def horn_entry(name, texels, looks, horn_looks, old):
    """A horn file has two paints: the horn itself and the pale keratin of the beak and the frill tips. Each horn
    colour keeps its own lightness against the skin, so the three colours stay apart under a condition."""
    colour = "yellow" if name.endswith("yellow") else "grey" if "grey" in name else "black" if "black" in name else "brown"
    role = f"{name}" if colour != "yellow" else "horn_yellow"
    out = entry(role, texels, [] if colour == "yellow" else [(f"{name}_pale", [62, 180])])
    for part, like in ((out, "horns"), *((p, "pale-keratin") for p in out.get("parts", []))):
        for condition in CONDITIONS:
            horn_looks.setdefault(condition, {})[part["role"]] = trike_colour(old, condition, like, np.array(part["middle"]), looks[condition]["_shift"])
    return out


def eye_looks(name, eyes, used):
    out = {"eyes": rounded(hex_lab(eyes[name])), "highlight": [1.0, 0.0, 0.0]}
    if "iris_light" in used:
        out["iris_light"] = rounded(step.oklab(np.round(0.68 * np.array(list(bytes.fromhex(eyes[name]))) + 0.32 * 255) / 255.0))
    if name in ("albinism", "ino", "amelanism"):
        out["pupil"] = rounded(hex_lab(RED_PUPIL))
    return out


def write_json(path, data):
    """One line per layer and per look, so a change is easy to read."""
    path.parent.mkdir(parents=True, exist_ok=True)
    text = ['{\n  "skins": [']
    for n, skin in enumerate(data["skins"]):
        text.append("    {")
        rows = []
        for key, value in skin.items():
            if key in ("layers", "looks", "curves"):
                inner = ",\n".join(f"        {json.dumps(k)}: {json.dumps(v, allow_nan=False)}" for k, v in value.items())
                rows.append(f"      {json.dumps(key)}: {{\n{inner}\n      }}")
            else:
                rows.append(f"      {json.dumps(key)}: {json.dumps(value, allow_nan=False)}")
        text.append(",\n".join(rows))
        text.append("    }" + ("," if n + 1 < len(data["skins"]) else ""))
    text.append("  ]\n}\n")
    path.write_text("\n".join(text), encoding="utf8", newline="\n")


def main():
    options = argparse.ArgumentParser()
    options.add_argument("--only")
    args = options.parse_args()
    for species in SOURCES:
        if args.only in (None, species):
            skins = [make_skin(key) for key in sp.SKINS if key[0] == species]
            write_json(OUT / f"{species}.json", {"skins": skins})
            print(species, len(skins), "skins", (OUT / f"{species}.json").stat().st_size, "bytes")


if __name__ == "__main__":
    main()
