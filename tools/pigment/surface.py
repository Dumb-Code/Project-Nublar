"""The skin of a model as 3D points: one per texel block of 4 x 4 (a 1024 skin on a 256 texture map).

The reference of ModelSurface (F2.4, Task 8). Reads a Bedrock geo.json, or the cubes of a .bbmodel.
"""
import json
import math
from pathlib import Path

import numpy as np

MAP = 256  # texture map units; one unit is one block


def turn(degrees):
    """The rotation of a bone or cube, x then y then z, with the mirrored X axis of Bedrock files."""
    x, y, z = np.radians(np.array(degrees, float)) * [-1, -1, 1]
    a, b, c = np.cos([x, y, z])
    d, e, f = np.sin([x, y, z])
    return (
        np.array([[c, -f, 0], [f, c, 0], [0, 0, 1]])
        @ np.array([[b, 0, e], [0, 1, 0], [-e, 0, b]])
        @ np.array([[1, 0, 0], [0, a, -d], [0, d, a]])
    )


def box_uv(cube):
    u, v = cube["uv"]
    w, h, d = (math.floor(s) for s in cube["size"])
    faces = {
        "north": (u + d, v + d, w, h),
        "east": (u, v + d, d, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + d + w + d, v + d, w, h),
        "up": (u + d, v, w, d),
        "down": (u + d + w, v + d, w, -d),
    }
    return {side: {"uv": f[:2], "uv_size": f[2:]} for side, f in faces.items()}


def load_faces(path):
    """One dict per cube face with an area: bone, side, corner p, edges r and d (3D), uv box (u, v, w, h; signed)."""
    geometry = json.loads(Path(path).read_text(encoding="utf8"))["minecraft:geometry"][0]
    pose, faces = {}, []
    for bone in geometry["bones"]:
        pivot = np.array(bone.get("pivot", [0, 0, 0])) * [-1, 1, 1]
        base, shift = pose.get(bone.get("parent"), (np.eye(3), np.zeros(3)))
        rot = base @ turn(bone.get("rotation", [0, 0, 0]))
        shift = shift + (base - rot) @ pivot
        pose[bone["name"]] = rot, shift
        for cube in bone.get("cubes", []):
            grow = cube.get("inflate", 0)
            x, y, z = cube["origin"]
            w, h, l = cube["size"]
            x, y, z, w, h, l = -x - w - grow, y - grow, z - grow, w + 2 * grow, h + 2 * grow, l + 2 * grow
            rc, sc = rot, shift
            if "rotation" in cube:
                own = np.array(cube.get("pivot", [0, 0, 0])) * [-1, 1, 1]
                rc = rot @ turn(cube["rotation"])
                sc = shift + (rot - rc) @ own
            X, Y, Z = x + w, y + h, z + l
            sides = {
                "north": ((X, Y, z), (-w, 0, 0), (0, -h, 0)),
                "south": ((x, Y, Z), (w, 0, 0), (0, -h, 0)),
                "east": ((X, Y, Z), (0, 0, -l), (0, -h, 0)),
                "west": ((x, Y, z), (0, 0, l), (0, -h, 0)),
                "up": ((x, Y, z), (w, 0, 0), (0, 0, l)),
                "down": ((x, y, Z), (w, 0, 0), (0, 0, -l)),
            }
            layout = box_uv(cube) if isinstance(cube["uv"], list) else cube["uv"]
            for side, uv in layout.items():
                (u, v), (du, dv) = uv["uv"], uv["uv_size"]
                if not du or not dv:
                    continue
                if side in ("up", "down"):
                    u, v, du, dv = u + du, v + dv, -du, -dv
                p, r, d = (np.array(a, float) for a in sides[side])
                faces.append(
                    dict(bone=bone["name"], side=side, p=rc @ p + sc, r=rc @ r, d=rc @ d, uv=(u, v, du, dv))
                )
    return faces


def uv_mask(faces, size=1024):
    """True on every texel that a face of the model shows."""
    mask = np.zeros((size, size), bool)
    k = size / MAP
    for f in faces:
        u, v, w, h = (a * k for a in f["uv"])
        x, X = sorted((u, u + w))
        y, Y = sorted((v, v + h))
        mask[max(0, math.floor(y + 1e-4)) : math.ceil(Y - 1e-4), max(0, math.floor(x + 1e-4)) : math.ceil(X - 1e-4)] = True
    return mask


class Surface:
    """The blocks of a model. ids[row, col] is the number of a block or -1; points, bones are per block.

    When two faces use one block, the first face of the file owns it. Blocks are numbered row by row.
    """

    def __init__(self, path):
        self.faces = load_faces(path)
        owner = np.full((MAP, MAP), -1, np.int32)
        place = np.zeros((MAP, MAP, 3))
        for n, f in enumerate(self.faces):
            u, v, w, h = f["uv"]
            x, X = sorted((u, u + w))
            y, Y = sorted((v, v + h))
            cols = np.arange(max(0, math.floor(x + 1e-4)), min(MAP, math.ceil(X - 1e-4)))
            rows = np.arange(max(0, math.floor(y + 1e-4)), min(MAP, math.ceil(Y - 1e-4)))
            if not len(cols) or not len(rows):
                continue
            i = np.clip((cols + 0.5 - u) / w, 0, 1)
            j = np.clip((rows + 0.5 - v) / h, 0, 1)
            points = f["p"] + i[None, :, None] * f["r"] + j[:, None, None] * f["d"]
            box = np.ix_(rows, cols)
            free = owner[box] < 0
            owner[box] = np.where(free, n, owner[box])
            place[box] = np.where(free[..., None], points, place[box])
        self.ids = np.full((MAP, MAP), -1, np.int32)
        used = owner >= 0
        self.ids[used] = np.arange(used.sum())
        self.points = place[used]
        self.owner = owner[used]
        self.bones = np.array([f["bone"] for f in self.faces])[self.owner]

    def __len__(self):
        return len(self.points)

    def grid(self, values, empty=0):
        """The values of the blocks as a 256 x 256 grid."""
        out = np.full((MAP, MAP), empty, np.asarray(values).dtype)
        out[self.ids >= 0] = values
        return out

    def blocks_of(self, alpha):
        """True for each block with a texel of this 1024 alpha channel above 0."""
        hit = alpha.reshape(MAP, 4, MAP, 4).max((1, 3)) > 0
        return hit[self.ids >= 0]
