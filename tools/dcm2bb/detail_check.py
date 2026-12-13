"""Check the detail cubes (eye_Left, eye_Right, forehead, jawLower1B/C/D and angled eye cubes) of every
converted .bbmodel: per face, how much of it the default skin paints, and whether its texels belong to
another cube (borrowed paint: the face shows a piece of cheek or crest, not its own art).

Usage: detail_check.py <assets-root> [--only <text>] [--json <out.json>]
"""
import base64
import io
import json
import os
import re
import sys

import numpy as np
from PIL import Image

import batch

DETAIL = re.compile(r"^(eye_?(left|right)|forehead|jawlower1[bcd])$", re.I)


def tex_alpha(tex):
    raw = base64.b64decode(tex["source"].split(",", 1)[1])
    return np.asarray(Image.open(io.BytesIO(raw)).convert("RGBA"))[:, :, 3] > 8


def rect(uv, k=1):
    x0, x1 = sorted((int(np.floor(min(uv[0], uv[2]) * k + 1e-6)), int(np.ceil(max(uv[0], uv[2]) * k - 1e-6))))
    y0, y1 = sorted((int(np.floor(min(uv[1], uv[3]) * k + 1e-6)), int(np.ceil(max(uv[1], uv[3]) * k - 1e-6))))
    return max(x0, 0), max(y0, 0), x1, y1


def check(path):
    m = json.load(open(path, encoding="utf-8"))
    if not m.get("meta", {}).get(batch.MARK) or not m.get("textures"):
        return None
    tw, th = m["resolution"]["width"], m["resolution"]["height"]
    ref = batch.read_bbmodel(path)
    detail = [n for n in ref["order"] if DETAIL.match(n)]
    if not detail:
        return None
    dflt = next((t for t in m["textures"] if t.get("use_as_default")), m["textures"][0])
    alpha = tex_alpha(dflt)
    k = alpha.shape[1] // tw
    owner = np.zeros((th, tw), np.int32)            # how many other cubes sample each texel
    cubes = [(n, e) for n in ref["order"] for e in ref["bones"][n]["els"] if "faces" in e]
    for n, e in cubes:
        if DETAIL.match(n):
            continue
        mine = np.zeros((th, tw), bool)
        for f in e["faces"].values():
            if "uv" in f and f.get("texture") is not None:
                x0, y0, x1, y1 = rect(f["uv"])
                mine[y0:y1, x0:x1] = True
        owner += mine
    rows = []
    for n in detail:
        for e in ref["bones"][n]["els"]:
            for face, f in e["faces"].items():
                uv = f.get("uv")
                if not uv or abs(uv[0] - uv[2]) < 1e-6 or abs(uv[1] - uv[3]) < 1e-6:
                    continue
                x0, y0, x1, y1 = rect(uv)
                area = max((x1 - x0) * (y1 - y0), 1)
                X0, Y0, X1, Y1 = rect(uv, k)
                reg = alpha[Y0:Y1, X0:X1]
                rows.append({"bone": n, "face": face, "uv": uv,
                             "paint": round(float(reg.mean()) if reg.size else 0.0, 2),
                             "borrowed": round(float((owner[y0:y1, x0:x1] > 0).sum()) / area, 2)})
    return {"model": path, "default": dflt["name"], "textures": len(m["textures"]),
            "rotation": {n: ref["bones"][n]["rotation"] for n in detail}, "faces": rows}


if __name__ == "__main__":
    root = sys.argv[1]
    only = sys.argv[sys.argv.index("--only") + 1].lower() if "--only" in sys.argv else ""
    out = []
    for r, ds, fs in os.walk(root):
        ds[:] = sorted(d for d in ds if d.lower() not in ("old", "_old"))
        for f in sorted(fs):
            if not f.endswith(".bbmodel") or only not in f.lower():
                continue
            row = check(os.path.join(r, f))
            if row is None:
                continue
            out.append(row)
            faces = row["faces"]
            bare = [x for x in faces if x["paint"] < 0.5]
            borrowed = [x for x in faces if x["borrowed"] > 0.5]
            print(f"{os.path.relpath(row['model'], root)} | skin {row['default']} | detail faces {len(faces)}"
                  f" | bare {len(bare)} | borrowed from another cube {len(borrowed)}")
    if "--json" in sys.argv:
        json.dump(out, open(sys.argv[sys.argv.index("--json") + 1], "w", encoding="utf-8"), indent=1)
