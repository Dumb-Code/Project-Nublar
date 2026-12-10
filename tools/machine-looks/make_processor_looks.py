"""Generate the Processor's two looks and optional 6x review sheet from processor.png."""

import argparse
from colorsys import rgb_to_hsv
from pathlib import Path

from PIL import Image

BLOCK = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/projectnublar/textures/block"
BODY_FACTOR = 0.835  # D540: 30 % of the old step to 0.45 (1 - 0.3 * 0.55)
LIGHT_OFF_FACTOR = 0.25
MIN_SATURATION = 0.5
MIN_VALUE = 0.3
BLUE = (190, 250)
GREEN = (90, 150)
RED_LOW = (0, 15)
RED_HIGH = (345, 360)
HUE_BANDS = (BLUE, GREEN, RED_LOW, RED_HIGH)

# Inclusive texture coordinates (left, top, right, bottom) on processor.geo.json.
LOGO = (22, 10, 38, 21)
EXCLUDE = (
    (93, 76, 99, 76),  # Body cube 9, north bezel top
    (93, 81, 99, 81),  # Body cube 9, north bezel bottom
    (93, 77, 93, 80),  # Body cube 9, north bezel left
    (99, 77, 99, 80),  # Body cube 9, north bezel right
    (5, 107, 6, 112),  # Body cube 9, east and west bezel edges
    (93, 83, 99, 83),  # Body cube 9, up face
    (104, 71, 110, 71),  # Body cube 9, down face
    (5, 82, 11, 82),  # Base cube 4, north top edge
    (88, 84, 88, 84),  # Base cube 4, east corner
    (19, 87, 19, 87),  # Base cube 4, west corner
    (65, 1, 70, 6),  # Power port north/south and water port north, shared ring UV
    (73, 1, 78, 6),  # Water port south ring
)
INCLUDE = (
    (83, 76, 92, 82),  # Body cube 5, north fossil picture
    (84, 34, 91, 39),  # Body cube 8, north screen
    (94, 77, 98, 80),  # Body cube 9, north glass inside the bezel
)


def contains(rect, x, y):
    left, top, right, bottom = rect
    return left <= x <= right and top <= y <= bottom


def is_light(x, y, pixel):
    red, green, blue, alpha = pixel
    if not alpha or contains(LOGO, x, y) or any(contains(rect, x, y) for rect in EXCLUDE):
        return False
    if any(contains(rect, x, y) for rect in INCLUDE):
        return True
    hue, saturation, value = rgb_to_hsv(red / 255, green / 255, blue / 255)
    degrees = hue * 360
    return saturation >= MIN_SATURATION and value >= MIN_VALUE and any(
        start <= degrees <= end for start, end in HUE_BANDS
    )


def make_looks(texture):
    light_map = Image.new("L", texture.size)
    glow = Image.new("RGBA", texture.size)
    dark = Image.new("RGBA", texture.size)
    for y in range(texture.height):
        for x in range(texture.width):
            point = (x, y)
            pixel = texture.getpixel(point)
            rgb, alpha = pixel[:3], pixel[3]
            if is_light(x, y, pixel):
                light_map.putpixel(point, 255)
                glow.putpixel(point, pixel)
                grey = int(max(rgb) * LIGHT_OFF_FACTOR + 0.5)
                dark.putpixel(point, (grey, grey, grey, alpha))
            else:
                shaded = tuple(int(channel * BODY_FACTOR + 0.5) for channel in rgb)
                dark.putpixel(point, (*shaded, alpha))
    return light_map, glow, dark


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", type=Path, help="write the four-panel review PNG here")
    args = parser.parse_args()
    with Image.open(BLOCK / "processor.png") as source:
        texture = source.convert("RGBA")
    light_map, glow, dark = make_looks(texture)
    glow.save(BLOCK / "processor_glow.png")
    dark.save(BLOCK / "processor_dark.png")
    if args.sheet:
        panels = (texture, light_map, glow, dark)
        sheet = Image.new("RGBA", (texture.width * len(panels), texture.height))
        for index, panel in enumerate(panels):
            sheet.paste(panel, (index * texture.width, 0))
        args.sheet.parent.mkdir(parents=True, exist_ok=True)
        sheet.resize((sheet.width * 6, sheet.height * 6), Image.Resampling.NEAREST).save(args.sheet)


if __name__ == "__main__":
    main()
