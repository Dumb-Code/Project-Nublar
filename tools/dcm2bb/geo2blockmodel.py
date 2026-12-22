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

With --overlay, each light shade uses its own tint index. These translucent faces cover the
glow and have full light emission only in a model with --glow. With --glass, tint 1 sets the
opacity of the last layer. Use opaque mask pixels on both big faces of a pane: each face
draws on its front side only.

Use --skip-bone to omit the named bone's cubes from the base and mask layers. Use --ghost
to replace a bone with its outer skin, even when --skip-bone names it too. The texture
alone sets the opacity (35 %). The skin has no internal faces or bottom face on the machine.

Use --mirror-back BONE INDEX FACE for a thin vertical part with one painted side.
The opposite face gets the same pixels, reversed in U. INDEX starts at zero in BONE.

The model sets "ambientocclusion": false and keeps the default face shade, so the game lights it
as MachineRenderer lights the GeckoLib model. No face is culled: the model reaches past the master
cell into the machine's other cells.

Before it writes, the script bakes every face both ways, as GeckoLib and as the game's FaceBakery
do, and stops when a corner's place or texture point differs. It also stops for what it does not
support (a bone rotation, a mirrored or inflated cube) and when an element leaves the block model
limits (-16 to 32).

Usage: geo2blockmodel.py <model.geo.json> <out.json> <texture id>
           [--glow <glow mask png> <glow texture id>] [--dye <dye mask png> <dye texture id>]
           [--overlay <mask png> <texture id> <tint index>]... [--glass <mask png> <texture id>]
           [--skip-bone <name>]... [--ghost <bone> <texture id>]
           [--mirror-back <bone> <index> <painted face>]...
           [--parent <model id>]
       geo2blockmodel.py --self-test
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
from itertools import combinations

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
GLASS_TINT_INDEX = 1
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


def mirror_back_faces(bones, selections):
    """Give selected vertical faces a painted back in the in-memory geometry before baking."""
    opposite = {"east": "west", "west": "east", "north": "south", "south": "north"}
    by_name = {bone["name"]: bone.get("cubes", []) for bone in bones}
    for bone, index, side in selections:
        cubes = by_name.get(bone, [])
        index = int(index)
        if not 0 <= index < len(cubes):
            raise ValueError(f"Unknown cube {bone} {index}")
        faces = cubes[index]["uv"]
        back = opposite.get(side)
        if not isinstance(faces, dict) or side not in faces or back not in faces:
            raise ValueError(f"Expected opposite vertical faces for {bone} {index} {side}")
        source = faces[side]
        if source.get("uv_rotation", 0):
            raise ValueError(f"Cannot mirror rotated UVs on {bone} {index} {side}")
        u, v = source["uv"]
        width, height = source["uv_size"]
        # Opposite vertical faces run in opposite directions at the same height.
        faces[back] = {"uv": [u + width, v], "uv_size": [-width, height]}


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


def subtract_contact(part, contact, axes):
    """Cut a neighbour's footprint out of a face. At most four disjoint strips remain."""
    low, high = part
    start, end = contact
    if any(max(low[a], start[a]) >= min(high[a], end[a]) for a in axes):
        yield part
        return
    # Cut the second pair of strips from the middle left by the first pair.
    low, high = low.copy(), high.copy()
    for axis in axes:
        if low[axis] < start[axis]:
            edge = high.copy()
            edge[axis] = start[axis]
            yield low.copy(), edge
            low[axis] = start[axis]
        if high[axis] > end[axis]:
            edge = low.copy()
            edge[axis] = end[axis]
            yield edge, high.copy()
            high[axis] = end[axis]


def cropped_face(name, uv, box, part):
    """One geo cube with just the visible rectangle and its share of the original UV."""
    start, size, rotation = uv
    low, high = box
    frm, to = part
    # Find the model axis and sign of each texture axis, including quarter turns.
    corners = {point: GECKO_VERTEX[vertex] for point, vertex in
               zip(gecko_uvs(0, 0, 1, 1, rotation), GECKO_QUAD[name])}
    origin = corners[0, 0]
    offset, span = [], []
    for i, tip in enumerate((corners[1, 0], corners[0, 1])):
        axis = next(a for a in range(3) if origin[a] != tip[a])
        scale = size[i] / (high[axis] - low[axis])
        distance = high[axis] - to[axis] if origin[axis] else frm[axis] - low[axis]
        offset.append(start[i] + distance * scale)
        span.append((to[axis] - frm[axis]) * scale)
    face = {"uv": offset, "uv_size": span}
    if rotation:
        face["uv_rotation"] = rotation
    # Undo block_box's x reflection and centre offset. Keep depth on the face normal.
    return {"origin": [HALF_BLOCK - to[0], frm[1], frm[2] - HALF_BLOCK],
            "size": [b - a for a, b in zip(frm, to)], "uv": {name: face}}


def outer_faces(cubes):
    """Return one-face geo cubes in the original model and texture pixels, for blocks or items.

    The cubes must be axis-aligned and may touch but not overlap. Only the exposed rectangles
    of named faces survive. The machine covers the lowest down faces.
    """
    cubes = list(cubes)
    boxes = []
    for cube in cubes:
        check_cube("ghost", cube)
        if any(cube.get("rotation", [])):
            raise SystemExit("ghost cube at %s has a rotation" % cube["origin"])
        # Test contact at the same precision as the element coordinates. Otherwise even
        # 0.1 + 0.2 and 0.3 can give a false overlap or an extra pair of faces.
        low, high = block_box(cube)
        boxes.append((rounded(low), rounded(high)))
    for (low, high), (start, end) in combinations(boxes, 2):
        if all(max(low[a], start[a]) < min(high[a], end[a]) for a in range(3)):
            raise SystemExit("ghost cubes at %s and %s overlap" % (low, start))

    bottom = min((low[1] for low, _ in boxes), default=None)
    faces = []
    for cube, box in zip(cubes, boxes):
        for name, uv in face_uvs(cube).items():
            axis = AXIS_OF[name]
            side = FACE_CORNERS[name][0][axis]
            axes = [a for a in range(3) if a != axis]
            if any(box[0][a] == box[1][a] for a in axes):
                continue
            if name == "down" and box[0][1] == bottom:
                continue
            parts = [box]
            for other in boxes:
                if other is box or box[side][axis] != other[1 - side][axis]:
                    continue
                parts = [strip for part in parts for strip in subtract_contact(part, other, axes)]
            faces.extend(cropped_face(name, uv, box, part) for part in parts)
    return faces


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


def cube_element(cube, name, tex_w, tex_h, slot):
    """Build and verify one element. A flat cube keeps its named faces across the flat axis."""
    frm, to = block_box(cube)
    json_rotation, rotation = block_rotation(cube)
    element = {"name": name, "from": rounded(frm), "to": rounded(to)}
    if json_rotation:
        element["rotation"] = json_rotation
    element["faces"] = element_faces(cube, frm, to, tex_w, tex_h, slot, lambda *_: True)
    if not element["faces"]:
        raise SystemExit("cube %s has no face that GeckoLib draws" % name)
    check_limits(element)
    verify(cube, element, rotation, tex_w, tex_h)
    return element, rotation


def overlay(cube, base, rotation, mask, slot, tex_w, tex_h, tint, emissive):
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
    if emissive:
        element["light_emission"] = FULL_LIGHT_EMISSION
    if tint is not None:
        for face in faces.values():
            face["tintindex"] = tint
    element["faces"] = faces
    verify(cube, element, rotation, tex_w, tex_h)
    return element


def convert(geo_path, texture, glow, dye, parent, *, glass=None, overlays=(), skip_bones=(),
            ghost=None, mirror_backs=()):
    """The block model, and its counts of base, dye and glow elements.

    Glow, dye and glass are (mask png, texture id) or None. Each overlay also has a tint index.
    The ghost is (bone name, texture id) or None.
    """
    with open(geo_path, encoding="utf-8") as handle:
        geometry = json.load(handle)["minecraft:geometry"][0]
    if mirror_backs:
        mirror_back_faces(geometry["bones"], mirror_backs)
    tex_w = geometry["description"]["texture_width"]
    tex_h = geometry["description"]["texture_height"]
    # A break chip shows a quarter of its sprite: a machine sheet would show whole parts.
    textures = {"texture": texture, "particle": "minecraft:block/iron_block"}
    layers = {}
    groups = {}

    def add_layer(slot, source, tint, emissive=False):
        mask = open_mask(source[0], slot, tex_w, tex_h)
        layers[slot] = (mask, tint, emissive)
        groups[slot] = []
        textures[slot] = source[1] if tint is None else {
            "sprite": source[1], "force_translucent": True}

    # Keep the original texture key order. Draw order is set below.
    if glow:
        add_layer("glow", glow, None, True)
    if dye:
        add_layer("dye", dye, DYE_TINT_INDEX)
    for index, source in enumerate(overlays):
        try:
            tint = int(source[2])
        except ValueError:
            raise SystemExit("invalid overlay tint index: %s" % source[2]) from None
        add_layer("overlay%d" % index, source, tint, glow is not None)
    if glass:
        add_layer("glass", glass, GLASS_TINT_INDEX)

    elements = []
    ghost_elements = []
    for bone in geometry["bones"]:
        name = bone["name"]
        if ghost and name == ghost[0]:
            check_bone(bone)
            textures["ghost"] = {"sprite": ghost[1], "force_translucent": True}
            for index, cube in enumerate(outer_faces(bone.get("cubes", []))):
                element, _ = cube_element(cube, "%s ghost %d" % (name, index),
                                          tex_w, tex_h, "ghost")
                ghost_elements.append(element)
            continue
        if name in skip_bones:
            continue
        check_bone(bone)
        for index, cube in enumerate(bone.get("cubes", [])):
            check_cube(name, cube)
            base, rotation = cube_element(cube, "%s %d" % (name, index), tex_w, tex_h, "texture")
            elements.append(base)
            for slot, (mask, tint, emissive) in layers.items():
                element = overlay(cube, base, rotation, mask, slot, tex_w, tex_h, tint, emissive)
                if element:
                    groups[slot].append(element)

    if ghost and not ghost_elements:
        raise SystemExit("no visible faces for ghost bone %s" % ghost[0])
    bases = len(elements)
    elements.extend(groups.get("dye", ()))
    elements.extend(groups.get("glow", ()))
    for index in range(len(overlays)):
        elements.extend(groups["overlay%d" % index])
    elements.extend(ghost_elements)
    elements.extend(groups.get("glass", ()))
    model = {"parent": parent, "ambientocclusion": False, "textures": textures,
             "elements": elements}
    return model, bases, len(groups.get("dye", ())), len(groups.get("glow", ()))


def self_test():
    """Check the exposed faces of the three stacked cubes, including both half-pixel rings."""
    cubes = [{"origin": [-2.5, 3.5, -2.5], "size": [5, 1, 5], "uv": [0, 0]},
             {"origin": [-3, 4.5, -3], "size": [6, 6, 6], "uv": [0, 8]},
             {"origin": [-2.5, 10.5, -2.5], "size": [5, 3, 5], "uv": [0, 20]}]
    faces = outer_faces(cubes)
    counts = {3.5: 0, 4.5: 0, 10.5: 0}
    rectangles = []
    rings = {4.5: 0, 10.5: 0}
    for index, cube in enumerate(faces):
        element, _ = cube_element(cube, "ghost %d" % index, 32, 32, "ghost")
        counts[element["from"][1]] += 1
        (name, vertices), = vanilla_bake(element, None).items()
        points = [point for point, _ in vertices]
        low = list(map(min, zip(*points)))
        high = list(map(max, zip(*points)))
        rectangles.append((low, high))
        if name in ("up", "down") and low[1] in rings:
            width, depth = high[0] - low[0], high[2] - low[2]
            if min(width, depth) != 0.5:
                raise SystemExit("wrong ghost strip width at %s" % low)
            rings[low[1]] += width * depth
    if len(faces) != 21 or counts != {3.5: 4, 4.5: 12, 10.5: 5} or rings != {4.5: 11, 10.5: 11}:
        raise SystemExit("wrong ghost faces or ring areas: %s, %s" % (counts, rings))
    for (low, high), (start, end) in combinations(rectangles, 2):
        overlap = [min(high[a], end[a]) - max(low[a], start[a]) for a in range(3)]
        if min(overlap) == 0 and overlap.count(0) == 1:
            raise SystemExit("ghost faces at %s and %s overlap" % (low, start))
    touching = [{"origin": [0, 0.1, 0], "size": [1, 0.2, 1], "uv": [0, 0]},
                {"origin": [0, 0.3, 0], "size": [1, 1, 1], "uv": [0, 0]}]
    if len(outer_faces(touching)) != 9:
        raise SystemExit("two cubes that meet at 0.3 must have eight sides and one top")
    print("outer_faces passed: 21 faces, two half-pixel rings, no overlap")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("geo", nargs="?")
    parser.add_argument("out", nargs="?")
    parser.add_argument("texture", nargs="?")
    parser.add_argument("--glow", nargs=2, metavar=("MASK_PNG", "TEXTURE_ID"))
    parser.add_argument("--dye", nargs=2, metavar=("MASK_PNG", "TEXTURE_ID"))
    parser.add_argument("--glass", nargs=2, metavar=("MASK_PNG", "TEXTURE_ID"))
    parser.add_argument("--overlay", nargs=3, action="append", default=[],
                        metavar=("MASK_PNG", "TEXTURE_ID", "TINT_INDEX"))
    parser.add_argument("--skip-bone", action="append", default=[], metavar="NAME")
    parser.add_argument("--ghost", nargs=2, metavar=("BONE", "TEXTURE_ID"))
    parser.add_argument("--mirror-back", nargs=3, action="append", default=[],
                        metavar=("BONE", "INDEX", "FACE"), help="mirror a painted side on its back")
    parser.add_argument("--parent", default="minecraft:block/block")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    if not (args.geo and args.out and args.texture):
        parser.error("geo, out and texture are required")
    model, bases, dyes, glows = convert(args.geo, args.texture, args.glow, args.dye, args.parent,
                                        glass=args.glass, overlays=args.overlay,
                                        skip_bones=args.skip_bone, ghost=args.ghost,
                                        mirror_backs=args.mirror_back)
    with open(args.out, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(model, handle, indent=2)
        handle.write("\n")
    if args.glass or args.overlay or args.ghost:
        print("%d elements written to %s" % (len(model["elements"]), args.out))
    else:
        print("%d elements, %d dye elements and %d glow elements written to %s"
              % (bases, dyes, glows, args.out))


if __name__ == "__main__":
    main()
