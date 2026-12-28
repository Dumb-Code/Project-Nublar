# ACR 0.5.0: client, rendering, world generation, blocks, items, events, data

## 1. Scope and coverage

Mod: Alex's Caves Revitalized 0.5.0 (Forge 1.20.1 addon to Alex's Caves, uses Citadel; All Rights Reserved). Own words and numbers only. Java paths are relative to `acr_src/com/alexscavesrevitalized/`; data and asset paths start with `acr_jar/`. Line numbers are from the decompiled files. A range or a bare first line means "whole class or block".

Method names were re-checked after the decompiler name fix: the Mth, level, block-state and pose calls behind the formulas and conditions below were read again from the corrected files.

Read: 238 Java files in scope (root 1, client 100 incl. 39 model files, mixin 52, server non-entity 85) plus 3 support files from server/entity/util, and about 698 non-binary data, asset, lang, shader, resource pack and metadata files. Generated model files: mesh and keyframe Base64 is bulk output; the generator pattern and the clip inventory are described instead.

Not read: server/entity (80 files) and 12 creature-behaviour mixins (other agent's scope); 309 binary files (textures, sounds).

## 2. Ledger

### World generation: sub-biome field and terrain foundation

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB1 | Each Primordial Cave is split into regions by one analytic field around the cave centre | axis = waterway axis, else angle = seeded(seed ^ chunkPosLong(caveX,caveZ))*2pi; region ids 0 native, 1 aquifer, 2 river, 3 scrub, 4 volcanic | server/level/feature/PrimordialSubBiomeField.java:9-104 | Split a park biome or island into habitat zones from one pure function, with no saved map |
| CB2 | Scrub band boundary wiggles and fades | along=-dx*az+dz*ax; d=dx*ax+dz*az-8 sin(along/64); fade=1-smooth((abs(d)-8)/24); noise 7*n(31)+2.5*n(12), offset seed&32767 | server/level/feature/PrimordialSubBiomeField.java:53-65 | Organic zone borders from two noise octaves plus a sine |
| CB3 | Biome tests run at quart centres | x=(x&-4)+2; exclusion padding 5 blocks | server/level/feature/PrimordialSubBiomeField.java:67-104 | Test at the centre of the 4x4x4 biome cell to avoid edge flicker |
| CB4 | Lava left at the world floor by the cave generator is sealed | up to minBuildHeight+13: air or lava becomes deepslate or blackstone | server/level/feature/PrimordialSubBiomeGenerator.java:39-70 | Seal a floor under a terraformed area |
| CB5 | Sub-biome borders blend instead of stepping | 14x14 quart parent mask (pad 5), 6x6 distance grid = clamp(4*dist-2,0,16), search radius 4 (max squared 21), bilinear + smoothstep, /16; all-parent chunk short-cuts to 16 | server/level/feature/SubBiomeBoundary.java:11-70 | Cheap blend weight for any painted region |
| CB6 | Shared foundation heights under all sub-biomes | constants in one class | server/level/feature/SubBiomeFoundation.java:5-22 | Keep cross-zone floor levels in one place |
| CB7 | Floor and ceiling envelope stops lava and water seams between chunks | lava ceiling minBuild+10, minimum bed +3, dry bed >= fluid+2, samples the 4 in-chunk neighbours | server/level/feature/SubBiomeTerrainEnvelope.java:14-72 | Envelope rule for moats: dry land always above water by 2 |
| CB8 | Features only run where a parent-biome quart exists; cave info missing falls back to a ring search | early exit; ring radius 1..6 quarts | server/level/feature/PrimordialWaterwaysFeature.java:28-256 | Early-out test first in any large feature |
| CB9 | Fixed pass order per chunk | seal floor, volcanic, scrub, then paint only if no layout or centre distance>266, else 16x16 native floors, per column blend noise 17 and detail noise 6, open basin, hill, river, vegetation flush, biome paint | server/level/feature/PrimordialWaterwaysFeature.java:28-256 | One orchestrating feature with explicit pass order beats several placed features |
| CB10 | One guaranteed boss creature per waterway | 1 Quakeosaurus at shore chunk (local z=-24), persistence required | server/level/feature/PrimordialWaterwaysFeature.java:234-252 | Guaranteed landmark creature spawn at generation |

### World generation: waterways layout (river, hill, footprint lake, rear ocean)

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB11 | The whole map is an analytic layout in rotated local coordinates | river y -39, hill height 50, pool y -11 depth 41, shore 12, river half width 4.5, extent 250, bank 40, ocean shell 10, radius 88, top 69, bottom -64, triangle footprint rear -76 front 82 half base 82, 14 spire positions, wall default 94 | server/level/feature/PrimordialWaterwaysLayout.java:6-38 | Author a park landmark as maths, not as a saved structure |
| CB12 | Orientation chosen by a splitmix hash, columns rotated into local space | horizontal scale applied to local x,z | server/level/feature/PrimordialWaterwaysLayout.java:83-99 | Same layout reads different per world |
| CB13 | Central hill is a triangle signed-distance field with ridge and terrace | smooth(-edge/22)*36, ridge 50 at local (0,-43) radius 26, terrace 32 | server/level/feature/PrimordialWaterwaysLayout.java:124-147 | Plateau and ridge shaping for a lookout hill |
| CB14 | The pool is shaped like a dinosaur footprint | SDF = heel ellipse + 3 tapered toes, ×1.5, then ×1.55 x and ×1.42 z, centre z=17 | server/level/feature/PrimordialWaterwaysLayout.java:362-376 | Footprint-shaped lagoon from a handful of SDF primitives |
| CB15 | River is 3 branches merged smoothly | angles -pi/2 ± 0.95 plus sine meanders, smooth-min radius 3.5, half width 4.5+0.95e+0.25d | server/level/feature/PrimordialWaterwaysLayout.java:428-462 | Smooth-min gives natural confluences |
| CB16 | River cross-section and moat | depth (5+0.5e)*(1-r^2); moat band separates hill from land | server/level/feature/PrimordialWaterwaysLayout.java:407-421; server/level/feature/PrimordialWaterwaysLayout.java:525-529 | Parabolic bed profile for water features |
| CB17 | Pool bed eases down fast near the rim | depth factor 1-(1-t)^2.3 over 18 blocks | server/level/feature/PrimordialWaterwaysLayout.java:464-476 | One exponent gives a swimmable shelf |
| CB18 | Existing relief is preserved where it is higher than the carve | blend with native height | server/level/feature/PrimordialWaterwaysLayout.java:510-514 | Carve without flattening the surroundings |
| CB19 | Water only placed where blend weight is nearly full | wetBlend >= 0.98, plus an isolated-column rejection | server/level/feature/PrimordialWaterwaysLayout.java:521; server/level/feature/PrimordialWaterwaysLayout.java:544 | Stops single floating water columns at feature edges |
| CB20 | Rear ocean: a tapered underwater chamber behind the lake | roof 51-15r^2, bed profile, radius from taper L183-197; spire summit roof L309-335 | server/level/feature/PrimordialWaterwaysLayout.java:183-197; server/level/feature/PrimordialWaterwaysLayout.java:309-335 | Deep-water lagoon for marine reptiles |
| CB21 | Winding underwater passage joins pool and ocean | starts z=22, sinusoidal centre line, radius about 4.8, centre y -34, chamber joined by smooth-max 9 | server/level/feature/PrimordialWaterwaysLayout.java:211-248 | Swim-through tunnel between enclosures |
| CB22 | Sandstone strata repeat vertically | every 20 blocks starting y=62 | server/level/feature/PrimordialWaterwaysLayout.java:337-352 | Banded cliff materials by y modulo |

### World generation: placement search and caching

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB23 | The expensive layout plan is computed once per cave and cached | WeakHashMap per ServerLevel; bounded ConcurrentHashMap + FIFO memo: plans 64, ocean tiles 256, samples 16384 | server/level/feature/PrimordialWaterwaysPlacement.java:27-346 | Bounded memo for any per-region plan used by many chunks |
| CB24 | Ocean candidates are searched per coarse tile, not per chunk | tile 128, padding 160*scale+128, step 32*scale | server/level/feature/PrimordialWaterwaysPlacement.java:29 | Coarse-tile cache keeps every chunk's test cheap |
| CB25 | Layout orientation is searched, not assumed | 16 angles at pi/8; march rear 8..768 until biome ends; boundary must be 88..<768; setback 0..48 step 8; shift = boundary-90-setback | server/level/feature/PrimordialWaterwaysPlacement.java:125 | Fit a large enclosure into whatever terrain exists |
| CB26 | Candidates are scored on wall support and penalised near the volcano | samples y -52,-39,-11,-10,1; hill grid 8, footprint grid 4; score = wallHits*10 - setback - 0.01i - 120(1-abs cos) - (192-dist)*8 near the lake | server/level/feature/PrimordialWaterwaysPlacement.java:125 | Scored placement for park landmarks |
| CB27 | Placement can be predicted before terrain exists, so other features avoid it | intersects(pos, radius, waterways, scrublands); excludesCabin reruns the search | server/level/feature/PrimordialPlacementPrediction.java:1-131 | Deterministic prediction instead of reading neighbouring chunks |

### World generation: terrain writing and safety

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB28 | Biome and region lookups cached per chunk | quart byte cache L65-92 | server/level/feature/PrimordialWaterwaysTerrain.java:65-92 | Never call the biome source once per block |
| CB29 | Strata noise computed once per column and reused | L564-578 | server/level/feature/PrimordialWaterwaysTerrain.java:564-578 | Lift noise out of the y loop |
| CB30 | Single guarded set() for all terrain writes | never replaces bedrock, volcano blocks or block entities; lava only into non-air non-water | server/level/feature/PrimordialWaterwaysTerrain.java:128-142 | One write choke-point protects other content |
| CB31 | Only a writable vertical band per column is touched | computed band from envelope | server/level/feature/PrimordialWaterwaysTerrain.java:144-163 | Bound the y loop |
| CB32 | Open basin clears headroom above water | L165-197 | server/level/feature/PrimordialWaterwaysTerrain.java:165-197 | Guarantees breathing space over lagoons |
| CB33 | Rear ocean written by a voxel loop with a water ceiling | y -64..69, ceiling surface-20, roof seal 4 | server/level/feature/PrimordialWaterwaysTerrain.java:199-354 | Flooded caverns need a sealed roof margin |
| CB34 | Inner cliff walls get needles and mixed stone | calcite needles, calcite/andesite/tuff mix | server/level/feature/PrimordialWaterwaysTerrain.java:400-437 | Wall dressing by noise |
| CB35 | Ocean wall is connected to real rock | march up to 128; -9 means carve | server/level/feature/RearOceanWallConnection.java:9-24 | Close gaps between a generated wall and natural terrain |
| CB36 | Plants blocking the underwater passage are removed afterwards | L443-467 | server/level/feature/PrimordialWaterwaysTerrain.java:443-467 | Clean-up pass for navigable routes |
| CB37 | Foundation filled under the hill and native floor found robustly | native floor = longest open run >=4 with solid floor, limit 25 | server/level/feature/PrimordialWaterwaysTerrain.java:678-753 | Find cave floors by longest air run, not first air block |
| CB38 | River banks are carved and lined | carve within 12 of water, packed mud 2 deep, water up to -39 | server/level/feature/PrimordialWaterwaysTerrain.java:755-815 | Muddy banks around park water |
| CB39 | Later decoration cannot damage the finished ocean | per-chunk BitSet of protected cells, WeakReference+ReferenceQueue, cap 4096; mixin cancels later setBlock and entity adds; subterranodon egg becomes trekjara egg in scrublands | server/level/feature/RearOceanProtection.java:22-170; mixin/RearOceanWorldGenMixin.java:1-77 | Protect a built enclosure from later worldgen |
| CB40 | Chunk biomes are repainted to the sub-biome after carving | rewrites section quarts where >=8 of 16 columns agree, priority 4,1,3,2; y -59..89; aquifer -51..21 or water above; marks unsaved | server/level/feature/SubBiomePainter.java:24-210 | Biome-driven ambience and spawns follow the built shape |
| CB41 | Caves are made bigger and further apart | ACBiomeRarity size × horizontalScale, separation += difference; config largerCaves default true, scale 2 if spec unloaded | mixin/CaveBiomeSizeMixin.java:1-31; server/config/RevitalizedConfig.java:28 | Scale region rarity and size together so density is unchanged |

### World generation: scrublands canyons, hoodoos, needles

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB42 | Parallel meandering canyons | spacing 118; meander 22 sin(a/55+p)+7 sin(a/27-p); bed half width 8±3; wall +15±4; stepped profile 1 to 0.64 over 5, factor 0.82; max depth 0.72..1.0 via sin(a/82) | server/level/feature/ScrublandsCanyons.java:5-38 | Badlands canyon network from pure maths |
| CB43 | Canyon floor target from two noise octaves | -29+8*n(65)+4*n(31), at least 10 below ceiling | server/level/feature/ScrublandsTerrain.java:277 | Walkable rolling floor |
| CB44 | Canyon grading refuses to destroy ores and block entities | L269-333 with a dry-bed rule | server/level/feature/ScrublandsTerrain.java:269-333 | Never carve away player-relevant blocks |
| CB45 | Thin stray spikes are trimmed | remove columns >=6 above target when 4 neighbours are lower | server/level/feature/ScrublandsTerrain.java:397-482 | Post-pass to remove noise artefacts |
| CB46 | Openings only where the cavity is tall enough | tallest run >=12 | server/level/feature/ScrublandsTerrain.java:167-198 | Gate features by headroom |
| CB47 | Rock is re-skinned by type | limestone to siltstone, sandstone to red sandstone, grass to scrubsilt or siltstone, moss and gravel to scrubmoss; red stripe 2 of every 11 layers | server/level/feature/ScrublandsTerrain.java:499 | Palette swap gives a new biome from old shapes |
| CB48 | Hoodoos grow from connected interior columns | column qualifies when >=5 of 8 rays hit air within 32 (step 2) including >=1 opposite pair; max 3000 columns, span 80; open perimeter >=3 sides and >=4 samples >=14 air | server/level/feature/ScrublandsSpires.java:1-327 | Rock pillars placed where they read well |
| CB49 | Hoodoo height and radius profile | floor = median, ceiling = 75th percentile; height 0.4..0.71 of cavity (min 7, <= cavity-8); radius 1-2t below 0.18, 0.64 to 0.4 by 0.55, 0.4 to 0.27 by 0.8, 0.3 cap below 0.9, 0.22 to 0.12 top; tier sine, drift 0.2t | server/level/feature/ScrublandsSpires.java:1-327 | Stylised pillar silhouette from one table |
| CB50 | Native bowl carving is overridden to leave pillars | per-level memo 512 chunks; scan -24..40 step 2; roof drop 10d^3; protects river <16.5 and hill <12 | server/level/feature/ScrublandsHoodooCarving.java:1-165; mixin/VolcanicBowlMixin.java:118 | Change another generator's carve test instead of repairing after |
| CB51 | Existing structure pieces are read through a mixin interface | bowl centre, height, radius | server/level/feature/NativeDinoBowlGeometry.java:1-12; server/level/feature/ScrublandsBowlField.java:19-130 | Expose geometry from a base mod cleanly |
| CB52 | Cave bowl widens smoothly near the volcanic field | edge weight smooth(depth/24); radius noise pushed toward 1.18 by smooth(vertical/0.42); noise sampled with y*0.1, scale 40 | server/level/structure/VolcanicBowlShape.java:1-21; mixin/VolcanicBowlMixin.java:63-191 | Open space around a set piece without new carvers |

### World generation: volcano and volcanic fields

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB53 | Exactly one central volcano per cave | nearest site within ±4 chunks; biome within 30 at y -34 must be all primordial; cache 128 per BiomeSource | server/level/structure/CentralVolcanoPlacement.java:1-180 | One-per-region landmark without saved data |
| CB54 | Volcano size is seeded | radius 42+rand[0,15), height 42+rand[0,15)+5+rand[0,5), centre y -34, piece radius ceil(r*1.47/16) | server/level/structure/CentralVolcanoPlacement.java:1-177 | Size variation with fixed bounds |
| CB55 | Volcanic field outline is a lobed circle with tongues | 100+6 sin3θ+4 cos5θ, 6 tongues reaching 145..161, smooth union 5, ThreadLocal last profile, hard max 170 | server/level/structure/VolcanicFieldsBoundary.java:5-90 | Irregular territory border for a few trig calls |
| CB56 | Lava streams, crater and ponds come from one profile object | 3 streams at 2pi/3 + 0.12 sine; cone (1-r)^1.55; crater max(4.5,0.17r); pond at r 0.98 radius max(3,0.075r); obsidian ring 0.94..1.055 | server/level/structure/VolcanoProfile.java:1-491 | Deterministic volcano for any chunk order |
| CB57 | Lava paths never climb | monotonic non-rising surface along each path; spillways r>=0.72 width 1..5.5; source every >=3 cells or >=2 before a drop | server/level/structure/VolcanoProfile.java:1-491 | Fluid channels that do not backflow or flood |
| CB58 | Volcano chunk build | basalt layering sin(0.48y+1.7 sin3θ)+0.35 cos7θ; spikes 2..5 where <-0.92; smooth basalt knobs >0.65; VOLCANIC_CORE at centre; lava 5 deep in crater, 1 elsewhere | server/level/structure/VolcanoTerrain.java:27-141 | Strata bands on a cone |
| CB59 | Fluid ticks only scheduled for real sources | scheduleTick delay 1 for flow or feed sources; writes use flag 128 | server/level/structure/VolcanoTerrain.java:131 | Avoid a tick storm when a chunk loads |
| CB60 | Base mod volcano structure is re-placed by code | structure_set spacing 1 separation 0, mixins steer placement and pieces | mixin/CentralVolcanoStructureMixin.java:1-56; mixin/VolcanoStructurePieceMixin.java:1-53; acr_jar/data/alexscaves/worldgen/structure_set/volcano.json | Take over a structure's placement rule |
| CB61 | River level precomputed for a chunk plus margin | 28x28 grid, margin 6 | server/level/feature/VolcanicFieldsTerrain.java:148-154 | Precompute neighbourhood heights once |
| CB62 | Stepped flowing-lava falls are pre-built | falling level 8 where upstream is higher else 2; flowing ticks scheduled | server/level/feature/VolcanicFieldsTerrain.java:613 | Waterfalls exist at generation, not after an update |
| CB63 | Delta decoration | terraces noise32; fissures abs(noise19)<0.065 with primal magma 1..2 deep; roof teeth <=9; banked lava channels | server/level/feature/VolcanicFieldsTerrain.java:1-632 | Ground dressing for a hazard zone |
| CB64 | Basalt columns on a jittered grid | cell 11, 3 of 4 cells used, peak 4..11 | server/level/feature/VolcanicFieldsShape.java:18-45 | Column clusters |
| CB65 | Tall native spires removed | pillars >=26 | server/level/feature/VolcanicSpireRemoval.java:1-80 | Remove clashing base-mod shapes |
| CB66 | Bowl carving reused as rock test | limestone, base stone, dirt, sand, ores, sandstone, gravel, clay, mud, moss | server/level/structure/VolcanicFieldsRelief.java:13-24 | One natural-rock predicate for all carvers |

### World generation: features, filters, spawns

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB67 | Placement filter keeps features out of built areas | radius 0..32 default 8, exclude_scrublands flag; also refuses waterlogged spots in primordial biomes | server/level/feature/PrimordialStructureFilter.java:17-44 | Data-driven placement modifier "outside the enclosure" |
| CB68 | Two more region filters | outside_scrublands; outside_volcanic_fields with padding default 7 | server/level/feature/OutsideScrublandsFilter.java:1-32; server/level/feature/OutsideVolcanicFieldsFilter.java:1-63 | Reusable exclusion modifiers |
| CB69 | Cabins from the base mod are kept out of the fields | padding 24 | mixin/VolcanicFieldsCabinMixin.java:1-39 | Structure exclusion zone |
| CB70 | Waterway plants are placed by per-block hash, not RandomSource | Cooksonia 0.0175, crinoid 0.009, aquatics 0.12 (kelp 0.3 of deep), channel kelp 0.16 (depth>=5, height <=24+hash%25), seagrass 0.25 (tall 0.65), coral 0.65 per chunk centre, shelf coral 0.035 in centre 6x6 one per chunk | server/level/feature/PrimordialWaterwaysVegetation.java:35-175 | Order-independent vegetation |
| CB71 | Coloured flower patches on a jittered cell grid | 7x7 cells, 19661/65536 chance (30%), radius 2..3, fill 0.28, 3 colours | server/level/feature/PrimordialWaterwaysVegetation.java:176-205 | Clumped colour fields, cheap |
| CB72 | Planting deferred until terrain is finished | canSurvive checked at flush | server/level/feature/PrimordialWaterwaysVegetation.java:214-251 | Two-phase decoration |
| CB73 | Scrubland ground plants | removes 50% native grass; dead bush 0.0175, tall grass 0.015, grass 0.0475; scrubmoss where noise13>0.4 | server/level/feature/ScrublandsVegetationFeature.java:60-170 | Dry-biome thinning |
| CB74 | Pewen trees only in chunk centres | 6x6 centre, below y -7, 23 blocks clear, 50% of chunks, <=5 attempts, <=2 trees spaced >=7 | server/level/feature/ScrublandsVegetationFeature.java:124-190 | Keeps large trees from crossing chunk borders |
| CB75 | Flowering cycad scatter | 15..30 attempts, half skipped, drop 32, height 2+ceil(rand*2.5) | server/level/feature/FloweringCycadPlacement.java:19-60 | Simple column plant |
| CB76 | Stromatolite mounds in shallows | floor min+1..+16 on muck, 8 water above, ellipse r 2..3, height 1..2 | server/level/feature/StromatoliteFeature.java:26-60 | Prehistoric reef mounds |
| CB77 | Horsetail swamp feature skips dry sections before scanning | checks section fluid per 16 blocks; r3 y±2; 8% horsetail, 4% giant 2..4; chunk+3 margin | server/level/feature/HorsetailFeature.java:31-125 | Section-level pre-check saves most of the scan |
| CB78 | Pewen tree shape | height 11..20, crown 3..4, branches in 8 rotations, lower fifth bare | server/level/feature/WhittledPewenTreeFeature.java:1-113 | Procedural conifer |
| CB79 | Rock spikes and boulders from tables | spike 5x5 height table scaled height/7, rotated; boulder x2+y2+z2<=r2+r/2, r 2..3, moss 65%; aborts if leaving the chunk | server/level/feature/PrimordialRockShape.java:1-26; server/level/feature/PrimordialRockFeature.java:1-181 | Hand-tuned rock shapes in a 25-int table |
| CB80 | Optional compat spawn via custom biome modifier | if entity acc:ovienator exists: scrublands weight 8, group 1..2 | server/level/biome/OptionalOvienatorSpawns.java:23-29 | Soft dependency spawn with no hard reference |
| CB81 | Spawn weights per creature by biome modifier | barreleye 20 (1-2), caveotaurus 10 (1), chimaerad 30 (3-4), creenetic 150 (1-2), grotto 12 (6-7), gummy shark 20 (1-2), hideophis 35 (2-3), pelican 30 (1), pito 15 (2-3), prickler 12 (2-4), quakeo 10 (1), raydiate 25 (1-2), shaft 15 (1-3), sundile 15 (1-2), sunkocanthus 15 (1-2) | acr_jar/data/acr/forge/biome_modifier/*.json | Reference weights for a park's ambient fauna |
| CB82 | Five sub-biomes carry their own spawners, particles and sounds | volcanic: temperature 2, ambient incendinsect 100 (3-5), white ash 0.118, creature probability 0.04, no features; rear ocean own loop, fog 2849, water 4152; aquifer quakeo weight 10; scrublands trekjara 6 (3-5) | acr_jar/data/acr/worldgen/biome/*.json | Per-zone mood as pure data |
| CB83 | Ore and plant placed features | graphite size 50 count 3 y -100..100 trapezoid; radseed patch count 32 tries 12; stromatolite count 2 rarity 2 at bottom+12; base-mod boulder count set to 0 | acr_jar/data/*/worldgen/*/*.json | Disable another mod's feature by overriding its JSON |
| CB84 | Base-mod placed features are overridden to add the exclusion filters | radius 4..24; vanilla disk and magma add outside_waterways | acr_jar/data/alexscaves/worldgen/placed_feature/*.json | Data overrides instead of mixins |
| CB85 | Custom spawn placements for odd fluids | revitalized_in_acid and revitalized_in_soda; natural spawns need the right biome; herbivores blocked in volcanic fields; vanilla-like spawns denied in primordial rear ocean | server/event/ContentEvents.java:76-193; mixin/DinosaurHabitatSpawnMixin.java:1-46; server/event/CommonEvents.java:1-103 | Spawn predicates per habitat |
| CB86 | Golden frog colour by sub-biome | variant picked at spawn | mixin/GoldenFrogSubBiomeMixin.java:1-60 | Habitat-linked colour variant |
| CB87 | Ambience per sub-biome changes fog, light and ambient strength | rear ocean ambient 0, fog nearness -0.4, water fog farness 0.4, light (0.35,0.35,0.7); others ambient 0.125, fog 0.5, sky 1.0 | mixin/PrimordialBiomeVisualsMixin.java:1-77 | Zone lighting mood |
| CB88 | Base-mod cave creature roosts adapt their perch block | siltstone in scrublands | mixin/SubterranodonRoostMixin.java:1-37 | Nest material follows biome |

### Blocks and fluids

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB89 | Custom lava fluid | light 15, density 3000, viscosity 6000, temperature 1300; lava path type; with water gives obsidian or cobble; soul soil + blue ice gives basalt; burns entities that are not fire immune | server/block/PrimordialLava.java:30-155 | Hazard fluid with vanilla interactions |
| CB90 | Temporary lava that cleans itself up | placed on air or fire with solid below, level 1, removed after 4× fluid tick delay | server/block/TemporaryLavaBlock.java:16-55 | Short-lived attack puddles with no permanent grief |
| CB91 | Magma cools when its boss goes quiet | scheduled tick every 40 plus randomTick; only sources cool | server/block/MoltenPrimalMagmaBlock.java:14-50 | Arena hazard tied to an owner's state |
| CB92 | Magma activation has three states | SOLID, REVERSIBLE_SOURCE, PERMANENT_SOURCE | server/block/PrimalMagmaActivation.java:1-25; mixin/PrimalMagmaActivationMixin.java:1-67 | Distinguish temporary from player-placed |
| CB93 | Ambient lava bombs no longer break blocks | at most 3 temporary lava, 1/3 chance each | mixin/TephraLavaMixin.java:1-64 | Non-destructive volcano hazard |
| CB94 | Boss slam no longer cuts fissure ravines | cancelled | mixin/LuxtructosaurusSlamMixin.java:1-23 | Optional anti-grief override |
| CB95 | Camouflaged ambusher block wakes its creature | destroy or neighbour change alerts a hidden prickler within 1 block; silk touch exempts | server/block/PricklerHideBlock.java:18-49 | Hide-in-scenery predator |
| CB96 | Coloured candy block families reuse base behaviour | registered per colour; axe strip maps to base mod | server/block/PeppermintBlocks.java:30-74 | Loop registration for colour families |
| CB97 | Waterloggable horsetail and cross-shaped giant stem | sturdy top face needed; giant shape built from 3 boxes, 0.1875 offset from a position seed | server/block/HorsetailBlock.java:22-59; server/block/GiantHorsetailBlock.java:13-48 | Reed plants |
| CB98 | Small prehistoric plants | sturdy face, no fluid placement; crinoids extend seagrass | server/block/CooksoniaBlock.java:1-24; server/block/CrinoidBlock.java:1-26; server/block/CobbangelBlock.java:1-11 | Cheap plant variety from vanilla classes |
| CB99 | Egg blocks per species with custom hit box | strength 0.5, metal sound, random tick; boxes from 6..10x9 (grotto) to 3..13x16 (quakeo); trekjara clutch 4 | server/block/RevitalizedBlockRegistry.java:47-189 | Egg size reads species |
| CB100 | Parent rubbing an egg speeds hatching | second growth roll only when the first fails and a Grottomimus is rubbing; relocated-egg saved data cleared when egg goes | mixin/DinosaurEggHatchMixin.java:1-90 | Brooding parent raises hatch rate |
| CB101 | Stone sets and sand blocks | stromatolite and siltstone stairs/slab/wall/polished/chiseled; ashen sand, scrubsilt, scrubmoss + carpet | server/block/RevitalizedBlockRegistry.java:157-201 | Full palette per zone |

### Items, enchantments, effects, potions

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB102 | Hunting horn calls allies | use 140 ticks, cooldown 600, volume 1.5, pitch 1.0 | server/item/HuntingHornItem.java:20-50 | Whistle or horn that commands dinosaurs |
| CB103 | Ferocious horn variant buffs allies | pitch 0.75, strengthenAllies | server/item/FerociousHuntingHornItem.java:20-50 | Upgraded command item |
| CB104 | Noxious flesh heals but irradiates | +4 health, raw adds 2000 ticks irradiated | server/item/NoxiousFleshItem.java:14-30 | Risk food |
| CB105 | Radgill on a stick steers a mount | 25 durability, 7 per boost, breaks into a fishing rod keeping its tag | server/item/RadgillOnAStickItem.java:15-30 | Steering item for tamed mounts |
| CB106 | Thagomizer weapon-tool | iron tier, damage 2, speed -3.0; tag acr:mineable/thagominer covers pickaxe, axe, shovel, hoe; sneaking prefers shovel action | server/item/ThagominerItem.java:15-42 | Trophy multi-tool from a dinosaur part |
| CB107 | Whiptail one-use whip | durability 1, +1 entity reach, poison 200 ticks | server/item/WhiptailItem.java:20-48 | Disposable reach weapon |
| CB108 | Thrown chakram | charge >=10 ticks, speed 2.5, stack 16 | server/item/WhorlChakramItem.java:29-46 | Thrown weapon |
| CB109 | Immobilizing arrow | applies ensnare | server/item/ImmobilizingArrowItem.java:1-22 | Capture ammunition for escaped animals |
| CB110 | Gummy and teeth colour families | 8 colours; raw food 15 nutrition; block food 12/0.25 with 1% sugar rush 200 ticks | server/item/RevitalizedItemRegistry.java:126-224 | Variant drops by colour |
| CB111 | Helm from a deep-sea fish | water breathing 600 ticks on eat | server/item/RevitalizedItemRegistry.java:264 | Underwater gear from a creature |
| CB112 | Creature buckets | bucket items for incendinsect (lava), sunkocanthus, barreleye | server/item/RevitalizedItemRegistry.java:47-70 | Transport small aquatics |
| CB113 | Renamed ids are remapped on load | missing-mappings handler for blocks and items (prefix rewrites) | server/item/RenamedItems.java:15-75 | Keep old saves when renaming |
| CB114 | Creative tab entries inserted next to related items | insertAfter helper | server/event/ContentEvents.java:396-405 | Ordering in creative menu |
| CB115 | Radiation blade: energy sword | capacity 1000, damage 6+tier, speed -2.4; unpowered damage capped 1.5 and no enchants or sword actions | server/item/RadbladeItem.java:82; server/item/RadbladeCombat.java:40-48 | Powered tool that degrades to a club |
| CB116 | Swipe cost falls with Efficiency | round(40/(2+floor(1.5*eff))) = 20/13/8/7 | server/item/RadbladeRules.java:4-15 | Readable integer cost curve |
| CB117 | Refill happens only when the hit lands | ammo found at click, modifiers pre-applied, committed on hit via ThreadLocal pending refill | server/item/RadbladeItem.java:240-290 | Poor fit: intricate, needed only to work around hit order |
| CB118 | Hits irradiate | 800 ticks unless RESISTS_RADIATION; client effect message | server/item/RadbladeCombat.java:49-52 | Toxin weapon with resistance tag |
| CB119 | Slicing enchant damages armor | max(1,dmg/4)*0.5*level with probabilistic rounding; fire-resistant armor exempt from fire | server/item/RadbladeRules.java:17-23; server/item/RadbladeCombat.java:55-65 | Stochastic rounding for fractional durability |
| CB120 | Tactical blow trade-off | +50% damage, -50% attack speed | server/item/RadbladeItem.java:160-170 | Sidegrade enchant |
| CB121 | Solar recharge | 2% per tick in daylight with sky view, 1 point | server/item/RadbladeItem.java:310-316 | Solar-powered park tools |
| CB122 | Energy shown as item bar | 13 px, colour 7991364, tooltip remaining | server/item/RadbladeItem.java:318-335 | Charge bar reuse |
| CB123 | Two custom enchants in their own category | tactical_blow rare max 1 cost 15; slicing uncommon max 3 cost 10+10(l-1), max = min+30; books added to creative | server/enchantment/RevitalizedEnchantmentRegistry.java:15-54 | Category restricted to one item |
| CB124 | Three effects | devouring +50% attack (multiply base); acidsight; ensnared -25% move speed | server/potion/RevitalizedEffectRegistry.java:14-28 | Capture and buff effects |
| CB125 | Potions and durations | devouring 1800; resistance 3600/9600/1800 II; acidsight 3600/9600 | server/potion/RevitalizedPotionRegistry.java:13-31 | Brew tiers |
| CB126 | Brewing from a creature drop | awkward + raydiate barb gives acidsight; redstone extends | server/event/RaydiateEvents.java:30-55 | Creature-part potions |
| CB127 | Entity acts as a one-use anvil | menu bound to a Sunkocanthus | server/inventory/SunkocanthusAnvilMenu.java:1-45 | Living workstation |

### Events and gameplay rules

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB128 | Deep-sea folk spawn with pet fish | count: nextBoolean ? (nextBoolean ? 2 : 1) : 0, key RevitalizedBarreleyePending, up to 48 tries in water | server/event/BarreleyeEvents.java:20-70 | Deferred companion spawn via persistent data |
| CB129 | Boss summons insects | 1 every 200 ticks, up to 10 at roar animation tick 2, cap 100; keys RevitalizedInsectTimer, RevitalizedRoarInsects | server/event/IncendinsectEvents.java:35-100 | Minions synced to the roar frame |
| CB130 | Summon burst uses a ring with staggered velocity | radius max(0.6, width*0.28), height 0.8, out 0.48+0.13(i%3), up 0.48+0.12(i%4), 28 ticks | server/event/IncendinsectEvents.java:120-132 | Spread emission without randomness |
| CB131 | Attached insects absorb damage and heal the host | absorb before host; heal 1 | server/event/IncendinsectEvents.java:140-172 | Parasite or symbiote armour |
| CB132 | "Scorned" dinosaurs: killed by boss or fire come back hostile | fire immune, no friendly fire among them, interaction blocked, no passive heal | server/event/ScornedEvents.java:31-164 | Infected variant state reusing a live entity |
| CB133 | Candy drops recoloured | swaps base drop for colour | server/event/PeppermintEvents.java:1-40 | Poor fit: theme-specific |
| CB134 | Rider is immune to acid | cancels acid damage on a ridden raydiate's passenger | server/event/RaydiateEvents.java:60-68 | Mount protects rider from its habitat |
| CB135 | Base predator gains new prey goals | priority 3, chance 100, for Shaft and Pito; WeakHashMap stops double patching | server/event/CommonEvents.java:50-60 | Data-free predator prey extension |
| CB136 | Young follow the right parent | father goal check | server/event/CommonEvents.java:1-103 | Parent roles |
| CB137 | Smelting a gelatin gives an advancement | smelt event | server/event/CommonEvents.java:98-99 | Code-awarded milestone |
| CB138 | Tremorsaurus roar ignores a ridden mount | StackWalker depth 6 detects the scare caller | mixin/DinosaurRoarAllianceMixin.java:1-45 | Do not copy: see faults |

### Networking, config, UI misc

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB139 | Ride controls go over one channel | protocol "6", packets 0..4; handler checks alive, not spectator, is controlling passenger; part attack needs reach 3 and line of sight | server/message/PitolophusNetwork.java:18-186 | Validate every control packet on the server |
| CB140 | Common config | largerCaves(true, world restart), grazeFiddleheads(false), extremeLeaps(false, 100 blocks), grottomimusFathering(false), enableCaveShaderCompatibility(true), emfRidingCompatibility(true) | server/config/RevitalizedConfig.java:1-55 | Ship compat fixes behind toggles |
| CB141 | Guide book link hit boxes are recomputed | 15 lines per page, x -0.71/0.03, y -0.38+row*0.0425, char width 0.00475 | mixin/BookEntryLinkMixin.java:1-72 | Fix for a base-mod book renderer |
| CB142 | A built-in resource pack overrides base-mod book chapters | pack "acr:compendium", always on, top | client/event/CompendiumResources.java:1-45 | Ship guide pages as a forced pack |
| CB143 | Extra guide pages per creature | entry JSON parent, text, title, required_progression, entity_box widgets (page, entity, position, sepia, box scale, rotation) | acr_jar/resourcepacks/revitalized_compendium/assets/alexscaves/books/**/*.json | In-game field guide with live entity boxes |
| CB144 | Splash text egg | 1 of 300 launches, crude English string, colour 46805 | client/event/RevitalizedSplash.java:1-32 | Poor fit: unprofessional |
| CB145 | Name tags and dates change skins | "Ace", "Evan"/"DinoGuy" (+jp3 sounds), "Gator", "Pibble"; Grinch skin 24..26 December; retro and tectonic skins | client/render/entity/CaveotaurusRenderer.java:1-42; client/render/entity/QuakeosaurusRenderer.java:1-63; client/render/entity/GrottomimusRenderer.java:1-42; client/render/entity/PricklerRenderer.java:1-64 | Name-tag skins cost one texture each |
| CB146 | Client setup | cutout render layers for plants, held item models, hat layer for the horn, baby scale 0.5, translucent gummy shark | client/event/ClientEvents.java:1-262 | Registration checklist |
| CB147 | Held model changes by view and use | display-context swap for thagomizer; blowing model while horn in use via ItemOverrides | client/event/ClientEvents.java:104-160 | Item pose per context |

### Client animation: state, gait, per-creature poses

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB148 | Client animation state lives outside the entity | living tick collects mobs in an identity set; client tick END advances state; cleared on level unload | client/animation/ClientMobAnimations.java:46-238 | Keep client-only smoothing off the server class |
| CB149 | Gait cycle follows distance travelled, so feet do not slide | see How A | client/animation/DinosaurGait.java:9-105 | Core anti-foot-slide method |
| CB150 | Gait constants per species (walk bpt, run bpt, walk stride, run stride) | quakeo .15/.25/4/4; caveo .125/.35/2.5/5; trekjara .1/.1/2/2; grotto entity fields/2.5/5; whirl .15/.35/3/3.5 incl. vertical; chimaerad .125/.25/2.5/2.5; prickler .125/.25/.55/.95; pito .125/.25 (.35 ridden)/1.9/3.2; shaft .1/.15/4.8/4.8; sundile .1/.175/1.5/1.5; creenetic .075/.075/.95/.95 | client/animation/ClientMobAnimations.java:92 | Reference stride table |
| CB151 | Tail lags behind body turns | tail yaw approaches body yaw 8 deg/tick; lag clamped ±50 | client/animation/DinosaurGait.java:40-45 | Cheap tail follow-through |
| CB152 | Footfalls and roars ripple nearby water | radius 8 disc, scan y+5 down 16, every 5 ticks during roar ticks 5..40 or on step | client/animation/ClientMobAnimations.java:107 | Water tremor feedback for big animals |
| CB153 | Charging fuse particles converge on the creature | every 2 ticks, 2 or 3 particles, radius 1.3+1.5 or 2.5, inward velocity radius/12, arcs every 5 | client/animation/ClientMobAnimations.java:61 | Telegraph a special attack |
| CB154 | Charger pose smoothing | rev and charge progress ±1/tick clamp 0..5, weight ×0.2; rev time capped 0.7499; +0.05/tick while fading out | client/animation/CaveotaurusPose.java:28-72 | Hold last wind-up frame while blending out |
| CB155 | Swim state for a big amphibian | moving 1e-4<d2<4; rate clamp(len/.25*2.5,.25,2.5) else .25, approach .15; clock wraps 2 s; pitch ±35 = -atan2(dy,horiz) at 5 deg/tick; bank clamp(-turn*2,±25) 5 deg/tick | client/animation/QuakeosaurusPose.java:31-60 | Swim pitch and bank from velocity alone |
| CB156 | Flyer pose channels | movement ignored if d2>4; dance ±.2/tick; forward lerp .3 (local z>.025 and airborne with meter if ridden); roll .45*clamp(local x/.4); pitch .35*clamp((y+min(0,z))/.4); idle clock +.05; attack 16 ticks from bite edge | client/animation/TrekjaraPose.java:33-85 | Banking from body-local velocity |
| CB157 | Floating animal state | pitch clamp(-dy*172,±80) at 5 deg/tick in liquid or breach; movement clamp(horiz/.2,0,1); turn lerp .25; tail 8 deg/tick (reset if jump >2); land ±1 clamp 0..5; swim weight lerp .4; phase +rate/20 | client/animation/RaydiateAnimationState.java:48-140 | Aquatic pose set |
| CB158 | Damage makes the body pulse faster | pulse += (0.15+damage^2*2.85)/20 per tick | client/animation/RaydiateAnimationState.java:24 | Health readout without a bar |
| CB159 | Barrel roll rate follows speed, then rights itself | rate = 0.1*clamp(d/0.9,.25,1.2) turns/tick, lerp .35; recover 0.05/tick | client/animation/RaydiateAnimationState.java:140-212 | Procedural roll attack |
| CB160 | Crack dust from a wounded body | below 75% health chance lerp .2 to .9 | client/animation/RaydiateAnimationState.java:208-212 | Injury particles |
| CB161 | Bank from turn rate | change clamp(-turn*.65,±4)*movement, total ±35, decays 2.5/tick | client/animation/RaydiateAnimationState.java:190-198 | One-line banking |

### Client models: generated runtime and clips

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB162 | Models are generated Java with packed meshes and clips | bone list (name, parent, pivot, rot, scale) + mesh arrays of 8 floats per vertex (xyz/16, uv, normal), Base64 little-endian chunked strings; same runtime copied into 17 *GeneratedModel files, CaniacModel and HideophisModel | client/model/QuakeosaurusGeneratedModel.java:1-1682 | Poor fit: Nublar uses GeckoLib; the mixing rules below still apply |
| CB163 | Clip sampler | LOOP modulo, ONCE returns after end, HOLD clamps; binary search key, linear lerp; rotation and position additive × weight; scale multiplies by 1+(v-1)*weight with zero guard 1e-5 | client/model/QuakeosaurusGeneratedModel.java:100-200 | Exact additive blend semantics for procedural layering |
| CB164 | Clip inventory: land animals (name seconds/loop/tracks) | Quakeo (11 bones) Dance 1/L/8, Walk 2/L/12, Run 1/L/13, Swim 2/L/8, Bite .5/L/3, Claw 1.25/L/10, Roar 2/L/11, Idle_Break_1 .5/O/2, Fishing 0/L/4, Catch 1/L/4, Idle 2/L/6, Sit 0/H/13; Caveo (17) Run 1/L/11, Idle 4/L/4, Attack 1/O/4, Walk 1/L/9, Dance .5/L/9, Charge 1/L/10, Sit 0/L/5, Idle_Break .5/O/3, Rev_Up .75/L/11; Pito (15) Dance 1/L/7, Walk 1/L/11, Idle 2/L/4, Headbutt .5/O/1, Roar 1.5/O/9, Idle_Break_1 1/O/1, Run .5/L/18, Sit 0/L/11, Idle_Sound 1/L/2; Grotto (13) egggrab 1/O/3, coaxbreed 1/O/3, idlesound .5/O/3, Idle 2/L/5, Egg_rub 1.5/L/6, Grabbed_Pose 0/H/4, Run 1/L/15, Walk 1/L/12 | client/model/QuakeosaurusGeneratedModel.java:1-1682; client/model/CaveotaurusGeneratedModel.java:1-1423; client/model/PitolophusGeneratedModel.java:1-1316; client/model/GrottomimusGeneratedModel.java:1-1164 | Which clips a ridable or tameable dinosaur needs |
| CB165 | Clip inventory: small and other land animals | Chimaerad (19) Walk 1/L/22, Idle 2/L/4, Sting .5/O/3, Run .5/L/14; Creenetic Walk 1.5/L/11, Idle 2/L/3, Attack .5/O/4, Explode .25/L/3; Prickler Roar 1/L/5, Lunge 1/L/8, Run .5/L/10, Idle 2/L/3, Attack .583/O/2, Hidden 0/H/1; Shaft (16) new 0/H/10 unused, new2 3/O/2 unused, Dance 1/L/6, Walk 2/L/15, Attack .75/O/7, Idle 2/L/4, Idle_Break_1 1/O/2; Sundile (22) Bask 2/L/20, Pose 0/L/14 unused, Walk 1/L/24, Attack .417/O/2, Idle 2/L/6; Incendinsect animation 0/H/7 unused, Fly 1/L/8, Idle 1/L/6 | client/model/ChimaeradGeneratedModel.java:1-1036; client/model/CreeneticGeneratedModel.java:1-669; client/model/PricklerGeneratedModel.java:1-790; client/model/ShaftosaurusGeneratedModel.java:1-1081; client/model/SundileGeneratedModel.java:1-1359; client/model/IncendinsectGeneratedModel.java:1-620 | Frame budgets per behaviour |
| CB166 | Clip inventory: water and air | Barreleye Swim 1/L/8, Flop .5/L/6; GummyShark Lunge .5/L/8, Swim 1/L/8, Land .5/O/8, Bite .25/O/2; PelicanEel Walkswim 2/L/5, consume 1.5/O/3, Sprintswim .5/L/5, Land .5/L/5 unused; Raydiate Swim 1/L/8, Idle 3/L/7, Land_Flop .5/L/8, Barrel_Roll .5/L/1, Explosion_Timer .25/L/1, Death .75/L/1; Sunkocanthus Swim .5/L/7, Land .5/L/7, attack .25/L/1; Trekjara Fly 1/L/13, GroundFly .75/L/12, Attack2 1/O/2 unused, Attack .792/O/3, Walk 1/L/15, Land Idle 2/L/9, Dance .75/L/14, Sit 0/H/10, IdleSound .75/O/2, preen 1.5/O/3; Whirlterror animation.model.new/.new2/animation 0/H unused, Swim 1/L/7, Dash .5/L/7, Bite .5/L/2, Flop .5/L/8, Swirling Overlay 1/L/1; Caniac lunge 1.75/O/5, walk 1/L/11, idle 5.236/L/5; Hideophis Fly 1/L/10 | client/model/TrekjaraGeneratedModel.java:1-1621; client/model/RaydiateGeneratedModel.java:1-743; client/model/WhirlterrorGeneratedModel.java:1-853; client/model/CaniacModel.java:1-813; client/model/HideophisModel.java:1-669 | Aquatic sets need only swim, land flop, bite |
| CB167 | No clip uses override or effect events | override false everywhere; EffectEvent records empty | client/model/QuakeosaurusGeneratedModel.java:1641 | Unused features copied by the generator |

### Client models: hand-written posing

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB168 | Rider seat and held-food anchor follow model bones | seat via Quakeosaurus and bone2 then (0,-0.9,0.45); food from head bone (0,-0.5625,-1.4375)+0.55 up | client/model/QuakeosaurusModel.java:15-30 | Seat and mouth anchors from bones |
| CB169 | State weights layer idle, sit, dance, land | idle weight = sit+(1-moving)*land; walk/run blend; actions 1 Bite, 2 Claw, 3 Roar, 4 Idle_Break_1, 5 Fishing, 6 Catch scaled by (1-sit)(1-dance), time clamped dur-1e-4 | client/model/QuakeosaurusModel.java:31-70 | Weighted additive layering order |
| CB170 | Leg IK drops the body and lifts each leg | body = max leg height*0.8; root y += body*16; each leg += (h-body)*16 | client/model/QuakeosaurusModel.java:65-80 | Two-leg terrain adaptation without a solver |
| CB171 | Head look split between neck and head | yaw ±45 split .35/.65, pitch ±35 split .3/.7 | client/model/QuakeosaurusModel.java:75-85 | Look-at distribution |
| CB172 | Tail yaw shared across 2 segments | .65/.35 | client/model/QuakeosaurusModel.java:69 | Tail follow-through |
| CB173 | Four-leg variant of the same IK | offset max*0.8; bones fr, fl, br, bl; fallback limbSwing/4 off-entity | client/model/ShaftosaurusModel.java:14-61 | Quadruped terrain pose |
| CB174 | Action weight fades in and out at clip ends | clamp(min(t,len-t)*10); base clips scaled by (1-.65w) during attack | client/model/ShaftosaurusModel.java:14-45 | Blend in/out with no per-action state |
| CB175 | Burying reuses the walk clip as digging | walk played on time while burying | client/model/ShaftosaurusModel.java:1-64; client/model/PitolophusModel.java:1-71 | Reuse a clip for a new behaviour |
| CB176 | Biped posing with faster action fade | clamp(min(t,len-t)*20/2); tail .8/.2; seat from Root+Body (-0.125,-0.5,0.25) | client/model/PitolophusModel.java:14-68 | Ridable biped |
| CB177 | Charger posing | seat (0,-0.4375,-0.3125); horns shown by count; look weight (1-.75 charge)(1-sit)(1-dance); rider look used when ridden | client/model/CaveotaurusModel.java:14-76 | Breakable horns as visibility flags |
| CB178 | Submarine hull swim and idle are two hand-packed tracks | swim 2 s, idle 6 s, rotation + position, lerped by swim weight, additive | client/model/SubmarineHullAnimation.java:54-81; mixin/SubmarineModelMixin.java:1-80 | Vehicle idle motion |
| CB179 | Basking blend and visible trophy teeth | Bask blend; attack overlay ×(1-bask); head ±60/±45; teeth parts visible if teeth>0 | client/model/SundileModel.java:1-32 | Harvestable state visible on model |
| CB180 | Ride-and-workstation fish | no animation while used as anvil; Swim/Land blend; pitch on bone9 | client/model/SunkocanthusModel.java:1-24 | Freeze pose while used |
| CB181 | Flyer posing | Land Idle/Walk/Sit; Fly vs GroundFly by forward; roll and pitch × flying, pitch ×(1-2 forward); head and neck face target; grip = midpoint of the two leg bones, rotation slerp .5, rotateX -5pi/12 × forward | client/model/TrekjaraModel.java:14-72 | Carry a rider in the feet |
| CB182 | Saw-like overlay spins independently | Swirling Overlay always by saw clock; Swim/Dash by run blend; head yaw ±45, pitch ±25 | client/model/WhirlterrorModel.java:1-37 | Independent overlay clock |
| CB183 | Simple fish | Swim/Flop by land; body pitch; procedural walk and bob .1/.05 and .1/.3 | client/model/BarreleyeModel.java:1-20 | Minimal aquatic |
| CB184 | Grazing is procedural, not a clip | neck +0.18 rad, head +0.35 rad; look ±40/±25 ×(.25 when stinging)×(1-graze) | client/model/ChimaeradModel.java:1-33 | Graze pose over any idle |
| CB185 | Exploder posing | Attack / Explode / Idle-Walk; head ±60/±45 | client/model/CreeneticModel.java:1-28 | Minimal hostile |
| CB186 | Egg carer posing | Egg_rub; Grabbed_Pose; actions 1 egggrab, 2 coaxbreed, 3 idlesound; tail .65/.35 (0 while rubbing); look ±45/±30 | client/model/GrottomimusModel.java:1-50 | Parent behaviours |
| CB187 | Lunging fish | Swim by limbSwing/8; lunge on action 1/2; bite action 3; head ±60/±45 ×(1-lunge)(1-.5 land) | client/model/GummySharkModel.java:1-29 | Shark posing |
| CB188 | Flying bug | Fly when unattached and airborne else Idle; flight pitch | client/model/IncendinsectModel.java:1-17 | Small flyer |
| CB189 | Eel with a throat load | Walkswim/Sprintswim; consume fade .15 s ×0.7; jaw y scale 1.5 while holding; head ±45/±35 | client/model/PelicanEelModel.java:1-33 | Show prey in jaw by bone scale |
| CB190 | Spiny ambusher | intensity movement*lerp(run,.58,1); Hidden clip; lunge clamp .999; look ±40/±25 | client/model/PricklerModel.java:1-45 | Ambush posing |
| CB191 | Variant changes animation speed and exaggeration | clip speed per variant; variant 2 multiplies all rotations by 1.25 | client/model/CaniacModel.java:1-813 | Temperament variants from one rig |
| CB192 | Idle twitch variant | every 40 ticks a 4-tick sine pulse ±5 deg on a random axis of arm, leg or head, seeded UUID^cycle | client/model/CaniacModel.java:1-813 | Stateless, per-animal idle tics |
| CB193 | Eyes follow the camera by sliding the eye bones | vertical = clamp(entityEyeY-camEyeY,±1); h = sign(d)*sqrt(abs(2d)) - head roll, d = flat view · (flat to-entity rotated 90 deg) | client/model/CaniacModel.java:267 | Eye contact for close-up enclosure animals |
| CB194 | Flying serpent: body and wings sample one clip at different weights and speeds | see How C; wing rate 1.35 when frenzied | client/model/HideophisModel.java:212-265 | Split one clip by bone filter |
| CB195 | Trailing body from delayed flight angles | 4 segments, delays 4/8/12/16 ticks, successive differences; yaw weights 1, .35, .4; plus sine walk/flap/swing waves | client/model/HideophisModel.java:230-290 | Serpent or long-neck lag chain |

### Ride HUD and controls

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB196 | Charger controls | attack key sends packet, special key edge-detected; sprint every 4 ticks; held attack every 2 ticks | client/event/CaveotaurusControls.java:20-70 | Rate-limit held inputs |
| CB197 | HUD replaces the XP bar with a charge icon | 20x27 sprite filled bottom-up = 1-cooldown/400; placed from max(left,right,53) minus base mod offset +5 | client/event/CaveotaurusControls.java:70-112 | Mount cooldown HUD |
| CB198 | Charge loop sound stops itself | looping tickable sound per entity, IdentityHashMap, stops when action != 3 | client/sound/CaveotaurusChargeSound.java:1-66 | Looping ability sound |
| CB199 | Roar controls and HUD | send every 2 ticks: special if cooldown 0 else attack; icon width <=43, grey base + scissor fill = 1-cooldown/600; image size read once and cached | client/event/PitolophusControls.java:1-160 | Scissor-fill cooldown icon |
| CB200 | Big mount camera and swim up | detached camera pulled back getMaxZoom(4); ascend packet every 4 ticks holding jump in water | client/event/QuakeosaurusControls.java:40-50 | Camera distance per mount |
| CB201 | Flight controls | vertical input from 2 keys, sent on change or every 3 ticks; 43x35 meter icon | client/event/TrekjaraControls.java:1-82 | Send on change plus heartbeat |
| CB202 | Taming progress hijacks the boss bar | recognised by translation key gui.acr.quakeosaurus.challenge/submitted; 148x20; blinks every 10 ticks when pacified; increment 28 | client/gui/QuakeosaurusTamingHud.java:1-53 | Use vanilla boss bar for tame progress |
| CB203 | Aquatic jump charge and clear sight in acid | 35x34 meter; fog near 0, far >=25 while riding or with acidsight (LOWEST priority, receives cancelled) | client/gui/RaydiateHud.java:40-77 | Vision in murky water |
| CB204 | Submarine passengers hidden from the normal render | normal render cancelled except during the seat render | client/event/SubmarinePassengerRenderEvents.java:1-41 | Seated-in-vehicle rendering |

### Particles

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB205 | Particle registry | creenetic azure and scarlet, blast emitter (override limiter true), radblade sweep, hideophis vibration | client/particle/RevitalizedParticleRegistry.java:1-26 | Only the emitter ignores the particle limit |
| CB206 | Arcing trail particles for a blast | see How H; azure life 32 (expand 12) angle .3+.55r; scarlet 12, .65+.85r; variation ±.175; alpha fade | client/particle/CreeneticParticle.java:1-193 | Curved streaks without a mesh effect |
| CB207 | Blast emitter spawns arcs scaled by power | 28 or 40 arcs; radius = profile(clamp(power,3,12))×2; cubic ease-out from 0.45 | client/particle/CreeneticParticle.java:115-170 | One emitter, power parameter |
| CB208 | Electric arcs around a charged body | range 5; scarlet pulls inward from 2.5..5 sphere, azure ring pushed to blast front; every 5 ticks, 2..6 | client/particle/CreeneticShieldArcs.java:1-58 | Charge-up visual |
| CB209 | Tinted vanilla sweep | colour (0.3,1,0.12), vanilla sweep_0..7 frames | client/particle/RadbladeParticles.java:1-33; mixin/RadbladeSweepMixin.java:40-76 | Recolour vanilla effects, no new art |
| CB210 | Vibration particles | small factory | client/particle/HideophisParticles.java:1-25 | Sound-sense telegraph |

### Renderers and layers

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB211 | Glow overlay on a held item by sprite | re-emit quads whose sprite is radblade_emissive, alpha fades over 5 swing ticks ×(0.25+0.25(1+sin .8age)), fullbright | client/render/item/RadbladeRenderer.java:40-95 | Emissive item parts without a shader |
| CB212 | Item knows who holds it | property override records holder in WeakHashMap<ItemStack,WeakReference> | client/render/item/RadbladeRenderer.java:1-96; client/event/RadbladeModels.java:1-41 | Poor fit: identity map hack; 26.2 item models pass the holder |
| CB213 | Emissive eye layers | translucent or eyes render type per creature | client/render/entity/BarreleyeRenderer.java:1-57; client/render/entity/HideophisRenderer.java:1-47; client/render/entity/IncendinsectRenderer.java:1-64; client/render/entity/PelicanEelRenderer.java:1-53; client/render/entity/PricklerRenderer.java:1-64 | Night eyes |
| CB214 | Fuse flash overlay copies creeper logic | normal and charged glow plus red/blue flash mask; overlay toggles every 0.1 of swell; tremble 1+sin(100s)*0.01s | client/render/entity/CreeneticRenderer.java:60-100 | Telegraph with swell and flash |
| CB215 | Damage shows as 4 crack textures | offset 0.1875; no death flip when exploding | client/render/entity/RaydiateRenderer.java:1-37 | Injury textures by health stage |
| CB216 | Spinning projectile drawn as item | 36 deg per tick | client/render/entity/WhorlChakramRenderer.java:20-56 | Thrown item renderer |
| CB217 | Attached parasites drawn on host sockets | walk bone parents, undo parent scale; per species socket table (6 tremor, 6 grotto, 4 reli, 3 raptor, 2 caveo, 2 pito, 4 shaft, 4 quakeo, 1 baby); rest pose pivot+offset/16, y=1.501-y | client/render/entity/layer/IncendinsectAttachmentLayer.java:1-98; server/entity/util/IncendinsectSockets.java:1-213 | Attach trackers, collars or parasites to bones |
| CB218 | Riders are drawn at model seat bones | skip own first person; release/block base-mod render flags around manual passenger render; offsets caveo -1.35+h, pito -1.65+h+.5 | client/render/entity/layer/CaveotaurusRiderLayer.java:1-49; client/render/entity/layer/PitolophusRiderLayer.java:1-48; client/render/entity/layer/QuakeosaurusRiderLayer.java:1-57; client/render/entity/layer/RaydiateRiderLayer.java:1-48 | Rider moves with the animation |
| CB219 | Carried rider with duplicate-render guard | grip at rider height*0.78; static "rendering rider" flag | client/render/entity/layer/TrekjaraRiderLayer.java:20-64 | Carry pose |
| CB220 | Wanted-food icon floats over a taming animal | billboard above head, bob sin(age*.12)*.07, scale .8, alpha 2/3 via wrapping vertex consumer | client/render/entity/layer/QuakeosaurusFoodLayer.java:20-84 | Show taming request in world |
| CB221 | Eggs held in arms | egg block drawn on the model | client/render/entity/layer/GrottomimusEggLayer.java:1-49 | Carried egg visual |
| CB222 | Head-mounted horn item | layer added to player renderer | client/render/entity/layer/HuntingHornHeadLayer.java:1-50 | Wearable item |
| CB223 | Variant textures swapped by entity id | scorned or tectonic texture map; glow when enraged, else tint (1,.55,.32,.2); layers added to every living renderer | client/render/entity/ScornedTextures.java:1-87; client/render/entity/layer/ScornedGlowLayer.java:1-36; mixin/ScornedRenderMixin.java:32-58 | Infection overlay across many species |
| CB224 | Per-renderer texture mixins | atlatitan, tremorzilla, vallumraptor | mixin/ScornedAtlatitanRendererMixin.java:1-29; mixin/ScornedTremorzillaRendererMixin.java:1-29; mixin/ScornedVallumraptorRendererMixin.java:1-29 | Poor fit: base-mod only |
| CB225 | Base-mod glow layer removed and variant textures set | layer matched by class name suffix $LayerGlow; 3 textures; red worm; renderer replaced in map | mixin/LanternfishRendererMixin.java:1-53; client/render/entity/layer/LanternfishVariantGlowLayer.java:1-34; mixin/GossamerWormRendererMixin.java:1-33; mixin/CaniacRendererDispatchMixin.java:1-30 | Variant skins |
| CB226 | Other renderers | arrow, grotto, chimaerad, sunkocanthus, whirlterror, caveo, trekjara: texture and scale wiring; trekjara renders whenever its rider box is visible | client/render/entity/ImmobilizingArrowRenderer.java:1-20; client/render/entity/ChimaeradRenderer.java:1-28; client/render/entity/CaniacVariantRenderer.java:1-28; client/render/entity/TrekjaraRenderer.java:1-37 | Extend culling to the rider |

### Submarine, pterosaur grip and camera

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB227 | Vehicle gets damped flight-like steering | see How I | server/entity/util/SubmarineOrientation.java:3-105; mixin/SubmarineEntityMixin.java:75-190 | Weighty vehicle handling |
| CB228 | Rider yaw follows the hull, limited | inherit hull delta; clamp ±105 deg | mixin/SubmarineEntityMixin.java:210-235 | Seated look limit |
| CB229 | Air replenished inside | +2 air per tick; eject at damage >=4 | mixin/SubmarineEntityMixin.java:195-210 | Sealed vehicle |
| CB230 | Propellers and levers animate from inputs | 3 propellers, speed approach 6/tick, accel×30+15×clamp(accel/.05), turn ±25; levers ±18 deg×(throttle±turn) | mixin/SubmarineEntityMixin.java:236-245; mixin/SubmarineModelMixin.java:55-62 | Instrument motion from state |
| CB231 | Pilot drawn on the seat bone with bank | offset (0,-0.65,0.75); water mask counter pitched | mixin/SubmarineRendererMixin.java:1-168; mixin/SubmarineModelMixin.java:1-80 | Visible cockpit |
| CB232 | First-person camera sits in the cockpit; third person zooms out | interpolated position; +2 zoom (constant 4.0) for pterosaur mounts | mixin/SubmarineCameraMixin.java:25-55; mixin/SubmarineCameraAccessor.java:1-24 | Vehicle camera |
| CB233 | Damage overlay and glow render types cached | polygon offset translucent; per texture cache | client/render/SubmarineRenderTypes.java:1-78 | Avoid z-fighting overlays |
| CB234 | Player pose and grip with a pterosaur | null vehicle for hand pose (dev and runtime redirects); rider placed at grip bone with rider yaw | mixin/SubterranodonPassengerPoseMixin.java:1-59; mixin/SubterranodonGripRiderMixin.java:1-79; client/model/SubterranodonGripModel.java:1-9 | Carried player pose |

### Shader pack and mod compatibility

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB235 | Shader packs are patched so cave fog and light survive | see How D | mixin/CaveShaderTransformMixin.java:167-393 | Route custom biome mood into shader packs |
| CB236 | Patched source cached on disk | SHA-256(stage+source); shaderpacks/.acr-cache-13; empty file = unchanged; cap 134217728 bytes; temp file + move; logs if >=50 ms | client/compat/CaveShaderCache.java:1-87 | Content-hash cache for expensive text transforms |
| CB237 | Cave state exposed to shaders as uniforms | see How E | mixin/CaveShaderLightingUniformMixin.java:55-159 | Feed game state to packs |
| CB238 | Iris fog and sky colour overridden in cave biomes | weight = base-mod sky override; sky cut only in chasm and primordial | client/compat/CaveShaderAtmosphere.java:1-46; mixin/CaveShaderFogMixin.java:1-31; mixin/CaveShaderSkyMixin.java:1-35; mixin/CaveNativeFogAccessor.java:1-18 | Keep biome mood under shaders |
| CB239 | Shader state detected by reflection | IrisApi under two package names; active = config && pack in use; shadow pass test | client/compat/CaveRenderCompat.java:1-33 | No hard dependency on Iris |
| CB240 | Framebuffer bindings saved around post effects | push/pop FBO around process and blit | mixin/CavePostEffectFramebufferMixin.java:1-64 | Do not leave GL state changed |
| CB241 | Hologram keeps depth against the world | blit depth (nearest) into its own target; deque of read/draw bindings | client/compat/CaveHologramFramebuffer.java:1-77 | Own-target effects that occlude correctly |
| CB242 | Hologram erased where the hand is | fullscreen triangle, discard unless hand depth differs, write transparent; saves and restores GL state; disables itself on failure | client/compat/CaveHandMask.java:1-143; mixin/CaveHandDepthMixin.java:1-34 | Fail-safe post pass |
| CB243 | Hologram shader | see How F | acr_jar/assets/acr/shaders/**/*hologram*; client/render/HologramRenderTypes.java:1-83 | Scanline scanner or DNA hologram |
| CB244 | Under shader packs the hologram switches to a beacon-beam path | mixin stops Iris override; batch skips shadow pass; tint (0.35,0.8,1,0.48) | mixin/CaveHologramRenderMixin.java:1-99; mixin/CaveHologramOculusMixin.java:1-28; mixin/CaveHologramBatchMixin.java:1-74; mixin/CaveHologramTintMixin.java:1-32 | Vanilla-type fallback for custom shaders |
| CB245 | Hologram entity and scene hooks | mark hologram rendering | mixin/CaveHologramEntityMixin.java:1-26; mixin/CaveHologramSceneMixin.java:1-26 | Scope flag around a special render |
| CB246 | Custom render types swapped for vanilla ones under shaders | entityTranslucentEmissive or entitySolid; skip in shadow pass | mixin/CaveEffectRenderMixin.java:1-40; mixin/CaveDarkArrowMixin.java:1-29; mixin/CaveExtinctionSpearMixin.java:1-30; mixin/CaveAmbersolBatchMixin.java:1-124 | Always have a vanilla render-type fallback |
| CB247 | Ray effect colour baked into a generated gradient texture | 1x256, (255,254,233,230) to (215,89,32,0), UVs remapped | mixin/CaveAmbersolShineMixin.java:30-53 | Replace vertex-colour shader with a texture |
| CB248 | Ghost textures generated from the source texture | value = max rgb; r .9 g .3 b .05 alpha ×.5; cached, cleared on reload | mixin/CaveDinosaurSpiritRendererMixin.java:1-87 | Derived textures at runtime from existing art |
| CB249 | Empty mixin class left in | no members | mixin/CaveForgeRenderMixin.java:1-10 | Do not copy |
| CB250 | Entity Model Features sees a sane state while riding | thread-local rider during player render; riding true (not hanging), on ground, limb speeds 0, y 0, computed head yaw/pitch; only if mod loaded and config | client/compat/EmfRiderContext.java:1-50; mixin/EmfRidingMixin.java:1-169 | Keep other mods' animation correct on mounts |

### Data: advancements, recipes, loot, tags, assets

| # | Mechanic | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| CB251 | 20 advancements | bullfighter (get caveotaurus horn), candy_crusher, dentists_fear_him, doxxed, dream_on (hidden challenge, literal title), fanta_ray (hidden), feeding_frenzy (craft radgill stick), fish_are_friends, grandmas_ashes, i_got_a_splinter, im_sorry_little_one (kill barreleye), mylo_monday, sea_monsters (visit aquifer), shark_bait, this_has_got_to_be_unethical, toxic_livestock (breed chimaerad), vengeance (chakram kill, hidden), walking_my_fish, yin_and_yang (both horns), arrow recipe unlock | acr_jar/data/acr/advancements/**/*.json | Mix of obtain, kill, breed, visit and code-granted |
| CB252 | Code-awarded criteria share one name | criterion "done" (dream_on uses "pushed"), awarded from entity code | server/event/CommonEvents.java:1-103; Revitalized.java:87 | One helper for behaviour achievements |
| CB253 | Base-mod advancements extended to count new content | discover_dinosaur ORs kill/hurt/interact per new species; discover_primordial_caves ORs 5 sub-biomes | acr_jar/data/alexscaves/advancements/**/*.json | Keep parent progression complete |
| CB254 | Custom damage type | whorl_saw: never scales, exhaustion 0, bypasses cooldown tag, own death message | acr_jar/data/acr/damage_type/whorl_saw.json | Data damage types |
| CB255 | Recipes (about 98 own, 23 base overrides) | colour dyes and candy; smelt/smoke/campfire food; horn + amber curiosity upgrades; arrow x4; radblade uranium+fissile core+stick; thagomizer shape; tea = cooked leg + horsetail + sap + bowl; gelatin block packs 4; stone sets + stonecutting; plants to dyes; horsetail to paper | acr_jar/data/*/recipes/*.json | Give every drop and plant a use |
| CB256 | Base recipes widened to tags | #acr:candy_canes, peppermint_powders, candy_cane_poles: biome treat, hook, confection oven, frostmint, rock candy 16×4, sugar glass, sundae | acr_jar/data/alexscaves/recipes/*.json | Accept variants by tag |
| CB257 | Entity loot | barreleye glow helm; caveo heavy bone 1-2 + chop 2-3; chimaerad flesh 1-3 + whiptail 50%; creenetic neodymium 0-2; grotto leg 1-3; pito horn 0-1 + chop 1-2; prickler thorn 2-4; quakeo bone 1-2 + chop 3-5; shaft thagomizer 1-2 + chop 2-6; sunkocanthus 1; whirlterror chakram 1-2; looting 0-1, cooked if burning | acr_jar/data/acr/loot_tables/entities/*.json | Signature drop plus meat per species |
| CB258 | Empty entity tables | gummy shark, hideophis, incendinsect, raydiate (barbs are code drops), sundile (teeth are code drops) | acr_jar/data/acr/loot_tables/entities/*.json; server/entity/living/RaydiateEntity.java:630 | Poor fit: hides drops from datapacks |
| CB259 | Block loot | eggs silk only; candy blocks silk else powder 0-1 with fortune, limits 1-4/1-3/2-5; canes stack 1-4 by block state with entity condition; crinoid shears; pines shears or silk; slabs 2 from double | acr_jar/data/acr/loot_tables/blocks/*.json | Stacked-block drop rule |
| CB260 | Entity, block and item tags as extension points | mineable/thagominer, anteraptor_targets, ignored_by_random_look, quakeosaurus_prey, resists_quakeosaurus_roar, whirlterror_prey (optional entry), crests (empty datapack hook), primordial_biomes, rear_ocean_generation; base and forge tags for eggs, resistances, targets | acr_jar/data/*/tags/**/*.json | Tag hooks for prey, immunity and packs |
| CB261 | Translations and sounds | en_us 257 keys; 56 sound events all subtitled except rear ocean; streams at volume 0.1/0.25; jp3 variants | acr_jar/assets/acr/lang/en_us.json; acr_jar/assets/acr/sounds.json | Subtitle every sound |
| CB262 | Models, states and packaging | 65 blockstates (28 single, 6 multipart, crinoid 4 random), 259 models mostly vanilla parents, 4-stage egg crack models; access transformer for camera methods; mixins required, defaultRequire 1, 27 common + 34 client, Java 17; pack_format 15 | acr_jar/assets/acr/blockstates/*.json; acr_jar/acr.mixins.json; acr_jar/META-INF/accesstransformer.cfg | Reuse parent models for egg and candy families |

## 3. How it works

**A. Gait from distance (CB: gait row)**. State per entity: cycle position, run progress 0..5, strength. Each client tick: d = horizontal movement since last tick (vertical too for swimmers). runProgress steps +1 or -1 toward running. blend = runProgress*0.2. reference = lerp(blend, walkBlocksPerTick, runBlocksPerTick). strength target = 0 if suppressed, else min(d/max(0.001,reference),1), smoothed with factor 0.4. stride = max(0.01, lerp(blend, walkStride, runStride)*entityScale). cycle position += d/stride*8 (8 units = one full clip). Clip time = frac(position/8)*clipLength. If d is not finite or > 2 blocks (teleport) reset. Partial tick interpolates position, strength and blend. Result: clip speed matches ground speed at any scale.

**B. Tail lag**. tailYaw moves toward body yaw by at most 8 degrees per tick. Rendered lag = wrap(lerp(tailYaw) - lerp(bodyYaw)), clamped to ±50, then split between tail bones (.65/.35 or .8/.2).

**C. Split one flight clip (Hideophis)**. speed = velocity length; m = clamp(speed*5,0,1). Body tracks get weight 2*(0.3+0.7m); wing tracks (bones 6..9) get weight 2*(0.35+0.65m) and time*1.35 when frenzied. Then a lag chain: keep a history of flight pitch and yaw; segment k uses the value from 4k ticks ago minus the previous segment's sample, yaw weighted 1, .35, .4. Sine waves (speed 0.1, degree 0.05) offset per segment add swimming motion.

**D. Shader source patching**. Hook the shader mod's transform step for vertex and fragment stages. Find known functions (minimum lighting, water fog, acid fog), rename each original and brace-match its body, then insert a replacement with the old name that calls the original and blends in cave values. Other pack families are matched by literal anchor strings around their fog code. Uniform declarations go after the version and extension lines. Fog: factor = smoothstep from min(start, 0.35*end) to end; the sight effect multiplies water fog distance by mix(1,0.15); packs that work in linear space get sRGB to linear conversion; sky is cut where the biome asks. A failed match leaves the source unchanged. Cache the result by hash of stage+source.

**E. Uniform formulas (per frame)**. a = clamp(lerp(partial, previousBiomeLight, biomeLight),0,1). base = clamp(2a). gamma = clamp(gammaOption + a). corrected = lerp(gamma, base, 1-(1-base)^4). ambient vector = corrected^2 * biome light colour (with 0.06*boss amount subtracted from the light). presence = clamp(a/0.125). Photon brightness = 1+4.8*presence in primordial or candy caves (not rear ocean). Sight effect intensity clamped 0..1; acid sight = clamp(duration/20). Cave fog colour lerps to (0.8,0.2,0.15) by boss amount; fog start/end and weight are sent with it.

**F. Hologram shader**. Vertex format position, colour, uv. time = (gameTime%400+partial)/400, phase = time. uv.x += sin/cos(screenY*64+phase)*0.001 (wobble). Scanline: if sin(screenY*512+8*phase) < -0.5 then brightness*0.75. Colour = mix(white,(0,0.7,1),saturation)*value of the texel; alpha*0.85; discard below 0.1. One render type per texture, cached.

**G. Placement search for the waterway**. For one cave: for each of 16 headings, walk rearward 8..768 until the parent biome ends; keep headings whose boundary is 88..<768. For setback 0..48 step 8: shift the layout so its back wall sits boundary-90-setback; sample hill points (grid 8) and footprint points (grid 4) at y -52, -39, -11, -10, 1 for biome fit; score = 10*wallHits - setback - 0.01*index - 120*(1-|cos of heading against preferred|) - (192-distance)*8 if the lake is near the volcano. Keep the best; memoise. All chunks of the cave read the same plan, so generation order does not matter.

**H. Curved blast streak**. Each particle has a radial direction r, a random perpendicular axis, a turn angle. At life fraction p the direction = r rotated about the axis (Rodrigues) by sin(pi*p)*(angle + variation*sin(2 pi p)). Distance uses cubic ease-out 1-(1-p)^3 from 0.45 to the power radius. Alpha fades with life.

**I. Damped vehicle steering**. yawRate accelerates 0.4 deg/tick up, 0.5 down (0.5 braking when reversing), cap 2.5 deg/tick. Pitch: cap ±50, rate cap 2, accel 0.35; braking rate = sqrt(0.7*|error|) so it lands without overshoot; target pitch from vertical velocity*360/pi scaled by clamp(1+20*accel). Bank amplitude 6 when still, 24 at speed 0.45, sign flips in reverse; bank approaches by min(2.8, 0.25*|error|), snaps below 0.025. Observed turn = low-pass 0.15, clamp ±5. Throttle approaches +1 or -0.5 at 0.02/tick; damage >=4 disables. Cockpit offset: forward 0.8 - pitch/40.

**J. Per-level bounded memo**. Map per ServerLevel (weak key); inside it a concurrent map plus a FIFO of keys; on insert past the cap evict the oldest. Caps: plans 64, ocean tiles 256, samples 16384, hoodoo chunks 512, volcano sites 128.

**K. Sub-biome blend weight**. Sample "is parent biome" on a 14x14 quart grid covering the chunk plus 5 around. For 6x6 points take the nearest non-parent cell within radius 4: value = clamp(4*distance-2, 0, 16). Per block: bilinear between the 4 surrounding points, smoothstep, divide by 16. If nothing within reach is non-parent, weight = 1 with no sampling.

**L. Order-independent decoration**. hash = worldSeed ^ x*A ^ z*B ^ salt, then xor-shift-multiply mix; (hash>>>11)*2^-53 < chance. No RandomSource, so the result does not change with chunk order or neighbour features.

**M. Protecting finished terrain**. While generating, record protected cells in a per-chunk BitSet keyed weakly by the chunk; a mixin on the world-gen region rejects later block writes and entity adds inside it; purge via a reference queue, cap 4096 chunks.


## 4. Faults not to copy

| Fault | In-game symptom | Where |
|---|---|---|
| Insect cap counts by iterating every entity in the level | Tick time grows with entity count during a boss fight | server/event/IncendinsectEvents.java:103-118 |
| Behaviour detected by walking the call stack | Breaks silently when another mod changes the caller; costs on each roar | mixin/DinosaurRoarAllianceMixin.java |
| Goal patching checked on every living entity tick | Constant overhead for all mobs | server/event/CommonEvents.java |
| Rear ocean biome tag includes the whole overworld | The feature is attempted in every overworld chunk | acr_jar/data/acr/tags (rear_ocean_generation) |
| Lake placement prediction reruns the search without the cache | Slower world generation near caves | server/level/feature/PrimordialPlacementPrediction.java |
| Per-column recomputation (river distance scan 13x13, field opening) | World generation spikes | server/level/feature/VolcanicFieldsTerrain.java |
| Protected-cell cache is filled by the feature itself [inf] | Result can depend on which chunk generated first | server/level/feature/RearOceanProtection.java |
| Weak per-level caches whose values may point back to the level [inf] | Level not released after unload | server/level/feature/PrimordialWaterwaysPlacement.java |
| Shader patching by literal anchor strings | A pack update silently drops the effect | mixin/CaveShaderTransformMixin.java |
| Shader cache never removes old entries, only stops at the cap | Disk fills to 128 MiB, then no caching | client/compat/CaveShaderCache.java |
| Glow and attachment layers added to every living renderer | Extra render work on all mobs; conflicts with other mods | mixin/ScornedRenderMixin.java |
| Sockets address model parts by list index | Attachments jump to the wrong bone when a model changes | server/entity/util/IncendinsectSockets.java |
| Animation runtime duplicated in 19 classes | A fix must be made 19 times | client/model/*GeneratedModel.java |
| Meshes emitted vertex by vertex, no baked buffers | High CPU cost with many animals | client/model/*GeneratedModel.java |
| Unused clips shipped | Jar size, confusion | client/model (rows on clip inventory) |
| Static "current rider" render state | Rider drawn twice or missing if a render throws | client/event/SubmarinePassengerRenderEvents.java; client/render/entity/layer/TrekjaraRiderLayer.java |
| Creature drops coded in Java with empty loot tables | Datapacks cannot change drops | acr_jar/data/acr/loot_tables/entities |
| Non-translatable advancement text and splash text | Stays English; splash is crude | acr_jar/data/acr/advancements; client/event/RevitalizedSplash.java |
| Empty mixin class | Dead code | mixin/CaveForgeRenderMixin.java |

## 5. Ten strongest ideas

1. CB149: drive the gait clock from distance travelled with a walk/run stride table, so feet do not slide at any speed or scale.
2. CB170: terrain leg pose with no solver: drop the root by 0.8 of the largest leg height, lift each leg by the remainder.
3. CB23: compute one region plan once and keep it in a bounded per-level memo that all chunks read.
4. CB70: place decoration by per-block seeded hash, so chunk order cannot change the result.
5. CB30: route every worldgen write through one guarded set() that refuses bedrock, block entities and other content.
6. CB67: a data-driven placement filter keeps trees and structures out of built park areas, predicted before terrain exists.
7. CB193: eye bones slide toward the camera, a cheap close-up sign of life behind enclosure glass.
8. CB152: footfalls and roars ripple nearby water as an approach warning.
9. CB220: the wanted food floats over a taming animal, so the player sees the request without a guide.
10. CB151: tail yaw follows body yaw at 8 degrees per tick (lag capped at 50), follow-through with no clip.
