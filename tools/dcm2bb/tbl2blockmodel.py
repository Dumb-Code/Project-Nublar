"""Tabula .tbl -> one Minecraft 26.2 block model (JSON), for still blocks.

Each Tabula cube becomes one element. The cube's rotation chain (its own rotation and every
parent's) folds into one element rotation about one axis, plus quarter turns that move the box
and its faces. Box UVs become face UVs on one texture. A chain that does not fold into one axis
stops the script.

Placement: the model is drawn like a 1.12 tile entity model, turned 180 degrees about the z axis
(Tabula's y points down) and moved so that Tabula's x 0, y 24, z 0 is the block's bottom centre.
Tabula's -z face is the block's north face.

Usage: tbl2blockmodel.py <model.tbl> <out.json> <texture id> [--parent <model id>]
"""
import argparse
import itertools
import json
import math
import zipfile

BLOCK_PIXELS = 16.0
EPSILON = 1e-6
# Minecraft's model coordinates allow -16 to 32 (CuboidModelElement).
MIN_EXTENT = -16.0
MAX_EXTENT = 32.0

# 26.2 FaceInfo: the four corners of each face, as (x, y, z) with 0 = min and 1 = max.
# The UV of corner i is (minU, minV), (minU, maxV), (maxU, maxV), (maxU, minV) for i = 0..3,
# shifted by the face's quarter-turn rotation.
FACE_CORNERS = {
    "down": [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    "up": [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    "north": [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    "south": [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    "west": [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    "east": [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}
FACE_NORMALS = {
    "down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1),
    "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0),
}


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def matvec(a, v):
    return [sum(a[i][k] * v[k] for k in range(3)) for i in range(3)]


def transpose(a):
    return [[a[j][i] for j in range(3)] for i in range(3)]


def rotation(axis, degrees):
    """The right-handed rotation matrix about one axis (0 = x, 1 = y, 2 = z)."""
    c = math.cos(math.radians(degrees))
    s = math.sin(math.radians(degrees))
    if axis == 0:
        return [[1, 0, 0], [0, c, -s], [0, s, c]]
    if axis == 1:
        return [[c, 0, s], [0, 1, 0], [-s, 0, c]]
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def box_uv_quads(u, v, w, h, d):
    """1.12 ModelBox: per local face (axis, side), the corner bits and texture UV of its 4 vertices.

    TexturedQuad gives vertex 0 (u2, v1), 1 (u1, v1), 2 (u1, v2), 3 (u2, v2).
    """
    corner = {
        "v7": (0, 0, 0), "v0": (1, 0, 0), "v1": (1, 1, 0), "v2": (0, 1, 0),
        "v3": (0, 0, 1), "v4": (1, 0, 1), "v5": (1, 1, 1), "v6": (0, 1, 1),
    }
    quads = {
        (0, 1): (["v4", "v0", "v1", "v5"], u + d + w, v + d, u + d + w + d, v + d + h),
        (0, 0): (["v7", "v3", "v6", "v2"], u, v + d, u + d, v + d + h),
        (1, 0): (["v4", "v3", "v7", "v0"], u + d, v, u + d + w, v + d),
        (1, 1): (["v1", "v2", "v6", "v5"], u + d + w, v + d, u + d + w + w, v),
        (2, 0): (["v0", "v7", "v2", "v1"], u + d, v + d, u + d + w, v + d + h),
        (2, 1): (["v3", "v4", "v5", "v6"], u + d + w + d, v + d, u + d + w + d + w, v + d + h),
    }
    out = {}
    for key, (names, u1, v1, u2, v2) in quads.items():
        uvs = [(u2, v1), (u1, v1), (u1, v2), (u2, v2)]
        out[key] = {corner[n]: uv for n, uv in zip(names, uvs)}
    return out


def signed_permutations():
    """The 24 quarter-turn rotations, as matrices."""
    for perm in itertools.permutations(range(3)):
        for signs in itertools.product((1, -1), repeat=3):
            m = [[0, 0, 0] for _ in range(3)]
            for row in range(3):
                m[row][perm[row]] = signs[row]
            det = (m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1])
                   - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
                   + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0]))
            if det == 1:
                yield m


def fold(linear):
    """Splits a rotation into (axis, degrees, quarter turns) with the smallest angle.

    linear = rotation(axis, degrees) * quarter_turns. Returns None when no single axis fits.
    """
    best = None
    for turns in signed_permutations():
        rest = matmul(linear, transpose(turns))
        for axis in range(3):
            unit = [1.0 if i == axis else 0.0 for i in range(3)]
            if any(abs(a - b) > EPSILON for a, b in zip(matvec(rest, unit), unit)):
                continue
            # The other two axes in right-handed order.
            first, second = ((1, 2), (2, 0), (0, 1))[axis]
            degrees = math.degrees(math.atan2(rest[second][first], rest[first][first]))
            if abs(degrees) < EPSILON:
                degrees = 0.0
            candidate = (abs(degrees), axis, degrees, turns)
            if best is None or candidate[0] < best[0] - EPSILON:
                best = candidate
    if best is None:
        return None
    return best[1], best[2], best[3]


def walk(cubes, parent_linear, parent_origin, out):
    for cube in cubes:
        if cube.get("scale", [1, 1, 1]) != [1.0, 1.0, 1.0]:
            raise SystemExit("cube %s has a scale; not supported" % cube["name"])
        if cube.get("txMirror"):
            raise SystemExit("cube %s is mirrored; not supported" % cube["name"])
        rx, ry, rz = cube["rotation"]
        local = matmul(rotation(2, rz), matmul(rotation(1, ry), rotation(0, rx)))
        origin = [a + b for a, b in zip(parent_origin, matvec(parent_linear, cube["position"]))]
        linear = matmul(parent_linear, local)
        out.append((cube, linear, origin))
        walk(cube.get("children", []), linear, origin, out)


def element(cube, linear, origin, tex_w, tex_h, slot):
    """One block model element of a Tabula cube; linear and origin are in block pixels."""
    folded = fold(linear)
    if folded is None:
        raise SystemExit("cube %s: its rotation chain does not fold into one axis" % cube["name"])
    axis, degrees, turns = folded
    grow = cube.get("mcScale", 0.0)
    lo = [o - grow for o in cube["offset"]]
    hi = [o + dim + grow for o, dim in zip(cube["offset"], cube["dimensions"])]

    # The element box: origin + turns * local corner.
    corners = {}
    for bits in itertools.product((0, 1), repeat=3):
        local = [hi[i] if bits[i] else lo[i] for i in range(3)]
        corners[bits] = [o + t for o, t in zip(origin, matvec(turns, local))]
    frm = [min(c[i] for c in corners.values()) for i in range(3)]
    to = [max(c[i] for c in corners.values()) for i in range(3)]

    w, h, d = cube["dimensions"]
    quads = box_uv_quads(cube["txOffset"][0], cube["txOffset"][1], w, h, d)
    inverse = transpose(turns)
    faces = {}
    for name, mc_corners in FACE_CORNERS.items():
        local_normal = matvec(inverse, FACE_NORMALS[name])
        local_axis = next(i for i in range(3) if abs(local_normal[i]) > 0.5)
        quad = quads[(local_axis, 1 if local_normal[local_axis] > 0 else 0)]
        uvs = []
        for mc_bits in mc_corners:
            point = [to[i] if mc_bits[i] else frm[i] for i in range(3)]
            local = matvec(inverse, [p - o for p, o in zip(point, origin)])
            bits = tuple(1 if abs(local[i] - hi[i]) < abs(local[i] - lo[i]) else 0
                         for i in range(3))
            u, v = quad[bits]
            uvs.append((u * BLOCK_PIXELS / tex_w, v * BLOCK_PIXELS / tex_h))
        faces[name] = face_uv(uvs, slot, cube["name"], name)

    out = {"name": cube["name"], "from": rounded(frm), "to": rounded(to)}
    if degrees != 0.0:
        out["rotation"] = {"origin": rounded(origin), "axis": "xyz"[axis],
                           "angle": round(degrees, 4)}
    else:
        for name in faces:
            normal = FACE_NORMALS[name]
            i = next(k for k in range(3) if normal[k] != 0)
            edge = to[i] if normal[i] > 0 else frm[i]
            if abs(edge - (BLOCK_PIXELS if normal[i] > 0 else 0.0)) < EPSILON:
                faces[name]["cullface"] = name
    out["faces"] = faces
    return out


def face_uv(uvs, slot, cube_name, face_name):
    """The face's uv and quarter-turn rotation that give corner i the UV uvs[i]."""
    for shift in range(4):
        # Corner i takes UV index k = (i + shift) % 4: 0 (minU, minV), 1 (minU, maxV),
        # 2 (maxU, maxV), 3 (maxU, minV).
        by_index = {(i + shift) % 4: uvs[i] for i in range(4)}
        min_u, min_v = by_index[0]
        max_u, max_v = by_index[2]
        if (close(by_index[1], (min_u, max_v)) and close(by_index[3], (max_u, min_v))):
            face = {"uv": rounded([min_u, min_v, max_u, max_v]), "texture": "#" + slot}
            if shift:
                face["rotation"] = 90 * shift
            return face
    raise SystemExit("cube %s face %s: no uv fits %s" % (cube_name, face_name, uvs))


def close(a, b):
    return all(abs(x - y) < EPSILON for x, y in zip(a, b))


def rounded(values):
    out = []
    for value in values:
        value = round(value, 4)
        out.append(int(value) if value == int(value) else value)
    return out


def check_in_cell(elements):
    """Stops when a corner of an element, after its rotation, leaves the block cell."""
    for el in elements:
        corners = [[el["to"][i] if bits[i] else el["from"][i] for i in range(3)]
                   for bits in itertools.product((0, 1), repeat=3)]
        rot = el.get("rotation")
        if rot:
            axis = "xyz".index(rot["axis"])
            m = rotation(axis, rot["angle"])
            corners = [[o + r for o, r in zip(rot["origin"],
                                               matvec(m, [c - o for c, o in zip(c3, rot["origin"])]))]
                       for c3 in corners]
        for corner in corners:
            for value in corner:
                if value < -EPSILON or value > BLOCK_PIXELS + EPSILON:
                    raise SystemExit("element %s leaves the block cell: %s"
                                     % (el["name"], [round(c, 3) for c in corner]))
        for value in el["from"] + el["to"]:
            if value < MIN_EXTENT or value > MAX_EXTENT:
                raise SystemExit("element %s exceeds the model limits" % el["name"])


def convert(tbl_path, texture, parent):
    with zipfile.ZipFile(tbl_path) as archive:
        data = json.loads(archive.read("model.json").decode("utf-8"))
    # Tabula y points down and its origin is 24 px above the block's bottom centre: a 180 degree
    # turn about z, then a move to the block's centre column.
    placement = rotation(2, 180)
    placement = [[round(x) for x in row] for row in placement]
    cubes = []
    walk(data["cubes"], placement, [BLOCK_PIXELS / 2, 24.0, BLOCK_PIXELS / 2], cubes)
    elements = [element(cube, linear, origin, data["textureWidth"], data["textureHeight"],
                        "texture")
                for cube, linear, origin in cubes]
    check_in_cell(elements)
    model = {}
    if parent:
        model["parent"] = parent
    model["textures"] = {"texture": texture, "particle": texture}
    model["elements"] = elements
    return model


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("tbl")
    parser.add_argument("out")
    parser.add_argument("texture")
    parser.add_argument("--parent", default="minecraft:block/block")
    args = parser.parse_args()
    model = convert(args.tbl, args.texture, args.parent)
    with open(args.out, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(model, handle, indent=2)
        handle.write("\n")
    print("%d elements written to %s" % (len(model["elements"]), args.out))


if __name__ == "__main__":
    main()
