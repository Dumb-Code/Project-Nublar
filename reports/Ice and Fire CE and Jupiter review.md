# Ice and Fire CE's 26.1.2 port found three faults in Nublar; Jupiter stays an optional extra

Date: 2026-11-30. Status: research report for the project lead. It changes no code. Register row D434 holds what went into the plan.

Ice and Fire Community Edition (IaF CE) is a large creature mod. The survey of 2026-10-10 read its `1.21.1` branch at 55c5dec. This review reads only what that survey did not: the 57 commits since, the port to Minecraft 26.1.2 with its audit and regression tests, the systems the survey skipped, and Jupiter, the config library by the same author.

The port audit is the most useful part. Its fault list was checked against Nublar's code and found three faults that the plan does not track. Jupiter is no replacement for Nublar's TOML configs, and Nublar does not depend on it. The lead said so on 2026-11-30: "no new dependencies, only pull the code that would benefit Project Nublar". Nublar builds its own versions from the specifications below. IaF CE's new gameplay is mostly flight, which has no place in Beta.

**Labels.** `[v]` means verified in source at the commits under Sources. `[doc]` means the repository's own docs or changelog. `[inf]` means inference. Nothing was built or run. The three Nublar faults were checked a second time by hand in Nublar's files.

**Names.** "The plan" is [engineering-backlog.md](../docs/plan/engineering-backlog.md). New specifications are IF1 to IF7. The notes are in `research_notes/Ice and Fire CE and Jupiter review/`.

## Three faults in Nublar today

| # | In game | Cause | Where |
| --- | --- | --- | --- |
| 1 | A player keeps a machine screen open from any distance, and after the block is broken | `stillValid` returns true with no check in all five machine menus | `EggPrinterMenu.java:107`, `GeneratorMenu.java:104`, `IncubatorMenu.java:115`, `ProcessorMenu.java:156`, `SequencerMenu.java:274` |
| 2 | The common and pristine sauropod neck fossil items show the purple and black missing texture | The item models ask for `sauropod_neck`. The two texture files are named `sauroped_neck.png` | `textures/block/fossil_overlay/common/sauropod/fossilized/` and `fresh/` |
| 3 | Beyond about 8.4 million blocks from the origin, fence wires are drawn slightly off | The wire geometry adds a float `0.5F` to a block coordinate | `Connection.java:500` and `:542` |

- Fault 1 is IaF CE's audit finding N04. In Nublar the server packets still check the block entity, so the harm is a stale screen, not item loss `[v]`.
- Fault 2: no file in the mod uses the name `sauroped` `[v]`. The fragmented and poor qualities use the correctly named file and work.
- Fault 3 is drawing only. IaF CE had the same class of fault in its dragon forge targets.

## Eleven changes go into the plan (D434)

| # | Change | Package | Spec |
| --- | --- | --- | --- |
| 1 | Machine menus close when the block is gone or the player is far away | Machine packages, BH.1 | IF1 |
| 2 | Rename the two neck textures, then test that every item model and texture reference resolves | F1.1, BH.1 | IF2 |
| 3 | Wire geometry uses double arithmetic | Electric fence | None: two lines |
| 4 | Any click on any part of a carcass or dinosaur acts once, and the test uses the real click path | F2.1 | IF3 |
| 5 | Client checks before each human playtest: every item icon, one smoke test per machine screen, one per species | BH.1, each machine package | IF4 |
| 6 | A machine that comes into view shows its real contents: one sync round-trip test per block entity | Machine packages, BH.1 | IF5 |
| 7 | Biome groups take optional common biome tags, and a test fails on an empty tag | F1.1 | IF6 |
| 8 | BH.1's cleanup pass keeps a coverage table and one finding record per fault | BH.1 | IF7 |
| 9 | The release jars carry no GameTest classes and no test data | BH.2 | None |
| 10 | Nublar's own config screen takes four ideas from Jupiter's, and adds no config library | BH.1 | See "Jupiter" |
| 11 | Ice and Fire CE's flight stamina values join the Release 2 Pteranodon pointer | Release 2 | None |

The lead accepted every row on 2026-11-30. The three faults are fixed with their packages, not as a separate fix now.

Notes on single rows:

- **Row 5.** Nublar has one client GameTest (Velociraptor). IaF CE has 6 client tests and 35 server tests `[v]`.
- **Row 9.** Nublar's GameTest classes, test instances and structures are in `common/src/main` and ship in the jar `[v]`. IaF CE compiles its tests only when a Gradle property asks for them and checks that the release jar has none `[v]`. Moving them has a risk: Nublar's instance files load as data on every server.

## IaF CE's 26.1.2 port: fault classes against Nublar

The full catalogue, one row per fix with its commit, is in the note `iaf_ce_26_1_port_audit_and_tests.md`.

| Fault class in IaF CE | Nublar |
| --- | --- |
| Container menu validity | **Exposed.** Fault 1 |
| Missing asset references | **Exposed.** Fault 2 |
| Float maths on block coordinates | **Exposed.** Fault 3 |
| GUI blit calls without the textured GUI pipeline | Not exposed `[v]` |
| Text drawn with alpha 0, which 26.x draws as nothing | Not exposed `[v]`. Keep alpha `0xFF` in every new text colour |
| Custom geometry that reads shared state after extraction | Not exposed `[v]` |
| Post effects in the old shader format | Not exposed. Nublar has no post effect |
| Machine recipes missing on the client | Not exposed. Both loaders have a client recipe store `[v]`. Each new recipe type must join it |
| Block entity first sync | Not exposed in the base classes `[v]`. No test covers it |
| Spawn eggs, armour and equipment layers | Not present in Nublar |

Limits: the answers for 26.2 rest on Nublar's own code and comments. No source was read for how 26.2 differs from 26.1.2.

## What stays out, and why

| IaF CE or Jupiter feature | Why Nublar leaves it |
| --- | --- |
| Flight rework: stamina bar, climb cost, pitch-steered control | Beta has no flying dinosaur. The values are in the note as start values for the Release 2 Pteranodon, after its clips exist |
| Exhaustion that ends only at full rest | F2.4 already has this rule: a hunt starts above one third, ends at zero, and rest runs to 75 % |
| Dragons break boats | Beta has no boats. Take it only if a test shows a small dinosaur riding a vanilla boat `[inf]` |
| Bestiary guide book | The guide book is outside Beta (D34). The structure is in the note: page list as data, text in language files, unlock by spending items. Its page drawing is 500 hard-coded lines and is no model |
| JEI, EMI, Jade, Ponder layers | The plan lists recipe viewers outside Beta. One rule is taken into IF3: a part resolves to its parent |
| GeckoLib experiment branch | IaF CE moved four creatures to GeckoLib 4.9.2 and never merged it `[v]`. Master uses no GeckoLib code |
| Uranus library | Not in the request, and its animation and model code is the Citadel line. It is public at `IAFEnvoy/Uranus`. The path navigation that the first survey could not read is there |
| Built-in optional legacy texture pack | No need in the plan |
| Jupiter as Nublar's config system | See below |
| Spawn egg sprite script | Nublar has no spawn eggs |

## Jupiter

Jupiter 2.4.3 is a config library for NeoForge and Fabric with a 26.2 build `[v]`. Mods declare entries in code, files are JSON, and it draws a config screen.

- **"Auto sync" is remote edit.** When an operator opens the screen on a dedicated server, the client asks for the server's file, and on close it uploads the whole file in one payload `[v]`. The server checks operator permission, and no size or field check exists `[v]`. Normal play does not sync values to clients.
- **It reads other config systems.** It lists NeoForge `ModConfigSpec` files, and Forge Config API Port files on Fabric, with no code in the other mod `[v]`. So Nublar's TOML files would get a screen.
- **Gaps of that screen for Nublar's files** `[v]`:
  - Number ranges from the spec are dropped. A player can type a value outside the range.
  - Restart flags are not read.
  - The two fossil piece lists show as rows that cannot be edited, because Jupiter guesses a list's type by test values and Nublar's validators reject them.
  - Server files are hidden when no world is loaded.
- **Its screen does not meet Nublar's GUI rules.** No narration, hover-only tooltips, errors by colour alone, bars drawn by code `[v]`.
- **Project facts.** One author, no tests, no CI, 4 commits in the last quarter `[v]`.

Result: Nublar keeps NeoForge config and Forge Config API Port, and takes no dependency on Jupiter. No tester note names Jupiter, because nobody ran it next to Nublar. Nublar's own config screen, planned with the low-effects switches, takes four ideas: one entry screen with local, server and client parts, a Reset per row, side badges, and a greyed button that says why it is off.

If Nublar ever adds remote edit: send only changed keys, limit the size, check each value on the server with the spec, and tell the client why a change failed.

IaF CE itself has 216 Jupiter entries in 20 tabs and reads them as plain fields at 281 places `[v]`.

## Clean-room implementation specifications

Build each one from the description below. **Specify, do not copy.**

### IF1. Machine menu validity (machine packages). Source: IaF CE audit finding N04

**In game:** a machine screen closes when the machine is broken or the player walks away.

1. The menu keeps the level and the block position of its machine.
2. The menu is valid while the block entity at that position is the same object that opened the menu, and the player is within the vanilla container distance.
3. A GameTest opens each machine menu, breaks the block, and checks that the menu closes. A second test moves the player away.

### IF2. Asset reference test (BH.1). Source: IaF CE audit asset scan

**In game:** no item, block or screen shows the missing texture.

1. Read every item definition, model and blockstate file of the mod, in `main` and in `generated`.
2. Follow every model, parent and texture reference in the `projectnublar` namespace.
3. Fail on a reference with no file. Name the file that asked and the path that is missing.
4. Run it as a unit test, so it needs no game.

The scan that found fault 2 followed only `model`, `parent` and `textures`. The test must also follow the model choices inside item definitions.

### IF3. One act per click on a multipart body (F2.1). Source: IaF CE fixes for issues 284, 301 and 303

**In game:** a right-click on the head, a leg or the tail of a carcass harvests once. Looking at a tail shows the dinosaur's name.

1. A use or attack on a part goes to the parent with the part's identity.
2. The client reports success at once on a valid click, so the other hand does not act too.
3. Any tooltip, name or target display on a part shows the parent.
4. The test aims the real crosshair at each part and presses the real use key, for each action. A test that calls the interaction method directly does not count: IaF CE broke corpse looting three times in one month behind such a test.

### IF4. Client checks before a human playtest (BH.1). Source: IaF CE client regression tests

**In game:** a blank screen, a stretched background or a purple icon is found before the lead plays.

1. Item test: resolve every mod item in every display context. Fail on a missing model.
2. Screen test: per machine, open the screen with items in the slots, take a screenshot, and fail on an exception.
3. Species test: per species, spawn the animal, let it tick, take a screenshot.
4. All run through the hidden-desktop script.

### IF5. Block entity sync round trip (machine packages)

**In game:** a machine that has just come into view, or after a relog, shows its real contents and progress.

1. Fill the block entity and write its update tag.
2. Load the tag into a fresh block entity of the same type.
3. Compare every field that a screen or renderer reads.

### IF6. Biome groups with optional common tags (F1.1). Source: IaF CE commit 49c0a60

**In game:** a biome from another mod joins the right fossil group. A pack maker changes one tag.

1. Each Nublar biome group lists its vanilla biomes, plus the matching common biome tag as an entry that is not required.
2. A narrower group that needs the same biomes lists the wider tag, not the biomes again.
3. A data test loads each group and fails on a group with no biome. IaF CE shipped two tags with names that no loader defines, and they were empty for months `[v]`.
4. Check each common tag name against 26.2 before use.

### IF7. Audit records (BH.1). Source: IaF CE audit of 2026-11-05

**In game:** nothing to see. The cleanup pass can be checked.

1. A coverage table with one row per file: scanned by a tool, or read by hand.
2. One record per fault: trigger, cause, effect in game, steps to reproduce, direction of the fix, and how strong the evidence is.
3. A list of the checks that were not run, in the pull request.

## Sources

- IaF CE, [master at 820ce75](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce757c28ed66cd7d9d3217f5430d1378998f2) (Minecraft 26.1.2, mod version 2.2.2): the commits after 55c5dec, `docs/`, `src/regression/`, `build.gradle`, the bestiary, compat, pathfinding and data packages. Branch `geckolib-test` at fb9c741 by its history only.
- Jupiter, [main at 1d4dfc2](https://github.com/IAFEnvoy/Jupiter/tree/1d4dfc2dc990a10ffa9db9f723284c746e681594) (version 2.4.3).
- Notes: `jupiter_config_library.md`, `iaf_ce_26_1_port_audit_and_tests.md`, `iaf_ce_changes_and_skipped_systems.md`.
- Not read: Uranus, the `1.21.1` and `1.20.1` branch code, most of the 35 GameTest bodies, the Jupiter docs site (it returned no content), and the NeoForge and Forge Config API Port source that Jupiter's bridge calls. Jupiter was not run next to Nublar.
