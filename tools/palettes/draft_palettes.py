"""Drafts the natural colour palettes of each species (F1.5 Task 8b, D572, D587) into look.palettes.

Run from the worktree root: python -I tools/palettes/draft_palettes.py .  (add --check to print only)

What it does:
- Reads each species' layer lists per sex from the layer table that the renderer and the server share
  (api/dinosaur/SpeciesLayers.java, the base set; F1.5b Task 14). A layer with colour index -1 is a detail layer
  and gets no palette. "base" (the base pass colour) is a colour layer of every species. It stops when a species
  file has no lists in the table, so it never runs on nothing.
- For each colour layer of each sex whose texture exists, it measures the HSL of the texels that draw:
  alpha >= 0.1 (entityTranslucent discards less), and inside a face of the sex's model (uv_mask; texels
  that no face uses never draw). The base is measured on its own paint only (texels): a base texel that a
  layer repeats is that layer's paint (F1.5b Task 17: the Velociraptor's base.png is the whole painted
  animal, and its layers are cut from it). The layer's range is its 10th to 90th percentile
  spread of hue, saturation and lightness (D587) plus a small margin (HUE_MARGIN, PERCENT_MARGIN),
  saturation and lightness clamped to 0-100. Every palette sits inside that range.
- It drafts 6 palettes per layer and sex in three tiers. A roll's distance from the layer's median grows
  with its rarity, in all three channels (round 2, the lead: "most rolled colours should not deviate too
  much"; the extremes stay possible):
  - 2 common palettes: hue, saturation and lightness each within COMMON_SHARE of the way from the median
    to that channel's limit on each side; the two split the hue band at the median.
  - 2 uncommon palettes: lightness from COMMON_SHARE to UNCOMMON_SHARE of the way to the low end (one)
    and to the high end (the other); hue and saturation within UNCOMMON_SHARE of the way.
  - 2 rare palettes: lightness from UNCOMMON_SHARE of the way to the low limit (dark) and to the high
    limit (light); hue and saturation up to their limits.
  The saturation and lightness centre is the entry's "median" (below), the hue centre the median hue.
  A layer with no texels gets no palette and is printed.
- A near-grey layer (median saturation below GREY_SATURATION) keeps one hue, the mean hue of its texels by
  chroma weight, and its rolls stay within GREY_REACH saturation points of its median after the species'
  look.colour_range (F1.5b Task 17).
- Palettes of one layer with equal ranges join into the first, with the sum of their weights: the roll is the
  same, and no file repeats a palette (F1.5b Task 17).
- Each layer is drafted from its own texture only, and each sex gets its own entries ("sex": "male" /
  "female", D587). It writes look._basis and the entries of the base set in look.palettes only, and keeps the
  rest of the file. The palettes of the other skin sets come from tools/skins/set_palettes.py.
- Each entry also gets "median": the median saturation and lightness (percent, one decimal) of the
  same texels, without rounding each texel. The in-game recolour
  (F1.5 Task 8c, D587) moves each texel by the rolled colour minus this median.
"""
import json
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
CHECK = "--check" in sys.argv
COMMON = ROOT / "common/src/main"
LAYERS_JAVA = COMMON / "java/net/dumbcode/projectnublar/api/dinosaur/SpeciesLayers.java"
TEXTURES = COMMON / "resources/assets/projectnublar/textures/entity"
SPECIES = COMMON / "resources/data/projectnublar/species"
GEO = COMMON / "resources/assets/projectnublar/geckolib/models/entity"
HIDDEN_BONE = {"male": "crestFemale1", "female": "crestMale1"}  # DinosaurRenderer shows one crest per gender
SEXES = ("male", "female")
LOW, HIGH = 10, 90
MIN_ALPHA = 0.1

# The margin around a layer's measured spread (the outer limit of every palette), and the tiers below, are
# the controller's default (Task 8b fix rounds 1 and 2, 2026-12-11): guesses, to be tuned in playtest.
# SpeciesPalettesTest checks the palettes against the same numbers.
HUE_MARGIN = 6  # degrees on each side of the hue spread
PERCENT_MARGIN = 4  # saturation and lightness points on each side of their spread, then clamped to 0-100
COMMON_WEIGHT = 40  # each of the 2 common palettes: 80 % of the rolls
UNCOMMON_WEIGHT = 8  # each of the 2 uncommon palettes: 16 %
RARE_DARK_WEIGHT = 3  # the rare palette at the dark end
RARE_LIGHT_WEIGHT = 1  # the rare palette at the light end: the lead wants pale rarer than dark
# A tier's reach, as a share of the way from the median to a channel's limit on each side.
COMMON_SHARE = 0.15
UNCOMMON_SHARE = 0.45
# A layer whose recorded "median" saturation (median_sl) is below this is near-grey (the lead, 2026-12-11: "Grey
# layers keep own hue"): the hue of its greyest texels is noise, so each of its palettes keeps the mean hue by
# chroma weight (mean_hue) as one value, and its saturation limits are the measured 10th to 90th percentile spread
# with no margin; the tiers apply inside them, held to GREY_REACH.
# Controller default, tuned in playtest; SpeciesPalettesTest uses the same number.
GREY_SATURATION = 12
# How far, in saturation points, a roll of a near-grey layer can end from the layer's median (F1.5b Task 17): the
# recolour gives every texel the one hue and adds the rolled saturation minus the median, so a wide roll turns a
# grey animal red. The game scales a roll's distance from the median by look.colour_range (Palette.scaled), so a
# factor above 1 narrows the range by it. SpeciesPalettesTest uses the same number.
GREY_REACH = 2
# Common hue endpoints and split in degrees, saturation and lightness in percent.
OWN_COMMON = {
    ("velociraptor", "male", "yellow"): ((34, 37, 40), (47, 56), (50, 67)),
}
BASIS = ("palettes: drafted by tools/palettes/draft_palettes.py from each layer texture of each sex: every range"
         " inside the layer's 10th to 90th percentile plus a margin (hue 6, saturation and lightness 4), the base"
         " without the texels that a layer repeats; weights"
         " 40 + 40 within 0.15 of the way from the median to the limits in hue, saturation and lightness, 8 + 8"
         " within 0.45, 3 at the dark end and 1 at the light end; a near-grey layer (median saturation below 12)"
         " keeps one hue, the mean hue of its texels by chroma weight, and rolls at most 2 saturation points"
         " from its median after colour_range; equal palettes of one layer are joined into one with the sum of"
         " their weights (F1.5 Task 8b, D572, D587, F1.5b Task 17).")


# One row of SpeciesLayers.java: both("name", index), male(...) or female(...), with an optional third argument,
# the layer it is drawn below. A name, an index or a below may be a constant of the file (BELLY, FIXED).
TABLE_ROW = re.compile(r'\b(both|male|female)\(\s*("[^"]*"|-?\w+)\s*,\s*("[^"]*"|-?\w+)\s*(?:,\s*("[^"]*"|\w+)\s*)?\)')
# The key of the base set of a species in the table's Map.of, alone on its line.
TABLE_KEY = re.compile(r'^\s*baseSetOf\("(\w+)"\),\s*$', re.M)


def table_lists():
    """{species: {sex: [(name, colour index, below or None)]}}: the base set of SpeciesLayers.java in list order.

    A row of one sex is in the list of that sex only. withTriceratopsHorns(...) adds the twelve horn rows and the
    four rows of yellow tips, and withCrestsAndEyelids(...) the three crest rows and the eyelids.
    Stops when a species file in SPECIES has no lists in the table."""
    source = LAYERS_JAVA.read_text(encoding="utf-8")
    constants = dict(re.findall(r'static final String (\w+) = "([^"]*)";', source))
    constants.update(re.findall(r"static final int (\w+) = (-?\d+);", source))

    def value(token):
        return token[1:-1] if token.startswith('"') else constants.get(token, token)

    def rows(text):
        return [(sex, value(name), int(value(index)), value(below) if below else None)
                for sex, name, index, below in TABLE_ROW.findall(text)]

    horns = rows(source[source.index("TRICERATOPS_HORNS ="):source.index(" ROWS =")])
    crests = re.findall(r'"(\w+)"', source[source.index("PARASAUROLOPHUS_CRESTS ="):source.index("TRICERATOPS_HORNS =")])
    block = source[source.index(" ROWS ="):source.index(" ROWS_OF_SETS =")]
    keys = list(TABLE_KEY.finditer(block))
    lists = {}
    for i, key in enumerate(keys):
        body = block[key.end():keys[i + 1].start() if i + 1 < len(keys) else len(block)]
        species_rows = rows(body) + (horns if "withTriceratopsHorns(" in body else [])
        if "withCrestsAndEyelids(" in body:
            species_rows += [("both", name, -1, None) for name in (*crests, "eyelids")]
        lists[key.group(1)] = {sex: [(name, index, below) for only, name, index, below in species_rows
                                     if only in ("both", sex)] for sex in SEXES}
    missing = sorted(path.stem for path in SPECIES.glob("*.json") if path.stem not in lists)
    if missing or not lists:
        raise SystemExit(f"{LAYERS_JAVA}: no layer lists for {missing or 'any species'}")
    return lists


def layer_lists():
    """{species: {sex: [colour layer names]}} from the layer table, "base" first: each layer of colour index -1
    is a detail layer and has no palette."""
    return {species: {sex: ["base"] + [name for name, index, _ in rows if index != -1 and name != "base"]
                      for sex, rows in sexes.items()}
            for species, sexes in table_lists().items()}


def exact_hsl(rgb):
    """Hue (degrees), saturation and lightness (percent) of an N x 3 array of 0-1 colours, not rounded."""
    mx, mn = rgb.max(1), rgb.min(1)
    light = (mx + mn) / 2
    chroma = mx - mn
    sat = np.where(chroma == 0, 0, chroma / np.maximum(1e-9, 1 - np.abs(2 * light - 1)))
    safe = np.where(chroma == 0, 1, chroma)
    r, g, b = rgb[:, 0], rgb[:, 1], rgb[:, 2]
    hue = np.where(mx == r, ((g - b) / safe) % 6, np.where(mx == g, (b - r) / safe + 2, (r - g) / safe + 4))
    return np.where(chroma == 0, 0, hue * 60), np.clip(sat, 0, 1) * 100, light * 100


def hsl(rgb):
    """exact_hsl in whole degrees and percents."""
    hue, sat, light = exact_hsl(rgb)
    return np.round(hue) % 360, np.round(sat), np.round(light)


def median_sl(rgb):
    """The median saturation and lightness (percent, one decimal) of an N x 3 array of 0-1 colours, each
    texel unrounded: the values the recolour shifts from."""
    _, sat, light = exact_hsl(rgb)
    return {"saturation": round(float(np.median(sat)), 1), "lightness": round(float(np.median(light)), 1)}


def mean_hue(rgb):
    """The mean hue on the hue circle (whole degrees, 0 to 359) of an N x 3 array of 0-1 colours, each texel
    weighted by its chroma, its largest channel less its smallest: the colour that a player sees. A grey or an
    almost white texel, whose hue is noise, so counts for next to nothing; its HSL saturation can be high."""
    chroma = rgb.max(1) - rgb.min(1)
    angle = np.radians(exact_hsl(rgb)[0])
    return whole(math.degrees(math.atan2((chroma * np.sin(angle)).sum(), (chroma * np.cos(angle)).sum()))) % 360


def descendants(bones, root):
    """The names of a bone and of every bone under it."""
    out, todo = set(), [root]
    while todo:
        name = todo.pop()
        out.add(name)
        todo += [b["name"] for b in bones if b.get("parent") == name]
    return out


def face_rects(cube):
    """The texture rectangles (u, v, width, height, in geo pixels) of a cube's faces: per-face UV, or box UV."""
    uv = cube["uv"]
    if isinstance(uv, dict):
        return [(*face["uv"], *face["uv_size"]) for face in uv.values()]
    (u, v), (w, h, d) = uv, cube["size"]
    return [(u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h),
            (u + d, v, w, d), (u + d + w, v, w, d)]


def layer_file(species, sex, layer):
    """The texture of a layer of the base set: in the folder of the sex, or in shared when both sexes draw one file."""
    own = TEXTURES / species / sex / f"{layer}.png"
    return own if own.exists() else TEXTURES / species / "shared" / f"{layer}.png"


def uv_mask(species, sex, shape):
    """True for each texel of a (height, width) layer texture that a face of the sex's model uses: the male
    T. rex geo for the male, the other gender's crest hidden as DinosaurRenderer hides it."""
    male = GEO / f"{species}_male.geo.json"
    path = male if sex == "male" and male.exists() else GEO / f"{species}.geo.json"
    geo = json.loads(path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    bones = geo["bones"]
    hidden = descendants(bones, HIDDEN_BONE[sex])
    scale_x = shape[1] / geo["description"]["texture_width"]
    scale_y = shape[0] / geo["description"]["texture_height"]
    mask = np.zeros(shape, bool)
    for bone in bones:
        if bone["name"] in hidden:
            continue
        for cube in bone.get("cubes", []):
            for u, v, w, h in face_rects(cube):
                x0, x1 = sorted((u * scale_x, (u + w) * scale_x))
                y0, y1 = sorted((v * scale_y, (v + h) * scale_y))
                mask[max(0, math.floor(y0)):math.ceil(y1), max(0, math.floor(x0)):math.ceil(x1)] = True
    return mask


def rgba(path):
    return np.asarray(Image.open(path).convert("RGBA"))


def texels(path, species, sex, above=()):
    """The 0-1 RGB of the texels that draw: alpha >= MIN_ALPHA and on a face of the model. A texel that a layer of
    above (names of layers of the same skin) repeats, opaque and in the same colour, is left out."""
    image = rgba(path)
    own = uv_mask(species, sex, image.shape[:2])
    files = [layer_file(species, sex, name) for name in above]
    for layer in (rgba(file) for file in files if file.exists()):
        own &= ~((layer[..., 3] == 255) & (layer[..., :3] == image[..., :3]).all(-1))
    image = image[own].astype(float) / 255
    return image[image[:, 3] >= MIN_ALPHA][:, :3]


def unwrap(hue):
    """Turns the hues so that the widest empty arc of the wheel sits at 0: no part of the layer crosses 0."""
    present = np.unique(hue.astype(int))
    gaps = np.diff(np.append(present, present[0] + 360))
    start = int(present[(np.argmax(gaps) + 1) % len(present)])
    return (hue - start) % 360, start


def spread(values):
    return np.percentile(values, LOW), np.percentile(values, HIGH)


def whole(value):
    """Rounds half up, so that a band edge does not move with Python's round-half-to-even."""
    return int(np.floor(value + 0.5))


def layer_range(turned, sat, light):
    """The layer's range: its 10th to 90th percentile spread plus the margin, as whole numbers."""
    (h0, h1), (s0, s1), (l0, l1) = spread(turned), spread(sat), spread(light)
    return [(whole(h0 - HUE_MARGIN), whole(h1 + HUE_MARGIN)),
            (max(0, whole(s0 - PERCENT_MARGIN)), min(100, whole(s1 + PERCENT_MARGIN))),
            (max(0, whole(l0 - PERCENT_MARGIN)), min(100, whole(l1 + PERCENT_MARGIN)))]


def around(median, low, high, share):
    """The whole values within share of the way from the median to each limit (the median held inside them)."""
    median = min(max(median, low), high)
    return whole(median - share * (median - low)), whole(median + share * (high - median))


def lightness_bands(median, low, high):
    """The 5 lightness bands, dark to light: rare, uncommon, common, uncommon, rare.

    The edges sit COMMON_SHARE and UNCOMMON_SHARE of the way from the median to each end. A band too narrow
    to hold a value becomes one value next to its neighbour (it may then overlap it)."""
    common_lo, common_hi = around(median, low, high, COMMON_SHARE)
    uncommon_lo, uncommon_hi = around(median, low, high, UNCOMMON_SHARE)

    def band(lo, hi):
        if lo <= hi:
            return lo, hi
        one = min(max(lo, low), high)
        return one, one

    return [band(low, uncommon_lo - 1), band(uncommon_lo, common_lo - 1), (common_lo, common_hi),
            band(common_hi + 1, uncommon_hi), band(uncommon_hi + 1, high)]


def held(limits, median, colour_range):
    """A near-grey saturation range held to the whole values whose roll ends within GREY_REACH of the median."""
    reach = GREY_REACH / max(1, colour_range)
    low, high = math.ceil(median - reach), math.floor(median + reach)
    return tuple(min(max(limit, low), high) for limit in limits)


def draft(path, species, sex, colour_range, above=()):
    """The layer's range, median lightness, palettes and median_sl, or None for a layer with no texels.

    Palettes, in order: common lower hue half, common upper hue half, uncommon below, uncommon above,
    rare dark, rare light. colour_range is the species' look.colour_range. above: as texels has it."""
    rgb = texels(path, species, sex, above)
    if len(rgb) == 0:
        return None
    hue, sat, light = hsl(rgb)
    turned, start = unwrap(hue)
    medians = median_sl(rgb)
    hue_mid, sat_mid, light_mid = whole(np.median(turned)), medians["saturation"], medians["lightness"]
    grey = sat_mid < GREY_SATURATION
    hue_range, sat_range, light_range = ranges = layer_range(turned, sat, light)
    if grey:
        sat_range = tuple(whole(v) for v in spread(sat))
    dark, below, common, above, pale = lightness_bands(light_mid, *light_range)
    hue_common, sat_common = around(hue_mid, *hue_range, COMMON_SHARE), around(sat_mid, *sat_range, COMMON_SHARE)
    hue_uncommon = around(hue_mid, *hue_range, UNCOMMON_SHARE)
    sat_uncommon = around(sat_mid, *sat_range, UNCOMMON_SHARE)
    own = OWN_COMMON.get((species, sex, path.stem))
    if own:
        (low, middle, high), sat_common, common = own
        hue_common = (low - start, high - start)
        hue_mid = middle - start
    palettes = [
        ([(hue_common[0], hue_mid), sat_common, common], COMMON_WEIGHT),
        ([(hue_mid, hue_common[1]), sat_common, common], COMMON_WEIGHT),
        ([hue_uncommon, sat_uncommon, below], UNCOMMON_WEIGHT),
        ([hue_uncommon, sat_uncommon, above], UNCOMMON_WEIGHT),
        ([hue_range, sat_range, dark], RARE_DARK_WEIGHT),
        ([hue_range, sat_range, pale], RARE_LIGHT_WEIGHT),
    ]
    if grey:
        own_hue = (mean_hue(rgb) - start) % 360
        palettes = [([(own_hue, own_hue), held(s, sat_mid, colour_range), l], weight) for (_, s, l), weight in palettes]
    return start, ranges, light_mid, palettes, medians


def to_hue(turned_range, start):
    """Turns a hue range back; a range that would cross 0 keeps its larger side."""
    lo, hi = (int(turned_range[0] + start) % 360, int(turned_range[1] + start) % 360)
    if lo <= hi:
        return [lo, hi]
    return [lo, 359] if 359 - lo >= hi else [0, hi]


def palette_json(palette, start):
    ranges, weight = palette
    return {"hue": to_hue(ranges[0], start), "saturation": list(ranges[1]), "lightness": list(ranges[2]),
            "weight": weight}


def joined(palettes):
    """The palettes of a layer (palette_json) with equal ranges joined into the first, with the sum of the weights."""
    out = []
    for palette in palettes:
        same = next((p for p in out if all(p[key] == palette[key] for key in ("hue", "saturation", "lightness"))), None)
        if same:
            same["weight"] += palette["weight"]
        else:
            out.append(palette)
    return out


def main():
    report = []
    table = table_lists()
    for species, sexes in sorted(layer_lists().items()):
        species_file = SPECIES / f"{species}.json"
        if not species_file.exists():
            report.append(f"{species}: no species file, skipped")
            continue
        colour_range = json.loads(species_file.read_text(encoding="utf-8")).get("look", {}).get("colour_range", 1.0)
        entries = []
        for sex in SEXES:
            for layer in sexes.get(sex, []):
                path = layer_file(species, sex, layer)
                if not path.exists():
                    continue
                above = [name for name, _, _ in table[species][sex] if name != "base"] if layer == "base" else ()
                result = draft(path, species, sex, colour_range, above)
                if result is None:
                    report.append(f"{species} {sex} {layer}: no texels, no palette")
                    continue
                start, ranges, median, palettes, medians = result
                range_text = " ".join(f"{k}{list(r)}" for k, r in zip("HSL", ranges))
                bands = " ".join(f"{palettes[i][0][2][0]}-{palettes[i][0][2][1]}" for i in (4, 2, 0, 3, 5))
                report.append(f"{species} {sex} {layer}: hue start {start}, range {range_text}, median L{median:g},"
                              f" L bands {bands}")
                entries.append({"layer": layer, "sex": sex, "median": medians,
                                "palettes": joined([palette_json(p, start) for p in palettes])})
        if not CHECK:
            write_palettes(species_file, entries)
    print("\n".join(report))


def basis(species):
    """look._basis of a species: how its palettes were drafted, and its exceptions."""
    if species == "velociraptor":
        return BASIS + (" P14 exception: the two common palettes of the male yellow layer are wider"
                        " so Natural changes the Back visibly at colour_range 0.6.")
    return BASIS


def entry_lines(entry, nl):
    """One entry of look.palettes as text: a line per palette."""
    start = (f'      {{"layer": {json.dumps(entry["layer"])}, "sex": "{entry["sex"]}",'
             f' "median": {json.dumps(entry["median"])}, "palettes": [')
    return start + nl + ("," + nl).join(f"        {json.dumps(p)}" for p in entry["palettes"]) + nl + "      ]}"


def write_palettes(species_file, entries):
    """Writes look._basis and the entries of the base set in look.palettes. Every other line of the file stays: the
    other keys, and the entries that this script does not draft (another skin set, a layer for another model)."""
    text = species_file.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in text else "\n"
    head = f'    "palettes": [{nl}'
    if f'  "look": {{{nl}' not in text or head not in text:
        raise SystemExit(f"{species_file}: has no look.palettes that this script can replace")
    start = text.index(head, text.index(f'  "look": {{{nl}')) + len(head)
    end = text.index(f"{nl}    ]", start)
    drafted = {(entry["layer"], entry["sex"]) for entry in entries}
    kept = []
    for lines in text[start:end].split(f"      ]}},{nl}"):
        lines = lines if lines.endswith("      ]}") else lines + "      ]}"
        entry = json.loads(lines)
        if entry.get("variant") or (entry["layer"], entry.get("sex")) not in drafted:
            kept.append(lines)
    body = ("," + nl).join([entry_lines(entry, nl) for entry in entries] + kept)
    text = text[:start] + body + text[end:]
    old = json.dumps(json.loads(text)["look"]["_basis"], ensure_ascii=False)
    new = json.dumps(basis(species_file.stem), ensure_ascii=False)
    species_file.write_bytes(text.replace(old, new, 1).encode("utf-8"))


if __name__ == "__main__":
    main()
