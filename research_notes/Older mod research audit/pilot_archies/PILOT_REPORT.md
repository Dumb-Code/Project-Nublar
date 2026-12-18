# Pilot report: Archie's Dinosaurs 1.0.9

Step 0 and the pilot of the older mod research audit (handoff of 2026-12-17). Done 2026-12-17 and 2026-12-18 in a cloud session with no Codex: Claude models stood in for every Codex job.

## What was done

- Plan checked: `m1/fossil-to-egg` at `4e8bb3d7` holds the Book of Dragons fold-in and decisions up to D930.
- Four jars downloaded from Modrinth (class counts match the queue) and decompiled with Vineflower 1.12.0. Not committed.
- Archie's dinosaur models are `ASTEMIR-MODEL-1` files: not encrypted, a header, the embedded textures and a JSON block. `scripts/astemir_extract.py` unpacks them; `scripts/astemir_summarise.py` lists every bone, locator and clip (12.7 MB of keyframes to 139 KB).
- Yarn 1.21.1 mappings: `scripts/yarn_lookup.py` names an intermediary id; `scripts/yarn_rename_tree.py` writes a copy of the decompile with real names and the same line numbers (22,397 ids renamed).
- Catalogue: 9 Sonnet 5.5 agents (medium), split by system. `scripts/coverage.py` proves every one of the 1,495 files maps to a row or to Plumbing: PASS.
- Coverage review: 3 Opus 5.5 agents (medium) re-read a seeded 10 % sample (107 text files, `scripts/sample.py`).
- Fix passes: all 9 groups went back (7 were over 2 % missed or had wrong rows; 2 for wrong names).
- Verdicts: 2 Opus 5.5 agents (medium) against the plan files, mapped to package (board column, Plan Tasks row) and Art List section.
- Rulings D487 to D499 re-judged and the old research compared: 1 Opus 5.5 agent (high).

## Results

### Rows

| Group | What | Files | Rows |
|---|---|---:|---:|
| A | Entity core, AI, paths, projectiles | 59 | 96 |
| B | Archie, Sculkraptor, Sculksaur, Chorusoatl | 40 | 167 |
| C | Coralosaur, Lushsaur, Obsidiceratops, Therimoss | 19 | 117 |
| D | Client rendering, effects | 65 | 156 |
| E | Models, clips, particles, sounds, textures | 701 | 713 |
| F | Guidebook, screens, language | 67 | 117 |
| G | Blocks, eggs, items, weapons, armour | 74 | 122 |
| H | Recipes, advancements, loot, tags, worldgen | 371 | 266 |
| I | Mixins, networking, structures | 99 | 99 |
| **All** | | **1,495** | **1,853** |

### Coverage review (before the fix passes)

| Group | Sample files | Miss rate | Wrong rows |
|---|---:|---:|---:|
| A | 6 | 0 % | 3 |
| B | 4 | 12.5 % | 1 |
| C | 2 | 16.7 % | 7 |
| D | 7 | 0 % | 2 |
| E | 30 | 2.3 % (18 % counting 11 particle rows with values left out) | 5 |
| F | 5 | 27.3 % | 2 |
| G | 8 | 11.8 % | 1 |
| H | 35 | 0 % | 0 |
| I | 10 | 0 % | 4 |

Most wrong rows came from guessed Minecraft names (for example "slows players" for water breathing). The Yarn tools fixed this; the fix passes changed about 800 rows and added 103. The fixed ledgers were not reviewed a second time.

### Verdicts

| Verdict | Rows |
|---|---:|
| in plan | 359 |
| improves plan | 34 |
| decision | 15 |
| later | 304 |
| waits for art | 0 |
| not a fit | 1,070 |
| plumbing | 71 |

Files: `verdicts/A.md` to `I.md`, each with its list of "improves plan" and "decision" rows.

### Old rulings and the old research

- D487 to D499: all 13 stand. None rested on a wrong claim about Archie's. Four side claims in the old notes are wrong for 1.0.9 (teal light radius and shockwave force, owner UUID check, rider head yaw, hungry Obsidiceratops warning); none carried a ruling.
- Of the 374 useful rows (improves plan, decision, later, and rows tied to D487 to D499): covered 229, mentioned but not judged 129, missed 16. Only 11 of the 34 "improves plan" rows were covered: the old work did not look for vanilla 26.2 equivalents and did not check the assets as a whole.
- Details: `rulings_and_misses.md`.

## Measured cost

Token counts from every transcript, at API prices (Sonnet 5.5: $2 in, $10 out, $0.10 cached; Opus 5.5: $4, $20, $0.20; cache writes 1.25 times input). On the subscriptions this is usage, not a bill.

| Step | Cost |
|---|---:|
| Catalogue and fix passes (Sonnet medium) | $25.35 |
| Coverage review (Opus medium) | $5.10 |
| Verdicts (Opus medium) | $11.36 |
| Rulings and old research (Opus high) | $4.82 |
| Controller (Opus) | $11.40 |
| **Pilot** | **$58.03** |

Cataloguing code (groups A, B, C, D, F, G, I): $18.65 for 423 files, 1.85 MB, about $0.044 a file or $1.0 per 100 KB. Assets and data were far cheaper per file (E $0.008, H $0.002). Fix passes were about 30 % of the catalogue cost. The pilot hit the 5-hour usage limit twice.

Designs with code were not part of the pilot and are not measured.

## Wave 1 projection

From the measured numbers, scaled by the inventory's wave 1 size (202 code sources, 65,453 files, 16,278 more at subsystem level, 392 non-code sources):

| Step | Basis | Estimate |
|---|---|---:|
| Catalogue and fix passes | 65,453 files at $0.044 | about $2,900 |
| Subsystem pass | 16,278 files, Sonnet low, about a quarter of the rate | about $180 |
| Coverage review | 20 % of catalogue (pilot ratio) | about $580 |
| Verdicts | about 2 rows a code file, $0.006 a row | about $830 |
| Rulings and old research | about 17 surveys at about $5 | about $85 |
| Controller | about $3 a source over 202 sources | about $600 |
| Non-code sources | not measured: a guess | about $400 |
| **Wave 1, without designs** | | **about $5,500 (range $3,000 to $7,000)** |

The handoff estimated about $1,400 for wave 1. The measured rate is about four times that. Why the range is wide:

- File counts mix code with assets and generated files, which cost far less per file (H: $0.002). Wave 1 holds big repos with many such files (Prehistoric Nature, 13,021 files), so the low end is plausible.
- The Yarn-named decompile and the stricter brief should cut fix passes (30 % of the pilot catalogue cost).
- Public source repos need no decompile and have readable names, which helps; but most wave 1 code is not decompiled, so per-file density may differ from Archie's.

At the pilot's rate of use, wave 1 is about 90 times the pilot, so it would run into the 5-hour usage limit many times on this account.

## Left open

- The fixed ledgers had no second review.
- Some verdict plan links were found near a line, not by exact match (listed in the verdict agents' notes: backlog 4893, 7999, 8005, 8007, 873).
- Astemir Re-Lib 1.5.3 is decompiled but not catalogued (it is its own source in wave 1).
- Three values that differ from the old notes could be a 1.0.9 change or a 1.0.8 misread; telling needs the 1.0.8 jar.
- Inventory: "Fence and gate references" (42 files) and "Cage flatbed" (7 files) were added after the inventory and are not in it yet (wave 2 or later).
