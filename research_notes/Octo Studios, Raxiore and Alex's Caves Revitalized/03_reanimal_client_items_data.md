# Re:Animal: client, items, blocks, data, build (cataloguer RC)

## 1. Scope and coverage

Source root: `/home/user/octo-studios/re-animal` (mod `reanimal` 0.7.4+26.3, All Rights Reserved; Minecraft 26.3, Java 25, Fabric + NeoForge, GeckoLib 5.5.7, ShatterLib 0.7.0-beta.4). All descriptions below are in our own words.

Path shorthands: `J/` = `common/src/main/java/it/hurts/shatterbyte/reanimal/`, `R/` = `common/src/main/resources/`, `C/` = `J/client/`, `Fb/` = `fabric/src/main/java/it/hurts/shatterbyte/reanimal/fabric/`, `Nf/` = `neoforge/src/main/java/it/hurts/shatterbyte/reanimal/neoforge/`.

Coverage (repo has 1380 files outside `.git`; 225 Java, 664 JSON, 302 PNG, 173 OGG):
- Java read: all 170 files outside the living-species folders, plus the projectile and egg classes that sit inside species folders (quill arrow, dropping, egg base, 5 egg entities).
- Data and assets read: recipes (85 + 40 brewing), loot tables, tags, damage types, biome spawns, blockstates, block models, particles, mixin, access and loader metadata, Gradle and buildSrc files, `.gitignore`, wrapper properties.
- Generated bulk, checked by script and samples, not opened one by one: 85 recipe-unlock advancements, 90 item definitions, 88 flat item models, 68 ball item models, 41 geo models (532 cubes), 9 lang files (key parity only), `sounds.json` (83 events), 19 minimap icon definitions.
- Not read, with reason: 55 living-species Java files (other cataloguer), `*.animation.json` (main session), PNG pixels and OGG audio (binary; only names and some sizes).
- No tests exist in the repo. Nothing was built or run.

`[inf]` marks inference.

## 2. Ledger

### 2.1 Coloured dynamic glow

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RC1 | Glow sticks and jellyfish tint nearby blocks, fluids, mobs, items, particles with their own colour, with no custom shader: the client multiplies vertex colours | Sources: glow stick entity (pos +0.12 y), jellyfish (box centre, its own light level), player holding a stick (centre of its glow-light block) | `C/light/ColoredGlow.java:50-102` | Bioluminescence, emergency flares, lamp colours |
| RC2 | Each source is tracked by entity id and re-flooded only when needed, so a still source costs almost nothing in meshing | move/colour/range change rate-limited to 4 ticks (players immediate); re-flood every 20 ticks and re-mesh only if the reach map differs; vanished source lingers 8 ticks | `C/light/ColoredGlow.java:29-37,232-300` | Budget pattern for any client effect that dirties chunks |
| RC3 | Moving coloured light re-meshes the sections around it | section range pos ±17 (27–64 sections per update) | `C/light/ColoredGlow.java:310-319` | Cost warning: up to 4 updates a second per moving source |
| RC4 | Breaking or placing an occluder updates the colour within 1 s instead of waiting for the 20-tick timer | only if light dampening changed; sources within 17 get an immediate re-flood | `C/light/ColoredGlow.java:108-115`; `J/mixin/client/ClientLevelMixin.java:30` | Cheap invalidation filter |
| RC5 | Meshing skips blocks far from every source | radius 18.5, linear scan of the source array | `C/light/ColoredGlow.java:30,117-128` | Early-out before wrapping a renderer output |
| RC6 | Mesh worker threads read sources safely | main thread publishes an immutable array through a volatile field | `C/light/ColoredGlow.java:39,94,118,135` | Pattern for sharing client state with mesh threads |
| RC7 | Colour does not pass through walls | BFS from the source block, start level 17, step cost max(1, light dampening), fastutil map, default 0 | `C/light/GlowReach.java:10-45` | Occlusion-aware radius for scent, sound or light fields |
| RC8 | Faces on a block boundary still get colour | reach = max over 8 corners sampled ±0.01 | `C/light/GlowSource.java:10,47-60` | Avoids black faces on lit walls |
| RC9 | Colour fades smoothly with distance and vanishes under strong normal block light | formula in the How it works block | `C/light/ColoredGlow.java:134-172` | Reusable tint model |
| RC10 | Colour replaces only the block-light share, so sunlit surfaces stay natural | 16×16 CPU copy of the vanilla lightmap, rebuilt only when the game says it changed | `C/light/GlowLightmap.java:15-92`; `J/mixin/client/LightmapRenderStateExtractorMixin.java:13` | Daylight-aware tinting |
| RC11 | Glass, water overlays and translucent parts are never tinted when their alpha is below 255 | tint applied only if vertex alpha = 0xFF | `C/light/ColoredGlow.java:205-207` | Cheap guard against double tinting |
| RC12 | The glow sources themselves stay their true colour | skips entity types glow stick and jellyfish | `C/light/ColoredGlow.java:174-180` | Keep emitters untinted |
| RC13 | Each thing is tinted at a sensible point | entity: half height; block entity: centre; anything else: pose translation + camera position | `C/light/ColoredGlow.java:174-196` | Sampling rule |
| RC14 | Blocks and fluids are tinted on the vanilla path | wraps the block quad output; fluid vertices via a thread-local origin | `J/mixin/client/ModelBlockRendererMixin.java:17-19`; `J/mixin/client/FluidRendererMixin.java:22-32`; `C/light/GlowTintOutput.java:12-32` | Hook list for 26.x |
| RC15 | Block models, items, particles, vanilla models and GeckoLib models are tinted at submit time | hooks on block-model submit tint, item prepare, particle add, `RenderPassInfo.renderColor`, `submitModel` | `J/mixin/client/{BlockModelSubmit:12,ItemFeatureRenderer:15-20,QuadParticleRenderState:13,RenderPassInfo:12,SubmitNodeCollection:15}Mixin.java` | One hook set covers every draw path |
| RC16 | Colour also works with Sodium installed | two optional mixins on Sodium's block and fluid renderers, targeted by class name; block ABGR multiply; anchor block used for reach | `J/mixin/sodium/SodiumBlockRendererMixin.java:16-27`; `SodiumFluidRendererMixin.java:22-33`; `C/light/compat/SodiumGlow.java:8-33` | How to support Sodium with a compile-only dependency |
| RC17 | Fabric's renderer path is covered too | optional mixin on Indigo's quad tint | `Fb/mixin/IndigoBlockRendererMixin.java:15-20` | Fabric-specific hook |
| RC18 | No stale glow after a dimension change | state cleared on level set | `J/mixin/client/LevelExtractorMixin.java:18`; `C/light/ColoredGlow.java:302` | Lifecycle hygiene |
| RC19 | 16 dye colours and 5 jellyfish colours that pulse toward a second tone | stick RGB: white F2F7FF, orange FF8A1F, magenta E02EFF, light blue 4FC3FF, yellow FFE82E, lime 7CFF2E, pink FF6FB5, gray 9AA3A8, light gray CDD5DA, cyan 1FE0E0, purple A23BFF, blue 2E4DFF, brown C27A32, green 2EE05A, red FF2A2A, black 6A33B8; jellyfish EEEEDC/71D5E1/E07664/79E56D/EB7FC3 → A5DDEB/A195EF/F2C276/A5F0BF/AD9EEB | `C/light/GlowColors.java:12-56` | Light colours read better than raw dye colours (black is rendered violet) |

### 2.2 Glow billboards and emissive drawing

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC20 | Soft halos around glowing parts, visible without shaders | camera-facing quads, `eyes` render type, 128×128 soft texture, anchored per bone with y offset, radius, opacity | `C/renderer/SoftGlowLayer.java:29-104` | Eye shine, amber glow, sensor lamps |
| RC21 | The halo texture is smooth, not pixelated | `.mcmeta` with blur and clamp true | `R/assets/reanimal/textures/misc/soft_glow.png.mcmeta` | One-line fix for blocky glows |
| RC22 | Babies get their own smaller, fainter halo list | second `Glow[]`; radius scales with the model matrix scale; colour, intensity, radius passed as DataTickets; skipped when invisible | `C/renderer/SoftGlowLayer.java:30-73` | Per-age effect tables |
| RC23 | A glow stick glows along its length | 4 quads at y .125/.25/.375/.5, radius .32, opacity .45 | `C/renderer/glow_stick/GlowStickRenderer.java:41` | Rod-shaped glow from a few billboards |
| RC24 | Jellyfish body and tentacles glow, weaker on babies | adult: r1.2 a.44, r.7 a.28, 9 quads r.55 a.07 from y −0.3125 to −1.3125 step .125; baby: a.19, a.12, 3 quads a.04; radius ×(0.25+2×intensity) | `C/renderer/jellyfish/JellyfishRenderer.java:27` | Layered falloff recipe |
| RC25 | Jellyfish are always bright and breathe in brightness | full-bright light coords; colour = 35 % toward glow colour, scaled 0.4+0.6×intensity; translucent | `C/renderer/jellyfish/JellyfishRenderer.java:57,66-75` | Pulse bioluminescence without new textures |
| RC26 | Glow stick model is never dark | block light level 15 in the renderer | `C/renderer/glow_stick/GlowStickRenderer.java` | Trivial emissive |

### 2.3 26.x render-state extraction and bone control (GeckoLib 5.5)

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC27 | Everything the render pass needs is copied out of the entity first; the pass never reads the entity | one typed `DataTicket` per value, filled in `addRenderData` | all of `C/renderer/` (e.g. `C/renderer/seal/SealRenderer.java:22-41`) | The required 26.x pattern |
| RC28 | Each kind of change goes in its own hook | pose/whole-body: `adjustRenderPose` or `applyRotations`; bones: `adjustModelBonesForRender` with `BoneSnapshots`; extra geometry: `addPerBoneRender` + `submitCustomGeometry`; particles: locator listener in `preRenderPass` | `C/renderer/{seal,starfish,ostrich,crocodile}/` | A map of where to hook |
| RC29 | One shared head-look helper with three modes replaces per-renderer copies | FOLLOW / KEEP_ANIMATION / RESET stored in a ticket; writes the `head` bone rotation (overwrites it), pitch optional | `C/renderer/HeadTracking.java:10-45` | Consolidate our look-at code; keep it additive if clips move the head |
| RC30 | Head look switches off during actions that animate the head | crocodile: attack, ambush, bask, dash, holding prey; giraffe: graze, kick; penguin: slide, dive, swim; vulture: glide; pigeon: reset when perched, keep when pecking; meerkat yaw only | `C/renderer/{crocodile,giraffe,penguin,vulture,pigeon,meerkat}/*Renderer.java` | Per-state look mask |
| RC31 | Crocodile head turns only slightly, so long jaws do not clip | yaw ±20°, pitch = (−xRot − body pitch)×0.5 clamped ±8°, added to the clip pose | `C/renderer/crocodile/CrocodileRenderer.java:47-58` | Large-head dinosaur look limits |
| RC32 | Swimming seals pitch and roll and keep the head aimed correctly | body pitch+roll as quaternion on `body_1`, converted to ZYX Euler; head yaw ±25° (×0.5), pitch ±12°, rotated by the roll | `C/renderer/seal/SealRenderer.java:53-97` | Marine reptile swim orientation |
| RC33 | Crocodiles tilt their body with swim direction | X rotation of the whole pose while in water; value from a ticket | `C/renderer/crocodile/CrocodileRenderer.java:24-45` | Swim pitch with no new clips |
| RC34 | Ostrich neck stretches forward while running | `neck`, `neck1` X rotation × run weight | `C/renderer/ostrich/OstrichRenderer.java:15-46` | Procedural run posture blended by a weight |
| RC35 | Penguin belly-slide and vulture banking are done on one bone | `body` X − body pitch; `body` Z + bank | `C/renderer/penguin/PenguinRenderer.java:34-50`; `C/renderer/vulture/VultureRenderer.java:28-41` | Flyer banking with one ticket |
| RC36 | Animals on walls and ceilings are rotated about the body centre, not the feet | translate by (−up.x·h, centre − up.y·h, −up.z·h) then apply surface quaternion; starfish divides by native scale | `C/renderer/red_panda/RedPandaRenderer.java:32-45`; `C/renderer/starfish/StarfishRenderer.java:28-40` | Climbing creatures render flush |
| RC37 | A sea urchin visibly rolls like a ball | roll quaternion about centre height 6/16 adult, 2.5/16 baby | `C/renderer/sea_urchin/SeaUrchinRenderer.java:27-36` | Curled or tumbling creatures |
| RC38 | Flying insects ease from flight pose into a landed pose on any surface | slerp body yaw → surface rotation by rest progress, offset so body touches the surface | `C/renderer/InsectRenderer.java:18-67` | Small flyers landing on walls |
| RC39 | Stranded jellyfish flop flat | translate by lerp(progress, 0.5 adult / 0.23 baby, 0); pitch = (−xRot−90)×(1−progress) | `C/renderer/jellyfish/JellyfishRenderer.java:79-89` | Beached pose without a clip |
| RC40 | A seal slap bursts a ring particle exactly at the flipper | locator `slap`; scale 1 adult, 0.5 baby; upward impulse 0.25; armed by a ticket that the renderer sets false and a clip keyframe presumably sets true [inf] | `C/renderer/seal/SealRenderer.java:43-75` | Footstep dust or tail-slam impacts from a model locator |

### 2.4 Held items, equipment layers, variants, baby models

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC41 | Capybaras carry a ball on the nose | bone `nose_ball`, scale 0.35 (baby 0.15) | `C/renderer/capybara/CapybaraBallLayer.java:19-42` | Item carried in mouth |
| RC42 | Hedgehogs show a stored item on their spines | bone `item`, FIXED display, scale 0.5 / 0.25 | `C/renderer/hedgehog/HedgehogItemLayer.java:18-52` | Carried-object display |
| RC43 | Any food in a toucan's beak is sized to fit | scale = 0.25 / largest bounding-box side, centred, yaw 90°; placeholder bone not drawn | `C/renderer/toucan/ToucanFoodLayer.java:19-46` | Fits any modded food in a jaw without per-item tables |
| RC44 | The saddle is a separate geo model drawn on one bone, only when saddled | second baked model at bone `saddle`, y −0.5; null animation resource | `C/renderer/ostrich/OstrichSaddleLayer.java:18-60`; `C/model/ostrich/OstrichSaddleModel.java` | Saddles, collars, trackers as separate small models |
| RC45 | One ball model shows any 4-colour mix | 4 panel bones, each drawn by its own layer with a dye texture read from custom model data strings; bad names fall back to default | `C/renderer/ball/BallRenderer.java:36,88-127` | Combinable skin patterns without texture permutations |
| RC46 | Babies use a separate, simpler model, texture and clip file, chosen from render state | 1 model class per species; baby geos have 3–13 bones vs 4–14 adult, textures at half or quarter size | `C/model/*/*Model.java` (e.g. `C/model/capybara/CapybaraModel.java:11-32`); `R/assets/reanimal/geckolib/models/` | Cheap juveniles that read as young |
| RC47 | Colour variants are plain files named by number | `textures/entity/<id>[_baby]_<n>.png`; 5 each for butterfly, dragonfly, jellyfish, starfish; pigeon fixed array of 4 adult + 1 baby, index floorMod | `C/model/AnimalVariantTextures.java:9-27`; `J/common/entity/VariantAnimal.java` | Variant naming rule |
| RC48 | A variant survives bucket pickup | keys `variant`, `Age`, `AgeLocked` in the `BUCKET_ENTITY_DATA` component | `J/common/entity/AnimalBucketData.java:15-45` | Carry crates that keep skin and age |
| RC49 | Models stay small | 41 geos, 532 cubes; largest giraffe 14 bones / 51 cubes / 256² texture; box UV nearly everywhere; only the seal has locators | `R/assets/reanimal/geckolib/models/*.geo.json` | Budget reference per creature |
| RC50 | Missing juvenile clips reuse the adult set | dragonfly, sea urchin, starfish have no baby animation file | `R/assets/reanimal/geckolib/animations/`; `C/model/dragonfly/DragonflyModel.java` | Reuse rule; no new clips needed |
| RC51 | Each creature picks the cheapest fitting render type | cutout: butterfly; cutout+cull: ball, glow stick; translucent: dragonfly, jellyfish | `C/renderer/{butterfly,dragonfly,ball,glow_stick}/` | Cull closed models |
| RC52 | Shadows match posture | hedgehog .35 (curled .275), meerkat standing .225 else .35, penguin .35 (sliding .45), ostrich .75, giraffe 1.0; babies about half | `C/renderer/*/*Renderer.java` (`hedgehog/HedgehogRenderer.java:24-37`) | Per-pose shadow |
| RC53 | Small flying objects are a single flat quad | yaw-only billboard, half size .03×.06, translucent | `C/renderer/pigeon/PigeonDroppingRenderer.java:20-60` | Spit, seeds, debris without a model |

### 2.5 Ball and glow stick rendering, picking

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC54 | The ball squashes against whatever it hit, keeping its volume | axial = 1−s, radial = 1/√axial, rotated to the impact normal, shifted −normal×s×0.25; model scale 0.75, pivot y 0.25 | `C/renderer/ball/BallRenderer.java:64-85` | Impact squash for any physics prop |
| RC55 | A ball carried by a wolf sits in the mouth and turns with the head | position and rotation overridden at extract time | `C/renderer/ball/BallRenderer.java:53`; `J/common/entity/ball/BallEntity.java:293-308` | Mouth carry without bone parenting |
| RC56 | You can right-click a stick that is stuck to an animal | own ray test against local box x ±1.3/16, y −0.3..10.3/16 using the inverse render matrix, front face of host only | `C/renderer/glow_stick/GlowStickRenderer.java`; `J/mixin/client/LocalPlayerMixin.java:14` | Pick tracking darts or tags on a moving animal |
| RC57 | Things perched on or stuck to you are hidden in first person | `shouldRender` returns false for the camera player's passengers/perchers | `J/mixin/client/EntityRenderDispatcherMixin.java:18` | Keeps riders out of the camera |
| RC58 | A dropped stick tumbles and settles flat | render height .3125·abs(cos)+.07·abs(sin) of tumble when grounded, .15 airborne | `C/renderer/glow_stick/GlowStickRenderer.java:138-175`; `J/common/entity/glow_stick/GlowStickEntity.java:340-450` | Resting props |

### 2.6 Perching on the visible model (client observed, server checked)

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC59 | Butterflies, dragonflies and pigeons sit on the actual rendered head, back or shoulder of a mob or player, and follow its animation | 400–799 ticks; cooldown 200–399; max tilt 45° unless the animal clings | `J/common/entity/PerchingAnimalEntity.java:32-49,223-245` | Cleaning birds on sauropods |
| RC60 | Only calm, bigger hosts are accepted | host Mob or Player, wider and taller, not swinging, hurt, burning, in water or targeting; host speed limit 0.3 horizontal, 0.2 vertical; turn 35°/tick | `J/common/entity/PerchingAnimalEntity.java:130-163,245-258` | Passenger eligibility rules |
| RC61 | The perch survives save/load and syncs compactly | synced host ref, seed, body-relative offset, normal, observed host, observer; NBT `perch_seed`, `perch_host`, `perch_ticks`, `perch_offset`, `perch_normal`; old riding form migrated | `J/common/entity/PerchingAnimalEntity.java:34-39,372-404` | Save format example with migration |
| RC62 | The bird flies to the spot before sitting | search box 8×6×8, random candidate, timeout 400; approach point pushed out along the normal; clear-path ray checks | `J/common/entity/PerchOnMob.java:19-129` | Two-stage approach |
| RC63 | The server asks one nearby client where the spot is | nearest player tracking both; recheck 20 ticks; reply deadline 100; silent players marked unavailable | `J/common/entity/PerchObservation.java:39-88`; `J/common/entity/PerchReport.java` | Server-authoritative use of client-only geometry |
| RC64 | A bad or hostile report cannot teleport the animal | only from the chosen observer with matching host and seed; finite values, unit normal, tilt, free space, host bounds | `J/common/entity/PerchReport.java:24-30`; `J/common/entity/PerchingAnimalEntity.java:97-115,206-222` | Validation checklist for client reports |
| RC65 | The client reads the host's real drawn cubes, for GeckoLib and vanilla models | GeckoLib: posed render pass, bone walk; vanilla: a submit collector that intercepts `submitModel`; hidden and zero-scale parts skipped | `C/renderer/PerchModel.java:48-260` | Hit points, mounting and attach points from real geometry |
| RC66 | Transparent texture areas are not treated as solid | opaque-pixel bitset per texture (atlas sprites and dynamic textures handled), greedy rectangle split, weak cache | `C/renderer/PerchTexture.java:21-154` | Alpha-aware surface picking |
| RC67 | The animal is placed by its own feet and does not hang off edges | footprint from the lowest cubes of its support bones (`legs_1..3`, `left_leg`, `right_leg`) | `C/renderer/PerchFootprint.java:8-54`; `C/model/PerchingModel.java` | Feet-based placement |
| RC68 | The body never clips the host or blocks | oriented-box separating-axis test, 15 axes | `C/renderer/PerchVolume.java:9-117` | Reusable OBB overlap |
| RC69 | Several perchers spread out and everyone picks the same spot | grid per face, seeded random rank from 5 yaws, or nearest to contact; spacing (wA+wB)/2 | `C/renderer/ObservedPerch.java:201-375` | Deterministic slot choice |
| RC70 | Small jitter does not spam packets | re-report only when position or normal moved more than half the footprint | `C/renderer/ObservedPerch.java:142-171` | Hysteresis on network updates |
| RC71 | Riders and stuck sticks follow one animated cube of the host | face chosen once per entity, re-evaluated each frame, returned as a relative matrix | `C/renderer/MobPerch.java:16-139` | Riders that move with a walking dinosaur's back |

### 2.7 Particles

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC72 | Impacts draw an expanding pixel ring flat against the hit surface | life 10; 1/16 quads; radius = max(1, round((2+p(5+4·strength))·scale)); alpha (1−p)²(0.4+0.4·strength); strength = min(impulse,1); 1×1 texture | `C/particle/ImpactParticle.java:19-98` | Footfall or tail-slam shockwaves with no art |
| RC73 | The particle's size travels in its options | extends the scalable particle options base | `J/common/particle/ImpactParticleOptions.java` | Parameterised particle type |
| RC74 | Droppings stay as ground decals, then fade | life 2400–3599; fade last 25 %; size .1–.18; random roll; 4 textures; removed when the block below is gone (ray only if the cached state changed) | `C/particle/PigeonSplatParticle.java:22-97` | Dung, footprints, blood marks without blocks or entities |
| RC75 | One hit makes a scattered patch on real ground only | 3–5 splats, 0.12–0.5 from impact, layer step .004, height tolerance .25, no water, top faces only | `J/common/entity/pigeon/PigeonDroppingEntity.java:19-27,52-100` | Scatter rule, no z-fighting |

### 2.8 Sound

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC76 | Insect wing buzz follows speed and goes quiet when resting | volume = map(speed .01→.5) × 0.9 butterfly / 1.2 dragonfly; pitch .9–1.2 (baby 1.3–1.6), .7–1.1 (baby 1.1–1.5); silent grounded, resting, perched, in rain; may start silent | `C/sound/InsectFlightSoundInstance.java:10-56` and subclasses | Flyer wing loops, engine loops |
| RC77 | The loop starts when the entity loads on the client | Fabric `ENTITY_LOAD`, NeoForge `EntityJoinLevelEvent` | `Fb/ReAnimalFabricClient.java`; `Nf/events/ReAnimalNeoForgeGameEvents.java:50-55` | No server packet needed |
| RC78 | Every creature has its own idle, hurt, death, with baby sets for some | 83 events, 1–5 files each, 173 OGG; baby sets for crocodile, ostrich, pigeon, penguin, seal, toucan; all variable-range; all subtitled and every subtitle key exists in en_us | `R/assets/reanimal/sounds.json`; `J/init/ReAnimalSoundEvents.java:218-226` | Sound set checklist |
| RC79 | Starfish reuse urchin sounds under their own event names | own subtitle, same files | `R/assets/reanimal/sounds.json` | Share audio without sharing subtitles |

### 2.9 Recipe viewers, minimap, Jade

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC80 | A ball is crafted from leather and any 4 dyes; the dye positions set the panel colours | pattern DLD / L L / DLD, dye slots 0,2,8,6; accepts any item carrying the dye component | `J/common/recipe/BallRecipe.java:25-96`; `R/data/reanimal/recipe/ball.json` | Recipe whose output encodes input positions |
| RC81 | REI shows readable ball recipes | 16 one-colour + 1 multicolour synthetic shaped recipes | `C/compat/BallRecipeDisplays.java:27-66`; `C/compat/rei/ReAnimalReiPlugin.java`; `Nf/compat/ReAnimalReiPlugin.java` | Show dynamic recipes as samples |
| RC82 | In JEI, looking up a specific ball shows the exact dyes that make it | focus on output rebuilds inputs; otherwise cycles random mixes | `C/compat/jei/BallCraftingExtension.java:26-106` | Focus-aware dynamic recipe page |
| RC83 | The recipe still appears in viewers on a dedicated server | Fabric: recipe-serializer sync; NeoForge: own clientbound payload (version "1"), only if crafting recipes are not already synced, plus a JEI recipe-manager plugin | `Fb/ReAnimalFabric.java`; `Nf/events/ReAnimalNeoForgeGameEvents.java:22-34`; `Nf/network/SyncBallRecipePayload.java`; `Nf/compat/SyncedBallRecipePlugin.java` | Needed for any custom recipe type on 26.x |
| RC84 | Xaero's minimap shows the right face icon per variant and age | 19 JSON definitions naming 3 static methods (age, pigeon, colour) with no compile dependency | `C/compat/XaeroMinimapCompat.java:12-41`; `R/assets/xaerominimap/entity/icon/definition/reanimal/` | Free minimap support |
| RC85 | Looking at a bird with Jade shows time to the next egg | server data `NextEggIn`, 6 birds, reuses Jade's own next-drop client provider | `J/compat/jade/ReAnimalJadePlugin.java:21-48` | Egg, growth or hunger timers in Jade |

### 2.10 Blocks and block entity

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC86 | Held and thrown glow sticks give real light that cleans itself up | invisible, replaceable, waterloggable block with level 0–15; block entity removes itself on the first tick it was not refreshed; refresh keeps the highest request; level change sent with client-only flag | `J/common/block/GlowLightBlock.java:32-100`; `J/common/blockentity/GlowLightBlockEntity.java:18-32` | Flashlights, vehicle headlamps, flares |
| RC87 | The light still works inside water or a tight spot | tries own cell, up, down, N, S, E, W; reuses an existing glow block first; default level 15 | `J/common/entity/glow_stick/GlowStickEntity.java:515-578` | Placement fallback list |
| RC88 | Crocodile nests hold 1–4 eggs that crack at dawn | hatch stages 0–2; random tick passes at clock 22300–23000 or 1/500; shapes 9×7 or 14×7 px; needs silk touch to drop | `J/common/block/CrocodileEggBlock.java:36-133`; `R/data/reanimal/loot_table/blocks/crocodile_egg.json` | Time-of-day incubation |
| RC89 | Eggs can be trampled, but careful players and the parent species are safe | step 1/100, fall 1/3; crocodile and bat never; mobs only with mobGriefing | `J/common/block/CrocodileEggBlock.java:52-87,168-176` | Nest protection rule |
| RC90 | One ostrich egg hatches at any hour and needs solid ground | 1/3 chance per random tick per stage (3 stages); centre support; shape 7×10 px; drops as item without silk touch | `J/common/block/OstrichEggBlock.java:34-139` | Simpler incubator egg |
| RC91 | Egg block models reuse vanilla turtle egg parents | 12 crocodile models are texture swaps of turtle models; 4 random Y rotations per state | `R/assets/reanimal/models/block/`, `R/assets/reanimal/blockstates/crocodile_egg.json` | No new geometry for egg clusters |
| RC92 | A quill platform slows and pricks anything walking through it | face-attached (floor, wall, ceiling), 7 px thick, no collision, speed ×(.75,1,.75), 1 damage with cactus type, motion preserved | `J/common/block/QuillPlatformBlock.java:26-115` | Fence spikes, traps |
| RC93 | Mobs killed by the platform still drop player-kill loot | fake player `ReAnimal_Quill`, UUID 3f6b43f9-bf91-4d81-a152-9b2d7a23f4b7, injected only into the loot drop call | `J/common/block/QuillPlatformDamageSource.java:12-39`; `J/mixin/LivingEntityMixin.java:16` | Automated farms; decide whether we want this |

### 2.11 Items, projectiles, dispensers

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC94 | The ball is charged like a bow and keeps your running speed | speed .25+.75×power plus player motion; use time 72000; trident pose; stack 16 | `J/common/item/BallItem.java:21-67` | Charged throw for bait or darts |
| RC95 | Glow sticks throw, stick (sticky kind) and light your way while held | throw velocity 1, inaccuracy .8; snowball sound; held stick places light every inventory tick; sticky item points to its base item | `J/common/item/GlowStickItem.java:29-92` | One class for plain and sticky variants |
| RC96 | Six eggs can be thrown and may hatch | 1/8 hatch, then 1/32 gives 4 babies; 0-damage hit; 8 item particles | `J/common/entity/egg/ThrowableEggEntity.java:30-80`; `J/common/item/EggItem.java:20-64` | Shared egg projectile base, one class per species is only two getters |
| RC97 | Quill arrows are short-range darts that shatter on impact | extra drag .92 and gravity .03 per tick before vanilla; 8 item particles; discarded unless still piercing; 4 per craft | `J/common/entity/hedgehog/QuillArrowEntity.java:34-60` | Tranquilliser dart ballistics |
| RC98 | Dispensers work for every new item as expected | auto-registers all projectile items; ball custom behaviour; buckets reuse the cod bucket behaviour; pollen reuses bone meal | `J/init/ReAnimalItems.java:237-252`; `J/common/item/BallDispenseItemBehavior.java` | Loop over item list instead of hand registration |
| RC99 | Butterfly pollen works as bone meal | BoneMealItem subclass use | `J/init/ReAnimalItems.java:167` | Creature drop with a vanilla role |
| RC100 | One creative tab lists all items then every potion form | 4 forms × 8 potions | `J/init/ReAnimalCreativeTabs.java:17-42` | Automatic tab |
| RC101 | Item registration keeps a list used later by tab and dispensers | `ALL_ITEMS` | `J/init/ReAnimalItems.java:254-263` | One source of truth |

### 2.12 Effects, potions, damage

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC102 | Quill effect hurts your attacker | reflects 20 % per level of health actually lost, as thorns; ignores thorns to stop loops | `J/common/effect/QuillMobEffect.java:16-34`; `J/mixin/LivingEntityMixin.java:24` | Armour-like reaction |
| RC103 | Cramps slow you and hurt over time | move speed −10 %; damage 1+amp every 25>>amp ticks | `J/common/effect/CrampsMobEffect.java:18-38` | Venom or exhaustion |
| RC104 | Cramps also slow swimming on both loaders | −20 % per level; NeoForge attribute, Fabric mixin on water movement | `Fb/mixin/LivingEntityMixin.java:12-17`; `Nf/ReAnimalNeoForge.java` | Loader parity recipe |
| RC105 | New potions brew from drops | quill 3600 t (long 9600, strong 1800 amp 1); cramps 900 (1800, 432 amp 1); glowing 3600 (9600); reagents quill, sea urchin caviar, jellyfish jelly | `J/init/ReAnimalPotions.java:24-35`; `R/data/reanimal/recipe/brewing/` | Creature-part brewing |
| RC106 | Each spike or sting has its own death message | 6 damage types, exhaustion .1, never scales except starfish attack; cramps bypasses shields; cramps and starfish attack give no knockback | `R/data/reanimal/damage_type/`; `R/data/minecraft/tags/damage_type/`; `J/init/ReAnimalDamageTypes.java:17-45` | Readable deaths per hazard |
| RC107 | Punching a spiky creature hurts only bare-handed melee attackers in reach | empty main hand; excludes projectiles, magic, sonic boom, other spike types; mob melee range or player reach | `J/init/ReAnimalDamageTypes.java:47-62` | Contact-damage filter for spiked dinosaurs |

### 2.13 Ball physics and pet play

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC108 | A ball bounces, rolls, floats and loses speed believably | gravity .04, air drag .99, wall bounce .55, ground .75, ground friction .94, step .5; water xz ×.97, y ×.8 + (fluid height − half height)×.08 | `J/common/entity/ball/BallEntity.java:52-165` | Enrichment props |
| RC109 | Fast balls do not pass through mobs or other balls | swept sphere vs balls, swept inflated box vs non-player mobs, earliest hit wins; impulse = approach×1.55 (halved per ball for ball pairs) | `J/common/entity/ball/BallEntity.java:167-250` | Cheap continuous collision |
| RC110 | Walking into or punching a ball kicks it | foot kick .28, cooldown 8; punch = look×.7 plus .18 up | `J/common/entity/ball/BallEntity.java:252-265,402-445` | Kickable objects |
| RC111 | Clients animate squash and ring from a tiny sync | synced impulse vector + counter; only above speed .08; particle at .45 width along the normal | `J/common/entity/ball/BallEntity.java:267-291` | Event sync without packets |
| RC112 | Squash wobbles and dies out | s = impulse×.34×e^(−.35t)×cos(.7t), t < 10 ticks | `J/common/entity/ball/BallEntity.java:338-342` | Damped spring formula |
| RC113 | A pet hits the ball back so it reaches a moving player | flight ticks 20+0.5×distance; leads player motion; compensates drag and gravity and water; returning state 100 ticks | `J/common/entity/ball/BallEntity.java:372-389` | Aimed lobs for feeding or throwing |
| RC114 | The ball remembers thrower and play state | NBT `Item`, `Thrower`, `PlayHits`, `ReturnTicks`, `LastThrownAt` | `J/common/entity/ball/BallEntity.java:489-504` | Save example |
| RC115 | Fast balls leave a short white trail | only above speed .12 and not carried; length 4; 55→00 alpha; width .1 (ShatterLib) | `J/common/entity/ball/BallEntity.java:506-540` | Speed cue |
| RC116 | Dolphins and tamed wolves play with balls in bouts | duration 400–800, cooldown 600–1200, range 32, search every 20, hit every 20 | `J/common/entity/ball/BallPlay.java:22-113` | Enrichment behaviour with fatigue |
| RC117 | Play varies: volleys, returns, circles | after 2 hits returns to thrower (20-tick aim); 1/6 toss, 1/6 circle 20 ticks radius 1.8 (angle .12t+id), else header up .35/.5; waits 160 | `J/common/entity/ball/BallPlay.java:129-219` | Randomised play script |
| RC118 | Cooldown survives reload | NBT `BallPlayAgainAt`, `BallPlayStoppedAt` | `J/common/entity/ball/BallPlay.java:220-229`; `J/mixin/{Wolf,Dolphin}Mixin.java` | Persist behaviour cooldowns |
| RC119 | A tamed wolf fetches a freshly thrown ball in its mouth and brings it back | priority 6; not sitting, angry or in love; thrown within 200 ticks; ball rides the wolf; dropped within 1.8 of owner | `J/common/entity/ball/WolfPlayWithBallGoal.java:9-137`; `J/mixin/WolfMixin.java:36-42` | Fetch loop |
| RC120 | Dolphins start play when given a ball | goal priority 1, interaction hook | `J/common/entity/ball/DolphinPlayWithBallGoal.java`; `J/mixin/DolphinMixin.java:31-50` | Player-initiated play |

### 2.14 Glow stick entity

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC121 | Sticks bounce a few times then lie down | damping .7, y cutoff .18, up to 2 extra sub-bounces per hit; impact ring above 2×gravity; 0 damage | `J/common/entity/glow_stick/GlowStickEntity.java:47-56,105-186` | Flare physics |
| RC122 | Sticky sticks cling to blocks or animals, then fall off | 600–1200 ticks, re-attach cooldown 20, offset normalised by host width/height and rotated by body yaw; block support checked every 5 ticks | `J/common/entity/glow_stick/GlowStickEntity.java:208-339` | Trackers and darts that ride a moving animal |
| RC123 | Both sides simulate the tumble; the server only syncs the resting pose | settled after >5 rest ticks; synced settled, yaw, tumble; wakes if moved | `J/common/entity/glow_stick/GlowStickEntity.java:340-450` | Low-bandwidth cosmetic physics |
| RC124 | Creatures nudge lying sticks away | after tick 20, velocity away ×.35 plus .2 up | `J/common/entity/glow_stick/GlowStickEntity.java:340-450` | Debris kicked by walkers |
| RC125 | Sticks turn back into an item | after 6000 ticks; NBT `renderYaw`, `renderTumble`, `lifetimeTicks`, `settled`, `stuckFace`, `attachedTo`, `attachedTicks`, `attachedOffset` | `J/common/entity/glow_stick/GlowStickEntity.java:52,460-514,613` | No litter build-up |
| RC126 | A thrown stick stays visible and in sync at long distance | tracking range = max view distance, update every 10 ticks | `J/init/ReAnimalEntities.java:104` | Cost note: beacons only |
| RC127 | Each colour leaves a two-tone trail | length 5; head alpha FF, tail 80 | `J/common/entity/glow_stick/GlowStickEntity.java:648-824` | Projectile readability |

### 2.15 Entity registration and vanilla-mob hooks

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC128 | 19 creatures with hitboxes from 0.5 to 6 blocks tall | width×height: hedgehog .6×.5, ostrich 1.25×2.75, kiwi .5×.6, pigeon .5×.65, toucan .5×.9, butterfly and dragonfly .5×.45, capybara 1.1×1, red panda .8×.65, meerkat .6×.55, seal 1.1×.9, hippo 1.5×1.75, crocodile 1.5×.6, giraffe 1.75×6, vulture .9×1.75, penguin .6×1.2, urchin .5×.65, starfish .75×.35, jellyfish 1×1 (eye .5) | `J/init/ReAnimalEntities.java:78-97` | Size table |
| RC129 | Small projectiles cost little network | eggs and droppings: tracking 4, update 10; arrow 4/20; ball 8/2 | `J/init/ReAnimalEntities.java:98-106` | Tracking budget by type |
| RC130 | Bees flee hedgehogs | priority −1, 5 blocks, speeds 1 / 1.4 | `J/mixin/BeeMixin.java:20-23` | Add fear to vanilla mobs |
| RC131 | Polar bears hunt seals | target priority 3, babies excluded | `J/mixin/PolarBearMixin.java:20-30` | Food-web hook into vanilla |
| RC132 | Red pandas walk through leaves | collision shape emptied for that entity context | `J/mixin/EntityCollisionContextMixin.java:19` | Forest movement for large or climbing animals |
| RC133 | A hedgehog can sit on a player's head and clients stay in sync | bypasses the can-serialize check for riding; resends passenger packet | `J/mixin/EntityMixin.java:16-26` | Player-as-vehicle fix |
| RC134 | Ground mobs of this mod keep valid stroll targets | adjusts `isStableDestination` for own namespace only | `J/mixin/PathNavigationMixin.java:21-32` | Scope global mixins by namespace |
| RC135 | Hedgehog fear is sensed cheaply | scan every 5 ticks, memory 80 | `J/init/ReAnimalSensorTypes.java:16-17` | Custom danger sensor |

### 2.16 Shared movement and behaviour utilities (common/entity root)

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC136 | Creatures path across floors, walls, ceilings and around corners | A* over (cell, position, face) points; max nodes ceil(16×range); grip reach .125; corner nodes; path type interop with vanilla | `J/common/entity/SurfaceNavigation.java:37,154-265,457-628` | Climbing small dinosaurs |
| RC137 | Pathfinding never loads chunks | collision view returns nothing for unloaded chunks; ground height falls back | `J/common/entity/SurfaceNavigation.java:58,244-247,629-676` | Adopt for all custom searches |
| RC138 | Path rebuilds are rate limited | at most every 20 ticks, else delayed | `J/common/entity/SurfaceNavigation.java:286-309` | Repath throttle |
| RC139 | A tight leash cancels climbing | flag from elastic pull | `J/common/entity/SurfaceNavigation.java:66-76` | Leash-safe custom movement |
| RC140 | Bottom-crawlers move slowly on any submerged face | speed ×.04; water only | `J/common/entity/AquaticSurfaceNavigation.java:17-68` | Sea-floor crawlers |
| RC141 | A creature on a wall has a hitbox turned to match | box rotated onto the face; own in-wall test | `J/common/entity/BodyBounds.java:12-28` | Prevents false suffocation |
| RC142 | Climbers wander to random reachable surfaces | 10 random cells | `J/common/entity/SurfaceStroll.java:20-54`; `SurfaceMoveToTargetSink.java`; `SurfaceClimber.java`; `SurfaceGrazer.java` | Small interfaces mark capability |
| RC143 | Animals graze blocks: walk over, chew with particles, block is eaten | chew 60–100, cooldown 200–400, search every 20 in follow range; particles and sound every 4 ticks; mobGriefing gate; food by block tag | `J/common/entity/EatBlockOnSurface.java:29-178` | Herbivore browsing |
| RC144 | Stranded swimmers go back to water | activates SWIM activity, search every 20 | `J/common/entity/ReturnToWater.java:15-54` | Amphibious recovery |
| RC145 | Waders pick shallow water and a path that stays shallow | retry 400–800, radius 8, at most 8 paths, water malus set to 0 during search | `J/common/entity/SeekShallowWater.java:20,43-120` | Wading feeders, drinking |
| RC146 | Land strolls stay near remembered water | remembers water within 16; random land point 10/7 | `J/common/entity/ShoreStroll.java:14-66` | Keep herds near water cheaply |
| RC147 | Animals notice threats including incoming projectiles; hunters check prey validity | box by horizontal/vertical range; shared panic activity | `J/common/entity/BrainUtil.java:21-42` | Shared brain helper |

### 2.17 Spawning, tags, data

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC148 | One JSON list drives spawns on both loaders | 21 rows: biome tag, entity, weight 8–25, group 1–12; Fabric reads at run time, NeoForge datagen turns it into biome modifiers | `R/reanimal/biome_spawns.json`; `J/init/BiomeSpawn.java:19-38`; `Fb/ReAnimalFabric.java`; `Nf/data/ReAnimalBiomeModifiers.java:23-35` | Single source for spawns |
| RC149 | Spawn weights by creature | butterfly 16 (3–7); capybara 10 (2–4); crocodile, dragonfly, hippo 10 (2–5); giraffe, ostrich 10 (1–3); hedgehog 10 (2–5); jellyfish 25 (2–10); kiwi 10 (3–5); toucan 10 (2–4); meerkat, red panda 8 (1–3); penguin 10 (3–7); pigeon 10 (4–12); urchin and starfish 25 (3–5 beach, 3–6 ocean); seal 20 (3–6); vulture 10 (1–5) | `R/reanimal/biome_spawns.json` | Weight reference |
| RC150 | Each animal spawns only on fitting ground and in light above 8 | 6 block tags (jungle adds podzol, swamp adds mud, savanna adds coarse dirt and stone, penguin adds sand, snow, ice); stone only in windswept savanna under sky | `J/init/ReAnimalSpawnPlacements.java:47-87`; `R/data/reanimal/tags/block/` | Tag-driven spawn surfaces |
| RC151 | Seals and penguins can spawn on ice | custom placement type: on ice with two free cells, else normal ground | `J/init/ReAnimalSpawnPlacements.java:26-45` | Custom placement type |
| RC152 | Every species diet is a tag a pack can change | 19 item food tags, block food tags (giraffe leaves, urchin kelp and seagrass, starfish corals), prey entity tags, `hedgehog_diggable`, `red_panda_climbable` | `R/data/reanimal/tags/`; `J/init/ReAnimalTags.java` | Diet as data |
| RC153 | New creatures behave right with vanilla and other mods | aquatic, arthropod, can-breathe-underwater, frog food; arrows, eggs, meat; `c:` eggs and raw/cooked meat | `R/data/minecraft/tags/`; `R/data/c/tags/` | Compatibility tag checklist |
| RC154 | Drops are meat, parts and feathers, cooked if the animal burns | counts 1–4 with looting +0–1; fire or a `smelts_loot` weapon cooks; giraffe leather 0–4, hippo 0–2; ostrich feathers 3–6 | `R/data/reanimal/loot_table/entities/` | Loot template |
| RC155 | Meats give different food value | raw 2–3 hunger; cooked hippo 10/14.8, crocodile 9/12.8, capybara, seal, giraffe 8/12.8, ostrich 6/7.2, hedgehog and kiwi 5/6, pigeon and toucan 5/5; raw starfish caviar gives Poison 200 t | `J/init/ReAnimalItems.java:206-232` | Food tiers by animal size |

### 2.18 Crafting, progression, achievements, text

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC156 | All meats cook in furnace, smoker and campfire | 200 / 200 / 600 ticks, xp .35 | `R/data/reanimal/recipe/cooked_*` | Standard trio |
| RC157 | Items come from creature parts | light blue stick: iron nugget, jelly, nugget → 4; 8 sticks + slime ball → 8 sticky; quill + stick → 4 arrows; 3 quills + 3 planks → platform | `R/data/reanimal/recipe/` | Drops feed crafting |
| RC158 | Any stick can be re-dyed to any other colour | 32 shapeless recipes; input lists the 15 other colours so dyeing never wastes a dye | `R/data/reanimal/recipe/*glow_stick_dye_*` | Recolour without no-op recipes |
| RC159 | Recipes unlock when you hold the key ingredient | 85 recipe advancements, inventory-changed or recipe-unlocked; none has a display | `R/data/reanimal/advancement/recipes/` | Recipe book support |
| RC160 | There are no achievements, quests or guide; the loop is find animal → drop → craft or brew | zero display advancements | `R/data/reanimal/advancement/` | Gap we should fill in our park |
| RC161 | Brewing is pure data | 40 JSON `brewing` recipes, including splash and lingering conversions written out one by one | `R/data/reanimal/recipe/brewing/` | 26.3 only; check 26.2 support before copying |
| RC162 | Item models are near-zero effort | 89 single-model definitions; the ball is a composite of 4 selects on custom-model-data index 0–3, 16 cases each | `R/assets/reanimal/items/`; `R/assets/reanimal/models/item/ball/` | Data-only multi-colour item |
| RC163 | 9 languages | en_us 227 keys; others miss 28–109 | `R/assets/reanimal/lang/` | Add a key-parity check |

### 2.19 Code structure, build, multiloader

| # | Mechanic | Numbers and data | Where | Use |
|---|---|---|---|---|
| RC164 | One source tree builds both loaders | convention plugins; loader modules compile common sources directly; a loader attribute stops mixing | `buildSrc/src/main/groovy/multiloader-{common,loader}.gradle`; `common/build.gradle:33-62` | Compare with our set-up |
| RC165 | Repositories are restricted to their own groups | exclusive content blocks | `settings.gradle:5-20`; `multiloader-common.gradle:21-50` | Supply-chain hygiene and faster resolve |
| RC166 | Versions live in one file and are expanded into metadata | `gradle.properties`, processResources expand | `gradle.properties`; `multiloader-common.gradle:87-119` | Single version source |
| RC167 | Tool versions | Loom 1.18.4, ModDevGradle 2.0.148, Gradle 9.7.0, NeoForge 26.3.0.76, Fabric API 0.162.0, loader 0.19.5, Sodium 0.9.3-beta.1, Jade 26.3.5, JEI 31.15.0.79, REI 26.3.823; 3 GB heap, parallel, daemon off | `build.gradle`; `gradle.properties`; wrapper properties | Version reference |
| RC168 | Generated data goes into the jar from a separate source set | `generatedData` source set fed by `runData` | `neoforge/build.gradle:18-77` | Keeps generated files out of git |
| RC169 | Both access formats are kept side by side | access widener + access transformer; a few members (sensor type constructor, navigation target, pierce set, render type state) | `R/reanimal.accesswidener`; `R/META-INF/accesstransformer.cfg` | Small access surface |
| RC170 | Loader differences are injected as functions | fake player provider, tracking-players provider set by each loader | `J/common/entity/PerchObservation.java:31`; `J/common/block/QuillPlatformDamageSource.java:21`; `Fb/ReAnimalFabric.java`; `Nf/ReAnimalNeoForge.java` | No platform library needed |
| RC171 | Registration is plain static init in ordered classes | one class per registry, common `init()` | `J/ReAnimal.java`; `J/init/` | Simple, readable |
| RC172 | Optional mods are compile-only and isolated | Sodium, Jade, JEI, REI in their own packages; Sodium also runtime in dev | `common/build.gradle:16-29`; `fabric/build.gradle:12-18` | Soft-dependency layout |

## 3. How it works

### HG. Coloured glow (RC1–RC19)
State per source (keyed by entity id): block position, RGB, range, reach map, last dirty tick, last flood tick, last seen tick, last published source.
Each client tick, after the level ticks:
1. Collect candidates: glow sticks and jellyfish from the render list; players holding a stick if their glow-light block exists.
2. New source: flood, mark sections dirty. Existing: if position, colour or range changed and (player or 4 ticks since last dirty), re-flood and dirty both old and new areas. Every 20 ticks re-flood; dirty only if the map differs.
3. Sources not seen stay 8 more ticks, then are removed and their area dirtied.
4. Publish an immutable array.
5. If the lightmap's sky-only column changed, dirty all source areas, at most every 4 ticks.

Flood: queue from the source cell with level 17; neighbour level = level − max(1, dampening); keep the highest level per cell. Full block shapes and face occlusion are ignored.

Tint at a point p with packed light L:
- For each source: share = (range − distance)/range. Skip if share ≤ 0 or reach(p) ≤ 0. share = min(share, (reach+1)/range). total += share; rgb += colour × share.
- hue = rgb / max channel. amount = min(1, total / (smoothBlockLight(L)/240)) × smoothstep(total / 0.1).
- From the CPU lightmap (bilinear): lit = sample(block, sky); background = sample(0, sky). contribution = max(0, 1 − background/lit) per channel. channel multiplier = 1 − amount × contribution × (1 − hue channel). Multiply into the vertex colour.

The tint only removes colour (never adds brightness); the glow-light block supplies brightness.

CPU lightmap: repeats vanilla's curve over 16×16: brightness v/(4−3v); block tint pushed toward white by 0.9×(2b−1)²; sky factor; boss darkening 0.3/0.4/0.4; darkness effect subtraction; gamma boost 1+g×(i+i²+i³). It must be re-checked on every Minecraft update.

Cost: scan of all rendered entities each tick (no distance cull, no source cap); a flood visits a few thousand cells; re-mesh of 27–64 sections per dirty event; per tinted vertex or submit, O(sources) with 8 hash lookups each.

### HB. Ball physics and squash (RC108–RC113)
Tick: apply gravity or water buoyancy → move → swept entity test (if hit, place at hit time, apply impulse, stop) → else reflect each blocked axis with its damping, apply friction .94 on ground or drag .99. Vertical bounce only if fall speed > 0.08.
Return lob: n = 20 + ceil(0.5 × distance); target = player position + horizontal motion × n at half height; drag sum d = (1 − .99ⁿ)/(1 − .99); vx = dx/d; vz = dz/d; vy = dy/n + .04×(n+1)/2; in water, invert the water step.

### HP. Observed perch (RC59–RC70)
Server: brain picks a host and flies near → picks an observer (nearest tracker of animal and host) → syncs seed + host + observer id.
Client (observer): build the animal's seated volumes once per renderer/variant; capture the host's cubes and opaque areas; for each up-facing face, for 5 yaws (1 random, 4 aligned), a grid of 2×ceil(faceSize × freeSpace / (2 × animalWidth)) cells per axis; reject cells that overlap occupied slots, the host or blocks; choose by seeded random rank (or nearest to contact). Store (bone, cube, face, local anchor, yaw). Report AVAILABLE / BLOCKED / UNREADABLE with body-relative offset and normal.
Server: validate and seat. Every client then re-finds that cube each frame and applies its matrix, so the animal follows the animation.

### HL. Self-removing light (RC86, RC87)
Owner calls place-and-refresh every tick. Block entity holds "requested level", reset to −1 after each tick. Ticker: −1 → replace with the fluid or air; else apply the level if changed. A crash or unload leaves a block that removes itself on its first tick after reload.

### HR. Surface navigation (RC136–RC138)
Points are (block cell, exact position, supporting face). Priority queue on cost + distance, with an optional caller bias. Neighbours: same-face adjacent cells, the cell past an outer edge, and downward cells when unsupported; reject beyond max length from the mob; connect only if the swept box is clear and support is continuous; insert a corner point when the face changes. Per-search cache of points per cell. The result is a normal vanilla `Path` with extra surface nodes.

## 4. Faults not to copy

| # | Fault and in-game symptom | Where |
|---|---|---|
| RC173 | Glow sources have no cap and no camera-distance cull: many thrown sticks cause continuous section re-meshing and low FPS | `C/light/ColoredGlow.java:50-102,310-319` |
| RC174 | Fluid tinting does not use the near-block early-out, so every fluid vertex computes the tint while any source exists (large oceans cost more) | `J/mixin/client/FluidRendererMixin.java:32` |
| RC175 | Flood ignores shape occlusion: slabs, stairs and closed thin blocks can leak colour [inf] | `C/light/GlowReach.java:24-45` |
| RC176 | No Iris or shader-pack handling; the tint may look wrong or double with shaders [inf] | no Iris code anywhere in the repo |
| RC177 | Sodium mixins target method names by string while the mixin config is required with defaultRequire 1 and has no plugin gate: a Sodium rename would stop the game at start [inf] | `J/mixin/sodium/`; `R/reanimal-common.mixins.json:2,33` |
| RC178 | The stick colour is kept in several parallel if-chains/tables (light colour, trail head, trail tail): adding a colour means editing all; the black trail head is pure black and nearly invisible | `J/common/entity/glow_stick/GlowStickEntity.java:654-766`; `C/light/GlowColors.java:34-55` |
| RC179 | Variant texture ids are built anew on every lookup for non-pigeons: needless per-frame garbage | `C/model/AnimalVariantTextures.java:24-26` |
| RC180 | A perched animal makes the client re-capture the whole host model every frame: several perched animals on many hosts cost frame time | `C/renderer/ObservedPerch.java:173-198` |
| RC181 | Perching needs a connected tracking client to work; the server trusts that client for the position within bounds | `J/common/entity/PerchObservation.java:39-69` |
| RC182 | Perch report result id is read with an unchecked array index: a malformed packet raises a decode error | `J/common/entity/PerchReport.java:38-42` |
| RC183 | Block food search runs a path test per matching block across the whole follow range every 20 ticks: server spikes near dense kelp or leaves | `J/common/entity/EatBlockOnSurface.java:60-95` |
| RC184 | Path priority bias is computed inside the queue comparator, repeating the work on each comparison | `J/common/entity/SurfaceNavigation.java:154-200` |
| RC185 | Water creatures have an always-true spawn rule: urchins, starfish and jellyfish spawn in any water the biome allows | `J/init/ReAnimalSpawnPlacements.java:65-67` |
| RC186 | All crocodile hatchlings share one z offset and are 0.2 apart: they spawn overlapping and shove each other | `J/common/block/CrocodileEggBlock.java:107-116` |
| RC187 | Picking up a ball with a full inventory still reports success, so the player gets a swing and nothing happens | `J/common/entity/ball/BallEntity.java:446-453` |
| RC188 | Czech lang has 6 wrong keys (spaces or doubled words): raw keys show in game; 5 languages carry keys for a potion that does not exist | `R/assets/reanimal/lang/` |
| RC189 | 40 hand-written brewing files and 32 near-identical dye recipes with no generator: easy to drift | `R/data/reanimal/recipe/` |
| RC190 | No automated tests and no data validation step | repo root |
| RC191 | `pack.mcmeta` declares format 18 on a 26.3 mod (loaders tolerate it, but it is stale) | `R/pack.mcmeta` |

## 5. Ten strongest ideas
1. RC65/RC71: read the host's real rendered cubes so riders, birds, darts and trackers stick to an animated dinosaur.
2. RC10/RC9: coloured dynamic glow by vertex multiplication, no shaders, daylight-aware (add a source cap and distance cull).
3. RC86: self-removing invisible light block for torches, headlamps and flares.
4. RC43: auto-fit any item into a mouth by its bounding box.
5. RC72: art-free pixel shockwave ring aligned to the impact surface, driven from a model locator (RC40).
6. RC29/RC30: one head-look helper with per-state follow/keep/reset modes and per-species clamps.
7. RC74: long-lived ground decals as particles for dung and footprints.
8. RC64/RC63: validated "ask one client" protocol for geometry only clients have.
9. RC148: one spawn JSON feeding both Fabric and NeoForge.
10. RC137/RC138: searches that never load chunks, with a 20-tick repath limit.
