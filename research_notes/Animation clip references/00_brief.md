# Animation clip reference research: shared brief

Every research agent (Claude and Codex) reads this file first. Your own prompt names your workstream and your two output files.

## Goal

Project Nublar is a Minecraft dinosaur mod (GeckoLib 5, cuboid block-style models). In milestone M2 (feature F2.3), agents will author keyframe clips for six species: Tyrannosaurus, Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus. The clips still to make are in `00_inventory.md` (same folder; 156 open rows, 41 clip types). The lead wants each of those clips to have high-quality motion references, so that agent-made clips have good taste and do not look machine-made.

Your job: find the best public references for your source family, for every clip type in the inventory, and write them down so that a later agent can open the exact moment and copy its beats. Also collect behaviours that are NOT on the list and would make the animals feel more alive (see "Proposal candidates").

## What a good reference is

- It shows the motion clearly: whole body in frame, steady camera, side or three-quarter view is best, several seconds of continuous motion.
- It is the right animal or a good stand-in. Stand-ins: big theropod = T. rex or other large theropods, crocodilians and ground birds for behaviour; raptor = dromaeosaurs, cassowary, secretary bird, seriema, roadrunner, hawks on the ground; Dilophosaurus = mid-size theropods, frilled lizard for the frill; Triceratops = ceratopsians, rhino, bison, elephant; Brachiosaurus = sauropods, giraffe, elephant; Gallimimus = ornithomimids, ostrich, emu, rhea.
- It has weight, timing and personality worth copying: anticipation, overlap in tail and neck, settle, asymmetry, small secondary actions.
- Quality tier: **A** = clear view, expert-made or real animal, directly usable for timing. **B** = useful for the idea or one beat, view or quality is limited. **C** = idea only. Do not record anything below C. Quality over count: 8 strong records for a clip type beat 40 weak ones.
- Say when a famous source is poor reference (cuts too fast, dark, shaky, stylised wrong). That is a finding.

## Rules

- Public sources only: public videos, wikis, dev diaries, papers, open-source repositories. Official and fan uploads count the same: pick the upload that shows the moment best (whole animal, steady, uncut, bright). Fan uploads and compilations are often cut to show exactly one behaviour; search them as well as official channels, and say in `notes` when a record is a fan upload. No unpacking or reading of a commercial game's files. Minecraft and open-source mods and add-ons may be read as files.
- Never invent a URL, a title or a timestamp. Open every URL you record. A timestamp goes in a record only when you confirmed it (frames you looked at, a chapter list, a transcript or a description). Otherwise leave `start`/`end` null and say in `where_in_source` how to find the moment.
- Look at frames for your tier A records when the source is video. Tool: `python tools/anim-refs/grab.py <url> <start> <end> --name <ws>_<short>` (start/end in seconds or mm:ss, part under 60 s). It prints the path of a contact sheet PNG under `.cache/anim-refs/sheets/`; each frame carries its time in the source video. Open the PNG and read the beats and their times off it. Use `--fps 8` for fast actions. `yt-dlp "ytsearch5:<words>" --get-id --get-title --get-duration` searches YouTube without a browser; `yt-dlp --skip-download --print "%(chapters)s" <url>` and `--write-auto-subs` give chapters and transcripts. The cache folder is git-ignored: reference only, never commit or copy frames into the repository.
- Do not judge or audit the mod's own artist-made clips or models. Do not edit any file outside your two output files and `.cache/anim-refs/`. Do not edit `docs/plan/`, `.claude/`, `CLAUDE.md`, `AGENTS.md`. Do not commit, push or switch branches. Never use `git stash`.
- Do not repeat earlier research. Read these first and build on them; cite them instead of redoing them:
  - `research_notes/Animation resources and tools for Beta/06_movement_science.md` (gait science, speeds, footfall templates per species)
  - `research_notes/Animation resources and tools for Beta/08_live_animal_reference.md` (elephant, ostrich, rhino, giraffe walk and run reference)
  - `research_notes/Animation resources and tools for Beta/07_science_led_game_diaries.md` (Saurian, Prehistoric Kingdom, JWE, Path of Titans, The Isle, Prehistoric Planet making-of lessons)
  - `research_notes/Minecraft art animation VFX code practice/animation_clips.md` (vanilla style, 12 principles on blocky rigs)
  - `reports/Archies Dinosaurs reference guide for agents and artists.md` section 3 (attack timing, blends, idle variety)
  Walk and run cycles are already well covered there. Spend your effort on the other clip types.
- No licence, platform-policy or AI-disclosure material. No multiplayer notes. Keep to animation reference.
- If a search engine or site blocks you, try another route (yt-dlp search, another mirror of an official upload, the wiki). Report what you could not reach.

## Clip types (use these ids)

Priority 1 (Missing or Placeholder for most species): `guard_nest`, `hatch`, `yawn`, `sneeze`, `startled`, `limp`, `shake_body`, `call`, `sleep`, `turn` (turn in place), `idle` (standing idle, two variants), `jump`, `rest_idle` (lying idle), `sit`, `rest_down` (lie down), `get_up`, `scratch`, `death`.

Priority 2: `roar`, `threat_display` (raptor screech, T. rex snarl), `frill` (Dilophosaurus open and fold), `eat`, `ground_peck` (Gallimimus), `rear_feed` (Brachiosaurus stands on hind legs to reach leaves), `crouch_leap` (raptor), `curious` (head tilt), `injured_flinch`, `shake_head`, `sniff_ground`, `sniff_air`, `speak` (short vocal), `swim`, `stalk`, `sentry` (upright watch), `attack`, `drink`, `look`.

Priority 3 (covered already, only record an outstanding find): `walk`, `run`.

Any other behaviour: use `proposal:<short_name>`.

## Output 1: records (JSON Lines)

File `tools/anim-refs/refs/<workstream>.jsonl`, one JSON object per line, UTF-8, these keys:

```json
{"id": "films-jp1-rex-roar-01", "clip_types": ["roar"], "species": ["Tyrannosaurus"], "subject": "T. rex (animatronic + CG), adult",
 "family": "film", "source": "Jurassic Park (1993)", "title": "exact title of the page or video", "url": "https://...",
 "start": "1:12", "end": "1:20", "where_in_source": "main road attack, after the fence falls", "view": "three-quarter, low angle",
 "tier": "A", "verified": "frames",
 "beats": [{"t": 0.0, "what": "head lowers 15 deg, jaw closed (anticipation)"}, {"t": 0.5, "what": "head sweeps up and forward, jaw opens to about 50 deg"}, {"t": 2.8, "what": "jaw closes, head settles with one small overshoot"}],
 "take": "what to copy, in one or two sentences", "avoid": "what not to copy, or empty", "notes": "anything else, or empty"}
```

- `id`: `<workstream>-<source>-<subject>-<clip>-<nn>`, unique, lower case, hyphens.
- `species`: which of the six Nublar species this serves; a stand-in animal goes in `subject`. Use `["all"]` only when it truly serves all six.
- `family`: `film`, `series`, `documentary`, `game`, `minecraft`, `mod`, `bedrock_addon`, `datapack`, `paper`, `live_animal`, `fan_animation`, `craft` (animation technique source).
- `verified`: `frames` (you looked at frames of that moment), `transcript` (chapters, captions or description confirm it), `page` (a page you opened describes it), `file` (you read the animation file).
- `beats`: times in seconds from the start of the action, with what moves and roughly how far. Required for tier A video records and for `file` records (there: key times and peak rotations in degrees from the file). For B and C a one-line `take` is enough and `beats` may be `[]`.
- Re-timed video records (second pass, 2026-12-04) also carry `"action_start"`: the time in the source video where beat `t = 0` is (seconds or mm:ss, between `start` and `end`), and `"timing_checked": "<model>"`. In such a record every beat time was read off a contact sheet at 6 to 8 frames per second and is good to about 0.15 s. A video record without `timing_checked` has the right poses and order, but its times can be off by 0.5 s or more: read the frames yourself before you copy a time.
- For an open-source clip file: `url` is the file's permanent URL (with commit hash when you can), and add `"clip_name"` and `"length_s"`.

## Output 2: notes (Markdown)

File `research_notes/Animation clip references/<nn>_<workstream>.md`, at most about 300 lines:

1. **Best sources**: the 5 to 10 sources of your family that are worth an animator's time, one line each with why, and the ones that are overrated as reference.
2. **Per clip type**: for each clip type you found something for: the beats that good examples share (a timing pattern in seconds, what leads, what follows, how it settles), differences by body type (big theropod, small theropod, quadruped, sauropod), and the record ids to open first. This is the part the animation guide is built from, so write motion facts, not praise.
3. **Taste notes**: what separates the best work in your family from average work (specific and checkable: for example "the head arrives 3 to 5 frames before the body turns").
4. **Proposal candidates**: behaviours and small actions you saw that are not in the inventory and that would make the six species feel more alive. For each: name, which species, what it looks like (beats), where you saw it (record id or URL), and what would trigger it in game. Include transitions and variants (for example a second lie-down side, idle weight shifts, drinking look-ups) as well as whole new behaviours.
5. **Gaps**: clip types or species you found nothing good for, and what you could not reach.

State only what you checked. Mark an inference as an inference.

## Final message

End with a short report: record count per tier, clip types with no tier A record, and anything blocked.
