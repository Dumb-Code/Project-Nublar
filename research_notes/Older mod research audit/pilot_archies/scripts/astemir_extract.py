"""Unpack ASTEMIR-MODEL-1 files: write the embedded JSON and textures.

Format (from AstemirHeadlessLoader.readModelJson in Astemir Re-Lib 1.5.3):
15-byte header, little-endian int texture count, then per texture
(int name length, name, int data length, data), then int JSON length and JSON.
Usage: python astemir_extract.py <model file or folder> <out folder>
"""
import json
import struct
import sys
from pathlib import Path


def read_model(path):
    data = Path(path).read_bytes()
    if data[:15] != b"ASTEMIR-MODEL-1":
        raise ValueError(f"{path}: not an ASTEMIR-MODEL-1 file")
    pos = 15

    def rint():
        nonlocal pos
        (v,) = struct.unpack_from("<i", data, pos)
        pos += 4
        return v

    textures = []
    for _ in range(rint()):
        n = rint()
        name = data[pos:pos + n].decode("utf-8")
        pos += n
        d = rint()
        textures.append((name, data[pos:pos + d]))
        pos += d
    j = rint()
    text = data[pos:pos + j].decode("utf-8")
    return textures, text


def main(src, out):
    src, out = Path(src), Path(out)
    files = [src] if src.is_file() else sorted(src.rglob("*.astemirmodel"))
    for f in files:
        textures, text = read_model(f)
        dst = out / f.stem
        dst.mkdir(parents=True, exist_ok=True)
        (dst / "model.json").write_text(text, encoding="utf-8")
        for name, blob in textures:
            (dst / Path(name).name).write_bytes(blob)
        try:
            json.loads(text)
            ok = "strict json"
        except json.JSONDecodeError:
            ok = "lenient json"
        print(f"{f.name}: {len(textures)} textures, {len(text)} chars, {ok}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
