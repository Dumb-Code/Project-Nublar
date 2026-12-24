"""Writes the fixtures of PigmentFixturesTest and PatchFixturesTest from the reference tools (step.py, patterns.py).

Run from the repository root:  python -B tools/pigment/make_fixtures.py
pigment/fixtures/<species>[-<set>]-<sex>.json: `cases`, each with the layer, the shown conditions, the strength, the
patch strength (or none), and the texels before and after as RRGGBB. A test allows one level per channel. A case with
`packed` (the ARGB value of LayerTint.pack) has a rolled or picked colour: `before` is painted, `plain` is after
LayerTint.apply, `shift` is coat_shift of the layer. `own` is own_colour of the animal: here of an animal whose only
coloured layer is this one. A case with `own` 1 and no `packed` is a layer with no colour of its own on such an animal.
patterns/<model>-<pattern>-<seed>.json: the numbers, the eye blocks' layer file and the strength grid, a grey PNG of
256 x 256 blocks beside it (0 also where the model has no face).
"""
import colorsys
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import patterns as pt  # noqa: E402
import species as sp  # noqa: E402
import step  # noqa: E402
from sheets import NO_PATCH, Animal, PAIRS, pattern  # noqa: E402

OUT = sp.ROOT / "common/src/test/resources"
ON = (("tyrannosaurus_rex", "", "male", 21), ("triceratops", "", "female", 21), ("brachiosaurus", "sorna", "male", 7))


PLAYER = (0xFFAB7F7F, 0x9F5A9068)  # blue with no shift; a green, more colourful and darker, at 9 of 15 tint strength


def packs(skin, layer):
    """{packed: shift}: two picked colours, a natural roll, and a colour about half way between natural and own."""
    middle = np.clip(step.to_rgb(np.array(skin["layers"][layer]["middle"])[None])[0], 0, 1)
    hue = round(colorsys.rgb_to_hls(*middle)[0] * 256)
    natural = 0xFF000000 | (hue + 2) % 256 << 16 | 130 << 8 | 130
    turned = [0xFF00007F | (hue + turn) % 256 << 16 | more << 8 for more in (127, 160, 200, 234) for turn in range(4, 129, 4)]
    aim = (step.NATURAL + step.OWN) / 2
    between = min(turned, key=lambda p: abs(step.coat_shift(skin, layer, p) - aim))
    return {p: step.coat_shift(skin, layer, p) for p in (*PLAYER, natural, between)}


def some(rgba, count=6):
    """Different painted colours of a layer, from its darkest to its lightest."""
    colours = np.unique(rgba[rgba[..., 3] >= 26][:, :3], axis=0)
    colours = colours[np.argsort(step.oklab(colours / 255.0)[:, 0], kind="stable")]
    return colours[np.unique(np.linspace(0, len(colours) - 1, count).round().astype(int))]


def codes(rgb):
    return " ".join("%02x%02x%02x" % tuple(c) for c in np.clip(np.rint(rgb), 0, 255).astype(int))


def pigment(key):
    animal = Animal(*key)
    runs = [([c], 1.0) for c in animal.skin["looks"] if c not in ("piebald", "abundant", "vitiligo")]
    runs += [([c], 0.6) for c in ("albino", "melanistic", "xanthic", "leucistic")]
    runs += [(list(p), s) for p in PAIRS for s in (1.0, 0.6)]
    runs += [(["axanthic", "anerythristic"], 1.0), (["albino", "xanthic", "leucistic"], 0.8)]
    cases = []
    for name, rgba in animal.layers.items():
        before = some(rgba)
        for shown, strength in runs:
            after = step.recolour(animal.skin, name, before, shown, strength)
            cases.append({"layer": name, "shown": shown, "strength": strength, "own": 0.0, "before": codes(before), "after": codes(after)})
        if not name.startswith(NO_PATCH):
            for shown, patch in ((["piebald"], 255), (["vitiligo"], 128), (["melanistic", "piebald"], 64)):
                coat = step.recolour(animal.skin, name, before, shown)
                after = step.patched(animal.skin, name, before, coat, np.full(len(before), patch))
                cases.append({"layer": name, "shown": shown, "strength": 1.0, "own": 0.0, "patch": patch, "before": codes(before), "after": codes(after)})
    pale = [(["hypomelanistic"], 1.0), (["isabelline"], 0.6), (["hypomelanistic", "xanthic"], 1.0)]
    for name in ("base", *animal.skin["abundant_layers"][:1]):  # with a rolled or picked colour
        before = some(animal.layers[name])
        for packed, shift in packs(animal.skin, name).items():
            own, plain = round(step.own_colour(shift), 6), step.player_colour(before, packed)
            for shown, strength in [*pale, (["albino"], 1.0), (["cyan"], 0.6)] if packed in PLAYER else pale:
                after = step.recolour(animal.skin, name, before, shown, strength, packed, own)
                cases.append({"layer": name, "shown": shown, "strength": strength, "own": own, "packed": "%08x" % packed, "shift": round(shift, 6), "before": codes(before), "plain": codes(plain), "after": codes(after)})
        for shown, strength in pale:
            after = step.recolour(animal.skin, name, before, shown, strength, own=1.0)
            cases.append({"layer": name, "shown": shown, "strength": strength, "own": 1.0, "before": codes(before), "after": codes(after)})
    species, texture_set, sex = key
    path = OUT / "pigment/fixtures" / ("-".join(p for p in key if p) + ".json")
    path.parent.mkdir(parents=True, exist_ok=True)
    rows = ",\n    ".join(json.dumps(c) for c in cases)
    path.write_text(f'{{\n  "species": "{species}", "set": "{texture_set}", "sex": "{sex}",\n  "cases": [\n    {rows}\n  ]\n}}\n', encoding="utf8", newline="\n")
    return len(cases)


def patches():
    folder = OUT / "patterns"
    folder.mkdir(parents=True, exist_ok=True)
    for species, texture_set, sex, seed in ON:
        animal = Animal(species, texture_set, sex)
        model = sp.model_file(species, texture_set, sex)
        eyes = sp.layer_file(species, texture_set, sex, "eyes")
        for kind in pt.KINDS:
            (low, high), (least, most) = pt.RANGES[kind]
            seeds, coverage = (low + high) // 2, round((least + most) / 2, 3)
            name = f"{model.name.split('.')[0]}-{kind}-{seed}"
            data = {"model": model.relative_to(sp.ART).as_posix(), "eyes": eyes.relative_to(sp.ART).as_posix(), "pattern": kind,
                    "seed": seed, "seeds": seeds, "coverage": coverage, "blocks": len(animal.surface), "grid": f"{name}.png"}  # fmt: skip
            (folder / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf8", newline="\n")
            Image.fromarray(animal.surface.grid(pattern(animal, kind, seed)), "L").save(folder / f"{name}.png", optimize=True)


if __name__ == "__main__":
    for skin in sp.SKINS:
        if (sp.ART / f"pigment/{skin[0]}.json").exists():
            print(*skin, pigment(skin), "cases")
    patches()
