# Minecraft 26.2 views, player animation mods, camera mods and gun presentation

Tags used: [code] = read in source; [computed]; [search] = search-result summary only; [inference]; [unverified].

Path roots:
- V = Minecraft 26.2 decompiled sources (mojang names), from the minecraft-modding tool cache, `net/minecraft/...`.
- R = `/home/user/Project-Nublar` (repo, read only).
- NeoForge = 26.2.0.93 sources jar from https://maven.neoforged.net/releases/net/neoforged/neoforge/26.2.0.93/ and patches from https://github.com/neoforged/NeoForge/tree/26.2.x/patches
- Mod sources = shallow clones on 2026-12-25; the commit is given in each link.

## 1. What exact vanilla and loader hooks exist in 26.2 to pose arms and draw held guns in first and third person?

### Takeaway
Third person: the pose is `HumanoidModel.ArmPose` chosen in `AvatarRenderer.getArmPose`; NeoForge allows a custom pose natively, Fabric needs a mixin. First person is a separate path (`ItemInHandRenderer`) that model poses never touch. In vanilla F5 back view the screen centre already lies on the eye's aim line but no crosshair is drawn; inside this mod's vehicles that is not true.

### Cited Findings

Camera and aim (all [code])
- `Camera.alignWithEntity` (V client/Camera.java:246-292): sets rotation and eye position from the camera entity; `detached = !cameraType.isFirstPerson()`; if mirrored (front view) rotation becomes yaw+180, -pitch; distance is 4.0 or the `camera_distance` attribute times entity scale (the larger of rider and living mount); then `move(-getMaxZoom(d), 0, 0)`.
- `Camera.getMaxZoom` (V:294-313): 8 rays from corners offset 0.1, `ClipContext.Block.VISUAL`, no fluids, shortens the distance. `move`, `setRotation`, `setPosition` are `protected` (V:331-355).
- `CameraType` = FIRST_PERSON, THIRD_PERSON_BACK, THIRD_PERSON_FRONT (mirrored) (V client/CameraType.java).
- `Attributes.CAMERA_DISTANCE`: default 4.0, range 0 to 32, synced (V world/entity/ai/attributes/Attributes.java:35-37).
- Crosshair: `Hud.extractCrosshair` draws only when `getCameraType().isFirstPerson()` (V client/gui/Hud.java:439-446).
- Pick: `Minecraft.pick` (V client/Minecraft.java:2936) calls `LocalPlayer.raycastHitResult` (V client/player/LocalPlayer.java:1237); the static `pick` (1257) casts from `cameraEntity.getEyePosition` along `getViewVector`. The camera position is never used, in any view.
- `ServerboundUseItemPacket` carries `yRot`, `xRot` (V network/protocol/game/ServerboundUseItemPacket.java:18; MultiPlayerGameMode.useItem :377).
- First-person hands are drawn only when the camera type is first person, the player is not sleeping, HUD is shown and not spectator (V client/renderer/GameRenderer.java:338-343).
- FOV: `AbstractClientPlayer.getFieldOfViewModifier(firstPerson, effectScale)` (V client/player/AbstractClientPlayer.java:92) is multiplied into the FOV option; `Camera.tickFov` lerps it by 0.5 per tick and clamps it to 0.1..1.5 (V client/Camera.java:160-174). Bow shrinks it by up to 15%; scoping in first person returns 0.1.

Third-person arms (all [code])
- `AvatarRenderer.getArmPose` (V client/renderer/entity/player/AvatarRenderer.java:80-139): empty = EMPTY; charged vanilla crossbow (and not swinging) = CROSSBOW_HOLD (checks `Items.CROSSBOW`, so a custom item never gets it by itself); while using an item its `ItemUseAnimation` picks BLOCK, BOW_AND_ARROW, THROW_TRIDENT, CROSSBOW_CHARGE, SPYGLASS, TOOT_HORN, BRUSH, SPEAR; else SPEAR for spears, else ITEM. A two-handed main-hand pose forces the off hand to ITEM/EMPTY.
- `HumanoidModel.ArmPose` (V client/model/HumanoidModel.java:488-527): flags `twoHanded`, `affectsOffhandPose`. CROSSBOW_HOLD, CROSSBOW_CHARGE, BOW_AND_ARROW are (true, true). SPEAR also has `animateUseItem` for the item.
- `HumanoidModel.setupAnim` (V:209-340) order: head from state; limb swing; passenger (arms -36 degrees, legs folded, :233); arm poses; `setupAttackAnimation` (:436, twists body and arms when `attackTime > 0`); crouch (arms +0.4 rad); `AnimationUtils.bobModelPart` on both arms (not for SPYGLASS); swim lerp of the arms (:297), skipped only for SPEAR or the attacking arm. So a gun pose is overridden while swimming.
- Head pitch drives the arms: BOW_AND_ARROW `xRot = -pi/2 + head.xRot` (V:353-357); `AnimationUtils.animateCrossbowHold` (V client/model/AnimationUtils.java:11-18): holding arm `xRot = -pi/2 + head.xRot + 0.1`, `yRot = -0.3 + head.yRot`; support arm `xRot = -1.5 + head.xRot`, `yRot = 0.6 + head.yRot` (mirrored for left-handers).
- Item in hand: `ItemInHandLayer.submitArmWithItem` (V client/renderer/entity/layers/ItemInHandLayer.java:30): `translateToHand` on the arm, rotate X -90 then Y 180, translate (1, 2, -10)/16, then the item state. `ArmedEntityRenderState.extractArmedEntityRenderState` (V client/renderer/entity/state/ArmedEntityRenderState.java:41-55) resolves the item with THIRD_PERSON_RIGHT/LEFT_HAND display contexts for every living entity.
- `PlayerItemInHandLayer` draws `heldOnHead` items (spyglass) at the eye (V :38-70).

First person (all [code])
- `ItemInHandRenderer.submitHandsWithItems` (V client/renderer/ItemInHandRenderer.java:347) and `submitArmWithItem` (:428). Nothing is drawn while `player.isScoping()` (:440). Bow/crossbow handling is item-specific (`Items.BOW`, `Items.CROSSBOW`).
- Bare arms go through `renderPlayerArm` (:256) to `AvatarRenderer.renderRightHand/LeftHand` to `renderHand` (AvatarRenderer:247-266), which calls `arm.resetPose()` and sets `zRot` 0.1. Third-person arm mixins therefore do not affect first-person arms.

Loader hooks
- NeoForge `IClientItemExtensions.getArmPose(entity, hand, stack)` (client/extensions/common/IClientItemExtensions.java:70); patched `AvatarRenderer.getArmPose` returns it before vanilla logic. [code]
- NeoForge `ArmPose` is extensible (enum extensions) with an `IArmPoseTransformer.applyTransform(model, state, arm)` called from a `default:` branch in `poseRightArm/LeftArm`. [code: HumanoidModel.java.patch, client/IArmPoseTransformer.java]
- NeoForge `applyForgeHandTransform(...)` replaces the first-person item transform; events `RenderHandEvent`, `RenderArmEvent` (cancellable), `RenderPlayerEvent.Pre/Post`, `ComputeFovModifierEvent`, `ViewportEvent.ComputeFov`, `ViewportEvent.ComputeCameraAngles` (yaw, pitch, roll; fired before the camera is placed), `CalculateDetachedCameraDistanceEvent` (distance only), `InputEvent.InteractionKeyMappingTriggered.setSwingHand(false)`. [code]
- Fabric API 0.161.0+26.2: no arm-pose API (no `ArmPose` in fabric-rendering-v1 25.3.3 or fabric-item-api-v1 14.5.0 sources). HUD: `HudElementRegistry`. [code]
- A 26.2 gun port does it this way on Fabric: mixin `AvatarRenderer.getArmPose(Avatar, HumanoidArm)` HEAD returning CROSSBOW_HOLD, plus `ArmedEntityRenderState.extractArmedEntityRenderState` TAIL for mobs; NeoForge uses `getArmPose` returning CROSSBOW_HOLD. [code] [JEG port, minecraft_version=26.2](https://github.com/maoruiQa/just-enough-guns-neoforge/tree/73bc153/src/client/java/ttv/migami/jeg)

This mod today (all [code])
- Mixins on both loaders under `R/{fabric,neoforge}/src/main/java/net/dumbcode/projectnublar/mixin/`: `CameraMixin` (inject in `Camera.alignWithEntity` at the first `getCameraType` call and at TAIL), `HumanoidModelMixin` (`setupAnim` TAIL, rider limbs), `AvatarRendererMixin` (`extractRenderState` TAIL), `LivingEntityRendererMixin` (rider tilt, shadow), `AbstractClientPlayerMixin` (`getFieldOfViewModifier`, boost FOV), `ItemInHandRendererMixin` (hides the empty hand at the wheel), `MinecraftMixin` (frame count only).
- `R/common/src/main/java/net/dumbcode/projectnublar/client/vehicle/RiderPose.java`: `handsAreFree` is false only when using an item, reading a two-handed map or holding a charged vanilla crossbow. When true, `poseLimbs` takes over the outer arm (`hangStill` then roll 26 degrees), and on a shared bench the inner arm.
- `VehicleView.java`: modes VANILLA, WHEEL, OUTSIDE. `wheelMode()` (driver, first person, hands free) puts the camera over the wheel; `handsStayOnWheel` excludes only items in use, map, crossbow and throwables. The code comment says the wheel camera can look up to 38 degrees aside from where the player aims. OUTSIDE mode pivots on the vehicle's `viewTarget`, not on the rider's eye.
- `DriverHandsLayer.java` draws the driver's arms with its own `PlayerModel` instances.
- GeckoLib items: `GeoMultiBlockItem.createGeoRenderer` gives a `SimpleGeoItemRenderer extends GeoItemRenderer` (no animations). GeckoLib 5.5.8. No gun items exist yet.
- `client/renderer/IrisHook.java` calls `IrisApi.isShaderPackInUse` by reflection.

### Inferences
- [computed] In vanilla THIRD_PERSON_BACK the camera sits on the line `eye - forward * d`, so the screen centre is exactly the eye ray, also when pulled in by walls. A gun needs only to draw a crosshair there. In front view no aiming is possible.
- [inference] With a gun in hand, the current mod code would treat a rider's hands as free: the vehicle mixin would overwrite the gun pose on the outer arm, and a driver would get wheel hands and the wheel camera. Guns must be added to `RiderPose.handsAreFree` (and so to `wheelMode`).
- [inference] Riders in third person in a park vehicle cannot use the screen centre as the aim point (pivot is the vehicle). They need the projected-crosshair method of section 4.
- [inference] A custom `scope` cannot rely on `isScoping()` (spyglass); it needs its own hand hiding, and its zoom in `getFieldOfViewModifier` is limited to 10x by the 0.1 clamp.
- [inference] Firing on the attack key swings the arm and twists the body in third person; the swing must be suppressed.

### Gaps
- The 26.2 class read for player render state is `AvatarRenderState`; no `PlayerRenderState` was looked for.
- Fabric equivalent of cancelling the attack swing was not read.
- How GeckoLib 5.5.8 submits an item through `ItemStackRenderState` was not read (no GeckoLib jar on disk). [unverified]
- Iris hand-pass behaviour with a custom first-person renderer was not checked. [unverified]

## 2. How do the main player animation, camera and model mods change the player, and what must a gun mod avoid touching?

### Takeaway
Most animation mods write into the vanilla `PlayerModel` parts at or after `setupAnim`, or take over first person through `ItemInHandRenderer`. A gun that sets only a vanilla arm pose, draws through the normal item pipeline and draws first-person arms through `renderRightHand/LeftHand` stays inside what they expect.

### Cited Findings

Popularity and 26.2 builds (Modrinth total downloads and version API, read 2026-12-25; "yes" = a 26.2 file exists for Fabric and NeoForge unless noted). Source for each row: `https://modrinth.com/mod/<slug>`; search and ranking via [Modrinth API](https://api.modrinth.com/v2/search).

Animation and model mods
| Mod (slug) | Downloads | 26.2 |
|---|---|---|
| not-enough-animations | 99.3M | yes |
| 3dskinlayers | 89.4M | yes |
| capes | 25.7M | Fabric only |
| wavey-capes | 20.2M | yes |
| better-combat | 18.2M | yes |
| yes-steve-model | 17.3M | no (26.1.2) |
| first-person-model | 15.5M | yes |
| emotecraft | 8.4M | yes (beta) |
| punchy-fpa / punchymoves | 8.3M / 0.6M | yes / beta |
| crawl; combat-roll | 8.2M; 7.2M | yes; yes |
| hold-my-items | 6.4M | yes |
| female-gender | 4.2M | yes |
| epic-fight | 4.1M | no (latest 1.21.1 NeoForge) |
| player-animation-library | 3.9M | yes (1.3.1 beta) |
| parcool | 3.6M | no |
| custom-player-models | 3.4M | yes |
| better-animations-collection | 3.3M | yes |
| figura | 1.9M | no (latest 1.21.4) |
| essential (cosmetics) | not in top list | yes |
| fresh-animations (pack), entity-model-features, entitytexturefeatures | pack / not ranked | yes |
| playeranimator (KosmX) | - | no (latest 1.21.1); replaced by Player Animation Library |
| bendy-lib | - | no; `bendable-cuboids` has 26.2 beta |
| cosmetica; ismah; smoothplayeranimations; cpa | 1.0M; 0.5M; 0.15M; 0.1M | yes |
| curios (back slot) | - | NeoForge only |
| accessories, trinkets | - | no |
| carry-on; geckolib; azurelib | -; 82.8M; 12.7M | yes |

Camera, zoom, replay mods
| Mod (slug) | Downloads | 26.2 |
|---|---|---|
| zoomify | 77.0M | yes |
| freecam | 24.6M | yes |
| better-third-person | 23.4M | no (latest 1.21.8) |
| replaymod | 20.0M | Fabric |
| shoulder-surfing-reloaded | 13.6M | yes (5.4.1; Forge too) |
| just-zoom; ok-zoomer | 11.2M; 5.4M | yes; yes |
| cameraoverhaul | 7.1M | yes |
| leawind-third-person | 3.2M | yes (beta) |
| real-camera | 0.67M | yes (beta) |
| do-a-barrel-roll | - | Fabric only |
| flashback | - | Fabric only |
| perspective-api; countereds-smooth-f5 | 0.14M; 0.76M | yes (beta); yes |

CurseForge figures (search summaries only, [search]): Shoulder Surfing Reloaded 65.6M ([project](https://www.curseforge.com/minecraft/mc-mods/shoulder-surfing-reloaded)); Better Third Person over 23M per an article ([Sportskeeda](https://sportskeeda.com/minecraft/this-minecraft-mod-improves-vanilla-third-person-view)); Epic Fight team total 33.9M ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/epic-fight-mod)).

How each changes the player (all [code] unless tagged)
- Player Animation Library: `PlayerModelMixin` priority 2001 on `PlayerModel.setupAnim` RETURN, writes head, torso, arms and legs only while its animation manager is active; wraps `translateToHand` so the held item follows the animated arm; puts the manager into `AvatarRenderState` in `extractRenderState`. [PlayerModelMixin](https://github.com/ZigyTheBird/PlayerAnimationLibrary/blob/4fdad2d/minecraft/src/main/java/com/zigythebird/playeranim/mixin/PlayerModelMixin.java)
- PAL first person: modes NONE, VANILLA, THIRD_PERSON_MODEL; on 26.2 it cancels `ItemInHandRenderer.submitHandsWithItems` while an active animation has fully taken over first person. [mixin](https://github.com/ZigyTheBird/PlayerAnimationLibrary/blob/4fdad2d/minecraft/src/26.2/common/java/com/zigythebird/playeranim/mixin/v26_2/firstPerson/ItemInHandRenderer262Mixin.java) Factories register with an id and a priority ([PlayerAnimationFactory](https://github.com/ZigyTheBird/PlayerAnimationLibrary/blob/4fdad2d/minecraft/src/main/java/com/zigythebird/playeranim/api/PlayerAnimationFactory.java)).
- Better Combat: item poses and attack animations through PAL; acts only on items with weapon attributes. Its fallback assigns them by id regex, but only to items with an ATTACK_DAMAGE modifier (melee table) or `ProjectileWeaponItem`s whose id matches `two_handed_crossbow`/`two_handed_bow`. The melee table includes `staff|wand|sceptre|stave|rod`, `spear`, `axe`, `knife`. On by default (`fallback_compatibility_enabled = true`). [WeaponAttributesFallback](https://github.com/ZsoltMolnarrr/BetterCombat/blob/d7ad3c2/common/src/main/java/net/bettercombat/logic/WeaponAttributesFallback.java), [FallbackConfig](https://github.com/ZsoltMolnarrr/BetterCombat/blob/d7ad3c2/common/src/main/java/net/bettercombat/config/FallbackConfig.java)
- Not Enough Animations: injects `ItemInHandLayer.submitArmWithItem` HEAD (cancellable) and poses; knows BOW_AND_ARROW, CROSSBOW_CHARGE, CROSSBOW_HOLD as two-handed; has a `clampCrossbowAnimations` option. [ItemInHandLayerMixin](https://github.com/tr7zw/NotEnoughAnimations/tree/1215783/src/main/java/dev/tr7zw/notenoughanimations)
- First-person Model: renders the third-person body in first person, so the third-person arm pose and third-person item transform are what the player sees. It can fall back to vanilla hands per item (`autoVanillaHands` config list) or be switched off by any mod through `FirstPersonAPI.registerPlayerHandler(ActivationHandler{ boolean preventFirstperson(); })`; `isRenderingPlayer()` tells layers to skip head items. [API](https://github.com/tr7zw/FirstPersonModel/tree/5b736bf/src/main/java/dev/tr7zw/firstperson/api), [LogicHandler](https://github.com/tr7zw/FirstPersonModel/blob/5b736bf/src/main/java/dev/tr7zw/firstperson/LogicHandler.java)
- Customizable Player Models: `PlayerModel.setupAnim` RETURN at priority 999999, hooks `renderRightHand/LeftHand`; copies `state.leftArmPose/rightArmPose` into its own enum BY NAME and returns EMPTY for an unknown name. So a NeoForge custom ArmPose looks like empty hands to CPM models, a vanilla one does not. [PlayerModelSetup.ArmPose.of](https://github.com/tom5454/CustomPlayerModels/blob/8cdeda4/CustomPlayerModels/src/shared/java/com/tom/cpm/shared/model/render/PlayerModelSetup.java), [PlayerModelMixin](https://github.com/tom5454/CustomPlayerModels/blob/8cdeda4/CustomPlayerModels-26.2/src/platform-shared/java/com/tom/cpm/mixin/render/PlayerModelMixin.java)
- Real Camera: camera bound to the model in first person; can cancel `ItemInHandRenderer` (its "disable hands" config). [MixinItemInHandRenderer](https://github.com/xTracr/RealCamera/blob/c01b918/common/src/main/java/com/xtracr/realcamera/mixin/MixinItemInHandRenderer.java)
- Shoulder Surfing Reloaded: see section 4.
- Camera Overhaul: injects `Camera.alignWithEntity` before `getMaxZoom` and at RETURN; adds tilt, avoiding `setRotation`. [CameraMixin](https://github.com/Mirsario/Minecraft-CameraOverhaul/blob/ca5c4cb/src/main/java/mirsario/cameraoverhaul/mixins/CameraMixin.java)
- Freecam: hooks `Camera.setEntity` and makes another camera entity. [CameraMixin](https://github.com/MinecraftFreecam/Freecam/blob/807d14a/common/src/main/java/net/xolt/freecam/mixins/CameraMixin.java)
- Female Gender Mod: adds its own render state data in entity `extractRenderState` and draws extra geometry. No arm mixin seen. [code, partial](https://github.com/FemaleGenderMod/FemaleGenderMod/tree/d512550)
- Flashback records the server packet stream; client-only effects are not packets. It has an `ignored_custom_packets` setting (empty by default) and a `writeCustomSnapshot` method mods can mixin. [Recorder](https://github.com/Moulberry/Flashback/blob/d89ce99/src/main/java/com/moulberry/flashback/record/Recorder.java)

### Inferences
- [inference] Order of model writers: vanilla pose, then this mod's `setupAnim` TAIL injects, then PAL (2001) and CPM (999999). Animation mods win while they animate. That is acceptable: a gun mod should not fight an emote; it should block or interrupt emotes on fire if needed, not out-prioritise them.
- [inference] Avoid: replacing the `PlayerModel`/renderer, own `PlayerModel` for first-person arms (CPM, cosmetics and skin layers are lost; `DriverHandsLayer` does this today), cancelling `ItemInHandLayer` globally, moving `ModelPart.x/y/z` without restoring, drawing the gun from a separate render layer instead of the item pipeline (PAL's hand following and FPM hiding are lost).
- [inference] 3D Skin Layers, capes and wavey-capes follow or ignore arm parts; low risk. [unverified]
- [inference] The park staff electric rod will be given Better Combat's "wand" attributes if it has attack damage and "rod" or "staff" in its id. Ship an explicit `weapon_attributes` data file or a name that does not match.
- [inference] Replay mods: every shot, reload start, tracer and muzzle flash must come from synced state or a server packet, never only from the local input handler; test seeking.

### Gaps
- Epic Fight (replaces player rendering in battle mode), Yes Steve Model (closed/obfuscated, replaces model), Figura (Lua can hide or move arms), Essential cosmetics, Punchy!, Hold My Items: source not read. [unverified]
- Mo' Bends and Trainguy's Animation Overhaul: no Modrinth project, no 26.x build found ([search](https://www.minecraft-guides.com/mod/trainguys-animation-overhaul/)). [unverified]
- Fresh Animations + EMF: whether it re-animates the player (it targets mobs; player packs exist) was not checked. "EMF Compat: Not Enough Animations" exists, which shows EMF player models conflict with NEA. [inference]
- ParCool, Carry On internals not read. Carry On: TACZ only adds gun items to Carry On's blacklist [code](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/init/CompatRegistry.java).

## 3. How do TACZ and other gun mods pose arms and achieve compatibility, and where do they still fail?

### Takeaway
All of them override the arms in code at the end of model setup (or through NeoForge's ArmPose) and add per-mod patches. None of the read gun mods solves compatibility generically; issue trackers show recurring conflicts with First-person Model, Shoulder Surfing and Better Combat.

### Cited Findings
TACZ (Forge 1.20.1 main; NeoForge 1.21.1 branch; community Fabric port) [code](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns); no 26.x build (Modrinth latest 1.21.1)
- Arms: `HumanoidModel.setupAnim` TAIL; skips if PlayerAnimator drives third person or in a first-person hand draw; built-in animations `default` (yRot -0.3/+0.8 with head, xRot -1.4 with head; aiming -0.35 and -1.6) and `minigun` (body turned 0.8 rad, arms at the hip), others registrable by name ([ThirdPersonManager](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/api/client/other/ThirdPersonManager.java)).
- Optional PlayerAnimator layers for gun packs: lower body, upper loop, one-shot fire and reload (including lying variants), rotation; first-person mode DISABLED so they never touch first person. Disabled while sleeping, climbing, swimming, gliding. Reload and fire are played for other players from gun events ([AnimationManager](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/compat/playeranimator/animation/AnimationManager.java)).
- `PlayerModel.setupAnim` TAIL zeroes arm rotations during its own first-person hand draw, so other mods' rotations do not leak into the hands ([PlayerModelMixin](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/mixin/client/PlayerModelMixin.java)).
- `ItemInHandLayer`: cancels the left-hand item while a gun is in the main hand; records the drawing entity so the muzzle world position is captured for third-person particles ([ItemInHandLayerMixin](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/mixin/client/ItemInHandLayerMixin.java)).
- Shoulder Surfing: registers all guns as adaptive items; hides its own crosshair logic when SSR draws one ([compat](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/java/com/tacz/guns/compat/shouldersurfing)). It uses the pre-5 `registerAdaptiveItemCallback` API; SSR 5 changed the API and TACZ crashed with it ([#708](https://github.com/MCModderAnchor/TACZ/issues/708); SSR side [#443](https://github.com/Exopandora/ShoulderSurfing/issues/443)).
- Other compat: Iris/Oculus, Optifine, Carry On, Controllable, Cloth, JEI/EMI, KubeJS. No First-person Model, Epic Fight or Better Combat code in the compat folder of the trees read; the Fabric port adds Zoomify compat ([TACZ-Refabricated](https://github.com/Sh1roCu/TACZ-Refabricated/tree/4b8dc17)).
- Issue titles (GitHub search; bodies not read): open FPM breakage [#386](https://github.com/MCModderAnchor/TACZ/issues/386); open FPM-side [FirstPersonModel #485](https://github.com/tr7zw/FirstPersonModel/issues/485); open Better Combat rendering [#283](https://github.com/MCModderAnchor/TACZ/issues/283); open SSR [#580](https://github.com/MCModderAnchor/TACZ/issues/580), [#602](https://github.com/MCModderAnchor/TACZ/issues/602), [#648](https://github.com/MCModderAnchor/TACZ/issues/648); closed "third person crosshair doesn't line up" [#114](https://github.com/MCModderAnchor/TACZ/issues/114); crosshair not hidden [#591](https://github.com/MCModderAnchor/TACZ/issues/591); PlayerAnimator spasm with another mod [#705](https://github.com/MCModderAnchor/TACZ/issues/705); paper-doll / Yes Steve Model extra player [#406](https://github.com/MCModderAnchor/TACZ/issues/406). Third-party add-ons exist to fix SSR ("Third Person Shooting: Zero", 0.35M) and add third-person movement ("TACtical Movement") on Modrinth.

Superb Warfare (Forge 1.20.1 tree; released up to 1.21.1) [code](https://github.com/Mercurows/SuperbWarfare/tree/1d830be)
- `IClientItemExtensions.getArmPose` plus custom `ArmPose`s (minigun, one hand, ...); default guns use CROSSBOW_CHARGE when sprinting, empty or reloading, else BOW_AND_ARROW. So reload and sprint carry are visible to others with vanilla poses only ([PoseTool.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/PoseTool.kt)). Its minigun pose: right arm xRot = 40 degrees + head, left arm clamped forward.
- Seat poses (pilot, tow, climb) in a `HumanoidModel.setupAnim` TAIL mixin.

MrCrayfish's Gun Mod (old Forge) [code](https://github.com/MrCrayfish/MrCrayfishGunMod/tree/2ddb4d4)
- `GripType` (one_handed, two_handed, mini_gun, bazooka...) each with `IHeldAnimation`: arm rotation, whole-player pre-render transform, held item transform, first-person arms, off-hand. Applied at `PlayerModel.setupAnim` TAIL, sleeves copied; resets arm positions after `RenderPlayerEvent.Post`. Muzzle flash drawn in the item render per shooter entity; reload flag is synced data.
- Forks: Scorched Guns adds a swimming/gliding gun pose and a separate vehicle pose mixin (priority 1100) ([code](https://github.com/ribs498/Scorched-Guns-1.20.1/tree/d0daef8/src/main/java/top/ribs/scguns/mixin/client)); old Just Enough Guns keeps the GripType system ([code](https://github.com/MigaMiDev/OLD-Just-Enough-Guns)). SSR had to restore CGM compat after a refactor ([#188](https://github.com/Exopandora/ShoulderSurfing/issues/188), [#202](https://github.com/Exopandora/ShoulderSurfing/issues/202)).

Just Enough Guns 26.2 port (maoruiQa, unofficial) [code](https://github.com/maoruiQa/just-enough-guns-neoforge/tree/73bc153)
- CROSSBOW_HOLD for every gun on both loaders; first person via `applyForgeHandTransform` and a GeckoLib arms layer, with hand-tuned per-gun and per-scope offset tables. Hitscan origin is the eye.

Flan's Reloaded [code, not analysed](https://github.com/FlansMods/FlansModReloaded/tree/ecabe08): 1.20-era; client item extensions for guns. Vic's Point Blank: no public source; Modrinth latest 2.2.0 for 26.1.2 Fabric ([page](https://modrinth.com/mod/vics-point-blank)).

### Inferences: failure cases and least invasive fix
| Failure | Cause | Fix |
|---|---|---|
| Arms twisted or detached | two mods write ModelPart at setupAnim TAIL | use ArmPose selection; rotate only, never translate parts; apply nothing while an emote is active |
| Gun floats away from animated arm | gun drawn outside `ItemInHandLayer`/`translateToHand` | draw as a normal item |
| Gun doubled or offset in FPM | FPM shows the body while the mod draws a viewmodel | `ActivationHandler` returning true while a gun is held (setting: or let FPM show the third-person pose) |
| First-person gun vanishes during emote or melee swing | PAL cancels hand rendering | accept; block firing while the animation is active, or stop it on aim |
| Swim/glide/crawl breaks pose | vanilla swim lerp, Crawl mod | own branch for swimming and gliding (as Scorched Guns, TACZ disable) |
| SSR crosshair and shot disagree | gun ray from eye, crosshair from camera | section 4 |
| Zoom fight | zoom mod and scope both scale FOV | scope via `getFieldOfViewModifier` (multiplies), do not overwrite FOV |
| Custom model shows empty hands | custom ArmPose name unknown to CPM | prefer vanilla CROSSBOW_HOLD where it fits |
| Melee animation on gun | Better Combat regex | no attack damage on guns, avoid matching ids, ship attributes |
| Two items overlap | off hand drawn under two-handed gun | hide off-hand item in third person for two-handed guns |

### Gaps
- GitHub REST calls for issue bodies returned 403; only titles and states from the search endpoint are used. Fix status inside those threads is unknown.
- Tracer origin for other players in TACZ, SBW and CGM was not traced line by line.

## 4. What should Project Nublar do, and what should it test?

### Takeaway
PROPOSALS. Use vanilla arm poses first, the normal item pipeline, the vanilla arm renderer for first-person hands, and no animation library dependency. Build the shoulder camera as a small extension of the existing `CameraMixin`, and switch it off whenever another camera owns the view.

### Cited Findings (how Shoulder Surfing 5.4.1 does each part, all [code], [repo at 38c1eb9](https://github.com/Exopandora/ShoulderSurfing/tree/38c1eb9))
- Hook: `Camera.alignWithEntity`: inject after the first `setPosition` to set its own rotation, and redirect the first `Camera.move` call to `move(-offset.z, offset.y, -offset.x)`; FOV override in `calculateFov`; roll through `setRotation`. [common CameraMixin](https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/mixin/CameraMixin.java)
- Offset: default x -0.75, y 0, z 4.0 ([CameraConfig](https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/config/CameraConfig.java)).
- Collision: `maxZoom`: 8 rays from a small box round the eye to the same corners round the offset camera point, `ClipContext.Block.COLLIDER`, distance = shortest hit; shrinks at once, grows back smoothly ([ShoulderSurfingCamera](https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/client/ShoulderSurfingCamera.java) lines 131-194).
- Shoulder swap: key U.
- Mouse and turning: `LocalPlayer.turn` overridden so the mouse turns a camera rotation; when "aiming" or interacting, `lookAtCrosshairTarget` picks along the camera and turns the player to the hit point, with a lock time (`ShoulderSurfing.java:114-130`). Camera decoupled by default, `turn_with_player` false; `TurningMode` ALWAYS, NEVER, REQUIRES_TARGET.
- Pick: defaults entity and block origin PLAYER, vector CAMERA ([ObjectPickerConfig](https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/config/ObjectPickerConfig.java)); it redirects `ProjectileUtil.getEntityHitResult` inside `LocalPlayer.pick`.
- Crosshair: types ADAPTIVE, DYNAMIC, STATIC (default); dynamic projects the hit point to the screen; separate obstruction indicator using an eye-to-target trace ([CrosshairRenderer](https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/client/renderer/CrosshairRenderer.java)).
- API 5.x: `shouldersurfing_plugin.json` lists a class implementing `IShoulderSurfingPlugin.register(IEventBus)`; events include `ComputePlayerAimStateEvent` (`setResult(true)` for our guns), `ComputeCameraCouplingEvent`, `ComputeTargetCameraOffsetEvent`; `IShoulderSurfing.getInstance().isShoulderSurfing()/isAiming()/isCameraDecoupled()` ([api](https://github.com/Exopandora/ShoulderSurfing/tree/38c1eb9/api/src/main/java/com/github/exopandora/shouldersurfing/api)). Users can also add item id regexes to `adaptive_crosshair_hold_items`.
- Mod ids for detection: `shouldersurfing`, `leawind_third_person`, `freecam`, `cameraoverhaul`, `realcamera`, `bettercombat` (from the sources above).

### Inferences (PROPOSALS, none approved)

A. Third-person pose per gun class
1. Long guns, shotguns, taser, dart and net guns: CROSSBOW_HOLD through `getArmPose` (NeoForge) and an `AvatarRenderer.getArmPose` mixin (Fabric). Reload: CROSSBOW_CHARGE driven by synced reload state. Every read mod that keys on poses understands these.
2. Pistols and flare gun: BOW_AND_ARROW is two-handed; if a one-hand look is wanted, ITEM plus a small pose.
3. Only minigun, AT4 and the rod need custom poses: NeoForge enum extension with `IArmPoseTransformer`; Fabric a `HumanoidModel.setupAnim` TAIL mixin, rotation only, sleeves follow the model hierarchy. CPM will see EMPTY for custom names.
4. Set the pose from synced state so it works for other players and replays. Handle swimming, gliding, sleeping, left-handers, mobs/NPCs (the same `ArmedEntityRenderState` path serves them).
5. Add guns to `RiderPose.handsAreFree` and to the throwable list logic of `VehicleView.wheelMode`; for seated shooters skip the outer-arm roll.
6. No hard dependency on an animation library. Later, optional PAL layers for richer reloads (artist-made clips only), first-person mode left to vanilla, as TACZ does.

B. First person
1. Gun is an item; position it with `applyForgeHandTransform` (NeoForge) and an `ItemInHandRenderer.submitArmWithItem` mixin (Fabric). Do not cancel `submitHandsWithItems`, so Iris's hand pass, PAL and Real Camera keep their say.
2. Draw hands with `AvatarRenderer.renderRightHand/LeftHand` (fires `RenderArmEvent`, keeps skins, CPM, skin layers), not an own `PlayerModel`.
3. Muzzle flash and tracer: the gun's muzzle point in the current view's item transform; in third person capture it while the item is submitted (TACZ method) or compute from the pose; fall back to eye plus forward when not rendered. The server ray always starts at the eye.
4. Register an FPM `ActivationHandler` while a gun is held, behind a client setting.

C. Vanilla F5 views
- Back: draw our crosshair at screen centre (NeoForge GUI layer; Fabric `HudElementRegistry` after CROSSHAIR, already used at `R/fabric/.../ProjectNublarClientFabric.java:168`). Ray unchanged (eye). Front: no crosshair; firing still allowed along look.
- Scopes and magnified sights: switch to the first-person presentation while aiming (set camera type, restore after), or keep third person with a capped zoom; make it a server setting for PvP, since third person sees round corners.

D. The built-in shoulder aim camera
1. Gate: server rule `aim_camera` (off/allowed/forced) plus client toggle; active only in THIRD_PERSON_BACK with `camera entity == local player`.
2. Hook: in the existing `CameraMixin` TAIL (both loaders), after vanilla placed the camera, recompute position from the eye: `eye - forward*d + right*s*shoulder + up*u` (start values d 2.5, s 0.75, u 0.15; guesses except s = SSR default). Lerp in and out over a few ticks; respect entity scale and `camera_distance`.
3. Collision: copy SSR's 8-ray idea (own code), eye to desired point; snap in at once, ease out.
4. Swap: a key flips the shoulder sign, lerped.
5. Aim point: cast from the point on the camera ray abreast of the eye (so things behind the player are never hit) along camera forward to gun range: blocks, then `ProjectileUtil.getEntityHitResult`.
6. Make the ray agree: while the camera is active, the mouse turns a stored camera rotation (override `LocalPlayer.turn`), and each frame the player's yaw and pitch are set to eye-to-aim-point. The server then needs no special case: its eye ray and the pose others see both match vanilla rotation. Recoil and spread apply to the camera rotation. Clamp the nearest aim distance (for example 3 blocks) so the body does not swing at point-blank. [computed] yaw difference for a 0.75 block offset is atan(0.75/d): 4.3 degrees at 10 blocks, 20.6 at 2; movement drifts by at most that, so no input remapping is needed.
   - Simpler alternative: keep camera and player coupled and send the eye-to-target direction in the fire payload, validated by the server within an angle limit. Less code, but head and arms do not point where the bullet goes and the server trusts more.
7. Crosshair: centre of screen; if the eye-to-aim-point ray is blocked (cover), draw a second marker at the blocked point projected to screen, and the bullet hits there.
8. Third-person vehicle seats: the same projection method, with the vehicle camera as the camera ray.
9. Step aside: off when `shouldersurfing` is loaded (register our plugin instead: aim-state true for guns, and let SSR pick and turn the player), when `leawind_third_person` or `betterthirdperson` (id unverified) is loaded, when the camera entity is not the player (Freecam, spectating, replays), and by a configurable mod-id list. Camera Overhaul only tilts; keep ours, apply at TAIL without overwriting roll (NeoForge `setRotation` has a roll argument).
10. With SSR, the server ray must follow the player's rotation, which SSR sets when aiming; fire on the tick after the turn, or send rotation with the shot, else the first round goes to the old look.

E. Test list (in this order; 26.2 builds only; both loaders)
1. Vanilla: F5 both views, both hands, crouch, swim, elytra, vehicle seats, mobs holding guns, second client watching.
2. Iris (with a pack) + Sodium: hand pass, muzzle flash, glow, scope.
3. Shoulder Surfing: crosshair equals impact at 2, 10, 100 blocks, both shoulders, first shot, obstruction.
4. First-person Model, Real Camera: no double gun, aim down sights.
5. Player Animation Library + Emotecraft + Better Combat: emote while armed, weapon swap after melee combo, hands return.
6. Not Enough Animations, Better Animations Collection, Punchy!, Hold My Items: held item position.
7. CPM, 3D Skin Layers, Female Gender, capes, Essential, Cosmetica: arms and clipping.
8. Zoomify, Ok Zoomer, Just Zoom: zoom plus scope, restore after.
9. Leawind, Camera Overhaul, Freecam, Do a Barrel Roll (Fabric): our camera steps aside.
10. Flashback, ReplayMod (with Fabric): other players' shots, tracers, reloads replay and seek.
11. Crawl, Combat Roll, Carry On, Curios back slot.
Look at: arm/gun contact, muzzle and tracer origin, crosshair versus impact, pose stuck after switching items, log errors.

F. Cannot be promised
- No 26.2 build: Epic Fight, Figura, Yes Steve Model, Better Third Person, ParCool, playerAnimator-only mods, TACZ, Point Blank, Accessories, Trinkets, Mo' Bends, Trainguy's (none found).
- Closed or unread internals: Essential cosmetics, Punchy!, Hold My Items, Yes Steve Model.
- Any mod or resource pack that replaces the player model or hides the arms (CPM/Figura custom skins, EMF player packs) may show the gun off the hands.
- Nothing here was run in game; all claims are from source reading.

### Gaps
- No 26.2 runtime test of any pair.
- Whether SSR 5.4.1's adaptive aim turns the player early enough for an instant first shot needs a game test.
- CurseForge-only mods could not be ranked precisely.
