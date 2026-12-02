# Checks carry quality; written rules shrink

Research only, 2026-12-01, revised after an independent review. All changes are proposals. Scope: agent-made placeholders, lead-approved agent art tasks, agent-authored clips and agent-written code. The artists' work is never judged. One check reads artist clips: the F2.3 clip check poses all clips, as D344 says (lead, 2026-12-01). It fails only on agent-made or agent-fixed clips, and gives a report line for artist clips. Sprite checks select agent work by a provenance list and skip anything of unknown ownership.

- **Main finding:** put each checkable rule into a script, a build tool or a hook that reaches both the Claude and the Codex lanes. A green build proves nothing about a rule until a failing specimen was seen to fail. Keep written rules for project traps that no tool knows.
- **Animation:** run clip checks in the lead's D344 clip check, after the D427 two-loader comparison. Sample rendered poses in world space. Gait figures are warnings, not gates.
- **VFX:** write a spec per effect, gravity included. Bedrock numbers are starting references only. Test the real emitter under the client Particles setting. The approved dust and shake stay as decided.
- **Sprites:** rules per asset type, from small samples. A pass/fail script runs before any model or person looks. Calibrate a model judge with planted faults.
- **Code:** about a third of the 124 Java rules can move into build tools now. Rules that guard saves, packets and threads stay written, even where they read as general Java. Proposals to the lead: a 50-60-line review reminder, a 7-parameter warning, a 1,000-line file warning, and a narrower Javadoc rule.
- **Honest limit:** equal quality at lower cost is a hypothesis to watch. No study shows that fewer rules keep quality ([context-file study](https://arxiv.org/html/2602.11988)).

Basis tags: **P** = published professional or official source. **M** = measured from public files. **O** = our own inference or chosen number. Detail and sources: [new notes](../research_notes/Agent%20quality%20rules%20beyond%20Minecraft/) and [earlier notes](../research_notes/Minecraft%20art%20animation%20VFX%20code%20practice/).

## Animation clips

The project's rigs have many more parts than vanilla mobs. Vanilla key, bone and cube counts are not targets. A "warning" is a reference band or a single-source example, never pass/fail.

| Rule for an agent-authored clip | Number or test | Basis |
|---|---|---|
| Reference order: timing and stance windows, main poses of body and legs, head then neck, chains last, polish | No gate. One animator blocks a walk with 4 main keys (2 stride, 2 passing) | P [Feraday Miller](https://www.gamedeveloper.com/art/animating-four-legged-beasts), [Last Guardian deck](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent); reference only |
| Head look, neck reach and tail lag are planned runtime layers (D333). Baked chain keys from a second-order filter are a trial on one existing assigned clip only | k1 = zeta/(pi f), k2 = 1/(2 pi f)^2, k3 = r zeta/(2 pi f). Warning: baked tail lag plus the runtime tail lag doubles the lag | P [t3ssel8r](https://www.youtube.com/watch?v=KPoeNZZ6H4s); trial O |
| Heavy chains settle fast | Warning: zeta 0.5 gives about 16% overshoot for a step input only. Not a bound for other r, periodic drive or chained joints | O (standard second-order result) |
| Lag grows from root to tip; a tail is not rigid | Warning: peak time does not fall along the chain and is not equal on all bones. Horizon's 0/6/12-frame lag is one turn on three bone groups, frame rate unstated | P for order ([Oud](https://www.youtube.com/watch?v=50mIKB-NACU)); values O |
| A walk keeps each foot down for more than half the cycle, at a stride period that fits the hip height | Warning: duty factor > 0.5; reference 0.5278 v*^-0.3651. Hip 1 m 13-19 ticks, 2 m 18-27, 3 m 23-34 (a 100 kg fit with assumed Froude 0.25-1) | P [Bishop 2018](https://pmc.ncbi.nlm.nih.gov/articles/PMC5821450) (birds); band and transfer O |
| Quadruped order: hind, same-side fore, other hind, other fore. Very large animals keep a foot down | Warning: the idealised lateral sequence puts contacts at 0, 25, 50, 75%. Elephants never use an aerial phase; the transfer to sauropods is ours | P [gait review](https://pmc.ncbi.nlm.nih.gov/articles/PMC7805771) (mammals), [Hutchinson 2006](https://pubmed.ncbi.nlm.nih.gov/16985198/) (elephants); transfer O |
| A planted foot does not slide or sink | In each declared stance window, the world-space sole point, with root travel, drifts less than 1/16 block in total. Its signed ground distance stays inside a limit | Definition P [PhysDiff](https://arxiv.org/pdf/2212.02500); limits O |
| Body bob follows step time squared. Play a clip near its authored speed | Warning: half the step time gives a quarter of the bob (a falling-body argument). Play rate about 0.8-1.2, Frey's figure for one walk | P [Rosen, GDC 2014](https://www.youtube.com/watch?v=LNidsMesxSE), [Frey](https://www.youtube.com/watch?v=Bs046-TWMhA); bands O |
| Smooth keys on body parts. An idle keeps the feet in the planted pose | Warning on `linear` body keys (Rosen qualifies this). Idle foot keys equal the planted pose | P [Rosen](https://www.youtube.com/watch?v=LNidsMesxSE); idle rule O |
| Measure key-reduction error at the far corner of each bone's cube | Error < 1/16 block | Method P [Frechette](https://nfrechette.github.io/2016/11/01/anim_compression_accuracy/); threshold O |

**Checks to automate**
- Home: the D344 clip check in the mod's unit tests, with GeckoLib's own clip evaluation, built with F2.3. The D427 in-game comparison of one smooth clip on both loaders comes first: smooth keys are reported to play as linear on 26.2. Companion scripts go under `tools/animation/`. No separate checker.
- Agent-only gates select clips by clip ID from the Art list row. A shared clip file is never selected as a whole.
- Sample rendered poses at sub-tick steps, not only the keys. Foot: declared stance windows, world-space sole points with root travel, drift summed over the stance, signed ground distance.
- Loop wrap: pose and speed match across the wrap; no key after the clip's end. Unwrap Euler angles before the 180-degree jump test.
- Skip loop and ground checks where they do not apply (the D344 per-clip list). An eligible test that finds no valid bones or samples fails.
- Warnings only: contact order, duty factor, stride band, play rate, overshoot, chain lag. Smoothness (SPARC or jerk) only against a lead-approved agent clip.

**Stays a human call**
- Weight, life and character. Guerrilla spent 2-3 weeks of polish with director feedback per creature ([Oud](https://www.youtube.com/watch?v=50mIKB-NACU)).
- Every threshold marked O. No source gives creature values.
- Models place joints poorly: best 73.5% in one test with 2024 models on human avatars ([Li et al.](https://arxiv.org/html/2505.21531)). The checks must carry correctness.

## VFX and particles

Bedrock numbers come from Mojang's own files. Each is a starting reference (O) with its true spread, not a rule.

Decided by the lead, not open: the dust trail is 4 frames of 16x16 played by age, tinted 30 % paler than the ground (D330, D340, D357), with per-species puff counts, sizes, throw, rise and life in the backlog. Screen shake has a client off switch and is multiplied by the vanilla Distortion Effects setting (D396). One wording fix only: the backlog's "as vanilla campfire smoke does" is wrong about vanilla. Campfire smoke picks one random frame; explosion-type particles play frames by age.

| Rule for an agent-made effect | Number or test | Basis |
|---|---|---|
| Each effect has a written spec | 8 values: count or rate, lifetime, size, start speed, drag, gravity, colour source, frame mode (the last two are categories) | Terms P [Microsoft Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects); requirement O |
| Count, lifetime and size start from references | 87 of 110 bursts emit 1, but some emit 100 or 500. Live caps run from 9 to 2,000. Upper lifetime bounds: median 2.0 s, range 0.21-40 s. Median half-size 0.125 block; chips 0.0375 | M [192 Mojang Bedrock files](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/particles); use as O |
| Code tints grey or white sprites | Common pattern: 135 of 192 files tint. The files do not show grey source pixels | M same files; P [Microsoft Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects) |
| Frames | Reference: most flipbooks are 8 frames of 8x8; 82 of 85 spread frames over the lifetime. Other sizes and random variants exist | M same files, n=85; use as O |
| A new effect with no approved design follows one vanilla family | Frames by age (explosion type), or one random frame, translucent, fade in the last 60 ticks (campfire) | M vanilla 26.2 `ExplodeParticle`, `CampfireSmokeParticle` (lookup server, no public URL) |
| The shown area equals the real hit area | Effect radius equals the hit radius constant | P [Riot guide](https://web.archive.org/web/2018id_/https://nexus.leagueoflegends.com/wp-content/uploads/2017/10/VFX_Styleguide_final_public_hidpjqwx7lqyx0pjj3ss.pdf), [Diablo talk](https://www.youtube.com/watch?v=UJI7vPiu-g4) |
| Size, count and brightness follow importance. A start stage, a fade stage, a short linger | One rank per effect: idle, footstep, bite, roar. Both stages present | P Riot guide (no numbers); ranks O |
| Value and contrast read against the scene | Judge the rendered result. White pixels in a tint-mask sprite are correct | P Riot guide |
| Flashes stay safe | Evaluate the rendered result against guideline 118: rate, area and luminance change together, plus its red-flash and pattern criteria. Two separate caps cannot prove safety | P [Xbox guideline 118](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118) |
| Use the engine's limits. Read the vanilla Particles setting | 16,384 per group is an engine group capacity, not a herd budget | P [NeoForge 26.1 docs](https://docs.neoforged.net/docs/rendering/particles) |

**Checks to automate**
- Sprite scan on agent-made files: alpha set, equal frame sizes, frame count. File check: each particle id has a `particles/<id>.json`, its textures exist, and a provider is registered.
- GameTest: drive the real emitter, not a table. Existing effects spawn through client `addParticle` and server `sendParticles` calls; cover both. Count particles per event and per herd run under each client Particles setting. Check the near-camera fade (D398).
- Unit tests: effect radius equals hit radius; no shake at Distortion Effects 0 % or with `client.screen_shake` off (D396).

**Stays a human call**
- Timing feel, reading at distance and next to vanilla, the importance rank, and the herd ceiling on player hardware.
- The values the backlog marks "set in playtest".

## Texture sprites

The project's 25 measured vanilla files are 6 items, 3 blocks and 16 GUI assets, with no entity or particle texture. Rules go per asset type. Blockbench and Faithful are vanilla-look guides, not professional craft limits.

| Rule for an agent-made sprite | Number or test | Basis |
|---|---|---|
| Start from the nearest vanilla sprite and its palette | The brief names the source sprite | P vanilla-look guides [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide), [Faithful](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines) |
| Draw by code on the true grid: pencil, line, fill | One pixel size in the file; no smoothing | O project rule; [Blockbench guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide) |
| An image-model draft is only a draft. Snap to the grid, then set the palette, then clean | Final file passes all checks below | O (order from a [tool author](https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5)) |
| Alpha per asset type | Items and blocks: visible pixels at 0 or 255. Approved exceptions stay: GUI, overlays, translucent effects, the scaled ore alpha. Entity and particle: no vanilla sample; follow the approved reference | M 9 item and block files ([style guide](../docs/minecraft-art-style-guide.md)); exceptions O |
| Few colours; hue shift follows the material | Warning: item 3-9 colours (6 files), block 4-7 (3 files). Leather keeps its hue; sandstone shifts about 12 degrees | M [style guide](../docs/minecraft-art-style-guide.md), small sample; P [Schlitter](https://www.slynyrd.com/blog/2018/1/10/pixelblog-1-color-palettes) (9-step ramps) |
| Ramp from the midtone, one shadow, one highlight. Darkest never beside lightest | Test colours that touch in the image, or the ramp the brief declares. Never sort the palette first | P [Blockbench](https://www.blockbench.net/wiki/guides/minecraft-style-guide), [Faithful](https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines); test O |
| Item outline 1 px, the dark end of its own ramp, not pure black; no anti-aliasing on it. Light from the top left. No pillow shading or brush noise | Item edge pixels darker than inside neighbours; thin strands may have light edges. The rest by a located question | P [Blockbench guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide), [Derek Yu](https://www.derekyu.com/makegames/pixelart.html); M style guide |
| No mixed pixel sizes | Count aligned 2x2 and 3x3 one-colour blocks; flag a share above the band of native sprites. One stray pixel must not pass an upscale | O; band from approved sprites |
| Lone pixels, grey-value regions, 3x3 block seam | Warnings, with bands from approved sprites | Techniques P Faithful, Derek Yu, Blockbench; bands O |
| A model judge answers located pass/fail questions only, after the script | Unproven at 16x16 ([FineSightBench](https://arxiv.org/abs/2606.07861) tested near 12 px). Calibrate with clean controls and planted faults; repeat when the judge changes | P FineSightBench; method O |

**Checks to automate**
- Proposal: give `tools/art-check/sprite_sheet.py` pass/fail output and an exit code. Today it prints facts with no thresholds.
- It measures only files on a provenance list: agent-made sprites, vanilla files and agent-made calibration examples. A reference of unknown ownership is skipped before any pixel difference.
- Show each sprite at native scale on slot grey `#8B8B8B` or on its real screen. Run the script before any judge or the lead sees a sprite. The pouch test shows the pattern (16x16, hard alpha, at most 12 pixel values).

**Stays a human call**
- Whether the sprite belongs beside vanilla, and whether the silhouette is clear.
- How much shading, and saturation at the dark end. The sources disagree there.
- Entity skins for large animals and hero items stay with the artists.

## Code

| Rule for agent-written code | Number or test | Basis |
|---|---|---|
| No streams, boxing, varargs or `Optional` in tick and render paths | Review rule | O project rule; M [Mindustry](https://github.com/Anuken/Mindustry) has 0 `.stream()` and 0 `Optional` per 1,000 lines of sampled source (boxing, varargs and tick paths not counted) |
| Comments give intent, units, ranges and null. They do not repeat the code | Review rule | P [Google review guide](https://google.github.io/eng-practices/review/reviewer/looking-for.html), [Epic standard](https://dev.epicgames.com/documentation/en-us/unreal-engine/epic-cplusplus-coding-standard-for-unreal-engine) |
| Javadoc: the plan's Global constraint stays until the lead changes it | Proposal to the lead: Javadoc on public types and on non-obvious public methods | P [Google Java Style 7.3.1](https://google.github.io/styleguide/javaguide.html) |
| One job per method. A fixed-order tick pipeline can stay one method | Review reminder at about 50-60 body lines, blanks and comments not counted. Reference: median 4-7.5, 90th percentile 10-31, 99th 40-141 | P [Carmack](http://number-none.com/blow/blog/programming/2014/09/26/carmack-on-inlined-code.html); M 18 professional repos; reminder O |
| Parameters | Warning ceiling 7; framework signatures exempt. Keep the same-type, boolean-flag and record guidance | P [Checkstyle default](https://checkstyle.org/checks/sizes/parameternumber.html) |
| File size | Warning at about 1,000 lines on growing logic files. Data tables, generated output and test fixtures exempt | O; M 0-1.8% of files in 18 repos exceed 2,000 lines |
| Catch the narrowest type. The current boundary that logs and recovers stays | Proposal: tighten the allowance for `Throwable` and `Error`. Keep the cause and failure atomicity | M 675 of 2,007 catch clauses in 18 repos catch exactly `Exception` or `Throwable`; boundary use not classified |
| Change own collections after the loop. No event from inside an event handler | Test: remove during iteration | P [Nystrom](https://gameprogrammingpatterns.com/update-method.html); handler rule O |
| Behaviour scores use one 0-1 scale. The last choice gets a small bonus | Test: switch count stays low for two near-equal options | P [Game AI Pro 3 ch. 13](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter13_Choosing_Effective_Utility-Based_Considerations.pdf); bonus size O |
| Perception order: interest, range, view cone, then line of sight | Line-of-sight tests spread over ticks | P [Crytek](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter31_Crytek%27s_Target_Tracks_Perception_System.pdf): 136 raycasts became 16 because 16 agents, not hostile to each other, checked only the player |
| Herd data updates slower than animal data | Any interval is a guess until profiled. Staggering by entity id is our proposal | P [Factorio](https://www.factorio.com/blog/post/fff-421) (robots: 20 ticks moving, 60 stationary); O |
| Saved data has a version | Load, save, load gives equal data; plus an old-save migration fixture | P [Factorio](https://cf-www.factorio.com/blog/post/fff-270); fixture O |
| A test waits for a condition or a timeout, never a fixed sleep | Pure-logic unit test under about 50 ms | P [Riot](https://www.riotgames.com/en/news/automated-testing-league-legends), [Skarupke](https://www.gameaipro.com/GameAIProOnlineEdition2021/GameAIProOnlineEdition2021_Chapter01_Automated_AI_Testing_Simple_tests_will_save_you_time.pdf); 50 ms O |
| Do not reformat untouched code (plan Global constraint) | The Spotless ratchet reformats whole changed files, so it conflicts. Settle this before the formatter goes in | P [Epic standard](https://dev.epicgames.com/documentation/en-us/unreal-engine/epic-cplusplus-coding-standard-for-unreal-engine); conflict O |
| Platform facts stay written: game-thread confinement, sides, packet limits | Payload at most 1 MiB to client, under 32 KiB to server | P [NeoForge 26.1 docs](https://docs.neoforged.net/docs/networking/payload/) |

**Checks to automate** (build and test scope only; no runtime dependency)
- Spotless with google-java-format, 4 spaces, 100 columns. `ratchetFrom` formats whole changed files (see the conflict above).
- Error Prone: start from the checks that [Minestom](https://raw.githubusercontent.com/Minestom/Minestom/7d56d23776d5/build-src/src/main/kotlin/minestom.style.gradle.kts), a Java 25 game server, runs as errors with `-Werror`. Exclude Mixin and event-handler classes from the unused checks. Pilot NullAway on one owned package; keep runtime validation.
- Checkstyle 14.5: naming case, braces, one top-level type, `IllegalCatch` for `Throwable` and `Error`, Javadoc form. Method, parameter and file-size warnings only.
- ArchUnit 1.5.1: no client classes in common code outside client packages, no package cycles, frozen baseline. Seed a used illegal dependency. `-Xlint` with `-Werror` goes in last, on a clean baseline.
- Tests: save round trip with an old-save fixture, remove during iteration, switch-count bound, a 200-tick smoke test (our proposal).
- Each gate gets one failing and one valid specimen through the normal build. Findings need almost no false positives ([Google, CACM 2018](https://6826.csail.mit.edu/2020/papers/google-analysis-cacm.pdf)).

**Stays a human call**
- Design fit: no speculative abstraction and no utility layer for one caller (plan Global constraint).
- Whether a long method is a true pipeline, all tuning numbers, and how the behaviour reads in game.

## Current written rules: keep, tool, change, drop

Remove a written rule only after its gate failed a failing specimen and passed a valid one, through the normal build, in both lanes. "Test before dropping" means paired probes in both lanes from isolated pre-fix snapshots; five probes see only large effects. Restore a rule on one serious regression traced to its removal.

| Rule class | Verdict | Reason |
|---|---|---|
| Never remove on a probe or a tool name alone | Keep written | Defensive copies and immutable keys; entity identity and equality fields; stable saved IDs and bounded decode before allocation; server validation and game-thread confinement; listener snapshots; executor shutdown and interrupt restoration; eviction of references on unload |
| Javadoc, translated text, debug output | Keep | Plan Global constraints; they stay until the lead changes them |
| Java: precedence, touched lines only | Keep written | The ratchet reformats whole files, so it does not cover this |
| Java: formatting, imports, modifier order, naming case, braces, Javadoc form and tags | Tool | A formatter and Checkstyle |
| Java: naming style, member order, long-literal underscores, guard clauses, overloads, lambdas, `var`, empty collections, generic locks and executors | Test before dropping | Model default or no source; units in names stay written |
| Java: one class per file; "well under 2,000 lines" | Tool for one class; change size to a 1,000-line warning with exemptions | 0-1.8% of files in 18 repos exceed 2,000 lines |
| Java: accessibility, immutability, composition, builders | Test before dropping | Model default; the defensive-copy lines stay (first row) |
| Java: `equals`/`hashCode`, `@Override`, raw types, full switches, no finalizers | Tool | Error Prone and javac lint; the semantic contract stays a review item |
| Java: overridable call in a constructor | Keep written (Minecraft part) | `defineSynchedData` and `registerGoals` run before subclass fields; no tool knows this |
| Java: one job, about 10-20 lines | Change: keep "one job"; add a 50-60-line review reminder | 10-20 lines is the professional 90th percentile |
| Java: 4 or fewer parameters | Change to a 7-parameter warning; keep same-type and boolean-flag guidance | Checkstyle default |
| Java: null checks at the boundary | Change to a `@NullMarked` and NullAway pilot | Keep `requireNonNull` for packet and file input; Mojang jars are not annotated |
| Java: no reflection, wildcard import, `printStackTrace`, empty catch, own threads, static `Level`, client class in common | Tool | A failing build is exact; the client-class case crashes a dedicated server. Keep the `Constants.LOG` line written |
| Java: no broad catch except at a boundary that logs and recovers | Keep; tighten `Throwable` and `Error` | Professional boundary use is not classified |
| Java: config values; tick-path performance; game thread; SmartBrainLib behaviours | Keep written | Project traps, the highest-value text. Config gets only the numbers that a designer tunes |
| Java: comments explain why; tests; YAGNI | Keep written | One line each; add the condition-or-timeout rule |
| `AGENTS.md` | Keep all of it for Codex. For Claude, import it with `@AGENTS.md` or change the setting | Claude Code skips it by default when `CLAUDE.md` exists; a setting or an import changes that ([docs](https://code.claude.com/docs/en/memory)). Codex lanes read it directly |
| Hard bans: push, merge, branch delete, direct `runClientGameTest`, API keys | Claude: hook or permission. Codex: an exit gate | Claude hooks ([docs](https://code.claude.com/docs/en/hooks)) do not bind `codex exec`; check each Codex worktree and commit at exit |
| `CLAUDE.md` | Keep written; change the Plans block to a script or skill | 45 lines, under the 200-line target; only the committing agent needs the Plans steps |
| `.claude/rules/*.md` | Keep written; keep the reviewer's pointer | Path rules load on Read, Edit, Write and single-file shell reads. That a `git diff` reviewer never loads them is an inference to probe |
| Reviewer filter line in `nublar-reviewer.md` | Change to: report all, filter in a second pass | Documented for Opus 5: review filters are followed literally ([guide](https://platform.claude.com/docs/en/build-with-claude/prompt-engineering/prompting-claude-opus-5)) |
| `run-package` skill | Keep written; move its never-rules to hooks | After compaction each skill keeps at most its first 5,000 tokens, in a shared 25,000-token budget; older skills can drop. Keep key lines first |
| Art style guide | Change: measurable checks become per-asset script checks | Keep section 13 as the judge list; move source tags out; Faithful does not back a hard 10-colour limit |

## What we still do not know

- No study cuts a curated rule file and measures quality. None covers Java or a multi-agent flow.
- Whether a path rule loads for a diff-only reviewer or a PowerShell read. A probe with the `InstructionsLoaded` hook can show it.
- Whether the proposed build tools work with this repo's Gradle, Loom, ModDevGradle and Mixin build. Run time is not measured.
- How the D344 check, which poses every clip, keeps its new gates agent-only.
- Creature values for chain lag, drift limits, seam slope and smoothness. No source gives them.
- Java 26.x particle sprite sizes, and whether `sendParticles` obeys the Particles setting.
- Dark-end saturation, hue steps for 3-5 colour ramps, and entity and particle texture norms.
- A model judge's pass rate at 16x16 for any sprite type, and whether an agent can author good keys on a cuboid creature rig.
- Replay power (our simulation): 20 tasks with 3 runs find a 20-point drop about 79% of the time and a 10-point drop about 37%; 10 tasks find a 20-point drop about 57%.
