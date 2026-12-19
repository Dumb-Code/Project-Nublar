# Brief: catalogue Astemir Re-Lib 1.5.3

Read this whole file before you start.

## The job

Build a full ledger of one part of Astemir Re-Lib 1.5.3 (mod id `astemirlib_re`, Fabric, Minecraft 1.21.1, license CC0-1.0: Nublar may copy and adapt its code). It is the animation, model, particle, effect and world library that Archie's Dinosaurs runs on. One row per mechanic. This is a ledger, not a filter: every mechanic gets a row. You do not judge it against Nublar's plan; a later step does.

A mechanic is anything a player, a server operator, an artist or a developer of a mod built on the library would notice or use: a behaviour rule, a number, a data format and its fields, an animation or blending rule, a particle or effect feature, a shader feature, a command, a config option, a performance technique, a debugging tool, a public API. When one class holds five rules, write five rows. Put every number in the row (defaults, limits, ranges, ticks, speeds, sizes).

## Where things are

- Read the code from the Yarn-named copy: `/tmp/claude-0/s/241122579467/scratchpad/decomp_named/astemirlib_re-1.21.1-fabric-1.5.3-SNAPSHOT/`. Vanilla names there are real Yarn 1.21.1 names, and line numbers match the original. Paths in your manifest are relative to this folder. For an id still raw (`class_`, `method_`, `field_`), run `python3 -I "research_notes/Older mod research audit/pilot_archies/scripts/yarn_lookup.py" /tmp/claude-0/s/241122579467/scratchpad/yarn/mappings/mappings.tiny <ids...>`. Never guess a vanilla name.
- The two `.astemirmodel` files (vanilla steve and alex rigs) are unpacked and summarised in `/tmp/claude-0/s/241122579467/scratchpad/extract/astemir_models_summary.md`.
- Context, if useful: Archie's Dinosaurs uses this library; its ledger is `research_notes/Older mod research audit/pilot_archies/ledger/`. Do not read the old research on Astemir (`research_notes/Archies Dinosaurs and Astemir Re-Lib/`) before your ledger is done.

## Your files

- Manifest: `research_notes/Older mod research audit/wave1/astemir/manifests/<GROUP>.txt`. Every path must end up in a row's Source column or in the Plumbing list.
- Ledger: `research_notes/Older mod research audit/wave1/astemir/ledger/<GROUP>.md`. Write it in parts as you go (append), so a stop loses little.

## Ledger format

```
# Group <GROUP>: <title>

| ID | Mechanic | Kind | Source | Numbers and conditions |
|---|---|---|---|---|
| <GROUP>-001 | **Short name.** One or two sentences: what it does, for whom, when. | animation | path/File.java:120-145 | defaults, ranges, limits |
```

- ID: group letter and three digits, in order.
- Kind: behaviour, animation, particle, effect, shader, rendering, data format, codec, math, command, config, networking, performance, API, debugging, world, mixin, art asset, other.
- Source: every file the mechanic comes from, as a manifest path with exact line numbers (read with `cat -n` or the Read tool, never from a copy with lines stripped). Separate with `; `. A folder of PNG or OGG files may be cited as the folder path ending in `/`.
- Keep `|` out of cells.

After the table:

```
## Plumbing

- path — why it holds no mechanic

## Not read in full

- path — why (or "none")

## Notes for the verdict step

Dead code, contradictions, traps, anything a mod built on it should copy or avoid.
```

## Rules

- Read every manifest file in full. Never skim. Read long files in parts. List any file not read in full, with the reason.
- For a mixin, name the vanilla class and method it changes and what changes in game.
- Binary files: do not open; cover them with folder rows or Plumbing.
- Edit nothing outside your ledger. No commit. Never touch `docs/plan/`.
- Before reading Nublar's own code for any reason, run `graphify query "<question>"` first.
- When done, run `python3 -I "research_notes/Older mod research audit/pilot_archies/scripts/coverage.py" "research_notes/Older mod research audit/wave1/astemir" <GROUP>` and fix any missing file. Then reply with: rows written, files in manifest, files cited, files in Plumbing, files not read in full, and the three mechanics most worth a look.
