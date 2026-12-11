"""Sort the faces of converted .bbmodel files that sample empty skin into what they look like.

Per face that the default skin (the one Blockbench draws) leaves more than 95 % empty:
  sliver  - the face is under 0.5 px wide or high: not seen
  variant - another full skin of the model paints it: a part some skins show and others do not
  hidden  - the face lies inside or flush against another cube: covered
  back    - the far side of a thin cube (<= 0.5 px) whose front is painted: the part is
            see-through from behind
  hole    - none of the above: a see-through gap
Usage: holes.py <assets-root> [--only <text>] [--list]
"""
import base64
import io
import json
import os
import sys

import numpy as np
from PIL import Image

from reproject import FACE_NORMAL, face_corners, rot_about

OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "down", "down": "up"}
AXIS = {"east": 0, "west": 0, "up": 1, "down": 1, "north": 2, "south": 2}
EMPTY = 0.05


def alpha(tex):
    raw = base64.b64decode(tex["source"].split(",", 1)[1])
    return np.asarray(Image.open(io.BytesIO(raw)).convert("RGBA"))[:, :, 3] > 8


def cubes_in_world(m):
    """(element, rotation, translation) per cube, from the outliner's bone pivots and rotations."""
    groups = {g["uuid"]: g for g in m.get("groups", [])}
    els = {e["uuid"]: e for e in m["elements"]}
    out = []

    def walk(nodes, mat, trans):
        for n in nodes:
            if isinstance(n, str):
                e = els.get(n)
                if e and e.get("type", "cube") == "cube":
                    em, et = rot_about(mat, trans, e.get("origin", [0, 0, 0]), e.get("rotation", [0, 0, 0]))
                    out.append((e, em, et))
                continue
            g = groups.get(n["uuid"], n)
            gm, gt = rot_about(mat, trans, g.get("origin", [0, 0, 0]), g.get("rotation", [0, 0, 0]))
            walk(n.get("children", []), gm, gt)
    walk(m["outliner"], np.eye(3), np.zeros(3))
    return out


def bounds(e):
    g = e.get("inflate", 0) or 0
    lo, hi = np.array(e["from"], float), np.array(e["to"], float)
    return np.minimum(lo, hi) - g, np.maximum(lo, hi) + g


def covered(points, cubes, skip):
    """True when every point lies inside (or on) one other cube."""
    for e, m, t in cubes:
        if e is skip:
            continue
        lo, hi = bounds(e)
        local = (points - t) @ m          # m is a rotation: its inverse is its transpose
        if np.all((local >= lo - 0.02) & (local <= hi + 0.02)):
            return True
    return False


def coverage(img, uv, sx, sy):
    x0, x1 = sorted((int(round(uv[0] * sx)), int(round(uv[2] * sx))))
    y0, y1 = sorted((int(round(uv[1] * sy)), int(round(uv[3] * sy))))
    reg = img[max(y0, 0):max(y1, y0 + 1), max(x0, 0):max(x1, x0 + 1)]
    return float(reg.mean()) if reg.size else 0.0


def sort_model(path):
    m = json.load(open(path, encoding="utf-8"))
    texs = m.get("textures") or []
    if not texs:
        return None
    res = m["resolution"]
    imgs = [alpha(t) for t in texs]
    default = imgs[0]
    full = [a for a in imgs[1:] if a.shape == default.shape and a.mean() > 0.5 * default.mean()]
    sx, sy = default.shape[1] / res["width"], default.shape[0] / res["height"]
    cubes = cubes_in_world(m)
    found = {k: [] for k in ("sliver", "variant", "hidden", "back", "hole")}
    for e, mat, trans in cubes:
        lo, hi = bounds(e)
        size = hi - lo
        corners = face_corners(lo, hi)
        for f, face in (e.get("faces") or {}).items():
            if face.get("texture", 0) is None or "uv" not in face:
                continue
            uv = face["uv"]
            if uv[0] == uv[2] or uv[1] == uv[3] or coverage(default, uv, sx, sy) >= EMPTY:
                continue
            name = f"{e['name']}.{f}"
            dims = [size[k] for k in range(3) if k != AXIS[f]]
            if min(dims) < 0.5:
                found["sliver"].append(name)
                continue
            if any(coverage(a, uv, sx, sy) >= EMPTY for a in full):
                found["variant"].append(name)
                continue
            a, b, c = (np.array(p, float) for p in corners[f])
            d = b + c - a
            centre = (a + d) / 2
            pts = [centre] + [centre + 0.9 * (p - centre) for p in (a, b, c, d)]
            pts = np.array([trans + mat @ (p + 0.05 * np.array(FACE_NORMAL[f])) for p in pts])
            if covered(pts, cubes, e):
                found["hidden"].append(name)
                continue
            back = e["faces"].get(OPPOSITE[f])
            if size[AXIS[f]] <= 0.5 and back and "uv" in back and coverage(default, back["uv"], sx, sy) >= EMPTY:
                found["back"].append(name)
                continue
            found["hole"].append(name)
    return found


def main():
    root = sys.argv[1]
    only = sys.argv[sys.argv.index("--only") + 1].lower() if "--only" in sys.argv else ""
    listing = "--list" in sys.argv
    print(f"{'model':42s} {'hole':>5s} {'back':>5s} {'hidden':>6s} {'variant':>7s} {'sliver':>6s}")
    for r, ds, fs in os.walk(root):
        ds[:] = [x for x in ds if x != ".git"]
        for fn in sorted(fs):
            p = os.path.join(r, fn)
            if not fn.lower().endswith(".bbmodel") or only not in p.lower():
                continue
            try:
                if not json.load(open(p, encoding="utf-8")).get("meta", {}).get("dcm2bb"):
                    continue
            except Exception:
                continue
            found = sort_model(p)
            if not found or not any(found.values()):
                continue
            print(f"{fn[:-8][:42]:42s} {len(found['hole']):5d} {len(found['back']):5d} {len(found['hidden']):6d} "
                  f"{len(found['variant']):7d} {len(found['sliver']):6d}")
            if listing:
                for k in ("hole", "back"):
                    if found[k]:
                        print(f"   {k}: {', '.join(found[k])}")


if __name__ == "__main__":
    main()
