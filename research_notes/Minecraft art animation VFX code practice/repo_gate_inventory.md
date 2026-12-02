# Repo gate inventory (read-only), 2026-12-01

Repo: `Project-Nublar`, branch `m1/fossil-to-egg`, HEAD `e106de8`. Method: file reads, `git ls-files`/`git grep`, read-only Python counts (scripts in the session scratchpad, none in the repo). Nothing was built or run.

Marks: [v] = read in a file or counted; [inf] = my inference.

## 1. Agent harness gates

**Hooks that the repo defines** (`.claude/settings.json`, untracked in git: `git status` shows `?? .claude/settings.json`) [v]:
- `PreToolUse` on `Bash|Grep`: `graphify.EXE hook-guard search`; on `Read|Glob`: `graphify.EXE hook-guard read` (timeout 10 s). They put a "run `graphify query` first" reminder into the session. They block nothing that I saw: the reminder text appeared as additional context on my own Bash calls. [v]
- `modelSettings.claude-opus-5-5.autoCompactWindow = 600000`. `enabledPlugins`: only `vercel@claude-plugins-official: false`. [v]
- No `Stop`, `PostToolUse`, `SubagentStop`, `SessionStart` or `UserPromptSubmit` hook in the repo. No permissions block. [v]
- `.claude/settings.local.json` (45 bytes of content): only `enabledPlugins` for `ui-ux-pro-max`. No hook, no permission. [v]
- `.claude/launch.json`: dev-server entries for the sound sheet and a footstep nudge server (Python `http.server`, ports 8765/8766). Not a gate. [v]

**User-global hooks** (`~/.claude/settings.json`; apply to every repo) [v]:
- `Notification` and `Stop`: both run `notify-input-needed.ps1` (a Windows toast when the last message asks a question). Async. It runs no build, test, lint or format step.
- `defaultMode: auto` in permissions.
- Plugin hooks: `superpowers` has only `SessionStart`. `tokeneconomizer` has `PostToolUse`/`Stop` hooks (te-hook) but is not in `enabledPlugins` (not enabled). I did not read what te-hook does.

**Answer: no Stop or PostToolUse hook runs a build, test, lint or format step.** [v]

**Git hooks:** `.git/hooks` holds only `*.sample` files; `git config core.hooksPath` is empty; no `.githooks` or `.husky` directory. [v] graphify installed no git hook there. (`CLAUDE.md` says "run `graphify update .` after modifying code": prose only.)

**Agent definitions** (`.claude/agents/`, tracked) [v]:
- `nublar-builder.md` (19 lines, 283 words): tools Read/Edit/Write/Grep/Glob/Bash/PowerShell/Skill/ToolSearch/Monitor/TaskStop + 18 `minecraft-modding` MCP lookups. Body: read CLAUDE.md; read `docs/java-best-practices.md` before Java; run `graphify query` first; look up game classes first; "compile after the change"; commit locally, never push; NEEDS_CONTEXT when unclear. All prose.
- `nublar-reviewer.md` (18 lines, 227 words): read-only tool set (no Edit/Write). Prose.

**Rules** (`.claude/rules/`, tracked, `paths:` front matter loads them when a covered file is read) [v]: `animations.md` (14 lines), `art-assets.md` (17), `gui.md` (15). All prose.

**Skills:** `.claude/skills/` (untracked): `design-to-motion`, `landing-page-design`, `ste-mc` (not Nublar gates). `.agents/skills/run-package/SKILL.md` (tracked, 122 lines, 2460 words). `AGENTS.md` (17 lines, 321 words, for Codex). `.codex/config.toml`: model `gpt-6.2-astra`, effort high, sandbox workspace-write. [v]

**run-package: what is enforced by a script versus prose** [v, file `.agents/skills/run-package/SKILL.md`]:
| Step | Mechanism |
| --- | --- |
| Controller on Opus, context under 200k, ledger, hand-off | prose (L8-L18) |
| Agent type per dispatch (`nublar-builder`/`nublar-reviewer`) | prose; the type's tool list is real enforcement (reviewer has no Edit/Write) |
| Model and effort per dispatch | prose; Codex model comes from `.codex/config.toml` |
| Sonnet runs full suite "both loaders, unit tests, GameTests, dedicated server, client GameTests" (L69) | prose; the commands exist in Gradle (section 2) |
| Fresh Opus reviews every task; `codex review --base`; Fable final review (L75-L80) | prose |
| Art: `python tools/art-check/sprite_sheet.py ...` before a model looks at a sprite (L59) | script exists; invoked by the agent on instruction (prose). Nothing calls it automatically |
| "No art with a failed check goes to the lead or into a commit" (L57) | prose. No script or hook blocks a commit |
| Client GameTest on hidden desktop (L100-L101) | script (`tools/client-gametest/run_on_hidden_desktop.py` + `run_client_gametest.cmd`); AGENTS.md forbids a direct `runClientGameTest` (prose) |
| Judge each screenshot (Fable + `codex exec gpt-6.1-terra -i`) (L102-L105) | prose, model calls |
| Golden pictures: `assertScreenshotEquals` template compare (L106) | code in 4 Fabric client tests (see section 2) |
| End: `python tools/agent-usage/session_usage.py` output in the decisions list (L113) | script, prose-invoked |
| Plan status in six places per task commit (CLAUDE.md "Plans") | prose; `tools/plan-tracker/build_*.py` generate JSON for an upload, run by hand |

**PR template** (`.github/PULL_REQUEST_TEMPLATE.md`): sections Summary, Work package, Acceptance table, Runs performed (Forge client, Fabric client, dedicated server, GameTest servers), Decisions for the lead. A form, not a gate. [v]

Status: Hooks that run build/test/lint/format: **Absent**. Git hooks: **Absent**. graphify PreToolUse guard: **Present** (reminder only). Agent/rule/skill prose gates: **Present**. Script-backed gates inside run-package: **Partly present** (3 scripts, all manually invoked).

## 2. Build-level gates

**Gradle** (root `build.gradle` 6 lines, `settings.gradle` 35, `gradle.properties` 53, `build-logic/src/main/groovy/multiloader-common.gradle` + `multiloader-loader.gradle`, `common/`, `fabric/`, `neoforge/`, `nublar-gui/` `build.gradle`) [v]:
- `grep -i` for spotless, checkstyle, errorprone/error_prone, nullaway, pmd, cpd, archunit, jacoco, pitest, licenser, `-Xlint`, `-Werror`, `compilerArgs`, `options.` over every `*.gradle`, `*.properties`, `*.toml` (outside `build/` and `.gradle/`): **no match**. All of these are Absent.
- `java { toolchain 25; withSourcesJar(); withJavadocJar() }` (`multiloader-common.gradle:11-14`). [inf] The javadoc jar means `javadoc` (default doclint) runs in `assemble`/`build`; I did not run it to confirm.
- Dependencies: JUnit Jupiter 5.10.2 only (`common/build.gradle:30-31`). `org.jetbrains:annotations:24.1.0` compileOnly (neoforge, nublar-gui).
- **Unit tests** (`common/build.gradle:40-56`): `useJUnitPlatform()`; an `afterSuite` guard prints counts and throws if zero tests ran; doc pages `docs/config-reference.md` and `docs/species-data-reference.md` are task inputs. Count: 92 test files, 746 `@Test`/`@ParameterizedTest` lines under `common/src/test`. [v]
- **Server GameTests**: 8 classes in `common/src/main/java/.../gametest/` (FossilGameTests 60 `GameTestHelper` refs, HerdGameTests 62, DinosaurSaveGameTests 17, MachineGameTests 12, DinosaurNeedGameTests 11) plus `neoforge/.../event/FossilPickupGameTest.java`; 83 `test_instance` JSON files tracked (generated data under `common/src/generated/resources/data/projectnublar/test_instance`). No `@GameTest` annotation: tests are registered through `GameTestInit`. [v]
  - Fabric: `fabric/build.gradle:43-56` `fabricApi.configureTests { enableGameTests = true; enableClientGameTests = true }`; Loom makes `check` depend on `runGameTest`, so `./gradlew build` runs it.
  - NeoForge: `neoforge/build.gradle:33-36` `gameTestServer` run; started by name (`./gradlew :neoforge:runGameTestServer`), not part of `check`.
- **Fabric client GameTests**: 11 classes in `fabric/src/main/java/.../clientgametest/` (+ `ClientGameTestSelection`, `ClientGameTestScreenshots`), listed under `fabric-client-gametest` in `fabric.mod.json:26`. Selection property `-PclientGameTests=...` (`fabric/build.gradle:63-68`). Run with `:fabric:runClientGameTest`; **not** in CI or `build`. `assertScreenshotEquals` (golden compare) is used in `ClientGameTestScreenshots.java:60`, `DnaLabelClientGameTest.java:217`, `FossilItemsTabClientGameTest.java:236`, `FossilPouchClientGameTest.java:578`; 34 template PNGs in `fabric/src/main/resources/templates/`. Other client tests only save screenshots for model judges. [v]
- **Resource-file unit tests that act as art/animation gates** (run in `:common:test` and CI) [v]:
  - `client/TextureFilesTest.java`: every PNG under `assets/projectnublar/textures` decodes with `ImageIO` (added after an empty pelvis PNG shipped for a year).
  - `api/fossil/FossilArtFilesTest.java:54-87`: fossil pouch sprite is 16x16, alpha only 0 or 255, at most 12 colours (`:76`), at least 60 opaque pixels, not byte-equal to vanilla bundle; amber layer is 16x16 with exactly 77 opaque / 179 transparent pixels (`:112-113`); three looks exist per piece; no "sauroped" spelling.
  - `client/OreLookFilesTest.java`: 18 blocks, 32 variants each, 4 opacity levels (15/43/72/100) with exact alpha scaling (`:136-156`), 216 copy files per piece family (`:174`). `OreSeamFilesTest`: models are full 16x16x16 cubes, UV `[0,0,16,16]`, culled faces. `PoorLookFilesTest`: 18 pieces have a poor look; break gap has alpha 0 (`:88`), two broken ends.
  - `client/DinosaurAnimationFilesTest.java:42-86`: every clip loads in GeckoLib 5 (`bakeGeckoLibAnimationsFile`), no rotation number over 720 degrees (`MAX_ROTATION_DEGREES`, `:39`).
  - `client/TriceratopsHornsTest`, `api/fossil/FossilOverlayTintTest`, `client/renderer/layer/DinoLayerTest`, `ShippedSpeciesFilesTest`, `PlacedFeatureFilesTest` etc. test code and data files.
- **CI** (`.github/workflows/build.yml`, only workflow) [v]: triggers `push` to `integration/1.20.1` and every `pull_request`. One job, ubuntu, Temurin 25, runs `./gradlew build :neoforge:runGameTestServer --no-daemon`, then uploads both loader jars. So CI runs: compile (both loaders + gui), `:common:test` (746 tests), Fabric server GameTests (via `check`), NeoForge server GameTests, javadoc/jars. It does **not** run client GameTests, any Python tool, any art check, or any lint. No concurrency guard, no matrix, no coverage upload. [inf] The `build` task reflects "unit tests run by `build`" per the CI comment at `build.yml:25-27`.

Status: Spotless/Checkstyle/Error Prone/NullAway/PMD/ArchUnit/JaCoCo/PIT/licenser/`-Xlint`/`-Werror`: **Absent**. Unit tests + zero-test guard: **Present**. Server GameTests both loaders: **Present**. Fabric client GameTests: **Present, not in CI**. Resource/art file tests: **Partly present** (specific files, not a general sprite rule set). CI: **Present** (build + tests + GameTests only).

## 3. Art check tooling (`tools/`)

Python files only, 5,125 lines, no `tests/`, no CI hook, no pre-commit. `git grep` finds no reference to any of them from code, Gradle or workflows. Only `.claude/rules/art-assets.md` path globs, `run-package` and docs mention `sprite_sheet.py`, `client-gametest`, `agent-usage`. [v]

| Tool | What it does / checks (exactly) | Thresholds | Invocation | Automatic? |
| --- | --- | --- | --- | --- |
| `tools/art-check/sprite_sheet.py` (102 lines) | Draws each sprite enlarged (nearest-neighbour, min short side 200 px, checker background) beside an optional reference, with measured facts: size, count of distinct RGB among alpha>0 pixels, % half-transparent (0<a<255), % empty, % pixels differing from reference (same size only). JSON to stdout. | **None.** The docstring says "measurements, not verdicts". No grid, palette, lone-pixel, outline or alpha-pass/fail rule | `python tools/art-check/sprite_sheet.py out.png a.png=ref.png` | No (run-package L59, prose) |
| `tools/dcm2bb/audit.py` (163) | Per converted .bbmodel: visible faces sampling empty texture; faces of different cubes sharing texels (not mirror twins); floating cubes (nearest-cube distance `d > 2.0`, `:137`); L/R pivot mirror; animators without bone / keyframes on missing bones / lost wrapper bones | alpha `> 8` counts as painted (`:84`); face region mean `< 0.05` empty (`:106`); `> 0.5 * ` overlap (`:90`) | `audit.py <report.json> [--detail x]` | No |
| `tools/dcm2bb/audit_uv.py` (149) | Per model: texels sampled by two cubes (vs. the .dcm), painted texels no face samples ("lost paint", by layer), one-sided flat cubes | alpha `> 8`; flag if painted `< 50` or lost `> 10 %` of painted (`:115`); layer listed if `> 0.4`; flat cube size `<= 0.06`; paint `>= 0.05` vs `< 0.01` on opposite face | `audit_uv.py <assets-root> [--only] [--json]` | No |
| `tools/dcm2bb/ingame_audit.py` (74), `ingame_zfight.py` (159), `uv_overlap.py` (35), `ingame_vs_artist.py` (53), `ingame_size.py` (23), `ingame_check.py` (248), `ingame_look.py` (186), `ingame_heads.py`, `head_shots.py`, `check_sheets.py` (151), `inspect_uv.py`, `mod_uvfix.py`, `mod_match.py`, `mod_compare.py`, `mod_replace.py`, `mod_subtree.py`, `fillbare.py`, `reproject.py`, `uv_fit.py`, `geofmt.py` | In-game geo vs layer textures: holes, lost layer paint, shared texels per sex (`ingame_audit`); coplanar overlapping same-facing faces = z-fight, with `--fix` to inflate (`ingame_zfight`, plane distance `< 0.004`, normal dot `> 0.9995`, paint `> 0.05`); cube-pair UV overlap (`uv_overlap`); world-space corner distance vs artist model; adult size in blocks vs target (`ingame_size`: Triceratops 3.0, Brachiosaurus 12.5, Dilophosaurus 3.0); old/new geo render sheets (needs Blockbench headless render) | as listed; mostly report-only | each takes `<repo-root>` or a geo path | No |
| `tools/dcm2bb/batch.py` (1,084 lines) | Converts DumbCode `.dcm` to .bbmodel + .geo.json; ports animations; writes a report | n/a (converter) | `batch.py <assets-root> [--only] [--report]` | No |
| `tools/dcm2bb/check-sheets/*.jpg` | 40 rendered comparison sheets (outputs) | n/a | n/a | n/a |
| `tools/clearance/measure_models.py` (48) | Prints adult model width/top/length in blocks for `ClearanceBox.MODEL_SIZES`; ignores cube rotations ("estimates") | none | `python tools/clearance/measure_models.py` | No |
| `tools/concept-render/dust_trail.py` (485) | Numpy rasteriser: draws a species with the `run` clip and the 4 dust sprites tinted 30 % paler; "concept only", no leg IK, "feet can hover" | none (renders) | `python tools/concept-render/dust_trail.py velociraptor grass loop` | No |
| `tools/client-gametest/run_on_hidden_desktop.py` (81) + `run_client_gametest.cmd` | Runs `gradlew :fabric:runClientGameTest --offline --no-daemon` on a hidden Windows desktop | n/a (runner) | per run-package L100 | No; hard-coded JDK path in the .cmd |
| `tools/gametest-templates/make_templates.py` (357) | Writes herd GameTest arena structure NBT files, fixed seed 20261012 | n/a | by hand | No |
| `tools/plan-tracker/build_tasks.py`, `build_art.py` | Build plan/art JSON from `status.json` for the claude.ai pages | n/a | by hand | No |
| `tools/agent-usage/session_usage.py` (143) | Token spend per session from local logs | weights 1/1.25/0.1/5 | by hand | No |

Not present in `tools/`: any frame-count, grid-alignment, palette, lone-pixel, outline, colour-count-threshold, hard-alpha, UV/texel-density, cube-size (multiple-of-N), animation loop-seam, rotation-jump, foot-slide check as a repo script. [v by `ls` and docstrings of all 30 scripts] The only hard-alpha and colour-count asserts in the repo are the pouch/amber/ore Java tests in section 2.

**Animation QA scripts that live outside the repo** [v]:
- Folder `C:\Users\kgumm\Documents\Minecraft Modding\Animation Work\gallimimus_drink\scripts\` (about 70 Blender-Python scripts) and `...\Animation Work\clip_check_proof\` (5 Bun/TypeScript files, 239 lines). Neither is in git. The repo mentions them only in `docs/superpowers/handoffs/2026-11-02-gallimimus-drink-clip-handoff.md` (lines 36-38, 50, 99, 106, 255-285) and in `research_notes/Animation resources and tools for Beta/03_clip_checker_proof.md` and `reports/Animation resources and tools for Beta.md:90`.
- `qa_clip.py` (39 lines, Blender `-b file.blend --python qa_clip.py -- [action] [step]`): runs `clipcheck.ClipCheck` over an action: **poke-through** (a part's corner sticking out through a face of a body cube inside that face's footprint, face joined at rest skipped, reported as increase over rest, in model px) for the 20 pairs in `clipcheck.py` (pubis/hips, neck1/chest, legs/hips ...), and **flap gap** (change of dewlap-to-throat distance vs rest). Header of `clipcheck.py` (96 lines).
- `crack_ids.py` (134 lines): renders neck+head cubes in unique flat colours from view L/R/FL/FR, finds crack pixels like `holes.py`, lists the cube pairs on both sides of each outline crack; also counts enclosed holes.
- `back_poke.py` (44 lines): how far neck1/neck2/throat1 rise above the chest cube's top face and out of its sides, beyond rest, in px, in the chest's own frame (written because `qa_clip.py` missed neck1 through the back).
- Also in that folder: `holes.py` (silhouette hole area in px^2, 5 views), `flicker.py` (per bone: direction reversals of the bone tail between consecutive frames when both steps `> 0.1 px`, plus max acceleration px/frame^2), `jitter.py` (head acceleration, median and top 8), `head_rigid.py`, `gap2d.py`, `cmp_keys.py` (export vs Blender within 0.3 deg), `crack_lib.py`, `keyposes4/5/6.py` (solvers).
- Handoff results table (L255-L268): holes 0.04 / cracks 0.60 px^2 max (rest 0.04 / 0.44); poke-through throat1 0.27 px, thighs 0.21 px (rest 0); flap 0.46 px max; flicker "at most 2 per bone, all intended beats"; head acceleration 0.53 px/frame^2. Those are **targets from one clip**, not thresholds in code. Handoff L121: `keyposes6.py` has a joint-face overhang threshold `FACE_T` 0.6 px.
- `clip_check_proof.ts` (Bun, uses the blockbench-mcp 1.10.1 headless pose code from the npx cache): per clip, foot slide in stance (least-squares line; "off a constant speed" px, "wrong-way slide" px), implied stance speed, **loop-end mismatch** (worst channel), legs-into-torso box overlap (flag `OVERLAP_DEPTH = 1.0 px`, `:21`), any-part overlap for cube pairs that were `> 0.5 px` apart at rest. It prints numbers; no pass/fail exit code.
- Both sets are written for the Gallimimus drink clip and Blender rig `rig3`; the Bun proof is rig-agnostic for `.bbmodel` plus an animation JSON.
- The Blockbench headless MCP tools `bbmodel_validate` and `bbmodel_validate_animations` are available to agents (tool list) but are not wired to anything in the repo. [inf; I did not run them]

Status: sprite facts sheet: **Present** (no thresholds, manual). Model/UV audits: **Present** (convert/audit scripts, manual, report-only). Sprite pass/fail checker (grid, palette, lone pixels, hard alpha): **Absent** as a script (only 3 Java tests on specific sprites). Animation QA in repo: **Absent** (one Java test: loads + 720-degree cap). Animation QA outside repo: **Partly present** (Blender scripts for one clip; Bun proof for loop end / foot slide / overlap), not automatic.

## 4. Rule files and their size

Counts by `wc -lw` [v]:
| File | Lines | Words |
| --- | --- | --- |
| `CLAUDE.md` (project) | 45 | 606 |
| `AGENTS.md` | 17 | 321 |
| `docs/java-best-practices.md` | 331 | 3,621 |
| `docs/minecraft-art-style-guide.md` | 167 | 2,287 |
| `.claude/rules/animations.md` | 14 | 69 |
| `.claude/rules/art-assets.md` | 17 | 300 |
| `.claude/rules/gui.md` | 15 | 120 |
| `.agents/skills/run-package/SKILL.md` | 122 | 2,460 |
| `.claude/agents/nublar-builder.md` | 19 | 283 |
| `.claude/agents/nublar-reviewer.md` | 18 | 227 |
| Total of these 10 | 765 | 10,294 |

The user's global `~/.claude/CLAUDE.md` is outside the repo and not counted.

**`docs/java-best-practices.md` classification.** I count 124 rule items (top-level bullets, numbered precedence items and the 10 table rows; the 7 "Sources" bullets and the table header excluded). My judgement calls are visible in the line numbers below, so they can be redone. Items are classed by their main point.

(a) Minecraft/NeoForge/Fabric/GeckoLib/SmartBrainLib- or project-specific: **30 items (24 %)**. Lines 9, 11, 13, 14 (precedence and process), 26-28 (`TODO(TAG)`, `Constants.LOG`), 34, 38 (deviations), 71 (DNAData naming), 112, 114, 116 (Entity/Mob constructor, ItemStack/BlockPos copies), 153 (Codec/StreamCodec), 165 (`@Nullable` Minecraft APIs), 199 (no parallel streams on Minecraft state), 209 (RandomSource, fastutil), 215 (`Services.load`), 218 (config values), 238 (`Constants.LOG`), 250, 255 (tick/render paths, entity removal, no static Level), 261 (game thread), 286-300 (all 6 SmartBrainLib behaviour rules), 313 (common code never references client classes).

(b) General Java knowledge that a strong model already has: **52 items (42 %)**. Lines 24, 73, 92, 94, 98, 103, 106, 109, 111, 119, 122, 124, 127, 131, 133, 138, 140, 142, 146, 148, 161, 167, 171, 173, 176, 184, 187, 189, 190, 193, 195, 204, 207, 223, 225, 232, 240, 242, 247, 253, 254, 265, 267, 270, 274, 277, 280, 304, 306, 307, 311, 315. These are Effective Java items (the file cites EJ numbers) on Optional, equals/hashCode, builders, threads, generics, streams, exceptions design.

(c) Formatting/naming/structure that a formatter or linter could enforce: **42 items (34 %)**. Lines 21-23, 25, 29, 30 (indent, continuation, line length, header, parentheses, Javadoc required); 44-58 (all 11 Formatting bullets: one statement per line, braces, K&R, empty catch, wrapping, spaces, blank lines, imports order/no wildcard, literals, modifier order, annotations); 63, 64, 67, 68, 70, 76 (naming); 80-82 (file/class layout); 87, 89, 95 (Javadoc form); 129, 144, 151 (utility-class constructor, no Cloneable, no finalizers); 159, 163 (method length, at most 4 parameters); 178, 179 (boolean return, no inner assignment); 183 (`@Override`); 201 (raw types); 212 (boxed `==`); 228, 234, 236 (throw/catch/throws `Exception`).

Section line ranges: Precedence 7-15; Conflicts table 17-30; Deviations 32-40; Formatting 42-59; Naming 61-76; Files 78-83; Comments 85-99; Classes 101-155 (22 items); Methods 157-179 (10); Language 181-219 (15); Exceptions 221-243 (9); Performance 245-257 (5); Threads 259-280 (7); SmartBrainLib 282-300 (6); Tests 302-307 (3); Design 309-315 (3).

Limits: the (a)/(b)/(c) split is my reading, not a tool result. Several items sit on a border (for example 159, 163 and 183 are lintable and also general). A different reader could move about 10 items.

Status: Prose rule files: **Present**. Same rules enforced by a tool: **Absent**.

## 5. Static sample of the Java code

Method: `git ls-files '*.java'` minus 8 files in `docs/samples/` (a herd-leader sample, not built). Python line counts and heuristic brace matching (scratchpad `jstats.py`, `dup.py`). Graphify was queried first ("largest classes and god nodes"); its answer was a mixed list of research-note nodes and test classes, so I used direct counting. Sampling limits: methods are found by a regex plus brace counting; Java `record` and class headers that end in `{` are also counted as methods (see below); text blocks and char literals containing braces can skew a count.

**Files and lines (463 files, 68,484 lines):**
| Module | Files | Lines |
| --- | --- | --- |
| common main | 300 | 44,684 |
| common test | 92 | 12,540 |
| fabric main | 23 | 4,539 |
| neoforge main | 24 | 2,770 |
| nublar-gui main | 16 | 3,023 |

**15 longest files (lines):** 2,029 `common/.../entity/dinosaur/Dinosaur.java`; 1,986 `common/.../gametest/HerdGameTests.java`; 1,504 `gametest/FossilGameTests.java`; 1,307 `ai/behavior/social/HerdMoveControl.java`; 1,061 `client/screen/SequencerScreen.java`; 1,053 `ai/behavior/social/DinoGroup.java`; 909 `block/api/fence/Connection.java`; 906 `nublar-gui/.../widget/FilteredSelectionWidget.java`; 804 `api/dinosaur/SpeciesData.java`; 731 `block/api/fence/BlockConnectableBase.java`; 727 `client/ModShapes.java`; 718 `test/.../DinoGroupTest.java`; 682 `ai/behavior/social/FollowFormation.java`; 646 `gametest/DinosaurSaveGameTests.java`; 638 `block/entity/SequencerBlockEntity.java`. The file rule says "well under 2000 lines" (`java-best-practices.md:80`); `Dinosaur.java` is 2,029. [v]

**15 longest methods (heuristic):** 204 `SequencerScreen.java:137 init`; 189 `neoforge/.../datagen/GeneDataProvider.java:44 getGeneData`; 131 `api/fossil/FossilTable.java:29` (a `record` header: counted as a method, so really a record body); 118 `client/CommonClientClass.java:50 registerLayerNames`; 117 `util/LineUtils.java:42 getBlocksInbetween`; 115 `ai/behavior/social/FollowFormation.java:408 graze`; 111 `network/c2s/UpdateEditInfoPacket.java:28` (record); 98 `HerdMoveControl.java:800 moveToward`; 97 `HerdLeading.java:152 travel`; 93 `api/fossil/FossilSet.java:20` (record); 88 `SequencerScreen.java:351 mouseClicked`; 88 `HerdMoveControl.java:910 evaluate`; 87 `gametest/FossilGameTests.java:444 aFullPouchSendsTheRestToTheInventory`; 87 `neoforge/.../ModLangProvider.java:41 addTranslations`; 85 `nublar-gui/.../DinoColorPickerWidget.java:46 init`. Of 4,368 matched blocks (methods, constructors and record headers): median 5 lines, 47 over 50 lines, 7 over 100 (including the 3 record headers). The rule says "about 10-20 lines" (`:159`). [v/inf]
- `FollowFormation.java:408 graze` has 6 parameters (rule `:163` says 4 or fewer). [v]

**Catch of broad exceptions:** `catch (Exception|Throwable|RuntimeException ...)`: 11 in the whole code base (re-checked with a per-line comment strip). Comment-only body: 1, `block/entity/BlockEntityElectricFence.java:77` (`catch (RuntimeException ignored)`, comment says invalid saved geometry is skipped so old worlds load; this fits the rule `java-best-practices.md:236-239`). Log-only: 1, `data/DietReloadListener.java:63` (`Constants.LOG.error`); `util/DinoAnimationLengths.java:82` logs a warning and falls back to defaults. Acting bodies (restore state then rethrow, or record a problem): 8 (`gametest/HerdGameTests.java:1059, 1739, 1788, 1845, 1867, 1947`; `test/.../DinosaurAnimationFilesTest.java:52`; `fabric/.../ClientGameTestScreenshots.java:64`). Completely empty catch blocks of any type (no comment, no body): **0**. `catch (Throwable`: none matched. (My first pass counted comment lines wrongly and showed 7 "empty"; the corrected figures are these.) [v]

**TODO/FIXME:** 63 `TODO`, 0 `FIXME`/`XXX`/`HACK`. All 63 follow `TODO(TAG)`: 50 `TODO(BUG)`, 13 `TODO(DEAD)`. Examples: `api/dinosaur/DinoData.java:238` (remove(EntityType) never matches), `block/ElectricFencePostBlock.java:100`, `block/entity/EggPrinterBlockEntity.java:139,164,303`, `block/api/multiblock/MultiEntityBlock.java:93` (DEAD). [v]

**Javadoc sample** (20 files, `random.seed(20261201)` over main files of 4 modules; counts `public` non-override, non-constructor, non-type methods whose preceding line is `*/`): **12 with, 33 without** (27 % documented). 9 of the 20 files had no such method. Per file (with/without): DinosaurFeederBlockEntity 2/3, ProcessorBlockEntity 2/4, EntityWidget 0/4, BorderedButton 0/11, BlockEntityElectricFencePole 0/7, ElectricFenceBlock 0/2, NublarFeatures 4/0, BodyFit 2/0, ProcessorRenderer 1/0, ModSoundProvider 1/0, FilterItem 0/1, LootFunctionInit 0/1. Limits: 45 methods is a small sample; the regex excludes methods with a `public static` generic return that spans lines; older files (fence, widgets) are old-port code, newer files (NublarFeatures, BodyFit) are documented. The rule is "required on every public method that is not an override" (`:30`, `:87`). [v]

**Client-only imports in common code outside a `client` package:** 4 import lines, all in one file: `common/src/main/java/.../block/api/geometry/RenderUtils.java:3-6` (`com.mojang.blaze3d.vertex.PoseStack`, `VertexConsumer`, `net.minecraft.client.gui.GuiGraphicsExtractor`, `net.minecraft.client.renderer.RenderPipelines`). `nublar-gui` and `common/.../client/**` are client by design. Rule at `java-best-practices.md:313` ("common code never references loader or client-only classes"). Limit: I did not check usage at runtime or for fully-qualified names without imports. [v]

**Static mutable state:** 94 non-final static fields in main code (regex; includes constants named in caps without `final`). Examples: `api/dinosaur/DinoData.java:432` `public static Codec<EntityInfo> CODEC` (not final); `api/gene/Genes.java:14-15` public static `CODEC` and `GENE_STORAGE` (a `Multimap`); `block/ElectricFencePostBlock.java:58` `private static boolean destroying`; `block/api/fence/BlockConnectableBase.java:60-61` `collidableClient/collidableServer`; `block/api/multiblock/MultiEntityBlock.java:50` `public static Map<BlockState, VoxelShape> SHAPES = new HashMap<>()`; `client/screen/SequencerScreen.java:70-76` seven non-final `Identifier` statics; volatile statics (OK per rule `:265`) at `api/fossil/FossilTable.java:33`, `config/NublarFeatures.java:35,38`, `data/DietReloadListener.java:39`. Additionally 15 `static final` mutable collections, e.g. `api/gene/GeneData.java:12` `HashMap`, `client/CommonClientClass.java:30,31,36`, `client/DinoTexture.java:17` `Set<UUID>`, `entity/.../GroupManager.java:34` `WeakHashMap<ServerLevel, GroupManager>`, `registry/EntityInit.java:37` public `List`. Rule `java-best-practices.md:68-69` says a mutable collection is not a constant and `:256` says never hold a `Level` in a static field. [v]

**Duplicates** (8-line windows of normalised, significant source lines, length at least 200 chars, appearing in more than one file; 110 windows): 51 shared windows between `nublar-gui/.../widget/EditBox.java:258` and `FilteredSelectionWidget.java:511`; 17 between `ColorPickerWidget.java:24` and `DinoColorPickerWidget.java:24`; 9 between `common/.../client/widget/IsolatedDataDisplayWidget.java:20` and `SequenceDataDisplayWidget.java:28`; 7 between `block/api/sync/SyncingBlockEntity.java:28` and `SyncingContainerBlockEntity.java:39`; 6 between `block/entity/EggPrinterBlockEntity.java:283` and `SequencerBlockEntity.java:509`; 5 each across species entity classes (`VelociraptorEntity.java:39`, `BrachiosaurusEntity.java:44`, `GallimimusEntity.java:39`, `DilophosaurusEntity.java:40`, `TriceratopsEntity.java:38`); 5 each across three client GameTests (`DnaLabelClientGameTest.java:210`, `FossilItemsTabClientGameTest.java:229`, `FossilPouchClientGameTest.java:571`). Within-file repeats: `SequencerScreen.java` (4 windows), `DinoGroupTest.java` (3). Limits: exact text match only; renamed-variable clones are missed; graphify did not surface duplicates. [v]

Status: Static counts as a quality signal: **Present** (my sample; no CI metric exists). No tool enforces any of the signals above: **Absent**.

## 6. Particle and effect code and assets

- **Registered particle types: none.** `art-list.md:1404`: "Today in the code: the mod has no custom particle type." `git grep` for `ParticleType|SimpleParticleType|ParticleProvider` finds none. Vanilla use only: `block/ElectricFenceBlock.java:71` `world.addParticle(ParticleTypes.ELECTRIC_SPARK, ...)` and `entity/.../HerdDebugVisuals.java:261` `level.sendParticles(player, options, true, false, ...)` (debug). [v]
- **Particle JSON files:** none (`common/src/main/resources/assets/projectnublar/` has `geckolib models shaders sounds sounds.json textures`; no `particles/` directory). Backlog line `engineering-backlog.md:85` (D362) says each particle type "has a vanilla-style definition in `particles/<id>.json`" as a future rule. [v]
- **Sprite PNGs:** `assets/projectnublar/textures/particle/dust_0.png` to `dust_3.png`, committed in `f6615a48` ("art: D340 dust trail frames, 4 of 16x16 by age like campfire smoke"). Read with PIL: all 16x16; alpha values only 0 and 255 in all four; opaque colours 3, 3, 3, 1. No Java or JSON references `dust_` (`git grep` empty), so the sprites are not used by code yet. [v]
- **Per-effect numbers in plan docs** (all "start values, set in playtest") [v]:
  - Dust trail (`engineering-backlog.md:4211-4231`): tint 30 % paler than ground (config value); near-camera fade (D398) full opacity at 3 blocks or more, none at 1 block; per foot burst on landing. Per-species run: Velociraptor 4 puffs, 0.45-0.8 block, thrown back 0.5-1 block, rise 0.25-0.5 block, life up to 1.1 s; Tyrannosaurus 6 puffs, 0.7-1.2, 0.6-1.2, 0.25-0.5, 1.3 s; Brachiosaurus 7 puffs per foot, 1.4-2.2, 0.8-1.4, 0.1-0.2, 1.8 s. Walk (Velociraptor): 2 puffs, 0.22-0.4, 0.25-0.5, 0.12-0.25, 1.1 s, opacity about 55 % fading to about 20 %; other species half the puffs and half the size. Ground factor (D406, D410): 1.5 loose, 1 soft, 0.5 hard ("a first guess"). Fallback spawn chance: run `speed x 1.6`, walk `speed x 0.8`, cap 0.25 per tick, 1-2 puffs.
  - Art list `art-list.md:1401-1404`: dust trail 4 frames, 16x16, played by age; body impacts reuse them (D404); roar breath rings 3 faint 16x16 sprites (`:1425`); other effects (spit, blood drip, plant bits, shell bits, spark 17 frames from the 1.16 branch, tyre smoke) are "Missing" or "Ready to import". Gravity is not given as a number anywhere I read; the docs say "rises a little", "slows down".
  - Style guide `minecraft-art-style-guide.md:113-117`: "Native size, shapes and fade rules: no source found, and no vanilla particle was measured." Frame counts listed (splash 4, bubble pop 5, sweep 8, soul 11, campfire smoke 12, sonic boom 16).
- **Vanilla Particles option:** no Java reads `ParticleStatus` or `options.particles` (`git grep` empty). The backlog has it as an open proposal: `engineering-backlog.md:6666` and D329 (`:7608`): the BH.1 switch (all, reduced, none) could follow the vanilla setting (All, Decreased, Minimal). The mod's own particle switch is not written. [v]

Status: Custom particle types: **Absent**. Particle JSON: **Absent**. Dust sprites: **Present, unused**. Per-effect numbers: **Present in docs only**. Particles-option handling: **Absent**.

## 7 and 8. Removed

Measurements of the mod's existing artist-made animation clips and textures were removed on the lead's instruction (2026-12-01). Existing artist artwork is not to be checked or judged. Do not use or restore them.

## Final lists

**Gates that research notes may call missing but that already exist here:**
- Unit tests with a zero-test guard, 92 files, 746 tests, run by `./gradlew build` and by CI (`common/build.gradle:49-55`, `build.yml`).
- Fabric and NeoForge server GameTests, both in CI; 83 test instances.
- Fabric client GameTests with golden-screenshot compare (`assertScreenshotEquals`) in 4 tests plus 34 template PNGs, run on a hidden desktop by script.
- PNG-decodes test for every texture (`TextureFilesTest`); hard-alpha / 16x16 / colour-cap test for the pouch; exact pixel counts for the amber layer; ore-opacity and seam tests; GeckoLib-5 load test and 720-degree rotation cap for every animation file.
- `sprite_sheet.py` (measured facts: colours, half-transparent share, diff vs reference) exists, with no thresholds.
- Model/UV/z-fight/overlap audits in `tools/dcm2bb/`.
- A PR template with an acceptance table; a `TODO(BUG|DEAD)` tag convention used by all 63 TODOs.
- Out-of-repo Blender/Bun clip checks (poke-through, flap gap, cracks/holes, flicker, jitter, loop-end mismatch, foot slide, overlap).
- Reviewer agent with a read-only tool list (a real tool-level limit).

**Gates that are prose only:**
- `docs/java-best-practices.md` (124 rules; no linter, formatter, Error Prone, Checkstyle or ArchUnit behind any of them).
- `docs/minecraft-art-style-guide.md` pass/fail checks (palette 3-9 / 4-7 colours, hard alpha, 1 px outline, 16x16, margins): no script checks them except the pouch/amber tests.
- "No art with a failed check goes into a commit" and "judges answer pass/fail" (run-package L57, L60).
- Fresh Opus review per task, Fable final review, `codex review`, five fix rounds, plan-status updates on six surfaces, ledger keeping, "compile after the change", "commit locally, never push", `graphify update .` after edits, never delete a branch.
- Animation rules (`animations.md`): no clip that does not exist; no loop-seam, foot-slide or rotation-jump rule in code.
- The 'one run at a time on a hidden desktop' and 'never `runClientGameTest` directly' rules (AGENTS.md); the `.cmd` has a hard-coded JDK path.
- Particle budget and the vanilla Particles option: only a proposal (D329).
