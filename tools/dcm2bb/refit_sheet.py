"""Head close-ups, three rows: the old model (the last .dcm without the detail cubes) with the artists' skin,
the converted model before the refit (committed file), and the refit model. Same cameras in each row.

Usage: refit_sheet.py <model.dcm> <refit .bbmodel> <out.jpg> [texture index]
"""
import copy
import io
import json
import os
import re
import subprocess
import sys
import tempfile

from PIL import Image, ImageDraw

import batch
import refit

RENDER = os.path.join(os.environ["LOCALAPPDATA"], "blockbench-mcp-headless", "render")
VIEWS = [(60, 5, "right side"), (300, 5, "left side"), (35, 40, "from above"), (40, -35, "from below")]
W, H = 480, 360


def head_only(m):
    names = {g["uuid"]: g["name"] for g in m["groups"]}
    best = None

    def find(nodes, depth, path):
        nonlocal best
        for n in nodes:
            if isinstance(n, str):
                continue
            if re.match(r"^head[A-Z]?$", names.get(n["uuid"], "")) and (best is None or depth < best[0]):
                best = (depth, n, path + [n])
            find(n["children"], depth + 1, path + [n])
    find(m["outliner"], 0, [])
    _, node, path = best
    keep = set()

    def collect(n):
        for c in n["children"]:
            keep.add(c) if isinstance(c, str) else collect(c)
    collect(node)
    h = copy.deepcopy(m)
    h["elements"] = [e for e in h["elements"] if e["uuid"] in keep]
    h["animations"] = []
    chain = copy.deepcopy(node)
    for anc in reversed(path[:-1]):
        chain = {"uuid": anc["uuid"], "isOpen": False, "children": [chain]}
    h["outliner"] = [chain]
    return h


def shots(m, tex_index, tmp, tag):
    m = copy.deepcopy(m)
    for i, t in enumerate(m["textures"]):
        t["use_as_default"] = i == tex_index
    m["textures"] = [m["textures"][tex_index]] + [t for i, t in enumerate(m["textures"]) if i != tex_index]
    for e in m["elements"]:
        for f in e["faces"].values():
            if f.get("texture") is not None:
                f["texture"] = 0
    p = os.path.join(tmp, f"{tag}.bbmodel")
    json.dump(head_only(m), open(p, "w", encoding="utf-8"))
    out = []
    for i, (az, el, label) in enumerate(VIEWS):
        png = os.path.join(tmp, f"{tag}_{i}.png")
        subprocess.run(["node", "cli.mjs", p, "-o", png, "--width", str(W), "--height", str(H), f"--azimuth={az}",
                        f"--elevation={el}", "--lighting", "flat", "--no-shadows", "--ground", "none", "-q"],
                       cwd=RENDER)
        out.append(Image.open(png).convert("RGB"))
    return out


def main():
    dcm_path, refit_bb, out = sys.argv[1:4]
    ti = int(sys.argv[4]) if len(sys.argv) > 4 else 0
    tmp = tempfile.mkdtemp(prefix="refit_sheet_")
    after = json.load(open(refit_bb, encoding="utf-8"))
    d, stem = os.path.dirname(dcm_path), os.path.splitext(os.path.basename(dcm_path))[0]
    bb_name = next(f for f in os.listdir(d) if f.lower() == stem.lower() + ".bbmodel")
    raw = subprocess.run(["git", "show", f"HEAD:./{bb_name}"], cwd=d, capture_output=True).stdout
    before = json.loads(raw.decode("utf-8"))
    tw, th = after["resolution"]["width"], after["resolution"]["height"]
    # the old model, with the committed pixels of the same skin
    new_cubes = refit.load(batch.dcm_as_ref(dcm_path))[0]
    old_path, commit = refit.old_dcm(dcm_path, tmp, [c for c in new_cubes if refit.DETAIL.match(c["bone"])])
    roots = batch.build(batch.read_dcm(old_path))
    skin = before["textures"][ti]
    import base64
    data = base64.b64decode(skin["source"].split(",", 1)[1])
    im = Image.open(io.BytesIO(data))
    old_bb = os.path.join(tmp, "old.bbmodel")
    batch.write_bbmodel(old_bb, "old", roots, tw, th,
                        [{"name": skin["name"], "data": data, "w": im.width, "h": im.height, "layers": None}], 0, [])
    rows = [(f"old model {commit} (.dcm before the eye cubes), artists' skin", json.load(open(old_bb, encoding="utf-8")), 0),
            ("converted model now (committed)", before, ti),
            ("refit: skin repainted on the .dcm's own UV islands", after, ti)]
    sheet = Image.new("RGB", (W * len(VIEWS), (H + 18) * len(rows)), (0, 0, 0))
    for r, (label, m, idx) in enumerate(rows):
        for i, im in enumerate(shots(m, idx, tmp, f"r{r}")):
            sheet.paste(im, (i * W, r * (H + 18) + 18))
            ImageDraw.Draw(sheet).text((i * W + 6, r * (H + 18) + 22), VIEWS[i][2], fill=(255, 255, 255))
        ImageDraw.Draw(sheet).text((6, r * (H + 18) + 3), f"{stem} | {label} | skin {skin['name']}", fill=(255, 255, 255))
    sheet.save(out, quality=92)
    print(out)


if __name__ == "__main__":
    main()
