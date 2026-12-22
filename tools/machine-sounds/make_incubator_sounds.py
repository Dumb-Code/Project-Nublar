"""Make the Incubator's sound files from the artist's own files (Art list, Incubator: Sounds).

The sources are in the asset repo (ProjectNublar-Assets, assets/machines):

- arm_move: incubator/hydraulic_08.ogg
- hum_1, hum_2: _common/sounds/magnet/obj_magnet_hum_01.ogg and _02.ogg
- power_down: _common/sounds/obj_computerpowerdown.ogg

Each file becomes mono at 48 kHz with one gain, as make_printer_sounds.py does: the loudness of its
class (D349), and less where its true peak would pass -1 dBFS (D350). Nothing is cut or filtered.

Run from anywhere: python tools/machine-sounds/make_incubator_sounds.py
Needs ffmpeg on PATH.
"""
import make_printer_sounds as printer

OUT = printer.ROOT / "common/src/main/resources/assets/projectnublar/sounds/block/incubator"
ONE_SHOT_LUFS = printer.TARGET_LUFS
# The Fossil Processor's run loop measures -23.5 LUFS.
LOOP_LUFS = -23.5
FILES = {
    "arm_move": ("incubator/hydraulic_08.ogg", ONE_SHOT_LUFS),
    "hum_1": ("_common/sounds/magnet/obj_magnet_hum_01.ogg", LOOP_LUFS),
    "hum_2": ("_common/sounds/magnet/obj_magnet_hum_02.ogg", LOOP_LUFS),
    "power_down": ("_common/sounds/obj_computerpowerdown.ogg", ONE_SHOT_LUFS),
}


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
