# Minecraft gun mods and gun plugins (as of 2026-12-25)

Evidence marks: [code] = read in a shallow clone of the named commit; [page] = project page, wiki or add-on page; [opinion] = a reviewer or player view. Download counts are Modrinth only, read from the Modrinth API on 2026-12-25 (CurseForge returned 403), so they undercount 1.12.2-era and CurseForge-first mods.

## Which mods have the best gun feel, and why

### Takeaway
TACZ (Forge 1.20.1) is the clear popularity leader and the usual pick for gun feel: keyframed camera recoil, scripted animation state machines, per-action sounds and short data-driven timings. Vic's Point Blank is the usual pick on newer versions and Fabric; Superb Warfare for vehicles and large battles. The "feel" evidence is thin and mostly listicle-grade.

### Cited Findings
Mod roster (version, loader, downloads):

| Mod | MC / loader | Modrinth downloads | Note |
|---|---|---|---|
| [TACZ](https://modrinth.com/mod/timeless-and-classics-zero) | 1.18.2 to 1.21.1 listed, Forge/NeoForge; main line is Forge 1.20.1 | 34.0M | gun packs; updated 2026-12-07 |
| [TACZ unofficial 1.21.1](https://modrinth.com/mod/tacz-1.21.1) / [Refabricated](https://modrinth.com/mod/tacz-refabricated) | NeoForge 1.21.1 / Fabric 1.20 to 1.21.1 | 1.18M / 0.95M | ports |
| [Timeless and Classics (original)](https://modrinth.com/mod/timeless-and-classics-guns) | 1.16.5, 1.18.2 Forge | 0.92M | last update 2024-04 |
| [Superb Warfare](https://modrinth.com/mod/superb-warfare) | 1.20.1 Forge, 1.21.1 NeoForge | 3.57M | guns + vehicles |
| [Vic's Point Blank](https://modrinth.com/mod/vics-point-blank) | 1.20.1 to 26.1.2; Fabric/Forge/NeoForge | 1.98M | no public source link; fork [Jelly](https://modrinth.com/mod/pb-jelly) 78k |
| [BlockFront](https://modrinth.com/mod/blockfront) | 1.19.4 to 1.21.1, Forge/NeoForge | 1.08M | WWII classes, squads, matchmaking |
| [Just Enough Guns](https://modrinth.com/mod/just-enough-guns) (CGM fork) | 1.18 to 1.20.1, Forge/NeoForge | 0.79M | GeckoLib; durability and jamming |
| [Scorched Guns 2](https://modrinth.com/mod/scorched-guns-2) (CGM lineage) | 1.20.1 Forge | 0.38M | 40+ guns, progression |
| [Musket Mod](https://modrinth.com/mod/musket-mod) | 1.16.5 to 1.21.1; Fabric/Forge/NeoForge | 0.57M | muzzle loaders, multiloader |
| [Create Big Cannons](https://modrinth.com/mod/create-big-cannons) | to 1.21.1; Fabric/Forge/NeoForge/Quilt | 8.67M | artillery, not hand guns |
| [Create: Armory](https://modrinth.com/mod/create-armory) | 1.18.2 to 1.20.1 Forge | 0.47M | last update 2023-12 |
| [Create: Gunsmithing](https://modrinth.com/mod/cgs) | to 1.21.1 Forge/NeoForge | 0.39M | on the NTGL gun-pack library |
| [Immersive Engineering](https://modrinth.com/mod/immersiveengineering) | to 1.21.1 Forge/NeoForge | 3.82M | tech mod with revolver/railgun |
| [Warium](https://modrinth.com/mod/warium) | 1.20.1 Forge | 0.36M | 17 hand weapons, AI enemies |
| [Techguns CE](https://modrinth.com/mod/techguns) | 1.12.2 Forge | 0.14M | community continuation |
| [MrCrayfish's Gun Mod](https://github.com/MrCrayfish/MrCrayfishGunMod) | [official line stops at 1.19.4](https://guns.9minecraft.net/guides/compare-minecraft-gun-mods/) | n/a | ancestor of JEG/Scorched |
| [ModularWarfare](https://www.curseforge.com/minecraft/mc-mods/modularwarfare) | 1.12.2 Forge, needs mcGltf | 1.2M+ (CurseForge) | 2.4.2f, 2023-03 |
| [Flan's Mod: Reloaded](https://www.curseforge.com/minecraft/mc-mods/flans-mod-reloaded/files/6263691) | 1.19.3+, 1.20.1 Forge | n/a | latest seen 0.4.316, 2025-03 |
| [Flan's Mod Ultimate 2](https://www.curseforge.com/minecraft/mc-mods/flans-mod-ultimate-2) | 1.20.1 Forge, 1.21.1 NeoForge | n/a | updated 2026-12 |
| [PUBGMC](https://github.com/Toma1O6/PUBGMC) | 1.12.2 Forge ([1.10.1, 2024-08](https://www.curseforge.com/minecraft/mc-mods/pubgmc-mod)) | n/a | battle royale, deathmatch, domination modes |
| [GunsRPG](https://www.curseforge.com/minecraft/mc-mods/guns-rpg) | version not verified | n/a | hardcore skill/perk progression |
| [QualityArmory](https://modrinth.com/plugin/qualityarmory) | Bukkit/Paper plugin, 1.10 to 26.3 | 70k | 80+ weapons, resource-pack distributor |
| [WeaponMechanics](https://github.com/WeaponMechanics/MechanicsMain) | Paper/Spigot/Folia plugin | n/a | YAML weapons |

Feel and reputation:
- [opinion] TACZ is praised for unique reload and inspect animations and attachments; one comparison credits armor-ignore, distance damage curves, heat, weight penalties, Lua animation state machines and a 3D refit screen — [9Minecraft comparison](https://guns.9minecraft.net/guides/compare-minecraft-gun-mods/)
- [opinion] Point Blank: "smooth gun handling" on GeckoLib and clean Printer crafting. Superb Warfare: "finely tuned" rifles and snipers plus perks and vehicles. CGM: simple, balanced, easy start — [same](https://guns.9minecraft.net/guides/compare-minecraft-gun-mods/)
- [opinion] A forum user preferred TACZ sound and quality; Point Blank was liked for being light and loading faster; another found Point Blank's scope caused motion sickness and tracers visible only about 10 blocks; Superb Warfare tracers were hard to see so distant hits went unnoticed; Mo' Than Enough Guns praised for heavy sounds — [search summary of a Japanese forum thread and others](https://minecraft-mcworld.com/forums/topic/%E8%AA%B0%E3%81%8B%E3%81%84%E3%81%84mod%E3%82%92%E7%9F%A5%E3%82%8A%E3%81%BE%E3%81%9B%E3%82%93%E3%81%8B%EF%BC%9F%EF%BC%88%E9%8A%83mod%EF%BC%89/) (second-hand through a search summary; low confidence)
- [page] TACZ states it has LOD optimisation and works with most shaders — [Modrinth](https://modrinth.com/mod/timeless-and-classics-zero)
- [page] Point Blank ships about 40 weapons with fire modes, reload/inspect/draw animations, lower accuracy running and higher aiming; packs need no code ("as fast as 10 minutes" with a finished animated model) — [Modrinth](https://modrinth.com/mod/vics-point-blank)

What TACZ does that produces the feel [code, commit b971bad]:
- Per-gun JSON: rpm (max 1200), draw 0.35 s, holster 0.57 s, ADS 0.22 s, sprint-out 0.2 s; reload has separate tactical/empty "feed" (ammo counts) and "cooldown" (gun usable) times (AK: 1.55/2.25 and 2.0/2.6 s) — [ak47_data.json](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)
- Recoil is a keyframed pitch/yaw curve over time with random ranges, and it returns (negative pitch at 0.45 s); attachments, ADS zoom and crawl scale it — [same file](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json), [CameraSetupEvent](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java)
- Spread by stance (AK: stand 4.5, move 5, sneak 2.5, prone 1.5, ADS 0.15); weight and ADS/reload slow movement — [same JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)
- Fire modes, burst, bolt types (open, closed, manual), heat/overheat, charge/delayed trigger, melee/bayonet, attachment slots (scope, stock, muzzle, grip, laser, extended mag) — [same JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)
- Audio: separate files per reload/inspect step, plus first-person, `_3p` third-person and silenced variants per gun (e.g. `ak47_shoot.ogg`, `ak47_shoot_3p.ogg`) — [pack sounds](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/tacz_sounds)
- Rendering: Bedrock-style geo models, animation files, Lua scripts and player_animator third-person poses in the pack; [1.2.0 added Lua animation state machines and server gun logic; 1.1.5 Lua spread patterns](https://modrinth.com/mod/timeless-and-classics-zero/changelog) — [pack assets](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz)

### Inferences
- "Feel" comes mostly from client-side timing, camera curves, animation and layered sound, not from the bullet model. All of it can be done with no server cost.
- A dinosaur-park mod cannot copy assets: Superb Warfare states its art is all rights reserved ([page](https://modrinth.com/mod/superb-warfare)). TACZ code is GPL-3.0; reuse of its code would bring that licence.

### Gaps
- No Reddit threads or YouTube comparison text could be retrieved; there is no head-to-head player test of handling.
- "Additional Guns", "Tetra" guns, "Create: Armory" mechanics, "Modular Warfare Shining", "Gun Customization: Infinity", Hypixel "Shoot"/"MineStrike" and CrackShot: no usable source found.
- Immersive Engineering revolver/railgun mechanics (perks, ammo types, numbers) were not verified against the official wiki or code.

## Bullet models and their performance cost

### Takeaway
Three models exist: full projectile entities (TACZ, CGM family, Superb Warfare, Musket), instant hitscan (Point Blank, Flan's Reloaded raytracer), and server-simulated non-entity projectiles with packet-only visuals (WeaponMechanics). Entity bullets are the main server cost and latency complaint, and add-ons exist to replace them.

### Cited Findings

| Mod | Model | Tracking | Evidence |
|---|---|---|---|
| TACZ | `Projectile` entity 0.0625 wide, `noSave`, per-tick block + entity ray sweep, gravity, drag, pierce, explosion | range 5 chunks, update every 5 ticks, no velocity updates (client simulates) | [code](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java) |
| Superb Warfare | `Projectile` entity 0.25, `noSave`; OBB (oriented box) parts for vehicles | range 64, update every tick, no velocity updates | [ModEntities](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/init/ModEntities.kt), [ProjectileEntity](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/entity/projectile/ProjectileEntity.kt) |
| CGM (1.19 branch) | custom `Entity`, per-tick ray sweep | range 100, every tick, velocity updates on | [ModEntities](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java), [ProjectileEntity](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/entity/ProjectileEntity.java) |
| Scorched Guns 2 | one entity class per round type | range 64, every 1 or 3 ticks | [code](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/init/ModEntities.java) |
| Musket Mod | `AbstractHurtingProjectile` | update every 20 ticks | [code](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/BulletEntity.java) |
| Point Blank | hitscan; capped 200 blocks ADS, 100 hip | no bullet entity | [hitscan](https://www.curseforge.com/minecraft/mc-mods/pointblank-projectiles-vpb), [caps](https://modrinth.com/mod/extended-hitscan-for-vics-point-blank) |
| Flan's Reloaded | server `Raytracer` with per-player movement snapshots | n/a | [code](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/gunshots/Raytracer.java) |
| WeaponMechanics | own projectile objects stepped by a server task; optional `FakeEntity` disguise sent by packet | no real entity | [AProjectile](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/projectile/AProjectile.java) |

Performance and compatibility reports:
- A TACZ add-on swaps projectiles for raycasts because on laggy servers bullet travel adds to tick lag (about 1 s hit delay claimed) — [TaCZ Bullet Improvement](https://www.curseforge.com/minecraft/mc-mods/tacz-bullet-improvement) [opinion/add-on author]
- A server-side add-on simulates TACZ ballistics outside entities to cut entity ticks, packets and collision cost — [TaCZ Server Optimization](https://www.curseforge.com/minecraft/mc-mods/tacz-server-optimization)
- TACZ scope lens: one report of about 60 to 35 FPS while aiming; workaround is `EnableExperimentalScopeLens=false` — [issue #801](https://github.com/MCModderAnchor/TACZ/issues/801)
- Shader trouble: large FPS drop and crashes with a shader pack under Iris/Oculus — [Hysteria issue #10](https://github.com/nvb-uy/Hysteria/issues/10); TACZ issue titles include shader out-of-memory (#43), shader memory leak (#268), Distant Horizons rendering (#393), render optimisation request (#622) — [issue list](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sort%3Acomments-desc)
- Point Blank to projectile conversion exists for mod compatibility (First Aid, attribute mods), since hitscan bypasses projectile damage hooks — [PBBA](https://modrinth.com/mod/pbba), [VPB](https://www.curseforge.com/minecraft/mc-mods/pointblank-projectiles-vpb)
- Create Big Cannons cut lag by merging smoke clouds, turning all shrapnel into one burst entity, and adding Long/Short/None trail config — [changelog](https://modrinth.com/mod/create-big-cannons/changelog?page=2)
- A client add-on only for Superb Warfare vehicle rendering claims 5x to 30x gains (author claim) — [Komodo](https://www.curseforge.com/minecraft/mc-mods/sbw-komodo-rendering-accelerator)

VFX and rendering cost controls [code/config]:
- TACZ: muzzle flash/smoke, shell ejection renderer, bullet-hole particles (life 400 ticks), hit particles (max 64 blocks), tracer every Nth round, gun LOD distance, VBO item rendering, scope lens and thermal toggles — [RenderConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/client/RenderConfig.java); server sends block-impact effects within 128 blocks — [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- CGM: bullet holes live 150 to 200 ticks, impact particles 32 blocks, trail tracking 200 blocks, blood off by default — [Config](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/Config.java)
- Superb Warfare: custom decal, muzzle smoke, flare, debris and smoke particles — [client/particle](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/particle)
- WeaponMechanics docs: speeds above 80 make visible projectiles drift; use invisible projectiles with cosmetic trails — [Shoot docs](https://cjcrafter.gitbook.io/weaponmechanics/weapon-modules/shoot)

HUD [code]:
- TACZ: ammo counter, heat bar, kill counter, hit marker, selectable crosshair, all client-toggleable — [overlays](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/client/gui/overlay), [RenderConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/client/RenderConfig.java)
- Superb Warfare: ammo count/bar, crosshair, heat, kill feed, IFF (friend/foe), flashbang, vehicle HUDs — [overlay](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/overlay)

Reload and ammo storage:
- TACZ: loaded count in gun item data (`GunCurrentAmmoCount`), optional virtual reserve (`DummyAmmo`), reload types magazine / manual / fuel / inventory-fed / infinite, craftable ammo and ammo boxes, gunsmith table and attachment UI — [GunItemDataAccessor](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java), [gun JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)
- CGM: loose ammo items, loaded count in item data (`AmmoCount`, `IgnoreAmmo`), workbench, four attachment slots — [GunItem](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/item/GunItem.java)
- JEG adds durability and jamming; Scorched Guns extended/speed magazines, scopes, grips, bayonets — [JEG](https://modrinth.com/mod/just-enough-guns), [SG2](https://modrinth.com/mod/scorched-guns-2)

### Inferences
- For a 100 FPS floor with dozens of animated dinosaurs: hitscan or non-entity server projectiles with client-only tracers is the cheapest model. Entity bullets cost server ticks, spawn/track packets and entity rendering, scaling with rpm x shooters (600 rpm = 10 spawns/s per shooter).
- Darts, rockets and nets can stay real entities because fire rate is low.
- TACZ broadcasts hurt and kill messages to the whole dimension ([code lines near 473-477](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)); limiting these to the shooter and nearby players is an easy saving.

### Gaps
- No published benchmark of server MSPT or client FPS versus bullet count for any of these mods.
- Point Blank internals (packets, rewind, hit validation) are unverified because no source was found.
- Dynamic light: a text search of TACZ found no support; other mods not checked.

## Handling 20 TPS, the 10-tick hurt invulnerability and entity tracking (incl. multipart mobs)

### Takeaway
Every mod or plugin read resets hurt invulnerability before damage. Lag compensation, where present, is a short server history of player boxes indexed by shooter ping; it mostly covers player targets only, not mobs.

### Cited Findings
Invulnerability:
- TACZ sets `invulnerableTime = 0` before each of two hits (normal damage, then armor-ignoring portion) on the parent entity, and damages the struck part — [code](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)
- Superb Warfare does the same split with `forceHurt`, custom damage types (gunfire, headshot, armor-bypass) and repeated resets — [code](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/entity/projectile/ProjectileEntity.kt)
- CGM resets it on hit ([code](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/entity/ProjectileEntity.java)); Scorched Guns ([code](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/common/network/ServerPlayHandler.java)); Flan's Reloaded ([code](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/effects/EffectApplyDamage.java)); WeaponMechanics uses `setNoDamageTicks(0)` ([code](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/damage/DamageUtil.java))
- Musket Mod resets it and, for multi-pellet shots, sums damage per target into one deferred hurt call — [BulletEntity](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/BulletEntity.java), [DeferredDamage](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/DeferredDamage.java)

Damage, headshots, knockback:
- TACZ: per-distance damage steps (AK 9 to 30 blocks, 7.5 to 60, 6 beyond), armor ignore 0.25, headshot x1.5, per-gun knockback that overrides vanilla (AK 0), pierce count, optional ignite; server multipliers for damage, armor ignore and headshot — [JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json), [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- TACZ speed: JSON "250 m/s" with a code comment that in game it is doubled; life 0.8 s — [JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)
- CGM: headshot x1.25 (players via head box), critical x1.5, knockback 0.15, hitbox grown by 0.3, leaves ignored, glass breaks — [Config](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/Config.java)
- Musket: 16 damage, headshot +30% on most bipeds, useless in water — [page](https://modrinth.com/mod/musket-mod)
- QualityArmory: default headshot multiplier 3.5; armor can be flagged to stop headshots — [GunYML](https://github.com/Lorenzo0111/QualityArmory/blob/7b9bab7/src/main/java/me/zombie_striker/qg/config/GunYML.java)
- WeaponMechanics: hit zones are configurable per entity type as proportions that must sum to 1.0 — [HitBoxValidator](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/projectile/HitBoxValidator.java)

Fire rate vs ticks:
- WeaponMechanics: only 20 server ticks/s; clean rates are 1, 2, 4, 5, 10/s; above 20/s it fires several projectiles per tick — [docs](https://cjcrafter.gitbook.io/weaponmechanics/weapon-modules/shoot)
- TACZ: the client sends a timestamp with each shot and the server checks cooldown against it (not against ticks); both checks can be disabled (`ServerShootNetworkCheck`, `ServerShootCooldownCheck`) — [LivingEntityShoot](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/shooter/LivingEntityShoot.java), [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- At very low TPS the TACZ client can show a shot that never fires server-side; the suggested workaround was disabling those checks — [issue tracker](https://github.com/MCModderAnchor/TACZ/issues/593)

Lag compensation:
- TACZ: keeps up to 1000 ms of player boxes and velocities; picks index = shooter latency in ticks, only when shooter and target are both players; then stretches/shifts the box by velocity — [HitboxHelper](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java), [OtherConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/OtherConfig.java)
- Superb Warfare: same scheme, rewind = latency/50 ms clamped 0 to 19 ticks, includes eye height — [HitboxHelper.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/tools/HitboxHelper.kt)
- CGM: ping-indexed player boxes behind `improvedHitboxes`, default off — [BoundingBoxManager](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/BoundingBoxManager.java)
- Flan's Reloaded: stores 100 player snapshots; the raytrace path read passes `GetSnapshotNTicksAgo(0)`, i.e. no rewind on that call — [Raytracer](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/gunshots/Raytracer.java)

Large / multipart mobs:
- TACZ and Superb Warfare handle `PartEntity`: hit the part, clear invulnerability on the parent — [TACZ](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java), [SBW](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/entity/projectile/ProjectileEntity.kt)
- Superb Warfare tests rotated boxes per vehicle part, with a coarse box check first, and reports which part was hit — [code](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/entity/projectile/ProjectileEntity.kt)
- TACZ Tweaks adds per-body-part damage (First Aid), data-driven block piercing, whiz and impact sounds; `tacz_precision` adds player body-part boxes and ray radius — [TaCZ Tweaks](https://modrinth.com/mod/tacz-tweaks), [tacz_precision](https://github.com/ryouhei0815/tacz_precision)

### Inferences
- For dinosaurs: animation-driven or multipart hit zones need custom work in any approach. The cheap pattern is one coarse box test, then oriented part boxes only for candidates (as Superb Warfare does for vehicles), with head/body multipliers per species (as WeaponMechanics does per entity type).
- Summing pellet or same-tick damage into one `hurt` call (Musket Mod) avoids repeated armor, sound, knockback and packet work during mass fire.

### Gaps
- No mod was found that lag-compensates mob targets or models head zones on large non-humanoid mobs.

## What PvP servers change in config, and server controls

### Takeaway
No authoritative "PvP preset" exists. The knobs admins actually have are damage, headshot and armor multipliers, explosion block damage, hitbox/latency fix, ammo rules and anti-cheat shot checks.

### Cited Findings
- TACZ server config: `DamageBaseMultiplier`, `ArmorIgnoreBaseMultiplier`, `HeadShotBaseMultiplier`, `HeadShotAABB` per entity, `WeightSpeedMultiplier`, `AmmoBoxStackSize`, crawl enable, gunshot sound distance (64; silenced 16) and mob-anger distance (24/32), `CreativePlayerConsumeAmmo`, `AutoReloadWhenRespawn`, `ServerShootNetworkCheck`/`CooldownCheck` — [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- Ammo/world rules: explosive ammo block destruction (default true), fire, knockback, glass breaking, destroy/pass-through block lists, ignite — [AmmoConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java)
- [opinion] Guides tell public servers to review explosion and armor-bypass settings, and to run only one gun system per pack to avoid unbalanced damage math — [comparison](https://guns.9minecraft.net/guides/compare-minecraft-gun-mods/)
- A real modpack config shows the hitbox offset, latency fix, latency window and respawn auto-reload set — [posspack tacz-common.toml](https://git.lgbt/root/posspack/src/commit/3d79f490005519c1d4f6015e0eb28306c97b339c/config/tacz-common.toml)
- Superb Warfare turned block destruction on by default from 0.7.0 and warns users — [page](https://modrinth.com/mod/superb-warfare)
- TACZ exposes hurt/kill events (pre/post, cancellable) that minigames can hook — [code](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)
- Plugin PvP (Hypixel Cops and Crims, old forum posts): auto-reload when empty, reload cancel by slot switch, reload at round start, bought clip and recoil upgrades, recoil felt mainly as vertical climb, headshots central — [QoL update](https://hypixel.net/threads/cops-and-crims-quality-of-life-update.1723560/), [recoil thread](https://hypixel.net/threads/what-does-recoil-on-a-gun-on-hypixel-game-cops-and-crims-do.1963719/) (may be outdated)

PvE (mobs with guns):
- TACZ NPCs: factions, pack guns including launchers, configurable NPC types — [page](https://modrinth.com/mod/tacz-npcs); villager Recruits gun add-ons for TACZ and muskets — [TACZ:Recruits](https://www.curseforge.com/minecraft/mc-mods/tacz-recruits), [Recruits Use Boomsticks](https://modrinth.com/mod/recruits-use-boomsticks)
- Warium ships 11 AI enemies ([page](https://modrinth.com/mod/warium)); CGM and TACZ make gunfire anger/panic mobs, silencers shorten range — [CGM Config](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/Config.java), [TACZ SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)

### Inferences
- Minigame support is mostly missing from content mods: per-arena rule sets (infinite or virtual ammo, block damage off, fixed loadouts, kill feed scoped to the match) would be a differentiator. BlockFront and PUBGMC show the demand for built-in match modes.

### Gaps
- No documented config diffs from named live PvP servers were found.

## Features players request or miss

### Takeaway
Requests visible through add-ons and issues: jamming/durability, weapon sway and bipods, sprint reload, better ballistic feedback (whiz, impact, piercing), body-part hits, scope fixes, visible tracers and server performance.

### Cited Findings
- Jamming and racking requested — [TACZ issue #741](https://github.com/MCModderAnchor/TACZ/issues/741); add-on with durability and jamming has 161k downloads — [TACZ Durability](https://modrinth.com/mod/tacz-durability)
- TaCZ Tweaks (1.50M downloads) adds piercing, whiz/hit sounds, impact particles, shoot and reload while sprinting, crawl disable, vehicle/ship collision — [page](https://modrinth.com/mod/tacz-tweaks)
- Sway, camera lag and bipod — [TaCZ Expert](https://www.curseforge.com/minecraft/mc-mods/tacz-expert/files/9747502)
- TACZ issue titles: extra bullets (#203, #593), RPM out of sync with animations (#139), pistol slide stuck back (#350), shooting broken in multiplayer or after dimension change (#228, #355, #368) — [issue list](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sort%3Acomments-desc)
- Longer hitscan range wanted for large PvP and military RP — [Extended Hitscan](https://modrinth.com/mod/extended-hitscan-for-vics-point-blank)
- [opinion] Hard-to-see tracers make distant fire unreadable — [forum](https://minecraft-mcworld.com/forums/topic/%E8%AA%B0%E3%81%8B%E3%81%84%E3%81%84mod%E3%82%92%E7%9F%A5%E3%82%8A%E3%81%BE%E3%81%9B%E3%82%93%E3%81%8B%EF%BC%9F%EF%BC%88%E9%8A%83mod%EF%BC%89/)

Data-driven packs:
- TACZ zip packs (`.minecraft/tacz`, `/tacz reload`), a large third-party ecosystem (e.g. Enchanted Arsenal 7.8M, LesRaisins 4.7M downloads) — [TACZ page](https://modrinth.com/mod/timeless-and-classics-zero), [Enchanted Arsenal](https://modrinth.com/mod/enchanted-arsenal), [LesRaisins](https://modrinth.com/mod/lesraisins-weapon); Point Blank content packs (GeckoLib + Blockbench); CGS on NTGL packs ([page](https://modrinth.com/mod/cgs))

Bedrock:
- ActualGuns 3D: nine 3D guns, first/third-person animations, weapon-smith trades, requires Experimental scripting — [CurseForge](https://www.curseforge.com/minecraft-bedrock/addons/actualguns-3d); another Bedrock add-on moved from entity bullets to script raycasts — [Syntax Weaponry](https://www.curseforge.com/minecraft-bedrock/addons/syntax-weaponry/files/8275848)

### Inferences
- Pack ecosystems drive TACZ's scale more than the built-in roster; data-driven gun definitions are worth having from the start.

### Gaps
- Comment sections and Reddit were not readable, so the ranking of requests by frequency is unknown.

## How dinosaur mods handle tranquilizers

### Takeaway
They are simple: a low-rate thrown dart that puts the animal to sleep for a flat timer or applies strong slowness. No Java mod examined showed verified dose-by-size, wear-off warnings or a tranquilizer HUD.

### Cited Findings
- Jurassic Reborn source (1.12.2 line, commit 4a9a21b) [code]:
  - Dart gun stores a dart stack (max 12) in item data, fills from inventory on right-click when empty, fires a `EntityThrowable` at speed 2.5, spread 0.5, with a cloud trail — [DartGun](https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/item/DartGun.java)
  - Only dinosaur entities are affected. Tranquilizer dart calls `tranquilize(2000)`: sleeps 2050 to 2099 ticks (about 103 to 105 s), one dart, no size scaling; timer saved in NBT; flying dinosaurs lose flight movement while sedated — [DinosaurEntity](https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/entity/DinosaurEntity.java)
  - Other darts: poison, lethal (dies after 200 ticks), tipped potion, tracker — [ItemHandler](https://github.com/Interactive-Modding/Jurassic-Reborn/blob/4a9a21b/src/main/java/mod/reborn/server/item/ItemHandler.java)
  - [Modrinth](https://modrinth.com/mod/jurassic-reborn) lists builds up to 1.21.1 (286k downloads); newer builds may differ from this source.
- JurassiCraft 1.12.2: dart guns with tranquilizer, poison, potion and lethal darts — [2.1.4 file](https://www.curseforge.com/minecraft/mc-mods/jurassicraft/files/2571189). Size-scaled dosing was proposed in an early [forum thread](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/2320045-jurassicraft-bringing-dinosaurs-to-life?page=188), not verified as shipped.
- Jurassic Utility (Forge 1.20.1): tranq darts apply very strong slowness — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/jurassic-utility). Jurassic Evolution lists a dart gun and sleeping dart — [page](https://mineuniverse.net/mod/jurassic-evolution). A Jurassic World Saga Bedrock add-on lists a tranquilizer gun — [CurseForge](https://www.curseforge.com/minecraft-bedrock/addons/jurassic-world-saga-addon-2-0)
- A text search for tranquilizer/sedation in [Jurassic Saga](https://github.com/Jurassic-Saga-Team/JurassicSaga) (de4ea3f) and [Fossils and Archeology: Revival](https://github.com/TeamFossilsArcheology/FossilsArcheologyRevival) (724c802, 1.18.2 architectury branch) Java sources found nothing.
- Reference from another game: ARK uses a torpor meter with dart tiers (the shocking dart knocks out twice as effectively) — [ARK wiki](https://ark.wiki.gg/wiki/Tranquilizer_Dart)

### Inferences
- A torpor meter with dose by species mass, decay over time, visible stagger stages before collapse, and a wake warning would go beyond every Minecraft dinosaur mod examined. Server cost is small (one number per sedated animal, ticked slowly).

### Gaps
- Jurassic World Reborn and Prehistoric Nature (1.12.2) tranquilizer mechanics: no readable source or documentation found.
