"""Import the Advanced Generator from the asset repo's advanced_power_generator folder."""
import argparse
from io import BytesIO
import json
from pathlib import Path
import subprocess
import sys

from PIL import Image


TOOLS = Path(__file__).resolve().parents[1]
ASSETS = TOOLS.parent / "common/src/main/resources/assets/projectnublar"
TEXTURES = ASSETS / "textures/block"
GEO = ASSETS / "geckolib/models/block/advanced_generator.geo.json"
ITEM = ASSETS / "models/item/advanced_generator.json"
CONTAINERS = ASSETS / "textures/gui/sprites/container"
LIME = (64, 255, 106)


def write_changed(path, data):
    if not path.exists() or path.read_bytes() != data:
        path.write_bytes(data)


def port_pixels(bones):
    # Both lamps can share UVs. Count each texel once when finding the mean.
    pixels = set()
    for name in ("light_port_left", "light_port_right"):
        for cube in bones[name]["cubes"]:
            for face in cube["uv"].values():
                u, v = face["uv"]
                width, height = face["uv_size"]
                left, right = sorted((u, u + width))
                top, bottom = sorted((v, v + height))
                pixels.update((x, y) for y in range(top, bottom) for x in range(left, right))
    return pixels


def lime_shade(suffix, pixels):
    with Image.open(TEXTURES / f"advanced_generator{suffix}.png") as image:
        source = image.convert("RGBA")
    lamps = {xy: source.getpixel(xy) for xy in pixels if source.getpixel(xy)[3]}
    if not lamps:
        raise ValueError(f"No port lamp pixels in advanced_generator{suffix}.png")
    mean = [sum(channel) / len(lamps) for channel in zip(*lamps.values())]
    shift = [round(target - old) for target, old in zip(LIME, mean)]
    shade = Image.new("RGBA", source.size)
    for xy, pixel in lamps.items():
        rgb = [max(0, min(255, value + delta)) for value, delta in zip(pixel, shift)]
        shade.putpixel(xy, (*rgb, pixel[3]))
    data = BytesIO()
    shade.save(data, format="PNG")
    write_changed(TEXTURES / f"advanced_generator_shade_lime{suffix}.png", data.getvalue())


def unpowered_item(bones):
    excluded = ["screen_content", "flag_charged", "flag_closed"]
    excluded.extend(f"sector_{number}" for number in range(1, 8))
    excluded.extend(name for name in bones if name.startswith("light_"))
    # Start values for display are inherited from minecraft:block/block, as for the Processor.
    subprocess.run([
        sys.executable, "-B", TOOLS / "dcm2bb/geo2itemmodel.py", GEO, "root", ITEM,
        "--texture", "projectnublar:block/advanced_generator_dark",
        "--exclude", ",".join(excluded),
    ], check=True)


def screen_frame():
    with Image.open(CONTAINERS / "basic_generator.png") as basic:
        if basic.size != (176, 166):
            raise ValueError(f"Expected a 176 x 166 Basic Generator frame, got {basic.size}")
        # Repeat rows 27 through 42 so the well and its seam continue above the plate.
        frame = Image.new("RGBA", (176, 182))
        frame.paste(basic.crop((0, 0, 176, 43)), (0, 0))
        frame.paste(basic.crop((0, 27, 176, 43)), (0, 43))
        frame.paste(basic.crop((0, 43, 176, 166)), (0, 59))
        slot = basic.crop((7, 46, 25, 64))

    steel = "#575757"
    frame.paste(steel, (4, 17, 54, 59))
    frame.paste(steel, (4, 59, 30, 61))
    for position in ((7, 20), (25, 20), (7, 38), (25, 38)):
        frame.paste(slot, position)
    frame.paste("#292929", (8, 63, 24, 79))

    # The repeated rows carry a notch in the inner border and a stray highlight.
    frame.paste("#3B3B3B", (2, 43, 4, 46))
    frame.paste(steel, (56, 43, 57, 44))

    # The title's plate is 4 pixels wider, so that "Advanced Generator" fits.
    frame.paste(frame.crop((104, 4, 105, 16)), (108, 4))
    frame.paste("#777777", (104, 3, 108, 4))
    frame.paste("#3B3B3B", (104, 4, 108, 15))
    frame.paste("#292929", (104, 15, 108, 16))
    data = BytesIO()
    frame.save(data, format="PNG")
    write_changed(CONTAINERS / "advanced_generator.png", data.getvalue())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("repo", type=Path, help="path to assets/machines/advanced_power_generator")
    repo = parser.parse_args().repo

    write_changed(GEO, (repo / "models/advanced_power_generator.geo.json").read_bytes())
    for suffix in ("", "_dark", "_glow", "_dye_mask"):
        source = repo / f"textures/advanced_power_generator{suffix}.png"
        write_changed(TEXTURES / f"advanced_generator{suffix}.png", source.read_bytes())

    geometry = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    bones = {bone["name"]: bone for bone in geometry["bones"]}
    pixels = port_pixels(bones)
    lime_shade("", pixels)
    lime_shade("_glow", pixels)
    unpowered_item(bones)
    screen_frame()


if __name__ == "__main__":
    main()
