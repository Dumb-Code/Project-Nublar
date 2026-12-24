"""Cut the grey dye masks for the number and the seats of the vehicles.

In the game a dye shows through these masks, so the painted shading stays. Every mask is a cut-out
of the artist's own texture: nothing is drawn here, and no other image changes. Run it again after
a new export of a model or a texture.

    python -B tools/vehicle-masks/cut_masks.py            write the masks that changed
    python -B tools/vehicle-masks/cut_masks.py --check    write nothing, fail when one differs
"""

import argparse
import json
import math
import sys
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/projectnublar"
MODELS = ASSETS / "geckolib/models/entity/vehicle"
TEXTURES = ASSETS / "textures/entity/vehicle"

JEEPS = ("jeep_roll_bar", "jeep_soft_top", "jeep_open")
TRUCK = "truck_fmtv"

SEAT_BONES = ("seats", "backrest_driver")

# The faces with the lettering, found by the shape of their cube in the bone "body":
# (group, size of the cube, its x in the file or None, side of the cube).
LETTERED_FACES = (
    ("sides", (1, 11, 7.1), 11, "west"),
    ("sides", (1, 11, 7.1), -12, "east"),
    ("hood", (18.8, 0.05, 15.1), None, "up"),
)

# A pixel with less colour than this is a hinge, a seat frame or a belt.
MIN_COLOUR = 20

# The brightest shade of a group, as in the masks of the body and the stripes.
BRIGHTEST_GREY = 230

CLEAR = (0, 0, 0, 0)


def read_image(name):
    with Image.open(TEXTURES / f"{name}.png") as image:
        return image.convert("RGBA")


def read_model(name):
    path = MODELS / f"{name}.geo.json"
    geometry = json.loads(path.read_text(encoding="utf-8"))["minecraft:geometry"][0]
    return geometry["description"], {bone["name"]: bone for bone in geometry["bones"]}


def face_pixels(face, scale):
    """Return the (x, y) of every texture pixel that a face of a cube shows, also in part."""
    ranges = []
    for start, size in zip(face["uv"], face["uv_size"]):
        low, high = sorted((start * scale, (start + size) * scale))
        ranges.append(range(math.floor(low), math.ceil(high)))
    return {(x, y) for x in ranges[0] for y in ranges[1]}


def is_coloured(pixel):
    red, green, blue, alpha = pixel
    return alpha == 255 and max(red, green, blue) - min(red, green, blue) >= MIN_COLOUR


def number_groups(texture, bones, scale, masks):
    """Return the pixels of the lettering, one set per face group."""
    groups = {}
    for group, size, x, side in LETTERED_FACES:
        cubes = [
            cube
            for cube in bones["body"]["cubes"]
            if all(math.isclose(a, b, abs_tol=0.01) for a, b in zip(cube["size"], size))
            and (x is None or math.isclose(cube["origin"][0], x, abs_tol=0.01))
        ]
        if len(cubes) != 1:
            raise ValueError(f"{len(cubes)} cubes of the size {size} at x {x} in the bone body")
        groups.setdefault(group, set()).update(
            pixel
            for pixel in face_pixels(cubes[0]["uv"][side], scale)
            if is_coloured(texture.getpixel(pixel))
            and all(mask.getpixel(pixel)[3] == 0 for mask in masks)
        )
    return groups


def seat_groups(texture, bones, scale):
    """Return the pixels of the cushions and backrests as one face group."""
    pixels = {
        pixel
        for name in SEAT_BONES
        for cube in bones[name]["cubes"]
        for face in cube["uv"].values()
        for pixel in face_pixels(face, scale)
    }
    return {"seats": {pixel for pixel in pixels if is_coloured(texture.getpixel(pixel))}}


def cut(texture, groups):
    """Return a mask with the shading of the grouped pixels. All others are clear."""
    mask = Image.new("RGBA", texture.size, CLEAR)
    for group, pixels in groups.items():
        if not pixels:
            raise ValueError(f"No pixel for the group {group}")
        shades = {pixel: max(texture.getpixel(pixel)[:3]) for pixel in pixels}
        brightest = max(shades.values())
        for pixel, shade in shades.items():
            grey = BRIGHTEST_GREY * shade // brightest
            mask.putpixel(pixel, (grey, grey, grey, 255))
    return mask


def cut_all():
    """Yield the name and the image of each of the seven masks."""
    for name in (*JEEPS, TRUCK):
        texture = read_image(name)
        description, bones = read_model(name)
        # The files of the Jeeps say 256, and their images are 512 wide.
        scale = texture.width / description["texture_width"]
        if name in JEEPS:
            masks = [read_image(f"{name}_dye_body"), read_image(f"{name}_dye_stripes")]
            yield f"{name}_dye_number", cut(texture, number_groups(texture, bones, scale, masks))
        yield f"{name}_dye_seats", cut(texture, seat_groups(texture, bones, scale))


def is_up_to_date(name, mask):
    if not (TEXTURES / f"{name}.png").is_file():
        return False
    present = read_image(name)
    return present.size == mask.size and present.tobytes() == mask.tobytes()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument(
        "--check", action="store_true", help="write nothing, fail when a mask differs"
    )
    check = parser.parse_args().check

    old = 0
    for name, mask in cut_all():
        if is_up_to_date(name, mask):
            state = "up to date"
        elif check:
            old += 1
            state = "DIFFERS from its model and texture"
        else:
            mask.save(TEXTURES / f"{name}.png", optimize=True)
            state = "written"
        print(f"{name}.png: {state}")
    if old:
        sys.exit(f"{old} masks differ: run python -B tools/vehicle-masks/cut_masks.py")


if __name__ == "__main__":
    main()
