"""Build the Egg Printer sprites with Python and Pillow.

Run python tools/gui-sprites/make_printer_sprites.py from the repo.
Only --sheet needs the approved egg-printer-states.png in build/codex-art-trial.
"""
import argparse
import json
from pathlib import Path
from statistics import quantiles

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "common/src/main/resources/assets/projectnublar/textures"
GUI = TEXTURES / "gui"
OUT = GUI / "sprites/egg_printer"
TRIAL = ROOT / "build/codex-art-trial/p-printer-incubator-mockups-v3"
SHEET = ROOT / "build/concept/f1.7/sprites-check.png"

# Printer branches of chip, toast, glow and item_ghost in
# build/codex-art-trial/p-printer-incubator-mockups-v3/make.py.
PAPER, DARK, EDGE = "#d8d8ce", "#221e35", "#81888a"
# D533 colours and 20% wash from make_processor_sprites.py, on the printer's DARK.
OK, WARN, RUN, FAULT = "#6ee36e", "#f0b43c", "#5fd3f3", "#dc2828"
CHIP_POINTS = [(2, 0), (6, 0), (8, 2), (8, 8), (6, 10), (2, 10), (0, 8), (0, 2)]
CHIP_BORDER = 4
MESSAGE_BORDER = {"left": 14, "right": 14, "top": 12, "bottom": 12}


def read(path):
    with Image.open(path) as image:
        return image.convert("RGBA")


def tint(alpha, ink=PAPER):
    image = Image.new("RGBA", alpha.size, ink)
    image.putalpha(alpha)
    return image


def chip(colour):
    mask = Image.new("L", (9, 11))
    ImageDraw.Draw(mask).polygon(CHIP_POINTS, fill=255)
    face = Image.new("RGBA", mask.size)
    face.paste(DARK, mask=mask)
    face.alpha_composite(tint(mask.point(lambda a: a // 5), colour))
    return face


def chip_edge():
    # draw_plate() keeps only the perimeter. The screen clips it over the dark panel.
    edge = Image.new("RGBA", (9, 11))
    ImageDraw.Draw(edge).polygon(CHIP_POINTS, outline=PAPER)
    return edge


def icon(name, colour):
    # The Processor files have the same Job J masks as chip_icon_* and chip_spin_00..15.
    source = read(GUI / "sprites/processor" / (name + ".png"))
    alpha = source.getchannel("A")
    if name == "icon_run_ring":
        # chip() divides the dim white part of each frame by three.
        alpha = alpha.point(lambda a: a // 3 if a == 38 else a)
    return tint(alpha, colour)


# Job J (j-gui-from-mockups-processor-shared/out/processor) slot_glow_warn and
# slot_glow_ok share this alpha. The top left quarter has 7 clear pixels of
# padding and becomes flat at x and y 18. Each pair of hex digits is one pixel.
GLOW_CORNER = bytes.fromhex(
    "000000010101010101010101"
    "000001010203040505050505"
    "0001020306080a0b0c0c0c0c"
    "000104070c10131515151515"
    "0102060b12191d1e1e1d1d1d"
    "0103081018a6a6a6a6a6a6a6"
    "01040a131da6272622201d1d"
    "01050b151fa626221d191515"
    "01050c151fa6221d15100c0c"
    "01050c151ea61f18100a0605"
    "01050c151da61d160d060301"
    "01050c151da61d150c050100"
)


def glow(colour):
    alpha = Image.new("L", (44, 44))
    for y in range(7, 37):
        for x in range(7, 37):
            u = min(x, 43 - x, 18) - 7
            v = min(y, 43 - y, 18) - 7
            alpha.putpixel((x, y), GLOW_CORNER[v * 12 + u])
    return tint(alpha, colour)


# Job J message_frame alpha, rows 4..23. toast() takes columns 0..13, 25, 37..50
# to keep the cap shadows. Only column 25 repeats when the message grows.
MESSAGE_ALPHA = bytes.fromhex(
    "0000000000000000010101010101010101010101000000000000000000"
    "0000000000000103070809090909090909090807030100000000000000"
    "0000000000010511ffffffffffffffffffffffffff0501000000000000"
    "00000000010514fffff9f9f9f9f9f9f9f9f9f9f8ffff05010000000000"
    "000000000310fffffafafafafafafafafafafafaf9ffff050100000000"
    "000000010720fffafbfbfbfbfbfbfbfbfbfbfbfbfaf9ff100300000000"
    "000000010829fffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff200701000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff290801000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff2b0901000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff2b0901000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff2b0901000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff2b0901000000"
    "00000001092bfffafbfbfbfbfbfbfbfbfbfbfbfbfbfaff290801000000"
    "000000010829fffffbfbfbfbfbfbfbfbfbfbfbfbfbffff200701000000"
    "00000001072053fffffbfbfbfbfbfbfbfbfbfbfbffff32100300000000"
    "000000000310325dffffffffffffffffffffffffff3414050100000000"
    "0000000001051432536467676767676767676453321405010000000000"
    "000000000001051121292b2b2b2b2b2b2b2b2921110501000000000000"
    "0000000000000103070809090909090909090807030100000000000000"
    "0000000000000000010101010101010101010101000000000000000000"
)


def toast():
    alpha = Image.new("L", (29, 26))
    alpha.paste(Image.frombytes("L", (29, 20), MESSAGE_ALPHA), (0, 4))
    # The border is opaque, the face has alpha 248..251 and the shadow is black.
    plate = tint(alpha, "black")
    plate.paste(DARK, mask=alpha.point(lambda a: 255 if 248 <= a < 255 else 0))
    plate.paste(EDGE, mask=alpha.point(lambda a: 255 if a == 255 else 0))
    plate.putalpha(alpha)
    return plate


# The 16 x 16 imprint at (3, 3) in
# d-edit-tab-slots/out/egg-printer-upgrade-slots/leveling_sensor_slot.png.
# Dots match PR_FRAME. Keep the three trial shades for the luminance test.
SENSOR = (
    "................",
    ".....ddd........",
    "....dmmmddd.....",
    "...dmllmmmmddd..",
    "..dmlllmllmmmd..",
    ".dmmllmlllmmdlm.",
    ".dddmmmllmmllmlm",
    "..mmdddmmmddlmlm",
    "..mlmd.dddmmmlm.",
    "..mllldddddllm..",
    "...mllldllldd...",
    "....mllllllmd...",
    ".....mdlllmld...",
    "......ddlmld....",
    "........ddd.....",
    "................",
)


def sensor():
    colours = {".": (0, 0, 0, 0), "d": (57, 69, 82, 255),
               "m": (127, 133, 136, 255), "l": (170, 168, 160, 255)}
    image = Image.new("RGBA", (16, 16))
    image.putdata([colours[pixel] for row in SENSOR for pixel in row])
    return image


def item_ghost(frame, item):
    # The mock-up keeps the contour and details above the 72nd percentile.
    ink = {(x, y) for y in range(16) for x in range(16) if item.getpixel((x, y))[3]}
    light = item.convert("L")
    threshold = quantiles([light.getpixel(p) for p in ink], n=100, method="inclusive")[71]
    slot = frame.copy()
    draw = ImageDraw.Draw(slot)
    for x, y in ink:
        neighbours = (((x + dx) % 16, (y + dy) % 16)
                      for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if not all(p in ink for p in neighbours):
            draw.point((x + 3, y + 3), "#262f42")
        elif light.getpixel((x, y)) > threshold:
            draw.point((x + 3, y + 3), DARK)
    return slot


def build_sprites():
    frame = read(GUI / "egg_printer.png").crop((145, 57, 167, 84))
    return {
        "chip_ok": chip(OK), "chip_warn": chip(WARN),
        "chip_run": chip(RUN), "chip_fault": chip(FAULT),
        "chip_edge": chip_edge(),
        "icon_ok": icon("icon_ok", OK), "icon_warn": icon("icon_warn", WARN),
        "icon_run_ring": icon("icon_run_ring", RUN), "icon_fault": icon("icon_warn", FAULT),
        "glow_slot_warn": glow(WARN), "glow_slot_ok": glow(OK),
        "message": toast(),
        "message_bar_ok": Image.new("RGBA", (2, 8), PAPER),  # toast() message_mark_ok
        "slot_chip": item_ghost(frame, read(TEXTURES / "item/iron_computer_chip.png")),
        "slot_sensor": item_ghost(frame, sensor()),
        "egg_lines": tint(read(GUI / "egg.png").getchannel("A")),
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


def stretch(plate, width):
    """Repeat the one middle column. Both plates keep their native height."""
    side = plate.width // 2
    result = Image.new("RGBA", (width, plate.height))
    result.paste(plate.crop((0, 0, side, plate.height)))
    centre = plate.crop((side, 0, side + 1, plate.height))
    result.paste(centre.resize((width - 2 * side, plate.height)), (side, 0))
    result.paste(plate.crop((side + 1, 0, plate.width, plate.height)), (width - side, 0))
    return result


def chip_preview(sprites, kind, left, reference):
    """Draw the chip on the real frame. Only the sheet uses the approved label pixels."""
    screen = read(GUI / "egg_printer.png")
    width = 171 - left
    plate = stretch(sprites["chip_" + kind], width)
    if left < 134:
        edge = stretch(sprites["chip_edge"], width)
        plate.alpha_composite(edge.crop((0, 0, 134 - left, 11)))
    if kind == "run":
        mark = sprites["icon_run_ring"].crop((0, 35, 7, 42))  # chip_spin_05
    else:
        mark = sprites["icon_" + kind]
    plate.alpha_composite(mark, (3, 2))
    # Restrict the crop to the glyphs and their shadow, clear of the outline.
    text = reference.crop((left + 13, 8, 170, 16))
    ink = {(216, 216, 206), (24, 21, 27)}
    mask = Image.new("L", text.size)
    mask.putdata([255 if pixel[:3] in ink else 0 for pixel in text.getdata()])
    plate.paste(text, (13, 2), mask)
    screen.alpha_composite(plate, (left, 6))
    return screen


def preview(sprites, screen):
    screen.alpha_composite(sprites["slot_chip"], (58, 101))
    screen.alpha_composite(sprites["slot_sensor"], (96, 101))
    screen.alpha_composite(read(GUI / "egg.png"), (65, 28))
    screen.alpha_composite(read(TEXTURES / "item/unincubated_egg.png"), (148, 60))
    screen.alpha_composite(sprites["glow_slot_ok"], (134, 46))
    screen.alpha_composite(stretch(sprites["message"], 79), (48, 124))
    screen.alpha_composite(sprites["message_bar_ok"], (58, 133))
    window = Image.new("RGBA", (320, screen.height), "#20232b")
    window.alpha_composite(screen, ((320 - screen.width) // 2, 0))
    return window


def sheet(sprites):
    # Panel origins from pictures() plus the 8 x 20 tab and status offsets in scene().
    board = read(TRIAL / "egg-printer-states.png").resize((597, 599), Image.Resampling.NEAREST)
    idle, meal, run, power, done = (14, 41), (211, 41), (14, 306), (211, 306), (408, 356)
    page = Image.new("RGBA", (1680, 2188), "#181a20")
    draw = ImageDraw.Draw(page)
    font = ImageFont.load_default(size=17)

    def label(x, y, text):
        draw.text((x, y), text, font=font, fill="#f2eee5")

    def place(image, x, y, scale=4):
        size = image.width * scale, image.height * scale
        page.alpha_composite(image.resize(size, Image.Resampling.NEAREST), (x, y))

    def pair(name, origin, box, x, y, gap, note=""):
        image = sprites[name]
        left, top, width, height = box
        u, v = origin[0] + left, origin[1] + top
        label(x, y, f"{name}   {image.width} x {image.height}   {note}")
        place(image, x, y + 29)
        place(board.crop((u, v, u + width, v + height)), x + gap, y + 29)

    label(24, 14, "Egg Printer     /     D533 sprites on the left, original crops on the right     /     4x")
    states = [("ok", done, 130), ("warn", meal, 65), ("run", run, 116), ("fault", power, 96)]
    for i, (kind, panel, left) in enumerate(states):
        y = 60 + i * 100
        pair("chip_" + kind, panel, (left, 6, 171 - left, 11), 24, y, 90)
        name = "icon_run_ring" if kind == "run" else "icon_" + kind
        pair(name, panel, (left + 3, 8, 7, 7), 1200 if i == 2 else 610, y, 90,
             "Frame 05" if i == 2 else "")
    pair("chip_edge", meal, (65, 6, 9, 11), 528, 468, 74)
    pair("message", done, (48, 124, 79, 26), 24, 468, 152, "Plate only")
    pair("message_bar_ok", done, (58, 133, 2, 8), 528, 558, 74)
    pair("slot_chip", idle, (58, 101, 22, 27), 24, 640, 116)
    pair("slot_sensor", idle, (96, 101, 22, 27), 302, 640, 116)
    pair("glow_slot_warn", meal, (1, 66, 44, 44), 790, 60, 190)
    pair("glow_slot_ok", done, (134, 46, 44, 44), 790, 304, 190)
    pair("egg_lines", power, (65, 28, 43, 66), 790, 542, 190, "Rows 40 and 43 at 40%")
    label(24, 860, "D533 on the printer frame     /     4x     /     Edge only at x < 134")
    label(868, 860, "Approved frame crops     /     Before D533")
    for i, (kind, (u, v), left) in enumerate(states):
        reference = board.crop((u, v, u + 176, v + 23))
        screen = chip_preview(sprites, kind, left, reference)
        y = 902 + i * 117
        place(screen.crop((0, 0, 176, 23)), 24, y)
        place(reference, 868, y)
        if kind == "ok":
            window = preview(sprites, screen)
    label(24, 1400, "Real printer texture     /     320 GUI pixels     /     Done with separate message mark")
    for scale, x, y in [(1, 1014, 1430), (2, 1014, 1690), (3, 24, 1430)]:
        label(x, y, f"{scale}x")
        place(window, x, y + 24, scale)
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    page.convert("RGB").save(SHEET)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sheet", action="store_true", help="also compare with the approved states")
    args = parser.parse_args()
    sprites = build_sprites()
    write_sprites(sprites)
    if args.sheet:
        sheet(sprites)
