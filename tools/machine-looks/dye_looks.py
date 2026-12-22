"""Shared machine masks, light shades and preview sheets. Images are Pillow RGBA."""

import numpy as np
from PIL import Image, ImageColor, ImageDraw, ImageFont

from sequencer_looks import luma

# DyeColor.getTextureDiffuseColor() in 26.2, in the order of the approved pictures.
DYES = {
    "white": "#F9FFFE", "light_gray": "#9D9D97", "gray": "#474F52", "black": "#1D1D21",
    "brown": "#835432", "red": "#B02E26", "orange": "#F9801D", "yellow": "#FED83D",
    "lime": "#80C71F", "green": "#5E7C16", "cyan": "#169C9C", "light_blue": "#3AB3DA",
    "blue": "#3C44AA", "purple": "#8932B8", "magenta": "#C74EBD", "pink": "#F38BAA",
}


def _selection(texture, pixels):
    points = sorted(set(pixels))
    if not points:
        raise ValueError("Empty pixel selection")
    x, y = np.asarray(points).T
    if (x < 0).any() or (x >= texture.width).any() or (y < 0).any() or (y >= texture.height).any():
        raise ValueError(f"Pixel outside the {texture.size} texture")
    return y, x


def dye_mask(texture, pixels):
    """Return an opaque grey mask on the selected (x, y) pixels, clear elsewhere."""
    y, x = _selection(texture, pixels)
    source = np.asarray(texture)
    brightness = luma(source[y, x, :3])
    grey = np.rint(255 - (brightness.max() - brightness)).astype(np.uint8)
    mask = np.zeros_like(source)
    mask[y, x, :3] = grey[:, None]
    mask[y, x, 3] = 255
    return Image.fromarray(mask)


# OKLab transforms from linear sRGB to LMS and from cube-root LMS to Lab.
_LMS = np.array([
    [0.4122214708, 0.5363325363, 0.0514459929],
    [0.2119034982, 0.6806995451, 0.1073969566],
    [0.0883024619, 0.2817188376, 0.6299787005],
])
_LAB = np.array([
    [0.2104542553, 0.7936177850, -0.0040720468],
    [1.9779984951, -2.4285922050, 0.4505937099],
    [0.0259040371, 0.7827717662, -0.8086757660],
])


def _oklab(rgb):
    value = np.asarray(rgb, dtype=float) / 255
    linear = np.where(value <= 0.04045, value / 12.92, ((value + 0.055) / 1.055) ** 2.4)
    return np.cbrt(linear @ _LMS.T) @ _LAB.T


def _srgb(lab):
    lms = (lab @ np.linalg.inv(_LAB).T) ** 3
    linear = np.clip(lms @ np.linalg.inv(_LMS).T, 0, 1)
    value = np.where(linear <= 0.0031308, 12.92 * linear, 1.055 * linear ** (1 / 2.4) - 0.055)
    return np.rint(255 * value).astype(np.uint8)


def shade_overlay(texture, pixels, target):
    """Move a light group's OKLab mean to target (RGB or #RRGGBB), keeping pixel offsets."""
    y, x = _selection(texture, pixels)
    source = np.asarray(texture)
    colours = _oklab(source[y, x, :3])
    mean = _oklab(ImageColor.getrgb(target) if isinstance(target, str) else target)
    overlay = np.zeros_like(source)
    overlay[y, x, :3] = _srgb(mean + (colours - colours.mean(axis=0)))
    overlay[y, x, 3] = source[y, x, 3]
    return Image.fromarray(overlay)


def tint_body(texture, mask, rgb, factor=1.0):
    """Preview the body pass. ARGB.scaleRGB truncates the dye before it tints the mask."""
    tint = (np.asarray(rgb) * factor).astype(int)
    colour = np.rint(np.asarray(mask)[:, :, :3] * tint / 255).astype(np.uint8)
    return Image.composite(Image.fromarray(colour).convert("RGBA"), texture, mask.getchannel("A"))


def dye_sheet(render, *, unlit=True):
    """Tile render(dye_name, rgb, is_unlit) images in four columns of labelled dyes.

    The caller draws one model per image, including any machine-specific glass or light
    passes. Set unlit=False for a single view per dye. All views must have the same size.
    """
    states = (False, True) if unlit else (False,)
    font = ImageFont.load_default(size=18)
    label_height = 32
    for index, (name, hex_colour) in enumerate(DYES.items()):
        rgb = ImageColor.getrgb(hex_colour)
        for column, dark in enumerate(states):
            view = render(name, rgb, dark)
            if index == 0 and column == 0:
                width, height = view.size
                sheet = Image.new("RGB", (width * 4 * len(states), (height + label_height) * 4),
                                  "#1E1E23")
                draw = ImageDraw.Draw(sheet)
            if view.size != (width, height):
                raise ValueError(f"Different view size for {name}: {view.size}")
            x = (index % 4 * len(states) + column) * width
            y = index // 4 * (height + label_height)
            label = name.replace("_", " ").capitalize()
            if unlit:
                label += "   /   unlit" if dark else "   /   lit"
            draw.rectangle((x + 10, y + 9, x + 23, y + 22), fill=rgb)
            draw.text((x + 32, y + 5), label, font=font, fill="white")
            sheet.paste(view, (x, y + label_height))
    return sheet
