"""F1.4b Task 18 (D550): flat 16 x 16 item sprite candidates for the Processor Tanks item, drawn by code.

    python tools/concept-render/f14b_part_sprites.py [--rev HEAD] [--out build/f1.4b/task18]
        [--jar ~/.gradle/caches/fabric-loom/26.2/minecraft-client.jar] [--baseline <client screenshots folder>]

The lead (D550, 2026-12-10): "I meant the tanks". Only the Tanks item gets a flat sprite; Base, Body and Lid keep their
3D model icons and stand beside it in the inventory-row picture for comparison.

Design base: the vanilla 26.2 item sprites lantern.png and potion.png (a small vessel with a fitting on top, 1 px
outline, light from the top left) and the Tanks' own model and texture.

How each sprite is made, all from the real files (rasteriser of f14b_look_candidates.py, 8 x 8 samples per pixel):
1. The item model (models/item/processor_tanks.json, texture textures/block/processor.png) is drawn straight from the
   front at 2 sprite px per model px, so each texel of the tank and hose faces is one sprite pixel. The model has its
   two tanks 14 px apart (one each side of the machine); the sprite stands them 1 model px apart (TANK_SHIFT), and
   the drawing is 10 x 12 px, 12 x 14 px with its outline at (2, 1) (style guide 6).
2. Reduction to 16 x 16: a pixel is filled when half of its samples hit a tank; it takes the most common sample
   colour, snapped to the texture's own tank colours (BLUE, GREY; MERGE folds two greys so the sprite has 9 colours).
3. Pixel rules: both tanks lit from the left; the tank blues one step lighter (LIGHTER), so the 2 darkest blues are
   free for the tanks' outline.
4. The hose: a 1 px strand (its pixels found by drawing its texels in MARK) in its texture greys. The two candidates
   differ here only: A ("spouts") keeps one short spout on each tank, as the model has one hose per tank; B ("arch")
   keeps the two hoses joined into one arch over both tanks, as they meet when the tanks stand side by side.
5. Outline: the shape grows by 1 px, lighter above and left, darker below and right: beside a tank the 2 darkest
   blues, beside cap and hose the texture's two dark slates. Never the darkest colour beside the lightest.

A 3/4 view was tried (the block-item turn and 10 other angles and spacings): at 16 px the caps and the hose run into one grey patch
and the foot band breaks up, so it fails style guide 5 and 13 and is not a candidate.

The lead picked A (D550). It is in the mod, pixel for pixel, as common/src/main/resources/assets/projectnublar/textures/
item/processor_tanks.png; ProcessorItemFilesTest holds its pixels.

Output (not committed): <out>/sprites/processor_tanks_<a_spouts|b_arch>.png, the check-sheet references (<out>/refs:
today's icon cut from baseline screenshot 0203, the vanilla sprites), the inventory-row pictures
<out>/inventory_row.png (GUI scale 1 to 4) and inventory_row_enlarged.png, and the measured facts <out>/facts.json.
"""
import argparse, importlib.util, io, json, math
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("f14b_look_candidates", HERE / "f14b_look_candidates.py")
lc = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(lc)

ROOT = lc.ROOT
SS = 8                  # samples per sprite pixel, each way
PARTS = lc.PARTS        # Base, Body, Lid, Tanks: today's icons in the inventory row
TANKS = "processor_tanks"
VANILLA_BASE = ("lantern", "potion")   # the nearest vanilla 26.2 item sprites: a small metal vessel with a top fitting
# the sprite px per model px: 2 = the texture's own texels, 1:1
SCALE = 2.0
# model px the right tank (x 14 to 16, hose 12.75 to 15.75) moves left, so the tanks stand 1 model px apart
TANK_SHIFT = -11.0
CANDIDATES = ("a_spouts", "b_arch")

# The palette: colours of textures/block/processor.png (each one is checked to be in the file).
# Blue (style guide 3 and 4): the tank's 4 texture steps plus HIGHLIGHT, a lighter blue of the same file: a ramp of 5.
# The fill is drawn one step lighter than the texture (LIGHTER), so the 2 darkest blues are free for the outline:
# above and left of a tank the lighter of them, below and right the darkest. Grey: band, cap and hose, 2 steps,
# outlined in the texture's two dark slates (the lighter above and left).
HIGHLIGHT = "#3780c5"
BLUE = ["#2175b6", "#1c5bab", "#184c9d", "#143e8f"]
LIGHTER = {"#2175b6": HIGHLIGHT, "#1c5bab": "#2175b6", "#184c9d": "#1c5bab", "#143e8f": "#184c9d"}
GREY = ["#b6c9d4", "#899ea7"]
MERGE = {"#9eb0c1": "#899ea7", "#768895": "#899ea7", "#647281": "#899ea7"}   # tank greys folded: 9 colours in all
SLATE_LIGHT, SLATE = "#363b43", "#202834"   # the texture's dark slates: around the grey cap and hose
BLUE_EDGE_LIGHT, BLUE_EDGE_DARK = BLUE[2], BLUE[3]
MARK = np.array([255., 0., 255.])   # hose texels in the hose-finding pass
HOSE = GREY[1]         # hose pixels the full render does not show (hidden by a tank edge)
SHADED = .5             # face light marker for faces that turn to the right (one ramp step darker, light from the left)


def lum(c):
    c = np.asarray(c, float)
    return c[..., 0] * .299 + c[..., 1] * .587 + c[..., 2] * .114


def rgb_of(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)])


def check_palette(files):
    tex = files.texture("projectnublar:block/processor")
    have = {tuple(int(v) for v in p[:3]) for p in tex.reshape(-1, 4) if p[3] > 25}
    missing = [h for h in [HIGHLIGHT] + BLUE + GREY + list(MERGE) + [SLATE_LIGHT, SLATE] if tuple(rgb_of(h)) not in have]
    if missing:
        raise SystemExit(f"colours not in processor.png: {missing}")


# ---------------------------------------------------------------- draw
def part_model(files, part):
    m = files.model(None, f"{lc.RES}/models/item/{part}.json")
    els = []
    for e in m["elements"]:
        if e["from"][0] >= 12:
            e = {**e, "from": [e["from"][0] + TANK_SHIFT, *e["from"][1:]], "to": [e["to"][0] + TANK_SHIFT, *e["to"][1:]]}
        els.append(e)
    return {**m, "elements": els}


def face_light(n, name):
    """Full texture colour on faces toward the viewer, the top and the left; a marker on faces that turn right."""
    return SHADED if n[0] > .3 else 1.0


def is_hose(e):
    return e["to"][2] - e["from"][2] < .1          # the hoses are flat planes (0.0125 px thick)


def render(files, model, hose="draw"):
    """Samples (16 SS x 16 SS RGB, hit mask) of the model in the view, centred on whole sprite pixels; the fit always
    takes the whole model. hose: "draw"; "skip" (tanks only); "mark" (hose texels in MARK, so its pixels can be found)."""
    R = lc.rot_axis("y", 180)            # straight from the front (the hose texels face north)
    k = SCALE
    qs0, drawn = [], []
    for e in model["elements"]:
        for q in lc.quads(files, {**model, "elements": [e]}):
            qs0.append(q)
            if hose == "skip" and is_hose(e):
                continue
            if hose == "mark" and is_hose(e):
                tex = q[3].copy()
                tex[..., :3] = MARK
                q = (*q[:3], tex, *q[4:])
            drawn.append(q)
    pts = np.array([c for p, du, dv, *_ in qs0 for c in (p, p + du, p + dv, p + du + dv)])
    xy = (R @ (pts - 8).T).T[:, :2]
    lo, hi = xy.min(0), xy.max(0)
    mid = (lo + hi) / 2
    w, h = (hi - lo) * k
    left, top = math.floor(8 - w / 2 + .5), math.floor(8 - h / 2 + .5)   # the box's left and top on a pixel border
    shift = np.array([left + w / 2 - 8, 8 - top - h / 2, 0])          # sprite px from the cell middle, y up
    qs = [((R @ (p - 8) - np.r_[mid, 0]) * k + shift, R @ du * k, R @ dv * k, tex, uv, name, wrap)
          for p, du, dv, tex, uv, name, wrap in drawn]
    o, d = lc.orthographic((0, 0, 0), (1, 0, 0), (0, 1, 0), SS, (16 * SS, 16 * SS))
    return lc.raster(qs, o, d, (lambda n, name: 1.0) if hose == "mark" else face_light)


def hose_mask(files, model):
    """Sprite pixels where at least a quarter of the samples show the hose (a 1-texel line must not break up)."""
    rgb, hit = render(files, model, hose="mark")
    on = hit & (np.abs(rgb - MARK).sum(2) < 1)
    return on.reshape(16, SS, 16, SS).mean((1, 3)) >= .25


def reduce(rgb, hit):
    """16 x 16: filled where half the samples hit; colour = the most common sample colour of the pixel."""
    col = np.zeros((16, 16, 3), int)
    fill = np.zeros((16, 16), bool)
    q = np.round(rgb).astype(int)
    for y in range(16):
        for x in range(16):
            h = hit[y * SS:(y + 1) * SS, x * SS:(x + 1) * SS]
            if h.mean() < .5:
                continue
            vals, counts = np.unique(q[y * SS:(y + 1) * SS, x * SS:(x + 1) * SS][h], axis=0, return_counts=True)
            col[y, x], fill[y, x] = vals[counts.argmax()], True
    return col, fill


def snap(col, fill):
    """Each pixel to its texture colour (a marked pixel: one ramp step darker), then MERGE; returns hex names."""
    known = BLUE + GREY + list(MERGE)
    table = np.array([rgb_of(h) for h in known])
    out = np.full((16, 16), "", object)
    for y, x in zip(*np.nonzero(fill)):
        c = col[y, x]
        lit = ((table - c) ** 2).sum(1).min()
        dim = ((table * SHADED - c) ** 2).sum(1).min()
        name = known[int(((table - c) ** 2).sum(1).argmin() if lit <= dim else ((table * SHADED - c) ** 2).sum(1).argmin())]
        name = MERGE.get(name, name)
        if dim < lit:
            ramp = BLUE if name in BLUE else GREY
            name = ramp[min(len(ramp) - 1, ramp.index(name) + 1)]
        out[y, x] = name
    return out


def tank_pixel(names, y, x):
    """A pixel of a tank's side: blue, or the grey foot band (blue directly above and below it)."""
    blue = set(BLUE) | {HIGHLIGHT}
    if names[y, x] in blue:
        return True
    return 0 < y < 15 and names[y - 1, x] in blue and names[y + 1, x] in blue


def outline(names):
    """Grow the shape by 1 px (4-neighbours). Above or left of the shape the lighter edge colour, below or right of it
    the darker one (the darker wins where both hold). Beside a tank: the 2 darkest blues; beside cap and hose: the
    2 slates. Between the two tanks: the left tank's darker edge, then the right tank's lighter edge."""
    fill = names != ""
    out = names.copy()
    for y in range(16):
        for x in range(16):
            if fill[y, x]:
                continue
            lit = [q for q in ((y + 1, x), (y, x + 1)) if q[0] < 16 and q[1] < 16 and fill[q]]
            dark = [q for q in ((y - 1, x), (y, x - 1)) if q[0] >= 0 and q[1] >= 0 and fill[q]]
            if dark:
                out[y, x] = BLUE_EDGE_DARK if all(tank_pixel(names, *q) for q in dark) else SLATE
            elif lit:
                out[y, x] = BLUE_EDGE_LIGHT if all(tank_pixel(names, *q) for q in lit) else SLATE_LIGHT
    # never the darkest colour beside the lightest (style guide 3)
    for y, x in zip(*np.nonzero(out == SLATE)):
        if any(0 <= y + dy < 16 and 0 <= x + dx < 16 and names[y + dy, x + dx] == GREY[0]
               for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0))):
            out[y, x] = SLATE_LIGHT
    return out


# ---------------------------------------------------------------- per-sprite pixel rules (after a look at the drafts)
def same_light_both_tanks(names):
    """Front view: the model's two tanks are mirror images, each lit on its outer side. The right tank takes the left
    tank's pixels, so both are lit from the left (style guide 5)."""
    cols = [x for x in range(16) if any(n in BLUE for n in names[:, x])]
    runs, start = [], cols[0]
    for a, b in zip(cols, cols[1:] + [None]):
        if b != a + 1:
            runs.append((start, a)); start = b
    if len(runs) == 2 and runs[0][1] - runs[0][0] == runs[1][1] - runs[1][0]:
        (a0, a1), (b0, _) = runs
        rows = [y for y in range(16) if any(n in BLUE for n in names[y, a0:a1 + 1])]
        top, bottom = rows[0] - 1, rows[-1]            # the grey cap row above the blue is part of the tank face
        names[top:bottom + 1, b0:b0 + a1 - a0 + 1] = names[top:bottom + 1, a0:a1 + 1]
    return names


def thin_hose_legs(hose):
    """Front view: the two hoses overlap on the left leg and make it 2 px wide. Below the top row of the hose, a hose
    pixel with a hose pixel on its left goes, so each leg is 1 px wide, as the hose texture is."""
    top = np.nonzero(hose.any(1))[0][0]
    out = hose.copy()
    for y in range(top + 1, 16):
        for x in range(1, 16):
            if hose[y, x] and hose[y, x - 1]:
                out[y, x] = False
    return out


def short_spouts(hose):
    """Candidate A: the bar of the joined hoses goes, but for 1 px beside each leg, so each tank keeps a short spout."""
    top = np.nonzero(hose.any(1))[0][0]
    legs = [x for x in range(16) if hose[top + 1:, x].any()]
    out = hose.copy()
    for x in range(16):
        if hose[top, x] and min(abs(x - leg) for leg in legs) > 1:
            out[top, x] = False
    return out


HOSE_RULES = {"a_spouts": (thin_hose_legs, short_spouts), "b_arch": (thin_hose_legs,)}


def make(files, cand):
    model = part_model(files, TANKS)
    rgb, hit = render(files, model, hose="skip")
    col, fill = reduce(rgb, hit)
    names = same_light_both_tanks(snap(col, fill))
    names = np.vectorize(lambda n: LIGHTER.get(n, n), otypes=[object])(names)   # fill one step lighter
    # the hose: a 1 px strand in its texture grey (its texels fold into HOSE), outlined with the tanks
    hose = hose_mask(files, model) & ~fill
    for rule in HOSE_RULES[cand]:
        hose = rule(hose)
    full = snap(*reduce(*render(files, model)))      # the hose's own texel colours where it shows
    names[hose] = np.where(np.isin(full[hose], GREY), full[hose], HOSE)
    names = outline(names)
    sprite = np.zeros((16, 16, 4), np.uint8)
    for y, x in zip(*np.nonzero(names != "")):
        sprite[y, x] = [*rgb_of(names[y, x]), 255]
    return sprite


# ---------------------------------------------------------------- style-guide facts
def measure(sprite):
    a = sprite[..., 3]
    op = a == 255
    rgb = sprite[..., :3].astype(int)
    cols = {tuple(c) for c in rgb[op]}
    ys, xs = np.nonzero(op)
    edge = op & ~np.pad(op, 1)[1:-1, 1:-1] | op & (
        ~np.pad(op, 1)[:-2, 1:-1] | ~np.pad(op, 1)[2:, 1:-1] | ~np.pad(op, 1)[1:-1, :-2] | ~np.pad(op, 1)[1:-1, 2:])
    L = lum(rgb)
    sorted_l = sorted(lum(np.array(list(cols))))
    darkest2 = sorted_l[1] if len(sorted_l) > 1 else sorted_l[0]
    tl = edge & (~np.pad(op, 1)[:-2, 1:-1] | ~np.pad(op, 1)[1:-1, :-2])      # edge pixel with an empty pixel above or left
    br = edge & (~np.pad(op, 1)[2:, 1:-1] | ~np.pad(op, 1)[1:-1, 2:])
    inner = op & ~edge
    cy, cx = ys.mean(), xs.mean()
    yy, xx = np.mgrid[:16, :16]
    tl_half = inner & ((yy - cy) + (xx - cx) < 0)
    br_half = inner & ((yy - cy) + (xx - cx) > 0)
    cheq = sum(1 for y in range(15) for x in range(15) if op[y:y + 2, x:x + 2].all()
               and (rgb[y, x] == rgb[y + 1, x + 1]).all() and (rgb[y + 1, x] == rgb[y, x + 1]).all()
               and not (rgb[y, x] == rgb[y + 1, x]).all())
    windows = sum(1 for y in range(15) for x in range(15) if op[y:y + 2, x:x + 2].all()) or 1
    lone = 0
    for y, x in zip(ys, xs):
        nb = [(y + dy, x + dx) for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)) if 0 <= y + dy < 16 and 0 <= x + dx < 16]
        lone += not any(op[p] and (rgb[p] == rgb[y, x]).all() for p in nb)
    # largest area of one colour (4-connected)
    seen, biggest = np.zeros_like(op), 0
    for y, x in zip(ys, xs):
        if seen[y, x]:
            continue
        stack, n = [(y, x)], 0
        seen[y, x] = True
        while stack:
            p = stack.pop(); n += 1
            for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                q = (p[0] + dy, p[1] + dx)
                if 0 <= q[0] < 16 and 0 <= q[1] < 16 and op[q] and not seen[q] and (rgb[q] == rgb[p]).all():
                    seen[q] = True; stack.append(q)
        biggest = max(biggest, n)
    lo_c, hi_c = min(cols, key=lambda c: lum(c)), max(cols, key=lambda c: lum(c))
    touch = sum(1 for y, x in zip(ys, xs) if tuple(rgb[y, x]) == lo_c for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0))
                if 0 <= y + dy < 16 and 0 <= x + dx < 16 and op[y + dy, x + dx] and tuple(rgb[y + dy, x + dx]) == hi_c)
    return {
        "size": f"{sprite.shape[1]}x{sprite.shape[0]}",
        "hard_alpha": bool(np.isin(a, (0, 255)).all()),
        "opaque_colours": len(cols),
        "bbox_xywh": [int(xs.min()), int(ys.min()), int(xs.max() - xs.min() + 1), int(ys.max() - ys.min() + 1)],
        "margins_lrtb": [int(xs.min()), int(15 - xs.max()), int(ys.min()), int(15 - ys.max())],
        "fill_share": round(float(op.mean()), 2),
        "edge_pixels_in_two_darkest_percent": round(100 * float((edge & (L <= darkest2 + .01)).sum()) / max(1, edge.sum())),
        "edge_luma_top_left": round(float(L[tl].mean()), 1), "edge_luma_bottom_right": round(float(L[br].mean()), 1),
        "inner_luma_top_left_half": round(float(L[tl_half].mean()), 1) if tl_half.any() else None,
        "inner_luma_bottom_right_half": round(float(L[br_half].mean()), 1) if br_half.any() else None,
        "pure_black_pixels": int((rgb[op].max(1) < 16).sum()),
        "checkerboard_2x2_percent": round(100 * cheq / windows, 1),
        "pixels_with_no_same_colour_neighbour_percent": round(100 * lone / max(1, op.sum())),
        "largest_one_colour_area_px": int(biggest),
        "darkest_beside_lightest_pairs": int(touch),
    }


# ---------------------------------------------------------------- pictures
def today_icons(files, shots):
    """Today's icons cut from the baseline client screenshot 0203 (GUI scale 4, creative tab Machines, row 1, columns
    2 to 5), found as Task 1 found them; returns {part: 64 x 64 RGB crop} or {} without the screenshot."""
    shot = Path(shots) / "0203_f13_p09_items.png"
    if not shot.exists():
        return {}
    game = np.array(Image.open(shot).convert("RGB")).astype(float)
    out = {}
    for col, part in zip((2, 3, 4, 5), PARTS):
        icon = lc.item_icon(files, files.model(None, f"{lc.RES}/models/item/{part}.json"), 4)
        a = icon[..., 3] > 0
        err, x, y = min((np.abs(game[y:y + 64, x:x + 64][a] - icon[..., :3][a]).mean(), x, y)
                        for y in range(272, 289) for x in range(284 + 72 * col - 8, 284 + 72 * col + 9))
        out[part] = (game[y:y + 64, x:x + 64], round(float(err), 1))
    return out


def slot_cell(files, icon_rgba, g):
    """An icon (16 g x 16 g RGBA, or a 16 x 16 sprite enlarged by g) on vanilla's slot sprite at GUI scale g."""
    if icon_rgba.shape[0] == 16:
        icon_rgba = lc.enlarge(icon_rgba, g)
    return lc.slot(files, icon_rgba.astype(float), g)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--rev", default="HEAD")
    ap.add_argument("--out", default=str(ROOT / "build/f1.4b/task18"))
    ap.add_argument("--jar", default=str(Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"))
    ap.add_argument("--baseline", default=str(ROOT / lc.LEDGER_SHOTS))
    args = ap.parse_args()
    out = Path(args.out)
    (out / "sprites").mkdir(parents=True, exist_ok=True)
    (out / "refs").mkdir(parents=True, exist_ok=True)
    files = lc.Files(args.rev, args.jar)
    check_palette(files)

    sprites, facts = {}, {}
    for cand in CANDIDATES:
        s = make(files, cand)
        sprites[cand] = s
        Image.fromarray(s).save(out / "sprites" / f"{TANKS}_{cand}.png")
        facts[f"{TANKS}_{cand}"] = measure(s)

    vanilla = {}
    for n in VANILLA_BASE:
        vanilla[n] = np.array(Image.open(io.BytesIO(files.vanilla(f"textures/item/{n}.png"))).convert("RGBA"))
        Image.fromarray(vanilla[n], "RGBA").save(out / "refs" / f"vanilla_{n}.png")

    for part, (crop, err) in today_icons(files, args.baseline).items():
        Image.fromarray(crop.astype(np.uint8), "RGB").save(out / "refs" / f"today_{part}.png")
        facts[f"today_{part}_match_error"] = err

    # today's icons per GUI scale, drawn by the renderer that Task 1 checked against the game (0203)
    today = {g: {p: lc.item_icon(files, files.model(None, f"{lc.RES}/models/item/{p}.json"), g) for p in PARTS}
             for g in (1, 2, 3, 4)}
    sets = [("Today", None), ("Candidate A: spouts", "a_spouts"), ("Candidate B: arch", "b_arch")]

    def strip(g, view):
        icons = [today[g][p] for p in PARTS[:3]] + [today[g][TANKS] if view is None else sprites[view]]
        icons += [vanilla[n] for n in VANILLA_BASE]
        return np.concatenate([slot_cell(files, i, g) for i in icons], 1)

    blocks = []
    for g in (1, 2, 3, 4):
        rows = [lc.labelled(lc.to_image(lc.enlarge(strip(g, v), 2 if g == 1 else 1)),
                            f"{n}: Base, Body, Lid (3D icons), Tanks | vanilla lantern, potion", 14) for n, v in sets]
        blocks.append(lc.labelled(lc.column(rows, 4), f"GUI scale {g}" + (" (shown 2x)" if g == 1 else " (1:1)"), 18))
    lc.column(blocks, 16).save(out / "inventory_row.png")
    big = [lc.labelled(lc.to_image(lc.enlarge(strip(3, v), 3)), f"{n} (GUI scale 3, shown 3x)", 18) for n, v in sets]
    lc.column(big, 10).save(out / "inventory_row_enlarged.png")

    (out / "facts.json").write_text(json.dumps(facts, indent=1), encoding="utf-8")
    print(json.dumps(facts, indent=1))


if __name__ == "__main__":
    main()
