"""Kit for building cuboid Blockbench gate models from the real JWE3 gate meshes.
Game axes: x = depth (through the gate), y = along the gate, z = up, in metres.
Model axes: X = along the gate, Y = up, Z = depth (front = -Z), 11.43 units per metre (7 m opening = 80 units = 5 blocks)."""
import json, os, base64, io, uuid, numpy as np
from PIL import Image, ImageDraw
LOD0 = "C:/Users/kgumm/Documents/Minecraft Modding/JWE3 Model Extract/lod0"
S = 11.43
def load(name):
    d = json.load(open(os.path.join(LOD0, name + ".json")))
    return [(p["mat"], np.array(p["v"]), np.array(p["t"])) for p in d["parts"]], d["bones"]
def components(v, t):
    key = {}; idx = np.array([key.setdefault(tuple(p), len(key)) for p in np.round(v, 3)]); par = list(range(len(key)))
    def f(a):
        while par[a] != a: par[a] = par[par[a]]; a = par[a]
        return a
    for a, b, c in idx[t]: par[f(b)] = f(a); par[f(c)] = f(a)
    g = {}
    for ti, tr in enumerate(t): g.setdefault(f(idx[tr[0]]), []).append(ti)
    return [np.array(c) for c in g.values()]
def table(name, min_size=0.0):
    """Print one row per connected mesh piece: its box in metres and in model units, and how box-like it is."""
    parts, bones = load(name); print("==", name, "bones", bones)
    for mat, v, t in parts:
        cs = components(v, t); print("--", mat, "pieces", len(cs))
        rows = []
        for c in cs:
            vv = np.unique(np.round(v[np.unique(t[c])], 3), axis=0); mn, mx = vv.min(0), vv.max(0)
            if (mx - mn).max() < min_size: continue
            rows.append((mn, mx, len(c), len(vv)))
        rows.sort(key=lambda r: (round(r[0][1], 1), r[0][2]))
        for mn, mx, n, nv in rows:
            s = mx - mn
            print("  y %8.3f..%8.3f z %7.3f..%7.3f x %7.3f..%7.3f | L %.3f H %.3f D %.3f m | units L %.1f H %.1f D %.1f | tris %d verts %d" % (mn[1], mx[1], mn[2], mx[2], mn[0], mx[0], s[1], s[2], s[0], s[1]*S, s[2]*S, s[0]*S, n, nv))
def piece_verts(name, mat, ylo, yhi, zlo=-1e9, zhi=1e9):
    """Unique vertices (metres) of material `mat` inside a y/z window, to read a piece's real profile."""
    parts, _ = load(name); out = []
    for m, v, t in parts:
        if m != mat: continue
        k = (v[:, 1] >= ylo) & (v[:, 1] <= yhi) & (v[:, 2] >= zlo) & (v[:, 2] <= zhi); out.append(v[k])
    return np.unique(np.round(np.concatenate(out), 3), axis=0)
def rot(az, el):
    a, e = np.radians(az), np.radians(el)
    Rz = np.array([[np.cos(a), -np.sin(a), 0], [np.sin(a), np.cos(a), 0], [0, 0, 1]])
    M = np.array([[0, 1, 0], [0, 0, 1], [1, 0, 0]]) @ Rz
    Re = np.array([[1, 0, 0], [0, np.cos(e), -np.sin(e)], [0, np.sin(e), np.cos(e)]])
    return Re @ M
def render_real(models, out, az=35, el=15, size=(1600, 1000)):
    """models = [(name, (dx,dy,dz) offset in metres), ...]. Plain flat colour per material, painter-sorted. az 0 = one face, 180 = other face, 90 = end view; el 90 = top."""
    R = rot(az, el); L = np.array([0.4, -0.5, 0.76]); L /= np.linalg.norm(L); items = []; pal = {}
    for name, off in models:
        for mat, v, t in load(name)[0]:
            c = pal.setdefault(mat, tuple(int(x) for x in (np.array([90, 96, 104]) + (hash(mat) % 7) * np.array([14, 12, 9])) ))
            v = v + np.array(off)
            for tr in t:
                P = v[tr]; n = np.cross(P[1] - P[0], P[2] - P[0]); ln = np.linalg.norm(n)
                if ln < 1e-9: continue
                sh = 0.45 + 0.55 * abs((n / ln) @ L); Q = P @ R.T
                items.append((Q[:, 2].mean(), Q[:, :2], tuple(int(k * sh) for k in c)))
    allp = np.concatenate([q for _, q, _ in items]); mn, mx = allp.min(0), allp.max(0)
    sc = min((size[0] - 80) / (mx[0] - mn[0]), (size[1] - 80) / (mx[1] - mn[1]))
    im = Image.new("RGB", size, (245, 245, 245)); dr = ImageDraw.Draw(im)
    for dep, q, c in sorted(items, key=lambda i: i[0]):
        dr.polygon([(40 + (x - mn[0]) * sc, size[1] - 40 - (y - mn[1]) * sc) for x, y in q], fill=c, outline=tuple(max(0, k - 40) for k in c))
    im.save(out)
class BB:
    """Writes a GeckoLib .bbmodel made of cubes with one flat colour swatch per colour name."""
    def __init__(self, name, colours):
        self.name = name; self.colours = colours; self.keys = list(colours); self.els = []; self.groups = {}; self.kids = {}; self.parent = {}
    def group(self, name, origin=(0, 0, 0), parent=None):
        self.groups[name] = dict(uuid=str(uuid.uuid4()), name=name, origin=list(origin), rotation=[0, 0, 0], export=True, visibility=True, mirror_uv=False, reset=False, color=0, autouv=0, shade=True, locked=False)
        self.kids[name] = []; self.parent[name] = parent
    def cube(self, name, a, b, group, colour, origin=None, rotation=None, faces=None):
        """a, b = min and max corners in model units. colour = swatch name; faces = {face: swatch} overrides. rotation in degrees about `origin`."""
        fs = {}
        for f in ("north", "east", "south", "west", "up", "down"):
            i = self.keys.index((faces or {}).get(f, colour)); u, v = (i % 16) * 4, (i // 16) * 4
            fs[f] = {"uv": [u + 1, v + 1, u + 3, v + 3], "texture": 0}
        e = dict(uuid=str(uuid.uuid4()), name=name, origin=list(origin) if origin else [(a[i] + b[i]) / 2 for i in range(3)], color=0, type="cube")
        e.update({"from": list(a), "to": list(b), "box_uv": False, "faces": fs, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True, "autouv": 0})
        if rotation: e["rotation"] = list(rotation)
        self.els.append(e); self.kids[group].append(e["uuid"])
    def write(self, path):
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        for i, k in enumerate(self.keys):
            c = self.colours[k]; c = tuple(int(c[j:j + 2], 16) for j in (0, 2, 4)) + (255,)
            ImageDraw.Draw(im).rectangle([(i % 16) * 4, (i // 16) * 4, (i % 16) * 4 + 3, (i // 16) * 4 + 3], fill=c)
        buf = io.BytesIO(); im.save(buf, "PNG")
        tex = dict(uuid=str(uuid.uuid4()), name=self.name, source="data:image/png;base64," + base64.b64encode(buf.getvalue()).decode(), path="", width=64, height=64, uv_width=64, uv_height=64, folder="", namespace="", id="0", particle=False, use_as_default=False, layers_enabled=False, sync_to_project="", render_mode="default", render_sides="auto", frame_time=1, frame_order_type="loop", frame_order="", frame_interpolate=False, visible=True, internal=True, saved=False, relative_path="")
        def node(g): return dict(uuid=self.groups[g]["uuid"], isOpen=False, children=[node(c) for c in self.groups if self.parent[c] == g] + self.kids[g])
        m = dict(meta=dict(format_version="5.0", model_format="geckolib_model", box_uv=False), name=self.name, model_identifier="", visible_box=[1, 1, 0], resolution=dict(width=64, height=64), elements=self.els, groups=list(self.groups.values()), outliner=[node(g) for g in self.groups if self.parent[g] is None], textures=[tex], variable_placeholders="", variable_placeholder_buttons=[], timeline_setups=[], unhandled_root_fields={})
        json.dump(m, open(path, "w")); print(path, len(self.els), "cubes")
