# F2.3 code-facts review

**The four files are useful, but I would correct them before task planning.** The most consequential errors concern interrupted behaviours, the walk search limit, the distinction between need bands and existing memories, and the proposed gene cache.

I checked commit `c8758ba01`, the SmartBrainLib 2.0.3 common jar for Minecraft 26.2, the Minecraft 26.2 NeoForm decompile, all ten shipped dinosaur animation files, the seven species records, the backlog, the lead's answers and the applicable Java rules.

No files changed. No Gradle, client or game tests ran. Findings about runtime outcomes are therefore distinguished from source facts.

## 1. Corrections to `01-ladder.md`

### F1 to F7

| Statement | Verdict | What the sources establish |
|---|---|---|
| **F1, line 13** | **Partly wrong** | `HUNTING` can outlast a prey search, but is not set for the whole hungry period. Starting it requires an adult carnivore, hunger, no blocking condition and no usable feeder. It clears when hunger ends or a usable feeder is known without a target. `SetHunting.java:20–23,39–71`, `Dinosaur.java:2602–2605,3231–3249`. The proposed HUNT gate really could starve lower activities. |
| **F2, line 14** | **Correct, with a qualification** | The wired solo hunt sets the attack target and records the prey separately. The default FIGHT activity requires that attack target. `SoloHuntingBehaviour.java:128–133`, `Dinosaur.java:2479–2495,2565–2568,3161–3169`, SBL `SmartBrainBuilder:127–130`. A hunt and a fight can already be distinguished through `huntTarget()`. |
| **F3, line 15** | **Correct** | All three memories are registered without a persistence codec. There is no production writer. `MemoryModuleTypeInit.java:44–49`, `Rest.java:149–155`, `SetHunting.java:20–23`. The actual empty-bar and exhaustion predicates remain live in `DinoNeedsUtils.java:228–231`. |
| **F4, line 16** | **Correct for production** | The fence wish and roar memory have no wired production initiator. `BreakFenceBehaviour.java:25,35–61`, `ThreatDisplay.java:19,33–49`, `LargeCarnivoreFight.java:88–94,140`. Tests explicitly supply them in `TargetGameTests.java:928` and `BodyRuleGameTests.java:534`. |
| **F5, line 17** | **Correct for default extended behaviours** | The activity changes after behaviour execution. Inactive running `ExtendedBehaviour` instances expire during the next brain tick, after new starts. Non-extended behaviours do not receive this automatic expiry. SBL `SmartBrain:410–425,470–492`, `SmartBrain$Behaviours:260–294`, `ExtendedBehaviour:219–221`. |
| **F6, line 18** | **Too broad** | The first valid priority candidate wins if it ignores the schedule. Otherwise a scheduled activity wins only if one is returned and its requirements pass. Otherwise the priority candidate wins. With neither candidate, no switch is made. SBL `SmartBrain:470–492`, `SmartBrainOwner:40–63`. |
| **F7, line 19** | **Incomplete** | Activity requirements are ANDed, but there are three statuses, `VALUE_PRESENT`, `VALUE_ABSENT` and `REGISTERED`. SBL creates missing slots on demand, making registration a poor gameplay discriminator. Minecraft `MemoryStatus.java:3–6`, `Brain.java:242–248,434–447`, SBL `SmartBrain:435`, `ActivityBuilder:91–96`. |

### Activity registration and switching

| Lines | Correction and evidence |
|---|---|
| 27, 191 | Empty **additional** groups are filtered out. The built-in CORE, IDLE and FIGHT groups are added unconditionally. An empty built-in group can therefore still be selected. SBL `SmartBrainBuilder:145–157,247–256`, `ActivityBuilder:133`, `SmartBrain$Behaviours:167–175`. |
| 29, 271 | Priority 50 is the existing convention for non-core behaviours. SBL does not require exactly 50. A base above the occupied CORE priorities preserves the ordering. SBL `SmartBrainBuilder:97–99,111–113,127–130`, `SmartBrain$Behaviours:167–175`. |
| 30 | The constructor warning is sound. The claim that only `getType()` is safe is unsupported. Minecraft itself supplies the entity's random source during construction. The operative rule is to avoid reading uninitialised dinosaur fields. Minecraft `LivingEntity.java:295,312,831`, SBL `SmartBrainBuilder:228–238`, Java guide `113–115`. |
| 36–38, 52 | The description needs the no-candidate case and the initial default activity. SBL sets CORE and the default activity during brain construction. Minecraft only changes the active set when the requested activity is inactive. SBL `SmartBrainBuilder:230–232`, `SmartBrain:470–492`, Minecraft `Brain.java:283–310`. |
| 45–48, 53 | The group lifecycle matters. A group checks its running child's continuation and timeout, then calls the child's `tickOrStop`. Its stop calls the child's `doStop`. Continuation checks can therefore run more than once in a tick. SBL `GroupBehaviour:211–214,225,238,247–274`. Those checks must be free of side effects. |
| 58–60 | The private constructor and existing access-file build wiring are confirmed. Registration through Architectury remains an uncompiled proposal. Minecraft `Activity.java:36–47`, `common/build.gradle:9–11`, `fabric/build.gradle:23–25`, `neoforge/build.gradle:8–10`. |
| 105–107 | Requiring a known source alone does not solve FEED eligibility. A hungry animal can know water and a thirsty animal can know food. `Drink` can also start from water around the animal without a prior source memory. `Drink.java:100–116,124–133`, `WalkToPlant.java:40–45`, `EatCarcass.java:142–167`. Eligibility must pair each need with a suitable opportunity. |
| 109 | Keeping REST valid while `GETTING_UP` exists does not guarantee getting up. A higher activity can still win. `Rest.java:43–46,210–215`, `GettingUpFromRestBehaviour.java:28–41`, SBL `SmartBrain:470–492`. |
| 112 | A start condition alone cannot stop an already running calf follow. `CalfFollow.java:91–100,141–148,249–250`. The Java guide expressly requires continued checks at `308–313`. |
| 177–181 | The claim that inactive lists cost nothing beyond membership and that only two sources can add meaningful cost is unproven. SBL iterates the behaviour collections in both passes. The reported 74.7% is one scene. Other scenes in that same file report 27.5%, 20.7% and 12.7%. SBL `SmartBrain$Behaviours:260–294`, `f2.2-walk-after-crowd-fix.json:36,135,234,333`. |
| 179, 271 | Returning a shared mutable activity array through a public getter conflicts with the Java guide `64–65,103–105`. Avoid the per-tick array allocation without exposing mutable global state. |
| 193 | **PARTLY**, for the requested CORE placement. The movement machinery exists, but `ClimbOutOfWater` runs inside IDLE. `Dinosaur.java:3068–3082,3096–3101`. |
| 196, 198, 206, 239, 265 | The later packages own the real behaviours. Their absence does **not** block F2.3's ladder rules or tests. The backlog explicitly requires test behaviours. Play belongs to F2.22. `engineering-backlog.md:4918–4937,5088`. |
| 205 | **PARTLY**, instead of BUILT for the complete rule. The existing feeder test requires a loaded, open, stocked, diet-compatible feeder outside `FailedGoals`. A closed stocked feeder can be remembered, but does not suppress hunting. Reachability is inferred from past failures. There is no FEED activity yet. `SetHunting.java:61–66`, `NearestFeederSensor.java:47–77`, `Dinosaur.java:3247–3249`, `FailedGoalGameTests.java:91–170`. |
| 220 | The per-animal logged set is unnecessary. The design specifies building the eligible entries and logging omissions once per species load. Existing brains retain their Java capability selection. `Book of Dragons and FAUNA Engine designs.md:5361–5373`. |
| 229 | The cause of a change is not necessarily a newly valid memory. An activity can lose a requirement, a scheduled window can end or a higher activity can become eligible. Record the decision that actually changed the selection. SBL `SmartBrain:470–492`, Minecraft `Brain.java:434–447`. |
| 235 | There are **eight** competing adjacent pairs. CORE runs beside the other nine. Its concurrency needs a separate test. `engineering-backlog.md:4911,5088`, `feature-specs.md:1731–1743`. |
| 237 | There is no demonstrated whole-brain skip fixture, but there is already a direct behaviour test seam. `DinosaurNeedGameTests.java:1093,1130,1157` calls `tryStart` and `tickOrStop` directly. |

### What actually survives an interruption

This is the part of `01` that most needs rewriting before planning.

| Lines | Correct result |
|---|---|
| 75–77, 121 | Water and item walks can leave a look. Their failed-walk branches explicitly end matching looks, and starting another meal can clear the old look. `SetWalkTargetToWaterSource.java:83–87`, `SetWalkTargetToFoodItem.java:74–78`, `NeedLook.java:25–29,41–57`. |
| 76 | The feeder walk checks the destination's block position. A different walk to the same block can consequently be erased. `WalkToNearestFeeder.java:130–134,144–155`. |
| 81–83, 122, 132 | Cleanup depends on whether the clip started. Before a drink clip, only the held place is released. After it starts, stopping can award a partial sip and clears the water memory and any walk. Before an item meal clip, the held place is released. After it starts, a hungry eater makes the **current** walk forgettable for 40 brain ticks, even if another behaviour replaced it. `Drink.java:193–229`, `Eat.java:112–147`, `RoundMeal.java:182–198`, `HeldPlace.java:26–29`. |
| 84 | Carcass cleanup compares walk identity but compares the look's tracked entity. It also unconditionally clears the current walk when eating starts. An interruption during the approach does not itself end the approach. `EatCarcass.java:189–199,296–310,333–336`. |
| 86 | A plant walk deliberately retains the plant and matching look when it can hand the plant to the meal. `WalkToPlant.java:230–241`. |
| 93, 123 | **The ordinary invalidated-prey look is cleared.** `InvalidateAttackTarget` calls `BrainUtil.setTargetOfEntity(entity, null)`, which erases a matching entity look. A direct activity-memory erase bypasses that cleanup and can leave it behind. SBL `InvalidateAttackTarget:187–198`, `BrainUtil:504–520`, `SetWalkTargetToAttackTarget:215–221`, `Dinosaur.java:2503–2513`. |
| 95 | The attack cooldown is installed on stop, including an interrupted stop. It does not establish that a bite landed. SBL `AnimatableMeleeAttack:211–214,232–234`, `BiteAttack.java:28–33`. |
| 97, 130 | Source memories have sensor writers and behaviour erasers. The ledger must distinguish source discovery, consumption, failure and replacement. `NearestWaterSourceSensor.java:60–81`, `NearestFeederSensor.java:56–61`, `Eat.java:127–129`, `EatFromMeatFeeder.java:149–151`, `WaterSpots.java:33–45`. |
| 125–126 | The stale `IS_SITTING` memory and premature loss of `IS_TIRED` are confirmed. The animal can still rest again through water tiredness, a window or load restoration. `Rest.java:144–155,186–215`, `Dinosaur.java:1359–1362`, `SwimEffort.java:49–60`. |
| 214–216, 272 | Object identity alone cannot distinguish two writers of the same object, two writers of `true`, or another run of the same behaviour. The linked design requires behaviour, episode and activity ownership, plus value identity, and a handoff distinction. `Book of Dragons and FAUNA Engine designs.md:5324–5354`. |

**The proposed `doStop` sweep is unsafe as written.** A stop can award a sip, install a cooldown, start getting up or clear another behaviour's walk. A group also stops its own child. Calling both stops can repeat those effects.

Minecraft runs navigation before the custom AI step and move control after it. SBL inserts its brain tick after the custom AI call. An end-of-`aiStep` observer can see the switch but may already be too late to prevent movement in that tick. See Minecraft `Mob.java:737–749`, SBL `MobMixin:18–22`, and `DinoMoveControl.java:737–749`.

### Delayed actions

| Lines | Correction |
|---|---|
| 154 | Confirmed for a positive-delay bite, fence break and roar end when the due tick is skipped. SBL checks continuation before invoking the delayed action. `DelayedBehaviour:156–168,184–199`, Minecraft `Behavior.java:60–65`. The roar can consequently retain both its pose and its memory. |
| 155 | Getting up clears its memory in both the action and stop paths. The rising pose clears through the stopping callback. `GettingUpFromRestBehaviour.java:33–41`, `Dinosaur.java:3127–3129`. |
| 156 | REST repeatedly performs its delayed pose transition while continuing. There is an additional edge case when `Rest.tick` clears resting before the delayed callback runs in that same update. `Rest.java:159–175,192–206`, SBL `DelayedBehaviour:193–199`. |
| 157 | The meal bite loss is confirmed. The clock begins after the entry blend, which matters when testing a fixed stride. `ActionClips.java:75–82`, `MealRounds.java:45–58,97–98`, `RoundMeal.java:138–148`. |
| 158–160 | These are separate scheduling problems. A fixed phase can miss `ClimbOutOfWater` and `WalkToPlant` indefinitely too. `StandingGraze` runs in `customServerAiStep`, outside the SBL tick. `ClimbOutOfWater.java:80–83`, `WalkToPlant.java:98–112`, `StandingGraze.java:33–49`, `Dinosaur.java:3013–3015`. |
| 162 | Drink and carcass comparisons tolerate a late tick, but do not account for every elapsed interval. A sip caps the elapsed amount at one clip and resets its start to now. A carcass bite sets the next time from now. `DrinkRounds.java:30–45`, `EatCarcass.java:349–357`. |
| 164, 273 | A shared delayed base is required by the backlog. The proposed acted flag also needs resetting on each start, immediate-delay handling, cancellation before execution and a continued validity check. `BiteAttack` already extends `AnimatableMeleeAttack`, so simply changing its superclass loses inherited targeting and cooldown logic. `BiteAttack.java:14–33`, SBL `AnimatableMeleeAttack:197–234`, `DelayedBehaviour:156–199`. |

## 2. Corrections to `02-needs-data-config.md`

| Lines | Correction and evidence |
|---|---|
| 12–14, 30–31 | The basic thresholds are correct. The flags have different lifecycles. Hunger is reconciled every server tick and after food. Thirst is set on a thirst step or first server tick and cleared by a full sip. Tiredness is set on drain or restoration and cleared by REST stopping. `DinoNeedsUtils.java:172–223,280–301,527–543`, `Dinosaur.java:1344–1362,3220–3235,3301–3307`. |
| 13, 31 | The statement that replacing thirst memory would end a running drink at 75% is wrong. `Drink.shouldKeepRunning` does not recheck that memory. It continues until full, interrupted, out of reach or without water. A restart after interruption is a different matter. `Drink.java:100–116,143–148,176–178`. |
| 15–16, 42 | A chase can continue sprinting below one-third only if already qualified and stamina remains positive. A swimmer seeks a bank below one-third only when it is not busy or climbing out. One-third also differs from the proposed `0.33`. `RunGait.java:47–61`, `DinoMoveControl.java:327–332`, `SwimEffort.java:33,91–96,135–149`. |
| 17, 50 | The damage periods are correct. Bar changes also snap values below 0.001 of maximum to zero. Damage is phased by entity ID and the two contributions can add. `DinoNeedsUtils.java:59–67,272,321–343`. |
| 19 | Social has no running drain, but it is stored, restored and has an attribute. `Dinosaur.java:2104,3210–3222`, `DinoNeedsUtils.java:226–234,384,476`. |
| 49 | Strict comparisons are a reasonable proposal. The listed acceptance inputs do not decide equality at the thresholds. Test equality, invalid line ordering and zero maximum explicitly. `engineering-backlog.md:4947–4952,5087`. |
| 53–54 | A second general per-tick reconciliation is unnecessary. Existing status selection chooses the lowest share among latched needs, with an ordering for ties. It cannot report the new bands accurately without an explicit mapping. `DinoStatus.java:51–85`, `Dinosaur.java:3024–3026`. |
| 79, 87, 172, 179, 268 | **STALE is overstated.** Existing data supplies a calm interval and clip-weight overrides. It does not describe the complete server pool, non-clip acts, stand weight, eligibility or cooldowns. `IdleHabits.java:29–60,86–98`, `SpeciesData.java:710–762`, backlog `4956,4990–5005,5060–5066`. |
| 102–104 | Passive has no current mapping. That does not establish that its specified row has been withdrawn. The meat restriction is also only **PARTLY** built. `instanceof CarnivoreDinosaur` is a Java class gate, not a test of the loaded diet. `SetHunting.java:30–51`, `CarcassEntity.java:690–705`, `SpeciesData.java:829–837`. |
| 119–120 | An animal needs three successful consecutive stillness checks, plus the other gates. A shared window does not imply simultaneous lying down. `Rest.java:80–88,127–155`, `Dinosaur.java:3096–3126`. |
| 123 | The empty-bar exception checks the current stamina predicate and water tiredness. It does not simply read the latched tired memory. `Rest.java:159–175`, `DinoNeedsUtils.java:221–228`. |
| 125 | The daily draw is upper-exclusive and there is a separate day-rollover step. The actual random ranges are 0–11,999 and 12,000–23,998. Missed scheduled times coalesce. `Dinosaur.java:246–249,3373–3441`. |
| 130, 132, 143, 269 | SBL retains the schedule object, but `activityAt` can modify its timeline and `createCustom` can evaluate a live entity value. The assertion that schedules cannot accommodate these inputs is unproven. Dropping the schedule conflicts with the explicit scope. SBL `SmartBrainSchedule:29–40,71–107,125`, backlog `4941,4982–4989`. |
| 136, 270 | Deriving an offset from UUID does not meet the specified roll-at-hatch and save contract. The lead already decided this. Backlog `4986`, decision D150 at `12648`. |
| 144, 149 | **PARTLY.** Species window selection exists. An animal-specific shifted window is not built, and that individual part is not blocked on herds. `SpeciesData.java:338–354`, `SleepWindow.java:18–22,48–55`, backlog `4988–4989`. |
| 155–159 | The calm player-look setter is missing. Calves already look at adults. A block tracker being permanently visible supplies no duration or expiry. Entity visibility uses a sensor snapshot and cached test, so the 40-tick acceptance still requires a test. `CalfFollow.java:108–128`, SBL `FollowEntity:308–312`, `NearbyLivingEntitySensor:126–133`, Minecraft `EntityTracker.java:37–46`, `LookAtTargetSink.java:14–19`. |
| 200–201 | The no-repeat mechanism is built for the client clip picker. It does not establish the mixed server pool guarantee or the foreign-clip guarantee. `AnimationChoice.java:225–256`, `IdleRhythm.java:84–119`, `art-list.md:1333`. |
| 238 | Correct that a hunger step does not directly kill. Zero hunger can still kill through the separate periodic damage path. `DinoNeedsUtils.java:280–287,321–343`. |

The **BUILT** verdicts for the seven species' existing window data, call intervals, agility config, the full sample and its key coverage are supported. The existing full-sample test also requires explanatory notes for the keys. `SpeciesSampleTest.java:50–74,78–92`. The minimal fixture remains open.

## 3. Corrections to `03-genes.md`

| Lines | Correction and evidence |
|---|---|
| 12–15 | The ordinary number genes are registered. Special choices, abnormal behaviour, diet genes and quirks do not all have number-gene registrations. `GeneInit.java:40–85`, `SpecialGenes.java:10–22`, `CloneRoll.java:90–95`. |
| 17–19, 110–112 | The factor formula omits the zero floor, the minimum size factor and suppressed jump handling. `GeneValues.percent` excludes the **stat multiplier**, but includes the villager random percentage stored in `CloneVariation`. `GeneFactors.java:63–64,81–102`, `GeneValues.java:125–156`, `CloneRoll.java:551–565`. |
| 28–29, 56 | Temperament is explicitly F2.3 work. The intelligence attribute is set, but the separately saved `NeedState.intelligence` is not populated from it by `applySpeciesAttributes`. Aggression is copied. `DinoNeedsUtils.java:390–406`, `Dinosaur.java:2107–2111,2172`, backlog `4928,4959–4962`. |
| 30–31 | Group capacity has a live text caller, and trust has a live attribute writer. The trust formula returns infinity for a nonpositive factor before attribute sanitisation. `NamedVariantLog.java:116–128`, `GenomeEffects.java:331–348`, `DinoNeedsUtils.java:386–388`. |
| 33–35, 38, 41–43 | The existing stat effects are real. They are not proof of the new behaviour-reader contract. Stomach capacity currently changes drain, not the maximum. Underwater capacity affects swim cost, not wade cost. `DinoNeedsUtils.java:280–301,377–405,419–424`, `PathCosts.java:101–123`, `GenomeEffects.java:201–230`. |
| 40, 111 | Jump ignores its own rolled stat multiplier. Actual jump height still depends on body size, species capability and configurable height limits. Four blocks is the default cap, not an invariant. `JumpRules.java:36–44,60–70`, `EditingConfig.java:480,503`, `no_donor_jump.json:2–6`. |
| 44 | Later special-gene gameplay is blocked on F2.20. Reading innate versus acquired hyper intelligence is required now for F2.3's own acceptance. `velociraptor.json:75–77`, backlog `5041–5044,5093–5095`. |
| 47, 135 | `DinoData.toBredYoung()` starts from the mother. `CloneRoll.bredYoung` additionally mixes parental phenotype and pigment and inherits a crest. It rolls fresh variation. Only the numerical midpoint and specified risk inheritance remain missing. `DinoData.java:584–590`, `CloneRoll.java:238–260`. |
| 86–91, 195 | The raw gender fallback also participates in breeding cooldown and mate compatibility. Breeding reads parental genomes directly. The narrower statement that current numerical behaviour effects do not read raw genes is supported. A signature check alone does not establish that future implementations obey the rule. `Dinosaur.java:3283–3290,3580–3588,3643–3655,3979`. |
| 97, 101–106, 194, 222, 234 | **The proposed cache conclusion is wrong.** The growth pass refreshes on its eight-tick cadence. `geneFactors()` merely returns the existing field. Neither implements the required first-read generation check for behaviour tuning. `GrowthCurve.java:13`, `GrowthPass.java:97–98,132`, `Dinosaur.java:1055–1056`, `GenomeEffects.java:133–166`, `EffectStamp.java:80–84`. |
| 114–123 | The agility leak is confirmed. The claim that only one value takes variation is too broad. Trust, swim and fire costs, need drains, stamina and growing stats already use varied factors. Which physical effects should continue to vary must be separated from the six approved behaviour effects. `Dinosaur.java:2858–2862`, `PathCosts.java:101–119`, `DinoNeedsUtils.java:283–299,383–399`, `GenomeEffects.java:208–230`. |
| 129–134 | The roll, save and four-entry Java list are built. The TOML numbers configure consequences, not a replacement list of species entries. Calling the list requirement stale is justified only for the existing Java implementation. `CloneRoll.java:90–95,507–524`, `config-reference.md:182–184`, backlog `646,5037`. |
| 152, 230 | The negative nocturnal step is unreachable through the ordinary fixed donor values and default slider alone. It is not unreachable under supported configuration. The slider and random-gene range are configurable. `config-reference.md:168,171`, `CloneRoll.java:551–565`, `GeneValues.java:143–155`. |
| 187, 191, 197 | The acceptance arithmetic is correct. A donor can supply +12% through a fractional share. For example, 20% cat DNA at a 50% donor maximum gives `30 × 20 / 50 = 12`. The stated wolf example assumes full donor effect. `DonorEffects.java:55–61`, `cat.json:51`, `wolf.json:35–36`. |
| 236 | Passing spreads as arguments to isolated functions is insufficient for the package. The linked design requires the six configured effects, reference rows and a reload test. `Book of Dragons and FAUNA Engine designs.md:794–801,831–847`, backlog `5043,5095`. |
| 238 | Villager percentage rolls are gene inputs today. Whether they count for the hunt shifts needs an explicit interpretation of the edits-and-heredity restriction. Do not assume every component of `GeneValues.percent` qualifies. `GeneValues.java:136–155`, backlog `5044`, linked design `671`. |
| 240 | Sneak-use currently produces the normal dump and consumes the interaction. The linked design specifies one cycling effect in the holder's action bar with no chat. `DebugStick.java:91–123`, linked design `825`. |

The reported wolf pack sizes, intelligence values, stress rounding, drowsy endpoints and agility spread are correct under their stated default inputs.

## 4. Corrections to `04-idle-and-strolls.md`

### Idle pool and clips

| Lines | Correction and evidence |
|---|---|
| 10, 25, 32, 38, 218, 222 | The existing sparse clip weights and calm intervals do not fulfil the complete idle-pool specification. A calm timer is not a weighted stand act. `IdleHabits.java:29–60,86–98`, `IdleRhythm.java:95–119`, backlog `4990–5005`. |
| 13 | Blend length is the maximum of the incoming blend and the clip's entry time. The two-leg act has its own composite duration. `IdleRhythm.java:117–118`, `ModelClips.java:181–189`, `TwoLegs.java:43–67`. |
| 14, 30, 244 | Loaded-file filtering excludes missing and bone-empty clips. With no baked file, the client availability method returns all candidate indices. The server length reader records names even for entries without a duration. `DinoAnimationAvailability.java:97–106,119–122`, `DinoAnimationLengths.java:91–105`. |
| 27 | No ordinary idle-pool cooldown exists. STARTLED already has a 400-tick cooldown. `StartleWatch.java:14–18,51–61`. |
| 31, 74 | Gallimimus STARTLED is a documented placeholder derived from another species. Its present bone data is not identical to the present raptor file. Keep the provenance warning. `art-list.md:1333`, `gallimimus.animation.json:43005`, `velociraptor.animation.json:98916`. |
| 40–42, 175, 280 | Sit is correctly blocked by available art. Reusing the lie-down motion is already ruled out. There is no need to ask the lead again. Backlog `5002`, D176 at `12674`, `AnimationChoice.java:46–48`. |
| 45, 99 | The animated idle graze is deferred. A separate standing graze already gives 1% hunger at eligible plants, even when the animal is above the hunger threshold. `StandingGraze.java:21–51`, `Dinosaur.java:3014`. |
| 75 | The Sorna raptor also contains `speak_2`, 1.125 seconds. `velociraptor_sorna.animation.json:11314–11316`. |
| 79 | Confirmed. The current raptor `misc.idle` and `startled` bone data match exactly. `velociraptor.animation.json:98916,102363`. |
| 94, 115–118 | If calm periods and stands determine when the pool may choose again, the server must own that timing. A synced index alone cannot establish remaining time for a late viewer or distinguish consecutive occurrences of the same permitted act. `IdleRhythm.java:84–119`, `DinoAnimator.java:872–889`, Java guide `259–261`. |
| 102–114 | The percentages are unproven estimates. The handoff supplies no reproducible simulation, seed or trace. Actual pauses, movement, blend timing and reaction interruption are governed by `Linger.java:63–75`, `IdleRhythm.java:84–119`, `DinoOneShots.java:37–78`. |
| 179–180 | Other animals already receive looks. Calf follow targets an adult and attack behaviours target prey. SBL `FollowEntity:308–312`, `SetWalkTargetToAttackTarget:219–221`, Minecraft `BehaviorUtils.java:54–55`. |
| 182–184 | The remaining head tracking is limited. Lack of a full visible head turn does not block the memory, sight, duration or reacquisition requirements of audit 77. `Dinosaur.java:2666–2672,2691–2692`, `DinoBodyRotationControl.java:92–97`, backlog `5000,5097`. |
| 201–212, 244, 284 | External asset revisions do not establish availability in the mod. I did not verify the external repository or remote HEAD. The shipped clips and approved Art list statuses are the applicable evidence. Backlog `4993,5082–5083`. |
| 250–251 | The pinned client test and clip picker are existing partial coverage. The server's mixed-pool acceptance remains open. `IdleRhythmTest.java:260,316`, `IdleRhythmClientGameTest.java:39–51,192–212`. |
| 271 | `RestTest` can also change because of the urgent gate, sleep-window handoff and skipped-brain-tick handling, independently of a short sit. `Rest.java:80–88,144–175`. |
| 294 | A pack mate qualifies as a threat, but a startle is not guaranteed. It requires a newly detected approach, eligibility, cooldown readiness and a usable clip. `DinoOneShots.java:54–78,83–93`, `StartleWatch.java:36–61`, `OneShotAction.java:54–58`. |

The remaining shipped clip inventory is substantially correct. In particular, the empty Triceratops entries are real at `triceratops.animation.json:32473–32481`. Gallimimus has an animated main idle with expressions at `gallimimus.animation.json:11615–11626`.

The inventory still needs a separate **eligible for the server pool** column. Several present clips are marked *To check in game* or *Placeholder* rather than *Done*. Examples include `art-list.md:308,509,1139–1143,1165–1171,1333,1602–1610`.

### One walk and a long stroll

This section contains the largest numerical error in the handoff.

| Lines | Correction and evidence |
|---|---|
| 122, 132, 275–277 | Superseded by `05-lead-answers.md:5–32`. All seven species have picks. Triceratops has four walk kinds and Brachiosaurus three. The approved short distances are 2–3, 7–14 and 14–28 blocks for Triceratops, and 16 and 22–45 blocks for Brachiosaurus. |
| 124 | Radius 10 bounds the generated horizontal offsets before home bias. It does not bound path length or elapsed time. Obstacles, acceleration, braking, home bias and pace variation invalidate the asserted ten-second maximum. Minecraft `RandomPos.java:18–22,114–130`, `DefaultRandomPos.java:9–15`, `Dinosaur.java:2956–2979`. |
| 138, 146 | **35 is the base search length, not the effective default search limit.** Vanilla uses the greater of follow range and required path length. Nublar adds twice the bank toll. The default calculation is `35 + 2 × 4 = 43` weighted blocks. Crossing a bank consumes toll. Vanilla expands neighbours only below the resulting limit. Minecraft `PathNavigation.java:74–80,136–162`, `PathFinder.java:99–107`, `PathSearch.java:419–438`, `TollPathFinder.java:229–245`, `SpeciesCoreConfig.java:562–566`. |
| 139 | The seven species have a 200-node land allowance. Swimming can use at least 560 nodes. `PathSearch.java:87,704–739`, `FenceAwareNodeEvaluator.java:396–397,907`. |
| 140 | Three tries are available. `useTry` reports exhaustion on the next unsuccessful request after they are used. Progress can refill them, and pauses, turn grants, detours and short-path improvement affect the clock. `OrderProgress.java:276–346`, `StuckLadder.java:430–484,495–512`. |
| 141 | SBL draws a 0–39 cooldown, but resets it to zero unless navigation is stuck and the walk has not arrived. A successful walk has no mandatory random cooldown. SBL `ExtendedBehaviour:325–329`, `MoveToWalkTarget:43,252–266`. |
| 144 | The safe unguarded fallback radius is 31 without a home and 20 with one. The guard includes an extra neighbour read and possible home bias. `SoloHuntRoamBehaviour.java:27–36,131–139`. |
| 146 | One **order** can already continue through partial paths and new searches. It has no fixed 35- or 43-block travel ceiling. `ChaseWalk.java:102–129,155–192`, `OrderProgress.java:321–329`, `StuckLadder.java:455–484,589–612`. |
| 149 | `DefaultRandomPos.getPosTowards` takes a world-space target position. Passing a heading vector directly is wrong. Its angular constraint applies to candidate generation, and it can still return null or lead to a backwards detour. Minecraft `DefaultRandomPos.java:17–28,45–52`, `RandomPos.java:25–42,114–130`. |
| 150 | A target movement greater than two blocks triggers the library's normal replan only while a path exists. The dinosaur adds pathless and near-prey cases. A new target within one block of the preceding goal can retain the order. A refused search can retain the old path. `ChaseWalk.java:118–129,155–169`, `OrderProgress.java:184–215`, `FenceAwareNavigation.java:409–416`, SBL `MoveToWalkTarget:223–243`. |
| 151 | `YoungGuard.mayStrollTo` installs journey limits and returns true. It does not itself enforce the hatchling home boundary. `YoungGuard.java:209–223`, `DinoMoveControl.java:737–741`. |
| 153 | A deadline for walking does not replace the stand after walking. The existing `stayFor` combines overlapping holds by taking their maximum. Calling `mayStroll` as well can introduce another random pause. `Linger.java:37–51,63–75`. |

**The multi-leg idea is feasible in principle, but unnecessary as a starting assumption.** First test whether one suitably chosen destination, existing partial-path continuation and a stroll deadline meet the approved duration. Add another leg only when a worthwhile destination is exhausted before the walk duration.

### Audit 73 — the animal's own block

`01:217` and `04:155–158,293` need a narrower conclusion.

The underlying defect is supported by the code.

- With no running walker, SBL rejects an already-reached target without clearing it. `MoveToWalkTarget:170–180`.
- `ChaseWalk` uses the block-distance test for an ordinary walk and a different reach test for an act. `ChaseWalk.java:87–108`.
- The stuck ladder recognises arrival but ends its order without erasing that memory. `StuckLadder.java:238–240,313–337`.
- The random walk setter requires an absent walk target. SBL `SetRandomMoveTarget:29`.

However, **the target is not universally permanent**. A running walker clears it on stop. Other behaviours can replace it or clear it. Some meals intentionally hold a target that is already reached. `ChaseWalk.java:137–147`, SBL `MoveToWalkTarget:252–266`, `HeldPlace.java:20–29`, `GrazePlant.java:163–174`.

A blanket clear in `isThere` would break those cases. That method is also used as a query by the stuck ladder.

There is a second timing problem. CORE is tried before IDLE. A target created by IDLE can appear after the walker's start check. Fixing only the walker's start check cannot guarantee removal in the creation tick.

The acceptance case needs an owned ordinary walk, a replacement walk, an intentional hold and a target created after the CORE pass. The 200-tick recovery should test recovery from the invalid walk separately from an ordinary completed stroll's approved stand.

## 5. What the four files miss

These are the additions I would require in the task plan.

1. **A precise activity transition contract.** Define when a rung becomes eligible, which activity owns an ongoing approach versus an act, how a finished act hands off a walk, and when the status byte and change reason are captured. The present status can report HUNT while an animal eats or rests because `DinoStatus.java:28–41` checks HUNTING first.

2. **The full ledger contract from BD-33.** Include replacement by the same object, repeated true flags, episode reuse, group children, normal handoff, activity exit, path identity and entity removal. Test both the switch tick and the following tick. The linked requirements are at `Book of Dragons and FAUNA Engine designs.md:5324–5354`.

3. **A decision about continuing versus starting.** REST being forbidden to start while urgent does not itself require a sleeper to wake at 25%. Likewise a new feeder does not automatically cancel a fight. Preserve the distinction when writing the conditions.

4. **A schedule and clock contract.** Specify default dimension clock versus overworld clock, day wrap, saved offset, young nap and longer sleep, shifted animals, data reload, and the precedence of eligible HUNT and FEED. The existing `SleepWindow` uses inclusive starts and exclusive ends at `SleepWindow.java:48–55`.

5. **Complete need-band edge cases.** Include exact equality, zero, invalid config, first load, preserved bar shares, changed maxima and a rule reload with no bar change. Preserve existing hunger and thirst hysteresis independently. The default stress edges are 30 and 50, with hysteresis 10 on each edge. Backlog `5431–5434,5485,5575,5586`.

6. **An explicit debug-byte contract.** Keep the published need and activity IDs, add HERD_TRAVEL 6, define the band encoding, and test unknown unsigned byte 200. Require unique names as well as IDs, mapping coverage and round-trip checks. `DinoActivityTest.java:19–82`, linked design `5383–5388`.

7. **Species capabilities at load time.** Include all seven types, the two Sorna model variants without extra species ladders, the Java allow list, narrowing on reload and omitted-entry logging. The newer Parasaurolophus cornered-defence decision overrides the older one-species design. `SpeciesValidation.java:155–159,1007–1012`, backlog D1238 at `13968`.

8. **Loaded-line semantics.** Preserve leaf attenuation, the mouth's goal exclusion, tall blocks below a ray, and the fence-specific filter. Check a column before reading it. Return the first loaded hit before an unknown suffix. Include chunk-edge, negative-coordinate and reverse-direction tests. `LeafShapes.java:98–120,155–172`, `ActReach.java:252–305`, Minecraft `BlockGetter.java:66–84,112–122`, linked design `5394–5414`.

9. **Complete gene input rules.** Distinguish numerical gene percentage, clone stat multiplier, special-gene origin and abnormal behaviour. An innate hyper-intelligent raptor gets intelligence 8.05 and hunt intelligence shift zero. An edited hyper-intelligent Dilophosaurus gets 3.45 and shift 0.15. The intelligence retry delay divides by the search factor, and remembered spots change at 4 and 7. `feature-specs.md:2261–2267`, linked design `671,757`.

10. **The six configured effects and their actual reload test.** Include warning cooldown, notice range, stress threshold, drowsiness, retreat ratio and agility. Test clamping, zero spread and two consecutive reads immediately after reload. Preserve the changing age and skin-dependent turn-rate base. Linked design `794–801,831–847`.

11. **One server idle selection mechanism.** Specify how SBL's weighted shuffle and the pure eligibility/cooldown rules cooperate. `OneRandomBehaviour:165–172` tries candidates in shuffled order. It does not enforce history, cooldowns or clip ownership automatically. Include zero weights, no eligible acts, one eligible act, interrupted acts and multiple acts sharing a clip.

12. **A server-readable clip manifest or equivalent existing-reader extension.** Use the actual drawn model, approved eligibility, nonempty clips, blend length, hold duration and the Parasaurolophus composite act. Define what clients do on tracking, model change and resource reload. `DinoAnimationLengths.java:67–105`, `ModelClips.java:181–189`, `TwoLegs.java:43–67`.

13. **The approved stroll matrix from `05`.** Preserve the chosen mixtures, timing and distance distinctions. The existing calm interval has a 600-tick limit, while an approved stand can take 1,800 ticks. Do not put those values into `calm_ticks` unchanged. `IdleHabits.java:34`, `SpeciesValidation.java:712–716`.

14. **The complete no-reroll fixture.** Record hidden colours as well as visible layers, genome, stat draws, skin and missing health. Change an effective movement speed and use the same animal for the client resource-reload check. Linked design `5590–5591`, `GenomeEffects.java:208–230`.

15. **The full spin diagnostic.** Accumulate absolute wrapped yaw changes, measure three-dimensional displacement, reset the window off ground, when riding and when ridden, and include the look target and path nodes. Linked design `5418–5424`.

16. **Explicit package boundaries.** F2.3 supplies the ladder, rules, readers, bands and tests. Later packages supply the real flee, detection, stress meter, feeding claims, play, herd coordination, combat and inheritance behaviours. Use test behaviours wherever the backlog requires proving a rule now.

## 6. Proposals that are too large

| Proposal | Simpler way |
|---|---|
| `01:106` — move both complete food searches into new sensors immediately | Preserve the current bounded, phased searches. Extract only enough discovery state to make FEED eligible, retaining the existing failure and retry rules. |
| `01:214–215` — sweep all owners and force their stops | Release the departed activity's owned slots and matching path. Let SBL perform ordinary lifecycle stopping, with ownership-safe stop methods. Avoid double stopping group children. |
| `01:220` — maintain a logged-species set across animal construction | Filter and report omissions once while loading each species. |
| `01:274` — remove the dead memory registrations | Leave the registered IDs alone unless separately authorised. Their registry expressly identifies them as save-data contracts at `MemoryModuleTypeInit.java:19`. |
| `02:53` — add another general per-tick need checker | Update through existing bar-change, load and reload paths, with one shared band transition function. |
| `02:88,271` — introduce another flat record for one look flag | Use the existing flattened `Senses` record. It currently contains four fields. `SpeciesData.java:796–825`. |
| `02:273` — fix unrelated stale documentation in passing | Record those findings separately. They are outside F2.3's implementation work. |
| `03:103` — duplicate every numerical percentage automatically | Retain the unvaried inputs actually required by the approved readers, using the existing factor-build boundary. Preserve the existing reload generation. |
| `03:105,234` — replace all tuning state with repeated calculations | Reuse `RuleReloads` and the existing cache pattern. Keep one small immutable set of the required factors and offsets with a generation check. This meets the first-read requirement without a second reload framework. |
| `04:148–153` — build a general chained-route system | Start with a timed stroll using existing orders and partial paths. Add bounded continuation only where the approved lengths require it. |
| `04:289–290` — replace the entire client rhythm and remove its projection at once | Move authoritative choices and timing to the server. Retain the existing rendering, model filtering and transition machinery until its replacement is proven. |
| `04:280–284` — reconsider substitute sitting motions or import newer external art | Keep unavailable and unapproved acts out. Use the shipped eligible clips and leave art imports with their owning package. |

These recommendations follow `docs/java-best-practices.md:103–115,246–261,304–326,335–342`, particularly ownership, tick-path allocation, running-condition checks, package boundaries and avoiding speculative abstractions.

## 7. Decisions still needing the lead

The walk and stand choices in `05` settle much of `04`. I would retain only the player-visible questions that remain genuinely unresolved.

- How should urgent hunger or thirst interact with exhaustion and water-tired recovery?
- When food, water and prey are simultaneously available, which conditions make HUNT eligible?
- What are the baby nap and longer-night values, and how do small nocturnal edits move the window edges?
- How do the approved stand times interact with calm intervals and the three-acts-in-two-minutes acceptance?
- Does the 200-tick replacement-target requirement apply only to recovery from an invalid walk?
- How should the older three-day loneliness decision reconcile with the newer UNEASY-band rule?
- Which present but unapproved idle clips may enter the server pool, if any?

The task plan can identify those as decision points without inventing answers.

**May a task plan be written from these files once the corrections are in? Yes.**