# Repo and vanilla code checks for the F4.7 gun design (read 2026-12-25)

Source key (every code fact is a local path with lines unless a URL is given):
- `V/` = `/root/.cache/minecraft-modding-mcp/decompiled/cbba758487b3c940f2e36606893f2611be067f814ddf0266b5e6748ffd08c221/net/minecraft/` (decompiled 26.2; data tags under `V/../../data/minecraft/`, OpenAL under `V/../../com/mojang/blaze3d/`).
- `M/` = `/home/user/Project-Nublar/common/src/main/java/net/dumbcode/projectnublar/`.
- `GL/` = GeckoLib 5.5.8 sources, `com/geckolib/` inside [geckolib-neoforge-26.2-5.5.8-sources.jar](https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/com/geckolib/geckolib-neoforge-26.2/5.5.8/geckolib-neoforge-26.2-5.5.8-sources.jar) (version from `/home/user/Project-Nublar/gradle.properties`, `geckolib_version=5.5.8`). Only the NeoForge artifact was read.
- `graphify-out/graph.json` does not exist, so grep was used.
- Tags: [read] = read in code; [computed]; [inference]; [unverified].

## Which design points are confirmed possible with existing vanilla or mod mechanisms, and which need new code?

### Takeaway
Hiding attachment bones per stack, claim-checked block breaking, shield blocking, kill credit, statistics, advancements and emissive model parts all have existing hooks. New code is needed for bone selection, armour penetration without an enchantment, the mounted-gun entity, grenade bounce, a gun-voice cap, a client-side brighter view and fence cutting by ray.

### Cited Findings

**1. GeckoLib bones and item animation** [read]
- There is no `GeoBone.setHidden` in 5.5.8. Visibility is per render pass on a `BoneSnapshot`: `skipRender(boolean)` (this bone's cubes; children still draw) and `skipChildrenRender(boolean)` — `GL/animation/state/BoneSnapshot.java` lines 210-224.
- The hook is `GeoRenderer.adjustModelBonesForRender(RenderPassInfo, BoneSnapshots)` ("positioning/scaling/rotating or hiding bones") — `GL/renderer/base/GeoRenderer.java` lines 162-165. `RenderPassInfo.create` registers it as a bone updater after the animation controllers — `GL/renderer/base/RenderPassInfo.java` lines 277-288.
- Per stack works for items: `GeoItemRenderer.RenderData` carries the `ItemStack` — `GL/renderer/GeoItemRenderer.java` line 92; `GeoRenderer.addRenderData(animatable, relatedObject, renderState, partialTick)` is the empty hook to copy stack data into the render state — `GeoRenderer.java` line 88; model resource and instance id are per stack (`getInstanceId` -> `GeoItem.getId(stack)`) — `GeoItemRenderer.java` lines 139-143.
- Snapshots are created per touched bone per pass (`bone.frameSnapshot = BoneSnapshot.create(bone)`), applied and cleaned up around the render — `RenderPassInfo.java` lines 213-255, 293-311. A skipped cuboid bone emits no vertices — `GL/cache/model/cuboid/CuboidGeoBone.java` line 23; `GeoBone.java` line 114 for children. GeckoLib's own layers hide bones this way (`GL/renderer/layer/builtin/ItemArmorGeoLayer.java` line 366, `renderer/GeoArmorRenderer.java` line 233).
- The mod today: `SimpleGeoItemRenderer extends GeoItemRenderer` with only a constructor (`M/client/renderer/SimpleGeoItemRenderer.java` lines 13-16); `GeoMultiBlockItem implements GeoItem` registers no controllers and supplies the renderer through `createGeoRenderer` (`M/item/GeoMultiBlockItem.java` lines 19-49).
- Server trigger: `SingletonGeoAnimatable.triggerAnim(entity, instanceId, controller, anim)`; on the client it plays locally with no packet, on the server it sends — `GL/animatable/SingletonGeoAnimatable.java` lines 40-55. The packet is `SingletonAnimTriggerPacket(String syncableId, VarLong instanceId, Optional<String> controller, String anim)` — `GL/network/packet/singleton/SingletonAnimTriggerPacket.java` lines 18-25; `syncableId` is the item class name plus a number — `GL/cache/SyncedSingletonAnimatableCache.java` lines 50-62. NeoForge sends it to all players tracking the entity and the entity itself — `GL/network/GeckoLibNetworkingNeoForge.java` lines 51-53. `GeoItem.registerSyncedAnimatable` must be called — `GL/animatable/GeoItem.java` lines 28-33.
- Stack ids: `GeoItem.getOrAssignId(stack, level)` writes the `stack_animatable_id` component (persistent, synced) — `GeoItem.java` lines 43-56, `GL/GeckoLibConstants.java` line 17.
- GeckoLib ships `AutoGlowingGeoLayer` (emissive layer) — `GL/renderer/layer/builtin/AutoGlowingGeoLayer.java` (present; not read).

**Gun-mod example of the same thing** [read]
- Just Enough Guns New 1.8.5 (GPL-2.0, 26.2 NeoForge and Fabric) hides attachment bones exactly with `snapshots.ifPresent(name, s -> s.skipRender(..))` — [source](https://github.com/maoruiQa/just-enough-guns-neoforge), `src/client/java/ttv/migami/jeg/client/render/gun/GunAttachmentVisibility.java` lines 103-143.

**2. Armour penetration hooks** [read]
- `CombatRules.getDamageAfterAbsorb`: `toughness = 2 + T/4; real = clamp(A - dmg/toughness, 0.2A, 20); fraction = real/25`; then, only if `source.getWeaponItem() != null` on the server, `fraction = clamp(EnchantmentHelper.modifyArmorEffectiveness(level, weapon, victim, source, fraction), 0, 1)`; `taken = dmg*(1-fraction)` — `V/world/damagesource/CombatRules.java` lines 16-32.
- `modifyArmorEffectiveness` iterates only the stack's `ENCHANTMENTS` component — `V/world/item/enchantment/EnchantmentHelper.java` lines 126-131, 192-200. So a damage-type JSON or a plain item component cannot use `minecraft:armor_effectiveness`; it has to be an enchantment on the gun stack.
- The effect is a value effect with damage-context conditions (`damage_source` can be tested) — `V/world/item/enchantment/Enchantment.java` lines 305-313, 446-468. Value effects are `add`, `multiply`, `set`, `remove_binomial`, `exponential`, `all_of` — `V/world/item/enchantment/effects/EnchantmentValueEffect.java` lines 16-21.
- Breach is `add -0.15 per level` on the armour FRACTION (percentage points off the reduction, not a share of the armour) — `V/world/item/enchantment/Enchantments.java` line 1198. "Ignore 25% of the armour's reduction" is `multiply 0.75`.
- `getWeaponItem()` = `directEntity.getWeaponItem()` (`V/world/damagesource/DamageSource.java` lines 67-69), null for a plain entity (`V/world/entity/Entity.java` line 4025). Arrows return the stack they were fired from (`V/world/entity/projectile/arrow/AbstractArrow.java` lines 571-573). So a travelling bullet/mounted-gun entity must override it; a hitscan source with `directEntity = shooter` reads the shooter's main hand.
- Items can carry registry-dependent default components: `Item.Properties.delayedComponent` — `V/world/item/Item.java` line 666.
- `armor` is clamped 0..30 and `armor_toughness` 0..20 — `V/world/entity/ai/attributes/Attributes.java` lines 13-16. `getArmorValue` floors the armour value — `V/world/entity/LivingEntity.java` lines 1869-1871.
- `bypasses_armor` skips armour and armour wear (`LivingEntity.java` lines 1893-1900). `bypasses_enchantments` (only `sonic_boom`) skips Protection; Protection = `EnchantmentHelper.getDamageProtection` then `damage*(1-clamp(EPF,0,20)/25)` (`LivingEntity.java` lines 1902-1940; `CombatRules.java` lines 34-37). Armour is applied before Protection (lines 1943-1946).
- EPF per level: Protection 1 (all except `bypasses_invulnerability`), Fire 2, Feather Falling 3, Blast 2 (`is_explosion`), Projectile 2 (`is_projectile`); they are in an exclusive set (one per piece) — `Enchantments.java` lines 138-286.
- Damage-type tags in vanilla data: `is_projectile` = arrow, trident, mob_projectile, unattributed_fireball, fireball, wither_skull, thrown, wind_charge; `is_explosion` = fireworks, explosion, player_explosion, bad_respawn_point; `bypasses_cooldown` empty; `bypasses_shield` = `#bypasses_armor` + cactus, campfire, fire, lava, lightning etc.; `damages_helmet` = falling blocks — `V/../../data/minecraft/tags/damage_type/*.json`.
- A custom damage type gets NONE of these unless the mod adds it to the tag files. The mod's one damage type, `vehicle_hit`, is at `common/src/main/resources/data/projectnublar/damage_type/vehicle_hit.json` (`scaling: never`). Player damage is rescaled on Easy/Hard/Peaceful when `scalesWithDifficulty()` — `V/world/entity/player/Player.java` lines 687-699 — so use `scaling: never` for fixed PvP numbers.
- So a hitscan gun is a "projectile" only if its damage type is added to `#is_projectile`; then Projectile Protection applies.

**3. Shields** [read]
- `BlocksAttacks(block_delay_seconds, disable_cooldown_scale, damage_reductions[horizontal_blocking_angle=90, type?, base, factor], item_damage{threshold, base, factor}, bypassed_by, block_sound, disabled_sound)` — `V/world/item/component/BlocksAttacks.java` lines 28-53, 137-168. Item wear = `floor(base + factor*blocked)` when blocked >= threshold (default 1, 0, 1) — lines 170-193.
- `applyItemBlocking`: needs `getItemBlockingWith()` (an item in use); arrows with pierce > 0 pass; angle is HORIZONTAL only, between the head yaw and `source.getSourcePosition()`; a source with no position counts as 180 degrees — `V/world/entity/LivingEntity.java` lines 1299-1335. So cover is not limited in height.
- Source position is the direct entity's position unless given — `DamageSource.java` lines 104-110.
- Disable: a non-projectile hit whose direct entity is living calls `blockUsingItem` (lines 1325-1327), which knocks the attacker back (`blockedByItem`) and, for players, disables with the attacker's `weapon.disable_blocking_for_seconds` — `Player.java` lines 707-714, `LivingEntity.java` lines 3955-3959. `BlocksAttacks.disable(level, user, seconds, stack)` is public and can be called by gun code — `BlocksAttacks.java` lines 81-103.
- While a player is using an item the client swallows attack clicks — `V/client/Minecraft.java` lines 1924-1935.
- The mod already listens to incoming damage on both loaders: NeoForge `LivingIncomingDamageEvent` (`neoforge/src/main/java/net/dumbcode/projectnublar/event/NeoForgeGameEvents.java` line 370), Fabric `ServerLivingEntityEvents.ALLOW_DAMAGE` (`fabric/src/main/java/net/dumbcode/projectnublar/ProjectNublarFabric.java` line 273).

**4. Mounted gun as an entity** [read]
- Item-to-entity placement exists in vanilla (`V/world/item/ArmorStandItem.java` `useOn` line 28; `BoatItem.java` `use` line 31; `MinecartItem.java`) and in the mod (`M/entity/vehicle/VehicleBodyItem.java` `use`, lines 40-68, with a fits check and `awardStat`).
- Rider yaw limit: `AbstractBoat.clampRotation` clamps to +-105 degrees and is called from `onPassengerTurned` and the ride position — `V/world/entity/vehicle/boat/AbstractBoat.java` lines 626, 671-683.
- The mod's seats: `VehicleEntity.canAddPassenger/addPassenger/getPassengerAttachmentPoint/positionRider/onPassengerTurned` delegate to `VehicleSeats` — `M/entity/vehicle/VehicleEntity.java` lines 550-605; `VehicleSeats.turnAlong/sitStraight` line 80-101 (no view limit, unlike boats).
- Passengers (other than a steering boat rider) keep the use and attack keys — `V/client/player/LocalPlayer.java` lines 966-979 (read in round two).
- Vanilla `Interaction` is a size-configurable click box entity — `V/world/entity/Interaction.java` lines 25-68. A mounted gun needs its own entity class anyway (it must save the stack).

**6. Electric fence** [read]
- One `Connection` is one wire span through one block: rotated ray box, 8 small AABBs for collision, `broken` flag saved as `broken` — `M/block/api/fence/Connection.java` lines 46-168, 373-379; `M/block/api/fence/BlockConnectableBase.java` lines 223-246.
- Cut: `Connection.setBroken(true)` -> `refreshOwner` -> `BlockEntityElectricFenceBase.onConnectionChanged` (resets collision and power caches) — `Connection.java` lines 168-211; `M/block/entity/BlockEntityElectricFenceBase.java` lines 152-156. `reportRun` marks every block of the run in `FenceReports` — lines 221-229. A wire has power only when its whole run is complete (class comment, lines 213-216).
- A hand break: `playerWillDestroy` finds the looked-at wire, `setBroken(true)`, keeps the block, then `breakUnsupportedFloatingConnections` (public static, line 278) — `BlockConnectableBase.java` lines 420-440.
- Repair: wire spool, `WireSpoolRepair.tryRepair` (repairs the nearest or first broken wire, uses one spool) — `M/block/api/fence/WireSpoolRepair.java`.
- AI does notice: `FenceReports` hands changed positions once per tick (`M/world/FenceReports.java`); listeners are `PathReplan::tellWalkers`, which marks changes on the route of walking animals (`M/entity/dinosaur/ai/util/PathReplan.java` lines 70, 98-153; FenceReports' javadoc: "an animal that walks round a fence comes through the gap when a wire is cut in front of it"), and `AreaWatch::fencesChanged`, which re-checks room/territory records (`M/entity/dinosaur/ai/behavior/social/AreaWatch.java` lines 56-69; registered in `RoomRecords.java` line 58). Only starving animals break fences themselves (`M/entity/dinosaur/Dinosaur.java` lines 2917-2926, 3064).
- Shapes: collision = union of the 8 AABBs per unbroken wire (`BlockConnectableBase.getCollisionShape`, line 113); outline = `DelegateVoxelShape` whose clip returns a `DelegateBlockHitResult` with a `HitChunk` naming the wire (lines 107-142). `getRaytraceResult(level, pos, start, end)` is public static and returns that wire from the rotated boxes (lines 161-205).
- The fence block sets no strength (hardness and blast resistance 0) — `M/registry/BlockInit.java` lines 86-87.

**7. Light and night vision** [read]
- `LightmapRenderStateExtractor.extract` builds the per-client lightmap state: `brightness` from the gamma option minus darkness, `nightVisionEffectIntensity` from `MobEffects.NIGHT_VISION` (via `GameRenderer.nightVisionScale`, flickers in the last 200 ticks) or conduit power — `V/client/renderer/LightmapRenderStateExtractor.java` (`extract`, about lines 45-105); `GameRenderer.java` lines 369-372. It recalculates only after `tick()` sets `needsUpdate`.
- Item model cuboid elements accept `light_emission` 0..15 — `V/client/resources/model/cuboid/CuboidModelElement.java` lines 35-70.
- LambDynamicLights has 26.2 builds for Fabric and NeoForge (4.12.5+26.2) — [Modrinth API](https://api.modrinth.com/v2/project/lambdynamiclights/version?game_versions=%5B%2226.2%22%5D) (listing only; code not read for 26.2).
- Just Enough Guns places a temporary light BLOCK for effects (`DynamicLightBlock.setDelay`, `item/GunItem.java` lines 1457-1462), which is a world light update.

**8. 40 mm grenade** [read]
- `ThrowableProjectile.tick`: gravity (default 0.03), drag, move, then `hitTargetOrDeflectSelf` — `V/world/entity/projectile/ThrowableProjectile.java` lines 46-113; `ThrowableItemProjectile` adds the synced item stack and particles on hit (`throwableitemprojectile/ThrowableItemProjectile.java` lines 79-90).
- Block hit default only calls `state.onProjectileHit` — `Projectile.java` lines 312-315. Wind charge explodes and discards on hit (`hurtingprojectile/windcharge/AbstractWindCharge.java` lines 103-112). A grep of `world/entity/projectile` for "bounce" found none; `ProjectileDeflection` is for entity deflection and the world border (`Projectile.java` lines 244-265).
- Fuse pattern: `PrimedTnt` synced fuse, default 80, explode at 0 — `V/world/entity/item/PrimedTnt.java` lines 34-124.

**9. Sound** [read]
- Channel pools: total = OpenAL mono sources (default 30); streaming = clamp(sqrt(total),2,8); static = clamp(total-streaming,8,255); a full pool returns null and the NEW sound is dropped (`NOT_STARTED`), nothing is stolen — `V/../../com/mojang/blaze3d/audio/Library.java` lines 27, 97-101, 298-309; `V/client/sounds/SoundEngine.java` lines 396-407.
- No per-event instance limit exists in `SoundEngine.play` (lines 355-445). `SoundManager.play/stop/isActive/queueTickingSound` are public — `V/client/sounds/SoundManager.java` lines 145-200. Categories: master, music, record, weather, block, hostile, neutral, player, ambient, voice, ui — `V/sounds/SoundSource.java`.
- `attenuation_distance` per sound in `sounds.json`, default 16; effective = `max(volume,1) * it`, linear — `V/client/resources/sounds/SoundEventRegistrationSerializer.java` line 60; `SoundEngine.java` lines 370-371.

**10. Stats, criteria, advancements, commands** [read]
- Vanilla custom stats are `Registry.register(BuiltInRegistries.CUSTOM_STAT, id, id)` plus `Stats.CUSTOM.get(id, formatter)` — `V/stats/Stats.java` lines 99-103.
- Objective criteria include `deathCount`, `playerKillCount`, `totalKillCount`, `teamkill.<colour>`, `killedByTeam.<colour>` — `V/world/scores/criteria/ObjectiveCriteria.java` lines 28-38; awarded in `ServerPlayer.awardKillScore` — `V/server/level/ServerPlayer.java` lines 973-990.
- Kill credit: `source.getEntity()` being a player sets `lastHurtByPlayer` for 100 ticks — `LivingEntity.java` lines 1353-1360; `die` calls `getKillCredit().awardKillScore` (lines 1445-1447, 1967+). Constructor: `DamageSource(type, directEntity, causingEntity)` — `DamageSource.java`.
- Advancements: `player_killed_entity` / `entity_killed_player` take `player`, `entity`, `killing_blow` (`DamageSourcePredicate`: damage-type tags, direct_entity, source_entity, is_direct) — `V/advancements/triggers/KilledTrigger.java` lines 29-33; `V/advancements/predicates/DamageSourcePredicate.java` lines 16-23; `player_hurt_entity` exists (`triggers/CriteriaTriggers.java` line 15).
- `/damage <target> <amount> [<damageType>] [at <location> | by <entity> [from <cause>]]` takes any registered damage type — `V/server/commands/DamageCommand.java` lines 36-100.
- Death message key `death.attack.<message_id>` (`.item`, `.player`) — `DamageSource.java` lines 71-86.
- The mod uses vanilla `Stats.ITEM_USED` and one vanilla criterion trigger today (`M/entity/vehicle/VehicleBodyItem.java` line 66; `M/entity/dinosaur/PartEntity.java` line 353); no custom stat found by grep.

**11. Other gun mods for 26.2**
- Modrinth lists for 26.2 (search "gun", mods, fabric/neoforge): several datapack-style gun packs and Just Enough Guns New — [Modrinth search](https://api.modrinth.com/v2/search?query=gun&facets=%5B%5B%22versions%3A26.2%22%5D%5D) [search-summary].
- A web search also lists an unofficial "TaCZ Reforged" 26.2 port on CurseForge ([page](https://www.curseforge.com/minecraft/mc-mods/tacz-reforged)); not opened, licence and source unknown [unverified].
- Just Enough Guns New, inspected: source tarball of the default branch ([repo](https://github.com/maoruiQa/just-enough-guns-neoforge), mod_version 1.8.5, MC 26.2) and the class list of `jegn-1.8.5+neoforge26.2.jar`. Only selected lines were read [read, partial]:
  - Bullets are entities (`entity/BulletEntity extends Projectile`, `ProjectileUtil.getHitResultOnMoveVector`, `Level.clip`), lines 81, 254, 316, 1652.
  - Scope: a full-screen GUI blit fading in with ADS, first person only (`client/ScopeOverlayRenderer.java` lines 25-55); HUD in `client/ClientHudRenderer.java` (not read).
  - Block damage: `level.destroyBlock(pos, false)` with no breaker and no break event or `mayInteract` (`entity/BulletEntity.java` line 870; `gun/BulletPenetrationHelper.java` line 156). This bypasses claim mods (see the claims section). Do not copy it.
- Vic's Point Blank was not inspected (it has no 26.2 build).

### Inferences
- Attachment bones: subclass `GeoItemRenderer` (same shape as `SimpleGeoItemRenderer`), override `addRenderData` to put the stack's attachment choice into a `DataTicket`, override `adjustModelBonesForRender` to call `skipRender(true)` and `skipChildrenRender(true)` for each unused group. Cost is one small snapshot per hidden bone per pass; hidden parts save vertices. Not measured. Hide the list precomputed per attachment choice to avoid per-frame allocation in mod code.
- Animations: trigger on the client from the mod's own shot message (no GeckoLib packet, no extra component). A server `triggerAnim` per shot costs roughly 60-80 bytes per tracking player per shot [computed from the fields, not measured] plus a stack write for the id.
- Armour penetration has three routes: (a) a hidden enchantment on the gun stack with `armor_effectiveness` `multiply` (no Java; but visible in tooltip unless hidden, removable by grindstone, and the source must report the gun as weapon item); (b) one common mixin on `CombatRules.getDamageAfterAbsorb` keyed on a mod damage-type tag (smallest, exact, independent of the held item); (c) splitting a hit into armoured and `bypasses_armor` parts (breaks on the 10-tick hurt window). (b) is the cleanest.
- Bullet damage type tags: add to `#is_projectile` (Projectile Protection applies, no knockback onto the shooter from a shield) and `#bypasses_cooldown`; do not add to `#bypasses_shield`; `#no_knockback` for automatics.
- M134 as item and placed entity: the entity holds the `ItemStack` (ammo and heat stay in its components), placed with `useOn` like an armour stand, picked up by returning that stack; rider = gunner; yaw clamp copied from `AbstractBoat.clampRotation`; `getWeaponItem()` returns the stack. No existing mod class can be reused as is (vehicle seat classes are bound to `VehicleEntity`).
- Grenade: `ThrowableItemProjectile` with `onHitBlock` overridden to reflect the velocity on `hitResult.getDirection()` with a damping factor, move to the hit point, and count a fuse in `tick`. Bounce is new code. Smoke: client-spawned particles from one synced flag, within the caps in the round-two notes.
- Gun voices: the client keeps its own list of gun `SoundInstance`s, stops the oldest with `SoundManager.stop` before the 13th, and runs one `AbstractTickableSoundInstance` loop per automatic firer. Vanilla will not steal voices for you.
- Brighter view: a client mixin at the tail of `LightmapRenderStateExtractor.extract` raising `nightVisionEffectIntensity` (night-vision scope) costs no world light updates. It brightens the whole screen; a true flashlight CONE is not possible through the lightmap and would need a post effect or shader [unverified]. Vanilla has no moving light.
- Fence hit by ray: clip with `ClipContext.Block.COLLIDER`; if the hit block is a connectable fence, call `BlockConnectableBase.getRaytraceResult(level, pos, start, end)` and cut the returned wire with `setBroken(true)`, `setChanged`, `breakUnsupportedFloatingConnections`. A small public helper on the fence class would share this with `playerWillDestroy`. A ray that passes between wires continues; the clip must then be restarted past the block.
- Stats: register a few `projectnublar:*` custom stats on both loaders; datapacks then get `minecraft.custom:projectnublar.<id>` criteria [inference from vanilla naming, not tested].

### Gaps
- GeckoLib Fabric artifact networking not read; per-frame cost of bone hiding not measured.
- Whether NeoForge 26.2 offers an armour-reduction modifier on its damage event (an alternative to the mixin) was not checked.
- How architectury/`DeferredRegister` registers `CUSTOM_STAT` on each loader was not checked.
- Post-effect options for a flashlight cone, the gamma clamp, and LambDynamicLights' API were not checked.
- Grenade bounce feel and smoke cost need a game test.

## What are the exact kill tables for players in every armour tier and for every dinosaur?

### Takeaway
Against full netherite with Protection IV, a 6-damage bullet needs 38 hits (14 damage: 13) unless armour is partly ignored; dinosaurs have no toughness, so penetration matters much less against them than against diamond or netherite players.

### Cited Findings
- Formula [computed from `CombatRules.java` lines 16-37]: `real = clamp(A - d/(2+T/4), 0.2A, 20)`; `taken = d * (1 - (real/25)*(1-ig)) * (1 - min(EPF,20)/25)`; `hits = ceil(HP/taken)`. `ig` = share of the armour reduction ignored (the `multiply (1-ig)` form; Breach-style `add` gives different numbers). Protection is not reduced by `ig`.
- Player armour (all four pieces): iron A=15 T=0; diamond A=20 T=8; netherite A=20 T=12 — `V/world/item/equipment/ArmorMaterials.java` lines 18-32. Protection IV x4 = EPF 16. Projectile Protection IV x4 = EPF 32, capped 20 — `Enchantments.java` lines 138-286.
- Species adult base values (`max_health`, `defense`): Velociraptor 35/4, Dilophosaurus 40/3, Gallimimus 40/2, Triceratops 140/14, T. rex 155/12, Brachiosaurus 300/10 — `common/src/main/resources/data/projectnublar/species/*.json`. `defense` becomes `Attributes.ARMOR`, multiplied by the defence gene and the growth attack share; health by the health gene and growth health share — `M/entity/dinosaur/GenomeEffects.java` lines 203-226. No toughness is set (grep). Part hits forward `damage * damageMultiplier` to the parent — `M/entity/dinosaur/PartEntity.java` lines 361-364.
- Assumptions of the tables: every hit counts in full (`bypasses_cooldown`, or hits 10+ ticks apart), no regeneration, no absorption or Resistance, no difficulty scaling, adult dinosaur with gene factor 1, armour durability unchanged during the fight.


**Armour ignored 0%** (damage per hit / hits to kill 20 HP)

| Armour | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| None | 4.00 / 5 | 6.00 / 4 | 9.00 / 3 | 14.00 / 2 | 30.00 / 1 | 60.00 / 1 |
| Iron | 1.92 / 11 | 3.12 / 7 | 5.22 / 4 | 9.52 / 3 | 26.40 / 1 | 52.80 / 1 |
| Diamond | 0.96 / 21 | 1.56 / 13 | 2.61 / 8 | 4.76 / 5 | 15.00 / 2 | 48.00 / 1 |
| Netherite | 0.93 / 22 | 1.49 / 14 | 2.45 / 9 | 4.37 / 5 | 13.20 / 2 | 40.80 / 1 |
| Neth+Prot IV x4 | 0.33 / 60 | 0.54 / 38 | 0.88 / 23 | 1.57 / 13 | 4.75 / 5 | 14.69 / 2 |
| Neth+Proj Prot IV x4 (EPF 20) | 0.19 / 108 | 0.30 / 68 | 0.49 / 41 | 0.87 / 23 | 2.64 / 8 | 8.16 / 3 |

**Armour ignored 25%** (damage per hit / hits to kill 20 HP)

| Armour | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| None | 4.00 / 5 | 6.00 / 4 | 9.00 / 3 | 14.00 / 2 | 30.00 / 1 | 60.00 / 1 |
| Iron | 2.44 / 9 | 3.84 / 6 | 6.17 / 4 | 10.64 / 2 | 27.30 / 1 | 54.60 / 1 |
| Diamond | 1.72 / 12 | 2.67 / 8 | 4.21 / 5 | 7.07 / 3 | 18.75 / 2 | 51.00 / 1 |
| Netherite | 1.70 / 12 | 2.62 / 8 | 4.09 / 5 | 6.78 / 3 | 17.40 / 2 | 45.60 / 1 |
| Neth+Prot IV x4 | 0.61 / 33 | 0.94 / 22 | 1.47 / 14 | 2.44 / 9 | 6.26 / 4 | 16.42 / 2 |
| Neth+Proj Prot IV x4 (EPF 20) | 0.34 / 59 | 0.52 / 39 | 0.82 / 25 | 1.36 / 15 | 3.48 / 6 | 9.12 / 3 |

**Armour ignored 50%** (damage per hit / hits to kill 20 HP)

| Armour | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| None | 4.00 / 5 | 6.00 / 4 | 9.00 / 3 | 14.00 / 2 | 30.00 / 1 | 60.00 / 1 |
| Iron | 2.96 / 7 | 4.56 / 5 | 7.11 / 3 | 11.76 / 2 | 28.20 / 1 | 56.40 / 1 |
| Diamond | 2.48 / 9 | 3.78 / 6 | 5.80 / 4 | 9.38 / 3 | 22.50 / 1 | 54.00 / 1 |
| Netherite | 2.46 / 9 | 3.74 / 6 | 5.72 / 4 | 9.18 / 3 | 21.60 / 1 | 50.40 / 1 |
| Neth+Prot IV x4 | 0.89 / 23 | 1.35 / 15 | 2.06 / 10 | 3.31 / 7 | 7.78 / 3 | 18.14 / 2 |
| Neth+Proj Prot IV x4 (EPF 20) | 0.49 / 41 | 0.75 / 27 | 1.14 / 18 | 1.84 / 11 | 4.32 / 5 | 10.08 / 2 |

**Armour ignored 75%** (damage per hit / hits to kill 20 HP)

| Armour | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| None | 4.00 / 5 | 6.00 / 4 | 9.00 / 3 | 14.00 / 2 | 30.00 / 1 | 60.00 / 1 |
| Iron | 3.48 / 6 | 5.28 / 4 | 8.05 / 3 | 12.88 / 2 | 29.10 / 1 | 58.20 / 1 |
| Diamond | 3.24 / 7 | 4.89 / 5 | 7.40 / 3 | 11.69 / 2 | 26.25 / 1 | 57.00 / 1 |
| Netherite | 3.23 / 7 | 4.87 / 5 | 7.36 / 3 | 11.59 / 2 | 25.80 / 1 | 55.20 / 1 |
| Neth+Prot IV x4 | 1.16 / 18 | 1.75 / 12 | 2.65 / 8 | 4.17 / 5 | 9.29 / 3 | 19.87 / 2 |
| Neth+Proj Prot IV x4 (EPF 20) | 0.65 / 31 | 0.97 / 21 | 1.47 / 14 | 2.32 / 9 | 5.16 / 4 | 11.04 / 2 |

**Dinosaurs, armour ignored 0%** (damage per hit / hits to kill)

| Species (HP, armour) | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| Velociraptor (35, 4) | 3.68 / 10 | 5.76 / 7 | 8.71 / 5 | 13.55 / 3 | 29.04 / 2 | 58.08 / 1 |
| Dilophosaurus (40, 3) | 3.84 / 11 | 5.86 / 7 | 8.78 / 5 | 13.66 / 3 | 29.28 / 2 | 58.56 / 1 |
| Gallimimus (40, 2) | 3.94 / 11 | 5.90 / 7 | 8.86 / 5 | 13.78 / 3 | 29.52 / 2 | 59.04 / 1 |
| Triceratops (140, 14) | 2.08 / 68 | 3.36 / 42 | 5.58 / 26 | 10.08 / 14 | 26.64 / 6 | 53.28 / 3 |
| T. rex (155, 12) | 2.40 / 65 | 3.84 / 41 | 6.30 / 25 | 11.20 / 14 | 27.12 / 6 | 54.24 / 3 |
| Brachiosaurus (300, 10) | 2.72 / 111 | 4.32 / 70 | 7.02 / 43 | 12.32 / 25 | 27.60 / 11 | 55.20 / 6 |

**Dinosaurs, armour ignored 25%** (damage per hit / hits to kill)

| Species (HP, armour) | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| Velociraptor (35, 4) | 3.76 / 10 | 5.82 / 7 | 8.78 / 4 | 13.66 / 3 | 29.28 / 2 | 58.56 / 1 |
| Dilophosaurus (40, 3) | 3.88 / 11 | 5.89 / 7 | 8.84 / 5 | 13.75 / 3 | 29.46 / 2 | 58.92 / 1 |
| Gallimimus (40, 2) | 3.95 / 11 | 5.93 / 7 | 8.89 / 5 | 13.83 / 3 | 29.64 / 2 | 59.28 / 1 |
| Triceratops (140, 14) | 2.56 / 55 | 4.02 / 35 | 6.43 / 22 | 11.06 / 13 | 27.48 / 6 | 54.96 / 3 |
| T. rex (155, 12) | 2.80 / 56 | 4.38 / 36 | 6.98 / 23 | 11.90 / 14 | 27.84 / 6 | 55.68 / 3 |
| Brachiosaurus (300, 10) | 3.04 / 99 | 4.74 / 64 | 7.51 / 40 | 12.74 / 24 | 28.20 / 11 | 56.40 / 6 |

**Dinosaurs, armour ignored 50%** (damage per hit / hits to kill)

| Species (HP, armour) | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| Velociraptor (35, 4) | 3.84 / 10 | 5.88 / 6 | 8.86 / 4 | 13.78 / 3 | 29.52 / 2 | 59.04 / 1 |
| Dilophosaurus (40, 3) | 3.92 / 11 | 5.93 / 7 | 8.89 / 5 | 13.83 / 3 | 29.64 / 2 | 59.28 / 1 |
| Gallimimus (40, 2) | 3.97 / 11 | 5.95 / 7 | 8.93 / 5 | 13.89 / 3 | 29.76 / 2 | 59.52 / 1 |
| Triceratops (140, 14) | 3.04 / 47 | 4.68 / 30 | 7.29 / 20 | 12.04 / 12 | 28.32 / 5 | 56.64 / 3 |
| T. rex (155, 12) | 3.20 / 49 | 4.92 / 32 | 7.65 / 21 | 12.60 / 13 | 28.56 / 6 | 57.12 / 3 |
| Brachiosaurus (300, 10) | 3.36 / 90 | 5.16 / 59 | 8.01 / 38 | 13.16 / 23 | 28.80 / 11 | 57.60 / 6 |

**Dinosaurs, armour ignored 75%** (damage per hit / hits to kill)

| Species (HP, armour) | 4 | 6 | 9 | 14 | 30 | 60 |
|---|---|---|---|---|---|---|
| Velociraptor (35, 4) | 3.92 / 9 | 5.94 / 6 | 8.93 / 4 | 13.89 / 3 | 29.76 / 2 | 59.52 / 1 |
| Dilophosaurus (40, 3) | 3.96 / 11 | 5.96 / 7 | 8.95 / 5 | 13.92 / 3 | 29.82 / 2 | 59.64 / 1 |
| Gallimimus (40, 2) | 3.98 / 11 | 5.98 / 7 | 8.96 / 5 | 13.94 / 3 | 29.88 / 2 | 59.76 / 1 |
| Triceratops (140, 14) | 3.52 / 40 | 5.34 / 27 | 8.14 / 18 | 13.02 / 11 | 29.16 / 5 | 58.32 / 3 |
| T. rex (155, 12) | 3.60 / 44 | 5.46 / 29 | 8.33 / 19 | 13.30 / 12 | 29.28 / 6 | 58.56 / 3 |
| Brachiosaurus (300, 10) | 3.68 / 82 | 5.58 / 54 | 8.50 / 36 | 13.58 / 23 | 29.40 / 11 | 58.80 / 6 |

The "Proj Prot" row applies only if the bullet damage type is in `#is_projectile`; without the tag those players take the unenchanted-netherite value (or the Protection row if they wear Protection).

### Inferences
- Time to kill at the decided 0.5-0.8 s: with hits every 2 ticks (600 rounds/min), 0.6 s is about 7 hits [computed]. From the tables, that needs about 3 damage per hit on an unarmoured player and cannot be held across unarmoured to Protection IV netherite (4 to 38 hits at 6 damage) without very large penetration or a separate anti-armour rule.
- A damage-type-keyed mixin could also scale the Protection step if the design needs a tighter spread; `ig` alone cannot (Protection IV netherite at 75% ignored still needs 12 hits at 6 damage).

### Gaps
- Tables are worked out, not played. Growth, genes and the defence of young animals change the dinosaur rows.

## How must block damage be issued so claims and protection are respected?

### Takeaway
Use the mod's existing car-foliage pattern: `mayInteract` + `blockActionRestricted` + `Services.PLATFORM.firePlayerBlockBreak`, then `level.destroyBlock(pos, drop, shooter)`. The break event covers FTB Chunks, Flan, Cadmus and OPAC; passing the player as breaker also triggers OPAC's `Level.destroyBlock` mixin.

### Cited Findings
- `VehicleFoliage.mayBreak`: `driver.mayInteract(level,pos) && !driver.blockActionRestricted(level,pos,gameMode) && Services.PLATFORM.firePlayerBlockBreak(...)`, then `level.destroyBlock(pos, true, driver)` — `M/entity/vehicle/VehicleFoliage.java` lines 84-108.
- `firePlayerBlockBreak`: "Asks the other mods... It does not ask vanilla's own spawn protection" — `M/platform/services/IPlatformHelper.java` lines 188-205. NeoForge: `CommonHooks.fireBlockBreak(...).isCanceled()`, which also refuses when the game mode or main-hand item cannot break (javadoc) — `neoforge/src/main/java/net/dumbcode/projectnublar/platform/NeoForgePlatformHelper.java` lines 180-181. Fabric: `PlayerBlockBreakEvents.BEFORE` then `CANCELED` — `fabric/src/main/java/net/dumbcode/projectnublar/platform/FabricPlatformHelper.java` lines 198-204.
- Spawn protection and world border: `ServerLevel.mayInteract(player,pos)` -> `isUnderSpawnProtection` / border — `V/server/level/ServerLevel.java` lines 870-872; dedicated server only logic, ops exempt, none if no ops — `DedicatedServer.java` lines 517-531; `ServerPlayer.mayInteract` lines 2082-2084.
- Adventure mode: `Player.blockActionRestricted` — `V/world/entity/player/Player.java` lines 190-201. `ServerPlayerGameMode.destroyBlock` checks `canDestroyBlock`, game master blocks and `blockActionRestricted`, but not spawn protection (that is checked by the packet handler) — `V/server/level/ServerPlayerGameMode.java` lines 262-300. It breaks with the MAIN HAND item and damages it (`mineBlock`), so it is the wrong call for bullets.
- `Level.destroyBlock(pos, drop, breaker, limit)` does level event, drops, set, game event; no permission check of any kind — `V/world/level/Level.java` lines 278-300.
- Cracks: `ServerLevel.destroyBlockProgress(id, pos, 0..9)` goes to players within 32 blocks except the one whose entity id equals `id` — `ServerLevel.java` lines 1022-1033.
- FTB Chunks (default branch, MC 26.1.2): NeoForge `BreakBlockEvent` -> `blockBreak`, Fabric `PlayerBlockBreakEvents.BEFORE`; non-`ServerPlayer` breakers are allowed (`return true`) — [repo](https://github.com/FTBTeam/FTB-Chunks), `neoforge/.../NeoEventListeners.java` lines 183-187, `fabric/.../FabricEventListeners.java` lines 70-71, `common/.../FTBChunks.java` lines 285-291. Mob griefing: `EntityMobGriefingEvent` (line 258), explosions `ExplosionEvent.Detonate` (line 107).
- Open Parties and Claims (branch 26.2): `BreakBlockEvent` (`NeoForge/.../CommonEventsNeoForge.java` line 168), Fabric `PlayerBlockBreakEvents.BEFORE` in a protection phase (`CommonEventsFabric.java` line 104), and a mixin on `Level.destroyBlock` that cancels when the BREAKER ENTITY may not break there; a null entity is allowed (`Common/.../mixin/MixinLevel.java`, `server/core/ServerCore.java` lines 575-577). Living damage is also protected (NeoForge `LivingIncomingDamageEvent`, Fabric mixin) through `onLivingHurt` with the source entity (`event/CommonEvents.java` lines 304-321) — [repo](https://github.com/thexaero/open-parties-and-claims/tree/26.2).
- Flan (default branch, MC 26.3): NeoForge `BreakBlockEvent` at HIGHEST, Fabric `PlayerBlockBreakEvents.BEFORE`; allows non-`ServerPlayer` — [repo](https://github.com/Flemmli97/Flan), `neoforge/.../FlanNeoForge.java` line 46, `common/.../event/BlockInteractEvents.java` lines 57-78. Its 26.2 release is Fabric only on Modrinth (1.12.8) — [versions](https://api.modrinth.com/v2/project/flan/version).
- Cadmus (default branch, MC 1.21; no 26.x seen): NeoForge `BlockEvent.BreakEvent`, Fabric `PlayerBlockBreakEvents.BEFORE`, `ExplosionEvent.Detonate`, `EntityMobGriefingEvent`, `ProjectileImpactEvent` — [repo](https://github.com/terrarium-earth/Cadmus).
- Explosions: `ExplosionInteraction.MOB` needs `mob_griefing`; BLOCK/TNT destroy — `ServerLevel.java` lines 1223-1230 (round two). The claim mods above filter explosion block lists through their loader hooks.
- `mob_griefing` is used by the mod for animal damage (`M/entity/dinosaur/BodyBreaks.java` line 91). No vanilla rule covers a custom hitscan break.

### Inferences
- Gun block break, per block: server side only; shooter is a `ServerPlayer`; `mayInteract`; `!blockActionRestricted`; `firePlayerBlockBreak`; a mod config/game rule; then `level.destroyBlock(pos, drop, shooter)`. Skip unbreakable (`getDestroySpeed < 0`). NeoForge's hook tests the main-hand item, so a mounted gun whose gunner holds nothing or something else is judged by that item; test it.
- Fence wires are cut with `setBroken`, not `destroyBlock`, so no event fires by itself: run the same three checks on the fence position first.
- Keep bullet damage as a mod-held per-position value shown with `destroyBlockProgress` using a synthetic negative id per position (so the shooter also sees it), and ask the claim checks before the first crack, not only at the break.
- Set `source.getEntity()` to the shooter, so OPAC's entity protection and kill credit both work.
- A rocket or grenade should use `level.explode` with the shooter as source so claim mods' explosion hooks run; the fence's zero blast resistance means any block-breaking explosion removes it.
- Code with no player (a placed turret after the owner leaves) is allowed by FTB Chunks, Flan and OPAC (null entity); refuse block damage in that case.

### Gaps
- None of this was run with a claim mod installed. FTB Chunks 26.2 and Flan 26.2 branches were not read (nearest default branches were). FTB Chunks Modrinth listing was not found by slug, so its 26.2 availability is unverified.

## What is the cheapest correct way to make the minigun shield stop hits?

### Takeaway
Reuse vanilla's `blocks_attacks` maths: for the carried gun it is data only if the gun is "used" to brace; for the mounted gun (nobody "uses" an item while riding) return the gun stack from `getItemBlockingWith` with one small mixin, or add the plate test to the mod's own damage hook.

### Cited Findings
- `applyItemBlocking` runs inside `hurtServer` for every damage source and needs only `getItemBlockingWith()` plus the stack's `blocks_attacks` — `LivingEntity.java` lines 1188-1192, 1299-1340. It handles angle, excluded damage types, partial `base + factor` blocking, sound, wear and axe disable.
- It tests the horizontal angle only (no height), from the source position — lines 1312-1321.
- `getItemBlockingWith` is normally the item in use after `block_delay_seconds`; while using, the client drops attack clicks — `Minecraft.java` lines 1924-1935.
- Entity parts in this mod are full entities that must be spawned and positioned (`M/entity/dinosaur/DinosaurPart.java`, `PartEntity.java`), and part boxes are axis aligned.
- Fabric `ALLOW_DAMAGE` (the mod's existing hook) can only allow or refuse; NeoForge's event can change the amount [read for use in repo; API limits not re-read, unverified].

| Option | New code | Stops | Limits |
| --- | --- | --- | --- |
| `blocks_attacks` on the gun, carried, brace = use | component JSON; fire input read by the mod while using | everything not in `bypasses_shield`, front arc | gunner is slowed by `use_effects`; needs own left-click polling |
| Mixin: rider of mounted M134 reports the gun stack as blocking item | one common mixin | same, vanilla rules | whole front arc at every height |
| Damage event + own angle/plate test | two loader hooks (both exist) | what the test says | Fabric full block only |
| Entity part as plate | entity, spawn, position, sync | only things that physically hit the box | most costly; no melee-angle logic; AABB does not rotate |

### Inferences
- Cheapest correct: the mixin (mounted) and the component (carried). Set `horizontal_blocking_angle` to the plate's real arc (for a 14 px wide plate about 0.5 block ahead of the eye, about 40, which vanilla applies to each side [computed guess from the model size, not measured]), `item_damage.threshold` very high so the gunner's main-hand item is never worn (`hurtBlockingItem` uses the gunner's used hand — `LivingEntity.java` line 1324; test this for a rider).
- For exact cover (plate only, shots over it or at the legs get through), add one ray-against-plate test in the mod's bullet code, which already has the ray; vanilla blocking then stays for arrows and melee. That is a few arithmetic operations per shot at a mounted gunner.
- The bullet damage type must stay out of `#bypasses_shield`, or no shield of any kind stops bullets.

### Gaps
- The mixin route was not prototyped; side effects of `isBlocking()` returning true while riding (animation pose, sounds) need a test.

### PROPOSED for Project Nublar (proposals, not findings)
- Bones: one `GunGeoItemRenderer` for all guns, attachment choice -> hidden bone names from gun data.
- Animations: client-triggered from the mod's shot message.
- Damage: `projectnublar:bullet` type, `scaling: never`, tags `is_projectile`, `bypasses_cooldown`; penetration by one tag-keyed `CombatRules` mixin with a per-gun value.
- Blocks: one `mayBreak` helper shared with `VehicleFoliage`.
- Shield: mixin on the mounted rider plus plate ray test.
- Fence: public `cut` helper on the fence class used by hand break and ray.
