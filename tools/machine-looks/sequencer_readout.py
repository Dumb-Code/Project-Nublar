"""Generate sequencer_readout.png from the artist's monitor and the D518 mock-up's readout_strip.

Usage:
    python tools/machine-looks/sequencer_readout.py
"""

from pathlib import Path

from PIL import Image
from sequencer_looks import MONITOR_GAIN

BLOCK = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/projectnublar/textures/block"

# tools/concept-render/sequencer_glow.py: the seven monitor rows, then EXTRA in the three inks.
MONITOR_ROWS = (78, 79, 91, 86)  # Pillow crop excludes the right edge and the meter row.
INK_MIN = 100  # The maker selects monitor ink with art.max(axis=2) > 100.
EXTRA = (
    "MMDD.LLMD.MD.",
    ".............",
    "MMM.MD.MMMDD.",
    "M.D..........",
    "DDD.LMMD.MMDD",
    ".............",
    "M............",
    "MD.LLMMDD.MMD",
    ".............",
    "MDD.MMDD.LMD.",
    ".............",
    "MMMDD.MD.LLMD",
    ".............",
)
INK = {"M": (0x42, 0x9E, 0xD7, 255), "D": (0x37, 0x80, 0xC5, 255), "L": (0x4D, 0xC3, 0xE3, 255)}


def main():
    with Image.open(BLOCK / "sequencer.png") as texture:
        art = texture.convert("RGBA").crop(MONITOR_ROWS)
    strip = Image.new("RGBA", (art.width, art.height + len(EXTRA)))
    for y in range(art.height):
        for x in range(art.width):
            pixel = art.getpixel((x, y))
            if max(pixel[:3]) > INK_MIN:
                strip.putpixel((x, y), pixel)
    for y, row in enumerate(EXTRA, start=art.height):
        for x, mark in enumerate(row):
            if mark != ".":
                strip.putpixel((x, y), INK[mark])
    # D551, as in sequencer_looks.glow_mask: round ties to even and clip at white.
    gain = [min(255, round(value * MONITOR_GAIN)) for value in range(256)]
    strip = strip.point(gain * 3 + list(range(256)))
    strip.save(BLOCK.parent / "machine" / "sequencer_readout.png")


if __name__ == "__main__":
    main()
