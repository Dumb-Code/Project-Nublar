# Minecraft 26.2 and gun-mod code checks for F4.7 (read 2026-12-25)

Source key:
- `V:` = decompiled Mojang 26.2 client jar (contains server classes and vanilla data), at `/root/.cache/minecraft-modding-mcp/decompiled/cbba758487b3c940f2e36606893f2611be067f814ddf0266b5e6748ffd08c221/`. `V:.../X.java` means `net/minecraft/.../X.java` under it. Line numbers are of the Vineflower output.
- `M:` = `/home/user/Project-Nublar/common/src/main/java/net/dumbcode/projectnublar/`.
- `NF:` = [NeoForge branch 26.2.x](https://github.com/neoforged/NeoForge/tree/26.2.x/src) (files fetched raw). `FA:` = [Fabric API branch 26.2](https://github.com/FabricMC/fabric/tree/26.2), commit 35afc5b.
- "Unverified" means not checked in code.

## What can vanilla 26.2 already do for guns with data only, and where is custom code unavoidable?

### Takeaway
Vanilla item model JSON can show and hide attachment parts per component flag with no renderer (one `composite` of per-part `condition`/`select` layers). Firing, ADS zoom, scope overlay, full-auto input, recoil, muzzle flash, on-gun digits and hit rules all need code; vanilla has no data component for any of them.

### Cited Findings
**1. Item model definitions**
- Model types registered: `empty`, `model`, `range_dispatch`, `special`, `composite`, `bundle/selected_item`, `select`, `condition` — `V:client/renderer/item/ItemModels.java` (`ID_MAPPER.put` calls).
- `composite` just runs every child model's `update` in order (`CompositeModel.update`, lines 24-38), takes an optional shared `transformation` (lines 41-49), and children may themselves be any item model type, so conditions and selects nest inside it — `V:client/renderer/item/CompositeModel.java`.
- `condition` properties: `custom_model_data` (flag by `index`), `using_item`, `broken`, `damaged`, `fishing_rod/cast`, `has_component`, `bundle/has_selected_item`, `selected`, `carried`, `extended_view`, `keybind_down`, `view_entity`, `component` (any `DataComponentPredicate`) — `V:client/renderer/item/properties/conditional/ConditionalItemModelProperties.java`.
- `select` properties: `custom_model_data` (string by `index`), `main_hand`, `charge_type`, `trim_material`, `block_state`, `display_context`, `local_time`, `context_entity_type`, `context_dimension`, `component` — `V:client/renderer/item/properties/select/SelectItemModelProperties.java`.
- `select` on `component` accepts any non-transient data component type, mod ones included, via its persistent codec, and a case matches the WHOLE component value (`itemStack.get(componentType)`) — `V:client/renderer/item/properties/select/ComponentContents.java` (`createType`, `get`).
- `range_dispatch` properties: `custom_model_data` (float by `index`), `bundle/fullness`, `damage`, `cooldown`, `time`, `compass`, `crossbow/pull`, `use_cycle`, `use_duration`, `count` — `V:client/renderer/item/properties/numeric/RangeSelectItemModelProperties.java`.
- `CustomModelData` is four lists: floats, flags, strings, colors — `V:world/item/component/CustomModelData.java`.
- `component` predicates are a fixed registry (damage, potion_contents, custom_data, container, bundle_contents, and others) — `V:core/component/predicates/DataComponentPredicates.java` lines 8-30.
- Definition-level properties: `hand_animation_on_swap` (default true), `oversized_in_gui` (false), `swap_animation_scale` (1.0) — `V:client/renderer/item/ClientItem.java` (`Properties`).
- Per-context transforms live in the baked model's `display` block: translation clamped to +-5 (in block units after scaling by 1/16; raw JSON +-80), scale clamped to +-4 — `V:client/resources/model/cuboid/ItemTransform.java` lines 51-61. A `select` on `display_context` can also swap a whole model per context (first/third person, GUI, ground, fixed) — `SelectItemModelProperties.java`; enum `V:world/item/ItemDisplayContext.java`.
- Cuboid element limits: `from`/`to` within -16..32 — `V:client/resources/model/cuboid/CuboidModelElement.java` lines 24-25, 144. Element rotation is either `axis`+`angle` or `x`,`y`,`z` (lines 82-94).
- A `SpecialModelRenderer<T>` implements `extractArgument(ItemStack)`, `submit(argument, poseStack, SubmitNodeCollector, light, overlay, hasFoil, outlineColor)` and `getExtents` — `V:client/renderer/special/SpecialModelRenderer.java`. `submit` gets no display context, player or partial tick.
- Loader registration for custom model types, select properties and special renderers: NeoForge `RegisterItemModelsEvent`, `RegisterSelectItemModelPropertyEvent`, `RegisterSpecialModelRendererEvent` — `NF:client/java/net/neoforged/neoforge/client/event/`. Fabric: `ItemModels.ID_MAPPER`, the three property `ID_MAPPER`s and `SpecialModelRenderers.ID_MAPPER` are transitively access-widened — `FA:fabric-transitive-access-wideners-v1/src/main/resources/fabric-transitive-access-wideners-v1.classtweaker` lines 48-53.

**How the mod renders items and animated things today**
- GeckoLib (5.5.8) for animated things; the only item case is machine items: `GeoMultiBlockItem implements GeoItem` with `SimpleGeoItemRenderer extends GeoItemRenderer` and no animation controllers — `M:item/GeoMultiBlockItem.java`, `M:client/renderer/SimpleGeoItemRenderer.java`.
- The 8 files in `assets/projectnublar/items/` use only `minecraft:model`, `composite`, `condition`, `select` — `common/src/main/resources/assets/projectnublar/items/`.
- The mod already has client mixins that touch gun-relevant places: `CameraMixin`, `ItemInHandRendererMixin`, `HumanoidModelMixin`, `AvatarRendererMixin`, `AbstractClientPlayerMixin` (`@ModifyReturnValue` on `getFieldOfViewModifier(ZF)F`), `HudMixin`, `MinecraftMixin`, in both `fabric/src/main/resources/projectnublar.fabric.mixins.json` and `neoforge/src/main/resources/projectnublar.neoforge.mixins.json`.

**2. Vanilla weapon-related data components (all in `V:core/component/DataComponents.java`)**
| Component | What it does (code) | Use for guns |
|---|---|---|
| `weapon` | `item_damage_per_attack`, `disable_blocking_for_seconds` — `V:world/item/component/Weapon.java` | durability and shield-disable on MELEE only |
| `use_cooldown` | `seconds`, optional `cooldown_group`; `ticks() = (int)(s*20)` — `UseCooldown.java` | semi-auto/pump fire delay, reload lock, HUD sweep; 1-tick granularity |
| `use_effects` | `can_sprint` (false), `interact_vibrations` (true), `speed_multiplier` (0.2) while using — `UseEffects.java`; read in `LocalPlayer` lines 560-564 | ADS walk speed and no-sprint, free |
| `consumable` | consume seconds, use animation, sound, effects — `Consumable.java` line 32-33 | little (it consumes the item) |
| `charged_projectiles` | list of loaded item stacks; crossbow state — `CrossbowItem.isCharged` line 101 | visible "loaded" state for single-shot launchers |
| `attack_range` | min/max reach 0..64, hitbox margin, mob factor — `AttackRange.java` | melee/stab reach (electric rod); not a gun |
| `piercing_weapon` | left-click stab of all entities along the ray — `PiercingWeapon.attack` | electric rod at most |
| `kinetic_weapon` | charge damage scaled by relative speed while used — `KineticWeapon.java` | electric rod at most |
| `minimum_attack_charge` | float 0..1; spears use 1.0 — `Item.java` line 526 | melee only |
| `swing_animation` | type (default whack) + duration 6 — `SwingAnimation.java` | switch off or change swing |
| `blocks_attacks` | block delay, damage reductions by angle and damage type, `bypassed_by` — `BlocksAttacks.java` | riot-shield attachment, free |
| `damage_type` | Holder<DamageType> for the item's attacks — `DataComponents.java` line 129 | melee hits |
| `tool`, `enchantable`, `damage`, `max_damage` | mining, enchanting, durability | `damage` is registered `ignoreSwapAnimation` (line 117) |
- `ItemUseAnimation` values: none, eat, drink, block, bow, trident, crossbow, spyglass, toot_horn, brush, bundle, spear — `V:world/item/ItemUseAnimation.java` lines 12-23.
- Re-equip animation: the hand keeps the item without a swap when stacks match ignoring components with `ignoreSwapAnimation()` — `V:client/renderer/ItemInHandRenderer.shouldInstantlyReplaceVisibleItem` line 619-622; `DataComponentType.Builder.ignoreSwapAnimation()` `V:core/component/DataComponentType.java` line 78. So a mod's ammo component registered with `ignoreSwapAnimation()` needs no hook.
- Crossbow: `use` shoots if charged else starts loading; `releaseUsing` writes `charged_projectiles`; arrow power 3.15, firework 1.6 — `V:world/item/CrossbowItem.java` lines 43-45, 65-101. First-person crossbow and bow poses are chosen by `ItemUseAnimation` and `Items.CROSSBOW` checks in `ItemInHandRenderer` (around lines 440-560); third-person `CROSSBOW_HOLD` is chosen only for `Items.CROSSBOW` — `V:client/renderer/entity/player/AvatarRenderer.java` line 95. Arm poses enum `V:client/model/HumanoidModel.java` line 488.
- FOV: bow multiplies by `1 - min(t/20,1)^2 * 0.15`; scoping returns 0.1 — `V:client/player/AbstractClientPlayer.getFieldOfViewModifier` lines 77-97.
- Spyglass: `Player.isScoping()` is hard-coded to `getUseItem().is(Items.SPYGLASS)` — `V:world/entity/player/Player.java` line 1934-1936. `Hud` draws `textures/misc/spyglass_scope.png` as a centred square of min(gui width, height) scaled from 0.5 up to 1.125 — `V:client/gui/Hud.java` lines 115, 270-280, 1032-1040. A gun cannot get either by data.
- NeoForge hooks: `IClientItemExtensions.getArmPose`, `applyForgeHandTransform`, `renderFirstPersonOverlay`, `getScopeOverlayTexture` (default spyglass texture) — `NF:client/java/net/neoforged/neoforge/client/extensions/common/IClientItemExtensions.java` lines 70, 86, 160, 239; events `ComputeFovModifierEvent`, `ViewportEvent.ComputeFov`, `ViewportEvent.ComputeCameraAngles`, `RenderHandEvent` — same repo, `client/event/`.
- Fabric has `FabricItem.allowComponentsUpdateAnimation` — `FA:fabric-item-api-v1/src/main/java/net/fabricmc/fabric/api/item/v1/FabricItem.java` line 65. No FOV, camera-angle or arm-pose API was found by file search of the Fabric API tree (search, not proof of absence).

**Input (why full-auto needs custom code)**
- Held use key repeats only every 4 ticks (`rightClickDelay = 4`) — `V:client/Minecraft.java` lines 1689, 1957. So vanilla `use` tops out at 300 RPM.
- `ServerboundUseItemPacket` carries hand, sequence, yRot, xRot — `V:network/protocol/game/ServerboundUseItemPacket.java` lines 9-60.
- Left-click fire can be intercepted: NeoForge `InputEvent.InteractionKeyMappingTriggered` (cancellable) — `NF:client/java/net/neoforged/neoforge/client/event/InputEvent.java` line 321; Fabric `ClientPreAttackCallback` — `FA:fabric-events-interaction-v0/src/client/java/net/fabricmc/fabric/api/event/client/player/ClientPreAttackCallback.java`.

**7. Networking, sound, particles**
- The mod's pattern: `NublarPayloads.SERVERBOUND` / `CLIENTBOUND` lists (`M:network/NublarPayloads.java`), sent through `PlatformNetwork.sendToServer` / `sendToPlayer` (`M:network/PlatformNetwork.java`; no send-to-tracking method today). NeoForge registers with `RegisterPayloadHandlersEvent`, `registrar.playToServer/playToClient`, `context.enqueueWork` — `neoforge/src/main/java/net/dumbcode/projectnublar/event/NeoForgeModEvents.java` lines 46-61. Fabric: `PayloadTypeRegistry.serverboundPlay()/clientboundPlay()` + `ServerPlayNetworking.registerGlobalReceiver` — `fabric/src/main/java/net/dumbcode/projectnublar/ProjectNublarFabric.java` lines 322-345.
- Bundle packets hold at most 4096 packets — `V:network/protocol/BundlerInfo.java` lines 12, 44.
- `ServerLevel.playSeededSound` broadcasts `ClientboundSoundPacket` to players within `sound.getRange(volume)`, skipping `except` — `V:server/level/ServerLevel.java` lines 1036-1062. `getRange` = `fixedRange`, else 16*volume if volume > 1, else 16 — `V:sounds/SoundEvent.java` lines 40-42.
- Client attenuation distance = `max(volume,1) * sound.getAttenuationDistance()`, linear — `V:client/sounds/SoundEngine.java` lines 370-416. Looping fire sounds use `AbstractTickableSoundInstance` (`V:client/resources/sounds/AbstractTickableSoundInstance.java`).
- Particles: exact caps under the constants question below; per-type cap class `V:core/particles/ParticleLimit.java` (only vanilla constant: spore blossom 1000).

**8. Riding and mounts**
- While riding, `LocalPlayer.isHandsBusy` is reset each ride tick and only set true for a steered boat, so passengers in other vehicles can use and attack with items — `V:client/player/LocalPlayer.java` lines 966-979; `V:client/Minecraft.java` lines 1631, 1690. `isSlowDueToUsingItem` slow-down is skipped while a passenger (lines 708, 798).
- Mount entities: `Entity.interact` -> `startRiding`; seat position through `positionRider` / `getPassengerAttachmentPoint` — `V:world/entity/Entity.java` lines 2270, 2397-2420, 2431-2445.
- Superb Warfare 1.21 (commit 8f95c27) builds emplacements (TOW, Mk42, mortar) and vehicle guns as vehicle entities with data-driven `Seats` (position, pitch limits, pose, camera position/bone, `Weapons` list, dismount point) and `Weapons` (ammo type, projectile, magazine, RPM, velocity, shoot position, sounds, crosshair) — [tow.json](https://github.com/Mercurows/SuperbWarfare/blob/8f95c27/src/main/resources/data/superbwarfare/sbw/vehicles/tow.json), [VehicleEntity.kt](https://github.com/Mercurows/SuperbWarfare/blob/8f95c27/src/main/kotlin/com/atsuishio/superbwarfare/entity/vehicle/base/VehicleEntity.kt) (`interact` line 2305, seats line 1862).

**10. Vulkan and render pipelines**
- 26.2 has `com/mojang/blaze3d/vulkan/` (VulkanBackend, VulkanRenderPipeline, ...) and `com/mojang/blaze3d/pipeline/RenderPipeline.java`; the Graphics API is a video option (`preferredGraphicsBackend`, `V:client/Options.java` lines 131-154). Pipelines are built with `RenderPipeline.builder(...)` and registered in `V:client/renderer/RenderPipelines.java` (line 177 on); render types are in `V:client/renderer/rendertype/`.
- Custom geometry goes through `OrderedSubmitNodeCollector.submitCustomGeometry(poseStack, renderType, renderer)` — `V:client/renderer/OrderedSubmitNodeCollector.java` line 186. World hooks: NeoForge `SubmitCustomGeometryEvent` (file present, `NF:`), Fabric `LevelRenderEvents.COLLECT_SUBMITS` — `FA:fabric-rendering-v1/.../level/LevelRenderEvents.java` line 71.
- Sodium 0.9.0 for 26.2 (2026-06-16) is "the first version to *experimentally* support Vulkan" — [Modrinth Sodium versions](https://api.modrinth.com/v2/project/sodium/version?game_versions=%5B%2226.2%22%5D). Iris 1.11.0+26.2: "Note that Vulkan is not supported." — [Modrinth Iris versions](https://api.modrinth.com/v2/project/iris/version?game_versions=%5B%2226.2%22%5D).

### Inferences
- Attachment show/hide is data-only: export each attachment group of the Blockbench gun as its own `java_block` model (same origin and `display` block as the base gun), then `composite` [base, `select`/`condition` for sight, muzzle, grip, magazine, stock, laser]. Each composite child applies its own model's `display` transforms, so a missing or different `display` block misaligns that part (from how `composite` calls each child's `update`; not tested in game).
- Carry the slot choice to the model with `custom_model_data` strings, one index per slot, written by the server next to the gun's own attachment component. Selecting on the mod's whole attachment record instead would need one case per combination. A custom select property (e.g. `projectnublar:attachment` with a slot field) is the clean alternative and needs a few lines per loader.
- Vanilla item JSON has no animation: slide, bolt, pump, magazine-out motion and muzzle flash need a special renderer, a custom `ItemModel`, GeckoLib (would mean leaving `java_block` for geo models), or code transforms in the hand-render hooks. A muzzle flash can be a `condition` layer (flag in `custom_model_data`) only if a server write per shot is accepted; it should be client-only render state instead.
- On-gun ammo digits: possible without a renderer as a `range_dispatch`/`select` of digit quads on `custom_model_data` (two layers for two digits), one component write per ammo change. A custom `ItemModel` that reads the ammo component is cheaper in assets.
- ADS as "using the item" gives `use_effects` slow-down for free, but it then competes with right-click reload and interaction, and the zoom and overlay still need code. The mod's `AbstractClientPlayerMixin` is the existing place for gun FOV.
- Pipeline rule: use vanilla render types and `submitCustomGeometry`; no raw GL, no stencil.

### Gaps
- Whether `composite` parts z-fight or light consistently in GUI was not tested in game.
- How GeckoLib registers the `geckolib:geckolib` special renderer for the mod's machine items was not traced.
- Fabric custom world-render behaviour under Iris on 26.2 not tested.

## What are the exact constants and formulas (armor, cooldown, explosion, projectile physics, particle caps)?

### Takeaway
All first-round armour, hurt-window and particle numbers are confirmed. New: gun raycasts through `Level.clip` will synchronously load chunks, the mod's fence blocks have hardness and blast resistance 0, and a modded damage type is fully stopped by vanilla shields unless it joins `bypasses_shield`.

### Cited Findings
**3. Damage path**
- `LivingEntity.hurtServer` order: invulnerable/dead/fire checks, `applyItemBlocking`, freezing x5, `damages_helmet` x0.75, then: if `invulnerableTime > 10` and not `#bypasses_cooldown`, only `damage - lastHurt` is applied (nothing if `damage <= lastHurt`); else `lastHurt = damage`, `invulnerableTime = 20`, `actuallyHurt`. Hurt event, `markHurt`, knockback and hurt sound only on a full hit — `V:world/entity/LivingEntity.java` lines 1172-1275.
- `data/minecraft/tags/damage_type/` has no `bypasses_cooldown.json` in 26.2 (the tag exists, empty) — directory listing of `V:data/minecraft/tags/damage_type/`.
- Default knockback 0.4; `knockback` multiplies by `1 - KNOCKBACK_RESISTANCE`; `#no_knockback` skips it — lines 1237, 1278-1296, 1632-1650.
- Armour: `tough = 2 + toughness/4; real = clamp(armor - dmg/tough, armor*0.2, 20); taken = dmg * (1 - real/25)`, armour effectiveness can be changed by the source's weapon item enchantments — `V:world/damagesource/CombatRules.getDamageAfterAbsorb`. Enchantments: `taken = dmg * (1 - clamp(EPF,0,20)/25)`. Skipped by `#bypasses_armor` — `LivingEntity.getDamageAfterArmorAbsorb` line 1893.
- `#bypasses_shield` = `#bypasses_armor` plus cactus, campfire, falling anvil/stalactite, fire, lava, lightning etc. `#is_projectile` = arrow, trident, mob_projectile, fireballs, wither_skull, thrown, wind_charge. `#bypasses_armor` includes generic, magic, on_fire, fall and others — `V:data/minecraft/tags/damage_type/*.json`.
- Vanilla shield: `block_delay_seconds` 0.25, one reduction with factor 1.0 (all damage), default 90-degree angle, `bypassed_by #bypasses_shield` — `V:world/item/Items.java` lines 1637-1655; angle test against `source.getSourcePosition()`; arrows with pierce level > 0 are not blocked — `LivingEntity.applyItemBlocking` lines 1299-1340.
- Damage type JSON fields: `message_id`, `scaling`, `exhaustion` (plus optional effects) — `V:world/damagesource/DamageType.java`; e.g. arrow: exhaustion 0.1, scaling `when_caused_by_living_non_player` — `V:data/minecraft/damage_type/arrow.json`.
- Death message: `death.attack.<msgId>`, `.item` when the killer's main-hand item has a custom name, `.player` when there is no entity on the source — `V:world/damagesource/DamageSource.getLocalizedDeathMessage` lines 71-86.
- PvP: `pvp` game rule exists (default true) — `V:world/level/gamerules/GameRules.java` line 72; `ServerPlayer.hurtServer` refuses when `canHarmPlayer` is false, checked for the causing player entity and arrow owners — `V:server/level/ServerPlayer.java` lines 1009-1020.
- Ender Dragon: non-head parts take `damage/4 + min(damage,1)` — `V:world/entity/boss/enderdragon/EnderDragon.java` lines 446-452.

**Mod's hit targets**
- `Level.getEntities(except, box, predicate)` returns normal entities plus vanilla `dragonParts()` — `V:world/level/Level.java` lines 771-786. The mod's parts are not `EnderDragonPart`; they are real level entities (`DinosaurPart extends PartEntity extends Entity`, added with `addFreshEntity`, `updateInterval(Integer.MAX_VALUE)`, `noSave`) — `M:entity/dinosaur/DinosaurPart.java` lines 116-123, `M:registry/EntityInit.java` lines 86-87.
- Parts in play today are slices of the body box: as wide as the box, max 4 blocks high each (adult Brachiosaurus 4, others 1), position derived from the animal's position on both sides — `DinosaurPart.follow`, `followBody`, `sliceCount`. The class comment says F2.6 replaces them with real hit parts. `Dinosaur.resetParts` is an empty method, "Nothing calls it yet" — `M:entity/dinosaur/Dinosaur.java` lines 763-775.
- A part is pickable and projectile-hittable when its parent is (`PartEntity.isPickable` line 251); `hurtServer` forwards `damage * damageMultiplier` to the parent with the real source (`PartEntity.hurtServer`). Projectile hits on a slice go through `BodyHits.takeAtPart` -> `Projectile.hitTargetOrDeflectSelf` (`M:entity/dinosaur/BodyHits.java`); only arrows are de-duplicated (`isNewHit`).

**4. Raycasting**
- `ProjectileUtil.getEntityHitResult(...)` calls `level.getEntities(source, searchAABB, matching)`, inflates each box by the margin (default 0.3, `DEFAULT_ENTITY_HIT_RESULT_MARGIN`) and clips the segment; `getManyEntityHitResult` returns all; `getHitEntitiesAlong` checks blocks then entities — `V:world/entity/projectile/ProjectileUtil.java` lines 29, 86-230.
- `BlockGetter.clip` walks the segment cell by cell with `traverseBlocks`, reading block state and fluid state per cell — `V:world/level/BlockGetter.java` lines 45-112. Block shape modes COLLIDER/OUTLINE/VISUAL/FALLDAMAGE_RESETTING; fluid modes NONE/SOURCE_ONLY/ANY/WATER — `V:world/level/ClipContext.java` lines 56-105.
- `Level.getBlockState` calls `getChunk(x,z)` (`V:world/level/Level.java` lines 364-370, 202-203), which resolves to `getChunk(x, z, FULL, loadOrGenerate=true)` (`V:world/level/LevelReader.java` lines 127-128). So a server ray into an unloaded chunk loads/generates it on the server thread. `ServerChunkCache.getChunkNow(x,z)` returns null instead (`V:server/level/ServerChunkCache.java` lines 178-200); vanilla fireballs check `hasChunkAt` first (`AbstractHurtingProjectile.java` line 75).
- Entity search iterates 16-block sections overlapping the box grown by -2/+2 in x/z and -4/+0 in y — `V:world/level/entity/EntitySectionStorage.forEachAccessibleNonEmptySection` lines 37-45.

**5. Explosions and block damage**
- Block destruction: 1,352 rays (surface of a 16x16x16 grid), each with power `radius*(0.7..1.3)`, step 0.3, losing 0.225 per step and `(resistance+0.3)*0.3` per non-air cell — `V:world/level/ServerExplosion.calculateExplodedPositions`.
- Entity damage: `d = distance/(2r); p = (1-d)*exposure; dmg = (p*p+p)/2 * 7 * 2r + 1` — `V:world/level/ExplosionDamageCalculator.getEntityDamageAmount`. (Point blank: radius 2 = 29, radius 3 = 43, radius 4 = 57, before armour.) `shouldBlockExplode` and `shouldDamageEntity` are overridable per explosion.
- `Level.ExplosionInteraction`: NONE keeps blocks; BLOCK, TNT destroy (decay per their drop-decay rule); MOB destroys only if `mob_griefing`; TRIGGER triggers blocks — `V:server/level/ServerLevel.java` lines 1223-1230.
- Game rules: `mob_griefing`, `projectiles_can_break_blocks` (checked by `Projectile.mayBreak`, only for `#impact_projectiles` — `V:world/entity/projectile/Projectile.java` line 366), `tnt_explodes`, `block_drops`, `max_block_modifications` — `V:world/level/gamerules/GameRules.java` lines 29-90. No rule gates a custom hitscan block break.
- `ServerLevel.destroyBlockProgress(id, pos, 0..9)` sends the crack overlay to players within 32 blocks (distance^2 < 1024), excluding the player whose entity id equals `id` — `V:server/level/ServerLevel.java` lines 1022-1033. Client drops stale progress after 400 ticks — `V:client/multiplayer/ClientLevel.java` lines 409-416.
- Vanilla strength (destroy time, blast resistance): glass 0.3 (both); oak fence 2.0/3.0; nether brick fence 2.0/6.0; iron bars 5.0/6.0 (requires tool); obsidian 50/1200 — `V:world/level/block/Blocks.java` lines 628-633, 1996-2003, 2309-2312, 2512-2519.
- The mod's `electric_fence` and both fence posts set no `strength`: `registerBlock` uses bare `BlockBehaviour.Properties.of()`, so destroy time and blast resistance are 0 — `M:registry/BlockInit.java` lines 86-95, 185-193.
- Player breaking a fence wire: `BlockConnectableBase.playerWillDestroy` finds the looked-at wire (`getHitChunk(player)`, 20-block pick) and calls `Connection.setBroken(true)`, keeping the block — `M:block/api/fence/BlockConnectableBase.java` lines 144-157, 420-440. Removal of a post column by another block cuts all its runs — `ElectricFencePostBlock.onColumnBlockRemoved` line 352. The fence's collision shape is a `DelegateVoxelShape` whose clip returns a `DelegateBlockHitResult` carrying the `HitChunk` (`createDelegateShape` lines 128-142, static `getRaytraceResult`).

**8. Projectile constants**
| Projectile | Physics | Source (`V:world/entity/projectile/`) |
|---|---|---|
| Arrow | power 3.15 (crossbow); air drag 0.99, water 0.6, gravity 0.05; moves first, then drag, then gravity | `arrow/AbstractArrow.java` lines 59-60, 224-268, 277, 346 |
| Trident | water inertia 0.99 | `arrow/ThrownTrident.java` line 222 |
| Throwable (snowball etc.) | gravity 0.03, drag 0.99, water 0.8; gravity, drag, then move | `ThrowableProjectile.java` lines 44-113 |
| Hurting (fireball base) | inertia 0.95, liquid 0.8, no gravity | `hurtingprojectile/AbstractHurtingProjectile.java` lines 155-161 |
| Wind charge | inertia 1.0 in air and liquid | `hurtingprojectile/windcharge/AbstractWindCharge.java` lines 133-139 |
| Firework rocket (free flight) | x,z *1.15, y +0.04 per tick; lifetime 10*flight + 0..5 + 0..6 ticks | `FireworkRocketEntity.java` lines 68, 151-152 |

Tracking (chunks, ticks): arrow 4/20, trident 4/20, snowball/firework/wind charge 4/10, player 32/2; default update interval 3 — `V:world/entity/EntityTypes.java`, `EntityType.java` line 482. The mod's dinosaurs use range 10 and default interval 3 — `M:registry/EntityInit.java` lines 52-76. Range is scaled by `entity-broadcast-range-percentage` — `V:server/dedicated/DedicatedServer.java` line 732.

**Particle caps**
- 16,384 per particle group; from 12,288 accepted with falling probability — `V:client/particle/ParticleGroup.java` lines 14-62.
- Per-type cap via `Particle.getParticleLimit()` -> `ParticleLimit(int)`, enforced by `ParticleEngine` — `V:client/particle/ParticleEngine.java` lines 69-73, 154-155.
- Client drops particles farther than 32 blocks (distance^2 > 1024) unless `overrideLimiter`; DECREASED drops about 1/3 to MINIMAL — `V:client/multiplayer/ClientLevel.java` lines 935-975.
- `ServerLevel.sendParticles` reaches players within 32 blocks, or 512 with `overrideLimiter` — `V:server/level/ServerLevel.java` line 1376.
- Sound channels: device count (fallback 30); streaming = clamp(sqrt(total),2,8); static = clamp(total - streaming, 8, 255) — `V:com/mojang/blaze3d/audio/Library.java` lines 27, 97-99, 180.

### Inferences
- Cooldown: vanilla 20-tick hurt window means only the first 10+ ticks' strongest hit counts for a custom type unless it is tagged `bypasses_cooldown`.
- Damage-type tag set for a bullet: `is_projectile`, `bypasses_cooldown`, probably `no_knockback` for automatics. Decide `bypasses_shield` deliberately: without it a shield blocks 100% of bullets from the front.
- Sum pellets per target per shot and de-duplicate parent and parts: an AABB query returns both the animal (movement box) and its slices, so a naive shotgun or piercing ray counts one animal twice.
- A 100-block ray visits about 100 cells if axis-aligned and up to about 175 if fully diagonal (geometry, not measured). The entity query is the larger risk: one AABB around a diagonal 100-block ray (about 58 blocks per axis) covers on the order of 100 sections and every entity in them. Split into 16-32 block segments, stop at the first block hit, and check `getChunkNow`/`hasChunkAt` before every clip segment.
- Blocks: a gun that "breaks blocks" should keep its own per-position damage, show it with `destroyBlockProgress` using a negative or synthetic id per position, then `destroyBlock`; and honour claims/adventure mode and a mod game rule/config itself, since no vanilla rule covers it.
- Fences: a ray hit should cut the hit wire through the same `setBroken` path (use the `HitChunk` from the clip), not destroy the block. With resistance 0, any rocket or vanilla-style explosion removes fence blocks outright; raise resistance or filter in the `ExplosionDamageCalculator`.

### Gaps
- Sleep/tranquilised and F2.6 part behaviour for guns cannot be checked: not built.
- Dinosaur armour toughness attribute values were not read.
- No measured cost of `Level.clip`, `getEntities` or one explosion was found or taken.
- NeoForge/Fabric block-protection events for non-player-hand block breaking were not checked.

## What must the server store to do light lag compensation?

### Takeaway
A short per-entity ring buffer of position (and, for future real parts, yaw/pose) for players and nearby dinosaurs, indexed by server tick, is enough: today's dinosaur hit volume is fully derived from position plus `bodyBox()`. Vanilla keeps no such history and exposes only a smoothed ping in ms.

### Cited Findings
- Client interpolation: `InterpolationHandler.DEFAULT_INTERPOLATION_STEPS = 3`; `LivingEntity` uses `new InterpolationHandler(this)` (3 steps); `interpolate()` moves 1/steps of the remaining way each tick — `V:world/entity/InterpolationHandler.java`, `V:world/entity/LivingEntity.java` lines 252, 3026. The mod's `Dinosaur` does not reference the interpolation handler (grep of `M:entity/dinosaur/Dinosaur.java`), so it has the default.
- `ServerEntity` sends movement when `tickCount % updateInterval == 0` (or sync flags), with a full position sync at least every 400 ticks — `V:server/level/ServerEntity.java` lines 55, 125-160.
- Player ping: `latency = (latency*3 + sample)/4`, read with `ServerCommonPacketListenerImpl.latency()` — `V:server/network/ServerCommonPacketListenerImpl.java` lines 83, 198-200.
- Body slices: x/z = animal x/z, y = animal y + slice*height; size from `animal.bodyBox()` — `M:entity/dinosaur/DinosaurPart.followBody`, `getDimensions`.
- TACZ and Superb Warfare rewind players only (round one, `HitboxHelper`) — [TACZ HitboxHelper](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java).

### Inferences
- What a shooter sees is roughly one-way downstream delay + up to the update interval + the 3-tick interpolation; its shot then arrives one upstream delay later. A practical rewind is `latency()/50 + about 3` ticks, capped (e.g. 6-8 ticks, 300-400 ms). This needs an in-game measurement; the formula is judgement.
- Store per tracked target: `long gameTick; double x,y,z; float bodyYaw; float width,height` (plus pose/sleep flag once real parts exist). 16 ticks = under 1 KB per entity. Record only players and dinosaurs within weapon range of a player holding a gun.
- Test rays against rewound AABBs in code (`AABB.clip`); never move the real entities. Block occlusion uses the current world.
- Client should send shot tick plus yaw/pitch; the server takes origin from its own player position history, and clamps the rewind to its own latency estimate, not the client's claim.
- When F2.6 real parts arrive, rewinding needs part offsets as a function of yaw, pose and growth; store what `follow` needs rather than part boxes if it stays derivable.

### Gaps
- The real visual lag of dinosaurs (GeckoLib animation adds its own motion of head and tail that no hitbox history captures) was not measured.
- Behaviour of `latency()` under packet loss or on integrated servers not tested.

## Which first-round technical claims are confirmed, corrected or wrong, and what do the other gun mods' sources show?

### Takeaway
The first round's vanilla numbers hold. Corrections: TACZ now has an official 1.21.1 branch with attachments and a screen-space scope lens that uses raw GL stencil; its Fabric port needed a render-target mixin; no published profiler numbers for gun mods were found; Vic's Point Blank has no public source and no 26.2 build.

### Cited Findings
**Confirmed in code**
- `hurtServer` 10/20-tick rule; armour and EPF formulas; no vanilla `bypasses_cooldown` entries; Ender Dragon part formula; arrow 4/20, snowball and firework 4/10; particle reservoir 12,288/16,384; sound pool formulas; shields are `blocks_attacks`; Vulkan package in 26.2; Iris 26.2 has no Vulkan (sources above).

**Corrected or added**
- "Ammo change resyncs the stack and can retrigger the re-equip animation; suppress that": vanilla already has `DataComponentType.Builder.ignoreSwapAnimation()` (cited above).
- "Never let a bullet force-load chunks": it happens by default with `Level.clip` (cited above).
- "about 3 ticks for Minecraft entities (not verified)": the 3 interpolation steps are now verified; total delay is still an estimate.
- "Item rendering is submit-based, use the item model/special renderer": confirmed; also `composite` + `condition`/`select` covers attachments without a renderer (new).
- Round one listed the NeoForge 1.21.1 TACZ as unofficial. The official repo has a `1.21.1` branch, head 3d994ee (2026-12-06) — [TACZ 1.21.1](https://github.com/MCModderAnchor/TACZ/tree/1.21.1).

**TACZ 1.21.1 (commit 3d994ee)**
- Attachment slots: scope, muzzle, stock, grip, laser, extended_mag — [AttachmentType.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/api/item/attachment/AttachmentType.java).
- Gun state (id, fire mode, ammo, attachments, lock, heat) is stored in `DataComponents.CUSTOM_DATA` NBT, not typed components — [GunItemDataAccessor.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/api/item/nbt/GunItemDataAccessor.java).
- Attachment data is data-driven: modifier map, weight, extended mag level, flash hider, smoke hider/speed/count/direction, melee data — [AttachmentData.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/resource/pojo/data/attachment/AttachmentData.java). The gun model has `<type>_pos` anchor bones where attachment models are drawn — [BedrockGunModel.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/client/model/BedrockGunModel.java).
- Bullet is still an entity: tracking range 5, interval 5, no velocity updates, noSave — [EntityKineticBullet.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java) line 89.
- Scope: stencil buffer plus an experimental screen-space lens pass with its own shader and direct `GL30`/`GL11` framebuffer blits, with a fallback to "normal scopes" — [ScopeLensRenderer.java](https://github.com/MCModderAnchor/TACZ/blob/3d994ee/src/main/java/com/tacz/guns/client/renderer/scope/ScopeLensRenderer.java).

**TACZ Refabricated 1.21.1 (commit 4b8dc17, 2026-12-14; Fabric, unofficial)**
- Adds `RenderTargetMixin` to enable a stencil on the main render target; a code comment says enabling it during an item draw invalidates the target's attachments — [RenderHelper.java](https://github.com/Sh1roCu/TACZ-Refabricated/blob/4b8dc17/src/main/java/com/tacz/guns/util/RenderHelper.java), [RenderTargetMixin.java](https://github.com/Sh1roCu/TACZ-Refabricated/blob/4b8dc17/src/main/java/cn/sh1rocu/tacz/mixin/client/RenderTargetMixin.java). Page: [Modrinth](https://modrinth.com/mod/tacz-refabricated) (GPL-3.0, 1.20.1 and 1.21-1.21.1).

**Superb Warfare 1.21 (commit 8f95c27, 2026-12-23)**
- Separate low-detail gun models and animations (`models/bedrock/gun_lod`) — [GunLODModelReloadListener.kt](https://github.com/Mercurows/SuperbWarfare/blob/8f95c27/src/main/kotlin/com/atsuishio/superbwarfare/resource/model/GunLODModelReloadListener.kt). Attachment data classes (slots, modifiers, scope, laser, flashlight, shield, sub-weapon) — [data/attachment](https://github.com/Mercurows/SuperbWarfare/tree/8f95c27/src/main/kotlin/com/atsuishio/superbwarfare/data/attachment).
- Entity registrations still use `setTrackingRange(64)`; 17 lines set `setUpdateInterval(1)` — [ModEntities.kt](https://github.com/Mercurows/SuperbWarfare/blob/8f95c27/src/main/kotlin/com/atsuishio/superbwarfare/init/ModEntities.kt).

**Vic's Point Blank**
- ARR licence, no source link; versions 1.20.1, 1.21-1.21.1, 1.21.11, 26.1.2 (Fabric, Forge, NeoForge); no 26.2 listed — [Modrinth](https://modrinth.com/mod/vics-point-blank).

**Measured performance reports**
- None usable: see Gaps.

**26.4 and Vulkan (outside our target)**
- A third-party blog says Iris 1.12 runs on Vulkan for 26.4; not confirmed against Iris's changelog — [doortogaming](https://doortogaming.com/blog/minecraft-26-4-vulkan-default-what-breaks).

### Inferences
- Do not copy TACZ-style stencil or lens scopes: they are raw GL (cannot work on the 26.2 Vulkan backend) and needed loader-specific mixins. A HUD scope overlay (spyglass style) or a model-only sight is the safe route.
- A LOD/simple model for third person and GUI is cheap with item JSON: `select` on `display_context`.
- A dedicated Spark + frame-time test in Project Nublar is still required; no external number can stand in for it.

### Gaps
- No published Spark/TPS profile or trustworthy FPS benchmark of TACZ, Superb Warfare or Point Blank was found (a few web searches; issue trackers were not paged through). A web-search summary claimed a TaCZ optimisation addon ("TaCZ:Accel") stays within about 3% average FPS of stock TACZ; its page was not opened, so treat it as unverified.
- Point Blank internals were not inspected (no source; jar not decompiled).
- TACZ and Superb Warfare were read by file search and selected lines, not reviewed in full.
