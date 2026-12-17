"""Draws the Sequencer screen sprites of F1.4 Task 14 (agent-made art, D310) on the pixel grid.

Usage, from the repo root (needs Pillow):
    python tools/gui-sprites/make_sequencer_sprites.py [--trial <folder>] [--context <out.png>]
    python tools/gui-sprites/make_sequencer_sprites.py --synthesis

The design is the two approved mock-ups (docs/mockups/2026-10-29-sequencer-screens-approved.html
and docs/mockups/2026-10-30-sequencer-m3e-mockup.html). Every colour below is a value of their
palette P, and every shape is one of their drawing calls on the true pixel grid. Where a mock-up
path cuts a corner by k px, the grid keeps the half-covered pixels, so the cut is k - 1 px: the rule
of the job K trial (build/art/f1.4-gui/k-gui-from-mockups-sequencer/), which matched the mock-up
pixel for pixel.

Made here by code:
  - empty-slot icons: the real item textures (hard_drive, test_tube_full, test_tube) at full
    alpha; the screen draws them at the faint value of its contrast level (faint(): FA 0.28,
    0.40, 0.55);
  - contrast variants (D313): each sprite in P.bd, P.off or P.panel (row_bar_track, gene_square,
    list_panel, card_panel, and message_frame from the trial) also has _medium and _high files in
    the colours of the mock-up's CT levels;
  - icon_lock: IC.lock in white, tinted by the screen with P.dim of its contrast level;
  - the isolated look of the m3e mock-up: the purple gene square, the chosen row, the badge and
    the message accent; the "Locked" badge and the chosen row of a gene that is not isolated; the chosen species row's track; the list and card panels;
  - chip icons and run icons: the mock-up's IC and MS bitmaps;
  - chip_frame and card_bracket: white masks that the screen tints with its fixed colours, because
    the mock-up draws one shape in several state colours (the chip: P.dark, then the state colour
    at 0.2; the brackets: cyan, or purple for an isolated gene);
  - row_bar_fill and row_bar_wave: white masks too (a species bar is cyan, the bar of an animal on
    the gene card has the animal's colour);
  - helix_light: a white recolour of gui/dna_spiral.png (whiteHelix());
  - tab_selected: the tab trapezoid of gui/sequencer.png with a brighter fill;
  - tab_hover: the same trapezoid's shape in white at 0.09, the mock-up's hov() light (Task 15);
  - slot_well: the slot box of the pop-up, drawPop()'s P.dark fill and 1 px P.bd border, at the
    game's 18 px slot pitch (Task 16);
  - the list pieces: row, bars, wave strip, gene squares, tick and back arrow;
  - glow_slot: the job K trial's canvas-blur rule for the slot glow (glowK() at the peak of its
    pulse), 35 % weaker and smaller (D540).

Copied unchanged from the trial with --trial (the button and list glows with canvas blur, the
event frame with its soft shadow, the outline and the read head): see TRIAL_COPIES. The script
always writes the .png.mcmeta of each nine-slice (NINE_SLICES).

With --context it writes a check sheet for style guide 11.7: the sprites placed on the real screen
textures at the mock-up positions, beside the approved mock-up states, at GUI scales 1, 2 and 3,
and in the 320 px narrow frame.

With --synthesis it writes only the art of the Synthesis tab (F1.6), and nothing of the list above:
the sprites in gui/sprites/sequencer/synthesis/, gui/center_rings_white.png and the embryo textures in
gui/synthesis/. Each one is a crop or a recolour of the mod's art, or a shape of the m3e mock-up. The
bars and the "Upgrades" box are those of docs/mockups/2026-12-17-synthesis-upgrade-slots-approved.png
(D915), and
the light and the ring of the start animation are those of the approved clip (D930).
"""
import argparse
import json
import math
import re
import shutil
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_widget_sprites import cut_mask, framed, paint, ring  # noqa: E402

REPO = Path(__file__).resolve().parents[2]
TEXTURES = REPO / "common/src/main/resources/assets/projectnublar/textures"
OUT = TEXTURES / "gui/sprites/sequencer"
SYNTHESIS_OUT = OUT / "synthesis"
EMBRYO_OUT = TEXTURES / "gui/synthesis"
MOCKUPS = REPO / "docs/mockups"
CLEAR = (0, 0, 0, 0)


def hex_colour(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def alpha_of(fraction):
    return int(round(fraction * 255))


# The mock-up palette P (both files hold the same values).
HI = hex_colour("#5FD3F3")           # progress, the chosen item
OK = hex_colour("#6EE36E")           # done
WARN = hex_colour("#F0B43C")         # the input needed next
FAULT = hex_colour("#DC2828")        # a fault that holds the run (D533)
ISO = hex_colour("#B07CFF")          # an isolated gene
BORDER = hex_colour("#577694")       # P.bd
OFF = hex_colour("#20384F")          # P.off, empty tracks
DARK = (11, 26, 40, alpha_of(0.88))   # P.dark, the slot well of the pop-up
SELECTED = (52, 96, 136, alpha_of(0.75))   # P.sel
TAB = hex_colour("#163758")
TAB_SELECTED = hex_colour("#1F4568")  # the pop-up face of the m3e mock-up, a lighter navy
WHITE = (255, 255, 255, 255)
FAINT = 0.28                          # faint(): FA at standard contrast; the screen applies it
HOVER = alpha_of(0.09)                # hov(): white at 0.09
BRACKET = alpha_of(0.7)               # corners(): A(.7)
TRACK_SELECTED = (15, 34, 52, alpha_of(0.9))   # prog() track of the chosen species row (L112)
ISO_ROW = hex_colour("#4A3270")       # the chosen Isolated-list row when isolated (L129)
ISO_EDGE = hex_colour("#7E4FE0")      # the edge of the "Isolated" badge (L132)
LOCKED_FILL = hex_colour("#13293D")   # the "Locked" badge (L132); its edge is P.bd
GENE_ROW = hex_colour("#2A4D6E")      # the chosen Isolated-list row when not isolated (L129)
ISO_GRADIENT = (hex_colour("#D0A8FF"), hex_colour("#B07CFF"), hex_colour("#7E4FE0"))  # GR._iso

# The contrast levels CT of the m3e mock-up (D313): P.bd, P.off and P.panel at standard, medium and
# high. Each sprite drawn in one of these colours gets a _medium and a _high variant.
CONTRAST = {
    "": {"bd": BORDER, "off": OFF, "panel": (15, 34, 52, alpha_of(0.81))},
    "_medium": {"bd": hex_colour("#7393B2"), "off": hex_colour("#2B4866"),
                "panel": (12, 28, 44, alpha_of(0.9))},
    "_high": {"bd": hex_colour("#A3BDD6"), "off": hex_colour("#3A5D80"),
              "panel": (8, 20, 32, alpha_of(0.96))},
}

# IC and MS of the m3e mock-up (lines 24 to 33), and two glyphs of its font FG.
ICONS = {
    "warn": "..###..|.#...#.|#..#..#|#..#..#|#.....#|.#.#.#.|..###..",
    "ok": ".......|......#|.....#.|#...#..|.#.#...|..#....|.......",
    "iso": ".......|..###..|.#####.|.#####.|.#####.|..###..|.......",
    "lock": ".###.|#...#|#####|##.##|#####",
}
RUN_SHAPES = {
    "run_square": ".......|.#####.|.#####.|.#####.|.#####.|.#####.|.......",
    "run_circle": "..###..|.#####.|#######|#######|#######|.#####.|..###..",
    "run_diamond": "...#...|..###..|.#####.|#######|.#####.|..###..|...#...",
}
TICK_GLYPH = ".....|.....|....#|...#.|#.#..|.#..."
BACK_GLYPH = "..|..|.#|#.|.#"

# Nine-slice scaling of each stretched sprite. stretch_inner: the game stretches the middle instead
# of repeating a tile smaller than 16 px (D309 "Otherwise the panel stretches").
TRACK_BORDER = {"left": 1, "top": 1, "right": 2, "bottom": 1}
NINE_SLICES = {
    "glow_button": {"left": 24, "top": 19, "right": 24, "bottom": 19},
    "glow_panel": 24,
    "chip_frame": 2,
    "badge_isolated": 2,
    "badge_locked": 2,
    "badge_locked_medium": 2,
    "badge_locked_high": 2,
    "message_frame": 12,
    "message_frame_medium": 12,
    "message_frame_high": 12,
    "popup_outline": 5,
    "row_selected": 3,
    "row_bar_track": TRACK_BORDER,
    "row_bar_track_medium": TRACK_BORDER,
    "row_bar_track_high": TRACK_BORDER,
    "row_bar_track_selected": TRACK_BORDER,
    "card_bracket": 5,
    "list_panel": 1,
    "list_panel_medium": 1,
    "list_panel_high": 1,
}

# The slot glow: glowP() of the m3e mock-up around the 21 px slot box, at the peak of its pulse
# (globalAlpha 0.3 + 0.35, shadowBlur 5 + 7). D540 keeps 65 % of the opacity, of the blur and of
# the halo room (12 px before). The peak is written as the mock-up computes it, so that the old
# values (room 12, factor 1) give the trial's file byte for byte.
SLOT_BOX = 21
SLOT_GLOW_ROOM = 8
SLOT_GLOW_FACTOR = 0.65
SLOT_GLOW_OPACITY = (0.3 + 0.35) * SLOT_GLOW_FACTOR
SLOT_GLOW_BLUR = (5 + 7) * SLOT_GLOW_FACTOR

# ---- the Synthesis tab (F1.6) ----

# The bars of the approved picture. The unlit part is dark, with its corners cut as the lit part's,
# and a 2 px mark 4 px before its end.
TRACK_SIZE = (98, 10)
TRACK_FILL = hex_colour("#152A3E")
TRACK_CUT = 2
TRACK_MARK = (93, 4)
# GR of the m3e mock-up: the three stops of each bar, from left to right.
TANK_GRADIENTS = {
    "fill_water": ("#9FE3FF", "#3FA6F0", "#2558C8"),
    "fill_sugar": ("#FFFFFF", "#E6DDF0", "#B9AECB"),
    "fill_bone": ("#F6F2E4", "#D8CFB4", "#A0927A"),
    "fill_plant": ("#C2F27A", "#5FBF3A", "#2E7A2A"),
}
# drawSyn() of the m3e mock-up: the fill and the bottom line of Begin in each state.
BEGIN_COLOURS = {
    "begin_dim": ("#132C45", "#2C4A66"),
    "begin_ready": ("#2E8A48", "#6EE36E"),
    "begin_running": ("#163758", "#5FD3F3"),
}
# The empty-slot icon, and the function of the m3e mock-up that draws it.
INGREDIENT_ICONS = {
    "slot_water": "bucket",
    "slot_sugar": "sugar",
    "slot_bone": "bonemeal",
    "slot_plant": "leaf",
}
BEGIN_SIZE = (70, 12)
UPGRADES_FILL = hex_colour("#0F2234")   # the inside of the "Upgrades" box in the approved picture
# The slices keep the cut corners and the mark in their shape in the 86 px track of the narrow frame.
SYNTHESIS_NINE_SLICES = {"tank_track": {"left": 3, "top": 3, "right": 5, "bottom": 3}}

# The embryo in gui/synth_page.png: a 128 px square, its outline in the page and its cyan fill.
EMBRYO = 128
EMBRYO_PARTS = {"embryo_outline": (111, 36), "embryo_fill": (351, 0)}
EMBRYO_FACTORS = (2, 3, 4)
EMBRYO_GLOW_ROOM = 8
EMBRYO_GLOW_BLUR = 3
# Plain textures: the game smooths them, so that the embryo glides between screen pixels (D930).
SMOOTH_TEXTURE = {"texture": {"blur": True, "clamp": True}}

RING_CELL = 175   # gui/center_pieces.png: three cells across, two down; the sixth holds the logo
RING_CELLS = 5

# Sprite name: the trial file in <trial>/out/sequencer/ that it is a copy of.
TRIAL_COPIES = {
    "glow_button": "glow_button.png",
    "glow_panel": "glow_panel.png",
    "message_frame": "event_frame.png",
    "message_accent": "event_accent_run.png",
    "popup_outline": "popup_outline.png",
    "helix_read_head": "helix_read_head.png",
}


def bitmap(rows, colour, shadow=None):
    """A bitmap of '#' rows; with a shadow colour, the font's shadow one pixel down and right."""
    lines = rows.split("|")
    width, height = len(lines[0]), len(lines)
    pad = 1 if shadow else 0
    image = Image.new("RGBA", (width + pad, height + pad), CLEAR)
    on = {(x, y) for y, line in enumerate(lines) for x, ch in enumerate(line) if ch == "#"}
    if shadow:
        for x, y in on:
            image.putpixel((x + 1, y + 1), shadow)
    for pixel in on:
        image.putpixel(pixel, colour)
    return image


def font_shadow(colour):
    """The shadow colour of the mock-up's sh() and of the vanilla font: each channel / 4."""
    return (colour[0] >> 2, colour[1] >> 2, colour[2] >> 2, 255)


def solid(width, height, colour):
    return Image.new("RGBA", (width, height), colour)


def slot_icon(name):
    """An item texture at full alpha: the screen draws it at the faint value of its contrast level
    (faint(): 0.28, 0.40 or 0.55), which a sprite baked at one value could not reach."""
    return Image.open(TEXTURES / "item" / (name + ".png")).convert("RGBA")


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


def iso_gradient(width, height):
    """gf(..., '_iso'): the three purple stops across the width, sampled at the pixel centres."""
    image = Image.new("RGBA", (width, height), CLEAR)
    first, middle, last = ISO_GRADIENT
    for x in range(width):
        t = (x + 0.5) / width
        colour = lerp(first, middle, t * 2) if t < 0.5 else lerp(middle, last, t * 2 - 1)
        for y in range(height):
            image.putpixel((x, y), colour)
    return image


def recolour(image, old, new):
    """The image with every pixel of the old colour (RGB) in the new colour; alpha stays."""
    out = image.copy()
    out.putdata([(new[0], new[1], new[2], a) if (r, g, b) == old[:3] else (r, g, b, a)
                 for r, g, b, a in image.getdata()])
    return out


def badge(fill, edge):
    """A gene-card badge: the fill with a 1 px edge and the chip's 45 degree cut corners."""
    mask = cut_mask(16, 11, 1, 1, 1, 1)
    return paint(16, 11, [(mask, fill), (ring(mask), edge)])


def list_panel(level):
    """panel(): P.panel with a 1 px P.bd border, for the species and gene lists."""
    colours = CONTRAST[level]
    mask = cut_mask(16, 16)
    return paint(16, 16, [(mask, colours["panel"]), (ring(mask), colours["bd"])])


def contrast_sprites():
    """The sprites in P.bd, P.off or P.panel, at each contrast level."""
    sprites = {}
    for level, colours in CONTRAST.items():
        sprites["row_bar_track" + level] = row_bar_track(colours["off"])
        mask = cut_mask(4, 4)
        sprites["gene_square" + level] = paint(4, 4, [(mask, colours["off"]),
                                                      (ring(mask), colours["bd"])])
        sprites["list_panel" + level] = list_panel(level)
        sprites["card_panel" + level] = solid(16, 16, colours["panel"])
        sprites["badge_locked" + level] = badge(LOCKED_FILL, colours["bd"])
    return sprites


def message_frame_variants():
    """The trial's event frame with its P.bd border in the medium and high colours."""
    frame = Image.open(OUT / "message_frame.png").convert("RGBA")
    return {"message_frame" + level: recolour(frame, BORDER, CONTRAST[level]["bd"])
            for level in ("_medium", "_high")}


def helix_light():
    """whiteHelix(): the alpha of dna_spiral.png in white."""
    spiral = Image.open(TEXTURES / "gui/dna_spiral.png").convert("RGBA")
    white = Image.new("RGBA", spiral.size, WHITE)
    white.putalpha(spiral.getchannel("A"))
    return white


def tab_selected():
    """The Sequence tab trapezoid of sequencer.png (its front layer) with a brighter fill."""
    sequencer = Image.open(TEXTURES / "gui/sequencer.png").convert("RGBA")
    tab = sequencer.crop((92, 204, 171, 214))
    tab.putdata([TAB_SELECTED if pixel == TAB else pixel for pixel in tab.getdata()])
    return tab


def tab_hover():
    """hov() on a tab: the tab trapezoid of sequencer.png as a mask, white at 0.09."""
    sequencer = Image.open(TEXTURES / "gui/sequencer.png").convert("RGBA")
    tab = sequencer.crop((92, 204, 171, 214))
    light = (255, 255, 255, HOVER)
    tab.putdata([light if pixel[3] > 0 else CLEAR for pixel in tab.getdata()])
    return tab


def row_bar_track(colour):
    """prog(): the empty track with its cyan stop dot 2 px from the end."""
    image = solid(16, 3, colour)
    image.putpixel((14, 1), HI)
    return image


def row_bar_wave():
    """wave() at full amplitude: a 3 px bar on a sine of 10 px; two periods so code slices it."""
    image = Image.new("RGBA", (20, 5), CLEAR)
    for x in range(20):
        offset = int(round(math.sin(2 * math.pi * (x + 0.25) / 10)))
        for y in range(3):
            image.putpixel((x, 1 + offset + y), WHITE)
    return image


def card_bracket():
    """corners(): four 5 px L marks in white at 0.7; the nine-slice keeps them in the corners."""
    size, arm = 16, 5
    colour = (255, 255, 255, BRACKET)
    image = Image.new("RGBA", (size, size), CLEAR)
    last = size - 1
    for i in range(arm):
        for x, y in ((i, 0), (0, i), (last - i, 0), (last, i), (i, last), (0, last - i),
                     (last - i, last), (last, last - i)):
            image.putpixel((x, y), colour)
    return image


def slot_glow():
    """The glow of the 21 px slot box, in the amber of the next input."""
    return stroke_glow(ring(cut_mask(SLOT_BOX, SLOT_BOX)), SLOT_BOX, SLOT_BOX, WARN)


def stroke_glow(stroke, width, height, colour):
    """The trial's rule (paint_op): a 1 px stroke, its canvas shadow as a Gaussian blur of sigma
    shadowBlur / 4 on the mock-up's 2x backing store, the stroke on top, then the opacity. The
    image has SLOT_GLOW_ROOM clear px around the box of the stroke."""
    line = paint(width, height, [(stroke, colour)])
    sigma = SLOT_GLOW_BLUR / 4
    pad = math.ceil(3 * sigma) + 3
    mask = Image.new("L", (width + 2 * pad, height + 2 * pad))
    mask.paste(line.getchannel("A"), (pad, pad))
    glow = Image.new("RGBA", mask.size, colour)
    glow.putalpha(mask.filter(ImageFilter.GaussianBlur(sigma)))
    glow.alpha_composite(line, (pad, pad))
    glow.putalpha(glow.getchannel("A").point(lambda a: round(min(255, a * SLOT_GLOW_OPACITY))))
    # The trial composites onto a clear canvas before it crops; keep that step for its rounding.
    placed = Image.new("RGBA", glow.size, CLEAR)
    placed.alpha_composite(glow)
    start = pad - SLOT_GLOW_ROOM
    return placed.crop((start, start, start + width + 2 * SLOT_GLOW_ROOM,
                        start + height + 2 * SLOT_GLOW_ROOM))


def slot_well():
    """drawPop(): fr(sx, sy, 20, 20, P.dark) and bx(.., P.bd), 18 px for the game's slots."""
    image = solid(18, 18, BORDER)
    image.paste(DARK, (1, 1, 17, 17))
    return image


def build_sprites():
    """Every sprite that this script draws, by name."""
    sprites = {
        "slot_drive": slot_icon("hard_drive"),
        "slot_sample": slot_icon("test_tube_full"),
        "slot_leftover": slot_icon("test_tube"),
        "slot_well": slot_well(),
        "glow_slot": slot_glow(),
        "chip_frame": paint(16, 11, [(cut_mask(16, 11, 1, 1, 1, 1), WHITE)]),
        "chip_alert": bitmap(ICONS["warn"], WARN),
        "chip_alert_fault": bitmap(ICONS["warn"], FAULT),
        "chip_tick": bitmap(ICONS["ok"], OK),
        "chip_dot": bitmap(ICONS["iso"], ISO),
        "helix_light": helix_light(),
        "run_square": bitmap(RUN_SHAPES["run_square"], HI),
        "run_circle": bitmap(RUN_SHAPES["run_circle"], HI),
        "run_diamond": bitmap(RUN_SHAPES["run_diamond"], HI),
        "tab_selected": tab_selected(),
        "tab_hover": tab_hover(),
        "marker_line": solid(16, 2, HI),
        "row_hover": solid(16, 15, (255, 255, 255, HOVER)),
        "row_selected": paint(16, 15, [(cut_mask(16, 15, 2, 2, 2, 2), SELECTED)]),
        "row_selected_isolated": solid(16, 15, ISO_ROW),
        "row_selected_gene": solid(16, 15, GENE_ROW),
        "row_bar_track_selected": row_bar_track(TRACK_SELECTED),
        # White masks: a species bar is cyan, and the bar of an animal has the animal's colour.
        "row_bar_fill": solid(16, 3, WHITE),
        "row_bar_fill_done": solid(16, 3, OK),
        "row_bar_wave": row_bar_wave(),
        "card_bracket": card_bracket(),
        "gene_square_filled": solid(4, 4, HI),
        "gene_square_isolated": iso_gradient(4, 4),
        "gene_mark": bitmap(ICONS["iso"], ISO),
        # A white mask: the screen tints it with the dim text colour of its contrast level.
        "icon_lock": bitmap(ICONS["lock"], WHITE),
        "badge_isolated": badge(ISO_ROW, ISO_EDGE),
        "message_accent_isolated": iso_gradient(2, 8),
        "animal_tick": bitmap(TICK_GLYPH, OK, font_shadow(OK)),
        "back_arrow": bitmap(BACK_GLYPH, HI, font_shadow(HI)),
    }
    sprites.update(contrast_sprites())
    return sprites


def tank_track(page):
    """The outline of the page art's track with the dark inside and the mark. The cut corners are
    clear: the screen, or the page art's own track, shows through them."""
    width, height = TRACK_SIZE
    track = page.crop((8, 67, 8 + width, 67 + height))
    inside = cut_mask(width - 2, height - 2, TRACK_CUT, TRACK_CUT, TRACK_CUT, TRACK_CUT)
    plate = paint(width - 2, height - 2, [(inside, TRACK_FILL)])
    track.paste(plate, (1, 1))
    left, top = TRACK_MARK
    track.paste(HI, (left, top, left + 2, top + 2))
    return track


def tank_fill(stops):
    """The lit part of a full bar. The first and the last column have the end colours, as in the
    approved picture; the screen stretches it to the lit width and cuts the corners."""
    first, middle, last = [hex_colour(stop) for stop in stops]
    width, height = TRACK_SIZE[0] - 2, TRACK_SIZE[1] - 2
    image = Image.new("RGBA", (width, height), CLEAR)
    for x in range(width):
        t = 2 * x / (width - 1)
        colour = lerp(first, middle, t) if t < 1 else lerp(middle, last, t - 1)
        image.paste(colour, (x, 0, x + 1, height))
    return image


def begin_mask():
    """trp(): each row is 1 px shorter at each end than the row above it."""
    width, height = BEGIN_SIZE
    return {(x, y) for y in range(height) for x in range(y, width - y)}


def begin_button(fill, line):
    """Begin in one state: the trapezoid with a line on its bottom row, 1 px in from each end."""
    width, height = BEGIN_SIZE
    bottom = {(x, height - 1) for x in range(height, width - height)}
    return paint(width, height, [(begin_mask(), hex_colour(fill)), (bottom, hex_colour(line))])


def mockup_icon(function):
    """An ingredient icon: each fr(x+a, y+b, w, h, colour) of the mock-up's function, filled."""
    source = (MOCKUPS / "2026-10-30-sequencer-m3e-mockup.html").read_text(encoding="utf-8")
    body = re.search(r"function %s\(x,y\)\{(.*?)\}" % function, source)
    if body is None:
        sys.exit("The mock-up has no function %s(x,y)" % function)
    rectangles = re.findall(r"fr\(x\+(\d+),y\+(\d+),(\d+),(\d+),'(#[0-9A-Fa-f]{6})'\)", body[1])
    if not rectangles or len(rectangles) != body[1].count("fr("):
        sys.exit("Cannot read each fr() of the mock-up's %s()" % function)
    image = Image.new("RGBA", (16, 16), CLEAR)
    for x, y, width, height, colour in rectangles:
        left, top = int(x), int(y)
        image.paste(hex_colour(colour), (left, top, left + int(width), top + int(height)))
    return image


def white_by_distance(size, alpha_at):
    """A white square whose alpha (0 to 1) depends on the distance from its centre."""
    alpha = Image.new("L", (size, size))
    centre = size / 2
    alpha.putdata([alpha_of(alpha_at(math.hypot(x + 0.5 - centre, y + 0.5 - centre)))
                   for y in range(size) for x in range(size)])
    image = Image.new("RGBA", (size, size), WHITE)
    image.putalpha(alpha)
    return image


def start_ring():
    """The ring that leaves the screen when the embryo opens: solid to 1 px from its radius of
    120 px, clear at 2.4 px."""
    return white_by_distance(256, lambda r: min(1, max(0, (2.4 - abs(r - 120)) / 1.4)))


def start_glow():
    """The soft light behind the embryo when it opens."""
    return white_by_distance(128, lambda r: max(0, 1 - r / 64) ** 1.6)


def build_synthesis_sprites():
    """Every sprite of the Synthesis tab, by name."""
    page = Image.open(TEXTURES / "gui/synth_page.png").convert("RGBA")
    well = cut_mask(18, 18)
    begin_light = (255, 255, 255, HOVER)
    sprites = {
        "tank_track": tank_track(page),
        "tick": solid(1, 12, WHITE),
        "begin_hover": paint(*BEGIN_SIZE, [(begin_mask(), begin_light)]),
        "glow_begin": stroke_glow(ring(begin_mask()), *BEGIN_SIZE, OK),
        "upgrades_box": framed(98, 24, 3, BORDER, UPGRADES_FILL),
        "glow_well": stroke_glow(ring(well), 18, 18, WARN),
        "glow_well_done": stroke_glow(ring(well), 18, 18, OK),
        "slot_embryo": slot_icon("syringe_embryo"),
        "slot_result": Image.open(
            MOCKUPS / "2026-12-17-dino-embryo-syringe-sprite.png").convert("RGBA"),
        "slot_chip": slot_icon("iron_computer_chip"),
        "slot_tank": slot_icon("iron_tank_upgrade"),
        "start_ring": start_ring(),
        "start_glow": start_glow(),
    }
    for name, stops in TANK_GRADIENTS.items():
        sprites[name] = tank_fill(stops)
    for name, (fill, line) in BEGIN_COLOURS.items():
        sprites[name] = begin_button(fill, line)
    for name, function in INGREDIENT_ICONS.items():
        sprites[name] = mockup_icon(function)
    return sprites


def center_rings_white():
    """The ring cells of center_pieces.png in white, for a tint; the logo cell is clear."""
    pieces = Image.open(TEXTURES / "gui/center_pieces.png").convert("RGBA")
    white = Image.new("RGBA", pieces.size, CLEAR)
    for cell in range(RING_CELLS):
        left, top = cell % 3 * RING_CELL, cell // 3 * RING_CELL
        box = (left, top, left + RING_CELL, top + RING_CELL)
        white.paste(WHITE, box, pieces.crop(box).getchannel("A"))
    return white


def bleed(image, reach):
    """Gives each clear pixel up to `reach` px from the art the colour of its nearest art pixel and
    keeps it clear. The game's smooth filter mixes the hidden colour into a moving edge, so the
    black or white of a clear pixel would show there as a dark or light line."""
    source = image.load()
    width, height = image.size
    out = Image.new("RGBA", image.size, CLEAR)
    out.paste(image, (0, 0), image)
    target = out.load()
    steps = sorted(((dx, dy) for dx in range(-reach, reach + 1) for dy in range(-reach, reach + 1)),
                   key=lambda step: (step[0] ** 2 + step[1] ** 2, step))
    for y in range(height):
        for x in range(width):
            if source[x, y][3] > 0:
                continue
            for dx, dy in steps:
                if 0 <= x + dx < width and 0 <= y + dy < height and source[x + dx, y + dy][3] > 0:
                    target[x, y] = source[x + dx, y + dy][:3] + (0,)
                    break
    return out


def embryo_textures():
    """The embryo's outline and fill in hard blocks for the GUI scales 2 to 4, with one clear art
    pixel on each side, and the soft glow of the fill, baked because the game blurs nothing."""
    page = Image.open(TEXTURES / "gui/synth_page.png").convert("RGBA")
    textures = {}
    for part, (left, top) in EMBRYO_PARTS.items():
        art = page.crop((left, top, left + EMBRYO, top + EMBRYO))
        framed_art = Image.new("RGBA", (EMBRYO + 2, EMBRYO + 2), CLEAR)
        framed_art.paste(art, (1, 1))
        for factor in EMBRYO_FACTORS:
            size = framed_art.width * factor
            enlarged = framed_art.resize((size, size), Image.NEAREST)
            textures["%s_%dx" % (part, factor)] = bleed(enlarged, factor)
    left, top = EMBRYO_PARTS["embryo_fill"]
    size = EMBRYO + 2 * EMBRYO_GLOW_ROOM
    alpha = Image.new("L", (size, size))
    alpha.paste(page.crop((left, top, left + EMBRYO, top + EMBRYO)).getchannel("A"),
                (EMBRYO_GLOW_ROOM, EMBRYO_GLOW_ROOM))
    glow = Image.new("RGBA", alpha.size, WHITE)
    glow.putalpha(alpha.filter(ImageFilter.GaussianBlur(EMBRYO_GLOW_BLUR)))
    textures["embryo_glow"] = glow
    return textures


def write_synthesis():
    """Writes the art of the Synthesis tab and nothing else."""
    for name, image in build_synthesis_sprites().items():
        write_png(name, image, SYNTHESIS_OUT)
    for name, border in SYNTHESIS_NINE_SLICES.items():
        write_nine_slice(SYNTHESIS_OUT / (name + ".png"), border)
    write_png("center_rings_white", center_rings_white(), TEXTURES / "gui")
    for name, image in embryo_textures().items():
        write_png(name, image, EMBRYO_OUT)
        write_mcmeta(EMBRYO_OUT / (name + ".png"), SMOOTH_TEXTURE)


def write_png(name, image, folder=OUT):
    root = folder.resolve()
    path = (root / (name + ".png")).resolve()
    if path.parent != root:
        sys.exit("Refusing to write outside %s: %s" % (root, path))
    root.mkdir(parents=True, exist_ok=True)
    image.save(path)
    print("wrote", path.relative_to(REPO))


def write_meta():
    for name, border in NINE_SLICES.items():
        path = OUT / (name + ".png")
        if not path.exists():
            sys.exit("No %s: run with --trial first for the copied sprites" % path)
        write_nine_slice(path, border)


def write_nine_slice(path, border):
    with Image.open(path) as image:
        width, height = image.size
    scaling = {"type": "nine_slice", "width": width, "height": height, "border": border,
               "stretch_inner": True}
    write_mcmeta(path, {"gui": {"scaling": scaling}})


def write_mcmeta(path, content):
    meta = path.with_name(path.name + ".mcmeta")
    meta.write_text(json.dumps(content, indent=2) + "\n", newline="\n")
    print("wrote", meta.relative_to(REPO))


def copy_trial(trial):
    source = Path(trial) / "out" / "sequencer"
    for name, file in TRIAL_COPIES.items():
        OUT.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source / file, OUT / (name + ".png"))
        print("copied", file, "->", (OUT / (name + ".png")).relative_to(REPO))


# ---- context sheet (style guide 11.7) ----

def load(name):
    return Image.open(OUT / (name + ".png")).convert("RGBA")


def nine_slice(name, width, height):
    """The sprite at width x height the way the game draws a stretch_inner nine-slice."""
    image = load(name)
    border = NINE_SLICES[name]
    if isinstance(border, int):
        left = top = right = bottom = border
    else:
        left, top, right, bottom = border["left"], border["top"], border["right"], border["bottom"]
    sw, sh = image.size
    xs = [(0, left, 0, left), (left, sw - right, left, width - right), (sw - right, sw, width - right, width)]
    ys = [(0, top, 0, top), (top, sh - bottom, top, height - bottom), (sh - bottom, sh, height - bottom, height)]
    out = Image.new("RGBA", (width, height), CLEAR)
    for sx0, sx1, dx0, dx1 in xs:
        for sy0, sy1, dy0, dy1 in ys:
            if dx1 > dx0 and dy1 > dy0:
                piece = image.crop((sx0, sy0, sx1, sy1)).resize((dx1 - dx0, dy1 - dy0), Image.NEAREST)
                out.alpha_composite(piece, (dx0, dy0))
    return out


def tinted(image, colour, alpha=1.0):
    """The game's sprite tint: each channel times the colour, alpha times the colour's alpha."""
    out = image.copy()
    out.putdata([(r * colour[0] // 255, g * colour[1] // 255, b * colour[2] // 255,
                  int(round(a * colour[3] / 255 * alpha))) for r, g, b, a in image.getdata()])
    return out


def put(canvas, image, x, y):
    canvas.alpha_composite(image, (int(x), int(y)))


def screen_wide():
    """The frame as the mock-up's bg() draws it, rings at rest, and the Sequence page."""
    gui = TEXTURES / "gui"
    sequencer = Image.open(gui / "sequencer.png").convert("RGBA")
    centre = Image.open(gui / "center_pieces.png").convert("RGBA")
    page = Image.open(gui / "sequencer_page.png").convert("RGBA")
    canvas = sequencer.crop((0, 0, 351, 199))
    for i in range(5):
        piece = centre.crop(((i % 3) * 175, (i // 3) * 175, (i % 3) * 175 + 175, (i // 3) * 175 + 175))
        put(canvas, piece, 88, 12)
    put(canvas, centre.crop((350, 175, 413, 238)), 144, 68)
    put(canvas, sequencer.crop((0, 199, 351, 398)), 0, 0)
    put(canvas, page.crop((0, 0, 351, 199)), 0, 0)
    return canvas


def screen_narrow():
    """The 320 px frame of D317: the outer 160 px halves, and pageN()'s pieces of the page."""
    wide_frame = screen_wide_frame()
    page = Image.open(TEXTURES / "gui/sequencer_page.png").convert("RGBA")
    canvas = Image.new("RGBA", (320, 199), CLEAR)
    canvas.paste(wide_frame.crop((0, 0, 160, 199)), (0, 0))
    canvas.paste(wide_frame.crop((191, 0, 351, 199)), (160, 0))
    logo = Image.open(TEXTURES / "gui/center_pieces.png").convert("RGBA").crop((350, 175, 413, 238))
    put(canvas, logo, 128, 68)
    for (sx, sy, w, h), (dx, dy) in (((112, 23, 130, 12), (96, 23)), ((8, 42, 22, 22), (8, 42)),
                                     ((24, 150, 22, 22), (8, 150)), ((305, 150, 22, 22), (283, 150)),
                                     ((52, 148, 250, 26), (32, 148))):
        put(canvas, page.crop((sx, sy, sx + w, sy + h)), dx, dy)
    return canvas


def screen_wide_frame():
    """The frame of bg() with no rings and no logo: the narrow frame cuts its halves from it."""
    sequencer = Image.open(TEXTURES / "gui/sequencer.png").convert("RGBA")
    canvas = sequencer.crop((0, 0, 351, 199))
    put(canvas, sequencer.crop((0, 199, 351, 398)), 0, 0)
    return canvas


def chip(canvas, right, y, state_colour, icon, width=60):
    """chip(): P.dark plate, the state colour at 0.2 on top, the icon at (+3, +2)."""
    x = right - width
    frame = nine_slice("chip_frame", width, 11)
    put(canvas, tinted(frame, (11, 26, 40, alpha_of(0.88))), x, y)
    put(canvas, tinted(frame, state_colour, 0.2), x, y)
    put(canvas, load(icon), x + 3, y + 2)


FAINT_LEVELS = {"": 0.28, "_medium": 0.40, "_high": 0.55}   # CT fa of the m3e mock-up


def faint(canvas, name, x, y, level):
    """An empty-slot icon at the faint value of the contrast level, as the screen draws it."""
    put(canvas, tinted(load(name), WHITE, FAINT_LEVELS[level]), x, y)


def tabs(canvas, sub_x, sub_w=36):
    put(canvas, load("tab_selected"), 92, 5)
    put(canvas, load("marker_line").resize((44, 2), Image.NEAREST), 109, 15)
    put(canvas, load("marker_line").resize((sub_w, 2), Image.NEAREST), sub_x, 30)


def panels(canvas, level, list_box=(36, 42, 150, 102), card_box=(197, 37, 142, 108)):
    """panel() under the list, and the card's P.panel fill under its brackets."""
    put(canvas, nine_slice("list_panel" + level, list_box[2], list_box[3]), list_box[0], list_box[1])
    if card_box:
        card = load("card_panel" + level).resize((card_box[2], card_box[3]), Image.NEAREST)
        put(canvas, card, card_box[0], card_box[1])


def species_rows(canvas, x0, width, bar_x, bar_w, selected, running, done_rows, level=""):
    for i in range(6):
        y = 45 + i * 16
        if i == selected:
            put(canvas, nine_slice("row_selected", width, 15), x0, y)
        if i == 1:
            put(canvas, load("row_hover").resize((width, 15), Image.NEAREST), x0, y)
        filled = bar_w if i in done_rows else bar_w * (40 + 9 * i) // 100
        if i in done_rows:
            put(canvas, load("row_bar_fill_done").resize((bar_w, 3), Image.NEAREST), bar_x, y + 6)
            continue
        if i == running:
            wave = tinted(load("row_bar_wave"), HI)
            for sx in range(0, filled, 10):
                w = min(10, filled - sx)
                put(canvas, wave.crop((sx % 10, 0, sx % 10 + w, 5)), bar_x + sx, y + 5)
        else:
            fill = tinted(load("row_bar_fill"), HI)
            put(canvas, fill.resize((filled, 3), Image.NEAREST), bar_x, y + 6)
        track = "row_bar_track_selected" if i == selected else "row_bar_track" + level
        put(canvas, nine_slice(track, bar_w - filled - 1, 3), bar_x + filled + 1, y + 6)


def helix(canvas, x0, progress, running):
    spiral = Image.open(TEXTURES / "gui/dna_spiral.png").convert("RGBA")
    width = int(241 * progress)
    put(canvas, spiral.crop((0, 0, width, 19)), x0, 152)
    if running:
        light = load("helix_light")
        for k, a in enumerate((0.6, 0.4, 0.2)):
            sx = width - 5 * (k + 1)
            put(canvas, tinted(light.crop((sx, 0, sx + 5, 19)), WHITE, a), x0 + sx, 152)
        put(canvas, load("helix_read_head"), x0 + width - 7, 145)


def message(canvas, centre_x, y, width, accent, level=""):
    """toast(): the frame with its 8 px shadow room, and the accent at (+4, +3)."""
    x = centre_x - width // 2
    put(canvas, nine_slice("message_frame" + level, width + 16, 34), x - 8, y - 8)
    put(canvas, load(accent), x + 4, y + 3)


def state_no_drive(level=""):
    canvas = screen_wide()
    tabs(canvas, 139)
    panels(canvas, level)
    chip(canvas, 340, 21, WARN, "chip_alert")
    put(canvas, load("glow_slot"), 8 - SLOT_GLOW_ROOM, 42 - SLOT_GLOW_ROOM)
    faint(canvas, "slot_drive", 11, 45, level)
    faint(canvas, "slot_sample", 27, 153, level)
    faint(canvas, "slot_leftover", 308, 153, level)
    put(canvas, tinted(nine_slice("card_bracket", 144, 110), HI), 196, 36)
    return canvas


def state_sequencing(level=""):
    canvas = screen_wide()
    tabs(canvas, 139)
    panels(canvas, level)
    chip(canvas, 340, 21, HI, "run_circle")
    species_rows(canvas, 38, 140, 124, 26, selected=0, running=0, done_rows={3}, level=level)
    put(canvas, tinted(nine_slice("card_bracket", 144, 110), HI), 196, 36)
    faint(canvas, "slot_leftover", 308, 153, level)
    helix(canvas, 56, 0.5, True)
    return canvas


def state_done():
    canvas = screen_wide()
    tabs(canvas, 139)
    panels(canvas, "")
    chip(canvas, 340, 21, OK, "chip_tick", width=40)
    species_rows(canvas, 38, 140, 124, 26, selected=0, running=-1, done_rows={3})
    put(canvas, tinted(nine_slice("card_bracket", 144, 110), HI), 196, 36)
    put(canvas, Image.open(TEXTURES / "gui/dna_spiral.png").convert("RGBA"), 56, 152)
    message(canvas, 176, 178, 106, "message_accent")
    return canvas


def state_isolated():
    canvas = screen_wide()
    tabs(canvas, 180)
    panels(canvas, "")
    chip(canvas, 340, 21, ISO, "chip_dot", width=80)
    genes = [[1, 1], [1], [1, 0], [1, 1, 0, 0], [1, 0, 0, 0, 0, 0], [0, 0]]
    for i, squares in enumerate(genes):
        y = 45 + i * 16
        isolated = all(squares)
        if i == 0:
            put(canvas, load("row_selected_isolated").resize((140, 15), Image.NEAREST), 38, y)
            put(canvas, load("gene_mark"), 108, y + 4)
        for k, filled in enumerate(squares):
            name = "gene_square_isolated" if isolated else "gene_square_filled"
            put(canvas, load(name if filled else "gene_square"), 120 + k * 6, y + 6)
    put(canvas, tinted(nine_slice("card_bracket", 144, 110), ISO), 196, 36)
    put(canvas, nine_slice("badge_isolated", 43, 11), 332 - 43, 41)
    put(canvas, load("animal_tick"), 327, 73)
    put(canvas, load("animal_tick"), 327, 88)
    message(canvas, 176, 178, 76, "message_accent_isolated")
    return canvas


def state_isolated_running(level=""):
    """drawIso() before the turtle is done: the chosen gene row is blue and its badge Locked."""
    canvas = screen_wide()
    tabs(canvas, 180)
    panels(canvas, level)
    chip(canvas, 340, 21, HI, "run_diamond", width=80)
    genes = [[1, 0], [1], [1, 0], [1, 1, 0, 0], [1, 0, 0, 0, 0, 0], [0, 0]]
    for i, squares in enumerate(genes):
        y = 45 + i * 16
        isolated = all(squares)
        if i == 0:
            put(canvas, load("row_selected_gene").resize((140, 15), Image.NEAREST), 38, y)
        for k, filled in enumerate(squares):
            name = "gene_square_isolated" if isolated else "gene_square_filled"
            put(canvas, load(name if filled else "gene_square" + level), 120 + k * 6, y + 6)
    put(canvas, tinted(nine_slice("card_bracket", 144, 110), HI), 196, 36)
    put(canvas, nine_slice("badge_locked" + level, 49, 11), 332 - 49, 41)
    put(canvas, load("animal_tick"), 327, 73)
    helix(canvas, 56, 0.6, True)
    return canvas


def state_popup():
    canvas = state_no_drive()
    dim = Image.new("RGBA", canvas.size, (4, 10, 16, alpha_of(0.55)))
    canvas.alpha_composite(dim)
    put(canvas, tinted(nine_slice("popup_outline", 150, 76), WHITE, 0.75), 101, 62)
    return canvas


def state_narrow():
    canvas = screen_narrow()
    put(canvas, load("marker_line").resize((36, 2), Image.NEAREST), 123, 30)
    chip(canvas, 309, 21, HI, "run_square")
    put(canvas, load("card_panel").resize((264, 108), Image.NEAREST), 36, 37)
    put(canvas, tinted(nine_slice("card_bracket", 266, 110), HI), 35, 36)
    put(canvas, load("back_arrow"), 42, 42)
    put(canvas, load("glow_slot"), 8 - SLOT_GLOW_ROOM, 150 - SLOT_GLOW_ROOM)
    faint(canvas, "slot_sample", 11, 153, "")
    faint(canvas, "slot_leftover", 286, 153, "")
    helix(canvas, 36, 0.3, True)
    return canvas


def state_narrow_list():
    canvas = screen_narrow()
    put(canvas, load("marker_line").resize((36, 2), Image.NEAREST), 123, 30)
    chip(canvas, 309, 21, HI, "run_square")
    panels(canvas, "", list_box=(36, 42, 264, 102), card_box=None)
    species_rows(canvas, 38, 254, 196, 66, selected=-1, running=0, done_rows={3})
    faint(canvas, "slot_sample", 11, 153, "")
    faint(canvas, "slot_leftover", 286, 153, "")
    helix(canvas, 36, 0.3, True)
    return canvas


def make_context(trial, out_path):
    """Approved mock-up state (trial reconstruction, left) beside the sprites on the real art.

    Rows: no drive, sequencing, done, isolated while sequencing (Locked), isolated, slot pop-up,
    narrow list, narrow card; then the
    sequencing state at standard, medium and high contrast; then GUI scales 1, 2 and 3.
    """
    trial = Path(trial)
    seq = Image.open(trial / "compare-sequence-tab.png").convert("RGBA")
    narrow = Image.open(trial / "compare-sequencer-narrow.png").convert("RGBA")
    display = Image.open(trial / "compare-sequencer-display-states.png").convert("RGBA")

    def mock(image, index):
        y = (48, 263, 478, 693, 908, 1123, 1338)[index]
        return image.crop((8, y, 359, y + 199))

    pairs = [(mock(seq, 0), state_no_drive()), (mock(seq, 2), state_sequencing()),
             (mock(seq, 3), state_done()), (mock(seq, 4), state_isolated_running()),
             (mock(seq, 5), state_isolated()),
             (mock(seq, 6), state_popup()), (mock(narrow, 0), state_narrow_list()),
             (mock(narrow, 1), state_narrow())]
    scale, pad = 2, 10
    background = (18, 24, 32, 255)

    def flat(image):
        out = Image.new("RGBA", image.size, background)
        out.alpha_composite(image)
        return out

    contrast_row = [mock(display, 1)] + [state_sequencing(level) for level in ("", "_medium", "_high")]
    scales_row = state_sequencing()
    width = max(pad + 2 * (351 * scale + pad), pad + 4 * (351 + pad), 351 * 6 + 4 * pad)
    height = pad + len(pairs) * (199 * scale + pad) + (199 + pad) + (199 * 3 + pad)
    sheet = Image.new("RGBA", (width, height), background)
    y = pad
    for left, right in pairs:
        sheet.alpha_composite(left.resize((351 * scale, 199 * scale), Image.NEAREST), (pad, y))
        sheet.alpha_composite(flat(right).resize((right.width * scale, 199 * scale), Image.NEAREST),
                              (2 * pad + 351 * scale, y))
        y += 199 * scale + pad
    x = pad
    for image in contrast_row:
        sheet.alpha_composite(flat(image), (x, y))
        x += 351 + pad
    y += 199 + pad
    x = pad
    for gui_scale in (1, 2, 3):
        sheet.alpha_composite(flat(scales_row).resize((351 * gui_scale, 199 * gui_scale), Image.NEAREST),
                              (x, y))
        x += 351 * gui_scale + pad
    sheet.save(out_path)
    print("wrote", out_path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--trial", help="the job K trial folder; copies TRIAL_COPIES from it")
    parser.add_argument("--context", help="write the 11.7 context sheet here (needs --trial)")
    parser.add_argument("--synthesis", action="store_true",
                        help="write only the art of the Synthesis tab (F1.6)")
    args = parser.parse_args()
    if args.synthesis:
        if args.trial or args.context:
            sys.exit("--synthesis goes with no other option")
        write_synthesis()
        return
    if args.trial:
        copy_trial(args.trial)
    for name, image in build_sprites().items():
        write_png(name, image)
    for name, image in message_frame_variants().items():
        write_png(name, image)
    write_meta()
    if args.context:
        if not args.trial:
            sys.exit("--context needs --trial for the mock-up states")
        make_context(args.trial, args.context)


if __name__ == "__main__":
    main()
