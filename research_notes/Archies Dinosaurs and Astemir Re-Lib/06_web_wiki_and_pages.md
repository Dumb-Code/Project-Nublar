# Archie's Dinosaurs and Astemir Re-Lib: wiki and page notes

Read on 2026-12-02. Wiki base: https://www.archieblocks.com/wiki/ (called W below).
"Stated" = the page says it. "Inferred" = my reading, marked (INF).
The wiki mostly covers Java 1.20.1 and Bedrock side by side. Where numbers differ, both are given as Java / Bedrock.

## 0. What could not be read

- CurseForge page: the fetch worked (summary only, no full feature list). No full changelog text there. Dependency tab not shown.
- Modrinth comments and gallery captions: not visible to the fetch tool. No player feedback was readable.
- No GitHub repo, docs site or developer post found for Astemir Re-Lib or AstemirLib. Modrinth API lists no source URL and no wiki URL for it. The only author trace: GitLab handle "astemir97" (no projects shown). Source: web search, https://skinmc.net/project/astemirlib
- Wiki pages with no content on some topics (stated by the pages): territory size/roaming, growth times, attack damage on most dinos, FAQ known issues.
- Search was standard mode only. No English reviews found.

## 1. Basic facts

| Fact | Value | Source |
|---|---|---|
| Authors | Eternal Creations + Archie Blocks team; Modrinth team lists Astemir as author | https://api.modrinth.com/v2/project/archies-dinosaurs ; https://www.curseforge.com/minecraft/mc-mods/archies-dinosaurs |
| Content | 7 dinos (6 tameable, 1 boss), 5 hatchable babies, Archie companion, 6 armor sets, 8 weapons/tools, Guidebook | https://www.archieblocks.com/wiki/faq/ |
| Java versions | 1.20.1 (Forge, Fabric), 1.21.1 (Fabric, NeoForge). Latest 1.0.8 (1.21.1) and 1.0.7 (1.20.1), 2026-11-20 | https://www.curseforge.com/minecraft/mc-mods/archies-dinosaurs |
| Bedrock | Paid add-on on Minecraft Marketplace (1.21.120) | https://www.archieblocks.com/wiki/bedrock-vs-java/ |
| Requires | AstemirLib (Java). Game will not start without it | https://www.archieblocks.com/wiki/ |
| Release timeline | Shown on YouTube 2024. Java free on Modrinth 2026-10-28 (published), approved 2026-11-09 | https://api.modrinth.com/v2/project/archies-dinosaurs ; https://cybersport.metaratings.ru/news/minecraft-prevratilsya-v-park-yurskogo-perioda-s-dinozavrami-670728/ |
| Downloads | Modrinth 22.9K, CurseForge 90.7K (at read time) | links above |
| Existing worlds | Works in existing worlds. Dinos spawn at once. Structures appear in unexplored chunks | https://www.archieblocks.com/wiki/faq/ |
| Multiplayer | Stated to work, incl. servers and Realms (Bedrock). Java Realms cannot run mods | https://www.archieblocks.com/wiki/faq/ |

Story (stated): dinos once ruled the Overworld. Ancestors of piglins and illagers hunted them almost to extinction. Survivors hid in caves, seas and dark places. An amber meteor fell and its energy wakes them. Craters mark the impact. Source: https://modrinth.com/mod/archies-dinosaurs

## 2. Core loop and progression (as the player meets it)

Stated parts:
1. Go to a dino biome. Archie calls out in chat. Find him, tell him to follow. (https://www.archieblocks.com/wiki/archie/)
2. Use the Guidebook (hold it, look at a dino, chapter opens). Craft: Book + Kelp + Cobblestone, or trade a Book to Archie. (https://www.archieblocks.com/wiki/)
3. Four stamps per dino: Spot, Defeat, Tame, Master. Boss has no Tame stamp. (https://www.archieblocks.com/wiki/)
4. Stamps unlock Archie trades (food, buying drops, eggs). Master stamp unlocks the dino's Totem. (https://www.archieblocks.com/wiki/archie/ ; https://www.archieblocks.com/wiki/world/totems/)
5. Tame by a dino-specific method, ride, harvest its drop, craft armor/weapons from the drop.
6. Breed tame adults (egg or direct baby), hatch eggs.
7. Place Totems at base for a 40-block buff. Fuel with the dino drop.
8. Sculksaur boss is "recommended as the final encounter". (https://www.archieblocks.com/wiki/)

Suggested start: Lushsaur (calm, Glow Berries + Saddle). Source: https://www.archieblocks.com/wiki/

Inferred (INF): the loop is "find, learn, tame, craft, buff base", with a collection book (stamps) as the progress meter. Each dino has a different tame puzzle.

## 3. Territory system

- The wiki and both mod pages do not use the word "territory" for a gameplay system. No territory size, roaming range or den ownership is described on any dino page (each page says so by omission; I checked all 7).
- What exists in the wiki that is close:
  - Wild flock radius: Chorusoatl, when one screams, every wild Chorusoatl within 32 blocks attacks. (https://www.archieblocks.com/wiki/dinos/chorusoatl/)
  - Hunt-by-sound ranges: Sculkraptor 16 blocks; Sculksaur 16 (Java) / 30 (Bedrock). (https://www.archieblocks.com/wiki/dinos/sculkraptor/ ; https://www.archieblocks.com/wiki/dinos/sculksaur/)
  - Sculkraptor nest: forms when 4 raptors (Java) or 2 (Bedrock) gather. (https://www.archieblocks.com/wiki/dinos/sculkraptor/)
  - Structures per dino (Java): Lushsaur den, Therimoss grove, Obsidiceratops site, Coralosaur nest. (https://www.archieblocks.com/wiki/bedrock-vs-java/)
  - Totem radius 40 blocks for the player's own base buff. (https://www.archieblocks.com/wiki/world/totems/)
- In the library, "territories" means custom biomes: "Custom biomes ('territories') with control over density, aquifers, and feature placement". It is a world-gen feature, not an animal-claim system. Source: https://modrinth.com/mod/astemir-re-lib
- INF: the name "territory" in Re-Lib is a biome tool. Archie's Dinos does not seem to expose it to players as a creature-territory mechanic. No evidence either way for how the mod uses it.

## 4. Creature table

All from https://www.archieblocks.com/wiki/dinos/<name>/ unless noted. Java / Bedrock numbers from https://www.archieblocks.com/wiki/bedrock-vs-java/.

| Creature | Biome / find | Temperament | Health | Tame | Food | Ride and abilities | Drops | Breeding / eggs |
|---|---|---|---|---|---|---|---|---|
| Lushsaur (lushsaur/) | Overworld Lush Caves; camouflaged, digs into ground. Java: found at a den structure | Skittish, flees if you walk up. Sneak to approach | 100 (Java min 100 / Bedrock 65) | Feed Glow Berries, do not attack. Java 20% per berry; Bedrock 4-5 berries | Glow Berries | Saddle. Attack tail swipe, interact block-breaking headbutt. Berries while riding = speed boost (60s Java, 30s Bedrock). Sneak+use = sleep. ~75% of arrows bounce off shell. Camouflage: 3 hits to break out (Java) | Lush Core (1 Java, 1-3 Bedrock) | 2 tame adults + Glow Berries = Lushsaur Egg |
| Therimoss (therimoss/) | Jungle only; huge, seen from far. Java: grove structure | Peaceful unless attacked | 65 | Build 20-block food pile (4x4 base + 2x2 top). Foods: melon, pumpkin, cake, bamboo block, flowering azalea leaves, mushroom block. Hand-feed while it eats, 14% per try. Java: it leaves when under 15 blocks left. Bedrock needs exact shape | Melon Slice, Apple, Bamboo, Sweet Berries, more | Saddle. Climbs walls, jumps very high. Attack: claw swipe (Java) / stunning beak strike (Bedrock). Interact: dirt throw (Java) / claw (Bedrock). Java: no fall damage under 50 blocks | Mossy Claw | Bamboo to 2 tame adults. Bedrock: egg. Java: not stated |
| Coralosaur (coralosaur/) | Warm Ocean, buried under sea floor; bubbles rise from sand. Nest structure | Sleeps; hitting it wakes it angry | 80 | Dig to head, feed Coral Stew. Java 5 stews; Bedrock 20% each | Coral Stew (Tube+Fire+Bubble Coral+Bowl) | Saddle. Bite; interact summons Guardians (Marine Command, 4-6). Water breathing near/on it. Carries chests; boats can be leashed | Coral Rib | Baby born at once, no egg. Java: Coral Stew. Bedrock: any coral |
| Obsidiceratops (obsidiceratops/) | Nether Crimson Forest. Java: site structure. Bedrock: caged at Piglin Cage Camp | Calm when glow is bright (full of lava); angry when lava low | 70 (Java tamed min 110) | Feed Magma Blocks. Java 10% each; Bedrock 15-25 blocks | Magma Block | Saddle. Headbutt; tail whip. Fire/lava immune. Carries lava (Bedrock up to 15 buckets). Java: turns wild after 90s empty | Obsidian Horn | Magma Blocks to 2 tame adults. Bedrock: egg |
| Sculkraptor (sculkraptor/) | Overworld Deep Dark, pack hunter; nest of 4 (Java) / 2 (Bedrock) | Blind, hunts by sound within 16 blocks. Pack scream knocks back (max every 6s). Spit poisons or marks you | 34 | Cannot tame wild. Take the egg from a nest (only 1 usable of 3 shown), hatch in the dark, baby is yours | n/a | Not rideable. Commands only while holding Raptor Talon (point + interact) | Raptor Talon (+ Sculk Toxin on Bedrock) | Cannot be bred (FAQ) |
| Chorusoatl (chorusoatl/) | The End outer islands, after Ender Dragon is beaten. Flocks | Flees if you walk up. Screams; all wild ones within 32 blocks come | 140 (Bedrock tamed 60-120) | Hold Chorus Fruit, wait for landing, feed. 50% Java / 100% Bedrock. Failure: attack | Chorus Fruit | Saddle, jump to take off. Only flyer. Bite; spit at range | Chorus Fossil | Chorus Fruit to 2 tame adults = egg. In End hatches 7-8 min; elsewhere needs dark, End Stone, 5+ chorus plants within 3 blocks, 10-12 min |
| Sculksaur (boss) (sculksaur/) | Deep Dark / Ancient City. Wake a Warden; within 2 min it arrives and eats it | Hunts by sound (16 Java / 30 Bedrock). Roars and charges at 15 blocks | 500 | Cannot tame, cannot ride | n/a | 6 wart shell on back: hits do 10% (Java) / 5% (Bedrock) until warts shot off. Each wart gives 1-2 Sculk Toxin. Sculk Tipped Arrows 5x. Bites, tail, explosion. Breaks blocks while charging. 5x damage to Wardens. Bedrock adds Darkness. Never despawns; new one after 15 min | Sculk Toxin (Bedrock also Sculk Bow, loot pile) | Cannot be bred |

Other mobs (Bedrock only; Java planned), https://www.archieblocks.com/wiki/world/mobs/ :
- Pillager Poacher: crossbow raider, hunts wild and tame dinos first, in Jungle, Lush Caves, Dripstone Caves. 24 health, 3-5 damage.
- Piglin Herder: guards Piglin Cage Camp with a caged Obsidiceratops and Amber. 28 health, 5 damage. Neutral until provoked.
- Source for "planned for Java": https://www.archieblocks.com/wiki/bedrock-vs-java/

## 5. Archie (companion and trader)

All from https://www.archieblocks.com/wiki/archie/ (stated).
- One Archie per world. Cannot die. 6 damage. Respawns 1 min (Java) / 2.5 min (Bedrock).
- Appears in Deep Dark, Lush Caves, Jungle, Warm Ocean, Crimson Forest, End. Calls out in chat; 32 blocks (Java) / 48 (Bedrock).
- Follows on command, comments on the biome, attacks what attacks you or what you attack. At zero health leaves the fight for 1 min.
- Trades: open by holding a drop, egg or Guidebook. 39 trades Java, 60 Bedrock. Prices differ per Archie. Some trades locked behind stamps.
- Java trades: guidebook, compass/map/spyglass, sell and buy drops, taming food (locked until you spot the dino), eggs (32 emeralds, unlocked on tame), Sculk Tipped Arrow. No repairs.
- Bedrock trades add armor repair (7-9 emeralds) and cheaper eggs (7-9 emeralds).
- INF: Archie is the progress gate and tutor. Stamps drive what he sells.

## 6. Items, armor, totems, structures

Items (https://www.archieblocks.com/wiki/items/):

| Item | Stated facts |
|---|---|
| Chorus Scythe | damage 11, 2048 uses, 20s ability cooldown; 2 Chorus Fossil + 2 Gold |
| Lush Mace | damage 10, 2048 uses, 30s cooldown; Lush Core |
| Theri Claws | Copper 4 / Gold 3 / Iron 5 / Diamond 6 / Netherite 7 damage; Mossy Claw x2 + Coral Rib x2 + ingot + Leather |
| Rib Bow / Sculk Bow | extra bow power 1 / 2; 2048 uses |
| Sculk Tipped Arrow | Blindness, Nausea, Poison; yields 4 |
| Raptor Talon | command item, 30s ability cooldown |
| Scorching Horn | 5s cooldown; calls tamed dinos (FAQ); Java 500 uses |
| Coral Stew | restores 2 hunger, Water Breathing 60s |

Armor (https://www.archieblocks.com/wiki/armor/): six sets, 24 drop items each, one special ability each:

| Set | Armor pts | Set bonus | Special (cooldown) |
|---|---|---|---|
| Lushsaur | 18 | Resistance I | Camouflage (none) |
| Chorusoatl | 13 | Slow Falling | Teleport (15s) |
| Sculksaur | 15 | Poison I on hit | Sculk Roar (30s) |
| Obsidiceratops | 13 | Fire Resistance + Walk on Lava | Lava Dive (none) |
| Coralosaur | 10 | Water Breathing, Water Haste (+Conduit on Bedrock) | Marine Command (15s) |
| Therimoss | 11 | Food Consumption Reduction | Swift (10s) |

Totems (https://www.archieblocks.com/wiki/world/totems/): Master stamp needed to place. 40-block buff while fueled with the dino drop.
Lush=Haste, Burning=Fire Resistance, Tropic=Saturation, Soaring=No Fall Damage, Tidal=Water Breathing, Echo=Strength, Fearful=Resistance. Burn time not stated.

Amber (https://www.archieblocks.com/wiki/world/amber/): ore gives 2-3 Amber. Builds Raw/Polished/Carved Amber, Bricks, Cracked Bricks, Lamp, slabs, stairs. Java totems use an Amber ring around the fuel.

Structures (https://www.archieblocks.com/wiki/world/structures/ and bedrock-vs-java):
- Meteor craters (Amber). Java: small and large; large about 36 chunks apart. Bedrock ~5% of new chunks.
- Fossil digs: half-buried ribcages in Desert and Badlands. Chorus Fossils inside.
- Piglin Cage Camp: Crimson Forest, Bedrock only so far.
- Java small dino structures: Lushsaur den (underground), Therimoss grove (surface), Obsidiceratops site (Nether), Coralosaur nest.

Combat design (INF from the pages): tame-and-ride combat. Ride abilities use the normal Attack and Interact buttons. Boss uses a "break the armor first" puzzle. Sound and stealth matter (Sculkraptor, Sculksaur). Armor sets double as abilities with cooldowns.

## 7. Stated design goals, taste, look and feel

- Pitch words (stated): "tameable, rideable dinosaurs that you can fight alongside"; dinos "fused with Minecraft biomes". Source: https://api.modrinth.com/v2/project/archies-dinosaurs
- Each dino fits one vanilla biome or boss (Lush Caves, Jungle, Warm Ocean, Nether, Deep Dark, End). The dinos use vanilla materials as their theme (moss, coral, obsidian, sculk, chorus). Source: https://www.archieblocks.com/wiki/ . INF: it is "vanilla-themed", not realistic.
- Each dino has its own tame puzzle, not one shared method. Source: dino pages. INF: this is their main identity lever.
- Press coverage: "Coralosaur works as a barge and submarine, Obsidiceratops carries loot". Source: https://cybersport.metaratings.ru/news/minecraft-prevratilsya-v-park-yurskogo-perioda-s-dinozavrami-670728/
- Bedrock keeps "extra story and presentation polish" (intro cutscene). Source: https://www.archieblocks.com/wiki/bedrock-vs-java/
- No page states a design statement on animations, sounds or "vanilla+". The library page emphasises animation, particles, post-processing, fog, camera shake (see 8). INF: the team invests in presentation (VFX and cinematics) more than in survival systems.

## 8. What Astemir Re-Lib says it does

Source: https://modrinth.com/mod/astemir-re-lib and https://api.modrinth.com/v2/project/astemir-re-lib (stated unless INF).

| System | What the page says |
|---|---|
| Model/anim formats | Own binary formats `.astemirmodel` and `.astemiranim` (supports virtual animators) |
| Animation graph | State-machine animation pipeline for entities, block entities and items |
| Attachables | Bedrock-style: animated items, armor, accessories on mobs |
| Actions | Sync entity, block entity or player animations with activities |
| Particles | Bedrock-style emitters attached to bones or locators. Default "Instanced Mode". Enable "Compatibility Mode" with Iris or OptiFine |
| Virtual animators | Animate vanilla players or other (modded) entities |
| Territories | Custom biomes: control of density, aquifers, feature placement |
| Rendering | Custom post-processing passes, screen effects, post-entity rendering, custom lighting, dynamic fog, camera shake |
| Compat | Post-processing tested with Iris and OptiFine; may vary by GPU and shaderpack; effects can be turned off in config |
| Loaders / versions | Fabric, Forge, NeoForge; 1.20.1 and 1.21.1 |
| Cadence | Published 2026-10-26, approved 2026-11-09, last update 2026-11-21 (about 10 versions in 10 days). ~20.2K downloads, MIT license shown |
| Source / docs | None listed on the page. Description calls it the author's own library for upcoming mods |

INF: the Bedrock-style approach (graph, attachables, molang-like particles) matches the fact that the same team ships a Bedrock add-on with the same dinos. Shared content pipeline between Java and Bedrock is likely.

## 9. Known issues, performance, feedback

- Re-Lib changelogs (stated), https://api.modrinth.com/v2/project/astemir-re-lib/version :
  - 1.2.984: "Postprocessing might be more stable"; fixed compat issues with other mods.
  - 1.2.985/986: fixed depth buffer entity x-ray effect.
  - 1.2.987: fixed invalid entity rotation when shaking.
  - 1.2.988: fixed Iris incompatibility.
- Archie's Dinos changelogs (stated), https://api.modrinth.com/v2/project/archies-dinosaurs/version :
  - 1.0.4: fixed various crashes.
  - 1.0.5/1.0.6: fix dino swimming; rendering fixes.
  - 1.0.7/1.0.8: compat with Punchy and Alex's Caves; many Coralosaur fixes; Archie fixes.
- INF: early issues were crashes, shader/post-processing clashes (Iris), swimming and Coralosaur behaviour. Releases are very frequent and called "SNAPSHOT" for the library.
- Player feedback or praise: not readable (no comments visible). Nothing to report.
- Java vs Bedrock gaps (stated): Java lacks poachers, herders, cage camp, cutscene, Sculksaur loot pile. Source: https://www.archieblocks.com/wiki/bedrock-vs-java/

## 10. Ideas worth noting for Project Nublar (INF, labelled)

- Stamp system (spot, defeat, tame, master) as a clear progress ladder with a field guide that opens on the looked-at animal.
- A trader NPC whose offers unlock by progress.
- One distinct tame method per species.
- Boss with a "strip the armor first" mechanic.
- Dino drops feeding armor, weapons and base buffs.
