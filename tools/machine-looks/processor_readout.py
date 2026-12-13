"""Crop the ungained monitor and EXTRA rows in the Processor's own blues (D569)."""

from PIL import Image

from sequencer_readout import BLOCK, EXTRA, INK, INK_MIN, MONITOR_ROWS

WIDTH = 8
HEIGHT = 20
RECOLOUR = {
    INK["D"]: (0x30, 0x6E, 0xB6, 255),
    INK["M"]: (0x37, 0x80, 0xC5, 255),
    INK["L"]: (0x40, 0x9B, 0xCF, 255),
}


def main():
    with Image.open(BLOCK / "sequencer.png") as texture:
        monitor = texture.convert("RGBA").crop(MONITOR_ROWS)
    if monitor.height + len(EXTRA) != HEIGHT or monitor.width < WIDTH:
        raise SystemExit("Unexpected source strip size")

    # Blank lines keep the source spacing. Only the Sequencer applies D551's gain.
    strip = Image.new("RGBA", (WIDTH, HEIGHT))
    for y in range(monitor.height):
        for x in range(WIDTH):
            pixel = monitor.getpixel((x, y))
            if max(pixel[:3]) > INK_MIN:
                strip.putpixel((x, y), RECOLOUR[pixel])
    for y, row in enumerate(EXTRA, start=monitor.height):
        for x, mark in enumerate(row[:WIDTH]):
            if mark != ".":
                strip.putpixel((x, y), RECOLOUR[INK[mark]])
    strip.save(BLOCK.parent / "machine" / "processor_readout.png")


if __name__ == "__main__":
    main()
