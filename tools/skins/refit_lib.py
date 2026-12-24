"""Geometry, texel maps and pictures for refit.py (D809). Not run on its own.

A refit is one texel map per pair of models: for each texel of the drawn model, the texel of the source
skin that it copies. The same map moves every layer, so layers stay in register and no colour is mixed.

Paint is laid in cells of 4 x 4 texels (one model unit). Every cube keeps three index lists, one per local
axis: cell i of the drawn cube copies cell list[i] of the source cube. All six faces of the cube use the same
three lists, so a marking runs on over the cube edges as it does on the source. Where two cubes differ in size,
whole rows of cells are left out or doubled where the paint is plainest.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.dont_write_bytecode = True
sys.path.append(str(Path(__file__).resolve().parents[1] / "dcm2bb"))
from reproject import FACE_NORMAL, face_corners, rot_about  # noqa: E402

SIZE = 1024
CELL = 4
# face: (local axis along u, its direction, local axis along v, its direction)
AXES = {"north": (0, -1, 1, -1), "south": (0, 1, 1, -1), "east": (2, -1, 1, -1), "west": (2, 1, 1, -1),
        "up": (0, 1, 2, 1), "down": (0, 1, 2, -1)}


# ---------------------------------------------------------------- models

def _box_uv(u, v, size):
    w, h, d = np.floor(size)
    return {"east": [u, v + d, u + d, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h],
            "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
            "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
            "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d]}


def load_geo(path):
    """Cubes of a Bedrock .geo.json in the axes of Blockbench (x turned round)."""
    xf, cubes = {}, {}
    for bone in json.loads(Path(path).read_text(encoding="utf8"))["minecraft:geometry"][0]["bones"]:
        px, py, pz = bone.get("pivot", [0, 0, 0])
        rx, ry, rz = bone.get("rotation", [0, 0, 0])
        parent = xf.get(bone.get("parent"), (np.eye(3), np.zeros(3)))
        xf[bone["name"]] = here = rot_about(*parent, [-px, py, pz], [-rx, -ry, rz])
        for i, c in enumerate(bone.get("cubes", [])):
            R, t = here
            if "rotation" in c:
                (px, py, pz), (rx, ry, rz) = c["pivot"], c["rotation"]
                R, t = rot_about(R, t, [-px, py, pz], [-rx, -ry, rz])
            (ox, oy, oz), size = c["origin"], np.array(c["size"], float)
            lo = np.array([-(ox + size[0]), oy, oz])
            if isinstance(c["uv"], list):
                uv = _box_uv(*c["uv"], size)
                if c.get("mirror", bone.get("mirror")):
                    uv = {d: [u2, v1, u1, v2] for d, (u1, v1, u2, v2) in uv.items()}
                    uv["east"], uv["west"] = uv["west"], uv["east"]
            else:
                uv = {}
                for d, f in c["uv"].items():
                    (u, v), (w, h) = f["uv"], f["uv_size"]
                    uv[d] = [u + w, v + h, u, v] if d in ("up", "down") else [u, v, u + w, v + h]
            grow = c.get("inflate", 0)
            cubes[bone["name"] + (f"#{i}" if i else "")] = dict(R=R, t=t, lo=lo - grow, hi=lo + size + grow, uv=uv)
    return cubes


def load_bbmodel(path):
    doc = json.loads(Path(path).read_text(encoding="utf8"))
    groups = {g["uuid"]: g for g in doc.get("groups", [])}
    elements = {e["uuid"]: e for e in doc["elements"]}
    cubes = {}

    def walk(children, R, t, bone):
        for k in children:
            if isinstance(k, dict):
                g = groups.get(k["uuid"], k)
                walk(k["children"], *rot_about(R, t, g["origin"], g.get("rotation", [0] * 3)), g["name"])
            elif elements[k].get("type", "cube") == "cube":
                e = elements[k]
                Re, te = rot_about(R, t, e["origin"], e.get("rotation", [0] * 3))
                grow = e.get("inflate", 0)
                assert bone not in cubes, bone
                cubes[bone] = dict(R=Re, t=te, lo=np.array(e["from"], float) - grow, hi=np.array(e["to"], float) + grow,
                                   uv={d: f["uv"] for d, f in e["faces"].items() if f.get("texture") is not None})
    walk(doc["outliner"], np.eye(3), np.zeros(3), None)
    return cubes


def rect(cube, d):
    """UV rectangle of a face in texels: x1, y1, x2, y2 (x2 < x1 when the face is turned round)."""
    q = np.array(cube["uv"][d], float) * SIZE / 256
    assert np.allclose(q, q.round(), atol=.02), (d, q)
    return q.round().astype(int)


def span(a, b):
    """Texels from a to b in face direction, the cell of each, its place in the cell, the count of cells."""
    lo, hi = min(a, b), max(a, b)
    p = np.arange(lo, hi)
    first, count = lo // CELL, -(-hi // CELL) - lo // CELL
    if a <= b:
        return p, p // CELL - first, p % CELL, count
    return p[::-1], (count - 1 - (p // CELL - first))[::-1], (p % CELL)[::-1], count


def texels(cube, d):
    q = rect(cube, d)
    return np.ix_(span(q[1], q[3])[0] % SIZE, span(q[0], q[2])[0] % SIZE)


class Model:
    """Cubes, and per face which texels are not inside another cube in the rest pose. `hide` lists sets of cubes
    that are never drawn together (the crest of the other sex)."""

    def __init__(self, cubes, variants=(lambda n: True,)):
        self.cubes, self.visible, self.variants = cubes, {}, variants
        for shown in variants:
            part = {n: e for n, e in cubes.items() if shown(n)}
            for n, e in part.items():
                for d, pts in face_corners(e["lo"], e["hi"]).items():
                    if d in e["uv"]:
                        self._expose(part, n, d, np.array(pts) @ e["R"].T + e["t"])

    def _expose(self, part, n, d, corners):
        q = rect(part[n], d)
        w, h = abs(q[2] - q[0]), abs(q[3] - q[1])
        if not w or not h:
            return
        p, a, b = corners
        j, i = np.mgrid[:h, :w]
        P = p + ((i[..., None] + .5) / w) * (a - p) + ((j[..., None] + .5) / h) * (b - p)
        seen = np.ones((h, w), bool)
        for k, f in part.items():
            if k != n:
                L = (P - f["t"]) @ f["R"]
                seen &= ~np.all((L > f["lo"] + .001) & (L < f["hi"] - .001), axis=2)
        self.visible[n, d] = seen

    def size(self, n):
        """Cells of the cube along its x, y and z axis."""
        out = [0, 0, 0]
        for d in self.cubes[n]["uv"]:
            q = rect(self.cubes[n], d)
            for a, b, k in ((q[0], q[2], AXES[d][0]), (q[1], q[3], AXES[d][2])):
                if a != b:
                    out[k] = max(out[k], span(a, b)[3])
        return out

    def _cells(self, n, d, values):
        q = rect(self.cubes[n], d)
        _, cu, _, nu = span(q[0], q[2])
        _, cv, _, nv = span(q[1], q[3])
        total, count = np.zeros((nv, nu, values.shape[2])), np.zeros((nv, nu, 1))
        np.add.at(total, (cv[:, None], cu[None]), values)
        np.add.at(count, (cv[:, None], cu[None]), 1)
        return (total / count)[::AXES[d][3], ::AXES[d][1]]

    def seen_cells(self, n, d):
        """Share of each cell that shows, rows and columns in the order of the local axes."""
        return self._cells(n, d, self.visible[n, d][..., None].astype(float))[..., 0]

    def paint_cells(self, n, d, skin):
        return self._cells(n, d, skin[texels(self.cubes[n], d)][..., :3] / 255.)


# ---------------------------------------------------------------- the texel map

def fit_axis(T, n, S, m, k, skins):
    """Index list along local axis k: cells of cube n of the drawn model T -> cells of cube m of the source S.

    Equal sizes copy cell for cell. If not, the cheapest list wins (dynamic programming): leaving out or doubling
    a row costs its difference to the plainer neighbour, and what shows on T should show on S too."""
    a, b = T.size(n)[k], S.size(m)[k]
    if a == b:
        return list(range(a))
    if not a or not b:
        return [0] * a
    edge = np.zeros(b + 1)
    edge[[0, -1]] = 9
    seen_s, seen_t = np.zeros(b), np.zeros(a)
    for d, (ku, _, kv, _) in AXES.items():
        if k not in (ku, kv) or (n, d) not in T.visible or (m, d) not in S.visible:
            continue
        def along(x):
            return np.moveaxis(x, 1 if ku == k else 0, 0)
        vs, vt = along(S.seen_cells(m, d)), along(T.seen_cells(n, d))
        if len(vs) != b or len(vt) != a:
            continue
        seen_s += vs.sum(1)
        seen_t += vt.sum(1)
        for skin in skins:
            c = along(S.paint_cells(m, d, skin))
            edge[1:-1] += (np.abs(c[1:] - c[:-1]).mean(2) * np.minimum(vs[1:], vs[:-1])).sum(1) / len(skins)
    top = max(seen_s.max(), seen_t.max(), 1)
    edge[1:-1] /= top
    seen_s, seen_t = seen_s / top, seen_t / top
    plain = np.minimum(edge[1:], edge[:-1])
    best, back = np.full((a, b), 1e9), np.zeros((a, b), int)
    for s in range(b if b > a else 1):
        best[0, s] = .25 * seen_s[:s].sum() + .5 * abs(seen_t[0] - seen_s[s]) + .004 * abs(s - (b - a) / 2)
    for j in range(1, a):
        for s in range(b):
            for step in (1, 2) if b > a else (1, 0):
                p = s - step
                if p < 0 or best[j - 1, p] >= 1e9:
                    continue
                cost = best[j - 1, p] + .5 * abs(seen_t[j] - seen_s[s])
                if step != 1:
                    cost += 6 * plain[s - 1 if step == 2 else s] * max(seen_t[j], .05) + .02
                    if step == 0 and j > 1 and back[j - 1, p] == p:
                        cost += .3      # the same row three times shows
                if cost < best[j, s]:
                    best[j, s], back[j, s] = cost, p
    end = best[-1] + .25 * (seen_s.sum() - np.cumsum(seen_s))
    if b < a:
        end[:-1] = 1e9
    out = [int(end.argmin())]
    for j in range(a - 1, 0, -1):
        out.append(int(back[j, out[-1]]))
    return out[::-1]


def _pick(cells, inside, count, sign, index, a, b, source_count):
    """Source texel for each texel of one face direction, -1 where the index list has none."""
    out = np.full(len(cells), -1)
    lo, hi = min(a, b), max(a, b)
    for i, (c, o) in enumerate(zip(cells, inside)):
        s = index[min(c if sign > 0 else count - 1 - c, len(index) - 1)]
        if s is None:
            continue
        s = min(s, source_count - 1)
        if (sign > 0) != (b > a):
            s = source_count - 1 - s
        out[i] = np.clip((lo // CELL + s) * CELL + o, lo, hi - 1)
    return out


def build_map(T, S, skins, names={}, parts={}, faces={}, skip=lambda n: False):
    """(x, y) of the source texel for every texel of the drawn model, -1 where nothing is copied, and a log.

    names: drawn cube -> source cube with another name. parts: drawn cube -> [(source cube, {axis: index list})],
    the first part that has a cell wins. faces: (cube, face) -> (source cube, face)."""
    mx = np.full((SIZE, SIZE), -1)
    my, shown, log = mx.copy(), np.zeros((SIZE, SIZE), bool), []
    for n, cube in T.cubes.items():
        if skip(n):
            continue
        fitted = []
        for m, given in parts.get(n, [(names.get(n, n), {})]):
            index = [given.get(k) or fit_axis(T, n, S, m, k, skins) for k in range(3)]
            fitted.append((m, index))
            for k in range(3):
                if index[k] != list(range(S.size(m)[k])):
                    log.append(f"{n} <- {m} {'xyz'[k]}: {index[k]} of {S.size(m)[k]}")
        for d in cube["uv"]:
            q = rect(cube, d)
            _, cu, ou, nu = span(q[0], q[2])
            _, cv, ov, nv = span(q[1], q[3])
            if not len(cu) or not len(cv):
                continue
            ku, su, kv, sv = AXES[d]
            normal, end = 3 - ku - kv, -1 if d in ("up", "east", "south") else 0
            X = np.full((len(cv), len(cu)), -1)
            Y = X.copy()
            for m, index in fitted:
                if index[normal] and index[normal][end] is None:
                    continue
                m2, d2 = faces.get((n, d), (m, d))
                if d2 not in S.cubes[m2]["uv"]:
                    continue
                w = rect(S.cubes[m2], d2)
                if w[0] == w[2] or w[1] == w[3]:
                    continue
                x = _pick(cu, ou, nu, su, index[ku], w[0], w[2], span(w[0], w[2])[3])
                y = _pick(cv, ov, nv, sv, index[kv], w[1], w[3], span(w[1], w[3])[3])
                new = (X < 0) & (x[None] >= 0) & (y[:, None] >= 0)
                X, Y = np.where(new, x[None], X), np.where(new, y[:, None], Y)
            # Two faces may share texels: the one that shows wins.
            ix = texels(cube, d)
            seen = T.visible.get((n, d), np.zeros(X.shape, bool))
            put = (X >= 0) & ((mx[ix] < 0) | (seen & ~shown[ix]))
            mx[ix], my[ix] = np.where(put, X % SIZE, mx[ix]), np.where(put, Y % SIZE, my[ix])
            shown[ix] |= seen
    return (mx, my), log


def move(texel_map, skin):
    mx, my = texel_map
    out = np.zeros_like(skin)
    ok = mx >= 0
    out[ok] = skin[my[ok], mx[ok]]
    out[out[..., 3] == 0] = 0
    return out


# ---------------------------------------------------------------- pictures

def load_skin(path):
    im = Image.open(path).convert("RGBA")
    assert im.size == (SIZE, SIZE), path
    return np.asarray(im)


def stack(layers):
    im = Image.new("RGBA", (SIZE, SIZE))
    for layer in layers:
        im.alpha_composite(Image.fromarray(layer))
    return np.array(im)


def view(name):
    """Rows: right, up and toward the camera. The models look along -z."""
    flat = {"left": ((0, 0, 1), (0, 1, 0), (-1, 0, 0)), "right": ((0, 0, -1), (0, 1, 0), (1, 0, 0)),
            "front": ((-1, 0, 0), (0, 1, 0), (0, 0, -1)), "back": ((1, 0, 0), (0, 1, 0), (0, 0, 1)),
            "top": ((0, 0, 1), (-1, 0, 0), (0, 1, 0)), "under": ((0, 0, 1), (1, 0, 0), (0, -1, 0))}
    if name in flat:
        return np.array(flat[name], float)
    toward = np.array({"front left": (-.8, .35, -.8), "front right": (.8, .35, -.8)}[name])
    toward /= np.linalg.norm(toward)
    right = np.cross((0, 1, 0), toward)
    right /= np.linalg.norm(right)
    return np.array([right, np.cross(toward, right), toward])


def render(cubes, skin, name, scale, size=None, look_at=None):
    """Orthographic picture with nearest texels. Without size and look_at the whole model fits."""
    V, faces = view(name), []
    for e in cubes.values():
        for d, pts in face_corners(e["lo"], e["hi"]).items():
            if d in e["uv"]:
                normal = e["R"] @ np.array(FACE_NORMAL[d], float)
                p, a, b = (np.array(pts) @ e["R"].T + e["t"]) @ V.T
                faces.append((p, a - p, b - p, normal, rect(e, d)))
    if size is None:
        corners = np.array([c[:2] for p, a, b, *_ in faces for c in (p, p + a, p + b, p + a + b)])
        lo, hi = corners.min(0), corners.max(0)
        size, centre = tuple(np.ceil((hi - lo) * scale + 8).astype(int)), (lo + hi) / 2
    else:
        centre = (V @ look_at)[:2]
    w, h = size
    depth, out = np.full((h, w), -1e9), np.full((h, w, 3), (120., 160., 200.))
    for p, a, b, normal, q in faces:
        o = np.array([(p[0] - centre[0]) * scale + w / 2, h / 2 - (p[1] - centre[1]) * scale])
        M = np.array([[a[0], b[0]], [-a[1], -b[1]]]) * scale
        if (V @ normal)[2] <= 1e-3 or abs(np.linalg.det(M)) < 1e-6:
            continue
        c = o + np.array([(0, 0), M[:, 0], M[:, 1], M[:, 0] + M[:, 1]])
        x0, y0 = np.maximum(np.floor(c.min(0)), 0).astype(int)
        x1, y1 = np.minimum(np.ceil(c.max(0)) + 1, (w, h)).astype(int)
        if x1 <= x0 or y1 <= y0:
            continue
        Y, X = np.mgrid[y0:y1, x0:x1] + .5
        I = np.linalg.inv(M)
        s = I[0, 0] * (X - o[0]) + I[0, 1] * (Y - o[1])
        t = I[1, 0] * (X - o[0]) + I[1, 1] * (Y - o[1])
        u = np.floor(q[0] + s * (q[2] - q[0]) + (1e-6 if q[2] > q[0] else -1e-6)).astype(int) % SIZE
        v = np.floor(q[1] + t * (q[3] - q[1]) + (1e-6 if q[3] > q[1] else -1e-6)).astype(int) % SIZE
        colour, z = skin[v, u], p[2] + s * a[2] + t * b[2]
        ok = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (colour[..., 3] > 25) & (z > depth[y0:y1, x0:x1] + 1e-4)
        depth[y0:y1, x0:x1][ok] = z[ok]
        out[y0:y1, x0:x1][ok] = colour[ok][:, :3] * (.82 + .18 * normal[1] - .05 * abs(normal[2]))
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))


def write_text(im, xy, text, px=15):
    try:
        font = ImageFont.truetype("segoeui.ttf", px)
    except OSError:
        font = ImageFont.load_default()
    ImageDraw.Draw(im).text(xy, text, fill="white", font=font)


def panel(cubes, skin, width, rows):
    """rows: lists of (label, view, scale, size or None, look_at or None)."""
    pictures = [[(label, render(cubes, skin, v, s, size, at)) for label, v, s, size, at in row] for row in rows]
    height = sum(max(p.height for _, p in row) + 24 for row in pictures)
    out, y = Image.new("RGB", (width, height), (30, 30, 34)), 0
    for row in pictures:
        x = 0
        for label, p in row:
            write_text(out, (x + 3, y + 1), label, 13)
            out.paste(p, (x, y + 20))
            x += p.width + 6
        y += max(p.height for _, p in row) + 24
    return out


def compare_sheet(blocks, path):
    """blocks: (title, own panel, title, refit panel). Own on the left, the refit on the right."""
    width = max(a.width + b.width + 20 for _, a, _, b in blocks)
    out = Image.new("RGB", (width, sum(max(a.height, b.height) + 34 for _, a, _, b in blocks)), (30, 30, 34))
    y = 0
    for ta, a, tb, b in blocks:
        write_text(out, (6, y + 5), ta, 17)
        write_text(out, (a.width + 26, y + 5), tb, 17)
        out.paste(a, (0, y + 32))
        out.paste(b, (a.width + 20, y + 32))
        y += max(a.height, b.height) + 34
    path.parent.mkdir(parents=True, exist_ok=True)
    out.save(path)
