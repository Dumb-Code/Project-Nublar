"""From the repository root: python -B tools/concept-render/ember_walk_night.py --eye C --pupil 55 --opacity 100"""
import argparse
import base64
from functools import lru_cache
import io
import json
import math
from pathlib import Path
import random
import subprocess
import zipfile

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import clip_draft as draft
import dust_trail as dust
import eyeshine_mockup as eyes
import vfx_mockups as vfx
from wound_decals import Face, cube_faces, raster_face


ROOT = Path(__file__).resolve().parents[2]
REX = ROOT.parent / "ProjectNublar-Assets/assets/dinosaurs/tyrannosaurus"
OUT = ROOT / "build/concept-render/ember-walk"
FPS, CYCLES = 20, 5  # game ticks/s, walk cycles
W, H = 1152, 648
BLINKS = (42, 92, 162)  # First fully closed tick of each blink in this clip.
SWEEP, HOLD = 3, 3
SUBSTEPS = 3  # 60 samples/s at 20 ticks/s
TIME = 14500
FOV, NORTH_OF_EAST = 70, 23
CLIENT = Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"
MOVIE = OUT / "ember_walk_night.mp4"
BREATHS = (12, 68, 124, 180)
NIGHT = np.array(eyes.NIGHT)
UP = vfx.UP
WHITE, GOLD = "#e0e9f2", "#ffbf79"


def rgba(path):
    with Image.open(path) as im:
        return np.array(im.convert("RGBA"))


def uv_hits(rect, x, y, scale):
    u, v, w, h = np.array(rect) * scale
    return ((x >= min(u, u+w)) & (x < max(u, u+w)) &
            (y >= min(v, v+h)) & (y < max(v, v+h)))


class Ember(draft.Model):
    """Use clip_draft's pose sampler with the asset repo's actual bones and cube UVs."""
    def __init__(self, args):
        self.species = eyes.SPECIES
        self.block = 16 / draft.ADULT[self.species]
        geo = json.loads((REX / "models/tyrannosaurus_adult_ember.geo.json").read_bytes())["minecraft:geometry"][0]
        male = draft.ASSETS / "geckolib/models/entity/tyrannosaurus_rex_male.geo.json"
        if geo != json.loads(male.read_bytes())["minecraft:geometry"][0]:
            raise ValueError("Ember geometry changed. Recheck skin and eye UVs before rendering.")
        bones = geo["bones"]
        self.names = [b["name"] for b in bones]
        self.index = {n: i for i, n in enumerate(self.names)}
        self.parents = [self.index.get(b.get("parent"), -1) for b in bones]
        self.pivots = np.array([b["pivot"] for b in bones]) * [-1, 1, 1]
        self.rest = np.array([b.get("rotation", [0, 0, 0]) for b in bones])
        corners, owners, faces, face_bones, self.uvs = [], [], [], [], []
        for i, b in enumerate(bones):
            for cube in b.get("cubes", []):
                quads, pts = cube_faces(cube)
                corners.append(pts)
                owners.append(i)
                for tl, right, down, rect in quads:
                    if np.linalg.norm(np.cross(right, down)) > 1e-8:
                        faces.append([tl, right, down])
                        face_bones.append(i)
                        self.uvs.append(rect)
        self.corners, self.owners = np.array(corners), np.array(owners)
        self.faces, self.face_bones = np.array(faces), np.array(face_bones)
        self.texture, self.eye = eyes.textures("male")
        self.ts = self.texture.shape[1] / geo["description"]["texture_width"]
        self.check_skin()
        self.lid, self.lid_name = self.eyelid()
        # Project row IDs through the same UVs and depth test as the glow.
        self.rows = np.zeros_like(self.eye)
        for y, x in self.eye_faces.values():
            self.rows[y, x, 0] = y-y.min()+1
            self.rows[y, x, 3] = 255
        self.glow = self.eye.copy()
        colour = eyes.LOOKS[args.eye][1]
        if colour:
            rgb = self.eye[..., :3]
            opaque = self.eye[..., 3] == 255
            self.glow[opaque & ~np.all(rgb == 255, axis=2), :3] = colour
            self.glow[opaque & np.all(rgb == 0, axis=2), :3] = (np.array(colour)*args.pupil+50)//100
        self.opacity = args.opacity / 100
        self.nose = self.nostrils()
        clip = draft.Clip(REX / "animations/tyrannosaurus_ember.animation.json", "move.walk", self)
        self.clip = clip
        self.period = round(clip.length * FPS)
        self.frames = self.period * CYCLES
        if self.period != 45:
            raise ValueError("Recheck timing against the updated walk")
        self.poses = [self.pose(clip.sample(i/FPS)) for i in range(self.period)]
        self.geometry = [self.quads(p)[0] / self.block for p in self.poses]
        self.points = np.stack([p.corners for p in self.poses]) / self.block
        self.feet = {name: self.points[:, self.owners == self.index[name]].reshape(self.period, -1, 3)
                     for name in dust.SPECIES[self.species]["feet"]}
        # A planted foot reverses its swing at the front of the stride. Fit the snow
        # speed to its backward travel, rounded to a whole tile over the full loop.
        self.landings, speeds = {}, []
        for name, foot in self.feet.items():
            z = foot[:, :, 2].mean(1)
            tick = int(z.argmin())
            if foot[tick, :, 1].min() > .05:
                raise ValueError(f"{name} is above the snow at contact")
            self.landings[name] = tick
            speeds.append(np.ptp(z) * FPS / ((z.argmax()-tick) % self.period))
        self.travel = round(np.mean(speeds) * self.frames / FPS)
        self.speed = self.travel * FPS / self.frames
        self.length = self.head_length()
        print("Foot contacts", self.landings, "travel", self.travel, "blocks. Head", self.length, flush=True)

    def check_skin(self):
        y, x = np.nonzero(self.eye[..., 3])
        self.eye_faces = {}
        body = set()
        for i, rect in enumerate(self.uvs):
            name = self.names[self.face_bones[i]]
            hit = uv_hits(rect, x, y, self.ts)
            if hit.any():
                if name not in ("newcube", "newcube0") or hit.sum() != 25:
                    raise ValueError("Ember eye UV mismatch")
                self.eye_faces[i] = (y[hit], x[hit])
            if name in ("head", "hips", "shoulders", "tail1", "footLeft", "neck1"):
                u, v, w, h = np.array(rect)*self.ts
                if not self.texture[int(v+h/2), int(u+w/2), 3]:
                    raise ValueError(f"Unpainted {name} face")
                body.add(name)
        if len(body) != 6 or len(self.eye_faces) != 2 or len(x) != 50:
            raise ValueError("Missing body or eye coverage")
        print("Ember matches male geometry, six skin regions checked, 25 texels per eye.")

    def eyelid(self):
        for path in sorted((REX / "textures").rglob("*_eyelids.png")):
            with Image.open(path) as im:
                layer = np.array(im.convert("RGBA").resize(self.eye.shape[1::-1], Image.Resampling.NEAREST))
            y, x = np.nonzero(layer[..., 3])
            hits = sum(uv_hits(self.uvs[i], x, y, self.ts).sum() for i in self.eye_faces)
            covered = np.sum(layer[self.eye[..., 3] == 255, 3] == 255)
            print(path.name, "eye face hits", hits, "covered", covered)
            if hits == len(x) and covered == 50:
                return layer, path.name
        # Use the adjacent five rows of this exact face. Keep the rest transparent.
        lid = np.zeros_like(self.eye)
        for i, (y, x) in self.eye_faces.items():
            if not uv_hits(self.uvs[i], x, y+5, self.ts).all() or not np.all(self.texture[y+5, x, 3] == 255):
                raise ValueError("No matching skin crop on the eye face")
            lid[y, x] = self.texture[y+5, x]
        return lid, "placeholder eyelid, not artist art"

    def nostrils(self):
        marks = rgba(draft.ASSETS / "textures/entity/tyrannosaurus_rex/male/nostrils.png")
        y, x = np.nonzero(marks[..., 3])
        sites = []
        for i, rect in enumerate(self.uvs):
            hit = uv_hits(rect, x, y, self.ts)
            if not hit.any():
                continue
            tl, across, down = self.faces[i]
            if self.face_bones[i] != self.index["jawUpper2"]:
                raise ValueError("Nostril outside the snout")
            if abs(across[2]) < 1e-6:  # top wrap, not a side opening
                continue
            u, v, w, h = np.array(rect)*self.ts
            s = (x[hit].mean()+.5-u)/w
            t = (y[hit].mean()+.5-v)/h
            sites.append((i, s, t))
            print("Nostril", rect, hit.sum(), "texels", tl+s*across+t*down)
        if len(sites) != 2:
            raise ValueError("Expected two nostril faces")
        return sites

    def pivot(self, name, tick):
        i = self.index[name]
        mat = self.poses[tick % self.period].matrices[i]
        return (mat[:3, :3] @ self.pivots[i] + mat[:3, 3])/self.block

    def head_length(self):
        ids = [i for i, bone in enumerate(self.owners) if self.names[bone].startswith(("snout", "jawUpper"))]
        tips = self.points[0, ids]
        mid = ((tips[:, :4]+tips[:, 4:])/2).reshape(-1, 3)
        axis = self.poses[0].matrices[self.index["head"], :3, :3] @ vfx.FORWARD
        return np.linalg.norm(mid[np.argmax(mid @ axis)]-self.pivot("jawLower1", 0))


def snow_and_dust():
    with zipfile.ZipFile(ROOT / vfx.JAR) as jar:
        png = jar.read("assets/minecraft/textures/block/snow.png")
    snow = np.array(Image.open(io.BytesIO(png)).convert("RGB"), float)
    mean = snow.mean((0, 1))
    tint = mean + dust.PALE*(255-mean)
    sprites = []
    for k in range(4):
        pixels = rgba(draft.ASSETS / f"textures/particle/dust_{k}.png").astype(float)
        sprites.append(np.dstack([pixels[..., :1]*tint/255, pixels[..., 3]/255]))
    return snow, sprites


def dust_events(animal):
    rng = random.Random(340)
    spec = dust.SPECIES[animal.species]
    def half(key):
        return rng.uniform(*spec[key])/2
    events = []
    for step, (foot, tick) in enumerate(animal.landings.items()):
        # D374 x D410 gives 4.5. Alternate four and five per landing.
        for cycle in range(CYCLES):
            start = (cycle*animal.period+tick)/FPS
            sole = animal.feet[foot][tick]
            center = sole[sole[:, 1] <= sole[:, 1].min()+.04].mean(0)
            count = math.ceil(spec["puffs"]/2)*1.5
            for j in range(math.floor(count) + (cycle+step) % 2):
                width = half("size")
                # Spread around the rim of the sole, clear of the solid ankle.
                pos = center + [(-1)**j * .27, 0, rng.uniform(-.15, .45)]
                pos[1] = width/2
                motion = np.array([(-1)**j * rng.uniform(.05, .2), half("rise"), half("kick")])
                puff = draft.Puff(start, spec["life"]*rng.uniform(.6, 1), pos, motion, width)
                events.append((puff, rng.uniform(.9, 1.1)))
    return events


def draw_dust(color, depth, cam, animal, events, tick, sprites):
    live = []
    for puff, gain in events:
        age = (tick/FPS-puff.time) % (animal.frames/FPS)
        sample = puff.sample(puff.time+age)
        if sample is not None:
            pos, size, index, opacity = sample
            u = age/puff.life
            pos += puff.travel * [0, 0, u*(1-u)] + [0, 0, animal.speed*age]
            live.append((pos, size, index, opacity*gain))
    for event in sorted(live, key=lambda e: e[0] @ cam.eye):
        dust.raster_puff(color, depth, *event, camera=cam, sprites=sprites)


@lru_cache(None)
def mist(shape, index):
    return vfx.liquid_tex(f"mist{shape}", index, (225, 232, 227))


def breath(animal, cam, tick):
    # Both nostrils release into still air at the same point in the breath clock.
    for j, start in enumerate(BREATHS):
        age = (tick-start)/FPS
        if not 0 <= age < 1.25:
            continue
        u = age/1.25
        size = .4+(.5*animal.length-.4)*min(u/.50, 1.)
        frame = int(np.searchsorted([.52, .77, .93], u))
        for nostril, (i, s, t) in enumerate(animal.nose):
            shape = (j+nostril) % 4
            angle = j*math.pi/2 + nostril*math.pi/4
            right = math.cos(angle)*cam.right + math.sin(angle)*cam.down
            down = -math.sin(angle)*cam.right + math.cos(angle)*cam.down
            tl, across, edge = animal.geometry[start % animal.period][i]
            origin = tl+s*across+t*edge
            horizontal = (origin-animal.pivot("snout1", start)) * [1, 0, 1]
            axis = .5*vfx.unit(horizontal) - math.sin(math.radians(60))*UP
            side = vfx.unit(np.cross(axis, UP))
            pos = origin+axis*(1.5/1.3)*(1-math.exp(-1.3*age))+.20*age*UP
            pos += side*.12*math.sin(4*age+angle)*age
            pos[2] += animal.speed*age  # same tracking-camera drift as dust
            yield pos, size*right, size*down, mist(shape, frame), .35*(1-u**2.4)


def blink_at(tick):
    return next((b for b in BLINKS if b-SWEEP <= tick < b+HOLD+SWEEP), None)


def covered_rows(tick, step):
    """Quantize the eased edge to complete texels at each render sample."""
    blink = blink_at(tick)
    if blink is None:
        return 0
    time = tick + (step+.5)/SUBSTEPS
    if blink <= time < blink+HOLD:
        return 5
    elapsed = min(time-(blink-SWEEP), blink+HOLD+SWEEP-time)
    u = max(0., elapsed/SWEEP)
    # An accelerating quadratic on the way down, reversed on the way up.
    return math.floor(5*u*(2+u)/3)


def star_quads():
    """26.2 SkyRenderer.buildStars, including the SingleThreadedRandomSource stream."""
    seed = 10842 ^ 25214903917

    def bits(n):
        nonlocal seed
        seed = (seed*25214903917+11) & ((1 << 48)-1)
        return seed >> (48-n)

    def next_float():
        return np.float32(bits(24)/(1 << 24))

    for _ in range(1500):
        v = np.array([next_float() for _ in range(3)])*2-1
        size = np.float32(.15)+next_float()*np.float32(.1)
        length2 = v @ v
        if not .010000001 < length2 < 1:
            continue
        centre = v*(100/np.sqrt(length2))
        angle = -np.float32(((bits(26) << 27)+bits(27))/(1 << 53) * np.float32(math.pi)*2.)
        # JOML rotateTowards(-centre, Y).rotateZ(-zRot)
        z = vfx.unit(-centre)
        x = vfx.unit(np.cross(UP, z))
        y = np.cross(z, x)
        r = size*(np.cos(angle)*x+np.sin(angle)*y)
        d = size*(-np.sin(angle)*x+np.cos(angle)*y)
        yield centre + np.array([r-d, r+d, -r+d, -r-d])


def sky_angle(track, period):
    """Day timeline's wrapped segment and EasingType.CubicBezier solver."""
    last, first = track["keyframes"]
    x = (TIME-first["ticks"])/period
    x1, y1, x2, y2 = track["ease"]["cubic_bezier"]

    def sample(t, a, b):
        return t*(3*a*(1-t)**2 + 3*b*t*(1-t) + t*t)

    t = x
    for _ in range(4):
        err = sample(t, x1, x2)-x
        if abs(err) < 1e-5:
            break
        slope = 3*x1*(1-t)**2+6*(x2-x1)*t*(1-t)+3*(1-x2)*t*t
        t -= np.clip(err/slope, -.25, .25)
    return math.radians(first["value"]+(last["value"]-first["value"])*sample(t, y1, y2))


def celestial_rotation(angle):
    # SkyRenderer.renderCelestialBodies: Y(-90 degrees), then local X(angle).
    c, s = math.cos(angle), math.sin(angle)
    return np.array([[0, -s, -c], [0, c, -s], [1, 0, 0]])


def night_sky(cam):
    """One fixed sky at infinity. Only the camera orientation enters the sky rays."""
    with zipfile.ZipFile(CLIENT) as client:
        def data(name):
            return json.loads(client.read(f"data/minecraft/{name}.json"))

        day = data("timeline/day")
        tracks = day["tracks"]
        biome = data("worldgen/biome/snowy_plains")["attributes"]
        world = data("dimension_type/overworld")["attributes"]
        phase = data("timeline/moon")["tracks"]["minecraft:visual/moon_phase"]["keyframes"][0]["value"]
        moon = np.array(Image.open(io.BytesIO(client.read(
            f"assets/minecraft/textures/environment/celestial/moon/{phase}.png"))).convert("RGBA"), float)

    def rgb(value):
        return np.array(list(bytes.fromhex(value[1:])), int)

    def value(key):
        return tracks["minecraft:visual/"+key]

    def colour(key, source):
        keys = value(key)["keyframes"]
        a, b = next((a, b) for a, b in zip(keys, keys[1:]) if a["ticks"] <= TIME < b["ticks"])
        u = (TIME-a["ticks"])/(b["ticks"]-a["ticks"])
        tint = rgb(a["value"])+np.floor((rgb(b["value"])-rgb(a["value"]))*u)
        return rgb(source["minecraft:visual/"+key])*tint//255

    sky = colour("sky_color", biome)
    fog = colour("fog_color", world)
    # AtmosphericFogEnvironment.getBaseColor and setupFog, clear weather, 8 chunks.
    fog_end = 8*16
    fog += np.floor((sky-fog)*(1-(.25+.75*8/32)**.25))
    yaw = math.radians(NORTH_OF_EAST)
    forward = np.array([math.cos(yaw), 0, -math.sin(yaw)])
    right = np.cross(forward, UP)
    pitch = math.asin(cam.eye[1])
    look = forward*math.cos(pitch)-UP*math.sin(pitch)
    axes = np.stack([right, np.cross(look, right), look])
    focal = H/(2*math.tan(math.radians(FOV)/2))
    horizon = cam.origin[1]-1.4*cam.scale/math.cos(pitch)
    principal = np.array([W/2, horizon+focal*math.tan(pitch)])

    def project(points):
        coords = points @ axes.T
        return principal + focal*coords[..., :2]/coords[..., 2:]

    yy, xx = np.mgrid[:int(math.ceil(horizon)), :W]
    sx, sy = (xx+.5-principal[0])/focal, (yy+.5-principal[1])/focal
    rays = np.stack([sx, sy, np.ones_like(sx)], axis=2) @ axes
    # Interpolate sky.vsh's vertex distance over the eight triangles at Y=16.
    dist = 16/np.maximum(1e-8, rays[..., 1])
    dx, dz = abs(rays[..., 0])*dist, abs(rays[..., 2])*dist
    rim = (np.maximum(dx, dz)+(math.sqrt(2)-1)*np.minimum(dx, dz))/512
    mix = np.minimum(1., (16+rim*(math.hypot(512, 16)-16))/fog_end)
    pixels = sky + (fog-sky)*mix[..., None]

    # Invert buildMoonPhases' quad UVs on the local plane at MOON_HEIGHT.
    moon_rot = celestial_rotation(sky_angle(value("moon_angle"), day["period_ticks"]))
    local = rays @ moon_rot
    uv = .5-local[..., [0, 2]]*(100/40)/np.maximum(1e-8, local[..., 1:2])
    hit = (local[..., 1] > 0) & np.all((uv >= 0) & (uv < 1), axis=2)
    u, v = (uv[hit]*moon.shape[1::-1]).astype(int).T
    pixels[hit] += moon[v, u, :3]*(moon[v, u, 3:]/255)
    centre = project(moon_rot[:, 1])

    # STARS uses OVERLAY = SRC_ALPHA, ONE. renderStars supplies brightness for RGBA.
    brightness = next(k["value"] for k in reversed(value("star_brightness")["keyframes"])
                      if k["ticks"] <= TIME)
    stars = np.array(list(star_quads()))
    rot = celestial_rotation(sky_angle(value("star_angle"), day["period_ticks"]))
    visible = 0
    for quad in stars @ rot.T:
        if (quad @ look).min() <= 0:
            continue
        points = project(quad)
        x0, y0 = np.maximum(0, np.floor(points.min(0)).astype(int))
        x1, y1 = np.minimum(pixels.shape[1::-1], np.ceil(points.max(0)).astype(int))
        if x0 >= x1 or y0 >= y1:
            continue
        x = xx[y0:y1, x0:x1]+.5
        y = yy[y0:y1, x0:x1]+.5
        edges = [(b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0])
                 for a, b in zip(points, np.roll(points, -1, axis=0))]
        inside = np.all(np.array(edges)>=0, axis=0) | np.all(np.array(edges)<=0, axis=0)
        pixels[y0:y1, x0:x1][inside] += 255*brightness**2
        visible += int(inside.any())
    info = (centre, len(stars), visible, brightness, sky.astype(int), fog.astype(int))
    print("Sky", info, flush=True)
    return pixels.clip(0, 255).astype(np.float32), info


def setting(args):
    look, colour = eyes.LOOKS[args.eye]
    if colour:
        look += f" {colour} (guess)   /   Pupil {args.pupil}%"
    return f"{look}   /   Opacity {args.opacity}%"


class Scene:
    def __init__(self, animal):
        self.animal = animal
        self.snow, self.dust = snow_and_dust()
        self.dust = [sprite * [*NIGHT, 1] for sprite in self.dust]
        self.events = dust_events(animal)
        self.cam = cam = draft.Camera("side")
        cam.down = -cam.up
        cam.scale = 82
        cam.origin = np.array([598, 540])
        self.sky, self.sky_info = night_sky(cam)
        # Match vfx.quad's viewport to this plate.
        vfx.W, vfx.H = W, H
        xy = cam.project(animal.points.reshape(-1, 3))
        if np.any(xy.min(0) < 0) or np.any(xy.max(0) >= [W, H]):
            raise ValueError("Model outside side frame")
        yy, xx = np.mgrid[:H, :W]
        x, y = (xx+.5-cam.origin[0])/cam.scale, -(yy+.5-cam.origin[1])/cam.scale
        plane = -(x*cam.right[1]+y*cam.up[1])/cam.eye[1]
        ground = plane >= -1.4/cam.eye[1]
        self.horizon = int(np.argmax(ground[:, 0]))
        self.floor = np.where(ground, plane, -np.inf)
        self.tx = np.floor(16*(x*cam.right[0]+y*cam.up[0]+plane*cam.eye[0])).astype(np.int32)
        self.tone = np.random.default_rng(340).uniform(.90, 1., (animal.travel, animal.travel))
        self.tz = 16*(x*cam.right[2]+y*cam.up[2]+plane*cam.eye[2])
        self.cache = {}

    def body(self, k):
        """One geometry/depth pass per distinct walk pose. Keep the eyelid and glow separate."""
        a, cam = self.animal, self.cam
        pose = a.pose(a.clip.sample(k/FPS))
        geometry = a.quads(pose)[0]/a.block
        boxes = pose.corners/a.block
        faces = [Face("", *quad, uv) for quad, uv in zip(geometry, a.uvs)]
        color = np.zeros((H, W, 3), np.float32)
        depth = self.floor.copy()
        for face in faces:
            raster_face(color, depth, cam, face, a.texture, a.ts, layered=True)
        surface = depth > self.floor
        lit = np.rint(color*NIGHT).astype(np.uint8)
        emission = np.full_like(color, -1.)
        row_ids = np.zeros_like(color)
        for i in a.eye_faces:
            raster_face(row_ids, depth, cam, faces[i], a.rows, a.ts, layered=True,
                        unlit=True, write_depth=False)
            raster_face(emission, depth, cam, faces[i], a.glow, a.ts, layered=True,
                        unlit=True, write_depth=False)
            raster_face(color, depth, cam, faces[i], a.lid, a.ts, layered=True, write_depth=False)
        eye = np.nonzero(emission[..., 0] >= 0)
        if not len(eye[0]) or not surface[eye].all():
            raise ValueError(f"No visible eye at tick {k}")
        shut = np.rint(color[eye]*NIGHT).astype(np.uint8)
        lit[eye] = np.rint(lit[eye]*(1-a.opacity)+emission[eye]*a.opacity)
        # clip_draft contact shadows, projected onto the snow.
        heights = boxes[:, :, 1].min(1).clip(0)
        boxes[:, :, 1] = 0
        mask = Image.new("L", (W, H))
        draw = ImageDraw.Draw(mask)
        for i in np.argsort(-heights):
            hull = dust.convex_hull(list(map(tuple, cam.project(boxes[i]))))
            if len(hull) >= 3:
                draw.polygon(hull, fill=int(170*math.exp(-heights[i])))
        radius = .16*cam.scale
        shadow = mask.filter(ImageFilter.GaussianBlur((radius, radius*cam.eye[1])))
        return (surface, lit[surface], depth[surface].astype(np.float32), eye, shut,
                np.asarray(shadow)[self.horizon:].copy(), row_ids[eye][:, 0])

    def frame(self, index, *, mist_enabled=True):
        a, cam = self.animal, self.cam
        k = index % (a.period*SUBSTEPS)
        if k not in self.cache:
            self.cache[k] = self.body(k/SUBSTEPS)
        mask, lit, depths, eye, shut, shadow, rows = self.cache[k]
        tick = index/SUBSTEPS
        covered = covered_rows(*divmod(index, SUBSTEPS))
        depth = self.floor.astype(np.float32)
        depth[mask] = depths
        rgb = np.empty((H, W, 3), np.float32)
        h = self.horizon
        rgb[:h] = self.sky[:h]
        tz = np.floor(self.tz[h:]-16*a.travel*tick/a.frames).astype(np.int32)
        tx = self.tx[h:]
        snow = self.snow[tz % 16, tx % 16].astype(np.float32)
        tile = self.tone[(tz//16) % a.travel, (tx//16) % a.travel]
        snow *= .68*tile[..., None]*(1-.52/255*shadow[..., None])
        rgb[h:] = snow*NIGHT
        rgb[mask] = lit
        if covered:
            hidden = rows <= covered
            rgb[eye[0][hidden], eye[1][hidden]] = shut[hidden]
        draw_dust(rgb, depth, cam, a, self.events, tick, self.dust)
        if mist_enabled:
            for pos, across, down, tex, opacity in breath(a, cam, tick):
                fog = tex.astype(float)
                fog[..., :3] *= NIGHT
                vfx.quad(rgb, depth, cam, pos, across, down, fog, opacity)
        return np.rint(rgb).clip(0, 255).astype(np.uint8)


def encode(scene):
    rate = FPS*SUBSTEPS
    args = ["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo",
            "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(rate), "-i", "pipe:0",
            "-an", "-c:v", "libx264", "-preset", "fast", "-crf", "13", "-pix_fmt", "yuv420p",
            "-maxrate", "11M", "-bufsize", "11M", "-movflags", "+faststart", str(MOVIE)]
    count = scene.animal.frames*SUBSTEPS
    with subprocess.Popen(args, stdin=subprocess.PIPE) as proc:
        for index in range(count):
            frame = scene.frame(index)
            if blink_at(index // SUBSTEPS) is not None:
                # Count uncompressed eye samples, independent of H.264 chroma subsampling.
                eye = scene.cache[index % (scene.animal.period*SUBSTEPS)][3]
                bright = np.count_nonzero(frame[eye].max(axis=1) > 100)
                print("Blink", index, covered_rows(*divmod(index, SUBSTEPS)), bright)
            proc.stdin.write(frame.tobytes())
            if (index+1) % (scene.animal.period*SUBSTEPS) == 0:
                print(f"Side {index+1}/{count}", flush=True)
        proc.stdin.close()
        if proc.wait():
            raise RuntimeError("ffmpeg failed")


def percent(value):
    n = int(value)
    if not 0 <= n <= 100:
        raise argparse.ArgumentTypeError("Use an integer from 0 to 100")
    return n


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--eye", choices="ABC", default="B")
    parser.add_argument("--pupil", type=percent, default=50, help="pupil brightness in percent for B or C")
    parser.add_argument("--opacity", type=percent, default=100, help="eye pass opacity in percent")
    args = parser.parse_args()
    animal = Ember(args)
    OUT.mkdir(parents=True, exist_ok=True)
    scene = Scene(animal)
    encode(scene)
    page(animal, args, scene.sky_info)
    print(OUT)


def page(animal, args, sky_info):
    centre, stars, visible, brightness, sky, fog = sky_info
    holds = ", ".join(f"{b}–{b+HOLD-1}" for b in BLINKS)
    cues = ", ".join(f"{(b-SWEEP)/FPS:.2f} s" for b in BLINKS)
    rows = [
        ("Walk", "Ember move.walk",
         "Adult Ember with the mod’s baked male layers. Five 2.25 s cycles, three interpolated samples per tick. "
         "No runtime leg IK. The clip's feet slide about 0.7–0.9 block per step and the toes sink up to 0.2 block into the snow (artist clip, not changed)."),
        ("Eye", "D355 · D812", setting(args) + ". Full-bright iris, darker pupil and white highlight. "
         "Covered rows lose their glow."),
        ("Blink", "D745 · clip-only spacing",
         f"Three blinks, fully closed at ticks {holds}. For this clip only, blinks occur more often than "
         "D745’s 100–400 ticks between blinks. "
         "D745 (lead, 2026-12-11): the lid sweeps one texel row at a time, closing over 3 ticks with ease-in "
         "and opening over 3 ticks with ease-out around the 3-tick hold. "
         "The five-row edge follows u(2 + u)/3, reversed to open. "
         "A smoother edge than one texel row needs a lid in the model (artist work)."),
        ("Lid", "Placeholder guess", animal.lid_name + ". Each eye uses the adjacent five skin rows on its own face. The Ember skin has no real eyelid layer, so under D745 it does not blink in game until an artist adds one."),
        ("Breath", "Lead’s test · vfx_mockups.py",
         "35 % (lead's test value, 2026-12-11; the roar mock-up start value is 18 %). "
         "Both nostrils exhale together instead of the mouth specified by D500. Start size 0.4 block."),
        ("Rhythm", "F2.3 · D360 · phase guess",
         "Calm cold-biome breaths every 56 ticks starting at tick 12. One extra tick at the loop boundary."),
        ("Mist", "Calm exhale guesses",
         f"60° down, forward and outward at 1.5 blocks/s with 1.3/s drag. Width reaches {animal.length/2:.3f} "
         "block at half life. Life 1.25 s, rise 0.20 blocks/s. Four mist shapes, second nostril offset by one "
         "shape and 45°. Tint (225, 232, 227). The tracking camera leaves the mist behind."),
        ("Dust", "D340 · D357 · D374 proposal, lead decides · D406 · D409 · D410",
         "Snow tint 30% paler. Three puffs × 1.5 for snow, alternating four and five. "
         "Width 0.35–0.60 block, throw 0.30–0.60, rise 0.125–0.25, life up to 1.3 s. "
         "Opacity about 55% to 20%. Contact guesses at ticks 0 and 23 each stride."),
        ("Tracking", "Framing and lighting guesses",
         f"Orthographic side view, 7° down, 82 px/block, snow speed {animal.speed:.3f} blocks/s. "
         "Approximate lightmap (0.28, 0.28, 0.50) with block light 0. Snow shade 0.68 with 90–100% tile variation."),
        ("Night", "26.2 timeline/day.json · KeyframeTrackSampler · EasingType.CubicBezier",
         f"Clear weather at day 0 tick {TIME:,}, held fixed. Moon and stars turn −90° around Y, then by "
         "their timeline angles around X. The 24,000-tick tracks wrap at 6,000 with Bézier controls "
         "(0.362, 0.241, 0.638, 0.759)."),
        ("Moon", "MoonPhase · timeline/moon.json · SkyRenderer.buildMoonPhases and renderMoon",
         f"Phase 0, full_moon.png from the 26.2 client celestial atlas. Half-size 20 at height 100. "
         f"Centre ({centre[0]:.1f}, {centre[1]:.1f}) px from the upper left."),
        ("Stars", "SkyRenderer.buildStars · SingleThreadedRandomSource · BitRandomSource",
         f"Seed 10842. Of 1,500 candidates, {stars} pass the squared-radius test (0.010000001 to 1). "
         f"Randomly rotated quads at distance 100 with half-sizes 0.15–0.25. {visible} project into the sky before occlusion."),
        ("Brightness", "timeline/day.json · SkyRenderer.renderStars · stars.fsh · RenderPipelines",
         f"Star RGBA multiplier {brightness}. OVERLAY adds source RGB × alpha. The clear moon has multiplier 1."),
        ("Sky", "snowy_plains.json · timeline/day.json · AtmosphericFogEnvironment · sky.vsh and sky.fsh",
         f"Snowy plains #7fa1ff multiplied by the night track gives RGB {tuple(sky)}. "
         f"Overworld fog blends toward RGB {tuple(fog)} at the horizon. Clear 8-chunk view distance is a guess."),
        ("Sky camera", "Composition guesses · SkyRenderer.buildSkyDisc",
         f"Static perspective sky at infinity, {FOV}° vertical field of view, {NORTH_OF_EAST}° north of east. "
         "The sky disc uses height 16 and radius 512. Its horizon aligns with the snow. Camera travel never scrolls the sky."),
    ]
    table = "".join(f"<tr><th>{name}</th><td>{value}</td><td>{source}</td></tr>" for name, source, value in rows)
    video = base64.b64encode(MOVIE.read_bytes()).decode("ascii")
    content = f"""<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Ember T. rex · Night walk</title>
<style>
*{{box-sizing:border-box}}body{{background:#090f18;color:{WHITE};font:16px/1.5 system-ui;margin:auto;max-width:1192px;padding:20px}}
video{{display:block;width:100%;background:#000}}th,summary,small{{color:{GOLD}}}
small{{letter-spacing:.12em}}h1{{font-size:clamp(26px,4vw,40px);margin:4px 0 14px;letter-spacing:-.04em}}
p{{margin:12px 0;color:#bbcada}}summary{{cursor:pointer;font-weight:600;padding:12px 0}}
table{{border-collapse:collapse;text-align:left}}th,td{{vertical-align:top;padding:10px;border-top:1px solid #354252}}
td:last-child{{width:26%;color:#bbcada}}@media(max-width:660px){{body{{padding:10px}}th,td,td:last-child{{display:block;width:100%}}td{{border:none;padding-top:0}}}}
</style><small>PROJECT NUBLAR &nbsp; / &nbsp; 60 FPS &nbsp; / &nbsp; 11.25 S</small>
<h1>Ember T. rex · Night walk</h1>
<video controls muted autoplay loop playsinline aria-label="Ember walking on snow under a full moon"
src="data:video/mp4;base64,{video}"></video>
<p>Watch the three blinks at {cues} · {animal.lid_name}</p>
<details><summary>Render values and sources</summary>
<table><thead><tr><th>Part</th><th>Value</th><th>Source</th></tr></thead><tbody>{table}</tbody></table></details></html>"""
    if len(content.encode("utf-8")) >= 25_000_000:
        raise ValueError("Embedded page exceeds the phone size limit")
    (OUT / "ember_walk_night.html").write_text(content, encoding="utf-8")


if __name__ == "__main__":
    main()
