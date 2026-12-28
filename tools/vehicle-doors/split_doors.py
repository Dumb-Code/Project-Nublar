"""Cut the doors of the Jeep models out of the bone "body" into bones of their own.

The artist's cubes stay as they are, each with its texels. They only move to the bones "door_left"
and "door_right", which the game swings. The one cube that a door shares with the body, the sill, is
cut in two on a line between two texels. No texture changes. See README.md.

    python -B tools/vehicle-doors/split_doors.py            write the models that changed
    python -B tools/vehicle-doors/split_doors.py --check    write nothing, fail when one differs
"""

import argparse
import copy
import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BEFORE = ROOT / "common/src/test/resources/vehicle-doors"
MODELS = ROOT / "common/src/main/resources/assets/projectnublar/geckolib/models/entity/vehicle"

JEEPS = ("jeep_open", "jeep_roll_bar", "jeep_soft_top")

# The outer front edge of each door panel, at the middle of its height. A door turns about the
# upright line through it.
HINGES = {"door_left": [12, 14.23, -4.17], "door_right": [-12, 14.23, -4.17]}

# The cubes that are a door as they are: (what it is, origin, size). The file has the left side of
# the vehicle at +x and its nose at -z.
DOORS = {
    "door_left": (
        ("panel", (10.95, 10.73, -4.17), (1.05, 7, 15.1)),
        ("top rail", (10.925, 17.85768, -4.64823), (1.1, 3, 7.1)),
        ("front corner", (10.925, 17.73, -4.17), (1.125, 3, 2.1)),
        ("mirror foot", (11.9883, 19.73, -4.27687), (2, 1, 1.1)),
        ("mirror", (13.9883, 21.73, -4.17687), (3, 3, 1.1)),
        ("mirror arm", (16.19878, 15.35491, -4.27687), (3, 1, 1.1)),
    ),
    "door_right": (
        ("panel", (-12, 10.73, -4.17), (1.05, 7, 15.1)),
        ("top rail", (-12.025, 17.73, -2.17), (1.1, 3, 7.1)),
        ("front corner", (-12.05, 17.73, -4.17), (1.125, 3, 2.1)),
        ("mirror", (-17, 21.73, -4.07), (3, 3, 1.1)),
        ("mirror arm", (-15.47124, 18.22303, -4.17), (3, 1, 1.1)),
        ("mirror foot", (-14, 19.73, -4.17), (2, 1, 1.1)),
    ),
}

# The sign on a door: the open Jeep has a larger one.
SIGNS = {
    "jeep_open": {
        "door_left": ("sign", (12.0625, 9.73, -1.77), (0.05, 7, 8.85)),
        "door_right": ("sign", (-12.1375, 9.73, -1.77), (0.05, 7, 8.85)),
    },
    "jeep_roll_bar": {
        "door_left": ("sign", (12.0625, 10.23, -0.67), (0.05, 6, 8.1)),
        "door_right": ("sign", (-12.1375, 10.23, -0.67), (0.05, 6, 8.1)),
    },
}
SIGNS["jeep_soft_top"] = SIGNS["jeep_roll_bar"]

# The sill under each door goes on behind it. Its front part is painted as the door.
SILLS = {
    "door_left": ("sill", (11, 8.73, -4.17), (1, 2, 17.1)),
    "door_right": ("sill", (-12, 8.73, -4.17), (1.075, 2, 17.1)),
}
SILL_TEXELS = 17
DOOR_TEXELS = 15

# How the texels run on the four long sides of a cube: (axis on the texture, whether they start at
# the front end of the cube).
LONG_SIDES = {
    "west": (0, True),
    "east": (0, False),
    "up": (1, False),
    "down": (1, True),
}

# The exporter of the models writes five decimals.
DECIMALS = 5
SAME = 1e-4


def find(cubes, wanted):
    """Return the index of the one cube with this origin and size."""
    what, origin, size = wanted
    found = [
        index
        for index, cube in enumerate(cubes)
        if all(
            math.isclose(a, b, abs_tol=SAME)
            for a, b in zip(cube["origin"] + cube["size"], origin + size)
        )
    ]
    if len(found) != 1:
        raise ValueError(f"{len(found)} cubes for the {what} at {origin} with the size {size}")
    return found[0]


def part_of_side(face, axis, first, count):
    """Return the face with only some of its texels along one axis of the texture."""
    part = copy.deepcopy(face)
    way = 1 if face["uv_size"][axis] > 0 else -1
    part["uv"][axis] = face["uv"][axis] + way * first
    part["uv_size"][axis] = way * count
    return part


def cut_sill(sill):
    """Return the front part of a sill, for its door, and the rear part, for the body."""
    length = sill["size"][2]
    front_length = round(length * DOOR_TEXELS / SILL_TEXELS, DECIMALS)
    rear_texels = SILL_TEXELS - DOOR_TEXELS
    front = copy.deepcopy(sill)
    rear = copy.deepcopy(sill)
    front["size"][2] = front_length
    rear["origin"][2] = round(sill["origin"][2] + front_length, DECIMALS)
    rear["size"][2] = round(length - front_length, DECIMALS)

    for side, (axis, starts_in_front) in LONG_SIDES.items():
        face = sill["uv"][side]
        if abs(face["uv_size"][axis]) != SILL_TEXELS:
            raise ValueError(f"The side {side} of a sill has not {SILL_TEXELS} texels: {face}")
        front_first, rear_first = (0, DOOR_TEXELS) if starts_in_front else (rear_texels, 0)
        front["uv"][side] = part_of_side(face, axis, front_first, DOOR_TEXELS)
        rear["uv"][side] = part_of_side(face, axis, rear_first, rear_texels)

    # The front part keeps the rear end of the sill as its own. The rear part gets it in front too.
    rear["uv"]["north"] = copy.deepcopy(sill["uv"]["south"])
    return front, rear


def split(name, geometry):
    """Move the doors of a Jeep out of its body, in place."""
    bones = geometry["bones"]
    place = next(index for index, bone in enumerate(bones) if bone["name"] == "body")
    body = bones[place]["cubes"]
    if any(bone["name"] in DOORS for bone in bones):
        raise ValueError("The model has a door bone already")
    print(f"{name}: {len(body)} cubes in the body")

    for step, (door, wanted) in enumerate(DOORS.items(), start=1):
        cubes = []
        for cube in (*wanted, SIGNS[name][door]):
            index = find(body, cube)
            cubes.append(body.pop(index))
        index = find(body, SILLS[door])
        front, body[index] = cut_sill(body[index])
        cubes.append(front)
        moved = ", ".join(cube[0] for cube in (*wanted, SIGNS[name][door]))
        print(f"  {door}: {moved}; the sill is cut at z {body[index]['origin'][2]}")
        bone = {"name": door, "parent": "body", "pivot": HINGES[door], "cubes": cubes}
        bones.insert(place + step, bone)
    print(f"  {len(body)} cubes stay in the body")


def write(value, depth=0):
    """Return the JSON text in the form of Blockbench: tabs, and short things on one line."""
    if isinstance(value, dict) and "uv_size" not in value:
        opening, closing = "{", "}"
        items = [f"{json.dumps(key)}: {write(item, depth + 1)}" for key, item in value.items()]
    elif isinstance(value, list) and any(isinstance(item, dict) for item in value):
        opening, closing = "[", "]"
        items = [write(item, depth + 1) for item in value]
    else:
        return json.dumps(value, ensure_ascii=False)
    tabs = "\t" * depth
    return opening + ",".join(f"\n{tabs}\t{item}" for item in items) + f"\n{tabs}{closing}"


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument(
        "--check", action="store_true", help="write nothing, fail when a model differs"
    )
    check = parser.parse_args().check

    old = 0
    for name in JEEPS:
        model = json.loads((BEFORE / f"{name}.before.geo.json").read_text(encoding="utf-8"))
        split(name, model["minecraft:geometry"][0])
        text = write(model)
        path = MODELS / f"{name}.geo.json"
        if path.read_text(encoding="utf-8") == text:
            state = "up to date"
        elif check:
            old += 1
            state = "DIFFERS from the split model"
        else:
            path.write_text(text, encoding="utf-8", newline="\n")
            state = "written"
        print(f"  {path.name}: {state}")
    if old:
        sys.exit(f"{old} models differ: run python -B tools/vehicle-doors/split_doors.py")


if __name__ == "__main__":
    main()
