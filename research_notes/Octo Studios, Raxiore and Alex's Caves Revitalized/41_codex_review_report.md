# Codex review — Octo Studios, Raxiore, ACR and SAURAMAX

**Verdict: retain the research, correct the report before using it to plan implementation.** The research contains worthwhile optimizations and several genuine defects in Nublar. Some proposed repairs introduce new faults, several performance gains are overstated, and some gameplay decisions attributed to the lead were never made.

I reviewed the current checkout at `66008ec1`, with three additional read-only reviewers.

**Evidence key**

- **Checked** — verified against source, data, tests or an explicit decision.
- **Suspected** — credible consequence or optimization requiring runtime verification.
- `R` means the report under review. `E` means `docs/plan/engineering-backlog.md`. `F` means `docs/plan/feature-specs.md`. `Lead` means `lead-words.md`. Numbers 01–38 refer to the corresponding research files. Java filenames refer to Nublar unless another project is named.

## 1. Highest-priority findings

These should be resolved before incorporating the designs.

- **Checked — Critical — R27, `Dinosaur.java:4045–4054`.** A player damaging a tame dinosaur whose owner is unavailable dereferences null. `AbstractArrow.java:422–423,461` carries the player into damage, and 26.2 `Level.java:487–495` propagates the entity-tick exception. The server can crash. Replace `getOwner().is(player)` with `isOwnedBy(player)`, confirmed null-safe in `TamableAnimal.java:181–182`.
- **Checked — High — R102,209, C2.** The proposed cage integration prevents a dinosaur darted inside a closed cage from falling asleep. `33:1024,1035–1046,1074–1075,1336–1341` freezes the state before the transition that sets sleep. It also lets an animal remain asleep after early release. This breaks both transport routes in `E:10677–10679,10691–10693`. Advance sedation until asleep, freeze it inside the cage and explicitly wake on release or destruction.
- **Checked — High — R83, G1.** The charge calculates damage against a shifted body box instead of the swept horn box. `37:671–685` contradicts `E:8046,13305` (D992). A player can take damage without touching the horns. Use the baked horn geometry and test its swept movement.
- **Checked — High — R83, G1.** The proposed charge discards its struck-target list on reload and stores runtime entity IDs. `37:41–45,679` explicitly rejects the persistence requirement in `E:8046`. Reloading changes the fight. Persist the charge state and stable identities of already-hit targets.
- **Checked — High — R83, G1.** The proposed bluff reuses the damaging charge and the transition into RUN can call the hit check before meaningful forward movement. `37:74,280–286,640–643` conflicts with `E:8046`. Separate bluff damage eligibility and require actual forward travel.
- **Checked — High — R82,200–202, H1.** `38:54` retains a warning before a stalked attack despite the explicit no-roar answer in `Lead:57` and `38:2159`. The player loses the intended surprise. Remove the post-stalk warning for the approved raptor case.
- **Checked — High — R82,215, H1.** `38:498–511,550–552,586–599` lacks the promised species gate and counts unrelated hunters as pack mates. Cover, withdrawal followed by return, and the chosen attack decision remain incomplete. Restrict the behaviour to eligible species, check actual group membership and implement the choices in `Lead:57–59`.
- **Checked — High — R23, A1.** The feeder repair only clears `HUNTING` when no attack target exists (`31:334–337`). A raptor already chasing a cow can continue after the feeder is filled. Recheck feeder priority during a running hunt, preserving the +50% aggression exception and closed-feeder rules in `E:7686,13278`.
- **Checked — High — R22, A1.** Waiting for a failed walk does not prevent eating through a fence. `Eat.java:64–65` accepts body distance alone, and `31:313–323` skips failure detection when already in reach. Validate contact across obstructions at the bite, preserving the permitted leaf exception in D1115.
- **Checked — High — R26.** Both genetic failure and prolonged incubation stalls discard the egg without recording it. `IncubatorBlockEntity.java:643–658,760–765`, `DriveData.java:598–604`, `E:12463` (D304). Players lose clone progress. Record the original genome once before replacement and handle overflow as in `PlacedEggEntity.java:500–506`.
- **Checked — High — R86,206, CO2/H2.** `36:541` excludes the new strength comparison from the running hunt, while `38:653` includes it. `Dinosaur.java:2480–2484`, `CarnivoreDinosaur.java:83–85` and D1086 at `E:13408` require the same comparison throughout. Use one strength calculation for selection and continuation.
- **Checked — High — R116,211, MV3.** The proposed water effect scans dry ground every active tick when it finds no water. `35:698–701,744–775` permits 34,680 candidate reads per second per client, twenty times the advertised maximum. Cache empty results for the same duration as successful scans.
- **Checked — High — R32,212, E1.** The proposed gaze priority relies on the ordinary interaction hit result (`34:306,347–350`, `HoverBoxOverlay.java:76,143–151`). Vanilla's default block interaction range is 4.5 blocks (`Attributes.java:28–29`). The lead's example is at ten blocks. Give status panels a separate, occlusion-aware aiming test across their display range.
- **Checked — High — R37.** The Debug Stick changes shared herd spacing and debug rendering before permission checks. `DebugStick.java:113–136,182–185`, `DinoGroup.java:731–740`. Anyone possessing it can affect other players' herds. Apply the existing permission check to both mutations.

## 2. Every reported fault judged

The verdict covers the actual fault and the adequacy of the proposed repair separately.

| Report | Verdict | Evidence, player impact and smallest correction |
|---|---|---|
| 21 — Silent bites | **Checked · True** | `BiteAttack.java:27–32`, `Dinosaur.java:3919`, `TyrannosaurusRexEntity.java:207`, vanilla `Mob.java:1385–1394`, `LivingEntity.java:2739–2740`. The dedicated bite sound is never played. Override `playAttackSound()` with a nullable species sound. Trigger the snarl separately at attack start. `F:2802` already names both sounds. |
| 22 — Unreachable steak | **Checked · Partly true** | `SetWalkTargetToFoodItem.java:58–68`, `Dinosaur.java:2528–2531`, `SoloHuntingBehaviour.java:67,105–113`. Food can monopolize choices, although items within three blocks can be eaten through obstacles. A1 needs contact validation, skipped-item filtering and failure handling for every food choice. |
| 23 — Newly filled feeder ignored | **Checked · True** | `SetHunting.java:20–23,69–70`, `WalkToNearestFeeder.java:36–39`, `Dinosaur.java:3125–3129`. Hunger keeps the flag alive. A1 only partly repairs this. Reevaluate active hunts too. |
| 24 — Drinking ends early | **Checked · True** | `Dinosaur.java:2994–3002`, `brachiosaurus.animation.json:3146–3148`. The 100-tick action interrupts a 20.72-second drink. `Drinking2` actually lasts about 436 ticks (`:64172–64174`), exceeding the report's maximum. Use synchronized clip markers and preserve the lift phase. |
| 25 — Mouth misses water | **Checked · True** | `Drink.java:56–71`, `SetWalkTargetToWaterSource.java:94–107`, `31:355–364`. The feet determine reach. A2 is useful, but must include growth, facing, terrain height and the separate wading/swimming rule. |
| 26 — Missing failed eggs | **Checked · True** | Both failure routes reach `killEgg`. Record before replacement with the overflow safeguard described above. |
| 27 — Offline owner | **Checked · True** | The arrow exception escapes the entity tick. Ordinary attack-packet exceptions are suppressed in vanilla `ServerPacketListener.java:13–15`. The proposed `isOwnedBy` fix is correct. |
| 28 — Wrong contest roar | **Checked · Partly true** | `ChallengeGroupLeader.java:81–92`, `ThreatDisplay.java:41–49`, `Dinosaur.java:2962`. Wrong sound and a 34-tick pose are confirmed. The sound itself is not explicitly stopped at 34 ticks. Use species sounds and clip duration. This defect is already named at `E:7087–7094`. |
| 29 — Starvation slowdown | **Checked · Partly true** | `Dinosaur.java:264–265,2917–2926`, `NublarConfig.java:1412–1417`. Unnecessary scans are real. The claimed 9,700 reads and measured slowdown are unproven. The proposed gate also breaks a current test and conflicts with future F29. |
| 30 — Turning and skating | **Checked · Partly true** | `DinoAnimator.java:486–497`, `TurnGate.java:349–378`. Fixed turn-pace floor, but open bends already allow walking. MV2 can improve pacing. MV8 changes a decided tight-turn rule. Neither guarantees planted feet without F2.9. |
| 31 — Tail bends into turn | **Checked · Partly true** | `DinoAnimator.java:808–821`, `tyrannosaurus_rex.animation.json:11480–11504`. T. rex has five affected tail rotations including `tailLower`, Velociraptor has four. Only those two species have these turn poses. Remove duplicate turn influence when tail lag is available. |
| 32a — Overlapping panels | **Checked · True** | `MachineRenderer.java:916–947,1014–1016`. Panels submit independently. E1 needs full-distance gaze priority, current-frame resolution and overflow handling beyond 64 panels. |
| 32b — Nine empty egg rows | **Checked · True** | `StatusDisplay.java:277–302,402–408`, `MachineRenderer.java:1153`, `E:3281`. Filter both measurement and drawing by egg occupancy, including eggs at zero progress. |
| 32c — Unreachable tabs | **Checked · True** | `TabBarWidget.java:102–106,119–149,177–189`. E2's scrolling approach is appropriate. Include keyboard reveal and instant repositioning under reduced motion. |
| 33 — Touchpad overscroll | **Checked · Partly true** | `GeneControl.java:762–767`, `EffectPanel.java:533–538`. Both consume individual scroll events too aggressively. GeneControl even reacts to zero vertical movement. Use per-widget `ScrollWheelHandler.java:12–31` and respect accumulated step counts. |
| 34 — Vehicle subtitles | **Checked · True** | `VehicleHud.java:34–52,123`, vanilla `SubtitleOverlay.java:80–112`. E6 reserves only five rows and admits narrow-window failure at `34:1228–1238`. Add a narrow-window fallback and handle longer subtitle lists. |
| 35 — Reduced-motion bolt | **Checked · True** | `GeneratorScreen.java:404–411`, `AdvancedGeneratorScreen.java:126`, `GeneratorMenu.java:255`. Holding frame four is appropriate while preserving power and fault states. |
| 36 — Fence chat | **Checked · True, proposed fix wrong** | `BreakFenceBehaviour.java:73–77` broadcasts the animal's raw position. `E:9107` explicitly removes this broadcast. Delete it through the planned fence work. |
| 37a — Pouch dips | **Checked · Partly true** | `FossilPouchItem.java:118`, `ModModelProvider.java:220`, vanilla `ItemInHandRenderer.java:608–635`. Held-stack replacement can retrigger animation. Disabling swap animation also removes the normal equip raise. Treat that as a deliberate trade-off. |
| 37b — Resting shadow | **Checked · True** | `DinosaurRenderer.java:190–194`. Rest does not change the radius. A 1.25 multiplier is an untested visual suggestion. |
| 37c — Meat pile stays full | **Checked · True** | `Eat.java:78–82`, vanilla `ItemEntity.java:371–376`. In-place shrinking bypasses the normal synced setter. Shrink a copy, set it back and discard when empty. |
| 37d — Debug Stick | **Checked · Partly true** | A shared switch is changed without authorization. Closed formations and some urgent formations override it (`DinoGroup.java:733–740`). Gate both debug mutations. |
| 39 — Flinch on damage | **Checked · True** | `Dinosaur.java:4053`. Flinch is unconditional. Follow audit 100 at `E:5512`. |
| 39 — No retaliation | **Checked · True for ordinary damage** | `Dinosaur.java:2908–2941,3059–3068`, `E:8317`. No general hurt-response behaviour is wired. Retain F2.21. |
| 39 — Shared bite delay | **Checked · True** | `Dinosaur.java:3065`. All bites use 20 ticks. Replace with F2.5 attack markers. |
| 39 — Client-specific clips | **Checked · True** | `DinoAnimator.java:786–804`, `ModelClips.java:235–243`. Synchronize the chosen variant from the server. |
| 39 — Raw subtitles | **Checked · True** | `sounds.json:74–92`, `E:7119`. Translate approved vocal events. Remove subtitles from events outside D352. |
| 39 — Synchronized sway | **Checked · True** | `IdleSway.java:14–26`, `DinosaurRenderer.java:428–453`. Apply the individual phase and slight rate variation already chosen in D360. |
| 42 — Charge too slow | **Checked · Partly true** | `triceratops.json:83` gives normal run 4.0. `E:8045` does not explicitly specify charge speed. The problem exists if normal run is reused. Apply the approved 6.4 separately. |
| 43 — Leap falls short | **Checked · Partly true** | Vanilla `LongJumpUtil.java:13–28,60` omits drag. `LongJumpToRandomPos.java:142` deliberately disables friction. The 4.2-block example assumes normal drag. G2 is an alternative requiring trajectory and animation validation. |
| 44 — Tail whip both sides | **Checked · True** | `E:5498,5529`, `31:929,941`, `brachiosaurus.animation.json:54894–55002`, `Lead:63`. Keep the right/rear sweep and safe left flank. Require the actual additional artist clip before extending the hit area. |

**Two additional faults deserve inclusion in the compact report.**

- **Checked — `EatFromMeatFeeder.java:113–129`.** A single delayed action can consume multiple portions until full. Other animals lose their share without corresponding visible bites. Limit each contact marker to one serving.
- **Checked — `Dinosaur.java:3779–3785`.** Feeding a damaged tame dinosaur a diet item without a vanilla food component can consume the item and throw. Validate food properties before consumption or use the dinosaur diet's own nutrition value.

## 3. Performance table — all ten rows

**There are worthwhile optimizations here.** The report mixes current costs, planned costs, simulations and demonstrated measurements.

| R | Verdict | Number, real gain and missed opportunity |
|---|---|---|
| 129 — Starving animals | **Checked · Partly true** | Radius 10 gives a nominal 21³ = **9,261** positions per default 20-tick scan, matching `E:9043`. Exact library iteration was not independently recovered. `BreakFenceBehaviour.java:43–48` currently consumes only fences within squared distance 2. Consider a tiny local check for today's behaviour, retaining F29's separate 10-block search. |
| 130 — Unreachable steak | **Checked · Partly true** | Four searches per level per tick is the configurable default (`SpeciesCoreConfig.java:813–818`, `PathSearch.java:536`). A1 permits repeated attempts for 100 or 400 ticks before a 600-tick skip (`31:139–174`). It does not guarantee one search. Reuse the full F2.13 failure/backoff rules at `E:6654–6666`. |
| 131 — Fossil generation | **Checked · Partly true** | `AirSeek.java:37–51,59–83` gives 12,312 T. rex, 17,172 Dilophosaurus and 7,452 Triceratops positions. `35:1174–1181` supports approximately **3.2–33.1×** for synthetic array searches. Whole-chunk gain remains unknown. The palette integration is still an example at `35:1185–1197`. |
| 132 — Chases | **Checked · Partly true** | `37:1903–1927` produces 40 and at most 14 under fixed distances and continuous successful movement. Both use the proposed algorithm. Current `ChaseWalk.java:118–158,173–181` includes integer positions, detours, refusals and end-of-path replanning. Measure actual admitted searches and catch times. |
| 133 — Roars | **Checked · False as stated** | `E:8053,8169` uses the 3.92-second warning `roar_2`, about 16 five-tick scans. The 12.06-second roar gives roughly 48–49. `37:2157–2160` proposes **two** searches for that longer roar. Preserve late-arriving mobs and avoid repeatedly rebuilding their flee paths. |
| 134 — Charges | **Checked · Partly true** | A full 140–180-tick run refreshing every 4–8 ticks gives approximately 17–45 refreshes (`E:8045`). Short runs cost less. Avoiding navigation during a direct charge is useful, but `37:652–685` still performs collision and entity searches. Measure those too. |
| 135 — Shade and nests | **Checked · Partly true** | The nest search is planned, shade remains an idea. `E:8496` permits eight nearby sites. ACR `SundileBaskGoal.java:79–106` genuinely resumes with twelve checks and two paths. G6 limits paths to one, but `37:1681–1689` advances its cursor before receiving a result. A budget refusal must retain the candidate. |
| 136 — Feet on slopes | **Checked · Unmeasured** | F2.9 is future work. `35:1732–1738,1761–1763` still requires 400 sample lookups for twenty quadrupeds. Its arrays alone require at least 80 KiB with compressed references, excluding cached shapes. Validate height bands and invalidate changed ground. |
| 137 — Panels and logos | **Checked · Partly true** | Existing panels already have distance and visibility checks. E1 adds sorting and overlap comparisons. `34:1053–1059` permits **36** visible logos with partial scrolling, not 30. The sign grid is planned. Visible-row rendering is worthwhile but does not eliminate search and layout costs. |
| 138 — Jar size | **Checked · Partly true** | `gradle.properties:7–10` confirms 14.0 and 14.6 decimal MB. I did not find a binding 10 MB target in the accessible plan. Lowering a build limit saves no bytes. D336 at `E:12528` supports removing static keys. Compare compressed production jars before changing limits. |

### Larger gains the report missed

Ranked by the work they might eliminate. These are profiling priorities, not measured speedups.

- **Suspected — Highest server priority — `BodyHits.java:143–160`, `Dinosaur.java:3133–3135`.** Every dinosaur visits every player in its dimension every tick. With 100 dinosaurs and 20 players, that is **40,000 player visits per second**, plus 400 cloud queries per second. Resolve spectator cameras and fishing hooks from the player side, and restrict spin checks to active players.
- **Suspected — High — `NearestFeederSensor.java:52–62`, `NearestBlock.java:66–76,109–124`.** Every feeder-bearing section can still require thousands of block checks. ACR `DinosaurDance.java:45–71` walks loaded chunks' block-entity maps and staggers searches. Compare that mechanism for sparse feeders while preserving nearest selection, diet, home bounds and deterministic ties.
- **Suspected — High — `Dinosaur.java:2908–2934`, `NearestWaterSourceSensor.java:52–68`.** Water and feeder searches run independently of current need. Follow `E:6602–6604` and cache known sources. Preserve the hungry animal's first scan and pack leaders' knowledge of missing resources under D1114.
- **Checked — High — `35:698–701,744–775`.** Fix MV3's empty-result cache before implementation. It otherwise introduces a substantially larger dry-land scan than the optimization table acknowledges.
- **Suspected — High — `ChaseWalk.java:118–158`, `37:1809–1825`.** G7 skips its delay when the path is null or finished. Failed navigation can remain expensive. ACR `ShaftosaurusHuntGoal.java:81–90,139–152` and `WhirlterrorEntity.java:415–421` retain failure delays. Apply a separate same-goal retry delay that distinguishes denial from failure.
- **Suspected — Medium — `CarnivoreFeederRenderer.java:18–22,34–40,54–61`.** Fabric permits offscreen rendering here. The ledger only recommends caching texture identifiers. Test the conservative frustum check already used by `MachineRenderer.java:867–875`.
- **Suspected — Medium — `StructureGuard.java:82–115`, `FossilFeature.java:246–263`, `AmberOreFeature.java:72,121`.** Profile repeated structure checks and column surface lookups in addition to AirSeek. Reuse immutable information within the generation pass.
- **Checked — Medium — `SensorSpread.java:18–36`, `NearestBlockGameTests.java:218–245`.** Sensor staggering begins after the initial scan. Animals loading together still produce a synchronized first-tick burst. Preserve urgent feeder discovery and phase deferrable work.

The earlier optimization survey already gives useful direction at `reports/Optimization and tech mod survey for Beta.md:25–38,150–160`. Its event-driven fence and machine work belongs beside these animal-side opportunities.

## 4. Ledger audit

I independently counted **3,077 unique ledger IDs**. The reported totals match.

| Verdict | Count |
|---|---:|
| TAKE | 120 |
| IMPROVE | 268 |
| SAME | 1,086 |
| NUBLAR BETTER | 126 |
| POOR FIT | 1,163 |
| FAULT | 314 |

The ten original Alex's Caves water rows are additional material outside that count.

Below are the source-checked samples from each ledger, including every requested verdict category.

### Ledger 21 — Re:Animal AI

- **Checked — TAKE RA33, RA35.** `SeekShallowWater.java:67–107` validates every path-node footprint and rejects unloaded terrain. `ShoreStroll.java:31–64` remembers water and avoids repeated searches from the same origin. A3 should retain both protections. RA35 understates the value of cached failed searches for Nublar's ordinary water search.
- **Checked — IMPROVE RA116, RB84.** `EatBlockOnSurface.java:60–87,125–170` separates successful and failed cooldowns and respects mob griefing. `ToucanEntity.java:110–126,153–198` rechecks life, diet, reach and sight before taking exactly one item. Apply those checks to Nublar's delayed meals.
- **Checked — POOR FIT RA11.** `CrocodileAI.java:145–153` prefers a player. Rejecting this is correct under D520 (`E:12788`).
- **Checked — FAULT RA80.** `SealAI.java:817–825` removes the entire stack but requires sight. Nublar has the feeder quantity problem and lacks the corresponding obstruction check.

### Ledger 22 — Client, effects and animation

- **Checked — TAKE RC43, OL42, OL43, OL44.** `ToucanFoodLayer.java:34–41` centers the carried item as well as scaling it. B5 only scales. OctoLib `TrailProvider.java:94–99,150–165` sizes history by sampling rate and interpolates missed samples. B6's twelve entries at three samples per tick retain about four ticks, despite promising six (`32:1716–1721,1742–1751,1785–1805`). Preserve fixed-time history.
- **Checked — IMPROVE RC52.** `HedgehogRenderer.java:31–36` changes the shadow in the opposite direction when curled. The proposed 1.25 multiplier is a Nublar experiment.
- **Checked — POOR FIT RC53, OL1, OL145.** `PigeonDroppingRenderer.java:35–45` conflicts with the chosen spit shape. OctoLib `TweenSystem.java:21–42` uses a continuously running daemon. Reject both. Backpack integration remains outside scope.
- **Checked — SAME OL59, OL144.** Perception `Shake.java:133–146` interpolates but allocates vectors. Immersive UI's `StorageScreenBaseMixin.java:33,63` uses optional injection. Retain explicit absent-mod compatibility tests.

### Ledger 23 — Relics systems and entities

- **Checked — TAKE LC118, IMPROVE LC117, POOR FIT LC120.** Relics `SphereOfSelfSacrifice.java:138–149,328–335,386–403` has bounded accumulation and a useful response curve. C2 retains the curve concept but leaves accumulated points unbounded (`33:1007–1018`). Bound the state and keep the rejected player-resistance mechanic out.
- **Checked — FAULT LC277.** `GhostlyMantleItem.java:528–535` searches player equipment. Ledger `23:524` incorrectly says Nublar's BodyHits works only on the animal. The per-player loop at `BodyHits.java:143–160` is a major missed optimization.
- **Checked — LA162.** The useful missing-sample indicator must exclude unidentified amber. Its own ledger recognizes this at `23:174`, but R148 omits it.

### Ledger 24 — Relics client

- **Checked — TAKE LB-49, LB-63, LB-69.** `AstralTooltip.java:116–138` sorts using radius and exempts the targeted object from overlap handling. It does not itself guarantee unobstructed nearest-first labels. E1 must reserve the actual focused panel before placing others. The wheel controls are useful.
- **Checked — IMPROVE LB-48.** `AstralTooltip.java:78–92` supports locale-aware cached number formatting. Keep it and refresh after a language change.
- **Checked — POOR FIT LB-67, LB-68.** `ActiveAbilitiesClientHandler.java:984–1014` rotates the wheel. Fixed order positions and one six-slot page suit the existing order design better.

### Ledger 25 — Movement and world generation

- **Checked — TAKE CB77, IMPROVE CB28, CB31.** ACR `HorsetailFeature.java:54–66` and `PrimordialWaterwaysTerrain.java:65–91` use bounded vertical work and cached terrain information. MV5 captures section rejection. It misses opportunities for surface bounds and per-column reuse. Preserve Nublar's smoothed biome selection.
- **Checked — IMPROVE XA19.** RoR `TyranNeckRotProcedure.java:129–134` divides each remaining error by five and ten. These are smoothing coefficients, not literal five- and ten-tick delays. Correct R152.
- **Checked — POOR FIT XA37.** RoR `TankModeKeyPressedProcedure.java:15–28` supports an additional steering mode. Rejecting it fits `E:11579`.

### Ledger 26 — Combat and SAURAMAX

- **Checked — TAKE XB8, IMPROVE XB7.** RoR `TyranTickProcedure.java:304,420–422` supports tap/hold. `RideableDinoAttackConditionProcedure.java:65–81` contains a friendly-fire exception and compares resolved owners. Preserve owner UUIDs and the actual team damage rules. CO7 remains proposed gameplay.
- **Checked — IMPROVE XB139.** `SpinoJustRunProcedure.java:16` supplies a 15–30-tick timer. It does not establish the suggested 8–12-block overshoot.
- **Checked — POOR FIT XB19.** `SpinoSpawnProcedure.java:19,32–45` concerns natural spawning. Its rejection is correct.
- **Checked — IMPROVE SM2, SM22, SM87, SM88.** SAURAMAX `tick.mcfunction:1` grants a recipe to new players, `fall/spino.mcfunction:1–4` inflicts 200 damage, and `ui/action_bar.mcfunction:31,37` selects diet-specific fonts. Preserve the feedback ideas, existing recipe milestone and existing adult wound rules.
- **Checked — SM108.** `26:345` says the whole Nublar jar stays under 10 MB. The current build limits explicitly permit more. Correct the claim.

### Ledger 27 — ACR creatures

- **Checked — TAKE CA28, CA187.** `RevitalizedDinosaurEntity.java:111–117` stops navigation for music. Approaching and answering are additions. `SundileBaskGoal.java:79–106` genuinely offers a valuable bounded, resumable search.
- **Checked — IMPROVE CA29, CA32, CA54.** `DinosaurDance.java:45–71` provides the overlooked sparse block-entity search. `DinosaurRoar.java:19–46` and `QuakeosaurusEntity.java:145–169,987–1018` do not demonstrate the proposed one-search equivalent.
- **Checked — IMPROVE CA165, CA172, CA258.** The source navigation delays support the failed-path improvement described in section 3.
- **Checked — IMPROVE CA256.** `WhirlterrorEntity.java:150–160` protects breeding **players**. The report turns this into protection for biological parents. That is a different gameplay rule.
- **Checked — IMPROVE CA148, CA339.** `PitolophusEntity.java:552–557` bellows. `HideophisEntity.java:421–428` retargets mobs. Neither establishes Nublar's proposed herd-alarm semantics.
- **Checked — POOR FIT CA3.** `TrekjaraEntity.java:48–50` provides flight reference material. Deferral is correct under D392.

### Ledger 28 — RoR herbivores and remaining systems

- **Checked — TAKE XC21.** `MoveDamageTickProcedure.java:17–45` applies movement-related harm during horizontal movement, including walking. The ledger's running-only characterization is inaccurate.
- **Checked — IMPROVE XC30.** `ShieldCoolProcedure.java:34–62` imposes a genuine 140-tick cooldown while scanning inventory slots. Avoid that scan. Shield disabling itself still requires approval.
- **Checked — TAKE XC111, IMPROVE XC113.** `LadroDropProcedure.java:30–50`, `LadroFindItemProcedure.java:143–149`. Dropping and picking up food exist. Rank-based confiscation is an invented extension.
- **Checked — POOR FIT XC14.** `DinosaurHurtProcedure.java:191–201` adds a shield slowdown. Its rejection fits the existing combat plan.

## 5. Plan contradictions and unmarked scope

### Report section 3

- **Checked — R54–56, B1–B3.** New walking-tail waves, chest bending, tail roll and whole-body head tracking extend `E:6045–6068`. Keep the established joint budgets, one-block hit-part alignment and collision limits. Mark the added motion as proposals. The lean is already correctly labelled.
- **Checked — R57–58, MV1/MV2/MV8.** `35:40,287` uses remembered, uncommitted species turn times. D965 at `E:13273` specifies a 22-tick adult half turn. MV8 also changes tight-ground behaviour at `E:4563–4566`. Use confirmed timings and label the changed stopping rule.
- **Checked — R66, A2.** The multi-goal approach already belongs to F2.13 (`E:6664`). The measured reach data is useful. It must not bypass the shore-facing and contact rules at `E:6597,6603–6607`.
- **Checked — R68, A6.** Existing greeting and courtship exchanges are supported (`E:7498,8369–8370`). The additional Tyrannosaurus pair reunion and Brachiosaurus leader encounter in `31:1342,1351–1354` rely on unavailable recollection. Mark those scenes as ideas.
- **Checked — R71, A9.** Immediate drying conflicts with the 20–60-second wet-skin rule at `E:7242–7245`. Keep shake feedback separate from drying, or obtain a new decision.
- **Checked — R75, G6.** Resuming nest searches is reasonable. Shade is still the unapproved G4 idea. The added ambush search at `37:1587` must retain `E:7616`'s four-point limit and shared deadline.
- **Checked — R82, H1.** Pausing the hunt watchdog and pack-call clock at `38:55–56`, extending the behaviour to Dilophosaurus and freezing only the watched pack member change D389, D521 and D709. Limit the exception to the approved player/raptor interaction.
- **Checked — R83, G1/CO6.** The lead approved 6.4 blocks/s and up to twice the short-run damage. The 0.4-second lock and 6/16-block damage endpoints are tuning proposals (`36:1305–1313`). `37:227–229,289–303` also changes the wall stun, steering cutoff and overshoot. Restore `E:8045,8177`.
- **Checked — R84, G2.** Nine ticks describes the authored airborne interval. The implementation permits 9, 11, 13 and 15 (`37:716,799–806`). The second trajectory calculation at `37:730–733,990–1003` can change duration without updating the playing clip. Retain the duration or synchronize the revised timing and validate the landing bite.
- **Checked — R85, CO1.** Lethal bleeding is approved. A visible tracking trail, suppression of ordinary healing and the precise activity multipliers are additional choices. `36:44–55` must distinguish clotting from the adult-only, 2,400-tick functional wound at `E:7182–7185`.
- **Checked — R86, H2.** The proposed strength score assumes an eight-damage blow and adds individual strengths (`36:524–535,557–605`). It approximates fight outcome. Three versus four raptors is a tuning example, not a guaranteed decision.
- **Checked — R87, CO3.** `36:775,798–808,837–841` permits 204 ticks, **10.2 seconds**, despite the reported seven-second maximum. This can outlast D769's 200-tick no-progress window. Bound the result and coordinate it with attack recovery.
- **Checked — R89, CO5.** Threat switching, harm decay, the 1.5 multiplier and 40-tick switch interval (`36:1078–1084`) are new mechanics. Mark as an idea and preserve the pack's existing target rules.
- **Checked — R95, CO7.** Mounted attacks and forced eating/drinking in `36:1404–1423` go beyond the incomplete riding design at `E:11566`. Mark as ideas.
- **Checked — R101, H3.** Gene-derived traits can support the approved courage and judgement outcomes. The particular formulas, patience affecting attack timing and scan-card personality labels in `38:830–848` remain proposals. Keep the optional birth draw disabled under D725/D726.
- **Checked — R102, C2.** `33:929–933` scales fall time with size without an upper limit. A 1.05-sized Brachiosaurus can take 210 ticks. The five-tick polling interval adds delay. Clamp to 100–200 ticks and use the actual deadline. Overdose damage, drug decay and extended sleep need their own status.
- **Checked — R115, B4.** Directional rolling for a footstep changes D490's downward dip (`E:6891`). `32:1441–1449` also needs the separate `client.screen_shake` gate required by `E:6888`.
- **Checked — R116, MV3.** `35:439,587–590` suppresses rings beyond roughly **27.47 blocks**, despite the chosen 32-block reach. It also uses the animal's origin and a separate sprite allowance. Restore the promised reach, foot origin, shared nearest-first budget and effect switches (`E:6881,6905–6907,6927,10986`).
- **Checked — R117, B5.** Adaptive scaling replaces `food_carry.item_scale` at `E:6541`. Present this as a proposed change and retain the existing configuration.
- **Checked — R118, B6.** Replacing the configured trail point count with lifetime changes `E:6924`. Preserve the configuration and the art gate at `art-list.md:1441`.
- **Checked — R121, H7.** `38:2064–2070` checks biome and height before scattering positions. Vanilla `PlacedFeature.java:48–55`, `RandomOffsetPlacement.java:46–50` allow the final candidate to move elsewhere. Validate after scattering. Fallen trunks are an extra addition to `E:11178–11179`.
- **Checked — R130,140.** A1 and A5 are assigned to F1.15. `E:4043–4050` defines that package as unloaded-lab progress. Keep the animal repairs separate or attach them to their named animal packages.

### Report section 4

The blanket statement at R144 that no addition changes a decided rule is incorrect.

- **Checked — R148.** Preserve unidentified amber until sequencing (`E:1424–1425`). The missing-sample dot must never reveal its hidden species.
- **Checked — R149.** The recipe-book unlock already exists at `E:3681,3722,3756`. Unlock the contracted lab recipes on first fossil or amber pickup. SAURAMAX's first-join grant would change progression.
- **Checked — R150.** The 1.25 shadow multiplier and breathing bioluminescence are visual proposals. Retain the emissive-only rule at `E:7817`.
- **Checked — R151.** Attack damage multipliers, shield disabling and head-only flinching are gameplay changes. `E:5497–5512` requires baked strike geometry and existing shield/flinch behaviour. `31:939` explicitly leaves Triceratops `attack2` unmeasured. Do not assume side coverage.
- **Checked — R152.** Half head pitch during a bite contradicts the striking-bone ownership rule at `E:6088`. Preserve full strike ownership. Treat twitching and the extra idle variation as proposals.
- **Checked — R153.** Hurt-triggered drops and higher-rank theft change D760. `E:6615,8417–8418` specifies drop conditions and protected parent deliveries. Keep these additions optional.
- **Checked — R154.** A 40-drop maximum based on speed and width contradicts the mass-scaled 12–62 drops at `E:6990`. Keep that range. Breast foam, bite splashes and drying blood colours are proposed refinements.
- **Checked — R155.** Shared size-class footsteps cannot replace the decided species pools at `E:7100–7107`. Use sharing only for approved placeholders.
- **Checked — R156.** The fall injury is substantially covered by `E:7182–7185,7214`. Do not introduce an additional universal fracture trigger or functional wounds for young animals.
- **Checked — R157.** A hurt animal spreading an alarm conflicts with `E:7438,7533` (D990). Hunters automatically following a single alarm also changes the investigation rule at `E:8015–8017`. Keep the closed-pen escape priority in D739.
- **Checked — R158.** Variable stalking pace changes the specified half-speed stalk at `E:7607`. Absolute parent immunity also removes the attack-target exception in `E:5507`. Mark both as proposed changes.
- **Checked — R159.** Near-miss startle, damage interrupting a roar and the exact daze-turn restriction are additions. The 8–12-block overshoot exceeds the decided maximum of ten at `E:8045`. Correct the roar search count.
- **Checked — R160.** Drag 0.97 and gravity 0.04 are explicitly guesses in ledger `22:108`. Stuck darts and the ammunition bar are proposed feedback. Preserve the final dart and cage decisions.
- **Checked — R161.** The reed, fallen trunks and specific conifer sizes require scoping against R01's five plants and four wood sets (`E:11178–11179`).
- **Checked — R162.** Blanket teammate protection broadens `E:11437,11501`. Camera offset, mounted strength meter, ice penalties and predator immunity are new riding mechanics. Preserve owner and friendly-fire checks and present the rest as ideas.
- **Checked — R163.** Breaching remains contingent on an existing verified clip (`E:11653`). Flopping, wing trails and the proposed flight controls are references only. D392 prohibits flight design before the required clips exist (`E:11671,11680–11682`).
- **Checked — R164.** Entity-tag tests are appropriate. The four apparently unused GUI classes have no production callers in the inspected modules. Keep the other seven under review until sign-screen and test dependencies are resolved (`24:451`).
- **Checked — R165.** The tablet is outside Beta. New lifetime counters and hints for undiscovered facts extend D727/D728 at `E:11697–11705`. Mark them as ideas and preserve the player's individual discovery state.

### Report section 7 — What the lead actually answered

| R | Review |
|---|---|
| 200–201 | **Checked · Partly accurate.** The decision factors and outcomes match `Lead:57–59`. Four blocks is an invented starting distance. The implementation remains incomplete. |
| 202 | **Checked · Accurate.** No roar after a stalk. Correct the conflicting H1 design. |
| 203 | **Checked · Partly accurate.** 6.4 and up to twice the damage were chosen. Six and sixteen blocks were not. |
| 204 | **Checked · Accurate.** Wounds bleed and can kill. The exact blood-loss model remains open. |
| 205 | **Checked · Overstated.** The lead questioned scope creep at `Lead:61`. Excluding blood tracking is sensible under `E:7615,7665`. Record this as excluded pending approval. |
| 206 | **Checked · Accurate in principle.** Outcome-based judgement with mistakes was chosen. Nublar already includes armour at `DinoNeedsUtils.java:77–96`. Correct the previous description of the baseline. |
| 207 | **Checked · Partly accurate.** Courage-based 20–40% and longer parental defence were chosen. A further ten-percentage-point reduction was not. Preserve guarding-parent exemptions at `E:8071`. |
| 208 | **Checked · Partly accurate.** Adaptive timing was chosen. The 0.5–7-second range was not, and the design exceeds it. |
| 209 | **Checked · Partly accurate.** `Lead:63,67` approves 5–10 seconds by weight and faster onset with extra darts. Exact species values and one second per dart are proposed tuning. |
| 210 | **Checked · Accurate.** The left flank remains safe pending an artist-made left swing. |
| 211 | **Checked · Partly accurate.** The lead chose 32 blocks. The effective 27-block cutoff is an implementation decision that defeats that answer. |
| 212 | **Checked · Accurate.** Overlap becomes a dot and the Incubator lists occupied eggs. E1 still needs its targeting correction. |
| 213 | **Checked · Accurate.** Release and click are approved. Retain keyboard focus, narration and exactly one selection packet under `E:11445`. |

R223–251 are already labelled ideas. They may remain in the research list. In particular, the optional birth variation, longer roar shake, regional fossil bias, puzzle, minimap integration and reduced dart requirement must remain disabled pending a decision.

## 6. Original Alex's Caves — swimming and water effects

**Yes, Alex's Caves had already been researched.** The earlier `research_notes/Reference mod survey for Beta/alexs_caves_dinosaurs.md:112–114,141,195–206,222–242` covers packs, hunting, egg behaviour, Tremorsaurus effects, creatures and performance.

The newer water investigation concerns the original mod separately from Revitalized.

| Source | Checked finding | Nublar use |
|---|---|---|
| `TremorsaurusEntity.java:290–310` | Nearby water tremors from giant movement | Strong reference for the approved 32-block disturbance. |
| `WaterTremorParticle.java:34–49` | Tremor disappears when water disappears | Retain validity checking in MV3. |
| `WaveEntity.java:205–216`, `WaterFoamParticle.java:24–50` | Foam changes from white toward biome water colour | Good lightweight swimmer feedback. Its original use is an attack wave. |
| `BigSplashParticle.java:45–52`, `DeepOneBaseEntity.java:392`, `WaterBoltEntity.java:167` | Staged large splash | Adapt timing within Nublar's existing mass-based splash. |
| `SubmarineEntity.java:230–240` | Bubbles behind powered underwater movement | Useful reference for fast submerged swimmers. |
| `TremorzillaEntity.java:715–727` | Changed swimming tail motion and multipart follow delay | Retain species-specific swimming motion and hit-part alignment. |
| `RadgillEntity.java:154–161` | A single randomized particle burst when crossing the acid boundary | Additional inexpensive transition technique missed by file 15. |

The original does **not** establish an ordinary dinosaur swimming foam trail. That suggestion is a creative adaptation of its wave particle. The strongest transferable mechanisms are transition-triggered emission, short-lived biome-coloured foam, immediate invalidation and a shared client budget.

## 7. Recommended implementation order

1. **Correct the current defects** — offline-owner damage, failed-egg accounting, unauthorized Debug Stick mutations, food contact and feeder priority.
2. **Reduce server work** — profile BodyHits, feeder searches, unnecessary water scans and failed-path retries. Preserve the current GameTests and F29 compatibility.
3. **Repair animation synchronization** — species attack sounds, meal timing, selected variants and contest duration.
4. **Correct the designs** — C2 cage transitions, G1 horn sweeps, H1 decisions, G2 timing and the shared fight-strength rule.
5. **Improve client performance and feedback** — panel selection, scrolling, reduced motion, feeder culling, bounded water effects and fixed-time trails.
6. **Benchmark MV5** — compare identical seeds, production world generation and both loader jars before claiming the measured improvements.

## 8. What was read and what remains unverified

**Read and checked**

- The complete 275-line report, the lead's verbatim instructions and answers, AGENTS.md, relevant Java, GUI, animation and art restrictions, and applicable project-plan, feature-specification, backlog and Art list sections.
- Source catalogues 01–15, sampled against their underlying implementations. All eight ledgers and the relevant portions of designs 31–38.
- Ledger samples opened for substantive source or plan comparison:
  - **21** — RA2, RA11, RA33, RA35, RA80, RA96, RA116, RB59, RB84.
  - **22** — RC43, RC52, RC53, RC75, RC97, RC122, RC147, RC153, OL1, OL31, OL42–44, OL59, OL144–145, AN1–6, AN13, AN15, N1–6, K1–4.
  - **23** — LA24, LA162, LC117–120, LC277, N1–3.
  - **24** — LB-48, LB-49, LB-63, LB-67–69, LB-164, LB-246, LB-344, faults 1–7.
  - **25** — XA19, XA25, XA37, XA82, XA148, CB28, CB31, CB77, CB130.
  - **26** — XB7, XB8, XB19, XB38, XB76, XB139, SM2, SM22, SM79, SM87, SM88, SM108.
  - **27** — CA3, CA28, CA29, CA32, CA54, CA89, CA148, CA165, CA172, CA187, CA256, CA258, CA339, fault 6.
  - **28** — XC14, XC21, XC30, XC36, XC111, XC113, XC168, faults 1–3.
  - **Original Alex's Caves** — WA1–10.
- Current Nublar common code, relevant loader integration, GUI library, nine animal animation files, species data, 26.2 Minecraft sources, all five Octo Studios source trees, decompiled ACR and RoR, SAURAMAX data and resource-pack records, and original Alex's Caves.
- Earlier Alex's Caves and optimization research. The available Graphify index was older than this checkout, so findings were verified against local files.
- Read-only counts confirmed **3,077 ledger entries**, **263 Nublar clips**, and existing scratch-copy results of **368 tests across 67 XML suites, with zero failures, errors or skips**.

**Not reached or independently reproduced**

- An exhaustive re-review of every mechanic's source, every design implementation and all 718 external clip measurements. The ledger verification was sampled as requested.
- A fresh build, Fabric or NeoForge GameTests, client tests, in-game combat, visual playback, frame-time profiling, server tick profiling or the 2,400-case MV5 benchmark.
- The exact SmartBrainLib sensor iteration implementation. The fence count is therefore a geometric estimate corroborated by the backlog.
- Artist-made asset quality, unavailable approved mockups and missing local concept directories. No artist work was judged.
- The root `CLAUDE.md` was left untouched under the repository instructions.

**Workspace result:** read-only inspection completed. No files changed, no downloads, no build invocation, no commits, no pushes, no pull requests and no GitHub comments.