"""Render the D485 wound concept using Project Nublar's geometry and original PNGs.

Run from the repository root with Python, NumPy and Pillow:
    python tools/concept-render/wound_decals.py

The camera, texture sampling, cube geometry and pose conventions follow dust_trail.py.
The texture pass runs at output resolution so no smoothing mixes adjacent texels.
"""
import json
import math
import re
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ASSETS = Path("common/src/main/resources/assets/projectnublar")
DECALS = Path(r"C:\Users\kgumm\Documents\Minecraft Modding\ProjectNublar-Assets\assets\dinosaurs\_common\textures")
OUTPUT = Path("build/concept-render/wounds")
W, H = 1000, 560
BACKGROUND = 226
TIME = 0.5
LEFT = np.array([-1., 0., 0.])
FACE_ORDER = ("north", "south", "east", "west", "up", "down")
L0 = np.array([0.2, 1.0, -0.7]) / np.linalg.norm([0.2, 1.0, -0.7])
L1 = np.array([-0.2, 1.0, 0.7]) / np.linalg.norm([-0.2, 1.0, 0.7])

# Copied from dust_trail.py, which starts a run-clip scene at import time.


def sample(keys, t):
    if keys is None:
        return None
    if len(keys) == 1 or t <= keys[0][0]:
        return np.array(keys[0][1])
    if t >= keys[-1][0]:
        return np.array(keys[-1][1])
    for i in range(len(keys) - 1):
        t0, v0 = keys[i]
        t1, v1 = keys[i + 1]
        if t0 <= t <= t1:
            s = (t - t0) / (t1 - t0) if t1 > t0 else 0
            p0 = np.array(keys[i - 1][1] if i > 0 else v0)
            p3 = np.array(keys[i + 2][1] if i + 2 < len(keys) else v1)
            a, b = np.array(v0), np.array(v1)
            return 0.5 * (2 * a + (-p0 + b) * s + (2 * p0 - 5 * a + 4 * b - p3) * s * s
                          + (-p0 + 3 * a - 3 * b + p3) * s ** 3)
    return np.array(keys[-1][1])


def rot_matrix(deg):
    x, y, z = np.radians(deg)
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def affine(r, t):
    m = np.eye(4)
    m[:3, :3] = r
    m[:3, 3] = t
    return m


def cube_faces(cu, *, legacy_box_uv=False):
    """Faces as (top-left corner, right edge, down edge, UV rect) and the 8 corners, in bone space."""
    ox, oy, oz = cu["origin"]
    sx, sy, sz = cu["size"]
    inf = cu.get("inflate", 0)
    x0, x1 = -(ox + sx) - inf, -ox + inf
    y0, y1 = oy - inf, oy + sy + inf
    z0, z1 = oz - inf, oz + sz + inf
    per_face = cu["uv"] if isinstance(cu["uv"], dict) else None
    u, v = (0, 0) if per_face else cu["uv"]
    # GeometryUvPair.bakeQuad floors the box-net dimensions, never the vertices.
    if not legacy_box_uv and per_face is None:
        sx, sy, sz = map(math.floor,(sx,sy,sz))
    # Blockbench box UV: (u, v, width, height); negative = flipped.
    rects = {
        "east": (u, v + sz, sz, sy), "north": (u + sz, v + sz, sx, sy),
        "west": (u + sz + sx, v + sz, sz, sy), "south": (u + 2 * sz + sx, v + sz, sx, sy),
        "up": (u + sz + sx, v + sz, -sx, -sz), "down": (u + sz + 2 * sx, v, -sx, sz),
    }
    if per_face:
        # Bedrock per-face UV (uv, uv_size). It equals the box rects above, except that up and down
        # are flipped on both axes. A face that the cube leaves out is not drawn.
        rects = {}
        for name, face in per_face.items():
            (fu, fv), (fw, fh) = face["uv"], face["uv_size"]
            rects[name] = (fu + fw, fv + fh, -fw, -fh) if name in ("up", "down") else (fu, fv, fw, fh)
    elif cu.get("mirror"):
        rects = {k: (a + w, b, -w, h) for k, (a, b, w, h) in rects.items()}
        rects["east"], rects["west"] = rects["west"], rects["east"]
    geom = {
        "north": ((x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)),
        "south": ((x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)),
        "east": ((x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)),
        "west": ((x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)),
        "up": ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)),
        "down": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1)),
    }
    corners = [np.array([x, y, z]) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
    faces = [(np.array(geom[f][0], float), np.array(geom[f][1], float), np.array(geom[f][2], float), rects[f])
             for f in geom if f in rects]
    if cu.get("rotation"):  # cube rotated on its own pivot (Brachiosaurus tail1)
        px, py, pz = cu.get("pivot", [0, 0, 0])
        piv = np.array([-px, py, pz], float)
        rx, ry, rz = cu["rotation"]
        r = rot_matrix([-rx, -ry, rz])
        faces = [(r @ (tl - piv) + piv, r @ re, r @ de, rect) for tl, re, de, rect in faces]
        corners = [r @ (c - piv) + piv for c in corners]
    return faces, corners


def convex_hull(pts):
    pts = sorted(set(pts))
    if len(pts) < 3:
        return pts

    def cross(o, a, b):
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])

    lo, hi = [], []
    for p in pts:
        while len(lo) >= 2 and cross(lo[-2], lo[-1], p) <= 0:
            lo.pop()
        lo.append(p)
    for p in reversed(pts):
        while len(hi) >= 2 and cross(hi[-2], hi[-1], p) <= 0:
            hi.pop()
        hi.append(p)
    return lo[:-1] + hi[:-1]


def vector(key):
    """Read the two idle clips' numeric vectors and degree-based Molang cosines."""
    while isinstance(key, dict):
        key = key["post"] if "post" in key else key["vector"]
    values = []
    for value in key:
        if isinstance(value, str):
            match = re.fullmatch(r"math\.cos\(query\.life_time\s*\*\s*(\d+)([+-]\d+)?\)\*([-\d.]+)", value)
            if not match:
                raise ValueError(f"Unsupported idle expression: {value}")
            speed, phase, amplitude = match.groups()
            value = float(amplitude) * math.cos(math.radians(float(speed) * TIME + float(phase or 0)))
        values.append(value)
    return np.array(values, float)


def channel(ch, default):
    if ch is None:
        return np.array(default)
    if isinstance(ch, list) or "vector" in ch or "post" in ch:
        return vector(ch)
    keys = sorted((float(t), vector(v)) for t, v in ch.items())
    return sample(keys, TIME)


SECTION_ROOTS = {
    "hips": "torso", "neck1": "neck", "head": "head", "tail1": "tail", "tailLower": "tail",
    "thighLeft": "legs", "thighRight": "legs", "legUpperRight": "legs",
}


@dataclass
class Face:
    name: str
    corner: np.ndarray
    right: np.ndarray
    down: np.ndarray
    uv: tuple

    @property
    def normal(self):
        normal = np.cross(self.down, self.right)
        return normal / np.linalg.norm(normal)

    def point(self, u, v):
        return self.corner + self.right * u + self.down * v

    def nearest_uv(self, point):
        delta = point - self.corner
        return np.clip([delta @ edge / (edge @ edge) for edge in (self.right, self.down)], 0, 1)


@dataclass
class Cube:
    bone: str
    index: int
    section: str
    faces: list
    corners: np.ndarray
    mirror: bool
    lift: float


def load_model(species):
    geo = json.loads((ASSETS / f"geckolib/models/entity/{species}.geo.json").read_text())["minecraft:geometry"][0]
    clips = json.loads((ASSETS / f"geckolib/animations/entity/{species}.animation.json").read_text())
    idle = clips["animations"]["misc.idle"]["bones"]
    with Image.open(ASSETS / f"textures/entity/{species}/male/{species}.png") as im:
        texture = np.array(im.convert("RGBA"))
    ts = texture.shape[1] / geo["description"]["texture_width"]
    bones = {b["name"]: b for b in geo["bones"]}
    poses = {}

    def pose(name):
        if name in poses:
            return poses[name]
        b = bones[name]
        parent, section = pose(b["parent"]) if "parent" in b else (np.eye(4), None)
        section = SECTION_ROOTS.get(name, section)
        channels = idle.get(name, {})
        pivot = np.array(b["pivot"]) * [-1, 1, 1]
        rotation = channel(channels.get("rotation"), [0, 0, 0]) + b.get("rotation", [0, 0, 0])
        shift = channel(channels.get("position"), [0, 0, 0]) * [-1, 1, 1]
        scale = channel(channels.get("scale"), [1, 1, 1])
        linear = rot_matrix(rotation * [-1, -1, 1]) @ np.diag(scale)
        matrix = parent @ affine(linear, pivot + shift - linear @ pivot)
        poses[name] = matrix, section
        return poses[name]

    cubes = []
    for name, bone in bones.items():
        matrix, section = pose(name)
        linear, offset = matrix[:3, :3], matrix[:3, 3]
        for index, cu in enumerate(bone.get("cubes", [])):
            if section is None:
                raise ValueError(f"Missing body section for {name}")
            geometry, corners = cube_faces(cu)
            names = [f for f in FACE_ORDER if not isinstance(cu["uv"], dict) or f in cu["uv"]]
            faces = []
            for side, (tl, re, de, rect) in zip(names, geometry, strict=True):
                if np.linalg.norm(np.cross(de, re)) > 1e-9:
                    faces.append(Face(side, linear @ tl + offset, linear @ re, linear @ de, rect))
            cubes.append(Cube(name, index, section, faces, np.array(corners) @ linear.T + offset,
                              cu.get("mirror", bone.get("mirror", False)), min(cu["size"]) * 0.01))
    return cubes, texture, ts


@dataclass
class Wound:
    tile: str
    cube: Cube
    quad: Face


def place_wound(cubes, section, tile, hit):
    """Locate the nearest section surface in the posed model, then face the left-side attacker."""
    hit = np.array(hit)

    def distance(cube):
        return min(np.linalg.norm(face.point(*face.nearest_uv(hit)) - hit) for face in cube.faces)

    cube = min((c for c in cubes if c.section == section and c.faces), key=distance)
    face = max(cube.faces, key=lambda f: f.normal @ LEFT)
    if face.normal @ LEFT <= 0:
        raise ValueError(f"No attacker-facing surface on {cube.bone}[{cube.index}]")
    lengths = np.array([np.linalg.norm(face.right), np.linalg.norm(face.down)])
    extent = 0.40 * min(lengths) / lengths
    # The quad uses the cube's already-posed face basis. Keep its four corners inside that face.
    u, v = np.clip(face.nearest_uv(hit), extent / 2, 1 - extent / 2) - extent / 2
    origin = face.point(u, v) + cube.lift * face.normal
    rect = (16, 0, -16, 16) if cube.mirror else (0, 0, 16, 16)
    quad = Face(face.name, origin, extent[0] * face.right, extent[1] * face.down, rect)
    return Wound(tile, cube, quad)


# Staged impact points in posed model pixels, independent of the camera and cube indices.
HITS = {
    "tyrannosaurus_rex": [
        ("neck", "bite", (-4.5, 54, -34)),
        ("torso", "bruise", (-8.4, 47, -8)),
        ("head", "scratch", (-5.3, 57, -43)),
        ("legs", "scratch_small", (-11.4, 37, 6)),
        ("tail", "bruises", (-5.8, 43, 21)),
    ],
    "velociraptor": [
        ("neck", "bite", (2.5, 44, -20.6)),
        ("torso", "scratch", (-1.88, 37.69, -12.09)),
        ("head", "scratch_small", (5.44, 49.7, -26.72)),
    ],
}


class Camera:
    def __init__(self, cubes, yaw):
        pitch = math.radians(14)
        yaw = math.radians(yaw)
        self.eye = np.array([-math.cos(pitch) * math.cos(yaw), math.sin(pitch),
                             -math.cos(pitch) * math.sin(yaw)])
        right = np.cross(-self.eye, [0, 1, 0])
        right /= np.linalg.norm(right)
        self.axes = np.stack((right, -np.cross(right, -self.eye)))
        corners = np.concatenate([c.corners for c in cubes])
        points = corners @ self.axes.T
        width, height = np.ptp(points, axis=0)
        self.scale = min(0.62 * W / width, 0.8 * H / height)
        # Both animals face screen left. Mirror dust_trail's leading-edge margin.
        self.origin = [0.10 * W - self.scale * points[:, 0].min(),
                       0.86 * H - self.scale * points[:, 1].max()]

    def project(self, points):
        return points @ self.axes.T * self.scale + self.origin


def background(cubes, cam, adult_scale):
    """Project the posed hulls onto the floor, attenuate by height, and blur only the shadow."""
    floor = min(c.corners[:, 1].min() for c in cubes)
    mask = Image.new("L", (W, H))
    draw = ImageDraw.Draw(mask)
    for c in sorted(cubes, key=lambda c: c.corners[:, 1].min(), reverse=True):
        points = c.corners.copy()
        height = points[:, 1].min() - floor
        points[:, 1] = floor
        hull = convex_hull(list(map(tuple, cam.project(points))))
        if len(hull) >= 3:
            draw.polygon(hull, fill=round(220 * math.exp(-height / 45)))
    # A projected blur has less vertical extent at the shallow camera pitch.
    radius = 0.25 * (16 / adult_scale) * cam.scale
    mask = mask.filter(ImageFilter.GaussianBlur((radius, radius * cam.eye[1])))
    grey = BACKGROUND * (1 - 0.55 * np.asarray(mask).astype(float) / 255)
    return np.repeat(grey[:, :, None], 3, axis=2)


def raster_face(color, depth_buffer, camera, face, texture, tex_scale, opacity=None, *, layered=False, unlit=False, write_depth=True):
    """dust_trail's orthographic quad rasteriser, with a source-over pass for decal PNGs."""
    normal = face.normal
    perspective = hasattr(camera, "focal")
    to_eye = camera.pos-face.corner if perspective else camera.eye
    if normal @ to_eye <= 0:
        if not layered and not unlit:
            return 0
        normal = -normal
    shade = min(1., 0.4 + 0.6 * (max(0., normal @ L0) + max(0., normal @ L1)))
    if layered and not unlit:
        # The test faces world -X. Rotate the two level lights into model space.
        world_normal=np.array([normal[2],normal[1],-normal[0]])
        shade=min(1., .4+.6*(max(0.,world_normal@L0)+max(0.,world_normal@L1)))
    if perspective:
        world=face.corner+np.array([np.zeros(3),face.right,face.right+face.down,face.down])
        if np.all((camera.pos-world)@camera.eye < .01):
            return 0
        pts=camera.project(world)
    else:
        origin = camera.project(face.corner)
        e1 = camera.scale * (camera.axes @ face.right)
        e2 = camera.scale * (camera.axes @ face.down)
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6:
            return 0
        pts = origin + np.array([np.zeros(2), e1, e1 + e2, e2])
    x0, y0 = np.maximum(np.floor(pts.min(0)).astype(int), 0)
    x1, y1 = np.minimum(np.ceil(pts.max(0)).astype(int) + 1, color.shape[1::-1])
    if x1 <= x0 or y1 <= y0:
        return 0
    py, px = np.mgrid[y0:y1, x0:x1]
    if perspective:
        # Intersect pixel-centre rays with the source quad. Solve in its actual
        # basis (inherited nonuniform scale can make the two edges oblique).
        dx=(px+.5-camera.origin[0])/camera.focal
        dy=(py+.5-camera.origin[1])/camera.focal
        def ray_dot(v):
            return dx*(camera.right@v)+dy*(camera.down@v)-(camera.eye@v)
        denominator=ray_dot(normal)
        distance=np.divide(-to_eye@normal,denominator,out=np.zeros_like(dx),where=abs(denominator)>1e-10)
        dual_u=np.cross(face.down,normal)
        dual_v=np.cross(normal,face.right)
        s=(to_eye@dual_u+distance*ray_dot(dual_u))/(face.right@dual_u)
        t=(to_eye@dual_v+distance*ray_dot(dual_v))/(face.down@dual_v)
    else:
        dx, dy = px + 0.5 - origin[0], py + 0.5 - origin[1]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (dy * e1[0] - dx * e1[1]) / det
    inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
    if perspective:
        inside &= distance>.01
    depth = face.corner @ camera.eye + s * (face.right @ camera.eye) + t * (face.down @ camera.eye)
    zb = depth_buffer[y0:y1, x0:x1]
    u, v, w, h = face.uv
    # Floor to a source texel. Reversed UV intervals select from the same texels, in reverse.
    def texel_index(start, span, fraction, limit):
        lo, hi = sorted((start * tex_scale, (start + span) * tex_scale))
        indices = np.floor((start + fraction * span) * tex_scale).astype(int)
        return np.clip(indices.clip(int(lo), max(int(lo), math.ceil(hi) - 1)), 0, limit - 1)

    texel = texture[texel_index(v, h, t, texture.shape[0]), texel_index(u, w, s, texture.shape[1])]
    visible = inside & ((depth >= zb-1e-10) if layered else (depth > zb))
    region = color[y0:y1, x0:x1]
    if layered:
        visible &= texel[...,3]>0
        alpha = texel[visible,3:4]*((1 if opacity is None else opacity)/255.)
        if unlit:
            shade=1.
        region[visible] += alpha*(texel[visible,:3]*shade-region[visible])
        if write_depth:
            zb[visible] = depth[visible]
    elif opacity is None:
        visible &= texel[..., 3] > 127
        zb[visible] = depth[visible]
        region[visible] = texel[..., :3][visible] * shade
    else:
        visible &= texel[..., 3] > 0
        alpha = texel[visible, 3:4] * (opacity / 255)
        region[visible] += alpha * (texel[visible, :3] * shade - region[visible])
    return np.count_nonzero(visible)


def render_view(cubes, texture, ts, wounds, tiles, yaw, adult_scale, opacities):
    cam = Camera(cubes, yaw)
    base = background(cubes, cam, adult_scale)
    depth = np.full((H, W), -np.inf)
    for cube in cubes:
        for face in cube.faces:
            raster_face(base, depth, cam, face, texture, ts)
    frames = []
    for opacity in opacities:
        color = base.copy()
        for w in sorted(wounds, key=lambda w: w.quad.corner @ cam.eye):
            count = raster_face(color, depth, cam, w.quad, tiles[w.tile], 1, opacity)
            if count == 0:
                raise ValueError(f"{w.tile} on {w.cube.bone} has no visible pixels at yaw {yaw}")
        frames.append(Image.fromarray(color.clip(0, 255).astype(np.uint8)))
    return frames, cam


def save(image, name):
    path = OUTPUT / name
    image.save(path)
    print(path.resolve())


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    tiles = {}
    for kind in ("bite", "bruise", "bruises", "scratch", "scratch_small"):
        with Image.open(DECALS / f"damage_overlay_{kind}.png") as im:
            if im.size != (16, 16) or "A" not in im.getbands():
                raise ValueError(f"Expected 16 x 16 and alpha for {kind}")
            tiles[kind] = np.array(im.convert("RGBA"))

    for species, hits in HITS.items():
        cubes, texture, ts = load_model(species)
        wounds = [place_wound(cubes, *hit) for hit in hits[-5:]]
        print(f"{species} (zero-based cube indices)")
        for w in wounds:
            print(f"  {w.tile:13} {w.cube.section:5}  {w.cube.bone}[{w.cube.index}]  {w.quad.name}")
        if species == "velociraptor":
            (side,), _ = render_view(cubes, texture, ts, wounds, tiles, 0, 0.6, [1.0])
            save(side, "raptor_wounds_left.png")
            continue

        frames, cam = render_view(cubes, texture, ts, wounds, tiles, 0, 1.0, [1.0, 0.5, 0.2])
        side = frames[0]
        save(side, "trex_wounds_left.png")
        (front,), _ = render_view(cubes, texture, ts, wounds, tiles, 40, 1.0, [1.0])
        save(front, "trex_wounds_front34.png")
        sheet = Image.new("RGB", (W * 3, H), (BACKGROUND,) * 3)
        draw = ImageDraw.Draw(sheet)
        font = ImageFont.load_default(size=16)
        for i, (frame, caption) in enumerate(zip(frames, ("fresh", "half healed", "nearly healed"))):
            sheet.paste(frame, (i * W, 0))
            draw.text((i * W + W / 2, H - 23), caption, anchor="ms", fill=(55, 55, 55), font=font)
        save(sheet, "trex_wounds_healing.png")

        corners = np.concatenate([c.corners for c in cubes if c.section in ("head", "neck")])
        projected = cam.project(corners)
        box = (*np.floor(projected.min(0) - 12).astype(int), *np.ceil(projected.max(0) + 12).astype(int))
        crop = side.crop(box)
        save(crop.resize((2 * crop.width, 2 * crop.height), Image.Resampling.NEAREST), "trex_wounds_closeup.png")


if __name__ == "__main__":
    main()
