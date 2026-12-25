# Fifteen guns share one cheap bullet system

**The guns can feel like a game of their own without hurting the frame rate, because most of "gun feel" costs almost nothing to draw.** Sound, view kick, clear recoil and hit markers carry the feel. The costly parts are bullets made as entities, loose particles, smoke and real light, and we can avoid or cap them. So build one data-driven gun system: the server works out every hit, fast bullets are never entities, and each client draws tracers from one small message. Give each gun two damage numbers, one against players and one against dinosaurs, so that a match never changes the park. Ship all three kinds (tranquilizer, stun and capture, lethal), starting with five models that together prove every system. Two warnings: the 100 fps floor has almost no spare room today in the worst view that we measured, and every gun still needs an exported model, clips and sounds, so art sets the pace.

**How to read this**

- **[number]**: a source that a researcher opened and read. **[number~]**: known only from a search summary, so check it before you quote it. **[R number]**: a file in our repo.
- **PROPOSED**: our own start values, to tune in playtests. No source backs them.
- 1 block = 1 m. 1 tick = 0.05 s. A player has 20 health.

---

## 1. Visual effects: two bright quads carry the shot

**Sources**

- One effects tool shows a flash for 0.05 s by default [[1~](https://mataii.github.io/Range-Node-Core-Docs/player/legacy-weapon-fx/)]. A one-mesh flash is a single draw call [[2~](https://github.com/Neferchipss/anomaly/pull/132)].
- Two big Minecraft gun mods draw glow and tracers with a vanilla render type, not a custom shader [[3](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/entity/EntityBulletRenderer.java)] [[4](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/projectile/ProjectileEntityRenderer.kt)].
- Fancy see-through scopes forced TACZ, the most downloaded gun mod found, to add special code for shader packs [[5](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/compat/oculus/OculusCompat.java)]. One player reported a drop from about 60 to 35 fps while aiming [[6](https://github.com/MCModderAnchor/TACZ/issues/801)].
- More than about 3 flashes a second over 20 % of the screen fails the Xbox photosensitivity check [[7](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118)].

**PROPOSED**

- Flash: 1 or 2 full-bright quads for up to 0.05 s. No real light, except from the flare.
- Tracer: a stretched quad on the same line that the server used. Every 3rd to 5th round for automatics.
- Scope: a plain full-screen overlay. Sliders for flash and shake go down to 0.

**In normal Minecraft:** you shoot a zombie at night and see a short orange blink, a thin streak and stone chips. The cave does not light up.

**In the park:** a dart has no flash, and its coloured tail stays on the animal. The taser shows a blue arc for as long as the stun lasts. A flare glows red across the paddock.

---

## 2. Balancing: one job for each gun, two damage numbers

**Sources**

- Destiny 2 balances PvE apart from PvP, so a change to one does not touch the other [[8](https://www.windowscentral.com/destiny-2s-separation-pve-and-pvp-balancing-good-thing)].
- Apex separates classes with many levers: damage, fire rate, magazine, reload and walking speed while aiming [[9](https://apexlegends.wiki.gg/wiki/AR)].
- Vanilla armour punishes many small hits [[10](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. TACZ lets 25 % of its AK damage ignore armour [[11](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)].
- Helldivers 2 compares penetration with armour: above does 100 %, equal 65 %, below 0 [[12](https://helldivers.wiki.gg/wiki/Damage)].

**PROPOSED**

- Each gun is one data file: player damage, dinosaur damage, penetration class 1 to 4, fire rate, magazine, reload, spread, recoil. Servers can change all of it.
- 25 % of bullet damage ignores armour.
- Dinosaurs get a hide class. Penetration above it does 100 %, equal 65 %, below 20 %. Not zero, because zero looks like a bug.
- No rarity tiers.

**In normal Minecraft:** a rifle beats a bow but eats crafted ammo. Full diamond still matters: its wearer lasts about 2.5 times as long.

**In the park:** the right tool wins. A rifle stops a raptor and only angers a T. rex.

---

## 3. Handling: weight is time

**Sources**

- Time to aim: Apex R-301 0.27 s [[13](https://apexlegends.wiki.gg/wiki/R-301_Carbine)], TACZ AK 0.22 s [[11](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)].
- Walking speed while aiming in Apex: pistol 100 %, rifle 50 %, sniper 35 % [[9](https://apexlegends.wiki.gg/wiki/AR)].
- TACZ spread for the AK: moving 5, standing 4.5, sneaking 2.5, aiming 0.15 [[11](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)].
- The Modern Warfare 4 lead wants recoil that is "more understandable and more clear" [[14](https://www.techradar.com/gaming/consoles-pc/modern-warfare-4-developer-breaks-down-the-most-advanced-weapon-simulation-in-call-of-duty-history-we-want-them-to-feel-like-real-weapons-but-they-shouldnt-feel-frustrating)]. Titanfall mods change handling, not damage [[15~](https://titanfall.fandom.com/wiki/R-201_Assault_Rifle)].

**PROPOSED**

| Class | Aim | Draw | Speed while aiming |
| --- | --- | --- | --- |
| Dart, net, taser, flare | 0.25 s | 0.4 s | 70 % |
| Shotguns, SG 552, Marlin | 0.20 to 0.25 s | 0.4 s | 60 % |
| M16A2, Paratus | 0.30 to 0.35 s | 0.5 s | 50 % |
| Big Boar, AT4 | 0.6 s | 1.0 s | 30 % |
| M134 | 0.8 s spin-up | 1.2 s | 25 % |

- Recoil is a fixed shape with a small random part, so players can learn it. No attachments in the first version.

**In normal Minecraft:** the short SG 552 suits caves. The Big Boar suits a hilltop.

**In the park:** the dart rifle comes up fast. Heavy guns make you plan, or shoot from a Jeep seat, where riders may already use items (D1157) [R1].

---

## 4. Look and feel: sound first, then the kick, then the picture

**Sources**

- A Bungie weapon designer: "I can make a weapon overpowered just by tweaking the sound." Players called a gun useless, then too strong, after its sound and shot effects changed [[16](https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/)].
- *John Wick 3* used about 10 sounds for each gun, and the hit sounds clearly different from the shot [[17](https://www.asoundeffect.com/john-wick-chapter-3-sound/)]. *Heat* kept the echo off the buildings [[18](https://filmdaft.com/heat-shootout-scene/)].
- TACZ builds its feel from recoil curves, short timings and a sound for each reload step [[11](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)], with separate first-person and third-person shots [[19](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/tacz_sounds)].
- Film moments that players know: the SPAS-12 [[20~](https://www.imfdb.org/wiki/Jurassic_Park_%281993%29)], Owen's Marlin [[21~](https://www.imfdb.org/wiki/Chris_Pratt)], and flares that lead the T. rex [[22~](https://jurassicpark.fandom.com/wiki/Flares)].

**PROPOSED**

- Sound, flash and kick start on the key press. The hit marker waits for the server.
- The kick peaks in 0.03 to 0.06 s and settles in 0.1 to 0.5 s, longer for heavy guns.
- One pre-mixed sound for each shot, near and far version. You can name each gun with your eyes closed: dart "pft", SPAS boom and pump, M16 three-crack burst, Marlin lever clack, M134 whine then drone.

**Limits today:** code can move a gun for kick and sway, but agents make no clips or models. The artist makes every fire, reload and tranquilised clip. The 14 guns of F4.7 all need export, three of them have no file in the asset repo yet, and all shot, reload and taser sounds are missing [R2].

**In normal Minecraft:** a shot in a valley cracks and rolls away. Friends far off can tell which gun it was.

**In the park:** a dart is quiet work. A rifle shot is an alarm.

---

## 5. Bullet projectiles: only four things deserve to be entities

**Sources**

- MrCrayfish's Gun Mod keeps bullets on the server, never sends them to clients as entities, and sends one trail message for all pellets. Its code says that this is done "to drastically improve the performance" [[23](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java)].
- TACZ sends each bullet to clients as an entity [[24](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)]. Add-ons replace that with instant rays [[25](https://modrinth.com/mod/tacz-raycast)] or with bullets outside the entity system [[26](https://www.curseforge.com/minecraft/mc-mods/tacz-server-optimization)].
- Fortnite mixes both: some rifles hit instantly inside 100 m and fire real bullets beyond [[27~](https://www.videogamer.com/?p=1117758)].

**PROPOSED**

| Model | Guns | Why |
| --- | --- | --- |
| **Instant ray** | SPAS-12, UTS-15, taser, M134; rifles inside 40 blocks | One check, instant feel |
| **Virtual bullet** (a server list, no entity) | Rifles beyond 40 blocks, Big Boar, Lindstradt | Travel and drop at low cost |
| **Real entity** | Dart, net, flare, rocket | Slow, visible, few at a time |
| **Contact** | Electric rod | Melee reach |

- Check the whole line that a bullet crosses in a tick. At 300 m/s that is 15 blocks. Bullets never load chunks.

**In normal Minecraft:** rifles hit at once in a cave. Across a valley you lead the target a little.

**In the park:** you watch the dart, net and flare fly. F4.5 already plans the dart as a server projectile that passes bars and stops at solid sides [R3].

---

## 6. Physics: a little drop, and no broken walls by default

**Sources**

- Battlefield 6 bullets slow down and drop clearly past 150 m [[28](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)]. In Siege, bullets pass soft walls but not metal or concrete [[29~](https://rainbowsix.fandom.com/wiki/Bullet_Penetration)].
- An AT4 arms at about 10 m [[30](https://www.globalsecurity.org/military/library/policy/army/fm/23-25/FM232_4.htm)] and has a large backblast [[31](https://en.wikipedia.org/wiki/AT4)].
- Superb Warfare breaks blocks by default and has to warn its users [[32](https://modrinth.com/mod/superb-warfare)]. TACZ has a server switch for it [[33](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java)].

**PROPOSED**

- From 40 to 60 blocks, damage falls to 60 % and drop begins.
- Bullets pass leaves and glass panes only. A block tag holds the list.
- Automatics push nothing. Shotguns and the Big Boar shove players and small dinosaurs.
- AT4: danger cone 3 blocks behind you, no blast inside 10 blocks, no block damage.
- A heavy hit freezes the gun and the target's pose for a moment on screen, never the game.

**In normal Minecraft:** your base is safe. A rocket kills mobs and leaves no crater unless the server allows it.

**In the park:** gunfire does not break fences or cages, so one escape does not cause a second. Vehicles take no gun damage, because vehicle damage is not planned (D206) [R4].

---

## 7. DPS: time to kill matters more than damage per second

**Sources**

| Game | Time to kill one player |
| --- | --- |
| Modern Warfare 4 | 0.14 to 0.32 s, assault rifles, 0 to 10 m [[34](https://codmunity.gg/ttk/mw4)] |
| Battlefield 6 | 0.2 to 0.3 s target, close range [[28](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)] |
| Destiny 2 (2023) | about 0.8 to 0.9 s [[35~](https://www.blueberries.gg/weapons/destiny-2-ttk/)] |
| Apex R-301 | about 1.1 s against 100 health + 100 shield, worked out from [[9](https://apexlegends.wiki.gg/wiki/AR)] |
| Halo Infinite battle rifle | 1.55 s with a headshot finish, 2.4 s body only [[36](https://www.halopedia.org/BR75_battle_rifle)] |

- After a hit, vanilla ignores equal or smaller hits for 10 ticks [[10](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)], so a rifle would land only 2 hits a second. Every gun mod whose code we read clears that timer, for example [[24](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)]. A damage type tagged `bypasses_cooldown` does it more cleanly.

**PROPOSED start sheet.** Worked out with the 26.2 armour formula [[10](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)], 25 % armour ignored, body hits, no misses, no reload time. Dinosaur health and defence come from our species files [R5].

| Gun | Player damage | Kills a bare player | Kills full diamond | Dinosaur damage (class) | Raptor (35 HP) | T. rex (155 HP) |
| --- | --- | --- | --- | --- | --- | --- |
| M16A2 | 4 | 5 hits, 0.5 s | 12 hits, 1.4 s | 5 (2) | 8 hits | 288 hits |
| SG 552 | 3 | 7 hits, 0.6 s | 16 hits, 1.5 s | 4 (2) | 10 hits | 362 hits |
| Paratus | 7 | 3 hits, 0.6 s | 7 hits, 1.8 s | 10 (3) | 4 hits | 37 hits |
| Marlin | 9 | 3 hits, 1.2 s | 5 hits, 2.4 s | 18 (3) | 3 hits | 18 hits |
| Big Boar | 22 | 1 hit | 2 hits, 4 s | 40 (4) | 1 hit | 5 hits |
| SPAS-12, all pellets | 16 | 2 shots, 0.7 s | 3 shots, 1.4 s | 24 (2) | 2 shots | 53 shots |
| UTS-15, slug | 12 | 2 hits, 0.8 s | 4 hits, 2.4 s | 20 (3) | 2 hits | 16 hits |
| M134, 2 rounds a tick | 2 a tick | 0.45 s after spin-up | 1.2 s | 3 a tick (2) | 0.6 s | 24 s |

- Hide class: raptor and Dilophosaurus 1, Gallimimus 2, Triceratops and T. rex 3, Brachiosaurus 4.
- Headshots ×1.5, as F2.6 plans for dinosaurs [R6]. Not for pellets, or a SPAS kills with one shot. The AT4 is not in the sheet: tune it so that two rockets kill a T. rex.

**In normal Minecraft:** a zombie has a player's 20 health, so it falls in about as many hits. Two raptors use 20 of the 30 rounds in an SG 552.

**In the park:** a T. rex takes about 12 SG 552 magazines. The Marlin, Big Boar and AT4 are the lethal answer. Darts are the better one.

---

## 8. PvP: slow the fight a little, and trust only the server

**Sources**

- In a 42-player *CS:GO* study, 100 ms of network delay cut rifle accuracy by 15 %, and shotgun accuracy by about a third of that [[37](https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf)].
- TACZ and Superb Warfare rewind player hitboxes by the shooter's ping, but not animals [[38](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java)] [[39](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/tools/HitboxHelper.kt)].
- *Primal Carnage* (humans against dinosaurs) gives each class one job: trap, dart, heavy, scout. Players still call it unbalanced [[40~](https://primalcarnage.fandom.com/wiki/Trapper)], so copy the roles, not the numbers.
- PUBGMC [[41](https://github.com/Toma1O6/PUBGMC)] and BlockFront [[42](https://modrinth.com/mod/blockfront)] build match modes into the mod itself.

**PROPOSED**

- Three presets for automatics on a bare player: **Standard** 0.5 to 0.8 s; **Fast** (double damage) 0.2 to 0.3 s; **Arena** (half damage) 1.2 to 1.3 s. A 0.3 s kill is only 6 ticks, so Fast needs low ping.
- The client sends "trigger pressed" and its aim, never "I hit". The server rewinds by at most 0.25 s. This stops fake hits, not aimbots.

**What makes the guns a game of their own (PROPOSED)**

| Needed in F4.7 | Decide later, out of scope now |
| --- | --- |
| Server-editable stats and the three presets | Matchmaking, ranks, kill cameras |
| Separate player and dinosaur damage | Attachments and skins |
| Switches: lethal guns, PvP, block damage, endless ammo | Battle royale map tools |
| Saved loadouts that a command hands out | A match block with its own screens |
| Hit and kill events for commands, data packs and other mods | Armed guards and other shooting NPCs; taming by stun, which the plan puts after the Beta [R7] |
| Vanilla teams, scoreboard and spectator mode (check them in the 26.2 code first) | Recipes, prices, gun economy |

**In normal Minecraft:** an owner builds an arena, picks a preset, hands out loadouts and counts kills on the scoreboard.

**In the park:** the same rules run a night dart hunt, a flare run past a T. rex, or a timed "dart, cage, tow" race. A quiet park server switches PvP and lethal guns off.

---

## 9. PvE: dinosaurs should react, not just lose health

**Sources**

- ARK's knock-out meter fills with each dart and drains over time, at a different rate for each species [[43](https://ark.wiki.gg/wiki/Torpidity)].
- Jurassic Reborn puts any dinosaur to sleep for about 103 s with one dart, whatever its size [[44](https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/entity/DinosaurEntity.java)]. No Minecraft mod we read scales the dose.
- Real darted animals droop, sway, then go down, and may run far first [[45](https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf)].
- *Primal Carnage* nets hold small predators and only hinder big ones [[40~](https://primalcarnage.fandom.com/wiki/Trapper)]. ARK makes a target immune to a repeat stun for 6 minutes [[46](https://ark.wiki.gg/wiki/Rex)].
- GTA 6 reviews say that enemies who soak up 7 or 8 shots weaken the gunplay [[47~](https://yomimono.id/grand-theft-auto-vi-review-finds-vice-city-denser-than-its-gunplay)].

**PROPOSED**

- **Sleep meter** (input for F4.5, where the thresholds are still open). One dart gives 100 points. A raptor needs 100, and the need grows with the square root of adult mass:

| | Raptor | Dilophosaurus | Gallimimus | T. rex | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| Adult mass, kg [R5] | 425 | 400 | 600 | 3,820 | 6,940 | 56,400 |
| Darts to sleep | 1 | 1 | 2 | 3 | 5 | 12 |

- Half full: slow and swaying. At 80 %: cannot charge. Full: down in 1 to 2 s. The meter drains from 6 s after the last dart. Until 80 % the animal is angry or panicked.
- **Net:** holds a raptor or Dilophosaurus for 8 to 12 s, slows a Gallimimus, does nothing to larger animals. **Taser and rod:** 1 to 3 s stun on small ones, a flinch on medium, only anger on large. Repeats weaken, then 30 s of immunity.
- **Noise:** one event for each burst. Darts 32 blocks, rifles and shotguns 64, AT4 96. The planned T. rex roar reaches 64 [R8].
- **A burst counts as one hit** for fear, flinch and wounds. The plan adds at least 20 of 100 fear for each hit [R9] and keeps 8 wounds [R10], so a rifle would fill both in under a second.

**In normal Minecraft:** guns clear caves and raids, but the noise draws mobs. A raptor pack is a real fight, and a T. rex is a boss for a team.

**In the park:** a raptor escapes. A net or taser holds it, one dart puts it to sleep, then cage, flatbed, tow, release. For a T. rex, a flare pulls it off the visitors while two keepers land three darts. Lethal is the last resort: you lose the animal, and the herd that saw it fears you.

---

## 10. Particle FX: a fixed budget, spent on the hit

**Sources**

- Vanilla stops at 16,384 particles in a group [[10](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. That is a guard, not a target.
- Our plan follows the vanilla Particles setting and drops effects beyond 32 blocks [R11]. It also allows up to 1,000 footstep puffs, which share the screen [R12].
- A TACZ add-on for big fights lowers tracer quality by distance and manages shells and bullet holes [[48](https://www.curseforge.com/minecraft/mc-mods/tacz-performance-polish)].

**PROPOSED: the most on one player's screen, all shooters together**

| Effect | Cap | Under load |
| --- | --- | --- |
| Chips, dust, smoke | 400; 200 on Decreased; hit chips only on Minimal | Smoke goes first |
| Chips for one hit | 4 to 8; heavy guns 12 to 20 | Fewer |
| Shells | 48, within 16 blocks | Second to go |
| Bullet holes | 64, fade in 5 to 10 s | Oldest goes |
| Tracers (drawn shapes, so they may show past 32 blocks) | 128 | Your own stay |

**In normal Minecraft:** stone gives grey chips, wood gives splinters, sand gives dust.

**In the park:** dinosaurs show the planned wound marks, not a spray for each bullet. A thick hide sparks and clanks, so you know that the round did little.

---

## 11. Reload: honest reloads, with one skill option

**Sources**

- With rounds left / when empty: Apex R-301 2.4 / 3.2 s, Spitfire LMG 3.4 / 4.2 s [[9](https://apexlegends.wiki.gg/wiki/AR)]; TACZ AK 2.0 / 2.6 s [[11](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)]. PUBG M249: about 6 s [[49](https://pubg.com/news/10874)].
- *Gears of War: E-Day* rewards a well-timed second press. An update cut its shotgun's damage bonus from 15 % to 10 % [[50](https://www.techtimes.com/articles/332478/20261211/gears-war-e-day-december-10-update-nerfs-prototype-lancer-rifle-gnasher-shotgun-gains-range.htm)].
- *Battlefront II* uses heat and a timed cool-down, not magazines [[51~](https://twinfinite.net/guides/star-wars-battlefront-2-active-reload-how/)]. *Doom* (2016) has no reload [[52](https://bethesda.net/en-EU/news/inside-doom's-brutally-fast-single-player-campaign)].
- Some players want jams and wear: one TACZ add-on for that has 161,000 downloads [[53](https://modrinth.com/mod/tacz-durability)].

**PROPOSED**

- Magazine guns swap a magazine. Tube guns load shell by shell, and a shot stops the reload. The taser takes a cartridge of 4 charges. The rod recharges by itself. The M134 has a belt and also overheats.
- The server runs the timer and moves ammo only at the end. A slot change, drop or death cancels it, so nothing is duplicated.
- A timed press can make the reload faster, as a match option, with no damage bonus. No jams or wear.
- Until the artist's clip exists, code dips the model.

**In normal Minecraft:** a reload costs 2 to 5 s, so you back off or switch slot.

**In the park:** one dart, then 4 s while the animal decides about you. That is the reason to bring a friend.

---

## 12. Ammo count: loaded on the gun, spare in the bag

**Sources**

- TACZ stores loaded rounds on the gun item and can use a virtual reserve [[54](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java)]. The Jurassic Reborn dart gun holds up to 12 darts [[55](https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/item/DartGun.java)].
- *Doom Eternal* shares ammo between guns [[56~](https://www.doomwiki.org/wiki/Weapon)]. GTA 6 lets you carry two sidearms and two long guns [[57~](https://gg6wiki.com/guides/basics/weapons/)].
- Our plan already puts ammo in a data component that only the server writes [R13]. Dart, taser cartridge and shotgun shell sprites are ready [R2].

**PROPOSED**

- Seven ammo items: dart, taser cartridge, shotgun shell, rifle round (M16A2, SG 552, Paratus, M134), heavy round (Marlin, Big Boar), flare, net. The UTS-15 slug is a later extra. The AT4 is its own ammo.
- Save the count once a tick, not once a round, and never trust a count above the magazine size.
- Matches use endless spare ammo, but you still reload.

**In normal Minecraft:** a stack of rounds replaces your arrows.

**In the park:** the dart count is your plan. Go to a T. rex with fewer than three and you come home without it.

---

## 13. HUDs: small, above the hotbar, useful for the job

**Sources**

- TACZ has an ammo counter, heat bar, hit marker, kill counter and choice of crosshair, and each can be switched off [[58](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/client/gui/overlay)].
- Battlefront draws heat in an arc under the crosshair [[59~](https://help.ea.com/in/help/star-wars/star-wars-battlefront/learn-how-to-play-star-wars-battlefront1)]. Gears moved its reload bar to the centre [[60~](https://www.trueachievements.com/news/gears-of-war-e-day-active-reload)]. Halo marks headshots differently [[61](https://www.halopedia.org/Head_shot)].
- Xbox guidance: let players turn off shake and sway [[62](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117)].

**PROPOSED**

- Loaded / spare count above the hotbar, on the `VehicleHud` layer pattern [R14].
- Crosshair by class: dot, ring for shotguns, four ticks for automatics. Ticks open only when real spread grows.
- Hit marker for 0.1 s, with its own shape and sound for head and kill. Never colour alone.
- Damage numbers: off, optional in PvE.
- Dart gun: a ring with the sleep meter, darts still needed, and a wake timer.

**In normal Minecraft:** no gun in hand, no new HUD.

**In the park:** the keeper reads "2 of 3 darts", then "wakes in 40 s", and the driver knows how fast to bring the cage.

---

## What the gun models already contain

Read from the twelve model files in the asset repo (`Dumb-Code/ProjectNublar-Assets`, `assets/weapons`) on 2026-12-25. The research above was written before anyone opened them.

| Gun | Parts in the file |
| --- | --- |
| M134 minigun | Separate barrels group, hand grip, shield, mounted rod, holo sight, laser sight |
| DAN-Inject JM | Three barrels (single short, single long, double), short scope, long scope |
| SPAS-12 | Foldable and non-foldable stock, holo sight, vertical grip, laser sight, extended magazine |
| M16A2 | ACOG, silencer, side laser, iron sight, grenade launcher |
| DRD Paratus | Tan and black skins, iron sights, holo sight, vertical grip, laser sight, silencer, bipods, long scope |
| UTS-15 | Holo sight, ACOG, side laser, flashlight, extended barrel |
| ACU taser rifle | Holo sight, vertical grip, laser sight, cartridge, needles |
| AT4 | Iron sights, night-vision scope, laser sight, rocket with tail fins |
| Marlin 1895SBL | Holo sight, long scope, ammo holder |
| Grizzly Big Boar | Long scope, canisters |
| Lindstradt (old folder only) | Holo sight |
| Electric rod | One piece |

- **Attachments are in the art.** Ten of twelve guns carry sights, grips, lasers, silencers, bipods, extended magazines or barrels. The M16A2 has a grenade launcher. The gun system must show and hide these parts for each gun item. What each part does to the stats is not written anywhere we could read.
- **The M134 has two versions:** hand carried (hand grip) and mounted (mounted rod with shield). Both ship (lead, 2026-12-25).
- **No clips.** None of the twelve files has an animation.
- **Few moving parts.** Only the M134 barrels are a separate group. No file has a separate bolt, pump, lever or magazine group, so fire and reload clips need those parts split by the artist first.
- **Not in the asset repo:** the CODA net gun, the SIG SG 552 and the 25mm flare gun.
- **Not read:** the Guns List and the original design document. They are in neither repo.

---

## The roster: fifteen guns, fifteen jobs

"Real" values are sourced. **All game values are PROPOSED.** No reload time was sourced for any of these guns. Rates use whole ticks, so 600 rpm is one shot every 2 ticks. The DAN-Inject is already decided for F4.5 (D852) [R3]. No gun code exists yet.

| Gun | Role | Bullet model | Magazine | Fire rate: real → game | Reload | What sets it apart |
| --- | --- | --- | --- | --- | --- | --- |
| **DAN-Inject JM** (F4.5, D852) | Keeper's sleep tool | Entity dart with drop | 1 | Real range 1 to 40 m [[63](https://www.test.alcyon.acsone.eu/en/p/daninject-injection-rifle-model-jm-standard-r-10012092)] → 1 shot | 4 s | Dose by mass; quiet. Model has three barrels and two scopes |
| **Lindstradt air rifle** (fictional) | Expedition sleep rifle | Virtual, 50 blocks | 1 | Bolt action [[64~](https://jurassicpark.fandom.com/wiki/Lindstradt_Air_Gun)] → 1 shot | 3 s | Double dose, longer range, rarer |
| **CODA net gun** | Holds small animals | Entity net, 8 to 12 blocks | 1 | Similar real net guns: 3 to 10 m [[65](https://www.nixalite.com/SiteContent/Documents/PDFs/NetZooka%20UltraNet%2003-25-19.pdf)] → 1 shot | 5 s | Physical hold; big ones tear free |
| **InGen ACU taser rifle** (fictional) | Ranged stun | Instant ray with arc, 16 blocks | 4 charges | Wireless in the film [[66~](https://www.imfdb.org/wiki/Jurassic_World)] → 1 a second | 3 s | Stops a raptor's jump; also a stun in PvP |
| **Electric rod** | Last-metre defence | Contact, 3 blocks | 20 shocks | A real prod cuts off after 2 s [[67](https://animalcare.horizont.com/en/p/cattle-prod-hot-shot-plus)] → 1 every 2 s | Recharges by itself | Needs no ammo; pushes small ones back |
| **25mm flare gun** | Light, signal, lure | Entity, burns 7 s | 1 | One brand's flare burns 7 s [[68](https://www.fisheriessupply.com/orion-safety-25-mm-red-aerial-signal-flares-refill/587)] → 1 shot | 3 s | Pulls big predators; marks a place |
| **SPAS-12** | Close stopper | 8 rays, 1 message | 8 | 200 to 350 rpm semi [[69](https://en.wikipedia.org/wiki/Franchi_SPAS-12)] → pump 86, semi 120 | 0.6 s a shell | Switch pump and semi (semi: wider spread) |
| **UTS-15** | Two-ammo shotgun | 8 rays or 1 slug | 7 + 7 | Pump, two tubes [[70](https://en.wikipedia.org/wiki/UTAS_UTS-15)] → 75 rpm | 0.6 s a shell | Swap shot and slug at once (shells only until slugs exist) |
| **M16A2** | Accurate rifle | Ray, then virtual | 30 | 700 to 900 rpm, 3-round burst [[71](https://en.wikipedia.org/wiki/M16_rifle)] → 600 in the burst | 2.5 s | Rewards aim; best at 40 to 90 blocks |
| **SIG SG 552** | Compact automatic | Ray, then virtual | 30 | About 700 rpm [[72](https://weaponsystems.net/system/1295-SIG%20SG-552%20Commando)] → 600 | 2.3 s | Fast to raise; close and medium range |
| **Marlin 1895SBL** | Heavy lever rifle | Ray, then virtual | 6 | 6+1 [[73](https://marlinfirearms.com/s/model_70478/)] → 100 rpm | 0.7 s a round | Staggers medium dinosaurs; top up in a fight |
| **LAR Grizzly Big Boar** | Anti-giant rifle | Virtual, 128 blocks | 1 | Single shot, 13.8 kg [[74](https://en.wikipedia.org/wiki/Grizzly_Big_Boar)] → 1 shot | 4 s | Strong against any hide; very slow to carry |
| **DRD Paratus** | Marksman rifle | Ray, then virtual | 20 | Semi-auto, 20 rounds [[75](https://www.shootingillustrated.com/articles/2012/8/14/drd-tactical-announces-paratus-rifle-line)] → 200 rpm | 3 s | Scoped; comes apart, so it could take less space |
| **M134 minigun** | Fire hose, hand carried or on its mount | Rays, one message a tick | 500 belt | 2,000 to 6,000 rpm [[76](https://en.wikipedia.org/wiki/M134_Minigun)] → 2,400 | 10 s belt | Two versions in the model: hand grip, or mounted rod with shield. Spin-up, heat; weak on thick hide |
| **AT4** | One-shot siege | Entity rocket | 1, then thrown away | 290 m/s, single use [[31](https://en.wikipedia.org/wiki/AT4)] → 1 shot | None | Huge blast, danger behind you, 10-block arming |

We found no confirmed Jurassic screen use for the AT4 or the M16A2, so this report claims none.

---

## Performance: cheap by design, but the room is almost gone

**What our own tests show** (RTX 3070 Ti, 1440p, every setting at its most [R15]):

| View | fps | Frame time | If guns add 1 ms |
| --- | --- | --- | --- |
| 8 vehicles past 30 walking dinosaurs, day | 118 | 8.5 ms | about 105 fps |
| The same at night | 101 | 9.9 ms | **about 92 fps: fails** |
| 100 Gallimimus walking (no vehicles) | 68 | 14.7 ms | already fails |

The two vehicle views are single runs. At night, guns have about 0.1 ms to spend, and the slowest 1 % of frames already take 17.8 ms. So guns cannot promise the floor alone: dinosaurs and vehicles must get cheaper first, or gun effects must shrink when a frame runs late. Do both.

**PROPOSED budgets, all to be measured in game**

| Part | Budget | How |
| --- | --- | --- |
| All gun effects on screen | 1 ms a frame at first, 0.5 ms as the goal | Shared pool; cut smoke, shells, holes, then other players' flashes |
| Server | Under 2 ms a tick in a heavy fight | Rays and a virtual bullet list, no bullet entities |
| M134 | 2 rounds a tick, 1 message a tick | One summed hit for each target. The client draws the stream itself |
| Network, 16 miniguns, 10 viewers each | About 3,200 messages a second, not 8,000 | One bundle a tick (arithmetic, not measured) |
| Sounds | 16 to 24 gun voices | Vanilla has at most 255 + 8 channels [[10](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]; loops for automatics |
| Real entities (dart, net, flare, rocket) | 4 for each player, 64 in the world | Oldest goes first |
| Guns held by others | Still model past 16 blocks | Only your own gun gets full animation |

**The gate (PROPOSED).** 10 players fire automatics for 60 s among 30 walking dinosaurs, 8 vehicles and running lab machines, at night, every setting at its most, with guns and with guns removed. Then the same with a shader pack, and on the new Vulkan renderer of 26.2. Record average fps, the slowest 1 %, and the longest server tick.

**Reuse, do not rebuild**

- `BodyHits` and `PartEntity` for part hits [R16]. A bullet that is not a `Projectile` needs its own way into this path.
- The planned `projectnublar:wound/shot` tag for bullet marks [R10], and the tranquilised state of F4.5 for all sleep.
- The mod's own payload, sound, particle, config and HUD setup [R17].
- No mod to copy: none of the Fabric or NeoForge gun mods found lists 26.2. The closest, Point Blank, lists up to 26.1.2 and shows no public source [[77](https://modrinth.com/mod/vics-point-blank)]. TACZ code is GPL-3.0, so do not paste it.

---

## Decisions

### Answered by the lead (2026-12-25)

| Topic | Answer |
| --- | --- |
| Gun kinds (D08) | All three kinds plus the flare gun. Lethal has a server switch |
| Models | All 14 at once |
| PvP kill time | 0.5 to 0.8 s default for automatics |
| Match tooling | None for now |
| Bullet model | Mixed by gun: server rays for bullets; dart, net, flare and rocket travel as entities |
| Reload | Timer, plus an optional timed-press bonus that a server can switch on |
| HUD | Both: the small HUD and an ammo counter on the gun model |
| Darts | Mass meter that drains, plus overdose |
| Nets and stuns on giants | They work, for a shorter time |
| Lag compensation | Players and dinosaurs, light form |
| M134 | Hand carried and mounted, both (the model has both) |
| Block damage | Yes, guns break blocks and fences |
| Ammo items | Seven shared items |

What these answers change:

- **Overdose** changes the F4.5 rule that a dart does no damage (D794).
- **The ammo counter on the model** needs new art for each gun that gets one. The models have holo and reticle textures, but no ammo display.
- **Breakable fences** mean that stray gunfire can open a paddock.
- **All 14 at once** means F4.7 waits for every export, every sound and every clip. Three models are not in the asset repo yet.

### Not lead decisions

- **Armour:** a tuning value. Start value (PROPOSED): 25 % of bullet damage ignores armour, so that diamond armour does not nearly double the hits to kill.
- **Lethal guns in the park:** they are ordinary guns. No extra rule.

### Still open

- **Attachments:** what each sight, grip, laser, silencer, bipod, extended magazine and barrel does, and how a player fits one. The Guns List may already say.

---

## What we could not verify

- **Guns List and design document.** Neither was read. They are in neither repo and not in the shared Drive. They may fix what the attachments do and how each gun works.
- **Speed.** No benchmark exists for any Minecraft gun mod: not for ray cost, bullets, tracers or particles. Every budget above is a guess until measured.
- **Feel numbers.** No developer source gives times for flash, kick, shake or hit markers. The GDC talks (Bungie, Doom, Titanfall, Halo) were not watched, only their listings and write-ups.
- **Thin sources.** Titanfall 1 and 2 weapon data, HUD details for most games, Halo reload times, Destiny magazines, and the older Borderlands, Battlefield and GTA games.
- **Refused pages.** Fandom wikis, IMFDB, Jurassic-Pedia, Epic's accuracy post and Valve's wiki refused direct reading. Film claims rest on search summaries.
- **Conflicts.** Battlefield 6 headshot multipliers and Borderlands 4 element values differ between guides. We left them out.
- **Real guns.** No reload times for any roster gun. No dart speed, and no real CODA specification.
- **Players' wishes.** Reddit and comment sections were not readable.
- **Vanilla 26.2.** Client interpolation, shields against custom bullets, and the newer vanilla weapon components were not checked. Check them before any task plan.

---

## Appendix: what each source is worth to us

| Source | Take | Leave |
| --- | --- | --- |
| Call of Duty, Modern Warfare | Layered sound [[79](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)], readable recoil | 0.2 s kills as default |
| Apex; Titanfall 1 and 2 | Class handling, shields to lengthen a fight; mods that change handling | Titan-scale fights |
| Fortnite, PUBG | Instant near, travelling far; a rotating featured class [[49](https://pubg.com/news/10874)] | Rarity, though Fortnite's is small: 22 to 26 damage [[80~](https://fortnite.fandom.com/wiki/Deadeye_Assault_Rifle)] |
| Battlefield | Clear range limits, sniper glint as a warning [[28](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)] | Suppression, which split players [[81~](https://www.ea.com/en-gb/news/battlefield-3-inside-dice-gameplay-design)] |
| Battlefront, Cyberpunk 2077 | Heat, charge [[82~](https://cyberpunk2077.wiki.fextralife.com/Weapon)] | Homing bullets |
| Rainbow Six Siege | Soft and hard walls | One-hit headshots |
| Halo | Longer fights, clear headshot marks | Two-weapon limit as a rule |
| Destiny 1 and 2 | Split PvE and PvP numbers, sound as power | Loot rolls |
| Doom | Attack to earn supplies, for wave modes [[83](https://www.gamedeveloper.com/design/the-aggressive-resource-management-of-i-doom-eternal-i-)]; difficulty sliders [[84~](https://slayersclub.bethesda.net/en-AU/news/doom-the-dark-ages-gameplay-modifiers)] | No reload in the park |
| Gears of War | Timed reload | Its damage bonus |
| Third-person shooters | Aim from the camera, then check that the muzzle is not blocked [[85](https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter)] | A moving crosshair |
| Borderlands | Behaviour, not stats, makes guns differ [[86~](https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide)] | Random guns |
| GTA 6 | Carry limit, as a match idea | Enemies that ignore hits |
| *Monster Hunter*, *theHunter* | Catch a weakened animal [[87~](https://www.nme.com/guides/gaming-guides/monster-hunter-wilds-capture-monsters-3842610)]; the herd follows its leader [[88](https://www.gamedeveloper.com/design/thehunter-call-of-the-wild---designing-believable-simulated-animal-ai)] | Loot from parts |
| TACZ, Point Blank, Superb Warfare, MrCrayfish | Data files, sound sets, server-only bullets | Bullets as tracked entities, see-through scopes, their art |
| Films | Preparation beats firepower; echo and mechanics sell weight | Jams at random |

## Sources

1. Range Node weapon effects docs (search summary only): <https://mataii.github.io/Range-Node-Core-Docs/player/legacy-weapon-fx/>
2. Hobby project: one-draw-call muzzle flash (search summary only): <https://github.com/Neferchipss/anomaly/pull/132>
3. TACZ bullet renderer: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/entity/EntityBulletRenderer.java>
4. Superb Warfare projectile renderer: <https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/projectile/ProjectileEntityRenderer.kt>
5. TACZ shader-pack compatibility code: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/compat/oculus/OculusCompat.java>
6. TACZ issue 801, scope frame rate: <https://github.com/MCModderAnchor/TACZ/issues/801>
7. Xbox accessibility guideline 118: <https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118>
8. Windows Central: Destiny 2 PvE and PvP split: <https://www.windowscentral.com/destiny-2s-separation-pve-and-pvp-balancing-good-thing>
9. Apex Legends Wiki: weapon data: <https://apexlegends.wiki.gg/wiki/AR>
10. Minecraft 26.2 client jar, read as bytecode (damage, armour, particle and sound limits): <https://piston-meta.mojang.com/mc/game/version_manifest_v2.json>
11. TACZ AK-47 data file: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json>
12. Helldivers 2 Wiki: damage: <https://helldivers.wiki.gg/wiki/Damage>
13. Apex Legends Wiki: R-301: <https://apexlegends.wiki.gg/wiki/R-301_Carbine>
14. TechRadar: Modern Warfare 4 weapon design interview: <https://www.techradar.com/gaming/consoles-pc/modern-warfare-4-developer-breaks-down-the-most-advanced-weapon-simulation-in-call-of-duty-history-we-want-them-to-feel-like-real-weapons-but-they-shouldnt-feel-frustrating>
15. Titanfall Wiki: R-201 (search summary only): <https://titanfall.fandom.com/wiki/R-201_Assault_Rifle>
16. Mein-MMO, from Game Informer: Bungie on sound and power: <https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/>
17. A Sound Effect: John Wick 3: <https://www.asoundeffect.com/john-wick-chapter-3-sound/>
18. FilmDaft: the Heat shootout: <https://filmdaft.com/heat-shootout-scene/>
19. TACZ gun pack sounds: <https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/tacz_sounds>
20. IMFDB: Jurassic Park (search summary only): <https://www.imfdb.org/wiki/Jurassic_Park_(1993)>
21. IMFDB: Chris Pratt (search summary only): <https://www.imfdb.org/wiki/Chris_Pratt>
22. Jurassic Park Wiki: flares (search summary only): <https://jurassicpark.fandom.com/wiki/Flares>
23. MrCrayfish's Gun Mod entity registration: <https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java>
24. TACZ bullet entity: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java>
25. TACZ Raycast add-on: <https://modrinth.com/mod/tacz-raycast>
26. TaCZ Server Optimization add-on: <https://www.curseforge.com/minecraft/mc-mods/tacz-server-optimization>
27. VideoGamer: Fortnite bullets beyond 100 m (search summary only): <https://www.videogamer.com/?p=1117758>
28. EA: Battlefield 6 gunplay update: <https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay>
29. Rainbow Six Wiki: bullet penetration (search summary only): <https://rainbowsix.fandom.com/wiki/Bullet_Penetration>
30. US Army FM 23-25 excerpt: <https://www.globalsecurity.org/military/library/policy/army/fm/23-25/FM232_4.htm>
31. Wikipedia: AT4: <https://en.wikipedia.org/wiki/AT4>
32. Superb Warfare page: <https://modrinth.com/mod/superb-warfare>
33. TACZ ammo config: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java>
34. codmunity: Modern Warfare 4 time to kill: <https://codmunity.gg/ttk/mw4>
35. Blueberries: Destiny 2 time to kill (search summary only): <https://www.blueberries.gg/weapons/destiny-2-ttk/>
36. Halopedia: BR75: <https://www.halopedia.org/BR75_battle_rifle>
37. Xu, Liu and Claypool: latency in CS:GO, 42 players: <https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf>
38. TACZ hitbox rewind: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java>
39. Superb Warfare hitbox rewind: <https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/tools/HitboxHelper.kt>
40. Primal Carnage Wiki: Trapper; player views in the Steam forum (https://steamcommunity.com/app/321360/discussions/0/1696048879956012228) (search summary only): <https://primalcarnage.fandom.com/wiki/Trapper>
41. PUBGMC mod: <https://github.com/Toma1O6/PUBGMC>
42. BlockFront mod: <https://modrinth.com/mod/blockfront>
43. ARK Wiki: torpidity: <https://ark.wiki.gg/wiki/Torpidity>
44. Jurassic Reborn dinosaur code: <https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/entity/DinosaurEntity.java>
45. Cornell wildlife immobilisation guide 2025: <https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf>
46. ARK Wiki: Rex: <https://ark.wiki.gg/wiki/Rex>
47. Yomimono: GTA VI review (search summary only): <https://yomimono.id/grand-theft-auto-vi-review-finds-vice-city-denser-than-its-gunplay>
48. TaCZ Performance and Polish add-on: <https://www.curseforge.com/minecraft/mc-mods/tacz-performance-polish>
49. PUBG developer letter: LMG values, meta rotation: <https://pubg.com/news/10874>
50. TechTimes: Gears of War E-Day update: <https://www.techtimes.com/articles/332478/20261211/gears-war-e-day-december-10-update-nerfs-prototype-lancer-rifle-gnasher-shotgun-gains-range.htm>
51. Twinfinite: Battlefront II cooling (search summary only): <https://twinfinite.net/guides/star-wars-battlefront-2-active-reload-how/>
52. Bethesda: Doom (2016) campaign: <https://bethesda.net/en-EU/news/inside-doom's-brutally-fast-single-player-campaign>
53. TACZ Durability add-on: <https://modrinth.com/mod/tacz-durability>
54. TACZ gun item data: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java>
55. Jurassic Reborn dart gun code: <https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/item/DartGun.java>
56. DoomWiki: weapons (search summary only): <https://www.doomwiki.org/wiki/Weapon>
57. GG6 Wiki: GTA VI weapons (search summary only): <https://gg6wiki.com/guides/basics/weapons/>
58. TACZ HUD overlays: <https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/client/gui/overlay>
59. EA Help: Star Wars Battlefront (search summary only): <https://help.ea.com/in/help/star-wars/star-wars-battlefront/learn-how-to-play-star-wars-battlefront1>
60. TrueAchievements: E-Day active reload (search summary only): <https://www.trueachievements.com/news/gears-of-war-e-day-active-reload>
61. Halopedia: head shot: <https://www.halopedia.org/Head_shot>
62. Xbox accessibility guideline 117: <https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117>
63. Alcyon: DAN-Inject JM: <https://www.test.alcyon.acsone.eu/en/p/daninject-injection-rifle-model-jm-standard-r-10012092>
64. Jurassic Park Wiki: Lindstradt (search summary only): <https://jurassicpark.fandom.com/wiki/Lindstradt_Air_Gun>
65. Nixalite: net gun data; also OJP on the Super Talon (https://www.ojp.gov/ncjrs/virtual-library/abstracts/super-talon-net-gun): <https://www.nixalite.com/SiteContent/Documents/PDFs/NetZooka%20UltraNet%2003-25-19.pdf>
66. IMFDB: Jurassic World (search summary only): <https://www.imfdb.org/wiki/Jurassic_World>
67. Horizont: cattle prod: <https://animalcare.horizont.com/en/p/cattle-prod-hot-shot-plus>
68. Fisheries Supply: 25 mm red flare (Orion): <https://www.fisheriessupply.com/orion-safety-25-mm-red-aerial-signal-flares-refill/587>
69. Wikipedia: SPAS-12: <https://en.wikipedia.org/wiki/Franchi_SPAS-12>
70. Wikipedia: UTS-15: <https://en.wikipedia.org/wiki/UTAS_UTS-15>
71. Wikipedia: M16: <https://en.wikipedia.org/wiki/M16_rifle>
72. weaponsystems.net: SG 552: <https://weaponsystems.net/system/1295-SIG%20SG-552%20Commando>
73. Marlin: 1895 SBL: <https://marlinfirearms.com/s/model_70478/>
74. Wikipedia: Grizzly Big Boar: <https://en.wikipedia.org/wiki/Grizzly_Big_Boar>
75. Shooting Illustrated: DRD Paratus: <https://www.shootingillustrated.com/articles/2012/8/14/drd-tactical-announces-paratus-rifle-line>
76. Wikipedia: M134: <https://en.wikipedia.org/wiki/M134_Minigun>
77. Vic's Point Blank page: <https://modrinth.com/mod/vics-point-blank>
78. Jurassic-Pedia: CODA net gun (search summary only): <https://www.jurassic-pedia.com/coda-all-purpose-net-gun-sf/>
79. Activision: Modern Warfare weapon audio: <https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare>
80. Fortnite Wiki: Deadeye Assault Rifle (search summary only): <https://fortnite.fandom.com/wiki/Deadeye_Assault_Rifle>
81. EA: Battlefield 3 gameplay design (search summary only): <https://www.ea.com/en-gb/news/battlefield-3-inside-dice-gameplay-design>
82. Cyberpunk 2077 Wiki: weapons (search summary only): <https://cyberpunk2077.wiki.fextralife.com/Weapon>
83. Game Developer: Doom Eternal resource design: <https://www.gamedeveloper.com/design/the-aggressive-resource-management-of-i-doom-eternal-i->
84. Bethesda: Doom The Dark Ages sliders (search summary only): <https://slayersclub.bethesda.net/en-AU/news/doom-the-dark-ages-gameplay-modifiers>
85. Game Developer: guns in a third-person shooter: <https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter>
86. GamerBlurb: Borderlands 4 makers (search summary only): <https://gamerblurb.com/articles/borderlands-4-all-weapon-manufacturers-guide>
87. NME: capturing in Monster Hunter Wilds (search summary only): <https://www.nme.com/guides/gaming-guides/monster-hunter-wilds-capture-monsters-3842610>
88. Game Developer: theHunter animal AI: <https://www.gamedeveloper.com/design/thehunter-call-of-the-wild---designing-believable-simulated-animal-ai>

**Repo files**

- R1: `docs/plan/engineering-backlog.md:13497` (D1157)
- R2: `docs/plan/art-list.md:2960-3018`
- R3: `docs/plan/engineering-backlog.md:10621-10725` (F4.5; D852 at line 13114)
- R4: `docs/plan/engineering-backlog.md:12317` (D206)
- R5: `common/src/main/resources/data/projectnublar/species/`
- R6: `docs/plan/engineering-backlog.md:5382` (F2.6)
- R7: `docs/plan/engineering-backlog.md:13070` (D807; D804 is just above)
- R8: `docs/plan/engineering-backlog.md:8006` (D716)
- R9: `docs/plan/engineering-backlog.md:8142` (D700; witnesses D703 at line 7943)
- R10: `docs/plan/engineering-backlog.md:7190-7228` (D485, D794)
- R11: `docs/plan/engineering-backlog.md:6982`
- R12: `docs/plan/engineering-backlog.md:6980-6996` (audit 795)
- R13: `docs/plan/engineering-backlog.md:10789-10813` (F4.7)
- R14: `common/src/main/java/net/dumbcode/projectnublar/client/vehicle/VehicleHud.java`
- R15: `docs/performance-baseline.md:160-189, 253-268`
- R16: `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/BodyHits.java`, `PartEntity.java`
- R17: `common/src/main/java/net/dumbcode/projectnublar/network/NublarPayloads.java`, `registry/SoundInit.java`, `registry/ParticleInit.java`, `config/NublarConfig.java`
