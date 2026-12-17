# Handoff: the older mod research audit

Written 2026-12-17 by the cloud session "Book of Dragons D14-D21 catalogue" for a fresh session, on this account or another. Everything that session learned is here or in the files this brief names. Read this whole file before you act.

## 1. The job, in the lead's words

The lead ordered this after the Book of Dragons research. He asked how much was left out of all the other research, and wants "the same ledger audit for every earlier mod research report", with the rulings judged on merit too ("target the rulings too").

His rules for this audit (2026-12-17), quoted closely. They win over anything else in this brief.

1. "You can use subagents just not fucking Fable, use the right model + effort." Also: "If you don't need Opus High don't resort to it." Use Codex where it fits.
2. "I want actual code solutions as well where possible, if you need to/can just take code from the sources you look into and make sure we modify it enough irrespective of whether we can just outright copy it."
3. "Do not attempt to omit anything, I'm being serious here, it's your job to actually ensure that you give everything a fair shake and analyze the code, sources, games, wikis, research papers, mods, datapacks, bedrock addons, whatever."
   - "Make sure you mark stuff that isn't worth/not a good fit instead of rashly omitting them outright."
4. "Your ultimate mission is to save us as much time and effort for each package and improving the actual functionality, optimization, performance, design, look, feel, gameplay loop & process, rewards, progression, AI, animations, technology, and mechanics of this mod (this is not the exhaustive list...)."
   - "To close all gaps, make this the most robust and well made minecraft java mod possible within the context of what this mod aims to achieve."
   - "Players do not care or have qualms about how the code came about, what they want is a highly performant, enjoyable, intuitive, engaging, pleasing gameplay experience where they build the Jurassic Park of their dreams."
5. "I do not want to come back and find out that you omitted a huge chunk of your research or didn't do it and only gave me findings based off of a tiny miniscule of your scope."
6. "Once you're done, let's go through the open decisions 1 by 1 AskUserQuestion."

He also said: "Not yet" to starting the audit from the first session, and "I don't want anything missed" for this brief.

### What rule 2 means for licensed code

- **Permissive license** (CC0, MIT, Apache-2.0, BSD): copy the code and adapt it to Nublar. Keep the license notice where the license asks for it.
- **LGPL, GPL or MPL:** Nublar itself is CC0-1.0 (`LICENSE`, `gradle.properties`), so copyleft code cannot be pasted in. Write Nublar's own implementation, as for All Rights Reserved.
- **All Rights Reserved, custom or no license:** read the code to learn how the mechanic works, then write Nublar's own implementation. Do not copy the code and reshape it to hide the source: that is still a copy. Every design says which of these three applies.

The lead was not told "no" here. He was told that this is how the code gets written, and he did not object. Give the license on every design.

## 2. Hard lessons from earlier sessions

- **Never launch agents without the lead's go.** On 2026-12-09 a cloud session started 25 Fable agents on work the lead had not asked for. It cost about $70, and only one agent finished. The lead was furious. Give the plan, the model per job and the cost before every fan-out, and wait for his yes.
- **"Full" means a ledger, not a filter.** The first Book of Dragons paper judged 175 of 5,092 mechanics (3 %). The lead found it by asking about physics and grab. Every mechanic gets a row.
- **Agents skim unless they are checked.** In the inventory, one Sonnet agent skimmed 12 of its 13 notes and said so; sent back, its full read added 44 sources (159 to 203). Every agent must say which files it did not read in full. A coverage script must prove every file maps to a row.
- **Decision numbers clash across branches.** The Book of Dragons fold-in first took D546 to D649, which other unmerged branches already used, and had to move everything to D700 to D803. Before you assign any D-number, read the register on every branch (`git branch -a`) and take a free block above the highest number in use anywhere.
- **Estimates must come from token counts.** The first session guessed per-file rates and told the lead $8,400 to $9,200. Worked out from tokens it is about $2,500. The lead called the first figure inflated. Measure on the pilot before you quote again.
- **Encrypted mod assets stay locked.** The Book of Dragons model and rig files were encrypted and stayed closed. Never break encryption on a mod's files.
- **Mod research ends in designs, not only specs.** Each design gives the detail a task plan needs.
- **The lead reviews plan edits in parts**, each change shown as "Was" and "Now" text, and answers decisions one at a time.
- **Four faults in Nublar's own code**, found during the Book of Dragons research, wait for M2. The lead: "those need to wait for M2, and the herd code may not be relevant or the best design." Do not file or fix them: the entity tag folder name (`entity_types` against `entity_type`), the herd fallback queue cost, the stuck timer after a fallback path, and the cooldown after a cancelled leader contest.

## 3. What is done

On branch `claude/upbeat-knuth-xqj7ub` (pushed). Fetch it: `git fetch origin claude/upbeat-knuth-xqj7ub`. Its base is an old copy of `m1/fossil-to-egg`, so take its files, not its history:
`git checkout origin/claude/upbeat-knuth-xqj7ub -- "research_notes/Older mod research audit" docs/superpowers/handoffs/2026-12-17-older-mod-research-audit-handoff.md`

`research_notes/Older mod research audit/`:
- `00_inventory.md`: the inventory summary, the scope choices, cost by wave, the corrected estimate, blockers.
- `sources.csv`: 1,109 sources, one row each: name, kind, role, surveys citing it, how deeply the old research engaged (source_read, docs_read, described, named_only), code files, size tier, license, repo, Modrinth project, version, links, notes, other names.
- `split_rows.csv`: rows that named several mods, split into single mods and resolved on Modrinth.
- `curseforge_sizes.json`: sources found and sized through CurseForge.
- `decompile_queue.md`: four jars with no public source.
- `inventory_data/source_lists/A.jsonl` to `F.jsonl`: the six agents' raw lists (1,399 rows before merging).
- `inventory_data/sources_merged.json`, `repo_sizes.json`, `mod_sizes.json`, `repos_keep.json`, `resolve2.json`, `resolve3.json`: merge and size data.
- `inventory_data/scripts/`: the scripts that built all of this (`urls.py`, `merge.py`, `size_mods.py`, `fix_jars.py`, `cf_size.py`, `resolve2.py`) and the brief the listing agents followed.

### The inventory in numbers

- 1,109 sources: 993 to audit, 67 tools, 35 platform code (vanilla, NeoForge, Forge, Fabric API, source mirrors: reference only), 14 Nublar's own code and assets (the baseline, not a source).
- Sources to audit: 377 code sources (mods, libraries, repos, data packs, resource packs, Bedrock add-ons, modpacks), 131 papers, 129 articles, 68 wikis (with the Game Dev Guide), 67 videos, 60 games, 37 books, 34 talks, 33 forum threads, 57 other.
- Code: about 127,000 source files. The 14 largest hold 49,000: Prehistoric Nature (13,021), GraalJS, ReplayMod, Create Fly, Cobblemon, Mekanism, JEI, Create, Create Fabric, Twilight Forest, Tinkers' Construct, Flashback, Refined Storage 2, Prehistoric Fauna.
- 162 sources are cited by two or more surveys. Most cited: GeckoLib, SmartBrainLib, Mowzie's Mobs, Alex's Caves, Fossils and Archeology Revival, Ice and Fire, Alex's Mobs, Citadel, AzureLib.
- Licenses of the code sources: MIT 70, All Rights Reserved 46, LGPL-3.0 46, GPL-3.0 20, Apache-2.0 7, unknown 134.
- About 85 names have no code: developer libraries (JUnit, MixinExtras, ArchUnit, Fabric Loom), Bedrock add-ons, algorithms (ORCA, RVO2, Recast), lost or closed mods (JurassiCraft 3, Jurassic World Reborn II, the NecroCrab dinosaurs), resource packs. Audit them from their pages and docs.

### Source facts already checked

- Mowzie's Mobs: use `BobMowzie/MowziesMobs-Public` (the lead confirmed it). `BobMowzie/MowziesMobs` asks for a login.
- Twilight Forest: `TeamTwilight/twilightforest` (the org was renamed).
- Naturalist: no public source (`crispytwig/Naturalist` and `Starfish-Studios/Naturalist` ask for a login; Modrinth lists no source link, custom license). Only the 1.19 archive `starfish-studios/naturalist-archive` is public. Decompile the jar.
- Unusual Prehistory 2: no public source, All Rights Reserved. Decompile the jar. Its sister mod Sinew is public and MIT.
- The old GitLab copy of Nublar (`gitlab.com/dumbcodemc/ProjectNublar`) is not needed: `Dumb-Code/ProjectNublar` on GitHub has the code. The lead did not want time spent on GitLab.
- Ice and Fire CE: `IAFEnvoy/IceAndFire-CE`. Better Villages has no source in its repo. Cobblemon has no 26.2 branch. Animal Feeding Trough 26.2 dropped Architectury API. Vanilla Refresh is a data pack with no classes.

### Jars to decompile

The controller decompiles these itself at the start (Vineflower or another decompiler; do not commit the output or the jars):

| Mod | Version | Loader | Classes | License | Jar |
| --- | --- | --- | --- | --- | --- |
| Naturalist | 2.0.7+1.21.1 | NeoForge | 538 | Custom | https://cdn.modrinth.com/data/F8BQNPWX/versions/9Yn8ig4c/naturalist-2.0.7-neoforge-1.21.1.jar |
| Unusual Prehistory 2 | 2.0.0-beta3 (1.21.1) | NeoForge | 92 | All Rights Reserved | https://cdn.modrinth.com/data/KwCqEdeN/versions/rK3pXSWK/Unusual-Prehistory-2-1.21.1-2.0.0-beta3.jar |
| Archie's Dinosaurs (ec_ad) | 1.0.9 (1.21.1) | Fabric | 540 | All Rights Reserved | Lead's upload of 2026-12-17: `ec_ad-fabric-1.21.1-1.0.9.jar`. Ask him for it if it is not on the machine |
| Astemir Re-Lib | 1.5.3-SNAPSHOT (1.21.1) | Fabric | 977 | CC0-1.0 | Lead's upload: `astemirlib_re-1.21.1-fabric-1.5.3-SNAPSHOT.jar` |

The earlier Archie's research read 1.0.8 and Astemir Re-Lib 1.2.988. Audit the new versions and note what changed.

### Getting sources

- **GitHub:** public repos clone anonymously. A tree-only clone counts files fast: `git clone --depth 1 --filter=blob:none --no-checkout <url>`. For a full read: `git clone --depth 1`.
- **Modrinth:** `api.modrinth.com/v2/search`, `/project/<slug>`, `/project/<slug>/version`. The CDN does not support suffix byte ranges (`bytes=-N`); use explicit ranges or download the jar.
- **CurseForge:** in a cloud container, www.curseforge.com and api.curseforge.com refuse. `api.cfwidget.com/minecraft/<mc-mods|texture-packs|data-packs>/<slug>` lists a project's files without a key, and `https://edge.forgecdn.net/files/<id first 4 digits>/<rest of id without leading zeros>/<filename>` serves the jar. On the lead's PC the site may simply work.
- **Videos:** the earlier research cut frames with ffmpeg. No video downloader was installed in the cloud container; installing one needs the lead's yes (AGENTS.md: stop before an install).
- **Books and paywalled talks:** audit what is public (summaries, slides, reviews) and mark the row as such.

## 4. Scope, as the lead chose it on 2026-12-17

- **Three waves, with a stop and a report to the lead after each.** A source goes to the earliest wave of any survey that cites it. Check the boundary again when a wave starts.
  1. **Dinosaur, creature and prehistoric mods, with the animation and AI libraries.** Surveys: Archie's Dinosaurs and Astemir Re-Lib; GeckoLib creature animation survey; Animation resources and tools for Beta; Ice and Fire CE and Jupiter review; JurassiCraft 3 survey; Sinew and Unusual Prehistory 2 review; Entity AI and behaviour comparison; Dinosaur AI and pathfinding plan changes; Multipart entity hitbox systems (and the STE-MC version); Multipart hitbox hybrid design (and its review); CHAOS branch IK audit; Ender dragon part placement; Proposed new dinosaur animations; AzureLib reference review; Reference mod survey for Beta. About 202 code sources (65,453 files, plus 16,278 at subsystem level) and 392 non-code sources.
  2. **Park systems.** Surveys: Optimization and tech mod survey for Beta; Fence parity 1.12.2; Mod catalogue for Beta; Deferred and ruled-out items review. About 121 code sources (38,683 files) and 18 non-code sources.
  3. **The rest.** Surveys: Minecraft art animation VFX code practice; Recrafted visual and sound overhaul for Beta; the sources only in section 12 of `docs/codebase-analysis.md`. About 54 code sources (6,642 files) and 205 non-code sources. The Game Dev Guide concepts pages (https://kevintngo.github.io/game-dev-guide/concepts/, added by the lead 2026-12-17) are checked against every package; read them in wave 1, since they touch every system.
- **Left out of the audit, on purpose:** Book of Dragons and FAUNA Engine (its audit is done), and the folders that are not mod research: Agent art tooling, Agent tooling for token savings, Agent quality rules beyond Minecraft, Gemini seat, Animation clip references, Wound decals.
- **Subsystem level** for four big sources outside the mod's domain: GraalJS, ReplayMod, Flashback and JEI. Read their structure and key classes; one row per subsystem, with a verdict; drill in where a subsystem looks useful. Nothing is dropped.
- **Read each shared source once.** One ledger per source, read in full, then check every survey that cites it against that ledger. Split a big mod across readers by system (AI, animation, hitboxes, world, items, GUI and so on), never by survey. Read Create once and only diff its forks (Create Fly, Create Fabric).
- **New sources for gaps**, package by package, after each wave's catalogue: games (park builders and dinosaur games), mods the old research missed, data packs, Bedrock add-ons, papers, talks. Cap the search; give the lead its cost first.

## 5. The procedure

### Step 0: set up (the lead's start of this session is the go for step 0 and the pilot only)

1. Check out `m1/fossil-to-egg` at its newest commit. Read `CLAUDE.md`, `AGENTS.md`, `docs/java-best-practices.md` and `.agents/skills/run-package/SKILL.md` (models, Codex launcher, agent types).
2. Bring in the inventory files (section 3).
3. Find the newest plan: the highest decision number in `docs/plan/engineering-backlog.md` on every branch, and the package list in `docs/project-plan.md`. Book of Dragons is D700 to D803; later work went higher (D886 was seen on 2026-12-17). If the `m1/fossil-to-egg` you can see does not hold D700 to D803 (the Book of Dragons fold-in, commits `9f29459e`, `523ec568`, `3f268060`, `b84a3058`, `cfe70b06`), the lead's newest work is not pushed: stop and ask him to push it. Verdicts written against an old plan mark things missing that the plan already has.
4. Read the Book of Dragons outputs as the model for depth and format: `reports/Book of Dragons and FAUNA Engine for the plan.md`, `...systems.md`, `...designs.md`, the notes in `research_notes/Book of Dragons and FAUNA Engine/`, and section 12.9 of `docs/codebase-analysis.md`.
5. Refresh the inventory against the newest branch: rerun `merge.py` and the size scripts if any research notes changed after 2026-12-09.
6. Decompile the four jars in the queue.

### Step 1: pilot

Catalogue Archie's Dinosaurs 1.0.9 (540 classes) with the wave 1 setup. Measure from the session's usage: tokens and cost of the cataloguer, number of mechanic rows, rows per file, review time. Work out wave 1 from the measured numbers and give the lead: rows found, what the old research missed in Archie's, the measured cost and the projected cost of wave 1. Stop for his go.

### Step 2: each wave

1. **Catalogue every source in the wave.** One row per mechanic. A mechanic is anything a player, a server operator, an artist or a developer of the mod would notice or use: behaviour rules, numbers, items, blocks, recipes, effects, sounds, animations, GUI, commands, config options, data formats, performance techniques, tools. For a non-code source, a mechanic is each design idea, rule, number or technique it describes.
2. **Coverage check by script.** Every source file (class, data file, asset group) and every wiki page maps to at least one row, or to a "plumbing" tag (registration boilerplate, generated code). A source is done only when its check passes. Give the counts per source: files, files covered, rows.
3. **Coverage review.** A different model re-reads a 10 % sample of each source's files and flags missed mechanics. Over 2 % missed: the cataloguer goes back over that source.
4. **Verdicts against the plan.** Each row gets one verdict:
   - **in plan:** the plan already has it. Give the D-number or backlog line.
   - **improves plan:** it makes a rule the plan has better. No decision needed. It becomes a backlog line or a test line of its package.
   - **decision:** it changes or adds something the lead must decide.
   - **later:** good, for a later package. Name the package.
   - **waits for art:** needs art that does not exist.
   - **not a fit:** with the reason (wrong game loop, performance cost, worse than the plan, out of scope). Never drop it.
   - **plumbing:** not a mechanic.
5. **Re-judge the old rulings.** Every ruling in the wave's old reports (for Archie's: D487 to D499) is judged again on merit against the full ledger. Say which stand, which change, and why.
6. **Designs with code** for every "improves plan" and "decision" row, grouped into designs by package, as in the Book of Dragons designs (cited there as BD-1 to BD-39; use a new prefix, such as OA-1, and check it is free). Each design: the player-facing effect, the rule, the numbers, the config keys, the tests, the source and its license, and code.
   - Code targets Minecraft 26.2 and Nublar's architecture (common module, NeoForge and Fabric). Look up every game and loader class through the minecraft-modding MCP server; its answers are hints. Follow `docs/java-best-practices.md`. Put the code under `research_notes/Older mod research audit/code/<design id>/`, and say whether it was compiled.
7. **New sources for gaps**, for the wave's packages (cap and cost to the lead first).
8. **Report to the lead and stop.** Counts per source (files, rows, verdicts), what the old research missed, the decisions found, the designs, the cost so far. Wait for his go before the next wave.

### Step 3: after wave 3

1. The final reports: one paper per wave like `Book of Dragons and FAUNA Engine for the plan.md`, the full catalogue, the designs.
2. **The open decisions, one at a time, with AskUserQuestion.** One question per call. Each question stands on its own: the mechanic, where it comes from, what the plan says now, the options with your pick first, marked "(Recommended)". Record each answer in the lead's words.
3. **Fold into the plan, as for Book of Dragons:** draft the plan edits as edit lists per package, show them to the lead in parts as "Was" and "Now" text, apply after his yes, take a free block of D-numbers (section 2), and keep the plan status current by the "Plans" section of `CLAUDE.md` (task plans, `docs/project-plan.md`, the four claude.ai plan pages, the dashboards build). Add a section to `docs/codebase-analysis.md` section 12 in the shape of 12.8 and 12.9.

## 6. Models and efforts

The lead: no Fable; the right model and effort for each job; Opus on high only where the job needs it; Codex where it fits. Only the Claude and ChatGPT subscriptions; never an API key or paid credits. Name the model and the effort on every dispatch.

| Job | Model | Effort | Why |
| --- | --- | --- | --- |
| Controller (this session) | Opus 5.5 | medium | Coordinates, runs scripts, merges. The judgment-heavy jobs go to agents on their own effort |
| Decompile, clone, size, coverage maps, merges | Scripts run by the controller | | No model needed |
| Catalogue code, one row per mechanic (every file read) | Sonnet 5.5 | medium | The lead chose this on 2026-12-17 |
| Catalogue wikis, papers, articles, talks, forums, games through their wikis | Sonnet 5.5 | medium | Same pass on text |
| Subsystem pass: GraalJS, ReplayMod, Flashback, JEI | Sonnet 5.5 | low | Structure only, drill in where useful |
| Fetch pages, pull transcripts, cut video frames | Scripts; Haiku 5.5 on low only for plain page-to-text extraction | low | No judgment needed |
| Look at video frames for motion and animation detail | Sonnet 5.5 | medium | Vision with modest judgment. `gpt-6.1-terra` (Codex) on high as a second judge only for a disputed frame |
| Coverage review (10 % re-read) | Codex `gpt-6.2-sol` | high | A second vendor misses different things. Fallback: Opus 5.5 on medium |
| Verdicts against the plan | Opus 5.5 | medium | Needs the plan in mind; not deep reasoning |
| Re-judge the old rulings | Opus 5.5 | high | Merit calls that change decisions. Few, so cheap |
| Design text | Opus 5.5 | medium | |
| Code for a design | Codex `gpt-6.2-astra` | high | Through `tools/codex-launch/codex_launch.py`, with the minecraft-modding MCP. Fallback: Opus 5.5 on medium |
| Review of a design's code | Opus 5.5 | medium; high where the code touches save data, networking, threading or game and loader internals | The other vendor reviews |
| Review of design text | Codex `gpt-6.2-sol` | medium | The other vendor reviews |
| New-source search | Sonnet 5.5 | medium | |
| New-source judgment | Opus 5.5 | medium | |
| Plan edit lists | Opus 5.5 | medium | Docs work |
| Plan pages sync | Opus 5.5 | medium | Docs work, as `run-package` says |
| Decisions with the lead | Controller | | AskUserQuestion, one per call |

Codex runs through the launcher on the lead's PC (Windows paths and the TEMP and JAVA_HOME settings in `run-package`). In a session with no Codex, use the fallbacks named above.

Agent types: `nublar-builder` for agents that write files, `nublar-reviewer` for agents that only read and judge, `general-purpose` only for one that needs other tools (web fetch, claude.ai pages).

Rules for every subagent brief (from `CLAUDE.md`):
- One that explores Nublar's code: run `graphify query "<question>"` first when `graphify-out/graph.json` exists.
- One that writes or reviews Java: read `docs/java-best-practices.md` and apply it.
- One that ends in a commit: the plan status rule of `CLAUDE.md` ("Plans").
- Every cataloguer: read every assigned file in full; list any file not read in full; never skim.

## 7. Cost

Worked out from token counts (Sonnet 5.5 $2 in, $10 out, $0.10 cached per million tokens; Opus 5.5 $4, $20, $0.20). On the subscriptions this is usage, not a bill.

| Step | Estimate |
| --- | --- |
| Catalogue the code | about $800 |
| Non-code sources | about $600 |
| Designs with code | about $350 |
| Coverage review | about $150 |
| Rulings, new sources, coordination | about $600 |
| **All** | **about $2,500 (range $1,500 to $4,000)** |

By wave: about $1,400, $550 and $550. The pilot replaces these with measured numbers. Codex jobs move part of the cost to the ChatGPT subscription.

## 8. Context about the mod

- Project Nublar: a Minecraft Java mod for NeoForge and Fabric, ported to Minecraft 26.2. The player finds fossils, extracts and edits DNA, hatches dinosaurs and builds a park.
- Milestones (`docs/project-plan.md`): M0 port and foundation; M1 fossil to egg (packages F1.x, in work); M2 dinosaurs (F2.0 behaviour model, F2.1 species core, F2.2 appearance, F2.3 animation, sound and effects, F2.4 needs, F2.5 groups, F2.6 taming and player relations, F2.7 combat); M3 park (fences, power grid, feeders, recipes); M4 world and vehicles; Beta hardening; Release 1 (plants, five more species). Read the newest plan for the exact package list.
- The plan files: `docs/plan/feature-specs.md`, `docs/plan/engineering-backlog.md` (with the decisions register), `docs/plan/art-list.md`. Agents never edit `docs/plan/` themselves (AGENTS.md); they report edits, and the controller applies them after the lead's yes.
- Art: never make significant new art unasked, and never write code, tests or questions for an animation clip that does not exist (`CLAUDE.md`, `.claude/rules/`).
- The shared plan pages on claude.ai: "Project Nublar Development Plan", "Project Nublar Plan Tasks", "Project Nublar Art List", "Project Nublar: Codebase Analysis".

## 9. How the lead wants answers

- Plain, short sentences. Cut taglines, helper text and secondary labels.
- Facts with their source. Say plainly what was not checked or not done.
- Before adding complexity for an unlikely race or security edge case, explain what would go wrong, how likely it is and what it costs, in words a 10-year-old could follow, and wait for his OK.
- One question at a time with AskUserQuestion, your pick first.
- Never push to `m1/fossil-to-egg` or merge; the lead does both. A cloud session commits to its own assigned branch.

## 10. Paste this to start the new session

> Read `docs/superpowers/handoffs/2026-12-17-older-mod-research-audit-handoff.md` on branch `claude/upbeat-knuth-xqj7ub` (fetch it) and follow it. Work on `m1/fossil-to-egg`. Do step 0 and the pilot on Archie's Dinosaurs only, then report the measured cost and stop for my go.
