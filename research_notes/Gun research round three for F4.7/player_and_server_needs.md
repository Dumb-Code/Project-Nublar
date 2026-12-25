# What players and server owners want from Minecraft gun mods

Research date: 2026-12-25 (UTC).

Source tags:
- **[full]**: I read the raw file or the extracted PDF text.
- **[fetch]**: a public page read through a fetch tool that returns a model-made summary. Titles and counts are as that tool returned them. Re-check before quoting a number in public.
- **[search]**: search-result summary only.
- **[computed]**: my keyword count over downloaded changelog text.
- **[inference]**: my judgement.

Limits on the counts:
- GitHub issue pages did not show reaction counts, so "most reacted" means only the order the page gave.
- Keyword-search totals match issue bodies too (one ModernFix issue turns up under several themes). Use them as rough upper bounds, not theme sizes.

## What breaks most often in Minecraft gun mods, and what do players ask for most?

### Takeaway
The repeated breakages are: shots that do nothing or fire wrongly in multiplayer, renderer and shader conflicts, first-person model and camera conflicts, scope rendering, and FPS or memory cost. The repeated asks are ports to other versions and loaders, data-driven or configurable content, and compatibility.

### Cited Findings

**Tracker sizes**
- TACZ 746 issues; most-commented include "Guns shoot extra bullets" (#203, 38 comments; #593, 15), "Slide back on pistols even if loaded!" (#350, 16), a server world-switch bug that stops firing (#368, 14), "Rpm is unsyncronized with animations" (#139, 12), "Fabric port ?" (#98, 12), "Shooting does not work in multiplayer servers" (#228, 11, open), no firing after returning from the End (#355, 10), "渲染优化问题" (#622, 10), Real Camera (#230, 10) [fetch] — [TACZ by comments](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sort%3Acomments-desc)
- TACZ by thumbs-up, top of list: Figura exit (#178), "Fabric port ?" (#98), NeoForge 1.21.1 request (#426), Sable scope break (#780), "Add Gun Cabinets" (#258) [fetch] — [TACZ by reactions](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sort%3Areactions-%2B1-desc)
- Superb Warfare 166 issues (70 open): Arclight compatibility (#8, 8, open), ammo-box packet bandwidth (#11, 8), friends kicked on an Essential-hosted server (#55, 7), MTS weapons do no damage to SBW vehicles (#129, 7), sensitivity (#38, 6), "Heating balance" (#141, 6), Controlify (#126, 5), "Mod compatibility and performance issues" (#34, 5) [fetch] — [SBW by comments](https://github.com/Mercurows/SuperbWarfare/issues?q=is%3Aissue+sort%3Acomments-desc)
- Point Blank 78 issues: Sable compatibility (#29, 9), "Breaking mob drops on servers" (#52, 9), server crash (#35, 5), "Weapon dissapears aswell as the player hand forever" (#25, 5), animation smoothness (#32, 4), snipers not working at range (#2), Kappa and all-shader scope failures (#14, #4) [fetch] — [Point Blank issues](https://github.com/vicmods/pointblank-issues/issues?q=is%3Aissue+sort%3Acomments-desc)
- MrCrayfish's Gun Mod 468 issues: "Can't reload in 1.18.1" (#223, 40), "Can you change the cost somewhere?" (#154, 21), reload and ticking-player crashes (#247 17, #239 16, #226 14), scope visuals (#134, 15), Vivecraft (#463, 15) [fetch] — [CGM by comments](https://github.com/MrCrayfish/MrCrayfishGunMod/issues?q=is%3Aissue+sort%3Acomments-desc). Also "Please add JEI support" (#37) and "firing gun in blank space causes extremely tps decrease" (#518) [fetch] — [CGM by reactions](https://github.com/MrCrayfish/MrCrayfishGunMod/issues?q=is%3Aissue+sort%3Areactions-%2B1-desc)
- WeaponMechanics 457 issues: "Gun Animation" (#68, 11, open), visual item after scope swap (#166, 9), "Custom Recipes" (#592, 9), crawl modifier (#227, 7), ammo overfill through an inventory mod (#351, 7), MythicMobs onDamaged not firing (#367, 7), projectile drag and gravity (#339, 6) [fetch] — [WM by comments](https://github.com/WeaponMechanics/MechanicsMain/issues?q=is%3Aissue+sort%3Acomments-desc)
- Scorched Guns 119 issues: NeoForge 1.21.1 port (#131, 13), arm model with Interactic (#48, 7), another armour mod not working with the guns (#13, 5), duplicate HUD (#75), Apotheosis and Create compatibility (#4), config for gas-immune helmets (#19), turrets attack MineColonies colonists (#18), "FPS Drops when holding a gun" (#67) [fetch] — [ScGuns by comments](https://github.com/ribs498/Scorched-Guns-1.20.1/issues?q=is%3Aissue+sort%3Acomments-desc)
- Flan's Mod Reloaded 82 results: Cobblemon breaks content packs (#59), datapack cannot override materials (#57, open), developer documentation (#62), "Bullets Break Blocks" (#38), Oculus/Iris guns not rendering (#44), double sounds (#54), server does not sync actions (#49), server kicks players firing too fast (#73), Epic Fight (#77), gun attributes (#50) [fetch] — [Flan by comments](https://github.com/FlansMods/FlansModReloaded/issues?q=is%3Aissue+sort%3Acomments-desc)
- Just Enough Guns: about 11 open issues, including a flare crash on a server (#24) [search] — [JEG issues](https://github.com/MigaMiDev/Just-Enough-Guns/issues)

**TACZ themes by keyword search (upper bounds)**
- Hit registration, desync, ping, no damage: 28. Includes "NO DAMAGE" (#463, 8), bolt-action client/server desync (#577, 4), Essential-hosted friends cannot shoot (#413, 7), headshot logic overridden (#623, open), "关于多人游戏对枪经常发生同死的原因" (#61, why both players die), latency changes sprint-shoot speed (#60) [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+%22hitbox%22+OR+%22ping%22+OR+desync+OR+%22no+damage%22+OR+%E5%BB%B6%E8%BF%9F+OR+%E5%88%A4%E5%AE%9A)
- Lag, TPS, FPS, stutter: 34. Includes shader memory leak (#268), 40+ MB gun packs slow to join (#332), "Low FPS when holding any gun with shaders applied" (#84), "scope lag" (#801), many-pellet hits play so many sounds that the game stalls (#640) [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+lag+OR+TPS+OR+FPS+OR+%E5%8D%A1%E9%A1%BF+sort%3Acomments-desc)
- Sodium, Iris, Oculus, shaders: 81, including a current Sodium break (#822) [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+sodium+OR+iris+OR+oculus+OR+shader+OR+%E5%85%89%E5%BD%B1)
- Other-mod compatibility (first person, Epic Fight, Create, Curios, "兼容"): 138, including Real Camera (#230), Shoulder Surfing, "First-person Model Mod Compat" (#81), armour that covers the hands [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+%22first+person%22+OR+%22Epic+Fight%22+OR+%22Better+Combat%22+OR+Curios+OR+Create+OR+%E5%85%BC%E5%AE%B9+sort%3Acomments-desc)
- Controls (keybind, controller, toggle): 59. Includes aim sensitivity ignored with Controllable (#794), cannot aim with a controller (#661), interact bound to right click fires on every scope-in (#800), key conflicts (#612), modifier keys ignored (#532) [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+keybind+OR+controller+OR+%E6%8C%89%E9%94%AE+OR+%E6%89%8B%E6%9F%84+OR+colorblind+OR+toggle)
- Config, API, datapack: 145 [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+%E9%85%8D%E7%BD%AE+OR+%E6%8E%A5%E5%8F%A3+OR+API+OR+datapack+OR+config+sort%3Acomments-desc)
- Dupe, exploit, "复制/刷": 40, mostly unrelated matches [fetch] — [search](https://github.com/MCModderAnchor/TACZ/issues?q=is%3Aissue+exploit+OR+duplicate+OR+dupe+OR+%E5%A4%8D%E5%88%B6+OR+%E5%88%B7)
- TACZ #203: extra bullets and fire animations that grow with latency, reported again on 1.1.7; closed 2026-01-23 with no stated cause on the page [fetch] — [#203](https://github.com/MCModderAnchor/TACZ/issues/203)
- Suggestions seen: left-hand support (#459), bullets through or over configured blocks (#715), toggle for breaking item frames (#721), thermal scope seeing invisible entities (#823), gun attribute bonuses from gear (#193), aim assist [fetch] — [TACZ tracker](https://github.com/MCModderAnchor/TACZ/issues)

**Exploits**
- WeaponMechanics #351: an inventory mod's auto-refill swaps identical guns during a reload and overfills the magazine; a later comment reproduced it with number keys and no mod. Closed by PR #458 (2024-09-16) [fetch] — [#351](https://github.com/WeaponMechanics/MechanicsMain/issues/351)
- Superb Warfare #11: ammo sync went to every player in the dimension; fixed in 0.7.3 to send only to the owner [fetch] — [#11](https://github.com/Mercurows/SuperbWarfare/issues/11)
- TACZ 1.1.7-hotfix2 (2026-03-12): "Fix a potential attachment duplication issue" [full] — [version](https://modrinth.com/mod/timeless-and-classics-zero/version/3NpuJ7TJ). 1.1.8-hotfix2 (2026-10-02): "backported a vulnerability fix from 1.2.0" (not described) [full] — [changelog](https://modrinth.com/mod/timeless-and-classics-zero/changelog)
- Superb Warfare 0.8.8: fixed an item duplication bug from a perk, and removed a duplication recipe [full] — [version](https://modrinth.com/mod/superb-warfare/version/aZcF9oXS)
- Just Enough Guns 0.13.0: "Removed ammo duplication with Infinity and Extended Mags" [full] — [changelog](https://modrinth.com/mod/just-enough-guns/changelog)
- Scorched Guns 0.5.5: "Fixed Viventrum dupe bug"; 0.4.6.5: duplicate casing ejection hotfix [full] — [changelog](https://modrinth.com/mod/scorched-guns-2/changelog)

**Changelogs since 2024-12-25** (unique non-empty lines matching a keyword group; groups overlap; Chinese and English duplicate lines both count) [computed from the Modrinth API]

| Mod | Entries / unique lines | render, anim, model | config, data, pack, API | scope, sight | compat | server, sync | performance | "fix" |
|---|---|---|---|---|---|---|---|---|
| [TACZ](https://modrinth.com/mod/timeless-and-classics-zero/changelog) | 23 / 484 | 73 | 60 | 48 | 27 | 19 | 19 | 93 |
| [Superb Warfare](https://modrinth.com/mod/superb-warfare/changelog) | 67 / 422 | 28 | 24 | 4 | 11 | 8 | 27 | 60 |
| [Point Blank](https://modrinth.com/mod/vics-point-blank/changelog) | 25 / 28 | 6 | 1 | 2 | 2 | 0 | 1 | 6 |

**Performance entries with numbers or a clear method** [full]
- TACZ 1.1.7-hotfix: Accelerated Rendering support, "FPS can be improved by approximately 2–3x under ideal conditions" (depends on GPU and shader settings); Photon shader memory leak mitigation — [version](https://modrinth.com/mod/timeless-and-classics-zero/version/CkNQpQcx)
- TACZ 1.1.7-hotfix2: item renderer not caching correctly — [version](https://modrinth.com/mod/timeless-and-classics-zero/version/3NpuJ7TJ)
- TACZ 1.1.8: models and animations of other packs load on demand, preloading on draw, per-scenario limits on duplicate sounds, two memory leaks, optic mask order with performance mods — [version](https://modrinth.com/mod/timeless-and-classics-zero/version/C2pCZ5ht)
- TACZ 1.2.0 (2026-11-06): VBO acceleration for third-person, dropped and displayed guns; compressed, chunked gun-pack sync (fixes failure to join); inventory ammo counting fix (affected minigun auto fire); more LODs; "Attempted to fix cases where guns cannot fire after respawning or joining a server"; headshot boxes no longer shown under reduced debug info; gun HUD hidden in Spectator — [version](https://modrinth.com/mod/timeless-and-classics-zero/version/QGCbNkTy)
- Superb Warfare: vehicle model cuts for FPS (0.8.8); server-side optimisation, "fire rate decreasing at low frame rates" fixed, vehicles no longer lose ammo at random (0.8.9.1-snapshot) — [0.8.8](https://modrinth.com/mod/superb-warfare/version/aZcF9oXS), [0.8.9.1](https://modrinth.com/mod/superb-warfare/version/uB6osBZz)
- Point Blank 1.10.0: option to disable picture-in-picture scopes "comes with better performance"; Distant Horizons compatibility — [version](https://modrinth.com/mod/vics-point-blank/version/bnUA6YZT)

### Inferences
- Most "it does not work" reports are not ballistics. They are state going stale (respawn, dimension change, join) or client prediction drifting from the server. Both fit a short test list: respawn, End portal, relog, 150 to 500 ms ping, low client FPS, proxy or hybrid server.
- Fire rate must not be tied to client frame rate or to latency (TACZ #203, SBW low-FPS fix).
- Many-pellet and high-rate guns need per-shot caps on sounds and particles (TACZ #640, the 1.1.8 sound limits). This matters for SPAS-12 and M134.
- One-off reaction counts matter less than repeats across trackers: the same five themes appear in TACZ, CGM, Flan and Scorched Guns.

### Gaps
- Reaction counts were not visible; GitHub Discussions were not read.
- Techguns: no tracker mined; search surfaced only compatibility reports on other mods' trackers.
- Accessibility (colour-blind, photosensitivity, motion, screen shake): no tracker evidence found beyond controller, toggle and left-hand asks. This does not show that players do not care.
- Most fetched pages gave page 1 only (25 issues).

## What do pack makers and server owners change first, and what control do they lack?

### Takeaway
They cut damage and ammo supply, re-gate crafting behind their pack's materials and progression, remove stock guns and tables, and control block damage and regions. They lack per-gun control that does not require editing the gun pack, per-gun item identity, and (on modded loaders) region flags.

### Cited Findings

**Public pack repositories**
- deepslate-works PR #70 (merged 2026-10-14): TaCZ `DamageBaseMultiplier = 0.35` in `modpack/server/config/tacz-server.toml` (headshot and armour-ignore left at 1.0); all 24 ammo recipes yield half; 28 tier-2 guns swap half their iron for steel; 13 tier-3 guns also need 2 netherite and 4 refined obsidian (recipe overrides in `data/tacz/recipe/gun/`); Create Big Cannons damage halved. It notes that a file in `defaultconfigs/` would not reach an existing NeoForge server [fetch] — [PR](https://github.com/Blake-DK/deepslate-works/pull/70)
- project-commonwealth: a KubeJS script (`kubejs/server_scripts/remove-default-tacz-guns.js`) clears all gunsmith-table recipes and all four table blocks; guns, ammo and attachments are made only with Create machines; ammo yields kept small; self-loading guns gated behind a recoil spring, heavy guns behind an autocannon barrel. Two launchers lack a per-gun `destroy_block` flag, and the pack cannot fix it because the gun pack is licensed no-derivatives [fetch] — [GUN-PACKS.md](https://github.com/theasshats/project-commonwealth/blob/main/docs/GUN-PACKS.md)
- Expedition-Guild PR #134: class and chapter locks as a 25% damage penalty through `EntityHurtByGunEvent$Pre` in `kubejs/startup_scripts/eg_weapon_penalty.js`, keyed by `GunId`, because ItemStages locks by item id and every TaCZ gun is `tacz:modern_kinetic_gun`. In-game effect was listed as untested [fetch] — [PR](https://github.com/gastercat/Expedition-Guild-Stellar-Frontier/pull/134)
- TACZ-Balance: a CSV plus script that rewrites the extracted default pack's damage falloff, per-class headshot and armour-ignore, bullet speed and gravity, and sets `GlobalBulletSpeedModifier` to 1.0 because the default 2.0 doubles listed speeds. It leaves attachments, recipes and recoil alone [fetch] — [repo](https://github.com/13ethovn/TACZ-Balance)
- Add-ons that move control elsewhere: damage, armour penetration and headshot moved from gun to ammo type ([Tacz-Ammo-Reload](https://github.com/Tonywww2/Tacz-Ammo-Reload)); gun stats exposed as vanilla attributes so gear, commands and potions can change them ([TaczAttributeAdd](https://github.com/xlxyvergil/TaczAttributeAdd)) [search]

**What TACZ exposes now** [full, commit b971bad]
- Server: global damage, armour-ignore and headshot multipliers; per-entity headshot box override; weight slowdown; crawl toggles and angles; airborne hip-fire spread; hit-effect send distance; server shot and cooldown checks — [SyncConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/sync/SyncConfig.java)
- Ammo: explosive block damage (default on), explosion fire and knockback, pass-through blocks, destroyable block list with a hardness ceiling, ignite block and entity, pass through teammates, entity ignore list — [AmmoConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java)
- Sound ranges, mob anger ranges, creative ammo use, "Auto reload all the guns in player inventory, useful for pvp servers" on respawn — [GunConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java)
- Not present in those files: per-dimension or per-region rules, per-gun disable or multiplier, attachment bans (the files were filtered to their define and comment lines) [inference from full]

**Other mods' changelogs** [full]
- Scorched Guns added a global gun damage config, per-enemy gun damage data, a flamethrower fire-placement toggle, mob block-destruction config, and set explosion block destruction to false by default — [changelog](https://modrinth.com/mod/scorched-guns-2/changelog)
- Superb Warfare added datapack vehicle data, friendly-fire handling, a TDM system with commands, a game rule to stop natural item generation, server config plus command to disable combat GUIs, datapack weapon perks, a per-projectile `ExplosionDestroy` field — [changelog](https://modrinth.com/mod/superb-warfare/changelog)
- Just Enough Guns 0.13.0: JSON-defined custom guns in `config/jeg`, described as "a really requested feature" — [changelog](https://modrinth.com/mod/just-enough-guns/changelog)

**Server plugins: the checklist owners already expect**
- WeaponMechanics damage keys: `Base_Damage`, `Base_Explosion_Damage`, `Fire_Ticks`, `Enable_Owner_Immunity`, `Ignore_Teams` (friendly fire), `Armor_Damage`, head/body/arms/legs/feet/backstab bonuses, `Critical_Hit`, `Kill` actions, `Damage_Modifiers`, distance `Dropoff` [fetch] — [Damage module](https://cjcrafter.gitbook.io/weaponmechanics/weapon-modules/damage.md)
- WeaponMechanics WorldGuard flags: `weapon-shoot`, `weapon-explode`, `weapon-break-block`, `weapon-damage`, with denial messages; integrations: armour plugin, damage multipliers, MythicMobs, Vivecraft [fetch] — [Addons](https://cjcrafter.gitbook.io/weaponmechanics/addons)
- CrackShot: per-weapon permissions for use, craft and store; `Region_Check` cuboids per world (deny or allow) that also block explosions and block breaking; denial message; respects WorldGuard, Factions, Towny for explosions; explosion friendly fire and owner immunity; custom death messages; `Explosion_No_Grief`; cancel click block damage; hotbar limit per weapon group; hide from list [fetch, first 100k characters] — [guide](https://github.com/Shampaggon/CrackShot/wiki/The-Complete-Guide-to-CrackShot)
- QualityArmory: `FriendlyFireEnabled` (default false, works with a parties plugin), `enableIgnoreArmorProtection` (false), `armorEffectiveness` (1.0), flags for which block types stop bullets [search] — [main config](https://wiki.lorenzo0111.me/qualityarmory/config/main)

### Inferences
- Order of first changes in the packs seen: (1) global damage, (2) ammo yield, (3) crafting cost and gating, (4) removing stock content, (5) block damage.
- Lacks that show up: per-gun tuning without forking or editing a pack; restrictions that can tell guns apart (one shared item id defeats item-based tools); attachment restrictions (none of the sources offered a ban list); region flags on Forge/NeoForge/Fabric; a way for datapacks to override flags inside a third-party pack.
- A single "damage x" knob is used heavily (0.35 in one pack), so it must keep TTK presets coherent, including headshot one-shot thresholds.

### Gaps
- Only four pack repositories with concrete gun changes were found; GitHub code search needs sign-in and was not used. No public Point Blank or Superb Warfare pack config was found.
- No pack was found that restricts attachments.
- MMOItems guns, kill feed, scoreboard and PlaceholderAPI hooks of the plugins: not found in the pages read.

## What must a gun mod expose so tournaments and minigames can be run with vanilla tools only?

### Takeaway
Organisers copy four things: a fixed loadout, a ban list (weapons, attachments, items), fixed match numbers (rounds, time, respawn delay, friendly fire), and spectator or observer control with no macros. A gun mod needs addressable guns and attachments, commandable loadouts and ammo, per-rule toggles, and events that vanilla advancements, predicates and scoreboards can see.

### Cited Findings

**Published rule sets**
- Halo (HCS Charlotte 2025) ranked settings: single primary (Bandit Evo), no secondary, 2 frag grenades; infinite ammo off; weapon pickup and drop on; motion tracker off; Team Slayer 50 points, 12 min, respawn delay 8 s with line-of-sight check, self-destruct -1, assists 0, headshot bonus 0; team damage resistance on at 100%; no turbo or macro input devices; spectators may not coach [full] — [ruleset PDF](https://wpassets.halowaypoint.com/wp-content/2025/08/HCS-Charlotte-2025-Ruleset-1.pdf)
- Rainbow Six (BLAST R6 2026): 12 rounds, 3 overtime rounds with a 2-score gap; friendly fire 100, off in preparation phase, reverse friendly fire off; death replay off; 20 s ban timer with operator bans that reset at halves; tactical timeout 45 s; role-swap timeout 120 s; the host is an observer, admin or commentator, never a player; macros and third-party programs are cheating [full] — [Global Rulebook](https://staticctf.ubisoft.com/p0f8o8d25gmk/4vLmovz8mJb3XUEdtHZBJA/6197432ac2a70efae6b9c243bc9c0b40/Global_Rulebook_BLASTR6_Season_2026_Kickoff_Update.pdf)
- Apex (ALGS Year 6): aim-assist override on, anonymous mode on, hotzones off, listed items disabled (Heat Shields, Holosprays, banners, emotes, Treasure Packs); legend bans accumulate over a series; cheats and "helper" applications disqualify [full] — [rules PDF](https://algs.ea.com/year-6-rules.pdf)
- Call of Duty: official settings restrict certain weapons, attachments, equipment and set friendly fire, respawn, limits and observer options [fetch, no detail] — [settings page](https://callofdutyleague.com/en-us/competitive-settings). Using a restricted item is a game forfeit first, a match forfeit second [search] — [Challengers 2026 rules](https://www.callofduty.com/content/dam/atvi/callofduty/esports-new/2026-cdl-programs/CDL_Challengers_2026_Season_Official_Rules.pdf)
- Black Ops 6 gentlemen's agreement: most ARs and SMGs banned except named ones, specific barrels, muzzles, springs, all snipers, smokes, magazine and laser wildcards, most killstreaks per mode, and movement or audio tricks (snaking, stair glitching, loudness equalizer) [fetch] — [BreakingPoint](https://breakingpoint.gg/posts/call-of-duty-leagues-gentlemens-agreements-for-black-ops-6)
- Black Ops 7: snipers limited by agreement to two rounds per map in Search and Destroy [search] — [GA explainer](https://onlyfarms.gg/wiki/call-of-duty/gentlemans-agreement-meaning)
- CS2: 24 regulation rounds (MR12), overtime of 6 rounds; freeze time differs between organisers (15 or 20 s) [search] — [FACEIT](https://support.faceit.com/hc/en-us/articles/17063642043292-Setup-Game-settings-Counter-Strike-2), [PolyLAN](https://storage.polylan.ch/public-files/reglements/p43/PolyLAN43_Reglement_CS2_EN.pdf)
- MCC Island Battle Box: three 1-minute rounds, 4 teams of 4, kits fixed after start and refilled each round, limits on how many take one kit, objective locked 10 s, projectiles can pass through teammates [fetch] — [wiki](https://mccisland.wiki/Battle_Box)
- A community UHC rule set: 2000x2000 map, border from 60 min, no cross-teaming, portal trapping or skybases [search, unofficial and undated]. No official Hypixel tournament rule set was found.

**Vanilla hooks map-makers use**
- Scoreboard criteria: `dummy`, `trigger`, `deathCount`, `playerKillCount`, `totalKillCount`, `health`, statistics criteria, `teamkill.<colour>`, `killedByTeam.<colour>`; team options `friendlyFire`, `nametagVisibility`, `collisionRule`, `deathMessageVisibility`; display slots including `below_name` and per-team sidebar [fetch] — [Scoreboard](https://minecraft.wiki/w/Scoreboard)
- Datapack guns detect the trigger with a `minecraft.used:minecraft.carrot_on_a_stick` objective, a `tick` function, a recursive `execute positioned ^ ^ ^` raycast, block tags for pass-through and entity type tags for targets [fetch, 2021 tutorial, pre-component item syntax] — [Zucconi](https://www.alanzucconi.com/2021/04/01/minecraft-laser-gun/)
- Reusable raycast libraries exist, one listing a 1.21 release [search] — [Ray-Collision-Detector](https://github.com/K-bai/Minecraft-Ray-Collision-Detector), [crossbow](https://github.com/GustavoLank/crossbow)
- Advancement triggers: `player_hurt_entity` (damage + entity predicates), `player_killed_entity` (entity + `killing_blow`), `entity_hurt_player`, `shot_crossbow`, `consume_item`, `inventory_changed`, `player_interacted_with_entity`, block-use triggers [fetch] — [Advancement definition](https://minecraft.wiki/w/Advancement_definition)
- Item components used for gun state and looks: `custom_data`, `consumable`, `item_model`, `custom_model_data`, `blocks_attacks` [fetch] — [Data component format](https://minecraft.wiki/w/Data_component_format)
- `/bossbar` sets and reads value, max, players, visibility, so it serves as a timer or objective bar [fetch] — [bossbar](https://minecraft.wiki/w/Commands/bossbar)
- Earlier round already covers `/damage`, game rules, damage type tags (see round two, minecraft_gun_pvp_community.md).

### Inferences
Checklist for "run a match with vanilla only":
- Addressable content: one item id per gun and per attachment (or at least item tags plus component predicates), so `/give`, `/clear`, loot tables, `execute if items` and advancements can select or ban them.
- Loadouts: all attachments, loaded rounds, reserve and fire mode in components; an attachment lock; infinite or refill-on-respawn ammo as a rule.
- Bans: tag-driven disabled list for guns, attachments, ammo (explosives separately).
- Match rules: friendly fire that follows team `friendlyFire`, optional pass-through of teammates, a switch to disable firing (freeze time), spawn protection that gun damage respects, block damage off, explosives off.
- Events: hurt and kill credit through the real attacker so `playerKillCount`, `teamkill.*`, `player_killed_entity` and `killing_blow` work; damage types per gun class and headshot; custom statistics for shots, hits, headshots.
- Spectators and integrity: no gun HUD or hit-box leak in Spectator or reduced-debug mode (TACZ fixed both in 1.2.0), server-side shot and cooldown checks, server-owned ammo count.

### Gaps
- No Battlefield community league rules and no Splitgate official rule set were found. A community Splitgate set bans named equipment and turns radar off [search], too weak to use.
- ESL coach and spectator rules, the FACEIT page (refused the fetch) and the current CDL item list were not read.
- No published Minecraft gun-mod tournament rules found (same as round two).
- Realms shooter minigames: not researched to a citable standard.

## Ranked: the 20 things asked for most

The ranking is my judgement [inference] from how many independent trackers, changelogs and packs show the need. It is not a measured vote count.

| # | Ask | Evidence |
|---|---|---|
| 1 | Guns fire and do damage on dedicated, modded and proxied servers, after respawn, relog and dimension change | TACZ #228, #463, #355, #368, #413; CGM #223, #239; SBW #8, #55; TACZ 1.2.0 fix line |
| 2 | Work with Sodium, Iris/Oculus and shaders | TACZ 81 matches, #822; CGM #179, #174; PB #4, #14; Flan #44 |
| 3 | No FPS loss or memory leak (holding, many guns, many sounds) | TACZ #84, #622, #640; ScGuns #67; SBW #112, #180; TACZ 1.1.8 and 1.2.0 entries |
| 4 | Scopes that render and can be made cheaper | TACZ 48 changelog lines, #801; CGM #134, #485; PB 1.10.0, #7 |
| 5 | Ports and fast version support | TACZ #98, #426; ScGuns #131 (top); PB #57 |
| 6 | Data-driven guns, datapack override, documented API and events | JEG 0.13.0; SBW changelog; Flan #57, #62; TACZ 145 matches |
| 7 | Change crafting cost, recipes and gating; remove stock guns | CGM #154 (21); WM #592; deepslate #70; commonwealth |
| 8 | Scale damage to the pack or server | deepslate 0.35; ScGuns global config; TACZ multipliers; TACZ-Balance |
| 9 | Fire rate and animation stay right under ping and low FPS | TACZ #203 (38), #593, #139, #577; SBW 0.8.9.1 fix |
| 10 | Control block damage | TACZ destroy list; SBW `ExplosionDestroy`; ScGuns default off; WM and CrackShot flags |
| 11 | Coexist with first-person model, camera, VR, animation mods | TACZ #230, #81, #178, #780; CGM #463; Flan #77; PB #29 |
| 12 | No dupes or ammo overfill | TACZ 1.1.7-hotfix2; WM #351; SBW 0.8.8; JEG 0.13.0; ScGuns 0.5.5 |
| 13 | Damage works with other mods' armour, mobs, vehicles and hitboxes | TACZ #623, #600, headshot box config; ScGuns #13; SBW #129; WM #367 |
| 14 | Remappable controls, controller, toggles, left hand | TACZ #661, #794, #612, #532, #459; SBW #126, #38; ScGuns #133 |
| 15 | Region, world and permission rules | WM flags; CrackShot `Region_Check` and permissions |
| 16 | Friendly fire and team behaviour | TACZ pass-through option; SBW TDM; WM `Ignore_Teams`; QA setting |
| 17 | Restrict guns by class or progression, per gun | Expedition-Guild #134; commonwealth tiers; CrackShot permissions |
| 18 | Small network cost and quick joins | TACZ #332 and 1.2.0 sync; SBW #11 |
| 19 | Sensible mob reaction to gunfire, with switches | CGM #68; TACZ 1.2.0 aggro toggle; ScGuns #18 |
| 20 | Recipe viewer and in-game information | CGM #37; TACZ 1.2.0 JEI queries and transfer; SBW ponder |

## PROPOSALS FOR PROJECT NUBLAR (recommendations, not findings)

1. Give each gun and each attachment its own item id (or make sure component predicates can select them), and ship item tags per class.
2. Server rules: global, per-gun and per-target damage; block damage and explosives switches; a disabled tag for guns, attachments and ammo; friendly fire from scoreboard teams with a pass-through option; refill on respawn; firing lock.
3. Fire loader block-break and damage events with the shooter as attacker, so claim mods and plugins can cancel them.
4. Server owns ammo and cooldown. Test: swap during reload (number keys, offhand, drag, drop, inventory-sorter auto-refill), death during reload, attachment swap with a full inventory.
5. Test list: relog, respawn, End portal, 150 and 500 ms ping, 20 FPS client, Sodium plus Iris, a first-person model mod, spectator view.
6. Per-shot caps on sound and particles for SPAS-12 and M134.
7. A cheap non-picture-in-picture scope mode.
8. Accessibility is a gap in the evidence, not a solved area: offer toggle/hold options, shake and flash sliders, and remappable keys that accept mouse buttons and modifiers.
