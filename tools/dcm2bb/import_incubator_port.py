"""Import only the Incubator's rear cable port from the staged 1e21d73 files.

Run once, after fix_incubator_arm.py. It proves the rule of the two files before it writes.
"""
import json
from pathlib import Path

from PIL import Image

from split_processor_bones import format_geo


ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "build/f1.8/port"
ASSETS = ROOT / "common/src/main/resources/assets/projectnublar"
MODEL = ASSETS / "geckolib/models/block/incubator.geo.json"
TEXTURE = ASSETS / "textures/block/incubator.png"
MOUTH = [16, 8, 8]
PORT_AREA = (110, 124, 128, 128)
PORT_CUBES = 6
PORT_PIXELS = 36
PROVED_CUBES = 28
# The artist's model turned by 180 degrees, with the arm on the master block.
TURNED_SIDE = {"north": "south", "south": "north", "east": "west", "west": "east",
               "up": "up", "down": "down"}
# The game holds the lamp cap 0.01 px off the dome.
ARTIST_CAP = [11, 29, -5]
GAME_CAP = [11, 29.01, -5]


def tidy(value):
    """Drop the floating-point noise of Blockbench, and write a whole number without a point."""
    value = round(value, 5)
    return int(value) if value == int(value) else value


def turned_point(point):
    x, y, z = point
    return [tidy(x + 16), tidy(y), tidy(-z)]


def game_cube(element):
    start, end = element["from"], element["to"]
    cube = {"origin": turned_point([start[0], start[1], end[2]]),
            "size": [tidy(b - a) for a, b in zip(start, end)]}
    if "rotation" in element:
        rx, ry, rz = element["rotation"]
        cube["pivot"] = turned_point(element["origin"])
        cube["rotation"] = [tidy(rx), tidy(-ry), tidy(-rz)]
    faces = {}
    for name, face in element["faces"].items():
        if face.get("texture") is None:
            continue
        u, v, end_u, end_v = face["uv"]
        flat = name in ("up", "down")
        if flat:
            u, v, end_u, end_v = end_u, end_v, u, v
        faces[TURNED_SIDE[name]] = {"uv": [u, v], "uv_size": [end_u - u, end_v - v]}
        if flat:
            faces[TURNED_SIDE[name]]["uv_rotation"] = 180
    cube["uv"] = faces
    return cube


def artist_groups():
    source = json.loads((SOURCE / "incubator_02.bbmodel").read_bytes())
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


def rounded(value):
    if isinstance(value, dict):
        return {key: rounded(child) for key, child in value.items()}
    if isinstance(value, list):
        return [rounded(child) for child in value]
    return round(value, 4)


def prove_rule(bones, groups):
    """Match each cube of the artist's body and cover to one cube of the game's file."""
    remaining = [rounded(cube) for name in ("body", "cover", "nest", "bedding", "arm_base")
                 for cube in bones[name]["cubes"]]
    artist = [rounded(cube) for name in ("body", "cover") for cube in groups[name]]
    if len(remaining) != PROVED_CUBES or len(artist) != PROVED_CUBES:
        raise SystemExit(f"Expected {PROVED_CUBES} cubes, found {len(artist)} of the artist "
                         f"and {len(remaining)} of the game.")
    caps = 0
    for cube in artist:
        if cube["origin"] == ARTIST_CAP:
            cube["origin"] = GAME_CAP
            caps += 1
        if cube not in remaining:
            raise SystemExit(f"No game cube is equal to the artist's cube {cube}.")
        remaining.remove(cube)
    if caps != 1:
        raise SystemExit(f"Expected one lamp cap at {ARTIST_CAP}, found {caps}.")


def add_port(bones):
    by_name = {bone["name"]: bone for bone in bones}
    if "power_port" in by_name:
        raise SystemExit("The Incubator already has a cable port.")
    if "bedding" not in by_name:
        raise SystemExit("Run fix_incubator_arm.py first.")
    groups = artist_groups()
    prove_rule(by_name, groups)

    ports = json.loads((SOURCE / "power_ports.json").read_bytes())
    port = ports["machines"]["incubator_01 and incubator_02"]["ports"][0]
    if port["mod_mouth"] != MOUTH or turned_point(port["mouth"]) != MOUTH:
        raise SystemExit(f"The rule does not give the mouth {MOUTH}: {port}.")
    cubes = groups["power_port"]
    if len(cubes) != PORT_CUBES or any("rotation" in cube for cube in cubes):
        raise SystemExit(f"Expected {PORT_CUBES} port cubes with no rotation.")
    bones.insert(bones.index(by_name["body"]) + 1,
                 {"name": "power_port", "parent": "body", "pivot": MOUTH, "cubes": cubes})


def port_texture():
    with Image.open(SOURCE / "incubator_02.png") as artist:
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
    if count != PORT_PIXELS:
        raise SystemExit(f"Expected {PORT_PIXELS} port pixels, found {count}.")
    return texture


def main():
    model = json.loads(MODEL.read_bytes())
    add_port(model["minecraft:geometry"][0]["bones"])
    texture = port_texture()
    MODEL.write_bytes(format_geo(model).encode("utf-8"))
    texture.save(TEXTURE)
    print(f"Matched {PROVED_CUBES} cubes, the lamp cap with its known 0.01 px. "
          f"Imported {PORT_CUBES} port cubes and {PORT_PIXELS} pixels.")


if __name__ == "__main__":
    main()
