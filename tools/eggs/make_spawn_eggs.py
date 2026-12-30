"""Make the 15 spawn egg sprites from the artist's six grey ones.

Run python tools/eggs/make_spawn_eggs.py from the repository root. It needs Pillow.

The look is row B, "By kind", of the approved page docs/mockups/f1.15/eggs-and-eyes. The colours
are those of its src/colours.csv and the shades are those of `tint` in its src/render.py: each grey
of the artist becomes one shade of the colour, and no pixel moves. The two layers of each pattern
in spawn_egg_source are the artist's files (2023), unchanged: _1 is the shell, _2 the markings.
"""

from bisect import bisect_right
from pathlib import Path

from PIL import Image, ImageColor

SOURCE = Path(__file__).resolve().parent / "spawn_egg_source"
TARGET = Path("common/src/main/resources/assets/projectnublar/textures/item/spawn_egg")
SIZE = (16, 16)

# Item id without its end, pattern, colour of the shell, colour of the markings.
EGGS = [
    ("tyrannosaurus_rex", "spiked", "#6F553C", "#CEB896"),
    ("velociraptor", "spiked", "#B46B38", "#321B0F"),
    ("velociraptor_sorna", "spiked", "#2E2F33", "#CFD9E5"),
    ("dilophosaurus", "spiked", "#889122", "#AE360A"),
    ("dilophosaurus_jptg", "spiked", "#D9D5A7", "#4B261D"),
    ("triceratops", "brushed", "#7D7D70", "#414647"),
    ("triceratops_sorna", "brushed", "#464D37", "#ACAEAB"),
    ("brachiosaurus", "brushed", "#AC9A8A", "#47A292"),
    ("brachiosaurus_sorna", "brushed", "#73784D", "#662E25"),
    ("gallimimus", "dotted", "#3F5D89", "#DB4620"),
    ("gallimimus_jw", "dotted", "#CB995F", "#6D4D3B"),
    # Not on the page: the pattern of the other large plant eaters, and two colours of the skins.
    ("parasaurolophus", "brushed", "#888F47", "#50506A"),
    ("parasaurolophus_tlw", "brushed", "#D3AE80", "#4D2E10"),
    ("parasaurolophus_jp3", "brushed", "#958C66", "#441212"),
    ("parasaurolophus_jw", "brushed", "#A57B4A", "#662E39"),
]


def shell_ramp(rgb):
    """Return the greys at which the next shade starts, and the shades of a shell colour.

    A shade is (amount of the colour, amount of white). One shade is the colour itself.
    """
    if sum(rgb) / 3 > 190:
        shades = [(0.34, 0), (0.47, 0), (0.62, 0), (0.805, 0), (1, 0), (0.75, 0.345)]
    else:
        shades = [(0.39, 0), (0.56, 0), (0.78, 0), (1, 0), (0.92, 0.16), (0.76, 0.365)]
    return [85, 114, 151, 180, 197], shades


def markings_ramp(rgb, pattern):
    """Return the same for the markings. A bright colour is the lightest shade, not the middle."""
    if max(rgb) >= 160 and min(rgb) > 20:
        light = {"dotted": 120, "brushed": 92, "spiked": 105}[pattern]
        return [80, light], [(0.54, -0.025), (0.77, -0.01), (1, 0)]
    return [80, 120], [(0.46, 0), (1, 0), (0.88, 0.20)]


def tint(path, rgb, ramp):
    """Return a grey layer with the shade of its grey in each pixel; the opacity stays."""
    with Image.open(path) as file:
        layer = file.convert("RGBA")
    if layer.size != SIZE:
        raise SystemExit(f"{path} is {layer.size}, not {SIZE}")
    starts, shades = ramp
    colours = [
        tuple(min(255, max(0, round(channel * amount + 255 * white))) for channel in rgb)
        for amount, white in shades
    ]
    pixels = layer.load()
    for y in range(SIZE[1]):
        for x in range(SIZE[0]):
            grey, _, _, alpha = pixels[x, y]
            pixels[x, y] = (*colours[bisect_right(starts, grey)], alpha)
    return layer


def sprite(pattern, shell, markings):
    """Return the shell with the markings on it."""
    shell, markings = ImageColor.getrgb(shell), ImageColor.getrgb(markings)
    return Image.alpha_composite(
        tint(SOURCE / f"{pattern}_spawn_egg_1.png", shell, shell_ramp(shell)),
        tint(SOURCE / f"{pattern}_spawn_egg_2.png", markings, markings_ramp(markings, pattern)),
    )


def main():
    """Write each sprite whose pixels are not in the file yet."""
    TARGET.mkdir(parents=True, exist_ok=True)
    for animal, pattern, shell, markings in EGGS:
        target = TARGET / f"{animal}_spawn_egg.png"
        egg = sprite(pattern, shell, markings)
        if target.is_file():
            # Another Pillow version packs the same pixels in another way.
            with Image.open(target) as old:
                if old.size == SIZE and old.convert("RGBA").tobytes() == egg.tobytes():
                    continue
        egg.save(target, optimize=True)
        print(target.as_posix())


if __name__ == "__main__":
    main()
