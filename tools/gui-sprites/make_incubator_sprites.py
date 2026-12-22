"""Build the Incubator screen sprites and the 21 bed pictures with Python, Pillow and NumPy.

Run python tools/gui-sprites/make_incubator_sprites.py from the repo.
Only --sheet reads the two approved pictures in docs/mockups.

The shapes, colours and the bed formula come from the bed branches of chip, toast, glow,
item_ghost, placement and bed in
build/codex-art-trial/p-printer-incubator-mockups-v3/make.py. The files need no mock-up folder.
"""
import argparse
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from make_printer_sprites import (CHIP_BORDER, CHIP_POINTS, FAULT, MESSAGE_ALPHA, MESSAGE_BORDER,
                                  OK, RUN, WARN, glow, icon, read, stretch, tint)

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "common/src/main/resources/assets/projectnublar/textures"
GUI = TEXTURES / "gui"
OUT = GUI / "sprites/incubator"
APPROVED = ROOT / "docs/mockups/2026-12-22-incubator-screen-approved.png"
OPTIONS = ROOT / "docs/mockups/2026-12-22-incubator-screen-options.png"
SHEET = ROOT / "build/concept/f1.8/sprites-check.png"

# PAPER, DARK and EDGE of the bed in make.py. draw_plate() puts LINE on the outline of each plate.
PAPER, DARK, EDGE, LINE = "#ffffff", "#181016", "#5a5455", "#c6c6c6"
SPROUT_INK = (90, 84, 85, 255)
# The two colours of placement(), at its 40 %.
CUE_OK, CUE_FULL, CUE_ALPHA = (85, 128, 48), (150, 56, 58), 102
BED_WIDTH, BED_HEIGHT, BED_COLUMNS, BED_ROWS = 158, 115, 7, 3
BED_STEPS = BED_COLUMNS * BED_ROWS - 1

SCREEN = read(GUI / "incubator.png")
SPROUT = SCREEN.crop((7, 110, 23, 126))
BED = SCREEN.crop((176, 0, 176 + BED_WIDTH, BED_HEIGHT))


def chip(colour):
    """The bed chip's plate. D533 puts the state's colour on DARK at 20 %."""
    mask = Image.new("L", (9, 11))
    ImageDraw.Draw(mask).polygon(CHIP_POINTS, fill=255)
    plate = Image.new("RGBA", mask.size)
    plate.paste(DARK, mask=mask)
    plate.alpha_composite(tint(mask.point(lambda a: a // 5), colour))
    ImageDraw.Draw(plate).polygon(CHIP_POINTS, outline=LINE)
    return plate


def toast():
    """The plate of toast() after draw_plate(): an opaque body in a LINE outline, with its shadow."""
    alpha = np.zeros((26, 29), np.uint8)
    alpha[4:24] = np.frombuffer(MESSAGE_ALPHA, np.uint8).reshape(20, 29)
    body = alpha >= 248
    grid = np.pad(body, 1)
    inside = grid[:-2, 1:-1] & grid[2:, 1:-1] & grid[1:-1, :-2] & grid[1:-1, 2:]
    pixels = np.zeros((26, 29, 4), np.uint8)
    pixels[:, :, 3] = np.where(body, 255, alpha)
    pixels[body, :3] = tuple(bytes.fromhex(DARK[1:]))
    pixels[alpha == 255, :3] = tuple(bytes.fromhex(EDGE[1:]))
    pixels[body & ~inside, :3] = tuple(bytes.fromhex(LINE[1:]))
    return Image.fromarray(pixels)


def well():
    """IN_FRAME: the plant slot with its sprout painted out in the well's own colour."""
    pixels = np.array(SPROUT)
    inner = pixels[1:-1, 1:-1]
    inner[np.all(inner == SPROUT_INK, axis=2)] = SPROUT.getpixel((1, 1))
    return Image.fromarray(pixels)


def item_ghost(item):
    """The well with the item's contour and its brightest details in the sprout's ink."""
    ink = np.array(item)[:, :, 3] > 0
    light = np.array(item.convert("L"))
    interior = ink.copy()
    for axis in (0, 1):
        for step in (-1, 1):
            interior &= np.roll(ink, step, axis=axis)
    detail = interior & (light > np.quantile(light[ink], .72))
    pixels = np.array(well())
    pixels[(ink & ~interior) | detail] = SPROUT_INK
    return Image.fromarray(pixels)


def cross():
    image = Image.new("RGBA", (7, 7))
    for n in range(7):
        image.putpixel((n, n), (255, 255, 255, 255))
        image.putpixel((6 - n, n), (255, 255, 255, 255))
    return image


# The formula of shaders/core/incubator_bed.fsh on the CPU, as in make.py, with its fixed seed.
def fract(v):
    return v - np.floor(v)


def perm(v):
    return np.mod((v * 34 + 1) * v, 289)


def worley(x, y, manhattan=True):
    ix, iy = np.mod(np.floor(x), 289), np.mod(np.floor(y), 289)
    fx, fy = fract(x), fract(y)
    distances = []
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        p = perm(perm(ix + dx) + iy + dy)
        vx = fx - .5 - dx + np.mod(p, 7) / 7 + 1 / 14
        vy = fy - .5 - dy + np.mod(np.floor(p / 7), 7) / 7 + 1 / 14
        distances.append(abs(vx) + abs(vy) if manhattan else vx * vx + vy * vy)
    return np.sqrt(np.sort(distances, axis=0)[:2])


def perlin(x, y):
    ix, iy = np.floor(x), np.floor(y)
    fx, fy = fract(x), fract(y)

    def corner(dx, dy):
        p = perm(perm(np.mod(ix + dx, 289)) + np.mod(iy + dy, 289))
        gx = fract(p * .0243902439) * 2 - 1
        gy = abs(gx) - .5
        gx -= np.floor(gx + .5)
        norm = 1.79284291400159 - .85373472095314 * (gx * gx + gy * gy)
        return norm * (gx * (fx - dx) + gy * (fy - dy))

    def fade(f):
        return f**3 * (f * (f * 6 - 15) + 10)

    sx, sy = fade(fx), fade(fy)
    low = corner(0, 0) * (1 - sx) + corner(1, 0) * sx
    high = corner(0, 1) * (1 - sx) + corner(1, 1) * sx
    return (2.3 * ((1 - sy) * low + sy * high) + 1) / 2


def bed(fraction):
    """The bed at a plant matter share of 0 to 1. At 0 it is the bed of the screen art."""
    if fraction == 0:
        return BED
    pix = np.array(BED)
    iy, ix = np.indices((BED_HEIGHT, BED_WIDTH))
    x, y = ix / BED_WIDTH, iy / BED_HEIGHT
    seed = 4
    x = x + fract(np.sin(seed / 41.7) * 43758.5453) * 10000
    y = y + fract(np.sin((seed + 1) / 41.7) * 43758.5453) * 10000

    def cell(scale, offset=0, manhattan=True):
        return worley((x + offset) * scale, (y + offset) * scale, manhattan)

    def noise(scale):
        return np.prod(cell(scale), axis=0)

    plant = np.clip((fraction - .1) / .9, 0, 1)
    leaves = np.clip(perlin(x * 4, y * 4) - .5 + (plant - .25) * 2, 0, 1)
    green = np.clip(perlin((x + 512.051) * 4, (y + 512.051) * 4) - .5 + plant * 2, 0, 1)
    leaf = cell(20)[0]
    wood = np.clip(perlin((x - 671.51) * 20, (y - 671.51) * 20) - .5 - cell(4, -671.51, False)[0]
                   + np.clip((fraction + .05) / .6, 0, 1) * 2.25, 0, 1)
    twig = (cell(15)[0] < .8) | (cell(50)[0] < .65)
    rgb = np.where(twig[:, :, None],
                   np.where((noise(52.2) > .7)[:, :, None], [84, 51, 24], [54, 23, 13]),
                   [110, 83, 36])
    dark_green = cell(21.5)[1] > 2 - green
    brightness = np.ceil(np.clip(noise(51), .0001, 1) * 3) / 3
    rgb = np.where(dark_green[:, :, None],
                   np.array([67, 117, 48]) * .6 * brightness[:, :, None], rgb)
    leaf_mask = leaf < .6 * leaves**2
    rgb = np.where(leaf_mask[:, :, None],
                   np.where((leaf < .3)[:, :, None], [51, 109, 39], [85, 128, 48]), rgb)
    edge = np.ones_like(x)
    for dist in (ix, iy, BED_WIDTH - ix, BED_HEIGHT - iy):
        edge *= np.minimum(1, dist / 12 * .7 + .3)
    rgb *= ((noise(20) * .5 + .5) * edge)[:, :, None]
    # The outline and the notch for the plant controls are frame pixels: they never change.
    surface = ((pix[:, :, 3] > 0) & np.any(pix[:, :, :3] != [24, 16, 22], axis=2)
               & np.any(pix[:, :, :3] != [90, 84, 85], axis=2))
    surface &= (ix >= 4) & (ix < BED_WIDTH - 4) & (iy >= 4) & (iy < BED_HEIGHT - 4)
    mask = surface & ((wood >= .65) | dark_green | leaf_mask)
    pix[mask, :3] = np.rint(np.clip(rgb[mask], 0, 255)).astype("uint8")
    return Image.fromarray(pix)


def bed_sheet():
    pictures = Image.new("RGBA", (BED_WIDTH * BED_COLUMNS, BED_HEIGHT * BED_ROWS))
    for i in range(BED_STEPS + 1):
        row, column = divmod(i, BED_COLUMNS)
        pictures.paste(bed(i / BED_STEPS), (column * BED_WIDTH, row * BED_HEIGHT))
    return pictures


def build_sprites():
    return {
        "chip_ok": chip(OK), "chip_warn": chip(WARN),
        "chip_run": chip(RUN), "chip_fault": chip(FAULT),
        "icon_ok": icon("icon_ok", OK), "icon_warn": icon("icon_warn", WARN),
        "icon_run_ring": icon("icon_run_ring", RUN), "icon_fault": icon("icon_warn", FAULT),
        "glow_slot_warn": glow(WARN),
        "message": toast(),
        "message_bar_ok": Image.new("RGBA", (2, 8), PAPER),  # message_mark_ok of toast()
        "message_bar_fault": Image.new("RGBA", (2, 8), FAULT),
        "slot_bulb": item_ghost(read(TEXTURES / "item/warm_bulb.png")),
        "slot_container": item_ghost(read(TEXTURES / "item/small_container_upgrade.png")),
        "cue_ok": Image.new("RGBA", (16, 16), (*CUE_OK, CUE_ALPHA)),
        "cue_full": Image.new("RGBA", (16, 16), (*CUE_FULL, CUE_ALPHA)),
        "cue_check": icon("icon_ok", PAPER),
        "cue_cross": cross(),
    }


def write_sprites(sprites):
    OUT.mkdir(parents=True, exist_ok=True)
    for name, image in sprites.items():
        image.save(OUT / (name + ".png"))
        if name.startswith("chip_") or name == "message":
            border = MESSAGE_BORDER if name == "message" else CHIP_BORDER
            scaling = {"type": "nine_slice", "width": image.width, "height": image.height,
                       "border": border, "stretch_inner": True}
            (OUT / (name + ".png.mcmeta")).write_text(
                json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n",
                encoding="utf-8", newline="\n")


def sheet(sprites, pictures):
    """Draw each sprite at 4x beside its crop of the approved picture, then the three beds."""
    def native(path):
        picture = read(path)
        return picture.resize((picture.width // 3, picture.height // 3), Image.Resampling.NEAREST)

    board, options = native(APPROVED), native(OPTIONS)
    # The frame's top left in each panel: the panel's place in pictures() of make.py, plus (8, 20).
    empty, fill, eggs, hungry = (14, 44), (211, 44), (408, 44), (30, 305)
    fits, full = (14, 319), (211, 319)  # the two panels of the egg cue in the options picture
    page = Image.new("RGBA", (2000, 1560), "#1a1c20")
    draw = ImageDraw.Draw(page)
    font = ImageFont.load_default(size=16)

    def place(image, x, y, scale=4):
        size = image.width * scale, image.height * scale
        page.alpha_composite(image.resize(size, Image.Resampling.NEAREST), (x, y))

    def pair(name, x, y, panel=None, box=None, image=None, source=board):
        image = image or sprites[name]
        draw.text((x, y), f"{name}  {image.width} x {image.height}", font=font, fill="#f2eee5")
        place(image, x, y + 24)
        if panel:
            left, top, width, height = box
            u, v = panel[0] + left, panel[1] + top
            place(source.crop((u, v, u + width, v + height)), x + image.width * 4 + 16, y + 24)

    draw.text((20, 12), "Incubator: each sprite at 4x, its crop of the approved picture on the right."
              " D533 gives the chips, the icons and the glow the state colours.",
              font=font, fill="#f2eee5")
    states = [("ok", empty, 93, 67), ("warn", fill, 87, 73), ("run", eggs, 91, 69),
              ("fault", hungry, 47, 113)]
    for i, (kind, panel, left, width) in enumerate(states):
        y = 50 + i * 84
        plate = stretch(sprites["chip_" + kind], width)
        pair("chip_" + kind, 20, y, panel, (left, 18, width, 11), plate)
        mark = "icon_run_ring" if kind == "run" else "icon_" + kind
        # Frame 5 of the ring is chip_spin_05, the frame of the mock-up.
        image = sprites[mark].crop((0, 35, 7, 42)) if kind == "run" else sprites[mark]
        pair(mark, 960, y, panel, (left + 3, 20, 7, 7), image)
    pair("message", 20, 390, fill, (36, 79, 104, 26), stretch(sprites["message"], 104))
    pair("message_bar_ok", 960, 390, fill, (46, 88, 2, 8))
    pair("message_bar_fault", 1160, 390)
    pair("glow_slot_warn", 1240, 50, hungry, (-7, 96, 44, 44))
    pair("slot_bulb", 1240, 290, empty, (108, 109, 16, 16))
    pair("slot_container", 1440, 290, empty, (128, 109, 16, 16))
    # The held egg covers the middle of each cue square in the picture.
    pair("cue_ok", 1240, 440, fits, (91, 66, 16, 16), source=options)
    pair("cue_full", 1400, 440, full, (91, 66, 16, 16), source=options)
    pair("cue_check", 1560, 440, fits, (107, 69, 7, 7), source=options)
    pair("cue_cross", 1720, 440, full, (107, 69, 7, 7), source=options)
    pair("icon_run_ring", 1840, 20)
    for i, (index, panel, name) in enumerate(
            [(0, empty, "Empty"), (13, fill, "65 of 100"), (20, eggs, "Incubating")]):
        row, column = divmod(index, BED_COLUMNS)
        u, v = column * BED_WIDTH, row * BED_HEIGHT
        picture = pictures.crop((u, v, u + BED_WIDTH, v + BED_HEIGHT))
        x = 20 + i * 655
        draw.text((x, 540), f"bed picture {index}, above {name}", font=font, fill="#f2eee5")
        place(picture, x, 566)
        u, v = panel[0] + 9, panel[1] + 9
        place(board.crop((u, v, u + BED_WIDTH, v + BED_HEIGHT)), x, 1050)
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    page.convert("RGB").save(SHEET)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", action="store_true", help="also draw the check sheet")
    args = parser.parse_args()
    sprites = build_sprites()
    write_sprites(sprites)
    pictures = bed_sheet()
    pictures.save(GUI / "incubator_bed.png")
    if args.sheet:
        sheet(sprites, pictures)
