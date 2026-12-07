"""Contact sheet from kit.render_frames output: python sheet.py RENDER_DIR OUT.png FPS cam1,cam2 [cols]"""
import glob
import os
import sys

from PIL import Image, ImageDraw

rdir, out, fps, cams = sys.argv[1], sys.argv[2], float(sys.argv[3]), sys.argv[4].split(",")
cols = int(sys.argv[5]) if len(sys.argv) > 5 else 7
frames = sorted({int(os.path.basename(p).rsplit("_", 1)[1][:-4]) for p in glob.glob(os.path.join(rdir, cams[0] + "_*.png"))})
if not frames:
    sys.exit("no frames named %s_<frame>.png in %s" % (cams[0], rdir))
tiles = []
for f in frames:
    ims = [Image.open(os.path.join(rdir, "%s_%04d.png" % (c, f))).convert("RGB") for c in cams]
    w, h = ims[0].size
    tile = Image.new("RGB", (w, h * len(ims)))
    for i, im in enumerate(ims):
        tile.paste(im, (0, i * h))
    ImageDraw.Draw(tile).text((6, 4), "%.2f s" % ((f - 1) / fps), fill=(0, 0, 0))
    tiles.append(tile)
w, h = tiles[0].size
rows = (len(tiles) + cols - 1) // cols
sheet = Image.new("RGB", (w * cols, h * rows), (30, 30, 30))
for i, t in enumerate(tiles):
    sheet.paste(t, ((i % cols) * w, (i // cols) * h))
sheet.save(out)
print(out, sheet.size)
