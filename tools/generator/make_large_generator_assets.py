"""Import the Large Generator from the asset repo's advanced_power_generator folder."""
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
GEO = ASSETS / "geckolib/models/block/large_generator.geo.json"
ITEM = ASSETS / "models/item/large_generator.json"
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
    with Image.open(TEXTURES / f"large_generator{suffix}.png") as image:
        source = image.convert("RGBA")
    lamps = {xy: source.getpixel(xy) for xy in pixels if source.getpixel(xy)[3]}
    if not lamps:
        raise ValueError(f"No port lamp pixels in large_generator{suffix}.png")
    mean = [sum(channel) / len(lamps) for channel in zip(*lamps.values())]
    shift = [round(target - old) for target, old in zip(LIME, mean)]
    shade = Image.new("RGBA", source.size)
    for xy, pixel in lamps.items():
        rgb = [max(0, min(255, value + delta)) for value, delta in zip(pixel, shift)]
        shade.putpixel(xy, (*rgb, pixel[3]))
    data = BytesIO()
    shade.save(data, format="PNG")
    write_changed(TEXTURES / f"large_generator_shade_lime{suffix}.png", data.getvalue())


def unpowered_item(bones):
    excluded = ["screen_content", "flag_charged", "flag_closed"]
    excluded.extend(f"sector_{number}" for number in range(1, 8))
    excluded.extend(name for name in bones if name.startswith("light_"))
    # Start values for display are inherited from minecraft:block/block, as for the Processor.
    subprocess.run([
        sys.executable, "-B", TOOLS / "dcm2bb/geo2itemmodel.py", GEO, "root", ITEM,
        "--texture", "projectnublar:block/large_generator_dark",
        "--exclude", ",".join(excluded),
    ], check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("repo", type=Path, help="path to assets/machines/advanced_power_generator")
    repo = parser.parse_args().repo

    write_changed(GEO, (repo / "models/advanced_power_generator.geo.json").read_bytes())
    for suffix in ("", "_dark", "_glow", "_dye_mask"):
        source = repo / f"textures/advanced_power_generator{suffix}.png"
        write_changed(TEXTURES / f"large_generator{suffix}.png", source.read_bytes())

    geometry = json.loads(GEO.read_bytes())["minecraft:geometry"][0]
    bones = {bone["name"]: bone for bone in geometry["bones"]}
    pixels = port_pixels(bones)
    lime_shade("", pixels)
    lime_shade("_glow", pixels)
    unpowered_item(bones)


if __name__ == "__main__":
    main()
