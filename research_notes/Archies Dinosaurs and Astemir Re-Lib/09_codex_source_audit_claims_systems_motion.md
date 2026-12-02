## 1. Summary

- **The in-wall handler does not prevent the original damage.** It calls the superclass first. After a successful hit it adds a push of magnitude 0.05 and returns `false`. It never restores health. `AbstractComplexMob.java:305–337`
- **Archie normally stops following before the advertised switch back to walking.** His goal starts at 10 blocks and stops at 5. Its internal sprint thresholds are above 6 and below 4. At 12 it attempts teleportation. `ArchieEntity.java:251`; `FollowFriendGoal.java:46–65,88–107`
- **The two charges have different warnings and deadlines.** Lushsaur uses 46 and 140 ticks. Obsidiceratops uses 81 and 180. Both allow alignment to time out and both have a 100-tick cooldown. Neither checks follow range during the charge. `LushsaurAI.java:57–62`; `ObsidiceratopsAI.java:39–43`; `GoalChargeMeleeAttack.java:77–90,104–149`
- **There are 27 species stamps.** Six dinosaurs have four each. Sculksaur has three. Its guidebook row omits taming. `BadgesPage.java:37–45`
- **Held attachables work on humanoid models, including non-player humanoids.** Archie’s registers six held-item definitions. Dinosaur tack uses the dinosaur’s own model. Wearable armour uses a separate Fabric renderer. `MixinItemInHandLayer.java:35–55`; `CommonClient.java:98–108`; `CoralosaurClient.java:128–132`; `ArchiesDinosaursClient.java:57–101`
- **Astemir handles particle collision events.** It tests their impact speed before killing the particle. The missing lifetime-event components and unresolved child-effect IDs explain the broken Coralosaur effects more precisely. `ParticleMotionCollisionComponent.java:78–99`; `ComponentType.java:23–46`; `BedrockParticleManager.java:130–146`
- **A clip’s file length is not its in-game gait period.** Adult Therimoss has a 1-second walk clip. Its saturated walk cycle takes 1.25 seconds at 20 ticks/s. The distance covered still changes with travel speed. `therimoss.astemirmodel:131`; `TherimossClient.java:209–212`; `EntityLocomotion.java:106–118,223–230`
- **A step has no fixed 1° amplitude.** It applies a spring impulse. Ground eligibility comes from the camera entity’s root vehicle. The largest step call supplies intensity 1.099, which the constructor clips to 1. `ShakeUtil.java:10–29`; `ShakeInstance.java:36–58,289–297`; `SculksaurEffects.java:122–129`
- **Only the Sculksaur explosion creates an Archie coloured light.** It uses a 40-tick teal point light. The local surface lighting and visible scattering come from a depth-aware post-process. `SculksaurEffects.java:151–168`; `ColoredLightPass.java:47–104`

## 2. Claim audit

`R` means `notes/report.md`. `N01` through `N04` mean the correspondingly numbered notes. The verdict applies to the claim about the two supplied mods. Nublar proposals and comparisons have no local implementation to verify. Java citations use the filename. For the two `EntityUtils.java` files, the combat citations mean Archie’s `common/entity/utils/EntityUtils.java`.

Model citations give the **physical line containing the embedded JSON**, counting LF bytes from the start of the binary file. Each model’s complete JSON occupies one line. Embedded texture measurements use the same model citation and the loader’s texture-record layout. `AstemirModelLoader.java:91–119`; `work/audit_assets.py:7–19`

### Report A–D

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| Interrupted fade uses the displayed pose | R A1, N01:476, N04:445 | CONFIRMED | `TransitionNode.java:35–60,200–210` | Copies the last rendered buffer if at most one tick old and prior weight exceeds 0.0001. Otherwise it uses the ordinary transition path. |
| Catch-up sprint above 6, walk below 4 | R A2, N03:410 | WRONG | `ArchieEntity.java:251`; `FollowFriendGoal.java:46–65,88–107` | Those are the internal strict thresholds. Archie starts following at ≥10, stops at ≤5, doubles navigation speed above 6, suppresses sprint while crouched and attempts teleport at ≥12. This is the NPC’s goal. |
| Each active countdown sends one packet per animal per tick | R A3, N03:408 | NOT FOUND | `LushsaurEntity.java:363–379,678–683,704–719` | Three countdowns write changed synced fields each tick. The setters do not issue packets. No tracker implementation or packet trace establishes that count or the extrapolation to 100 packets. |
| Time-correct spline and three uneven-key percentages | R A4, N01:467 | CONFIRMED | `Keyframe.java:154–199`; `AMath.java:319–342` | The Astemir spline takes four key times. The 22.9%, 20.7% and 16.9% are measurements of Nublar models. Those models are absent. |
| Fading-out clips can still fire markers | R B1, N01:487 | CONFIRMED | `TransitionNode.java:103–134`; `ClipNode.java:50–70` | A live outgoing node still ticks at its effective weight. Events stop at weight ≤0.0001. A frozen snapshot has no event clock. |
| Hidden clip clock keeps running | R B2, N01:475 | WRONG | `ClipNode.java:50–70,151–155,196–198`; `EntityLocomotion.java:113–118` | By default the clip resets on loss of weight. An opted-in looping evaluator can tick while hidden. An externally supplied locomotion clock can also advance independently. Hidden clips skip event dispatch. |
| A one-shot freezes during fade-out | R B3 | CONFIRMED | `ClipNode.java:113–125`; `ActionState.java:118–143,201–209` | A nonlooping sample clamps at its end. `exitTime` can start the fade earlier. Holding the last action frame is a separate option. The report’s Nublar observation remains unverified. |
| Mouth effects need more than a bone pivot | R B4 | CONFIRMED | `ModelLocator.java:14–21`; `TransformSystem.java:169–188`; `LushsaurEffects.java:66–70` | Astemir supports an offset, rotated locator. The roar and eating tracks request `jaw`. Whether a particular Nublar pivot is adequate is unverified. |
| Entity-following emitter | R B5, N02:316 | CONFIRMED | `BedrockParticleManager.java:150–164` | Astemir supplies an entity-plus-transform position to its own emitter. The proposed vanilla 26.2 implementation is outside these trees. |
| Cheap visual when a heavy effect is off | R B6, N02:328 | CONFIRMED | `SculksaurEffects.java:151–168` | Specifically, disabled post-processing selects a jaw particle for the boss explosion. Shake runs in both branches. |
| Arrival height is half the body height | R B7, N03:420 | CONFIRMED | `SmoothPathNavigation.java:201–230` | Only above height 2. Otherwise tolerance is 1 block. The inequality is strict. Vanilla’s implementation is absent. |
| Sweep or stomp can lock turning | R B8, N03:415 | CONFIRMED | `LushsaurEntity.java:455–478`; `ObsidiceratopsEntity.java:391–409` | Lushsaur locks turn and travel for stomp and for tail swing before fade-out. Obsidiceratops locks both throughout its tail action. |
| Saddles, mounted attacks, cargo and flight | R C1, N03:435 | CONFIRMED | `LushsaurEntity.java:251–257,430–451`; `ChorusoatlEntity.java:316–335,375–385`; `CoralosaurMenu.java:22–30` | These are species-specific. “Late game” is an interpretation, not a single progression gate. |
| Two server switches for attacking players | R C2, N03:409 | CONFIRMED | `AbstractComplexMob.java:281–302,452–458` | Exact keys are `untamed_can_target_players` and `tamed_can_target_other_players`. |
| Step shake requires the player to stand on the ground | R C3, N02:322 | WRONG | `ShakeUtil.java:15–28`; `ShakeInstance.java:289–297` | Checks the camera entity’s root vehicle. An unmounted player is their own root. A passenger can receive shake on a grounded mount. |
| Step is a roughly 1° spring dip and roar adds noise | R C4, N02:323 | CONFIRMED | `ShakeUtil.java:10–29,62–95`; `ShakeInstance.java:93–115` | The shape is correct. `pitch(1)` enables the spring axis. It does not set its peak angle. Roar uses one spring and three noise layers. |
| In-wall damage becomes a 0.05-block push | R C5, N03:406 | WRONG | `AbstractComplexMob.java:305–337` | Superclass damage runs first. On success, the handler sums absolute suffocating-block centres at eye height, normalizes, multiplies by −0.05 and adds velocity. It returns false without undoing damage. This is neither a guaranteed displacement nor a reliable direction away from the wall. |
| Hungry animal gives a 200-tick grace period | R C6, N03:423 | WRONG | `ObsidiceratopsTargetGoal.java:18–53,64–85` | Untamed Obsidiceratops in LOW increments a counter on successful **goal checks** with an eligible living target in a 10-horizontal, 4-vertical search. It does not track the same player or elapsed game time. EMPTY searches immediately at 16 horizontal. NORMAL clears the counter. |
| Four paid stamps per creature | R C7 | WRONG | `BadgesPage.java:37–45,62–70`; `spot_lushsaur.json:31–38`; `kill_lushsaur.json:31–38`; `tame_lushsaur.json:31–38`; `master_sculksaur.json:91–115` | Six rows have spot, kill, tame, master. Sculksaur has spot, kill, master. Spot, kill and tame award 100 XP where present. Each master unlocks its species’ totem recipe. |
| Eating a pile enables hand-feeding, with no trust assigned to the supplier | R C8, N03:411 | CONFIRMED | `GoalTherimossEatPile.java:77–96,128–137`; `TherimossEntity.java:390–417` | The counter belongs to Therimoss. At ≥2 eaten food blocks, a tame attempt has probability 0.14. The pile logic stores no feeder UUID. The trust idea in N03 is a proposal. |
| Full Bedrock runtime, own renderer, vanilla setting bypass, no cap, four dead effects | R D:61, N02:304 | WRONG | `ComponentType.java:23–46`; `AstemirLibClient.java:110–115,142–143`; `EmitterSpawnRateSteadyComponent.java:12–35`; `InstancedParticleRenderer.java:34–61`; `BedrockParticleManager.java:130–154` | It implements a subset with its own renderer and a compatibility renderer. There is no vanilla particle-setting check on this route or shared world cap here. There **are** per-emitter caps. A 10,000-instance batch flush is another distinct limit. “Four dead effects” confuses working parent emitters with missing child effects. See §5. |
| Bloom, distortion, coloured light and fog | R D:62 | CONFIRMED | `BloomPass.java:14–30`; `DistortionPass.java:14–48`; `ColoredLightPass.java:24–50`; `FogManager.java:80–104` | These are real systems. A shader-pack compatibility rate cannot be inferred from their existence. |
| Attachable means player-only equipment, including Archie’s armour | R D:63 | WRONG | `MixinItemInHandLayer.java:35–55`; `MixinLivingEntityRenderer.java:26–37`; `CommonClient.java:98–108`; `ArchiesDinosaursClient.java:57–101` | The held-item hook accepts a living entity with a humanoid model. The armour-slot feature is installed more broadly. Archie’s six attachables are held items. Its wearable armour and dinosaur saddles take other paths. |
| Virtual animators play clips on vanilla players | R D:64, N01:492, N04:433 | CONFIRMED | `VirtualModelManager.java:42–49,94–116`; `VirtualAnimatorModule.java:77–130`; `ADPlayerAnimations.java:16–27` | Wide and slim players are built in. The registration API can also register other living entity types. |
| “Territory” means world generation | R D:65 | CONFIRMED | `Territory.java:26–38,98–99,238–252`; `ArchieHandler.java:85–93`; `ADTags.java:24` | No Archie Java import of the library territory system was found. Its “dino territory” NPC spawn check reads the `spawns_archie` biome tag. |
| Raptor home range around a nest | R D:66, N03:428 | CONFIRMED | `SculkraptorEntity.java:218–243,334–345` | Successful nest placement restricts the nearby **other** raptors to radius 32. Centre and radius are saved. |
| Late viewer receives an action in progress | R D:67, N01:482 | CONFIRMED | `FabricALMod.java:20–23`; `SyncedActionHolder.java:25–35`; `PacketActionState.java:61` | Payload is the current action tick **offset** and hand. It does not send an absolute world start time. |
| Triceratops recovery and 200–400-tick cooldown | R D:68 | NOT FOUND | `LushsaurAI.java:57–62`; `ObsidiceratopsAI.java:39–43` | Those are Nublar figures. Both Archie charge users specify 100 ticks. |
| Bouncing drips and vanilla ground expiry | R D:69, N02:312 | CONFIRMED | `ParticleMotionCollisionComponent.java:97–118`; `obsidiceratops_drink.particle.json:50`; `lushsaur_roar.particle.json:43` | Both behaviours exist in Astemir. A particle with contact expiry is killed before rebound. The cited vanilla `DripParticle.java` is absent. |
| Totems, trader companion, weak-point boss, armour sets | R D:70, N03:434 | CONFIRMED | `TotemBlockEntity.java:25`; `ArchieEntity.java:207–211,251`; `SculksaurHandler.java:89–98`; `SculksaurEntity.java:132–137,357–374`; `ArchiesDinosaursClient.java:104–138` | The boss has six groups containing 14 named wart bones. |
| Stolen egg hatches tame | R D:71, N03:436 | CONFIRMED | `SculkraptorNestEntity.java:206–212`; `DinoEggBlock.java:91–104,176–199` | Nest provides the egg. Placement records an owner. At hatch, a pet is tamed if the block entity resolves its owner. Wax pauses hatching. |
| Guidebook has stamps | R D:72, N04:457 | CONFIRMED | `BadgesPage.java:26–45,62–76,88–99` | Stamps display advancement completion. |

### Report E

The geometry figures below use raw longitudinal cube extents and exclude the synthetic `Model$Root` from the artist bone count. Counting every JSON bone adds one to each reported bone count. These lengths describe model data, not entity collision boxes. `AstemirModelLoader.java:126–139`; `work/audit_assets.py:46–49,58–68`

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| 16 units/block, median density 1, some 0.67 or 2 | R:82 | CONFIRMED | `AstemirModel.java:43`; `lushsaur_baby.astemirmodel:84`; `obsidiceratops.astemirmodel:595`; `work/audit_assets.py:59–68` | Median UV texels per nonzero face dimension is 1. Both exceptional ratios occur. |
| Small raptor 3 blocks, 128², 29 cubes, 27 bones | R:83 | CONFIRMED | `sculkraptor.astemirmodel:16` | Length 3.125. JSON contains 28 bones including the synthetic root. |
| Mid biped 7 blocks, 256², 89 cubes, 38 bones | R:84 | CONFIRMED | `therimoss.astemirmodel:131` | Length 7.03125. JSON contains 39 bones. |
| Large animals 8–12 blocks, 512², 90–195 cubes, 30–44 bones | R:85 | CONFIRMED | `chorusoatl.astemirmodel:160`; `lushsaur.astemirmodel:137`; `obsidiceratops.astemirmodel:595`; `sculksaur.astemirmodel:376` | Rounded lengths. In that order, exact lengths are 8.75, 11.5, 9 and 12.3125. Cube counts are 90, 102, 195 and 100. Artist bone counts are 40, 30, 44 and 41. |
| Giant 20 blocks, 1024², 169 cubes, 81 bones | R:86 | CONFIRMED | `coralosaur.astemirmodel:632` | Length 20.25. JSON contains 82 bones. |
| Tail 2–3 except one absent, neck 0–3, jaw 1, biped leg 3 | R:87 | WRONG | `chorusoatl.astemirmodel:160`; `coralosaur.astemirmodel:632`; `sculksaur.astemirmodel:376`; `sculkraptor_baby.astemirmodel:15` | Tail and neck summarize the principal adult chains reasonably. Chorusoatl has no named tail and has `jaw` and `down_jaw`. Sculksaur has `jaw1`, `jaw2`, `lowerteeth`. Leg counts depend on including the thigh and IK bones. |
| Adults 20–114 colours, dominant 10–45, babies far fewer | R:88 | WRONG | `sculksaur.astemirmodel:376`; `coralosaur.astemirmodel:632`; `chorusoatl_baby.astemirmodel:69`; `therimoss.astemirmodel:131`; `therimoss_baby.astemirmodel:50`; `sculkraptor.astemirmodel:16`; `sculkraptor_baby.astemirmodel:15` | Adult range is correct. The 10–45 colours cover **90% of nontransparent pixels**. Baby Chorusoatl has 11. Baby Therimoss has **89 versus 84** adult. Both Sculkraptors have 28. |
| Little dithering, no dark outline, most hue shifts below 15° | R:89 | CONFIRMED | `work/audit_assets.py:69–89`; `chorusoatl.astemirmodel:160`; `lushsaur.astemirmodel:137`; `obsidiceratops.astemirmodel:595`; `sculksaur.astemirmodel:376` | Adult dinosaur exact two-colour checker shares are about 0.67–3.12%. Most measured hue families shift under 15°. Some exceed it. Edge brightness varies across sheets. “No dark outline” and “noise” are style descriptions, not rules for every pixel. |
| Same-layout glow, 7–9 colours | R:90 | CONFIRMED | `obsidiceratops.astemirmodel:595`; `obsidiceratops_baby.astemirmodel:48`; `sculksaur.astemirmodel:376`; `ObsidiceratopsClient.java:195–224`; `SculksaurClient.java:169–196` | Creature glow PNGs have 7, 8 and 9 visible RGB colours respectively. They render over the same geometry and UVs. |
| Babies are separate models, 0.42–0.64 length, half- or quarter-width textures | R:91 | CONFIRMED | `coralosaur.astemirmodel:632`; `coralosaur_baby.astemirmodel:57`; `sculkraptor.astemirmodel:16`; `sculkraptor_baby.astemirmodel:15`; remaining pairs in §6 | Rounded endpoints are 8.46875/20.25 = 0.4182 and 2/3.125 = 0.64. Coralosaur and Obsidiceratops use quarter-width sheets. The other four use half-width sheets. |
| Mono 32 kHz, typically 3–5 idles, 2–3 hurts, 3–4 steps, 11–28 files | R:92 | CONFIRMED | `sounds.json:282–330,367–381,497–513,542–550,637–668,687–705`; `work/audit_assets.py:29–35` | All 173 Ogg identification headers say one channel and 32,000 Hz. Dinosaur file counts are Chorus 28, Coral 11, Lush 24, Obsidi 22, Raptor 20, Sculksaur 17, Theri 20. Archie has 24. |
| Red hit tint about 0.5 s at 18:31, 41:29 and 51:51 | R:98 | NOT FOUND | `07b_video_motion_study.md:53–57,63–65,85` | The local evidence for those timestamps is the prior observer’s account. |
| Broadside turn about 1.7 s at 34:22 | R:99 | NOT FOUND | `07b_video_motion_study.md:54,92` | The two prior readings agree. There are no source frames here for an independent measurement. |
| Throw phases 1.1, 0.13, 0.87 s | R:100 | NOT FOUND | `07b_video_motion_study.md:14–18,84–86`; `therimoss.astemirmodel:131` | The clip supplies animation time. It does not establish the three video phase boundaries. |
| Whip phases 0.47, 0.73, 0.54, 0.80 s | R:101 | NOT FOUND | `07b_video_motion_study.md:56,87`; `obsidiceratops.astemirmodel:595` | The first 0.47 combines the note’s 0.20 wind-up and 0.27 cocked pose. File `attack2` lasts 3.2917 s. |
| Boss lift 0.27 s and lunge 0.26 s | R:102 | NOT FOUND | `07b_video_motion_study.md:64,89`; `sculksaur.astemirmodel:376` | File `attack` lasts 1.375 s. The source does not label the quoted video intervals. |
| Therimoss cycle 1.13–1.27 s and bob 9–14% | R:103 | NOT FOUND | `07b_video_motion_study.md:14,50,91`; `TherimossClient.java:209–212` | The computed adult saturated period, 1.25 s, is consistent with that range. The pixel-height finding remains unverified. |
| Foot slides 7–9 px in 0.13 s | R:104 | NOT FOUND | `07b_video_motion_study.md:11–15,69–71` | Requires the original frames and camera motion. |
| Turn lean multiplier 0.8–1.3, cap 15–20°, smoothing 0.2–0.3 | R:110, N04:448 | CONFIRMED | `CommonRootOperations.java:124–134`; `LushsaurClient.java:87`; `ObsidiceratopsClient.java:92`; `SculkraptorClient.java:55` | These are species presets. The roll target uses negative body-yaw change while translating. |
| Turning above 1.5° contributes 0.012 blocks per degree | R:111, N01:499 | CONFIRMED | `EntityLocomotion.java:69–73,97–118,283–288`; `SculksaurEntity.java:503–504`; `ChorusoatlEntity.java:488–489` | Uses **smoothed** turn rate and only the excess over 1.5°. The boss sets 0.003. Chorusoatl suppresses the contribution in flight. |
| Must face within 15°, re-aim every 4–8 ticks | R:112, N03:407 | WRONG | `GoalChargeMeleeAttack.java:104–138,147–168` | Alignment also succeeds after 15 ticks at any angle. Look control runs every goal tick. The 4–8 interval is for navigation requests. |
| Nest trips within 4 blocks, once per 12,000 ticks per player | R:113, N03:427 | WRONG | `SculkraptorNestEntity.java:155–167,194–195` | Distance ≤4 is correct. The repeat test is strictly `last + 12000 < now`. Earliest repeat is **12,001** ticks, per UUID per nest. At most one player trips a nest on a tick. |
| Dust sheet has ten 16×16 frames; material follows effect category | R:115 | CONFIRMED for sheet; WRONG for material rule | `sculksaur_walk_2.particle.json:35–45`; `ParticleAppearanceBillboardComponent.java:116–136`; `lushsaur_eat.particle.json:7–8`; `lushsaur_roar.particle.json:7–8`; `obsidiceratops_drink.particle.json:7–8` | The PNG is 160×16. This definition supplies `max_frame: 9`, which the runtime treats as a **count**. Its highest possible index is 8. Leaves use alpha cutout, roar droplets use blend, drink droplets use additive. |

### Ideas in N01

Rows already audited above retain their verdicts. The line in the second column identifies the individual Ideas row.

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| Binary model with embedded PNGs | N01:464 | CONFIRMED | `AstemirModelLoader.java:91–119` | Header, little-endian lengths, named texture blobs, then UTF-8 JSON. |
| Baked per-bone vertices and CPU skinning | N01:465 | CONFIRMED | `ModelBone.java:70–77`; `QueuedModelVertexBatcher.java:27–43,79–89` | Vertices and normals are transformed on the CPU. |
| Named bone-relative locators | N01:466 | CONFIRMED | `AstemirModelLoader.java:203–220`; `TransformSystem.java:169–188` | Position and rotation are separate from the bone pivot. |
| Nonuniform Catmull–Rom | N01:467 | CONFIRMED | `Keyframe.java:154–199`; `AMath.java:319–342` | Uses neighbouring timestamps. |
| Bézier key interpolation | N01:468 | CONFIRMED | `Keyframe.java:140–152`; `AMath.java:283–318` | Uses interval and handle times and values. |
| Step-aware blend at 0.5 | N01:469 | CONFIRMED | `BoneState.java:59–92` | Flagged translation, rotation or scale switches at `t ≥ 0.5`. |
| Additive rotation is relative to rest | N01:470 | CONFIRMED | `BoneState.java:99–125` | Forms the delta with inverse rest rotation. |
| Exact-name and regex masks | N01:471 | CONFIRMED | `BoneMask.java:37–43,77–84` | Both factories exist. |
| Keyed bone reparenting | N01:472 | CONFIRMED | `AnimationTrack.java:49–52,95–116`; `TransformSystem.java:96–115` | Selects an attachment parent during pose evaluation. |
| Global-rotation channel | N01:473 | CONFIRMED | `AnimationTrack.java:40–52`; `TransformSystem.java:157–163` | The track flag compensates parent rotation. It is not specific to head pitch. |
| Runtime mirroring | N01:474 | CONFIRMED | `ClipNode.java:83–101,201–220`; `AnimationChannel.java:9–20` | Translation X and rotation Y/Z change sign as appropriate. |
| Hidden clips never advance or fire | N01:475 | WRONG | `ClipNode.java:50–70,196–198` | No event dispatch. An opted-in looping evaluator can advance. |
| Interrupted transition snapshot | N01:476 | CONFIRMED | `TransitionNode.java:35–49,200–210` | Freshness and weight gates apply. |
| First true state wins | N01:477 | CONFIRMED | `StateMachineNode.java:55–69` | The ordered scan breaks at the first match. |
| Different fade-in and fade-out smoothing | N01:478 | CONFIRMED | `Weight.java:102–125,164–165` | Independent step values. |
| Inverse-square 2D blend | N01:479 | CONFIRMED | `BlendSpace2DNode.java:139–153` | Near-coincident sample has a special case. |
| Graph defined in Java | N01:480 | CONFIRMED | `AbstractNode.java:28`; `LushsaurClient.java:169–181` | Species code constructs the graph. |
| Shared action length, fades, exit and hold | N01:481 | CONFIRMED | `ActionState.java:44–54,118–143,201–209,281–283`; `SyncedActionHolder.java:21–35` | Seconds are converted to ticks. |
| Late-join “start tick” | N01:482 | WRONG | `SyncedActionHolder.java:25–35`; `PacketActionState.java:61`; `FabricALMod.java:20–23` | The result is late-viewer sync. The wire value is elapsed action ticks. |
| Early blend-out | N01:483 | CONFIRMED | `ActionState.java:138–169,201–209` | The caller chooses the fade start. |
| Speed-safe tick dispatch | N01:484 | CONFIRMED | `ActionState.java:116–131` | Dispatches crossed integer ticks. A held final frame can invoke the last tick repeatedly. |
| Gameplay hit hard-coded at tick 8 | N01:485 | CONFIRMED | `LushsaurEntity.java:158–165` | Lushsaur bite. |
| Sound, particle and script clip events | N01:486 | CONFIRMED | `AnimationEvent.java:369–390,422–445` | Script events invoke the animator module. |
| Events require effective weight | N01:487 | CONFIRMED | `ClipNode.java:50–71` | Threshold is strictly above 0.0001. |
| Crossing scan, loop wrap, cap four | N01:488 | CONFIRMED | `AnimationEventTrack.java:76–111` | Four **per marker per tick**. Multiple distinct markers may each fire. |
| Action/task sequence | N01:489 | CONFIRMED | `ActionSequence.java:17–28`; `LushsaurEntity.java:501–510` | Used for emerge followed by stomp. |
| Goal cooldown and chance | N01:490 | CONFIRMED | `AdvancedGoal.java:15–27,39–45` | Both checks exist. |
| Client-to-server action packet | N01:491 | CONFIRMED | `AstemirLib.java:47–56` | The handler resolves and plays an action subject to its target checks. |
| Virtual player animation | N01:492 | CONFIRMED | `VirtualModelManager.java:42–49`; `VirtualAnimatorModule.java:77–130` | Wide and slim model selection. |
| Compiled Molang, integer-indexed storage | N01:493 | CONFIRMED | `Molang.java:160–179,253–276`; `EvaluationContext.java:8–10,78–87` | Expressions are compiled. Query, variable and temporary values use arrays. |
| Data-defined custom, spring, step and wiggle easing | N01:494 | CONFIRMED | `Easing.java:36–40,272,506,554,593` | All four implementations exist. |
| Chase, spring and tween floats with partial-tick sampling | N01:495 | CONFIRMED | `ChasingFloat.java:30`; `SpringFloat.java:35`; `TweenFloat.java:26–44` | These are different update rules. |
| Exponential smoothing | N01:496 | CONFIRMED | `LerpedFloat.java:29–36` | `1 − exp(−0.05/τ)` for a fixed tick, with an immediate branch for nonpositive τ. |
| Distance-driven gait and stride | N01:497 | CONFIRMED | `GaitChannel.java:44–50,100–103`; `EntityLocomotion.java:106–118` | These are two different implementations. Archie’s species use the latter. See §6. |
| Gait hysteresis | N01:498 | CONFIRMED | `Gait.java:43–49`; `GaitChannel.java:46–50` | The active state changes which threshold is used. |
| Turn-in-place phase | N01:499 | CONFIRMED | `EntityLocomotion.java:97–118,283–288` | Default and species exceptions appear under R:111. |
| Backward latch, cos 75°, two ticks | N01:500 | CONFIRMED | `DirectionLatch.java:4–28`; `GaitChannel.java:10–13` | Free direction change can take one tick. Archie’s `EntityLocomotion` instead tests an angle of 90°. `EntityLocomotion.java:84–89` |
| Tail and rope springs | N01:501 | CONFIRMED | `PhysicsModule.java:60–82,170–195`; `LushsaurClient.java:190–214` | The chain resets after an anchor jump exceeding 16 blocks. |
| Five rays per foot and body drop | N01:502 | CONFIRMED | `LegSolverModule.java:63–85,156–172` | Five when foot radius >0.01, otherwise one. Uses highest foot sample and lowest leg offset for the body. |
| Rate-limited damped head look | N01:503 | CONFIRMED | `Modifier.java:192–220` | Yaw and pitch have separate target limits. |
| Bank on turn | N01:504 | CONFIRMED | `CommonRootOperations.java:124–134` | Requires horizontal movement. |
| Slope pitch | N01:505 | CONFIRMED | `CommonRootOperations.java:83–96` | Uses vertical displacement divided by horizontal travel. |
| Smoothed body yaw | N01:506 | CONFIRMED | `CommonRootOperations.java:152–165` | Interpolates wrapped yaw. |
| Breathing, bobbing, landing squash, hurt tilt | N01:507 | CONFIRMED | `Modifier.java:260–295` | All four procedural modifiers exist. |
| Render-created system discarded when unseen | N01:508 | CONFIRMED | `AstemirEntityRenderer.java:75–77`; `TransformSystem.java:191–200`; `MixinEntity.java:55–57` | Active within one rendered frame. Discard threshold is **more than** 120 rendered frames. |
| Client ray against posed bone boxes | N01:509 | CONFIRMED | `Raycast.java:369–404` | This is a model-space hit query. |

### Ideas in N02

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| Full Bedrock particle runtime | N02:304 | WRONG | `ComponentType.java:23–46`; `ParticleEmitterConfig.java:49–75` | Subset. Supports Molang and named events, with omissions described in §5. |
| Bedrock-to-vanilla subset reader or offline converter | N02:305 | NOT FOUND | `ParticleConfigLoader.java:49–72`; `BedrockParticleManager.java:150–154` | A proposal. The shipped loader constructs Astemir emitter configs. |
| Instanced raw-GL renderer | N02:306 | CONFIRMED | `InstancedParticleRenderer.java:34–61,84–91`; `AstemirLibClient.java:142–143` | Default path. Compatibility mode selects another renderer. |
| Own particle atlas pages | N02:307 | CONFIRMED | `ParticleConfigLoader.java:99–120,171–180` | Packs and registers atlas pages. |
| Flipbook stretched over life | N02:308 | CONFIRMED | `ParticleAppearanceBillboardComponent.java:98–104,116–136` | `max_frame` is treated as frame count. |
| Age gradient multiplied by a separate code tint | N02:309 | WRONG | `ParticleTintComponent.java:130–168`; `ClientParticleEmitter.java:257–280` | Gradient or colour expression writes particle RGBA. The upload passes those channels. No separate arbitrary code-tint multiplier appears on this path. |
| Size over age | N02:310 | CONFIRMED | `ParticleAppearanceBillboardComponent.java:40–46`; `lushsaur_roar.particle.json:10–18,38–42` | Billboard dimensions evaluate expressions and multiply by emitter scale. |
| Chips use the ground block | N02:311 | CONFIRMED | `sculksaur_run_1.particle.json:7–8,28–40`; `BedrockParticleManager.java:203–205`; `LushsaurEffects.java:84–88` | Caller supplies a block state and the terrain atlas supplies its sprite. |
| Bounce and contact expiry | N02:312 | CONFIRMED | `ParticleMotionCollisionComponent.java:97–118` | Separate hit branches. Vanilla comparison unverified. |
| `lookat_direction` stretches with velocity | N02:313 | WRONG | `particle.glsl:42,85–98`; `lushsaur_roar.particle.json:37–43` | Velocity orients the quad. Size expressions stretch it. Speed magnitude does not automatically lengthen it. |
| Flat emitter-space decals | N02:314 | CONFIRMED | `particle.glsl:100–117`; `sculksaur_tail.particle.json:21–42`; `coralosaurus_upwater_event.particle.json:27–41` | XZ orientation is relative to the emitter. |
| Clip particle key with locator | N02:315 | CONFIRMED | `AnimationEvent.java:247–264,369–390` | Resolves a named transform. |
| Moving-entity emitter | N02:316 | CONFIRMED | `BedrockParticleManager.java:157–164` | Uses entity and transform. Individual particle motion also depends on local-space settings. |
| 90-block spawn-packet radius | N02:317 | CONFIRMED | `PacketEmitterSpawn.java:21`; `FabricServerNetworkPlatformHelper.java:16–35` | Sends within squared distance ≤8,100, in the same server level. |
| Per-emitter cap and pooling | N02:318 | CONFIRMED | `EmitterSpawnRateSteadyComponent.java:12–35`; `EmitterSpawnRateInstantComponent.java:13–22`; `BedrockParticleManager.java:59–67,150–154`; `ParticleDataBuffer.java:4–17` | Emitters are pooled. Particle state uses reusable indexed storage. |
| Distance and frustum culling | N02:319 | CONFIRMED | `ClientParticleEmitter.java:220–257,297–307` | World emitter rejected beyond 96 blocks. Particle bounds also get a frustum test. Near-space modes bypass those world checks. |
| Fail-soft loading | N02:320 | WRONG | `ParticleConfigLoader.java:49–72` | “Log and skip” is the proposal. The supplied loader collects failures and throws before atlas preparation. |
| Squared trauma and distance falloff | N02:321 | CONFIRMED | `ShakeInstance.java:88–115,120–146,197–201` | Both default to exponent 2. The spring has a different amplitude formula. |
| Ground-only shake | N02:322 | CONFIRMED | `ShakeInstance.java:289–297` | Root vehicle of the camera entity supplies the ground flag. |
| Step spring and roar noise | N02:323 | CONFIRMED | `ShakeUtil.java:10–29,62–95` | Roar also contains a spring impulse. |
| Step mass sets radius | N02:324 | CONFIRMED | `ShakeUtil.java:10–14` | `min(18, 5 + 2√max(0.1,m))`. |
| Shake applied to camera | N02:325 | CONFIRMED | `MixinGameRenderer.java:60–79` | Multiplies the camera quaternion after camera setup. |
| Bloom for glows | N02:326 | CONFIRMED | `BloomPass.java:14–30`; `ObsidiceratopsClient.java:222–225` | Glow layers can supply the bloom buffer. |
| Screen-space shockwave | N02:327 | CONFIRMED | `DistortionPass.java:14–48`; `SculksaurEffects.java:151–165` | Boss explosion spawns the wave. |
| Particle fallback | N02:328 | CONFIRMED | `SculksaurEffects.java:151–168` | Specific to the post-processing branch. |
| Coloured dynamic lights | N02:329 | CONFIRMED | `ColoredLightEngine.java:8–46`; `ColoredLightPass.java:47–104` | See §5 for cost and scope. |
| Area fog and ambient lighting | N02:330 | CONFIRMED | `FogManager.java:80–104,183–189`; `LightManager.java:29–53` | Both can read biome atmosphere. |
| Separate baby effects and locators | N02:331 | CONFIRMED for assets; WRONG as a general runtime claim | `coralosaurus_wake_b_1.particle.json:4–12`; `CoralosaurEffects.java:17–23,39–57`; `coralosaur_baby.astemirmodel:57` | Baby files and `body_baby` exist. The shown wake/swim tracks send the shared registered effects to the baby locator. Existence of a baby file does not establish playback. |
| Large soft-glow sprites | N02:332 | CONFIRMED | `glow_pixel.png:1`; `light_2.png:1`; `obsidiceratops_drink.particle.json:7–8,43–48` | The canvases are 128² and 256². The drink samples an 8×8 region of the former. |

### Ideas in N03

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| In-wall immunity and push | N03:406 | WRONG | `AbstractComplexMob.java:305–335` | Damage precedes the push. See R C5. |
| Align, warn, charge, hit, cooldown | N03:407 | CONFIRMED for phases; WRONG for follow-range exit | `GoalChargeMeleeAttack.java:57–90,104–180` | Also allows alignment timeout and a charge ending without an attack. |
| Per-tick synced countdowns | N03:408 | CONFIRMED for writes; NOT FOUND for packet count | `LushsaurEntity.java:363–379,678–683,704–719` | Packet batching and tracker count require additional evidence. |
| Player targeting switches | N03:409 | CONFIRMED | `AbstractComplexMob.java:291–302,452–458` | Applies to tameable dinosaur settings. |
| Follow sprint with 6/4 hysteresis | N03:410 | WRONG as observed follow behaviour | `ArchieEntity.java:251`; `FollowFriendGoal.java:61–65,92–105` | The registered goal stops at 5. |
| Pile gives trust to the food supplier | N03:411 | WRONG | `GoalTherimossEatPile.java:86–96`; `TherimossEntity.java:390–417` | Per-animal food counter gates taming. No supplier identity. |
| Weighted attacks, ranges and cooldowns | N03:412 | CONFIRMED | `GoalActionSelector.java:24–68,73–78`; `WrappedAction.java:36–57` | Filters before weighted selection. Individual cooldowns are optional. |
| Fixed attack hit tick | N03:413 | CONFIRMED | `LushsaurEntity.java:149–165` | Headbutt 10, bite 8. |
| Forward area hit from body yaw | N03:414 | CONFIRMED | `EntityUtils.java:141–160,203–212` | Box search, then normalized horizontal dot-product test. |
| Freeze sweep/stomp travel and yaw | N03:415 | CONFIRMED | `LushsaurEntity.java:455–478` | Tail swing releases during fade-out. |
| Eased yaw, turn slowdown, speed ramp | N03:416 | CONFIRMED | `SmoothMoveControl.java:195–202,280–290` | Ground slowdown begins above 60°. Minimum yaw step 2.5° where applicable, maximum 45°. |
| Head leads and recentres | N03:417 | CONFIRMED | `SmoothBodyControl.java:39–74` | Uses head stability and different standing/moving interpolation. |
| Navigation with per-mode evaluators | N03:418 | CONFIRMED | `SmoothPathNavigation.java:42–61`; `NavigationType.java:75–85,111–143,190` | Ground, swim, fly and climb modes. |
| Four-node body-width shortcut test | N03:419 | CONFIRMED | `SmoothPathNavigation.java:206–222`; `NavigationType.java:152–180` | Four candidates **including** current next node, so at most three later indices. Swim skips this loop. Ground samples a voxel volume. |
| Height-based vertical arrival | N03:420 | CONFIRMED | `SmoothPathNavigation.java:225–231` | `height/2` above height 2, else 1. |
| Path node cap | N03:421 | CONFIRMED | `SmoothPathNavigation.java:53` | `min(2048, floor(followRange × 16))`. |
| Lava search is unbounded | N03:422 | WRONG | `ObsidiceratopsGoalDrinkLava.java:132–155` | Search volume is 33×9×33 = 9,801 positions. Sorted qualifying candidates have no smaller independent path-test budget. Stops at first reachable path. |
| Resource-graded aggression with timer | N03:423 | CONFIRMED | `ObsidiceratopsTargetGoal.java:27–53` | Counts eligible checks. R C6 gives the limits. |
| Sneaking or held food can calm an approach | N03:424 | CONFIRMED | `LushsaurAI.java:47–55,123–125`; `ChorusoatlTargetGoalWarn.java:25–31,57–62` | Sneaking excludes the player from the Lushsaur avoidance predicate. Chorus fruit suppresses the Chorusoatl warning goal. |
| Flee with fewer than three mates | N03:425 | CONFIRMED | `SculkraptorEntity.java:545–548,598–603,641–648` | Untamed, player target, fewer than three **other** qualifying raptors within 32. Flee memory is `80 − 20 × others` ticks if a path exists. |
| Shared pack alarm and anger | N03:426 | CONFIRMED | `SculkraptorEntity.java:587–619` | Nest alarm adds 200 anger. Other vibration processing compares anger with neighbours. |
| Player trips nest alarm | N03:427 | CONFIRMED | `SculkraptorNestEntity.java:155–167,194–195` | See R:113 for the strict cooldown. |
| Nest home range | N03:428 | CONFIRMED | `SculkraptorEntity.java:334–345` | Radius 32 after successful placement. |
| Coralosaur grabs, drags and buries prey | N03:429 | CONFIRMED | `CoralosaurEntity.java:459–496` | Tracks the victim passenger and drives downward motion during drag. |
| Emerge after three hits, arrow immunity | N03:430 | WRONG | `LushsaurEntity.java:492–510,645–653` | Burial sets tolerance 3. Third successful hurt starts emerge and stomp. The arrow branch is a **75% roll** on the checked source entity being `AbstractArrow`. |
| Lava need and bucket storage | N03:431 | CONFIRMED | `ObsidiceratopsEntity.java:329–342,367–385` | Lava-state hunger and the tamed adult’s 0–15 bucket inventory are separate values. |
| Wall-climb controller | N03:432 | CONFIRMED | `ClimbController.java:17,56`; `TherimossClient.java:185–212` | Therimoss has climbing control and climbing animation states. |
| Flight, aerial attack and nearest-ally flock | N03:433 | CONFIRMED | `ChorusoatlGoalFollowPack.java:42–56`; `ChorusoatlAI.java:82`; `ChorusoatlEntity.java:180–188` | The follow goal also enforces its distance band. |
| Warden-related boss and wart weak points | N03:434 | CONFIRMED | `SculksaurHandler.java:89–98`; `SculksaurEntity.java:132–137,357–374`; `SculksaurClient.java:73–78` | Handler attempts a boss spawn near a Warden and targets it on success. |
| Saddle, riding and rider attacks | N03:435 | CONFIRMED | `MountComponent.java:101–131`; `LushsaurEntity.java:251–257,430–451`; `DinoMenu.java:32–38` | Mount and species code divide the work. |
| Wax pauses eggs; hatchling tamed to placer | N03:436 | CONFIRMED | `DinoEggBlock.java:91–104,119–142,176–199` | Conditional on pet type and a resolvable owner. |
| Spot advancement uses view cone | N03:437 | CONFIRMED | `PlayerMixin.java:45–64` | Every 40 ticks. Includes visibility, distance and line of sight. Dot threshold is `0.85 − 0.025/distance`. |
| Two-handed item rule | N03:438, N04:438 | CONFIRMED | `PlayerMixin.java:67–74`; `twohanded/AbstractContainerMenuMixin.java:1` | The server also removes an incompatible occupied off-hand stack and tries to return it to inventory. |
| Pet and mount components | N03:439 | CONFIRMED | `AbstractComplexMob.java:79`; `AbstractComplexMount.java:42`; `EntityComponentHolder.java:16–23,57–60` | Separate components are added to the holder. |

### Ideas in N04

| Claim | Where in notes | Verdict | Evidence file:line | Correction or qualification |
|---|---|---|---|---|
| Item on humanoid bones, clips per view | N04:431 | CONFIRMED | `AttachableSystem.java:82–115`; `RibBowAttachable.java:39–70` | Third-person humanoid binding and first-person view graph differ. |
| Custom armour model on player | N04:432 | CONFIRMED | `ArchiesDinosaursClient.java:57–101,104–138` | Fabric `ArmorRenderer` copies the humanoid pose and enables the equipped slot’s parts. |
| Clips pose vanilla player for weapons | N04:433 | CONFIRMED | `ADPlayerAnimations.java:22–27`; `ChorusScytheAnimations.java:19–41` | Separate virtual-player animation registration. |
| Busy arm yields at 0.35 in, 0.2 out per tick | N04:434 | CONFIRMED | `VirtualHumanoidAdjustment.java:28–33,56–64,67–106` | Independent arm fades. |
| Rider clips use mount action clock | N04:435 | CONFIRMED | `OnLushsaurPlayerAnimations.java:49–61,94–101` | Uses an `ActionEvaluator` supplied by the mount. |
| Animated rider seat and camera | N04:436 | CONFIRMED | `PassengerLayer.java:45–70`; `CoralosaurClient.java:97–112`; `CameraMixin.java:31–42` | Mount point may be a locator or bone. Coralosaur also has a victim point. |
| Rider lean ×2, ±45°, 0.2/tick | N04:437 | CONFIRMED | `OnLushsaurPlayerAnimations.java:68`; `ADModifiers.java:27–41` | Requires horizontal motion. |
| Two-handed off-hand lock | N04:438 | CONFIRMED | `PlayerMixin.java:67–74` | See N03:438. |
| Tack and storage are conditional model bones | N04:439 | CONFIRMED | `CoralosaurClient.java:128–132`; `ObsidiceratopsClient.java:113–117`; `TherimossClient.java:139–141` | Full species breakdown in §5. |
| Claw tiers reuse geometry | N04:440 | CONFIRMED | `TheriClawsAttachable.java:73–92`; `TherimossClient.java:234–265` | Five held textures and five dinosaur overlay textures. |
| Emissive layer plus bloom | N04:441 | CONFIRMED | `ScorchingHornAttachable.java:89–94`; `ObsidiceratopsClient.java:222–225`; `SculksaurClient.java:169–196` | Horn and Obsidiceratops use `eyesNoCull`. Sculksaur uses `eyesTranslucent`. |
| Lava-state texture crossfade | N04:442 | CONFIRMED | `ObsidiceratopsClient.java:205–220` | Previous texture alpha is `1 − progress`, drawn over current texture. |
| Roar-time glow envelope | N04:443 | CONFIRMED | `SculksaurClient.java:169–196` | Action-time window 0.7–4.7 s. Outside that window it uses the ordinary pulse. |
| Override only keyed bones | N04:444 | CONFIRMED | `LayerNode.java:76–87` | Exact test is `layer.isModified()`. A procedural change can qualify too. |
| Interrupted-fade snapshot | N04:445 | CONFIRMED | `TransitionNode.java:35–49,200–210` | Gated as in R A1. |
| Distance-driven walk and run | N04:446 | CONFIRMED | `EntityLocomotion.java:80–118,223–230` | Different scaling and caps apply to walk and run. |
| Head look 10% of error, 10° step, 45° yaw, 65° pitch | N04:447 | CONFIRMED as a preset | `Modifier.java:208–220`; `LushsaurClient.java:111`; `CoralosaurClient.java:128` | Coralosaur uses 45° pitch. Therimoss also applies a half-strength neck contribution. `TherimossClient.java:139–140` |
| Turn lean values | N04:448 | CONFIRMED | `CommonRootOperations.java:124–134`; `LushsaurClient.java:87`; `ObsidiceratopsClient.java:92` | See R:110. |
| Tail gravity −0.03, stiffness 0.15, inertia 0.4 | N04:449 | CONFIRMED with qualification | `ObsidiceratopsClient.java:184–192`; `TherimossClient.java:223–229`; `PhysicsModule.java:132–135` | The inertia pair is **0 translation, 0.4 rotation**. |
| Five foot rays | N04:450 | CONFIRMED | `SculksaurClient.java:155–157`; `LegSolverModule.java:156–168` | The boss registers two feet with radius 1.5, enabling all five rays per foot. |
| Body yaw smoothing 30% per tick | N04:451 | CONFIRMED | `CoralosaurClient.java:92`; `CommonRootOperations.java:157–165` | Render-body operation uses angular interpolation. |
| Procedural sit poses | N04:452 | CONFIRMED | `ChorusoatlClient.java:94–101`; `ObsidiceratopsClient.java:122–126`; `SculkraptorClient.java:68–72` | Weighted bone rotations and translations. |
| Standing/moving attack clip swap | N04:453 | CONFIRMED with qualification | `ObsidiceratopsClient.java:168–178` | It is a weighted blend. `attack1` gets `attack × (1 − walk)` and `attack1_move` gets `attack × walk`. |
| Code event tracks, ground checks, pitch and shake | N04:454 | CONFIRMED | `LushsaurEffects.java:71–102`; `ObsidiceratopsEffects.java:100–110` | Adult step pitch base 0.8 and baby 1.1, plus random `[0,0.4)`. Neither species applies ordinary step shake to babies. |
| Multipart debug hitboxes | N04:455 | CONFIRMED | `EntityRenderDispatcherMixin.java:20–34` | Draws interpolated part boxes. |
| Baby model swap and upscale | N04:456 | CONFIRMED | `CoralosaurClient.java:193–201`; `ADRootOperations.java:8–10` | The operation compensates entity scale with its reciprocal. Model proportions already differ. |
| XML guidebook, rendered page curl, eased popups, badges | N04:457 | CONFIRMED | `GuidebookData.java:21–26`; `PageBuffer.java:16,65–69`; `AnimatedBookFlipper.java:32`; `PopupManager.java:25–26,41–42`; `BadgesPage.java:88–99` | Badges query actual advancement progress. |
| Appear/hover/click tweens, 1.05 hover scale | N04:458 | CONFIRMED | `AppearAnimation.java:1`; `HoverAnimation.java:98`; `ClickAnimation.java:52` | 1.05 is a preset. “Ding” names a click animation. |
| Inventory preview follows mouse | N04:459 | CONFIRMED | `DinoScreen.java:45–66` | Draws the actual mount, preview scale 6. |
| First-person-mod ignore rules | N04:460 | CONFIRMED | `punchy_rules/ignore_items.json:1` | The compatibility data is shipped. |

## 5. Four systems in depth

### Particle collision

The emitter integrates velocity at 20 Hz, applies parametric motion, then passes the **total proposed displacement** to collision. An absent component or `enabled ≤ 0` permits the move. Otherwise it tests a sphere at the proposed endpoint against block collision shapes, using `collision_radius × emitter scale`. Local particle positions are converted to world coordinates for the test. The deepest overlap supplies the normal and penetration. Fast travel can cross a thin obstacle between endpoints. `ClientParticleEmitter.java:163–193`; `ParticleMotionCollisionComponent.java:57–80,121–135`; `CollisionHelper.java:310–345,461–529`

On contact, impact speed is `20 × length(displacement)`. Matching named events run for `speed ≥ min_speed`. Contact expiry then kills the particle and returns. A survivor moves out by `normal × penetration`. For incoming velocity, `v′ = v − (1 + restitution)(v·normal)normal`. Outgoing velocity is left alone. Zero restitution removes the inward component. `ParticleMotionCollisionComponent.java:81–127,138–147`; `CollisionHelper.java:44–65`

Friction is implemented as drag on **all axes**. An inward hit writes `extraDrag = currentBaseDrag + collision_drag`. Subsequent integration uses `(v + acceleration/20) × exp[−(baseDrag + extraDrag)/20]`. The extra factor starts at zero on particle creation. Repeated hits overwrite it. With constant base drag, the post-hit coefficient is therefore `2 × baseDrag + collision_drag`. Defaults are enabled 1, drag 0, restitution 0, radius 0 and expiry false. `ParticleMotionCollisionComponent.java:21–26,105–118`; `ClientParticleEmitter.java:163–175,451`; `ParticleMotionDynamicComponent.java:49–60`

**All 37 Archie declarations.** Each filename below ends in `.particle.json`. The number after it is the component’s first line. All use the default enabled expression.

| Collision drag | Restitution | Radius | Expire | Particle files and lines |
|---:|---:|---:|---|---|
| 10 | 0.1 | 0.1 | No | `chorusoatl_take_off_1:40` |
| 0 | 0.1 | 0.1 | Yes | `chorusoatl_scream_2:49`, `chorusoatl_scream_3:60`, `lushsaur_roar:43`, `obsidiceratops_agro_2:49` |
| 1 | 0.01 | 0.01 | Yes | `coralosaurus_upwater_3:100`, `coralosaurus_upwater_4:100`. Both request collision event `event`, minimum speed 0. |
| 3 | 0.2 | 0.1 | No | `coralosaurus_wake_5:55` |
| 10 | 0.2 | 0.1 | No | `lushsaur_charge_trail:41`, `lushsaur_attack3:41`, `lushsaur_down_ground:41`, `lushsaur_up_ground:41`, `lushsaur_up_ground_2:50`, `obsidiceratops_agro_1:41`, `obsidiceratops_run_2:41`, `sculksaur_explosion_ground:51`, `sculksaur_death_ground:41`, `sculksaur_roar_3:40`, `sculksaur_run_1:41`, `sculksaur_spawn:40`, `sculksaur_spawn_2:41`, `sculksaur_spawn_3:40`, `therimoss_beak_attack_2:41` |
| 0.1 | 0.1 | 0 | No | `lushsaur_eat:52` |
| 0 | 0.2 | 0.1 | No | `obsidiceratops_drink:50`, `obsidiceratops_eat_3:50` |
| 5 | 0.2 | 0.1 | No | `obsidiceratops_eat:48`, `obsidiceratops_eat_2:48` |
| 0 | 0 | 0.2 | No | `sculkraptor_projectile_2:59` |
| 4 | 0 | 0.1 | No | `sculkraptor_projectile_impact_2:60` |
| 0 | 0 | 0.1 | No | `sculksaur_explosion_3:73`, `sculksaur_death_3:72` |
| 3 | 0 | 0.2 | No | `sculksaur_death_2:60` |
| 0.1 | 0.1 | 0.1 | No | `therimoss_eat:52` |
| 10 | 0.2 | 0.05 | No | `therimoss_ranged_attack:41`, `therimoss_ranged_impact_1:40`, `therimoss_diging:41` |

**What fails in the four-file example.** Both upwater parent effects are explicitly spawned. Their collision action requests `minecraft:rain_splash_particle`. The Astemir lookup requires a registered config ID or path. No such registration was found. Their separate lifetime-expiration request for splash and ripple has no registered lifetime-event component. `wake_2` likewise declares an unsupported emitter creation-event component for `wake_4`. The manual-rate ripple file exists, but the registered component list lacks manual rate, and the default spawn component is steady at 20/s. These findings do not justify calling four entire parent effects dead. `coralosaurus_upwater_3.particle.json:49–61,79–81,100–110`; `coralosaurus_upwater_4.particle.json:49–61,79–81,100–110`; `coralosaurus_wake_2.particle.json:25–43`; `coralosaurus_upwater_event.particle.json:12`; `CoralosaurEffects.java:17–23,44–54,63–87`; `ADParticleEmitters.java:50–55`; `ParticleEvent.java:70–87`; `BedrockParticleManager.java:130–146`; `ComponentType.java:23–46`; `ClientParticleEmitter.java:395–399`; `EmitterSpawnRateSteadyComponent.java:12–20`

### Charge attacks

| Phase | Actual rule | Evidence |
|---|---|---|
| Eligible | Requires elapsed cooldown, live target, species predicate, position-to-position distance ≥6 blocks and a non-null path requested with accuracy 0. The code does not require the path to reach its endpoint. | `GoalChargeMeleeAttack.java:57–74`; `LushsaurAI.java:57–62,100–111`; `ObsidiceratopsAI.java:39–43,63–65` |
| Align | Stop navigation. Look at the target with 30° yaw and pitch parameters each goal tick. Compute wrapped horizontal yaw error against entity yaw. Advance at error **<15°** or expiry of a **15-tick** timer. | `GoalChargeMeleeAttack.java:93–115,147–151` |
| Warn | Stop navigation each tick, run the warning action once, count down the species timer. Its timer is independent of the warning clip’s length. | `GoalChargeMeleeAttack.java:117–122,153–160` |
| Charge | Request navigation immediately, set charging true, play charge sound. First charge tick is eligible to request a path again. Subsequent requests are `4 + nextInt(5)` ticks apart. Look control still runs each tick. | `GoalChargeMeleeAttack.java:104–105,123–139,162–169` |
| Contact or timeout | Check melee reach **before** timeout. Reach is shortest 3D separation of the two bounding boxes. Lushsaur threshold is 2 blocks, Obsidiceratops 3. Then filter attack choices by a **second** distance, between entity positions. Contact can therefore end the run with no eligible attack. | `GoalChargeMeleeAttack.java:123–138,171–179`; `AbstractComplexMob.java:272–279`; `ObsidiceratopsEntity.java:525–527`; `EntityUtils.java:32–34,73–81`; `WrappedAction.java:47–53` |
| Attack and stop | Store target, select eligible action by weight, start if present, clear charging. Next attacking tick stops the goal. Losing the live target also stops it. Stop clears navigation and starts the 100-tick cooldown. The goal does not wait for hit, recovery or clip end. A new start still has to pass the species action predicate. | `GoalChargeMeleeAttack.java:77–90,141–143,171–179`; `GoalActionSelector.java:24–68` |

| Species | Speed, warning, time limit | Attack on contact | Evidence |
|---|---|---|---|
| Lushsaur | Navigation multiplier **2.5**. Warn **46 ticks**. Charge at most **140 ticks**. Goal priority 3. Warn action is a 2.5 s roar, fade in/out 0.2/0.8 s, exit at 2.0 s, roar sound tick 10. | Headbutt and bite each weight 0.4, equal chance if both eligible. Both require position distance ≤5 adult or ≤2 baby. Headbutt clip 0.75 s, fades 0.1/0.4, exit 0.6, hit tick **10**, damage ×1.8333334, knockback ×0.2. Bite clip 0.7917 s, fades 0.1/0.4, exit 0.5, hit tick **8**, damage ×1.1666666, knockback ×0.1. Default adult raw damage **11 or 7**, knockback **0.2 or 0.1**. Baby raw damage **11/3 or 7/3**. | `LushsaurAI.java:37–44,57–69`; `LushsaurEntity.java:108,149–165,202–206`; `EntityUtils.java:99–118` |
| Obsidiceratops | Navigation multiplier **1.5**. Warn **81 ticks**. Charge at most **180 ticks**. Goal priority 2. Warn action is 4 s, fades 0.2/0.6, exit 3.6, sound on start. | Only hit/headbutt, weight 0.4. Position distance ≤3 adult or ≤1.5 baby. Clip 2.625 s, fades 0.1/0.4, exit 2.3, hit tick **10**, damage ×1.75, knockback ×0.2. Default adult raw damage **14**, baby **14/3**. Default knockback **0.3** at either age. Tail is an ordinary melee option. | `ObsidiceratopsAI.java:30–43`; `ObsidiceratopsEntity.java:89,243–258,265–267`; `EntityUtils.java:99–118` |

Raw damage is before target mitigation. On the hit tick, a stored target must still pass melee reach and target eligibility. Enchantments can modify attack damage and knockback. The horizontal knockback occurs after successful damage. With no stored target, the helper instead searches forward with radius `2 × mob width` and cosine threshold −1. There is no general charge-contact damage. `ActionTargetEntity.java:11–20`; `EntityUtils.java:99–160`

| Block breaking | Rule | Evidence |
|---|---|---|
| Lushsaur in motion | Charging plus mob griefing. Scans the bounding box inflated by 1, destroys tagged vegetation without drops. Tag contains bamboo, big dripleaf, moss block/carpet, cave vines, both azaleas, lily pad and leaves. A separate untamed wall-clearing check runs every 10 ticks. | `LushsaurEntity.java:400–424`; `lushsaur_break_vegetation_blocks.json:2–12` |
| Lushsaur headbutt | At tick 10, ray reach 3, sphere radius 3, chance 1, drops enabled. Uses hit location or end of view ray. Excludes obsidian, crying obsidian and `#minecraft:wither_immune`. The helper checks server side but has no mob-griefing test. Bite does not call it. | `LushsaurEntity.java:149–165`; `EntityUtils.java:168–196`; `lushsaur_break_immune_blocks.json:2–6` |
| Obsidiceratops in motion | Charging plus mob griefing. Bounding box inflated by 1. Destroys nether wart blocks, warped wart blocks and leaves without drops. Despite the tag name, the condition does not test `isTamed()`. No extra block break in the hit action. | `ObsidiceratopsEntity.java:243–250,300–315`; `wild_obsidiceratops_breaks.json:2–6` |

### Attachables

**Definition and binding.** Java registers a model or model selector, item/context predicate, first- and third-person system factories, optional second-hand and bone-display predicates, and mirroring policy. The binary asset provides textures, bone hierarchy, optional binding expressions and clips. The runtime keeps systems per living entity, equipment slot, view and model ID. A listener can initialize an animator graph, tick it and update it for rendering. Molang receives the slot and first-person flag. `Attachable.java:12–38,95–153,167–205`; `AttachableContainer.java:45–84`; `AttachableSystem.java:60–79,272–309`; `AstemirModelLoader.java:91–119`

**What can wear one.** First person intercepts the local player’s hand render, uses equip/swing transforms, checks both hands, and can suppress the second hand. Third-person held rendering accepts a `LivingEntity` whose rendered model is a `HumanoidModel`. The armour-slot feature is added to every vanilla `LivingEntityRenderer` and visits feet, legs, chest and head. The normal armour piece can be suppressed when an attachable matches. For humanoids, binding tries the model bone’s expression, its name and then a root fallback for the slot. Recognized parts are head, body, left/right arm, leg and item. Item bindings use the corresponding arm with hand offsets. There is also a target-model-part lookup by matching name. A matching transform receives the local animated translation, rotation and scale. `MixinItemInHandRenderer.java:70–80,148–174`; `MixinItemInHandLayer.java:35–55`; `MixinLivingEntityRenderer.java:26–37`; `AttachableFeature.java:16–19,38–44`; `MixinHumanoidArmor.java:29–39`; `Binding.java:14–21`; `AttachableSystem.java:82–142,165–209`

**Views.** First person uses its own animated item in hand space, with a left-hand reflection, vanilla swing, and different offsets for root-bound models. Third person follows the posed target model. Archie’s player-body weapon animations are separate virtual clips. Its dinosaur renderer extends `EntityRenderer` directly, so the universal vanilla living-renderer equipment layer does not install itself on those dinosaurs. Even the humanoid-looking Archie NPC uses explicit item layers on `RightArm` and `LeftArm`. `AstemirAttachableRenderer.java:32–71,77–102`; `ADPlayerAnimations.java:16–27`; `AstemirEntityRenderer.java:42`; `ArchieClient.java:96–100`

| Every Archie attachable | First person | Third person and binding | Evidence |
|---|---|---|---|
| Chorus Scythe | Hold, attack 1, attack 2, spin | Held item clip. Bone uses current item-slot expression. Separate player-body attack graph. | `ChorusScytheAttachable.java:28–53,63–72`; `chorus_scythe.astemirmodel:18`; `ChorusScytheAnimations.java:22–41` |
| Lushsaur Mace | Hold, attack, spin | Held item clip. Model has `rightItem`. | `LushsaurMaceAttachable.java:27–44,55–63`; `lushsaur_mace.astemirmodel:6` |
| Rib Bow | Hold, draw using item-use clock, release | Hold and draw. Slot-bound bow root, string and arrow bones. | `RibBowAttachable.java:29–48,62–79`; `rib_bow.astemirmodel:15` |
| Sculk Bow | Hold, draw, release | Graph selects hold or draw. Asset also contains `third_person_release`, which this item graph does not select. Root uses current slot. | `SculkBowAttachable.java:28–49,63–80`; `sculk_bow.astemirmodel:15` |
| Therimoss Claws | Hold and attack. Separate authored hand groups. | Hold clip. Main/off-hand bindings, mirroring disabled. Two-handed tag exposes both groups. One-handed use masks the unused group. Selects copper, iron, gold, diamond or netherite texture. | `TheriClawsAttachable.java:28–41,50–68,73–92`; `therimoss_claws.astemirmodel:21` |
| Scorching Horn | Hold and use | Hold and use. Main-hand expression, animated rings, main and glow textures. Rings require the horn in use and the use counter above 10. | `ScorchingHornAttachable.java:33–56,72–98`; `scorching_horn.astemirmodel:11` |

The six registrations are exhaustive in `CommonClient.java:98–108`. Their six model paths are in `ADAttachableModels.java:14–26`.

| Dinosaur gear | Bones, visibility and texture | Evidence |
|---|---|---|
| Lushsaur | `saddle` subtree includes `saddle_seat`. Show `saddle` when saddled. Show `mase` when it has its tail mace. Shearing separately controls moss. Uses embedded `main`. | `lushsaur.astemirmodel:137`; `LushsaurClient.java:111–114,217–220` |
| Chorusoatl | Saddling exposes `saddle`, `bandage_neck`, `bandage`, `snaffle` and their children, including seat and bridle parts. Uses `main`. | `chorusoatl.astemirmodel:160`; `ChorusoatlClient.java:47–53,88–89,181–187` |
| Therimoss | Saddling exposes `saddle`, `saddle_head`, `saddle_neck1`, `saddle_neck2`. An adult with equipped claws gets one of five `claw_*` overlays over `main`. Baby setup draws `main`. | `therimoss.astemirmodel:131`; `TherimossClient.java:53,139–141,232–265,275–278`; `TherimossMenu.java:20–30` |
| Obsidiceratops | `saddle_body`, `saddle_head` and `bone3` follow saddle state. Four gold spears are forced hidden. Chains also exist in the mesh. The body draws `main`, `lava_low` or `lava_empty`, with the previous state fading over it and `glow` above. No switchable cargo-chest bone was found. | `obsidiceratops.astemirmodel:595`; `ObsidiceratopsClient.java:57–68,113–117,205–226` |
| Coralosaur | Show `harness` when saddled and hide three back coral groups. `storage1`…`storage8` follow the eight `hasChest(i)` bits. Saddled seat uses `harness`, bare seat uses `body`, victim uses `head`. Boat lead uses `harness_leash`. Adult sheet is `coralsauruss`, baby sheet `baby_coralsaurus`. | `coralosaur.astemirmodel:632`; `CoralosaurClient.java:47–56,69–87,128–132,186–199`; `CoralosaurEntity.java:327–329`; `CoralosaurMenu.java:22–30` |
| Sculkraptor and Sculksaur | No saddle, harness or equipped armour layer found. Raptor `chest_left`/`chest_right` are anatomical bones. Boss wart visibility and glow are combat effects. | `sculkraptor.astemirmodel:16`; `SculkraptorClient.java:124–134`; `sculksaur.astemirmodel:376`; `SculksaurClient.java:73–78,169–196` |
| Species armour sets | The six wearable sets use humanoid armour meshes, 128×128 layer definitions and `ArmorRenderer.renderPart`. No corresponding dinosaur armour-slot renderer was found. | `ArchiesDinosaursClient.java:57–101,104–138`; `DinoMenu.java:32–38`; `TherimossMenu.java:20–30`; `CoralosaurMenu.java:22–30` |

### Coloured light

| Component | What it does | Evidence |
|---|---|---|
| `ColoredLight` | Point or spot with a position supplier, RGB, radius, intensity, lifetime and alive condition. Spot cutoff is the cosine of half the cone angle. Defaults are white, radius 10, intensity 1, downward direction, cone 60°, lifetime −1 and no automatic fade. Timed fade multiplies intensity by `(1−progress)²`. Explicit fade-and-kill uses squared remaining fraction. | `ColoredLight.java:27–37,41–82,161–173` |
| `ColoredLightEngine` | Keeps three 128-float arrays for position/radius, colour/intensity and direction/cone. Transforms positions and spot directions into view space. Point lights use cone sentinel −2. Up to **64 live instances**, first **32** prepared for a render. Dead instances are removed on tick. | `ColoredLightEngine.java:8–46`; `WorldEffectEngine.java:24–68` |
| Entity and hand light | Separate CPU query sums intensity times `(1−d/r)²`, with a smooth cone edge for spots. It raises the packed **scalar** block-light channel up to 240 and preserves sky light. Checks `0.000001 < d² < r²`. Used for rendered entities and the first-person hand, sampled 1.2 blocks above the player. | `ColoredLightEngine.java:50–92`; `MixinEntityRenderer.java:15–20`; `MixinItemInHandRenderer.java:110–112` |
| `ColoredLightPass` | Runs before the hand when enabled and lights exist. Renders depth-aware volumetrics at half width and height, then horizontal and vertical bilateral blur, then a full-resolution composite with scene colour and depth. The composite reconstructs surface position and normal for local illumination. | `ColoredLightPass.java:24–50,53–104`; `colored_light/composite.glsl:26–39,107–151` |
| Cost | Three half-resolution temporary targets and **four draws** per active pass. Blur radius 5 gives up to 11 sample positions per direction. Blur depth thresholds are 0.5 and 2.5. Analytic point-light scattering is cheaper than the 8–20 samples per intersected spot segment. Volumetric and composite passes both loop over prepared lights. CPU packed-light queries can inspect every live instance. | `ColoredLightPass.java:53–104`; `bilateral_blur.glsl:15,45–62`; `volumetric.glsl:37–61,79–108,124–139`; `composite.glsl:120–151`; `ColoredLightEngine.java:50–80` |
| `LightManager` | Reads the atmosphere of the biome at the last camera block. Each client tick eases brightness and RGB 10% toward the target. Neutral target is brightness 0 and RGB 1. Rendering interpolates previous/current values. | `AstemirLibClient.java:68–72`; `LightManager.java:25–53,57–93` |
| `MixinLightTexture` | Caches interpolated values at light-texture update. Brightness becomes `min(1, original+boost)`. Each lightmap pixel uses `factor = boost × (1−max(x,y)/15)` to interpolate each RGB channel toward `channel × biomeTint`. With zero boost the pixel-tint branch has no effect. | `MixinLightTexture.java:31–72` |

**Does it need a shader?** The localized Archie effect does. The mod supplies the shaders itself. A separate player-installed shader pack is unnecessary. Lightmap editing alone can reproduce the biome-wide tint or brightness change. A lightmap entry knows only sky-light and block-light levels. It cannot distinguish two equally lit surfaces at different positions relative to the blast, reconstruct their normals or draw light scattering between the camera and a surface. `ColoredLightPass.java:24–25,60–66,95–104`; `composite.glsl:107–151`; `volumetric.glsl:113–141`; `MixinLightTexture.java:53–68`

**Archie use.** Sculksaur’s explosion at clip time **4.68 s** creates a point light following the entity at eye height. RGB **(0, 0.5, 0.5)**, radius **20 blocks**, initial intensity **20**, lifetime **40 ticks**, quadratic fade. It also creates a separate shockwave. Disabled post-processing selects a particle at the jaw. No second Archie `ColoredLight` creation or Archie biome-atmosphere lighting registration was found. `SculksaurEffects.java:64–69,151–168`; `PositionSupplier.java:74–88`; `PostProcessEngine.java:315–316`

## 6. Clips and gait

### Clips parsed from the models

Parallel lists in the clip and length columns correspond left to right. **Hold** is the file’s `hold` flag. **Once** denotes the nonlooping default when the field is absent. Both sample the end pose when asked for a time beyond the end. A graph can separately force looping. For the two sculk species, prepend the indicated prefix to **each** listed clip name. `Animation.java:14–22`; `ClipNode.java:113–125,191–198`

| Creature and model evidence | Clip | Length in seconds | Loop |
|---|---|---|---|
| Archie `archie.astemirmodel:24` | `look_at_target`, `idle`, `walk`, `run`, `swim`, `swim_idle`, `sneak_idle`, `sneak_walk`, `swim_idle_transition` | 0, 2, 1, 0.5833, 1.2083, 4, 8, 1.5, 1.2083 | Loop |
| Archie | `hurt` | 0.75 | Once |
| Archie | `attack` | 2 | Hold |
| Chorusoatl adult `chorusoatl.astemirmodel:160` | `idle`, `blink`, `walk`, `fly1`, `fly2`, `fly_idle`, `death_air_fall_idle` | 1.92, 2.48, 1.92, 2.96, 5.76, 1.32, 2 | Loop |
| Chorusoatl adult | `shake` | 2.8 | Once |
| Chorusoatl adult | `scream`, `attack1`, `attack2`, `attack3`, `up`, `land`, `fly_attack`, `death_ground`, `death_air_initial`, `death_air_ground_impact` | 5.56, 1.52, 2.8, 1.68, 0.88, 0.68, 1.56, 2, 3.5, 1.5833 | Hold |
| Chorusoatl baby `chorusoatl_baby.astemirmodel:69` | All 18 adult clips above, with identical lengths and flags, plus `knock` | `knock` 0.96 | Once for `knock` |
| Coralosaur adult `coralosaur.astemirmodel:632` | `look_at_target`, `breathable_bubbles`, `body_yaw`, `open_eyes`, `idle`, `sleep`, `swim`, `drag_down`, `remove_corals` | 0, 1, 0, 0, 3, 3, 3, 1.5, 0 | Loop |
| Coralosaur adult | `wake`, `bite`, `grab`, `bury`, `special`, `camo`, `death` | 15, 3, 2.25, 4.7917, 3.5, 3, 3 | Hold |
| Coralosaur baby `coralosaur_baby.astemirmodel:57` | `idle`, `sleep`, `swim`, `drag_down`, `look_at_target`, `open_eyes`, `breathable_bubbles` | 3, 3, 2, 1.5, 0, 0, 1 | Loop |
| Coralosaur baby | `wake`, `bite`, `bury`, `grab`, `special`, `camo`, `death` | 9.5, 3, 4.7917, 2.25, 3.5, 3, 3 | Hold |
| Lushsaur adult `lushsaur.astemirmodel:137` | `idle`, `walk`, `run`, `hide`, `run_attack`, `rest` | 4, 2, 0.6667, 0, 0.6667, 4 | Loop |
| Lushsaur adult | `attack4`, `roar`, `attack1`, `attack2` | 1.9583, 2.5, 0.75, 0.7917 | Once |
| Lushsaur adult | `death`, `bury`, `emerge`, `attack3`, `eat`, `up`, `down` | 3, 2.5833, 2.4583, 1.25, 4.75, 3.5, 3.5 | Hold |
| Lushsaur baby `lushsaur_baby.astemirmodel:84` | All 17 adult names and lengths. One changed flag, `attack3` | 1.25 | Once for baby `attack3`; other flags as adult |
| Obsidiceratops adult `obsidiceratops.astemirmodel:595` | `idle`, `walk`, `run`, `charge`, `eat` | 4, 2.125, 0.8333, 0.8333, 8 | Loop |
| Obsidiceratops adult | `death`, `agro`, `attack1`, `attack1_move`, `attack2`, `drink1`, `drink2` | 1.5, 4, 2.625, 2.625, 3.2917, 4, 8 | Hold |
| Obsidiceratops baby `obsidiceratops_baby.astemirmodel:48` | `idle`, `walk`, `run`, `charge`, `eat` | 4, 2.125, **0.6667**, **0.6667**, 8 | Loop |
| Obsidiceratops baby | `death`, `agro`, `attack1`, `attack1_move`, `drink1`, `drink2` | 1.5, 4, 2.625, 2.625, 4, 8 | Hold |
| Sculkraptor adult and baby `sculkraptor.astemirmodel:16`, `sculkraptor_baby.astemirmodel:15` | Prefix `animation.ec_ad.sculkraptor.` — `walk`, `idle`, `run` | 0.8333, 8, 0.5833 | Loop |
| Sculkraptor adult and baby, same prefix | `sniff`, `bite`, `ranged`, `scream`, `death` | 4.75, 1.25, 2.1667, 2.25, 1.875 | Hold |
| Sculksaur `sculksaur.astemirmodel:376` | Prefix `animation.ec_ad.sculksaur.` — `idle`, `walk`, `run1`, `run3`, `warts`, `tendrils` | 1.92, 1.92, 0.8, 0.8, 1.92, 0.64 | Loop |
| Sculksaur, same prefix | `run2`, `listen`, `roar`, `attack`, `tail_attack`, `death`, `spawn`, `explosion` | 1.2, 6.72, 5.72, 1.375, 2.28, 6.6, 11.04, 7.76 | Hold |
| Therimoss adult `therimoss.astemirmodel:131` | `idle`, `walk`, `run`, `resting`, `climb_idle`, `climb_up`, `climb_down`, `fall_idle` | 4, 1, 0.75, 2, 4, 0.75, 0.75, 1 | Loop |
| Therimoss adult | `down`, `up`, `climb_start`, `climb_stop`, `climb_finish`, `eat`, `jump`, `land`, `attack1`, `attack2`, `attack3`, `death` | 2.5, 3.5, 1.1667, 1.3333, 3, 4.25, 0.75, 1.25, 2, 3.5, 2.75, 2.5 | Hold |
| Therimoss baby `therimoss_baby.astemirmodel:50` | All 20 adult names and flags. Changed lengths for `walk`, `climb_stop`, `jump`, `land` | **1.0833, 1.5, 0.9583, 1.5** | Loop, Hold, Hold, Hold respectively |
| Other entity models | Nest `remove_eggs`; Sculkraptor projectile `idle`; Therimoss projectile `thrown` | 0.8333, 0, 0.5 | Hold, Loop, Loop. `sculkraptor_nest.astemirmodel:9`; `sculkraptor_projectile.astemirmodel:4`; `therimoss_projectile.astemirmodel:4` |

Two differences between available and played clips matter here. Sculksaur’s run graph selects **`run3`**. Both Coralosaur models contain **`camo`**, while their client graph requests **`down`** for the camouflage action. `SculksaurClient.java:138–150`; `CoralosaurClient.java:137–143`; `coralosaur.astemirmodel:632`; `coralosaur_baby.astemirmodel:57`

### In-game cycle and stride

The graph uses the difference between successive entity positions. It signs horizontal displacement according to whether travel is within 90° of body yaw, caps its magnitude at `M`, then smooths it. It can add `(abs(smoothed turn rate) − 1.5) × turnFactor` above the dead zone. Walk phase adds at most `a = 0.02` per tick. Run phase adds visual speed times `a/M`. The evaluator multiplies the accumulated phase by the species clip multiplier `k`. The clip wraps in **seconds of clip time**. `EntityLocomotion.java:52–73,80–139,199–205,223–230,266–267`; `ClipNode.java:77–86,113–125`

For settled, straight, forward motion at actual speed `v` blocks/tick, let `u = min(v,M)` and `L` be the authored clip length. Above the inactivity threshold, at 20 ticks/s:

| Quantity | Walk, or Coralosaur swim | Run |
|---|---|---|
| Cycle time in seconds | `L / [20 × k × min(u,0.02)]` | `L / [20 × k × u × 0.02/M]` |
| Stride in blocks per complete cycle | `20 × v × cycle time` | `20 × v × cycle time` |

The table evaluates walk at **0.10 actual blocks/tick**, where its clock is already saturated, and run at the species’ **phase cap `M`**. These are reproducible reference conditions. For example, at 0.05 instead of 0.10, the walk periods below stay the same and their strides halve. The movement attribute is listed separately because navigation speed, turning, acceleration and rider control affect actual displacement. `SmoothMoveControl.java:195–202`; `MountComponent.java:101–115`; `ServerConfig.java:262–271`; `ADEntityTypes.java:45–102`

| Creature | Default movement attribute | `k` walk/run | Walk cycle s / stride blocks at 0.10 | Run cycle s / stride blocks at `M` | Graph and speed evidence |
|---|---:|---|---|---|---|
| Archie | 0.20 | 3.5 / 3.5 | 0.714 / 1.429 | 0.417 / 2.000 | `ArchieEntity.java:103,271–272`; `ArchieClient.java:82–93` |
| Lushsaur, both ages | 0.20 | 3.5 / 3.5 | 1.429 / 2.857 | 0.476 / 2.286 | `LushsaurEntity.java:108,247–248`; `LushsaurClient.java:169–181` |
| Therimoss adult | 0.30 | 2 / 2.5 | 1.250 / 2.500 | 0.750 / 3.600 | `TherimossEntity.java:102,204–205`; `TherimossClient.java:209–215` |
| Therimoss baby | 0.30 | 2 / 2.5 | **1.354 / 2.708** | 0.750 / 3.600 | Same graph; `therimoss_baby.astemirmodel:50` |
| Obsidiceratops adult | 0.30 | 3.5 / 4 | 1.518 / 3.036 | **0.521 / 2.500** | `ObsidiceratopsEntity.java:89,167–168`; `ObsidiceratopsClient.java:154–169` |
| Obsidiceratops baby | 0.30 | 3.5 / 4 | 1.518 / 3.036 | **0.417 / 2.000** | Same graph; `obsidiceratops_baby.astemirmodel:48` |
| Sculkraptor, both ages | 0.40 | 3.5 / 3.5 | 0.595 / 1.190 | 0.417 / 2.000 | `SculkraptorEntity.java:97,277–278`; `SculkraptorClient.java:112–125` |
| Sculksaur | 0.40 | 3.5 / 3 | 1.371 / 2.743 | **0.667 / 5.333** | `SculksaurEntity.java:130,503–504`; `SculksaurClient.java:138–150` |
| Chorusoatl, both ages | 0.20 ground, 1.0 flying | 3.5 / — | 1.371 / 2.743 | No ground run clip | `ChorusoatlEntity.java:79,488–489`; `ChorusoatlClient.java:150–167` |
| Coralosaur adult | 0.20 | 3.5 swim / — | Swim **2.143 / 4.286** | No walk or run clip | `CoralosaurEntity.java:136,724–725`; `CoralosaurClient.java:177–183` |
| Coralosaur baby | 0.20 | 3.5 swim / — | Swim **1.429 / 2.857** | No walk or run clip | Same graph; `coralosaur_baby.astemirmodel:57` |

`M = 0.24` and run selection starts at absolute smoothed speed ≥0.20 for the ordinary walk/run graphs. Sculksaur uses `M = 0.40`, threshold 0.30 and responsiveness 0.4. Sculkraptor uses responsiveness 0.6. The others shown use 0.3. The boss turn factor is 0.003 versus the default 0.012. Charge clips use the same run evaluators as their species. Archie gives swimming and sneaking priority over running. Its saturated swim and sneak-walk periods are 0.863 and 1.071 s. Chorusoatl’s flight clips use the linear clock, with flap `fly1` 2.96 s, glide `fly2` 5.76 s and hover `fly_idle` 1.32 s. `EntityLocomotion.java:266–288`; species constructors in the table; `ArchieClient.java:84–93`; `ChorusoatlClient.java:152–167`; `LinearEvaluator.java:22`; `archie.astemirmodel:24`; `chorusoatl.astemirmodel:160`

## 7. Camera shake

### Formula, defaults and caps

Each rendered frame advances by elapsed wall seconds, capped at **0.1 s**. Pausing resets the timestamp. Initial trauma `T₀ = min(1, intensity)`. At time `t`, `T = max(0, T₀ − t/max(0.05,duration))` for the positive intensities used here. Thus a noise layer with intensity 0.8 reaches zero after **0.8 × its duration parameter**. A spring can outlast that parameter. `MixinGameRenderer.java:44–56`; `ShakeInstance.java:36–59,67–77,150–155`

For distance `d` from the camera to the supplied moving origin and radius `R`, `D = (1−d/R)^falloff` inside the radius and zero at or outside it. A missing position supplier or camera gives `D = 1`, subject to the predicate. A failed predicate or `D ≤ 0.00001` gives zero. Let `A = min(1,t/fadeIn)` for positive fade-in and 1 otherwise. On each axis the offset is:

`D × [springWeight × springPosition + noiseWeight × axisAngle × N × T^traumaExponent × A]`

The spring contributes only on an enabled axis. Its position is not multiplied by the axis angle, current trauma or fade-in. `ShakeInstance.java:80–146`

`N(q,b) = 0.55 sin(q+b) + 0.30 sin(1.73q+b) + 0.15 sin(2.61q+b)`. With `q = t × frequency`, pitch uses `(q,0)`, yaw `(0.916q,13.37)`, roll `(0.791q,27.89)`. The frequency parameter goes straight into sine arguments. It is not cycles per second. `ShakeInstance.java:104–115,158–160`

The spring starts at zero displacement. With `J = T₀ × impulsePower`, the initial velocity impulses are `front × J`, `0.6 × side × J`, `−1.2 × side × J` for pitch, yaw and roll. Each update uses `v += (−stiffness × x − damping × v) × dt`, then `x += v × dt`. A spring rests when both absolute displacement and velocity are below `0.00001`. Offsets from all instances sum before final clamps of **±8° pitch, ±8° yaw and ±12° roll**. The renderer applies roll/yaw/pitch to the camera quaternion. `ShakeInstance.java:54–59,150–155`; `ScreenShake.java:77–101,111–138`; `MixinGameRenderer.java:68–79`

| Property | Default | Evidence |
|---|---|---|
| Source and predicate | No position supplier, radius 0, predicate true | `ShakeInstance.java:182–189` |
| Pitch, yaw, roll noise angles | 2.5°, 2.5°, 4° | `ShakeInstance.java:190–193` |
| Frequency, spring stiffness/damping, impulse power | 24, 160/18, 8 | `ShakeInstance.java:193–196` |
| Front and side impulse | 0, 0 | `ShakeInstance.java:188–189` |
| Noise and spring weights | 1, 0.5 | `ShakeInstance.java:197–198` |
| Fade-in, trauma exponent, falloff exponent | 0 s, 2, 2. Exponent setters enforce minimum 0.5. | `ShakeInstance.java:199–201,328–335,353–360` |
| Duration and intensity | Supplied by caller. Screen shake defaults enabled. | `ShakeInstance.java:203–209`; `AstemirLibClient.java:111–123`; `ScreenShake.java:89–101` |
| `groundOnly()` | Camera must exist and its entity’s root vehicle must be on ground. | `ShakeInstance.java:289–297` |

### Archie presets

All five helpers use a position supplier on the source entity. Angles below are pitch/yaw/roll. `ShakeUtil.java:15–29,44–58,64–94,100–114,121–143`

| Preset | Exact parameters |
|---|---|
| Step | `m=max(0.1,mass)`, `R=min(18,5+2√m)`, input `I=clamp(0.4+log10(1+0.2m),0.4,3)`, duration 0.3 s. Ground-only, pure spring, pitch only, linear falloff, impulse `(−1,0)` ×40, stiffness/damping 110/12. `ShakeUtil.java:10–29` |
| Tail slam | Input clipped to 1. Ground-only. Duration `[0.7,1.2)` s. Noise/spring weights 0.3/1, angles 2.5/1.5/3, frequency `[10,16)`, exponent 1.5, linear falloff. Front `−[0.7,1.3)`, side random sign × `[0.2,1.1)`, impulse power `[95,135)`, stiffness `[220,320)`, damping `[5.5,8.5)`. `ShakeUtil.java:33–58` |
| Roar | Let `i=min(1,input)`, duration `d`. Four layers, falloff 0.7 throughout. Spring at `i`, `min(0.7,d)` s, 140/9, impulse `(1,0.3)` ×14. Noise at `0.8i`, duration `d`, fade 0.25, frequency 68, angles 0.9/0.7/1.5, exponent 0.7. Second noise same except frequency 81 and angles 0.7/0.9/1.2. Last noise at `i`, duration `d`, fade 0.15, frequency 12, angles 0.8/0.5/2.2, exponent 1. `ShakeUtil.java:62–95` |
| Ultrasonic screech | Input clipped to 1. Fade 0.03 s, frequency 85, angles 0.8/1.6/1.8, noise/spring 1/1, exponent 0.6, impulse `(0.8,0)` ×80, spring 180/14, linear falloff. `ShakeUtil.java:98–115` |
| Explosion | `t=min(1,input)`, gain `g=clamp(input,1,2.5)`. Three layers at `t`. Spring 1.2 s, 260/7, impulse `(−1,0.6)` ×`130g`, falloff 1.2. Noise 1.6 s, frequency 85, angles `(5,4,8)g`, exponent 1.8, falloff 1.2. Noise 2.8 s, fade 0.05, frequency 38, angles `(3,2,7)g`, exponent 1.2, falloff 0.8. `ShakeUtil.java:118–144` |

### Every Archie call site

Times in the event column are **clip seconds**. Duration is the preset parameter in real seconds. `G` means the camera-root ground check also applies. Intensities shown with an arrow are raw input → effective initial trauma. Radius is in blocks. `AnimationEventTrack.java:76–111`; `ShakeInstance.java:36–39,289–297`

| Source event | Preset and intensity | Radius | Duration | Source condition and evidence |
|---|---|---:|---|---|
| Lushsaur walk at 0, 0.5, 1, 1.5. Run and charge-run at 0, 0.2, 0.3 | Step mass 5, **0.701** | 9.472 | 0.3 | Adult grounded source, G. `LushsaurEffects.java:71–80,95–102`; `LushsaurClient.java:169–178` |
| Lushsaur tail swing at 1 | Step mass 10, **0.877** | 11.325 | 0.3 | Adult grounded source, G. `LushsaurEffects.java:56–63` |
| Lushsaur tail stomp at 0.88, baby | Slam **1** | 8 | 0.7–<1.2 | Grounded source, block beneath non-air, G. `LushsaurEffects.java:37–43` |
| Same stomp, adult | Slam **2→1** | 15 | 0.7–<1.2 | Same gates. Also emits ground debris. `LushsaurEffects.java:39–46` |
| Lushsaur death at 1 | Slam **1.2→1** | 8 | 0.7–<1.2 | Adult grounded source, non-air beneath, G. `LushsaurEffects.java:49–54` |
| Therimoss walk at 0, 0.6. Run at 0, 0.5 | Step mass 8, **0.815** | 10.657 | 0.3 | Adult grounded source, G. `TherimossEffects.java:27–28,57–67` |
| Therimoss death at 1.85 | Slam **1** | 8 | 0.7–<1.2 | Adult grounded source, non-air beneath, G. `TherimossEffects.java:29–34` |
| Therimoss beak/bite attack at 1.7917 | Explosion **0.85**, gain 1 | 10 | 1.2 / 1.6 / 2.8 | No shake ground predicate. The separate land track only spawns particles. `TherimossEffects.java:43–55` |
| Obsidiceratops walk at 0.125, 0.5417, 1.125, 2.125 | Step mass 6, **0.742** | 9.899 | 0.3 | Adult grounded source, block beneath must differ from `Blocks.field_10164`, G. `ObsidiceratopsEffects.java:50–56,100–110` |
| Obsidiceratops run at 0.0417, 0.1667, 0.2917, 0.5833. Charge at 0, 0.2, 0.3 | Step mass 6, **0.742** | 9.899 | 0.3 | Same step helper and gates. `ObsidiceratopsEffects.java:64–90,100–110` |
| Obsidiceratops tail attack at 0.5 and 1 | Step mass 6, **0.742** | 9.899 | 0.3 | Same step helper and gates. Ground strikes at 0.625 and 1.1667 are separate particle markers. `ObsidiceratopsEffects.java:28–33,96–110` |
| Obsidiceratops death at 1 | Slam **1** | 6 | 0.7–<1.2 | Adult grounded source, non-air beneath, G. `ObsidiceratopsEffects.java:57–62` |
| Chorusoatl scream at 0.9 | Ultrasonic **2→1** | 20 | 4.5 | Adult event track. No ground check. Its landing event is a particle. `ChorusoatlEffects.java:33–44` |
| Sculksaur walk at 0, 1. Run at 0, 0.44 | Step mass 20, **1.099→1** | 13.944 | 0.3 | Grounded source, G. The track’s apparent `shake` arguments 0.2 and 0.4 are unused by the helper. `SculksaurEffects.java:45–50,122–130` |
| Sculksaur explosion buildup, alternating feet at 1.12, 1.56, 1.96, 2.32, 2.64 | Step mass 10, **0.877** | 11.325 | 0.3 | Five direct calls. G, with no source-ground test at the call sites. `SculksaurEffects.java:53–58` |
| Sculksaur spawn at 0.1 | Roar **0.85** | 15 | 0.7 / 15 / 15 / 15 | No ground check. The two higher-frequency noise layers start at 0.68 trauma. `SculksaurEffects.java:71–73`; `ShakeUtil.java:62–94` |
| Sculksaur roar, jaw event at 0.72 | Roar **10→1** | 20 | 0.7 / 5 / 5 / 5 | No ground check. The earlier 0.64 marker emits particles only. `SculksaurEffects.java:95–100,189–201` |
| Sculksaur explosion finale at 4.68 | Explosion **1**, gain 1 | 20 | 1.2 / 1.6 / 2.8 | Runs with post-processing on or off. `SculksaurEffects.java:64–69,151–168` |
| Sculksaur death at 2 | Slam **1.4→1** | 12 | 0.7–<1.2 | Grounded source, non-air beneath, G. `SculksaurEffects.java:80–87` |

No direct shake call was found for Archie, Coralosaur or Sculkraptor. Sculkraptor’s step helper plays sound when run weight exceeds 0.5. Lushsaur’s ordinary roar emits two particles without calling the roar shake preset. `ArchieClient.java:82–93`; `CoralosaurEffects.java:39–66`; `SculkraptorEffects.java:21–22,36–44`; `LushsaurEffects.java:66–68`

## 8. Could not determine

| Question | Limit of the supplied evidence |
|---|---|
| Exact cycle time and stride for a particular animal in play | Requires its per-tick displacement, yaw changes, action state and tick rate. §6 gives the source formula and numerical results at explicit speeds. The attribute alone cannot supply that trace. `EntityLocomotion.java:52–118`; `SmoothMoveControl.java:195–202` |
| Exact camera angle seen by a player | Requires camera distance, frame deltas, active overlapping shakes, root-vehicle state and random slam parameters. The 1° estimate is not a cap. As a numerical example, integrating the source’s mass-5 step alone at its origin at 60 FPS gives a first peak of about **−1.13°**. `ScreenShake.java:89–101,122–137`; `ShakeInstance.java:54–59,80–115`; `ShakeUtil.java:10–29` |
| Milliseconds or FPS lost to coloured light | No hardware timing or benchmark is supplied. The pass count, resolution, sample limits and light limits are determinable. `ColoredLightPass.java:47–104`; `volumetric.glsl:79–85`; `WorldEffectEngine.java:36–65` |
| Exact packet count from synced countdowns | Source shows dirty-field writes. The local trees contain neither the vanilla tracker’s transmission implementation nor a capture. `LushsaurEntity.java:363–379,678–683,704–719` |
| Independent verification of the seven video rows, Nublar percentages, vanilla 26.2 references and shader-pack compatibility | The supplied files contain the notes and both mods. They do not contain the source video, Nublar model set, cited vanilla 26.2 source tree or compatibility test results. `report.md:22–25,33–40,61–69,98–104`; `07b_video_motion_study.md:69–75,84–92` |