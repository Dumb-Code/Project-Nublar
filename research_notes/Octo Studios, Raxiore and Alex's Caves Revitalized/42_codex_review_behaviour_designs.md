# Codex review — behaviour, combat, creatures and herbivores

**Verdict — keep the research and revise the designs before implementation.** The useful optimizations are the reduced chase replanning, resumable searches, bounded failure lists and reuse of existing sensor results. Several proposed implementations undermine those savings or introduce gameplay regressions.

The existing scratch build reports **368 passing tests across 67 suites**. Those results establish that the tested helpers work under their supplied inputs. Several of the most serious faults occur where those helpers would connect to Minecraft and Nublar.

Five areas need attention first.

| Priority | Area | Principal risk |
|---|---|---|
| Critical | Java integration | Proposed changes that will not compile or initialize correctly |
| Critical | Combat and movement | Server exceptions, incorrect hits and attacks through obstacles |
| Critical | Persistence | Lost egg identity, extra bleeding damage and inconsistent recovery |
| High | Behaviour | Stalking, retreat and feeding contradict accepted decisions |
| High | Performance | Synchronized searches and candidate checks exceed stated costs |

## Reading the findings

**[C]** Checked in the code, source data or directly against the documented decision.  
**[S]** Suspected integration or runtime fault requiring further verification.

The numbers `31` through `38` refer to the corresponding design files. `B` means `docs/plan/engineering-backlog.md`, `L` means `lead-words.md`, `R` means the Octo Studios final report and `14` means `14_animation_clips.md`. Other references use their source filenames. Line numbers refer to the versions reviewed.

## 1. Critical — compilation, crashes and permanent state

- **[C] 31 A5, 1147–1179, 1334 — Meal superclass replacement breaks Java construction.** `Eat.java:40–42` and `EatFromMeatFeeder.java:55–57` call `super(delayTicks)` while `ClipTimedMeal` has only a zero-argument constructor. Remove the old delay constructors and update every caller.
- **[C] 31 A5, 1141–1165 — Meal initialization can be skipped.** `Eat.java:87–89` and `EatFromMeatFeeder.java:140–145` override `start` without calling the new superclass. Animals can use the dummy four-tick clock or retain the previous completed state. Make clock initialization mandatory and move subclass setup to a separate hook.
- **[C] 36 CO1, 505–511 — Removed blood tracking remains in executable instructions.** `36:168–249` defines no `trail()` and `36:1798`, `L:61`, `R:205` remove the feature. The proposed call cannot compile and its GameTest requires the rejected mechanic. Delete both and retain D712.
- **[C] 37 G1, 68 — Removing `ChargeFlag` breaks existing GameTests.** `LeafBreakGameTests.java:10,362,404,451,487,523,564` imports or calls it. Migrate those callers to the actual charging state before removing the helper.
- **[C] 37 G7, 1807–1826 — The proposed insertion redeclares `goal`.** `ChaseWalk.java:118–121` already declares it. The literal insertion fails compilation. Reuse the existing local and place the throttle immediately before path creation.
- **[C] 37 G1, 129–130, 571–585 — A sufficiently slowed Triceratops can throw on the server.** `MobEffects.java:22–26`, `RangedAttribute.java:35–36`, `GroundSpeed.java:79–81` and `Dinosaur.java:2753–2754` permit zero speed. Refuse the charge before constructing its rules when effective speed is zero.
- **[C] 37 G3, 1052–1067 — A stolen egg loses its identity and origin.** `PlacedEggEntity.java:154–178,499–518` and `EggHatch.java:30–60` use the egg identity, origin and placer during hatching. Recreating only the stack and remaining ticks can change the resulting animal. Transfer the complete persistent egg state.
- **[C] 37 G3, 1054–1067 — Nest and laboratory eggs have different progression rules.** `B:8386,8392,8489,8495` and `species/triceratops.json:33–34` distinguish incubation, parentage and growth. A recovered nest egg must return with its original clock, parent information and origin.
- **[C] 37 G3, 1054–1057 — Egg transfer has no transactional failure handling.** `PlacedEggEntity.java:292–293,465–472,580–589` distinguishes shells and valid eggs. A failed replacement can lose the egg or permit an invalid pickup. Exclude shells and retain ownership until successful placement.
- **[C] 36 CO1, 190–219 — Reload advances bleeding.** Only clot units are saved. `nextPulse` defaults to zero, so every reload can immediately apply another 40-tick pulse. Persist the bounded remaining delay and restore it alongside the units.
- **[C] 36 CO1, 59, 190–209, 239–247, 491–500 — Both bleeding configuration switches are ineffective.** The shown wound and damage paths ignore them. Users can disable lethal bleeding and still lose an animal. Gate wound creation and damage, and clamp nonlethal loss.
- **[C] 37 G1/G2, 652–667, 949–954, 1017–1020 — Movement probes can read unloaded terrain.** `Level.java:202–208,357–363` and `JumpEdge.java:603–611` expose the relevant block access. A running animal near a chunk boundary can trigger unwanted chunk work. Reuse the loaded-area checks in `PathFollow.java:641–653`, including the hazard-check margin.
- **[C] 31 A7, 1818–1828, 1867, 1893–1900 — Any dinosaur vehicle is treated as the intended parent.** `Entity.java:2433–2440` permits forced riding and `HerdYoung.java:22–31` does not preserve this relationship as proposed. A reload or another passenger mechanic can attach or eject the wrong animal. Track the carrier identity and ride ownership explicitly.
- **[C] 31 A7, 1885–1889, 1984–1996 — The proposed dismount can leave a calf falling or inside its parent.** `Entity.java:2235–2248` tests suffocation near the eyes and `LivingEntity.java:2327–2348` has established dismount handling. Use `DismountHelper.java:80–105` to validate support, hazards and the complete passenger bounds.
- **[S] 37 G1/G2 and 33:1330–1338 — Sedation could leave an active charge or leap suspended.** `LivingEntity.java:3058–3065` can suppress AI while `BodyOperations.java:78–104` retains movement state. Explicitly cancel active strikes and movement when sedation takes control, then test waking.
- **[S] 38 H3, 850 — Adding another `CloneVariation` record component risks broken constructors and lost traits.** `CloneVariation.java:31–41,92–96` and `VitiligoRoll.java:146–161` have existing construction and copy paths. An optional codec only addresses deserialization. Update every constructor and copy path or defer the unapproved trait.

## 2. High — combat, charging and hunting

- **[C] 37 G1, 671–686 — The ram tests a translated body box instead of the horns.** `Dinosaur.java:827–847`, `TriceratopsEntity.java:19–32` and `B:5289,8046,8246` require horn contact. Targets beside the frill or above the horns can be hit. Sweep the baked horn geometry between consecutive poses, resolve multipart roots and deduplicate victims.
- **[C] 37 G1, 671–686 — Ram damage has no intervening-solid cutoff.** The movement collision can stop the body while the translated hit box reaches through a barrier. Clip the horn sweep at the first obstructing collision before applying damage.
- **[C] 37 G1, 74, 233–238, 621, 640–643 — A bluff can cause real damage and break blocks.** All RUN phases set charging and invoke the strike. `B:8046,8079–8083,8246` requires harmless bluffs. Give the operation an explicit harmless mode and calculate braking before the stopping line.
- **[C] 37 G1, 626–632, 672–678 — Movement and visible horn direction can disagree.** `Dinosaur.java:2659–2672` eases rotation and `ServerEntity.java:124–129` transmits the resulting yaw. The strike uses a separate raw heading. Use one authoritative heading for movement, contact and the rendered pose.
- **[C] 37 G1, 652–667 — The safety check samples the stopping box while overlooking hazards crossed on the way.** `B:8170,8299` requires both front feet to avoid dangerous drops, lava and powered fences. Check the swept braking corridor and actual support height.
- **[C] 37 G1, 652–667 — Legal drops and unpowered fences are mishandled.** `BlockReads.java:162–190,603–614` and `BodyFit.java:194–207` show the existing distinction between support, fit and hazards. Reuse the movement drop limit and the fence's power test so the planned two-block descent remains possible.
- **[C] 37 G1, 289–303, 615–621 — A charging animal can keep steering toward an unseen target.** `B:8045,8179` requires follow-range limits and last-seen behaviour. Freeze the missed target position, enforce the overshoot limit once and end pursuit outside follow range.
- **[C] 37 G1, 41–45, 532 — Reload cancellation silently replaces D992.** `B:8046,8246` requires preserving which bodies were struck. Runtime entity IDs cannot provide that guarantee across reloads. Save stable victim UUIDs with the operation or explicitly revise the persistence decision.
- **[C] 36 CO6, 1393–1397 versus 37 G1, 71, 521–534, 578, 614–642 — Run-up damage is disconnected from the charge.** The promised `runStart` field is absent and the strike receives no run-up context. Capture the start on entering RUN and supply the measured distance and speed to the first-contact calculation.
- **[C] 36 CO6, 1347–1355, 1393–1400 — The damage calculation uses normal running speed.** The approved charge is 0.32 blocks per tick while ordinary running is 0.20 (`37:51`, `L:57`). The speed contribution saturates at 62.5% of charge speed. Use the effective charge maximum and test actual travel to horn contact.
- **[C] 36 CO6, 1400 versus 37:54 — The 6-block and 16-block scenarios do not guarantee those run-up distances.** Adult horns reach 3.46 blocks forward. Measured contact therefore occurs substantially earlier than centre-to-centre distance suggests. Set up the tests using travelled distance.
- **[C] 37 G1/G2, 587–588, 1011–1014 — Forced movement bypasses normal running input.** `HerdMoveControl.java:357–362,671–674,947–950` and `Dinosaur.java:2884–2891` use movement state for stamina. Charging and pouncing can become unusually cheap. Charge stamina from the active operation and actual motion as required by `B:6227,6232,7729`.
- **[C] 37 G2, 721, 990–1004 — Pounce planning does not enforce its declared range.** A target merely outside combined body width is accepted. `B:7608,7678` requires the 3-to-8-block window, spring-distance limit and available approved clip. Check all three at planning and take-off.
- **[C] 37 G2, 799–809, 1017–1020 — A valid arc can still end in an unsafe landing.** A positive-rise limit does not bound a negative drop, and landing support alone misses planned obstruction and bite conditions (`B:7678,7758`). Apply the existing drop, fence, hole and reachable-bite checks.
- **[C] 37 G2, 730–732, 849–850 — The second arc can change the flight duration after animation speed was synchronized.** The raptor can land while visibly airborne. Include the GeckoLib blend and retain or resynchronize the revised flight duration.
- **[C] 38 H1, 54–62, 498–531 — The stalking behaviour contradicts the lead's answers.** `L:57–59`, `R:202,215` and `38:2157–2159` select cover when available, conditional retreat and no roar after a stalk. The proposed behaviour retains the warning, omits cover and supplies only part of the retreat decision. Complete those transitions before enabling H1.
- **[C] 38 H1, 498–510 — Every player hunt receives the same stalking defaults.** The species switch, D709 hunt style, gene-dependent spring distance and temperament are missing from construction (`B:7608–7610`). Gate startup and pass the actual animal's rules.
- **[C] 38 H1, 518–538, 573–581 — A hunter can follow a concealed player using live coordinates while its watchdog is disabled.** `B:7660–7665` supplies lost-prey handling. Transfer to D712 when sight breaks and suspend the watchdog only during an intentional visible stare.
- **[C] 38 H1, 498–510, 542–546 — Target changes inherit the previous player's position and nerve.** `B:7664` allows switching prey. Bind the stalk to the target UUID and reset position history and state on a change.
- **[C] 38 H1, 527–530, 602–610 — Retreat can leave the hunter approaching the player.** `giveGround` returns while any walk target exists, including the previous chase (`ChaseWalk.java:67–71,100–106`). Replace the owned chase target when entering retreat.
- **[C] 38 H1, 56, 62, 586–599 — Nearby hunters are counted without establishing pack membership.** Unrelated animals can increase courage, while the announced shared attack and flank handling are missing (`B:7586–7594`). Use the existing pack identity, leader and slots.
- **[C] 36 CO2, 541, 743–749 versus 38 H2, 653 — Hunt selection and continuation use incompatible strength tests.** `Dinosaur.java:2443–2484`, `CarnivoreDinosaur.java:61,83–85` and D1086 at `B:13408` require the same comparison. A hunter can select prey and abandon it immediately. Centralize the switched score.
- **[C] 36 CO2, 602–605, 622–646 versus 36 CO3, 775 — The fight estimate assumes a fixed incoming blow and identical dinosaur strike rates.** `CombatRules.java:16–29` applies armour according to actual damage. Heavy armour and slow heavy attackers are misranked. Compute expected damage against the specific opponent and use the species' effective attack interval.
- **[C] 38 H2, 651–653 — The proposed group sum ignores the two different group rules.** `B:7644,7683` caps the attacking pack at four times leader threat and counts defending adults only for standing herds within eight blocks. Reuse those two bounded calculations.
- **[C] 36 CO2/CO3, 540, 775, 1799–1800 — The defaults still describe decisions as pending.** `L:61` and `R:206–208` accept fight-time judgement and adaptive spacing. Keep rollout switches if needed, but align the intended final defaults and acceptance tests with those answers.
- **[C] 36 CO3, 837–841 — Strike pauses exceed the report's seven-second maximum.** A Brachiosaurus can produce `80 × 1.3 + 100 = 204` ticks, or 10.2 seconds (`R:208`). Clamp the final result to the agreed range.
- **[C] 36 CO3, 896–906 — `BiteAttack(20)` retains a fixed damage delay.** `B:5289–5292,5511` requires clip markers, blend and recovery. A shorter cooldown does not correct a bite landing before or after the jaw closes. Put tempo around the marker-driven attack scheduler.
- **[C] 36 CO3, 771, 901–903 — An incoming hit that does not stop the attack never resets impatience.** The implementation covers outgoing hits and stopped attacks only. Route accepted incoming damage through the same tempo transition.
- **[C] 36 CO3 versus 38 H3, 843 — The new timing omits temperament and pack contact slots.** `B:7685` spaces pack hits by 20 ticks so vanilla accepts the damage. Apply personality to the preferred interval and reserve the actual contact tick centrally.
- **[C] 36 CO4, 1033–1048, 1057–1065 — A learned dodge adjustment can snap the attack heading.** `B:5497–5501,5508,5535` limits turning and uses the striking bone's reach. Bound the adjustment by permitted turn rate, lock time and the selected attack geometry.
- **[C] 36 CO5, 1283–1287 — `isValidTarget` alone bypasses fight-specific player protections.** `Dinosaur.java:2463–2470`, `B:8174–8176,12742` require additional gates. A protected player can become the retaliation target. Reuse the full fight-target decision.
- **[C] 36 CO7, 1419–1423, 1472–1492, 1651–1656 — Server polling loses fast button presses and can release a busy attack.** A press and release between ticks become indistinguishable from no press. Queue validated input edges using `VehicleKeys.java:127–170` and associate them with the current controlling rider.
- **[C] 36 CO7, 1421–1423, 1651–1656 versus 37:73 — Hold completion and second-tap cancellation are missing.** The dispatch has no cancel transition and can release before the 40-tick windup (`14:1207`). Route cancellation before the busy check and finish holds against the actual clip state.
- **[S] 36 CO7, 1423–1425 — Mounted attacks may also trigger vanilla use or attack.** `Minecraft.java:1939–1962` processes ordinary input and `KeyList.java:15,68–76,123–130` is vehicle-specific. Verify consumption on both loaders and share the existing key-label code through a small public adapter.

## 3. High — feeding, rest, water and everyday AI

- **[C] 31 A1, 310–323 — The suggested insertion follows a return expression.** `SetWalkTargetToFoodItem.java:58–62` returns the home test directly. Convert it to an early rejection before adding the failure check.
- **[C] 31 A1, 313–326 — Failed item pursuit clears unrelated navigation.** `Dinosaur.java:2956–2960` runs multiple need behaviours that share `WALK_TARGET`. A failed steak can erase a valid feeder or water walk. Clear only a target owned by the failing behaviour, using `ChaseWalk.follows` as the pattern.
- **[C] 31 A1, 163–174, 313–326 — A refused path search can become a failed food target.** `ChaseWalk.java:118–138` already distinguishes budget refusal from genuine failure. Under load animals can blacklist reachable food. Record the actual path result and exclude refusal time from failure accounting.
- **[C] 31 A1, 40–44, 340 — The interim skip list differs from F2.13 and makes reopening a gate optional.** `B:6656–6659,6826` requires a 64-entry ring, retry policy and a prompt retry after a terrain change. Share the final facility or explicitly limit the temporary repair.
- **[C] 31 A1/A2/A5, 313–326, 582, 1334 — A nearby steak can still be eaten through a fence.** `Eat.java:64–65` tests body distance, while `B:6698–6699` requires a clear head and neck route. Use one contact and obstruction test for all food sources at the bite marker.
- **[C] 31 A2, 362–366, 415–420, 459–476 — Hatchling drink searches can return zero cells.** At the planned 8% scale a raptor needs a 0.128-block offset with 0.06 slack. A centred one-cell grid offers zero or at least one block (`B:4155–4158`). Preserve grid tolerance or add a continuous final approach.
- **[C] 31 A2, 467–490, 582 — The nearest geometric cell in each sector is selected before physical validity.** All six can be blocked while a slightly farther valid cell exists. Keep the nearest legal candidate per sector using the existing feeding-position validation.
- **[C] 31 A2, 582 — Multi-goal path completion does not guarantee mouth alignment.** `PathSearch.java:648–653,672–674` raises tolerance for wide animals and can produce partial paths. Validate the final endpoint and perform a short positioning step before starting the meal.
- **[C] 31 A2, 582 — Moving the desired standing spot alone leaves old feeding rules active.** `EatFromMeatFeeder.java:69–97` assumes proximity and `Drink.java:62–71` bypasses the normal reach check in water. Apply the same contact rules to candidate selection, arrival and consumption.
- **[C] 31 A5, 1167–1179 — The meal clock counts behaviour callbacks instead of elapsed server ticks.** `docs/java-best-practices.md:308–313` and `B:4914,4962` allow reduced brain cadence. A distant animal can chew for several times the clip length. Use a server start time and process crossed markers exactly once.
- **[C] 31 A5, 1022–1029, 1167–1179 — The first serving is forced even when `wantsMore` is false.** Existing `Eat.java:73–83` feeds before shrinking. Two animals or a removed source can receive incorrect credit. Recheck the source, diet and contact, consume successfully, then award hunger once.
- **[C] 31 A5, 955, 1177–1179, 1334 — A hit does not interrupt the proposed meal.** `shouldKeepRunning` checks only the completion flag and nothing calls the proposed lift delay. Connect accepted damage, fear and lost contact to cancellation and recovery.
- **[C] 31 A5, 1334 — Retaining `Drink` retains the old full refill.** `Drink.java:38–40,96–112` still uses the delayed superclass and calls `DinoNeedsUtils.drink`. Remove that completion path when adding incremental drinking, preserving partial progress as required by `B:6703`.
- **[C] 31 A5, 952, 966, 1334 — A synchronized meal flag cannot tell a newly arrived player which frame to show.** `DinoAnimator.java:342–388` and `B:5282–5290` require a clip identity, start tick and blend. Reuse the planned server-owned pose state.
- **[C] 31 A3, 599, 741–756, 799–804, 908–913 — The bathing implementation omits species preference and existing movement restrictions.** `Dinosaur.java:3033–3038` and `YoungGuard.java:446–459` already gate ordinary wandering. Apply the same override, juvenile, terrain and species checks.
- **[C] 31 A3, 810–831 — Losing a walk while wading is treated as arrival.** `Dinosaur.isIdle` at `Dinosaur.java:3448` checks pose flags only. Animals can remain in the bathing state on dry ground or during urgent needs. Require the selected destination, reevaluate water and needs, and provide an exit.
- **[C] 31 A7, 1822–1835, 1853–1857, 1972–1974, 2000 — Climbing competes with bank rescue and can suppress following during cooldown.** `SeekBank.java:135–154,201–216` already owns these walks. Give rescue priority, clear failed climb navigation and suppress following only during an active eligible climb.
- **[C] 31 A8, 2184–2186, 2209–2217, 2259–2264, 2285–2294 — Perch capacity is checked too early.** Several parrots can approach the same apparently empty back, and a newly tamed bird can remain assigned. Reserve or revalidate slots, passenger state, range and wild status on landing.
- **[C] 31 A9, 2400–2405, 2471, 2553–2558 — A refused one-shot loses the shake event.** `DinoOneShots.java:103–109` can reject a lower-priority action while `AnimationChoice.java:40–42` still supplies random shakes. Retain the pending request until accepted and remove the competing random trigger.
- **[C] 31 A9, 2405 — The shake timer declares the animal dry after 15 seconds.** D368 at `B:7242–7245` gives individual body parts 20–60 seconds with environmental modifiers. Keep shake eligibility separate from the authoritative wetness state.
- **[C] 36 CO1, 504 — Permitting rest does not make a healthy-stamina wounded animal rest.** `HerdNeeds.java:220–234` and `Rest.java:38–51,67–71` contain separate start and continuation checks. Share a safe-wound predicate across all three.
- **[C] 36 CO1, 366–370, 401–402, 484–486 — Trail spacing changes can generate a mark behind a stationary animal.** Three accumulated blocks at spacing four become a negative first offset when spacing falls to 2.5. Normalize the remainder and reset sampling across water, wound closure and discontinuities.

## 4. High — herd behaviour, genetics and multiplayer

- **[C] 38 H2, 632, 738–743, 760, 805–809, 2160 — The designed default spread is zero despite the accepted 20–40% retreat rule.** `L:61`, `R:207` specify courage and longer nearby-parent defence. Enable the selected spread while retaining the absolute guard exceptions in `B:8071`.
- **[C] 38 H1/H3, 60, 293–297, 843, 991–995, 1031 — The patience sign is reversed.** Maximum aggression yields patience −0.4 and therefore 672 watched ticks instead of 600. A supposedly hasty raptor waits longer. Correct the sign and test the combined stalk behaviour.
- **[C] 38 H3, 850, 857, 950–963, 1015 — The proposed inheritance path can draw traits twice.** `CloneRoll.java:228–246` already calls `roll` from `bredYoung`. A zero-spread path can still consume randomness and retain inherited quirks. Draw once according to origin and short-circuit disabled variation.
- **[C] 38 H4, 1075, 1357–1415 — The anger integration cannot deliver all of its advertised transitions.** `Temper` is private, the wrapper exposes no ignored-warning or soothing forwarding and the damage call always passes `false` for mate involvement. Connect the shared warning and accepted-hit events.
- **[C] 38 H4, 1386–1434 — One nearest player and one personal-space radius violate D702.** `B:8126–8129` gives each player different fear, familiarity and exemption rules. A familiar visitor can hide a more dangerous stranger. Evaluate individual threat margins and bind the warning to the selected player.
- **[C] 38 H4, 1065, 1124, 1217–1221 — Herd reopening is tied to anger decay.** Cooling from 50 to below ten takes roughly 810 ticks where D859 requires 200 ticks after danger ends (`B:7951–7957,8255`). Keep the existing herd timer independent.
- **[C] 38 H5, 1074, 1490, 1788–1795, 1852–1856 — Horn damage uses source direction without establishing the struck section or adulthood.** `PartEntity.java:359–363`, `DinoBodyRotationControl.java:80–83` and `B:5385` show why a frontal leg hit can be misclassified. Reuse the accepted section/contact event and adult gate.
- **[C] 38 H5, 1478, 1490, 1806–1817 — Regrowth uses a different clock from growth.** `GrowthClock.java:143–149`, `Dinosaur.java:1226–1234` and `GrowthPass.java:117` handle skipped nights and pauses. Reuse that clock and normalize overdue regrowth before accepting another hit.
- **[C] 38 H5, 1470, 1617–1621, 1838–1839 — Completely healed horns retain timestamps.** This defeats the stated omission of default save keys. Return the canonical `WHOLE` value when recovery finishes.
- **[S] 38 H5, 1481, 1502, 1742–1746 — Carcass persistence is incomplete.** `CarcassEntity.java:619–654` has its own save/load path. A carcass might regain broken horns or harvest drops after reload. Snapshot the packed horn stages at death and round-trip them independently.
- **[C] 38 H6, 1877–1881, 1891–1897 — Existing leadership behaviour ends too early for the proposed contest.** `ChallengeGroupLeader.java:40,78–92`, `Dinosaur.java:2962` and `ThreatDisplay.java:41–49` use earlier leadership changes and shorter timing. Award leadership only after the resolved contest.
- **[C] 38 H6, 1885–1897, 1962–1963 versus 31 A6, 1345–1346, 1450–1466 — Two different interaction controllers govern the same kind of encounter.** The contest starts with a roar and accepts overlapping bodies, while A6 approaches and checks a gap. Share one owner, approach and cancellation mechanism.
- **[C] 38 H6, 1897 — The winner can continue pushing when the loser cannot reverse.** `ReverseMove.java:135–155,181–190` permits refusal. End or shorten both movements together when safe retreat is unavailable.

## 5. Animation and measured clip corrections

The following discrepancies should be resolved before using these tables as authoritative bake inputs.

| Mark | Design and evidence | Fault and smallest correction |
|---|---|---|
| [C] | 31:930, `14:1089,1121` | Brachiosaurus `Stomp` is 3 seconds, **60 ticks**, not 61. |
| [C] | 31:932, `14:1090,1122`, `AnimationChoice.java:235` | Brachiosaurus `attack1` is **75 ticks** on Nublar and **54 ticks** on Sorna. Bake by model. |
| [C] | 31:929–937, `B:5291` | Tail whip 29 versus 27, stomp 41 versus 40, Brachiosaurus attack 34 versus 40, T. rex bite 28 versus 25, Gallimimus kick 10 versus 12 and Dilophosaurus bite 6 versus 7 require contact verification. Peak motion alone does not establish the hit. |
| [C] | 31:935–937, `DinoAnimator.java:114–125,386`, `B:5292` | Early small-animal markers can breach the ten-tick warning minimum after blending. Enforce the minimum in the bake. |
| [C] | 31:925, `B:5511` | A blanket clip-plus-20 ending conflicts with recovery at hit-plus-6 or hit-plus-16. Separate recovery from animation completion. |
| [C] | 31:930, `B:5529` | Treating both front feet as the stomp hit contradicts the isolated landing-foot test. Bake the contacting foot separately from the shock ring. |
| [C] | 31:941, `B:5529`, `L:63` | The older both-sides tail test remains obsolete for the existing clip. Keep the left flank safe under the current decision. |
| [C] | 31:357,1091–1092, `brachiosaurus.animation.json:19987–19989,21022–21024` | Tall grazing reaches food around ticks 70–80, while the universal meal clock serves at 46. Give `eatingtall2` its own action and timing. |
| [C] | 31:954,1033–1035,1079–1084 | Inclusive contact windows yield **255** and **73** ticks for the listed Brachiosaurus and T. rex examples. Use an exclusive lift boundary or correct the serving denominator. |
| [C] | 31:1351,1535–1554, `tyrannosaurus_rex.animation.json:125865,283623` | The pair test uses 54/54 ticks and ends at 84. The measured 55/60-tick call and answer finish at 90. Use the measured script. |
| [C] | 31:1356,1494–1501,1592–1605, `gallimimus.animation.json:10564–10565` | The silent greeting still emits a first-clip cue. The existing `calling` clip also makes absence-based selection unreliable. Enforce D1019 by social role. |
| [C] | 31:2403, 38:1047–1050,1355,1444–1447, `brachiosaurus.animation.json:23405,42833`, `brachiosaurus_sorna.animation.json:21233,40481` | Shake lengths are **81/80 ticks** by model and both calls resolve to **81 ticks**. A 60-tick gaze ends early. Use the selected action's returned duration. |
| [C] | 37:43,60,142, `14:1206–1207,1216`, `B:8308` | A 0.958-second looping ram cannot be represented by one ordinary one-shot over an eight-second run. The 60-tick headshake also outlasts the 40-tick stun. Use phase-owned playback and explicitly bounded recovery. |
| [C] | 37:2157–2160, `14:1248`, `AnimationChoice.java:235` | The 12.06-second T. rex roar resolves to **242 ticks**, not 241. Drive fear from the loud interval and the authoritative length. |
| [C] | 38:1891–1897, `DinoAnimator.java:55–57`, `triceratops.animation.json:31453–31454,31532–31534` | Random attack variants let the two clients display different contest contacts. Synchronize the exact selected variant and start time. |
| [S] | 31:2558, 38:1076, `OneShotAction.java:12–15,42–53`, `B:5286` | Inserting an enum value before an ordinal-based action can change its wire interpretation. Assign explicit stable action IDs and keep priority separate. |

## 6. Performance and optimization at 100 animals

**There is absolutely performance work worth taking from this research.** The savings should come from sharing work, preserving successful paths and avoiding repeated world queries.

The figures below are calculated workload examples from the proposed loops. They are not profiler measurements.

| Mark | Design | Cost or defect | Smallest improvement |
|---|---|---|---|
| [C] | 38:518,586–599 | 100 nearby hunters can perform **9,900 neighbour checks** and up to **200 gaze rays** on the same fifth tick. | Compute pack information once and spread checks by entity ID. |
| [C] | 36:1686,1782–1786 | `NearestVisibleLivingEntities.java:24–28,50–59` evaluates visibility lazily. Repeated membership checks can reach roughly **495,000 list comparisons** and **9,900 cold candidate pairs** in a dense group. | Score once, shortlist candidates and reuse cached visibility. |
| [C] | 31:467–490 | Six passes over an 18×18 candidate region can produce **194,400 distance calculations** for 100 simultaneous giant-animal searches. | Traverse once, use squared distances and retain six best legal candidates. |
| [C] | 31:45,112–118,305,331 | The skip-ring comparison is per candidate. With 100 animals and 100 candidates, one 16-entry lookup per candidate can reach **160,000 comparisons**. | Correct the budget estimate and reuse the planned food registry and sensor results. |
| [C] | 31:297–305, `SoloHuntingBehaviour.java:111–113`, `NearestFeederSensor.java:53–62` | Skipping candidates does not eliminate independent item and feeder searches. | Consolidate the search under the existing needs sensor and F2.13 registry (`B:6635–6644`). |
| [C] | 37:725,730–731 | Up to four arcs at planning and four at take-off means **800 arc evaluations** for 100 simultaneous leap attempts, outside the path budget. | Reuse swept-box buffers and repeat only invalidated calculations. |
| [C] | 37:1071, `SensorSpread.java:17–27` | One scan per tick is an average. Identical initial due times can create a wave of 100 first scans. | Phase the initial deadline as well as subsequent searches. |
| [C] | 37:1593,1681–1694, `SearchControl.java:13–23,118–120` | The search cursor advances before knowing whether the budget refused a path. | Return success, failure or refusal and retain the candidate on refusal. |
| [C] | 37:1585–1587,1651–1667 | The expiry periods permit only around five shade, five nest or three ambush path attempts before restarting. Later candidates can remain unreachable to the cursor. | Preserve progress across ordinary waits and invalidate only stale candidates. |
| [C] | 37:1798,1908–1926, `SearchCount.java:12–15` | Even 14 plans per 200 ticks across 100 hunters averages **7 per tick**, above the shared budget of four. | Keep distance-based throttling and add fair scheduling under the global cap. |
| [C] | 37:1816–1822, `ChaseWalk.java:124` | Returning early to retain the path skips the speed modifier update. | Refresh pace independently of replanning so a stalking hunter can start sprinting. |
| [C] | 36:1087,1155–1168,1204–1206,1285 | Active attacker ledgers can execute hundreds of `Math.pow` calls in one 20-tick wave. | Precompute bounded decay factors or maintain a shared decay table and stagger reevaluation. |
| [C] | 31:2553 | `nextDouble()` is evaluated every tick before checking whether a shake is possible. At 100 animals that is **2,000 random draws per second**. | Draw the delay once on water exit. |
| [C] | 31:2171,2190 | Parrots share an initial 200-tick scan deadline. | Initialize the first deadline with a per-entity phase. |
| [C] | 37:2157–2160, `B:8169,8297` | Two roar searches save substantial work but miss animals entering after the midpoint. | Keep the initial search and use staggered admission checks while the loud phase is active. |
| [C] | 37:2025–2038,2064–2066, `JukeboxSongPlayer.java:57,69` | Source-independent music state synchronizes replies and lets one jukebox stopping silence another. | Record active source position or expiry and stagger calls independently. |

### Optimizations I would retain

| Technique | Recommendation |
|---|---|
| G7 distance-sensitive chase replanning | **Keep.** Highest-value straightforward AI improvement after preserving speed and budget semantics. |
| G6 resumable candidate searches | **Keep.** Particularly useful for nests, shade and ambush positions once refusal and expiry are fixed. |
| A1 bounded failed-goal memory | **Keep.** Implement once through the planned needs search infrastructure. |
| CO8 reuse of existing sensor candidates | **Keep.** Avoid another entity query and bound visibility work. |
| G8 event-driven music reactions | **Keep conditionally.** Reuse vanilla music events and separate simultaneous sources. |
| G1/G2 operation-based movement | **Keep.** Extend Nublar's existing movement ownership and collision checks. |
| A5 marker-driven meals | **Keep.** Share the F2.5 animation timeline across eating, drinking and combat. |
| CO1 distance-based local trail sampling | **Keep conditionally.** Correct discontinuities and respect the existing client footprint budget. |
| Roar fear expiry | **Keep.** Cache effects on recipients while preserving late entrants. |

## 7. Existing functionality that can reduce the proposed work

- **[C] 31 A1/A5, 36, 951 — F1.15 is the wrong package.** `B:4043–4051` assigns it to offline laboratory simulation. Move food targeting to F2.13 and meal timing to F2.5/F2.13, or isolate an explicitly scoped regression repair.
- **[C] 31 A2, 582 — Existing feeding-position work already owns much of this problem.** `B:6497–6502,6593–6599,6607` plans position selection and food access. Add the mouth geometry to that machinery instead of a second search framework.
- **[C] 31 A3, 741–831 — Existing stroll and movement eligibility can supply the common gates.** `Dinosaur.java:3033–3038` and `YoungGuard.java:446–459` already cover movement restrictions. Keep bathing-specific destination preferences only.
- **[C] 31 A7, 1972–2000 — `SeekBank` already handles the essential rescue journey.** `SeekBank.java:135–154,201–216` supplies a fallback and walk ownership. Implement riding as an optional step within that workflow.
- **[C] 36 CO8, 1668–1680,1782–1789 — The proposed look behaviour duplicates part of the idle pool.** `B:4854–4866` already provides an idle look at mates and stationary players. Add movement weighting to that action and retain the specified duration and range.
- **[C] 36 CO8, 1785–1789 — Existing target tracking needs visibility invalidation.** `DinosaurLookAtTarget.java:43–55` can continue tracking after a wall intervenes. Reuse `EntityTracker.isVisibleBy` at `EntityTracker.java:37–45` and the eye-first rule in `35:914`.
- **[C] 37 G3, 1055 and 38 H1, 607 — `DefaultRandomPos.getPosAway` does not guarantee the advertised travel interval.** `DefaultRandomPos.java:31–50`, `RandomPos.java:35–42` use axis limits and `PathNavigation.java:386–388` can query terrain. Validate displacement and loaded terrain before accepting a destination.
- **[C] 37 G4, 1261–1272 — Global rain can suppress basking in dry biomes.** `Level.java:865–887` supplies local precipitation checks. Reuse local weather and the covered-rest criteria already defined at `B:6306`.
- **[C] 37 G4, 1261–1264 — The proposed rest presentation assumes an available Triceratops action.** `art-list.md:937` and `14:1222` show the relevant hold/empty status. Use an existing valid idle or resting state until its approved action is available.
- **[C] 37 G5, 1436–1438 — Doubling food value introduces an additional balance rule.** D805 at `B:13068` and the food calculations at `B:6613` already govern nutrition. Treat the daily preference as an optional proposal and reuse existing eligible diet entries.
- **[C] 37 G5, 1436–1438 — The selected preference can be unsuitable food.** `DietReloadListener.java:110–123` and `B:8605` permit data that requires further eligibility filtering. Exclude invalid, nonpositive and unavailable food before choosing.
- **[C] 38 H7, 2064–2071,2086–2103 — World-generation filters run before the final offset.** `PlacedFeature.java:45–55` applies modifiers in order. Horsetail can move outside the intended biome or height, and checking only exactly two cardinal blocks misses neighbouring water. Validate the final position.
- **[C] 38 H7, 2079,2145–2149 — The extra survival check duplicates vanilla.** `SimpleBlockFeature.java:26–32` already checks survival and places both halves. Remove the duplicate check and revise the claimed read count.

## 8. Tests that provide false confidence

These are the tests I would repair before accepting another green scratch result.

| Mark | Test location | What it currently misses | Smallest stronger assertion |
|---|---|---|---|
| [C] | 31:46 | The feeder can win immediately without exercising failed-steak handling. | Require initial item selection, actual path failure, skip insertion and subsequent feeder selection. |
| [C] | 31:282–291 | The pause test can pass without resetting the failure timer because 71 ticks remains below 100. | Accumulate 99 ticks before the pause and cross the threshold afterwards. |
| [C] | 31:531–542 | Six duplicate valid cells can satisfy the reach assertions. | Require unique cells and the intended sector distribution. |
| [C] | 31:558–568 | Both translated searches can return zero candidates. | Assert a positive candidate count before comparing coordinates. |
| [C] | 31:596–601,746–769 | A random shallow-water candidate search cannot guarantee arrival within 1,000 ticks. The deep-water negative may perform no useful search. | Supply deterministic candidates and prove the eligible control path succeeds. |
| [C] | 31:1304–1328 | Meal metadata tests validate clip length while touch frames can move independently. | Validate measured contact and lift markers as well as length. |
| [C] | 31:1558–1562 | Passing `false` to the pair helper never damages either animal or releases their real memories. | Exercise both participants, interruption and same-tick cleanup. |
| [C] | 31:1592–1605 | The supposedly silent interaction expects two first-clip cues. | Assert zero emitted sound or clip cues for the silent social role. |
| [C] | 31:2499 | A single wet animal does not establish herd staggering. | Run a simultaneous herd exit and measure shake distribution. |
| [C] | 36:281–286 | The four-times-faster clotting test compares units rather than elapsed pulse time. The rounded examples close in 80 and 200 ticks. | Assert actual elapsed closure times and document the 2.5× result or change the rule. |
| [C] | 36:511 | Save/load checks units alone. | Reload one tick after a pulse and require the remaining 39 ticks before damage. |
| [C] | 36:705–725 | Expected fight times reuse the same fixed incoming-damage assumptions as the implementation. | Compare against independent vanilla armour calculations and simulated hits. |
| [C] | 36:749 | A fed raptor may never hunt and a cow can win under the old selection rules (`SetHunting.java:20–23,39–46`). | Start hungry and construct a case where switching the rule changes the chosen prey. |
| [C] | 36:908 | Random pauses need not decrease monotonically, and inactivity alone does not establish D769. | Fix the roll sequence and assert each quiet step plus the real no-progress timeout. |
| [C] | 36:1057–1065 | Bounding the learned angle does not test actual dodging, contact or turning legality. | Assert bounded convergence, misses, reversal and an upper limit on iterations. |
| [C] | 36:1239–1244,1290 | Two equal hits at tick zero bypass vanilla damage immunity. `LivingEntity.java:1217–1228` and `AbstractArrow.java:420–448` also introduce real damage variability. | Use accepted hits spaced 20 and 39 ticks apart and calculate decay separately. |
| [C] | 37:414–436 | The sidestep test can pass with an infinite nearest distance when the charge never reaches the target. | Require the charge to cross the target plane and a stationary control to be hit. |
| [C] | 37:895–903 | Checking the leap apex does not demonstrate a collision-free flight. | Check every swept segment against walls, ceilings and landing support. |
| [C] | 37:1173–1175,1241 | The GameTest expects the raider to carry the egg at 60 blocks, where the helper orders it eaten. | Assert carriage just before the boundary and consumption at it. |
| [C] | 37:1490–1492,1520–1522 | A self-comparison accepts a constant preference and a step of four visits only two entries in an eight-food list. | Use independent expectations and a step coprime to the list size. |
| [C] | 37:1908–1926 | `<=14` includes zero plans. Continuous synthetic drift also misses actual block-position transitions. | Require a positive bounded count, the final valid path and actual pursuit progress. |
| [C] | 37:2113–2116 | The music test checks one gap while claiming one call in every gap. | Run multiple complete gaps and include two simultaneous sources. |
| [C] | 38:381–386 | Fixed-distance stalk tests do not exercise actual pursuit or retreat. | Advance both participants and verify their changing separation and navigation. |
| [C] | 38:1280–1282,1313–1319 | Repeated-hit tests skip elapsed cooling. Seven arrows 20 ticks apart yield only 78 anger under the shown rules. | Advance the real cooling clock between accepted blows. |
| [C] | 38:2030 | The contest test can pass without a shove because leadership changes before the scene (`ChallengeGroupLeader.java:78`). | Assert contact, shove duration, displacement, leadership resolution and cleanup separately. |
| [S] | 38:2149 | The dry-world test may pass through rarity or biome rejection, while a stump can count as a successful tree (`PlacedFeature.java:37–42`, `BiomeFilter.java:21–25`, `FallenTreeFeature.java:31–44`). | Force the registered feature through a seeded positive control and inspect actual placed blocks. |

## 9. Alex's Caves swimming effects

**Yes, Alex's Caves had already been researched.** The earlier dinosaur survey and the newer water-specific investigation cover different parts of the mod.

The original mod's water effects are useful, with an important distinction.

| Mark | Source | Finding |
|---|---|---|
| [C] | `alexs_caves_dinosaurs.md:1–9` | The earlier survey covers the original 1.21.1 dinosaur material. |
| [C] | `15_original_alexs_caves_water.md:3–12`, `WaveEntity.java:213` | The foam effect belongs to the Deep One mage's attack wave. The original swimming animals do not generate that foam wake. |
| [C] | `TremorsaurusEntity.java:304` | The large-animal water tremor is directly relevant to the planned heavy-footstep response. |
| [C] | `SubmarineEntity.java:237` | Movement-dependent underwater bubbles provide a reusable behavioural pattern. |
| [C] | `R:154`, `L:63` | The swimming-foam proposal is a Nublar adaptation. The approved heavy-step detection radius is 32 blocks. |

The useful techniques here are movement-dependent emission, short-lived particles, local water colour and client-side limits. The original source does not establish an existing animal-wake implementation that can simply be carried across.

## 10. Recommended disposition

| Design | Disposition |
|---|---|
| 31 A1 — Failed food targets | Keep and consolidate with F2.13 |
| 31 A2 — Mouth positioning | Keep geometry, revise path integration |
| 31 A3 — Bathing | Optional, reuse ordinary wander restrictions |
| 31 A4 — Attack measurements | Keep as calibration data after model-specific corrections |
| 31 A5 — Timed meals | Keep concept, rewrite integration around shared markers |
| 31 A6 — Paired interactions | Keep as the common social interaction controller |
| 31 A7–A9 — Riding, parrots, shaking | Optional after ownership and interruption fixes |
| 36 CO1 — Bleeding | Keep accepted mechanic, remove hunting trail and fix saves |
| 36 CO2–CO3 — Judgement and timing | Keep, unify the fight scheduler and threat calculation |
| 36 CO4–CO5 — Dodge learning and retaliation | Conditional on target protection and contact validation |
| 36 CO6–CO7 — Charging and mounted attacks | Keep, integrate through one authoritative operation |
| 36 CO8 — Watching | Fold into the existing idle pool |
| 37 G1–G2 — Charge and pounce | Substantial revision required |
| 37 G3 — Egg raids | Defer until complete egg transfer is safe |
| 37 G4–G5 — Shade and food preferences | Optional gameplay proposals |
| 37 G6–G7 — Search and chase optimization | **Prioritize** |
| 37 G8 — Music | Optional, use vanilla source events |
| 38 H1–H2 — Stalking and retreat | Keep accepted decisions, complete missing behaviour |
| 38 H3 — Inherited personality | Defer new persistent genetics until approved |
| 38 H4–H6 — Anger, horns and contests | Reuse existing threat, damage, growth and social systems |
| 38 H7 — World generation | Keep with corrected vanilla placement ordering |

## 11. Review coverage and work performed

### Read

- All four requested design files, **31, 36, 37 and 38**, including their proposed Java, tests, integration instructions and decision sections.
- Relevant cross-design sections of files 32–35, the lead's complete recorded answers and the final research report.
- Project instructions, Java guidance, project plan, engineering backlog, feature specifications and relevant Art list availability metadata.
- Selected research notes and ledger entries, including creature AI, combat, client effects, animation measurements, movement and original Alex's Caves water research.
- Relevant Nublar Java for movement, navigation, needs, combat, herds, genetics, eggs, growth, carcasses, animation selection, synchronization, vehicle input and existing GameTests.
- Relevant Minecraft 26.2 source for movement, passengers, damage immunity, attributes, visibility, pathfinding, block access, world generation and music events.
- Selected original Alex's Caves and Revitalized source, existing animation JSON metadata, species data, scratch source changes and existing test XML.

### Did not reach or independently verify

- A fresh exhaustive audit of every reference mod, archive, asset and ledger row. This review concentrated on their proposed applications in the four named designs.
- SmartBrainLib and GeckoLib's complete upstream implementation. Their integration was checked against Nublar's available source and the plan. The Minecraft-modding MCP was unavailable in this session.
- Runtime profiling with 100 animals, both-loader multiplayer execution, save migration execution and client rendering verification.
- A comprehensive GUI or artist-created asset review. Those fall outside the four requested design deliverables.

### Commands and repository state

- Used read-only source searches, line-numbered file inspection, graph lookup, existing scratch-build comparisons and test-result inspection.
- Deployed three additional reviewers for combat, creatures and herbivores.
- Existing scratch results inspected — **67 suites, 368 tests, zero reported failures or errors.**
- No new compilation, JUnit execution, GameTests, server or client launch.
- **No files changed, no downloads, no commits, no push, no merge, no pull request and no GitHub comments.**

The highest-return next engineering work is G6/G7 search optimization, the shared marker-driven action timeline, and a single authoritative charge/contact implementation. Those improvements benefit multiple proposed features while addressing existing performance and correctness problems.