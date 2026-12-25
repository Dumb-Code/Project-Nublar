# Unread Minecraft gun mods and plugins (round three, read 2026-12-25)

Tags: [R] read in the source file, data file or doc page; [S] search summary only; [C] computed from read values; [I] inference. Code was read from shallow clones at the commit shown. Nothing was run in game. TACZ, MrCrayfish CGM and Scorched Guns 2 are not repeated; Superb Warfare appears only for new material (gun shields, armour plates, emplacements).

Sources and versions read:

| Project | Minecraft / loader | Commit (date) | Depth |
| --- | --- | --- | --- |
| Techguns2 (pWn3d1337, rewrite for 1.12.2) | 1.12.2 Forge | 5c95a5b (2020-08-16) | code |
| Flan's Mod (official) | 1.12.2 Forge | 71ba7ed (2023-04-12) | code and content packs. Flan's Reloaded was read in round two |
| Superb Warfare | 1.20.1 Forge | 1d830be (2026-12-25) | code and data |
| Modular Warfare Shining | 1.12.2 Forge | 3e849d4 (2026-12-21) | code |
| PUBGMC | 1.12.2 Forge | f8c341e (2025-05-11) | code |
| Just Enough Guns (old copy of original) | 1.20.1 Forge [S] | 9e1b574 (2024-05-06) | config |
| Just Enough Guns New (unofficial port/fork) | 26.2 Fabric branch | 73bc153 (2026-12-11) | code and docs |
| WeaponMechanics + wiki | Spigot/Paper plugin | f9d2c42 v4.3.1; wiki dee6676 | code resources and wiki |
| CrackShot | Bukkit plugin | wiki (repo 65f1259 holds only a README) | wiki |
| QualityArmory | Spigot plugin | 7b9bab7 (2026-12-22) | code |
| ewewukek Musket Mod | 1.21.1 | 3b2c268 | code |
| Create Big Cannons | multiversion branch | ee4b636 (2025-01-12) | code and data |
| Immersive Engineering | 1.21.1 branch | 75a27f0 (2025-08-18) | code |
| Tetra | 1.20.1 Forge | d212377 (2026-04-12) | bow module data |
| Villager Recruits | 1.20.1 Forge | 899874a (2026-12-24) | code |
| JS More (Jurassic Saga add-on) | 1.21.1 NeoForge | e479202 (2026-10-28) | code and README |
| JurassiCraft | 1.12.2 | f7b194e (2021-04-11) | dart code |
| Vic's Point Blank | docs site (mod 1.20.1-26.1.2) | pages dated 2026-09-07 | docs; no public source found |

## 1. What does each mod or plugin do? (bullets, armour, zones, blocks, attachments, mounts, ammo, HUD, config, match features)

### Takeaway
The richest new finds are: Just Enough Guns New (a working armour-piercing-versus-rating system on 26.2), Superb Warfare gun-shield attachments and plate pools, Flan's deployable machine guns and riot-shield hitboxes, and Point Blank's feature-based attachment JSON. Almost every mod that has armour logic puts it beside vanilla armour, as its own item or slot.

### Cited Findings

**Techguns (1.12.2)**
- [R] Bullets are travelling projectile entities; guns set speed, damage drop (start, end, minimum), penetration, and NPC use stats (range, attack time, burst count, burst delay) in one line each; e.g. AK-47: damage 9, mag 30, drop 20-30 blocks to 5, speed 2.5, AI (24, 30, 3, 3); minigun: mag 200, damage 5, drop 30-50 to 3 — [TGuns.java](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGuns.java)
- [R] Penetration tiers LOW 0.5, MED 1, MED_HIGH 2 (lines 65-67) — [TGuns.java](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGuns.java)
- [R] Damage formula: `pen = max(penetration*4 - toughness, 0); armour = clamp(totalArmour - pen, 0, 24); damage * (1 - armour/25)` — [DamageSystem.java](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/damagesystem/DamageSystem.java). [C] So LOW ignores 2 armour points, MED 4, MED_HIGH 8, minus the target's toughness.
- [R] Typed damage: projectile and physical use full armour; explosion, energy, ice, lightning, dark use half; fire half (double on fire-immune targets); poison and radiation ignore armour. Vanilla armour counts only against PHYSICAL in the per-player sum; Techguns armour has a value per type. Bullet sources ignore hurt-resistance time — [DamageSystem](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/damagesystem/DamageSystem.java), [TGDamageSource](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/damagesystem/TGDamageSource.java), [TGArmors](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGArmors.java)
- [R] Server damage factors: player to player 0.5 (0 if PvP off), turret to player 0.5, NPC 1.0 — [TGConfig](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGConfig.java)
- [R] Headshot code exists but is commented out — [GenericProjectile](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/entities/projectiles/GenericProjectile.java)
- [R] Ammo variants: incendiary for pistol, rifle, shotgun, SMG/AR/LMG/minigun magazines; explosive only for the AS50 sniper; nuke and high-velocity rockets; the guided launcher excludes nukes — [AmmoTypes](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/items/guns/ammo/AmmoTypes.java). Incendiary rounds deal the fire type, set 3 s of fire, no knockback, and may ignite blocks with chance damage/40 — [GenericProjectileIncendiary](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/entities/projectiles/GenericProjectileIncendiary.java)
- [R] Block damage is a per-player "safe mode" switch; unsafe mode needs permission `techguns.allowunsafemode`; config `RestrictUnsafeModeToOP` defaults false. Explosion block factor: rocket 0.5, guided missile 0.25, 0 in safe mode. Explosive charge hardness caps 30 and 100 — [GenericGun](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/items/guns/GenericGun.java), [TGPermissions](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGPermissions.java), [TGConfig](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGConfig.java), [RocketProjectile](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/entities/projectiles/RocketProjectile.java)
- [R] Turret: a block entity carrying an NPC turret entity; the player puts a gun and an armour plate into it (plates iron 5, steel 10, obsidian steel 15, carbon 20 armour), 9 input and 9 output slots, and a destroyed turret enters a repair timer — [TurretTileEnt](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/tileentities/TurretTileEnt.java)
- [R] Death effects: damage sources carry a gore chance (default 0.5); only listed mob classes gore; clients can turn off `EnableDeathEffects` and `EnableGoreDeathEffect`; particle depth-sort passes per tick default 10 (0 = off) — [EntityDeathUtils](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/deatheffects/EntityDeathUtils.java), [TGConfig](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGConfig.java)
- [R] NPC soldiers, bandits, mutants, an attack helicopter and factions; spawn weights and distance-from-spawn danger levels are config — [TGConfig](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/TGConfig.java), [entities/npcs](https://github.com/pWn3d1337/Techguns2/tree/5c95a5b/src/main/java/techguns/entities/npcs)
- [R] A community continuation exists for 1.12.2 (Techguns CE; 136,264 Modrinth downloads) — [Modrinth](https://modrinth.com/mod/techguns), [source](https://github.com/TheSlize/Techguns2-CE). No modern-version port by the original author was found; "Techguns Light" is a separate unofficial recreation [S] — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/techguns-light)

**Flan's Mod (1.12.2)**
- [R] Bullets are entities (and a raytracer path for shots). Penetration is a float budget: each block costs `max(hardness*2, 1)`, unbreakable 1000; a player hit costs 1 — [ShotHandler](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/ShotHandler.java), [PlayerHitbox](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/PlayerHitbox.java)
- [R] Hit zones: head x1.6, arms x0.6, body x1.0, plus held-item boxes — [PlayerHitbox](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/PlayerHitbox.java)
- [R] Ping compensation: the ray tests the stored player snapshot at index `ping/50` (ticks) — [FlansModRaytracer](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/FlansModRaytracer.java)
- [R] A gun definition may declare `Shield <absorption> <origin> <size>`; that adds a hitbox on the holder and subtracts the absorption from the bullet's penetration. Shield durability is a TODO in code — [GunType](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/GunType.java), [PlayerSnapshot](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/PlayerSnapshot.java). Shipped riot shields: `Shield 1.0 4.0 -20.0 -8.0 1.0 32.0 16.0` — [content pack](https://github.com/FlansMods/FlansMod/blob/71ba7ed/run/Flan/Zombie%20Pack/guns/RiotShield.txt)
- [R] Deployable MGs are gun definitions with `Deployable True`, `DeployedModel`, `StandBackDistance`, `TopViewLimit`, `BottomViewLimit`, `SideViewLimit`, `PivotHeight`. Browning: damage 4, shot delay 2 ticks, reload 100 ticks, traverse ±45 deg, up 20, down 30, stand-back 1.0, pivot 0.375. MG42: damage 5, delay 1, stand-back 1.4 — [Browning.txt](https://github.com/FlansMods/FlansMod/blob/71ba7ed/run/Flan/WW2%20Pack/guns/Browning.txt)
- [R] The mounted entity keeps one ammo item taken from the gunner's inventory, reloads on a timer, clamps yaw and pitch to the limits, and fires while the server holds a press/release flag sent by packet. It has no health or shield: a punch on an unmanned gun removes it (`canBreakGuns`), a punch on a manned one passes to the gunner — [EntityMG](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/EntityMG.java)
- [R] AA guns and sentries are a second type with `Health`, several barrels, `GunnerPos`, pitch limits and auto-target flags. Sentry: Health 100, damage 2, delay 1 tick, range 40, pitch 0 to 75 — [EntityAAGun](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/EntityAAGun.java), [Sentry.txt](https://github.com/FlansMods/FlansMod/blob/71ba7ed/run/Flan/Modern%20Weapons%20Pack/aaguns/Sentry.txt)
- [R] Armour is content-pack items with `Defence` (fraction absorbed), speed, jump, knockback, night vision. Shipped values: 77 files 0.1, 3 files 0.15, 10 files 0.2, 6 files 0.4, 1 file 0.5 [C] — [ArmourType](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/teams/ArmourType.java), [armorFiles](https://github.com/FlansMods/FlansMod/tree/71ba7ed/run/Flan/Modern%20Weapons%20Pack/armorFiles)
- [R] Built-in gamemodes DM, TDM, CTF, Zombies, with team commands, voting and rank timers. Defaults: `explosions`, `bulletsEnabled`, `shellsEnabled`, `missilesEnabled`, `bombsEnabled`, `driveablesBreakBlocks`, `canBreakGlass`, `canBreakGuns`, `forceAdventureMode` all true — [TeamsManager](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/teams/TeamsManager.java), [GametypeTDM](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/teams/GametypeTDM.java)
- [R] Config includes a gun-enchantment module switch — [FlansMod.java](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/FlansMod.java)

**Just Enough Guns (original 1.20.1 copy)**
- [R] Head-shot multiplier 1.25; `improvedHitboxes` (ping) false; `enableGlassBreaking` true, `fragileBlockDrops` true, break chance 1.0 scaled down by hardness; unsilenced shots aggro mobs within 20 blocks; attachment types include barrel, stock and under-barrel — [Config](https://github.com/MigaMiDev/OLD-Just-Enough-Guns/blob/9e1b574/src/main/java/ttv/migami/jeg/Config.java), [IAttachment](https://github.com/MigaMiDev/OLD-Just-Enough-Guns/blob/9e1b574/src/main/java/ttv/migami/jeg/item/attachment/IAttachment.java)

**Just Enough Guns New (26.2)**
- [R] Hostile gunner variants across zombie, skeleton, piglin, pillager and phantom families, faction raids, vehicles with part damage, C4, claymores, drones, extended and drum magazines, bulletproof helmets and vests; a server choice of magazine feed or direct feed with an on-join notice — [wiki](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/docs/wiki/en-US.md)
- [R] Server settings: bullet block damage, headshot multiplier, hip-fire spread 0.0-5.0, gunner block placement and terrain-break tier 0-3, per-mob gunner growth profiles — [wiki](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/docs/wiki/en-US.md)
- [R] Headshot = hit point at or above eye height minus 0.20; multipliers by gun class and range: SMG 1.10-1.25, pistol 1.15-1.35, rifle 1.20-1.60, sniper 1.55-2.00, LMG 1.10-1.35, shotgun 1.05-1.20, heavy 1.0 — [GunHeadshotHelper](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/src/main/java/ttv/migami/jeg/gun/GunHeadshotHelper.java)

**Modular Warfare Shining (1.12.2)**
- [R] Head = hitbox name contains "head", else hit at or above eye height minus 0.15; headshot adds a flat `gunDamageHeadshotBonus`; damage then scales with entity penetration, block penetration (default falloff factor 0.8) and range — [FireManager](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/guns/manager/FireManager.java), [GunType](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/guns/GunType.java)
- [R] Plate: a separate extra inventory slot; only for players and only on body hits: `damage -= damage * defense * bulletproofFactor`; the plate loses 1 durability per damaging hit and vanishes when spent — [FireManager](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/guns/manager/FireManager.java), [ArmorType](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/armor/ArmorType.java)
- [R] Ammo can carry per-target effects (potion, fire, explosion, `banShield` 100-tick cooldown) — [FireManager](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/guns/manager/FireManager.java)
- [R] Config: `shot_break_glass` false, `serverShotVerification` true, `pipUpdateInterval` 1, `allowGunModifyGui` true, hitmarkers, kill feed, dynamic crosshair — [ModConfig](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/ModConfig.java)
- [S] Content-pack driven (guns, attachments, ammo, armour, backpacks); advertises a "Better HitBox" option — [Modrinth](https://modrinth.com/mod/modularwarfare-shining)

**PUBGMC (1.12.2)**
- [R] Vest/helmet levels multiply damage: L1 x0.7, L2 x0.6, L3 x0.45 (head and body); a worn-out body vest still gives x0.8; armour durability lost = damage x 5 x protected fraction — [ItemBulletproofArmor](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/items/equipment/ItemBulletproofArmor.java), [EntityBullet](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/entity/EntityBullet.java)
- [R] Headshot multiplier per class: pistol 2.1, shotgun 1.5, SMG 2.3, AR 2.35, LMG 2.1, DMR 2.35, sniper 2.5 (range 0-10) — [GlobalWeaponDamageConfig](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/config/common/GlobalWeaponDamageConfig.java)
- [R] Bullets act on glass; heal items (bandage, first aid, medkit, painkiller, adrenaline); gamemodes battle royale, FFA, domination, tournament; a gun-attack AI for bots — [EntityBullet](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/entity/EntityBullet.java), [games](https://github.com/Toma1O6/PUBGMC/tree/f8c341e/src/main/java/dev/toma/pubgmc/common/games)

**Vic's Point Blank (documentation site)**
- [R] Guns, attachments and ammo are JSON items. Attachments join guns by shared `groups`, and Blockbench connector bones (`_cb_scope`, `_cb_suppressor`, `_cb_grip`; `_ca_*` on the attachment); custom categories (stock, handguard, receiver) are allowed — [Attachments 1](https://pointblank-docs.pages.dev/attachments/attachments-1/), [Attachments 2](https://pointblank-docs.pages.dev/attachments/attachments-2/)
- [R] An attachment is a list of `features`: Recoil modifier (example grip 0.6, example suppressor 1.2, i.e. more recoil), MuzzleFlash, Aiming zoom, Reticle, PIP, Sound, PartVisibility, FireMode, Reload. Conditions include `hasAttachment`, `hasAttachmentGroup`, `selectedFireMode`, `allOf` — [Attachments 2](https://pointblank-docs.pages.dev/attachments/attachments-2/), [Sound](https://pointblank-docs.pages.dev/features/sounds/), [Part visibility](https://pointblank-docs.pages.dev/features/part-visibility/)
- [R] An underbarrel launcher is an extra fire mode with its own ammo and capacity (`grenade40mm`, 1 or 3 rounds) — [Fire modes](https://pointblank-docs.pages.dev/features/fire-modes/)
- [R] Scopes: a `reticle` or `scopepip` bone; PIP settings `overlayTexture`, `maskTexture`, `zoom`, `parallax`, `maxAngularOffset`, `altZoom` (screen zoom used when the player turns PIP off; the same JSON serves stencil scopes); whole-screen `scopeOverlay` is guns only — [Scopes](https://pointblank-docs.pages.dev/attachments/scopes/)
- [R] Gun fields include `damage`, `rpm`, `fireModes`, `pelletCount`, `pelletSpread`, `maxShootingDistance`, `sustainedRecoil` (caps, increments, `decayTime`), `rotations` (spinning part with rpm, acceleration, deceleration). Minigun example: 200 rounds, 2000 rpm, damage 6, 500 ms spin-up and 500 ms spin-down fields, `aimingEnabled` false, barrel spin 300 rpm — [Basic features](https://pointblank-docs.pages.dev/basic-features/), [Sustained recoil](https://pointblank-docs.pages.dev/sustained-recoil/), [Spinning parts](https://pointblank-docs.pages.dev/spinning-parts/), [Minigun](https://pointblank-docs.pages.dev/examples/minigun/)
- [R] Explosive weapons put the projectile (speed, gravity, model or sprite renderer, effects) and explosion (power, fire, sound) in the ammo JSON; crafting uses a Weapon Printer recipe type or vanilla recipes — [Rocket launchers](https://pointblank-docs.pages.dev/rocket-launchers/), [Crafting](https://pointblank-docs.pages.dev/crafting-recipes/)

**WeaponMechanics**
- [R] Projectiles are not entities: server maths and raytracing, with per-projectile gravity, drag, min/max speed, lifetime, range, size, pierce list for blocks and entities with speed multipliers, bounce and sticky — [projectile wiki](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/projectile/README.md), [through](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/projectile/through.md)
- [R] Shipped damage modifiers: -3% per armour point, projectile protection -8% and protection -4% per level, head +50%, arms -20%, legs -20%, feet -50% — [config.yml](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/config.yml). Wiki also offers min/max clamp, back-hit, movement, shield, entity and potion modifiers, and teams respected unless `Ignore_Teams` — [damage modifiers](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/damage/damage-modifiers.md)
- [R] Shipped AK-47: 10.2 damage, falloff -1.66/-3.32/-4.98 at 10/25/50, armour durability damage 3, 10 shots/s, mag 30, reload 57 ticks, spread 3.9 (x0.5 scoped or sneaking, x1.5 airborne), zoom 1.5, 15-tick delay after scoping, move speed -0.0181; HUD is an action bar with firearm state, ammo and reload bar — [AK_47.yml](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/weapons/assault_rifles/AK_47.yml)
- [R] Scope is zoom 1-10 with stacking levels, night vision option; the reticle overlay (a fake pumpkin) is in the paid cosmetics add-on — [scope wiki](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/scope.md)
- [R] Attachments are a separate add-on (WeaponMechanicsPlus) that is not currently sold; ArmorMechanics adds armour sets; MythicMobs can make mobs shoot (no reload or scope); WorldGuard flags block shooting, explosions, block damage and entity damage — [addons](https://cjcrafter.gitbook.io/weaponmechanics/addons)

**CrackShot**
- [R] Headshot module applies to projectiles with a flat `Bonus_Damage`; attachments are a second weapon (`Type: main` / `accessory`) switched by click (e.g. underbarrel launcher, knife); riot shields block when the user faces the threat, with options for ranged/melee, all directions, only while blocking, durability per hit; `Explosion_No_Grief`, radius capped at 20 (TNT = 4), friendly-fire checks; `Break_Blocks` whitelist/blacklist per projectile; respects WorldGuard, Factions, Towny — [guide](https://github.com/Shampaggon/CrackShot/wiki/The-Complete-Guide-to-CrackShot)

**QualityArmory**
- [R] Defaults: `FriendlyFireEnabled` false, `enableExplosionDamage` false, `DestructableMaterials` empty placeholder, `RegenDestructableBlocksAfter` -1, `armorEffectiveness` 1.0, `enableIgnoreArmorProtection` false, `Enable_Headshot_Instantkill` false, `Break-Block-Texture-If-Shot` true; `BlockBullets.door/halfslabs/leaves/water/glass` false — [QAMain](https://github.com/ZombieStriker/QualityArmory/blob/7b9bab7/src/main/java/me/zombie_striker/qg/QAMain.java), [config.yml](https://github.com/ZombieStriker/QualityArmory/blob/7b9bab7/src/main/resources/config.yml)
- [R] Bulletproof helmet items stop a bullet only if its height (with the next step along its velocity) falls in the item's min/max band; an item flag cancels headshots — [BulletProtectionUtil](https://github.com/ZombieStriker/QualityArmory/blob/7b9bab7/src/main/java/me/zombie_striker/qg/armor/BulletProtectionUtil.java)

**Musket Mod**
- [R] Bullets are entities. Headshot x1.3; PvP multiplier 1.0, mob multiplier 0.5; max distance 256; musket 16, pistol 12, blunderbuss 21 over 9 pellets; 20% of pillagers may spawn with a pistol, 5% of skeletons with a musket — [Config](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/Config.java)
- [R] Blocks: TNT ignites; only the `destroyed_by_bullets` tag (shipped: non-stained glass panes) breaks, with chance equal to remaining bullet energy (1.5/pellets for shot) — [BulletEntity](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/BulletEntity.java)
- [R] Skeleton gun goal: attack radius 15, spread 2 on Hard, 6 otherwise — [AbstractSkeletonMixin](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/mixin/AbstractSkeletonMixin.java)

**Create Big Cannons**
- [R] Autocannon fire rate has 15 redstone steps from 10 to 300 rpm (firing cooldown 120 down to 4 ticks) — [breech](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/java/rbasamoyai/createbigcannons/cannons/autocannon/breech/AbstractAutocannonBreechBlockEntity.java). AP autocannon round: entity damage 14, penetration 2, deflection 0.7, gravity -0.025, drag 0.01; machine-gun bullet 8 and 1; both ignore invulnerability frames — [ap_autocannon.json](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/resources/data/createbigcannons/munition_properties/projectiles/ap_autocannon.json), [machine_gun_bullet.json](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/resources/data/createbigcannons/munition_properties/projectiles/machine_gun_bullet.json)
- [R] Mount elevation and depression come from data-pack mount properties; ammo boxes hold 16 autocannon or 64 MG rounds; `damageRestriction` default ALL_DAMAGE (other values: no explosive damage, no damage); block armour is data-driven with an inspection tool item — [mount contraption](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/java/rbasamoyai/createbigcannons/cannon_control/contraption/AbstractMountedCannonContraption.java), [CBCCfgMunitions](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/java/rbasamoyai/createbigcannons/config/CBCCfgMunitions.java)
- [R] Page: "mostly meant as a mod for multiplayer PvP servers"; 8,670,377 Modrinth downloads — [Modrinth](https://modrinth.com/mod/create-big-cannons)

**Immersive Engineering**
- [R] Revolver cartridges are data-registered bullet types: Casull 10, armour-piercing 10 (its own damage source), buckshot 10 pellets x 2 (15% chance to disable a raised shield), HE (explosion power 2, arcing, mob-griefing rule applies), silver (x1.5 on undead), dragon's breath, homing, wolfpack, potion, flare — [IEBullets](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/items/bullets/IEBullets.java), [IEServerConfig](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/config/IEServerConfig.java)
- [R] Railgun: 800 FE per shot; rods iron 16, aluminium 10, steel 24, netherite 30 damage; any item can be registered as a projectile — [RailgunProjectiles](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/items/RailgunProjectiles.java). Chemthrower drinks 10 mB per tick.
- [R] Turrets are block entities: gun turret range 16, chemthrower turret range 8; 64 FE/t to watch plus 32 FE/t firing — [TurretBlockEntity](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/blocks/metal/TurretBlockEntity.java), [TurretGunBlockEntity](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/blocks/metal/TurretGunBlockEntity.java)

**Tetra, Recruits, guard add-ons**
- [R] Tetra ranged items are module slots; a bow riser sight adds zoom 6 or 12, a stabilizer adds velocity 15-20, each costing 1 "integrity" — [sights.json](https://github.com/mickelus/tetra/blob/d212377/src/main/resources/data/tetra/modules/bow/sights.json), [stabilizer.json](https://github.com/mickelus/tetra/blob/d212377/src/main/resources/data/tetra/modules/bow/stabilizer.json)
- [R] Villager Recruits arm soldiers with Musket Mod guns through a small reflection adapter (cooldown, load time, move-speed factor per weapon) and can crew a ballista that takes 100 ticks to wind; `RangedRecruitsNeedArrowsToShoot` false by default — [compat](https://github.com/talhanation/recruits/tree/899874a/src/main/java/com/talhanation/recruits/compat), [config](https://github.com/talhanation/recruits/blob/899874a/src/main/java/com/talhanation/recruits/config/RecruitsServerConfig.java)
- [R] TacZ Guard Compat: guards spawn armed at 30%, engage at 15 blocks, strafe away from close targets, check friendly fire, reload without consuming ammo, drop gun and ammo — [Modrinth](https://modrinth.com/mod/guards-gun), [source](https://github.com/wangmou1406/tacz-guard-compat)
- [R] TACZ NPCs (224,033 downloads): armed NPCs with factions and JSON loadouts — [Modrinth](https://modrinth.com/mod/tacz-npcs)

### Inferences
- Point Blank's `features` + `condition` model covers every Nublar part (part visibility, sound swap, recoil change, extra fire mode) with one mechanism. A Java record list would give the same result without a JSON language.
- Techguns and CBC show that hardness/penetration numbers can live on the gun or round; no armour mod read here computes per-limb armour beyond head versus torso.

### Gaps
- Not read: original Timeless and Classics source (no public repo found), "Additional Guns", other CGM forks, GunsRPG (clone refused), Vic's Modern Warfare 1.12.2, Create: Armory / Create Gunsmithing internals ([source exists](https://github.com/Jetug/CreateGunMod), not read), Mekanism weapons, Apotheosis affix interplay with guns, Cataclysm, MCA soldiers, ModularWarfare upstream, Old Guns code (its page lists guns and magazine-loading by right-click only), Shoot/minigame plugins, datapack-only guns other than a blowgun.
- HUD details of Techguns, Flan's and Modular Warfare were not read. No mod read publishes measured performance numbers; performance notes are limited to WeaponMechanics' explosion article (below).
- Point Blank has no public source; its network, hit validation and block damage are still unknown.

## 2. How do mods implement a deployable or mounted gun with a shield, and which is simplest and cheapest?

### Takeaway
No mod read ships a player-manned machine gun with a solid plate as one tidy feature. The parts exist separately: Flan's deployable gun entity (no shield), Flan's shield hitbox on a held gun, Superb Warfare's shield as an angle test on the gun item, and vehicle or turret entities with health. The cheapest combination is a light entity with clamped angles plus one directional or plane test for the plate.

### Cited Findings
- [R] Flan's deployable: the gun item turns into a small entity; ammo slot, reload timer, yaw/pitch clamp; no shield or health — [EntityMG](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/EntityMG.java)
- [R] Flan's held shield: an extra hitbox in the ray test with an absorption value — [PlayerSnapshot](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/PlayerSnapshot.java), [PlayerHitbox](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/guns/raytracing/PlayerHitbox.java)
- [R] Superb Warfare gun shields are attachments with numbers. Standard (upper rail): durability 50, resist 100%, cover angle 60, recharge 10/s after 60 ticks, 40-tick lockout when broken, overflow 0.8, 50 energy per point, ADS time x1.2, weight +0.5. Handgun: 30, 100%, 45, 6/s, 80, 30, 0.5, 40 energy, ADS x1.15. Heavy "hyperion": 400, 80%, 75, 50/s, 60, 40, 0.0, ADS x1.25 — [standard](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/attachments/standard_gun_shield.json), [handgun](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/attachments/handgun_shield.json), [hyperion](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/attachments/hyperion_shield_module.json)
- [R] The shield counts only while aiming or while the gun is deployed (braced); it blocks projectiles and gun damage, never explosions; cover = dot product of the view vector and the direction to the bullet's closest point against the cosine of the cover angle — [ShieldHandler](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/event/ShieldHandler.kt), [ShieldRuntime](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/event/ShieldRuntime.kt)
- [R] Superb Warfare emplacements are data-defined vehicle entities with oriented boxes, health, turret yaw/pitch bones, turn speed, pitch range, damage modifiers and a deployer item. Mortar: health 40, shell 60 + 100 explosion radius 8, pitch 20-89, turn 10. TOW: health 60, pitch ±40, turn 6, all damage x0.75. Pickup .50 gun: vehicle health 175, gunner pitch -45 to 85, 450 rpm, damage 40, `BypassesArmor` 0.6, heat 2.4 per shot with natural cooldown 1 — [mortar](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/vehicles/mortar.json), [tow](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/vehicles/tow.json), [HMG](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/vehicles/sodayo_pick_up_hmg.json), [MortarDeployerItem](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/item/misc/MortarDeployerItem.kt)
- [R] Techguns and Immersive Engineering turrets are block entities (auto-aim); Techguns adds an armour-plate slot and repair time — [TurretTileEnt](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/tileentities/TurretTileEnt.java), [IE turret](https://github.com/BluSunrize/ImmersiveEngineering/blob/75a27f0/src/main/java/blusunrize/immersiveengineering/common/blocks/metal/TurretBlockEntity.java)
- [R] CrackShot riot shield: no geometry, only "facing the attacker" (or all directions) with durability — [guide](https://github.com/Shampaggon/CrackShot/wiki/The-Complete-Guide-to-CrackShot)

### Inferences
- [I] Cost per incoming shot: cone test (one dot product) < one ray/rectangle test < full oriented-box model. All are negligible at server-ray scale; the expensive parts are extra entities ticking and syncing, not the test.
- [I] A cone test can block a shot that visibly passed beside the plate; a rectangle test matches what the player sees.
- [C] The Nublar M134 plate, 14 x 17 model units, is 0.875 x 1.06 blocks at 1/16 scale.

### Gaps
- Flan's vehicle-mounted guns, Immersive Vehicles mounts and SBW's OBB damage code were not read. Whether SBW's HMG pickup gunner is physically covered by the turret box was not verified. `coverCos()` was not read, so whether "cover angle" is half or full angle is unknown.
- CBC's numeric mount elevation limits were not read.

## 3. What armour-versus-bullet systems exist beyond a flat armour-ignore share, and how do players receive them?

### Takeaway
Five patterns: penetration points subtracted from armour points (Techguns); rating-versus-AP with separate blocked and penetrated multipliers (JEG New); tiered damage multipliers on vests (PUBGMC); a plate that is a consumable damage pool or percentage in its own slot (Superb Warfare, Modular Warfare); and height-band or cone protection (QualityArmory, shields). Players get them as craftable or loot armour, inserted plates, or content-pack items.

### Cited Findings
- [R] JEG New AP values: handmade shell 0.6, shotgun 1, pistol 2, mid rounds 3, rifle 4, sonic 7, rocket direct 10, autocannon 6.5; per-gun overrides (bolt action 5.8, minigun 3.0) and multipliers (combat pistol 2.6, combat rifle 1.24, burst 0.9, LMG 1.1) — [BallisticProtection](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/src/main/java/ttv/migami/jeg/gun/BallisticProtection.java). The older [design doc](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/BALLISTIC_PROTECTION_SYSTEM_DESIGN.md) gives combat pistol 0.75 and rifle 0.70; the code differs.
- [R] Tiers (rating, multiplier when blocked, when penetrated): I 2.10/0.30/0.85, II 3.10/0.25/0.80, III 3.60/0.22/0.76, IV 4.10/0.18/0.70, V 5.20/0.15/0.64, VI 6.20/0.12/0.58 — [BulletproofArmorItem](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/src/main/java/ttv/migami/jeg/item/BulletproofArmorItem.java)
- [R] JEG New formula: blocked = damage x clamp(AP/rating, 0.05, 0.95) x blocked multiplier; penetrated = damage x min(clamp(AP/rating, 1, 1.5) x penetrated multiplier, 0.95). Helmet rating x0.8. Durability loss rises with AP pressure, clamped 1-40 — [BallisticProtection](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/src/main/java/ttv/migami/jeg/gun/BallisticProtection.java). Helmet covers head hits, vest the other protected body hits — [wiki](https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/docs/wiki/en-US.md)
- [R] Superb Warfare plate pool: an Armor Plate item held for 20 ticks adds 15 points to the worn chest piece; capacity levels 1 (any armour), 2 (military), 3 (heavy) = 15/30/45 points; incoming damage is taken from the pool first — [ArmorPlateItem](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/item/misc/ArmorPlateItem.kt), [MiscConfig](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server/MiscConfig.kt), [LivingEventHandler](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/event/LivingEventHandler.kt)
- [R] Superb Warfare also has a `BULLET_RESISTANCE` attribute: up to -80% on projectile damage, -20% on the "absolute" part — [LivingEventHandler](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/event/LivingEventHandler.kt)
- [R] Modular Warfare plate slot, percentage, body only, durability per hit — [FireManager](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/common/guns/manager/FireManager.java)
- [R] PUBGMC L1/L2/L3 x0.7/0.6/0.45 — [ItemBulletproofArmor](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/items/equipment/ItemBulletproofArmor.java)
- [R] Techguns: penetration minus toughness, per damage type armour values — [DamageSystem](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/damagesystem/DamageSystem.java)
- [R] Zero Contact (TACZ add-on, 161,219 downloads): front and rear plates, helmets, carriers in Curios slots; plates wear, pass blunt trauma, can be penetrated or ricochet; repair kits — [Modrinth](https://modrinth.com/mod/zerocontact), [source](https://github.com/TuDouNi92/ZeroContact) (numbers not read)
- [R] WeaponMechanics: percent per armour point and per enchantment level, plus per-shot armour durability damage — [config.yml](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/config.yml), [damage wiki](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/damage/README.md)

### Inferences
- [I] Pool and slot-plate designs stack on top of vanilla armour, so an enchanted netherite target gets tankier, against the lead's balance rule. A penetration value that subtracts from vanilla armour points (Techguns) or a percentage of vanilla reductions bypassed keeps one armour system.
- [I] Any system that only recognises its own armour (JEG New, PUBGMC) does nothing for vanilla netherite; it cannot alone meet the "no armour to netherite" requirement.

### Gaps
- Zero Contact numbers not read. Techguns armour point totals per set were not tabulated. No player survey on armour-system preference was found.

## 4. What block-damage and block-regeneration settings ship by default?

### Takeaway
Conservative shooters' default is: bullets break only fragile blocks (glass) or nothing; explosions often do break blocks. Regeneration ships in WeaponMechanics' example weapons (start after 15 s, a few blocks every quarter second).

### Cited Findings

| Project | Bullet block damage default | Explosion block damage default | Regeneration | Source |
| --- | --- | --- | --- | --- |
| Superb Warfare | `allow_projectile_destroy_blocks` false | `explosion_destroy` true, extra effect true | none found | [ProjectileConfig](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server/ProjectileConfig.kt), [ExplosionConfig](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/config/server/ExplosionConfig.kt) |
| Flan's | glass on (`canBreakGlass` true) | on | none found | [TeamsManager](https://github.com/FlansMods/FlansMod/blob/71ba7ed/src/main/java/com/flansmod/common/teams/TeamsManager.java) |
| JEG (original) | glass on, drops on, chance 1.0 scaled by hardness | on | none | [Config](https://github.com/MigaMiDev/OLD-Just-Enough-Guns/blob/9e1b574/src/main/java/ttv/migami/jeg/Config.java) |
| Musket Mod | glass panes only (tag) | TNT only | none | [tag folder](https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/resources/data/musketmod/tags) |
| Modular Warfare Shining | `shot_break_glass` false | not read | none | [ModConfig](https://github.com/mchhui/MWF-SHINING/blob/3e849d4/src/main/java/com/modularwarfare/ModConfig.java) |
| Techguns | per-player safe mode toggle | factor 0.25-0.5 when unsafe | none | [GenericGun](https://github.com/pWn3d1337/Techguns2/blob/5c95a5b/src/main/java/techguns/items/guns/GenericGun.java) |
| Create Big Cannons | cannon projectiles break blocks | `damageRestriction` ALL_DAMAGE | none | [CBCCfgMunitions](https://github.com/rbasamoyai/CreateBigCannons/blob/ee4b636/src/main/java/rbasamoyai/createbigcannons/config/CBCCfgMunitions.java) |
| QualityArmory | empty destructible list | explosion damage off | -1 (off) | [QAMain](https://github.com/ZombieStriker/QualityArmory/blob/7b9bab7/src/main/java/me/zombie_striker/qg/QAMain.java) |
| WeaponMechanics (Semtex) | per weapon | BREAK; bedrock, obsidian, water, lava cancelled; 40% falling blocks | start 300 ticks, 5 blocks every 5 ticks | [Semtex.yml](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/weapons/explosives/Semtex.yml) |
| WeaponMechanics (RPG-7) | per weapon | sphere radius 5.6, distance exposure, 75% falling | start 300, 3 every 5 | [RPG_7.yml](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/weapons/rocket_launchers/RPG_7.yml) |

All [R].
- [R] WeaponMechanics block modes: CANCEL, CRACK (show damage, never break), BREAK after N hits, with a replacement "mask" block; regeneration can dupe items if drops are on and can break redstone and hopper builds — [block damage](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/explosion/block-damage.md), [explosion](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/weapon-modules/explosion/README.md)
- [R] Its lag advice: falling blocks are costly (set 0%), lower explosion rays from 16 (1,536 rays), use sphere shape and optimized or distance exposure — [optimizing explosions](https://github.com/WeaponMechanics/WeaponMechanicsWiki/blob/dee6676/articles/optimizing-explosions.md)

### Inferences
- [C] Semtex-style regeneration restores 20 blocks a second; a 100-block hole starts healing at 15 s and is whole about 5 s later.

### Gaps
- Claim-mod event behaviour was not tested. CrackShot's shipped explosive defaults beyond one sample (`Explosion_No_Grief: true`, radius 5, [Default weapons](https://github.com/Shampaggon/CrackShot/wiki/Default-Weapons)) were not tabulated.

## 5. How do creature mods do darts, nets and cages?

### Takeaway
Most use a single fixed sleep timer (30 s to 100 s). JS More is the strongest model found: delayed, stacking, size-scaled doses, near-zero damage, and a transport box that consumes anesthetic, water and food.

### Cited Findings
- [R] JS More (Jurassic Saga add-on): crossbow holds 6 darts, 10-tick fire cooldown; a dart deals at most 1 damage and never kills — [crossbow](https://github.com/PalosJ/JS-More/blob/e479202/src/main/java/com/palos/jsmore/server/item/AnestheticCrossbowItem.java), [dart](https://github.com/PalosJ/JS-More/blob/e479202/src/main/java/com/palos/jsmore/server/entity/projectile/AnestheticDartEntity.java), [README](https://github.com/PalosJ/JS-More/blob/e479202/README.md)
- [R] Onset delay 100 to 300 ticks by size (`100 + clamp((major dimension - 0.35)/5, 0, 1) * 200`), shortened 40 ticks per dose already pending; base duration 2,400 ticks (120 s), scaled by diet/type (herbivore 1.25, aquatic 1.10, avian 1.05, carnivore 1.00, omnivore 0.95) — [AnestheticStateService](https://github.com/PalosJ/JS-More/blob/e479202/src/main/java/com/palos/jsmore/server/system/anesthetic/AnestheticStateService.java)
- [R] Capture box 2 x 4 footprint, 2 high, durability 500; holds up to 20 water and food units and 40 anesthetic; auto-injects below 1,200 ticks left, at most 4 pending doses; a failed transport forces the animal out nearby; settles while unloaded by elapsed game time without loading chunks — [capture service](https://github.com/PalosJ/JS-More/blob/e479202/src/main/java/com/palos/jsmore/server/system/capture/DinosaurCaptureService.java), [supplies](https://github.com/PalosJ/JS-More/blob/e479202/src/main/java/com/palos/jsmore/server/system/capture/DinosaurCaptureSupplies.java), [README](https://github.com/PalosJ/JS-More/blob/e479202/README.md). Goggles show anesthetic time and supplies.
- [R] JurassiCraft: dart gun holds up to 12 darts, speed 2.5, inaccuracy 0.5; tranquilizer dart = 2,000 ticks (100 s); poison dart 2,000 ticks of poison; "executioner" dart kills after 200 ticks; potion-tipped darts — [DartGun](https://github.com/JurassiCraftTeam/JurassiCraft/blob/f7b194e/src/main/java/org/jurassicraft/server/item/DartGun.java), [ItemHandler](https://github.com/JurassiCraftTeam/JurassiCraft/blob/f7b194e/src/main/java/org/jurassicraft/server/item/ItemHandler.java), [TranquilizerDartEntity](https://github.com/JurassiCraftTeam/JurassiCraft/blob/f7b194e/src/main/java/org/jurassicraft/server/entity/TranquilizerDartEntity.java)
- [R] ZAWA: tranquilizer gun loads like a crossbow, stuns one minute, 1,028 uses, 4 darts per craft; capture net for up to medium animals, 2 damage, 4 uses; net launcher with one-shot slingshot nets; capture cage for any size snaps shut when stepped into, no damage, released animals are awake; seine net for aquatic animals — [wiki](https://github.com/ZAWA-Evolved/ZAWA/wiki/Animal-capture)
- [R] Blowgun datapack: tranquilizer darts deal no damage, 30 s (10 s on players) — [Modrinth](https://modrinth.com/datapack/blowgun)
- [R] Untamed Wilds cage: any non-player mob that enters an unlocked cage is stored — [CageBlock](https://github.com/RayTrace082/untamedwilds/blob/4891218/src/main/java/untamedwilds/block/CageBlock.java)
- [R] Cobblemon capture: `(3*maxHP - 2*HP) * catchRate * ballBonus / (3*maxHP)`, x2.5 asleep or frozen, x1.5 other status; then 4 shake checks with probability `65536/(255/x)^0.1875` — [CobblemonCaptureCalculator](https://gitlab.com/cable-mc/cobblemon/-/blob/efd5cfa1/common/src/main/kotlin/com/cobblemon/mod/common/pokeball/catching/calculators/CobblemonCaptureCalculator.kt)
- [S] Jurassic Evolution lists a dart gun with sleeping, nausea and other darts — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/jurassic-evolution/install)

### Inferences
- [I] JS More's onset delay plus stacking gives the hunt tension without a HUD meter; its per-pending-dose speed-up rewards follow-up darts. It has no overdose harm, which Nublar already decided to add.

### Gaps
- Not read: Jurassic World Reborn (no source found), Fossils and Archeology Revival, Prehistoric Nature, ARKCraft (clone refused), Naturalist (no source link), Mowzie's Mobs (clone refused; its page showed no net gun in the lines searched), Alex's Mobs/Caves (file names only, no capture tool identified). ARK torpor numbers found were unverified user comments and are not used.

## 6. Which features drew the most praise in their own pages, wikis or trackers?

### Takeaway
Author pages lead with animation quality, big weapons and vehicles, and no-code content packs; download counts favour content-pack platforms and vehicle/war mods. This is self-description, not measured player praise.

### Cited Findings
- [R] Superb Warfare (3,570,572 downloads) leads with per-gun animations, artillery, drivable armour and a perk system — [Modrinth](https://modrinth.com/mod/superb-warfare)
- [R] Point Blank (1,984,995) leads with adding a gun with no code "in as fast as 10 minutes", fire modes and reload/inspect/draw animations — [Modrinth](https://modrinth.com/mod/vics-point-blank)
- [R] Create Big Cannons (8,670,377) leads with multiblock guns, ammunition variety, PvP server use and configuration — [Modrinth](https://modrinth.com/mod/create-big-cannons)
- [R] Musket Mod (568,578) is a small kit that pillagers and skeletons also use — [Modrinth](https://modrinth.com/mod/musket-mod)
- [R] Zero Contact (161,219) leads with armour that is "no longer just a flat damage modifier" and ammo roles — [Modrinth](https://modrinth.com/mod/zerocontact)

### Inferences
- [I] Across pages the repeated selling points are: animation and sound feel, data-driven extensibility, mobs that fight back with guns, and armour/ammo with tactical choice.

### Gaps
- GitHub issue trackers were not ranked: the GitHub API returned "access to this repository is not enabled for this session" and was not worked around. No player quotes were collected.

## Proposals for Project Nublar (not findings)

1. M134 shield (mounted): test each server shot ray against the plate as a thin oriented rectangle (0.875 x 1.06 blocks) that turns with the gun's yaw, before testing the gunner. Bullets that hit it stop. One ray/rectangle test, no extra entity, and it matches the picture.
2. M134 shield (carried): the same rectangle in front of the holder, active only while firing or braced (Superb Warfare's "raised" rule). Explosions pass. Optional server config for a plate durability pool.
3. Mounted form: one light entity (mortar/Flan's style) with ammo, heat, yaw/pitch clamps and health; start values to test: traverse ±45 to ±60, up 20-40, down 20-30. A punch or damage breaks it back to the item.
4. Armour: keep vanilla armour as the only armour system; give each gun or dart a pierce value against vanilla points (Techguns pattern). Do not add plate pools on top of netherite. Any new plate or vest should wait for the lead.
5. Blocks: bullets break only a data tag (glass, panes, fences as decided), with a server switch; rockets get a separate switch and optional regeneration (start 300 ticks, 3-5 blocks per 5 ticks).
6. Darts: onset delay scaled by body size, shortened by each further dose (JS More), plus the decided sleep meter and overdose.
7. Parts with effects: a small feature list per attachment (recoil, sound, flash, zoom, extra fire mode, shield) as Point Blank does, in Java records unless packs are wanted.
