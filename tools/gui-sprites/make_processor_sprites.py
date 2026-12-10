"""Draw the Fossil Processor sprites from the approved 2026-10-29 Processor mock-up.

Run with Python and Pillow. --sheet FILE also draws the sprites on the real Processor
texture, at GUI scales 1, 2 and 3 in a 320 GUI-pixel window.
"""
import argparse
import json
import math
import re
from pathlib import Path

from PIL import Image, ImageChops, ImageColor, ImageDraw, ImageFilter

from make_widget_sprites import SPRITES_ROOT, nine_slice


OUT = SPRITES_ROOT / "processor"
TEXTURES = SPRITES_ROOT.parents[1]
MOCKUP = Path(__file__).resolve().parents[2] / "docs/mockups/2026-10-29-processor-screen-approved.html"
# P, GR and gauge() in the mock-up. The two-pixel message bars use the Task 8 stops.
WARN, RUN, OK = "#F0B43C", "#5FD3F3", "#6EE36E"
# The red of a fault that holds the run (D533, docs/mockups/2026-12-08-status-chip-colours-approved.png).
FAULT = "#DC2828"
BORDER = "#5A5C74"
HALO = (0.60, 0.35, 0.15)
# The slot glow of D540: its line, then a 2 px halo, from the slot out. 35 % weaker and smaller
# than the arrow's line and HALO, which stay.
SLOT_LINE = 0.65
SLOT_HALO = (0.34, 0.14)
# The sprite's offset from the item position of its slot: the halo, the line and the slot border.
SLOT_GLOW_OFFSET = len(SLOT_HALO) + 2
NINE = {"chip_warn": 3, "chip_run": 3, "chip_ok": 3, "chip_fault": 3, "message": 4}
IC = {
    "warn": "..###..|.#...#.|#..#..#|#..#..#|#.....#|.#.#.#.|..###..",
    "ok": ".......|......#|.....#.|#...#..|.#.#...|..#....|.......",
}
SPIN = [(2, 0), (3, 0), (4, 0), (5, 1), (6, 2), (6, 3), (6, 4), (5, 5),
        (4, 6), (3, 6), (2, 6), (1, 5), (0, 4), (0, 3), (0, 2), (1, 1)]


def rgba(colour, opacity=1):
    return (*ImageColor.getrgb(colour), round(255 * opacity))


def cut_layer(size, cut, colour):
    """Rasterize chp() by the area of each pixel inside the 45-degree chamfer."""
    layer = Image.new("RGBA", size)
    for y in range(layer.height):
        for x in range(layer.width):
            dx = min(x, layer.width - 1 - x)
            dy = min(y, layer.height - 1 - y)
            diagonal = min(2, max(0, cut - dx - dy))
            # The diagonal either removes a triangle or leaves only a triangle.
            area = 1 - diagonal ** 2 / 2 if diagonal <= 1 else (2 - diagonal) ** 2 / 2
            alpha = round(colour[3] * area)
            if alpha:
                layer.putpixel((x, y), (*colour[:3], alpha))
    return layer


def chip(colour):
    """cham(..., 2, P.dark), then the same cut with the state's 20% tint."""
    fill = cut_layer((9, 11), 2, rgba("#16171D", 0.94))
    fill.alpha_composite(cut_layer(fill.size, 2, rgba(colour, 0.20)))
    return fill


def message_frame():
    frame = cut_layer((9, 14), 3, rgba("#101116", 0.96))
    # chs() insets its path by 0.5 on both axes and changes k to k - 0.3.
    # Moving half a pixel normal to a 45-degree edge changes x+y by sqrt(0.5).
    centre = 0.5 + 0.5 + 3 - 0.3
    half_stroke = math.sqrt(0.5)
    stroke = cut_layer(frame.size, centre - half_stroke, rgba(BORDER))
    inside = Image.new("L", frame.size)
    inner_cut = centre + half_stroke - 2  # The inner rectangle starts at (1, 1).
    inside.paste(cut_layer((7, 12), inner_cut, rgba("white")).getchannel("A"), (1, 1))
    stroke.putalpha(ImageChops.subtract(stroke.getchannel("A"), inside))
    frame.alpha_composite(stroke)
    return frame


def bitmap(rows, colour):
    rows = rows.split("|")
    image = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            if pixel == "#":
                image.putpixel((x, y), rgba(colour))
    return image


def run_ring():
    image = Image.new("RGBA", (7, 7 * len(SPIN)))
    for frame in range(len(SPIN)):
        for index, (x, y) in enumerate(SPIN):
            lit = (index - frame) % len(SPIN) < 6
            image.putpixel((x, frame * 7 + y), rgba(RUN) if lit else rgba("white", 0.15))
    return image


def halo(mask, colour, bands=HALO):
    """One band of one pixel for each opacity, outside the source silhouette; interior clear."""
    pad = len(bands)
    inner = Image.new("L", (mask.width + 2 * pad, mask.height + 2 * pad))
    inner.paste(mask, (pad, pad))
    image = Image.new("RGBA", inner.size)
    for opacity in bands:
        outer = inner.filter(ImageFilter.MaxFilter(3))
        image.paste(rgba(colour, opacity), mask=ImageChops.subtract(outer, inner))
        inner = outer
    return image


def slot_glow(colour):
    image = halo(Image.new("L", (20, 20), 255), colour, SLOT_HALO)
    pad = len(SLOT_HALO)
    ImageDraw.Draw(image).rectangle((pad, pad, pad + 19, pad + 19), outline=rgba(colour, SLOT_LINE))
    return image


def message_bar(left, right):
    image = Image.new("RGBA", (2, 8), left)
    image.paste(right, (1, 0, 2, 8))
    # gf(..., 2, 8, 1, ...): each end pixel covers one quadrant of a unit circle.
    for x in (0, 1):
        for y in (0, 7):
            image.putpixel((x, y), (*image.getpixel((x, y))[:3], round(255 * math.pi / 4)))
    return image


def build_sprites(screen):
    arrow = screen.crop((176, 49, 187, 68))
    fossil = Image.open(TEXTURES / "block/fossil_overlay/common/ribcage.png").convert("RGBA")
    fossil.putalpha(fossil.getchannel("A").point(lambda alpha: round(alpha * 0.28)))
    return {
        "chip_warn": chip(WARN), "chip_run": chip(RUN), "chip_ok": chip(OK),
        "icon_warn": bitmap(IC["warn"], WARN), "icon_ok": bitmap(IC["ok"], OK),
        # The fault chip is the amber chip's frame and alert icon, in red (D533).
        "chip_fault": chip(FAULT), "icon_fault": bitmap(IC["warn"], FAULT),
        "icon_run_ring": run_ring(),
        "glow_slot_warn": slot_glow(WARN), "glow_slot_ok": slot_glow(OK),
        "glow_arrow": halo(arrow.getchannel("A"), RUN),
        "message": message_frame(),
        "message_bar_water": message_bar("#9FC4FF", "#3F76E4"),
        "message_bar_ok": message_bar("#B4F5B4", "#3FB84F"),
        "gauge_notch": Image.new("RGBA", (4, 1), "#C8CADB"),
        "gauge_notch_low": Image.new("RGBA", (4, 1), WARN),
        "gauge_surface": Image.new("RGBA", (18, 1), "#7FA8F4"),
        "gauge_fleck": Image.new("RGBA", (3, 1), rgba("#A8C8FF", 0.35)),
        "slot_fossil": fossil,
    }


def write_sprites(sprites):
    OUT.mkdir(parents=True, exist_ok=True)
    for name, image in sprites.items():
        image.save(OUT / (name + ".png"))
        if name in NINE:
            scaling = {"type": "nine_slice", "width": image.width, "height": image.height,
                       "border": NINE[name], "stretch_inner": True}
            (OUT / (name + ".png.mcmeta")).write_text(
                json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n",
                encoding="utf-8", newline="\n")


def mockup_font():
    table = MOCKUP.read_text(encoding="utf-8").split("const FG={", 1)[1].split("};", 1)[0]
    entries = re.findall(r"(?:'([^']+)'|([A-Za-z])):'([.#|]+)'", table)
    return {(quoted or letter).replace(r"\u00b7", "·"): rows for quoted, letter, rows in entries}


def label(font, text, colour="white"):
    glyphs = [bitmap(font[letter], colour) for letter in text]
    width = sum(g.width + 1 for g in glyphs) - 1
    ink = Image.new("RGBA", (width, max(g.height for g in glyphs)))
    x = 0
    for glyph in glyphs:
        ink.alpha_composite(glyph, (x, 0))
        x += glyph.width + 1
    result = Image.new("RGBA", (width + 1, ink.height + 1))
    shadow = tuple(channel >> 2 for channel in ImageColor.getrgb(colour))
    result.paste(shadow + (255,), (1, 1, width + 1, ink.height + 1), ink.getchannel("A"))
    result.alpha_composite(ink)
    return result


def context_scene(sprites, screen, font, state):
    """Sprite placements from drawProc(), including both gauge and message states."""
    frame = screen.crop((0, 0, 176, 222))

    def put(name, x, y):
        frame.alpha_composite(sprites[name], (x, y))

    def item(name, x, y):
        with Image.open(TEXTURES / "item" / (name + ".png")) as source:
            frame.alpha_composite(source.convert("RGBA"), (x, y))

    item("iron_tank_upgrade", 136, 87)
    item("iron_filter", 22, 19)
    if state == "warn":
        # The approved empty-tank state calls for water; the fossil slot is still empty.
        put("slot_fossil", 80, 18)
        put("glow_slot_warn", 22 - SLOT_GLOW_OFFSET, 40 - SLOT_GLOW_OFFSET)
        frame.alpha_composite(label(font, "Water", WARN), (43, 44))
    else:
        water_height = round(46 * (750 if state == "ok" else 1000) / 3000)
        water_top = 60 + 46 - water_height
        frame.paste("#3F76E4", (21, water_top, 39, 106))
        put("gauge_fleck", 28, 97)
        put("gauge_surface", 21, water_top)
        if state == "run":
            item("test_tube", 136, 40)
            with Image.open(TEXTURES / "block/fossil_overlay/common/ribcage.png") as fossil:
                frame.alpha_composite(fossil.convert("RGBA"), (80, 18))
            put("glow_arrow", 82 - 3, 40 - 3)
        elif state == "ok":
            put("slot_fossil", 80, 18)
            item("test_tube_full", 59, 66)
            put("glow_slot_ok", 59 - SLOT_GLOW_OFFSET, 66 - SLOT_GLOW_OFFSET)
        else:
            put("slot_fossil", 80, 18)
            put("glow_slot_warn", 136 - SLOT_GLOW_OFFSET, 40 - SLOT_GLOW_OFFSET)
            tube_label = label(font, "Test tube", WARN)
            frame.alpha_composite(tube_label, (145 - tube_label.width // 2, 62))
        if state in ("run", "ok"):
            frame.alpha_composite(screen.crop((176, 49, 187, 68)), (82, 40))
    with Image.open(TEXTURES / "gui/fluid_overlay.png") as overlay:
        frame.alpha_composite(overlay.convert("RGBA").resize((18, 46), Image.Resampling.NEAREST), (21, 60))
    put("gauge_notch_low" if state == "warn" else "gauge_notch", 22, 106 - round(46 * 250 / 3000))

    kind = "warn" if state == "water" else state
    title = label(font, {"warn": "Add water", "water": "Insert a test tube",
                         "run": "Processing · 0m 00s", "ok": "Done"}[state])
    chip_width = title.width - 1 + 18
    x = 171 - chip_width
    frame.alpha_composite(nine_slice(sprites["chip_" + kind], {"border": 3}, chip_width, 11), (x, 3))
    icon = sprites["icon_run_ring"].crop((0, 0, 7, 7)) if state == "run" else sprites["icon_" + kind]
    frame.alpha_composite(icon, (x + 3, 5))
    frame.alpha_composite(title, (x + 13, 5))
    if state in ("water", "ok"):
        message = label(font, "+1000 mB water" if state == "water" else "Tube ready: T. rex 9.2%")
        width = message.width - 1 + 16
        x = round(88 - width / 2)
        frame.alpha_composite(nine_slice(sprites["message"], {"border": 4}, width, 14), (x, 126))
        put("message_bar_" + state, x + 4, 129)
        frame.alpha_composite(message, (x + 10, 130))
    scene = Image.new("RGBA", (320, frame.height), "#17181D")
    scene.alpha_composite(frame, ((scene.width - frame.width) // 2, 0))
    return scene


def make_sheet(path, sprites, screen):
    # Swatches show all native pixels; arrange the ring strip horizontally for inspection.
    font = mockup_font()
    states = ("warn", "water", "run", "ok")
    sheet = Image.new("RGB", (320 * 6, 180 + len(states) * (222 * 3 + 20)), "#292A32")
    draw = ImageDraw.Draw(sheet)
    for i, (name, image) in enumerate(sprites.items()):
        x, y = (i % 9) * 210 + 8, (i // 9) * 88
        draw.text((x, y), name, fill="white")
        if name == "icon_run_ring":
            strip = Image.new("RGBA", (8 * 7, 2 * 7))
            for f in range(16):
                strip.paste(image.crop((0, f * 7, 7, (f + 1) * 7)), ((f % 8) * 7, (f // 8) * 7))
            image = strip
        enlarged = image.resize((image.width * 2, image.height * 2), Image.Resampling.NEAREST)
        sheet.paste(enlarged, (x, y + 19), enlarged)
    for row, state in enumerate(states):
        scene = context_scene(sprites, screen, font, state)
        y = 180 + row * (scene.height * 3 + 20)
        x = 0
        for scale in (1, 2, 3):
            draw.text((x, y), f"{state}  |  GUI scale {scale}  |  320 GUI px", fill="white")
            enlarged = scene.resize((scene.width * scale, scene.height * scale), Image.Resampling.NEAREST)
            sheet.paste(enlarged, (x, y + 18))
            x += enlarged.width
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", type=Path)
    args = parser.parse_args()
    screen = Image.open(TEXTURES / "gui/processor.png").convert("RGBA")
    sprites = build_sprites(screen)
    write_sprites(sprites)
    if args.sheet:
        make_sheet(args.sheet, sprites, screen)


if __name__ == "__main__":
    main()
