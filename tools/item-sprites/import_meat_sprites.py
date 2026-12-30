"""Copy the artists' meat sprites from the asset repository, with no pixel change.

Run python tools/item-sprites/import_meat_sprites.py from the repository root.
It needs the GitHub CLI (gh) with read access to Dumb-Code/ProjectNublar-Assets.
It writes no file when one of the 14 sprites is not a 16 x 16 PNG.
"""

import base64
import json
import struct
import subprocess
from pathlib import Path


REPO = "Dumb-Code/ProjectNublar-Assets"
SOURCE = "assets/sprites/meat"
TARGET = Path("common/src/main/resources/assets/projectnublar/textures/item/meat")
SIZE = 16
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"

# The one species whose cooked sprite has a capital letter.
CAPITAL_COOKED = "parasaurolophus"

# Folder in the asset repository to species id in the mod.
SPECIES = {
    "brachiosaurus": "brachiosaurus",
    "dilophosaurus": "dilophosaurus",
    "gallimimus": "gallimimus",
    "parasaurolophus": "parasaurolophus",
    "triceratops": "triceratops",
    "tyrannosaurus": "tyrannosaurus_rex",
    "velociraptor": "velociraptor",
}


def fetch(path):
    """Return the bytes of one file of the asset repository."""
    result = subprocess.run(
        ["gh", "api", f"repos/{REPO}/contents/{path}?ref=master"],
        check=True,
        capture_output=True,
    )
    return base64.b64decode(json.loads(result.stdout)["content"])


def check(path, data):
    """Stop when the data is not a 16 x 16 PNG."""
    if data[:8] != PNG_SIGNATURE or data[12:16] != b"IHDR":
        raise SystemExit(f"{path} is not a PNG")
    width, height = struct.unpack(">II", data[16:24])
    if (width, height) != (SIZE, SIZE):
        raise SystemExit(f"{path} is {width} x {height}, not {SIZE} x {SIZE}")


def main():
    """Read and check all sprites, then write them."""
    sprites = {}
    for folder, species in SPECIES.items():
        for name, state in (
            (f"{folder.capitalize()}_Raw.png", "raw"),
            (
                f"{folder.capitalize() if folder == CAPITAL_COOKED else folder}_cooked.png",
                "cooked",
            ),
        ):
            path = f"{SOURCE}/{folder}/{name}"
            data = fetch(path)
            check(path, data)
            sprites[TARGET / f"{species}_{state}.png"] = (path, data)

    TARGET.mkdir(parents=True, exist_ok=True)
    for target, (path, data) in sprites.items():
        target.write_bytes(data)
        print(f"{path} -> {target.as_posix()}")


if __name__ == "__main__":
    main()
