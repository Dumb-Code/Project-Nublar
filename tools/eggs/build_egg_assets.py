"""Build the five egg items from the artist's eggs directory.

Run with Python and Pillow. The output root is common/src/main/resources.
Use --opening-only with just the output root to recut the imported eggs.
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


ROUND = "round/textures/Egg_round.png"
NORMAL_QR = "normal/textures/egg_normal_QR code.png"
SOURCES = {
    "round": ("egg_round.tbl", ROUND, "round/textures/Egg_round_QR code.png"),
    "normal": ("egg_normal.tbl", ROUND, NORMAL_QR),
    "tall_3": ("egg_tall_3.tbl", "normal/textures/egg_normal.png", NORMAL_QR),
    "tyrannosaurus": (
        "egg_tyranosaurus.tbl",
        "tyrannosaurus/textures/TyrannosaurusEgg-texturemap.png",
        "tyrannosaurus/textures/TyrannosaurusEgg_QR code-texturemap.png",
    ),
    "velociraptor": (
        "egg_velociraptor.tbl",
        "velociraptor/textures/VelociraptorEgg-pn.png",
        "velociraptor/textures/VelociraptorEgg_QRcode-pn.png",
    ),
}
SHELL_SIZE = 64
STAMP_OFFSET = 0.01
CRACK_OFFSET = 0.02
CUSTOM_DATA = "minecraft:custom_model_data"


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


def stamp_layer(qr, elements):
    """Keep adjacent faces together in one crop, preserving the original UV directions."""
    if qr.size != (2048, 2048):
        raise ValueError(f"Unexpected QR dimensions {qr.size}")
    remaining = qr.getchannel("A")
    hits = []
    for cube, side, face in faces(elements):
        box = rectangle(face, qr.width)
        if qr.crop(box).getbbox():
            hits.append((cube, side, face, box))
            remaining.paste(0, box)
    if not hits or remaining.getbbox():
        raise ValueError("QR stamp missing or outside the shell faces")

    left, top, right, bottom = zip(*(box for _, _, _, box in hits))
    x, y = min(left), min(top)
    crop = qr.crop((x, y, max(right), max(bottom)))
    if max(crop.size) >= qr.width:
        raise ValueError("Stamp crop would ship a full-size QR texture")
    result = []
    for cube, side, face, _ in hits:
        layer = deepcopy(cube)
        normal = tbl.FACE_NORMALS[side]
        for edge in ("from", "to"):
            layer[edge] = tbl.rounded([a + b * STAMP_OFFSET for a, b in zip(cube[edge], normal)])
        patch = layer["faces"][side]
        patch["uv"] = tbl.rounded([
            (value * qr.width - origin * tbl.BLOCK_PIXELS) / extent
            for value, origin, extent in zip(face["uv"], (x, y) * 2, crop.size * 2)
        ])
        layer["faces"] = {side: patch}
        result.append(layer)
    return result, crop, (x, y)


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
    if material in ("shell", "inner"):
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

    printed = {(stamp["from"][1], side): stamp for stamp, side, _ in faces(stamps)}
    parts = {key: [] for key in PIECES}
    for (part, index, material), side, lo, hi in surfaces(*shell_grid(boxes, profile)):
        box = boxes[index]
        elements = parts[part]
        elements.append(panel(box, side, lo, hi, material))
        if material == "inner":
            continue
        stamp = printed.get((box["from"][1], side))
        if stamp:
            elements.append(panel(stamp, side, shift(lo, side), shift(hi, side), "stamp"))
        elements.append(panel(cracks[index], side, expand(lo), expand(hi), "crack_2"))

    textures = {key: f"projectnublar:item/egg/{name}_{key}"
                for key in ("shell", "stamp", "crack_2", "inner")}
    textures["particle"] = textures["shell"]
    for elements in parts.values():
        yield {"textures": textures, "elements": elements}


def opening_files(name, boxes, stamps, shell, stamp, cracks, resources):
    species, _ = make_cracks.NAMES[name]
    data = resources / f"data/projectnublar/species/{species}.json"
    tint = bytes.fromhex(json.loads(data.read_text(encoding="utf8"))["look"]["egg_tint"][1:])
    first, second, profile = make_cracks.make(name, boxes, stamps, shell, stamp, tint)
    inner = shell.point([round(i * .56) for i in range(256)] * 3 + list(range(256)))
    files = {f"textures/item/egg/{name}_{key}.png": png_bytes(image)
             for key, image in (("crack_1", first), ("crack_2", second), ("inner", inner))}
    for i, piece in enumerate(pieces(name, boxes, stamps, cracks, profile)):
        key = f"{name}_piece_{i}"
        files[f"models/egg/{key}.json"] = json_bytes(piece)
        files[f"items/egg/{key}.json"] = json_bytes({"model": item_model(key, tinted=True)})
    return files, second


def item_model(name, tinted=False):
    node = {"type": "minecraft:model", "model": f"projectnublar:egg/{name}"}
    if tinted:
        node["tints"] = [{"type": CUSTOM_DATA, "index": 0, "default": -1}]
    return node


def broken_model(model):
    elements = model["elements"]
    widest = max(elements, key=lambda cube: cube["to"][0] - cube["from"][0])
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
    def model(suffix="", tinted=False):
        return item_model(name + suffix, tinted)

    def condition(index, yes, no):
        return {"type": "minecraft:condition", "property": CUSTOM_DATA, "index": index,
                "on_true": yes, "on_false": no}

    empty = {"type": "minecraft:empty"}
    cracks = {
        "type": "minecraft:range_dispatch", "property": CUSTOM_DATA, "index": 0,
        "entries": [{"threshold": n, "model": model(f"_crack_{n}")} for n in (1, 2)],
        "fallback": empty,
    }
    intact = {"type": "minecraft:composite", "models": [
        model(tinted=True), condition(0, model("_stamp"), empty), cracks,
    ]}
    return {"model": condition(1, model("_broken", tinted=True), intact)}, {"model": model()}


def preview(shell, stamp, position, cracks, elements):
    # Keep the stamp at native resolution. Show only the UVs used by the shell.
    flat = Image.new("RGBA", shell.size)
    for _, _, face in faces(elements):
        box = rectangle(face, SHELL_SIZE)
        flat.paste(shell.crop(box), box)
    flat = flat.resize((2048, 2048), Image.Resampling.NEAREST)
    flat.alpha_composite(stamp, position)
    flat.alpha_composite(cracks.resize(flat.size, Image.Resampling.NEAREST))
    return flat.crop(flat.getbbox())


def json_bytes(value):
    return (json.dumps(value, indent=2) + "\n").encode("utf-8")


def build_egg(assets, name, resources):
    filename, shell_path, qr_path = SOURCES[name]
    texture = f"projectnublar:item/egg/{name}"
    model = tbl.convert(assets / name / "model/tbl" / filename, texture + "_shell", None)
    elements = model["elements"]
    shell = shell_bytes(assets / shell_path, elements)
    qr = Image.open(assets / qr_path).convert("RGBA")
    stamp, crop, position = stamp_layer(qr, elements)
    files = {f"textures/item/egg/{name}_shell.png": shell}

    files[f"textures/item/egg/{name}_stamp.png"] = png_bytes(crop)
    cracks = deepcopy(elements)
    for cube in cracks:
        cube["from"] = tbl.rounded([v - CRACK_OFFSET for v in cube["from"]])
        cube["to"] = tbl.rounded([v + CRACK_OFFSET for v in cube["to"]])
    for suffix, cubes in (("_stamp", stamp), ("_crack_1", cracks), ("_crack_2", cracks)):
        textures = {"texture": texture + suffix, "particle": texture + "_shell"}
        files[f"models/egg/{name}{suffix}.json"] = json_bytes(
            {"textures": textures, "elements": cubes})
    imported = Image.open(io.BytesIO(shell)).convert("RGBA")
    opening, second = opening_files(name, elements, stamp, imported, crop, cracks, resources)
    files.update(opening)
    picture = preview(imported, crop, position, second, elements)

    for _, _, face in faces(elements):
        face["tintindex"] = 0
    broken, boxes = broken_model(model)
    item, shell_item = definitions(name)
    files[f"models/egg/{name}.json"] = json_bytes(model)
    files[f"models/egg/{name}_broken.json"] = json_bytes(broken)
    files[f"items/egg/{name}.json"] = json_bytes(item)
    files[f"items/egg/{name}_shell.json"] = json_bytes(shell_item)
    return files, png_bytes(picture), {"bounds": bounds(elements), **boxes}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)
    return hashlib.sha256(path.read_bytes()).hexdigest()


def recut(name, resources):
    root = resources / "assets/projectnublar"

    def elements(suffix):
        path = root / f"models/egg/{name}{suffix}.json"
        return json.loads(path.read_bytes())["elements"]

    def image(suffix):
        return Image.open(root / f"textures/item/egg/{name}_{suffix}.png").convert("RGBA")

    files, _ = opening_files(name, elements(""), elements("_stamp"), image("shell"),
                             image("stamp"), elements("_crack_2"), resources)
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
                          else build_egg(args.assets, name, args.output))
        except ValueError as error:
            parser.error(f"{name}: {error}")
    root = args.output / "assets/projectnublar"
    path = Path(__file__).with_name("egg_manifest.json")
    manifest = json.loads(path.read_bytes()) if args.opening_only else {}
    for name, (files, picture, entry) in eggs.items():
        record = manifest.setdefault(name, entry)
        hashes = record.setdefault("sha256", {})
        for file, data in sorted(files.items()):
            hashes[file] = write(root / file, data)
        record["sha256"] = dict(sorted(hashes.items()))
        if picture is not None:
            record["preview_sha256"] = write(args.preview / f"{name}.png", picture)
        print(name, record["bounds"])
    write(path, json_bytes(manifest))


if __name__ == "__main__":
    main()
