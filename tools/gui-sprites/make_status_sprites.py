"""Draws the machine status sprites of F1.10 Task 14 (agent-made art, D310) on the pixel grid.

Usage, from the repo root (needs Pillow):
    python tools/gui-sprites/make_status_sprites.py <ProjectNublar-Assets folder>
    python tools/gui-sprites/make_status_sprites.py <ProjectNublar-Assets folder> \
        --sheet build/playtest/F1.10/art/task-14/sheet.png [--mockups <folder of q1/q4/q6/q7 png>]

The sprites: the status bar at the left of a machine screen (strip, green fill, red running tick;
G1), the powered and unpowered icons (G4), the status panel frame with its progress bar track and
fill (G6) and the hover box frame (G7). The script writes the PNG files, and a .png.mcmeta with
gui.scaling for each sprite that the game stretches (nine_slice) or repeats (tile), into
common/src/main/resources/assets/projectnublar/textures/gui/sprites/machine/ and nowhere else.

Colours: the four start values of the plan (strip grey, empty track, energy green, running red;
from the mock-up page and the 2022 video) and the Sequencer colours that make_widget_sprites.py
reads from the two style references. No other colour is used.

Shapes: the status bar has 45 degree cut corners on its outer (left) side and is square on the
side that touches the screen. The unpowered icon is the powered bolt in grey with a red slash
through it and a clear gap beside the slash, so it differs in shape, not only in colour (D354).
The two frames have 45 degree cut corners like the Sequencer bars.

With --sheet it also writes a 4x contact sheet: each sprite, the stretched sprites at their plan
sizes (status bar 8 x 222, status panel 60 x 34, hover box 90 x 40), a scene of the sprites in use,
the same scene in grey (D354), and the four mock-up pictures (q1, q4, q6, q7; place and size only,
their pixels are placeholders).
"""
import argparse
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont, ImageOps

from make_widget_sprites import (CLEAR, REPO, SPRITES_ROOT, cut_mask, load_palette, nine, nine_slice,
                                 paint, ring)

MACHINE_ROOT = SPRITES_ROOT / "machine"
PROCESSOR = REPO / "common/src/main/resources/assets/projectnublar/textures/gui/processor.png"
MOCKUPS = ("q1-green-bar.png", "q4-power-symbol.png", "q6-status-panel.png", "q7-hover-box.png")

# Start values from the plan (mock-up page "Guess" lists; tuned in game, not approved numbers).
STRIP_GREY = (0x8B, 0x8B, 0x8B, 255)
TRACK_DARK = (0x37, 0x37, 0x37, 255)
ENERGY_GREEN = (0x2C, 0xDB, 0x2C, 255)
RUNNING_RED = (0xDC, 0x28, 0x28, 255)

STATUS_BAR_WIDTH = 8
STATUS_BAR_HEIGHT = 16
TRACK_INSET = 3      # from the left, top and bottom edges; also the top and bottom nine-slice border
TRACK_WIDTH = 3
ICON_SIZE = 8

# The 8 x 8 bolt of the power icons. # = bolt.
BOLT = [
    "...####.",
    "..####..",
    ".####...",
    ".######.",
    "...###..",
    "..###...",
    ".###....",
    ".#......",
]


def rings(mask, depth):
    """The outline of the mask and the depth - 1 outlines inside it, outermost first."""
    out = []
    rest = set(mask)
    for _ in range(depth):
        edge = ring(rest)
        out.append(edge)
        rest -= edge
    return out


def status_bar(p):
    """The 8 x 16 grey strip; cut corners on the outer (left) side; the dark track inset 3 px."""
    mask = cut_mask(STATUS_BAR_WIDTH, STATUS_BAR_HEIGHT, top_left=2, bottom_left=2)
    track = {(x, y) for x in range(TRACK_INSET, TRACK_INSET + TRACK_WIDTH)
             for y in range(TRACK_INSET, STATUS_BAR_HEIGHT - TRACK_INSET)}
    return paint(STATUS_BAR_WIDTH, STATUS_BAR_HEIGHT,
                 [(mask, STRIP_GREY), (ring(mask), p["frame_outline"]), (track, TRACK_DARK)])


def solid(width, height, colour):
    return Image.new("RGBA", (width, height), colour)


def bolt_pixels():
    return {(x, y) for y, row in enumerate(BOLT) for x, key in enumerate(row) if key == "#"}


def power_on():
    """The bolt in the energy green."""
    return paint(ICON_SIZE, ICON_SIZE, [(bolt_pixels(), ENERGY_GREEN)])


def power_off():
    """The bolt in grey, a red slash from the top left to the bottom right, a clear gap above it."""
    slash = {(i, i) for i in range(ICON_SIZE)}
    gap = {(i + 1, i) for i in range(ICON_SIZE - 1)}
    bolt = bolt_pixels() - slash - gap
    return paint(ICON_SIZE, ICON_SIZE, [(bolt, STRIP_GREY), (slash, RUNNING_RED)])


def frame(cut, line_colours, fill):
    """A 16 x 16 frame with 45 degree cut corners: one outline per colour, outermost first."""
    mask = cut_mask(16, 16, cut, cut, cut, cut)
    layers = [(mask, fill)]
    layers += list(zip(rings(mask, len(line_colours)), line_colours))
    return paint(16, 16, layers)


def panel_bar_track(p):
    """The 8 x 3 track: the empty-track grey inside a dark outline."""
    mask = {(x, y) for x in range(8) for y in range(3)}
    return paint(8, 3, [(mask, TRACK_DARK), (ring(mask), p["frame_outline"])])


TILE = {"type": "tile"}


# name -> (drawing, gui.scaling or None). Sizes and borders are the plan's (Task 14 table).
def build_sprites(p):
    return {
        "status_bar": (status_bar(p), nine((0, TRACK_INSET, 0, TRACK_INSET))),
        "status_bar_fill": (solid(TRACK_WIDTH, 4, ENERGY_GREEN), TILE),
        "status_bar_tick": (solid(TRACK_WIDTH, 2, RUNNING_RED), None),
        "power_on": (power_on(), None),
        "power_off": (power_off(), None),
        "status_panel": (frame(2, [p["frame_outline"], p["dark_edge"]], p["navy"]), nine(4)),
        "panel_bar_track": (panel_bar_track(p), nine(1)),
        "panel_bar_fill": (solid(4, 3, ENERGY_GREEN), TILE),
        "hover_box": (frame(3, [p["frame_outline"], p["cyan_edge"], p["tab_blue"]], p["navy"]), nine(4)),
    }


def check_slices(sprites):
    """Each nine-slice centre must repeat cleanly: its rows and its columns are all alike. A sprite
    with no left and right border (the status bar) keeps its width, so only its rows count."""
    for name, (image, scaling) in sprites.items():
        if scaling is None or scaling["type"] != "nine_slice":
            continue
        b = scaling["border"]
        left, top, right, bottom = (b, b, b, b) if isinstance(b, int) else (
            b["left"], b["top"], b["right"], b["bottom"])
        w, h = image.size
        columns = [tuple(image.getpixel((x, y)) for y in range(h)) for x in range(left, w - right)]
        rows = [tuple(image.getpixel((x, y)) for x in range(w)) for y in range(top, h - bottom)]
        if left + right == 0:
            columns = columns[:1]
        if len(set(columns)) > 1 or len(set(rows)) > 1:
            sys.exit("%s: the centre slices are not uniform, so the stretched sprite would show seams"
                     % name)


def write_sprites(sprites):
    root = MACHINE_ROOT.resolve()
    for name, (image, scaling) in sprites.items():
        path = (root / (name + ".png")).resolve()
        if path.parent != root:
            sys.exit("Refusing to write outside %s: %s" % (root, path))
        root.mkdir(parents=True, exist_ok=True)
        image.save(path)
        meta = path.with_name(path.name + ".mcmeta")
        if scaling is not None:
            ordered = {"type": scaling["type"], "width": image.width, "height": image.height}
            if "border" in scaling:
                ordered["border"] = scaling["border"]
            meta.write_text(json.dumps({"gui": {"scaling": ordered}}, indent=2) + "\n", newline="\n")
        elif meta.exists():
            meta.unlink()
        print("wrote", path.relative_to(REPO))


# ---- contact sheet ----

def scaled(sprites, name, width, height):
    """The sprite at width x height as the game draws it (nine-slice, tile, or whole)."""
    image, scaling = sprites[name]
    if scaling is not None and scaling["type"] == "tile":
        out = Image.new("RGBA", (width, height), CLEAR)
        for y in range(0, height, image.height):
            for x in range(0, width, image.width):
                out.alpha_composite(image.crop((0, 0, min(image.width, width - x),
                                                min(image.height, height - y))), (x, y))
        return out
    if scaling is None:
        return image.resize((width, height), Image.NEAREST)
    return nine_slice(image, scaling, width, height)


def scene(sprites, font):
    """The sprites in use, 1 GUI px = 1 px: the bar at the left of the Processor screen (empty and
    idle, 75 % and running), two status panels (powered, unpowered) and two hover boxes."""
    processor = Image.open(PROCESSOR).convert("RGBA").crop((0, 0, 176, 222))
    out = Image.new("RGBA", (2 * (8 + 176) + 30 + 200, 222), (70, 74, 70, 255))
    draw = ImageDraw.Draw(out)
    track_h = 222 - 2 * TRACK_INSET
    for i, (energy, running) in enumerate(((0.0, False), (0.75, True))):
        x0 = i * (8 + 176 + 10)
        out.alpha_composite(scaled(sprites, "status_bar", 8, 222), (x0, 0))
        fill_h = int(track_h * energy)
        if fill_h > 0:
            out.alpha_composite(scaled(sprites, "status_bar_fill", TRACK_WIDTH, fill_h),
                                (x0 + TRACK_INSET, TRACK_INSET + track_h - fill_h))
        if running:
            out.alpha_composite(sprites["status_bar_tick"][0], (x0 + TRACK_INSET, TRACK_INSET))
        out.alpha_composite(processor, (x0 + 8, 0))
    px = 2 * (8 + 176 + 10) + 10
    for i, (icon, lines) in enumerate((("power_on", ["Processing 42 %"]),
                                       ("power_off", ["Processing 42 %", "No power"]))):
        y0 = 10 + i * 50
        h = 4 + 15 * len(lines) + 4
        w = 14 + int(max(font.getlength(line) for line in lines)) + 6
        out.alpha_composite(scaled(sprites, "status_panel", w, h), (px, y0))
        out.alpha_composite(sprites[icon][0], (px + 4, y0 + 4))
        draw.text((px + 14, y0 + 2), lines[0], fill=(255, 255, 255, 255), font=font)
        out.alpha_composite(scaled(sprites, "panel_bar_track", 40, 3), (px + 14, y0 + 14))
        out.alpha_composite(scaled(sprites, "panel_bar_fill", 17, 3), (px + 14, y0 + 14))
        for j, line in enumerate(lines[1:]):
            draw.text((px + 14, y0 + 19 + 15 * j), line, fill=(255, 85, 85, 255), font=font)
    for i, lines in enumerate((["Processor", "Working 42 %", "Chip: tier 2"],
                               ["Processor", "No power", "Tank: tier 1"])):
        y0 = 115 + i * 52
        w = 4 + int(max(font.getlength(line) for line in lines)) + 6
        out.alpha_composite(scaled(sprites, "hover_box", w, 4 + 12 * len(lines) + 4), (px, y0))
        for j, line in enumerate(lines):
            colour = (255, 85, 85, 255) if line == "No power" else (
                (170, 170, 170, 255) if j == 2 else (255, 255, 255, 255))
            draw.text((px + 5, y0 + 3 + 12 * j), line, fill=colour, font=font)
    return out


def checker(size, scale):
    back = Image.new("RGBA", size, (92, 92, 92, 255))
    for cy in range(0, size[1], scale * 2):
        for cx in range(0, size[0], scale * 2):
            if (cx // (scale * 2) + cy // (scale * 2)) % 2:
                back.paste((124, 124, 124, 255), (cx, cy, cx + scale * 2, cy + scale * 2))
    return back


def make_sheet(sprites, mockup_folder, out_path):
    scale = 4
    font = ImageFont.load_default()
    pad, label_h = 12, 16
    cells = [(name, image) for name, (image, _) in sprites.items()]
    cells += [("status_bar 8x222", scaled(sprites, "status_bar", 8, 222)),
              ("status_panel 60x34", scaled(sprites, "status_panel", 60, 34)),
              ("hover_box 90x40", scaled(sprites, "hover_box", 90, 40))]
    big = [(label, image.resize((image.width * scale, image.height * scale), Image.NEAREST))
           for label, image in cells]
    the_scene = scene(sprites, font)
    grey = ImageOps.grayscale(the_scene.convert("RGB")).convert("RGBA")
    big_scene = the_scene.resize((the_scene.width * scale, the_scene.height * scale), Image.NEAREST)
    big_grey = grey.resize((grey.width * scale, grey.height * scale), Image.NEAREST)
    mockups = []
    for name in MOCKUPS:
        path = Path(mockup_folder) / name
        if not path.exists():
            sys.exit("No mock-up picture %s" % path)
        image = Image.open(path).convert("RGBA")
        image = image.resize((image.width // 2, image.height // 2), Image.LANCZOS)
        mockups.append(("mock-up " + name + " (half size; placeholder pixels)", image))

    total_w = max(sum(i.width + pad for _, i in big) + pad, big_scene.width + 2 * pad,
                  sum(i.width + pad for _, i in mockups[:2]) + pad)
    sprites_h = max(i.height for _, i in big) + label_h
    mock_h = max(i.height for _, i in mockups[:2]) + max(i.height for _, i in mockups[2:]) + 2 * label_h + pad
    total_h = pad + sprites_h + pad + 2 * (label_h + big_scene.height + pad) + mock_h + pad
    sheet = Image.new("RGBA", (total_w, total_h), (40, 40, 44, 255))
    draw = ImageDraw.Draw(sheet)
    white = (230, 230, 230, 255)

    x, y = pad, pad
    for label, image in big:
        back = checker(image.size, scale)
        back.alpha_composite(image)
        draw.text((x, y), "%s %dx%d" % (label.split(" ")[0], image.width // scale, image.height // scale),
                  fill=white, font=font)
        sheet.alpha_composite(back, (x, y + label_h))
        x += max(image.width, 120) + pad
    y += sprites_h + pad
    draw.text((pad, y), "In use, 4x: status bar empty+idle and 75 %+running beside processor.png; "
              "status panels (powered, unpowered; bars 40x3); hover boxes", fill=white, font=font)
    sheet.alpha_composite(big_scene, (pad, y + label_h))
    y += label_h + big_scene.height + pad
    draw.text((pad, y), "Same scene in grey: powered and unpowered must still differ without colour (D354)",
              fill=white, font=font)
    sheet.alpha_composite(big_grey, (pad, y + label_h))
    y += label_h + big_grey.height + pad
    for row in (mockups[:2], mockups[2:]):
        x = pad
        for label, image in row:
            draw.text((x, y), label, fill=white, font=font)
            sheet.alpha_composite(image, (x, y + label_h))
            x += image.width + pad
        y += label_h + max(i.height for _, i in row) + pad
    out_path = Path(out_path)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path)
    print("wrote", out_path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("assets_repo", help="the ProjectNublar-Assets checkout")
    parser.add_argument("--sheet", help="also write a 4x contact sheet to this path")
    parser.add_argument("--mockups", default=str(REPO / "build/concept/f1.10"),
                        help="folder with the q1, q4, q6 and q7 mock-up pictures "
                             "(default: build/concept/f1.10 of this checkout)")
    args = parser.parse_args()
    sprites = build_sprites(load_palette(args.assets_repo))
    check_slices(sprites)
    write_sprites(sprites)
    if args.sheet:
        make_sheet(sprites, args.mockups, args.sheet)


if __name__ == "__main__":
    main()
