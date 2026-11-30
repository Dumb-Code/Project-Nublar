# Ice and Fire CE: changes since 55c5dec and systems the first survey skipped

Scope: Ice and Fire Community Edition (IaF CE), branch `master` at 820ce75 (2026-11-30, Minecraft 26.1.2, NeoForge, mod 2.2.2). Part A covers the 57 commits after 55c5dec (the 2026-10-10 survey point). Part B covers systems the first note (`research_notes/Reference mod survey for Beta/fossils_revival_and_ice_and_fire.md`) did not read. Part C covers release and issue facts. The first note's content is not repeated.

Label key: `[v]` verified in source at the stated commit, `[doc]` from the repo's docs, changelog or commit messages, `[inf]` inference. No IaF code is reproduced. Mechanisms are described in words.

Link bases:

- `S` = `https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/`
- `R` = `https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/`
- `D` = `https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/`
- Commits: `https://github.com/IAFEnvoy/IceAndFire-CE/commit/<hash>`

Branch facts used below: `master` is Minecraft 26.1.2 (mod 2.2.2). `1.21.1` (face9fd, mod 2.2.2) and `1.20.1` (caaba3e, mod 1.3.2) are still maintained. `geckolib-test` (fb9c741, 2026-08-14) is an experiment. `[v]` [gradle.properties on master](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/gradle.properties).

---

## A1. Flight rework (commit 15a31e4, 2026-10-11)

### Takeaway
The commit merges an outside add-on, "IAF Flight Rework" by burknado, into the mod. The add-on used mixins. The mod now has the same logic inside its own classes and its own config. Everything is off by default, so the old flight still runs unless a server turns it on. The rework adds one idea to three flying mounts (amphithere, hippogryph, dragon): a flight stamina bar. Only the amphithere also gets a new control scheme.

### What it replaced
- The add-on's standalone JSON config is gone. Its values are now entries in the mod's common config. `[doc]` [commit 15a31e4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/15a31e4), [1.21.1 original merge dacbe48e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/dacbe48e).
- Old behaviour that stays when the switch is off: free flight with no limit. Dragons end a flight by a random timer (`flyTicks` above 6000) or by the rider's down key. `[v]` [DragonBaseEntity L1579-L1581](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1579-L1581).

### Switches (all default off)
| Mount | Switch | Config section |
|---|---|---|
| Amphithere | `flightRework` | `amphithere` |
| Hippogryph | `flightStamina` | `hippogryphs` |
| Dragon (all three types) | `flightStamina` | `dragon` |

`[v]` [IafCommonConfig L93, L110, L230](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L93-L98). A shared interface `IFlightStamina` gives all three the same five members (stamina, max, gliding flag, enabled flag). `[v]` [IFlightStamina.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/util/IFlightStamina.java).

### State model (the part the rework adds)
1. Stamina is one synched float on each mount. It is not saved to disk. The entity data starts at the maximum on every load. `[v]` (no save or load call for stamina in the three entity files; the dragon's save list is at [DragonBaseEntity L820-L846](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L820-L846)).
2. A "gliding" flag means "out of stamina". It is not synched. Both sides derive it from the synched stamina. `[v]` [AmphithereEntity L845-L848](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L845-L848), [DragonBaseEntity L726-L728](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L726-L728).
3. The flag has a hysteresis. It turns on when stamina drops to the enter threshold (0 by default). It stays on until stamina is back at the maximum. A mount that hit zero cannot fly again until it has fully rested.
4. Stamina changes every tick on the authoritative side only (the side that controls the mount, or the server for AI mounts). `[v]` same methods.
5. While airborne and not in a fluid: stamina falls by an idle cost every tick. A climb (positive vertical speed) costs extra in proportion to the climb speed. A descent refunds stamina in proportion to the fall speed. For the dragon and hippogryph the refund is capped at the idle cost, so a dive can never make stamina rise. `[v]` [DragonBaseEntity L2239-L2253](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L2239-L2253), [HippogryphEntity L722-L736](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/HippogryphEntity.java#L722-L736).
6. Stamina regenerates by a flat amount per tick whenever the mount is not flying or hovering (or is in water or lava). `[v]` [DragonBaseEntity L1807-L1820](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1807-L1820), [HippogryphEntity L958-L975](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/HippogryphEntity.java#L958-L975).

### Value table
| Value | Amphithere | Hippogryph | Dragon |
|---|---|---|---|
| Max stamina | 200 | 200 | 100 x stage (100 to 500) |
| Idle drain per tick | 0.25 | 0.25 | 0.25 |
| Extra drain per unit of climb speed | 2 | 2 | 2 |
| Refund per unit of fall speed | idle drain / flight speed (0.3125) | 1, capped at idle drain | 1, capped at idle drain |
| Regen per tick when not flying | 4 | 4 | 4 |
| Glide enter threshold | 0 | 0 | 0 |

`[v]` [IafCommonConfig L93-L98, L110-L115, L230-L243](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L93-L98), [AmphithereEntity L831-L836](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L831-L836). Dragon stage is 1 below 25 days, then 2, 3, 4, 5 at 25, 50, 75, 100 days. `[v]` [DragonBaseEntity L1650-L1657](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1650-L1657).

Derived numbers for the amphithere `[inf]`: level flight at 0.8 blocks per tick drains 0.25 per tick, so 200 stamina lasts 800 ticks (40 s). A forced 45 degree climb has vertical speed about 0.57, so it drains about 1.4 per tick and lasts about 145 ticks (7 s). A straight dive at full speed refunds exactly the idle drain. Rest from zero to full takes 50 ticks (2.5 s) on the ground.

### Dragon: what changes in each phase
Base flight, unchanged by the rework: a dragon is on the ground, hovering, or flying. `[v]` [IafDragonLogic L131-L190](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/util/dragon/IafDragonLogic.java#L131-L190).

1. Take-off (wild or AI): needs flight clearance, on the ground or in water, not sitting, not a baby, not asleep, no passenger. Then a 1-in-1500 chance per tick (also at once if the dragon is below the world floor, or on a target-height condition whose full text was cut in my read). It enters hover.
2. Hover: each tick it gains +0.08 vertical speed (+0.12 in water). After 40 hover ticks it switches to flying and resets both counters.
3. Flying: a flight manager sets a target. The AI move control turns at most 4 degrees per tick (10 when tackling). Speed modifier rises toward 1.8. Per-axis motion is capped at 0.2 per tick. Speed scales by min(1, distance/50 + 0.3), so it slows near the target. A horizontal collision turns the dragon 180 degrees and resets speed to 0.1. `[v]` [IafDragonFlightManager L198-L282](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/util/dragon/IafDragonFlightManager.java#L198-L282).
4. Landing: the dragon wants to land when `flyTicks` is above 6000, or going-down is held, or (rework) it is gliding, or flying for 40 ticks with zero fly progress, or chained for 100 ticks. If it is not over air it lands at once. If it is over air it hovers and drifts down at -0.25 per tick. `[v]` [DragonBaseEntity L1579-L1581](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1579-L1581), [IafDragonLogic L131-L162](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/util/dragon/IafDragonLogic.java#L131-L162).
5. Ridden flight (not new, but this is the control scheme the rework hooks into): speed is the movement attribute times (5.2 + up to 1.5 by speed rank). Backward input halves forward; strafing is x0.4. Space and the down key give vertical +1 or -1. Sprinting switches to a mouse-pitch glide: speed x1.5, strafing x0.1, a speed bonus from diving clamped between -0.8 and +1.5 that decays 1 percent per tick. Motion is damped x0.9 per tick on all axes. `[v]` [DragonBaseEntity L2086-L2177](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L2086-L2177).
6. Rework on the dragon: while gliding, rider input is overridden to full descent. The dragon lands as soon as it touches the ground and cannot take off again until stamina is full. `[v]` [DragonBaseEntity L2102-L2110, L2336-L2341](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L2102-L2110).

### Amphithere: full new control scheme (config `flightRework`)
1. Take-off by itself: a grounded adult with full stamina and no passenger has a 1-in-200 chance per tick to jump (+0.5 vertical; +1.2 if standing in water or lava). `[v]` [AmphithereEntity L533-L554](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L533-L554).
2. An untamed amphithere with a rider and full stamina takes off at once. `[v]` same lines.
3. Rider climb input (pitch above 25 degrees up) works only with full stamina, outside a fluid, and while the mount's own pitch is at most 20 degrees. `[v]` [AmphithereEntity L522-L528](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L522-L528).
4. In the air, movement input is ignored. The mount flies at a constant speed (0.8 blocks per tick) along its own rotation. The up key forces a 45 degree climb. The down key, or being out of stamina, forces a 30 degree descent. Body pitch follows the velocity. `[v]` [AmphithereEntity L1025-L1057](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L1025-L1057), [L1082-L1084](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L1082-L1084).
5. Touching water or lava: flight ends, speed is scaled to 0.2, and any rider is thrown off. `[v]` [AmphithereEntity L760-L768, L1025-L1033](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L760-L768).
6. Landing: gliding and touching ground ends flight. Standing on ground never counts as "over air", so it stops flapping. `[v]` [AmphithereEntity L1135-L1139](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L1135-L1139).
7. AI target choice: pick a random angle, a distance from 15 to 30 blocks, find the ground by scanning down 6 to 11 blocks, then add an altitude of 8 to 20 blocks. Over a fluid the target is 10 above the ground instead. The old way was a point within plus or minus 15 (30 range), or plus or minus 7 (15 range) after a collision. `[v]` [AmphithereEntity L121-L168](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L121-L168), [config L236-L243](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L236-L243).
8. Rider seat follows body pitch while flying, so the rider does not slide off. A custom feature renderer draws the rider on the mount. The standalone player render is cancelled except in first person. Sodium or Embeddium loaded: the cancel is skipped. `[v]` [FlightClientEvents](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/client/FlightClientEvents.java#L35-L53).

### Hippogryph
- With stamina on, the spontaneous 1-in-1200 take-off and the "hover when the target is 3 blocks above" rule are switched off. Flight comes from the rider or from the later fix in 26189e6 (see A4). `[v]` [HippogryphEntity](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/HippogryphEntity.java#L722-L760).
- Each tick in the air, total speed is capped at the larger of the horizontal and vertical parts, so a dive cannot become a nosedive. `[v]` same file, `normalizeFlightMovement`.
- An exhausted hippogryph gets vertical -0.2 even if the rider holds jump. `[v]` same file.

### HUD
A GUI layer above the hotbar draws the vanilla jump-bar sprites (182 x 5 px, 25 px above the bottom) as the stamina bar. It shows only when the ridden mount has the switch on. The fill is a scissor clip of the progress sprite. `[v]` [FlightStaminaOverlay.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/client/FlightStaminaOverlay.java#L15-L44).

### Other knobs in the same commit (all default to the old value)
Armour protection and toughness lists per set, breath and projectile reduction switches, cosmetic armour unbreakable, pixie wand cooldown (5) and charge effect (100 ticks), hydra heart regen duration (900), death worm gauntlet range (5) and knockback, sea serpent health modifiers (normal x1, ancient x1.5), dragon minimum stage to break blocks (0), water pathfinding avoid (water malus 8), dragon cave Y offset (0), hippocampus bubble-column immunity, siren beach spawns (off; weight 10, group 1, min player distance 48, despawn at morning on). `[v]` [IafCommonConfig L86-L98, L145-L158, L304-L331, L333-L367](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L86-L98).

---

## A2. Dragons destroy boats (b95e0be, 2026-10-11)

- Fault: a vanilla boat picks up any entity whose box touches it. A dragon walking over a boat ended up riding it and could not leave. `[doc]` [commit b95e0be](https://github.com/IAFEnvoy/IceAndFire-CE/commit/b95e0be).
- Rule (config `dragon.destroyBoats`, default on): every server tick, after the stuck-dig check, the dragon (1) if it rides a boat as its root vehicle, removes that boat and stops riding; (2) finds every boat in its box grown by 0.5 and hits each with a lethal damage from the dragon (`mobAttack`, maximum float), so the boat's own break logic drops the planks. `[v]` [DragonBaseEntity L1789-L1798, L1826-L1844](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1789-L1798), [config L70](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L70).
- The cost is one box query per dragon per tick on the server. `[inf]`
- The sea serpent already broke boats it caught. `[doc]` same commit message.

---

## A3. Biome tags (49c0a60, 2026-10-11)

Design, in order:

1. Each creature or structure has a biome tag under `tags/worldgen/biome/entity_gen` or `structure_gen`. They listed only concrete vanilla biomes, so modded biomes never counted. `[doc]` [commit 49c0a60](https://github.com/IAFEnvoy/IceAndFire-CE/commit/49c0a60).
2. The commit adds optional entries for the common category tags (`#c:is_jungle`, `is_forest`, `is_badlands`, `is_savanna`, `is_hill`, `is_ocean`, `is_beach`, `is_taiga`, `is_windswept`, `is_plains`, `is_desert`, `is_swamp`, `is_mountain`, `is_snowy`, `is_icy`, `is_cold`) next to the vanilla entries. Each is marked not required, so a tag that does not exist breaks nothing. `[v]` [hippogryph_white.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/data/iceandfire/tags/worldgen/biome/entity_gen/hippogryph_white.json), [lightning.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/data/iceandfire/tags/worldgen/biome/structure_gen/lightning.json).
3. Bug found on the way: fire and ice used `#c:climate_hot` and `#c:climate_cold`, names NeoForge never defines. The tags were silently empty. They now use `#c:is_hot`, `#c:is_cold` and add `#c:is_snowy` for ice. `[doc]` same commit message. `[v]` [fire.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/data/iceandfire/tags/worldgen/biome/structure_gen/fire.json).
4. Cave and roost split: dragon caves and roosts shared one tag per element. A pack that wanted different biomes had to override six structure files. The commit adds six tags (`fire_cave`, `fire_roost`, `ice_cave`, `ice_roost`, `lightning_cave`, `lightning_roost`). Each only lists the element tag. The structure files point at the split tags. Changing the element tag moves both; changing a split tag moves one. `[v]` [fire_cave.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/data/iceandfire/tags/worldgen/biome/structure_gen/fire_cave.json), [fire_dragon_cave.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/data/iceandfire/worldgen/structure/fire_dragon_cave.json).

---

## A4. Smaller commits: fault, cause, fix

| Commit | In-game fault | Cause | Fix |
|---|---|---|---|
| 6f83407 (2026-11-24, release 2.2.2) | Dead dragon could not be looted after an earlier fix; fire, ice and lightning dragons did not convert gravel or cobblestone from other mods; sand did nothing | The damage-indicator workaround for #284 changed corpse and part selection; conversion tested block names | Corpse and part selection restored to the original behaviour. Conversion uses tags `c:gravels` and `c:cobblestones`. Sand and red sand turn into the elemental gravel. Suspicious sand is skipped. Forge input rejects dead dragons. `[doc]` [issue-302](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-302-gravel-tags.md), [changelog-bugfix](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/changelog-bugfix.md) |
| 15588a8 (2026-11-21, 2.2.1-bugfix) | Dragon corpses could not be harvested; forge breath missed far from spawn | Corpse: see B3. Forge: target was block + 0.5 in float, which loses the half block at large coordinates (example at 8,388,608) | Corpse interaction restored. Target uses 0.5 in double precision for all three dragon types. `[doc]` [dragonforge-coordinate-precision](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/dragonforge-coordinate-precision.md), [dragon-corpse-harvesting-bugfix](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/dragon-corpse-harvesting-bugfix.md) |
| 26189e6 (2026-11-13) | Hippogryphs flew very high then fell; Stymphalian bird flock crashed the server (1.20.1); lightning forge picked the wrong dragon; ice dragon nests in the End | Hippogryph: upward speed with no flight target. Birds: empty flock leader dereferenced. Forge: different range and sight rules than the breath. Nests: no dimension rule | Hippogryph: bounded take-off speed, targets 4 to 12 blocks above terrain, controlled descent. Birds: refresh leader, handle empty flock. Forge: shared "awake living adult, right element, tamed or chained, 50 blocks, head-to-input ray" check. New default-on config `preventIceDragonStructuresInEnd`, enforced by a mixin that rejects the structure start before pieces are placed. `[doc]` [issue-fixes-284-290-291-295](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-fixes-284-290-291-295.md). `[v]` [config L373](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L373) |
| d3e1ce4 (2026-09-15) | A baby dragon on the player's shoulder could not be removed with sneak | The ride tick called the entity tick directly, not the parent ride tick. NeoForge fires its tick events only from the parent ride tick, so the client listener that reads the sneak key never ran. The server also dropped the control packet unless the player rode the creature | Call the parent ride tick. Accept the control packet in the other direction too. `[doc]` [commit d3e1ce4](https://github.com/IAFEnvoy/IceAndFire-CE/commit/d3e1ce4) |
| a9ddaf5 (2026-09-20) | Roost boulders sank into the ground or floated one block up | Descent stopped on the `grasses` tag, which holds plants (short grass, fern), not the grass block | Stop on the grass block itself. `[doc]` [commit a9ddaf5](https://github.com/IAFEnvoy/IceAndFire-CE/commit/a9ddaf5) |
| f940423 (2026-10-11) | Dragonsteel chain lightning did about 1 damage | The chain was seeded with the enchantment fallback value of 1 | Seed from the weapon's attack damage (24 by default for dragonsteel); later links still scale by the reduction setting. `[doc]` [commit f940423](https://github.com/IAFEnvoy/IceAndFire-CE/commit/f940423) |
| 9f22255 (2026-10-11) | Dragonbone tools could not mine obsidian or ancient debris; several swords were wood tier | Tool tiers used a "incorrect for" tag one or two steps too low | Dragonbone moves to diamond tier; troll club, hippogryph sword, Stymphalian dagger, amphithere macuahuitl and ghost sword move to iron tier. `[doc]` [commit 9f22255](https://github.com/IAFEnvoy/IceAndFire-CE/commit/9f22255) |
| 63a3bba (2026-10-01) | Duplicate copper gear next to vanilla's | Vanilla added copper tools and armour | Mod's copper set deleted (96 files). `[doc]` [commit 63a3bba](https://github.com/IAFEnvoy/IceAndFire-CE/commit/63a3bba) |
| fdd5efe (2026-10-04) | none; data only | n/a | Rewrites the ProjectE EMC value file (166 lines added). `[doc]` [commit fdd5efe](https://github.com/IAFEnvoy/IceAndFire-CE/commit/fdd5efe) |

Another fault in the same period, not asked for but linked: #292 crashed the client when a dragon grabbed a player. The code cast the client level to the server level while the grab animation ran. The damage step now requires a server level. `[doc]` [issue-292](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-292.md).

---

## B1. Bestiary (in-game guide book)

### Takeaway
A hybrid. Page list and page counts are code. Page text and the little pictures on a page are plain text files in the language folder. A book item holds the unlocked pages. Players unlock pages at a lectern with a manuscript item. The book draws no live entities. Creature pictures are pre-drawn sheets.

### Facts
- Page registry: a code registry of 25 pages, each a name and a page count (for example `firedragon` 4, `lightningdragon` 5, `introduction` 2). `[v]` [IafBestiaryPages.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/registry/IafBestiaryPages.java#L10-L35), [BestiaryPage.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/data/BestiaryPage.java).
- Unlock state: the book item holds a data component with the list of unlocked pages. A new book starts with only the introduction. `[v]` [BestiaryItem.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/item/BestiaryItem.java#L21-L24), [BestiaryPageComponent.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/item/component/BestiaryPageComponent.java).
- Unlock rule: at the lectern the player puts in a book and manuscripts. The lectern shows 3 random locked pages (shuffled by game time). Choosing one costs 3 manuscripts, adds the page to the book, then reshuffles. `[v]` [LecternMenu L108-L140](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/screen/menu/LecternMenu.java#L108-L140), [LecternBlockEntity L85-L142](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/item/block/entity/LecternBlockEntity.java#L85-L142).
- Hover text lists unlocked page names while Shift is held. `[v]` [BestiaryItem L38-L49](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/item/BestiaryItem.java#L38-L49).
- Layout: a 390 x 245 two-page spread. An index screen lists unlocked pages in two columns, 10 per index page, with previous and next buttons and a page-turn sound. Page title is drawn at 2x (or shrunk to fit). Text lines are 10 px apart. Lines 0 to 19 go on the left page, the rest on the right. `[v]` [BestiaryScreen L36-L200, L776-L797](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/screen/gui/bestiary/BestiaryScreen.java#L36-L200).
- Text files: `lang/bestiary/<language>_0/<page>_<n>.txt`, one per page. If the file for the player's language is missing, it falls back to `en_us_0`. A line with no angle brackets is body text (a blank line gives spacing). `[v]` [BestiaryScreen L52-L121](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/screen/gui/bestiary/BestiaryScreen.java#L52-L121). Seven languages ship. `[v]` [directory listing](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/resources/assets/iceandfire/lang/bestiary).
- Directives in the same file: `<image>` (texture, position, UV, size, scale), `<item>` and `<block>` (registry id, position, scale), `<recipe>` (result plus up to 9 ingredients drawn as a 3 x 3 grid with an arrow frame). Counts across the English files: 24 files use `image`, 11 use `item`, 1 uses `block`, 6 use `recipe`. A bad directive logs a warning and is skipped. `[v]` same code, same directory.
- Cache: parsed pages are cached per file. A client reload listener bumps a generation counter and the cache clears. `[v]` [IceAndFireClient L54-L59](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/IceAndFireClient.java#L54-L59).
- Pictures: sheets under `textures/gui/bestiary/` (`drawings_firedragon.png`, `drawings_firedragon_attacks.png`, `drawings_0` to `_2`, and per-type files for ice and lightning). The screen has no entity-render call. `[v]` (grep of the screen file for entity rendering: none; texture list at [textures/gui/bestiary](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/resources/assets/iceandfire/textures/gui/bestiary)).
- Weak spot: about 500 lines of `drawPerPage` hard-code extra pictures by page type and page number, so some layout is still in Java. `[v]` [BestiaryScreen L231-L742](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/screen/gui/bestiary/BestiaryScreen.java#L231-L742).
- Port faults seen on 26.1: page text dropped for zero-alpha colours (1be0b9e), wrong blit overload (77c279d). Issue #244 reports stray Java imports in prose, a wrong text encoding in pt_br pages and dead item ids in the page files. `[doc]` [commit 1be0b9e](https://github.com/IAFEnvoy/IceAndFire-CE/commit/1be0b9e), [commit 77c279d](https://github.com/IAFEnvoy/IceAndFire-CE/commit/77c279d); issue list in C.

---

## B2. Compatibility layers

### Takeaway
IaF CE keeps these optional by three rules: the toml lists none of them as a dependency, each integration lives in its own `compat` package that only the other mod loads, and unavailable ones are removed from the compile on master.

| Layer | What the player sees | Mechanism |
|---|---|---|
| JEI | Three recipe categories, one per dragon forge (fire, ice, lightning), each with the forge core block as its catalyst. The bestiary screen is registered as a full-screen GUI so the JEI overlay does not sit on the book. | `[v]` [IceAndFireJeiPlugin](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/jei/IceAndFireJeiPlugin.java#L26-L120). Recipes come from a client cache filled by a data-pack sync event that asks NeoForge to send the forge recipe type to clients. If the cache is empty the plugin logs and skips. `[v]` [DragonForgeRecipeSync](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/recipe/DragonForgeRecipeSync.java). Fixed in b332c67 and cf5bb33 after "JEI missing forge recipes" (#256). |
| EMI | The same three forge categories with the forge texture and workstation. | Reads recipes from the recipe manager. `[v]` [ForgeRecipeHolder](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/emi/ForgeRecipeHolder.java). Excluded from the build on master. |
| Jade | Dragon: "Stage N", age in days, sex. Dragon egg block in ice: hatch time in seconds. Dragon egg entity: line from its own provider. A part entity (head, wing, tail): the tooltip is cleared and shows the parent's name, health bar, armour bar and the same dragon lines. | `[v]` [IceAndFireJadePlugin](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/jade/IceAndFireJadePlugin.java), [MultipartComponentProvider](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/jade/MultipartComponentProvider.java#L25-L45), [DragonComponentProvider](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/jade/DragonComponentProvider.java). Tooltip text is hard-coded English for sex. |
| Ponder | One scene per forge type, built step by step: floor, layers of the forge, text "this is the core", "the dragon must see this block", then a seated dragon is created at age 50 days with a speak animation, then "you need the correct type of dragon". A custom tag "Dragon Forge" groups the three. | `[v]` [IceAndFirePonderPlugin](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/ponder/IceAndFirePonderPlugin.java), [DragonForgeStoryBoard](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/ponder/DragonForgeStoryBoard.java#L30-L80). Excluded from the build on master. A crash at the end of the ice scene was issue #253. |
| Others in the same folder | Curios slots for armour-like items. Farmer's Delight check inside one food item. Sodium and Embeddium check in the flight client code. ProjectE conversions and Ars Nouveau. | `[v]` [compat directory](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/java/com/iafenvoy/iceandfire/compat). |

How optional is kept `[v]`:
- The mod's toml requires only NeoForge, Minecraft, Uranus and Jupiter. [neoforge.mods.toml](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/templates/META-INF/neoforge.mods.toml#L66-L106).
- JEI is compile-only. Jade is a normal build dependency (not in the toml). The JEI, EMI and Jade plugin classes are found by those mods through their own annotations (`@JeiPlugin`, `@EmiEntrypoint`, `@WailaPlugin`), so IaF CE never calls them. [build.gradle L186-L197](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L186-L197).
- Where a mod has no 26.1.2 release, the source folders are excluded from compilation: Ponder, EMI, ProjectE mapper, Ars Nouveau compat. [build.gradle L35-L40](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/build.gradle#L35-L40). Those files stay in the tree for the older branches.
- Direct calls are guarded by a loaded-mod check (Farmer's Delight, Sodium). `[v]` [DelightFoodItem L21](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/delight/DelightFoodItem.java#L21), [IafClientCompat](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/compat/IafClientCompat.java).

---

## B3. Dragon corpse and harvest loop (additions to the first note)

First note covers the clicks, the staged drops and the blood bottle. Added here:

1. Death: on the first death tick the entity is set to "model dead", loses its passengers, and its death timer is reset to zero so it never reaches the vanilla despawn point. It requires persistence, so it never despawns by distance. It takes damage from nothing except falling out of the world. It falls at 0.2 per tick when the block below is air. `[v]` [DragonBaseEntity L623-L637, L1694-L1696, L1761-L1766](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L623-L637).
2. On death the dragon's hunger rises by its own food value (the purpose is not stated in the code). `[v]` [DragonBaseEntity L2512-L2515](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L2512-L2515).
3. Harvest stage count: last stage = min(age in days / 5, 25). Body removal in the death tick uses the uncapped value. Each click adds one stage. `[v]` [DragonBaseEntity L1142, L627](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1139-L1142).
4. Loot table by stage: before half the stages, the male or female table. From half on ("skeletal"), the skeleton table. `[v]` [FireDragonEntity L297-L303](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/FireDragonEntity.java#L297-L303), [DragonBaseEntity L2918-L2920](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L2918-L2920).
5. Table contents (fire dragon): male or female table rolls once: scales weight 60, flesh weight 40; the female table adds an egg at weight 2. Skeleton table: dragon bone only. `[v]` [loot_table/entities/dragon](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/resources/data/iceandfire/loot_table/entities/dragon).
6. A loot function scales counts by age: bone 1 + random(1 + age/25); scales age/25 + random(1 + age/5); flesh 1 + random(1 + age/25). A young dragon's "egg" roll turns into scales. `[v]` [DragonLootFunction L29-L56](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/loot/DragonLootFunction.java#L29-L56).
7. Sound: bone drops play a skeleton sound, anything else a leather sound. `[v]` [DragonBaseEntity L1340-L1347](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1340-L1347).
8. No decay timer. The corpse lasts until fully harvested. Config can turn off blood, heart or skull loot. `[v]` [IafCommonConfig L84-L88](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L84-L88).
9. Interaction path (the part that broke three times, #284, #301, #303): a dead dragon reports "alive" while the model is dead and not removed. That keeps vanilla's normal mob-interaction entry working. On the client, a valid harvest click returns success at once, so one click cannot also fire the off hand. Build permission is checked. `[v]` [DragonBaseEntity L1132-L1136, L1288-L1294](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L1132-L1136). Forge eligibility rejects model-dead dragons, so a corpse cannot power a forge. `[doc]` [dragon-corpse-harvesting-bugfix](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/dragon-corpse-harvesting-bugfix.md).
10. Test method after the third failure: a client test that uses the real crosshair, the use key and network packets, over 72 cases (3 dragon types x 4 targets: body, head, outer wing, tail tip x 6 actions: empty hand, bottle, off-hand, last-stage skull, unrelated item, adventure mode). A server test also clicks all ten parts of each dragon. The earlier test called the interaction method directly and passed while the real click failed. `[doc]` same file. Regression code is behind a Gradle property and excluded from release jars. `[doc]` [issue-fixes doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-fixes-284-290-291-295.md).

---

## B4. Data: components, attachments, synched data, saves

Facts first `[v]`:
- There is no datagen. The repo has no generated-resources folder and no data-provider classes (0 matching tracked files). All JSON under `data/iceandfire/` is hand-written. Species-like types (dragon colour, dragon type, hippogryph type, sea serpent type, troll type, bestiary page) are code registries built with a plain `DefaultedMappedRegistry`, not data-pack registries. [IafRegistries.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/registry/IafRegistries.java).
- Item data components (saved to disk, some synced): tick counter, user id, active flag, hippogryph egg type, bestiary pages, dragon horn, dragon skull (stage and age), stone status, a raw NBT component, and a "crystal dragon data" NBT component. A code comment marks the NBT ones as needing a data fix. [IafDataComponents.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/registry/IafDataComponents.java#L18-L52).
- Entity attachments (`data/component`, despite the name): `ChainData` (UUIDs the entity is chained to) and `MiscData` (love ticks, lunge ticks, UUIDs of cockatrice scepters targeting it). Each has a codec for saving and a stream codec for syncing. One handler ticks both for every living entity after its tick and calls the sync only when the attachment says it is dirty. [IafAttachments.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/registry/IafAttachments.java#L19-L42), [IafEntityAttachment.java](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/util/attachment/IafEntityAttachment.java).
- Synched entity data (fast per-tick display state): dragon hunger, model-dead, death stage, dragon pitch, crystal-bound, custom pose, flight stamina, and similar. [DragonBaseEntity L113-L135](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L113-L135).
- Entity save: the dragon writes about 25 named fields by hand (hunger, age ticks, gender, variant, sleeping, tamed, flying, hovering, death stage, model dead, home position, command, inventory, crystal bound, brushed time), then lets subclasses add an extension compound. Reads use "get or default". [DragonBaseEntity L820-L890](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L820-L890).
- Save compatibility: there is no data-fixer code. The README warns saves are not compatible with the original mod. `[doc]` first note. Compatibility is handled by tolerant readers instead: a bad or missing colour on an egg-in-ice block is read as "no type" and does not throw (issue #285, 2026-11-05 fix). `[doc]` [issue-285](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-285.md). An empty variant string on a dragon was issue #282.
- Rule of thumb in this code `[inf]`: anything the renderer or HUD needs each tick is synched entity data; anything that is a list or an optional extra and changes rarely is an attachment with a dirty flag; anything that travels with an item is a data component.

---

## B5. Built-in legacy texture pack

- What ships: a folder `resourcepacks/iaf_legacy` inside the jar with 391 files: 373 item textures, 10 block textures, 6 particle textures, `pack.mcmeta` and `pack.png`. No models, no lang. `[v]` [folder](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/resources/resourcepacks/iaf_legacy).
- Registration: a client event adds a pack finder for that path, for client resources, with a translated display name ("Ice And Fire Legacy Textures"), source "built-in", always-active false, position top. So it appears in the pack screen, is off by default, and when enabled sits above the mod's own assets. `[v]` [IceAndFireClient L61-L63](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/IceAndFireClient.java#L61-L63).
- Pack metadata: description key "Textures before IAF-CE 2.0"; min and max format both 84. `[v]` [pack.mcmeta](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/resourcepacks/iaf_legacy/pack.mcmeta), [en_us.json L1698-L1699](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/assets/iceandfire/lang/en_us.json#L1698-L1699).
- Why it exists: players asked for the old item textures (#258, closed). `[doc]` issue list in C.

---

## B6. Pathfinding and Uranus

- IaF CE owns 5 files in `entity/pathfinding/` (435 lines): a cyclops navigation, a flying-creature navigation (extends vanilla flying navigation), and three for the death worm (land navigation, sand navigation, node evaluator). `[v]` [directory](https://github.com/IAFEnvoy/IceAndFire-CE/tree/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/pathfinding).
- Uranus owns the rest. The dragon uses `AdvancedPathNavigate` (with movement type, stuck handler, custom-size and passability interfaces) from Uranus package `object.entity.pathfinding.raycoms`. The package name suggests a port of a colony-mod async path system. `[v]` [DragonBaseEntity L539-L552](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/DragonBaseEntity.java#L539-L552). `[inf]` for the origin.
- Uranus imports by count in IaF CE source: animation (`IAnimatedEntity`, `Animation`, `AnimationHandler`) about 87; Tabula model classes and `AdvancedModelBox` about 130; `RandomHelper` 12; `RegistryHelper` 8; `FoodUtils` 3; `AdvancedPathNavigate` 3. `[v]` (import count over `src/main/java`.)
- Required versions on master: Uranus 3.0-alpha.1 or newer, Jupiter 2.4.3 or newer. [neoforge.mods.toml L92-L104](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/templates/META-INF/neoforge.mods.toml#L92-L104).
- Uranus is public: `https://github.com/IAFEnvoy/Uranus`, default branch `master`, branches 1.20.1, 1.20.4, 1.21.1-arch, 1.21.1, master. Last commit on master 2026-08-20 ("update build script"). Description: "A Library contains animation engine, object helper and so on. Partly based on LLibrary and Citadel." `[v]` (GitHub API query on 2026-11-30.) Not studied.

---

## B7. `geckolib-test` branch

- Log (newest first): fb9c741 2026-08-14 fix #240; d07e2d9 skull stacking and multipart collision (#247); 24da1b4 2026-08-10 "use PartEntity instead of custom entity"; five bug-fix commits on 2026-08-03 and 2026-08-04; 3548a65 2026-07-18 "geckolib test 1" is the first experiment commit. It forked from master at 018d56a (2026-07-18). `[v]` (`git log origin/geckolib-test`).
- Size: 271 files changed against the fork point, about 66,800 lines added. `[v]` (`git diff --stat`).
- What moved to GeckoLib: the three dragon types and the sea serpent. Each gets a `.geo.json` and a `.animation.json` (the dragon animation files are 16,000 to 18,600 lines each), a texture folder `textures/entity/geckolib/`, and a `GeoModel` class. The Tabula animator classes for dragons and sea serpent, the dragon armour, banner, eyes and rider feature renderers, and the seaserpent `.tbl` frame files were deleted and replaced by Geo overlay and attachment layers. GeckoLib 4.9.2 was used. `[v]` [branch tree](https://github.com/IAFEnvoy/IceAndFire-CE/tree/fb9c741/src/main/java/com/iafenvoy/iceandfire/render/model).
- Not moved: cyclops, death worm, hydra and the other creatures still use Tabula. Only the multipart rewrite touched them. `[v]` (file list).
- The branch also replaced the custom multipart entity and two client-to-server packets (part interact and part hit) with the vanilla `PartEntity` base class. `[v]` [24da1b4 diff stat](https://github.com/IAFEnvoy/IceAndFire-CE/commit/24da1b4).
- Outcome: the branch is not merged. `git branch --contains fb9c741` lists only the branch itself. The PartEntity change did land on master separately as ef10e27 (2026-08-18, "use native multipart entities and full dragon collision bounds"). Master's `MultipartPartEntity` now extends `PartEntity`, and no multipart payload files remain. `[v]` [MultipartPartEntity L29](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/MultipartPartEntity.java#L29), [commit ef10e27](https://github.com/IAFEnvoy/IceAndFire-CE/commit/ef10e27).
- Does master use GeckoLib? No. `build.gradle` lists the GeckoLib maven and `geckolib_version=4.7.7`, but no Java file imports GeckoLib and master has no `geo.json` or `animation.json`. `[v]` (`grep -ril geckolib src` returns nothing; `git ls-tree` count 0.) The property is a leftover.
- `[inf]` The project tried GeckoLib for its biggest models for about a month and kept Tabula on its own library.

---

## B8. Siren charm post effect (80cf174, 2026-11-04)

- Player sees: while a siren sings, the screen turns pink-red. `[v]`
- When: the server checks every 20 ticks. A singing siren (not stone) finds every living target in a box 50 wide, 12 high, 50 wide that matches the prey rule (players not in creative or spectator, plus tagged mobs), is at least 5 blocks away, and wears no earplugs. Each target gets the Siren Charm effect for 30 ticks. The effect is harmful, pink, with heart particles. `[v]` [SirenEntity L264-L272](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/SirenEntity.java#L264-L272), [SirenCharmStatusEffect](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/effect/SirenCharmStatusEffect.java).
- Client: each client tick, if the client config `siren.shader` is on (default on) and the local player has the effect, the "siren" post effect is set on the game renderer; otherwise it is cleared. `[v]` [SirenShaderRenderHelper](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/render/SirenShaderRenderHelper.java#L17-L40), [IafClientConfig L12](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafClientConfig.java#L12).
- Cause of the crash fixed (#293): the old shader lived in `shaders/post/` and 26.1 reads `post_effect/`. The new file has two passes, a colour-matrix pass (green x0.4, blue x0.6) then a blit modulated by (1.0, 0.8, 0.8). `[v]` [post_effect/siren.json](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/resources/assets/iceandfire/post_effect/siren.json).

---

## C. Maintenance facts

### Cadence since September 2026
| Branch | Commits Sep / Oct / Nov | Version steps (date: version) |
|---|---|---|
| master (26.1.2) | 12 / 12 / 13 | 09-14 2.2-beta.1; 09-20 2.2-beta.2 and beta.3; 10-11 2.2-beta.4; 11-05 2.2; 11-20 2.2.1; 11-21 2.2.1-bugfix; 11-24 2.2.2 |
| 1.21.1 | 5 / 10 / 7 | 09-20 2.1.3; 10-11 2.1.4; 11-05 2.2; 11-20 2.2.1; 11-21 2.2.1-bugfix; 11-24 2.2.2 |
| 1.20.1 | 4 / 13 / 8 | 09-20 1.2.9; 10-11 1.2.10; 11-05 1.3; 11-20 1.3.1; 11-21 1.3.1-bugfix; 11-24 1.3.2 |

`[v]` (`git log -G mod_version -- gradle.properties` on each branch.) Release days line up: 09-20, 10-11, 11-05, 11-20/21, 11-24 on all three. The GitHub Releases page was last updated 2025-12-14 (1.2.2 for 1.20.1). `[v]` (`gh release list`.) Builds after that are not posted there. `[inf]` Distribution is somewhere else (the docs site names Modrinth and CurseForge; Modrinth was asked for in #278).

### How fixes move
- Each fix is applied by hand to each branch. The commit hashes differ but the subject lines match. Subject match counts since 2026-09-01 (non-merge commits): master and 1.21.1 share 19 subjects (1.21.1 has 22). master and 1.20.1 share 9 (1.20.1 has 25). `[v]` (subject comparison via `git log`.)
- Commit messages say it: "Same merge as 1.21.1 (dacbe48e), ported to 26.1.2", with a list of the 26.1.2 API differences handled. `[v]` [commit 15a31e4 message](https://github.com/IAFEnvoy/IceAndFire-CE/commit/15a31e4).
- Fix notes state scope: "Applies to the 1.20.1, 1.21.1 and 26.1.2 branches". Version-specific fixes carry a prefix such as `fix(1.21.1):`. `[v]` [issue-fixes doc](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/docs/issue-fixes-284-290-291-295.md), commit 81f4821.
- Test counts are recorded per branch: server tests 30 (1.20.1), 22 (1.21.1), 31 then 34 (26.1.2). `[doc]` same docs.
- Issues carry version labels (`1.20.1`, `1.21.1`, `26.1.2`) so one report can point at all three.

### Issue themes (last 60 issues, 2026-07-18 to 2026-11-29; 1 open, 59 closed)
1. Crashes in creature AI from missing null checks (hippocampus goals, Stymphalian flock, sea serpent bubbles) and client-side casts of server types (#246, #250, #251, #279, #292, #295).
2. 26.1 port faults: missing item textures, spawn eggs, armour render, Sodium clash, bestiary text, JEI forge recipes, post-effect path (#254, #255, #256, #259, #293).
3. Corpse looting regression three times (#284, #301, #303).
4. Dragon forge selection and aim (#290; coordinate precision).
5. Mount flight oddities (#291 hippogryph; amphithere and dragon stamina requests via the add-on merge).
6. Data corner cases: empty dragon variant (#282), egg colour (#285), dragon spawning on the Nether roof (#287), dread mobs in the End (#297).
7. Requests: old textures (#258), disable or nerf sea serpent (#261), more config (the flight rework), Modrinth (#278), Fabric 26.2 (#265).
8. Third-party attribute clashes (an RPG boss-attribute mod stacked on dragon-horn release, #289) and spell mods (#262).

`[doc]` (`gh issue list -R IAFEnvoy/IceAndFire-CE --state all --limit 60` on 2026-11-30.)

---

## Fit for Nublar (ranked)

Rules held: Beta has no flying dinosaurs. A Pteranodon flight pointer exists for Release 2. No design below depends on an animation clip or art that does not exist.

1. **Harvest or interact must work on every part of a multipart body, and the test must use the real click path.**
   - In-game effect: the player right-clicks any part of a carcass (head, tail, leg) and the harvest step happens once, not twice.
   - Mechanism: IaF broke this three times in one month because the test called the interaction method directly. The fix test uses the real crosshair, the use key and packets, over every part, for every action (72 cases). The client returns success at once on a valid click so the off hand cannot also fire.
   - Place in Nublar: F2.1 `CarcassEntity` with section parts (D06). Fits the existing "agents run scripted client GameTests" setup.
2. **Part entities resolve to their parent for targeting and for any tooltip or name display.**
   - In-game effect: looking at a tail shows the dinosaur, not "part".
   - Mechanism: IaF's multipart tooltip provider clears the part's own text and shows the parent's name, health and armour. IaF also dropped its own part entity and two packets for vanilla `PartEntity` (master, ef10e27); Nublar's plan already has NeoForge `PartEntity` plus a Fabric part class (backlog L3447). This note confirms the plan; it adds the "resolve to parent" rule only.
3. **Biome tags: add optional common-category entries, delegate sub-tags, and test that each tag is non-empty.**
   - In-game effect: modded biomes join fossil and spawn groups; a pack changes one tag, not six files.
   - Mechanism: entries marked not required for `#c:is_*` tags; split tags that only list a shared tag; a data test that every tag resolves to at least one biome (IaF shipped two empty tags with made-up names for months).
   - Place in Nublar: F1.1 biome groups (feature-specs L138 already says biome tags let modded biomes join). Check each `c` tag name against 26.2 before use.
4. **A guide book is a later item. Take the structure, not the code.**
   - In-game effect: a book with unlockable pages, text and small pictures.
   - Mechanism worth keeping: page list as data; page text in language files with an `en_us` fallback; a small directive format for picture, item and recipe; a parse cache that clears on resource reload; unlock by spending items, with a few random offers.
   - Not worth keeping: about 500 lines of hard-coded per-page drawing; pre-drawn creature pictures. Nublar's GUI rule (sprites, narration, any scale) applies.
   - Place: backlog L6778 and D34 keep the guide book out of Beta. No release is assigned yet.
5. **Regression harness behind a switch, excluded from release jars, with per-branch test counts in the fix notes.**
   - In-game effect: none directly; fewer repeated regressions.
   - Mechanism: IaF gates its tests with a Gradle property, strips them from the release build, and writes the scope ("applies to branches X, Y, Z") and the test count in each fix note.
   - Place: M0 test tooling, already near `tools/client-gametest`.
6. **Boat guard: a dinosaur small enough to be picked up by a vanilla boat should be kept out of it.**
   - In-game effect: a small dinosaur never ends up riding a boat on a park river.
   - Mechanism: a cheap server check each tick; leave the boat and break it, or just dismount. Whether a vanilla boat picks up a Nublar dinosaur is not checked; the vanilla 26.2 boat rule was not read `[inf]`. Nublar has no boats in Beta (art-list L2711, backlog L6287).
   - Place: F2.1 only if a test shows the fault. Otherwise none.
7. **Exhaustion with hysteresis.**
   - In-game effect: a tired animal stays tired until it has fully rested.
   - Mechanism: enter at zero, leave only at the maximum; regen only when still; extra drain for climbing and partial refund for descending.
   - Place: Nublar already has a similar rule (hunt starts above one third, ends at zero, rest to 75 percent; feature-specs L1553-L1596, F2.4). Nothing to add for Beta. For a Release 2 Pteranodon, the climb-and-fall drain model is a start value, after the clips exist. Do not design it before then.
8. **Flight control scheme (constant speed, pitch-steered, forced climb and glide angles).**
   - In-game effect: a flying mount that cannot hover or stall.
   - Place: Release 2 Pteranodon only. No place in Beta.
9. **Resource-pack finder for an optional built-in pack.**
   - In-game effect: a pack in the pack screen, off by default, above the mod's assets.
   - Place: none in Nublar's plan now. Pack-friendly ids already exist (backlog L85). Keep as a mechanism note.
10. **No place in Nublar's plan:** the siren post effect (no charm status in Nublar), the Uranus-style animation library (Nublar uses GeckoLib 5), the GeckoLib experiment (IaF kept its own models), ProjectE and Ars Nouveau compat, the entity-attachment pattern (Nublar uses `SpeciesData` and `DinoData`), the Jade, JEI and EMI category code (backlog lists JEI outside Beta).

---

## Not read / unknown

- Uranus source (only the repo's public facts).
- IaF `1.21.1` and `1.20.1` code beyond commit subjects and `gradle.properties` (the geckolib branch and the three-branch cadence were read from git history).
- The hippogryph base flight code, hippogryph wander goal (`HippogryphAIWanderGoal`) and the sea serpent, and the flight rework add-on's original code (only its merged form).
- Tests under `src/regression`; I read the docs that describe them, not the test code. I did not check whether the flight rework passes in game.
- Content of `BestiaryScreen.drawPerPage` (L231-L742) and the lectern screen drawing.
- ProjectE, Ars Nouveau and Curios compat bodies; JEI category drawing code.
- Chinese-language audit documents under `docs/` (`audit-26.1.2*`, `fixes-26.1.2*`): skimmed only a few lines.
- Issue comments and the GitHub release notes (the last release is from 2025).
- The vanilla 26.2 boat pickup rule (needed for fit item 6).
- Where builds are published today (the docs site was not re-fetched).
- Whether `[v]` line ranges that end at a method's last line include the closing brace; ranges were set from the file as read at 820ce75 and may be off by one or two lines at the ends.
