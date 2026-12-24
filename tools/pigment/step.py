"""The colour step of a pigment look: the reference of PigmentTint (F2.4, Task 7). README.md has the rules.

Colours are OKLab [L, a, b] in doubles. A table is the content of assets/projectnublar/pigment/<species>.json.
"""
import numpy as np

LMS = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
LAB = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
TO_LMS, TO_RGB = np.linalg.inv(LAB), np.linalg.inv(LMS)
GENES = (
    ("albino", "amelanistic", "ino", "hypomelanistic", "isabelline", "melanistic"),
    ("axanthic", "xanthic", "cyan"),
    ("anerythristic", "erythristic"),
    ("leucistic", "piebald", "abundant"),
)
# Only the first condition that has an entry for them moves these: a second shift would cloud an eye.
ONCE = ("eyes", "iris_light", "pupil", "highlight", "mouth", "nostrils")
PATCH_B = 0.0032  # the white of a patch: neutral, a trace warm, never blue


def oklab(rgb):
    """rgb: 0 to 1, sRGB."""
    linear = np.where(rgb <= 0.04045, rgb / 12.92, ((rgb + 0.055) / 1.055) ** 2.4)
    return np.cbrt(linear @ LMS.T) @ LAB.T


def linear_rgb(lab):
    return ((lab @ TO_LMS.T) ** 3) @ TO_RGB.T


def to_rgb(lab):
    linear = np.clip(linear_rgb(lab), 0, 1)
    return np.where(linear <= 0.0031308, 12.92 * linear, 1.055 * linear ** (1 / 2.4) - 0.055)


def middle_of(rgba, cutoff=26):
    """The middle colour of a layer: the median of L, of a and of b over its drawn texels."""
    return np.median(oklab(rgba[rgba[..., 3] >= cutoff][:, :3] / 255.0), axis=0)


def fits(lab):
    rgb = linear_rgb(lab)
    return ((rgb >= 0) & (rgb <= 1)).all(-1)


def less_chroma(lab):
    """A colour outside sRGB keeps its lightness and its hue and loses chroma until it exists."""
    out = lab.copy()
    out[:, 0] = np.clip(out[:, 0], 0, 1)
    bad = ~fits(out)
    if bad.any():
        c, lo, hi = out[bad], np.zeros(bad.sum()), np.ones(bad.sum())
        for _ in range(24):
            mid = (lo + hi) / 2
            ok = fits(np.column_stack((c[:, 0], c[:, 1:] * mid[:, None])))
            lo, hi = np.where(ok, mid, lo), np.where(ok, hi, mid)
        out[bad, 1:] = c[:, 1:] * lo[:, None]
    return out


def other_lightness(lab):
    """A colour outside sRGB keeps a and b and takes the nearest lightness that has them; when none has them, the
    chroma first shrinks on the same hue. The rule of the approved Tyrannosaurus sheet."""
    from make_pigment import gamut_shoulder

    return gamut_shoulder(lab)[0]


def curve(light, ends, strength):
    """Near white and near black the lightness bends softly, so the shading of a pale belly stays visible."""
    for end, (knee, width) in (ends or {}).items():
        over = np.maximum(0, knee - (1 - light if end == "white" else light))
        bend = over - over / np.sqrt(1 + (over / width) ** 2)
        light = light + strength * (bend if end == "black" else -bend)
    return light


def parts_of(entry, rgb):
    """[(role, middle, which texels)] of a layer. A part takes texels by their painted colour; the rest is the layer's role."""
    rest = np.ones(len(rgb), bool)
    found = []
    near = [p for p in entry.get("parts", []) if p.get("nearest")]
    if near:  # each texel goes to the paint with the nearest middle colour; the layer itself is the first paint
        middles = np.array([entry["middle"], *(p["middle"] for p in near)])
        gap = oklab(rgb / 255.0)[:, None] - middles[None]
        closest = (gap * gap).sum(2).argmin(1)
    for part in entry.get("parts", []):
        if part.get("nearest"):
            hit = closest == 1 + near.index(part)
        elif "darkest" in part:
            hit = rgb.max(1) <= part["darkest"]
        elif "lightest" in part:
            hit = rgb.min(1) >= part["lightest"]
        elif "lightness" in part:
            light = oklab(rgb / 255.0)[:, 0]
            hit = (light >= part["lightness"][0]) & (light <= part["lightness"][1])
        else:
            lab = oklab(rgb / 255.0)
            hue = np.degrees(np.arctan2(lab[:, 2], lab[:, 1])) % 360
            hit = (hue >= part["hue"][0]) & (hue < part["hue"][1])
        hit &= rest
        rest &= ~hit
        found.append((part["role"], np.array(part["middle"]), hit))
    return [(entry["role"], np.array(entry["middle"]), rest), *found]


def in_order(shown):
    """Gene order: the dark gene first."""
    return sorted(shown, key=lambda c: next(n for n, gene in enumerate(GENES) if c in gene) if c != "vitiligo" else 9)


def recolour(skin, layer, rgb, shown, strength=1.0, rule="add"):
    """The texels (n x 3, 0 to 255) of one painted layer under the shown conditions, as doubles of 0 to 255."""
    entry = skin["layers"].get(layer)
    if entry is None:
        return rgb.astype(float)
    source = oklab(rgb / 255.0)
    out = source.copy()
    moved = np.zeros(len(rgb), bool)
    for role, middle, at in parts_of(entry, rgb):
        if not at.any():
            continue
        x, first, stacked = source[at], True, False
        for condition in in_order(shown):
            look = skin["looks"].get(condition, {}).get(role)
            if look is None or (not first and role in ONCE):
                continue
            step = np.array(look) - middle
            if first or condition == "leucistic":
                now = middle if first else stacked_middle
                x = x + strength * (np.array(look) - now)
                if role not in skin.get("straight", ()):
                    x[:, 0] = curve(x[:, 0], skin.get("curves", {}).get(condition), strength)
                stacked_middle = now + strength * (np.array(look) - now)
            else:
                stacked = True
                axis = {"axanthic": 2, "anerythristic": 1}.get(condition)
                if axis:  # takes a pigment away: toward neutral, never past it
                    x[:, axis] *= 1 - strength
                    stacked_middle = stacked_middle * np.where(np.arange(3) == axis, 1 - strength, 1)
                elif rule == "own":  # tried for the lead: the later condition brings its own colour
                    move = strength * (np.array(look) - stacked_middle) * [0, 1, 1]
                    x, stacked_middle = x + move, stacked_middle + move
                else:  # adds its colour; the lightness is the first condition's
                    x[:, 1:] += strength * step[1:]
                    stacked_middle = stacked_middle + strength * step * [0, 1, 1]
            first = False
        if not first:
            keep_light = stacked or skin.get("gamut") == "chroma"
            out[at] = less_chroma(x) if keep_light else other_lightness(x)
            moved[at] = True
    result = rgb.astype(float)
    result[moved] = to_rgb(out[moved]) * 255
    return result


def patched(skin, layer, rgb, coat, patch):
    """Patches of piebald and vitiligo: patch / 255 of the way in OKLab from the coat to the patch white, which has
    the lightness of the texel's leucistic look and no colour. rgb: painted; coat: under the shown conditions."""
    white = oklab(np.clip(recolour(skin, layer, rgb, ["leucistic"]), 0, 255) / 255.0)
    white[:, 1] = 0
    white[:, 2] = np.minimum(PATCH_B, (1 - white[:, 0]) * 0.27)
    start = oklab(coat / 255.0)
    share = (np.asarray(patch) / 255.0)[:, None]
    return np.where(share > 0, to_rgb(less_chroma(start + share * (white - start))) * 255, coat)
