"""Refit skins to a .dcm whose head was re-cut after the skins were painted.

In March 2024 many .dcm files gained eye_Left, eye_Right, forehead and jawLower1B/C/D cubes, and the head and
jaw boxes they replace were resized. The skins were painted before that, so the new and resized cubes point at
empty or wrong texels. This tool takes the last committed .dcm without those cubes (the model the skins fit),
and for every cube of today's .dcm that does not show the old model's paint at its place, it paints that cube's
own UV island (the one the .dcm gives it) from the old model's surface. Every skin and every layer file gets
the same texel moves, so layers stay layers.

Usage:
  refit.py check <assets-root> [--only <text>]            report per model, nothing written
  refit.py refit <model.dcm> --out <dir>                  write refit skins, .bbmodel and .geo.json to <dir>
  refit.py refit <model.dcm> --apply                      write them in place
"""
import argparse
import base64
import io
import json
import os
import re
import subprocess
import sys

import numpy as np
from PIL import Image

import batch
from reproject import FACE_NORMAL, face_corners, rot_about

DETAIL = re.compile(r"^(eye_(left|right)|forehead|jawlower1[bcd])$", re.I)
AXIS_FACES = (("west", "east"), ("down", "up"), ("north", "south"))    # entered through lo, hi of x, y, z
REACH_OUT, REACH_IN = 2.0, 3.0      # world units a ray starts outside a face, and travels behind it
BAD_SHARE = 0.25                    # share of a cube's visible texels that are empty or show other paint


# ---------- models ----------
def load(ref):
    """Cubes and faces of a model in world space, rest pose."""
    xf, cubes, faces = {}, [], []
    for name in ref["order"]:
        b = ref["bones"][name]
        pm, pt = xf.get(b["parent"], (np.eye(3), np.zeros(3)))
        m, t = rot_about(pm, pt, b["origin"], b["rotation"])
        xf[name] = (m, t)
        for e in b["els"]:
            if e.get("type", "cube") != "cube" or "from" not in e:
                continue
            em, et = m, t
            if any(abs(v) > 1e-6 for v in e.get("rotation", [0, 0, 0])):
                em, et = rot_about(m, t, e.get("origin", [0, 0, 0]), e["rotation"])
            g = e.get("inflate", 0) or 0
            lo = np.array([v - g for v in e["from"]], float)
            hi = np.array([v + g for v in e["to"]], float)
            cube = {"bone": name, "el": e, "m": em, "t": et, "lo": lo, "hi": hi, "faces": {}, "i": len(cubes)}
            cubes.append(cube)
            for face, pts in face_corners(lo, hi).items():
                f = (e.get("faces") or {}).get(face)
                if not f or f.get("texture") is None or f.get("rotation") or "uv" not in f:
                    continue
                a, p10, p01 = (et + em @ np.array(p, float) for p in pts)
                eu, ev = p10 - a, p01 - a
                uv = [float(v) for v in f["uv"]]
                if eu @ eu < 1e-8 or ev @ ev < 1e-8 or abs(uv[0] - uv[2]) < 1e-6 or abs(uv[1] - uv[3]) < 1e-6:
                    continue
                fd = {"cube": cube, "face": face, "a": a, "eu": eu, "ev": ev,
                      "n": em @ np.array(FACE_NORMAL[face], float), "uv": uv}
                cube["faces"][face] = fd
                faces.append(fd)
    return cubes, faces


def corners(c):
    lo, hi = c["lo"], c["hi"]
    return np.array([c["t"] + c["m"] @ np.array([(lo, hi)[i][0], (lo, hi)[j][1], (lo, hi)[k][2]])
                     for i in (0, 1) for j in (0, 1) for k in (0, 1)])


def twin(c, others):
    """The cube of another model with the same six UV rects and the same box in the world or the same bone
    name (a cube that only moved keeps its paint), or None."""
    pc = corners(c)
    for o in others:
        if o["bone"] != c["bone"] and np.abs(corners(o) - pc).max() > 0.02:
            continue
        if all(f in o["faces"] and max(abs(x - y) for x, y in zip(o["faces"][f]["uv"], fd["uv"])) < 0.01
               for f, fd in c["faces"].items()):
            return o
    return None


def same_box(c, others):
    pc = corners(c)
    for o in others:
        if np.abs(corners(o) - pc).max() <= 0.02:
            return o
    return None


def inside_any(P, cubes, skip=None, eps=1e-3):
    """Per point: lies inside some cube (not the one skipped)."""
    out = np.zeros(len(P), bool)
    for c in cubes:
        if c is skip:
            continue
        loc = (P - c["t"]) @ c["m"]
        out |= np.all((loc >= c["lo"] - eps) & (loc <= c["hi"] + eps), axis=1)
    return out


def rect(uv):
    x0, x1 = sorted((int(np.floor(min(uv[0], uv[2]) + 1e-6)), int(np.ceil(max(uv[0], uv[2]) - 1e-6))))
    y0, y1 = sorted((int(np.floor(min(uv[1], uv[3]) + 1e-6)), int(np.ceil(max(uv[1], uv[3]) - 1e-6))))
    return max(x0, 0), max(y0, 0), x1, y1


def face_texels(fd):
    """Texels of a face: (ix, iy) and the world point at each texel centre."""
    x0, y0, x1, y1 = rect(fd["uv"])
    ix, iy = np.meshgrid(np.arange(x0, x1), np.arange(y0, y1))
    ix, iy = ix.ravel(), iy.ravel()
    u0, v0, u1, v1 = fd["uv"]
    s = (ix + 0.5 - u0) / (u1 - u0)
    t = (iy + 0.5 - v0) / (v1 - v0)
    return ix, iy, s, t


def world(fd, s, t):
    return fd["a"] + np.outer(s, fd["eu"]) + np.outer(t, fd["ev"])


# ---------- the old model's paint at a place ----------
def hit_uv(fd, H):
    d = H - fd["a"]
    s = np.clip((d @ fd["eu"]) / (fd["eu"] @ fd["eu"]), 1e-4, 1 - 1e-4)
    t = np.clip((d @ fd["ev"]) / (fd["ev"] @ fd["ev"]), 1e-4, 1 - 1e-4)
    u0, v0, u1, v1 = fd["uv"]
    return u0 + s * (u1 - u0), v0 + t * (v1 - v0)


def ray_lookup(P, n, cubes, alpha):
    """Look at each point from outside, straight along the face normal: the first painted surface of the given
    cubes. Returns source (u, v) per point, NaN where the ray meets nothing."""
    N = len(P)
    best_t = np.full(N, np.inf)
    su, sv = np.full(N, np.nan), np.full(N, np.nan)
    O = P + n * REACH_OUT
    th, tw = alpha.shape
    for c in cubes:
        ol = (O - c["t"]) @ c["m"]
        dl = -n @ c["m"]
        lo, hi = c["lo"] - 1e-4, c["hi"] + 1e-4
        with np.errstate(divide="ignore", invalid="ignore"):
            t1 = (lo - ol) / dl
            t2 = (hi - ol) / dl
        par = np.abs(dl) < 1e-9
        tmin, tmax = np.minimum(t1, t2), np.maximum(t1, t2)
        for k in range(3):
            if par[k]:
                ok = (ol[:, k] >= lo[k]) & (ol[:, k] <= hi[k])
                tmin[:, k] = np.where(ok, -np.inf, np.inf)
                tmax[:, k] = np.where(ok, np.inf, -np.inf)
        axis = np.argmax(tmin, axis=1)
        te, tx = tmin.max(axis=1), tmax.min(axis=1)
        hit = (te <= tx) & (te > 1e-6) & (te <= REACH_OUT + REACH_IN) & (te < best_t)
        if not hit.any():
            continue
        for k in range(3):
            face = AXIS_FACES[k][0 if dl[k] > 0 else 1]
            fd = c["faces"].get(face)
            sel = hit & (axis == k)
            if fd is None or not sel.any():
                continue
            u, v = hit_uv(fd, O[sel] - np.outer(te[sel], n))
            iu, iv = np.clip(u.astype(int), 0, tw - 1), np.clip(v.astype(int), 0, th - 1)
            good = alpha[iv, iu]
            idx = np.nonzero(sel)[0][good]
            best_t[idx] = te[sel][good]
            su[idx], sv[idx] = u[good], v[good]
    return su, sv


def near_lookup(P, n, faces, alpha, min_dot):
    """Nearest painted point on a face that looks the same way. For the places no ray reaches."""
    N = len(P)
    best = np.full(N, np.inf)
    su, sv = np.full(N, np.nan), np.full(N, np.nan)
    th, tw = alpha.shape
    for fd in faces:
        dot = float(fd["n"] @ n)
        if dot < min_dot:
            continue
        d = P - fd["a"]
        lu, lv = np.sqrt(fd["eu"] @ fd["eu"]), np.sqrt(fd["ev"] @ fd["ev"])
        s, t = (d @ fd["eu"]) / lu ** 2, (d @ fd["ev"]) / lv ** 2
        sc, tc = np.clip(s, 1e-4, 1 - 1e-4), np.clip(t, 1e-4, 1 - 1e-4)
        cost = np.abs(d @ fd["n"]) + np.hypot((s - sc) * lu, (t - tc) * lv) + 2 * (1 - dot)
        u0, v0, u1, v1 = fd["uv"]
        u, v = u0 + sc * (u1 - u0), v0 + tc * (v1 - v0)
        iu, iv = np.clip(u.astype(int), 0, tw - 1), np.clip(v.astype(int), 0, th - 1)
        ok = alpha[iv, iu] & (cost < best)
        best[ok] = cost[ok]
        su[ok], sv[ok] = u[ok], v[ok]
    return su, sv, best


class Source:
    def __init__(self, cubes, faces, recut, alpha):
        self.cubes, self.faces, self.alpha = cubes, faces, alpha
        self.recut = recut or cubes                     # the cubes that today's model replaced
        self.recut_faces = [f for c in self.recut for f in c["faces"].values()]

    def lookup(self, P, n):
        """Source (u, v) per point and how it was found: 0 ray, 1 nearest re-cut face, 2 nearest any, 3 none."""
        su, sv = ray_lookup(P, n, self.recut, self.alpha)
        how = np.where(np.isnan(su), 3, 0)
        for level, faces, min_dot, limit in ((1, self.recut_faces, 0.6, 3.0), (2, self.faces, 0.6, 3.0),
                                             (2, self.faces, -0.2, 6.0)):
            miss = how == 3
            if not miss.any():
                break
            u, v, cost = near_lookup(P[miss], n, faces, self.alpha, min_dot)
            ok = cost < limit
            idx = np.nonzero(miss)[0][ok]
            su[idx], sv[idx], how[idx] = u[ok], v[ok], level
        return su, sv, how


# ---------- skins ----------
def skin_files(model_dir, bb, quiet=False):
    """The skins the converted model carries, with the files they came from: [(name, [paths])]."""
    found = {}
    for kind, name, paths, rel in batch.find_textures(model_dir):
        found.setdefault(name, []).append(paths)
    out = []
    for i, t in enumerate(bb["textures"]):
        cands = found.get(t["name"], [])
        if len(cands) > 1:              # two layer folders with one name: the one whose pixels are embedded
            mine = np.asarray(Image.open(io.BytesIO(base64.b64decode(t["source"].split(",", 1)[1]))).convert("RGBA"))
            cands = [c for c in cands if composite(c).shape == mine.shape and
                     (np.array_equal(composite(c), mine) or np.array_equal(original_composite(c), mine))]
        if len(cands) != 1:
            if not quiet:
                print(f"  skin {t['name']}: {len(cands)} files match, left alone")
            continue
        out.append((f"{i}:{t['name']}", cands[0]))
    return out


def original(path):
    """The committed pixels of a skin file (the artists' paint), or the file itself when git has none."""
    d, f = os.path.split(os.path.abspath(path))
    if path not in original.cache:
        raw = subprocess.run(["git", "show", f"HEAD:./{f}"], cwd=d, capture_output=True).stdout
        try:
            original.cache[path] = np.asarray(Image.open(io.BytesIO(raw)).convert("RGBA"))
        except Exception:
            original.cache[path] = np.asarray(Image.open(path).convert("RGBA"))
    return original.cache[path]


original.cache = {}


def original_composite(paths):
    return composite(paths, original)


def composite(paths, read=lambda p: Image.open(p).convert("RGBA")):
    imgs = [Image.fromarray(np.asarray(read(p))) for p in paths]
    imgs = [im for im in imgs if im.size == imgs[0].size]
    comp = imgs[0]
    for im in imgs[1:]:
        comp = Image.alpha_composite(comp, im)
    return np.asarray(comp)


def texel_view(img, tw, th):
    """One pixel per UV texel: the middle pixel of each block."""
    k = img.shape[1] // tw
    return img[k // 2::k, k // 2::k][:th, :tw], k


# ---------- old model from git ----------
def git(args, cwd, text=True):
    return subprocess.run(["git"] + args, cwd=cwd, capture_output=True, text=text).stdout


def old_dcm(dcm_path, tmp, detail_cubes):
    """Newest committed version of the .dcm that has none of the detail cubes: (path, commit), or (None, None)."""
    d, f = os.path.split(os.path.abspath(dcm_path))
    for commit in git(["log", "--format=%H", "--", f], d).split():
        raw = git(["show", f"{commit}:./{f}"], d, text=False)
        p = os.path.join(tmp, f"{commit[:8]}_{f}")
        with open(p, "wb") as fh:
            fh.write(raw)
        try:
            ref = batch.dcm_as_ref(p)
        except Exception:
            continue
        if any(DETAIL.match(n) for n in ref["order"]):
            continue
        cubes = load(ref)[0]
        if any(same_box(c, cubes) is not None for c in detail_cubes):
            continue                    # the same cubes under earlier names (Herrerasaurus)
        return p, commit[:7]
    return None, None


# ---------- check ----------
def colour_diff(a, b):
    return np.abs(a[:, :3].astype(int) - b[:, :3].astype(int)).max(axis=1)


def examine(fresh, new_cubes, src, tex, otex):
    """Per new or re-cut cube of today's model: visible texels, how many are empty, how many show other paint
    than the old model had at that place. tex is the skin as it is now, otex the artists' committed paint."""
    rows = []
    for c in fresh:
        vis = bare = wrong = judged = lost = 0
        for fd in c["faces"].values():
            ix, iy, s, t = face_texels(fd)
            if not len(ix):
                continue
            P = world(fd, s, t)
            seen = ~inside_any(P + fd["n"] * 0.05, new_cubes, skip=c)
            inb = seen & (ix < tex.shape[1]) & (iy < tex.shape[0])
            if not inb.any():
                continue
            ix, iy, P = ix[inb], iy[inb], P[inb]
            vis += len(ix)
            mine = tex[iy, ix]
            empty = mine[:, 3] <= 8
            bare += int(empty.sum())
            su, sv, how = src.lookup(P, fd["n"])
            lost += int(((how <= 1) & empty).sum())     # empty here, painted at this place on the old model
            ok = (how <= 1) & ~empty
            if ok.any():
                theirs = otex[np.clip(sv[ok].astype(int), 0, tex.shape[0] - 1),
                              np.clip(su[ok].astype(int), 0, tex.shape[1] - 1)]
                judged += int(ok.sum())
                wrong += int((colour_diff(mine[ok], theirs) > 48).sum())
        rows.append({"cube": c, "visible": vis, "bare": bare, "wrong": wrong, "judged": judged, "lost": lost})
    return rows


def bad(row):
    """A detail cube needs paint when it is empty or shows other paint. Any other re-cut cube when it shows
    other paint than the old model had there, or is empty where the old model was painted."""
    if row["visible"] < 4:
        return False
    wrong = row["judged"] >= 4 and row["wrong"] / row["judged"] >= BAD_SHARE
    if DETAIL.match(row["cube"]["bone"]):
        return wrong or row["bare"] / row["visible"] >= BAD_SHARE
    return wrong or row["lost"] / row["visible"] >= BAD_SHARE


def prepare(dcm_path, tmp):
    d = os.path.dirname(dcm_path)
    stem = os.path.splitext(os.path.basename(dcm_path))[0]
    bb_path = next((os.path.join(d, f) for f in os.listdir(d) if f.lower() == stem.lower() + ".bbmodel"), None)
    if not bb_path:
        return None, "no converted .bbmodel"
    bb = json.load(open(bb_path, encoding="utf-8"))
    if not bb.get("meta", {}).get(batch.MARK):
        return None, "the .bbmodel is not a conversion"
    new_ref = batch.dcm_as_ref(dcm_path)
    if not any(DETAIL.match(n) for n in new_ref["order"]):
        return None, None                       # no detail cubes: not this fault class
    if not bb.get("textures"):
        return None, "detail cubes, but no skin fits this model: nothing to refit"
    tw, th = bb["resolution"]["width"], bb["resolution"]["height"]
    new_cubes, new_faces = load(new_ref)
    old_path, commit = old_dcm(dcm_path, tmp, [c for c in new_cubes if DETAIL.match(c["bone"])])
    if not old_path:
        return None, "no committed version without the detail cubes"
    old_cubes, old_faces = load(batch.dcm_as_ref(old_path))
    skins = skin_files(d, bb)
    if not skins:
        return None, "no skin file found"
    return {"dcm": dcm_path, "bb_path": bb_path, "bb": bb, "tw": tw, "th": th, "commit": commit,
            "old_path": old_path, "new_cubes": new_cubes, "new_faces": new_faces, "old_cubes": old_cubes,
            "old_faces": old_faces, "skins": skins, "dir": d, "stem": stem}, None


def rects_mask(faces, tw, th):
    m = np.zeros((th, tw), bool)
    for fd in faces:
        x0, y0, x1, y1 = rect(fd["uv"])
        m[y0:y1, x0:x1] = True
    return m


def siblings_of(job, tmp):
    """Other converted models in this folder that carry some of the same skin files (the Velociraptor pair)."""
    mine = {os.path.abspath(p) for _, paths in job["skins"] for p in paths}
    out = []
    for f in sorted(os.listdir(job["dir"])):
        p = os.path.join(job["dir"], f)
        if not f.endswith(".bbmodel") or os.path.abspath(p) == os.path.abspath(job["bb_path"]):
            continue
        try:
            other = json.load(open(p, encoding="utf-8"))
        except Exception:
            continue
        if not other.get("meta", {}).get(batch.MARK) or not other.get("textures"):
            continue
        theirs = {os.path.abspath(q) for _, paths in skin_files(job["dir"], other, quiet=True) for q in paths}
        if not mine & theirs:
            continue
        faces = load(batch.read_bbmodel(p))[1]
        sib_dcm = next((os.path.join(job["dir"], g) for g in os.listdir(job["dir"])
                        if g.lower() == f[:-len(".bbmodel")].lower() + ".dcm"), None)
        fit_faces = faces
        if sib_dcm:
            sib_cubes, sib_faces = load(batch.dcm_as_ref(sib_dcm))
            faces = faces + sib_faces
            sib_old = old_dcm(sib_dcm, tmp, [c for c in sib_cubes if DETAIL.match(c["bone"])])[0]
            fit_faces = load(batch.dcm_as_ref(sib_old))[1] if sib_old else sib_faces
        out.append({"file": f, "skins": theirs, "faces": faces, "fit": [fd["uv"] for fd in fit_faces]})
    return out


def survey(job, tmp):
    """What each skin is to this model, and the cubes to paint.

    Per skin, one status:
      sister       it fits another model in the folder better; that model refits it
      overlay      it paints almost none of the re-cut cubes (horns, eyes): left alone
      fits         its detail cubes were painted by the artists: the art fits the .dcm, left alone (the
                   Dilophosaurus v2 female JP skins, re-mapped by hand)
      texturemap   a colour-coded template: the painted cubes get the template colours
      refit        its detail cubes are empty in the committed file; "bad" lists the cubes that are empty
                   or show other paint than the old model had at that place
    A cube that is bad on one skin is painted on every refit skin and texturemap."""
    tw, th = job["tw"], job["th"]
    recut = [c for c in job["old_cubes"] if twin(c, job["new_cubes"]) is None]
    recut_faces = [f for c in (recut or job["old_cubes"]) for f in c["faces"].values()]
    # a cube the old model has too, with the same UV rects, is as the artists left it: never judged
    fresh = [c for c in job["new_cubes"] if twin(c, job["old_cubes"]) is None]
    detail = [c for c in fresh if DETAIL.match(c["bone"])]
    detail_mask = rects_mask([fd for c in detail for fd in c["faces"].values()], tw, th)
    sibs = siblings_of(job, tmp)
    own_uvs = [fd["uv"] for fd in job["old_faces"]]
    skins, union = [], []
    for name, paths in job["skins"]:
        full = original_composite(paths)
        otex, k = texel_view(full, tw, th)
        alpha = otex[:, :, 3] > 8
        # a source texel must be painted over its whole block: a half-painted one turns into a hole when the
        # block is turned
        solid = (full[:th * k, :tw * k, 3] > 8).reshape(th, k, tw, k).all(axis=(1, 3))
        row = {"name": name, "paths": paths, "otex": otex, "k": k, "alpha": alpha, "solid": solid,
               "shared": [], "bad": []}
        skins.append(row)
        own_fit = batch.skin_fit(own_uvs, [(name, full[:, :, 3] > 8)], tw, th)[0]
        owner = None
        for sib in sibs:
            if not sib["skins"] & {os.path.abspath(p) for p in paths}:
                continue
            fit = batch.skin_fit(sib["fit"], [(name, full[:, :, 3] > 8)], tw, th)[0]
            if fit > own_fit + 0.02:
                owner = f"fits {sib['file']} better ({fit:.0%} against {own_fit:.0%}); that model refits it"
            elif fit >= own_fit - 0.02:
                row["shared"].append(sib)
        painted = float(np.mean([rects_mask([fd], tw, th)[alpha].sum() / max(rects_mask([fd], tw, th).sum(), 1)
                                 for fd in recut_faces])) if recut_faces else 0.0
        if owner:
            row["status"], row["why"] = "sister", owner
        elif "texturemap" in name.lower():
            row["status"], row["why"] = "texturemap", "template"
        elif painted < 0.4:
            row["status"], row["why"] = "overlay", f"the old model's re-cut cubes are {painted:.0%} painted in it"
        elif not (detail_mask & ~alpha).any():
            row["status"], row["why"] = "fits", "the artists painted its detail cubes: the art fits the .dcm"
        else:
            tex, _ = texel_view(composite(paths), tw, th)
            src = Source(job["old_cubes"], job["old_faces"], recut, solid)
            rows = examine(fresh, job["new_cubes"], src, tex, otex)
            empty = ~(tex[:, :, 3] > 8)
            row["rows"] = rows
            row["bad"] = [x["cube"] for x in rows if bad(x) or (
                DETAIL.match(x["cube"]["bone"]) and rects_mask(list(x["cube"]["faces"].values()), tw, th)[empty].any())]
            row["status"], row["why"] = "refit", ""
            union += [c for c in row["bad"] if c not in union]
    if union and not any(r["status"] == "refit" and r["bad"] for r in skins):
        union = []
    return {"skins": skins, "union": union, "recut": recut, "recut_faces": recut_faces, "fresh": fresh}


def cmd_check(a):
    import tempfile
    tmp = tempfile.mkdtemp(prefix="refit_")
    for r, ds, fs in os.walk(a.root):
        ds[:] = sorted(x for x in ds if x.lower() not in ("old", "_old", ".git"))
        for f in sorted(fs):
            if not f.lower().endswith(".dcm") or a.only.lower() not in f.lower():
                continue
            p = os.path.join(r, f)
            try:
                job, why = prepare(p, tmp)
            except Exception as e:
                print(f"{os.path.relpath(p, a.root)}: ERROR {type(e).__name__}: {e}")
                continue
            if job is None:
                if why:
                    print(f"{os.path.relpath(p, a.root)}: {why}")
                continue
            sv = survey(job, tmp)
            count = {}
            for row in sv["skins"]:
                count[row["status"]] = count.get(row["status"], 0) + 1
            need = [row for row in sv["skins"] if row["bad"]]
            print(f"{os.path.relpath(p, a.root)}: old model {job['commit']}, {len(sv['fresh'])} new or re-cut cubes; "
                  f"skins: " + ", ".join(f"{v} {k}" for k, v in sorted(count.items()))
                  + f"; {len(need)} skin(s) need paint on {len(sv['union'])} cube(s)")
            for row in need:
                bad_rows = [x for x in row["rows"] if x["cube"] in row["bad"]]
                print(f"    {row['name']}: " + ", ".join(
                    f"{x['cube']['bone']} ({x['bare']} empty, {x['wrong']} of {x['judged']} wrong)" for x in bad_rows))


# ---------- refit ----------
def block_moves(fd, src):
    """Per texel of a face: the source texel, and how the block turns (transpose, flip x, flip y)."""
    ix, iy, s, t = face_texels(fd)
    P = world(fd, s, t)
    su, sv, how = src.lookup(P, fd["n"])
    u0, v0, u1, v1 = fd["uv"]
    e = 0.2
    Pu = world(fd, s + e / (u1 - u0), t)
    Pv = world(fd, s, t + e / (v1 - v0))
    uu, uv_, _ = src.lookup(Pu, fd["n"])
    vu, vv, _ = src.lookup(Pv, fd["n"])
    j00, j10 = np.nan_to_num(uu - su), np.nan_to_num(uv_ - sv)      # d(src u, src v) / d(dest u)
    j01, j11 = np.nan_to_num(vu - su), np.nan_to_num(vv - sv)      # d(src u, src v) / d(dest v)
    # a texel whose neighbour probe fell on another face tells nothing: take the face's common answer
    straight = np.abs(j00) + np.abs(j11) >= np.abs(j01) + np.abs(j10)
    tr = (~straight).sum() > straight.sum()
    if tr:
        fx, fy = np.median(j10[~straight]) < 0 if (~straight).any() else False, \
            np.median(j01[~straight]) < 0 if (~straight).any() else False
    else:
        fx = np.median(j00[straight]) < 0 if straight.any() else False
        fy = np.median(j11[straight]) < 0 if straight.any() else False
    return ix, iy, su, sv, how, (bool(tr), bool(fx), bool(fy))


def turn(block, tr, fx, fy):
    if tr:
        block = block.transpose(1, 0, 2)
    if fx:
        block = block[:, ::-1]
    if fy:
        block = block[::-1]
    return block


def template_colours(tex, faces):
    """A texturemap paints every face of one direction in one colour: the median per face name."""
    out = {}
    for name in FACE_NORMAL:
        px = []
        for fd in faces:
            if fd["face"] != name:
                continue
            x0, y0, x1, y1 = rect(fd["uv"])
            reg = tex[y0:y1, x0:x1].reshape(-1, 4)
            px.append(reg[reg[:, 3] > 8])
        px = np.concatenate(px) if px else np.zeros((0, 4), np.uint8)
        if len(px):
            vals, counts = np.unique(px, axis=0, return_counts=True)
            out[name] = vals[counts.argmax()]
    return out


def png_bytes(arr):
    buf = io.BytesIO()
    Image.fromarray(arr).save(buf, "PNG")
    return buf.getvalue()


def cmd_refit(a):
    import tempfile
    tmp = tempfile.mkdtemp(prefix="refit_")
    job, why = prepare(a.dcm, tmp)
    if job is None:
        print(why or "no detail cubes in this model")
        return 1
    tw, th = job["tw"], job["th"]
    plan = survey(job, tmp)
    todo = list(plan["union"])
    print(f"old model {job['commit']}: {len(todo)} cubes to paint: " + ", ".join(c["bone"] for c in todo))
    if not todo:
        return 0
    bb_cubes, bb_faces = load(batch.read_bbmodel(job["bb_path"]))
    pair = {}                                   # .dcm cube index -> .bbmodel cube
    for c in job["new_cubes"]:
        o = same_box(c, bb_cubes)
        if o is not None:
            pair[c["i"]] = o
    back = {id(o): i for i, o in pair.items()}
    fresh_ids = {c["i"] for c in plan["fresh"]}
    while True:
        todo_ids = {c["i"] for c in todo}
        bb_todo = {id(pair[i]) for i in todo_ids if i in pair}
        dest = rects_mask([fd for c in todo for fd in c["faces"].values()], tw, th)
        # A new or re-cut cube that the converter laid on texels we are about to repaint (the Velociraptor
        # forehead, laid on the old head box) is painted on its own .dcm island too.
        more = {back[id(fd["cube"])] for fd in bb_faces
                if id(fd["cube"]) not in bb_todo and back.get(id(fd["cube"])) in fresh_ids
                and rects_mask([fd], tw, th)[dest].any()}
        if not more:
            break
        extra = [c for c in job["new_cubes"] if c["i"] in more]
        print("  also painted, because the converter laid them on these texels: " + ", ".join(c["bone"] for c in extra))
        todo += extra
    todo_names = {c["bone"] for c in todo}
    # texels other cubes of this model use, in the .dcm map and in the converted .bbmodel
    used = rects_mask([fd for fd in job["new_faces"] if fd["cube"]["i"] not in todo_ids], tw, th)
    missing = [c["bone"] for c in todo if c["i"] not in pair]
    if missing:
        print("  not found in the .bbmodel by position (their faces stay as they are): " + ", ".join(missing))
    used |= rects_mask([fd for fd in bb_faces if id(fd["cube"]) not in bb_todo], tw, th)
    clash = [f"{c['bone']}.{fd['face']}" for c in todo for fd in c["faces"].values()
             if rects_mask([fd], tw, th)[used].any()]
    if clash:
        print("  STOP: these faces' .dcm islands are used by other cubes: " + ", ".join(clash))
        for label, faces in ((".dcm", [fd for fd in job["new_faces"] if fd["cube"]["i"] not in todo_ids]),
                             (".bbmodel", [fd for fd in bb_faces if id(fd["cube"]) not in bb_todo])):
            users = sorted({f"{fd['cube']['bone']}.{fd['face']} {[round(v, 2) for v in fd['uv']]}"
                            for fd in faces if rects_mask([fd], tw, th)[dest].any()})
            print(f"    in the {label} map: " + "; ".join(users))
        return 2
    recut_mask = rects_mask(plan["recut_faces"], tw, th)

    out_root = job["dir"] if a.apply else os.path.join(a.out, job["stem"])
    assets_tex = os.path.dirname(job["dir"])
    written = {}
    for row in plan["skins"]:
        name, paths, otex, k, alpha = row["name"], row["paths"], row["otex"], row["k"], row["alpha"]
        if row["status"] not in ("refit", "texturemap"):
            print(f"  skin {name}: left alone, {row['why']}")
            continue
        # A skin that fits a sister model as well as this one is shared: the texels the sister's other cubes
        # use are not ours to change.
        sib_used, stop = np.zeros((th, tw), bool), None
        for sib in row["shared"]:
            hit = sorted({fd["cube"]["bone"] for fd in sib["faces"]
                          if fd["cube"]["bone"] not in todo_names and rects_mask([fd], tw, th)[dest].any()})
            if hit:
                stop = (sib["file"], hit)
            sib_used |= rects_mask(sib["faces"], tw, th)
        if stop:
            print(f"  skin {name}: NOT refit, {stop[0]} shares it and its cubes use our islands: " + ", ".join(stop[1]))
            continue
        stale = recut_mask & ~used & ~dest & ~sib_used      # old paint of the re-cut cubes, sampled by nothing now
        s_skin = Source(job["old_cubes"], job["old_faces"], plan["recut"], row["solid"])
        is_map = row["status"] == "texturemap"
        colours = template_colours(otex, job["old_faces"]) if is_map else None
        moves = [(fd,) + block_moves(fd, s_skin) for c in todo for fd in c["faces"].values()]
        hows = np.concatenate([m[5] for m in moves])
        big_stale = np.repeat(np.repeat(stale, k, 0), k, 1)
        for p in paths:
            orig = original(p)
            img = np.asarray(Image.open(p).convert("RGBA")).copy()
            if img.shape[1] // tw != k or img.shape[0] // th != k or orig.shape != img.shape:
                continue
            img[big_stale] = 0
            for fd, ix, iy, su, sv, how, (tr, fx, fy) in moves:
                if is_map:
                    col = colours.get(fd["face"])
                    for x, y in zip(ix, iy):
                        img[y * k:(y + 1) * k, x * k:(x + 1) * k] = col if col is not None else 0
                    continue
                for x, y, u, v, h in zip(ix, iy, su, sv, how):
                    if h == 3:
                        img[y * k:(y + 1) * k, x * k:(x + 1) * k] = 0
                        continue
                    sx, sy = min(int(u), tw - 1), min(int(v), th - 1)
                    img[y * k:(y + 1) * k, x * k:(x + 1) * k] = \
                        turn(orig[sy * k:(sy + 1) * k, sx * k:(sx + 1) * k], tr, fx, fy)
            rel = os.path.relpath(p, assets_tex)
            dst = p if a.apply else os.path.join(a.out, job["stem"], rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            Image.fromarray(img).save(dst)
            written[p] = img
        print(f"  skin {name}: {len(paths)} file(s) refit; {len(hows)} texels: ray {int((hows == 0).sum())}, "
              f"nearest re-cut face {int((hows == 1).sum())}, nearest other face {int((hows == 2).sum())}, "
              f"no source {int((hows == 3).sum())}")

    # the converted model: the painted cubes take the .dcm's own UV rects; textures are embedded again
    bb = job["bb"]
    els = {e["uuid"]: e for e in bb["elements"]}
    changed = {}
    for c in todo:
        o = pair.get(c["i"])
        if o is None:
            continue
        el = els[o["el"]["uuid"]]
        for face, fd in c["faces"].items():
            el["faces"][face]["uv"] = [batch.tidy(v) for v in fd["uv"]]
        el["box_uv"] = False
        changed.setdefault(o["bone"], []).append(el)
    for name, paths in job["skins"]:
        t = bb["textures"][int(name.split(":", 1)[0])]
        if not all(p in written for p in paths):
            continue
        if t.get("layers"):
            by_name = {os.path.splitext(os.path.basename(p))[0]: p for p in paths}
            for layer in t["layers"]:
                if layer["name"] in by_name:
                    layer["data_url"] = batch.data_url(png_bytes(written[by_name[layer["name"]]]))
        comp = Image.fromarray(written[paths[0]])
        for p in paths[1:]:
            if written[p].shape == written[paths[0]].shape:
                comp = Image.alpha_composite(comp, Image.fromarray(written[p]))
        t["source"] = batch.data_url(png_bytes(np.asarray(comp)))
    bb_out = job["bb_path"] if a.apply else os.path.join(out_root, os.path.basename(job["bb_path"]))
    os.makedirs(os.path.dirname(bb_out), exist_ok=True)
    with open(bb_out, "w", encoding="utf-8") as f:
        json.dump(bb, f, separators=(",", ":"))
    geo_in = job["bb_path"][:-len(".bbmodel")] + ".geo.json"
    if os.path.exists(geo_in):
        geo = json.load(open(geo_in, encoding="utf-8"))
        gb = {b["name"]: b for b in geo["minecraft:geometry"][0]["bones"]}
        groups = {g["uuid"]: g for g in bb["groups"]}

        def cube_order(nodes, out):
            for n in nodes:
                if isinstance(n, str):
                    continue
                out[groups[n["uuid"]]["name"]] = [c for c in n["children"] if isinstance(c, str)]
                cube_order(n["children"], out)
            return out
        order = cube_order(bb["outliner"], {})
        for bone, changed_els in changed.items():
            for el in changed_els:
                g = gb[bone]["cubes"][order[bone].index(el["uuid"])]
                uv = {}
                for face in ("north", "east", "south", "west", "up", "down"):
                    u0, v0, u1, v1 = el["faces"][face]["uv"]
                    if face in ("up", "down"):
                        u0, v0, u1, v1 = u1, v1, u0, v0
                    uv[face] = {"uv": [u0, v0], "uv_size": [batch.tidy(u1 - u0), batch.tidy(v1 - v0)]}
                g["uv"] = uv
                g.pop("mirror", None)
        with open(bb_out[:-len(".bbmodel")] + ".geo.json", "w", encoding="utf-8") as f:
            json.dump(geo, f, indent="\t")
    print(f"  wrote {bb_out}")
    return 0


def main():
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    c = sub.add_parser("check")
    c.add_argument("root")
    c.add_argument("--only", default="")
    r = sub.add_parser("refit")
    r.add_argument("dcm")
    r.add_argument("--out")
    r.add_argument("--apply", action="store_true")
    a = ap.parse_args()
    if a.cmd == "check":
        return cmd_check(a)
    if not a.apply and not a.out:
        ap.error("refit needs --out <dir> or --apply")
    return cmd_refit(a)


if __name__ == "__main__":
    sys.exit(main())
