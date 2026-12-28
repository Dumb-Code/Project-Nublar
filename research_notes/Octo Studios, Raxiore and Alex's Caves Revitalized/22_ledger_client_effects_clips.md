# Ledger: client, effects, sound, configuration, build and clips

Every row of `03_reanimal_client_items_data.md` (RC1 to RC191), `04_octolib_perception_immersiveui.md` (OL1 to OL190) and the findings AN1 to AN17 and the fault paragraph of `14_animation_clips.md`, one line each, in catalogue order.

- `J` = `common/src/main/java/net/dumbcode/projectnublar`. "backlog n" = line n of `docs/plan/engineering-backlog.md`. `F`, `D`, `BH`, `BD` and "audit" numbers are the plan's own.
- A verdict is on merit. Where a decision of the lead rules an idea out, the cell names the decision.
- For a FAULT row, the "Nublar today" cell says whether Nublar has the same class of fault.
- The designs B1 to B7 are in `32_designs_client.md`.

| Row | Verdict | Why, in game terms (short) | Nublar today | Goes to |
|---|---|---|---|---|
| RC1 | IMPROVE | Coloured light on the ground round a source looks good at night, but the colour of every vertex costs meshing time and 8 mixins. Nublar can lay a coloured light picture on the block tops instead | `J/client/vehicle/GroundLight.java:37` already draws the red shine of the brake lights with no shader; D491 says "not now" | Lead question 6 (D491); no code before an answer |
| RC2 | SAME | Look again only when a source moved or changed | `J/client/vehicle/HeadlightField.java:48` keeps its cells until the beam moves | - |
| RC3 | FAULT | Up to 64 chunk sections are built again 4 times a second per moving source. Nublar has no such class of cost: its light picture is drawn over the finished terrain | `J/client/vehicle/GroundLight.java:37` | - |
| RC4 | POOR FIT | Only needed by a flood of coloured light | Nublar has no colour flood | - |
| RC5 | POOR FIT | Same reason: a filter for tinting while meshing | none needed | - |
| RC6 | SAME | A finished, unchangeable copy goes to the other threads | `J/client/renderer/DinosaurRenderer.java:82-84` (pose threads read tickets only) | - |
| RC7 | POOR FIT | Light that stops at walls. Scent and hearing in the plan use distance and walls already; a flood per event costs more | BD-33 loaded-line test, backlog 4809 | - |
| RC8 | POOR FIT | Corner sampling for vertex tint only | none needed | - |
| RC9 | POOR FIT | Formula of the vertex tint. The idea "colour vanishes under strong light" is right for a flash | `J/client/vehicle/GroundLight.java:54` has a share for shader packs | Lead question 6 |
| RC10 | POOR FIT | Copy of the light map on the processor, only for vertex tint | none needed | - |
| RC11 | POOR FIT | Guard of the vertex tint | none needed | - |
| RC12 | SAME | A lamp keeps its own colour | Glow masks are drawn full-bright (D355, backlog 85) | - |
| RC13 | POOR FIT | Sampling points of the tint | none needed | - |
| RC14 | POOR FIT | Two more mixins into the block and fluid renderer for a colour effect; the plan keeps mixins few | D355 | - |
| RC15 | POOR FIT | Five more hooks. A flash that also tints animals can use the vertex colour that the mod's own renderer sets | `J/client/renderer/DinosaurRenderer.java:86` | - |
| RC16 | POOR FIT | Mixins into Sodium break at each Sodium update | BH.2 proves Sodium with no mixin into it, backlog 11020 | - |
| RC17 | POOR FIT | Same for Fabric's own renderer | as RC16 | - |
| RC18 | SAME | Client state is cleared when the level changes | `J/client/machine/WorkLoops.java` `selectLevel`; `J/time/ClientClock.java:55` | - |
| RC19 | POOR FIT | 16 light colours for a toy. Machine lamps take their colour from the machine's own art | GUI and glow rules, D355 | - |
| RC20 | IMPROVE | A soft halo round a lamp. Nublar draws one for tail lights; the glowing amber or the eyes in the dark could use the same picture | `J/client/vehicle/TailHalo.java:22`; eyeshine in `J/client/renderer/DinoGlowLayer.java:24` | F2.4 eyeshine: only if the lead wants a halo round the eyes (not asked: D355 paints halos into the texture) |
| RC21 | SAME | Smooth halo texture. Nublar makes its picture in code | `J/client/vehicle/LightPicture.java:87` | - |
| RC22 | SAME | A young animal gets a smaller glow: Nublar's glow is on the texture of the bone, so it scales with the animal | `J/client/renderer/DinoGlowLayer.java:24` | - |
| RC23 | POOR FIT | Rod of light for an item Nublar does not have | none | - |
| RC24 | POOR FIT | Layers of glow for a jellyfish | no such animal; R07 Mosasaurus may ask again | - |
| RC25 | IMPROVE | Glow that breathes with no new texture. Good for the bioluminescence gene | F2.20 bioluminescence and glow marks, `DinoGlowLayer.java:24`, backlog 7790 | F2.20: brightness × (0.6 + 0.4 × slow sine), phase from the animal's id |
| RC26 | SAME | Full-bright model part | D355, backlog 85 | - |
| RC27 | SAME | All values go into tickets first | `DinosaurRenderer.java:198-223` | - |
| RC28 | SAME | One hook for each kind of change | `DinosaurRenderer.java:200-454` | - |
| RC29 | IMPROVE | One shared head look. The plan's look adds to the clip pose and is better than overwriting; the body share is missing | F2.11 head look, backlog 5978-6159 | Design B3 |
| RC30 | SAME | Head look stops while an action moves the head | F2.11 roar and strike suppression | - |
| RC31 | SAME | Small look limits for a long jaw | F2.11 limits per species | - |
| RC32 | SAME | A swimmer pitches and rolls | F2.10 swim, D1072 swim roll | - |
| RC33 | SAME | Whole body tilts with the swim direction | F2.10, D742 | - |
| RC34 | IMPROVE | Neck reaches forward in a run, mixed in by speed. Small and cheap for the Gallimimus | Its run clip sets the neck pose; no code share in F2.11 | F2.11: only if the run clip looks stiff in playtest; no design |
| RC35 | IMPROVE | Banking on one bone: the same way gives turn lean | D337 (lean after Beta), backlog 5999 | Design B2 |
| RC36 | POOR FIT | Climbing animals on walls; no species climbs | no such mechanic | - |
| RC37 | POOR FIT | Rolling ball animal | none | - |
| RC38 | POOR FIT | Insects that land on walls | Insects are only a candidate in the unassigned list | - |
| RC39 | POOR FIT | Stranded jellyfish. A stranded Mosasaurus needs its own look | R07 | - |
| RC40 | SAME | Effect starts at a bone of the drawn pose | F2.14 effects at bone places (D339, D343, D500) | - |
| RC41 | SAME | Thing carried at the nose bone | F2.13 carried food (D760), backlog 6541 | - |
| RC42 | SAME | Shows a stored item on the body | F2.13 D760; R04 tame carries items | - |
| RC43 | TAKE | Any food, also from other mods, fits the mouth because its real size is measured. The plan's fixed 0.5 makes a T. rex carry a crumb and a Dilophosaurus a plank | D760 `food_carry.item_scale` 0.5, backlog 6541 | Set the item size per species by hand; measuring each item was tried and dropped (B5) |
| RC44 | SAME | Saddle as its own small model on one bone | R05 riding; also `J/client/vehicle` part models | - |
| RC45 | NUBLAR BETTER | 4 draw passes for 4 colours. Nublar bakes all layers into one texture and draws once | `J/client/renderer/bake/SkinBaker.java:41` | - |
| RC46 | POOR FIT | Own baby models. Lead: the adult scales down | feature-specs 2405, 2472 | - |
| RC47 | NUBLAR BETTER | Colour by file number. Nublar has skin sets with free colours | `J/client/model/SkinLooks.java:73` | - |
| RC48 | SAME | Skin and age survive a transport | F4.5 cages keep the animal, backlog 10621 | - |
| RC49 | SAME | Reference: 13 cubes per animal. Nublar's animals have far more, and draw in one pass | F2.4 | - |
| RC50 | SAME | A young one without its own clips takes the adult's | One clip file per species, `J/entity/dinosaur/animation/ModelClips.java`; hatchling run rule audit 229 | - |
| RC51 | SAME | Cheapest draw type per layer | F2.4 one cutout pass | - |
| RC52 | IMPROVE | The shadow of a lying animal is as round and as small as that of a standing one | `DinosaurRenderer.java:194`: radius × size only | F2.4: radius × 1.25 while it rests or sleeps, eased over 10 ticks; no design needed |
| RC53 | POOR FIT | Flat quad for spit. The lead chose a ragged glob for the spit | D504, backlog 8680 | - |
| RC54 | IMPROVE | A ball that squashes on impact, for the later play ball | D737 waits for the ball art | F2.22 later item; note only |
| RC55 | SAME | Carried thing turns with the head | D760, D500 | - |
| RC56 | SAME | A stuck thing can be hit on the moving animal | F2.16 stuck arrows on the bone (D764) | - |
| RC57 | SAME | Riders do not block the first-person view | Vanilla hides the camera's own body; R05 has one rider | - |
| RC58 | POOR FIT | Tumbling glow stick | no such item | - |
| RC59 | TAKE | Birds that rest on a sauropod make the park feel alive, and the player sees at a glance that the giant is calm | nothing in code or plan (searched parrot, bird, perch, oxpecker) | Design A8 |
| RC60 | TAKE | Good list of hosts: calm, big, slow, not wet, not hurt | as RC59 | Design A8 |
| RC61 | IMPROVE | A perch that survives a reload. As a passenger, vanilla saves and syncs it with no code | vanilla `Entity.startRiding` | Design A8 |
| RC62 | TAKE | The bird flies there first and sits second | as RC59 | Design A8 |
| RC63 | POOR FIT | The server asks a client where the back is. Nublar knows the back height from its model numbers | back heights measured for B7 | Design A8 (server only) |
| RC64 | POOR FIT | Checks for that client answer: not needed with no answer | packet rules, backlog Global constraints (audit 151) | - |
| RC65 | POOR FIT | Copies the whole host model each frame for one bird | the bake of F2.5 gives bone places | - |
| RC66 | SAME | See-through pixels are not solid | F2.16 opaque-texel rule for wounds | - |
| RC67 | POOR FIT | Foot size from the model for a bird of half a block: not visible | B7 uses one point | - |
| RC68 | POOR FIT | 15-axis box test for the same purpose | F2.6 parts are boxes | - |
| RC69 | IMPROVE | Several birds spread out over the back | as RC59 | Design A8 |
| RC70 | SAME | A band before a new report | `J/client/renderer/detail/DetailBands.java:8`, D803 | - |
| RC71 | POOR FIT | Follows one animated cube. The back of a calm giant moves by a few pixels | F2.8 holds the torso boxes still (audit 181) | - |
| RC72 | POOR FIT | Clean pixel ring on impact. The lead found that clean rings read as a special attack | D502; body-impact dust D404 does the job | - |
| RC73 | SAME | Size travels with the particle | `J/particle/DustPuffOptions.java:21` | - |
| RC74 | SAME | Ground marks that fade and go when the block goes | tyre marks in `J/client/vehicle/VehicleEffects.java:31`; footprints F2.14 (audit 95, 746) | - |
| RC75 | IMPROVE | 3 to 5 splats scatter round a hit, only on top faces. Good for blood drops and the spit splash | F2.14 blood, D504 round splash | F2.14: 3 to 5 drops, 0.12 to 0.5 blocks from the hit, 0.004 blocks apart in height |
| RC76 | SAME | Loop whose loudness and pitch follow speed | `J/client/vehicle/EngineSound.java:11`, `J/client/machine/WorkLoopSound.java:8`; wing beats of R08 can use it | - |
| RC77 | SAME | Loop starts on the client with no packet | `J/client/machine/WorkLoops.java`, `J/client/vehicle/VehicleLoop.java:23` | - |
| RC78 | SAME | Idle, hurt and death sound per species, with subtitles | F2.15, D352. Today 7 T. rex subtitle keys have no text (see faults) | - |
| RC79 | SAME | Shared sound file, own subtitle | F2.15 | - |
| RC80 | POOR FIT | Recipe whose colours come from the places of the dyes. Dyeing a machine is a click | D539 `DyeUse` | - |
| RC81 | POOR FIT | REI pages; the lead approved JEI only | D1053 | - |
| RC82 | SAME | JEI shows the exact item asked for | BH.2 JEI pages, backlog 11084 | - |
| RC83 | SAME | Recipe pages also work on a dedicated server | BH.2 acceptance, backlog 11084 | - |
| RC84 | TAKE | On Xaero's minimap a dinosaur shows its own head and not a dot. A few JSON files, no code, no dependency | no line in plan or code (searched Xaero, minimap) | BH.2: one icon definition per species. Needs an approval like D1053, asked as question 7 |
| RC85 | SAME | Time to the next step in Jade | audit 392 fills vanilla's age field, backlog 4320 | - |
| RC86 | NUBLAR BETTER | Light from a held thing with invisible blocks that clean up. Nublar's cells exist only on the client, so nothing is saved and no block changes on the server | `J/client/vehicle/HeadlightField.java:48` | - |
| RC87 | SAME | Tries neighbour cells for the light | `HeadlightField.java:48` | - |
| RC88 | SAME | Eggs crack in 3 stages. Hatching only near dawn does not fit a lab egg with a timer | F1.9, backlog 2972; `J/entity/dinosaur/PlacedEggEntity.java:66` | - |
| RC89 | SAME | Eggs can be stepped on, but not by the parents. Vanilla's turtle egg has the same rule | nest eggs do not move or break under parents, audit 145 (backlog 8556) | - |
| RC90 | POOR FIT | Egg that hatches by chance per random tick; Nublar shows a timer | F1.9 | - |
| RC91 | NUBLAR BETTER | Reuses the turtle egg model. Nublar has an egg model per species | F1.9, backlog 2972 | - |
| RC92 | POOR FIT | Spike floor. Animals meet fences, and a trap for the player's own animals has no use in the loop | F3.2 | - |
| RC93 | POOR FIT | Fake player so that a trap gives player loot. A meat farm by trap weakens the feeder loop | audit 574 guards fake players, backlog 8307 | - |
| RC94 | SAME | Throw strength by hold time | F4.5 dart gun charge | - |
| RC95 | POOR FIT | Glow stick item. Vanilla torches and the headlights do this | F4.3 | - |
| RC96 | POOR FIT | Thrown egg that may hatch. A dinosaur egg is placed with care | F1.9 | - |
| RC97 | IMPROVE | Dart with more drag and drop, so it flies flat for a short way and then falls. The player must get near | F4.5 dart: speed and drop open in the task plan, backlog 10621 | F4.5: drag 0.92 is too strong for a gun; start with drag 0.97 and gravity 0.04 (guess) |
| RC98 | POOR FIT | Dispenser use of every item. Lab items have no thrown use | D786 only covers drops | - |
| RC99 | POOR FIT | Pollen as bone meal | none | - |
| RC100 | SAME | One creative tab in a fixed order | `J/registry/CreativeTabInit.java:36`, F1.12 | - |
| RC101 | SAME | One list feeds tab and other users | `J/registry/ItemInit.java:173` (`MEATS` from `EntityInit.DINOSAURS`) | - |
| RC102 | POOR FIT | Potion that hurts the attacker; no potion in the plan | none | - |
| RC103 | POOR FIT | Cramps. The spit has its own effect | F2.24 | - |
| RC104 | POOR FIT | Slower swimming by an effect; needs a mixin per loader | none | - |
| RC105 | POOR FIT | Potions from animal parts. The parts of a dinosaur feed the lab | F2.20 | - |
| RC106 | SAME | Own damage type and death message | `data/projectnublar/damage_type/vehicle_hit.json`; fence F3.2, backlog 9192 | - |
| RC107 | IMPROVE | Who punches a Triceratops's horns with a bare hand gets hurt. Clear, but the player seldom sees it | F2.21 horn defence is the animal's own strike | Note only: no package |
| RC108 | SAME | Ball with bounce, roll and float; waits for the ball art | D737, backlog 8344 | F2.22 later item: numbers kept here (gravity 0.04, drag 0.99, wall 0.55, ground 0.75) |
| RC109 | SAME | Fast ball does not pass through an animal | as RC108; darts use vanilla's swept hit | F2.22 later item |
| RC110 | SAME | Kick by walking into it | as RC108 | F2.22 later item |
| RC111 | SAME | One synced count starts an effect on every client | `J/entity/dinosaur/animation/OneShotAction.java:11` | - |
| RC112 | SAME | Wobble that dies out | `VehicleView.shakeUp` line 831 dies out by time left | - |
| RC113 | SAME | Aims ahead of a moving player | spit aims ahead, backlog 8694 | - |
| RC114 | SAME | Saves thrower and state | D786 drops know who threw them, backlog 11286 | - |
| RC115 | POOR FIT | White trail behind a ball. Lead likes trails on strikes only | F2.14 air trails | - |
| RC116 | SAME | Play in bouts with a rest between them | F2.22 play of the young | - |
| RC117 | IMPROVE | Play with variety: circle, toss, bring back. For the later ball | F2.22, D737 | F2.22 later item |
| RC118 | SAME | A pause survives a reload | game-time stamps, backlog 77 | - |
| RC119 | SAME | Tame animal fetches a thrown thing | R04 fetch, backlog 11495 and 11538 | - |
| RC120 | POOR FIT | Vanilla dolphins play; not part of the park | none | - |
| RC121 | POOR FIT | Bouncing flare | no such item | - |
| RC122 | IMPROVE | A dart stays in the hide of the sleeping animal and falls off later | F2.16 stuck arrows (D764) | F4.5: use the arrow rule of D764 for the dart; falls when the animal wakes |
| RC123 | POOR FIT | Cosmetic tumble on both sides | no such item | - |
| RC124 | POOR FIT | Walkers kick sticks aside | F2.8 push moves small animals only | - |
| RC125 | SAME | Thrown thing turns back into an item | vanilla arrow pick-up is enough for the dart | - |
| RC126 | FAULT | Every thrown stick is sent to players at the whole view distance. Nublar gives each type its own range | `J/registry/EntityInit.java:52-111` | - |
| RC127 | POOR FIT | Two-tone trail behind a stick | as RC115 | - |
| RC128 | SAME | Box per species | `J/registry/EntityInit.java:52-76`, F2.6 | - |
| RC129 | SAME | Small range for small things | `EntityInit.java:87-111` | - |
| RC130 | SAME | Vanilla animals fear the big ones | D19, F2.21, backlog 8297 | - |
| RC131 | POOR FIT | Polar bear hunts seals; vanilla hunters do not hunt dinosaurs in the plan | F2.18 | - |
| RC132 | SAME | Walks through leaves | `J/entity/dinosaur/LeafShapes.java:28` and `LeavesBlockMixin` | - |
| RC133 | POOR FIT | Animal on a player's head | none | - |
| RC134 | SAME | Rule only for the mod's own animals | Nublar uses its own navigation class and no global mixin | - |
| RC135 | SAME | Cheap danger scan | F2.2 sensors, backlog 160 | - |
| RC136 | POOR FIT | Path search over walls and ceilings | no climbing species | - |
| RC137 | SAME | A search never loads a chunk | `J/entity/dinosaur/ai/util/FenceAwareNavigation.java:144`, `J/entity/dinosaur/ai/NearestBlock.java:93` | - |
| RC138 | SAME | Few new searches | `J/world/SearchAdmission.java:33` | - |
| RC139 | SAME | A tight lead beats the own way | F2.2 leash rule, backlog 4545 | - |
| RC140 | POOR FIT | Crawls on the sea floor | R07 swims | - |
| RC141 | POOR FIT | Turned box on a wall | none | - |
| RC142 | POOR FIT | Random wall walks | none | - |
| RC143 | SAME | Walks to a plant, chews with crumbs, the block is eaten | F2.13 grazing, backlog 6475 | - |
| RC144 | SAME | Swimmer goes back to water; land animals leave deep water | F2.1 climb-out D384, backlog 4215 | - |
| RC145 | SAME | Likes shallow water | D382, D383, backlog 4203 | - |
| RC146 | SAME | Herd stays near known water | F2.2 journeys and `NearestWaterSourceSensor` | - |
| RC147 | IMPROVE | An animal notices an arrow or a dart that flies past it | Plan has hurt panic only, backlog 7438; no line on a near miss | F2.21: a projectile that lands or passes within 3 blocks of an awake animal counts as a startle, once per 60 ticks |
| RC148 | POOR FIT | Natural spawns. Cloning is the only source | backlog 59 | - |
| RC149 | POOR FIT | Spawn weights | backlog 59 | - |
| RC150 | POOR FIT | Spawn ground | backlog 59 | - |
| RC151 | POOR FIT | Spawn on ice | backlog 59 | - |
| RC152 | SAME | Diets that a data pack can change | `J/data/DietReloadListener.java:34`, `data/projectnublar/diet/` | - |
| RC153 | IMPROVE | List of vanilla and common tags for animals. A dinosaur in vanilla's `sensitive_to_...` or a wrong tag changes how other mods treat it | `J/registry/TagInit.java:11`; meat tags D962 | BH.1 test: each species is in the entity tags that the plan names, and in no other |
| RC154 | SAME | Drops cook when the animal burns | D962, backlog 4246 | - |
| RC155 | SAME | Food values | D962: beef and steak values | - |
| RC156 | SAME | Furnace, smoker, campfire | D962, F2.1 | - |
| RC157 | SAME | Parts feed crafting | bone matter and plant matter tags | - |
| RC158 | SAME | Recolour that never wastes a dye | D539 dye click | - |
| RC159 | SAME | Recipes unlock with the key item | `neoforge/.../datagen/ModRecipeProvider.java`, F1.12 | - |
| RC160 | NUBLAR BETTER | No goals for the player. Nublar has a chain of advancements | `neoforge/.../datagen/ModAdvancements.java`, D493 | - |
| RC161 | POOR FIT | Brewing as data exists only from 26.3 | none | - |
| RC162 | SAME | Item look by data | syringe and fossil item definitions in `assets/projectnublar/items` | - |
| RC163 | FAULT | Languages miss up to 109 lines. Nublar has one language, made by datagen | `neoforge/.../datagen/ModLangProvider.java` | - |
| RC164 | SAME | One source tree for both loaders | `build-logic` convention plugins | - |
| RC165 | SAME | Repositories serve only their own groups | `settings.gradle`, `build-logic` | - |
| RC166 | SAME | One place for versions | `gradle.properties` | - |
| RC167 | SAME | Tool versions of the same age | Loom 1.19.3, ModDevGradle 2.0.148 | - |
| RC168 | SAME | Generated files apart from written ones | `common/src/generated/resources` | - |
| RC169 | SAME | Both access files | `projectnublar.accesswidener` and `accesstransformer.cfg`, in step | - |
| RC170 | SAME | Loader differences go in as functions | `J/network/NublarPayloads.java:42`, Architectury | - |
| RC171 | SAME | One class per registry | `J/registry/*` | - |
| RC172 | SAME | Other mods are never needed at run time | D1053; `J/client/renderer/IrisHook.java:33` | - |
| RC173 | FAULT | No limit on light sources. Nublar limits headlights to 2 vehicles and draws none past its range | `HeadlightField.java:48` | - |
| RC174 | FAULT | Each sea vertex is worked out while one source exists. Not in Nublar: no fluid hook | no `FluidRenderer` mixin in either loader | - |
| RC175 | FAULT | Colour leaks through slabs. Not in Nublar: its ground light ends at walls | `J/client/vehicle/LitGround.java:470-492` | - |
| RC176 | FAULT | Wrong look with shader packs. Nublar has a share for them | `GroundLight.java:37` (0.27) | - |
| RC177 | FAULT | A mixin into Sodium that must hit can stop the game at start. Nublar has no mixin into another mod | `fabric/src/main/resources/projectnublar.fabric.mixins.json` | - |
| RC178 | FAULT | Colour kept in three tables. Nublar keeps one per use | `J/client/vehicle/LightPicture.java:31` | - |
| RC179 | FAULT | New texture name on every frame. Nublar has the same small one in two block renderers | `J/client/renderer/CarnivoreFeederRenderer.java:38-40` | Faults section, N5 |
| RC180 | FAULT | Copies the host's model on each frame for a bird. B7 needs no copy | - | - |
| RC181 | FAULT | The server needs a client to place a bird. B7 is server only | - | - |
| RC182 | FAULT | A bad packet number throws. Nublar reads no enum by a raw index | no `values()[n]` on packet data in `J/network` | - |
| RC183 | FAULT | Path test for each plant in range every second. Nublar tries few and remembers failures | BD-33 failed goal skip, backlog 6667; at most 8 cubes, 6812 | - |
| RC184 | FAULT | Works out the price inside the sort. Nublar prices nodes when it makes them | `J/entity/dinosaur/PathCosts.java:28` | - |
| RC185 | FAULT | Sea animals spawn anywhere. Nublar has no spawns | backlog 59 | - |
| RC186 | FAULT | All hatchlings appear on one spot and shove each other. Nublar hatches one egg entity at a time | `J/entity/dinosaur/PlacedEggEntity.java:66`; nest clutch audit 145 | - |
| RC187 | FAULT | Click with a full bag plays a swing and does nothing. Not found in Nublar's pick-ups | `VehicleRadio` uses `placeItemBackInInventory` | - |
| RC188 | FAULT | Keys with spaces show raw text. Nublar's 1,326 keys have no spaces, but 7 sound subtitles have no key | `assets/projectnublar/sounds.json` (`t.rex roar` and 6 more) | Faults section, N4 |
| RC189 | FAULT | 72 files written by hand. Nublar makes them with datagen | `neoforge/.../datagen/` | - |
| RC190 | FAULT | No tests | Unit tests and GameTests on both loaders in CI | - |
| RC191 | FAULT | Old pack format. Nublar's file is right for 26.2 | `pack.mcmeta` min 88, max 107 | - |
| OL1 | POOR FIT | Screen motion on its own thread, 500 times a second. Off the game thread, and it runs while nothing moves | `nublar-gui/.../gui/motion/ExactSpring.java` works out the value in the frame | - |
| OL2 | SAME | A new motion joins safely | one spring per moving part, no shared list | - |
| OL3 | SAME | A finished motion costs nothing | springs rest at their target | - |
| OL4 | POOR FIT | Call back to the game thread; not needed on the game thread | Nublar has no second thread for screens | - |
| OL5 | FAULT | A queue that nobody empties. None found in Nublar | searched queues in `J/world`, `J/client` | - |
| OL6 | IMPROVE | A list of steps, one after the other. Nublar's long sequence, the Synthesis screen, is a table of times and does the same | `J/client/sequencer/screen/SynthesisMotion.java` | - |
| OL7 | POOR FIT | Builder for steps side by side; one screen uses a sequence | as OL6 | - |
| OL8 | SAME | Pulse without end | `J/client/sequencer/screens/GlowPulse.java`, `nublar-gui/.../gui/widget/NextInputGlow.java` | - |
| OL9 | POOR FIT | One speed for a whole motion. The working speed of a machine drives its own motion | `J/client/machine/LoopPitch.java:6` | - |
| OL10 | POOR FIT | Stop, pause and play; no screen needs it | as OL6 | - |
| OL11 | NUBLAR BETTER | Wall clock: motions run on while the game is paused. Nublar's machines follow the game's time | `J/time/ClientClock.java:22` | - |
| OL12 | SAME | An empty motion is reported and not an error | Nublar logs once per cause (`RenderNotices.once`) | - |
| OL13 | FAULT | Finds fields by name with reflection 500 times a second. Not in Nublar | no `getDeclaredField` in `J/client` | - |
| OL14 | NUBLAR BETTER | Starts from the present value. A spring also keeps the present speed, so a changed target gives no kink | `ExactSpring` (D312, D327) | - |
| OL15 | POOR FIT | Relative targets; not needed | as OL14 | - |
| OL16 | SAME | Drives any setter from A to B | `nublar-gui/.../gui/motion/Easing.java` | - |
| OL17 | POOR FIT | Wait step | as OL6 | - |
| OL18 | SAME | A sound at a moment in a sequence | `J/client/sequencer/screen/SynthesisMotionClock.java` | - |
| OL19 | SAME | 11 curves. Nublar keeps the few that its screens use | `nublar-gui/.../gui/motion/Easing.java` | - |
| OL20 | SAME | In, out and both | `Easing.java` | - |
| OL21 | POOR FIT | Motion for any type, with boxed numbers on each step | plain doubles in `ExactSpring` | - |
| OL22 | IMPROVE | A test page that shows all curves. Nublar has a page for the look of the widgets | the concept renders in `tools/concept-render` show motion | - |
| OL23 | POOR FIT | A button that grows under the mouse. Machine screens have fixed pixel art; scaling blurs it | GUI rules, D513 | - |
| OL24 | SAME | Dial that turns with a soft stop | springs, D312 | - |
| OL25 | SAME | Loop of sounds that ends with the screen | `J/client/machine/WorkLoops.java` | - |
| OL26 | POOR FIT | Sparks on a screen. The lead's screens show state by light, not by sparks | D305, D309 to D313 | - |
| OL27 | SAME | 20 steps a second for small things | vanilla particles | - |
| OL28 | SAME | Smooth between ticks | `J/client/vehicle` and `J/client/machine` keep the old and the new value | - |
| OL29 | POOR FIT | Layers for screen sparks | as OL26 | - |
| OL30 | POOR FIT | Particle for screens | as OL26 | - |
| OL31 | IMPROVE | Colour that goes through several stops over a life. Good for breath fog and blood that dries | `J/client/particle/DustPuffParticle.java` fades only its opacity | F2.14: blood drops go from fresh to dark red in 3 stops |
| OL32 | FAULT | One draw call per spark. Nublar draws through vanilla's particle layers | `DustPuffParticle.java` `getLayer` | - |
| OL33 | SAME | Fall, rise, slow down | vanilla `gravity` and `friction`, as in `DustPuffParticle.java` | - |
| OL34 | POOR FIT | Letters of the enchanting table as sparks | as OL26 | - |
| OL35 | SAME | Colour maths | `J/api/gene` and the colour picker of the Edit tab | - |
| OL36 | POOR FIT | Tiled texture by hand; vanilla sprites do it | GUI rules | - |
| OL37 | SAME | Trail for anything with a place | F2.14 air trails (audit 44) | Design B6 |
| OL38 | POOR FIT | Trail on each entity of a type through a mixin. Nublar's trails belong to a strike | F2.14 | - |
| OL39 | POOR FIT | Trail on particles | none | - |
| OL40 | TAKE | The trail lives on until its tail has faded, also when the strike has ended | plan: 6 points, 4 ticks before the hit to 2 after, backlog 6924 | Design B6 |
| OL41 | SAME | Client state cleared on leaving | `WorkLoops`, `ClientClock` | - |
| OL42 | TAKE | Fixed number of points, old ones fall out | plan: 6 points | Design B6 |
| OL43 | TAKE | Up to 3 places per tick, at a least distance. At 20 places a second the tail of a fast swipe is a polygon | plan takes the points of the clip, backlog 6924 | Design B6 |
| OL44 | TAKE | Length is a time, so a slow machine and a fast one show the same arc | as OL43 | Design B6 |
| OL45 | TAKE | A tip that rests adds no points | as OL43 | Design B6 |
| OL46 | TAKE | Round corners by a curve through the points | audit 44 asks for a curved trail and names no way | Design B6 |
| OL47 | IMPROVE | Three blades so the trail shows from each side; 3 times the surface. One strip that faces the camera is cheaper | plan: one strip 0.25 wide | Design B6 |
| OL48 | SAME | Thinner and fainter to the end | audit 44 (narrows) | Design B6 |
| OL49 | IMPROVE | Trail that glows. Air is not bright; the plan's vanilla translucent type is right | backlog 6924 | - |
| OL50 | SAME | One buffer for all | vanilla `SubmitNodeCollector` groups by render type | - |
| OL51 | POOR FIT | Hook that bends the points | none needed | - |
| OL52 | FAULT | Up to 1,000 quads and new lists per trail and frame. B6 has at most 24 quads and no new objects | - | Design B6 |
| OL53 | POOR FIT | Presets for arrows | none | - |
| OL54 | SAME | A widget that shakes and settles | status chip and springs, D309 | - |
| OL55 | SAME | A shake as one thing with a strength and a time | shake rule D324, D395, D490, backlog 6882 | Design B4 |
| OL56 | SAME | Shake comes from a place or an animal | footstep and roar events of the animal | Design B4 |
| OL57 | SAME | Weaker with distance | D395: (1 − distance ÷ range)²; footsteps in a straight line (D490) | Design B4 |
| OL58 | TAKE | A roar swells, holds and fades. The plan's level falls to 0 in about 1 second, but the T. rex roar clip lasts several seconds, so the screen is still while the animal still roars | D324 | Design B4 |
| OL59 | SAME | Smooth between ticks | audit 351 (camera update) | Design B4 |
| OL60 | TAKE | The view turns by where the source is | no direction in the plan, backlog 6882-6891 | Design B4 |
| OL61 | TAKE | The push runs along the line to the source, so the player feels where the giant stands | as OL60 | Design B4 |
| OL62 | NUBLAR BETTER | Shakes add up with no limit. The plan caps the sum softly | audit 37, backlog 6977 | Design B4 |
| OL63 | POOR FIT | Wider view at a loud sound; it makes some players sick and hides the animal | D396 uses the Distortion Effects setting | - |
| OL64 | TAKE | One place per source: a new step of the same animal replaces its old one | plan has one level for all | Design B4 |
| OL65 | IMPROVE | Rumble as long as a stampede runs | footsteps of a herd add up, audit 37 | Design B4 |
| OL66 | POOR FIT | Shake for any sound by its name. Nublar has the real footstep and roar of the animal | D324 | - |
| OL67 | POOR FIT | Rattle in a long fall | vanilla game feel, not the mod's | - |
| OL68 | SAME | Number for a far call | D395 start values | Design B4 (compared) |
| OL69 | SAME | Number for a growl | a growl gives no shake in the plan | - |
| OL70 | POOR FIT | Number for a shrieker | none | - |
| OL71 | SAME | Slow build of a rumble | swell of the roar | Design B4 |
| OL72 | POOR FIT | Number for a break-out | none | - |
| OL73 | SAME | Heaviest roar | D395 | Design B4 (compared) |
| OL74 | TAKE | Roar: swells in 10 ticks, lasts 60 | D324 | Design B4 (swell of 6 ticks) |
| OL75 | SAME | One thud of 5 ticks | D490: one dip that settles in 0.4 s | Design B4 |
| OL76 | POOR FIT | Shake for a machine | machines do not shake the view | - |
| OL77 | POOR FIT | Shake for a crate | none | - |
| OL78 | POOR FIT | World event | none | - |
| OL79 | POOR FIT | Boss | none | - |
| OL80 | SAME | Long collapse | F2.14: body impact adds as one footstep, backlog 6963 | - |
| OL81 | POOR FIT | Curse | none | - |
| OL82 | POOR FIT | Explosion | vanilla | - |
| OL83 | POOR FIT | Fireball | vanilla | - |
| OL84 | SAME | Defaults for a new entry | `J/api/dinosaur/SpeciesData.java:61` optional keys | - |
| OL85 | POOR FIT | Full-screen shader effects | "No shader passes", feature-specs 484; D355 | - |
| OL86 | POOR FIT | Before or after the screens | as OL85 | - |
| OL87 | POOR FIT | Built once, resized with the window | as OL85 | - |
| OL88 | POOR FIT | Colour split at the screen edge as an event | as OL85 | - |
| OL89 | POOR FIT | Strength by distance and time; the smooth swell is in B4 | as OL85 | - |
| OL90 | POOR FIT | Sum with no limit | as OL85 | - |
| OL91 | POOR FIT | Ages 20 times a second | as OL85 | - |
| OL92 | POOR FIT | Red and blue fringe | as OL85 | - |
| OL93 | POOR FIT | Server starts it for near players | as OL85 | - |
| OL94 | POOR FIT | Its packet | as OL85 | - |
| OL95 | SAME | Fixed to an entity or a place | vanilla particle and sound anchors | - |
| OL96 | POOR FIT | Fringe by sound name | as OL85 | - |
| OL97 | POOR FIT | Fringe number | as OL85 | - |
| OL98 | POOR FIT | Fringe number | as OL85 | - |
| OL99 | POOR FIT | Fringe number | as OL85 | - |
| OL100 | POOR FIT | Fringe number | as OL85 | - |
| OL101 | POOR FIT | Fringe number | as OL85 | - |
| OL102 | POOR FIT | Fringe number | as OL85 | - |
| OL103 | POOR FIT | Fringe number | as OL85 | - |
| OL104 | POOR FIT | Fringe number for a roar; the shake carries the roar | as OL85 | - |
| OL105 | POOR FIT | Fringe number | as OL85 | - |
| OL106 | POOR FIT | Fringe number | as OL85 | - |
| OL107 | POOR FIT | Fringe number | as OL85 | - |
| OL108 | POOR FIT | Fringe number | as OL85 | - |
| OL109 | POOR FIT | Fringe defaults | as OL85 | - |
| OL110 | SAME | Trail as data | `effects.air_trail_points`, backlog 6924 | Design B6 |
| OL111 | IMPROVE | Thin streak behind an arrow. A dart in the dark is hard to follow; one faint streak shows the player a miss | F4.5 names no trail, backlog 10668 | F4.5: B6 with 5 points, 0.05 wide. Lead question 5 |
| OL112 | POOR FIT | Trails on orbs and rockets | vanilla things | - |
| OL113 | POOR FIT | Trails on fireballs | vanilla things | - |
| OL114 | POOR FIT | Trails on wind charges | vanilla things | - |
| OL115 | IMPROVE | Trails at the wing tips of a flyer in a dive | R08 Pteranodon effects, backlog 6856 | R08: B6 at the two wing tips above 0.6 blocks per tick |
| OL116 | SAME | Tied by id at start, unknown ids logged | `J/data/DietReloadListener.java:34` logs bad names (`ReferenceReport`) | - |
| OL117 | POOR FIT | Special trail per entity | none | - |
| OL118 | IMPROVE | The trail starts behind the thing, not inside it | plan: tip is the corner farthest from the pivot, backlog 6924 | Design B6 |
| OL119 | TAKE | Grows only when the tip really moves | as OL45 | Design B6 |
| OL120 | POOR FIT | Trail in the colour of the thing | air has no colour of its own | - |
| OL121 | IMPROVE | A bigger animal has a wider trail | plan: 0.25 blocks for all | Design B6: width × size ratio |
| OL122 | FAULT | A setting that does nothing. Nublar's settings are tested against their page | `docs/config-reference.md` and its test | - |
| OL123 | POOR FIT | Hotbar marker slides. Vanilla's screen, not the park's | none | - |
| OL124 | POOR FIT | Marker over the items | none | - |
| OL125 | POOR FIT | Held item swings under the mouse. Nice, but it changes all vanilla screens | the lead's motion rules cover machine screens (D309 to D313) | - |
| OL126 | POOR FIT | Mouse speed for OL125 | none | - |
| OL127 | POOR FIT | Item under the mouse grows by 40 % | pixel art and GUI rules | - |
| OL128 | IMPROVE | Slots that match the held item move gently. In the Processor and the Sequencer the player holds a syringe and sees at once where it can go | `nublar-gui/.../gui/widget/NextInputGlow.java` shows only the first missing input, not where the held item fits | F1.10: light the slots that accept the held item with the slot glow at half strength. No bob. Lead question 4 |
| OL129 | SAME | Slot highlight | D300 slot sprites | - |
| OL130 | POOR FIT | Repair for other mods' screens | none | - |
| OL131 | SAME | Loader differences in one screen | one common screen class, `J/client/machine` | - |
| OL132 | POOR FIT | Sparks from a rare item | as OL26 | - |
| OL133 | POOR FIT | Count turns with the item | as OL125 | - |
| OL134 | POOR FIT | Flames burst from the fuel slot. The generator has its own fire and sound at its start | `J/client/machine/AdvancedGeneratorRenderer.java`; D305 | - |
| OL135 | POOR FIT | Rings of letters | as OL26 | - |
| OL136 | POOR FIT | Screen shakes at a finished work | a finished tube glows green, backlog 1208 | - |
| OL137 | POOR FIT | Toast icon wobbles | vanilla toast | - |
| OL138 | POOR FIT | Broken letters in a curse name | none | - |
| OL139 | IMPROVE | Letters that turn into text one by one: good for DNA that is not known yet | Unknown traits show "?" in the plan (D727) and hidden names in the Sequencer | Unassigned (tablet): vanilla's `alt` font for a hidden name; note only |
| OL140 | FAULT | Second set of the same curves. Nublar has one | `nublar-gui/.../gui/motion/Easing.java` | - |
| OL141 | FAULT | Helpers copied twice | `ARGB` of vanilla is used | - |
| OL142 | FAULT | Hooks that do nothing. Nublar has a comment that calls a running class dead | `ThreatDisplay.java` header, run by `Dinosaur.java:2962` | Correct the comment, see `28_ledger_ror_rest.md` fault 3 |
| OL143 | SAME | Each effect has a switch and a strength | BH.1 effect switches and presets (audit 750), `MotionSettings` reduced motion | - |
| OL144 | SAME | Other mod's screens with no hard need | `J/client/renderer/IrisHook.java:33` | - |
| OL145 | POOR FIT | Backpack screens | none | - |
| OL146 | SAME | State behind an interface | tickets and screen state records | - |
| OL147 | SAME | Thin loader entry points | `fabric/` and `neoforge/` modules | - |
| OL148 | SAME | Object as a settings file | `J/config/NublarConfig.java:59` on the loaders' own TOML | - |
| OL149 | POOR FIT | New kinds of settings by annotation | one kind is enough | - |
| OL150 | SAME | Client, common and server files | `J/config/ConfigFiles.java` | - |
| OL151 | POOR FIT | Own tree of settings values | NightConfig does it | - |
| OL152 | POOR FIT | Node classes for that tree | as OL151 | - |
| OL153 | SAME | Help text on each setting | `NublarConfig`, `docs/config-reference.md` | - |
| OL154 | POOR FIT | Fields found by reflection | spec in code | - |
| OL155 | SAME | A broken value is repaired, the rest stays | loader's spec correction, `ConfigFiles.java` | - |
| OL156 | SAME | File gets new keys on load; a broken file stays as it is | `ConfigFiles.java` leaves invalid TOML to the loader and logs it | - |
| OL157 | SAME | Lists change in place | getters read the present value | - |
| OL158 | FAULT | No version of the file. Nublar has one and moves old keys | `J/config/ConfigMigration.java:16` | - |
| OL159 | POOR FIT | Old text encodings | TOML is always UTF-8 | - |
| OL160 | SAME | Tidy file | TOML writer | - |
| OL161 | POOR FIT | Settings made by constructors | none | - |
| OL162 | FAULT | Class that is never used | one marked case, K2 | - |
| OL163 | POOR FIT | Own reader per file | none | - |
| OL164 | SAME | Server settings reach each player | the server file of the loader is sent on join | - |
| OL165 | SAME | Own settings come back on leaving | loader's server file rule | - |
| OL166 | IMPROVE | A command loads the settings again. Tuning gait, shake and trails needs many tries | Loader watches the file and sends changes; no Nublar command found | BH.1: not needed while the file watch works; note only |
| OL167 | SAME | Safe while loading | `ConfigFiles.java` runs before registration | - |
| OL168 | SAME | Few main settings, more in own files | 3 files and BH.1 presets | - |
| OL169 | POOR FIT | Sample class | none | - |
| OL170 | SAME | Small packet classes | `J/network/s2c`, `J/network/c2s` | - |
| OL171 | SAME | One list registers all packets | `J/network/NublarPayloads.java:42` | - |
| OL172 | POOR FIT | Command opens a test screen | none | - |
| OL173 | FAULT | The server names a class and the client loads it. A danger. Not in Nublar: payloads carry only data | `J/network/NublarPayloads.java:42` | - |
| OL174 | POOR FIT | Widgets with a parent | `nublar-gui` has its own layout | - |
| OL175 | POOR FIT | Turned widgets that still take clicks | no turned widgets | - |
| OL176 | POOR FIT | Point in a square | none | - |
| OL177 | SAME | Measures frame time | `J/client/renderer/detail/FrameCount.java`, `tools/perf-gate` | - |
| OL178 | POOR FIT | Vector helpers | vanilla has them | - |
| OL179 | SAME | Quad seen from both sides | B6 uses a render type without culling | - |
| OL180 | SAME | Order of the start | common `init`, then client | - |
| OL181 | SAME | As OL180 | as OL180 | - |
| OL182 | SAME | Closed curves | `Easing.java` | - |
| OL183 | SAME | Shared code in one library, inside the jar | `nublar-gui` module (`common/build.gradle:16`) | - |
| OL184 | FAULT | A jar in a folder becomes part of the build. Nublar pins each version | `gradle.properties` | - |
| OL185 | SAME | Metadata from one file | `gradle.properties` | - |
| OL186 | SAME | Each hook must hit | both mixin files: `defaultRequire` 1 | - |
| OL187 | FAULT | Access files that differ per loader. Nublar's agree, but for one entry that only NeoForge uses | `accesstransformer.cfg` `ItemEntity pickupDelay`; Fabric has `ItemEntityMixin` | - |
| OL188 | SAME | Version ranges and client marks | `fabric.mod.json`, `neoforge.mods.toml` | - |
| OL189 | POOR FIT | Publishing to a private store | none | - |
| OL190 | FAULT | No tests | as RC190 | - |
| AN1 | TAKE | The tail of a walking giant runs as a wave from hip to tip. This is what makes it look heavy and alive | no such layer in F2.11 (backlog 5978-6159). `J/entity/dinosaur/animation/IdleSway.java` turns 3 tail bones by 2 degrees in a fixed 7.2 s beat that ignores the legs | Design B1 |
| AN2 | TAKE | Sideways once, up and down twice per stride. Nublar's clips already have the up and down | walk clips of T. rex, Velociraptor and Triceratops (pitch, measured) | Design B1 adds only the sideways part |
| AN3 | TAKE | Confirmed: whole tail moves 5 degrees sideways in the T. rex and Velociraptor walk and 0 in the Triceratops walk; Dilophosaurus 16, Gallimimus 45, Brachiosaurus 83 | clip files, measured at the tip | Design B1: only the first three animals get the wave |
| AN4 | IMPROVE | Turning as poses that are mixed in by how fast the animal turns. Nublar's own turn poses show only in a turn on the spot; in a walking turn the body stays a straight plank | `DinoAnimator.java:turnPose`; lean waits, D337 (backlog 5999) | Design B2 |
| AN5 | TAKE | A tail that swings also rolls and droops | no roll in the tail rule of F2.11 (D403) | Design B2 |
| AN6 | TAKE | To look down at the player, the whole T. rex bows; the tail rises as a counterweight | F2.11 shares the look over head and neck only, about 21 degrees for the T. rex | Design B3 |
| AN7 | IMPROVE | A stepping loop for turning on the spot. Nublar plays the walk legs at the pace of the turn and lays the turn pose over them; a new clip is the artist's work | `DinoAnimator.java` `STEP_TURN_PACE`, `followTurn` | Artist only (D331); nothing for agents |
| AN8 | IMPROVE | Two fighters face each other and step sideways. Needs 4 leg clips that Nublar does not have | F2.18 rivals | Artist only (D331) |
| AN9 | SAME | Early strike, long recovery. The plan sets the hit at the marker of each clip and at least 10 ticks after the start | F2.5 audit 201 and 869, backlog 5292; today each hit lands 20 ticks after the start (known, "Today in the code") | - |
| AN10 | SAME | A small bite moves few bones | BD-36 strike claim, F2.11 | - |
| AN11 | SAME | A hurt animal limps | F2.10 limp clip | - |
| AN12 | SAME | Calm idles with a short extra one now and then | `DinoAnimator.java` `idle` (4 to 8 s), D411 | - |
| AN13 | SAME | Still bones are left out of the files | D336, backlog 5296 | - |
| AN14 | POOR FIT | Own clips for the young. The adult scales down, and the hatchling trots | feature-specs 2405; audit 229; D331 | - |
| AN15 | IMPROVE | Breathing as a formula has no seam. Nublar does it for all animals, but in one beat | `IdleSway.java`; own phase per animal is planned (audit 24, D360, backlog 6077) | F2.11 as planned |
| AN16 | SAME | One swim clip, with a pose for the water line | F2.10 swim D742, D755 | - |
| AN17 | NUBLAR BETTER | Text keys at 60 per second in classes. Nublar keeps JSON clips and drops still bones | D336 | - |
| AN-F | FAULT | Clip faults of the other mods: keys that are only a minus sign, loops that jump by 7 to 147 degrees, empty clips. Nublar has loops with a jump too (table in fault K3) | the clip tests of F2.10 (audit 59, backlog 5916) catch bad keys, bad words and seams | F2.10 as planned |

## Tally

| Catalogue | TAKE | IMPROVE | SAME | NUBLAR BETTER | POOR FIT | FAULT | Rows |
|---|---|---|---|---|---|---|---|
| Re:Animal client, items, data (RC) | 5 | 17 | 83 | 5 | 59 | 22 | 191 |
| OctoLib, Perception, Immersive UI (OL) | 12 | 13 | 61 | 3 | 87 | 14 | 190 |
| Clips (AN, with the fault paragraph) | 5 | 4 | 6 | 1 | 1 | 1 | 18 |
| Sum | 22 | 34 | 150 | 9 | 147 | 37 | 399 |

191 + 190 + 17 rows and one line for the fault paragraph = 399 lines.

## Faults found in Nublar

Checked in the code and the asset files; nothing was run in the game. "New" means that the plan has no line for it. "Known" means that the plan or a code comment names it already.

| # | Where | What the player sees | Fix | State |
|---|---|---|---|---|
| N1 | `tyrannosaurus_rex.animation.json`, `tyrannosaurus_rex_male.animation.json`, `velociraptor.animation.json`, `velociraptor_sorna.animation.json`: `turn_left` and `turn_right` key `tail1` to `tail4` with yaw 10 degrees each; `J/entity/dinosaur/animation/DinoAnimator.java:817` lists `tail` among the bones that take the pose | On a turn on the spot the tail curls 40 degrees into the turn, to the side of the head. The F2.11 tail lag will swing it the other way, so the two work against each other and the tail looks stiff | Leave the tail out of `BODY_BONES` on the day the tail lag comes in. The clip stays as the artist made it | New |
| N2 | `move.walk` of the T. rex, the Velociraptor and the Triceratops: the whole tail swings 5.3, 4.7 and 0 degrees sideways; `J/entity/dinosaur/animation/IdleSway.java` adds 2 degrees per bone in a 7.2 s beat that ignores the legs | A walking giant drags its tail like a plank | Design B1 | New |
| N3 | `J/client/renderer/DinosaurRenderer.java:194` `getShadowRadius` | An animal that lies down keeps the shadow of a standing one, too small for the body on the ground | Radius × 1.25 at rest, eased over 10 ticks | New, small |
| N4 | `common/src/main/resources/assets/projectnublar/sounds.json`: subtitles `t.rex roar`, `t.rex growl`, `t.rex hurt`, `t.rex death`, `t.rex breath`, `t.rex snarl 1`, `t.rex bite 1` are not keys of `en_us.json` | With subtitles on, the raw text "t.rex snarl 1" shows | Keys `subtitles.projectnublar.<event>` | Known, D352 in F2.15 |
| N5 | `J/client/renderer/CarnivoreFeederRenderer.java:38-40` | Nothing to see. Each feeder in view makes a new text and a new texture name on each frame | Two names per feeder kind, made once | New, small |
| N6 | `J/entity/dinosaur/ai/behavior/action/BreakFenceBehaviour.java`, `doDelayedAction` | When an animal breaks a fence, every player in the dimension reads "WARNING: Fence Destroyed at: (12.31, 64.0, ...)" in English, with a raw position | A translation key and whole block numbers. Who may read it is a question for F3.2 | New (no line with this text in `docs/plan/`) |
| K1 | `J/entity/dinosaur/animation/IdleSway.java` | A herd that loads together breathes and sways in step | Own phase per animal | Known, audit 24, D360 |
| K2 | `J/entity/dinosaur/ai/behavior/action/ThreatDisplay.java`, run by `Dinosaur.java:2962` | Every species roars with the T. rex voice when two animals settle their rank. The header comment says that nothing runs the class; that is wrong | Each species' own roar, or none; correct the comment. See `28_ledger_ror_rest.md`, faults 1 to 3 | New for the rank contest |
| K3 | Loops with a jump at the repeat: Brachiosaurus `roar` 70 degrees and `attack1` of the Sorna set 60, Triceratops `roar` 30, T. rex `sniffair` 26, Brachiosaurus `sniffground` 20 and `call` 17, Dilophosaurus `sleep` 34, Velociraptor `scratch` 17 | The animal would snap back at the repeat. Today idle variants play once and an attack is cut after 20 ticks, so no jump was proved to show; the long roars and warnings of F2.21 would show it | Clip checks and the artist's list of F2.10 | Known class, audit 59 and 830 |
| K4 | `gradle.properties:9-10` | Nothing in game: the largest jar may be 14.0 MB (NeoForge) and 14.6 MB (Fabric), above the target of 10 MB | Lower the numbers when D336 (still bones out of the clip files) lands | Known numbers |

**Looked for and not found** (faults of the other mods that Nublar does not have): float world time in animations, an enum read by a raw index from a packet, a mixin into another mod with no gate, light sources with no limit, per-frame `new Random()`, client state that stays after leaving a world, a settings file with no version, language keys with spaces, a click that reports success and does nothing (fence, conduit, vehicle radio and carcass read), a class loaded by a name from the server.
