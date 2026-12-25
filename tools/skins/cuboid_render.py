"""Draws a cuboid model from four sides with nearest texels. Space: Blockbench (north = -z, east = +x)."""
import json, math
import numpy as np

def rot(d):
    x, y, z = np.radians(d)
    X = np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])
    Y = np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
    Z = np.array([[math.cos(z),-math.sin(z),0],[math.sin(z),math.cos(z),0],[0,0,1]])
    return Z @ Y @ X

def about(d, piv):
    m = np.eye(4); r = rot(d); p = np.array(piv, float)
    m[:3,:3] = r; m[:3,3] = p - r @ p
    return m

def corners(x0,y0,z0,x1,y1,z1):
    """per face: top-left corner, the step along u, the step along v"""
    return {"north": ((x1,y1,z0),(x0-x1,0,0),(0,y0-y1,0)), "south": ((x0,y1,z1),(x1-x0,0,0),(0,y0-y1,0)),
            "east": ((x1,y1,z1),(0,0,z0-z1),(0,y0-y1,0)), "west": ((x0,y1,z0),(0,0,z1-z0),(0,y0-y1,0)),
            "up": ((x0,y1,z0),(x1-x0,0,0),(0,0,z1-z0)), "down": ((x0,y0,z1),(x1-x0,0,0),(0,0,z0-z1))}

def quad(m, g, rect, bone, face):
    tl, re, de = (np.array(v, float) for v in g)
    return dict(tl=(m @ np.append(tl,1))[:3], re=m[:3,:3] @ re, de=m[:3,:3] @ de, rect=rect, bone=bone, face=face)

def rects(c):
    """face: (u, v, width, height) from the face's top-left corner, as GeckoLib reads the cube"""
    if isinstance(c["uv"], dict):
        out = {}
        for n, uv in c["uv"].items():
            (u,v),(w,h) = uv["uv"], uv["uv_size"]
            out[n] = (u+w, v+h, -w, -h) if n in ("up","down") else (u,v,w,h)
        return out
    (u,v),(x,y,z) = c["uv"], (math.floor(s) for s in c["size"])
    out = {"east":(u,v+z,z,y), "north":(u+z,v+z,x,y), "west":(u+z+x,v+z,z,y), "south":(u+2*z+x,v+z,x,y),
           "up":(u+z+x,v+z,-x,-z), "down":(u+z+2*x,v,-x,z)}
    if c.get("mirror"):
        out = {k:(a+w,b,-w,h) for k,(a,b,w,h) in out.items()}; out["east"],out["west"] = out["west"],out["east"]
    return out

def load_geo(path):
    g = json.load(open(path, encoding="utf-8"))["minecraft:geometry"][0]
    by = {b["name"]: b for b in g["bones"]}; mats = {}
    def mat(n):
        if n not in by: return np.eye(4)
        if n not in mats:
            b = by[n]; p = b.get("pivot",[0,0,0]); r = b.get("rotation",[0,0,0])
            mats[n] = mat(b.get("parent")) @ about([-r[0],-r[1],r[2]], [-p[0],p[1],p[2]])
        return mats[n]
    out = []
    for b in g["bones"]:
        for c in b.get("cubes", []):
            o, s, f = c["origin"], c["size"], c.get("inflate",0) or 0
            m = mat(b["name"])
            if c.get("rotation"):
                p, r = c.get("pivot",[0,0,0]), c["rotation"]
                m = m @ about([-r[0],-r[1],r[2]], [-p[0],p[1],p[2]])
            geom = corners(-(o[0]+s[0])-f, o[1]-f, o[2]-f, -o[0]+f, o[1]+s[1]+f, o[2]+s[2]+f)
            for n, rect in rects(c).items():
                out.append(quad(m, geom[n], rect, b["name"], n))
    return out

def load_bb(path):
    d = json.load(open(path, encoding="utf-8")); el = {e["uuid"]: e for e in d["elements"]}; out = []
    groups = {g["uuid"]: g for g in d.get("groups", [])}  # Blockbench 5 keeps the bones apart from the tree
    def walk(nodes, m, name):
        for n in nodes:
            if isinstance(n, dict):
                n = {**groups.get(n["uuid"], {}), **n}
                walk(n["children"], m @ about(n.get("rotation",[0,0,0]), n["origin"]), n["name"]); continue
            e = el[n]
            if e.get("type","cube") != "cube": continue
            f = e.get("inflate",0) or 0; a, b = e["from"], e["to"]
            mm = m @ about(e.get("rotation",[0,0,0]), e.get("origin",[0,0,0]))
            geom = corners(a[0]-f,a[1]-f,a[2]-f,b[0]+f,b[1]+f,b[2]+f)
            for k, fc in e["faces"].items():
                if fc.get("texture") is None: continue
                u0,v0,u1,v1 = fc["uv"]
                out.append(quad(mm, geom[k], (u0,v0,u1-u0,v1-v0), name, k))
    walk(d["outliner"], np.eye(4), None)
    return out

VIEWS = {  # direction to the camera, right on the picture; the animal looks to -z
    "side": ((1,0,0),(0,0,-1)), "top": ((0,1,0),(0,0,-1)), "belly": ((0,-1,0),(0,0,-1)), "front": ((0,0,-1),(-1,0,0)),
    "back": ((0,0,1),(1,0,0)), "left": ((-1,0,0),(0,0,1)), "quarter": ((1,.55,-.8),(-.8,0,-1))}
L0 = np.array([0.2,1.0,-0.7]); L0 /= np.linalg.norm(L0)
L1 = np.array([-0.2,1.0,0.7]); L1 /= np.linalg.norm(L1)

def project(quads, view, cover, sc, ss=2, pad=8, box=None):
    """(U, V, shade, hit, quad index) of each picture pixel; cover = alpha > 0 per texel"""
    cam, right = (np.array(v, float) for v in VIEWS[view]); cam /= np.linalg.norm(cam); right /= np.linalg.norm(right)
    up = np.cross(cam, right); sc = sc*ss; ts = cover.shape[0]/256
    if up[1] < -1e-6: up = -up  # never mirrored: the views above are right-handed
    pts = np.array([q["tl"]+i*q["re"]+j*q["de"] for q in quads for i in (0,1) for j in (0,1)])
    sx, sy = pts @ right, -(pts @ up)
    W = int((sx.max()-sx.min())*sc + 2*pad*ss)//ss*ss; H = int((sy.max()-sy.min())*sc + 2*pad*ss)//ss*ss
    org = np.array([pad*ss - sc*sx.min(), pad*ss - sc*sy.min()])
    U = np.zeros((H,W),int); V = U.copy(); Q = U.copy()-1; SH = np.zeros((H,W)); Zb = np.full((H,W),-1e9)
    for qi, q in enumerate(quads):
        re, de = q["re"], q["de"]; n = np.cross(de, re); nn = np.linalg.norm(n)
        if nn < 1e-9: continue
        n /= nn
        if n @ cam <= 1e-6: continue
        shade = min(1., .82 + .18*(max(0,n@L0)+max(0,n@L1)))
        s0 = org + sc*np.array([q["tl"]@right, -(q["tl"]@up)])
        e1 = sc*np.array([re@right, -(re@up)]); e2 = sc*np.array([de@right, -(de@up)])
        det = e1[0]*e2[1]-e1[1]*e2[0]
        if abs(det) < 1e-3: continue
        p = np.array([s0,s0+e1,s0+e2,s0+e1+e2])
        x0,y0 = np.maximum(np.floor(p.min(0)).astype(int),0); x1,y1 = np.minimum(np.ceil(p.max(0)).astype(int)+1,[W,H])
        if x1<=x0 or y1<=y0: continue
        yy,xx = np.mgrid[y0:y1,x0:x1]; dx = xx+.5-s0[0]; dy = yy+.5-s0[1]
        s = (dx*e2[1]-dy*e2[0])/det; t = (dy*e1[0]-dx*e1[1])/det
        ok = (s>=0)&(s<1)&(t>=0)&(t<1)
        u,v,w,h = q["rect"]
        uu = np.floor((u+s*w)*ts - (1e-6 if w<0 else 0)).astype(int).clip(0,cover.shape[1]-1)
        vv = np.floor((v+t*h)*ts - (1e-6 if h<0 else 0)).astype(int).clip(0,cover.shape[0]-1)
        z = q["tl"]@cam + s*(re@cam) + t*(de@cam); zb = Zb[y0:y1,x0:x1]
        ok &= cover[vv,uu] & (z>zb)
        zb[ok]=z[ok]; U[y0:y1,x0:x1][ok]=uu[ok]; V[y0:y1,x0:x1][ok]=vv[ok]; SH[y0:y1,x0:x1][ok]=shade; Q[y0:y1,x0:x1][ok]=qi
    return U,V,SH,Q>=0,Q

BG = np.array([236,236,232.])
def draw(tex, proj, flat=False):
    from PIL import Image
    U,V,SH,hit,_ = proj
    img = np.where(hit[...,None], tex[V,U,:3]*(1 if flat else SH[...,None]), BG)
    H,W = hit.shape
    return Image.fromarray(np.clip(img+.5,0,255).astype(np.uint8)).resize((W//2,H//2),Image.BOX)
