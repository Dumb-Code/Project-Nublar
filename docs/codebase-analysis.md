# Project Nublar: codebase analysis

Date: 2026-10-04. This document covers all five branches of `Dumb-Code/Project-Nublar`. Section 11 has the date 2026-10-05.

**Method and limits.** This analysis read the code. It did not compile the code or run the code. Six read-only passes covered these areas:

- the build
- the machine chain
- the dinosaurs
- each unmerged branch
- the legacy history

This document uses three markers:

- `[v]`: The analysis checked this item a second time against the source.
- `[inf]`: This item is an inference about runtime behaviour. The code implies it but does not prove it.
- No marker: The analysis read this item one time at the cited location.

Line numbers refer to branch `1.20.1-ai` (tip 4244f62) unless the text names a different branch.

Path shorthand:

| Short | Full path |
| --- | --- |
| `J/` | `common/src/main/java/net/dumbcode/projectnublar/` |
| `R/` | `common/src/main/resources/` |
| `G/` | `common/src/generated/resources/` |
| `F/` | `forge/src/main/java/net/dumbcode/projectnublar/` |
| `FB/` | `fabric/src/main/java/net/dumbcode/projectnublar/` |

---

## 1. Summary

Project Nublar is a Jurassic Park mod for Minecraft 1.20.1. It is a rewrite of the earlier DumbCode mod (`Dumb-Code/ProjectNublar`, versions 1.12 and 1.16). The player does these steps:

1. Extract DNA.
2. Sequence the DNA and edit it.
3. Print an egg.
4. Incubate the egg.
5. Keep the dinosaurs behind electric fences.

State today:

- The machine chain from a DNA sample to a hatched dinosaur works on Forge.
- Six species have models, textures, animations and data. Only Tyrannosaurus is almost complete.
- The brain uses the AI for hunger, thirst, rest, growth and solo hunting.
- Code exists for the social need, mating, turf wars and taming. The brain cannot reach that code.
- A player cannot find fossils in survival mode. A comment disables the fossil DNA yield.
- Most edited genes do not reach the animal. The code never saves colours.
- Machines never drain power. Only one crafting recipe exists.
- The Fabric build has no client.
- The work is on three unmerged branches. All three start from one commit.

Section 11 gives the design that the project lead set for Beta. Section 11.15 lists the Beta systems that have no code.

The project plan that executes section 11 is the tab "Beta and Release 1 project plan" on the shared page, with three sub-tabs. That tab set is the master copy:

- the roadmap: milestones, art status per milestone, and the decisions that wait on the lead
- Feature specs: each feature in player terms
- Art list: every art asset by species, machine and block
- Engineering backlog: work packages per milestone, with the recipe table and the Decisions register

The repository mirrors them in [project-plan.md](project-plan.md) and [plan/](plan/).

---

## 2. Branches

```
1.20.1 (GitHub default, tip 67bf1b5, 2025-02-06)
   |
1.20.1-moddevgradle (tip 55e1968, 2026-02-20)   <- fork point
   |-- fossils-1.20.1   (aa9d047, 2026-03-02, 5 commits)
   |-- 1.20.1-ai        (4244f62, 2026-06-01, 2 commits)   <- checked out
   `-- rft/adversing    (97023cf, 2026-06-15, 6 commits)
```

- History is linear up to 55e1968. Every commit on `1.20.1` is an ancestor of `1.20.1-moddevgradle` `[v]`.
- The three newest branches are separate. No one of them contains the commits of another `[v]`.
- The repository has 95 commits from 8 committers.
- No pull requests are open. 17 issues are open.

Commits for each committer:

| Committer | Commits |
| --- | --- |
| ShadowTek | 29 |
| Tfarcenim | 21 |
| Nyfaria | 16, plus 1 as Anthony Jones |
| Kashyap Gummaraju | 16, all merges |
| Adversing | 6 |
| HerrChaos | 4 |
| Brandon Davis | 2 |

### 2.1 History in phases

| Period | Who | What |
| --- | --- | --- |
| Apr 2024 to Jan 2025 | Nyfaria | Processor, sequencer, gene editing, egg printer, incubator, fences, generator |
| Sep 2024 | HerrChaos | An inverse-kinematics leg system (`entity/ik/**`). Five commits reverted it. No branch tip contains it. Commits ca07b8f, 76384ca and b2340d1 contain it |
| Feb to May 2025 | Tfarcenim | Build migration to the MultiLoader layout and ModDevGradle. First dinosaur AI |
| Jun to Aug 2025 | ShadowTek | Hunger, thirst, sleep, social (part 1), hunting, turf wars, growth stages |
| Feb 2026 | ShadowTek | "Fossil refactor part 1" (c836cc6 removed worldgen and `FossilsConfig`). Five more species. Rendering changes |
| Feb to Mar 2026 | ShadowTek | `fossils-1.20.1`: fossil rewrite |
| Jun 2026 | ShadowTek | `1.20.1-ai`: carnivore feeder |
| Jun 2026 | Adversing | `rft/adversing`: package refactor, `nublar-gui`, fence rework |

The migration removed no classes. Later commits removed these items:

- c836cc6 removed fossil worldgen.
- 582a025 put the Fabric client code in a comment.
- ca50b06 removed the interaction manager classes for T. rex, `PackEntity` and `IPackBehavior`.

### 2.2 `1.20.1-ai`

This branch changes 43 files against the fork point. It adds these items:

- `DinosaurFeederBlock` and `DinosaurFeederBlockEntity`
- `CarnivoreFeederModel` and `CarnivoreFeederRenderer`
- `NearestFeederSensor`, `EatFromMeatFeeder` and `WalkToNearestFeeder`
- a `feeder_meat` tag
- assets

The branch also commits `hs_err_pid20864.log` and increases the Gradle wrapper version. The feeder does not work at this time (section 5.3).

### 2.3 `rft/adversing`

This branch changes 208 files. About 90% of the change is mechanical.

| Commit | Content |
| --- | --- |
| e5ebaa9 | Moves only. See the move list below this table |
| cb6ae23 | Moves 16 widgets from `J/client/widget` to a new Gradle module, `nublar-gui` (`net.dumbcode.projectnublar.gui.widget`) |
| 865489d | A cleanup that keeps behaviour the same. Registry ids, NBT keys and packet ids stay the same. It adds 53 `TODO(BUG)` comments about existing defects |
| 59d9518, 2a4bf12, 97023cf | The fence rework (below). 59d9518 does not compile alone because it uses `FencePowerService`. 2a4bf12 adds that class |

Moves in e5ebaa9:

- `init/*` moves to `registry/*`.
- `entity/ai/**` moves to `entity/dinosaur/ai/**`. In that move, `behaviour` becomes `behavior`, `tasks` becomes `task` and `sensors` becomes `sensor`.
- `api/*` splits into `api/dinosaur`, `api/fossil`, `api/gene` and `api/util`.
- `block/api/*` splits into `fence`, `geometry`, `multiblock` and `sync`.

All real behaviour changes are in the fences:

| Area | Before | After |
| --- | --- | --- |
| Power | Each pole segment had a 350 FE buffer. Both sides drained it at 10 FE for each tick. The code only set `POWERED` to true | Each pole column has one store (`block/api/fence/FencePowerService`) on the server only. `POWERED` syncs in both directions. Complete wire runs share energy |
| Post placement and removal | A state change of any type ran placement and removal again | The code ignores state changes of the same block. A new link restores broken wires |
| Connections | Duplicates were possible | The branch adds `equals`, `hashCode` and a duplicate check. Wire segments with no anchor break in a cascade and drop spools |
| Collision | Each `entityInside` call built the boxes again | A cache holds the boxes. Broken connections have no boxes |
| Rendering | The renderer always drew the full wire | Broken wires disappear. Loose halves render |
| Dinosaur fence break | `destroyBlock` on the block in the middle of the run | The code marks specific segments as broken |

Risks on this branch:

- Two new Javadoc blocks contain a raw `->` (`ProjectNublar.java:32`, `api/fossil/FossilCollection.java:17`). Java 17 doclint may fail the build `[inf]`.
- Commit 59d9518 swaps the previous and next arguments at both connection construction sites. Old fences may load as a mirror image `[inf]`.
- Connection changes send a notice through `triggerModelUpdate()`. That method does nothing outside the Forge mixin, so Fabric sync may regress `[inf]`.
- The loaders include `nublar-gui` as source sets, the same mechanism as `common`.
- `nublar-gui` is not a standalone library. Its mod id constant is `projectnublar` and its textures stay in common.

Static checks on the tip found 0 project imports with no target, 0 package mismatches and no duplicate classes. The branch removed these unused items:

- `ExampleMixin`
- the forge `FluidWidget`
- the empty `BlockElectricFencePoleMixin`
- the empty `DamageSourceInit`
- the `com.example` service files

### 2.4 `fossils-1.20.1`

This branch changes 2743 files. Most of the changes remove generated JSON files.

The old design at the fork point had 910 fossil blocks and 26 amber blocks. That is 13 stones x 5 qualities x 7 pieces x 2 species. A player could not get any of them in play.

The new design:

- The `FossilBase` enum has stone, sandstone and deepslate (`J/api/fossil/FossilBase.java:9-11`).
- Each base and piece has one `FossilBlock`. The block has an `EnumProperty<Quality>` with 4 values (`J/block/FossilBlock.java:40`).
- T. rex has 9 pieces. The result is 27 blocks, 108 block models and 108 `FossilBlockItem` items.
- `api/Dinosaur` is a record. `init/DinosaurInit` is a static list that holds only `TYRANNOSAURUS_REX`, with hard-coded behaviour numbers `[v]`.
- A comment disables the `DeferredRegister` version of that list.
- `FossilsConfig` is a `ForgeConfigSpec` (TOML). It holds periods, quality weights, DNA yields, a `biped` set and one fossil entry. On 26.2, `J/config/NublarConfig.java` holds these keys under `fossils.*` (M0.B00).
- The quality weights are 40, 20, 15 and 4. The DNA yields are 5, 7.5, 10 and 30 `[v]`.
- `worldgen/FossilFeature` places ore veins. The placement modifiers are `fossil_filter` and `fossil_height`.
- Datagen writes three cretaceous features and the Forge biome modifiers.
- `FossilBlock.getDrops` has an override that does not use loot tables.
- A Forge block colour for each base supplies the tint.

Regressions on this branch:

- The branch registers only `TYRANNOSAURUS_REX_ENTITY` `[v]`. The other five entity types, renderers, layers and eggs are absent or are in comments.
- The branch renames `entity/dinosaur/Dinosaur` to `AbstractDinosaur`.
- The branch removes `BehaviourDataReloadListener`. A newly spawned T. rex likely has behaviour data of zero `[inf]`.
- A comment disables the diet lookup. As a result, `getDinoDiet()` is null and `isFood` returns false.
- `IncubatedEggItem` reads its entity type from `Dinosaurs.DINOSAUR_STORAGE`. No code fills that map. Hatching likely throws an exception `[inf]`.

Bugs in the new worldgen:

- The quality roll has no `break` (`J/worldgen/FossilFeature.java:208-215`) `[v]`. After the total decreases to zero, each later entry also matches. The last map entry always wins.
- The rarity test is `nextDouble() < 1.0 / chance` (`FossilRarityFilter.java:34`). The default `chance` is 0.4 or 0.5 (`FossilsConfig.java:86-98`) `[v]`. The right side is 2 or more, so the test always passes. On 26.2, the test is `roll < chance` (`J/worldgen/FossilRolls.java:72`). 26.2 does not have this bug. A vein passes with the probability `rarity_mod`, which has the default 0.4 or 0.5.
- The feature uses `new Random()` and not the worldgen random source.
- The feature prints with `System.err.println` for each block (`FossilFeature.java:168`).
- The default `biped` set lists `spine`. No registered piece has that name (`FossilsConfig.java:70`). On 26.2, the default `biped` set is `ribcage`, `bipedal_arm`, `bipedal_leg`, `tail` and `neck` (`J/config/NublarConfig.java:364`). The spec refuses a name that is not a piece.
- A comment disables amber registration.
- The drop code ignores silk touch and fortune (TODO comments at `FossilBlock.java:63-64`).
- Fabric has no config registration, biome modifier, colours or models.

### 2.5 Merge outlook

The estimates use overlapping diff ranges and `git merge-tree`. The analysis did not complete a merge.

| Pair | Shared files | Conflict hunks | Nature |
| --- | --- | --- | --- |
| ai x rft | 13 | about 11 | Import and package moves. `BlockInit` and `CreativeTabInit` show as `modify/delete` conflicts unless the merge uses `-X find-renames=30%` |
| ai x fossils | 17 | 4 files with real conflicts | The feeder classes use `Dinosaur`. `EatFromMeatFeeder` calls a diet, and the fossils branch makes that diet null |
| rft x fossils | 75 | about 168 | 7 `modify/delete` conflicts. An add/add conflict on `api/fossil/Quality.java`. 35 rft files refer to the renamed class |

The two branches have opposite designs. The rft branch calls the old fossil block ids "frozen registry contracts" and improves the datapack listeners. The fossils branch removes both.

### 2.6 Recommended integration order

1. Fast-forward the base branch to `1.20.1-ai`.
2. Merge `rft/adversing`.
   - Move the three feeder classes to `entity/dinosaur/ai/{sensor,task}`.
   - Before the merge, build both loaders with Gradle and include Javadoc.
   - Test the fences in the game.
3. Select the config format: datapack JSON or TOML.
   - The build already declares `forgeconfigapiport` and no code uses it.
   - As a result, `ForgeConfigSpec` can serve both loaders.
4. Port the fossil design. Do not merge the fossils branch.
   - Copy the `FossilBlock` with the quality state and copy `FossilBase`.
   - Copy the feature, the placement modifiers, the overlay textures and the datagen.
   - Keep all six species registered.
   - Keep diet loading and behaviour loading.
   - Fix the quality roll and the rarity test.
   - Generate `G/` again. Do not merge it.
5. Change the default GitHub branch. It is `1.20.1` now.
6. Restore the intended licence.
7. Replace the README.

A different order is also possible: fossils, then ai, then rft. Use it if the fossils branch is complete first. The cost of rft x fossils is the same in both orders.

After this integration, the mod ports to a newer Minecraft version (section 11.17).

---

## 3. Build and architecture

### 3.1 Layout

This section gives the state of branch `m0.p2/port-26.2`, the port to Minecraft 26.2 (M0.P2). The project uses the MultiLoader Template layout for 26.2. The `common` module holds almost all code, resources and generated data. The `nublar-gui` module holds the screen widgets. The `neoforge` and `fabric` modules compile the `common` and `nublar-gui` sources again (`build-logic/src/main/groovy/multiloader-loader.gradle:21-33`). The shared Gradle logic is the included build `build-logic`, as in the template.

| Item | Version | Where |
| --- | --- | --- |
| Gradle | 9.8.2 | `gradle/wrapper/gradle-wrapper.properties` |
| ModDevGradle | 2.0.148 | `build.gradle:5` (`common`, `nublar-gui` and `neoforge`) |
| Loom (`net.fabricmc.fabric-loom`, no remapping) | 1.19.3 | `build.gradle:3` (`fabric`) |
| Java / Minecraft / Parchment | 25 / 26.2 / none | `gradle.properties`. The 26.2 game code has no obfuscation, so the build uses no mappings |
| NeoForge | 26.2.0.93 | `gradle.properties` |
| Fabric loader / API | 0.20.1 / 0.161.0+26.2 | `gradle.properties` |
| GeckoLib | 5.5.8 in `common` and on both loaders | Models and animation. One property, `geckolib_version` |
| SmartBrainLib | 2.0.3 | Dinosaur AI |
| Architectury API | 21.1.12 | Registration only |
| Balm | 26.2.0.9 | Energy on 7 block entities. The Processor's water tank |
| Forge Config API Port | 26.2.1 | The common spec class `ModConfigSpec`. The config registration on Fabric |
| Team Reborn Energy | 5.0.0 | Nested in the Fabric jar, optional. The config key `power.team_reborn_energy_bridge` turns the bridge off |

The legacy branch `1.20.1` used these tools:

- Gradle 7.5.1, ForgeGradle 5.1 and Loom 1.0
- RegistrationUtils
- Forge 47.1.3, GeckoLib 4.4.4 and SBL 1.14

### 3.2 Connections between the parts

- **Entry.** On 26.2, `J/ProjectNublar.java:41-61` (`init()`) builds the custom `projectnublar:gene` registry. Then it calls `loadClass()` on each `*Init` class and registers the reload listeners.
- **Type token.** Line 43 passes `new Genes.Gene[0]` as the type token. It matches the element type of the registry, `Genes.Gene` (`J/registry/GeneInit.java:27-28`). On 1.20.1 the token was `new GeneInit[0]`.
- **Registration.** On 26.2, the `J/registry/*Init.java` classes use the Architectury `DeferredRegister`, for registration only (lead, 2026-10-25). Each block and item sets its id on its properties (`setId`).
- **Platform layer.** On 26.2, `J/platform/Services.java` loads `IPlatformHelper` and `PlatformNetwork` through `ServiceLoader`. `IPlatformHelper` covers the platform checks, the two menu types, `openMenu`, `insertEnergy`, the reload-listener registration and the entity data serializers.
- **SmartBrainLib sensors.** On 26.2, `J/registry/SensorTypesInit.java:29` registers the three sensor types through SmartBrainLib's platform service (`SBLConstants.PLATFORM`). SmartBrainLib 2 has no `SBLLoader`. The sensor ids stay in the `smartbrainlib` namespace, as on 1.20.1.
- **Networking.** On 26.2, the packets are vanilla custom payloads (D263). `J/network/NublarPayloads.java` lists 13 payloads: six from the client and seven from the server. Common code sends through the `PlatformNetwork` service. Each loader registers the payload types.
- **Packet names.** The client sends `UpdateEditInfoPacket`, `PlaceIncubatorEggPacket`, `MoveIncubatorEggPacket`, `SwitchMachineTabPayload`, `SaveColourPresetPacket` and `BasePickPayload`. The server sends `SpeciesSyncPayload`, `MachineTabsPayload`, `AnimalCardSyncPayload`, `GeneDataSyncPayload`, `ColourTrialPayload`, `EditAnswerPayload` and `EditViewPayload`.
- **Config.** On 26.2, `J/config/NublarConfig.java` defines three loader configs. `config/projectnublar-common.toml` has the type COMMON. `config/projectnublar-server.toml` has the type SERVER, and the server sends it to clients. `config/projectnublar-client.toml` has the type CLIENT. Each client reads its own copy. [config-reference.md](config-reference.md) lists their keys. `J/config/NublarFeatures.java` holds the breeding switch. Datapack JSON is in `R/data/projectnublar/species/` and `R/data/projectnublar/diet/`. Datagen writes the gene data JSON to `G/data/minecraft/gene_data/`.
- **Reload listeners.** On 26.2, five listeners in `J/data` read gene data, diets, fossil sets, species records and animal cards. `J/data/NublarReloadListeners.java` registers them on both loaders through the platform service. It also registers a listener that clears the machine lookup caches.
- **Mixins.** On 26.2, the mod has no mixins. M0.P2 removed every mixin and every mixin config.
- **Datagen.** On 26.2, datagen runs on NeoForge only (`:neoforge:runData`). `neoforge/src/main/java/net/dumbcode/projectnublar/datagen` has 11 providers, and the output goes to `G/`. M0.P2 compared the output with the 1.20.1 output, file by file.
- **Datagen gaps.** On 26.2, `neoforge/src/main/java/net/dumbcode/projectnublar/datagen/ModWorldGenProvider.java` writes the Cretaceous fossil veins: one configured feature, one placed feature and one biome modifier for each host stone. A comment disables the body of `ModSoundProvider`, so the mod ships the hand-written `sounds.json`.
- **Size.** On 26.2, the server sets `Attributes.SCALE` from gene `SIZE` and the growth stage when `size.use_scale_attribute` is on (lead, 2026-10-25). The switch is on by default (lead, 2026-10-27). Then the hitboxes and the parts follow the attribute. When the switch is off, the renderer scales the model by hand, and the hitboxes are the 1.20.1 boxes.

### 3.3 Package guide (`1.20.1-ai`)

| Package in `J/` | Contents |
| --- | --- |
| `api` | `DNAData`, `DinoData`, `GeneData`, `Genes`, `FossilPiece(s)`, `FossilCollection`, `Quality`, `DinoBehaviourData`, `DinoDietData` |
| `api/fossil`, `api/loot/functions` | Fossil config records. `FossilItemFunction` and `AmberItemFunction` |
| `block`, `block/entity` | Machines, fences, generator, feeder, fossil blocks and amber blocks |
| `block/api` | Fence connections and geometry, multiblock helpers, block entities that sync |
| `client/screen`, `client/widget` | Machine screens. 26 widgets |
| `client/renderer`, `client/model` | Renderers for dinosaurs, fences and the feeder. `SkinLooks` and `SkinFiles` choose the layer files of each dinosaur, and `renderer/bake` lays them into one skin |
| `data` | `GeneDataReloadListener`, `BehaviourDataReloadListener`, `DietReloadListener`, `FossilConfigReloadListener` |
| `entity/dinosaur` | `Dinosaur`, `CarnivoreDinosaur`, `HerbivoreDinosaur`, six species, `PartEntity`, `DinosaurPart` |
| `entity/ai` | Behaviours, sensors, tasks, `FenceAwareNavigation` |
| `init` | 16 registry classes |
| `item`, `menutypes`, `recipe`, `network/c2s`, `util` | As the names say |

On 26.2, `api/dinosaur` holds `DriveData` and `AnimalCard`, and `api/gene` holds `GeneTable`. The `data` package holds `GeneDataReloadListener`, `DietReloadListener`, `FossilSetReloadListener`, `SpeciesReloadListener`, `AnimalCardReloadListener`, `SpeciesRegistry` and `NublarReloadListeners`.

### 3.4 Loader parity

On 26.2 (M0.P2), the code gives Fabric and NeoForge the same features. `fabric.mod.json` declares the `main` and `client` entry points.

The block-entity renderers differ in one point, the render box:

- Six renderers return `true` from `shouldRenderOffScreen()`: the four machines, the carnivore feeder and the fence post. The wire renderer returns `false`, as on 1.20.1.
- Fabric draws each of the six renderers while it is in range, also when its box is off screen.
- NeoForge reads the exact box of each renderer (`getRenderBoundingBox`). It tests that box against the view also when `shouldRenderOffScreen()` is `true`.
- EntityCulling never applies the box while `shouldRenderOffScreen()` is `true`. On Fabric, its exact box is not available without a mixin. M0.P2 adds no mixin.

No file in `common` or `nublar-gui` imports `net.minecraftforge.api.distmarker` `[v]`.

### 3.5 Repository hygiene

- **Licence.** `LICENSE` is LGPLv3 on `1.20.1`. Each later branch has the CC0 text of the template `[v]`. `gradle.properties` says `license=CC0-1.0`. GitHub reports LGPL-3.0.
- **README.** `README.md` gives the steps to build, run, test and contribute.
- **Files that are not source.** M0.P0 removed the two crash logs, `forge/dataRun/**`, `G/.cache/**` and `.ai/mcp/mcp.json`. `.gitignore` now keeps these files out of the tree `[v]`.
- **Template remnants.** The `rft/adversing` merge in M0.P0 removed `J/mixin/ExampleMixin.java` and the two `com.example` service files `[v]`.
- **Metadata.** `mod_author=Dumb-Code`, `description=Clone dinosaurs from fossils and amber, raise them in powered enclosures.`, version 0.0.24, `minecraft_version_range=[26.2, 26.3)` (`gradle.properties` on 26.2).
- **Dependencies.** On 26.2, `neoforge.mods.toml` declares NeoForge, Minecraft, GeckoLib, SmartBrainLib, Balm and Architectury, each required with `side="BOTH"`. `fabric.mod.json` depends on Fabric Loader, Fabric API, GeckoLib, SmartBrainLib, Balm and Architectury, and it suggests Team Reborn Energy. The Fabric jar nests Forge Config API Port and Team Reborn Energy.
- **Tests.** `./gradlew :common:test` runs the unit tests with JUnit 5. The GameTest bodies are in `J/gametest/`. On 26.2, each GameTest is a vanilla test function (`J/gametest/GameTestInit.java`) with a test instance file in `G/data/projectnublar/test_instance/`. `:neoforge:runGameTestServer` and `:fabric:runGameTest` run the GameTests, and `./gradlew build` runs `:fabric:runGameTest`. 10 GameTests must pass. 8 herd GameTests are optional: `stackedmembersseparate` is flaky, and the other 7 fail in some or all runs, as on 1.20.1. `.github/` holds the pull request template and the workflow `.github/workflows/build.yml`. The workflow builds both loaders and runs `:common:test` and both GameTest servers. It runs for each pull request and for each push to `integration/1.20.1`.

---

## 4. Gameplay loop (`1.20.1-ai`, Forge)

The DNA from mobs, Fossil Processor and Sequencer rows describe the 26.2 implementation.
Sections 4.2 and 4.3 describe the two machines. The other rows record the Forge branch `1.20.1-ai`.

| Step | Status | Detail |
| --- | --- | --- |
| Fossil and amber worldgen | Stub | `J/init/FeatureInit.java` is empty. `F/datagen/ModWorldGenProvider.java:34-49` is empty |
| Fossil blocks and drops | Broken | See 4.1 |
| DNA from mobs | Working | `SyringeItem` draws on the server. See 11.2 for donors and yields |
| Fossil Processor | Working | Builds from four parts and extracts DNA from fossils and amber. See 4.2 and 11.4 |
| Sequencer: sequence | Working | See 4.3 for the 26.2 implementation |
| Sequencer: edit | Partial | See 4.3 |
| Colour edit | Preview only | The NBT data does not contain `layerColors` `[v]` |
| Synthesis | Partial | It uses 500 water and 8 each of bone meal, sugar and plant matter. It takes 10 minutes (`:210-225`) |
| Egg printer | Partial | `J/block/entity/EggPrinterBlockEntity.java:93-117` |
| Unincubated egg | Working | The Egg Printer uses a dinosaur-embryo syringe and bone meal. The egg carries the syringe's genome (`J/block/entity/EggPrinterBlockEntity.java`) |
| Incubator | Working | The Incubator runs up to nine eggs on the machine framework. See [section 4.4](#44-egg-printer-and-incubator). |
| Hatch | Working | `J/item/IncubatedEggItem.java:28-50` |

### 4.1 Fossils on this branch

- `J/api/FossilPieces.java:13-23` has 11 piece types: `ribcage`, `neck`, `foot`, `arm`, `leg`, `wing`, `tail`, `spine`, `leaf`, `rex_skull`, `triceratops_skull`.
- `J/api/Quality.java` has the qualities none, fragmented, poor, common and pristine.
- In `J/api/FossilCollection.java:20-21,47-50`, `fullFossilMap` and `fullAmberMap` are static `[v]`. All species share them, so the second species replaces the first.
- `create` returns `COLLECTIONS.put(...)` `[v]`. That value is the previous entry, which is null on the first call.
- Generated blockstates and models exist only for Triceratops. Loot tables cover both species.
- In `J/api/loot/functions/FossilItemFunction.java:53-60`, a comment disables the fortune weights. Then the code calls `.get()` on an empty list. This likely throws an exception `[inf]`.
- A comment disables the DNA yield at `J/api/DNAData.java:49`. Fossils contain 0% DNA.
- No code calls the four getters in `J/data/FossilConfigReloadListener.java:181-195`. M0.B00 removed the listener and its JSON files.
- `periods.json` has snake_case keys. The record fields are camelCase.
- Set names such as `ribs` and `leg_biped` do not match the piece registry.
- `AmberFossils` and `TraceFossils` are empty records.
- No `piece.projectnublar.*` translation exists. The `amber` item has no model and no texture.

### 4.2 Processor

Place the base, body, lid and tanks in that order. Only the placed parts show. The footprint is
2 blocks wide, 2 deep and 3 high. Finish assembling it to open the screen and connect automation.
Breaking a cell drops the contents once and returns the placed parts.

The machine starts as soon as it has supplies, output room and power. Put a fossil or amber in
the input slot and a plain test tube in the tube slot. A plain tube has no DNA, dinosaur data or
embryo. Add a filter and water. A completed run puts one DNA tube and any by-product in the
3×3 output grid. See [Fossil processor](#114-fossil-processor) for the extraction rules.

**Slots and connections**

- The bucket slot takes full water buckets. The tank takes a whole bucket when there is room and
  leaves the empty bucket in the slot. Water pipes can fill the tank with water through any cell.
- Any face can take a water bucket, fossil or amber, plain tube or filter from item automation.
  Hoppers and item pipes can take empty buckets and grid contents. A full bucket stays until the
  tank has room. Tank and chip upgrades go in by right-click or through their screen slots.
- Both creative placement items place all parts with a charged buffer. The Max Upgraded item also
  installs the diamond tank and chip and fills the tank. The Assembled item's tank starts empty.

**Screen and look**

- The screen has a filter, bucket and water gauge on the left. The fossil or amber goes above
  the progress arrow and grid. The tube and two upgrade slots are on the right. The empty input
  shows a fossil icon. The screen has no title or inventory label.
- The top-right status chip shows the time left when all four supplies are present. The warning
  tab names faults, including no power, no input, a missing filter or a full output grid.
  If a supply is missing and a DNA tube is in the grid, the chip shows Done and the first tube
  glows green. If a supply is missing and the grid has no DNA tube, the screen marks and labels
  the first missing input in the order filter, water, test tube, fossil.
- The arrow fills with progress and glows while the machine works. It has no tooltip. The gauge
  shows the water falling with progress, marks one run's worth with a notch and colours the notch
  amber below that level. Its tooltip gives the actual amount and capacity. Messages report water
  added and a tube ready. A worn filter shows its wear bar.
- GeckoLib draws the placed parts even at rest. The tank tiers show 2, 3, 4 and 8 tanks. Chip
  tiers change the run time and power draw. The model parts stay still. During work the glow
  pulses from 60% to 100% once every 2 seconds. A power fault also makes smoke.
- `ProcessorScreens` uses the shared power motion for the fossil display, right display and
  console. The displays close to black when power goes out and open when power returns.
  The drum meters stay at their size during the power-off fade.
- The green left drum meter shows extraction progress. It holds full briefly after a completed
  run and is empty at idle. The blue right drum meter shows the tank fill at work and at idle.
  `ProcessorBlockEntity.waterLevel()` gives a level from 0 to 32. The renderer uses the level
  from the server's update tag. A change in water amount requests an update only when it changes
  that level. The block entity saves the actual water amount (D568).
- The two thin columns ease to random heights during a run after the meters load. The targets
  depend on block position, column and game time. They change every 10 ticks. At powered idle
  the columns settle at their painted heights. The columns stay lit without blinking (D568).
- The console scrolls six rows of the readout strip during a run after the meters load. It
  settles on the first six rows at powered idle (D569).
- The start, working loop, finished and power-down events are separate. The start event is
  silent. The other events use lab sounds. The working loop stops when work stops.

`J/block/entity/ProcessorMachine.java` defines the parts, slots and upgrades.
`ProcessorBlockEntity` runs the extraction and owns the tank. `ProcessorMenu` sends tank readings
and time left. `J/client/processor/` draws the screen and the model.

### 4.3 Sequencer (26.2)

**Machine.** `J/block/entity/SequencerMachine.java` defines the Sequencer for the shared machine framework. The player places the base first. The door and the computer need the base. The monitor needs the computer. `SequencerBlockEntity` extends `MachineBlockEntity`, and `SequencerMenu` extends `MachineMenu`. The layout has 11 slots, including the chip and tank slots. The master has a 1,000 FE buffer. Sequencing and synthesis can run at the same time. The Sequencer adds their draw and the framework pays it from the buffer.

**Drive and sequencing.** `DriveData` is the immutable value of the drive's `projectnublar:disk_storage` item component. It stores DNA by species and variant in hundredths of a percent. Each entry caps at 100%. The drive also stores biome shares, tropical fish colours, clone counts, hatches by look variant and colour presets. The Sequencer assigns a UUID to an unnamed drive when a player opens its screen or submits an edit. Inserting a drive through a pipe or hopper leaves its ID as it was. See section 4.6 for the hatch ledger.

- `SequenceTask` runs one sample at a time. The drive sets the run time and the draw. See section 11.5 for the defaults.
- The run holds at completion if the leftover slot has no room. When space is available and the machine can pay for the tick, it consumes the sample, writes a new `DriveData` value to the drive and puts the empty tube or syringe in the leftover slot.
- Taking out or swapping the drive resets the run. A sample of another species or variant also resets it. Sequencing adds the species of an unidentified amber sample to the drive.

**Screen.** `J/client/sequencer/screen/SequencerScreen.java` lays out the frame on open and resize. The frame is 351 GUI pixels wide, or 320 in a window narrower than 351. `MachineScreen` supplies the status bar, warning tab and linked-machine tabs. `SequencePage`, `EditPage` and `LegacySynthesisPage` supply the three pages.

- Regular shows the scrollable drive entries, an animal card and a helix for run progress. The next input glows. The status chip shows the run state, and an event message shows new DNA. A display slot opens a pop-up with the machine slot and player inventory.
- Isolated shows genes and their completion. Select a gene to see its donors and the DNA each still needs. A narrow Sequence frame shows the list or the card. Back returns to the list.
- `nublar-gui` supplies the shared `NextInputGlow`, `EmptySlotIcon`, `StatusChip`, `EventMessage` and `SlotPopup` widgets. Its motion package supplies springs, easing and the client settings for reduced motion and contrast. The Sequencer supplies its own sprites.
- The animal card shows a model, period, diet and egg counts from the drive. A species record supplies the period. An animal with no species record shows Modern. `AnimalCardReloadListener` loads diets from `data/<namespace>/animal_card/<entity path>.json`. The server sends `AnimalCardSyncPayload` when a player joins and after a data pack reload. An animal without a card has no diet label.
- Edit has Basic and Advanced views. `EditModel` holds the candidate genome and calculates its mix, effects, risk and edit verdict. The server uses the same rules to check the edits it receives. The Synthesis page shows a one-line risk and gender summary. The 320-pixel Edit layout puts both view controls under the tabs and keeps the selected view, pick, open panel and colour try when the window crosses 351 GUI pixels. See section 11.6 for the Edit controls.
- `GeneDataReloadListener` builds an immutable `GeneTable` with each animal's gene data and the donors for each gene. `GeneDataSyncPayload` sends the server's data at join and after reload. A remote client uses the synced table. Single-player uses the loaded table. Isolated and Edit read the same donor data. `DriveData` averages the donors' DNA, or returns zero for a gene with no donors. The colour gene uses the sampled share of 15 tropical fish colours. A tropical fish syringe stores the pattern and base colours for the drive.

**World model.** The server counts open menus on the master. It syncs the screen-open flag, the game time of its last flip and the angle at that flip. `DoorSwing` gives clients the same angle at the same game time. A full swing takes 10 ticks. The screen-open state is not saved.

- `MachineBlockEntity.powerFlipGameTime()` gives the server game time of the last powered flag
  change. The server syncs the time on that edge. New and loaded machines start at
  `NO_POWER_FLIP` (`-1`). The machine does not save this time.
- The Sequencer plays its power-down sound once when its screens turn off, even when idle.
  An idle power loss causes no smoke or fault (D565).
- `ANIMATED` selects the block entity renderer while the machine is unfinished, working or
  dark from a power fault. It also selects the renderer for 60 ticks after work and while the
  menu is open or the door still moves. The Sequencer returns true from `hasScreens()`. This
  adds the power motion windows of 14 ticks on shutoff and 15 ticks on startup. It also keeps
  the renderer active while a powered job holds progress. Held progress alone sends no updates.
  At rest with `ANIMATED` off, `POWERED` selects the lit or unlit block model. The Processor
  always uses its renderer because it has no static model.
- `MachineRenderer` gives each rendered machine with screens a reusable `ScreenState`. It
  steps the state with frame time, work and power flags, and the age of the synced power flip.
  The state controls the glow pulse, picture squeeze and 10-tick housing and lamp fade. Its
  progress meters can hold a completed run and show a travelling light. `level` eases to a new
  fraction without either effect. The meters load over 24 ticks after the picture opens.
- `ScreenLayer` finds each model face by bone and texture box. It uses the cube's pivot and
  rotation to place the drawing. It draws colour, texture, readout and meter layers over the
  glass. It covers the glass in black and squeezes the picture as power changes. The shared
  renderer can use a lights-off base texture under the glow and submit the displays after it.
- `SequencerScreens` draws six readout rows on the monitor. They scroll during work and settle
  to the first six rows at rest. The horizontal meter shows sequencing first if both jobs run.
  It shows synthesis if that is the only job running. With neither running, it shows held
  progress in the same priority order. The monitor glow mask and the live monitor inks use
  1.3 times each colour channel, capped at 255 (D551).
- The computer screen has a left meter for sequencing and a right meter for synthesis. A run
  ring takes the place of the blue marks during work. The marks return at rest. Both screens
  close to a line and then a dot that fades to black. On startup they open from a dot to a line
  and then to the full picture.
- Use vanilla dye on any cell of the finished machine to colour its black panels. The master saves and syncs the dye. The renderer applies a dye mask. The idle model reads the colour from `MachineDyeCache` through a block tint.
- Pick block on any machine cell gives the creative item that places the assembled machine. This also works on an unfinished machine. The item places a full buffer and uses the standard configuration, including when the player picks with data.

### 4.4 Egg Printer and incubator

**Egg Printer in F1.7 (Minecraft 26.2)**

**Obtaining and assembly.** Craft and place the Base. Add the Needle, Platform and Body in any order after the Base.
The Body includes a cable port at the centre of the back face of the master block.
The port is part of the model. A Power Conduit can feed either cell of the printer's footprint.
`J/block/entity/EggPrinterMachine.java` defines the parts, the two-cell footprint and the 1,000 FE buffer.
The shared `MachineBlock` and `MachinePartBlock` handle placement. The model uses `base`, `rail`, `needle`
and `Panel` for the build parts and motion. The `power_port` bone is a child of `Body`.

**Usage.** Insert a dinosaur-embryo syringe and bone meal. A chicken or parrot in love mode supplies the embryo. The printer fills a gauge that holds 30 bone meal.
A run needs enough bone meal and room for both results. It pauses when power is absent and keeps its progress.
Remove the input syringe to clear that progress. The printer saves the installed chip and Leveling Sensor.
With the default config, a successful print takes 16 bone meal and returns an Unincubated Egg and an empty syringe.
The egg keeps the genome and starts with zero incubation progress. Without a Leveling Sensor, the default break chance is 10%.
A failed print uses the embryo, returns an empty syringe and leaves the bone meal in the gauge.
It sends shell particles and gives a Cracked Artificial Egg. Craft that egg into three bone meal.

**Screen.** The chip and Leveling Sensor slots sit side by side under the egg picture. The status chip sits at the top right.
The gauge and egg picture fill from the bottom. The screen reads progress and time from the server's print clock.
With power, a good egg in the output shows “Done” in green. A new good egg also shows the “Egg ready” message.
A cracked egg in the output shows “Print failed” in red. “No power” takes priority over either result.
The printer reports `NO_INPUT` when a valid syringe waits for bone meal.

**Motion and appearance.** An empty idle printer shows the plain ghost egg at about 35% opacity.
During a print, the needle and rail move over the platform. The printed egg grows from the platform.
The platform lowers for a print. The lid opens while a player views the screen or a good egg waits in the output.
Each change in the platform, needle or lid blend takes 10 ticks (0.5 s).
The renderer shows a whole egg for a good result and an empty platform for a cracked result.
The printer scales a tall egg to fit under the needle. The Tyrannosaurus egg uses about 83% of its normal height here.

`EggPrinterBlockEntity` syncs the egg display kind, species and three blends for the platform, needle and lid.
`PrinterFrame` samples them with the print clock, game time and partial tick.
`EggOnPlatform` resolves the species' item model. `CutEgg` clips the side faces and their UVs at the print height.
A cream cap covers the cut. The cut advances in steps of 1/64 model pixel.
At full print height, the renderer uses the original faces without a cap.
The cut changes only the printer view. The egg item and the placed egg retain their full size.

**Light and sound.** A powered idle printer shows steady lights. During a print, the red rows scroll up and the blue columns scroll left.
One lamp goes dark in sequence. The displays and lamps step every 10 ticks (0.5 s). Both meters fill with print progress.
When power fails, the housing darkens and the printer puffs smoke. The print loop stops and the power-down sound plays.
The printer plays separate sounds at the start, at a successful finish and when the lid opens or closes.
A failed print plays the turtle egg break sound through the printer's break event.

**Incubator in F1.8 (Minecraft 26.2)**

**Obtaining and assembly.** Craft and install the Base, Nest, Lid, Arm Base and Arm in that order.
Each installed part shows as it goes in. A creative-only item places the full machine.
The six-cube `power_port` bone shows with the Base. Two outline boxes follow the sloped arm brace.
`IncubatorMachine` defines the parts, a footprint two blocks wide and one block deep, and nine tasks.
`IncubatorBlock` and `IncubatorBlockEntity` live in `J/block/entity/` and use the shared machine framework.

**Incubation.** Put an Unincubated Egg on the bed. The bed holds up to nine eggs with any container.
The built-in lamp takes 30 minutes. Warm, Warmer and Hot Bulbs take 25, 20 and 15 minutes by default.
The dev bulb takes 200 ticks (10 s). The four lamp tiers draw 20, 25, 33 and 46 FE per working tick.
The dev bulb uses the hot draw. The buffer holds 1,000 FE. A container adds no draw.

The gauge holds 100 units, 150 with a Small Container and 200 with a Large Container.
An item in `projectnublar:plant_matter` gives one unit. The default drain is two units per minute while any egg advances.
The current fill stays when a smaller container lowers the limit. The gauge can take more when it falls below that limit.
Hoppers and pipes can supply plant matter. The bed and upgrade slots are closed to automation.
The three survival bulbs and two containers show a white effect line on the item. The dev bulb has no effect line.
The former iron and gold plant tanks have no items or recipes in this build.

An egg stalls without power or plant matter. A stall of five minutes or a failed `GenomeRisk` roll at completion leaves a Cracked Artificial Egg.
The cracked egg keeps its place until a player removes it. Its nest model keeps the species and shows crack stage 2.
A successful egg becomes an Incubated Egg. An egg leaves the bed with its progress in whole percent.
A bulb swap rescales each run to keep its progress, with rounding to the nearest tick.
The machine raises `NO_POWER` and `NO_PLANT_MATTER`. An empty bed adds no egg fault.

**Bed and screen.** The bulb and container slots sit at the bottom right. The Incubator takes one plant matter item per tick, so the slot, the number, the bar and the bed change together. `LeafPattern` draws the plants by the formula of the original bed shader, with a pattern from the position of the Incubator; `PlantBed` holds the texture while the screen is open.
A green check or red cross marks the spot under the held or dragged egg. The bed keeps its colour.
The slots, bar and chip lie outside the placement area. Leaf strips can intersect the egg or claw.
The cue checks the full fit rule when the cursor position on the pane, the egg or the bed changes.
A green cue takes priority over the edge of an existing marker. The server checks the fixed scan before it tries 24 random directions.
`PlaceIncubatorEggPacket` places the held egg. `MoveIncubatorEggPacket` moves an incubating egg to a valid spot.
A click can take a ready or dead egg through the normal inventory rules. An invalid drag leaves an incubating egg at its old spot.

The tooltip shows the species, progress and time left when it incubates. The time rounds up to a whole second.
Shift replaces the DNA prompt with the genome lines. The status chip gives a fault priority over “Egg died”.
It shows “Egg ready” in green for a ready egg when no higher-priority state applies.
Each result gives one message, including under a fault. The messages do not interrupt idle narration.
Plant intake uses an eight-tick (0.4 s) icon tween with `Easing.STANDARD`. Messages and the 14 fps run icon use Egg Printer timing.

**Egg pose and clearance.** The eggs draw at half size and lie along the claw's approach direction.
The approach pitch is 25° to 80°. The yaw offset is at most 60° from the line to the arm and turns from +z toward +x when positive.
The two arm links are 10 model pixels each. The wrist lies along the egg direction at egg length minus 1.5 px plus 4.975 px.
The shape-specific grip angles are 23.41°, 11.9°, 15.99°, 15.99° and 7.91° for round, tall_3, normal, velociraptor and tyrannosaurus.
The fully open claw angle is a start value of 40°. The fit rule checks the egg under the lid and the claw's reach and turn.
`ArmClearance` tests the model boxes with a placement clearance of 0.1 px. Four heights are used for the reach checks.
Sweeps of hand-filled beds allow a claw overlap of up to 0.4 px. A rotating egg can dip up to 0.47 px into the tray.
The strict layouts fit nine eggs of each shape and a mixed set. Random fills can stop below nine.

**Arm and lid.** The arm picks the eligible egg that waited longest. The server chooses at random among ties.
An egg becomes due after 6,000 paid incubation ticks since its last turn. A chain visits a place at most once.
The lid rises 16 px (one block) over 20 ticks (1 s). It opens for the menu or the arm and reverses from its current height.
The arm waits for the lid before it turns. An open lid can shorten the first turn's wait.
The claw moves up to a carry height, across and down. Its yaw and slope interpolate separately, with yaw taking the short path.
`ArmSolver` solves the joints each frame. `ArmTimeline` samples the motion from game time and the partial tick.

| Motion | Ticks | Seconds |
| --- | ---: | ---: |
| First turn from a shut lid | 155 | 7.75 |
| Each next turn | 110 | 5.5 |
| Nine turns from a shut lid | 1,035 | 51.75 |
| Return | 65 | 3.25 |
| Lid hold from the start of the return | 50 | 2.5 |

The claw closes, spins the egg 180° in 50 ticks, and opens. By default, a free egg rocks up to 4° every 30 to 90 seconds while its clock runs.
The wobble eases to zero over the ten ticks before the grip. The egg stays steady through release and regains its wobble over ten ticks.
The stamp starts on the upper side and turns under the egg after a half turn.
An unknown species draws the shape of its spot in white.
The raised `bedding` strips show while the gauge holds plant matter. The tray keeps its painted surface.

**Light, glass and sound.** A finished Incubator with power emits light even with no eggs.
The base, warm, warmer and hot tiers emit levels 9, 11, 13 and 15 by default.
`IncubatorBlock.LIGHT` stores the level from 0 to 15. `adjustLook` sets it to zero when the machine loses power.
The renderer draws all installed parts, including at rest. The moving cover carries the glass and lamp cap.
The lamp colours are start values. In tier order they are `#FFF4D6`, `#FFD84A`, `#FF9A2E` and `#FF5A1F`.
The blue world screen fills six rows from the bottom for the most advanced egg. At idle it shows the steady texture.
Beyond 48 blocks the screen uses the steady texture. A light blue body uses the royal blue screen shade.
The dye mask includes the pedestal ribs. The cable port keeps its colour. Click the closed-dome area to choose the glass zone, even while the lid is open.
The undyed dome uses the separate see-through texture. Dyed glass uses a white mask with dye alpha 115, fitted to the approved picture.
The glint colour mixes 94% white into the glass dye and uses alpha 105. White and yellow can give darker glints over a pale egg in the sheet checks.
The glass pass draws after the eggs and writes no depth. The glints draw over the dyed mask.

The machine darkens and puffs smoke on power loss. Its housing lights fade for 10 ticks.
The screen keeps the last powered progress rows during the fade. A client that first sees an unpowered Incubator uses unlit rows.
The nine sound events cover heater start, hum, egg placement, egg ready, egg death, arm movement, lid opening, lid closing and power down.
The hum loops on the client and has two recordings. The lead picked six of the sound files by ear (D1069).

**Save and sync.** A loaded mid-turn bed keeps its egg places, wait counts and spin angles.
`ArmEvent` carries the kind, egg place, start game time, chain step, two hand poses, grip angle, starting spin and turned mask.
Clients sample the same event instead of receiving a pose every frame. The server sends changes at turn and return edges.
The save keeps the lid target and restores it settled. An event from a later game time resets to rest and leaves the egg eligible to turn again.
Removing the target egg makes the arm return. A command can insert an egg without a spot. That egg can incubate and be taken, but has no marker, model or turn.
The version 1 fixture checks a mid-turn save with three occupied slots, including a dead egg and a lifted lid.
It uses slots 1, 4 and 7, an orange body and light blue glass. The turn starts at tick 5,000,000 in the fixture.

### 4.5 Power

- Four machines call `internalExtract(calculateEnergyConsumption(), true)` `[v]`. The `true` means simulate, so machines never drain power.
- The four call sites are Processor `:93`, Sequencer `:212`, EggPrinter `:102` and Incubator `:311`.
- In `J/block/entity/GeneratorBlockEntity.java:76-90`, coal gives 4 FE one time each second `[v]`.
- The creative generator adds 999999 FE each tick.
- The generator does not save its stored energy (`:58-65`). `updateBlock()` runs each tick.
- In `J/block/entity/BlockEntityElectricFencePole.java:111,225`, a pole holds 350 FE `[v]`. A powered pole drains 10 FE each tick.
- One pole uses 200 FE each second. Coal supplies 4 FE each second.

### 4.6 Data model

- **`DNAData`** holds the entity type, percentage, variant, fossil piece, quality and embryo flag for a sample.
- **`DinoData`** (`J/api/dinosaur/DinoData.java`) holds the genome. Tubes and eggs carry it in the `projectnublar:dino_data` item component. Its save and network codecs carry the base dinosaur and its share, donor shares, number-gene overrides and incubation progress and time left. The base share has its own field. The codec also reads old genomes that kept the base share with the donors.
- Optional fields hold player colours by variant and layer, the gender choice and sure flag, look choices, the source drive UUID and the animal's rolled variation. A layer colour has RGB, saturation, opacity and tint strength. The look choices hold the Phenotype (whole variant, named variant and layer picks), horn set, horn colour, yellow horn tips, special genes and a picked pigment condition. The genome also holds two copies of each of the four pigment genes, and in an egg the pull of the fossil biomes on them. Copying the genome keeps these fields.
- **`DriveData`** is immutable. On an accepted edit the server adds the UUID of the drive in the slot to the genome. The edits belong to that drive: with another drive in the slot the Edit tab and Begin start from a clean genome (`EditRules.ownEdits`). `HatchLedger` saves pending counts on the server by drive UUID and species. A successful hatch adds one count and records its look variant. A genome with no source drive adds no count. The Sequencer collects pending counts into a new drive value and clears them from the ledger. Copies share a UUID and the unlocks already stored on them. A pending count is collected once.
- **Rules.** `EditRules`, `GeneValues`, `GenomeRisk` and `CloneRoll` live with the genome in `J/api/dinosaur/`. `EditRules` checks what a drive allows. `GeneValues` combines the donor effects, rolled random-gene values, edits and trade-offs. The server config supplies the gates and risk coefficients.
- **Rebuild.** `GenomeEffects` in `J/entity/dinosaur/` rebuilds derived stats on the first server tick and after a genome, growth stage or data change. A stamp lets it skip an identical rebuild. It applies the species base, gene effect, growth factor and rolled variation, and caches the gene factors that the animal uses.
- **Hatch.** `PlacedEggEntity` calls `EggHatch.roll` on the server, which calls `CloneRoll`. The roll makes a copy for the animal and stores its stat and size factors, gender, risk behaviour, random-gene values, natural layer colours, horns, yellow horn tips and pigment look in `CloneVariation`. The pigment look holds the strength of the conditions, the places of white patches, a vitiligo and the second half of a chimera. `PigmentRoll` rolls the two copies of each pigment gene. The egg carries the genome before those rolls. The hatch also records the drive tally in the ledger. Breeding also calls `CloneRoll` so each young animal rolls its own variation.

---

## 5. Fences and feeder

### 5.1 Fences

- Low-security posts are 3 blocks high and have 2 wires per block of height, 6 wires in total. High-security posts are 8 blocks high and have 1 wire per block, 8 wires in total (`J/block/api/EnumConnectionType.java:8-9`). The original 1.12.2 fence has the same counts.
- The wire spool links posts that are up to 15 blocks apart (`J/block/ElectricFencePostBlock.java:133-200`).
- A powered wire gives 1 THORNS damage and knockback (`J/block/api/BlockConnectableBase.java:75-111`).
- `BlockConnectableBase.java` has 171 lines of code in comments. Ladder climbing is one example.
- `ElectricFencePostBlock.java:224` has a forced `|| true` from commit 511c1d8.
- A right-click on a broken wire stub restores it on both loaders (common code). Only Forge restores a wire when a player uses the spool on a block face next to it (`F/event/CommonForgeEvents.java:39-75`).

TODO comments in the fence code:

| Location | Text or topic |
| --- | --- |
| `BlockConnectableBase.java:90` | Damage |
| `BlockConnectableBase.java:94,437` | Particles and sound |
| `Connection.java:137` | `fix this` |
| `Connection.java:270,277` | Energy |
| `ElectricFencePostBlock.java:258` | `verify if our block?` |
| `BlockEntityElectricFence.java:114` | `Add more randomness` |

The `rft/adversing` branch rewrites this area (section 2.3).

### 5.2 Reference: the original fence design

These points are from the wiki article and the 2019 demo video. A feature-by-feature comparison with the 1.12.2 code and the rewrite is in `research_notes/Fence parity 1.12.2/`, and plan module B15 makes that comparison its parity baseline (2026-10-10):

- Wire runs between poles go in all directions and can incline.
- Each connection has 16 small collision boxes in each block. The rewrite uses 8.
- Player ray tracing rotates the ray into the axis of the wire. The rewrite ports this as `RotatedRayBox`.
- A player can break one wire in a block and leave the other wires.
- A broken wire bends at the break. Spark particles appear at the break point.
- Pole yaw is the angle between the first two connections of the pole. A right-click rotates the pole 180 degrees.
- The demo captions are Powering ("actual powering method is still WIP"), Unpowering, Replacement, Item Animation and High security fences.
- A powered pole shows a light.

### 5.3 Carnivore feeder

- `J/block/entity/DinosaurFeederBlockEntity.java` has 3 slots and no GUI. `createMenu` returns null (`:88-90`).
- A right-click changes the open state and the full texture (`:116-128`).
- `getItem` has `case 3` where `case 2` belongs (`:140`).
- `J/block/DinosaurFeederBlock.java:43-57` stores the `ItemStack` object of the player. Then it shrinks that same object.
- The block entity does not save its contents (`:92-97`).
- `J/entity/ai/tasks/EatFromMeatFeeder.java:48-50` calls `foodMap().containsKey(ItemStack)` on a `Map<String, Double>` `[v]`. The result is always false.
- The loop at `:55-62` removes items and never increases hunger `[v]`.
- The range test `<= 2` (`:41`) does not agree with the walk target of 3.
- `NearestFeederSensor.java:43,60` keeps the position in a cache with no time limit. It prints on each sensor tick (`:68`).
- The block entity id is `carrnivore_feeder_one` (`J/init/BlockInit.java:46`) `[v]`. The spelling is wrong.
- The item id `iron_plant_tank_ugprade` also has a spelling error (`J/init/ItemInit.java`) `[v]`.

---

## 6. Dinosaurs

### 6.1 Classes

- `J/entity/dinosaur/Dinosaur.java:86` is abstract. It extends `TamableAnimal` and implements `GeoEntity` and `SmartBrainOwner`.
- `CarnivoreDinosaur` has Tyrannosaurus, Velociraptor and Dilophosaurus.
- `HerbivoreDinosaur` has Brachiosaurus, Triceratops and Gallimimus. The Gallimimus class is in the `omnivore` package.
- All six register as `MobCategory.MONSTER` with placeholder hitboxes (`J/init/EntityInit.java:30-39`).
- The mod has no natural spawning. A dinosaur comes from an egg or from `/summon`.
- Only the egg and breeding set `DINO_BEHAVIOUR`. A dinosaur from a different source has behaviour data of zero.
- The behaviour JSON is the same for all six: 200 health, attack 5, speed 2.0 and aggression 80.

| Species | Animations missing | Layers registered (`J/api/dinosaur/SpeciesLayers.java`) | Notes |
| --- | --- | --- | --- |
| Tyrannosaurus rex | none | 9, plus `feet` and `yellow` for males only | The only species with sound events (`SoundInit.java:15-21`). The repository has 37 `.ogg` files |
| Velociraptor | `getup`, `flinch` | `base` only. Comments disable the others at `:58-68` | |
| Dilophosaurus | `roar`, `getup` | 14, with no `base`. All four frill variants draw together | Issue #60 |
| Triceratops | `run`, `flinch` by those names (section 8.5) | `base` only. The comment at `:97` says "WHY NO WORK FOR TRICERATOPS?" | |
| Brachiosaurus | none | 6 | The bones are `head1` and `head2`, so the head position code does nothing |
| Gallimimus | `drink`, `eat1`, `getup`, `dead`, `roar` | 11 | Issue #59 |

Render scale constants:

| Species | Constant |
| --- | --- |
| Tyrannosaurus | +1.0 |
| Velociraptor | +0.6 |
| Dilophosaurus | +0.5 |
| Gallimimus | +1.0 |
| Triceratops | +2.0 |
| Brachiosaurus | +2.5 |

The growth render scale is 0.25, 0.5, 0.75 and 1.0. The age thresholds are -18000, -12000 and -6000 (`Dinosaur.java:888-914`). Hitboxes never scale.

### 6.2 Brain (`Dinosaur.java:482-586`) `[v]`

**Sensors:**

- water, radius 20
- feeder, radius 20
- living entities that are near
- food item
- fence blocks that are near, radius 10, only while the animal starves

**Core behaviours:** `DinosaurLookAtTarget`, `MoveToWalkTarget`, `SetHunting`, `SetWalkTargetToWaterSource`, `WalkToNearestFeeder`, `SetWalkTargetToFoodItem`, `FollowParent`.

**Idle behaviours:** a `FirstApplicableBehaviour` of `Drink`, `EatFromMeatFeeder`, `Eat`, `Rest`, `GettingUpFromRestBehaviour`, `SoloHuntingBehaviour` and `SoloHuntRoamBehaviour`. A random walk follows.

**Fight behaviours:** `InvalidateAttackTarget`, `SetWalkTargetToAttackTarget`, `BreakFenceBehaviour`, `AnimatableMeleeAttack`.

**Not in any brain:** `StartTurfWar`, `LargeCarnivoreFight`, `SetMateFromNearbyDinosaurs`, `IdleAnimationBehaviour` and `ThreatDisplay`. A comment disables `ThreatDisplay` at `:529`.

| Subsystem | Status | Evidence |
| --- | --- | --- |
| Thirst | Working | `Drink.java`. The walk target is "within 3" but `Drink.java:47` needs distSq <= 5. The animal may stall `[inf]` |
| Hunger, dropped food | Working with a flaw | `DinoNeedsUtils.java:185` sets `IS_HUNGRY`. No code clears it `[inf]` |
| Feeder | Broken | Section 5.3 |
| Stamina and sleep | Partial | The client animation predicate writes `SHOULD_TICK_STAMINA` (`Dinosaur.java:168-172`). No code sets `IS_EXHAUSTED` |
| Growth | Partial | `readAdditionalSaveData` reads all four age flags from `baby_age_boolean` (`:318-321`). A hatched dinosaur is an adult (see section 6.4) |
| Hunting | T. rex only | `VelociraptorEntity.java:15-21` and the Dilophosaurus override ignore the parent result `[v]`. Roaming applies to all species, not only carnivores (`:565`) |
| Fence breaking | Partial | `BreakFenceBehaviour.java:71` sends a message to all players |
| Aggression | Computed, not used | No retaliation behaviour exists |
| Social | Stub | `tickSocial()` is empty (`DinoNeedsUtils.java:245`). `isSociallyDrained` reads `STAMINA` (`:139`) `[v]` |
| Mating | The brain cannot reach it | `nextInt(1,2)` always gives 1 (`Dinosaur.java:877`). `isMate` compares UUIDs with `==` (`:1035`) |
| Turf wars | Not connected | `StartTurfWar.java:72` rolls 0 to 2. `LargeCarnivoreFight.java:100-110` handles 1 to 3 |
| Taming | Stub | No code sets `PLAYER_REPUTATION`. `Dinosaur.java:840` returns early |
| Multipart | Stub | Only T. rex declares a head (`TyrannosaurusRexEntity.java:30-33`). No code calls `resetParts()`. The send methods at `PartEntity.java:222-233` are empty |

### 6.3 Rendering

- `DinosaurRenderer.createLayers` builds the layers one time for each shared renderer. It uses the first entity that draws (`J/client/renderer/DinosaurRenderer.java:73-75,91-93`).
- As a result, layers that depend on gender are wrong for each other animal.
- Each layer draws a tinted pass and then a white pass (`:49-50`).
- `DefaultedEntityGeoModel` expects `textures/entity/<species>.png`. `ClientRegistrationHolder.menuScreens()` makes an alias for those files at runtime (`:58-63,103-108`).
- `RUN_ANIM` exists and no code uses it. The comment at `Dinosaur.java:166` says "TO-DO: Fix running animation".
- Flinch lengths are hard-coded: 34, 39 and 39. Each other species has 0.

### 6.4 Other entity bugs

- `DinoBehaviourData` writes `default_stamina` and reads `default_energy_capacity` (`:101,53`). M0.B00 fixed this bug. It removed `DinoBehaviourData` and both keys.
- `HAS_GROUP` and `IS_GROUP_LEADER` both use the memory id `is_pack_leader` (`J/init/MemoryModuleTypeInit.java:98,100`) `[v]`.
- 12 memory types appear only at registration. 7 memory types have readers and no writers.
- At `AttributesInit.java:25`, the trust attribute uses the hunger translation key.
- `tickDeath()` is empty (`Dinosaur.java:139`). Dead dinosaurs stay in the world.
- At `Dinosaur.java:974`, `getFoodProperties()` is null for wheat. This likely throws an exception `[inf]`.
- No code reads `R/data/projectnublar/config/hunt_score_config.json`. The values are hard-coded at `DinoNeedsUtils.java:101,107`. M0.B00 removed `hunt_score_config.json`. On 26.2, the values are hard-coded at `J/util/DinoNeedsUtils.java:123,129`.
- Each dinosaur has three sensors that scan blocks. Each scan covers about 70k, 70k and 9k blocks. This is a performance risk.
- `DebugStick` prints to the chat of all players.
- `IncubatedEggItem.java:39-44` spawns the dinosaur and does not call `setBaby`. A hatched dinosaur is an adult, so growth does not start.
- `FenceAwareNodeEvaluator.java:16` calls the path check for one block. That call skips the vanilla check of the body size. A large dinosaur can find a path through a gap of one block.
- `DinoNeedsUtils.java:160-169` kills a dinosaur on the next hunger tick after hunger reaches 0. The fence attack needs a starving dinosaur, so it almost never occurs.
- `Dinosaur.java:874-877` gives the young the `DinoData` object of the mother, not a copy. A change to the gender of the young also changes the mother.
- `Dinosaur.java:580` sets the run state when a chase starts. No code clears it. Stamina decreases at two times the rate until the chunk loads again.
- No code uses `F/entity/DinosaurPart.java`, `IDinoPart`, `IMultiPartDino`, `DinoTexture` or `EntityColorStore`.

Debug output locations:

- `DinoNeedsUtils.java:162-166,252`
- `WalkToNearestFeeder.java:63`
- `NearestFeederSensor.java:68`
- `SoloHuntingBehaviour.java:88`
- `LargeCarnivoreFight.java:47,101,105`
- `BehaviourDataReloadListener.java:107,112`. M0.B00 removed this file.

---

## 7. Reference behaviour

This section gives the target numbers. The sources are:

- the 2022 Cloning Guide video (original mod, 1.16)
- the Mob Genetics guide
- the design documents
- the feature documents

### 7.1 Cloning Guide (2022)

| Machine | Parts, in order | Defaults | Upgrades |
| --- | --- | --- | --- |
| Fossil processor | Base, body, lid, tanks | A run takes 4 minutes. The tank holds 2 buckets. The filter sets the yield and it wears. An iron filter gave 2 genetic data and a diamond filter gave 5 | Tanks: 3 buckets, then 4 with diamond. Chips: iron 3 min, gold 2 min, diamond 1 min |
| Sequencer | Base, door, computer, monitor. The monitor goes after the computer. Dye changes the computer colour | Hard drive 10 s for each sample, SSD 5 s. Synthesis takes 10 minutes | Tanks: 150, 200, 250 and 300% (iron, gold, diamond, netherite). Chips: iron 7 min, gold 4 min |
| Egg printer | Base first. Then needle, platform and body in any order | A print takes 10 minutes. 10% of eggs break | The leveling sensor prevents breaks. Chips: iron 8, gold 6, diamond 4 min |
| Incubator | Base and nest, lid, lift, arm base, arm | 3 eggs. About 30 minutes (18 s for each percent). 100 plant matter | Containers: 6 and 9 eggs. Bulbs: 15, 12 and 9 s for each percent. Tanks: 150 and 200 plant matter |

Rules that the video shows:

- Fossils were in stone, sandstone and terracotta.
- A syringe on a mob gives the DNA of that mob.
- An embryo needs a chicken or parrot in love mode.
- A player can use the base dinosaur only at 50% or more.
- More donor slots become available as the dinosaur percentage increases. The total must be 100%.
- Each dinosaur has a primary colour layer and a secondary colour layer. More donor DNA gives a larger colour change.
- A player can select the gender at 80%.
- To isolate a gene, sequence each animal that has the gene to 100%. Colour needs each tropical fish colour.
- An artificial egg and a DNA tube in a crafting grid give the unincubated egg.
- The egg position in the incubator screen sets the egg position on the bed. An arm turns the eggs.

The rewrite already agrees with the times for the processor, drives, synthesis, printer and incubator.

### 7.2 Screens in the video

- **Processor.** A water gauge (500 mB / 4000 mB with diamond tanks), a filter slot and a 3x3 output grid.
- **Sequencer tabs.** Sequence, Edit and Synthesis. The Sequence tab has a Regular view and an Isolated view.
- **Isolated view.** It lists genes with a percent, for example Immunity 50%. It lists the animals that the gene still needs, for example Pig 100% and Turtle 0%.
- **Edit tab.** It has an entity preview with a player for scale, donor sliders and a list of sequenced animals.
- **Effect text.** The Edit tab shows effects such as "Speed +3%" and "Size -5%" with colour samples.
- **Advanced view.** A Basic/Advanced switch opens a chromosome grid, "Gender: Random" and "Reset Gene".
- **Synthesis tab.** It has gauges for Water, Sugar, Bone Matter and Plant Matter. Each gauge has its own input slot.

### 7.3 Values from the design documents

- **Roadmap ("Release Plan").** Beta is Tyrannosaurus, Velociraptor, Brachiosaurus, Triceratops and Dilophosaurus.
- Release 1 adds Compsognathus, Gallimimus, Microceratus, Mosasaurus, Parasaurolophus and five plants.
- Pteranodon is in Release 2. The summary page of the design document lists it in Release 1. The plan puts it in Release 1 (D484).
- The plan continues through Releases 2 to 13, X and NVR.
- Issue #6 gives hunger and saturation values for each clade and size class.
- Issue #1 gives the fossil rarity formula: ore rarity x period rarity x species weight x piece weight x quality weight.

Species temperament from the design document, each out of 10:

| Species | Aggressiveness | Intelligence | Group tendency | Metabolism |
| --- | --- | --- | --- | --- |
| Tyrannosaurus rex | 7 | 3-4 | 2-3 | 7-8 |
| Velociraptor | 7-9 | 6-8 | 6-9 | 5-6 |
| Brachiosaurus | 1-2 | 0.5-1 | 5-7 | 8-10 |
| Triceratops | 5-7 | 1-2 | 6-7 | 5-7 |
| Gallimimus | 1-3 | 2-3 | 7-10 | 7-8 |
| Dilophosaurus | 5-6 | 2-4 | 3-5 | 4-6 |

### 7.4 Cloning Process spec against code

Source: `_Cloning Process.docx` in the feature document folder. The code values are from `J/init/ItemInit.java:20-59`, `J/item/TankItem.java` and the block entities `[v]`.

| Value | Spec | Code | Match |
| --- | --- | --- | --- |
| Filter efficiency | Iron 25%, gold 50%, diamond 100%. A worn filter decreases to 25% of its base | On 26.2, fresh filters add 15%, 20% or 25% to the input yield (lead, D257). Wear reduces the bonus. See 11.4 | No |
| Processor tank | 2, 3, 4 and 8 buckets. Netherite is "possible" | 2, 3, 4 and 8 buckets by default | Yes |
| Processor time | 4, 3, 2 and 1 minutes | 4, 3, 2 and 1 minutes by default | Yes |
| Storage device | Hard drive 10 s, SSD 5 s. The item stores the data. An "Ender SSD" may follow | Hard drive 10 s, SSD 5 s by default. The item stores `DriveData` in its `disk_storage` component | Yes |
| Synthesis time | 10, 7 and 4 minutes. No diamond tier | 10 minutes with no chip. Iron, gold and diamond give 7, 4 and 2 minutes | Partial |
| Sequencer tank, matter | 16, 24, 32, 40, 48 | 16, 24, 32, 40. No netherite tank | Yes, without netherite |
| Sequencer tank, water | 1, 1.5, 2, 2.5 and 3 buckets | 1000, 2000, 3000 and 4000 mB | No |
| Synthesis output | A syringe with a dinosaur embryo. The egg printer uses it | A test tube with `DinoData` (`SequencerBlockEntity.finishSynthesis`). A crafting recipe joins it with a blank artificial egg | No |
| Dyeable sequencer | A right-click with dye colours the black sections | Use dye on any cell of the assembled machine to colour the black panels | Yes |
| Egg printer time | 10, 8, 6 and 4 minutes | Same | Yes |
| Cracked eggs | 10%. 0% with the leveling sensor | Same. The code does not save the sensor | Yes |
| Incubator capacity | 3, 6 and 9 eggs. The spec says the 6-egg tier "NEEDS FIXING" | Up to nine eggs with any container (section 4.4) | No |
| Incubation time | 18, 15, 12 and 9 s for each percent | 30, 25, 20 and 15 minutes per egg by default | Yes |
| Incubator plant matter | 100, 150, 200 | 100 with no container, 150 with Small Container and 200 with Large Container by default | Yes |
| Incubator arm | The arm reaches each egg in range, with no preset positions | The placement and motion rules check the model boxes for each chosen spot | Yes |
| Cross-machine tabs | The player changes between linked machines and stays in the screen | The framework menu links assembled machines on the same power network | Yes |

The Sequencer takes one water bucket from the ingredient slot when the tank has room for 1000 mB. It leaves an empty bucket in the slot.

The spec contains one image. It is a strip of tab icons (egg, bone, DNA, nest) in active and inactive states. The icons are for the cross-machine tabs.

### 7.5 Vanilla Animal DNA Effects against code

Source: `Vanilla Animal DNA Effects.txt`, 35 animals. Code: `F/datagen/GeneDataProvider.java` `[v]`.

**Entry errors.** In four values, a percentage seems to be in the place of a multiplier:

| Animal and gene | Code | Table |
| --- | --- | --- |
| Turtle health | 0.75 (`:235`) | +75% |
| Rabbit size | 0.75 (`:174`) | -75% |
| Spider nocturnal | 0.75 (`:201`) | +75% |
| Cat size | 0.6 (`:49`) | -60% |

**Wrong gene.** Chicken has size 0.5 (`:56`). The table says intelligence -50%.

**Different values:**

| Animal and gene | Code | Table |
| --- | --- | --- |
| Wolf tamability | 2.75 | +100% |
| Polar bear speed | 1.5 | +20% |
| Panda speed | 0.8 | +10% |
| Panda fertility | 0.7 | -25% |
| Bee health | 0.5 | -30% |
| Hoglin heat resistance | 1.5 | +55% |
| Hoglin tamability | 0.5 | -75% |
| Hoglin aggression | 1.85 | +87% |
| Mule fertility | 0.5 | -40% |
| Ocelot tamability | 0.7 | -35% |

**Values that the code does not have:**

- horse speed +15%
- dolphin intelligence +75% and group size +20%
- parrot domesticity +30%
- polar bear aggression +45%

**Empty entries.** Axolotl, goat, glow squid and mooshroom.

**No entry.** Frog, camel, sniffer, armadillo, nautilus and villager. The table says the villager "randomizes everything every time it's used".

**Not in Minecraft 1.20.1.** Armadillo, nautilus and the wolf coat variants in the table.

**Genes in the table that the registry does not have:**

- food detection
- water detection
- poison resistance
- gestation time
- vision (low light and movement-based)
- egg clutch
- energy
- thirst

**Names that differ:**

| Table name | Registry name |
| --- | --- |
| fire resistance | `heat_resistance` |
| domesticity | `tamability` |
| group size | `herd_size` or `pack_size` |
| hunger | `stomach_capacity` |

**Behaviour effects that have no gene:**

- grass eating (cow, sheep, goat)
- mushroom eating (mooshroom)
- poison bite (bee, cave spider)
- item carrying and spit (llama)
- sound imitation and cocoa allergy (parrot)
- clucking (chicken)

### 7.6 Other feature documents

| Document | Content | Code |
| --- | --- | --- |
| `## Special Genes.txt` | Seven special genes with donor animals. See the list below this table | None. Cuttlefish, reed frog, tree frog and pit viper are not vanilla animals |
| `Primary Sources of DNA.txt` | Fossil blocks, trace fossils, plant fossils, amber, frozen sources and skeletal structures. See the list below | Bone pieces and amber blocks only |
| `Dino VFX.txt` | About 25 effects. See the list below | The mod registers no custom particle types |
| `Idea False Eggs.txt` | Nest training and clutch control with empty printed eggs. Hatch and fertilisation success rates | None |
| `Paleo-Illagers.txt` | Hostile paleontologist illagers at digsites. An "ancient plight" effect that spawns fossilised raider skeletons | None |
| `Release Plan.txt` | Section 7.3 | |

Special genes:

| Gene | Donor | Effect |
| --- | --- | --- |
| Camouflage | Cuttlefish | Compatible with four species |
| Gender swapping | Common reed frog | A group test that takes 10 days |
| Bioluminescence | Glow squid | Cosmetic only |
| Lysine contingency | None named | The animal needs lysine or it dies |
| Poison | Cave spider, bee | A bite or spit gives poison |
| Hyper intelligence 1.0 and 2.0 | Camel, parrot, wolf, fox, mule | See below |
| Thermal detection | Tree frog, squid, glow squid, salmon, pit viper | The animal senses players through walls |

Hyper intelligence gives these abilities:

- The animal opens doors.
- The animal steals from chests.
- The animal detects electric fences that have no power.
- The animal gets +15% intelligence and detection.

Primary Sources of DNA:

- The fossil block has 3 qualities: good, average and poor. A loot table uses position, biome and depth.
- Bone pieces: skull, ribcage, foot, arm, leg, tail, spine.
- Trace fossils: shell, footprint.
- Plant fossils: wood, leaf, fruit.
- Secondary sources: amber, frozen flesh, frozen plants.
- Special source: skeletal structures.

Dino VFX examples:

- roar spit and drinking drips
- blood overlays and plant particles
- breath effects and air trails
- footprints that fade
- screen shake with a config switch
- dust trails and a snow overlay
- sleep effects
- a Dilophosaurus spit projectile
- splashes and water ripples

### 7.7 Park-system diagrams

Seven diagrams (`image.png` to `image7.png`) model the control systems of the film park. No code implements them. Fence power is the only related system.

| Diagram | Content | Possible mod feature |
| --- | --- | --- |
| Master control overview | Command layer, redundancy, integration bus, seven core systems | Top-level park manager |
| Command centre | Command engine, scheduler, event log, authentication with clearance levels 1 to 5, recovery | Tablet park manager, access levels |
| Power management | Geothermal main supply, auxiliary backup, emergency units. Three primary grids and an emergency grid. Load balancing. Failover and restart sequence | Generators, pylons, sectors, power loss |
| Security | 24 fence sectors, 10,000 V control, integrity monitoring, moat control, cameras, doors, intrusion alerts, lockdown | Fence sectors and breach alerts |
| Tour management | Vehicles that follow a track, scheduling, exhibit timing, safety stops | Tour vehicles |
| Communications | Radio, phones, intercom, emergency alerts | Notifications |
| Lab data model | See the list below | Fields for `DNAData`, `DinoData`, the incubator and specimen tracking |

The lab data model has these records:

- DNA sequence library: completeness ratio, source amber
- gene modification records: frog DNA markers
- incubator control: temperature, humidity, rotation
- embryo tracker: viability score
- specimen records: genetic purity, lysine dependency
- breeding control

### 7.8 Tyrannosaurus card against code

Source: `Tyrannosaurus.docx`, a draft card from the project board. The card dates from 2024-04-21 and its last edit was on 19 March.

Code sources `[v]`:

- `R/data/projectnublar/config/dinosaurs/tyrannosaurus_rex_config.json`
- `J/init/EntityInit.java`
- `R/assets/projectnublar/animations/entity/tyrannosaurus_rex.animation.json`
- `J/config/FossilsConfig.java` and `J/api/FossilPieces.java` on `fossils-1.20.1`

| Value | Card | Code |
| --- | --- | --- |
| Clade, genders | Tyrannosauridae. Male and female | No clade field. A gender gene |
| Health | 155 | `max_health` 200, the same for all six species |
| Health regen | 15 ticks for each half heart | `health_regen` 5.0 |
| Damage | 16 | `attack_damage` 5.0 |
| Defense | 12 | `resistance` 2.0 |
| Speed | 0.50 | `speed_multiplier` 2.0, a different unit |
| Metabolism/energy | 203 | `max_stamina` 300 |
| Hunger, thirst | 80, 70 | The JSON has no capacity field. `eat_rate_per_day` and `drink_rate_per_day` are 5.0 |
| Group size | 1 to 2 | `group_size` 5 |
| Egg clutch | 12 to 24 | `egg_clutch_size` 3.0. The breeding code always gives 1 (`Dinosaur.java:877`) |
| Hatch success | 5% | None |
| Growth | Maximum size by in-game day 45 | Stage thresholds at -18000, -12000 and -6000 ticks. The code ignores `growth_rate` |
| Height | Hatchling 0.30, infant 1.20, adult 3.7795 to 6 blocks. Gender changes the weights | `sized(1, 3)` at each age. The size gene sets the render scale |
| Variation | Each animal gets random stats and DNA | None |
| Fossil formation | Hell Creek | No field |
| Fossil biomes | Arid (no savanna) 75%, flatland 35%, woodland (no jungle) 15%, highland 8% | Fossils branch: each overworld biome. No code uses the config `biomes` list |
| Fossil period | Cretaceous: min_y 55, max_y 75, rarity_mod 2.95 | Fossils branch: min_y 40, max_y 56, rarity_mod 0.4, with a maximum of 1.0 |
| Fossil quality (weight / DNA yield) | Fragmented 40 / 5%, poor 20 / 7.5%, common 15 / 10%, pristine 4 / 30% | Fossils branch: the same values |
| Fossil set | Biped set and a special tooth piece. See the piece table below | Fossils branch: skull, hand, foot, pelvis, leg, arm, neck, ribcage, tail. No tooth and no maximum quantities |
| Amber | Weight 5%, DNA yield up to 80% | A comment disables it on the fossils branch. The processor rejects it on `1.20.1-ai` |
| Diet | Prey preferences by clade. See the prey table below | 8 vanilla meat items in `tyrannosaur_food_config.json`. The hunt score is hard-coded at `DinoNeedsUtils.java:101,107`. On 26.2, the diet file is `diet/tyrannosaurus_rex.json`, with the same 8 items |
| AI | See the AI list below | Section 6.2 |
| Animations | 32 names | 26 in the file. See the lists below |
| Items | 24 fossil items (4 qualities x 6 pieces). Drops of fresh bones, tooth and meat. Soft tissue, amber and egg | The fossil item only. No drops |

`R/.../periods/periods.json` on `1.20.1-ai` has the card values for the period: 55, 75 and 2.95. No code reads that file.

Fossil pieces on the card:

| Piece | Maximum quantity | Weight |
| --- | --- | --- |
| Skull | 1 | 25% |
| Neck | 1 | 35% |
| Arm | 2 | 40% |
| Rib cage | 1 | 35% |
| Tail | 1 | 45% |
| Leg | 2 | 45% |
| Tooth (special piece) | 8 | 25% |

Prey preferences on the card:

| Preference | Weight | Clades |
| --- | --- | --- |
| Highly preferred | 51% | Ceratopsia, Ornithomimosaurid, Ankylopollexia |
| Somewhat preferred | 38% | Hypsilophodontidae, Pachycephalosaurid |
| Neutral | 17% | Sauropodomorpha, Thyreophora, Pterosauromorpha, Compsognathidae |
| Avoided | 45% | Paraves, Tetanurae |
| Highly avoided | 80% | Spinosauridae, Allosauroidea, Abelisauroidea, Mosasauria |
| No-go | 95% | Tyrannosauridae |

The card also lists about 25 vanilla prey. Villagers and the player are in that list.

AI on the card:

- solo hunting, pair hunting and scavenging
- dominance and communication
- idle animations
- combat: attack, defense, threat, aggression, fleeing
- taming
- movement, with swimming and sprinting
- play, call and group feeding
- mating, nesting and infants

Animation names on the card that the file does not have: `drinking2`, `sitting`, `sleeping`, `roar 2`, `injured`, `death`, `bite`, `startled`, `tranqed`, `attack 2`.

Animation names in the file that the card does not have: `getup`, `idle`, `nesting`, `restidle`.

Asset owners on the card:

| Asset | Owner |
| --- | --- |
| Models | @kashgummaraju |
| Textures | @Mazeekeen |
| Eggs | @Brotatsun64 |
| Animations | @Elysisy |
| Items | @ItzFred |

The fossil quality values on the card are the values in the fossils branch. That ladder (fragmented, poor, common, pristine) is the working standard.

### 7.9 Velociraptor card against code

Source: `Velociraptor.docx`, a draft card from the project board. Its last edit was on 25 February. The card has no stats section.

| Item | Card | Code |
| --- | --- | --- |
| Models | Nublar, Sorna, egg | One `velociraptor.geo.json` |
| Textures | 11 layer sets. Nublar and Sorna, male and female, with crest, quill and arm-quill variants | `male/` and `female/` with 10 files each. The code registers only the `base` layer |
| Animations | 22 for each model | 29 in one file. See the notes below |
| Fossils | 28 items: skull, toe claw, rib cage, leg, arm, tail and neck in 4 qualities | None on any branch |
| Drops | Fresh bones, toe claw, meat | None |
| AI | Solo hunting, pack hunting, scavenging, dominance, communication, and the Tyrannosaurus list | It targets only its last attacker (`VelociraptorEntity.java:15-21`) |

Animation notes for Velociraptor:

- The file does not have sitting, sniffing ground, calling or injured.
- The file has `dead`, `attack1` and `shakebody` where the card says death, bite and shake head.

### 7.10 Fossil ore notes

**`Fossil Ore Aesthetics.docx`** is a draft card from 2024-04-29. It asks for three random properties for each ore block:

- The overlay tint agrees with the host block. The card marks this part "implemented". The tint strength is random from 0 to 90%.
- The overlay opacity is random from 15 to 100%. This makes fossils more difficult to see.
- The block rotation is random.

The card says opacity and rotation "require a custom baked model". On `fossils-1.20.1`, `F/event/ClientModEventsForge.java:41-54` returns one fixed colour for each host stone `[v]`:

| Host stone | Colour |
| --- | --- |
| Sandstone | `0xE5D38C` |
| Deepslate | `0x4F4F56` |
| Stone | white |

No code gives a random strength, a random opacity or a random rotation.

**`Fossil Block Generation.docx`** gives the reason for the fossils branch:

- One block for each stone x species x quality x part makes 4 JSON files for each block.
- The full fossil list would make thousands of files.
- The aim is custom block-state properties and "maybe just 4 json files total". The note says this method does not work at this time.
- The screenshot in the note lists files such as `common_brown_terracotta_tyrannosaurus_rex_wing_fossil.json`.
- That file shows that the old code registered pieces for species that cannot have them.
- The fossils branch puts quality in a block state. One species has 27 blocks and 108 models.
- The number still increases with each species, piece and stone.

**`Backend Refactor.docx`** has the same text as issue #65.

---

## 8. Gap analysis

### 8.1 Commission brief

| Item | Request | In code |
| --- | --- | --- |
| Loaders | Forge and Fabric | Forge only |
| Energy | FE and a Fabric equivalent | The machines connect to Botarium. They never drain energy |
| Entities | 7, with Pteranodon | 6 |
| Entity items | Fossil sprites, meat, raptor claw, horns, eggs | The fossil item and eggs |
| Cloning items | Syringes, eggs, bulbs, HDD, SSD, tube, parts, tanks, amber, tooth, fragmented bone, trilobite, feather, unidentified bone | All but the last five |
| Blocks | Fossil ore, amber ore, three wood sets | No wood |
| Plants | 5 | 0 |
| Machines | 4 cloning machines, two generators, three fence types, pylon | No large generator, no overhang fence, no pylon |
| Fossil hunting | Maps, digsites, traders | None |
| Behaviours | About 30 | Drink, eat, rest, solo hunt, melee, growth |
| Genes | 26 names | 21 |

The registry does not have these genes from the brief: thirst, energy, growth rate, morph, social, gestation time, egg clutch and vision.

### 8.2 Systems in the design document that have no code

- diseases and treatment
- stress
- scent markers and detection levels
- block comfort values
- special genes
- false eggs
- the DNA server block
- tablet apps
- Paleo-Illager digsites
- vehicles
- guns
- animals that are not dinosaurs

### 8.3 Original mod (`Dumb-Code/ProjectNublar`, branch `1.16`)

The rewrite ports these items:

- the four machines
- coal power and creative power
- fences and the wire spool
- the gene registry and the drives
- the AI for hunger, thirst and hunting

The rewrite does not have these items:

- the mood system
- egg laying and the egg entity
- dinosaur drops
- a working multipart system (designed: Beta modules B26 and B27, section 11.9)
- the drill extractor
- the skeletal builder
- pylons
- the tracking beacon and the tablet
- the gyrosphere
- plants (cycad, Serenna veriformans)
- digsite structures
- commands and spawn eggs
- the villager trade
- spark particles

The original had 38 packet classes. The rewrite has 3.

### 8.4 Not on any branch

- vehicles, the tablet and plants
- gates, commands and structures
- JEI or a similar integration
- spawn eggs and a guide book
- advancements other than the one recipe advancement
- translations other than `en_us`

### 8.5 Asset repository

**Replaced on 2026-10-12.** The Art list of the project plan ([plan/art-list.md](plan/art-list.md)) replaces this inventory. It lists every Beta art asset by species, machine and block, with a status for each. A second read of the tree on 2026-10-12 corrected these items:

- Parasaurolophus, Compsognathus and Microceratus have no animation files in the repository. Each animation folder holds one placeholder text file.
- Microceratus and Mosasaurus have `.dcm` and `.tbl` models.
- No Triceratops file is named `drink2`, `eat2` or `call2`.
- The mod already has 8 Gallimimus male layers. Its Brachiosaurus and Dilophosaurus male files are copies of the female files.

The text below is the inventory of 2026-10-05.

The analysis read the file tree of the private repository `Dumb-Code/ProjectNublar-Assets` on 2026-10-05. It used the GitHub API and did not clone the repository. The tree has 3,718 files.

Limits of this inventory:

- "In the mod" means a PNG or OGG file with the same bytes, or a model with the same animation names.
- The analysis did not open the `.dca`, `.dcm` and `.tbl` files. An item from those files is from the file name only.

**Formats:**

- The repository has no `.geo.json` file.
- A current model is a Blockbench `.bbmodel` file. A Blockbench export makes it ready for GeckoLib.
- An older model is a DumbCode Studio file (`.dcm` or `.tbl`). It needs a conversion.
- PNG files and OGG files are ready.

**The six species in the mod.** The repository has these items that the mod does not have:

| Species | In the repository and not in the mod |
| --- | --- |
| Tyrannosaurus | Two older skins. The animations `stalk` and `deadpose` |
| Velociraptor | A JP3 model. Sorna skins and four raptor squad skins. 30 sounds |
| Dilophosaurus | A second skin, damage overlays and a spit particle. 31 sounds |
| Triceratops | JP3 skins and 28 horn variants. The animations `drink2`, `eat2` and `call2`. 32 sounds |
| Brachiosaurus | A JP3 model. JP3 skins and a JW skin. 30 sounds |
| Gallimimus | A JP male skin and JW skins. 30 sounds |

- For Gallimimus, Brachiosaurus and Dilophosaurus, the mod uses one skin for the two genders `[v]`.
- The repository has male skins for Gallimimus and Brachiosaurus. It has no current male skin for Dilophosaurus.
- The Gallimimus model in the mod is newer than the model in the repository.

**The missing animations of section 6.1:**

- Triceratops: the mod file has `Sprint ` and `injured` `[v]`. These are possibly `run` and `flinch` with different names `[inf]`.
- Velociraptor `getup` and Dilophosaurus `roar`: only older `.dca` files exist, from the file names.
- No art exists for the other seven animations:
  - Velociraptor `flinch`
  - Dilophosaurus `getup`
  - Gallimimus `drink`, `eat1`, `getup`, `dead` and `roar`

**Other creatures:**

- Parasaurolophus is the most complete: a model, 8 skin sets, 24 animations and 31 sounds.
- Pteranodon has a model, textures and 30 sounds. It has no animations.
- Compsognathus, Allosaurus and Carnotaurus have a model, skins and 5 or 6 animations each.
- About 20 more species have a model or sounds only.

**Other art that the mod does not have:**

| Category | In the repository | State |
| --- | --- | --- |
| Fossil and bone sprites | 80 sprites, with skulls for 10 species | Ready |
| Fossil block textures | 45 textures for trace fossils and generic fossils. One amber ore | Ready |
| Meat | Raw meat and cooked meat for 11 species | Ready |
| Eggs | 7 egg models and 6 spawn egg sprites | The models need a conversion |
| Machines | Gestation tank, skeletal builder, park beacon | Need a conversion |
| Upgrade sprites | Drill tops, fans, a netherite tank and a medium storage | Ready |
| Generators and pylons | A basic generator, an advanced generator and 4 pylon models | Need a conversion |
| Fences | A large gate, a perimeter fence, voltage signs and paddock signs | The models need a conversion |
| Feeders | Feeder 1 to 6 and a fish feeder, with open and idle animations | Need a Blockbench export |
| Vehicles | Jeep Wrangler, Ford Explorer, gyrosphere, monorail, two helicopters, two trucks and 7 transport cages | Need a Blockbench export |
| Guns | 11 current models. Ammo sprites for a shotgun shell, a taser cartridge and a tranquilizer dart | The models need a Blockbench export |
| Plants and wood | Five wood sets and about 12 plants | Most are ready |
| Tablet | Sprites for the tablet and a tracking beacon. No screens | Ready |
| Villagers | One paleontologist skin. No illager skin | Ready |
| GUI | 37 textures, with 8 tab textures for the machine screens | Ready |

The repository has no item sprites for the raptor claw, the Triceratops horn or teeth.

**Defects in the mod that the inventory found** `[v]`:

- `R/assets/projectnublar/textures/block/fossil_overlay/common/pelvis.png` has 0 bytes. The repository has a Tyrannosaurus pelvis sprite.
- The three Triceratops skull overlays are copies of the Tyrannosaurus files.
- `item/dino_overlay/triceratops.png` is a copy of the Tyrannosaurus file. The repository has Triceratops sprites for the skull and the DNA icon.

**Result for the Beta scope (section 11):**

- Ready art: sounds for the five species with no sound, male skins for two species, fossil sprites, meat and the paleontologist skin.
- Art that needs a Blockbench export: feeders, vehicles and guns.
- Art that needs a conversion: generators, pylons, the gate and eggs.
- No art: seven animations, the special drops, illager skins and tablet screens.

The newest commits are from March and April 2026. They add Parasaurolophus skull sprites and new model versions for Tyrannosaurus, Compsognathus and Brachiosaurus.

### 8.6 Project boards

The project lead gave read access to the GitHub Projects boards on 2026-10-05. The analysis read the three boards of `Dumb-Code` on that date.

| Board | Cards | Content |
| --- | --- | --- |
| Project Nublar MVP (number 5) | 18 | Species cards and feature cards for the rewrite |
| Programming (number 4) | 8 | Older cards for digsites, paleontologist villagers and fossil ore |
| Project: Nublar Tasks (number 2) | 82 | The art task board. Each card has a milestone and a status for model, texture, animation and sound |

**Species cards on the MVP board:**

- The Tyrannosaurus card has the same text as `Tyrannosaurus.docx` (section 7.8).
- The Velociraptor card has no stats (section 7.9).
- The cards for Triceratops, Brachiosaurus, Dilophosaurus and Gallimimus have no text.
- As a result, Tyrannosaurus is the only species with stats. The boards have no more stats to export.

**Other cards on the MVP board:**

- "Digsites/Paleontologist Villager" says that a digsite is a custom type of village. It has a hole in the ground with exposed fossils.
- The same card says that the paleontologist villager spawns in normal villages and trades for items of the mod.
- "Cloning System & Power" asks for the function of the 2022 video. It links a Google document that the analysis did not read.
- The cards "Fences", "Plants" and "Genetics System" have no text.
- The board marks "Beta Fossils Technical Writeup" and "Fossil Block Generation" as done.

**Digsite design on the Programming board.** These cards are older than the rewrite. They add these details to section 11.3:

- Digsites go from empty sites to large excavations with tents, cloning machines and tools.
- A site has one or more exposed fossil veins of the species for that biome.
- Larger sites have more veins and are more rare.
- Cartographers, librarians and wandering traders trade maps to digsites.
- Paleontologists at a digsite trade maps to other digsites.
- Paleontologist, cartographer and nitwit villagers live at a digsite. Iron golems guard the site.
- Paleontologists also spawn at a low rate in normal villages, in a laboratory building or a camp.
- A paleobotanist villager has plant trades.

**Fossil data on the Programming board.** The card "Fossil Ore Generation" has formations, ages and biomes for the six Beta species:

| Species | Formations | Age in million years | Biomes |
| --- | --- | --- | --- |
| Tyrannosaurus | Hell Creek, Lance | 83.6 to 65 | Hills, forests, taiga, old growth taiga, rivers, badlands, plains, caves |
| Velociraptor | Cloverly, Bayan Mandahu, Flaming Cliffs, Djadochta | 75 to 71 | Desert, badlands, plains, hills, caves, swamps, rivers |
| Brachiosaurus | Tendaguru, Morrison | 154 to 150 | Desert, forest, badlands, plains, hills, caves, swamps, rivers |
| Triceratops | Hell Creek, Lance | 68 to 65 | Hills, forests, taiga, old growth taiga, rivers, badlands, plains, caves |
| Dilophosaurus | Kayenta, Wingate, Moenave, Navajo | 201.3 to 182.7 | Desert, badlands, caves, rivers |
| Gallimimus | Nemegt | 73 to 68 | Desert, badlands, caves, rivers |

- This list is the only source of fossil biomes for the five species with no stats card.
- For Tyrannosaurus, the list does not agree with the newer card (section 7.8).
- The same card asks for veins of 3 to 4 blocks and a fossil pouch that collects fossils.

**The art task board against section 11.** The board gives a Beta milestone to items that section 11 does not put in Beta:

- plants: four wood sets, cycad, Serenna veriformans, West Indian lilac, heliconia and horsetail. The board marks their art as complete.
- animals: frog and goat
- the skeletal builder and the skeletons of the six species
- park decorations: enclosure markers and park signs

The project lead answered these differences on 2026-10-05:

- Plants stay in Release 1. The complete art waits.
- The frogs of the mod are not in Beta. In Beta, the vanilla frog is the donor for the gender swapping gene.
- The goat of the mod is not in Beta. In Beta, the vanilla goat is live prey, as each vanilla animal is.
- The skeletal builder and the skeletons stay after Beta.
- The enclosure marker stays after Beta. Paddock signs are in Beta since 2026-12-16 (F3.4, D879).
- The three voltage signs for fences are in Beta.
- The petrified tree is in Release 1, with the plants. The board gives it a Beta milestone and it has no art.

One difference has the opposite direction. The board gives a Release 1 milestone to the card "Park Management Machines". That card has feeders, two generators, a pylon, a tracking beacon and three gates. Section 11 puts feeders, the large generator and pylons in Beta.

- The decisions of section 11 apply. Feeders, the large generator and pylons are in Beta.
- The live bait feeder is also in Beta. Its art is complete.
- The tracking beacon and the gates are not in Beta. The board and section 11 agree on these two items.

The board marks sound as complete for the six Beta species. The mod has sounds for Tyrannosaurus only (section 8.5).

---

## 9. Open GitHub issues

| Issue | Evidence in the code |
| --- | --- |
| #65 Backend Refactor | `fossils-1.20.1` and `rft/adversing` both address it. Their designs are not compatible |
| #64 Spinning on block edges | The analysis found no cause |
| #63 De-rendering | The render scale is up to 3.5x. The placeholder bounding box does not scale `[inf]` |
| #62 Datapack config | No code calls the getters. The keys in `periods.json` do not match. Only Forge has the listeners |
| #61 Hitboxes | The hitboxes are placeholders with a constant size. Multipart is a stub. Designed for Beta modules B26 and B27 (section 11.9) |
| #60 Dilophosaurus lag | 14 layers. Each layer draws two times |
| #59 Gallimimus | Five animations are missing |
| #49 Gene editing limits | The server has no range check |
| #41, #42, #43, #45, #48, #51, #23 | Not examined |

---

## 10. Pending work, in the suggested order

**Replaced on 2026-10-12.** The project plan replaces this list. Its milestones are the order of work. This list stays as the record of 2026-10-04. Where the two differ, the plan applies.

1. Integrate the three branches (section 2.6).
2. Clean the repository and add CI (section 3.5).
3. Add fossils for each Beta species.
   - Add worldgen, silk touch, fortune and DNA yield.
   - Add amber and piece names. Trace fossils are not in Beta (section 11.2).
4. Send edited genetics to the animal.
   - Save colours and the base species in `DinoData`.
   - Apply genes to attributes.
   - Add random variation for each animal.
5. Check `UpdateEditInfoPacket` and `UpdateIncubatorSlotPacket` on the server.
6. Drain real power.
   - Balance the generator against fence use and machine use.
   - Save the generator energy.
7. Add survival recipes for machines, parts, upgrades and tools.
8. Fix the upgrades and the data.
   - Fix the container upgrades.
   - Save the printer upgrades.
   - Change the sequencer water tiers to the Cloning Process spec (section 7.4).
   - Change the incubator plant matter capacities to the spec.
   - Update the gene data from the new table (section 7.5).
9. Complete the feeder. Fix the two ids with spelling errors before a world depends on them.
10. Give each species its own stats.
    - The Tyrannosaurus card has exact values (section 7.8).
    - The other species have only temperament ratings (section 7.3).
11. Scale hitboxes with growth and size. Complete the multipart system. The design is in [dinosaur-hitboxes-and-movement-design.md](dinosaur-hitboxes-and-movement-design.md) (Beta modules B26 and B27).
12. Connect the behaviours that exist.
    - Connect mating, `ThreatDisplay`, retaliation and the social need.
    - Turf wars are not in Beta (section 11.10).
    - Fix the `canTarget` overrides.
13. Fix rendering.
    - Select layers for each entity.
    - Add the missing animations.
    - Decrease the layer cost of Dilophosaurus.
    - Fix the running animation.
14. Remove debug output.
    - Remove debug prints and chat messages.
    - Decrease the sensor scans.
    - Remove the memory types that no code uses.
15. Give Fabric parity with Forge.
    - After the port, the loaders are Fabric and NeoForge (section 11.17).
16. Build the Beta scope that has no code.
    - Section 11.15 lists that scope.
    - Section 11.13 lists the scope that is not in Beta.

The `rft/adversing` branch has 53 `TODO(BUG)` comments. They give a list with more detail.

---

## 11. Design decisions for Beta

Date: 2026-10-05. The project lead answered questions about each feature module. This section records the answers.

Each item is an answer from the project lead, unless the item names a different source. "In Beta" means that the Beta release must have the item.

In a second pass on the same date, the project lead answered eight interpretations of the analysis. This section has those answers. No interpretation stays.

### 11.1 Fossils

**Occurrence:**

- Fossil ore occurs in four forms:
  - single ores
  - small clusters
  - skeleton clusters
  - digsite deposits
- One cluster holds one species.
- A skeleton cluster holds the bones of one animal.
- The host stones in Beta are stone, sandstone and deepslate. Terracotta is not in Beta.
- A fossil keeps the biome where it generated. That biome sets the skin variant later (section 11.6).
- A skeleton cluster usually holds only some of the bones. The piece weights set which bones are present.
- The "quantity max" value on the Tyrannosaurus card is the usual maximum of a piece in one skeleton cluster.
- That value is not a hard limit. A second skull or a third leg can occur in one cluster, but this is rare.
- About 1 of 20 skeleton clusters holds a piece above the usual maximum.
- That chance is a config value. Playtests set the final value.

**Quality:**

- The worldgen sets the quality of each fossil ore. The quality is a block state.
- The ore shows its quality to the player before the player mines it.
- A cluster has a base quality. Each block in the cluster gets its own quality near that base.
- Fortune gives a chance of a drop that is one tier higher.
- Issue #1 says that Silk Touch drops the ore block.

**Weights:**

- Each weight is relative. Issue #1 gives the formula:
  `rarity = ore rarity x period rarity x species share x piece share x quality share`
- A share is one weight divided by the total of the weights in its group.
- The period rarity multiplies the quantity of fossil ore at the depth of that period.
- Example from the Tyrannosaurus card: the skull share is 25 / 250 and the pristine share is 4 / 79.
- With those shares, a pristine skull is about 1 of 200 Tyrannosaurus ores.
- The biome percentages on the card are a separate factor. They are not shares.
- A biome percentage sets the quantity of ore of the species in that biome group.
- Example: a desert has much more Tyrannosaurus ore than a mountain, also when no other species competes there.
- A species does not generate in a biome that its card does not list.

**Depth:**

- The default depth for Tyrannosaurus fossils is y 40 to 75. This range joins the card range and the branch range.
- The depth range is a config value. Playtests set the final range.
- The card gives a period rarity of 2.95 for the Cretaceous. That value is a multiplier, as the formula says.
- The branch value of 0.4 is a probability. It does not agree with the formula.

**DNA yield:**

- The working default is the ladder of the Tyrannosaurus card: fragmented 5%, poor 7.5%, common 10%, pristine 30%.
- The yields must stay in the config. Playtests set the final values.
- The filter adds a boost on top of the yield: iron ×1.15, gold ×1.20, diamond ×1.25. A worn filter keeps a quarter of its boost (lead, 2026-10-13, D257).
- With these yields and an iron filter, the 50% threshold needs about 6 fossils. The lead chose this pacing on 2026-10-13. It replaces the earlier "25 to 30 fossils" pacing.

**Player effort:**

- The effort is in three areas:
  - knowledge of the biome and depth for each species
  - processing time and equipment
  - quality luck
- Fossil ore is not rare in the right biome and depth.
- The player hunts fossils during the full game.
- Machine upgrades increase the DNA from each fossil and decrease the processing time.

**Pieces:**

- The special pieces are the skull, the tooth and the claw.
- A special piece gives more DNA than a bone of the same quality.
- A special piece has art that identifies the species. Other bones use generic art.
- A special piece is also a crafting ingredient or a trade item.
- After Beta, the pieces assemble into a skeleton exhibit.

**M1 open items, decided by the project lead on 2026-10-12:**

- Claude drafts the depth and the biomes of the five species other than Tyrannosaurus. The basis is the formation, age and biome cards of GitHub project board #4 ("Programming"). The draft states that basis, and the project lead reviews it.
- The Fortune chance of one tier higher is +5% to +10% per Fortune level. It is a config value. Playtests set the final value.
- Random opacity (15% to 100%) and random rotation of the ore overlay are in Beta.
- The four quality names stay: fragmented, poor, common and pristine.
- Tyrannosaurus has a neck piece. A Tyrannosaurus skeleton cluster can hold a neck.
- The fossil pouch collects fossils from any inventory slot. It merges equal fossils: same species, piece and quality.
- The player can put fossils into the pouch by hand. The pouch refuses all other items.
- Use the pouch on a Fossil Processor to move compatible fossils to its input slot.

**M1 follow-ups, decided by the project lead on 2026-10-12:**

- The fossil pouch also takes amber. It refuses all other items (D145).

**Superseded on 2026-10-12 by the M2 open-items pass:**

- The pouch refuses all items other than fossils. (Now the pouch takes fossils and amber.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- A special piece gives 1.5 times the DNA of a bone of the same quality. This is a config value (D01).
- Special pieces are for DNA and trades only. No recipe uses a special piece.
- If no species is valid for a depth and biome, the species of the nearest depth band applies (D02).
- The ore overlay has 4 fade levels: 15%, 43%, 72% and 100% opacity (D31).
- A fossil needs no jacket step. The broken ore drops the fossil (D74).

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- A special piece is also a crafting ingredient or a trade item. (Now it is a trade item only. No recipe uses it.)
- Random opacity (15% to 100%) of the ore overlay. (Now the overlay has 4 fade levels.)

**State of `fossils-1.20.1` against this design.** The analysis read this code on 2026-10-05. It did not run the code.

- `FossilFeature.java:117-119` rolls one quality for each vein. Each block in the vein gets that quality.
- `[inf]` The roll at `:210-215` always selects `fragmented`. That entry is the last entry in the map order.
- The species selection always returns Tyrannosaurus (`:256-262`).
- The placed features have no count modifier and the rarity test always passes.
- As a result, each chunk gets one vein attempt for each host stone.
- The height range is y 40 to 56. The deepslate feature finds no deepslate there `[inf]`.
- `[inf]` About 63% of the vein positions become fossil blocks.
- The config set `biped` does not list `neck`. The neck block never generates.
- The processor rounds the result to a whole percent (`ProcessorBlockEntity.java:100`).
- A fragmented fossil gives 1% with a new iron filter. It gives 0% in the last 20% of the filter life `[inf]`.
- The qualities `fragmented` and `poor` use the same overlay art (`ModBlockStateProvider.java:58-67`).

The branch does not have these items of the design:

- single ores
- the usual maximum for each piece
- the base quality of a cluster
- the Fortune effect and the Silk Touch drop
- species selection and biome weights
- more DNA for special pieces
- the stored biome

In play on the branch, each chunk has fossils and processing time is the only limit. The design also puts effort in the knowledge of where to dig.

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- The project lead accepts the draft of fossil generation. The depth bands:
  - Tyrannosaurus y 40 to 75. The band of 2026-10-05 stays.
  - Velociraptor y 45 to 70, Gallimimus y 50 to 72, Triceratops y 55 to 75. An older Cretaceous species lies deeper.
  - Brachiosaurus y 35 to 55.
  - Dilophosaurus y −20 to 30. It is the only Beta fossil in deepslate.
- The project lead calls the Dilophosaurus Triassic. Board #4 dates it 201.3 to 182.7 Ma, the earliest Jurassic. This question stays open (D254).
- The project lead accepts the table of biome groups and percentages. It has 9 groups. Jungle, savanna, snowy biomes, ocean, mushroom fields and the deep dark have no Beta fossils.
- Each species that is valid at a place has an equal share in the rarity formula.
- Fortune adds a tier-up chance of 7.5 % for each level. Fortune III adds 22.5 %.
- Each species has a pelvis piece. The Tyrannosaurus pelvis has its own art. The artist draws one generic pelvis set for the other species.
- A test tube shows its DNA % in the tooltip only, not on the icon.

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- The Dilophosaurus uses the Jurassic period rarity, 2.8 (D254). Its fossils stay at y −20 to 30.

**Superseded on 2026-10-13 by the last open items (Z-8):**

- The project lead calls the Dilophosaurus Triassic. This question stays open (D254). (Now the Dilophosaurus uses the Jurassic rarity, 2.8.)

### 11.2 Amber, live animals and remains

- Amber does not show its species when it drops.
- Amber has no quality tiers. The Fossil Processor rolls the species and base yield for each amber
  at run end. See [Fossil processor](#114-fossil-processor).
- The tube keeps the species hidden. The Sequencer uses the stored species when it adds the DNA
  to a drive. The drive entry shows the species.
- Beta has no Identification Tag. An amber tube stays Unidentified. Its DNA becomes Identified
  only on the Sequencer drive.
- Only an amber tube hides its species. A tube from a fossil and a DNA syringe show their species
  at once.
- Use an empty syringe on a live mob to draw on the server. Players, armor stands and Nublar
  dinosaurs give no sample. A DNA draw yields a random whole percentage from 0 to 100%.
- `DonorRule` checks for a species row in `GeneTable.current()`. The server uses the loaded data.
  A remote client uses the synced table. A trader llama uses the llama row. On a non-donor the
  syringe passes the click to vanilla without drawing a sample, causing damage, playing a draw
  sound or showing a message (D560). An Allay can take the empty syringe like any other item.
  A 0% draw from a donor still counts as a DNA sample.
- `SyringeItem` stores the sample source as `SYRINGE`. It keeps the parrot colour, cat breed or
  tropical fish pattern and base colours when applicable.
- A regular draw deals the damage in `sequencer.syringe_damage`. The default is 1 HP. The draw
  bypasses the normal hit cooldown and can kill the mob. If the mob rejects the damage, the
  syringe stays empty. At zero damage, the draw skips the hit.
- A chicken or turtle in love mode gives an Embryo Syringe. The `embryo_entity` tag selects the
  eligible species. The item stores the donor type and names it, for example "Embryo Syringe
  (Turtle)". The draw leaves the animal in love mode and does no damage.
- A successful draw uses one empty syringe in survival and plays the vanilla bee sting sound.
  The result replaces the last syringe in hand, goes into inventory or drops if there is no room.
- The design uses three sources of DNA from the player's dinosaurs:
  - a syringe draw from a live dinosaur
  - remains (fresh bones and tissue) in the fossil processor
  - a sample from an egg
- Fresh material gives much more DNA than a fossil.
- Trace fossils and generic fossils are not in Beta.

**M2 open items, decided by the project lead on 2026-10-12:**

- A syringe draw from a live dinosaur gives 25% to 50% of its genome (D04).
- Remains (fresh bones and tissue) give 50% in the fossil processor (D04).
- A sample from an egg does not hurt the egg (D03).

### 11.3 Digsites, maps and traders

- A digsite in Beta has these parts:
  - a large fossil deposit
  - paleontologist traders
  - loot chests
- Some digsites are Paleo-Illager sites. Illagers guard these sites and attack the player.
- A Paleo-Illager site is small with few fossils, or large with many fossils.
- A player who kills the illagers gets the fossils, the chests and the machines of the site.
- The project lead did not select two parts of the Paleo-Illagers note for Beta:
  - the item that keeps the paleontologist illager neutral
  - the "ancient plight" effect
- A map leads to a digsite. A map can name a species.
- The paleontologist is a new villager profession with a workstation.
- The paleontologist trades for emeralds. The trades include these items:
  - maps
  - fossils, amber and special pieces, as purchases and as sales
  - tools and parts

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- Any lab machine is the workstation of the paleontologist: the fossil processor, the sequencer, the egg printer or the incubator. The mod adds no workstation block (D209).
- Paleontologists are the main sellers of digsite maps. Cartographers and wandering traders also sell them. This is the reading of the asker, because the project lead selected both options (D210).
- The Paleo-Illager has its own skin on the vindicator model. The artist makes it (D211).
- A mix of pillagers and vindicators guards a Paleo-Illager site (D211).
- A friendly digsite camp has an iron golem. A Paleo-Illager site has no golem (D212).
- A builder of the team makes new digsite structures. The 2020 builds are not used (D213).
- Paleontologists give fossil pieces to iron golems in Beta. This is a joke from the 2020 board (D214).
- Claude drafts the trade list and the prices. The project lead reviews the draft (D215).
- The paleobotanist villager ships in Release 1 with the plants (D10).
- The project lead did not decide the search distance of a map (D33). The plan keeps 1,600 blocks.

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- The paleontologist is a new villager profession with a workstation. (Now any lab machine is its workstation.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- A digsite map finds a digsite within 1,000 blocks (D33). (Since 2026-12-22 up to 2,000 blocks.)
- The project lead accepts the draft of the trades with changes:
  - Maps cost the vanilla price. A Digsite Map costs 14 emeralds and a compass. A species map costs more.
  - All other goods cost 25 % more than in the draft.
  - The paleontologist also sells chips, the hard drive, the gold filter and lab machine parts. With these trades, a player can skip the gold gate of the first lab.
  - A paleontologist sells fossils of local species only: species whose fossils generate near the village.
  - Cartographers and wandering traders also sell species maps, at a higher price than the paleontologist.
  - The Hero of the Village gift of a paleontologist is test tubes or a syringe.
- An iron golem drops its fossil piece when it dies. The project lead accepts that players can make fossil farms.
- The builder of the team also makes the lab house of the paleontologist.

**Superseded on 2026-10-13 by the final pass:**

- The project lead did not decide the search distance of a map (D33). The plan keeps 1,600 blocks. (Now the distance is up to 2,000 blocks.)

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- A paleontologist offers 2 random trades for each level, as a vanilla villager does.
- The lab house of the paleontologist spawns at the normal rate of a village house.
- The trade that sold the Identification Tag leaves Beta with the tag.

### 11.4 Fossil processor

**Rules of the project lead:**

- One run always gives one DNA tube. Extraction does not fail.
- At the start of the game, the player feeds one fossil at a time. This is the intended feel.
- The design has no mixed input queue and no upgrade for parallel runs.
- The result keeps its decimals. A result of 1.25% stays 1.25%, and a run has no minimum.
- The rounding rule and the water per run are config values. Playtests set them.
- By-products: about 70 % sand or gravel, 25 % nuggets and 1 % diamond. These are config values.
- Beta has no netherite tank for the Processor and no extra tiers (D143).

**Fossil Processor in F1.3:**

- A run needs a whole run's worth of water in the tank. It uses one fossil or amber, one plain
  test tube, 250 mB of water by default and one use of the filter, all at completion.
- The grid needs room for the tube and for every possible by-product after reserving the tube's
  place. Matching stacks with room can take more output. Amber needs an empty slot for its tube
  because its sample is rolled at completion. A full grid stops the run, and the run keeps its
  progress. The Processor checks room again before it takes the supplies.
- A completed run rolls one extra item from sand, gravel, iron nugget, gold nugget and diamond.
  Each weight is relative to the total. With all weights at zero the Processor gives only the tube.
- A fossil tube shows the species and DNA percentage. It carries the fossil's species, variant
  and biome group and the source `FOSSIL`. Amber gives an Unidentified tube with source `AMBER`
  and the hidden species. It carries the amber's biome group when the amber has an origin.
- Amber with an origin rolls by species weights for the deposit's depth band and biome. With no
  positive candidate it uses the nearest species by depth, with ties settled by ID. Amber
  without an origin gives every species in the fossil table an equal chance. With an empty table,
  amber does not run. The default base amber yield is a random value from 0% up to 80% before
  the filter.
- A fresh iron, gold or diamond filter multiplies the sample's base yield by 1.15, 1.20 or 1.25
  by default. The bonus falls towards a quarter of its fresh value as the filter wears.
  The filters last 150, 250 or 500 runs by default and break at the limit. The dev filter
  gives the full diamond bonus on every run.
- The tube holds up to 100%. The HALF and WHOLE modes round to the nearest half or whole
  percentage point, with ties up.
- The base tank holds 2 buckets. The iron, gold and diamond upgrades hold 3, 4 and 8 by default.
  A downgrade keeps the stored water and stops new fills until there is room.
- With no chip a run takes 4 minutes. Iron, gold and diamond chips give 3, 2 and 1 minute by
  default. The same tiers draw 20, 28, 44 and 92 FE per working tick, from a 1,000 FE buffer.
  The draw uses the shared base draw, the chip speed and the tier's run-cost factor. At idle
  the draw is zero. When power runs out, progress holds until power returns.
- Survival recipes make the base, body, lid, tanks and the three filters. The base uses iron,
  a bucket and quartz slabs. The body uses iron, gold, a grindstone and redstone. The lid uses
  iron. The tanks use glass and iron. The filters use iron bars with iron, gold or gold and
  diamonds. Three glass blocks in a column make three test tubes. The iron, gold and diamond
  tank upgrades and chips also have recipes.

See the [config reference](config-reference.md#configprojectnublar-servertoml) for the server
settings and the [Processor overview](#42-processor) for assembly, automation and the screen.
The extraction uses one `ProcessorInput` for fossils and one for amber.

### 11.5 Sequencer and storage

- The drive item stores `DriveData`. A sample adds its DNA percent to a species or variant entry, to a maximum of 100%. The drive tracks biome shares and egg counts by species. Parrot colours and cat breeds have their own DNA entries.
- A drive has no capacity or entry limit (D32).
- A run consumes one sample and returns its empty tube or syringe. The run waits at completion until the leftover slot has room.
- The common config sets the time per sample. The defaults are 10 s on a hard drive and 5 s on an SSD. The hard drive draws 20 FE per working tick by default. The SSD draw scales with the ratio of drive times and the tier 1 run-cost factor. The default SSD draw is 42 FE per working tick.
- The assembled Sequencer's monitor glows while the machine has power. The animal card shows Modern for animals with no species record and shows diet when an animal card entry supplies one. Section 4.3 describes the machine and screen.
- The rings on the Sequencer screen turn once every 20 seconds. With reduced motion, they stand still.

### 11.6 Gene editing

The Edit and Isolated views read the same drive and donor data. The server sends the settings in the `editing` block of `projectnublar-server.toml` to clients. The [config reference](config-reference.md) lists the defaults and ranges.

**DNA and slots.** A drive needs 50% of a dinosaur's DNA to use it as the base. The base and donors total 100% in whole percentages. Each donor must be on the drive and can supply up to 50% of the mix. The donor slots open at 50%, 75% and 100% base DNA. The special-gene slots open at the same defaults.

| Action | Requirement with the default settings |
| --- | --- |
| Edit a number gene | 70% base DNA and isolation of the gene |
| Edit attack or defense | 90% base DNA and isolation of the gene |
| Open the Advanced colour control | All 15 tropical fish colours other than black |
| Pick Male or Female | Changing the stored choice to Male or Female requires 70% base DNA. Below 80%, there is a 30% chance the hatch uses an even roll. At 80% a click makes the choice sure, with one free edit slot |
| Pick Random gender | Available at any editable mix |
| Pick a Phenotype variant | 100% base DNA. Below that, the Variant row shows the biome-based choice |
| Pick individual Phenotype layers | 100% base DNA, Male or Female selected, and every variant of the species hatched on this drive |
| Pick Triceratops horns or horn colour | 75% Triceratops DNA and the corresponding options in the species data |

Isolation of a number gene requires 100% DNA of every animal that gives it. The gene slider adds an override to the donor value. The default range is ±10 percentage points at 70% DNA and grows in a straight line to ±30 at 100%. The game rounds the range to a whole percentage point.

A drive starts with two edit slots for each species. Every three clones of that species counted on that drive add one slot. The count includes hatches and any recorded failed eggs. Each number-gene edit uses one slot. Colour edits together use one slot. A sure gender, a horn set and a horn colour each use one slot. Each special gene uses an edit slot and a special slot. Phenotype and an unsure or Random gender use zero edit slots.

**Edit page.** In Basic, select the base dinosaur and donor animals, then set the donor shares. The mix bar shows the base and donor shares. The effect rows show what the mix does, and the risk strip shows hatch failure chance, abnormal behaviour chance and trade-off strength. The donor swatches set colour tries for the first two colour layers. In Advanced, the gene grid groups the controls by effect. Select a gene to see its effect and controls. The number genes use centred sliders. The gender button cycles Male, Female and Random. Selecting a gene leaves its value as saved.

At 320 GUI pixels, Basic and Advanced sit under the tabs and the preview is narrower. A label that does not fit ends in “…” and shows its full text on hover. Crossing 351 GUI pixels rebuilds the layout and keeps the view, pick, open panel and unapplied colour try.

The preview fits the animal beside a player for scale. Drag to turn it and use the wheel to zoom from 1× to 4×. Double-click to reset. Inspect expands the preview across the page. Below 30% base DNA the animal appears black under static.

The Phenotype list picks the whole variant or individual layers. Base is first in the list and detail layers are last. Drag the Belly or pattern rows to change their order, or focus a row and use Shift+Up or Shift+Down. The genome saves the layer picks and their order. The preview shows the picks. The list has a row for each detail layer of the shown variant.

**Colour.** Select the colour gene in Advanced to open the colour window. It shows Base, Belly and the enabled pattern layers in Phenotype order when those layers are available. The claws, teeth, nostrils, eyes and mouth are not editable. Select a layer to use the wheel, brightness strip, saturation, opacity and tint strength. The wheel uses a shipped sprite with a brightness overlay. The server supplies Natural and Random tries. Reset clears colours for the applicable layers. Loading a preset starts a new try.

Switching tabs keeps the colour try. Apply keeps it until the server's stored genome contains its colours. A refusal shows its reason and keeps the try. Closing the screen discards it. “Preset saved” appears when the updated drive holds the new preset for that species. `EditRules.colourLayers` gives the window and donor swatches the same layer order. The colour window shows up to five slot marks and uses `+n` for the rest.

**Server check.** Donor picks, shares and gene edits go through `UpdateEditInfoPacket` when the player finishes using the control. Colour changes go through that check on Apply. The packet has the proposed genome. The server checks the open menu and reads the actual drive, species and gene data. `EditRules.check` checks the mix, gates, isolation, slot counts, values and look choices. The server sets the sure-gender flag and source drive UUID when it stores the genome.

**Gene effects.** Donor data use percent deltas. A donor gives its listed effect times its share divided by the configured maximum share, up to the full effect. Villager DNA rolls a value for each number gene at hatch, up to ±15 percentage points at the default maximum share, with a smaller range at lower shares. The effect list shows it as Random before the roll.

- Core: health, health regeneration, strength, defense, speed and size.
- Needs: stomach capacity, eat rate, thirst and energy.
- Behaviour: aggression, intelligence, herd size, pack size, tamability, nocturnal and stress tolerance.
- Breeding and survival: fertility, egg clutch, gestation time, immunity, underwater capacity, heat resistance and jump.
- Look: colour and gender. Phenotype, horns and special genes have their own gates.

The immunity gene reduces Poison time to zero at +100% by default. The default jump height is 1.25 blocks × (1 + 5 × the jump gene as a fraction), with a maximum of 4 blocks. Tyrannosaurus, Triceratops and Brachiosaurus gain no jump from the genome.

**Risk and hatch.** For the default risk curves, let `s` be the total donor percentage divided by 50 and `e` be the number of used edit slots. Each result stops at 100%.

| Result | Default calculation |
| --- | --- |
| Hatch failure chance | 25% × s² + 2 percentage points × e |
| Abnormal behaviour chance | 10% × s² + 1 percentage point × e |
| Trade-off strength | 20% + 60 percentage points × s² + 5 percentage points × e |

The trade-off strength scales each cost from the gain before any costs apply. More speed lowers maximum health. More strength raises stomach capacity. More size lowers speed and raises stomach capacity. More defense lowers speed. More health lowers health regeneration.

At hatch the server rolls stat variation within ±8% by default. The size roll also uses the species' gender size weight. The server rolls gender, natural colours for layers the player left uncoloured, and two copies of each of four pigment genes. Two equal copies show a condition, such as albino, melanistic or piebald. One copy shows nothing, and the young can inherit it. The biomes of the fossils and the DNA of some donors raise the chance of a condition. Rabbit DNA adds an albino chance proportional to its share. The abnormal behaviour roll can store Stresses Easily, Day and Night Flipped, Loner or More Aggressive on the hatchling. The Edit and Synthesis pages show risk before hatch. The current hatch path stores the abnormal behaviour result. The hatch failure figure is a risk estimate on these pages.

#### Later packages

**Donor data and appearance.** The “Vanilla Animal DNA Effects” table (section 7.5) supplies the stat values. If a code value differs, use the table value. An unsigned value is an increase (D66). Gene effects stay in code for Beta. Data-pack editing of genes comes after Beta (D30). Allay, strider, tadpole, happy ghast and sulfur cube give no usable DNA (D64).

- Mob variants change colour only (D65). Green parrot DNA gives raptors a green colour shift. No skin has the name “Delta” (D67). Turtle DNA gives a greener skin and rabbit DNA increases the albino chance (D68).
- Male and female animals have distinct textures. Beta includes multiple variants for some species. Tyrannosaurus, Triceratops, Gallimimus, Brachiosaurus and Dilophosaurus have biome skin sets.
- Fossils from Nublar or Sorna biomes produce Velociraptors with that biome's crest. Both quill sets belong to the Sorna genome. A male Sorna clone rolls either “with quills” or “with arm quills”.
- Mixed raptor looks come from breeding a Nublar and Sorna pair or from Advanced editing after both sets are unlocked. The mixed looks are Nublar with quills, Nublar with a Sorna crest and Sorna with a Nublar crest. A young of a mixed pair gets its base skin set, crest and quills from random parents, with a separate roll for each trait (D249).

**Special genes and extras.** All seven special genes are in Beta (section 7.6). A command or creative mode supplies genes whose donor animals are absent. The default special slots open at 50%, 75% and 100% base DNA (D51).

- Velociraptor has hyper intelligence by default (D43). Hyper intelligence lets the animal detect electric fences without power. Dilophosaurus has poison from hatch (D181).
- Camouflage and thermal detection are for Tyrannosaurus, Velociraptor and Dilophosaurus (D42). Camouflage makes an animal harder to see. A camouflaged ambusher waits the same time as an uncamouflaged one (D112).
- Bioluminescence is for all six species. Each species has one glow mask for each model and sex, and all its skin sets on that model share it (D42).
- The vanilla frog supplies the gender-swapping gene until the common reed frog is available. The gene works only in a group of one gender. The incubator has no sex lever. The gene rule sets hatch gender (D73).
- A full lysine reserve lasts three in-game days (72,000 ticks). At zero the animal falls into a coma and dies one in-game day later (24,000 ticks). These times are configurable. Only food supplies lysine, for example chicken and eggs (D170).
- Beta includes diet genes, quirks and donor colour shifts. Each quirk plays at a random interval of two to five minutes (2,400 to 6,000 ticks), set in config. For each parent with a given quirk, the young has a separate 50% chance to inherit it. A young has a 50% chance to get one parent's abnormal behaviour. An animal with More Aggressive still warns before it attacks (D44).
- Llama DNA lets a tame animal carry a few items for its owner. Its spit gives a small knockback and no damage (D112). The parrot's cocoa allergy and hybrids are outside Beta.

**Gene effects and behaviour.** Playtests tune the effect sizes (D112). Stress Tolerance is a number gene that increases the stress threshold. Cat and sheep are donors. Beta has no scent gene (D48).

- With intelligence value I, search radius is multiplied by (0.75 + 0.05 × I). Retry delay is divided by that factor, and detection gains I points. A smart animal stops sooner when it cannot reach a target. Failed-target memory lasts (1 + 0.05 × I) times as long.
- Aggression of +50% or more makes a species that is neutral when fed warn and attack. A standing animal retreats when its attacker's threat exceeds twice its own.
- Divide the trust threshold by (1 + gene fraction). The minimum is one quarter of the base threshold.
- When the Nocturnal value is between −50% and +50%, it moves the edges of the sleep window by up to 2,000 ticks. At ±50% the schedule moves one step (D49). Herbivores shifted from diurnal to cathemeral use species-specific windows (D182).
- Heat resistance decreases the path cost near fire, lava and magma blocks.
- A strong jump edit can clear the 3-block low-security fence. The 4-block default cap is below the high-security fence (D47).

### 11.7 Synthesis, egg printer, incubator and hatch

See [the F1.7 Egg Printer and F1.8 Incubator](#44-egg-printer-and-incubator) for current behavior.

- The bird embryo joins the DNA in synthesis.
- Synthesis takes a syringe with a bird embryo. It gives a syringe with a dinosaur embryo.
- The egg printer takes that syringe and bone meal. It gives the unincubated egg.
- The design removes the crafting recipe for the unincubated egg.
- The Incubator holds up to nine eggs with any container.
- The incubator needs power and plant matter. Incubation stops if one of them is absent. The built-in lamp is the base bulb (2026-10-12).
- The player puts each egg on the bed. The arm turns the eggs.
- An egg that stalls for five minutes dies by default.
- The player puts the incubated egg on the ground. It hatches there.
- Eggs shake before they hatch.
- A hatch success rate applies at the end. It is separate from incubation failure.
- The tooltip of an egg shows the species, the donor mix, the edits of the player and the chance of incubation failure.
- The tooltip also shows the selected gender. Below 80%, the tooltip says that the gender can be random.
- The tooltip does not show the rolled variation. The project lead decided this on 2026-10-06.
- The machine time for one dinosaur is about 50 minutes at the base tier.
- The project lead said that this time is "about right".

**M1 open items, decided by the project lead on 2026-10-12:**

- Synthesis: the amounts of water, sugar, bone matter and plant matter per run come from the 2022 video (7:20 to 7:35). They are config values. Playtests set them.
- A bone block counts as 9 bone meal.
- Plant matter is an item tag list in the config: leaves, saplings, wheat, kelp, grass and flowers, also from other mods.
- Cancel gives back the bird-embryo syringe and the ingredients that the run did not use. A cancelled run uses no DNA from the drive.
- The diamond chip also makes synthesis faster. Its time is not set.
- Egg printer: a failed print kills the embryo. The egg on the platform breaks with an effect. The player gets a cracked artificial egg, the bone meal and the empty syringe.
- The artificial egg stays in the game only as this failed-print result.
- An idle printer shows a ghost egg outline. During a print, the platform shows the egg model of the species with the printed texture.
- Incubator: the built-in lamp is the base bulb. The incubator runs with no bulb item.
- A finished Incubator gives light while powered. The default levels are 9 with the base lamp, 11 warm, 13 warmer and 15 hot.
- An egg is due after five minutes of paid incubation by default. The arm visits the longest-waiting eligible egg first.
- An egg that stalls for 5 minutes dies. This is a config value.
- Each working Incubator drains two units per minute by default, regardless of the number of eggs. Playtests tune the rate.
- In Beta, incubation takes 30 minutes for every species. Playtests tune this time.
- Egg models: Brachiosaurus `round`, Tyrannosaurus `tyrannosaurus`, Triceratops `tall_3`, Gallimimus `normal`, Velociraptor and Dilophosaurus `velociraptor`. These are folders of the asset repository.
- A natural (bred) egg has the colours of its species on that model.
- The placed egg is an entity, not a block. Dinosaurs can push it.
- The shake starts at once when the player places the egg. The baby comes out 60 seconds after placing.
- Before the hatch, the egg shakes for 60 seconds in 3 stages. While it incubates, an egg rocks about 4 degrees at a random time every 30 to 90 seconds. The egg in the claw does not rock.
- A lab egg uses a lab hatch rate of its species. The species data holds it, apart from the nest rate of the species card. These are config values. Playtests tune them.

**Superseded on 2026-10-12 by the M1 open-items pass:**

- The incubator needs power, a bulb and plant matter. Incubation stops if one of them is absent. (Now the built-in lamp is the base bulb. Incubation stops without power or plant matter.)
- Incubation time is different for each species. (Set aside for Beta: every species takes 30 minutes.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- The start values of the lab hatch rate depend on the size of the species. Small species (Velociraptor, Dilophosaurus, Gallimimus) start at 95%. Large species (Tyrannosaurus, Triceratops, Brachiosaurus) start at 75%. These are config values (D147).
- A hatchling has no owner. It stays wild until a player tames it (D17).
- A bred young gets its genome when the egg is laid. The egg stores the mix of the parents, and a player can take a sample of it. A small variation rolls at the hatch (D71).

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- The egg printer uses 16 bone meal for each egg, so a stack prints 4 eggs.
- The lamps of the egg printer glow while it prints.
- The uncracked artificial egg sprite leaves the mod. The cracked artificial egg stays as the failed print.
- The claw of the incubator opens while the arm reaches, closes on the egg and opens at release. The fingers are separate bones, so the claw needs no new art.
- The incubator has no water-bottle input.
- A printed egg has one texture for each egg model, 5 in total. Code adds a tint for each species.
- A natural egg in a nest waits 3 in-game days (72,000 ticks) after the female lays it. Then the shake of 60 seconds starts. Lab eggs do not wait.

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- A natural egg that fails to hatch cracks open. It drops tissue, a DNA source for the fossil processor. Then it vanishes (D255).

### 11.8 Machine framework

**Machine screen options (D313).** Each player sets these keys in `config/projectnublar-client.toml`. The server does not sync them.

- `screen.reduced_motion` defaults to `false`. Set it to `true` to stop slides, fades, shape changes, waves and pulses. The rings and the animal on its card stand still. The screen still shows each change at once.
- `screen.contrast` defaults to `standard`. The `medium` and `high` palettes make dim text, borders, tracks and lines brighter. Each palette uses fixed colours.

- The player builds each of the four machines from crafted parts in a set sequence.
- An item that places a fully assembled machine is for creative mode only.
- Upgrades change the look of the machine.
- A faster chip uses more power.
- A machine with no power stops. A machine that does no work uses no power.
- A player changes between linked machines with tabs and stays in the screen.
- The mod has its own power conduit. Energy cables of other mods must also work.
- Each machine, part and upgrade has a recipe from vanilla materials.
- No part comes only from loot or trade.

**M1 open items, decided by the project lead on 2026-10-12:**

- A machine takes at most 3 upgrades, as the design document says. No machine has more than 3 upgrade slots today, so the limit has no effect now.
- No upgrade blocks a different upgrade. Some upgrades cost more power as their drawback. The project lead did not name these upgrades.
- No upgrade gets a new model part. The processor tanks and the sequencer chip cubes use parts
  that exist. Every other upgrade changes the texture of a bone that exists.
- When the player replaces an upgrade, the old upgrade comes back.
- The tabs show every machine on one conduit or generator network.
- Three shared chips (iron, gold, diamond) fit the processor, the sequencer and the egg printer.
- The part names come from the 2022 video: Base, Needle, Platform and Body.
- Claude drafts every recipe from vanilla materials. The project lead reviews the draft. The project lead did not decide three points: whether iron gates the first lab, which recipes take special pieces, and the emerald tank.
- The advancements include the first fully upgraded machine.
- Machine sounds (the asker's reading of the answer): each machine uses its own sound where one exists. It uses a generic lab sound for the rest. The artist also makes sounds of its own for each machine.
- Generators get their own sounds. As a style reference for the artist, the project lead suggests the machinery sounds of Jurassic World Evolution 2 and 3.
- The basic generator shows a glowing flame and smoke while it burns. It gives light level 13.
- The power conduit is a thin cable block.
- Claude drafts the generator output and the machine draw from the section 11.11 target. The project lead reviews the draft.

**Superseded on 2026-10-12 by the M1 open-items pass:**

- The project lead did not select a limit on the number of upgrades. (Now the limit is 3 per machine.)

**M1 follow-ups, decided by the project lead on 2026-10-12:**

- The advancements also include the first amber, the first 50% genome, the first edit and the first embryo (D148).
- Each species has three advancements: first hatched, first raised to adult and first tamed (D493).

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- The base machines need some gold. As a result, the first lab comes after a trip to deep mines or to the Nether. The recipe draft follows this rule.
- No recipe uses a special piece.
- Beta has no emerald tank, no netherite processor tank and no Ender SSD.
- The control room in Beta has the fence switch only. Alarms, cameras and the status board come after Beta (D28).
- Machines and feeders give no comparator output. This is the reading of the asker for D27 and D28.

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- The project lead did not decide three points: whether iron gates the first lab, which recipes take special pieces, and the emerald tank. (Now some gold gates the first lab, no recipe takes special pieces, and Beta has no emerald tank.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- The project lead accepts the recipe draft with changes:
  - The lab costs a third less: about 45 iron and 4 gold ingots. Each machine has 1 gold ingot in its precision part.
  - The player crafts each upgrade fresh. A higher tier does not use up the lower tier.
  - A larger feeder uses the feeder below it as an ingredient.
  - Copper is the metal for wiring. The wire spool uses iron and copper.
  - The hot bulb uses blaze powder. The SSD and the leveling sensor use nether quartz. The large container stays at the gold tier.
  - The netherite tank of the sequencer stays (300 %, `_Cloning Process.docx`). No other recipe uses netherite.
  - Each craft gives 3 test tubes, 1 identification tag or 16 power conduits.
  - The recipe book unlocks the lab parts when the player picks up the first fossil or amber.
  - Ids change: the Basic Generator uses `basic_generator` since F1.11. The other changes are `iron_plant_tank_ugprade` to `iron_plant_tank_upgrade`, and the two carnivore feeders to `small_carnivore_feeder` and `large_carnivore_feeder`.
  - A new wrench item changes the variation of a vehicle. No draft exists yet for its recipe, or for the recipes of the vehicles, the track block and the stop marker (D250).
- Power: only chips and bulbs cost more power. Each run of the iron, gold or diamond tier costs 5, 10 or 15 % more energy. Filters, the leveling sensor, containers and tanks cost no extra power.

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- The four machines alone cost about 45 iron and 4 gold ingots. Each machine has 1 gold ingot in its precision part.
- The whole first setup costs about 60 iron. It adds the basic generator, the hard drive, the iron filter and a syringe to the four machines.
- The project lead set the recipes of the vehicle parts, the wrench, the tour track and the stop marker (D250). Section 11.12 has the vehicle rules.
- Beta has no identification tag, so it has no recipe for the tag.

**Superseded on 2026-10-13 by the last open items (Z-8):**

- The lab costs a third less: about 45 iron and 4 gold ingots. The plan read this sum as the whole first lab, with about 28 for the four machines. (Now the four machines alone cost about 45, and the whole first setup costs about 60.)
- No draft exists yet for the recipes of the wrench, the vehicles, the track block and the stop marker (D250). (Now the project lead set each recipe.)
- Each craft gives 1 identification tag. (Now Beta has no tag.)

**Lab part recipes, decided by the project lead on 2026-10-13:**

- The project lead approved the grids of all 17 machine parts (D256). No lab part uses a stone material. Quartz slabs replace smooth stone.
- The four machines cost about 50 iron, 4 gold ingots and 14 quartz slabs. This replaces the Z-8 sum of about 45 iron.
- The first lab needs nether quartz, so the player must go to the Nether. The project lead accepts this gate.

**Machine power and tabs in F1.11:**

- A Power Conduit or generator can feed a framework machine through any cell of its footprint. The master receives the energy and reports the rated draw.
- A machine pays for each working tick from its buffer. Without a new fill, it can work on its own charge for 100 ticks (5 s) by default. It then shows "No power" and keeps its progress. Section 11.11 gives the exceptions and the split order.
- The machine screen shows tabs for assembled, loaded framework machines on the same conduit or generator network. A machine that touches two networks shows the joined set.
- Tabs follow the order of `MachineDefinitions.all()`, then the master position by x, y and z. The menu checks every 20 ticks (1 s) and sends changes. Select a tab within 8 blocks to switch machines with the screen still open. A distant tab says "Too far".
- The Test Machine, Fossil Processor, Sequencer, Egg Printer and F1.8 Incubator use the framework's power and tab rules.

**Incubator hooks in F1.8.** An egg resumes at its saved progress. `MachineTask.startAt` clamps progress to zero through one tick before completion and marks a restart.
`MachineBlockEntity.taskAdvanced` counts each paid advance, including the last tick. It runs immediately before the task advances.
The stalled egg and the arm can keep their timers while work stops. `needsTick` asks for another edge check without forcing a render or sync.

The lamp's world light changes with power and bulb tier. The `MachineRegistration.register` overload takes a `MachineBlockFactory` for the master block.
`adjustLook` sets the machine's own block-state properties after the shared look flags. The framework updates the block only when the state changes.
`UpgradeKind.BULB` and `UpgradeKind.CONTAINER` leave the shared run cost unchanged. The Incubator reads its own bulb draw keys.

Eggs stay visible through the dome. `MachineRenderer.seeThroughTexture` supplies undyed glass in the glass pass.
For dyed glass, `glintTexture` and `glintColour` supply the highlights in the pass after the dyed mask.

**Dye and wet sponge in F1.7.** Use a dye on a finished Sequencer, Fossil Processor, Egg Printer or Basic Generator.
On the Egg Printer, click a window to colour the glass. Click the housing to colour the body.
The click uses the window position with the lid closed. The rear cable port keeps its original colours.
Use a wet sponge on the same area to clear the colour. The sponge stays wet.
The server checks build permission and the machine lock. A changed colour uses one dye in survival.
A dye or sponge use on a machine that accepts dye keeps its screen closed.

`MachineBlockEntity` passes the local click position to `dyeZone()` and syncs both colours to the client.
`MachineDye` stores the colours. `DyeUse` applies the rules for dye and wet sponge.
`MachineDyeCache` and `MachineDyeTint` supply the idle model tints.
The Basic Generator uses the shared dye rules with its own block entity.
The Sequencer keeps `dye_color` at the save root. The printer, Processor and Basic Generator save their dye in `projectnublar`.

**Held poses and motion in F1.7.** A waiting egg can keep the platform down and the lid open while the printer is still.
`beforeEdges()` updates the pose before the framework checks render and sync flags.
`holdsPose()` keeps the renderer active for a steady pose. `poseMoves()` requests another check while a pose moves.
The renderer reads nearby poses through `addPoseData()` and applies them through `poseBones()`.
Beyond the pose view distance, an animated machine draws its rest pose. The default distance is 48 blocks.

**Glass and light shades in F1.7.** The egg stays visible through the printer's dyed glass. The glass keeps its tint when power fails.
Some body dyes change the shade of the lights. The lights use the dark shade overlay during the housing fade.
`MachineRenderer` draws the body tint and shade overlays in separate passes. A body dye can select a matching glow mask.
The glass pass follows all five screen orders. It culls back faces and writes no depth, so translucent items can draw later.
`submitInside()` submits items from the posed frame even when the machine has no screen pictures.

### 11.9 Dinosaurs

- The Beta species are Tyrannosaurus, Velociraptor, Brachiosaurus, Triceratops, Dilophosaurus and Gallimimus.
- Pteranodon is not in Beta.
- Dinosaurs do not spawn in the world. Cloning is the only source.
- Growth is slow. A Tyrannosaurus is full size after about 45 in-game days.
- Size increases smoothly, not in steps.
- The hitbox and the stats increase with the animal.
- Young animals follow a parent, cannot hunt and need care.
- A carcass stays for a time and then decays.
- A dead dinosaur drops meat and bones.
- The special drops are the raptor toe claw, the Triceratops horn and teeth.
- A carcass gives a DNA sample.
- The project lead approved the numbers on the Tyrannosaurus card (section 7.8).
- The project board has cards for the other species. Four cards have no text, and the Velociraptor card has no stats (section 8.6).
- The interim values of section 11.16 become the working values in the game data until each card arrives.
- Section 11.16 has interim values for the five other species. They are a proposal in this document only.
- Playtests set the final values.

**Hitboxes (decided 2026-10-09 and 2026-10-10).** The full design is in [dinosaur-hitboxes-and-movement-design.md](dinosaur-hitboxes-and-movement-design.md). It is the spec for Beta modules B26 and B27.

- The movement box covers the render-scaled torso and legs. It grows smoothly through the 26.2 `scale` attribute.
- Hit parts cover the visible body. Each part has a square footprint and sits on a per-species spine:
  - one head part
  - a chain of neck parts
  - two torso parts
  - one part per leg
  - a chain of tail parts
- A Gallimimus has 12 parts. The proposed layouts for all six species are in the design and in [dinosaur-hitbox-layouts.html](dinosaur-hitbox-layouts.html). The project lead reviewed the Gallimimus layout only.
- The parent box takes no hits. No species has arm parts, and the Dilophosaurus frill has no part.
- Damage multipliers: head ×1.5, neck ×1.25, torso ×1.0, legs ×1.0, tail ×0.5.
- Parts never block movement. The one exception: a player can stand on the back of a large animal that stands still (D762).
- An explosion near a part hurts the animal. A sweep or a splash potion reaches the animal when any part is in range.
- Parts follow the real animations. A build step bakes the animation files into tables inside the mod jar. A synced pose state tells both sides which animation plays.
- The neck and the tail bend away from blocks (server-side IK). The feet sit on the ground (client-side IK).
- Eating and drinking count only when the head touches the source. The animal must be able to reach it.

**M2 open items, decided by the project lead on 2026-10-12:**

- Growth and remains:
  - The project lead accepted the growth times of section 11.16. In in-game days, they are:
    - Velociraptor 29, Dilophosaurus 31 and Gallimimus 31
    - Triceratops 47, Brachiosaurus 57 and Tyrannosaurus 45
  - The contentment effects of section 11.10 change the growth rate.
  - Each species uses the size ratios of the Tyrannosaurus. A hatchling is 8% and an infant is 32% of the adult height.
  - A carcass stays for 1 in-game day (24,000 ticks). Then it decays.
  - The special drops are only the raptor toe claw, the Triceratops horn and the Tyrannosaurus tooth. No other species drops teeth.
  - The project lead accepted the hit-part layouts of the other five species: Tyrannosaurus 13 parts, Triceratops 12, Brachiosaurus 17, Velociraptor 12 and Dilophosaurus 11.
  - Playtests tune the growth times and the size ratios.
- Looks:
  - Albino, melanistic and the other pigment conditions change the colours of the normal layers. The colours come from a table for each species (`assets/projectnublar/pigment/<species>.json`), and code places white patches. They need no new textures.
  - The Velociraptor Sorna variant uses its own JP3 model and the Sorna list of 21 clips (D90).
  - In Beta: both Velociraptor quill sets (D94) and the Dilophosaurus JWD skin (D89).
  - Not in Beta: the Big Eatie and Little Eatie looks of the Tyrannosaurus (D87).
  - Not in Beta: the Jurassic World looks of the Tyrannosaurus, Velociraptor and Triceratops.
  - The Dilophosaurus JPTG skin has one body for both genders. The female is larger than the male. The male tint is fainter and less vivid than the female tint. The note of the lead was cut off, so "than the female" is a reading.
  - Claude drafts a table for each species that maps biomes to skin sets. The project lead reviews the draft.
- Sounds and clips:
  - The project lead sources the dinosaur sounds from Jurassic World Evolution 3.
  - Until then, shared sounds are placeholders. A placeholder sound still counts as missing on the art list. The shared carnivore eat sound stays.
  - Each species gets its own yawn, sneeze and snort sounds. Hatchlings get their own sounds, not adult sounds at a higher pitch.
  - The Velociraptor threat screech is separate from its pack call. It has its own clip and sounds.
  - These animations each need their own clip: Brachiosaurus rest, sit and sleep, Triceratops sit, and the Dilophosaurus roar for older and young animals. Until then, the current clips are placeholders.
  - Every species gets the extra clips of the Tyrannosaurus card: startled, shake body, scratch and speak.
  - Below 30% health, a limp replaces the walk (D92). This is a config value. Each species needs a new limp clip on the art list. Until then, the Tyrannosaurus and the Triceratops use their "injured" clip.
- Visual effects: the F2.14 effect list stays, with two changes.
  - The Gallimimus gets blood drips and a bloody mouth.
  - Screen shake is for the Tyrannosaurus, the Triceratops and the Brachiosaurus.
  - A footstep gives the view one short downward dip. A roar shakes the view with smooth noise (D490).
  - Footsteps and stomps shake only a player who stands on the ground. Roars shake each player in range (D489).
  - Drink drips, plant bits and ground chips bounce one time and then settle.

**Superseded on 2026-10-12 by the M2 open-items pass:**

- The special drops are the raptor toe claw, the Triceratops horn and teeth. (Now only the Tyrannosaurus drops a tooth.)
- The project lead reviewed the Gallimimus layout only. (Now the project lead accepted the layouts of all six species.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- The skin layers are textures that the CPU bakes. The mod has no core shader, so the skins work with shader packs (D69).
- The analysis measures the Brachiosaurus movement on 26.2 first. The mod changes vanilla code only if the tests show lag (D70).
- Raptors leap now with the current pounce clip. A clip with a crouch before the leap goes on the art list for later (D53).
- Stalking uses the walk clip at half speed until crouch art exists (D59).


**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- Bloody claw overlays are for all carnivores: the Tyrannosaurus, the Velociraptor and the Dilophosaurus.
- The project lead accepts the warning sounds: Tyrannosaurus roar, Velociraptor screech (apart from the pack call), Dilophosaurus hoot with the frill open. Also Triceratops snort for domination, Brachiosaurus bellow and Gallimimus alarm screech.
- The snort has no clip. It plays over the idle or the sniff clip.
- Only the Tyrannosaurus and the Velociraptor play a nesting clip. The other species play an idle clip.

### 11.10 Needs and behaviour

**Needs in Beta:** hunger, thirst, stamina and sleep, the social need, and stress.

**Stress.** In Beta, two inputs set stress: food and water, and company. Enclosure space and block comfort are not inputs in Beta. A hunt of live bait also decreases the stress of a carnivore (section 11.12).

**Results of a need that the park does not supply:**

- The animal does not attack fences. Only a Tyrannosaurus breaks a fence, and only an unpowered one, at any need level (fence parity F29, 2026-10-10).
- The animal becomes aggressive.
- The animal loses health and dies.
- After an animal satisfies a need, a cooldown starts. During the cooldown, the animal does not look for that need again.
- When a carnivore kills a player, its hunger decreases.
- At zero hunger, the animal loses a fixed quantity of health at an interval, as a starving player does. The default is 1 health each 4 seconds.
- As a result, a large animal lives longer than a small animal. With the values of section 11.16, a Velociraptor lives about 2.3 minutes and a Tyrannosaurus about 10 minutes.
- The damage and the interval are config values. Playtests set them. The project lead decided this rule on 2026-10-06.
- A hungry animal that is not yet starving is short-tempered. It warns a player in its space sooner, and it attacks if the player stays (D492).

**Carnivores:**

- Each species ranks prey by clade, as on the Tyrannosaurus card.
- Players and villagers are prey.
- Carnivores eat carcasses and dropped meat.
- Velociraptors hunt in packs.
- A chase stops when the stamina of the predator is zero. A cooldown follows before the next hunt. As a result, prey and players can escape a tired predator.

**Herbivores:**

- Herbivores eat grass, leaves and plants as blocks. Eating removes the block.
- Reach is important. Brachiosaurus eats high leaves and Triceratops eats low plants.
- A herbivore feeder exists.
- Each species has its own diet list. The list accepts plants and meat of other mods.

**Groups:**

- Animals of one species form herds and packs.
- A group has a leader. Animals compete for rank.
- Animals call to warn, to collect the group or to threaten.
- Turf wars are not in Beta.
- A dominance value selects the leader. Size, age and the aggression gene set the value.
- In a contest for rank, the animals make threats, as `ThreatDisplay` does. The contest does no damage.
- `StartTurfWar` and `LargeCarnivoreFight` are code for a contest between two animals. No brain uses that code.

**Herd travel and large-body movement (decided 2026-10-09 and 2026-10-10).** The full design is in [dinosaur-hitboxes-and-movement-design.md](dinosaur-hitboxes-and-movement-design.md). The herd code specs are in `docs/superpowers/`.

- A wide animal reaches each path node and does not spin.
- In tight ground, an animal turns in place before it walks. In open ground, it slows while it turns.
- Herd mates keep space along the whole body, from snout to tail tip.
- The herd travels as a wedge. In a corridor, it walks in single file.
- In single file, a follower's chest stays behind the tail tip ahead. In a corridor, and for a herd that would outgrow its trail, the herd uses the tighter spacing of today's code. Each species has config values for this.
- The leader's trail grows with the herd. An animal past the end of the trail follows the animal ahead of it.
- A stuck animal tries cheap fixes first. The last fix moves it to a clear spot nearby, also when a player is near.
- Leaves:
  - Large species (Brachiosaurus, Triceratops and adult Tyrannosaurus) break leaves with the torso, above a growth stage set per species.
  - The other species pass through leaves.
  - Player-placed leaves break too.
- Large species break logs only when they charge.
- With `mobGriefing` off, every species passes through leaves, and logs stay solid.
- A tag lists the blocks that dinosaurs can break.
- An adult Brachiosaurus stays in open ground.


**Breeding:**

- A male and a female mate. The female makes a nest and lays eggs.
- Each species has a clutch size and a natural hatch rate.
- Adults guard nests and young animals.
- False eggs are not in Beta.
- A pair breeds only when these three conditions are true:
  - a nest is near
  - the fertility roll passes
  - the stress of each animal is below the threshold of its species
- A young animal gets the middle value of its parents for each number gene, plus the variation of a clone.
- Each colour layer, the skin, the special gene and the morph come from one parent. The program selects the parent at random.
- The bred genes stay inside the edit limits. The project lead decided these breeding rules on 2026-10-06.
- Animals avoid water that is deeper than their height. Babies and small species walk around deep water, and large species go through it.

**The player:**

- An animal gives a warning before it attacks. A roar and a frill are examples.
- Each species runs or stands. Gallimimus runs and Triceratops attacks.
- A carnivore attacks a player in its territory. An adult attacks a player near its young.
- A player can tame an animal that is calm and has low stress.
- A tame animal does not attack its owner. It follows, stays and defends the owner.
- Hunger or stress can end the bond.

**Detection:**

- Animals detect by sight and sound.
- Creatures leave scent points that fade. Predators follow the points.
- Distance and activity set a 25 to 85% chance that an animal detects a player.
- Vision that needs movement is not in Beta.

**M2 open items, decided by the project lead on 2026-10-12:**

- Contentment (D109, D110):
  - A content animal grows 10% faster and heals 25% faster. A distressed animal grows 25% slower and heals at half rate.
  - The project lead did not decide an effect for an uneasy animal. The default is no effect.
  - The seven parts of the score and their weights: hunger 20, thirst 20, rest 10, company 15, stress 15, health 10 and safety 10.
  - The score is never more than the worst part + 50.
  - The bands are at 70 and 40, with a hysteresis of 5.
  - The hover box shows the score within 24 blocks. The project lead did not decide whether the box shows text only.
  - Playtests tune these values.
- Active hours (D97, D98):
  - Tyrannosaurus, Velociraptor and Dilophosaurus are cathemeral. Each species has two sleep windows of its own. Triceratops, Brachiosaurus and Gallimimus are diurnal.
  - Tyrannosaurus: 22:00 to 03:00 and 13:00 to 15:00 (ticks 16,000 to 21,000 and 7,000 to 9,000). This proposal is the config default. Playtests tune it.
  - Velociraptor: 02:00 to 05:00 and 12:00 to 14:30 (ticks 20,000 to 23,000 and 6,000 to 8,500).
  - Dilophosaurus: 08:00 to 11:00 and 14:00 to 16:00 (ticks 2,000 to 5,000 and 8,000 to 10,000).
  - At the hatch, each animal rolls a fixed offset of up to ±30 minutes (500 ticks). A herd or a pack uses the offset of its leader, so the group sleeps together.
  - The old label "dawn and dusk" was wrong. The old values were midnight and noon.
- Stress (D13, D88, D99, D103):
  - Each species has one stress threshold in its species data. The default is 50. Males and females use the same threshold. A higher stress value is worse.
  - An animal is uneasy from 20 below its threshold. An uneasy animal sits half as often and calls 2 times as often.
  - A stressed animal never sits and calls 3 times as often.
  - Stress changes by one step every minute (1,200 ticks).
  - Stress of 100 does no damage.
  - Playtests tune these values.
- Thirst (D104): an animal searches for water at 75% thirst and runs to water at 25%. At 0 thirst, it loses 1 HP (½ ♥) every 40 ticks (2 seconds).
- Aggressive animals (D102):
  - The notice range is 50% larger, and the warning cooldown is half.
  - A species that stands attacks a player also outside its personal space, after a warning.
  - A species that flees still flees.
- Lost sleep (D105): an animal that misses a sleep window is "Tired".
  - Its rest part stays at 50 or less until its next full sleep.
  - Its stamina regenerates at half rate.
  - Each missed window adds one stress step.
- Need cooldown: after an animal eats or drinks, the cooldown is 3 minutes (3,600 ticks). The project lead asked for more than 1 minute. The 3 minutes are a Claude default for the project lead to review. It is a config value.
- Diet:
  - Gallimimus is an omnivore. It eats plants and small meat (dropped meat and eggs). It uses both feeders.
  - Food value uses five food tiers by item tag, as the plan says. The clade chunks of issue #6 are not used.
  - The hunger and thirst values of each species are in section 11.16.
- Feeding spots (D111):
  - Each eater has a gap of 0.5 blocks.
  - An animal eats for at most 30 seconds while others wait.
  - Waiting animals stand in a ring 6 blocks from the food.
  - Between groups and species, the animal that waited longest eats first.
  - The claim times (100 and 200 ticks) and the food position of a herd stay plan defaults. They stay open.
- Groups:
  - The social need (D52) stays open.
  - A herd above its maximum size divides into two herds. Each herd has its own leader. Crowding causes no stress (D106).
  - The project lead did not decide the time after which an animal alone becomes urgent.
  - Play (D107): content young animals chase each other with the current clips, for example run and the raptor pounce. Play does no damage. No species has a play clip.
  - A pack that loses its leader first flees to a safe place. Then the two members with the highest dominance compete for leader.
  - A pack below its minimum size flees from large threats.
  - A lone pack member searches for a different pack in range. If it finds none, it is lonely.
- Calls (D101): Tyrannosaurus about every 5 minutes. Velociraptor and Gallimimus about every 1 minute. Triceratops, Brachiosaurus and Dilophosaurus every 2 to 3 minutes. Playtests tune these values.
- Tame and young animals (D108):
  - A tame animal keeps its daily rhythm. It sleeps in its window and calls. It does not follow its owner while it sleeps.
  - The "stay" command stops only journeys, social moves and breeding. The animal still eats, drinks and sleeps where it stays.
  - A baby takes one more nap each day and sleeps longer at night. It calls 2 times as often as an adult.
- Breeding (D79, D20):
  - Claude drafts the clutch size and the nest hatch rate for each species, with the basis. The project lead reviews the draft.
  - From mating to laying takes 1 in-game day (24,000 ticks).
  - One nest block serves all species.
  - A bred animal is male or female at a 50% chance each.
  - Breeding has no cap.
- Warnings and defence:
  - The Brachiosaurus defends itself. After a roar warning, it attacks with a tail whip and a stomp (D13, D50).
  - The Dilophosaurus warns with its "intimidate" clip, converted from the repository. If the player stays, it spits.
  - The spit blinds for 30 seconds and gives a short nausea. Water washes the spit and its effects off (D499).
  - A big stomp and a close Tyrannosaurus roar slow the player for about 2 seconds (D499).
  - Each status effect has its own server switch. The default is on (D499).
  - A roar scares passive mobs and villagers near the animal for a few seconds.
  - Villagers flee from loose carnivores, as they flee from zombies (D19).
- Detection:
  - Beta has no scent. Animals detect by sight and sound only. A predator that loses sight of its target searches the last spot where it saw the target. D16 has no use.
  - The detection chance follows the activity of the player: sneak 25%, walk or stand 40%, sprint, jump or hit 60%, and loud 85%.
  - Loud means a weapon, block breaking, a vehicle or other noise. Playtests tune these values.
- Personal space:
  - Each animal has a circle around it. Body size sets the radius. A noticed player inside the circle gets a warning, then an attack.
  - The defaults include Tyrannosaurus 10 blocks and Velociraptor 6 blocks. These are config values.
  - Young provoke always: a noticed player near a baby provokes its parents at any distance where they can see the player.
  - The guarding parents attack a player who breaks a nest block or an egg (D498).
  - Stress increases when a player breaks a feeder, a nest block or a feeding tree inside the personal space of an animal (D498).
  - The detection range stays separate from personal space.
  - The project lead did not decide on a home territory or on the paddock as a territory.
- Taming:
  - Trust increases while the player is near a calm animal. Hand-feeding (right-click with its food) gives a large increase.
  - Trust increases only while stress is below 20. The project lead dropped the rule of zero stress.
  - An animal that eats from a feeder trusts the last player who filled that feeder by hand a little more. A hopper fill gives no trust (D495).
  - A stressed animal refuses food. It plays its warning, and its stress increases a little. A stressed carnivore can snap at the player (D497).
  - A tamed animal has four commands: follow, stay, defend and go there (D496). While it follows, it runs when it is far behind.
  - Two server switches are on by default. Wild dinosaurs can target players. Tamed dinosaurs can attack other players (D488).

**Superseded on 2026-10-12 by the M2 open-items pass:**

- Creatures leave scent points that fade. Predators follow the points (decided on 2026-10-05). (Now Beta has sight and sound only.)
- A carnivore attacks a player in its territory. (Now each animal has a personal space, and young provoke always. Home territory stays open.)
- The Brachiosaurus flees from a threat (plan default D13). (Now it defends with a tail whip and a stomp after a roar warning.)
- The stress threshold is 60 for males and 50 for females (design document). (Now each species has one threshold.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- Threat (D13): each carnivore compares its own threat, plus the total threat of its pair or pack, with the threat of the attacker. It stands unless the attacker has more than 2 times that threat. This applies to Tyrannosaurus, Velociraptor and Dilophosaurus.
- A species that flees, for example the Gallimimus, flees when a noticed player comes into its personal space. It gives no warning (D218).
- An animal rolls to notice each player in range every 10 seconds (200 ticks) (D15).
- A tame animal on "stay" can walk to food and water. Then it goes back to its spot.
- Stress: each active cause adds 2 stress each minute. Playtests tune this value.
- Lost sleep adds no stress. Lost sleep only keeps the rest part at 50 or less and halves the stamina regeneration. The stress causes stay food, water and company.
- An animal alone becomes urgent after 3 in-game days (72,000 ticks) (D106).
- The uneasy contentment band has no effect (D109).
- The hover box shows icons only (D149): the name, a coloured face for the band and an icon for the worst need. It shows no band words. The art list has 3 faces and 7 need icons.
- Hunts and packs:
  - A Tyrannosaurus pair hunts as a team. One chases, and one goes around to stop the prey. A Dilophosaurus group hunts together (D54).
  - A pack stops when the leader stops, the target is lost, or less than half of the pack still chases (D55).
  - A pack makes a journey only when it is hungry, to find prey. At other times it wanders in its home area (D56).
  - A pack adds its strength: the sum of its adults, at most 4 times the leader. A pack attacks prey that a lone hunter avoids (D58).
  - A hungry Velociraptor or Dilophosaurus hides in cover near paths and jumps out at prey (D60).
  - A starving carnivore can eat its own species, but never its own group or family (D62).
- An animal avoids the place where it was hurt for a full in-game day (24,000 ticks), as a soft path cost (D61).
- Alarm calls cross species. Each herbivore that hears an alarm becomes alert and reacts by its own rule. Groups never mix (D63).
- A herd member can leave the herd for a need. A thirsty or hungry member goes to drink or eat, then it comes back. Fight chases are also exceptions (D36).
- In the plan, a herd goes where its members can get to. A fence that they can clear does not hold them (D40, changed 2026-12-27). The code still keeps a herd in its paddock.
- Breeding has two more gates: full health, and no young of its own under half its size within 16 blocks (D72).
- No species is easier for a new player (D76). Beta has no endgame. It is a sandbox (D77).
- The project lead did not decide the social need (D52) or a home territory (D166).

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- Lost sleep: each missed window adds one stress step (M2 pass). (Now lost sleep adds no stress.)
- The project lead did not decide an effect for an uneasy animal. (Now the uneasy band has no effect.)
- The project lead did not decide whether the box shows text only. (Now the box shows icons only.)
- The project lead did not decide the time after which an animal alone becomes urgent. (Now the time is 3 in-game days.)
- The "stay" command lets the animal eat, drink and sleep where it stays. (Now it walks to food and water, then it goes back to its spot.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- Loneliness is part of stress (D52). It has no bar of its own:
  - Below the group minimum, stress rises over time.
  - The hover box shows "lonely" when loneliness is the main cause.
  - The company part of contentment reads the group size.
  - "Alone" becomes urgent after 3 in-game days.
- Nests:
  - No nest model exists. The female builds a nest from vanilla blocks of her surroundings: leaves in a forest, sand in a desert, gravel near water.
  - She plays her nesting clip or an idle clip. Then she lays egg entities in the nest.
  - With mobGriefing off, or with no room, she lays the eggs on the ground.
  - The nest blocks stay after the hatch, and the pair uses the nest again. The nest size follows the egg class.
  - The breeding gate "nest" is a built nest or a free place to lay eggs.
- Eggs count as young. Parents that see a player near their eggs warn and attack. Beta has no home territory (D166).
- A claim on a feeder spot ends after 5 seconds if the animal did not arrive. A claim on a plant block ends after 10 seconds (D111).
- Herd meals: the herd goes to one food source together. Each member claims its own spot there. A member with no spot waits up to 30 seconds. Then it can use other food in the herd area. All members regroup after the meal.
- Need cooldown: 5 minutes (6,000 ticks) after an animal eats or drinks, unless the need is urgent (D160).
- The safety part of contentment recovers 2 minutes after a hit. The memory of the place stays for 1 in-game day (D61).
- A herd member leaves a journey for a need only at the urgent band, below 25 % (D36).
- Personal space by body size: Tyrannosaurus 10, Brachiosaurus 10, Triceratops 8, Dilophosaurus 6, Velociraptor 6 and Gallimimus 5 blocks. Playtests tune them.
- The project lead accepts the clutch sizes of the draft. Young do not count toward group size until they are adult.
- Windows of a herbivore that the nocturnal gene shifts (config start values):
  - Triceratops 00:00 to 04:00 and 11:00 to 13:00
  - Brachiosaurus 01:00 to 04:00 and 15:00 to 16:00
  - Gallimimus 23:00 to 03:00 and 09:30 to 11:00.
- A shifted member keeps its own window, also in a herd. This is an exception to "the group sleeps together".

**Superseded on 2026-10-13 by the final pass:**

- Needs in Beta include the social need, a need of its own. (Now loneliness is part of stress, with no bar of its own.)
- One nest block serves all species. (Now the female builds a nest from vanilla blocks of her surroundings.)
- Need cooldown: 3 minutes, a Claude default. (Now 5 minutes.)
- A thirsty or hungry member leaves the herd for a need. (Now it leaves only at the urgent band.)
- The project lead did not decide the social need (D52) or a home territory (D166). (Now loneliness is part of stress, and Beta has no home territory.)

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- The nocturnal window is 10:00 to 18:00 (4,000 to 12,000 ticks, 8 hours). This is the same total as a diurnal sleep (D252).
- A failed natural egg cracks open, drops tissue and vanishes (D255).

**Superseded on 2026-10-13 by the last open items (Z-8):**

- The nocturnal window is 06:00 to 18:00 (0 to 12,000 ticks), a plan value. (Now 10:00 to 18:00.)

### 11.11 Power and fences

**Power:**

- Beta has a basic generator and a large generator.
- Pylons and lines carry power across long distances.
- A generator burns each furnace fuel.
- Backup generators are not in Beta.
- One basic generator runs the four machines at the base tier and a first paddock of about 10 fence posts.
- In a large park, the fence lines use more power than the machines. That is the reason for the large generator.
- Section 4.5 records the old Forge branch. The F1.11 build is described below.
- The basic generator burns fuel at the furnace rate. One piece of coal lasts 80 seconds.
- The large generator makes fuel last longer.
- The Basic Generator uses vanilla furnace burn times. Its config sets the output and buffer size.
- The project lead did not select a rule that burns fuel only when a machine or a fence uses power.

**Basic Generator and Creative Generator in F1.11:**

- The Basic Generator burns furnace fuel even with no load. Coal lasts 1,600 ticks (80 s). The defaults are 200 FE per burning tick and a 20,000 FE buffer. A full buffer gives 100 ticks (5 s) at full output. See [Config reference](config-reference.md#configprojectnublar-commontoml).
- Use the screen switch or sneak and right-click with empty hands to switch either generator. A new generator starts on. Switching off pauses the fuel and stops light, smoke and the run loop. Stored energy can still go to the network unless the generator is tripped.
- A burning Basic Generator gives light level 13 and puffs vanilla smoke every 40 ticks (2 s). The emissive flame texture is still missing. The Creative Generator uses the 1.12.2 cube. It fills its buffer without fuel while on and offers up to 256 FE per tick.
- `GeneratorBlockEntity` saves the fuel, burn time, stored energy, last tick time, trip and switch. Its update tag carries the values that the screen and hover box show. When burning, it sends the fuel end time so the hover box can count down locally. A steady countdown needs no block update.
- The hover box shows the state, the network load (for example, "Load: 180 / 200 FE/t") and stored energy. The Basic Generator also shows fuel time (for example, "Fuel: 1:20"). "Overload" uses the fault colour. If the player switches off a tripped generator, the box shows "Off". Generators give no comparator signal.
- The T2b steel screen has a fuel slot, bolt meter, stored energy readout, load scale, state chip, On/Off switch and green buffer bar. The Basic Generator also shows the fuel time left. The bolt fills from the bottom by demand divided by supply, up to full. Lit rows pulse. It shows a grey slash when off or idle and a red bolt when tripped while on.
- The Basic Generator triggers its ignite event when fuel starts burning. It triggers its fuel-out event when fuel ends, a trip stops the burn, or the player switches it off. The client runs the loop while the synced burning flag is set. The three events have empty sound lists, so they are silent. The Creative Generator has no burn sounds.

In F1.11b, `LargeGeneratorItem` places the 16 cells of `LargeGeneratorBlock`, and
`LargeGeneratorCells` maps their positions and pump hit box. The core
`LargeGeneratorBlockEntity` extends `GeneratorBlockEntity`, uses `GeneratorRules.LARGE`
for fuel and power, and uses `BreakerRule` for pump clicks and startup timing.
`LargeGeneratorPartBlockEntity` gives the other cells access to the core's fuel and
energy buffer. `LargeGeneratorMenu` syncs the four-slot generator's readouts.
`LargeGeneratorDisplay` computes the display state for `LargeGeneratorRenderer`, and
`LargeGeneratorSmoke` handles vent smoke on the client.

**Power Conduit and networks in F1.11:**

- A Power Conduit is a thin cable with a 4-pixel core and arms. The placeholder uses vanilla copper block texture. Conduits have no ticker, energy buffer or transfer limit. The conduit block entity reports when it loads or leaves.
- Generators and conduits form connected groups of conductors. A machine, feeder, fence post or rated consumer that touches a conductor is an endpoint. An endpoint can draw from two networks. Each network counts its rated demand, and the endpoint does not join the two networks.
- `PowerNetworkManager` keeps one network per connected group in each server level. Its `SavedData` is never marked dirty, so the level writes no network file. The manager rebuilds from loaded blocks, and each block saves its own data.
- A conductor that joins groups keeps the largest network, by conductor count. A tie keeps the lowest network ID. A removal or a change of endpoint marks the network for a rebuild. The manager groups changes into one rebuild pass per tick and uses flood fill to find the new groups.
- The manager feeds the networks at the end of the level tick, after the machines pay their draw. It keeps the demand and supply sums. It computes them again when membership, demand or supply changes, when the network becomes partly away or fully present, or when it leaves grid memory. A heartbeat every 60 ticks (3 s) checks one random member and the network's open ends. The load line gets the kept sums every 20 ticks (1 s).
- A change to the `powered` flag raises the network version. Consumers receive the combined power state after all networks feed. A consumer on two networks is powered if either is powered.

The network shares energy in this order each tick:

1. Running rated consumers get their draw, up to what their storage can take.
2. Old lab machines, feeders and fence posts get what their storage accepts. These endpoints have no rated demand on the network.
3. The remaining energy fills the rated consumers' buffers, including idle machines.
4. The generators keep the rest. Outside cables can take the unused part of each generator's offer.

Each step shares a short supply evenly among receivers that can still take energy. The shortfall can stop a machine if its buffer cannot pay its draw.

**Overload, grid memory and fuel end in F1.11:**

- With overload trips enabled, excess rated demand trips every generator on a fully present network with positive rated supply. Only generators that are on and have fuel count as supply. A tripped generator pauses its burn and holds its buffer. Removing load or adding available supply lets it restart when supply covers demand. With no rated supply left, a network can use its stored energy.
- The starter-lab GameTest uses four Test Machines at 20 FE per tick each and ten test consumers at 10 FE per tick each. That is 180 FE per tick. Ten more test consumers raise the load to 280 FE per tick and trip one Basic Generator at its default output.
- The flicker guard holds the network unpowered for 100 ticks (5 s) after four changes of its power flag in a 100-tick window. The guard can block the change back to powered that starts the hold.
- A network is open if a conductor reaches into an unloaded chunk. A generator is away if its chunk is unloaded or its block entity has stopped ticking. While a network is open or has a generator away, it cannot start a new trip (decision 29). The loaded side shares the available power. A trip can still clear under the usual restart rule.
- If such a network has no generator ticking, it keeps its last `powered` flag. It transfers no energy and sends no power change to its consumers during that time. A consumer that saves its power flag keeps it. A consumer left on no network after a rebuild hears that it is unpowered, unless an adjacent block is in an unloaded chunk. The GameTest consumer uses these rules. Fence posts receive energy as unrated endpoints today. F3.1 adds rated demand and grid memory for posts.
- When a Basic Generator that was burning starts to tick again, it counts the game ticks that went by. It spends the elapsed burn time on the lit item and then fuel in its slot. This catch-up produces no energy. The current tick makes energy as usual. The manager never forces a chunk to load.
- When fuel runs out, the generator supplies energy from its buffer. At full default output this lasts 5 s if the buffer was full. After the last real fill, a framework machine can pay up to 100 working ticks on its own charge by default. The two intervals give about 10 s of work with full buffers at full output.
- A real fill resets the saved count. Simulated fills do not count. The machine counts only paid working ticks with a positive draw. A full buffer at the start of a tick lets that tick run even at the limit. If the buffer cannot pay, progress stops at once and "No power" appears after 20 unpaid ticks (1 s). At the unfed limit, "No power" appears at once and the machine keeps its progress and charge.

**Outside cables and survival recipes in F1.11:**

- Generators give energy to outside cables. Framework machines accept it through any cell of their footprint. A cable cannot drain a machine. Power Conduits and fence posts expose no energy storage to outside cables.
- An outside cable can take a generator's full rated output if the network uses none of the offer. The generator's push and outside extraction share the unused part of its last network offer. A tripped generator gives nothing.
- NeoForge uses its block energy capability. Fabric uses Team Reborn Energy through the bridge (`power.team_reborn_energy_bridge`, on by default). The GameTest-only cable uses those loader interfaces on both loaders.
- Craft one Basic Generator (`projectnublar:basic_generator`) with `III` / `CFC` / `IRI`. Use iron ingots for `I`, copper ingots for `C`, a furnace for `F` and redstone dust for `R`. The recipe book unlocks it when the player has a furnace.
- Craft 16 Power Conduits (`projectnublar:power_conduit`) with `CCC` / `RRR` / `CCC`. Use copper ingots and redstone dust. The recipe book unlocks it when the player obtains copper ingots.

**Fence parity (decided by the project lead on 2026-10-10):** the fence is functionally 1:1 with the original 1.12.2 fence. Where an earlier answer in this section changed the original, the original wins. Plan module B15 lists the 32 parity rows (F1 to F32). The evidence is in `research_notes/Fence parity 1.12.2/`.

**Containment (1.12.2 behaviour):**

- A live wire shocks any entity for ½ ♥ (1 HP) of electric damage. The damage ignores armor and pushes the entity back from the wire. The value is the same for both fence types.
- Only a Tyrannosaurus breaks a fence, and only an unpowered one. It looks within 10 blocks, at a 50 % chance per check, and breaks the fence once.
- Any living entity can climb an unpowered wire like a ladder. Players, mobs and dinosaurs can all climb it.
- Mobs always path around wires and posts.
- Intelligent animals notice when a fence has no power (special gene, section 11.6).

**Fence types:**

- A low-security post is 3 blocks high with 6 wires. A high-security post is 8 blocks high with 8 wires.
- Height stops tall animals and animals that jump.
- The overhanging fence is not in Beta.

**Damage and access:**

- A player breaks one wire at a time, at once. The cut ends hang bent and spark.
- The wire spool restores a broken wire in four ways. Each repair uses 1 spool.
- A post holds 350 FE and uses 10 FE per tick. Power spreads from post to post, so post lamps light along the fence one after another.
- A switch or a redstone signal stops the power to a fence section. This adds to the original.
- A player can fill a feeder and stay out of the paddock.
- Gates are not in Beta.
- Beta has the three voltage signs. They hang on wires, as in the original. Their art is in the asset repository (section 8.5).

**Superseded on 2026-10-10 by fence parity:**

- A high-security fence gives more damage than a low-security fence.
- Each wire has health. A strong animal breaks a wire faster than a weak animal.
- A large animal can make a post fall.
- Every animal tests a fence that has no power. A starved or stressed animal attacks a live fence also.
- An electric shock can stop the escape attempt of a stressed animal (decided on 2026-10-06).

The fence keeps one addition to the original: posts, the wire spool and the fence remover have survival recipes (section 11.8). The original fence items were in the creative tab only.

**M2 open items, decided by the project lead on 2026-10-12:**

- A hyper-intelligent animal that notices an unpowered fence walks to the dead section and climbs out (D46). This resolves RC23.
- This rule is an exception to fence parity that the project lead approved. In the original, only the Tyrannosaurus walked to fences (F29).

**Superseded on 2026-10-12 by the M2 open-items pass:**

- Intelligent animals notice when a fence has no power. (Now a hyper-intelligent animal also walks to the dead section and climbs out.)

**M3 open items, decided by the project lead on 2026-10-12:**

- The voltage sign uses the empty-hand click of the original fence (F18). Each next click shows another of the three looks. The sign has no item and no recipe.
- The fence gets three sounds that the original fence did not have:
  - a hum near a live fence
  - a zap when a live wire gives a shock
  - a snap when a Tyrannosaurus breaks a wire.
- The artist draws 12 fill stages for the icon of the wire spool.
- The four fence kinds of the film (Perimeter, Large Carnivore, Small Carnivore, Light Herbivore) are not in Beta. Beta has the two posts of the original fence.
- A shock does ½ ♥ (1 HP) and ignores armor, as in the original. A shock uses no energy.
- A live fence stops a vehicle like a wall and gives the driver one shock.
- Vanilla fences and walls hold dinosaurs with normal collision. Dinosaurs cannot break them.
- The large generator has a screen of its own: fuel slots, a flame, an energy bar and the line status. Its green and red lights blink while it runs.
- Playtests tune the values of the large generator. Claude drafts start values for review: 4 times the output of the basic generator, and fuel that lasts 2 times longer. That runs about 50 posts.
- The player links a pylon to a pylon or to a post with the wire spool, at a distance of 32 blocks or less. A pylon also feeds the nearest post within 4 blocks. A pylon hums.
- The grid remembers power. While the chunk of a generator is not loaded, its fence keeps its last power state. When the chunk loads, the generator burns fuel for the time that passed. The mod does not force chunks to load.
- When the fuel ends, the fence uses the buffer of its posts (350 FE each), so it fades over some seconds.
- Energy cables of other mods connect to generators and machines only. Posts, pylons and conduits do not connect to them.
- The hover box is always on, and a client setting can hide it. Beta has no comparator output and no power meter block.
- The project lead did not decide the look of the switch block or the decorative fence variants.

**Superseded on 2026-10-12 by the M3 open-items pass:**

- The fence keeps one addition to the original: survival recipes. (Now the fence has four additions: survival recipes, the switch, the three fence sounds and the climb-out of a hyper-intelligent animal at a dead section.)
- Only a loaded generator powers a fence (survey default O7, section 12.2). (Now the grid remembers power while the chunk of a generator is not loaded.)
- Generators give a comparator signal (survey default O13, section 12.2). (Now Beta has no comparator output.)
- A vehicle stops at an electric fence and gets no shock (survey default O12). (Now a live fence also gives the driver one shock.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

- An empty-hand click on a wire hangs the voltage sign (F18). More empty-hand clicks on the wire show look 1, 2, 3, then 1 again. A sneak-click removes the sign. A click on a post still turns the post (F7).
- The icon of the wire spool shows the 10 stages of the asset repository, not 12. This is a change from the original fence (F22) for art reasons.
- The fence switch looks like a vanilla lever on a metal post plate. It is a small new model (D186).
- Beta has no decorative fences.

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- The artist draws 12 fill stages for the icon of the wire spool. (Now the icon shows the 10 stages of the asset repository.)
- The project lead did not decide the look of the switch block or the decorative fence variants. (Now the switch is a lever on a post plate, and Beta has no decorative fences.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- The project lead accepts the draft of the power numbers:
  - The basic generator makes 200 FE per tick. The large generator makes 800 FE per tick, 4 times as much, and its fuel lasts 2 times longer.
  - Energy cables of other mods can take the full output of a generator.
  - A machine draws 20 FE per tick at base tier. Each run of a faster chip or bulb costs 5, 10 or 15 % more energy.
  - The diamond chip makes synthesis take 2 minutes.
- Overload: when the demand is more than the supply, the generator trips. It stays off until the player removes load or adds a generator. The project lead: "the player has to build another generator, this is a gameplay decision."
- One feed point carries about 31 posts. A large fence needs more feed points: pylons or generators.
- A conduit network has no capacity limit.
- A generator with no fuel runs about 5 seconds on its buffer. Then the lamps go dark post by post over about 2 seconds. The fuel that burns while a chunk is not loaded pays for the work of the lab in that time. It leaves no energy over.
- Pylon design:
  - The pylon head sits on top of the fence pole block. One pole block serves as a fence pole or a pylon pole.
  - The player sets the height of each pole. Whether a pole with fence wires keeps the parity height stays open (D253).
  - A pylon cable goes in any direction and up any slope. (Now it hangs in a curve, needs free air and gives its spools back; lead, 2026-12-22.) One cable costs ceil(length ÷ 20) spools. The height does not count.
- The fence gets a power-up hum and a power-down click.

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- Only a pole that the player uses as a pylon takes any height. A fence post keeps the heights of the original fence: 3 blocks (low) and 8 blocks (high). Fence parity holds (D253).

**Superseded on 2026-10-13 by the last open items (Z-8):**

- The player sets the height of each pole. Whether a pole with fence wires keeps the parity height stays open (D253). (Now only a pylon pole takes any height.)

### 11.12 Feeders, tablet, plants, vehicles and guns

- Beta has a carnivore feeder and a herbivore feeder. This answers the question about the feeder on `1.20.1-ai`.
- A player fills a feeder by hand. Hoppers and pipes also fill it.
- Each feeder has a screen.
- A live bait feeder is also in Beta. It uses vanilla animals as bait.
- The player brings a vanilla animal to the live bait feeder. The feeder holds the animal.
- The feeder releases the animal when a carnivore is hungry. The carnivore hunts the animal.
- A hunt of live bait decreases the stress of the carnivore.
- The "Dino Feed" item of the design document is not in Beta.
- The tablet is not in Beta.
- The tablet and the tracking beacon can get an animated in-hand model. The lead decides each hand item when its plan starts (D494).
- Plants are in Release 1. In Beta, herbivores eat vanilla plants.
- Two kinds of vehicle are in Beta: ground vehicles that the player drives, and tour vehicles.
- The Beta vehicles are the Jeep Wrangler and the 1992 Ford Explorer.
- The player drives the Jeep Wrangler. The Ford Explorer is the tour vehicle.
- The asset repository has models for the two vehicles (section 8.5).
- The project lead did not select the gyrosphere, the monorail, aircraft or boats.
- The Ford Explorer follows a track that the player puts in the road.
- The player can also drive the Ford Explorer by hand, off the track.
- The player sets stops on the track. The Ford Explorer stops at each one.
- The Ford Explorer can do the tour with no driver.
- Some guns are in Beta. The kinds of gun are not decided (section 11.14).

**M3 open items, decided by the project lead on 2026-10-12:**

- Seven feeders are in Beta. Each feeder is a block of its own.
  - Feeder 1 is the small carnivore feeder. Feeder 2 is the large carnivore feeder, with more feeding spots.
  - Feeders 5, 3, 4 and 6 are the low, medium, tall and very tall herbivore feeders. Feeder 5 serves the Triceratops and the Gallimimus. Feeder 6 serves the Brachiosaurus.
  - The live bait feeder is Feeder 1 with a pole and a chain. This is new art.
  - The fish feeder is not in Beta.
- Each feeder model is a hatch in the ground. When the hatch is shut, only its lid is above the ground, and the food waits below it.
- The shaft below the hatch is virtual. Only the hatch is a block. The player does not dig, and the feeder does not clear blocks.
- The hatch opens on a timer. (Now it also needs power to move; lead, 2026-12-22.) The doors slide apart, and the food rises. The hatch closes after the feeding. An empty feeder always closes.
- Each herbivore feeder lifts its food to a different height, for the reach of its species.
- The gauge of a feeder stores the food up to 100 %. The slots hold the food above 100 %.
- A herbivore feeder takes leaves, saplings, crops, produce, grass, ferns, seagrass, kelp and hay bales. A hay bale counts as 9 wheat.
- Beta has three feeder screens: one for the four herbivore feeders, one for the two carnivore feeders, and one for the live bait feeder.
- The player leads a vanilla animal to the live bait feeder and right-clicks. The feeder keeps the animal in a pen and counts each type.
- The live bait feeder puts out one animal at a time on its chain. The player sets the interval: 2, 5, 10 or 20 minutes.
- A small carnivore hunts a chicken, a rabbit, a pig or a sheep. A large carnivore also hunts a cow, a horse or a goat. The hunt decreases stress and counts as a hunt.
- Each feeder has its own recipe, and a taller feeder costs more. Claude drafts all park recipes from vanilla materials, and the project lead reviews them.
- The park advancements are the first paddock, the first feeder fill, the first live bait hunt and the first large generator.
- The project lead did not decide the timer interval of the food feeders. The project lead also did not select a release of live bait on hunger or on a redstone signal.

**Superseded on 2026-10-12 by the M3 open-items pass:**

- Beta has a carnivore feeder and a herbivore feeder. (Now Beta has two carnivore feeders, four herbivore feeders and the live bait feeder.)
- The feeder releases the animal when a carnivore is hungry. (Now the feeder releases one animal at a set interval.)
- The plan read the feeder models as raised trays, a cage for live bait and plant columns up to 8.7 blocks high. (Now each model is a hatch in the ground, and most of its height is a shaft below the ground.)

**M4 and follow-up open items, decided by the project lead on 2026-10-12:**

Feeders:

- Each feeder screen has buttons for the timer interval: 2, 5, 10 or 20 minutes (D194).
- An opening lasts until all animals finish eating. The hatch closes when no animal eats for 5 seconds. An empty feeder always closes.
- The live bait feeder releases on its interval only. It does not release on hunger or on a redstone signal (D200).
- Feeders 3 (medium) and 4 (tall) ship in Beta. Each herbivore that reaches the food can eat from them.

Vehicles:

- All variations ship. The Jeep has 3 (roll bar, soft top, open), and the Explorer has 4. Each vehicle has one item. Dye on a vehicle moves it to its next variation (D204).
- Code moves the parts. The wheels turn with the speed, and the front wheels steer. The doors open when a player gets in or out, if the model has doors. No vehicle has clips (D205).
- Vehicles use no fuel (D07). Attacks from dinosaurs damage a vehicle. A wrecked vehicle stops and drops parts. Iron repairs it (D206).
- A slow vehicle pushes mobs and players to the side with no damage. A fast vehicle hurts what it hits, more at a higher speed. A config value sets the speed limit (D75). This is the reading of the asker, because the project lead selected both options.
- The tour track is a visible road-marker block (D207).
- At a stop, the Explorer plays a chime. The riders see "Stop 2 of 4" and the name of the stop. The player gives each stop its name, as with an anvil (D208).
- The Explorer stops at the stop markers and for anything on the track, and it honks. It has 4 seats. A player can get in at any time, also while it moves (D25).
- The project lead did not decide a timed Tour Station. The plan keeps it out of Beta.

**Superseded on 2026-10-12 by the M4 and follow-up pass:**

- The project lead did not decide the timer interval of the food feeders. The project lead also did not select a release of live bait on hunger or on a redstone signal. (Now each feeder screen has interval buttons, and the live bait feeder releases on its interval only.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

Feeders:

- Each feeder gets a close clip from the artist. Until then, code can play the open clip in reverse.
- Code draws the chain of the live bait feeder from the pole to the animal, like a lead.

Vehicles:

- Dye changes the colours of a vehicle (a tint), and the vehicle uses up the dye. A new wrench item changes the variation.
- Vehicle damage, wrecks and repair wait for a later release (Unassigned backlog of the plan). The rules for hits stay: a slow vehicle pushes, and a fast vehicle hurts.
- Beta has no Tour Station. The player starts each tour by hand.

**Superseded on 2026-10-13 by the final pass:**

- Dye on a vehicle moves it to its next variation (D204). (Now a wrench changes the variation, and dye changes the colours.)
- Attacks from dinosaurs damage a vehicle. A wrecked vehicle stops and drops parts. Iron repairs it (D206). (Now vehicle damage waits for a later release.)
- The project lead did not decide a timed Tour Station. The plan keeps it out of Beta. (Now Beta has no Tour Station.)

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- The player assembles each vehicle from parts, like a lab machine. The order:
  1. the chassis
  2. 4 wheels, one at a time
  3. the engine
  4. the body
  5. the seats
  6. for the Explorer only, the tour computer.
- Every part except the body serves both vehicles. The Jeep body and the Explorer body decide the vehicle.
- Each placed part shows on the model. The basis is the asset repository: each vehicle "without wheels" and the Explorer `Wheels.bbmodel`.
- The finished vehicle becomes the vehicle that a player can drive.
- The wrench changes the variation of an assembled vehicle. Dye tints the colours. Vehicle damage stays out of Beta.
- Recipes, all from vanilla materials:
  - wrench: 3 iron on a diagonal and 1 copper
  - chassis: a minecart and 4 iron
  - wheel: a slime block and 1 iron. One craft gives 4 wheels.
  - engine: a piston, a furnace, 4 iron and redstone
  - seats: 5 leather
  - Jeep body: about 10 iron and 1 glass pane. Explorer body: about 20 iron, with a block of iron, and 3 glass panes.
  - tour computer: a comparator, 2 redstone and 1 gold
  - tour track: 6 iron, 1 redstone and 2 smooth stone. One craft gives 16, like a powered rail.
  - stop marker: a tour track and a redstone lamp. The lamp lights while the Explorer stands at the marker. An anvil-style field names the stop.

**Superseded on 2026-10-13 by the last open items (Z-8):**

- All variations ship. Each vehicle has one item (D204). (Now the player assembles each vehicle from parts.)

### 11.13 Not in Beta

- Pteranodon
- plants and wood sets
- the tablet and the DNA server
- hybrids and false eggs
- gates, the overhanging fence and backup generators
- trace fossils, generic fossils and terracotta host stone
- the drill extractor
- turf wars and vision that needs movement
- the "Dino Feed" item
- animals that are not dinosaurs
- aircraft and boats
- the enclosure marker, and park signs other than the paddock sign of F3.4
- diseases and their treatment
- riding, planned later for the Triceratops, the Gallimimus and the Brachiosaurus (D487)
- a coloured light flash for a fence short circuit or a lab accident (D491)

### 11.14 Decisions that stay open

- **Stat cards.** The project board has no stats for five species (section 8.6). The interim values of section 11.16 are the working values.
- **Guns.** Some guns are in Beta. The project lead answered "not decided" on the kinds of gun.
  - The design document has three kinds: tranquilizer, stun and capture, and lethal.
  - The asset repository has models for 11 guns. It has ammo sprites for a dart, a taser cartridge and a shotgun shell.
  - On a second question with that inventory, the project lead answered "not decided" again.
- **Animation speed that follows body size.** On 2026-10-06 the project lead answered "not decided". The plan does not build it (decision D14). Look-around was answered later: the head looks in code, and head clips play through a Nublar bone updater (D333, D341).
- **The T. rex sounds.** The asset repository question waits for the artist (D91).

The Decisions register in the plan holds every answered item.

### 11.15 Systems in Beta that have no code

- digsites, the paleontologist profession, Paleo-Illager sites and maps
- remains, carcasses and drops
- assembly from parts for the egg printer
- recipes for the egg printer, the incubator, their parts and their upgrades
- pylons and the large generator
- gene effects, variation for each animal, edit risk, skin variants and special genes
- packs, pack hunting, block grazing, breeding and taming. Herds and herd grazing have 1.20.1 code on `kash's-slop`, committed on 2026-10-11 in 582fbb0 (herd work)
- detection levels and stress. Scent trails left Beta on 2026-10-12 (section 11.10)
- the herbivore feeders, the live bait feeder and the fence switch
- vehicles, the tour track and guns

This scope is larger than the code on each branch.

### 11.16 Interim stats for five species

The analysis drafted these values on 2026-10-05. The project lead first asked for a draft in this document only. Later on that date, the project lead selected the values as the working values in the game data. Each card replaces its column when the card arrives.

The project lead also asked for a draft of the stats that this table does not have.

| Stat | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | Brachiosaurus | Tyrannosaurus card |
| --- | --- | --- | --- | --- | --- | --- |
| Health | 35 | 40 | 40 | 140 | 300 | 155 |
| Damage | 8 | 6 | 3 | 13 | 12 | 16 |
| Defense | 4 | 3 | 2 | 14 | 10 | 12 |
| Speed | 0.65 | 0.55 | 0.75 | 0.35 | 0.25 | 0.50 |
| Energy | 149 | 135 | 203 | 162 | 244 | 203 |
| Group size | 3 to 6 | 1 to 3 | 6 to 12 | 4 to 6 | 3 to 5 | 1 to 2 |

Basis of the values:

- The analysis set health, damage, defense and speed by comparison with the Tyrannosaurus card. No formula gives them.
- Health and defense follow body size. Triceratops has the highest defense because of its frill and horns.
- Damage follows body size and the aggressiveness rating of the design document (section 7.3).
- Speed is higher for small species. Gallimimus is the fastest.
- Energy is 203 x the metabolism rating / 7.5. The Tyrannosaurus card has 203 energy, and its metabolism rating is 7 to 8.
- Group size follows the group rating of the design document.
- Issue #6 gives a size class for three of the species: Velociraptor is medium, and Triceratops and Tyrannosaurus are large.

**Stats that the first table does not have.** The project lead asked for research and for growth time from body mass. The project lead also said that real values do not always give good gameplay. The values below are a draft for review. The project lead did not approve them.

Research data, from the Wikipedia articles of the species, read on 2026-10-05:

| Species | Body mass | Height | Growth data | Egg data |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | 5.4 to 8.0 t for most modern estimates | 3.7 to 4 m at the hip | Fast growth from about 14 years. Maturity at 16 to 20 years. Oldest specimens about 30 years | One 2026 study gives 21 to 32 eggs |
| Triceratops | 6 to 10 t | 2.3 to 3.0 m tall | None in the article | None |
| Brachiosaurus | 28.3 to 46.9 t | 9.4 m, or 12 to 13 m | None | None |
| Velociraptor | 14 to 20 kg. The film animal is about 90 kg | 0.5 m at the hip. The film animal is about 1.7 m tall | None | None |
| Dilophosaurus | About 400 kg | 1.5 to 1.75 m at the hip | 30 to 35 kg for each year when young | None |
| Gallimimus | 400 to 490 kg | 1.9 m at the hip | None | None |

Limits of the research:

- The articles have growth data for two of the six species only.
- The articles have egg data for Tyrannosaurus only.
- The analysis found no source for health regen, hunger or thirst. The values for hunger and thirst are arithmetic, not research. The lead picked the healing time of each species (D922).

Franchise data. The project lead asked for a range from the Jurassic World Evolution games and the film data. The values are from the paleo.gg databases for the two games, read on 2026-10-05:

| Species | Height in m, game 1 / game 2 | Mass in kg, game 1 / game 2 | Social group, game 1 / game 2 | Attack, game 1 / game 2 | Defence, game 1 / game 2 | Incubation, game 2 |
| --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 5 / 5.2 | 18,000 / 8,400 | 1 / 1 to 2 | 109 / 109 | 30 / 30 | 10 min |
| Velociraptor | 2 / 1.7 | 150 / 226 | 2 to 6 / 2 to 3 | 60 / 45 | 16 / 18 | 3 min |
| Brachiosaurus | 6 / 12.4 | 60,000 / 56,000 | 1 to 5 / 1 to 2 | 39 / 77 | 0 / 90 | 5 min 15 s |
| Triceratops | 3 / 3.6 | 12,000 / 12,000 | 1 to 6 / 2 to 3 | 60 / 76 | 30 / 38 | 3 min 45 s |
| Dilophosaurus | 2 / 1.6 | 400 / 300 | 1 to 12 / 3 to 4 | 47 / 35 | 15 / 16 | 1 min |
| Gallimimus | 2 / 3 | 400 / 450 | 1 to 18 / 6 to 7 | 6 / 8 | 0 / 0 | 1 min 30 s |

- Game 2 gives an egg clutch for two species: Dilophosaurus 3 to 8 and Gallimimus 6 to 10.
- The analysis could not read Jurassic-Pedia or the wikis of the games. The sites refused the requests of the analysis.

Game 3. A first version of this section said that no database exists for the third game. That statement was wrong, because the analysis did not look. The paleo.gg database for game 3 has the same height, mass, attack, defence and social group as game 2. It adds these values:

| Species | Eggs for each batch | Appetite | Sedative resistance | Poison resistance |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | 1 to 2 | 150 | 120 | 150 |
| Velociraptor | 2 to 5 | 50 | 60 | 155 |
| Brachiosaurus | 1 to 2 | 300 | 180 | 250 |
| Triceratops | 1 to 4 | 125 | 120 | 100 |
| Dilophosaurus | 3 to 6 | 50 | 60 | 155 |
| Gallimimus | 4 to 6 | 125 | 60 | 82 |

- The game 3 pages give no growth time for a juvenile.

Film data:

| Animal | Height | Length | Mass | Source |
| --- | --- | --- | --- | --- |
| Tyrannosaurus, 1993 animatronic | 6.1 m | 12 m | 4,100 kg | Wikipedia article "Rexy" |
| Velociraptor "Blue" | 1.7 m | 3.9 m | | Size chart of the 2018 film, from a search result |
| Brachiosaurus | 12.4 m | 21.5 m | | The same chart |
| Triceratops | 3.6 m | 8.9 m | | The same chart |
| Gallimimus | 3.0 m | 4.7 m | | The same chart |
| Dilophosaurus, 1993 animatronic | 1.2 m | 3 m | | A search result |

- The analysis did not read the size chart itself. The values are from a search result that quotes a fan page.
- The heights and lengths of games 2 and 3 are the same as the values of that chart.
- Other film data: the Wikipedia articles give about 1.7 m and 90 kg for the film Velociraptor.

Jurassic-Pedia. The project lead named this site as a franchise source. The analysis read the six species pages on 2026-10-05, in the browser of the project lead:

| Species | Height | Length | Mass | Other data |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | 3.5 m at the hip, 5.2 m at the head. One animal of 5.5 m | 12.3 to 13 m. One animal of 13.5 m | 7 to 12 tons | |
| Velociraptor | 1.7 to 1.8 m with the head up | 2.4 to 4.6 m, 3.4 m on average | 68 to 226 kg | Nests of 10 to 13 eggs. One group laid 8 eggs |
| Brachiosaurus | 12.4 to 15.85 m | 21.5 m and more | 25,401 to 56,245 kg | |
| Triceratops | 2.7 to 3.6 m. A maximum of 4.5 m | 6.1 to 9.1 m. A maximum of 10.5 m | 5,443 to 9,979 kg | |
| Dilophosaurus | 1.8 m at the hip | 6 m | 454 kg | Many animals stay at 2.7 m long and 1.5 m tall |
| Gallimimus | 1.9 m at the hip, 3 m in total | 4.7 to 7.9 m | 204 to 454 kg, 440 kg on average | Speed of 48 to 56 km/h |

- The site quotes the lifespans of game 3. It gives no growth time.

Dilophosaurus. The project lead gave this instruction: the size data for Dilophosaurus is the real scientific data, and the film size does not apply.

- Real data from the Wikipedia article: about 7 m long and about 400 kg for the largest specimen.
- The first specimen was about 6 m long, 283 kg and 1.36 m at the hip.
- The article gives a hip height of 1.50 to 1.75 m for the species.

Draft values:

| Stat | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | Brachiosaurus | Tyrannosaurus card | Basis |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Growth time, in days of the game | 29 | 31 | 31 | 47 | 57 | 45 | Body mass, with a compressed range |
| Height range, in blocks | 1.7 to 1.8 | About 3 | 3 | 2.7 to 4.5 | 12.4 to 15.85 | 5.2 to 6.1 | Franchise sources, 1 metre for 1 block. Dilophosaurus: real data |
| Mass range, in kg | 68 to 226 | 283 to 400 | 204 to 454 | 5,443 to 12,000 | 25,401 to 56,245 | 4,100 to about 11,000 | Franchise sources. Dilophosaurus: real data |
| Group size range | 2 to 3 | 3 to 4 | 6 to 7 | 2 to 3 | 1 to 2 | 1 to 2 | Games 2 and 3 |
| Appetite | 50 | 50 | 125 | 125 | 300 | 150 | Game 3 |
| Health regen, in ticks for each half heart | 343 | 360 | 240 | 386 | 240 | 310 | The lead's times for a full heal, 2026-12-17 (D922) |
| Hunger | 27 | 27 | 67 | 67 | 160 | 80 | Appetite of game 3, on the scale of the card |
| Thirst | 23 | 23 | 58 | 58 | 140 | 70 | The same ratios as hunger |
| Egg clutch | 2 to 13 | 3 to 8 | 4 to 10 | 1 to 4 | 1 to 2 | 12 to 24 on the card, 1 to 2 in game 3 | Games 2 and 3, and Jurassic-Pedia |
| Hatch success | No data | No data | No data | No data | No data | 5% | No research data |

Rule for each stat:

- The project lead gave the source sequence: numbers from the Jurassic Park franchise are first, and real scientific data fills the gaps.
- The analysis could not read the franchise wiki on 2026-10-05, because the site refused the request. The only franchise numbers in this draft are the film Velociraptor of about 1.7 m and 90 kg.
- Growth time: 45 days x the eighth root of (body mass / 8.4 t). The Tyrannosaurus card gives 45 days, and 8.4 t is its mass in game 2.
- The fourth root is a general rule of biology for growth time against body mass. The analysis used it from general knowledge and did not read a source for it.
- The fourth root gives 15 to 69 days. The project lead asked for a compressed range, so the draft uses the eighth root, which keeps the sequence of the species.
- Growth time is a config value for each species. Playtests set the final values.
- The masses in the rule are the masses of game 2. For Dilophosaurus the rule uses the real mass of 400 kg.
- The franchise sources are the films, the three games and Jurassic-Pedia.
- The project lead gave this rule: where game 1 does not agree with all the other sources, the draft ignores game 1.
- That rule removed these game 1 values:
  - the heights of Velociraptor, Gallimimus, Brachiosaurus and Tyrannosaurus
  - the lengths of Gallimimus, Brachiosaurus and Tyrannosaurus
  - the masses of Brachiosaurus and Tyrannosaurus
  - the social group of each species
- The project lead gave this rule: the draft ignores length, because height sets the scale of a model. The source tables above keep the lengths that the sources give.
- The project lead gave this rule: a height is the height at the highest point of the body. A hip height is not a height for this document.
- Each value in the height row is a height at the highest point.
- For Dilophosaurus, the scientific sources that the analysis read give hip heights only. The one value for the full height is about 3 m, from the Wikipedia article.
- That value is weak. The article calls it the "assumed true height" in its section about the film.
- The project lead selected about 3 blocks as the working height for Dilophosaurus. Playtests set the final value.
- Height range, mass range and group size range: the lowest value and the highest value of the franchise sources.
- The franchise ranges replace the real values of the first draft. The research table above keeps the real values.
- Appetite: game 3 has a value for each species. It is the franchise source for the hunger row.
- Egg clutch: the Tyrannosaurus card gives 12 to 24 and game 3 gives 1 to 2. The two sources do not agree.
- The project lead selected the model of the card for each species: a large clutch with a low hatch rate.
- The Tyrannosaurus card values stay: a clutch of 12 to 24 and a hatch success of 5%.
- Clutch size and hatch success are config values for each species. Playtests set the final values.
- The game values in the egg clutch row are small clutches. They do not agree with the model of the card.
- No source gives a large clutch or a hatch rate for the other five species. Those values are not set.
- Health regen: each species heals in its own time (D922). From empty to full: Gallimimus 8 minutes, Velociraptor 10, Dilophosaurus 12, Tyrannosaurus 40, Triceratops 45, Brachiosaurus 60.
- Hunger: the appetite of game 3, on the scale of the card. The Tyrannosaurus keeps the card value of 80, and its appetite in game 3 is 150.
- Thirst: the same ratios as hunger, from the card value of 70. No source gives thirst.
- Hunger and thirst are config values for each species. Playtests set the final values.

Points for gameplay:

- With the mass rule, Gallimimus grows faster than Triceratops.
- Triceratops takes 47 days, two more than Tyrannosaurus, because its mass in game 2 is larger.
- Brachiosaurus takes 57 days. That is about 19 hours of play.
- The Tyrannosaurus card has a group size of 1 to 2 and a height of 3.78 to 6 blocks. The two games agree with the group size.
- The first interim table has a Brachiosaurus defense of 10, below Triceratops at 14. Game 2 has the opposite sequence: 90 against 38.
- The real Velociraptor of 17 kg has a height of 0.5 blocks. The film animal is the basis of the model.

**Model heights.** The analysis measured each geometry file with the bone rotations applied. A first measure on the same date did not apply the rotations, and its values were wrong.

| Species | Model height, in blocks | Render scale at commit 4244f62 | Height in the game at that commit | Real animal |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | 4.0 | 1.0 | 4.0 | 3.7 to 4 m at the hip |
| Velociraptor | 3.5 | 0.6 | 2.1 | 0.5 m at the hip. The film animal is about 1.7 m tall |
| Dilophosaurus | 4.3 | 0.5 | 2.1 | 1.5 to 1.75 m at the hip |
| Gallimimus | 3.3 | 1.0 | 3.3 | 1.9 m at the hip |
| Triceratops | 2.3 | 2.0 | 4.6 | 2.3 to 3.0 m tall |
| Brachiosaurus | 7.8 | 2.5 | 19.4 | 9.4 m, or 12 to 13 m |

- The real sizes are from the Wikipedia articles of the species, read on 2026-10-05.
- The model height includes the highest part of the model. For Velociraptor that part is the quills, and for Dilophosaurus it is the frill.

**Render scale.** The project lead gave this rule: 1 metre is 1 block. The real height sets the base height of the model.

- Triceratops: the target base height is 3.0 blocks. That height needs a scale of 1.32. The code has 2.0 (`TriceratopsRenderer.java:22`).
- Brachiosaurus: the target base height is 12.5 blocks. That height needs a scale of 1.61. The code has 2.5 (`BrachiosaurusRenderer.java:22`).
- Wikipedia has two height estimates for Brachiosaurus. The analysis used the larger estimate because the model has a raised neck.
- These values are targets. The code does not have them.
- The other four species are near the real size or the film size.

**Game data.** At commit 4244f62, the six species config files do not have the working values. The files are in `R/data/projectnublar/config/dinosaurs/`. On 26.2, the six species files are in `R/data/projectnublar/species/` and have the working values of section 11.16 (M0.B00). The Gallimimus `group_size_max` is the herd test value 20.

- The project lead gave this rule on 2026-10-05: the analysis does not edit code without explicit approval.
- The analysis made changes to the six config files and to two renderers on that date. The project lead told the analysis to revert them, and no change stays.
- The table below maps the working values to the config fields for the person who makes the change.

| Stat of the first table | Config field | Note |
| --- | --- | --- |
| Health | `max_health` | |
| Energy | `max_stamina` | |
| Damage | `attack_damage` | |
| Defense | `resistance` | Sets the armor attribute (`DinoNeedsUtils.java:212`) |
| Group size | `group_size` | One number. The herd work reads it as the group capacity (`JoinGroup`). The Gallimimus file holds the herd test value 20 |
| Speed | `speed_multiplier` | A comment disables the speed line (`DinoNeedsUtils.java:210`). The unit is different from the card |

- The Tyrannosaurus file has placeholder values also. Its card gives 155, 203, 16, 12 and a group size of 1 to 2.

**M2 open items, decided by the project lead on 2026-10-12:**

- The values of the first table stay the working values (D12).
- The project lead accepted the growth times of the draft table. Playtests tune them.
- The project lead accepted the hunger and thirst rows of the draft table, with one change. Gallimimus gets about 40 hunger and 35 thirst, below Triceratops. Playtests tune these values.
- The render-scale targets are the interim heights until the real cards arrive (D11): Triceratops 3.0 blocks (scale 1.32) and Brachiosaurus 12.5 blocks (scale 1.61).
- Claude drafts the egg clutch and the nest hatch rate for each species (section 11.10). The other rows of the draft table stay a draft.

**Superseded on 2026-10-12 by the M2 open-items pass:**

- The values below are a draft for review. The project lead did not approve them. (Now the project lead accepted the growth, hunger and thirst rows.)
- The draft table gives Gallimimus 67 hunger and 58 thirst. (Now about 40 and 35.)

**Final open items and draft reviews, decided by the project lead on 2026-10-13:**

- The project lead accepts the clutch sizes of the draft. Velociraptor 8 to 13, Dilophosaurus 12 to 24, Gallimimus 15 to 30. Triceratops 15 to 25, Brachiosaurus 15 to 30. The Tyrannosaurus keeps 12 to 24.
- Each nest hatch rate of the draft goes up by a quarter. Tyrannosaurus 6 %, Velociraptor 25 %, Dilophosaurus 16 %. Gallimimus 15 %, Triceratops 11 %, Brachiosaurus 6 %.

**Superseded on 2026-10-13 by the final pass:**

- The Tyrannosaurus card values stay: a hatch success of 5 %. (Now 6 %. This is a flag for the project lead.)
- No source gives a large clutch or a hatch rate for the other five species. Those values are not set. (Now the clutch draft sets them.)

**Last open items, decided by the project lead on 2026-10-13 (Z-8):**

- The project lead accepts a nest hatch rate of 6 % for the Tyrannosaurus. The rate of the species card, 5 %, goes up by a quarter, as for the other species.

**Superseded on 2026-10-13 by the last open items (Z-8):**

- The Tyrannosaurus nest hatch rate of 6 % is a flag for the project lead. (Now the project lead accepts 6 %.)

### 11.17 Config, platform and repository

**Config format:**

- A TOML settings file in the config folder holds the global balance numbers. Issue #1 shows this format.
- Examples of those numbers are yields, times, chances and power values.
- Datapack JSON holds the data for each species: stats, fossil sets, diets and gene effects.
- Tags let other mods add items to the diet lists.
- Where the split is not clear, the developers select the simpler format.

**Loaders and game version:**

- The mod moves to a newer Minecraft version. The project lead gave the rule for the version.
- The rule: the latest version for which Fabric, Forge and NeoForge have current support.
- The mod ships on Fabric and NeoForge. NeoForge replaces Forge on the new version.
- Fabric and NeoForge must be playable at the Beta release.
- As a result, a feature is complete only when the parts for each loader exist and a test in each loader passes.
- The port occurs before the new Beta systems. The sequence is:
  1. Integrate the three branches (section 2.6).
  2. Port to the new version.
  3. Build the new Beta systems.
- The port target is Minecraft 26.2. The project lead selected it from the candidates below.

**Version candidates.** The analysis read the release data of the game, the loaders and the libraries on 2026-10-05:

| Version | Release date | Fabric | NeoForge | Forge |
| --- | --- | --- | --- | --- |
| 26.3 | 2026-09-15 | Stable | Beta builds only | No recommended build |
| 26.2 | 2026-06-16 | Stable | Stable | A recommended build |
| 26.1.2 | 2026-04-09 | Stable | Stable | A recommended build |

- If beta builds are current support, the rule selects 26.3. If they are not, the rule selects 26.2.
- The project lead selected 26.2.
- Five of the six libraries have releases for Fabric and NeoForge on these three versions.
- The five libraries are GeckoLib, SmartBrainLib, Architectury, Common Networking and Forge Config API Port.
- On 26.2, GeckoLib is at version 5 and SmartBrainLib is at version 2. Both are major upgrades from the 1.20.1 versions (4.7.3 and 1.15).
- GeckoLib 5 moves each class that the mod imports to a new package (31 files). Five of those classes do not exist in GeckoLib 5.
- SmartBrainLib 2 does not have `BrainUtils` (22 files use it), `BrainActivityGroup` or `SBLLoader`. On 2026-10-06 the project lead put both upgrades into phase P2 of the plan.
- Botarium has no release after Minecraft 1.20.4. Its newest release is from 2024-06-29.
- On 1.20.1, the mod used Botarium for energy and fluids in 8 files. The port replaces it.
- On 2026-10-06 the project lead selected Balm as the replacement, for energy and fluid storage only. Balm has builds for Fabric and NeoForge on 26.2. Forge Config API Port stays for config. Architectury stays for registration only (lead, 2026-10-25). The packets use the vanilla custom payloads, not Common Networking (D263).
- Common Storage Lib is the successor of Botarium from the same team. On 2026-10-06 it had builds for 1.21 and 1.21.1 only. The port plan compares it with Balm again on the day the port starts.
- The project lead gave this rule: do not write an internal solution when a library gives the same function.
- On 2026-10-10 the project lead confirmed the rule for the libraries that the mod already depends on:
  - Where SmartBrainLib 2, GeckoLib 5 or Balm gives a hook for a need, the mod calls the library through its API.
  - The mod does not copy library code. It does not write a second version of a library feature.
  - Examples: SmartBrainLib 2 ticks the brain, `onlyScanIf` gates sensors, and the built-in sensors and behaviours cover nearby entities, attack targets, flee, follow and breeding. GeckoLib 5 gives triggered animations, additive controllers, bone updaters and scaling from the scale attribute.
  - The mod has its own code only where no hook exists, for example stamina chases, scent trails, dominance, nests and herd formation. That code uses the base classes of the library.
  - Where a library does not have a feature, for example animation LOD in GeckoLib 5, the mod uses the extension points of the library. The mod does not fork the library.
  - The project plan has this rule in its global constraints. The source is `reports/Reference mod survey for Beta.md`.
- These versions need Java 25. Since the port (M0.P2), the mod uses Java 25 (`java_version=25`).
- The MultiLoader Template has a branch for each of these versions. Its modules are `common`, `fabric` and `neoforge`.
- From version 26.1, the game code has no obfuscation. Parchment mappings are not available and are not necessary.

**Saved worlds:**

- Only the team has worlds for the rewrite. They are test worlds, and the team can discard them.
- As a result, block ids and item ids can change.
- The two ids with spelling errors can get the right spelling (section 5.3).
- The `rft/adversing` branch does not need to keep the old fossil block ids.

**Licence:**

- The licence is not decided. LGPLv3 and CC0 are the two candidates.
- The project lead decides the licence before the first public release.
- No answer gives the terms for the art.

**Park-system diagrams:**

- The seven diagrams (section 7.7) are background reference. No Beta feature must agree with them.
- The diagrams are also targets for the time after Beta.
- The project lead did not select the tour diagram as the design for the Beta tour routes.

---

## 12. Reference mod surveys

Three surveys read other mods for patterns that Nublar can use. A fourth survey checked animation tools and references (12.4). A fifth read a visual and sound overhaul pack and the three client mods that it uses (12.5). A sixth read an animation library (12.6). A seventh returned to one creature mod after its port to 26.1.2 and read its config library (12.7). An eighth read a dinosaur mod and its animation library (12.8). Each survey has a full report in `reports/` and a folder of research notes in `research_notes/`. This section gives the results that matter for the plan. The reports have the evidence, the clean-room specifications and the repository facts.

The surveys use the same labels as the reports:

- `[v]`: The survey checked the item in source at the commit that the notes name.
- `[doc]`: The item comes from a README, a wiki, a changelog or a store page.
- `[inf]`: The item is an inference.

A cost figure without `[v]` is an estimate. Nobody profiled a 26.2 build.

### 12.1 Entity and creature mods (2026-10-10)

Full report: [Reference mod survey for Beta](../reports/Reference%20mod%20survey%20for%20Beta.md). Notes: `research_notes/Reference mod survey for Beta/` (13 files).

The survey rated 135 techniques from creature mods against modules B11 to B27. The main results:

- Nublar's own code causes most of the cost. Three block-scanning sensors cost about 22 ms per tick at 100 dinosaurs, with aligned spikes near 440 ms (estimate). A feeder registry, a remembered water source and gated, jittered SmartBrainLib 2 sensors cut this cost below 0.1 ms.
- SmartBrainLib 2 ticks the brain itself. The manual brain tick must go, or every brain ticks two times.
- Per-tick machine packets, fence line walks and colour layers were the next costs. The colour layers used about 80 % of each frame with 20 Gallimimus. Since F2.4 the game lays the layers of a dinosaur into one skin, so its body draws in one pass.
- The mods agree on vanilla idioms: commands like a wolf, eggs like a turtle, group retaliation like a bee and a 5-minute breeding cooldown.
- No surveyed creature mod implements twelve Nublar features, for example chance-based detection, scent trails, stamina-limited chases and wire-health fences. Vanilla classes supply most of their parts.
- The survey gave 27 clean-room specifications (S1 to S27) and six open items (O1 to O6).
- On 2026-10-10 the project lead made one rule from the survey. Where SmartBrainLib 2, GeckoLib 5 or Balm gives a hook, the mod uses the hook (section 11.17).

### 12.2 Optimization and technology mods (2026-10-10)

Full report: [Optimization and tech mod survey for Beta](../reports/Optimization%20and%20tech%20mod%20survey%20for%20Beta.md). Notes: `research_notes/Optimization and tech mod survey/` (11 files).

The survey read about 90 repositories in two groups:

- Optimization mods: render, culling, server tick, memory, chunk, network and log mods (Sodium, Lithium, EntityCulling, ImmediatelyFast, FerriteCore, C2ME, Immersive Optimization and others).
- Technology mods: Create and its add-ons, Mekanism, Immersive Engineering, Powah and Refined Storage 2.
- Vehicle, transit and security mods: Automobility, MTR, SecurityCraft, CC: Tweaked and others.
- Content mods: Quark, Tinkers' Construct and Ad Astra.

It rated 167 techniques against modules B00 to B25 and the backlog. It gives 15 clean-room specifications (T1 to T15) and 15 open items (O7 to O21).

#### Main result

The optimization mods make vanilla cheaper. They do not remove the costs of a mod:

- Lithium does not speed up SmartBrainLib 2 brains `[v]`.
- Lithium cannot let a hopper sleep next to a modded container `[v]`.
- The block-entity bakers (EnhancedBlockEntities, BetterBlockEntities) skip modded block entities `[v]`.
- Immersive Optimization skips whole ticks of far entities. Code that counts ticks then runs slow `[v]`.

As a result, Nublar must remove its own costs. Three rules carry most of the gain:

1. Still things use static geometry. Fence posts, wires and idle machines draw from the chunk mesh or a block model, not from a block-entity renderer each frame.
2. One network object runs each power grid. Posts, pylons and conduits do not tick.
3. Work happens only on change. Timers use game time, not tick counts.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Fence posts and wire segments as block models in the chunk mesh. A block-entity renderer only for sparks and a breaking wire | B15 | 900 wire block entities cost no per-frame work `[inf]` |
| 2 | One power network object per connected group. Merge on connect. Flood again on break. Energy stays on the block entities | B14, B15 | 60 posts make one energy call per tick, not 60 tick methods |
| 3 | Game time for every deadline. Queues that accept gaps. A distance band inside the brain | B17, B25, B26 | Needs and herds stay correct when a server slows far animals |
| 4 | Exact culling boxes for dinosaurs, machines and wire spans | B09, B12, B15, B16 | A Brachiosaurus neck does not vanish at the screen edge |
| 5 | Named machine issues, fault smoke and a hover box | B12, B14 | The incubator says "No bedding" |
| 6 | Save data and sync data apart. Coalesced sync. Active look off after 60 ticks | B12, B14 | A few small packets per state change |
| 7 | Client-only effects in `aiStep` or server events, not in `tick` | B16, B25 | Off-screen animals still make sounds |
| 8 | Genome and drives as compact `StreamCodec` data. `DinoData` gets `equals` | P2, B06, B16 | A 100-species drive syncs about 2.4 KB `[inf]` |
| 9 | Small block states. Light and path types from the state only | B01, B12, B15 | The fossil set stays near 4,600 states |
| 10 | Tour rules: stop for a tag list, horn after a delay, redstone hold, dwell and announcements | B22 | The Explorer waits for a Triceratops and names each stop |
| 11 | Standard item, energy and fluid capabilities with per-side rules | B12, B14, B20 | CC: Tweaked, Refined Storage, Mekanism and Create work with no compat code |
| 12 | Pooled ambient sound. Particles on events only | B12, B15, B16 | A long fence hums with a few sound instances |

#### 26.2 availability

A compat item can ship only when the other mod has a 26.2 build. The survey checked Modrinth and GitHub on 2026-10-10.

| Group | On 26.2 | Not on 26.2 |
| --- | --- | --- |
| Libraries | Balm 26.2.0.9, GeckoLib 5.5.6, SmartBrainLib 2.0.3, Architectury, Common Network, Forge Config API Port, Team Reborn Energy 5.0.0 | Common Storage Lib (1.21.1), Flywheel (26.1.2), Ponder (26.1) |
| Optimization | Sodium, Iris, Sodium Extra, Lithium, EntityCulling, ImmediatelyFast, MoreCulling, FerriteCore, Immersive Optimization, Particle Core, LambDynamicLights. Fabric only: C2ME, Krypton, VMP, Nvidium | Embeddium, ModernFix (26.1.2), VulkanMod |
| Technology | CC: Tweaked (both loaders), SecurityCraft (NeoForge), Alternate Current, Create Fly (a separate Fabric rewrite of Create) | Official Create, Mekanism files (26.2 branch only), Immersive Engineering, Refined Storage 2 (26.1.2), Powah (26.1.2), Simple Radio, Automobility, MTR, Quark, Tinkers' Construct, Ad Astra |

Results for compat:

- Every optimization duty applies from the first port build.
- An optional CC: Tweaked peripheral can ship with Beta on both loaders.
- Create exists on 26.2 only as Create Fly on Fabric. The Create compat items wait.
- Ponder, Refined Storage 2 and ModernFix need a 26.2 release before a test.
- Energized Power 3.0.6 has a 26.2 build for each loader (published 2026-11-01). M0.P2 read its cable code. On NeoForge, the cable finds energy blocks through `Capabilities.Energy.BLOCK`. On Fabric, it finds them through Team Reborn Energy `EnergyStorage.SIDED`. The lead checks the cable on the Nublar generator in game (M0.P2 Task 24).
- EntityCulling never applies the box while `shouldRenderOffScreen()` is `true`. On Fabric, its exact box is not available without a mixin. M0.P2 adds no mixin (section 3.4).

#### Platform first

The lead's rule applies: where the platform or a library that the mod uses covers a need, the mod uses it. Balm stays the bridge for energy and fluid storage only. Architectury stays for registration only (lead, 2026-10-25). Forge Config API Port stays for config. Both have 26.2 builds. The packets use the vanilla custom payloads (D263).

| Need | What covers it | What Nublar writes |
| --- | --- | --- |
| Energy on machines and generators | Balm. It bridges to the NeoForge 26.2 `EnergyHandler` and, when Team Reborn Energy is present, to Fabric `[v]` | Rules for which blocks give and which accept |
| Fence and pylon network | Nothing `[v]` | The network object (T1) |
| Items in and out of machines | Vanilla `Container` and `WorldlyContainer`, wrapped by both loaders `[v]` | Rules for each face |
| Fluids | Balm `FluidTank`, or the loader fluid APIs | Nothing more |
| Item data | Vanilla data components with codecs | The component records |
| Level and chunk data | `SavedData` and data attachments | The data records |
| Packets | Vanilla custom payloads: `CustomPacketPayload` with `StreamCodec`, registered by one class per loader (D263) | Payloads and server checks |
| Render boxes | NeoForge `getRenderBoundingBox` on the renderer. Fabric has none. Vanilla `shouldRenderOffScreen` is the coarse fallback `[v]` | The box values |
| Static fence geometry | Block models. NeoForge model data and `AddSectionGeometryEvent`. Fabric `emitQuads` with `RenderDataBlockEntity`. Sodium supports all of them `[v]` | One shared `FenceVisual` record and two small loader adapters |
| Tracking range | Vanilla `EntityType.Builder` values `[v]` | Values per species and vehicle |
| Track following | Vanilla `BaseRailBlock`, `RailShape`, `AbstractMinecart.exits` `[v]` | The rail-follow mode of the Explorer |
| GameTests | Vanilla, NeoForge and Fabric test hooks `[v]` | Tests in `common` |

#### Rules for the mod's own code

Server:

- Posts, pylons and conduits have no ticker. Machines return early when idle. Recipe lookups run only on a slot change.
- Timers use game time. `FallbackBudget` and the tick-count timers in `Dinosaur` must change (section 12.2, "Defects").
- Dinosaurs do not override `canCollideWith`. Vehicles are solid only to other vehicles (D999). Only the tour vehicle overrides `canBeCollidedWith`. A roof is solid only for the player above it. Path types come from the block state only.
- Each "is a player near" radius stays at 128 blocks or less.
- Periodic work has an offset per object, so many posts never check in the same tick.

Client:

- Fence geometry has three tiers: a static model, slow state in model data, and effects as particles.
- Idle machines show a static model. The GeckoLib renderer draws only while a machine works.
- All renderers of one texture use one shared render type. The mod has no OpenGL calls, no GLFW calls and no core shader.
- Bioluminescence is an emissive layer, not a moving light source.
- Each wire draws one time, from one end, with 4 to 6 segments.

Memory and network:

- Cosmetic randomness stays out of block states. The fossil look comes from the position seed.
- The fossil set has few blocks with properties, not one block for each host stone, quality and piece.
- Per-level stores use `SavedData` or attachments. No static field holds a world, an entity or a block entity.
- Payloads stay under the vanilla limits: 32,767 bytes from a client and 1 MiB from the server.
- Wire changes travel as small events. Wire health travels in 3 or 4 bands.
- Tracking range: 10 chunks for every species (D964).

Worldgen:

- Lookup maps are immutable and built on the main thread.
- Features use only the `RandomSource` that the generator gives. They place blocks only inside their region and make no drops.
- Digsite maps use the vanilla exploration map function and trade, so any async-locate mod covers them.

#### Compatibility duties

| Mod | The mod must | The mod must not |
| --- | --- | --- |
| Sodium, Iris | Give exact render boxes. Keep model data immutable | Set `shouldRenderOffScreen` on repeated block entities. Call OpenGL. Ship a core shader |
| EntityCulling | Override `getBoundingBoxForCulling`. Put client effects in `aiStep` | Put client-only logic in `tick`. Mark a non-cube block as full and opaque |
| ImmediatelyFast | Share render types. Bake the colour layers | Rely on submit order inside one render type |
| Chloride | Keep game logic out of renderers | Rely on rendering for sounds or effects |
| Lithium | Follow the collision and path-type rules. Call `setChanged` only on change | Give a block a path type that depends on a block entity |
| Immersive Optimization | Use game time. Mark the tour vehicle as always ticking | Opt out the dinosaurs |
| FerriteCore | Use the vanilla property types | Reflect into block-state internals |
| C2ME, ScalableLux | Follow the worldgen rules. Emit light with `lightLevel` | Use `level.getRandom()` in a feature. Change light every tick |
| Krypton, PacketFixer | Use platform payloads | Touch the Netty pipeline. Depend on raised limits |
| Particle Core | Spawn particles on events with their own random | Read entities in a particle tick |
| Alternate Current | Keep `getSignal` a block-state read | Keep order-dependent static state |

#### Technology gameplay fit

| Module | What fits | What conflicts |
| --- | --- | --- |
| B12 Machines | Named issues and a warning tab (Mekanism). Smoke and a dark look on a fault (Create). A hover box. One chip-speed curve with one config value. Parts without block entities | Factory lanes, a face-by-face side screen, seven upgrade cards, a walled multiblock |
| B14 Power | A network object with merge and split (Mekanism, IE, RS2, Create). One "energy per fuel tick" constant. Generator comparator output. A chunk-reload GameTest | Rotational speed as a second unit (Create). Wire loss and path search (IE). Exploding generators |
| B15 Fences | Geometry tiers. Health bands. Wire events. A per-tier config table. Spool messages that name the failure. A switch that flips the network. Decorative fences with no block entity. Shock that follows the grid (IE), after a lead decision | Unbreakable reinforced blocks. Laser tripwires |
| B20 Feeders | Adaptive polling. One code path for player, hopper and dispenser bait. Diet arrays cached on reload. Free automation through item capabilities | An "any item" filter. A POI type |
| B21 Maps | Vanilla map function and trade. A spacing rule. Digsite changes stored as differences from a seed value | A Nublar structure search on the server thread |
| B22 Vehicles and tours | Stop for a tag list, horn after a delay, redstone hold, dwell and announcements (Automobility, MTR). No dinosaur boarding. A server speed clamp. A track on `BaseRailBlock` | Vehicles as data on a thread (MTR). Hitbox entities, drifting, boost pads, fuel, upgrades. Physics ships |
| Park security (backlog) | A camera view that shows "no signal" outside loaded chunks. An alarm from vanilla sounds. Keycards as data components, later | A live picture on a block. Forced chunks. Sentries. Reinforced blocks |
| B00 Config | A `features` section: a disabled feature does not tick, but its content stays registered. Id redirects. Caps in config | A reflection-based module engine |
| B07 Genes | One rebuild function for derived stats with a version stamp | — |
| Release 1 | Ponder scenes or a guide book in the order of progression (optional) | — |

Optional compat: a CC: Tweaked peripheral for fence state and a park summary can ship with Beta. A Create shaft-to-energy adapter, Create recipes and Ponder scenes wait for 26.2 builds.

#### Defects in the code

The researchers found these defects. Each row gives the effect in the game first.

| Effect in the game | Location |
| --- | --- |
| A powered fence post top makes a shadow instead of light `[inf]` | `J/block/ElectricFencePostBlock.java:275-276` (`getLightBlock`) |
| Every fence post ticks on both sides every tick | `J/block/ElectricFencePostBlock.java:300-305` |
| A rare crash or hang when two threads read a machine shape | `J/block/api/MultiEntityBlock.java:35,83` |
| Client memory grows while wires show | `J/block/api/MathUtils.java:121,133` |
| A genome change sends the whole genome as NBT, also when nothing changed | `J/init/DataSerializerInit.java:14-24`. `DinoData` has no `equals` |
| Hundreds of wire blocks do useless work on each neighbour change | `J/block/ElectricFenceBlock.java:88-91` |
| 100 animals near feeders print about 100 log lines per second | 12 print statements in 6 files, for example `NearestFeederSensor.java:68` |
| A far herd member never gets a fallback path when a server slows far animals | `FallbackBudget.java:30` |
| Far animals recover stamina and lose needs too slowly when a server slows them | Tick-count timers in `Dinosaur.java:581,723,760-765` |
| A Brachiosaurus neck vanishes at the screen edge | `EntityInit.java:36` (`sized(2, 3)`) |
| All six species are hostile mobs with one tracking range of 160 blocks | `EntityInit.java:30-39` |
| A wire vanishes when both posts are off screen | `ElectricWireRenderer.java:25-45` |
| 300 posts submit 300 or more renders each frame `[inf]` | `ENTITYBLOCK_ANIMATED` on fence and machine blocks |
| Each colour wheel allocates 640 KB of native memory | `ColorWheelWidget.java:45,110` |

One note claimed a leak in `FallbackBudget`. It is false: `forget(UUID)` exists, and `DinoGroup.java:205` calls it `[v]`.

#### Corrections to earlier records

- Driverless vehicles have precedents. The earlier survey said that none exists. Automobility's Autopilot and MTR trains run with no driver.
- Balm has a 26.2 branch, version 26.2.0.9 from 2026-09-25. One note saw only 26.3 because its clone had one branch.
- Balm bridges to the NeoForge 26.2 `EnergyHandler`, not to `IEnergyStorage`. NeoForge marks the old interface for removal. On Fabric, Balm exposes energy only when the player installs Team Reborn Energy.
- All six species set `clientTrackingRange(10)` and `MobCategory.MONSTER` in the code.

#### Open items O7 to O21

The lead answered all 15 items. Decisions register rows D21 to D35 hold the answers.

### 12.3 JurassiCraft 3 (2026-10-11)

Full report: [JurassiCraft 3 survey for Beta](../reports/JurassiCraft%203%20survey%20for%20Beta.md). Notes: `research_notes/JurassiCraft 3 survey/` (5 files).

The survey studied JurassiCraft 3.0.14 (JC3) clean-room. JC3 is a Jurassic Park mod on NeoForge 26.1.2 with 129 species, a cloning chain, vehicles, fences and feeders. The survey rated 147 techniques against modules B00 to B27 and P2: 29 adopt, 36 adapt, 39 defer and 43 drop. It gives 23 clean-room specifications (J1 to J23) and 7 open items (O22 to O28).

The main results:

- JC3 confirms many plan items: a server-owned pose state, part ids from a reserved block, part buckets per chunk section, edge-only machine sync, strict species data and natural spawning off.
- JC3 keeps its cost low with small gates, not with a brain. A need search waits longer after each failure, skips failed targets for 600 ticks and wakes early only when a nearby chunk changes. Paths for big bodies have a node cap, one failed search per tick and a column cache.
- A world clock that counts skipped night time lets animals grow with no per-tick age work.
- JC3 has none of Nublar's signature systems: stamina chases, stress, dominance, scent, hearing, herd travel, real power, fence parity, gene editing beyond colour and driverless tours.
- JC3 draws creature colours in one pass with a core shader. This conflicts with rule OC6 and the bake spec. Open item O22 asks the lead. A presized-set mixin on a vanilla method conflicts with B25.5 (open item O23).
- The five notes disagreed in 28 places. The report settles each against the source. For example, the fence power flood covers a 16-block radius on every neighbour update with no debounce, and `processing_time` counts ticks.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Need searches with back-off to 600 ticks, a 64-slot failed-target list and a dirty-chunk wake | B17, B20, B25 | A hungry animal with no food in reach costs almost nothing, and reacts at once to dropped food |
| 2 | Growth clock that counts skipped time, with a birth stamp | B16 | Animals grow through a skipped night. No age packet per tick |
| 3 | Node cap, one failed search per tick and a column cache for large bodies | B26 | A Brachiosaurus path visits about 200 nodes, not 1,024 |
| 4 | Part index self-checks: count check, foreign parts indexed, verify switch | B27, B25 | A missed part heals on the next query |
| 5 | Pose flags and event ticks: exclusive, hold, server and client events | B27, B16, B19 | A roar is never cut off. Sounds need no packet |
| 6 | Movement keys from the vanilla input, one small packet for extra keys | B22 | The Jeep needs no drive packet of its own |

### 12.4 Animation resources and tools (2026-11-03)

Full report: [Animation resources and tools for Beta](../reports/Animation%20resources%20and%20tools%20for%20Beta.md). Notes: `research_notes/Animation resources and tools for Beta/` (11 files).

The survey checked ten resources for the F2.12 animation work:

- the GeckoLib 5 hooks, Blockbench IK and the headless Blockbench tools
- springs and procedural animation talks
- movement science, game diaries and live-animal footage
- Mowzie's Mobs and other tools

Speeds from science and from other games are reference points only. The lead tunes the game values in game.

The main results:

- GeckoLib 5 additive mode drops the model rotation of a bone. It adds the clip value to the snapshot minus the model rotation, and the renderer adds the model rotation again. 14 to 26 head, neck, jaw and tail bones per species have a model rotation. The proposal: the D333 head overlay clips use Nublar's own delta bone updater.
- `BonePositionListener#accept` gets the world, model and local positions, in that order. The point is the bone pivot. No model has a locator.
- The Brachiosaurus front legs are children of `hips`, and the breathing sway turns `hips`. With the sway after the leg IK, the planted front feet move. The move is about 0.5 px at render scale 1 today, and the D338 panting makes it larger.
- The shipped Gallimimus `move.walk` slides each foot about 5 to 7.5 px forward at touch-down, and a foot sinks about 1 px. No game speed stops this slide. The leg IK may hide part of it. The clip needs a fix.
- The headless Blockbench gates miss loop ends, foot slide and parts through the body. A script on the same pose code finds loop ends and foot slide, and runs 6 clips in about 16 s. Its overlap test also gives false flags. The `detachment` gate and the script both missed a 60° neck bend, so the F2.12 seam check needs the bend-budget table. The checker must pose the mod's model, because the artist files differ from the shipped clips.
- Exact damped springs (Holden) suit tail lag, head look and the D327 screen springs. They stay stable at any frame length.
- The lead's Blockbench 5.2.2 got the GeckoLib plugin 4.2.5 on 2026-11-03, in place of 4.1.3. The new plugin opens the mod's clip files and exports them again with no change. "Bake Inverse Kinematics" works. A baked loop needs an IK pole and a null path that closes the loop.
- The lead answered the eight open questions on 2026-11-03 (D341 to D348, and D327). The plan has the results.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Head overlay clips through a Nublar delta bone updater, not GeckoLib additive mode (D333 mechanism) | F2.13 layer 1, F2.4 | A head clip over walking turns the head from its normal pose. The head does not snap |
| 2 | Breathing sway before the leg IK, or no `hips` sway on the Brachiosaurus | F2.13 layer order | A resting Brachiosaurus keeps its front feet still |
| 3 | Tail lag as an exact damped spring on the tick, head first and tail last | F2.13 layer 6 | The tail swings behind a turn and settles. No pop at a long frame |
| 4 | A clip checker in `tools/animation/` that poses the mod's model and shipped clips | F2.12 checks (D332) | A skid, a sinking foot or a pop at the loop shows before a tester sees it |
| 5 | Gallimimus clip fixes: the `move.walk` skid, the foot sink, the `sentry` keys after its end | Art list | A walking Gallimimus plants each foot with no forward slide |
| 6 | Leg IK guards: a bend clamp, a stretch check and a stop rule | F2.8 | Legs never bend backward. A stopping animal does not shuffle |

### 12.5 Recrafted visual and sound overhaul (2026-11-04)

Full report: [Recrafted visual and sound overhaul for Beta](../reports/Recrafted%20visual%20and%20sound%20overhaul%20for%20Beta.md). Notes: `research_notes/Recrafted visual and sound overhaul/` (5 files).

The research read Recrafted Early Access 0.2.1, a paid 26.2 resource pack (4,448 files, 48 options, 47 on by default), and the 26.2 source of Polytone, Continuity and EMF, the mods that it uses.

The main results:

- Nublar must carry its own look. Under this pack, entities and block-entity renderers never bloom, get no coloured light and push no plants. EMF and Polytone entity emitters work only on vanilla `ModelPart` models, so no pack reaches a GeckoLib bone. Dinosaurs and machines use vanilla render types, so they get the pack's shading and shadows. The OC6 rule (no core shader) holds.
- All 37 Nublar sounds are streamed, and vanilla 26.2 plays at most 8 streamed sounds at once. With several dinosaurs calling, sounds drop out. This defect does not depend on the pack.
- The pack makes text 15 to 26 % wider and restyles the vanilla slider, button and tooltip sprites that Nublar screens still use.
- Patterns worth copying: options with a cost label and presets, grey particle sprites tinted at spawn, dust spawned by a chance that follows speed, slow updates for resting particles, and a loudness target for sounds.
- Verdicts: Polytone and Continuity are compat duties and pattern sources, never dependencies. EMF does not touch dinosaurs.
- The pack's armour weathering (sand, snow and wet on the local player's armour) gave the idea for F2.16 overlays that build up and fade: snow, sand, dirt, mud and blood, in steps from grey masks, with no shader.
- The lead answered the proposals on 2026-11-04 (D349 to D373). The plan has the results.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Stream only long loops; every clip under about 10 s plays from memory | F2.15 sounds | Ten dinosaurs can call at once and every call plays |
| 2 | One loudness target per sound class, true peak at or below -1 dBFS, mono for positional sounds | F2.15 sounds, Art list | Roars do not crackle |
| 3 | Random pitch and volume spread per play | F2.15 sounds | Two growls in a row differ |
| 4 | Subtitle translation keys on every Nublar sound event | F2.15, D313 | A player with sound off sees what called and from where |
| 5 | Screen labels measured with `font.width`, with "…" and a tooltip when too long; test with a 25 % wider font | F1.4 to F1.8 | Machine screens stay readable with any font pack |
| 6 | Glow reads without bloom; any halo is painted into the texture | F2.4, F1.10, F3.2 | Eyes, screens and live fences look lit with or without a shader pack |

### 12.6 AzureLib reference review (2026-11-27)

Full report: [AzureLib reference review](../reports/AzureLib%20reference%20review.md).

The review read AzureLib's 1.21.1 branch at e15bc8e (v3.2.9) and compared the cited files with its 26.3 branch. AzureLib is an MIT animation library that began as a fork of GeckoLib 4.

The main results:

- Nublar stays on GeckoLib 5. AzureLib is a reference for Nublar's own code (lead, 2026-11-27).
- From 23 October to 26 November 2026 AzureLib added bone hitboxes, a pose-layer API, IK, look-at, joint limits, spring chains with colliders, sockets and blend spaces. None of it is on AzureLib's 26.2 branch, which stopped at v4.0.6 on 2026-10-16.
- Six of the nine code layers of F2.13 have a working AzureLib counterpart. The two synced layers have none, because AzureLib poses on the client only.
- AzureLib's hitboxes take their positions from players' clients. The server-truth parts of F2.7 stay.
- AzureLib's code does not port as it is. It writes bones directly, and GeckoLib 5 bones are read-only. So the report gives specifications AZ1 to AZ12.
- The lead took the changes on 2026-11-27 (D403) and added a walk-to-run mix and a no-repeat idle rule on 2026-11-29 (D411). The plan has the results.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Tail lag grows toward the tip and stays out of the animal's own legs and the ground | F2.13 | A turning T. rex bends its tail, and the tail never passes through a leg |
| 2 | One layer runner with a weight, a fade and a restart rule per code layer | F2.13 | No code layer drifts, pops or leaves a bone turned |
| 3 | Head overlay adds the clip's offset from rest and continues from its last keyframe | F2.13 | A head clip over a walk keeps the head's normal tilt |
| 4 | The leg IK foot target keeps the clip's lift, and the solver gets guard tests | F2.8 | A lifted foot clears a step, and no knee flips at full stretch |
| 5 | A layer weight returns through its fade when a clip ends early | F2.13 | Head look eases back in after a roar that was cut short |
| 6 | The glow pass draws only lit quads, if the client profile asks for it | BH.1 | Nothing to see; the glow pass costs less |

### 12.7 Ice and Fire CE and Jupiter review (2026-11-30)

Full report: [Ice and Fire CE and Jupiter review](../reports/Ice%20and%20Fire%20CE%20and%20Jupiter%20review.md).

The review read Ice and Fire CE's master branch at 820ce75 (Minecraft 26.1.2) and Jupiter's main branch at 1d4dfc2 (v2.4.3). Survey 12.1 read Ice and Fire CE at an older commit. This review covers only the 57 commits since, the 26.1.2 port audit and its regression tests, the systems that 12.1 skipped, and the Jupiter config library.

The main results:

- The fault list of the 26.1.2 port was checked against Nublar's code. Three faults are in Nublar and not in the plan: the five machine menus never close, two sauropod neck fossil items point at a missing texture, and the fence wire geometry uses float maths on block coordinates.
- Nublar does not have the other fault classes of that port: GUI blit calls, text with alpha 0, old post-effect files, missing client recipes.
- Nublar has one client GameTest. Ice and Fire CE has 6 client tests and 35 server tests, compiled only on request and kept out of the release jar.
- Jupiter is no replacement for Nublar's TOML configs. Its generated screen for Nublar's files drops number ranges and cannot edit the two fossil piece lists. Nublar's own config screen takes four ideas from it.
- Ice and Fire CE's new gameplay is mostly a flight rework. It has no place in Beta. Its values are kept for the Release 1 Pteranodon (R08, D484).
- The report gives specifications IF1 to IF7. The lead took every change on 2026-11-30 (D434). The faults are fixed with their packages. Nublar adds no config library: "no new dependencies, only pull the code that would benefit Project Nublar".

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Machine menus check the block and the distance | Machine packages, BH.1 | A machine screen closes when the machine is broken or the player walks away |
| 2 | Rename two textures and test every asset reference | F1.1, BH.1 | No fossil item shows the missing texture |
| 3 | One act per click on any part, tested through the real click path | F2.1 | A right-click on a carcass's tail harvests once |
| 4 | Client checks for item icons, machine screens and each species | BH.1 | A blank screen or purple icon is found before the lead plays |
| 5 | Biome groups take optional common tags, and a test fails on an empty group | F1.1 | A biome from another mod joins the right fossil group |

### 12.8 Archie's Dinosaurs and Astemir Re-Lib (2026-12-02)

Full report: [Archie's Dinosaurs and Astemir Re-Lib](../reports/Archies%20Dinosaurs%20and%20Astemir%20Re-Lib%20for%20the%20plan.md). Reference guide for agents and artists: [Archie's Dinosaurs reference guide](../reports/Archies%20Dinosaurs%20reference%20guide%20for%20agents%20and%20artists.md).

The research read Archie's Dinosaurs 1.0.8 and its library Astemir Re-Lib 1.2.988 (Fabric 1.21.1) as decompiled source. It also read the wiki, the mod pages and the showcase video. Two source audits compared each statement with the code.

The main results:

- Nublar's plan already has most of what the two mods do well. Examples are leg IK, tail lag, head look, hit markers, screen shake, path limits and the pack alarm.
- The "territories" of the library are world generation. They are not animal behaviour. The rule of no home territory stays (D165, D166).
- Three library systems stay out: the Bedrock-format particle runtime, the post-processing effects and the player animation system. Vanilla particles and GeckoLib give the planned effects.
- The game loop of the mod does not fit Nublar. That loop is find, fight, tame, ride and craft armour. Taming details, one command and feedback effects fit.
- The lead answered 13 decisions on 2026-12-02 (D487 to D499). Seven improvements and eight checks go into F2.2, F2.12, F2.15, F2.5, F2.20, F2.21, F2.24, R04 and BH.1. Nublar adds no dependency.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | A footstep shake is one dip, and only for a player on the ground | F2.15 | Each footfall moves the view down one time. A player in the air feels no footstep |
| 2 | An interrupted blend starts from the pose on screen | F2.12 | The body does not snap when an attack starts in the first ticks of a walk |
| 3 | Status effects with server switches, and water that washes the spit off | F2.24, F2.20 | A stomp or a close roar slows the player. A blinded player clears the spit in water |
| 4 | A go-there command, feeder trust and a refused feed | R04, F2.21 | The owner sends a tamed animal to a block. A stressed animal refuses food and warns |
| 5 | A hungry animal warns before it starves | F2.21 | A short-tempered animal tells the player that the paddock needs food |

### 12.9 Book of Dragons and FAUNA Engine (2026-12-09)

Full report: [Book of Dragons and FAUNA Engine for the plan](../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20for%20the%20plan.md). The catalogue of systems: [Book of Dragons and FAUNA Engine systems](../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20systems.md). The designs: [Book of Dragons and FAUNA Engine designs](../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20designs.md).

The research read Book of Dragons 1.4.2 and its engine FAUNA Engine 1.3. It made a catalogue of 5,092 mechanics in 496 systems and gave each system a verdict. The encoded model and rig files of Book of Dragons stayed closed.

The main results:

- The plan already had 241 of the catalogue items.
- 138 items improve a rule that the plan has. They need no decision. They are backlog lines and test lines of their work packages.
- The lead answered 104 decisions on 2026-12-08 and 2026-12-09 (D700 to D803). He reviewed the plan edits in eight parts.
- 39 designs give the detail for the task plans. The plan cites a design as BD-1 to BD-39.
- 163 items are for later packages, 34 wait for art, and 134 do not fit Nublar.
- Both mods are reference only. Nublar copies no code and adds no dependency.

#### Top changes

| Rank | Change | Module | In-game effect |
| --- | --- | --- | --- |
| 1 | Each animal remembers each player (D700) | F2.23 | An animal trusts, fears and knows each player apart. A known keeper comes closer before it warns |
| 2 | A sight score decides when an animal notices a player or another animal (D723, D729) | F2.21, F3.2 | Distance, angle, size, water and darkness count. Animals see through fences but cannot pass them |
| 3 | Herd size raises the minimum pen size (D774) | F2.10, F2.17 | A bigger herd needs a bigger pen. Crowding itself adds no stress |
| 4 | The Velociraptor and the Gallimimus jump unpowered fences of the right height (D754) | F2.1, F3.2 | An unpowered fence that is low enough does not hold the two jumpers |
| 5 | More orders and tools for the owner of a tame (D735, D782, D784) | R04 | A roam-free order, an order wheel and a whistle that calls one animal |

One item is open and has no decision number. Renders of 2026-12-09 show that a colour pick comes out dark on the Brachiosaurus layer textures. The colour work in F2.4 must decide this.

---

## 13. Sources

- `Dumb-Code/Project-Nublar`, branches at 67bf1b5, 55e1968, aa9d047, 4244f62 and 97023cf.
- GitHub issues #1, #6 and #65, and the lists of open and closed issues.
- File lists of `Dumb-Code/ProjectNublar` for `1.16` and `master`.
- https://github.com/Dumb-Code/ProjectNublar/wiki/Fences
- https://youtu.be/W9cMQUB4EdM (Project Nublar Cloning Guide, 2022-02-19, 16:25): captions and 11 frames.
- https://www.youtube.com/watch?v=sm1PlzE5rlQ (Project Nublar Fence Demo, 2019-02-17, 1:07): 14 frames.
- https://www.dumbcode.net/guides/projectnublar/mob-genetics
- https://www.dumbcode.net/blog/state-of-dumbcode-2022
- https://www.dumbcode.net/mods/projectnublar
- The "Project: Nublar" design document, the "Mod Commission" brief and the "Project proposal". This analysis used only the asset counts from the proposal.
- The feature document folder `Minecraft Modding/PN Feature Docs/`. It is not in this repository. It also holds the three Word documents above.
  - First batch: `_Cloning Process.docx`, `Vanilla Animal DNA Effects.txt`, `## Special Genes.txt`, `Release Plan.txt`, `Primary Sources of DNA.txt`, `Dino VFX.txt`, `Idea False Eggs.txt`, `Paleo-Illagers.txt` and seven park-system diagrams (`image.png` to `image7.png`).
  - Second batch: `Tyrannosaurus.docx`, `Velociraptor.docx` and `Fossil Ore Aesthetics.docx` (draft cards from the project board), `Fossil Block Generation.docx` and `Backend Refactor.docx`.
- The design discussion with the project lead on 2026-10-05. Section 11 records the answers.
- The analysis could not read the ArtStation page, the Twitter account, the Trello board or the GitHub Projects board.
