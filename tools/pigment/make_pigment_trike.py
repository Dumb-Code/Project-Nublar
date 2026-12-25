"""Triceratops V2 pigment studies. Run with python -B make_pigment_trike.py.
Based on the fix10 Brachiosaurus studies and the approved rex palette.
All four open-eye reference stacks must match before writing any PNG.
"""
import argparse
from pathlib import Path
from itertools import product
import struct
import zlib
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
ART = OUT.parents[3] / "ProjectNublar-Assets/assets/dinosaurs/triceratops"
SKINS = ART / "textures/_skins/v2"
SETS = {
    "nublar_female": ("jp_female", 1),
    "nublar_male": ("jp_male", 2),
    "sorna_female": ("jp3_female", 1),
    "sorna_male": ("jp3_male", 1),
}
N = 1024


def read_layers(key):
    skin, horn = SETS[key]
    paths = sorted((SKINS/skin).glob("*.png"), key=lambda p: int(p.stem.split("_")[-2]))
    files = {p.stem.split("_")[-1].replace("eyeyelids","eyelids"): p for p in paths}
    files["horns"] = SKINS/f"horns/Brown/Trike_Brown_Horn1_v{horn}.png"
    layers = {k:np.array(Image.open(p).convert("RGBA")) for k,p in files.items()}
    assert all(a.shape==(N,N,4) for a in layers.values())
    # Eyelids replace both eyes for a blink. Export them separately.
    showcase = ART/"textures/showcase/v2"/f"triceratops_V2_{key}_{skin.split('_')[0].upper()}_brown_horn1.png"
    reference = np.array(Image.open(showcase).convert("RGBA"))
    assert np.array_equal(stack(layers),reference), showcase
    print(key, files["horns"].name, "showcase exact", flush=True)
    return files,layers,reference


def box_uv(cube):
    u,v = cube["uv"]
    w,h,d = cube["size"]
    return dict(north=(u+d,v+d,w,h), east=(u,v+d,d,h),
                west=(u+d+w,v+d,d,h), south=(u+d+w+d,v+d,w,h),
                up=(u+d,v,w,d), down=(u+d+w,v+d,w,-d))


def rotation(degrees):
    x, y, z = np.radians(degrees) * [-1, -1, 1]
    a, b, c = np.cos([x, y, z])
    d, e, f = np.sin([x, y, z])
    return (np.array([[c, -f, 0], [f, c, 0], [0, 0, 1]]) @
            np.array([[b, 0, e], [0, 1, 0], [-e, 0, b]]) @
            np.array([[1, 0, 0], [0, a, -d], [0, d, a]]))


def geometry():
    """Bedrock -> Blockbench axes and per-face UVs as in dust_trail.py."""
    path = ART/"models/triceratops_adult_V2.geo.json"
    geo = json.loads(path.read_bytes())["minecraft:geometry"][0]
    scale = N / np.array([geo["description"]["texture_" + k] for k in ("width", "height")])
    assert (scale == 4).all(), "Unexpected V2 atlas size"
    transforms = {}
    for bone in geo["bones"]:
        name = bone["name"]
        pivot = np.array(bone["pivot"]) * [-1, 1, 1]
        parent, offset = transforms[bone["parent"]] if "parent" in bone else (np.eye(3), 0)
        rot = parent @ rotation(bone.get("rotation", [0,0,0]))
        shift = offset + (parent - rot) @ pivot
        transforms[name] = rot, shift
        # Brown Horn1 paints the second pair of brow horn UV islands.
        if name.startswith(("hornLeft","hornRight")) and not name.endswith("2"):
            continue
        for cube in bone.get("cubes", []):
            x, y, z = cube["origin"]
            w, h, l = cube["size"]
            pad = cube.get("inflate", 0)
            x, y, z = -x-w-pad, y-pad, z-pad
            w, h, l = w+2*pad, h+2*pad, l+2*pad
            X, Y, Z = x + w, y + h, z + l
            # Top left, right edge and down edge, in model units.
            sides = {
                "north": ((X,Y,z), (-w,0,0), (0,-h,0)),
                "south": ((x,Y,Z), (w,0,0), (0,-h,0)),
                "east": ((X,Y,Z), (0,0,-l), (0,-h,0)),
                "west": ((x,Y,z), (0,0,l), (0,-h,0)),
                "up": ((x,Y,z), (w,0,0), (0,0,l)),
                "down": ((x,y,Z), (w,0,0), (0,0,-l)),
            }
            layout = (box_uv(cube) if isinstance(cube["uv"], list) else
                      {k: (*f["uv"], *f["uv_size"]) for k,f in cube["uv"].items()})
            for side, (u,v,du,dv) in layout.items():
                if not du or not dv:
                    continue
                start, end = np.array([u,v]), np.array([u+du,v+dv])
                if side in ("up", "down"):
                    start, end = end, start
                if cube.get("mirror"):
                    side = {"east":"west","west":"east"}.get(side,side)
                    start[0],end[0] = end[0],start[0]
                start, span = start*scale, (end-start)*scale
                assert np.all((start >= 0) & (start <= N) & (end*scale >= 0) & (end*scale <= N)), name
                p, r, t = sides[side]
                yield name, rot @ p + shift, rot @ r, rot @ t, (*start, *span)





def surface(faces):
    """One 3D position per UV texel centre, including signed UV sizes.
    First owner wins if two faces share texels.
    """
    xyz = np.full((N, N, 3), np.nan, np.float32)
    for _, p, r, t, (u, v, w, h) in faces:
        x, y = sorted([int(u), int(u+w)]), sorted([int(v), int(v+h)])
        box = xyz[slice(*y), slice(*x)]
        i = (np.arange(*x) + .5 - u) / w
        j = (np.arange(*y) + .5 - v) / h
        np.copyto(box, p + i[:,None]*r + j[:,None,None]*t, where=np.isnan(box))
    return xyz



def runs(tile):
    """Distances between visible colour transitions along the first axis."""
    cuts = np.flatnonzero((tile[1:] != tile[:-1]).any(axis=1)) + 1
    return np.diff(np.r_[0, cuts, len(tile)])


def cells(faces, layers, xyz):
    # Refit stretched the art nonuniformly. Use each base face's own edge
    # positions. In a long flat run borrow cuts from the overlays, then
    # interpolate missing lines at the measured median pitch.
    paint = [a.view(np.uint32).squeeze() for k,a in layers.items() if k not in FEATURES]
    regions, lengths = [], [[], []]
    for _,_,_,_,(u,v,w,h) in faces:
        x,X = sorted((int(u),int(u+w)))
        y,Y = sorted((int(v),int(v+h)))
        rect = np.s_[y:Y,x:X]
        regions.append(rect)
        for sizes, tile in zip(lengths, (paint[0][rect].T,paint[0][rect])):
            sizes.extend(runs(tile))
    pitch = [int(np.median(axis)) for axis in lengths]
    assert pitch == [4,4]
    print("Median base step in texels (u,v)", pitch, flush=True)

    def divisions(rect, axis):
        tiles = [layer[rect].swapaxes(0,axis) for layer in paint]
        typical = pitch[1-axis]
        edges = [0]
        for width in runs(tiles[0]):
            start = edges[-1]
            end = start + width
            if width > 1.8*typical:
                overlay = set()
                for tile in tiles[1:]:
                    overlay.update(np.cumsum(runs(tile)))
                for cut in np.linspace(start,end,round(width/typical)+1)[1:-1]:
                    near = [e for e in overlay if abs(e-cut) <= 1 and e-edges[-1]>=2]
                    edges.append(min(near,key=lambda e: (abs(e-cut),e)) if near else round(cut))
            edges.append(end)
        return np.repeat(np.arange(len(edges)-1),np.diff(edges))

    ids = np.full((N,N),-1,np.int32)
    offset = 0
    grid = []
    for face,rect in enumerate(regions):
        i,j = divisions(rect,1), divisions(rect,0)
        # Some hidden faces reuse atlas areas. Keep the first owner.
        mapping = j[:,None]*(i[-1]+1) + i
        rows,cols = np.indices((j[-1]+1,i[-1]+1))
        grid.append(np.column_stack((np.full(rows.size,face),rows.ravel(),cols.ravel())))
        current = ids[rect]
        free = current < 0
        current[free] = mapping[free] + offset
        offset += mapping.max()+1
    valid = ids >= 0
    used, first, inv, count = np.unique(ids[valid], return_index=True,
                                     return_inverse=True, return_counts=True)
    ids[valid] = inv
    pts = np.column_stack([np.bincount(inv, col)/count for col in xyz[valid].T])
    return ids, pts, np.flatnonzero(valid)[first], np.concatenate(grid)[used]


def check_grid(name, mask, ids, first):
    # Check actual full-resolution membership, including irregular cells.
    mapped = ids>=0
    if mask[~mapped].any() or not np.array_equal(mask[mapped],mask.ravel()[first][ids[mapped]]):
        raise ValueError(f"{name} has off-grid edges")
    if not mask.any() or mask[mapped].all():
        raise ValueError(f"{name} is empty or covers the entire animal")


def body_region(bone):
    if bone.startswith("tail"):
        return "tail"
    if bone.startswith(("thigh","calf","ankle","foot","delt","bicep","forearm")):
        return "leg"
    if bone.startswith(("neck","throat")):
        return "neck"
    if bone.startswith(("hips","body","shoulder","chest","belly","pubis")):
        return "torso"
    return "head"


def grow(layers, faces, points, ids, first, grid, ripple):
    """D953: add half the original pattern area, in whole painted cells."""
    key = next(k for k in ("darker-color","dark-green","osteoderms") if k in layers)
    source = layers[key]
    valid = ids>=0
    area = np.bincount(ids[valid])

    # Retain the Triceratops majority test on irregular refitted cells.
    def marked_cells(layer):
        covered = valid & (layer[...,3]>=128)
        return 2*np.bincount(ids[covered],minlength=len(points)) >= area

    marked = marked_cells(source)
    seeds = np.flatnonzero(marked)
    strength = np.bincount(ids[valid],weights=source[valid,3])/area
    face = grid[:,0]
    uv = grid[:,1:]
    region = np.array([body_region(f[0]) for f in faces])[face]
    blocked = ~marked_cells(layers["base"])
    for feature in FEATURES | {"white","purple","green-spots","head-details","diamond-pattern",
                               "snout","feet","osteoderms"}:
        if feature in layers and feature!=key:
            blocked[ids[valid & (layers[feature][...,3]>=128)]] = True

    # Rank only neighbours of the original marks. Use actual cell steps on
    # a face and model distances across seams, as on Gallimimus.
    score = np.full(len(points),np.inf)
    donor = np.full(len(points),-1,int)
    free = ~(marked|blocked)
    # Broad trike markings need more than one ring of neighbours.
    # This search bound only limits candidates. The quota decides growth.
    radius = 4.1
    for f in np.unique(face[free]):
        dest = np.flatnonzero(free & (face==f))
        lo,hi = points[dest].min(0)-radius,points[dest].max(0)+radius
        nearby = ((points[seeds]>=lo)&(points[seeds]<=hi)).all(1)
        near = seeds[nearby & (region[seeds]==region[dest[0]])]
        if not len(near):
            continue
        step = uv[dest,None]-uv[near]
        same = face[near]==f
        model = np.linalg.norm(points[dest,None]-points[near],axis=2)
        dist = np.where(same,np.linalg.norm(step,axis=2),np.maximum(.95,model)+.28)
        best = dist.argmin(1)
        d = dist[np.arange(len(dest)),best]
        donor[dest] = near[best]
        # Prefer translucent edges and leave gaps between opposing marks.
        touches = ((dist<1.06)&same)[:,:,None]
        bridge = ((touches&(step==1)).any(1)&(touches&(step==-1)).any(1)).any(1)
        rank = d-.25*strength[dest]/128+.135*ripple[dest]+.45*bridge
        score[dest] = np.where(d<=radius,rank,np.inf)

    # Share growth across body regions, rounding only once per animal.
    target = (len(seeds)+1)//2
    ranked = np.flatnonzero(np.isfinite(score))
    ranked = ranked[np.argsort(score[ranked],kind="stable")]
    grown = np.zeros_like(marked)
    for group in np.unique(region[seeds]):
        quota = np.count_nonzero(region[seeds]==group)//2
        grown[ranked[region[ranked]==group][:quota]] = True
    grown[ranked[~grown[ranked]][:target-grown.sum()]] = True
    if grown.sum()!=target or (grown & (blocked|marked)).any():
        raise ValueError(f"{key}: need {target} adjacent cells, found {len(ranked)}")

    # Copy a real solid donor texel into the pattern layer alone. The first
    # texel of a stretched cell can be transparent even for a solid mark.
    solid = valid & (source[...,3]>=128)
    sample = np.full(len(points),N*N,int)
    np.minimum.at(sample,ids[solid],np.flatnonzero(solid))
    mask = valid & grown[ids]
    check_grid("abundism",mask,ids,first)
    expanded = source.copy()
    expanded[mask] = source.reshape(-1,4)[sample[donor[ids[mask]]]]
    after = marked_cells(expanded)
    assert np.array_equal(after,marked|grown)
    print(f"Abundism {key}: {len(seeds)} -> {after.sum()} of {len(points)} cells "
          f"({marked.mean():.2%} -> {after.mean():.2%})",flush=True)
    return key,expanded


def spots(points, eye):
    # Grow disconnected discs on the actual surface. Enforce a gap between
    # spots even on the narrow tail, limbs and frill.
    rng = np.random.default_rng(1729)
    white = np.zeros(len(points),bool)
    free = np.full(len(points),np.inf)
    near_eye = np.linalg.norm(points[:,1:]-eye[1:],axis=1)
    for i in rng.permutation(len(points))[:4500]:
        if free[i]<2.5:
            continue
        centre = points[i]
        radius = rng.uniform(.92,1.55 if centre[2]<-23 else 2.1)
        if near_eye[i]<radius+1.6 or radius+2>free[i]:
            continue
        dist = np.linalg.norm(points-centre,axis=1)
        white |= dist<=radius
        free = np.minimum(free,dist-radius)
    return white


def markings(faces, layers, xyz):
    ids, pts, first, grid = cells(faces,layers,xyz)
    eye = xyz[layers["eyes"][...,3]>0].mean(0)
    x,y,z = pts.T
    sin, cos = np.sin, np.cos
    ripple = sin(.72*x+.33*y) + cos(.63*z-.25*x) + sin(.87*y+.46*z)
    edge = 1.6*sin(.35*y+.17*z) + 1.2*cos(.31*x-.4*z) + .64*ripple
    pie = np.zeros(len(pts),bool)
    for cx,cy,cz,rx,ry,rz in [
        (0,24,-39,6,6,4), (6,35,-25,7,9,7), (6,15,-10,12,17,8),
        (7,31,9,13,14,8), (-7,9,13,12,8,6), (0,19,36,10,12,6)
    ]:
        pie |= ((x-cx)/rx)**2 + ((y-cy+.6*edge)/ry)**2 + ((z-cz+edge)/rz)**2 < 1+.1*ripple
    split = x + 14*sin(.133*(z+22)+.083*y) + edge - 3
    blend = np.clip((-z-21)/10,0,1)
    split = (1-blend)*split + blend*(x+.45*edge)
    expanded = grow(layers,faces,pts,ids,first,grid,ripple)
    result = {}
    for name, values in (("piebaldism",pie), ("vitiligo",spots(pts,eye)),
                         ("chimerism",split>0)):
        mask = (ids>=0) & values[ids]
        check_grid(name,mask,ids,first)
        result[name] = mask
        print(f"{name}: grid PASS, {values.mean():.1%} of cells",flush=True)
    return result, expanded


def unit(v):
    return v / np.linalg.norm(v)


def basis(direction):
    view = unit(np.array(direction))
    right = unit(np.cross([0,1,0],view))
    return np.array([right, np.cross(right,view), view])


BG = (171,184,191)
INK = (25,38,49)
PAPER = (240,244,244)
GOLD = (255,192,89)


def camera(faces, size, head, alpha, eye):
    """Use nearest-neighbour UVs and one two-light value per cube face."""
    W,H = size
    frame = basis((1,.03,-1.38) if head else (1,.35,-.50))
    corners = np.array([p+i*r+j*t for _,p,r,t,_ in faces for i in (0,1) for j in (0,1)])
    points = corners @ frame.T
    if head:
        centre = frame @ (eye+[-2,3.6,1])
        scale = W/44
    else:
        centre = (points.max(0)+points.min(0))/2
        scale = min(.94*W/np.ptp(points[:,0]), .91*H/np.ptp(points[:,1]))
    def project(p):
        return (frame@p-centre)*scale + [W/2,H/2,0]
    zbuf = np.full((H,W), -np.inf)
    tex = np.full((H,W), -1, np.int32)
    shade = np.zeros((H,W), np.float32)
    for _,p,r,t,(u,v,w,h) in faces:
        normal = unit(np.cross(t,r))
        if frame[2]@normal <= 1e-7:
            continue
        a = project(p)
        b, c = frame@r*scale, frame@t*scale
        box = np.array([a,a+b,a+c,a+b+c])
        x,y = np.maximum(0,np.floor(box.min(0)[:2])).astype(int)
        X,Y = np.minimum([W,H],np.ceil(box.max(0)[:2])).astype(int)
        if X<=x or Y<=y:
            continue
        dx = np.arange(x,X)+.5-a[0]
        dy = np.arange(y,Y)[:,None]+.5-a[1]
        det = b[0]*c[1]-b[1]*c[0]
        i,j = (dx*c[1]-dy*c[0])/det, (dy*b[0]-dx*b[1])/det
        d = a[2]+i*b[2]+j*c[2]
        patch = np.s_[y:Y,x:X]
        hit = (i>=0)&(i<1)&(j>=0)&(j<1)&(d>zbuf[patch])
        row,col = np.nonzero(hit)
        U = np.floor(u+i[hit]*w).astype(int)
        V = np.floor(v+j[hit]*h).astype(int)
        opaque = alpha[V,U]
        at = (y+row[opaque],x+col[opaque])
        zbuf[at] = d[hit][opaque]
        tex[at] = V[opaque]*N+U[opaque]
        shade[at] = (.70 + .28*max(0,normal@unit(np.array([.66,1,-.53])))
                     + .14*max(0,normal@unit(np.array([1,.45,.68]))))
    draw = tex>=0
    samples = tex[draw]
    lighting = shade[draw,None]
    bg = np.full((H,W,3),BG, np.uint8)
    if not head:
        # Ground contact centred under the posed feet.
        yy,xx = np.ogrid[:H,:W]
        shadow = np.zeros((H,W),np.float32)
        for key in ("footLeftFront","footRightFront","footLeftRear","footRightRear"):
            foot = np.mean([p+.5*(r+t) for k,p,r,t,_ in faces if k==key],axis=0)
            for width,length,weight in [(8,10,.15),(4,5,.39)]:
                cx,cy,_ = project([foot[0],0,foot[2]])
                horizontal = (xx-cx)/scale
                deep = (yy-cy)/scale/frame[2,1]
                along = horizontal*frame[0,2]+deep*unit(frame[2,[0,2]])[1]
                across = horizontal*frame[0,0]+deep*unit(frame[2,[0,2]])[0]
                shadow += weight*np.exp(-((along/length)**2 + (across/width)**2))
        bg = (bg*(1-shadow[...,None])).astype(np.uint8)
    def render(texture):
        result = bg.copy()
        rgb_values = texture.reshape(-1,4)[samples,:3]
        result[draw] = np.clip(rgb_values*lighting+.5,0,255).astype(np.uint8)
        return Image.fromarray(result)
    return render, samples


def label(canvas, x, y, text, size, color):
    ImageDraw.Draw(canvas).text((x,y),text,font=ImageFont.load_default(size),fill=color,anchor="lm")


def sheet(size, title, subject):
    w,h = size
    sheet = Image.new("RGB",(3*(w+8)+8,6*(h+68)+8),INK)
    label(sheet,44,h//2-46,"PROJECT NUBLAR    /    "+subject.upper(),21,GOLD)
    label(sheet,42,h//2+9,"Triceratops",55,PAPER)
    label(sheet,44,h//2+68,title,28,BG)
    return sheet


def place(sheet, view, size, number, title):
    w,h = size
    row,col = divmod(number+1,3)
    x,y = 8+col*(w+8),8+row*(h+68)
    sheet.paste(view.resize(size, Image.Resampling.NEAREST),(x,y))
    label(sheet,x+16,y+h+31,f"{number:02}",22,GOLD)
    label(sheet,x+70,y+h+30,title,30,PAPER)


# Coat hue, saturation, dark value and the approved rex iris swatch.
LOOKS = {
    "albinism":     (10,.62,.865, "f34861"),
    "amelanism":    (32,.84,.45, "ff692e"),
    "leucism":      (205,.16,.865, "714428"),
    "piebaldism":   (None,None,None, "e5a134"),
    "hypomelanism": (None,None,None, "cfaf68"),
    "isabellinism": (39,.32,.54, "b57836"),
    "ino":          (40,.74,.63, "f48daf"),
    "vitiligo":     (None,None,None, "d38a2b"),
    "melanism":     (222,.13,.082, "e4bc47"),
    "abundism":     (None,None,None, "f4b642"),
    "erythrism":    (9,.64,.23, "ffca51"),
    "xanthism":     (45,.77,.285, "f5d642"),
    "axanthism":    (213,.085,.177, "a7d7ee"),
    "anerythrism":  (105,.36,.155, "b6d961"),
    "cyanism":      (205,.60,.19, "76e5fa"),
    "chimerism":    (22,.69,.24, "f4ab39"),
}
COOL = (208,.34,.10,"8edbee")

FEATURES = {"eyes","eyelids","eye-sockets","nostrils","horns","mouth","toes"}


MAX = 65535

# sRGB (D65) <-> OKLab. Keep full precision until writing the PNG palette.
LMS = np.array([[.4122214708,.5363325363,.0514459929],
                [.2119034982,.6806995451,.1073969566],
                [.0883024619,.2817188376,.6299787005]])
LAB = np.array([[.2104542553,.7936177850,-.0040720468],
                [1.9779984951,-2.4285922050,.4505937099],
                [.0259040371,.7827717662,-.8086757660]])
INV_LMS = np.linalg.inv(LMS)
INV_LAB = np.linalg.inv(LAB)


def oklab(rgb):
    linear = np.where(rgb<=.04045,rgb/12.92,((rgb+.055)/1.055)**2.4)
    return np.cbrt(linear @ LMS.T) @ LAB.T


def linear_rgb(lab):
    return ((lab @ INV_LAB.T)**3) @ INV_LMS.T


def srgb(linear):
    return np.where(linear<=.0031308,12.92*linear,1.055*np.maximum(linear,0)**(1/2.4)-.055)


def chroma(lab):
    return np.linalg.norm(lab[...,1:],axis=-1)


class Ramp:
    """Use the full layer's median even for a small patch of this colour."""
    def __init__(self, pixels):
        colors,self.index,self.count = np.unique(
            pixels.copy().view("V3").ravel(),return_inverse=True,return_counts=True)
        self.rgb = colors.view(np.uint8).reshape(-1,3)
        self.source = oklab(self.rgb/255)
        self.median = np.median(np.repeat(self.source,self.count,axis=0),axis=0)
        self.offset = self.source-self.median


def save_texture(path, rgba):
    """Lossless RGBA16. Pillow's RGBA writer only supports 8-bit channels."""
    def chunk(kind, data):
        return (struct.pack(">I",len(data))+kind+data+
                struct.pack(">I",zlib.crc32(kind+data)))
    assert rgba.dtype==np.uint16 and rgba.shape==(N,N,4)
    header = struct.pack(">IIBBBBB",N,N,16,6,0,0,0)
    rows = rgba.astype(">u2").view("u1").reshape(N,-1)
    scanlines = np.pad(rows,((0,0),(1,0))).tobytes()
    path.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",header)+
                     chunk(b"IDAT",zlib.compress(scanlines,3))+chunk(b"IEND",b""))


def stack(layers):
    result = Image.new("RGBA",(N,N))
    for k,layer in layers.items():
        if k=="eyelids":
            continue
        result.alpha_composite(Image.fromarray(layer))
    return np.asarray(result)


# Use the rex swatches directly, avoiding an HSL conversion of the source.
PALE = "eef1ed f6f6ee f3f3ec e4e9eb d5dde2 d0d5d7"
ORIGINAL = "- - - - - -"
COATS = {
    "albinism":      "f9e9e3 fff2e7 fff0df f5ded9 efcfcf e5b7b0  e58c8c efe1cc f34861 975054 ddb9a8",
    "amelanism":     "ed993c fbe4a4 ffce31 f27d22 c34620 d68144  db7964 - ff692e 823d30 dca975",
    "leucism":       PALE + "  - - 714428 393236 544f46",
    "piebaldism":    ORIGINAL + "  - - e5a134 - -",
    "hypomelanism":  "a8b28b ded8bb dac986 959c78 787370 807e73  - - cfaf68 514942 68625c",
    "isabellinism":  "bcaa83 dfceb1 d7c08c b19e77 a79571 9f8e6d  - - b57836 6c5040 8f795c",
    "ino":           "f8e4b3 fff2d5 ffe6ac f3cd90 c89364 e5bf93  dc8f79 - f48daf 995950 cca885",
    "vitiligo":      ORIGINAL + "  - - d38a2b - -",
    "melanism":      "292d32 414246 373b41 202329 101116 1d1c20  90554b - e4bc47 09090d 131316",
    "abundism":      ORIGINAL + "  - - f4b642 - -",
    "erythrism":     "b9472c e89d6b ed762f 943021 5d1f21 71332b  b55948 - ffca51 351a1a 331f1c",
    "xanthism":      "d7a523 fce5a0 ffda36 b78a18 75511c 907136  - - f5d642 352716 433423",
    "axanthism":     "767c82 d7dadd adb5be 4e555f 22242b 444953  975e61 - a7d7ee 17191c 262831",
    "anerythrism":   "507842 c7d5a2 bbc948 305442 17332e 394c37  9b867a - b6d961 14211e 23322c",
    "cyanism":       "357eb2 b0dfe5 54d3e0 265991 162749 254868  - - 76e5fa 11182d 1e293c",
    "chimerism":     "cc652e f3c683 f3a146 a03d20 592523 824125  - - f4ab39 - -",
}
SECOND = "324454 aebaba 6f989d 1a2b3c 0c131c 242e39"



ROLE = {
    "base":0, "belly":1, "diamond-pattern":2, "white":1, "snout":1,
    "mid-tone":3, "midtone":3, "darker-color":4, "dark-green":4,
    "purple":2, "brown":4, "green-spots":3, "head-details":2,
    "feet":5, "osteoderms":2, "leg-scales":4, "mouth":6,
    "eye-sockets":4, "socket-rim":0, "eyelids":3, "nostrils":9,
    "toes":10, "horns":10, "pale-keratin":5,
}


def parts(skin,key,layer):
    painted = layer[...,3]>0
    # Separate the two brown keratin ramps across the beak, brow horns
    # and frill tips. Only the Sorna male has olive leg scales in osteoderms.
    split = {"horns":("pale-keratin",62,180)}
    if skin=="sorna_male":
        split["osteoderms"] = ("leg-scales",100,160)
    if skin=="sorna_female":
        split["eye-sockets"] = ("socket-rim",55,82)
    if key not in split:
        return {key:painted}
    other,low,high = split[key]
    lab = oklab(layer[painted,:3]/255)
    hue = np.degrees(np.arctan2(lab[:,2],lab[:,1]))%360
    select = np.zeros_like(painted)
    select[painted] = (hue>=low)&(hue<high)
    print(key,painted.sum()-select.sum(),other,select.sum())
    return {key:painted & ~select,other:select}


def swatch(name, key):
    role = ROLE[key]
    if name=="cool":
        return SECOND.split()[role] if role<6 else "-"
    return COATS[name].split()[role]


def lab_code(code):
    return oklab(np.array(list(bytes.fromhex(code)))/255)


def shift_for(name,ramps):
    if name is None:
        return 0.
    # Match the rex midtone, constrained by both ends of the painted range.
    # The same shift applies to skin, pattern, hard parts and facial details.
    medians = [r.median[0] for r in ramps.values()]
    target = lab_code(swatch(name,"base"))[0]
    return np.clip(target-ramps["base"].median[0],.059-min(medians),.950-max(medians))


def translate(light,shift):
    moved = light + shift
    for white in (True,False):
        distance = 1-moved if white else moved
        knee,width = (.084,.076) if white else (.092,.039)
        excess = np.maximum(0,knee-distance)
        bend = excess-excess/np.sqrt(1+(excess/width)**2)
        moved += -bend if white else bend
    return moved


def fits(shades):
    rgb = linear_rgb(shades)
    return ((rgb>=0)&(rgb<=1)).all(-1)


def fit_shadows(shades):
    # Only out-of-gamut shades can lose chroma. Keep L and hue fixed.
    bad = ~fits(shades)
    if not bad.any():
        return
    colors = shades[bad].copy()
    lo,hi = np.zeros(len(colors)),np.ones(len(colors))
    for _ in range(24):
        mid = (lo+hi)*.5
        test = colors.copy()
        test[:,1:] *= mid[:,None]
        ok = fits(test)
        lo,hi = np.where(ok,mid,lo),np.where(ok,hi,mid)
    shades[bad,1:] *= lo[:,None]


def weighted_median(values,counts):
    order = values.argsort()
    n = counts.sum()
    at = np.searchsorted(np.cumsum(counts[order]), [(n-1)//2,n//2],side="right")
    return values[order[at]].mean()



def palette(name, ramps):
    shift = shift_for(name,ramps)
    result = {}
    drift = []
    for key,r in ramps.items():
        if name is None:
            result[key] = r.rgb.astype(np.uint16)*257
            continue
        code = swatch(name,key)
        goal = r.median[1:] if code=="-" else lab_code(code)[1:]
        moved = r.offset.copy()
        moved[:,0] = translate(r.source[:,0],shift)
        # Use a common chroma reduction to keep the median on the hue
        # ray when the central swatch itself reaches the sRGB boundary.
        centre = np.array([[translate(r.median[:1],shift)[0],*goal]])
        fit_shadows(centre)
        moved[:,1:] = r.offset[:,1:]+centre[0,1:]
        expected = moved.copy()
        fit_shadows(moved)
        colors = np.rint(srgb(linear_rgb(moved))*MAX).astype(np.uint16)
        # In deep shadows, round jointly to the nearest OKLab shade.
        dark = moved[:,0]<.12
        if dark.any():
            trials = colors[dark,None,:].astype(int)+np.array(list(product((-1,0,1),repeat=3)))
            trials = np.clip(trials,0,MAX)
            error = abs(oklab(trials/MAX)-moved[dark,None,:]).max(2)
            colors[dark] = trials[np.arange(len(trials)),error.argmin(1)]
        saved = oklab(colors/MAX)
        assert np.max(abs(saved-moved))<.00008, (name,key,"offset",np.max(abs(saved-moved)))
        # Check every shade against its own original offset and target hue.
        ab,uv = saved[:,1:],expected[:,1:]
        cross = ab[:,0]*uv[:,1]-ab[:,1]*uv[:,0]
        assert np.max(abs(cross))<.00002 and (ab*uv).sum(1).min()>-1e-7
        median = np.array([weighted_median(ch,r.count) for ch in saved.T])
        drift.append(median[0]-r.median[0])
        if np.linalg.norm(goal)>.001:
            hue = np.degrees(np.arctan2(median[2]*goal[0]-median[1]*goal[1],median[1:]@goal))
            if abs(hue)>5:
                raise ValueError((name,key,"hue",hue))
        result[key] = colors
    if drift:
        print(name,"shift %.4f, maximum pair drift %.6f"%(shift,np.ptp(drift)),flush=True)
        assert np.ptp(drift)<=.02
    return result


def eye_pixels(pixels,near,name,label):
    """Approved rex colours, with the Triceratops shading of each eye part."""
    pupil = pixels.max(1)<=8
    glint = pixels.min(1)==255
    iris = ~(pupil | glint)
    original = oklab(pixels/255)
    result = pixels.astype(np.uint16)*257

    def tint_part(use,code):
        target = oklab(np.array(list(bytes.fromhex(code)))/255)
        part = original[use]
        shades = np.tile(target,(len(part),1))
        shades[:,0] += part[:,0]-np.median(part[:,0])
        # Reduce chroma only where the lighter iris shades leave sRGB.
        fit_shadows(shades)
        result[use] = np.rint(srgb(linear_rgb(shades))*MAX).astype(np.uint16)
        saved = oklab(result[use]/MAX)
        if np.max(abs(saved[:,0]-shades[:,0]))>3e-5:
            raise ValueError(f"{label}: eye shading changed")

    code = LOOKS[name][-1]
    for side,iris_code in ((near,COOL[-1] if name=="chimerism" else code),(~near,code)):
        dark,ring,shine = pupil&side,iris&side,glint&side
        if (dark.sum(),ring.sum(),shine.sum())!=(9,16,1):
            raise ValueError(f"{label}: unexpected eye coverage")
        tint_part(ring,iris_code)
        if name in ("albinism","ino","amelanism"):
            tint_part(dark,"55142b")
        gap = oklab(result[ring]/MAX)[:,0].min()-oklab(result[dark]/MAX)[:,0].max()
        if gap<.25:
            raise ValueError(f"{label}: pupil lost contrast")
    if not np.all(result[glint]==MAX):
        raise ValueError(f"{label}: catchlight tinted")
    return result


def check_eye(source, result, label):
    if not np.array_equal(result[...,3],source[...,3].astype(np.uint16)*257):
        raise ValueError(f"{label}: eye alpha map changed")


def prepare(key,layers):
    zones,ramps = {},{}
    for k,layer in layers.items():
        if k=="eyes":
            continue
        zones[k] = parts(key,k,layer)
        for part,mask in zones[k].items():
            ramps[part] = Ramp(layer[mask,:3])
    palettes = {n:palette(n,ramps) for n in [None,"cool",*LOOKS]
                if n not in ("piebaldism","vitiligo","abundism")}
    return zones,ramps,palettes


def variants(folder,files,layers,markings_data,xyz,prepared,abundism_only):
    masks,(pattern,expanded) = markings_data
    zones,ramps,palettes = prepared
    for name in LOOKS:
        path = folder/name
        if abundism_only and name!="abundism":
            with Image.open(path/"composite.png") as previous:
                yield name,np.array(previous)
            continue
        path.mkdir(exist_ok=True)
        composite = np.zeros((N,N,4),np.uint16)
        primary = None if name in ("piebaldism","vitiligo","abundism") else name
        second = "cool" if name=="chimerism" else "leucism"
        for key,layer in layers.items():
            if name=="abundism" and key==pattern:
                layer = expanded
            opaque = layer[...,3]>0
            out = layer.astype(np.uint16)*257
            if key=="eyes":
                out[opaque,:3] = eye_pixels(layer[opaque,:3],xyz[opaque,0]>0,name,folder.name+"/"+name)
                check_eye(layer,out,name)
            elif name!="abundism":
                for part,coverage in zones[key].items():
                    index = ramps[part].index
                    colors = palettes[primary][part][index]
                    if name in masks and (key not in FEATURES or name=="chimerism"):
                        other = masks[name][coverage]
                        colors[other] = palettes[second][part][index[other]]
                    out[coverage,:3] = colors
            assert np.array_equal(out[...,3],layer[...,3].astype(np.uint16)*257)
            save_texture(path/files[key].name,out)
            if key=="eyelids":
                continue
            # Source-over with original alpha, including faint overlay edges.
            weight = layer[opaque,3].astype(np.uint32)[:,None]
            under = composite[opaque].astype(np.uint32)
            top = out[opaque,:3].astype(np.uint32)
            total = weight*MAX+under[:,3:]*(255-weight)
            mix = top.astype(np.uint64)*weight*MAX+under[:,:3].astype(np.uint64)*under[:,3:]*(255-weight)
            composite[opaque,:3] = (mix+total//2)//total
            composite[opaque,3] = ((total+127)//255).ravel()
        eye = layers["eyes"][...,3]>0
        assert np.array_equal(composite[eye,:3],eye_pixels(layers["eyes"][eye,:3],xyz[eye,0]>0,name,name))
        save_texture(path/"composite.png",composite)
        yield name,(composite>>8).astype(np.uint8)


def study(label_key,inputs,faces,xyz,abundism_only=False):
    island,sex = label_key.split("_")
    subject = f"{island.title()}    /    {sex.title()}"
    print(subject,flush=True)
    files,layers,reference = inputs
    prepared = prepare(label_key,layers)
    markings_data = markings(faces,layers,xyz)
    folder = OUT/label_key
    folder.mkdir(exist_ok=True)
    alpha = reference[...,3]>=128
    wide,close = (760,400),(528,400)
    near = (layers["eyes"][...,3]>0) & (xyz[...,0]>0)
    eye = xyz[near].mean(0)
    body,_ = camera(faces,(1520,800),False,alpha,eye)
    head,visible = camera(faces,(1056,800),True,alpha,eye)
    assert near.sum()==26 and np.isin(np.flatnonzero(near),visible).all()
    print("Near eye: 26/26 visible",flush=True)
    bodies = sheet(wide,"Pigment studies    /    Full body",subject)
    heads = sheet(close,"Pigment studies    /    Heads",subject)
    place(bodies,body(reference),wide,0,"Unchanged "+sex)
    place(heads,head(reference),close,0,"Unchanged "+sex)
    for number,(name,texture) in enumerate(variants(folder,files,layers,markings_data,xyz,prepared,abundism_only),1):
        assert np.array_equal(texture[...,3]>=128,alpha)
        full,detail = body(texture),head(texture)
        title = name.capitalize()
        place(bodies,full,wide,number,title)
        place(heads,detail,close,number,title)
        if abundism_only and name!="abundism":
            continue
        card = Image.new("RGB",(2584,904),INK)
        card.paste(full,(0,104))
        card.paste(detail,(1528,104))
        label(card,40,53,f"{number:02}",36,GOLD)
        label(card,125,52,title,53,PAPER)
        label(card,1570,53,"Triceratops    /    "+subject,33,PAPER)
        card.save(folder/(name+".png"))
    bodies.save(folder/"sheet.png")
    heads.save(folder/"heads.png")


def eyes_check():
    """Compare the same head panels as the cards, with nearest-neighbour eye crops."""
    panels = [("Rex    /    Approved",OUT.parent/"pigment/_approved",(370,274))]
    for k in SETS:
        centre = (502,487)
        panels.append((k.replace("_","    /    ").title(),OUT/k,centre))
    board = Image.new("RGB",(len(panels)*536+8,824),INK)
    label(board,26,48,"PROJECT NUBLAR    /    ALBINISM",26,GOLD)
    label(board,576,46,"Eye comparison",42,PAPER)
    for i,(title,folder,(x,y)) in enumerate(panels):
        left = 8+i*536
        with Image.open(folder/"albinism.png") as card:
            head = card.crop((1528,104,2584,904))
        detail = head.crop((x-132,y-64,x+132,y+64))
        board.paste(head.resize((528,400),Image.Resampling.NEAREST),(left,94))
        board.paste(detail.resize((528,256),Image.Resampling.NEAREST),(left,502))
        label(board,left+16,789,title,29,GOLD if i==0 else PAPER)
    board.save(OUT/"eyes_check.png")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--abundism-only",action="store_true",
                        help="Rebuild abundism and both sheets using existing composites for other tiles")
    args = parser.parse_args()
    faces = list(geometry())
    xyz = surface(faces)
    inputs = {k:read_layers(k) for k in SETS}
    for _,_,reference in inputs.values():
        assert np.isfinite(xyz[reference[...,3]>0]).all(), "Unmapped showcase texels"
    for k,source in inputs.items():
        study(k,source,faces,xyz,args.abundism_only)
    if not args.abundism_only:
        eyes_check()
