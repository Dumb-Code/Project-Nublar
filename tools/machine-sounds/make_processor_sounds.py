"""Make the Fossil Processor's working loop and power-on sound (D552), and a preview for the lead.

The lead's pick L3 (D552): the working loop is page candidates F and G of the F1.4b listening page,
both playing at once; the power-on sound is page candidate A.

- F: REPO machines/_common/sounds/magnet/obj_magnet_hum_02.ogg, a steady 65.5 Hz hum. Its own
  loop join has a sample jump (a click).
- G: SOUNDS audition/layer_gen_loop.ogg, the Prehistoric Kingdom diesel generator loop, 7.5 s.
- A: REPO machines/incubator/hydraulic_08.ogg. It is mono with its true peak at -6.3 dBFS, so it
  needs no conversion (D349, D350): start.ogg is a byte copy.

How the loop is made (48 kHz, mono):
1. F gets a clean join of its own: its tail is crossfaded into its head over the overlap
   N - M, where M (the loop length of F) is a lag at which F matches itself in phase, so the
   hum does not cancel inside the crossfade.
2. Three repeats of that F loop give the length T of the mix. G is cut to T: its last
   (7.5 s - T) part is crossfaded into its head in the same way, so G joins cleanly too.
   Of the lags that fit, the script keeps the one with the smallest level step over both joins.
3. Both layers are set to the same loudness (HUM_OVER_GENERATOR_DB) and summed. The sum gets one
   gain so that it is as loud as today's loop (TODAY_LOOP_LUFS). Then each layer is turned down
   by its trim (HUM_TRIM_DB, GENERATOR_TRIM_DB; the lead's word on the first preview: "tone down
   the working loops a bit, maybe G more so than F"). The true peak, joins included, stays at or
   below -1 dBFS. ffmpeg (libvorbis, quality 6, as the listening page) writes it.
4. The written file is decoded again and checked: its length, the sample jump and the level step
   at the join, the level inside the crossfades, the loudness and the true peak.

Run from anywhere: python tools/machine-sounds/make_processor_sounds.py [--preview <file.wav>]
Needs ffmpeg and ffprobe on PATH, and numpy.
"""
import argparse
import json
import re
import shutil
import subprocess
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/projectnublar/sounds/block/processor"
RATE = 48000
PEAK_LIMIT = -1.0  # D349, D350: true peak at or below -1 dBFS
TODAY_LOOP_LUFS = -20.3  # run_1.ogg at 7797db48 (ebur128); run_2.ogg is -17.6, so this is the quieter one
HUM_OVER_GENERATOR_DB = 0.0  # F and G at the same loudness; value is a guess
HUM_TRIM_DB = -2.0  # F turned down after the first preview (lead, 2026-12-10); value is a guess
GENERATOR_TRIM_DB = -5.0  # G turned down more than F (lead, 2026-12-10); value is a guess
LOOP_REPEATS_OF_HUM = 3  # F loops per mix loop: 3 x about 2.49 s fits in G's 7.5 s
MIN_CROSSFADE_S = 0.010  # shortest crossfade of G: shorter is a hard cut
LEVEL_WINDOW_S = 0.050  # level windows for the seam check
LEVEL_HOP_S = 0.010
JUMP_LIMIT = 3.0  # sample jump at the join, in units of the file's 99th-percentile step (the page's rule)


def find_beside(name):
    """The first folder called name beside the repo root or one of its parents."""
    for parent in ROOT.parents:
        if (parent / name).is_dir():
            return parent / name
    raise FileNotFoundError(f"no folder {name} beside {ROOT} or its parents")


def sources():
    repo = find_beside("ProjectNublar-Assets") / "assets/machines"
    sounds = find_beside("Sound Files")
    return (repo / "_common/sounds/magnet/obj_magnet_hum_02.ogg",
            sounds / "audition/layer_gen_loop.ogg",
            repo / "incubator/hydraulic_08.ogg")


def decode(path):
    out = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(RATE),
                          "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(out, np.float32).astype(np.float64)


def channels(path):
    o = json.loads(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels", "-of", "json",
                                   str(path)], capture_output=True, text=True, check=True).stdout)
    return int(o["streams"][0]["channels"])


def write_raw(x, path, codec):
    """Writes mono samples at RATE with ffmpeg: codec 'libvorbis' (quality 6) or a PCM codec for a wav."""
    args = ["-c:a", "libvorbis", "-q:a", "6"] if codec == "libvorbis" else ["-c:a", codec]
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-"]
                   + args + [str(path)], input=x.astype(np.float32).tobytes(), check=True)


def loudness(x):
    """Integrated loudness (LUFS) and true peak (dBFS) of samples, from ffmpeg's ebur128 filter."""
    err = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                          "-af", "ebur128=peak=true", "-f", "null", "-"],
                         input=x.astype(np.float32).tobytes(), capture_output=True).stderr.decode()
    summary = err[err.rfind("Summary:"):]
    lufs = float(re.search(r"I:\s+(-?[\d.]+) LUFS", summary).group(1))
    peak = float(re.search(r"Peak:\s+(-?[\d.]+|-inf) dBFS", summary).group(1))
    return lufs, peak


def correlation(a, b):
    return float((a * b).sum() / np.sqrt((a * a).sum() * (b * b).sum() + 1e-30))


def crossfade_loop(x, length):
    """A loop of the given length from x: x's tail past length is crossfaded into its head.

    The gains keep the power steady for the measured correlation of the two parts, so a part in
    phase gets a near-linear fade and an unrelated part an equal-power fade.
    """
    overlap = len(x) - length
    tail, head = x[length:], x[:overlap]
    r = min(1.0, max(0.0, correlation(tail, head)))
    t = (np.arange(overlap) + 0.5) / overlap
    fade_in, fade_out = np.sin(t * np.pi / 2), np.cos(t * np.pi / 2)
    norm = np.sqrt(fade_in ** 2 + fade_out ** 2 + 2 * r * fade_in * fade_out)
    y = x[:length].copy()
    y[:overlap] = (head * fade_in + tail * fade_out) / norm
    return y, r


def in_phase_lags(x, lo, hi):
    """Lags in [lo, hi] at which x's tail matches its head best: the local peaks of the correlation."""
    r = np.array([correlation(x[m:], x[:len(x) - m]) for m in range(lo, hi + 1)])
    peaks = [i for i in range(1, len(r) - 1) if r[i] >= r[i - 1] and r[i] >= r[i + 1] and r[i] > 0.9]
    return [(lo + i, float(r[i])) for i in peaks]


def levels_db(x):
    w, h = int(LEVEL_WINDOW_S * RATE), int(LEVEL_HOP_S * RATE)
    starts = np.arange(0, len(x) - w + 1, h)
    return starts, np.array([20 * np.log10(np.sqrt(np.mean(x[s:s + w] ** 2)) + 1e-12) for s in starts])


def seam(loop, regions=()):
    """Checks a loop as the game plays it (the file again with no gap).

    Returns the sample jump at the join (in units of the 99th-percentile step), and the worst level
    window over the join and over each crossfade region (start, end) in the loop, in dB outside
    the range of the other level windows of the loop (0 = inside: no louder or quieter than the body).
    """
    n = len(loop)
    steps = np.abs(np.diff(loop))
    jump = abs(loop[0] - loop[-1]) / (np.percentile(steps, 99) + 1e-12)
    twice = np.concatenate([loop, loop])
    starts, db = levels_db(twice)
    w = int(LEVEL_WINDOW_S * RATE)
    spans = [(n - w, n + w)] + [(n + a - w, n + b + w) for a, b in regions]
    body = (starts >= n) & (starts + w <= 2 * n)
    for a, b in spans:
        body &= (starts + w <= a) | (starts >= b)
    low, high = db[body].min(), db[body].max()
    worst = 0.0
    for a, b in spans:
        sel = db[(starts >= a) & (starts + w <= b)]
        worst = max(worst, float(np.max(np.maximum(low - sel, sel - high), initial=0.0)))
    return float(jump), worst


def make_loop(hum, gen):
    """Builds the mix loop. Returns the samples, its length, the hum lag and the checks per layer."""
    n_hum = len(hum)
    hi = (len(gen) - int(MIN_CROSSFADE_S * RATE)) // LOOP_REPEATS_OF_HUM
    lo = hi - int(0.05 * RATE)  # 50 ms of lags hold several periods of the 65.5 Hz hum
    best = None
    for lag, r_hum in in_phase_lags(hum, lo, hi):
        hum_loop, _ = crossfade_loop(hum, lag)
        length = lag * LOOP_REPEATS_OF_HUM
        gen_loop, r_gen = crossfade_loop(gen, length)
        hum_check = seam(hum_loop, [(0, n_hum - lag)])
        gen_check = seam(gen_loop, [(0, len(gen) - length)])
        score = max(hum_check[1], gen_check[1])
        if best is None or score < best[0]:
            best = (score, lag, r_hum, r_gen, np.tile(hum_loop, LOOP_REPEATS_OF_HUM), gen_loop, hum_check, gen_check)
    if best is None:
        raise RuntimeError("no in-phase loop length for the hum")
    return best[1:]


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--preview", type=Path, help="also write power-on, 3 loops, power-off to this wav")
    args = parser.parse_args()
    hum_src, gen_src, start_src = sources()
    hum, gen = decode(hum_src), decode(gen_src)

    lag, r_hum, r_gen, hum_layer, gen_layer, hum_check, gen_check = make_loop(hum, gen)
    length = len(gen_layer)
    hum_db = loudness(np.tile(hum_layer, 2))[0]
    gen_db = loudness(np.tile(gen_layer, 2))[0]
    hum_gain = 10 ** ((gen_db + HUM_OVER_GENERATOR_DB - hum_db) / 20)
    base_db = TODAY_LOOP_LUFS - loudness(hum_layer * hum_gain + gen_layer)[0]
    mix = hum_layer * hum_gain * 10 ** (HUM_TRIM_DB / 20) + gen_layer * 10 ** (GENERATOR_TRIM_DB / 20)

    gain_db = base_db
    run = OUT / "run.ogg"
    for _ in range(6):
        write_raw(mix * 10 ** (gain_db / 20), run, "libvorbis")
        loop = decode(run)
        lufs, peak = loudness(np.tile(loop, 2))
        if peak <= PEAK_LIMIT and lufs <= TODAY_LOOP_LUFS:
            break
        gain_db -= max(peak - PEAK_LIMIT, lufs - TODAY_LOOP_LUFS) + 0.1
    else:
        raise RuntimeError("the loop stays above the peak or loudness limit")
    if len(loop) != length:
        raise RuntimeError(f"decoded length {len(loop)} is not {length}")
    if channels(run) != 1:
        raise RuntimeError("run.ogg is not mono")
    hum_fades = [(k * lag, k * lag + len(hum) - lag) for k in range(LOOP_REPEATS_OF_HUM)]
    jump, level = seam(loop, hum_fades + [(0, len(gen) - length)])

    if channels(start_src) != 1 or loudness(decode(start_src))[1] > PEAK_LIMIT:
        raise RuntimeError(f"{start_src} needs a conversion: it is not mono or peaks above the limit")
    shutil.copyfile(start_src, OUT / "start.ogg")

    if args.preview:
        parts = [decode(OUT / "start.ogg"), np.tile(loop, 3), decode(OUT / "power_down.ogg")]
        write_raw(np.concatenate(parts), args.preview, "pcm_f32le")

    print(f"hum: {hum_src}\n  loop {lag} samples ({lag / RATE:.4f} s), crossfade {len(hum) - lag} samples,"
          f" in-phase correlation {r_hum:.4f}, layer jump {hum_check[0]:.2f}, layer level step {hum_check[1]:.2f} dB")
    print(f"generator: {gen_src}\n  cut to {length} samples ({length / RATE:.4f} s), crossfade {len(gen) - length}"
          f" samples, correlation {r_gen:.3f}, layer jump {gen_check[0]:.2f}, layer level step {gen_check[1]:.2f} dB")
    print(f"layers: hum {hum_db:.1f} LUFS, generator {gen_db:.1f} LUFS, hum gain {20 * np.log10(hum_gain):+.1f} dB"
          f" (hum {HUM_OVER_GENERATOR_DB:+.1f} dB over the generator), mix gain {gain_db:+.1f} dB,"
          f" then hum {HUM_TRIM_DB:+.1f} dB, generator {GENERATOR_TRIM_DB:+.1f} dB")
    print(f"run.ogg: {len(loop)} samples, {lufs:.1f} LUFS (limit {TODAY_LOOP_LUFS}), true peak {peak:.1f} dBFS"
          f" over two passes; join jump {jump:.2f} (limit {JUMP_LIMIT}), level outside body range {level:.2f} dB")
    print(f"start.ogg: byte copy of {start_src}")
    if jump > JUMP_LIMIT or level > 0.0:
        raise SystemExit("seam check FAILED")
    print("seam check passed")


if __name__ == "__main__":
    main()
