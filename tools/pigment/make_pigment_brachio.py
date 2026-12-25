"""Run python -B build/concept/pigment-brachio/make_pigment_brachio.py
NumPy + Pillow. Shared coat lightness shift and per-layer OKLab colours.
Outputs are the per-skin directories and eyes_check.png beside this script.
Use --sorna-abundism-only to refresh just the two Sorna studies for D953.
"""
from pathlib import Path
import argparse
import colorsys
from itertools import combinations, product
import struct
import zlib
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
ART = OUT.parents[3] / "ProjectNublar-Assets/assets/dinosaurs/brachiosaurus"
SKINS = ART / "textures/_skins/v2"
SETS = {
    "nublar_female": ("JP1_V2", "jp_female"),
    "nublar_male": ("JP1_V2", "jw_male"),
    "sorna_female": ("JP3_V2", "jp3_female"),
    "sorna_male": ("JP3_V2", "jp3_male"),
}
COAT = {"base", "belly", "back", "blue", "red", "yellow", "stripes"}
N = 1024


def read_layers(model, skin):
    layers = {}
    files = {}
    for path in sorted((SKINS/model/skin).glob("*.png"), key=lambda p: int(p.stem.split("_")[-2])):
        key = path.stem.split("_")[-1]
        files[key] = path.name
        layers[key] = np.array(Image.open(path).convert("RGBA"))
        assert layers[key].shape == (N, N, 4)
    return files, layers


def refit(model):
    # The JP3 geo predates the texture refit. Apply its signed UV deltas
    # to the renderer only. Do not move or resample any texture pixels.
    changes = {}
    if model == "JP3_V2":
        for row in (SKINS/"JP3_V2_uv_changes.md").read_text(encoding="utf8").splitlines():
            fields = row.split(" | ")
            if len(fields) == 5 and fields[0].endswith("_cube"):
                bone, side, before, after, _ = fields
                changes[bone[2:-5], side] = json.loads(before), json.loads(after)
    return changes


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


def geometry(model, sex):
    """Bedrock -> Blockbench axes and per-face UVs as in dust_trail.py."""
    changes = refit(model)
    path = ART/"models"/f"brachiosaurus_{model}.geo.json"
    geo = json.loads(path.read_bytes())["minecraft:geometry"][0]
    scale = N / np.array([geo["description"]["texture_" + k] for k in ("width", "height")])
    transforms = {}
    for bone in geo["bones"]:
        name = bone["name"]
        pivot = np.array(bone["pivot"]) * [-1, 1, 1]
        parent, offset = transforms[bone["parent"]] if "parent" in bone else (np.eye(3), 0)
        rot = parent @ rotation(bone.get("rotation", [0,0,0]))
        shift = offset + (parent - rot) @ pivot
        transforms[name] = rot, shift
        if name.startswith("crest" + ("Male" if sex == "female" else "Female")):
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
                if (name,side) in changes:
                    old, new = changes.pop((name,side))
                    assert [*start,*end] == old, (name, side, start, end, old)
                    start, end = np.array(new).reshape(2,2)
                start, span = start*scale, (end-start)*scale
                assert np.all((start >= 0) & (start <= N) & (end*scale >= 0) & (end*scale <= N)), name
                p, r, t = sides[side]
                yield name, rot @ p + shift, rot @ r, rot @ t, (*start, *span)


    assert not changes, changes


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
    paint = [a.view(np.uint32).squeeze() for k,a in layers.items() if k in COAT]
    regions, lengths = [], [[], []]
    for _,_,_,_,(u,v,w,h) in faces:
        x,X = sorted((int(u),int(u+w)))
        y,Y = sorted((int(v),int(v+h)))
        rect = np.s_[y:Y,x:X]
        regions.append(rect)
        for sizes, tile in zip(lengths, (paint[0][rect].T,paint[0][rect])):
            sizes.extend(runs(tile))
    pitch = [int(np.median(axis)) for axis in lengths]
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
    for rect in regions:
        i,j = divisions(rect,1), divisions(rect,0)
        # Some hidden Sorna faces reuse atlas areas. Keep the first owner.
        mapping = j[:,None]*(i[-1]+1) + i
        current = ids[rect]
        free = current < 0
        current[free] = mapping[free] + offset
        offset += mapping.max()+1
    valid = ids >= 0
    _, first, inv, count = np.unique(ids[valid], return_index=True,
                                     return_inverse=True, return_counts=True)
    ids[valid] = inv
    pts = np.column_stack([np.bincount(inv, col)/count for col in xyz[valid].T])
    return ids, pts, np.flatnonzero(valid)[first]


def check_grid(name, mask, ids, first):
    # Check actual full-resolution membership, including irregular cells.
    mapped = ids>=0
    if mask[~mapped].any() or not np.array_equal(mask[mapped],mask.ravel()[first][ids[mapped]]):
        raise ValueError(f"{name} has off-grid edges")
    if not mask.any() or mask[mapped].all():
        raise ValueError(f"{name} is empty or covers the entire animal")


def grow(points, ids, source, ripple, high, sorna):
    # Select representative *real* back/stripe RGB values from painted cells.
    seed = (source[...,3]>=128) & (ids>=0)
    where = np.flatnonzero(seed)
    index, first, counts = np.unique(ids[seed],return_index=True,return_counts=True)
    area = np.bincount(ids[ids>=0])
    solid = counts >= .5*area[index]
    index, where = index[solid], where[first[solid]]
    colors = np.zeros((len(points),3),np.uint8)
    colors[index] = source.reshape(-1,4)[where,:3]
    planted = np.zeros(len(points),bool)
    planted[index] = True
    grown = np.zeros_like(planted)
    x,y,z = points.T
    if sorna:
        # D953, strong end. Merge adjacent bars across whole body regions,
        # leaving occasional windows of base colour between the blocks.
        reach = np.interp(y/high,[0,.17,.45,.7,.93,1],[1.8,2.5,4.6,4.2,3.8,3.4])
        reach *= np.interp(z,[33,80],[1,.82])
        gaps = np.maximum(0, np.sin(.26*y+.12*z)*np.cos(.19*z-.13*x))
        reach *= 1 + .065*ripple - .65*gaps**2
    else:
        reach = (1+.15*ripple)*np.interp(y/high,[0,.45,.7,.93,1],[3,4.7,3.35,2.5,1.26])
        reach *= np.interp(z,[33,80],[1,.52])
    # Partition into local 3D searches to avoid a quadratic distance matrix.
    bins = np.floor(points/6).astype(int)
    keys, labels = np.unique(bins,axis=0,return_inverse=True)
    seeds = points[index]
    for n,key in enumerate(keys):
        dest = np.flatnonzero((labels==n) & ~planted)
        if not len(dest):
            continue
        near = index[(abs(seeds-(key+.5)*6) <= 3+reach[dest].max()).all(1)]
        if not len(near):
            continue
        delta = points[dest,None]-points[near]
        dist = np.einsum('ijk,ijk->ij',delta,delta)
        best = dist.argmin(1)
        grown[dest] = dist[np.arange(len(dest)),best] <= reach[dest]**2
        colors[dest] = colors[near[best]]
    return grown, colors


def spots(points, eye):
    rng = np.random.default_rng(1729)
    white = np.zeros(len(points), bool)
    free = np.full(len(points), np.inf)
    # Start on the cheeks, under the chin and at the muzzle. Keep the
    # small head spots separated from each other and from the iris.
    high = eye[1]
    for side in (-1,1):
        for dy,dz,radius in [(-.12,3.35,1.08), (-2.6,.8,.93), (-1.38,-3.4,.82)]:
            centre = eye+[side*1.85,dy,dz]
            white |= np.linalg.norm(points-centre,axis=1) <= radius
    for i in rng.permutation(len(points))[:4000]:
        if free[i] < 2.3 or (points[i,1]>high-7 and points[i,2]<eye[2]+8):
            continue
        centre = points[i] + rng.uniform(-.32,.32,3)
        radius = rng.uniform(.83, 1.42 if centre[1]>.88*high else 2.42)
        if radius + 1.85 > free[i]:
            continue
        near = np.flatnonzero(abs(points[:,1]-centre[1]) < radius+5)
        dist = np.linalg.norm(points[near]-centre,axis=1)
        white[near] |= dist <= radius
        free[near] = np.minimum(free[near],dist-radius)
    return white


def markings(faces, layers, xyz):
    ids, pts, first = cells(faces,layers,xyz)
    eye = xyz[layers["eyes"][...,3]>=128].mean(0)
    high = eye[1]
    x,y,z = pts.T
    sin, cos = np.sin, np.cos
    ripple = sin(.72*x+.33*y) + cos(.63*z-.25*x) + sin(.87*y+.46*z)
    edge = 1.6*sin(.35*y+.17*z) + 1.2*cos(.31*x-.4*z) + .64*ripple
    # Anchor the facial blaze at the eye and place larger patches down
    # the neck, over the shoulder, rear leg and tail.
    sorna = "stripes" in layers
    pie = np.zeros(len(pts),bool)
    for cx,cy,cz,rx,ry,rz in [
        (0,high,eye[2]-2.7, 4,5,1.95),
        (0,.71*high,-38 if sorna else -32, 8,11,9),
        (5,.37*high,-22 if sorna else -15, 17,17,12),
        (9,26,17, 12,14,10), (0,27,55, 9,11,12)
    ]:
        noise = .23 if cy==high else 1
        pie |= ((x-cx)/rx)**2 + ((y-cy+.6*noise*edge)/ry)**2 + ((z-cz+noise*edge)/rz)**2 < 1+.1*ripple
    split = x + 15*sin(.101*(z+22)+.078*y) + 1.5*edge - 4
    # Blue behind the eye, copper towards the muzzle.
    facial = z-eye[2]+1.2+.28*(y-high)+.19*edge
    blend = np.clip((y-high+13)/6,0,1)
    split = (1-blend)*split + blend*facial
    donor = layers["stripes" if sorna else "back"]
    grown, colors = grow(pts,ids,donor,ripple,high,sorna)
    palette_rgb = donor[donor[...,3]>=128,:3].copy().view("V3")
    if not np.isin(colors[grown].view("V3"),palette_rgb).all():
        raise ValueError("Abundism introduced a colour outside the donor layer")
    result = {}
    for name, values in (("piebaldism",pie), ("vitiligo",spots(pts,eye)),
                         ("abundism",grown), ("chimerism",split>0)):
        mask = (ids>=0) & values[ids]
        check_grid(name,mask,ids,first)
        result[name] = mask
        print(f"{name}: grid PASS, {values.mean():.1%} of cells",flush=True)
    return result, colors[ids], ids, first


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


def camera(faces, size, head, alpha):
    """Use nearest-neighbour UVs and one two-light value per cube face."""
    W,H = size
    frame = basis((1,.09,-.29) if head else (1,.245,-.65))
    corners = np.array([p+i*r+j*t for _,p,r,t,_ in faces for i in (0,1) for j in (0,1)])
    points = corners @ frame.T
    if head:
        eye = np.mean([p+.5*(r+t) for k,p,r,t,_ in faces if k.startswith("eye")],axis=0)
        centre = frame @ (eye+[0,-.6,-.1])
        scale = W/14.6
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
    label(sheet,42,h//2+9,"Brachiosaurus",55,PAPER)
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
FEATURES = {
    "mouth": {"albinism","amelanism","ino","melanism","erythrism","axanthism","anerythrism"},
    "toes": set(LOOKS)-{"piebaldism","vitiligo","abundism","chimerism"},
    "nostrils": set(LOOKS)-{"piebaldism","vitiligo","abundism","chimerism"},
}


def feature_target(name,key,source,base):
    assert key not in COAT
    look = COOL if name=="cool" else LOOKS[name]
    h,l,s = source
    bh,bl,bs = base
    if name=="hypomelanism":
        return h,.38+.61*l,.56*s
    hue,sat,dark = look[:3]
    if key=="mouth":
        return .01+.18*h, .46+.35*l if name in ("albinism","ino","amelanism") else .25+.31*l, (.09 if name=="anerythrism" else .45)
    if key=="nostrils":
        return (350/360,.41,.37) if name in ("albinism","ino") else (hue/360,dark*.57,.22)
    assert key=="toes"
    light = {"albinism":.81,"leucism":.28,"ino":.65}.get(name,dark*.87)
    sat *= .55
    hue += -13 if hue<60 else 10
    hue = {"anerythrism":160,"isabellinism":39,"albinism":355}.get(name,hue)
    strength = .10 if name in ("leucism","albinism","melanism") else .28
    light += strength*(.65*(l-.27)+.35*(bl-.41))
    hue += (s*np.sin(2*np.pi*h)+bs*np.sin(2*np.pi*bh))*6
    sat *= .90+.4*s+.12*bs
    return (hue%360)/360, np.clip(light,.055,.968), min(.98,sat)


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


def spread(values, weights):
    mean = np.average(values,axis=0,weights=weights)
    return np.sqrt(np.average((values-mean)**2,axis=0,weights=weights))



def shifted(middle, offsets):
    """Translate by one vector. Only L can bend at the black/white limits."""
    dl = offsets[:,0]
    room = np.where(dl>0, 1-middle[0], middle[0])
    excess = np.maximum(0.,abs(dl)-.5*room)
    bent = excess/np.sqrt(1+(excess/(.45*room))**2)
    moved = middle+offsets
    moved[:,0] -= np.sign(dl)*(excess-bent)
    return moved, excess>0


def chroma_limit(source, middle):
    reference = np.maximum(chroma(source),chroma(middle))
    return reference + np.maximum(.03,.4*reference)


def fit_median(middle, offsets, source, label):
    """Fit the entire translated palette in sRGB, never clip a shade on its own.

    Project the median away from the worst out-of-gamut channel along its
    local gradient. Re-evaluate the shoulder at every step.
    """
    middle = middle.copy()
    for _ in range(1200):
        moved,shoulder = shifted(middle,offsets)
        # If a shade would be too vivid, move the entire palette, never
        # attenuate that pixel. Reserve a small margin for PNG rounding.
        excess = chroma(moved)-chroma_limit(source,middle)+.00005
        peak = excess.argmax()
        if excess[peak] > 0:
            ab = moved[peak,1:]
            middle[1:] -= excess[peak]*ab/np.linalg.norm(ab)
            continue
        rgb = linear_rgb(moved)
        row,channel = np.unravel_index(abs(rgb-.5).argmax(),rgb.shape)
        value = rgb[row,channel]
        if 0 <= value <= 1:
            return middle,moved,shoulder
        # Only this shade's limiting channel is needed for the derivative.
        def sample(delta):
            point,_ = shifted(middle+delta,offsets[row:row+1])
            return linear_rgb(point)[0,channel]
        gradient = np.array([sample(d)-sample(-d) for d in np.eye(3)*1e-6])/2e-6
        step = (np.clip(value,1e-6,1-1e-6)-value)/np.dot(gradient,gradient)
        middle += step*gradient
        middle[0] = np.clip(middle[0],.025,.98)
    raise ValueError(f"{label}: cannot fit the complete colour ramp")


def hue_spread(lab, weights):
    # Circular standard deviation in radians, independent of the 0/360 seam.
    angle = np.arctan2(lab[:,2],lab[:,1])
    length = abs(np.average(np.exp(1j*angle),weights=weights))
    return np.sqrt(-2*np.log(np.clip(length,1e-15,1)))


class Ramp:
    """Use the full layer's median even for a small patch of this colour."""
    def __init__(self, pixels):
        colors,self.index,self.count = np.unique(
            pixels.copy().view("V3").ravel(),return_inverse=True,return_counts=True)
        self.rgb = colors.view(np.uint8).reshape(-1,3)
        self.source = oklab(self.rgb/255)
        self.median = np.median(np.repeat(self.source,self.count,axis=0),axis=0)
        self.offset = self.source-self.median
        # HLS is only the vocabulary of LOOKS. No hue angles enter the offsets.
        self.swatch = colorsys.rgb_to_hls(*srgb(linear_rgb(self.median)))

    def tint(self, goal, label):
        if goal is None:
            return self.rgb.astype(np.uint16)*257, self.median, np.zeros(len(self.rgb),bool)
        middle,moved,shoulder = fit_median(goal,self.offset,self.source,label)
        rgb = np.rint(srgb(linear_rgb(moved))*MAX).astype(np.uint16)
        return rgb,middle,shoulder

    def check(self, label, rgb, middle, shoulder, weights, translated=None, shadows=False):
        """Compare like regions, excluding patch boundaries and copied donor paint."""
        if not weights.any():
            return
        result = oklab(rgb/MAX)
        expected = self.source+(middle-self.median)
        # Bound chroma relative to both the source shade and its new median.
        # Allow a small absolute margin for quiet colours near neutral.
        original_c,final_c = chroma(self.source),chroma(result)
        if np.any(final_c > chroma_limit(self.source,middle)):
            raise ValueError(f"{label}: oversaturated shade")
        # A translation keeps the two-dimensional a,b spread unchanged.
        # Absolute chroma and hue can change under translation, so compare
        # their scalar spreads with the translated original, not a hue rotation.
        def compare(metric, before, after, floor=1e-5):
            if abs(after-before) > .10*before+floor:
                raise ValueError(f"{label}: {metric} spread {before} -> {after}")
        linear = weights*(~shoulder)
        if linear.any():
            compare("lightness",spread(self.source[:,0],linear),spread(result[:,0],linear))
        compare("a,b",*(np.linalg.norm(spread(v[:,1:],weights)) for v in (self.source,result)))
        compare("chroma",spread(chroma(expected),weights),spread(final_c,weights))
        real = weights*(original_c>.025)*(chroma(expected)>.025)*(final_c>.025)
        if real.any():
            compare("hue",hue_spread(expected,real),hue_spread(result,real),.0004)
        # Catch local errors even if the aggregate spreads happen to agree.
        if shoulder.any():
            if translated is None:
                translated = shifted(middle,self.offset)[0]
            expected[shoulder,0] = translated[shoulder,0]
        if shadows:
            fit_shadows(expected,self.source,middle)
        if np.max(abs(result-expected)) > 3e-5:
            raise ValueError(f"{label}: shade moved relative to its median")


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
    for layer in layers.values():
        result.alpha_composite(Image.fromarray(layer))
    return np.asarray(result)


# Base and belly HLS anchors from the original looks, paired with the
# hue, saturation and dark anchor in LOOKS. Used only to recover a,b.
ANCHORS = {
    "albinism": (.932,.955),
    "amelanism": (.59,.80),
    "leucism": (.94,.965),
    "isabellinism": (.63,.784),
    "ino": (.834,.914),
    "melanism": (.173,.25),
    "erythrism": (.43,.68),
    "xanthism": (.49,.79),
    "axanthism": (.49,.825),
    "anerythrism": (.35,.716),
    "cyanism": (.45,.768),
    "chimerism": (.48,.74),
    "cool": (.26,.68),
}


def prior_target(name,key,r,base):
    """Reconstruct the original layer swatch before the contrast revision."""
    if name is None:
        return r.median
    h,l,s = r.swatch
    bh,bl,bs = base.swatch
    if name=="hypomelanism":
        return oklab(np.array(colorsys.hls_to_rgb(h,.38+.61*l,.56*s)))
    hue,sat,dark = (COOL if name=="cool" else LOOKS[name])[:3]
    mid,belly = ANCHORS[name]
    light,anchor = mid,.41
    if key=="belly":
        light,anchor = belly,.64
        hue += min(14,46-hue) if hue<60 else -12
        sat *= .76
    elif key in ("back","stripes"):
        light,anchor = dark,.27
        hue += -13 if hue<60 else 10
        if name=="anerythrism":
            hue = 160
    elif key in ("red","blue","yellow"):
        light = mid+.55*(belly-mid)
        anchor = .46 if key=="blue" else .27
        hue += {"cyanism":-21, "anerythrism":-35, "erythrism":15,
                "amelanism":14, "xanthism":7, "chimerism":12}.get(name,-6)
        sat *= 1.13
    if name=="isabellinism":
        hue = 39
    if name=="albinism":
        hue = 355 if key in ("back","stripes") else 10
    strength = .10 if name in ("leucism","albinism","melanism") else .28
    light += strength*(.65*(l-anchor)+.35*(bl-.41))
    hue += (s*np.sin(2*np.pi*h)+bs*np.sin(2*np.pi*bh))*6
    sat *= .90+.4*s+.12*bs
    goal = oklab(np.array(colorsys.hls_to_rgb((hue%360)/360,np.clip(light,.055,.968),min(.98,sat))))
    if key=="red" and r.median[1]>0 and chroma(goal)<.04:
        a = r.offset[:,1]
        goal[1] = -(a.min()+a.max())/2
    return goal

# Whole-coat OKLab L shift, in SETS order (Nublar F/M, Sorna F/M).
# Chosen to leave room for the painted extremes in each layer.
LIGHTNESS = {
    "albinism":     (.340, .420, .340, .340),
    "amelanism":    (.056, .182, .160, .160),
    "leucism":      (.390, .460, .380, .380),
    "hypomelanism": (.073, .177, .145, .145),
    "isabellinism": (.050, .146, .106, .106),
    "ino":          (.249, .320, .262, .262),
    "melanism":     (-.330,-.270,-.260,-.260),
    "erythrism":    (-.038,.020, .015, .015),
    "xanthism":     (.056, .213, .247, .247),
    "axanthism":    (-.020,.060, .004, .004),
    "anerythrism":  (-.040,.014, .227,-.031),
    "cyanism":      (-.003,.102, .136, .017),
    "chimerism":    (.018, .081, .184, .143),
    "cool":         (-.198,-.139,-.012,-.066),
}
SHOULDERS = {"albinism","leucism","melanism","ino"}

RED_REMOVED = SHOULDERS | {"anerythrism","axanthism"}


def translate(source, shift, name, sorna):
    result = source+shift
    if name not in SHOULDERS:
        return result, np.zeros(len(source),bool)
    # Shoulder relative to absolute white or black, never to a layer.
    distance = result[:,0] if name=="melanism" else 1-result[:,0]
    # Keep the established Sorna black shoulder across all regions.
    knee,width = (.30,.080) if name=="melanism" and sorna else (.18,.152)
    excess = np.maximum(0.,knee-distance)
    bend = excess-excess/np.sqrt(1+(excess/width)**2)
    result[:,0] += bend if name=="melanism" else -bend
    return result,excess>0


def look_ab(name,key,r,legacy):
    if name is None:
        return r.median[1:]
    if key=="red" and name not in RED_REMOVED:
        # Both Sorna skins contain this red-brown crest shade. Keep its
        # hue even on the cool cell line. Leave room for the olive end of
        # the painted ramp so that the eye surround stays warm.
        red = oklab(np.array([104,37,38])/255)[1:]
        return red*((.025-r.offset[:,1].min())/red[0])
    # The earlier palette used the 128 cutoff. Apply its colour translation
    # to today's coverage so reinstated translucent paint keeps its offsets.
    old = legacy[key]
    goal = prior_target(name,key,old,legacy["base"])
    fitted,_,_ = fit_median(goal,old.offset,old.source,f"{name}/{key}")
    return r.median[1:]+(fitted-old.median)[1:]


def fits(shades,source,centre):
    rgb = linear_rgb(shades)
    return ((rgb>=0)&(rgb<=1)).all(-1) & (chroma(shades)<=chroma_limit(source,centre)-.00001)


def fit_ab(r,light,goal):
    """Move the whole layer toward neutral along the target hue ray.
    With painted offsets, neutral need not be feasible for every shade.
    """
    def sample(scale):
        ab = scale[:,None]*goal
        shades = np.empty((len(scale),len(r.rgb),3))
        shades[:,:,0] = light
        shades[:,:,1:] = r.offset[None,:,1:]+ab[:,None,:]
        centres = np.column_stack((np.zeros(len(ab)),ab))
        return fits(shades,r.source,centres[:,None,:]).all(1)

    if sample(np.ones(1))[0]:
        return goal
    steps = np.arange(255,0,-1)/256
    possible = steps[sample(steps)]
    if not len(possible):
        return None
    low = possible[0]
    high = low+1/256
    for _ in range(16):
        mid = (low+high)*.5
        if sample(np.array([mid]))[0]:
            low = mid
        else:
            high = mid
    return low*goal


def fit_shadows(shades,source,middle):
    # In melanism a few dark shades straddle opposite gamut boundaries:
    # no common reduction fits both. Only compress those shades radially.
    bad = ~fits(shades,source,middle)
    if not bad.any():
        return
    colors = shades[bad].copy()
    lo,hi = np.zeros(len(colors)),np.ones(len(colors))
    for _ in range(24):
        mid = (lo+hi)*.5
        test = colors.copy()
        test[:,1:] *= mid[:,None]
        ok = fits(test,source[bad],middle)
        lo,hi = np.where(ok,mid,lo),np.where(ok,hi,mid)
    shades[bad,1:] *= lo[:,None]


def colour_error(actual,goal):
    a,b = np.arctan2(actual[1],actual[0]),np.arctan2(goal[1],goal[0])
    return abs((np.degrees(a-b)+180)%360-180), abs(np.linalg.norm(actual)-np.linalg.norm(goal))


def check_colour(label,r,colors,goal):
    # Measure the encoded full layer before combining distinct patch colours.
    saved = oklab(colors/MAX)
    actual = np.array([weighted_median(channel,r.count) for channel in saved[:,1:].T])
    hue,delta = colour_error(actual,goal)
    if hue>5 or np.linalg.norm(actual)>np.linalg.norm(goal)+.00003:
        raise ValueError(f"{label}: hue drift {hue:.4f} deg, chroma drift {delta:.6f}")
    return hue


def weighted_median(values,counts):
    order = values.argsort()
    n = counts.sum()
    at = np.searchsorted(np.cumsum(counts[order]), [(n-1)//2,n//2],side="right")
    return values[order[at]].mean()


def coat_palette(name, skin, ramps, legacy):
    dl = 0. if name is None else LIGHTNESS[name][list(SETS).index(skin)]
    result = {}
    worst_hue = 0.
    for key,r in ramps.items():
        label = f"{skin}/{name}/{key}"
        # The olive part of the display layer takes the base swatch,
        # retaining its own source shading and the common lightness shift.
        if key=="olive" and name is not None:
            goal = look_ab(name,"base",ramps["base"],legacy)
        else:
            goal = look_ab(name,key,r,legacy)
        moved,bent = translate(r.source,[dl,0,0],name,skin.startswith("sorna"))
        ab = fit_ab(r,moved[:,0],goal) if name else goal
        if ab is None:
            if name!="melanism":
                raise ValueError(f"{label}: no shared chroma fits at the target hue")
            ab = goal
        moved[:,1:] = r.offset[:,1:]+ab
        shift = np.array([dl,*(ab-r.median[1:])])
        if name=="melanism":
            fit_shadows(moved,r.source,r.median+shift)
        if key=="red" and name and name not in RED_REMOVED and (moved[:,1:]<=0).any():
            raise ValueError(f"{label}: cool shade in the warm display marking")
        colors = np.rint(srgb(linear_rgb(moved))*MAX).astype(np.uint16)
        # In deep shadows, round jointly to the nearest OKLab shade.
        dark = moved[:,0]<.12
        if dark.any():
            trials = colors[dark,None,:].astype(int)+np.array(list(product((-1,0,1),repeat=3)))
            trials = np.clip(trials,0,MAX)
            error = abs(oklab(trials/MAX)-moved[dark,None,:]).max(2)
            colors[dark] = trials[np.arange(len(trials)),error.argmin(1)]
        worst_hue = max(worst_hue,check_colour(label,r,colors,goal))
        result[key] = colors,r.median+shift,bent,moved
    print(f"{skin}/{name}: worst layer hue drift {worst_hue:.4f} degrees")
    return result


def check_pairs(label,ramps,paint,counts,original=None):
    """Check signed layer differences in the encoded palette. For a patch
    compare matching regions, not a mixture of two pigment populations.
    """
    medians = {}
    common = paint["base"][1][0]-ramps["base"].median[0]
    for key,r in ramps.items():
        colors,middle,bent,moved = paint[key]
        if not np.isclose(middle[0]-r.median[0],common,rtol=0,atol=1e-12):
            raise ValueError(f"{label}: {key} has a separate coat shift")
        if not counts[key].any():
            continue
        weights = counts[key]
        saved = oklab(colors/MAX)[:,0]
        # Also compare the full output to the source file before alpha
        # thresholding whenever the median lies outside the shoulder.
        if original is not None and weighted_median(bent,weights)==0:
            medians[key,"source"] = weighted_median(saved,weights)-original[key]
        # Check the shoulder itself and all remaining linear texels.
        for role,w,src in (("all",weights,moved[:,0]),
                           ("linear",weights*(~bent),r.source[:,0])):
            if w.any():
                medians[key,role] = weighted_median(saved,w)-weighted_median(src,w)
    errors = []
    for left,right in combinations(ramps,2):
        for role in ("all","linear","source"):
            if (left,role) in medians and (right,role) in medians:
                error = abs(medians[left,role]-medians[right,role])
                if error>.02:
                    raise ValueError(f"{label}: {left}/{right} {role} drift {error:.6f}")
                errors.append(error)
    return max(errors,default=0.)


def feature(ramp, key, name, base, label):
    goal = None
    if name in FEATURES[key]:
        goal = oklab(np.array(colorsys.hls_to_rgb(*feature_target(name,key,ramp.swatch,base))))
    colors,middle,shoulder = ramp.tint(goal,label)
    ramp.check(label,colors,middle,shoulder,ramp.count)
    return colors[ramp.index]


def eye_pixels(pixels,near,name,label):
    """Approved rex colours, with the Brachiosaurus shading of each eye part."""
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
        fit_shadows(shades,part,target)
        result[use] = np.rint(srgb(linear_rgb(shades))*MAX).astype(np.uint16)
        saved = oklab(result[use]/MAX)
        if np.max(abs(saved[:,0]-shades[:,0]))>3e-5:
            raise ValueError(f"{label}: eye shading changed")

    code = LOOKS[name][-1]
    for side,iris_code in ((near,COOL[-1] if name=="chimerism" else code),(~near,code)):
        dark,ring,shine = pupil&side,iris&side,glint&side
        if (dark.sum(),ring.sum(),shine.sum())!=(4,16,1):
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


def display_regions(layer,faces):
    """Separate the two paints in JP3_2_red before any recolouring."""
    painted = layer[...,3]>0
    lab = oklab(layer[painted,:3]/255)
    hue = np.degrees(np.arctan2(lab[:,2],lab[:,1]))%360
    # A gap separates neck browns (up to 68 degrees) and the olive
    # muzzle (from 70 degrees). Female eye surrounds include olive paint.
    olive = np.zeros_like(painted)
    olive[painted] = (hue>=69)&(hue<180)
    for bone,_,_,_,(u,v,w,h) in faces:
        if bone.startswith(("eye","forehead")) or bone=="head1":
            x,X = sorted((round(u),round(u+w)))
            y,Y = sorted((round(v),round(v+h)))
            olive[y:Y,x:X] = False
    return {"red":painted & ~olive,"olive":olive}


def variants(folder, files, layers, markings_data, xyz, abundism_only, faces):
    masks,stripes,ids,first = markings_data
    # The rex reference cutoff of 26 keeps the translucent display paint,
    # including the female Sorna red, while rejecting nearly invisible bleed.
    solid = {key:layer[...,3]>=(26 if key in COAT else 128) for key,layer in layers.items()}
    # Leave the faint Sorna texels outside the eye at source RGBA.
    eye_paint = solid["eyes"]
    ramps = {key:Ramp(layer[solid[key],:3]) for key,layer in layers.items() if key!="eyes"}
    solid["eyes"] = layers["eyes"][...,3]>0
    coverage = {key:solid[key] for key in layers if key in COAT}
    coat = {key:ramps[key] for key in coverage}
    original = {key:np.median(oklab(v[v[...,3]>0,:3]/255)[:,0])
                for key,v in layers.items() if key in coat}
    # Keep the original swatches for the display rule. The actual colour
    # ramps, medians, spread checks and patch selections are per region.
    legacy = {key:Ramp(v[v[...,3]>=128,:3]) for key,v in layers.items() if key in coat}
    if "red" in layers:
        layer = layers["red"]
        for key,region in display_regions(layer,faces).items():
            coverage[key] = region & solid["red"]
            coat[key] = Ramp(layer[coverage[key],:3])
            original[key] = np.median(oklab(layer[region,:3]/255)[:,0])
            print(f"{key}: {coverage[key].sum()} exported / {region.sum()} painted")
        assert np.array_equal(coverage["red"] ^ coverage["olive"],solid["red"])
    full = {key:r.count for key,r in coat.items()}
    palettes = {}
    worst = 0.
    for name in LOOKS:
        path = folder/name
        if abundism_only and name!="abundism":
            with Image.open(path/"composite.png") as previous:
                yield name,np.asarray(previous)
            continue
        path.mkdir(exist_ok=True)
        composite = np.zeros((N,N,4),np.uint16)
        # Each pigment region gets a single translation across all layers.
        # Abundism uses an exact donor copy, not a second translation.
        primary = None if name in ("piebaldism","vitiligo","abundism") else name
        regions = [primary]
        if name in ("piebaldism","vitiligo","chimerism"):
            regions.append("cool" if name=="chimerism" else "leucism")
        mask = masks.get(name)
        selected = {}
        for key,r in coat.items():
            selected[key] = (mask[coverage[key]] if mask is not None else
                             np.zeros(len(r.index),bool))
        drift = 0.
        for i,which in enumerate(regions):
            if which not in palettes:
                palettes[which] = coat_palette(which,folder.name,coat,legacy)
            paint = palettes[which]
            counts = {}
            for key,r in coat.items():
                use = selected[key] if i else ~selected[key]
                counts[key] = np.bincount(r.index[use],minlength=len(r.count))
                colors,middle,shoulder,moved = paint[key]
                r.check(f"{folder.name}/{name}/{key}",colors,middle,shoulder,counts[key],moved,
                        shadows=which=="melanism")
            # Full palettes verify every pair even where a patch misses a layer.
            drift = max(drift,check_pairs(name,coat,paint,full,original))
            if mask is not None:
                drift = max(drift,check_pairs(name,coat,paint,counts))
        worst = max(worst,drift)
        for key,layer in layers.items():
            opaque = solid[key]
            if key in coat:
                # Reassemble the two Sorna regions into their single UV layer.
                pixels = np.empty((opaque.sum(),3),np.uint16)
                for part in (("red","olive") if key=="red" else (key,)):
                    index = coat[part].index
                    values = palettes[primary][part][0][index]
                    if len(regions)==2:
                        zone = selected[part]
                        values[zone] = palettes[regions[1]][part][0][index[zone]]
                    if key=="red":
                        pixels[coverage[part][opaque]] = values
                    else:
                        pixels = values
                if name=="abundism":
                    pixels[mask[opaque]] = stripes[opaque & mask].astype(np.uint16)*257
                if key=="base" and mask is not None:
                    colors = palettes[primary][key][0]
                    actual = mask.copy()
                    actual[opaque] = (pixels!=colors[coat[key].index]).any(1)
                    check_grid(name+"/base",actual,ids,first)
                    assert np.array_equal(actual,mask)
            elif key=="eyes":
                pixels = layer[opaque,:3].astype(np.uint16)*257
                pixels[eye_paint[opaque]] = eye_pixels(layer[eye_paint,:3],xyz[eye_paint,0]>0,
                                                       name,f"{folder.name}/{name}/eyes")
            else:
                pixels = feature(ramps[key],key,name,ramps["base"].swatch,
                                 f"{folder.name}/{name}/{key}")
            out = layer.astype(np.uint16)*257
            if key!="eyes":
                out[...,3] = opaque.astype(np.uint16)*MAX
            out[opaque,:3] = pixels
            if key=="eyes":
                check_eye(layer,out,f"{folder.name}/{name}")
            save_texture(path/files[key],out)
            # Bake translucent eye and coat paint at its original opacity.
            if key=="eyes" or (key in coat and key!="base"):
                weight = layer[opaque,3].astype(np.uint32)[:,None]
                below = composite[opaque,:3].astype(np.uint32)
                weight[composite[opaque,3]==0] = 255
                pixels = (pixels*weight+below*(255-weight)+127)//255
            composite[opaque,:3] = pixels
            composite[opaque,3] = MAX
        save_texture(path/"composite.png",composite)
        print(f"{name}: spread PASS, maximum pair drift {drift:.7f}",flush=True)
        yield name,(composite>>8).astype(np.uint8)
    print(f"{folder.name}: worst pair drift {worst:.7f}",flush=True)


def study(label_key,model,skin,abundism_only=False):
    island,sex = label_key.split("_")
    subject = f"{island.title()}    /    {sex.title()}"
    print(subject, flush=True)
    folder = OUT/label_key
    folder.mkdir(exist_ok=True)
    files,layers = read_layers(model,skin)
    faces = list(geometry(model,sex))
    xyz = surface(faces)
    markings_data = markings(faces,layers,xyz)
    reference = stack(layers)
    alpha = np.logical_or.reduce([v[...,3]>=128 for v in layers.values()])
    assert alpha[np.isfinite(xyz[...,0])].all()
    wide,close = (760,400),(528,400)
    body,_ = camera(faces,(1520,800),False,alpha)
    head,visible = camera(faces,(1056,800),True,alpha)
    near = (layers["eyes"][...,3]>0) & (xyz[...,0]>0)
    assert near.sum()==21 and np.isin(np.flatnonzero(near),visible).all()
    print("Near eye: 21/21 visible",flush=True)
    bodies = sheet(wide,"Pigment studies    /    Full body",subject)
    heads = sheet(close,"Pigment studies    /    Heads",subject)
    place(bodies,body(reference),wide,0,"Unchanged "+sex)
    place(heads,head(reference),close,0,"Unchanged "+sex)
    for number,(name,texture) in enumerate(variants(folder,files,layers,markings_data,xyz,abundism_only,faces),1):
        assert np.array_equal(texture[...,3],alpha*255)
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
        label(card,1570,53,"Brachiosaurus    /    "+subject,33,PAPER)
        card.save(folder/(name+".png"))
    bodies.save(folder/"sheet.png")
    heads.save(folder/"heads.png")


def eyes_check():
    """Compare the same head panels as the cards, with nearest-neighbour eye crops."""
    panels = [("Rex    /    Approved",OUT.parent/"pigment/_approved",(370,274))]
    for k in SETS:
        centre = (482,340) if k.startswith("nublar") else (462,370)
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
    parser.add_argument("--sorna-abundism-only",action="store_true")
    only = parser.parse_args().sorna_abundism_only
    for key,(model,skin) in SETS.items():
        if not only or key.startswith("sorna_"):
            study(key,model,skin,only)
    if not only:
        eyes_check()
