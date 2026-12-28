"""Build the five egg items from the artist's eggs directory.

Run with Python and Pillow. The output root is common/src/main/resources.
Use --opening-only with just the output root to restamp and recut the imported eggs.
Only the flat previews go under --preview. The manifest lives beside this script.
"""
import argparse
import hashlib
import io
import json
import sys
from collections import Counter
from copy import deepcopy
from itertools import product
from pathlib import Path

from PIL import Image

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "dcm2bb"))
import tbl2blockmodel as tbl
import make_cracks
import qr


ROUND = "round/textures/Egg_round.png"
SOURCES = {
    "round": ("egg_round.tbl", ROUND),
    "normal": ("egg_normal.tbl", ROUND),
    "tall_3": ("egg_tall_3.tbl", "normal/textures/egg_normal.png"),
    "tyrannosaurus": (
        "egg_tyranosaurus.tbl",
        "tyrannosaurus/textures/TyrannosaurusEgg-texturemap.png",
    ),
    "velociraptor": (
        "egg_velociraptor.tbl",
        "velociraptor/textures/VelociraptorEgg-pn.png",
    ),
}
SHELL_SIZE = 64
STAMP_OFFSET = 0.01
CRACK_OFFSET = 0.02
CUSTOM_DATA = "minecraft:custom_model_data"
VIDEO = "https://youtu.be/HuYUoLM8BNA"
STAMP_TEXELS_PER_PIXEL = 88
MODULE = 8
QUIET = 4


def widest_box(elements):
    return max(elements, key=lambda box: box["to"][0] - box["from"][0])


def check_stamp(root, name):
    """Read the north face from outside. Its upper left corner has maximum X and Y."""
    def model(suffix):
        return json.loads((root / f"models/egg/{name}{suffix}.json").read_bytes())

    shell = widest_box(model("")["elements"])
    layer = model("_stamp")
    if len(layer["elements"]) != 1:
        raise ValueError(f"{name}: expected a single stamp")
    box = layer["elements"][0]
    if set(box["faces"]) != {"north"} or "rotation" in box:
        raise ValueError(f"{name}: stamp must face north")
    for edge in ("from", "to"):
        x, y, z = shell[edge]
        if box[edge] != tbl.rounded([x, y, z - STAMP_OFFSET]):
            raise ValueError(f"{name}: stamp is off the largest box")

    face = box["faces"]["north"]
    texture = layer["textures"][face["texture"].removeprefix("#")]
    if texture != f"projectnublar:item/egg/{name}_stamp" or "tintindex" in face:
        raise ValueError(f"{name}: wrong stamp texture or tint")
    image = Image.open(root / f"textures/item/egg/{name}_stamp.png").convert("RGBA")
    image = outside_view(image, face)
    scale = [(box["to"][i] - box["from"][i]) / image.size[i] for i in range(2)]
    symbol, step, offset = read_squares(image, scale)
    if qr.decode(symbol) != VIDEO:
        raise ValueError(f"{name}: wrong video")
    print(name, "centre offset", offset, "square", step * scale[0], VIDEO)


def outside_view(image, face):
    """Apply the model UV rectangle, then its clockwise face rotation."""
    u, v, s, t = face["uv"]
    if min(u, v, s, t) < 0 or max(u, v, s, t) > 16 or (s - u) * (t - v) <= 0:
        raise ValueError("Invalid or mirrored stamp UVs")
    crop = [a * b / 16 for a, b in zip(face["uv"], image.size * 2)]
    if any(not p.is_integer() for p in crop):
        raise ValueError("Stamp UV cuts a texel")
    left, top, right, bottom = map(int, crop)
    image = image.crop((min(left, right), min(top, bottom), max(left, right), max(top, bottom)))
    if u > s:
        image = image.transpose(Image.Transpose.ROTATE_180)
    rotation = face.get("rotation", 0)
    if rotation not in (0, 90, 180, 270):
        raise ValueError("Invalid face rotation")
    return image.rotate(-rotation, expand=True)


def read_squares(image, scale):
    """Find the ink independently of the size and placement used when printing."""
    # The code is black print on the bare shell, as on the artist's eggs: no background.
    if {colour for _, colour in image.getcolors(image.width * image.height)
            } != {(0, 0, 0, 0), (0, 0, 0, 255)}:
        raise ValueError("The stamp must be only black squares on a clear picture")
    ink = Image.new("L", image.size, 255)
    ink.paste(image.convert("L"), mask=image.getchannel("A"))
    start_x, start_y, end_x, end_y = ink.point(lambda p: 255 - p).getbbox() or (0, 0, 0, 0)
    step, remainder = divmod(end_x - start_x, 25)
    if remainder or not step or end_y - start_y != 25 * step:
        raise ValueError("Expected a square 25-module symbol")
    if min(start_x, start_y, image.width - end_x, image.height - end_y) < step:
        raise ValueError("Quiet zone is less than one square")
    # The old normal stamp used 140 texels across 25 squares at 64 texels per model pixel.
    if step * min(scale) < 140 / (25 * 64) or abs(scale[0] - scale[1]) > 1e-8:
        raise ValueError("Small or stretched squares")
    offset = [(a + b - size) * unit / 2 for a, b, size, unit in
              zip((start_x, start_y), (end_x, end_y), image.size, scale)]
    if max(map(abs, offset)) > .5:
        raise ValueError(f"Stamp is off centre by {offset}")
    symbol = []
    for y in range(start_y, end_y, step):
        row = []
        for x in range(start_x, end_x, step):
            low, high = ink.crop((x, y, x + step, y + step)).getextrema()
            if low != high or low not in (0, 255):
                raise ValueError(f"Damaged square at {x}, {y}")
            row.append(int(low == 0))
        symbol.append(row)
    return symbol, step, offset


def faces(elements):
    for cube in elements:
        for side, face in cube["faces"].items():
            yield cube, side, face


def rectangle(face, size):
    """Pillow uses increasing, half-open pixel intervals even for reversed model UVs."""
    u, v, s, t = (round(value * size / tbl.BLOCK_PIXELS) for value in face["uv"])
    return min(u, s), min(v, t), max(u, s), max(v, t)


def pixels(box):
    left, top, right, bottom = box
    return product(range(left, right), range(top, bottom))


def png_bytes(image):
    data = io.BytesIO()
    image.save(data, format="PNG")
    return data.getvalue()


def shell_bytes(path, elements):
    original = Image.open(path).convert("RGBA")
    if original.size != (SHELL_SIZE, SHELL_SIZE):
        raise ValueError(f"{path}: expected a 64 by 64 shell")
    covered = {p for _, _, face in faces(elements) for p in pixels(rectangle(face, SHELL_SIZE))}
    all_pixels = list(pixels((0, 0, SHELL_SIZE, SHELL_SIZE)))
    opaque = [p for p in all_pixels if original.getpixel(p)[3] == 255]
    holes = covered.difference(opaque)
    if not holes:
        return path.read_bytes()

    replacements = {}
    for x, y in holes:
        nearest = min(opaque, key=lambda p: (p[0] - x) ** 2 + (p[1] - y) ** 2)
        replacements[x, y] = original.getpixel(nearest)

    repaired = original.copy()
    for point, color in replacements.items():
        repaired.putpixel(point, color)
    data = png_bytes(repaired)
    decoded = Image.open(io.BytesIO(data)).convert("RGBA")
    changed = {p: decoded.getpixel(p) for p in all_pixels
               if decoded.getpixel(p) != original.getpixel(p)}
    if changed != replacements:
        raise ValueError(f"{path}: shell changes differ from the uncovered face pixels")
    return data


def stamp_layer(elements):
    """Print the 25-square symbol on one north face. Four clear squares surround it."""
    box = widest_box(elements)
    width, height = (round(STAMP_TEXELS_PER_PIXEL * (box["to"][i] - box["from"][i]))
                     for i in range(2))
    # Eight texels per square give a three-model-pixel stamp including the border.
    symbol = qr.encode(VIDEO)
    side = (len(symbol) + 2 * QUIET) * MODULE
    if min(width, height) < side:
        raise ValueError(f"{width} by {height} face cannot hold a {side} texel stamp")
    stamp = Image.new("RGBA", (width, height))
    left, top = (width - side) // 2, (height - side) // 2
    for y, row in enumerate(symbol, QUIET):
        for x, dark in enumerate(row, QUIET):
            if dark:
                u, v = left + MODULE * x, top + MODULE * y
                stamp.paste("black", (u, v, u + MODULE, v + MODULE))

    layer = {"name": box["name"], "faces": {
        "north": {"uv": [0, 0, 16, 16], "texture": "#texture"}}}
    for edge in ("from", "to"):
        x, y, z = box[edge]
        layer[edge] = tbl.rounded([x, y, z - STAMP_OFFSET])
    return [layer], stamp


def stamp_files(name, layers, stamp):
    texture = f"projectnublar:item/egg/{name}"
    textures = {"texture": texture + "_stamp", "particle": texture + "_shell"}
    return {f"models/egg/{name}_stamp.json": json_bytes({"textures": textures, "elements": layers}),
            f"textures/item/egg/{name}_stamp.png": png_bytes(stamp)}


# As in the viewer, signed one-based axes give the normal and increasing U, V.
DIRECTIONS = {
    "north": (-3, -1, -2), "south": (3, 1, -2), "east": (1, -3, -2),
    "west": (-1, 3, -2), "up": (2, 1, 3), "down": (-2, 1, -3),
}
PIXEL = 0.5
CENTER = 8
# The first three pieces share the cap's motion until it hits the ground.
PIECES = ("cap_front", "cap_back", "cap_right", "LF", "RF", "LB", "RB")


def shell_grid(boxes, profile):
    """Hollow the union of the boxes by one texel, preserving the overlapping ledges."""
    ring, split = profile["ring"], profile["split"]
    radii = [round(box["to"][0] - CENTER, 6) for box in boxes]
    radius = radii[1]
    span = len(ring) // 4
    xs = {i * PIXEL - radius for i in range(span + 1)}
    xs.update(value for _, x, z in split for value in (x, z))
    xs.update(value for r in radii for value in (r, -r, r - PIXEL, PIXEL - r))
    xs = sorted({round(value, 6) for value in xs})
    edges = [box[key][1] for box in boxes for key in ("from", "to")]
    ys = set(ring) | {y for y, _, _ in split}
    ys.update(round(y + delta, 6) for y in edges for delta in (-PIXEL, 0, PIXEL))
    ys = sorted(y for y in ys if 0 <= y <= max(edges))

    def widest(y):
        return max((i for i, box in enumerate(boxes) if box["from"][1] <= y < box["to"][1]),
                   key=radii.__getitem__, default=None)

    def midpoints(values):
        return [(a + b) / 2 for a, b in zip(values, values[1:])]

    cells = {}
    horizontal = list(enumerate(midpoints(xs)))
    for j, y in enumerate(midpoints(ys)):
        box = widest(y)
        neighbors = [widest(y + delta) for delta in (-PIXEL, 0, PIXEL)]
        inner = min(radii[i] if i is not None else 0 for i in neighbors) - PIXEL
        _, sx, sz = next(row for row in reversed(split) if row[0] <= y)
        for (i, x), (k, z) in product(horizontal, repeat=2):
            distance = max(abs(x), abs(z))
            if distance >= radii[box]:
                continue
            part = None
            if distance >= inner:
                side = (3 if x < 0 else 1) if abs(x) > abs(z) else (0 if z < 0 else 2)
                across = (x, z, -x, -z)[side]
                column = int((across + radius) / PIXEL)
                if y >= ring[side * span + column]:
                    # Continue the long fracture over the crown. Only its wider half
                    # splits a second time, along the existing front/back cut.
                    part = "cap_right" if x >= sx else ("cap_front" if z < sz else "cap_back")
                else:
                    part = ("L" if x < sx else "R") + ("F" if z < sz else "B")
            cells[i, j, k] = (part, box)

    join_chips(cells)
    return ([round(CENTER + x, 6) for x in xs], ys,
            [round(CENTER + z, 6) for z in xs]), cells


def join_chips(cells):
    """Where two steps cross, keep a detached pixel on a face neighbor on its side of the rim."""
    for part in PIECES:
        remaining = {pos for pos, (key, _) in cells.items() if key == part}
        groups = []
        while remaining:
            group = [remaining.pop()]
            neighbors = Counter()
            for pos in group:
                for axis in range(3):
                    for delta in (-1, 1):
                        point = list(pos)
                        point[axis] += delta
                        other = tuple(point)
                        if other in remaining:
                            group.append(other)
                            remaining.remove(other)
                        key = cells.get(other, (None,))[0]
                        if key and key != part and key.startswith("cap") == part.startswith("cap"):
                            neighbors[key] += 1
            groups.append((group, neighbors))
        for group, neighbors in sorted(groups, key=lambda pair: len(pair[0]))[:-1]:
            attached = max(neighbors, key=lambda key: (neighbors[key], key))
            for pos in group:
                cells[pos] = attached, cells[pos][1]


def rectangles(tiles):
    """Greedily join coplanar tiles with the same piece, source box and material."""
    for u, v in sorted(tiles, key=lambda pair: pair[::-1]):
        key = tiles.get((u, v))
        if key is None:
            continue
        right, bottom = u + 1, v + 1
        while tiles.get((right, v)) == key:
            right += 1
        while all(tiles.get((x, bottom)) == key for x in range(u, right)):
            bottom += 1
        for point in product(range(u, right), range(v, bottom)):
            del tiles[point]
        yield key, u, v, right, bottom


def surfaces(grid, cells):
    """Emit each boundary once per visible side. Skip the void and same-piece neighbors."""
    for side, (normal, u, v) in DIRECTIONS.items():
        a, b, c = (abs(axis) - 1 for axis in (normal, u, v))
        planes = {}
        for pos, (part, box) in cells.items():
            if part is None:
                continue
            adjacent = list(pos)
            adjacent[a] += 1 if normal > 0 else -1
            other = cells.get(tuple(adjacent))
            if other and other[0] == part:
                continue
            plane = pos[a] + (normal > 0)
            tiles = planes.setdefault(plane, {})
            tiles[pos[b], pos[c]] = (part, box, "inner" if other else "shell")
        for plane, tiles in planes.items():
            for key, left, top, right, bottom in rectangles(tiles):
                lo, hi = [0] * 3, [0] * 3
                lo[a] = hi[a] = grid[a][plane]
                lo[b], hi[b] = grid[b][left], grid[b][right]
                lo[c], hi[c] = grid[c][top], grid[c][bottom]
                yield key, side, lo, hi


def panel(source, side, lo, hi, material):
    """Crop a face in its original coordinate system, including reversed UVs."""
    _, u, v = DIRECTIONS[side]
    original = source["faces"][side]["uv"]

    def coordinate(axis, index, start, end):
        i = abs(axis) - 1
        low, high = source["from"][i], source["to"][i]
        fraction = ((start[i] - low) if axis > 0 else (high - end[i])) / (high - low)
        value = original[index] + fraction * (original[index + 2] - original[index])
        return round(value, 8)

    uv = [coordinate(u, 0, lo, hi), coordinate(v, 1, lo, hi),
          coordinate(u, 0, hi, lo), coordinate(v, 1, hi, lo)]
    face = {"texture": "#" + material, "uv": uv}
    if material in ("shell", "inner", "crack_2"):
        face["tintindex"] = 0
    return {"from": lo, "to": hi, "faces": {side: face}}


def pieces(name, boxes, stamps, cracks, profile):
    # The stamp is translated along its normal. The crack layer expands all six
    # sides. Map shared ledges to the same planes on both adjoining boxes.
    expanded = [{}, {}, {}]
    for i, (box, layer) in enumerate(zip(boxes, cracks)):
        for key in ("from", "to"):
            for axis in range(3):
                if axis != 1 or (key == "from" and i <= 1) or (key == "to" and i >= 1):
                    expanded[axis][box[key][axis]] = layer[key][axis]

    def expand(point):
        return [axis.get(value, value) for value, axis in zip(point, expanded)]

    def shift(point, side):
        return tbl.rounded([x + STAMP_OFFSET * n for x, n in zip(point, tbl.FACE_NORMALS[side])])

    stamp, = stamps
    stamped_box = widest_box(boxes)
    parts = {key: [] for key in PIECES}
    for (part, index, material), side, lo, hi in surfaces(*shell_grid(boxes, profile)):
        box = boxes[index]
        elements = parts[part]
        elements.append(panel(box, side, lo, hi, material))
        if material == "inner":
            continue
        if box is stamped_box and side in stamp["faces"]:
            elements.append(panel(stamp, side, shift(lo, side), shift(hi, side), "stamp"))
        for layer in ("crack_2", "crack_2_highlight"):
            elements.append(panel(cracks[index], side, expand(lo), expand(hi), layer))

    textures = {key: f"projectnublar:item/egg/{name}_{key}"
                for key in ("shell", "stamp", "crack_2", "crack_2_highlight", "inner")}
    textures["particle"] = textures["shell"]
    for elements in parts.values():
        yield {"textures": textures, "elements": elements}


def plain_piece(piece):
    """Leave out the stamp, which has panels of its own in front of the shell."""
    return {"textures": {key: path for key, path in piece["textures"].items() if key != "stamp"},
            "elements": [panel for panel in piece["elements"]
                         if all(face["texture"] != "#stamp" for face in panel["faces"].values())]}


def opening_files(name, boxes, stamps, shell, stamp):
    stages, profile = make_cracks.make(name, boxes, stamps, shell, stamp)
    inner = shell.point([round(i * .56) for i in range(256)] * 3 + list(range(256)))
    files = {f"textures/item/egg/{name}_inner.png": png_bytes(inner)}
    # Use the shell on every recut so the offset and the face count stay constant.
    cracks = deepcopy(boxes)
    for cube in cracks:
        cube["from"] = tbl.rounded([v - CRACK_OFFSET for v in cube["from"]])
        cube["to"] = tbl.rounded([v + CRACK_OFFSET for v in cube["to"]])
    for _, _, face in faces(cracks):
        face["tintindex"] = 0
    highlights = deepcopy(cracks)
    for _, _, face in faces(highlights):
        del face["tintindex"]
        face["texture"] = "#highlight"
    for stage, (dark, light) in enumerate(stages, 1):
        key = f"{name}_crack_{stage}"
        files[f"textures/item/egg/{key}.png"] = png_bytes(dark)
        files[f"textures/item/egg/{key}_highlight.png"] = png_bytes(light)
        textures = {"texture": f"projectnublar:item/egg/{key}",
                    "highlight": f"projectnublar:item/egg/{key}_highlight",
                    "particle": f"projectnublar:item/egg/{name}_shell"}
        files[f"models/egg/{key}.json"] = json_bytes(
            {"textures": textures, "elements": cracks + highlights})
    item, shell_item = definitions(name)
    files[f"items/egg/{name}.json"] = json_bytes(item)
    files[f"items/egg/{name}_shell.json"] = json_bytes(shell_item)
    for i, piece in enumerate(pieces(name, boxes, stamps, cracks, profile)):
        key = f"{name}_piece_{i}"
        files[f"models/egg/{key}.json"] = json_bytes(piece)
        model = item_model(key)
        plain = plain_piece(piece)
        if len(plain["elements"]) < len(piece["elements"]):
            files[f"models/egg/{key}_plain.json"] = json_bytes(plain)
            model = condition(0, model, item_model(key + "_plain"))
        files[f"items/egg/{key}.json"] = json_bytes({"model": model})
    return files, Image.alpha_composite(*stages[-1])


def item_model(name, tinted=True):
    node = {"type": "minecraft:model", "model": f"projectnublar:egg/{name}"}
    if tinted:
        node["tints"] = [{"type": CUSTOM_DATA, "index": 0, "default": -1}]
    return node


def condition(index, yes, no):
    return {"type": "minecraft:condition", "property": CUSTOM_DATA, "index": index,
            "on_true": yes, "on_false": no}


def broken_model(model):
    elements = model["elements"]
    widest = widest_box(elements)
    kept, omitted = [], []
    for cube in elements:
        (kept if cube["from"][1] <= widest["from"][1] else omitted).append(cube)

    def boxes(cubes):
        return [{k: cube[k] for k in ("name", "from", "to")} for cube in cubes]

    return {**model, "elements": kept}, {"kept": boxes(kept), "left_out": boxes(omitted)}


def bounds(elements):
    # All five converted eggs have axis-aligned boxes, including mcScale.
    if any("rotation" in cube for cube in elements):
        raise ValueError("Egg bounds require axis-aligned elements")
    low = [min(cube["from"][i] for cube in elements) for i in range(3)]
    high = [max(cube["to"][i] for cube in elements) for i in range(3)]
    width = max(high[i] - low[i] for i in (0, 2))
    return {"width": width / tbl.BLOCK_PIXELS, "height": (high[1] - low[1]) / tbl.BLOCK_PIXELS,
            "lowest_y": low[1] / tbl.BLOCK_PIXELS}


def definitions(name):
    empty = {"type": "minecraft:empty"}
    cracks = {
        "type": "minecraft:range_dispatch", "property": CUSTOM_DATA, "index": 0,
        "entries": [{"threshold": n, "model": item_model(f"{name}_crack_{n}")} for n in (1, 2)],
        "fallback": empty,
    }
    intact = {"type": "minecraft:composite", "models": [
        item_model(name), condition(0, item_model(name + "_stamp", tinted=False), empty), cracks,
    ]}
    return ({"model": condition(1, item_model(name + "_broken"), intact)},
            {"model": item_model(name, tinted=False)})


def preview(shell, stamp, cracks, elements):
    # Place the outside view back on the shell's reversed north UVs.
    flat = Image.new("RGBA", shell.size)
    for _, _, face in faces(elements):
        box = rectangle(face, SHELL_SIZE)
        flat.paste(shell.crop(box), box)
    flat = flat.resize((2048, 2048), Image.Resampling.NEAREST)
    box = widest_box(elements)
    face = box["faces"]["north"]
    left, top, right, bottom = rectangle(face, flat.width)
    patch = stamp.resize((right - left, bottom - top), Image.Resampling.NEAREST)
    u, v, s, t = face["uv"]
    if u > s:
        patch = patch.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    if v > t:
        patch = patch.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
    flat.alpha_composite(patch, (left, top))
    flat.alpha_composite(cracks.resize(flat.size, Image.Resampling.NEAREST))
    return flat.crop(flat.getbbox())


def json_bytes(value):
    return (json.dumps(value, indent=2) + "\n").encode("utf-8")


def build_egg(assets, name):
    filename, shell_path = SOURCES[name]
    texture = f"projectnublar:item/egg/{name}"
    model = tbl.convert(assets / name / "model/tbl" / filename, texture + "_shell", None)
    elements = model["elements"]
    shell = shell_bytes(assets / shell_path, elements)
    layers, stamp = stamp_layer(elements)
    files = {f"textures/item/egg/{name}_shell.png": shell}

    files.update(stamp_files(name, layers, stamp))
    imported = Image.open(io.BytesIO(shell)).convert("RGBA")
    opening, second = opening_files(name, elements, layers, imported, stamp)
    files.update(opening)
    picture = preview(imported, stamp, second, elements)

    for _, _, face in faces(elements):
        face["tintindex"] = 0
    broken, boxes = broken_model(model)
    files[f"models/egg/{name}.json"] = json_bytes(model)
    files[f"models/egg/{name}_broken.json"] = json_bytes(broken)
    return files, png_bytes(picture), {"bounds": bounds(elements), **boxes}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)
    return hashlib.sha256(path.read_bytes()).hexdigest()


def is_current(target, data):
    """Each Pillow version packs a PNG in its own way, so its pixels decide."""
    if not target.is_file():
        return False
    old = target.read_bytes()
    if old == data or target.suffix != ".png":
        return old == data
    before, after = (Image.open(io.BytesIO(png)).convert("RGBA") for png in (old, data))
    return before.size == after.size and before.tobytes() == after.tobytes()


def recut(name, resources):
    root = resources / "assets/projectnublar"

    def elements(suffix):
        path = root / f"models/egg/{name}{suffix}.json"
        return json.loads(path.read_bytes())["elements"]

    def image(suffix):
        return Image.open(root / f"textures/item/egg/{name}_{suffix}.png").convert("RGBA")

    boxes = elements("")
    layers, stamp = stamp_layer(boxes)
    files, _ = opening_files(name, boxes, layers, image("shell"), stamp)
    files.update(stamp_files(name, layers, stamp))
    return files, None, {}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("assets", type=Path, nargs="?")
    parser.add_argument("output", type=Path)
    parser.add_argument("--preview", type=Path)
    parser.add_argument("--opening-only", action="store_true")
    args = parser.parse_args()
    if not args.opening_only and (not args.assets or not args.preview):
        parser.error("A full import requires the artist directory and --preview")

    # Validate all five inputs before replacing any resources.
    eggs = {}
    for name in SOURCES:
        try:
            eggs[name] = (recut(name, args.output) if args.opening_only
                          else build_egg(args.assets, name))
        except ValueError as error:
            parser.error(f"{name}: {error}")
    root = args.output / "assets/projectnublar"
    path = Path(__file__).with_name("egg_manifest.json")
    manifest = json.loads(path.read_bytes()) if args.opening_only else {}
    for name, (files, picture, entry) in eggs.items():
        record = manifest.setdefault(name, entry)
        hashes = record.setdefault("sha256", {})
        for file, data in sorted(files.items()):
            target = root / file
            if args.opening_only and is_current(target, data):
                hashes[file] = hashlib.sha256(target.read_bytes()).hexdigest()
            else:
                hashes[file] = write(target, data)
        check_stamp(root, name)
        record["sha256"] = dict(sorted(hashes.items()))
        if picture is not None:
            record["preview_sha256"] = write(args.preview / f"{name}.png", picture)
        print(name, record["bounds"])
    write(path, json_bytes(manifest))


if __name__ == "__main__":
    main()
