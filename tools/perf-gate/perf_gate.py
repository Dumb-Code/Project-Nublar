"""The performance gate of a test build: no test build goes out without a measured round that passed.

    python tools/perf-gate/perf_gate.py record 0.0.36 client.log   reads the "Performance:" lines of a client round
    python tools/perf-gate/perf_gate.py check 0.0.36               exit 0: may go out, exit 1: may not

`record` writes docs/performance/<version>.json, `check` reads it. `tools/discord/post.py build` runs
the check and refuses to post without it. The limits are the lead's (2026-12-24): 100 fps at 2560 x 1440
and next to no lag, in a flat and in a regular world. A stage of the stress crowd (140 animals in one
view) is reported and does not fail the check, also by the lead's word.

A miss goes out only on the lead's own word: put it in "accepted" of the record, as
{"stage": "<name>", "lead": "<the lead's words and the date>"}. Never write one yourself.
"""
import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RECORDS = ROOT / "docs" / "performance"
FPS, TICKS_PER_SECOND, TICK_MS = 100, 19.5, 50
STRESS = re.compile(r"\b140\b")
# What a round must hold, by the test that measured it.
TESTS = ("CrowdFlatWorldClientGameTest", "CrowdRegularWorldClientGameTest",
         "WalkCostClientGameTest", "VehiclePerformanceClientGameTest")
# The code and the files that a player gets. Tests are not in the jars.
SHIPPED = ("common/src/main", "common/src/generated", "nublar-gui/src/main", "fabric/src/main", "neoforge/src/main",
           ":(exclude,glob)**/gametest/**", ":(exclude,glob)**/clientgametest/**", ":(exclude,glob)**/*GameTest*",
           ":(exclude,glob)**/test_instance/**", ":(exclude,glob)**/test_environment/**", ":(exclude,glob)**/datagen/**",
           ":(exclude,glob)**/.cache/**")

NUMBER = r"[\d,]+(?:\.\d+)?"
STAGE = re.compile(r"Performance: (?P<name>.+?): \d+ frames; .*?: frame (?P<frame>[\d./ ]+) \((?P<fps>[\d.]+) fps\)"
                   r"(?:, slowest 1 % mean (?P<slowest>[\d.]+))?")
SETTINGS = re.compile(r"Performance: settings of (?P<what>.+?): window (?P<window>\d+ x \d+).*?render distance (?P<chunks>\d+)")
# WalkCostClientGameTest uses ServerPace. Older rounds reported three tick times.
PACE = re.compile(rf"longest: tick ({NUMBER}) / ({NUMBER}) / {NUMBER} / ({NUMBER}), (\d+) over 50 ms;.*?({NUMBER}) ticks in a second")
TICKS = re.compile(rf"server ticks of ({NUMBER}) / ({NUMBER}) / ({NUMBER}) ms .*?, (\d+) over 50 ms")


def stages_of(log):
    """Return the stages of a client log, each with the settings that were on."""
    stages, settings = [], ""
    for line in log.splitlines():
        found = SETTINGS.search(line)
        if found:
            settings = f"{found['what']}, {found['window']}, {found['chunks']} chunks"
            continue
        found = STAGE.search(line)
        if not found:
            continue
        frame = [float(part) for part in found["frame"].split("/")]
        stage = {"name": found["name"], "settings": settings, "fps": float(found["fps"]),
                 "slowest_1_percent_ms": frame[2]}
        # The key above is where the slowest 1 % starts. Older rounds have no mean of it.
        if found["slowest"]:
            stage["slowest_1_percent_mean_ms"] = float(found["slowest"])
        pace, ticks = PACE.search(line), TICKS.search(line)
        if pace or ticks:
            numbers = [float(part.replace(",", "")) for part in (pace or ticks).groups()]
            stage["tick_ms"] = dict(zip(("median", "95_percent", "longest"), numbers))
            stage["ticks_over_50_ms"] = int(numbers[3])
            if pace:
                stage["ticks_in_a_second"] = numbers[4]
        stages.append(stage)
    return stages


def misses(stage):
    """Return what a stage misses of the limits, as texts."""
    out = []
    if stage["fps"] < FPS:
        out.append(f"{stage['fps']:.0f} fps, the floor is {FPS}")
    if stage.get("ticks_in_a_second", 20) < TICKS_PER_SECOND:
        out.append(f"{stage['ticks_in_a_second']:.1f} ticks in a second, not 20")
    if stage.get("tick_ms", {}).get("95_percent", 0) > TICK_MS:
        out.append(f"5 % of the server ticks take more than {stage['tick_ms']['95_percent']:.0f} ms")
    return out


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip()


def changed_since(commit):
    """Return the shipped files that changed after the measured commit, also uncommitted ones."""
    return git("diff", "--name-only", commit, "--", *SHIPPED).splitlines()


def problems(record, changed):
    """Return (what stops the build, what is only reported)."""
    stops, notes = [], []
    missing = [test for test in TESTS if test not in record["tests"]]
    if missing:
        stops.append("not measured: " + ", ".join(missing))
    if not record["stages"]:
        stops.append("the record has no stage")
    if changed:
        stops.append(f"{len(changed)} shipped files changed after the round, for example {changed[0]}: measure again")
    accepted = {entry["stage"] for entry in record.get("accepted", []) if entry.get("lead")}
    for stage in record["stages"]:
        for miss in misses(stage):
            line = f"{stage['name']} ({stage['settings']}): {miss}"
            only_noted = STRESS.search(stage["name"]) or stage["name"] in accepted
            (notes if only_noted else stops).append(line)
    return stops, notes


def check(version):
    """Print the verdict and return the exit code."""
    path = RECORDS / f"{version}.json"
    if not path.exists():
        print(f"STOP: no performance round for {version}. Run the round of the run-package skill"
              f' ("Performance and size"), then `perf_gate.py record {version} <client log>`.')
        return 1
    record = json.loads(path.read_text(encoding="utf-8"))
    stops, notes = problems(record, changed_since(record["commit"]))
    for line in notes:
        print("noted:", line)
    for line in stops:
        print("STOP:", line)
    if not stops:
        print(f"OK: {version} holds the limits in {len(record['stages'])} stages, slowest"
              f" {min(stage['fps'] for stage in record['stages']):.0f} fps")
    return 1 if stops else 0


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("mode", choices=("record", "check"))
    parser.add_argument("version")
    parser.add_argument("log", nargs="?", type=Path)
    parser.add_argument("--commit", default="HEAD", help="the commit that the round measured")
    args = parser.parse_args()
    if args.mode == "record":
        if args.log is None:
            parser.error("record needs the client log")
        log = args.log.read_text(encoding="utf-8", errors="replace")
        record = {"version": args.version, "commit": git("rev-parse", args.commit),
                  "tests": [test for test in TESTS if test in log], "accepted": [], "stages": stages_of(log)}
        RECORDS.mkdir(parents=True, exist_ok=True)
        (RECORDS / f"{args.version}.json").write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
    return check(args.version)


if __name__ == "__main__":
    sys.exit(main())
