"""Repair converted .bbmodel files in place for the two converter faults fixed in batch.py, without
re-converting (later hand edits to geometry, UVs and clips stay):
  - a model with no textures: faces carried "texture": null, which Blockbench draws as transparent
  - a skin painted for a sibling model in the same folder (drop_foreign_skins in batch.py)
Only the texture list and the faces' texture fields change.

Usage: fix_skins.py <assets-root> [--only <text>] [--write]   (without --write: report only)
"""
import base64
import json
import os
import sys

import batch


def repair(path, write):
    raw = open(path, encoding="utf-8").read()
    d = json.loads(raw)
    if not d.get("meta", {}).get(batch.MARK):
        return None
    faces = [f for e in d.get("elements", []) for f in (e.get("faces") or {}).values()]
    texs = d.get("textures") or []
    if not texs:
        nulls = [f for f in faces if "texture" in f and f["texture"] is None]
        for f in nulls:
            del f["texture"]
        msg = f"{len(nulls)} null faces cleared" if nulls else None
    else:
        tw, th = d["resolution"]["width"], d["resolution"]["height"]
        stem = os.path.splitext(os.path.basename(path))[0].lower()
        sibs = batch.sibling_maps(os.path.dirname(path), {stem}, tw, th)
        own_uvs = [f["uv"] for f in faces if "uv" in f and f.get("texture", 0) is not None]
        cands = [{"data": base64.b64decode(t["source"].split(",", 1)[1]), "rel": "", "name": t["name"], "i": i}
                 for i, t in enumerate(texs)]
        kept, foreign = batch.drop_foreign_skins(cands, own_uvs, sibs, tw, th)
        if not foreign:
            return None
        new_index = {c["i"]: n for n, c in enumerate(kept)}
        d["textures"] = [texs[c["i"]] for c in kept]
        for n, t in enumerate(d["textures"]):
            t["id"] = str(n)
            t["use_as_default"] = n == 0
        for f in faces:
            if isinstance(f.get("texture"), int):
                f["texture"] = new_index.get(f["texture"], 0 if kept else None)
                if f["texture"] is None:
                    del f["texture"]
        msg = f"kept {len(kept)} of {len(texs)}; " + "; ".join(r.lstrip("/") for r in foreign)
    if msg and write:
        indent = 1 if raw[:200].count("\n") else None
        with open(path, "w", encoding="utf-8") as fh:
            json.dump(d, fh, indent=indent, separators=None if indent else (",", ":"))
    return msg


def main():
    root = sys.argv[1]
    only = sys.argv[sys.argv.index("--only") + 1].lower() if "--only" in sys.argv else ""
    write = "--write" in sys.argv
    for r, ds, fs in os.walk(root):
        ds[:] = [x for x in ds if x != ".git"]
        for f in sorted(fs):
            p = os.path.join(r, f)
            if f.lower().endswith(".bbmodel") and only in p.lower():
                msg = repair(p, write)
                if msg:
                    print(os.path.relpath(p, root).replace(os.sep, "/"), "->", msg, flush=True)


if __name__ == "__main__":
    main()
