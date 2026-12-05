"""Bedrock geo model (GeckoLib) -> one Minecraft 26.2 block model (JSON), for idle machines.

A machine's idle block model must look exactly like the GeckoLib model that its renderer draws at
rest, so the machine does not change when its look moves between the two. This script makes it.

Each geo cube becomes one element:
- Place. GeckoLib mirrors a cube's x (GeometryCube.bake: origin x becomes -(x + width)) and its
  pivot's x, and GeoBlockRenderer draws the model from the block's bottom centre (8, 0, 8). So the
  element spans x from 8 - (x + width) to 8 - x, y as given, and z + 8.
- Rotation. GeckoLib turns a cube by (-rx, -ry, rz) degrees about its mirrored pivot, Z then Y then
  X (GeoCube.rotate). A turn about one axis becomes {"axis", "angle"}; a turn about more than one
  becomes the block model's {"x", "y", "z"} form, which 26.2 applies in the same Z, Y, X order
  (CuboidRotation.EulerXYZRotation). Any angle is allowed.
- Faces. Each face of the geo file keeps its direction name, and its UV (per-face "uv" and
  "uv_size", or a box "uv") becomes a face "uv" and "rotation" that give each corner the texture
  point that GeckoLib gives it (GeometryQuadUvs, VertexSet, UvFaceRotation). A face that GeckoLib
  does not draw (no UV, or a cube that is flat on the other axes) gets none.

With --glow, each face whose UV area holds at least one opaque pixel of the glow mask is drawn a
second time, in one more element per cube with the cube's box and rotation, with the mask texture
and "light_emission": 15: the machine's powered look (D355, D483). These elements come after the
base elements, so they draw over them.

With --dye, each face whose UV area holds at least one opaque pixel of the dye mask is drawn again
in the same way, with the dye mask texture and "tintindex": 0, so the block's first tint colours
it (F1.4 Task 9). The dye mask is forced translucent ("force_translucent"): a tint with no alpha
(a machine with no colour) then draws nothing. These elements come after the base elements and
before the glow elements.

The model sets "ambientocclusion": false and keeps the default face shade, so the game lights it
as MachineRenderer lights the GeckoLib model. No face is culled: the model reaches past the master
cell into the machine's other cells.

Before it writes, the script bakes every face both ways, as GeckoLib and as the game's FaceBakery
do, and stops when a corner's place or texture point differs. It also stops for what it does not
support (a bone rotation, a mirrored or inflated cube) and when an element leaves the block model
limits (-16 to 32).

Usage: geo2blockmodel.py <model.geo.json> <out.json> <texture id>
           [--glow <glow mask png> <glow texture id>] [--dye <dye mask png> <dye texture id>]
           [--parent <model id>]
Example, from the repository root (the Sequencer's lit idle model):
    python tools/dcm2bb/geo2blockmodel.py
        common/src/main/resources/assets/projectnublar/geckolib/models/block/sequencer.geo.json
        common/src/main/resources/assets/projectnublar/models/block/sequencer_idle.json
        projectnublar:block/sequencer
        --glow common/src/main/resources/assets/projectnublar/textures/block/sequencer_glow.png
               projectnublar:block/sequencer_glow
        --dye common/src/main/resources/assets/projectnublar/textures/block/sequencer_dye_mask.png
              projectnublar:block/sequencer_dye_mask
Its unlit idle model (sequencer_idle_unlit.json) takes the texture
projectnublar:block/sequencer_dark, the same --dye and no --glow.
"""
import argparse
import json
import math

from PIL import Image

BLOCK_PIXELS = 16.0
HALF_BLOCK = 8.0
EPSILON = 1e-4
# Minecraft's model coordinates allow -16 to 32 (CuboidModelElement).
MIN_EXTENT = -16.0
MAX_EXTENT = 32.0
FULL_LIGHT_EMISSION = 15
# The block tint index of the dye faces: the block's first tint.
DYE_TINT_INDEX = 0
DIRECTIONS = ["north", "east", "south", "west", "up", "down"]
AXIS_OF = {"west": 0, "east": 0, "down": 1, "up": 1, "north": 2, "south": 2}

# 26.2 FaceInfo: the corners of each face, as (x, y, z) with 0 = min and 1 = max. Corner i takes
# UV index (i + rotation / 90) % 4, and UV index k is (minU, minV), (minU, maxV), (maxU, maxV),
# (maxU, minV) for k = 0..3 (CuboidFace.UVs, Quadrant.rotateVertexIndex).
FACE_CORNERS = {
    "down": [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    "up": [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    "north": [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    "south": [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    "west": [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    "east": [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}

# GeckoLib VertexSet: the corner bits (x, y, z; 0 = min, 1 = max, in GeckoLib's mirrored space) of
# each named vertex, and the four vertices of each face's quad, in order.
GECKO_VERTEX = {
    "bottomLeftBack": (0, 0, 0), "bottomRightBack": (0, 0, 1),
    "topLeftBack": (0, 1, 0), "topRightBack": (0, 1, 1),
    "topLeftFront": (1, 1, 0), "topRightFront": (1, 1, 1),
    "bottomLeftFront": (1, 0, 0), "bottomRightFront": (1, 0, 1),
}
GECKO_QUAD = {
    "west": ["topRightBack", "topLeftBack", "bottomLeftBack", "bottomRightBack"],
    "east": ["topLeftFront", "topRightFront", "bottomRightFront", "bottomLeftFront"],
    "north": ["topLeftBack", "topLeftFront", "bottomLeftFront", "bottomLeftBack"],
    "south": ["topRightFront", "topRightBack", "bottomRightBack", "bottomRightFront"],
    "up": ["topRightBack", "topRightFront", "topLeftFront", "topLeftBack"],
    "down": ["bottomLeftBack", "bottomLeftFront", "bottomRightFront", "bottomRightBack"],
}


def gecko_uvs(u, v, u_size, v_size, rotation_degrees):
    """GeckoLib's texture point of each quad vertex, in pixels (GeometryQuadUvs, not mirrored).

    Without a mirror GeckoLib swaps the two u values, then UvFaceRotation.createRotatedUvs gives
    the four vertices their points.
    """
    right = u + u_size
    left = u
    top = v
    bottom = v + v_size
    turns = (rotation_degrees % 360) // 90
    return [
        [(right, top), (left, top), (left, bottom), (right, bottom)],
        [(left, top), (left, bottom), (right, bottom), (right, top)],
        [(left, bottom), (right, bottom), (right, top), (left, top)],
        [(right, bottom), (right, top), (left, top), (left, bottom)],
    ][turns]


def box_uv_faces(u, v, size):
    """GeckoLib's per-face UV of a box UV (GeometryQuadUvs.ofBoxUv, sizes floored)."""
    x, y, z = (math.floor(s) for s in size)
    return {
        "west": ((u + z + x, v + z), (z, y)),
        "east": ((u, v + z), (z, y)),
        "north": ((u + z, v + z), (x, y)),
        "south": ((u + z + x + z, v + z), (x, y)),
        "up": ((u + z, v), (x, z)),
        "down": ((u + z + x, v + z), (x, -z)),
    }


def face_uvs(cube):
    """Each drawn face's (uv, uv_size, uv_rotation) in pixels, as GeckoLib reads the cube."""
    uv = cube.get("uv")
    if uv is None:
        return {}
    if isinstance(uv, list):
        return {name: (start, size, 0)
                for name, (start, size) in box_uv_faces(uv[0], uv[1], cube["size"]).items()}
    faces = {}
    for name, data in uv.items():
        faces[name] = (tuple(data["uv"]), tuple(data["uv_size"]), data.get("uv_rotation", 0))
    return faces


def is_zero_size_face(size, name):
    """GeckoLib draws only the two faces across the flat axis of a flat cube."""
    for axis in range(3):
        if size[axis] == 0:
            return AXIS_OF[name] != axis
    return False


def rotation_matrix(axis, degrees):
    """The right-handed turn about one axis (0 = x, 1 = y, 2 = z), as JOML's rotation."""
    c = math.cos(math.radians(degrees))
    s = math.sin(math.radians(degrees))
    if axis == 0:
        return [[1, 0, 0], [0, c, -s], [0, s, c]]
    if axis == 1:
        return [[c, 0, s], [0, 1, 0], [-s, 0, c]]
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def matvec(a, vec):
    return [sum(a[i][k] * vec[k] for k in range(3)) for i in range(3)]


def zyx(angles):
    """Rz * Ry * Rx, the order of GeoCube.rotate and of the block model's x, y, z rotation."""
    x, y, z = angles
    return matmul(rotation_matrix(2, z), matmul(rotation_matrix(1, y), rotation_matrix(0, x)))


def turn(point, origin, matrix):
    return [o + r for o, r in zip(origin, matvec(matrix, [p - o for p, o in zip(point, origin)]))]


def close(a, b):
    return all(abs(x - y) < EPSILON for x, y in zip(a, b))


def rounded(values):
    out = []
    for value in values:
        value = round(value, 4)
        if value == 0:
            value = 0.0
        out.append(int(value) if value == int(value) else value)
    return out


def block_box(cube):
    """The element's from and to in block model pixels."""
    origin = cube["origin"]
    size = cube["size"]
    frm = [HALF_BLOCK - origin[0] - size[0], origin[1], origin[2] + HALF_BLOCK]
    to = [HALF_BLOCK - origin[0], origin[1] + size[1], origin[2] + size[2] + HALF_BLOCK]
    return frm, to


def block_rotation(cube):
    """The element rotation, or None: GeckoLib's (-rx, -ry, rz) about the mirrored pivot."""
    rx, ry, rz = cube.get("rotation", [0, 0, 0])
    angles = [-rx, -ry, rz]
    if all(a == 0 for a in angles):
        return None, None
    pivot = cube.get("pivot", [0, 0, 0])
    origin = [HALF_BLOCK - pivot[0], pivot[1], pivot[2] + HALF_BLOCK]
    turned = [i for i in range(3) if angles[i] != 0]
    if len(turned) == 1:
        axis = turned[0]
        json_rotation = {"origin": rounded(origin), "axis": "xyz"[axis],
                         "angle": rounded([angles[axis]])[0]}
    else:
        json_rotation = {"origin": rounded(origin), "x": rounded([angles[0]])[0],
                         "y": rounded([angles[1]])[0], "z": rounded([angles[2]])[0]}
    return json_rotation, (origin, zyx(angles))


def element_faces(cube, frm, to, tex_w, tex_h, slot, keep):
    """The element's faces: the uv and quarter turn that give each corner GeckoLib's point."""
    faces = {}
    for name, (start, size, uv_rotation) in face_uvs(cube).items():
        if is_zero_size_face(cube["size"], name) or not keep(name, start, size):
            continue
        points = gecko_uvs(start[0], start[1], size[0], size[1], uv_rotation)
        by_corner = {}
        for vertex, point in zip(GECKO_QUAD[name], points):
            by_corner[GECKO_VERTEX[vertex]] = point
        wanted = []
        for bits in FACE_CORNERS[name]:
            # GeckoLib's vertices are already in the drawn space (x mirrored from the file), the
            # space of the element less (8, 0, 8), so the corner bits are the same.
            u, v = by_corner[bits]
            wanted.append((u * BLOCK_PIXELS / tex_w, v * BLOCK_PIXELS / tex_h))
        faces[name] = face_uv(wanted, slot, name)
    return faces


def face_uv(wanted, slot, face_name):
    """The face's uv and quarter turn that give corner i the texture point wanted[i]."""
    for shift in range(4):
        by_index = {(i + shift) % 4: wanted[i] for i in range(4)}
        min_u, min_v = by_index[0]
        max_u, max_v = by_index[2]
        if close(by_index[1], (min_u, max_v)) and close(by_index[3], (max_u, min_v)):
            face = {"uv": rounded([min_u, min_v, max_u, max_v]), "texture": "#" + slot}
            if shift:
                face["rotation"] = 90 * shift
            return face
    raise SystemExit("face %s: no uv fits %s" % (face_name, wanted))


def holds_pixel(mask, start, size):
    """True when the face's UV area of the mask holds an opaque pixel."""
    u0 = math.floor(min(start[0], start[0] + size[0]))
    u1 = math.ceil(max(start[0], start[0] + size[0]))
    v0 = math.floor(min(start[1], start[1] + size[1]))
    v1 = math.ceil(max(start[1], start[1] + size[1]))
    for y in range(max(v0, 0), min(v1, mask.height)):
        for x in range(max(u0, 0), min(u1, mask.width)):
            if mask.getpixel((x, y))[3] > 0:
                return True
    return False


def check_cube(bone_name, cube):
    if cube.get("mirror"):
        raise SystemExit("a cube of bone %s is mirrored; not supported" % bone_name)
    if cube.get("inflate"):
        raise SystemExit("a cube of bone %s is inflated; not supported" % bone_name)


def check_bone(bone):
    if any(r != 0 for r in bone.get("rotation", [0, 0, 0])):
        raise SystemExit("bone %s has a rest rotation; not supported" % bone["name"])
    if bone.get("mirror") or bone.get("inflate"):
        raise SystemExit("bone %s is mirrored or inflated; not supported" % bone["name"])


def check_limits(element):
    for value in element["from"] + element["to"]:
        if value < MIN_EXTENT or value > MAX_EXTENT:
            raise SystemExit("element %s exceeds the block model limits (-16 to 32): %s to %s"
                             % (element["name"], element["from"], element["to"]))


def gecko_bake(cube, tex_w, tex_h):
    """GeckoLib's quads at rest: per face, (block pixel position, texture point) of each vertex."""
    origin = cube["origin"]
    size = cube["size"]
    low = [-(origin[0] + size[0]), origin[1], origin[2]]
    rx, ry, rz = cube.get("rotation", [0, 0, 0])
    pivot = cube.get("pivot", [0, 0, 0])
    gecko_pivot = [-pivot[0], pivot[1], pivot[2]]
    matrix = zyx([-rx, -ry, rz])
    quads = {}
    for name, (start, uv_size, uv_rotation) in face_uvs(cube).items():
        if is_zero_size_face(size, name):
            continue
        points = gecko_uvs(start[0], start[1], uv_size[0], uv_size[1], uv_rotation)
        vertices = []
        for vertex, point in zip(GECKO_QUAD[name], points):
            bits = GECKO_VERTEX[vertex]
            position = [low[i] + bits[i] * size[i] for i in range(3)]
            position = turn(position, gecko_pivot, matrix)
            # GeoBlockRenderer draws from the block's bottom centre.
            position = [position[0] + HALF_BLOCK, position[1], position[2] + HALF_BLOCK]
            vertices.append((position, (point[0] * BLOCK_PIXELS / tex_w,
                                        point[1] * BLOCK_PIXELS / tex_h)))
        quads[name] = vertices
    return quads


def vanilla_bake(element, rotation):
    """FaceBakery's quads: per face, (block pixel position, texture point) of each vertex."""
    quads = {}
    for name, face in element["faces"].items():
        min_u, min_v, max_u, max_v = face["uv"]
        shift = face.get("rotation", 0) // 90
        vertices = []
        for i, bits in enumerate(FACE_CORNERS[name]):
            position = [element["to"][a] if bits[a] else element["from"][a] for a in range(3)]
            if rotation is not None:
                position = turn(position, rotation[0], rotation[1])
            k = (i + shift) % 4
            point = (min_u if k in (0, 1) else max_u, min_v if k in (0, 3) else max_v)
            vertices.append((position, point))
        quads[name] = vertices
    return quads


def verify(cube, element, rotation, tex_w, tex_h):
    """Stops unless each face of the element puts GeckoLib's texture point on each corner."""
    gecko = gecko_bake(cube, tex_w, tex_h)
    for name, vertices in vanilla_bake(element, rotation).items():
        for position, point in vertices:
            match = [p for pos, p in gecko[name] if close(pos, position)]
            if len(match) != 1 or not close(match[0], point):
                raise SystemExit("element %s face %s: corner %s gets %s, GeckoLib draws %s"
                                 % (element["name"], name, rounded(position), point, match))


def open_mask(path, name, tex_w, tex_h):
    """The mask image, or None without a path; stops when its size is not the texture's."""
    if not path:
        return None
    mask = Image.open(path).convert("RGBA")
    if (mask.width, mask.height) != (tex_w, tex_h):
        raise SystemExit("the %s mask is %dx%d, the model's texture %dx%d"
                         % (name, mask.width, mask.height, tex_w, tex_h))
    return mask


def overlay(cube, base, rotation, mask, slot, tex_w, tex_h, extra):
    """One more element on the base element's box and rotation, with the faces whose UV area
    holds a mask pixel on the slot's texture; None when no face does."""
    frm, to = block_box(cube)
    faces = element_faces(cube, frm, to, tex_w, tex_h, slot,
                          lambda _, start, size: holds_pixel(mask, start, size))
    if not faces:
        return None
    element = {"name": "%s %s" % (base["name"], slot), "from": base["from"], "to": base["to"]}
    if "rotation" in base:
        element["rotation"] = base["rotation"]
    element.update(extra)
    if slot == "dye":
        for face in faces.values():
            face["tintindex"] = DYE_TINT_INDEX
    element["faces"] = faces
    verify(cube, element, rotation, tex_w, tex_h)
    return element


def convert(geo_path, texture, glow, dye, parent):
    """The block model, and its counts of base, dye and glow elements.

    glow and dye are each (mask png, texture id) or None.
    """
    with open(geo_path, encoding="utf-8") as handle:
        geometry = json.load(handle)["minecraft:geometry"][0]
    tex_w = geometry["description"]["texture_width"]
    tex_h = geometry["description"]["texture_height"]
    glow_mask = open_mask(glow[0] if glow else None, "glow", tex_w, tex_h)
    dye_mask = open_mask(dye[0] if dye else None, "dye", tex_w, tex_h)

    elements = []
    dye_elements = []
    glow_elements = []
    for bone in geometry["bones"]:
        check_bone(bone)
        for index, cube in enumerate(bone.get("cubes", [])):
            check_cube(bone["name"], cube)
            frm, to = block_box(cube)
            json_rotation, rotation = block_rotation(cube)
            name = "%s %d" % (bone["name"], index)
            base = {"name": name, "from": rounded(frm), "to": rounded(to)}
            if json_rotation:
                base["rotation"] = json_rotation
            base["faces"] = element_faces(cube, frm, to, tex_w, tex_h, "texture",
                                          lambda *_: True)
            if not base["faces"]:
                raise SystemExit("cube %s has no face that GeckoLib draws" % name)
            check_limits(base)
            verify(cube, base, rotation, tex_w, tex_h)
            elements.append(base)
            if dye_mask is not None:
                element = overlay(cube, base, rotation, dye_mask, "dye", tex_w, tex_h, {})
                if element:
                    dye_elements.append(element)
            if glow_mask is not None:
                element = overlay(cube, base, rotation, glow_mask, "glow", tex_w, tex_h,
                                  {"light_emission": FULL_LIGHT_EMISSION})
                if element:
                    glow_elements.append(element)

    model = {"parent": parent, "ambientocclusion": False}
    textures = {"texture": texture, "particle": texture}
    if glow:
        textures["glow"] = glow[1]
    if dye:
        textures["dye"] = {"sprite": dye[1], "force_translucent": True}
    model["textures"] = textures
    model["elements"] = elements + dye_elements + glow_elements
    return model, len(elements), len(dye_elements), len(glow_elements)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("geo")
    parser.add_argument("out")
    parser.add_argument("texture")
    parser.add_argument("--glow", nargs=2, metavar=("MASK_PNG", "TEXTURE_ID"))
    parser.add_argument("--dye", nargs=2, metavar=("MASK_PNG", "TEXTURE_ID"))
    parser.add_argument("--parent", default="minecraft:block/block")
    args = parser.parse_args()
    model, bases, dyes, glows = convert(args.geo, args.texture, args.glow, args.dye, args.parent)
    with open(args.out, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(model, handle, indent=2)
        handle.write("\n")
    print("%d elements, %d dye elements and %d glow elements written to %s"
          % (bases, dyes, glows, args.out))


if __name__ == "__main__":
    main()
