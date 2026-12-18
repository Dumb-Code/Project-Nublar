# Pilot brief: catalogue Archie's Dinosaurs 1.0.9

Read this whole file before you start.

## The job

Build a full ledger of one part of Archie's Dinosaurs 1.0.9 (mod id `ec_ad`, Fabric, Minecraft 1.21.1, All Rights Reserved). One row per mechanic. This is a ledger, not a filter: every mechanic gets a row, good or bad, big or small. You do not judge it against Nublar's plan. A later step does that.

A mechanic is anything a player, a server operator, an artist or a developer of the mod would notice or use: a behaviour rule, a number, an item, a block, a recipe, an effect, a sound, an animation clip, a GUI part, a command, a config option, a data format, a performance technique, a tool. When one class holds five rules, write five rows. When a rule has numbers (ranges, chances, cooldowns in ticks, speeds, health, radii), put every number in the row.

## Where things are

- Decompiled mod: `/tmp/claude-0/s/241122579467/scratchpad/decomp/ec_ad-fabric-1.21.1-1.0.9/`. Paths in your manifest are relative to this folder. Vineflower output: method bodies are real, names come from the jar (Yarn intermediary names such as `class_1309` and `method_5773` are Minecraft classes and methods; name them by role where you can tell it).
- Astemir models and clips (group E): the binary `.astemirmodel` files are unpacked to `/tmp/claude-0/s/241122579467/scratchpad/extract/ec_ad_models/<name>/model.json`, and every model and `.astemiranim` file is summarised in `/tmp/claude-0/s/241122579467/scratchpad/extract/ec_ad_models_summary.md` (bones, locators, every clip with length, loop, channels, key count, Molang). Read the summary in full. Open a `model.json` or `.astemiranim` only to check a detail. In the Source column, cite the original asset path from your manifest.
- Astemir Re-Lib 1.5.3 (the library Archie's runs on), decompiled: `/tmp/claude-0/s/241122579467/scratchpad/decomp/astemirlib_re-1.21.1-fabric-1.5.3-SNAPSHOT/`. Open it only to understand a call Archie's makes. Do not catalogue it.
- The earlier research on Archie's 1.0.8 is in `research_notes/Archies Dinosaurs and Astemir Re-Lib/` and `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. Do not read it before you finish your ledger: catalogue from the code, so the later comparison shows what the old research missed.

## Your files

- Your manifest: `research_notes/Older mod research audit/pilot_archies/manifests/<GROUP>.txt`. Every path in it must end up in your ledger, either in a row's Source column or in the Plumbing list.
- Write your ledger to `research_notes/Older mod research audit/pilot_archies/ledger/<GROUP>.md`. Write it in parts as you go (append), so work is not lost.

## Ledger format

```
# Group <GROUP>: <title>

| ID | Mechanic | Kind | Source | Numbers and conditions |
|---|---|---|---|---|
| <GROUP>-001 | **Short name.** One or two sentences: what happens, to whom, when. | behaviour | path/to/File.java:120-145; path/to/other.json | 0.25 chance per tick when ...; cooldown 200 ticks |
```

- ID: your group letter and a three-digit number, in order.
- Kind: one of behaviour, number, item, block, recipe, effect, sound, animation, particle, GUI, command, config, data format, performance, networking, world generation, advancement, loot, tag, art asset, tool, other.
- Source: every file the mechanic comes from, as a path from your manifest, with line numbers for code. Separate paths with `; `. A folder of textures or sounds may be cited as the folder path ending in `/` (for example `assets/ec_ad/textures/entity/coralosaur/`), and that covers every file in it.
- Keep `|` out of cells (write "or").

After the table, add:

```
## Plumbing

- path/in/manifest — why it holds no mechanic (registration boilerplate, generated code, a translation of en_us, empty marker class)

## Not read in full

- path — why (or "none")

## Notes for the verdict step

Anything odd: dead code, a rule that contradicts another, a clip that no code plays, a config option that does nothing.
```

## Rules

- Read every file in your manifest in full. Never skim. If a file is too long to read at once, read it in parts. List any file you did not read in full, with the reason. The controller checks this.
- Translations: read the `en_us` file in full. Other languages go in Plumbing as "translation of en_us" unless they hold keys `en_us` lacks; then catalogue those keys.
- Binary files (`.png`, `.ogg`, `.nbt`): do not open them. Cover them with folder rows that say what the folder holds (how many files, which mob or block), or list them in Plumbing.
- Do not edit any file outside your ledger. Do not commit. Do not touch `docs/plan/`.
- When your ledger is done, reply with: rows written, files in manifest, files cited, files in Plumbing, files not read in full, and the three mechanics you think most worth a look.
