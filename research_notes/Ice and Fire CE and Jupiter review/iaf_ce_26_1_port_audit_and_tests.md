# Ice and Fire CE 26.1.2 port: faults, audit method, test harness, and what Nublar can take

Scope: what the Minecraft 1.21.1 to 26.1.2 port of Ice and Fire Community Edition (IaF CE) broke, how the project audited and fixed it, and how its regression tests run. Then: does Project Nublar (26.2, MultiLoader `common` + `fabric` + `neoforge`, GeckoLib 5, Java 25) have the same fault classes. Read at IaF CE `master` 820ce75 (2026-11-30, mod 2.2.2, Minecraft 26.1.2, NeoForge 26.1.2.97). Nublar was read in the working tree on branch `m0.b00/config-and-species-data`; no git command was run in the Nublar repo.

Label key: `[v]` verified in source at the stated commit (file and lines, or commit, linked). `[doc]` from the repo's own docs or changelog. `[inf]` inference. `[nv]` verified in the Nublar working tree (file:line, no link). Mechanisms are in words and numbered steps. No IaF code is reproduced.

Link bases:

- IAF = `https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/` followed by the path.
- IAFC = `https://github.com/IAFEnvoy/IceAndFire-CE/commit/` followed by the hash.

The audit and fix documents are in Chinese. The wording here is my translation. The docs under `docs/issue-*.md` are in English or Chinese.

---

## Q0. Repository facts

- The port commit is [6cede32](https://github.com/IAFEnvoy/IceAndFire-CE/commit/6cede32) ("to 26.1.2", 2026-08-21). It changed 1499 files. `[v]` (git show --stat). It switched Gradle to Java 25 toolchain, ModDevGradle 2.0.144, dropped Parchment (no mapping block), moved the data run to `clientData()`, and disabled the Ponder, EMI, ProjectE and Ars Nouveau compat sources in the build. `[v]` (git diff of build.gradle and gradle.properties in that commit; today's exclusions are [build.gradle L35-L41](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L35-L41)).
- The range from the port to 820ce75 holds 57 commits, the port included. Authors: 47 by the maintainer (IAFEnvoy), 9 by one outside contributor (all nine carry a "Co-authored-by: Cursor" trailer), 1 by a second contributor (the siren shader). `[v]` (git log).
- The 26.1.2 branch is separate from `1.21.1` and `1.20.1`. The audit says a fix on 1.21.1 does not mean `master` has it. `[doc]` [audit L11](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L11).

---

## Q1. Fault catalogue

Commit hashes link to the IAFC base. "Symptom" is what a player or the log saw, as the commit or doc states it. Where only the doc states it, the row says `[doc]`.

### 1.1 GUI: blit pipeline, text colour alpha, screen background

| Symptom | Root cause (26.x change) | Fix | Commit |
|---|---|---|---|
| Bestiary book: parchment drawn stretched into the top-left corner; page images wrong. `[v]` | The old `blit(texture, ...)` call form no longer meant what it meant before. The commit calls it "the wrong blit overload". The new form takes a render pipeline (`GUI_TEXTURED`) as first argument. | Every blit gets the `GUI_TEXTURED` pipeline. The screen passes its image size to the `AbstractContainerScreen` constructor and uses `leftPos`/`topPos`. The background moves into an `extractBackground` override. The old hand-called background draw is removed. | [77c279d](https://github.com/IAFEnvoy/IceAndFire-CE/commit/77c279d) |
| Bestiary page text and page numbers not drawn at all. `[v]` | `GuiGraphicsExtractor.text` skips a colour whose alpha byte is 0. The mod passed `0x303030`-style RGB ints (alpha 0). | All text colours get alpha `0xFF`. | [1be0b9e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/1be0b9e) |
| Lectern, Podium, Dragon Forge screens: text and background wrong. `[v]` | Same two causes. Labels used decimal RGB ints. Screens skipped `super.extractBackground`. | Labels use `0xFF404040` and similar. The lectern greys its labels when the book or the 3 manuscripts are missing. Screens call `super.extractBackground`. | [350a82d](https://github.com/IAFEnvoy/IceAndFire-CE/commit/350a82d) |

### 1.2 Render state, deferred custom geometry, render timing

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Dragonsteel chain lightning bolts never appear. `[v]` | The bolt drew into the shared buffer source in the `AfterOpaqueFeatures` level stage. In 26.1 the solid-feature flush has already run by then. | Bolts are submitted through `SubmitCustomGeometryEvent` to the submit-node collector, before the flush. | [1c228f1](https://github.com/IAFEnvoy/IceAndFire-CE/commit/1c228f1) |
| Cockatrice petrification beam gone. `[v]` | The beam drew into a `MultiBufferSource` inside the renderer. 26.1 renderers must queue geometry in `submit`. | Beam queues one custom-geometry node with the beam's render type. | [6139c39](https://github.com/IAFEnvoy/IceAndFire-CE/commit/6139c39) |
| NPE in the lightning renderer; crash when a player turns into a stone statue. `[v]` | (a) The renderer read `Minecraft.getInstance()` in a field initialiser; it is null at early load. (b) A `null` owner key went into a map that rejects null. (c) `HumanoidModel.setupAnim` needs a `HumanoidRenderState`; the statue renderer passed its own state class. | Resolve the client at render time, with null checks. Use the renderer itself as the key when the owner is null. Build a humanoid state for humanoid statue models. | [ab1343f](https://github.com/IAFEnvoy/IceAndFire-CE/commit/ab1343f); merged via [dcc9ca1](https://github.com/IAFEnvoy/IceAndFire-CE/commit/dcc9ca1) and [a562d61](https://github.com/IAFEnvoy/IceAndFire-CE/commit/a562d61) |
| Cockatrice faces one way, no hurt flash, legacy mobs do not turn their heads. `[v]` | The legacy renderer bridge extends the base `EntityRenderer`. The base class fills no body rotation, head rotation, pitch, walk animation or red-overlay fields. `LivingEntityRenderer` fills them. | The bridge copies the fields itself in its extract step and passes them to the model and to the overlay. | [4edafd7](https://github.com/IAFEnvoy/IceAndFire-CE/commit/4edafd7), [acffdc0](https://github.com/IAFEnvoy/IceAndFire-CE/commit/acffdc0), [3f301da](https://github.com/IAFEnvoy/IceAndFire-CE/commit/3f301da), [417caba](https://github.com/IAFEnvoy/IceAndFire-CE/commit/417caba) |
| Placed dragon egg drawn one block below the ground. `[v]` | Models authored around y=24 need the model-origin shift that `LivingEntityRenderer` applies. The bridge did not apply it. | One translate of -1.501 before the model draws. | [0aed20b](https://github.com/IAFEnvoy/IceAndFire-CE/commit/0aed20b) |
| Troll stone statue shows a wrong head. `[v]` | A shared model kept the pose of the previous user. | Reset to the default pose before use. | [9d7a1a5](https://github.com/IAFEnvoy/IceAndFire-CE/commit/9d7a1a5) |
| Sea serpent skull block crashes on render. `[v]` | A library caches Tabula models in a map filled by a client resource reload. Renderers are built before that reload runs. The skull renderer read the map in its constructor and got null. | Look the model up on first render, with a null guard. | [2878f98](https://github.com/IAFEnvoy/IceAndFire-CE/commit/2878f98) |
| Dread spawner shows no spinning mob; spawn data missing on the client. `[v]` | The renderer was an empty stub. The block entity's `getUpdateTag` returns an empty tag by default. A spawn event was sent for the wrong block id and the server dropped it. | Implement the extract and submit steps. Send the custom save data in the update tag. Fire the event for the right block. | [bf1b4f0](https://github.com/IAFEnvoy/IceAndFire-CE/commit/bf1b4f0) |
| Podium: normal item in the slot not drawn. Armour on four slots mixes parts. Two hydras, two eggs, two gauntlets read each other's pose. Invisible creatures still drawn in full. Dragon armour, banner and rider layers missing when the model already exists at renderer construction. `[doc]` | Audit findings V01 to V04 and V07. A deferred draw callback read a shared mutable model after later submits changed it. The bridge skipped the invisibility branch of `LivingEntityRenderer`. A "model ready" flag skipped the layer set-up. | Capture a full pose and the visibility flags at submit time (child parts too, by object identity). Choose the body render type by visibility. Run layer set-up once, later, whatever the model state at construction. | [8a602dd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8a602dd); text in [fixes doc L70-L77](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/fixes-26.1.2-2026-11-05.md#L70-L77) |

### 1.3 Post effect and shaders

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Client crash when the siren charm effect starts. `[v]` | The post-effect file used the pre-26.1 layout (`shaders/post/*.json`: a `targets` array, passes with `name`, `intarget`, `outtarget`, flat `uniforms`). | New file `assets/<ns>/post_effect/siren.json`: `targets` is an object. Each pass names a vertex shader (`core/screenquad`), a fragment shader (`post/color_convolve`, `post/blit`), `inputs` (sampler name and target) and an `output`. Uniforms sit in a named config block (`ColorConfig`, `BlitConfig`) with typed entries. The code asks for the effect by id (`iceandfire:siren`), not by file path. The old `Saturation` uniform is not in the new file. | [80cf174](https://github.com/IAFEnvoy/IceAndFire-CE/commit/80cf174) |

### 1.4 Recipes on the client, JEI

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Dragon Forge tabs missing in JEI; a client crash in the forge block entity. `[v]` | In 26.1 the client recipe container does not hold a mod's own recipe type. JEI registered empty categories. The block entity cast the client's recipe access to a server `RecipeManager`. | First stop-gap: read the integrated server's recipes and cache them. Final: on `OnDatapackSyncEvent` the server calls `sendRecipes(type)`. The client caches the list from `RecipesReceivedEvent` and clears it on logout. The block entity uses the server manager on a server level and the cache on a client level. | [cf5bb33](https://github.com/IAFEnvoy/IceAndFire-CE/commit/cf5bb33), [b332c67](https://github.com/IAFEnvoy/IceAndFire-CE/commit/b332c67), [ff5c2c1](https://github.com/IAFEnvoy/IceAndFire-CE/commit/ff5c2c1) |
| JEI recipe types used the wrong namespace, and an accessor mixin on `RecipeManager` was in use. `[v]` | 26.1.2 has `recipeMap().byType(...)` as a public path. | Delete the mixin. Use the mod id as the recipe-type namespace. | [780bd2e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/780bd2e) |

### 1.5 Items, spawn eggs, armour and equipment

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Spawn eggs have no icon. `[v]` | Each egg model had the parent `item/template_spawn_egg` in the vanilla namespace. That template is gone in 26.1. | First: a local two-layer template model plus a `tints` list of two constant colours in each item definition. Final (2026-11-30): one untinted 16x16 sprite per species, because vanilla 26.1.2 uses one sprite per egg. See Q5. | [780bd2e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/780bd2e), [820ce75](https://github.com/IAFEnvoy/IceAndFire-CE/commit/820ce75) |
| Worn armour not drawn. `[v]` | 26.1 reads worn armour from `assets/<ns>/equipment/<id>.json`, with a `humanoid` and a `humanoid_leggings` layer list and textures under `textures/entity/equipment/humanoid[_leggings]/`. The mod had none. | About 30 equipment files plus moved textures. The custom armour renderer registration moves to `RegisterClientExtensionsEvent` at highest priority, because the library snapshots its registry during that event. | [780bd2e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/780bd2e) |
| Crash drawing armour; every slot draws the whole armour mesh. `[v]` | `HumanoidModel` no longer has a root `hat` part (it is under `head`). Custom meshes describe the full body. | Bake one model per slot. Keep only that slot's parts (the vanilla "retain parts and children" call). Add an empty `hat` child under `head` when it is missing. The renderer picks the model from the item's `Equippable` slot. | [749c2ae](https://github.com/IAFEnvoy/IceAndFire-CE/commit/749c2ae) |
| Armour plates (visor, sleeves, robe) sink into the armour shell (#273). `[v]` | The per-slot inflation (0.38 inner, 0.45 outer) grows the base shell. Attached plates kept their size. | Pass the same deformation to the attached plates. Horns and fins keep their size. A model-bounds test checks it. | [d1acef8](https://github.com/IAFEnvoy/IceAndFire-CE/commit/d1acef8) |
| Ghost chest item icon wrong. `[v]` | A block-entity-style item needs the `special` item model type with a chest texture. | Item definition uses `minecraft:special` with a chest model. | [780bd2e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/780bd2e) |
| Dragon riders vanish with Sodium or Embeddium. `[v]` | Sodium skips the nested extract and submit that the rider layer uses. The player-render cancel then hid the rider for good. | Detect Sodium and Embeddium. Skip the custom rider path and the cancel. | [780bd2e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/780bd2e) |

### 1.6 Entity data, NBT, block entity sync, null and client state

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Client disconnect "Network Protocol Error" when an ice egg syncs (#285). `[v]` | The block entity loaded its colour with a lookup that throws on an unknown id. Command-placed eggs wrote a byte 0 instead of a name. | Save no colour key when none. On load, a bad or missing colour gives "no colour", with no throw and no default. Owner is cleared when absent. | [7ae3fcc](https://github.com/IAFEnvoy/IceAndFire-CE/commit/7ae3fcc) |
| Four block entities (ice egg, pixie house, podium, lectern) show nothing on first chunk load. `[doc]` | The port dropped each `getUpdateTag` override when moving to `ValueInput`/`ValueOutput`. The default tag is empty. | Restore `getUpdateTag` on all four. A GameTest fills each, serialises the tag, loads it into a new block entity, and compares. | [8a602dd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8a602dd) |
| Client crash when a dragon shakes a player (#292). `[v]` | `positionRider` runs on both sides. It cast the level to `ServerLevel` and called `hurtServer`. | Guard with an `instanceof ServerLevel` check. The client only moves the rider. | [8c62ad5](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8c62ad5) |
| Baby dragon on a shoulder cannot be dismounted. `[v]` | The entity's `rideTick` called its own `tick()` and not `super.rideTick()`. Only the super call fires NeoForge's passenger tick events. The control packet was accepted only from a rider, not from the carrier. | Call super. Accept the packet in both directions. | [d3e1ce4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/d3e1ce4) |
| Hippogryph and hippocampus armour takes no effect on damage. `[v]` | The entity overrode vanilla `getArmorValue()` to return a tier index 0 to 4. The vanilla damage formula read that value. | Rename the method to `getArmorTier`. | [1e255e4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/1e255e4) |
| Dragon corpses cannot be harvested by right-click; forge breath missed at far coordinates. `[doc]` | An interim fix changed the corpse `isAlive` and part-pick rules. The first corpse test called the internal mob method, which skips vanilla's dead-mob guard, so it passed while real right-click failed. Separately, a forge target used `block + 0.5F`, a float add; above about 8.4 million blocks the half block is lost. | Restore the original corpse rules and add an explicit "model dead" check to forge selection. Client tests now use the real crosshair and use key (72 cases). The target uses `0.5D`; a test runs the breath at the origin and at 8,388,608 and 29 million. | [15588a8](https://github.com/IAFEnvoy/IceAndFire-CE/commit/15588a8), [6f83407](https://github.com/IAFEnvoy/IceAndFire-CE/commit/6f83407); [doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/dragonforge-coordinate-precision.md) |
| Hydra Heart gives no regeneration in a Curios slot (#298). `[doc]` | The port replaced a slot-index check with "the stack is in the hotbar". The Curios wrapper still called the inventory tick. | Both paths call one regeneration method. | [31b68ab](https://github.com/IAFEnvoy/IceAndFire-CE/commit/31b68ab); [doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-298.md) |
| Death worm cannot be steered (#300). `[doc]` | The riding goal drove a server AI move. The rider's client simulates a player-controlled vehicle, so the goal gave no input there. | Run the target-based riding logic in the ridden-movement callback on the authoritative client. | [f8490cd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/f8490cd); [doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-300-26.1.2.md) |
| Gorgon blind check never matches. `[v]` | The entity-type tag lookup changed API form. | Use the entity's own `is(tag)`. | [ec97830](https://github.com/IAFEnvoy/IceAndFire-CE/commit/ec97830) |

### 1.7 Worldgen, tags, spawns, balance

| Symptom | Root cause | Fix | Commit |
|---|---|---|---|
| Fire and ice dragons find no biomes on other mods' biomes. `[v]` | Fire and ice biome tags named `#c:climate_hot` and `#c:climate_cold`. NeoForge never defines them, so they were empty. | Use `#c:is_hot`, `#c:is_cold`, `#c:is_snowy` and the other `c:is_*` category tags, all optional. Caves and roosts get separate tags. | [49c0a60](https://github.com/IAFEnvoy/IceAndFire-CE/commit/49c0a60) |
| Lightning lily and roost boulders float or sink. `[v]` | The tag `iceandfire:grasses` holds grass plants, not grass blocks. | Use the grass block and the vanilla dirt tag. | [e8e92f4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/e8e92f4), [a9ddaf5](https://github.com/IAFEnvoy/IceAndFire-CE/commit/a9ddaf5) |
| Dread mobs spawn in the air. `[v]` | Spawn placement was "no restrictions" with an always-true predicate. | `ON_GROUND`, heightmap without leaves, and the stock mob spawn rule, for six mobs. | [a584eda](https://github.com/IAFEnvoy/IceAndFire-CE/commit/a584eda) |
| Dragonbone tools cannot mine obsidian; weak weapons. `[v]` | The "incorrect for tool" tag per tier was one or two levels low. | Diamond level for dragonbone. Iron level for five weapons. | [9f22255](https://github.com/IAFEnvoy/IceAndFire-CE/commit/9f22255) |
| Chained lightning does 1 damage. `[v]` | The chain seed used the fallback branch of the old damage expression. | Read the weapon's attack-damage modifier. | [f940423](https://github.com/IAFEnvoy/IceAndFire-CE/commit/f940423) |
| Dragon forge never converts gravel and cobblestone from other mods (#302). `[doc]` | Material came from the block's translation name. | Use `c:gravels`, `c:cobblestones`. Add sand conversion. | [6f83407](https://github.com/IAFEnvoy/IceAndFire-CE/commit/6f83407); [doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-302-gravel-tags.md) |
| Siren day and night wrong. `[doc]` | The code compared raw clock ticks against the 0.25 and 0.75 sun-angle thresholds. 26.x timeline values are 1000 day, 6000 noon, 13000 night, 18000 midnight. | Use the `MONSTERS_BURN` environment attribute and the dimension's default clock. A GameTest sets the clock to 1000, 6000, 13000 and 18000. | [8a602dd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8a602dd) |

### 1.8 Other fixes after the port (game logic, not 26.x API)

Found by the audit and fixed in [8a602dd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8a602dd) `[doc]`: the AI search throttle that could starve in one scheduler phase (see 2.18), the forge state switch, stale forge input-to-core link, the forge progress and output merge, the crystal recall chain, the lectern button range and menu validity, the mount packet that trusted client coordinates, cross-dimension broadcast of block entity updates, the hit-box part re-registration on scale change, the worm volume path check, the flock cleanup, the scepter durability on a shared item object, the chain lightning duplicate queue, the ghost sword hand, the Bestiary parse on every frame, and the stone statue cache that shared one NBT per type. Commits [d57af1c](https://github.com/IAFEnvoy/IceAndFire-CE/commit/d57af1c) (multipart body part, blood bottle drop, summoner hit), [26189e6](https://github.com/IAFEnvoy/IceAndFire-CE/commit/26189e6) (hippogryph flight, forge chain test inverted, flock leader snapshot), [15a31e4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/15a31e4) (flight rework merge) and [b95e0be](https://github.com/IAFEnvoy/IceAndFire-CE/commit/b95e0be) (boats) are feature or logic work.

---

## Q2. Does Nublar have the same fault classes?

Method: `graphify query` for the area, then exact-name greps on `common/src/main`, `fabric/src`, `neoforge/src` and `nublar-gui/src/main`. 26.2 behaviour is taken from Nublar's own code comments where they say it. I have no IaF evidence for 26.2 itself. `[inf]` that the classes below behave the same on 26.2 as on 26.1.2 where Nublar's comments say so.

| # | Fault class | Answer | Evidence |
|---|---|---|---|
| 2.1 | GUI blit pipeline, screen size, background | Not exposed. Every `blit` and `blitSprite` call found by grep passes `RenderPipelines.GUI_TEXTURED` first. All five container screens pass their size to the super constructor. Backgrounds are drawn in `extractBackground` after `super.extractBackground`. | `[nv]` `RenderUtils.java:165`; `EggPrinterScreen.java:19,29-38`; `GeneratorScreen.java:16,27-31`; `IncubatorScreen.java:32,46-50`; `ProcessorScreen.java:24,39-50`; `SequencerScreen.java:107,623-745`; widgets in `nublar-gui/.../widget/` (`ColorWheelWidget.java:55`, `ProgressWidget.java:51-69`, `FluidRenderWidget.java:37-40`, `NGLSlider.java:183-188`). |
| 2.2 | Text colour with alpha 0 | Not exposed. All literal text colours are `0xFF......` or `-1`. The two editable widgets carry a comment that 26.2 skips alpha-0 text and the setters are documented as ARGB. The selection widget builds its colour as RGB plus an alpha shifted in. The one alpha-0 literal is a `NativeImage` pixel for the empty corner of the colour wheel, which is meant to be clear. | `[nv]` `nublar-gui/.../EditBox.java:36,490-497`; `FilteredSelectionWidget.java:94-95,139,157,160,893`; `GeneratorScreen.java:38`; `SequencerScreen.java:688-784`; `ColorWheelWidget.java:130`. |
| 2.3 | Render-state extraction, deferred geometry reading mutable state | Not exposed in the two custom-geometry users. The wire renderer copies the wire data into the render state in its extract step and the draw callback reads that array. The crown callback reads only constants. GeckoLib 5 bone edits go through per-pass snapshots, which the code comment says are new for every pass. Could not tell for `DinoColourLayer` (comment only read). | `[nv]` `ElectricWireRenderer.java:54-58,86-100`; `DinosaurRenderer.java:178-221`; `DinoColourLayer.java:27`. |
| 2.4 | Custom geometry timing (lightning-style level-stage draw) | Not exposed. The only `submitCustomGeometry` calls are in the renderers' submit step. There is no `RenderLevelStageEvent`, `SubmitCustomGeometryEvent` or level-render hook in the source. | `[nv]` grep over `common/src/main`, `fabric/src`, `neoforge/src`: hits only `DinosaurRenderer.java:216` and `ElectricWireRenderer.java:94`. |
| 2.5 | Client state read at construction or load | Mostly not exposed. No static field holds `Minecraft.getInstance()`. One field initialiser reads the level's random source: `GeneButton.java:25`. It is built inside an open screen, so the level exists. Could not tell for every screen path. | `[nv]` `GeneButton.java:25`. |
| 2.6 | Own post effect or core shader | Not exposed in live code. There is no `post_effect` folder and no `setPostEffect` or pipeline code. A dead old-format core shader (`incubator_bed.json`, `.vsh`, `.fsh`) is still in the assets. No Java names it. It cannot compile on 26.2. BH.1 already removes it (D364). | `[nv]` `common/src/main/resources/assets/projectnublar/shaders/core/incubator_bed.*`; `IncubatorScreen.java:25`; `docs/plan/engineering-backlog.md` BH.1 "Cleanup". |
| 2.7 | Recipe types the client or a recipe viewer needs | Handled. A `ClientRecipeStore` is filled from `RecipesReceivedEvent` (NeoForge) and `ClientRecipeSynchronizedEvent` (Fabric). The server sends each type in `RecipeInit.SYNCED_TYPES` with `sendRecipes` (NeoForge). Fabric syncs by serializer. Today only vanilla crafting and the one custom serializer are listed. The list says each machine package must add its type. Open: no test checks that a new machine recipe type arrives on both loaders. | `[nv]` `ClientRecipeStore.java`; `RecipeInit.java:23-28`; `NeoForgeGameEvents.java:46-48`; `NeoForgeClientGameEvents.java:39-52`; `ProjectNublarFabric.java:73`; `ProjectNublarClientFabric.java:63,105-108`. No JEI, EMI or REI code exists in the repo. |
| 2.8 | Spawn eggs | Not exposed. The mod has no spawn egg. A GameTest comment says so. The risk table in the plan names spawn eggs once. If one is added, 1.5 shows the 26.1.2 item shape (one definition, one model, one sprite). | `[nv]` `HerdGameTests.java:1318`; `engineering-backlog.md` line 130. |
| 2.9 | Armour and equipment layers | Not exposed. No armour item, no `Equippable` use, no `equipment/` assets in main or generated resources. The fence "shocks through armour" text is a damage-type rule only. | `[nv]` grep for `Equippable`, `ArmorItem`, `ArmorMaterial`: no hits in `common/src/main`; `ls assets/projectnublar` shows `geckolib`, `models`, `shaders`, `sounds`, `textures`; generated has `blockstates`, `items`, `lang`, `models`. |
| 2.10 | Block entity first-sync tag lost in port | Not exposed by design. Every mod block entity extends `SyncingBlockEntity` or `SyncingContainerBlockEntity`, and both override `getUpdateTag` and `getUpdatePacket`. Open: no test serialises the tag into a fresh block entity (IaF's test). | `[nv]` `SyncingBlockEntity.java:47-56`; `SyncingContainerBlockEntity.java:59-72`; class list: `BlockEntityElectricFenceBase`, `DinosaurFeederBlockEntity`, `EggPrinterBlockEntity`, `GeneratorBlockEntity`, `IncubatorBlockEntity`, `ProcessorBlockEntity`, `SequencerBlockEntity`. |
| 2.11 | Server packets trust the client; broadcast to all; stale menus | Packets: not exposed. The three serverbound handlers check that the open menu matches the position, that a block entity exists there, and that every value is in range. Clientbound sends go to one player. **Stale menus: exposed.** `stillValid` returns `true` in five menus and five block entities, so a menu never closes when the player walks away or the block is broken. This is IaF finding N04. | `[nv]` `UpdateEditInfoPacket.java:54-66`; `UpdateIncubatorSlotPacket.java:58-70`; `NeoForgeNetwork.java:29`; `FabricNetwork.java:29`. Exposed: `EggPrinterMenu.java:107`, `GeneratorMenu.java:104`, `IncubatorMenu.java:115`, `ProcessorMenu.java:156`, `SequencerMenu.java:274`; block entities `DinosaurFeederBlockEntity.java:295`, `EggPrinterBlockEntity.java:321`, `GeneratorBlockEntity.java:161`, `IncubatorBlockEntity.java:355`, `SequencerBlockEntity.java:563`. `ProcessorBlockEntity.java:413` uses the vanilla check, but its menu does not. |
| 2.12 | Level cast that fails on the client | Not exposed. Every `(ServerLevel)` cast sits behind an `isClientSide` guard or in server-only brain code. Dinosaurs are not ridden, so the `positionRider` crash path does not exist. | `[nv]` `DebugStick.java:68-77`; `IncubatedEggItem.java:31-40`; `DeathMessageHandler.java:13-15`; behaviours `ChallengeGroupLeader.java:73`, `FollowFormation.java:165`, `JoinGroup.java:64`, `LeaderJourney.java:73`, `HerdMoveControl.java:687`. |
| 2.13 | Registry lookup that throws while loading NBT | Not exposed. The two `getOrThrow` calls decode an empty tag to build defaults. Codec tests cover missing keys, null base and redirected ids. | `[nv]` `DinoData.java:227`, `DNAData.java:277`; tests `DinoDataCodecTest.java:80,157,166,246`, `SaveVersionTest.java:31`. |
| 2.14 | Vanilla method overridden with new meaning (`getArmorValue`, `isAlive`, `rideTick`) | Not exposed. No such override found. | `[nv]` grep over `common/src/main`: no hits. |
| 2.15 | Float add on block coordinates | **Exposed (small).** Two wire-geometry lines add a float `0.5F` to a block int. Above about 8.4 million blocks the half block is lost, and wire length and slope are off. It is drawing only. | `[nv]` `Connection.java:500,542`. |
| 2.16 | Raw clock ticks used as a daylight rule | Not exposed in effect. Sleep windows are design windows (`SleepWindow` 4000 to 12000) on `getOverworldClockTime`, not a sun test. `Dinosaur.isNight` and `isDay` use 12000 as the edge and no other caller was found. | `[nv]` `SleepWindow.java:17-21`; `SpeciesData.java:201-202`; `HerdNeeds.java:77`; `Dinosaur.java:1407-1413`. |
| 2.17 | Spawn placement that allows air spawns | Not exposed. No spawn placement or natural spawn code exists. | `[nv]` grep for `SpawnPlacements`, `RegisterSpawnPlacementsEvent`: no hits. |
| 2.18 | AI throttle that misses an alternate-tick phase | Not exposed. No vanilla goals. The two `tickCount %` gates run in `customServerAiStep` and in the one-shot server tick, which run each tick. BH.1's rule is game time plus entity id, modulo the interval. `[inf]` that this hits every phase only if the brain runs each tick; SmartBrainLib's cadence was not read. | `[nv]` `Dinosaur.java:980-994`; `DinoOneShots.java:70`; BH.1 "Slow-work intervals". |
| 2.19 | Worldgen and tags that stay empty | Not exposed. The biome modifiers use `#minecraft:is_overworld`. No `c:` tag is used in data. | `[nv]` `common/src/generated/resources/data/projectnublar/neoforge/biome_modifier/*_cretaceous_fossils.json`. |
| 2.20 | Model or texture references that do not resolve | **Exposed.** I ran a reference scan over `items`, `blockstates` and `models` (505 JSON files, 540 model refs, 208 texture refs, all in the `projectnublar` namespace). Three texture refs do not resolve. Two are real: the item models for the sauropod neck, quality common and pristine, point at `.../fossilized/sauropod_neck` and `.../fresh/sauropod_neck`, but the files are named `sauroped_neck.png`. They are used by the `fossil` item definition. The third is the default texture of the parent `fossil_base` block model, and `[inf]` its children override it. | `[nv]` `common/src/generated/resources/assets/projectnublar/models/item/fossil/sauropod_neck_common.json`, `..._pristine.json`; `common/src/main/resources/assets/projectnublar/textures/block/fossil_overlay/common/sauropod/{fossilized,fresh}/sauroped_neck.png`; `models/block/fossil_base.json:5`; the item definition `items/fossil.json` lines 218 and 225. The scan script is only in my scratch folder. |
| 2.21 | Built-in resource pack format | Could not tell. `pack.mcmeta` has `min_format` 88 and `max_format` 107. I did not check them against 26.2. | `[nv]` `common/src/main/resources/pack.mcmeta`. |
| 2.22 | Mods that change nested render paths (Sodium) | Could not tell. Nublar has no rider or nested extract. BH.1 already has a Sodium row in its mod matrix. | BH.1 "Tests and CI". |
| 2.23 | Test code in the release jar | **Differs from IaF.** Nublar registers its GameTest functions in main code and ships the generated `test_instance` and `test_environment` JSON and six structure NBTs with the mod. `GameTestInit` says this is on purpose, so that a server can load the instance files. | `[nv]` `GameTestInit.java:12-20`; `common/src/generated/resources/data/projectnublar/test_instance` (28 files), `test_environment`; `common/src/main/resources/data/projectnublar/structure/herd_*.nbt`. |

---

## Q3. Audit method

### 3.1 Organisation

1. The audit ran on `master` at c67d907 and was a read-only pass: "only audit and write the report, no production fix". `[doc]` [audit L3](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L3).
2. It re-checked a 33-item report written earlier against the 1.21.1 branch. Each old item got a status for 26.1.2: 28 still present, 3 partly solved, 2 solved. It added 8 new findings tied to the new version. 39 items stayed open. `[doc]` [audit L7](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L7), matrix [L53-L89](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L53-L89).
3. Scope: all 612 Java files (61,288 lines) went through a risk scan. 606 compile; 6 compat files are excluded by the build. 2577 JSON files were checked for syntax and duplicate keys. 92 Java files got a targeted manual method and call-chain review. The doc says that "scanned" does not mean "every line verified". `[doc]` [audit L13-L31](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L13-L31); counts of the 92 and 520 re-computed from the CSV `[v]`.
4. Tools run: Gradle build (1m24s, the `test` task was `NO-SOURCE`), SpotBugs 4.9.8 on the bytecode (727 classes, 587 raw alerts, all hand-screened, none counted as a bug without a reason), an isolated GameTest server start, an isolated data run (0 files), a model and texture reference check (863 and 624 refs), and small deterministic control-flow models (AI phase, BFS queue, deferred pose, clock). `[doc]` [audit L33-L51](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L33-L51); [model results](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2/model-check-results.json).
5. Target API evidence: 13 key 26.1.2.97 source files were diffed against the local reference unpack. 8 match exactly. 5 differ only by this project's access transformer. `api-evidence.md` pastes the decisive source lines (Mob AI alternation, `Goal.canContinueToUse`, `CustomFeatureRenderer`, `LivingEntityRenderer`, `BlockEntity.getUpdateTag`, `LevelChunk`, `ServerLevel` part maps, `ServerGamePacketListenerImpl`, `Timelines`, `ItemStackTemplate`, `BlockBehaviour.randomTick`). `[v]` (validation-manifest.json `api_reference_comparisons`; headings of [api-evidence.md](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2/api-evidence.md)).

### 3.2 Artefacts and fields

| File | Content | Fields |
|---|---|---|
| `coverage.csv` (612 rows) | One row per Java file. | `file`, `lines`, `compiled`, `sha256`, `review` (two values: "Risk scan + targeted method/call-chain manual review" for 92 files; "Broad risk scan; compiled files also included in bytecode analysis" for 520), five hit counts (`persistence`, `network`, `performance`, `migration`, `null_and_mutation`), `targeted_manual_review` (true or false). `[v]` |
| `findings.json` (41 items: 33 old, 8 new) | One object per finding. | `id`, `priority` (P1 3, P2 32, P3 6), `title`, `evidence`, `refs` (path and line), `trigger`, `cause`, `impact`, `reproduce`, `direction`, `status` (still present, partly solved, solved, new), `version_note`. `[v]` |
| `validation-manifest.json` | One summary of what ran. | commits, versions, scope counts, `build`, `spotbugs`, `gametest`, `datagen`, an `unverified` list, `api_reference_comparisons`, counts. `[v]` |
| `api-evidence.md` | Source quotes of the 26.1.2.97 API per finding. | heading = file / symbol. |
| `model-check-results.json`, `asset-references.json` | Outputs of the small models and the reference scan. | |

### 3.3 Evidence rules the docs state

- Each finding has an `evidence` string that says what was and was not done. 31 read "current source and target API checked; no in-game reproduction". 8 read "source and 26.1.2.97 API confirmed; screen not tested". Two cite a control-flow model and say "no entity GameTest". `[v]` (counted in findings.json).
- A finding keeps its own effects separate from claims it cannot back: "the audit does not claim a whole-server crash"; "the 1.21.1 fix does not prove master has it"; no TPS or FPS gain is claimed because nothing was measured. `[doc]` [audit L9-L11, L282](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L9-L11), [L847](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L847).
- Raw tool alerts are not findings. The doc gives three examples of alerts it rejected, and why. `[doc]` [audit L51](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L51).
- Each finding has a "how to verify" step, written so it needs no packet sent to a public server. `[doc]`
- The doc has an explicit list of things not run: client screens, multiplayer packets, per-issue GameTests, performance, JEI, optional dependency matrix, the installed jar. `[doc]` [audit L45](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L45).
- The doc does not define P1, P2 and P3. `[v]` (no definition found).
- Section 9 turns the findings into seven combined test scenes (build and isolated start, two clients with several dimensions and reconnects, forge and long recipes, AI and multipart, new-version visuals, day and night plus save lifecycle, performance with fixed seeds and p50/p95/p99 MSPT). `[doc]` [audit L859-L869](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L859-L869).

### 3.4 Does it look agent-written?

- The docs never say "AI" or name a tool in the prose. `[v]` (grep of `docs/`).
- The raw-evidence path in the report and in two JSON files is under `C:/Users/tanks/.codex/visualizations/...`. `[v]` [validation-manifest L85](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2/validation-manifest.json#L85), [audit L876](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L876).
- The fix report says "the tools available this round had no game-window interaction or screenshot ability, so the client check is in-program model tests". `[doc]` [fixes L108](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/fixes-26.1.2-2026-11-05.md#L108).
- Nine commits of the outside contributor carry a "Co-authored-by: Cursor" trailer. `[v]`
- So: the docs state a tool run with a `.codex` evidence folder and a tool limit. They do not say who or what wrote the report. I make no claim beyond that.

### 3.5 Reusable as a checklist for Nublar BH.1

1. A per-file coverage table with hash, size, "scanned" versus "reviewed by hand", and hit counts per risk class. It stops "all files checked" from standing for "all lines checked".
2. One finding record with the same twelve fields. The `trigger` and `reproduce` fields force a test idea per finding.
3. An `evidence` line per finding that names the level reached (source read, API read, model run, game run).
4. A manifest of what was not run.
5. A version-delta column: "does an older fix carry over?".
6. Raw tool output is screened and the rejected items are named with a reason.
7. Risk classes that map to this port: persistence and first sync, network trust, migration API, null client state, scheduler phase. Nublar's counterpart list is Q2 above.
8. The audit's own bias is toward server logic. Its client findings came from reading render code, and its client fixes were checked only by model tests, not by pictures. Nublar's agents run screenshots (Q4).

---

## Q4. Regression harness

### 4.1 How the tests are gated and compiled

1. The tests live in a separate source tree, `src/regression/java` with `src/regression/resources`. Nothing in `src/main` names them. `[v]`
2. `build.gradle` checks seven Gradle properties: `auditRegression`, `auditClientRegression`, `issue292Regression`, `issue285Regression`, `issue300Regression`, `corpseRegression`, `spawnEggPreview`. If any one is set, the regression tree is added to the main source set (java and resources). `[v]` [build.gradle L43-L57](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L43-L57).
3. In that mode the production `c:gravels` tag file is left out of `processResources`. The regression resources supply a tag with extra test members. `[v]` [L50-L56](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L50-L56); [test tags](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/resources/data/c/tags/block/gravels.json).
4. Each client property selects a run folder and sets a system property that the test class reads. Six client runs use `build/<name>-runtime`; the GameTest server uses `build/regression-runtime`. The namespace filter `neoforge.enabledGameTestNamespaces` is the mod id. `[v]` [build.gradle L88-L140](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L88-L140).
5. The docs say a normal `clean build` must be run last, without the properties, so the release jar has none of the test classes or the test structure. The fix report shows a jar check: no regression entries. `[doc]` [testing guide L5-L22](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/testing-26.1.2.md#L5-L22); `[v]` [validation.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/fixes-26.1.2/validation.json) (`regression_entries` is empty).
6. Commands (PowerShell, from the project root). `[doc]`
   - Server: `-PauditRegression runGameTestServer`.
   - Clients: `-PauditClientRegression runClient`, `-Pissue292Regression`, `-Pissue285Regression`, `-Pissue300Regression`, `-PcorpseRegression`, `-PspawnEggPreview`.
   - Later docs add `--offline` and `--no-configuration-cache`. A Java 21 install must be findable for the asset tasks. [issue-fixes doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-fixes-284-290-291-295.md).

### 4.2 Server GameTests

- One class, `IssueRegressionTests`, holds all bodies. A reflection helper lists every public static method that takes a `GameTestHelper`, sorted by name. The method name, turned to snake case, is the test id. `[v]` [IssueRegressionTests L35-L45](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/IssueRegressionTests.java#L35-L45).
- A `RegisterEvent` handler registers each body as a vanilla test function. A `RegisterGameTestsEvent` handler registers one environment and one function-test instance per body. Each instance uses the structure `regression_empty` (an empty NBT), 600 ticks, 2 set-up ticks and `required = true`. `[v]` [L47-L69](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/IssueRegressionTests.java#L47-L69).
- A server-tick handler parks the thread for 50 ms per tick on the GameTest server. The reason in the comment: the GameTest server skips wall-clock waits, and chunk I/O tests need real time. `[v]` [L72-L78](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/IssueRegressionTests.java#L72-L78).
- Count of required tests over time `[doc]`: 22 (8a602dd), 24, 26, 31, 33, 34 and 36 (the #302 doc). The 17 s run time is in validation.json.
- What the tests assert, by pattern `[v]` (about eight of the 35 bodies read in full):
  - Direct call of a handler with a stubbed context (the mount packet with a fake position far away; the rider moves 0 blocks).
  - Model rules in plain loops (the search cooldown over four scheduler phases; the siren daylight at four clock values by setting the server clock).
  - Block entity round trip (fill, `getUpdateTag`, load into a new block entity, compare).
  - Real mock players, real AI, real raycast (forge breath, chained lightning, hippogryph flight, crystal recall with a chunk really unloaded).
  - Large-coordinate cases (target at 8,388,608 and 29,000,000).
- There is no unit-test source set; the `test` Gradle task has no source. `[doc]` [audit L37](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/audit-26.1.2-2026-11-05.md#L37).

### 4.3 Client regressions

All six client classes use the same shape. `[v]`

1. A class has `@EventBusSubscriber` for the client, and a `ClientTickEvent.Post` handler.
2. The first line returns unless the system property for that run is set. Nothing runs in a normal game.
3. A tick counter gives a time-out of 1800 to 2400 ticks; an error is thrown on time-out.
4. The handler waits for the loading overlay to end, then calls `createWorldOpenFlows().createFreshLevel(...)` with a flat world preset. Creative or survival is set per test. A comment in the first test says 26.1 binds item components only when a world's data packs load, not at the title screen.
5. When the client has a level and a player, the test runs its checks. Server work goes through `server.submit(...)` and the handler polls a `CompletableFuture` on later ticks.
6. The result goes to a JSON file in the run folder (`passed`, `failed`, `checks` or `world`) and a log line starting `IAF ...`. Then `client.stop()` closes the game.

| Class (lines) | What it asserts |
|---|---|
| `ClientRegressionTests` ([L38-L146](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/ClientRegressionTests.java#L38-L146)) | Five deferred-geometry cases (cloak, egg, hydra head, pixie, gauntlet). Four poses each, run in forward and reverse order with a stub collector, then rendered into a counting vertex sink. Plus `ArmorModelRegression` (bounds of every baked armour part: plate clearance, horns unchanged, no other slot's parts). |
| `Issue292ClientRegression` ([L33-L92](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/Issue292ClientRegression.java#L33-L92)) | 12 cases: three dragons, two ages, local and remote player. It calls the crash path on a real `ClientLevel` and checks position, health and mount state. Before the fix it threw the same class-cast as the report. |
| `Issue285ClientRegression` ([L45-L138](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/Issue285ClientRegression.java#L45-L138)) | 10 cases. A real `/setblock`; four eggs frozen through the production path; checks the client block entity after the update packet; then removes the client copy, sends a real chunk-with-light packet, and checks again. |
| `Issue300ClientRegression` ([L71-L258](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/Issue300ClientRegression.java#L71-L258)) | 15 cases. Presses the real key mappings (forward, back, left, right, jump, sneak), sets the camera pitch, and checks heading, speed and the server's vehicle position. |
| `CorpseClientRegression` ([L41-L204](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/CorpseClientRegression.java#L41-L204)) | 72 cases (3 dragons x 4 parts x 6 actions). Aims the camera, waits for the real crosshair target, holds the use key, checks loot on the server. |
| `SpawnEggClientRegression` ([L43-L143](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/regression/java/com/iafenvoy/iceandfire/regression/SpawnEggClientRegression.java#L43-L143)) | 24 species x 9 display contexts = 216 checks. Resolves each item model and asserts the particle sprite name is the species sprite. Then opens a preview screen with the real items next to six vanilla eggs and saves a screenshot. |

Time and needs: the docs give 20 s for the five-case client run and 17 s for the server run (log summaries in validation.json). The runs need Java 25 and a findable Java 21 for the asset tasks. Later docs add `--offline`. `[doc]` The client opens a game window, so it needs a desktop session. `[inf]` The docs do not mention hiding the window or focus.

### 4.4 What CI runs

- One workflow, `build.yml`, on push and pull request: checkout with full history, JDK 21 (Temurin), Gradle setup action, `chmod +x gradlew`, `./gradlew build`. `[v]` [build.yml](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/.github/workflows/build.yml).
- CI sets none of the seven properties, so no regression test runs in CI. The `test` task has no source. `[inf]` from the workflow and the build file; the docs say the same for the audit run. The Java 25 toolchain is fetched by the `foojay-resolver-convention` plugin. `[v]` [settings.gradle](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/settings.gradle).
- There is no publish or release workflow. `[v]` (`git ls-files`: only `build.yml` under `.github`).

### 4.5 Compare with Nublar

| Topic | IaF CE | Nublar `[nv]` |
|---|---|---|
| Server GameTests | One class of 35 bodies, opt-in, not in the jar. Not in CI. | 29 registered functions in `GameTestInit` (28 test instances), generated JSON per test, optional herd tests, shipped in the jar. CI runs the Fabric server (through `check`) and the NeoForge server. `.github/workflows/build.yml`. |
| Client test | NeoForge only. Own harness on `ClientTickEvent`. Six classes. Result file plus log line. No screenshot except the egg preview. Window opens on the user's desktop. | Fabric only, Fabric API's client GameTest framework (`FabricClientGameTest`). One test: `VelociraptorClientGameTest`. It makes a world, spawns, waits, screenshots, asserts one live raptor. Runs through `tools/client-gametest/run_on_hidden_desktop.py`, a hidden Windows desktop, so no window or focus on the lead's screen. Not in CI. |
| Real input | Sets key mappings and the camera, waits for a real crosshair hit. | Uses commands and the framework's world and wait helpers. No key or crosshair test. |
| Packet and chunk test | Sends a real chunk packet to the client and re-checks block entities. | None. |
| Item and screen checks | Resolves all egg models in all display contexts. Opens a preview screen. | None. Six species, five machine screens, 150 item definitions in the generated assets have no client check. |
| Jar content | Strips tests, then checks the jar. | Ships tests. |
| Unit tests | None. | About 60 JUnit classes in `common/src/test` (codecs, herd maths, packet validation, texture files). |

Concrete ideas Nublar lacks. Each one was checked against the Nublar tree.

1. **Resolve every item model in every display context** on a client, and fail on an empty state or a missing sprite (IaF `SpawnEggClientRegression`). Nublar has no such test, and its reference scan finds two broken item icons (2.20).
2. **Block entity first-sync test**: for each block entity type, fill it, take `getUpdateTag`, load it into a fresh block entity, compare. Add a client-side variant that removes the client copy and sends a chunk packet. Nublar has the base classes and no test.
3. **Screen smoke test** on the Fabric client framework: open each of the five machine screens with items inside and take a screenshot. The IaF text and blit faults show up as blank or stretched screens, which a screenshot shows and a unit test cannot.
4. **Menu validity test**: remove the block or move the player, and assert the menu closes (fixes 2.11).
5. **Species smoke test**: spawn each of the six species on the client framework and screenshot. Only the velociraptor has one.
6. **Recipe sync test**: on a client, after join, assert `ClientRecipeStore` holds each type of `SYNCED_TYPES` on both loaders. The Fabric list works by serializer and the NeoForge list by type, so one can be forgotten.
7. **Reference scan as a JUnit test** next to `TextureFilesTest`: every `items`, `blockstates` and `models` reference to a `projectnublar` model or texture must resolve (BH.1 only plans a JSON parse test).
8. **Jar content check**: list the jar and fail if it holds test classes, if that is the decision (see 2.23).
9. **Large-coordinate cases** in GameTests (IaF's forge test at 8,388,608 and 29 million). Nublar uses float geometry in `Connection` (2.15).
10. **Clock pacing for tests that need real time**: IaF parks the test server 50 ms per tick for chunk I/O tests. Nublar's optional herd tests run 600 to 4000 ticks; this is not needed unless a test depends on wall time. `[inf]`

---

## Q5. Spawn egg sprite generator

`scripts/generate_spawn_eggs.py` (396 lines) and [docs/26.1.2-spawn-eggs.md](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/26.1.2-spawn-eggs.md). `[v]` for the script, `[doc]` for the claims in the doc.

What the script does, in steps:

1. It needs Python and Pillow only. No Minecraft jar and no network.
2. An `Egg` class makes a 16 by 16 transparent image. It draws one fixed egg silhouette: narrow top, wide round bottom, 15 rows, each row a left and right x edge. Each pixel gets one of six shades from a palette string of six hex colours (dark outline, then five steps of light). The rule per row and column places the dark right edge and the bottom row, a lit left edge, and a light-to-dark gradient. A short list of fixed highlight pixels is added.
3. Helper methods add shapes: single pixels, rectangles, polygons, one-pixel lines, a pair of horns, a pair of eyes, a pair of wings.
4. A `sprites()` function builds the 24 species. Each uses its own palette (taken from the old egg colours) and its own feature set: dragons get horns and an element mark (fire scales, ice crystals, lightning bolt), birds get beak and feather marks, aquatic ones get fins, dread creatures get bone, fur or spider marks.
5. `write_assets` first asserts that the set of sprite names equals the set of `items/spawn_egg_*.json` files in the mod, so a missing or extra egg stops the run. Then, per species, it saves the PNG (optimised) and writes two JSON files: an item model with the vanilla `item/generated` parent and one `layer0` texture, and an item definition of type `minecraft:model` that points at it. No tint list.
6. `preview` (flag `--preview <file>`) makes a contact sheet: each sprite at 6 times scale and at native size on a dark background, with a label. It uses a Windows font when found.
7. The doc says no vanilla texture or entity UV map was copied. `[doc]`
8. The doc's check: a development client resolves all 216 item and display-context pairs without a missing sprite, the 24 sprites differ pixel by pixel, are 16 by 16 and have binary transparency; the GUI render was looked at. That check is `SpawnEggClientRegression` (Q4.3). `[doc]`

Note for Nublar: only the method is recorded. Agents there may make only small effect and GUI art.

---

## Q6. Build and CI facts

- Gradle plugin: `net.neoforged.moddev` 2.0.144, plus `java-library`, `maven-publish`, `idea`. `[v]` [build.gradle L1-L6](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L1-L6).
- Gradle 9.2.1 (wrapper, bin distribution). `[v]` `gradle/wrapper/gradle-wrapper.properties`.
- Java toolchain 25 in build.gradle; the CI job installs JDK 21 and Gradle fetches 25 through the `org.gradle.toolchains.foojay-resolver-convention` 1.0.0 plugin. `[v]` [build.gradle L76-L77](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L76-L77), [settings.gradle](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/settings.gradle).
- `gradle.properties`: heap 4 GB, daemon, parallel, build cache and configuration cache all on. `[v]` [gradle.properties L1-L5](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/gradle.properties#L1-L5). The test docs run with `--no-configuration-cache` and `--offline`. `[doc]`
- Minecraft 26.1.2, NeoForge 26.1.2.97, mod 2.2.2, Jade, Curios 15.0.0+26.1.2 (`api`), JEI 29.29.0.77 (compile only), two library mods from CurseMaven, one jar-in-jar library. `[v]` [build.gradle L186-L198](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L186-L198).
- Mod metadata comes from `src/main/templates` through a `generateModMetadata` task with expanded properties, hooked into the IDE sync. Resources exclude `.bbmodel` files. `[v]` [L26-L33, L200-L222](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L200-L222).
- Run configs: `client`, `server`, `gameTestServer` (own `type`, own folder), `data` (`clientData()`). Namespace filter for GameTests set on all three. Logging marker `REGISTRIES`, DEBUG level. `[v]` [L88-L166](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L88-L166).
- CI: one job on `ubuntu-latest`, triggers on every push and pull request, steps as in 4.4. No artifact upload. No release job. `maven-publish` writes only to a folder `repo/` in the project. `[v]` [build.gradle L225-L236](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L225-L236).
- Publish flow: nothing in the repo. The README links the CurseForge and Modrinth pages of the original mod; releases are listed on GitHub. `[v]` (README, file list). How a release jar is uploaded is not in the repo.
- Version and changelog: `mod_version` in `gradle.properties`; one English changelog file `docs/changelog-bugfix.md` limited to the current release (commit [38af771](https://github.com/IAFEnvoy/IceAndFire-CE/commit/38af771)). `[v]`

Nublar CI, for comparison `[nv]`: one job, JDK 25, `./gradlew build :neoforge:runGameTestServer`, cache saved only on pushes to the integration branch, both loader jars uploaded as artifacts (`.github/workflows/build.yml`).

---

## Fit for Nublar (ranked)

1. **Machine menus never close.** In game: a player can keep using a Sequencer, Incubator, Processor, Egg Printer or Generator from any distance, and after the block is broken. Server packets still check the block entity, so the harm is limited to a stale menu. Change: make `stillValid` check the same level, that the block entity at the stored position is the same object, and a distance of about 8 blocks (vanilla container check); add a GameTest that breaks the block and moves the player. Module: the machine packages and BH.1 "Server safety". Evidence 2.11.
2. **Two sauropod neck item icons point at a texture that does not exist.** In game: the fossil item shows the purple-black missing texture for the common and pristine sauropod neck. Change: rename the two `sauroped_neck.png` files (fossilized, fresh) or the two model refs; then add the reference scan as a JUnit test (BH.1 "Tests and CI" plans only a JSON parse). Module: fossils, BH.1. Evidence 2.20.
3. **Client checks for items and screens.** In game: a blank, stretched or unreadable screen, or a purple item icon, is found before the lead plays. Change: on the Fabric client framework add (a) one test that resolves every mod item in every display context, (b) one screen smoke test per machine screen with items inside and a screenshot, (c) a species smoke test for the other five species. This matches the plan's rule that agents play each gate first. Module: BH.1, each machine package. Evidence Q4.5 items 1, 3, 5.
4. **Block entity first-sync round trip test.** In game: a machine that has just come into view shows its real contents and state, also after a relog. Change: GameTest per block entity (fill, tag, fresh load, compare); one client variant that sends a chunk packet. The base classes already do the work; only the test is missing. Module: machine packages, BH.1. Evidence 2.10.
5. **Recipe sync test for each machine recipe type.** In game: a recipe viewer or machine screen shows the machine's recipes on both loaders. Change: when a machine package adds a recipe type, add it to `SYNCED_TYPES` and, on Fabric, to the serializer registration; add a client check that `ClientRecipeStore` is not empty for it. Module: each machine package. Evidence 2.7.
6. **Decide whether the release jar carries GameTests.** In game: no change for players. Change: either keep (note the reason in the plan) or move the test classes, test instances, environments and structures to an opt-in source set as IaF does, and add a jar-content check in BH.2. The risk of moving: Nublar registers functions on every server because the instance files load as data. Module: build, BH.2. Evidence 2.23, Q4.1.
7. **Use the audit method for BH.1's cleanup and profile pass.** In game: none directly; it makes the pass checkable. Change: a per-file coverage table (scanned versus hand-reviewed), one finding record with trigger, cause, impact, reproduce, direction and evidence level, and a "not run" list in the PR. Module: BH.1. Evidence Q3.5.
8. **Float add on block coordinates in the wire geometry.** In game: at about 8.4 million blocks and beyond, fence wires are slightly off. Change: use `0.5D` in two lines. Module: electric fence. Evidence 2.15.
9. **Keep alpha `0xFF` in every future text colour; keep `GUI_TEXTURED` in every blit.** In game: text and parchment that vanish or stretch. Change: none now. Optionally a source grep in a test for `.text(` with a literal under `0x1000000`. Evidence 2.1, 2.2.
10. **If a spawn egg or armour is added later**, use the 26.1.2 shapes in 1.5 (one sprite per egg; `equipment/<id>.json` with `humanoid` and `humanoid_leggings`; per-slot baked models). Not now.

---

## Not read / unknown

- The Java diff of [8a602dd](https://github.com/IAFEnvoy/IceAndFire-CE/commit/8a602dd) was read only as a file list. The fix rows for V01 to V08 and the N, F, S, A, E, C items come from the fix report, not from the code. About eight of the 35 GameTest bodies were read in full; the rest are known by name and by the docs.
- `api-evidence.md` and `coverage.csv` were read by structure and by counts, not line by line. The old 33-item report on the `1.21.1` branch was not read; only the matrix in the new audit.
- Branches `origin/1.21.1` and `origin/1.20.1` were not diffed against `master`.
- I have no source for how 26.2 differs from 26.1.2. The Nublar answers rely on Nublar's own comments for 26.2 (alpha-0 text, no recipe sync by default).
- Not checked in Nublar: the `pack.mcmeta` numbers against 26.2; `DinoColourLayer` in full; how SmartBrainLib schedules the brain (2.18); the NeoForge client (the only client test is Fabric); other screens' behaviour at small windows; Sodium and other mods (2.22); whether `Dinosaur.isNight` and `isDay` have callers outside the files grepped.
- The reference scan (2.20) is my own script, run once in the scratch folder, over `projectnublar` references only. It does not follow `select`, `range_dispatch` or custom property definitions inside item definitions, only the strings under `model` and `parent` keys, and the `textures` map of models.
- The IaF client runs' real wall time was not measured. The 17 s and 20 s figures are from the project's validation log summaries.
- Audit authorship: the docs give a tool path and a tool limit but do not say who or what wrote the audit (3.4).
