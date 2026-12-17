"""Render a draft GeckoLib dinosaur clip from the repository root.

python tools/concept-render/clip_draft.py SPECIES ANIMATION.json CLIP --out PREFIX
    [--from-clip NAME[@SECONDS]] [--no-inherit] [--ground sand|dirt|grass]
    [--dust EVENTS.json] [--views side,front34,top] [--fps 20] [--sheet-fps 6] [--hold 1.0]

A from-clip pose is held before the draft. Unkeyed local channels keep that pose
throughout the draft. A keyed channel replaces its entire held value.
--no-inherit keeps the opening hold and uses the model bind pose for missing channels.
The final hold freezes the last image. Output times are draft seconds.
"""
import argparse
import json
import math
import random
import shutil
import subprocess
import sys
from uuid import uuid4
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

sys.dont_write_bytecode = True
import dust_trail as dust

ASSETS = Path(__file__).resolve().parents[2] / dust.ASSETS
ADULT = dict(tyrannosaurus_rex=1., velociraptor=.6, dilophosaurus=.84,
             triceratops=1.32, brachiosaurus=1.61, gallimimus=1.)
ANGLES = dict(side=(0, 7), front34=(52, 14), top=(0, 90))
GROUNDS = {**dust.GROUNDS, "dirt": (dust.GROUNDS["grass"][0],) * 2}
CHANNELS = ("rotation", "position", "scale")
W, H = 720, 480
PRE = -1.


def number(value, where):
    if type(value) not in (int, float) or not math.isfinite(value):
        raise ValueError(f"{where}: expected a finite number, got {value!r} (Molang is unsupported)")
    return value


def vector(value, length, where):
    if not isinstance(value, list) or len(value) != length:
        raise ValueError(f"{where}: expected {length} numbers, got {value!r}")
    return [number(x, where) for x in value]


def validate_key(key, where):
    if isinstance(key, dict):
        values = set(key).intersection(("pre", "vector", "post"))
        if not values:
            raise ValueError(f"{where}: missing pre, vector or post")
        for name in values:
            validate_key(key[name], f"{where}.{name}")
    elif isinstance(key, list):
        vector(key, 3, where)
    else:
        number(key, where)


class Clip:
    def __init__(self, path, name, rig):
        animations = json.loads(path.read_text(encoding="utf-8-sig"))["animations"]
        if name not in animations:
            raise ValueError(f"{path}: no clip {name!r}; available: {', '.join(animations)}")
        clip = animations[name]
        self.tracks = {}
        self.last_key = 0.
        for bone, channels in clip.get("bones", {}).items():
            if bone not in rig.index:
                raise ValueError(f"{name}: unknown bone {bone!r} for {rig.species}")
            for prop, channel in channels.items():
                if prop not in CHANNELS:
                    continue
                where = f"{name}.{bone}.{prop}"
                keyed = isinstance(channel, dict) and not {"pre", "post", "vector"}.intersection(channel)
                keys = channel.items() if keyed else [(0, channel)]
                if not keys:
                    raise ValueError(f"{where}: empty track")
                for time, key in keys:
                    t = number(float(time), f"{where} key time")
                    if t < 0:
                        raise ValueError(f"{where}: negative key time {t}")
                    self.last_key = max(t, self.last_key)
                    validate_key(key, f"{where}@{t:g}")
                self.tracks[rig.index[bone], prop] = dust.bake_track(channel)
        self.length = number(clip.get("animation_length", self.last_key), f"{name}.animation_length")
        if self.length < 0:
            raise ValueError(f"{name}: negative animation_length")

    def sample(self, time, base=None):
        pose = dict(base or {})
        for key, track in self.tracks.items():
            pose[key] = dust.gecko_sample(track, time)
        return pose


@dataclass
class Pose:
    matrices: np.ndarray
    corners: np.ndarray


class Model:
    def __init__(self, species):
        self.species = species
        self.block = 16 / ADULT[species]
        path = ASSETS / f"geckolib/models/entity/{species}.geo.json"
        geo = json.loads(path.read_text())["minecraft:geometry"][0]
        bones = geo["bones"]
        self.names = [b["name"] for b in bones]
        self.index = {n: i for i, n in enumerate(self.names)}
        self.parents = [self.index.get(b.get("parent"), -1) for b in bones]
        self.pivots = np.array([b.get("pivot", [0, 0, 0]) for b in bones]) * [-1, 1, 1]
        self.rest = np.array([b.get("rotation", [0, 0, 0]) for b in bones])
        with Image.open(ASSETS / f"textures/entity/{species}/male/{species}.png") as im:
            self.texture = np.array(im.convert("RGBA"))
        self.ts = self.texture.shape[1] / geo["description"]["texture_width"]
        owners, corners, face_bones, faces, self.uvs, self.cube_names = [], [], [], [], [], []
        for i, b in enumerate(bones):
            for j, cube in enumerate(b.get("cubes", [])):
                quads, points = dust.cube_faces(cube)
                self.cube_names.append(f"{b['name']}[{j}]")
                owners.append(i)
                corners.append(points)
                for tl, right, down, uv in quads:
                    faces.append([tl, right, down])
                    face_bones.append(i)
                    self.uvs.append(uv)
        self.owners, self.corners = np.array(owners), np.array(corners)
        self.face_bones, self.faces = np.array(face_bones), np.array(faces)
        self.feet = {n: self.owners == i for i, n in enumerate(self.names)
                     if (n.lower().startswith("foot") or n in ("toeLeft", "toeRight"))
                     and i in self.owners}
        self.bind = self.pose({})
        self.floor = min(self.bind.corners[mask, :, 1].min() for mask in self.feet.values())

    def pose(self, channels):
        mats = np.empty((len(self.names), 4, 4))
        for i, parent in enumerate(self.parents):
            local = dust.local_matrix(self.pivots[i], self.rest[i],
                                      *(channels.get((i, prop)) for prop in CHANNELS))
            mats[i] = mats[parent] @ local if parent >= 0 else local
        m = mats[self.owners]
        return Pose(mats, self.corners @ m[:, :3, :3].transpose(0, 2, 1) + m[:, None, :3, 3])

    def quads(self, pose):
        m = pose.matrices[self.face_bones]
        faces = self.faces @ m[:, :3, :3].transpose(0, 2, 1)
        faces[:, 0] += m[:, :3, 3]
        normals = np.cross(faces[:, 2], faces[:, 1])
        normals /= np.maximum(np.linalg.norm(normals, axis=1, keepdims=True), 1e-15)
        shade = np.minimum(1, .4 + .6 * (np.maximum(0, normals @ dust.L0) + np.maximum(0, normals @ dust.L1)))
        return faces, normals, shade


@dataclass
class Puff:
    time: float
    life: float
    start: np.ndarray
    travel: np.ndarray
    size: float

    def sample(self, t):
        age = (t - self.time) / self.life
        if 0 <= age < 1:
            return self.start + age * self.travel, self.size, int(4 * age), .55 - .35 * age


def load_events(path, model, pose_at, length):
    events = json.loads(path.read_text(encoding="utf-8-sig")) if path else []
    if not isinstance(events, list):
        raise ValueError("Dust JSON must be a list of events")
    puffs, notes = [], []
    rng = random.Random(340)
    for i, event in enumerate(events):
        try:
            t, life, spread = [number(event[k], k) for k in ("t", "life", "spread")]
            count = event["count"]
            if not 0 <= t <= length or life <= 0 or spread < 0 or type(count) != int or count < 1:
                raise ValueError("expected t in clip, positive life and count, nonnegative spread")
            size, rise = [vector(event[k], 2, k) for k in ("size", "rise")]
            if not 0 < size[0] <= size[1] or not 0 <= rise[0] <= rise[1]:
                raise ValueError("expected increasing size (>0) and rise (>=0) ranges")
            throw = vector(event.get("throw", [0, 0]), 2, "throw")
            if ("bone" in event) == ("at" in event):
                raise ValueError("supply exactly one bone or at")
            if "bone" in event:
                bone = model.index[event["bone"]]
                m = pose_at(t).matrices[bone]
                origin = m[:3, :3] @ model.pivots[bone] + m[:3, 3]
                origin[1] = model.floor
            else:
                origin = np.array(vector(event["at"], 3, "at")) * model.block
                origin[1] += model.floor
            source = event["source"]
            if not isinstance(source, str) or not (source == "guess" or source.startswith("plan ")):
                raise ValueError("source must be 'guess' or a plan reference such as 'plan D404'")
            notes.append(f"Dust event {i} at {t:g} s: {source}; {json.dumps(event)}")
            for _ in range(count):
                width = rng.uniform(*size) * model.block
                start = origin + np.array([rng.uniform(-spread, spread), 0, rng.uniform(-spread, spread)]) * model.block
                start[1] += width / 2
                travel = np.array([throw[0], rng.uniform(*rise), throw[1]]) * model.block
                puffs.append(Puff(t, life, start, travel, width))
        except (KeyError, ValueError, TypeError) as exc:
            raise ValueError(f"Dust event {i}: {exc}") from exc
    return puffs, notes


class Camera:
    def __init__(self, view):
        yaw, pitch = np.radians(ANGLES[view])
        self.eye = np.array([math.cos(pitch)*math.cos(yaw), math.sin(pitch), -math.cos(pitch)*math.sin(yaw)])
        self.right = np.cross(-self.eye, [0., 1., 0.])
        self.right /= np.linalg.norm(self.right)
        self.up = np.cross(self.right, -self.eye)
        self.axes = np.stack([self.right, -self.up])

    def project(self, points):
        return points @ self.axes.T * self.scale + self.origin

    def fit(self, model, bounds, scale, ground, far_depth):
        self.scale = scale
        self.origin = np.array([W/2, H/2+5]) - scale * np.mean(bounds, axis=0)
        self.raster = (scale, self.right, self.up, self.eye, self.origin, model.texture, model.ts)
        yy, xx = np.mgrid[:H, :W]
        x, y = (xx+.5-self.origin[0])/scale, -(yy+.5-self.origin[1])/scale
        self.depth = (model.floor-x*self.right[1]-y*self.up[1])/self.eye[1]
        gx = x*self.right[0]+y*self.up[0]+self.depth*self.eye[0]
        gz = x*self.right[2]+y*self.up[2]+self.depth*self.eye[2]
        tile = (np.floor(gx/model.block)+np.floor(gz/model.block)) % 2
        self.background = np.array(GROUNDS[ground][1]) * (1.-.035*tile[..., None])
        # Leave sky above the far edge of the measuring plane.
        sky = self.depth < far_depth - model.block*6
        if self.eye[1] < .99:
            self.background[sky] = (178, 202, 214)
            self.depth[sky] = -np.inf

    def draw(self, model, pose, geometry, puffs, sprites):
        corners = pose.corners.copy()
        height = corners[:, :, 1].min(axis=1) - model.floor
        corners[:, :, 1] = model.floor
        footprints = self.project(corners)
        mask = Image.new("L", (W, H))
        draw = ImageDraw.Draw(mask)
        for index in np.argsort(-height):
            hull = dust.convex_hull(list(map(tuple, footprints[index])))
            if len(hull) >= 3:
                draw.polygon(hull, fill=int(170*math.exp(-max(0, height[index])/model.block)))
        radius = .16*model.block*self.scale
        shadow = mask.filter(ImageFilter.GaussianBlur((radius, max(1, radius*self.eye[1]))))
        color = self.background * (1.-.52*np.asarray(shadow, float)[..., None]/255)
        depth = self.depth.copy()
        faces, normals, shades = geometry
        for i in np.flatnonzero(normals @ self.eye > 1e-9):
            dust.raster_face(color, depth, *faces[i], model.uvs[i], shades[i], camera=self)
        for puff in sorted(puffs, key=lambda p: p[0] @ self.eye):
            dust.raster_puff(color, depth, *puff, camera=self, sprites=sprites)
        return Image.fromarray(color.astype(np.uint8))


def times(length, rate):
    return [i/rate for i in range(math.ceil(length*rate)) if i/rate < length] + [length]


def fit_cameras(views, model, samples, pose_at, puffs, ground):
    cameras = {v: Camera(v) for v in views}
    bounds = {v: np.array([[np.inf, np.inf], [-np.inf, -np.inf]]) for v in views}
    far_depth = dict.fromkeys(views, np.inf)
    for t in samples:
        points = pose_at(t).corners.reshape(-1, 3)
        for view, cam in cameras.items():
            xy = points @ cam.axes.T
            # Include the ground directly under the entire moving animal.
            floor_depth = points[:, [0, 2]] @ cam.eye[[0, 2]] + model.floor*cam.eye[1]
            far_depth[view] = min(far_depth[view], floor_depth.min())
            low, high = xy.min(0), xy.max(0)
            for puff in puffs:
                if (p := puff.sample(t)) is not None:
                    center = p[0] @ cam.axes.T
                    far_depth[view] = min(far_depth[view], p[0] @ cam.eye - p[1])
                    low = np.minimum(low, center - p[1]/2)
                    high = np.maximum(high, center + p[1]/2)
            b = bounds[view]
            b[0], b[1] = np.minimum(b[0], low), np.maximum(b[1], high)
    scale = min(np.min(np.array([W-64, H-80])/np.maximum(b[1]-b[0], .01)) for b in bounds.values())
    for view, cam in cameras.items():
        cam.fit(model, bounds[view], scale, ground, far_depth[view])
    return cameras


def cube_gaps(corners, pairs):
    """Largest separating-axis clearance of two cuboids, in model pixels."""
    a, b = corners[pairs[:, 0]], corners[pairs[:, 1]]
    ea, eb = [v[:, [4, 2, 1]] - v[:, :1] for v in (a, b)]
    axes = np.concatenate([np.cross(ea, np.roll(ea, 1, axis=1)), np.cross(eb, np.roll(eb, 1, axis=1)),
                           np.cross(ea[:, :, None], eb[:, None, :]).reshape(len(a), 9, 3)], axis=1)
    axes /= np.maximum(1e-12, np.linalg.norm(axes, axis=2, keepdims=True))
    pa, pb = [v @ axes.transpose(0, 2, 1) for v in (a, b)]
    gaps = np.maximum(pa.min(1)-pb.max(1), pb.min(1)-pa.max(1))
    return np.maximum(0, gaps.max(1))


def checks(path, model, clip, base, notes):
    ticks = times(clip.length, 20)
    pairs = np.array([(i, j) for j, child in enumerate(model.owners)
                      for i in np.flatnonzero(model.owners == model.parents[child])], dtype=int).reshape(-1, 2)
    rest_gaps = cube_gaps(model.bind.corners, pairs)
    gaps, gap_times = np.zeros(len(pairs)), np.zeros(len(pairs))
    pops, pop_times = np.zeros(len(model.names)), np.zeros(len(model.names))
    previous = None
    minimum = (np.inf, 0., "")
    rows = []
    for t in ticks:
        ch = clip.sample(t, base)
        pose = model.pose(ch)
        y = pose.corners[:, :, 1] - model.floor
        lowest = np.unravel_index(y.argmin(), y.shape)
        lowest_bone = model.names[model.owners[lowest[0]]]
        minimum = min(minimum, (y[lowest], t, lowest_bone))
        row = [f"{t:.5f}", f"{y[lowest]:.5f}", lowest_bone]
        rotation = np.array([ch.get((i, "rotation"), [0, 0, 0]) for i in range(len(pops))])
        for mask in model.feet.values():
            now = pose.corners[mask].reshape(-1, 3)
            drift = "-"
            if previous is not None:
                old = previous.corners[mask].reshape(-1, 3)
                if all(abs(p[:, 1].min()-model.floor) <= .5 for p in (old, now)):
                    # Track the same material point across the interval.
                    contact = old[:, 1] <= old[:, 1].min()+.5
                    drift = f"{np.linalg.norm((now-old)[contact].mean(0)[[0, 2]]):.5f}"
            row.append(drift)
        rows.append("\t".join(row))
        if previous is None:
            first = pose.matrices
        else:
            change = np.abs(rotation - previous_rotation).max(1)
            pop_times[change > pops] = t
            pops = np.maximum(pops, change)
        opened = cube_gaps(pose.corners, pairs)-rest_gaps
        gap_times[opened > gaps] = t
        gaps = np.maximum(gaps, opened)
        previous, previous_rotation = pose, rotation
    match = np.allclose(first, pose.matrices, rtol=0, atol=1e-6)
    lines = [f"{model.species} / length {clip.length:g} s / model px / 20 Hz, including exact endpoint",
             f"Ground Y = {model.floor:.6f} model px (lowest bind-pose foot).",
             f"Lowest sampled corner: {minimum[0]:.5f} px at {minimum[1]:.5f} s, {minimum[2]}.",
             "Foot slide = horizontal contact-point displacement per interval, both soles within +/-0.5 px; '-' = no interval.",
             f"First and last bone transforms match (absolute tolerance 1e-6): {bool(match)}",
             *notes, "", "\t".join(["time_s", "lowest_px", "bone", *model.feet]), *rows,
             "", "Largest absolute local Euler component change per sampled tick (deg)\nbone\tdegrees\tending_s"]
    lines.extend(f"{name}\t{p:.5f}\t{t:.5f}" for name, p, t in zip(model.names, pops, pop_times))
    lines.append("\nLargest additional separating-axis gap over bind pose (px, lower bound on cube distance)"
                 "\nparent_cube\tchild_cube\tgap_px\tending_s")
    lines.extend(f"{model.cube_names[i]}\t{model.cube_names[j]}\t{g:.5f}\t{t:.5f}"
                 for (i, j), g, t in zip(pairs, gaps, gap_times))
    path.write_text("\n".join(lines)+"\n", encoding="utf-8")

def labeled(image, label, size):
    draw = ImageDraw.Draw(image)
    font = ImageFont.load_default(size=size)
    x0, y0, x1, y1 = draw.textbbox((8, 5), label, font=font)
    draw.rectangle((4, 3, x1+5, y1+4), fill=(31, 38, 40))
    draw.text((8, 5), label, font=font, fill="white")
    return image


def render(args):
    model = Model(args.species)
    clip = Clip(args.animation, args.clip_name, model)
    held, description = {}, []
    if args.from_clip:
        name, sep, stamp = args.from_clip.partition("@")
        source = Clip(ASSETS / f"geckolib/animations/entity/{args.species}.animation.json", name, model)
        if sep:
            t = number(float(stamp), "--from-clip seconds")
            if not 0 <= t <= max(source.length, source.last_key):
                raise ValueError(f"--from-clip time outside {name} (0..{max(source.length, source.last_key):g} s)")
        else:
            # The post part of a Gecko key is baked one epsilon after its nominal timestamp.
            t = max((track[0][-1] for track in source.tracks.values()), default=0.)
        held = source.sample(t)
        held_label = f"{name}  {t:.3f} s (hold)"
        description.append(f"Opening pose {name}@{t:g} s; inherit unkeyed channels = {not args.no_inherit}")
    base = {} if args.no_inherit else held

    def pose_at(t):
        return model.pose(held if t == PRE else clip.sample(t, base))

    puffs, notes = load_events(args.dust, model, pose_at, clip.length)
    if puffs:
        notes.append("D340: four sprite ages, tint 30% paler, opacity 55% to 20%. "
                     "Guess: uniform spread and size/rise sampling, straight-line travel.")
    view_names = args.views.split(",")
    if len(set(view_names)) != len(view_names) or any(v not in ANGLES for v in view_names):
        raise ValueError("--views expects distinct names from side,front34,top")
    video = times(clip.length, args.fps)
    counts = dict.fromkeys(video, 1)
    counts[clip.length] = max(1, math.ceil(args.hold*args.fps))
    if args.from_clip and args.hold > 0:
        counts[PRE] = math.ceil(args.hold*args.fps)
    sheet = times(clip.length, args.sheet_fps)
    sheet_slots = {t: i for i, t in enumerate(sheet)}
    samples = sorted(set(counts) | set(sheet))
    cameras = fit_cameras(dict.fromkeys([*view_names, "side", "front34"]), model,
                          sorted(set(samples) | set(times(clip.length, 20))), pose_at, puffs, args.ground)
    sprites = []
    if puffs:
        tint = np.array(GROUNDS[args.ground][0])
        tint = tint+(255-tint)*dust.PALE
        for k in range(4):
            with Image.open(ASSETS / f"textures/particle/dust_{k}.png") as im:
                a = np.array(im.convert("RGBA"))
            sprites.append(np.dstack([a[..., :1]/255*tint, a[..., 3]/255]))
    sheets = {v: Image.new("RGB", (6*W, math.ceil(len(sheet)/6)*H), (38, 44, 45))
              for v in ("side", "front34")}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    # Same filesystem as the destination. An interrupted render leaves the previous files intact.
    tmp = args.out.parent / f".clip-{uuid4().hex}"
    tmp.mkdir()
    try:
        checks(tmp/"_checks.txt", model, clip, base, description + notes)
        command = [args.ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo",
                   "-pix_fmt", "rgb24", "-video_size", f"{W*len(view_names)}x{H}", "-framerate", str(args.fps),
                   "-i", "pipe:0", "-an", "-c:v", "libx264", "-threads", "2", "-pix_fmt", "yuv420p", "-crf", "17",
                   "-movflags", "+faststart", "-f", "mp4", str(tmp/".mp4"),
                   "-an", "-c:v", "libwebp_anim", "-threads", "2", "-quality", "82", "-compression_level", "3",
                   "-loop", "0", "-f", "webp", str(tmp/".webp")]
        print(f"Rendering {args.species} / {args.clip_name} ({len(video)} clip frames, {', '.join(view_names)})",
              flush=True)
        with subprocess.Popen(command, stdin=subprocess.PIPE) as encoder:
            try:
                for t in samples:
                    pose = pose_at(t)
                    geometry = model.quads(pose)
                    live = [p for puff in puffs if (p := puff.sample(t)) is not None]
                    strip = Image.new("RGB", (W*len(view_names), H)) if t in counts else None
                    for view, camera in cameras.items():
                        on_sheet = t in sheet_slots and view in sheets
                        on_video = strip is not None and view in view_names
                        if not (on_sheet or on_video):
                            continue
                        image = camera.draw(model, pose, geometry, live, sprites)
                        stamp = held_label if t == PRE else f"{t:.3f} s"
                        if on_sheet:
                            i = sheet_slots[t]
                            tile = labeled(image.copy(), stamp, 24)
                            sheets[view].paste(tile, (i%6*W, i//6*H))
                        if on_video:
                            strip.paste(labeled(image, f"{view}   {stamp}", 18), (W*view_names.index(view), 0))
                    if strip is not None:
                        data = strip.tobytes()
                        for _ in range(counts[t]):
                            encoder.stdin.write(data)
                encoder.stdin.close()
                if encoder.wait():
                    raise ValueError(f"ffmpeg exited with status {encoder.returncode}")
            except BaseException:
                encoder.kill()
                raise
        for view, image in sheets.items():
            image.save(tmp/("_sheet.png" if view == "side" else "_sheet_front34.png"))
        for artifact in tmp.iterdir():
            artifact.replace(args.out.parent / (args.out.name + artifact.name))
    finally:
        shutil.rmtree(tmp)
    print(f"Wrote {args.out} (.mp4, .webp, _sheet.png, _sheet_front34.png, _checks.txt)", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("species", choices=ADULT)
    parser.add_argument("animation", type=Path)
    parser.add_argument("clip_name")
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--from-clip")
    parser.add_argument("--no-inherit", action="store_true")
    parser.add_argument("--ground", choices=GROUNDS, default="sand")
    parser.add_argument("--dust", type=Path)
    parser.add_argument("--views", default="side,front34,top")
    parser.add_argument("--fps", type=int, default=20)
    parser.add_argument("--sheet-fps", type=int, default=6)
    parser.add_argument("--hold", type=float, default=1.)
    args = parser.parse_args()
    if min(args.fps, args.sheet_fps) <= 0 or not math.isfinite(args.hold) or args.hold < 0:
        parser.error("frame rates must be positive; hold must be finite and nonnegative")
    args.ffmpeg = shutil.which("ffmpeg")
    if not args.ffmpeg:
        parser.error("ffmpeg is required on PATH to write MP4 and animated WebP")
    try:
        render(args)
    except (ValueError, KeyError, OSError, TypeError) as exc:
        parser.exit(2, f"clip_draft: {exc}\n")


if __name__ == "__main__":
    main()
