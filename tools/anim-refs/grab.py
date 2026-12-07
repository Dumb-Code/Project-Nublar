"""Fetch a short part of a public reference video and draw it as a contact sheet.

    python tools/anim-refs/grab.py <url> <start> <end> [--name NAME] [--fps 6] [--cols 6]
    python tools/anim-refs/grab.py --ref <record id>            (reads tools/anim-refs/refs/*.jsonl)

start and end are seconds or mm:ss or h:mm:ss. The clip and the sheet go to
.cache/anim-refs/ (git-ignored): reference only, never commit them and never put
them in the mod. Each frame of the sheet shows its time in the source video, so
beat timings can be read off the sheet. Keep a part under 30 s.
Needs yt-dlp and ffmpeg on PATH.
"""
import argparse, math, pathlib, re, subprocess, sys

from records import json_lines

ROOT = pathlib.Path(__file__).resolve().parents[2]
CACHE = ROOT / ".cache" / "anim-refs"

def secs(t):
    if t is None:
        return None
    parts = [float(p) for p in str(t).split(":")]
    return sum(p * 60 ** i for i, p in enumerate(reversed(parts)))

def find_ref(ref_id):
    for _, record, _ in json_lines():
        if isinstance(record, dict) and record.get("id") == ref_id:
            return record
    sys.exit(f"no record with id {ref_id}")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("url", nargs="?"); ap.add_argument("start", nargs="?"); ap.add_argument("end", nargs="?")
    ap.add_argument("--ref"); ap.add_argument("--name"); ap.add_argument("--fps", type=float, default=6)
    ap.add_argument("--cols", type=int, default=6); ap.add_argument("--height", type=int, default=480)
    a = ap.parse_args()
    if a.ref:
        r = find_ref(a.ref)
        a.url, a.start, a.end, a.name = r["url"], r.get("start"), r.get("end"), a.name or r["id"]
        # the sheet a second reader used to re-time or check this record, if it is still in the cache
        for kept in (CACHE / "sheets" / f"retime_{r['id']}.png", CACHE / "sheets" / f"verify_{r['id']}.png"):
            if kept.exists():
                print(f"cached sheet (frame labels are source seconds): {kept}", file=sys.stderr)
        if r.get("action_start") is not None:
            print(f"beat 0 of this record is at {r['action_start']} s in the source video", file=sys.stderr)
    s, e = secs(a.start), secs(a.end)
    if a.ref and s is not None and e is not None:
        s, e = max(0, s - 1.5), e + 1.5          # lead-in and tail, so the start and the settle are in view
    if a.url is None or s is None or e is None or e <= s:
        sys.exit("need a url, a start and an end (end after start)")
    if e - s > 63 and not a.ref:
        sys.exit("part longer than 60 s: pick the beat you need")
    if e - s > 240:
        sys.exit("record longer than 4 minutes: give a start and an end inside it")
    if e - s > 63:
        a.fps = min(a.fps, round(360 / (e - s), 1))      # a long record: fewer frames per second, about 360 frames
    # the interval and the rate are part of the cache name, so a cached clip never gets labels of another interval
    name = re.sub(r"[^A-Za-z0-9_.-]+", "_", a.name or "clip") + f"_{s:g}-{e:g}_{a.fps:g}fps"
    (CACHE / "clips").mkdir(parents=True, exist_ok=True); (CACHE / "sheets").mkdir(parents=True, exist_ok=True)
    clip = CACHE / "clips" / f"{name}.mp4"
    if not clip.exists():
        got = subprocess.run(["yt-dlp", "--quiet", "--no-warnings", "--no-playlist", "--force-keyframes-at-cuts",
                              "--download-sections", f"*{s}-{e}", "-f", f"bv*[height<={a.height}]/b[height<={a.height}]/b",
                              "--remux-video", "mp4", "-o", str(clip), a.url], capture_output=True, text=True)
        if got.returncode or not clip.exists():
            reason = (got.stderr.strip().splitlines() or ["no message"])[-1]
            sys.exit(f"download failed: {reason}. Use the cached sheet named above if there is one. "
                     "In a sandbox with no network or with a certificate error the cached sheets are the "
                     "only frames: do not retry.")
    sheet = CACHE / "sheets" / f"{name}.png"
    frames = CACHE / "clips" / f"{name}_frames"
    frames.mkdir(exist_ok=True)
    for old in frames.glob("*.png"):
        old.unlink()
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", str(clip), "-vf", f"fps={a.fps},scale=320:-2",
                    str(frames / "%04d.png")], check=True)
    from PIL import Image, ImageDraw
    files = sorted(frames.glob("*.png"))
    if not files:
        sys.exit("no frames came out of the clip")
    w, h = Image.open(files[0]).size
    rows = math.ceil(len(files) / a.cols)
    out = Image.new("RGB", (w * a.cols, h * rows), "black")
    draw = ImageDraw.Draw(out)
    for i, f in enumerate(files):
        x, y = (i % a.cols) * w, (i // a.cols) * h
        out.paste(Image.open(f), (x, y))
        draw.rectangle([x, y, x + 62, y + 14], fill="black")
        draw.text((x + 3, y + 2), f"{s + i / a.fps:.2f}s", fill="white")
    out.save(sheet)
    print(sheet)

if __name__ == "__main__":
    import sys as _sys
    _sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    main()
