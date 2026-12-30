"""Make the Incubator's sound files (Art list, Incubator: Sounds).

The artist's own files are in the asset repo (ProjectNublar-Assets, assets/machines):

- hum_1, hum_2: _common/sounds/magnet/obj_magnet_hum_01.ogg and _02.ogg
- power_down: _common/sounds/obj_computerpowerdown.ogg

The lead's picks (2026-12-22, by ear from the F1.8 listening page) are in the lead's sound library
("Sound Files") and in Minecraft's own assets:

- start: incubator picks/84_SolarPanel_Start_02.wav (page: incubation starts, 11)
- egg_placed: Minecraft's block/azalea_leaves/break2 (page: egg placed, 18)
- egg_done: work/pk/UI.assets.bank/351_Notif_Breed_Complete_All_01.wav (page: egg ready, 8)
- egg_dies: incubator picks/egg_crack_then_tone.wav (page: egg dies, 14 + 9): Minecraft's
  mob/turtle/egg/egg_break1, and 0.45 s later work/pk/UI.assets.bank/92_Notif_StatusDialogue_Failed_01.wav
- lid_open: incubator picks/film_cold_storage_no_music.wav (page: lid opens, 33, with no music): the
  cold storage door of the film, 60.03 s of youtube.com/watch?v=rkEpI_SVLEc, rebuilt from noise
- lid_close: incubator picks/pneumatic_valve_503718_cut.wav (page: lid closes, 31), the 0.85 s from
  3.05 s on of pixabay.com's sound 503718, with a fade over its last 0.25 s

The four arm sounds (arm_swing, arm_reach, arm_grip, arm_turn) are the lead's picks of 2026-12-29 for
F1.15, cut by the scripts in "Sound Files", "f1.15 picks 2026-12-29". The Art list names their sources.

Each file becomes mono at 48 kHz with one gain, as make_printer_sounds.py does: the loudness of its
class (D349), and less where its true peak would pass -1 dBFS (D350). This script cuts and filters nothing.

Run from anywhere: python tools/machine-sounds/make_incubator_sounds.py
Needs ffmpeg on PATH.
"""
import json
from pathlib import Path

import make_printer_sounds as printer

OUT = printer.ROOT / "common/src/main/resources/assets/projectnublar/sounds/block/incubator"
ONE_SHOT_LUFS = printer.TARGET_LUFS
# The Fossil Processor's run loop measures -23.5 LUFS.
LOOP_LUFS = -23.5
FILES = {
    "hum_1": ("_common/sounds/magnet/obj_magnet_hum_01.ogg", LOOP_LUFS),
    "hum_2": ("_common/sounds/magnet/obj_magnet_hum_02.ogg", LOOP_LUFS),
    "power_down": ("_common/sounds/obj_computerpowerdown.ogg", ONE_SHOT_LUFS),
}

PICKS = {
    "start": "incubator picks/84_SolarPanel_Start_02.wav",
    "egg_done": "work/pk/UI.assets.bank/351_Notif_Breed_Complete_All_01.wav",
    "egg_dies": "incubator picks/egg_crack_then_tone.wav",
    "lid_open": "incubator picks/film_cold_storage_no_music.wav",
    "lid_close": "incubator picks/pneumatic_valve_503718_cut.wav",
}
VANILLA_PICKS = {"egg_placed": "block/azalea_leaves/break2"}
VANILLA = Path.home() / ".gradle/caches/fabric-loom/assets"
VANILLA_INDEX = "26.2-32.json"


def vanilla(sound):
    index = json.loads((VANILLA / "indexes" / VANILLA_INDEX).read_text(encoding="utf-8"))
    digest = index["objects"][f"minecraft/sounds/{sound}.ogg"]["hash"]
    return VANILLA / "objects" / digest[:2] / digest


def machines():
    for parent in printer.ROOT.parents:
        folder = parent / "ProjectNublar-Assets/assets/machines"
        if folder.is_dir():
            return folder
    raise FileNotFoundError(f"no ProjectNublar-Assets beside {printer.ROOT} or its parents")


if __name__ == "__main__":
    folder = machines()
    OUT.mkdir(parents=True, exist_ok=True)
    printer.OUT = OUT
    for name, (source, lufs) in FILES.items():
        printer.TARGET_LUFS = lufs
        printer.make(name, folder / source)
    printer.TARGET_LUFS = ONE_SHOT_LUFS
    library = printer.library().parents[1]
    for name, pick in PICKS.items():
        printer.make(name, library / pick)
    for name, sound in VANILLA_PICKS.items():
        printer.make(name, vanilla(sound))
