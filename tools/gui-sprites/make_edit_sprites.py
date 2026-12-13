"""Draws the Sequencer Edit-tab sprites of F1.5 Task 13 (agent-made art, D310, D811) on the pixel grid.

Usage, from the repo root (needs Pillow):
    python tools/gui-sprites/make_edit_sprites.py [--context <out.png>] [--sheet <out.png>]

The design is the approved looks. Every colour is a value of their palette, every size and offset a
value of their drawing calls; the line comment of each sprite names the call:
  - docs/mockups/2026-10-30-sequencer-m3e-mockup.html (drawEB, drawEA and the helpers donor(),
    slider(), effects(), risk(), esub(), swatch(); palette P, gradients GR, icons IC);
  - build/concept/f1.5/c2-b-backlog.png (D582: the picked gene bar red, #E04848, with a white
    outline; the bar under the mouse with a white outline);
  - build/concept/f1.5/c5-b-popout.png (D583: the 82 px wheel, the 3 x 82 brightness strip; hue
    angle as drawn there: red to the right, yellow above it, counter-clockwise);
  - docs/mockups/2026-12-10-sequencer-phenotype-colour.png on m1/fossil-to-egg (D811: grip, tick
    box, variant dot, lifted row, Inspect button and frame; its drawing calls are grip(), tick(),
    L2() and H_zoom()/H_full() of the D811 mock-up script).
As in make_sequencer_sprites.py, a mock-up path that cuts a corner by k px keeps the half-covered
pixels on the grid, so the cut is k - 1 px, and a 1.5 px rounding of a 3 px bar is a square bar.

Sprites in P.bd, P.off or P.panel get _medium and _high files in the colours of the mock-up's CT
levels (D313), as the F1.4 set does. Sprites that the mock-up draws in several state colours are
white masks that the screen tints (the F1.4 rule): the share and mix fills, the swatch band, the gene
bar, the group strip, the handle, the centre mark and fill, the close icon, the grip, the off tick
box and the variant dot. The add row is two white masks, row_add (the cut-corner fill) and
row_add_edge (its edge), so the screen draws drawEB's three layers: the fill tinted P.dark at 0.88,
the fill tinted the state colour at 0.2, then the edge tinted the state colour.

Task 20 adds colour_frame (picture C5 B: the 1 px P.bd frame round the wheel's backdrop and the
brightness strip, "Edit tab: layer controls"); the window's other parts reuse the Task 13 sprites.

Copied, not drawn (D811, judged on m1/fossil-to-egg 3ad66f4e): colour_wheel_blip(_highlighted) and
brightness_marker(_highlighted). The script reads them from git (COPIED).

Guesses (no approved look gives the value), each named in the Task 13 report:
  - censor_static: 16 px frames, about 30 % of pixels lit in white, P.dim and P.bd;
  - tick_box_off: the D811 script's outline (chs) in white, so the screen tints it P.dim or P.bd.

With --context it writes the style guide 11.7 check: the sprites placed on the real screen textures
at the mock-up positions beside the approved mock-up states (trial K's reconstructions), at GUI
scales 1, 2 and 3. With --sheet it runs tools/art-check/sprite_sheet.py on every sprite beside a crop
of its place in an approved look.
"""
import argparse
import colorsys
import io
import json
import math
import random
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageFilter

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_sequencer_sprites import (  # noqa: E402
    BORDER, CLEAR, CONTRAST, DARK, HI, ISO, ISO_GRADIENT, OFF, TAB_SELECTED, TEXTURES, WARN, WHITE,
    alpha_of, bitmap, hex_colour, iso_gradient, lerp, solid)
from make_widget_sprites import cut_mask, paint, ring  # noqa: E402

REPO = Path(__file__).resolve().parents[2]
OUT = TEXTURES / "gui/sprites/sequencer/edit"
EDIT_PAGE = TEXTURES / "gui/edit_page.png"
EDIT_PAGE_PLAIN = TEXTURES / "gui/edit_page_plain.png"

# More of the mock-up palette P.
TAB_HI = hex_colour("#5398AC")        # P.tabHi, the light top edge of a raised panel
DIM = hex_colour("#8FB3D1")           # P.dim
BLACK = (0, 0, 0, 255)
NAVY_INK = hex_colour("#0F2234")      # the D811 tick's ink
PICKED_RED = hex_colour("#E04848")    # picture C2 B (D582)
SHADOW = (0, 0, 0, alpha_of(0.45))    # the picker's and the lifted row's shadow
LOCKED_ROW = (15, 34, 52, alpha_of(0.45))   # drawEB's locked row
HIGHLIGHT = (176, 124, 255, alpha_of(0.3))  # effects(): the picked gene's row
INSPECT = (11, 26, 40, alpha_of(0.96))      # H_full(): the Inspect frame
RISK = (hex_colour("#6EE36E"), hex_colour("#F0B43C"), hex_colour("#E05050"))  # GR.risk

# The edit_page.png trapezoid (art list row: x 14 to 82; y 8 to 17).
TRAPEZOID = (14, 8, 83, 18)

COPIED = {
    "colour_wheel_blip": "3ad66f4e",
    "colour_wheel_blip_highlighted": "3ad66f4e",
    "brightness_marker": "3ad66f4e",
    "brightness_marker_highlighted": "3ad66f4e",
}

PLUS = "..#..|..#..|#####|..#..|..#.."      # IC.plus
CLOSE = "#...#|.#.#.|..#..|.#.#.|#...#"     # IC.close
GRIP = "#.#|...|#.#|...|#.#"                # grip(): 3 x 3 dots, 2 px apart
INSPECT_ICON = "###..###|#......#|#......#|........|#......#|#......#|###..###"  # H_zoom() corners

# Nine-slice borders. stretch_inner: the middle stretches instead of repeating a tile under 16 px.
NINE_SLICES = {
    "view_trapezoid": {"left": 10, "top": 0, "right": 10, "bottom": 0},
    "row_add": 4,
    "row_add_edge": 4,
    "share_track": 1,
    "share_fill": 1,
    "mix_part": 1,
    "panel_raised": 3,
    "panel_shadow": 3,
    "effect_highlight": 2,
    "chip_button": 2,
    "value_box": 1,
    "value_box_dragging": 1,
    "centre_track": {"left": 3, "top": 1, "right": 3, "bottom": 1},
    "row_lift_shadow": 2,
    "inspect_frame": 1,
    "colour_frame": 1,
}
CONTRAST_SLICES = ("share_track", "panel_raised", "chip_button", "value_box", "centre_track",
                   "inspect_frame", "colour_frame")


def cut_box(width, height, cut, fill, edge=None):
    """A box with 45 degree cut corners, a fill and an optional 1 px edge."""
    mask = cut_mask(width, height, cut, cut, cut, cut)
    layers = [(mask, fill)]
    if edge is not None:
        layers.append((ring(mask), edge))
    return paint(width, height, layers)


def gradient(width, height, stops):
    """gf(): three colour stops across the width, sampled at the pixel centres."""
    image = Image.new("RGBA", (width, height), CLEAR)
    first, middle, last = stops
    for x in range(width):
        t = (x + 0.5) / width
        colour = lerp(first, middle, t * 2) if t < 0.5 else lerp(middle, last, t * 2 - 1)
        for y in range(height):
            image.putpixel((x, y), colour)
    return image


def view_trapezoid():
    """The Basic and Advanced trapezoid: a crop of edit_page.png."""
    return Image.open(EDIT_PAGE).convert("RGBA").crop(TRAPEZOID)


def edit_page_plain():
    """edit_page.png with the trapezoid's box painted in the pixel left of the box on its row."""
    page = Image.open(EDIT_PAGE).convert("RGBA")
    x0, y0, x1, y1 = TRAPEZOID
    for y in range(y0, y1):
        beside = page.getpixel((x0 - 1, y))
        for x in range(x0, x1):
            page.putpixel((x, y), beside)
    return page


def row_add():
    """drawEB: cham(10,86,88,16,4,P.dark) and A(.2) cham(.., bc): the cut-corner shape in white."""
    return cut_box(16, 16, 3, WHITE)


def row_add_edge():
    """drawEB: chs(10,86,88,16,4,bc): the edge of row_add in white, tinted with bc."""
    return paint(16, 16, [(ring(cut_mask(16, 16, 3, 3, 3, 3)), WHITE)])


def centre_track(colour):
    """drawEA: rf(X+5,73,100,4,2,P.off) with its P.hi end dots at +1 and at w - 3."""
    image = cut_box(16, 4, 1, colour)
    for x in (1, 2, 13, 14):
        for y in (1, 2):
            image.putpixel((x, y), HI)
    return image


def risk_fill():
    """risk(): gf(161,189,28*v/30,3,1.5,'risk'): the full 28 px strip, green to amber to red."""
    return gradient(28, 3, RISK)


def outline_ring(colour):
    """rp(x-.5,y-.5,19,4,2) stroked: the 20 x 5 outline around an 18 x 3 bar, corners cut 1."""
    return paint(20, 5, [(ring(cut_mask(20, 5, 1, 1, 1, 1)), colour)])


def gene_bar_selected():
    """D582: the picked bar red (#E04848, picture C2 B) inside the white outline."""
    image = outline_ring(WHITE)
    for x in range(1, 19):
        for y in range(1, 4):
            image.putpixel((x, y), PICKED_RED)
    return image


def gene_bar_open():
    """glow(P.iso,3); gf(x,y,18,3,1.5,'_iso'): the purple bar on its soft glow, 2 px of room.

    The shape cue (D354, the lead's pick C of gene-bar-open-options.png, 2026-12-11): the full
    18 px bar with a 1 px notch cut in the middle of each end, so the open bar differs from a
    locked bar in grey too. The notch pixels stay clear of the glow.
    """
    pad = 2
    bar = iso_gradient(18, 3)
    shape = {(x, y) for x in range(18) for y in range(3)} - {(0, 1), (17, 1)}
    mask = Image.new("L", (22, 7), 0)
    for x, y in shape:
        mask.putpixel((x + pad, y + pad), 255)
    glow = mask.filter(ImageFilter.GaussianBlur(1.5))
    image = Image.new("RGBA", (22, 7), CLEAR)
    for y in range(7):
        for x in range(22):
            inside_bar_box = pad <= y < pad + 3 and pad <= x < pad + 18
            if (x - pad, y - pad) in shape:
                image.putpixel((x, y), bar.getpixel((x - pad, y - pad)))
            elif not inside_bar_box:
                image.putpixel((x, y), ISO[:3] + (glow.getpixel((x, y)),))
    return image


def edit_pip(colour):
    """drawEA: rp(x+.5,29.5,5,4,1) stroked in P.bd: a 6 x 5 outline."""
    return paint(6, 5, [(ring(cut_mask(6, 5)), colour)])


def colour_wheel(colour_of):
    """The 82 px disc; colour_of(hue, saturation) gives each pixel, at full brightness."""
    size = 82
    radius = size / 2
    image = Image.new("RGBA", (size, size), CLEAR)
    for y in range(size):
        for x in range(size):
            dx = x + 0.5 - radius
            dy = y + 0.5 - radius
            distance = math.hypot(dx, dy)
            if distance <= radius:
                hue = (math.atan2(-dy, dx) / (2 * math.pi)) % 1.0
                image.putpixel((x, y), colour_of(hue, min(1.0, distance / radius)))
    return image


def wheel_colour(hue, saturation):
    r, g, b = colorsys.hsv_to_rgb(hue, saturation, 1.0)
    return (int(round(r * 255)), int(round(g * 255)), int(round(b * 255)), 255)


def brightness_strip():
    """The 3 x 82 strip of picture C5 B in white to black; the screen tints it the wheel colour."""
    image = Image.new("RGBA", (3, 82), CLEAR)
    for y in range(82):
        value = int(round(255 * (1 - (y + 0.5) / 82)))
        for x in range(3):
            image.putpixel((x, y), (value, value, value, 255))
    return image


def censor_static():
    """Four 16 px noise frames in one strip (a guess: no look sets the size or the density)."""
    size, frames = 16, 4
    inks = [WHITE] * 5 + [DIM] * 3 + [BORDER] * 2
    rng = random.Random(1305)
    image = Image.new("RGBA", (size * frames, size), CLEAR)
    for frame in range(frames):
        for y in range(size):
            for x in range(size):
                if rng.random() < 0.3:
                    image.putpixel((frame * size + x, y), rng.choice(inks))
    return image


def tick_box_on():
    """tick(): cham(x,y,6,6,1.5,P.hi) and its four #0F2234 tick pixels."""
    image = cut_box(6, 6, 1, HI)
    for pixel in ((1, 3), (2, 4), (3, 3), (4, 2)):
        image.putpixel(pixel, NAVY_INK)
    return image


def inspect_frame(level):
    """H_full(): fr(9,22,..,'rgba(11,26,40,0.96)') inside bx(8,21,..,P.bd)."""
    return cut_box(16, 16, 0, INSPECT, CONTRAST[level]["bd"])


def contrast_sprites():
    """The sprites in P.bd, P.off or P.panel, at each contrast level (D313)."""
    sprites = {}
    for level, colours in CONTRAST.items():
        bd, off = colours["bd"], colours["off"]
        sprites["share_track" + level] = cut_box(16, 4, 1, off)
        sprites["effect_track" + level] = solid(16, 2, off)
        sprites["risk_track" + level] = solid(16, 3, off)
        sprites["centre_track" + level] = centre_track(off)
        sprites["edit_pip" + level] = edit_pip(bd)
        sprites["chip_button" + level] = cut_box(16, 11, 1, DARK, bd)
        sprites["value_box" + level] = cut_box(16, 13, 0, DARK, bd)
        sprites["panel_raised" + level] = panel_raised(bd)
        sprites["inspect_frame" + level] = inspect_frame(level)
        sprites["colour_frame" + level] = colour_frame(bd)
    return sprites


def colour_frame(edge):
    """Task 20, picture C5 B: the 1 px P.bd frame round the wheel's backdrop and the brightness
    strip, clear inside."""
    return cut_box(16, 16, 0, CLEAR, edge)


def panel_raised(edge):
    """cham(X,24,109,100,3,'#1F4568'), chs(.., P.bd), fr(X+3,24,103,1,P.tabHi)."""
    image = cut_box(16, 16, 2, TAB_SELECTED, edge)
    for x in range(3, 13):
        image.putpixel((x, 0), TAB_HI)
    return image


def build_sprites():
    """Every sprite that this script draws, by name."""
    sprites = {
        "view_trapezoid": view_trapezoid(),
        "row_add": row_add(),
        "row_add_edge": row_add_edge(),
        "value_box_dragging": cut_box(16, 13, 0, DARK, HI),
        "icon_plus": bitmap(PLUS, WARN),
        "row_locked": solid(16, 24, LOCKED_ROW),
        "share_fill": cut_box(16, 4, 1, WHITE),
        "share_handle": solid(2, 10, WHITE),
        "share_end_dot": solid(2, 2, HI),
        "swatch_band": solid(6, 2, WHITE),
        "mix_part": cut_box(16, 5, 1, WHITE),
        "panel_shadow": cut_box(16, 16, 2, SHADOW),
        "icon_close": bitmap(CLOSE, WHITE),
        "effect_fill": solid(16, 2, WHITE),
        "effect_highlight": cut_box(16, 13, 1, HIGHLIGHT),
        "risk_fill": risk_fill(),
        "gene_bar": solid(18, 3, WHITE),
        "gene_bar_open": gene_bar_open(),
        "gene_bar_selected": gene_bar_selected(),
        "gene_bar_hover": outline_ring(WHITE),
        "group_strip": solid(1, 21, WHITE),
        "edit_pip_filled": iso_gradient(6, 5),
        "centre_mark": solid(1, 8, WHITE),
        "centre_fill": solid(16, 4, WHITE),
        "colour_wheel": colour_wheel(wheel_colour),
        "colour_wheel_shade": colour_wheel(lambda hue, saturation: BLACK),
        "brightness_strip": brightness_strip(),
        "censor_static": censor_static(),
        "row_grip": bitmap(GRIP, WHITE),
        "tick_box_on": tick_box_on(),
        "tick_box_off": paint(6, 6, [(ring(cut_mask(6, 6, 1, 1, 1, 1)), WHITE)]),
        "row_lift_shadow": cut_box(16, 10, 1, SHADOW),
        "variant_dot": solid(4, 4, WHITE),
        "icon_inspect": bitmap(INSPECT_ICON, HI),
    }
    sprites.update(contrast_sprites())
    return sprites


def asset_path(path):
    """The resolved path of a mod asset that this script may write: a file directly in the edit
    sprite folder, or edit_page_plain.png. Anything else stops the script."""
    resolved = Path(path).resolve()
    if resolved.parent != OUT.resolve() and resolved != EDIT_PAGE_PLAIN.resolve():
        sys.exit("Refusing to write outside %s: %s" % (OUT, resolved))
    return resolved


def review_path(path):
    """The resolved path of a review picture: only under build/concept/f1.5/."""
    resolved = Path(path).resolve()
    if REVIEW_ROOT.resolve() not in resolved.parents:
        sys.exit("Review pictures go under %s, not %s" % (REVIEW_ROOT, resolved))
    resolved.parent.mkdir(parents=True, exist_ok=True)
    return resolved


def write_png(path, image):
    path = asset_path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)
    print("wrote", path.relative_to(REPO))


def copy_from_git():
    for name, commit in COPIED.items():
        source = "%s:common/src/main/resources/assets/projectnublar/textures/gui/sprites/sequencer/edit/%s.png" % (
            commit, name)
        data = subprocess.run(["git", "show", source], cwd=REPO, check=True, capture_output=True).stdout
        target = asset_path(OUT / (name + ".png"))
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
        print("copied", source, "->", target.relative_to(REPO))


def nine_slice_names():
    names = {}
    for name, border in NINE_SLICES.items():
        names[name] = border
        if name in CONTRAST_SLICES:
            names[name + "_medium"] = border
            names[name + "_high"] = border
    return names


def write_meta():
    for name, border in nine_slice_names().items():
        path = OUT / (name + ".png")
        with Image.open(path) as image:
            width, height = image.size
        scaling = {"type": "nine_slice", "width": width, "height": height, "border": border,
                   "stretch_inner": True}
        meta = asset_path(path.with_name(path.name + ".mcmeta"))
        meta.write_text(json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n", newline="\n")
        print("wrote", meta.relative_to(REPO))


# ---- checks: the context sheet (style guide 11.7) and the judge sheet ----

SEQ_SPRITES = TEXTURES / "gui/sprites/sequencer"
TRIAL_K = REPO / "build/art/f1.5-gui/trial-k"
CONCEPT = REPO / "build/concept/f1.5"
REVIEW_ROOT = CONCEPT
# Pinned: the commit on m1/fossil-to-egg that added the D811 mock-up (never a moving branch).
PHENOTYPE_LOOK = "74b7b04f33f5dac7fbb4308918689f08d625493f:docs/mockups/2026-12-10-sequencer-phenotype-colour.png"
PHENOTYPE_PANELS = ((20, 122), (882, 122), (20, 680), (882, 680), (20, 1238))   # 842 x 478 each
CAT = [hex_colour(c) for c in ("#5FA8F3", "#4FD1C5", "#F0B43C", "#FF8FB8", "#8BE36E")]
GR = {"T. rex": ("#7FE6F7", "#3FA6E0", "#2E6FD0"), "Turtle": ("#4E9E40", "#8FA84A", "#C9BC86"),
      "Wolf": ("#EDEDED", "#B8B0A4", "#7E6E5A"), "Pig": ("#FBC6CA", "#F2A0A6", "#D9707C")}
OK = hex_colour("#6EE36E")
BOX = (25, 59, 89, alpha_of(0.85))   # P.box, the preview box (drawn by code in the mock-up)
LIFTED = (25, 59, 89, alpha_of(0.97))   # L2(): the lifted row's body


def load(name, folder=OUT):
    return Image.open(folder / (name + ".png")).convert("RGBA")


def stretch(name, width, height, folder=OUT):
    """The sprite at a size the way the game draws it: a nine-slice keeps its borders."""
    image = load(name, folder)
    meta = folder / (name + ".png.mcmeta")
    if not meta.exists():
        return image.resize((width, height), Image.NEAREST)
    border = json.loads(meta.read_text())["gui"]["scaling"]["border"]
    if isinstance(border, int):
        border = {"left": border, "top": border, "right": border, "bottom": border}
    sw, sh = image.size
    left, top, right, bottom = border["left"], border["top"], border["right"], border["bottom"]
    xs = [(0, left, 0, left), (left, sw - right, left, width - right),
          (sw - right, sw, width - right, width)]
    ys = [(0, top, 0, top), (top, sh - bottom, top, height - bottom),
          (sh - bottom, sh, height - bottom, height)]
    out = Image.new("RGBA", (width, height), CLEAR)
    for sx0, sx1, dx0, dx1 in xs:
        for sy0, sy1, dy0, dy1 in ys:
            if dx1 > dx0 and dy1 > dy0 and sx1 > sx0 and sy1 > sy0:
                piece = image.crop((sx0, sy0, sx1, sy1)).resize((dx1 - dx0, dy1 - dy0), Image.NEAREST)
                out.alpha_composite(piece, (dx0, dy0))
    return out


def tint(image, colour, alpha=1.0):
    """The game's sprite tint: each channel times the colour, alpha times the colour's alpha."""
    out = image.copy()
    out.putdata([(r * colour[0] // 255, g * colour[1] // 255, b * colour[2] // 255,
                  int(round(a * colour[3] / 255 * alpha))) for r, g, b, a in image.getdata()])
    return out


def put(canvas, image, x, y):
    canvas.alpha_composite(image, (int(x), int(y)))


def fill(canvas, box, colour):
    put(canvas, solid(box[2], box[3], colour), box[0], box[1])


def edit_screen():
    """bg() and page('edit') on the real textures: the frame, its rings and logo, the plain page."""
    gui = TEXTURES / "gui"
    sequencer = Image.open(gui / "sequencer.png").convert("RGBA")
    centre = Image.open(gui / "center_pieces.png").convert("RGBA")
    canvas = sequencer.crop((0, 0, 351, 199))
    for i in range(5):
        piece = centre.crop(((i % 3) * 175, (i // 3) * 175, (i % 3) * 175 + 175, (i // 3) * 175 + 175))
        put(canvas, piece, 88, 12)
    put(canvas, centre.crop((350, 175, 413, 238)), 144, 68)
    put(canvas, sequencer.crop((0, 199, 351, 398)), 0, 0)
    put(canvas, Image.open(EDIT_PAGE_PLAIN).convert("RGBA"), 0, 0)
    return canvas


def view_switch(canvas, basic):
    """esub(): the trapezoid under the chosen label, tw(label) + 24 wide, clipped at x 4."""
    x, width = (-2, 49) if basic else (27, 71)
    trapezoid = stretch("view_trapezoid", width, 10)
    put(canvas, trapezoid.crop((max(0, 4 - x), 0, width, 10)), max(x, 4), 8)


def swatch(canvas, x, y, animal, alpha=1.0):
    for k, colour in enumerate(GR[animal]):
        put(canvas, tint(load("swatch_band"), hex_colour(colour), alpha), x, y + 2 * k)


def three_slices(canvas, name, x, y, width, height, animal):
    """A white strip in the animal's three colours, in three slices of the drawn width."""
    strip = stretch(name, width, height)
    cuts = [0, width // 3, 2 * width // 3, width]
    for k, colour in enumerate(GR[animal]):
        piece = tint(strip.crop((cuts[k], 0, cuts[k + 1], height)), hex_colour(colour))
        put(canvas, piece, x + cuts[k], y)


def share_slider(canvas, x, y, width, value, animal, level=""):
    """slider(): fill, 1 px gap, 2 x 10 handle, 1 px gap, track, end dot."""
    handle = max(x + 2, min(x + width - 2, int(round(x + width * value / 100))))
    three_slices(canvas, "share_fill", x, y, handle - x - 2, 4, animal)
    put(canvas, stretch("share_track" + level, x + width - handle - 2, 4), handle + 2, y)
    put(canvas, load("share_end_dot"), x + width - 3, y + 1)
    put(canvas, load("share_handle"), handle - 1, y - 3)


def effects_panel(canvas, rows, highlight=None, level=""):
    put(canvas, stretch("list_panel" + level, 236, 43, SEQ_SPRITES), 105, 135)
    for i, (value, parts) in enumerate(rows):
        x, y = 111 + (i // 3) * 118, 138 + (i % 3) * 13
        if i == highlight:
            put(canvas, stretch("effect_highlight", 112, 13), x - 3, y - 2)
        put(canvas, stretch("effect_track" + level, 106, 2), x, y + 9)
        x0 = x
        for colour, share in parts:
            width = int(round(106 * abs(share) / 70))
            put(canvas, tint(stretch("effect_fill", width, 2), colour), x0, y + 9)
            x0 += width + 1


def risk_strip(canvas, risk, level=""):
    put(canvas, stretch("risk_track" + level, 28, 3), 161, 189)
    put(canvas, load("risk_fill").crop((0, 0, int(round(28 * risk / 30)), 3)), 161, 189)
    put(canvas, stretch("risk_track" + level, 10, 3), 292, 189)
    put(canvas, tint(stretch("effect_fill", 2, 3), OK), 292, 189)


def preview_box(canvas, width=236):
    fill(canvas, (106, 25, width - 2, 99), BOX)
    for box in ((105, 24, width, 1), (105, 124, width, 1), (105, 24, 1, 101), (104 + width, 24, 1, 101)):
        fill(canvas, box, BORDER)


EFFECTS = [(50, [(hex_colour("#8FA84A"), 50)]), (50, [(hex_colour("#8FA84A"), 50)]),
           (20, [(hex_colour("#8FA84A"), 20)]), (-20, [(hex_colour("#8FA84A"), 20)]),
           (-10, [(hex_colour("#8FA84A"), 10)])]


def state_basic(level="", picker=False):
    """drawEB before the pick: two donor rows, the add row, the locked row, the mix, effects, risk."""
    canvas = edit_screen()
    view_switch(canvas, basic=True)
    for y, animal, value in ((32, "T. rex", 70), (60, "Turtle", 20)):
        swatch(canvas, 12, y + 1, animal)
        share_slider(canvas, 12, y + 12, 86, value, animal, level)
    state = HI if picker else WARN
    fill_shape = stretch("row_add", 88, 16)
    put(canvas, tint(fill_shape, DARK), 10, 86)
    put(canvas, tint(fill_shape, state, 0.2), 10, 86)
    put(canvas, tint(stretch("row_add_edge", 88, 16), state), 10, 86)
    if not picker:
        put(canvas, load("icon_plus"), 20, 91)
    put(canvas, stretch("row_locked", 88, 24), 10, 112)
    put(canvas, tint(load("icon_lock", SEQ_SPRITES), DIM, 0.7), 14, 116)
    x0 = 12
    for animal, share in (("T. rex", 70), ("Turtle", 20)):
        width = int(round(87 * share / 90))
        three_slices(canvas, "mix_part", x0, 153, width - 1, 5, animal)
        x0 += width
    preview_box(canvas)
    if picker:
        put(canvas, stretch("panel_shadow", 109, 100), 230, 27)
        put(canvas, stretch("panel_raised" + level, 109, 100), 232, 24)
        put(canvas, tint(load("icon_close"), DIM), 330, 29)
    effects_panel(canvas, EFFECTS, level=level)
    risk_strip(canvas, 12, level)
    return canvas


def gene_grid(canvas, picked, hovered):
    for i in range(80):
        x, row = 12 + (i % 4) * 21, i // 4
        y = 40 + row * 6
        if i in (5, 14, 22, 37, 51):
            put(canvas, load("gene_bar_open"), x - 2, y - 2)
        else:
            put(canvas, tint(load("gene_bar"), CAT[row // 4], 0.32), x, y)
        if i == picked:
            put(canvas, load("gene_bar_selected"), x - 1, y - 1)
        elif i == hovered:
            put(canvas, load("gene_bar_hover"), x - 1, y - 1)
    for k in range(5):
        put(canvas, tint(load("group_strip"), CAT[k]), 9, 40 + k * 24)


def gene_control(canvas, level=""):
    """drawEA with Immunity picked, +18 %: the raised panel, chips, value box and centred slider."""
    x = 232
    put(canvas, stretch("panel_shadow", 109, 70), x - 2, 27)
    put(canvas, stretch("panel_raised" + level, 109, 70), x, 24)
    put(canvas, load("edit_pip_filled"), x + 50, 29)
    put(canvas, load("edit_pip" + level), x + 57, 29)
    put(canvas, tint(load("icon_close"), DIM), x + 98, 29)
    for chip_x, width, animal in ((x + 31, 26, "Pig"), (x + 59, 37, "Turtle")):
        put(canvas, stretch("chip_button" + level, width, 11), chip_x, 39)
        swatch(canvas, chip_x + 2, 41, animal)
    put(canvas, stretch("value_box" + level, 34, 13), x + 5, 54)
    put(canvas, stretch("centre_track" + level, 100, 4), x + 5, 73)
    middle = x + 55
    knob = middle + int(round(18 / 22 * 50))
    put(canvas, tint(load("centre_mark"), DIM), middle, 71)
    put(canvas, tint(stretch("centre_fill", knob - middle - 2, 4), OK), middle + 1, 73)
    put(canvas, load("share_handle"), knob - 1, 70)
    put(canvas, stretch("chip_button" + level, 55, 11), 283, 110)


def state_advanced(level=""):
    canvas = edit_screen()
    view_switch(canvas, basic=False)
    gene_grid(canvas, picked=14, hovered=22)
    put(canvas, solid(5, 5, ISO), 12, 166)
    preview_box(canvas)
    gene_control(canvas, level)
    effects_panel(canvas, EFFECTS, highlight=0, level=level)
    risk_strip(canvas, 14, level)
    return canvas


def phenotype_rows(canvas, drag, off=None):
    """L2() of the D811 mock-up: Variant, Base, Belly, three pattern rows; Back lifted when dragged.

    off names a pattern row drawn with its tick box off (no look draws that state).
    """
    nublar, sorna = hex_colour("#C9A27E"), hex_colour("#8FAE5E")
    put(canvas, tint(load("variant_dot"), nublar), 12, 43)
    put(canvas, tint(load("variant_dot"), nublar), 12, 63)
    y = 71
    order = ("Belly", "Stripes", "Red", "Back") if drag else ("Belly", "Back", "Stripes", "Red")
    for name in order:
        if drag and name == "Back":
            y += 10
            continue
        put(canvas, tint(load("row_grip"), DIM), 10, y + 2)
        if name == "Belly":
            put(canvas, tint(load("variant_dot"), nublar), 14, y + 2)
        elif name == off:
            put(canvas, tint(load("tick_box_off"), DIM), 14, y + 1)
        else:
            put(canvas, load("tick_box_on"), 14, y + 1)
        y += 10
    if drag:
        mark = y - 1
        fill(canvas, (10, mark, 90, 1), HI)
        fill(canvas, (9, mark - 1, 3, 3), HI)
        lifted = mark - 6
        put(canvas, stretch("row_lift_shadow", 90, 10), 14, lifted + 2)
        put(canvas, cut_box(90, 10, 1, LIFTED, BORDER), 12, lifted)
        put(canvas, load("row_grip"), 14, lifted + 2)
        put(canvas, load("tick_box_on"), 18, lifted + 1)
        y += 10
    for _ in range(4):
        y += 10
        put(canvas, tint(load("variant_dot"), sorna), 12, y + 2)


def state_phenotype(drag=False, zoom=False):
    canvas = edit_screen()
    view_switch(canvas, basic=False)
    phenotype_rows(canvas, drag, off=None if drag else "Back")
    preview_box(canvas)
    if zoom:
        put(canvas, tint(stretch("chip_frame", 40, 11, SEQ_SPRITES), DARK), 298, 27)
        put(canvas, stretch("chip_button", 12, 11), 326, 111)
        put(canvas, load("icon_inspect"), 328, 113)
    effects_panel(canvas, EFFECTS)
    risk_strip(canvas, 13)
    return canvas


def state_inspect():
    canvas = edit_screen()
    view_switch(canvas, basic=False)
    put(canvas, stretch("inspect_frame", 335, 160), 8, 21)
    static = load("censor_static").crop((0, 0, 16, 16))
    for ty in range(40, 150, 16):
        for tx in range(30, 300, 16):
            put(canvas, tint(static, WHITE, 0.5), tx, ty)
    risk_strip(canvas, 13)
    return canvas


def state_colour():
    """Picture C5 B's wheel corner: the 82 px wheel at brightness 0.43, the strip and the marks."""
    canvas = edit_screen()
    view_switch(canvas, basic=False)
    preview_box(canvas)
    put(canvas, load("colour_wheel"), 9, 40)
    put(canvas, tint(load("colour_wheel_shade"), WHITE, 1 - 0.43), 9, 40)
    put(canvas, tint(load("brightness_strip"), hex_colour("#ECFC89")), 97, 40)
    put(canvas, load("colour_wheel_blip"), 55 - 3, 62 - 3)
    put(canvas, load("brightness_marker"), 97 - 4, 86 - 2)
    return canvas


def phenotype_look(index):
    """One picture of the D811 mock-up, cut from the sheet and brought to 351 x 199 GUI px."""
    data = subprocess.run(["git", "show", PHENOTYPE_LOOK], cwd=REPO, check=True,
                          capture_output=True).stdout
    sheet = Image.open(io.BytesIO(data)).convert("RGBA")
    x, y = PHENOTYPE_PANELS[index]
    return sheet.crop((x, y, x + 842, y + 478)).resize((351, 199), Image.LANCZOS)


def trial_k(name, index):
    image = Image.open(TRIAL_K / (name + ".png")).convert("RGBA")
    y = 48 + 215 * index
    return image.crop((8, y, 359, y + 199))


def gui_scaled(name):
    return Image.open(CONCEPT / name).convert("RGBA").resize((351, 199), Image.NEAREST)


def looks():
    """The approved looks at 351 x 199 GUI px, by short name."""
    return {
        "basic": trial_k("compare-edit-basic", 0),
        "pick": trial_k("compare-edit-basic", 1),
        "adv": trial_k("compare-edit-advanced", 5),
        "c2b": gui_scaled("c2-b-backlog.png"),
        "c5b": gui_scaled("c5-b-popout.png"),
        "ph1": phenotype_look(0),
        "ph2": phenotype_look(1),
        "ph4": phenotype_look(3),
        "ph5": phenotype_look(4),
        "page": Image.open(EDIT_PAGE).convert("RGBA"),
    }


def make_context(out_path):
    """Approved look (left) beside the sprites on the real art (right), at scale 2; then the
    Basic state at standard, medium and high contrast; then GUI scales 1, 2 and 3."""
    look = looks()
    pairs = [(look["basic"], state_basic()), (look["pick"], state_basic(picker=True)),
             (look["adv"], state_advanced()), (look["c5b"], state_colour()),
             (look["ph2"], state_phenotype(drag=True)), (look["ph4"], state_phenotype(zoom=True)),
             (look["ph5"], state_inspect())]
    scale, pad = 2, 10
    background = (18, 24, 32, 255)
    rows = [state_advanced(level) for level in ("", "_medium", "_high")]
    width = pad + 2 * (351 * scale + pad)
    height = pad + len(pairs) * (199 * scale + pad) + (199 + pad) + (199 * 3 + pad)
    sheet = Image.new("RGBA", (max(width, 351 * 6 + 4 * pad), height), background)
    y = pad
    for left, right in pairs:
        sheet.alpha_composite(left.resize((351 * scale, 199 * scale), Image.NEAREST), (pad, y))
        sheet.alpha_composite(right.resize((351 * scale, 199 * scale), Image.NEAREST),
                              (2 * pad + 351 * scale, y))
        y += 199 * scale + pad
    for k, image in enumerate(rows):
        sheet.alpha_composite(image, (pad + k * (351 + pad), y))
    y += 199 + pad
    x = pad
    for gui_scale in (1, 2, 3):
        sheet.alpha_composite(state_basic().resize((351 * gui_scale, 199 * gui_scale), Image.NEAREST),
                              (x, y))
        x += 351 * gui_scale + pad
    sheet.save(review_path(out_path))
    print("wrote", out_path)


# Sprite: (look, crop box in GUI px) of its place in an approved look. No entry: no look draws it.
# A long strip's crop is a piece of it, so that sprite_sheet.py does not enlarge it past use.
REFERENCES = {
    "view_trapezoid": ("page", (14, 8, 83, 18)),
    "row_add": ("basic", (10, 86, 98, 102)),
    "row_add_edge": ("basic", (10, 86, 98, 102)),
    "icon_plus": ("basic", (16, 89, 26, 99)),
    "row_locked": ("basic", (10, 112, 98, 136)),
    "share_track": ("basic", (72, 41, 98, 51)),
    "share_fill": ("basic", (12, 44, 72, 48)),
    "share_handle": ("basic", (70, 41, 76, 51)),
    "share_end_dot": ("basic", (93, 43, 99, 49)),
    "swatch_band": ("basic", (12, 33, 18, 39)),
    "mix_part": ("basic", (10, 151, 40, 160)),
    "panel_raised": ("pick", (230, 24, 341, 127)),
    "panel_shadow": ("pick", (228, 24, 341, 130)),
    "icon_close": ("pick", (328, 27, 337, 36)),
    "effect_track": ("basic", (180, 145, 210, 151)),
    "effect_fill": ("basic", (109, 145, 139, 151)),
    "effect_highlight": ("adv", (106, 134, 225, 151)),
    "risk_track": ("basic", (159, 187, 191, 194)),
    "risk_fill": ("basic", (159, 187, 191, 194)),
    "gene_bar": ("adv", (10, 38, 32, 45)),
    "gene_bar_open": ("adv", (31, 44, 53, 51)),
    "gene_bar_selected": ("c2b", (52, 56, 74, 63)),
    "gene_bar_hover": ("adv", (52, 56, 74, 63)),
    "group_strip": ("adv", (8, 39, 11, 62)),
    "edit_pip": ("adv", (92, 28, 100, 35)),
    "edit_pip_filled": ("adv", (85, 28, 93, 35)),
    "chip_button": ("adv", (280, 109, 340, 123)),
    "value_box": ("adv", (236, 53, 272, 68)),
    "value_box_dragging": ("adv", (236, 53, 272, 68)),
    "centre_track": ("adv", (235, 69, 265, 81)),
    "centre_mark": ("adv", (285, 69, 290, 81)),
    "centre_fill": ("adv", (287, 69, 317, 81)),
    "colour_wheel": ("c5b", (8, 39, 92, 123)),
    "colour_wheel_shade": ("c5b", (8, 39, 92, 123)),
    "colour_wheel_blip": ("c5b", (51, 58, 60, 67)),
    "colour_wheel_blip_highlighted": ("c5b", (51, 58, 60, 67)),
    "brightness_strip": ("c5b", (95, 38, 102, 124)),
    "brightness_marker": ("c5b", (93, 83, 105, 90)),
    "brightness_marker_highlighted": ("c5b", (93, 83, 105, 90)),
    "row_grip": ("ph1", (8, 71, 15, 80)),
    "tick_box_on": ("ph1", (12, 80, 22, 89)),
    "variant_dot": ("ph1", (10, 41, 18, 49)),
    "row_lift_shadow": ("ph2", (8, 90, 108, 110)),
    "icon_inspect": ("ph4", (325, 110, 339, 123)),
    "inspect_frame": ("ph5", (6, 19, 345, 183)),
}


def make_sheet(out_path):
    """tools/art-check/sprite_sheet.py on every sprite, beside the crop of its place in a look."""
    out_path = review_path(out_path)
    look = looks()
    refs = out_path.with_name("task13-refs")
    names = sorted(build_sprites().keys() | COPIED.keys())
    args = []
    for name in names:
        base = name.replace("_medium", "").replace("_high", "")
        if name.endswith(("_medium", "_high")) and base in REFERENCES:
            args.append(str(OUT / (name + ".png")))
            continue
        entry = REFERENCES.get(name)
        if entry is None:
            args.append(str(OUT / (name + ".png")))
            continue
        ref = review_path(refs / (name + ".png"))
        look[entry[0]].crop(entry[1]).save(ref)
        args.append("%s=%s" % (OUT / (name + ".png"), ref))
    args.append("%s=%s" % (EDIT_PAGE_PLAIN, EDIT_PAGE))
    script = REPO / "tools/art-check/sprite_sheet.py"
    with open(review_path(out_path.with_suffix(".json")), "w") as facts:
        subprocess.run([sys.executable, str(script), str(out_path)] + args, check=True,
                       stdout=facts)
    print("wrote", out_path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--context", help="write the 11.7 context sheet here")
    parser.add_argument("--sheet", help="write the sprite_sheet.py judge sheet here")
    args = parser.parse_args()
    copy_from_git()
    for name, image in build_sprites().items():
        write_png(OUT / (name + ".png"), image)
    write_png(EDIT_PAGE_PLAIN, edit_page_plain())
    write_meta()
    if args.context:
        make_context(args.context)
    if args.sheet:
        make_sheet(args.sheet)


if __name__ == "__main__":
    main()
