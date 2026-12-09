# Body, movement, riding and rendering — system decisions

[Decision index](#a-decisions) · [Engineering improvements](#b-improvements) · [Systems the paper missed](#c-systems-the-paper-does-not-carry) · [Ledger reconciliation](#part-3-checks)

## Part 1. Systems

The 774 rows resolve to 186 systems and 26 lead decisions. For the two omissions that prompted the review, start with [reference mass](#s3), [resting waterline](#s8) and [carrying capacity](#s9). L3 already names the mass gate and [paired grasp](#s68). It leaves [loaded movement](#s10), [physical suspension](#s73) and [the visible grip](#s75) unspecified.

The row numbers refer to the [body mechanics ledger](13b_ledger_body.md). Each row has one home. “In the paper today” credits a verdict, ruling or designed subset only for the job it actually addresses. A general mention of flight, for example, does not specify a wind or stall model. “Already in the plan” means the dinosaur-game behaviour recommended in the ledger is covered. Where the source uses different tuning, the block names the adopted rule. “New” in Part 3 means the recommended detail still needs a disposition, including where the recommendation here is to decline or defer it.

Status follows the [milestone roadmap](../../docs/project-plan.md), [feature specifications](../../docs/plan/feature-specs.md), [engineering backlog](../../docs/plan/engineering-backlog.md), [species data reference](../../docs/species-data-reference.md) and [art list](../../docs/plan/art-list.md). Built names a verified class and the job already performed. Planned includes approved December 8 changes even when the older package wording is pending. D1–D13 prefixed by “design” refer to the [comparison designs](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20designs.md). P, B, I, C, L and numbered sections refer to the [decision paper](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20for%20the%20plan.md). Costs below are operation counts or bounds for a 100-animal park, not measured frame times.

<a id="s1"></a>

### S1. Shared physics coefficients, validation and distribution

- Rows: 1, 2, 5, 6 (4 rows).
- What it is: A host supplies one physics sheet per namespace for all its species. An unknown non-comment key or missing mandatory coefficient rejects the sheet, and a failed reload retains the last valid version. Raw host physics and grip data are distributed for clients to reparse after reload. Omitted mass, lift, load drag and wind default to 0, 0, 1 and 1. Sources: `PhysicsSheet.java:155`, `SpeciesAssets.java:80`, `PhysicsSheetLoader.java:47`, `PhysicsSheet.java:746`, `LibraryDataSets.java:46`, `GripRules.java:116`.
- In the paper today: verdict rows: Data · What happens to a bad species file?
- What Nublar has for the same job: Built in SpeciesReloadListener:80 and SpeciesData:45 (M0.B00, species-data reference, Keys). A registered species gets one validated record, a named error and a checked built-in fallback.
- Verdict on merit: **Nublar better**. A named error and a validated fallback let a pack author locate the bad species file while the rest of the paddock stays usable.
- Ruling in the way: none. Keep species-level validation and fail a bad reload before exposing any partial update.
- Proposals:
  - a. **Already in the plan** — M0.B00 and the species-data reference reject invalid keys and values. Nublar falls back to a validated built-in file, while FAUNA retains its last valid sheet.
  - b. **Improve** — Use one generation for each species-data reload and replace derived movement lookups once before clients receive the resolved values. Package: M0.B00. At 100 animals: One replacement per changed species, zero per-animal polling.
  - c. **Decision** — Should terrain movement, buoyancy and load read a separate physics sheet shared by every species? Today: M0.B00 supplies a validated record per species. There is no namespace-wide physics file. Options: Keep species fields with common defaults, or introduce a separately required sheet and synchronize its revision. Recommendation: Keep validated species fields and common defaults until two hosts need genuinely different physics. One pack error should not change every animal in the park. Package: M0.B00/F2.1.
- Cost and risk: One scan of configured coefficients per reload, up to 100 cached profiles invalidated. Clients need resolved values once, no duplicate saved physics sheet or client-authored coefficients.

<a id="s2"></a>

### S2. Species variants and safe profile fallback

- Rows: 3, 4 (2 rows).
- What it is: Species records reload into a lookup indexed by species, separately from the namespace physics sheet. Invalid variant data falls back to the base species profile, with successfully resolved overlays cached. Sources: `SpeciesGameplayLoader.java:28`, `SpeciesGameplayRegistry.java:16`, `VariantGameplay.java:23`, `VariantGameplay.java:44`.
- In the paper today: verdict row: What happens to a bad species file?
- What Nublar has for the same job: Built in SpeciesReloadListener:80 and SpeciesData:45 (M0.B00, species-data reference, Keys). A registered species gets one validated record, a named error and a checked built-in fallback.
- Verdict on merit: **Theirs better**. A broken variant should leave its species usable and tell a pack author which data to repair.
- Ruling in the way: none. Keep the base species usable when a cosmetic override has an error.
- Proposals:
  - a. **Already in the plan** — M0.B00 and the species-data reference already provide a validated species record indexed by registered type. The look.variants key is planned in F2.2. Caching failure of a variant is separate.
  - b. **Improve** — Cache each resolved cosmetic variant for one reload generation and fall back to the validated base appearance with a named error if the override is broken. Package: M0.B00. At 100 animals: One lookup per variant load and zero per-animal polling.
- Cost and risk: Cache by species and generation on reload. A herd of 100 can share one resolved variant. Clients receive appearance changes only and may never supply their own physical stats.

<a id="s3"></a>

### S3. Weight classes and reference mass

- Rows: 7, 13 (2 rows).
- What it is: Five weight classes select independent coefficients in feather/light/medium/heavy/titanic order. Reference masses 10/60/900/2,400/8,000 give each class a load-bearing body mass in game units. Sources: `FaunaWeightClass.java:3`, `fauna/physics.json:weight_classes`, `GripRules.java:50`.
- In the paper today: verdict row: Stats (weight as a stat input) · L3 (mass limit only).
- What Nublar has for the same job: Nothing specified for this job. F2.1 records adult height and young size ratios; §2 Stats mentions FAUNA weight, but Nublar has no physical mass unit.
- Verdict on merit: **Gap (Nublar has nothing for it)**. One mass measured at adult size could serve knockback, buoyancy and prey handling across species.
- Ruling in the way: none. Decide the unit once, before knockback or carrying assigns a different mass to the same animal.
- Proposals:
  - a. **Decision** — Should each species have a reference adult mass? Today: F2.1 records adult height and size ratios. Options: Use height alone, five shared mass classes, or an optional positive adult mass per species. Recommendation: Use the species mass, with explicit game units, so a hatchling and an adult can share one rule. Package: F2.1.
- Cost and risk: One mass lookup per participant when a physical interaction occurs, at most 100 cached values per herd. Save species and growth, derive mass server-side, and send no independent client mass.

<a id="s4"></a>

### S4. Gravity in unpowered flight

- Rows: 8 (1 row).
- What it is: Class gravity subtracts .03/.05/.08/.11/.14 blocks per tick of vertical speed during ballistic flight. The subtraction is per ballistic tick and depends on weight rather than the direction the body faces. Sources: `FlightEngine.java:371`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no pterosaur ballistic gravity value. Ground-body acceleration has its own D525 rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An explicit ballistic gravity value lets the flight designer test a fall or failed takeoff at the animal’s actual size.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this with the first unpowered fall and its clip.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the class-gravity span of 0.03–0.14 per tick against the actual flyer before introducing a class field.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s5"></a>

### S5. Heading and velocity inertia

- Rows: 9 (1 row).
- What it is: Class inertia .6/.8/1/1.4/2 slows the response to a new velocity or heading. The class factor changes how quickly a body can respond to a new motor target. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5/D525 already scales the ramp by body size (6–30 ticks from rest) and D346 slows the turn at low speed.
- Verdict on merit: **Nublar better**. The keeper can see a bigger body take longer to accelerate without adding a second inertia multiplier to every species.
- Ruling in the way: D346/D525 tie turning and ground acceleration to gait and body size. Keep the species ramps. A second terrestrial inertia coefficient would obscure the tested stopping times.
- Proposals:
  - a. **Already in the plan** — D525/F2.5 part A already produces the terrestrial response to body size. Use the per-species acceleration time and the two-thirds braking time in backlog lines 5117–5121.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s6"></a>

### S6. Maximum health and defensive attributes

- Rows: 10, 34–36 (4 rows).
- What it is: Class health multipliers .25/.5/1.2/1.5/1.8 apply before rounding maximum health. CON scales maximum health from 70 to 130 before class scaling, rounded to even HP with minimum 2. CON scales armour from 1 to 18 points. Constitution also sets armour toughness from zero to eight. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`, `fauna/physics.json:stats.health`, `fauna/physics.json:stats.armor`, `fauna/physics.json:stats.toughness`.
- In the paper today: verdict row: Stats · I3 · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485.
- Verdict on merit: **Nublar better**. A species value and visible gene edit tell the keeper why a clone is durable without coupling armour to its food bill.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep the named effects because a keeper can trace the outcome of an edit.
- Proposals:
  - a. **Already in the plan** — F2.1 species cards and the stats reference specify maximum health and armour. D485 scales young health with growth.
  - b. **Not for Nublar** — Do not add a universal constitution multiplier for toughness and hit points above the species card. It obscures what each edited gene changed.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s7"></a>

### S7. Weight-scaled travel speed

- Rows: 11 (1 row).
- What it is: Class speed multipliers 1.15/1.05/1/.85/.7 affect all three travel speeds. The same class multiplier applies to ground, air and water after their independent base speeds are chosen. Sources: `FaunaStatSheet.java:99`, `fauna/physics.json:weight_classes`.
- In the paper today: nothing.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485. F2.1 has separate speed values on the species cards.
- Verdict on merit: **Nublar better**. A general weight penalty would slow a large marine hunter for the same reason as a heavy walker even when their gaits differ.
- Ruling in the way: none. Preserve independent species speeds for the media they actually use.
- Proposals:
  - a. **Not for Nublar** — Retain per-species speeds. Do not apply an extra multiplier across all three media.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s8"></a>

### S8. Float line and buoyancy

- Rows: 12, 170–172 (4 rows).
- What it is: Float lines .40/.45/.50/.60/.65 set equilibrium immersion as a share of body height. Immersion h below float line f gives lift .08h/f, above it .08 × [1 + lift × (h−f)/(1−f) × (1−duck suppression)], before subtracting .08 gravity. Vertical retention at equilibrium is exp(−2 × .8 × sqrt(.08/(max(.05,f) × max(.1,height)))), fades toward 1 at either extreme and output clamps to ±.8. The surface band extends another 0.15 body heights above the equilibrium threshold. Sources: `WaterEngine.java:150`, `fauna/physics.json:weight_classes`, `WaterEngine.java:300`, `WaterEngine.java:316`, `WaterEngine.java:67`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The 0.55 transition depth decides when to swim. It does not set each body's equilibrium immersion.
- Verdict on merit: **Theirs better**. A tunable equilibrium and damped vertical velocity would keep a swimming dinosaur from bouncing at rest.
- Ruling in the way: none. Keep the approved bank thresholds and tune the equilibrium only after the animal is afloat.
- Proposals:
  - a. **Already in the plan** — D382/F2.0 already require a land dinosaur to float at the surface without the vanilla jump-bob. Neither a species waterline nor this damping formula is decided.
  - b. **Decision** — Should each surface swimmer have its own resting waterline? Today: D382 selects wading by body-relative depth, with a long-neck exception for Brachiosaurus, and prohibits vanilla bobbing. Options: Use one equilibrium for everyone or an optional species fraction with damping. Recommendation: Use a 0.50 default, tune within 0.40–0.65 and damp toward it so snouts remain clear. Package: F2.1.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s9"></a>

### S9. Carrying capacity and target mass

- Rows: 14, 303–307 (6 rows).
- What it is: Lift factors 0/0/1.2/1/1 distinguish carrying strength from body mass. Living FAUNA bodies with positive class mass scale it by (current height/registered height)³. Carrying capacity equals holder mass times class lift, giving 1,080 for medium and 2,400 for heavy at reference height, and zero for feather and light. Unlisted targets use width squared times height times density 150, after species and tag overrides. Sources: `GripRules.java:83`, `fauna/physics.json:weight_classes`, `GripRules.java:45`, `GripRules.java:50`, `GripComponent.java:411`.
- In the paper today: L3.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. A weighed size limit can stop an adult predator lifting an implausibly large animal while allowing the same species as a juvenile.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep this with predation so eligibility and the visible grasp can be tested together.
- Proposals:
  - a. **Later** — D532 prey handling. Use L3 for reach and the mass gate. Compare cubic juvenile scaling and density 150 as a fallback for unlisted bodies.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s10"></a>

### S10. Encumbrance during travel

- Rows: 15, 309–317 (10 rows).
- What it is: Load-drag exponents default to 1 and all five classes ship at 1. Air and water speed scale as (1+load) to the power −max(0,load drag), while this calculation leaves ground pace intact. The loaded stall-speed threshold rises by √(1 + load). The load ratio also changes agility, inertia, gravity, climb, dive and the stiffness of the hanging joint. Sources: `PhysicsSheet.java:705`, `fauna/physics.json:weight_classes`, `FaunaStatSheet.java:140`, `GripHang.java:68`, `PhysicsSheet.java:709`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. D532/L3 give prey a reach and mass gate. There is no rule for how that load changes the carrier’s motion.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A heavy catch should change how quickly a predator can turn or swim home.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Defer the load curve until players can see prey being carried.
- Proposals:
  - a. **Later** — D532 prey handling. Trial speed divided by 1 + load on swimmers and a matching turn penalty. Check zero, half and full capacity.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s11"></a>

### S11. Physical wind, drift and energy

- Rows: 16, 145–151 (8 rows).
- What it is: Wind exposure multipliers 1/.85/.7/.55/.4 make heavy animals drift less. Crosswind hold cancels .8 of lateral drift and the previous step’s carry is removed before adding the next. Tailwind scales acceleration expenditure by clamp(1 − .8 × along-wind,.4,2). Wind can also bleed throttle, affect launch speed and fall back to still air when the integration is unavailable. Sources: `FlightEngine.java:117`, `fauna/physics.json:weight_classes`, `FlightEngine.java:292`, `FlightEngine.java:184`, `TakeoffTransition.java:53`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no wind or ridge-lift rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A tailwind changing drift and energy makes a flyer choose different routes in the same enclosure.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the clip gate and test wind only after still-air flight works.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the 0.8 lateral cancellation and weight-dependent exposure on one independently flying species. Fall back to still air without an external provider.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s12"></a>

### S12. Species flight forms

- Rows: 17–25 (9 rows).
- What it is: Five flight forms select shared aerodynamics independently of weight, with neutral multipliers when no form is available. Form sets a stall-speed share of .35/.2/.25/.1/0, where zero disables the low-speed stall test. Form dive ceilings use the global 1.85 or an override of 2.1/2.1/2.2/2.2 times flight speed. Forms independently scale top speed, agility, climb and dive energy, self-levelling and bank-to-yaw coupling. Sources: `FaunaBodyPlan.java:3`, `PhysicsSheet.java:645`, `fauna/physics.json:body_plans`, `FlightEngine.java:261`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. No form table is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A flight form makes several flyers feel different, but the first park flyer needs only one tested profile.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the art gate and defer the multi-form table until a second flyer needs it.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Retain one form, measuring stall and dive speed against cruise. Compare the 0–0.35 stall fractions.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s13"></a>

### S13. Deriving individual statistics from inherited aptitudes

- Rows: 26–32 (7 rows).
- What it is: Two alleles per aptitude yield round(100 × (10 − mean dominance)/9), with missing ranks treated as 5. Each named derived stat linearly interpolates its low and high endpoints across a clamped aptitude. Recomputing stats preserves the animal’s current health fraction. The game clamps injured scores, validates stat names and rebuilds the result instead of saving a second set of statistics. Sources: `FaunaStatResolver.java:27`, `PrimaryAttribute.java:3`, `StatCurve.java:14`, `StatDerivationTable.java:20`, `FaunaStatSheet.java:182`, `StatsComponent.java:49`, `StatsComponent.java:37`.
- In the paper today: verdict rows: Stats · Data · I3 · I8 · P25 · P26 · designs D4, D5, D10.
- What Nublar has for the same job: Planned in F2.0 with calls from F1.5. Design D5 fixes each approved effect in Java and exposes its limits in configuration. P25 caps unedited clone variation at ±5%. F2.1 backlog lines 3584–3600 and 3811 recalculate from growth and call GenomeEffects when size changes by 0.01 blocks or a stat changes. The growth acceptance case preserves the absolute HP deficit.
- Verdict on merit: **Nublar better**. Explicit effects preserve the link between the chosen edit and the animal the player hatches.
- Ruling in the way: D485 keeps the square-root growth health curve, and I8 protects existing animals against rerolls. Keep both. Resolve what happens to current HP on pure configuration reload separately from growth.
- Proposals:
  - a. **Already in the plan** — Design D5/I3 supply bounded effects and F2.1 lines 3584–3600/3811 derive the sheet from species, genes and growth. I8 preserves a living genome/stat roll on asset updates.
  - b. **Decision** — After a stat-changing reload, should a wounded animal keep its missing HP or its percentage health? Today: The F2.1 growth acceptance case adds the increase in maximum HP to current HP. I8 bars rerolling or free healing on a data update. Options: Preserve missing HP, preserve the health fraction, or keep current HP capped at the new maximum on reload. Recommendation: Keep the growth rule for growth and keep current HP capped for a pure reload. Repeated reloads must never heal a wound. Package: M0.B00/F2.1.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s14"></a>

### S14. Mass-based knockback resistance

- Rows: 33 (1 row).
- What it is: A positive class mass gives knockback resistance clamp((log10(mass)−1)/2.5,0,1), otherwise zero. At mass 10 the resistance is zero and sufficiently heavy animals saturate at full resistance. Sources: `FaunaStatSheet.java:136`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 has size and armour. Neither defines this mass response.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A light hit should move a hatchling more than a full-grown Triceratops.
- Ruling in the way: none. Test both a juvenile and its adult before choosing a knockback curve.
- Proposals:
  - a. **Decision** — Should a grown dinosaur resist shove according to mass? Today: F2.1 defines size and defence with no mass-to-knockback curve. Options: Use vanilla response, per-species resistance, or a clamped mass curve. Recommendation: Trial the capped log curve on hatchlings and adults so large bodies feel heavy without changing damage. Package: F2.1.
- Cost and risk: One clamped scalar per knockback event, zero idle checks across 100 bodies. Clients see normal movement, with no mass packet or client-authored impulse.

<a id="s15"></a>

### S15. Constitution, healing and metabolism

- Rows: 37, 38 (2 rows).
- What it is: CON sets healing per recovery application to .005–.02 of maximum HP. CON reduces the metabolic multiplier from 1 to .4. Sources: `fauna/physics.json:stats.regen`, `fauna/physics.json:stats.metabolism`.
- In the paper today: verdict row: Stats (stat source only).
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485. The species reference defines ticks to heal half a heart, with hunger and thirst handled separately in F2.4.
- Verdict on merit: **Nublar better**. A keeper can tune food intake separately from healing without making a tough animal cheaper to feed.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep gene effects explicit so survival care remains legible.
- Proposals:
  - a. **Not for Nublar** — Keep healing cadence and feeding demand independent in the species data.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s16"></a>

### S16. Speed, acceleration and turning by aptitude

- Rows: 39–44 (6 rows).
- What it is: ATH sets base ground speed from .1 to .25 before gait and weight factors. ATH sets the acceleration coefficient from .02 to .12. AGI sets ground turning from 3.5 to 9.5 degrees/tick before modulation. Flight and swimming have separate speed endpoints and agility is divided by inertia. Sources: `fauna/physics.json:stats.ground_speed`, `fauna/physics.json:stats.acceleration`, `fauna/physics.json:stats.ground_turn`.
- In the paper today: verdict row: Stats · I3 · design D5.
- What Nublar has for the same job: Planned in F2.0 with calls from F1.5. Design D5 fixes each approved effect in Java and exposes its limits in configuration. P25 caps unedited clone variation at ±5%. F2.1 species cards and the species data reference specify stats.speed and movement.walk_speed/run_speed. F2.5/D525 already provides size-scaled acceleration and D346 controls a stepping turn.
- Verdict on merit: **Nublar better**. Independent species speed is legible to a breeder and avoids one athletic edit improving every kind of travel.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep approved gene effects fixed so one edit cannot silently add underwater performance.
- Proposals:
  - a. **Already in the plan** — F2.1 species speeds and D346/F2.5 turn gates already give distinct gaits and bounded ground turning. The donor’s 3.5–9.5° aptitude range is optional tuning.
  - b. **Decision** — Should a gene change turn speed separately from top running speed? Today: D346 ties slow turns to stepping and D525 scales acceleration by size. There is no separate agility edit for turn rate. Options: Keep species turns or add an independently editable turning aptitude. Recommendation: Keep species turns for Beta so a visible speed edit is not confounded with turning and flight agility. Package: F1.5/F2.5.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s17"></a>

### S17. Species melee damage

- Rows: 45 (1 row).
- What it is: PRW sets base melee damage from 4 to 20 points. The attacker's prowess aptitude selects the strike value before delivery to a target. Sources: `fauna/physics.json:stats.melee_damage`.
- In the paper today: verdict row: Stats · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils:331–334 (species-data reference, stats). The species record supplies maximum health, armour, attack and energy. F2.1 plans growth-scaled health under D485.
- Verdict on merit: **Nublar better**. Species strike values and a visible genetic modifier preserve a keeper's ability to compare two hatchlings.
- Ruling in the way: none. Keep one authoritative strike baseline per species before applying approved gene effects.
- Proposals:
  - a. **Already in the plan** — The species reference attack_damage and F2.1 species cards already set base strike strength. D335 places the hit.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s18"></a>

### S18. Inherited breath potency and fuel efficiency

- Rows: 46, 47 (2 rows).
- What it is: POT scales breath output by .6–1.4. POT scales breath expenditure inversely from 1.3 to .7. Sources: `fauna/physics.json:stats.breath_power`, `fauna/physics.json:stats.breath_cost`.
- In the paper today: 3.5 Not taken: breath weapons · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. An inherited breath fuel multiplier is unspecified.
- Verdict on merit: **Nublar better**. Dilophosaurus can telegraph a finite spit without a second genetic currency for every attack.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep breath weapons outside the park because the one natural ranged attack has its own recovery cue.
- Proposals:
  - a. **Not for Nublar** — Leave breath potency out of F1.5. The spitter already has an authored projectile and a readable recovery rule.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s19"></a>

### S19. Stamina, regeneration and persistence

- Rows: 48, 49, 80, 88–91 (7 rows).
- What it is: VIG sets maximum stamina from 40 to 140. Discrete actions require sufficient stamina and inhibit regeneration for 40 ticks after spending. Awake fatigue scales recovery continuously to .3 at full debt, while sleep restores full recovery rate. Spending the last remainder can delay recovery by 200 ticks. current energy and its remaining delay survive reload. Sources: `fauna/physics.json:stats.stamina`, `FaunaStaminaSystem.java:81`, `FaunaStaminaSystem.java:38`, `fauna/mind.json:fatigue.spent_regen`, `FaunaStaminaSystem.java:125`.
- In the paper today: verdict row: Needs · P21 · design D5.
- What Nublar has for the same job: Built in DinoNeedsUtils for the species stamina maximum. F2.4/F2.5 plan D525: below one-third stamina the animal avoids sprinting except to flee, and at zero it walks.
- Verdict on merit: **Nublar better**. The keeper can read one fatigue threshold and still distinguish an animal fleeing for its life from one hunting.
- Ruling in the way: none. Keep D525’s visible exhaustion bands when testing recovery and persistence.
- Proposals:
  - a. **Already in the plan** — F2.1 species stats.energy and D525/F2.4 already supply the maximum pool and its behavioural exhaustion gates.
  - b. **Improve** — Keep the existing species energy maximum authoritative on the server, and retain the remaining regeneration pause and energy across reload, and a rejected action spends zero and cannot restart the pause. Package: F2.4. At 100 animals: Two small values per active dinosaur, at most 100 restorations on load.
  - c. **Decision** — Should awake fatigue reduce stamina recovery continuously? Today: D525 gates behaviour at one-third and zero. Options: Keep the bands or also scale recovery down to 30% at maximum sleep debt. Recommendation: Keep the bands until exhausted herd journeys show prolonged sprinting. A second curve is hard to read. Package: F2.4.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s20"></a>

### S20. Movement capabilities, transitions and persistence

- Rows: 50–56, 58, 78 (9 rows).
- What it is: Species classes install drivers by capability before the first tick, and ten base species include nine flyers and seven rideable bodies. Five requested modes map to four saved transports, and both swim and dive encode aquatic and decode to swim, with diving supplied by a component. A transition starts only if its precondition passes and no other primitive owns the transition slot. A single transition owns the active change. movement cues run after travel and only transport survives ordinary reload. Sources: `DragonBase.java:232`, `FaunaProfile.java:125`, `LocomotionMode.java:12`, `DiveModule.java:6`, `LocomotionOrchestrator.java:99`, `LocomotionTransition.java:3`, `FaunaBase.java:3929`, `WallHitTransition.java:20`.
- In the paper today: verdict rows: Movement · Entity code · I6.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The F2.0 activity map (backlog line 3198) assigns walking, running, sprinting, swimming and jumping to the core. R02d/R02e supply their own locomotion. Transition ownership is unspecified.
- Verdict on merit: **Theirs better**. One owner prevents a bank exit, sleep or fall from issuing contradictory travel commands on the same tick.
- Ruling in the way: none. One owner should finish the change of medium before another can move the body.
- Proposals:
  - a. **Already in the plan** — F2.0 backlog line 3198 and F2.1/R02d/R02e assign travel capabilities only to supported species.
  - b. **Improve** — Use one active transport transition per animal, and resolve an unavailable request to a supported transport before entry, sample contacts after motion and rebuild transient latches on load. Package: F2.1. At 100 animals: One enum, one ownership test per active body and at most 100 resets on load.
  - c. **Decision** — Should permitted travel and skill in that medium be independent? Today: The Beta land species wade and surface-swim under D382. Options: Use medium-specific species speeds or multiply those speeds by another proficiency. Recommendation: Keep a speed per permitted medium. It describes exactly what a keeper sees. Package: F2.1.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s21"></a>

### S21. Hand-off between pilot and AI

- Rows: 57, 66, 79 (3 rows).
- What it is: The server steers an unattended body and local controlling riders predict travel, overriding AI steering requests. A change of driver projects current velocity onto the new facing and signed ground pace survives save/load. Brake and throttle are conditionally saved with flight state, so loading in flight can restore speed demand. Sources: `FaunaBase.java:3159`, `RiderSteeringSource.java:15`, `WalkEngine.java:65`, `WalkEngine.java:270`, `FaunaBase.java:3931`, `FaunaBase.java:3973`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. No prediction or driver hand-off contract exists.
- Verdict on merit: **Gap (Nublar has nothing for it)**. The animal should continue its stride when its rider steps down without accepting speed invented by a client.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep this with the first mount, where it can be checked by two players.
- Proposals:
  - a. **Later** — D487 riding. Project current velocity into the new facing once on hand-off. Persist only server-approved travel demand.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s22"></a>

### S22. Walking, coasting, braking and turning

- Rows: 59–65, 67, 68, 72 (10 rows).
- What it is: The walker uses .6 times ground speed at a walk and twice ground speed at a sprint, additionally scaled by nonnegative AI forward demand. Input of .05 or less coasts toward zero by .016 speed per tick. Yaw demand ignores errors below .5°, saturates at 60°, uses a square-root response with .4 floor and gains up to 1.4× at low speed. The bypassed GroundGait motor is dead in BoD. WalkEngine supplies the active walk, reverse and strafe behaviour. Sources: `WalkEngine.java:136`, `WalkEngine.java:151`, `WalkEngine.java:184`, `GroundGait.java:22`, `LocomotionOrchestrator.java:153`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5 part A, backlog lines 5113–5121, already slows a tight turn and ramps speed by size (D346/D525). Start times are 6/8/20/30 ticks by species and braking takes two-thirds as long.
- Verdict on merit: **Nublar better**. Size-specific acceleration, slowing before a tight turn and a stepping turn give a long dinosaur weight while preserving the species gait.
- Ruling in the way: D525 already specifies size-dependent acceleration and braking. Keep the measured species ramps and reserve a new choice for reverse speed.
- Proposals:
  - a. **Already in the plan** — D525/F2.5 already ramp to target speed, brake, and preserve distinct gait speeds. D346/F2.5 stop, turn and step in tight quarters and use server turn intent. FAUNA’s 0.016 coast and yaw formula are comparison values.
  - b. **Decision** — Should a ground dinosaur be able to walk backwards at a fixed fraction of forward speed? Today: D525 provides species acceleration and braking, and D346 specifies a stepping turn in a confined space. Neither sets reverse speed. Options: Turn then walk forward, or allow a short reverse at no more than one-third forward speed. Recommendation: Use the existing stepping turn for AI. Test capped reverse when a rider needs to back out of a gate. Package: D487 riding.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s23"></a>

### S23. Ground support, steps, drops and hops

- Rows: 69–71, 206, 207, 258 (6 rows).
- What it is: Ordinary ground travel uses world collision and a one-block step height. A hop-capable AI may jump rises up to 2 blocks with .125 slack when the body fits. Ground expansion follows non-full collision tops, distinguishes a step from a hop and limits drops to 4 blocks. Missing centre support costs 2.5. the follower requests a permitted hop close to the obstacle. Sources: `FaunaBase.java:613`, `WalkEngine.java:117`, `FaunaWalkNodeEvaluator.java:73`, `FaunaBase.java:1451`, `FaunaWalkNodeEvaluator.java:53`, `RouteFollower.java:1285`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.1 plans passable body-sized nodes and actual collision-top support under D381.
- Verdict on merit: **Theirs better**. Distinguishing a step, a hop and an unsupported centre avoids routes a long animal cannot physically follow.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the existing search and teach its ground evaluator the same moves the animal can perform.
- Proposals:
  - a. **Improve** — Allow a node step only when its collision-top rise passes the motor's actual step limit (one block on the reference walker), and reject an unsupported centre when no valid foot support remains. Package: F2.1. At 100 animals: Bound the checks to the cells already visited by each budgeted node. No second search.
  - b. **Decision** — Should any Beta species jump a two-block obstacle while routing? Today: F2.5 already has a Brachiosaurus climb a two-block bank without stepping onto a wall or fence. D536 protects enclosures. Options: Use ordinary steps for all, or permit a named species to hop up to two blocks after a full fit test. Recommendation: Keep the existing species-specific step and bank limits, and omit route-triggered jumps over two-block obstacles so fence heights stay predictable. Package: F2.1.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s24"></a>

### S24. Seeking rest, settling and waking

- Rows: 73–77 (5 rows).
- What it is: Positive sleep debt competes with safety, with thresholds around .9–1 awake, .2–.35 in sleep hours and zero while sleeping, and carrying suppresses rest. Rest seeks its bed or pack at pace 1 with tolerance at least 1 or .5, giving up at 300 behavior updates. Commanded sit needs speed at most .05, no passenger and no incapacity, and damage can wake a commanded rest. An exhausted flyer may sleep before landing. a settled animal stops, stashes food and clears its sleeping pose on interruption. Sources: `RestDrive.java:35`, `RestHandoff.java:23`, `Rest.java:24`, `Rest.java:53`, `BodyStance.java:11`, `CommandComponent.java:326`.
- In the paper today: verdict row: Needs.
- What Nublar has for the same job: Planned in F2.4/F2.5. Species sleep windows, fatigue, safety and herd rest decide when an animal lies down. SpeciesData and Dinosaur already read activity windows.
- Verdict on merit: **Nublar better**. The group rest schedule and clear interruption conditions make a resting paddock herd readable.
- Ruling in the way: none. Keep the herd sleep schedule and guarantee that damage or movement clears a commanded rest.
- Proposals:
  - a. **Improve** — End a failed bed approach after at most 300 behaviour updates and clear incompatible requests on motion, injury or boarding so a settled animal stops and an interrupted animal wakes. Package: F2.4/F2.5. At 100 animals: A counter and predicate on each existing rest update, at most 100 checks.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s25"></a>

### S25. Ridden manoeuvre expenditure

- Rows: 81–84 (4 rows).
- What it is: Boost drains .5 stamina per tick in three-dimensional travel. Braking drains .3 stamina per tick in three-dimensional travel. Server-side acceleration under rider control spends .1 stamina per tick times the wind factor in a 3D medium. Rolling with lateral input above 0.1 also costs 0.3 per tick. Sources: `FaunaStaminaSystem.java:16`, `FaunaBase.java:2885`, `FaunaStaminaSystem.java:17`, `FaunaBase.java:2904`, `FaunaStaminaSystem.java:20`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. There is no ridden flying species in D487.
- Verdict on merit: **No dinosaur use**. Aerial rolling and boosting have no rider on the three designated terrestrial dinosaurs.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the three terrestrial mounts because an aerial energy HUD cannot help their keeper.
- Proposals:
  - a. **Not for Nublar** — No aerial roll or acceleration bill for the three ground mounts. Ordinary sprinting already draws from the animal's energy.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s26"></a>

### S26. Action-specific attack expenditure

- Rows: 85–87 (3 rows).
- What it is: A sustained attack stream costs 1.4 times the attack cost coefficient per active tick. A projectile costs 10 times its cost coefficient at release. A secondary ability costs 15 stamina on use. Sources: `FaunaStaminaSystem.java:21`, `FaunaStaminaSystem.java:22`, `FaunaStaminaSystem.java:23`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Built in DinoNeedsUtils for the species stamina maximum. F2.4/F2.5 plan D525: below one-third stamina the animal avoids sprinting except to flee, and at zero it walks. F2.4 gates hunting and sprinting by stamina. No generic continuous-beam budget is planned.
- Verdict on merit: **Nublar better**. A spit and a bite need meaningful recovery, but neither requires a sustainable beam with a per-tick fuel cost.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the spitter's timing and the ordinary hunt energy rule.
- Proposals:
  - a. **Not for Nublar** — Do not introduce shared beam, projectile and secondary-weapon prices to terrestrial dinosaur stamina.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s27"></a>

### S27. Paralysis and input suppression

- Rows: 92 (1 row).
- What it is: Paralysis stops travel and suppresses player movement and jump input. The immobilised rider loses both jump and movement input. Sources: `FaunaBase.java:2885`, `ParalysisInput.java:11`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. P5 provides localized wounds and P12 provides venom blindness, neither immobilizes a keeper.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Complete loss of movement near a predator would remove a player's chance to retreat or wash off spit.
- Ruling in the way: none. Preserve player control during the existing venom and wound effects.
- Proposals:
  - a. **Not for Nublar** — Keep the keeper able to seek cover or water after a venom hit.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s28"></a>

### S28. Wounded body sections disable abilities

- Rows: 93, 94 (2 rows).
- What it is: Six accumulated damage to tail7 disables Night Fury flight for 2,400 ticks, with .01/tick repair before the threshold. Wound damage and timer persist, grounded status syncs and the rider or owner receives a notice. Sources: `DragonBase.java:472`, `fauna/wounds/nightfury.json:limit`, `DragonBase.java:509`, `DragonBase.java:523`.
- In the paper today: P5 · design D7 · verdict row: Can damage to one body section disable one ability, apart from health?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt.
- Verdict on merit: **Same**. A damaged part visibly changing the associated action gives a keeper a reason to inspect the animal.
- Ruling in the way: none. Keep P5’s local consequences and the juvenile exemption.
- Proposals:
  - a. **Already in the plan** — P5/design D7 specify local wound effects and persistence. Use those species effects and their notifications.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s29"></a>

### S29. Protecting a tamed animal from a lethal attack

- Rows: 95, 96 (2 rows).
- What it is: Optional tame collapse starts at ≤15% health and recovery at ≥35%, reusing grounded sleep presentation. Recovery can disable running and flying independently of attacks. Sources: `IncapacitationComponent.java:47`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.sleep`, `CrippledFeature.java:5`, `IncapacitationComponent.java:145`.
- In the paper today: P18 · design D12.
- What Nublar has for the same job: Planned in F2.6 under P18/design D12. An eligible lethal attack on a tame can leave it at one HP under the off-by-default option. Environmental and owner kills still count.
- Verdict on merit: **Nublar better**. A lethal-only rescue keeps ordinary health loss meaningful and avoids granting protection against neglect.
- Ruling in the way: none. Keep the D12 lethal-only trigger so ordinary injury and preventable environmental deaths retain their consequences.
- Proposals:
  - a. **Already in the plan** — P18/design D12 already take the opt-in collapse outcome. The source's 15%/35% triggers are not the adopted trigger.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s30"></a>

### S30. Takeoff and fall recovery

- Rows: 97–101 (5 rows).
- What it is: Takeoff checks four blocks of headroom before granting flight, with a 20-tick launch window and a walking fallback. Ridden takeoff charges 8 stamina before checking the transition, then seeds at least .2 throttle and a 45° nose-up attitude if accepted. Falling more than 6 blocks outside water or climbing can switch to flight with pitch and throttle matched to the fall. Sources: `TakeoffTransition.java:18`, `TakeoffTransition.java:35`, `FaunaBase.java:4564`, `FaunaBase.java:3104`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e backlog lines 7233–7236 already names takeoff tests, landing-spot scan and banking as references.
- Verdict on merit: **Theirs better**. Headroom and a falling recovery path prevent a flyer wasting stamina against its enclosure roof.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep flight gated on visible launch and recovery clips.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Use L2's headroom-before-cost correction. Retain the four-block check and compare six-block fall recovery against cliff launches.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s31"></a>

### S31. Terrain cruise, glide approach and landing flare

- Rows: 102–106 (5 rows).
- What it is: Landing scans down 36 blocks for dry support. A flare enters at most half flight speed, retains .78 horizontal speed each step and caps descent at .6 + .05 × body height. Roam targets 4–8 strides above ground and descends toward 6, with stride max(2,ceil(width)) and no actuator world-height ceiling. A glide planner uses up to 16 bisections. interruption gives airborne control back to the flyer. Sources: `LandTransition.java:19`, `LandTransition.java:52`, `MoveTuning.java:79`, `Roam.java:76`, `LandTransition.java:112`, `Glide.java:12`, `Verbs.java:222`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A visible descent line and flare let a keeper predict where a pterosaur will land.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the sequence for the flight package with terrain-relative animation.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. L2 already carries this. Use the 36-block support scan and 4–8-stride terrain band as tuning references.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s32"></a>

### S32. Powered flight, cruise and glide energy

- Rows: 107–116 (10 rows).
- What it is: Powered flight approaches airspeed × throttle plus strafe/vertical correction, using response × agility × (1 − .1 × bounded throttle) and .97 vertical retention. Cruise holds a target of .8 after a 60-tick hold or a double-forward request. Climbing loses power at .075 and diving gains it at .4 before body modifiers. Excess speed decays, rolls cost throttle and the network quantizes throttle in 0.005 steps. Sources: `FlightEngine.java:292`, `FlightEngine.java:371`, `ThrottleComponent.java:118`, `RiderInputComponent.java:29`, `ThrottleComponent.java:184`, `fauna/physics.json:flight`, `FaunaBase.java:4506`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. Engineering backlog R02e, line 7235, already retains a higher cost for climbing, recovery on descent and full rest before a tired animal flies again. Cruise speed and thrust curves are unspecified.
- Verdict on merit: **Theirs better**. A defined cruise and drive response would make the existing climb and descent energy rule visible in flight.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Test the unridden energy model with the Pteranodon clips before adding manoeuvres.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare powered and gliding speed loss at 0.0028 and 0.0011, with a 0.8 steady cruise target.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s33"></a>

### S33. Autonomous aerial steering and motion signals

- Rows: 117–126 (10 rows).
- What it is: AI supplies no strafe and derives nose demand from vertical/forward demand above .1, capped at ±65°. AI banks opposite heading error ×2 up to 90°, approached at 1.2 × clamp(10 × agility,2,10). Hover is signalled below .05 vertical and .15 forward speed after subtracting wind carry. Rider and AI climb flags have separate entry and exit thresholds, and velocity is filtered for observers. Sources: `FlightGait.java:15`, `FlightEngine.java:244`, `fauna/physics.json:ai_bank`, `FlightTells.java:23`, `FlightGait.java:44`, `FaunaStateEvaluator.java:30`.
- In the paper today: L2 · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. The AI terrain band exists as a reference. Bank and hover cues are unspecified.
- Verdict on merit: **Theirs better**. A bank that anticipates a turn is easier to follow from the viewing platform than a sideways-moving animal.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the AI steering with the authored flyer.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Retain bounded bank and distinct climb entry/exit thresholds. Tune hover under 0.05 vertical and 0.15 forward speed.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s34"></a>

### S34. Predictive aerial obstacle braking

- Rows: 127 (1 row).
- What it is: Dive braking probes the velocity line every .5 block to 40 and cuts speed quadratically to .35 inside 25 blocks. The predictive brake looks along current velocity before the body reaches solid terrain. Sources: `DiveBreakComponent.java:35`, `DiveBreakComponent.java:60`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. No wall response is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A pterosaur needs room to turn before it hits an aviary wall and a way out of a failed approach.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep recovery in flight planning because it needs the actual wingspan and turn radius.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Probe ahead along velocity in half-block intervals and test braking against the measured wingspan and stopping distance.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s35"></a>

### S35. Pilot pitch, bank, stall and ballistic wing folding

- Rows: 128–137, 144 (11 rows).
- What it is: Two-axis steering ignores idle look changes within 15° after 10 air ticks or 30° after 20 ground ticks. Bank causes yaw and pitch drop with gains 25 and 15 and aerodynamic righting returns the body toward level. A rider stalls with pitch ≤−80° below nonzero stall throttle and recovers at pitch ≥45°, and AI clears the stall latch. Folding wings switches to ballistic motion. the optional fin modifier is dead in BoD. Sources: `Attitude2D.java:26`, `FaunaRotationModifiers.java:69`, `fauna/physics.json:attitude`, `FlightEngine.java:222`, `FlightEngine.java:244`, `RollDeadzone.java:13`, `FinComponent.java:22`, `fauna/physics.json:flight.fin_mode`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. R02e plans autonomous flight only. There is no aerial mount specification.
- Verdict on merit: **No dinosaur use**. Pilot roll, stall recovery and folding the wings do not apply to Triceratops, Gallimimus or Brachiosaurus.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the named ground roster. A pterosaur does not need mouse-flight physics to fly itself.
- Proposals:
  - a. **Not for Nublar** — Exclude mouse flight, ballistic pilot controls and dormant fins from ground riding.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s36"></a>

### S36. Recovering after hitting an aviary wall

- Rows: 138–141 (4 rows).
- What it is: A ridden horizontal speed loss ≥.15 tests up/down/both sides at four distances for a clear slip before declaring impact. A true wall hit zeroes throttle, cancels cruise and holds for 8 ticks, capping visual severity at 2.5 without injury or ejection. Strafe beyond ±.5 picks a ±45° outward rebound, back below −.5 chooses straight away and neutral stops. A deliberate push-off restores 0.8 throttle, with a bounded outward rotation. Sources: `FlightEngine.java:84`, `WallHit.java:11`, `WallHitTransition.java:87`, `ControlMessageWallHit.java:25`, `WallHit.java:23`, `WallHitTransition.java:108`, `RideTuning.java:16`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no post-impact state in the L2 reference.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A flying animal needs a way to leave a corner when braking was too late.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the actual aviary collision box and recovery pose.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test the 0.15 speed-loss impact threshold and ±45° outward departures with safe clearance before reapplying thrust.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s37"></a>

### S37. Double-tap aerial dodge

- Rows: 142, 143 (2 rows).
- What it is: A same-side double tap requests a server-validated 6-block dodge over 14 ticks at speed ≥.5, costing 12 stamina with a 10-tick wait. Dodge rolls use 4,500°/s, .35 approach fraction, 40° overshoot, .3 bounce and .5 drift, settling within .4°/3° per second in ≤1/120-s steps. Sources: `RollComponent.java:74`, `RollComponent.java:105`, `RollComponent.java:276`, `fauna/physics.json:ride`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. There is no aerial combat mount under D487.
- Verdict on merit: **No dinosaur use**. A ridden combat barrel roll has no analogue in the movement of a saddled ground dinosaur.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep aerial combat out of the ground-mount package.
- Proposals:
  - a. **Not for Nublar** — The three mounts need controllable turns on land. A six-block aerial sidestep offers none of them a usable move.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s38"></a>

### S38. Terrain-generated ridge lift

- Rows: 152 (1 row).
- What it is: Ridge lift compares loaded terrain 6 blocks apart, stays full within 4 blocks of the ridge and fades across 20 more. The flight motor samples loaded terrain on opposite sides of the animal and gains lift from the resulting gradient. Sources: `FlightEngine.java:139`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 carries terrain-relative altitude but no windward ridge force.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A pterosaur gaining height along a ridge gives an observer a visible reason for its flight line.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep it behind a working still-air flight model, where the extra terrain reads can be measured.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare loaded terrain six blocks apart. Skip the lift entirely if either side would require loading a chunk.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s39"></a>

### S39. Visible wind on the body and wings

- Rows: 153–156 (4 rows).
- What it is: Cosmetic gust lean follows a .05 running mean with .35 pull/.85 damping and yaw/roll/pitch limits 25°/14°/8°. Wind deforms trailing chains with grip .7, swell .6, side .6, up .3, rate 4 and lag .7. Wind ripples membranes at amplitude .045, speed 1.2 and cap 2.5. Sources: `FaunaFlightRotationComponent.java:650`, `fauna/physics.json:wind.lean`, `fauna/physics.json:wind.chains`, `fauna/physics.json:wind.membranes`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. There is no gust deformation rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A small wind response makes ridge lift visible from outside an aviary.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Defer decorative wind until the pterosaur actually responds to gusts.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Try a 0.05 running gust mean on the wing/body pose before adding separate membrane ripple.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s40"></a>

### S40. Wind compatibility and player controls

- Rows: 157, 158 (2 rows).
- What it is: The wind compatibility screen enables wind and adjusts full strength from .1–3 and taper from 0–5. Flight, lean, body sway, membranes and attacks each get an independent 0–2 wind contribution. Sources: `WindCompatScreen.java:16`, `WindCompatScreen.java:23`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. R02e specifies no external wind provider.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Several sliders for an optional weather provider add setup before a keeper can observe any flight.
- Ruling in the way: none. Leave external weather optional until there is a working still-air flight case.
- Proposals:
  - a. **Not for Nublar** — Keep external wind setup out of the first aviary. One species should fly consistently in still air.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s41"></a>

### S41. Wading, entering water and returning to land

- Rows: 159–161, 163, 164 (5 rows).
- What it is: The central fluid column is sampled through ceil(height)+2 cells to derive immersed height as a fraction of the body. A swimmer enters at .8 × class float line and only returns to walking when grounded below .4 × float line. A one-step water-entry transition hands movement to the swim motor. The reverse transition hands control back to the ground motor and the pre-load path can use ordinary water contact. Sources: `WaterDepth.java:15`, `WaterDepth.java:37`, `FaunaBase.java:4305`, `FaunaBase.java:4340`, `WaterEnterTransition.java:8`, `WaterExitTransition.java:8`.
- In the paper today: I6 · I8 (safe pre-load config) · verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact.
- Verdict on merit: **Same**. Separate entry and exit depths stop a dinosaur changing gait every time it crosses one shoreline cell.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep the height-relative threshold because hatchlings need to swim where adults can wade.
- Proposals:
  - a. **Already in the plan** — D382/D383 use height-relative depth and D384 supplies exit travel. I6 already requires a lower, grounded return-to-wade threshold.
  - b. **Improve** — Before species data resolves, use the normal water-contact test for one tick and then reevaluate with the animal's height. Package: F2.1. At 100 animals: At most one deferred comparison per newly loaded animal, or 100 on a herd load.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s42"></a>

### S42. Settling a slow wet flyer

- Rows: 162, 165 (2 rows).
- What it is: Swimming settles a slow wet flyer using the depth under its feet as well as the body column. Dead on the ordinary ridden route: SplashDownTransition changes directly to aquatic in one step while the live rider path changes transport itself. Sources: `FaunaBase.java:4325`, `SplashDownTransition.java:8`, `FaunaBase.java:3218`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no flight-to-floating hand-off rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A tired pterosaur settling on water should not immediately relaunch or get stuck in a half-flying state.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Use the flight and water poses to decide whether the species can actually settle on the water.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test body-depth hand-off at low speed. The separate ridden splash transition is dead on its ordinary route.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s43"></a>

### S43. Skimming and plunging from flight

- Rows: 166, 167 (2 rows).
- What it is: A flyer moving at half airspeed can skim with .05 drag and .3 rebound, blended by immersion and horizontal speed fraction. A fast submerged flyer or server-side ridden body may plunge for up to 30 spent breath ticks with .05 drag and .04 lift defaults. Sources: `FlightEngine.java:292`, `FlightEngine.java:340`, `Plunge.java:10`, `PhysicsSheet.java:493`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e/D484 already calls for a dive splash, while D392 leaves its trigger for the clip-gated design. No skim or plunge rule is set.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A fish-eating pterosaur touching the water briefly can look distinct from a land dinosaur that fell in.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this species-specific so an accidental wet wing does not trigger a hunting dive.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare a skim above half cruise with a plunge only when the body is already submerged.
  - b. **Needs art** — Pteranodon dive splash at the crossing point. The R02e backlog identifies missing splash art. Use the F2.3 ring and splash family.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s44"></a>

### S44. Swimming propulsion, turns and body banking

- Rows: 168, 169, 177–180 (6 rows).
- What it is: Swimming top speed is water stat times SWIM proficiency, with AI sprint demand ×1.5. Aquatic propulsion uses stroke ×2, cap 1.5 and glide bleed .025 with no wind, climb or dive gain. AI swim bank follows opposite yaw step ×3 up to 25°, scaled by speed share and eased .2. Sources: `WaterEngine.java:67`, `SwimSteer.java:9`, `PhysicsSheet.java:812`, `fauna/physics.json:water`, `WaterEngine.java:267`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.1 requires surface travel, but specifies no stroke, drift or bank law.
- Verdict on merit: **Theirs better**. Momentum across the water makes a large swimmer's turn readable and prevents it sliding sideways like a walker.
- Ruling in the way: none. Keep the 90% wading rule and assess sprint pace only after the body actually swims.
- Proposals:
  - a. **Decision** — Should surface swimmers sprint at a higher pace than ordinary swimming? Today: D383 gives wading 90% of land speed. It sets no generic surface-swim sprint multiplier. Options: Use one species water pace, or allow a sprint up to 1.5 times that pace. Recommendation: Use one surface pace for Beta. Evaluate a sprint separately for an aquatic hunter. Package: F2.1/R02d.
  - b. **Later** — R02d Mosasaurus water. Compare a 1.5 stroke cap and a 25° AI bank with the chosen aquatic rig and turn radius.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s45"></a>

### S45. Ducking, diving and surfacing for air

- Rows: 173–176 (4 rows).
- What it is: An ordinary swimmer can duck for 60 submerged ticks per press, then must release sneak to reset. Below .3 of its air budget a diver aims up 70° at full thrust, and non-divers set level pitch and full thrust. A positive species breath budget overrides the host’s 600 ticks, with vanilla capacity before sheet load. Sources: `WaterEngine.java:85`, `WaterEngine.java:93`, `SpeciesGameplayProfile.java:122`, `FaunaBase.java:4354`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. The land-species wade rule has no voluntary dive.
- Verdict on merit: **Theirs better**. An air-breathing marine reptile needs enough reserve to surface even after a chase.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep routine diving exclusive to a species that hunts underwater.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Reserve the last 30% of air for surfacing. Test a 70° ascent from the deepest habitat.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s46"></a>

### S46. Breaching at the water surface

- Rows: 181–183 (3 rows).
- What it is: Dead in BoD: an explicit leap-request latch triggers a surface breach but has no ordinary caller. An AI swimmer sprinting at or above .8 top for 80 surface ticks porpoises at sqrt(.16 × 4) × proficiency upward speed. Rising faster than .25 below the float line on the shallow side can trigger a speed-scaled breach kick, and air retains .98 horizontal speed. Sources: `WaterEngine.java:54`, `WaterEngine.java:121`, `WaterEngine.java:176`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. R02d/D484 already specifies a large splash and ring where the body breaches at speed. The existing jumping clip is a candidate requiring verification, and the breach threshold is open.
- Verdict on merit: **Same**. A speed-gated breach gives park observers a distinct surface event and avoids a jump at every waterline crossing.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Keep the breach with the marine species and verify its candidate jumping clip before commissioning animation.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Test 80 surface ticks at 0.8 top speed and the 0.25 upward threshold. The explicit leap latch is dead in BoD.
  - b. **Needs art** — Large aquatic breach splash and ring. R02d backlog, “Breach splash” identifies missing splash art and a candidate jumping clip to check.
- Cost and risk: Only surface-ready swimmers test breach conditions, at most 100 cheap speed/depth checks per tick. Clients interpolate the leap. The server validates the launch and never saves a queued breach.

<a id="s47"></a>

### S47. Finding and climbing a bank

- Rows: 184, 218 (2 rows).
- What it is: On horizontal contact a swimming body tests clearance .5 block ahead, limits bank lift to its step height and cancels vertical momentum after hauling out. Water exits test the four cardinal banks one block above the swimmer. Sources: `WaterEngine.java:190`, `FaunaNeighborSource.java:527`.
- In the paper today: verdict row: Can a species travel under water? · I6.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. D384 searches a 12 × 4 area with at most six path tests, kicks within 0.6 blocks and abandons an attempt after 600 ticks.
- Verdict on merit: **Same**. An animal that entered a pond needs a physically reachable route out, especially when following a feeder command.
- Ruling in the way: none. Keep the existing bounded climb-out search because it already serves deep paddock ponds.
- Proposals:
  - a. **Already in the plan** — F2.1/D384 already searches a 12 × 4 bank area, tests at most six paths, and kicks within 0.6 blocks of a clear ledge. Use those bounds.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s48"></a>

### S48. Stranded aquatic animal

- Rows: 185, 186 (2 rows).
- What it is: Unused in the ten base species: a stranded water-only animal retains .6 horizontal momentum and scans 17×17×4 for water every 20 ticks. Unused in BoD: a water-only body kicks .18 horizontally and .32 upward every 16 ticks while stranded and trying to move. Sources: `WaterEngine.java:205`, `WaterEngine.java:243`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. There is no rescue or stranded-motion rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A stranded Mosasaurus is a husbandry problem and needs a visible distress signal and a credible return route.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Decide the water-only animal's behaviour in its own package.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Test the dormant 0.18 horizontal kick against a shallow exit and a fully dry enclosure before using it.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s49"></a>

### S49. Wall climbing and ceiling traversal

- Rows: 187–194, 569 (9 rows).
- What it is: Dead: a species can declare climbing but needs all seven climb settings and a finite route cost, and BoD supplies neither and its AI adapter refuses climb edges. Dead: footing probes step .125 block and refine contact with eight bisections, following moving surfaces or crossing discontinuities. Dead in BoD, boost releases wall contact and springs the climber away from the surface. The wall motor, climbing pose and observer frame are unreachable in all ten shipped species. Sources: `PhysicsSheet.java:559`, `MonstrousnightmareEntity.java:40`, `LevelSpace.java:71`, `ClimbEngine.java:380`, `ClimbEngine.java:467`, `ClimbEngine.java:276`, `animation_bindings/monstrous_nightmare.json:rig.drive.ground`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. R02e takes flight and R02d swimming. Neither gives an animal wall adhesion.
- Verdict on merit: **No dinosaur use**. None of the scheduled dinosaurs or marine reptiles can support itself upside down on a wall or ceiling.
- Ruling in the way: none. A bank or step test covers the relevant dinosaur movement without ceiling adhesion.
- Proposals:
  - a. **Not for Nublar** — Exclude wall adhesion and spring-off. A terrestrial dinosaur scrambling over a ledge uses the ground step and bank tests.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s50"></a>

### S50. Searching across land, air and water in one route

- Rows: 195–197, 219–221 (6 rows).
- What it is: A per-body search indexes x/y/z plus medium, joining ground, air and water in one weighted route. Each query captures the mob and region in a cube of radius ceil(navRange)+24 with range at least 64. A completed ground-only search bounds a second mixed-mode search. A goal-aligned landing column and a cost-aware heuristic connect searches. movable decks have their own coordinate frame. Sources: `NavSolver.java:91`, `NavSolver.java:186`, `NavSnapshot.java:21`, `FaunaBase.java:1674`, `NavSolver.java:61`, `NavSolver.java:565`.
- In the paper today: verdict row: Pathfinding · 3.5 Not taken: Path search on worker threads.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Theirs better**. One connected route could solve the return from a cliff or island that ground-only navigation cannot reach.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Re-open multi-medium search only if an R02d or R02e trip fails with bounded hand-offs around an actual obstacle.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test a ground-to-cliff-to-ground trip and compare bounded hand-offs to a joint route before adding a second solver.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s51"></a>

### S51. Species route costs, hazards and medium tolls

- Rows: 198–201, 212, 213, 217, 222, 223, 228, 229, 231 (12 rows).
- What it is: Ground, air, water and climb have independent species prices, and defaults are 1/closed/4/closed and explicit null closes a medium. Fire, lava and spike immunities affect route prices before explicit hazard overrides, where negative prohibits entry. Medium changes add fixed tolls of 8 for takeoff/landing, 4 for water in/out, 6 for splash and 5 for unused climb attachment/detachment. Water urgency and species overrides can change the preferred path. the underscored example profile is not playable. Sources: `SpeciesProfile.java:321`, `NavSnapshot.java:76`, `NavSnapshot.java:61`, `SpeciesGameplayProfile.java:214`, `MoveTuning.java:7`, `NavSolver.java:324`, `fauna/species/_template.json:movement`, `SpeciesProfiles.java:28`.
- In the paper today: verdict row: Pathfinding.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.1/D384 retries water routes with a lower water cost only if the new path reaches the goal. F2.7 Heat resistance lowers path costs near fire, lava and magma independently of the damage reduction.
- Verdict on merit: **Theirs better**. Distinct passability and cost keep an incapable animal out of lava while letting a capable swimmer cross for food.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Retain vanilla search and price its legal edges instead of starting another route engine.
- Proposals:
  - a. **Already in the plan** — D384/F2.1 already price poor water crossings and retry where a need cannot be reached. F2.7 provides heat-gene hazard pricing. The reference species cost table and inter-medium tolls are new.
  - b. **Improve** — Validate every enabled medium price as finite and positive, cache the water-to-ground cost difference per profile, treat a closed medium as impassable and keep demo profiles out of runtime species lookups. Package: F2.1/M0.B00. At 100 animals: One check per configured edge type on reload. Up to one cached cost read per visited node.
  - c. **Decision** — Should changing medium itself carry a route cost? Today: D384 changes water cost for a failed food or hunt route. Options: Use node prices alone or add a fixed entry/exit price. Recommendation: Trial a four-unit water transition toll to discourage repeated bank crossings. Keep explicit hazard vetoes absolute. Package: F2.1.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s52"></a>

### S52. Doors and narrow openings

- Rows: 202, 205, 257 (3 rows).
- What it is: A species can open doors only when its class admits it, as on Speed Stinger. A door allows width ≤.625 block and steering aims off the open panel. Door alignment looks four nodes ahead, begins within 3 blocks and releases 1 block beyond the door. Sources: `SpeedStingerEntity.java:35`, `FaunaWalkNodeEvaluator.java:53`, `BodyFit.java:199`, `FaunaWalkNodeEvaluator.java:142`, `RouteFollower.java:814`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.1 requires a gap that fits the whole animal. D536 governs fence power and type. Neither rule lets a dinosaur operate a closed keeper door.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An intelligent small dinosaur opening keeper doors changes what a safe enclosure means.
- Ruling in the way: D536 makes fence breaches depend on power, fence class and species. Keep enclosure security explicit. Any door opener must be a named species exception.
- Proposals:
  - a. **Decision** — Can a small dinosaur open a keeper door? Today: D536 defines fence breaches. F2.1 requires the body to fit. Options: Treat closed doors as solid, or allow tagged species to operate a door below a width limit. Recommendation: Keep closed doors solid and route around the actual panel of an already open door. Package: F2.1/F3.1 fences.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s53"></a>

### S53. Body fit at path start, goal and intervening cells

- Rows: 203, 204, 251, 252 (4 rows).
- What it is: Ground body-fit rounds width up after .001 slack and height up to at least one cell, centring odd and even footprints differently. Dry and wet clearance are cached separately across the whole footprint, including collision shapes intruding from below. Goal tolerance grows with half the footprint and adds one cell in non-ground modes. Sources: `BodyFit.java:38`, `BodyFit.java:62`, `BodyFit.java:129`, `FaunaNeighborSource.java:203`, `NavSolver.java:223`.
- In the paper today: verdict row: Movement.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes.
- Verdict on merit: **Same**. Growing bodies should be refused a passage as soon as their shoulders or head would collide.
- Ruling in the way: none. Keep the shared clearance test so every creature uses its current size.
- Proposals:
  - a. **Already in the plan** — F2.1 backlog lines 3604–3618 require full movement-box clearance and actual collision shapes, with different wet and dry admission. F2.5 applies the scaled torso width when routing.
  - b. **Improve** — Try the nearest valid start and use half the current footprint as goal tolerance, and cache wet and dry fit separately for one search. Package: F2.1. At 100 animals: One bounded start check and two cache kinds per budgeted search, independent of total herd population.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s54"></a>

### S54. Surface-swimmer path lattice

- Rows: 208 (1 row).
- What it is: Surface swimmers try four cardinal neighbours at elevations 0,+1,−1,+2,−2 with water below and dry headroom. The surface lattice requires the swimmer to fit with water below and air for its head. Sources: `SwimNodeEvaluator.java:41`, `SwimNodeEvaluator.java:84`.
- In the paper today: verdict rows: Movement · Pathfinding · Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.1 backlog lines 3610–3623 requires a traversable body-sized surface path and dry/wadeable shore neighbours. D384 bounds the bank search.
- Verdict on merit: **Theirs better**. Surface paths need dry headroom while an underwater hunter must fit along the entire diagonal segment.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep bank routing on vanilla nodes. Evaluate volumetric paths for the marine species separately.
- Proposals:
  - a. **Already in the plan** — D382–D384 and F2.1 already require traversable surface water and a clear bank exit. The four-neighbour lattice is a reference implementation.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s55"></a>

### S55. Volumetric diver paths

- Rows: 209 (1 row).
- What it is: Diver routes test 26 directions at body stride, sampling every largest-axis block for fit and central water. Intermediate samples must stay in water and leave room for the whole body. Sources: `WaterLattice.java:22`, `BodyFit.java:156`.
- In the paper today: verdict row: Pathfinding (one search spans water) · verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. R02d/D532 already requires paths around or over obstacles with open water overhead and forbids going under arches, platforms and tunnels. Lattice and sampling stride are open.
- Verdict on merit: **Theirs better**. A diagonal shortcut should not take a marine reptile's head through the wall of its tank.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Wait for the marine animal and fit checks at its real body stride.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Compare 26 candidate directions at body stride with intermediate samples, and reject covered columns even if the body fits, as D532 requires.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s56"></a>

### S56. Air corridors, launch and landing edges

- Rows: 210, 211, 214–216, 254, 256 (7 rows).
- What it is: Air routes take 26 directions at max(2,ceil(width)) stride, testing intermediate volumes, and the vanilla fly evaluator supplies a centred start. Takeoff edges require overhead clearance and ledge launches test a clear cardinal departure. A splash edge looks down up to eight blocks for reachable water. Clear air segments can skip search, while pruning retains crests, mode seams and underwater nodes. Sources: `AirLattice.java:39`, `Lattice.java:13`, `FaunaNeighborSource.java:405`, `FaunaNeighborSource.java:548`, `Ribbon.java:154`, `Ribbon.java:203`.
- In the paper today: verdict row: Pathfinding · L2.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A wingspan-sized corridor keeps an entire pterosaur clear of the aviary roof or landing ledge.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for a measured body size before choosing the grid stride.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Use 26 directions with stride at least two blocks, intermediate body checks and an eight-block splash search only where water entry is legal.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s57"></a>

### S57. Remembered dangerous places and route avoidance

- Rows: 224, 225 (2 rows).
- What it is: Up to eight danger locations merge within 3 blocks, fade over 6 blocks and expire across 6,000 ticks. Heard combat adds .03–.15 times heard strength by nervousness, and same-medium route edges pay eight times the strongest local severity. Sources: `Places.java:38`, `Places.java:85`, `Places.java:125`, `NavSolver.java:211`.
- In the paper today: verdict row: Does an animal remember places after an encounter? · design D1.
- What Nublar has for the same job: Planned in F2.0/F2.5. An animal remembers a danger place for one day and one to three meal/water locations by intelligence (paper §2, place-memory row). There is no severity-priced edge field.
- Verdict on merit: **Theirs better**. Avoiding one recently dangerous gate lets a herd respond to repeated attacks without turning its whole paddock into forbidden ground.
- Ruling in the way: none. Keep the one-day place memory separate from any new weighted path penalty.
- Proposals:
  - a. **Decision** — Should a dinosaur temporarily route around the spot where it heard fighting? Today: One danger place lasts one day. P1/P27/design D1 track individual attackers, with no graded edge surcharge. Options: Use the current memory only or keep up to eight fading marks for 6,000 ticks. Recommendation: Trial a mark only after witnessed harm, with a reachable feeder and exit always available. Package: F2.0/F2.5.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s58"></a>

### S58. Choosing a lone hunter's ground approach

- Rows: 226, 227, 230, 238–246 (12 rows).
- What it is: The movement style with highest trait, posture and species score wins, with ×1.08 incumbent bias and zero excluding a style. Cover chooses the best concealed of eight candidate positions. Inside spring range the selector excludes cover, creep and freeze, while airborne selection also excludes hold. Close, arc, flank, withdraw, cover, creep, freeze and hold have distinct targets, speeds and exit conditions. Sources: `MoveStyles.java:136`, `SpeciesProfile.java:375`, `MoveStyles.java:244`, `CoverManeuver.java:16`, `MoveStyles.java:131`.
- In the paper today: P7 · P26 · design D4 · verdict row: Does a lone hunter's approach vary by individual?
- What Nublar has for the same job: Planned in F2.5 part B under P7/design D4. F2.0 supplies the behaviour genes. Editable traits move the sprint distance within 6–14 blocks and bias rear approach and ambush timing. F2.5 part B retains the ambush wait and trait-dependent rear approach under P7/design D4.
- Verdict on merit: **Nublar better**. A visible gene influence on a short list of useful approaches matters more to breeding than eight invisible style weights.
- Ruling in the way: D30 keeps gene effects in Java and exposes approved numeric endpoints. Keep the approved genes and use posture as a condition on the approach.
- Proposals:
  - a. **Already in the plan** — P7/design D4 already take gene-biased close/rear approaches, a 6–14-block sprint threshold and a 600–1,200-tick ambush wait. Retain the approved species gates.
  - b. **Improve** — Mark impossible approaches ineligible before ranking, and keep a stationary hold distinct from cover, and a zero weight must never win. Package: F2.5 part B. At 100 animals: At most eight eligibility checks per lone hunter decision, with no pack member scan.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s59"></a>

### S59. Hearing, sound travel and event classification

- Rows: 232–237 (6 rows).
- What it is: An eye-centred vibration listener admits ordinary events within ceil(24 × hearing factor), with the factor from 1 to 2 before event-specific limits. Sound reaches the listener after max(1,ceil(distance/17)) ticks. The listener classifies combat, construction, movement, feeding and vocal events before handing them to the active mind. Self, dampened, creative and spectator events can be filtered, custom calls have a 40-block event range, and pending vibrations can survive a reload. Sources: `FaunaNoiseListener.java:120`, `SenseTuning.java:63`, `FaunaNoiseListener.java:129`, `NoiseKind.java:35`, `FaunaNoiseListener.java:165`, `FaunaNoiseListener.java:86`.
- In the paper today: P11 · P14 · P23 · I4 · design D10 · verdict row: Is hearing fully specified?
- What Nublar has for the same job: Planned in F2.6. P14/P23 and design D10 set hearing by event, e.g. eating 6 and footsteps 12 blocks. P11 investigates repeated unexplained noise. P11/design D10 require repeated unexplained noise from one place and suspend investigation during flight from a threat, combat, hunting or sleep.
- Verdict on merit: **Nublar better**. Event-specific distance and an identifiable source let a keeper quiet their approach or deliberately draw an animal's attention.
- Ruling in the way: none. Preserve the decided per-event hearing ranges rather than adding a second generic radius.
- Proposals:
  - a. **Already in the plan** — P14/P23/design D10 take per-event ranges, species hearing factors and the adopted source/motion filters. P11 covers the follow-up investigation.
  - b. **Not for Nublar** — Leave delayed sound propagation and saved in-flight sounds out of enclosure hearing. A relog should not restartle the herd.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s60"></a>

### S60. Aerial hunting approaches

- Rows: 247–250 (4 rows).
- What it is: In air a direct close becomes a stoop toward the target. In air an arc becomes an orbit around the subject. In air a withdrawal breaks away and climbs. The remaining flank manoeuvre chooses a lateral offset in the air. Sources: `MoveStyles.java:229`, `StoopManeuver.java:16`, `MoveStyles.java:231`, `OrbitManeuver.java:16`, `MoveStyles.java:235`, `BreakManeuver.java:12`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 covers travel. It does not assign aerial prey manoeuvres.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A fish-eating flyer can circle before a stoop. All four air combat manoeuvres would add little to a park display.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for flight and a prey relationship before retaining a hunting manoeuvre.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Carry the orbit-to-stoop pair from the four behaviours. Test that the flyer can break away with height to recover.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s61"></a>

### S61. Reusing routes and invalidating them after edits

- Rows: 253, 255 (2 rows).
- What it is: Unchanged goals can reuse the remaining route, and deck-local goals within Manhattan distance 1 can reuse it too. Block edits within 8 blocks of remaining nodes or their segments invalidate the affected route. Sources: `RouteFollower.java:497`, `RouteFollower.java:838`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.4 backlog lines 4845–4850 already track chunk edits to wake a failed food/water search. They do not invalidate an active route when the remaining corridor changes.
- Verdict on merit: **Theirs better**. Replacing one fence should invalidate the routes that cross it without waking every animal in the paddock.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Retain route reuse on the game thread where the block edit and path ownership agree.
- Proposals:
  - a. **Improve** — Reuse an unchanged goal, and flag its remaining path when an edit intersects an eight-block corridor, and consume the flag inside the existing path quota. Package: F2.5. At 100 animals: At most two new fallback starts per herd per tick. Index remaining sections to avoid 100 full path scans on each edit.
- Cost and risk: At most two fallback starts per herd/tick. Section-index cost grows with path crossings of the edited area. No client work, saved path or client invalidation authority.

<a id="s62"></a>

### S62. Path workers, cancellation and stale results

- Rows: 259–263 (5 rows).
- What it is: One pending job per follower uses a generation token to drop obsolete starts and reject stale completions. Worker pool size is max(2,floor(cores/2)) with one job per requesting animal. A worker exception yields a null route, indistinguishable from an ordinary failure at delivery. The game thread drains the whole completion queue and each worker has a 4,096-cell cache. Sources: `RouteFollower.java:531`, `AsyncSolver.java:33`, `AsyncSolver.java:13`, `AsyncSolver.java:44`, `WorkerPathTypeCache.java:25`.
- In the paper today: 3.5 Not taken: Path search on worker threads · verdict row: Is there a per-herd cap on new fallback paths each tick?
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Nublar better**. A small herd quota prevents 100 completed searches from freezing one server tick.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the game thread and still discard results belonging to old requests.
- Proposals:
  - a. **Improve** — Give each active path request one generation and discard a completion after the goal, world or owner changes. Package: F2.5. At 100 animals: One integer per requesting dinosaur, at most 100 comparisons on a herd-wide reset.
- Cost and risk: At most one live generation per requester, hence 100 integers for 100 animals. No new workers or client sync. Reject late results after a goal or level change.

<a id="s63"></a>

### S63. Search limits, partial paths and closed-goal diagnosis

- Rows: 264–269 (6 rows).
- What it is: Each pass stops at its 5,000th loop entry before popping, hence at most 4,999 pops including stale entries, possibly across multiple passes per request. A capped ground search can spend 256 further nodes to diagnose whether the destination sits in a closed pocket. A certified closed goal is skipped for 40 ticks within Manhattan distance 4. The solver caps the horizon, distinguishes failure causes and rejects partials under five blocks or chains longer than six. Sources: `NavSolver.java:186`, `NavSolver.java:303`, `RouteFollower.java:1208`.
- In the paper today: verdict row: Pathfinding · I1 · design D2 (failed flee routes only).
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes. F2.4 backlog lines 4843–4848 and its search acceptance case suppress another test of an unreachable diet block for 600 ticks. A generic non-food closed-goal diagnostic is unspecified. Its failed-target ring holds 64 positions, with food/water backoff from 20/40 up to 600 ticks.
- Verdict on merit: **Theirs better**. A known unreachable feeder should stop consuming the herd's path budget until something changes.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep fallback quotas and diagnose failure only inside the shared work allowance.
- Proposals:
  - a. **Already in the plan** — F2.4 bounds reach tests and the search radius, and already caches an unreachable diet position for 600 ticks. That satisfies row 269 for food without shortening it to 40 ticks.
  - b. **Improve** — Record each failure’s expansion count, distance limit and termination reason, charging any 256-node diagnostic to the existing allowance and caching a certified closed non-food goal for 40 ticks alongside the 600-tick food exclusion. Package: F2.5. At 100 animals: At most two admitted herd fallbacks per tick. No additional flood fill for each of 100 animals.
- Cost and risk: At most two admitted fallbacks per herd/tick. A diagnostic pocket fill must draw on the same expansion budget. No client traffic or persisted search state. Reject stale results.

<a id="s64"></a>

### S64. Stuck detection and escape retries

- Rows: 270–273, 284, 285 (6 rows).
- What it is: Less than 2.5 blocks of progress over 80 world ticks permits two replans before declaring failure. A failed landing approach may back up twice, and remaining grounded for 40 air-follower updates abandons the route (about 80–320 world ticks). Each failed route adds .20 to stuck pressure up to 1 and .50 qualifies as cornered. Pressure fades by 0.97 on clean updates. a reused timestamp can immediately re-time out, and pending paths are rebuilt on load. Sources: `RouteFollower.java:1208`, `RouteFollower.java:1248`, `RouteFollower.java:1311`, `FaunaMind.java:1413`, `FaunaMind.java:1431`, `RouteFollower.java:531`, `AsyncSolver.java:33`.
- In the paper today: I1 · P9 · design D2 · verdict row: Is there a per-herd cap on new fallback paths each tick?
- What Nublar has for the same job: Planned in F2.6 and F2.5. P8 uses the herd heading first. I1/P9/design D2 distinguish the D523 windowed failure test from three consecutive failures for the adult Gallimimus. F2.4/D389 abandons a hunt within 200 ticks of the last progress, and F2.5 has a stuck ladder. I1/P9 retain their own escape-failure tests.
- Verdict on merit: **Nublar better**. Counted failures make a cornered Gallimimus defend itself without letting every slow animal attack its keeper.
- Ruling in the way: none. Keep the adult Gallimimus test and the normal stuck recovery on separate counters.
- Proposals:
  - a. **Already in the plan** — P9/I1/design D2 define the failure evidence for a cornered animal. F2.4/D389 checks progress within 200 ticks. The donor’s 80-tick distance test is a comparison.
  - b. **Improve** — Use the existing progress watchdog and live-only path state, clear it on reload and reset the failure timestamp on a resubmit, and show decaying diagnostic pressure separately from D2's failure count. Package: F2.5. At 100 animals: One timestamp and pressure value per active follower and no saved route.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s65"></a>

### S65. Scheduling herd steering and navigation

- Rows: 274, 275 (2 rows).
- What it is: Each mind owns its route, and flock separation, alignment and cohesion alter steering independently of the solver. Thought and route updates run every 2 or 8 ticks beyond max(48,half simulation range), while steering continues every tick and UUID phases slow work. Sources: `FaunaMind.java:117`, `Flock.java:54`, `FaunaTicker.java:92`, `FaunaTicker.java:187`.
- In the paper today: P8 · P20 · I5 · design D2 · design D8 · verdict rows: Optimization · Pathfinding.
- What Nublar has for the same job: Built for herds in HerdMoveControl:76 and ProgressMonitor:11 (F2.5). A herd starts at most two fallback paths a tick, with a 60-tick wait per member. F2.1 plans vanilla body-fit nodes.
- Verdict on merit: **Nublar better**. Shared headings and two herd fallbacks per tick leave more room for 100 animals than one independent search per follower.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the herd quota because distance staggering alone cannot cap simultaneous searches.
- Proposals:
  - a. **Already in the plan** — F2.5 and P20/I5/design D8 already phase herd work. P8/design D2 carry heading alignment.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s66"></a>

### S66. Measuring confinement and choosing a refuge

- Rows: 276–279 (4 rows).
- What it is: A separate single server worker fills a confinement volume in 1,024-cell slices up to 16,384 cells. Exhausting the pocket frontier certifies confinement, and reaching the cap can report free. A trapped animal selects the cell maximizing distance from the feared point plus distance from its current position. A cached pocket is remeasured after relevant edits. hitting the size limit need not mean the pocket was closed. Sources: `PocketQueue.java:12`, `PocketFill.java:37`, `PocketFill.java:74`, `PocketQueue.java:67`, `Pocket.java:148`.
- In the paper today: 3.5 Not taken: Confinement fear and breaking out of a pen · I1 · design D2.
- What Nublar has for the same job: Planned in F2.6 and F2.5. P8 uses the herd heading first. I1/P9/design D2 distinguish the D523 windowed failure test from three consecutive failures for the adult Gallimimus. There is no pen flood fill or scheduled pocket cache.
- Verdict on merit: **Nublar better**. Failed escape routes already identify a cornered animal without allocating a 16,384-cell volume per frightened dinosaur.
- Ruling in the way: The pathfinding comparison report §6 retains the game thread, shared budget and vanilla ground search. Keep the budget and the existing cornered response. Any far-point selection must reuse known reachable cells.
- Proposals:
  - a. **Decision** — When a frightened dinosaur cannot escape, should it move to the farthest reachable place in the pen? Today: I1/P9/design D2 define the no-way-out response. D536 protects fences. Options: Run the existing escape response, or compare already reached endpoints and choose the farthest from the threat. Recommendation: Use the reachable far point only while escape remains active, before any decided stand/guard response. Allocate zero extra flood-fill cells. Package: F2.6/F2.5.
- Cost and risk: One farthest-candidate comparison per already visited endpoint. A 100-animal pen must never start 100 independent fills. No client sync, persisted bitsets or player-set fear scores.

<a id="s67"></a>

### S67. Pen fear and deliberate wall breaking

- Rows: 280–283 (4 rows).
- What it is: A trapped body marks its pocket centre with up to .0004167 danger per elapsed tick, scaled by remaining energy, freedom from hunger and, when owned, one minus bond share. A trapped animal turns on walls when local danger times its fight share reaches an aggression-dependent threshold. Breakout excludes block entities and hardness outside 0–3, then permits soft substrates at medium mass, axe materials above medium and pickaxe materials up to hardness 2 above heavy. Under griefing rules a raging animal can break eligible blocks once every 40 ticks. Sources: `FaunaMind.java:1444`, `Places.java:38`, `FaunaMind.java:1461`, `FaunaTicker.java:247`, `FaunaBase.java:3447`.
- In the paper today: 3.5 Not taken: Confinement fear and breaking out of a pen.
- What Nublar has for the same job: Planned in F2.0 under D536. Animals never attack fences. Species and fence power/type determine whether an animal can break through.
- Verdict on merit: **Nublar better**. An operable security fence lets the player solve park failures by repairing power rather than guessing when a wall will be eaten.
- Ruling in the way: D536 makes fence breaches depend on power, fence class and species. Keep the fence rule because power and fence class are observable park systems.
- Proposals:
  - a. **Not for Nublar** — Keep confinement distress separate from breaking ordinary walls or powered fences.
- Cost and risk: Sharing two fallback starts per herd/tick bounds a 100-member herd. Limit node and block probes inside the same budget. Keep live routes server-side, clear stale results on edits/reload and never trust a client route.

<a id="s68"></a>

### S68. Grasp reach and catch selection

- Rows: 286–297, 308 (13 rows).
- What it is: Six species define paired left/right catching limbs, with per-limb reach of 2.2/2/2/2.17/1.9/1.23 blocks for Nadder, Gronckle, Zippleback, Nightmare, Night Fury and Skrill respectively. A catch requires all grippers to reach the prey at the same instant. Maximum target width is (greatest origin separation + shortest reach) × holder scale. A swept test samples 1–8 instants and ranks legal candidates before detaching the selected animal from its old support. Sources: `GripSpec.java:99`, `animation_bindings/deadly_nadder.json:rig.grip`, `GripReach.java:37`, `GripSpec.java:87`, `GripComponent.java:387`, `GripComponent.java:438`.
- In the paper today: L3.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. Requiring both limbs to reach prevents a predator snatching prey across a fence with an invisible radius.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the reach test with the first visible grasp.
- Proposals:
  - a. **Later** — D532 prey handling. L3 already carries paired reach. Retain the swept 1–8 samples for fast crossings and reject a target wider than the limb spread.
  - b. **Needs art** — Predator grab-contact clip with both participating bodies visible. D516/D532 reserve contact animation for the artist, and the backlog records that no species has the clip.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s69"></a>

### S69. Grip ownership, save and release on invalidation

- Rows: 298–300, 343 (4 rows).
- What it is: Refuse dead, removed, nonpickable or spectating bodies, multipart children, vehicles, own passengers, existing grips, other holders and incapacitated FAUNA bodies. An existing grip releases on removal, death, crossing levels, loss of holder ownership or incapacitation of a FAUNA captive. A saved target UUID and three pull coordinates can reattach a nearby living captive, and deck state and escape input are transient. Sources: `GripComponent.java:387`, `GripComponent.java:379`, `GripComponent.java:1181`, `GripComponent.java:197`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. The candidate has no save or ownership contract.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A captive should never be duplicated, follow a vanished carrier or reappear across dimensions.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the invariant when a real captive is introduced.
- Proposals:
  - a. **Later** — D532 prey handling. Retain one server holder per live target and one saved target UUID. Validate both bodies and world before restoring a link.
- Cost and risk: One eligible holder/link per captive, two checked IDs per restore. Validate the same level and living target before reconnecting. No client can grant a second holder.

<a id="s70"></a>

### S70. Grabbing players and escaping a hold

- Rows: 301, 326–329, 341 (6 rows).
- What it is: Player capture requires the world switch and eligible server PvP, rejects invulnerable targets and normally excludes creative players. More than 20 consecutive out-of-tolerance ticks free the held player. A captured player escapes by a directional sequence of max(3,round((3+2 × class ordinal) × holder scale)) with at most eight queued inputs. A freed player gains 60 ticks of immunity from the same holder, and a held player retains independent head yaw. Sources: `GripComponent.java:387`, `GripComponent.java:411`, `GripComponent.java:525`, `GripComponent.java:477`, `GripComponent.java:503`, `CameraPositionMixin.java:143`, `Grip.java:71`.
- In the paper today: 3.5 Not taken: grabbing players · 3.5 Not taken: bucking minigame.
- What Nublar has for the same job: Nothing specified for this job. F2.6 has no PvP capture or escape game. The unassigned D532 backlog separately mentions a predator carrying a player in its jaws, gated on a D516 artist clip; §3.5 rejects the studied player-grabbing feature.
- Verdict on merit: **Nublar better**. A trapped keeper losing control to a directional minigame is hard to reconcile with a park built around safe observation.
- Ruling in the way: D532/D516 leave a player-in-jaws candidate behind missing contact art, and the paper §3.5 rejects grabbing players. Keep the player escape minigame out even if the lead later considers a scripted carry.
- Proposals:
  - a. **Not for Nublar** — Do not give a predator a player captive, forced camera or escape input sequence.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s71"></a>

### S71. Rescuing a falling owner

- Rows: 302, 330, 344, 345 (4 rows).
- What it is: A designated owner rescue checks a union of recent target boxes expanded 3.5 blocks and uses its own target-specific mass gate. A bond-9 rescue drive predicts the falling owner’s intercept from successive positions, catches them and seeks set-down, and the albino drive omits the gate. Rescue identifies a crouching owner within 256 blocks after a fall of 1.5 blocks if there are 12 blocks of air below, or after 6 blocks of falling, excluding gliding, riding and creative flight. Releasing crouch asks the rescuing carrier to let go. Sources: `GripComponent.java:295`, `GripComponent.java:411`, `RescueDrive.java:12`, `Rescue.java:31`, `FaunaBase.java:3533`.
- In the paper today: 3.5 Not taken: owner rescue.
- What Nublar has for the same job: Nothing specified for this job. The three proposed D487 mounts are terrestrial and F2.6 gives no tame animal a flying rescue duty.
- Verdict on merit: **No dinosaur use**. None of the riding dinosaurs can intercept a falling keeper in midair and carry them to a safe landing.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep falling rescue outside taming. A loyal ground animal cannot perform the manoeuvre.
- Proposals:
  - a. **Not for Nublar** — A keeper falling from a viewing tower needs a safe park structure, not a flying interception.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s72"></a>

### S72. Grabbing movable structures

- Rows: 318–321 (4 rows).
- What it is: Dead acquisition path: the moving-structure candidate finder returns null despite deck tether, structure mass and client box replay support. Dead on normal acquisition, an optional moving-platform hook excludes a held structure from passage collision. Dead on normal acquisition, clients replay the claimed structure’s bounding box while it is held. Acquiring a moving structure is dead in the studied game. Sources: `GripComponent.java:615`, `GripDeckReplay.java:13`, `GripComponent.java:150`, `SableHeldCollisionMixin.java:19`, `GripDeckReplay.java:14`, `GripComponent.java:1142`, `GripComponent.java:674`, `GripComponent.java:716`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F3 park construction has no prey-like movable structure grip.
- Verdict on merit: **No dinosaur use**. A dinosaur lifting a moving deck has no plausible equivalent in prey transport or handling a park animal.
- Ruling in the way: none. Leave movable structures under the building and vehicle systems.
- Proposals:
  - a. **Not for Nublar** — Do not extend a prey link into a mechanism for moving player-built structures.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s73"></a>

### S73. Physical suspension of a carried body

- Rows: 322–325 (4 rows).
- What it is: The holder reels initial separation in by .3 × body scale blocks per tick. A fixed-length hanging load integrates four quarter-tick steps with stiffness rate² and drag 2 × damping × rate, and the ordinary swing uses .26/.75. Held entities are pinned after server and client ticks, losing self-motion, walking animation, collision pushes and fall distance. Forward, backward and sideways swing have separate angle limits and do not depend on a viewing client. Sources: `GripComponent.java:269`, `fauna/physics.json:grip.pull`, `GripHang.java:68`, `GripHang.java:103`, `Grip.java:64`, `HeldEntityMixin.java:39`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. The planned candidate has no suspended-body physics contract.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A caught animal should follow a turn without clipping through the carrier or stretching away from the jaw.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Develop the physical pin with the candidate animal before adding decorative grip smoothing.
- Proposals:
  - a. **Later** — D532 prey handling. Trial four quarter-tick steps and 20°/35°/50° swing bounds only on actual held pairs.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s74"></a>

### S74. Throwing prey and setting it down

- Rows: 331–333 (3 rows).
- What it is: Air release imparts hang velocity plus (hang velocity−carrier velocity) × (fling−1), with fling 2. An eligible thrown body retains .99 horizontal speed for at most 100 airborne ticks. A grounded set-down zeroes release velocity. Sources: `GripComponent.java:870`, `fauna/physics.json:grip.fling`, `Grip.java:19`, `Grip.java:64`.
- In the paper today: L3 (prey-handling candidate · the throw impulse is unspecified).
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate.
- Verdict on merit: **Theirs better**. Setting prey down safely should look and behave differently from flinging it during a kill.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep throw tuning with D532 because an impulse can carry a target across an enclosure.
- Proposals:
  - a. **Later** — D532 prey handling. Use zero speed on a supported set-down and test the 0.99 air-speed retention with a hard maximum release impulse.
  - b. **Needs art** — Predator throw-contact clip, with a distinct release frame. D516/D532 and the unassigned prey-handling backlog record that no species has one.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s75"></a>

### S75. Rendering the grip, held pose and digits

- Rows: 334–340, 342, 603, 628 (10 rows).
- What it is: Rendered hip samples expire after 2 ticks, with two .1 filters and spring integration steps at most .05 tick. A designated reporter may submit a finite stance offset within reach. A held target’s box drives the limb pose and digits curl individually, with grip hang/sweep/trail 60°/70°/30°, tuck .2, bite 1 and curl cap 100°. The displayed hold smooths hip movement, clears the ground and reserves the relevant IK chain. Sources: `DrawnHips.java:42`, `DrawnHips.java:95`, `GripComponent.java:812`, `GripPose.java:54`, `GripSolver.java:93`.
- In the paper today: nothing.
- What Nublar has for the same job: Candidate for later prey handling under D532, not scheduled. L3 records paired reach and a mass limit. F2.0 keeps ordinary hunting and lethal swallowing separate. There is no hanging-pose or attachment replication design.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A single visible hold point makes the difference between prey in a predator's grasp and prey floating beside it.
- Ruling in the way: D532 defers predator grab, shake, carry, throw and aquatic ambush. Keep the link authoritative and wait for a predator with usable holding limbs or jaws.
- Proposals:
  - a. **Later** — D532 prey handling. Compare two-tick render sample freshness. Publish one attachment and reserve just its limb chain.
  - b. **Needs art** — A predator-specific sustained jaw hold and matching suspended prey pose. D516/D532 say no species has an artist-made prey-contact clip.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s76"></a>

### S76. Holding and stashing items in the mouth

- Rows: 346, 665 (2 rows).
- What it is: An item in the mouth saves its stack and optional source UUID and can be stashed with a 20-tick pickup delay. A carried stack follows its carrying bone, per-item rotation and scale compensation, converting model pixel offsets to blocks at 16:1. Sources: `CarryComponent.java:51`, `CarryComponent.java:114`, `CarriedItemLayer.java:67`, `CarrySpec.java:8`.
- In the paper today: 3.5 Not taken: Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- What Nublar has for the same job: Nothing specified for this job. F2.4/F2.3 leave visible mouth debris after feeding, but no persisted stack can be carried away from the feeder.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A carried food item would let a keeper see a predator move food away from a crowded feeder.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Re-open carrying already acquired food only if observed feeder competition justifies it.
- Proposals:
  - a. **Decision** — Should a dinosaur carry a piece of its own food away from the feeder? Today: F2.4 supports eating at food sources and §3.5 excludes stealing and fetch. Options: Keep feeding in place or attach one food stack with a 20-tick pickup delay on release. Recommendation: Keep feeding in place for Beta. Add a single visible mouth item only if crowding at feeders needs it. Package: F2.4.
- Cost and risk: At 100 animals, at most 50 disjoint carrier/prey pairs need active pair work. Use bounded broad-phase candidates. Render grips locally, save validated holder/target identity and reject cross-world, duplicate or unauthorized holds.

<a id="s77"></a>

### S77. Saddling, boarding, seats and safe dismount

- Rows: 347, 348, 350, 352–359 (11 rows).
- What it is: Ordinary boarding needs an empty used hand, no crouch and an empty mount, and consumes a repeat interaction within 20 ticks of courtship success. The chassis admits two players by count but ordinary boarding cannot fill an occupied mount. Dismounting uses smoothed observed pace for the former mount, rejecting displacement samples above 8 blocks. Only the first seat steers. incapacitation ejects passengers and the ordinary controlling-player timeout is unreachable. Sources: `RidingInteractionHandler.java:15`, `FaunaBase.java:5037`, `FaunaBase.java:4946`, `FaunaBase.java:4969`, `FaunaBase.java:2488`, `FaunaBase.java:3010`.
- In the paper today: L1 · verdict row: Server authority.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. An explicit controlling seat, safe exit and owner checks make a mount usable on a multiplayer park path.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep ground mounting later and give only the authorized player control.
- Proposals:
  - a. **Later** — D487 riding. Use L1's seat locator. Define one controlling seat, verify permission on the server and test dismount on a moving mount.
  - b. **Needs art** — Second passenger locator and fitted passenger pose, if a two-seat species is approved. The art list has no second-seat rig.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s78"></a>

### S78. Wild boarding and bucking

- Rows: 349, 447, 537, 557, 575 (5 rows).
- What it is: Wild boarding requires a courtship offer and rejects an animal that is fighting or asleep. Wild-mount QTE overlays show a strain-dependent jiggle of .75 + 2.25 × strain and an assist option, and captive escape uses its own directional overlay. A separate airborne bucking request exists for a rodeo, with most species deleting it. The animal bucks on the ground or in flight, and Nightmare substitutes its own bucking clip. Sources: `FaunaBase.java:3344`, `BuckingQteSkin.java:80`, `BreakFreeQteSkin.java:15`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.air_bucking`, `animation_bindings/monstrous_nightmare.json:clips`.
- In the paper today: 3.5 Not taken: Request ladder, bucking minigame, bond levels.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. Repeated mounted challenges would make earning a side-system mount compete with hatching and raising dinosaurs.
- Ruling in the way: The decision paper §3.5 excludes the request ladder, bucking and bond levels from keeper trust. Keep familiar keeper actions as the taming loop.
- Proposals:
  - a. **Not for Nublar** — Leave out boarding an untamed animal, the bucking test and its ground and aerial stances.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s79"></a>

### S79. Mounted storage and inventory access

- Rows: 351, 372 (2 rows).
- What it is: At bond level 5 a separate chest fits in slot one and unlocks mount storage. G opens mounted inventory except during the taming QTE, and the server checks the sender rides the animal. Sources: `SaddleInteractionHandler.java:16`, `ClientForgeEvents.java:65`, `OpenDragonGUIMessage.java:23`.
- In the paper today: verdict row: Server authority.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 has no pannier capacity or inventory-access rule. D487 leaves the riding design for later.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Shared equipment could help a park keeper carry supplies but makes unauthorized access consequential.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Decide storage alongside the first saddle with server ownership checks.
- Proposals:
  - a. **Decision** — Should a mounted park dinosaur carry keeper supplies? Today: D487 names the mounts and has no inventory rule. Options: Fit a separate store, expose existing equipment only, or leave all supplies on the keeper. Recommendation: Keep storage on the keeper initially. Add panniers only with an owner-only access rule and a clear carrying job. Package: D487 riding.
  - b. **Needs art** — Saddle chest or pannier attachment for the selected mount, if storage is approved. The art list has no mount chest fit.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s80"></a>

### S80. Shoulder perching

- Rows: 360–364, 415, 571 (7 rows).
- What it is: Only a beckoned, dry, grounded owned Terror can shoulder-board an eligible player within 3 + pet width with no passenger, and Hobgobbler disables it. Shoulder support is cached at .75 owner height, lateral offset half the widths’ sum and yaw aligned to the owner. The first perched passenger is backed up every 100 ticks, and login restores it near the owner only if its UUID is absent and logout clears the backup. The perch is hidden in first person and suppresses locomotion. Hobgobbler's matching stance is unused. Sources: `PerchInteractionHandler.java:10`, `TerribleTerrorEntity.java:24`, `ShoulderFooting.java:27`, `FaunaBase.java:1347`, `PerchMemory.java:18`, `PerchMemory.java:42`, `animation_bindings/terrible_terror.json:rig.drive.ground`, `HobgobblerEntity.java:24`.
- In the paper today: 3.5 Not taken: shoulder perching.
- What Nublar has for the same job: Nothing specified for this job. No planned small dinosaur perches on the keeper in F2.6.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A hatchling shoulder perch would be attractive but removes it from paddock care and complicates saving the passenger.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep hatchlings in the enclosure so their care and growth stay observable.
- Proposals:
  - a. **Not for Nublar** — Use hatchling following and proximity. Omit a saved shoulder passenger and first-person visibility exception. A juvenile shoulder-perch pose is absent from the art list and would be needed only if the lead reopens perching.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s81"></a>

### S81. Settling a body on safe support

- Rows: 365 (1 row).
- What it is: A settling helper centres a body on a clear collision top within 1.5 blocks vertically and horizontally. Settling is a placement operation with clearance and support checks, independent of the ride controls. Sources: `FaunaBase.java:1256`.
- In the paper today: nothing.
- What Nublar has for the same job: Built for herd travel in HerdMoveControl:76 (F2.5). It probes the body ahead and caps a steering turn at 10° per tick. F2.1 plans body-aware path nodes. F2.5 part A, backlog line 5124, ends its stuck ladder by snapping to a clear spot even near players. D381 supplies collision-top support.
- Verdict on merit: **Theirs better**. A safe centre on a slab matters for displaced hatchlings as well as for later dismounts.
- Ruling in the way: none. Keep the recovery snap contingent on a still-clear destination.
- Proposals:
  - a. **Already in the plan** — F2.5 part A already requires safe placement as the final stuck-ladder step (backlog line 5124). D381 provides actual block support.
  - b. **Improve** — For that snap, check the full movement box and centre support on the same tick, and if either fails, keep the old position and retry within the existing quota. Package: F2.5. At 100 animals: One bounded fit check per admitted snap, up to 100 only if every member reaches the final rung together.
- Cost and risk: Up to 100 bounded motor or condition updates per tick. Observers interpolate movement. Keep durable health or energy state on the server, rebuild contact state and validate changes of medium or condition.

<a id="s82"></a>

### S82. On-foot animal touch and response

- Rows: 366, 381–385, 512–514 (9 rows).
- What it is: Holding use for 10 ticks begins touch, and releasing stops, while a short tap can replay ordinary interaction. Confirmed touch rotates the local view toward head or eye at rate 8/s. Accepted touch may play a pet sound and four hearts spread .6 blocks, at most once in 100 ticks. Target predicates, reach, stroke, brush and first-person presentation distinguish touch, acceptance and refusal. Sources: `HandHold.java:126`, `HoldMessage.java:28`, `MouseHandlerMixin.java:58`, `HandHold.java:211`, `animation_bindings/templates/dragon.json:events.body.touch.accept`, `animation_bindings/templates/dragon.json:events.body.touch.decline`.
- In the paper today: P13 · design D6 · verdict row: Readable behaviour.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. A keeper can already see refusal and warning feedback, and can keep looking for a safe escape route while interacting.
- Ruling in the way: none. Preserve the keeper’s view and the existing food and ownership interactions.
- Proposals:
  - a. **Already in the plan** — F2.6 specifies a visible warning before escalation. P13/design D6 explain the current response. These carry the warning job without requiring a new touch minigame.
  - b. **Decision** — Should a keeper have to hold use to stroke an animal? Today: F2.6 grants trust for named acts and P13 gives a reason line. There is no ten-tick touch gesture. Options: Use a tap or require ten ticks in reach without forced camera rotation. Recommendation: Keep the tap for routine care. Trial hold-to-brush only for a distinct grooming interaction. Package: F2.6.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s83"></a>

### S83. Mounted controls and binding-aware instructions

- Rows: 367–371, 373, 374, 386 (8 rows).
- What it is: Host-bound controls read current Minecraft mappings and context, consume relevant clicks and allow mouse sensitivity .1–10 with default 1. Ground jump charges a saddled controlled launch, while in 3D jump requests boost and sneak folds wings or sinks underwater. Ground dismount uses one R press while airborne needs a second within 10 ticks, and ordinary sneak dismount is suppressed and the hint uses the current binding. Primary attack and grip use separate controls. the manual resolves actual bindings on four pages. Sources: `RideKeys.java:33`, `KeyContext.java:11`, `FaunaBase.java:5069`, `RideClientEvents.java:230`, `RideClientEvents.java:212`, `MountMessageMixin.java:24`, `RiderManual.java:92`, `RiderManualSpread.java:40`.
- In the paper today: L1 (ground riding).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A keeper needs discoverable controls and a dependable dismount more than a second suite of combat bindings.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the controls scoped to the three ground mounts.
- Proposals:
  - a. **Later** — D487 riding. Show the mapped steer, sprint and dismount inputs. Test one-press ground dismount with remapped keys and suppress flight-only controls.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s84"></a>

### S84. Free look while mounted

- Rows: 375 (1 row).
- What it is: Held right mouse frees the view from steering, constrains pitch to ±89° and releases the requested lock when let go. Looking at an exhibit can leave the animal's steering demand alone. Sources: `MouseHandlerMixin.java:65`, `RideCamera.java:40`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. The seat camera is planned but free-look controls are unspecified.
- Verdict on merit: **Theirs better**. A keeper should be able to inspect a paddock on either side of a moving mount.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Include free look when the first ground mount can be steered and observed independently.
- Proposals:
  - a. **Later** — D487 riding. Hold one mapped free-look input to decouple camera and steering. Restore the prior heading on release without snapping the animal.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s85"></a>

### S85. Target lock, reticle and aim validation

- Rows: 376–380, 413, 445, 446 (8 rows).
- What it is: Z arms or disarms acquisition, selecting the closest aim-axis living target inside 30° and 64 blocks with no block raycast. The server requires the controlling rider, tame mount, bond 6 and range ≤96 to publish a target ID and urge the mount. An accepted target eases the camera to its midpoint over .25 s and levels roll. The server clears invalid targets. a reticle and projected brackets show the accepted aim. Sources: `RideCamera.java:176`, `ClientForgeEvents.java:75`, `LockComponent.java:51`, `fauna/mind.json:social.lock_level`, `RideCamera.java:99`, `RideCamera.java:215`, `RiderHud.java:105`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. No mounted attack lock or reticle is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Free look lets a keeper inspect a paddock from a mount. A combat lock makes a peaceful ride feel like aiming a weapon.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep a camera-only free look with first riding tests and omit aim assistance.
- Proposals:
  - a. **Not for Nublar** — Keep target selection and per-tick aim packets out of terrestrial park riding. A keeper inspecting an exhibit does not need a combat lock.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s86"></a>

### S86. Development flight readout

- Rows: 387 (1 row).
- What it is: Development F4 shows flight/transition instrumentation and F6 shows roost lines. The diagnostic view exposes current transitions to a developer during flight. Sources: `FlightDebugHUD.java:22`, `KeyBindings.java:49`.
- In the paper today: nothing.
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. The stick inspects server behaviour. It has no flight or transition readout.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Seeing why takeoff was refused is useful when a flyer stays grounded in an otherwise adequate aviary.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Bring flight diagnostics in with the bird and its actual state machine.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Show the selected animal's medium, transition and latest failed precondition once per state change.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

<a id="s87"></a>

### S87. Stance cycling and command wheel

- Rows: 388, 389 (2 rows).
- What it is: Sneak-use with the main hand while dismounted sends one stance-cycle request per press when aimed at an eligible owned animal or its part. Unused on the ordinary stance-cycle input, the separate command screen sends an explicit stance or changes its modifier and can close on mouse release. Sources: `CommandWheelInputHandler.java:25`, `CommandWheelScreen.java:218`, `CommandWheelScreen.java:243`.
- In the paper today: P17 · design D11 · 3.5 Not taken: Graded obedience.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box. P17/design D11 arms give/release with empty-hand sneak-use. Plain use switches the choice, and a second sneak-use within 100 ticks confirms. F2.6 keeps order state visible.
- Verdict on merit: **Nublar better**. Conflicting sneak-use commands can make a keeper transfer or release an animal by mistake.
- Ruling in the way: none. Keep the transfer confirmation gesture unambiguous.
- Proposals:
  - a. **Not for Nublar** — Keep the ownership screen and decided orders. The unused stance wheel would duplicate the same input.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s88"></a>

### S88. Flight charging whistle

- Rows: 390, 391 (2 rows).
- What it is: Charging in flight above .8 throttle for 20 ticks starts the Night Fury’s whistle, without a requirement to descend. After the startup counter reaches 60 the whistle loops with pitch rising by .01 to a maximum of 1.8 and ends when the charge condition ceases. Sources: `DragonSoundClientHelper.java:10`, `DragonSoundClientHelper.java:35`.
- In the paper today: 3.5 Not taken: breath weapons (charged attack context only).
- What Nublar has for the same job: Nothing specified for this job. R02e has no mounted charge weapon or speed whistle.
- Verdict on merit: **No dinosaur use**. A charge-weapon whistle has no counterpart on a keeper's three ground mounts or an unridden fishing pterosaur.
- Ruling in the way: none. A speed-triggered weapon whistle has no job on a terrestrial mount.
- Proposals:
  - a. **Not for Nublar** — Use species flight calls for an aviary. Omit a looping weapon-ready tone.
- Cost and risk: Process mounted input only for occupied seats, not all 100 animals. Predict the local view. Persist equipment/owner where needed and check rider, seat, range and target on the server.

<a id="s89"></a>

### S89. Seat camera, perspective and wall clearance

- Rows: 392–399, 416 (9 rows).
- What it is: Mounting saves pre-ride perspective, defaults to rear third person, optionally starts first person or remembers the previous ride preference in process memory, and restores the old view on dismount. Rear distance defaults to 8 blocks adjustable 4–100, scaled by weight 1/1/1/1.5/2 for a 12-block heavy view. Lean shifts the pivot and applies another final positional offset after the wall test, potentially entering solid terrain. First and front views use the seat pivot. all view history is local and the shipped double lean can move the camera through a wall. Sources: `RideClientEvents.java:589`, `ModClientConfig.java:108`, `CameraPositionMixin.java:194`, `fauna/physics.json:weight_classes`, `CameraPositionMixin.java:159`, `RideClientEvents.java:529`, `DragonConfigScreen.java:282`.
- In the paper today: L1 · verdict row: Camera.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A wall-safe, reversible view is essential on a large animal inside a narrow park gate.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the camera work with the first seat so a wall test can use the final pivot.
- Proposals:
  - a. **Later** — D487 riding. L1 carries restoration and zoom. Test the final leaned position once, including first person, front view and the 4–100 zoom range.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s90"></a>

### S90. Mounted follow springs and comfort

- Rows: 400–406 (7 rows).
- What it is: Ordinary lean blends .03 per update, capping side/vertical/forward offset at 1/.8/1 block and tilt at ±12° from roll, pitch and turn rate. Full-orientation camera uses a stable quaternion for barrel-roll flight or climbing independently of the ordinary roll toggle. View changes ease .5 seconds per 90° (adjustable .1–3), minimum .15 s and skip front view. Pitch, lateral roll and loose follow have separate gains, and the optional compatibility path temporarily releases competing camera control. Sources: `CameraLeanData.java:25`, `CameraPositionMixin.java:57`, `FaunaCameraState.java:48`, `ViewSwing.java:31`, `ModClientConfig.java:126`, `ForeignCameras.java:34`, `ForeignCameras.java:132`.
- In the paper today: L1 · verdict row: Camera.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 and the Camera verdict explicitly carry comfort switches. The choice of loose-follow and spring gains remains open.
- Verdict on merit: **Theirs better**. Comfort switches let a player ride a swaying Brachiosaurus without inheriting every movement of its body.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep an immediate stable-camera setting in the first riding package.
- Proposals:
  - a. **Later** — D487 riding. L1 carries comfort controls. Compare 0.5-second view easing per 90° against a zero-motion option.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s91"></a>

### S91. Mounted field of view

- Rows: 407, 408 (2 rows).
- What it is: First-person FOV can offset by −50° to +50°, initially zero. Above .8 throttle a 3D mount eases FOV outward by up to 20% times strength 0–10, normalized by forward/dive cap and clamped to 10°–135°. Sources: `ModClientConfig.java:75`, `RideClientEvents.java:529`.
- In the paper today: L1 (comfort switches only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 names camera comfort but has no speed-effect rule.
- Verdict on merit: **Theirs better**. A mild optional speed cue can communicate gallop, while aircraft buffet on a ground animal obscures the paddock.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep motion effects optional and attached only to a relevant mounted gait.
- Proposals:
  - a. **Later** — D487 riding. Compare zero FOV kick against a small optional gallop cue. Leave the first-person offset under player control.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s92"></a>

### S92. Aerial buffet and camera rattle

- Rows: 409, 410 (2 rows).
- What it is: Air buffet builds across .9–1.85 reference speed and dive 15–60°, at 2.3/3.7 Hz with pitch/yaw/roll amplitudes 1.1/.6/1.4°, rise/fall .25/.5 s. An independent high-frequency rattle adds 11/17.3 Hz vibration with amplitudes .35/.25/.4° and a 0–3 strength control. Sources: `TurbulenceShake.java:19`, `TurbulenceShake.java:46`, `TurbulenceShake.java:69`, `ModClientConfig.java:171`.
- In the paper today: L1 (comfort only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. D487 includes no ridden flyer and L1 carries comfort switches.
- Verdict on merit: **No dinosaur use**. Ground mounts have gait movement, but none has a flight buffet driven by dive speed.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep comfort settings without importing high-frequency aircraft vibration.
- Proposals:
  - a. **Not for Nublar** — Exclude the 11/17.3 Hz rattle and speed-dependent dive buffet from the three ground mounts.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s93"></a>

### S93. Rider speed-line overlay

- Rows: 411, 412 (2 rows).
- What it is: World-space speed lines grow across .7–1.7 speed, rise/fall .3/.6 s, up to 70/s and 120 live for 1.5–1.9 s. Speed lines spawn .5–1.1 seconds of travel ahead and 1.4–7 blocks off axis, with half-width .025, alpha .32 and length clamp(.12 × speed/second,1.5,10) × .7–1.3. Sources: `SpeedLines.java:23`, `SpeedLines.java:59`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 has no speed-line overlay rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Screen streaks could suggest speed, but a galloping keeper needs to see gates and animals near the path.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Keep the first riding camera clear because the three approved mounts stay on land.
- Proposals:
  - a. **Not for Nublar** — Leave world-space speed streaks out of ground riding.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s94"></a>

### S94. On-foot roar shake

- Rows: 414 (1 row).
- What it is: A synced roar within 16 blocks adds random yaw/pitch scaled by distance and class (.05/.1/.5/1/1.5), replacing the previous shake for two unpaused seconds. The effect decays with distance and ends within two seconds. Sources: `SoundClientHelper.java:104`, `CameraShakeUtil.java:15`.
- In the paper today: verdict row: Does a nearby roar shake the camera of a player on foot?
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. D324/D395/D489 distinguish roar shake from grounded footstep shake and give the player an off switch.
- Verdict on merit: **Same**. A local shake conveys size while the off switch lets a motion-sensitive keeper observe the same animal.
- Ruling in the way: none. Preserve both distance falloff and the player’s motion switch.
- Proposals:
  - a. **Already in the plan** — D324/D395/D489 already cover distance, grounded footstep eligibility and the player switch.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s95"></a>

### S95. Live rider pose authoring

- Rows: 417, 438 (2 rows).
- What it is: The non-pausing pose editor orbits at 3 blocks, yaw +90°, pitch 15°, zoom .8–16 and drag .5°/pixel up to ±89°, restoring perspective on close. The mounted /riderpose editor changes channels and springs live and only persists the profile on explicit save. Sources: `PoseView.java:17`, `RiderPoseScreen.java:369`, `RiderPoseCommand.java:31`, `RiderPoser.java:44`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.3 has an animation studio for eligible new clips. D487 has no tool for fitting the player to a mount.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A seat-fitting preview makes it easier to keep the keeper's hands and legs on three very different mounts.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Build the editor only if fitting the first mount actually needs repeated in-world iteration.
- Proposals:
  - a. **Later** — D487 riding. Carry the three-block orbit and live seat and spring controls as a fitting aid for the three seats.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s96"></a>

### S96. Animal portraits and inventory previews

- Rows: 418, 419 (2 rows).
- What it is: The field book renders an offscreen animal portrait then restores the previous projection. The inventory animal preview turns toward the mouse and restores the animal’s rotations after drawing. Sources: `DragonPortrait.java:70`, `DragonPortrait.java:229`, `DragonInventoryScreen.java:45`.
- In the paper today: B1 · B2 · design D9 · L5.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. The guide and roster are planned. Their portrait-render and cache method is open.
- Verdict on merit: **Theirs better**. A portrait helps identify an individual if opening the roster avoids rendering the whole park again.
- Ruling in the way: none. Price the selected preview before putting live portraits on every roster row.
- Proposals:
  - a. **Later** — Tablet. Cache one off-screen portrait for the selected animal. Render the interactive inventory preview only while its page is open.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s97"></a>

### S97. Passenger pose, head limits and handholds

- Rows: 420–425, 434–437 (10 rows).
- What it is: Per-species pose files map seats and bareback overrides to model bones with per-species xyz and rest angles, and nine files serve seven normally rideable species. Mounting blends in over 12 ticks in all nine profiles, with .25 head-follow and 1.5-tick load smoothing versus defaults 10/0/1.5. Named hand holds target species bones, and Nightmare uses head0 at mirrored (.4,.5,.7) offsets and weight 1. A spare non-rideable Stinger profile is unused. clothing inherits the torso pose and first-person hands have a separate grip. Sources: `RiderPoseLoader.java:23`, `RiderPoseProfile.java:30`, `RiderAnimator.java:104`, `rider_poses/nightfury.json:springs`, `rider_poses/monstrous_nightmare.json:hold`, `RiderPoseProfile.java:146`, `SpeedStingerEntity.java:35`, `DragonType.java:47`.
- In the paper today: L1.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred.
- Verdict on merit: **Theirs better**. A species-specific saddle locator and handholds keep the same keeper seated correctly on tall and low-backed mounts.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Leave these fits for the three named animals to avoid clips and locators for the entire roster.
- Proposals:
  - a. **Later** — D487 riding. L1 carries the four clip references. Try a 12-tick mount blend and ±85° head limit on each seat.
  - b. **Needs art** — Fitted keeper riding idle and left/right lean poses for the three D487 saddles, distinct from the species locomotion clips.
- Cost and risk: Only visible occupied seats need bone transforms, even in a 100-animal paddock. Cache rest fits locally. Synchronize seat identity only, and never let a rendered player transform steer the mount.

<a id="s98"></a>

### S98. Passenger inertial response

- Rows: 426–433 (8 rows).
- What it is: Load projects gravity (.08 block/tick² per g) and acceleration into seat axes, filters offset .25 tick and averages bob over 20 ticks. The surge spring responds to forward acceleration ×−16 at 1.4 Hz, damping .45 and limit 18. The bank spring follows sideways gravity ×35 at 1.2 Hz, damping .8 and limit 35. Forward, sideways and vertical load, tuck, bank and grip use separate damped springs reset on stale frame samples. Sources: `RiderLoad.java:40`, `RiderTuning.java:4`, `rider_poses/nightfury.json:springs`.
- In the paper today: L1 (lean reference only).
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. L1 includes lean clips, not an inertial rider solve.
- Verdict on merit: **Theirs better**. Small passenger sway makes a heavy mount's stop visible without requiring a clip for each turn speed.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Evaluate the effect with a fitted saddle before adding six continuous springs.
- Proposals:
  - a. **Later** — D487 riding. Try fore/aft and side sway first using the 0.08 gravity reference. Add heave only if the rider loses seat contact.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s99"></a>

### S99. Mounted health, hunger, stamina and attack HUD

- Rows: 439–444 (6 rows).
- What it is: Riding replaces hearts, armour, food, mount health, XP/level and jump display with post-hotbar mount information. Mount health uses 10 points/icon, half icons, 10 per row, status hearts, 10-tick damage/heal feedback and motion at ≤20%. Stamina displays current/maximum, changes appearance at 50% and pulses at ≤20%. The replacement HUD also displays hunger, attack phase, ability charges and cooldown. Sources: `RiderHud.java:39`, `RideClientEvents.java:365`, `RiderHud.java:64`, `RiderHud.java:118`, `RiderHud.java:269`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned after Beta under D487 for Triceratops, Gallimimus and Brachiosaurus. L1 carries the seat locator, wall-shortened zoom and view restoration. Full riding design is deferred. F2.4 has dinosaur needs. The mounted HUD is unspecified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A keeper needs mount stamina and health on a long journey, but six persistent bars hide the park behind the interface.
- Ruling in the way: D487 puts riding after Beta and names only three ground mounts. Design this for the first ride so the HUD can be tested while steering.
- Proposals:
  - a. **Later** — D487 riding. Show health and stamina when changed. Compare ten-point icons against the normal HUD before taking hunger or attack slots.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s100"></a>

### S100. Movable HUD layout and timed messages

- Rows: 448, 450 (2 rows).
- What it is: The HUD layout editor repositions the strip, pinned rows and rider displays, and settings support toggles, sliders, resets and saved values. A timed styled book strip displays messages and offers a layout preview. Sources: `HudPlacesScreen.java:82`, `ConfigList.java:90`, `BookStrip.java:52`, `StripText.java:34`.
- In the paper today: 3.5 Not taken: Movable screen anchors for the hover box.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box. The hover box stays anchored in the world. The paper allows later vehicle HUD reconsideration.
- Verdict on merit: **Nublar better**. An animal's condition belongs beside the animal. Movable screen panels suit only a persistent vehicle display.
- Ruling in the way: The decision paper §3.5 keeps the hover box anchored in the world. Keep the world anchor for on-foot care and defer HUD positioning to vehicles.
- Proposals:
  - a. **Later** — D487 riding. Consider one movable mounted strip with a reset-to-default action. Keep the world hover box fixed.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s101"></a>

### S101. Compass pins and tracking range

- Rows: 449 (1 row).
- What it is: Pinned targets appear on a compass row with distance and up to six entries on the wire. The message accepts six entries with distances. Sources: `PinnedHud.java:56`, `PinnedPlacesMessage.java:138`.
- In the paper today: L4.
- What Nublar has for the same job: Planned in the tracking-beacon backlog. L4 retains a compass row with distance for the player’s pins. Six is the studied message limit, not a decided Nublar limit.
- Verdict on merit: **Same**. Pins make it practical to find a tagged animal without exposing every animal in the world.
- Ruling in the way: none. Keep the pin list private to the keeper who selected the animals.
- Proposals:
  - a. **Later** — Tracking beacon. Use L4's six-entry reference and show distance only for authorized pins.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s102"></a>

### S102. Renaming an individual from its record

- Rows: 451 (1 row).
- What it is: The individual animal page accepts a typed name with Enter, cancels on Escape and removes the last character on Backspace. The page edits the selected individual's name with confirm, cancel and character deletion. Sources: `DragonPageSpread.java:848`.
- In the paper today: B2 (roster only).
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. The park roster is approved, with no tablet rename operation specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Changing a name from the roster is convenient but could let a keeper rename someone else's animal remotely.
- Ruling in the way: none. Check ownership at confirmation before offering any remote edit.
- Proposals:
  - a. **Later** — Tablet. For one selected individual, require an explicit confirm and server ownership if remote renaming is added.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s103"></a>

### S103. Data-driven field guide reader

- Rows: 452 (1 row).
- What it is: The host book item opens a screen that routes mouse, text and key input to the active spread. The book sends keyboard and pointer input to its active spread instead of handling every species page independently. Sources: `BookOfDragonsClientHelper.java:8`, `BookOfDragonsScreen.java:216`.
- In the paper today: B1 · B2 · L5 · design D9 · 3.5 Not taken: Relationship history page for an owned animal.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds.
- Verdict on merit: **Nublar better**. Observation unlocks and a park roster serve many species, while numeric relationship histories distract from visible husbandry.
- Ruling in the way: none. Use the approved observation criteria wherever a species page is displayed.
- Proposals:
  - a. **Later** — Tablet. Use B1/design D9 and L5 for observed species facts, plus B2 for the separate park roster. Keep one selected page active.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s104"></a>

### S104. Authoring field-guide page layouts

- Rows: 453 (1 row).
- What it is: A gated page editor can drag, resize and scale page slots with a .9 lower scale on text. The tool edits page slots separately from the player's movable HUD anchors. Sources: `BookLayoutEditor.java:164`, `BookLayoutEditor.java:196`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. There is no planned page-layout editor.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A guide can use a fixed page template across species until designers need enough exceptions to justify an editor.
- Ruling in the way: none. Use one tablet template until named species require different layouts.
- Proposals:
  - a. **Not for Nublar** — Use reusable tablet page layouts. A live page-slot editor does not help a keeper identify an animal.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s105"></a>

### S105. Keeper's free-text species notes

- Rows: 454, 455 (2 rows).
- What it is: The notes page accepts editable free text across pages with a configured maximum bounded to 1–100. Species pages route typing into notes for the selected species. Sources: `NotesPad.java:29`, `NotesPad.java:78`, `SpeciesPagesSpread.java:271`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. Observation unlocks fixed facts. The tablet has no editable field notes rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A keeper might want to record a particular herd's behaviour without changing the official species facts.
- Ruling in the way: none. Keep any player-written note private and separate from an earned observation.
- Proposals:
  - a. **Decision** — Should the tablet include written keeper notes? Today: B1/design D9 unlock observations and B2 lists park animals. Options: Use facts only, one private note per observed species, or a multi-page notebook. Recommendation: Offer one private note per observed species only if the tablet has room. Cap it at 512 characters and keep it off shared animal records. Package: Tablet.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s106"></a>

### S106. Individual relationship history page

- Rows: 456 (1 row).
- What it is: The animal relationship page scrolls three lines per wheel step and distinguishes immediate readings from learned relations. The page separates currently observed readings from learned relationships. Sources: `DragonRelationsSpread.java:215`, `DragonRelationsSpread.java:390`.
- In the paper today: B2 · 3.5 Not taken: Relationship history page for an owned animal · design D6.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. §3.5 defers individual history and keeps exact values on the Debug Stick.
- Verdict on merit: **Nublar better**. Short condition and relationship descriptions help a keeper act without displaying every hidden affinity value.
- Ruling in the way: none. Keep exact affinities on the Debug Stick as the paper specifies.
- Proposals:
  - a. **Later** — Tablet. Use B2 and the §3.5 deferral. Show one current relationship description if the roster needs it and keep exact history off the player page.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s107"></a>

### S107. Previewing alternate species appearances

- Rows: 457 (1 row).
- What it is: A client can select an available alternate appearance for one species or all supported species together. The switch can affect one species or all supported species on the local client. Sources: `DragonStylesScreen.java:53`, `DragonStylesScreen.java:88`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in the unassigned tablet backlog (engineering backlog, tablet backlog row, and comparison designs D6/D9). B1 unlocks species facts by observation. B2 covers the park roster, including worst needs and wounds. F2.2 uses individual genetic appearance. The guide unlocks facts through observation.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Comparing observed markings in a guide helps a breeder, but overriding every live animal would hide the result of gene edits.
- Ruling in the way: none. Preserve genetic appearance in the live paddock while previewing observed variants.
- Proposals:
  - a. **Later** — Tablet. Allow a comparison of two observed looks on a guide portrait only. Leave live animal skins tied to their genomes.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s108"></a>

### S108. Rig formats, conversion and retained sockets

- Rows: 458–461, 463 (5 rows).
- What it is: The compiled rig format represents indexed bones, helpers, sockets and embedded clip sources separately from drawable geometry. A fallback converter reads Bedrock bones, pivots, parents, cubes, box/per-face UVs and animation JSON, caching conversion hits and misses. A source rig can remove bones, collapse hierarchy and preserve helper or socket transforms for attachments. The runtime separates drawable mesh/material data from indexed bones and embedded animation sources. Sources: `RigFile.java:19`, `CompiledFiles.java:18`, `BedrockConverter.java:32`, `BedrockFiles.java:36`, `RigCompiler.java:23`, `RigSource.java:6`.
- In the paper today: 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.2/F2.3 use the existing dinosaur rigs and GeckoLib assets. They do not require a second compiled rig format.
- Verdict on merit: **Nublar better**. Preserving existing muzzle and seat locators is useful on every species without making artists maintain two rigs.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep one editable asset route and validate its attachments at conversion time.
- Proposals:
  - a. **Improve** — Compare each declared attachment's transform before and after hierarchy collapse, failing the asset check if any required socket is lost. Package: F2.3 asset import. At 100 animals: One comparison per socket during conversion. Zero runtime cost for 100 dinosaurs.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s109"></a>

### S109. Standalone compiler and rig inspector

- Rows: 462 (1 row).
- What it is: Standalone tooling can inspect, convert and compile species sources, producing warnings and totals independently of gameplay. The tooling reports conversion failures and totals without spawning an animal. Sources: `EngineMain.java:63`, `FaunaCompiler.java:15`.
- In the paper today: 3.5 Not taken: Own animation runtime.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.3 has an offline clip quality and speed-sweep check (backlog F2.3, clip quality checks).
- Verdict on merit: **Nublar better**. An offline validation report helps artists without forcing every dinosaur asset through a second binary format.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep checks on the project's editable model and clip sources.
- Proposals:
  - a. **Already in the plan** — F2.3 clip quality checks and D336 already cover offline validation of the supported assets.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s110"></a>

### S110. Species animation bindings and inheritance

- Rows: 464–469 (6 rows).
- What it is: Species binding data reassigns named animation states to clips, with a host-default fallback and reloadable cache. Bindings can inherit at most eight distinct ancestor templates. Clip aliases map a common request to species-specific names. Containers merge, null removes a binding, parameter substitution preserves types and swim presets derive bone roles from a rig. Sources: `AnimationBindingLoader.java:48`, `AnimationBindingTable.java:11`, `BindingSource.java:26`, `BindingSource.java:357`, `animation_bindings/monstrous_nightmare.json:clips`, `BindingSource.java:270`, `BindingSource.java:406`.
- In the paper today: verdict row: Can a pack rebind animation states to clips? · verdict row: Data.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. F2.0 rejects a missing or cross-species clip. F2.3 already permits fixing a mismatched bone-channel name. A species action alias at runtime is a different rule.
- Verdict on merit: **Theirs better**. A species alias can reuse a fitting clip without copying the asset or hard-coding its file name in every caller.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Retain GeckoLib. Re-open a narrow alias layer if artists repeatedly need a second name for an existing clip.
- Proposals:
  - a. **Decision** — May a species map a named action to another existing clip? Today: F2.3 has data-driven idle pools and code chooses other clips. Options: Keep code selection, permit direct aliases only, or adopt inherited controller templates. Recommendation: Permit one validated alias per action with no recursive template language, so species can reuse existing clips. Package: F2.3.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s111"></a>

### S111. Rig and binding validation

- Rows: 470, 471, 771, 772 (4 rows).
- What it is: Validation checks states, layers, clips, expressions and rig names, but a missing compiled inventory can provisionally accept a clip name. Dead in the inspected game path: a separate schema audit checks wildcard field paths and signal types. A rig checker reports unresolved referenced bones and invalidates its list when assets reload. The optional model comparison checks converted coordinates. the stand-alone schema auditor has no verified game caller. Sources: `BindingValidator.java:22`, `BindingReport.java:6`, `BindingCheck.java:13`, `BindingSchema.java:12`, `RigReport.java:27`, `RigReport.java:74`, `ModelCheck.java:20`.
- In the paper today: verdict row: Can a pack rebind animation states to clips?
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. F2.3 backlog lines 4107 and 4137–4138 reject empty, copied or cross-species placeholders and log a missing bone or clip once with its expected path.
- Verdict on merit: **Theirs better**. A missing jaw or invalid name is cheaper to diagnose on reload than during an attack in a full paddock.
- Ruling in the way: none. Keep validating the playable asset itself when a declaration names a clip.
- Proposals:
  - a. **Already in the plan** — F2.3 already distinguishes usable assets from placeholders and reports a missing clip or bone once per species (backlog lines 4107, 4137–4138).
  - b. **Improve** — Extend the asset audit to reject a misspelled state/signal name once per asset generation, and clear the report when a corrected pack reloads. Package: F2.3. At 100 animals: One validation pass per changed rig and zero per-animal checks.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s112"></a>

### S112. Clip sampling, keyframes and return to rest

- Rows: 472–477 (6 rows).
- What it is: Rotation, translation and scale each have three channels, and a scalar can fill all axes and a key can contain an expression and easing arguments. Clip import converts seconds at 20 ticks/s and degrees to radians with X/Y rotation signs reversed. Sampling binary-searches the key interval and applies linear, held-step, Catmull–Rom or named eased interpolation. Split keys can differ by 0.001 seconds, missing duration comes from the longest track, and unclaimed channels return over ten ticks. Sources: `ClipReader.java:44`, `ClipSource.java:6`, `ClipReader.java:164`, `ClipReader.java:225`, `Channel.java:41`, `Easing.java:78`, `BoneMemory.java:8`, `FaunaAnimator.java:116`.
- In the paper today: 3.5 Not taken: Own animation runtime · verdict row: Animation.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Nublar better**. Using the existing sampler preserves authored gait timing while leaving only the return to rest and conversion conventions to verify.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep the existing player and test observable timing at its boundaries.
- Proposals:
  - a. **Already in the plan** — F2.2/F2.3 retain authored clip timing in GeckoLib and D403 fades abandoned channels to rest. The ten-tick source constant is a comparison value.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s113"></a>

### S113. Masked animation layers and interruption

- Rows: 478–481, 487, 491, 492 (7 rows).
- What it is: The grip layer blends only grip limbs over 4 ticks, followed by a 10-tick overlay excluding locomotor bones, a 2-tick overriding attack and zero-transition blink. Named masks accept or exclude bone-name globs and test ownership through the parent chain. On interruption the displayed transform is captured and blended to incoming frame zero before that clock starts, including interruptions mid-blend. Additive offsets preserve underlying movement. one-shots can reserve their limb chains, and reaching and holding use separate grip weights. Sources: `animation_bindings/templates/dragon.json:layers`, `anim/mask/BoneMask.java:13`, `anim/clip/BoneMask.java:7`, `ClipPlayer.java:164`, `ClipPlayer.java:189`, `animation_bindings/templates/dragon.json:controllers.grip`.
- In the paper today: verdict row: Animation · C5 · 3.5 Not taken: Own animation runtime.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Same**. A jaw strike can replace the visible head pose while the animal's body finishes its step.
- Ruling in the way: D403 requires code layers to add weighted deltas to the clip pose and forbids absolute code-layer angles. Keep authored ownership on the attack clip and fade the leg correction out while the strike owns it.
- Proposals:
  - a. **Already in the plan** — F2.3/D341/D403 assign weighted bone lists to overlays, multiply scales, add rotation offsets and blend an interruption from the displayed pose. C5 covers the mid-fade case.
  - b. **Improve** — Give an active authored strike first claim on its named limb for the clip duration, releasing the claim on interruption or normal exit. Package: F2.3. At 100 animals: One ownership bit per active chain. No extra pose pass for a 100-animal herd.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s114"></a>

### S114. Controller predicates, dwell and idle selection

- Rows: 482–486, 493 (6 rows).
- What it is: Each controller enters an initial state only under its activation predicate, using boolean, enum, scalar limit and negated conditions. Inclusive random state dwell and per-entry cooldown limit repetitive actions. An awake overlay waits 160–360 ticks, and Night Fury adds an earlier fidget after 1,200–3,000 quiet ticks that suppresses the overlay. Global and local edges can interrupt a state, and entries choose weighted clips with once, loop or hold playback. Sources: `ControllerMachine.java:28`, `AnimationPredicate.java:33`, `ControllerMachine.java:101`, `StateSpec.java:123`, `animation_bindings/templates/dragon.json:controllers.overlay`, `animation_bindings/nightfury.json:controllers.fidget`.
- In the paper today: verdict rows: Animation · Can a pack rebind animation states to clips? · C5.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools.
- Verdict on merit: **Same**. A bounded idle pool with different dwell times makes a resting herd look alive without one AI decision per fidget.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep species pools and existing controllers. A new state-machine interpreter would duplicate both.
- Proposals:
  - a. **Already in the plan** — F2.2/F2.3 already select idles by state and weight, allow interruptions and hold or finish authored clips. C5 covers interrupted blends.
  - b. **Improve** — Apply the existing species idle cooldown before drawing another long-interval flourish, and test one quiet animal over a 1,200-tick window. Package: F2.0/F2.3. At 100 animals: One existing idle timer per animal, no new scan for a group of 100.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s115"></a>

### S115. Synchronizing layer clocks and smoothing playback

- Rows: 488–490 (3 rows).
- What it is: One layer can suppress another, borrow its playback speed or resynchronize when a leader restarts. Playback speed follows its requested rate by .2 of the remaining difference. Default weights rise by .1 of error and fall by .05/tick, zeroing below .005, and wake overrides can snap within 5 ticks. Sources: `LayerDriver.java:82`, `LayerDriver.java:175`, `LayerDriver.java:124`, `LayerDriver.java:213`, `LayerDriver.java:237`.
- In the paper today: verdict row: Animation · C5.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. The plan requires smooth fades. It does not specify a shared restart edge for sibling layers.
- Verdict on merit: **Theirs better**. A chest layer and foot layer restarting on different frames can make a clean gait appear to slip.
- Ruling in the way: none. A shared clock can be introduced without changing which actions or gaits win.
- Proposals:
  - a. **Already in the plan** — F2.3/D403 already requires a fade with each weighted layer, including suppression and recovery. Its duration remains open rather than inheriting the source’s .1/.05 rates.
  - b. **Improve** — Let dependent layers reuse one gait phase and restart edge per tick, easing requested playback speed by 0.2 of the error on each update. Package: F2.3. At 100 animals: One phase per visible animal and one scalar blend per dependent layer. No new server work.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s116"></a>

### S116. Molang expression evaluation

- Rows: 494–497 (4 rows).
- What it is: Molang evaluates assignments, returns, arithmetic, comparisons, booleans and ternaries with constant folding, but no structured loops, strings or indexed arrays. Division by zero substitutes divisor 1, invalid clip expressions report an error and use zero, and unknown functions or too few arguments fail resolution. Trig takes degrees for sine/cosine but returns radians for inverse trig. Unbound variables evaluate to zero and enum choices can act as boolean signals. Sources: `Molang.java:103`, `Molang.java:219`, `Molang.java:358`, `Functions.java:70`, `Functions.java:110`, `Functions.java:121`.
- In the paper today: 3.5 Not taken: Own animation runtime · verdict row: Data.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. The plan has no separately implemented pack expression interpreter.
- Verdict on merit: **Nublar better**. A second expression language adds silent failure modes to species animation without adding a new animal behaviour.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep the supported asset runtime and report bad expressions through its tools.
- Proposals:
  - a. **Not for Nublar** — Do not implement a second expression interpreter or copy its mixed angle units for dinosaur clips.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s117"></a>

### S117. Timed sound and marker delivery

- Rows: 498, 499 (2 rows).
- What it is: Timed sound markers fire once per layer cycle after their time, but a long frame can skip the final marker when the end check runs first. Sampling a locomotion clip through the drive has no timed-sound callback. Sources: `ClipPlayer.java:253`, `ClipPlayer.java:286`, `ClipBlend.java:228`.
- In the paper today: C5 · verdict row: Animation.
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. D335 ties hits to authored clips, while C5 tests long-frame sound delivery.
- Verdict on merit: **Same**. A bite needs exactly one contact and a footstep needs exactly one sound even if the client draws a long frame.
- Ruling in the way: none. Keep one marker per cycle and cover the skipped-frame boundary under C5.
- Proposals:
  - a. **Already in the plan** — C5 already covers the boundary sound marker and interrupted blend. I8 carries the reload-in-attack safety case.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s118"></a>

### S118. Gameplay event presentation and expiry

- Rows: 500–502 (3 rows).
- What it is: Named gameplay events independently request an available clip, voice, particles or wash at a named bone with entity fallback. An event schedule supports cooldown, repeat, linger and paired opening/closing edges with 6,000-tick expiry. Default event particles use count 6, spread .35 and rise .02, separate from timed clip markers. Sources: `EventRow.java:28`, `ExpressionPlayer.java:14`, `ExpressionSchedule.java:41`, `ExpressionSchedule.java:110`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 backlog lines 4402–4411 already place local effects at the affected body point from synced state/clip events. Shared repeat/linger lifetime is unspecified.
- Verdict on merit: **Theirs better**. One event at a known body point can give every viewer the same start and stop without streaming emitters.
- Ruling in the way: none. Use the same action edge for all observers and expire interrupted local effects.
- Proposals:
  - a. **Already in the plan** — F2.1 clip markers and F2.3/D339/D500 already let a single contact place a local sound or visual on the correct body part.
  - b. **Improve** — For each repeated effect use one start, one stop and a stale expiry, and cancel immediately on removal, and make a one-shot emit only once at its resolved socket. Package: F2.3. At 100 animals: At most one small timer per active effect, with zero work after removal or expiry.
- Cost and risk: One active timer per repeating effect. Discard at stop, expiry or unload. Clients instantiate admitted effects, with no emitter save and no way for a cosmetic event to apply server damage.

<a id="s119"></a>

### S119. Attack animation phases and overrides

- Rows: 503–509, 572, 573, 741 (10 rows).
- What it is: Charge start holds the first charge pose on its last frame and suppresses the quiet overlay. Windup plays its anticipation pose once and keeps idle overlays out of the action. An attack controller holds the opening charge’s last frame, loops sustained charge, plays projectile breath or windup once, loops a stream and plays bite once, suppressing the quiet overlay. The held, released, sustained and recovery poses suppress conflicting idles. ignition and drooling are species overrides. Sources: `animation_bindings/templates/dragon.json:controllers.attack.states.charge1_hold`, `animation_bindings/templates/dragon.json:controllers.attack.states.windup_once`, `animation_bindings/templates/dragon.json:controllers.attack`, `AttackMotion.java:20`.
- In the paper today: verdict row: Animation · P12 · I8 · design D13.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions.
- Verdict on merit: **Nublar better**. The tell and hit need to agree with the actual jaws or claws so the keeper has time to move.
- Ruling in the way: D335 ties actual hits to the striking part and clip frame. Keep the server's attack event authoritative while the head layer follows the clip.
- Proposals:
  - a. **Already in the plan** — F2.3/D335 carry windup, contact and recovery. For the Dilophosaurus use the actual spit release, with I8 covering duplicate hits.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s120"></a>

### S120. Landing and impact presentation

- Rows: 510, 511 (2 rows).
- What it is: A wall impact raises a fall sound and strength-10 wash with a ten-tick cooldown. An air-to-ground event requests strength-8 wash with a ten-tick cooldown. Sources: `animation_bindings/templates/dragon.json:events.pose.wall_hit.raise`, `animation_bindings/templates/dragon.json:events.mode.air.ground`.
- In the paper today: L2 (landing only).
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. L2 retains the flight landing flare. D404/F2.3 requires a body-impact burst for deaths, a ram or a stomp. It gives no aerial wall-impact effect.
- Verdict on merit: **Theirs better**. Separate sounds and wash distinguish a controlled arrival from a collision at the aviary wall.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the flight package so impact strength can follow actual speed.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare wash strength 8 at landing and 10 on impact with a ten-tick repeat limit.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s121"></a>

### S121. Celebrating trust milestones

- Rows: 515, 516 (2 rows).
- What it is: Completing a courtship rung releases 14 happy particles with .8 spread and .05 rise plus an experience pickup sound. Completing taming emits 18 hearts over 1.1 blocks with .06 rise and a level-up sound. Sources: `animation_bindings/templates/dragon.json:events.body.courtship.rung`, `animation_bindings/templates/dragon.json:events.body.courtship.tamed`.
- In the paper today: 3.5 Not taken: Request ladder, bucking minigame, bond levels.
- What Nublar has for the same job: Planned in F2.6. D286/D495 award trust for specified keeper actions. P13/design D6 explain a response on the world-anchored hover box.
- Verdict on merit: **Nublar better**. A brief animal response tells the keeper about trust without turning cloning and paddock care into a level-up ladder.
- Ruling in the way: The decision paper §3.5 excludes the request ladder, bucking and bond levels from keeper trust. Keep the side-system scale of taming and the existing cause-and-effect feedback.
- Proposals:
  - a. **Not for Nublar** — Drop the 14/18-particle level celebrations and experience sounds. They suggest a progression currency the park does not use.
- Cost and risk: One active local view or open screen independent of herd size. Use cached target data. Keep camera/layout preferences local and authorize any animal, roster or ownership change on the server.

<a id="s122"></a>

### S122. Social, alarm and investigation calls

- Rows: 517–527 (11 rows).
- What it is: A play invitation may sound once per 40 ticks. The warning drive and the space-warning stage each bind a roar and angry particles with a 100-tick cooldown. Beginning a noise investigation may play a curious voice on a 100-tick cooldown. Hunt notice, tag, rivalry, flee, fight, escalation and social play each have their own voice, visual cue or cooldown. Sources: `animation_bindings/templates/dragon.json:events.body.play.invite`, `animation_bindings/templates/dragon.json:events.drive.warn.begin`, `animation_bindings/templates/dragon.json:events.behavior.space.rung.warn.enter`, `animation_bindings/templates/dragon.json:events.drive.noise.begin`, `animation_bindings/templates/dragon.json:events.drive.play.begin`.
- In the paper today: P3 · P7 · P11 · I7 · designs D2, D4, D6, D10.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3/F2.5/F2.6 specify species warnings, juvenile play and alarm calls. D10 defines noise investigation.
- Verdict on merit: **Nublar better**. Recognizable warnings and flight calls help a keeper step back while avoiding a cacophony from 100 animals.
- Ruling in the way: none. Preserve the admitted species calls and their subtitles when spacing optional play invitations.
- Proposals:
  - a. **Already in the plan** — F2.0/F2.3/F2.5 species call tables already distinguish warnings, escalating threat and flight alarms. D349–D352 keep recognized calls audible and subtitled.
  - b. **Improve** — Admit at most one invitation call per animal per 40 ticks and one investigation call per 100 ticks, and phase invitation eligibility by animal ID without dropping an admitted species call (D349). Package: F2.3/F2.5. At 100 animals: One timestamp per active caller and one check on an existing play event, no extra neighbour scans.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s123"></a>

### S123. Distance-paced gait blending

- Rows: 528–532, 554, 555 (7 rows).
- What it is: Ground rises/falls over 6/10 ticks with smoothing 2, motion rise 4 and stance fall 6, and air uses 5/8 with smoothing 3, water 10/10. Distance-paced clips play at horizontal speed divided by their authored walk/run speed, e.g. .0875/.375 for Nadder and .0325/.1275 for Gronckle. Local clocks advance at most four elapsed ticks per evaluation, with gait distance accumulated once per tick and displacements over 3 blocks discarded. Each species has playback caps, run-entry speed and a low walking dead zone. a large displacement cannot advance an entire string of strides. Sources: `animation_bindings/templates/dragon.json:rig.drive`, `DriveSpec.java:31`, `ClipBlend.java:191`, `animation_bindings/deadly_nadder.json:params`, `Drive.java:344`, `GaitPhase.java:19`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion`.
- In the paper today: verdict row: Animation · C5.
- What Nublar has for the same job: Planned in F2.2/F2.3. D411 blends walk and run around the speed threshold. D403 keeps a clip-lifted foot clear of the ground. The species data reference defines walk_speed, run_speed and walk_to_run_switch_speed in blocks/second. D525 and the F2.3 speed-sweep test tie clip rate to real travel.
- Verdict on merit: **Theirs better**. Matching stride length to distance travelled helps a slowly turning sauropod keep its feet on the path.
- Ruling in the way: none. Keep the species-authored stride and D397’s reset after a discontinuity.
- Proposals:
  - a. **Already in the plan** — F2.3/D411 blends the gaits and `movement` stores the authored speed and switch point. D525 matches clip rate to ground speed. D397 also resets state after a teleport instead of catching up missed strides.
  - b. **Improve** — Within D397’s existing 16-block reset, smooth medium changes, cap catch-up at four ticks and bound per-species gait playback above a small movement dead zone. Package: F2.3. At 100 animals: One comparison and clamp per visible gait update, at most 100 with all animals visible.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s124"></a>

### S124. Wingbeat phase and airborne poses

- Rows: 533, 544, 558–565, 568 (11 rows).
- What it is: Dive pose weight rises from 5° pitch over 65° or 45° roll over 135°, also accepting dodge, gated against braking, boost and acceleration, with rise/fall 3/16. Climb or near-stationary ascent below .01 horizontal and above .08 vertical selects rising flight. Glide is the last airborne fallback after all higher-priority poses. Species share wingbeat clocks, may override clips or walk during launch preparation, and distinguish powered, braking and gliding flight. Sources: `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.dive`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.flyup`, `animation_bindings/templates/dragon.json:rig.drive.air.flight.clips.glide`, `animation_bindings/deadly_nadder.json:rig.drive.ground.motion`, `animation_bindings/skrill.json:rig.drive.ground.motion`.
- In the paper today: L2 (glide and flare) · verdict row: Do any species fly?
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent.
- Verdict on merit: **Theirs better**. A flyer visibly switching from flapping to gliding communicates speed without an instrument panel.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for the actual Pteranodon rig and its flight clips.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Keep one wingbeat phase and a minimum glide, powered-flight and landing set. Compare the 5° dive onset and 0.08 vertical ascent cue.
  - b. **Needs art** — Pteranodon flight clip set required by D392: idle, walk, takeoff, flap, soar, land, dive, fall and air death. The R02e backlog confirms the model, skins and sounds exist. The package waits for the clips.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s125"></a>

### S125. Reverse, turning and support steps

- Rows: 534–536, 552, 553, 556 (6 rows).
- What it is: Left/right turn signals require a wrapped body yaw change beyond ±1.5°/tick. Reverse travel changes direction above 60° by default or 120° on fallback and Whispering Death, with signed playback where configured. A stationary silent entry permits support steps when eating and bucking do not take ownership. A silent motion entry can enable procedural stepping at half weight and take priority over playing a reverse clip. Sources: `AnimSignals.java:170`, `AnimSignals.java:239`, `GaitSpec.java:31`, `animation_bindings/whispering_death.json:steps.gait`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.still`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. F2.5/D346 calls for steps when turning and server turn intent even below gait speed. D403 preserves the planted foot and the authored lifted foot.
- Verdict on merit: **Theirs better**. A dinosaur backing out of a feeder bay should not moonwalk or pivot on fixed feet.
- Ruling in the way: none. Preserve standing turn steps. Test signed gait separately for a body actually backing up.
- Proposals:
  - a. **Already in the plan** — D346/F2.5 and the F2.1 step planner already permit a standing animal to reposition when it turns, even below gait speed. The threshold of ±1.5° is a reference.
  - b. **Improve** — Use signed travel for the existing walk when backing steadily, and let the support-step solver win at weight 0.5 and use a turn dead zone around ±1.5°/tick. Package: F2.2/F2.3. At 100 animals: One dot product and two comparisons per visible animal, with no reverse clip requirement.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s126"></a>

### S126. Stationary stances and clip fallbacks

- Rows: 538–543, 545, 574 (8 rows).
- What it is: Sleeping or incapacitated animals select the grounded sleep stance, and Stinger can draw from three requested sleeps. Stationary stalking selects a low prowl pose when the species retains that entry. Idle supplies the fallback stance when no higher ground entry claims weight. Invitation, sit, cautious and eating have separate requests. Whispering Death maps cautious to idle. Sources: `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.sleep`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.stalk`, `animation_bindings/templates/dragon.json:rig.drive.ground.stance.clips.idle`, `animation_bindings/whispering_death.json:clips`.
- In the paper today: P18 · design D12 · verdict row: Animation.
- What Nublar has for the same job: Built in Dinosaur:383 using GeckoLib movement and action controllers. F2.2/F2.3 plan weighted bone layers and displayed-pose fades under D403. F2.0 owns species idle pools. F2.3 lists species idle, sleep, feeding and warning clips. Design D12 reuses the sleep/rest presentation.
- Verdict on merit: **Same**. Species-specific stances communicate hunger, caution and rest without writing a new state machine for each animal.
- Ruling in the way: none. Use only the poses that the animal’s action and clip inventory support.
- Proposals:
  - a. **Already in the plan** — F2.3 species stance and action tables and D12 cover the rest, warning, crouch, feed and fallback jobs. Keep the approved clip per species.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s127"></a>

### S127. Moving approaches, begging, stalking and display

- Rows: 546–551 (6 rows).
- What it is: At ≥.015 horizontal speed a stalking animal approaching a hand can request the paced prowl walk. Posturing above .015 speed can request a cautious walk below a winning run entry. A stalking animal above .015 speed can request the species-paced prowl walk. The winning run or walk is distance-paced and can be cautious or directed toward food in a keeper's hand. Sources: `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.hand_prowl`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk_cautious`, `animation_bindings/templates/dragon.json:rig.drive.ground.motion.clips.walk_prowl`.
- In the paper today: P7 · design D4.
- What Nublar has for the same job: Planned in F2.5 part B under P7/design D4. F2.0 supplies the behaviour genes. Editable traits move the sprint distance within 6–14 blocks and bias rear approach and ambush timing. F2.3 specifies stalking and warning actions according to clip availability.
- Verdict on merit: **Theirs better**. A keeper who can see a predator creeping has a chance to react before the final sprint.
- Ruling in the way: none. Keep the gait in the legs while the upper body carries a warning display.
- Proposals:
  - a. **Already in the plan** — P7/design D4 and the F2.3 species action lists already support a visible stalking approach where the species has that action.
  - b. **Improve** — Keep the existing warning pose on the upper body during a slow walk above 0.015 blocks/tick, fading it out at the species run threshold. Package: F2.3. At 100 animals: One gate per visible warning animal and the existing blend, no new server evaluation.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s128"></a>

### S128. Swimming poses and species stroke presets

- Rows: 566, 567, 576, 625, 626, 633–639 (12 rows).
- What it is: The distinct fallback binding requests swim motion at total speed ≥.01, unlike the shared dragon water stance. Aquatic pose can fold or open wings and paddle or tuck legs, blended over 0–1.5 blocks depth, 8 ticks entering/exiting and 6 ticks for speed. Nightmare uses a croc preset with trunk yaw, hind-leg and wing roles at rate .3–.667 and amplitude .35–1. Seven aquatic presets vary trunk, neck, tail and paddling limbs. the separate fish preset is unused in all ten base bindings. Sources: `animation_bindings/default.json:rig.drive.water.motion.clips.swim`, `SwimStage.java:44`, `SwimStage.java:62`, `animation_bindings/templates/swim.json:croc`, `animation_bindings/monstrous_nightmare.json:rig.swim.preset`, `animation_bindings/templates/swim.json:fish`, `BindingSource.java:197`, `animation_bindings/templates/swim.json:wader`.
- In the paper today: verdict row: Can a species travel under water?
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. F2.3 plans the surface-swimming pose and R02d later supplies a fully aquatic body.
- Verdict on merit: **Theirs better**. Water entry should turn a terrestrial gait into a stroke, while a marine reptile needs propulsion from its trunk and tail.
- Ruling in the way: D382–D384 specify surface swimming for Beta land animals. Keep surface motion for land animals and use anatomical presets only where they fit the species.
- Proposals:
  - a. **Already in the plan** — F2.1/D382 and the F2.3 species movement table already switch land animals into their available swimming motion on entry. Marine propulsion is a later rig.
  - b. **Later** — R02d Mosasaurus water. Compare the croc-like trunk/hind-leg pattern with the axial preset at 0.01 minimum visible speed. Omit wing roles.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s129"></a>

### S129. Species-specific call and pounce layers

- Rows: 570 (1 row).
- What it is: Speed Stinger drops the air drive and adds event-only call and pounce layers. The ground-only species removes the entire air drive before installing its two event layers. Sources: `animation_bindings/speed_stinger.json:layers`, `animation_bindings/speed_stinger.json:rig.drive.air`.
- In the paper today: verdict row: Can a pack rebind animation states to clips?
- What Nublar has for the same job: Built in DinoAnimationAvailability for clip availability. F2.3 uses species clips, D335 times contact to the clip and D336 removes stationary keys. Species-specific clip selection is built. F2.3 chooses only actions supported by the animal's actual assets.
- Verdict on merit: **Same**. A land-only predator should incur no flight-layer work and should play a pounce only if its anatomy and clips support it.
- Ruling in the way: none. Gate the extra event layer on the actual species action.
- Proposals:
  - a. **Already in the plan** — F2.3 action lists and DinoAnimationAvailability already gate species actions by supported clips.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s130"></a>

### S130. Replicating pose state and sampling it for observers

- Rows: 577–581 (5 rows).
- What it is: Controllers read one entity-state snapshot per update while actual clip sampling happens on visible render, with a pause-aware render clock distinct from entity tick plus partial tick for locomotion. Six traits pack into 5 bits each, activity and wariness use bytes and signed regard accompanies stance for observer-side pose choices. A changed rider transport or dive-brake, pitch delta >1° or velocity step .005 sends a tell, and observers use replicated motion, with roll in .1° steps. Stance edges are sent separately from playback cursors and transient springs. full orientation updates are throttled. Sources: `FaunaStateContext.java:31`, `ClipAnimator.java:72`, `AnimSignalSync.java:28`, `FaunaMind.java:428`, `FaunaStateContext.java:100`, `RiderMotion.java:12`, `FaunaFlightRotationComponent.java:215`, `FaunaFlightRotationComponent.java:929`.
- In the paper today: P20 · I5 · design D8 · verdict row: Does the server work out body tilt on slopes itself?
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.1/F2.2 separate game-relevant body state from client presentation. D8 phases updates.
- Verdict on merit: **Same**. Two observers need to see the same warning or charge without the server streaming every joint.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep gameplay state on the server and allow presentation-only interpolation on each observer.
- Proposals:
  - a. **Already in the plan** — F2.1 synchronized clip start ticks and F2.3/D403 tick state allow independent client sampling. A second draw never advances the action or repeats the prior event.
  - b. **Improve** — Send one changed stance or activity value per tracking update, and initialize a new observer with current stance without replaying the previous transition. Package: F2.1/F2.3. At 100 animals: At most one changed-state record per animal per update. No per-bone broadcast for 100 tracked animals.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s131"></a>

### S131. Procedural pass order and attachment transforms

- Rows: 582–585, 652, 664 (6 rows).
- What it is: Pass order is data: size, attitude, extraction, body bank, swim, input witness, leg turn, look, eyes, body, axial, wings, limbs, grip, output witness and hitbox. Tick mode runs body-relative passes, interpolates nine channels per bone, then applies world-anchored passes, and full frame mode and passenger draws can evaluate each render. Layers declare interested bones so item, arrow and extraction callbacks only visit their selected sites. A size pass scales the root, per-axis pose writes can be replayed, and forward kinematics supplies the final attachment transforms. Sources: `animation_bindings/templates/dragon.json:rig.passes`, `RigRunner.java:46`, `FaunaProceduralAnimator.java:142`, `PoseInterpolator.java:165`, `LayerAudience.java:14`, `BoneNames.java:12`.
- In the paper today: verdict row: Does the server work out body tilt on slopes itself?
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.3 has ten ordered layers, one non-accumulating pose write, a reused listener per animal only while an effect can start, and partial-tick sampling. F2.1 scales the body with growth.
- Verdict on merit: **Same**. The snout, hit volume and spit origin must stay on the same growing animal even when it turns and looks down.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep game contacts authoritative and publish only the visual transforms an attachment consumes.
- Proposals:
  - a. **Already in the plan** — F2.3/D403, backlog lines 4241–4259 and 4403–4411, already fix pass order and read the final interested bones once for effects. F2.1 scales the body and parts together.
  - b. **Improve** — On the selected diagnostic animal only, record the last pass to write each watched bone channel and report the first conflicting write. Package: F2.3. At 100 animals: One selected animal and one bounded watch, with zero extra work on the other 99.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s132"></a>

### S132. Leg recipes and joint geometry

- Rows: 586, 598–602 (6 rows).
- What it is: A limb recipe maps root, mid, foot, optional extra joint, contact zone and high/low pose overrides, with default vertical reach +1/−1.5. A two-link hinge uses the cosine rule and remembered bend side, limiting extension to 98.5% of link length and collapse to a minimum 20° inner angle. A three-link Z leg solves an additional folding joint with an 80° limit. Joint correction preserves sole orientation, reach can be disabled per limb and probe envelopes are authored for each species. Sources: `LimbDef.java:6`, `LimbRig.java:81`, `HingeLeg.java:9`, `LegReach.java:960`, `ZLeg.java:8`, `LegReach.java:1022`, `animation_bindings/nightfury.json:steps.limbs`, `animation_bindings/monstrous_nightmare.json:steps.limbs`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. F2.1 backlog lines 3731–3742 retain FABRIK, clip-defined knee side, bend budgets and D426 soft reach. The donor uses an analytic hinge. A universal switch to that solver is unnecessary.
- Verdict on merit: **Theirs better**. A theropod hock and a sauropod pillar leg need different joint recipes despite sharing a floor sampler.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep the chosen leg solver and extend its anatomical input only when a species needs the extra joint.
- Proposals:
  - a. **Already in the plan** — D334/D381/D403/D426 specify the per-species bone map, knee side, bend limits, unreachable-target handling and a planted foot that preserves its clip orientation.
  - b. **Improve** — Allow one optional folding hock and a per-limb reach envelope or disabled reach, keeping the two-link default and the authored sole angle. Package: F2.2. At 100 animals: One extra joint solve only for eligible visible three-link legs inside D393's bands.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s133"></a>

### S133. Foot pinning, support changes and moving platforms

- Rows: 587–591 (5 rows).
- What it is: A foot pins on valid reachable support at stance ≥.5 and clip lift below .15 block. Lift, twist over 40°, lost support, excess reach, mode change or a gap over two ticks releases a planted foot. A moving support supplies its own local transform to the pin and motion history. Probes start at the animated limb and reject overhead obstructions or invalid support. Sources: `FootPlant.java:113`, `FootPlant.java:137`, `FootPlant.java:236`, `LegReach.java:332`, `Stand.java:6`, `MotionTrack.java:3`, `LegReach.java:310`, `LegReach.java:350`.
- In the paper today: verdict row: Inverse kinematics · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks.
- Verdict on merit: **Same**. A planted foot should stay on its slab and release immediately if the slab or supporting pose disappears.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep the clip-lift exemption and use a reachable support check before replanting.
- Proposals:
  - a. **Already in the plan** — F2.1 part B/D381/D403 samples the actual support, pins stopped feet and retains clip lift. It moves an unreachable foot target instead of stretching the leg.
  - b. **Later** — F4.2 vehicles. Keep the pin in the supporting platform's coordinate frame for one contact, if dinosaurs can stand on moving decks.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s134"></a>

### S134. Alternating feet and retargeting a step

- Rows: 592–597 (6 rows).
- What it is: Independent side turn offsets respond beyond .8° and decay per side, with strength/decay/cap 1.8/.55/25° or 1.5/.58/20° in the template. Standing steps trigger on pin displacement and use stride share .85, floor .4 and default 16-tick stride/8-tick step at .075 speed. Landing retargets as contact approaches at rate .5, and minimum swing defaults to 2 ticks standing and zero striding, while Night Fury uses 4. The solver pairs supporting limbs, eases the swing toward reachable ground and scales lift by stride. Sources: `LegTurn.java:50`, `LegTurnComponent.java:36`, `FootStep.java:203`, `GaitSpec.java:31`, `GaitSpec.java:66`, `LegReach.java:487`, `GaitSpec.java:74`, `animation_bindings/nightfury.json:steps`.
- In the paper today: verdict row: Inverse kinematics.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. D346 requires turning steps. It does not prescribe all swing and retarget rates.
- Verdict on merit: **Theirs better**. Alternating the supports lets a heavy dinosaur turn in its pen without lifting all its feet at once.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep distance-tiered solves and preserve the planted limbs while testing the new swing.
- Proposals:
  - a. **Already in the plan** — F2.5/D346 already makes a stationary turn step with its legs. A specific alternation scheduler and a 0.5 landing-retarget fraction are additional details.
  - b. **Improve** — Allow one limb of a support pair to start a turn step at once and retarget a landing by at most half the remaining error per solve, and scale lift down for short steps. Package: F2.2. At 100 animals: One extra interpolation per swinging foot inside the active leg band, zero for distant legs.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s135"></a>

### S135. Authoritative slope attitude and idle probe caching

- Rows: 604–608 (5 rows).
- What it is: Five terrain samples at centre, front, back and sides extend the forward probe by four ticks of travel and distinguish a hole from a ledge. Torso tilt eases .35, turns at most 4°/tick and limits height correction to −1/+.2 block. A client-only slope solution drives the visible torso in FAUNA, separately from physical clearance. Per-species reach fits long and short bodies, while stationary probes can be reused for under ten ticks. Sources: `AttitudeSolver.java:184`, `AttitudeSolver.java:254`, `AttitudeSolver.java:339`, `AttitudePass.java:76`, `AttitudeSolver.java:122`, `RigAttitudeBody.java:16`.
- In the paper today: verdict row: Does the server work out body tilt on slopes itself? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. The server sends lift, pitch and roll in three changed bytes. D381 uses the highest of five points per foot, unlike the five total samples in the source (backlog lines 3719–3723, 3771).
- Verdict on merit: **Nublar better**. Server tilt keeps a dinosaur's visible back and selectable body sections on the same slope for all keepers.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep authority on the server because a viewing client can disappear mid-contact.
- Proposals:
  - a. **Already in the plan** — F2.1 part C/D380 already fits the posed body to its feet, caps tilt and reuses a still animal’s samples for ten ticks offset by animal. Design D8 explicitly retains that cache.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s136"></a>

### S136. Torso springs and turn banking

- Rows: 609, 610 (2 rows).
- What it is: Torso channels use .05-s springs for gait bob, nod and sway, interpolating between ticks and subtracting their last deltas before reapplication. Body banking adds a smoothed pitch/roll correction through a dedicated pass. Sources: `AttitudeSolver.java:478`, `SpringChannels.java:10`, `BodyBankPass.java:23`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.3/D347 already gives a light footfall dip and D397 resets state. D337 defers the turn-rate × speed lean until after Beta.
- Verdict on merit: **Theirs better**. Small stable chest movement conveys mass without permanently leaning an animal after it stops.
- Ruling in the way: D337 defers dynamic turn lean to the unassigned post-Beta backlog. Keep that timing because the body and feet must first work through a level turn.
- Proposals:
  - a. **Already in the plan** — F2.3/D347/D397 already supply gait bob, a non-accumulating pose and a restart from rest. D337 separately defers turn lean.
  - b. **Later** — Post-Beta turn lean (D337 / F2.3). Evaluate the 0.05-second spring response near the viewer, returning offset to zero at rest.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s137"></a>

### S137. Neck gaze, clearance and head stabilization

- Rows: 611–616 (6 rows).
- What it is: Look distributes gaze over six default shares .25/.30/.35/.40/.45/.50 with residual motion on the head at reach factor 1. Head-led neck clearance predicts eight ticks ahead with .1 clearance, lift share .75, 90° cap, rise/fall .75/.30 and ease 5. Damped head stabilization compensates base movement separately from tracking the look target. Separate head branches can share a body. medium-specific turning filters avoid discontinuities at angle wrap. Sources: `LookStage.java:54`, `AxialSpec.java:390`, `AxialSpec.java:394`, `TargetLift.java:8`, `HeadSteady.java:7`, `AxialHead.java:13`, `AxialDrive.java:9`, `Drives.java:5`.
- In the paper today: verdict row: Does a tail or neck chain react to contact? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. F2.2 specifies distributed head look and neck clearance under D403.
- Verdict on merit: **Same**. A long-necked animal should follow a keeper with its head without passing its neck through a fence or shoulder.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep collision-relevant clearance server-side and add only bounded visual smoothing.
- Proposals:
  - a. **Already in the plan** — F2.3 backlog lines 4269–4277 distribute look with a weight curve summing to one. F2.1/D403 bend neck and tail away from terrain. Client head stabilization is a separate detail.
  - b. **Improve** — Clamp off-axis pitch to the available neck range, choose the nearest equivalent yaw across ±180° and stabilize the head against one sample of body bob. Package: F2.2. At 100 animals: One angular clamp per visible neck link within the chain tier. No new collision scan.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s138"></a>

### S138. Tail and wing chain dynamics, contact and sleep

- Rows: 617–623 (7 rows).
- What it is: Each tail/wing link follows damped prior positions under .08 gravity, water buoyancy and drag with speed cap .6. Directional collision search bounds its work at 16 azimuths, 12 rings and six bisections. Settled links sleep after 10 contact steps moving less than .002 block and wake when support or driving inputs change. Fixed link length, bend envelopes, contact and cached cells limit motion. a discontinuity over six blocks can reset the chain. Sources: `AxialStep.java:226`, `AxialChain.java:287`, `AxialChain.java:61`, `AxialChain.java:489`, `AxialChain.java:1069`, `GatherCache.java:53`, `BlockSampler.java:25`.
- In the paper today: verdict row: Does a tail or neck chain react to contact? · I5 · design D8.
- What Nublar has for the same job: Planned in F2.1/F2.2. D380/D403 put terrain tilt and neck/tail clearance on the server and ease decorative offsets on the client. Design D8 explicitly tests 10 settled client updates, 0.002 velocity/residual, the root, leg capsules and floor. The client rest switch stays off until its tests pass. D397 resets after a 16-block jump. Server rest requires identical inputs and a proven fixed point.
- Verdict on merit: **Same**. A trailing tail clearing the legs shows weight while sleep on settled links saves client work in a crowded pen.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep the server clearance shadow and bound the decorative chain solve by distance.
- Proposals:
  - a. **Already in the plan** — D397 already restarts the tail after a move over 16 blocks in one tick or first view. The donor uses six. D403 keeps it clear of legs and ground, and I5/design D8 already put a settled chain to sleep until it moves.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s139"></a>

### S139. Wing root counter-rotation

- Rows: 624 (1 row).
- What it is: Wing roots counter-rotate using .65 body roll and .75 bank, fading at 90°–140° inversion and during rolls/dives with 6/12-tick rise/fall and ≤4-tick steps. The root correction acts before the downstream wing chain pose. Sources: `WingsStage.java:23`, `WingsPass.java:32`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no defined counter-rotation factors.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Counter-rotation can keep a pterosaur's wings readable in a bank without making its chest look rigid.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Assess it on the full pterosaur model after the flight clips arrive.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare 0.65 roll and 0.75 pitch compensation against the authored wingbeat.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s140"></a>

### S140. Multi-point floating-body attitude

- Rows: 627 (1 row).
- What it is: Named float points sample the waterline and estimate rotation/translation of ancestors to bring endpoints to the surface. Fore/aft and lateral samples can tilt the visible hull separately from control input. Sources: `SwimStage.java:346`, `SwimStage.java:372`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.0/F2.1 under D382–D384. A land animal wades to about 0.55 body heights, then swims at the surface without jump-bobbing and looks for a usable bank. I6 requires a lower exit threshold and ground contact. The plan sets wade depth and surface travel, not waterline sampling for body roll.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A long aquatic body should not tilt around a single nose sample when the tail is still over deeper water.
- Ruling in the way: none. Test the attitude with a long marine body before giving every land swimmer extra probes.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Try three non-collinear waterline points. Compare the resulting visual pitch and roll with a level surface baseline.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s141"></a>

### S141. Pupil travel, mood and saccades

- Rows: 629–631 (3 rows).
- What it is: Pupil travel stays within the eye geometry and respects authored translation/scale channels. Mood eases .15 per tick and narrows or dilates each pupil within the eye opening. Deterministic darts use 8-tick cells, probability .35, up to 18° yaw/10° pitch, two-tick snap and quarter amplitude when focused. Sources: `Eyes.java:90`, `Eyes.java:110`, `EyeState.java:13`, `Eyes.java:31`, `EyesPass.java:33`.
- In the paper today: §3.1 after B2: eye darts between head turns.
- What Nublar has for the same job: Nothing specified for this job. F2.2 has colours and head look. No pupil-size or darting rule is specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A near-view pupil could make a dinosaur visibly attentive while its head stays still, but requires a movable pupil and adds no benefit for distant animals.
- Ruling in the way: none. Check visibility on a compatible eye rig before asking for movable pupils across the roster.
- Proposals:
  - a. **Decision** — Should near-view dinosaur pupils follow the keeper or change with mood? Today: F2.2 provides head look and eye appearance without a pupil motion rule. Options: Keep the model eyes fixed, add gaze only, or add gaze plus mood dilation and darts. Recommendation: Trial gaze alone on a compatible rig within 16 blocks. Reserve mood for existing body signals. Package: F2.2.
  - b. **Needs art** — A movable, separately addressable pupil on the trial dinosaur. The paper explicitly records that this art is missing.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s142"></a>

### S142. Blink timing and eyelids

- Rows: 632 (1 row).
- What it is: An awake capable animal blinks on a server timer of 100–400 ticks, requesting a clip if available, and Nightmare, Stinger and Whispering Death delete the event. Only an awake animal with suitable eyelid geometry can perform the gesture. Sources: `FaunaBase.java:2931`, `FaunaDispatcher.java:56`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.3's art inventory distinguishes supported eyelids from missing JP Tyrannosaurus eyelids. There is no universal blink timer.
- Verdict on merit: **Gap (Nublar has nothing for it)**. An occasional blink helps a resting exhibit look alive at little cost when the eyelid is actually present.
- Ruling in the way: none. Begin with an existing closed-eye layer on a nearby awake animal.
- Proposals:
  - a. **Decision** — Should a dinosaur blink while awake? Today: The art list uses closed-eye layers for sleep/rest, with no general awake blink rule. Options: Limit eye closure to rest or add one local blink every 100–400 ticks on compatible rigs. Recommendation: Trial the local timer near the viewer. Do not request a blink on a rig without the layers. Package: F2.3.
  - b. **Needs art** — JP Tyrannosaurus female and male closed-eye texture layers (art list lines 245–246). The JP blink waits for them.
- Cost and risk: One local deadline per awake visible rig. A herd of 100 requires no extra server timer, saved blink or packet. A blink cannot affect line of sight.

<a id="s143"></a>

### S143. Selecting a species model and its heritable appearance

- Rows: 640, 641 (2 rows).
- What it is: One species renderer selects a rig, model and texture, and alternate looks and per-entity replacements may override the default combination. Each species defines 10–12 colour loci and 10–11 structure loci, and multiple expressed structures can contribute markings in the same layer. Sources: `CompiledBodies.java:38`, `FaunaRenderer.java:728`, `GeneticsTextureCompositor.java:40`, `fauna/genetics/nightfury.json:structure_loci`.
- In the paper today: verdict row: Genetics · verdict row: Rendering · P16 · design D13.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins. F2.2 selects the dinosaur and genome appearance. F1.5 makes its colour genes editable.
- Verdict on merit: **Same**. A single species renderer can show genetically distinct animals without registering each colour as another creature.
- Ruling in the way: none. Keep individual models and inherited colour inputs linked to the same species record.
- Proposals:
  - a. **Already in the plan** — F2.1/F2.2 already select by species and genome. P16/design D13 cover linked colour draws for unset new-clone layers.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s144"></a>

### S144. Compositing and restoring genetic skins

- Rows: 642–649 (8 rows).
- What it is: The CPU composites base, gradient, body markings, dorsal, belly, membrane, wing gradient/bands, face, limbs, glow, eyes and saddle in order. A 6×1 palette maps shade bands 1–3, 50–52, 101–103, 152–154, 204–206 and 254–255, using the lower alpha and preserving unmatched pixels. Genotype and palette choices save and synchronize while composed textures remain client-local. Species can omit layers, mask pixels select palette bands, and changed art versions can invalidate a previous result. Sources: `GeneticsTextureCompositor.java:40`, `GeneticsLayer.java:6`, `PaletteRecolorer.java:94`, `PaletteRecolorer.java:136`, `GenotypeComponent.java:53`, `GenotypeComponent.java:101`, `FaunaBase.java:4004`.
- In the paper today: verdict rows: Rendering · Can one colour layer's draw follow another's? · P16 · C3 · design D13 · I8 (asset updates preserve existing genetics).
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Nublar better**. One baked skin shows inherited markings on a hundred distinct dinosaurs without an extra draw pass for every patch.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the standard single-pass result. A custom shader adds compatibility cost to every exhibit.
- Proposals:
  - a. **Already in the plan** — F2.2/D69 carry CPU baking, optional species masks and saved appearance inputs. C3 checks 100 different skins.
  - b. **Not for Nublar** — Skip the donor four-channel intensity masks and six-shade palette strips, which the art list does not supply. D69 can bake the approved species textures without repainting all six animals.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s145"></a>

### S145. Name-triggered appearance overrides

- Rows: 650 (1 row).
- What it is: A custom name can select a preset genetic look or an entire replacement texture. A custom name can bypass the normal genetic appearance selection. Sources: `NametagSkinManager.java:66`, `NametagLooks.java:14`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F1.5 and F2.2 make inherited or edited layers determine visible appearance.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A name that hides inherited colour makes it harder for a keeper to judge the result of a breeding or sequencing decision.
- Ruling in the way: none. A keeper should be able to rename an animal without concealing its inherited appearance.
- Proposals:
  - a. **Not for Nublar** — Do not let renaming replace a dinosaur's genetic appearance.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s146"></a>

### S146. Skin cache identity, eviction and cleanup

- Rows: 651, 663 (2 rows).
- What it is: Texture cache keys include appearance and saddle, evict least-recently-used unreferenced entries at target 64 and can exceed it with 100 distinct live skins. Skin, topology and pose caches clean up on removal/reload, using weak mesh keys and per-body palette state. Sources: `GeneticsTextureCache.java:36`, `CacheEviction.java:18`, `DetachedBodies.java:9`, `FaunaRenderer.java:797`.
- In the paper today: C3 · verdict row: Rendering.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Same**. A keeper moving between exhibits needs distinct skins without retaining every texture loaded during the entire visit.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the bounded CPU-baked cache and test eviction under a mixed herd.
- Proposals:
  - a. **Already in the plan** — F2.2/D69 and C3 already require a bounded skin cache, including a 100-animal, 100-skin stress case.
  - b. **Improve** — Invalidate one species' cached textures and dependent pose data on asset reload, and release per-entity references on removal or level change. Package: F2.2. At 100 animals: At most 100 released references for a 100-animal unload. No per-frame rebuild.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s147"></a>

### S147. GPU skinning and instanced herd draws

- Rows: 653–659 (7 rows).
- What it is: Rigid GPU skinning stores one owning bone index per vertex and eight RGBA float texels (128 bytes) per bone on sampler 3. Instances pack two header rows per animal for transform, normal, light, overlay, tint, texture layer and bone offset. Compatible animals share one indexed mesh draw until a material, canonical mesh or hardware row limit splits the batch. Texture arrays, topology checks, cube lookup tables and a deferred stage group compatible instances. Sources: `SkinnedFormat.java:10`, `BonePaletteTexture.java:13`, `InstancedBatches.java:74`, `InstancedBatches.java:244`, `InstancedBatches.java:58`, `InstancedBatches.java:105`, `SpeciesBatches.java:42`, `ModelBatches.java:294`.
- In the paper today: verdict row: Rendering · 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Theirs better**. Batching repeated bodies can cut draw submissions in a dense herd, with significant shader and driver compatibility cost.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Re-open D69 only if the planned single-pass 100-skin test still shows draw submission as the bottleneck on supported clients.
- Proposals:
  - a. **Not for Nublar** — Do not adopt the bespoke instanced renderer now, since its maintenance spans every creature and supported graphics setup.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s148"></a>

### S148. Shader compatibility and conventional draw fallback

- Rows: 660–662 (3 rows).
- What it is: Shader-pack transform feedback builds the external vertex layout, including tangent, normal and UV-centre data, in reusable buffers. An ordinary baked skeleton can draw immediately or fall back to recursive CPU cube submission when deferred/GPU drawing refuses. Compiled geometry uses its own direct/feedback route and can skip the draw on missing pose, mismatched rig or unavailable feedback without a recursive fallback. Sources: `SkinnedFeedback.java:141`, `IrisQuad.java:3`, `GpuSkin.java:256`, `SkeletonRenderer.java:204`, `FaunaRenderer.java:374`, `ModelSkin.java:136`.
- In the paper today: verdict row: Do creatures draw with no own shader? · 3.5 Not taken: GPU skinning and instancing.
- What Nublar has for the same job: Built in DinosaurRenderer using standard render types. F2.2/D69 plans one CPU-baked skin and a bounded cache. C3 tests 100 unique skins.
- Verdict on merit: **Nublar better**. A standard material keeps the animal visible to keepers on different renderers without depending on transform feedback.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the conventional draw route since an invisible animal ruins the exhibit.
- Proposals:
  - a. **Already in the plan** — D69/D355 and DinosaurRenderer retain standard render types, including when an optional optimization is unavailable.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s149"></a>

### S149. Muzzle charge glow

- Rows: 666 (1 row).
- What it is: A fullbright muzzle mask can add concentric additive squares during charge. The fullbright effect can add concentric squares at the weapon's muzzle. Sources: `MuzzleGlowLayer.java:84`, `MuzzleGlowLayer.java:131`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The actual dinosaur spits from its jaws. It has no energy-charge organ.
- Verdict on merit: **No dinosaur use**. A bright charging muzzle has no anatomical counterpart in the Dilophosaurus venom spit.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep ordinary material and jaw motion for the spitter.
- Proposals:
  - a. **Not for Nublar** — Use the jaw windup for a spit tell and omit luminous weapon charge.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s150"></a>

### S150. Frustum bounds and exceptional visibility

- Rows: 667–669 (3 rows).
- What it is: The render box unions body and hit parts and expands by three body widths plus 3 blocks before frustum tests. Distance rejects before frustum, and ordinary off-frustum bodies may still render once per three ticks by ID after .5-block bounds padding. A vehicle, positive displayed grip, invalid bounds or disabled culling exempts a body from ordinary offscreen reduction. Sources: `CullBox.java:13`, `FaunaRenderer.java:905`, `FaunaRenderer.java:886`, `FaunaRenderer.java:896`, `FaunaRenderer.java:913`.
- In the paper today: verdict row: Optimization · design D8 (D328 remains open).
- What Nublar has for the same job: Planned in F2.2. The render-distance tiers and P20/design D8 reduce work around the viewer. Off-screen throttling under D328 remains open. F2.1 backlog line 3607 requires a posed, scaled body culling box below 204,800 cubic blocks. F2.2 line 4003 reuses it.
- Verdict on merit: **Theirs better**. A visible tail or passenger should not pop out when the animal's centre passes behind the viewing window.
- Ruling in the way: none. Preserve the posed-body culling bound even when a secondary locator cannot be sampled.
- Proposals:
  - a. **Already in the plan** — The F2.1 posed-body culling box already keeps a visible extremity on screen, within the Sodium volume ceiling.
  - b. **Improve** — On an invalid optional-part bound use the last valid posed-body bound for one frame and rebuild before the next cull, retaining the 204,800-block³ limit. Package: F2.2. At 100 animals: A fallback lookup on invalid input only. Reuse the same tick’s bound for all passes.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s151"></a>

### S151. Distance tiers and pose work admission

- Rows: 670–672 (3 rows).
- What it is: Rig distance bands at 32/64/128 blocks use ±4-block hysteresis and memoize the result per frame. A local passenger gets full rig detail while enabled, and chains run every 1/2/4 updates or stop, phased by entity ID. Leg solve admission uses the first two rungs, without establishing half-rate leg solves, and the FAUNA-typed overload appears self-recursive in the decompile. Sources: `RigLod.java:39`, `RigLod.java:74`, `RigLod.java:63`, `RigLod.java:98`, `RigLod.java:35`, `RigLod.java:118`.
- In the paper today: P20 · I5 · design D8 · verdict row: Optimization.
- What Nublar has for the same job: Planned in F2.1/F2.2. D393 sets the 32/48/64-block leg bands. P20/I5/design D8 apply ±4-block margins and phase reduced-rate work by animal ID.
- Verdict on merit: **Nublar better**. Hysteresis and staggered updates reduce herd-wide spikes while preserving near-view detail.
- Ruling in the way: D393/D403 keep the distance-tiered leg solve and the pose authored into a lifted foot. Keep Nublar's 32/48/64 leg bands because they directly bound the most expensive solve.
- Proposals:
  - a. **Already in the plan** — P20/I5/design D8 carry the four-block margins and phasing. D393 carries the actual leg admission bands.
- Cost and risk: No per-tick server drawing. Client cost follows visible animals, passes and distinct skins, potentially 100 of each before culling. Cap cache life, save appearance inputs only and never use cosmetic results as server evidence.

<a id="s152"></a>

### S152. Wing membrane folding and ripple

- Rows: 673–676 (4 rows).
- What it is: Compiled wing supports drive membrane profile positions while legacy canvas bones are hidden and their layer draw callbacks are empty. Fold span relative to shaft changes the crease height by .075 of shaft length, doubled in flight. A CPU mesher samples a 3×2 panel grid and tapers displacement at shared seams between four-corner patches. The optional glide ripple varies with speed and a 3×2 grid deforms between wing supports. Sources: `WingMembraneLayer.java:27`, `MembraneProfiles.java:36`, `MembraneFlex.java:14`, `MembraneFlex.java:35`, `MembraneMesher.java:13`, `MembraneSeams.java:8`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no dynamic membrane specification.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A folding membrane matters to a close-up pterosaur, though at paddock distance the wing silhouette does most of the work.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep the art gate and establish the real wing supports before writing a mesher.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare a 3×2 near-view panel and 0.035 glide ripple against the authored folded wing.
  - b. **Needs art** — A Pteranodon membrane with named spar and fold supports. The R02 art row requests its model but does not specify these anchors.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s153"></a>

### S153. Per-species ambient effect switches

- Rows: 677 (1 row).
- What it is: Six independent species switches default on for cold breath, flight wake, wing trails, sleep bubbles, swim bubbles and run dust. The six independent flags can prevent an irrelevant emitter from being entered at all. Sources: `VfxSpec.java:7`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 lists which effects each dinosaur can show.
- Verdict on merit: **Same**. A species effect table prevents 100 land animals paying for effects that none of them can display.
- Ruling in the way: none. Keep the existing species effect matrix as the admission test.
- Proposals:
  - a. **Already in the plan** — F2.3's species/effect matrix already gates effects by species. Use its actual rows.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s154"></a>

### S154. Footfall placement, rate and substrate

- Rows: 678–682 (5 rows).
- What it is: A solved foot crossing down share .5 emits at most one landing per foot/tick, using 8 ticks as the first stride interval. Run strength starts at .35 at speed .15 and reaches 1 at .30, with class budgets .5/1/2/3.2/4.5 per contact. Substrate chooses snow, pine, leaves, sand, grass, soil, stone or dust and adjusts dust/debris shares, and submerged or unsupported contacts do not emit dry dust. Stride spacing limits the budget, and the material under each contacting foot selects its debris. Sources: `Footfalls.java:25`, `Footfalls.java:45`, `FootDust.java:26`, `FootDust.java:34`, `WingWashGround.java:12`, `FootDust.java:55`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. D374/D406–D410 require light walking dust, speed scaling and loose/hard material factors.
- Verdict on merit: **Same**. A keeper can see where a heavy animal actually planted a foot and distinguish a sandy run from a stone path.
- Ruling in the way: none. Keep footfall cues attached to the planted foot and sampled ground.
- Proposals:
  - a. **Already in the plan** — F2.3/D374/D406–D410 already specify an actual foot contact, walking/run strengths and substrate choice.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s155"></a>

### S155. Wing downwash over land and water

- Rows: 683, 684 (2 rows).
- What it is: Left/right wingbeat peaks trigger separate ground wash, scaling a base count of 12 by 1.6, by 1.3 when grounded and by material and proximity within 16 blocks. Wing wash over source water within 8 blocks emits a ring and spray on each side offset by .45 body width. Sources: `ExtractPass.java:71`, `FaunaFlightParticleHelper.java:124`, `FaunaFlightParticleHelper.java:88`, `WaterSpray.java:45`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. The R02 art backlog assigns aquatic effects later, with no per-wing downwash rule.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Low wingbeats could reveal how close a pterosaur is to the water without hard-wiring a splash to every flap.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Wait for wingbeat timing and water access to be known.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare paired beat events and an eight-block water height cutoff. Cap duplicates when both wings peak together.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s156"></a>

### S156. Visible exhalation in cold air

- Rows: 685–687 (3 rows).
- What it is: Cold breath requires snow-temperature conditions, a viewer within 48 blocks, no source fluid at the mouth and a body that is not underwater, and attack release/fire suppresses it. Breath cadence is 56 ticks calm, 34 sprinting/flying and 90 asleep, phase-offset by entity ID. Cold puffs emit once per resolved nose bone or twice at the fallback mouth, drift forward .045, start at alpha .32 and live 18–25 ticks. Sources: `ColdBreath.java:27`, `ColdBreath.java:29`, `ColdBreath.java:66`, `NoseRule.java:21`, `ColdBreath.java:48`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3/D500 puts foggy breath between the jaws. The art list names the foggy breath puff.
- Verdict on merit: **Nublar better**. Mouth-anchored cold breath makes the weather visible while preserving the dinosaur's actual muzzle shape.
- Ruling in the way: D500/D503 locate foggy breath at the opening between the jaws. D514 reserves the nostrils for a sneeze or snort. Keep the jaw origin for ordinary breath, since it matches the approved side view of the muzzle.
- Proposals:
  - a. **Already in the plan** — F2.3 plans cold breath for all six species. D500/D503 put it at the mouth opening. The donor nostril origin is not adopted.
  - b. **Improve** — Phase the first cold exhalation by entity ID, and compare 56 calm and 34 active ticks without changing D500's between-jaws location. Package: F2.3. At 100 animals: A local deadline per nearby animal. No server particles or synchronized herd-wide burst.
  - c. **Needs art** — Foggy breath puff, art list line 1438. The planned effect waits for its sprite.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s157"></a>

### S157. Sleeping nose bubbles and sleep cues

- Rows: 688, 689 (2 rows).
- What it is: Sleeping animals within 32 blocks schedule 1–3 nose emissions in the first 36 ticks of each ID-phased 90-tick cycle, switching the effect at a submerged nose. Sleep sprites swell, wobble and fade from 65% of their lifetime, with a separate submerged behavior. Sources: `SleepBubbles.java:32`, `SleepBubbles.java:79`, `SleepBubbleParticle.java:53`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 lists Zzz and sleep bubbles. Breathing underwater is a separate presentation choice.
- Verdict on merit: **Same**. A small intermittent sleep cue lets the keeper distinguish a resting animal from one stuck in its path.
- Ruling in the way: none. Keep the species sleep cues small enough to identify an individual in a group.
- Proposals:
  - a. **Already in the plan** — F2.3 already lists the localized Zzz and bubble effects. Use the species matrix.
  - b. **Needs art** — Zzz and sleeping-bubble sprites, art list F2.3 sleep-effect rows.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s158"></a>

### S158. Underwater exhalation bubbles

- Rows: 690 (1 row).
- What it is: Awake submerged noses emit 5–8 bubbles in the first 40% of the breath cycle within 32 blocks. This awake exhalation is separate from the sleeping bubble effect. Sources: `SwimBubbles.java:33`, `SwimBubbles.java:50`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02d under D484/D532. Mosasaurus needs free depth travel around or above obstacles and open water overhead. R02d already specifies a high-speed breach splash. Beta land animals use surface swimming under D382. F2.3's sleep sprites do not specify marine breath underwater.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A few bubbles can reveal the position of a submerged reptile without a marker visible through walls.
- Ruling in the way: D484 places Mosasaurus in R02d after Beta. Wait until a marine animal and its surfacing rhythm exist.
- Proposals:
  - a. **Later** — R02d Mosasaurus water. Compare 5–8 bubbles in the first 40% of the exhalation cycle to the actual surfacing schedule.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s159"></a>

### S159. Visible breathing and panting

- Rows: 691 (1 row).
- What it is: Resting chest motion can be authored into an idle clip, with no separate periodic breathing solver identified. One source of chest movement suffices when the authored idle already breathes. Sources: `BodyStyle.java:79`, `ColdBreath.java:27`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.2/F2.3 under D338/D342/D360. Breathing varies per animal, speeds up under one-third stamina and leaves planted feet still.
- Verdict on merit: **Nublar better**. Independent breathing reveals exhaustion without moving a planted foot or making an entire herd pant in unison.
- Ruling in the way: none. Keep the chest sway independent of the planted foot and each neighbour’s rhythm.
- Proposals:
  - a. **Already in the plan** — D338/D342/D360 already specify stamina-sensitive, independent breathing and prevent double movement.
- Cost and risk: Server sends state edges to trackers. Visible clients evaluate eligible layers under distance tiers. At 100 visible animals phase reduced-rate work, keep clocks and springs transient and never accept client poses as hits.

<a id="s160"></a>

### S160. Hull wakes and entry/exit ripples

- Rows: 692–697 (6 rows).
- What it is: Within 96 blocks a moving hull cuts a wake for horizontal displacement strictly between .03 and 8 blocks, with width scaled to the body. Leaving the water can add one last radial impulse when the weighted motion exceeds .3. Water entry sprays when clamp(2.5 × absolute vertical speed + horizontal speed,0,2) exceeds .5, even with scalar speed below .5. Moving parts disturb the surface near their own contact and a slow first immersion still leaves a ring. Sources: `SwimWake.java:35`, `SwimWake.java:68`, `WaterSpray.java:45`, `SwimWake.java:79`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 backlog lines 4402–4405 and 4422–4424 specify water effects at crossing bones, sized by the speed of that bone, for legs, snout and tail.
- Verdict on merit: **Same**. Leg, snout and tail crossings already make speed-scaled ripples where the body meets the pond.
- Ruling in the way: none. Keep the existing per-bone crossings and remove only duplicate reports of the same contact.
- Proposals:
  - a. **Already in the plan** — F2.3 already specifies rings and ripples when a leg, snout or tail crosses the surface, with splash strength following bone speed. Use that rule for entry and exit.
  - b. **Improve** — Suppress repeat reports of the same bone crossing in one client tick, and preserve distinct crossings by different body parts. Package: F2.3. At 100 animals: One last-contact bit and tick per watched bone, read only for visible animals in water.
  - c. **Needs art** — Water ripples and splash ring, art list F2.3 lines 1468–1469.
- Cost and risk: At most one crossing event per animal/tick before the shared client limit, even when head, tail and feet enter together. No wave grid, persisted ripple or client-authoritative impact.

<a id="s161"></a>

### S161. Low-flight surface disturbance

- Rows: 698–700 (3 rows).
- What it is: Low flight above .08 speed cuts successive surface points under 24 blocks apart, .9 body width across and up to .45 closeness-scaled depth. Hovering adds a radial disturbance every six ticks. Paired spray sheets begin at .45 reference speed, peak at 1.6 and add a central plume above 1, and wake spray caps at 24 and beat spray at 36. Sources: `FaunaFlightParticleHelper.java:45`, `FaunaFlightParticleHelper.java:66`, `WaterSpray.java:21`, `WaterSpray.java:45`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. R02e has no hover-wash or paired spray-sheet thresholds.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Surface disturbance could show a flyer fishing just above a lake without confusing it with an animal actually swimming.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Keep this effect near actual over-water flight and outside ordinary paddock updates.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Compare low flight above 0.08 speed and hover impulses once per six ticks, with spray beginning at 0.45 reference speed.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s162"></a>

### S162. Wingtip trails

- Rows: 701, 702 (2 rows).
- What it is: Off the ground, with no acceleration, boost or dive braking, wingtips trail at ridden throttle or unridden speed ratio ≥.9, reaching full opacity at 1.3. Each wing stores at most 30 samples, one per tick, eases opacity .15 from a minimum .10 and draws a feathered .30-block ribbon with a draw-updated texture. Sources: `FaunaWingTrailManager.java:25`, `FaunaWingTrail.java:5`, `FaunaWingTrailManager.java:32`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in R02e under D392/D484. Pteranodon design waits for its clips. L2 records terrain-relative cruise, glide approach and flare. The R02e backlog also names banking, higher climb cost and recovery on descent. F2.3 uses air trails for strikes. No continuous pterosaur wingtip ribbons are specified.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A brief wingtip trace may clarify a high-speed turn, but permanent ribbons would hide the silhouette of a gliding animal.
- Ruling in the way: D392/D484 hold the Pteranodon flight design until its clips exist. Evaluate against the bird's profile and sky before authorizing another effect.
- Proposals:
  - a. **Later** — R02e Pteranodon flight. Test a maximum thirty local samples per wing, clear on landing and compare with the unadorned glide.
  - b. **Needs art** — Wingtip trail ribbon for Pteranodon, if flight testing warrants it. Art list line 1454 covers arm and tail swipe trails only.
- Cost and risk: Only active flyers pay the update. At 100 simultaneous flyers, bound terrain probes per animal to loaded cells and phase distant work. Interpolate visual attitude locally and validate launches and impulses server-side.

<a id="s163"></a>

### S163. Simulated waves, wet masks and shared budgets

- Rows: 703–710 (8 rows).
- What it is: Cosmetic wave tiles are keyed by chunk x/z and actual surface y on ordinary water, with 16-block tiles and 64×64 samples at quarter-block spacing. Three bordered 66×66 grids integrate eight-neighbour motion with damping .935 and speed .42, exchanging edge motion between neighbouring tiles. Quiet tiles sleep after 25 ticks, expire after 100 and clear on level unload. Wet exposure masks suppress covered surfaces and visible tiles share spray, upload and expiry budgets. Sources: `FaunaWaveManager.java:48`, `WaveConstants.java:4`, `WaveSimulationChunk.java:86`, `WaveSimulationChunk.java:151`, `FaunaWaveManager.java:60`, `LibraryClientEvents.java:100`.
- In the paper today: 3.5 Not taken: simulated water waves.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 plans sprites for local water motion and D69/D355 retain standard render types.
- Verdict on merit: **Nublar better**. A shared ripple budget and a wet-cell test keep a whole swimming herd affordable without a 66×66 simulation per active tile.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep the sprite policy, since a single pond can receive many contacts without needing a simulated surface grid.
- Proposals:
  - a. **Improve** — Reject ripple centres on dry or covered cells, share a 16-spray-per-tick client budget nearby, and expire idle effect records after 100 ticks. Package: F2.3. At 100 animals: At most 16 new spray particles per client tick for 100 swimmers. No per-chunk simulation grids.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s164"></a>

### S164. Particle batching and world cleanup

- Rows: 711, 712 (2 rows).
- What it is: The CPU simulates particle instances and the GPU draws quads using six texels/24 floats each, capped at 16,384 per batch with oldest-first eviction. Particle batches expire after 100 idle ticks and a lost anchor times out after 1,000 ms. Sources: `GpuParticles.java:245`, `GpuParticles.java:428`, `GpuParticles.java:52`, `GpuParticles.java:369`.
- In the paper today: 3.5 Not taken: GPU particles.
- What Nublar has for the same job: Planned in F2.3. Species sound/effect placements follow body locators and foot contacts. Visual work falls away by distance. F2.3 uses standard particles. The paper excludes a custom GPU particle path.
- Verdict on merit: **Nublar better**. Vanilla particle batching preserves device support, and clearing stale emitters stops a deserted exhibit consuming client memory.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Keep standard particle materials and clear custom bookkeeping promptly.
- Proposals:
  - a. **Improve** — Expire idle records for the standard particle path after 100 ticks and clear all tracked emitters on client level change. Package: F2.3. At 100 animals: One expiry per active emitter, zero retained records after leaving a 100-animal enclosure.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s165"></a>

### S165. Multipart hit geometry, routing and ownership

- Rows: 713–718 (6 rows).
- What it is: A body binding declares named bones, tracked slots, rest offsets, stretch targets, dimensions, head flags, walkability and per-source damage multipliers. Hit damage goes to the parent through the struck bone, multiplied by base part damage and every matching damage-type resistance. A level index registers holders on entry/removal, tests their union before individual parts and can fall back to all parts on a count mismatch. Parts scale with the animal, forward interaction to one parent and are rebuilt exactly once on entity load. Sources: `BodyPlan.java:126`, `PartSpec.java:25`, `FaunaPartEntity.java:165`, `PartIndexed.java:3`, `PartIndex.java:38`.
- In the paper today: verdict row: Combat · P5 · C1 · design D7.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions. F2.1 part B defines 11–17 scaled parts per species, 1.5/1.25/1/1/0.5 damage for head/neck/torso/leg/tail, and a spatial part index with count reconciliation and owner cleanup (backlog lines 3685–3697, 3745–3753).
- Verdict on merit: **Nublar better**. A growing animal needs accurate body targets and one persistent health record whether struck on its head or tail.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep server parts on the body so attacks work even with no watching client.
- Proposals:
  - a. **Already in the plan** — F2.1 part B/D06/D434 and C1 carry scaled sections, interaction/damage forwarding, single ownership and indexed broad-phase lookup. The Nublar index uses section buckets rather than requiring a union test per parent.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s166"></a>

### S166. Standing on an animal’s back

- Rows: 719 (1 row).
- What it is: On grounded bodies a walkable part becomes collidable while a valid player is above it, with a 1-block lateral margin and 10-tick standing hold. The support is conditional on a player standing above a grounded walkable part. Sources: `FaunaMultipartComponent.java:173`, `FaunaPartEntity.java:132`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 hit parts accept hits and interaction, with no rule for standing on a dinosaur as a moving platform.
- Verdict on merit: **Gap (Nublar has nothing for it)**. Standing on a broad back could make feeding platforms interesting, but trampling players with many overlapping pieces is unpredictable.
- Ruling in the way: none. Keep body sections targetable while evaluating whether a walkable back has a safe use.
- Proposals:
  - a. **Decision** — May a keeper stand on a stationary dinosaur's back? Today: F2.1 provides server hit parts, not walkable moving platforms. Options: Keep parts target-only, or admit a supported keeper with a short contact grace and limited push. Recommendation: Keep target-only parts outside D487. Seats give a predictable way to ride without a collision pass over 100 bodies. Package: F2.1 / D487 riding.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s167"></a>

### S167. Physical shove from overlapping parts

- Rows: 720 (1 row).
- What it is: Parts shove overlapping non-riders within a .2-block margin at up to .05 per horizontal component, once per nearby entity per pass. The system admits each nearby target at most once per pass even if it intersects several body sections. Sources: `FaunaMultipartComponent.java:231`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.1 has multipart damage routing, with no lateral shove law for each section.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A grazing sauropod pushing a keeper into a fence can be more frustrating than an ordinary collision with the body.
- Ruling in the way: none. Keep a multipart hit from turning one normal body collision into several pushes.
- Proposals:
  - a. **Decision** — Should individual body sections physically push keepers aside? Today: F2.1 specifies targetable parts without a per-part shove. Options: Use the normal body collision or one capped shove per target regardless of how many parts overlap. Recommendation: Keep ordinary collision until a tested paddock case needs deduplicated shoves. Do not apply a separate impulse for each leg. Package: F2.1.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s168"></a>

### S168. Hit-part authority, reporter election and fallback

- Rows: 721–725 (5 rows).
- What it is: A hitbox pass extracts final rendered slot positions, falling back from a missing bone to a preceding chain bone or the centre, with a separate muzzle fallback. Server elects the rider first, retains a reporter within 56 blocks, otherwise picks the nearest within 48 and discards old reports on handover. After more than 5 ticks without a current report the server uses rest offsets and weighted look along the chain, and clients also fall back after observation stops. The reporting client quantizes each slot to six bytes and can reposition server parts every entity tick. Sources: `HitboxPass.java:35`, `HitboxPass.java:84`, `ReporterElection.java:9`, `FaunaMultipartComponent.java:285`, `RestChain.java:13`, `PartReport.java:55`.
- In the paper today: verdict row: Combat · 3.5 Not taken: Hit parts placed from a client's rendered pose · C1.
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions.
- Verdict on merit: **Nublar better**. A dinosaur behind a wall still needs correct hit locations, and trusting a viewer creates a multiplayer targeting exploit.
- Ruling in the way: D403 gives the server authority over body tilt and hit-part positions. Keep the authoritative pose and supply a server fallback for a missing attachment.
- Proposals:
  - a. **Already in the plan** — D403 and F2.1 part B place hit parts on the server from baked body data even for unobserved animals and on load. No reporting client is required.
  - b. **Improve** — Resolve a missing optional hit locator to its nearest valid ancestor or the parent centre and record one warning per rig generation. Package: F2.1. At 100 animals: One precomputed fallback per part, no pose reports from 100 viewing clients or animals.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s169"></a>

### S169. Stuck arrows attached to the hit bone

- Rows: 726–728 (3 rows).
- What it is: A non-piercing arrow hit stores a bone and random seed, capped at 24 retained and excluding tridents. Each arrow is drawn on a repeatable area-weighted cube face, follows its normal and compensates for animal scale. Server arrow marks age out at intervals of 20 × max(1,30−count) ticks, with synced bone/seed independent of wounds. Sources: `StuckArrows.java:23`, `StuckArrows.java:70`, `StuckArrowLayer.java:61`, `StuckArrowLayer.java:126`, `StuckArrows.java:99`.
- In the paper today: verdict row: Are wounds shown on the body?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt. The plan requires localized wounds and scars, with no retained arrow-on-bone list.
- Verdict on merit: **Theirs better**. A briefly retained arrow shows the keeper which body section was hit even before a lasting wound appears.
- Ruling in the way: none. Try the decided wound marks before adding separate arrow attachments.
- Proposals:
  - a. **Decision** — Should arrows remain visible on the dinosaur that was hit? Today: Design D7 and F2.2/D485 show wounds and scars. No bone-attached projectile marks are specified. Options: Use wounds alone or add bounded temporary arrow marks. Recommendation: Keep wounds alone for Beta. If tracking hits proves difficult, trial four local marks per animal before adopting a 24-arrow cap. Package: F2.2.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s170"></a>

### S170. Visible wounds and the keeper's injury readout

- Rows: 729, 730 (2 rows).
- What it is: The body renderer has no persistent blood or scar decal in the ten base species. Injury has a harmful status icon and the animal’s field-book page can display its weakened condition. Sources: `FaunaEffects.java:10`, `InjuryEffect.java:7`, `InjuryEffect.java:6`, `DragonPageSpread.java:445`.
- In the paper today: P5 · P13 · B2 · designs D6, D7 · verdict row: Are wounds shown on the body?
- What Nublar has for the same job: Planned in F2.6 with F2.1 parts and F2.3 limp clips. P5/design D7 slow a leg-wounded animal by 30% for about 2,400 ticks and cut the affected section’s strikes to 60%. Hatchlings and juveniles are exempt. F2.2 plans section-specific wound/scar markings. Design D6/B2 expose an animal's condition to its keeper. D485 caps fresh decals at eight and scars at eight per animal.
- Verdict on merit: **Nublar better**. A wound on the affected limb and a readable condition when it is out of view help the keeper decide which animal needs care.
- Ruling in the way: none. Preserve both the localized body mark and the readable condition on the park roster.
- Proposals:
  - a. **Already in the plan** — F2.2 and P5/design D7 already carry visible wounds, with P13/design D6 and B2 carrying the condition display.
  - b. **Needs art** — Body wound and scar decals. Art list lines 1443–1444 mark the bite, bruise and scratch wounds and healed bite/scratch marks missing.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s171"></a>

### S171. Projectile materials, billboards and effect curves

- Rows: 731, 733–737, 760 (7 rows).
- What it is: An attack definition selects a tagged render description and blend/material independently of damage delivery. A textured billboard faces the camera at configured size, texture and opacity. Per-emitter curves change size, tint, alpha or other declared visual values as particles age. The renderer can also draw cubes, rotated models and pixel quads. an independent arrow renderer chooses its texture. Sources: `RenderConfig.java:7`, `AttackRenderTypes.java:13`, `BillboardStrategy.java:16`, `BillboardRender.java:8`, `CurveSet.java:10`, `ProjectileRenderer.java:181`, `SimpleProjectileRenderer.java:9`.
- In the paper today: 3.5 Not taken: breath weapons (attack context) · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.3/D504 specifies a ragged black glob, trailing flecks, radially scattered droplets and a spreading flat splat (backlog lines 4417–4421).
- Verdict on merit: **Nublar better**. A small readable blob and impact are enough to warn a keeper of venom, without a general-purpose projectile renderer.
- Ruling in the way: D69/D355 retain standard materials and rule out a required core shader. Use a standard material so the spit remains visible on supported clients.
- Proposals:
  - a. **Already in the plan** — D504/F2.3 already specifies the glob, small trailing flecks and spreading impact using the standard particle system. A general render-strategy registry is unnecessary here.
  - b. **Needs art** — Dilophosaurus spit projectile blob and hit splash, art list lines 820–821.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s172"></a>

### S172. Branching lightning beam

- Rows: 732, 748 (2 rows).
- What it is: An electrical beam is built from seeded branching segments, reusing the strike through two ticks and drawing an outer glow and inner core. Skrill’s four-tick windup drives an electrical beam emitter every 5 ticks, distinct from its damage cadence. Sources: `BeamStrategy.java:8`, `LightningBoltRenderer.java:38`, `attacks/lightning_beam.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Nothing specified for this job. Dilophosaurus venom is a physical projectile, and no named dinosaur emits electricity.
- Verdict on merit: **No dinosaur use**. No park species has an electrical organ that produces a visible branching beam through the air.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Retain the exclusion because a natural venom projectile already meets the need for a ranged tell.
- Proposals:
  - a. **Not for Nublar** — Keep the electrical damage and branching beam out of the dinosaur attack roster.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s173"></a>

### S173. Replicating attack phases, projectiles and local impact effects

- Rows: 738–740 (3 rows).
- What it is: The server sends source ID, tick, attack phase, progress, mouth and direction for local effect replay, with attack definitions synchronized separately. Live projectiles synchronize attack/emitter/charge and save age, distance, bounce and alpha separately from the handler’s fuel and cooldown. Impact effects use a separate per-viewer network path, and one fully qualifying Fury impact requests 127 particles over nine emitters per viewer. Sources: `BreathEmitMessage.java:39`, `BreathReplay.java:15`, `AttackProjectileEntity.java:51`, `AttackProjectileEntity.java:473`, `AttackInvoker.java:139`, `attacks/fury_bolt.json:emitters`.
- In the paper today: P12 · I8 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.1 backlog lines 3754–3763 and F2.3 lines 4402–4411 replays ordinary cosmetics locally from synced state and clip events with no server packet per effect. I8 forbids a repeated hit after reload.
- Verdict on merit: **Theirs better**. Every keeper should see the same spit leave the jaws, and a reload should never cause another hit.
- Ruling in the way: none. Keep a confirmed server hit independent of the number of clients rendering the splash.
- Proposals:
  - a. **Already in the plan** — F2.3 already has observers replay local jaw effects from synchronized state and clip events. I8 covers reload safety on a live attack.
  - b. **Improve** — Deduplicate impact presentation by projectile identity and one impact sequence within the existing tracking event, and use the real projectile for damage. Package: F2.6/F2.3. At 100 animals: One local seen flag per visible projectile, zero additional packets per droplet.
- Cost and risk: With 100 animals, gate candidates by distance or parent bounds before testing parts. Send changed state or a confirmed event only. Preserve real wounds/projectiles when required and let the server resolve ownership and hits.

<a id="s174"></a>

### S174. Flame, ring and unplayed particle assets

- Rows: 742, 746, 750, 751, 752 (5 rows).
- What it is: Nadder’s four-tick windup emits rapid spark billboards and small quads despite its primary’s beam name. Nightmare’s eight-tick windup emits a flame tongue, soot and embers. Unused as a shipped primary, a separate ring attack definition supplies its own emitters. Terror emits short flame sprites and Whispering Death uses charge/release rings. Sources: `attacks/precise_beam.json:emitters`, `attacks/standard_flame.json:emitters`, `attacks/wd_rings.json:emitters`, `fauna/species/whispering_death.json:identity.attack_id`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The park's natural ranged equivalent is the Dilophosaurus spit.
- Verdict on merit: **No dinosaur use**. A dinosaur's warning display can be dramatic without inventing flame, charged plasma or rolling magma as anatomy.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Maintain the ruling for these attacks and use actual dinosaur displays for spectacle.
- Proposals:
  - a. **Not for Nublar** — Exclude flame jets and charge/release ring emitters from species attacks. The actual venom projectile already has its own timing.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s175"></a>

### S175. Rolling magma projectile

- Rows: 743 (1 row).
- What it is: Gronckle charges 40 ticks before a rolling magma model with ember trail and two burst sizes. Its ember trail and impact burst sizes accompany a physical rolling model. Sources: `attacks/magmaball.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The natural dinosaur analogue is a short-lived venom glob, not a molten boulder.
- Verdict on merit: **No dinosaur use**. A rolling molten projectile cannot be produced by the jaws or digestive tract of a park dinosaur.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep this elemental weapon outside natural dinosaur combat.
- Proposals:
  - a. **Not for Nublar** — Omit rolling magma and its charging flare. Physical contact and spit already cover the applicable attacks.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s176"></a>

### S176. Persistent gas and ignition

- Rows: 744 (1 row).
- What it is: Zippleback’s gas sprites linger 300/400 ticks and its separate ignition state can clear a local cloud. The gas lifetime and ignition are independent of a direct projectile hit. Sources: `attacks/gas_breath.json:emitters`, `animation_bindings/hideous_zippleback.json:controllers.attack`.
- In the paper today: 3.5 Not taken: breath weapons · P12 · design D13.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. P12/design D13 cover a single animal's washable venom hit. There is no combustible cloud.
- Verdict on merit: **Nublar better**. A short venom splash leaves room to retreat or wash it off, whereas a 300–400-tick gas cloud can cover a whole feeder bay.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the volatile cloud outside the park and the spitter's cue at its mouth.
- Proposals:
  - a. **Not for Nublar** — Do not transfer persistent ignitable gas, disc shots or drooling as a ranged attack. A normal mouth drip can use F2.3.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s177"></a>

### S177. Drool and disc projectile

- Rows: 745 (1 row).
- What it is: Hobgobbler’s eight-tick windup emits disc projectiles and source droplets, with a drool substitution in the attack binding. The source separates a drooling attack pose from the emitted disc. Sources: `attacks/flaming_drool.json:emitters`, `animation_bindings/hobgobbler.json:controllers.attack`.
- In the paper today: 3.5 Not taken: breath weapons · P12.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. F2.3 plans mouth drips and a single spitting species.
- Verdict on merit: **Nublar better**. Mouth droplets communicate feeding and venom without giving a second species a disc weapon.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the natural spit and treat ordinary mouth drips as a local effect.
- Proposals:
  - a. **Not for Nublar** — Use the F2.3 drips when eating or drinking and omit the disc projectile.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s178"></a>

### S178. Charged plasma burst and shockwave

- Rows: 747 (1 row).
- What it is: Night Fury’s 40-tick charge launches a violet-white plasma projectile with burst, shockwave, sparks and smoke. The charged shot combines impact, sparks and smoke after its release. Sources: `attacks/fury_bolt.json:emitters`.
- In the paper today: 3.5 Not taken: breath weapons.
- What Nublar has for the same job: Planned in F2.6/F2.3. Dilophosaurus spits from its jaws. P12 and design D13 give 1,200 ticks of protection after 600 ticks of blindness, or twice the elapsed blindness after an early wash. The closest game use is a visible windup for a venom shot.
- Verdict on merit: **No dinosaur use**. A natural dinosaur spit needs a visible windup, but has no source for a luminous plasma shockwave.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep the excluded plasma family and use the approved spit tell.
- Proposals:
  - a. **Not for Nublar** — Do not add plasma charge, shockwave and spark emitters to the natural spitter.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s179"></a>

### S179. Melee-only species omit ranged attacks

- Rows: 749 (1 row).
- What it is: Speed Stinger’s melee-only primary omits a ranged emitter. There is no obligatory projectile or emitter for a non-spitting animal. Sources: `fauna/species/speed_stinger.json:identity.attack_id`.
- In the paper today: P12 · design D13 (spitter only).
- What Nublar has for the same job: Planned in F2.1/F2.3. D335 ties a hit to the striking bone and authored frame. D403 gives the server the game-relevant pose and part positions. F2.3 lists the Dilophosaurus spit only for that species, with other animals using their own striking parts.
- Verdict on merit: **Same**. A grazing or biting animal should pay no bookkeeping cost for a weapon it cannot use.
- Ruling in the way: none. Keep emitter-free species completely outside the ranged attack path.
- Proposals:
  - a. **Already in the plan** — F2.3 species/effects table restricts the spit projectile to Dilophosaurus. D335 supplies ordinary strikes.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s180"></a>

### S180. Immolation coat and animated surface fire

- Rows: 753–755 (3 rows).
- What it is: Only Nightmare installs a default-off, synced immolation coat, and water extinguishes it, AI commitment lasts 60 ticks and cooldown 100. The fullbright coat mask and raised panels sample upward faces at 12% chance, catching up at most three missed ticks per draw. An eight-frame coat flame starts fullbright and returns to ordinary lighting after frame four, separate from server fire, damage and light. Sources: `MonstrousNightmareRenderer.java:11`, `SelfImmolationAbility.java:36`, `NightmareImmolationLayer.java:68`, `WornModels.java:14`, `JacketFlameParticle.java:39`, `ModParticles.java:12`.
- In the paper today: nothing.
- What Nublar has for the same job: Nothing specified for this job. F2.2 has appearance layers and D355 supports glow, but no park species can ignite its own skin.
- Verdict on merit: **No dinosaur use**. Bioluminescent markings have a dinosaur-game use. A controlled flaming coat with contact damage does not.
- Ruling in the way: The decision paper §3.5 excludes stealing, shoulder perching, fetch, owner rescue, breath weapons and grabbing players. Keep ordinary damage and cosmetic glow separate so a visible colour gene is safe to edit.
- Proposals:
  - a. **Not for Nublar** — Exclude self-ignition, contact damage and animated raised fire panels.
- Cost and risk: No server simulation for decorative particles. Bound emissions across 100 visible animals and expire them on world change. Clients retain no saved effects and a visual hit never authorizes damage.

<a id="s181"></a>

### S181. Unwired Bedrock particle descriptions

- Rows: 756 (1 row).
- What it is: Fury charge/fire Bedrock particle descriptions exist as assets with no Java playback established in this trace. The charge and firing files exist, but no Java playback was established for this asset path. Sources: `particles/fury_charge.json:particle_effect.description`, `particles/fury_fire.json:particle_effect.description`.
- In the paper today: 3.5 Not taken: Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- What Nublar has for the same job: Nothing specified for this job. F2.3 has standard effects for named dinosaur actions, with no separate Bedrock particle player.
- Verdict on merit: **Nublar better**. Keeping a second particle format that no dinosaur action plays would add validation work without changing anything the keeper sees.
- Ruling in the way: The decision paper §3.5 retains GeckoLib and excludes a separate animation runtime. Keep usable particles in the supported presentation pipeline.
- Proposals:
  - a. **Not for Nublar** — Leave the unverified alternate asset path unused.
- Cost and risk: Validate once per species or rig on load. A changed field may invalidate 100 existing records. Clients cache the result. Keep authoritative species/genome inputs on the server and reject invalid pack values.

<a id="s182"></a>

### S182. Dyed plush animals and play objects

- Rows: 757, 758 (2 rows).
- What it is: Eight plush rigs use a lightweight axial-only body, and toys rotate and squash on render with width scaled by 1/√height scale. Plush skins cache dyed wool colours and a custom-named toy shows its name when targeted. Sources: `PlushKind.java:84`, `PlushRenderer.java:62`, `PlushTints.java:48`, `PlushRenderer.java:54`.
- In the paper today: §3.1 after B2: toys for young animals.
- What Nublar has for the same job: Nothing specified for this job. The decision paper §3.1 after B2 explicitly withheld toys for young animals because there is no toy model. F2.5/D107 already provides juvenile chase play.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A physical toy could give a juvenile a visible play object without requiring another playmate, at the cost of a model and an interaction.
- Ruling in the way: none. Assess one enrichment object against existing juvenile tag before commissioning a collectible series.
- Proposals:
  - a. **Decision** — Should a juvenile dinosaur be able to play with a keeper-placed toy? Today: F2.5/D107 and I7 give young animals tag; §3.1 withheld toy play because the model is missing. Options: Keep social tag alone, offer one simple toy, or add dyeable species plushes. Recommendation: Keep tag for Beta and test one washable toy only if solitary juveniles need enrichment. Dye and collectible variants can wait. Package: F2.5 park enrichment.
  - b. **Needs art** — One dinosaur-safe play-toy model. The paper after B2 explicitly records the missing model. The plan has no species plush model.
- Cost and risk: A toy costs no dinosaur AI tick in a herd of 100. Each visible toy would add one object draw and a bounded skin lookup. Save dye/name on the item and validate placement and pickup to avoid duplication.

<a id="s183"></a>

### S183. Visiting trader's appearance

- Rows: 759 (1 row).
- What it is: The wandering Hooligan uses a custom trader skin. A separate skin identifies the travelling visitor. Sources: `HooliganDrifterRenderer.java:16`.
- In the paper today: P19 · design D13.
- What Nublar has for the same job: Planned in F4.1 with F1.12 under P19/design D13. The paleontologist makes one visit after a player’s first fossil to sell existing digsite maps.
- Verdict on merit: **Same**. A recognizably dressed paleontologist explains why the visitor sells maps to fossil sites.
- Ruling in the way: none. Use the paleontologist’s one-time visit and its existing map stock.
- Proposals:
  - a. **Already in the plan** — P19/design D13 carry the Nublar visitor. Use the approved paleontologist identity.
- Cost and risk: One visiting trader per qualifying player, independent of 100 park animals. One standard skin on the client. Save the visit flag server-side to prevent repeat map offers.

<a id="s184"></a>

### S184. Inspecting one animal's pose and diagnostics

- Rows: 761–769 (9 rows).
- What it is: The client has a 1,500 ms snapshot window for a looked-at subject, but its mind-snapshot overlay lacks a regular sender in the studied release. A diagnostic renderer draws recorded foot targets and 12-segment wire spheres. An optional limb watch records the selected leg’s contact and joint readout. Watches can isolate torso, chain, grip or limb, compare pass inputs and outputs, and record only while active. the mind overlay lacks a regular sender. Sources: `FaunaDebugClient.java:13`, `LegReachDebugRenderer.java:42`, `LimbReadout.java:20`, `LimbWatch.java:26`, `WatchFiles.java:14`.
- In the paper today: I4 · design D6 (Debug Stick channel only).
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. F2.1 already provides a selected behaviour readout. I4/design D6 specify the detection/reason diagnostics, not a limb witness recorder.
- Verdict on merit: **Theirs better**. A focused overlay helps a builder reproduce a sliding foot without recording a whole herd or exposing debug data to ordinary keepers.
- Ruling in the way: none. Keep the diagnostic recorder opt-in and limited to the selected animal.
- Proposals:
  - a. **Improve** — Select one animal and one pass, record at most 1,500 ms of target and solved positions, and show the input, pin and resulting joint only for the selected limb. Package: F2.1/F2.3 debug tools. At 100 animals: One short opt-in client buffer regardless of whether one or 100 animals are present.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

<a id="s185"></a>

### S185. Offline joint reach inspector

- Rows: 770 (1 row).
- What it is: Dead in the inspected Java path, a joint tool measures bind geometry, joint frames and reachable angular cones. This joint-cone and bind-frame measuring tool is dead in the inspected Java path. Sources: `JointMeasure.java:26`.
- In the paper today: nothing.
- What Nublar has for the same job: Planned in F2.1/F2.2. D334 adapts the CHAOS leg solve, D381 samples actual collision tops and D393 reduces leg work beyond 32/48/64 blocks. The CHAOS port has a species leg recipe. There is no named offline joint-cone inspector.
- Verdict on merit: **Gap (Nublar has nothing for it)**. A rig author can diagnose an impossible bend before tuning a live animal, but a new tool pays off only for repeated broken rigs.
- Ruling in the way: none. Do the reach check offline if more than one rig repeats the same defect.
- Proposals:
  - a. **Later** — F2.2 species rig authoring. Retain the one-joint bind-frame and reach-cone check for an offline rig test if a species repeatedly fails the standing pose.
- Cost and risk: At 100 nearby animals cost grows with solved limbs or links and probes, including a worst case with all bodies in the near band. Use D393/D8 tiers. Save no foot pins and keep authoritative body contacts independent of the viewing client.

<a id="s186"></a>

### S186. Render refusal reporting and per-pass counts

- Rows: 773, 774 (2 rows).
- What it is: Repeated draw refusals report a given reason once. The renderer counts camera- and shadow-pass submissions separately. Sources: `DrawRefusals.java:10`, `RenderPasses.java:3`.
- In the paper today: C3 (skin stress test only) · verdict row: Rendering.
- What Nublar has for the same job: Built in DebugStick for inspecting an animal. F2.1 and I4 plan additional selected-animal readings. The normal player sees plain reasons under P13/design D6. F2.3 already logs each missing bone or clip once (backlog lines 4137–4138). Other refusal reasons and separate shadow-pass counters are unspecified.
- Verdict on merit: **Theirs better**. Counting shadow and camera submissions separately exposes double work when a keeper looks across a crowded enclosure.
- Ruling in the way: none. Count shadow submissions separately so a standard-material fallback can be measured.
- Proposals:
  - a. **Improve** — Count camera and shadow submissions separately and log each distinct refusal once per asset reload, then clear both counters between captures. Package: F2.2 diagnostics. At 100 animals: Two aggregate client counters and a set of distinct reasons, never 100 identical warnings.
- Cost and risk: One selected inspection or aggregate counters for 100 animals. Keep buffers capped and transient on the client, and require debug permission before exposing server readings.

## Part 2. Decision tables

### A. Decisions

| ID | Question | Today’s rule | Recommendation | Package |
| --- | --- | --- | --- | --- |
| [S1c](#s1) | Should terrain movement, buoyancy and load read a separate physics sheet shared by every species? | M0.B00 supplies a validated record per species. There is no namespace-wide physics file. | Keep validated species fields and common defaults until two hosts need genuinely different physics. One pack error should not change every animal in the park. | M0.B00/F2.1 |
| [S3a](#s3) | Should each species have a reference adult mass? | F2.1 records adult height and size ratios. | Use the species mass, with explicit game units, so a hatchling and an adult can share one rule. | F2.1 |
| [S8b](#s8) | Should each surface swimmer have its own resting waterline? | D382 selects wading by body-relative depth, with a long-neck exception for Brachiosaurus, and prohibits vanilla bobbing. | Use a 0.50 default, tune within 0.40–0.65 and damp toward it so snouts remain clear. | F2.1 |
| [S13b](#s13) | After a stat-changing reload, should a wounded animal keep its missing HP or its percentage health? | The F2.1 growth acceptance case adds the increase in maximum HP to current HP. I8 bars rerolling or free healing on a data update. | Keep the growth rule for growth and keep current HP capped for a pure reload. Repeated reloads must never heal a wound. | M0.B00/F2.1 |
| [S14a](#s14) | Should a grown dinosaur resist shove according to mass? | F2.1 defines size and defence with no mass-to-knockback curve. | Trial the capped log curve on hatchlings and adults so large bodies feel heavy without changing damage. | F2.1 |
| [S16b](#s16) | Should a gene change turn speed separately from top running speed? | D346 ties slow turns to stepping and D525 scales acceleration by size. There is no separate agility edit for turn rate. | Keep species turns for Beta so a visible speed edit is not confounded with turning and flight agility. | F1.5/F2.5 |
| [S19c](#s19) | Should awake fatigue reduce stamina recovery continuously? | D525 gates behaviour at one-third and zero. | Keep the bands until exhausted herd journeys show prolonged sprinting. A second curve is hard to read. | F2.4 |
| [S20c](#s20) | Should permitted travel and skill in that medium be independent? | The Beta land species wade and surface-swim under D382. | Keep a speed per permitted medium. It describes exactly what a keeper sees. | F2.1 |
| [S22b](#s22) | Should a ground dinosaur be able to walk backwards at a fixed fraction of forward speed? | D525 provides species acceleration and braking, and D346 specifies a stepping turn in a confined space. Neither sets reverse speed. | Use the existing stepping turn for AI. Test capped reverse when a rider needs to back out of a gate. | D487 riding |
| [S23b](#s23) | Should any Beta species jump a two-block obstacle while routing? | F2.5 already has a Brachiosaurus climb a two-block bank without stepping onto a wall or fence. D536 protects enclosures. | Keep the existing species-specific step and bank limits, and omit route-triggered jumps over two-block obstacles so fence heights stay predictable. | F2.1 |
| [S44a](#s44) | Should surface swimmers sprint at a higher pace than ordinary swimming? | D383 gives wading 90% of land speed. It sets no generic surface-swim sprint multiplier. | Use one surface pace for Beta. Evaluate a sprint separately for an aquatic hunter. | F2.1/R02d |
| [S51c](#s51) | Should changing medium itself carry a route cost? | D384 changes water cost for a failed food or hunt route. | Trial a four-unit water transition toll to discourage repeated bank crossings. Keep explicit hazard vetoes absolute. | F2.1 |
| [S52a](#s52) | Can a small dinosaur open a keeper door? | D536 defines fence breaches. F2.1 requires the body to fit. | Keep closed doors solid and route around the actual panel of an already open door. | F2.1/F3.1 fences |
| [S57a](#s57) | Should a dinosaur temporarily route around the spot where it heard fighting? | One danger place lasts one day. P1/P27/design D1 track individual attackers, with no graded edge surcharge. | Trial a mark only after witnessed harm, with a reachable feeder and exit always available. | F2.0/F2.5 |
| [S66a](#s66) | When a frightened dinosaur cannot escape, should it move to the farthest reachable place in the pen? | I1/P9/design D2 define the no-way-out response. D536 protects fences. | Use the reachable far point only while escape remains active, before any decided stand/guard response. Allocate zero extra flood-fill cells. | F2.6/F2.5 |
| [S76a](#s76) | Should a dinosaur carry a piece of its own food away from the feeder? | F2.4 supports eating at food sources and §3.5 excludes stealing and fetch. | Keep feeding in place for Beta. Add a single visible mouth item only if crowding at feeders needs it. | F2.4 |
| [S79a](#s79) | Should a mounted park dinosaur carry keeper supplies? | D487 names the mounts and has no inventory rule. | Keep storage on the keeper initially. Add panniers only with an owner-only access rule and a clear carrying job. | D487 riding |
| [S82b](#s82) | Should a keeper have to hold use to stroke an animal? | F2.6 grants trust for named acts and P13 gives a reason line. There is no ten-tick touch gesture. | Keep the tap for routine care. Trial hold-to-brush only for a distinct grooming interaction. | F2.6 |
| [S105a](#s105) | Should the tablet include written keeper notes? | B1/design D9 unlock observations and B2 lists park animals. | Offer one private note per observed species only if the tablet has room. Cap it at 512 characters and keep it off shared animal records. | Tablet |
| [S110a](#s110) | May a species map a named action to another existing clip? | F2.3 has data-driven idle pools and code chooses other clips. | Permit one validated alias per action with no recursive template language, so species can reuse existing clips. | F2.3 |
| [S141a](#s141) | Should near-view dinosaur pupils follow the keeper or change with mood? | F2.2 provides head look and eye appearance without a pupil motion rule. | Trial gaze alone on a compatible rig within 16 blocks. Reserve mood for existing body signals. | F2.2 |
| [S142a](#s142) | Should a dinosaur blink while awake? | The art list uses closed-eye layers for sleep/rest, with no general awake blink rule. | Trial the local timer near the viewer. Do not request a blink on a rig without the layers. | F2.3 |
| [S166a](#s166) | May a keeper stand on a stationary dinosaur's back? | F2.1 provides server hit parts, not walkable moving platforms. | Keep target-only parts outside D487. Seats give a predictable way to ride without a collision pass over 100 bodies. | F2.1 / D487 riding |
| [S167a](#s167) | Should individual body sections physically push keepers aside? | F2.1 specifies targetable parts without a per-part shove. | Keep ordinary collision until a tested paddock case needs deduplicated shoves. Do not apply a separate impulse for each leg. | F2.1 |
| [S169a](#s169) | Should arrows remain visible on the dinosaur that was hit? | Design D7 and F2.2/D485 show wounds and scars. No bone-attached projectile marks are specified. | Keep wounds alone for Beta. If tracking hits proves difficult, trial four local marks per animal before adopting a 24-arrow cap. | F2.2 |
| [S182a](#s182) | Should a juvenile dinosaur be able to play with a keeper-placed toy? | F2.5/D107 and I7 give young animals tag; §3.1 withheld toy play because the model is missing. | Keep tag for Beta and test one washable toy only if solitary juveniles need enrichment. Dye and collectible variants can wait. | F2.5 park enrichment |

### B. Improvements

| ID | Rule | Package | Cost at 100 animals |
| --- | --- | --- | --- |
| [S1b](#s1) | Use one generation for each species-data reload and replace derived movement lookups once before clients receive the resolved values. | M0.B00 | One replacement per changed species, zero per-animal polling. |
| [S2b](#s2) | Cache each resolved cosmetic variant for one reload generation and fall back to the validated base appearance with a named error if the override is broken. | M0.B00 | One lookup per variant load and zero per-animal polling. |
| [S19b](#s19) | Keep the existing species energy maximum authoritative on the server, and retain the remaining regeneration pause and energy across reload, and a rejected action spends zero and cannot restart the pause. | F2.4 | Two small values per active dinosaur, at most 100 restorations on load. |
| [S20b](#s20) | Use one active transport transition per animal, and resolve an unavailable request to a supported transport before entry, sample contacts after motion and rebuild transient latches on load. | F2.1 | One enum, one ownership test per active body and at most 100 resets on load. |
| [S23a](#s23) | Allow a node step only when its collision-top rise passes the motor's actual step limit (one block on the reference walker), and reject an unsupported centre when no valid foot support remains. | F2.1 | Bound the checks to the cells already visited by each budgeted node. No second search. |
| [S24a](#s24) | End a failed bed approach after at most 300 behaviour updates and clear incompatible requests on motion, injury or boarding so a settled animal stops and an interrupted animal wakes. | F2.4/F2.5 | A counter and predicate on each existing rest update, at most 100 checks. |
| [S41b](#s41) | Before species data resolves, use the normal water-contact test for one tick and then reevaluate with the animal's height. | F2.1 | At most one deferred comparison per newly loaded animal, or 100 on a herd load. |
| [S51b](#s51) | Validate every enabled medium price as finite and positive, cache the water-to-ground cost difference per profile, treat a closed medium as impassable and keep demo profiles out of runtime species lookups. | F2.1/M0.B00 | One check per configured edge type on reload. Up to one cached cost read per visited node. |
| [S53b](#s53) | Try the nearest valid start and use half the current footprint as goal tolerance, and cache wet and dry fit separately for one search. | F2.1 | One bounded start check and two cache kinds per budgeted search, independent of total herd population. |
| [S58b](#s58) | Mark impossible approaches ineligible before ranking, and keep a stationary hold distinct from cover, and a zero weight must never win. | F2.5 part B | At most eight eligibility checks per lone hunter decision, with no pack member scan. |
| [S61a](#s61) | Reuse an unchanged goal, and flag its remaining path when an edit intersects an eight-block corridor, and consume the flag inside the existing path quota. | F2.5 | At most two new fallback starts per herd per tick. Index remaining sections to avoid 100 full path scans on each edit. |
| [S62a](#s62) | Give each active path request one generation and discard a completion after the goal, world or owner changes. | F2.5 | One integer per requesting dinosaur, at most 100 comparisons on a herd-wide reset. |
| [S63b](#s63) | Record each failure’s expansion count, distance limit and termination reason, charging any 256-node diagnostic to the existing allowance and caching a certified closed non-food goal for 40 ticks alongside the 600-tick food exclusion. | F2.5 | At most two admitted herd fallbacks per tick. No additional flood fill for each of 100 animals. |
| [S64b](#s64) | Use the existing progress watchdog and live-only path state, clear it on reload and reset the failure timestamp on a resubmit, and show decaying diagnostic pressure separately from D2's failure count. | F2.5 | One timestamp and pressure value per active follower and no saved route. |
| [S81b](#s81) | For that snap, check the full movement box and centre support on the same tick, and if either fails, keep the old position and retry within the existing quota. | F2.5 | One bounded fit check per admitted snap, up to 100 only if every member reaches the final rung together. |
| [S108a](#s108) | Compare each declared attachment's transform before and after hierarchy collapse, failing the asset check if any required socket is lost. | F2.3 asset import | One comparison per socket during conversion. Zero runtime cost for 100 dinosaurs. |
| [S111b](#s111) | Extend the asset audit to reject a misspelled state/signal name once per asset generation, and clear the report when a corrected pack reloads. | F2.3 | One validation pass per changed rig and zero per-animal checks. |
| [S113b](#s113) | Give an active authored strike first claim on its named limb for the clip duration, releasing the claim on interruption or normal exit. | F2.3 | One ownership bit per active chain. No extra pose pass for a 100-animal herd. |
| [S114b](#s114) | Apply the existing species idle cooldown before drawing another long-interval flourish, and test one quiet animal over a 1,200-tick window. | F2.0/F2.3 | One existing idle timer per animal, no new scan for a group of 100. |
| [S115b](#s115) | Let dependent layers reuse one gait phase and restart edge per tick, easing requested playback speed by 0.2 of the error on each update. | F2.3 | One phase per visible animal and one scalar blend per dependent layer. No new server work. |
| [S118b](#s118) | For each repeated effect use one start, one stop and a stale expiry, and cancel immediately on removal, and make a one-shot emit only once at its resolved socket. | F2.3 | At most one small timer per active effect, with zero work after removal or expiry. |
| [S122b](#s122) | Admit at most one invitation call per animal per 40 ticks and one investigation call per 100 ticks, and phase invitation eligibility by animal ID without dropping an admitted species call (D349). | F2.3/F2.5 | One timestamp per active caller and one check on an existing play event, no extra neighbour scans. |
| [S123b](#s123) | Within D397’s existing 16-block reset, smooth medium changes, cap catch-up at four ticks and bound per-species gait playback above a small movement dead zone. | F2.3 | One comparison and clamp per visible gait update, at most 100 with all animals visible. |
| [S125b](#s125) | Use signed travel for the existing walk when backing steadily, and let the support-step solver win at weight 0.5 and use a turn dead zone around ±1.5°/tick. | F2.2/F2.3 | One dot product and two comparisons per visible animal, with no reverse clip requirement. |
| [S127b](#s127) | Keep the existing warning pose on the upper body during a slow walk above 0.015 blocks/tick, fading it out at the species run threshold. | F2.3 | One gate per visible warning animal and the existing blend, no new server evaluation. |
| [S130b](#s130) | Send one changed stance or activity value per tracking update, and initialize a new observer with current stance without replaying the previous transition. | F2.1/F2.3 | At most one changed-state record per animal per update. No per-bone broadcast for 100 tracked animals. |
| [S131b](#s131) | On the selected diagnostic animal only, record the last pass to write each watched bone channel and report the first conflicting write. | F2.3 | One selected animal and one bounded watch, with zero extra work on the other 99. |
| [S132b](#s132) | Allow one optional folding hock and a per-limb reach envelope or disabled reach, keeping the two-link default and the authored sole angle. | F2.2 | One extra joint solve only for eligible visible three-link legs inside D393's bands. |
| [S134b](#s134) | Allow one limb of a support pair to start a turn step at once and retarget a landing by at most half the remaining error per solve, and scale lift down for short steps. | F2.2 | One extra interpolation per swinging foot inside the active leg band, zero for distant legs. |
| [S137b](#s137) | Clamp off-axis pitch to the available neck range, choose the nearest equivalent yaw across ±180° and stabilize the head against one sample of body bob. | F2.2 | One angular clamp per visible neck link within the chain tier. No new collision scan. |
| [S146b](#s146) | Invalidate one species' cached textures and dependent pose data on asset reload, and release per-entity references on removal or level change. | F2.2 | At most 100 released references for a 100-animal unload. No per-frame rebuild. |
| [S150b](#s150) | On an invalid optional-part bound use the last valid posed-body bound for one frame and rebuild before the next cull, retaining the 204,800-block³ limit. | F2.2 | A fallback lookup on invalid input only. Reuse the same tick’s bound for all passes. |
| [S156b](#s156) | Phase the first cold exhalation by entity ID, and compare 56 calm and 34 active ticks without changing D500's between-jaws location. | F2.3 | A local deadline per nearby animal. No server particles or synchronized herd-wide burst. |
| [S160b](#s160) | Suppress repeat reports of the same bone crossing in one client tick, and preserve distinct crossings by different body parts. | F2.3 | One last-contact bit and tick per watched bone, read only for visible animals in water. |
| [S163a](#s163) | Reject ripple centres on dry or covered cells, share a 16-spray-per-tick client budget nearby, and expire idle effect records after 100 ticks. | F2.3 | At most 16 new spray particles per client tick for 100 swimmers. No per-chunk simulation grids. |
| [S164a](#s164) | Expire idle records for the standard particle path after 100 ticks and clear all tracked emitters on client level change. | F2.3 | One expiry per active emitter, zero retained records after leaving a 100-animal enclosure. |
| [S168b](#s168) | Resolve a missing optional hit locator to its nearest valid ancestor or the parent centre and record one warning per rig generation. | F2.1 | One precomputed fallback per part, no pose reports from 100 viewing clients or animals. |
| [S173b](#s173) | Deduplicate impact presentation by projectile identity and one impact sequence within the existing tracking event, and use the real projectile for damage. | F2.6/F2.3 | One local seen flag per visible projectile, zero additional packets per droplet. |
| [S184a](#s184) | Select one animal and one pass, record at most 1,500 ms of target and solved positions, and show the input, pin and resulting joint only for the selected limb. | F2.1/F2.3 debug tools | One short opt-in client buffer regardless of whether one or 100 animals are present. |
| [S186a](#s186) | Count camera and shadow submissions separately and log each distinct refusal once per asset reload, then clear both counters between captures. | F2.2 diagnostics | Two aggregate client counters and a set of distinct reasons, never 100 identical warnings. |

### C. Systems the paper does not carry

These systems have a merit verdict of **Theirs better** or **Gap** and no paper or comparison-design entry for the system.

| ID | System | What is missing |
| --- | --- | --- |
| [S4](#s4) | Gravity in unpowered flight | No class-specific ballistic gravity rule sets the fall of different-sized bodies. |
| [S8](#s8) | Float line and buoyancy | The paper decides when to switch gaits at the bank. It gives no equilibrium waterline or damping curve for a body already swimming. |
| [S10](#s10) | Encumbrance during travel | There is no load-to-speed, turn, stall or hanging-stiffness curve after a predator catches prey. |
| [S11](#s11) | Physical wind, drift and energy | There is no rule for wind drift, heading compensation or a wind-dependent energy cost. |
| [S12](#s12) | Species flight forms | No data profile distinguishes stall, bank, climb and dive response by flight form. |
| [S14](#s14) | Mass-based knockback resistance | There is no mass-based shove resistance for hatchlings versus adults. |
| [S21](#s21) | Hand-off between pilot and AI | There is no contract for preserving signed speed when the rider or AI takes over. |
| [S27](#s27) | Paralysis and input suppression | No general immobilization state suppresses travel and jump inputs. |
| [S32](#s32) | Powered flight, cruise and glide energy | No cruise, thrust or height-for-speed law is specified for the first flyer. |
| [S34](#s34) | Predictive aerial obstacle braking | No forward collision probe triggers braking before an aviary wall. |
| [S36](#s36) | Recovering after hitting an aviary wall | No post-impact flight state turns a trapped animal away from a wall. |
| [S38](#s38) | Terrain-generated ridge lift | No local terrain gradient supplies an updraft to a flyer. |
| [S39](#s39) | Visible wind on the body and wings | No cosmetic rule makes crosswind visible in a flying body or its wings. |
| [S40](#s40) | Wind compatibility and player controls | No wind provider, missing-provider fallback or user control is specified. |
| [S42](#s42) | Settling a slow wet flyer | There is no slow-wet-flyer hand-off from airborne to afloat. |
| [S43](#s43) | Skimming and plunging from flight | Surface skims and deliberate plunges have no entry rule. |
| [S48](#s48) | Stranded aquatic animal | No water-only stranding or return-to-water motion is specified. |
| [S52](#s52) | Doors and narrow openings | Closed-door access and open-panel clearance have no dinosaur-specific rule. |
| [S60](#s60) | Aerial hunting approaches | The flyer has no prey-specific orbit, stoop or escape manoeuvre. |
| [S61](#s61) | Reusing routes and invalidating them after edits | The paper gives no corridor rule for reusing or invalidating a live route after a block edit. |
| [S69](#s69) | Grip ownership, save and release on invalidation | The prey candidate has no ownership, cleanup or save/reconnect contract. |
| [S73](#s73) | Physical suspension of a carried body | No physical suspension or server-side pin is defined after a catch. |
| [S75](#s75) | Rendering the grip, held pose and digits | The prey candidate has no pose replication, visible contact or limb-ownership contract. |
| [S81](#s81) | Settling a body on safe support | No shared operation validates and centres a settling body on its final support. |
| [S84](#s84) | Free look while mounted | L1 retains seat and zoom controls but never defines steering-independent free look. |
| [S85](#s85) | Target lock, reticle and aim validation | The riding reference defines no aim lock, validated target retention or reticle. |
| [S86](#s86) | Development flight readout | The Debug Stick has no flight-transition failure readout. |
| [S93](#s93) | Rider speed-line overlay | No screen-space or world-space streak signal is defined for mounted speed. |
| [S95](#s95) | Live rider pose authoring | There is no interactive tool to fit a keeper pose to a species seat. |
| [S99](#s99) | Mounted health, hunger, stamina and attack HUD | There is no decided mounted health, stamina or ability display. |
| [S104](#s104) | Authoring field-guide page layouts | Tablet planning has no page-slot layout editor. |
| [S105](#s105) | Keeper's free-text species notes | The tablet has no private editable species notebook. |
| [S107](#s107) | Previewing alternate species appearances | The tablet has no way to compare previously observed species appearances. |
| [S118](#s118) | Gameplay event presentation and expiry | No general start, stop and expiry contract ties a gameplay event to local presentation. |
| [S136](#s136) | Torso springs and turn banking | The paper does not carry torso inertia or turn banking as a system. |
| [S139](#s139) | Wing root counter-rotation | No rule compensates wing roots for body bank and pitch. |
| [S140](#s140) | Multi-point floating-body attitude | No multi-point waterline fit determines a floating body's attitude. |
| [S142](#s142) | Blink timing and eyelids | No rule schedules awake blinks only on rigs with suitable eyelids. |
| [S145](#s145) | Name-triggered appearance overrides | No name-driven lookup overrides an individual's visible appearance. |
| [S152](#s152) | Wing membrane folding and ripple | No flight design specifies membrane creases and near-view deformation. |
| [S155](#s155) | Wing downwash over land and water | No wingbeat-to-ground or wingbeat-to-water disturbance is specified. |
| [S158](#s158) | Underwater exhalation bubbles | No marine exhalation cycle emits underwater bubbles for an awake animal. |
| [S161](#s161) | Low-flight surface disturbance | Low-flight spray and hover disturbances have no rule. |
| [S162](#s162) | Wingtip trails | No wingtip ribbon has a speed gate or history limit. |
| [S166](#s166) | Standing on an animal’s back | No rule lets a keeper stand on a grounded dinosaur's back. |
| [S167](#s167) | Physical shove from overlapping parts | No rule controls lateral pushes from overlapping hit parts. |
| [S185](#s185) | Offline joint reach inspector | No offline tool measures the reach cones of an individual rig joint. |

## Part 3. Checks

- Ledger rows: 774. Sum of the 186 system row counts: 774. Distinct assigned rows: 774.
- Unplaced rows: none. Duplicate assignments: none.
- Proposal items: 26 Decision, 40 Improve, 60 Later, 19 Needs art and 38 Not for Nublar. Table C contains 47 systems.
- “Take now” reconciliation: 250 rows, 164 Already in the plan and 86 new. Each entry points to its system and proposal letter.

### Every “Take now” row

| Ledger row | System | Disposition | Proposal |
| --- | --- | --- | --- |
| 2 | [S1](#s1) | Already in the plan | S1a |
| 3 | [S2](#s2) | Already in the plan | S2a |
| 4 | [S2](#s2) | new | S2b |
| 12 | [S8](#s8) | new | S8b |
| 27 | [S13](#s13) | Already in the plan | S13a |
| 29 | [S13](#s13) | Already in the plan | S13a |
| 30 | [S13](#s13) | Already in the plan | S13a |
| 31 | [S13](#s13) | new | S13b |
| 32 | [S13](#s13) | Already in the plan | S13a |
| 33 | [S14](#s14) | new | S14a |
| 34 | [S6](#s6) | Already in the plan | S6a |
| 35 | [S6](#s6) | Already in the plan | S6a |
| 40 | [S16](#s16) | Already in the plan | S16a |
| 44 | [S16](#s16) | Already in the plan | S16a |
| 45 | [S17](#s17) | Already in the plan | S17a |
| 48 | [S19](#s19) | Already in the plan | S19a |
| 50 | [S20](#s20) | Already in the plan | S20a |
| 51 | [S20](#s20) | new | S20c |
| 53 | [S20](#s20) | new | S20b |
| 55 | [S20](#s20) | new | S20b |
| 58 | [S20](#s20) | new | S20b |
| 59 | [S22](#s22) | Already in the plan | S22a |
| 60 | [S22](#s22) | Already in the plan | S22a |
| 62 | [S22](#s22) | Already in the plan | S22a |
| 64 | [S22](#s22) | Already in the plan | S22a |
| 65 | [S22](#s22) | Already in the plan | S22a |
| 67 | [S22](#s22) | Already in the plan | S22a |
| 68 | [S22](#s22) | Already in the plan | S22a |
| 69 | [S23](#s23) | new | S23a |
| 74 | [S24](#s24) | new | S24a |
| 76 | [S24](#s24) | new | S24a |
| 77 | [S24](#s24) | new | S24a |
| 78 | [S20](#s20) | new | S20b |
| 80 | [S19](#s19) | new | S19b |
| 88 | [S19](#s19) | new | S19b |
| 90 | [S19](#s19) | new | S19c |
| 91 | [S19](#s19) | new | S19b |
| 93 | [S28](#s28) | Already in the plan | S28a |
| 94 | [S28](#s28) | Already in the plan | S28a |
| 95 | [S29](#s29) | Already in the plan | S29a |
| 159 | [S41](#s41) | Already in the plan | S41a |
| 160 | [S41](#s41) | Already in the plan | S41a |
| 161 | [S41](#s41) | new | S41b |
| 163 | [S41](#s41) | Already in the plan | S41a |
| 164 | [S41](#s41) | Already in the plan | S41a |
| 168 | [S44](#s44) | new | S44a |
| 170 | [S8](#s8) | Already in the plan | S8a |
| 171 | [S8](#s8) | Already in the plan | S8a |
| 184 | [S47](#s47) | Already in the plan | S47a |
| 198 | [S51](#s51) | Already in the plan | S51a |
| 200 | [S51](#s51) | Already in the plan | S51a |
| 201 | [S51](#s51) | Already in the plan | S51a |
| 203 | [S53](#s53) | Already in the plan | S53a |
| 204 | [S53](#s53) | Already in the plan | S53a |
| 205 | [S52](#s52) | new | S52a |
| 206 | [S23](#s23) | new | S23a |
| 207 | [S23](#s23) | new | S23a |
| 208 | [S54](#s54) | Already in the plan | S54a |
| 212 | [S51](#s51) | new | S51c |
| 213 | [S51](#s51) | new | S51c |
| 218 | [S47](#s47) | Already in the plan | S47a |
| 223 | [S51](#s51) | Already in the plan | S51a |
| 224 | [S57](#s57) | new | S57a |
| 226 | [S58](#s58) | Already in the plan | S58a |
| 228 | [S51](#s51) | new | S51b |
| 230 | [S58](#s58) | new | S58b |
| 231 | [S51](#s51) | new | S51b |
| 232 | [S59](#s59) | Already in the plan | S59a |
| 234 | [S59](#s59) | Already in the plan | S59a |
| 235 | [S59](#s59) | Already in the plan | S59a |
| 238 | [S58](#s58) | Already in the plan | S58a |
| 240 | [S58](#s58) | Already in the plan | S58a |
| 243 | [S58](#s58) | Already in the plan | S58a |
| 245 | [S58](#s58) | Already in the plan | S58a |
| 246 | [S58](#s58) | new | S58b |
| 251 | [S53](#s53) | new | S53b |
| 252 | [S53](#s53) | new | S53b |
| 253 | [S61](#s61) | new | S61a |
| 255 | [S61](#s61) | new | S61a |
| 257 | [S52](#s52) | new | S52a |
| 258 | [S23](#s23) | new | S23b |
| 259 | [S62](#s62) | new | S62a |
| 264 | [S63](#s63) | new | S63b |
| 265 | [S63](#s63) | Already in the plan | S63a |
| 266 | [S63](#s63) | new | S63b |
| 267 | [S63](#s63) | new | S63b |
| 268 | [S63](#s63) | new | S63b |
| 269 | [S63](#s63) | Already in the plan | S63a |
| 270 | [S64](#s64) | Already in the plan | S64a |
| 273 | [S64](#s64) | new | S64b |
| 275 | [S65](#s65) | Already in the plan | S65a |
| 279 | [S66](#s66) | new | S66a |
| 284 | [S64](#s64) | Already in the plan | S64a |
| 285 | [S64](#s64) | new | S64b |
| 365 | [S81](#s81) | Already in the plan | S81a |
| 382 | [S82](#s82) | new | S82b |
| 414 | [S94](#s94) | Already in the plan | S94a |
| 463 | [S108](#s108) | new | S108a |
| 468 | [S110](#s110) | new | S110a |
| 470 | [S111](#s111) | Already in the plan | S111a |
| 471 | [S111](#s111) | new | S111b |
| 474 | [S112](#s112) | Already in the plan | S112a |
| 476 | [S112](#s112) | Already in the plan | S112a |
| 477 | [S112](#s112) | Already in the plan | S112a |
| 478 | [S113](#s113) | Already in the plan | S113a |
| 479 | [S113](#s113) | Already in the plan | S113a |
| 480 | [S113](#s113) | Already in the plan | S113a |
| 481 | [S113](#s113) | Already in the plan | S113a |
| 482 | [S114](#s114) | Already in the plan | S114a |
| 483 | [S114](#s114) | Already in the plan | S114a |
| 484 | [S114](#s114) | Already in the plan | S114a |
| 485 | [S114](#s114) | Already in the plan | S114a |
| 486 | [S114](#s114) | Already in the plan | S114a |
| 487 | [S113](#s113) | Already in the plan | S113a |
| 488 | [S115](#s115) | new | S115b |
| 489 | [S115](#s115) | new | S115b |
| 490 | [S115](#s115) | Already in the plan | S115a |
| 491 | [S113](#s113) | new | S113b |
| 493 | [S114](#s114) | new | S114b |
| 498 | [S117](#s117) | Already in the plan | S117a |
| 500 | [S118](#s118) | Already in the plan | S118a |
| 501 | [S118](#s118) | new | S118b |
| 502 | [S118](#s118) | new | S118b |
| 505 | [S119](#s119) | Already in the plan | S119a |
| 506 | [S119](#s119) | Already in the plan | S119a |
| 508 | [S119](#s119) | Already in the plan | S119a |
| 509 | [S119](#s119) | Already in the plan | S119a |
| 512 | [S82](#s82) | Already in the plan | S82a |
| 518 | [S122](#s122) | new | S122b |
| 521 | [S122](#s122) | Already in the plan | S122a |
| 523 | [S122](#s122) | Already in the plan | S122a |
| 525 | [S122](#s122) | Already in the plan | S122a |
| 528 | [S123](#s123) | Already in the plan | S123a |
| 529 | [S123](#s123) | new | S123b |
| 530 | [S123](#s123) | Already in the plan | S123a |
| 531 | [S123](#s123) | new | S123b |
| 532 | [S123](#s123) | Already in the plan | S123a |
| 534 | [S125](#s125) | Already in the plan | S125a |
| 535 | [S125](#s125) | new | S125b |
| 536 | [S125](#s125) | Already in the plan | S125a |
| 539 | [S126](#s126) | Already in the plan | S126a |
| 541 | [S126](#s126) | Already in the plan | S126a |
| 542 | [S126](#s126) | Already in the plan | S126a |
| 543 | [S126](#s126) | Already in the plan | S126a |
| 545 | [S126](#s126) | Already in the plan | S126a |
| 549 | [S127](#s127) | new | S127b |
| 551 | [S127](#s127) | Already in the plan | S127a |
| 552 | [S125](#s125) | new | S125b |
| 554 | [S123](#s123) | Already in the plan | S123a |
| 555 | [S123](#s123) | new | S123b |
| 556 | [S125](#s125) | Already in the plan | S125a |
| 570 | [S129](#s129) | Already in the plan | S129a |
| 577 | [S130](#s130) | Already in the plan | S130a |
| 578 | [S130](#s130) | new | S130b |
| 579 | [S130](#s130) | Already in the plan | S130a |
| 582 | [S131](#s131) | Already in the plan | S131a |
| 583 | [S131](#s131) | Already in the plan | S131a |
| 584 | [S131](#s131) | new | S131b |
| 585 | [S131](#s131) | Already in the plan | S131a |
| 586 | [S132](#s132) | Already in the plan | S132a |
| 587 | [S133](#s133) | Already in the plan | S133a |
| 588 | [S133](#s133) | Already in the plan | S133a |
| 589 | [S133](#s133) | Already in the plan | S133a |
| 591 | [S133](#s133) | Already in the plan | S133a |
| 592 | [S134](#s134) | new | S134b |
| 593 | [S134](#s134) | Already in the plan | S134a |
| 594 | [S134](#s134) | Already in the plan | S134a |
| 595 | [S134](#s134) | new | S134b |
| 596 | [S134](#s134) | new | S134b |
| 597 | [S134](#s134) | new | S134b |
| 598 | [S132](#s132) | Already in the plan | S132a |
| 599 | [S132](#s132) | new | S132b |
| 600 | [S132](#s132) | Already in the plan | S132a |
| 601 | [S132](#s132) | new | S132b |
| 602 | [S132](#s132) | new | S132b |
| 604 | [S135](#s135) | Already in the plan | S135a |
| 605 | [S135](#s135) | Already in the plan | S135a |
| 606 | [S135](#s135) | Already in the plan | S135a |
| 607 | [S135](#s135) | Already in the plan | S135a |
| 609 | [S136](#s136) | Already in the plan | S136a |
| 611 | [S137](#s137) | Already in the plan | S137a |
| 612 | [S137](#s137) | new | S137b |
| 613 | [S137](#s137) | Already in the plan | S137a |
| 615 | [S137](#s137) | new | S137b |
| 616 | [S137](#s137) | new | S137b |
| 617 | [S138](#s138) | Already in the plan | S138a |
| 618 | [S138](#s138) | Already in the plan | S138a |
| 619 | [S138](#s138) | Already in the plan | S138a |
| 621 | [S138](#s138) | Already in the plan | S138a |
| 622 | [S138](#s138) | Already in the plan | S138a |
| 626 | [S128](#s128) | Already in the plan | S128a |
| 640 | [S143](#s143) | Already in the plan | S143a |
| 642 | [S144](#s144) | Already in the plan | S144a |
| 643 | [S144](#s144) | Already in the plan | S144a |
| 648 | [S144](#s144) | Already in the plan | S144a |
| 651 | [S146](#s146) | Already in the plan | S146a |
| 652 | [S131](#s131) | Already in the plan | S131a |
| 661 | [S148](#s148) | Already in the plan | S148a |
| 663 | [S146](#s146) | new | S146b |
| 664 | [S131](#s131) | Already in the plan | S131a |
| 667 | [S150](#s150) | Already in the plan | S150a |
| 670 | [S151](#s151) | Already in the plan | S151a |
| 671 | [S151](#s151) | Already in the plan | S151a |
| 672 | [S151](#s151) | Already in the plan | S151a |
| 677 | [S153](#s153) | Already in the plan | S153a |
| 678 | [S154](#s154) | Already in the plan | S154a |
| 679 | [S154](#s154) | Already in the plan | S154a |
| 680 | [S154](#s154) | Already in the plan | S154a |
| 681 | [S154](#s154) | Already in the plan | S154a |
| 682 | [S154](#s154) | Already in the plan | S154a |
| 685 | [S156](#s156) | Already in the plan | S156a |
| 686 | [S156](#s156) | new | S156b |
| 687 | [S156](#s156) | Already in the plan | S156a |
| 688 | [S157](#s157) | Already in the plan | S157a |
| 689 | [S157](#s157) | Already in the plan | S157a |
| 691 | [S159](#s159) | Already in the plan | S159a |
| 692 | [S160](#s160) | Already in the plan | S160a |
| 693 | [S160](#s160) | Already in the plan | S160a |
| 695 | [S160](#s160) | Already in the plan | S160a |
| 696 | [S160](#s160) | Already in the plan | S160a |
| 697 | [S160](#s160) | Already in the plan | S160a |
| 705 | [S163](#s163) | new | S163a |
| 709 | [S163](#s163) | new | S163a |
| 710 | [S163](#s163) | new | S163a |
| 712 | [S164](#s164) | new | S164a |
| 713 | [S165](#s165) | Already in the plan | S165a |
| 714 | [S165](#s165) | Already in the plan | S165a |
| 715 | [S165](#s165) | Already in the plan | S165a |
| 716 | [S165](#s165) | Already in the plan | S165a |
| 717 | [S165](#s165) | Already in the plan | S165a |
| 718 | [S165](#s165) | Already in the plan | S165a |
| 721 | [S168](#s168) | new | S168b |
| 725 | [S168](#s168) | Already in the plan | S168a |
| 729 | [S170](#s170) | Already in the plan | S170a |
| 730 | [S170](#s170) | Already in the plan | S170a |
| 733 | [S171](#s171) | Already in the plan | S171a |
| 736 | [S171](#s171) | Already in the plan | S171a |
| 737 | [S171](#s171) | Already in the plan | S171a |
| 738 | [S173](#s173) | Already in the plan | S173a |
| 739 | [S173](#s173) | Already in the plan | S173a |
| 741 | [S119](#s119) | Already in the plan | S119a |
| 749 | [S179](#s179) | Already in the plan | S179a |
| 761 | [S184](#s184) | new | S184a |
| 762 | [S184](#s184) | new | S184a |
| 763 | [S184](#s184) | new | S184a |
| 764 | [S184](#s184) | new | S184a |
| 767 | [S184](#s184) | new | S184a |
| 771 | [S111](#s111) | Already in the plan | S111a |
| 773 | [S186](#s186) | new | S186a |
| 774 | [S186](#s186) | new | S186a |
