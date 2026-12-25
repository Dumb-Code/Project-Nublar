"""Draws a model with a 1024 skin: nearest texel, one light value per face. For the picture sheets of F2.4."""
import numpy as np
from PIL import Image, ImageDraw, ImageFont

BG, INK, PAPER, GOLD = (171, 184, 191), (25, 38, 49), (240, 244, 244), (255, 192, 89)
SIDE, FRONT, BACK, TOP, HEAD = (1, 0.245, -0.65), (0.25, 0.12, -1), (0.3, 0.2, 1), (0.35, 1, -0.2), (1, 0.09, -0.29)


def unit(v):
    return v / np.linalg.norm(v)


class View:
    """A camera on one model. Finds the texel of each screen pixel once, then draws any skin of the model."""

    def __init__(self, faces, size, direction=SIDE, alpha=None, centre=None, width=None, mirror=False):
        W, H = size
        d = np.array(direction, float) * ([-1, 1, 1] if mirror else 1)
        view = unit(d)
        right = unit(np.cross([0, 1, 0], view))
        frame = np.array([right, np.cross(right, view), view])
        corners = np.array([f["p"] + i * f["r"] + j * f["d"] for f in faces for i in (0, 1) for j in (0, 1)]) @ frame.T
        if centre is None:
            middle = (corners.max(0) + corners.min(0)) / 2
            scale = min(0.94 * W / np.ptp(corners[:, 0]), 0.91 * H / np.ptp(corners[:, 1]))
        else:
            middle, scale = frame @ np.asarray(centre, float), W / width
        depth = np.full((H, W), -np.inf)
        self.texel = np.full((H, W), -1, np.int64)
        self.light = np.zeros((H, W))
        for f in faces:
            normal = np.cross(f["d"], f["r"])
            if not normal.any() or frame[2] @ unit(normal) <= 1e-7:
                continue
            normal = unit(normal)
            a = (frame @ f["p"] - middle) * scale + [W / 2, H / 2, 0]
            b, c = frame @ f["r"] * scale, frame @ f["d"] * scale
            box = np.array([a, a + b, a + c, a + b + c])
            x, y = np.maximum(0, np.floor(box.min(0)[:2])).astype(int)
            X, Y = np.minimum([W, H], np.ceil(box.max(0)[:2])).astype(int)
            det = b[0] * c[1] - b[1] * c[0]
            if X <= x or Y <= y or abs(det) < 1e-9:
                continue
            dx, dy = np.arange(x, X) + 0.5 - a[0], np.arange(y, Y)[:, None] + 0.5 - a[1]
            i, j = (dx * c[1] - dy * c[0]) / det, (dy * b[0] - dx * b[1]) / det
            near = a[2] + i * b[2] + j * c[2]
            row, col = np.nonzero((i >= 0) & (i < 1) & (j >= 0) & (j < 1) & (near > depth[y:Y, x:X]))
            u, v, w, h = (4 * n for n in f["uv"])
            U = np.clip(np.floor(u + i[row, col] * w), 0, 1023).astype(int)
            V = np.clip(np.floor(v + j[row, col] * h), 0, 1023).astype(int)
            shown = np.ones(len(U), bool) if alpha is None else alpha[V, U]
            at = y + row[shown], x + col[shown]
            depth[at] = near[row, col][shown]
            self.texel[at] = V[shown] * 1024 + U[shown]
            key, fill = unit(np.array([0.66, 1, -0.53])), unit(np.array([1, 0.45, 0.68]))
            if mirror:
                key, fill = key * [-1, 1, 1], fill * [-1, 1, 1]
            self.light[at] = 0.70 + 0.28 * max(0, normal @ key) + 0.14 * max(0, normal @ fill)

    def draw(self, skin):
        out = np.full((*self.texel.shape, 3), BG, np.uint8)
        hit = self.texel >= 0
        colours = skin.reshape(-1, skin.shape[-1])[self.texel[hit], :3].astype(float)
        out[hit] = np.clip(colours * self.light[hit][:, None] + 0.5, 0, 255).astype(np.uint8)
        return Image.fromarray(out)


def text(image, x, y, words, size, colour=PAPER):
    ImageDraw.Draw(image).text((x, y), words, font=ImageFont.load_default(size), fill=colour, anchor="lm")


def board(title, tiles, columns, tile_size, note=""):
    """tiles: (label, image). A dark sheet with one title line."""
    w, h = tile_size
    rows = -(-len(tiles) // columns)
    sheet = Image.new("RGB", (columns * (w + 8) + 8, 64 + rows * (h + 48) + 8), INK)
    text(sheet, 20, 34, title, 30)
    if note:
        text(sheet, sheet.width // 2, 34, note, 20, GOLD)
    for n, (label, image) in enumerate(tiles):
        x, y = 8 + n % columns * (w + 8), 64 + n // columns * (h + 48)
        sheet.paste(image.resize((w, h), Image.Resampling.NEAREST) if image.size != (w, h) else image, (x, y))
        text(sheet, x + 10, y + h + 22, label, 24)
    return sheet
