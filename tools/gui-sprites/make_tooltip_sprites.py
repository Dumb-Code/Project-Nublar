"""Generate the eight Set B tooltip pairs (D592) from the vanilla 26.2 client.

From the repository root, run python tools/gui-sprites/make_tooltip_sprites.py
with optional --jar <client.jar> and --sheet <file.png>.
"""

import argparse
import sys
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.dont_write_bytecode = True  # Keep the concept directory read-only.
sys.path.insert(0, str(ROOT / "tools/concept-render"))
from tooltip_families import (
    FAMILIES,
    SCALE,
    SET_B_COLOURS,
    Font,
    recolour_background,
    recolour_frame,
    tooltip,
)

CLIENT = Path.home() / ".gradle/caches/fabric-loom/26.2/minecraft-client.jar"
TEXTURES = "assets/minecraft/textures/"
SPRITES = ROOT / "common/src/main/resources/assets/projectnublar/textures/gui/sprites/tooltip"
FAMILY_IDS = {
    "Fossils": "fossils",
    "Amber": "amber",
    "DNA": "dna",
    "Syringes": "syringes",
    "Eggs": "eggs",
    "Machines": "machines",
    "Upgrades": "upgrades",
    "Power and fences": "power",
}


def vanilla(jar, texture):
    with jar.open(TEXTURES + texture) as source:
        return Image.open(source).convert("RGBA")


def write_sprites(jar):
    SPRITES.mkdir(parents=True, exist_ok=True)
    for part, recolour in (("background", recolour_background), ("frame", recolour_frame)):
        texture = f"gui/sprites/tooltip/{part}.png"
        original = vanilla(jar, texture)
        metadata = jar.read(TEXTURES + texture + ".mcmeta")
        for family, family_id in FAMILY_IDS.items():
            path = SPRITES / f"{family_id}_{part}.png"
            recolour(original, SET_B_COLOURS[family]).save(path)
            path.with_suffix(".png.mcmeta").write_bytes(metadata)


def write_sheet(path, font):
    """Stack the saved pairs in sample order, retaining the tooltips' transparent margins."""
    tips = []
    for family, _, _, name, lines, _ in FAMILIES:
        family_id = FAMILY_IDS[family]
        with (Image.open(SPRITES / f"{family_id}_background.png") as background,
              Image.open(SPRITES / f"{family_id}_frame.png") as frame):
            tips.append(tooltip(font, background, frame, name, SET_B_COLOURS[family], lines))

    sheet = Image.new("RGBA", (max(tip.width for tip in tips), sum(tip.height for tip in tips)))
    y = 0
    for tip in tips:
        sheet.paste(tip, (0, y))
        y += tip.height
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.resize((sheet.width * SCALE, sheet.height * SCALE), Image.Resampling.NEAREST).save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, default=CLIENT)
    parser.add_argument("--sheet", type=Path)
    args = parser.parse_args()
    with ZipFile(args.jar) as jar:
        write_sprites(jar)
        if args.sheet:
            write_sheet(args.sheet, Font(vanilla(jar, "font/ascii.png")))


if __name__ == "__main__":
    main()
