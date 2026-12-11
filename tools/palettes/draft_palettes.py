"""Drafts the natural colour palettes of each species (F1.5 Task 8b, D572, D587) into look.palettes.

Run from the worktree root: python -I tools/palettes/draft_palettes.py .  (add --check to print only)

What it does:
- Reads each species' layer lists from the renderer (client/CommonClientClass.java): the female list is
  LAYER_REGISTRY, the male list MALE_LAYER_REGISTRY when the species has one. A layer with basic layer -1 is
  fixed and gets no palette. "base" (the base pass colour) is a colour layer of every species.
- For each colour layer of each sex whose texture exists, it measures the HSL of the texels that draw:
  alpha >= 0.1 (entityTranslucent discards less), and inside a face of the sex's model (uv_mask; texels
  that no face uses never draw). The layer's range is its 10th to 90th percentile
  spread of hue, saturation and lightness (D587) plus a small margin (HUE_MARGIN, PERCENT_MARGIN),
  saturation and lightness clamped to 0-100. Every palette sits inside that range.
- It drafts 6 palettes per layer and sex, by lightness distance from the layer's median lightness:
  2 common palettes in the median band (one per hue half), 2 uncommon ones just below and just above
  it, 1 rare palette at the dark end and 1 at the light end of the range. The weights make a common
  roll the usual one and an extreme one rare, but possible. The hue and saturation of each palette are
  the 10th to 90th percentile of the texels in its band, plus the margin, inside the layer's range.
  A layer with no texels gets no palette and is printed.
- Each layer is drafted from its own texture only, and each sex gets its own entries ("sex": "male" /
  "female", D587). It writes look.palettes only.
- Each entry also gets "median": the median saturation and lightness (percent, one decimal) of the
  same texels, without rounding each texel, as palette_sheet.py's median_sl. The in-game recolour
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
LAYERS_JAVA = COMMON / "java/net/dumbcode/projectnublar/client/CommonClientClass.java"
TEXTURES = COMMON / "resources/assets/projectnublar/textures/entity"
SPECIES = COMMON / "resources/data/projectnublar/species"
GEO = COMMON / "resources/assets/projectnublar/geckolib/models/entity"
HIDDEN_BONE = {"male": "crestFemale1", "female": "crestMale1"}  # DinosaurRenderer shows one crest per gender
SEXES = ("male", "female")
LOW, HIGH = 10, 90
MIN_ALPHA = 0.1

# The margin around a layer's measured spread, and the palette weights and lightness bands below, are the
# controller's default of Task 8b fix round 1 (2026-12-11): a guess, to be tuned in playtest.
# SpeciesPalettesTest checks the palettes against the same two margins.
HUE_MARGIN = 6  # degrees on each side of the hue spread
PERCENT_MARGIN = 4  # saturation and lightness points on each side of their spread, then clamped to 0-100
COMMON_WEIGHT = 30  # each of the 2 palettes in the median band
UNCOMMON_WEIGHT = 15  # each of the 2 palettes just below and just above the median band
RARE_DARK_WEIGHT = 6  # the palette at the dark end of the range
RARE_LIGHT_WEIGHT = 4  # the palette at the light end: the lead wants pale rarer than dark
# The edges of the lightness bands, as a share of the way from the median to each end of the layer's range:
# the median band reaches COMMON_BAND of that way, the uncommon bands UNCOMMON_BAND, the rare bands the rest.
# These two are the builder's guess, not the controller's (also to be tuned in playtest).
COMMON_BAND = 0.2
UNCOMMON_BAND = 0.5
# A layer whose median saturation is below this is near-grey (the lead, 2026-12-11: "Grey layers keep own hue"):
# its hue there is noise, so each of its palettes keeps the layer's median hue as one value, and its saturation
# is the measured 10th to 90th percentile spread with no margin. Only the lightness rolls, in the usual bands.
# Controller default, tuned in playtest; SpeciesPalettesTest uses the same number.
GREY_SATURATION = 12
BASIS = ("palettes: drafted by tools/palettes/draft_palettes.py from each layer texture of each sex: every range"
         " inside the layer's 10th to 90th percentile plus a margin (hue 6, saturation and lightness 4); weights"
         " 30 near the median lightness, 15 just beside it, 6 and 4 at the dark and light ends; a near-grey layer"
         " (median saturation below 12) keeps its median hue and its measured saturation (F1.5 Task 8b, D572, D587).")


def layer_lists():
    """{species: {sex: [colour layer names]}} from the renderer's registries, "base" first."""
    source = LAYERS_JAVA.read_text(encoding="utf-8")
    puts = list(re.finditer(r"(MALE_)?LAYER_REGISTRY\.put\(EntityInit\.(\w+)\.get\(\)", source))
    lists = {}
    for i, put in enumerate(puts):
        end = puts[i + 1].start() if i + 1 < len(puts) else source.index("private static List<DinoLayer> withTriceratopsHorns")
        body = source[put.end():end]
        colour = [name for name, basic in re.findall(r'new DinoLayer\("([^"]+)",\s*(-?\d+)', body) if basic != "-1"]
        species = put.group(2).lower()
        sexes = ("male",) if put.group(1) else SEXES
        for sex in sexes:
            lists.setdefault(species, {})[sex] = ["base"] + [n for n in colour if n != "base"]
    return lists


def hsl(rgb):
    """Hue (degrees), saturation and lightness (percent) of an N x 3 array of 0-1 colours."""
    mx, mn = rgb.max(1), rgb.min(1)
    light = (mx + mn) / 2
    chroma = mx - mn
    sat = np.where(chroma == 0, 0, chroma / np.maximum(1e-9, 1 - np.abs(2 * light - 1)))
    safe = np.where(chroma == 0, 1, chroma)
    r, g, b = rgb[:, 0], rgb[:, 1], rgb[:, 2]
    hue = np.where(mx == r, ((g - b) / safe) % 6, np.where(mx == g, (b - r) / safe + 2, (r - g) / safe + 4))
    hue = np.where(chroma == 0, 0, hue * 60)
    return np.round(hue) % 360, np.round(np.clip(sat, 0, 1) * 100), np.round(light * 100)


def median_sl(rgb):
    """The median saturation and lightness (percent, one decimal) of an N x 3 array of 0-1 colours, each
    texel unrounded, as palette_sheet.py's median_sl: the values the recolour shifts from."""
    mx, mn = rgb.max(1), rgb.min(1)
    light = (mx + mn) / 2
    chroma = mx - mn
    sat = np.where(chroma == 0, 0, chroma / np.maximum(1e-9, 1 - np.abs(2 * light - 1)))
    return {"saturation": round(float(np.median(np.clip(sat, 0, 1) * 100)), 1),
            "lightness": round(float(np.median(light * 100)), 1)}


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


def texels(path, species, sex):
    """The 0-1 RGB of the texels that draw: alpha >= MIN_ALPHA and on a face of the model."""
    image = np.asarray(Image.open(path).convert("RGBA")).astype(float) / 255
    image = image[uv_mask(species, sex, image.shape[:2])]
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


def part_range(values, part, margin, bounds):
    """The 10th to 90th percentile of the part plus the margin, inside bounds; bounds for an empty part."""
    if not part.any():
        return bounds
    lo, hi = spread(values[part])
    return max(bounds[0], whole(lo - margin)), min(bounds[1], whole(hi + margin))


def lightness_bands(median, low, high):
    """The 5 lightness bands, dark to light: rare, uncommon, the median band, uncommon, rare.

    The edges sit COMMON_BAND and UNCOMMON_BAND of the way from the median to each end. A band too narrow
    to hold a value becomes one value next to its neighbour (it may then overlap it)."""
    common_lo, common_hi = whole(median - COMMON_BAND * (median - low)), whole(median + COMMON_BAND * (high - median))
    uncommon_lo = whole(median - UNCOMMON_BAND * (median - low))
    uncommon_hi = whole(median + UNCOMMON_BAND * (high - median))

    def band(lo, hi):
        if lo <= hi:
            return lo, hi
        one = min(max(lo, low), high)
        return one, one

    return [band(low, uncommon_lo - 1), band(uncommon_lo, common_lo - 1), (common_lo, common_hi),
            band(common_hi + 1, uncommon_hi), band(uncommon_hi + 1, high)]


def draft(path, species, sex):
    """The layer's range, median lightness, palettes and median_sl, or None for a layer with no texels.

    Palettes, in order: common lower hue half, common upper hue half, uncommon below, uncommon above,
    rare dark, rare light."""
    rgb = texels(path, species, sex)
    if len(rgb) == 0:
        return None
    hue, sat, light = hsl(rgb)
    turned, start = unwrap(hue)
    median = float(np.median(light))
    grey = (whole(np.median(turned)), tuple(whole(v) for v in spread(sat))) if np.median(sat) < GREY_SATURATION else None
    hue_range, sat_range, light_range = ranges = layer_range(turned, sat, light)
    keep = np.ones(len(hue), bool)
    for values, (lo, hi) in zip((turned, sat, light), ranges):
        keep &= (values >= lo) & (values <= hi)
    turned, sat, light = turned[keep], sat[keep], light[keep]
    dark, below, common, above, pale = lightness_bands(median, *light_range)

    def palette(band, weight, part=None, hue_bounds=hue_range):
        in_band = (light >= band[0]) & (light <= band[1])
        part = in_band if part is None else part
        return ([part_range(turned, part, HUE_MARGIN, hue_bounds), part_range(sat, part, PERCENT_MARGIN, sat_range),
                 band], weight)

    in_common = (light >= common[0]) & (light <= common[1])
    split = min(max(whole(np.median(turned[in_common] if in_common.any() else turned)), hue_range[0]), hue_range[1])
    palettes = [
        palette(common, COMMON_WEIGHT, in_common & (turned <= split), (hue_range[0], split)),
        palette(common, COMMON_WEIGHT, in_common & (turned >= split), (split, hue_range[1])),
        palette(below, UNCOMMON_WEIGHT),
        palette(above, UNCOMMON_WEIGHT),
        palette(dark, RARE_DARK_WEIGHT),
        palette(pale, RARE_LIGHT_WEIGHT),
    ]
    if grey:
        palettes = [([(grey[0], grey[0]), grey[1], light_band], weight) for (_, _, light_band), weight in palettes]
    return start, ranges, median, palettes, median_sl(rgb)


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


def main():
    report = []
    for species, sexes in sorted(layer_lists().items()):
        species_file = SPECIES / f"{species}.json"
        if not species_file.exists():
            report.append(f"{species}: no species file, skipped")
            continue
        entries = []
        for sex in SEXES:
            for layer in sexes.get(sex, []):
                path = TEXTURES / species / sex / f"{layer}.png"
                if not path.exists():
                    continue
                result = draft(path, species, sex)
                if result is None:
                    report.append(f"{species} {sex} {layer}: no texels, no palette")
                    continue
                start, ranges, median, palettes, medians = result
                range_text = " ".join(f"{k}{list(r)}" for k, r in zip("HSL", ranges))
                bands = " ".join(f"{palettes[i][0][2][0]}-{palettes[i][0][2][1]}" for i in (4, 2, 0, 3, 5))
                report.append(f"{species} {sex} {layer}: hue start {start}, range {range_text}, median L{median:g},"
                              f" L bands {bands}")
                entries.append({"layer": layer, "sex": sex, "median": medians,
                                "palettes": [palette_json(p, start) for p in palettes]})
        if not CHECK:
            write_palettes(species_file, entries)
    print("\n".join(report))


def palettes_text(entries, nl):
    """The look block as text: one line per palette, so the rest of the file keeps its own layout."""
    lines = []
    for i, entry in enumerate(entries):
        head = (f'      {{"layer": {json.dumps(entry["layer"])}, "sex": "{entry["sex"]}",'
                f' "median": {json.dumps(entry["median"])}, "palettes": [')
        body = [f"        {json.dumps(p)}" for p in entry["palettes"]]
        lines.append(head + nl + ("," + nl).join(body) + nl + "      ]}" + ("," if i < len(entries) - 1 else ""))
    return (f'  "look": {{{nl}    "_basis": {json.dumps(BASIS)},{nl}    "palettes": [{nl}'
            + nl.join(lines) + f"{nl}    ]{nl}  }}")


def write_palettes(species_file, entries):
    """Adds look.palettes as the file's last key, or replaces the look block this script wrote before."""
    text = species_file.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in text else "\n"
    marker = f',{nl}  "look": {{'
    if marker in text:
        text = text[:text.index(marker)] + nl + "}" + nl
    if set(json.loads(text).keys()) & {"look"}:
        raise SystemExit(f"{species_file}: has a look block that this script did not write")
    body = text.rstrip()[:-1].rstrip()
    species_file.write_bytes((body + "," + nl + palettes_text(entries, nl) + nl + "}" + nl).encode("utf-8"))


if __name__ == "__main__":
    main()
