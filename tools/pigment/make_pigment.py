"""Male Rex pigment studies. Run with python -B build/concept/pigment/make_pigment.py.
Default: translate original OKLab offsets to _approved medians and compare with _keep_fix5.
Use --mode fix1 to reproduce the earlier HSL and occlusion renders.
Use --markings-only to refresh the four spatial variants and both comparison sheets.
Dependencies: NumPy and Pillow. All generated files live beside this script.
"""
from pathlib import Path
import argparse
import colorsys
import json
import struct
import zlib

import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
RES = OUT.parents[2] / "common/src/main/resources"
ART = RES / "assets/projectnublar"
MALE = ART / "textures/entity/tyrannosaurus_rex/male"
GEO = ART / "geckolib/models/entity/tyrannosaurus_rex_male.geo.json"
SPECIES = RES / "data/projectnublar/species/tyrannosaurus_rex.json"
# CommonClientClass.registerLayerNames, applying DinoLayer.drawOrder's two below() moves.
ORDER = "base belly yellow back pattern feet mouth teeth eyes nostrils claws".split()
N = 1024
GRID = 4  # The six coat layers use 256 x 256 art on a 1024 x 1024 atlas.


def rotation(degrees):
    x, y, z = np.radians(degrees) * [-1, -1, 1]
    a, b, c = np.cos([x, y, z])
    d, e, f = np.sin([x, y, z])
    return (np.array([[c, -f, 0], [f, c, 0], [0, 0, 1]]) @
            np.array([[b, 0, e], [0, 1, 0], [-e, 0, b]]) @
            np.array([[1, 0, 0], [0, a, -d], [0, d, a]]))


def geometry():
    """Bedrock -> Blockbench axes and per-face UVs as in dust_trail.py."""
    geo = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    scale = N / np.array([geo["description"]["texture_" + k] for k in ("width", "height")])
    transforms = {}
    for bone in geo["bones"]:
        name = bone["name"]
        pivot = np.array(bone["pivot"]) * [-1, 1, 1]
        parent, offset = transforms[bone["parent"]] if "parent" in bone else (np.eye(3), 0)
        # A single standing pose. Offset the thighs and knees and compensate
        # at the feet to keep both soles level. No changes to the geo file.
        stance = {"thighRight":11, "calfRight":-6, "footRight":-5,
                  "thighLeft":-11, "calfLeft":2.4, "footLeft":8.6}
        rot = rotation([stance.get(name,0),0,0]) @ parent @ rotation(bone.get("rotation", [0,0,0]))
        shift = offset + (parent - rot) @ pivot
        transforms[name] = rot, shift
        for cube in bone.get("cubes", []):
            x, y, z = cube["origin"]
            w, h, l = cube["size"]
            x = -x - w
            X, Y, Z = x + w, y + h, z + l
            # Top left, right edge and down edge, in model units.
            sides = {
                "north": ((X,Y,z), (-w,0,0), (0,-h,0)),
                "south": ((x,Y,Z), (w,0,0), (0,-h,0)),
                "east": ((X,Y,Z), (0,0,-l), (0,-h,0)),
                "west": ((x,Y,z), (0,0,l), (0,-h,0)),
                "up": ((x,Y,z), (w,0,0), (0,0,l)),
                "down": ((x,y,Z), (w,0,0), (0,0,-l)),
            }
            for side, uv in cube["uv"].items():
                start = np.array(uv["uv"]) * scale
                span = np.array(uv["uv_size"]) * scale
                if not span.all():
                    continue
                if side in ("up", "down"):
                    start, span = start + span, -span
                p, r, t = sides[side]
                yield name, rot @ p + shift, rot @ r, rot @ t, (*start, *span)


def surface(faces):
    """One 3D position per UV texel centre, including signed UV sizes.
    Opposite sides of mouth planes and two throat cubes reuse UVs. A shared
    pixel can take only one value, so use the first surface for these.
    """
    xyz = np.full((N, N, 3), np.nan, np.float32)
    for _, p, r, t, (u, v, w, h) in faces:
        x, y = sorted([int(u), int(u+w)]), sorted([int(v), int(v+h)])
        box = xyz[slice(*y), slice(*x)]
        i = (np.arange(*x) + .5 - u) / w
        j = (np.arange(*y) + .5 - v) / h
        np.copyto(box, p + i[:,None]*r + j[:,None,None]*t, where=np.isnan(box))
    return xyz


# Concept choices, not measured phenotypes. Hex midtones, in drawing order:
# base belly yellow back pattern feet | mouth teeth iris nostrils claws.
# '-' leaves that layer's RGB intact. The four local variants use 3D masks below.
PALE = "eef1ed f6f6ee f3f3ec e4e9eb d5dde2 d0d5d7"
ORIGINAL = "- - - - - -"
COATS = {
    "albinism":      "f9e9e3 fff2e7 fff0df f5ded9 efcfcf e5b7b0  e58c8c efe1cc f34861 975054 ddb9a8",
    "amelanism":     "ed993c fbe4a4 ffce31 f27d22 c34620 d68144  db7964 - ff692e 823d30 dca975",
    "leucism":       PALE + "  - - 714428 393236 544f46",
    "piebaldism":    ORIGINAL + "  - - e5a134 - -",
    "hypomelanism":  "a8b28b ded8bb dac986 959c78 787370 807e73  - - cfaf68 514942 68625c",
    "isabellinism":  "bcaa83 dfceb1 d7c08c b19e77 a79571 9f8e6d  - - b57836 6c5040 8f795c",
    "ino":           "f8e4b3 fff2d5 ffe6ac f3cd90 c89364 e5bf93  dc8f79 - f48daf 995950 cca885",
    "vitiligo":      ORIGINAL + "  - - d38a2b - -",
    "melanism":      "292d32 414246 373b41 202329 101116 1d1c20  90554b - e4bc47 09090d 131316",
    "abundism":      ORIGINAL + "  - - f4b642 - -",
    "erythrism":     "b9472c e89d6b ed762f 943021 5d1f21 71332b  b55948 - ffca51 351a1a 331f1c",
    "xanthism":      "d7a523 fce5a0 ffda36 b78a18 75511c 907136  - - f5d642 352716 433423",
    "axanthism":     "767c82 d7dadd adb5be 4e555f 22242b 444953  975e61 - a7d7ee 17191c 262831",
    "anerythrism":   "507842 c7d5a2 bbc948 305442 17332e 394c37  9b867a - b6d961 14211e 23322c",
    "cyanism":       "357eb2 b0dfe5 54d3e0 265991 162749 254868  - - 76e5fa 11182d 1e293c",
    "chimerism":     "cc652e f3c683 f3a146 a03d20 592523 824125  - - f4ab39 - -",
}
SECOND = "324454 aebaba 6f989d 1a2b3c 0c131c 242e39"


def expand(cells):
    return cells.repeat(GRID, axis=0).repeat(GRID, axis=1)


def check_grid(name, atlas):
    """Reject even one mixed cell in a full-size mask or rendered coat layer."""
    cells = N // GRID
    blocks = atlas.reshape(cells, GRID, cells, GRID, -1)
    mixed = (blocks != blocks[:, :1, :, :1]).any(axis=(1, 3, 4))
    if mixed.any():
        row, col = np.argwhere(mixed)[0]
        raise ValueError(f"{name}: {mixed.sum()} off-grid blocks, first at {col*GRID}, {row*GRID}")


def grow_stripes(points, pattern, ripple):
    """Copy the nearest pattern cell in model space, including across UV islands."""
    seeds = pattern[:, 3] >= 128
    grown = np.zeros(len(points), bool)
    color = pattern[:, :3].copy()
    # Prefer growth down the sides. Vary the reach so some gaps stay open.
    radius = np.array([1.18, 1.55, 1.05], np.float32)
    reach = 1 + .17*ripple
    # On the small jaw and cheek cubes the existing bars are a cell apart.
    # Taper the growth there to leave some of their green and yellow gaps.
    reach *= 1 - .33*np.clip((-points[:, 2]-38)/10, 0, 1)
    # Limit each nearest-neighbour search to a short length of the animal.
    z = points[:, 2]
    band = np.floor(z / 4)
    for n in np.unique(band):
        dest = np.flatnonzero((band == n) & ~seeds)
        src = np.flatnonzero(seeds & (abs(z - (4*n+2)) <= 2 + radius[2]*reach.max()))
        if not len(src):
            continue
        delta = (points[dest, None] - points[src]) / radius
        dist2 = np.einsum("ijk,ijk->ij", delta, delta)
        nearest = dist2.argmin(axis=1)
        grown[dest] = dist2[np.arange(len(dest)), nearest] <= reach[dest]**2
        color[dest] = pattern[src[nearest], :3]
    return grown, color


def spots(points):
    """Scatter compact spots of varying sizes, leaving space between colonies."""
    rng = np.random.default_rng(1729)
    white = np.zeros(len(points), bool)
    free = np.full(len(points), np.inf)
    for i in rng.permutation(len(points))[:2400]:
        if free[i] < 2.1:
            continue
        # Offset centres within the cell so that small spheres do not
        # repeatedly select the same cross of five neighbouring cells.
        centre = points[i] + rng.uniform(-.45, .45, 3)
        radius = rng.uniform(.82, 1.68 if centre[2] < -38 else 2.35)
        if radius + 1.6 > free[i]:
            continue
        near = np.flatnonzero(abs(points[:, 2]-centre[2]) < radius + 4)
        dist = np.linalg.norm(points[near] - centre, axis=1)
        white[near] |= dist <= radius
        free[near] = np.minimum(free[near], dist - radius)
    return white


def markings(xyz, layers):
    # Average the 16 texel positions on each planar face to sample its cell centre.
    cells = N // GRID
    xyz = xyz.reshape(cells, GRID, cells, GRID, 3).mean(axis=(1, 3))
    valid = np.isfinite(xyz[...,0])
    pts = xyz[valid]
    x, y, z = pts.T
    sin, cos = np.sin, np.cos
    # Use the same continuous fields on all faces of the posed model.
    ripple = sin(.72*x+.33*y) + cos(.63*z-.25*x) + sin(.87*y+.46*z)
    edge = 1.6*sin(.35*y+.17*z) + 1.2*cos(.31*x-.4*z) + .64*ripple
    pie = np.zeros(len(x), bool)
    for cx, cy, cz, rx, ry, rz in [
        (-3,61,-55, 11,9,8), (3,49,-20, 19,19,12),
        (9,34,6, 10,13,10), (0,48,37, 13,14,14), (1,44,85, 8,10,9)
    ]:
        pie |= ((x-cx)/rx)**2 + ((y-cy)/ry)**2 + ((z-cz+edge)/rz)**2 < 1+.10*ripple
    white = spots(pts)
    split = x + .42*(y-np.clip(43-.35*z, 18, 60)) + 1.2*edge + 16*sin(.103*(z+51))
    grown, colors = grow_stripes(pts, layers["pattern"][::GRID, ::GRID][valid], ripple)
    stripes = np.zeros((*valid.shape, 3), np.uint8)
    stripes[valid] = colors
    # Both throat cubes use the same belly UVs. Keep this small ventral
    # area in one cell line and free from patches on both surfaces.
    throat = (abs(x)<3.2) & (y<51.2) & (z>-55) & (z<-38)
    white[throat] = False
    split[throat] = 1
    grown[throat] = False
    result = {}
    for name, region in zip(("piebaldism","vitiligo","abundism","chimerism"),
                            (pie,white,grown,split>0)):
        mask = np.zeros_like(valid)
        mask[valid] = region
        result[name] = expand(mask)
        check_grid(name, result[name])
    return result, expand(stripes)


def rgb(code):
    return np.array(list(bytes.fromhex(code)))


def tint(pixels, code, median):
    """LayerRecolour-style HSL shifts, with a shoulder at the gamut limits
    instead of clipping a whole run of light or dark source shades flat.
    """
    if code == "-":
        return pixels
    h, l, s = colorsys.rgb_to_hls(*(rgb(code)/255))
    hi, lo = pixels.max(1)/255, pixels.min(1)/255
    light = (hi+lo)/2
    sat = (hi-lo)/np.maximum(1e-6, 1-abs(2*light-1))
    mid_s, mid_l = median if median else (np.median(sat), np.median(light))
    delta = light - mid_l
    room = np.where(delta>0, 1-l, l)
    light = l + delta / np.sqrt(1 + (delta / np.maximum(room,1e-6))**2)
    sat = np.clip(s + sat-mid_s, 0, 1)
    weights = np.clip(abs((6*h+np.array([0,4,2]))%6-3)-1, 0, 1)
    chroma = (1-abs(2*light-1))*sat
    return np.rint(255*(light[:,None] + chroma[:,None]*(weights-.5))).astype(np.uint8)


def eye(pixels, code, second):
    # Preserve both 2x3 pupils, the lighter iris column and white catchlights.
    result = pixels.copy()
    iris = pixels[:,0] == 222
    shine = pixels[:,0] == 242
    for region, color in [(~second, code), (second, "8edbee")]:
        result[iris & region] = rgb(color)
        result[shine & region] = np.round(.68*rgb(color)+.32*255)
    if code in ("f34861","f48daf","ff692e"):
        result[pixels[:,0]==0] = rgb("55142b")
    return result


def read_layers():
    layers = {}
    for k in ORDER:
        src = np.array(Image.open(MALE / (k+".png")).convert("RGBA"))
        assert src.shape == (N,N,4)
        layers[k] = src
    return layers


def stack(layers, medians, name=None, zone=None, stripes=None):
    """The reference uses the source PNGs, including translucent pixels."""
    result = Image.new("RGBA", (N,N))
    if name:
        folder = OUT / name
        folder.mkdir(exist_ok=True)
        colors = COATS[name].split()
        assert len(colors) == len(ORDER)
    for index, key in enumerate(ORDER):
        layer = layers[key].copy()
        if name:
            # Belly and pattern have partial edge pixels. Nostrils are 50%.
            layer[...,3] = np.where(layer[...,3]>=128, 255, 0)
            solid = layer[...,3] > 0
            original = layer[solid,:3]
            code = colors[index]
            mid = medians.get(key)
            pixels = tint(original, code, mid)
            if index < 6 and zone is not None:
                inside = zone[solid]
                if name == "abundism":
                    pixels[inside] = stripes[solid & zone]
                else:
                    replacement = SECOND if name == "chimerism" else PALE
                    other = tint(original, replacement.split()[index], mid)
                    pixels[inside] = other[inside]
            if key == "eyes":
                second = zone[solid] if name=="chimerism" else np.zeros(len(original), bool)
                pixels = eye(original, code, second)
            layer[solid,:3] = pixels
            if index < 6 and zone is not None:
                check_grid(f"{name}/{key}", np.where(solid[...,None], layer, 0))
            Image.fromarray(layer).save(folder / (key+".png"), compress_level=3)
        else:
            layer[layer[...,3]<26,3] = 0
        tile = Image.fromarray(layer)
        result.alpha_composite(tile)
        if index < 6 and index != 0:  # DinoColourLayer submits tinted layers twice.
            result.alpha_composite(tile)
    if name:
        result.save(folder / "composite.png", compress_level=3)
    return np.asarray(result)


APPROVED = OUT / "_approved"
FIX5 = OUT / "_keep_fix5"
MAX16 = 65535

LMS = np.array([[.4122214708, .5363325363, .0514459929],
                [.2119034982, .6806995451, .1073969566],
                [.0883024619, .2817188376, .6299787005]])
LAB = np.array([[.2104542553, .7936177850, -.0040720468],
                [1.9779984951, -2.4285922050, .4505937099],
                [.0259040371, .7827717662, -.8086757660]])


TO_LMS = np.linalg.inv(LAB)
TO_RGB = np.linalg.inv(LMS)


def oklab(srgb):
    linear = np.where(srgb <= .04045, srgb/12.92, ((srgb+.055)/1.055)**2.4)
    return np.cbrt(linear @ LMS.T) @ LAB.T


def linear_rgb(lab):
    return ((lab @ TO_LMS.T)**3) @ TO_RGB.T


def chroma_hue(ab):
    a, b = ab
    return np.hypot(a,b), np.degrees(np.arctan2(b,a)) % 360


def median_lab(palette, counts):
    """Component-wise pixel median, without expanding the palette."""
    order = palette.argsort(axis=0)
    cumulative = counts[order].cumsum(axis=0)
    n = counts.sum()
    values = np.take_along_axis(palette, order, axis=0)
    return .5*(values[(cumulative > (n-1)//2).argmax(axis=0), np.arange(3)] +
               values[(cumulative > n//2).argmax(axis=0), np.arange(3)])


def gamut_shoulder(lab):
    """At a black or white RGB channel, move L to keep the requested a,b.
    For colours outside sRGB at *every* L, find the nearest feasible chroma
    on the same hue ray first. Never clip R, G or B independently.
    """
    def bounds(ab):
        # The upper bound is the first channel reaching 1 on the way to white.
        def edge(low, high, upper):
            for _ in range(25):
                mid = (low+high)/2
                rgb = linear_rgb(np.column_stack((mid, ab)))
                over = rgb.max(1) >= 1 if upper else rgb.min(1) >= 0
                low, high = np.where(over, low, mid), np.where(over, mid, high)
            return low if upper else high
        zero = np.zeros(len(ab))
        hi = edge(zero, np.ones(len(ab)), True)
        return edge(zero, hi, False), hi

    rgb = linear_rgb(lab)
    outside = ((rgb < -1e-10) | (rgb > 1+1e-10)).any(1)
    compressed = np.zeros(len(lab), bool)
    if not outside.any():
        return lab, outside, compressed
    moved = lab[outside].copy()
    ab = moved[:,1:]
    lo, hi = bounds(ab)
    impossible = hi-lo < 1e-6
    if impossible.any():
        compressed[outside] = impossible
        # A fixed-hue gamut cusp occurs where two channels reach 0 and 1.
        # Linear RGB is homogeneous of degree three in OKLab.
        edge = np.column_stack((np.ones(impossible.sum()), ab[impossible]))
        lower = np.zeros(len(edge))
        upper = np.ones(len(edge))
        for _ in range(32):
            mid = (lower+upper)/2
            edge[:,0] = mid
            below = linear_rgb(edge).min(1) < 0
            lower, upper = np.where(below, mid, lower), np.where(below, upper, mid)
        scale = np.cbrt(linear_rgb(edge).max(1))
        ab[impossible] *= (.99995/scale)[:,None]
        lo, hi = bounds(ab)
    # Bend the last fraction of a lightness step towards the channel limit.
    width = np.minimum(.001, (hi-lo)/3)
    for sign, bound in ((1, hi), (-1, lo)):
        d = sign*(moved[:,0]-bound) + width
        active = d > 0
        moved[active,0] = bound[active] - sign*width[active]**2/(width[active]+d[active])
    result = lab.copy()
    result[outside] = moved
    return result, outside, compressed


def save_texture(path, rgba):
    """Lossless 16-bit RGBA. Pillow's multichannel PNG writer reduces RGB
    to 8 bits, which can collapse a complete hue ramp in the pale coats.
    """
    def chunk(kind, payload):
        return (struct.pack(">I", len(payload)) + kind + payload +
                struct.pack(">I", zlib.crc32(kind + payload)))

    header = struct.pack(">IIBBBBB", N, N, 16, 6, 0, 0, 0)
    # Filter type 0 followed by the big-endian channel values of each row.
    rows = b"".join(b"\0"+row.tobytes() for row in rgba.astype(">u2"))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) +
                     chunk(b"IDAT", zlib.compress(rows, 3)) + chunk(b"IEND", b""))


def spread_change(before, after, counts):
    """Relative change in population standard deviation, weighted by texel count."""
    def sigma(x):
        mean = np.average(x, axis=0, weights=counts)
        return np.sqrt(np.average((x-mean)**2, axis=0, weights=counts))
    a, b = sigma(before), sigma(after)
    flat = a < 1e-12
    if np.any(flat & (b > 1e-12)):
        raise ValueError("Variation introduced in a constant channel")
    return np.divide(abs(b-a), a, out=np.zeros(3), where=~flat)


def measure_median(label, target, actual, counts, stats):
    centre = median_lab(actual, counts)
    dl = abs(centre[0]-target[0])
    dh = abs((chroma_hue(centre[1:])[1]-chroma_hue(target[1:])[1]+180)%360-180)
    if dl > .01 or dh > 3:
        raise ValueError(f"{label}: median L error {dl}, hue error {dh} degrees")
    stats["median"].append((dl,dh))


def translate(label, source, approved, inside, stats):
    # Unique pairs keep texel weights and distinguish donor colours even
    # where a single source colour occurs on both sides of a marking.
    pairs = np.column_stack((source, approved, inside))
    palette, inverse, counts = np.unique(pairs, axis=0, return_inverse=True, return_counts=True)
    original = oklab(palette[:,:3]/255.)
    reference = oklab(palette[:,3:6]/255.)
    patch = palette[:,6].astype(bool)
    target = median_lab(reference, counts)
    shifted = original.copy()
    regions = []
    for suffix, use in (("", ~patch), ("/mark", patch)):
        if not use.any():
            continue
        if suffix and label.startswith("abundism/"):
            # These texels are actual pattern donors, not tinted base texels.
            shifted[use] = reference[use]
            continue
        regions.append((label+suffix, use))
        shift = median_lab(reference[use], counts[use]) - median_lab(original[use], counts[use])
        shifted[use] += shift
    if label.startswith("chimerism/") and patch.any():
        # A mixture's median is not the median of its two centres. Apply
        # the residual to both sides equally, retaining their separation.
        shifted += target - median_lab(shifted, counts)

    mapped, edge, cusp = gamut_shoulder(shifted)
    linear = linear_rgb(mapped)
    if linear.min() < -1e-8 or linear.max() > 1+1e-8:
        raise ValueError(f"{label}: colour outside sRGB")
    srgb = np.where(linear <= .0031308, 12.92*linear,
                    1.055*np.maximum(linear, 0)**(1/2.4)-.055)
    encoded = np.rint(srgb*MAX16).astype(np.uint16)
    actual = oklab(encoded/MAX16)
    if np.max(abs(actual-mapped)) > .00003:
        raise ValueError(f"{label}: offset lost in PNG quantisation")
    measure_median(label, target, actual, counts, stats)
    for part, use in regions:
        # Test the entire ramp as well as the factor-one portion. Only L
        # can bend at a channel bound unless the hue reaches the sRGB cusp.
        whole = spread_change(original[use], actual[use], counts[use])
        change = whole.copy()
        for axis, shoulder in enumerate((edge, cusp, cusp)):
            if (use & shoulder).any():
                straight = use & ~shoulder
                if not straight.any():
                    raise ValueError(f"{part}: no straight segment")
                change[axis] = spread_change(original[straight], actual[straight], counts[straight])[axis]
        if change.max() > .10:
            raise ValueError(f"{part}: spread change {change}")
        stats["spread"].append(change)
        if whole.max() > .10:
            stats["shoulder"].append((part,whole))
    return encoded[inverse.ravel()]


def offset_stack(layers, name, zone, stripes, stats):
    folder = OUT/name
    folder.mkdir(exist_ok=True)
    result = np.zeros((N,N,4), np.uint16)
    for index,key in enumerate(ORDER):
        label = f"{name}/{key}"
        src = layers[key]
        approved = np.asarray(Image.open(APPROVED/name/(key+".png")).convert("RGBA"))
        solid = src[...,3] >= 128
        assert np.array_equal(approved[...,3], solid*255), label
        local = index < 6 and zone is not None
        layer = src.astype(np.uint16)*257
        layer[...,3] = solid*MAX16
        if key == "eyes":
            layer = approved.astype(np.uint16)*257
            eye_lab = oklab(approved[solid,:3]/255.)
            measure_median(label, np.median(eye_lab,axis=0), oklab(layer[solid,:3]/MAX16),
                           np.ones(len(eye_lab), int), stats)
        else:
            # Coat texels repeat 4x4. Sample each block once, then put the
            # translated palette back onto the same grid without filtering.
            step = GRID if index < 6 else 1
            if step == GRID:
                check_grid(label+"/original", np.where(solid[...,None], src, 0))
                check_grid(label+"/approved", np.where(solid[...,None], approved, 0))
            mask = solid[::step,::step]
            a = src[::step,::step][mask,:3]
            b = approved[::step,::step][mask,:3]
            inside = zone[::step,::step][mask] if local else np.zeros(len(a),bool)
            pixels = translate(label, a, b, inside, stats)
            if step == GRID:
                tile = layer[::GRID,::GRID].copy()
                tile[mask,:3] = pixels
                layer[solid] = expand(tile)[solid]
            else:
                layer[solid,:3] = pixels
        if local:
            check_grid(label, np.where(solid[...,None],layer,0))
            if name == "abundism":
                assert np.array_equal(layer[solid & zone,:3], stripes[solid & zone].astype(np.uint16)*257)
            elif name != "chimerism":
                assert np.array_equal(layer[solid & ~zone,:3], approved[solid & ~zone,:3].astype(np.uint16)*257)
        save_texture(folder/(key+".png"), layer)
        result[solid] = layer[solid]
    save_texture(folder/"composite.png", result)
    return (result >> 8).astype(np.uint8)


def unit(v):
    return v / np.linalg.norm(v)


def basis(direction):
    view = unit(np.array(direction))
    right = unit(np.cross([0,1,0],view))
    return np.array([right, np.cross(right,view), view])


def sky_visibility(xyz, solid):
    """Approximate soft occlusion at texel centres using orthographic depth
    maps of the same skin. Only the renders receive this lighting.
    """
    valid = solid & np.isfinite(xyz[...,0])
    pts = xyz[valid]
    light = np.zeros(len(pts), np.float32)
    count = 32
    for i in range(count):
        y = (i+.5)/count
        r = np.sqrt(1-y*y)
        frame = basis([r*np.sin(i*2.4), y, r*np.cos(i*2.4)]).astype(np.float32)
        u,v,d = np.einsum('ij,kj->ik',frame,pts)
        a,b = np.rint((u-u.min())*1.65).astype(int), np.rint((v-v.min())*1.65).astype(int)
        top = np.full((a.max()+1,b.max()+1), -np.inf, np.float32)
        np.maximum.at(top,(a,b),d)
        light += np.clip((top[a,b]-d-1.2)*.65,0,1)
    shade = np.ones((N,N),np.float32)
    shade[valid] = 1.06-.38*light/count
    return shade


# Flat entity lighting. The model faces -Z, with +Y up.
KEY_LIGHT = unit(np.array([.66, 1, -.53]))
FILL_LIGHT = unit(np.array([1, .45, .68]))


def face_light(normal):
    return .70 + .28*max(0, normal @ KEY_LIGHT) + .14*max(0, normal @ FILL_LIGHT)


BG = (171,184,191)
INK = (25,38,49)
PAPER = (240,244,244)
GOLD = (255,192,89)


def camera(faces, size, head, alpha, occlusion):
    """Cache nearest-neighbour UV and lighting at each visible screen sample."""
    W,H = size
    frame = basis((1,.09,-.29) if head else (1,.245,-.65))
    corners = np.array([p+i*r+j*t for _,p,r,t,_ in faces for i in (0,1) for j in (0,1)])
    points = corners @ frame.T
    if head:
        centre = frame @ [0,56,-54]
        scale = W/32
    else:
        centre = (points.max(0)+points.min(0))/2
        scale = min(.94*W/np.ptp(points[:,0]), .91*H/np.ptp(points[:,1]))
    def project(p):
        return (frame@p-centre)*scale + [W/2,H/2,0]
    zbuf = np.full((H,W), -np.inf)
    tex = np.full((H,W), -1, np.int32)
    shade = np.zeros((H,W), np.float32)
    for _,p,r,t,(u,v,w,h) in faces:
        normal = unit(np.cross(t,r))
        if frame[2]@normal <= 1e-7:
            continue
        a = project(p)
        b, c = frame@r*scale, frame@t*scale
        box = np.array([a,a+b,a+c,a+b+c])
        x,y = np.maximum(0,np.floor(box.min(0)[:2])).astype(int)
        X,Y = np.minimum([W,H],np.ceil(box.max(0)[:2])).astype(int)
        if X<=x or Y<=y:
            continue
        dx = np.arange(x,X)+.5-a[0]
        dy = np.arange(y,Y)[:,None]+.5-a[1]
        det = b[0]*c[1]-b[1]*c[0]
        i,j = (dx*c[1]-dy*c[0])/det, (dy*b[0]-dx*b[1])/det
        d = a[2]+i*b[2]+j*c[2]
        patch = np.s_[y:Y,x:X]
        hit = (i>=0)&(i<1)&(j>=0)&(j<1)&(d>zbuf[patch])
        row,col = np.nonzero(hit)
        U = np.floor(u+i[hit]*w).astype(int)
        V = np.floor(v+j[hit]*h).astype(int)
        opaque = alpha[V,U]
        at = (y+row[opaque],x+col[opaque])
        zbuf[at] = d[hit][opaque]
        tex[at] = V[opaque]*N+U[opaque]
        shade[at] = face_light(normal)
    draw = tex>=0
    samples = tex[draw]
    lighting = shade[draw,None]
    if occlusion is not None:
        lighting *= occlusion.ravel()[samples,None]
    bg = np.full((H,W,3),BG, np.uint8)
    if not head:
        # Ground contact centred under the posed feet.
        yy,xx = np.ogrid[:H,:W]
        shadow = np.zeros((H,W),np.float32)
        for key in ("footLeft","footRight"):
            foot = np.mean([p+.5*(r+t) for k,p,r,t,_ in faces if k==key],axis=0)
            for width,length,weight in [(9,16,.15),(4,8,.39)]:
                cx,cy,_ = project([foot[0],0,foot[2]])
                horizontal = (xx-cx)/scale
                deep = (yy-cy)/scale/frame[2,1]
                along = horizontal*frame[0,2]+deep*unit(frame[2,[0,2]])[1]
                across = horizontal*frame[0,0]+deep*unit(frame[2,[0,2]])[0]
                shadow += weight*np.exp(-((along/length)**2 + (across/width)**2))
        bg = (bg*(1-shadow[...,None])).astype(np.uint8)
    def render(texture):
        result = bg.copy()
        rgb_values = texture.reshape(-1,4)[samples,:3]
        result[draw] = np.clip(rgb_values*lighting+.5,0,255).astype(np.uint8)
        return Image.fromarray(result)
    return render, samples


def label(canvas, x, y, text, size, color):
    ImageDraw.Draw(canvas).text((x,y),text,font=ImageFont.load_default(size),fill=color,anchor="lm")


def sheet(size, title):
    w,h = size
    sheet = Image.new("RGB",(3*(w+8)+8,6*(h+68)+8),INK)
    label(sheet,44,h//2-46,"PROJECT NUBLAR    /    MALE",21,GOLD)
    label(sheet,42,h//2+9,"Tyrannosaurus rex",55,PAPER)
    label(sheet,44,h//2+68,title,28,BG)
    return sheet


def place(sheet, view, size, number, title, resampling):
    w,h = size
    row,col = divmod(number+1,3)
    x,y = 8+col*(w+8),8+row*(h+68)
    sheet.paste(view.resize(size, resampling),(x,y))
    label(sheet,x+16,y+h+31,f"{number:02}",22,GOLD)
    label(sheet,x+70,y+h+30,title,30,PAPER)


def compare(bodies, heads):
    """Use the original sheet tiles at native resolution for all three runs."""
    runs = []
    for path, title in ((APPROVED, "Approved"), (FIX5, "Fix5")):
        runs.append((title, Image.open(path/"sheet.png"), Image.open(path/"heads.png")))
    runs.append(("This run", bodies, heads))
    width, height = 1480, 1312
    board = Image.new("RGB", (2*width,8*height), INK)
    for number,name in enumerate(COATS,1):
        x,y = (number-1)%2*width, (number-1)//2*height
        label(board,x+24,y+37,f"{number:02}",26,GOLD)
        label(board,x+88,y+36,name.capitalize(),36,PAPER)
        row,col = divmod(number+1,3)
        for j,(title,body,head) in enumerate(runs):
            top = y+72+j*408
            label(board,x+24,top+200,title,26,GOLD if j==2 else PAPER)
            for sheet_image,w,left in ((body,760,x+160),(head,528,x+928)):
                u,v = 8+col*(w+8),8+row*468
                board.paste(sheet_image.crop((u,v,u+w,v+400)), (left,top))
    board.save(OUT/"compare.png")


def report(stats):
    dl,dh = np.max(stats["median"],axis=0)
    l,a,b = np.max(stats["spread"],axis=0)
    print(f"{len(stats['median'])} layers. Max median error L {dl:.7f}, hue {dh:.4f} degrees.")
    print(f"{len(stats['spread'])} ramps outside shoulder. Max spread changes L {l:.3%}, a {a:.3%}, b {b:.3%}.")
    print(f"Including the shoulder, {len(stats['shoulder'])} ramps exceed 10%:")
    for label_,(l,a,b) in stats["shoulder"]:
        print(f"  {label_}  L {l:.2%}, a {a:.2%}, b {b:.2%}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--markings-only", action="store_true")
    parser.add_argument("--mode", choices=("offsets","fix1"), default="offsets")
    args = parser.parse_args()
    offsets = args.mode == "offsets"
    resampling = Image.Resampling.NEAREST if offsets else Image.Resampling.BOX
    stats = {"median": [], "spread": [], "shoulder": []}
    layers = read_layers()
    medians = {v["layer"]: (v["median"]["saturation"]/100, v["median"]["lightness"]/100)
               for v in json.loads(SPECIES.read_bytes())["look"]["palettes"] if v["sex"]=="male"}
    faces = list(geometry())
    xyz = surface(faces)
    masks, stripes = markings(xyz,layers)
    reference = stack(layers,medians)
    alpha = reference[...,3]>=128
    occlusion = None if offsets else sky_visibility(xyz,alpha)
    wide, close = (760,400), (528,400)
    body, _ = camera(faces,(1520,800),False,alpha,occlusion)
    head, visible = camera(faces,(1056,800),True,alpha,occlusion)
    # The close-up needs the entire near eye, including its specular pixel.
    eyes = layers["eyes"][...,3] != 0
    assert np.intersect1d(visible,np.flatnonzero(eyes)).size == 25
    assert np.array_equal(masks["chimerism"][eyes],xyz[eyes,0]>0)
    bodies = sheet(wide,"Pigment studies    /    Full body")
    heads = sheet(close,"Pigment studies    /    Heads")
    for number,name in enumerate([None,*COATS]):
        title = name.capitalize() if name else "Unchanged male"
        rebuild = name and (not args.markings_only or name in masks)
        if rebuild and offsets:
            skin = offset_stack(layers, name, masks.get(name), stripes, stats)
        elif rebuild:
            skin = stack(layers, medians, name, masks.get(name), stripes)
        elif name:
            skin = np.asarray(Image.open(OUT/name/"composite.png").convert("RGBA"))
        else:
            skin = reference
        assert np.array_equal(alpha,skin[...,3]>=128)
        full, detail = body(skin), head(skin)
        place(bodies,full,wide,number,title,resampling)
        place(heads,detail,close,number,title,resampling)
        if rebuild:
            card = Image.new("RGB",(2584,904),INK)
            card.paste(full,(0,104))
            card.paste(detail,(1528,104))
            label(card,40,53,f"{number:02}",36,GOLD)
            label(card,125,52,title,53,PAPER)
            label(card,1570,53,"Tyrannosaurus rex    /    Male",33,PAPER)
            card.save(OUT/(name+".png"))
        if rebuild:
            print(f"{number:02}  {title}",flush=True)
    print("4 x 4 grid passed for all four masks and 24 coat layers.")
    bodies.save(OUT/"sheet.png")
    heads.save(OUT/"heads.png")
    if offsets:
        report(stats)
        compare(bodies, heads)


if __name__ == "__main__":
    main()
