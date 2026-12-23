"""Build the Incubator screen sprites with Python, Pillow and NumPy.

Run python tools/gui-sprites/make_incubator_sprites.py from the repo.
Only --sheet reads the two approved pictures in docs/mockups.

The shapes, colours come from the bed branches of chip, toast, glow,
item_ghost and placement in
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

SCREEN = read(GUI / "incubator.png")
SPROUT = SCREEN.crop((7, 110, 23, 126))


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


def sheet(sprites):
    """Draw each sprite at 4x beside its crop of the approved picture."""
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
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    page.convert("RGB").save(SHEET)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", action="store_true", help="also draw the check sheet")
    args = parser.parse_args()
    sprites = build_sprites()
    write_sprites(sprites)
    if args.sheet:
        sheet(sprites)
