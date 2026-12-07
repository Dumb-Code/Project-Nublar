"""Make the Sequencer's glow mask, dark texture and dye mask (D474, D483, F1.4 lead decision L5).

Usage, from the repository root:
    python tools/machine-looks/sequencer_looks.py

Inputs:
    common/src/main/resources/assets/projectnublar/textures/block/sequencer.png  (the artist's texture)
    tools/machine-looks/sequencer_lit_map.png                                     (the one map)

Outputs, next to the texture:
    sequencer_glow.png      the powered look: the map's pixels in their real colour, all else
                            transparent
    sequencer_dark.png      the no-power look: the texture darker, the map's pixels off
    sequencer_dye_mask.png  the parts that take a dye: each black pixel of the texture as a light
                            grey that keeps its shading, all else transparent

The map is 128 x 128. An opaque pixel is a light: the monitor face, the control marks on the
computer, the rack indicators, the four indicator cubes, the cyan strip lamp and the tube liquid
(the selection of the 2026-11-30 trial, jobs B and G). White marks a lamp or fluid pixel. Cyan
(0, 255, 255) marks the monitor glass. Painted trim, the PN lettering, the blue casing stripe and
the yellow labels are not in the map (style guide 12).

Every colour of the dark texture is a colour of the texture itself, so no new colour family comes
in, and nothing is redrawn. The two factors below are guesses until the lead checks them in game.

The dye mask takes every opaque pixel that is black: its brightest channel is at most BLACK_LIMIT
(a guess until the lead's check in game), and it is not a light of the map, because a lamp or a
screen is not paint. The game multiplies the mask by the dye colour, as a sheep's white wool, so
the mask is light: the brightest black pixel becomes white, and each other black pixel is as much
darker as it is in the texture. So the dyed part keeps the shading steps of the artist's black
parts, and its range (about 190 to 255) is the range of vanilla's sheep wool (212 to 255).
"""

from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
BLOCK = ROOT / "common/src/main/resources/assets/projectnublar/textures/block"
MAP = Path(__file__).resolve().parent / "sequencer_lit_map.png"

BODY = 0.78     # guess: the housing with no power, times its source colour
LAMP_OFF = 0.28  # guess: an unlit lamp, times the brightest channel of its lit colour
BLACK_LIMIT = 100  # guess: a pixel is black when its brightest channel is at most this
SCREEN = (0, 255, 255)

# The two darkest casing blues snap to one swatch at BODY. The darker one takes the dark slate
# between the rack indicators, so the casing inset keeps its edge (trial job B).
DEEP_BLUE_AT = (21, 52)
INSET_SLATE_AT = (58, 93)


def luma(rgb):
    """Rec. 601 brightness of one colour or of an array of colours."""
    rgb = np.asarray(rgb, dtype=float)
    return rgb[..., 0] * 0.299 + rgb[..., 1] * 0.587 + rgb[..., 2] * 0.114


def nearest(palette, target):
    """The palette colour closest to the target, with colour cast weighed three times.

    The cast term keeps a shadow on blue paint blue and keeps a grey from going warm.
    """
    delta = palette - target
    cast = delta - delta.mean(axis=1, keepdims=True)
    return palette[np.argmin((delta ** 2 + 3 * cast ** 2).sum(axis=1))]


def below(palette, limit):
    """The brightest palette colour that is darker than the limit colour."""
    darker = palette[luma(palette) < luma(limit)]
    if len(darker) == 0:
        raise SystemExit(f"no palette colour is darker than {tuple(limit)}")
    return darker[np.argmax(luma(darker))]


def housing(palette, colour):
    """The housing colour with no power: the darker palette colour nearest colour * BODY.

    Only darker colours compete, so every housing pixel gets darker; the darkest colour of the
    texture stays as it is. The red chip tabs have no darker red, so they take a dark grey,
    as in trial job B.
    """
    darker = palette[luma(palette) < luma(colour)]
    return nearest(darker, colour * BODY) if len(darker) else colour


def unlit(palette, colour, target):
    """The palette colour nearest the target, kept darker than the lit colour."""
    choice = nearest(palette, target)
    return choice if luma(choice) < luma(colour) else below(palette, colour)


def make(texture, lit_map):
    rgb = texture[:, :, :3].astype(int)
    alpha = texture[:, :, 3]
    opaque = alpha > 0
    lights = lit_map[:, :, 3] > 0
    screen = lights & np.all(lit_map[:, :, :3] == SCREEN, axis=2)
    if not np.all(opaque[lights]):
        raise SystemExit("the map marks a transparent pixel of the texture")

    palette = np.unique(rgb[alpha == 255], axis=0).astype(float)
    # Low-saturation colours of the texture: the off state of glass and lamp caps.
    neutral = palette[(np.ptp(palette, axis=1) <= 25)
                      & (palette[:, 0] <= palette[:, 1])
                      & (palette[:, 1] <= palette[:, 2])
                      & (palette[:, 0] >= 0.56 * palette[:, 2])]

    dark = texture.copy()
    dest = dark[:, :, :3]
    for colour in np.unique(rgb[opaque], axis=0):
        area = np.all(rgb == colour, axis=2) & opaque
        dest[area & ~lights] = housing(palette, colour)
        lamp = area & lights & ~screen
        if lamp.any():
            dest[lamp] = unlit(neutral, colour, colour.max() * LAMP_OFF)

    deep_blue = rgb[DEEP_BLUE_AT[1], DEEP_BLUE_AT[0]]
    if not deep_blue[2] > deep_blue[0] + 100:
        raise SystemExit("the casing blue moved; check DEEP_BLUE_AT")
    dest[np.all(rgb == deep_blue, axis=2) & ~lights] = rgb[INSET_SLATE_AT[1], INSET_SLATE_AT[0]]

    # An off screen is one even dark glass: its graphic goes away, so the change is more than
    # a colour (D354). The glass is darker than the darkest pixel of the lit screen.
    if screen.any():
        darkest = rgb[screen][np.argmin(luma(rgb[screen]))]
        dest[screen] = below(neutral, darkest)

    glow = np.zeros_like(texture)
    glow[lights] = texture[lights]
    return glow, dark


def dye_mask(texture, lit_map):
    """The dye mask: each black pixel that is not a light as a grey, all else transparent.

    The grey is 255 less the pixel's brightness gap to the brightest black pixel, so the steps
    between the black shades stay as the artist drew them.
    """
    rgb = texture[:, :, :3].astype(int)
    black = (texture[:, :, 3] > 0) & (rgb.max(axis=2) <= BLACK_LIMIT) & (lit_map[:, :, 3] == 0)
    if not black.any():
        raise SystemExit("the texture has no black pixel")
    brightness = luma(rgb)
    grey = np.rint(255 - (brightness[black].max() - brightness[black])).astype(np.uint8)
    mask = np.zeros_like(texture)
    mask[black, 0] = grey
    mask[black, 1] = grey
    mask[black, 2] = grey
    mask[black, 3] = 255
    return mask


def main():
    with Image.open(BLOCK / "sequencer.png") as png:
        texture = np.array(png.convert("RGBA"))
    with Image.open(MAP) as png:
        lit_map = np.array(png.convert("RGBA"))
    if texture.shape != lit_map.shape:
        raise SystemExit(f"map {lit_map.shape} does not match texture {texture.shape}")

    glow, dark = make(texture, lit_map)
    dye = dye_mask(texture, lit_map)
    Image.fromarray(glow).save(BLOCK / "sequencer_glow.png")
    Image.fromarray(dark).save(BLOCK / "sequencer_dark.png")
    Image.fromarray(dye).save(BLOCK / "sequencer_dye_mask.png")
    print(f"{int((lit_map[:, :, 3] > 0).sum())} light pixels, "
          f"{int((dye[:, :, 3] > 0).sum())} dye pixels; "
          f"BODY {BODY}, LAMP_OFF {LAMP_OFF} and BLACK_LIMIT {BLACK_LIMIT} are guesses")


if __name__ == "__main__":
    main()
