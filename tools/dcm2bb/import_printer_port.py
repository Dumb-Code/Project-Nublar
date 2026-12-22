"""Import only the Egg Printer's rear cable port from the staged 1e21d732 files."""
import json
from pathlib import Path

from PIL import Image

from split_processor_bones import format_geo


ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "build/f1.7/port"
ASSETS = ROOT / "common/src/main/resources/assets/projectnublar"
MODEL = ASSETS / "geckolib/models/block/egg_printer.geo.json"
TEXTURE = ASSETS / "textures/block/egg_printer.png"
MOUTH = [0, 8, 8]
PORT_AREA = (110, 126, 128, 128)


def game_cube(element):
    start, end = element["from"], element["to"]
    # Drop only the floating-point noise from Blockbench and the subtraction.
    origin = [8 - end[0], start[1], start[2]]
    cube = {"origin": [round(value, 12) for value in origin],
            "size": [round(b - a, 12) for a, b in zip(start, end)]}
    if "rotation" in element:
        x, y, z = element["origin"]
        cube["pivot"] = [8 - x, y, z]
        rx, ry, rz = element["rotation"]
        cube["rotation"] = [-rx, -ry, rz]
    faces = {}
    for name, face in element["faces"].items():
        if face.get("texture") is None:
            continue
        u, v, end_u, end_v = face["uv"]
        if name in ("up", "down"):
            u, v, end_u, end_v = end_u, end_v, u, v
        faces[name] = {"uv": [u, v], "uv_size": [end_u - u, end_v - v]}
    cube["uv"] = faces
    return cube


def artist_cubes():
    source = json.loads((SOURCE / "egg_printer.bbmodel").read_bytes())
    elements = {element["uuid"]: element for element in source["elements"]}
    groups = {}

    def visit(group):
        cubes = []
        for child in group["children"]:
            if isinstance(child, dict):
                visit(child)
            elif elements[child]["type"] == "cube":
                cubes.append(game_cube(elements[child]))
        groups[group["name"]] = cubes

    visit(source["outliner"][0])
    return groups


def wall_pieces(bones, source):
    # Remove each match once. Only the two original walls may be left over.
    for name, count in (("Panel", 2), ("Egg", 3), ("Door", 13)):
        remaining = bones[name]["cubes"].copy()
        if len(remaining) != count or len(source[name]) != count:
            raise SystemExit(f"Expected {count} cubes in {name} in both models.")
        for cube in source[name]:
            if cube not in remaining:
                raise SystemExit(f"{name} cube does not match at {cube['origin']}.")
            remaining.remove(cube)

    body = bones["Body"]["cubes"]
    if (len(body) != 22 or box(body[12]) != ([-5, 4, -10], [5, 10, 18])
            or box(body[19]) != ([0, 2, 6], [16, 14, 2])):
        raise SystemExit("Expected the original side and back walls at Body 12 and 19.")
    remaining = body.copy()
    pieces = []
    for cube in source["Body"]:
        if cube in remaining:
            remaining.remove(cube)
        else:
            pieces.append(cube)
    if remaining != [body[12], body[19]] or len(pieces) != 8:
        raise SystemExit("Expected 20 matching Body cubes and eight new wall pieces.")
    return pieces


def box(cube):
    return cube["origin"], cube["size"]


def add_port(bones):
    by_name = {bone["name"]: bone for bone in bones}
    if "power_port" in by_name:
        raise SystemExit("The Egg Printer already has a cable port.")
    source = artist_cubes()
    pieces = wall_pieces(by_name, source)
    ports = json.loads((SOURCE / "power_ports.json").read_bytes())
    mouth = ports["machines"]["egg_printer"]["ports"][0]["mod_mouth"]
    port = source["power_port"]
    if mouth != MOUTH or len(port) != 5 or any("rotation" in c for c in pieces + port):
        raise SystemExit("Unexpected port position, cube count or rotation.")
    side = [c for c in pieces if c["origin"][0] < 0]
    back = [c for c in pieces if c["origin"][0] >= 0]
    if len(side) != 4 or len(back) != 4:
        raise SystemExit("Each wall must have four pieces.")
    body = by_name["Body"]
    body["cubes"][19:20] = back
    body["cubes"][12:13] = side
    bones.insert(bones.index(body) + 1, {"name": "power_port", "parent": "Body",
                                         "pivot": MOUTH, "cubes": port})


def port_texture():
    with Image.open(SOURCE / "egg_printer.png") as artist:
        patch = artist.crop(PORT_AREA).convert("RGBA")
    with Image.open(TEXTURE) as original:
        texture = original.copy()
    if texture.mode != "RGBA" or texture.size != (128, 128):
        raise SystemExit("Expected a 128 by 128 RGBA game texture.")
    count = 0
    for y in range(patch.height):
        for x in range(patch.width):
            pixel = patch.getpixel((x, y))
            if pixel[3] == 0:
                continue
            position = (PORT_AREA[0] + x, PORT_AREA[1] + y)
            if texture.getpixel(position)[3] != 0:
                raise SystemExit(f"The game texture already uses {position}.")
            texture.putpixel(position, pixel)
            count += 1
    if count != 24:
        raise SystemExit(f"Expected 24 port pixels, found {count}.")
    return texture


def main():
    model = json.loads(MODEL.read_bytes())
    add_port(model["minecraft:geometry"][0]["bones"])
    texture = port_texture()
    MODEL.write_bytes(format_geo(model).encode("utf-8"))
    texture.save(TEXTURE)
    print("Matched 38 original cubes. Imported eight wall pieces, five port cubes and 24 pixels.")


if __name__ == "__main__":
    main()
