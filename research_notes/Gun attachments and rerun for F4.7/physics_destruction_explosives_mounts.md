# Gun physics: destruction, penetration, explosives, hit reactions, mounts, projectiles

Tags: [read] = page or source file read; [search] = search-result summary only (verify before relying); [inf] = my inference.
"MC 26.2 src" = decompiled Minecraft 26.2 sources read through the minecraft-modding source tool (no public URL; class names given). Research date 2026-12-25.

## 1. What block-damage rule set makes shooting fences and walls fun without griefing or lag? (numbers from games and mods)

### Takeaway
Games split damage into tiers: small arms break light things (glass, soft walls), explosives break or weaken structure, and a top tier is immune. Gun mods default to glass only for bullets, with a hardness cap and a config switch for explosions.

### Cited Findings

Minecraft gun mods
- TACZ (current HEAD, Forge-line source): bullets destroy only listed blocks (default `#forge:glass`, `#forge:glass_panes`), with no drops; hardness cap `DestroyBlockHardnessThreshold` = 1.0; negative hardness never destroyed; `DestroyGlass`=true; `ExplosiveAmmoDestroysBlock`=true; `ExplosiveAmmoFire`=false; `IgniteBlock`=true; `PassThroughBlocks` empty by default; bullet speed multiplier 2.0 — [TACZ AmmoConfig.java](https://raw.githubusercontent.com/MCModderAnchor/TACZ/HEAD/src/main/java/com/tacz/guns/config/common/AmmoConfig.java) [read]
- MrCrayfish's Gun Mod: `enableGlassBreaking`=true, `fragileBlockBreakChance`=1.0 (scaled down by hardness), `fragileBlockDrops`=true, `enableBlockRemovalOnExplosions`=true, `ignoreLeaves`=true (bullets pass leaves), missile and grenade explosion radius 5.0, `growBoundingBoxAmount`=0.3, bullet `knockbackStrength`=0.15, optional ping-aware hitboxes off — [Config.java](https://raw.githubusercontent.com/MrCrayfish/MrCrayfishGunMod/HEAD/src/main/java/com/mrcrayfish/guns/Config.java) [read]
- Superb Warfare: block destruction by explosions is `explosion_destroy` in `serverconfig/superbwarfare-server.toml` (command `/sbw config explosionDestroy`), on by default since 0.7.0 — [Modrinth page/changelog](https://modrinth.com/mod/superb-warfare) [search]
- Block Durability (add-on, works with TaCZ): RPG/HE/artillery do distance-attenuated durability damage to whitelisted blocks — [Modrinth](https://modrinth.com/mod/block-durability) [search]
- TaCZ Tweaks adds data-pack-driven block piercing — [Modrinth](https://modrinth.com/mod/tacz-tweaks) [search]
- CBC Terminal Ballistics (NeoForge 1.21.1 add-on): penetration from projectile mass, velocity, calibre, impact angle and block hardness/toughness/ductility, block values by data pack — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/cbc-terminal-ballistics) [search]

Games
- Battlefield 6 (pre-alpha Labs post, April 2025): explosion damage weakens a wall, then bullets can finish it; stages are visual damage, persistent damage, breakdown; rubble stays as cover; different materials need different firepower — [EA](https://www.ea.com/en/games/battlefield/battlefield-6/news/battlefield-labs-destruction) [read]
- BF6: whole walls need C4 or launcher rounds; sledgehammer does light demolition — [GamesRadar](https://www.gamesradar.com/games/battlefield/battlefield-6-destruction/) [search]. Some stairs/upper floors and landmarks are indestructible for orientation — [Tribune](https://tribune.com.pk/story/2567556/battlefield-6-developers-explain-why-full-destruction-isnt-possible) [search]
- Rainbow Six Siege: soft walls take holes from bullets and melee; close shotgun blasts destroy wooden studs; reinforced surfaces open only to hard-breach gadgets; concrete is unbreakable — [R6 wiki Destruction](https://rainbowsix.fandom.com/wiki/Destruction) [search]
- Siege explosions: damage rays and the Realblast destruction range are computed separately; blockers (metal barricades, castle walls) stop damage; Y5S1 reduces damage by the number of destructibles a ray crosses — [Ubisoft dev blog](https://www.ubisoft.com/en-au/game/rainbow-six/siege/news-updates/1QkezaGoRkDWqcQ6duGvtk/dev-blog-explosions-shrapnel-in-y5s1) [read]
- Teardown: guns and shotgun break wood, metal, brick, concrete; only level-geometry material is indestructible — [Teardown wiki Shotgun](https://teardown.fandom.com/wiki/Shotgun) [search]. No structural stress simulation, chosen for predictability — [SE Daily transcript](https://softwareengineeringdaily.com/wp-content/uploads/2024/12/SED1772-Teardown.txt) [search]
- Fortnite wall HP (start/max): wood 90/150, stone 99/300, metal 110/500; patch-dependent and sources conflict — [GameRevolution](https://www.gamerevolution.com/guides/410337-fortnite-building-nerf-new-material-health-pickaxe-damage-other-changes) [search; attribution of the exact table among results uncertain]
- Rust wall HP: wood 250, stone 500, sheet metal 1000, armored 2000 — [gameserverkings raid chart](https://www.gameserverkings.com/knowledge-base/rust/rust-raid-chart/) [search]. Explosive 5.56 rounds per wall: wood 48, stone 182, metal 406, armored 798 — [Facepunch wiki](https://wiki.facepunch.com/rust/item/ammo.rifle.explosive) [search]. About 8 C4 for armored; rocket counts conflict between sites [search]
- 7 Days to Die block HP: wood frame 50 — [wiki.gg](https://7daystodie.wiki.gg/wiki/Wood_Frame); cobblestone 1500 — [wiki.gg](https://7daystodie.wiki.gg/wiki/Cobblestone); wood 500, concrete 5000, steel 10000 — [guide](https://xgamingserver.com/blog/7-days-to-die-base-building-guide/) [all search]. Weapons carry a separate block-damage stat (e.g. auto shotgun 54-80, steel sledge 85) — [wiki.gg Weapons](https://7daystodie.wiki.gg/wiki/Weapons) [search]
- Unturned: barricades take 100% damage (low armor tier) or 50% (metal); per-asset `Proof_Explosion` — [Unturned docs](https://unturned-docs.readthedocs.io/en/latest/items/barricade-asset.html) [search]

Protection
- WorldGuard: mods acting through fake players bypass protection by default, and non-Bukkit mod effects and projectiles are poorly covered — [WorldGuard docs](https://worldguard.readthedocs.io/en/latest/regions/scope/) [search]

### Inferences
- "Block HP + per-weapon block damage + material class multiplier + immune tier" is the common pattern (Rust, 7DTD, Fortnite, Unturned, BF6).
- For a park, the fun targets are glass, leaves, planks and park fences. Containment fences are also the griefing and dinosaur-escape risk, so they need their own HP values, not vanilla hardness.
- A gun mod cannot rely on claim mods to notice bullet damage; it should attribute the break to the real shooter and ask the protection hook before changing a block.

### Gaps
- Siege hole diameter per calibre: no public numbers found (developer declined to detail it in a [PC Gamer interview](https://www.pcgamer.com/uk/rainbow-six-siege-interview-how-destruction-works-moddability-hostage-design/2) [search]).
- Point Blank, Flan's, Techguns block-damage defaults; OpenSpades/Ace of Spades block HP: nothing reliable found.
- NeoForge/Fabric break-event and claim-mod behaviour for projectile or raycast breaks: not researched to a source; check in code.
- Current Fortnite weapon structure-damage table: not obtained.

## 2. Vanilla Minecraft's real constants (hardness, blast resistance, explosion maths, projectile gravity and drag)

### Takeaway
All values below are from MC 26.2 sources. Two traps for guns: the 10-tick damage cooldown swallows automatic fire, and explosion exposure raycasts scale with target volume, which is expensive on large dinosaurs.

### Cited Findings

Block strength (destroy time / blast resistance; one number = both), MC 26.2 src `Blocks` [read]
- Glass, glass pane, tinted and stained glass 0.3; leaves 0.2; wool 0.8; ice, sand, dirt 0.5; grass block 0.6; snow block 0.2
- Terracotta 1.25/4.2; bookshelf 1.5; concrete 1.8 (resistance only 1.8, below planks)
- Logs 2.0; planks and wooden fence 2.0/3.0; wooden door 3.0
- Stone and stone bricks 1.5/6; cobblestone and bricks 2/6; deepslate 3/6
- Iron bars, iron chain, copper bars, iron block 5/6; iron door 5; cobweb 4
- Obsidian 50/1200; reinforced deepslate 55/1200; bedrock -1/3600000; TNT, short grass, torch 0 (instabreak); decorated pot 0/0

Explosion, MC 26.2 src `ServerExplosion`, `ExplosionDamageCalculator`, `ServerLevel.explode` [read]
- Block pass: 1352 rays (surface of a 16x16x16 grid); ray power = radius x (0.7 to 1.3); step 0.3 blocks; each step loses 0.225, plus (resistance + 0.3) x 0.3 when in a non-air block or fluid. Destroyed positions go in a set, are shuffled, then processed; drops merge to stacks of up to 16.
- Entity pass: reach = 2 x radius; p = (1 - dist/(2r)) x exposure; damage = (p^2 + p)/2 x 7 x 2r + 1. `dist` is measured to the entity position (feet), not nearest hitbox point. TNT radius 4 therefore peaks at 57; radius 2 at 29; radius 3 at 43.
- Exposure = fraction of unobstructed raycasts from a sample grid over the bounding box; sample spacing 1/(2 x size + 1) per axis.
- Explosion knockback = direction x (1 - dist/(2r)) x exposure x multiplier x (1 - `explosion_knockback_resistance`).
- Block interaction: `NONE`=keep; `BLOCK`, `TNT`, `MOB` = destroy, with or without drop decay by gamerule; `MOB` keeps blocks if `mob_griefing` is false; `TRIGGER` only triggers blocks. A custom `ExplosionDamageCalculator` can override resistance, which blocks explode, entity damage and knockback.
- Explosion packet goes to players within 64 blocks.
- Wind charge: radius 1.2, `TRIGGER` (breaks nothing), player wind charge knockback multiplier 1.22.

Game rules, MC 26.2 src `GameRules` [read] (26.2 uses snake_case names)
- `mob_griefing`=true, `tnt_explodes`=true, `projectiles_can_break_blocks`=true, `block_explosion_drop_decay`=true, `mob_explosion_drop_decay`=true, `tnt_explosion_drop_decay`=false, `pvp`=true, `block_drops`=true, `max_block_modifications`=32768

Break overlay, MC 26.2 src `ServerLevel` / `ClientLevel.destroyBlockProgress` [read]
- Stages 0-9; any other value removes it. Server sends only to players within 32 blocks, excluding the player whose entity id equals the breaker id. The client keeps one crack per breaker id, so each damaged block needs its own id.

Damage and knockback, MC 26.2 src `LivingEntity` [read]
- A full hit sets `invulnerableTime`=20. While it is above 10, a new hit deals only the amount above the last hit (or nothing), unless the damage type is tagged `bypasses_cooldown`.
- Default knockback per full hit is 0.4 unless the type is tagged `no_knockback`; `no_impact` also exists. `knockback()`: power x (1 - `knockback_resistance`); horizontal velocity = old/2 - direction x power; if on ground, vertical = min(0.4, old/2 + power). `DEATH_DURATION` = 20 ticks.

Projectiles, MC 26.2 src [read] (blocks per tick; 1 tick = 0.05 s)

| Kind | Gravity /tick | Drag (air / water) | Launch speed |
|---|---|---|---|
| Arrow (`AbstractArrow`) | 0.05 | 0.99 / 0.6 | bow 3.0 full draw, crossbow 3.15 |
| Trident | 0.05 | 0.99 / 0.99 | 2.5 |
| Snowball, egg, pearl (`ThrowableProjectile`) | 0.03 | 0.99 / 0.8 | 1.5 |
| Potion / XP bottle / llama spit | 0.05 / 0.07 / 0.06 | 0.99 | potion 0.5 |
| Item, primed TNT, falling block | 0.04 | - | - |
| Fireball (`AbstractHurtingProjectile`) | 0 | 0.95 / 0.8, accel +0.1 per tick | - |
| Wind charge | 0 | 1.0, accel 0 | 1.5 |
| Crossbow firework | straight | - | 1.6 |

- Firework damage: 5 + 2 x explosions, within 5 blocks, x sqrt((5 - d)/5), needs line of sight (`FireworkRocketEntity`) [read]
- Order differs: arrows move, then drag, then gravity; throwables apply gravity and drag, then move. [read]
- Arrow drag 0.99 and about 20 blocks/s^2 matches the [Minecraft Wiki Arrow page](https://minecraft.fandom.com/wiki/Arrow) [search]

### Inferences
- A custom gun damage type must be tagged `bypasses_cooldown` (and normally `no_knockback`), or any gun faster than about 2 shots per second loses most of its damage, and several shooters on one dinosaur cancel each other.
- Exposure samples are about (2w+2)(2h+2)(2d+2). An 8 x 6 x 8 hitbox is about 4500 raycasts per explosion per entity. Twelve big dinosaurs in one blast is tens of thousands of raycasts in one tick. Use a calculator or own blast code with a few samples (per hitbox part) instead.
- Feet-based distance under-damages tall creatures hit high on the body.
- A radius-2 blast will break glass, leaves and planks, only sometimes stone on the surface, never obsidian.

### Gaps
- Spawn protection and `mayInteract` path for non-player-placed block changes was not read.

## 3. Penetration and ricochet

### Takeaway
Wall-bang systems use three inputs: weapon penetration power, material modifier, and thickness travelled. No official per-material numbers were obtained for current titles.

### Cited Findings
- CS2/CS:GO: damage through a surface depends on distance inside the material, material penetration modifier and weapon penetration power — [cs.money](https://cs.money/blog/news/everything-you-need-to-know-about-wallbangs-in-cs2) [search]. CS:GO surface modifier range 0.001 to 1.0 — [Valve wiki](https://developer.valvesoftware.com/wiki/List_of_CS:GO_Surface_Types) [search]. Weapon power tiers reported as pistols/SMGs 100%, rifles 200%, snipers 300%; sources differ — [Counter-Strike wiki](https://counterstrike.fandom.com/wiki/Bullet_Penetration) [search]
- Tarkov: ricochet chance is a per-round stat for angled hits; armor penetration depends on armor class, durability and penetration power — [guildorder](https://guildorder.com/games/tarkov/wiki/ammo-and-armor-decision-framework), [GGRecon](https://ggrecon.com/guides/escape-from-tarkov-penetration) [search; conflict on whether angle matters]
- Cyberpunk 2077: tech weapons punch through cover, mostly only when charged; Breakthrough sniper does so uncharged and ricochets beyond — [Fextralife](https://cyberpunk2077.wiki.fextralife.com/Tech+Weapons), [Gamepressure](https://gamepressure.com/cyberpunk-2077/how-do-piercing-bullets-work/zadf79) [search]
- Vanilla collateral precedent: a piercing arrow gathers all entity hits on the segment, sorts by distance and continues while pierce level > 0 — MC 26.2 src `AbstractArrow.stepMoveAndHit` [read]
- TACZ can let bullets pass teammates without using pierce — [AmmoConfig.java](https://raw.githubusercontent.com/MCModderAnchor/TACZ/HEAD/src/main/java/com/tacz/guns/config/common/AmmoConfig.java) [read]

### Inferences
- On a voxel grid, penetration is cheap if done as one block traversal with a per-gun "penetration budget" spent per block (by material class), capped at 1-2 blocks and 2-3 entities. Each pass is one more clip from the exit point.
- Ricochet adds a second ray and unfair-feeling deaths; a client-only spark/whine effect gives the look without server cost.

### Gaps
- Ricochet rules for CoD, Siege, CS2; exact CS2 formula; CoD penetration tiers.

## 4. How should a rocket and an underbarrel grenade behave in PvP and against large creatures?

### Takeaway
Reference rockets are slow, visible, splash-based with 50%-at-edge falloff and reduced self damage; underbarrel grenades arc and often have an arming distance. Spam is controlled mainly by tiny ammo counts and long reloads or cooldowns.

### Cited Findings
- TF2 Rocket Launcher: about 1100 Hammer units/s, no gravity; splash about 2.8 m, 50% at edge; direct base 90 (112 close, 48 far); self damage 27-89, 27-46 rocket jumping; 4 loaded, 20 reserve, 0.8 s interval, reload 0.92 s then 0.8 s each — [TF2 wiki](https://wiki.teamfortress.com/wiki/Rocket_Launcher) [read]
- Quake III source: rocket direct 100, splash 100, radius 120 units, speed 900, lives 15 s; grenade 100/100, radius 150, speed 700, fuse 2.5 s — [ioquake3 g_missile.c](https://sources.debian.org/data/main/i/ioquake3/1.36%2Bsvn2287-1/code/game/g_missile.c) [read]
- Halo CE M41: splash 300-330 to 0.5 world units, falling to 80 at 2; Halo 2: direct 150, splash 200 to 1 wu falling to 75 at 2 wu, rocket accelerates from 8 to 20 wu/s — [CE page](https://www.halopedia.org/CE:Rocket_Launcher), [H2 page](https://www.halopedia.org/H2:Rocket_Launcher) [search]
- CoD4 onward: M203 is a rifle attachment costing a perk slot; "noob tube" reputation from forgiving arcing splash — [CoD wiki M203](https://callofduty.fandom.com/wiki/M203) [search]; two rounds on spawn in CoD4 — [TV Tropes](https://www.tvtropes.org/pmwiki/pmwiki.php/GameBreaker/CallOfDuty) [search, weak source]
- Battlefield: some titles give 40 mm a minimum arming distance, inside which only impact damage applies — [Battlefield wiki 40mm](https://battlefield.fandom.com/wiki/40mm_Grenade) [search]
- Squad M320: 10 m arming, up to 350 m — [Squad wiki](https://squad.fandom.com/wiki/M320_GLM) [search]. BF4 XM25 airburst arms at 20 m — [BF wiki XM25](https://battlefield.fandom.com/wiki/XM25) [search]
- BF6 players report splash was cut so launchers need near-direct hits; complaints both ways — [EA forum](https://forums.ea.com/discussions/battlefield-6-beta-feedback-en/grenade-launcher-spammers/12449582) [search, player claims]
- Helldivers 2: stagger is per-hit force, not accumulated; blast inner radius gives full damage, stagger and AP, outer zone falls off; thresholds range from 1 (Scavenger) to 45 (Fleshmob) — [wiki.gg Status Effects](https://helldivers.wiki.gg/wiki/Status_Effects), [Damage](https://helldivers.wiki.gg/zh/wiki/Damage) [search; patch-dependent]
- Superb Warfare and MrCrayfish expose explosion block damage as server config (see section 1).

### Inferences
- In block units: TF2 rocket is about 1 block/tick (21 m/s); Quake 900 u/s is about 1.4 blocks/tick. A speed of 1.5-2.5 blocks/tick stays dodgeable and server-friendly.
- A real-scale 40 mm speed (about 76 m/s, 3.8 b/t; real-world figure from memory, not sourced here) with arrow gravity 0.05 drops about 1.7 blocks at 30 blocks; at 2.0 b/t about 5.6 blocks (ignoring drag).
- Vanilla explosion damage scales badly for big creatures (feet distance, volume raycasts, single damage instance). Rockets need a direct-hit bonus plus own splash code.

### Gaps
- Arming distance, speed and splash values per CoD title; BF M320 velocity; Destiny launcher values; Helldivers 2 rocket damage numbers; CoD launcher fix history beyond the 2024 temporary disable ([GGRecon](https://www.ggrecon.com/articles/call-of-duty-disables-launchers-amid-game-breaking-exploit) [search]).

## 5. Ragdoll, impact and hit reactions

### Takeaway
Vanilla already gives knockback, a 10-tick hurt tilt and a 20-tick death; true ragdoll is a client mod (Physics Mod) with no published per-ragdoll cost.

### Cited Findings
- Vanilla knockback, hurt time and death duration: see section 2 (MC 26.2 src `LivingEntity`) [read]
- CS aim punch is reduced by armor/helmet; historic convar `mp_flinch_punch_scale` = 3; the "20 times" reduction claim is unverified — [counterstrikewiki](https://counterstrikewiki.com/Armor_and_Damage_System) [search]
- TF2 minigun analogue of "heavy weapon feel": see section 6.
- Physics Mod: changelog reports ragdoll rework, up to 70% FPS gain in physics-heavy scenes (2.11.7), a fix for a critical slowdown after big explosions, and a physics debug-stats readout — [CurseForge files](https://www.curseforge.com/minecraft/mc-mods/physics-mod/files/8499496) [search]

### Inferences
- Under a 100 fps floor: no ragdolls of our own. Use additive flinch on hit bones (only with artist clips), death clips, camera aim punch, impact particles and wound decals. Large dinosaurs should get no knockback; a server "stagger threshold" per species (heavy hits only) is the Helldivers-style option.

### Gaps
- Physics Mod FPS cost per ragdoll: no benchmarks. CoD flinch numbers, Euphoria technical cost: not found / not searched in depth.

## 6. Mounted, emplaced and vehicle weapons; one weapon carried and mounted

### Takeaway
The usual model is one gun with two states: mounted (limited arc, long or unlimited feed, heat) and detached (slow movement, finite ammo, no reload).

### Cited Findings
- Halo M247H: detaches from the mount; carrying "greatly decreases" speed and maneuverability; box about 200 rounds (varies); overheats; mounted handles rotate 180 degrees; detached ammo is finite (Halo 3) — [Halopedia M247H](https://www.halopedia.org/M247H) [read]
- TF2 Minigun: spin-up about 0.75 s, spin-down 1.15 s; 47% move speed while spun; no jump or weapon switch while spun; 9 damage, 4 pellets per 0.105 s, -50% for the first second of spin; 200 rounds, no reload — [TF2 wiki](https://wiki.teamfortress.com/wiki/Minigun) [read]
- Helldivers 2 HMG emplacement: deploy 7.75 s (4.75 upgraded); 360 degrees but slow base, free aim in a front cone of about 120 degrees; 300 rounds, no reload or repair; about 30 s sustained fire; 1000 HP; gun shield blocks fire for a limited time; cooldown 180 s — [wiki.gg](https://helldivers.wiki.gg/wiki/HMG_Emplacement) [read]
- CoD (Vanguard/Warzone 2022): bipod reduces recoil only when crouched, prone or mounted; one test about -30% — [warzoneloadout](https://warzoneloadout.games/cod-news/is-the-bipod-underbarrel-broken-for-vanguard-weapons-recoil-analysis-and-more) [search]
- Arma 3: static guns split into two backpacks (gun + tripod), assembled in the aimed direction; players report bugs and fiddly action menus — [Steam discussion](https://steamcommunity.com/app/107410/discussions/0/864980277616033316) [search]
- GTA: vehicle-mounted weapons generally replace hand weapons for that seat; drive-by favours SMG/pistol class — [GTA wiki](https://gta.wiki/w/Drive-By_Shooting) [search; Online driver/passenger rules conflict]
- Superb Warfare: removed its separate "vehicle weapon" system so vehicles use the gun system; seats, weapons and hitboxes are data-pack driven — [Modrinth changelog](https://modrinth.com/mod/superb-warfare/changelog) [search]

### Inferences
- Superb Warfare's direction (one gun definition, two hosts: item and seat) is the right shape: the mount is a small rideable entity with a yaw/pitch clamp that runs the same fire code; deploy is item-to-entity (like boats/armor stands), pick-up returns the item with ammo and heat stored on it.
- Passenger fire from jeeps should be allowed for light guns only, with extra spread while moving.

### Gaps
- Squad tripod/deploy and traverse values, Battlefield stationary overheat numbers, Flan's and Immersive Vehicles mount implementation: not found.

## 7. Performance cost of destruction and how it is capped

### Takeaway
Shipping games keep destruction server-authoritative and send small events or commands, not world data; some drop stress simulation. In Minecraft the costs are explosion raycasts, block updates and relighting.

### Cited Findings
- Teardown multiplayer sends destruction commands applied in the same order on every client (voxel data is "simply too much"), and caps the command buffer, disabling late join after many changes; SIMD and multithreading were used — [80.lv](https://80.lv/articles/teardown-developer-breaks-down-multiplayer-and-voxel-destruction-tech) [read]
- The Finals runs all destruction on the server with no client prediction — [PC Gamer](https://pcgamer.com/i-almost-dont-believe-the-destructibility-in-this-fps-is-real) [search]; GDC talk "Engineering Mayhem" exists, figures not obtained — [GDC Vault](https://gdcvault.com/play/1034307/) [search]
- Red Faction Guerrilla's stress system brought stability problems; debris was kept chunky for hardware limits — [Game Developer GDC 2009](https://www.gamedeveloper.com/design/gdc-2009---day-5-4---those-who-seek-destruction-find-luke), [Notebookcheck](https://www.notebookcheck.net/Red-Faction-Guerilla-develop-introduces-new-destruction-sandbox-with-eye-popping-physics-effects.535908.0.html) [search]
- Vanilla: break cracks are only sent within 32 blocks and explosion packets within 64; `max_block_modifications` defaults to 32768 (a command limit) — MC 26.2 src [read]

### Inferences
- Bullet block damage costs little if the raycast already found the block: one map lookup and add. Cost comes from actual block removal (neighbor updates, light, chunk mesh rebuild) and from dropped item entities, so: no drops, per-tick break budget, batch cracks.

### Gaps
- No millisecond benchmarks for block destruction in any game or gun mod.

## Proposals for Project Nublar (not findings; all starting values are suggestions to test)

Block damage
- One server table by block tag, not vanilla hardness: FRAGILE (glass, panes, leaves, pots) 1 hit; LIGHT (planks, wooden fences, doors) HP about 30; FENCE (park fences, iron bars) HP about 150 and only heavy calibre (.50, minigun) and explosives do full damage, small arms 10%; MASONRY (stone, concrete, brick) explosives only; IMMUNE (obsidian, bedrock, containment core blocks, lab machines, block entities).
- Bullet damage to fences respects electric/power state and reports to the park alarm; this makes escapes a gameplay event.
- Damaged-block store: sparse map per chunk, shows `destroyBlockProgress` with a unique negative id per block, expires or repairs after about 60 s without hits. Cap about 256 damaged blocks per level and about 8 removals per tick, oldest first.
- No drops from gun breaks by default. Server config/game rules: gunsBreakBlocks (Off / Fragile / All), explosivesBreakBlocks, restore-after-minutes (for arenas), plus a protected-zone tag or region list. Respect `projectiles_can_break_blocks` and fire the loader's break/protection hook with the real player.
- Electric net, taser, electric rod, dart and flare do no block damage (flare fire off by default).

Damage plumbing
- Own damage types tagged `bypasses_cooldown` and `no_knockback`; add knockback deliberately per gun (shotgun, .50, rocket) and none to large dinosaurs.
- Resolve all pellets of one shotgun shot into one damage call per target.

Penetration
- Budget per gun: pistols/shotgun/SMG none beyond fragile; rifles 1 light block or 1 entity; marksman/.50 2 blocks and 3 entities with about 40% loss each. No ricochet damage; visual spark only.

Rocket (AT4) and 40 mm
- AT4: single shot then long reload or cooldown, speed about 2.5 b/t, near-zero gravity, direct-hit bonus large, splash radius about 3 blocks with own falloff (100% inner 1 block, 50% at edge), 50% self damage, arming about 8 blocks.
- 40 mm: speed about 2.0 b/t, gravity 0.05, drag 0.99, splash about 2.5 blocks, arming about 8 blocks (dud or impact-only inside), 1 loaded and 3-4 carried; direct hit must be much stronger than splash.
- Do not call vanilla `explode` for entity damage: use own loop with 3-5 exposure rays per target or per dinosaur part, distance to nearest hitbox point; block effects go through the block table above.
- PvP toggle to disable explosives; optional one launcher per team.

Mounted M134
- One gun definition, two hosts. Hand: spin-up about 0.75 s, move speed about 50% while spun, no jump, finite box, no reload in hand. Mount: deploy about 3 s, yaw arc 120 degrees free (or 180), pitch -15/+45, heat bar (overheat after about 8-10 s continuous), bigger box, gun shield as a real hitbox that stops frontal hits, HP so it can be destroyed.
- Vehicle mounts reuse the same seat-clamp code.

Performance
- Server: one ray per bullet (pellets batched), minigun resolves at a fixed lower hit rate with scaled damage (for example 10 rays per second), per-tick global ray budget. Client: tracers and impacts pooled and capped; no physics debris, only vanilla block particles with a cap.
