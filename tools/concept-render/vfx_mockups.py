"""Build the four offline VFX concept plates. From the repo root run
python -B tools/concept-render/vfx_mockups.py (Pillow with animated WebP and NumPy).
Pass --placements for the landmark sheets or --match for the game-to-render comparisons.
"""
import sys
sys.dont_write_bytecode = True  # the render's only scratch directory is under build/

from copy import copy
import base64
import csv
import html
import io
import json
import math
import zipfile
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

# dust_trail reads its positional arguments on import.
PLACEMENTS = __name__ == "__main__" and sys.argv[1:] == ["--placements"]
MATCH = __name__ == "__main__" and sys.argv[1:] == ["--match"]
if PLACEMENTS or MATCH:
    sys.argv.pop()
import dust_trail as rig
import wound_decals as skin


OUT = Path("build/concept-render/vfx")
PAGE = Path("docs/mockups/2026-12-02-vfx-mockups.html")
JAR = Path("common/build/moddev/artifacts/vanilla-26.2-1.jar")
W, H = 896, 416
skin.W, skin.H = W, H
UP = np.array([0., 1., 0.])
FORWARD = np.array([0., 0., -1.])
FPS = 20
REF = "reference start value, not in the plan"
GUESS = "guess"
VFX = "F2.3 · Scope: Dino VFX"


def unit(v):
    return v / np.linalg.norm(v)

# CommonClientClass.registerLayerNames, after DinoLayer.drawOrder and the
# awake male conditions. True means the tinted pass also gets a white pass.
MALE_LAYERS = {
    "tyrannosaurus_rex": ("base belly yellow back pattern feet", "mouth teeth eyes nostrils claws"),
    "dilophosaurus": ("back belly pattern whiteoutline red", "mouth nostrils teeth eyes frills frillsgreen frillswhite frillsred claws"),
    "triceratops": ("midtone darkercolor pattern head brown spots", "toes mouth +eyesockets nostrils eyes horn3_grey"),
}
SWAY = dict(hips=(.5,0,0,0),neck1=(1,90,0,0),head=(-3,100,0,0),
            tail1=(2,-60,2,-210),tail2=(2,-90,2,-250),tail3=(2,-120,2,-300))
# The CSV records clip time. The independent 7.2-second breathing clock was
# estimated once per body series from the photographed tail. The head views
# are three separate replays; offsets include the elapsed capture time.
CAPTURE_SWAY = {"roar":(3.3,13.28,17.74,22.13),
                "drink":(3.8,13.44,18.70,23.97),
                "spit":(2.9,7.22,10.02,12.82)}


def layered_skin(species):
    folder=rig.ASSETS/f"textures/entity/{species}/male"
    def read(name):
        with Image.open(folder/f"{name}.png") as im:
            return im.convert("RGBA")
    base=read("base")
    # The base is a cutout. Eight unedited DinoData slots are RGB white.
    # For the cutout shader the alpha test precedes vertex colour multiplication.
    base.putalpha(base.getchannel("A").point(lambda a:255 if a>=26 else 0))
    tinted,remaining=MALE_LAYERS[species]
    for name in ["+"+s for s in tinted.split()]+remaining.split():
        layer=read(name.lstrip("+"))
        layer.putalpha(layer.getchannel("A").point(lambda a: a if a >= 26 else 0))
        base.alpha_composite(layer)
        if name.startswith("+"):
            base.alpha_composite(layer)
    return np.array(base)


def bake_track(ch):
    """5.5.6 ActorBoneAnimationKeyframe.bake and inheritParentEasings."""
    keys=[]
    def add(t,k,parent="linear"):
        if not isinstance(k,dict):
            keys.append((t,np.asarray(k,dtype=float)*np.ones(3),parent))
            return
        mode=k.get("lerp_mode",k.get("easing",parent))
        if mode not in ("linear","catmullrom") or k.get("easingArgs"):
            raise ValueError(f"Unverified easing: {k}")
        eps=float(np.float32(1e-5))
        for tag,dt in (("pre",-eps),("vector",0.),("post",eps)):
            if tag in k:
                add(t+dt,k[tag],mode)
    if isinstance(ch,dict) and not set(ch).intersection(("pre","post","vector")):
        for t,k in sorted(ch.items(),key=lambda kv:float(kv[0])):
            add(float(t),k)
    else:
        add(0.,ch)
    return np.array([t for t,_,_ in keys]),keys


def gecko_sample(track,t):
    times,keys=track
    i=times.searchsorted(t,side="left")
    if i==0 or i==len(keys):
        return keys[0 if i==0 else -1][1]
    t0,a,_=keys[i-1]
    t1,b,mode=keys[i]
    if mode=="linear":
        return a+(b-a)*((t-t0)/(t1-t0))
    return skin.sample([(x,y) for x,y,_ in keys[max(0,i-2):i+2]],t)


class SceneRig:
    """Bind one asset at a time to the existing clip sampler and bone hierarchy."""
    def __init__(self, species, clip, adult, tail_bone=None, *, previous=False):
        geo = json.loads((rig.ASSETS / f"geckolib/models/entity/{species}.geo.json").read_text())["minecraft:geometry"][0]
        anims = json.loads((rig.ASSETS / f"geckolib/animations/entity/{species}.animation.json").read_text())
        rig.clip = anims["animations"][clip]
        rig.bones = geo["bones"]
        rig.by_name = {b["name"]: b for b in rig.bones}
        self.length = rig.clip["animation_length"]
        self.previous=previous or bool(tail_bone)
        self.loop=rig.clip.get("loop") is True
        self.bones=geo["bones"]
        self.tracks={name:{prop:bake_track(ch) for prop,ch in bone.items()
                            if prop in ("position","rotation","scale")}
                     for name,bone in rig.clip["bones"].items()} if not self.previous else {}
        # dust_trail supplies key decoding, Catmull-Rom and the full pose transform.
        # Some of these clips also have simple linear key intervals.
        rig.CH = {}
        for name in rig.by_name:
            rig.CH[name] = {}
            for prop in ("rotation", "position", "scale"):
                keys = rig.channel(name, prop)
                if keys:
                    source = rig.clip["bones"][name][prop]
                    curved = {float(t) for t, k in source.items()
                              if isinstance(k, dict) and k.get("lerp_mode") == "catmullrom"
                              and t not in ("pre", "post", "vector")} if len(keys) > 1 else set()
                    keys = (np.array([t for t, v in keys]), keys, curved)
                rig.CH[name][prop] = keys
        rig.sample = sample_channel
        self.factor = adult / 16
        skin_name = "dilophosaurus_frill_open" if clip == "spit" else species
        if self.previous:
            with Image.open(rig.ASSETS / f"textures/entity/{species}/male/{skin_name}.png") as tex:
                self.texture = np.array(tex.convert("RGBA"))
        else:
            self.texture=layered_skin(species)
        self.ts = self.texture.shape[1] / geo["description"]["texture_width"]
        self.faces = {}
        self.corners = {}
        for b in rig.bones:
            cubes = b.get("cubes", [])
            if not cubes:
                continue
            faces, corners = [], []
            for cube in cubes:
                geom, pts = skin.cube_faces(cube,legacy_box_uv=self.previous)
                if not self.previous:
                    # GeometryCube.bakeQuads submission order matters on coincident tooth/frill cards.
                    names = [n for n in skin.FACE_ORDER if not isinstance(cube["uv"],dict) or n in cube["uv"]]
                    sides = dict(zip(names,geom,strict=True))
                    geom = [sides[n] for n in ("west","east","north","south","up","down") if n in sides]
                corners.extend(pts)
                for tl, re, de, uv in geom:
                    if np.linalg.norm(np.cross(re, de)) > 1e-8:
                        faces.append((tl, re, de, uv))
            self.faces[b["name"]] = faces
            self.corners[b["name"]] = np.array(corners)
        self.bone = tail_bone
        if tail_bone:
            pts = self.corners[tail_bone]
            self.tip = pts[np.isclose(pts[:,2],max(pts[:,2]))].mean(0)
            self.tip[2] += .04/self.factor
        self.sway_offset=CAPTURE_SWAY.get(clip,(0.,))[0]
        self.floor = 0
        feet = [v for k, v in self.bounds(0).items() if any(s in k.lower() for s in ("foot", "toe", "hoof"))]
        self.floor = min(v[:, 1].min() for v in feet)
        if not self.previous:
            self.floor=-.01*adult

    @lru_cache(maxsize=240)
    def pose(self, t):
        if self.previous:
            return rig.bone_matrices(min(t, self.length))
        clock=t%self.length if self.loop else np.clip(t,0.,self.length)
        mats={}
        for b in self.bones:
            n=b["name"]
            channels={k:gecko_sample(v,clock) for k,v in self.tracks.get(n,{}).items()}
            rot=np.array(b.get("rotation",[0,0,0]),float)+channels.get("rotation",0)
            if n in SWAY:
                amp,phase,yaw,yp=SWAY[n]
                age=t+self.sway_offset
                rot[:2]+=[amp*math.cos(math.radians(100*age+phase)),yaw*math.cos(math.radians(50*age+yp))]
            linear=skin.rot_matrix(rot*[-1,-1,1])@np.diag(channels.get("scale",np.ones(3)))
            pivot=np.asarray(b["pivot"])*[-1,1,1]
            shift=channels.get("position",np.zeros(3))*[-1,1,1]
            local=skin.affine(linear,pivot+shift-linear@pivot)
            mats[n]=mats[b["parent"]]@local if "parent" in b else local
        return mats

    def transform(self, name, t):
        mat = self.pose(t)[name]
        return mat[:3, :3] * self.factor, mat[:3, 3] * self.factor - UP * self.floor

    def bounds(self, t):
        result = {}
        for name, corners in self.corners.items():
            r, offset = self.transform(name, t)
            result[name] = corners @ r.T + offset
        return result

    def emitter(self, t):
        r, offset = self.transform(self.bone, t)
        return r @ self.tip + offset

    def draw(self, color, depth, cam, t):
        for bone, faces in self.faces.items():
            r, offset = self.transform(bone, t)
            for tl, re, de, uv in faces:
                face = skin.Face("", r @ tl + offset, r @ re, r @ de, uv)
                if np.linalg.norm(face.right) * np.linalg.norm(face.down) > 1e-12:
                    skin.raster_face(color, depth, cam, face, self.texture, self.ts,layered=not self.previous)


def sample_channel(track, t):
    if track is None:
        return None
    times, keys, curved = track
    i = int(times.searchsorted(t, side="right"))
    if i == 0 or i == len(keys):
        return np.asarray(keys[0 if i == 0 else -1][1])
    t0, a = keys[i - 1]
    t1, b = keys[i]
    if t0 in curved or t1 in curved:
        return skin.sample(keys[max(0, i - 2):i + 2], t)
    return np.asarray(a) + (np.asarray(b) - a) * ((t - t0) / (t1 - t0))


RIGS = {
    "roar": ("tyrannosaurus_rex", "roar", 1.),
    "drink": ("triceratops", "drink", 1.32),
    "spit": ("dilophosaurus", "spit", .84),
    "whip": ("brachiosaurus", "tailwhip", 1.61, "tail5"),
}


class Camera:
    project = skin.Camera.project

    def __init__(self, yaw, pitch, points):
        self.set_angle(yaw,pitch)
        xy = points @ self.axes.T
        self.scale = min((W-76) / np.ptp(xy[:, 0]), (H-70) / np.ptp(xy[:, 1]))
        self.origin = np.array([W/2, H/2+7]) - self.scale * (xy.min(0) + xy.max(0))/2

    def set_angle(self,yaw,pitch):
        yaw, pitch = np.radians([yaw, pitch])
        self.eye = np.array([math.cos(pitch)*math.cos(yaw), math.sin(pitch), -math.cos(pitch)*math.sin(yaw)])
        self.right = unit(np.cross(-self.eye, UP))
        self.down = -np.cross(self.right, -self.eye)
        self.axes = np.stack([self.right, self.down])


class Perspective(Camera):
    """Pinhole camera in the local, right-handed coordinates of the adult rig."""
    def __init__(self,target,yaw,pitch,distance,fov,width,height):
        self.set_angle(yaw,pitch)
        self.pos=np.asarray(target)+self.eye*distance
        self.origin=np.array([width,height])*.5
        self.focal=height/(2*math.tan(math.radians(fov)/2))

    def project(self,points):
        delta=np.asarray(points)-self.pos
        return self.origin+(delta@self.axes.T)*self.focal/np.maximum(.001,-delta@self.eye)[...,None]

    @classmethod
    def fit(cls,points,yaw,pitch,fov=34,margin=.88):
        # One camera for an entire clip. Fit every supplied point, including
        # its actual depth, against the four perspective frustum planes.
        p=np.asarray(points)
        cam=cls(p.mean(0),yaw,pitch,1.,fov,W,H)
        xy=p@cam.axes.T
        target=cam.right*np.mean([xy[:,0].min(),xy[:,0].max()])+cam.down*np.mean([xy[:,1].min(),xy[:,1].max()])+cam.eye*np.mean(p@cam.eye)
        d=p-target
        needed=np.maximum(abs(d@cam.right)*cam.focal/(W*.5*margin),
                          abs(d@cam.down)*cam.focal/(H*.5*margin))
        cam.pos=target+cam.eye*np.max(needed+d@cam.eye)
        return cam


GT = OUT/"groundtruth"
# modelBounds() and HeadFrame from EffectMockupGroundTruthClientGameTest.
CAPTURE = {"roar":(6.194,4.023,2.9,1.6,2.25,1.6),
           "drink":(2.945,2.267,2.5,0.,.8,1.8),
           "spit":(4.915,4.248,2.4,0.,2.1,1.3)}


def test_camera(key,view,w,h):
    reach,top,forward,left,up,radius=CAPTURE[key]
    adult=RIGS[key][2]
    if view=="body":
        tan=math.tan(math.radians(35))
        distance=1.1*adult*max(reach/(tan*w/h),top/(2*tan))+adult
        return Perspective((0,top*adult/2,0),0,0,distance,77,w,h)
    distance=radius/math.tan(math.radians(15))
    return Perspective((-left,up,-forward),{"side":0,"threequarter":45,"front":90}[view],
                       0,distance,33,w,h)


def comparison_rows(key):
    species,clip,*_=RIGS[key]
    with (GT/"clip_times.csv").open(newline="") as f:
        rows=[r for r in csv.DictReader(f) if r["main_clip"]==clip and r["blending"]=="false"
              and r["file"].startswith("gt_"+species+"_")]
    bodies=[r for r in rows if "_tick" in r["file"]]
    heads=[r for r in rows if "_head_" in r["file"]]
    chosen=set(np.linspace(0,len(bodies)-1,9).round().astype(int))
    exemplar={"roar":"045","drink":"060","spit":"012"}[key]
    return [r for i,r in enumerate(bodies) if i in chosen or exemplar in r["file"]]+heads


def match_pair(key,animal,row):
    reference=Image.open(GT/row["file"]).convert("RGB")
    w,h=reference.size
    view=row["file"].split("_head_")[-1][:-4] if "_head_" in row["file"] else "body"
    cam=test_camera(key,view,w,h)
    t=float(row["clip_time_s"])
    phase=CAPTURE_SWAY[key][("body","side","threequarter","front").index(view)]
    if phase!=animal.sway_offset:
        animal.pose.cache_clear()
        animal.sway_offset=phase
    color=np.full((h,w,3),(171,199,242),float)
    color[h//2:]=(109,133,72)
    depth=np.full((h,w),-np.inf)
    # The test's grass surface occludes the lowered beak and anything below
    # the feet. With a level camera this depth is constant across each row.
    floor_rows=np.arange(h//2,h)+.5-h*.5
    depth[h//2:]=(cam.pos@cam.eye-cam.pos[1]*cam.focal/floor_rows)[:,None]
    ground_depth=depth.copy()
    animal.draw(color,depth,cam,t)
    return reference,Image.fromarray(color.astype(np.uint8)),depth>ground_depth


def match_sheet(key):
    animal=SceneRig(*RIGS[key])
    rows=comparison_rows(key)
    width,height=Image.open(GT/rows[0]["file"]).size
    sheet=Image.new("RGB",(2*width,62+len(rows)*(height+31)),PAPER)
    draw=ImageDraw.Draw(sheet)
    write(draw,(12,15),f"{RIGS[key][0].replace('_',' ')}   /   game capture",24)
    write(draw,(width+12,15),"Software render   /   same clip clock and camera",24)
    for i,row in enumerate(rows):
        ref,rend,_=match_pair(key,animal,row)
        y=62+i*(height+31)
        sheet.paste(ref,(0,y)); sheet.paste(rend,(width,y))
        write(draw,(12,y+height+5),f"{row['file']}     Clip time {row['clip_time_s']} s",17)
    sheet.save(OUT/f"match-{RIGS[key][0]}.png")


SPRITES = OUT / "sprites"
# Draw each material on a 16-pixel canvas. Coordinates are texels, including margins.
# The three flat grey inks come straight from the approved first dust frame.
ART = {
    "swipe": ("Tail whip air trail", "sweep_3", 4),
}


def draw_sprites():
    SPRITES.mkdir(exist_ok=True, parents=True)
    dust = []
    for i in range(4):
        with Image.open(rig.ASSETS/f"textures/particle/dust_{i}.png") as im:
            dust.append(im.convert("RGBA"))
    tones = sorted({r for _, (r, g, b, a) in dust[0].getcolors() if a})
    dark, mid, light = [(v,v,v,255) for v in tones]

    def frame(name, i, shape, shadows=(), lights=()):
        im = Image.new("RGBA", (16,16))
        pen = ImageDraw.Draw(im)
        for loops, ink in ((shape, mid), (shadows, dark), (lights, light)):
            for points in loops:
                if len(points) < 3:
                    pen.line(points if len(points) > 1 else points*2, fill=ink)
                else:
                    pen.polygon(points, fill=ink)
        im.save(SPRITES/f"{name}_{i}.png")

    # Three flat water-ripple frames reused from the previous drink scene.
    outer = [(5,1),(9,1),(10,2),(12,2),(13,4),(14,5),(14,9),(13,10),(12,12),
             (10,13),(9,14),(6,14),(5,13),(3,13),(2,11),(1,10),(1,6),(2,5),(3,3)]
    inner = [(6,3),(9,3),(11,4),(12,6),(12,9),(10,11),(8,12),(6,12),(4,10),(3,8),(4,5)]
    ring = Image.new("RGBA",(16,16))
    pen = ImageDraw.Draw(ring)
    pen.polygon(outer,fill=mid); pen.polygon(inner,fill=(0,0,0,0))
    pen.line([(1,8),(2,10),(4,12)],fill=dark)
    pen.line([(10,2),(12,3)],fill=light)
    ring.save(SPRITES/"ripple_0.png")
    pen = ImageDraw.Draw(ring)
    for box in [(5,0,8,3),(11,9,15,11),(0,8,2,9),(3,12,5,15)]:
        pen.rectangle(box,fill=(0,0,0,0))
    ring.save(SPRITES/"ripple_1.png")
    frame("ripple",2,[[(2,6),(3,5)],[(9,13),(10,12)],[(13,5)]])

    frame("swipe",0,[[(0,11),(2,8),(4,6),(6,5),(8,4),(12,4),(14,6),(15,9),
                       (12,7),(9,7),(6,8),(3,9)]],
          [[(5,7),(8,6),(10,6),(7,7)]], [[(11,4),(13,5)]])
    frame("swipe",1,[[(0,11),(2,9),(5,7),(7,6),(9,6),(6,8),(3,9)],
                     [(10,5),(12,5),(15,8),(12,7)]],
          [[(4,8),(6,7)]], [[(13,6),(14,7)]])
    frame("swipe",2,[[(1,10),(4,8),(5,8),(2,10)],[(8,6),(10,5)],[(13,6),(14,7)]])
    frame("swipe",3,[[(2,10),(3,9)],[(12,5)]])


@lru_cache(maxsize=None)
def sprite(name, index, tint):
    # Keep the first frame's domain for the complete flipbook so breakup never
    # stretches scattered pieces back into a full-size sprite.
    with Image.open(SPRITES/f"{name}_0.png") as first:
        box = first.getbbox()
    with Image.open(SPRITES/f"{name}_{index}.png") as im:
        tex = np.array(im.crop(box))
    tex[:,:,:3] = tex[:,:,:3].astype(float) * (np.array(tint)/255)
    return tex


def quad(color, depth, cam, center, across, down, tex, opacity=1., uv=(0., 1.), solid=False, triangle=None):
    """Unlit two-sided textured quad. Compare each texel to the animal and the floor."""
    tl = center - (across + down)/2
    if isinstance(cam,Perspective):
        if np.linalg.norm(np.cross(across,down))>1e-12:
            face=skin.Face("",tl,across,down,(0,0,tex.shape[1],tex.shape[0]))
            skin.raster_face(color,depth,cam,face,tex,1.,opacity,layered=True,unlit=True,write_depth=solid)
        return
    xy = cam.project(tl)
    a, b = cam.scale * (np.stack([across, down]) @ cam.axes.T)
    det = a[0]*b[1] - a[1]*b[0]
    if abs(det) < 1e-7:
        return
    pts = xy + np.stack([np.zeros(2), a, b, a+b])
    x0, y0 = np.maximum(0, np.floor(pts.min(0)).astype(int))
    x1, y1 = np.minimum([W, H], np.ceil(pts.max(0)).astype(int)+1)
    if x1 <= x0 or y1 <= y0:
        return
    y, x = np.mgrid[y0:y1, x0:x1]
    dx, dy = x+.5-xy[0], y+.5-xy[1]
    u, v = (dx*b[1]-dy*b[0])/det, (a[0]*dy-a[1]*dx)/det
    z = tl @ cam.eye + u*(across @ cam.eye) + v*(down @ cam.eye)
    zb = depth[y0:y1, x0:x1]
    mask = (u>=0) & (u<1) & (v>=0) & (v<1) & (z>=zb-1e-7)
    if triangle is not None:
        mask &= (u+v <= 1) if triangle == 0 else (u+v < 1)
        if triangle == 1:
            v = 1-v
    row = np.clip((v*tex.shape[0]).astype(int), 0, tex.shape[0]-1)
    col = np.clip(((uv[0] + u*(uv[1]-uv[0]))*tex.shape[1]).astype(int), 0, tex.shape[1]-1)
    rgba = tex[row, col][mask]
    region = color[y0:y1, x0:x1]
    region[mask] += (rgba[:, :3]-region[mask]) * (opacity/255 * rgba[:, 3:])
    if solid:
        zb[mask] = z[mask]


def ground(cam, player, water, far_edge, water_z=-2.55, light_player=False):
    yy, xx = np.mgrid[:H, :W]
    if isinstance(cam,Perspective):
        dx,dy=(xx+.5-cam.origin[0])/cam.focal,(yy+.5-cam.origin[1])/cam.focal
        rays=dx[...,None]*cam.right+dy[...,None]*cam.down-cam.eye
        distance=-cam.pos[1]/np.minimum(rays[:,:,1],-1e-7)
        floor=(rays[:,:,1]<0)&(distance<50)
        gx=cam.pos[0]+distance*rays[:,:,0]
        gz=cam.pos[2]+distance*rays[:,:,2]
        depth=cam.pos@cam.eye-distance
        cx,cz=gx+.5,gz-water_z
        width=np.minimum(.03,distance/cam.focal*.65)
        grid=(np.abs(cx-np.rint(cx))<width)|(np.abs(cz-np.rint(cz))<width)
    else:
        floor,depth,cx,cz,grid=orthographic_floor(cam,yy,xx,far_edge,water_z)
    color = np.empty((H, W, 3), float)
    color[:] = (126, 157, 169)
    color[floor] = (153, 163, 138)
    color[floor & grid] = (138, 151, 129)
    if water:
        tile = (cx>=0) & (cx<1) & (cz>=0) & (cz<1) & floor
        color[tile] = (66, 126, 151)
        color[tile & grid] = (60, 106, 120)
    depth[~floor] = -np.inf
    draw_player(color,depth,cam,player,light_player)
    return color,depth


def orthographic_floor(cam,yy,xx,far_edge,water_z):
    sx, sy = (xx+.5-cam.origin[0])/cam.scale, (yy+.5-cam.origin[1])/cam.scale
    depth = -(sx*cam.right[1] + sy*cam.down[1])/cam.eye[1]
    gx = sx*cam.right[0] + sy*cam.down[0] + depth*cam.eye[0]
    gz = sx*cam.right[2] + sy*cam.down[2] + depth*cam.eye[2]
    # A finite far edge leaves a plain sky above the measuring ground.
    floor = yy >= cam.origin[1] + far_edge*cam.scale
    cx, cz = gx+.5, gz-water_z
    grid = ((np.abs(cx-np.rint(cx)) < .5/(cam.scale*cam.eye[1]) *
             math.hypot(cam.eye[0], cam.eye[1])) |
            (np.abs(cz-np.rint(cz)) < .5/(cam.scale*cam.eye[1]) *
             math.hypot(cam.eye[2], cam.eye[1])))
    return floor,depth,cx,cz,grid


def draw_player(color,depth,cam,player,light_player):
    ink = np.array([[[44, 60, 63, 255]]], dtype=np.uint8)
    # A vertical player cutout facing the camera, in the same coordinates as the model.
    for x, y, w, h in [(0, 1.575, .45, .45), (0, 1.01, .47, .68),
                        (-.30, 1.04, .135, .61), (.30, 1.04, .135, .61),
                        (-.125, .335, .19, .67), (.125, .335, .19, .67)]:
        quad(color, depth, cam, player + x*cam.right + y*UP, w*cam.right, -h*UP, ink, solid=True)
    if light_player:
        body = np.all(color == ink[0,0,:3], axis=2)
        # Erode the union of the six rectangles by two screen pixels. Pad
        # with the edge colour so a close crop does not acquire a false rim.
        pad = np.pad(body,2,mode="edge")
        interior = body.copy()
        for dx,dy in ((0,2),(4,2),(2,0),(2,4)):
            interior &= pad[dy:dy+H,dx:dx+W]
        color[body] = (90,86,80)
        color[interior] = (184,178,166)


@dataclass
class Mark:
    name: str
    tint: tuple
    center: np.ndarray
    across: np.ndarray
    down: np.ndarray
    opacity: float = 1.
    uv: tuple = (0., 1.)
    index: int = 0
    end_width: np.ndarray | None = None


class TailShot:
    def __init__(self, key):
        self.key = key
        self.rig = animal = SceneRig(*RIGS[key])
        self.ticks = range(20, 40)
        self.keys = [20, 24, 28, 32, 35]
        self.player = np.array([1., 0., -5.3])
        # Sample the real path at quarter ticks. Use the contiguous burst around peak speed.
        times = np.arange(201)/80
        path = np.array([animal.emitter(t) for t in times])
        speeds = np.linalg.norm(np.diff(path, axis=0), axis=1)*80
        peak = np.argmax(speeds)
        first = last = peak
        while first > 0 and speeds[first-1] >= .50*speeds[peak]:
            first -= 1
        while last+1 < len(speeds) and speeds[last+1] >= .50*speeds[peak]:
            last += 1
        self.path = path[first:last+2]
        self.times = times[first:last+2]
        _, _, plane_axes = np.linalg.svd(self.path-self.path.mean(0), full_matrices=False)
        self.plane_normal = plane_axes[-1]
        if self.plane_normal[1] < 0:
            self.plane_normal *= -1
        self.peak = (times[peak], speeds[peak])
        distance = np.r_[0., np.cumsum(np.linalg.norm(np.diff(self.path,axis=0),axis=1))]
        # Give each tapered impression its own UV span. Insert vertices at
        # the two joins so that no triangle ever crosses a texture wrap.
        cuts = np.unique(np.r_[distance, distance[-1]/3, 2*distance[-1]/3])
        self.path = np.column_stack([np.interp(cuts,distance,axis) for axis in self.path.T])
        self.times = np.interp(cuts,distance,self.times)
        self.trail_u = 3*cuts/distance[-1]
        tangent = np.gradient(self.path,cuts,axis=0)
        self.widths = np.array([.60*unit(np.cross(self.plane_normal, step)) for step in tangent])
        yaw, pitch = 18, 22
        points = [np.concatenate(list(animal.bounds(i/FPS).values())) for i in self.ticks[::4]]
        points.extend([[self.player, self.player + UP*1.8]])
        self.wide = Camera(yaw, pitch, np.concatenate(points))
        self.close_camera = Camera(-55,44,np.concatenate(points))
        self.field = 8.5

    def camera_at(self, t):
        cam = copy(self.close_camera)
        # A higher three-quarter camera exposes the plane of the sweep.
        tip = self.rig.emitter(t)
        earlier = self.rig.emitter(max(self.times[0], min(t,self.times[-1])-.19))
        center = (tip+earlier)/2
        cam.scale = W/self.field
        cam.origin = np.array([W/2,H/2]) - cam.scale*(cam.axes @ center)
        return cam

    def marks(self, t, cam):
        marks = []
        for j, (start, end) in enumerate(zip(self.times, self.times[1:])):
            age = t-end
            if not -1e-8 <= age < .5:
                continue
            a, b = self.path[j:j+2]
            # The trace goes through the actual tip positions; orient the width
            # in the measured swing plane. Share vertices between each pair of quads.
            edge = b-a
            interval = self.trail_u[j:j+2]
            uv = interval - math.floor(interval.mean())
            marks.append(Mark("swipe", (233,248,247), (a+b)/2, edge, self.widths[j],
                              .86*(1-age/.5), uv, min(3,int(max(0.,age)*4/.5)),
                              self.widths[j+1]))
        return marks

    def frame(self, tick, wide=False, measure=False):
        t = tick/FPS
        cam = self.wide if wide else self.camera_at(t)
        color, depth = ground(cam,self.player,self.key=="drink",-10*cam.eye[1])
        self.rig.draw(color, depth, cam, t)
        before = color.copy() if measure else None
        for m in sorted(self.marks(t,cam), key=lambda m: m.center @ cam.eye):
            tex = sprite(m.name, m.index, m.tint)
            if m.end_width is None:
                quad(color, depth, cam, m.center, m.across, m.down, tex, m.opacity, m.uv)
            else:
                # Two triangles share the exact vertices of the next segment. This
                # prevents daylight seams on the outside edge when the tip turns.
                a, b = m.center-m.across/2, m.center+m.across/2
                tl, bl = a-m.down/2, a+m.down/2
                tr, br = b-m.end_width/2, b+m.end_width/2
                mid = (tr+bl)/2
                quad(color,depth,cam,mid,tr-tl,bl-tl,tex,m.opacity,m.uv,triangle=0)
                quad(color,depth,cam,mid,bl-br,tr-br,tex,m.opacity,m.uv[::-1],triangle=1)
        if measure:
            changed = np.any(color.astype(np.uint8) != before.astype(np.uint8), axis=2)
            x = np.where(changed)[1]
            return (np.ptp(x)+1)/W if x.size else 0.
        return Image.fromarray(color.clip(0,255).astype(np.uint8))


TEXT = {
    "whip": ("Brachiosaurus tail whip", "A thin crescent traces the quickest part of the tail swing and lingers as the tip moves on.",
             ["Wind-up", "Trail starts", "Fast sweep", "After the whip", "Fading"]),
}

def values(s):
    tip = "Outer face of " + s.rig.bone + ", 0.04 block beyond the tip"
    return [
        ("Trigger", "Air trail from a tail-swipe attack clip event", VFX),
        ("Trail", "0.5 s per segment · flat in the swing plane", GUESS),
        ("Event window", f"{s.times[0]:.4f}–{s.times[-1]:.4f} s · contiguous swing above half peak speed ({s.peak[1]:.1f} blocks/s peak). The clip has no event marker.", GUESS),
        ("Trail geometry", tip + " · three tapered impressions along the path · tip sampled every ¼ tick · 0.60-block ribbon envelope (about two terminal tail widths). The width is open in both sources.", GUESS),
        ("Fade", "Pale blue-white · starts at 86% opacity · fades linearly", GUESS),
    ]


def check_plan(key):
    """Fail visibly if a future plan changes a value this dated plate depicts."""
    plan = Path("docs/plan/engineering-backlog.md").read_text(encoding="utf-8")
    art = Path("docs/plan/art-list.md").read_text(encoding="utf-8")
    start = plan.index("#### Scope: Dino VFX")
    vfx = plan[start:plan.index("### F2.4:", start)]
    expected = {
        "roar": ("Roar saliva (D501)", "Roar breath (D502", "a puff every 2 to 4 ticks"),
        "drink": ("Water after a drink (D503)", "about 2.5 s", "small ripple and does not bounce"),
        "spit": ("splash particles and the blob",),
        "whip": ("Air trails on arm and tail swipes, from attack clip events",),
    }
    for phrase in expected[key]:
        if phrase not in vfx:
            raise ValueError(f"Recheck F2.3 for {key}: {phrase}")
    art_row = {"roar":"Roar breath rings and mist", "drink":"Drinking water drips",
               "spit":"Spit projectile blob", "whip":"Air trails"}[key]
    if art_row not in art:
        raise ValueError(f"Recheck the Art list for {art_row}")
    if key == "spit":
        section = plan.split("#### Dilophosaurus spit", 1)[1].split("####", 1)[0]
        for phrase in ("tick 20 of the 40-tick clip", "1.5 blocks per tick", "0.2 × horizontal distance"):
            if phrase not in section:
                raise ValueError(f"Recheck F2.6: {phrase}")


def detail(frame, cam, center, width=224, height=72):
    xy = np.rint(cam.project(center)).astype(int)
    x, y = np.clip(xy-[width//2, height//2], [0,0], [W-width,H-height])
    return frame.crop((x, y, x+width, y+height)).resize((width*4, height*4), Image.Resampling.NEAREST)


def save_loop(frames, path):
    frames[0].save(path, "WEBP", save_all=True, append_images=frames[1:], duration=50,
                   loop=0, lossless=True, method=4, allow_mixed=False)


def uri(path):
    mime = "webp" if path.suffix == ".webp" else "png"
    return f"data:image/{mime};base64," + base64.b64encode(path.read_bytes()).decode("ascii")


def stamp(tick):
    exact = abs(tick-round(tick)) > 1e-6
    return f"{tick/FPS:.3f} s · {tick:.2f} ticks" if exact else f"{tick/FPS:.2f} s · {tick:.0f} ticks"


def build_section(key):
    check_plan(key)
    s = TailShot(key)
    title, desc, stages = TEXT[key]
    wide_tick = 28
    wide = s.frame(wide_tick,wide=True)
    wide_path = OUT/f"{key}-scale.png"
    wide.save(wide_path)
    focus = (s.path[0]+s.rig.emitter(wide_tick/FPS))/2
    detail_path = OUT/f"{key}-detail.png"
    detail(wide,s.wide,focus,height=104).save(detail_path)

    frames = [s.frame(i) for i in s.ticks]
    movie = OUT/f"{key}.webp"
    save_loop(frames,movie)
    slow_image = slow_button = ""
    stills = []
    for j,(tick,stage) in enumerate(zip(s.keys, stages, strict=True)):
        nearest = round(tick)
        frame = frames[nearest-s.ticks.start] if abs(tick-nearest)<1e-8 else s.frame(tick)
        path = OUT/f"{key}-key-{j+1}.png"
        frame.save(path)
        stills.append(f'<button type="button" class="key" aria-label="Show {stage}, {stamp(tick)}">'
                      f'<img src="{uri(path)}" alt="{stage}">'
                      f'<b>{stage}</b><span>{stamp(tick)}</span></button>')
    sample = s.keys[2]
    coverage = s.frame(sample,measure=True)
    if coverage < .2:
        raise ValueError(f"{key} effect occupies only {coverage:.1%} of the close view at {sample}")
    rows = "".join(f"<tr><th scope='row'>{html.escape(k)}</th><td>{html.escape(v)}</td>"
                   f"<td>{html.escape(src)}</td></tr>" for k,v,src in values(s))
    notes = {
        "whip": "The close view looks down into the swing plane. The scale view shows the same tip path from the side.",
    }
    print(f"{key}: {len(frames)} frames, {coverage:.1%} width at {stamp(sample)}",flush=True)
    return f"""
<section class="plate" id="{key}">
  <header><h2>{title}</h2><p>{desc}</p></header>
  <figure class="viewer"><img class="loop" src="{uri(movie)}" width="{W}" height="{H}" alt="{desc}">
    {slow_image}<img class="still" hidden alt=""><figcaption><span><code>{RIGS[key][1]}</code> · {s.field:g} blocks across · 20 fps</span>
    <span>{slow_button}<button type="button" class="play">Freeze on key frame</button></span></figcaption></figure>
  <p class="note">{notes[key]} At {sample/FPS:.3f} s the visible effect spans {coverage:.0%} of the picture width.</p>
  <h3>Key frames</h3><div class="strip">{''.join(stills)}</div>
  <div class="companion"><figure><h3>Scale view</h3><img src="{uri(wide_path)}" alt="Whole animal and 1.8-block player on the block grid">
    <figcaption>{stamp(wide_tick)} · one block per ground square</figcaption></figure>
  <figure><h3>4× detail</h3><img src="{uri(detail_path)}" alt="Fourfold enlargement from the adjacent scale view">
    <figcaption>Same instant and camera angle as the scale view.</figcaption></figure></div>
  <table><caption>Values used</caption><thead><tr><th>Parameter</th><th>Value</th><th>Source</th></tr></thead><tbody>{rows}</tbody></table>
</section>"""


def checker_preview(im, draft):
    # Composite onto a true pixel checker before the final integer enlargement.
    # Reference cells show the entire original atlas tile, including its margins.
    im = im.convert("RGBA")
    canvas = Image.new("RGB",im.size)
    pen = ImageDraw.Draw(canvas)
    step = 4 if draft else max(1,im.width//4)
    for y in range(0,im.height,step):
        for x in range(0,im.width,step):
            grey = 113 if (x//step+y//step)%2 else 137
            pen.rectangle((x,y,x+step-1,y+step-1),fill=(grey,)*3)
    canvas.paste(im,(0,0),im)
    return canvas


def preview_uri(canvas):
    data = io.BytesIO()
    canvas.resize((192,192),Image.Resampling.NEAREST).save(data,"PNG")
    return "data:image/png;base64," + base64.b64encode(data.getvalue()).decode("ascii")


def sprite_gallery():
    rows = []
    current = {**LIQUID_ART,"swipe":ART["swipe"]}
    review = Image.new("RGB",(600,len(current)*154),(240,241,235))
    pen = ImageDraw.Draw(review)
    with zipfile.ZipFile(JAR) as jar:
        for row,(name,(label,reference,count)) in enumerate(current.items()):
            y=row*154
            pen.text((12,y+4),label,fill=(30,40,32),font=sheet_font(16))
            mod_source = reference in ("spitparticles","dust_0")
            if reference=="dust_0":
                raw=(rig.ASSETS/"textures/particle/dust_0.png").read_bytes()
            else:
                raw = SHEET.read_bytes() if mod_source else jar.read(f"assets/minecraft/textures/particle/{reference}.png")
            with Image.open(io.BytesIO(raw)) as im:
                ref = preview_uri(checker_preview(im,False))
                size = im.width
            drafts = []
            for i in range(count):
                with Image.open(SPRITES/f"{name}_{i}.png") as im:
                    preview = checker_preview(im,True)
                data = preview_uri(preview)
                review.paste(preview.resize((112,112),Image.Resampling.NEAREST),(12+148*i,y+30))
                drafts.append(f'<figure><img width="192" height="192" src="{data}" alt="{label}, frame {i+1}">'
                              f'<figcaption><b>Frame {i+1}</b><small>draft sprite for this mock-up, not final art</small></figcaption></figure>')
            rows.append(f'<article class="sprites"><h3>{label}</h3><div class="compare">'
                        f'<figure class="reference"><img width="192" height="192" alt="{reference}" src="{ref}">'
                        f'<figcaption>{"Project Nublar source" if mod_source else "Vanilla reference"}<code>{reference}.png</code>{size} × {size}</figcaption></figure>'
                        f'<div class="sequence">{"".join(drafts)}</div></div></article>')
    review.save(OUT/"sprite-review.png")
    return "".join(rows)


STYLE = """
*{box-sizing:border-box}html{background:#faf9f5;color:#202e28;font:16px/1.5 system-ui,sans-serif}
body{margin:auto;padding:40px clamp(12px,4vw,44px) 64px;max-width:1000px}
h1,h2{font-family:Georgia,serif;font-weight:normal;line-height:1.08;letter-spacing:-.035em}
h1{font-size:clamp(2.5rem,6vw,4.6rem);margin:.12em 0 .2em}h2{font-size:clamp(1.9rem,4vw,3.1rem);margin:0}
h3,caption{font-size:1rem;font-weight:650;margin:1.25rem 0 .55rem;text-align:left}
p{margin:.5em 0 1em}.edition,nav,figcaption,.key span,code,.note,td:last-child{font-size:.84rem}
.edition{color:#486354;letter-spacing:.045em}.intro{max-width:74ch}a{color:#23563e;text-underline-offset:3px}
nav{display:flex;gap:.5em 1.4em;flex-wrap:wrap;margin:1.4em 0 2em}.plate{border-top:2px solid #365543;padding:2rem 0 2.75rem}
figure{margin:0}img{image-rendering:pixelated}.viewer img,.companion img{width:100%;display:block;height:auto}
.viewer img[hidden]{display:none}.viewer figcaption{display:flex;align-items:center;justify-content:space-between;gap:1em}
figcaption{color:#40534a;padding:.45em 0}.viewer{background:#edf0e9}.viewer figcaption{padding:.45em .8em}
button{font:inherit;color:inherit;cursor:pointer}.play,.speed{background:transparent;border:0;color:#23563e;text-decoration:underline;text-underline-offset:.2em}
.strip{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:8px}
.key{padding:0 0 .35em;border:0;border-bottom:2px solid #c7d0c5;background:transparent;text-align:left}
.key img{display:block;width:100%;height:auto;margin-bottom:.35em}.key b,.key span{display:block;line-height:1.35}
.key b{font-size:.88rem}.key span{color:#4a5e52;font-variant-numeric:tabular-nums}.key[aria-pressed=true]{border-color:#234f3b}
button:focus-visible,a:focus-visible{outline:3px solid #88682c;outline-offset:2px}
table{width:100%;border-collapse:collapse;font-size:.87rem;line-height:1.4}caption{margin-top:1.1rem}
th,td{text-align:left;vertical-align:top;padding:.52em .65em;border-bottom:1px solid #d6ddd2}
thead{background:#e9eee5}tbody th{width:22%}td:last-child{color:#4b5a50;width:26%}
.note{color:#4b5a50}.art{border-top:2px solid #365543;padding-top:2rem}.art ul{padding:0;list-style:none}
.companion{display:grid;grid-template-columns:1fr 1fr;gap:12px}.companion figure{min-width:0}
.sprites{border-top:1px solid #bac7bc;padding:0 0 1.4em}.compare{display:flex;flex-wrap:wrap;gap:16px}
.sequence{display:flex;flex:1 1 192px;flex-wrap:wrap;align-content:flex-start;gap:12px}
.compare figure{width:192px;max-width:100%}.compare img{width:192px;max-width:100%;height:auto;display:block}
.compare small,.compare code{display:block;font-size:.77rem}.reference figcaption{color:#52645b}
.placement{margin:1em 0}.placement summary{cursor:pointer;color:#23563e}
.placement img{display:block;width:100%;height:auto;margin:.5em 0}
.pair-labels{display:grid;grid-template-columns:1fr 1fr;text-align:center;background:#edf0e9;padding:.45em 0}
.plan-pose{display:flex;align-items:center;flex-wrap:wrap;gap:1em;margin:1em 0}
.plan-pose img{width:min(240px,100%);height:auto}.plan-pose figcaption{flex:1 1 200px}
@media(max-width:600px){body{padding-top:22px}.strip{grid-template-columns:repeat(3,minmax(0,1fr))}
th,td{padding:.4em .3em}table{font-size:.77rem}td:last-child{font-size:.74rem}.key span{font-size:.75rem}}
"""


SCRIPT = """
for (const section of document.querySelectorAll('.plate')) {
  const loop = section.querySelector('.loop'), still = section.querySelector('.still');
  const play = section.querySelector('.play'), keys = [...section.querySelectorAll('.key')];
  const replay = section.querySelector('.replay'), speed = section.querySelector('.speed');
  function show(index, slow = false) {
    const paused = index >= 0;
    if (paused) {
      still.src = keys[index].querySelector('img').src;
      still.alt = keys[index].getAttribute('aria-label');
    }
    loop.hidden = paused || slow;
    const rings = section.querySelector('.ring-loop');
    if (rings) {
      const ringStill = section.querySelector('.ring-still');
      rings.hidden = paused;
      ringStill.hidden = !paused;
      if (paused) ringStill.src = keys[index].dataset.ring;
    }
    if (replay) {
      replay.hidden = !slow;
      speed.textContent = slow ? 'Return to real time' : speed.dataset.label;
      speed.setAttribute('aria-pressed', String(slow));
      section.querySelector('.timing').textContent = slow ? '⅛ speed · 20 fps' : 'real time · 20 fps';
    }
    still.hidden = !paused;
    play.textContent = paused ? 'Play loop' : 'Freeze on key frame';
    keys.forEach((key,i) => key.setAttribute('aria-pressed', String(i === index)));
  }
  keys.forEach((key,i) => key.addEventListener('click', () => show(i)));
  play.addEventListener('click', () => show(still.hidden ? 2 : -1));
  if (speed) speed.addEventListener('click', () => show(-1, replay.hidden));
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) show(2);
}
"""


def descendants(root):
    names = {root}
    for name in rig.by_name:
        parent = name
        while parent in rig.by_name:
            if parent == root:
                names.add(name)
                break
            parent = rig.by_name[parent].get("parent")
    return names


class Mouth:
    def __init__(self, key):
        self.key = key
        self.animal = SceneRig(*RIGS[key])
        names = set(self.animal.corners)
        self.upper = sorted(n for n in names if n.startswith(("jawUpper","teethUpper","beakUpper")))
        self.lower = sorted(n for n in names if n.startswith(("jawLower","lowerJaw","teethLower","beakLower")))
        self.throats = sorted(n for n in names if n.startswith("throat"))
        assert set(self.upper) <= descendants("head")
        assert set(self.lower) <= descendants("jawLower1")
        if key != "drink":
            assert rig.by_name["jawLower1"]["parent"] == "head2"
        self.high = "beakUpper2" if key == "drink" else "teethUpperFront"
        self.low = "beakLower1" if key == "drink" else "teethLowerFront"
        # Indices follow cube_faces: X, then Y, then Z. Pair two corners across
        # the width so markers lie on the sagittal centreline of the actual edge.
        self.edge_ids = ([0,4], [2,6])
        if key == "drink":
            # The hooked beaks curl past 90 degrees. Resolve the forward-most
            # transverse edge in the head's anatomical frame, not the cube's UV frame.
            forward = unit(self.animal.transform("head",0)[0] @ FORWARD)
            self.edge_ids = []
            for name in (self.high,self.low):
                pts = self.world_corners(name,0)
                index = np.argmax((pts[:4]+pts[4:])/2 @ forward)
                self.edge_ids.append([index,index+4])

    def world_corners(self, name, t):
        r,p = self.animal.transform(name,t)
        return self.animal.corners[name] @ r.T+p

    def pivot(self, name, t):
        r,p = self.animal.transform(name,t)
        return r @ (np.array(rig.by_name[name]["pivot"])*[-1,1,1])+p

    def front(self,t):
        return [self.world_corners(n,t)[indices].mean(0)
                for n,indices in zip((self.high,self.low),self.edge_ids)]

    def ticks(self):
        times = range(math.floor(self.animal.length*FPS)+1)
        if self.key != "drink":
            peak = max(times,key=lambda i:np.linalg.norm(np.subtract(*self.front(i/FPS))))
            if self.key=="spit":
                knots=self.animal.tracks["jawLower1"]["rotation"][0]*FPS
                peak=max([peak,*knots],key=lambda i:np.linalg.norm(np.subtract(*self.front(i/FPS))))
            return [20,peak] if self.key=="spit" else [peak]
        # Same flat water surface as the concept scene (world Y = 0). Require
        # the entire jaw/beak to have cleared it, after a submerged sample.
        heights = [min(self.world_corners(n,i/FPS)[:,1].min() for n in self.upper+self.lower)
                   for i in times]
        return [next(i for i in times if i and heights[i-1]<=0<heights[i])]

    def section_hits(self,names,t,point,normal):
        """Intersect a line with each transformed box, including local cube rotation."""
        hits = []
        for name in names:
            for pts in self.world_corners(name,t).reshape(-1,8,3):
                edges = (pts[[4,2,1]]-pts[0]).T
                if abs(np.linalg.det(edges)) < 1e-12:
                    continue
                origin, direction = np.linalg.solve(edges,np.stack([point-pts[0],normal],axis=1)).T
                lo,hi = -np.inf,np.inf
                for v,d in zip(origin,direction):
                    if abs(d)<1e-10:
                        if v<0 or v>1:
                            lo,hi = 1,0
                            break
                    else:
                        entry,leave = sorted((-v/d,(1-v)/d))
                        lo,hi = max(lo,entry),min(hi,leave)
                if lo<=hi:
                    hits.append((name,lo,hi))
        return hits

    def seam(self,t,site,station=.45,slide=1.5):
        """Three points on the moving lip: inside, crossing, then exterior."""
        if site.startswith("Front"):
            if site.endswith("+"):
                station=.72+.23*station
            elif site.endswith("-"):
                station=.05+.23*station
            c=self.world_corners("beakLower1",t)
            # The hooked upper beak covers the anatomical tip. Find its actual
            # intersection with the front-facing surface of the lower beak.
            a=c[3]+station*(c[7]-c[3])
            b=c[2]+station*(c[6]-c[2])
            edge=b-a
            hits=self.section_hits(self.upper,t,a,edge)
            u=max((hi for _,lo,hi in hits if lo<1 and hi>=0),default=0.)
            rim=a+np.clip(u,0,1)*edge
            run=unit(edge)
            outward=unit(np.cross(c[7]-c[3],edge))
            if outward@FORWARD<0: outward=-outward
            return rim-.7*PIXEL*run, rim+.002*outward, rim+slide*PIXEL*run+.003*outward
        near=site.endswith("+")
        # Measure backwards from the actual lower beak on the posed hinge-to-tip
        # segment. Intersect the selected station with the upper side of the lip.
        if site.startswith("Tip"):
            fraction=.105+.08*station
        elif site.startswith("Mid"):
            fraction=.205+.045*station
        else:
            fraction=.28+.095*station
        hinge=self.pivot("jawLower1",t)
        tip=self.front(t)[1]
        axis=tip-hinge
        k=4 if near else 0
        for bone in ("jawLower4","jawLower3"):
            c=self.world_corners(bone,t)
            a,b=c[k+2],c[k+3]
            u=((tip-fraction*axis-a)@axis)/((b-a)@axis)
            if 0<=u<=1:
                break
        else:
            raise ValueError("No lower-lip edge at the requested forward station")
        side=unit(c[4]-c[0])*(1 if near else -1)
        up=unit(c[2]-c[0])
        rim=a+u*(b-a)
        return rim-side*1.4*PIXEL+up*.008, rim+side*.003+up*.006, rim+side*.004-up*slide*PIXEL

    def seam_points(self,t):
        return {name:self.seam(t,name)[1] for name in ("Front+","Front-","Tip+","Tip-","Mid+","Lip+","Lip-")}

    def measure(self,tick):
        t = tick/FPS
        upper,lower = self.front(t)
        hinge = self.pivot("jawLower1",t)
        opening = (upper+lower)/2
        axis = unit(opening-hinge)
        normal = unit(np.cross(self.animal.transform("head",t)[0][:,0],axis))
        station = hinge+.30*(opening-hinge)
        # At the rear station the skull itself can form the roof; the jawUpper
        # boxes need not extend all the way back to the hinge.
        roof_names = self.upper + ["head"] + [n for n in self.animal.corners if n.startswith("snout")]
        if "forehead" in self.animal.corners:
            roof_names.append("forehead")
        floor_names = self.lower + [n for n in self.throats if n in descendants("jawLower1")]
        roof = min(self.section_hits(roof_names,t,station,normal),key=lambda hit:hit[1])
        floor = max(self.section_hits(floor_names,t,station,normal),key=lambda hit:hit[2])
        offset = (roof[1]+floor[2])/2
        throat = station+offset*normal
        points = dict(H=hinge,U=upper,L=lower,T=throat,O=opening)
        if self.key=="roar":
            points["X"] = self.pivot("jawLower3",t)
        if self.key=="drink":
            points.update(self.seam_points(t))
        angle = math.degrees(math.acos(np.clip(unit(upper-hinge) @ unit(lower-hinge),-1,1)))
        if roof[1]<=floor[2] or any(lo<0<hi for _,lo,hi in
                                     self.section_hits(self.animal.corners,t,throat,normal)):
            raise ValueError(f"No free throat centre for {self.key} at tick {tick}")
        return dict(tick=tick,pts=points,axis=axis,normal=normal,gape=np.linalg.norm(upper-lower),
                    angle=angle,pitch=math.degrees(math.asin(axis[1])),roof=roof,floor=floor,
                    clearance=roof[1]-floor[2],offset=offset)


PW, PH = 780, 424
PAPER, INK, MUTED = "#f8f8f3", "#172e30", "#425a5d"
ROOF, FLOOR, THROAT, WATER = "#157fb4", "#e98126", "#aa55bf", "#069a99"
POINT_COLORS = dict(H="#f5edd5", U=ROOF, L=FLOOR, O="#ffda45", T="#66e7b0", X="#f14940")
EDGES = [(i,i^bit) for i in range(8) for bit in (1,2,4) if i<(i^bit)]
POINT_LABELS = dict(H="hinge",U="upper front",L="lower front",T="throat",O="opening",X="old emitter, wrong")


@lru_cache(maxsize=None)
def sheet_font(size):
    return ImageFont.load_default(size=size)


def write(draw,xy,text,size=16,fill=INK):
    draw.text(xy,text,font=sheet_font(size),fill=fill,anchor="lt")


def world_euler(matrix):
    # Nearest proper rotation removes scale and inherited shear before ZYX decomposition.
    u,_,vh=np.linalg.svd(matrix[:3,:3])
    r=u@vh
    return np.degrees([math.atan2(r[2,1],r[2,2]),math.asin(np.clip(-r[2,0],-1,1)),
                       math.atan2(r[1,0],r[0,0])])


def fidelity(key):
    species,clip,*_=RIGS[key]
    new=SceneRig(*RIGS[key])
    old=SceneRig(*RIGS[key],previous=True)
    ticks=np.rint(np.linspace(0,math.floor(new.length*FPS),6)).astype(int)
    bounds=np.concatenate([pts for animal in (old,new) for i in ticks for pts in animal.bounds(i/FPS).values()])
    cam=Camera(0,0,bounds)
    sheet=Image.new("RGB",(2*W,90+6*(H+34)),PAPER)
    pen=ImageDraw.Draw(sheet)
    write(pen,(18,12),f"{species.replace('_',' ')}   /   {clip}   /   true side",30)
    for col,animal in enumerate((old,new)):
        write(pen,(col*W+18,57),"Previous renderer" if col==0 else "Registered layers · GeckoLib 5.5.6 clip",19)
        for row,i in enumerate(ticks):
            base=np.full((H,W,3),(204,216,210),float)
            depth=np.full((H,W),-np.inf)
            animal.draw(base,depth,cam,i/FPS)
            y=90+row*(H+34)
            sheet.paste(Image.fromarray(base.astype(np.uint8)),(col*W,y))
            write(pen,(col*W+18,y+H+5),f"Tick {i}   ·   {i/FPS:.2f} s",17)
    sheet.save(OUT/f"fidelity-{species}.png")
    rows=[]
    if key=="roar":
        for i in (20,40,60):
            for name in ("head","jawLower1","neck1"):
                pair=[world_euler(animal.pose(i/FPS)[name]) for animal in (old,new)]
                rows.append((i,name,*[", ".join(f"{a:.2f}" for a in v) for v in pair]))
                print(*rows[-1],flush=True)
    return rows


def coord(v):
    return "  ".join(f"{0 if abs(x)<.0005 else x:+.3f}" for x in v)


def outline_groups(m, d):
    upper = sorted(set(m.upper+[d["roof"][0]]))
    return [(m.throats,THROAT),(upper,ROOF),(m.lower,FLOOR)]


def place_labels(draw, projections):
    """Combine coincident drip landmarks. Route short leaders to free label space."""
    groups = []
    for name,pos in projections.items():
        for anchor,names in groups:
            if (name.startswith("D") and np.linalg.norm(pos-anchor)<8):
                names.append(name)
                break
        else:
            groups.append((pos,[name]))
    occupied = []
    labels = []
    for pos,names in groups:
        name = names[0]
        label = POINT_LABELS.get(name,name)
        if len(names)>1:
            label += " / "+"/".join(names[1:])
        w,h = math.ceil(sheet_font(15).getlength(label))+12,22
        candidates = []
        for radius in (21,40,62,90,122):
            for dx,dy in ((1,-1),(1,1),(-1,-1),(-1,1),(1,0),(-1,0),(0,-1),(0,1)):
                x = int(np.clip(pos[0]+dx*radius - (w if dx<0 else w/2 if dx==0 else 0),3,PW-w-3))
                y = int(np.clip(pos[1]+dy*radius - (h if dy<0 else h/2 if dy==0 else 0),4,PH-h-4))
                rect = (x,y,x+w,y+h)
                overlap = sum(max(0,min(x+w,r)-max(x,l)+3)*max(0,min(y+h,b)-max(y,a)+3)
                              for l,a,r,b in occupied)
                hides = sum(x-7<=p[0]<=x+w+7 and y-7<=p[1]<=y+h+7 for p in projections.values())
                end = np.clip(pos,[x,y],[x+w,y+h])
                candidates.append((overlap*10+hides*10000+np.linalg.norm(pos-end),rect,tuple(end)))
        _,rect,end = min(candidates)
        occupied.append(rect)
        labels.append((pos,end,rect,name,label))
    for pos,end,rect,name,label in labels:
        draw.line([tuple(pos),end],fill="#243d40",width=2)
        draw.line([tuple(pos),end],fill="#e5f0ea",width=1)
    for _,_,rect,name,label in labels:
        x,y,_,_ = rect
        draw.rounded_rectangle(rect,3,fill="#fcfcf6",outline="#536768")
        write(draw,(x+6,y+4),label,15,"#a02624" if name=="X" else INK)


def dot(draw, xy, color, radius):
    x,y = xy
    draw.ellipse((x-radius,y-radius,x+radius,y+radius),fill=color,outline="#12272a",width=1)


def placement_view(m, d, oblique):
    t = d["tick"]/FPS
    axis,norm,points = d["axis"],d["normal"],d["pts"]
    side = unit(np.cross(axis,norm))
    cam = Camera.__new__(Camera)
    cam.eye = unit(.80*axis+.60*side) if oblique else side
    cam.right = unit(np.cross(-cam.eye,UP))
    cam.axes = np.stack((cam.right,-np.cross(cam.right,-cam.eye)))
    arrow_end = points["T"]+axis
    bounds = m.animal.bounds(t)
    focus = np.concatenate([bounds[n] for n in m.upper+m.lower+["head"]] +
                           [np.array([*points.values(),arrow_end])])
    xy = focus @ cam.axes.T
    cam.scale = min((PW-106)/np.ptp(xy[:,0]),(PH-76)/np.ptp(xy[:,1]))
    cam.origin = np.array([PW/2,PH/2]) - cam.scale*(xy.max(0)+xy.min(0))/2
    color = np.full((PH,PW,3),[216,226,222],dtype=float)
    depth = np.full((PH,PW),-np.inf)
    m.animal.draw(color,depth,cam,t)
    img = Image.fromarray(color.astype(np.uint8))
    draw = ImageDraw.Draw(img)
    for group,ink in outline_groups(m,d):
        for name in group:
            for cube in cam.project(bounds[name]).reshape(-1,8,2):
                for a,b in EDGES:
                    draw.line([tuple(cube[a]),tuple(cube[b])],fill=ink,width=1)
    start,end = cam.project(np.array([points["T"],arrow_end]))
    direction = unit(end-start)
    perp = np.array([-direction[1],direction[0]])
    head = [tuple(end),tuple(end-15*direction+6*perp),tuple(end-15*direction-6*perp)]
    draw.line([tuple(start),tuple(end)],fill=INK,width=5)
    draw.line([tuple(start),tuple(end)],fill="#fffafa",width=2)
    draw.polygon(head,fill="#fffafa",outline=INK)
    projected = {n:cam.project(p) for n,p in points.items()}
    place_labels(draw,projected)
    for name,(x,y) in projected.items():
        c = POINT_COLORS.get(name,WATER)
        if name in ("H","U","L","X"):
            for w,col in [(4,INK),(2,c)]:
                for delta in (-1,1) if name=="X" else (0,1):
                    if name=="X":
                        line = [(x-6,y-6*delta),(x+6,y+6*delta)]
                    else:
                        line = [(x-6*delta,y-6*(1-delta)),(x+6*delta,y+6*(1-delta))]
                    draw.line(line,fill=col,width=w)
        else:
            dot(draw,(x,y),c,5 if name in ("T","O") else 3)
    return img


def station_detail(m,d):
    """Physical midsagittal slice, useful where the opaque cheek covers the gap."""
    w,h = 430,112
    img = Image.new("RGB",(w,h),"#e4ebe6")
    draw = ImageDraw.Draw(img)
    t = d["tick"]/FPS
    axis,normal = d["axis"],d["normal"]
    side = unit(np.cross(axis,normal))
    center = d["pts"]["T"]
    scale = h/max(.066, d["clearance"]*2.2)
    projection = np.stack((axis,-normal))
    origin = np.array([w/2,h/2])
    for group,ink in outline_groups(m,d):
        for name in group:
            for cube in (m.world_corners(name,t)-center).reshape(-1,8,3):
                dist = cube @ side
                section = []
                for a,b in EDGES:
                    if dist[a]*dist[b]<0:
                        point = cube[a]+(cube[b]-cube[a])*dist[a]/(dist[a]-dist[b])
                        section.append(tuple(origin+scale*(projection @ point)))
                if len(section)>2:
                    hull = skin.convex_hull(section)
                    draw.line(hull+[hull[0]],fill=ink,width=2)
    half = scale*d["clearance"]/2
    x,y = origin
    axis_y = round(y+scale*d["offset"])
    for left in range(0,w,12):
        draw.line([(left,axis_y),(left+5,axis_y)],fill="#768686",width=1)
    draw.line([(x,y-half),(x,y+half)],fill=INK,width=1)
    for height,col in [(y-half,ROOF),(y+half,FLOOR)]:
        draw.line([(x-7,height),(x+7,height)],fill=col,width=3)
    dot(draw,origin,POINT_COLORS["T"],4)
    return img


def placement_sheet(key):
    m = Mouth(key)
    data = [m.measure(i) for i in m.ticks()]
    extra = 210 if key=="drink" else 0
    row_height = 704
    sheet = Image.new("RGB",(1600,105+row_height*len(data)+extra+48),PAPER)
    pen = ImageDraw.Draw(sheet)
    title = {"roar":"Tyrannosaurus rex","spit":"Dilophosaurus","drink":"Triceratops"}[key]
    write(pen,(20,16),title+"  /  mouth placement",32)
    write(pen,(20,64),"Upper jaw / roof",17,ROOF)
    write(pen,(192,64),"Lower jaw / floor",17,"#ab550b")
    write(pen,(373,64),"Throat cubes",17,"#873597")
    write(pen,(520,64),"T  throat point     O  opening midpoint     Arrow  1.000 block along the hinge-to-opening axis",17)
    for j,d in enumerate(data):
        y = 105+j*row_height
        pts = d["pts"]
        hinge = pts["H"]
        timing = ("first clear of water" if key=="drink" else
                  "planned release" if key=="spit" and j==0 else "maximum gape")
        pen.rectangle((0,y,1600,y+36),fill=INK)
        write(pen,(20,y+9),f"{key}   /   {timing}   /   tick {d['tick']}   /   {d['tick']/FPS:.2f} s",18,"white")
        write(pen,(827,y+9),f"Gape  {d['gape']:.4f} blocks     Hinge angle  {d['angle']:.2f}°     Axis elevation  {d['pitch']:+.2f}°",17,"white")
        for k,label in enumerate(("True side · posed head","Three-quarter front · looking into the mouth")):
            x = 14+792*k
            write(pen,(x,y+46),label,17)
            sheet.paste(placement_view(m,d,bool(k)),(x,y+68))
        bottom = y+PH+82
        write(pen,(20,bottom),"Landmark offsets from hinge  ·  X / Y / Z in blocks",18)
        for col,names in enumerate((("H","U","L"),("T","O","X"))):
            for idx,n in enumerate(names):
                if n in pts:
                    line = f"{n}  {POINT_LABELS[n]}    {coord(pts[n]-hinge)}"
                    write(pen,(20+465*col,bottom+29+idx*25),line,16)
        write(pen,(20,bottom+109),"Hinge in scene   "+coord(hinge)+"      Axis unit vector   "+coord(d["axis"]),16)
        write(pen,(1136,bottom),"Throat section · dashed line is the mouth axis",17)
        sheet.paste(station_detail(m,d),(1136,bottom+24))
        write(pen,(1136,bottom+142),f"{d['roof'][0]} to {d['floor'][0]}   /   {d['clearance']:.4f} blocks",14)
        write(pen,(20,bottom+141),f"T is centred at 30% axial depth. The straight-axis sample is {coord(.30*(pts['O']-hinge))}. Centring shifts it {abs(d['offset']):.4f} blocks toward the floor.",15)
        if key=="roar":
            note = "U/L use the opposing front tooth edges. X is the requested jawLower3 pivot; the former renderer added a tip offset. H uses jawLower1 (head2 pivots 0.076 blocks away)."
        elif key=="spit":
            note = ("Both front tooth plates cross the arrow at release. Their centre-ray texels are transparent; the 0.0443-block edge spacing does not measure a clear bore."
                    if j==0 else "At peak gape the one-block centre ray clears the model. Both poses use the same front tooth edges.")
        else:
            note = "The upper beak covers L and O. Water crosses the exposed beak overlap and both top lip edges within the front 40% of the hinge-to-tip length."
        write(pen,(20,bottom+168),note,15)
        if key=="drink":
            y2 = y+row_height
            write(pen,(20,y2),"Mouth seam   /   crossing stations on the front and both sides",19)
            for index,n in enumerate(m.seam_points(d["tick"]/FPS)):
                x=20 if index<3 else 817
                row=index if index<3 else index-3
                write(pen,(x,y2+35+row*28),f"{n}    scene {coord(pts[n])}     hinge-relative {coord(pts[n]-hinge)}",15)
            prior,now = (min(m.world_corners(n,i/FPS)[:,1].min() for n in m.upper+m.lower)
                         for i in (d["tick"]-1,d["tick"]))
            write(pen,(20,y2+159),f"Water surface Y = 0. Lowest jaw/beak corner at tick {d['tick']-1}: {prior:+.4f} blocks. At tick {d['tick']}: {now:+.4f}. All corners have cleared the surface.",16)
            write(pen,(20,y2+183),"U and L use the forward-most transverse edge of each beak tip in head space. The front crossing is the upper beak outline on the lower beak face.",15)
        print(key,d["tick"],"gape",d["gape"],"angle",d["angle"],"pitch",d["pitch"],
              "throat",coord(pts["T"]-hinge),"opening",coord(pts["O"]-hinge),flush=True)
    write(pen,(20,sheet.height-31),"Scene coordinates use the renderer's mirrored Bedrock X, upward Y and rest-forward -Z. Outlines and landmarks are shown through the textured skin.",15,MUTED)
    return sheet


def placement_main():
    original = skin.W,skin.H
    try:
        skin.W,skin.H = PW,PH
        OUT.mkdir(parents=True,exist_ok=True)
        for key in ("roar","spit","drink"):
            placement_sheet(key).save(OUT/f"placement-{RIGS[key][0]}.png")
    finally:
        skin.W,skin.H = original


PIXEL = 1/32
SHEET = OUT/"ref/spitparticles.png"
WATER_Z = -3.
SPIT_RGB = (41,42,44)
WATER_RGB = (160,198,246)
SALIVA_RGB = (235,239,222)
WATER_REF = "reference footage: Prehistoric Planet (Tarbosaurus drinking); Jurassic World Evolution 3 (T. rex drinking)"
VENOM_REF = "reference footage: Jurassic Park (1993); ARK: Survival Ascended; slow-motion spitting cobra"
LIQUID_ART = {
    "fleck": ("Liquid fleck", "drip_fall", 1),
    "thread": ("Liquid thread", "drip_fall", 1),
    "ripple": ("Water ripple", "sonic_boom_11", 3),
    "glob": ("Venom glob", "spitparticles", 1),
    "residue": ("Face residue", "spitparticles", 1),
    "blot": ("Impact droplet", "spitparticles", 1),
    **{f"mist{i}":(f"Breath puff {i+1}","dust_0",4) for i in range(4)},
    **{f"ring{i}":(f"Broken air ring {i+1}","dust_0",4) for i in range(3)},
}


def liquid_sprites():
    """Keep a 16×16 atlas cell; size the painted liquid in world texels."""
    def save(name, i, art):
        im = Image.new("RGBA",(16,16))
        im.paste(art,((16-art.width)//2,(16-art.height)//2))
        im.save(SPRITES/f"{name}_{i}.png")
    save("fleck",0,Image.new("RGBA",(1,1),(255,255,255,255)))
    line = Image.new("RGBA",(1,8),(251,251,251,255))
    line.putpixel((0,0),(235,235,235,195))
    line.putpixel((0,7),(245,245,245,218))
    save("thread",0,line)
    with Image.open(SHEET) as original:
        sheet = original.convert("RGBA")
    blot=sheet.crop((0,0,16,16)).getchannel("A")
    blot=blot.crop(blot.point(lambda x:255 if x>=70 else 0).getbbox()).resize((8,8),Image.Resampling.NEAREST)
    drop=Image.new("RGBA",(8,8),(135,135,135,255))
    drop.putalpha(blot.point(lambda a:0 if a<70 else (208 if a<150 else 255)))
    save("blot",0,drop)
    yy,xx=np.mgrid[:16,:16]
    for age in range(4):
        with Image.open(rig.ASSETS/f"textures/particle/dust_{age}.png") as dust:
            mask=np.asarray(dust.convert("RGBA"))[:,:,3]>0
        for shape in range(4):
            # Sample the house silhouette and its real breakup frames. Changing
            # the sampling coordinates creates four asymmetric banks of mist.
            sx=np.rint(7.5+(xx-7.5)*.84+(1+shape*.2)*np.sin(yy*.48+shape)).astype(int)
            sy=np.rint(7.5+(yy-7.5)*.84+1.55*np.cos(xx*(.32+.05*shape)+shape*2)).astype(int)
            live=mask[sy.clip(0,15),sx.clip(0,15)]
            pad=np.pad(live,1)
            neighbours=sum(pad[i:i+16,j:j+16].astype(int) for i in range(3) for j in range(3))
            puff=np.full((16,16,4),245,np.uint8)
            puff[:,:,3]=np.where(live,45+neighbours*22,np.where(neighbours>=2,neighbours*7,0))
            save(f"mist{shape}",age,Image.fromarray(puff))
    # Trace radial profiles of the approved dust outline. Keep only broken
    # bands of that contour and erode them into progressively shorter arcs.
    with Image.open(rig.ASSETS/"textures/particle/dust_0.png") as im:
        y,x=np.where(np.asarray(im.convert("RGBA"))[:,:,3]>0)
    dust_angles=np.arctan2(y-y.mean(),x-x.mean())
    dust_radius=np.hypot(x-x.mean(),y-y.mean())
    theta=np.arctan2(yy-7.5,xx-7.5)
    radius=np.hypot(xx-7.5,yy-7.5)
    for shape in range(3):
        for age in range(4):
            angle=theta+.87*shape+.12*age
            rim=np.zeros(theta.shape)
            for a,r in zip(dust_angles,dust_radius):
                rim=np.maximum(rim,r*np.maximum(0,np.cos(angle-a))**18)
            rim=4.5+2.0*rim/dust_radius.max()+.55*np.sin(3*angle+age*.45)
            thickness=.85+.38*np.cos(2*angle+shape)-.1*age
            amplitude=np.clip(1-abs(radius-rim)/(thickness+.4),0,1)
            for cut in (-2.+.5*shape,.75+.32*shape,*([2.7] if shape!=1 or age>0 else [])):
                amplitude[abs(np.angle(np.exp(1j*(angle-cut))))<.19+.105*age]=0
            rgba=np.full((16,16,4),241,np.uint8)
            rgba[:,:,3]=np.rint(amplitude*(240-age*33)).astype(np.uint8)
            save(f"ring{shape}",age,Image.fromarray(rgba))
    for name,box,size in [("glob",(0,16,16,32),(5,4)),("residue",(0,16,16,32),(8,7))]:
        alpha = sheet.crop(box).getchannel("A")
        alpha = alpha.crop(alpha.point(lambda x: 255 if x>=70 else 0).getbbox())
        a = np.array(alpha.resize(size,Image.Resampling.NEAREST))
        if name=="glob":
            core=sheet.crop((16,0,32,16)).getchannel("A")
            core=core.crop(core.point(lambda x:255 if x>100 else 0).getbbox())
            a[1:3,2:5]=np.maximum(a[1:3,2:5],np.array(core.resize((3,2),Image.Resampling.NEAREST)))
        # Preserve the sampled silhouette, cut the diffuse fringe and keep a few
        # dark-grey glints in the thick black liquid.
        tex = np.zeros((*a.shape,4),dtype=np.uint8)
        tex[:,:,:3] = np.where(a[:,:,None]>190,115,96)
        tex[:,:,3] = np.where(a<63,0,np.where(a<145,185,255))
        ys,xs = np.where(a>175)
        for index in np.argsort(xs-ys)[-2:]:
            tex[ys[index],xs[index],:3] = 245
        save(name,0,Image.fromarray(tex))


@lru_cache(maxsize=None)
def liquid_tex(name,index,tint):
    with Image.open(SPRITES/f"{name}_{index}.png") as im:
        if name!="ripple" and not name.startswith(("mist","ring")):
            im = im.crop(im.getbbox())
        tex = np.array(im)
    tex[:,:,:3] = tex[:,:,:3].astype(float)*(np.array(tint)/255)
    return tex


def narrow_cone(rng,axis,half_angle):
    right = unit(np.cross(axis,UP))
    turn = rng.uniform(0,2*math.pi)
    c = rng.uniform(math.cos(math.radians(half_angle)),1)
    return c*axis+math.sqrt(1-c*c)*(math.cos(turn)*right+math.sin(turn)*np.cross(right,axis))


@dataclass
class Piece:
    born: float
    pos: np.ndarray
    vel: np.ndarray
    gravity: float
    lifetime: float
    pixels: int
    opacity: float
    kind: str
    site: str = ""
    drag: float = 1.

    def tick_state(self,age):
        # Advance by the tick velocity, then apply per-tick drag and gravity.
        # Fractional study frames interpolate between consecutive tick positions.
        ticks=age*FPS
        n=math.floor(ticks)
        decay=self.drag**n
        series=(1-decay)/(1-self.drag)
        terminal=-UP*self.gravity/(FPS**2*(1-self.drag))
        relative=self.vel/FPS-terminal
        velocity=terminal+relative*decay
        position=self.pos+n*terminal+relative*series+(ticks-n)*velocity
        return position,velocity*FPS

    def position(self,age):
        if self.drag!=1.:
            return self.tick_state(age)[0]
        return self.pos+self.vel*age-UP*(self.gravity*.5*age**2)


def liquid_line(cam, a, b, width, color, alpha, name="thread"):
    direction = b-a
    cross = np.cross(direction, cam.eye)
    across = unit(cross) if np.linalg.norm(cross)>1e-10 else cam.right
    return Mark(name,color,(a+b)/2,width*across,direction,alpha)


class MouthShot:
    def __init__(self,key):
        self.key = key
        self.mouth = Mouth(key)
        self.rig = self.mouth.animal
        self.rng = np.random.default_rng({"roar":399,"drink":63,"spit":7}[key])
        self.pieces = []
        self.ripples = []
        if key=="roar":
            self.roar_setup()
        elif key=="drink":
            self.drink_setup()
        else:
            self.spit_setup()
        self.ticks=range(math.ceil(self.rig.length*FPS)+1)
        samples = [np.concatenate(list(self.rig.bounds(i/FPS).values())) for i in self.ticks[::5]]
        samples.append(np.array([self.player,self.player+1.8*UP]))
        self.wide = Perspective.fit(np.concatenate(samples),22,9)
        if key=="spit":
            pts=[self.source,self.impact,self.player+UP*1.85]
            for tick in self.ticks:
                pts.extend(self.mouth.front(min(tick/FPS,self.rig.length)))
            for drop in self.pieces:
                if drop.kind=="impact":
                    for age in np.arange(0,drop.lifetime,.0125):
                        point=drop.position(age)
                        if point[1]>=0:
                            pts.append(point)
            self.close=Perspective.fit(pts,49,4,28,.76)
        else:
            pts=[]
            for tick in self.ticks[::2]:
                t=min(tick/FPS,self.rig.length)
                u,l=self.mouth.front(t)
                pts.extend((u+.18*UP,l-.12*UP))
                if key=="roar":
                    opening,axis=self.mouth_pose(t)
                    if np.linalg.norm(u-l)>.55:
                        pts.extend((opening+1.9*axis+.65*UP,opening+1.9*axis-.42*UP))
                elif self.start<=tick<=self.start+50:
                    pts.extend((l*[1,0,1],self.mouth.seam(t,"Lip+",.80)[0]))
            self.close=Perspective.fit(pts,112 if key=="roar" else 24,7,31,.83)

    def mouth_pose(self,t):
        upper,lower = self.mouth.front(t)
        opening = (upper+lower)/2
        return opening,unit(opening-self.mouth.pivot("jawLower1",t))

    def tooth_texel(self,bone,fraction,upper):
        # The rectangular tooth cards have transparent borders. Find a painted
        # texel near the chosen longitudinal station, on the inner tooth face.
        faces=[f for f in self.rig.faces[bone] if abs(f[1][2])>0 and abs(f[2][1])>0]
        tl,right,down,(x,y,w,h)=min(faces,key=lambda f:abs(f[0][0]))
        ts=self.rig.ts
        rows,cols=np.mgrid[:max(1,round(abs(h)*ts)),:max(1,round(abs(w)*ts))]
        u=(cols+.5)/cols.shape[1]
        v=(rows+.5)/rows.shape[0]
        tex=self.rig.texture[((y+v*h)*ts).astype(int),((x+u*w)*ts).astype(int)]
        z_fraction=u if right[2]>0 else 1-u
        score=3*abs(z_fraction-fraction)+(1-v if upper else v)
        score[tex[:,:,3]==0]=np.inf
        at=np.unravel_index(np.argmin(score),score.shape)
        assert np.isfinite(score[at])
        return tl+u[at]*right+v[at]*down

    def tooth_pair(self,i,t):
        ends=[]
        for bone,local in self.teeth[i]:
            r,p=self.rig.transform(bone,t)
            ends.append(r@local+p)
        return ends

    def roar_setup(self):
        m,rng = self.mouth,self.rng
        self.ticks=range(math.ceil(m.animal.length*FPS))
        self.player=np.array([3.5,0.,-5.7])
        fronts=np.array([m.front(i/FPS) for i in self.ticks])
        gapes=np.linalg.norm(fronts[:,1]-fronts[:,0],axis=1)
        self.wet_events=[]
        for i in self.ticks[1:]:
            speed=np.linalg.norm(fronts[i]-fronts[i-1],axis=1)*FPS
            opening=max(0.,gapes[i]-gapes[i-1])*FPS
            energy=.65*speed.mean()+.90*opening
            chance=np.clip((energy-.35)*.34,0,.76)*rng.uniform(.45,1.)
            if gapes[i]<.32 or rng.random()>=chance:
                continue
            for _ in range(1+int(rng.random()<(.08+chance*.60))):
                t=(i+rng.random()*.85)/FPS
                bone="teeth"+rng.choice(["Upper","Lower"])+rng.choice(["Left","Right"])+str(rng.integers(2,4))
                local=self.tooth_texel(bone,rng.uniform(.04,.96),"Upper" in bone)
                # Exposed painted flesh on the mouth floor or its inner lip.
                # The Rex model has no separately named tongue.
                if rng.random()<.5:
                    for _ in range(8):
                        lip=rng.choice(["jawLower2","jawLower3"])
                        tl,r,d,uv=next(f for f in self.rig.faces[lip] if np.cross(f[2],f[1])[1]>0)
                        u=rng.choice([.09,.91,.45,.55])
                        v=rng.uniform(.15,.85)
                        q=tl+u*r+v*d
                        rot,off=self.rig.transform(lip,t)
                        normal=unit(rot@UP)
                        point=rot@q+off+.001*normal
                        if not any(lo<0<hi for _,lo,hi in m.section_hits(m.lower,t,point,normal)):
                            bone,local=lip,q
                            break
                def attached(at):
                    r,p=self.rig.transform(bone,at)
                    return r@local+p
                pos=attached(t)
                vel=(attached(t+.001)-attached(t-.001))/.002
                axis=self.mouth_pose(t)[1]
                vel+=narrow_cone(rng,axis,60)*rng.uniform(2.,5.)
                self.pieces.append(Piece(t,pos,vel,20,rng.uniform(.3,.6),int(rng.choice([1,1,1,1,2,2,3])),
                                         rng.uniform(.60,.75),"saliva",bone))
                self.wet_events.append(i)
        self.teeth=[]
        for side,station in [("Left",.53),("Right",.32),("Right",.69)]:
            pair=[]
            for jaw in ("Upper","Lower"):
                bone=f"teeth{jaw}{side}2"
                pair.append((bone,self.tooth_texel(bone,station,jaw=="Upper")))
            self.teeth.append(pair)
        self.snaps=[]
        self.stretch=int(np.flatnonzero(gapes>=.93*gapes.max())[0])
        for j,hold in enumerate((8,12,16)):
            i=self.stretch+hold
            self.snaps.append(i)
            ends=self.tooth_pair(j,i/FPS)
            prior=self.tooth_pair(j,(i-.1)/FPS)
            for end in ([0,1] if j==1 else [j//2]):
                vel=(ends[end]-prior[end])*FPS/.1
                vel+=narrow_cone(rng,self.mouth_pose(i/FPS)[1],60)*rng.uniform(2.,5.)
                self.pieces.append(Piece(i/FPS,ends[end],vel,20,.32,1,.66,"snap"))
        peak=int(np.argmax(gapes))
        t=peak/FPS
        forward=unit(self.rig.transform("head",t)[0]@FORWARD)
        snout=[edge for name in self.rig.corners if name.startswith(("snout","jawUpper"))
               for cube in m.world_corners(name,t).reshape(-1,8,3) for edge in (cube[:4]+cube[4:])/2]
        tip=max(snout,key=lambda p:p@forward)
        self.head_length=np.linalg.norm(tip-m.pivot("jawLower1",t))
        self.puffs=[]
        i=int(np.flatnonzero(gapes>.4*gapes.max())[0])
        while i<len(gapes) and gapes[i]>.4*gapes.max():
            pos,axis=self.mouth_pose(i/FPS)
            self.puffs.append((i/FPS,pos,axis,rng.uniform(1,1.5),int(rng.integers(4)),
                               rng.uniform(0,2*math.pi),rng.choice([-1,1])))
            i+=2+int(rng.random()>gapes[i]/gapes.max()*.8)+int(rng.random()<.4)
        self.rings=[]
        i=int(np.flatnonzero(gapes>=.67*gapes.max())[0])
        while i<len(gapes) and gapes[i]>=.67*gapes.max():
            p,axis=self.mouth_pose(i/FPS)
            self.rings.append((i/FPS,p,axis,rng.uniform(.90,1.25),int(rng.integers(3)),
                               rng.uniform(0,2*math.pi),rng.uniform(.83,1.14)))
            i+=int(rng.integers(3,7))
        self.keys=[self.stretch,self.snaps[0],self.snaps[-1],65,98]
        self.labels=["Strands hold","First strand snaps","Last strand snaps","Open roar","Air disperses"]

    def drink_setup(self):
        self.start=self.mouth.ticks()[0]
        self.ticks=range(self.start,self.start+54)
        self.keys=[self.start+i for i in (0,3,11,24,42)]
        self.labels=["Wet lip","Front lip spills","Separate threads","Last trickles","Final drips"]
        self.player=np.array([-.6,0.,-6.])
        rng=self.rng
        self.streams=[]
        self.gapes=[np.linalg.norm(np.subtract(*self.mouth.front((self.start+i)/FPS))) for i in range(51)]
        low,high=min(self.gapes),max(self.gapes)
        def spill(site,i):
            t=(self.start+i)/FPS
            station=rng.uniform(.08,.92)
            slide=rng.uniform(1.,2.)
            lead=rng.uniform(.08,.13)
            outlet_time=t+lead
            def outlet(at):
                return self.mouth.seam(at,site,station,slide)[2]
            pos=outlet(outlet_time)
            vel=(pos-outlet(outlet_time-.01))/.01
            entry,rim,_=self.mouth.seam(outlet_time,site,station,slide)
            vel+=unit(rim-entry)*.55-UP*.6
            # The tip of this finite packet is the first point to hit water.
            hit=(vel[1]+math.sqrt(vel[1]**2+36*max(0.,pos[1])))/18
            piece=Piece(outlet_time,pos,vel,18,hit,int(rng.integers(3,9)),
                        rng.uniform(.58,.75),"water",site)
            self.pieces.append(piece)
            self.streams.append((site,t,station,slide,lead))
            end=outlet_time+hit
            at=piece.position(hit)
            if -.5<=at[0]<.5 and WATER_Z<=at[2]<WATER_Z+1:
                at[1]=.003
                self.ripples.append((end,at))
            return (end-self.start/FPS)*FPS

        sites=("Front+","Front-","Tip+","Mid+","Lip+")
        ends={site:spill(site,rng.uniform(-1.5,-.8)) for site in sites}
        for i in range(1,11):
            # Refill only a finished lane. Three to five distinct finite
            # packets remain active through the strong first half-second.
            active=sum(end>i for end in ends.values())
            for site in rng.permutation(sites):
                if ends[site]<=i and (active<4 or rng.random()<.55):
                    ends[site]=spill(site,i-.92)
                    active+=1
        for i in range(12,38):
            openness=(self.gapes[i]-low)/(high-low)
            if rng.random()<(.18+.38*openness if i<27 else .12):
                spill(rng.choice((*sites,"Lip-","Tip-")),i+rng.uniform(.05,.70))
        spill("Tip+",39)

    def spit_setup(self):
        peak=self.mouth.ticks()[1]
        self.release=peak/FPS
        d=self.mouth.measure(peak)
        self.source=d["pts"]["T"]
        self.axis=d["axis"]
        self.speed=1.5*FPS
        horizontal=unit(self.axis-self.axis[1]*UP)
        def raised_axis(axis):
            return unit(axis+.2*np.linalg.norm(axis[[0,2]])*UP)

        gravity=.06*FPS**2
        drag=.99
        self.glob=Piece(self.release,self.source,self.speed*raised_axis(self.axis),gravity,
                        1.,5,1.,"glob",drag=drag)
        # Solve on the descending arc for a hit in the middle of the head.
        low,high=0.,1.
        while high-low>1e-10:
            mid=(low+high)/2
            if self.glob.position(mid)[1]>1.55:
                low=mid
            else:
                high=mid
        self.flight=high
        self.impact=self.glob.position(high)
        self.player=self.impact.copy()
        self.player[1]=0
        self.distance=(self.impact-self.source)@horizontal
        self.ticks=range(4,44)
        self.keys=[peak,peak+.5,peak+self.flight*FPS*.8,math.ceil(peak+self.flight*FPS)+2,self.rig.length*FPS]
        self.labels=["Release","Leaving the mouth","In flight","Impact spray","Residue"]
        rng=self.rng
        for kind,n,lo,hi,cone in [("wake",7,9,24,7),("streak",3,12,22,5),("fan",8,3.8,8,16)]:
            for j in range(n):
                born=self.release+(j/(n-1))*(.06 if kind=="fan" else .012)
                pose=self.mouth.measure(born*FPS)
                speed=rng.uniform(lo,hi)
                if j==0 and kind!="fan":
                    # The fastest fragments stay just behind the core as it tears away.
                    speed, half_angle=(28.8,2) if kind=="wake" else (27.5,3)
                else:
                    half_angle=cone
                life=self.release+.15-born if kind=="fan" else .22
                velocity=speed*narrow_cone(rng,raised_axis(pose["axis"]),half_angle)
                if kind in ("wake","streak"):
                    # Sheared fragments leave the same throat a little lower
                    # than the core, and take longer to cover the same distance.
                    velocity[1]=min(velocity[1],self.glob.vel[1]-2.)
                self.pieces.append(Piece(born,pose["pts"]["T"],velocity,
                                         gravity,life,
                                         int(rng.integers(2,5)) if kind=="streak" else int(rng.integers(1,3)),
                                         rng.uniform(.72,.97),kind,drag=drag))
        # Distribute droplets around the plane of the struck face; each also
        # travels away from it. Keep this plane fixed when the camera cuts.
        facecam=Camera(22,10,np.array([self.player,self.source]))
        normal=unit(facecam.eye-UP*facecam.eye[1])
        count=int(rng.integers(10,15))
        for n in range(count):
            theta=(n+rng.uniform(-.35,.35))*2*math.pi/count
            radial=math.cos(theta)*facecam.right+math.sin(theta)*UP
            vel=radial*rng.uniform(.9,3.2)+normal*rng.uniform(.35,1.8)
            self.pieces.append(Piece(self.release+self.flight,self.impact.copy(),vel,gravity,
                                     rng.uniform(.30,.40),int(rng.integers(1,3)),.92,"impact",drag=drag))

    def camera(self,t):
        return self.close

    def presentation_frame(self,tick):
        im=self.frame(tick)
        # Fixed sensor windows around the complete paths. The spit window
        # includes the expanded frill, the flight and the falling splash.
        if self.key=="drink":
            return im.crop((218,0,718,H))
        if self.key=="spit":
            return im.crop((210,47,674,394))
        return im

    def marks(self,t,cam):
        marks=[]
        if self.key=="drink" and t<self.start/FPS:
            return marks
        venom=SPIT_RGB
        if self.key=="roar":
            for born,pos,axis,life,shape,angle,offset in self.rings:
                age=t-born
                if not 0<=age<life:
                    continue
                u=age/life
                side=unit(np.cross(axis,UP))
                vertical=unit(np.cross(side,axis))
                wobble=angle+.8*u
                p=pos+axis*(2.8/1.2)*(1-math.exp(-1.2*age))
                p+=side*.16*u*math.sin(wobble+4*u)+UP*.14*u
                spin=wobble+.20*math.sin(4*u+angle)
                a=side*math.cos(spin)+vertical*math.sin(spin)
                b=vertical*math.cos(spin)-side*math.sin(spin)
                # The painted rim is about 13 texels across in its 16px cell.
                width=(.24+(self.head_length-.24)*min(1.,u/.70))*16/13
                marks.append(Mark(f"ring{shape}",(231,237,230),p,
                                  a*width*(1+.09*math.sin(wobble+5*u)),
                                  b*width*offset,.28*(1-u**2.7),index=min(3,int(u*4))))
            for born,pos,axis,life,shape,angle,mirror in self.puffs:
                age=t-born
                if not 0<=age<life:
                    continue
                u=age/life
                size=.4+(self.head_length-.4)*min(u/.50,1.)
                side=unit(np.cross(axis,UP))
                p=pos+axis*(3/1.3)*(1-math.exp(-1.3*age))+.20*age*UP
                p+=side*.12*math.sin(4*age+angle)*age
                across=math.cos(angle)*cam.right+math.sin(angle)*cam.down
                down=-math.sin(angle)*cam.right+math.cos(angle)*cam.down
                marks.append(Mark(f"mist{shape}",(225,232,227),p,mirror*size*across,size*down,
                                  .18*(1-u**2.4),index=int(np.searchsorted([.52,.77,.93],u))))
            for j,snap in enumerate(self.snaps):
                if self.stretch-12<=t*FPS<snap:
                    a,b=self.tooth_pair(j,t)
                    span=np.linalg.norm(b-a)
                    wire=[a+(b-a)*u-UP*(4*u*(1-u)*min(.064,.095*span)) for u in np.linspace(0,1,5)]
                    for start,end in zip(wire,wire[1:]):
                        marks.append(liquid_line(cam,start,end,PIXEL,SALIVA_RGB,.67))
        if self.key=="drink":
            for stream,piece in zip(self.streams,self.pieces,strict=True):
                site,born,station,slide,lead=stream
                if t<=born or t>=piece.born+piece.lifetime:
                    continue
                entry,rim,exit=self.mouth.seam(min(t,piece.born),site,station,slide)
                progress=(t-born)/lead
                if progress<.45:
                    path=[entry,entry+(rim-entry)*progress/.45]
                elif progress<=1:
                    path=[entry,rim,rim+(exit-rim)*(progress-.45)/.55]
                else:
                    path=[entry,rim,exit,piece.position(t-piece.born)]
                # Trim from the trailing end. Even a parcel that has just
                # detached can never make a column longer than eight pixels.
                remaining=piece.pixels*PIXEL
                for a,b in reversed(list(zip(path,path[1:]))):
                    delta=b-a
                    length=np.linalg.norm(delta)
                    if length>1e-8 and remaining>1e-8:
                        take=min(length,remaining)
                        marks.append(liquid_line(cam,b-delta*(take/length),b,PIXEL,WATER_RGB,piece.opacity))
                        remaining-=take
            for born,p in self.ripples:
                age=t-born
                if 0<=age<.25:
                    size=.15+.30*age/.25
                    marks.append(Mark("ripple",(194,225,248),p,size*np.array([1,0,0]),
                                      size*FORWARD,.23*(1-age/.25),index=min(2,int(age*12))))
        if self.key=="spit":
            age=t-self.release
            if 0<=age<self.flight:
                position,velocity=self.glob.tick_state(age)
                along=unit(velocity-cam.eye*(velocity@cam.eye))
                down=unit(np.cross(along,cam.eye))
                if down@cam.down<0:
                    down=-down
                marks.append(Mark("glob",venom,position,
                                  5*PIXEL*along,4*PIXEL*down))
            elif age>=self.flight:
                dt=age-self.flight
                p=self.impact+.004*cam.eye
                size=(2,5,8)[min(2,int(dt*FPS))]
                marks.append(Mark("residue",venom,p,size*PIXEL*cam.right,-size*7/8*PIXEL*UP))
                mask=liquid_tex("residue",0,venom)[:,:,3]
                for col,pixels,delay in [(2,3,0.),(4,5,.12),(6,2,.24)]:
                    length=PIXEL*pixels*np.clip((dt-.1-delay)/(1.4-delay),0,1)
                    if length>0:
                        row=np.flatnonzero(mask[:,col])[-1]
                        a=(p+((col+.5)/mask.shape[1]-.5)*8*PIXEL*cam.right
                           -((row+.8)/mask.shape[0]-.5)*7*PIXEL*UP)
                        marks.append(liquid_line(cam,a,a-length*UP,PIXEL,venom,.90))
        for piece in self.pieces:
            age=t-piece.born
            if age<0 or age>=piece.lifetime:
                continue
            if piece.drag!=1.:
                pos,velocity=piece.tick_state(age)
            else:
                pos=piece.position(age)
                velocity=piece.vel-UP*piece.gravity*age
            if pos[1]<=0:
                continue
            if piece.kind=="impact":
                size=piece.pixels*PIXEL
                marks.append(Mark("blot",venom,pos,cam.right*size,cam.down*size*.94,piece.opacity))
            elif piece.kind=="water":
                continue  # drawn as a finite packet crossing the lip above
            else:
                if self.key=="spit" and piece.kind!="impact" and (pos-self.impact)[[0,2]]@self.axis[[0,2]]>=0:
                    continue
                # Centre on the physical emitter at birth. Keep tiny liquid
                # pieces aligned with velocity without changing their world size.
                vec=unit(velocity)*piece.pixels*PIXEL/2
                shade=SALIVA_RGB if self.key=="roar" else venom
                marks.append(liquid_line(cam,pos-vec,pos+vec,PIXEL,shade,piece.opacity,
                                         "thread" if piece.pixels>2 else "fleck"))
        return marks

    def frame(self,tick,wide=False,bare=False,variants=False):
        t=min(tick/FPS,np.nextafter(self.rig.length,0.))
        cam=self.wide if wide else self.camera(t)
        base,depth=ground(cam,self.player,self.key=="drink",-10*cam.eye[1],
                          WATER_Z if self.key=="drink" else -2.55,light_player=self.key=="spit")
        self.rig.draw(base,depth,cam,t)
        if bare:
            return Image.fromarray(base.astype(np.uint8))
        rings_only=base.copy() if variants else None
        for m in sorted(self.marks(t,cam),key=lambda mark:mark.center@cam.eye):
            quad(base,depth,cam,m.center,m.across,m.down,liquid_tex(m.name,m.index,m.tint),m.opacity)
            if variants and not m.name.startswith("mist"):
                quad(rings_only,depth,cam,m.center,m.across,m.down,liquid_tex(m.name,m.index,m.tint),m.opacity)
        rendered=Image.fromarray(base.astype(np.uint8))
        return (Image.fromarray(rings_only.astype(np.uint8)),rendered) if variants else rendered


def mouth_values(s):
    pixel=("Liquid scale","The mock-up uses the half-size option. One block spans 32 liquid pixels.","plan F2.3, mouth and body particles")
    if s.key=="roar":
        return [pixel,
            ("Roar saliva","No footage reference found. The plan adopts the design in which droplets leave wet surfaces with their local velocity.","plan F2.3, D501"),
            ("Mouth placement","Use the measured mouth points for mouth effects. Other effects may use the nearest bone with an offset.","plan F2.3, D339 and D500"),
            ("Origins","Saliva leaves painted teeth, pink mouth-floor texels and inner lip edges. The Rex has no separate tongue bone. Breath leaves the midpoint between the front teeth.","measured from the model"),
            ("Motion trigger",f"Seed 399. The two front tooth speeds and the increasing gape weight a per-tick draw for one or two flecks. Sampled ticks: {', '.join(map(str,s.wet_events))}.","guess"),
            ("Fling","Inherited surface velocity plus 2–5 blocks/s in a 60° half-angle cone. Most flecks span one effect pixel, with occasional two- and three-pixel flecks.","guess, from the lead's direction"),
            ("Free fall","Surface velocity sampled across 2 ms. Gravity 20 blocks/s². Life 0.3–0.6 s or first ground contact.","guess"),
            ("Liquid art","Pale ivory, 60–75% opacity. Sizes 1, 2 and 3 effect pixels have relative weights 4, 2 and 1.","guess"),
            ("Strand hold","Keep the strands attached at full stretch for 0.4–0.8 s, with a slight sag.","guess, from the lead's direction"),
            ("Tooth strands",f"At 93% gape (tick {s.stretch}), three one-pixel strands begin their holds. They snap at ticks {', '.join(map(str,s.snaps))}. Sag up to 0.064 block, 67% opacity, one or two remnants lasting 0.32 s.","guess"),
            ("Air rings","Three dust-derived flipbooks. Emit unevenly every 3–6 ticks from a wide-open mouth. Each broken rim widens to about one head length.","lead direction; plan F2.3, D399 and D502"),
            ("Ring motion",f"{len(s.rings)} rings above 67% of maximum gape. Four frames per shape. Start 0.24 block across at up to 28% opacity and 2.8 blocks/s. Drag rate 1.2/s, life 0.90–1.25 s. Warp, roll and drift vary per ring.","guess"),
            ("Breath start values","Four dust-derived shapes. Emit every 2–4 ticks, more often at maximum gape. Start 0.4 block across at 18% opacity and 3 blocks/s. Grow to one head length and fade over 1.0–1.5 s.","plan F2.3, D502"),
            ("Breath variation",f"{len(s.puffs)} puffs with four breakup frames each, random rotation and mirror. Slowdown 1.3/s, rise 0.20 block/s, sideways displacement up to 0.12 × age in seconds.","guess"),
            ("Full puff width",f"{s.head_length:.3f} blocks from the hinge to the foremost snout / upper jaw edge at maximum gape.","measured from the model")]
    if s.key=="drink":
        end=max(p.born+(p.vel[1]+math.sqrt(p.vel[1]**2+36*p.pos[1]))/18 for p in s.pieces)-s.start/FPS
        return [pixel,
            ("Observed water","A short fringe separates into threads, then sparse streaks, with small surface ripples.",WATER_REF),
            ("Flow and contact","Spill across the mouth seam and over the lower lip. Several strands appear together, thinning away by about 2.5 s. Water contacts ripple.","plan F2.3, D503"),
            ("Jaw motion",f"The held head view at 2.708 s has 12.50° of local jaw opening. At clearance (tick {s.start}) the beak gap is {s.gapes[0]:.3f} blocks. It closes to {min(s.gapes):.3f} at tick {s.start+int(np.argmin(s.gapes))}, then reopens slightly.","measured from the model and clip_times.csv"),
            ("Seam limit","Use the front 40% of the measured beak-tip to hinge length. This ruling supersedes the rear corner stations in D503. Each detached packet is 1 effect pixel wide and 3–8 long.","guess, from the lead's direction"),
            ("Seam geometry","The hooked beaks overlap at the front crossing. Side stations intersect the top edges of jawLower3 and jawLower4 forward of the 40% limit.","measured from the model"),
            ("Spill",f"{len(s.streams)} finite packets. Five stations are wet at clearance. Separate threads follow the opening and taper to the last drip. Clear at +{end:.2f} s.","guess"),
            ("Surface path","Start 0.7–1.4 pixels inside the seam and slide 1–2 pixels down the outside over 80–130 ms. The trailing edge clears the lip as the leading edge falls.","guess"),
            ("Free fall","Jaw velocity plus 0.55 block/s outward and 0.6 downward, then gravity 18 blocks/s². Tint #a0c6f6 at 58–75% opacity.","guess"),
            ("Landing",f"{len(s.ripples)} water contacts. Flat rings expand from 0.15 to 0.45 block over 0.25 s at up to 23% opacity. Dry land ends the piece.","guess")]
    return [pixel,
        ("Spit and impact","The footage shows a short burst breaking into streaks and flecks within about half a second. Jurassic Park supplies the dark glossy residue and hanging strands.",VENOM_REF),
        ("Colour","Glossy black follows the supplied film observation.","reference footage: Jurassic Park (1993)"),
        ("Tint","Film black uses #292a2c to tint the greyscale art, with two glint pixels on each thick mask. The player uses #b8b2a6 with a thin #5a5650 outline.","guess"),
        ("Plan release","F2.6 lists tick 20 of a 40-tick action. D505 leaves the gameplay release tick open because the 1.92 s clip nearly closes the mouth at tick 20.","plan F2.6, D505"),
        ("Rendered release",f"{stamp(s.release*FPS)}, the widest gape of {s.mouth.measure(s.release*FPS)['gape']:.3f} blocks. The test held its three head close-ups at the same clip time.","measured from the model and clip_times.csv"),
        ("Speed and aim","1.5 blocks/tick (30 blocks/s); aim rises by 0.2 × horizontal distance.","plan F2.6"),
        ("Projectile physics","Glob, flecks and streaks move each tick, retain 0.99 of their velocity, then lose 0.06 blocks/tick of vertical velocity (gravity 0.06 blocks/tick²).","reference: vanilla llama spit"),
        ("Target geometry",f"Player {s.distance:.3f} blocks horizontally from the throat. The 0.2 aim rise raises the launch from {abs(math.degrees(math.asin(s.axis[1]))):.1f}° below horizontal to {abs(math.degrees(math.asin(s.glob.vel[1]/s.speed))):.1f}° below. The arc peaks at the throat, {s.source[1]:.3f} blocks above ground, and reaches the head at {s.impact[1]:.3f} blocks, tick {(s.release+s.flight)*FPS:.2f}.","guess"),
        ("Projectile art","A ragged black glob breaks into flecks and short streaks. The round splash and flat splat use shapes sampled from the supplied spitparticles.png.","plan F2.3, D504"),
        ("Airborne pieces","5 × 4 pixel ragged glob; 7 small trailing flecks (1–2 pixels) and 3 stretched streaks (2–4 pixels). The 8-fleck mouth fan lasts 0.15 s from release.","guess"),
        ("Breakup","Initial samples: wake 9–24 blocks/s, streaks 12–22, fan 3.8–8. Half-angles 7°, 5°, 16° respectively. The nearest fleck and streak sample 28.8 and 27.5 blocks/s within 2° and 3°. Wake and streaks start with at least 2 blocks/s more downward velocity than the glob. Opacity 72–97%, wake life up to 0.22 s.","guess"),
        ("Residue","Flat splat grows from 2 to 5 to 8 pixels across over three frames, then holds its 8 × 7 pixel mask; 3 attached strands extend 3, 5 and 2 pixels over 1.5 s. Patch held to the final frame.","guess"),
        ("Impact droplets",f"{sum(p.kind=='impact' for p in s.pieces)} round or oval blots, 1–2 pixels across. A full turn around the face, radial speed 0.9–3.2 blocks/s plus 0.35–1.8 away from the surface. Opacity 92%, life 0.30–0.40 s.","guess")]


def mouth_section(key):
    check_plan(key)
    s=MouthShot(key)
    title={"roar":"Tyrannosaurus roar","drink":"Triceratops drink","spit":"Dilophosaurus spit"}[key]
    desc={"roar":"The same head swing throws saliva in both loops. Compare the broken air rings with and without cold-air mist.",
          "drink":"Water crosses the mouth seam, runs over the lower lip and falls away as the beak closes.",
          "spit":"Black venom breaks in flight and splashes across the face. A dark patch stays behind as three strands run down."}[key]
    movie=OUT/f"{key}.webp"
    ring_movie=OUT/"roar-rings.webp"
    if key=="roar":
        ring_frames,frames=map(list,zip(*(s.frame(i,variants=True) for i in s.ticks)))
        save_loop(ring_frames+[ring_frames[-1]]*10,ring_movie)
    else:
        frames=[s.presentation_frame(i) for i in s.ticks]
    save_loop(frames+[frames[-1]]*10,movie)
    buttons=[]
    for j,(tick,label) in enumerate(zip(s.keys,s.labels,strict=True)):
        frame=frames[int(tick)-s.ticks.start] if tick==int(tick) else s.presentation_frame(tick)
        dest=OUT/f"{key}-key-{j+1}.png"
        frame.save(dest)
        ring_data=""
        if key=="roar":
            other=OUT/f"roar-rings-key-{j+1}.png"
            ring_frames[int(tick)].save(other)
            ring_data=f' data-ring="{uri(other)}"'
        buttons.append(f'<button type="button" class="key"{ring_data} aria-label="{label}, {stamp(tick)}"><img src="{uri(dest)}" alt="{label}"><b>{label}</b><span>{stamp(tick)}</span></button>')
    del frames
    if key=="roar":
        del ring_frames
    wide_tick={"roar":52,"drink":s.keys[1],"spit":s.keys[3]}[key]
    wide=s.frame(wide_tick,wide=True)
    wide_path=OUT/f"{key}-scale.png"
    wide.save(wide_path)
    if key=="roar":
        p,axis=s.mouth_pose(wide_tick/FPS)
        focus=p+.28*axis
    elif key=="drink":
        sites=s.mouth.seam_points(wide_tick/FPS)
        focus=(sites["Front+"]+sites["Lip+"])/2
    else:
        focus=s.impact
    detail_path=OUT/f"{key}-detail.png"
    detail(s.frame(wide_tick),s.close,focus,height=104).save(detail_path)
    wide_movie=OUT/f"{key}-wide.webp"
    wide_frames=[s.frame(i,wide=True) for i in s.ticks]
    save_loop(wide_frames+[wide_frames[-1]]*10,wide_movie)
    del wide_frames
    pose=OUT/f"placement-{RIGS[key][0]}.png"
    replay=control=inset=""
    if key=="spit":
        slow=OUT/"spit-flight-study.webp"
        save_loop([s.presentation_frame(i/8) for i in range(54,math.ceil((s.release+s.flight)*FPS*8)+12)],slow)
        replay=f'<img class="replay" hidden src="{uri(slow)}" alt="Black venom launch and impact at one-eighth speed">'
        control='<button type="button" class="speed" data-label="Flight at ⅛ speed">Flight at ⅛ speed</button>'
        # Render the real tick-20 head with a mouth-centred camera, with no particles.
        opening,_=s.mouth_pose(1.)
        cam=Perspective(opening,44,4,3.,32,W,H)
        base,depth=ground(cam,s.player,False,-10*cam.eye[1],light_player=True)
        s.rig.draw(base,depth,cam,1.)
        snap=OUT/"spit-plan-tick-20.png"
        Image.fromarray(base.astype(np.uint8)).save(snap)
        inset=f'<figure class="plan-pose"><img src="{uri(snap)}" alt="Nearly closed Dilophosaurus jaws at tick 20"><figcaption><b>Planned release · tick 20</b><br>Gape 0.044 blocks. At the captured peak, tick {s.release*FPS:g}, the gape is {s.mouth.measure(s.release*FPS)["gape"]:.3f} blocks.</figcaption></figure>'
    camera_angles={"roar":"112° azimuth, 7° elevation, 31° vertical FOV",
                   "drink":"24° azimuth, 7° elevation, 31° vertical FOV, fixed 500 × 416 crop around the lip",
                   "spit":"49° azimuth, 4° elevation, 28° vertical FOV before a fixed 464 × 347 crop"}
    settings=[("Playback",f"Full {s.rig.length:g} s clip at 20 fps, then ten held frames. Both cameras stay fixed.","guess, from the lead's direction"),
              ("Camera framing",camera_angles[key]+". The wide view uses 22° azimuth, 9° elevation and 34° vertical FOV. Zero azimuth is the animal’s right side.","guess")]
    rows="".join(f"<tr><th scope='row'>{html.escape(a)}</th><td>{html.escape(b)}</td><td>{html.escape(c)}</td></tr>" for a,b,c in settings+mouth_values(s))
    print(key,"frames",len(s.ticks),"+ 10 held; source events",len(s.pieces),flush=True)
    ring_open=ring_close=ring_label=ring_caption=""
    if key=="roar":
        ring_open=f'<div class="companion"><figure class="viewer"><h3>rings only</h3><img class="ring-loop" src="{uri(ring_movie)}" alt="Saliva and broken air rings"><img class="ring-still" hidden alt="Rings at selected time"></figure>'
        ring_close="</div>"
        ring_label="<h3>rings plus mist</h3>"
        ring_caption="<p>mist shows only where it fits, default cold biomes</p>"
    return f"""<section class="plate" id="{key}">
<header><h2>{title}</h2><p>{desc}</p></header>
<details class="placement" open><summary>Emitter placement · {RIGS[key][0].replace('_',' ')}</summary><img src="{uri(pose)}" alt="Posed mouth landmarks and measured emitter locations"></details>
{inset}{ring_open}<figure class="viewer">{ring_label}<img class="loop" src="{uri(movie)}" alt="{desc}">{replay}<img class="still" hidden alt="">
<figcaption><span><code>{RIGS[key][1]}</code> · <span class="timing">real time · 20 fps</span></span><span>{control}<button type="button" class="play">Freeze on key frame</button></span></figcaption>{ring_caption}</figure>{ring_close}
<h3>Key frames</h3><div class="strip">{''.join(buttons)}</div>
<div class="companion"><figure><h3>4× detail</h3><img src="{uri(detail_path)}" alt="Fourfold enlargement from the close camera"><figcaption>{stamp(wide_tick)} · nearest-neighbour enlargement</figcaption></figure>
<figure><h3>Scale view</h3><img src="{uri(wide_path)}" alt="Whole animal, one-block grid and 1.8-block player"><figcaption>One square per block · 1.8-block player</figcaption></figure></div>
<details class="placement"><summary>Play the full clip from the scale camera</summary><img src="{uri(wide_movie)}" alt="Fixed wide view with the player for scale"></details>
<table><caption>Values used</caption><thead><tr><th>Parameter</th><th>Value</th><th>Source</th></tr></thead><tbody>{rows}</tbody></table></section>"""


def main():
    OUT.mkdir(exist_ok=True, parents=True)
    for key in CAPTURE:
        match_sheet(key)
    placement_main()
    match_images="".join(f'<details class="placement" open><summary>{RIGS[key][0].replace("_"," ")} · {key}</summary>'
                         f'<img src="{uri(OUT/("match-"+RIGS[key][0]+".png"))}" alt="Recorded game frame at left and software render at right, labelled with the clip clock"></details>'
                         for key in ("roar","drink","spit"))
    draw_sprites()
    liquid_sprites()
    sections = [mouth_section(key) for key in ("roar","drink","spit")]
    sections.append(build_section("whip"))
    PAGE.write_text(f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Dinosaur visual effects · Project Nublar</title><style>{STYLE}</style></head><body>
<header><div class="edition">Project Nublar &nbsp; / &nbsp; Concept renders &nbsp; / &nbsp; 02 Dec 2026</div>
<h1>Dinosaur visual effects</h1>
<p class="intro">The three mouth scenes use fixed cameras at 20 frames per second and hold the final pose for ten frames. The animals use their adult scale at size gene zero. One ground square measures one block per side. The player stands 1.8 blocks tall.
Select a key frame to hold that instant in the close view.</p>
<nav aria-label="Effects"><a href="#fidelity">Pose comparisons</a><a href="#roar">Roar</a><a href="#drink">Drink</a>
<a href="#spit">Spit</a><a href="#whip">Tail whip</a><a href="#art">Draft sprites</a></nav></header>
<section id="fidelity"><h2>Ground-truth comparisons</h2>
<p>Each row pairs a client-test screenshot with the male adult model rendered at the clip clock in <code>clip_times.csv</code>. The body rows span the action after the idle blend. The last three rows show the held head pose from the side, three-quarter and front cameras. The right panels use the test camera positions, perspective projection and perspective-correct texture sampling. The test uses 70° and 30° lens settings. The flying spectator’s effective vertical fields are 77° for the body and 33° for the head. All eight gene colours are white.</p>
<p><b>Tyrannosaurus.</b> From the right, the hips and neck turn away, the body tips forward and the tail lifts. From the front the mouth opens across the frame. Two level lights now rotate into the animal’s frame. At capture 045 the rendered tail tip is about 15 screen pixels higher. A diagnostic 0.075 s earlier reduces that difference during the fast upswing. The displayed pose uses the recorded 2.033 s.</p>
<p><b>Dilophosaurus.</b> The body camera sees the dark, ribbed outside of the frill obliquely. A camera level with the head sees the open frill nearly edge-on. The front and three-quarter views reveal the orange inner disc and its black rim. The same posed geometry and registered textures produce all three views. At capture 004 the photographed frill is earlier in its opening motion. A 0.05 s diagnostic offset reproduces it. The sheet keeps the recorded 0.100 s.</p>
<p><b>Triceratops.</b> The photographed animal has the straight grey third horn texture. Its low beak, neck, feet and frill align through the drink. The beak and feet may differ by a few screen pixels as the sway phase changes. The breathing clock runs independently of clip time. Its starting phase was estimated from the photographed tail and elapsed capture times. The software panels use a plain background; small colour differences remain in shadowed texels.</p>
{match_images}</section>
{''.join(sections)}
<footer class="art" id="art"><h2>Draft sprites</h2>
<p>Draft cells are 16 × 16, shown at 12× on grey. Liquid uses a 1/32-block pixel with hard edges and variable opacity.
The glob combines nearest-neighbour samples of two lobes from the supplied 32 × 32 <code>spitparticles.png</code>.
The face residue uses its irregular lower lobe. The round splash droplets sample the upper-left lobe.</p>
<p>Four mist shapes use the approved dust_0 through dust_3 silhouettes, with stepped edge opacity. Three additional dust-derived flipbooks supply the broken air rings. The water ripple and tail swipe reuse the earlier draft frames.</p>
{sprite_gallery()}</footer><script>{SCRIPT}</script></body></html>""", encoding="utf-8")
    print(f"{PAGE}: {PAGE.stat().st_size:,} bytes")


if __name__ == "__main__":
    if MATCH:
        for key in CAPTURE:
            match_sheet(key)
    elif PLACEMENTS:
        placement_main()
    else:
        main()
