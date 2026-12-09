# FAUNA Engine 1.3 and Book of Dragons 1.4.2 — genetics, care, population and combat

Static study of the supplied 1.21.1 NeoForge sources. Read the citations against the supplied decompilation. A Java reference names the basename and physical line. Paths starting with `fauna/`, `attacks/` or `spawn/` in the data tables are relative to BoD's `data/bookofdragons/`. A dot after a JSON key descends into an object. The class index covers 409 in-scope Java files plus their named nested types. A tick is one simulation step, nominally 1/20 second. “Unused” refers to the readable source and supplied registrations. The packed `bookofdragons.core` and licence/key checking were skipped. No runtime measurements or playtest observations are claimed.

[System map](#1-system-map-and-entry-points) · [Mechanics](#2-mechanics) · [Species and tuning tables](#shipped-species-and-tuning-values) · [Pack authoring](#what-a-pack-author-can-change) · [Cost at herd scale](#3-cost-and-scaling) · [Faults](#4-faults-and-limits) · [Nublar comparison](#5-comparison-with-project-nublar)

## 1. System map and entry points

**Entity route.** The ten dragon registrations share the creature category and tracking range 16 chunks. The spike projectile has range 4 and a one-tick update interval. Paintballs have range 4 and a ten-tick interval. DragonBase installs BoD-specific handlers on the FAUNA chassis. Per tick the chassis updates host interactions, state and rider inputs, ticks the server components in registration order, fires the living event, calls the vanilla tick, then updates head and client eye state. After movement, clients tick their components and trails. The server advances stamina. The server AI hook runs the mind, forgets absent players every 20 ticks and publishes whether a command holds. Component save, load and metadata-change notifications fan out to all registered components. Sources: ModEntities.java:28, ModEntities.java:93, ModEntities.java:106, DragonBase.java:389, DragonBase.java:398, FaunaBase.java:647, FaunaBase.java:2770, FaunaBase.java:2800, FaunaBase.java:2823, FaunaBase.java:2879, FaunaTick.java:12, FaunaComponentRegistry.java:20, FaunaComponentRegistry.java:56, FaunaComponentRegistry.java:68.

**World route.** A level tick drives population sampling and the host-specific spawn pass. A spawn goes through species choice, placement and host finalization into genotype generation. Interactions begin on the entity, while data synchronization and resource reload are world/loader events, independent of an individual animal's tick. An attack controller advances only after its host invokes it. Sources: FaunaSpawner.java:42, FaunaSpawner.java:63, FaunaBase.java:2737, FaunaBase.java:2757, FeedingInteractionHandler.java:16, AttackController.java:18, NeoForgeCommonBridge.java:207, NeoForgeCommonBridge.java:270, FaunaWorldEvents.java:282.

**BoD activation.** The standard dragon profile attaches the melee handler from the species identity and a ranged controller; Speed Stinger overrides that registration. Inventory, legacy ritual state, meals, owner registry, shearing and paint are host components. The interaction chain tries host extensions, washing, shearing, conditional saddling, inherited handlers, feeding, species-specific interaction and then the current taming request. The per-tick host callback advances held grooming. The base registers needs, carry, genotype, stats, commands, combat and roost once, and movement functions according to the profile. The ten concrete profile entry points are DeadlynadderEntity.java:25, GronckleEntity.java:39, HideousZipplebackEntity.java:25, HobgobblerEntity.java:24, MonstrousnightmareEntity.java:40, NightfuryEntity.java:49, SkrillEntity.java:39, SpeedStingerEntity.java:35, TerribleTerrorEntity.java:24 and WhisperingDeathEntity.java:24. FaunaBase.java:544, FaunaBase.java:575, DragonBase.java:233, DragonBase.java:389, DragonBase.java:398, DragonBase.java:419, SpeedStingerEntity.java:40.

### Class index

Each entry gives the type, selected operations or role, and its definition. Indented package names are relative to the mod's Java package. Named nested types follow their enclosing file. Caller examples identify actual references in the supplied Java. Loader mixins are installed by configuration.


#### BoD / entity/component

- **EatWindow** — Operations `ticks`, `ticksOf`, `read`. Reference FeedingComponent.java:49. EatWindow.java:12.
- **FeedingComponent** — Operations `onAttach`, `serverTick`, `save`, `load`, `startEating`, `startEatingCarried`, `tickEating`. Reference DragonBase.java:392. FeedingComponent.java:20.

#### BoD / entity/component/interaction

- **FeedingInteractionHandler** — Operations `handle`, `beggingAt`, `claims`. Reference DragonBase.java:412. FeedingInteractionHandler.java:16.
- **SaddleInteractionHandler** — Operations `handle`, `claims`. Reference DragonBase.java:408. SaddleInteractionHandler.java:13.
- **ShearingInteractionHandler** — Operations `handle`, `claims`. Reference DragonBase.java:406. ShearingInteractionHandler.java:12.
- **SpeciesChannelInteractionHandler** — Operations `handle`, `award`, `repeatsFor`, `claims`. Reference DragonBase.java:413. SpeciesChannelInteractionHandler.java:17.
- **TamingInteractionHandler** — Operations `handle`, `gesture`, `tickHolds`, `accumulate`, `holdFor`, `fits`. Nested: Hold. Reference DragonBase.java:100. TamingInteractionHandler.java:29.
- **WashingInteractionHandler** — Operations `handle`, `claims`, `scrubbing`. Reference DragonBase.java:405. WashingInteractionHandler.java:16.

#### BoD / entity/component

- **InventoryComponent** — Operations `onAttach`, `createInventory`, `updateEquipment`, `getInventory`, `containerChanged`, `createMenuProvider`, `getDisplayName`. Reference DragonBase.java:390. InventoryComponent.java:23.
- **PaintComponent** — Operations `of`, `onAttach`, `keeps`, `paint`, `serverTick`, `wash`, `washing`. Reference PaintballEntity.java:45. PaintComponent.java:27.
- **RegistryComponent** — Operations `onAttach`, `serverTick`, `registerInRegistry`, `updateRegistryPosition`, `removeFromRegistry`, `syncTo`, `handedOver`. Reference DragonBase.java:393. RegistryComponent.java:16.
- **ShearingComponent** — Operations `onAttach`, `serverTick`, `save`, `load`, `shearForScales`, `getScaleItem`, `getShearingCooldownTicks`. Reference DragonBase.java:382. ShearingComponent.java:16.
- **TamingComponent** — Operations `onAttach`, `body`, `serverTick`, `save`, `load`, `failTamingRitual`. Reference DragonBase.java:391. TamingComponent.java:11.
- **Washable** — Operations `wash`. Reference PaintComponent.java:27. Washable.java:7.

#### FAUNA / attack

- **AttackManager** — Operations `getInstance`, `apply`, `getAttack`, `getAllAttacks`, `put`, `replaceDefinitions`, `syncToClient`. Reference LiberAnimalium.java:127. AttackManager.java:23.

#### FAUNA / attack/client

- **BlastKnock** — Operations `apply`. Reference BlastKnockMessage.java:37. BlastKnock.java:6.
- **BreathReplay** — Operations `apply`. Reference BreathEmitMessage.java:70. BreathReplay.java:11.
- **FireColorModel** — Operations `bandIndex`, `sample`. Reference BreathStepper.java:186. FireColorModel.java:6.

#### FAUNA / attack/client/particle

- **AttackParticle** — Operations `clearNear`, `remove`, `tick`, `checkImpact`, `write`, `getRenderType`, `createParticle`. Nested: Provider, RenderTypes, Sheet. Reference LiberAnimalium.java:158. AttackParticle.java:50.
- **AttackParticleOptions** — Operations `getAttackId`, `getEmitterIndex`, `getScale`, `getSeed`, `getType`, `write`, `read`. Reference AttackInvoker.java:116. AttackParticleOptions.java:12.
- **BreathPuffParticle** — Operations `tick`, `getRenderType`, `createParticle`. Nested: Provider. Reference LiberAnimalium.java:157. BreathPuffParticle.java:12.
- **FaunaParticles** — Operations `codec`, `streamCodec`, `register`. Reference LiberAnimalium.java:157. FaunaParticles.java:13.

#### FAUNA / attack/client

- **ParticleSim** — Operations `step`, `cool`, `shrinkSize`, `growScale`. Reference BreathStepper.java:107. ParticleSim.java:11.

#### FAUNA / attack/client/render

- **AttackRenderTypes** — Operations `additiveEmissive`, `makeAdditiveEmissive`, `create`. Reference BillboardStrategy.java:32. AttackRenderTypes.java:13.
- **BlendMode** — Type declared in FAUNA / attack/client/render. Reference ProjectileRenderer.java:118. BlendMode.java:3.

#### FAUNA / attack/client/render/builtin

- **BeamStrategy** — Operations `emit`. Reference ProjectileRenderer.java:184. BeamStrategy.java:8.
- **BillboardStrategy** — Operations `emit`. Reference ProjectileRenderer.java:223. BillboardStrategy.java:16.
- **CubeStrategy** — Operations `emit`, `renderFace`, `vertex`, `rgbToHsv`, `hsvToRgb`, `lerpHue`. Reference ProjectileRenderer.java:105. CubeStrategy.java:15.
- **ModelBodyRenderer** — Operations `of`, `modelKey`, `getTextureLocation`, `frameTextureOf`, `baseRenderType`, `renderTypeOf`, `applyRotations`. Reference ProjectileRenderer.java:58. ModelBodyRenderer.java:19.
- **PixelQuadStrategy** — Operations `emit`, `vertex`. Reference ProjectileRenderer.java:263. PixelQuadStrategy.java:16.

#### FAUNA / attack/client/render

- **ProjectileRenderer** — Operations `getTextureLocation`, `render`, `getBuffer`, `poseStack`, `multiBufferSource`, `renderCube`, `renderBeam`. Reference LiberAnimalium.java:166. ProjectileRenderer.java:38.
- **QuadSink** — Operations `getBuffer`, `poseStack`, `multiBufferSource`. Reference ProjectileRenderer.java:60. QuadSink.java:8.
- **RenderInput** — Type declared in FAUNA / attack/client/render. Reference ProjectileRenderer.java:122. RenderInput.java:8.
- **RenderStrategy** — Operations `emit`. Reference BeamStrategy.java:8. RenderStrategy.java:3.

#### FAUNA / attack/data

- **AttackDefinition** — Fields CODEC. Reference AttackManager.java:27. AttackDefinition.java:9.
- **CollisionConfig** — Fields CODEC. Reference AttackDefinition.java:11. CollisionConfig.java:6.

#### FAUNA / attack/data/color

- **PaletteLUT** — Fields CODEC. Nested: ColorBand. Reference FireColorModel.java:12. PaletteLUT.java:7.

#### FAUNA / attack/data/delivery

- **BurstDelivery** — Operations `type`. Reference AttackController.java:27. BurstDelivery.java:6.
- **ChargedDelivery** — Operations `type`. Reference AttackController.java:25. ChargedDelivery.java:6.
- **DeliveryConfig** — Operations `type`, `cooldownTicks`. Reference AttackDefinition.java:10. DeliveryConfig.java:6.
- **FuelConfig** — Fields DEFAULT, CODEC. Reference AttackController.java:191. FuelConfig.java:6.
- **InstantDelivery** — Operations `type`. Reference AttackController.java:23. InstantDelivery.java:6.
- **StreamDelivery** — Operations `type`. Reference AttackController.java:29. StreamDelivery.java:6.

#### FAUNA / attack/data

- **EmissionConfig** — Operations `axisOf`, `sample`, `sampleOffset`, `sampleVelocity`, `sampleSphere`, `sampleLine`, `basis`. Nested: OffsetSample. Reference EmitterConfig.java:19. EmissionConfig.java:9.
- **EmitterConfig** — Operations `kind`, `emission`, `sim`, `render`. Reference AttackDefinition.java:12. EmitterConfig.java:7.
- **EmitterSim** — Fields DEFAULT, CODEC. Reference ParticleSim.java:12. EmitterSim.java:8.

#### FAUNA / attack/data/impact

- **ExplosionImpact** — Operations `power`, `share`, `type`, `distance`. Nested: Airburst. Reference ImpactConfig.java:27. ExplosionImpact.java:8.
- **ExtinguishImpact** — Operations `type`. Reference ImpactConfig.java:28. ExtinguishImpact.java:6.
- **NoneImpact** — Operations `type`. Reference ImpactConfig.java:30. NoneImpact.java:6.
- **SlideImpact** — Operations `type`. Reference ImpactConfig.java:29. SlideImpact.java:7.

#### FAUNA / attack/data

- **ImpactConfig** — Operations `type`, `init`, `register`. Reference AttackDefinition.java:13. ImpactConfig.java:12.
- **LightConfig** — Operations `impactFlash`, `levelAt`. Reference AttackDefinition.java:15. LightConfig.java:6.
- **MuzzleConfig** — Operations `offsetX`, `offsetY`, `offsetZ`, `hasTextureGlow`, `glowAlphaAt`, `sizeAt`. Nested: Glow. Reference FaunaRenderer.java:1028. MuzzleConfig.java:10.
- **ProjectileEmitter** — Operations `kind`. Reference EmitterConfig.java:7. ProjectileEmitter.java:10.

#### FAUNA / attack/data/render

- **BeamRender** — Operations `type`. Reference ProjectileRenderer.java:78. BeamRender.java:7.
- **BillboardRender** — Operations `litAt`, `frame`, `frameFile`, `frameAt`, `type`. Reference BreathStepper.java:176. BillboardRender.java:8.
- **CubeRender** — Operations `type`. Reference ProjectileRenderer.java:76. CubeRender.java:7.
- **CurveSet** — Operations `isEmpty`, `sizeAt`, `alphaAt`, `decode`, `encode`, `at`, `peak`. Nested: Curve, Point. Reference BreathStepper.java:206. CurveSet.java:10.
- **ModelRender** — Operations `frameAt`, `frameTexture`, `type`. Reference ProjectileRenderer.java:57. ModelRender.java:8.
- **PixelQuadRender** — Operations `snapSize`, `type`. Reference ProjectileEmitter.java:11. PixelQuadRender.java:9.
- **RenderConfig** — Operations `type`. Reference EmitterConfig.java:23. RenderConfig.java:6.

#### FAUNA / attack/data

- **VisualEmitter** — Operations `kind`, `isProjectileAnchored`, `isSourceAnchored`, `isImpactAnchored`, `isFirePhase`, `isChargePhase`, `isReleasePhase`. Nested: ChargeScale. Reference EmitterConfig.java:7. VisualEmitter.java:7.

#### FAUNA / attack/entity

- **AttackProjectileEntity** — Operations `defineSynchedData`, `markLaunch`, `onSyncedDataUpdated`, `lerpTo`, `getSlideBouncesRemaining`, `setSlideBouncesRemaining`, `getSlideAlpha`. Reference FaunaWorldEvents.java:78. AttackProjectileEntity.java:50.

#### FAUNA / attack/impact/builtin

- **ExplosionEffect** — Operations `computePower`, `apply`, `detonate`. Reference ImpactEffect.java:20. ExplosionEffect.java:24.
- **ExtinguishEffect** — Operations `apply`. Reference ImpactEffect.java:21. ExtinguishEffect.java:16.
- **NoneEffect** — Operations `apply`. Reference ImpactEffect.java:23. NoneEffect.java:8.
- **SlideEffect** — Operations `reflect`, `apply`. Reference ImpactEffect.java:22. SlideEffect.java:16.

#### FAUNA / attack/impact

- **ImpactEffect** — Operations `apply`, `init`, `byType`, `register`. Reference AttackProjectileEntity.java:411. ImpactEffect.java:13.

#### FAUNA / attack/light

- **LightLedger** — Operations `request`, `drainSource`, `remove`, `expire`, `drainAll`, `drainChunk`, `size`. Nested: Entry, Removed, Verdict. Reference LightScribe.java:29. LightLedger.java:9.
- **LightScribe** — Operations `of`, `illuminate`, `release`, `tick`, `reclaim`, `revertChunk`, `revertAll`. Nested: Found, Provenance. Reference AttackProjectileEntity.java:292. LightScribe.java:25.
- **LightScribeData** — Operations `of`, `absorb`, `load`, `save`, `add`, `remove`, `contains`. Reference LightScribe.java:60. LightScribeData.java:14.
- **LightScribeEvents** — Operations `init`, `onLevelTick`, `onChunkLoad`, `onChunkUnload`, `onLevelUnload`, `onServerStopping`. Reference LiberAnimalium.java:85. LightScribeEvents.java:10.

#### FAUNA / attack/movement

- **BuoyancyMod** — Operations `type`, `apply`. Reference MovementModifier.java:44. BuoyancyMod.java:9.
- **DragMod** — Operations `type`, `apply`. Reference MovementModifier.java:42. DragMod.java:9.
- **GravityMod** — Operations `type`, `apply`. Reference MovementModifier.java:43. GravityMod.java:9.
- **MovementModifier** — Operations `type`, `apply`, `register`, `init`. Nested: Types. Reference ParticleSim.java:15. MovementModifier.java:12.
- **RingMod** — Operations `type`, `apply`. Reference MovementModifier.java:46. RingMod.java:9.
- **TurbulenceMod** — Operations `type`, `apply`. Reference MovementModifier.java:47. TurbulenceMod.java:10.
- **VortexMod** — Operations `type`, `apply`. Reference MovementModifier.java:45. VortexMod.java:9.
- **WindMod** — Operations `type`, `apply`, `carryOf`. Reference AttackProjectileEntity.java:240. WindMod.java:10.

#### FAUNA / attack/runtime

- **AttackContext** — Type declared in FAUNA / attack/runtime. Reference AttackController.java:18. AttackContext.java:11.
- **AttackController** — Operations `tick`, `tickInstant`, `tickCharged`, `tickBurst`, `tickStream`, `cancel`, `regenFuel`. Reference OmniAttackHandler.java:98. AttackController.java:11.
- **AttackInvoker** — Operations `spawn`, `spawnProjectileBurst`, `streamEmit`, `carried`, `spawnVisualParticles`, `scaledCount`, `scaledSize`. Reference AttackProjectileEntity.java:277. AttackInvoker.java:26.
- **AttackPhaseClock** — Operations `update`, `phase`, `progress`, `releasedThisTick`, `glow`. Nested: Clocks, Inputs, Phase. Reference BreathEmitMessage.java:13. AttackPhaseClock.java:5.
- **AttackState** — Operations `getCooldown`, `setCooldown`, `getChargeScale`, `setChargeScale`, `getPhase`, `setPhase`, `getTimer`. Reference AttackController.java:18. AttackState.java:3.
- **MuzzleAnchor** — Operations `isExact`, `matches`, `rotatedOffset`, `resolve`, `source`. Reference FaunaRenderer.java:1071. MuzzleAnchor.java:9.

#### FAUNA / attack/sim

- **BreathParticle** — Operations `setPos`, `setVel`, `random`, `lifeFraction`. Reference BreathSim.java:17. BreathParticle.java:6.
- **BreathRandom** — Operations `seedFor`, `state`, `next`, `fork`, `forkPositional`, `setSeed`, `nextInt`. Reference AttackInvoker.java:112. BreathRandom.java:7.
- **BreathSim** — Unused standalone simulation in the readable call graph. Operations `particles`, `bodies`, `tick`, `clear`, `reroll`, `advance`, `spawnSourceSwarm`. Nested: Body. BreathSim.java:16.
- **BreathStepper** — Operations `sample`, `begin`, `spawn`, `tick`, `advance`, `settle`, `quad`. Nested: BreathQuad, BreathSpan, Launch. Reference AttackInvoker.java:113. BreathStepper.java:17.

#### FAUNA / body/gameplay

- **SpeciesGameplayLoader** — Operations `apply`. Reference LiberAnimalium.java:132. SpeciesGameplayLoader.java:19.
- **SpeciesGameplayProfile** — Operations `isSpeciesFile`, `parseAll`, `parse`, `parseFoods`, `mealHealth`, `parseChannel`, `parseIds`. Nested: Immunity, Spikes, SpeciesChannel. Reference FaunaBase.java:2472. SpeciesGameplayProfile.java:26.
- **SpeciesGameplayRegistry** — Operations `installAll`, `file`, `weightOf`, `speciesClassOf`, `getProfile`, `getAll`, `size`. Reference FaunaBase.java:4222. SpeciesGameplayRegistry.java:9.
- **TamingPredicate** — Operations `test`, `itemTag`, `holds`, `parse`, `forKey`, `resolved`, `key`. Nested: Type. Reference FaunaBase.java:2211. TamingPredicate.java:16.
- **VariantGameplay** — Operations `of`, `invalidate`, `merge`, `overlay`. Reference FaunaBase.java:4222. VariantGameplay.java:15.

#### FAUNA / body/stats/derivation

- **DerivedStat** — Operations `jsonKey`, `byKey`. Reference FaunaStatSheet.java:100. DerivedStat.java:6.
- **StatCurve** — Operations `evaluate`, `parse`. Reference StatDerivationTable.java:14. StatCurve.java:11.
- **StatDerivationTable** — Operations `parse`, `evaluate`. Reference PhysicsSheet.java:38. StatDerivationTable.java:13.

#### FAUNA / body/stats

- **FaunaProfile** — Operations `immuneTo`, `hasMode`, `proficiency`, `builder`, `canFly`, `canBeRidden`, `canJump`. Nested: Builder. Reference FaunaBase.java:275. FaunaProfile.java:12.
- **FaunaStatResolver** — Operations `resolveAll`, `resolveScore`, `getLocusForAttribute`. Reference StatsComponent.java:63. FaunaStatResolver.java:10.
- **FaunaStatSheet** — Operations `effective`, `compute`, `knockbackResist`, `laden`, `applyToEntity`, `describe`. Reference FaunaBase.java:1599. FaunaStatSheet.java:14.
- **PrimaryAttribute** — Operations `getDisplayName`. Reference FaunaStatResolver.java:11. PrimaryAttribute.java:3.

#### FAUNA / chassis/ability

- **AbilityMoment** — Operations `idle`, `breathJustStopped`, `committed`, `committedFor`. Reference FaunaBase.java:1831. AbilityMoment.java:6.
- **AbstractFaunaAbility** — Operations `isActive`, `getRemainingCooldown`, `setRemainingCooldown`, `canActivate`, `worksWet`, `onActivate`, `onTick`. Reference GasIgniteAbility.java:24. AbstractFaunaAbility.java:8.
- **FaunaAbility** — Operations `getId`, `getCooldownTicks`, `getExhaustionCost`, `getActivationAnimation`, `getAnimationLengthTicks`, `bypassesAffectionRequirement`, `getCharges`. Reference FaunaBase.java:4427. FaunaAbility.java:7.

#### FAUNA / chassis/component

- **AttitudeComponent** — Operations `of`, `onAttach`. Reference FaunaBase.java:601. AttitudeComponent.java:7.
- **CarryComponent** — Operations `onAttach`, `isCarrying`, `take`, `stash`, `takeFrom`, `victim`, `swallowed`. Reference FaunaBase.java:545. CarryComponent.java:14.
- **CombatComponent** — Operations `onAttach`, `serverTick`, `clientTick`, `save`, `load`, `doHurtTarget`, `killedEntity`. Nested: Activation. Reference FaunaBase.java:549. CombatComponent.java:26.

#### FAUNA / chassis/component/command

- **Modifier** — Operations `fromOrdinal`. Reference FaunaBase.java:2551. Modifier.java:3.
- **Stance** — Operations `defaultModifier`, `secondaryModifier`, `accepts`, `next`, `fromOrdinal`. Reference FaunaBase.java:372. Stance.java:3.

#### FAUNA / chassis/component

- **CommandComponent** — Operations `onAttach`, `serverTick`, `save`, `load`, `freeForTicks`, `home`, `unpoisonStay`. Reference FaunaBase.java:548. CommandComponent.java:23.
- **DiveBreakComponent** — Operations `tuning`, `onAttach`, `serverTick`, `save`, `load`, `calculateGroundDistance`, `getDiveBreakSpeedMultiplier`. Reference FaunaBase.java:568. DiveBreakComponent.java:11.
- **FaunaComponentRegistry** — Operations `register`, `indexHierarchy`, `getAll`, `tickServer`, `tickClient`, `saveAll`, `loadAll`. Reference FaunaBase.java:273. FaunaComponentRegistry.java:11.
- **FaunaFlightRotationComponent** — Operations `onAttach`, `initializeOrientation`, `normalizeOrientation`, `changeFlightLook`, `flushPendingInput`, `dropPendingInput`, `turnToCommandedHeading`. Reference FaunaBase.java:566. FaunaFlightRotationComponent.java:32.
- **FaunaMultipartComponent** — Operations `parts`, `partsUnion`, `markUnionDirty`, `onAttach`, `build`, `plan`, `cullBox`. Reference FaunaBase.java:609. FaunaMultipartComponent.java:36.
- **FinComponent** — Operations `onAttach`, `split`, `hold`, `serverTick`, `clientTick`, `apply`. Reference FaunaBase.java:563. FinComponent.java:8.
- **GenotypeComponent** — Operations `onAttach`, `serverTick`, `save`, `load`, `getGenotype`, `hasGenotype`, `getPaletteDraws`. Reference FaunaBase.java:546. GenotypeComponent.java:14.
- **GripComponent** — Operations `onAttach`, `spec`, `state`, `stateOf`, `held`, `holding`, `moveThrough`. Nested: DeckReach, Release, Rest. Reference FaunaBase.java:603. GripComponent.java:54.
- **IFaunaComponent** — Operations `onAttach`, `serverTick`, `clientTick`, `save`, `load`, `onSyncedDataUpdated`. Reference DiveModule.java:6. IFaunaComponent.java:7.
- **IncapacitationComponent** — Operations `onAttach`, `serverTick`, `clientTick`, `enterIncapacitation`, `exitIncapacitation`, `tickInjuryStageTimer`, `advanceStage`. Reference FaunaBase.java:605. IncapacitationComponent.java:22.

#### FAUNA / chassis/component/interaction

- **HeldUse** — Operations `onCreatures`, `overrides`. Reference FaunaBase.java:3263. HeldUse.java:12.
- **HoldMark** — Operations `of`. Reference FaunaBase.java:2225. HoldMark.java:3.
- **IFaunaInteractionHandler** — Operations `handle`, `claims`. Reference FaunaBase.java:283. IFaunaInteractionHandler.java:9.
- **LootInteractionHandler** — Operations `handle`. Reference FaunaBase.java:511. LootInteractionHandler.java:9.
- **PerchInteractionHandler** — Operations `handle`. Reference FaunaBase.java:513. PerchInteractionHandler.java:8.
- **PettingComponent** — Operations `onAttach`, `hold`, `handOut`, `markFor`, `serverTick`, `feel`, `mark`. Nested: Hold. Reference FaunaBase.java:552. PettingComponent.java:30.
- **PetTuning** — Fields HOLD_TICKS, STROKE_TICKS, HAND_TICKS, REACH, HAND_RANGE, MARK_TICKS, LOOK_MARGIN, LOCK_EASE_PER_SECOND. PetTuning.java:3.
- **RidingInteractionHandler** — Operations `handle`. Reference FaunaBase.java:517. RidingInteractionHandler.java:13.

#### FAUNA / chassis/component

- **LeadComponent** — Operations `onAttach`, `serverTick`. Reference FaunaBase.java:551. LeadComponent.java:7.
- **LegTurnComponent** — Operations `writtenOn`, `onAttach`, `resolve`, `clientTick`, `turn`, `legs`, `bend`. Reference FaunaBase.java:575. LegTurnComponent.java:12.
- **LimbReachComponent** — Operations `of`, `gait`, `footWatch`, `armTrace`, `onAttach`, `lastSkeleton`, `applyGrip`. Reference FaunaBase.java:602. LimbReachComponent.java:34.
- **LockComponent** — Operations `onAttach`, `targetOf`, `focusOf`, `viewOf`, `aimOf`, `view`, `fresh`. Reference FaunaBase.java:557. LockComponent.java:18.

#### FAUNA / chassis/component/melee

- **CombatReach** — Operations `contactSqr`, `closestPoint`, `unblocked`, `nearestHead`, `aimOrigin`, `biteOrigin`. Reference FaunaBase.java:1482. CombatReach.java:16.

#### FAUNA / chassis/component/melee/data

- **MeleeAttackDefinition** — Operations `levelAfter`. Nested: Charges, OnHit. Reference LibraryDataSets.java:148. MeleeAttackDefinition.java:8.

#### FAUNA / chassis/component/melee

- **IMeleeAttackHandler** — Operations `meleeReach`, `attack`, `shove`, `ready`, `committedVictim`. Reference FaunaBase.java:2418. IMeleeAttackHandler.java:7.
- **OmniMeleeAttackHandler** — Operations `fromGameplay`, `followGameplay`, `retune`, `slotIndex`, `reserve`, `attackWith`, `definitionOf`. Reference FaunaBase.java:2706. OmniMeleeAttackHandler.java:30.

#### FAUNA / chassis/component/qte

- **FaunaQteComponent** — Operations `onAttach`, `isActive`, `begin`, `serverTick`, `end`, `sync`. Reference FaunaBase.java:606. FaunaQteComponent.java:11.
- **QteHandler** — Operations `accept`. Reference FaunaQteComponent.java:16. QteHandler.java:6.
- **QteInputSource** — Operations `read`. Reference FaunaQteComponent.java:40. QteInputSource.java:8.

#### FAUNA / chassis/component/ranged/data

- **FaunaAttackManager** — Operations `getInstance`, `apply`, `acceptSynced`, `getMeleeAttack`. Reference LiberAnimalium.java:126. FaunaAttackManager.java:23.

#### FAUNA / chassis/component/ranged

- **IPrimaryAttackHandler** — Operations `isAttacking`, `handlePlayerAttack`, `canAttack`. Reference ControlMessagePrimaryAttack.java:34. IPrimaryAttackHandler.java:5.
- **IRangedAttackHandler** — Type declared in FAUNA / chassis/component/ranged. Reference OmniAttackHandler.java:44. IRangedAttackHandler.java:3.
- **OmniAttackHandler** — Operations `setAttackId`, `getAttackId`, `definition`, `hasAttack`, `isStream`, `onAttach`, `serverTick`. Nested: OmniAttackState. Reference FaunaBase.java:1724. OmniAttackHandler.java:44.

#### FAUNA / chassis/component

- **RiderInputComponent** — Operations `onAttach`, `captureInput`, `takeDodgeAsk`, `getForward`, `isCruiseRequested`, `setCruiseRequested`, `getStrafe`. Reference FaunaBase.java:555. RiderInputComponent.java:8.
- **RollComponent** — Operations `onAttach`, `tickRollAccumulation`, `getAccumulatedRoll`, `tickDodge`, `serverDodge`, `refused`, `watchDodge`. Reference FaunaBase.java:559. RollComponent.java:15.
- **RoostTenancyComponent** — Operations `onAttach`, `serverTick`, `keep`, `search`, `explain`, `searchNow`, `save`. Reference FaunaBase.java:550. RoostTenancyComponent.java:12.

#### FAUNA / chassis/component/simulation

- **FaunaNeedsSystem** — Operations `onAttach`, `serverTick`, `processMovementExhaustion`, `onJump`, `onAttack`, `onBreathAttack`, `onProjectileAttack`. Reference FaunaBase.java:544. FaunaNeedsSystem.java:20.
- **FaunaStaminaSystem** — Operations `tick`, `drainContinuous`, `tryConsume`, `hasStamina`, `getStaminaPercentage`, `getCurrentStamina`, `isStaminaDepleted`. Reference FaunaBase.java:444. FaunaStaminaSystem.java:11.
- **Vitals** — Operations `healingFactor`, `nutritionSpentHealing`, `healthFromNutrition`. Reference FaunaNeedsSystem.java:96. Vitals.java:5.

#### FAUNA / chassis/component

- **StatsComponent** — Operations `onAttach`, `serverTick`, `save`, `load`, `getStatSheet`, `recalculateStats`, `applyStats`. Reference FaunaBase.java:547. StatsComponent.java:16.
- **ThrottleComponent** — Operations `noteFlightGranted`, `catchFall`, `onAttach`, `tickThrottleMode`, `tickThrottleModeAI`, `runThrottleDynamics`, `throttleStep`. Nested: RampState, ThrottleInputs, ThrottleResult. Reference FaunaBase.java:556. ThrottleComponent.java:15.

#### FAUNA / chassis

- **EyeState** — Operations `tick`, `mood`. Reference FaunaBase.java:495. EyeState.java:6.
- **FaunaAnimator** — Operations `playerOf`, `bindingKey`, `generation`, `applyQueries`, `preAnimationSetup`, `voice`, `registerLayers`. Reference FaunaBase.java:277. FaunaAnimator.java:21.
- **FaunaBase** — Operations `strikeRange`, `strike`, `armament`, `holdTrigger`, `dropTrigger`, `canAimAt`, `electAbility`. Reference StuckArrows.java:85. FaunaBase.java:262.
- **FaunaBodyControl** — Operations `clientTick`, `isMoving`. Reference FaunaBase.java:3693. FaunaBodyControl.java:8.
- **FaunaDispatcher** — Operations `cancelSlot`, `hasAnimation`, `clipKeys`, `ready`, `tickBlink`. Reference FaunaBase.java:276. FaunaDispatcher.java:11.
- **FaunaHeadTrackingSystem** — Operations `gazes`, `setNeckSegmentCount`, `effectiveNeckSegments`, `getMaxHeadYaw`, `track`, `ease`, `aims`. Nested: LookPriority. Reference FaunaBase.java:445. FaunaHeadTrackingSystem.java:18.
- **FaunaLookControl** — Operations `resetXRotOnTick`. Reference FaunaBase.java:541. FaunaLookControl.java:6.
- **FaunaTick** — Operations `fire`. Reference FaunaBase.java:2829. FaunaTick.java:6.
- **FlightWatch** — Operations `watch`, `watching`, `serverTick`, `f`, `clientFrame`, `renderBranch`. Reference FaunaBase.java:3002. FlightWatch.java:12.
- **HeadGazes** — Operations `heads`, `angles`, `tick`, `point`, `yaw`, `pitch`, `valid`. Nested: Gaze, Want. Reference FaunaHeadTrackingSystem.java:57. HeadGazes.java:15.
- **HeadLookSolver** — Operations `solve`. Reference FaunaHeadTrackingSystem.java:443. HeadLookSolver.java:6.
- **Notices** — Operations `sink`, `tell`. Nested: Sink. Reference FaunaBase.java:2950. Notices.java:6.
- **PerchMemory** — Operations `init`, `tick`, `forget`, `restore`. Reference LiberAnimalium.java:88. PerchMemory.java:11.
- **ShoulderFooting** — Operations `of`, `shoulderY`, `reaches`, `groundOld`, `onGround`, `held`, `oracle`. Nested: Oracle. Reference FaunaBase.java:2108. ShoulderFooting.java:17.
- **SpinWatch** — Operations `serverTick`, `say`, `f`. Nested: State. Reference FlightWatch.java:36. SpinWatch.java:15.
- **Vehicles** — Operations `mayBoard`, `leaveAtWill`. Reference FaunaBase.java:1322. Vehicles.java:7.

#### FAUNA / compat

- **ClientFrame** — Operations `partialTick`, `frameTime`, `frameDeltaTicks`, `inverseViewRotation`, `billboard`, `billboardRoll`. Reference PlayerArmPoseMixin.java:20. ClientFrame.java:8.
- **Effects** — Operations `has`, `is`, `remove`, `instance`, `levelOf`. Reference IncapacitationComponent.java:126. Effects.java:11.
- **Entities** — Operations `ignite`, `finalizeSpawn`, `damageHeld`, `spawnsOnGround`, `spawnPositionOk`, `spawnsInWater`, `stepHeight`. Reference FaunaBase.java:4454. Entities.java:19.
- **Food** — Operations `of`, `nutrition`, `saturation`. Reference FaunaNeedsSystem.java:164. Food.java:8.
- **Formats** — Operations `element`, `byteSize`, `isPadding`, `builder`, `add`, `pad`, `build`. Nested: Builder. Reference Meshes.java:79. Formats.java:9.
- **GameEvents** — Operations `create`, `send`. Reference FaunaGameEvents.java:16. GameEvents.java:8.
- **LegacyStacks** — Operations `keepEntityTag`, `keepsEntityTag`. Reference LegacyEntityTagMixin.java:18. LegacyStacks.java:7.
- **Melee** — Operations `damage`, `knockback`, `postAttack`. Reference CombatComponent.java:79. Melee.java:8.
- **Meshes** — Operations `immediate`, `draw`, `upload`, `open`, `isOpen`, `abandon`, `close`. Nested: Batch, Vertices. Reference LegReachDebugRenderer.java:74. Meshes.java:15.
- **Modifiers** — Operations `scaleFlyingSpeed`. Reference FinComponent.java:47. Modifiers.java:6.
- **Packs** — Operations `fixed`, `create`, `discover`. Reference GeneticsCoreProvider.java:37. Packs.java:17.
- **Pathfinding** — Operations `pathfindable`. Reference TerrainUtils.java:111. Pathfinding.java:9.
- **Saved** — Operations `getOrCreate`. Reference Dwelling.java:21. Saved.java:10.
- **SavedBook** — Operations `write`, `save`. Reference Dwelling.java:14. SavedBook.java:7.
- **Servers** — Operations `averageTickMillis`, `hasAdvancement`. Reference SpawnCondition.java:122. Servers.java:8.
- **Skins** — Operations `texture`. Reference TouchHandRenderer.java:120. Skins.java:7.
- **StackData** — Operations `read`, `has`, `edit`, `editIfPresent`, `write`, `hasName`, `setName`. Reference ClientEvents.java:75. StackData.java:11.
- **StackIO** — Operations `save`, `load`. Reference CarryComponent.java:117. StackIO.java:8.
- **SyncedDataSink** — Operations `define`. Reference FaunaBase.java:2661. SyncedDataSink.java:5.

#### FAUNA / compat/v21

- **ClientFrameImpl** — Operations `partialTick`, `frameTime`, `frameDeltaTicks`, `inverseViewRotation`, `billboard`, `billboardRoll`. Reference ClientFrame.java:13. ClientFrameImpl.java:8.
- **EffectsImpl** — Operations `has`, `is`, `remove`, `instance`, `levelOf`. Reference Effects.java:16. EffectsImpl.java:11.
- **EntitiesImpl** — Operations `ignite`, `finalizeSpawn`, `damageHeld`, `spawnsOnGround`, `spawnPositionOk`, `spawnsInWater`, `stepHeight`. Reference Entities.java:24. EntitiesImpl.java:20.
- **FoodImpl** — Operations `of`, `nutrition`, `saturation`. Reference Food.java:14. FoodImpl.java:8.
- **FormatsImpl** — Operations `element`, `byteSize`, `isPadding`, `add`, `pad`, `build`. Nested: Builder. Reference Formats.java:10. FormatsImpl.java:8.
- **GameEventsImpl** — Operations `create`, `send`. Reference GameEvents.java:13. GameEventsImpl.java:7.
- **MeleeImpl** — Operations `damage`, `knockback`, `postAttack`. Reference Melee.java:13. MeleeImpl.java:9.
- **MeshesImpl** — Operations `immediate`, `draw`, `upload`, `open`, `isOpen`, `abandon`, `close`. Nested: Batch. Reference Meshes.java:20. MeshesImpl.java:19.
- **ModifiersImpl** — Operations `scaleFlyingSpeed`. Reference Modifiers.java:11. ModifiersImpl.java:10.
- **PacksImpl** — Operations `fixed`, `create`, `discover`. Reference Packs.java:22. PacksImpl.java:22.
- **PathfindingImpl** — Operations `pathfindable`. Reference Pathfinding.java:14. PathfindingImpl.java:8.
- **SavedImpl** — Operations `getOrCreate`. Reference Saved.java:15. SavedImpl.java:10.
- **ServersImpl** — Operations `averageTickMillis`, `hasAdvancement`. Reference Servers.java:13. ServersImpl.java:8.
- **SkinsImpl** — Operations `texture`. Reference Skins.java:12. SkinsImpl.java:6.
- **StackDataImpl** — Operations `read`, `has`, `edit`, `editIfPresent`, `write`, `hasName`, `setName`. Reference StackData.java:17. StackDataImpl.java:16.
- **StackIOImpl** — Operations `save`, `load`, `upgrade`. Reference StackIO.java:13. StackIOImpl.java:12.
- **VertsImpl** — Operations `posColor`, `posTexColor`, `posColorNormal`, `particle`, `entity`, `channel`. Reference Verts.java:14. VertsImpl.java:10.

#### FAUNA / compat

- **Verts** — Operations `posColor`, `posTexColor`, `posColorNormal`, `particle`, `entity`. Reference FaunaRiderMixin.java:117. Verts.java:9.

#### FAUNA / genetics

- **Allele** — Operations `of`, `getId`, `getDominance`. Reference GeneticsCrossover.java:41. Allele.java:5.

#### FAUNA / genetics/client

- **CacheEviction** — Operations `evictOldestFree`. Reference GeneticsTextureCache.java:40. CacheEviction.java:9.
- **GeneticsTextureCache** — Operations `removeEldestEntry`, `getOrCompose`, `getOrComposeNametagSkin`, `store`, `addRef`, `releaseRef`, `isStillValid`. Nested: CachedTexture. Reference FaunaResourceReloadListener.java:16. GeneticsTextureCache.java:23.
- **GeneticsTextureCompositor** — Operations `compose`, `composeSimpleOverlay`, `countTrue`, `consumeAndResolve`, `loadPaletteFromBlend`, `blendPalettes`, `clearToTransparent`. Reference GeneticsTextureCache.java:27. GeneticsTextureCompositor.java:21.
- **PaletteLayerResolver** — Operations `getGrayscaleTexture`, `getPaletteBlend`, `getNativeTexture`, `shouldRenderLayer`. Nested: PaletteBlendResult. Reference GeneticsTextureCompositor.java:23. PaletteLayerResolver.java:16.
- **PaletteRecolorer** — Operations `clearCache`, `load1x6Palette`, `recolorMultiChannel`, `grayToIndex6`. Reference FaunaResourceReloadListener.java:14. PaletteRecolorer.java:15.

#### FAUNA / genetics/config

- **SpeciesGeneticsConfig** — Operations `getAttributeRange`, `getSpeciesId`, `getArtVersion`, `getModifierConfig`, `getAlleleMutationChance`, `getPaletteMutationChance`, `getDeviationTierWeights`. Nested: AttributeRange, Builder, OptionalLayer, PoolConfig. Reference FaunaBase.java:2738. SpeciesGeneticsConfig.java:19.
- **SpeciesGeneticsConfigRegistry** — Operations `register`, `getConfig`, `has`, `clear`, `size`. Reference FaunaBase.java:2738. SpeciesGeneticsConfigRegistry.java:6.
- **SpeciesGeneticsJsonLoader** — Operations `apply`, `parseSpeciesConfigInto`, `registerLinkRules`, `parsePaletteTaxonomy`, `parsePool`, `parseModifierWeights`, `linkRuleId`. Nested: RawLayers. Reference LiberAnimalium.java:125. SpeciesGeneticsJsonLoader.java:40.

#### FAUNA / genetics/core

- **GeneticsCoreProvider** — Operations `packId`, `pack`, `title`, `serves`, `opener`, `getRootResource`, `getResource`. Reference ModEvents.java:93. GeneticsCoreProvider.java:24.
- **GeneticsSequenceBuffer** — Operations `install`, `namespaces`, `paths`, `has`, `read`. Reference SpeciesAssets.java:160. GeneticsSequenceBuffer.java:13.
- **SequenceStore** — Operations `read`, `paths`, `has`, `open`, `inflate`. Nested: Entry. Reference GeneticsSequenceBuffer.java:14. SequenceStore.java:21.

#### FAUNA / genetics

- **GeneticsCrossover** — Unused by the readable dragon lifecycle. Operations `cross`, `generateOffspringDraws`, `pickParentPalette`, `drawWithInheritance`, `drawWithMutation`, `drawByDistance`, `getRandomAlleleForPair`. Nested: CrossoverResult. GeneticsCrossover.java:13.
- **GeneticsLayer** — Operations `getTexturePrefix`, `getColorLocus`, `getStructureLocus`, `hasStructureVariants`, `usesNativeTexture`, `getLayersInRenderOrder`. Reference GeneticsTextureCompositor.java:40. GeneticsLayer.java:5.
- **GeneticsNBT** — Operations `save`, `load`, `unpack`, `getSpeciesId`, `layout`, `bytes`, `unpackAll`. Reference GenotypeComponent.java:32. GeneticsNBT.java:10.
- **GeneticsPreset** — Operations `isNone`, `dominanceOf`, `stat`, `parse`, `locus`, `narrow`, `lock`. Reference FaunaBase.java:448. GeneticsPreset.java:16.
- **GeneticsSpawner** — Operations `generateWildGenotype`, `relay`, `spawnColorExpression`, `spawnStructureExpression`, `addLocked`, `rollModifiers`, `dormantSlot`. Nested: SpawnResult. Reference FaunaBase.java:2739. GeneticsSpawner.java:14.
- **Genotype** — Operations `getAlleleCount`, `getAllele`, `getAllele1`, `getAllele2`, `getAllele1Safe`, `getAllele2Safe`, `getPairCount`. Nested: Builder. Reference FaunaBase.java:4254. Genotype.java:8.
- **GenotypeRelayout** — Operations `pairsPerExpression`, `pairsOf`, `relay`, `roll`. Nested: Roller. Reference GeneticsSpawner.java:78. GenotypeRelayout.java:3.
- **LinkRule** — Operations `rollMode`, `totalTierWeight`, `rollTier`. Nested: Mode. Reference GeneticsSpawner.java:313. LinkRule.java:11.
- **LinkRuleRegistry** — Operations `register`, `clear`, `size`. Reference GeneticsSpawner.java:313. LinkRuleRegistry.java:7.
- **Locus** — Operations `getDisplayName`, `getCategory`, `getDefaultAlleles`. Nested: LocusCategory. Reference GeneticsCrossover.java:31. Locus.java:3.
- **ModifierConfig** — Operations `fromMap`, `defaultConfig`, `rollAllele`, `tierFor`, `resolveDominant`, `resolveTier`, `tierDominanceRank`. Reference GeneticsCrossover.java:108. ModifierConfig.java:6.
- **PaletteCoord** — Operations `hueDistance`, `tierDistance`, `fineDistance`. Reference PaletteTaxonomyRegistry.java:11. PaletteCoord.java:6.
- **PaletteDraws** — Operations `isDrawable`, `setDraw`, `setColorDraw`, `getColorDraw`, `getC1`, `getC2`, `setStructureDraw`. Reference FaunaBase.java:4030. PaletteDraws.java:15.
- **PalettePoolRegistry** — Operations `register`, `registerHash`, `registerBiomeOverride`, `getByHash`, `resolve`, `hasPools`, `getPoolMap`. Nested: BiomeOverride. Reference FaunaBase.java:4031. PalettePoolRegistry.java:15.
- **PaletteTaxonomyRegistry** — Operations `register`, `nearestByFineDistance`, `findCandidatesByTier`, `clear`, `size`. Reference GeneticsCrossover.java:184. PaletteTaxonomyRegistry.java:10.
- **PhenotypeResolver** — Operations `resolve`, `resolveColorBlend`, `getTierRank`. Nested: ColorBlendResult. Reference PaletteLayerResolver.java:19. PhenotypeResolver.java:3.

#### FAUNA / interop

- **Decks** — Operations `of`, `place`, `world`, `now`, `holds`, `keep`, `subLevelPlace`. Nested: Standing. Reference WorldSense.java:228. Decks.java:10.
- **ForeignArms** — Operations `present`, `look`, `animates`, `knows`, `want`, `frame`, `clip`. Reference RideClientEvents.java:572. ForeignArms.java:13.
- **ForeignCameras** — Operations `noteMount`, `look`, `riding`, `shoulderSet`, `perspectiveSet`, `shoulderOn`, `perspectiveOn`. Reference RideClientEvents.java:425. ForeignCameras.java:11.
- **ForeignModels** — Operations `look`. Reference RideClientEvents.java:435. ForeignModels.java:8.
- **ForeignWakes** — Operations `own`, `look`. Reference LibraryClientEvents.java:48. ForeignWakes.java:9.
- **SubLevelGrip** — Operations `present`, `look`, `near`, `removed`, `blocks`, `distance`, `nearestBlock`. Nested: Joint. Reference GripComponent.java:102. SubLevelGrip.java:21.
- **SubLevels** — Operations `present`, `look`, `toWorld`, `under`, `resume`, `plot`, `world`. Reference FaunaBase.java:1104. SubLevels.java:24.
- **Winds** — Operations `present`, `at`, `rawAt`, `lookClient`, `lookServer`, `off`, `air`. Reference AxialGame.java:196. Winds.java:13.

#### FAUNA / mixin

- **BufferBuilderAccessor** — BufferBuilder — Access individual vertex elements and buffer-building state. BufferBuilderAccessor.java:10.
- **CapeLayerRiderMixin** — CapeLayer — Align cape to the mounted back pose and suppress its crouch offset. CapeLayerRiderMixin.java:17.
- **ChestBlockMixin** — ChestBlock — Let a resting animal obstruct opening a chest. ChestBlockMixin.java:15.
- **ClientBlockChangeMixin** — LevelChunk — Report local block replacements to the client-side change tracker. ClientBlockChangeMixin.java:13.
- **ClientLevelHeldMixin** — ClientLevel — Reposition a gripped entity after its own client tick. ClientLevelHeldMixin.java:12.
- **CrafterLockedRecipeMixin** — CrafterBlock — Filter progression-locked recipes from the automatic crafter. CrafterLockedRecipeMixin.java:16.
- **CraftingLockedRecipeMixin** — CraftingMenu — Gate progression-locked crafting results for the player. CraftingLockedRecipeMixin.java:14.
- **ElytraLayerRiderMixin** — ElytraLayer — Attach elytra rendering to the mounted back pose. ElytraLayerRiderMixin.java:17.
- **ElytraModelRiderMixin** — ElytraModel — Suppress the vanilla crouched wing fold under the rider pose. ElytraModelRiderMixin.java:11.
- **FaunaRiderMixin** — PlayerRenderer — Transform or cull the rider using the rendered mount transform and freshness. FaunaRiderMixin.java:26.
- **HeldEntityMixin** — Entity — Record grip owner and pin, and suppress independent movement. HeldEntityMixin.java:16.
- **HeldRenderMixin** — EntityRenderDispatcher — Draw the captive at its grip transform. HeldRenderMixin.java:22.
- **ItemStackDataAccessor** — net.minecraft.util.datafix.fixes.ItemStackComponentizationFix$ItemStackData — Expose item, tag and components for migration. ItemStackDataAccessor.java:8.
- **LegacyEntityTagMixin** — ItemStackComponentizationFix — Carry forward old entity-tag item data during component conversion. LegacyEntityTagMixin.java:14.
- **LegacyForcedChunksMixin** — ForcedChunksSavedData — Migrate legacy forced-chunk entries. LegacyForcedChunksMixin.java:12.
- **LegacyForgeDataMixin** — Entity — Hand off old Forge entity save data after load. LegacyForgeDataMixin.java:12.
- **LevelPartsMixin** — Level — Use the per-level spatial part index for typed and untyped entity searches. LevelPartsMixin.java:19.
- **LivingEntityHeldMixin** — LivingEntity — Suppress pushes by and against a captive. LivingEntityHeldMixin.java:13.
- **MountMessageMixin** — ClientPacketListener — Customize the mount/dismount instruction. MountMessageMixin.java:16.
- **OutlineGeneratorAccessor** — net.minecraft.client.renderer.OutlineBufferSource$EntityOutlineGenerator — Expose the wrapped outline vertex consumer. OutlineGeneratorAccessor.java:8.
- **PlayerArmPoseMixin** — PlayerRenderer — Show the touching player's arm gesture. PlayerArmPoseMixin.java:17.
- **PlayerDismountMixin** — Player — Keep sneak from dismounting an animal with dedicated controls. PlayerDismountMixin.java:11.
- **PlayerHeldMixin** — Player — Adjust collision for a held player at tick end. PlayerHeldMixin.java:11.
- **PlayerModelRiderPoseMixin** — PlayerModel — Reset and apply the rider model pose around vanilla setup. PlayerModelRiderPoseMixin.java:18.
- **RiderHandGuardMixin** — PlayerRenderer — Bracket first-person hand rendering to isolate the rider pose. RiderHandGuardMixin.java:15.
- **RiderWallMixin** — Entity — Suppress the in-wall test for the protected rider. RiderWallMixin.java:11.
- **SableHeldCollisionMixin** — dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision — Exclude held entities from optional Sable sublevel collision. SableHeldCollisionMixin.java:13.
- **ServerGamePacketHeldMixin** — ServerGamePacketListenerImpl — Reset the floating-player check while held. ServerGamePacketHeldMixin.java:13.
- **ServerLevelHeldMixin** — ServerLevel — Snap held entities to their position after server movement. ServerLevelHeldMixin.java:12.
- **ShaderInstanceAccessor** — ShaderInstance — Update the cached last shader program ID. ShaderInstanceAccessor.java:8.
- **VertexBufferAccessor** — VertexBuffer — Expose vertex-buffer ID and change the index count. VertexBufferAccessor.java:8.
- **VertexPairAccessor** — com.mojang.blaze3d.vertex.VertexMultiConsumer$Double — Expose both consumers of a two-way vertex stream. VertexPairAccessor.java:8.

#### FAUNA / network

- **BlastKnockMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:104. BlastKnockMessage.java:9.
- **BreathEmitMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:102. BreathEmitMessage.java:10.
- **ClearAttackParticlesMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:93. ClearAttackParticlesMessage.java:9.
- **ControlMessageBoost** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:22. ControlMessageBoost.java:8.
- **ControlMessageBrake** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:23. ControlMessageBrake.java:8.
- **ControlMessageDismount** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:85. ControlMessageDismount.java:8.
- **ControlMessageDodge** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:98. ControlMessageDodge.java:8.
- **ControlMessageFins** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:25. ControlMessageFins.java:8.
- **ControlMessageGrab** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:87. ControlMessageGrab.java:8.
- **ControlMessageLock** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:24. ControlMessageLock.java:8.
- **ControlMessagePrimaryAttack** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:29. ControlMessagePrimaryAttack.java:11.
- **ControlMessageRoll** — Operations `isRolling`, `getRoll`, `encode`, `decode`, `handle`. Reference FaunaNetwork.java:60. ControlMessageRoll.java:8.
- **ControlMessageSecondaryAbility** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:36. ControlMessageSecondaryAbility.java:7.
- **ControlMessageSprint** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:41. ControlMessageSprint.java:10.
- **ControlMessageStruggle** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:89. ControlMessageStruggle.java:11.
- **ControlMessageTameKey** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:79. ControlMessageTameKey.java:8.
- **ControlMessageThrottleSync** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:48. ControlMessageThrottleSync.java:7.
- **ControlMessageView** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:26. ControlMessageView.java:8.
- **ControlMessageWallHit** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:82. ControlMessageWallHit.java:10.
- **CycleStanceMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:65. CycleStanceMessage.java:10.
- **DataSync** — Operations `register`, `send`, `install`. Nested: DataSet. Reference FaunaWorldEvents.java:290. DataSync.java:12.
- **DodgeRefusedMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:100. DodgeRefusedMessage.java:8.
- **FaunaDebugToggleMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:67. FaunaDebugToggleMessage.java:9.
- **FaunaExpressionEventMessage** — Operations `entityId`, `key`, `encode`, `decode`, `handle`. Reference ExpressionEventClient.java:23. FaunaExpressionEventMessage.java:8.
- **FaunaNetwork** — Operations `register`, `extend`, `sendToServer`, `sendToAllClients`, `sendToClientsTracking`, `sendToClientsTrackingAndSelf`, `sendToClientsNear`. Reference LiberAnimalium.java:110. FaunaNetwork.java:13.
- **FlightTellsSyncMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:44. FlightTellsSyncMessage.java:10.
- **GripDeckPayload** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:103. GripDeckPayload.java:10.
- **GripStancePayload** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:101. GripStancePayload.java:10.
- **HoldMarkMessage** — Operations `bodyId`, `mark`, `encode`, `decode`, `handle`. Reference FaunaNetwork.java:64. HoldMarkMessage.java:9.
- **HoldMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:63. HoldMessage.java:10.
- **LibraryDataSets** — Operations `register`, `geneticsRaw`, `installGenetics`, `installPhysics`, `installGameplay`, `installSounds`, `installMelee`. Reference FaunaWorldEvents.java:70. LibraryDataSets.java:38.
- **PartSyncPayload** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:42. PartSyncPayload.java:9.
- **RidePlaceMessage** — Operations `encode`, `decode`, `handle`. Reference FaunaNetwork.java:99. RidePlaceMessage.java:9.
- **RiderPackets** — Operations `driven`, `ridden`. Reference ControlMessageBoost.java:25. RiderPackets.java:7.
- **SetCommandMessage** — Operations `encode`, `decode`, `handle`, `resolveBody`. Reference FaunaNetwork.java:62. SetCommandMessage.java:12.
- **SyncDataPacket** — Operations `encode`, `decode`, `handle`, `size`. Reference DataSync.java:32. SyncDataPacket.java:10.
- **SyncOmniAttackDefinitionsPacket** — Operations `encode`, `decode`, `handle`. Reference AttackManager.java:77. SyncOmniAttackDefinitionsPacket.java:15.
- **SyncQtePacket** — Operations `encode`, `decode`, `handle`, `handleClient`. Reference FaunaNetwork.java:69. SyncQtePacket.java:10.
- **TouchGestureMessage** — Operations `playerId`, `gesture`, `show`, `encode`, `decode`, `handle`. Reference FaunaNetwork.java:77. TouchGestureMessage.java:10.

#### FAUNA / platform/client

- **ArmPoses** — Operations `custom`, `apply`. Nested: Transform. Reference ClientServices.java:32. ArmPoses.java:9.
- **ClientServices** — Operations `key`, `armPose`, `register`, `registerSpriteSet`, `registerReloadListener`, `registerEntityRenderer`, `getResourceProvider`. Nested: ItemColorSink, ItemHandSink, ItemPropertySink, KeySink, MenuScreenSink, ParticleSink, ReloadListenerSink, RendererSink, ShaderSink. Reference LiberAnimalium.java:150. ClientServices.java:29.
- **HandPose** — Operations `getArmPose`, `applyHandTransform`. Reference ClientServices.java:41. HandPose.java:12.
- **KeyContext** — Operations `custom`, `isActive`. Nested: Custom, Standard. Reference ClientServices.java:30. KeyContext.java:6.

#### FAUNA / platform/event

- **CameraAngles** — Operations `getCamera`, `getPartialTick`, `getYaw`, `setYaw`, `getPitch`, `setPitch`, `getRoll`. Reference ClientEvents.java:17. CameraAngles.java:5.
- **ClientEvents** — Operations `draw`, `cancel`, `onKey`, `onButton`, `render`, `onUseKey`. Nested: HudDraw, HudLayerPre, KeyInput, MouseButton, RenderHand, UseKey, UseKeyResult. Reference LiberAnimalium.java:145. ClientEvents.java:9.
- **CommonEvents** — Operations `onEarned`, `onTamed`, `onBroken`, `onBlock`, `onChunk`, `register`, `onDetonate`. Nested: AdvancementEarned, AnimalTamed, BlockBroken, BlockChange, ChunkChange, CommandRegistration, Detonation, EntityJoin, EntityLeave, LegacyData, LivingDamaged, LivingDied, Mount, ReloadListenerSink, UseBlock. Reference LiberAnimalium.java:74. CommonEvents.java:27.
- **Event** — Operations `register`, `listeners`, `all`. Nested: Priority. Reference FaunaTick.java:7. Event.java:7.
- **FieldOfView** — Operations `getCamera`, `getPartialTick`, `getFOV`, `setFOV`. Reference ClientEvents.java:18. FieldOfView.java:5.
- **HandRender** — Operations `getHand`, `getPoseStack`, `getMultiBufferSource`, `getPackedLight`, `getPartialTick`. Reference ClientEvents.java:60. HandRender.java:7.
- **HudLayer** — Type declared in FAUNA / platform/event. Reference ClientEvents.java:45. HudLayer.java:3.
- **RenderStage** — Type declared in FAUNA / platform/event. Reference FrameStages.java:66. RenderStage.java:3.
- **StageContext** — Operations `getStage`, `getPoseStack`, `getProjectionMatrix`, `getPartialTick`, `getCamera`, `getFrustum`. Reference FrameStages.java:49. StageContext.java:8.

#### FAUNA / platform

- **LoaderServices** — Operations `platform`, `network`, `registries`, `items`, `menus`, `chunkTickets`, `client`. Reference Services.java:14. LoaderServices.java:12.
- **Logs** — Operations `present`, `dev`. Reference LiberAnimalium.java:68. Logs.java:8.

#### FAUNA / platform/neoforge

- **LiberAnimaliumNeoForge** — Operations `commonSetup`, `register`. Nested: Client. LiberAnimaliumNeoForge.java:18.
- **NeoForgeArmPoses** — Operations `oneHanded`, `argument`, `twoHanded`, `bind`, `constantName`, `transformer`, `applyTransform`. Nested: Slot. Reference NeoForgeClientServices.java:58. NeoForgeArmPoses.java:12.
- **NeoForgeChunkTickets** — Operations `of`, `register`, `force`. Reference NeoForgeModBridge.java:74. NeoForgeChunkTickets.java:12.
- **NeoForgeClientBridge** — Operations `onClientTick`, `onFrameStartHighest`, `frame`, `onFrameStart`, `onFrameStartLowest`, `onFrameEndHighest`, `onFrameEnd`. Reference LiberAnimaliumNeoForge.java:46. NeoForgeClientBridge.java:35.
- **NeoForgeClientModBridge** — Operations `onRegisterClientReloadListeners`, `onRegisterParticleProviders`, `onRegisterRenderers`, `onRegisterKeyMappings`, `onRegisterShaders`, `getResourceProvider`, `registerShader`. Reference LiberAnimaliumNeoForge.java:47. NeoForgeClientModBridge.java:23.
- **NeoForgeClientServices** — Operations `key`, `conflictContext`, `customContext`, `isActive`, `conflicts`, `armPose`, `itemHand`. Reference NeoForgeClientModBridge.java:102. NeoForgeClientServices.java:24.
- **NeoForgeCommonBridge** — Operations `onServerTick`, `onLevelTick`, `onServerStopping`, `onEntityJoin`, `onEntityLeave`, `onMount`, `onLivingIncomingDamage`. Reference LiberAnimaliumNeoForge.java:33. NeoForgeCommonBridge.java:50.
- **NeoForgeItems** — Operations `spawnEgg`. Reference NeoForgeServices.java:19. NeoForgeItems.java:11.
- **NeoForgeMenus** — Operations `type`, `open`. Reference NeoForgeServices.java:20. NeoForgeMenus.java:12.
- **NeoForgeModBridge** — Operations `onEntityAttributes`, `onSpawnPlacements`, `registerOnGround`, `onAddPackFinders`, `getPackType`, `addRepositorySource`, `onRegisterPayloads`. Reference LiberAnimaliumNeoForge.java:34. NeoForgeModBridge.java:21.
- **NeoForgeNetwork** — Operations `channel`, `register`, `toServer`, `toClient`, `add`, `payload`, `sendToServer`. Nested: NeoForgeChannel, NeoForgeContext, Payload. Reference NeoForgeModBridge.java:69. NeoForgeNetwork.java:31.
- **NeoForgePlatform** — Operations `isClient`, `isProduction`, `configDir`, `gameDir`. Reference NeoForgeServices.java:16. NeoForgePlatform.java:9.
- **NeoForgeRegistration** — Operations `create`, `modBus`, `id`, `holder`, `register`. Nested: NeoForgeEntry, NeoForgeRegistrar. Reference NeoForgeServices.java:18. NeoForgeRegistration.java:17.
- **NeoForgeServices** — Operations `platform`, `network`, `registries`, `items`, `menus`, `chunkTickets`, `despawnEventAnswered`. Nested: Client. Reference Services.java:14. NeoForgeServices.java:15.

#### FAUNA / platform/net

- **Channel** — Operations `toServer`, `toClient`, `sendToServer`, `sendToPlayer`, `sendToAll`, `sendToTracking`, `sendToTrackingAndSelf`. Reference FaunaNetwork.java:15. Channel.java:10.
- **NetworkFactory** — Operations `channel`. Reference LoaderServices.java:15. NetworkFactory.java:5.
- **PacketContext** — Operations `enqueueWork`, `sender`. Reference BlastKnockMessage.java:34. PacketContext.java:6.

#### FAUNA / platform/part

- **PartBody** — Operations `isPart`, `parentOf`, `isMultipart`, `partsOf`. Reference PartIndex.java:55. PartBody.java:7.
- **Parts** — Operations `isPart`, `parentOf`, `isMultipart`, `partsOf`. Reference AttackProjectileEntity.java:457. Parts.java:6.

#### FAUNA / platform

- **Platform** — Operations `isClient`, `isProduction`, `configDir`, `gameDir`. Reference LoaderServices.java:13. Platform.java:5.

#### FAUNA / platform/registry

- **ItemFactory** — Operations `spawnEgg`. Reference LoaderServices.java:19. ItemFactory.java:9.
- **MenuFactory** — Operations `type`, `open`, `create`. Nested: Constructor. Reference LoaderServices.java:21. MenuFactory.java:11.
- **RegEntry** — Operations `id`, `holder`. Reference Effects.java:15. RegEntry.java:7.
- **Registrar** — Operations `register`. Reference FaunaParticles.java:14. Registrar.java:5.
- **RegistryFactory** — Operations `create`. Reference LoaderServices.java:17. RegistryFactory.java:6.
- **Regs** — Operations `itemKey`, `item`, `entityTypeKey`, `entityType`, `hasEntityType`, `entityTypeKeys`, `entityTypeHolder`. Reference SpeciesAssets.java:65. Regs.java:15.

#### FAUNA / platform

- **Services** — Operations `platform`, `network`, `registries`, `items`, `menus`, `chunkTickets`, `client`. Reference LiberAnimalium.java:84. Services.java:13.

#### FAUNA / platform/world

- **ChunkTickets** — Operations `force`. Reference LoaderServices.java:23. ChunkTickets.java:6.
- **GameRegistrar** — Operations `put`, `getPackType`, `addRepositorySource`, `registerOnGround`, `add`. Nested: AttributeSink, PackSourceSink, SpawnPlacementSink, TradeSink. Reference CommonEvents.java:52. GameRegistrar.java:14.

#### FAUNA / qte/client

- **ClientQteState** — Operations `clear`, `tameCircleActiveFor`. Reference SyncQtePacket.java:65. ClientQteState.java:9.
- **QteAtlas** — Type declared in FAUNA / qte/client. Nested: Region. Reference QteOverlay.java:117. QteAtlas.java:3.
- **QteOverlay** — Operations `skin`, `render`, `tameCircle`, `arrowSequence`, `tcBlit`, `tcMeter`. Reference RideClientEvents.java:411. QteOverlay.java:14.
- **QteSkin** — Operations `render`. Reference QteOverlay.java:15. QteSkin.java:7.
- **TameCircleAtlas** — Fields SHEET, SHEET_W, SHEET_H, ARENA, ICON, BAR_FRAME, FILL_SOUL, FILL_TAME. Reference QteOverlay.java:79. TameCircleAtlas.java:5.

#### FAUNA / qte/games

- **ArrowSequenceQte** — Operations `type`, `start`, `tick`, `score`, `renderState`, `arrow`, `press`. Reference GripComponent.java:81. ArrowSequenceQte.java:10.
- **TameCircleQte** — Operations `type`, `start`, `tick`, `beginSkew`, `recover`, `keyOf`, `tapDir`. Nested: Params. Reference FaunaBase.java:4666. TameCircleQte.java:11.

#### FAUNA / qte

- **QteInput** — Operations `direction`. Nested: Dir. Reference ControlMessageStruggle.java:12. QteInput.java:3.
- **QteMinigame** — Operations `type`, `start`, `tick`, `score`, `renderState`. Reference FaunaBase.java:4665. QteMinigame.java:5.
- **QteOutcome** — Type declared in FAUNA / qte. Reference FaunaBase.java:4678. QteOutcome.java:3.
- **QteRenderState** — Type declared in FAUNA / qte. Reference SyncQtePacket.java:16. QteRenderState.java:3.
- **QteTuning** — Operations `rodeo`. Reference FaunaBase.java:4666. QteTuning.java:5.
- **QteType** — Type declared in FAUNA / qte. Reference SyncQtePacket.java:67. QteType.java:3.

#### FAUNA / roost

- **RoostBlock** — Operations `roostType`, `maxBlocks`, `onPlace`, `onRemove`, `getRenderShape`, `getTicker`, `setPlacedBy`. Reference RoostControllerBlock.java:20. RoostBlock.java:22.
- **RoostBlockEntity** — Operations `addModule`, `module`, `isController`, `root`, `blocks`, `blockCount`, `becomeMemberOf`. Reference FaunaBase.java:989. RoostBlockEntity.java:35.
- **RoostClaimRule** — Operations `refusal`. Nested: Facts. Reference RoostBlockEntity.java:213. RoostClaimRule.java:5.
- **RoostLedger** — Operations `occupants`, `holds`, `count`, `add`, `remove`, `seen`, `stampUnseen`. Reference RoostBlockEntity.java:36. RoostLedger.java:14.
- **RoostModule** — Operations `id`, `save`, `load`, `accepts`, `describes`, `slots`, `onClaim`. Reference RoostBlockEntity.java:37. RoostModule.java:13.
- **RoostNetwork** — Operations `at`, `placed`, `repoint`, `removing`, `fresh`, `pieces`. Reference RoostBlock.java:36. RoostNetwork.java:21.
- **Roosts** — Operations `announce`, `isRoost`, `nearest`. Reference SpawnCondition.java:328. Roosts.java:14.
- **RoostTuning** — Fields HEARTBEAT_TICKS, SEARCH_TICKS, CLAIM_REACH, CANDIDATES, STALE_TICKS, CONQUEST_WINDOW_TICKS, EXTRA_SLOTS, MAX_BLOCKS. RoostTuning.java:3.

#### FAUNA / sound/client

- **ChannelVoice** — Operations `tick`, `play`, `remove`, `playing`, `of`, `basePitch`, `fadeTo`. Nested: Held, Take. Reference SoundClientHelper.java:24. ChannelVoice.java:15.
- **SoundClientHelper** — Operations `playOneShotSound`, `playFollowing`, `diveVoice`, `playDiveStartSound`, `stopDiveStartSound`, `startDiveLoopSound`, `tick`. Nested: FollowingVoice. Reference FaunaBase.java:2010. SoundClientHelper.java:21.
- **TakeLengths** — Operations `seconds`, `read`, `length`, `int32`. Reference ChannelVoice.java:32. TakeLengths.java:14.

#### FAUNA / sound

- **FaunaSoundHelper** — Operations `table`, `voice`, `ambientVoice`, `isCall`, `play`, `playAtRange`, `playLocal`. Reference FaunaAnimator.java:80. FaunaSoundHelper.java:12.
- **FaunaSoundLoader** — Operations `apply`. Reference LiberAnimalium.java:134. FaunaSoundLoader.java:18.
- **FaunaSoundRegistry** — Operations `clear`, `register`, `of`, `species`. Reference LibraryDataSets.java:136. FaunaSoundRegistry.java:8.
- **FaunaSoundTable** — Operations `parse`, `voice`, `names`. Reference LibraryDataSets.java:141. FaunaSoundTable.java:11.
- **SoundConfig** — Operations `parse`, `sound`, `pitchFor`. Reference FaunaSoundHelper.java:24. SoundConfig.java:9.
- **SoundEventKey** — Operations `voiceName`. Reference FaunaBase.java:4133. SoundEventKey.java:5.
- **SoundRange** — Fields DEFAULT, CALL_RANGE, ROAR_RANGE. SoundRange.java:3.
- **VoiceGate** — Operations `admit`. Reference FaunaBase.java:443. VoiceGate.java:6.

#### FAUNA / spawn

- **AbundanceField** — Operations `of`, `tide`, `roll`, `lattice`, `kindTide`, `noise`, `ticks`. Reference FaunaSpawner.java:119. AbundanceField.java:3.
- **Census** — Operations `add`, `of`, `note`, `tame`, `lasting`, `entryOf`, `roostless`. Nested: Counts, Entry. Reference FaunaBase.java:3639. Census.java:22.
- **DespawnRule** — Operations `mayDespawn`, `refusal`, `unwatched`, `timeUp`, `survives`, `likelyGone`, `lasting`. Nested: Facts. Reference FaunaBase.java:3614. DespawnRule.java:5.
- **Dwelling** — Operations `of`, `stay`, `lived`, `flush`, `regions`, `at`, `region`. Reference FaunaSpawner.java:431. Dwelling.java:14.
- **FaunaSpawner** — Operations `onLevelTick`, `dwell`, `pass`, `tryChunk`, `beacons`, `regionalCap`, `roostlessCapNow`. Nested: Candidate. Reference LiberAnimalium.java:81. FaunaSpawner.java:36.
- **Placement** — Operations `parse`, `valueOf`, `point`, `groundTop`, `ring`, `fits`, `airWindow`. Nested: Column. Reference HeldRenderMixin.java:42. Placement.java:22.
- **Population** — Operations `of`, `seen`, `forget`, `absent`, `size`, `load`, `write`. Nested: Row. Reference Census.java:41. Population.java:20.
- **SpawnCondition** — Operations `name`, `test`, `parse`, `register`, `object`, `refs`, `reach`. Nested: AboveGround, Advancement, BelowSurface, BiomeIs, BlockBelow, CaveSize, CreaturesNearby, DifficultyAtLeast, DimensionIs, Fluid, FromWorldSpawn, KinNearby, Light, Moon, NearRoost, NearbyBlock, PlayerDistance, Poi, Range, Readers, Ref, Sky, Slope, StructureAt, Temperature, Time, Weather, WorldAge, Y. Reference FaunaSpawner.java:350. SpawnCondition.java:45.
- **SpawnContext** — Operations `nearestDistance`, `surface`. Reference FaunaSpawner.java:257. SpawnContext.java:12.
- **SpawnLog** — Operations `of`, `clearAll`, `tried`, `refused`, `outcomes`, `tries`, `passFraction`. Reference LiberAnimalium.java:79. SpawnLog.java:12.
- **SpawnRule** — Operations `typeId`, `worldCapNow`, `chance`, `held`, `resolve`, `parseFile`, `readPlaces`. Nested: Beacon, Overrides, Special, WorldCap. Reference Census.java:133. SpawnRule.java:20.
- **SpawnRules** — Operations `of`, `hosts`, `byId`, `ids`, `installAll`, `rawJson`, `apply`. Reference LiberAnimalium.java:136. SpawnRules.java:22.
- **SpawnSettings** — Operations `of`, `installAll`, `roostlessCap`, `speciesRoostlessCap`, `scaled`, `speciesDensityCap`, `speciesRoostlessShare`. Nested: Abundance, Despawn, Guard. Reference FaunaBase.java:3648. SpawnSettings.java:12.
- **SpawnSettingsLoader** — Operations `prepare`, `apply`. Reference LiberAnimalium.java:135. SpawnSettingsLoader.java:18.
- **SpawnSpecies** — Operations `idOf`, `profileOf`, `livesInGroups`, `flies`. Reference FaunaSpawner.java:270. SpawnSpecies.java:15.
- **SpawnTuning** — Fields PERIOD_TICKS, ROOSTLESS_CAP, ROOSTLESS_RADIUS, PER_EXTRA_PLAYER, DENSITY_CAP, DENSITY_RADIUS, SPECIES_SHARE, ABUNDANCE_REGION. SpawnTuning.java:3.

#### FAUNA / util

- **NavStats** — Operations `submitted`, `solved`, `searched`, `stale`, `skipped`, `followed`, `blockedTested`. Nested: ModeStat, OutcomeStat, Search. Reference LiberAnimalium.java:117. NavStats.java:14.
- **PerfClock** — Operations `frame`, `frameId`, `framesPerTick`, `server`, `client`, `resetClient`, `rollServer`. Nested: Section. Reference LiberAnimalium.java:116. PerfClock.java:7.
- **Quantum** — Operations `step`. Reference FaunaBase.java:2859. Quantum.java:3.
- **SaveKeys** — Operations `of`. Reference FaunaBase.java:3959. SaveKeys.java:5.
- **SpecReader** — Operations `num`, `numF`, `flag`, `string`, `object`, `strings`. Reference BodyPlan.java:132. SpecReader.java:9.
- **TerrainUtils** — Operations `snapToGround`, `isSolid`, `snapAndClear`, `clearFootprint`, `searchClear`, `footprintClear`, `columnStandable`. Reference WhistleStable.java:191. TerrainUtils.java:13.

### Data file index

- `attacks/flaming_drool.json` — Delivery, emission and impact. Keys delivery, collision, muzzle, light, emitters, impact. attacks/flaming_drool.json:delivery.
- `attacks/fury_bolt.json` — Delivery, emission and impact. Keys delivery, collision, muzzle, light, emitters, impact. attacks/fury_bolt.json:delivery.
- `attacks/gas_breath.json` — Delivery, emission and impact. Keys delivery, collision, emitters, impact. attacks/gas_breath.json:delivery.
- `attacks/gas_ignition.json` — Delivery, emission and impact. Keys delivery, collision, light, emitters, impact. attacks/gas_ignition.json:delivery.
- `attacks/lightning_beam.json` — Delivery, emission and impact. Keys delivery, collision, light, emitters, impact. attacks/lightning_beam.json:delivery.
- `attacks/magmaball.json` — Delivery, emission and impact. Keys delivery, collision, light, emitters, impact. attacks/magmaball.json:delivery.
- `attacks/precise_beam.json` — Delivery, emission and impact. Keys delivery, collision, muzzle, light, emitters, impact. attacks/precise_beam.json:delivery.
- `attacks/standard_flame.json` — Delivery, emission and impact. Keys delivery, collision, light, emitters, impact, muzzle. attacks/standard_flame.json:delivery.
- `attacks/terror_flame.json` — Delivery, emission and impact. Keys delivery, reach, collision, muzzle, light, emitters, impact. attacks/terror_flame.json:delivery.
- `attacks/wd_rings.json` — Delivery, emission and impact. Keys delivery, collision, emitters, impact. attacks/wd_rings.json:delivery.
- `attacks/whispering_fire.json` — Delivery, emission and impact. Keys delivery, collision, muzzle, light, emitters, impact. attacks/whispering_fire.json:delivery.
- `fauna/genetics/_template.json` — Example only, skipped during species registration. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/_template.json:attributes.
- `fauna/genetics/deadly_nadder.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/deadly_nadder.json:attributes.
- `fauna/genetics/gronckle.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/gronckle.json:attributes.
- `fauna/genetics/hideous_zippleback.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/hideous_zippleback.json:attributes.
- `fauna/genetics/hobgobbler.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/hobgobbler.json:attributes.
- `fauna/genetics/monstrous_nightmare.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/monstrous_nightmare.json:attributes.
- `fauna/genetics/nightfury.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/nightfury.json:attributes.
- `fauna/genetics/skrill.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/skrill.json:attributes.
- `fauna/genetics/speed_stinger.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/speed_stinger.json:attributes.
- `fauna/genetics/terrible_terror.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/terrible_terror.json:attributes.
- `fauna/genetics/whispering_death.json` — Wild allele ranges and appearance pools. Keys attributes, art_version, disabled_layers, mutation, color_loci, structure_loci, linkage, palette_taxonomy. fauna/genetics/whispering_death.json:attributes.
- `fauna/grip.json` — Host tuning. Keys default_density, masses, ungrabbable. fauna/grip.json:default_density.
- `fauna/melee/deadlynadder_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/deadlynadder_bite.json:type.
- `fauna/melee/gronckle_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/gronckle_bite.json:type.
- `fauna/melee/hideouszippleback_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/hideouszippleback_bite.json:type.
- `fauna/melee/hobgobbler_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/hobgobbler_bite.json:type.
- `fauna/melee/monstrousnightmare_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/monstrousnightmare_bite.json:type.
- `fauna/melee/nightfury_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/nightfury_bite.json:type.
- `fauna/melee/skrill_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/skrill_bite.json:type.
- `fauna/melee/speed_stinger_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/speed_stinger_bite.json:type.
- `fauna/melee/speed_stinger_sting.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage, knockback, reach, hitbox_angle_degrees, stamina_cost, on_hit. fauna/melee/speed_stinger_sting.json:type.
- `fauna/melee/terrible_terror_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/terrible_terror_bite.json:type.
- `fauna/melee/whisperingdeath_bite.json` — Contact attack timing and hit parameters. Keys type, windup_ticks, active_ticks, recovery_ticks, cooldown_ticks, damage_multiplier, knockback, reach, hitbox_angle_degrees, stamina_cost. fauna/melee/whisperingdeath_bite.json:type.
- `fauna/mind.json` — Host tuning. Keys acts, bend, crowding, drives, fatigue, hunger, knowledge, larder, manner, memory, obedience, reservoir, rest, social, survival, taming. fauna/mind.json:acts.
- `fauna/physics.json` — Host tuning. Keys flight, ride, attitude, throttle, chase, ai_bank, rider_2d, landing, takeoff, dive_break, ground, grip, wind, water, weight_classes, body_plans, stats. fauna/physics.json:flight.
- `fauna/sounds/deadly_nadder.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/deadly_nadder.json:sounds.
- `fauna/sounds/gronckle.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/gronckle.json:sounds.
- `fauna/sounds/hideous_zippleback.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/hideous_zippleback.json:sounds.
- `fauna/sounds/hobgobbler.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/hobgobbler.json:sounds.
- `fauna/sounds/monstrous_nightmare.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/monstrous_nightmare.json:sounds.
- `fauna/sounds/nightfury.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/nightfury.json:sounds.
- `fauna/sounds/skrill.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/skrill.json:sounds.
- `fauna/sounds/speed_stinger.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/speed_stinger.json:sounds.
- `fauna/sounds/terrible_terror.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/terrible_terror.json:sounds.
- `fauna/sounds/whispering_death.json` — Voice slots and event parameters. Keys sounds. fauna/sounds/whispering_death.json:sounds.
- `fauna/species/_template.json` — Example only, skipped during species registration. Keys habit, roosts, calls, callHoldTicks, senses, movement, social, traits, drives, relations, taming, identity, body, channel. fauna/species/_template.json:habit.
- `fauna/species/deadly_nadder.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/deadly_nadder.json:roosts.
- `fauna/species/gronckle.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/gronckle.json:roosts.
- `fauna/species/hideous_zippleback.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/hideous_zippleback.json:roosts.
- `fauna/species/hobgobbler.json` — Mind profile and dragon gameplay selection. Keys habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/hobgobbler.json:habit.
- `fauna/species/monstrous_nightmare.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/monstrous_nightmare.json:roosts.
- `fauna/species/nightfury.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/nightfury.json:roosts.
- `fauna/species/skrill.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/skrill.json:roosts.
- `fauna/species/speed_stinger.json` — Mind profile and dragon gameplay selection. Keys habit, calls, callHoldTicks, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/speed_stinger.json:habit.
- `fauna/species/terrible_terror.json` — Mind profile and dragon gameplay selection. Keys habit, senses, movement, social, traits, drives, relations, taming, identity, body. fauna/species/terrible_terror.json:habit.
- `fauna/species/whispering_death.json` — Mind profile and dragon gameplay selection. Keys roosts, habit, senses, movement, social, traits, drives, relations, taming, identity, body, channel. fauna/species/whispering_death.json:roosts.
- `fauna/variants/albino_fury.json` — Named individual preset and behaviour override. Keys entity, name, genetics, profile. fauna/variants/albino_fury.json:entity.
- `fauna/wounds/nightfury.json` — Hit-part disability rule. Keys part, limit, mend_per_tick, grounded_ticks, line. fauna/wounds/nightfury.json:part.
- `spawn/deadly_nadder.json` — Weighted habitat, caps and placement. Keys entity, weight, group, radius_cap, where, when, special. spawn/deadly_nadder.json:entity.
- `spawn/gronckle.json` — Weighted habitat, caps and placement. Keys entity, weight, group, radius_cap, where, when, special. spawn/gronckle.json:entity.
- `spawn/hideous_zippleback.json` — Weighted habitat, caps and placement. Keys entity, weight, group, radius_cap, where, when, special. spawn/hideous_zippleback.json:entity.
- `spawn/hobgobbler.json` — Weighted habitat, caps and placement. Keys entity, weight, where, when, special, beacon. spawn/hobgobbler.json:entity.
- `spawn/monstrous_nightmare.json` — Weighted habitat, caps and placement. Keys entity, weight, world_cap, radius_cap, where, when, special. spawn/monstrous_nightmare.json:entity.
- `spawn/nightfury.json` — Weighted habitat, caps and placement. Keys entity, weight, world_cap, radius_cap, placement, where, when, special, deviants. spawn/nightfury.json:entity.
- `spawn/skrill.json` — Weighted habitat, caps and placement. Keys entity, weight, world_cap, radius_cap, placement, where, when, special. spawn/skrill.json:entity.
- `spawn/speed_stinger.json` — Weighted habitat, caps and placement. Keys entity, weight, group, radius_cap, where, when, special. spawn/speed_stinger.json:entity.
- `spawn/terrible_terror.json` — Weighted habitat, caps and placement. Keys entity, weight, group, radius_cap, where, when, special. spawn/terrible_terror.json:entity.
- `spawn/whispering_death.json` — Weighted habitat, caps and placement. Keys entity, weight, world_cap, radius_cap, placement, where, when, special. spawn/whispering_death.json:entity.
- `spawn_settings.json` — Host tuning. Keys enabled, period_ticks, roostless_cap, roostless_radius, per_extra_player, density_cap, density_radius, species_share, abundance, despawn, guard. spawn_settings.json:enabled.
- `data/faunaengine/tags/damage_type/shot.json` — Tag membership. Keys replace, values. data/faunaengine/tags/damage_type/shot.json:replace.
- `data/faunaengine/tags/damage_type/spikes.json` — Tag membership. Keys replace, values. data/faunaengine/tags/damage_type/spikes.json:replace.
- `data/faunaengine/tags/damage_type/strike.json` — Tag membership. Keys replace, values. data/faunaengine/tags/damage_type/strike.json:replace.
- `data/faunaengine/tags/game_event/fauna_can_listen.json` — Tag membership. Keys replace, values. data/faunaengine/tags/game_event/fauna_can_listen.json:replace.
- `data/livingwind/tags/particle_type/wind_immune.json` — Tag membership. Keys replace, values. data/livingwind/tags/particle_type/wind_immune.json:replace.
- META-INF/MANIFEST.MF — identifies implementation 1.3+1.21.1-neoforge. MANIFEST.MF:Implementation-Version.
- META-INF/neoforge.mods.toml — JavaFML 4+, NeoForge 21.1+, Minecraft exactly 1.21.1, both sides, ARR, enum and mixin declarations. neoforge.mods.toml:dependencies.faunaengine.
- META-INF/enumextensions.json — adds the one-handed reach pose via the NeoForge transformer. META-INF/enumextensions.json:entries.
- META-INF/accesstransformer.cfg — the supplied legacy camera-access entries are commented out. accesstransformer.cfg:1.
- faunaengine.neoforge.mixins.json — Java 21, priority 1500, default required injections 1, separates common and client installations. faunaengine.neoforge.mixins.json:mixins, faunaengine.neoforge.mixins.json:client. Camera position and mouse-look hooks excluded from the class index by scope.

## 2. Mechanics

### Genome, colour, inheritance and growth

**What a player gets.** Wild dragons of one species can differ in colours, markings and performance. Use the Book in the air to open the general guide. Use it on your own tame dragon to open its individual page, or sneak-use for the equipment GUI. Species grades use the midpoint of the species bounds; the individual page uses that animal’s effective values. BookOfDragonsItem.java:25, BookOfDragonsItem.java:34, DragonSpeciesSpread.java:185, DragonStatGrader.java:26. The Book shows a rendered individual and six letter grades. The grade boundaries are S ≥75, A ≥60, B ≥45, C ≥30, otherwise D. Missing information shows a question mark. Injury can lower the displayed grade. The server assembles the page on request. The texture uses genome data. The ordinary page has no allele selection or breeding preview. GeneShuffle is a debug reroll. Species discovery levels belong to the observer. The dragon itself has no demonstrated XP-to-stat progression. RequestDragonPageMessage.java:156, DragonPageMessage.java:67, DragonPageSpread.java:495, DragonPageSpread.java:523, DragonStatGrader.java:11, DragonStatGrader.java:35, GeneShuffle.java:31, DiscoveryLevel.java:39.

**Wild roll.** Entity finalization supplies the entity RNG, local biome and an optional variant preset. For each expressed colour or structure, the generator draws two slot alleles and two pairs of tier modifiers, then two palette or mask choices. A stat has one pair of integer ranks, drawn independently from 1–10 unless fixed. The default modifier alleles have weights 40/30/20/10, and the lower rank in a pair wins. Inferred default expressed-tier probabilities are 64/27/8/1 percent, before pool substitution. A homozygous appearance pair silences one draw, preferentially the rarer one and otherwise the second. Same-tier heterozygous colours blend 45:55; for tier differences of 1, 2 or 3 the more common colour contributes 65%, 85% or 95%. Structure selection reads the first draw. The second draw therefore behaves differently for a mask. FaunaBase.java:2737, FaunaBase.java:2757, GeneticsSpawner.java:107, GeneticsSpawner.java:175, GeneticsSpawner.java:242, GeneticsSpawner.java:255, GeneticsSpawner.java:275, ModifierConfig.java:75, PhenotypeResolver.java:18, PaletteLayerResolver.java:39, PaletteLayerResolver.java:103.

**Mapping to the visible animal.** In drawing order, the layer and its colour/structure keys are base b, gradient n/h, body markings j/p, dorsal r/d, belly y/u, membrane c/q, wing gradient v/k, upper wing a/w, lower wing i/x, face z/f, limbs z/l, glow g, eyes e/s. Mask count and channels determine how many colour expressions are needed. Face and limbs share z but occupy separate expressions. A species may omit a locus, supply an empty tier or disable whole layers. The per-species catalogue below distinguishes these cases. Locus.java:4, Locus.java:26, GeneticsLayer.java:6, SpeciesGeneticsConfig.java:109, fauna/genetics/whispering_death.json:disabled_layers.

**Colour linkage.** The first layer in a group establishes an anchor. SAME reuses it, SIMILAR selects by taxonomic distance, NONE rolls separately. Thus a body and its wing markings can coordinate without inheriting a chromosome block. Primary colour uses distance around six hues, weighted by two. The coarse distance adds the maximum of the saturation, temperature and lightness differences; the fine comparison adds them. SIMILAR starts at the requested tier and falls back to the last available distance bucket. Pools can select the first matching biome override, then draw uniformly within a tier. Empty-bin fallback tries other tiers. The shipped ten genetics files supply no biome-pool overrides. A missing preset entry can reopen the ordinary pool. GeneticsSpawner.java:300, PaletteCoord.java:23, PaletteCoord.java:40, PalettePoolRegistry.java:57, PalettePoolRegistry.java:97, GeneticsPreset.java:134. Species link weights and member lists are in the catalogue under each file's `linkage.rules`, `color_loci` and `structure_loci`.

**Inheritance exists in FAUNA; breeding is unused by BoD.** The crossover helper selects one allele per parental pair, independently for each pair. Fixed loci produce a fixed homozygote. A missing pair receives the fallback. Default mutation chance is 0.02 per inherited allele and 0.05 per palette slot. Palette inheritance picks a parent and biases distance tiers by 8/4/2/1; colour mutations use deviation weights and structure mutations draw another pattern. The dragon offspring factory returns null. The base answers adult and ignores a request to set baby state. Creative spawn eggs instantiate entities. No functioning mate → inherited egg → hatchling → imprint route or sex-determining locus was found. Species body scale and behaviour profile provide separate inputs. GeneticsCrossover.java:31, GeneticsCrossover.java:40, GeneticsCrossover.java:69, GeneticsCrossover.java:156, SpeciesGeneticsConfig.java:249, DragonBase.java:307, FaunaBase.java:4640, FaunaBase.java:4644, ModItems.java:143, ModCreativeModeTabs.java:68, Locus.java:4, SpeciesGameplayProfile.java:122.

**Albino Fury.** The normal Night Fury pool itself includes an albino colour. The named Albino Fury is a separate spawn rule and carries a whole profile. Its rule has weight 2, a global cap of one, mountain-biome, altitude ≥140, open-sky, moon, time-of-day, Overworld and world-age ≥40 days conditions. It preselects cool albino body colours, rare eye colour 2, eyes mask 1 and mostly blank markings. Its requested CON 100, PRW 90 and VIG 85 quantize to allele ranks 1, 2 and 2, then scale into Night Fury's ranges. Inferred effective scores are 40, 47.8 and 47.8 before injury. Its high aggression/bravery (.95–1), dominance (.9–1), energy (.7–1), low nervousness (0–.1) and sympathy (0–.05), hostility and disabled play/pack/friend/threat drives are selected by the named profile. An ordinary dragon drawing a pale colour does not thereby acquire those behaviours. spawn/nightfury.json:deviants.albino, fauna/genetics/nightfury.json:color_loci.b.pool.entries.VERY_RARE, fauna/variants/albino_fury.json:genetics, fauna/variants/albino_fury.json:profile, FaunaSpawner.java:505, FaunaBase.java:4242, GeneticsPreset.java:28, FaunaStatResolver.java:27, FaunaStatSheet.java:81.

**Persistence and reload.** The server writes the allele bytes, expression layout and palette draws into a compound and sends the genotype through entity metadata. Each draw packs locus, a four-bit expression index, slot, dormancy and a 32-bit asset-ID hash in eight bytes. The observing client unpacks and recomputes stats/appearance. Compatible layouts can retain existing expressions during conversion. Old art versions or missing art can cause a full new genome roll. The client composes palettes and masks locally. No ordinary screen exposing the raw allele sequence was found. PaletteLayerResolver.java:39, GeneticsTextureCompositor.java:68, GeneticsTextureCache.java:51. GeneticsNBT.java:17, PaletteDraws.java:171, PaletteDraws.java:212, PaletteDraws.java:271, GenotypeComponent.java:29, GenotypeComponent.java:53, GenotypeComponent.java:67, GenotypeComponent.java:96, FaunaBase.java:390, FaunaBase.java:4008, DragonBase.java:115, DragonPageSpread.java:523.

### Stat sheet and care

The six aptitude pairs yield a raw score `round(100 × (10 − mean rank) / 9)`. A missing rank uses 5. The sheet interpolates the species floor and ceiling, applies the injury share to each aptitude except CON, and clamps to [0,100]. For a derived stat the value is `at0 + score × (at100 − at0) / 100`. Health multiplies by weight-class health, rounds to the nearest even HP and has a 2 HP minimum. Recovery uses a fraction of maximum HP. Weight multiplies movement speeds, body plan further scales air speed, and agility divides by weight inertia. Knockback resistance is `clamp((log10(mass) − 1) / 2.5, 0, 1)` for positive mass. Current health fraction survives a recomputation. For carried load L>0, air and water speeds multiply by `(1+L)^−max(0,drag)`, agility divides by 1+L, inertia, gravity, climb bleed and dive gain multiply by 1+L and stall speed by its square root. Ground speed stays at its sheet value. Stats resolve when genotype and physics are available. Age has no term. FaunaStatResolver.java:11, FaunaStatResolver.java:27, StatCurve.java:14, FaunaStatSheet.java:81, FaunaStatSheet.java:99, FaunaStatSheet.java:136, FaunaStatSheet.java:140, FaunaStatSheet.java:182, StatsComponent.java:49, StatsComponent.java:71, FaunaBase.java:4640.

| Input | Shipped endpoints at 0 → 100, before species body multipliers | Source |
|---|---|---|
| CON | HP 70→130, armor 1→18, toughness 0→8, healing fraction .005→.02 per application, metabolism divisor 1→.4 | fauna/physics.json:stats.health, fauna/physics.json:stats.metabolism |
| ATH | Air speed .4→1.6, ground speed .1→.25, water speed .1→.4, acceleration .02→.12 in engine movement units | fauna/physics.json:stats.air_speed, fauna/physics.json:stats.acceleration |
| AGI | Agility .2→1, ground turn 3.5→9.5 | fauna/physics.json:stats.agility, fauna/physics.json:stats.ground_turn |
| PRW | Base melee damage 4→20 HP | fauna/physics.json:stats.melee_damage |
| POT | Breath damage multiplier .6→1.4, stamina cost multiplier 1.3→.7 | fauna/physics.json:stats.breath_power, fauna/physics.json:stats.breath_cost |
| VIG | Capacity 40→140 stamina points, base regeneration 1→5 per recovery tick | fauna/physics.json:stats.stamina, fauna/physics.json:stats.stamina_regen, FaunaStaminaSystem.java:38 |

**Food and health.** The dragon starts at 70 food out of 100. Hunting switches on at ≤60 and stays on until full. Passive loss is 13 points per 24,000 ticks down to 30. Saturation pays first. Four exhaustion consumes one saturation or, outside Peaceful, one food. Movement exhaustion per block is .005 walking, .01 swimming and .1 sprinting. Powered flight adds .02 per tick and boost .05. Added exhaustion divides by max(.1, metabolism), capped at 40 accumulated. A meal uses up to half its nutrition for missing HP, one HP per nutrition, then gives five food per remaining nutrition rounded. Every 40 ticks natural healing scales by clamp((food−10)/90,0,1), doubles in sleep, and adds six exhaustion per HP healed. The server saves food, saturation, exhaustion, timer and passive accumulator. No dehydration or death-from-starvation step was found in this needs system. FaunaNeedsSystem.java:20, FaunaNeedsSystem.java:60, FaunaNeedsSystem.java:92, FaunaNeedsSystem.java:111, FaunaNeedsSystem.java:167, FaunaNeedsSystem.java:207, FaunaNeedsSystem.java:223, FaunaNeedsSystem.java:262, Vitals.java:14.

**Stamina.** Without a resolved sheet, capacity 100, recovery .5 per tick. Awake fatigue depresses recovery. Spending delays recovery 40 ticks. Continuous drain to zero imposes 200 ticks. A discrete spend that empties the reserve still uses the 40-tick pause. Boost costs .5/tick, brake and active roll strafe .3/tick, throttle acceleration .1/tick, takeoff 8, projectile 10 × breath cost, sustained breath 1.4 × breath cost/tick, standard secondary ability 15. A species ability can set its own cost. The server saves current stamina and pause; tracked stamina is quantized to .5. FaunaStaminaSystem.java:12, FaunaStaminaSystem.java:38, FaunaStaminaSystem.java:62, FaunaStaminaSystem.java:81, FaunaStaminaSystem.java:109, FaunaStaminaSystem.java:125, FaunaBase.java:2886, OmniAttackHandler.java:453, GasIgniteAbility.java:123.

### Taming, bond, orders and ongoing care

1. **Approach and read the ask.** A calm individual can direct a beg or cautious approach at a particular player. Looking at it can show the request (client setting on, repeat after 10 seconds, configurable 0–120). Attend to sniff, warning, posture and distance. The server records an opinion of each player. Repeatedly pushing a wary animal or hitting it outside a spar can increase fear or anger. Ask selection weighs desire, temperament and previous repetitions; an ask expires after 1,200 ticks. Species stages list the available acts. Progress depends on liking, acceptance and familiarity, rather than completing every listed act once in file order. DragonBase.java:141, DragonBase.java:150, ModClientConfig.java:154, Courtship.java:256, Courtship.java:378, Courtship.java:403, Knowledge.java:136, fauna/mind.json:taming.
2. **Build acceptance.** Heed an approach, offer a requested meal, hunt together or give an appropriate gift. A wild or estranged dragon accepts hand feeding only when begging at that player. Disliked food records the refusal. The successful hand interaction credits giver and delivery, attempts nutrition, consumes one outside creative and signals hearts. Dropped food can credit the entity that dropped it. Its eating interval is max(1, round(20 × clip seconds)) + 8 ticks, or fallback 47, then six ticks to swallow. Dropped-food hearts = max(1, integer bond/40). Disliked/favourite-or-hoard/special/general/other craving scores are 0/1/.66/.33/.12. Special and favourite relish multipliers are 2 and 1.5. DragonBase.java:339, DragonBase.java:348, DragonBase.java:365, FeedingInteractionHandler.java:16, FeedingInteractionHandler.java:27, FeedingInteractionHandler.java:36, FeedingComponent.java:78, FeedingComponent.java:89, EatWindow.java:12, CourtshipTuning.java:38.
3. **Build familiarity.** Receptivity scales a payment by .4–1.5. Raw reward is base × units × receptivity × (.5+.5×want) × (1−prior saturation) × (1−.5×fear), with an additional .35 pace factor for familiarity-only actions. Unaccepted players earn zero from those actions. Prior liking/familiarity further discounts the final payout. Saturation trips at .8 and clears below .35, with 1,200-tick memory half-life. Comfort = clamp((dominance+nervousness+1−sympathy)/3). Familiarity target interpolates .25–1.1 then clamps .3–.95. Company takes 15–30 minutes at ordinary pace, following counts double. The company and rest rings are 16 and 8 blocks. A requested groom checks posture and held item; repeat input within 12 ticks to keep contact. Break contact and the hold starts again. Courtship.java:658, Courtship.java:678, Courtship.java:686, Courtship.java:706, Courtship.java:718, CourtshipTuning.java:17, TamingInteractionHandler.java:79, TamingInteractionHandler.java:99, TamingInteractionHandler.java:111, fauna/mind.json:taming.
4. **Play tag or spar when invited.** FOLLOW maps to tag. The dragon backs away, pauses to look back and invites the player to catch it by interacting. The retreat aims for about 3.75× reach. Two 20-tick pauses precede the catch, the wait can last 240 ticks. Two to four catches finish, scaled by energy and nervousness. Triple crouch in 30 ticks is another way to accept an existing play invitation. A spar starts with the dragon standing 6–8 blocks off. The player has 200 ticks to open, then 240 ticks between blows and at most 1,200 ticks overall. Three to six recognized blows finish, scaled by aggression and dominance. Nightmare, Skrill, Speed Stinger and Whispering Death list SPAR. Other encounters take the normal damage/opinion route. DragonChecks.java:11, Play.java:145, Play.java:169, Play.java:254, PlayBow.java:20, Knowledge.java:786, Knowledge.java:908, Knowledge.java:971, Spar.java:47, Courtship.java:464, Courtship.java:483, Courtship.java:728, fauna/species/skrill.json:taming.stages.
5. **Finish adoption.** A rideable dragon opens a mount test after acceptance and sufficient familiarity. Terror, Hobgobbler and Speed Stinger omit it. For the rodeo the server advances a drifting icon; the client shows the rider the target. Tap the directions to hold centre. Radius .35 fills progress by about .006667/tick, the middle by .002667, the rim by zero. Spirit drains .002667/tick plus .005333 at the rim. Fierceness averages aggression and dominance. A skew can increase the drain fourfold; five prompted taps refill spirit and recenter over four ticks. Tap assist defaults off, halves fierceness and repeats held input every two ticks. Reach progress 1 before spirit 0. Loss ejects; an intermediate win records progress; the last of 1–3 required wins adopts. The server sets tame and owner UUID. An asleep or fighting dragon can refuse the rodeo despite the mount rung. Becoming estranged sheds tack and ejects a rider. FaunaBase.java:3398, FaunaBase.java:3409. TameCircleQte.java:47, TameCircleQte.java:100, TameCircleQte.java:125, TameCircleQte.java:157, QteTuning.java:33, QteInputSource.java:12, ModCommonConfig.java:29, Courtship.java:497, Knowledge.java:986, FaunaBase.java:4705, TerribleTerrorEntity.java:25, HobgobblerEntity.java:25, SpeedStingerEntity.java:36.
6. **Keep the relationship.** The bond is 0–1,000. Level = min(10,1+floor(bond/100)), so level 10 begins at 900. The credited care payment scales by 105 and the act's familiarity. Level 2 improves whistle range, 3 reveals temperament, 5 enables a chest, and 6 enables rider targeting and supporting the owner's fight under the relevant stance. In the shipped profile only Whispering Death has a species care channel: a brush, nominal 40 points and 200-tick per-player cooldown. Its award actually sends a GIFT with units 1/(1+repeats), so the configured 40 is unused in the award. Shearing an eligible dragon drops 1–2 scales, costs 28–36 shear durability and starts a saved cooldown of 6,000–12,000 ticks. Paint and washing are separate from inherited colour. The server stores gear and sends saddle/chest/paint state. SocialBookTuning.java:31, SocialBookTuning.java:58, Knowledge.java:346, WhistleStable.java:226, RequestDragonPageMessage.java:158, SaddleInteractionHandler.java:31, LockComponent.java:109, Knowledge.java:1645, fauna/species/whispering_death.json:channel, SpeciesChannelInteractionHandler.java:31, SpeciesChannelInteractionHandler.java:47, ShearingComponent.java:29, ShearingComponent.java:39, PaintComponent.java:120, InventoryComponent.java:133, DragonBase.java:107.
7. **Give an order.** Stay has rest/guard, follow has trail/heel, free has ground/homebound. The previous modifier is remembered. An individual can refuse an owner's order. Base compliance = .15+.15×steadiness+.1×sympathy. Bond interpolates it toward 1 at 1,000, estrangement discounts it. Wear multiplies four factors, each 1−weight×urgency, using hunger .55, fatigue .25, fear .75 and anger .5. Absence factor = 0.5 raised to ticks away/(12,000×level^1.5). Stay demand is .1+.4×alarm, follow .1+.5×owner danger×(1−bravery), free 0. An unsettled mind accepts the order. Once settled, it obeys when max(compliance,.3) ≥ demand. This is a threshold comparison. Obedience.java:57, Obedience.java:101, Demand.java:17. A refused same stance has a 40-tick lockout. The staff checks fear ≥.5 separately. Server keeps last-sensed time and command position. Stance and modifier travel as tracked data. Stance.java:4, CommandComponent.java:157, CommandComponent.java:177, CommandComponent.java:198, CommandComponent.java:252, Demand.java:9, Compliance.java:10, Compliance.java:22, Compliance.java:29, Obedience.java:101, FaunaBase.java:381, fauna/mind.json:obedience.

**State boundaries.** A raised empty hand can be seen within 32 blocks; petting checks reach within six blocks, and a stroke takes 60 ticks. The ordinary petting gesture requires standing, although some authored courtship interactions specify a crouch. PettingComponent.java:40, PettingComponent.java:82, PettingComponent.java:160, PetTuning.java:4. Rung, request, touches and buck successes are stored per person. Catch counts, immediate saturation and hold timers are transient. Remaining meal time can survive save while the dropped item reference does not. Tame-ritual booleans are also present in BoD's tracked data; the legacy pending path can release the animal and is distinct from live courtship adoption. The server sends a QTE snapshot each active tick; the overlay picks the local rider or captive. The grab-escape arrow game instead asks for max(3, round((3+2×carrier weight ordinal)×size)) directions; wrong input restarts, queue limit eight, completing releases the captive with 60 ticks of protection against regrab. Courtship.java:775, FeedingComponent.java:138, DragonBase.java:95, TamingComponent.java:22, FaunaQteComponent.java:38, FaunaQteComponent.java:53, ClientQteState.java:15, GripComponent.java:459, GripComponent.java:477, GripComponent.java:532, ArrowSequenceQte.java:30, ArrowSequenceQte.java:72.

### Roosts, sleep and the absent nest lifecycle

Players can craft the controller from two sticks above three hay bales, place adjacent blocks, select tame animals and hold the staff at least ten ticks at an owned roost. Block command reach is 16 blocks, dragon command reach 48. In the wild the animal can claim an existing natural site. There is no observed adult nest-building or laying action. The seven large rideable species opt in with `roosts`; the three small/ground alternatives omit the flag. The server checks up to four candidate POIs within eight blocks, staggered every 20 ticks per dragon, and saves the root coordinates. Joined blocks form a network of at most nine, giving block count + one slots before module adjustments. Same host, module, capacity, species and reciprocal PACK opinions of all present occupants gate entry. An absent occupant can block admission. The 1,200-tick conquest exception bypasses ownership/pack checks but still requires a free slot. Heartbeat checks run every 200 ticks, stale claims at 24,000. The controller saves the occupant ledger and module state, distinct from the coordinates saved on the animal. RoostBlockEntity.java:484, RoostBlockEntity.java:499. recipe/roost_controller.json:pattern, RattlestaffItem.java:63, RattlestaffItem.java:100, RattlestaffItem.java:300, RoostBlock.java:33, RoostTenancyComponent.java:21, RoostTenancyComponent.java:54, RoostBlockEntity.java:170, RoostBlockEntity.java:244, RoostBlockEntity.java:321, RoostClaimRule.java:10, RoostTuning.java:4, fauna/species/nightfury.json:roosts.

A natural structure can survey its footprint once to Manhattan distance 32 and save the result. A scale decoration attempts 2–6 piles, at most six existing piles, with 1–4 scales per pile, within ±15 horizontal and ±6 vertical. This is a sign of occupation. The dragon chooses shelter in an established footprint on a two-block grid or falls back to the controller. Away from a roost, every 100 ticks it can sample its current roof; the wider bed search waits at least 400 ticks. It looks around pack centroid, home or self, within the lesser of navigation range and half sight, evaluating enclosure, cover, danger, dryness and darkness. Bed source, coordinates, score and time persist. Rest steers toward shelter or lands/huddles. A stay order bypasses that remembered bed. No egg inventory, cross-parent genome handoff, hatch timer or imprint participates in either route. StructureFootprintModule.java:28, StructureFootprintModule.java:60, ScaleDecorationModule.java:27, ScaleDecorationModule.java:74, Bedding.java:35, Bedding.java:72, Bedding.java:151, ShelterProbe.java:35, RestHandoff.java:31, Rest.java:53, Bed.java:19, DragonBase.java:307.

### Wild population

The player encounters groups in authored habitats; rare dragons also depend on weather, day, moon or age of the world. With mob spawning enabled the level runs one pass per host on a hash-staggered 1,200-tick period. It unions eligible loaded chunks around non-spectator players within 128 blocks, shuffles, picks a column per candidate chunk, evaluates conditions, selects by relative weight and rolls the chance. Group rules recheck capacity member by member, with up to three trials × four scattering hops. A habitat beacon can add an unrelated wild individual. Conditions, biome tags and counts for each species appear below. FaunaSpawner.java:42, FaunaSpawner.java:63, FaunaSpawner.java:164, FaunaSpawner.java:198, FaunaSpawner.java:238, SpawnTuning.java:21, spawn/hobgobbler.json:where, spawn/nightfury.json:deviants.

The shipped host allows 14 roostless animals plus three per additional nearby player inside 512 blocks. Time tide floor .4, species share .35, regional abundance sampled over 512 blocks and three days with floor zero. Density cap ten within 256 blocks. Separate world/radius/variant caps apply. Avoid protected homes within 192, lived-in chunks at 36,000 dwell ticks, world spawn inside 24, sight margin eight and the player's 70° half-cone within 128 blocks. The species allowance uses floor plus a fractional roll for cap × species share × local abundance. Regional abundance remaps noise between .3 and .7 to [0,1]; the world tide separately interpolates from the configured floor. SpawnSettings.java:64, SpawnSettings.java:72, AbundanceField.java:7, AbundanceField.java:18. The census distinguishes loaded wild density from radius caps that also consider absent and roosted wild animals. The dwelling sampler runs each 100 ticks, flushes each 6,000. Loaded wilds have 600 ticks minimum life, then beyond 64 blocks and after 6,000 unwatched ticks a .0005 per-tick despawn roll. An unloaded interval uses survival (1−p)^exposedTicks. Owner, roost, persistence, leash, at least 100 social bond or an active pair session confer protection. Standard category bookkeeping treats the entity as MISC for spawn counting. FaunaSpawner.java:99, FaunaSpawner.java:274, FaunaSpawner.java:329, FaunaSpawner.java:397, FaunaSpawner.java:434, SpawnTuning.java:17, Census.java:89, Census.java:133, Census.java:170, Population.java:40, DespawnRule.java:13, FaunaBase.java:3614, FaunaBase.java:3630, FaunaBase.java:3650, spawn_settings.json:guard, spawn_settings.json:roostless_cap.

**Other care actions.** DEFEND credits attacking an existing enemy, HUNT_TOGETHER credits hurting the dragon's current prey, and HUNT credits providing live prey, using leash provenance on its death. Damage severity is bounded 0–1. A kill supplies round(100 × prey maximum HP / species meal_health) food, independent of hand-meal nutrition. FaunaBase.java:2469. The owner can shear a Hobgobbler even though it lacks the natural roost scale decoration. A sponge in the main hand and water bucket offhand wash washable components with 40 splash particles. Paint lasts 72,000 ticks, washes off after 40 continuously submerged ticks, survives rain and can prevent despawn. Gronckle accepts six dripstone blocks, four sandstone, two raw iron blocks and two magma blocks, stores the counts, digests for 6,000 ticks and drops 2–4 iron. An owned dragon at positive HP ≤15% can collapse when incapacitation is enabled; ≥35% health revives it. Repeated collapse can disable up to three functions. Each stage lasts 24,000+12,000×lifetime collapse count ticks; the injury penalty is (.2+.1×min(4,count−1)) × remaining/original. The server persists the injury and tracks its effects. Knowledge.java:469, Knowledge.java:849, FaunaWorldEvents.java:114, FaunaWorldEvents.java:160, HobgobblerEntity.java:38, WashingInteractionHandler.java:19, PaintComponent.java:94, paint/paint.json:lasts_ticks, GronckleIronRecipe.java:12, GronckleEntity.java:82, GronckleEntity.java:126, IncapacitationComponent.java:47, IncapacitationComponent.java:103, IncapacitationComponent.java:236.

**Visibility and shelter qualifications.** Visible calm company can also count beyond the nominal 16-block ring. Recent harm suppresses credit. Positive care accrual requires a tolerated, introduced player, positive liking and a compatible relation. Bond is clamped independently of the fear or anger that can make an animal estranged. The natural structure processor replaces a white-wool marker with a controller and archetype. It does not place a dragon. Shelter score combines roof, enclosure, darkness and dryness minus danger, floored at zero; take the worst of the centre and four footprint edges. Rest can give up walking after 300 ticks and sleep locally. Knowledge.java:324, Knowledge.java:1413, SocialBook.java:477, SocialBook.java:640, DragonSpawnProcessor.java:37, ShelterProbe.java:35, ShelterProbe.java:132, Rest.java:53.

### Melee, ranged delivery, wounds and sound

**Contact.** A dragon winds up, can miss as its target moves, then recovers before trying again. Rider and AI share the same attack slots. A normal request selects the first affordable non-reserved ready slot. AI can explicitly select a reserved move. Incapacity or an active attack prevents a new commitment. Stamina is spent at commitment. During active ticks, candidates in a body box expanded by reach and head offset are sorted by distance. Test intended target first, then nearest, deduplicate multipart roots, exclude friendly tame animals and spared bystanders. From the closest attacker head (eyes fallback), measure to the nearest target part or body box; check clearance, two sight lines and a 3D cone half the authored angle around the tracked head. Up to two victims take damage on the first successful tick. A miss retries during the remaining active window. The victim receives optional fixed damage or melee attribute × multiplier, then yaw-directed knockback, sound and optional effect on an accepted hit. Play shove only pushes the intended partner, with strength clamp(2.5×knockback,.8,1.6). CombatReach.java:17, CombatReach.java:38, CombatReach.java:73, OmniMeleeAttackHandler.java:131, OmniMeleeAttackHandler.java:185, OmniMeleeAttackHandler.java:269, OmniMeleeAttackHandler.java:382, OmniMeleeAttackHandler.java:405, OmniMeleeAttackHandler.java:429, OmniMeleeAttackHandler.java:466.

Defaults: windup/active/recovery/cooldown 8/4/10/40 ticks, damage ×1, knockback .5, reach 2.5 blocks, full cone 90°, stamina 5. Stacks default one, effect amplifier zero, chance one, duration required. Added levels cap at amplifier+stacks−1. Charges require a count and recharge ticks. When the last is spent, full recharge replaces ordinary cooldown. Post-recovery rest = max(1, round(authored ticks/(.85+.30×clamped energy))). The AI reports .8×upcoming strike reach; its coarse contact estimate also considers widths and a 3.25-block allowance. All ten authored bites use a 180° arc and cost zero. Speed Stinger's separate reserved sting costs eight, fixed two HP, reach 3.2 blocks, paralysis 60 ticks. Phase, cooldown, slot and recharge persist, but current phase ticks, intended victim and already-hit flag are absent from the save. MeleeAttackDefinition.java:27, MeleeAttackDefinition.java:46, MeleeAttackDefinition.java:56, OmniMeleeAttackHandler.java:325, OmniMeleeAttackHandler.java:373, OmniMeleeAttackHandler.java:528, OmniMeleeAttackHandler.java:548, TemperTuning.java:20, fauna/melee/speed_stinger_sting.json:on_hit, fauna/species/speed_stinger.json:identity.melee_reserved.

**Ranged attack lifecycle.** The species supplies `identity.attack_id`; the server looks up the definition and advances one controller per animal. A rider sends a pressed/released flag, and the server resolves the controlled mount. A stream re-evaluates mouth and aim when emitting. A submerged mouth cancels firing and an injury can disable breath. A valid visible, unobstructed mouth anchor is preferred, otherwise use the eyes. AI uses tracked head direction. Rider lock can lead a moving target with three iterations of relative-velocity prediction. A launched carrier proceeds independently. Authored reach gates AI choice, with head span added; without a positive reach the gate is unbounded. Only Terror sets a range (2). Speed Stinger selects `melee_only` and has no ranged definition. StatsComponent.java:76, FaunaBase.java:1723, FaunaBase.java:2424, FaunaBase.java:2455, AttackManager.java:57, OmniAttackHandler.java:78, OmniAttackHandler.java:148, OmniAttackHandler.java:188, OmniAttackHandler.java:211, ControlMessagePrimaryAttack.java:26, attacks/terror_flame.json:reach, fauna/species/speed_stinger.json:identity.attack_id.

| Delivery | Engine defaults and player control | Source |
|---|---|---|
| Instant | Press fires, repeats when cooldown 20 ticks permits | InstantDelivery.java:8, AttackController.java:18 |
| Charged | Hold 40 ticks from .15 to 1 power, release above minimum to fire, cooldown 60 even when release fails | ChargedDelivery.java:9, AttackController.java:34, AttackController.java:97 |
| Burst | Press commits three rounds, interval four ticks, cooldown 50 ticks. Release does not stop the burst. A round without stamina still counts | BurstDelivery.java:9, AttackController.java:58, AttackController.java:132 |
| Stream | Windup 10 ticks, maximum 200, fire callback every two ticks, cooldown 40. Fuel defaults 100, drain one/tick, regeneration 20/second and empty delay 100 ticks. Spend before checking emission, so the zero-fuel and duration-limit ticks can miss the final shot. Each emitter has its own emission interval | StreamDelivery.java:9, FuelConfig.java:7, AttackController.java:157, AttackController.java:177, AttackInvoker.java:43 |

**Carriers, movement and impact.** A default collision has 2 HP damage, zero fire seconds and zero pierce. Normalize firing direction × emitter speed, add owner velocity. Movement modifiers apply in list order: gravity subtracts Y (.04), buoyancy adds Y (.02), drag scales velocity (.98), turbulence adds independent ±amount/2 on each axis (.03), ring/vortex add rotating perpendicular drift (.05/.10×radius, default speed and radius 1), wind carries with default gain 1 when present. Turbulence's parsed noise scale .5 is unused here. Projectile count/rate are independent of visual births. It ignores the owner, own parts, friendlies and the first two ticks as specified by the hit filter. On contact the server checks blocks between its previous position and the nearest target geometry. Damage = authored damage × breath power. Ignition can apply even when damage is refused. Impacts run in order until handled, otherwise discard. Explosion power interpolates between min/max using charge, then multiplies by 1+speedGain×max(0,current/launchSpeed−1). Airburst distance clamps charge to [0,1]. Block/fire changes need data permission and world permission; BoD disables both by default. Piercing is authored on standard flame, but the projectile hit path has no decrement-and-continue step. CollisionConfig.java:9, AttackProjectileEntity.java:187, AttackProjectileEntity.java:199, AttackProjectileEntity.java:306, AttackProjectileEntity.java:320, AttackProjectileEntity.java:400, AttackProjectileEntity.java:454, GravityMod.java:11, BuoyancyMod.java:11, DragMod.java:11, TurbulenceMod.java:13, RingMod.java:21, VortexMod.java:23, WindMod.java:25, ExplosionImpact.java:31, ExplosionEffect.java:36, ModCommonConfig.java:42, attacks/standard_flame.json:collision.pierce.

**The beam image and the damaging volume differ.** Skrill's lightning draws a line from its head to an interpolated moving projectile. Damage is checked at the carrier. Every four active ticks it launches one, at speed 3, lifetime 20 ticks, for 8 HP. Nadder instead launches five billboard-rendered projectiles each active tick, speed 2, lifetime 30, with individual collision, damage 5 and five seconds of fire. A target can cross the already drawn line without taking a continuous line hit. AI can hold fire when a more valued bystander overlaps the shot path or potential explosion. A hunting dragon selects melee. Ranged combat checks sight, distance, aim, remaining usable fuel and, in the air, closing angle. It tolerates 30 decisions without .75 blocks of progress, 30 lost-sight ticks and three blocks of range slack. During a leap it uses target position and jaw offset at launch. There is no homing correction in that leap. FaunaEntities.java:15, ProjectileRenderer.java:146, BeamStrategy.java:12, AttackProjectileEntity.java:234, AttackProjectileEntity.java:306, Engage.java:91, Engage.java:154, Engage.java:242, Engage.java:295, FaunaBase.java:1473, attacks/lightning_beam.json:emitters, attacks/precise_beam.json:collision.

**Data versus Java abilities.** The normal nine ranged IDs and all contact slots are listed in the species profiles below. `wd_rings` is unused by the shipped species and has no named attack caller in the readable source. `gas_ignition` is invoked by Zippleback's secondary ability when fire meets gas puffs, independent of the normal charged-input threshold. It searches ±16 horizontal and ±8 vertical, and can detonate puffs from another source. Other Java-specific secondaries include Nadder's 3–7 spikes (base 6, cooldown 200 ticks), Nightmare's fire coat (two HP and five seconds of fire, box +3 blocks, cooldown 100), Fury's strike and 100-tick invisibility (8 HP, cooldown 6,000), Skrill's wet-sensitive 200-tick shield (damage received ×.15, thorns 4, cooldown 2,400) and Speed Stinger's reserved sting. Default trigger costs 15 stamina, bond rank four unless bypassed; exhaustion costs are separate. GasIgniteAbility.java:27, GasIgniteAbility.java:71, GasIgniteAbility.java:106, SpikeBarrageAbility.java:45, SelfImmolationAbility.java:68, LightningStrikeAbility.java:59, LightningShieldAbility.java:103, StingAbility.java:64, CombatComponent.java:133, CombatComponent.java:167, fauna/species/whispering_death.json:identity.attack_id, attacks/wd_rings.json:delivery.

**Injury.** The sole shipped wound rule names Night Fury tail7. Accepted damage to that part accumulates toward six points and mends .01/tick. On crossing the threshold, the dragon loses flight for 2,400 ticks and the owner and rider can receive a message. Hits while grounded do not continually restart the timer. The strain and timer are saved. This differs from generic low-health incapacitation and from a cosmetic injury decal. PartWounds.java:22, PartWounds.java:37, DragonBase.java:464, DragonBase.java:493, DragonBase.java:509, DragonBase.java:546, fauna/wounds/nightfury.json:part, fauna/wounds/nightfury.json:grounded_ticks.

**Sound.** A species voice table maps case-insensitive event names to a sound ID, volume (default 1), pitch (1), pitch variance (0) and range (0 uses native event distance). Null explicitly suppresses a voice and its fallback. A missing roar can use a ravager roar at volume 1.2 and pitch .9–1.1. Actual pitch is base ±variance. Sleeping/settled animals can substitute their own idle, and idle/settled/roar can signal an audible CALL to the mind. The server gates each voice per animal for 20 ticks. Local flap bypasses the gate. Native event distances include ordinary 20, call/roar/dive 48, Fury dive 80, flap 36/30/24 and whistle 64 blocks. Looped client voices follow the actor, begin muted, change over two ticks before predicted sample end and fade the old loop over three ticks. Measured OGG length is cached and divided by pitch. Speed Stinger supplies a zero-volume bite and a .7-volume sting. SoundConfig.java:9, SoundConfig.java:27, FaunaSoundTable.java:14, VoiceGate.java:7, FaunaSoundHelper.java:32, FaunaSoundHelper.java:66, FaunaSoundHelper.java:83, ChannelVoice.java:20, ChannelVoice.java:52, TakeLengths.java:20, SoundRanges.java:4, fauna/sounds/speed_stinger.json:sounds.sting.

### Network, resource reload and pack authoring

FAUNA uses required `faunaengine:main` protocol 9. BoD's book and stable use a separate required `bookofdragons:main` protocol 7. NeoForge registers direction and codec at setup, decodes on the network thread and supplies an enqueue hook. Delivery can target one person, trackers, trackers plus self, a radius in one level or all connected clients. BoD’s separate channel also carries book discovery and species pages, tame-list requests and replies, names and notes, giving/releasing, paint status, pin state and UI messages. These have user/event producers distinct from the continuous entity state. ControlNetwork.java:34, ControlNetwork.java:59, ControlNetwork.java:76. A datapack-sync event targets the joining player or all players on reload; for each, send attack definitions and nine named datasets (genetics, physics, gameplay, sounds, melee, species, variants, spawns, grip rules). Genetics preserves its resource-layer stack. This is a full snapshot; there is no per-animal resend of those static files. For the live animal, tracked metadata instead carries variant ID/skin, genotype, art version, hunger, stamina, command and pose bits, part reporter, rider/motion state, carried item and injury indicators. Changing genotype invalidates that dragon's client appearance. FaunaNetwork.java:14, FaunaNetwork.java:115, ControlNetwork.java:31, NeoForgeNetwork.java:107, NeoForgeNetwork.java:131, NeoForgeNetwork.java:169, NeoForgeCommonBridge.java:207, FaunaWorldEvents.java:282, LibraryDataSets.java:44, LibraryDataSets.java:56, FaunaBase.java:373, FaunaBase.java:396, FaunaBase.java:4039, DragonBase.java:115.

DataSync encodes each set into a temporary buffer to measure it before transmission, warns above 921,600 **bytes**, then still sends that set whole. The per-file UTF field limit of 2,097,152 is a string encoding bound, distinct from total packet size. Unknown dataset IDs generate a client warning. The omni-attack snapshot uses per-definition identifiers and codec-encoded NBT. Malformed physics/gameplay can log on client install; some bad genetics layers, voice records and melee definitions are silently dropped by the client. The maker may see server-side errors that an affected player never sees. SyncDataPacket.java:11, SyncDataPacket.java:20, SyncDataPacket.java:47, DataSync.java:26, DataSync.java:40, DataSync.java:53, SyncOmniAttackDefinitionsPacket.java:22, LibraryDataSets.java:78, LibraryDataSets.java:109, LibraryDataSets.java:135, LibraryDataSets.java:147.

**When traffic occurs.** Rider boost, brake, grab, sprint, primary and fins ordinarily follow input edges. Flight tells send on transport or dive-state change, pitch delta >1°, or velocity changing in .005 steps. One roll path reports every three ticks. A stance footprint sends at least five ticks apart after position delta >.05 blocks; a hand begins after ten held ticks and sends a release. Attack emissions carry entity ID, tick, phase, progress, origin and direction for clients to reproduce. Multipart differs from ordinary metadata: each tick for every body with parts, the server elects the rider or a non-spectating reporter within 48 blocks, retaining the incumbent up to 56. An observing elected client sends at most once per animal tick, three signed shorts per model slot, six bytes per slot plus one packet header. Scale 1,000 units/block. The server checks sender, triplet count, displacement ≤32 blocks and monotonic tick before use. A report older than five ticks falls back to the rest-chain pose. A client that has not seen its model for five ticks uses the fallback too. RideClientEvents.java:235, RideClientEvents.java:275, RideClientEvents.java:313, FaunaStateContext.java:101, FaunaFlightRotationComponent.java:241, GripComponent.java:801, HandHold.java:140, OmniAttackHandler.java:119, FaunaMultipartComponent.java:159, FaunaMultipartComponent.java:264, FaunaMultipartComponent.java:282, FaunaMultipartComponent.java:349, FaunaMultipartComponent.java:371, ReporterElection.java:9, PartReport.java:7, PartReport.java:35, PartReport.java:55.

#### FAUNA packet catalogue

A direction is from the point of view of the destination. Fields are in the names used by the encoder. Send sites show the actual feature that produces traffic. An input message has no fixed periodic cost unless its producer repeats it.

| Message | Destination | Fields and dispatch |
|---|---|---|
| control_boost | Server | `boolean isBoosting`. ControlMessageBoost.java:15. RideClientEvents.java:235. |
| control_brake | Server | `boolean isBraking`. ControlMessageBrake.java:15. RideClientEvents.java:241. |
| control_lock | Server | `int targetId`. ControlMessageLock.java:15. RideCamera.java:43, RideCamera.java:53, RideCamera.java:63, RideCamera.java:71. |
| control_fins | Server | `boolean held`. ControlMessageFins.java:15. RideClientEvents.java:313. |
| control_view | Server | `boolean on`, `float yaw`, `float pitch`. ControlMessageView.java:19. RideClientEvents.java:325. |
| control_primary_attack | Server | `boolean pressed`. ControlMessagePrimaryAttack.java:18. RideClientEvents.java:291, RideClientEvents.java:357, RideClientEvents.java:359. |
| control_secondary_ability | Server | Empty trigger. ControlMessageSecondaryAbility.java:8. RideClientEvents.java:204. |
| control_sprint | Server | `boolean isSprinting`. ControlMessageSprint.java:17. RideClientEvents.java:275. |
| part_sync | Server | `int bodyId`, `long tick`, `short[] offsets`. PartSyncPayload.java:20. FaunaMultipartComponent.java:374. |
| flight_tells_sync | Server | `int entityId`, `int transportOrdinal`, `float pitch`, `boolean isDiveBreaking`, `float motionX`, `float motionY`, `float motionZ`. FlightTellsSyncMessage.java:29. FaunaStateContext.java:115. |
| control_throttle_sync | Server | `float throttleLevel`, `boolean isAccelerating`, `boolean isDecelerating`. ControlMessageThrottleSync.java:18. WallHitTransition.java:190, ThrottleComponent.java:111, ThrottleComponent.java:240, ThrottleComponent.java:264. |
| sync_omni_attack_definitions | Client | `Map<ResourceLocation, AttackDefinition> attacks`. SyncOmniAttackDefinitionsPacket.java:22. AttackManager.java:77, AttackManager.java:81. |
| control_roll | Server | `boolean isRolling`, `float roll`. ControlMessageRoll.java:25. Attitude2D.java:159, FaunaFlightRotationComponent.java:243. |
| sync_data | Client | `String id`, `Map<String, String> files`. SyncDataPacket.java:20. DataSync.java:32. |
| set_command | Server | `UUID bodyUUID`, `byte stanceOrdinal`, `byte modifierOrdinal`. SetCommandMessage.java:30. CommandWheelScreen.java:237, CommandWheelScreen.java:248. |
| hand_hold | Server | `int bodyId`, `boolean on`. HoldMessage.java:19. HandHold.java:142, HandHold.java:166. |
| hold_mark | Client | `int bodyId`, `HoldMark mark`. HoldMarkMessage.java:26. PettingComponent.java:134, PettingComponent.java:142. |
| cycle_stance | Server | `UUID bodyUUID`. CycleStanceMessage.java:18. CommandWheelInputHandler.java:55. |
| fauna_debug_toggle | Server | `boolean enabled`. FaunaDebugToggleMessage.java:16. Unused sender in the readable source; decoder/handler registered. |
| sync_qte | Client | `int entityId`, `boolean active`, `int typeOrdinal`, `float[] data`. SyncQtePacket.java:30. GripComponent.java:489, GripComponent.java:497, GripComponent.java:550, FaunaQteComponent.java:57, FaunaQteComponent.java:62. |
| fauna_expression_event | Client | `int entityId`, `String key`. FaunaExpressionEventMessage.java:25. FaunaBase.java:1911. |
| touch_gesture | Client | `int playerId`, `TouchState.Gesture gesture`. TouchGestureMessage.java:32. TamingInteractionHandler.java:115. |
| control_tame_key | Server | `int dir`. ControlMessageTameKey.java:15. RideClientEvents.java:402. |
| control_wall_hit | Server | `float severity`. ControlMessageWallHit.java:17. WallHitTransition.java:103. |
| control_dismount | Server | Empty trigger. ControlMessageDismount.java:9. RideClientEvents.java:222. |
| control_grab | Server | `boolean down`. ControlMessageGrab.java:15. RideClientEvents.java:247. |
| control_struggle | Server | `QteInput.Dir dir`. ControlMessageStruggle.java:18. RideClientEvents.java:404. |
| clear_attack_particles | Client | `ResourceLocation attackId`, `double x`, `double y`, `double z`, `float radius`. ClearAttackParticlesMessage.java:24. GasIgniteAbility.java:93. |
| control_dodge | Server | `int side`, `float gain`. ControlMessageDodge.java:17. RollComponent.java:100. |
| ride_place | Server | `Vec3 place`. RidePlaceMessage.java:17. RideClientEvents.java:440. |
| dodge_refused | Client | `int bodyId`. DodgeRefusedMessage.java:15. RollComponent.java:112. |
| grip_stance | Server | `int bodyId`, `float x`, `float y`, `float z`. GripStancePayload.java:27. GripComponent.java:806. |
| breath_emit | Client | `int entityId`, `int tick`, `AttackPhaseClock.Phase phase`, `float progress`, `float mx`, `float my`, `float mz`, `float dx`, `float dy`, `float dz`. BreathEmitMessage.java:39. OmniAttackHandler.java:119. |
| grip_deck | Client | `int bodyId`, `AABB part`. GripDeckPayload.java:20. GripComponent.java:724. |
| blast_knock | Client | `float x`, `float y`, `float z`. BlastKnockMessage.java:24. ExplosionEffect.java:77. |

#### Saved state and tracked state

The following keys are written by the named save paths. A nested object or dynamic key prefix represents more than one scalar. The tracking list below is independent of the disk format. A locally computed sheet or cache does not become a saved field merely because a page displays its value.

| Owner of save operation | Fields written by that operation | Source |
|---|---|---|
| AttackProjectileEntity | `AttackId`, `ChargeScale`, `EmitterIndex`, `FlightTime`, `Flown`, `SlideBouncesRemaining`, `SlideTick`, `SlideAlpha` | AttackProjectileEntity.java:473 |
| CarryComponent | `CarriedItem`, `CarriedFrom` | CarryComponent.java:114 |
| CombatComponent | `SecondaryAbility` | CombatComponent.java:57 |
| CommandComponent | `CommandStance`, `CommandModifier`, `CommandLast_`, `CommandHome` | CommandComponent.java:62 |
| Courtship | `Id`, `R`, `B`, `T`, `A`, `Climb` | Courtship.java:775 |
| DragonBase | `WoundDamage`, `WoundGroundedTicks` | DragonBase.java:521 |
| FaunaBase | `FaunaDataVersion`, `EntityArtVersion`, `FaunaVariant`, `FaunaUnwatched`, `FaunaLastTicked`, `TransportMode`, `IsGoingDown`, `ThrottleLevel` | FaunaBase.java:3913 |
| FaunaFlightRotationComponent | `FaunaRoll`, `FaunaIsRolling`, `OrientX`, `OrientY`, `OrientZ`, `OrientW` | FaunaFlightRotationComponent.java:929 |
| FaunaNeedsSystem | `foodLevel`, `saturationLevel`, `exhaustionLevel`, `tickTimer`, `wildDrainAcc`, `FaunaNeeds` | FaunaNeedsSystem.java:262 |
| FaunaStaminaSystem | `regenPauseTicks`, `current`, `FaunaStamina` | FaunaStaminaSystem.java:130 |
| FeedingComponent | `EatingTicks` | FeedingComponent.java:36 |
| GeneticsNBT | `Species`, `Genotype`, `Layout` | GeneticsNBT.java:17 |
| GenotypeComponent | `Genetics` | GenotypeComponent.java:29 |
| GripComponent | `FaunaGrip`, `FaunaGripPullX`, `FaunaGripPullY`, `FaunaGripPullZ` | GripComponent.java:1181 |
| IncapacitationComponent | `Incap_IsIncapacitated`, `Incap_Count`, `Incap_CurrentStage`, `Incap_OriginalStageCount`, `Incap_StageTimerTicks`, `Incap_CrippledFeatures` | IncapacitationComponent.java:236 |
| InventoryComponent | `Slot`, `Inventory` | InventoryComponent.java:133 |
| Obedience | `ComplySeen`, `ComplyPostX`, `ComplyPostY`, `ComplyPostZ` | Obedience.java:125 |
| OmniAttackHandler | `OAH_CurrentFuel`, `OAH_BreathCooldown`, `OAH_FullRechargeCooldown` | OmniAttackHandler.java:596 |
| OmniMeleeAttackHandler | `MeleePhase`, `MeleeCooldown`, `MeleeSpent`, `MeleeRefill`, `MeleeSlot` | OmniMeleeAttackHandler.java:528 |
| PaintComponent | `Kind`, `Until`, `Wet`, `Rgb`, `Glowing`, `Paint` | PaintComponent.java:207 |
| PaletteDraws | `PaletteDraws` | PaletteDraws.java:319 |
| RollComponent | `AccumulatedRoll` | RollComponent.java:324 |
| RoostLedger | `Id`, `Seen`, `Occupants`, `PlacedBy`, `FootprintMin`, `FootprintMax`, `Conqueror`, `ConqueredAt` | RoostLedger.java:102 |
| RoostTenancyComponent | `RoostX`, `RoostY`, `RoostZ` | RoostTenancyComponent.java:87 |
| ShearingComponent | `ShearingCooldown` | ShearingComponent.java:29 |
| TamingComponent | `AwaitingTamingRitual`, `TamingRitualTimer`, `TamingRitualCompleted` | TamingComponent.java:28 |

Tracked fields declared by the two entity bases, grouped by wire serializer. Components can also synchronize through the payloads in the packet table.

- string — variant_skin, variant_id. FaunaBase.java:373.
- int — transport_mode, attack_motion, temperament, anim_signals, social_signals, fauna_poses, command, command_modifier, sleep_disturb_ticks, ability_cooldown_ticks, part_reporter, hunger_level, art_version, secondary_cooldown, secondary_cooldown_max, secondary_charges, incap_flags, incap_count, lock_target, guard_target, grip_held. FaunaBase.java:375.
- boolean — order_held, is_boosting, is_dive_breaking, is_sprinting, is_roaring, qte_active, is_braking, fins, is_accelerating, is_decelerating. FaunaBase.java:383.
- compound_tag — genotype, stuck_arrows. FaunaBase.java:390.
- item_stack — carried_item. FaunaBase.java:391.
- float — head_yaw, head_pitch, stamina, max_stamina, incap_debuff, yaw_speed, roll_input, horizontal_speed, synced_pitch, synced_roll, dodge_roll, grip_load, throttle_level. FaunaBase.java:392.
- byte — look_rung, grip_state. FaunaBase.java:394.
- vector3 — rider_motion, rider_view, grip_pull. FaunaBase.java:422.
- boolean — awaiting_taming_ritual, taming_ritual_completed, wound_grounded, has_chest, is_saddled. DragonBase.java:95.
- int — taming_ritual_timer, shearing_cooldown_ticks, paint. DragonBase.java:96.

The genome byte array alone uses two bytes per pair. Applying the shipped expression counts gives the following inferred byte counts, before species name, NBT, layout, palette draws, compression or transport framing: Nadder 222, Gronckle 156, Zippleback 258, Hobgobbler 258, Nightmare 174, Fury 246, Skrill 270, Stinger 168, Terror 192 and Whispering Death 204. The per-species structure and multi-channel counts are tabulated below. GeneticsNBT.java:17, GeneticsNBT.java:71, SpeciesGeneticsConfig.java:109, SpeciesGeneticsConfig.java:157.

**Additional reader details.** The spawn-condition object has exactly one condition name. The supplied registry accepts biome, dimension, y, above_ground, below_surface, sky, light, time, moon, weather, temperature, block_below, nearby_block, fluid, structure, poi, near_roost, kin_nearby, creatures_nearby, player_distance, from_world_spawn, world_age, difficulty, advancement, slope and cave_size. Unknown names produce a list of known names; a host can register a new reader in Java. An unknown condition is distinguishable in the log from a valid one that failed to match this location. SpawnCondition.java:50, SpawnCondition.java:70, SpawnCondition.java:424, SpawnCondition.java:590, SpawnRules.java:78.

### What a pack author can change

The common reload registration installs separate readers for genome, melee, ranged, mind species profiles, physics, grip, mind constants, species gameplay, voice tables, spawn settings/rules and variants. The client has a separate resource-reload path for recolouring, renderer/texture caches, nametag skins and rider poses. BoD adds its own wound listener. The numbered class map identifies the reader for each domain. Species IDs are selected in a common mapping step; collisions across namespace/path candidates are logged. An underscore template demonstrates shape and defaults but does not automatically supply missing values to every species. LiberAnimalium.java:124, LiberAnimalium.java:150, ModEvents.java:50, SpeciesAssets.java:100, SpeciesProfiles.java:62, FaunaResourceReloadListener.java:13, SpeciesGeneticsJsonLoader.java:76.

| Domain | Schema, fallback and errors visible to the author |
|---|---|
| Genetics | Layered by resource stack. Optional art version (1), allowed alleles, locks, disabled layers, mutation chances, per-aptitude boundaries, colour and structure counts, channels, biome pools, linkage and taxonomy. Unknown locus enum or bad biome ID can reject a layer. Errors identify the resource; pool entries previously registered can remain. Entries append across pack layers, so duplicates change probability. Tier names C/U/R/V or m1–m4 default 40/30/20/10. Structure textures sit under the species folder, palettes under its palettes subfolder. Empty requested tier tries very rare, rare, uncommon, common, then null. The shipped allow_downgrade and nested pool-level link_group fields are unused by the pool parser. Link groups belong at the colour-locus level. SpeciesGeneticsJsonLoader.java:49, SpeciesGeneticsJsonLoader.java:93, SpeciesGeneticsJsonLoader.java:115, SpeciesGeneticsJsonLoader.java:190, SpeciesGeneticsJsonLoader.java:221, SpeciesGeneticsJsonLoader.java:284, SpeciesGeneticsJsonLoader.java:317, PalettePoolRegistry.java:97. |
| Mind and species | Per-species habit, calls, senses, movement costs/hazards/styles, social capacity and decay, trait bands, drive weights/smoothing/gates, target relations, taming preferences and stages. Global mind values can be scalars or lo/hi lines using named traits/stat inputs; a missing hi equals lo. An unknown driver or badly formed line warns and leaves the default. The example template uses DAY, sight 24, cone 30/110°, hearing 1, social capacity 6, memory 1,200 ticks, radius 32 and six 0–1 trait bands. Failed species reads report the ID and use defaults. SpeciesProfiles.java:69, MindSheet.java:155, MindSheet.java:198, MindSheet.java:205, MindSheet.java:265, fauna/species/_template.json:habit, fauna/species/_template.json:senses, fauna/species/_template.json:social, fauna/species/_template.json:traits. |
| Gameplay and body | identity selects class, ranged ID, ordered melee IDs, reserved IDs, foods and hoard items. body supplies weight, plan, immunity, positive scale (1) and nonnegative breath ticks (0). Positive meal_health defaults 10. Channel has ID, predicate, points 40, cooldown 200 ticks. Match item/tag uses either hand; unknown predicate is disabled. Reserved attacks outside the normal list and invalid item IDs reject that species with an error. Named variants can overlay identity/body; bad merge logs and falls back to the base, cached per variant. A malformed host physics file retains the previous sheet. SpeciesGameplayProfile.java:44, SpeciesGameplayProfile.java:93, SpeciesGameplayProfile.java:105, SpeciesGameplayProfile.java:118, SpeciesGameplayProfile.java:125, SpeciesGameplayProfile.java:152, TamingPredicate.java:17, VariantGameplay.java:23, VariantGameplay.java:39, PhysicsSheetLoader.java:41, PhysicsSheetLoader.java:65. |
| Attack and wound | Data selects registered delivery, emitter, movement, render and impact types. Melee requires explicit type melee in this directory. Bad codec fields log the file ID, an unknown on_hit effect logs separately, and the longest windup+active is recomputed from loaded definitions. Ranged maps replace at reload. Wound fields require positive limit and grounding time and nonnegative mending. A bad wound logs its path and is omitted. New controller algorithms, new species classes and Java secondary abilities require code. FaunaAttackManager.java:43, FaunaAttackManager.java:55, FaunaAttackManager.java:66, AttackManager.java:42, AttackManager.java:71, MeleeAttackDefinition.java:27, AttackDefinition.java:18, PartWounds.java:31, PartWounds.java:45, DeadlynadderEntity.java:31. |
| Spawn and variants | Entity, placement, weighted habitats, groups, limits, named conditions, when clauses, specials, beacon and named deviants. Deviants inherit base values then overlay their own. Unknown keys warn, invalid subrules are left out, a file with no readable rules is rejected. Spawn-settings read failure logs and uses defaults. Variant profiles warn about missing fields and skip malformed definitions. Weight has **two** roles: relative selection among qualifying rules and conditional acceptance min(1,weight/100). A tidal world cap becomes min(configured cap, floor(tide×(cap+1))). SpawnRule.java:49, SpawnRule.java:58, SpawnRule.java:149, SpawnRule.java:171, SpawnRule.java:199, FaunaSpawner.java:227, FaunaSpawner.java:238, SpawnRules.java:72, SpawnSettingsLoader.java:32, CreatureVariants.java:58. |
| Sound and effects | Per-species voice slots refer to events resolved through the registry. An invalid negative range rejects the voice table; distinct explicit null and absent slots affect fallback. Client resource data maps registered events to their sample names, separately from the server-side voice. Sounds are cleared and rebuilt at reload. Texture and geometry identifiers select resources; the audit uses only JSON and the omitted-file manifest for these assets. FaunaSoundLoader.java:27, FaunaSoundLoader.java:39, SoundConfig.java:12, FaunaSoundTable.java:14, fauna/sounds/nightfury.json:sounds, assets/bookofdragons/sounds.json:nightfury_idle. |

**Engine tags.** Damage tags collect arrows/tridents/mob projectiles/optional wind charge as shot, cactus/berries as spikes, and player/melee/sting/optional mace smash as strike. The hearing tag adds the engine call to vanilla warden-listenable events. The wind immunity tag excludes the engine attack particle from Living Wind's independent processing. data/faunaengine/tags/damage_type/shot.json:values, data/faunaengine/tags/damage_type/spikes.json:values, data/faunaengine/tags/damage_type/strike.json:values, data/faunaengine/tags/game_event/fauna_can_listen.json:values, data/livingwind/tags/particle_type/wind_immune.json:values.

**Platform boundary.** FAUNA supplies its own loader-neutral registration/events, packet contexts, menus, items, multipart access and chunk-ticket interfaces, together with concrete NeoForge adapters and 1.21 stack storage, attributes, mesh, effect, pack and save adapters. Reflective optional bridges cover EMF, Punchy, Sable moving sublevels/decks, wake handling, alternate camera APIs and Living Wind. The FAUNA metadata declares NeoForge and Minecraft as required. These interfaces describe portability work in the audited mod; Nublar can implement any selected mechanic in its own code. Services.java:20, NeoForgeNetwork.java:35, NeoForgeChunkTickets.java:21, ForeignModels.java:19, ForeignArms.java:38, SubLevels.java:52, SubLevelGrip.java:54, ForeignWakes.java:25, ForeignCameras.java:38, Winds.java:30, META-INF/neoforge.mods.toml:dependencies.faunaengine.

#### Pack folder index

Each row identifies a shipped JSON folder and a representative key. Counts are distinct files in the supplied extract. The rows for standard Minecraft formats describe the data surface; they do not imply that FAUNA has its own parser for those formats. The manifest-only assets were not unpacked.

| Mod / pack folder | Files | Editable input | Example |
|---|---:|---|---|
| bod/assets/bookofdragons | 3 | Book layout, sound-event bank and root presentation files | assets/bookofdragons/book_layout.json:arrows |
| bod/assets/bookofdragons/animation_bindings | 11 | Associate named controller states, animation layers and events with species | assets/bookofdragons/animation_bindings/deadly_nadder.json:extends |
| bod/assets/bookofdragons/animation_bindings/templates | 2 | Shared base bindings or template definitions | assets/bookofdragons/animation_bindings/templates/dragon.json:layers |
| bod/assets/bookofdragons/blockstates | 12 | Block state alternatives and multipart selection | assets/bookofdragons/blockstates/placeable_gronckle_scales.json:multipart |
| bod/assets/bookofdragons/book | 2 | Book habitat and species-page presentation | assets/bookofdragons/book/habitats.json:gronckle |
| bod/assets/bookofdragons/font | 2 | Font providers | assets/bookofdragons/font/hand_monogram.json:providers |
| bod/assets/bookofdragons/geo | 1 | Geometry resource selection and hierarchy | assets/bookofdragons/geo/player.geo.json:format_version |
| bod/assets/bookofdragons/lang | 7 | Localised display strings | assets/bookofdragons/lang/de_de.json:advancements.bookofdragons.dragon_hunter.description |
| bod/assets/bookofdragons/models/block | 46 | Block model parent, textures or geometry | assets/bookofdragons/models/block/placeable_gronckle_scales_1.json:render_type |
| bod/assets/bookofdragons/models/item | 86 | Item models or tag membership, according to folder | assets/bookofdragons/models/item/advancement_icon.json:parent |
| bod/assets/bookofdragons/nametags | 5 | Name-triggered skin choices | assets/bookofdragons/nametags/_template.json:stormfly |
| bod/assets/bookofdragons/particles | 3 | Sprite references or authored particle effect | assets/bookofdragons/particles/fury_charge.json:format_version |
| bod/assets/bookofdragons/rider_poses | 9 | Seat and mounted pose offsets, timing and blending | assets/bookofdragons/rider_poses/deadly_nadder.json:seat |
| bod/assets/bookofdragons/rigs | 8 | Bone chains, axial rig and render passes | assets/bookofdragons/rigs/fish_plush.json:passes |
| bod/assets/minecraft/atlases | 1 | Atlas source list | assets/minecraft/atlases/blocks.json:sources |
| bod/assets/xaerominimap/entity/icon/definition/bookofdragons | 10 | Minimap icon variants | assets/xaerominimap/entity/icon/definition/bookofdragons/deadlynadder.json:variants |
| bod/data/bookofdragons | 1 | Host spawn settings | data/bookofdragons/spawn_settings.json:enabled |
| bod/data/bookofdragons/advancement | 25 | Criteria, display and parent progression | data/bookofdragons/advancement/bad_omen.json:parent |
| bod/data/bookofdragons/advancement/recipes | 11 | Recipe unlock criteria and rewards | data/bookofdragons/advancement/recipes/ball_plush.json:parent |
| bod/data/bookofdragons/attacks | 11 | Ranged attack delivery and emissions | data/bookofdragons/attacks/flaming_drool.json:delivery |
| bod/data/bookofdragons/fauna | 3 | Mind, grip and physics sheets | data/bookofdragons/fauna/grip.json:default_density |
| bod/data/bookofdragons/fauna/genetics | 11 | Species genome and pool definitions | data/bookofdragons/fauna/genetics/_template.json:attributes |
| bod/data/bookofdragons/fauna/melee | 11 | Contact attacks | data/bookofdragons/fauna/melee/deadlynadder_bite.json:type |
| bod/data/bookofdragons/fauna/sounds | 10 | Species voice tables | data/bookofdragons/fauna/sounds/deadly_nadder.json:sounds |
| bod/data/bookofdragons/fauna/species | 11 | Brain profile and gameplay identity | data/bookofdragons/fauna/species/_template.json:habit |
| bod/data/bookofdragons/fauna/variants | 1 | Named presets | data/bookofdragons/fauna/variants/albino_fury.json:entity |
| bod/data/bookofdragons/fauna/wounds | 1 | Named part threshold and recovery | data/bookofdragons/fauna/wounds/nightfury.json:part |
| bod/data/bookofdragons/loot_table/blocks | 12 | Block drops | data/bookofdragons/loot_table/blocks/placeable_gronckle_scales.json:type |
| bod/data/bookofdragons/loot_table/chests | 5 | Structure chest loot | data/bookofdragons/loot_table/chests/boulder_roost.json:type |
| bod/data/bookofdragons/loot_table/entities | 10 | Entity drops | data/bookofdragons/loot_table/entities/deadlynadder.json:type |
| bod/data/bookofdragons/paint | 2 | Paint items, wash rules and persistence | data/bookofdragons/paint/glow_paint.json:items |
| bod/data/bookofdragons/plush | 5 | Default and alternate plush skins | data/bookofdragons/plush/fury_plush.json:default |
| bod/data/bookofdragons/recipe | 46 | Ingredients and results | data/bookofdragons/recipe/ball_plush.json:type |
| bod/data/bookofdragons/spawn | 10 | Wild population rules | data/bookofdragons/spawn/deadly_nadder.json:entity |
| bod/data/bookofdragons/tags/entity_type | 6 | Entity membership tags | data/bookofdragons/tags/entity_type/aquatic.json:replace |
| bod/data/bookofdragons/tags/item | 3 | Item models or tag membership, according to folder | data/bookofdragons/tags/item/brushes.json:replace |
| bod/data/bookofdragons/tags/worldgen/biome | 20 | Biome membership tags | data/bookofdragons/tags/worldgen/biome/badlands.json:replace |
| bod/data/bookofdragons/tags/worldgen/structure | 6 | Structure placement or tag membership | data/bookofdragons/tags/worldgen/structure/on_roost_maps.json:values |
| bod/data/bookofdragons/worldgen/processor_list | 6 | Worldgen block processing | data/bookofdragons/worldgen/processor_list/dragon_spawn.json:processors |
| bod/data/bookofdragons/worldgen/structure | 5 | Structure placement or tag membership | data/bookofdragons/worldgen/structure/roost_barrens.json:type |
| bod/data/bookofdragons/worldgen/structure_set | 5 | Weighted structure selection and placement | data/bookofdragons/worldgen/structure_set/roost_barrens.json:structures |
| bod/data/bookofdragons/worldgen/template_pool | 6 | Jigsaw element selection | data/bookofdragons/worldgen/template_pool/roost_barrens.json:name |
| bod/data/minecraft/tags/block/mineable | 1 | Mining tool membership | data/minecraft/tags/block/mineable/pickaxe.json:replace |
| bod/data/minecraft/tags/item | 1 | Item models or tag membership, according to folder | data/minecraft/tags/item/dyeable.json:replace |
| bod/data/minecraft/tags/point_of_interest_type | 1 | POI membership | data/minecraft/tags/point_of_interest_type/acquirable_job_site.json:values |
| bod/data/minecraft/worldgen/template_pool/village/desert | 1 | Inject village house pool entries | data/minecraft/worldgen/template_pool/village/desert/houses.json:name |
| bod/data/minecraft/worldgen/template_pool/village/plains | 1 | Inject village house pool entries | data/minecraft/worldgen/template_pool/village/plains/houses.json:name |
| bod/data/minecraft/worldgen/template_pool/village/savanna | 1 | Inject village house pool entries | data/minecraft/worldgen/template_pool/village/savanna/houses.json:name |
| bod/data/minecraft/worldgen/template_pool/village/snowy | 1 | Inject village house pool entries | data/minecraft/worldgen/template_pool/village/snowy/houses.json:name |
| bod/data/minecraft/worldgen/template_pool/village/taiga | 1 | Inject village house pool entries | data/minecraft/worldgen/template_pool/village/taiga/houses.json:name |
| fauna/assets/faunaengine/lang | 7 | Localised display strings | assets/faunaengine/lang/de_de.json:key.category.liberanimalium |
| fauna/assets/faunaengine/particles | 6 | Sprite references or authored particle effect | assets/faunaengine/particles/attack_particle.json:textures |
| fauna/assets/faunaengine/shaders/core | 10 | Client shader declarations | assets/faunaengine/shaders/core/fauna_cubes.json:blend |
| fauna/assets/minecraft/punchy/animations | 1 | Optional arm animation resource | assets/minecraft/punchy/animations/faunaengine.animation.json:format_version |
| fauna/data/faunaengine/tags/damage_type | 3 | Damage classification membership | data/faunaengine/tags/damage_type/shot.json:replace |
| fauna/data/faunaengine/tags/game_event | 1 | Hearing event membership | data/faunaengine/tags/game_event/fauna_can_listen.json:replace |
| fauna/data/livingwind/tags/particle_type | 1 | External wind exclusions | data/livingwind/tags/particle_type/wind_immune.json:replace |

#### Attack field defaults

Engine reader defaults, including options that no shipped dragon selects. Absent optional fields remain absent. Ticks are simulation ticks, distances and offsets are in blocks, timeouts ending in seconds use seconds. A scale, fraction, relative weight or probability is dimensionless. Each entry cites the reader for its declared bounds.

| Record | Required fields | Optional fields and defaults | Source |
|---|---|---|---|
| AttackDefinition | delivery | collision 2 HP, zero fire and zero pierce · emitters empty list · impact empty list · muzzle default tongue anchor · light absent · reach absent | AttackDefinition.java:20 |
| CollisionConfig | — | damage 2.0 · fire_seconds 0 · pierce 0 | CollisionConfig.java:9 |
| PaletteLUT.ColorBand | color | alpha 1.0 | PaletteLUT.java:13 |
| BurstDelivery | — | rounds 3 · round_interval_ticks 4 · cooldown_ticks 50 | BurstDelivery.java:9 |
| ChargedDelivery | — | charge_time_ticks 40 · min_scale 0.15 · max_scale 1.0 · cooldown_ticks 60 | ChargedDelivery.java:9 |
| FuelConfig | — | max 100 · drain_per_tick 1.0 · regen_per_sec 20.0 · recharge_ticks 100 | FuelConfig.java:10 |
| InstantDelivery | — | cooldown_ticks 20 | InstantDelivery.java:8 |
| StreamDelivery | — | windup_ticks 10 · max_duration_ticks 200 · fire_rate 2 · cooldown_ticks 40 · fuel default | StreamDelivery.java:9 |
| EmissionConfig | — | shape point · radius 0.5 · spread 0.0, 0.0, 0.0 · count 1 · rate_ticks 1 · direction forward · flare 0.0 · axis fire | EmissionConfig.java:19 |
| EmitterSim | — | speed 1.0 · lifetime_ticks 60 · grow_in_ticks 0 · initial_temperature 1.0 · cooling_rate 0.05 · cooling_shrink off · flicker 0.0 · movement empty list · collide off | EmitterSim.java:22 |
| ExplosionImpact | — | min_power 0.0 · max_power 0.0 · breaks_blocks off · sets_fire off · speed_gain 0.0 · airburst absent | ExplosionImpact.java:13 |
| ExplosionImpact.Airburst | min_distance, max_distance | — | ExplosionImpact.java:48 |
| SlideImpact | — | bounciness 0.35 · friction 0.88 · max_bounces 3 · lifetime_ticks 60 · fade_rate 0.025 · sets_fire off | SlideImpact.java:10 |
| LightConfig | — | level 15 [1, 15] · source on · projectile on · every_ticks 2 [1, 20] · ttl_ticks 4 [1, 40] · spacing 2.0 · max_points 8 [1, 64] · impact_level 0 [0, 15] · impact_ttl_ticks 20 [1, 100] | LightConfig.java:11 |
| MuzzleConfig | — | bone tongue · offset 0.0, 0.0, 0.0 · glow_texture absent · glow_alpha 1.0 · glow absent | MuzzleConfig.java:15 |
| MuzzleConfig.Glow | palette | size 0.2, 0.8 | MuzzleConfig.java:47 |
| ProjectileEmitter | — | emission single point, radius zero · sim default emitter simulation · render built-in projectile appearance | ProjectileEmitter.java:14 |
| BeamRender | — | inner_color 255, 255, 255 · outer_color 200, 200, 255 | BeamRender.java:10 |
| BillboardRender | texture | frames 1 · frame_ticks 0 · blend alpha · size 0.5, 0.0 · spin off · curves none · flat off · emissive on · emissive_until 1.0 · shader_alpha 1.0 | BillboardRender.java:23 |
| CubeRender | — | size default size · color default color · alpha 1.0 · elongation default elongation · pulse_color off · end_color default end color · blend additive | CubeRender.java:15 |
| CurveSet | — | size absent · alpha absent | CurveSet.java:14 |
| ModelRender | model, texture | frames 1 · frame_ticks 2 · size 1.0, 1.0 · blend emissive · roll_speed 0.0 | ModelRender.java:16 |
| PixelQuadRender | — | blend additive · size 0.25, 0.0 · palette absent · spin on · snap 0 · curves none · emissive on · shader_alpha 1.0 | PixelQuadRender.java:14 |
| VisualEmitter | render | anchor source · phase fire · charge_scale no charge scaling · emission single point, radius zero · sim default emitter simulation · min_power 0.0 | VisualEmitter.java:15 |
| VisualEmitter.ChargeScale | — | count off · size off | VisualEmitter.java:63 |
| BuoyancyMod | — | amount 0.02 | BuoyancyMod.java:11 |
| DragMod | — | factor 0.98 | DragMod.java:11 |
| GravityMod | — | amount 0.04 | GravityMod.java:11 |
| RingMod | — | radius 1.0 · speed 1.0 | RingMod.java:11 |
| TurbulenceMod | — | amount 0.03 · noise_scale 0.5 | TurbulenceMod.java:13 |
| VortexMod | — | radius 1.0 · speed 1.0 | VortexMod.java:12 |
| WindMod | — | carry 1.0 | WindMod.java:12 |
| MeleeAttackDefinition | — | windup_ticks 8 · active_ticks 4 · recovery_ticks 10 · cooldown_ticks 40 · damage_multiplier 1.0 · knockback 0.5 · reach 2.5 · hitbox_angle_degrees 90.0 · stamina_cost 5.0 · attack_animation absent · swing_sound absent · hit_sound absent · on_hit absent · damage absent · charges absent | MeleeAttackDefinition.java:27 |
| MeleeAttackDefinition.Charges | count, recharge_ticks | — | MeleeAttackDefinition.java:49 |
| MeleeAttackDefinition.OnHit | effect, duration_ticks | amplifier 0 · chance 1.0 · stacks 1 | MeleeAttackDefinition.java:59 |

#### Engine thresholds independent of species files

Declared constants from the listed subsystems. Where a host profile supplies a different value, the gameplay discussion and species tables give the effective BoD setting. Ranges, counts, ticks, block distances and input fractions follow the field labels. These declarations include defaults compiled into their callers.

- SpawnTuning — period_ticks 600 · roostless_cap 30 · roostless_radius 512.0 · per_extra_player 4 · density_cap 10 · density_radius 128.0 · species_share 0.35 · abundance_region 512 · abundance_days 3.0 · abundance_floor 0.0 · tide_floor 0.4 · abundance_low 0.3 · abundance_high 0.7 · despawn_safe_radius 64.0 · despawn_unwatched_ticks 6000 · despawn_chance 5.0E-4 · min_life_ticks 600 · chunk_reach 8 · min_player_distance 24.0 · sight_margin 8.0 · home_radius 64.0 · lived_ticks 36000 · dwell_step_ticks 100 · dwell_half_life_ticks 168000 · dwell_trace_ticks 600.0 · dwell_flush_ticks 6000 · view_half_angle 70.0 · view_range 128.0 · air_height_min 16 · air_height_max 48 · beacon_reach 64 · fit_reach 2 · group_tries 3 · group_hops 4 · scan_reach 8 · cave_floors_tried 4 · cave_floor_reach 16 · cave_min_depth 12 · cave_fill_limit 512 · log_size 20. SpawnTuning.java:4.
- RoostTuning — heartbeat_ticks 200 · search_ticks 20 · claim_reach 8 · candidates 4 · stale_ticks 24000 · conquest_window_ticks 1200 · extra_slots 1 · max_blocks 9. RoostTuning.java:4.
- PetTuning — hold_ticks 10 · stroke_ticks 60 · hand_ticks 4 · reach 6.0 · hand_range 32.0 · mark_ticks 10 · look_margin 0.5 · lock_ease_per_second 8.0. PetTuning.java:4.
- QteTuning — tap_assist_period 2 · tame_tap_impulse 0.13 · tame_inner_radius 0.35 · tame_fill_fast 0.006666667 · tame_fill_slow 0.0026666666 · tame_soul_drain 0.0026666666 · tame_rim_drain 0.0053333333 · tame_skew_mash_count 5 · tame_skew_pull 0.15 · tame_skew_drain_multiple 4.0 · tame_skew_recover_ticks 4 · tame_drum_per_tick 0.043333333 · tame_shove_ceiling 0.025490195 · tame_shove_mild 0.0063725486 · tame_shove_fierce 0.012745097 · tame_reroll_mild 16 · tame_reroll_fierce 6 · tame_skew_fierceness_floor 0.33333334 · tame_skew_gap_mild 120 · tame_skew_gap_fierce 40 · tame_jitter_mild 0.008666667 · tame_jitter_fierce 0.043333333 · tame_assist_ease 0.5. QteTuning.java:6.
- FaunaStaminaSystem — default_max_stamina 100.0 · default_regen_rate 0.5 · regen_pause_ticks 40 · regen_pause_on_empty 200 · cost_boost_per_tick 0.5 · cost_brake_per_tick 0.3 · cost_strafe_per_tick 0.3 · cost_takeoff 8.0 · cost_throttle_accel_per_tick 0.1 · cost_breath_per_tick 1.4 · cost_projectile 10.0 · cost_secondary_ability 15.0. FaunaStaminaSystem.java:12.
- FaunaNeedsSystem — max_hunger 100 · max_saturation 100.0 · spawn_food_level 70 · exhaustion_threshold 4.0 · regen_tick_interval 40 · exhaustion_sprint_per_meter 0.1 · exhaustion_swim_per_meter 0.01 · exhaustion_walk_per_meter 0.005 · exhaustion_jump 0.05 · exhaustion_sprint_jump 0.2 · exhaustion_attack 0.1 · exhaustion_heal_per_hp 6.0 · exhaustion_fly_per_meter 0.04 · exhaustion_breath_attack 0.15 · exhaustion_projectile_attack 2.0 · exhaustion_flight_powered_per_tick 0.02 · exhaustion_flight_boosting_per_tick 0.05 · exhaustion_ability_toggle_per_tick 0.04 · exhaustion_ability_low 1.0 · exhaustion_ability_medium 2.0 · exhaustion_ability_high 4.0. FaunaNeedsSystem.java:21.
- CombatReach — melee_reach_base 2.5 · melee_reach_scale 1.3 · try_share 0.8 · melee_reach 3.25. CombatReach.java:17.
- OmniMeleeAttackHandler — phase_idle 0 · phase_windup 1 · phase_active 2 · phase_recovery 3 · play_knockback 2.5 · play_knockback_min 0.8 · play_knockback_max 1.6 · default_cooldown_ticks 40 · max_bitten 2. OmniMeleeAttackHandler.java:33.
- OmniAttackHandler — firing_window_ticks 20. OmniAttackHandler.java:45.
- IncapacitationComponent — down_threshold_pct 0.15 · recovery_threshold_pct 0.35 · stage_ticks_base 24000 · stage_ticks_incap_bonus 12000 · refusal_told_every_ticks 40. IncapacitationComponent.java:23.
- TameCircleQte — dead_zone 0.5 · start_radius 0.3 · out_bias 0.7. TameCircleQte.java:12.
- ArrowSequenceQte — press 0.5 · no_mistake 1000. ArrowSequenceQte.java:11.
- VoiceGate — gap_ticks 20. VoiceGate.java:7.
- LightScribe — capacity_per_level 256. LightScribe.java:27.
- GeneticsTextureCache — max_cache_size 64. GeneticsTextureCache.java:26.
- MoveTuning — air_ground_penalty 1.25 · hazard_air_margin 2.0 · takeoff_cost 8.0 · land_cost 8.0 · sky_clearance_steps 4 · cruise_ceiling_multiple 2 · water_enter_cost 4.0 · water_exit_cost 4.0 · splash_down_cost 6.0 · climb_on_cost 5.0 · climb_off_cost 5.0 · node_cap 5000 · snapshot_pad 24 · min_range 64.0 · detour_factor 2.5 · unsupported_centre_malus 2.5 · min_segment 5.0 · max_segments 6 · arrival_margin 0.5 · air_lattice_min_spacing 2 · aerial_arrival_fraction 0.6 · surface_arrival_margin 2.0 · step_down_tolerance 2.0 · lookahead_arrivals 2.0 · sharp_corner_dot 0.35 · straight_segment_dot 0.85 · los_ray_elevation 0.5 · solve_budget_ticks 60 · stuck_window_ticks 80 · stuck_min_displacement 2.5 · stuck_replans 2 · flare_height 3.0 · flare_runway 2.5 · closed_goal_ticks 40 · closed_goal_slop 4 · door_lookahead_nodes 4 · door_thread_blocks 3.0 · door_thread_lateral 1.0 · door_line_tolerance 0.05 · hop_reach 1.0 · invalidate_range 8.0 · ground_break_budget_ticks 40 · landing_attempts 3. MoveTuning.java:7.

### Shipped species and tuning values

These are authored values. Parser fallbacks and the systems that actually consume them are described above. A dash means the file omits the key. Weights are relative weights, and a probability is given as a fraction unless otherwise labelled.

#### Individual aptitude ranges

| Species | CON | ATH | AGI | PRW | POT | VIG | Art version | Source |
|---|---|---|---|---|---|---|---|---|
| _template | 40–60 | 40–60 | 40–60 | 40–60 | 40–60 | 40–60 | 1 | fauna/genetics/_template.json:attributes, fauna/genetics/_template.json:art_version |
| deadly_nadder | 40–60 | 50–70 | 70–90 | 70–90 | 60–80 | 40–60 | 2 | fauna/genetics/deadly_nadder.json:attributes, fauna/genetics/deadly_nadder.json:art_version |
| gronckle | 80–100 | 20–40 | 80–100 | 50–70 | 20–40 | 20–40 | 2 | fauna/genetics/gronckle.json:attributes, fauna/genetics/gronckle.json:art_version |
| hideous_zippleback | 50–70 | 35–55 | 55–75 | 20–40 | 60–80 | 50–70 | 2 | fauna/genetics/hideous_zippleback.json:attributes, fauna/genetics/hideous_zippleback.json:art_version |
| hobgobbler | 38–58 | 0–12 | 5–27 | 0–10 | 20–45 | 25–53 | 2 | fauna/genetics/hobgobbler.json:attributes, fauna/genetics/hobgobbler.json:art_version |
| monstrous_nightmare | 75–95 | 55–75 | 35–55 | 70–90 | 70–90 | 50–70 | 2 | fauna/genetics/monstrous_nightmare.json:attributes, fauna/genetics/monstrous_nightmare.json:art_version |
| nightfury | 20–40 | 70–90 | 45–65 | 30–50 | 80–100 | 30–50 | 2 | fauna/genetics/nightfury.json:attributes, fauna/genetics/nightfury.json:art_version |
| skrill | 30–50 | 70–90 | 30–50 | 65–95 | 70–90 | 60–80 | 1 | fauna/genetics/skrill.json:attributes, fauna/genetics/skrill.json:art_version |
| speed_stinger | 15–35 | 70–90 | 65–85 | 40–60 | 0–0 | 50–70 | 1 | fauna/genetics/speed_stinger.json:attributes, fauna/genetics/speed_stinger.json:art_version |
| terrible_terror | 15–25 | 35–55 | 60–80 | 20–40 | 50–70 | 70–90 | 2 | fauna/genetics/terrible_terror.json:attributes, fauna/genetics/terrible_terror.json:art_version |
| whispering_death | 35–60 | 10–60 | 60–65 | 75–90 | 60–80 | 45–65 | 2 | fauna/genetics/whispering_death.json:attributes, fauna/genetics/whispering_death.json:art_version |

#### Species phenotype, temperament and interactions

The following records connect each profile to its meals, abilities, care options and social parameters. Personality is drawn independently from the UUID inside the species bands; bravery, energy and sympathy feed the other trait calculations. The engine can use normalized aptitudes as named mind-curve drivers, but none of these ten profiles or the shipped mind file specifies a stat driver. Temper.java:15, Temper.java:30, FaunaMind.java:349, FaunaTicker.java:79, MindSheet.java:82, MindSheet.java:225.

**_template** (example, skipped)

- Body — weight MEDIUM, plan FALCON, scale 1.0, immune fire on, lava off, spikes on. fauna/species/_template.json:body.
- Identity — class STRIKE, attack_id bookofdragons:standard_flame, melee bookofdragons:nightfury_bite, melee_reserved empty, meal_health 10, favorite_food minecraft:salmon, special_food minecraft:tropical_fish, disliked_food minecraft:pufferfish, hoard_item empty. fauna/species/_template.json:identity.
- Taming — matrix act:groom LIKES, stages check MEAL / check TOUCH, item #bookofdragons:brushes, hold_ticks 60, crouched off / check MOUNT. fauna/species/_template.json:taming.
- Channel — id brush_teeth, match type holding_tag, tag bookofdragons:brushes, points 40, cooldown 200. fauna/species/_template.json:channel.
- Roosts — on. fauna/species/_template.json:roosts.
- Habit — active DAY. fauna/species/_template.json:habit.
- Traits — aggression 0.0 / 1.0, bravery 0.0 / 1.0, dominance 0.0 / 1.0, energy 0.0 / 1.0, nervousness 0.0 / 1.0, sympathy 0.0 / 1.0. fauna/species/_template.json:traits.
- Social — trackerCapacity 6, forgetTicks 1200, territoryRadius 32.0. fauna/species/_template.json:social.

**deadly_nadder**

- Body — weight MEDIUM, plan SPARROW, immune fire on, lava off, spikes on. fauna/species/deadly_nadder.json:body.
- Identity — class TRACKER, attack_id bookofdragons:precise_beam, melee bookofdragons:deadlynadder_bite, meal_health 10, favorite_food minecraft:chicken, special_food minecraft:tropical_fish, disliked_food minecraft:spider_eye. fauna/species/deadly_nadder.json:identity.
- Taming — stages check APPROACH / check FOLLOW / check TOUCH / check MEAL / check REST / check WALK / check MOUNT. fauna/species/deadly_nadder.json:taming.
- Roosts — on. fauna/species/deadly_nadder.json:roosts.
- Habit — active DAY. fauna/species/deadly_nadder.json:habit.
- Traits — aggression 0.1 / 0.45, bravery 0.4 / 0.75, dominance 0.55 / 0.95, energy 0.55 / 0.95, nervousness 0.4 / 0.8, sympathy 0.55 / 0.95. fauna/species/deadly_nadder.json:traits.
- Social — trackerCapacity 12, forgetTicks 12000, territoryRadius 17.0, territorial on. fauna/species/deadly_nadder.json:social.

**gronckle**

- Body — weight HEAVY, plan HUMMINGBIRD, immune fire on, lava off, spikes on. fauna/species/gronckle.json:body.
- Identity — class BOULDER, attack_id bookofdragons:magmaball, melee bookofdragons:gronckle_bite, meal_health 10, favorite_food minecraft:mutton, special_food minecraft:gold_ore, disliked_food minecraft:pufferfish, hoard_item minecraft:raw_iron / minecraft:iron_ore / minecraft:cobblestone. fauna/species/gronckle.json:identity.
- Taming — matrix act:groom LIKES, act:live_prey DISLIKES, stages check TOUCH / check MEAL / check REST / check WALK / check GIFT / check MOUNT. fauna/species/gronckle.json:taming.
- Roosts — on. fauna/species/gronckle.json:roosts.
- Habit — active DAY. fauna/species/gronckle.json:habit.
- Traits — aggression 0.05 / 0.3, bravery 0.5 / 0.85, dominance 0.2 / 0.55, energy 0.5 / 0.65, nervousness 0.1 / 0.4, sympathy 0.6 / 0.95. fauna/species/gronckle.json:traits.
- Social — trackerCapacity 8, forgetTicks 2400, territoryRadius 20.0, territorial off. fauna/species/gronckle.json:social.

**hideous_zippleback**

- Body — weight HEAVY, plan CONDOR, immune fire on, lava off, spikes on. fauna/species/hideous_zippleback.json:body.
- Identity — class MYSTERY, attack_id bookofdragons:gas_breath, melee bookofdragons:hideouszippleback_bite, meal_health 10, favorite_food minecraft:salmon, special_food minecraft:pufferfish, disliked_food minecraft:rotten_flesh. fauna/species/hideous_zippleback.json:identity.
- Taming — matrix act:groom LIKES, stages check APPROACH / check TOUCH / check FOLLOW / check MEAL / check REST / check WALK / check MOUNT. fauna/species/hideous_zippleback.json:taming.
- Roosts — on. fauna/species/hideous_zippleback.json:roosts.
- Habit — active NIGHT. fauna/species/hideous_zippleback.json:habit.
- Traits — aggression 0.3 / 0.6, bravery 0.4 / 0.75, dominance 0.3 / 0.7, energy 0.55 / 0.9, nervousness 0.3 / 0.65, sympathy 0.5 / 0.85. fauna/species/hideous_zippleback.json:traits.
- Social — trackerCapacity 8, forgetTicks 3600, territoryRadius 28.0, territorial off. fauna/species/hideous_zippleback.json:social.

**hobgobbler**

- Body — weight FEATHER, plan HUMMINGBIRD, immune fire on, lava off, spikes on. fauna/species/hobgobbler.json:body.
- Identity — class MYSTERY, attack_id bookofdragons:flaming_drool, melee bookofdragons:hobgobbler_bite, meal_health 10, favorite_food minecraft:cooked_chicken, special_food minecraft:cod, disliked_food minecraft:pufferfish. fauna/species/hobgobbler.json:identity.
- Taming — matrix act:groom LIKES, act:live_prey LIKES, stages check TOUCH / check FOLLOW / check MEAL / check HUNT / check REST / check WALK / check HUNT_TOGETHER. fauna/species/hobgobbler.json:taming.
- Habit — active DAY. fauna/species/hobgobbler.json:habit.
- Traits — aggression 0.05 / 0.3, bravery 0.05 / 0.3, dominance 0.02 / 0.2, energy 0.75 / 1.0, nervousness 0.6 / 0.95, sympathy 0.5 / 0.9. fauna/species/hobgobbler.json:traits.
- Social — trackerCapacity 16, forgetTicks 900, territoryRadius 6.0, territorial off. fauna/species/hobgobbler.json:social.
- No roost opt-in in this species file. SpeciesProfiles.java:69, fauna/species/hobgobbler.json:habit.

**monstrous_nightmare**

- Body — weight HEAVY, plan CONDOR, immune fire on, lava off, spikes on. fauna/species/monstrous_nightmare.json:body.
- Identity — class STOKER, attack_id bookofdragons:standard_flame, melee bookofdragons:monstrousnightmare_bite, meal_health 10, favorite_food minecraft:beef, special_food minecraft:tropical_fish, disliked_food minecraft:rotten_flesh, hoard_item minecraft:coal / minecraft:charcoal / minecraft:blaze_rod. fauna/species/monstrous_nightmare.json:identity.
- Taming — matrix act:live_prey LIKES, act:groom HATES, stages check APPROACH / check DEFEND / check SPAR / check HUNT / check MEAL / check REST / check WALK / check HUNT_TOGETHER / check GIFT / check MOUNT. fauna/species/monstrous_nightmare.json:taming.
- Roosts — on. fauna/species/monstrous_nightmare.json:roosts.
- Habit — active DAY. fauna/species/monstrous_nightmare.json:habit.
- Traits — aggression 0.7 / 1.0, bravery 0.1 / 0.45, dominance 0.6 / 0.95, energy 0.5 / 0.75, nervousness 0.55 / 0.95, sympathy 0.0 / 0.25. fauna/species/monstrous_nightmare.json:traits.
- Social — trackerCapacity 8, forgetTicks 12000, territoryRadius 45.0, territorial on, bonds 1. fauna/species/monstrous_nightmare.json:social.

**nightfury**

- Body — weight MEDIUM, plan FALCON, immune fire on, lava off, spikes on. fauna/species/nightfury.json:body.
- Identity — class STRIKE, attack_id bookofdragons:fury_bolt, melee bookofdragons:nightfury_bite, meal_health 10, favorite_food minecraft:salmon, special_food minecraft:tropical_fish, disliked_food minecraft:pufferfish, hoard_item minecraft:amethyst_shard / minecraft:echo_shard. fauna/species/nightfury.json:identity.
- Taming — matrix act:live_prey DISLIKES, stages check APPROACH / check DEFEND / check FOLLOW / check TOUCH / check MEAL / check REST / check WALK / check GIFT / check MOUNT. fauna/species/nightfury.json:taming.
- Roosts — on. fauna/species/nightfury.json:roosts.
- Habit — active NIGHT. fauna/species/nightfury.json:habit.
- Traits — aggression 0.35 / 0.65, bravery 0.55 / 0.95, dominance 0.5 / 0.95, energy 0.5 / 0.9, nervousness 0.15 / 0.6, sympathy 0.15 / 0.55. fauna/species/nightfury.json:traits.
- Social — trackerCapacity 20, forgetTicks 6000, territoryRadius 40.0, bonds 1. fauna/species/nightfury.json:social.

**skrill**

- Body — weight MEDIUM, plan FALCON, immune fire on, lava off, spikes on. fauna/species/skrill.json:body.
- Identity — class STRIKE, attack_id bookofdragons:lightning_beam, melee bookofdragons:skrill_bite, meal_health 10, favorite_food minecraft:mutton, special_food minecraft:tropical_fish, disliked_food minecraft:pufferfish, hoard_item minecraft:iron_ingot / minecraft:copper_ingot / minecraft:lightning_rod. fauna/species/skrill.json:identity.
- Taming — matrix act:groom HATES, act:live_prey LIKES, stages check APPROACH / check DEFEND / check SPAR / check HUNT / check MEAL / check REST / check WALK / check HUNT_TOGETHER / check GIFT / check MOUNT. fauna/species/skrill.json:taming.
- Roosts — on. fauna/species/skrill.json:roosts.
- Habit — active DAY. fauna/species/skrill.json:habit.
- Traits — aggression 0.6 / 0.9, bravery 0.6 / 0.95, dominance 0.6 / 0.95, energy 0.65 / 1.0, nervousness 0.3 / 0.65, sympathy 0.0 / 0.25. fauna/species/skrill.json:traits.
- Social — trackerCapacity 6, forgetTicks 6000, territoryRadius 48.0, territorial on. fauna/species/skrill.json:social.

**speed_stinger**

- Body — weight LIGHT, plan SPARROW, immune fire on, lava off, spikes on. fauna/species/speed_stinger.json:body.
- Identity — class SHARP, attack_id bookofdragons:melee_only, melee bookofdragons:speed_stinger_sting / bookofdragons:speed_stinger_bite, melee_reserved bookofdragons:speed_stinger_sting, meal_health 10, favorite_food minecraft:salmon, special_food minecraft:cod, disliked_food minecraft:rotten_flesh. fauna/species/speed_stinger.json:identity.
- Taming — matrix act:live_prey LIKES, act:groom DISLIKES, stages check APPROACH / check SPAR / check FOLLOW / check HUNT / check MEAL / check REST / check WALK / check HUNT_TOGETHER. fauna/species/speed_stinger.json:taming.
- Habit — active NIGHT. fauna/species/speed_stinger.json:habit.
- Traits — aggression 0.55 / 0.9, bravery 0.45 / 0.8, dominance 0.35 / 0.75, energy 0.7 / 1.0, nervousness 0.2 / 0.55, sympathy 0.6 / 0.9. fauna/species/speed_stinger.json:traits.
- Social — trackerCapacity 12, forgetTicks 3600, territoryRadius 36.0, territorial on. fauna/species/speed_stinger.json:social.
- No roost opt-in in this species file. SpeciesProfiles.java:69, fauna/species/speed_stinger.json:habit.

**terrible_terror**

- Body — weight FEATHER, plan HUMMINGBIRD, immune fire on, lava off, spikes on. fauna/species/terrible_terror.json:body.
- Identity — class STOKER, attack_id bookofdragons:terror_flame, hoard_item minecraft:gold_nugget / minecraft:iron_nugget / minecraft:emerald / minecraft:amethyst_shard / minecraft:feather, melee bookofdragons:terrible_terror_bite, meal_health 10, favorite_food minecraft:cod, special_food minecraft:salmon, disliked_food minecraft:spider_eye. fauna/species/terrible_terror.json:identity.
- Taming — matrix act:groom LIKES, act:live_prey DISLIKES, stages check APPROACH / check TOUCH / check FOLLOW / check MEAL / check REST / check WALK. fauna/species/terrible_terror.json:taming.
- Habit — active DAY. fauna/species/terrible_terror.json:habit.
- Traits — aggression 0.3 / 0.6, bravery 0.3 / 0.65, dominance 0.05 / 0.35, energy 0.7 / 1.0, nervousness 0.3 / 0.65, sympathy 0.55 / 0.9. fauna/species/terrible_terror.json:traits.
- Social — trackerCapacity 12, forgetTicks 1200, territoryRadius 8.0, territorial off. fauna/species/terrible_terror.json:social.
- No roost opt-in in this species file. SpeciesProfiles.java:69, fauna/species/terrible_terror.json:habit.

**whispering_death**

- Body — weight HEAVY, plan LOONG, immune fire on, lava off, spikes on. fauna/species/whispering_death.json:body.
- Identity — class BOULDER, attack_id bookofdragons:whispering_fire, melee bookofdragons:whisperingdeath_bite, meal_health 10, favorite_food minecraft:mutton, special_food minecraft:rabbit, disliked_food minecraft:pufferfish, hoard_item minecraft:bone / minecraft:flint. fauna/species/whispering_death.json:identity.
- Taming — matrix act:live_prey LIKES, stages check APPROACH / check SPAR / check TOUCH, item #bookofdragons:brushes / check HUNT / check MEAL / check REST / check WALK / check HUNT_TOGETHER / check GIFT / check MOUNT. fauna/species/whispering_death.json:taming.
- Channel — id brush_teeth, match type holding_tag, tag bookofdragons:brushes, points 40, cooldown 200. fauna/species/whispering_death.json:channel.
- Roosts — on. fauna/species/whispering_death.json:roosts.
- Habit — active NIGHT. fauna/species/whispering_death.json:habit.
- Traits — aggression 0.6 / 0.95, bravery 0.55 / 0.9, dominance 0.5 / 0.9, energy 0.5 / 0.8, nervousness 0.15 / 0.5, sympathy 0.0 / 0.3. fauna/species/whispering_death.json:traits.
- Social — trackerCapacity 8, forgetTicks 9000, territoryRadius 40.0, territorial on. fauna/species/whispering_death.json:social.

#### Gene pool mappings

Within a species, each named pool below groups loci with identical choices, preserving duplicate weights. C/U/R/V mean common, uncommon, rare and very rare. Each pool entry is an asset identifier; ×n denotes repeated entries. Fields in the locus table give authored tier weights in C/U/R/V order, explicit expression/channel counts, and colour linkage group. “Auto” denotes an omitted count. Taxonomy entries are grouped by their common coordinate tuple. SpeciesGeneticsJsonLoader.java:174, SpeciesGeneticsJsonLoader.java:198, SpeciesGeneticsJsonLoader.java:284, PaletteCoord.java:23.

##### _template

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/_template.json:mutation.
Link rule weights — empty. fauna/genetics/_template.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.b |
| r | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.r |
| y | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.y |
| n | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.n |
| e | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.e |
| g | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.g |
| j | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.j |
| a | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.a |
| i | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.i |
| z | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.z |
| v | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.v |
| c | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/_template.json:color_loci.c |
| d | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.d |
| u | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.u |
| p | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.p |
| w | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.w |
| x | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.x |
| f | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.f |
| l | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.l |
| s | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.s |
| h | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.h |
| k | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.k |
| q | 1 | 40/30/20/10 | 1/auto | — | fauna/genetics/_template.json:structure_loci.q |

- Pool 1 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/_template.json:color_loci.b.pool.entries.

No palette coordinates. fauna/genetics/_template.json:palette_taxonomy.

##### deadly_nadder

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/deadly_nadder.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/deadly_nadder.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | body | fauna/genetics/deadly_nadder.json:color_loci.b |
| r | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/deadly_nadder.json:color_loci.r |
| y | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/deadly_nadder.json:color_loci.y |
| n | 1 | 40/45/20/10 | auto/auto | gradient | fauna/genetics/deadly_nadder.json:color_loci.n |
| e | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/deadly_nadder.json:color_loci.e |
| g | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/deadly_nadder.json:color_loci.g |
| j | 4 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/deadly_nadder.json:color_loci.j |
| a | 5 | 40/30/20/10 | auto/auto | — | fauna/genetics/deadly_nadder.json:color_loci.a |
| i | 6 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/deadly_nadder.json:color_loci.i |
| z | 5 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/deadly_nadder.json:color_loci.z |
| v | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/deadly_nadder.json:color_loci.v |
| d | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.d |
| u | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.u |
| p | 8 | 40/30/20/10 | 1/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.p |
| w | 9 | 17/48/25/10 | 2/2 | — | fauna/genetics/deadly_nadder.json:structure_loci.w |
| x | 10 | 40/30/20/10 | 1/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.x |
| f | 11 | 40/30/20/10 | 2/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.f |
| l | 12 | 40/30/20/10 | 1/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.l |
| s | 2 | 40/30/20/10 | 1/2 | — | fauna/genetics/deadly_nadder.json:structure_loci.s |
| h | 13 | 35/50/20/10 | 2/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.h |
| k | 14 | 40/30/20/10 | 2/auto | — | fauna/genetics/deadly_nadder.json:structure_loci.k |

- Pool 1 — C cornflower, deep_lavender, kelp, mauve, mulberry, periwinkle, russet, seafoam, sky, umber · U deep_aqua, deep_teal, eggplant, ember, morning, salmon, sunflower, wine · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.b.pool.entries.
- Pool 2 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.r.pool.entries.
- Pool 3 — C alabaster, ivory, pearl, sandy · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.y.pool.entries.
- Pool 4 — C cornflower, deep_aqua, deep_lavender, deep_teal, eggplant, ember, kelp, mauve, morning, mulberry, periwinkle, russet, seafoam, sky, sunflower, umber · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.j.pool.entries.
- Pool 5 — C cornflower, deep_aqua, deep_lavender, deep_teal, eggplant, ember, kelp, mauve, morning, mulberry, periwinkle, russet, seafoam, sky, sunflower, umber · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.a.pool.entries.
- Pool 6 — C cornflower, deep_lavender, ember, kelp, mauve, morning, mulberry, periwinkle, russet, seafoam, sky, sunflower, umber · U deep_aqua, deep_teal, eggplant · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:color_loci.i.pool.entries.
- Pool 7 — C underbelly_lower, underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.u.pool.entries.
- Pool 8 — C tail_banded, tail_stripes_simple, tail_stripes_slanted · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.p.pool.entries.
- Pool 9 — C blank · U w_spots_flattened, w_spots_simple · R w_marbled, w_toxin_splotches · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.w.pool.entries.
- Pool 10 — C underwing_standard · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.x.pool.entries.
- Pool 11 — C crest_fade, eye_fade, eyes_and_nose, snout_fade · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.f.pool.entries.
- Pool 12 — C leg_fade_simple, leg_stripes_front · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.l.pool.entries.
- Pool 13 — C blank · U g_covered, head_neck_gradient, tail_gradient_back, tail_gradient_end · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.h.pool.entries.
- Pool 14 — C blank, wg_gradient_lower, wg_gradient_upper · U ∅ · R ∅ · V ∅. fauna/genetics/deadly_nadder.json:structure_loci.k.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/deadly_nadder.json:palette_taxonomy.

- primary blue, sat 3, temp 3, light -1 — deep_aqua.
- primary blue, sat 4, temp 2, light 4 — sky.
- primary blue, sat 4, temp 5, light 4 — seafoam.
- primary blue, sat 4, temp 5, light 6 — cornflower.
- primary green, sat 4, temp -5, light 4 — kelp.
- primary orange, sat -3, temp 1, light 3 — russet.
- primary purple, sat -2, temp 4, light 3 — mauve.
- primary purple, sat 1, temp -4, light -2 — eggplant.
- primary purple, sat 4, temp 2, light 4 — mulberry.
- primary purple, sat 4, temp 5, light 6 — periwinkle.
- primary purple, sat 8, temp 2, light 2 — deep_lavender.
- primary red, sat -3, temp -2, light 3 — umber.
- primary red, sat 3, temp -3, light 3 — salmon, wine.
- primary yellow, sat 1, temp 2, light 4 — morning.
- primary yellow, sat 4, temp 2, light 4 — ember, sunflower.

##### gronckle

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/gronckle.json:mutation.
Link rule weights — empty. fauna/genetics/gronckle.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | body | fauna/genetics/gronckle.json:color_loci.b |
| r | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/gronckle.json:color_loci.r |
| y | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/gronckle.json:color_loci.y |
| n | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/gronckle.json:color_loci.n |
| e | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/gronckle.json:color_loci.e |
| g | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/gronckle.json:color_loci.g |
| j | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/gronckle.json:color_loci.j |
| a | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/gronckle.json:color_loci.a |
| i | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/gronckle.json:color_loci.i |
| z | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/gronckle.json:color_loci.z |
| v | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/gronckle.json:color_loci.v |
| c | 1 | 40/30/20/10 | auto/auto | — | fauna/genetics/gronckle.json:color_loci.c |
| d | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.d |
| u | 5 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.u |
| p | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.p |
| w | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.w |
| x | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.x |
| f | 6 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.f |
| l | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.l |
| s | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.s |
| h | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.h |
| k | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.k |
| q | 8 | 40/30/20/10 | 1/auto | — | fauna/genetics/gronckle.json:structure_loci.q |

- Pool 1 — C brown, clay, deep_brown, earth, granite, leather, olive, smoke, soot, tuff, wine · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:color_loci.b.pool.entries.
- Pool 2 — C sandy · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:color_loci.y.pool.entries.
- Pool 3 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:color_loci.e.pool.entries.
- Pool 4 — C blank · U d_dorsal_stripe · R ∅ · V ∅. fauna/genetics/gronckle.json:structure_loci.d.pool.entries.
- Pool 5 — C u_underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:structure_loci.u.pool.entries.
- Pool 6 — C f_eye_mask · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:structure_loci.f.pool.entries.
- Pool 7 — C blank · U g_tail_gradient · R ∅ · V ∅. fauna/genetics/gronckle.json:structure_loci.h.pool.entries.
- Pool 8 — C k_nodes_basic · U ∅ · R ∅ · V ∅. fauna/genetics/gronckle.json:structure_loci.q.pool.entries.

No palette coordinates. fauna/genetics/gronckle.json:palette_taxonomy.

##### hideous_zippleback

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/hideous_zippleback.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/hideous_zippleback.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | body | fauna/genetics/hideous_zippleback.json:color_loci.b |
| r | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.r |
| y | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/hideous_zippleback.json:color_loci.y |
| n | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/hideous_zippleback.json:color_loci.n |
| e | 4 | 40/30/20/10 | auto/auto | — | fauna/genetics/hideous_zippleback.json:color_loci.e |
| g | 4 | 40/30/20/10 | auto/auto | — | fauna/genetics/hideous_zippleback.json:color_loci.g |
| j | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.j |
| a | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.a |
| i | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.i |
| z | 2 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.z |
| v | 2 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/hideous_zippleback.json:color_loci.v |
| c | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hideous_zippleback.json:color_loci.c |
| d | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.d |
| u | 5 | 40/30/20/10 | 2/2 | — | fauna/genetics/hideous_zippleback.json:structure_loci.u |
| p | 6 | 40/30/20/10 | 2/2 | — | fauna/genetics/hideous_zippleback.json:structure_loci.p |
| w | 7 | 40/30/20/10 | 2/2 | — | fauna/genetics/hideous_zippleback.json:structure_loci.w |
| x | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.x |
| f | 8 | 40/30/20/10 | 2/2 | — | fauna/genetics/hideous_zippleback.json:structure_loci.f |
| l | 9 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.l |
| s | 4 | 40/30/20/10 | 1/2 | — | fauna/genetics/hideous_zippleback.json:structure_loci.s |
| h | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.h |
| k | 10 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.k |
| q | 11 | 40/30/20/10 | 1/auto | — | fauna/genetics/hideous_zippleback.json:structure_loci.q |

- Pool 1 — C cinnamon, fern, fjord, meadow, olive, pine, soil · U abyss, carmine, evergreen, indigo, navy, orchid, sandy, sanguine · R amber, chilli, dawn, dusk · V leucistic_cold, melanistic_warm. fauna/genetics/hideous_zippleback.json:color_loci.b.pool.entries.
- Pool 2 — C bog, carmine, chocolate, cinnamon, evergreen, fern, fjord, meadow, olive, pine ×2, soil · U abyss, amber, carmine, evergreen, indigo ×2, marine, navy, orchid, sandy, sanguine, swell · R abyss, amber, chilli, dark_rose, dawn, dusk · V leucistic_cold, melanistic_warm. fauna/genetics/hideous_zippleback.json:color_loci.r.pool.entries.
- Pool 3 — C banana, khaki, lichen, mist, moss, oat, sandy, tan · U fern, fjord, meadow · R floe, lilac, moonlit · V ∅. fauna/genetics/hideous_zippleback.json:color_loci.y.pool.entries.
- Pool 4 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:color_loci.e.pool.entries.
- Pool 5 — C u_plain, u_plain_fade, u_ribboned, u_ribboned_fade, u_spots, u_spots_fade · U ∅ · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.u.pool.entries.
- Pool 6 — C b_ribboned_two_color, b_spotty · U b_poison, b_splodge_two_color · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.p.pool.entries.
- Pool 7 — C w_ripples_two_color, w_ripples_two_color_fade, w_spotty_two_color, w_spotty_two_color_fade · U w_droplets_two_color, w_droplets_two_color_fade, w_spiral_two_color, w_spiral_two_color_fade · R w_eyespots_two_color · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.w.pool.entries.
- Pool 8 — C h_ribboned_two_color, h_spots_two_color · U h_arrow_fade, h_oval_fade · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.f.pool.entries.
- Pool 9 — C ∅ · U t_spots_whole, t_straight_banded, t_straight_fade · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.l.pool.entries.
- Pool 10 — C blank · U w_gradient_lower, w_gradient_upper · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.k.pool.entries.
- Pool 11 — C m_nubs_simple · U m_nubs_fade, m_nubs_fade_reverse · R ∅ · V ∅. fauna/genetics/hideous_zippleback.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/hideous_zippleback.json:palette_taxonomy.

- primary blue, sat -2, temp -5, light 4 — floe.
- primary blue, sat 2, temp -4, light 3 — fjord.
- primary blue, sat 2, temp -6, light -5 — marine.
- primary blue, sat 3, temp -5, light -2 — swell.
- primary blue, sat 3, temp -5, light -5 — abyss.
- primary blue, sat 4, temp -3, light 3 — indigo.
- primary blue, sat 4, temp -3, light 4 — navy.
- primary greeb, sat 4, temp 3, light -2 — evergreen.
- primary green, sat -2, temp 2, light 4 — lichen.
- primary green, sat -2, temp 3, light 4 — moss.
- primary green, sat 1, temp 3, light -4 — bog.
- primary green, sat 1, temp 3, light 2 — olive.
- primary green, sat 3, temp -2, light 4 — fern.
- primary green, sat 3, temp 1, light 3 — pine.
- primary green, sat 5, temp 3, light 5 — meadow.
- primary neutral, sat -5, temp -1, light 4 — moonlit.
- primary neutral, sat -5, temp -3, light 5 — mist.
- primary neutral, sat -5, temp -5, light 5 — leucistic_cold.
- primary orange, sat -3, temp 1, light 3 — sandy.
- primary orange, sat -3, temp 3, light 2 — soil.
- primary orange, sat 1, temp 4, light -3 — chocolate.
- primary orange, sat 2, temp 4, light 3 — cinnamon.
- primary orange, sat 3, temp 5, light 4 — tan.
- primary orange, sat 4, temp 5, light 5 — amber.
- primary orange, sat 5, temp 4, light 3 — dawn.
- primary purple, sat -3, temp 1, light 4 — lilac.
- primary purple, sat 2, temp 3, light -5 — melanistic_warm.
- primary purple, sat 3, temp 2, light 3 — dusk.
- primary purple, sat 3, temp 3, light 2 — orchid.
- primary red, sat -5, temp 4, light 4 — khaki.
- primary red, sat 4, temp 4, light -5 — dark_rose.
- primary red, sat 5, temp 5, light -2 — carmine.
- primary red, sat 5, temp 5, light 3 — chilli.
- primary red, sat 5, temp 6, light -3 — sanguine.
- primary yellow, sat -2, temp 3, light 5 — oat.
- primary yellow, sat 4, temp 4, light 5 — banana.

##### hobgobbler

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/hobgobbler.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/hobgobbler.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | body | fauna/genetics/hobgobbler.json:color_loci.b |
| r | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.r |
| y | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/hobgobbler.json:color_loci.y |
| n | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/hobgobbler.json:color_loci.n |
| e | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/hobgobbler.json:color_loci.e |
| g | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/hobgobbler.json:color_loci.g |
| j | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.j |
| a | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.a |
| i | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.i |
| z | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.z |
| v | 1 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/hobgobbler.json:color_loci.v |
| c | 1 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/hobgobbler.json:color_loci.c |
| d | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.d |
| u | 4 | 40/30/20/10 | 2/2 | — | fauna/genetics/hobgobbler.json:structure_loci.u |
| p | 5 | 40/30/20/10 | 2/2 | — | fauna/genetics/hobgobbler.json:structure_loci.p |
| w | 3 | 40/30/20/10 | 2/2 | — | fauna/genetics/hobgobbler.json:structure_loci.w |
| x | 6 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.x |
| f | 3 | 40/30/20/10 | 2/2 | — | fauna/genetics/hobgobbler.json:structure_loci.f |
| l | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.l |
| s | 3 | 40/30/20/10 | 1/2 | — | fauna/genetics/hobgobbler.json:structure_loci.s |
| h | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.h |
| k | 8 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.k |
| q | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/hobgobbler.json:structure_loci.q |

- Pool 1 — C azure, dark_magenta, dark_navy, deep_blue, deep_dusk, dusk, indigo, plum, pumpkin, raspberry, rhubarb, ruby, scarlet, squash, strawberry, wine · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:color_loci.b.pool.entries.
- Pool 2 — C deep_sand, deep_tan, dull_pink, dull_tan, sandy · U azure, dark_magenta, dark_navy, deep_blue, deep_dusk, dusk, indigo, plum, pumpkin, raspberry, rhubarb, ruby, scarlet, squash, strawberry, wine · R ∅ · V ∅. fauna/genetics/hobgobbler.json:color_loci.y.pool.entries.
- Pool 3 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:color_loci.e.pool.entries.
- Pool 4 — C u_underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:structure_loci.u.pool.entries.
- Pool 5 — C b_broadband, b_side_splotches, b_uakari · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:structure_loci.p.pool.entries.
- Pool 6 — C uw_underwing_simple · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:structure_loci.x.pool.entries.
- Pool 7 — C blank, g_tail_fade · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:structure_loci.h.pool.entries.
- Pool 8 — C blank, wing_gradient_simple · U ∅ · R ∅ · V ∅. fauna/genetics/hobgobbler.json:structure_loci.k.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/hobgobbler.json:palette_taxonomy.

- primary blue, sat -2, temp -1, light -4 — dark_navy.
- primary blue, sat 0, temp -4, light 0 — indigo.
- primary blue, sat 2, temp -1, light 2 — azure.
- primary blue, sat 2, temp -2, light 1 — deep_blue.
- primary orange, sat -1, temp 2, light 3 — deep_sand.
- primary orange, sat -2, temp 2, light 4 — dull_tan.
- primary orange, sat -3, temp 1, light 4 — sandy.
- primary orange, sat 2, temp -3, light 3 — deep_tan.
- primary orange, sat 3, temp -3, light 1 — pumpkin.
- primary orange, sat 3, temp -5, light -1 — scarlet.
- primary orange, sat 4, temp 3, light 3 — squash.
- primary purple, sat 1, temp 4, light 0 — raspberry.
- primary purple, sat 2, temp 2, light -1 — rhubarb.
- primary purple, sat 3, temp -2, light 1 — wine.
- primary purple, sat 3, temp -3, light -4 — deep_dusk.
- primary purple, sat 3, temp -4, light 0 — plum.
- primary purple, sat 3, temp 0, light 0 — dusk.
- primary purple, sat 3, temp 1, light -4 — dark_magenta.
- primary red, sat -2, temp -4, light 4 — dull_pink.
- primary red, sat 3, temp -2, light 0 — ruby.
- primary red, sat 4, temp 4, light 0 — strawberry.

##### monstrous_nightmare

Mutation — engine defaults, including allele .02 and palette .05. SpeciesGeneticsConfig.java:249.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/monstrous_nightmare.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | —/—/—/— | auto/auto | body | fauna/genetics/monstrous_nightmare.json:color_loci.b |
| r | 1 | —/—/—/— | auto/auto | pattern | fauna/genetics/monstrous_nightmare.json:color_loci.r |
| y | 2 | —/—/—/— | auto/auto | — | fauna/genetics/monstrous_nightmare.json:color_loci.y |
| n | 1 | —/—/—/— | auto/auto | gradient | fauna/genetics/monstrous_nightmare.json:color_loci.n |
| j | 1 | —/—/—/— | auto/auto | pattern | fauna/genetics/monstrous_nightmare.json:color_loci.j |
| a | 1 | —/—/—/— | auto/auto | — (nested pool key pattern) | fauna/genetics/monstrous_nightmare.json:color_loci.a |
| i | 1 | —/—/—/— | auto/auto | — (nested pool key pattern) | fauna/genetics/monstrous_nightmare.json:color_loci.i |
| z | 1 | —/—/—/— | auto/auto | — (nested pool key pattern) | fauna/genetics/monstrous_nightmare.json:color_loci.z |
| v | 1 | —/—/—/— | auto/auto | — (nested pool key gradient) | fauna/genetics/monstrous_nightmare.json:color_loci.v |
| c | 1 | —/—/—/— | auto/auto | — (nested pool key pattern) | fauna/genetics/monstrous_nightmare.json:color_loci.c |
| d | 3 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.d |
| u | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.u |
| p | 5 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.p |
| w | 6 | 50/20/20/10 | 1/2 | — | fauna/genetics/monstrous_nightmare.json:structure_loci.w |
| x | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.x |
| f | 8 | 40/30/20/10 | 2/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.f |
| l | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.l |
| s | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.s |
| h | 9 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.h |
| k | 10 | 30/40/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.k |
| q | 11 | 40/30/20/10 | 1/auto | — | fauna/genetics/monstrous_nightmare.json:structure_loci.q |

- Pool 1 — C brass, bronze, carnelian, field, gator, goldenrod, grassland, infernal, marsh, peridot, prarie, ruby, rust, scarlet, topaz, umber, verdant, wheat, wildfire, wildfyre · U dawn, glace, jade, magenta, malachite, maroon, peak, royal, sky, teal · R crystal, fujita, nightfall, quartz, stonefall · V leucistic_warm, melanistic_cool. fauna/genetics/monstrous_nightmare.json:color_loci.b.pool.entries.
- Pool 2 — C alabaster, ivory, pearl, sandy · U ∅ · R crystal, fujita, nightfall, quartz, stonefall · V leucistic_warm, melanistic_cool. fauna/genetics/monstrous_nightmare.json:color_loci.y.pool.entries.
- Pool 3 — C m_spine_fade · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.d.pool.entries.
- Pool 4 — C u_underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.u.pool.entries.
- Pool 5 — C b_spots_and_stripes, b_stripes_tiger · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.p.pool.entries.
- Pool 6 — C w_rippled_streaks, w_rounded_stripes, w_thin_streaks · U w_marbled · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.w.pool.entries.
- Pool 7 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.x.pool.entries.
- Pool 8 — C f_full_mask, f_lip_front, f_snout_cover, f_upper_mask · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.f.pool.entries.
- Pool 9 — C blank · U g_head_shoulders, g_tail · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.h.pool.entries.
- Pool 10 — C wg_fade_inner, wg_fade_outer · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.k.pool.entries.
- Pool 11 — C d_dorsal_stripe · U ∅ · R ∅ · V ∅. fauna/genetics/monstrous_nightmare.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/monstrous_nightmare.json:palette_taxonomy.

- primary blue, sat -1, temp 3, light 0 — malachite.
- primary blue, sat -3, temp -1, light -2 — peak.
- primary blue, sat 2, temp 1, light 0 — sky.
- primary blue, sat 2, temp 2, light 0 — glace.
- primary blue, sat 2, temp 4, light 1 — teal.
- primary green, sat -1, temp 1, light -1 — marsh.
- primary green, sat -2, temp 3, light 0 — prarie.
- primary green, sat -4, temp 3, light -3 — gator.
- primary green, sat 0, temp 3, light 2 — peridot.
- primary green, sat 2, temp 0, light 0 — wildfyre.
- primary green, sat 2, temp 5, light 1 — jade.
- primary green, sat 3, temp -1, light 0 — verdant.
- primary green, sat 3, temp -3, light -4 — fujita.
- primary green, sat 4, temp 2, light 3 — field.
- primary neutral, sat -3, temp 0, light -2 — stonefall.
- primary neutral, sat -4, temp -1, light -5 — melanistic_cool.
- primary neutral, sat -4, temp -1, light 3 — crystal.
- primary neutral, sat -4, temp -1, light 5 — leucistic_warm.
- primary orange, sat -2, temp -2, light -2 — brass.
- primary orange, sat -3, temp -3, light -2 — bronze.
- primary orange, sat 3, temp 3, light -2 — infernal.
- primary orange, sat 5, temp 3, light 1 — wildfire.
- primary purple, sat 0, temp 2, light -1 — royal.
- primary purple, sat 0, temp 3, light -1 — dawn.
- primary purple, sat 2, temp 1, light -4 — nightfall.
- primary purple, sat 2, temp 4, light 0 — magenta.
- primary red, sat -2, temp -1, light -2 — rust.
- primary red, sat -2, temp -2, light -4 — maroon.
- primary red, sat 0, temp -1, light -2 — umber.
- primary red, sat 1, temp -3, light -2 — carnelian.
- primary red, sat 4, temp -1, light 1 — scarlet.
- primary red, sat 4, temp 0, light 0 — ruby.
- primary yellow, sat -2, temp 2, light 3 — wheat.
- primary yellow, sat -3, temp 2, light -2 — grassland.
- primary yellow, sat 2, temp 4, light 2 — topaz.
- primary yellow, sat 4, temp 2, light 2 — goldenrod.

##### nightfury

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/nightfury.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/nightfury.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 55/25/15/5 | auto/auto | body | fauna/genetics/nightfury.json:color_loci.b |
| r | 2 | 50/30/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.r |
| y | 2 | 50/30/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.y |
| n | 1 | 55/25/15/5 | auto/auto | gradient | fauna/genetics/nightfury.json:color_loci.n |
| e | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/nightfury.json:color_loci.e |
| g | 4 | 40/30/20/10 | auto/auto | — | fauna/genetics/nightfury.json:color_loci.g |
| j | 2 | 55/25/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.j |
| a | 2 | 55/25/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.a |
| i | 2 | 55/25/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.i |
| z | 2 | 55/25/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.z |
| v | 1 | 55/25/15/5 | auto/auto | gradient | fauna/genetics/nightfury.json:color_loci.v |
| c | 2 | 55/25/15/5 | auto/auto | pattern | fauna/genetics/nightfury.json:color_loci.c |
| d | 5 | 40/40/15/5 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.d |
| u | 6 | 40/30/20/10 | 1/auto | — | fauna/genetics/nightfury.json:structure_loci.u |
| p | 7 | 40/30/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.p |
| w | 8 | 35/35/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.w |
| f | 9 | 40/30/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.f |
| l | 10 | 40/30/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.l |
| s | 11 | 40/30/20/10 | 1/2 | — | fauna/genetics/nightfury.json:structure_loci.s |
| h | 12 | 40/30/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.h |
| k | 13 | 40/30/20/10 | 1/auto | — | fauna/genetics/nightfury.json:structure_loci.k |
| q | 14 | 40/30/20/10 | 2/auto | — | fauna/genetics/nightfury.json:structure_loci.q |

- Pool 1 — C black, black_gray, black_ice, chasm, crow, dark_gray, deep_dusk, deep_gray, fujita, gray, midnight, noct, raven, shadow, slate, smog, smoke, soot, stormcall · U chocolate, dark_glace, depths, dusk, forest, indigo, sundown, tempest, trench · R brass, deep_quartz, dreamy, soul, spectre, umber · V albino_cool, leucistic_cool. fauna/genetics/nightfury.json:color_loci.b.pool.entries.
- Pool 2 — C argent, ash, black, black_gray, black_ice, chasm, coal, crow, dark_gray, deep_burgundy, deep_crystal, deep_dusk, deep_gallium, deep_gray, deep_ice, deep_royal, deep_silver, deep_steel, dust, flint, fujita, gray, midnight, noct, raven, shadow, slate, smog, smoke, soft_gray, soot, steel_blue, stone, stormcall, thundercloud · U azurite, deep_rhubarb, dreamy, indigo, royal, soul, spectre, tempest, trench, umber · R argentum, brass, energy, firefly, snowfall, stormlight · V albino_cool, leucistic_cool. fauna/genetics/nightfury.json:color_loci.r.pool.entries.
- Pool 3 — C eye_common_1, eye_common_10, eye_common_11, eye_common_12, eye_common_13, eye_common_14, eye_common_15, eye_common_2, eye_common_3, eye_common_4, eye_common_5, eye_common_6, eye_common_7, eye_common_8, eye_common_9 · U eye_uncommon_1, eye_uncommon_2, eye_uncommon_3, eye_uncommon_4, eye_uncommon_5, eye_uncommon_6, eye_uncommon_7, eye_uncommon_8 · R eye_rare_1, eye_rare_2, eye_rare_3 · V eye_veryrare_1, eye_veryrare_2, eye_veryrare_3, eye_veryrare_4. fauna/genetics/nightfury.json:color_loci.e.pool.entries.
- Pool 4 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:color_loci.g.pool.entries.
- Pool 5 — C blank · U d_dorsal_speckles, d_dorsal_spines, d_dorsal_spots, d_dorsal_stripe · R d_splotchy_coat · V ∅. fauna/genetics/nightfury.json:structure_loci.d.pool.entries.
- Pool 6 — C blank, underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.u.pool.entries.
- Pool 7 — C blank · U b_speckles, b_stripes_barred, b_stripes_messy · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.p.pool.entries.
- Pool 8 — C blank · U w_large_spots, w_medium_lower_spots, w_medium_spots, w_small_upper_spots, w_upper_speckles · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.w.pool.entries.
- Pool 9 — C blank · U f_eyeliner ×2, f_frontal_fade, f_head_stripe_messy, f_nose_blaze_medium, f_nose_blaze_uneven, f_nub_fade, f_speckles · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.f.pool.entries.
- Pool 10 — C blank · U l_limb_fade, l_limb_speckles, l_limb_stripes · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.l.pool.entries.
- Pool 11 — C eyes_1 · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.s.pool.entries.
- Pool 12 — C blank, g_head_back, g_hip_tail · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.h.pool.entries.
- Pool 13 — C blank, wg_outer, wg_simple · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.k.pool.entries.
- Pool 14 — C blank · U ∅ · R ∅ · V ∅. fauna/genetics/nightfury.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/nightfury.json:palette_taxonomy.

- primary blue, sat -1, temp -3, light -2 — azurite.
- primary blue, sat -1, temp 0, light -4 — midnight.
- primary blue, sat -2, temp -2, light -3 — dark_glace.
- primary blue, sat -2, temp 1, light -3 — deep_ice.
- primary blue, sat -2, temp 3, light 1 — stormlight.
- primary blue, sat -3, temp 0, light 3 — snowfall.
- primary blue, sat -3, temp 1, light -3 — black_ice.
- primary blue, sat -3, temp 4, light -2 — soul.
- primary blue, sat -4, temp -1, light -3 — steel_blue.
- primary blue, sat -4, temp 1, light -3 — deep_steel.
- primary blue, sat -4, temp 3, light -4 — chasm.
- primary blue, sat -5, temp 3, light -3 — deep_crystal.
- primary blue, sat 0, temp 0, light -3 — trench.
- primary blue, sat 0, temp 2, light -3 — depths.
- primary blue, sat 1, temp -5, light 4 — eye_uncommon_1.
- primary blue, sat 3, temp -1, light 0 — eye_uncommon_7.
- primary blue, sat 3, temp -4, light 2 — eye_common_7.
- primary blue, sat 3, temp 1, light 1 — energy.
- primary green, sat -2, temp -3, light -3 — tempest.
- primary green, sat -3, temp -1, light -3 — fujita.
- primary green, sat -3, temp -5, light -2 — spectre.
- primary green, sat -4, temp -1, light -4 — stormcall.
- primary green, sat 0, temp 2, light 0 — eye_veryrare_4.
- primary green, sat 1, temp -1, light -3 — forest.
- primary green, sat 4, temp -3, light 2 — eye_veryrare_1.
- primary neutral, sat -3, temp -4, light -3 — gray.
- primary neutral, sat -3, temp -4, light -4 — black_gray, dark_gray, deep_gray, shadow.
- primary neutral, sat -3, temp -4, light -5 — raven.
- primary neutral, sat -4, temp -1, light -3 — deep_gallium.
- primary neutral, sat -4, temp -2, light -3 — stone, thundercloud.
- primary neutral, sat -4, temp -3, light -3 — slate.
- primary neutral, sat -4, temp -3, light -5 — black.
- primary neutral, sat -4, temp -4, light -3 — deep_silver.
- primary neutral, sat -4, temp -4, light -5 — crow.
- primary neutral, sat -4, temp -4, light 5 — leucistic_cool.
- primary neutral, sat -4, temp 1, light -3 — dust.
- primary neutral, sat -4, temp 3, light -3 — flint.
- primary neutral, sat -5, temp -1, light -3 — argent.
- primary neutral, sat -5, temp -1, light -4 — smoke.
- primary neutral, sat -5, temp -2, light -3 — ash.
- primary neutral, sat -5, temp -3, light -3 — soft_gray.
- primary neutral, sat -5, temp 0, light -3 — smog.
- primary neutral, sat -5, temp 0, light -5 — coal.
- primary neutral, sat -5, temp 0, light 2 — argentum.
- primary neutral, sat 0, temp 5, light 1 — eye_rare_2.
- primary neutral, sat 1, temp -2, light 0 — eye_uncommon_8.
- primary orange, sat -2, temp -4, light -2 — brass.
- primary orange, sat 0, temp 5, light 2 — eye_uncommon_4.
- primary orange, sat 1, temp -3, light 4 — eye_uncommon_5.
- primary orange, sat 1, temp -5, light -2 — umber.
- primary orange, sat 3, temp -3, light 4 — eye_common_2.
- primary orange, sat 3, temp 3, light 3 — eye_veryrare_3.
- primary purple, sat -2, temp 2, light -4 — deep_dusk.
- primary purple, sat -3, temp -1, light -3 — deep_royal.
- primary purple, sat -3, temp 5, light -3 — deep_rhubarb.
- primary purple, sat -4, temp -2, light -4 — soot.
- primary purple, sat -4, temp -3, light -3 — noct.
- primary purple, sat 1, temp 2, light 2 — eye_common_3.
- primary purple, sat 2, temp -1, light -3 — royal.
- primary purple, sat 2, temp -3, light 2 — eye_uncommon_3.
- primary purple, sat 2, temp -3, light 4 — eye_common_5.
- primary purple, sat 2, temp -4, light -3 — indigo.
- primary purple, sat 2, temp 1, light -3 — dusk.
- primary purple, sat 2, temp 4, light -3 — sundown.
- primary purple, sat 3, temp 5, light -3 — chocolate.
- primary red, sat -2, temp -4, light -3 — deep_burgundy.
- primary red, sat -4, temp 4, light 5 — albino_cool.
- primary red, sat 0, temp 3, light 0 — eye_common_9.
- primary red, sat 2, temp -3, light 3 — eye_common_4.
- primary red, sat 4, temp 0, light 3 — eye_rare_1.
- primary yellow, sat -3, temp -1, light -1 — firefly.
- primary yellow, sat -4, temp -3, light -2 — dreamy.
- primary yellow, sat 0, temp 1, light 0 — eye_common_8.
- primary yellow, sat 0, temp 5, light 3 — eye_rare_3.
- primary yellow, sat 1, temp 1, light 2 — eye_uncommon_2.
- primary yellow, sat 3, temp -2, light 2 — eye_veryrare_2.
- primary yellow, sat 4, temp -2, light 5 — eye_common_15.
- primary yellow, sat 4, temp 1, light 3 — eye_uncommon_6.
- primary yellow, sat 5, temp 4, light 5 — eye_common_6.

##### skrill

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/skrill.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 60, 1 30, 2 10, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 60, 1 30, 2 10, pattern mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 60, 1 30, 2 10. fauna/genetics/skrill.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 65/20/10/5 | auto/auto | body | fauna/genetics/skrill.json:color_loci.b |
| r | 1 | 65/20/10/5 | auto/auto | accent | fauna/genetics/skrill.json:color_loci.r |
| y | 2 | 79/14/5/2 | auto/auto | — | fauna/genetics/skrill.json:color_loci.y |
| n | 1 | 65/20/10/5 | auto/auto | gradient | fauna/genetics/skrill.json:color_loci.n |
| e | 3 | 65/20/10/5 | auto/auto | — | fauna/genetics/skrill.json:color_loci.e |
| g | 4 | 79/14/5/2 | auto/auto | body | fauna/genetics/skrill.json:color_loci.g |
| j | 5 | 75/14/7/4 | auto/auto | pattern | fauna/genetics/skrill.json:color_loci.j |
| a | 5 | 75/14/7/4 | auto/auto | pattern | fauna/genetics/skrill.json:color_loci.a |
| i | 4 | 79/14/5/2 | auto/auto | gradient | fauna/genetics/skrill.json:color_loci.i |
| z | 5 | 75/14/7/4 | auto/auto | pattern | fauna/genetics/skrill.json:color_loci.z |
| v | 6 | 65/20/10/5 | auto/auto | — (nested pool key gradient) | fauna/genetics/skrill.json:color_loci.v |
| c | 7 | 79/14/5/2 | auto/auto | — | fauna/genetics/skrill.json:color_loci.c |
| d | 4 | 79/14/5/2 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.d |
| u | 8 | 40/30/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.u |
| p | 9 | 50/20/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.p |
| w | 10 | 40/30/20/10 | 2/2 | — | fauna/genetics/skrill.json:structure_loci.w |
| f | 11 | 50/20/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.f |
| l | 4 | 40/30/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.l |
| s | 12 | 40/30/20/10 | 1/2 | — | fauna/genetics/skrill.json:structure_loci.s |
| h | 13 | 40/30/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.h |
| k | 14 | 40/30/20/10 | 1/auto | — | fauna/genetics/skrill.json:structure_loci.k |
| q | 15 | 40/30/20/10 | 2/auto | — | fauna/genetics/skrill.json:structure_loci.q |

- Pool 1 — C amethyst, chasm, coal, gunmetal, jet, loche, mystic, navy, noct, sapphire, smoke, springstorm, stormcloud, stormsurge, torrent, umbra · U burgundy, chocolate, garnet, malachite, mulberry, stormfront, verdant · R brass, dawn, glace, pyrite, soulfire, sterling, vermillion · V dawnbreaker, leucistic_warm. fauna/genetics/skrill.json:color_loci.b.pool.entries.
- Pool 2 — C argent, crystal, quartz, sterling, white_amethyst, white_lavender · U amethyst, chasm, coal, gunmetal, jet, loche, mystic, navy, noct, sapphire, smoke, springstorm, stormcloud, stormsurge, torrent, umbra · R brass, burgundy, chocolate, dawn, garnet, glace, malachite, mulberry, pyrite, soulfire, sterling, stormfront, verdant, vermillion · V dawnbreaker, leucistic_warm. fauna/genetics/skrill.json:color_loci.y.pool.entries.
- Pool 3 — C e_brass, e_cloudset, e_ember, e_flame, e_goldenrod, e_mocha, e_sulphur · U e_azure, e_deep_dusk, e_dusk, e_stormlight, e_sunrise, e_sunset, e_voltage · R ∅ · V ∅. fauna/genetics/skrill.json:color_loci.e.pool.entries.
- Pool 4 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/skrill.json:color_loci.g.pool.entries.
- Pool 5 — C amethyst, azure, chasm, coal, gunmetal, jet, loche, mystic, navy, noct, sapphire, sea_green, smoke, soulfire, springstorm, stormcloud, stormfront, stormsurge, torrent, umbra, volt · U azure, dawn, malachite, pumpkin, sea_green, sunbeam, sunrise, verdant, volt · R dawnbreaker, pyrite, sterling · V leucistic_warm. fauna/genetics/skrill.json:color_loci.j.pool.entries.
- Pool 6 — C amethyst, chasm, coal, gunmetal, jet, loche, mystic, navy, noct, sapphire, smoke, springstorm, stormcloud, stormsurge, torrent, umbra · U burgundy, chocolate, garnet, malachite, mulberry, stormfront, verdant · R brass, glace, pyrite, soulfire, sterling, sunrise, vermillion · V dawnbreaker, leucistic_warm. fauna/genetics/skrill.json:color_loci.v.pool.entries.
- Pool 7 — C s_black, s_dark_gray, s_dull_purple, s_stormy · U s_thunder · R s_silver · V ∅. fauna/genetics/skrill.json:color_loci.c.pool.entries.
- Pool 8 — C underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.u.pool.entries.
- Pool 9 — C body_layered_side_stripe, body_ridged_stripes, body_side_streak, body_striations · U body_lightning · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.p.pool.entries.
- Pool 10 — C w_sparkcap, w_spots_medium, w_stormstruck, w_voltage · U w_cyclonic, w_lichtenberg, w_teardrop_ripple · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.w.pool.entries.
- Pool 11 — C head_crown_concave, head_crown_cone, head_side_stripe, head_snout_fade · U head_lightning · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.f.pool.entries.
- Pool 12 — C eyes · U ∅ · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.s.pool.entries.
- Pool 13 — C blank · U gradient_head_neck, gradient_tail_under · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.h.pool.entries.
- Pool 14 — C wg_fade_simple, wg_membraned · U ∅ · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.k.pool.entries.
- Pool 15 — C spines_basic · U ∅ · R ∅ · V ∅. fauna/genetics/skrill.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/skrill.json:palette_taxonomy.

- primary blue, sat -1, temp -2, light -3 — torrent.
- primary blue, sat -1, temp 1, light -3 — navy.
- primary blue, sat -3, temp 0, light -3 — stormcloud.
- primary blue, sat -4, temp -2, light 3 — stormfront.
- primary blue, sat -4, temp -2, light 4 — crystal.
- primary blue, sat -4, temp 3, light -5 — loche.
- primary blue, sat -5, temp -2, light -1 — gunmetal.
- primary blue, sat -5, temp -2, light -3 — smoke.
- primary blue, sat 0, temp 1, light 0 — sapphire.
- primary blue, sat 3, temp 1, light 4 — volt.
- primary blue, sat 3, temp 3, light -4 — chasm.
- primary blue, sat 3, temp 5, light 3 — sea_green.
- primary blue, sat 4, temp 2, light 3 — glace.
- primary blue, sat 4, temp 5, light -4 — stormsurge.
- primary blue, sat 5, temp 3, light 4 — soulfire.
- primary greem, sat 4, temp -5, light -3 — malachite.
- primary greem, sat 5, temp -3, light -3 — verdant.
- primary green, sat 4, temp -4, light -4 — springstorm.
- primary neutral, sat -4, temp 1, light 4 — quartz.
- primary neutral, sat -4, temp 1, light 5 — leucistic_warm.
- primary neutral, sat -5, temp -1, light -5 — jet.
- primary neutral, sat -5, temp 0, light -4 — coal.
- primary neutral, sat -5, temp 0, light 4 — argent.
- primary neutral, sat -5, temp 1, light 3 — sterling.
- primary orange, sat -2, temp -1, light -2 — brass.
- primary orange, sat -2, temp 0, light 3 — pumpkin.
- primary orange, sat 4, temp 3, light 3 — dawn.
- primary purple, sat -1, temp -3, light -2 — mystic.
- primary purple, sat -1, temp 0, light -2 — amethyst.
- primary purple, sat -1, temp 5, light 4 — sunrise.
- primary purple, sat -3, temp 1, light -4 — noct.
- primary purple, sat -4, temp -1, light -4 — umbra.
- primary purple, sat -4, temp -2, light 3 — white_lavender.
- primary purple, sat -5, temp 1, light 4 — white_amethyst.
- primary purple, sat 0, temp 4, light 0 — mulberry.
- primary red, sat -1, temp -1, light -1 — garnet.
- primary red, sat -1, temp -2, light -2 — burgundy.
- primary red, sat -1, temp 1, light -3 — vermillion.
- primary red, sat -2, temp 1, light -2 — chocolate.
- primary yellow, sat -1, temp 1, light 3 — sunbeam.
- primary yellow, sat 4, temp 3, light 1 — pyrite.
- primary yellow, sat 5, temp 3, light 4 — dawnbreaker.

##### speed_stinger

Mutation — engine defaults, including allele .02 and palette .05. SpeciesGeneticsConfig.java:249.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/speed_stinger.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | —/—/—/— | auto/auto | body | fauna/genetics/speed_stinger.json:color_loci.b |
| r | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.r |
| y | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/speed_stinger.json:color_loci.y |
| n | 2 | —/—/—/— | auto/auto | gradient | fauna/genetics/speed_stinger.json:color_loci.n |
| j | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.j |
| a | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.a |
| i | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.i |
| z | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.z |
| v | 2 | —/—/—/— | auto/auto | gradient | fauna/genetics/speed_stinger.json:color_loci.v |
| c | 2 | 30/40/20/10 | auto/auto | pattern | fauna/genetics/speed_stinger.json:color_loci.c |
| d | 4 | 40/40/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.d |
| u | 5 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.u |
| p | 6 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.p |
| w | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.w |
| x | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.x |
| f | 8 | 40/30/20/10 | 2/auto | — | fauna/genetics/speed_stinger.json:structure_loci.f |
| l | 9 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.l |
| s | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.s |
| h | 10 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.h |
| k | 11 | 30/40/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.k |
| q | 12 | 40/30/20/10 | 1/auto | — | fauna/genetics/speed_stinger.json:structure_loci.q |

- Pool 1 — C aqua, cornflower, crystal, cyan, floe, glace, meadow, mint, sage, seafoam, spearmint · U amethyst, grape, lily, mist, periwinkle, regal, violet, vortex, wisteria · R ember, quartz, raven · V black. fauna/genetics/speed_stinger.json:color_loci.b.pool.entries.
- Pool 2 — C aqua, cornflower, crystal, cyan, floe, glace, meadow, mint, sage, seafoam, spearmint · U amethyst, black_ice, crimson, dark_ice, dawn, forest, fuchsia, grape, lilac, lily, mist, periwinkle, regal, royal, rust, violet, vortex, wine, wisteria · R ember, quartz, raven · V black. fauna/genetics/speed_stinger.json:color_loci.r.pool.entries.
- Pool 3 — C calcite, cloud, cotton, ivory, pearlescent, snowmint, tan · U aqua, cornflower, crystal, cyan, floe, glace, meadow, mint, quartz, sage, seafoam, spearmint · R amethyst, black_ice, crimson, dark_ice, dawn, ember, forest, fuchsia, grape, lilac, lily, mist, periwinkle, raven, regal, royal, rust, violet, vortex, wine, wisteria · V ∅. fauna/genetics/speed_stinger.json:color_loci.y.pool.entries.
- Pool 4 — C blank · U d_back_coverage, d_side_streaks · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.d.pool.entries.
- Pool 5 — C blank, underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.u.pool.entries.
- Pool 6 — C b_thick_stripes, b_thin_stripes · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.p.pool.entries.
- Pool 7 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.w.pool.entries.
- Pool 8 — C f_dorsal_stripe, f_frontal_barring, f_lateral_stripes, f_side_stripe, f_snout_fade, f_stripe_mask · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.f.pool.entries.
- Pool 9 — C l_back_fade_high, l_back_stripes_simple · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.l.pool.entries.
- Pool 10 — C blank · U g_head_shoulder, g_tail_mid · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.h.pool.entries.
- Pool 11 — C blank · U wg_fin_fade_low, wg_fin_fade_mid · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.k.pool.entries.
- Pool 12 — C m_stinger_basic, m_stinger_stripes · U ∅ · R ∅ · V ∅. fauna/genetics/speed_stinger.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/speed_stinger.json:palette_taxonomy.

- primary blue, sat -1, temp -5, light 0 — mist.
- primary blue, sat -1, temp 1, light -3 — dark_ice.
- primary blue, sat -1, temp 1, light 3 — crystal.
- primary blue, sat -2, temp -1, light -1 — periwinkle.
- primary blue, sat -2, temp 2, light -3 — black_ice.
- primary blue, sat -3, temp 0, light -3 — vortex.
- primary blue, sat -3, temp 4, light 4 — snowmint.
- primary blue, sat -4, temp -1, light -4 — raven.
- primary blue, sat -4, temp -3, light 4 — quartz.
- primary blue, sat 0, temp -2, light -1 — lily.
- primary blue, sat 1, temp -4, light -1 — wisteria.
- primary blue, sat 1, temp -5, light -1 — seafoam.
- primary blue, sat 2, temp -1, light -1 — floe.
- primary blue, sat 2, temp -3, light 2 — mint.
- primary blue, sat 2, temp 0, light 0 — cornflower.
- primary blue, sat 2, temp 3, light 0 — aqua.
- primary blue, sat 2, temp 4, light 2 — cyan.
- primary blue, sat 3, temp 1, light 0 — glace.
- primary green, sat -2, temp -1, light -2 — forest.
- primary green, sat -4, temp -4, light 4 — calcite.
- primary green, sat 1, temp -2, light 0 — spearmint.
- primary green, sat 3, temp -3, light 0 — sage.
- primary green, sat 3, temp 1, light 1 — meadow.
- primary neutral, sat -4, temp -1, light -5 — black.
- primary orange, sat -3, temp -1, light 3 — ivory.
- primary orange, sat 2, temp 2, light 3 — tan.
- primary purple, sat -1, temp 4, light -1 — amethyst, wine.
- primary purple, sat -3, temp 1, light 4 — cloud.
- primary purple, sat -4, temp -1, light 4 — cotton, pearlescent.
- primary purple, sat 1, temp -4, light -1 — violet.
- primary purple, sat 2, temp 2, light 0 — grape.
- primary purple, sat 3, temp 3, light 1 — lilac.
- primary purple, sat 3, temp 4, light 0 — regal.
- primary purple, sat 4, temp 1, light 1 — royal.
- primary purple, sat 4, temp 5, light 1 — fuchsia.
- primary red, sat 2, temp 0, light -1 — rust.
- primary red, sat 3, temp 1, light 0 — crimson.
- primary red, sat 4, temp -2, light 1 — dawn.
- primary yellow, sat 4, temp -2, light 3 — ember.

##### terrible_terror

Mutation — engine defaults, including allele .02 and palette .05. SpeciesGeneticsConfig.java:249.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/terrible_terror.json:linkage.rules.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | —/—/—/— | auto/auto | body | fauna/genetics/terrible_terror.json:color_loci.b |
| r | 1 | 35/35/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.r |
| y | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/terrible_terror.json:color_loci.y |
| n | 1 | —/—/—/— | auto/auto | gradient | fauna/genetics/terrible_terror.json:color_loci.n |
| j | 1 | 35/45/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.j |
| a | 1 | 35/35/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.a |
| i | 1 | 35/35/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.i |
| z | 1 | 35/35/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.z |
| v | 1 | —/—/—/— | auto/auto | gradient | fauna/genetics/terrible_terror.json:color_loci.v |
| c | 1 | 35/35/20/10 | auto/auto | pattern | fauna/genetics/terrible_terror.json:color_loci.c |
| d | 3 | 40/40/20/10 | 2/2 | — | fauna/genetics/terrible_terror.json:structure_loci.d |
| u | 4 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.u |
| p | 5 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.p |
| w | 6 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.w |
| x | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.x |
| f | 8 | 40/30/20/10 | 2/auto | — | fauna/genetics/terrible_terror.json:structure_loci.f |
| l | 9 | 30/40/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.l |
| s | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.s |
| h | 10 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.h |
| k | 11 | 30/40/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.k |
| q | 7 | 40/30/20/10 | 1/auto | — | fauna/genetics/terrible_terror.json:structure_loci.q |

- Pool 1 — C aqua, brush, enchi, forest, glade, lime, pyrite, sunglow, teal · U azure, dawn, diamond, glace, morning, pastel, peach, sapphire, sunrise, vermillion · R ∅ · V ∅. fauna/genetics/terrible_terror.json:color_loci.b.pool.entries.
- Pool 2 — C sandy · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:color_loci.y.pool.entries.
- Pool 3 — C blank · U d_back_stripe, d_banded_tail_rings, d_small_stripes · R d_collared · V ∅. fauna/genetics/terrible_terror.json:structure_loci.d.pool.entries.
- Pool 4 — C u_underbelly_simple · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.u.pool.entries.
- Pool 5 — C blank · U b_body_stripes · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.p.pool.entries.
- Pool 6 — C w_stripes_simple, w_wing_spots · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.w.pool.entries.
- Pool 7 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.x.pool.entries.
- Pool 8 — C f_center_stripe, f_eye_streak, f_head_top_fade, f_nose_fade · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.f.pool.entries.
- Pool 9 — C blank · U l_leg_banded, l_leg_fade_basic, l_leg_socks, l_leg_spots · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.l.pool.entries.
- Pool 10 — C blank · U g_head_neck, g_tail_mid_fade · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.h.pool.entries.
- Pool 11 — C wg_wing_edges, wg_wing_fade_outer, wg_wing_fade_simple · U ∅ · R ∅ · V ∅. fauna/genetics/terrible_terror.json:structure_loci.k.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/terrible_terror.json:palette_taxonomy.

- primary blue, sat 1, temp -2, light 1 — glace.
- primary blue, sat 2, temp -5, light 1 — pastel.
- primary blue, sat 2, temp 0, light 1 — sapphire.
- primary blue, sat 3, temp 1, light 2 — azure.
- primary blue, sat 3, temp 3, light -1 — teal.
- primary blue, sat 4, temp 2, light 2 — diamond.
- primary blue, sat 4, temp 3, light 0 — aqua.
- primary green, sat -2, temp 5, light 2 — brush.
- primary green, sat 2, temp -1, light -2 — forest.
- primary green, sat 2, temp 0, light -1 — glade.
- primary green, sat 2, temp 2, light 2 — lime.
- primary orange, sat -3, temp 1, light 3 — sandy.
- primary orange, sat 2, temp -2, light 2 — enchi.
- primary orange, sat 2, temp 1, light 1 — sunglow.
- primary orange, sat 3, temp 4, light 0 — peach.
- primary purple, sat 2, temp 4, light 1 — dawn.
- primary red, sat 1, temp -4, light 1 — sunrise.
- primary red, sat 3, temp 0, light -1 — vermillion.
- primary red, sat 3, temp 2, light 0 — morning.
- primary yellow, sat 1, temp 1, light 3 — pyrite.

##### whispering_death

Mutation — allele_chance 0.02, palette_chance 0.05, deviation_tier_weights 0 10, 1 30, 2 40, 3 20. fauna/genetics/whispering_death.json:mutation.
Link rule weights — body mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20, pattern mode_weights SAME 55, SIMILAR 40, NONE 15, tier_weights 0 50, 1 30, 2 20, gradient mode_weights SAME 50, SIMILAR 35, NONE 15, tier_weights 0 50, 1 30, 2 20. fauna/genetics/whispering_death.json:linkage.rules.
Hidden layers — GRADIENT / DORSAL / UNDERWING / LIMB / EYES. fauna/genetics/whispering_death.json:disabled_layers.

| Locus | Pool | C/U/R/V weight | Expressions / channels | Link | Source |
|---|---|---|---|---|---|
| b | 1 | 40/30/20/10 | auto/auto | body | fauna/genetics/whispering_death.json:color_loci.b |
| r | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.r |
| y | 3 | 40/30/20/10 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.y |
| n | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.n |
| e | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.e |
| j | 4 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/whispering_death.json:color_loci.j |
| a | 4 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/whispering_death.json:color_loci.a |
| i | 2 | 40/30/20/10 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.i |
| z | 4 | 40/30/20/10 | auto/auto | pattern | fauna/genetics/whispering_death.json:color_loci.z |
| v | 4 | 40/30/20/10 | auto/auto | gradient | fauna/genetics/whispering_death.json:color_loci.v |
| c | 5 | 100/0/0/0 | auto/auto | — | fauna/genetics/whispering_death.json:color_loci.c |
| d | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.d |
| u | 6 | 100/0/0/0 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.u |
| p | 7 | 35/30/25/10 | 1/2 | — | fauna/genetics/whispering_death.json:structure_loci.p |
| w | 8 | 30/40/20/10 | 2/2 | — | fauna/genetics/whispering_death.json:structure_loci.w |
| x | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.x |
| f | 9 | 40/30/20/10 | 1/2 | — | fauna/genetics/whispering_death.json:structure_loci.f |
| l | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.l |
| s | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.s |
| h | 2 | 40/30/20/10 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.h |
| k | 10 | 40/30/20/10 | 2/auto | — | fauna/genetics/whispering_death.json:structure_loci.k |
| q | 11 | 100/0/0/0 | 1/auto | — | fauna/genetics/whispering_death.json:structure_loci.q |

- Pool 1 — C alluvial, clay, cobble, overgrowth, stone, whisper · U bronze, fungus, lichen, loam, mineral, oxide, seasalt, sphagnum, topsoil · R corrosion, depths, garnet, gold, rhodolite, ruby, sandstone · V albino, diluted. fauna/genetics/whispering_death.json:color_loci.b.pool.entries.
- Pool 2 — C ∅ · U ∅ · R ∅ · V ∅. fauna/genetics/whispering_death.json:color_loci.r.pool.entries.
- Pool 3 — C boulder, calcite, glacial, grain, greensand, moraine, pebble, quartz, rose, silt · U ∅ · R ∅ · V albino, diluted. fauna/genetics/whispering_death.json:color_loci.y.pool.entries.
- Pool 4 — C alluvial, clay, cobble, overgrowth, stone, topsoil, whisper · U bronze, corrosion, depths, fungus, lichen, loam, mineral, oxide, seasalt, sphagnum · R garnet, gold, hydro, rhodolite, ruby, sandstone · V albino, diluted. fauna/genetics/whispering_death.json:color_loci.j.pool.entries.
- Pool 5 — C amber, cavern, corrosion, crimson, depths, fungus, garnet, hydro, icicle, iodine, lush, peridot, sunstone, topsoil · U ∅ · R ∅ · V albino, diluted. fauna/genetics/whispering_death.json:color_loci.c.pool.entries.
- Pool 6 — C u_basic · U ∅ · R ∅ · V ∅. fauna/genetics/whispering_death.json:structure_loci.u.pool.entries.
- Pool 7 — C blank · U b_stripes, b_stripes_fade · R b_blotchy, b_blotchy_two · V ∅. fauna/genetics/whispering_death.json:structure_loci.p.pool.entries.
- Pool 8 — C blank · U w_dappled, w_stripes · R w_orbs · V ∅. fauna/genetics/whispering_death.json:structure_loci.w.pool.entries.
- Pool 9 — C f_basic_eye · U f_mask_eye, f_striped · R f_basic_eyeliner, f_pointed · V ∅. fauna/genetics/whispering_death.json:structure_loci.f.pool.entries.
- Pool 10 — C blank · U w_lower_gradient, w_upper_gradient · R w_full_gradient · V ∅. fauna/genetics/whispering_death.json:structure_loci.k.pool.entries.
- Pool 11 — C s_basic · U ∅ · R ∅ · V ∅. fauna/genetics/whispering_death.json:structure_loci.q.pool.entries.

Taxonomy, grouped by primary hue and authored coordinates. fauna/genetics/whispering_death.json:palette_taxonomy.

- primary blue, sat -2, temp -3, light 2 — clay.
- primary blue, sat 1, temp -4, light 4 — cavern.
- primary blue, sat 2, temp -2, light 2 — whisper.
- primary blue, sat 2, temp -4, light 3 — mineral.
- primary blue, sat 2, temp -5, light 5 — glacial.
- primary blue, sat 4, temp -3, light -5 — depths.
- primary blue, sat 4, temp -5, light 3 — hydro.
- primary blue, sat 5, temp -5, light 4 — icicle, seasalt.
- primary green, sat -2, temp 2, light 1 — alluvial.
- primary green, sat -3, temp 1, light 5 — boulder.
- primary green, sat -3, temp 2, light 5 — greensand.
- primary green, sat -5, temp -2, light 5 — pebble.
- primary green, sat 1, temp 1, light 1 — overgrowth.
- primary green, sat 4, temp 2, light 3 — lichen.
- primary green, sat 4, temp 3, light 4 — sphagnum.
- primary green, sat 5, temp -2, light 4 — lush.
- primary green, sat 5, temp 2, light -5 — fungus.
- primary green, sat 5, temp 2, light 5 — peridot.
- primary neutral, sat -3, temp -1, light 2 — cobble.
- primary neutral, sat -3, temp -2, light 3 — stone.
- primary neutral, sat -4, temp -4, light 5 — moraine.
- primary orange, sat 2, temp 4, light 5 — silt.
- primary orange, sat 3, temp 4, light 3 — bronze.
- primary orange, sat 3, temp 5, light 3 — loam.
- primary orange, sat 4, temp 3, light -4 — topsoil.
- primary orange, sat 4, temp 5, light 5 — sunstone.
- primary orange, sat 5, temp 5, light 3 — gold.
- primary orange, sat 5, temp 5, light 4 — amber.
- primary pink, sat 1, temp 3, light 5 — rose.
- primary pink, sat 3, temp 3, light 2 — albino.
- primary pink, sat 4, temp 5, light 3 — rhodolite.
- primary pink, sat 5, temp 5, light 3 — iodine.
- primary purple, sat 1, temp 2, light 5 — quartz.
- primary purple, sat 3, temp -1, light 2 — oxide.
- primary purple, sat 3, temp -2, light -5 — corrosion.
- primary purple, sat 3, temp -3, light 2 — diluted.
- primary red, sat -2, temp 3, light 5 — calcite.
- primary red, sat 4, temp 5, light 3 — ruby.
- primary red, sat 5, temp 5, light -4 — garnet.
- primary red, sat 5, temp 5, light 4 — crimson.
- primary yellow, sat -2, temp 2, light 5 — grain.
- primary yellow, sat 5, temp 4, light 4 — sandstone.

#### Melee values

Timings are windup/active/recovery/cooldown in ticks. Reach is in blocks and angle is the full cone in degrees. Optional values absent from a row take the codec defaults above.

| Attack | Timing | HP multiplier / fixed HP | Knockback | Reach / angle | Stamina | Additional settings | Source |
|---|---|---|---|---|---|---|---|
| deadlynadder_bite | 8 / 3 / 12 / 26 | 0.8 / — | 0.5 | 3.2 / 180.0 | 0.0 | empty | fauna/melee/deadlynadder_bite.json:windup_ticks, fauna/melee/deadlynadder_bite.json:reach |
| gronckle_bite | 12 / 4 / 15 / 35 | 1.0 / — | 0.8 | 2.4 / 180.0 | 0.0 | empty | fauna/melee/gronckle_bite.json:windup_ticks, fauna/melee/gronckle_bite.json:reach |
| hideouszippleback_bite | 7 / 3 / 10 / 21 | 0.9 / — | 0.4 | 3.0 / 180.0 | 0.0 | empty | fauna/melee/hideouszippleback_bite.json:windup_ticks, fauna/melee/hideouszippleback_bite.json:reach |
| hobgobbler_bite | 4 / 2 / 8 / 18 | 0.8 / — | 0.15 | 1.6 / 180.0 | 0.0 | empty | fauna/melee/hobgobbler_bite.json:windup_ticks, fauna/melee/hobgobbler_bite.json:reach |
| monstrousnightmare_bite | 11 / 4 / 14 / 33 | 0.8 / — | 0.9 | 3.6 / 180.0 | 0.0 | empty | fauna/melee/monstrousnightmare_bite.json:windup_ticks, fauna/melee/monstrousnightmare_bite.json:reach |
| nightfury_bite | 6 / 3 / 10 / 23 | 1.0 / — | 0.4 | 2.6 / 180.0 | 0.0 | empty | fauna/melee/nightfury_bite.json:windup_ticks, fauna/melee/nightfury_bite.json:reach |
| skrill_bite | 7 / 3 / 11 / 24 | 0.8 / — | 0.5 | 3.0 / 180.0 | 0.0 | empty | fauna/melee/skrill_bite.json:windup_ticks, fauna/melee/skrill_bite.json:reach |
| speed_stinger_bite | 4 / 2 / 6 / 6 | 0.8 / — | 0.2 | 2.6 / 180.0 | 0.0 | empty | fauna/melee/speed_stinger_bite.json:windup_ticks, fauna/melee/speed_stinger_bite.json:reach |
| speed_stinger_sting | 6 / 3 / 12 / 200 | — / 2.0 | 0.4 | 3.2 / 180.0 | 8.0 | on_hit effect bookofdragons:paralysis, duration_ticks 60 | fauna/melee/speed_stinger_sting.json:windup_ticks, fauna/melee/speed_stinger_sting.json:reach |
| terrible_terror_bite | 4 / 2 / 6 / 18 | 0.6 / — | 0.1 | 1.4 / 180.0 | 0.0 | empty | fauna/melee/terrible_terror_bite.json:windup_ticks, fauna/melee/terrible_terror_bite.json:reach |
| whisperingdeath_bite | 7 / 4 / 4 / 30 | 0.85 / — | 0.6 | 2.8 / 180.0 | 0.0 | empty | fauna/melee/whisperingdeath_bite.json:windup_ticks, fauna/melee/whisperingdeath_bite.json:reach |

#### Ranged definitions and emitter tuning

Each delivery applies to the parent attack. An emitter has its own launch count, period, movement, lifetime and visual presentation. Read “rate_ticks” in ticks between emissions and “lifetime_ticks” in simulation ticks. Order below is authored order and can matter on impact. AttackDefinition.java:18, AttackInvoker.java:43, AttackProjectileEntity.java:400.

**flaming_drool**

- Delivery — type stream, windup_ticks 8, fire_rate 2, max_duration_ticks 120, cooldown_ticks 60, fuel max 60, drain_per_tick 1, regen_per_sec 12, recharge_ticks 120. attacks/flaming_drool.json:delivery.
- Collision — damage 2, fire_seconds 4. attacks/flaming_drool.json:collision.
- Impact — type extinguish / type slide, bounciness 0.35, friction 0.88, max_bounces 26, lifetime_ticks 89, fade_rate 0.025, sets_fire on. attacks/flaming_drool.json:impact.
- Light — level 8, source off, projectile on, every_ticks 3, ttl_ticks 6, spacing 1, max_points 4. attacks/flaming_drool.json:light.
- Muzzle — bone tongue, offset 0 / -0.02 / -0.12, glow_alpha 0.6, glow size 0.05 / 0.14, palette color 255 / 236 / 170, alpha 0.7 / color 255 / 176 / 60, alpha 0.45 / color 210 / 90 / 25, alpha 0.2. attacks/flaming_drool.json:muzzle.
- Emitter 1 — kind projectile, emission shape disc, spread 0.36 / 0.24 / 0.45, count 4, rate_ticks 3, radius 0.51, direction forward, sim speed 0.23, lifetime_ticks 30, grow_in_ticks 2, initial_temperature 1, cooling_rate 0.035, cooling_shrink on, flicker 0.18, movement type drag, factor 0.935 / type gravity, amount 0.07 / type wind, carry 0.5, render type billboard, texture bookofdragons:hobgobbler_drool, frames 6, blend additive, size 0.396 / 0, spin off. attacks/flaming_drool.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase charge, charge_scale count on, size on, emission shape point, spread 0.035 / 0.02 / 0.03, count 1, rate_ticks 3, direction none, sim speed 0.02, lifetime_ticks 14, grow_in_ticks 3, initial_temperature 0.85, cooling_rate 0.06, cooling_shrink on, flicker 0, movement type drag, factor 0.86 / type gravity, amount 0.03 / type wind, carry 0.5, render type pixel_quad, blend additive, size 0.1 / 0, spin off, snap 32, palette color 255 / 240 / 190, alpha 0.8 / color 255 / 196 / 84, alpha 0.6 / color 214 / 118 / 36, alpha 0.35. attacks/flaming_drool.json:emitters[1].
- Emitter 3 — kind visual, anchor source, phase fire, emission shape sphere, spread 0.25 / 0.28 / 0.295, count 7, rate_ticks 2, radius 0.21, sim speed 0.3, lifetime_ticks 20, grow_in_ticks 2, initial_temperature 1, cooling_rate 0.05, cooling_shrink on, flicker 0.1, movement type drag, factor 0.88 / type gravity, amount 0.06 / type wind, carry 0.5, render type billboard, texture bookofdragons:hobgobbler_drool, frames 6, blend additive, size 0.288 / 0, spin off. attacks/flaming_drool.json:emitters[2].

**fury_bolt**

- Delivery — type charged, charge_time_ticks 40, min_scale 0.1, max_scale 1, cooldown_ticks 60. attacks/fury_bolt.json:delivery.
- Collision — damage 12, fire_seconds 0. attacks/fury_bolt.json:collision.
- Impact — type explosion, min_power 1, max_power 4, breaks_blocks on, sets_fire on, speed_gain 1.0, airburst min_distance 16, max_distance 64. attacks/fury_bolt.json:impact.
- Light — level 13, source on, projectile on, every_ticks 2, ttl_ticks 4, spacing 2, max_points 8, impact_level 15, impact_ttl_ticks 16. attacks/fury_bolt.json:light.
- Muzzle — bone median_sulcus, offset 0 / 0.05 / -0.2, glow_texture bookofdragons:textures/entity/dragon/vfx/nightfury_mouth_glow.png, glow_alpha 1, glow size 0.06 / 0.35, palette color 255 / 255 / 255, alpha 0.9 / color 225 / 195 / 255, alpha 0.55 / color 160 / 100 / 255, alpha 0.3 / color 90 / 45 / 190, alpha 0.12. attacks/fury_bolt.json:muzzle.
- Emitter 1 — kind projectile, emission shape point, count 1, sim speed 4, lifetime_ticks 80, grow_in_ticks 0, movement type wind, carry 0.15, render type model, model plasma_bolt, texture bookofdragons:textures/projectiles/plasma_bolt, frames 1, frame_ticks 2, size 0.45 / 1, blend emissive, roll_speed 9. attacks/fury_bolt.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase charge, charge_scale count on, size on, emission shape line, radius 0.18, spread 0 / 0.015 / 0, count 6, rate_ticks 1, direction outward, sim speed 0.04, lifetime_ticks 8, grow_in_ticks 2, initial_temperature 1, cooling_rate 0.08, cooling_shrink on, flicker 0.3, movement type wind, carry 0.15, render type pixel_quad, blend additive, size 0.065 / 0, spin on, snap 32, palette color 255 / 255 / 255, alpha 0.9 / color 220 / 190 / 255, alpha 0.8 / color 170 / 110 / 255, alpha 0.6 / color 110 / 60 / 200, alpha 0.35. attacks/fury_bolt.json:emitters[1].
- Emitter 3 — kind visual, anchor source, phase release, emission shape sphere, radius 0.2, count 28, rate_ticks 1, direction outward, sim speed 0.35, lifetime_ticks 9, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.11, cooling_shrink on, flicker 0, movement type wind, carry 0.15, render type pixel_quad, blend additive, size 0.375 / 0, spin off, snap 16, palette color 255 / 255 / 255, alpha 1 / color 230 / 205 / 255, alpha 0.8 / color 170 / 110 / 255, alpha 0.5 / color 80 / 40 / 160, alpha 0.2. attacks/fury_bolt.json:emitters[2].
- Emitter 4 — kind visual, anchor source, phase fire, charge_scale count on, size off, emission shape point, spread 0.08 / 0.08 / 0.15, count 1, rate_ticks 3, direction forward, radius 0.38, sim speed 0.09, lifetime_ticks 15, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.06, cooling_shrink off, flicker 0, movement type turbulence, amount 0.01, noise_scale 0.15 / type drag, factor 0.955 / type wind, carry 0.15, render type pixel_quad, blend alpha, size 0.1 / 0, spin off, snap 16, palette color 190 / 160 / 230, alpha 0.45 / color 120 / 100 / 150, alpha 0.3 / color 70 / 60 / 90, alpha 0.15. attacks/fury_bolt.json:emitters[3].
- Emitter 5 — kind visual, anchor projectile, emission shape point, spread 0.05 / 0.05 / 0.05, count 2, rate_ticks 1, sim speed 4, lifetime_ticks 20, grow_in_ticks 20, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.92 / type wind, carry 0.15, render type pixel_quad, blend additive, size 0.5 / 0, palette color 255 / 255 / 255, alpha 0.6 / color 225 / 195 / 255, alpha 0.5 / color 170 / 110 / 255, alpha 0.4 / color 110 / 60 / 200, alpha 0.3 / color 50 / 25 / 90, alpha 0.15. attacks/fury_bolt.json:emitters[4].
- Emitter 6 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 4, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.2, cooling_shrink off, flicker 0, movement type wind, carry 0.15, render type pixel_quad, shader_alpha 1.0, blend additive, size 3.2 / 0, spin off, curves size 0.0 / 0.6 / 0.3 / 1.0 / 1.0 / 1.25, alpha 0.0 / 1.0 / 1.0 / 0.0, palette color 255 / 255 / 255, alpha 0.9 / color 225 / 200 / 255, alpha 0.6. attacks/fury_bolt.json:emitters[5].
- Emitter 7 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 18, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type wind, carry 0.15, render type billboard, texture bookofdragons:fury_fireball, frames 9, frame_ticks 0, blend alpha, size 5.0 / 0, curves size 0.0 / 0.55 / 0.25 / 1.0 / 1.0 / 1.1, emissive_until 0.55. attacks/fury_bolt.json:emitters[6].
- Emitter 8 — kind visual, anchor impact, emission shape sphere, radius 1.3, count 3, rate_ticks 1, direction outward, sim speed 0.05, lifetime_ticks 16, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.85 / type wind, carry 0.15, render type billboard, texture bookofdragons:fury_fireball, frames 9, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.4 / 0.3 / 1.0 / 1.0 / 1.15, emissive_until 0.55, spin on. attacks/fury_bolt.json:emitters[7].
- Emitter 9 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction forward, axis up, sim speed 0.03, lifetime_ticks 12, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.8 / type wind, carry 0.15, render type billboard, texture bookofdragons:fury_shockwave, frames 8, frame_ticks 0, blend additive, size 9.0 / 0, curves size 0.0 / 0.7 / 1.0 / 1.15, flat on, shader_alpha 1.0, min_power 0.9. attacks/fury_bolt.json:emitters[8].
- Emitter 10 — kind visual, anchor impact, emission shape ring, radius 0.7, count 36, rate_ticks 1, direction outward, axis up, sim speed 0.45, lifetime_ticks 26, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.04, cooling_shrink off, flicker 0, movement type drag, factor 0.86 / type buoyancy, amount 0.006 / type wind, carry 1, render type pixel_quad, blend alpha, emissive off, size 0.6 / 0, spin on, curves size 0.0 / 0.4 / 0.4 / 1.0 / 1.0 / 1.5, alpha 0.0 / 0.0 / 0.2 / 0.8 / 1.0 / 0.0, palette color 120 / 110 / 120, alpha 0.4 / color 95 / 90 / 98, alpha 0.3 / color 70 / 68 / 74, alpha 0.2, min_power 0.9. attacks/fury_bolt.json:emitters[9].
- Emitter 11 — kind visual, anchor impact, emission shape sphere, radius 0.4, count 50, rate_ticks 1, direction outward, sim speed 0.75, lifetime_ticks 20, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.93 / type gravity, amount 0.045 / type wind, carry 0.15, render type billboard, texture bookofdragons:fury_spark, frames 4, frame_ticks 0, blend additive, size 0.35 / 0, shader_alpha 1.0. attacks/fury_bolt.json:emitters[10].
- Emitter 12 — kind visual, anchor impact, emission shape sphere, radius 1.0, count 24, rate_ticks 1, direction outward, sim speed 0.3, lifetime_ticks 32, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.95 / type gravity, amount 0.02 / type turbulence, amount 0.03, noise_scale 0.8 / type wind, carry 0.15, render type billboard, texture bookofdragons:fury_spark, frames 4, frame_ticks 0, blend additive, size 0.25 / 0, shader_alpha 1.0. attacks/fury_bolt.json:emitters[11].
- Emitter 13 — kind visual, anchor impact, emission shape sphere, radius 1.1, count 8, rate_ticks 1, direction outward, sim speed 0.08, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.025 / type turbulence, amount 0.015, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:fury_smoke, frames 8, frame_ticks 0, blend alpha, size 3.2 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.3, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/fury_bolt.json:emitters[12].
- Emitter 14 — kind visual, anchor impact, emission shape point, spread 0.3 / 0.3 / 0, count 3, rate_ticks 1, direction forward, axis up, sim speed 0.16, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.02 / type turbulence, amount 0.01, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:fury_smoke, frames 8, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.4, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/fury_bolt.json:emitters[13].

**gas_breath**

- Delivery — type stream, windup_ticks 6, fire_rate 4, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/gas_breath.json:delivery.
- Collision — damage 2.0, fire_seconds 0. attacks/gas_breath.json:collision.
- Impact — type slide, bounciness 0.0, friction 0.95, max_bounces 50, lifetime_ticks 400, fade_rate 0.005. attacks/gas_breath.json:impact.
- Emitter 1 — kind projectile, emission shape sphere, radius 0.4, count 1, rate_ticks 4, sim speed 0.5, lifetime_ticks 400, grow_in_ticks 20, initial_temperature 1.0, cooling_rate 0.0025, cooling_shrink off, flicker 0.0, movement type drag, factor 0.97 / type gravity, amount 0.02 / type wind, carry 1, render type billboard, texture bookofdragons:zipple_gas, frames 9, frame_ticks 0, blend alpha, size 3.0 / 0, spin on, emissive off, curves alpha 0.0 / 0.0 / 0.04 / 0.8 / 0.7 / 0.65 / 1.0 / 0.0. attacks/gas_breath.json:emitters[0].
- Emitter 2 — kind visual, anchor source, emission shape sphere, radius 0.5, spread 0.1 / 0.1 / 0.1, count 6, rate_ticks 1, sim speed 0.5, lifetime_ticks 300, grow_in_ticks 20, initial_temperature 1.0, cooling_rate 0.0025, cooling_shrink off, flicker 0.05, collide on, movement type drag, factor 0.95 / type gravity, amount 0.008 / type turbulence, amount 0.03, noise_scale 0.7 / type wind, carry 1, render type billboard, texture bookofdragons:zipple_gas, frames 9, frame_ticks 0, blend alpha, size 2.0 / 0, spin on, emissive off, curves alpha 0.0 / 0.0 / 0.04 / 0.8 / 0.7 / 0.65 / 1.0 / 0.0. attacks/gas_breath.json:emitters[1].

**gas_ignition**

- Delivery — type charged, charge_time_ticks 40, min_scale 0.0, max_scale 0.0, cooldown_ticks 60. attacks/gas_ignition.json:delivery.
- Collision — damage 0.0, fire_seconds 0. attacks/gas_ignition.json:collision.
- Impact — type explosion, min_power 1.5, max_power 3.0, breaks_blocks off, sets_fire on. attacks/gas_ignition.json:impact.
- Light — level 15, source off, projectile off, impact_level 15, impact_ttl_ticks 16. attacks/gas_ignition.json:light.
- Emitter 1 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 4, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.2, cooling_shrink off, flicker 0, movement type wind, carry 1, render type pixel_quad, shader_alpha 1.0, blend additive, size 3.2 / 0, spin off, curves size 0.0 / 0.6 / 0.3 / 1.0 / 1.0 / 1.25, alpha 0.0 / 1.0 / 1.0 / 0.0, palette color 255 / 250 / 220, alpha 0.9 / color 255 / 200 / 110, alpha 0.6. attacks/gas_ignition.json:emitters[0].
- Emitter 2 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 18, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type wind, carry 1, render type billboard, texture bookofdragons:magma_fireball, frames 9, frame_ticks 0, blend alpha, size 5.0 / 0, curves size 0.0 / 0.55 / 0.25 / 1.0 / 1.0 / 1.1, emissive_until 0.55. attacks/gas_ignition.json:emitters[1].
- Emitter 3 — kind visual, anchor impact, emission shape sphere, radius 1.3, count 3, rate_ticks 1, direction outward, sim speed 0.05, lifetime_ticks 16, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.85 / type wind, carry 1, render type billboard, texture bookofdragons:magma_fireball, frames 9, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.4 / 0.3 / 1.0 / 1.0 / 1.15, emissive_until 0.55, spin on. attacks/gas_ignition.json:emitters[2].
- Emitter 4 — kind visual, anchor impact, emission shape sphere, radius 0.4, count 50, rate_ticks 1, direction outward, sim speed 0.75, lifetime_ticks 20, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.93 / type gravity, amount 0.045 / type wind, carry 1, render type billboard, texture bookofdragons:magma_spark, frames 4, frame_ticks 0, blend additive, size 0.35 / 0, shader_alpha 1.0. attacks/gas_ignition.json:emitters[3].
- Emitter 5 — kind visual, anchor impact, emission shape sphere, radius 1.0, count 24, rate_ticks 1, direction outward, sim speed 0.3, lifetime_ticks 32, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.95 / type gravity, amount 0.02 / type turbulence, amount 0.03, noise_scale 0.8 / type wind, carry 1, render type billboard, texture bookofdragons:magma_spark, frames 4, frame_ticks 0, blend additive, size 0.25 / 0, shader_alpha 1.0. attacks/gas_ignition.json:emitters[4].
- Emitter 6 — kind visual, anchor impact, emission shape sphere, radius 1.1, count 8, rate_ticks 1, direction outward, sim speed 0.08, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.025 / type turbulence, amount 0.015, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:magma_smoke, frames 8, frame_ticks 0, blend alpha, size 3.2 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.3, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/gas_ignition.json:emitters[5].
- Emitter 7 — kind visual, anchor impact, emission shape point, spread 0.3 / 0.3 / 0, count 3, rate_ticks 1, direction forward, axis up, sim speed 0.16, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.02 / type turbulence, amount 0.01, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:magma_smoke, frames 8, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.4, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/gas_ignition.json:emitters[6].

**lightning_beam**

- Delivery — type stream, windup_ticks 4, fire_rate 5, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/lightning_beam.json:delivery.
- Collision — damage 8.0, fire_seconds 0. attacks/lightning_beam.json:collision.
- Impact — type none. attacks/lightning_beam.json:impact.
- Light — level 13, source on, projectile on, every_ticks 2, ttl_ticks 3, spacing 2, max_points 8. attacks/lightning_beam.json:light.
- Emitter 1 — kind projectile, emission shape point, count 1, rate_ticks 4, sim speed 3.0, lifetime_ticks 20, grow_in_ticks 0, movement empty, render type beam, inner_color 204 / 229 / 255, outer_color 102 / 153 / 255. attacks/lightning_beam.json:emitters[0].

**magmaball**

- Delivery — type charged, charge_time_ticks 40, min_scale 0.5, max_scale 1.5, cooldown_ticks 60. attacks/magmaball.json:delivery.
- Collision — damage 8.0, fire_seconds 5. attacks/magmaball.json:collision.
- Impact — type explosion, min_power 1.5, max_power 5.0, breaks_blocks on, sets_fire on. attacks/magmaball.json:impact.
- Light — level 12, source on, projectile on, every_ticks 2, ttl_ticks 4, spacing 2, max_points 6, impact_level 15, impact_ttl_ticks 16. attacks/magmaball.json:light.
- Emitter 1 — kind projectile, emission shape point, count 1, sim speed 1.0, lifetime_ticks 120, grow_in_ticks 0, movement type gravity, amount 0.04 / type wind, carry 0.25, render type model, model magma_shot, texture bookofdragons:textures/projectiles/magma_shot, frames 1, frame_ticks 2, size 0.8 / 1.6, blend glow, roll_speed 4. attacks/magmaball.json:emitters[0].
- Emitter 2 — kind visual, anchor projectile, emission shape point, spread 0.05 / 0.05 / 0.05, count 2, rate_ticks 1, sim speed 1.0, lifetime_ticks 20, grow_in_ticks 20, initial_temperature 1.0, cooling_rate 0.05, cooling_shrink on, flicker 0.0, movement type drag, factor 0.92 / type buoyancy, amount 0.02 / type wind, carry 1, render type pixel_quad, blend additive, size 0.4 / 0.0, palette color 255 / 230 / 150, alpha 1.0 / color 255 / 140 / 40, alpha 0.9 / color 200 / 70 / 20, alpha 0.7 / color 90 / 35 / 15, alpha 0.3. attacks/magmaball.json:emitters[1].
- Emitter 3 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 4, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.2, cooling_shrink off, flicker 0, movement type wind, carry 0.25, render type pixel_quad, shader_alpha 1.0, blend additive, size 3.2 / 0, spin off, curves size 0.0 / 0.6 / 0.3 / 1.0 / 1.0 / 1.25, alpha 0.0 / 1.0 / 1.0 / 0.0, palette color 255 / 250 / 220, alpha 0.9 / color 255 / 200 / 110, alpha 0.6. attacks/magmaball.json:emitters[2].
- Emitter 4 — kind visual, anchor impact, emission shape point, count 1, rate_ticks 1, direction outward, sim speed 0, lifetime_ticks 18, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type wind, carry 0.25, render type billboard, texture bookofdragons:magma_fireball, frames 9, frame_ticks 0, blend alpha, size 5.0 / 0, curves size 0.0 / 0.55 / 0.25 / 1.0 / 1.0 / 1.1, emissive_until 0.55. attacks/magmaball.json:emitters[3].
- Emitter 5 — kind visual, anchor impact, emission shape sphere, radius 1.3, count 3, rate_ticks 1, direction outward, sim speed 0.05, lifetime_ticks 16, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.85 / type wind, carry 0.25, render type billboard, texture bookofdragons:magma_fireball, frames 9, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.4 / 0.3 / 1.0 / 1.0 / 1.15, emissive_until 0.55, spin on. attacks/magmaball.json:emitters[4].
- Emitter 6 — kind visual, anchor impact, emission shape sphere, radius 0.4, count 50, rate_ticks 1, direction outward, sim speed 0.75, lifetime_ticks 20, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.93 / type gravity, amount 0.045 / type wind, carry 0.25, render type billboard, texture bookofdragons:magma_spark, frames 4, frame_ticks 0, blend additive, size 0.35 / 0, shader_alpha 1.0. attacks/magmaball.json:emitters[5].
- Emitter 7 — kind visual, anchor impact, emission shape sphere, radius 1.0, count 24, rate_ticks 1, direction outward, sim speed 0.3, lifetime_ticks 32, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.95 / type gravity, amount 0.02 / type turbulence, amount 0.03, noise_scale 0.8 / type wind, carry 0.25, render type billboard, texture bookofdragons:magma_spark, frames 4, frame_ticks 0, blend additive, size 0.25 / 0, shader_alpha 1.0. attacks/magmaball.json:emitters[6].
- Emitter 8 — kind visual, anchor impact, emission shape sphere, radius 1.1, count 8, rate_ticks 1, direction outward, sim speed 0.08, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.025 / type turbulence, amount 0.015, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:magma_smoke, frames 8, frame_ticks 0, blend alpha, size 3.2 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.3, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/magmaball.json:emitters[7].
- Emitter 9 — kind visual, anchor impact, emission shape point, spread 0.3 / 0.3 / 0, count 3, rate_ticks 1, direction forward, axis up, sim speed 0.16, lifetime_ticks 70, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.05, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type buoyancy, amount 0.02 / type turbulence, amount 0.01, noise_scale 0.4 / type wind, carry 1, render type billboard, texture bookofdragons:magma_smoke, frames 8, frame_ticks 0, blend alpha, size 2.6 / 0, curves size 0.0 / 0.5 / 0.3 / 1.0 / 1.0 / 1.4, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.45 / 0.9 / 1.0 / 0.0, emissive_until 0.12, spin on. attacks/magmaball.json:emitters[8].

**precise_beam**

- Delivery — type stream, windup_ticks 4, fire_rate 1, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/precise_beam.json:delivery.
- Collision — damage 5, fire_seconds 5. attacks/precise_beam.json:collision.
- Impact — type extinguish. attacks/precise_beam.json:impact.
- Light — level 15, source on, projectile on, every_ticks 2, ttl_ticks 4, spacing 2, max_points 10. attacks/precise_beam.json:light.
- Muzzle — bone tongue, offset 0 / 0.05 / -0.3, glow_texture bookofdragons:textures/entity/dragon/vfx/deadly_nadder_mouth_glow.png, glow_alpha 1, glow size 0.075 / 0.3, palette color 255 / 255 / 255, alpha 0.9 / color 255 / 225 / 120, alpha 0.55 / color 255 / 140 / 40, alpha 0.3 / color 200 / 60 / 20, alpha 0.12. attacks/precise_beam.json:muzzle.
- Emitter 1 — kind projectile, emission shape point, radius 0.1, count 5, rate_ticks 1, spread 0.18 / 0 / 1, sim speed 2, lifetime_ticks 30, grow_in_ticks 4, initial_temperature 1, cooling_rate 0.02, cooling_shrink on, flicker 0, movement type drag, factor 0.97 / type turbulence, amount 0.08, noise_scale 0.95 / type wind, carry 0.2, render type billboard, texture bookofdragons:nadder_spark, frames 6, blend additive, size 1.19 / 0, spin on, shader_alpha 1.0. attacks/precise_beam.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase charge, charge_scale count on, size on, emission shape line, radius 0.5, spread 0 / 0.08 / 0, count 4, rate_ticks 1, direction outward, sim speed 0.3, lifetime_ticks 7, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.14, cooling_shrink on, flicker 0, movement type drag, factor 0.905 / type buoyancy, amount 0.036 / type wind, carry 1, render type pixel_quad, shader_alpha 1.0, blend additive, size 0.125 / 0, spin off, snap 32, palette color 255 / 255 / 255, alpha 0.9 / color 255 / 225 / 80, alpha 0.8 / color 255 / 150 / 40, alpha 0.6 / color 210 / 50 / 30, alpha 0.3. attacks/precise_beam.json:emitters[1].
- Emitter 3 — kind visual, anchor source, phase fire, emission shape sphere, radius 0.05, spread 0.01 / 0.01 / 1.17, count 16, rate_ticks 1, sim speed 2, lifetime_ticks 20, grow_in_ticks 5, initial_temperature 1, cooling_rate 0.02, cooling_shrink on, flicker 0.12, movement type drag, factor 0.94 / type turbulence, amount 0.035, noise_scale 1 / type wind, carry 0.2, render type billboard, texture bookofdragons:nadder_spark, frames 6, blend additive, size 1.29 / 0, spin on, shader_alpha 1.0, charge_scale count off. attacks/precise_beam.json:emitters[2].
- Emitter 4 — kind visual, anchor source, phase fire, emission shape sphere, radius 0.04, spread 0.05 / 0.05 / 0.25, count 3, rate_ticks 1, sim speed 2.8, lifetime_ticks 13, grow_in_ticks 0, initial_temperature 1, cooling_rate 0.06, cooling_shrink on, flicker 0.3, movement type turbulence, amount 0.5, noise_scale 2 / type gravity, amount 0.05 / type drag, factor 0.93 / type wind, carry 0.2, render type pixel_quad, shader_alpha 1.0, blend additive, size 0.07 / 0, snap 32, spin off, palette color 255 / 255 / 255, alpha 1 / color 255 / 240 / 150, alpha 1 / color 255 / 170 / 60, alpha 0.9 / color 200 / 70 / 30, alpha 0.4. attacks/precise_beam.json:emitters[3].

**standard_flame**

- Delivery — type stream, windup_ticks 8, fire_rate 4, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/standard_flame.json:delivery.
- Collision — damage 4, fire_seconds 5, pierce 1. attacks/standard_flame.json:collision.
- Impact — type extinguish / type slide, bounciness 0, friction 0.95, max_bounces 50, lifetime_ticks 60, fade_rate 0.01, sets_fire on. attacks/standard_flame.json:impact.
- Light — level 14, source on, projectile on, every_ticks 2, ttl_ticks 4, spacing 2, max_points 8. attacks/standard_flame.json:light.
- Muzzle — bone tongue, offset 0 / 0 / 0. attacks/standard_flame.json:muzzle.
- Emitter 1 — kind projectile, emission shape point, count 2, rate_ticks 4, spread 0.295 / 0.375 / 1.6, radius 0, sim speed 1.5, lifetime_ticks 20, grow_in_ticks 10, initial_temperature 1, cooling_rate 0.031, cooling_shrink on, flicker 0, movement type drag, factor 0.94 / type gravity, amount 0.02 / type wind, carry 0.6, render type pixel_quad, blend additive, size 0.5 / 0, palette color 255 / 195 / 60, alpha 1 / color 255 / 130 / 20, alpha 0.98 / color 235 / 60 / 15, alpha 0.95 / color 190 / 35 / 12, alpha 0.85 / color 135 / 25 / 12, alpha 0.65 / color 90 / 40 / 30, alpha 0.45 / color 55 / 45 / 45, alpha 0.25 / color 25 / 22 / 22, alpha 0.08, spin on, snap 12. attacks/standard_flame.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase fire, emission shape point, radius 0.12, spread 0.04 / 0.04 / 1.5, count 9, rate_ticks 1, flare 0, sim speed 1.63, lifetime_ticks 32, grow_in_ticks 5, initial_temperature 1, cooling_rate 0.04, cooling_shrink on, flicker 0.1, movement type gravity, amount 0.041 / type turbulence, amount 0.03, noise_scale 0.5 / type drag, factor 0.95 / type wind, carry 0.6, render type billboard, texture bookofdragons:nightmare_gel, frames 8, frame_ticks 0, blend alpha, size 1.8 / 0, spin on, emissive on, emissive_until 0.7, curves size 0.0 / 0.35 / 0.3 / 0.8 / 1.0 / 1.0, alpha 0.0 / 1.0 / 0.8 / 1.0 / 1.0 / 0.0, charge_scale count off. attacks/standard_flame.json:emitters[1].
- Emitter 3 — kind visual, anchor projectile, phase fire, emission shape point, radius 0.3, spread 0.3 / 0.3 / 0, count 1, rate_ticks 5, sim speed 0.15, lifetime_ticks 40, grow_in_ticks 1, initial_temperature 0.3, cooling_rate 0.01, cooling_shrink off, flicker 0, movement type drag, factor 0.9 / type gravity, amount -0.012 / type wind, carry 0.6, render type billboard, texture bookofdragons:nightmare_soot, frames 2, frame_ticks 0, blend alpha, size 2.4 / 0, spin on, emissive off, curves size 0.0 / 0.9 / 1.0 / 1.4, alpha 0.0 / 0.0 / 0.15 / 0.95 / 0.7 / 0.85 / 1.0 / 0.0. attacks/standard_flame.json:emitters[2].
- Emitter 4 — kind visual, anchor projectile, phase fire, emission shape point, spread 0.06 / 0.28 / 0.47, count 2, rate_ticks 1, direction forward, radius 0.76, sim speed 1.26, lifetime_ticks 16, grow_in_ticks 1, initial_temperature 1, cooling_rate 0.06, cooling_shrink on, flicker 0.15, movement type drag, factor 0.94 / type gravity, amount 0.045 / type turbulence, amount 0.16, noise_scale 0.5 / type wind, carry 0.6, render type pixel_quad, blend additive, size 0.18 / 0, palette color 255 / 185 / 50, alpha 1 / color 255 / 110 / 20, alpha 0.9 / color 215 / 45 / 15, alpha 0.75 / color 140 / 25 / 10, alpha 0.45 / color 45 / 15 / 8, alpha 0.15, spin on. attacks/standard_flame.json:emitters[3].
- Emitter 5 — kind visual, anchor source, phase charge, charge_scale count on, size on, emission shape line, radius 0.25, spread 0.05 / 0.04 / 0.05, count 3, rate_ticks 1, direction forward, sim speed 0.08, lifetime_ticks 20, grow_in_ticks 4, initial_temperature 0.8, cooling_rate 0.04, cooling_shrink off, flicker 0, movement type drag, factor 0.88 / type gravity, amount 0.04 / type wind, carry 0.6, render type pixel_quad, blend alpha, size 0.28 / 0, palette color 120 / 65 / 35, alpha 0.65 / color 80 / 72 / 68, alpha 0.55 / color 60 / 54 / 50, alpha 0.42 / color 45 / 40 / 38, alpha 0.28 / color 28 / 25 / 24, alpha 0.1, spin on. attacks/standard_flame.json:emitters[4].

**terror_flame**

- Delivery — type stream, windup_ticks 4, fire_rate 2, max_duration_ticks 60, cooldown_ticks 60, fuel max 60, drain_per_tick 1, regen_per_sec 10, recharge_ticks 100. attacks/terror_flame.json:delivery.
- Reach — 2. attacks/terror_flame.json:reach.
- Collision — damage 1, fire_seconds 2. attacks/terror_flame.json:collision.
- Impact — type extinguish / type slide, bounciness 0, friction 0.95, max_bounces 30, lifetime_ticks 30, fade_rate 0.02, sets_fire on. attacks/terror_flame.json:impact.
- Light — level 6, source off, projectile on, every_ticks 3, ttl_ticks 6, spacing 1, max_points 2. attacks/terror_flame.json:light.
- Muzzle — bone Tongue, offset 0 / 0 / -0.04, glow_alpha 0.55, glow size 0.03 / 0.09, palette color 210 / 236 / 255, alpha 0.75 / color 110 / 170 / 255, alpha 0.5 / color 80 / 110 / 230, alpha 0.2. attacks/terror_flame.json:muzzle.
- Emitter 1 — kind projectile, emission shape point, spread 0.05 / 0.05 / 1, count 3, rate_ticks 4, direction forward, radius 0.11, flare 0, axis fire, sim speed 0.35, lifetime_ticks 20, grow_in_ticks 5, initial_temperature 1, cooling_rate 0.07, cooling_shrink on, flicker 0.15, movement type turbulence, amount 0.03, noise_scale 0.5 / type gravity, amount -0.012 / type wind, carry 0.6, render type billboard, texture bookofdragons:terror_lick, frames 6, blend additive, size 0.264 / 0, spin off. attacks/terror_flame.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase fire, emission shape point, spread 0.035 / 0.03 / 1.5, count 5, rate_ticks 1, direction forward, sim speed 0.35, lifetime_ticks 30, grow_in_ticks 5, initial_temperature 1, cooling_rate 0.075, cooling_shrink off, flicker 0.12, movement type turbulence, amount 0.045, noise_scale 0.5 / type gravity, amount -0.018 / type wind, carry 0.6, render type billboard, texture bookofdragons:terror_lick, frames 6, blend additive, size 0.216 / 0, spin off. attacks/terror_flame.json:emitters[1].

**wd_rings**

- Delivery — type stream, windup_ticks 6, fire_rate 3, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/wd_rings.json:delivery.
- Collision — damage 6.0, fire_seconds 0. attacks/wd_rings.json:collision.
- Impact — type none. attacks/wd_rings.json:impact.
- Emitter 1 — kind projectile, emission shape point, count 1, rate_ticks 6, sim speed 0.8, lifetime_ticks 30, grow_in_ticks 20, initial_temperature 1.0, cooling_rate 0.033, cooling_shrink on, flicker 0.0, movement type drag, factor 0.97 / type wind, carry 0.4, render type pixel_quad, blend additive, size 0.7 / 0.0, palette color 255 / 200 / 160, alpha 1.0 / color 255 / 110 / 60, alpha 0.95 / color 200 / 50 / 30, alpha 0.8 / color 110 / 20 / 10, alpha 0.4. attacks/wd_rings.json:emitters[0].
- Emitter 2 — kind visual, anchor source, emission shape disc, radius 0.8, spread 0.05 / 0.05 / 0.05, count 10, rate_ticks 3, sim speed 0.8, lifetime_ticks 30, grow_in_ticks 20, initial_temperature 1.0, cooling_rate 0.04, cooling_shrink on, flicker 0.1, movement type drag, factor 0.96 / type turbulence, amount 0.02, noise_scale 0.5 / type wind, carry 0.4, render type pixel_quad, blend additive, size 0.4 / 0.0, palette color 255 / 200 / 160, alpha 1.0 / color 255 / 110 / 60, alpha 0.95 / color 200 / 50 / 30, alpha 0.8 / color 110 / 20 / 10, alpha 0.4. attacks/wd_rings.json:emitters[1].

**whispering_fire**

- Delivery — type stream, windup_ticks 8, fire_rate 3, max_duration_ticks 200, cooldown_ticks 40, fuel max 100, drain_per_tick 1, regen_per_sec 20, recharge_ticks 100. attacks/whispering_fire.json:delivery.
- Collision — damage 6.0, fire_seconds 5. attacks/whispering_fire.json:collision.
- Impact — type extinguish / type slide, bounciness 0, friction 0.95, max_bounces 50, lifetime_ticks 60, fade_rate 0.01, sets_fire on. attacks/whispering_fire.json:impact.
- Light — level 12, source on, projectile on, every_ticks 2, ttl_ticks 4, spacing 2, max_points 8. attacks/whispering_fire.json:light.
- Muzzle — bone lower_jaw, offset 0 / 0 / -0.12. attacks/whispering_fire.json:muzzle.
- Emitter 1 — kind projectile, emission shape point, count 1, rate_ticks 3, sim speed 1.3, lifetime_ticks 32, grow_in_ticks 6, initial_temperature 1.0, cooling_rate 0.025, cooling_shrink on, flicker 0.0, movement type drag, factor 0.97 / type wind, carry 0.6, render type billboard, texture bookofdragons:wd_core, frames 8, blend additive, size 1.08 / 0.0, spin on, shader_alpha 1.0. attacks/whispering_fire.json:emitters[0].
- Emitter 2 — kind visual, anchor source, phase charge, charge_scale count on, size on, emission shape ring, radius 0.55, count 10, rate_ticks 1, direction inward, sim speed 0.07, lifetime_ticks 8, grow_in_ticks 0, initial_temperature 1.0, cooling_rate 0.1, cooling_shrink on, flicker 0.25, movement type wind, carry 0.6, render type pixel_quad, shader_alpha 1.0, blend additive, size 0.12 / 0.0, spin off, snap 32, palette color 255 / 245 / 215, alpha 0.9 / color 255 / 180 / 70, alpha 0.8 / color 230 / 90 / 25, alpha 0.55 / color 140 / 40 / 15, alpha 0.3. attacks/whispering_fire.json:emitters[1].
- Emitter 3 — kind visual, anchor source, phase release, emission shape sphere, radius 0.3, count 30, rate_ticks 1, direction outward, sim speed 0.32, lifetime_ticks 9, grow_in_ticks 0, initial_temperature 1.0, cooling_rate 0.11, cooling_shrink on, flicker 0.1, movement type drag, factor 0.85 / type wind, carry 0.6, render type pixel_quad, shader_alpha 1.0, blend additive, size 0.35 / 0.0, spin off, snap 16, palette color 255 / 250 / 230, alpha 1.0 / color 255 / 200 / 90, alpha 0.85 / color 240 / 110 / 30, alpha 0.55 / color 120 / 35 / 12, alpha 0.2. attacks/whispering_fire.json:emitters[2].
- Emitter 4 — kind visual, anchor source, emission shape disc, radius 0.12, spread 0.04 / 0.04 / 0.3, count 7, rate_ticks 1, sim speed 1.3, lifetime_ticks 26, grow_in_ticks 6, initial_temperature 1.0, cooling_rate 0.04, cooling_shrink on, flicker 0.15, movement type drag, factor 0.955 / type turbulence, amount 0.03, noise_scale 0.7 / type wind, carry 0.6, render type billboard, texture bookofdragons:wd_core, frames 8, blend additive, size 0.81 / 0.0, spin on, shader_alpha 1.0. attacks/whispering_fire.json:emitters[3].
- Emitter 5 — kind visual, anchor source, emission shape ring, radius 0.22, count 28, rate_ticks 3, flare 0.07, sim speed 1.2, lifetime_ticks 28, grow_in_ticks 0, initial_temperature 1.0, cooling_rate 0.03, cooling_shrink off, flicker 0.08, movement type drag, factor 0.935 / type turbulence, amount 0.008, noise_scale 0.5 / type wind, carry 0.6, render type billboard, texture bookofdragons:wd_arc, frames 6, blend additive, size 0.432 / 0.0, spin off, curves size 0.0 / 0.4 / 0.2 / 1.0 / 1.0 / 0.55, alpha 0.0 / 0.0 / 0.08 / 1.0 / 0.7 / 0.8 / 1.0 / 0.0, shader_alpha 1.0. attacks/whispering_fire.json:emitters[4].
- Emitter 6 — kind visual, anchor source, emission shape ring, radius 0.35, count 36, rate_ticks 3, flare 0.12, sim speed 1.15, lifetime_ticks 30, grow_in_ticks 0, initial_temperature 0.85, cooling_rate 0.03, cooling_shrink off, flicker 0.1, movement type drag, factor 0.935 / type turbulence, amount 0.012, noise_scale 0.5 / type wind, carry 0.6, render type billboard, texture bookofdragons:wd_arc, frames 6, blend additive, size 0.504 / 0.0, spin off, curves size 0.0 / 0.35 / 0.25 / 1.0 / 1.0 / 0.6, alpha 0.0 / 0.0 / 0.1 / 0.95 / 0.65 / 0.7 / 1.0 / 0.0, shader_alpha 1.0. attacks/whispering_fire.json:emitters[5].
- Emitter 7 — kind visual, anchor source, emission shape sphere, radius 0.2, spread 0.2 / 0.2 / 0.4, count 3, rate_ticks 1, sim speed 0.9, lifetime_ticks 40, grow_in_ticks 0, initial_temperature 1.0, cooling_rate 0.022, cooling_shrink on, flicker 0.35, movement type drag, factor 0.96 / type buoyancy, amount 0.01 / type turbulence, amount 0.08, noise_scale 1.2 / type wind, carry 1, render type pixel_quad, shader_alpha 1.0, blend additive, size 0.07 / 0.0, spin off, snap 32, palette color 255 / 255 / 235, alpha 1.0 / color 255 / 220 / 120, alpha 1.0 / color 255 / 140 / 40, alpha 0.9 / color 190 / 60 / 20, alpha 0.6. attacks/whispering_fire.json:emitters[6].
- Emitter 8 — kind visual, anchor projectile, emission shape point, spread 0.15 / 0.15 / 0.15, count 1, rate_ticks 2, direction none, sim speed 0.0, lifetime_ticks 34, grow_in_ticks 0, initial_temperature 1.0, cooling_rate 0.03, cooling_shrink off, flicker 0.0, movement type buoyancy, amount 0.012 / type turbulence, amount 0.02, noise_scale 0.4 / type drag, factor 0.9 / type wind, carry 1, render type billboard, texture bookofdragons:wd_smoke, frames 2, blend alpha, size 0.99 / 0.0, spin on, curves size 0.0 / 0.3 / 0.4 / 1.0 / 1.0 / 1.4, alpha 0.0 / 0.0 / 0.2 / 0.9 / 1.0 / 0.0, emissive off. attacks/whispering_fire.json:emitters[7].

#### Spawn conditions, limits and global overrides

Filters sharing a habitat belong to that habitat. A group or weight on a habitat overrides the species default. Worlds and dimensions use identifiers; distances are in blocks, ages in game days where specified, time intervals in ticks. SpawnRule.java:156, SpawnRule.java:188, SpawnRule.java:206, FaunaSpawner.java:198.

**spawn_settings**

- enabled — on. spawn_settings.json:enabled.
- period_ticks — 1200. spawn_settings.json:period_ticks.
- roostless_cap — 14. spawn_settings.json:roostless_cap.
- roostless_radius — 512. spawn_settings.json:roostless_radius.
- per_extra_player — 3. spawn_settings.json:per_extra_player.
- density_cap — 10. spawn_settings.json:density_cap.
- density_radius — 256. spawn_settings.json:density_radius.
- species_share — 0.35. spawn_settings.json:species_share.
- abundance — region_blocks 512, days 3, floor 0, tide_floor 0.4. spawn_settings.json:abundance.
- despawn — safe_radius 64, unwatched_ticks 6000, chance_per_tick 0.0005. spawn_settings.json:despawn.
- guard — sight_margin 8, home_radius 192, lived_ticks 36000. spawn_settings.json:guard.

**deadly_nadder**

- entity — deadlynadder. spawn/deadly_nadder.json:entity.
- weight — 45. spawn/deadly_nadder.json:weight.
- group — min 1, max 2. spawn/deadly_nadder.json:group.
- radius_cap — radius 128, max 4. spawn/deadly_nadder.json:radius_cap.
- Habitat forest — conditions biome #bookofdragons:forests / #bookofdragons:jungles / minecraft:cherry_grove / temperature min 0.5 / sky exposed. spawn/deadly_nadder.json:where.forest.
- Habitat flowers — weight 40, group min 2, max 3, conditions biome minecraft:flower_forest / minecraft:meadow / minecraft:sunflower_plains / minecraft:cherry_grove / #bookofdragons:flower_valleys / nearby_block is #minecraft:flowers, radius 4, min_count 3. spawn/deadly_nadder.json:where.flowers.
- when — dimension minecraft:overworld / time active. spawn/deadly_nadder.json:when.
- special — near_roost within 160, kind glade, weight 40 / weather clear, weight 10. spawn/deadly_nadder.json:special.

**gronckle**

- entity — gronckle. spawn/gronckle.json:entity.
- weight — 45. spawn/gronckle.json:weight.
- group — min 1, max 2. spawn/gronckle.json:group.
- radius_cap — radius 128, max 4. spawn/gronckle.json:radius_cap.
- Habitat shallow_cave — placement cave, group min 2, max 4, radius_cap radius 128, max 3, conditions biome #bookofdragons:hills / #bookofdragons:mountains / minecraft:stony_shore / minecraft:stony_peaks / minecraft:dripstone_caves / #bookofdragons:gravel_beaches / #bookofdragons:rocky_caves / below_surface min 10, max 30 / sky sheltered. spawn/gronckle.json:where.shallow_cave.
- Habitat ore_vein — placement cave, weight 55, group min 2, max 3, radius_cap radius 128, max 3, conditions biome #bookofdragons:hills / #bookofdragons:mountains / minecraft:stony_shore / minecraft:stony_peaks / minecraft:dripstone_caves / #bookofdragons:gravel_beaches / #bookofdragons:rocky_caves / below_surface min 10, max 40 / sky sheltered / nearby_block is #minecraft:coal_ores / #minecraft:iron_ores / #minecraft:copper_ores, radius 4, min_count 2. spawn/gronckle.json:where.ore_vein.
- Habitat rockfield — weight 25, conditions biome #bookofdragons:hills / minecraft:stony_shore / minecraft:stony_peaks / #bookofdragons:gravel_beaches / time active / block_below #minecraft:base_stone_overworld / minecraft:gravel. spawn/gronckle.json:where.rockfield.
- when — dimension minecraft:overworld. spawn/gronckle.json:when.
- special — near_roost within 128, kind cave, weight 40. spawn/gronckle.json:special.

**hideous_zippleback**

- entity — hideous_zippleback. spawn/hideous_zippleback.json:entity.
- weight — 40. spawn/hideous_zippleback.json:weight.
- group — min 1, max 2. spawn/hideous_zippleback.json:group.
- radius_cap — radius 128, max 3. spawn/hideous_zippleback.json:radius_cap.
- Habitat swamp — conditions biome minecraft:swamp / minecraft:mangrove_swamp / minecraft:mushroom_fields / #bookofdragons:marshes. spawn/hideous_zippleback.json:where.swamp.
- Habitat river_mist — weight 30, conditions biome #minecraft:is_river / weather rain. spawn/hideous_zippleback.json:where.river_mist.
- when — dimension minecraft:overworld / time active / y min 50 / sky exposed. spawn/hideous_zippleback.json:when.
- special — near_roost within 160, kind wetland, weight 40 / weather rain, weight 15 / moon new, weight 10. spawn/hideous_zippleback.json:special.

**hobgobbler**

- entity — hobgobbler. spawn/hobgobbler.json:entity.
- weight — 25. spawn/hobgobbler.json:weight.
- Habitat grassland — conditions biome #bookofdragons:savannas / minecraft:plains / minecraft:sunflower_plains / minecraft:meadow / minecraft:forest / minecraft:birch_forest / #bookofdragons:grasslands / kin_nearby radius 128, max 0. spawn/hobgobbler.json:where.grassland.
- when — dimension minecraft:overworld / time active. spawn/hobgobbler.json:when.
- special — nearby_block is #minecraft:crops, radius 5, min_count 4, weight 30. spawn/hobgobbler.json:special.
- beacon — radius 20, every_ticks 6000, max_kin 6, weight 70. spawn/hobgobbler.json:beacon.

**monstrous_nightmare**

- entity — monstrousnightmare. spawn/monstrous_nightmare.json:entity.
- weight — 35. spawn/monstrous_nightmare.json:weight.
- world_cap — 4. spawn/monstrous_nightmare.json:world_cap.
- radius_cap — radius 192, max 1. spawn/monstrous_nightmare.json:radius_cap.
- Habitat arid — conditions temperature min 1.5, precipitation none / creatures_nearby radius 96, max 0. spawn/monstrous_nightmare.json:where.arid.
- Habitat lava_pool — weight 50, conditions temperature min 0.8 / nearby_block is minecraft:lava, radius 5 / creatures_nearby radius 64, max 0. spawn/monstrous_nightmare.json:where.lava_pool.
- Habitat barrens_roost — placement air, radius_cap radius 160, max 1, conditions above_ground min 16, max 40 / near_roost within 128, kind barrens. spawn/monstrous_nightmare.json:where.barrens_roost.
- when — dimension minecraft:overworld / time active / sky exposed / world_age min_days 8. spawn/monstrous_nightmare.json:when.
- special — temperature min 2.0, weight 15 / weather clear, weight 10 / difficulty min hard, weight 10. spawn/monstrous_nightmare.json:special.

**nightfury**

- entity — nightfury. spawn/nightfury.json:entity.
- weight — 4. spawn/nightfury.json:weight.
- world_cap — max 3, tide on. spawn/nightfury.json:world_cap.
- radius_cap — radius 1024, max 1. spawn/nightfury.json:radius_cap.
- placement — air. spawn/nightfury.json:placement.
- Habitat sky — conditions biome #bookofdragons:cold / above_ground min 60, max 120. spawn/nightfury.json:where.sky.
- Habitat peaks — placement ground, weight 3, conditions biome #bookofdragons:cold / y min 140 / sky exposed. spawn/nightfury.json:where.peaks.
- Habitat sea_cliffs — placement ground, weight 3, conditions biome minecraft:snowy_beach / minecraft:stony_shore / minecraft:frozen_ocean / minecraft:cold_ocean / slope min_rise 8, radius 4 / sky exposed. spawn/nightfury.json:where.sea_cliffs.
- when — dimension minecraft:overworld / time active / player_distance min 64 / world_age min_days 20. spawn/nightfury.json:when.
- special — moon new, weight 6 / weather thunder, weight 4 / near_roost within 160, kind cliff, empty on, weight 6. spawn/nightfury.json:special.
- deviants — albino variant albino_fury, weight 2, world_cap 1, placement ground, where peaks conditions biome minecraft:frozen_peaks / minecraft:jagged_peaks / y min 140 / sky exposed, when dimension minecraft:overworld / time active / moon full / world_age min_days 40. spawn/nightfury.json:deviants.

**skrill**

- entity — skrill. spawn/skrill.json:entity.
- weight — 5. spawn/skrill.json:weight.
- world_cap — max 3, tide on. spawn/skrill.json:world_cap.
- radius_cap — radius 1024, max 1. spawn/skrill.json:radius_cap.
- placement — air. spawn/skrill.json:placement.
- Habitat thunderstorm — weight 12, conditions weather thunder / above_ground min 60, max 110. spawn/skrill.json:where.thunderstorm.
- Habitat frozen_peaks — conditions biome minecraft:frozen_peaks / minecraft:jagged_peaks / minecraft:ice_spikes / minecraft:snowy_slopes / #bookofdragons:frozen_heights / time active / above_ground min 30, max 60. spawn/skrill.json:where.frozen_peaks.
- Habitat sea_squall — weight 3, conditions biome #minecraft:is_ocean / weather rain / above_ground min 40, max 80. spawn/skrill.json:where.sea_squall.
- when — dimension minecraft:overworld / world_age min_days 15. spawn/skrill.json:when.
- special — near_roost within 160, kind cliff, weight 6 / biome #bookofdragons:cold, weight 3. spawn/skrill.json:special.

**speed_stinger**

- entity — speed_stinger. spawn/speed_stinger.json:entity.
- weight — 40. spawn/speed_stinger.json:weight.
- group — min 2, max 4. spawn/speed_stinger.json:group.
- radius_cap — radius 96, max 6. spawn/speed_stinger.json:radius_cap.
- Habitat cold_woods — conditions biome #bookofdragons:taigas / minecraft:grove / minecraft:dark_forest / minecraft:snowy_plains / minecraft:snowy_slopes. spawn/speed_stinger.json:where.cold_woods.
- when — dimension minecraft:overworld / time active / light block max 0 / world_age min_days 3. spawn/speed_stinger.json:when.
- special — moon full, weight 30, set group min 3, max 5. spawn/speed_stinger.json:special.

**terrible_terror**

- entity — terrible_terror. spawn/terrible_terror.json:entity.
- weight — 50. spawn/terrible_terror.json:weight.
- group — min 2, max 4. spawn/terrible_terror.json:group.
- radius_cap — radius 64, max 8. spawn/terrible_terror.json:radius_cap.
- Habitat coast — conditions biome #minecraft:is_beach / minecraft:stony_shore. spawn/terrible_terror.json:where.coast.
- Habitat sea_stack — weight 40, conditions biome #minecraft:is_ocean. spawn/terrible_terror.json:where.sea_stack.
- Habitat jungle — weight 30, group min 2, max 3, conditions biome #bookofdragons:jungles / nearby_block is minecraft:water, radius 5. spawn/terrible_terror.json:where.jungle.
- when — dimension minecraft:overworld / time active. spawn/terrible_terror.json:when.
- special — poi type minecraft:fisherman, within 48, weight 30, set group min 2, max 3, radius_cap radius 64, max 6 / moon full, weight 30, set group min 5, max 8, radius_cap radius 64, max 12. spawn/terrible_terror.json:special.

**whispering_death**

- entity — whispering_death. spawn/whispering_death.json:entity.
- weight — 30. spawn/whispering_death.json:weight.
- world_cap — 4. spawn/whispering_death.json:world_cap.
- radius_cap — radius 192, max 1. spawn/whispering_death.json:radius_cap.
- placement — cave. spawn/whispering_death.json:placement.
- Habitat deep — conditions biome #bookofdragons:mountains / #bookofdragons:badlands / #bookofdragons:deep_caves / below_surface min 40 / y max 0 / light block max 0 / cave_size min_air 200. spawn/whispering_death.json:where.deep.
- Habitat dripstone — weight 25, conditions biome minecraft:dripstone_caves / minecraft:deep_dark / below_surface min 30. spawn/whispering_death.json:where.dripstone.
- when — dimension minecraft:overworld / sky sheltered / world_age min_days 12. spawn/whispering_death.json:when.
- special — near_roost within 192, kind cave, weight 30 / difficulty min normal, weight 20. spawn/whispering_death.json:special.

#### Mind, physical body and voice values

Ranges in the mind sheet interpolate from lo to hi by their named driver. The values below distinguish common tuning from species preferences. MindSheet.java:198, MindSheet.java:205.

**acts**

- blow — learned 0.5, like 0.03. fauna/mind.json:acts.blow.
- calm — like_boost 4, past_zero 0.25, step 0.02. fauna/mind.json:acts.calm.
- company — like 0.006, warm_per_familiarity 0.25. fauna/mind.json:acts.company.
- defeat — like_share 0.5. fauna/mind.json:acts.defeat.
- defend — like 0.15. fauna/mind.json:acts.defend.
- feed — floor_share 0.25, like 0.05. fauna/mind.json:acts.feed.
- freed — like 0.05. fauna/mind.json:acts.freed.
- gift — like 0.16. fauna/mind.json:acts.gift.
- heed — like 0.12. fauna/mind.json:acts.heed.
- household — aggression_slows 0.5, periods_to_friend 10, walk_warmth 3, wild_kin_slower 2. fauna/mind.json:acts.household.
- hunt_together — like 0.15. fauna/mind.json:acts.hunt_together.
- kindness — fear_melt 1.25, fear_share 0.5, grudge_pay 0.25, like 0.08. fauna/mind.json:acts.kindness.
- knowing — pace 0.35. fauna/mind.json:acts.knowing.
- liked — familiarity 0.6. fauna/mind.json:acts.liked.
- note — familiarity 0.05. fauna/mind.json:acts.note.
- press — learned 0.25. fauna/mind.json:acts.press.
- push — like 0.1. fauna/mind.json:acts.push.
- ride — like 0.018. fauna/mind.json:acts.ride.
- romp — like_share 0.5. fauna/mind.json:acts.romp.
- spar — familiarity 0.3. fauna/mind.json:acts.spar.
- surprise — learned 0.1, owned_share 0.2. fauna/mind.json:acts.surprise.
- tag — familiarity 0.25. fauna/mind.json:acts.tag.
- touch — familiarity 0.2. fauna/mind.json:acts.touch.
- warmth — patience 0.5. fauna/mind.json:acts.warmth.
- witness — learned 0.25. fauna/mind.json:acts.witness.

**taming**

- ask_line — 0.5. fauna/mind.json:taming.ask_line.
- ask_patience_ticks — 1200. fauna/mind.json:taming.ask_patience_ticks.
- bond_per_pay — 105. fauna/mind.json:taming.bond_per_pay.
- bucks_min — 1. fauna/mind.json:taming.bucks_min.
- bucks_spread — 2. fauna/mind.json:taming.bucks_spread.
- careful_ticks — 100. fauna/mind.json:taming.careful_ticks.
- company_follow — 2. fauna/mind.json:taming.company_follow.
- company_minutes — lo 15.0, hi 30.0, by comfort. fauna/mind.json:taming.company_minutes.
- company_ticks — 1200. fauna/mind.json:taming.company_ticks.
- desire_floor — 0.1. fauna/mind.json:taming.desire_floor.
- familiar_line — lo 0.25, hi 1.1, by comfort. fauna/mind.json:taming.familiar_line.
- familiar_line_max — 0.95. fauna/mind.json:taming.familiar_line_max.
- familiar_line_min — 0.3. fauna/mind.json:taming.familiar_line_min.
- fear_damp — 0.5. fauna/mind.json:taming.fear_damp.
- had_ask_retain — 0.35. fauna/mind.json:taming.had_ask_retain.
- had_half_life_ticks — 1200. fauna/mind.json:taming.had_half_life_ticks.
- had_pay_retain — 0.65. fauna/mind.json:taming.had_pay_retain.
- heed_floor — 0.3. fauna/mind.json:taming.heed_floor.
- hunger_share — 0.9. fauna/mind.json:taming.hunger_share.
- idle_want — 0.3. fauna/mind.json:taming.idle_want.
- keep_half_life_ticks — 6000. fauna/mind.json:taming.keep_half_life_ticks.
- meal_favourite — 1.5. fauna/mind.json:taming.meal_favourite.
- meal_treat — 2. fauna/mind.json:taming.meal_treat.
- play_ask — 0.8. fauna/mind.json:taming.play_ask.
- sated_clear — 0.35. fauna/mind.json:taming.sated_clear.
- sated_had — 0.8. fauna/mind.json:taming.sated_had.
- sitting_worth — 0.12. fauna/mind.json:taming.sitting_worth.
- spar_hits_min — 3. fauna/mind.json:taming.spar_hits_min.
- spar_hits_spread — 3. fauna/mind.json:taming.spar_hits_spread.
- tag_catches_min — 2. fauna/mind.json:taming.tag_catches_min.
- tag_catches_spread — 2. fauna/mind.json:taming.tag_catches_spread.
- touches_to_insist — 3. fauna/mind.json:taming.touches_to_insist.
- unasked_share — 0.5. fauna/mind.json:taming.unasked_share.
- weight — lo 0.4, hi 1.5, by receptivity. fauna/mind.json:taming.weight.

**obedience**

- absence_power — 1.5. fauna/mind.json:obedience.absence_power.
- absence_ticks — 12000. fauna/mind.json:obedience.absence_ticks.
- baseline — 0.3. fauna/mind.json:obedience.baseline.
- c_eq_base — 0.15. fauna/mind.json:obedience.c_eq_base.
- c_eq_steadiness_weight — 0.15. fauna/mind.json:obedience.c_eq_steadiness_weight.
- c_eq_sympathy_weight — 0.1. fauna/mind.json:obedience.c_eq_sympathy_weight.
- d_follow_base — 0.1. fauna/mind.json:obedience.d_follow_base.
- d_follow_danger — 0.5. fauna/mind.json:obedience.d_follow_danger.
- d_stay_base — 0.1. fauna/mind.json:obedience.d_stay_base.
- d_stay_threat — 0.4. fauna/mind.json:obedience.d_stay_threat.
- late_line — 0.9. fauna/mind.json:obedience.late_line.
- quarrel_free — 0.5. fauna/mind.json:obedience.quarrel_free.
- quarrel_ordered — 0.75. fauna/mind.json:obedience.quarrel_ordered.
- w_anger — 0.5. fauna/mind.json:obedience.w_anger.
- w_fatigue — 0.25. fauna/mind.json:obedience.w_fatigue.
- w_fear — 0.75. fauna/mind.json:obedience.w_fear.
- w_hunger — 0.55. fauna/mind.json:obedience.w_hunger.
- word_floor — 0.6. fauna/mind.json:obedience.word_floor.

**fatigue**

- exertion — 2. fauna/mind.json:fatigue.exertion.
- spent_regen — 0.3. fauna/mind.json:fatigue.spent_regen.

**hunger**

- drain_per_day — 13. fauna/mind.json:hunger.drain_per_day.
- time_floor — 30. fauna/mind.json:hunger.time_floor.

**weight_classes**

- FEATHER — gravity 0.03, inertia 0.6, health 0.25, speed 1.15, camera_distance 1.0, camera_shake 0.05, float_line 0.4, mass 10, lift 0.0, load_drag 1.0, wind 1.0. fauna/physics.json:weight_classes.FEATHER.
- LIGHT — gravity 0.05, inertia 0.8, health 0.5, speed 1.05, camera_distance 1.0, camera_shake 0.1, float_line 0.45, mass 60, lift 0.0, load_drag 1.0, wind 0.85. fauna/physics.json:weight_classes.LIGHT.
- MEDIUM — gravity 0.08, inertia 1.0, health 1.2, speed 1.0, camera_distance 1.0, camera_shake 0.5, float_line 0.5, mass 900, lift 1.2, load_drag 1.0, wind 0.7. fauna/physics.json:weight_classes.MEDIUM.
- HEAVY — gravity 0.11, inertia 1.4, health 1.5, speed 0.85, camera_distance 1.5, camera_shake 1.0, float_line 0.6, mass 2400, lift 1.0, load_drag 1.0, wind 0.55. fauna/physics.json:weight_classes.HEAVY.
- TITANIC — gravity 0.14, inertia 2.0, health 1.8, speed 0.7, camera_distance 2.0, camera_shake 1.5, float_line 0.65, mass 8000, lift 1.0, load_drag 1.0, wind 0.4. fauna/physics.json:weight_classes.TITANIC.

**body_plans**

- FALCON — top_speed 0.9, agility 1.0, stall_speed 0.35, climb_bleed 1.0, dive_gain 1.3, auto_level 1.0, bank_yaw 1.0. fauna/physics.json:body_plans.FALCON.
- CONDOR — top_speed 0.98, agility 1.0, stall_speed 0.2, climb_bleed 1.2, dive_gain 1.0, dive_cap 2.1, auto_level 1.5, bank_yaw 1.2. fauna/physics.json:body_plans.CONDOR.
- SPARROW — top_speed 0.85, agility 1.0, stall_speed 0.25, climb_bleed 0.8, dive_gain 1.0, dive_cap 2.1, auto_level 0.6, bank_yaw 1.0. fauna/physics.json:body_plans.SPARROW.
- HUMMINGBIRD — top_speed 0.75, agility 1.1, stall_speed 0.1, climb_bleed 0.6, dive_gain 0.8, dive_cap 2.2, auto_level 1.2, bank_yaw 0.8. fauna/physics.json:body_plans.HUMMINGBIRD.
- LOONG — top_speed 1.1, agility 1.0, stall_speed 0.0, climb_bleed 0.5, dive_gain 0.7, dive_cap 2.2, auto_level 0.0, bank_yaw 1.0. fauna/physics.json:body_plans.LOONG.

Voice values show sound event, volume, pitch, variance and custom range in blocks. Omitted values below use the codec defaults in the sound section. SoundConfig.java:12.

| Species / voice | Event | Volume | Pitch | Variance | Range | Source |
|---|---|---|---|---|---|---|
| deadly_nadder / idle | bookofdragons:deadlynadder_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.idle |
| deadly_nadder / asleep | minecraft:entity.parrot.ambient | 0.28 | 0.5 | — | — | fauna/sounds/deadly_nadder.json:sounds.asleep |
| deadly_nadder / hurt | bookofdragons:deadlynadder_hurt | 0.63 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.hurt |
| deadly_nadder / death | minecraft:entity.parrot.death | 0.7 | 0.5 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.death |
| deadly_nadder / roar | bookofdragons:deadlynadder_roar | 0.7 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.roar |
| deadly_nadder / growl | bookofdragons:deadlynadder_growl | 0.7 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.growl |
| deadly_nadder / curious | bookofdragons:deadlynadder_curious | 0.52 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.curious |
| deadly_nadder / flap | bookofdragons:medium_flap | 1.0 | 1.05 | 0.15 | — | fauna/sounds/deadly_nadder.json:sounds.flap |
| deadly_nadder / bite | bookofdragons:light_bite | 1.0 | 1.1 | 0.2 | — | fauna/sounds/deadly_nadder.json:sounds.bite |
| deadly_nadder / shoot | minecraft:entity.blaze.shoot | 0.97 | 1.0 | 0.1 | — | fauna/sounds/deadly_nadder.json:sounds.shoot |
| gronckle / idle | bookofdragons:gronckle_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/gronckle.json:sounds.idle |
| gronckle / asleep | minecraft:entity.polar_bear.ambient | 0.14 | 0.8 | — | — | fauna/sounds/gronckle.json:sounds.asleep |
| gronckle / hurt | minecraft:entity.polar_bear.hurt | 0.6 | 0.8 | 0.1 | — | fauna/sounds/gronckle.json:sounds.hurt |
| gronckle / death | minecraft:entity.polar_bear.death | 0.59 | 0.8 | 0.1 | — | fauna/sounds/gronckle.json:sounds.death |
| gronckle / roar | minecraft:entity.polar_bear.warning | 0.7 | 0.5 | 0.1 | — | fauna/sounds/gronckle.json:sounds.roar |
| gronckle / flap | bookofdragons:large_flap | 0.6 | 0.7 | 0.2 | — | fauna/sounds/gronckle.json:sounds.flap |
| gronckle / bite | bookofdragons:heavy_bite | 0.75 | 0.8 | 0.1 | — | fauna/sounds/gronckle.json:sounds.bite |
| gronckle / charge | minecraft:block.furnace.fire_crackle | 1.0 | 1.0 | — | — | fauna/sounds/gronckle.json:sounds.charge |
| gronckle / shoot | bookofdragons:gronckle_fire | 1.0 | 1.0 | 0.1 | — | fauna/sounds/gronckle.json:sounds.shoot |
| gronckle / blast | minecraft:entity.dragon_fireball.explode | 0.82 | 0.8 | 0.2 | — | fauna/sounds/gronckle.json:sounds.blast |
| hideous_zippleback / idle | bookofdragons:hideouszippleback_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.idle |
| hideous_zippleback / asleep | bookofdragons:hideouszippleback_sleep | 0.17 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.asleep |
| hideous_zippleback / hurt | bookofdragons:hideouszippleback_hurt | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.hurt |
| hideous_zippleback / death | bookofdragons:hideouszippleback_death | 0.49 | 1.0 | — | — | fauna/sounds/hideous_zippleback.json:sounds.death |
| hideous_zippleback / roar | bookofdragons:hideouszippleback_roar | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.roar |
| hideous_zippleback / ignition | bookofdragons:hideouszippleback_ignition | 1.0 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.ignition |
| hideous_zippleback / flap | bookofdragons:medium_flap | 1.0 | 0.85 | 0.15 | — | fauna/sounds/hideous_zippleback.json:sounds.flap |
| hideous_zippleback / bite | bookofdragons:heavy_bite | 0.75 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.bite |
| hideous_zippleback / shoot | minecraft:block.campfire.crackle | 1.0 | 0.7 | — | — | fauna/sounds/hideous_zippleback.json:sounds.shoot |
| hideous_zippleback / breath_start | bookofdragons:hideouszippleback_breath_start | 1.0 | 1.0 | — | — | fauna/sounds/hideous_zippleback.json:sounds.breath_start |
| hideous_zippleback / breath_loop | bookofdragons:hideouszippleback_breath_loop | 1.0 | 1.0 | — | — | fauna/sounds/hideous_zippleback.json:sounds.breath_loop |
| hideous_zippleback / breath_end | bookofdragons:hideouszippleback_breath_end | 1.0 | 1.0 | — | — | fauna/sounds/hideous_zippleback.json:sounds.breath_end |
| hideous_zippleback / friendly | bookofdragons:hideouszippleback_approachable | 0.5 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.friendly |
| hideous_zippleback / pet | bookofdragons:hideouszippleback_pet | 0.5 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.pet |
| hideous_zippleback / wary_fight | bookofdragons:hideouszippleback_wary_fight | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.wary_fight |
| hideous_zippleback / wary_flee | bookofdragons:hideouszippleback_wary_flee | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hideous_zippleback.json:sounds.wary_flee |
| hobgobbler / idle | bookofdragons:hobgobbler_idle | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.idle |
| hobgobbler / idle_settled | bookofdragons:hobgobbler_curious | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.idle_settled |
| hobgobbler / curious | bookofdragons:hobgobbler_curious | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.curious |
| hobgobbler / friendly | bookofdragons:hobgobbler_curious | 0.7 | 1.1 | 0.1 | — | fauna/sounds/hobgobbler.json:sounds.friendly |
| hobgobbler / pet | bookofdragons:hobgobbler_curious | 0.7 | 1.15 | 0.08 | — | fauna/sounds/hobgobbler.json:sounds.pet |
| hobgobbler / growl | bookofdragons:hobgobbler_growl | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.growl |
| hobgobbler / asleep | bookofdragons:hobgobbler_sleep | 0.57 | 1.0 | 0.1 | — | fauna/sounds/hobgobbler.json:sounds.asleep |
| hobgobbler / hurt | bookofdragons:hobgobbler_hurt | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.hurt |
| hobgobbler / death | bookofdragons:hobgobbler_death | 0.7 | 1.0 | — | — | fauna/sounds/hobgobbler.json:sounds.death |
| hobgobbler / roar | bookofdragons:hobgobbler_roar | 0.7 | 1.0 | 0.1 | — | fauna/sounds/hobgobbler.json:sounds.roar |
| hobgobbler / wary_fight | bookofdragons:hobgobbler_fight | 0.7 | 1.0 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.wary_fight |
| hobgobbler / wary_flee | bookofdragons:hobgobbler_wary | 0.7 | 1.05 | 0.12 | — | fauna/sounds/hobgobbler.json:sounds.wary_flee |
| hobgobbler / charge | bookofdragons:hobgobbler_intimidation | 1.0 | 1.0 | 0.1 | — | fauna/sounds/hobgobbler.json:sounds.charge |
| hobgobbler / shoot | bookofdragons:hobgobbler_growl | 1.0 | 1.3 | 0.15 | — | fauna/sounds/hobgobbler.json:sounds.shoot |
| hobgobbler / flap | bookofdragons:small_flap | 1.0 | 1.4 | 0.2 | — | fauna/sounds/hobgobbler.json:sounds.flap |
| hobgobbler / bite | bookofdragons:light_bite | 1.0 | 1.5 | 0.2 | — | fauna/sounds/hobgobbler.json:sounds.bite |
| monstrous_nightmare / idle | bookofdragons:monstrousnightmare_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.idle |
| monstrous_nightmare / idle_settled | bookofdragons:monstrousnightmare_passive | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.idle_settled |
| monstrous_nightmare / asleep | bookofdragons:monstrousnightmare_sleep | 0.17 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.asleep |
| monstrous_nightmare / hurt | bookofdragons:monstrousnightmare_hurt | 0.58 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.hurt |
| monstrous_nightmare / death | bookofdragons:monstrousnightmare_death | 0.6 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.death |
| monstrous_nightmare / roar | bookofdragons:monstrousnightmare_roar | 0.69 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.roar |
| monstrous_nightmare / growl | bookofdragons:monstrousnightmare_growl | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.growl |
| monstrous_nightmare / curious | bookofdragons:monstrousnightmare_curious | 0.48 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.curious |
| monstrous_nightmare / friendly | bookofdragons:monstrousnightmare_friendly | 0.43 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.friendly |
| monstrous_nightmare / wary_fight | bookofdragons:monstrousnightmare_wary_fight | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.wary_fight |
| monstrous_nightmare / wary_flee | bookofdragons:monstrousnightmare_wary_flee | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.wary_flee |
| monstrous_nightmare / pet | bookofdragons:monstrousnightmare_pet | 0.44 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.pet |
| monstrous_nightmare / buck | bookofdragons:monstrousnightmare_buck | 0.7 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.buck |
| monstrous_nightmare / ability_start | bookofdragons:monstrousnightmare_ability_start | 1.0 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.ability_start |
| monstrous_nightmare / ability_loop | bookofdragons:monstrousnightmare_ability_loop | 1.0 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.ability_loop |
| monstrous_nightmare / ability_end | bookofdragons:monstrousnightmare_ability_end | 1.0 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.ability_end |
| monstrous_nightmare / flap | bookofdragons:large_flap | 0.6 | 0.9 | 0.15 | — | fauna/sounds/monstrous_nightmare.json:sounds.flap |
| monstrous_nightmare / bite | bookofdragons:heavy_bite | 0.75 | 1.0 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.bite |
| monstrous_nightmare / shoot | minecraft:item.firecharge.use | 0.97 | 0.5 | 0.1 | — | fauna/sounds/monstrous_nightmare.json:sounds.shoot |
| monstrous_nightmare / breath_start | bookofdragons:monstrousnightmare_breath_start | 1.0 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.breath_start |
| monstrous_nightmare / breath_loop | bookofdragons:monstrousnightmare_breath_loop | 1.0 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.breath_loop |
| monstrous_nightmare / breath_end | bookofdragons:monstrousnightmare_breath_end | 0.78 | 1.0 | — | — | fauna/sounds/monstrous_nightmare.json:sounds.breath_end |
| nightfury / idle | bookofdragons:nightfury_idle | 0.61 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.idle |
| nightfury / asleep | bookofdragons:nightfury_sleep | 0.17 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.asleep |
| nightfury / hurt | bookofdragons:nightfury_hurt | 0.7 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.hurt |
| nightfury / death | bookofdragons:nightfury_death | 0.67 | 1.0 | — | — | fauna/sounds/nightfury.json:sounds.death |
| nightfury / roar | bookofdragons:nightfury_roar | 0.7 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.roar |
| nightfury / growl | bookofdragons:nightfury_growl | 0.7 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.growl |
| nightfury / sneeze | silence | — | — | — | — | fauna/sounds/nightfury.json:sounds.sneeze |
| nightfury / pet | bookofdragons:nightfury_pet | 0.7 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.pet |
| nightfury / flap | bookofdragons:medium_flap | 1.0 | 1.0 | 0.15 | — | fauna/sounds/nightfury.json:sounds.flap |
| nightfury / bite | bookofdragons:light_bite | 1.0 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.bite |
| nightfury / charge | minecraft:entity.guardian.attack | 1.0 | 1.5 | — | — | fauna/sounds/nightfury.json:sounds.charge |
| nightfury / shoot | bookofdragons:nightfury_fire | 0.64 | 1.0 | 0.1 | — | fauna/sounds/nightfury.json:sounds.shoot |
| nightfury / blast | minecraft:entity.dragon_fireball.explode | 0.82 | 1.5 | 0.2 | — | fauna/sounds/nightfury.json:sounds.blast |
| nightfury / dive_start | bookofdragons:nightfury_dive_start | 1.0 | 1.0 | — | — | fauna/sounds/nightfury.json:sounds.dive_start |
| nightfury / dive_loop | bookofdragons:nightfury_dive_loop | 1.0 | 1.0 | — | — | fauna/sounds/nightfury.json:sounds.dive_loop |
| nightfury / dive_end | bookofdragons:nightfury_dive_end | 1.0 | 1.0 | — | — | fauna/sounds/nightfury.json:sounds.dive_end |
| skrill / idle | minecraft:entity.polar_bear.ambient | 0.69 | 0.7 | 0.2 | — | fauna/sounds/skrill.json:sounds.idle |
| skrill / asleep | minecraft:block.beacon.ambient | 0.17 | 0.5 | — | — | fauna/sounds/skrill.json:sounds.asleep |
| skrill / hurt | minecraft:entity.polar_bear.hurt | 0.6 | 1.5 | 0.1 | — | fauna/sounds/skrill.json:sounds.hurt |
| skrill / death | minecraft:entity.polar_bear.death | 0.59 | 1.5 | 0.1 | — | fauna/sounds/skrill.json:sounds.death |
| skrill / roar | minecraft:entity.polar_bear.warning | 0.7 | 0.8 | 0.1 | — | fauna/sounds/skrill.json:sounds.roar |
| skrill / flap | bookofdragons:medium_flap | 1.0 | 1.1 | 0.15 | — | fauna/sounds/skrill.json:sounds.flap |
| skrill / bite | minecraft:item.trident.hit | 1.0 | 0.5 | 0.1 | — | fauna/sounds/skrill.json:sounds.bite |
| skrill / shoot | bookofdragons:skrill_fire | 1.0 | 0.5 | 0.1 | — | fauna/sounds/skrill.json:sounds.shoot |
| speed_stinger / idle | bookofdragons:speedstinger_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.idle |
| speed_stinger / asleep | minecraft:entity.spider.ambient | 0 | 0.7 | — | — | fauna/sounds/speed_stinger.json:sounds.asleep |
| speed_stinger / hurt | bookofdragons:speedstinger_hurt | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.hurt |
| speed_stinger / roar | bookofdragons:speedstinger_roar | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.roar |
| speed_stinger / call | bookofdragons:speedstinger_call | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.call |
| speed_stinger / bite | bookofdragons:light_bite | 0 | 1.4 | 0.2 | — | fauna/sounds/speed_stinger.json:sounds.bite |
| speed_stinger / death | bookofdragons:speedstinger_death | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.death |
| speed_stinger / growl | bookofdragons:speedstinger_growl | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.growl |
| speed_stinger / pet | bookofdragons:speedstinger_pet | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.pet |
| speed_stinger / friendly | bookofdragons:speedstinger_approachable | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.friendly |
| speed_stinger / wary_flee | bookofdragons:speedstinger_wary_flee | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.wary_flee |
| speed_stinger / sting | bookofdragons:speedstinger_sting | 0.7 | 1.0 | 0.1 | — | fauna/sounds/speed_stinger.json:sounds.sting |
| terrible_terror / idle | bookofdragons:terribleterror_idle | 0.7 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.idle |
| terrible_terror / asleep | bookofdragons:terribleterror_sleep | 0.27 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.asleep |
| terrible_terror / hurt | bookofdragons:terribleterror_hurt | 0.7 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.hurt |
| terrible_terror / death | bookofdragons:terribleterror_hurt | 0.62 | 0.85 | — | — | fauna/sounds/terrible_terror.json:sounds.death |
| terrible_terror / roar | bookofdragons:terribleterror_wary_fight | 0.7 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.roar |
| terrible_terror / wary_fight | bookofdragons:terribleterror_wary_fight | 0.7 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.wary_fight |
| terrible_terror / wary_flee | bookofdragons:terribleterror_wary_flee | 0.7 | 1.0 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.wary_flee |
| terrible_terror / flap | bookofdragons:small_flap | 1.0 | 1.2 | 0.2 | — | fauna/sounds/terrible_terror.json:sounds.flap |
| terrible_terror / bite | bookofdragons:light_bite | 1.0 | 1.3 | 0.2 | — | fauna/sounds/terrible_terror.json:sounds.bite |
| terrible_terror / shoot | minecraft:item.firecharge.use | 0.97 | 1.4 | 0.1 | — | fauna/sounds/terrible_terror.json:sounds.shoot |
| whispering_death / idle | bookofdragons:whisperingdeath_idle | 1.0 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.idle |
| whispering_death / growl | bookofdragons:whisperingdeath_growl | 1.0 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.growl |
| whispering_death / asleep | bookofdragons:whisperingdeath_sleep | 0.17 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.asleep |
| whispering_death / hurt | bookofdragons:whisperingdeath_hurt | 0.8 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.hurt |
| whispering_death / death | bookofdragons:whisperingdeath_death | 0.7 | 1.0 | — | — | fauna/sounds/whispering_death.json:sounds.death |
| whispering_death / roar | bookofdragons:whisperingdeath_roar | 1.0 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.roar |
| whispering_death / flap | bookofdragons:medium_flap | 1.0 | 0.8 | 0.15 | — | fauna/sounds/whispering_death.json:sounds.flap |
| whispering_death / bite | bookofdragons:heavy_bite | 0.75 | 0.9 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.bite |
| whispering_death / shoot | minecraft:item.firecharge.use | 0.97 | 0.6 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.shoot |
| whispering_death / friendly | bookofdragons:whisperingdeath_approachable | 0.68 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.friendly |
| whispering_death / pet | bookofdragons:whisperingdeath_pet | 1.0 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.pet |
| whispering_death / wary_flee | bookofdragons:whisperingdeath_wary_flee | 0.59 | 1.0 | 0.1 | — | fauna/sounds/whispering_death.json:sounds.wary_flee |

## 3. Cost and scaling

| Work | Trigger and bound | Implication for a paddock (inferred, unmeasured) |
|---|---|---|
| Mind phases | Per animal, add UUID hash mod 20 to the mind clock. Identity, steering and actuation run every normal tick. Sensing and reservoirs run every 20. Knowledge, drive, arbitration, behaviour, manoeuvre and movement planning run every 2 ticks near or 8 far. Far means beyond max(48 blocks, half server simulation distance in blocks). Pause/downed takes a separate branch. FaunaTicker.java:92, FaunaTicker.java:117, AnimalHandle.java:209, FaunaBase.java:1679. | At 100 animals the mean over a cadence is 5 sense passes/tick and 50 near or 12.5 far decision passes/tick. All 100 still have chassis work. Hash staggering smooths expected load but cannot guarantee equal buckets. |
| Inactive animals and chunks | Mind age advances by its clock step. Spawns require loaded eligible chunks; roost tenancy checks whether a saved site is loaded before acting. Census refresh every 100 ticks and elapsed-time despawn separately model missing intervals. Whistle cleanup releases a legacy forced ticket. The loader supports explicit add/remove and ticking flags for tickets. FaunaMind.java:1559, FaunaBase.java:3634, Population.java:71, FaunaSpawner.java:176, RoostTenancyComponent.java:54, DragonWhistleItem.java:221, NeoForgeChunkTickets.java:44. | Distance slows decisions. It does not put all far animals to sleep, continue every need in unloaded chunks or continuously load every roost. Sleep is an animal behaviour with its own costs. |
| Navigation | Fixed worker pool max(2, available processors/2); skip stale work before solving, queue completed callbacks. All available completions drain on the server tick. Path node cap 5,000, snapshot pad 24 blocks, minimum range 64, up to six segments. Worker path-type cache 4,096 slots per thread. Pocket survey uses one worker and a 1,024-cell slice, cap 16,384 cells per fill. AsyncSolver.java:13, AsyncSolver.java:33, AsyncSolver.java:66, LiberAnimalium.java:113, MoveTuning.java:19, WorkerPathTypeCache.java:15, PocketQueue.java:38, PocketQueue.java:67. | A bounded **solve** is different from a bounded number of completion callbacks per tick. A crowded gate can delay workers and bunch deliveries onto the main thread. |
| Census and wild placement | One census per due host batch visits all level entities, then rule/cap tests inspect records and loaded chunk candidates. Duplicate player chunks collapse in a set; separated players have larger union. A radius of eight chunks gives roughly 200 candidate centres for an isolated player. Group placement retries and cave-space tests add conditional work (cave flood limit 512). Census.java:39, Census.java:133, FaunaSpawner.java:42, FaunaSpawner.java:176, FaunaSpawner.java:198, SpawnTuning.java:39. | Cost bursts with loaded entities, disjoint player areas and applicable rules. The 1,200-tick host period controls frequency, not worst-tick duration. No wild dragon census is needed for Nublar's clone-only founding loop. |
| Roost and sleep | Tenancy searches each 20 ticks, position-hashed controller heartbeat each 200. Heartbeat checks occupant compatibility in pairs. Natural footprint discovery caches the scanned site, but a decoration pass can inspect a 31×13×31 box. Bed search is separately throttled, and the block network has a nine-block bound. RoostBlockEntity.java:412, RoostBlockEntity.java:427, RoostTenancyComponent.java:21, RoostTuning.java:4, ScaleDecorationModule.java:74, StructureFootprintModule.java:60, Bedding.java:151. | A bounded roost can afford a pairwise check. Applied unchanged to an open-ended group, 50 members have 1,225 unordered pairs and 100 have 4,950. |
| Parts and tracking | Another loop per part-bearing animal constructs a list of non-spectator level players for reporter election every server tick. Received or fallback pose positions are applied to that animal's parts. Level queries scan holder bounds and can revert to the full part collection. Fresh reports are six bytes/slot before header, at most one per animal tick. FaunaMultipartComponent.java:159, FaunaMultipartComponent.java:282, FaunaMultipartComponent.java:307, PartIndex.java:38, PartSyncPayload.java:20. | Election grows as animals × level players. For illustration, 100 reporting animals × 12 slots × 6 bytes × 20 ticks = 144,000 payload bytes/s toward the server, before headers. Twelve is an example, not a measured dragon average. |
| Attacks | Active melee sorts potential contacts on each unsuccessful active tick. Nadder can launch five authoritative carriers/tick with 30-tick lifetime plus 19 source visuals/tick. A fully charged Fury bolt can address 127 individual impact-particle sends to each eligible viewer. Temporary light positions are capped at 256 per level. OmniMeleeAttackHandler.java:382, AttackInvoker.java:43, AttackInvoker.java:139, AttackInvoker.java:152, attacks/precise_beam.json:emitters, attacks/fury_bolt.json:emitters, LightScribe.java:27. | With no collision a sustained Nadder can approach 150 live carriers. Twenty can approach 3,000; this is a calculated envelope, not a tested frame or tick rate. Three viewers of one full Fury impact could receive 381 individual sends. |
| Genotypes and texture work | Wild generation traverses expression slots, draws and links; it builds the trace string even if debug output is disabled. A changed genotype triggers sheet and client texture updates. The client composites a missing appearance then caches it, aiming for 64 and retaining in-use entries. Reload clears palette/recolour, renderer, binding, body plan and asset caches. GeneticsSpawner.java:29, GeneticsSpawner.java:37, GenotypeComponent.java:96, DragonBase.java:115, GeneticsTextureCache.java:26, GeneticsTextureCache.java:55, FaunaResourceReloadListener.java:13. | Cost follows distinct expressed appearances and cache misses, not just number of species. Sixty-four is a soft cache target. Many different animals coming into view together can coincide with cache misses. |
| Rig LOD and player switches | Distance thresholds are 32, 64 and 128 blocks, with ±4 blocks hysteresis. Chain updates run every 1/2/4 ticks or stop, legs only on nearest two rungs. The chassis uses a separate render-distance cutoff of 640 × view scale and a multipart culling box. FaunaBase.java:2985. A local mount gets full detail when the procedural rig is enabled; disabling it selects far. Rung is memoized by entity and frame. Client defaults: procedural rig on, turbulence on (strength 1, range 0–3), speed streaks on, plush sounds on; ask popups on, repeat 10 s. The ride bridge reads these settings. RigLod.java:39, RigLod.java:63, RigLod.java:74, RigLod.java:118, ModClientConfig.java:154, ModClientConfig.java:160, DragonSettings.java:91. | Render effort can fall with visual distance without changing server care or combat. The extracted FaunaBase overload appears self-recursive at RigLod.java:35; the thresholds describe the Entity overload. Runtime dispatch was not verified. |
| Network and profiling | BoD tracks each dragon at 16 chunks. HUD QTE state broadcasts each active tick to trackers even though only the rider uses the bucking HUD; the seven floats alone cost 28 bytes/update. Breath replay uses seven floats plus variable ID/tick/phase. A datapack reload re-encodes and sends whole registries for each client. PerfClock and NavStats report moving averages with coefficient .025. ModEntities.java:28, FaunaQteComponent.java:40, FaunaQteComponent.java:60, TameCircleQte.java:225, BreathEmitMessage.java:40, DataSync.java:26, SyncDataPacket.java:47, PerfClock.java:8, NavStats.java:15. | At 20 Hz one rodeo alone carries 560 float bytes/s per tracker before headers. Reload work scales with players × registry bytes. Moving averages do not establish Nublar's tail-latency gates. |

## 4. Faults and limits

- **Cosmetic migration can change a living animal's stats.** Increasing art version or losing an asset invokes a whole wild roll, then recalculates the sheet. The replacement call also omits the variant preset. Inferred consequence: an existing named animal may keep its variant ID and lose preset-constrained looks or physical aptitudes after a pack update. FaunaBase.java:4004, FaunaBase.java:4011, FaunaBase.java:4214, GenotypeComponent.java:96.
- **Dominance and linkage are easy to misread.** The tier weight applies to each allele draw before pair dominance. A SAME group can import a colour outside the local tier/pool. The allowed_alleles list feeds crossover mutation; the live colour/structure wild roll takes its two slot alleles from the locus defaults. SpeciesGeneticsJsonLoader.java:125, GeneticsCrossover.java:221, GeneticsSpawner.java:136, GeneticsSpawner.java:188. The second structure draw is unused for displayed mask selection. Gronckle has no linkage rules and no taxonomy, while Skrill's accent group lacks a matching rule. Night Fury's pattern weights sum to 110 and are normalized by drawing weight. ModifierConfig.java:75, GeneticsSpawner.java:300, PaletteLayerResolver.java:39, fauna/genetics/gronckle.json:linkage.rules, fauna/genetics/skrill.json:linkage.rules, fauna/genetics/skrill.json:color_loci.r, fauna/genetics/nightfury.json:linkage.rules.pattern.
- **Layer extensions have representation limits.** Saved draws use four bits of expression index and a hashed asset ID. Inferred risks are index aliasing at 16 and collisions between distinct asset identifiers. Parser counts and mutation rates have limited checks. A missing palette tier falls back toward the rarest nonempty bin, and a misspelt preset can expand to the normal pool. There is no corresponding failure report on every client re-install path. PaletteDraws.java:171, PaletteDraws.java:271, PalettePoolRegistry.java:47, PalettePoolRegistry.java:97, GeneticsPreset.java:134, SpeciesGeneticsConfig.java:278, SpeciesGeneticsConfig.java:384, LibraryDataSets.java:78.
- **Compiled and shipped values differ.** Engine spawn interval defaults to 600 ticks, roostless cap 30, extra-player increment four and density radius 128. BoD ships 1,200, 14, three and 256, respectively. A stem or an underscore template is insufficient proof that a system runs. Unused in the readable call graph: GeneticsCrossover for shipping dragon reproduction, BreathSim as a standalone simulator, and the wd_rings attack. Some numeric holder classes only have corresponding literals in the decompilation, which cannot distinguish source-level constant inlining from an unused declaration. SpawnSettings.java:26, spawn_settings.json:period_ticks, DragonBase.java:307, GeneticsCrossover.java:31, BreathSim.java:16, attacks/wd_rings.json:delivery, fauna/species/whispering_death.json:identity.attack_id.
- **Care feedback can disagree with the transaction.** A species-preferred item without vanilla nutrition may still be consumed, credited and produce hearts. Only the remaining eat time is saved for an ongoing meal. Brush teeth specifies points but pays through generic repeated-gift logic. Increasing CON reduces the metabolism divisor and can increase exhaustion from the same work. Those are distinct player-facing consequences of different subsystems interpreting the same data. FeedingInteractionHandler.java:36, FaunaNeedsSystem.java:94, FeedingComponent.java:138, SpeciesChannelInteractionHandler.java:47, fauna/species/whispering_death.json:channel.points, fauna/physics.json:stats.metabolism.
- **Combat reload can change an encounter.** Melee saves the phase but omits its timer, hit latch and target. Ranged saves exposed fuel/cooldown values but loads them separately from the authoritative controller phase/timer/fuel. A saved projectile omits launch speed and delayed-start state. Inferred consequences include shortened or repeated melee windows, early firing, or altered explosion scaling after reloading mid-attack. OmniMeleeAttackHandler.java:528, OmniMeleeAttackHandler.java:548, OmniAttackHandler.java:89, OmniAttackHandler.java:596, OmniAttackHandler.java:611, AttackProjectileEntity.java:376, AttackProjectileEntity.java:473.
- **Who sees the effect and who determines the hit deserve separate budgets.** Melee uses the nearest attacking head even for Speed Stinger's tail-themed attack. An elected client supplies multipart positions, while the server checks reporter, shape and distance. A projectile's beam can look dangerous along its whole length despite tip-only contact. The data packet size warning does not split large datasets. Inferred design consequence: adding more animals can increase bandwidth, part searches and projectile work together. CombatReach.java:38, StingAbility.java:64, FaunaMultipartComponent.java:264, PartReport.java:35, BeamStrategy.java:12, AttackProjectileEntity.java:306, DataSync.java:40.
- **Limited failure visibility.** Server genetics reload mutates some registries as it reads each layer. Client genetics, sounds and melee installation have silent exception paths. Failed host physics keeps its prior sheet; malformed species profiles can use defaults. A pack maker cannot infer the same effective state from a successful reload message in all systems. SpeciesGeneticsJsonLoader.java:49, SpeciesGeneticsJsonLoader.java:93, PhysicsSheetLoader.java:65, SpeciesProfiles.java:79, LibraryDataSets.java:78, LibraryDataSets.java:135, LibraryDataSets.java:147.

## 5. Comparison with Project Nublar

“Nublar today” distinguishes the accepted design from implementation status reported by the plan. These entries do not certify the current branch. The species reference defines the data contract, the reconciliation explains the earlier design proposals, and the later numbered decisions govern conflicts. Before assigning an addition, the searches covered feature-specs.md, engineering-backlog.md and art-list.md for independent and linked layer colours, weighted palettes, gene inheritance, trust, feeding, refusal, wound, limp, injury, phase, stagger, far paddock and tick budget. For example, the weighted palette roll is already explicit in engineering-backlog.md:1631, the wound/scar work in feature-specs.md:2860 and art-list.md:682, and the far-paddock guarantee in engineering-backlog.md:7000. See species-data-reference.md:16, ai-behaviour-genetics-reconciliation.md:144, performance-baseline.md:46.

| Item | What the mod does | Nublar today | Verdict | Why it matters in game | Nublar package |
|---|---|---|---|---|---|
| Coordinated hatch colours | SAME/SIMILAR can use an earlier layer's colour as an anchor. GeneticsSpawner.java:300, fauna/genetics/nightfury.json:linkage.rules. | F1.5/F2.2 already weight about six palettes per layer; players can edit layers and morphs tint them. Distinct dig-site looks and inherited horns are already decisions. engineering-backlog.md:1631, feature-specs.md:2456, D179, D248, D290. | worth adding onto Nublar's version | An optional correlation only for unedited hatch colours can keep a belly or marking in the body's colour family. Preserve chosen colours and morphs. | F1.5 / F2.2 |
| Inheritance and eggs | Engine crossover has no dragon caller; the host returns null for offspring. GeneticsCrossover.java:31, DragonBase.java:307. | F2.5 stores the parental mix at laying, number genes use the parents' midpoint plus variation, choice genes take one parent. F1.9 separates lab and nest hatch rates. The F2.5 status snapshot describes an egg copying the mother. feature-specs.md:2338, feature-specs.md:3110, D41, D71, D428. | Nublar equal or stronger | A player can improve a line and sample an egg; an unused allele algorithm supplies neither experience. | F2.5 / F1.9 |
| Adult stats versus growing animals | The body derives live effective stats and retains health share when recomputed; dragons always report adult. FaunaStatSheet.java:99, FaunaStatSheet.java:182, FaunaBase.java:4640. | F2.1 uses body, hitbox and stat growth, 8%/32% young heights and faster early health growth. The spec records placeholder stats and simple boxes in its code snapshot. feature-specs.md:2386, feature-specs.md:2448, D155, D485. | Nublar equal or stronger | The player sees a hatchling become a different-sized animal with age-appropriate survival chances. | F2.1 |
| Player gene readout | The book grades the individual after species scaling and injury. DragonPageSpread.java:523, DragonStatGrader.java:35. | F1.5 has gated edits, exact donor shares, preview and risk before synthesis; F2.0 has needs/condition feedback. The documented edit prototype lacks several accepted features. feature-specs.md:582, feature-specs.md:735, D149, D300. | Nublar equal or stronger | A letter grade describes an existing animal. Lab decisions need a visible explanation of what an edit will change. | F1.4 / F1.5 |
| Albino, temperament and powers | One named preset co-selects palette, aptitudes, hostility and private spawn conditions. Ordinary pale colours also exist. fauna/variants/albino_fury.json:profile, fauna/genetics/nightfury.json:color_loci.b. | F2.2 rolls albino/melanistic tints; F2.7 separately defines quirk and special-gene effects, including poison from hatch. F2.7's status snapshot says the special genes were pending. feature-specs.md:2456, feature-specs.md:3222, D68, D179, D181. | does not fit Nublar | Making every pale dinosaur hostile would erase the distinction between a visible morph and editable behaviour. | F2.2 / F2.7 |
| A rejected feeding attempt | A specific animal can refuse a food or an unsolicited meal, signal refusal and remember who made the offer. FeedingInteractionHandler.java:16, FeedingInteractionHandler.java:27, DragonBase.java:348. | F2.6 already has calm proximity, sneaking with the right food, stress below 20, hand-feed cooldown and feeder attribution; F2.0 shows mood/need icons. feature-specs.md:1703, feature-specs.md:3120, D149, D163, D287, D495. | worth adding onto Nublar's version | Distinguishing a rejected offer from an accepted bite helps a keeper see why trust failed to rise, without adding a new taming gate. | F2.6 |
| Rodeo and mount commands | Seven large species can test a rider; bond levels open whistle range, chest and targeting. QteTuning.java:33, WhistleStable.java:226, SaddleInteractionHandler.java:31. | F2.6 earns trust in the paddock. Riding comes later only for Triceratops, Gallimimus and Brachiosaurus. feature-specs.md:1703, feature-specs.md:1707, D163, D487. | does not fit Nublar | A mandatory mount test changes who can tame an animal and displaces paddock care. | F2.6; riding stays deferred |
| Long-term care | Meals restore food/HP, stamina depends on fatigue, an owned animal can collapse and recover. FaunaNeedsSystem.java:167, FaunaStaminaSystem.java:38, IncapacitationComponent.java:69. | F2.4 includes hunger, thirst, stamina, sleep, stress and company, escalating neglect and starvation. The status snapshot records stamina, hunger and thirst defects. feature-specs.md:2890, feature-specs.md:2988, D110, D258–D261. | Nublar equal or stronger | The park's outcomes depend on access to food, water and company. Chase fatigue already gives the player an escape route. | F2.4 |
| Roost versus nest and imprint | Existing structures support claims, sleeping and bounded communal occupancy. The adult cannot produce offspring. RoostBlockEntity.java:244, Bedding.java:72, DragonBase.java:307. | F2.5 has a female-built local-material nest, guard response and breeding gates; F1.9 hatchlings start without an owner. Personal space only, no home territory. feature-specs.md:3001, D17, D72, D152, D165, D166, D498. | does not fit Nublar | A placed controller or compulsory home would turn an open-ended herd and its temporary nest into a fixed-capacity colony. | F2.5 / F1.9 |
| Wild populations | Loaded-chunk candidate sampling plus age, moon, biome and census caps determine encounters. FaunaSpawner.java:63, spawn/nightfury.json:deviants.albino. | F2.1 specifies cloned founders, F1.9 then distinguishes lab and natural eggs. feature-specs.md:2369, feature-specs.md:1106, D17, D41. | does not fit Nublar | Finding a rare wild adult would skip fossil recovery, DNA, synthesis and egg care. | No Beta package |
| Attack contact and venom | Retry a moving target during the active window, use the nearest head for contact, separate the attack's dose from ordinary damage. OmniMeleeAttackHandler.java:382, CombatReach.java:38, fauna/melee/speed_stinger_sting.json:on_hit. | F2.1 ties contact to the attacking jaws, horn, claw or tail and the clip's hit instant. F2.6/F2.7 already specify venom and senses. feature-specs.md:2391, engineering-backlog.md:5505, D335, D499. | Nublar equal or stronger | Facing and anatomy should let the player predict where a dangerous blow lands. Status hits and telegraphs already have a home. | F2.1 / F2.6 / F2.7 |
| Functional local wounds | A sufficient tail-fin injury temporarily disables a Fury's flight until the timer recovers. DragonBase.java:493, DragonBase.java:546, fauna/wounds/nightfury.json:limit. | F2.1 has part multipliers, F2.3 has local cuts/scars and low-health limping, and flight is deferred. feature-specs.md:2391, feature-specs.md:2860, art-list.md:682, D06, D485. | worth adding onto Nublar's version | An explicitly approved injury could briefly affect the relevant ground action. The distinct addition is a recoverable functional consequence, not another wound sprite or a Beta flight system. | F2.1 / F2.3 |
| Voices and pitch | Data selects the voice for an action, its range and variance; per-animal voice gates suppress repeated triggers. SoundConfig.java:12, VoiceGate.java:7. | F2.3 already specifies voice pitch/variation and staggers pack calls; Art list contains species-specific sounds. engineering-backlog.md:3298, art-list.md:850, D351. | Nublar equal or stronger | Distinct voices help locate an animal in a herd. The existing plan already addresses simultaneous calls. | F2.3 |
| Near/far AI phases | Fixed UUID offsets stagger senses and slow far decisions but keep steering/actuation ticking. FaunaTicker.java:92, FaunaTicker.java:117. | BH.1 already profiles 100 animals, keeps distant care/breeding on time and specifies instrumentation. F2.3 requires terrain lean at every distance. engineering-backlog.md:7000, engineering-backlog.md:7019, feature-specs.md:2623, D415, D417, D419. | worth adding onto Nublar's version | Phasing expensive observations and low-priority decisions can reduce simultaneous repaths. Preserve elapsed needs, growth and breeding; measure at 50–100 animals. | BH.1 / F2.0 |
| Multipart network traffic | A selected viewer uploads six bytes per rendered slot, potentially every tick. FaunaMultipartComponent.java:371, PartReport.java:7. | F2.1 already commits to anatomy-based hit parts and terrain-aligned contact; BH.1 measures 100 animals. feature-specs.md:2375, engineering-backlog.md:7019, D06, D158, D380. | does not fit Nublar | Scaling hit authority with the number of observed slots couples combat to client presence and adds a steady stream at herd scale. | F2.1 / BH.1 |
| Pack errors and renderer ownership | Multiple readers drop bad rows independently, and client registry rebuilds sometimes discard errors. LibraryDataSets.java:78, LibraryDataSets.java:135, SpeciesProfiles.java:79. | M0.B00 defines per-species built-in fallback and named errors. F1.5 keeps gene effects in code for Beta; F2.2 uses the approved layer path. species-data-reference.md:5, D30, D69, D355, D436. | Nublar equal or stronger | Makers can identify the failing species, and existing clones retain a defined fallback. Keep cuboid GeckoLib models and the existing dependencies. | M0.B00 / F1.5 / F2.2 |

