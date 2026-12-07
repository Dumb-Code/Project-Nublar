# Animation clip references

Run these commands from the repository root with Python 3.12. The tools read UTF-8 records from `tools/anim-refs/refs/*.jsonl`. The [shared brief](../../research_notes/Animation%20clip%20references/00_brief.md) defines the fields, species, tiers and clip IDs. Each tool reads a fresh snapshot. An unfinished JSON line at the end of a file can wait until the next run.

## Before you animate a clip

1. Look up the species and clip. Read the beats, take and avoid for the top two tier A records.

   ```sh
   python tools/anim-refs/lookup.py Tyrannosaurus roar --tier A
   ```

2. Grab those two video references. Run the following command once for each ID, replacing `RECORD_ID` with the ID from lookup.

   ```sh
   python tools/anim-refs/grab.py --ref RECORD_ID
   ```

3. Open both PNG paths printed by grab. Read the contact sheets from left to right. Frame labels show time in the source. Record beats use seconds from the start of the action. For a file reference, open its source link and read the named clip.

Grab uses Pillow, yt-dlp and ffmpeg. It needs both start and end. To select a different interval, replace `VIDEO_URL` with the source URL and supply two times. Use seconds, `mm:ss` or `h:mm:ss`. Keep the interval at or below 60 seconds. Choose a fresh name for a different interval, because grab reuses the cached clip by name.

```sh
python tools/anim-refs/grab.py VIDEO_URL 1:12 1:20 --name roar_detail --fps 8 --cols 6
```

`grab.py --ref` adds 1.5 s before and after the record's time range, draws 6 frames per second, and names the cached sheet a second reader used (`.cache/anim-refs/sheets/retime_<id>.png`) when it exists. If a download fails, use that cached sheet. The cache is local to this PC and git-ignored.

## Check the records

```sh
python tools/anim-refs/refs_check.py
python tools/anim-refs/refs_check.py --urls
```

The checker prints the filename and line for a record fault. It exits with code 1 on faults. URL checks use three workers. A YouTube check runs yt-dlp in simulation mode. Other sites receive a HEAD request and, on an HTTP error, a GET. Results last 24 hours in `.cache/anim-refs/url_status.json`. Lookup and the library builder report invalid records on standard error and use the valid records.

## Look up references and coverage

```sh
python tools/anim-refs/lookup.py Velociraptor jump
python tools/anim-refs/lookup.py Velociraptor jump --tier A --md
python tools/anim-refs/lookup.py --coverage
python tools/anim-refs/lookup.py --coverage --md
```

Lookup sorts by tier, then by trust (beat times re-read from frames, then a source check by a second model, then first-pass), then verification (frames, file, transcript, page). The title line of each record says which of these it has. Within a tie it puts a subject naming the requested dinosaur first. A stand-in can serve any species in its record. An `all` record serves all six.

Each coverage cell counts tier A and B records together. The list below the grid gives each open inventory row without a tier A match. The inventory includes two extra categories, `clip_set` and `tranquilised`. Use the brief's clip IDs or `proposal:<short_name>` when adding references.

## Build the library

```sh
python tools/anim-refs/build_library.py
```

Open [library/index.html](../../research_notes/Animation%20clip%20references/library/index.html) in a browser to filter the records. YouTube links start at the recorded whole second. [library/index.md](../../research_notes/Animation%20clip%20references/library/index.md) has the coverage grid and links to every clip page. A proposal such as `proposal:wing_fold` gets the Windows-safe filename `proposal-wing_fold.md`. Rerun the builder after the researchers add records.

## Measure the mod's clips

```sh
python tools/anim-refs/clip_stats.py
```

Open [the house numbers](../../research_notes/Animation%20clip%20references/01_house_numbers.md) for each rig tree and clip table. [house_numbers.json](house_numbers.json) includes the keyed bone names. Each bone's rotation, position and scale channels count separately. A pre/post pair counts as one key. The rotation peak is the largest absolute numeric axis value on any member of the named chain. String values are counted and skipped. The report marks lengths derived from the final transform key. A clip with no stated duration and no positive key time has no measured duration or keys per second.

## Refresh the inventory or run tests

After the Art list changes, refresh `inventory.json` and `00_inventory.md` with the existing inventory tool. Run the tests after changing a tool.

```sh
python tools/anim-refs/inventory.py
python -m unittest discover -s tools/anim-refs/tests -v
```
