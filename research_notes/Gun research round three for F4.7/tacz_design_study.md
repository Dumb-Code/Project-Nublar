# TACZ design study: what the mod does

Source: `tacz-neoforge-1.21.1-1.2.0-hotfix2.jar`, read on 2026-12-26. It is a NeoForge 1.21.1 port (`META-INF/neoforge.mods.toml`).

How it was read:
- Pack JSON and Lua under `assets/tacz/custom/tacz_default_gun/`. Below, `pack:` means that folder.
- Code decompiled with Vineflower 1.11.2. Class paths below start at `com/tacz/guns/`.
- Nothing was run in game. The TACZ wiki and GitHub were not read.
- This is a description, not a design.

**Licence.** The mod declares "GPL3 / CC BY-NC-ND 4.0" (`neoforge.mods.toml`). The default pack is CC BY-NC-ND 4.0 (`pack:assets/tacz/gunpack_info.json`). NC-ND bars commercial use and sharing edited copies.

The default pack has 70 guns (21 rifle, 15 pistol, 9 sniper, 7 shotgun, 6 SMG, 5 DMR, 5 MG, 2 launcher) and 128 attachments (`pack:data/tacz/index/`).

---

## 1. Crafting

### Blocks and screen

| Block | Size id | Tabs | Table recipe |
|---|---|---|---|
| Gun smith table | own id | pistol, sniper, dmr, rifle, shotgun, smg, rpg, mg, misc | 1 iron block, 4 iron, 3 logs |
| Ammo workbench | `workbench_a`, 1x1x1 | 7 cartridge families | 2 copper, 1 iron, 1 ammo box |
| Attachment workbench | `workbench_c`, 1x2x1 | scope, muzzle, stock, grip, extended_mag, laser | glass, 2 iron, 2 redstone torches, chest |

Sources: `pack:compat_1_21_1/data/tacz/data/blocks/*.json`, `pack:data/tacz/index/blocks/`, `data/tacz/recipe/*.json` in the jar.

- The screen has tabs, a gun pack filter, text search, a "what fits the item in my hand" filter, a preview and have/need ingredient counts (`client/gui/GunSmithTableScreen`).
- The hand filter turns on by itself when you open the table holding a gun, attachment or ammo (`AutoSelectGunSmithTableFilter`, `RenderConfig`).
- Crafting is instant. The result drops as an item entity at the player with no pickup delay (`inventory/GunSmithTableMenu.doCraft`).
- The server checks the recipe, the block's filter and tab, and the materials (same class).
- JEI and EMI plugins exist (`compat/jei`, `compat/emi`).

### Recipe format

Type `tacz:gun_smith_table_crafting`. A list of `materials` (item or tag, plus count) and a `result` (`type` gun, ammo or attachment, `id`, count, tab `group`, and for guns optional default `attachments`). Source: `pack:compat_1_21_1/data/tacz/recipe/gun/m4a1.json`, `crafting/`.

### What things cost (default pack)

All from `pack:compat_1_21_1/data/tacz/recipe/`.

| Item | Cost | Yield |
|---|---|---|
| Springfield 1873 | 10 logs, 3 iron | 1 |
| Glock 17 | 16 iron | 1 |
| M870 | 25 iron, 12 logs | 1 |
| M4A1 | 38 iron, 6 lapis, 8 logs | 1, with a stock |
| RPG-7 | 70 iron, 8 gold, 4 lapis, 10 logs | 1 |
| M95 | 300 iron, 60 gold, 15 diamond, 3 netherite ingot, 5 blaze rod | 1 |
| Minigun | 320 iron, 80 gold, 40 diamond, 10 netherite ingot, 10 blaze rod | 1 |
| 5.56x45 | 15 copper, 3 gunpowder | 45 |
| .50 BMG | 110 copper, 20 gunpowder, 12 lapis, 1 blaze rod | 24 |
| RPG rocket | 3 iron, 30 copper, 12 gunpowder | 3 |
| T1 red dot | 4 iron, 1 redstone, 1 glass | 1 |
| Extended mag 1 / 3 | 16 iron, 4 gold / 32 iron, 12 gold, 3 diamond | 1 |
| Ammo mod HE | 3 crying obsidian, 1 end crystal | 1 |

The mod also adds a gunpowder recipe: 1 flint, 2 sugar, 3 charcoal make 3 (`data/tacz/recipe/gunpowder.json`).

### Packs, gating, creative

- Packs live in `<game>/tacz/` and carry their own data and assets (`resource/GunPackLoader`). Recipes are a normal recipe type.
- A block has a recipe filter file with a whitelist and blacklist (regex allowed). The default allows everything except `tacz:test` (`pack:data/tacz/recipe_filters/default.json`).
- Servers can turn off the filter on the default table (`EnableDefaultGunSmithTableFilter`, `SyncConfig`).
- **No progression gating was found.** No unlocks, research or levels. Advancements exist but only reward (`pack:.../advancement/`). `AbstractGunItem.getLevel` returns 0.
- Loot: the bonus chest gets a Taurus 943 and 38 to 45 rounds (`pack:.../tacz_loot_injectors/`).
- Creative: crafting uses no materials (`doCraft`). Reloads need no ammo. Shots still empty the magazine by default (`CreativePlayerConsumeAmmo=true`, `GunConfig`). There are creative ammo boxes (`item/AmmoBoxItem`).

---

## 2. Upgrading (attachments)

### Slots and fit

Six slots: scope (47 items), muzzle (22), stock (18), extended mag (18), grip (16), laser (7). Source: `pack:data/tacz/index/attachments/`.

A gun accepts an attachment through two layers:
1. The gun data lists `allow_attachment_types` (which slots exist).
2. A tag file per gun lists ids and group tags, such as `#tacz:muzzle` or `#tacz:grip` (`pack:data/tacz/tacz_tags/attachments/allow_attachments/m4a1.json`; 67 entries in that folder).

Also:
- `builtin_attachments`: factory parts (iron sights, stock), some attached by default. They are "virtual" items with no inventory cost (`util/VirtualOemAttachment`).
- `slot_adapters`: risers and rails that open a slot to more parts and shift the mount (`pack:data/tacz/index/slot_adapters/`).
- `exclusive_attachments`: per-gun stat overrides for one attachment (gun data).
- Ammo mods (FMJ, HP, HE, incendiary, slug, overpressure) are attachments in the **extended mag slot**. They also carry a mag level, so ammo type competes with a separate mag item.
- Bayonets are muzzle attachments.

### Stat fields

Final value = (base + sum of `addend`) x max(0, 1 + sum of `percent`) x product of `multiplier`, then an optional script `function` (`resource/modifier/AttachmentPropertyManager.eval`).

| Field | Effect | Example (`pack:data/tacz/data/attachments/`) |
|---|---|---|
| `weight` | adds kg | T1 0.2, ACOG 1.2, 8x scope 2.0 |
| `ads` | aim time, seconds or factor | AFG +0.01; PEQ-15 -0.03; T-Rex brake x1.2 |
| `ads_addend` | older aim-time field | ACOG +0.015; 8x +0.09 |
| `recoil.pitch` / `.yaw` | kick | vertical grip x0.8/0.8; B5 stock x0.68/0.6; AFG yaw x0.75 |
| `inaccuracy` | hip spread | Ursus silencer x1.15; slug x0.6 |
| `aim_inaccuracy` | ADS spread | T1 x0.8; slug x0.1 |
| `sneak_inaccuracy`, `lie_inaccuracy` | stance spread | PEQ-15 sneak x0.5; choke lie x0.6 |
| `rpm` | fire rate | HE x0.85; cannon barrel -115 |
| `damage` | damage | slug x0.75; HP x1.3; overpressure x1.5 |
| `ammo_speed` | muzzle speed | cannon barrel x1.25 |
| `effective_range` | first falloff distance | Vulture silencer x1.25 |
| `armor_ignore` | armor share skipped | HP x0.5; FMJ uses a script |
| `head_shot` | headshot factor | PEQ-6 +0.5; HE sets 1 |
| `pierce` | targets passed | FMJ script (+2 if above 2); HE sets 1 |
| `knockback` | knockback | overpressure x2 |
| `silence` | hearing distance, quiet sound | Phantom -20 blocks and quiet sound |
| `explosion`, `ignite` | on hit | HE explodes; incendiary ignites entities |
| `recoil_push` | pushes the shooter | overpressure |
| `extended_mag_level` | picks mag size 1 to 3 | see below |
| `melee` | damage, range, angle, knockback, wind-up | M9 bayonet 6 damage, 45 degrees |
| `flash_hider`, `smoke_*` | flash and smoke shape | cosmetic |

- A `movement_speed` modifier class exists but no default attachment uses it (`resource/modifier/custom/`).
- Zoom is not a stat. It is in the attachment's display file.

### Extended magazines

The gun holds `extended_mag_ammo_amount: [lvl1, lvl2, lvl3]`. M4A1: 30, then 40/50/60. M870: 5, then 6/7/8. M95: 5, then 6/8/10. Changing or removing the mag drops all loaded ammo back to the player (`network/message/ClientMessageRefitGun`). Some guns list three equal values (SVD 10/10/10), so the upgrade does nothing to capacity there.

### Optics

| Optic | Zoom steps (`display/attachments/*.json`) |
|---|---|
| Iron sights | 1.33 |
| T1 | 1.5 |
| ACOG | 2.5 |
| Elcan | 4.25, 1.25 |
| LPVO 1-6 | 6.25, 3.25, 1.25 |
| Standard 8x | 5, 10 |
| Mk5HD | 5, 25, 1.25 |
| REAP IR | 2.5, 4, white-hot thermal |

V cycles the steps while aiming (`client/input/ZoomKey`).

### Lasers, flashlights, skins

- Laser stats are ordinary modifiers. The beam is visual, with separate first and third person length and width (`client/model/functional/BeamRenderer`). Hue and saturation can be edited per gun.
- No flashlight feature was found. The only "flash light" is the short muzzle-flash light level (`client/particle/MuzzleParticleManager`).
- No skin system for players was found. An item can carry a `GunDisplayId` to swap its look (`api/item/nbt/GunItemDataAccessor`). One attachment "variant" exists (DeltaPoint).

### Refit screen flow

1. Press **Z** with a gun in the main hand. No table is needed (`client/input/RefitKey`).
2. The world stays live (no pause, no blur). The gun view moves to a `refit_view` bone over 0.25 s. Each slot has its own camera bone, so picking a slot flies to that part (`client/animation/screen/RefitTransform`, `client/event/FirstPersonRenderGunEvent`).
3. Slot buttons sit top right. Below is a column of fitting attachments from inventory, 8 per page, plus unload, variant and adapter lists (`client/gui/GunRefitScreen`).
4. A toggle shows stat bars and a fire-mode button (`GunPropertyDiagrams`).
5. A click sends a packet. The server checks the attachment lock and fit, swaps the item, recomputes stats and tells the client to refresh (`ClientMessageRefitGun`, `ClientMessageUnloadAttachment`).

A gun can be attachment-locked by command (`command/sub/AttachmentLockCommand`).

---

## 3. Using (gunplay)

### Core data for eight guns

Source: `pack:data/tacz/data/guns/<id>_data.json`.

| Gun | RPM / modes | Mag (ext) | Damage (near/mid/far) | Falloff at | Headshot | Armor ignore | Speed | Pierce |
|---|---|---|---|---|---|---|---|---|
| M4A1 | 800 auto, semi | 30 (40/50/60) | 7 / 6 / 4.5 | 32, 64 | 1.5 | 0.20 | 270 | 1 |
| M870 | 180 semi, pump | 5 (6/7/8) | 36 / 27 / 18 over 9 pellets | 18, 32 | 1.33 | 0.25 | 150 | 1 |
| M1866 | 350 auto, lever | 5 (7/9/11) | 12 / 9 / 6 | 12, 36 | 1.75 | 0 | 190 | 1 |
| M95 | 151 semi, bolt | 5 (6/8/10) | 75 / 65 / 50 | 75, 150 | 2.5 | 0.75 | 400 | 5 |
| Mk14 | 300 semi; auto 680 | 10 (15/18/20) | 16 / 13.5 / 10.5 (auto -3) | 60, 120 | 1.75 (auto 1.5) | 0.5 (auto 0.3) | 340 | 3 |
| Minigun | 1200 auto, burst | from inventory | 8 / 7 / 6 | 50, 95 | 1.5 | 0.5 | 340 | 2 |
| RPG-7 | 150 semi | 1 | 20 + explosion 120, r 3 | none | 1 | 0 | 80 | 1 |
| M320 | 150 semi | 1 | 10 + explosion 50, r 6 | none | 1 | 0 | 60 | 1 |

- Pellet damage is the listed damage divided by pellet count. An M870 pellet does 4 up close (`EntityKineticBullet.applyShotgunDamageSpread`).
- Real flight speed is double the listed number in blocks per second, because `GlobalBulletSpeedModifier` defaults to 2.0 (`AmmoConfig`, `item/ModernKineticGunScriptAPI.shootOnce`).
- Drop and drag are per tick: gravity 0.15 and friction 0.015 to 0.05 for most guns; RPG 0.015 and 0.005. In water friction is 0.4 (`EntityKineticBullet.tick`). Data pierce 0 is raised to 1.
- Lifetime in seconds: M4A1 0.75, M870 0.6, M95 1.1, RPG 3, M320 5.
- 11 guns change stats by fire mode with `fire_mode_adjust`.

### Spread and handling

| Gun | Stand | Move | Sneak | Prone | Aim | Aim time | Draw | Put away | Sprint-out | kg | ADS move |
|---|---|---|---|---|---|---|---|---|---|---|---|
| M4A1 | 5 | 5.5 | 2.75 | 1.5 | 0.1 | 0.2 | 0.3 | 0.43 | 0.18 | 3.5 | -15% |
| M870 | 3.65 | 3.7 | 3.65 | 3.5 | 3.5 | 0.18 | 0.25 | 0.45 | 0.13 | 3.2 | -20% |
| M1866 | 2.5 | 2.5 | 1 | 1 | 0.12 | 0.19 | 0.6 | 0.57 | 0.1 | 4.0 | -20% |
| M95 | 5 | 5.5 | 3.5 | 2.5 | 0.05 | 0.37 | 1.03 | 0.87 | 0.2 | 10.7 | -40% |
| Mk14 | 5.5 | 6 | 3 | 2 | 0.05 | 0.21 | 0.47 | 0.5 | 0.22 | 5.1 | -15% |
| Minigun | 2.25 | 3 | 2.25 | 2.25 | 0.8 | 0.25 | 1.4 | 0.85 | 0.44 | 15.5 | -50% |
| RPG-7 | 3 | 4 | 2 | 1.5 | 0.25 | 0.2 | 0.75 | 0.73 | 0.2 | 6.3 | -25% |
| M320 | 1.5 | 2.5 | 1 | 0.5 | 0.2 | 0.1 | 1.18 | 1.17 | 0.15 | 3.6 | -10% |

Times in seconds. Source: gun data.

- The aim value applies only when aiming progress is exactly 1. A half-raised gun uses hip spread (`resource/pojo/data/gun/InaccuracyType`).
- Order: aim, prone, sneak, move, stand. Airborne is not penalised unless `UseHipFireInaccuracyWhileAirborne` is on (default off).
- "Spread" feeds vanilla's `Projectile` spread: a triangular offset of up to 0.0172 x value per axis on a unit vector (checked in 1.21.1 vanilla source). 5 is about 4.9 degrees at most per axis. Scripts can override with a fixed pattern (`calcSpread`, `pack:data/tacz/scripts/sp_spread_logic.lua`).
- Shooting is blocked while sprinting until the sprint-out time runs down (`entity/shooter/LivingEntityShoot`).

### Recoil

- Gun data holds `pitch` and `yaw` keyframes of time and a [min, max] value. Each shot picks a random value per key and builds a natural cubic spline from (0,0). Keys are shifted by 30 ms (`resource/pojo/data/gun/GunRecoil`).
- The curve moves the player's **real view angle**, frame by frame (`client/event/CameraSetupEvent`).
- A full curve ends at 0, so a single shot returns to the start. A new shot cancels the old curve, so automatic fire climbs. There is no separate recovery value.
- Scale: attachments, then an aiming factor `1 - p + p / min(sqrt(zoom), 1.5)` (p is aim progress), then the crawl factor (M4A1 0.5, M95 0.1).

Pitch in degrees. Peak and kept values are my own calculation from the curves at mid value, not measured in game.

| Gun | Listed first key | Spline peak | Kept when the next shot fires |
|---|---|---|---|
| M4A1 | 0.55 | 1.44 | 1.12 (75 ms) |
| AK47 | 0.8 | 1.54 | 1.54 (100 ms) |
| M870 | 5.5 | 7.2 | 2.0 (333 ms) |
| M95 | 5.5 | 6.7 | 1.1 (397 ms) |
| Mk14 semi | 1.75 | 2.7 | 0.7 (200 ms) |

The smooth spline overshoots the authored keys, sometimes by more than double.

M95 also pushes the body back (`recoil_push`: ground 0.05, air 0.25, crouch 0.025, prone 0).

### Reload, bolt, heat

| Gun | Kind | Tactical: ammo in / done | Empty: ammo in / done |
|---|---|---|---|
| M4A1 | magazine (script) | 1.40 / 1.87 | 1.87 / 2.2 |
| M4A1 extended | magazine (script) | 1.46 / 2.29 | 2.29 / 2.67 |
| Mk14 | magazine | 1.53 / 2.07 | 1.97 / 2.4 |
| M95 | magazine | 2.8 / 4.07 | 4.93 / 5.23 |
| M870 | per shell | 0.37 in, 0.67 per shell, 0.17 out | 2.13 intro |
| M1866 | per round | 0.6 in, 0.53 per round, 0.27 out | 0.6 in, 1.05 out with lever |
| RPG-7 | magazine | 2.63 / 3.2 | 2.63 / 3.2 |
| M320 | magazine | - | 1.78 / 3.0 |
| Minigun | none | feeds from inventory | |

- Ammo moves at the "ammo in" time, so a cancel before it loads nothing and after it keeps the ammo (`ModernKineticGunItem.defaultTickReload`).
- Per-round reloads can be interrupted and then play the ending (`scripts/m870_gun_logic.lua`).
- Bolt types: closed (+1 in chamber), open, manual. M95 bolt cycle 1.43 s. M870 pump 0.55 s. M1866 lever 0.45 s aiming and 0.22 s from the hip (`scripts/m1866_gun_logic.lua`).
- Per-gun Lua handles reload, bolt, heat and shooting, run server side with error guards (`entity/shooter/GunScriptGuard`).
- Heat is used by one gun. Minigun: max 500, 2 per shot (250 shots), 2.5 s lock, fire rate x1.0 to 1.2 and spread x1.0 to 1.2 as it heats. It cools 3.25 per tick when not held (`minigun_data.json`, `ModernKineticGunItem.inventoryTick`).

### Movement, prone, melee

- Weight slows the player 1.5% per kg of gun plus attachments (`WeightSpeedMultiplier`). Per-gun aim and reload multipliers stack on top (`entity/shooter/LivingEntitySpeedModifier`).
- Prone (C) forces the swimming pose, only on the ground. View is limited to 45 up and 30 down. Servers can disable it (`LivingEntityCrawl`, `SyncConfig`). The minigun cannot.
- Melee and zoom share **V**: melee from the hip, zoom while aiming (`client/input/MeleeKey`, `ZoomKey`).
- Melee is a cone with wind-up, cooldown and knockback. A bayonet or stock replaces the gun's default. M95 default: 5 damage; minigun: 10 (`ModernKineticGunItem.melee`, gun data).
- Keys: LMB fire, RMB aim (hold by default), R reload, Alt+R unload, G fire mode, H inspect, Z refit, O interact, Alt+T config (`client/input/`).

### Ammo

- Ammo is a stacking item per calibre: 5.56 60, .50 BMG 30, 12g 36, rocket 6 (`pack:data/tacz/index/ammo/`).
- Ammo box in iron, gold, diamond holds stack x 3 x level: 180, 360, 540 for 5.56 (`item/AmmoBoxItem`, `AmmoBoxStackSize`). Guns reload straight from boxes. There is also an ammo storage block.
- Magazines are not items.

### Hits, blocks, server settings

- Head shot: hit height within eye height +/- 0.25, or a per-entity box from `HeadShotAABB` (`util/EntityUtil`).
- Armor: each hit is split into two damage calls, one armor-bypassing, sized by `armor_ignore`. Invulnerability time is reset so all pellets land (`EntityKineticBullet.tacAttackEntity`).
- Feedback: 300 ms hit marker, red on headshot, spreading on kill. Separate flesh, head and kill sounds. A kill counter. Damage numbers only when shooting the target minecart (`client/event/RenderCrosshairEvent`, `ClientHitMark`, `client/gui/overlay/KillAmountOverlay`).
- Blocks: bullets break glass and panes by default, up to hardness 1.0. Bells ring. A pass-through list exists (`AmmoConfig`, `event/ammo/`).
- Explosions: RPG destroys blocks; M320 does not (no `destroy_block`). Defaults: `ExplosiveAmmoDestroysBlock` on, fire off, knockback on. Both fuses are 30 s (`AmmoConfig`, gun data).
- Gunfire draws mobs: neutral within 24, hostile within 32 blocks, not when silenced or in creative (`event/GunSoundAngerEvent`).
- No custom gamerules were found. Settings are config files: damage, armor-ignore and headshot global multipliers, team fire, entity ignore list (`config/`). Entities have a `tacz.bullet_resistance` attribute (`init/ModAttributes`).

---

## 4. First person

### Model and animation

- Guns use Bedrock-format geo models with a bundled library (`simplebedrockmodel`). M4A1: 81 bones, 1367 cubes (`geo_models/gun/m4a1_geo.json`).
- Named bones drive behaviour: `iron_view`, `idle_view`, `scope_pos`, `refit_view`, `camera`, `constraint`, `muzzle_pos`, `muzzle_flash`, `shell`, `lefthand_pos`, `righthand_pos`.
- Animations are Bedrock JSON per gun. M4A1 lengths: draw 0.8 s, put away 0.43, reload 2.37 (empty 2.67), inspect 8.87 (empty 10.2). Extended mags have their own reload clips.
- A Lua state machine per gun picks clips (`pack:assets/tacz/scripts/*_state_machine.lua`). Tracks layer: base, bolt caught, aim, main, sprint, gun kick, movement, slide, overheat (`default_state_machine.lua`).
- A display file per gun links model, texture, LOD, HUD icon, animation, script, sounds, flash, shell and third-person scale (`display/guns/m4a1_display.json`).

### Aiming and scopes

- The view matrix blends from the idle bone to the sight bone, so each sight self-aligns. Switching scope views is smoothed (`FirstPersonRenderGunEvent`).
- `ads_preset` files give separate easing curves for x, y, z, rotation and both FOVs (`ads_presets/renew.json`).
- Zoom narrows the **whole world** FOV by the zoom number. The gun has its own FOV (M4A1 60, 40 aimed; scopes override) (`CameraSetupEvent`).
- Scope windows use stencil masking with `ocular` and `division` bones. Optional lens effects and a thermal mode that re-captures entities (`client/model/BedrockAttachmentModel`, `client/renderer/scope/`).
- Mouse sensitivity scales with FOV (MDV 133% by default) (`mixin/client/MouseHandlerMixin`, `ZoomConfig`).

### Motion and effects

| Effect | How | Source |
|---|---|---|
| Camera shake in actions | `camera` bone in the clip. **Off if vanilla View Bobbing is off** | `CameraSetupEvent` |
| Walk and run bob | vanilla hand bob cancelled; clips do it | `FirstPersonRenderGunEvent`, `TickAnimationEvent` |
| Shot sway | 300 ms noise; position part fades out when aiming | `applyShootSwayAndRotation` |
| Jump and land | spring-smoothed vertical offset | `applyJumpingSway` |
| Damage tilt | 10% of vanilla while holding a gun | `GameRendererMixin`, `GunHurtBobTweak` |
| Muzzle flash | 50 ms textured quad with random roll, or particle smoke and flash; light level up to 15 | `MuzzleFlashRender`, `MuzzleParticleManager` |
| Shells | simulated in view space from display values, 1 s life on M4A1, queue of 128 | `ShellRender` |
| Tracers | every round in the default guns (`tracer_count_interval: 0`); first person can be turned off | `EntityBulletRenderer` |

### Crosshair and HUD

- 22 crosshair types including "empty"; default is a dot (`CrosshairType`, `RenderConfig`). It is a fixed image and does not grow with spread.
- Hidden while reloading, on the refit screen, past 90% aim (unless the gun asks for it), or when the animation script hides it (`RenderCrosshairEvent`).
- HUD bottom right: ammo (3 digits), reserve, gun icon, fire mode icon. Turns red when low, empty or overheated. Heat bar for heat guns. It also prints the game and mod version under the ammo (`client/gui/overlay/GunHudOverlay`, `HeatBarOverlay`).

### Client options (`config/client/`)

Hold to aim; hold to crawl; auto reload (off). Crosshair type; hit marker offset; HUD; kill counter and time; first-person tracers; muzzle smoke; laser fade; bullet hole life (400 ticks); hit particles and their distance; hurt tilt; movement-speed FOV off; LOD distance; scope lens, thermal and ocular inflate; VBO options; sound concurrency limits; lazy asset loading; zoom sensitivity and coefficient. An in-game menu needs Cloth Config (`compat/cloth`).

---

## 5. Third person

### Player animation

| Setup | What others see | Source |
|---|---|---|
| Vanilla (no extra mod) | Arm angles for hold and aim only, blended by aim progress. Named sets: `default`, `minigun`. No reload, fire or melee motion found | `api/client/other/ThirdPersonManager`, `client/animation/third/InnerThirdPersonManager` |
| With Player Animator | Full layers: upper loop, lower loop, one-shot, body rotation; 8-tick fades | `compat/playeranimator/` |

- Player Animator is optional. It is not a declared dependency and not bundled (`META-INF/jarjar/`).
- The pack has three sets: rifle, pistol, minigun (`pack:assets/tacz/player_animator/`).
- Rifle set: hold, walk, run, aim, crouch walk, reload, three melees, hip fire, aim fire, riding, and six prone clips.
- Animations stop when sleeping, climbing, swimming or gliding (`PlayerAnimatorCompat.canPlayAnimation`).
- Guns can also show on the off hand and on hotbar slots of the body (`display` fields `offhand_show`, `hotbar_show`; `HumanoidOffhandRender`).

### Model, flash, sound

- A separate LOD model is used for third person and world items. M4A1 LOD: 28 bones, 75 cubes, against 1367.
- `GunLodRenderDistance` defaults to 0, which means the LOD is always used outside first person and GUI (`util/RenderDistance`).
- Others see a muzzle flash (50 ms) and particle flash and smoke anchored to the model's muzzle (`ThirdPersonMuzzleParticleManager`).
- No third-person shell ejection was found in the built-in renderer (`ShellRender` draws only for self).
- Guns have `shoot_3p` and `silence_3p` sounds. The server sends them to players within 64 blocks, less the silencer's reduction (Phantom S1: 44). The shooter is excluded (`sound/SoundManager.sendSoundToNearby`).
- Loudness falls as (1 - distance / range) squared, with engine attenuation off (`client/sound/GunSoundInstance`).
- The shooter's own silenced sound uses a 16-block default instead (`SoundPlayManager.playSilenceSound`).

### F5 view

- The crosshair is not drawn in third person, unless Shoulder Surfing is active (`RenderCrosshairEvent`).
- Aiming still zooms the FOV, and recoil still moves the view (`CameraSetupEvent` has no camera-type check there).

### Compat entries

- `shouldersurfing_plugin.json` points to `compat/shouldersurfing/ShoulderSurfingPlugin`. It tells Shoulder Surfing that guns are aiming items. Recoil goes to its camera; the crosshair shows except in free look.
- `tacz.compat.iris.mixins.json`: one accessor, `UnflushableWrapperAccessor`, plus `compat/iris` for shader buffers. Flash and shells skip the shadow pass.
- `tacz.compat.acceleratedrendering.mixins.json`: `BedrockPartMixin` replaces cube drawing with cached meshes.
- Other compat code: Player Animator, JEI, EMI, Cloth Config, Controllable (gamepad), Carry On (blacklist), Sable (moving structures), OptiFine detection.

---

## 6. Performance facts

| Topic | Fact | Source |
|---|---|---|
| Ballistics | Real entity per bullet and per pellet (9 for M870, 16 for the short double barrel). No hitscan | `shootOnce` |
| Entity | not saved; tracking range 5 chunks; update interval 5; no velocity updates | `EntityKineticBullet.TYPE` |
| Hit test | server side; block ray plus entity search each tick | `onBulletTick` |
| Bullet cap | none found | - |
| Lag handling | player hitboxes kept up to 1000 ms and rewound by ping | `util/HitboxHelper`, `OtherConfig` |
| Client fire | client schedules shots and sends a timestamp; server checks cooldown and a time window (-300 ms to +300 ms plus two ticks) | `LocalPlayerShoot`, `LivingEntityShoot` |
| Traffic per shot | up to three event packets carrying the gun item to tracking players, plus sound and bullet spawn | `network/message/event/` |
| Hurt and kill packets | sent to **everyone in the dimension** | `NetworkHandler.sendToDimension` |
| Distances (blocks) | block-hit effect 128; explosion 192; extra hit particles 64; fire sound 64 | `SyncConfig`, `AmmoConfig`, `RenderConfig`, `GunConfig` |
| Sound caps per entity and sound | hit 1, normal 2, high-frequency 4 | `SoundConfig` |
| Rendering | LOD model; optional VBO paths; lazy asset load; thermal scope captures entities again | `RenderConfig`, `ResourceConfig` |
| Fire rate clamp | attachment-modified RPM clamped to 1200, then heat scales it | `GunData.getShootInterval` |

---

## 7. Limits and likely pain points visible in the files

These are inferences from code and config comments, not collected player reports.

- Config comments point to past trouble:
  - "if you can't shoot at all sometimes": disable the server cooldown check.
  - "flickering black spots" through scopes: ocular inflate.
  - Translucent muzzle smoke and laser fade can misbehave or cost speed under shaders.
  - Bullet speed is doubled globally to "compensate the side effects" of an input fix.
- A pack Lua comment says a weapon switch during reload could crash the client; a guard was added (`m870_gun_logic.lua`).
- Without Player Animator, third person shows no reload.
- Camera animation is silently lost with View Bobbing off.
- Recoil peaks differ a lot from the authored keys, so tuning by the numbers is hard.
- Ammo, attachments and guns are three separate material costs. The top guns cost 300+ iron, with no other gate.
- Several extended mags add nothing to capacity on some guns (equal sizes).
- The version string is always on the HUD (it goes only when the whole HUD is off).
- A warning exists for packs that need conversion between versions (`HideGunPackCompatibilityWarning`).
- Ammo mods and magazines share one slot, so a gun cannot take both as separate items.

---

## Worth knowing for our own design

- One named bone per sight and per refit slot gives self-aligning ADS and a refit camera with no per-gun code.
- Guns are data plus a small script. 70 guns share one item and one bullet class.
- Separate easing per axis for ADS is a cheap way to give each raise a feel.
- Tactical and empty reloads, "ammo in" and "done" as two times, and interruptible shell loading are all plain data.
- Sharing V between melee and zoom saves a key.
- The "items that fit what I hold" filter helps with a large recipe list.
- Spread is all-or-nothing at full aim.
- The crosshair does not show spread.
- Third person depends on an optional mod for most motion.
- One entity per pellet and dimension-wide hit packets are costs to weigh on a busy server.
- Crafting cost is the only progression.
- The pack's art and sound are CC BY-NC-ND 4.0. Check this before taking any TACZ file.

## Not verified

- Anything seen or heard in game: feel, timing, look, sound mix, performance.
- Recoil peak and kept values are calculated, not measured.
- Player opinions and bug reports. No wiki, GitHub or web page was read.
- Differences from the original 1.20.1 Forge build, and whether a newer version exists.
- The full client Lua state machines, scope lens and thermal shaders, and the particle definitions.
- Third-person shells through the external-model renderer.
- Whether `can_slide` does anything. No Java reader of it was found.
- The exact stat bars on the refit screen.
- Most of the 70 guns and 128 attachments were read by script for fields, not one by one.
- How other mods' entities with multiple hitboxes behave under the headshot rule.
