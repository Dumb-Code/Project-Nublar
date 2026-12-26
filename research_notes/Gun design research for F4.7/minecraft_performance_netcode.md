# Minecraft gun performance and netcode (NeoForge/Fabric, 1.20.1 to 26.2)

Notation: "26.2 jar" = read from bytecode of the Mojang 26.2 client jar (`javap`), obtained via the [Mojang version manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json). "Documented" items are under Cited Findings. Everything under Inferences is judgement or arithmetic, not measured. Mod source links are pinned to the commits read: TACZ `b971bad` (Forge 1.20.1), Superb Warfare `1d830be` (1.20.1), MrCrayfish `2ddb4d4` (1.19.x, 2023), WeaponMechanics `f9d2c42` (Paper plugin). Project Nublar targets 26.2 (repo `gradle.properties`), so none of these mods is a same-version reference.

## Which bullet model gives the best feel at the lowest cost per weapon type?

### Takeaway
The cheapest proven design is server-simulated bullets that clients never track as entities, with tracers drawn from one spawn packet (MrCrayfish). Full vanilla or entity bullets are only worth it for a few slow, visible objects (rocket, net, flare).

### Cited Findings
**What existing mods do**
- MrCrayfish (1.19): the bullet is registered with `setTrackingRange(0)`, no velocity updates and a null client factory, so it is never sent to clients. The code comment says projectiles are handled exclusively by the server "to drastically improve the performance". Grenades and missiles use tracked entities (range 100, interval 1). [ModEntities.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java)
- MrCrayfish spawns one server entity per pellet, ticks it immediately, then sends one `S2CMessageBulletTrail` holding all pellets' ids, positions, motions, colour, life and gravity to players in a radius. [ServerPlayHandler.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/network/ServerPlayHandler.java), [S2CMessageBulletTrail.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/network/message/S2CMessageBulletTrail.java)
- TACZ (1.20.1): the bullet is a real entity: `clientTrackingRange(5)` (80 blocks), `updateInterval(5)`, no velocity updates, `noSave`. Both sides integrate motion with friction and gravity. Each server tick it does a block raytrace from position to position+velocity, then an entity sweep along that segment (swept, so fast bullets do not tunnel). It has piercing and delayed explosion. [EntityKineticBullet.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)
- Superb Warfare (1.20.1): all projectiles, including ordinary bullets and the taser bullet, are tracked entities with `setTrackingRange(64)` (chunks) and `setUpdateInterval(1)`, the most network-heavy choice seen. [ModEntities.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/init/ModEntities.kt)
- WeaponMechanics (plugin): projectiles are its own server-side objects with an optional fake-entity "disguise" for visuals. [AProjectile.java](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/projectile/AProjectile.java)
- A third-party fork (TACZ Raycast) replaces TACZ's ballistic bullets with hitscan, citing delayed hits on high-ping or low-TPS servers. [Modrinth](https://modrinth.com/mod/tacz-raycast)

**Vanilla costs and primitives (26.2 jar)**
- Tracking: arrow = `clientTrackingRange(4)`, `updateInterval(20)`; snowball, small fireball and firework rocket = 4 / 10; large fireball = 4 / 10. [26.2 jar `EntityTypes`](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- Sweep helpers: `ProjectileUtil.getEntityHitResult` and `getManyEntityHitResult` call `Level.getEntities` over an AABB; arrows use them each tick (`stepMoveAndHit` -> `findHitEntities`). [26.2 jar](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- Custom payload limits (NeoForge): clientbound at most 1 MiB, serverbound under 32 KiB; handlers run on the main thread unless set to the network thread. [NeoForge payload docs](https://docs.neoforged.net/docs/networking/payload)

### Inferences (proposed model per weapon, not measured)
| Weapon | Model | Why |
|---|---|---|
| Rifle | server virtual bullet, very high velocity (or hitscan under ~40 blocks); client tracer from spawn packet | instant feel, no entity cost |
| Shotgun | hitscan with 8-12 rays in one server call; one packet with aim + random seed, client regenerates the pellets | one hit sum, one `hurt` per target |
| Minigun | virtual bullets or hitscan, batched per tick (see next section) | 50 entities/s per shooter is the thing to avoid |
| Dart/tranquilizer | virtual bullet with drop (visible travel is part of the feel); stick-in-dino as entity attachment data, not a lingering entity | low fire rate |
| Taser | short hitscan plus a client-only beam/arc | range is short |
| Net gun | real entity (tracked, interval about 2-5) | slow, visible, has physics and persistence |
| Rocket | real entity, TACZ-like tracking (range 5-8 chunks, interval 5, client integrates) | few alive at once, must be seen |
| Flare | real entity or block-less particle emitter with a timed server record | long life; rate-limit per player |

- One shared "virtual bullet" list per level (struct-like records, iterated in one server tick hook) avoids entity tracking, entity section bookkeeping and saving. The cost per bullet then is one block clip plus one entity AABB query.
- Virtual bullets must stop or expire when they reach a chunk that is not loaded/ticking; never let a bullet force-load chunks. Entity bullets would instead freeze in non-ticking chunks.
- At 20 TPS a 300 m/s bullet moves 15 blocks per tick, so collision must be segment sweep (as TACZ does), never point sampling. Sub-tick stepping is needed only for curved paths (split the segment into a few chords) and costs extra clips.
- For entity queries with many dinosaurs: query the segment AABB once per tick per bullet, or once per shooter per tick for a minigun's cone, and reuse the candidate list. A long diagonal AABB is large; split long hitscan rays into pieces of about 16 blocks.

### Gaps
- No published microbenchmark of `Level.clip` or `getEntities` cost per call was found. Needs a Spark test in Project Nublar.
- Vic's Point Blank source/netcode was not found or inspected. MrCrayfish's current rewrite (post 1.19.x) was not inspected.

## How should a 3000 RPM minigun be simulated at 20 TPS?

### Takeaway
3000 RPM is 50 rounds/s = 2.5 rounds per tick, so the server must run an accumulator that fires 2 or 3 rounds in a tick, and the network must carry trigger state or per-tick batches, not one packet and effect set per round.

### Cited Findings
- WeaponMechanics schedules full auto from a 20-slot table per second (rate 1-20), with a separate `perShot` count added each tick when the rate exceeds 20 shots/s. [FullAutoTask.java](https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/java/me/deecaad/weaponmechanics/weapon/shoot/FullAutoTask.java)
- TACZ sends one serverbound packet per shot containing only a relative timestamp and charge progress; the server takes aim from its own copy of the player's pitch/yaw. [ClientMessagePlayerShoot.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessagePlayerShoot.java)
- TACZ server validation: fire-interval cooldown computed from client timestamps (5 ms slack for burst), and a clock window of -300 ms to +300 ms + 2 ticks, else the shot is rejected and timestamps resynced. [LivingEntityShoot.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/shooter/LivingEntityShoot.java)
- Source-engine reference for interpolation: clients render others 100 ms in the past by default and lag compensation accounts for it. [Valve: Source Multiplayer Networking](https://developer.valvesoftware.com/wiki/Source_Multiplayer_Networking) (page returned 403 to fetch; content taken from search extracts)

### Inferences
- Protocol: client sends `startFire` (aim, seed, client tick), an aim update each tick while held, and `stopFire`. The server owns the accumulator (`acc += 2.5; while (acc >= 1) fire`), ammo and heat. Other clients receive one "burst" payload per tick per shooter (origin, aim, seed, round count) and derive tracers locally.
- Interpolate aim between the previous and current tick for the 2-3 rounds so sweeping fire has no visible gaps.
- Sum damage per target per tick and apply one `hurt` call. This solves invulnerability frames and divides armour calculation, knockback, hurt animation and sound packets by the round count. Note that armour maths is non-linear in damage per hit (see combat section), so compute reduction per bullet and apply the sum with a bypassing damage type if exact balance matters.
- Draw one tracer for every 2-4 rounds, one looped fire sound, muzzle flash as a flickering quad on the model (no particle per round), impact particles capped per tick.
- Load estimate: 16 players with miniguns = 800 rounds/s = 40 rays per tick. With one batched payload per shooter per tick and 10 viewers each, packet count is about 16 x 20 x 10 = 3200/s server-wide, against 8000/s if unbatched per round.

### Gaps
- No published data on how Minecraft handles this packet load. Vanilla bundle-packet flush behaviour was not established. Netty flush cost per packet is mentioned in [Canvas docs](https://docs.canvasmc.io/canvas/info/netty-opts/) (Folia/Paper fork, not measured for mods).

## What are the real limits (particles, sounds, entities, packets) and safe budgets?

### Takeaway
Hard caps: 16,384 particles per particle group, and at most 255 static + 8 streaming sound channels (typically 247 + 8). Both are far above what keeps 100 FPS, so the mod needs its own budgets.

### Cited Findings
**Particles (26.2 jar, `ParticleGroup` / `ParticleEngine`)** [jar source](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- `MAX_PARTICLES = 16384` per particle group. From 12,288 upward, new particles are accepted only with probability ((16384 - size)/4096)^2; at 16,384 they are refused (26.2 drops new ones, it does not evict old ones).
- `ParticleLimit` exists as a per-type live cap (vanilla uses it for spore blossom, 1000). A particle class can return its own limit via `getParticleLimit`.
- Older sources disagree for older versions (4000 vs 16384): see [MC-278675](https://bugs.mojang.com/browse/MC-278675), [Particle Enhancer](https://www.curseforge.com/minecraft/mc-mods/particle-enhancer).
- Particles render within 32 blocks of the player (campfire smoke and firework particles excepted); the Minimal setting hides some. [Minecraft Wiki: Particles](https://minecraft.wiki/w/Particles_(Java_Edition))

**Sound (26.2 jar, `com.mojang.blaze3d.audio.Library.init`)** [jar source](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- Channel total comes from the OpenAL device (fallback 30). Streaming pool = clamp(sqrt(total), 2, 8); static pool = clamp(total - streaming, 8, 255). When no channel is free, `SoundEngine` logs "Failed to create new sound handle" and the sound does not play.
- Bug reports show the 247 pool and "Maximum sound pool size 247 reached". [MC-1538](https://mojira.dev/MC-1538). Mods raise the cap, but hardware/driver may still limit it. [Audio Engine Tweaks](https://www.curseforge.com/minecraft/mc-mods/audio-engine-tweaks)
- TACZ sends a sound message per shot only to players within a set distance (excluding the shooter) and has separate third-person and silenced variants (`shoot_3p`, `silence_3p`). [SoundManager.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/sound/SoundManager.java)

**Dynamic light**
- Dynamic-light mods cost mainly through chunk section rebuilds; LambDynamicLights added source culling and rebuild reductions for this reason. [LambDynamicLights](https://github.com/lambdaurora/lambdynamiclights), [release notes](https://newreleases.io/project/github/LambdAurora/LambDynamicLights/release/v4.8.1%2B1.21.1)

**Reports of gun-mod lag (third-party, self-reported)**
- Addons exist specifically for TACZ big-fight FPS: distance-based tracer quality and shell/bullet-hole management ([TaCZ Performance & Polish](https://www.curseforge.com/minecraft/mc-mods/tacz-performance-polish)), hiding other players' guns and tracers ([listing](https://modrinth.com/mod/ItBozuE9)). Superb Warfare has third-party performance add-ons, mostly for vehicle rendering ([SBW Optimized](https://www.curseforge.com/minecraft/mc-mods/sbw-optimized)). So gun models, tracers and effects are a known client cost.

**Entity and item animation**
- GeckoLib 5 moved off the old dynamic per-bone renderers, and third-party mods exist to reduce GeckoLib animation cost for many entities. [GeoAccelerated](https://www.curseforge.com/minecraft/mc-mods/geoaccelerated), [GeckoLib changelog](https://modrinth.com/mod/geckolib/changelog?page=3)
- Riot found animating every 4th frame during server rewind saved 75% of animation cost (design analogy only). [Riot](https://technology.riotgames.com/node/112)

### Inferences (proposed budgets, to be validated; 100 FPS = 10 ms per frame shared with dinosaurs)
- All gun effects combined: target under 1 ms/frame on the client, under 2 ms/tick on the server in a heavy fight.
- Live gun particles: cap about 1,000 total via own `ParticleLimit` types; 4-8 per impact; none beyond 32 blocks; no muzzle-smoke particles for other players beyond about 24 blocks.
- Tracers: one batched custom-geometry pass, hard cap about 128-256 visible, drawn as camera-facing quads.
- Bullet holes: client-only ring buffer of about 64-128 quads with time-out; never entities or blocks.
- Sounds: cap about 16-24 concurrent gun voices; per shooter one loop for automatic fire plus start/tail one-shots; near/far variants; cull beyond audible range.
- Tracked projectile entities (rocket, net, flare): cap per player and per level (for example 4 per player, 64 per level).
- Dynamic light for muzzle flash: skip. Use a fullbright/emissive flash quad; reserve real light for flares (moving light block or optional dynamic-lights integration).
- First-person gun animation: only the local player's viewmodel needs full animation; third-person guns should use a static or LOD model at distance.
- Cache item render data; avoid per-frame component decoding or allocation in the item renderer.

### Gaps
- No trustworthy Spark profile or benchmark for TACZ/Superb Warfare bullet TPS cost was found.
- No measured cost per particle, per tracer quad or per GeckoLib item frame was found.
- Decal rendering cost: no source found.

## What breaks under Iris shaders or Sodium, and how do mods avoid it?

### Takeaway
The risk is custom core shaders/render types and the first-person hand pass; stick to vanilla render types and vanilla vertex paths, and test with a shader pack. On 26.2, Vulkan is a new second target where Iris does not run.

### Cited Findings
- Iris cannot support resource packs that use custom core shaders, and keeps an incompatible-mods list. [Iris 26.1 limitations](https://raw.githubusercontent.com/IrisShaders/Iris/26.1/docs/usage/limitations.md)
- Anecdotal modder reports: a block entity with a slightly modified copy of a vanilla translucent entity shader renders without Iris shaders and not with them. [Answer Overflow](https://answeroverflow.com/m/1312802866234134639)
- TACZ needs a dedicated Oculus/Iris shim: in the Iris first-person hand pass the buffer source is an "unflushable" wrapper whose `endBatch` does nothing, so TACZ mixes in to reach the real buffer and flush it (needed for its stencil-based scope/hand rendering). [OculusCompat.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/compat/oculus/OculusCompat.java)
- Superb Warfare keeps a reflection bridge that checks whether a shader pack is active and whether Iris is in its shadow pass, and submits world beams differently because Oculus wraps entity buffers even without a pack. [ShaderCompat.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/compat/shader/ShaderCompat.kt)
- Superb Warfare and TACZ draw bullet glow/tracers with the vanilla `energySwirl` render type. [ProjectileEntityRenderer.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/projectile/ProjectileEntityRenderer.kt), [EntityBulletRenderer.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/entity/EntityBulletRenderer.java)
- 26.x rendering is submit-based: entity renderers extract a render state, then submit features ([NeoForge entity renderer docs](https://docs.neoforged.net/docs/entities/renderer), [feature docs](https://docs.neoforged.net/docs/rendering/feature)). 26.2 NeoForge has `SubmitCustomGeometryEvent` for geometry outside entity/block/particle renderers ([javadoc mirror](https://aldak.netlify.app/javadoc/26.2.x/net/neoforged/neoforge/client/event/submitcustomgeometryevent)). Fabric documents custom `RenderPipeline` registration ([Fabric docs](https://docs.fabricmc.net/develop/rendering/world)).
- 26.2 ships a Vulkan backend (`com/mojang/blaze3d/vulkan` present in the [26.2 jar](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)). Third-party pages report Sodium 0.9.x supports it experimentally and Iris runs only on OpenGL. [Sodium on Modrinth](https://modrinth.com/mod/sodium), [Iris issue 3201](https://github.com/IrisShaders/Iris/issues/3201)

### Inferences
- Use vanilla entity/beam/particle render types for tracers and flashes; do not write custom shaders; no raw GL calls (breaks under Vulkan).
- Test matrix: vanilla, Sodium, Sodium+Iris with a pack (first-person, world tracers, scopes, shadow pass), 26.2 Vulkan.
- Avoid stencil-buffer scopes in the first version (they are what forces the TACZ shim). A full-screen scope overlay is the safe option.
- Skip tracers and decals during a shader shadow pass.
- Sodium mainly changes terrain and vertex upload paths; gun items drawn through the vanilla item model / special renderer system are the low-risk route.

### Gaps
- No official Sodium guidance for custom vertex writing was retrieved. Lithium interaction with bullet code: nothing found.

## What lag compensation is practical and cheat-resistant in Minecraft?

### Takeaway
Server-authoritative hits with a short, capped rewind of recorded hitboxes is practical; TACZ and Superb Warfare already do a simple version, but only for player targets. Project Nublar would need it (or a velocity-based offset) for dinosaurs too.

### Cited Findings
**AAA references**
- Basic method: the client sends its shot time and aim; the server rebuilds the world as the shooter saw it; the trade-off is being hit just after reaching cover. [Gambetta](https://www.gabrielgambetta.com/lag-compensation.html)
- Source: stores position history (`sv_maxunlag`, default 1 s, players only by default) and accounts for client interpolation (default 100 ms). [Valve wiki: Lag Compensation](https://developer.valvesoftware.com/wiki/Lag_compensation) (from search extracts; fetch returned 403)
- Valorant: server-authoritative, rewinds to the state the client was viewing, caps the rewind, 128 tick. [Riot: Peeking into VALORANT's netcode](https://www.riotgames.com/en/news/peeking-valorants-netcode)
- Overwatch "favor the shooter": a GDC talk reportedly sets a cap of about 250 ms; secondhand only. [forum quote](https://forums.ea.com/discussions/apex-legends-feedback-en/stop-rewarding-laggers-limit-client-side-hit-registration-to-200ms-in-the-past/8435746/replies/8435749)
- Battlefield 6: the server decides damage and may discard it; no published rewind window. [EA update](https://www.ea.com/fi/games/battlefield/battlefield-6/news/battlefield-6-community-update-ongoing-quality-of-life-improvements)

**Minecraft mods**
- TACZ: records each player's AABB and velocity per tick (default 1000 ms history); when a player shoots a player, it picks the box from `latency/50` ms ticks ago, stretches it by velocity and shifts it by tuned offsets. Non-player targets are not rewound, only shifted by -5 x velocity. [HitboxHelper.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java), [config](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/OtherConfig.java)
- Superb Warfare: the same design (adapted from TACZ), rewind clamped to 0-19 ticks, player-to-player only. [HitboxHelper.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/tools/HitboxHelper.kt)
- Superb Warfare's `ShootMessage` carries client-supplied spread, zoom, target UUID and target position (and direction in realistic mode). [ShootMessage.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/ShootMessage.kt)
- MrCrayfish has a `BoundingBoxManager` doing the same ping-indexed player box history. [BoundingBoxManager.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/BoundingBoxManager.java)

### Inferences
- Client predicts instantly: recoil, muzzle flash, sound, tracer, ammo counter. Server confirms hits (hit marker only on server confirmation) and re-syncs ammo.
- Never accept "I hit entity X" or a client-chosen spread from the client. Accept trigger events and, at most, aim angles checked against the server's rotation; derive spread from a server-owned seed.
- Keep a ring buffer of AABBs (about 10 ticks, cap rewind about 250-300 ms) only for entities that can be shot and are within weapon range of an armed player. Cost is a few doubles per entity per tick.
- Rewind amount should be roughly RTT plus client interpolation delay (about 3 ticks for Minecraft entities; this value is from general knowledge, not verified here).
- For multipart dinosaurs, store part boxes, not just the root box.
- Cheat limits: server aim validation cannot stop aimbots (they send legal angles); only rate, ammo, reach, line-of-sight and speed checks are enforceable.

### Gaps
- Vic's Point Blank: no information. CrackShot: closed source, not inspected. WeaponMechanics: no lag-compensation code found by keyword search in the core module (absence not proven).

## Vanilla combat interactions (invulnerability, armour, multipart, damage types)

### Takeaway
Fast weapons must deal with the 10-tick hurt window, either with a `bypasses_cooldown` damage type or by resetting `invulnerableTime`; armour penalises many small hits.

### Cited Findings
- 26.2 `LivingEntity.hurtServer`: if `invulnerableTime > 10` and the source is not `#bypasses_cooldown`, only damage above `lastHurt` applies; otherwise `invulnerableTime = 20`. [26.2 jar](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json), [Wiki: Damage](https://minecraft.wiki/w/Damage)
- `bypasses_cooldown` exists since 1.19.4; vanilla 26.2 ships no entries file for it in the jar, while the wiki lists `generic_kill` (conflict, minor). Other tags: `bypasses_armor`, `bypasses_shield`, `bypasses_enchantments`, `is_projectile` (Projectile Protection), `no_knockback`, `no_impact`. [Wiki: damage type tags](https://minecraft.wiki/w/Damage_type_tag_(Java_Edition))
- Damage types are data-driven JSON at `data/<ns>/damage_type/<name>.json` (`message_id`, `scaling`, `exhaustion`, ...). [NeoForge docs](https://docs.neoforged.net/docs/resources/server/damagetypes/)
- Mods reset the timer directly: TACZ sets `invulnerableTime = 0` and calls `hurt` twice (normal share and armour-piercing share). [EntityKineticBullet.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java). MrCrayfish and Superb Warfare also zero it. [ProjectileEntity.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/entity/ProjectileEntity.java), [ProjectileEntity.kt](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/entity/projectile/ProjectileEntity.kt)
- NeoForge offers `DamageContainer.setPostAttackInvulnerabilityTicks`. [NeoForge source](https://github.com/neoforged/NeoForge/blob/26.2.x/src/main/java/net/neoforged/neoforge/common/damagesource/DamageContainer.java)
- Armour (26.2 `CombatRules`): `effective = clamp(armour - damage / (2 + toughness/4), armour*0.2, 20)`; `taken = damage * (1 - effective/25)` (Breach-type effects scale effectiveness). Enchantment: `taken = damage * (1 - clamp(EPF,0,20)/25)`. Projectile Protection gives EPF 2 per level against `#is_projectile`. [26.2 jar](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- Shields are data-component driven (`BlocksAttacks`, with a block delay and a `bypassedBy` set). [26.2 jar](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- Ender Dragon (26.2): hits on any part but the head are reduced to `damage/4 + min(damage, 1)`; part hits route through the parent. [26.2 jar `EnderDragon.hurt`](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json). TACZ handles "maybe multipart" targets by hitting the part and resetting the core entity's timer. [source](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/EntityKineticBullet.java)

### Inferences
- Prefer own damage types tagged `is_projectile` + `bypasses_cooldown` + (for automatics) `no_knockback`, over mutating `invulnerableTime`, which also lets unrelated damage through.
- Dart and taser should be status effects/dino-sedation data with little or no `hurt` damage, so armour and i-frames do not affect them.
- Common-module code must work on Fabric, where the NeoForge `DamageContainer` hook does not exist; tags work on both.

### Gaps
- Shield behaviour against custom projectile damage types was not tested.

## Ammo data storage

### Takeaway
Keep magazine ammo in a small item data component that only the server writes.

### Cited Findings
- Data components need a persistent codec and/or stream codec, immutable values with equals/hashCode; `cacheEncoding` is only for rarely changing values. [NeoForge data components](https://docs.neoforged.net/docs/items/datacomponents/)

### Inferences
- One small record/int component (loaded rounds, ammo type); no `cacheEncoding`. Separate it from static gun config (registry/datapack data).
- A component change resyncs the stack and can retrigger the re-equip animation; suppress that for ammo-only changes. During automatic fire, consider writing once per tick, not once per round.
- Reload is a server timer that moves items only on completion, cancelled on slot switch, drop or death, to prevent duplication. Creative players: skip consumption server-side.
- Creative-mode clients can set arbitrary item components, so clamp loaded ammo to magazine size on every read.

### Gaps
- No published duplication-bug analysis for gun mods was retrieved.
