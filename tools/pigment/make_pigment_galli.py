"""Run python -B build/concept/pigment-galli/make_pigment_galli.py
NumPy + Pillow. Shared coat lightness shift and per-layer OKLab colours.
Outputs go beside this script unless --output-dir specifies another directory.
"""
from pathlib import Path
import argparse
import colorsys
import struct
import zlib
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ART = HERE.parents[3] / "ProjectNublar-Assets/assets/dinosaurs/gallimimus"
SKINS = ART / "textures/_skins"
SETS = ("jp_female","jp_male","jw_female","jw_male")
N = 1024
FEATURE_KEYS = {"eyes","mouth","nostrils","claws","toes"}


def read_layers(skin, mapped):
    film, sex = skin.split("_")
    source = SKINS / (film.upper()+" "+sex)
    files, layers = {}, {}
    ref = ART / "textures/showcase" / film / f"gallimimus_adult_{sex}_{film.upper()}.png"
    showcase = np.asarray(Image.open(ref).convert("RGBA"))
    stack = Image.new("RGBA",(N,N))
    for path in sorted(source.glob("*.png"),key=lambda p:(int(p.stem.split("_")[-2]),p.name)):
        key = path.stem.split("_")[-1]
        im = Image.open(path).convert("RGBA")
        assert im.size == stack.size and key not in layers
        files[key],layers[key] = path.name,np.asarray(im)
        if key!="eyelids":
            stack.alpha_composite(im)
    visible = showcase[...,3]>0
    assert visible[mapped].all() and np.array_equal(np.asarray(stack)[visible],showcase[visible])
    assert np.array_equal(np.asarray(stack)[...,3],showcase[...,3])
    assert np.array_equal(layers["eyes"][...,3],layers["eyelids"][...,3])
    print(skin,"showcase and UV coverage PASS",flush=True)
    return files,layers,showcase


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
    """Bedrock to Blockbench axes, box UVs and signed per-face UVs."""
    path = ART/"models/gallimimus_adult.geo.json"
    geo = json.loads(path.read_bytes())["minecraft:geometry"][0]
    scale = N / np.array([geo["description"]["texture_" + k] for k in ("width", "height")])
    assert (scale==4).all()
    transforms = {}
    for bone in geo["bones"]:
        name = bone["name"]
        pivot = np.array(bone["pivot"]) * [-1, 1, 1]
        parent, offset = transforms[bone["parent"]] if "parent" in bone else (np.eye(3), 0)
        rot = parent @ rotation(bone.get("rotation", [0,0,0]))
        shift = offset + (parent - rot) @ pivot
        transforms[name] = rot, shift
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



def cells(layers,xyz):
    """Measure the common grid from horizontal and vertical base transitions."""
    paint = layers["base"]
    step = [int(np.gcd.reduce(np.nonzero(np.any(np.diff(paint,axis=i),axis=2))[i]+1))
            for i in (0,1)]
    print("Measured paint grid",step)
    assert step == [4,4]
    n = step[0]
    tiles = xyz.reshape(N//n,n,N//n,n,3).swapaxes(1,2)
    valid = np.isfinite(tiles[:,:,0,0,0])
    ids = np.full(valid.shape,-1,int)
    ids[valid] = np.arange(valid.sum())
    ids = ids.repeat(n,0).repeat(n,1)
    assert np.array_equal(ids>=0,np.isfinite(xyz[...,0]))
    first = np.arange(N*N).reshape(N,N)[::n,::n][valid]
    return ids,tiles[valid].mean((1,2)),first


def check_grid(name, mask, ids, first):
    # Check actual full-resolution membership, including irregular cells.
    mapped = ids>=0
    if mask[~mapped].any() or not np.array_equal(mask[mapped],mask.ravel()[first][ids[mapped]]):
        raise ValueError(f"{name} has off-grid edges")
    if not mask.any() or mask[mapped].all():
        raise ValueError(f"{name} is empty or covers the entire animal")


PATTERNS = {"jp_female":("brown","tail-stripes"), "jp_male":("dark-blue",),
            "jw_female":("stripes",), "jw_male":("body-spots","leg-spots")}


def body_region(bone):
    name = bone.lower()
    if name.startswith(("tail","undertail")):
        return "tail"
    if name.startswith(("leg","foot")):
        return "leg"
    if "arm" in name:
        return "arm"
    if name.startswith(("neck","throat","dewalp")):
        return "neck"
    if name in ("hips","chest","chestlower","belly1","belly2","lowerbody","pubis"):
        return "torso"
    return "head"


def cell_faces(faces,uv):
    # Use the same first owner as surface() when several faces share a UV.
    owners = np.full((N//4,N//4),-1,int)
    for i,(_,_,_,_,(u,v,w,h)) in enumerate(faces):
        x,X = sorted((int(u)//4,int(u+w)//4))
        y,Y = sorted((int(v)//4,int(v+h)//4))
        tile = owners[y:Y,x:X]
        tile[tile<0] = i
    face = owners[tuple(uv.T)]
    assert (face>=0).all()
    regions = np.array([body_region(f[0]) for f in faces])
    return face,regions[face]


def grow(skin,layers,faces,points,ids,first,ripple):
    """D953 study at 50% growth. Rank neighbours of the original marks only."""
    keys = PATTERNS[skin]
    alpha = np.array([layers[k].reshape(-1,4)[first,3] for k in keys])
    strength = alpha.max(0)
    marked = strength>=128
    seeds = np.flatnonzero(marked)
    uv = np.column_stack(np.unravel_index(first,(N,N)))//4
    face,region = cell_faces(faces,uv)

    # Protect small features and contrasting stripes, including partly covered cells.
    blocked = layers["base"].reshape(-1,4)[first,3]==0
    for key in FEATURE_KEYS | {"body-stripes","stripes"}:
        if key in layers and key not in keys:
            cells_alpha = layers[key][...,3].reshape(N//4,4,N//4,4).max((1,3))
            blocked |= cells_alpha[tuple(uv.T)]>=128
    gold = np.zeros(len(points))
    if skin=="jw_male":
        gold = layers["lighter-color"].reshape(-1,4)[first,3]/255

    score = np.full(len(points),np.inf)
    donor = np.full(len(points),-1,int)
    free = np.flatnonzero(~(marked|blocked))
    # Bound the working set while comparing each candidate to every seed.
    for dest in np.array_split(free,24):
        step = uv[dest,None]-uv[seeds]
        dist = np.sqrt(np.sum(step*step,axis=2))
        same = face[dest,None]==face[seeds]
        delta = points[dest,None]-points[seeds]
        model = np.sqrt(np.sum(delta*delta,axis=2))
        # Use grid distance on a face and model distance across seams.
        seam = np.maximum(.95,model)+.28+(region[dest,None]!=region[seeds])*.85
        near = np.where(same,dist,seam)
        best = near.argmin(1)
        d = near[np.arange(len(dest)),best]
        donor[dest] = seeds[best]

        # Prefer translucent edges. Penalise filling a one-cell gap between
        # opposing marks or covering the JW male's gold ground colour.
        touches = ((near<1.06)&same)[:,:,None]
        bridge = ((touches&(step==1)).any(1)&(touches&(step==-1)).any(1)).any(1)
        edge = strength[dest].astype(float)/128
        score[dest] = d-.25*edge+.135*ripple[dest]+.45*bridge+.35*gold[dest]
        score[dest[d>1.81]] = np.inf

    # Allocate half of each region's pattern area, then distribute the
    # remainder by rank. Half a cell rounds up once for the whole skin.
    target = (len(seeds)+1)//2
    grown = np.zeros_like(marked)
    for group in np.unique(region[seeds]):
        quota = np.count_nonzero(marked & (region==group))//2
        use = np.flatnonzero((region==group)&np.isfinite(score))
        grown[use[np.argsort(score[use])[:quota]]] = True
    extra = np.flatnonzero(~grown & np.isfinite(score))
    grown[extra[np.argsort(score[extra])[:target-grown.sum()]]] = True
    if grown.sum()!=target or (grown&marked).any():
        raise ValueError(f"{skin}: cannot grow the pattern by {target} cells")

    # Extend only the winning pattern layer with the donor's original RGBA.
    # This leaves the belly, accent colours and blink overlays in paint order.
    mask = (ids>=0)&grown[ids]
    check_grid("abundism",mask,ids,first)
    winner = alpha.argmax(0)
    destinations = np.flatnonzero(mask)
    origins = donor[ids.ravel()[destinations]]
    expanded = {}
    for i,key in enumerate(keys):
        chosen = winner[origins]==i
        expanded[key] = layers[key].copy()
        pixels = expanded[key].reshape(-1,4)
        pixels[destinations[chosen]] = pixels[first[origins[chosen]]]
    after = np.maximum.reduce([v.reshape(-1,4)[first,3] for v in expanded.values()])>=128
    assert np.array_equal(after,marked|grown)
    print(f"{skin} abundism: {marked.sum()} -> {after.sum()} of {len(points)} cells",flush=True)
    return expanded


def spots(points, eye):
    rng = np.random.default_rng(1729)
    white = np.zeros(len(points), bool)
    free = np.full(len(points), np.inf)
    for i in rng.permutation(len(points)):
        head = points[i,1]>47
        radius = rng.uniform(.48,.76) if head else rng.uniform(.75,1.48)
        if free[i] < radius+1.25 or np.linalg.norm(points[i]-eye)<2.1:
            continue
        centre = points[i]
        near = np.flatnonzero(abs(points[:,1]-centre[1]) < radius+5)
        dist = np.linalg.norm(points[near]-centre,axis=1)
        white[near] |= dist <= radius
        free[near] = np.minimum(free[near],dist-radius)
    return white


def markings(skin, layers, xyz, faces):
    ids, pts, first = cells(layers,xyz)
    eye = xyz[layers["eyes"][...,3]>0].mean(0)
    x,y,z = pts.T
    sin,cos = np.sin,np.cos
    ripple = sin(.87*x+.42*y) + cos(.86*z-.4*x) + sin(1.12*y+.56*z)
    edge = sin(.55*y+.3*z) + .9*cos(.45*x-.6*z) + .45*ripple
    pie = np.zeros(len(pts),bool)
    for cx,cy,cz,rx,ry,rz in [
        (0,50,-33, 3,4,1.4), (0,42,-25, 4,4.4,6),
        (2,30,-14, 8,8,6.7), (3,21,1, 5,6,6),
        (-2,7,1, 6,4,5), (0,32,18, 5,6,6), (0,33,40, 4,4,3)
    ]:
        noise = .23 if cy>47 else 1
        pie |= ((x-cx)/rx)**2 + ((y-cy+.6*noise*edge)/ry)**2 + ((z-cz+noise*edge)/rz)**2 < 1+.1*ripple
    split = x + 7*sin(.20*(z+11)+.14*y)+1.3*edge
    facial = z-eye[2]+1.25+.28*(y-eye[1])+.15*edge+1.6*x
    blend = np.clip((y-42)/5,0,1)
    split = (1-blend)*split + blend*facial
    expanded = grow(skin,layers,faces,pts,ids,first,ripple)
    result = {}
    for name, values in (("piebaldism",pie), ("vitiligo",spots(pts,eye)),
                         ("chimerism",split>0)):
        mask = (ids>=0) & values[ids]
        check_grid(name,mask,ids,first)
        result[name] = mask
        print(f"{name}: grid PASS, {values.mean():.1%} of cells",flush=True)
    return result,expanded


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
    frame = basis((1,.09,-.29) if head else (1,.245,-.65))
    corners = np.array([p+i*r+j*t for _,p,r,t,_ in faces for i in (0,1) for j in (0,1)])
    points = corners @ frame.T
    if head:
        centre = frame @ (eye+[0,-1.25,-1.2])
        scale = W/10.0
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
        for key in ("footLeft","footRight"):
            foot = np.mean([p+.5*(r+t) for k,p,r,t,_ in faces if k==key],axis=0)
            for width,length,weight in [(4,6,.15),(2,3.5,.39)]:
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
    label(sheet,42,h//2+9,"Gallimimus",55,PAPER)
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
    assert key in FEATURE_KEYS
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
    return goal


# One signed shift per coat, including the blink layer. Order follows SETS.
# The shared pale belly limits positive shifts, dark markings limit negative ones.
LIGHTNESS = {
    "albinism":     (.110,.110,.110,.110),
    "amelanism":    (.010,.085,.010,.095),
    "leucism":      (.115,.115,.115,.115),
    "hypomelanism": (.064,.100,.064,.100),
    "isabellinism": (-.030,.062,-.030,.062),
    "ino":          (.084,.107,.084,.107),
    "melanism":     (-.190,-.296,-.358,-.305),
    "erythrism":    (-.125,-.018,-.125,-.018),
    "xanthism":     (.017,.070,.017,.070),
    "axanthism":    (-.135,-.044,-.135,-.044),
    "anerythrism":  (-.125,-.058,-.125,-.058),
    "cyanism":      (-.123,-.015,-.123,-.015),
    "chimerism":    (-.090,.015,-.090,.015),
    "cool":         (-.180,-.172,-.247,-.185),
}
RED_REMOVED = {"albinism","leucism","ino","melanism","anerythrism","axanthism"}


def translate(light, shift):
    # Soft shoulders only at absolute black and white.
    moved = light+shift
    distance = np.minimum(moved,1-moved)
    knee = np.where(moved>.5,.065,.131)
    width = np.where(moved>.5,.023,.058)
    # JP female tail stripes include olive shadows requiring L >= .14.
    if shift in (-.190,-.180):
        knee,width = .18,.039
    excess = np.maximum(0.,knee-distance)
    bend = excess-excess/np.sqrt(1+(excess/width)**2)
    return moved+np.sign(.5-moved)*bend,excess>0


def look_ab(name,key,r,skin,base):
    if name is None:
        return r.median[1:]
    if skin=="jp_male" and key in ("stripes","body-spots") and name not in RED_REMOVED:
        # The red display paint stays red-brown even on blue animals.
        return oklab(np.array([165,64,37] if key=="stripes" else [133,60,40])/255)[1:]
    role = "base"
    if key in ("belly","white","body-stripes"):
        role = "belly"
    elif key in ("brown","dark-blue","tail-stripes","stripes","body-spots","leg-spots","eyelids"):
        role = "back"
    elif key in ("light-blue","cyan","peach","head-light","lighter-color"):
        role = "blue"
    return prior_target(name,role,r,base)[1:]


def fits(shades):
    rgb = linear_rgb(shades)
    return ((rgb>=0)&(rgb<=1)).all(-1)


def fit_ab(r,light,goal):
    """Move the whole layer toward neutral along the target hue ray.
    With painted offsets, neutral need not be feasible for every shade.
    """
    def sample(scale):
        ab = scale[:,None]*goal
        shades = np.empty((len(scale),len(r.rgb),3))
        shades[:,:,0] = light
        shades[:,:,1:] = r.offset[None,:,1:]+ab[:,None,:]
        return fits(shades).all(1)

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


def fit_shadows(shades):
    """For an individual shade outside sRGB, contract a,b along its hue ray."""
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


def tint(r,goal,dl,label):
    moved = r.source.copy()
    moved[:,0],_ = translate(moved[:,0],dl)
    ab = fit_ab(r,moved[:,0],goal)
    if ab is None:
        raise ValueError(f"{label}: no common chroma fits")
    moved[:,1:] = r.offset[:,1:]+ab
    rgb = np.rint(srgb(linear_rgb(moved))*MAX).astype(np.uint16)
    dark = moved[:,0]<.15
    if dark.any():
        delta = np.indices((3,3,3)).reshape(3,-1).T-1
        trials = np.clip(rgb[dark,None,:].astype(int)+delta,0,MAX)
        error = abs(oklab(trials/MAX)-moved[dark,None,:]).max(2)
        rgb[dark] = trials[np.arange(len(trials)),error.argmin(1)]
    saved = oklab(rgb/MAX)
    if np.max(abs(saved-moved))>3e-5:
        raise ValueError(f"{label}: encoded offset changed")
    hue = check_colour(label,r,rgb,goal)
    drift = weighted_median(saved[:,0],r.count)-r.median[0]-dl
    return rgb,drift,hue


def coat_palette(name,skin,ramps):
    dl = 0 if name is None else LIGHTNESS[name][SETS.index(skin)]
    result,errors,hues = {},[],[]
    for key,r in ramps.items():
        goal = look_ab(name,key,r,skin,ramps["base"])
        rgb,drift,hue = tint(r,goal,dl,f"{skin}/{name}/{key}")
        result[key] = rgb[r.index]
        errors.append(drift)
        hues.append(hue)
    gap = np.ptp(errors)
    print(f"{skin}/{name}: worst pair drift {gap:.6f}, hue {max(hues):.4f} deg")
    if gap>.02:
        raise ValueError(f"{skin}/{name}: contrast error {gap}")
    return result


def feature(r,key,name,base):
    if key=="claws":
        key = "toes"
    if name not in FEATURES[key]:
        return r.rgb[r.index].astype(np.uint16)*257
    goal = oklab(np.array(colorsys.hls_to_rgb(*feature_target(name,key,r.swatch,base))))
    rgb,_,_ = tint(r,goal[1:],goal[0]-r.median[0],f"{name}/{key}")
    return rgb[r.index]


def eye_pixels(pixels,near,name,label):
    """Approved rex colours, with the Gallimimus shading of each eye part."""
    pupil = pixels.max(1)<=8
    glint = pixels.min(1)==234
    iris = ~(pupil | glint)
    original = oklab(pixels/255)
    result = pixels.astype(np.uint16)*257
    result[glint] = MAX

    def tint_part(use,code):
        target = oklab(np.array(list(bytes.fromhex(code)))/255)
        part = original[use]
        shades = np.tile(target,(len(part),1))
        shades += part-np.median(part,axis=0)
        # Reduce chroma only where the lighter iris shades leave sRGB.
        fit_shadows(shades)
        result[use] = np.rint(srgb(linear_rgb(shades))*MAX).astype(np.uint16)
        saved = oklab(result[use]/MAX)
        if np.max(abs(saved[:,0]-shades[:,0]))>3e-5:
            raise ValueError(f"{label}: eye shading changed")

    code = LOOKS[name][-1]
    for side,iris_code in ((near,COOL[-1] if name=="chimerism" else code),(~near,code)):
        dark,ring,shine = pupil&side,iris&side,glint&side
        if (dark.sum(),ring.sum(),shine.sum())!=(4,11,1):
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


def coverage(skin,key,layer):
    # Rex/Brachiosaurus cutoff for unstable RGB in near-transparent paint.
    # JP male body spots have one consistent red ramp even at alpha 1.
    cutoff = 1 if key in FEATURE_KEYS or (skin=="jp_male" and key=="body-spots") else 26
    return layer[...,3]>=cutoff


def prepare(skin,layers):
    solid = {k:coverage(skin,k,v) for k,v in layers.items()}
    ramps = {k:Ramp(v[solid[k],:3]) for k,v in layers.items() if k!="eyes"}
    return solid,ramps


def variants(folder, files, layers, markings_data, xyz):
    masks,expanded = markings_data
    solid,ramps = prepare(folder.name,layers)
    coat = {k:r for k,r in ramps.items() if k not in FEATURE_KEYS}
    palettes = {}
    for name in LOOKS:
        path = folder/name
        path.mkdir(exist_ok=True)
        primary = None if name in ("piebaldism","vitiligo","abundism") else name
        secondary = "cool" if name=="chimerism" else "leucism"
        for which in (primary,secondary):
            if which not in palettes:
                palettes[which] = coat_palette(which,folder.name,coat)
        mask = masks.get(name)
        composite = np.zeros((N,N,4),np.uint16)
        for key,layer in layers.items():
            opaque = solid[key]
            if name=="abundism" and key in expanded:
                layer = expanded[key]
                opaque = coverage(folder.name,key,layer)
                pixels = layer[opaque,:3].astype(np.uint16)*257
            elif key in coat:
                pixels = palettes[primary][key].copy()
                if mask is not None:
                    zone = mask[opaque]
                    pixels[zone] = palettes[secondary][key][zone]
            elif key=="eyes":
                pixels = eye_pixels(layer[opaque,:3],xyz[opaque,0]>0,name,f"{folder.name}/{name}/eyes")
            else:
                pixels = feature(ramps[key],key,name,coat["base"].swatch)
            out = np.zeros_like(composite)
            out[opaque,:3] = pixels
            out[opaque,3] = layer[opaque,3].astype(np.uint16)*257
            if key=="eyes":
                check_eye(layer,out,f"{folder.name}/{name}")
            save_texture(path/files[key],out)
            if key=="eyelids":
                continue
            # Source-over at the original opacity, rounded to 16 bits.
            top = out[opaque,3:4].astype(float)/MAX
            below = composite[opaque].astype(float)
            rest = below[:,3:4]/MAX*(1-top)
            composite[opaque,:3] = np.rint((pixels*top+below[:,:3]*rest)/(top+rest))
            composite[opaque,3:4] = np.rint(MAX*(top+rest))
        save_texture(path/"composite.png",composite)
        yield name,(composite>>8).astype(np.uint8)


def study(label_key,source,faces,xyz,output):
    film,sex = label_key.split("_")
    subject = f"{film.upper()}    /    {sex.title()}"
    print(subject,flush=True)
    folder = output/label_key
    folder.mkdir(parents=True,exist_ok=True)
    files,layers,reference = source
    markings_data = markings(label_key,layers,xyz,faces)
    alpha = reference[...,3]>0
    wide,close = (760,400),(528,400)
    eyes = layers["eyes"][...,3]>0
    eye = xyz[eyes].mean(0)
    body,_ = camera(faces,(1520,800),False,alpha,eye)
    head,visible = camera(faces,(1056,800),True,alpha,eye)
    near = eyes & (xyz[...,0]>0)
    assert near.sum()==16 and np.isin(np.flatnonzero(near),visible).all()
    assert np.array_equal(markings_data[0]["chimerism"][eyes],xyz[eyes,0]>0)
    print("Near eye: 16/16 visible",flush=True)
    bodies = sheet(wide,"Pigment studies    /    Full body",subject)
    heads = sheet(close,"Pigment studies    /    Heads",subject)
    place(bodies,body(reference),wide,0,"Unchanged "+sex)
    place(heads,head(reference),close,0,"Unchanged "+sex)
    for number,(name,texture) in enumerate(variants(folder,files,layers,markings_data,xyz),1):
        assert (texture[np.isfinite(xyz[...,0]),3]>0).all()
        full,detail = body(texture),head(texture)
        title = name.capitalize()
        place(bodies,full,wide,number,title)
        place(heads,detail,close,number,title)
        card = Image.new("RGB",(2584,904),INK)
        card.paste(full,(0,104))
        card.paste(detail,(1528,104))
        label(card,40,53,f"{number:02}",36,GOLD)
        label(card,125,52,title,53,PAPER)
        label(card,1570,53,"Gallimimus    /    "+subject,33,PAPER)
        card.save(folder/(name+".png"))
    bodies.save(folder/"sheet.png")
    heads.save(folder/"heads.png")


def eyes_check(output):
    """Compare the same head panels as the cards, with nearest-neighbour eye crops."""
    panels = [("Rex    /    Approved",HERE.parent/"pigment/_approved",(370,274))]
    for k in SETS:
        film,sex = k.split("_")
        panels.append((film.upper()+"    /    "+sex.title(),output/k,(363,277)))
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
    board.save(output/"eyes_check.png")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir",type=Path,default=HERE)
    output = parser.parse_args().output_dir
    faces = list(geometry())
    xyz = surface(faces)
    sources = {key:read_layers(key,np.isfinite(xyz[...,0])) for key in SETS}
    for key,source in sources.items():
        study(key,source,faces,xyz,output)
    eyes_check(output)
