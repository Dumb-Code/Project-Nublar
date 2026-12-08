"""Mock-up renders of the Sequencer's screens and glow (D517), from the mod's own model and textures.

    python tools/concept-render/sequencer_glow.py <src folder> <vanilla textures folder> <out folder>

src holds sequencer.geo.json, sequencer.png, sequencer_dark.png, sequencer_glow.png, sequencer_lit_map.png
and power_down.ogg (Project-Nublar, 370ecac2). No bloom and no light on the surroundings (D355).
Lighting follows MachineRenderer: face shades 1.0 / 0.8 / 0.6 / 0.5, the glow mask at full brightness,
its pulse as an alpha fade of the mask over the texture.
"""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image

SRC, VAN = Path(sys.argv[1]), Path(sys.argv[2])
load = lambda p: np.array(Image.open(p).convert("RGBA")).astype(float)
TEX, DARK, GLOW, LIT = (load(SRC / f"sequencer{s}.png") for s in ("", "_dark", "_glow", "_lit_map"))
GEO = json.loads((SRC / "sequencer.geo.json").read_text())["minecraft:geometry"][0]
STONE, GRASS = load(VAN / "smooth_stone.png")[..., :3], load(VAN / "grass_block_top.png")[..., :3]
GRASS = GRASS * np.array([0x91, 0xBD, 0x59]) / 255  # plains grass colour
FPS = 60


# ---- motion: the Material 3 curves and times of the mod's own Easing class ----
def bezier(x1, y1, x2, y2):
    def f(x):
        if x <= 0 or x >= 1:
            return float(min(max(x, 0), 1))
        lo, hi = 0., 1.
        for _ in range(30):
            m = (lo + hi) / 2
            if 3 * x1 * m * (1 - m) ** 2 + 3 * x2 * m * m * (1 - m) + m ** 3 < x:
                lo = m
            else:
                hi = m
        return 3 * y1 * lo * (1 - lo) ** 2 + 3 * y2 * lo * lo * (1 - lo) + lo ** 3
    return f


STANDARD = bezier(.2, 0, 0, 1)
VALUE = .3                  # guess: a meter moves to another value, the ring comes and goes (the mod's screens use 0.15)
PULSE, PULSE_LOW = 2., .6   # D517; the range is a guess, copied from the Fossil Processor
SPEED, RAMP = 5., .8        # guess: the readout glides 5 rows a second, and takes 0.8 s to get to that speed
SETTLE = 1.8                # guess: when the work ends, it glides to its first rows in this time
RING = 4 / 3                # M3 circular progress: the arc grows and shrinks once in this time
WAVE = 1.                   # guess: the light on a running meter passes once a second
DONE_HOLD, DRAIN = .4, .5   # guess: a full meter holds, then empties
LOOP = 4.                   # every working motion above fits into 4 s

# ---- the two screens ----
SX, SY, SW, SH = 78, 79, 13, 7   # monitor glass: 6 readout rows, a blank row, the meter row
PX, PY, PW, PH = 33, 55, 7, 3    # small screen glass: run indicator (3 x 3), gap, meter, gap, meter
EXTRA = ["MMDD.LLMD.MD.", ".............", "MMM.MD.MMMDD.", "M.D..........", "DDD.LMMD.MMDD", ".............",
         "M............", "MD.LLMMDD.MMD", ".............", "MDD.MMDD.LMD.", ".............", "MMMDD.MD.LLMD",
         "............."]
rgb = lambda h: np.array([h >> 16, h >> 8 & 255, h & 255], float)
INK = {"M": rgb(0x429ED7), "D": rgb(0x3780C5), "L": rgb(0x4DC3E3)}
LOW, HIGH, SHINE, TRACK = rgb(0x30B029), rgb(0x47C234), rgb(0x77D13F), rgb(0x667685)  # all from the texture
PAPERS = (rgb(0x16181F), rgb(0x1F222A))
# The M3 circular progress indicator in 3 x 3 pixels: the 8 pixels around the centre, clockwise from the top left.
AROUND = [(0, 0), (0, 1), (0, 2), (1, 2), (2, 2), (2, 1), (2, 0), (1, 0)]


def readout_strip():
    art = TEX[SY:SY + SH, SX:SX + SW, :3]
    strip = np.full((SH + len(EXTRA), SW, 3), -1.0)
    ink = art.max(axis=2) > 100
    strip[:SH][ink] = art[ink]
    for j, row in enumerate(EXTRA):
        assert len(row) == SW
        for i, c in enumerate(row):
            if c != ".":
                strip[SH + j, i] = INK[c]
    return strip


STRIP = readout_strip()
PAPER = np.array([[PAPERS[j % 2]] * SW for j in range(SH + 1)])
TEX_TODAY = TEX.copy()
DARK[SY:SY + SH + 1, SX:SX + SW, :3] = 0    # no power: black glass (lead, 2026-12-07)
DARK[PY:PY + PH, PX:PX + PW, :3] = 0
LIGHTS = LIT[..., 3] > 0
OFF = TEX.copy()            # the texture with its lights off, from the mod's own dark texture
OFF[LIGHTS] = DARK[LIGHTS]
MONITOR_TRACK = TEX[SY + SH, SX:SX + SW, :3].copy()
MONITOR_TRACK[:4] = TRACK   # the artist's bar is green there

# The two screens are drawn Z times finer than the texture, so a row or the edge of a meter can stand between two
# texture pixels. The marks keep the size and the colours of the texture pixels. In the game these are quads.
Z = 24
fine = lambda a: np.repeat(np.repeat(a, Z, 0), Z, 1)
STRIP_INK = np.repeat(np.repeat(np.maximum(STRIP, 0), Z, 0), Z, 1)
STRIP_ON = np.repeat(np.repeat((STRIP[..., :1] >= 0).astype(float), Z, 0), Z, 1)
MARKS = fine(TEX[PY:PY + PH, PX:PX + 3, :3])


def cover(a, b, n):
    """How much of each fine cell of n texture pixels lies between a and b (in texture pixels)."""
    x = np.arange(n * Z)
    return np.clip(np.minimum(b * Z, x + 1) - np.maximum(a * Z, x), 0, 1)


def shine(n, run, t):
    """How strongly the light of a running meter shows along a meter of n pixels."""
    at = (np.arange(n * Z) + .5) / (n * Z)
    return run * np.exp(-((at - (-.4 + 1.8 * (t / WAVE % 1))) / .16) ** 2)


def meter_ink(n, low, run, t):
    ink = np.where((np.arange(n * Z) < low * Z)[:, None], LOW, HIGH)
    return ink + (SHINE - ink) * shine(n, run, t)[:, None]


def small_meter(value, run, t):
    """A vertical meter of 3 pixels, top first."""
    on = cover(0, value * PH, PH)[:, None]
    return (TRACK + (meter_ink(PH, 1, run, t) - TRACK) * on)[::-1]


def monitor_meter(value, run, t):
    """The monitor's bar as an M3 progress bar: the fill, a gap of one pixel, the track, a stop mark."""
    out, fill = np.repeat(PAPER[SH], Z, 0), value * SW
    for a, b, ink in ((fill + min(fill, 1), SW - 1, np.repeat(MONITOR_TRACK, Z, 0)), (SW - 1, SW, HIGH),
                      (0, fill, meter_ink(SW, 2, run, t))):
        out = out + (ink - out) * cover(a, b, SW)[:, None]
    return out


def glide(t):
    """How far the readout moved after t seconds of work: it starts softly, then keeps one speed."""
    return SPEED * (t * t / (2 * RAMP) if t < RAMP else t - RAMP / 2)


def settle(at, t):
    """From its full speed at row `at` softly to a stop on the first rows, t seconds after the work ended."""
    way = math.ceil((at + 3) / len(STRIP)) * len(STRIP) - at
    u = min(t / SETTLE, 1)
    return at + way * (3 * u * u - 2 * u ** 3) + SPEED * SETTLE * (u ** 3 - 2 * u * u + u)


def run_ring(t):
    """The run indicator: an arc that turns, and grows and shrinks on the standard curve. It repeats after 4 s."""
    out = np.array([[PAPERS[j % 2]] * 3 for j in range(3)])
    k = math.floor(t / RING)
    u = t / RING - k
    base = 6 * k + 1.5 * t
    a, b = base + 6 * STANDARD((u - .5) * 2), base + 1.5 + 6 * STANDARD(u * 2)
    for i, (y, x) in enumerate(AROUND):
        arc = sum(max(0, min(b, n + 1) - max(a, n)) for n in range(i + 8 * (int(a) // 8 - 1), int(b) + 2, 8))
        track = out[y, x] + (INK["D"] - out[y, x]) * .3
        out[y, x] = track + (INK["L"] - track) * min(arc, 1)
    return out


def screens(s):
    """The monitor and the small screen of one moment. s: seq, syn, shown (the three meters, 0 to 1), run_seq, run_syn,
    run (0 or 1, eased), t (seconds of work), pt (seconds of the pulse) and rows (how far the readout moved)."""
    mon = fine(PAPER)
    n = (SH - 1) * Z            # the row above the meter stays blank, as the artist drew it
    first, part = divmod(s["rows"] * Z, 1)
    a, b = ((np.arange(n) + int(first) + k) % len(STRIP_ON) for k in (0, 1))
    on = STRIP_ON[a] * (1 - part) + STRIP_ON[b] * part
    mon[:n] = mon[:n] * (1 - on) + STRIP_INK[a] * STRIP_ON[a] * (1 - part) + STRIP_INK[b] * STRIP_ON[b] * part
    mon[SH * Z:] = monitor_meter(s["shown"], s["run"], s["t"])
    pan = fine(np.array([[PAPERS[j % 2]] * PW for j in range(PH)]))
    pan[:, :3 * Z] = MARKS + (fine(run_ring(s["t"])) - MARKS) * s["run"]
    pan[:, 4 * Z:5 * Z] = small_meter(s["seq"], s["run_seq"], s["t"])[:, None]
    pan[:, 6 * Z:7 * Z] = small_meter(s["syn"], s["run_syn"], s["t"])[:, None]
    return mon, pan


IDLE = dict(seq=0, syn=0, shown=0, run_seq=0, run_syn=0, run=0, t=0, pt=0, rows=0)
IDLE_SCREENS = screens(IDLE)
STOPPED_SCREENS = screens(dict(IDLE, seq=.62, shown=.62))  # a job that stopped partway keeps its meter (lead, 2026-12-07)
assert np.allclose(IDLE_SCREENS[0][::Z, ::Z][:SH], TEX[SY:SY + SH, SX:SX + SW, :3]), "an idle readout must be the artist's own"
LOAD = 1.2                  # guess: after a power cut the meters load from empty to the kept progress


def mid_run(t):
    """A loop in the middle of a run: both jobs work, and at the real speed no meter moves in 4 s."""
    return dict(seq=.62, syn=.3, shown=.62, run_seq=1, run_syn=1, run=1, t=t, pt=t - LOAD, rows=SPEED * (t - RAMP / 2) + len(STRIP))


# One short run of each job, for the meter clip: (start, end) in seconds. They overlap, as the machine allows.
SEQ, SYN, STORY = (1., 8.), (4., 11.), 13.


def story(t):
    def job(span):
        a, b = span
        value = min(max((t - a) / (b - a), 0), 1) * (1 - STANDARD((t - b - DONE_HOLD) / DRAIN))
        return value, STANDARD((t - a) / VALUE) * (1 - STANDARD((t - b) / VALUE))
    (seq, run_seq), (syn, run_syn) = job(SEQ), job(SYN)
    swap = SEQ[1] + DONE_HOLD   # the monitor shows the first job that runs, as the hover box does
    shown = seq if t < swap else 1 + (syn - 1) * STANDARD((t - swap) / DRAIN) if t < SYN[1] else syn
    start, end = SEQ[0], SYN[1]
    run = STANDARD((t - start) / VALUE) * (1 - STANDARD((t - end) / VALUE))
    w = max(t - start, 0)
    rows = glide(w) if t < end else settle(glide(end - start), t - end)
    return dict(seq=seq, syn=syn, shown=shown, run_seq=run_seq, run_syn=run_syn, run=run, t=w, pt=w, rows=rows)


def story_label(t):
    pct = lambda span: int(100 * min(max((t - span[0]) / (span[1] - span[0]), 0), 1))
    text = [f"{n} {pct(j)} %" for n, j in (("Sequencing", SEQ), ("Synthesis", SYN)) if j[0] <= t < j[1] + DONE_HOLD]
    return ", ".join(text) or "Idle"


def pulse(s):
    """Starts and ends at full brightness, so the glow does not jump when work starts or stops."""
    return 1 - s["run"] * (1 - PULSE_LOW) * (.5 - .5 * math.cos(math.tau * s["pt"] / PULSE))


# ---- turn-off and power-up, on the standard curve. Each part starts before the one before it ends ----
FADE = .5                   # guess: the housing and the lamps fade between lit and dark
CLOSE, NARROW_AT, NARROW, DOT_AT, DOT = .35, .25, .35, .5, .2   # off: picture to line, line to dot, dot fades
TURN_OFF = DOT_AT + DOT
WIDEN, OPEN_AT, OPEN = .35, .25, .5                             # on: dot to line, line to picture
TURN_ON = OPEN_AT + OPEN


def squeeze(pictures, tall, wide, light):
    """Both screens with the picture at `tall` of its height. At 0 it is a line, at `wide` of the width."""
    out = []
    for pic in pictures:
        h, w = pic.shape[0] // Z, pic.shape[1] // Z
        high, broad = 1 + (h - 1) * tall, 1 + (w - 1) * wide
        y = ((np.arange(h * Z) + .5) / Z - h / 2) / high * h + h / 2
        src = pic[np.clip((y * Z).astype(int), 0, h * Z - 1)]
        line = INK["L"] + (rgb(0xB6EDE4) - INK["L"]) * (1 - wide) ** 2
        src = src + (line - src) * (1 - tall) ** 2
        mask = cover((h - high) / 2, (h + high) / 2, h)[:, None] * cover((w - broad) / 2, (w + broad) / 2, w)[None]
        out.append(src * mask[..., None] * light)
    return out


def turn_off(t, pictures):
    return squeeze(pictures, 1 - STANDARD(t / CLOSE), 1 - STANDARD((t - NARROW_AT) / NARROW), 1 - STANDARD((t - DOT_AT) / DOT))


def turn_on(t):
    return squeeze(IDLE_SCREENS, STANDARD((t - OPEN_AT) / OPEN), STANDARD(t / WIDEN), STANDARD(t / .1))


def resumed(t):
    """t seconds after the screens are open: the meters load from empty to the kept progress, and the job goes on."""
    s, load = mid_run(t), STANDARD(t / LOAD)
    for k in ("seq", "syn", "shown"):
        s[k] *= load
    s["rows"], s["pt"] = glide(t), max(t - LOAD, 0)     # the pulse waits until the meters are loaded
    s["run"] = STANDARD(t / VALUE)
    s["run_seq"] = s["run_syn"] = STANDARD((t - LOAD) / VALUE)
    return s


# ---- geometry (Bedrock X is mirrored) ----
def rot(deg):
    x, y, z = np.radians(deg)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def faces(door):
    out = []
    for b in GEO["bones"]:
        for c in b.get("cubes", []):
            (ox, oy, oz), (sx, sy, sz), f = c["origin"], c["size"], c.get("inflate", 0)
            x0, x1, y0, y1, z0, z1 = -(ox + sx) - f, -ox + f, oy - f, oy + sy + f, oz - f, oz + sz + f
            geom = {"north": ((x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)),
                    "south": ((x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)),
                    "east": ((x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)),
                    "west": ((x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)),
                    "up": ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)),
                    "down": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1))}
            for name, uv in c["uv"].items():
                (u, v), (w, h) = uv["uv"], uv["uv_size"]
                if name in ("up", "down"):
                    u, v, w, h = u + w, v + h, -w, -h
                p, r, d = (np.array(a, float) for a in geom[name])
                if c.get("rotation"):
                    q = np.array(c.get("pivot", [0, 0, 0]), float) * [-1, 1, 1]
                    m = rot(np.array(c["rotation"]) * [-1, -1, 1])
                    p, r, d = m @ (p - q) + q, m @ r, m @ d
                if b["name"] == "Door" and door:
                    q = np.array(b["pivot"], float) * [-1, 1, 1]
                    m = rot([0, door, 0])
                    p, r, d = m @ (p - q) + q, m @ r, m @ d
                out.append((p / 16, r / 16, d / 16, (u, v, w, h)))
    return out


def face_shade(n):
    a = np.abs(n)
    k = int(np.argmax(a))
    return (0.6, 1.0 if n[1] > 0 else 0.5, 0.8)[k]


class View:
    """One camera. It rasterises once to a weight for each pair of pixel and texel. Each frame is then a sum."""

    def __init__(self, eye, at, fov, size, door=0, ss=3):
        self.size, self.ss = size, ss
        W, H = size[0] * ss, size[1] * ss
        eye, at = np.array(eye, float), np.array(at, float)
        f = (at - eye) / np.linalg.norm(at - eye)
        r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r)
        u = np.cross(r, f)
        k = math.tan(math.radians(fov) / 2)
        X = ((np.arange(W) + .5) / W * 2 - 1) * k * W / H
        Y = (1 - (np.arange(H) + .5) / H * 2) * k
        dirs = f + X[None, :, None] * r + Y[:, None, None] * u
        self.dirs = dirs
        z = np.full((H, W), np.inf)
        self.uv = np.full((H, W), -1, np.int32)
        self.shade = np.zeros((H, W))
        for p, a, b, (tu, tv, tw, th) in faces(door):
            n = np.cross(b, a); L = np.linalg.norm(n)
            if L < 1e-9:
                continue
            n /= L
            pts = np.array([p, p + a, p + a + b, p + b]) - eye
            if (pts @ f).min() < .05:
                box = (0, W, 0, H)
            else:
                sx = ((pts @ r) / (pts @ f) / (k * W / H) + 1) / 2 * W
                sy = (1 - (pts @ u) / (pts @ f) / k) / 2 * H
                box = (max(int(sx.min()) - 1, 0), min(int(sx.max()) + 2, W), max(int(sy.min()) - 1, 0), min(int(sy.max()) + 2, H))
            x0, x1, y0, y1 = box
            if x1 <= x0 or y1 <= y0:
                continue
            dd = dirs[y0:y1, x0:x1]
            den = dd @ n
            with np.errstate(divide="ignore", invalid="ignore"):
                t = ((p - eye) @ n) / den
            t = np.where(np.isfinite(t), t, -1)
            h = eye + dd * t[..., None] - p
            s, q = h @ a / (a @ a), h @ b / (b @ b)
            ok = (t > .05) & (s >= 0) & (s < 1) & (q >= 0) & (q < 1) & (t < z[y0:y1, x0:x1] - 1e-6)
            if not ok.any():
                continue
            lo, hi = sorted((tu, tu + tw)); U = np.clip(np.floor(tu + s * tw), lo, hi - 1).astype(int)
            lo, hi = sorted((tv, tv + th)); V = np.clip(np.floor(tv + q * th), lo, hi - 1).astype(int)
            U, V = U.clip(0, 127), V.clip(0, 127)
            ok &= TEX[V, U, 3] > 25
            ids, start = V * 128 + U, 16384
            for gx, gy, gw, gh in ((SX, SY, SW, SH + 1), (PX, PY, PW, PH)):  # the fine cells of the two screens
                fx, fy = (np.floor((c - o) * Z).astype(int) for c, o in ((tu + s * tw, gx), (tv + q * th, gy)))
                glass = (U >= gx) & (U < gx + gw) & (V >= gy) & (V < gy + gh)
                ids = np.where(glass, start + fy.clip(0, gh * Z - 1) * gw * Z + fx.clip(0, gw * Z - 1), ids)
                start += gw * gh * Z * Z
            z[y0:y1, x0:x1][ok] = t[ok]
            self.uv[y0:y1, x0:x1][ok] = ids[ok]
            nn = n if n @ f < 0 else -n
            self.shade[y0:y1, x0:x1][ok] = face_shade(nn)
        # ground and sky behind the machine
        with np.errstate(divide="ignore", invalid="ignore"):
            t = -eye[1] / dirs[..., 1]
        g = (dirs[..., 1] < -1e-6)
        wx, wz = eye[0] + dirs[..., 0] * t, eye[2] + dirs[..., 2] * t
        wx, wz = np.where(g, wx, 0), np.where(g, wz, 0)
        tx, ty = (np.floor(wx * 16 + 8) % 16).astype(int), (np.floor(wz * 16 + 8) % 16).astype(int)
        stone = (np.abs(wx) < 6.5) & (wz > -8.5) & (wz < 4.5)
        self.ground = np.where(stone[..., None], STONE[ty, tx], GRASS[ty, tx])
        self.is_ground = g
        # distant grass blends to its mean, as mipmaps do
        far = np.clip((t - 8) / 14, 0, 1)[..., None] * ~stone[..., None]
        self.ground = np.where(g[..., None], self.ground * (1 - far) + GRASS.mean((0, 1)) * far, 0)
        e = np.clip(dirs[..., 1] / np.linalg.norm(dirs, axis=2) / .5, 0, 1)[..., None]
        self.sky = {"day": np.array([184, 210, 255.]) * (1 - e) + np.array([121, 166, 255.]) * e,
                    "night": np.array([9, 10, 16.]) * (1 - e) + np.array([4, 4, 9.]) * e}
        self.back = {w: self.down(np.where(self.is_ground[..., None], self.ground * LIGHT[w], self.sky[w])
                                  * (self.uv < 0)[..., None]) for w in LIGHT}
        self.hit = self.uv >= 0
        ys, xs = np.nonzero(self.hit)
        key = (ys // ss * size[0] + xs // ss).astype(np.int64) * 2 ** 18 + self.uv[ys, xs]
        key, where = np.unique(key, return_inverse=True)
        self.weight = np.bincount(where, self.shade[ys, xs]) / ss ** 2
        self.pixel, self.texel = key // 2 ** 18, key % 2 ** 18

    def down(self, a):
        s = self.ss
        return a.reshape(a.shape[0] // s, s, a.shape[1] // s, s, -1).mean((1, 3))

    def frame(self, when, pictures=None, alpha=1., power=1., today=False):
        """pictures: the two screens, None for black glass. alpha: the pulse. power: 0 is the dark texture, 1 the lit one.
        today: the glow fades over the mod's texture with its painted lights, not over unlit lights."""
        base = TEX_TODAY if today else DARK + (OFF - DARK) * power
        lit = base[..., :3] * LIGHT[when]
        a = (LIGHTS * alpha * power)[..., None]
        parts = [(lit * (1 - a) + GLOW[..., :3] * a).reshape(-1, 3)]
        for k, (x, y, w, h) in enumerate(((SX, SY, SW, SH + 1), (PX, PY, PW, PH))):
            under = fine(TEX_TODAY[y:y + h, x:x + w, :3] * LIGHT[when]) if today else np.zeros((h * Z, w * Z, 3))
            parts.append((under if pictures is None else under * (1 - alpha) + pictures[k] * alpha).reshape(-1, 3))
        lit, n = np.concatenate(parts), self.size[0] * self.size[1]
        c = np.stack([np.bincount(self.pixel, lit[self.texel, k] * self.weight, n) for k in range(3)], 1)
        c = c.reshape(self.size[1], self.size[0], 3) + self.back[when]
        return Image.fromarray(np.clip(c, 0, 255).round().astype(np.uint8))


# Lightmap colours. Night is measured from the in-game capture f14_t7_working_midnight.
LIGHT = {"day": np.array([1., 1., 1.]), "night": np.array([.28, .28, .50])}


def work(view, when, s, today=False):
    return view.frame(when, screens(s), pulse(s), today=today)


CUT, BACK = 2., 4.5         # the clip of a power cut: the power fails, then it is back
CYCLE = BACK + TURN_ON + LOOP


def power_cycle(view, when, t):
    """Works until CUT. The housing and the lamps fade. The two screens turn off, and on again after BACK."""
    if t < CUT - 1e-9:
        return work(view, when, mid_run(t))
    if t < BACK - 1e-9:
        last, u = mid_run(CUT), t - CUT
        light = pulse(last) + (1 - pulse(last)) * STANDARD(u / CLOSE)   # the line is bright at any point of the pulse
        return view.frame(when, [p * light for p in turn_off(u, screens(last))], power=1 - STANDARD(u / FADE))
    if t < BACK + TURN_ON - 1e-9:
        return view.frame(when, turn_on(t - BACK), power=STANDARD((t - BACK) / FADE))
    return work(view, when, resumed(t - BACK - TURN_ON))


def power_label(t):
    if t < CUT - 1e-9:
        return "Sequencing 62 %, Synthesis 30 %"
    if t < BACK - 1e-9:
        return "No power"
    return "Power is back" if t < BACK + TURN_ON + LOAD else "Sequencing 62 %, Synthesis 30 %"


def slow_time(t):
    """The two changes of the power cycle at a quarter of the speed, one after the other."""
    t /= 4
    return CUT - .1 + t if t < 1 else BACK - .1 + t - 1


# ---- outputs ----
def main(out):
    import base64, io, subprocess
    from PIL import ImageDraw, ImageFont
    font = ImageFont.truetype("segoeui.ttf", 24)

    def label(im, text):
        d = ImageDraw.Draw(im)
        d.rectangle((0, 0, d.textlength(text, font=font) + 24, 40), fill=(12, 16, 22))
        d.text((12, 3), text, font=font, fill=(235, 242, 248))
        return im

    def movie(name, rows, seconds=LOOP, sound_at=None):
        """rows: rows of (label or function of t, function of t -> image). Writes a loop, returns its path."""
        path = out / f"{name}.mp4"
        sound = [] if sound_at is None else ["-itsoffset", str(sound_at), "-i", str(SRC / "power_down.ogg")]
        pipe = None
        for f in range(round(seconds * FPS)):
            t = f / FPS
            ims = [[label(fn(t), text(t) if callable(text) else text) for text, fn in row] for row in rows]
            w, h = ims[0][0].size
            sheet = Image.new("RGB", (w * len(ims[0]), h * len(ims)))
            for j, row in enumerate(ims):
                for i, im in enumerate(row):
                    sheet.paste(im, (w * i, h * j))
            if pipe is None:
                pipe = subprocess.Popen(
                    ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "%dx%d" % sheet.size,
                     "-r", str(FPS), "-i", "-", *sound, "-c:v", "libx264", "-crf", "20", "-preset", "medium",
                     "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(path)], stdin=subprocess.PIPE)
            pipe.stdin.write(sheet.tobytes())
        pipe.stdin.close()
        if pipe.wait():
            raise SystemExit("ffmpeg failed")
        print(path.name, flush=True)
        return path

    def still(view, when, pictures, power=1.):
        im = view.frame(when, pictures, power=power)
        return lambda t: im.copy()

    big, times = (960, 540), ("night", "day")
    front = View((.9, 1.75, -3.3), (-.42, .86, .2), 42, (640, 360))
    wide = View((.9, 1.75, -3.3), (-.42, .86, .2), 42, big)
    door = View((1.1, 1.75, -3.35), (-.6, .88, .2), 44, big, door=90)
    close = View((.25, 1.45, -1.35), (0, 1.2, .2), 42, big)
    panel = View((.3, 1.0, -1.35), (-.02, .36, -.22), 36, big)

    meters = movie("sequencer_meters", [[(lambda t, w=w: f"{story_label(t)} ({w})", lambda t, w=w, v=v: work(v, w, story(t)))
                                         for v in (close, panel)] for w in times], STORY)
    states = movie("sequencer_glow_states", [[
        (f"No power, {w}", still(front, w, None, 0.)), (f"Idle, {w}", still(front, w, IDLE_SCREENS)),
        (f"Stopped at 62 %, {w}", still(front, w, STOPPED_SCREENS)),
        (f"Working, {w}", lambda t, w=w: work(front, w, mid_run(t)))] for w in times])
    power = movie("sequencer_power_cycle", [[(lambda t, w=w: f"{power_label(t)} ({w})", lambda t, w=w, v=v: power_cycle(v, w, t))
                                             for w in times] for v in (wide, close, panel)], CYCLE, CUT)
    slow = movie("sequencer_power_cycle_slow", [[
        (lambda t, w=w: f"1/4 speed: {power_label(slow_time(t))} ({w})", lambda t, w=w, v=v: power_cycle(v, w, slow_time(t)))
        for w in times] for v in (close, panel)], 13)
    inside = movie("sequencer_glow_door_open", [[(f"Working, door open, {w}", lambda t, w=w: work(door, w, mid_run(t)))
                                                 for w in times]])
    under = movie("sequencer_pulse_base_compare", [[
        (f"Pulse over today's texture, {w}", lambda t, w=w: work(close, w, mid_run(t), today=True)),
        (f"Pulse over unlit lights, {w}", lambda t, w=w: work(close, w, mid_run(t)))] for w in times])

    def sheet(cells, gap=24):
        h, w = cells[0].shape[:2]
        im = Image.new("RGB", ((w + gap) * len(cells) + gap, h + 2 * gap), (70, 76, 84))
        for k, c in enumerate(cells):
            im.paste(Image.fromarray(c.round().astype(np.uint8)), (gap + k * (w + gap), gap))
        buf = io.BytesIO(); im.save(buf, "PNG")
        return uri(buf.getvalue(), "image/png")

    uri = lambda b, t: f"data:{t};base64," + base64.b64encode(b).decode()
    vid = lambda p, alt: (f'<video src="{uri(p.read_bytes(), "video/mp4")}" autoplay loop muted playsinline controls '
                          f'aria-label="{alt}"></video>')
    steps = [0, .1, .25, .5, .75, .9, 1]
    at = lambda p: screens(dict(IDLE, seq=p, syn=1 - p, shown=p, run=1, t=.3 + steps.index(p) * .5))
    (out / "sequencer_glow_mockup.html").write_text(f"""<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Sequencer screens and glow mock-up (D517)</title>
<style>body{{margin:0 auto;max-width:1280px;padding:24px 16px 64px;background:#11161d;color:#dfe7ee;font:16px/1.5 "Segoe UI",system-ui,sans-serif}}
h1{{font-size:26px;margin:0 0 4px}}h2{{font-size:19px;margin:36px 0 4px}}p{{margin:4px 0 12px;max-width:75ch;color:#b4c1cd}}
video,img{{width:100%;display:block;border-radius:4px;margin-bottom:12px}}img{{image-rendering:pixelated}}
table{{border-collapse:collapse;width:100%}}td,th{{text-align:left;padding:6px 12px 6px 0;border-bottom:1px solid #2a3541;vertical-align:top}}</style>
<h1>Sequencer screens and glow</h1>
<p>Mock-up of D517, the meters, the turn-off and the power-up, drawn by script from the mod's model, textures and glow map at 370ecac2.
Not an in-game capture.</p>
<h2>The green bars are meters</h2>
<table><tr><th>Bar<th>Shows<th>When it moves
<tr><td>Small screen, left<td>Sequencing progress<td>A sample goes onto the drive
<tr><td>Small screen, right<td>Synthesis progress<td>The DNA goes into an empty test tube
<tr><td>Monitor, bottom<td>The job that runs, the same number as "Working NN %" in the hover box<td>With both jobs running, it shows sequencing first</table>
<p style="margin-top:12px">One run of each job, shortened to {SEQ[1] - SEQ[0]:.0f} s. They overlap, because the Sequencer can do both at once.
A base synthesis takes 10 minutes in the game, so there the bars creep. A light that passes along the fill shows which job runs.</p>
{vid(meters, "The meters fill during one sequencing run and one synthesis run")}
<p>The meters at 0, 10, 25, 50, 75, 90 and 100 %. On the small screen the right bar shows the opposite value.
The edge of the fill can stand between two texture pixels, so a bar of three pixels still shows each percent.</p>
<img src="{sheet([at(p)[0] for p in steps])}" alt="Monitor at seven values"><img src="{sheet([at(p)[1] for p in steps])}" alt="Small screen at seven values">
<h2>The states</h2><p>No power: both screens black. Idle: lit and still, meters empty.
Stopped partway, with power: lit and still, and the meters keep the progress. Working: the readout scrolls and the whole glow pulses.
The glow has no bloom and throws no light on the floor (D355).</p>{vid(states, "No power, idle, stopped partway and working, at night and by day")}
<h2>The power fails and comes back</h2><p>Off: the housing and the lamps fade to dark in {FADE} s. On both screens the picture closes to a line,
the line to a dot, and the glass is black after {TURN_OFF:.1f} s. The mod's power-down sound starts at the cut: unmute to hear it.</p>
<p>On: the housing and the lamps fade in. A dot opens to a line and the line to the picture in {TURN_ON:.2f} s, with empty meters. Then each meter
loads up to the progress that its job had, in {LOAD} s, and the job goes on from there.</p>{vid(power, "The Sequencer loses power, gets it back, and its meters load to the kept progress")}
<p>Both changes at a quarter of the speed.</p>{vid(slow, "Turn-off and power-up at a quarter of the speed")}
<h2>The whole glow pulses</h2><p>The rack indicators and the tube liquid pulse with the two screens.</p>{vid(inside, "Working Sequencer with its door open")}
<h2>What sits under the pulse</h2><p>The renderer fades the glow mask over the block texture, and that texture has the lit screen painted in. Left: the old
readout shows through the moving one, and by day the lamps do not pulse. Right, and in every other picture here: the lights
under the mask are off.</p>{vid(under, "Pulse over the current texture beside pulse over unlit lights")}
<h2>Material 3</h2><table><tr><th>Part<th>Rule used<th>Here
<tr><td>Monitor meter<td>Progress indicator: fill, gap, track, stop mark<td>One pixel each for the gap and the stop mark
<tr><td>Run indicator, small screen<td>Circular progress indicator: a round track, an arc that turns, grows and shrinks<td>The 8 pixels around a centre, one cycle every {RING:.1f} s. Idle, the artist's blue marks come back
<tr><td>Readout<td>Soft start and stop<td>It glides at {SPEED:.0f} rows a second, between the texture pixels too
<tr><td>Meter that changes job<td>Standard curve<td>{DRAIN} s
<tr><td>Meter that empties, turn-off<td>Standard curve. Each part starts before the last one ends<td>{DRAIN} s and {TURN_OFF:.1f} s
<tr><td>Power-up<td>Standard curve<td>{TURN_ON:.2f} s, then {LOAD} s
<tr><td>Corners<td>Not used<td>A screen of 7 x 3 pixels has no room for round corners</table>
<h2>Values</h2><table><tr><th>Value<th>Here<th>Source
<tr><td>Pulse<td>{PULSE:.0f} s, {PULSE_LOW:.0%} to 100 %<td>The time is D517. The range is the Fossil Processor's
<tr><td>Standard curve<td>From the mod's Easing class<td>F1.4 "Screen motion"
<tr><td>Both screens with no power<td>Black<td>Lead, 2026-12-07
<tr><td>A job that stopped partway<td>Its meter keeps the progress<td>Lead, 2026-12-07
<tr><td>Power comes back<td>The meters load from empty to the kept progress<td>Lead, 2026-12-07. The times are guesses
<tr><td>Readout speed, light on the meters, turn-off length, full meter holds {DONE_HOLD} s<td>As shown<td>Guesses</table></html>""", encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[3]))
