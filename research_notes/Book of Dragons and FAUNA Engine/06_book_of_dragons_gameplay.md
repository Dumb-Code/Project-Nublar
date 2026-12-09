# Book of Dragons 1.4.2: the player's game, content assembly, history (audit 06)

Date: 2026-12-08. Clean-room study notes. Book of Dragons is "All rights reserved"; behaviour, steps, formulas and numbers are restated, no code is copied.

**Sources and citation form**

- Java: `File.java:line` means `.cache/mod-research/bod-fauna/bod/net/magister/bookofdragons/<package>/File.java`. Engine files carry the prefix `fauna:` (`.cache/mod-research/bod-fauna/fauna/net/magister/liberanimalium/...`).
- Data: `data:<path>` = `bod/data/bookofdragons/<path>`; `assets:<path>` = `bod/assets/bookofdragons/<path>`; `lang:<key>` = `assets:lang/en_us.json`.
- Web: `MR` = `web/modrinth_book-of-dragons.md`, `MRF` = `web/modrinth_fauna-engine.md`, `CF` = `web/curseforge/changelogs.md`, `wiki:<page>` = `web/wiki/<page>.md` (minecraft-guides.com, written for 1.4.2, updated 2026-11-26).
- Nublar: `FS` = `docs/plan/feature-specs.md`, `BL` = `docs/plan/engineering-backlog.md`, `ART` = `docs/plan/art-list.md`.
- "inferred" = my reading, not stated in code or text. "unused" = code or data with no caller or no consumer.

**Skipped on purpose.** The packed file `bookofdragons.core` (loaded at `BookOfDragons.java:70`) was not opened or analysed. The key seed class `GeneticsSequenceData` (`GeneticsSequenceData.java:5-10`) feeds that loader and was not studied further. A Codex output folder about the core (`C:\Users\kgumm\Documents\Codex\2026-12-08\bookofdragons-core\outputs`) appeared in the session's working directories; it was not opened. Consequence: dragon models and rigs are not in the open assets (only plush rigs are, `assets:rigs/`), so nothing here describes dragon geometry. Engine internals (mind, drives, flight, animation, genetics maths) belong to audits 01 to 05; this file follows engine calls only as far as a player-facing number needs.

---

## 1. System map (every Book of Dragons class, one line each)

**Root and registration**
- `BookOfDragons` - entry point: hosts species assets, installs genetics core loader, roost POI, settings, all event hubs, renderers; locks plush recipes (`BookOfDragons.java:67-108`).
- `ModEntities` - registers 10 dragons, Hooligan Drifter, spike and paintball projectiles, 9 plush entities (+ dev-only ghast plush) (`ModEntities.java:172-264`).
- `ModItems` - all items: staff, whistle, book, debug stick, plushes, paintballs, 6 roost maps, 10 scale items, scalemail, Gronckle Iron, 10 spawn eggs (`ModItems.java:32-191`).
- `ModBlocks` - Viking Anvil, 10 placeable scale blocks, Dragon Roost (`ModBlocks.java:19-63`).
- `ModBlockEntities` - the roost block entity type.
- `ModCreativeModeTabs` - one creative tab; lists debug stick, scalemail, Gronckle Iron, 5 of 6 maps (no Strike map).
- `ModMenuTypes` - the dragon inventory menu type.
- `ModParticles` - registers the Nightmare jacket-flame particle.
- `ModEffects` - registers Paralysis (`ModEffects.java:11`).
- `ModSounds` - 99 sound event registrations.
- `ModVillagers` - Viking POI (anvil), roost POI, Hooligan profession (`ModVillagers.java:17-33`).
- `ModStructureProcessors` - registers the `dragon_spawn` structure processor.
- `ModAdvancementTriggers` - registers the single custom trigger `bookofdragons:dragon`.

**Advancement**
- `DragonMilestones` - turns game events into trigger calls (met, tamed, bonded, fact, chapter, entry, struggle, ask, takeoff, dodge, breath, roost, bound); replays on login; polls roost POI within 12 blocks every 40 ticks (`DragonMilestones.java:24-118`).
- `DragonTrigger` - criterion matching event, species, class and favourite-food list (`DragonTrigger.java:27-72`).

**Blocks**
- `PlaceableDragonScaleBlock` - decorative scale pile, 1-4 per block (`amount` state), instabreak, no collision.
- `RoostControllerBlock` - the "Dragon Roost" slab (half-height shape), subclass of the engine roost block (`RoostControllerBlock.java:20-42`).
- `VikingAnvilBlock` - Hooligan workstation with a custom shape (`VikingAnvilBlock.java:12-22`).
- `RoostControllerBlockEntity` - roost entity with habitat, footprint and scale modules; upgrades old saves (`RoostControllerBlockEntity.java:13-54`).
- `HabitatModule` - stores roost archetype, default "cliff" (`HabitatModule.java:7-31`).
- `ScaleDecorationModule` - on claim, scatters 2-6 scale piles within 15 blocks of a roost, max 6 in range (`ScaleDecorationModule.java:18-46`).
- `StructureFootprintModule` - flood-fills non-natural blocks within 32 Manhattan to record a generated roost's footprint (`StructureFootprintModule.java:21-58`).

**Client root**
- `DevTools` - hook for a "crucible" dev screen; never set in shipped code (unused).
- `DragonStyles` - swaps a species to its "NBD" look when configured and the model exists (`DragonStyles.java:15-26`).
- `KeyBindings` - 8 player keys + 2 dev keys (`KeyBindings.java:13-22`).
- `ParalysisInput` - zeroes movement input of a paralysed player (`ParalysisInput.java:11-19`).
- `client/event/ClientEvents` - client registrations (keys, menu screens, item properties, hand poses, particles, colours).
- `client/event/ClientForgeEvents` - client ticks: target-lock toggle, dev roost lines, rattlestaff arm animation.
- `client/event/CommandWheelInputHandler` - sneak + use on an owned dragon sends a stance-cycle message (`CommandWheelInputHandler.java:30-58`).
- `CardRenderer` - draws the stance cards.
- `CommandWheelScreen` - three flip cards (Stay, Follow, Free/Roam) with modifiers (`CommandWheelScreen.java:15-191`).

**Book GUI (client/gui/book, 42 classes)**
- `BookOfDragonsScreen` - 384×256 book screen, page arrows, slide animation (`BookOfDragonsScreen.java:19-35`).
- `BookManager` - builds the spread list: index, manual, per-class species spreads, My Dragons lists, Tracked lists, open-dragon pages (`BookManager.java:85-149`).
- `BookTabs` - side ribbons per class + Manual, Album, Tracked; hover shows "% complete" (`BookTabs.java:25-286`).
- `BookLayoutEditor` - in-book layout editor for every element box; dev only.
- `BookLayoutStore` - loads/saves layouts; editing disabled in production (`BookLayoutStore.java:163-172`).
- `BookRenderHelper` - text, panels, backgrounds.
- `BookCompass` - compass needle and distance text.
- `BookDepth` - paper sheet textures for page depth.
- `BookNews` - "unread" red marks.
- `BookText` - cycles handwriting vs upright font.
- `BookTips` - hover tips for stats and traits.
- `ClassProgress` - class order (Stoker, Boulder, Sharp, Tracker, Tidal, Mystery, Strike), class completion = mean species progress, 6 dye levels (`ClassProgress.java:15-81`).
- `ClientDragonPages` - client cache of My Dragons page snapshots.
- `ClientDragonRegistry` - client list of owned dragons.
- `ClientPaintedDragons` - client list of painted dragons.
- `ClientPins` - pinned dragons on the client.
- `CreatureIcon` - mob icons for relation lists.
- `DragonPortrait` - live 3D portrait of a dragon.
- `DragonStatGrader` - S-to-D grade from a stat score.
- `NotesPad` - editable note pages.
- `PageTurn` - page-turn animation.
- `PageTurnGlow` - ember glow on page turn.
- `PageTurnLesson` - one-time hint that pages turn.
- `RadarGraph` - six-axis stat/trait radar.
- `data/BondUnlocks` - list of bond-level unlocks per species (`BondUnlocks.java:27-58`).
- `data/Deviants` - deviant names and differences.
- `data/FoodIcon` - diet icons.
- `data/HabitatIcon` - habitat icons.
- `data/RiderManual` - reads `assets:book/rider_manual.json` and shows bound keys (`RiderManual.java:28-104`).
- `data/SpeciesFacts` - all species text: habitat, diet, temperament, taming journals with tier-gated hedging (`SpeciesFacts.java:105-1056`).
- `spread/IBookSpread` - spread interface.
- `spread/EditableBookSpread` - base spread with editor-positioned boxes.
- `spread/IndexSpread` - title, intro, table of contents, accessibility font toggle (`IndexSpread.java:48-111`).
- `spread/RiderManualSpread` - manual pages.
- `spread/DragonSpeciesSpread` - species identity: class banner, portrait, weight, description, stat grades; diet and habitat panels.
- `spread/SpeciesPagesSpread` - species nature page (traits, temperament, taming) and deviant pages and notes.
- `spread/NotesSpread` - typing into notes.
- `spread/DragonNotesSpread` - notes pages for one owned dragon.
- `spread/DragonListSpread` - "My Dragons" list, 10 per spread, bond word, pin.
- `spread/DragonPageSpread` - owned-dragon page: stats, needs, injuries, where, bond, temper, rename, give, release, open inventory.
- `spread/DragonRelationsSpread` - "Recently Met": in-mind, short-term, long-term memories with like/fear/anger/familiarity bars.
- `spread/PaintedListSpread` - "Tracked Dragons" list with paint state and compass.

**Config GUI, HUD, QTE, rider pose**
- `config/DragonConfigScreen` - one in-game config screen with sections (gameplay, riding, camera, cinematic, animation, book, sound, reticles, styles, wind, debug, server note).
- `config/ConfigList`, `config/ValueSlider` - list and slider widgets.
- `config/DragonStylesScreen` - BOD/NBD style per species.
- `config/WindCompatScreen` - Living Wind settings.
- `hud/RiderHud` - riding HUD: dragon hearts and food, primary/secondary ability slots with cooldown sweep and charges, stamina bar, reticle, lock marker; hides vanilla health/food/armor/XP (`RiderHud.java:26-256`).
- `hud/BookStrip` - parchment message strip, 7 s hold, max 2 lines, 236 px wide (`BookStrip.java:22-32`).
- `hud/StripText` - inline colour markup `{warn:..}`, `{good:..}`, `{faint:..}` (`assets:strip_inks.json`).
- `hud/PinnedHud` - pinned-dragon rows, 112×30 px, paint splat, distance in metres (`PinnedHud.java:26-126`).
- `hud/HudPlacesScreen` - drag HUD elements to new anchors.
- `hud/Reticles` - six crosshair shapes or a custom texture (`Reticles.java:15-18`).
- `qte/BuckingQteSkin` - bucking minigame frame: tame bar, soul bar, circular arena, skew letter, 5 pips (`BuckingQteSkin.java:35-153`).
- `qte/BreakFreeQteSkin` - arrow-sequence escape when grabbed (`BreakFreeQteSkin.java:18-52`).
- `riderpose/RiderPoseCommand` - client command `/riderpose` (no permission gate) (`RiderPoseCommand.java:28-83`).
- `riderpose/RiderPoseScreen` - rider pose editor, saves `<species>.json` (`RiderPoseScreen.java:59-273`).
- `riderpose/RiderPoser` - finds the ridden dragon and its pose profile.

**Client render, particle, sound, util**
- `particle/JacketFlameParticle` - Nightmare coat flame particle.
- `render/dragon/*Renderer` ×10 - 12-line wrappers on the engine renderer, one per species.
- `render/dragon/NightmareImmolationLayer` - fire-coat layer.
- `render/misc/HooliganDrifterRenderer` - trader renderer.
- `render/misc/PlushRenderer`, `render/misc/PlushTints` - plush rendering and dye tint textures.
- `render/projectile/SimpleProjectileRenderer` - spike renderer.
- `sound/DragonSoundClientHelper` - Night Fury dive whistle loop.
- `util/BookOfDragonsClientHelper` - opens the book screen.

**Compat**
- `JourneyMapIcons` - reflection hook: dragon icons on the JourneyMap radar (`JourneyMapIcons.java`).
- `ModelView`, `PathCosts`, `Stillness`, `Trades` + `v21/ModelViewImpl`, `v21/PathCostsImpl`, `v21/StillnessImpl`, `v21/TradesImpl` - version shims: model-view matrix, water path costs, paralysis attribute modifiers (−100 % move, fly, jump), merchant offers.

**Config**
- `DragonSettings` - bridges mod config into engine ride, world and wind settings (`DragonSettings.java:12-168`).
- `ModClientConfig` - client options (section 7).
- `ModCommonConfig` - common/server options (section 7).

**Save data ("datagen" package is save data, not data generation)**
- `DragonDiscoveryData` - per-player knowledge: met/killed/tamed/bonded per species, facts, notes, pins (max 6), seen variants, read marks (`DragonDiscoveryData.java:26-40`).
- `DragonDiscoveryProvider` - syncs discovery and tamed lists.
- `DragonRegistryData` - world save: tamed dragons by owner, whistle "stable" of stored dragon bodies, page snapshots, paint marks (`DragonRegistryData.java:23-185`).
- `DragonRegistryEntry` - one tamed-dragon record (name, type, pos, dimension, health, bond, saddle, chest, genetics).
- `PaintMarks` - painted-dragon marks, 32 per player (`PaintMarks.java:15`).

**Discovery**
- `BookFill` - op command `/dragonbook fill all|<species> [targets]` (`BookFill.java:28-128`).
- `DiscoveryLevel` - undiscovered/encountered/killed/tamed/both/bonded.
- `DiscoveryManager` - marks events, learns facts, syncs, fires milestones (`DiscoveryManager.java:13-95`).
- `DiscoveryStore` - lookup hook into the player attachment.
- `EncounterDetectionSystem` - "met" = within 32 blocks (`EncounterDetectionSystem.java:8-13`).
- `Lore` - the fact catalogue and progress/tier maths (`Lore.java:22-236`).
- `PortraitVariant` - portrait state.
- `Witness` - writes "seen: prey/foe/fear" facts when the player sees the dragon hunt, fight or flee (`Witness.java:15-38`).

**Effect**
- `Paralysis`, `ParalysisEffect` - paralysis rules and the effect (section 4).

**Entities**
- `DragonBase` - shared dragon class: components, interaction chain, foods, refusals, wounds, paint, saddle/chest, ownership changes (`DragonBase.java:93-739`).
- `AskReading` - server reads which wild dragon a player looks at for 40 ticks within 48 blocks and sends its request (`AskReading.java:26-147`).
- `DragonChecks` - registers taming checks hunt, spar, follow, defend, rest, walk, hunt_together, gift (`DragonChecks.java:9-16`).
- `DragonClass` - Boulder, Mystery, Sharp, Stoker, Strike, Tidal, Tracker (`DragonClass.java:6-13`).
- `DragonNatures` - which engine "nature" each species runs; Terror and Hobgobbler get extra drives (`DragonNatures.java:24-64`).
- `GeneShuffle` - op command `/geneshuffle` re-rolls a dragon's genes every N ticks (`GeneShuffle.java:31-107`).
- `component/EatWindow` - eat time from the species' eat clip length, fallback 47 ticks (`EatWindow.java:13-49`).
- `component/FeedingComponent` - eats dropped/carried food, credits the dropper (`FeedingComponent.java:46-158`).
- `component/InventoryComponent` - 17-slot inventory: saddle, chest, 15 pack slots (`InventoryComponent.java:32-165`).
- `component/PaintComponent` - paint state, wash rules, tracking marks (`PaintComponent.java:27-229`).
- `component/RegistryComponent` - keeps the owner registry current every 200 ticks (`RegistryComponent.java:17-136`).
- `component/ShearingComponent` - shears for scales (`ShearingComponent.java:39-57`).
- `component/TamingComponent` - legacy "taming ritual" flags (see faults).
- `component/Washable` - interface for washable state.
- `interaction/FeedingInteractionHandler` - hand-feeding and refusals.
- `interaction/SaddleInteractionHandler` - saddle and chest (chest at bond level 5).
- `interaction/ShearingInteractionHandler` - shears (owner only).
- `interaction/SpeciesChannelInteractionHandler` - species "channel" acts (Whispering Death tooth brushing).
- `interaction/TamingInteractionHandler` - hold-to-touch and brushing for taming.
- `interaction/WashingInteractionHandler` - sponge + water bucket washes paint.
- `custom/HooliganDrifterEntity` - wandering-trader subclass with fixed and random trades.
- `custom/dragon/<10 species>Entity` - species classes (section 8); `GronckleIronRecipe` - iron recipe state.
- `custom/toy/PlushEntity` - physics toy: gravity, bounce, spin, squish, squeak, dye (`PlushEntity.java:42-125`).
- `custom/toy/PlushKind` - 10 plush kinds with size, mass, rest pose, squeak, dyeable (`PlushKind.java:12-21`).
- `custom/toy/PlushSkins` - data-driven dye skins (`data:plush/`).
- `data/BondingThreshold` - bond max 1000, "bonded" at 900 (`BondingThreshold.java:4-5`).
- `data/CompiledFolders` - maps compiled asset keys to folders (dragons, saddles, attachments, plush, projectiles).
- `data/DragonNames` - stored-name helper.
- `data/DragonType` - 10 species + placeholder DEATHGRIPPER (`DragonType.java:14-24`).
- `data/PaintKinds` - reload listener for `data:paint/`.
- `data/PartWounds` - reload listener for `data:fauna/wounds/`.
- `data/RenamedIds` - old misspelt id remaps (`RenamedIds.java:7-10`).
- `genetics/data/GeneticsSequenceData` - key seed for the packed core (skipped).
- `projectile/PaintballEntity` - thrown paintball (`PaintballEntity.java:36-46`).
- `projectile/SpikeProjectile` - Nadder spike arrow, no pickup item (`SpikeProjectile.java:17-55`).

**Events**
- `DragonDiscoveryEventHandler` - per dragon tick, per player: tamed/bonded/met/witness checks every 20 ticks; kill and tame hooks (`DragonDiscoveryEventHandler.java:36-113`).
- `DrifterSpawnHandler` - Hooligan Drifter arrival after "Acquire Hardware" (`DrifterSpawnHandler.java:30-148`).
- `ModEvents` - reload listeners, attributes, spawn placements, `BODGeneticsPacks` folder as a pack source (`ModEvents.java:45-136`).
- `ModForgeEvents` - Hooligan villager trades (`ModForgeEvents.java:21-56`).
- `ServerForgeEvents` - 0.25 % chance per thunderstorm lightning bolt to spawn a Skrill (`ServerForgeEvents.java:25-54`).

**Inventory**
- `DragonInventoryMenu` - menu: saddle slot, chest slot, 15 pack slots shown only with chest; valid within 8 blocks (`DragonInventoryMenu.java:45-135`).
- `DragonInventoryScreen` - menu screen with the dragon following the mouse.

**Items**
- `BookOfDragonsItem`, `DragonDebugTameStick`, `DragonRoostMapItem`, `DragonWhistleItem`, `WhistleStable`, `FireproofScalemailItem`, `PaintballItem`, `PlaceableFireproofScalesItem`, `PlushItem`, `RattlestaffItem` - see section 4.

**Network**
- `ControlNetwork` - registers all messages (`ControlNetwork.java:34-90`).
- `Strip` - server-to-client strip line helper.
- Messages: `BookReadMessage` (mark read), `BookStripMessage` (ask/strip line), `ClientPacketHandler` (client handlers), `DiscoveryLevelUpdateMessage`, `SyncDiscoveryDataMessage`, `SyncTamedDragonsMessage`, `RequestTamedDragonsMessage`, `RequestDragonPageMessage` + `DragonPageMessage` (owned-dragon page snapshot), `OpenDragonGUIMessage` (inventory while riding), `OpenDragonGUIFromBookMessage`, `GiveDragonMessage`, `ReleaseDragonMessage`, `RenameDragonMessage`, `SaveNotesMessage` (species, variant, dragon notes), `PinDragonMessage`, `PinnedPlacesMessage` (pinned positions each level tick), `RequestPaintedMessage`, `PaintedDragonsMessage`, `RemovePaintedMessage`, `StripLineMessage`.

**Platform (NeoForge)**
- `BookOfDragonsNeoForge` - mod constructor and setup.
- `DataGenerators`, `ModPoiTypeTagsProvider` - real datagen for the POI tag.
- `DragonDiscoveryAttachment` - per-player discovery attachment + legacy read.
- `ParalysisEventsNeoForge` - paralysis hooks: blocks attacks, item use, block and entity interaction while paralysed; immunity check; release AI.

**Sound, villager, worldgen**
- `RefusalTelegraph` - refusal = angry particles + roar + refusal pulse (`RefusalTelegraph.java:13-21`).
- `SoundRanges` - hearing ranges: voice 20, roars/calls 48, Night Fury dive 80, whistle 64, flaps 24/30/36 (`SoundRanges.java:27-55`).
- `DragonRoostMapTrade`, `FixedTrade` - trade listings.
- `DragonSpawnProcessor` - replaces white wool in roost structures with a roost block of the pool's archetype (`DragonSpawnProcessor.java:37-50`).

---

## 2. Game loop and progression

**Stage 0: first iron.** Earning vanilla "Acquire Hardware" unlocks the Hooligan Drifter for that player and spawns one within 48 blocks at once, with a goat-horn sound and an arrival message (`DrifterSpawnHandler.java:54-70, 115-146`). After that, one roll per 24,000 ticks per player in the Overworld: 25 % chance; a miss raises the chance to 50 %, then 75 %; reset to 25 % on success; no roll if a Drifter is within 100 blocks (`DrifterSpawnHandler.java:74-108`). The Drifter stays 48,000 ticks and is leashed to 16 blocks of the player's position (`DrifterSpawnHandler.java:139-141`).

**Stage 1: the book.** Drifter's fixed trades: Book of Dragons for 1 iron ingot (1 use) and a Viking Anvil for 10 emeralds + 1 iron block (`HooliganDrifterEntity.java:59-65`). The anvil is also craftable (`data:recipe/viking_anvil.json`) and is a job site that turns an unemployed villager into a Hooligan (`ModVillagers.java:17-33`; `data/minecraft/tags/point_of_interest_type/acquirable_job_site.json`). Knowledge is stored on the player, not in the book; a new copy opens full (wiki:book-of-dragons; `DragonDiscoveryAttachment`). The book is not required to tame (wiki:book-of-dragons).

**Stage 2: find dragons.** Wild spawning is the engine's own spawner driven by `data:spawn/*.json` and `data:spawn_settings.json` (section 3 per species). Global numbers (`data:spawn_settings.json`): a check every 1,200 ticks; cap 14 roostless wild dragons within 512 blocks, +3 per extra player; no new spawn within 256 blocks once 10 are around; one species ≤ 35 % of slots; abundance varies in 512-block regions re-rolled every 3 days; despawn for roostless dragons > 64 blocks from players and unwatched 6,000 ticks at 0.0005 per tick; no spawns within 192 blocks of a home point or where players lived 36,000 ticks (wiki:wild-dragon-spawning restates this). Species unlock by world age: Speed Stinger day 3, Nightmare day 8, Whispering Death day 12, Skrill day 15, Night Fury day 20, Albino Fury day 40 (`data:spawn/*.json` `world_age`). Roosts (5 structures) make their species more likely nearby and keep a claiming dragon from despawning (MR 1.4 changelog; wiki:dragon-roosts). Roost Maps (Hooligan trades) point to the nearest roost of a kind with a structure search radius of 200 (twice the vanilla explorer-map value of 100, inferred unit: chunks) (`DragonRoostMapItem.java:63`).

**Stage 3: learn.** Coming within 32 blocks marks a species "met" (`EncounterDetectionSystem.java:11-13`), fires "We Have Dragons" and class advancements. Looking at a wild dragon for 40 ticks (2 s) within 48 blocks reads its current request into the strip and writes `ask:<step>` into the book (`AskReading.java:26-28, 72-84, 139-146`). Feeding favourite/treat foods writes `food:`, offering the refused food writes `dislike:` (`DragonBase.java:218-224, 339-345`), giving a hoard item writes `gift:`, reaching taming stages writes `phase:tolerates|accepted|familiar`, seeing it hunt/fight/flee writes `seen:prey|foe|fear` (`Lore.java:56-188`; `Witness.java:15-38`). Progress = known facts ÷ all facts; `ask:approach` and `ask:meal` are free once met; tier 2 ("full") at ≥ 75 %; entry complete at 100 % (`Lore.java:190-236`; `DragonMilestones.java:72-81`).

**Stage 4: tame** (section 5). Ask-driven trust ladder per species, then for rideable species a bucking QTE. Result: owner set, Dragon Tamer advancement.

**Stage 5: bond and keep.** Bond 0-1000, levels of 100 (`fauna: fauna/know/SocialBookTuning.java:31-36`). Unlocks per level: 1 orders, 2 whistle range ×2, 3 temper shown in book, 4 secondary ability, 5 chest, 6 target assist, 7 (Terror) scavenging, 9 catch-your-fall rescue (`BondUnlocks.java:27-58`; `data:fauna/species/*.json` `drives.gates`; wiki:commanding-and-bonding). Bond ≥ 900 = "bonded" (`BondingThreshold.java:5`; `DragonDiscoveryEventHandler.java:62-66`). Orders: sneak + use cycles Stay/Follow/Roam (`CommandWheelInputHandler.java:36-57`); Rattle-Staff for groups; Whistle to call one.

**Stage 6: ride.** Saddle (vanilla saddle, sold by the Drifter for 12 emeralds, `HooliganDrifterEntity.java:73`) → mount empty-handed → fly; only the owner flies, others only walk (wiki:flying-riding-controls). Breath on LMB from the start; special move on C at bond 4.

**Stage 7: house.** Craft a Dragon Roost (2 sticks + 3 hay bales, `data:recipe/roost_controller.json`), join up to 9 into one roost; capacity = blocks + 1 (1 → 2, 3×3 → 10) (wiki:dragon-roosts; MR 1.4.1). Rattle-Staff hold-release on the roost assigns the commanded dragons if they are same species and friendly (`RattlestaffItem.java:120-124, 300-315`; MR 1.4.1). A claim scatters that species' scale piles (`ScaleDecorationModule.java:27-46`).

**Stage 8: end game.** 100 % on every species → Dragon Master (challenge, 1,000 XP) (`data:advancement/dragon_master.json`); tame all 10 → The Soul of a Dragon; collect all 5 dragon plushes (each unlocked by its species' 100 % entry) → Dragon Plush Hoarder; all 10 scale types → Scale Collector. No breeding, no eggs since 1.4.1 (`DragonBase.java:306-309` returns no offspring; wiki:dragon-egg). There is no further loop after collection (inferred: the changelog promises level 10 bond content "in a future update", MR 1.4.1).

**Gates in order.** Iron ingot (book) → emeralds + trade items (maps) → world age (species) → biome/weather/moon (spawn) → trust stages per player per dragon (taming) → saddle (riding) → bond levels (ability, chest, assist, rescue) → 100 % entries (plush recipes, Dragon Master).

---

## 3. Species

Values from `data:fauna/species/<id>.json` (habit, senses, social, traits, relations, taming, identity, body), `data:fauna/genetics/<id>.json` `attributes` (0-100 rolled stats), `data:fauna/melee/*.json`, `data:attacks/*.json`, `data:spawn/*.json`. Health and stamina ranges are from wiki:dragon-classes-weight and wiki:flying-riding-controls (the engine turns CON/VIG and weight into numbers; audit 05).

**Table A: identity and fight**

| Species | Class / weight / body plan | Ride, fly | Active | Sight r, cone, night vision | Health (wiki) | Breath (attack id: kind, dmg, notes) | Bite (windup/cooldown ticks, ×dmg, reach) | Special (C) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Night Fury | Strike / Medium / falcon | yes, yes | night | 48, 35/120°, yes | 98-112 | fury_bolt: charged 40 t, 12, explosion power 1-4, airburst 16-64 blocks, cd 60 | 6/23, ×1.0, 2.6 | Lightning Strike: 8 dmg within 2, self+rider invisible 100 t, cd 6,000; immune to lightning (`NightfuryEntity.java:79`) |
| Deadly Nadder | Tracker / Medium / sparrow | yes, yes | day | 52, 40/140°, blind spot 18° | 112-128 | precise_beam: stream, 5, fire 5 s, rate 1 | 8/26, ×0.8, 3.2 | Spike Barrage: 3-7 spikes, base 6, speed 3, spread 8, cd 200 |
| Monstrous Nightmare | Stoker / Heavy / condor | yes, yes; swims, dives, climbs | day | 40, 30/100° | 172-190 | standard_flame: stream, 4, fire 5 s, pierce 1 | 11/33, ×0.8, 3.6 | Self Immolation: 2 dmg/tick + 5 s fire within 3, toggle, cd 100, off in rain/water |
| Gronckle | Boulder / Heavy / hummingbird | yes, yes | day | 32, 30/100° | 176-196 | magmaball: charged 40 t, scale 0.5-1.5, 8, fire 5 s, explosion 1.5-5 | 12/35, ×1.0, 2.4 | none; makes Gronckle Iron |
| Hideous Zippleback | Mystery / Heavy / condor | yes, yes | night | 36, 30/135° | 150-168 | gas_breath: stream, 2, gas lies 400 t | 7/21, ×0.9, 3.0 | Gas Ignite: detonates own gas within 16 h / 8 v, explosion 1.5-3, no block damage, cd 40, no bond gate |
| Skrill | Strike / Medium / falcon | yes, yes | day | 44, 30/120°, yes | 106-120 | lightning_beam: stream, 8, rate 5 | 7/24, ×0.8, 3.0 | Lightning Shield: 8 dmg within 8 on start, −85 % damage taken, 4 thorns, 200 t, cd 2,400, off in rain/water |
| Whispering Death | Boulder / Heavy / "loong" | yes, yes | night | 24, 25/100°, yes, hearing 1.6 | 136-160 | whispering_fire: stream, 6, fire 5 s | 7/30, ×0.85, 2.8 | none (no tunnelling, wiki:whispering-death) |
| Terrible Terror | Stoker / Feather / hummingbird | no; flies; shoulder perch | day | 24, 35/120° | 20-22 | terror_flame: stream, 1, fire 2 s, reach 2, max 60 t | 4/18, ×0.6, 1.4 | none |
| Hobgobbler | Mystery / Feather / hummingbird | no, flies, no perch | day | 20, 40/140° | 24-26 | flaming_drool: stream, 2, fire 4 s, sliding burning drool | 4/18, ×0.8, 1.6 | none |
| Speed Stinger | Sharp / Light / sparrow | no, no fly; jumps, opens doors | night | 32, 30/110°, yes | 40-46 | none (melee only) | bite 4/6, ×0.8, 2.6; sting 2 dmg, cd 200, 8 stamina, Paralysis 60 t | Sting (AI uses it at 0.8 × reach) |

Stream breaths share a fuel model: fuel 100, drain 1/tick, regen 20/s, empty recharge 100 ticks, max 200 ticks, cooldown 40 (`data:attacks/standard_flame.json` etc.; Terror and Hobgobbler fuel 60). Rolled stat ranges CON/ATH/AGI/PRW/POT/VIG: Fury 20-40/70-90/45-65/30-50/80-100/30-50; Nadder 40-60/50-70/70-90/70-90/60-80/40-60; Nightmare 75-95/55-75/35-55/70-90/70-90/50-70; Gronckle 80-100/20-40/80-100/50-70/20-40/20-40; Zippleback 50-70/35-55/55-75/20-40/60-80/50-70; Skrill 30-50/70-90/30-50/65-95/70-90/60-80; Whispering Death 35-60/10-60/60-65/75-90/60-80/45-65; Terror 15-25/35-55/60-80/20-40/50-70/70-90; Hobgobbler 38-58/0-12/5-27/0-10/20-45/25-53; Stinger 15-35/70-90/65-85/40-60/0/50-70.

**Table B: temper, taming, diet, spawn**

| Species | To player / own kind | Territory | Taming stages (`taming.stages`) and likes | Favourite / treat / refused | Hoard (gift) | Spawn (where, when, from day, caps) |
| --- | --- | --- | --- | --- | --- | --- |
| Night Fury | afraid 0.35 / uneasy 0.55 | 40 | approach, defend, follow, touch, meal, rest, walk, gift, mount; dislikes live prey | salmon / tropical fish / pufferfish | amethyst shard, echo shard | air 60-120 above ground over cold biomes, peaks y ≥ 140, sea cliffs; night; ≥ 64 from players; day 20; weight 4; world cap 3, 1 per 1,024 r; boosts new moon, thunder, empty cliff roost |
| Deadly Nadder | afraid 0.22 / pack 0.6 | 17, territorial | approach, follow, touch, meal, rest, walk, mount | raw chicken / tropical fish / spider eye | none | warm forests, jungles, cherry, flower fields; day; group 1-2, 4 per 128; boosts glade roost, clear |
| Monstrous Nightmare | attacks 0.65 / rival 0.75 | 45, territorial | approach, defend, spar, hunt, meal, rest, walk, hunt together, gift, mount; hates grooming, likes live prey | beef / tropical fish / rotten flesh | coal, charcoal, blaze rod | hot dry land with no dragons within 96, lava pools, air over barrens roost; day; day 8; world cap 4, 1 per 192 r |
| Gronckle | uneasy 0.15 / pack 0.7 | 20 | touch, meal, rest, walk, gift, mount; likes grooming, dislikes live prey | mutton / gold ore / pufferfish | raw iron, iron ore, cobblestone | shallow caves 10-40 below surface in hills/mountains/dripstone, ore veins, rocky fields by day; group 1-4 |
| Hideous Zippleback | afraid 0.3 / pack 0.55 | 28 | approach, touch, follow, meal, rest, walk, mount; likes grooming | salmon / pufferfish / rotten flesh | none | swamps, mangroves, mushroom fields, rainy rivers, y ≥ 50; night; boosts wetland roost, rain, new moon |
| Skrill | attacks 0.55 / uneasy 0.6 | 48, territorial | as Nightmare; hates grooming, likes live prey | mutton / tropical fish / pufferfish | iron ingot, copper ingot, lightning rod | air in thunderstorms 60-110, frozen peaks 30-60, ocean squalls 40-80; day 15; weight 5; world cap 3; + lightning-strike spawn 0.25 % |
| Whispering Death | attacks 0.55 / rival 0.6 | 40, territorial | approach, spar, touch with brush, hunt, meal, rest, walk, hunt together, gift, mount; likes live prey; tamed: brush-teeth channel | mutton / raw rabbit / pufferfish | bone, flint | deep caves y ≤ 0, ≥ 40 under surface, dark, ≥ 200 air blocks; dripstone/deep dark; day 12; world cap 4 |
| Terrible Terror | afraid 0.28 / pack 0.8 | 8 | approach, touch, follow, meal, rest, walk (tamed at Familiar); likes grooming | cod / salmon / spider eye | gold nugget, iron nugget, emerald, amethyst, feather | beaches, oceans, jungle water; day; group 2-4, 8 per 64; fisherman workplace within 48 and full moon (group 5-8) boost |
| Hobgobbler | uneasy 0.12 / pack 0.95 | 6 | touch, follow, meal, hunt, rest, walk, hunt together; likes grooming and live prey | cooked chicken / cod / pufferfish | none | grassland biomes with no kin within 128; day; crop boost; "beacon" gathers up to 6 kin every 6,000 t; book page hidden until met (`DragonType.java:22`) |
| Speed Stinger | attacks 0.5 / pack 0.8 | 36, territorial | approach, spar, follow, hunt, meal, rest, walk, hunt together; likes live prey, dislikes grooming | salmon / cod / rotten flesh | none | taiga, grove, dark forest, snowy plains/slopes in block light 0; night; day 3; group 2-4 (3-5 at full moon), 6 per 96 |

Notes per species:
- **Night Fury.** Tail-fin wound: 6 damage to part `tail7` grounds it for 2,400 ticks; the damage mends 0.01/tick (`data:fauna/wounds/nightfury.json`; `DragonBase.java:472-507`). AI uses the flash when fleeing below 30 % health (`LightningStrikeAbility.java:81-87`). Dive detection: falling at > 94 % of speed downward (`NightfuryEntity.java:58-65`). Deviant Albino Fury: full moon, frozen/jagged peaks y ≥ 140, day 40, world cap 1; CON 100, PRW 90, VIG 85; attacks players and all dragons at 1.0 (`data:fauna/variants/albino_fury.json`; `data:spawn/nightfury.json` `deviants`).
- **Gronckle Iron.** A tamed Gronckle eats 6 dripstone blocks, 4 sandstone, 2 raw iron blocks, 2 magma blocks, then after 6,000 ticks drops 2-4 Gronckle Iron (`GronckleIronRecipe.java:5-11`; `GronckleEntity.java:50-123`). No recipe uses Gronckle Iron (unused material; wiki:gronckle-iron).
- **Skrill.** Lightning also spawns Skrills: each new lightning bolt in a thunderstorm has a 0.0025 chance (`ServerForgeEvents.java:25, 39-54`).
- **Terror / Hobgobbler natures.** Terror adds pilfer and perch drives; Hobgobbler adds loaf, chests and perch (`DragonNatures.java:24-36`). Terror's "bring" (scavenge) needs bond 7 (`data:fauna/species/terrible_terror.json` `drives.gates`).
- **Speed Stinger.** Holds a call until it lands from a hop so calls do not cut its pounce (`SpeedStingerEntity.java` express/tick override).
- **Classes.** Tidal class exists with no species (`DragonClass.java:12`). DEATHGRIPPER is an enum entry and has a rider pose file with no entity (`DragonType.java:24`; `assets:rider_poses/deathgripper.json`) (unreleased).

---

## 4. Items, blocks, structures, recipes, loot, advancements, effects

**Items**
- Book of Dragons - opens the book; on an owned tamed dragon opens its page; sneak opens its inventory; fire resistant, stack 1; trade only (1 iron) (`BookOfDragonsItem.java:25-46`; `ModItems.java:34-35`).
- Rattle-Staff - group command item; click < 10 ticks vs hold ≥ 10 ticks; 20-tick cooldown (`RattlestaffItem.java:64-141`). Recipe iron ingot, 3 bones, 3 sticks, iron nugget (`data:recipe/rattlestaff.json`).
  - Targets: entity ray 32 blocks, block ray 16 blocks; commands bound dragons, else all owned dragons within 48 (`RattlestaffItem.java:65-68, 393-397`).
  - Click/hold with nothing aimed: follow / sit. On a block: go there / go there and sit (spread on a golden-angle spiral). On a mob: stand down / attack. Hold on a roost: assign to roost. Sneak + use on a dragon: bind/unbind; sneak-hold on nothing: unbind all (`RattlestaffItem.java:100-390`).
  - Staff sit/follow/move ignore obedience (`RattlestaffItem.java:295-297` uses the staff order path; wiki:commanding-and-bonding).
- Dragon Whistle - bind to one owned dragon; use outdoors in the Overworld (sky visible) to call it; cooldown 100 ticks (`DragonWhistleItem.java:64-180`). Recipe 2 bones + iron nugget; dyeable (`data:recipe/dragon_whistle.json`; `data/minecraft/tags/item/dyeable.json`).
  - Call: if loaded and within follow range (×2 at bond ≥ 2) it switches to Follow; if loaded and farther, it is saved into the world "stable", removed, and re-added behind the player (20 blocks up for fliers, then takes off); if unloaded, a region ticket loads its last position for 200 ticks ("hears you from far away"); outcomes other world, carrying, down, lost trail (`WhistleStable.java:53-212, 225-227`).
- Paintball / Glow Paintball - thrown (velocity 1.5); on a dragon: dye colour, keeps it from despawning, tracked in the book for 72,000 ticks; glow version also gives Glowing for 72,000 ticks; washes off after 40 ticks in water (not rain); faded mark kept 24,000 ticks; owner's own paint is not tracked (`PaintballItem.java:33-57`; `data:paint/*.json`; `PaintComponent.java:55-131`). Stack 16. Recipes: ink sac (glow ink sac) + any dye → 4.
- Roost Maps ×6 - consume to get a vanilla map with a red X on the nearest roost of the kind (`DragonRoostMapItem.java:36-85`). Strike Roost Map targets a structure tag that has no file (always fails, sold by no one, not in creative) (`ModItems.java:66-74`).
- Scales ×10 - drop from deaths and shearing; place as decoration (1-4 per block); fire resistant (`ModItems.java:109-136, 189-191`).
- Fireproof Scalemail - 8 scales around a slime ball; tooltip claims immunity to fire and lava but the item is a plain item with no effect, and no recipe uses it (unused) (`FireproofScalemailItem.java:12-21`; wiki:dragon-scales).
- Gronckle Iron - stack 64; from the Gronckle and boulder roost chests; no use (unused).
- Plushes ×9 (+ ghast, dev only) - placeable physics toys; dragons treat `#toys` as playmates (`data:fauna/species/*.json` relation `#bookofdragons:toys` PLAYS_WITH 0.35); dispensers place them (`PlushItem.java:32-54`).
- Spawn eggs ×10 - creative only.
- Debug Tame Stick - op level 2: instantly tames (through the ladder if the dragon knows the player), bond 1000, saddle, Stay (`DragonDebugTameStick.java:22-68`). In the creative tab.
- Advancement Icon - icon-only item.

**Blocks**: Viking Anvil (strength 5, blast 1200, pickaxe; job site); Dragon Roost (strength 1.5, grass sound; roost POI, 0 tickets, valid range 1) (`ModVillagers.java:20-22`); 10 placeable scale blocks (instabreak, drop 1-4 scales by `amount`, `data:loot_table/blocks/*.json`).

**Recipes** (`data:recipe/`): Viking Anvil (iron block, iron ingot, 3 logs); Dragon Roost (2 sticks, 3 hay bales); Rattle-Staff; Dragon Whistle; Fireproof Scalemail; 16 + 16 paintball recipes (×4 each); plushes: sheep (wool + string), ball (leather, wool, string), fish (wool, string), steak (red/white wool, string), fury/nightmare/terror/stinger/skrill (3 species scales + wool + 2 string). No recipe for the book, maps, saddle or armour.

**Recipe unlocks** (`data:advancement/recipes/`): sheep plush on any wool, ball on leather, paintballs on ink sac / glow ink sac; dragon plushes on that species' 100 % entry; fish plush on any 100 % entry of a fish-favourite species; steak on a beef-favourite species. All plush recipes are locked so only a player whose recipe book holds them may craft (`BookOfDragons.java:107`; `fauna: progression/LockedRecipes.java:29-31`).

**Trades**
- Drifter: fixed book (1 iron) and anvil; 3 random of mutton 8 (4 em), chicken 8 (3), cod 8 (2), saddle (12), 4 leads (3), iron axe (6); 2 random of 5 maps at 60 emeralds + 48 stone / 24 iron / 12 ender pearls / 12 blaze powder / 12 diamonds (`HooliganDrifterEntity.java:34-103`).
- Hooligan villager: L1 book (1 iron), iron axe (4 em); L2 cave map (20 em + 16 stone), 4 mutton for 8 em; L3 glade map (20 + 8 iron), chicken; L4 wetland map (20 + 4 pearls), cod; L5 barrens map (20 + 4 blaze powder), cliff map (20 + 4 diamonds) (`ModForgeEvents.java:21-56`).

**Structures** (`data:worldgen/`): five jigsaw roosts, surface step, size 1. Spacing/separation in chunks: cliff 32/16, barrens 24/12, glade 24/12, wetland 24/12, cave 20/10 (cave starts at y −6, no terrain adaptation). Pools: stoker den ×5, boulder roost ×2 (pool skips `boulder_roost.nbt`), strike roost ×4, tracker nest ×4, mystery burrow ×4. A processor turns white wool into the roost block with the archetype (`DragonSpawnProcessor.java:41-48`). Biomes in `data:tags/worldgen/biome/has_roost_*.json` (vanilla + Terralith). Viking smithy house added at weight 1 to the five village house pools (`data/minecraft/worldgen/template_pool/village/*/houses.json`).

**Loot**: dragon deaths drop only their scales, 1-3 (Terror, Hobgobbler) to 4-7 (Fury, Zippleback), + looting (`data:loot_table/entities/`). Five roost chest tables (scales 4-8, a stack of food, extras like iron ingots, Gronckle Iron 1-2, charcoal) (`data:loot_table/chests/`). The wiki says roosts hold no loot (wiki:dragon-roosts): the chest tables may have no chest in the structures (unverified; .nbt not read).

**Advancements** (`data:advancement/`, trigger `bookofdragons:dragon` unless noted): root Book of Dragons (have book); We Have Dragons (met); Everything We Know About Them Is Wrong (first fact); Kill on Sight (one species at 75 %); Every Dragon We Know Of (all 10 at 75 %); Dragon Master (all 10 at 100 %, 1,000 XP); Strike Class, Fear Class, Mystery Class (meet each of six classes); Hide and Pray (see a variant, hidden); Bad Omen (meet a Hobgobbler, hidden); I Could've Sworn You Had Teeth (answer an ask); Dragon Rider (win a bucking struggle); Dragon Tamer; Offspring of Lightning and Death (tame a Night Fury); The Soul of a Dragon (tame all 10); True Bond (bond ≥ 900); I Alone Control the Dragons (bind to staff or whistle); Nice and Slow (take off ridden); Not So Fireproof on the Inside (breathe while riding); Position Four... No, Three (dodge in the air); Trail Tracker (roost POI within 12); Roost Discoverer (vanilla location in any roost structure); Meet the Hooligans (vanilla trade with Drifter or Hooligan); A Friend to Hug / Dragon Plush Hoarder (plush inventory); Scale Collector (all 10 scales).

**Effect: Paralysis** - harmful; −100 % movement, flying and jump speed (`StillnessImpl.java`); non-FAUNA mobs get AI off for the duration; jumps cancelled; paralysed attackers and their projectiles deal no damage; item use, block and entity interaction blocked; player input zeroed; after it ends the target is immune for 2 × the duration; wither, ender dragon, warden immune (`Paralysis.java:20-85`; `ParalysisEventsNeoForge.java:31-92`; `data:tags/entity_type/paralysis_immune.json`). Source: Speed Stinger sting, 60 ticks.

---

## 5. Taming, bonding and riding as the player lives them

**Trust ladder.** Each wild dragon keeps a per-player relation (like, fear, anger, familiarity) in the engine mind; taming stages are Wild → Accepted ("tolerates me now", "accepts me now") → Familiar (`lang:book.bookofdragons.strip.*`; wiki:taming-dragons). Stage list comes from `taming.stages`; "company" steps (rest, walk) collapse into one book fact (`Lore.java:75-118`).

**Reading asks.** Hold the crosshair on a wild dragon (2 s, ≤ 48 blocks, line of sight not blocked). The strip says what it wants, with variants: approach → "stand still", "give it more space", "approach slowly" depending on its warning state and nerves; touch → "hold out your hand"; gift → "something in your pockets has its eye"; walk → "falls in at my heels"; or "too wary to ask anything" / "stay near it and stay calm" (`DragonBase.java:132-191`; `AskReading.java:49-91`; `lang:book.bookofdragons.strip.ask.*`). The same ask repeats after `askRepeatSeconds` (10 s) (`ModClientConfig.java:157-159`). A dragon that asks nothing while hostile (holder enmity, rival, threat) gives no ask (`DragonBase.java:144`).

**Acts and credit** (engine weights in `data:fauna/mind.json` `acts`): gift like 0.16, defend 0.15, hunt together 0.15, heed 0.12, push 0.1, kindness 0.08, feed 0.05, ride 0.018 per unit, company 0.006; touch adds familiarity 0.2, spar 0.3, tag 0.25. The wiki restates the player rules: the asked act gives full credit, others half, repeats diminish; thrown food half; treat ×2; live prey on a lead ×2 (wiki:taming-dragons). Hold-to-touch accumulates while use is held with gaps ≤ 12 ticks; brushing plays a brush stroke every 10 ticks (`TamingInteractionHandler.java:30-121`). A dragon refuses food unless it is begging at you or tame (`FeedingInteractionHandler.java:27-34`); the disliked food triggers a refusal telegraph and a book line (`DragonBase.java:339-346`); disliked food dropped within 3 blocks also triggers it (`DragonBase.java:433-443`). Weapons in hand break calm; crouching lowers threat; trapping a dragon stops progress (MR 1.4.1; wiki:taming-dragons).

**Bucking QTE (mount stage).** At Familiar, use empty-handed (no saddle). A circle arena: the dragon shoves a cursor; the player taps movement keys (impulse 0.13) to keep it near the centre. Tame bar fills 0.0067/tick inside radius 0.35 (≈ 7.5 s) and 0.0027/tick outside; soul bar drains 0.0027/tick, 0.0053 at the rim; fierce dragons periodically "skew": the cursor is yanked and a key letter flashes; 5 presses recover; skew gap 120 → 40 ticks with fierceness ≥ 1/3; shove and jitter rise with fierceness; tap assist halves fierceness and auto-taps every 2 ticks (`fauna: qte/QteTuning.java:5-63`; `BuckingQteSkin.java:57-152`). 1 to 3 rounds; thrown riders keep progress (wiki:taming-dragons). Unrideable species tame at Familiar.

**Escape QTE (grabbed).** When a dragon grabs a player (PvP servers only, config), an arrow sequence of length max(3, round((3 + 2 × weight index) × size)) appears; a mistake shakes the row (`fauna: chassis/component/GripComponent.java:477-489`; `BreakFreeQteSkin.java:18-52`).

**After taming.** Obedience is engine-side (bond, temper, mood); staff orders skip it (wiki). Bond rises from feeding, gifts, petting (hold use), tag, shearing (1-2 scales, 28-36 shears durability, 6,000-12,000 tick cooldown, `ShearingComponent.java:39-57`), riding, company; bond never drops (wiki:commanding-and-bonding). Two tamed dragons in sight of each other while seated slowly make peace, also through glass (`assets:book/rider_manual.json` peace page). Petting tamed dragons: hold use (MR 1.4.1). Terror perch: use empty-handed on an owned Terror (wiki:terrible-terror).

**Inventory and gear.** Saddle slot (vanilla saddle, owner only), chest slot (vanilla chest, owner, bond ≥ 5), 15 pack slots shown only with a chest (`SaddleInteractionHandler.java:26-35`; `DragonInventoryMenu.java:45-70`). Open with G while riding, or sneak + book on the dragon. No dragon armour, no custom saddle item; a saddle model per species is in the packed assets (`CompiledFolders.java:7, 19-21`).

**Riding** (manual, `assets:book/rider_manual.json`; keys `KeyBindings.java:13-22`). Ground: WASD, Ctrl run (toggle default), Space take off, R dismount (twice in air), G inventory. Air: mouse steers, W/S throttle, double-tap W cruise, Space boost (stamina), Ctrl brake, A/D strafe, double-tap A/D dodge (6 blocks, 12 stamina, 14 ticks, `data:fauna/physics.json` `ride`), hold Shift dive, hold RMB free look / lock on (bond 6), fly low over open ground to land. Water: steer, throttle, Shift under (Nightmare only dives), Space boost, Space at surface takes off. Fight: LMB breath or bite, C special, hold X grab. Milestones fire on first takeoff, dodge, breath (`DragonBase.java:445-461, 566-573`). Stamina 60-80 (Gronckle) to 100-120 (Skrill) (wiki:flying-riding-controls).

**Incapacitation.** With the common option on (default), a tamed dragon at low health collapses and recovers instead of dying (`ModCommonConfig.java:62-67`; `DragonBase.java:719-727`); the book shows "It lies where it fell" and mend time (`lang:book.bookofdragons.injury.*`).

**Ownership actions from the book** (owner, within 12 blocks): Release (drops saddle and packs, returns to wild), Give to a player within 20 blocks in the same world, Rename (24 chars, formatting stripped, any distance), Open inventory (`ReleaseDragonMessage.java:29-48`; `GiveDragonMessage.java:32-56`; `RenameDragonMessage.java:34-63`).

**Multiplayer facts in code**
- Owner-only: saddle, chest, shears, book page/inventory, whistle bind, staff bind and command (`SaddleInteractionHandler.java:25-31`; `ShearingInteractionHandler.java:15-16`; `BookOfDragonsItem.java:35`; `DragonWhistleItem.java:70-89`; `RattlestaffItem.java:345-363, 396`).
- Only the owner flies; others ride on the ground (wiki:flying-riding-controls; engine).
- Grab of players only where the server allows PvP and `grabPlayers` is on (`ModCommonConfig.java:49-50`).
- Knowledge, notes, pins and the Drifter schedule are per player (`DragonDiscoveryData.java:26-40`; `DrifterSpawnHandler.java:31-33`); ask readings per player (`AskReading.java:30`); taming relation per player (wiki).
- Paint marks per painter, 32 per player; the owner's paint is not tracked (`PaintMarks.java:15`; `PaintComponent.java:72`).
- Commands: `/dragonbook fill` and `/geneshuffle` need permission 2 (`BookFill.java:32`; `GeneShuffle.java:38`); `/riderpose` is a client command with no gate (`RiderPoseCommand.java:31-46`).
- FAUNA 1.2: owners "vouch" for introduced entities, socialisation made more forgiving "to facilitate multiplayer play" (MRF 1.2).

---

## 6. Book, HUD, screens, QTE

**Book structure** (`BookManager.java:85-149`): Index (title, intro, contents: classes, My Dragons, Rider's Manual, Tracked Dragons; "Aa" font toggle) → Rider's Manual (8 pages, two per spread: ground, air, water, fight, taming, keeping, staff, peace) → per class in order Stoker, Boulder, Sharp, Tracker, Tidal, Mystery, Strike: for each species an identity spread, a nature spread (with deviant pages if seen), notes spreads → My Dragons lists (10 per spread) → Tracked lists (10 per spread) → for an opened owned dragon: main page, relations page, notes. Side ribbons per class show completion and use 6 dye shades for 0-100 % (`ClassProgress.java:76-78`; `BookTabs.java:25-286`). Red "new" marks on changed pages (option). Opening the book on an owned dragon jumps to its page.

**Species identity spread** (`DragonSpeciesSpread.java`): left: class banner, portrait (shown tamed variant after taming), weight word (Feather…Titanic), description (wild text, then tamed text after taming), stat grades S-D for six stats, "% known"; right: diet panel (staple, favourite, treat, dislikes, hunts) and habitat panel (regions, conditions such as "under a new moon", "after day %s", colony size). Before meeting: rumour text ("Hunters say…"), stats as "?"; at tier 1 statements are hedged ("It seems to eat…"); at tier 2 (≥ 75 %) plain statements, full habitat conditions, stat grades and the taming feelings matrix ("It craves / hates …") (`SpeciesFacts.java:153-1010`; `lang:book.bookofdragons.journal.*`; wiki:book-of-dragons).

**Nature spread** (`SpeciesPagesSpread.java`): six trait bars/radar (aggression, bravery, dominance, energy, nerves, sympathy, with tips), temperament text (to people, own kind, territory size), taming road ("It warms to you when you …"), notes.

**My Dragons page** (`DragonPageSpread.java`): portrait, rolled stats, compass direction and distance or "kept in a whistle", "in another world", needs (health, food, stamina, rest, injured/wounds with mend days and stat penalty), bond (hover: "x of 1000, level y"; list of unlocks), temperament (only from bond 3: "Bond further to understand your dragon better!"), rename, give, release, open. **Relations page** (`DragonRelationsSpread.java`): who it has met, grouped In Mind Now / Short-Term / Long-Term, with like, fear, anger, familiarity bars (red notch = current value) and relation word (Packmate, Playmate, Rival, Prey, Afraid, Uneasy, Hostile, Neutral). **Tracked page** (`PaintedListSpread.java`): painted wild dragons, paint colour, fresh/fading/almost gone, time left, compass, pin, remove.

**Strip (HUD toast)**: one parchment strip at top-centre, 7 s per line, 2 lines, slides 350 ms; carries asks, stage changes, refusals, "sated", wound and paint messages, staff and whistle replies (`BookStrip.java:22-32`; `ModClientConfig.java:186`).

**Pinned HUD**: up to 6 pinned dragons (tamed or tracked), rows 112×30 at top-right, name or species, paint splat colour, distance in metres; updated by server each level tick (`PinnedHud.java:26-126`; `DragonDiscoveryData.java:40`; `PinnedPlacesMessage`). Pinning in the book.

**Rider HUD**: replaces vanilla hearts/food/armour/XP while riding; dragon hearts (10 hp per icon, rows of 10) and food (100 max, 10 per icon) at vanilla positions; primary attack slot shows fuel recharge or fire cooldown; secondary slot shows cooldown sweep and charges; stamina bar; third-person reticle; lock marker 20 px (`RiderHud.java:26-256`).

**HUD layout**: pinned list, strip and bucking frame each have anchor X/Y (0-1) and pixel offsets in client config; a "Move HUD Elements" screen drags them (`ModClientConfig.java:185-187, 345-350`; `HudPlacesScreen`). Reticle: shape (cross, dot, circle, ring+dot, brackets, chevron, or custom texture), colour, size 4-48, opacity (`ModClientConfig.java:184, 396-402`).

**Command wheel**: three columns Stay, Follow, Free; each card flips to its modifier (e.g., Follow default vs trail; Stay rest vs guard); current stance glows (`CommandWheelScreen.java:15-191`).

**QTE screens**: bucking frame at 2/3 screen width, centred vertically: tame bar on top, soul bar below, circular arena with a shaking cursor, flashing key letter and 5 pips during a skew (`BuckingQteSkin.java:120-151`). Break-free: a row of arrow boxes below centre; pressed ones turn gold; a mistake turns the row red and shakes it (`BreakFreeQteSkin.java:18-52`).

**Rider pose screen** (`/riderpose` while riding, third person): bone list, rotation/position sliders, mirror, channels with expressions, kick test, save to `<species>.json`, reload (`RiderPoseScreen.java:59-273`). This is an authoring tool shipped to players (inferred: the save writes a file in the game folder; not verified).

**Dragon inventory screen**: saddle and chest slots left, 5×3 pack grid shown with chest, dragon portrait follows the mouse (`DragonInventoryMenu.java:45-70`; `DragonInventoryScreen`).

---

## 7. Config

**Common** (`ModCommonConfig.java:28-99`; server values rule hosted worlds):

| Option | Default | Effect |
| --- | --- | --- |
| `common.qteTapAssist` | false | Hold a direction instead of tapping in QTEs; lowers fierceness |
| `griefing.dragonsSetFire` | false | Attacks/abilities may set fire; also needs mobGriefing; only forbids |
| `griefing.dragonsBreakBlocks` | false | Explosive impacts may break blocks; also needs mobGriefing |
| `grabbing.grabPlayers` | true | Grip may take players (PvP only) |
| `creatures.strangerReaction` | 1.0 (0-1) | Share of normal fear/dislike/attack toward other mods' creatures that are not after the dragon |
| `tames.incapacitation` | true | Tamed dragons collapse and recover instead of dying |
| `livingwind.enabled` | true | Living Wind affects dragons and breath |
| `livingwind.fullStrength` | 1.15 (0.1-3) | Wind strength that counts in full |
| `livingwind.taper` | 2.0 (0-5) | Softening of light winds |
| `livingwind.flight / lean / sway / membranes / attacks` | 1.0 each (0-2) | Flight drift, body lean, tail sway, membrane flutter, breath drift |

**Client** (`ModClientConfig.java:55-190`):

| Option | Default | Effect |
| --- | --- | --- |
| `sprintMode` | TOGGLE | Hold or toggle the dragon sprint key |
| `cameraRollEnabled` | true | Camera banks with the dragon |
| `thirdPersonDistance` | 8.0 (4-100) | Riding camera distance |
| `firstPersonFovOffset` | 0 (−50-50) | First-person FOV offset |
| `barrelRollEnabled` ("3D Flight Mode") | true | A/D roll vs yaw with auto bank |
| `speedFovEffectEnabled` / `Strength` | true / 1.0 (0-10) | FOV widens with speed |
| `dragonMouseSensitivity` | 1.0 (0.1-10) | Flight mouse sensitivity |
| `ridingCameraPerspective` | THIRD_PERSON | View on mount |
| `rememberLastCameraPerspective` | false | Keep last view |
| `dragonCameraLooseFollow` ("Cinematic Camera") | true | Loose chase camera in 3D flight |
| `cinematicRotStiffness / RotDamping / PosStiffness / PosDamping` | 30 / 15 / 30 / 15 | Spring tuning |
| `cinematicRotLooseness / PosLoosenessLateral / PosLoosenessForward` | 0.5 / 0.5 / 0.125 | Lag shares |
| `readableBookFont` | false | Upright letters in the book |
| `bookNewMarks` | true | Red marks on new content |
| `askPopups` | true | Show ask readings |
| `askRepeatSeconds` | 10 (0-120) | Re-show delay for the same ask |
| `proceduralRigEnabled` | true | Tail/neck physics, body tilt, leg reach |
| `turbulenceEnabled` / `Strength` | true / 1.0 (0-3) | Camera shake in fast flight |
| `speedLinesEnabled` | true | Air streaks at speed |
| `plushSoundsEnabled` | true | Plush squeaks |
| `viewSwingSeconds` | 0.5 (0.1-3) | Camera swing time into/out of free look |
| `playerReticle.*` | shown, chevron, #FFFFFF, 9, 1.0 | Third-person crosshair |
| `pinnedDragons.*` | anchor (1.0, 0.0), offset (−4, 4) | Pinned list position |
| `bookStrip.*` | anchor (0.5, 0.0), offset (0, 6) | Strip position |
| `buckingGame.*` | anchor (0.667, 0.5), offset (0, 0) | Bucking frame position |
| `nbdDragons` | empty list | Species drawn in the "NBD" style |

All are editable in one in-game screen (`DragonConfigScreen`). Fault: before the config loads, the fire and block-break getters fall back to true, not to the false defaults (`ModCommonConfig.java:102-115`).

---

## 8. Species assembly: code against data

**Code per species** (all four parts needed):
- An entity class of 41-155 lines: profile flags (fly, ride, perch, swim/dive/climb), components ("jaws and breath" = melee + ranged handler), secondary ability, type, scale item (`DeadlynadderEntity.java:25-31`; `MonstrousnightmareEntity.java:40-46`). Seven of ten are pure boilerplate; Gronckle (iron), Skrill (shield hook), Nightmare (immolation flag), Night Fury (dive, lightning immunity), Stinger (call layering) add behaviour.
- A 12-line renderer.
- Registry lines spread over ~10 files: `ModEntities` (type, size), `ModItems` (spawn egg, scales), `ModBlocks` (scale block), `ModEvents` (attributes, spawn placement), `BookOfDragons` (renderer), `DragonType` (enum), `DragonNatures` (nature), `ScaleDecorationModule` (scale switch), `JourneyMapIcons` (name map, optional).
- Optional: a secondary ability class (89-211 lines).

**Data per species** (no code change): `fauna/species` (senses, movement, social, traits, drives, relations, taming ladder, foods, hoard, body, channel; ~7 KB), `fauna/genetics` (stat ranges + colour/structure loci pools; 11-33 KB), `fauna/melee`, `fauna/sounds`, `attacks/<breath>`, `spawn/<species>` (where/when/special/deviants), `loot_table/entities`, optional `fauna/wounds`, `fauna/variants`, `plush/`, nametag skins (`assets:nametags/`), `assets:animation_bindings/<species>.json` (extends `templates/dragon.json`, params, layers, controllers), `assets:rider_poses/<species>.json` (seat bone, offsets, pose), lang (~15-30 lines), advancement criteria in 5 files, Xaero icon definition, 21-124 genetic texture layers (`_binary_file_list.txt`), model/rig inside the packed core.

**Ratio.** About 55-70 lines of hand Java per plain species against ~40-70 KB of JSON and 20-120 textures. Adding a deviant needs only data (`fauna/variants` + a `deviants` block in the spawn file). Players can add genetic packs from a `BODGeneticsPacks` folder (`ModEvents.java:59-90`). Book text is generated from the same data (foods, stages, relations, spawn conditions), so a new species fills its book entry with no book code (`SpeciesFacts.java`; `Lore.java:56-73`). Hidden costs: the class list, plush recipes and advancement criteria are hand-listed per species.

---

## 9. Version history and lessons

Only 1.4, 1.4.1, 1.4.2 have changelog text; older versions were deleted from Modrinth and CurseForge (CF). Project published on Modrinth 2025-12-25 (MR).

| Version | Date | Added | Changed | Fixed |
| --- | --- | --- | --- | --- |
| 1.0-1.11 | before 2026 (unverified) | Skrill with three variants, Lightning Shield (1.1) | item re-sprite (1.11) | server compat (1.11) (CF, search hints only) |
| 1.2 | unknown (unverified) | accessibility options, in-game config | | pathfinding, camera shake (CF hints) |
| 1.3 / 1.31 | 1.31 ≈ 2026-04-03 (unverified) | beta 3D flight (off), data-driven genetics, genetic packs loader, Skrill genetics | GeckoLib3 → AzureLib3, start of book rework | texture cache overload, reload crash, Skrill genotype (CF hints) |
| 1.4 | 2026-10-27 | FAUNA AI (senses, memory, relations, personality, territories, wild spawn system, deviants, obedience); 3D flight full release, dodges, drop, cinematic camera, grabbing; ground rework + procedural animation; swimming, Nightmare diving; book rework 2 (font, Rider Manual, My Dragons, notes, progression); Terrible Terror, Speed Stinger; spawn eggs; toys; nametag skins; NeoForge 1.21.1 port | genetics regenerated for Fury, Nadder, Skrill; roosts become claimable homes; new config options; core split into FAUNA library | (MR 1.4) |
| 1.4.1 | 2026-11-07 | bonding system with levels; target assist (bond 6); new taming asks; trapped-dragon reaction; Speed Stinger plush; roost binding via staff; petting; Hobgobbler (wiki); food tags and biome compat for 8+ mods | stats cut: less health, much less armour, less damage; prey food values; spawns less dense; own model format, AzureLib dropped; eggs, breeding and growth stages removed (wiki:dragon-egg) | tiny asset typos; entity duplication with entity-storing mods (mini dragons); wing shading under shaders; water on camera horizon (1.20.1); grabbed players dropped in MP; relations reverting; raycasts loading chunks and tripping the watchdog; rider model clashes (MR 1.4.1) |
| 1.4.2 | 2026-11-18 | Skrill plush; animation smoothing; Living Wind compat; book polish (memory/relations pages, right-click tamed dragon opens profile); paintballs and glow paintballs, pins; HUD repositioning "as a test" | three-layer memory: in mind, short-term (~1 day), long-term (familiarity ≥ 20 %, 100 entries) | short-term memory loss resetting relations; memory flushing from crowds that broke taming and socialising (MR 1.4.2) |
| FAUNA 1.2 | 2026-11-12 | | short/long memory keyed by familiarity; taming socialisation more forgiving for multiplayer | Polytone invisible entities; AMD vertex burst; +33 % server performance (MRF) |

**Lessons**
1. A big-bang release (1.4: AI, flight, animation, book, genetics, port at once) needed a disclaimer telling players not to report AI quirks (MR 1.4) and two follow-ups in three weeks fixing memory and desync. Emergent AI needs readable feedback, or players report it as bugs.
2. Readability was the fix: asks on screen, a strip of book lines, relations pages with bars, "too wary to ask" lines (1.4.1-1.4.2). Players need to see why an animal acts.
3. Balance against vanilla: 1.4.1 cut health, armour and damage "to be in line with vanilla" and thinned spawns (MR 1.4.1). Big-creature mods overshoot first.
4. Content removal breaks saves: eggs and growth stages vanished in 1.4.1 and old eggs were deleted (wiki:dragon-egg); 1.4 regenerated tamed dragons' genetics (MR 1.4).
5. Memory caps matter: crowds flushed dragon memory and broke taming (1.4.2), so memory became layered and capped at 100.
6. Server cost: raycasts loading chunks tripped the watchdog (1.4.1); the engine claims +33 % server speed in 1.2 (MRF).
7. Entity-storing mods (Carry On, mob catchers) duplicated dragons (1.4.1): complex multi-part entities must survive save/load by other mods.
8. Multiplayer desyncs (grabbed players dropped, relations reverting) came late; MP needs early testing.
9. Players lost half-tamed dragons to despawn; paintballs (3-day keep) and "kept once it bonds" were added (1.4.2; wiki:wild-dragon-spawning) (inferred cause).
10. Motion-sickness and accessibility options grew with each version (camera roll, 3D flight off, turbulence, QTE tap assist, upright font) (MR 1.4; config).
11. Dead-end items stay in the game (scalemail, Gronckle Iron, Strike map) and the wiki has to explain they do nothing (wiki:dragon-scales, wiki:dragon-roosts).

---

## 10. Faults and limits

- **No breeding, no eggs, no growth** since 1.4.1: the only source is taming wild adults (`DragonBase.java:306-309`; wiki:dragon-egg). Lang still holds egg, hatching and growth-stage text (`lang:entity.bookofdragons.dragon_egg*`, `book.bookofdragons.stage.*`) (stale).
- **Dead items**: Fireproof Scalemail (tooltip promises fire/lava immunity, does nothing, no use), Gronckle Iron (no use), Strike Roost Map (missing structure tag; always fails) (`FireproofScalemailItem.java:17-21`; `ModItems.java:66-74`).
- **Bond gate bypass (inferred)**: the chest slot in the inventory menu accepts a chest with no bond check, while the hand path requires bond 5 (`DragonInventoryMenu.java:51-58` vs `SaddleInteractionHandler.java:31`).
- **Inventory open while riding is not owner-checked**: any passenger of the dragon may open its inventory (`OpenDragonGUIMessage.java:26`) (inferred risk on servers, since others may ride on the ground per wiki).
- **Costly lookups**: opening an inventory from the book scans every entity in the level (`OpenDragonGUIFromBookMessage.java:30-37`); discovery checks run per dragon tick across all players (`DragonDiscoveryEventHandler.java:36-46`); whistle and rename search all levels (`WhistleStable.java:215-222`; `RenameDragonMessage.java:40-44`).
- **Whistle relocation** saves the entity, removes it and re-adds it; on failure it stores it again (`WhistleStable.java:135-178`). A dragon "kept in a whistle" exists only as saved NBT in world data until called (inferred: a mod that reads the world will not see it).
- **Legacy taming ritual**: flags exist and a tick handler fails any awaiting ritual at once (`TamingComponent.java:22-47`) (dead legacy path, inferred).
- **Config fallback** returns true for fire and block damage before config load (`ModCommonConfig.java:102-115`).
- **Developer tools shipped**: `/riderpose` with save (client, ungated) (`RiderPoseCommand.java:31-46`); debug tame stick in the creative tab (`ModCreativeModeTabs`); unused: `DevTools.crucible`, `attacks/wd_rings.json`, Tidal class, DEATHGRIPPER, `bond.unlock.gate.fins` text with no species gate.
- **Roost chests**: loot tables exist but the wiki says roosts have no loot (data vs observed behaviour unresolved).
- **Data gaps**: health and armour per stat are engine maths; the wiki's numbers are the only player-facing source.
- **Limits by design**: whistle only outdoors in the Overworld; only owners fly; three species cannot be ridden; one deviant; one wound (Night Fury tail).

---

## 11. Comparison with Nublar

Nublar rules applied: no new dependencies (ideas only); loop is fossil → DNA → egg → paddock; riding later, 3 species (D487); the tablet is the guide device (Unassigned, "not in Beta", BL line 7266, ART line 2209); no home territory (D165, D166); flight later. Searches run in FS, BL, ART before a gap verdict: tablet, guide, guidebook, journal, encyclopedia, notes, paintball, tracker, tracking beacon, whistle, obedience, bond, saddle, QTE, plush, toy, enrichment, favourite/favorite/treat, refuse, hoard/gift, perch/shoulder, transfer/hand over, HUD, accessibility, motion sickness, wound, collapse/incapacitate, memory/relationship.

| Item | What the mod does (cited) | Nublar today | Verdict | Why it matters in game | Nublar package |
| --- | --- | --- | --- | --- | --- |
| Field guide that fills from play | Per-player facts from asks, foods, refusals, gifts, stages, watching; tier 0 rumour, tier 1 hedged, tier 2 at 75 %; plain text from data (`Lore.java:56-236`; `SpeciesFacts.java:153-1010`) | No guide. Tablet is Unassigned, not in Beta, no design (BL 7266; ART 2209). Searched guide/journal/encyclopedia/notes: none | gap in Nublar | Players learn each species' needs and temper by watching, which fits a park keeper; it also explains AI behaviour that would otherwise read as bugs (lesson 1-2) | Unassigned (tablet) |
| Ask reading on look | Look 2 s → strip states what the wild animal wants, with variants by its warning state (`AskReading.java:26-91`; `DragonBase.java:132-191`) | Hover box: name, mood face, worst need icon, 5 ticks, 24 blocks (FS F2.0 line 2143; F2.6 line 3172) | worth adding onto Nublar's version | One line such as "calm, will take food from your hand" turns the hover box into a taming guide with no new screen | F2.6 / F2.0 |
| Multi-act taming ladder | 11 acts per species list, asked act full credit, repeats diminish, bucking at the end (`data:fauna/species/*.json` taming; wiki:taming-dragons) | Trust 100 ÷ tamability gene; +1/min near calm animal; +10 per hand-feed every 2 min while hunger ≤ 75 %; −10/day; stress < 20 (FS F2.6 lines 3167-3192) | mod is far better | Depth of play, but Nublar tames cloned animals as a side system; copying the ladder would outweigh the lab loop. Take one idea: species-specific extra trust acts | F2.6 |
| Favourite, treat, refused food | Per species: favourite ×, treat ×2, one refused food with refusal telegraph and book line (`DragonBase.java:311-375`; wiki:taming-dragons) | Diets per species; a stressed animal refuses food (D497, FS F2.0 line 1704); no favourite or treat (searched favourite/favorite/treat) | worth adding onto Nublar's version | Gives hand-feeding a choice and a discovery; matches feeder and diet work already planned | F2.4 / F2.6 |
| Bond levels that unlock features | 10 levels: orders, whistle range, temper, ability, chest, target assist, scavenging, rescue (`BondUnlocks.java:27-58`) | Trust line then tamed; tame bond breaks under hunger or stress (FS F2.0 line 1696) | does not fit Nublar | Unlocks hang on riding, abilities and packs that Beta does not have (D487) | none (revisit with D487) |
| Orders: stance wheel and group staff | Sneak + use cycles Stay/Follow/Roam; staff: follow, sit, go there, attack, stand down, assign roost; staff skips obedience (`CommandWheelInputHandler.java:36-57`; `RattlestaffItem.java:100-315`) | Follow, stay, defend, go there (D496; FS F2.0 lines 1696, 1705) | Nublar equal or stronger | Single-animal orders exist; a group order item is not planned, and herds already follow leaders | F2.6 |
| Whistle recall with storage | Calls one dragon from anywhere in the Overworld; stores and re-spawns it behind the player (`WhistleStable.java:53-192`) | None (searched whistle) | does not fit Nublar | Teleporting a T. rex out of a paddock breaks the park loop and fence rules (F3.1) | none |
| Paint tracking and pinned HUD | Paintball marks a wild animal, keeps it from despawning 3 days, lists it with compass, pins up to 6 on screen (`data:paint/*.json`; `PinnedHud.java:26-126`) | Tracking beacon not in Beta (ART line 2209); dinosaurs never despawn (FS F2.1 line 2371) | worth adding onto Nublar's version | A pinned compass row for an escaped or chosen animal is the job of the tracking beacon; despawn keep is not needed | Unassigned (tracking beacon) |
| Owned-animal pages | My Dragons: stats, needs, wounds, where, bond, temper, relations, rename, give, release (`DragonPageSpread.java`; `DragonRelationsSpread.java`) | No owned-animal list or remote status; hover box only near the animal (FS F2.0 line 2143) | gap in Nublar | A park manager needs a list of animals with needs and location; fits the tablet | Unassigned (tablet) |
| Wild spawning, roosts, territories | Data-driven wild spawns with caps, regions, weather and moon boosts; roosts keep dragons and raise local odds (`data:spawn_settings.json`; `data:spawn/*.json`) | Cloned only (FS F2.1 line 2371); no home territory (D165, D166) | does not fit Nublar | The Nublar loop starts at fossils | none |
| Trader maps to sites | Six roost maps, 20-60 emeralds + an item, map with red X (`DragonRoostMapItem.java:36-85`; `ModForgeEvents.java:29-56`) | Digsite and species digsite maps within 1,000 blocks from paleontologist, cartographer, wandering trader (FS F4.1 lines 3886-3921) | Nublar equal or stronger | Nublar adds species maps and a range; BoD's Strike map shows the risk of a map with no target | F4.1 |
| Arrival trader on a milestone | Drifter appears at once on "Acquire Hardware", sells the guide for 1 iron (`DrifterSpawnHandler.java:54-70`) | Paleontologist in villages and digsites; no arrival event (FS F4.1 lines 3877-3884) | worth adding onto Nublar's version | A paleontologist visit on the first fossil would point new players to digsites and the lab; F1.12 still needs a no-trade route | F4.1 / F1.12 |
| Discovery advancements | Met, first fact, 75 % one, 75 % all, 100 % all, class set, hidden variant (`data:advancement/`) | Lab chain advancements; three per species: hatched, adult, tamed (D493; FS F1.12 lines 1479-1480, 1528) | worth adding onto Nublar's version | One "species page complete" step would reward observation, once a guide exists | F1.12 (after tablet) |
| Toys and enrichment | Plush toys with physics; dragons play with them; dragon plushes unlock at 100 % entries (`PlushEntity.java:42-125`; `data:advancement/recipes/`) | None (searched plush, toy, enrichment, ball) | gap in Nublar | Paddock enrichment is a park idea and a play outlet for content young (play exists, FS F2.0 line 1693); low priority | F2.0 / F3.x |
| Personality per individual | Six traits rolled in species ranges, shown in book (`data:fauna/species/*.json` traits; `SpeciesPagesSpread.java`) | Genes (aggression, intelligence, etc.) per clone, editable; temperament ratings (FS F2.0 lines 2183-2227) | Nublar equal or stronger | Nublar ties temper to genes the player edits | F2.0 / F1.5 |
| Colours, rare morphs, deviants | Genetic colour pools, rare albino/leucistic; hand-made deviant with its own spawn (`data:fauna/variants/albino_fury.json`) | Hatch roll with albino or melanistic about 5 % (FS F1.9 line 1176); gene editing (F1.5) | Nublar equal or stronger | Deviants depend on wild spawning; not needed | F1.9 / F2.2 |
| Part wounds with gameplay effect | Night Fury tail fin: 6 damage grounds it 2,400 ticks; book shows stat penalty and mend time (`data:fauna/wounds/nightfury.json`; `DragonBase.java:472-507`) | Aimed-hit multipliers per part (FS F2.1 lines 2387-2429); wound overlays are visual only (D485, FS line 2860) | worth adding onto Nublar's version | A leg wound that slows an animal until it heals makes aimed hits and wound art matter in play | F2.1 / F2.3 |
| Collapse instead of death for tames | Config: tamed dragon falls and recovers (`ModCommonConfig.java:62-67`) | Death leaves a carcass (FS F2.1 lines 2431-2438); no collapse (searched collapse, incapacitate) | gap in Nublar | A server switch would protect a lab investment on hard servers; lead decides; fits the D488 switches | F2.6 (server switches) |
| Riding, QTE, rider manual | Bucking QTE, flight controls, stamina, dodges, manual with bound keys (section 5) | Later, 3 species (D487); no design | does not fit Nublar | Not in Beta. Keep for D487: manual shows the player's own keys; motion-sickness switches; only owner controls | Unassigned (D487) |
| Breath and grab | Data-driven breath with fuel; grab by weight class; escape QTE (`data:attacks/`; `GripComponent.java:477-489`) | Dilophosaurus spit (FS F2.6 line 3186) | does not fit Nublar | No fire breathers; grab is not planned | none |
| Stun re-apply immunity | Paralysis leaves 2 × duration immunity; immune tag for bosses (`Paralysis.java:37-72`) | Spit: 4 damage, 30 s blindness (FS F2.6 line 3186); poison gene (F2.7) | worth adding onto Nublar's version | Stops chain-blinding a player by several Dilophosaurus | F2.6 / F2.7 |
| Two-switch griefing | Config and mobGriefing must both allow fire or block damage; each attack also opts in (`ModCommonConfig.java:35-48`) | mobGriefing gates nests (FS F2.5 line 3073); server switches D488 | Nublar equal or stronger | Same idea; the BoD fault (true before config load) is a lesson for Nublar's defaults | F2.5 |
| Reaction to other mods' creatures | One server number scales reactions to modded mobs (`ModCommonConfig.java:52-60`) | Not in plan (searched config entries) | worth adding onto Nublar's version | One damping value protects modpacks without compat testing; config only | F2.0 config |
| Movable HUD and reticle | Anchor + offset per HUD element; drag screen; reticle style (`ModClientConfig.java:184-187, 345-402`) | Hover box with a client hide switch (FS F1.10 line 1414); no movable HUD | worth adding onto Nublar's version | Hover boxes and later vehicle HUD collide with other mods' HUDs; anchor + offset is cheap | F1.10 / F2.0 |
| Accessibility switches | QTE tap assist, upright font, camera roll, turbulence, speed lines (`ModCommonConfig.java:29-33`; `ModClientConfig.java:56-183`) | Screen shake scaled by vanilla Distortion Effects (D396, BL line 4386) | Nublar equal or stronger | Nublar reuses the vanilla setting; more switches only matter with riding | F2.3 |
| Give and release a tamed animal | Owner gives to a player within 20 blocks or releases to the wild (`GiveDragonMessage.java:32-56`; `ReleaseDragonMessage.java:29-48`) | Not in plan (searched transfer, hand over, give) | gap in Nublar | Shared parks on servers need hand-over of animals between players | F2.6 |
| Relationship memory shown to player | In mind / short / long memory with like, fear, anger, familiarity per individual (`DragonRelationsSpread.java`; MR 1.4.2) | Trust per player; place memory of danger 1 day (FS F2.0 line 1801) | mod is far better | Engine scope (audit 01); Nublar keeps simpler trust; no action unless the tablet shows trust | F2.6 |
| Shearing and animal products | Shears give 1-2 scales every 5-10 min and raise bond; Gronckle makes iron (`ShearingComponent.java:39-57`; `GronckleIronRecipe.java:5-11`) | Live syringe draw 25-50 % DNA (FS F2.7 lines 3271-3277) | Nublar equal or stronger | Nublar's product has a use in the loop; BoD's iron and scalemail are dead ends (lesson 11) | F2.7 |
| Data-driven species | Species, genetics, spawn, sounds, melee, attacks, wounds in JSON; book text from data (section 8) | Species data codec in code (graphify: `SpeciesData`); per-species data JSON rule (BL Global constraints, see 00_nublar_baseline.md) | Nublar equal or stronger | Both put species in data; BoD shows guide text can be generated from that data | F2.1 |
