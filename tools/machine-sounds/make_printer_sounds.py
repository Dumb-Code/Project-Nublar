"""Make the Egg Printer's four picked one-shot sounds (the lead, 2026-12-21, by ear from the F1.7 listening page).

Each source is a named file of the lead's sound library ("Sound Files", work/pk). The script makes it
mono at 48 kHz, gives it one gain and writes it with libvorbis, quality 6. It cuts, fades and filters
nothing.

- start: 292_Notif_DialogueBox_Open.wav (page: print starts, 9)
- finished: 302_Notif_DialogueBox_Finish.wav (page: egg finished, 11)
- lid_open: 66_Staff_Gate_Open_03.wav (page: lid opens, 5)
- lid_close: 294_Staff_Gate_Close_03.wav (page: lid closes, 4)

The gain (D349, D350): the file gets the loudness of the other machines' one-shot sounds
(TARGET_LUFS), and less where its true peak would pass -1 dBFS. The written file is measured again.

Run from anywhere: python tools/machine-sounds/make_printer_sounds.py
Needs ffmpeg on PATH.
"""
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "common/src/main/resources/assets/projectnublar/sounds/block/egg_printer"
PICKS = {
    "start": "UI.assets.bank/292_Notif_DialogueBox_Open.wav",
    "finished": "UI.assets.bank/302_Notif_DialogueBox_Finish.wav",
    "lid_open": "Amb_Modules.assets.bank/66_Staff_Gate_Open_03.wav",
    "lid_close": "Amb_Modules.assets.bank/294_Staff_Gate_Close_03.wav",
}
RATE = 48000
PEAK_LIMIT = -1.0  # D350: true peak at or below -1 dBFS
# start and finished of the Processor and the Sequencer: -22.2, -22.7 and -21.2 LUFS.
TARGET_LUFS = -22.0
PEAK_MARGIN = 0.2  # the encoder moves the peak a little


def library():
    for parent in ROOT.parents:
        if (parent / "Sound Files/work/pk").is_dir():
            return parent / "Sound Files/work/pk"
    raise FileNotFoundError(f"no folder Sound Files/work/pk beside {ROOT} or its parents")


def measure(path):
    """Integrated loudness in LUFS and true peak in dBFS of the mono mix (ebur128)."""
    log = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(path), "-af",
                          "aformat=channel_layouts=mono,ebur128=peak=true", "-f", "null", "-"],
                         capture_output=True, text=True, check=True).stderr
    summary = log[log.rfind("Summary:"):]
    return (float(re.search(r"I:\s+(-?[\d.]+) LUFS", summary)[1]),
            float(re.search(r"Peak:\s+(-?[\d.]+) dBFS", summary)[1]))


def make(name, source):
    target = OUT / f"{name}.ogg"
    lufs, peak = measure(source)
    gain = min(TARGET_LUFS - lufs, PEAK_LIMIT - PEAK_MARGIN - peak)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(source), "-map_metadata", "-1",
                    "-af", f"aformat=channel_layouts=mono,volume={gain:.2f}dB", "-ar", str(RATE),
                    "-c:a", "libvorbis", "-q:a", "6", "-fflags", "+bitexact", "-flags:a",
                    "+bitexact", str(target)], check=True)
    out_lufs, out_peak = measure(target)
    if out_peak > PEAK_LIMIT:
        raise ValueError(f"{target.name}: true peak {out_peak} dBFS is above {PEAK_LIMIT}")
    print(f"{name}: {lufs} LUFS, peak {peak} dBFS, gain {gain:+.2f} dB -> {out_lufs} LUFS, "
          f"peak {out_peak} dBFS")


if __name__ == "__main__":
    folder = library()
    for event, pick in PICKS.items():
        make(event, folder / pick)
