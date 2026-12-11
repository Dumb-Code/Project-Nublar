"""The lead's palette sheet for F1.5 Task 8b (D572, D587): each species drawn from its shipped geo and layer
textures by code, unedited and with the natural rolls of SpeciesPalettesTest per sex (ten since round 2).

Run from the worktree root, after SpeciesPalettesTest wrote build/concept/f1.5/palette-rolls.json
(gradlew :common:test --tests "*SpeciesPalettesTest"):  python -I tools/palettes/palette_sheet.py .
Writes build/concept/f1.5/palette-sheet-<species>.png and build/concept/f1.5/palette-sheet.html (pictures embedded).

Recolour (D587, the look the lead picked, column 4 of palette-question.png): a texel of a rolled layer takes the
rolled hue; its saturation and lightness move by (roll - the layer's median), so it keeps its light and dark detail.
Each layer is recoloured from its own texture, roll and median only (composite and recolour below), so no layer's
shift reaches another layer's texels. Fixed layers and layers with no roll draw as shipped. Rest pose, orthographic
side view, two light directions. Each label names the tier of the palette that the layer rolled from.
"""
import base64
import io
import json
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))  # python -I leaves the script's folder off the path
import draft_palettes as drafter  # noqa: E402  (the UV mask and the palette weights)

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
ASSETS = ROOT / "common/src/main/resources/assets/projectnublar"
LAYERS_JAVA = ROOT / "common/src/main/java/net/dumbcode/projectnublar/client/CommonClientClass.java"
OUT = ROOT / "build/concept/f1.5"
ROLLS = json.loads((OUT / "palette-rolls.json").read_text(encoding="utf-8"))
SEXES = ("male", "female")
MIN_ALPHA = 0.1
TIER = {drafter.COMMON_WEIGHT: "common", drafter.UNCOMMON_WEIGHT: "uncommon", drafter.RARE_DARK_WEIGHT: "rare dark",
        drafter.RARE_LIGHT_WEIGHT: "rare light"}  # the palette tier by its weight


# ---------- the renderer's layer lists ----------
def layer_lists():
    """{species: {sex: [(name, tinted)]}} in draw order: list order, a .below(x) layer just before x."""
    source = LAYERS_JAVA.read_text(encoding="utf-8")
    puts = list(re.finditer(r"(MALE_)?LAYER_REGISTRY\.put\(EntityInit\.(\w+)\.get\(\)", source))
    lists = {}
    for i, put in enumerate(puts):
        end = puts[i + 1].start() if i + 1 < len(puts) else source.index("private static List<DinoLayer> withTriceratopsHorns")
        body = source[put.end():end]
        found = re.findall(r'new DinoLayer\("([^"]+)",\s*(-?\d+)[^)]*\)(?:\.below\("([^"]+)"\))?', body)
        order = [(name, basic != "-1") for name, basic, _ in found]
        for name, _, below in found:
            if below:
                entry = next(e for e in order if e[0] == name)
                order.remove(entry)
                order.insert(next(j for j, e in enumerate(order) if e[0] == below), entry)
        if "withTriceratopsHorns" in body[:200] or put.group(2) == "TRICERATOPS":
            order.append(("horn1", False))  # each animal draws one horn set; the sheet shows set 1, brown
        species = put.group(2).lower()
        for sex in (("male",) if put.group(1) else SEXES):
            lists.setdefault(species, {})[sex] = order
    return lists


# ---------- colour maths (numpy, 0-1, hue in degrees) ----------
def rgb2hsl(rgb):
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    mx, mn = rgb.max(-1), rgb.min(-1)
    l = (mx + mn) / 2
    d = mx - mn
    s = np.where(d == 0, 0, d / np.maximum(1e-9, 1 - np.abs(2 * l - 1)))
    dd = np.where(d == 0, 1, d)
    h = np.where(mx == r, ((g - b) / dd) % 6, np.where(mx == g, (b - r) / dd + 2, (r - g) / dd + 4))
    return np.where(d == 0, 0, h * 60), np.clip(s, 0, 1), l


def hsl2rgb(h, s, l):
    c = (1 - np.abs(2 * l - 1)) * s
    hp = (h % 360) / 60
    x = c * (1 - np.abs(hp % 2 - 1))
    z = np.zeros_like(h)
    k = np.floor(hp).astype(int) % 6
    r = np.choose(k, [c, x, z, z, x, c]); g = np.choose(k, [x, c, c, x, z, z]); b = np.choose(k, [z, z, x, c, c, x])
    m = l - c / 2
    return np.stack([r + m, g + m, b + m], -1)


def read(species, sex, name):
    path = ASSETS / f"textures/entity/{species}/{sex}/{name}.png"
    if not path.exists():
        return None
    im = np.asarray(Image.open(path).convert("RGBA")).astype(float) / 255
    a = im[..., 3].copy()
    a[a < MIN_ALPHA] = 0  # entityTranslucent discards alpha < 0.1
    return im[..., :3], a


def median_sl(species, sex, rgb, a):
    """The layer's median saturation and lightness, of the texels that draw (on a model face), as the drafter."""
    _, s, l = rgb2hsl(rgb[(a > 0) & drafter.uv_mask(species, sex, a.shape)])
    return float(np.median(s * 100)), float(np.median(l * 100))


def recolour(rgb, roll, med):
    """One layer's texels in the rolled colour: roll is [hue, saturation, lightness, palette weight]."""
    h, s, l = rgb2hsl(rgb)
    rh, rs, rl = roll[:3]
    s2 = np.clip(s + (rs - med[0]) / 100, 0, 1)
    l2 = np.clip(l + (rl - med[1]) / 100, 0, 1)
    return hsl2rgb(np.full_like(h, rh), s2, l2)


def composite(tex, order, roll, medians):
    """Base pass, then each visible layer in draw order; a tinted layer draws twice, as DinoColourLayer."""
    base_rgb, base_a = tex["base"]
    out = np.zeros_like(base_rgb)
    cut = base_a > 0
    out[cut] = (recolour(base_rgb, roll["base"], medians["base"]) if roll and "base" in roll else base_rgb)[cut]
    cover = cut.astype(float)
    for name, tinted in order:
        if name not in tex:
            continue
        rgb, a = tex[name]
        a3 = a[..., None]
        cover = np.maximum(cover, (a > 0).astype(float))
        colour = recolour(rgb, roll[name], medians[name]) if roll and tinted and name in roll else rgb
        for _ in range(2 if tinted else 1):
            out = out * (1 - a3) + colour * a3
    return np.concatenate([out, cover[..., None]], -1)


# ---------- geometry (after the plan session's palette_question.py) ----------
def rot_matrix(deg):
    x, y, z = np.radians(deg)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def affine(r, t):
    m = np.eye(4); m[:3, :3] = r; m[:3, 3] = t
    return m


def cube_faces(cu):
    ox, oy, oz = cu["origin"]; sx, sy, sz = cu["size"]; inf = cu.get("inflate", 0)
    x0, x1 = -(ox + sx) - inf, -ox + inf
    y0, y1 = oy - inf, oy + sy + inf
    z0, z1 = oz - inf, oz + sz + inf
    per_face = cu["uv"] if isinstance(cu["uv"], dict) else None
    u, v = (0, 0) if per_face else cu["uv"]
    rects = {"east": (u, v + sz, sz, sy), "north": (u + sz, v + sz, sx, sy), "west": (u + sz + sx, v + sz, sz, sy),
             "south": (u + 2 * sz + sx, v + sz, sx, sy), "up": (u + sz + sx, v + sz, -sx, -sz),
             "down": (u + sz + 2 * sx, v, -sx, sz)}
    if per_face:
        rects = {}
        for name, face in per_face.items():
            (fu, fv), (fw, fh) = face["uv"], face["uv_size"]
            rects[name] = (fu + fw, fv + fh, -fw, -fh) if name in ("up", "down") else (fu, fv, fw, fh)
    elif cu.get("mirror"):
        rects = {k: (a + w, b, -w, h) for k, (a, b, w, h) in rects.items()}
        rects["east"], rects["west"] = rects["west"], rects["east"]
    geom = {"north": ((x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)), "south": ((x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)),
            "east": ((x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)), "west": ((x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)),
            "up": ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)), "down": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1))}
    corners = [np.array([x, y, z]) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
    faces = [(np.array(geom[f][0], float), np.array(geom[f][1], float), np.array(geom[f][2], float), rects[f])
             for f in geom if f in rects]
    if cu.get("rotation"):
        px, py, pz = cu.get("pivot", [0, 0, 0]); piv = np.array([-px, py, pz], float)
        rx, ry, rz = cu["rotation"]; r = rot_matrix([-rx, -ry, rz])
        faces = [(r @ (tl - piv) + piv, r @ re, r @ de, rect) for tl, re, de, rect in faces]
        corners = [r @ (c - piv) + piv for c in corners]
    return faces, corners


TW, TH, SS = 300, 150, 3
PITCH = math.radians(12)
CAM = np.array([math.cos(PITCH), math.sin(PITCH), 0.0])
RIGHT = np.cross(-CAM, [0, 1, 0]); RIGHT /= np.linalg.norm(RIGHT)
UP = np.cross(RIGHT, -CAM)
L0 = np.array([0.2, 1.0, -0.7]) / np.linalg.norm([0.2, 1.0, -0.7])
L1 = np.array([-0.2, 1.0, 0.7]) / np.linalg.norm([-0.2, 1.0, 0.7])
BG = np.array([0.93, 0.93, 0.91])


def uv_map(geo_name, sex, cover_tex):
    geo = json.loads((ASSETS / f"geckolib/models/entity/{geo_name}.geo.json").read_text())["minecraft:geometry"][0]
    bones = geo["bones"]; by = {b["name"]: b for b in bones}
    hidden = drafter.descendants(bones, drafter.HIDDEN_BONE[sex])
    ts = cover_tex.shape[1] / geo["description"]["texture_width"]
    mats = {}

    def get(n):
        if n in mats:
            return mats[n]
        b = by[n]
        piv = np.array(b.get("pivot", [0, 0, 0]), float) * [-1, 1, 1]
        rest = np.array(b.get("rotation", [0, 0, 0]), float)
        local = affine(np.eye(3), piv) @ affine(rot_matrix([-rest[0], -rest[1], rest[2]]), [0, 0, 0]) @ affine(np.eye(3), -piv)
        p = b.get("parent")
        mats[n] = (get(p) if p in by else np.eye(4)) @ local
        return mats[n]

    cubes = [(b["name"], *cube_faces(cu)) for b in bones if b["name"] not in hidden for cu in b.get("cubes", [])]
    pts = np.array([(get(n) @ np.append(c, 1))[:3] for n, _, cs in cubes for c in cs])
    sx, sy = pts @ RIGHT, -(pts @ UP)
    W, H = TW * SS, TH * SS
    sc = min(0.94 * W / (sx.max() - sx.min()), 0.92 * H / (sy.max() - sy.min()))
    org = np.array([W / 2 - sc * (sx.max() + sx.min()) / 2, H / 2 - sc * (sy.max() + sy.min()) / 2])
    U = np.zeros((H, W), int); V = np.zeros((H, W), int); SH = np.zeros((H, W)); Z = np.full((H, W), -1e9)
    for n, faces, _ in cubes:
        m = get(n); r3 = m[:3, :3]
        for tl, re, de, (u, v, w, h) in faces:
            rew, dew = r3 @ re, r3 @ de
            nrm = np.cross(dew, rew); nn = np.linalg.norm(nrm)
            if nn < 1e-9 or nrm @ CAM <= 0:
                continue
            nrm /= nn
            shade = min(1.0, 0.4 + 0.6 * (max(0, nrm @ L0) + max(0, nrm @ L1)))
            tlw = (m @ np.append(tl, 1))[:3]
            s0 = org + sc * np.array([tlw @ RIGHT, -(tlw @ UP)])
            e1 = sc * np.array([rew @ RIGHT, -(rew @ UP)]); e2 = sc * np.array([dew @ RIGHT, -(dew @ UP)])
            det = e1[0] * e2[1] - e1[1] * e2[0]; l1, l2 = np.linalg.norm(e1), np.linalg.norm(e2)
            if abs(det) < 1e-3 or l1 < 0.75 or l2 < 0.75:
                continue
            q = np.array([s0, s0 + e1, s0 + e1 + e2, s0 + e2])
            x0, y0 = np.maximum(np.floor(q.min(0)).astype(int), 0)
            x1, y1 = np.minimum(np.ceil(q.max(0)).astype(int) + 1, [W, H])
            if x1 <= x0 or y1 <= y0:
                continue
            py, px = np.mgrid[y0:y1, x0:x1].astype(float)
            dx, dy = px + 0.5 - s0[0], py + 0.5 - s0[1]
            s = (dx * e2[1] - dy * e2[0]) / det; t = (dy * e1[0] - dx * e1[1]) / det
            es, et = min(0.5 / l1, 0.05), min(0.5 / l2, 0.05)
            inside = (s >= -es) & (s <= 1 + es) & (t >= -et) & (t <= 1 + et)
            if not inside.any():
                continue
            s, t = np.clip(s, 0, 0.9999), np.clip(t, 0, 0.9999)
            depth = tlw @ CAM + s * (rew @ CAM) + t * (dew @ CAM)
            lo_u, hi_u = sorted((u * ts, (u + w) * ts)); lo_v, hi_v = sorted((v * ts, (v + h) * ts))
            uu = np.clip(np.floor((u + s * w) * ts).astype(int), int(lo_u), max(int(lo_u), math.ceil(hi_u) - 1)).clip(0, cover_tex.shape[1] - 1)
            vv = np.clip(np.floor((v + t * h) * ts).astype(int), int(lo_v), max(int(lo_v), math.ceil(hi_v) - 1)).clip(0, cover_tex.shape[0] - 1)
            zb = Z[y0:y1, x0:x1]
            ok = inside & (cover_tex[vv, uu] > 0) & (depth > zb)
            zb[ok] = depth[ok]
            U[y0:y1, x0:x1][ok] = uu[ok]; V[y0:y1, x0:x1][ok] = vv[ok]; SH[y0:y1, x0:x1][ok] = shade
    return U, V, SH, Z > -1e9


def render(tex, umap):
    U, V, SH, hit = umap
    img = np.where(hit[..., None], tex[V, U, :3] * SH[..., None], BG)
    return Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).resize((TW, TH), Image.LANCZOS)


# ---------- page ----------
FONT = ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 12)
BOLD = ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf", 14)
BIG = ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf", 18)


def labels(roll):
    if roll is None:
        return ["as shipped (no colour)"]
    return [f"{n} H{h} S{s} L{l} {TIER.get(w, f'weight {w}')}" for n, (h, s, l, w) in roll.items()]


def all_common(rolls):
    """How many rolls have every layer from a common palette."""
    return sum(all(w == drafter.COMMON_WEIGHT for *_, w in roll.values()) for roll in rolls)


def species_sheet(species, orders):
    gap, left = 10, 90
    cells = []
    for sex in SEXES:
        if sex not in orders:
            continue
        order = [(n, t) for n, t in orders[sex] if n != "eyelids"]  # eyelids show only while resting
        tex = {n: t for n, t in ((n, read(species, sex, n)) for n, _ in [("base", True)] + order) if t is not None}
        medians = {n: median_sl(species, sex, *tex[n]) for n, tinted in [("base", True)] + order if tinted and n in tex}
        geo = f"{species}_male" if sex == "male" and (ASSETS / f"geckolib/models/entity/{species}_male.geo.json").exists() else species
        plain = composite(tex, order, None, medians)
        umap = uv_map(geo, sex, plain[..., 3])
        row = [(None, render(plain, umap))]
        for roll in ROLLS[species][sex]:
            row.append((roll, render(composite(tex, order, roll, medians), umap)))
        cells.append((sex, row))
    label_lines = max(len(labels(r)) for _, row in cells for r, _ in row)
    cell_h = TH + 6 + 14 * label_lines + 12
    count = len(cells[0][1]) - 1
    width = left + (count + 1) * (TW + gap)
    page = Image.new("RGB", (width, 40 + 22 + len(cells) * cell_h + 30), "white")
    d = ImageDraw.Draw(page)
    d.text((10, 8), f"{species}: unedited, then {count} natural rolls per sex (CloneRoll.rollNatural, seeded), "
           "recolour as D587", font=BIG, fill="black")
    for c, title in enumerate(["Unedited"] + [f"Roll {i}" for i in range(1, count + 1)]):
        d.text((left + c * (TW + gap), 40), title, font=BOLD, fill="black")
    for r, (sex, row) in enumerate(cells):
        y = 62 + r * cell_h
        d.text((10, y + TH // 2 - 8), sex.capitalize(), font=BOLD, fill="black")
        for c, (roll, picture) in enumerate(row):
            x = left + c * (TW + gap)
            page.paste(picture, (x, y))
            d.multiline_text((x + 2, y + TH + 4), "\n".join(labels(roll)), font=FONT, fill=(30, 30, 30), spacing=2)
    shares = ", ".join(f"{sex} {all_common(ROLLS[species][sex])} of {len(ROLLS[species][sex])}" for sex, _ in cells)
    d.text((10, 62 + len(cells) * cell_h + 4), f"Rolls whose every layer is common: {shares}", font=BOLD, fill="black")
    return page


def main():
    orders = layer_lists()
    parts = []
    for species in ROLLS:
        page = species_sheet(species, orders[species])
        path = OUT / f"palette-sheet-{species}.png"
        page.save(path)
        buffer = io.BytesIO(); page.save(buffer, "PNG")
        parts.append(f"<h2>{species}</h2><img alt='{species}' src='data:image/png;base64,"
                     f"{base64.b64encode(buffer.getvalue()).decode()}'>")
        print(path, page.size)
    html = ("<!doctype html><meta charset='utf-8'><title>F1.5 natural palettes</title>"
            "<style>body{font-family:Arial;margin:16px}img{max-width:100%;border:1px solid #ccc}</style>"
            "<h1>F1.5 Task 8b: natural colour palettes (D572, D587)</h1>"
            "<p>Real geo and layer textures, rest pose, side view, drawn by code. Labels: the rolled HSL of each "
            f"colour layer and the tier of the palette it rolled from (common {2 * drafter.COMMON_WEIGHT}, uncommon "
            f"{2 * drafter.UNCOMMON_WEIGHT}, rare dark {drafter.RARE_DARK_WEIGHT}, rare light {drafter.RARE_LIGHT_WEIGHT}"
            f" of 100; a common roll stays within {drafter.COMMON_SHARE} of the way from the median to the limits in hue, saturation and"
            " lightness). Each layer rolls on its own. Recolour: the layer takes the rolled hue; saturation and "
            "lightness move by the roll minus the layer's own median. Under each species: how many rolls have every "
            "layer common.</p>" + "".join(parts))
    (OUT / "palette-sheet.html").write_text(html, encoding="utf-8")
    print(OUT / "palette-sheet.html")


main()
