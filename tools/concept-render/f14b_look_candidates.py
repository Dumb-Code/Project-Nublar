"""F1.4b Task 1: look candidates for the lead, drawn by code from the mod's own files.

    python tools/concept-render/f14b_look_candidates.py [--rev HEAD] [--out build/concept/f1.4b]
        [--jar ~/.gradle/caches/fabric-loom/26.2/minecraft-client.jar] [--baseline <client screenshots folder>]

Three questions, one HTML page (out/look-candidates.html, with every picture also as a PNG file):
- L1 (D550): the Processor Tanks icon in an inventory slot, today and at 115, 130 and 145 % (guess G4).
- L2 (D551): the powered Sequencer today, beside the tube candidates A and B and the monitor 10, 20 and
  30 % brighter (guess G5), by day and by night.
- D555: the Power Conduit today (4 px) beside the Basic Generator, and the 6 px candidate (guess G2).

Every mod file is read with `git show <rev>:<path>`, so files that another task changes in the work tree
do not leak in. Vanilla files (block/block.json, the copper, stone and slot textures) come from the 26.2
client jar. The Sequencer is drawn with View and faces() of tools/concept-render/sequencer_glow.py.

How the game draws, as used here (looked up in the 26.2 sources):
- Inventory icon: GuiItemAtlas.drawToSlot (a cell of 16 x GUI scale pixels, centre, scale(S, -S, S)),
  ItemTransform.apply (translate, rotation XYZ, scale, translate -0.5), the "gui" transform of vanilla
  block/block.json, and the item shader light (light.glsl, Lighting ITEMS_3D). No smoothing.
- Sequencer: the glow mask lies over the lit texture at full brightness; every face takes its block shade
  (1.0 up, 0.8 north and south, 0.6 east and west, 0.5 down), as MachineRenderer and the idle block model do.
- Blocks in the world: the same face shades, no ambient occlusion, noon light.
"""
import argparse, base64, importlib.util, io, json, math, subprocess, sys, zipfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RES = "common/src/main/resources/assets/projectnublar"
GEN = "common/src/generated/resources/assets/projectnublar"
LEDGER_SHOTS = ".superpowers/sdd/2026-12-10-f1.4b-playtest-fixes/baseline-client-screens"

TANK_SIZES = (1.15, 1.30, 1.45)            # guess G4
MONITOR_STEPS = (1.10, 1.20, 1.30)         # guess G5
CONDUIT_TODAY, CONDUIT_NEW = 4, 6          # px; 6 is guess G2
# Noon world light, measured as sequencer_glow.py's night value was: the housing of baseline screenshot 0150 over the
# same pixels drawn at light 1.0 (sum ratio 0.884, median 0.906 per channel). The game's noon lightmap is not 1.0.
DAY_LIGHT = 0.89
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


# ---------------------------------------------------------------- inputs
class Files:
    def __init__(self, rev, jar):
        self.rev, self.jar, self.cache = rev, zipfile.ZipFile(jar), {}
        self.commit = subprocess.run(["git", "rev-parse", "--short", rev], cwd=ROOT, check=True,
                                     capture_output=True, text=True).stdout.strip()

    def mod(self, path):
        return subprocess.run(["git", "show", f"{self.rev}:{path}"], cwd=ROOT, check=True, capture_output=True).stdout

    def vanilla(self, path):
        return self.jar.read("assets/minecraft/" + path)

    def image(self, data):
        return np.array(Image.open(io.BytesIO(data)).convert("RGBA")).astype(float)

    def texture(self, ident):
        ns, path = ident.split(":") if ":" in ident else ("minecraft", ident)
        rel = f"textures/{path}.png"
        return self.image(self.mod(f"{RES}/{rel}") if ns == "projectnublar" else self.vanilla(rel))

    def face_texture(self, textures, ref):
        """The texture of a face's "#name", through the model's texture variables; read once."""
        ident = ref
        while ident.startswith("#"):
            ident = textures[ident[1:]]
            if isinstance(ident, dict):
                ident = ident["sprite"]
        if ident not in self.cache:
            self.cache[ident] = self.texture(ident)
        return self.cache[ident]

    def model(self, ident, path=None):
        """A Java model with its parents merged: elements, textures and display."""
        if path is not None:
            data = json.loads(self.mod(path))
        else:
            ns, p = ident.split(":") if ":" in ident else ("minecraft", ident)
            data = json.loads(self.vanilla(f"models/{p}.json"))
        out = {"elements": data.get("elements"), "textures": dict(data.get("textures", {})),
               "display": dict(data.get("display", {}))}
        if "parent" in data:
            parent = self.model(data["parent"])
            out["elements"] = out["elements"] or parent["elements"]
            out["textures"] = {**parent["textures"], **out["textures"]}
            out["display"] = {**parent["display"], **out["display"]}
        out["elements"] = out["elements"] or []
        return out


# ---------------------------------------------------------------- geometry
def rot_axis(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return {"x": np.array([[1, 0, 0], [0, c, -s], [0, s, c]]),
            "y": np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]]),
            "z": np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])}[axis]


# Each face: the corner at the texture's top left, then the edges along u and along v (model pixels).
def face_frame(name, f, t):
    (fx, fy, fz), (tx, ty, tz) = f, t
    return {"north": ((tx, ty, fz), (fx - tx, 0, 0), (0, fy - ty, 0)),
            "south": ((fx, ty, tz), (tx - fx, 0, 0), (0, fy - ty, 0)),
            "west": ((fx, ty, fz), (0, 0, tz - fz), (0, fy - ty, 0)),
            "east": ((tx, ty, tz), (0, 0, fz - tz), (0, fy - ty, 0)),
            "up": ((fx, ty, fz), (tx - fx, 0, 0), (0, 0, tz - fz)),
            "down": ((fx, fy, tz), (tx - fx, 0, 0), (0, 0, fz - tz))}[name]


def default_uv(name, f, t):
    (fx, fy, fz), (tx, ty, tz) = f, t
    return {"north": (16 - tx, 16 - ty, 16 - fx, 16 - fy), "south": (fx, 16 - ty, tx, 16 - fy),
            "west": (fz, 16 - ty, tz, 16 - fy), "east": (16 - tz, 16 - ty, 16 - fz, 16 - fy),
            "up": (fx, fz, tx, tz), "down": (fx, 16 - tz, tx, 16 - fz)}[name]


Y_TURN = {0: lambda p: p, 90: lambda p: (16 - p[2], p[1], p[0]), 180: lambda p: (16 - p[0], p[1], 16 - p[2]),
          270: lambda p: (p[2], p[1], 16 - p[0])}   # blockstate "y": north turns to east, south, west
TURN_NAME = {0: {}, 90: {"north": "east", "east": "south", "south": "west", "west": "north"},
             180: {"north": "south", "south": "north", "east": "west", "west": "east"},
             270: {"north": "west", "west": "south", "south": "east", "east": "north"}}


def quads(files, model, offset=(0, 0, 0), y=0, uvlock=False, wrap=False):
    """The model's faces as quads: (corner, u edge, v edge, texture, uv rect in texels, face name, wrap), in model
    pixels, the block at `offset` (in blocks). y and uvlock as in a blockstate; wrap repeats the texture past its edge."""
    out = []
    for e in model["elements"]:
        f, t = np.array(e["from"], float), np.array(e["to"], float)
        if y:   # turn the box as a whole (axis aligned), so uvlock can take the default uv of the turned box
            a, b = np.array(Y_TURN[y](f)), np.array(Y_TURN[y](t))
            f, t = np.minimum(a, b), np.maximum(a, b)
        for name, face in e["faces"].items():
            world = TURN_NAME[y].get(name, name)
            p, du, dv = (np.array(v, float) for v in face_frame(world, f, t))
            if y and (not uvlock or "rotation" in e):
                raise SystemExit("only a turned model with uvlock and no element rotation is drawn here")
            uv = default_uv(world, f, t) if (y and uvlock) or "uv" not in face else face["uv"]
            if "rotation" in e:
                r = e["rotation"]
                m, o = rot_axis(r["axis"], r["angle"]), np.array(r["origin"], float)
                p, du, dv = m @ (p - o) + o, m @ du, m @ dv
            tex = files.face_texture(model["textures"], face["texture"])
            k = tex.shape[1] / 16
            out.append((p + np.array(offset) * 16, du, dv, tex, tuple(c * k for c in uv), world, wrap))
    return out


# ---------------------------------------------------------------- rasteriser
def raster(qs, origins, dirs, colour_of, cull=True):
    """Ray casts each pixel against the quads; returns RGB (H, W, 3) and a hit mask. Nearest hit wins."""
    H, W = origins.shape[:2]
    z = np.full((H, W), np.inf)
    rgb = np.zeros((H, W, 3))
    for q in qs:
        p, du, dv, tex, (u0, v0, u1, v1), name, wrap = q
        out_n = np.cross(dv, du)
        nn = np.linalg.norm(out_n)
        if nn < 1e-9:
            continue
        n = out_n / nn
        den = dirs @ n
        with np.errstate(divide="ignore", invalid="ignore"):
            t = ((p - origins) @ n) / den
            h = origins + dirs * t[..., None] - p
            s, r = h @ du / (du @ du), h @ dv / (dv @ dv)
        facing = den < 0 if cull else np.ones_like(den, bool)   # cull: the ray must meet the outside of the face
        ok = facing & np.isfinite(t) & (t > 1e-6) & (s >= 0) & (s < 1) & (r >= 0) & (r < 1) & (t < z)
        if not ok.any():
            continue
        U, V = u0 + s * (u1 - u0), v0 + r * (v1 - v0)
        th, tw = tex.shape[:2]
        if wrap:
            Ui, Vi = np.floor(U).astype(int) % tw, np.floor(V).astype(int) % th
        else:
            lo, hi = sorted((u0, u1)); Ui = np.clip(np.floor(U), lo, hi - 1).astype(int).clip(0, tw - 1)
            lo, hi = sorted((v0, v1)); Vi = np.clip(np.floor(V), lo, hi - 1).astype(int).clip(0, th - 1)
        texel = tex[Vi, Ui]
        ok &= texel[..., 3] > 25
        z[ok] = t[ok]
        rgb[ok] = texel[ok][:, :3] * colour_of(n, name)
    return rgb, np.isfinite(z)


def perspective(eye, at, fov, size):
    W, H = size
    eye, at = np.array(eye, float), np.array(at, float)
    f = (at - eye) / np.linalg.norm(at - eye)
    r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r)
    u = np.cross(r, f)
    k = math.tan(math.radians(fov) / 2)
    X = ((np.arange(W) + .5) / W * 2 - 1) * k * W / H
    Y = (1 - (np.arange(H) + .5) / H * 2) * k
    dirs = f + X[None, :, None] * r + Y[:, None, None] * u
    return np.broadcast_to(eye, dirs.shape).copy(), dirs


def orthographic(centre, right, up, px, size):
    """Parallel rays toward -right x up; px screen pixels per model pixel."""
    W, H = size
    right, up = np.array(right, float), np.array(up, float)
    back = np.cross(right, up)
    X = (np.arange(W) + .5 - W / 2) / px
    Y = (H / 2 - np.arange(H) - .5) / px
    o = np.array(centre, float) + X[None, :, None] * right + Y[:, None, None] * up + back * 400
    return o, np.broadcast_to(-back, o.shape).copy()


# ---------------------------------------------------------------- inventory icon
def joml_yxz(y, x, z=0.):
    return rot_axis("y", math.degrees(y)) @ rot_axis("x", math.degrees(x)) @ rot_axis("z", math.degrees(z))


FLIP = np.diag([1., -1, 1])
_ITEM_POSE = FLIP @ joml_yxz(1.0821041, 3.2375858) @ joml_yxz(-math.pi / 8, math.pi * 3 / 4)
ITEM_LIGHTS = [_ITEM_POSE @ (v / np.linalg.norm(v)) for v in (np.array([.2, 1, -.7]), np.array([-.2, 1, .7]))]


def gui_transform(model, k=1.0, translation=(0, 0, 0)):
    g = model["display"]["gui"]
    rot = rot_axis("x", g["rotation"][0]) @ rot_axis("y", g["rotation"][1]) @ rot_axis("z", g["rotation"][2])
    scale = np.array(g["scale"], float) * k
    shift = np.array(g.get("translation", [0, 0, 0]), float) + np.array(translation)
    return rot, scale, shift / 16


def item_icon(files, model, gui_scale, k=1.0, translation=(0, 0, 0)):
    """The icon as the game draws it into its item atlas cell: RGBA, 16 x GUI scale pixels square."""
    rot, scale, shift = gui_transform(model, k, translation)
    S = 16 * gui_scale
    qs = []
    for p, du, dv, tex, uv, name, wrap in quads(files, model):
        lin = rot @ np.diag(scale) / 16
        qs.append((rot @ (scale * (p / 16 - .5)) + shift, lin @ du, lin @ dv, tex, uv, name, wrap))

    def light(n, name):
        normal = FLIP @ n
        acc = sum(max(0., float(L @ normal)) for L in ITEM_LIGHTS)
        return min(1., acc * .6 + .4)

    o, d = orthographic((0, 0, 0), (1, 0, 0), (0, 1, 0), S, (S, S))
    rgb, hit = raster(qs, o, d, light)
    return np.dstack([rgb, hit * 255.])


def centring(files, model, k):
    """The gui translation (in model pixels, as display.gui takes it) that puts the middle of the icon's box on
    screen (the box around all its corners, x right, y up) on the cell's middle. Rounded to 0.01."""
    rot, scale, _ = gui_transform(model, k)
    pts = np.array([c for p, du, dv, *_ in quads(files, model) for c in (p, p + du, p + dv, p + du + dv)])
    xy = (rot @ (scale * (pts / 16 - .5)).T).T[:, :2] * 16      # GUI pixels from the cell's middle
    mid = (xy.min(0) + xy.max(0)) / 2
    return (round(-mid[0], 2) + 0., round(-mid[1], 2) + 0., 0.)


def slot(files, icon, gui_scale):
    """The icon on vanilla's slot sprite (18 x 18 GUI pixels; the item sits 1 GUI pixel in)."""
    sprite = files.image(files.vanilla("textures/gui/sprites/container/slot.png"))
    bg = np.repeat(np.repeat(sprite, gui_scale, 0), gui_scale, 1)[..., :3]
    a = icon[..., 3:4] / 255
    g = gui_scale
    bg[g:g + icon.shape[0], g:g + icon.shape[1]] = bg[g:g + icon.shape[0], g:g + icon.shape[1]] * (1 - a) + icon[..., :3] * a
    return bg


# ---------------------------------------------------------------- pictures
def to_image(a):
    return Image.fromarray(np.clip(np.asarray(a, float), 0, 255).round().astype(np.uint8))


def enlarge(a, n):
    return np.repeat(np.repeat(np.asarray(a), n, 0), n, 1)


def font(size=20):
    try:
        return ImageFont.truetype("segoeui.ttf", size)
    except OSError:
        return ImageFont.load_default()


def labelled(img, text, size=18):
    im = img if isinstance(img, Image.Image) else to_image(img)
    f = font(size)
    pad = size + 12
    width = max(im.width, int(ImageDraw.Draw(im).textlength(text, font=f)) + 8)
    out = Image.new("RGB", (width, im.height + pad), (17, 22, 29))
    out.paste(im.convert("RGB"), (0, pad))
    ImageDraw.Draw(out).text((4, 2), text, font=f, fill=(223, 231, 238))
    return out


def row(images, gap=12, bg=(17, 22, 29)):
    h = max(i.height for i in images)
    out = Image.new("RGB", (sum(i.width for i in images) + gap * (len(images) - 1), h), bg)
    x = 0
    for i in images:
        out.paste(i, (x, 0)); x += i.width + gap
    return out


def column(images, gap=12, bg=(17, 22, 29)):
    w = max(i.width for i in images)
    out = Image.new("RGB", (w, sum(i.height for i in images) + gap * (len(images) - 1)), bg)
    y = 0
    for i in images:
        out.paste(i, (0, y)); y += i.height + gap
    return out


# ---------------------------------------------------------------- L1: Tanks icon
PARTS = ("processor_base", "processor_body", "processor_lid", "processor_tanks")


def tanks_section(files, shots):
    models = {p: files.model(None, f"{RES}/models/item/{p}.json") for p in PARTS}
    tanks = models["processor_tanks"]
    gui = tanks["display"]["gui"]
    if gui != {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]}:
        raise SystemExit(f"processor_tanks gui transform is not vanilla block/block's: {gui}")
    cands = [("Today", 1.0, (0, 0, 0))] + [(f"{round(k * 100)} %", k, centring(files, tanks, k)) for k in TANK_SIZES]
    pics = {}
    for g in (2, 3):
        cells = []
        for name, k, tr in cands:
            others = [slot(files, item_icon(files, models[p], g), g) for p in PARTS[:3]]
            mine = slot(files, item_icon(files, tanks, g, k, tr), g)
            strip = np.concatenate([np.concatenate([c, np.full((c.shape[0], 2 * g, 3), 198.)], 1) for c in others + [mine]], 1)
            cells.append((name, strip))
        one = column([labelled(to_image(s), f"{n}", 14) for n, s in cells], 6)
        big = column([labelled(to_image(enlarge(s, 6 // g * 2)), f"{n}: Base, Body, Lid, Tanks", 20) for n, s in cells], 10)
        pics[f"tanks_gui{g}_1to1"] = one
        pics[f"tanks_gui{g}_enlarged"] = big
    # Check: today's icon against the baseline screenshot (GUI scale 4, creative Machines tab, slot 6 of row 1).
    check = None
    shot = Path(shots) / "0203_f13_p09_items.png" if shots else None
    if shot and shot.exists():
        game = np.array(Image.open(shot).convert("RGB")).astype(float)
        check = []
        for name, col in (("processor_body", 3), ("processor_tanks", 5)):
            icon = item_icon(files, models[name], 4)
            a = icon[..., 3] > 0
            # The cell's place: creative screen at GUI (62, 52), slots from (9, 18), 18 apart; searched +-8 px.
            err, x, y = min((np.abs(game[y:y + 64, x:x + 64][a] - icon[..., :3][a]).mean(), x, y)
                            for y in range(280 - 8, 280 + 9) for x in range(284 + 72 * col - 8, 284 + 72 * col + 9))
            crop = game[y:y + 64, x:x + 64]
            same = (np.abs(crop - icon[..., :3]).max(2) <= 8) & a
            pics[f"check_{name}"] = row([labelled(to_image(enlarge(crop, 4)), f"Game: {name}"),
                                         labelled(to_image(enlarge(np.where(a[..., None], icon[..., :3], crop), 4)), "Drawn here, at the same place")])
            check.append((name, round(float(err), 1), f"{same.sum()} of {a.sum()}", x, y))
    return cands, pics, check


# ---------------------------------------------------------------- L2: Sequencer
def load_sequencer_glow(files, out):
    """Imports tools/concept-render/sequencer_glow.py on copies of the files at the revision."""
    src = out / "src"
    (src / "vanilla").mkdir(parents=True, exist_ok=True)
    for name, path in (("sequencer.geo.json", f"{RES}/geckolib/models/block/sequencer.geo.json"),
                       ("sequencer.png", f"{RES}/textures/block/sequencer.png"),
                       ("sequencer_dark.png", f"{RES}/textures/block/sequencer_dark.png"),
                       ("sequencer_glow.png", f"{RES}/textures/block/sequencer_glow.png"),
                       ("sequencer_lit_map.png", "tools/machine-looks/sequencer_lit_map.png")):
        (src / name).write_bytes(files.mod(path))
    for name in ("smooth_stone.png", "grass_block_top.png"):
        (src / "vanilla" / name).write_bytes(files.vanilla(f"textures/block/{name}"))
    argv = sys.argv
    sys.argv = [argv[0], str(src), str(src / "vanilla")]
    try:
        spec = importlib.util.spec_from_file_location("sequencer_glow", Path(__file__).with_name("sequencer_glow.py"))
        sg = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(sg)
    finally:
        sys.argv = argv
    return sg


def sequencer_texels(sg, view):
    """The texel (V * 128 + U) of each of View's weights; View splits the two screens into finer cells."""
    tid = view.texel.astype(np.int64).copy()
    start = 16384
    for gx, gy, gw, gh in ((sg.SX, sg.SY, sg.SW, sg.SH + 1), (sg.PX, sg.PY, sg.PW, sg.PH)):
        n = gw * gh * sg.Z * sg.Z
        inside = (tid >= start) & (tid < start + n)
        cell = tid[inside] - start
        fy, fx = cell // (gw * sg.Z), cell % (gw * sg.Z)
        tid[inside] = (gy + fy // sg.Z) * 128 + gx + fx // sg.Z
        start += n
    return tid


def sequencer_frame(sg, view, tid, when, glow):
    """The powered Sequencer: the texture in the world light, the glow mask over it at full brightness."""
    col = sg.TEX[..., :3] * sg.LIGHT[when]
    a = glow[..., 3:4] / 255
    col = (col * (1 - a) + glow[..., :3] * a).reshape(-1, 3)[tid]
    n = view.size[0] * view.size[1]
    c = np.stack([np.bincount(view.pixel, col[:, k] * view.weight, n) for k in range(3)], 1)
    return to_image(c.reshape(view.size[1], view.size[0], 3) + view.back[when])


def tube_pixels(sg):
    """The tube liquid in the glow: lit-map pixels on the faces of the 16 test tubes (the 1 x 4 x 1 cubes)."""
    on = np.zeros((128, 128), bool)
    for b in sg.GEO["bones"]:
        for c in b.get("cubes", []):
            if c["size"] != [1, 4, 1]:
                continue
            for uv in c["uv"].values():
                (u, v), (w, h) = uv["uv"], uv["uv_size"]
                on[min(v, v + h):max(v, v + h), min(u, u + w):max(u, u + w)] = True
    return on


def sequencer_section(files, out, shots):
    sg = load_sequencer_glow(files, out)
    glow = sg.GLOW.copy()
    lights = sg.LIT[..., 3] > 0
    if not np.array_equal(glow[..., 3] > 0, lights):
        raise SystemExit("sequencer_glow.png and the lit map differ: the glow is not today's script output")
    screen = lights & np.all(sg.LIT[..., :3] == (0, 255, 255), axis=2)
    on_tubes = tube_pixels(sg)
    tubes = lights & on_tubes
    # Tube palette: the colours of the tube faces, less the red cap.
    tex = sg.TEX[..., :3]
    pal = np.unique(tex[on_tubes & (sg.TEX[..., 3] > 0)], axis=0)
    pal = pal[pal[:, 2] >= pal[:, 0]]
    luma = lambda c: c[..., 0] * .299 + c[..., 1] * .587 + c[..., 2] * .114
    a = glow.copy(); a[tubes] = 0
    b = glow.copy()
    deeper = {}
    for y, x in zip(*np.nonzero(tubes)):
        c = tex[y, x]
        darker = pal[luma(pal) < luma(c) - 1e-6]
        if not len(darker):
            raise SystemExit(f"no darker tube colour below {c}")
        d = darker[np.argmax(luma(darker))]
        b[y, x, :3] = d
        deeper["%02x%02x%02x" % tuple(int(v) for v in c)] = "%02x%02x%02x" % tuple(int(v) for v in d)
    mon = {}
    for f in MONITOR_STEPS:
        m = glow.copy()
        m[screen, :3] = np.minimum(255, np.round(tex[screen] * f))
        mon[f] = m
    sg.LIGHT["day"] = np.full(3, DAY_LIGHT)    # before any View: View draws its ground with this light
    # Cameras: the client test's front view (check), the monitor close, the open door at the tubes.
    big = (854, 480)
    test_front = sg.View((-0.5, 1.62, -3.7), (-0.5, 0.8, 0.5), 70, big)
    close = sg.View((.25, 1.45, -1.35), (0, 1.2, .2), 42, (640, 360))
    door = sg.View((-.45, 1.0, -.62), (-1.0, .62, .25), 40, (640, 360), door=90)
    door_wide = sg.View((1.1, 1.75, -3.35), (-.6, .88, .2), 44, (640, 360), door=90)
    views = {"test_front": test_front, "close": close, "door": door, "door_wide": door_wide}
    tids = {k: sequencer_texels(sg, v) for k, v in views.items()}
    draw = lambda v, when, g: sequencer_frame(sg, views[v], tids[v], when, g)
    pics = {}
    check = None
    shot = Path(shots) / "0150_f14_t9_undyed_idle_powered_front.png" if shots else None
    if shot and shot.exists():
        drawn = draw("test_front", "day", glow)
        game = Image.open(shot).convert("RGB")
        pics["check_sequencer"] = row([labelled(game, "Game: baseline client test, undyed, powered, noon"),
                                       labelled(drawn, "Drawn here from the files, same camera")])
        check = shot.name
    tube_cands = [("Today", glow), ("A: the liquid leaves the glow", a), ("B: a deeper liquid colour in the glow", b)]
    mon_cands = [("Today", glow)] + [(f"Monitor {round((f - 1) * 100)} % brighter", mon[f]) for f in MONITOR_STEPS]
    for when in ("day", "night"):
        pics[f"tubes_{when}"] = row([labelled(draw("door", when, g), f"{n} ({when})") for n, g in tube_cands])
        pics[f"tubes_wide_{when}"] = row([labelled(draw("door_wide", when, g), f"{n} ({when})") for n, g in tube_cands])
        pics[f"monitor_{when}"] = column([row([labelled(draw("close", when, g), f"{n} ({when})") for n, g in mon_cands[i:i + 2]])
                                          for i in (0, 2)])
    # The changed texels themselves, 12x.
    sw = lambda g, y0, y1, x0, x1: enlarge(np.where(g[y0:y1, x0:x1, 3:4] > 0, g[y0:y1, x0:x1, :3], 40.), 12)
    def tube_face(g):   # one tube face (north, 1 x 4 at 41, 56): glow over texture; a pixel out of the glow is grey-hatched
        face = np.where(g[56:60, 41:42, 3:4] > 0, g[56:60, 41:42, :3], sg.TEX[56:60, 41:42, :3])
        big = enlarge(face, 24)
        out_glow = enlarge((g[56:60, 41:42, 3] == 0) & lights[56:60, 41:42], 24)
        hatch = (np.add.outer(np.arange(big.shape[0]), np.arange(big.shape[1])) % 8 < 2)
        big[out_glow & hatch] = 60
        return big
    pics["tube_texels"] = row([labelled(to_image(tube_face(g)), n.split(":")[0], 14) for n, g in tube_cands])
    pics["monitor_texels"] = row([labelled(to_image(sw(g, 79, 87, 78, 91)), n.replace("Monitor ", "")) for n, g in mon_cands])
    clip = {f: int((np.round(tex[screen] * f) > 255).any(axis=1).sum()) for f in MONITOR_STEPS}
    changed = {w: int(np.any(np.asarray(draw("door", w, glow)) != np.asarray(draw("door", w, a)), axis=2).sum())
               for w in ("day", "night")}   # screen pixels of the tube picture where A differs from Today
    facts = dict(tubes=int(tubes.sum()), screen=int(screen.sum()), deeper=deeper, clip=clip, a_changed=changed)
    return pics, check, facts


# ---------------------------------------------------------------- D555: Power Conduit
def conduit_model(thick, reach):
    """A conduit arm (north) as the datagen writes it at `thick` px, reaching `reach` px past its block."""
    lo, hi = 8 - thick / 2, 8 + thick / 2
    faces = {k: {"texture": "#copper"} for k in ("down", "east", "north", "up", "west")}
    return {"elements": [{"from": [lo, lo, -reach], "to": [hi, hi, lo], "faces": faces}],
            "textures": {"copper": "minecraft:block/copper_block"}}


def conduit_core(thick):
    lo, hi = 8 - thick / 2, 8 + thick / 2
    faces = {k: {"texture": "#copper"} for k in ("down", "east", "north", "south", "up", "west")}
    return {"elements": [{"from": [lo, lo, lo], "to": [hi, hi, hi], "faces": faces}],
            "textures": {"copper": "minecraft:block/copper_block"}}


def conduit_section(files):
    arm = files.model(None, f"{GEN}/models/block/power_conduit_arm.json")
    core = files.model(None, f"{GEN}/models/block/power_conduit_core.json")
    gen = files.model(None, f"{RES}/models/block/basic_generator.json")
    state = json.loads(files.mod(f"{GEN}/blockstates/power_conduit.json"))
    turns = {p["when"] and list(p["when"])[0]: p["apply"].get("y", 0) for p in state["multipart"] if "when" in p}
    # Today's files must be the 4 px conduit this picture calls "today".
    assert arm["elements"][0]["from"] == [6.0, 6.0, 0.0] and arm["elements"][0]["to"] == [10.0, 10.0, 6.0]
    assert core["elements"][0]["from"] == [6.0, 6.0, 6.0]
    base = [e for e in gen["elements"] if e.get("name") == "GTR BASE"][0]
    gap_east, gap_north = 16 - base["to"][0], base["from"][2]
    ground = {"elements": [{"from": [0, -16, 0], "to": [16, 0, 16], "faces": {"up": {"texture": "#s"}}}],
              "textures": {"s": "minecraft:block/smooth_stone"}}

    def scene(thick, new):
        qs = []
        for gx in range(-3, 5):
            for gz in range(-4, 4):
                qs += quads(files, ground, (gx, 0, gz))
        qs += quads(files, gen)
        # East run: conduits at x = 1 and 2, the first one's west arm meets the generator (gap_east px).
        # North run: conduits at z = -1 and -2, the first one's south arm meets the generator (gap_north px).
        runs = [((1, 0, 0), "west", gap_east), ((2, 0, 0), None, 0), ((0, 0, -1), "south", gap_north), ((0, 0, -2), None, 0)]
        far = {"west": "east", "south": "north"}
        for (x, y, z), toward, gap in runs:
            c = core if not new else conduit_core(thick)
            qs += quads(files, c, (x, y, z), wrap=new)
            sides = [toward, far[toward]] if toward else (["west"] if x else ["south"])
            for side in sides:
                reach = gap if (new and side == toward) else 0
                m = arm if not new else conduit_model(thick, reach)
                if new:
                    m = {**m, "textures": arm["textures"]}
                qs += quads(files, m, (x, y, z), y=turns[side], uvlock=True, wrap=new)
        return qs

    shade = lambda n, name: SHADE[name] * DAY_LIGHT
    pics = {}
    sky = np.array([121, 166, 255.])
    for key, thick, new in (("today", CONDUIT_TODAY, False), ("new", CONDUIT_NEW, True)):
        qs = scene(thick, new)
        shots = {}
        for vname, eye, at in (("corner", (2.5, 1.35, -2.3), (.62, .32, .3)),):
            o, d = perspective(np.array(eye) * 16, np.array(at) * 16, 30, (640, 400))
            rgb, hit = raster(qs, o, d, shade)
            shots[vname] = np.where(hit[..., None], rgb, sky)
        # From above, close: 1 model px = 14 screen px. Model pixels; north is up.
        o, d = orthographic((17, 20, 8), (1, 0, 0), (0, 0, -1), 14, (500, 400))
        rgb, hit = raster(qs, o, d, shade)
        shots["top_east"] = np.where(hit[..., None], rgb, sky)
        o, d = orthographic((8, 20, 0), (1, 0, 0), (0, 0, -1), 14, (500, 400))
        rgb, hit = raster(qs, o, d, shade)
        shots["top_north"] = np.where(hit[..., None], rgb, sky)
        pics[key] = shots
    names = {"today": f"Today: {CONDUIT_TODAY} px", "new": f"Candidate: {CONDUIT_NEW} px (guess G2)"}
    out_pics, titles = {}, {}
    for v, title in (("east", f"East side: the generator ends {gap_east:g} px inside its block"),
                     ("north", f"North side: the generator ends {gap_north:g} px inside its block")):
        out_pics[f"conduit_top_{v}"] = row([labelled(pics[k][f"top_{v}"], f"{names[k]}, {v} side, from above") for k in ("today", "new")])
        titles[v] = title
    out_pics["conduit_corner"] = row([labelled(pics[k]["corner"], f"{names[k]}, from the north-east") for k in ("today", "new")])
    return out_pics, gap_east, gap_north, titles


# ---------------------------------------------------------------- page
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--rev", default="HEAD")
    ap.add_argument("--out", default=str(ROOT / "build/concept/f1.4b"))
    ap.add_argument("--jar", default=str(Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"))
    ap.add_argument("--baseline", default=str(ROOT / LEDGER_SHOTS))
    args = ap.parse_args()
    out = Path(args.out); out.mkdir(parents=True, exist_ok=True)
    files = Files(args.rev, args.jar)
    shots = args.baseline if Path(args.baseline).exists() else None

    cands, tank_pics, tank_check = tanks_section(files, shots)
    seq_pics, seq_check, facts = sequencer_section(files, out, shots)
    con_pics, gap_e, gap_n, con_titles = conduit_section(files)
    pics = {**tank_pics, **seq_pics, **con_pics}

    def img(key, alt):
        im = pics[key]
        im.save(out / f"{key}.png")
        buf = io.BytesIO(); im.save(buf, "PNG")
        return f'<img src="data:image/png;base64,{base64.b64encode(buf.getvalue()).decode()}" alt="{alt}">'

    tr_rows = "".join(f"<tr><td>{n}<td>{k:.2f} x 0.625 = {0.625 * k:.4f}<td>[{t[0]:g}, {t[1]:g}, 0]" for n, k, t in cands)
    if tank_check:
        tc = "".join(f"<li>{n}: mean colour difference {e} (of 255) over the icon's pixels; pixels within 8 of the game's colour: {o}</li>"
                     for n, e, o, x, y in tank_check)
        tank_check_html = (f"<p>Check against the game: today's icons drawn at GUI scale 4 over the baseline client screenshot "
                           f"<code>0203_f13_p09_items.png</code> (creative tab Machines).</p><ul>{tc}</ul>"
                           + img("check_processor_body", "Processor Body: game and drawn") + img("check_processor_tanks", "Processor Tanks: game and drawn"))
    else:
        tank_check_html = "<p><b>No check:</b> the baseline screenshots were not found.</p>"
    seq_check_html = (f"<p>Check against the game: the client test's front camera, drawn here, beside its baseline screenshot "
                      f"<code>{seq_check}</code>.</p>" + img("check_sequencer", "Sequencer: game and drawn")) if seq_check else "<p><b>No check</b>: no baseline screenshot.</p>"
    a_note = (": <b>by day A looks the same as Today</b>" if facts["a_changed"]["day"] == 0
              else "; by day the change is small, because noon light is near full brightness")
    deeper = ", ".join(f"#{a} to #{b}" for a, b in facts["deeper"].items())
    clip = ", ".join(f"{round((f - 1) * 100)} %: {n} of {facts['screen']} pixels" for f, n in facts["clip"].items())
    html = f"""<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>F1.4b look candidates</title>
<style>body{{margin:0 auto;max-width:1400px;padding:24px 16px 64px;background:#11161d;color:#dfe7ee;font:16px/1.5 "Segoe UI",system-ui,sans-serif}}
h1{{font-size:26px;margin:0 0 4px}}h2{{font-size:21px;margin:40px 0 4px}}h3{{font-size:17px;margin:24px 0 4px}}
p,li{{max-width:90ch;color:#b4c1cd}}img{{display:block;max-width:100%;margin:8px 0 16px;image-rendering:pixelated}}
table{{border-collapse:collapse}}td,th{{text-align:left;padding:4px 14px 4px 0;border-bottom:1px solid #2a3541}}
.q{{background:#1b2a38;border-left:4px solid #4dc3e3;padding:8px 12px;color:#dfe7ee}}code{{color:#9fddda}}</style>
<h1>F1.4b look candidates</h1>
<p>Drawn by script (<code>tools/concept-render/f14b_look_candidates.py</code>) from the mod's model and texture files at
<code>{files.commit}</code> and from vanilla 26.2 files. Not in-game captures. The candidates are recolours, a scale and a
thickness of the existing art; nothing is redrawn.</p>

<h2>L1: the Processor Tanks icon (D550)</h2>
<p class="q">Question: which size of the Tanks icon do you want? Today, 115 %, 130 % or 145 %.</p>
<p>Files: <code>models/item/processor_tanks.json</code> (and Base, Body, Lid beside it) with <code>textures/block/processor.png</code>,
in vanilla's inventory view of a block item (the "gui" transform of <code>block/block.json</code>: rotation 30, 225, 0; scale 0.625).
Each candidate is that transform with a larger scale, moved so the icon's middle sits on the slot's middle. Only a
<code>display.gui</code> block in the item model changes; the icon in the hand, on the ground and in a frame stays.</p>
<table><tr><th>Candidate<th>gui scale<th>gui translation (px)</th>{tr_rows}</table>
<p><b>The sizes 115, 130 and 145 % are a guess (G4).</b> The slot is 16 x 16; today the icon fills only a small part of it.</p>
<h3>1:1 at GUI scale 2</h3>{img("tanks_gui2_1to1", "Tanks icon sizes at GUI scale 2")}
<h3>1:1 at GUI scale 3</h3>{img("tanks_gui3_1to1", "Tanks icon sizes at GUI scale 3")}
<h3>Enlarged (GUI scale 2, 6x)</h3>{img("tanks_gui2_enlarged", "Tanks icon sizes enlarged")}
<h3>Enlarged (GUI scale 3, 4x)</h3>{img("tanks_gui3_enlarged", "Tanks icon sizes at GUI scale 3, enlarged")}
{tank_check_html}

<h2>L2: the Sequencer's lit tubes and monitor (D551)</h2>
<p class="q">Questions: for the tubes, Today, A or B? For the monitor, Today, 10 %, 20 % or 30 % brighter?</p>
<p>Files: <code>geckolib/models/block/sequencer.geo.json</code>, <code>textures/block/sequencer.png</code>,
<code>sequencer_glow.png</code> and <code>tools/machine-looks/sequencer_lit_map.png</code>, drawn with the cameras and the
renderer of <code>tools/concept-render/sequencer_glow.py</code>: the glow mask at full brightness over the texture, the
world light on all else, each face with its block shade. Powered and idle, undyed. The world light is measured from in-game
captures: noon {DAY_LIGHT} (baseline <code>0150</code>), night that script's lightmap colour. The door is open in the tube pictures, as it is while a player uses the screen.</p>
<p><b>The candidates are a guess (G5).</b></p>
<ul><li><b>A</b>: the {facts['tubes']} lit liquid pixels of the tubes leave the glow (the lit map loses them), so the world light
shades the liquid like the housing. Buildable with the map and the glow file alone. The dark texture then treats those pixels as
housing, not as an unlit lamp (the look script decides that from the map). In the tube close-up A differs from Today in
{facts['a_changed']['day']} screen pixels by day and {facts['a_changed']['night']} by night{a_note}.</li>
<li><b>B</b>: the liquid stays in the glow, one step deeper in the tube's own palette ({deeper}). Buildable with the glow file
alone: the look script writes those glow pixels in the deeper colour instead of the texture's colour.</li>
<li><b>Monitor</b>: the {facts['screen']} monitor face pixels of the glow times 1.1, 1.2 and 1.3, cut at 255 per channel
(pixels with a cut channel: {clip}). Buildable with the glow file alone.</li></ul>
<p>No candidate needs a renderer change.</p>
<h3>Tubes, door open, by day</h3>{img("tubes_day", "Tubes by day")}
<h3>Tubes, door open, by night</h3>{img("tubes_night", "Tubes by night")}
<h3>Whole machine, door open</h3>{img("tubes_wide_day", "Whole machine by day")}{img("tubes_wide_night", "Whole machine by night")}
<h3>One tube face, 24x: red cap, two liquid pixels, the tube bottom (hatched: lit by the world, not by the glow)</h3>{img("tube_texels", "Tube texels")}
<h3>Monitor, by day</h3>{img("monitor_day", "Monitor by day")}
<h3>Monitor, by night</h3>{img("monitor_night", "Monitor by night")}
<h3>The monitor texels in the glow (12x)</h3>{img("monitor_texels", "Monitor texels")}
{seq_check_html}

<h2>Power Conduit thickness (D555)</h2>
<p class="q">Default: 6 px is built unless you say otherwise.</p>
<p>Files: <code>models/block/power_conduit_arm.json</code>, <code>power_conduit_core.json</code> and the blockstate (generated),
<code>models/block/basic_generator.json</code> with <code>textures/block/basic_generator.png</code>, and vanilla
<code>copper_block.png</code> and <code>smooth_stone.png</code>. A generator facing north, a run of two conduits on its east side and
two on its north side, at noon (light {DAY_LIGHT}), no ambient occlusion. The generator's body ends {gap_e:g} px inside its block on the east and west
sides and {gap_n:g} px inside on the north and south sides, so today's arm, which stops at its own block's face, leaves that gap.</p>
<p><b>6 px is a guess (G2).</b> The candidate is the same core and arms at 6 px; the arm toward the generator goes on past its
block by the gap and meets the generator's face. The copper texture is shown continued on that longer arm; how its texture is
laid out is Task 12's choice.</p>
{img("conduit_corner", "Conduit runs on the east and the north side of a generator")}
<h3>{con_titles["east"]}</h3>{img("conduit_top_east", "Conduit from above, east side")}
<h3>{con_titles["north"]}</h3>{img("conduit_top_north", "Conduit from above, north side")}
</html>"""
    (out / "look-candidates.html").write_text(html, encoding="utf-8")
    print(out / "look-candidates.html")
    print("tank check:", tank_check, "| sequencer check:", seq_check, "| facts:", facts)


if __name__ == "__main__":
    main()
