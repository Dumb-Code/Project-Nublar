# Older mod research audit: inventory

Inventory of every source that the earlier research used or named, built 2026-12-17 as step 1 of the audit the lead ordered. The audit is a full ledger of every mechanic in every source, with a verdict for each and code for what we take. This file sizes that job and estimates its cost. Nothing has been audited yet.

Files:
- `sources.csv`: all 1,108 sources, one row each: kind, role, which surveys cite it, how deeply the old research engaged with it, code size, license, repo or Modrinth project, version, links.
- `decompile_queue.md`: the jars with no public source.

## What was read

- The research notes and reports of the snapshot branch `m1/fossil-to-egg-xkt3c8` (2026-12-09): 17 research folders, 21 reports, and section 12 of `docs/codebase-analysis.md`.
- Left out as not mod research: Agent art tooling, Agent tooling for token savings, Agent quality rules, Gemini seat, Animation clip references, Wound decals. Book of Dragons is left out because its audit is done.
- Six Sonnet agents read every file in full and listed each source. A script merged the lists by name and link.
- Code size: every cited GitHub repo was tree-cloned and its files counted. Every mod with a Modrinth page had its jar's file list read (1.21.1 build where one exists). A jar class count is divided by 1.5 to compare it with a count of source files.

## Counts

| Role | Sources |
| --- | --- |
| Sources to audit | 992 |
| Tools (Blockbench, editors, capture tools) | 67 |
| Platform code (vanilla, NeoForge, Forge, Fabric API, source mirrors): reference only | 35 |
| Nublar's own code and assets: the baseline, not a source | 14 |
| **Total** | **1,108** |

Sources to audit, by kind: 377 code sources (mods, libraries, repos, data packs, resource packs, Bedrock add-ons, modpacks), 131 papers, 129 articles, 67 wikis, 67 videos, 60 games, 37 books, 34 talks, 33 forum threads, 57 other.

How deep the old research went, over all 1,108: source read 193, docs read or watched 399, described second-hand 249, named only 267.

### Overlap between surveys

162 sources are cited by two or more surveys. The most cited: GeckoLib, SmartBrainLib, Mowzie's Mobs, Alex's Caves, Fossils and Archeology Revival, Ice and Fire, Alex's Mobs, Citadel, AzureLib. Each source is read once, and every survey that cites it is checked against that one ledger.

### Code sources by size

| Tier | Source files | Sources | Files in total |
| --- | --- | --- | --- |
| XL | 1,500 and more | 14 | 49,150 |
| L | 500 to 1,499 | 54 | 42,210 |
| M | 100 to 499 | 77 | 19,811 |
| S | 1 to 99 | 97 | 3,184 |
| Data only | 0 classes | 19 | 0 |
| Size unknown | | 116 | about 17,300 at the median of 149 |
| **All** | | **377** | **about 131,700** |

XL sources: Prehistoric Nature (13,021), GraalJS (7,405), ReplayMod (4,599), Create Fly (3,174), Cobblemon (3,028), Mekanism (2,974), JEI (2,585), Create (2,016), Create Fabric (1,912), Twilight Forest (1,799), Tinkers' Construct (1,797), Flashback (1,689), Refined Storage 2 (1,639), Prehistoric Fauna (1,512).

Licenses of the code sources: MIT 70, All Rights Reserved 46, LGPL-3.0 46, GPL-3.0 20, Apache-2.0 7, others, unknown 134. Code under a permissive license can be copied and adapted with its notice. For All Rights Reserved or unknown code we write our own version of the mechanic.

## Cost estimate

API list prices: Sonnet 5.5 $2 in, $10 out, $0.10 cache read per million tokens. Opus 5.5 $4 in, $20 out, $0.20 cache read.

| Step | Model and effort | Basis | Estimate |
| --- | --- | --- | --- |
| Catalogue every code source, one row per mechanic | Sonnet, medium | about 131,700 files at about $0.02 a file | $2,650 |
| Coverage review: script maps every file to a row; reviewer re-reads a 10 % sample | Opus, high | | $550 |
| Re-judge the rulings of the old reports | Opus, high | about 1.7 M tokens of notes | $200 |
| Designs with code for what we take | Opus, high | about 180 designs at about $10 | $1,800 |
| Non-code sources: wikis, games through their wikis, papers, videos, talks, articles, books, forums | Sonnet, medium | 615 sources | $2,300 |
| Tools: feature pass | Sonnet, medium | 67 tools | $70 |
| New sources for gaps, package by package | Sonnet, then Opus | capped | $1,000 |
| Coordination, merging, reports | Opus | | $600 |
| **Total** | | | **about $9,200** |

Range: about $6,000 to $13,000. The design count and the depth of the wikis are the largest unknowns.

Ways to spend less, each the lead's call:
- Read Create once and only diff its forks (Create Fly, Create Fabric): saves about $100.
- Haiku 5.5 for the plain cataloguing pass: about $2,500 less, with a higher risk of missed mechanics.
- Run by priority: dinosaur and creature mods, then park systems, then the rest, with a stop after each.

## Scope chosen by the lead (2026-12-17)

- **Three waves, with a stop and a report after each.** A source goes to the earliest wave of any survey that cites it. The boundary is checked again when a wave starts.
  1. Dinosaur, creature and prehistoric mods, with the animation and AI libraries: the surveys on Archie's, GeckoLib, animation resources, Ice and Fire, JurassiCraft 3, Sinew and Unusual Prehistory 2, entity AI, dinosaur AI and pathfinding, multipart hitboxes, the CHAOS IK branch, Ender dragon parts, proposed animations, AzureLib and the reference mod survey.
  2. Park systems: the optimisation and tech mod survey, fence parity, the mod catalogue and the deferred items review.
  3. The rest: VFX code practice, the Recrafted overhaul, and section 12 of the analysis doc.
- **Sonnet medium** catalogues. **Opus high** does designs, code, coverage reviews and rulings.
- **Subsystem level** for four large sources outside the mod's domain: GraalJS, ReplayMod, Flashback and JEI. Every subsystem still gets a row and a verdict.

### Sources first sized after the scope talk

- **CurseForge:** the site and its official API refuse this container. `api.cfwidget.com` lists a project's files without a key, and `edge.forgecdn.net` serves the jar. 19 sources were found this way; 16 were sized (about 1,000 files).
- **Rows that named several mods** ("Sodium / Embeddium", "Alex's Mobs / Naturalist / ...") were split into single mods. That found 52 more mods not counted before: 11,704 files. The largest are Advent of Ascension, Distant Horizons, Jurassic Returned, Aether, Jurassic Additions, REI, Steam 'n' Rails, Luminous Nether, Prehistoric Legacy, Draconic Evolution, Ancient Golems and Apotheosis.
- **About 85 names are still without code.** Most are developer libraries (JUnit, MixinExtras, ArchUnit, Fabric Loom), Bedrock add-ons, algorithms (ORCA, RVO2, Recast), closed or lost mods (JurassiCraft 3, Jurassic World Reborn II, the NecroCrab dinosaurs) and resource packs. They are audited from their pages and docs.

### Cost by wave

| Wave | Code sources | Code files | Non-code sources | Estimate |
| --- | --- | --- | --- | --- |
| 1 | 202 | 65,453, plus 16,278 at subsystem level | 392 | about $4,750 |
| 2 | 121 | 38,683 | 18 | about $1,900 |
| 3 | 54 | 6,642 | 205 | about $1,750 |
| **All** | **377** | **about 127,000** | **615** | **about $8,400** |

The estimate holds the shares of the rulings ($200), the search for new sources ($1,000) and coordination ($600). It replaces the $9,200 above: the unsized mods came out smaller than the guess, and the subsystem pass saves about $330.

### Correction: the estimates above are too high (2026-12-17)

The per-unit rates above were guesses, not worked out from tokens. Worked out from tokens, the full audit costs about **$2,500**, range $1,500 to $4,000.

| Step | Token basis | Estimate |
| --- | --- | --- |
| Catalogue the code (Sonnet) | about 190 M tokens of code read once at about $2.50 per M, plus re-reads of cached context and about 20 M tokens of rows and reasoning at $10 per M | about $800 |
| Designs with code (Opus) | about 180 designs at $1.50 to $2.50 each | about $350 |
| Non-code sources (Sonnet) | a wiki of 100 pages is about 300 k tokens, a paper about 30 k | about $600 |
| Coverage review (Opus) | re-read a 10 % sample, about 19 M tokens | about $150 |
| Rulings, search for new sources, coordination | | about $600 |

By wave: about $1,400, $550 and $550. The largest unknowns are the number of mechanic rows and the amount of reasoning per row. A pilot on one mid-size mod measures both before wave 1 runs.

## Blockers

- **Plan baseline.** The cloud copy of the plan is from 2026-12-09 (decisions up to D541). The plan on the lead's PC goes up to D803 and later. One push of `m1/fossil-to-egg` from the PC is needed before verdicts are written.
- **Videos.** No video downloader is installed here, and downloads from YouTube are untested.
- **Books and some talks** are likely behind a paywall. They get what is public: summaries, slides, reviews.
