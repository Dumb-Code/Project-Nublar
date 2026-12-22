"""Generate the Processor's three looks and optional 6x review sheet from processor.png.

With --dye, write only the dye mask and its sheet. Run from the repository root:
    python -B tools/machine-looks/make_processor_looks.py --dye
"""

import argparse
import json
import sys
from colorsys import rgb_to_hsv
from pathlib import Path
from types import SimpleNamespace

from PIL import Image, ImageColor, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
BLOCK = ROOT / "common/src/main/resources/assets/projectnublar/textures/block"
GEO = BLOCK.parents[1] / "geckolib/models/block/processor.geo.json"
DYE_SHEET = ROOT / "build/playtest/F1.7/art/task-14/sheet.png"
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
LEFT_SCREEN = (84, 8, 93, 15)
FOSSIL = (83, 76, 92, 83)
RIGHT_SCREEN = (88, 56, 93, 63)
COLUMN_A = (78, 107, 78, 112)
COLUMN_B = (107, 103, 107, 108)
CONSOLE = (84, 34, 91, 39)
SMALL_GLASS = (94, 77, 98, 80)
PROGRESS = (58, 104, 59, 111)
WATER = (45, 106, 46, 113)
BLACK_GLASS = (LEFT_SCREEN, FOSSIL, RIGHT_SCREEN, CONSOLE, SMALL_GLASS)
TRACK = (0x38, 0x3A, 0x51)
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
    CONSOLE,
    SMALL_GLASS,
)

# The four areas of D539, in the same inclusive coordinates as the light map.
CAP = ((40, 0, 63, 47), (19, 84, 42, 86), (84, 24, 107, 32))
BAND = ((0, 0, 39, 2), (0, 29, 39, 31))
FOOT = (
    # Bottom four rows and underside of the base.
    (64, 48, 87, 51), (64, 60, 87, 63), (64, 72, 87, 75), (24, 80, 47, 83),
    (0, 58, 23, 81),
    # Two low extensions under the tanks, including their top faces.
    (19, 82, 23, 83), (88, 40, 111, 43), (107, 0, 111, 1), (48, 72, 57, 95),
    (73, 107, 77, 108), (88, 72, 111, 75), (107, 100, 111, 101),
    (58, 72, 62, 95), (63, 76, 67, 99),
    # Bottom four rows of both front consoles and the painted parts of their undersides.
    (24, 68, 39, 71), (43, 94, 47, 97), (25, 97, 29, 100), (94, 6, 101, 10),
    (5, 90, 18, 93), (83, 92, 88, 95), (19, 95, 24, 98), (89, 94, 95, 97),
)
TRIM = (
    # One row around the base and one around the taller console.
    (64, 42, 87, 42), (64, 54, 87, 54), (64, 66, 87, 66), (24, 74, 47, 74),
    (24, 62, 39, 62), (43, 88, 47, 88), (25, 91, 29, 91),
)


def dye_pixels(texture, light_map):
    """Select painted faces only. The grey screen frames share the foot's palette."""
    protected = (LOGO, *BLACK_GLASS, COLUMN_A, COLUMN_B, PROGRESS, WATER, *EXCLUDE)
    pixels = set()
    for left, top, right, bottom in CAP + BAND + FOOT + TRIM:
        for y in range(top, bottom + 1):
            for x in range(left, right + 1):
                if light_map.getpixel((x, y)) or any(contains(r, x, y) for r in protected):
                    raise ValueError(f"Protected Processor pixel in the dye area at {(x, y)}")
                if texture.getpixel((x, y))[3]:
                    pixels.add((x, y))
    return pixels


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
    lights_off = texture.copy()
    for y in range(texture.height):
        for x in range(texture.width):
            point = (x, y)
            pixel = texture.getpixel(point)
            rgb, alpha = pixel[:3], pixel[3]
            if is_light(x, y, pixel):
                light_map.putpixel(point, 255)
                # Only the green fills are lights on the drums. The columns stay as painted.
                drum = contains(PROGRESS, x, y) or contains(WATER, x, y)
                glass = any(contains(rect, x, y) for rect in BLACK_GLASS)
                grey = 0 if glass else int(max(rgb) * LIGHT_OFF_FACTOR + 0.5)
                unlit = (grey, grey, grey, alpha)
                glow.putpixel(point, (*TRACK, alpha) if drum else pixel)
                dark.putpixel(point, unlit)
                lights_off.putpixel(point, (*TRACK, alpha) if drum else unlit)
            else:
                shaded = tuple(int(channel * BODY_FACTOR + 0.5) for channel in rgb)
                dark.putpixel(point, (*shaded, alpha))
    return light_map, glow, dark, lights_off


def processor_view(geometry, texture, size, raster_face, *, back=False):
    """Project the unupgraded model once. Each sample stores a UV and a block face shade."""
    import numpy as np

    yaw, pitch = np.radians([35 + (180 if back else 0), 24])
    right = np.array([-np.cos(yaw), 0, -np.sin(yaw)])
    eye = np.array([np.sin(yaw) * np.cos(pitch), np.sin(pitch), -np.cos(yaw) * np.cos(pitch)])
    up = np.cross(eye, right)
    corners = np.vstack([points for _, points in geometry])
    bounds = corners @ np.stack([right, -up]).T
    width, height = np.array(size) * 2
    scale = 0.91 * min(np.array([width, height]) / np.ptp(bounds, axis=0))
    origin = (np.array([width, height]) - scale * (bounds.min(0) + bounds.max(0))) / 2
    v, u = np.indices((texture.height, texture.width))
    uv = np.stack([u, v, np.ones_like(u), np.asarray(texture)[:, :, 3]], axis=2)
    camera = SimpleNamespace(raster=(scale, right, up, eye, origin, uv, 1))
    depth = np.full((height, width), -np.inf)
    samples = np.zeros((height, width, 3))
    for faces, _ in geometry:
        for point, across, down, rect in faces:
            normal = np.cross(down, across)
            if normal @ eye <= 0:
                continue
            axis = np.argmax(np.abs(normal))
            shade = (0.6, 1.0 if normal[1] > 0 else 0.5, 0.8)[axis]
            raster_face(samples, depth, point, across, down, rect, [1, 1, shade], camera=camera)

    visible = np.isfinite(depth)
    x, y, shade = samples[visible].T
    indices = y.astype(int), x.astype(int)

    def draw(body, glow=None):
        colours = np.asarray(body)[indices][:, :3] * shade[:, None]
        if glow is not None:
            lights = np.asarray(glow)[indices]
            colours = np.where(lights[:, 3:] > 0, lights[:, :3], colours)
        rgb = np.full((height, width, 3), (150, 158, 166), dtype=np.uint8)
        rgb[visible] = np.rint(colours)
        return Image.fromarray(rgb).resize(size, Image.Resampling.BOX)

    return draw


def processor_sheet(texture, dark, glow, mask):
    """The mask at 6x, both sides of the housing and each lit and unlit pair."""
    from dye_looks import DYES, dye_sheet, tint_body

    # Reuse the project's Bedrock cube and UV projection, including the tilted screens.
    sys.path.insert(0, str(ROOT / "tools/concept-render"))
    try:
        from dust_trail import cube_faces, raster_face
    finally:
        sys.path.pop(0)
    bones = json.loads(GEO.read_text(encoding="utf-8"))["minecraft:geometry"][0]["bones"]
    geometry = [cube_faces(cube) for bone in bones
                if bone["name"] not in {"iron_tanks", "gold_tanks", "diamond_tanks"}
                for cube in bone.get("cubes", [])]
    front = processor_view(geometry, texture, (224, 280), raster_face)

    def render(_name, rgb, unlit):
        if unlit:
            return front(tint_body(dark, mask, rgb, BODY_FACTOR))
        return front(tint_body(texture, mask, rgb), glow)

    grid = dye_sheet(render)
    enlarged = mask.resize((mask.width * 6, mask.height * 6), Image.Resampling.NEAREST)
    overview = ((grid.width - enlarged.width) // 2, enlarged.height)
    red = ImageColor.getrgb(DYES["red"])
    large_front = processor_view(geometry, texture, overview, raster_face)
    large_back = processor_view(geometry, texture, overview, raster_face, back=True)
    lit = large_front(tint_body(texture, mask, red), glow)
    unlit = large_back(tint_body(dark, mask, red, BODY_FACTOR))
    header = 48
    sheet = Image.new("RGB", (grid.width, header + enlarged.height + grid.height), "#1E1E23")
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=23)
    x = 0
    for image, label in ((enlarged, "Fossil Processor   /   dye mask at 6x"),
                         (lit, "Front   /   red, lit"), (unlit, "Back   /   red, unlit")):
        draw.text((x + 12, 10), label, fill="white", font=font)
        sheet.paste(image, (x, header), image if image.mode == "RGBA" else None)
        x += image.width
    sheet.paste(grid, (0, header + enlarged.height))
    return sheet


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", type=Path, help="write the review PNG here")
    parser.add_argument("--dye", action="store_true", help="write only the dye mask and dye sheet")
    args = parser.parse_args()
    with Image.open(BLOCK / "processor.png") as source:
        texture = source.convert("RGBA")
    light_map, glow, dark, lights_off = make_looks(texture)
    if args.dye:
        from dye_looks import dye_mask

        mask = dye_mask(texture, dye_pixels(texture, light_map))
        sheet = processor_sheet(texture, dark, glow, mask)
        path = args.sheet or DYE_SHEET
        path.parent.mkdir(parents=True, exist_ok=True)
        mask.save(BLOCK / "processor_dye_mask.png")
        sheet.save(path)
        return

    glow.save(BLOCK / "processor_glow.png")
    dark.save(BLOCK / "processor_dark.png")
    lights_off.save(BLOCK / "processor_lights_off.png")
    if args.sheet:
        panels = (texture, light_map, glow, dark)
        sheet = Image.new("RGBA", (texture.width * len(panels), texture.height))
        for index, panel in enumerate(panels):
            sheet.paste(panel, (index * texture.width, 0))
        args.sheet.parent.mkdir(parents=True, exist_ok=True)
        sheet.resize((sheet.width * 6, sheet.height * 6), Image.Resampling.NEAREST).save(args.sheet)


if __name__ == "__main__":
    main()
