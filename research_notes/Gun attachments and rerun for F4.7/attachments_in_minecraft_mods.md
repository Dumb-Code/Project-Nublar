# Attachments in Minecraft gun mods (as of 2026-12-25)

Tags: [read] = I read the relevant part of the source file or data file in a shallow clone (not necessarily the whole file). [page] = a page fetched through a summarising fetch tool (not verbatim). [search] = search-result summary only. [inference] = my reasoning.

Sources and versions:
- TAC = [TACZ](https://github.com/MCModderAnchor/TACZ/tree/b971bad), MC 1.20.1 Forge 47.3.19, commit b971bad
- CGM = [MrCrayfish's Gun Mod](https://github.com/MrCrayfish/MrCrayfishGunMod/tree/2ddb4d4), 1.19.x Forge branch, commit 2ddb4d4 (2023)
- SBW = [Superb Warfare](https://github.com/Mercurows/SuperbWarfare/tree/1d830be), 1.20.1 Forge 47.3.20, commit 1d830be
- SG2 = [Scorched Guns 2](https://github.com/ribs498/Scorched-Guns-1.20.1/tree/d0daef8), 1.20.1 Forge
- PMC = [PUBGMC](https://github.com/Toma1O6/PUBGMC/tree/f8c341e), 1.12.2 Forge
- FMR = [Flan's Mod Reloaded](https://github.com/FlansMods/FlansModReloaded/tree/ecabe08), 1.20.1 Forge
- PB = Vic's Point Blank (1.20.1 to 26.x, Fabric/Forge/NeoForge; no public source found in round 1)

## 1. How is fitted-attachment state stored, validated and synced?

### Takeaway
Every mod stores it on the gun stack and lets vanilla inventory sync carry it. The safe pattern is TACZ's and SBW's: the client sends only a slot and an id (or inventory index), and the server takes the item from the real inventory and checks compatibility; PUBGMC shows the dupe that comes from skipping that.

### Cited Findings
- TAC (1.20.1 Forge): one NBT compound per slot, key `"Attachment"+TYPE`, holding the full saved attachment ItemStack; its own `tag` carries id, zoom index, laser colour. Unload writes an empty stack. — [read] [GunItemDataAccessor](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java)
- TAC refit packet: `(attachment inventory slot, gun slot, type)`. Server re-reads both stacks, rejects if `AttachmentLock`, checks `allowAttachment`, ignores the client's type in favour of the item's real type, swaps old item into the source slot, recomputes cached properties, drops all loaded ammo if the slot is extended mag, then `broadcastChanges` and a "refresh screen" packet. — [read] [ClientMessageRefitGun](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageRefitGun.java), [Unload](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageUnloadAttachment.java) (unload refuses if `inventory.add` fails)
- TAC "virtual OEM" attachments (factory parts that are not real items) are marked so they are never returned to inventory; the server whitelists which may be installed. — [read] [ClientMessageInstallVirtualAttachment](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageInstallVirtualAttachment.java)
- TAC compatibility is data: per gun a tag list in `tacz_tags/attachments/allow_attachments/<gun>.json` (e.g. `#tacz:scope_sight`, `#tacz:muzzle`, `#tacz:adapter/rail_mid`); tags nest, are expanded with cycle protection and cached. — [read] [AllowAttachmentTagMatcher](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/AllowAttachmentTagMatcher.java), [tags](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/tacz_tags/attachments)
- SBW: packet is `(slot name, attachment id)`; server acts only on the main-hand gun, `canInstall` checks data exists, slot matches, no mount conflict, and id is in the gun's `AvailableAttachments`; survival must own the item, which is consumed before the gun is changed; swapping the magazine returns ammo first. — [read] [AttachmentInstallMessage](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/AttachmentInstallMessage.kt)
- SBW light/laser mode lives in each attachment slot's NBT; the toggle packet carries hotbar slot and gun UUID so lag cannot apply it to another gun. — [read] [ToggleFlashlightMessage](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/ToggleFlashlightMessage.kt)
- CGM: `Attachments` compound on the gun, one saved ItemStack per type. The attachment screen is a real container; `slotsChanged` rewrites the compound. The held gun's hotbar slot is `mayPickup=false`; `stillValid` returns `true` unconditionally; the container keeps a reference to the stack captured at open. — [read] [AttachmentContainer](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/container/AttachmentContainer.java), [Gun.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/Gun.java)
- PMC (1.12.2): `attachments` compound of type to registry-name strings. — [read] [GunAttachments](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/items/guns/GunAttachments.java)
- PMC server ATTACH handler: drops the old attachment as an item entity but does not detach it from the gun; then, only if the client-sent stack is found in inventory, attaches the new one. It also does not call `supports(...)` or check that the packet's type matches the item. — [read] [C2S_PacketAttachmentRequest](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/network/c2s/C2S_PacketAttachmentRequest.java)

### Inferences
- PMC: a crafted ATTACH request naming an item the sender does not hold leaves the old attachment on the gun and also drops a copy: an attachment dupe, and incompatible parts can be fitted. Code reading only, not tested in game. [inference]
- CGM: vanilla number-key swap can move the "locked" held gun while the screen is open, and the container would still write to the old stack reference; a candidate glitch, not verified. [inference]
- On 26.x the equivalent is one immutable data component on the gun (slot to attachment id plus per-slot settings) with codec and stream codec; storing ids, not nested stacks, is enough if attachments carry no per-item state. [inference]

### Gaps
- No documented attachment dupe was found for TACZ, CGM or Point Blank in search. A 2019-era Flan's dupe concerns the gun itself, on SpongeForge 1.12.2 — [search] [SpongeForge #2063](https://github.com/SpongePowered/SpongeForge/issues/2063).

## 2. How do players fit attachments, and what does the UI look like?

### Takeaway
The best-liked flow is a hotkey that opens a refit screen around a large 3D view of the held gun, with slot buttons; crafting happens separately at a bench. Older mods use a chest-like container with a rotatable gun preview.

### Cited Findings
- TAC: refit key default `Z`; the screen animates the first-person gun to a per-slot view, has one button per attachment type, lists compatible parts from inventory, an unload button, and HSV sliders for laser colour. — [read] [RefitKey](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/input/RefitKey.java), [GunRefitScreen](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/gui/GunRefitScreen.java)
- TAC crafting: Gun Smith Table block; attachment recipes are data JSON (`tacz:gun_smith_table_crafting`), e.g. ACOG = 10 iron ingots, 3 amethyst, 8 redstone. — [read] [recipe](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/recipes/attachments/scope_acog_ta31.json)
- CGM: keybind opens a container (attachment slots in a left column, inventory below) with a gun preview that rotates by mouse drag and zooms by scroll; crafting at a Workbench block. — [read] [AttachmentScreen](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/client/screen/AttachmentScreen.java), [WorkbenchRecipe](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/crafting/WorkbenchRecipe.java)
- PB (1.20.1+): weapons and most attachments are made at the Weapon Printer; attachment menu opens with the gun in hand (`Y` when added in 1.5.5, `Alt+Y` from 1.10.0); `V` switches between sights. — [search] [1.5.5](https://modrinth.com/mod/vics-point-blank/version/1.5.5), [1.10.0](https://modrinth.com/mod/vics-point-blank/version/rJ6uNgC0), [guide](https://www.minecraft-guides.com/mod/vics-point-blank/)
- FMR: attachment slot types Barrel, Sights, Stock, Grip, Charm, Generic (plus mecha slots); fitting and painting are done at a modular Workbench with a modification menu and a painting menu. — [read] [EAttachmentType](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/types/attachments/EAttachmentType.java), [menus](https://github.com/FlansMods/FlansModReloaded/tree/ecabe08/src/main/java/com/flansmod/common/crafting/menus)
- FMR paint jobs: data entry of `textureName`, `paintBucketsRequired`, optional `entitlementKey`. — [read] [PaintjobDefinition](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/types/elements/PaintjobDefinition.java)
- WeaponMechanics (Paper plugin): no client UI; its skin selector picks an item model by the set of attachment names; attachments themselves are added by the WeaponMechanicsPlus add-on. — [read] [BaseSkinSelector](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/skin/BaseSkinSelector.java), [WeaponGenerateEvent](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/weaponevents/WeaponGenerateEvent.java)

### Gaps
- UI screenshots were not inspected. Modular Warfare / Shining, Techguns, GunsRPG, Create gun add-ons, CrackShot, original Timeless and Classics (1.16.5/1.18.2) and Just Enough Guns (CGM fork; only an [old source copy](https://github.com/MigaMiDev/OLD-Just-Enough-Guns) surfaced) were not read. Tetra was not researched; its pattern (modular parts stored on one item) is what section 1 already describes. [inference]

## 3. What stat modifiers does each attachment carry (real values)?

### Takeaway
Data-driven mods use a small set of stats (ADS time, recoil, spread, weight, sound radius, velocity, capacity); values are modest, mostly 5 to 35 percent. Every serious mod pairs a benefit with a cost, usually ADS speed or damage.

### Cited Findings
TAC 1.20.1 data ([attachments data folder](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)), all [read]. `addend` is seconds or units added, `multiplier` scales.

| File | Values |
|---|---|
| sight_uh1 (holo) | weight 0.4; ADS +0.03 s |
| scope_acog_ta31 | weight 1.2; `ads_addend` 0.015; display zoom 2.5x |
| scope_lpvo_1_6 | weight 1.3; `ads_addend` 0.03; zoom steps 6.25 / 3.25 / 1.25 |
| scope_standard_8x | weight 2.0; `ads_addend` 0.09 |
| muzzle_silencer_knight_qd | weight 0.35; ADS +0.05; aim spread x0.75; pitch recoil x0.8; `silence.distance_addend` -20; silenced sound; flash_hider 0.2 |
| muzzle_brake_trex | weight 0.6; ADS x1.2; pitch and yaw recoil x0.66 |
| grip_vertical_military | weight 0.25; ADS x1.02; aim spread x0.85; recoil x0.8 both |
| laser_peq15 | weight 0.133; ADS -0.03; aim spread x0.88; sneak spread x0.5 |
| extended_mag_3 | weight 0.8; ADS +0.045; `extended_mag_level` 3 |

- TAC modifier classes: ADS, RPM, damage, headshot, armour ignore, pierce, range, ammo speed, ignite, explosion, knockback, recoil, inaccuracy, aim inaccuracy, silence, weight, movement. — [read] [resource/modifier/custom](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/resource/modifier/custom)
- TAC sound distance defaults: gunfire 64 blocks, silenced 16. — [read] [GunConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java)
- SBW 1.20.1 JSON: ru_silencer velocity +1.5, spread x0.95, weight +0.2, sound radius x0.6, flash scale 0.35; tactical AR stock recoil X x0.94, Y x0.95, weight +0.16; PEQ-15 spread x0.75, sprint transition x1.05, weight +0.2; 1P-78 scope 2.8x, weight +0.24. — [read] [attachments](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/resources/data/superbwarfare/sbw/attachments)
- SBW definition fields include slot, extra slots, mount group and `ConflictsWith`, `RequiresRail`, `RequiresAdapter`, scope raisers that stack; rails let one laser go on top, bottom, left or right. Perks are a separate upgrade system (e.g. AP, HE, incendiary ammo perks). — [read] [AttachmentDefinition](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/data/attachment/AttachmentDefinition.kt), [ModPerks](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/init/ModPerks.kt)
- CGM 1.19: short / medium / long scope FOV modifier 0.7 / 0.5 / 0.25 with slower ADS (x0.95 / x0.95 / x0.9). — [read] [Attachments](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/Attachments.java)
- CGM silencer: silenced sound, mob-aggro sound radius x0.25, damage x0.75. Light stock: recoil modifier 0.3, kick 0.8, spread x0.75, ADS x0.95 (the "modifier" numbers are CGM's own recoil/kick factors). Tactical stock: 0.4 / 0.3 / spread x0.5. — [read] [GunModifiers](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/GunModifiers.java), [ModItems](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModItems.java)
- SG2 1.20.1: silencer sound radius x0.5, damage x0.9 (basic silencer also carries a reduced-damage modifier), ADS x0.9; muzzle brake spread x0.6, ADS x0.9; laser sight spread x0.85. Attachments have durability (silencer 550, advanced 1200, laser 1300, long scope 1600). Slots include magazine, extended barrel, bayonet. — [read] [GunModifiers](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/common/GunModifiers.java), [ModItems](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/init/ModItems.java)
- PMC 1.12.2: muzzle attachments carry vertical and horizontal recoil multipliers and a `silent` flag; separate per-scope mouse sensitivity defaults 2x 0.85, 4x 0.6, 8x 0.35, 15x 0.15. — [read] [ItemMuzzle](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/common/items/attachment/ItemMuzzle.java), [CFGScopes](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/config/client/CFGScopes.java)

## 4. How are scopes rendered, what do they cost, what breaks?

### Takeaway
Cheapest to dearest: FOV change plus 2D overlay or modelled sight; stencil-cut lens; screen-space lens pass; true second world render. TACZ and SBW use a stencil lens with FOV zoom (no second world render) and still carry large Iris-specific code; only the FOV-plus-overlay route needs no raw GL and so survives the Vulkan backend.

### Cited Findings
- CGM: zoom is only a FOV reduction (`event.setFOV(fov - fov*modifier)`); the scope is an ordinary item model with a reticle and vignette texture. — [read] [AimingHandler](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/client/handler/AimingHandler.java), [LongScopeModel](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/client/render/gun/model/LongScopeModel.java)
- TAC: world FOV = magnification curve; the hand/gun model has its own FOV per scope view (`views_fov`); multi-zoom is an index on the scope item. — [read] [CameraSetupEvent](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java), [getAimingZoom](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java)
- TAC lens: stencil buffer masks the `ocular` bones so the reticle (`division` bone) draws only inside the lens. — [read] [BedrockAttachmentModel](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/BedrockAttachmentModel.java)
- TAC "experimental scope lens" (default on): copies the stencil into its own render target and runs a screen-space shader (distortion, chromatic aberration, vignette, tint) after the hands or after Oculus' composite; uses direct `GL11/GL30` calls; bails out in the shader shadow pass or if no stencil attachment. — [read] [ScopeLensRenderer](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/scope/ScopeLensRenderer.java), [ACOG display](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/display/attachments/scope_acog_ta31_display.json)
- TAC night vision (green, white) and thermal (white-hot, black-hot, ironbow) are scope "vision modes"; thermal captures entity draws and can be switched off in config. — [read] [ScopeVisionMode](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/scope/ScopeVisionMode.java), [RenderConfig](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/client/RenderConfig.java)
- TAC FPS report: about 60 to 35 while aiming; workaround `EnableExperimentalScopeLens=false`. — [search, from round 1] [TACZ #801](https://github.com/MCModderAnchor/TACZ/issues/801)
- TAC open/closed scope bugs: black band with Distant Horizons plus shaders (#662), first-person rendering broken with Sable (#780), Veil incompatibility (#795), zoom not zooming (#320). — [read] issue titles via GitHub search: [#662](https://github.com/MCModderAnchor/TACZ/issues/662), [#780](https://github.com/MCModderAnchor/TACZ/issues/780), [#795](https://github.com/MCModderAnchor/TACZ/issues/795), [#320](https://github.com/MCModderAnchor/TACZ/issues/320)
- "Iris breaks TACZ scopes" is listed as an open Iris bug #2467. — [search] [Iris issues](https://github.com/IrisShaders/Iris/issues/2467)
- SBW: stencil lens plus `ScopeLensPostProcessor`; its comment says "Iris suppresses custom core-shader colour writes until its world composite has finished", so it defers its draw; the thermal renderer records existing entity draws (no second entity render) and is skipped when a shader pack is active. — [read] [ScopeLensPostProcessor](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/scope/ScopeLensPostProcessor.kt), [ScopeThermalRenderer](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/scope/ScopeThermalRenderer.kt)
- PB: real PiP scopes (`scopepip` cube, optional `maskTexture`), a per-player toggle to stencil/no-PiP mode with its own `altZoom`, `parallax` settings for reticles, and full-screen `scopeOverlay` for integrated gun scopes only. — [page] [PB scope docs](https://pointblank-docs.pages.dev/attachments/scopes/)
- PB changelogs: PiP did not work with Oculus/shaders in 1.2.3 (workaround `pipScopesEnabled=false`, 2D overlay); 1.7.6 "massively improved" shader compatibility for Iris/Oculus only; 1.10.0 added a no-PiP fallback for performance. — [search] [1.2.3 files](https://www.curseforge.com/minecraft/mc-mods/vics-point-blank/files/5261194), [1.7.6](https://modrinth.com/mod/vics-point-blank/version/4mpmR3We), [1.10.0](https://modrinth.com/mod/vics-point-blank/version/rJ6uNgC0)
- FMR: a scope is an aim-down-sight action with an optional full-screen overlay texture. — [read] [ScopeAction](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/common/actions/nodes/ScopeAction.java), [ClientRenderHooks](https://github.com/FlansMods/FlansModReloaded/blob/ecabe08/src/main/java/com/flansmod/client/render/ClientRenderHooks.java)
- MC 26.2: players can switch between OpenGL (default) and an experimental Vulkan backend; OpenGL is planned for removal; mods with raw OpenGL calls must migrate. — [page] [Fabric 26.2 notes](https://fabricmc.net/2026/06/15/262.html)

### Inferences
- TACZ/SBW scope code (raw GL stencil, FBO blits) would not run on Vulkan as written; a port needs Blaze3D pipeline equivalents. Whether 26.2 Blaze3D exposes stencil was not verified. [inference]
- PiP = a second world render, so with dozens of dinosaurs it can cost close to a whole extra frame of entity work while aiming; it is incompatible with a 100 fps floor. [inference]
- Holo and iron sights need no render trick: a reticle quad in the model at full brightness is enough, with slight parallax error. [inference]

### Gaps
- Vic's Modern Warfare (1.12.2): no usable source on its PiP cost or config. No measured, controlled FPS numbers for any scope method were found. Night-vision scope behaviour under Sodium was not tested.

## 5. How are lasers, flashlights and suppressors implemented?

### Takeaway
Lasers are client-side textured quads from a model bone, usually fixed length, not a ray to the surface. Flashlights are either a custom client light pass (SBW), another mod's dynamic lights, or temporary server light blocks (SG2 does this for muzzle light). Suppressors swap the sound, shrink or hide flash and lower a server-side mob-alert radius.

### Cited Findings
- TAC laser: two crossed additive-style quads from a `laser_beam` bone, full-bright, alpha fade along length, drawn only in first person and third-person right hand; per-attachment length (75 for PEQ-15 first person), width, default colour `0xFF6060`, player-editable colour. No surface raycast or dot in the beam renderer. — [read] [BeamRenderer](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java), [PEQ display](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/display/attachments/laser_peq15_display.json)
- SBW laser: data fields `Bone`, `Locator`, `Length` 64, `Width` 0.012, third-person length 2.0, colour; combined laser/light units cycle laser / light / strobe modes. — [read] [peq_15.json](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/attachments/peq_15.json), [FlashlightMode](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/data/attachment/FlashlightMode.kt)
- SBW flashlight: client-only. Its own collector gathers flashlight, muzzle, world and fire lights, frustum-culls them, caps at the 64 most visible in one screen pass; the emitter origin is raycast back from walls; strobe has an anti-flash option. — [read] [DynamicLightCollector](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/lighting/DynamicLightCollector.kt), [FlashlightHandler](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/lighting/FlashlightHandler.kt)
- SG2 muzzle light: the server places a temporary light block (level 7, 8 ticks; 20 for beam weapons) with block updates. — [read] [TemporaryLightManager](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/event/TemporaryLightManager.java)
- LambDynamicLights (Fabric and NeoForge; HEAD targets 26.4): injects dynamic values into lightmap lookups and must request chunk section rebuilds, "the most critic part performance-wise"; range 7.75 blocks. — [read] [HOW_DOES_IT_WORK](https://github.com/LambdAurora/LambDynamicLights/blob/c09843c/HOW_DOES_IT_WORK.md) (a design note that may predate current code)
- LambDynamicLights v4 takes data-driven item/entity light sources from `assets/<ns>/dynamiclights/`, and has a Java API including a line-light behaviour. — [page] [docs](https://lambdaurora.dev/projects/lambdynamiclights/docs/v4/); [read] [LineLightBehavior](https://github.com/LambdAurora/LambDynamicLights/blob/c09843c/api/src/main/java/dev/lambdaurora/lambdynlights/api/behavior/LineLightBehavior.java)
- [RyoamicLights](https://modrinth.com/mod/ryoamiclights) is an unofficial multiloader port, apparently stale; a Sodium Dynamic Lights page lists 26.4; some "beam" flashlight mods can only make point lights, not cones, through these. — [search]
- TACZ Lights add-on turns its laser glow off under an Iris shader pack. — [search] [TACZ Lights](https://modrinth.com/mod/tacz-lights)
- TAC suppressor: `silence` modifier changes audible distance and selects a separate silenced sound; muzzle data has `flash_hider` and smoke direction fields. — [read] [SilenceModifier](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/resource/modifier/custom/SilenceModifier.java)
- TAC mob alert: if any fitted attachment has the silence modifier, gunfire angers no mobs at all; otherwise neutral and hostile mobs within a configured radius (scaled by the gun) are set to target the shooter, via an entity AABB query per shot event. — [read] [GunSoundAngerEvent](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/event/GunSoundAngerEvent.java)
- CGM: aggro radius = configured unsilenced range scaled by modifiers (silencer x0.25), and the silenced fire sound is used. — [read] [ServerPlayHandler](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/network/ServerPlayHandler.java)
- SBW: `IsSilenced`, `SoundRadiusMultiplier` (0.6), `MuzzleFlashScale` (0.35) on the muzzle part; silenced shots skip part of the muzzle flash effects. — [read] [MuzzleFlashHelper](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/lighting/MuzzleFlashHelper.kt)

### Inferences
- A laser "dot" needs one client block/entity raycast per laser holder per frame; affordable for the local player, so draw dots only for self and short stubs for others. [inference]
- Server light blocks cost block updates and light recalculation and can leak blocks on crash; bad for automatic fire and moving flashlights. [inference]

### Gaps
- SBW's light pass under Sodium/Iris was not verified. Tracer suppression by silencer was not found in the files read.

## 6. How are parts shown/hidden per attachment, and what can the vanilla item model system do?

### Takeaway
Gun mods hide or swap named bones in custom Bedrock/Geo renderers, or render separate attachment models at locator bones. Vanilla 1.21.4+ item model definitions can do the same for fixed models with `composite` plus `condition`/`select` on data components, with no custom renderer.

### Cited Findings
- TAC: each attachment is its own Bedrock model with texture and LOD model, mounted on gun bones; an `attachment_adapter` node and named nodes (`ocular`, `division`, `scope_body`, `laser_beam`) drive behaviour. — [read] [display JSON](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/display/attachments/scope_acog_ta31_display.json), [BedrockGunModel](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/BedrockGunModel.java)
- SBW: attachment model bound to a gun bone named in data (`muzzle_pos`, `scope_pos`, `custom_stock_adapter`). — [read] [attachments](https://github.com/Mercurows/SuperbWarfare/tree/1d830be/src/main/resources/data/superbwarfare/sbw/attachments)
- Item model types: `model`, `composite` (list drawn in the same space), `condition`, `select`, `range_dispatch`, `empty`, `special`, `bundle/selected_item`. Conditions include `has_component`, `component` (predicate), `custom_model_data` flags, `using_item`, `selected`, `view_entity`; selects include `component` (value of a named component), `custom_model_data` strings, `display_context`, `main_hand`. `component` properties date from 1.21.5; a `transformation` field on definitions was added in 26.1. — [page] [Minecraft Wiki](https://minecraft.wiki/w/Items_model_definition)
- NeoForge (docs labelled 26.1) lets a mod register custom item model types (`RegisterItemModelsEvent`) and custom condition, range and select properties; `update` should only fill the render state. — [page] [NeoForge client items](https://docs.neoforged.net/docs/resources/client/models/items)

### Inferences
- Pattern for Nublar: `composite[ base, select(attachment property: scope -> {holo, acog, long, short, nv, irons}), select(muzzle -> {...}), select(under -> {...}), condition(extended mag), ... ]`. Size is the sum of options, not the product, because each slot is its own branch. [inference]
- Vanilla `component` select matches a whole component value, so a single multi-slot component needs a small custom select property (one per slot) or one component per slot. [inference]
- Each Blockbench attachment group has to be exported as its own model JSON in the gun's coordinate space (scripted split); no renderer mixin is needed, so Sodium/Iris/Vulkan see ordinary item quads. [inference]
- Plain item models cannot do a stencil lens, scrolling counters or bone animation; those need `special`/custom renderers. [inference]

### Gaps
- No existing gun mod built purely on 1.21.4+ item definitions was found or read. Fabric's custom item-model property API was not checked. Rotation/element-bound limits of `java_block` models for long scopes were not checked.

## 7. Bugs, exploits, praise and complaints

### Takeaway
Complaints cluster on scope rendering with shaders and other render mods, FPS while aiming, and add-on mods breaking multiplayer refit. Praise goes to 3D refit screens and reticle/scope variety.

### Cited Findings
- TAC #706: refit failed only on a dedicated server, traced by the reporter to an add-on (tacz-tweaks) loading client classes; rolling it back fixed it. — [page] [#706](https://github.com/MCModderAnchor/TACZ/issues/706)
- TAC other attachment issues: [#434](https://github.com/MCModderAnchor/TACZ/issues/434) (cannot refit after removing all), [#233](https://github.com/MCModderAnchor/TACZ/issues/233) (exclusive attachment data not applied). — [search]
- Flan's: crash when putting an attachment in the gun table, fixed by updating. — [search] [#1053](https://github.com/FlansMods/FlansMod/issues/1053)
- TAC is credited for its 3D refit screen and attachments. — [search, from round 1] [9Minecraft comparison](https://guns.9minecraft.net/guides/compare-minecraft-gun-mods/)
- A player report said Point Blank's scope caused motion sickness. — [search, from round 1] [forum thread](https://minecraft-mcworld.com/forums/topic/%E8%AA%B0%E3%81%8B%E3%81%84%E3%81%84mod%E3%82%92%E7%9F%A5%E3%82%8A%E3%81%BE%E3%81%9B%E3%82%93%E3%81%8B%EF%BC%9F%EF%BC%88%E9%8A%83mod%EF%BC%89/)

### Inferences
- Extended-magazine swaps are a known edge case that both TACZ and SBW handle explicitly (eject or return ammo); Nublar needs the same rule or ammo over capacity survives removal. [inference]

### Gaps
- No Reddit or video-comment player opinion was retrievable.

## Proposals for Project Nublar (not findings)

All [inference].
1. State: one data component on the gun, `slot -> attachment id` plus per-slot setting (zoom step, light mode). Server-written only. Packet = gun slot + attachment inventory slot (or "remove slot"); server checks tag-based allow list, gun not firing/reloading, inventory room before removal; on magazine removal return excess rounds first.
2. Rendering parts: vanilla item definitions with `composite` and one select per slot; no custom gun renderer for parts. Attachment meshes exported per outliner group.
3. Scopes, v1: ADS = FOV change plus sensitivity scaling. Irons and holo: modelled, emissive reticle quad. ACOG/short/long: FOV plus a 2D HUD overlay texture with reticle, hide the gun model at full ADS. No PiP, no stencil, no raw GL.
4. Night-vision scope: overlay with green tint while scoped plus a client-only brightness lift through existing vanilla night-vision/lightmap mechanisms (check 26.2 sources first); no custom post shader. Skip thermal.
5. Laser: one client quad beam plus a dot from a client raycast for the local player; short beam without dot for others; cap visible lasers.
6. Flashlight: do not place light blocks. Optional integration with a dynamic-light mod through its resource-pack `dynamiclights` data, else a cosmetic lens glow; a true cone is out of scope.
7. Suppressor: separate sound event, shorter sound range, smaller or no flash, and a smaller dinosaur-hearing radius (scaled, not zero as TACZ does); route through the mod's existing AI alert mechanism if there is one.
8. Stats: few, data-driven, 5 to 35 percent, each with a cost. Cache the combined stats per component value, not per tick.
9. Fitting UI: one screen with a large rotatable gun preview and slot buttons, at a hotkey or a bench (lead's choice).
10. Parts that are gameplay and not passive stats (M203-style launcher, shield, DAN-Inject barrels, Marlin ammo holder) should be their own fire modes or slot entries, decided per gun.
