# Ledger: Re-Animal animals against Project Nublar

One line for each row of `01_reanimal_ai_core.md` (RA1 to RA130) and `02_reanimal_ai_species.md` (RB1 to RB183), 313 rows.

- **TAKE**: we do not have it and it is worth building. **IMPROVE**: worth building, in a better form than theirs. **SAME**: the mod or the plan has it as good. **NUBLAR BETTER**: ours is better. **POOR FIT**: it does not suit a dinosaur park, or it is for a later animal. **FAULT**: a bug of theirs; the line says whether Nublar has it too.
- Paths start at `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/`. `D.java` is `Dinosaur.java`, `task/` is `ai/task/`, `social/`, `need/` and `behavior/` are under `ai/behavior/`. "F2.13" and the like are packages of `docs/plan/engineering-backlog.md` with the numbers of the checked-in file; D-numbers and audit numbers are in the same file.
- "Planned" means that the plan has the rule. It does not mean that the game has it today.
- Designs A1 to A9 are in `31_designs_ai.md`.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
| --- | --- | --- | --- | --- |
| RA1 | SAME | Each animal has its own timers, so a herd does not act in step. | `D.java:2947-3070` builds new behaviour objects for each animal; sensors `D.java:2908` | F2.3 |
| RA2 | NUBLAR BETTER | Fewer senses cost less. Nublar also gives each animal its own scan tick, so 100 animals do not all look around in one tick. | `ai/SensorSpread.java`, five sensors `D.java:2935` | F2.13 |
| RA3 | SAME | While an animal flees it does nothing else. | F2.3 activity ladder: AVOID stands above FIGHT, FEED and IDLE. No flight in the code yet (backlog, F2.21 "Today in the code") | F2.3, F2.21 |
| RA4 | SAME | The most urgent act wins in the same tick. | F2.3 activity ladder CORE to IDLE | F2.3 |
| RA5 | SAME | No half-finished bite or drink carries over into a flight. | F2.3 "interrupted behaviour lets go" (BD-33 M1b) | F2.3 |
| RA6 | NUBLAR BETTER | A predator keeps prey that slips behind a wall for a moment. The plan adds a walk to the last seen place and a search there. | D712 lost prey (F2.19); `task ChaseWalk`: a kept target is only dropped by `D.isValidTarget`, `D.java:3062` | F2.19 |
| RA7 | NUBLAR BETTER | Something fast and near makes an animal start. Nublar has the clip, a pause of 400 ticks and an "approach" test, so a standing neighbour never startles. | `animation/StartleWatch.java:12-19`; D704, D706 startle by size | F2.21 |
| RA8 | NUBLAR BETTER | Food in the hand that switches a predator off is an easy trick. In the plan a hungry animal comes for the food, and a calm one follows its keeper. | F2.23 hand feeding, D492 hungry animals are short-tempered | F2.23 |
| RA9 | SAME | A hit animal turns on the attacker at once. | F2.21 "stand or flee" on a hit; today no hurt sensor (backlog, F2.21 "Today in the code") | F2.21 |
| RA10 | NUBLAR BETTER | Who is prey is data with clades, "avoids" and "never attacks", not one fixed list. | `PreyRules.java:41-68`; prey score D520 | F2.19 |
| RA11 | POOR FIT | Always the player first makes every hunt the same. The plan scores the prey (young, hurt, stray), so a raptor pack can pass a player for a calf. | D520 prey score (F2.19) | F2.19 |
| RA12 | SAME | Animals glance at the player now and then. | F2.3 "look at a still player within 8 blocks", `behaviour.look_at_player_radius` | F2.3 |
| RA13 | NUBLAR BETTER | Young stay with their adult at a distance that fits both bodies, and walk beside a companion. | `social/CalfFollow.java`, `CalfDistance.java`, `Companion.java` | F2.22 |
| RA14 | SAME | Idle animals do not all stroll at once. | F2.3 idle pool with weights and no repeat (D411) | F2.3 |
| RA15 | POOR FIT | A body of 2 to 7 blocks cannot walk on a wall or a ceiling, and no climb clip exists. | No climbing species. Only raptors climb out at a dead fence section (F2.3 species text) | none |
| RA16 | NUBLAR BETTER | A hard cap on one search stops lag. Nublar also shares a budget between all animals and puts late requests in a queue. | `ai/util/PathSearch.java:101`, `path_node_cap` 200 in the species files, `ai/SearchControl.java` | F2.2 |
| RA17 | SAME | A search never loads land. | Vanilla `PathNavigationRegion` reads `getChunkNow`; `ai/NearestBlock.java`; `PathFollow.java:642` | F2.2 |
| RA18 | POOR FIT | Falls back to wall walking, which no dinosaur does. | Ground path with a second try for food and water: `ai/NeedWalkNavigation.java` | none |
| RA19 | SAME | Animals do not walk into fire, lava or cactus. | `PathCosts.java:28,127`; `FenceAwareNodeEvaluator.java` | F2.1 |
| RA20 | POOR FIT | A grip on walls; no climbing species. | none, by design | none |
| RA21 | POOR FIT | Turning corners between floor and wall; no climbing species. | Corners on the ground: `ai/util/CutCorner.java` | none |
| RA22 | NUBLAR BETTER | Bodies in the way count. Nublar steers round herd mates and does not treat them as a wall. | `social/ContextSteering.java`, `BodyGuard.java` | F2.2 |
| RA23 | POOR FIT | A box that turns on a wall; no climbing species. | none, by design | none |
| RA24 | POOR FIT | Crawl speed on walls and the sea floor. | none, by design | none |
| RA25 | SAME | A changed block does not cause a new search in every tick. | `ai/util/PathReplan.java`; `SearchControl.requestReplacement` | F2.2 |
| RA26 | NUBLAR BETTER | A stuck animal frees itself. Nublar has a ladder of tries: wait, step back, new way. | `social/StuckDetector.java`, `StuckLadder.java` | F2.2 |
| RA27 | NUBLAR BETTER | A slow giant does not lose its long walk to a timer. Nublar does not count the ticks of a turn, up to 200. | `behavior/action/ChaseWalk.java:49-101` | F2.2 |
| RA28 | POOR FIT | A stroll on walls. | none, by design | none |
| RA29 | SAME | A lead wins over the animal's own walk. | F2.23 lead length and pull (`plan` F2.23) | F2.23 |
| RA30 | POOR FIT | For sea-floor animals washed ashore. Good reference for the Mosasaurus on land. | R07 has swimmers in water | R07 |
| RA31 | SAME | A swimmer's way never leaves the water. Needed only for the Mosasaurus. | R07 | R07 |
| RA32 | IMPROVE | Animals go and stand in shallow water on a calm day. Nothing in the plan makes a dinosaur use a pond except for a drink. Our depth limit is each species' real wading share, not a fixed body height. | No row: "shallow", "wade" and "pond" give only the drink walk and D755/D758. `WaterMotion.java` `swimEntryDepth` has the depth | Design A3, F2.3 |
| RA33 | TAKE | The animal does not swim through a deep channel to reach the shallows. | `PathCosts.java:84` can close deep water for one search, `SearchControl.setJourneyLimits(…, swimAllowed false)` | Design A3 |
| RA34 | SAME | Water is cheap for one search only and dear again after it. | `social/CalfFollow.java` start and stop put the price back; `SearchControl.clearJourneyLimits` | Design A3 |
| RA35 | TAKE | Shore animals stay near the water they know. Fits the Dilophosaurus, whose content sign is "still waits by water". | feature-specs.md species table, Dilophosaurus; no rule builds it | Design A3 |
| RA36 | SAME | Water counts only when the animal can get to it. | audit 290 (F2.13); `SetWalkTargetToWaterSource.java:46` waits 40 ticks after a failed way | F2.13 |
| RA37 | POOR FIT | Fixed turns of land and water fit penguins. A dinosaur goes into water for a reason: thirst, heat of a chase, a journey. | D755, D1109 | none |
| RA38 | POOR FIT | Part of the same penguin rhythm. | `need/SeekBank.java` covers the way out | none |
| RA39 | POOR FIT | A coin flip that sends an animal to the other side. It also walks to spots it cannot reach. | `need/ClimbOutOfWater.java`, `SeekBank.java` | none |
| RA40 | NUBLAR BETTER | Swimming looks and steers differently from walking. Nublar has one control with modes, so nothing is swapped and lost. | `WaterMotion.Mode`, `SwimTravel.java:170` | F2.25 |
| RA41 | NUBLAR BETTER | Push, glide and climb out. Nublar has a settled float height, a sprint ramp, and a real climb over a bank. | `WaterMotion.java`, `social/ClimbOut.java:33-47`; F2.25 thrust and glide (D1072) | F2.25 |
| RA42 | NUBLAR BETTER | A swimmer hops only where its way leads out. | `need/SeekBank.java`, `social/LedgeSearch.java` | F2.1 |
| RA43 | NUBLAR BETTER | A still swimmer rises to its waterline and does not bob past it. | `WaterMotion.nextFloat` (critically damped) | F2.1 |
| RA44 | POOR FIT | Walking on the lake bed for minutes fits a hippo. The lead wants dinosaurs to float with neck and head out. | D1072, D1096, D1099 | none |
| RA45 | SAME | A tired swimmer drops everything and goes for the bank until it has rested. Same shape as "go up for air". | `need/SeekBank.java`; breath reserve G121a (R07) | F2.1, R07 |
| RA46 | SAME | A scared swimmer flees in water and a land animal on land. | F2.21 flight, D739 far point; "a Gallimimus that flees across a pond" is in its acceptance list | F2.21 |
| RA47 | POOR FIT | A lurking hunter under water. No Beta species lives half in water. Good reference later. | Candidate D532 "An ambush from water" | Candidates, R07 |
| RA48 | POOR FIT | Finds a lurking place for that hunter. Same use later. | Candidate D532 | Candidates, R07 |
| RA49 | TAKE | Animals lie in the sun after a swim or in the morning. Uses the rest clip. A keeper sees a dry, sunny herd as content. | No row for "bask", "sunbath" or "warm". D738 prefers cover for sleep, `Rest.java` lies down only when tired | Design G4, F2.12 |
| RA50 | SAME | A lying or sleepy predator reacts to a player only from near by. | D857 wake distances, D702 reaction distance | F2.21 |
| RA51 | SAME | A bite reaches from the snout and not from the middle of the body. | D335 reach from the striking bone, F2.6 body parts. Today `D.java:2851` uses 3 body widths all round | F2.7 |
| RA52 | SAME | The animal turns to the target before it bites. | audit 199 turn lock (F2.7) | F2.7 |
| RA53 | SAME | A short dash at prey in front. | Raptor pounce with the vanilla jump sum (F2.19); ram D992 | F2.19 |
| RA54 | SAME | The wound comes when the teeth close. | F2.5 hit ticks from the clip markers. Today a fixed 20 ticks, `D.java:3065` | F2.5 |
| RA55 | POOR FIT | Seizing and dragging prey needs a clip with two bodies, and none exists. | Candidate D532; swallow whole is in (D535) | Candidates |
| RA56 | POOR FIT | A death roll fits a crocodile and needs a clip. | Candidate D532 | Candidates |
| RA57 | POOR FIT | Prey in the jaws needs a hold clip. The carried food piece at the mouth is planned. | D760 carried piece at the mouth point (F2.13) | Candidates |
| RA58 | SAME | A held animal is always let go when one of them dies. Rule kept for the pair acts. | BD-33 M1b "lets go"; vanilla `removePassenger` | Design A6 |
| RA59 | SAME | A young animal has its own size and does less damage. | Size and stats grow in small steps: `GrowthPass.java`, `SIZE_RATIO` `D.java:395`, D1073 | F2.1 |
| RA60 | SAME | A baby flees where an adult stands. | F2.22 young guard, D711 cornered defence is for adults only | F2.21 |
| RA61 | NUBLAR BETTER | Bursts of walking with pauses. The plan has times for each species. | F2.2 walk and stand picks for each species (memory note of the lead's F2.2 answers); `social/GrazeSchedule.java` | F2.2 |
| RA62 | SAME | Body and head hold still during a rest or an attack. | `DinoBodyRotationControl.java:34`; `NewcomerLook.mayLook` `D.java:2952` | F2.5 |
| RA63 | SAME | The body tips up and down as it swims. | F2.25 pitch (D1072) | F2.25 |
| RA64 | POOR FIT | Stats of a crocodile. | Species files, section 11.16 | none |
| RA65 | SAME | Mating gives a mother with eggs, not a baby at once. | F2.22 saved has-egg flag, gestation 24,000 ticks | F2.22 |
| RA66 | FAULT | Their mother lays where she stands and ignores the nest she chose. Nublar does not have this: no laying code yet, and the plan walks to the nest first. | F2.22 "a walk to the nest site, the nest build, the clutch"; audit 813 limits the search | F2.22 |
| RA67 | NUBLAR BETTER | Eggs lie as a clutch. Nublar's eggs are entities with the genome of both parents. | `PlacedEggEntity.java`, audit 812; clutch table F2.22 | F2.22 |
| RA68 | NUBLAR BETTER | Eggs crack in stages. Nublar's rock harder in three stages for 60 s. | `PlacedEggEntity.java:175-186`, F1.9 lines 3030-3042 | F1.9 |
| RA69 | SAME | Lie down, rest and get up are three steps with their own clips. | `Rest.java`, `GettingUpFromRestBehaviour.java`, `D.java:3010-3019`; F2.12 | F2.12 |
| RA70 | SAME | A scared sleeper gets up first and then runs. | audit 232 (F2.12), audit 84 wake on a hit | F2.12 |
| RA71 | POOR FIT | The hit box shrinks when an animal lies. Nublar's hits come from body parts that follow the pose, so the box can stay. | F2.6 section parts; shrinking `getDefaultDimensions` (`D.java:1112`) can push a body into blocks | F2.6 |
| RA72 | SAME | A lying animal does not twist its neck to follow you. | `NewcomerLook.mayLook`; D1116 "a lying one keeps still" | F2.3 |
| RA73 | SAME | A resting animal reacts to a visitor. | F2.12 moved sleeper rouses; D857 looks round for 60 ticks | F2.12 |
| RA74 | POOR FIT | Rolls and backstrokes are seal play and need clips. | F2.25: surface swim only (D1072) | none |
| RA75 | SAME | Swimmers bank into turns. | F2.25 bank at most 5° (D1072) | F2.25 |
| RA76 | IMPROVE | A young that gets tired or cannot climb a bank crosses on its parent's back. Today it is left behind. | D1199 "a young that cannot follow is left behind"; backlog line 7528 "What the herd does then is not built"; `SeekBank.java` for the tired young | Design A7, F2.22 |
| RA77 | TAKE | The young slides off soon after the parent is on land, at once when one is hurt. | no row | Design A7 |
| RA78 | FAULT | Their seal can flee toward the bear. The plan runs away from the threat and picks a place that gains 4 blocks. | `ai.flee.min_gain_blocks` 4 (BD-2), D739 | F2.21 |
| RA79 | SAME | A hit starts the flight in the same tick. | F2.21 decides on the hit; F2.3 lets CORE and AVOID start at once | F2.21 |
| RA80 | FAULT | Two faults: a whole stack is gone in one bite, and the walk aims at food it cannot reach. **Nublar has both**, see faults 1 and 4 below the table. | `task/EatFromMeatFeeder.java:113-125`, `task/SetWalkTargetToFoodItem.java:58-69` | Design A1, F2.13 |
| RA81 | SAME | Animals play with a ball. | D737, waits for the ball's art | F2.22 |
| RA82 | SAME | Taming by food. The plan uses trust and not a 1 in 3 roll. | R03 (D804) | R03 |
| RA83 | POOR FIT | Stats and spawn of a seal. | Species files | none |
| RA84 | SAME | Babies never attack. | `SetHunting.java:46` only adults; D711 | F2.21 |
| RA85 | SAME | Thick hide stops arrows. The plan has defence for each species and arrows that stay in the hide. | F2.6 (parts), F2.16 stuck arrows, `defense` in the species files | F2.7 |
| RA86 | NUBLAR BETTER | Long chases need a long walk time. | `ChaseWalk.java:49`, watchdog D389 | F2.19 |
| RA87 | SAME | A pregnant female looks for a good place and gives birth later. Ours lay eggs. | F2.22 gestation and nest walk | F2.22 |
| RA88 | SAME | Love, fear and fights end a rest. | audit 232, BD-33 M1b | F2.12 |
| RA89 | FAULT | Each player sees another attack clip. **Nublar has the same fault today**: the client rolls attack, eat and drink variants. | `animation/DinoAnimator.java:786-800`; cured by the synced pose of F2.5 | F2.5 |
| RA90 | POOR FIT | A head-first leap into water needs a dive clip. | F2.25 no diving in Beta; D392 dive splash | none |
| RA91 | POOR FIT | A belly slide on ice is for penguins. | none, by design | none |
| RA92 | SAME | Smooth braking at the end of a move. | `social/BendBrake.java`, D525 weight classes | F2.1 |
| RA93 | SAME | Small bits fly to both sides where a body scrapes the ground. | F2.14 dust and block bits | F2.14 |
| RA94 | POOR FIT | Eggs without a mate would let a park grow on its own. | F2.22 five gates | none |
| RA95 | POOR FIT | Throwing a dinosaur egg does not fit; ours are placed. | `PlacedEggEntity.java`, F1.9 | none |
| RA96 | SAME | One fish for each bite. | F2.13 one serving for each bite. Today the ground meal does it (`task/Eat.java:82`) and the feeder does not | F2.13 |
| RA97 | SAME | Babies float to the surface. | `WaterMotion.nextFloat` holds for all ages | F2.1 |
| RA98 | POOR FIT | Stats of a penguin. | Species files | none |
| RA99 | POOR FIT | Flight. Good reference for the Pteranodon. | R08, waits for clips (D392) | R08 |
| RA100 | POOR FIT | Rain shelter for insects. For dinosaurs see the lead's rule: no weather need. | D532 temperature need is a Candidate; rain wets the back (D368) | none |
| RA101 | POOR FIT | Insects only. | none | none |
| RA102 | POOR FIT | A bias away from rain. A big reptile does not mind rain. | D368 wet skin | none |
| RA103 | POOR FIT | Landing spots for insects. The "one candidate of each kind" idea is a good reference for the Pteranodon. | R08 landing-spot scan | R08 |
| RA104 | POOR FIT | Insects only. | none | none |
| RA105 | POOR FIT | Insects only; a landing pause is useful for R08. | R08 | R08 |
| RA106 | POOR FIT | A body turned to a wall; no climbing species. | F2.9 body pose does it for slopes | none |
| RA107 | POOR FIT | Insects only. | none | none |
| RA108 | POOR FIT | Insects only. | none | none |
| RA109 | IMPROVE | Parrots sit on the back of a calm giant. Vanilla parrots exist already, so it needs no new animal and no new art. | No row: "perch", "back" and "parrot" give only DNA rows and D762 (players on a back) | Design A8, F2.8 |
| RA110 | TAKE | The bird flies off when the giant walks, fights or is hit. | `BACK_OPEN` (D762) has the same kind of rule for a player | Design A8 |
| RA111 | TAKE | The bird does not count as a rider, so it blocks no young and no player. | Vanilla `Entity.canAddPassenger` allows one passenger | Design A8 |
| RA112 | POOR FIT | A client that measures the model is clever, but it needs a player, a packet and trust. Nublar bakes the trunk boxes into data, so the server knows the back. | `BodySpine` in the species files, F2.8 torso parts | Design A8 |
| RA113 | POOR FIT | Checks for that packet; not needed without it. | `BodySpine.java` | none |
| RA114 | TAKE | The bird leaves to the side and not through the body. | no row | Design A8 |
| RA115 | POOR FIT | A perch need not survive a reload; the bird lands again. | none | none |
| RA116 | IMPROVE | A plant eater strips a block after real chewing, and waits a short time after a try that failed (20 ticks), a long time after a meal. Their search reads 36,000 blocks and asks one path for each block; ours is bounded. | F2.13 height band, 16 columns, 12 blocks, 40 ticks; idle grazing; no plant meal in the code today | Design A2, F2.13 |
| RA117 | SAME | A meal gives way to danger and mating. | F2.3 ladder | F2.3 |
| RA118 | SAME | Jaw, breath and tail move on top of the walk. | F2.11 layer runner, F2.9 | F2.11 |
| RA119 | NUBLAR BETTER | Shared moves for all players. Nublar sends one state with its start tick, so a late viewer sees the right frame. | F2.5 synced pose state | F2.5 |
| RA120 | SAME | A last frame that holds. | `AnimationChoice.Loop.HOLD` | F2.5 |
| RA121 | SAME | Sounds and dust come at the right frame of a clip. | F2.5 markers, `D.java:619` report of keyframes | F2.5 |
| RA122 | SAME | Babies with their own clips. The plan scales the adult clip and has a baby run band. | F2.10; D331 only the artist makes clips | F2.10 |
| RA123 | SAME | Swim clip runs also when the animal only rises. | F2.25 swim clip rate | F2.25 |
| RA124 | SAME | Few synced values. Nublar has 16 booleans for clip states and will fold them into one. | `D.java:362-377`; F2.5 one pose state | F2.5 |
| RA125 | SAME | State survives a reload. | `D.java:2039-2110` | F2.1 |
| RA126 | SAME | A bad saved number cannot crash the game. | `OneShotAction.byId`, checked: no unsafe `values()[n]` on loaded or sent data in the mod | none |
| RA127 | POOR FIT | Animals in a bucket. The plan has cages and egg items. | F4.5 cages | none |
| RA128 | SAME | Small shared interfaces instead of deep classes. | `FossilRevived`, `NeedWalkNavigation`, `SearchControl` | none |
| RA129 | SAME | Loader hooks behind one function. | `services` of the common module, `client/machine/MachineClientHooks` | none |
| RA130 | SAME | Diets are data. | `data/projectnublar/diet`, `DietReloadListener`; block tags F2.13 | F2.13 |
| RB1 | SAME | Own timers for each animal, so a herd is not in step. | `D.java:2947-3070`, `D.java:2908` | F2.3 |
| RB2 | SAME | The most urgent act wins in the same tick. | F2.3 ladder | F2.3 |
| RB3 | SAME | Idle acts stop while a longer act runs. | F2.3 ladder; today the `BRAIN_OVERRIDE` memory, `D.java:3035` | F2.3 |
| RB4 | SAME | A hit starts the flight at once. | F2.21; no hurt sensor today | F2.21 |
| RB5 | SAME | Same as above. | F2.3 AVOID rung | F2.3 |
| RB6 | SAME | Glance, breed, follow, look, stroll, wait. | F2.3 idle pool (D411) | F2.3 |
| RB7 | NUBLAR BETTER | Distances from both bodies in place of a fixed number of blocks, so a calf neither clips nor lags. | `social/CalfDistance.java`, `CalfFollow.java`; D1077 | F2.22 |
| RB8 | NUBLAR BETTER | Swimming as a float height and not as hops at the surface. | `WaterMotion.nextFloat`; `ChaseWalk.java` | F2.1 |
| RB9 | SAME | Taming by food. The plan uses trust. | R03 (D804) | R03 |
| RB10 | SAME | Saddle, drops on death. | R05 | R05 |
| RB11 | SAME | Riding. | R05 | R05 |
| RB12 | SAME | A charged jump for the rider. | R05 (large land animals mostly do not jump, `two_block_jump` only light ones) | R05 |
| RB13 | POOR FIT | Riders thrown off in water. Our animals swim well, so a rider can stay on. | D1072 | none |
| RB14 | SAME | Sit orders with sit and rise clips. | R04 orders (D804); `D.java:3010-3019` has the three rest steps | R04 |
| RB15 | FAULT | The client shows a pose that the server may refuse. Nublar does not do this: states are set on the server only. | `DinoAnimationUtils.setAnimationState` is called by server behaviours | R04 |
| RB16 | SAME | State rebuilt after a load from one saved value. | `D.java:2098` | R04 |
| RB17 | SAME | A kick at whoever stands close in a fright. Only a cornered animal kicks in our plan. | D711 cornered Gallimimus, `behaviour.cornered_defence` | F2.21 |
| RB18 | TAKE | The kick takes the leg on the side of the attacker. Gallimimus `attack2` and the Triceratops clips have one side each; the choice by side is what counts. | Audit 53 (F2.21) says "the attack that fits" but gives no rule for sides | Design A4 |
| RB19 | SAME | The body turns no more during a strike, but a push still moves it. | audit 199 turn lock | F2.7 |
| RB20 | SAME | The neck pose fades with the speed of the walk. | `animation/WalkLegs.java`, `StanceController.java`; F2.11 | F2.11 |
| RB21 | SAME | The head does not follow you during a strike. | F2.11 head look, strike claim | F2.11 |
| RB22 | SAME | Short blend from clip to clip. | `DinoAnimator.java:104-120`, 5 and 2 ticks | F2.5 |
| RB23 | SAME | A pose that plays is not started again. | `RestartableAnimationController.java` | F2.5 |
| RB24 | IMPROVE | Two animals walk up, stand face to face and act together. The plan has five such scenes (courtship walk, greeting, T. rex pair, contest, play) and no shared way to run two animals. | D861 courtship walk, D1019 greeting, contest D524, play D107: each written on its own | Design A6, F2.18, F2.22 |
| RB25 | TAKE | When one is hurt or walks off, both are free again. No animal stands and waits for a partner that left. | D861 "a hit on one ends the walk" is the only row | Design A6 |
| RB26 | SAME | Eggs come some time after the pair. | F2.22 gestation 24,000 ticks | F2.22 |
| RB27 | SAME | A female with eggs does not mate. | F2.22 has-egg flag | F2.22 |
| RB28 | SAME | Eggs only on free, dry, firm ground, else a new try. | audit 813, F2.22 laying spot | F2.22 |
| RB29 | NUBLAR BETTER | Egg cracks twice, then hatches at random after about 10 minutes. Ours have a fixed clock that survives a restart. | `PlacedEggEntity.java:175,324` | F1.9 |
| RB30 | POOR FIT | An egg under the feet breaks. A herd of giants round its own nest would crush its clutch by chance. | F2.22 nests with guards; a placed egg takes hits (`PlacedEggEntity.java:565`) | none |
| RB31 | NUBLAR BETTER | They have no egg care. The plan has nests, guards, and a parent that turns back. | F2.22 guards, `social/YoungGuard.java:29-56` | F2.22 |
| RB32 | SAME | Time to hatch in a tooltip. | F1.10 hover box; `PlacedEggEntity.getHatchGameTime` | F1.10 |
| RB33 | POOR FIT | Stats of an ostrich. | Species files | none |
| RB34 | SAME | Babies with their own clips and voice. | F2.10 baby run band; D1084 voice deepens bit by bit | F2.15 |
| RB35 | IMPROVE | The head goes to the leaf and the body stays back. Their search sees one layer of leaves; ours takes the whole height band. | F2.13 height band, head contact; the rule for where to stand has no numbers | Design A2, F2.13 |
| RB36 | IMPROVE | The path search gets all good standing places at once and takes the best. Ours gives at most 6 and turns the body the right way. | audit 377 (F2.13) names the 6 places, no rule makes them | Design A2 |
| RB37 | SAME | Leaf bits and chewing sound while it eats. | F2.14 plant bits, F2.15 | F2.14 |
| RB38 | SAME | Rare searches, a rest after a meal. | F2.13 budget 200 reads in 40 ticks | F2.13 |
| RB39 | SAME | Danger, a mate or a missing leaf ends the meal. | F2.3 ladder, audit 468 | F2.13 |
| RB40 | SAME | Head down, chew, head up as three steps. The next row and row 181 give the part we lack. | F2.13 idle grazing with the eat clip | Design A5 |
| RB41 | TAKE | A scared grazer lifts its head first and then runs, so the neck does not jump. | audit 232 has it for rest only; no row for meals | Design A5 |
| RB42 | SAME | The wait between meals runs during all acts. | Cooldowns live on the animal (java-best-practices.md) | F2.13 |
| RB43 | POOR FIT | The hit box shrinks with the head down. Body parts follow the head. | F2.6 | F2.6 |
| RB44 | SAME | A pulled animal lifts its head first. | F2.23 | F2.23 |
| RB45 | SAME | No turning while the head is down. | `DinosaurLookAtTarget.java`; F2.5 | F2.5 |
| RB46 | TAKE | Four kicks: front or back, left or right. The strike lands only when the attacker still stands on that side. A keeper learns where it is safe to stand. | Audit 53, D991 areas; no pick by side, no second test at the hit in the plan | Design A4, F2.21 |
| RB47 | SAME | Kicks only when scared, adult and on land; never at its own kind. | audit 198, D711 | F2.21 |
| RB48 | SAME | The meal survives a reload. | A meal starts again after a load; hunger is saved, `D.java:2039` | none |
| RB49 | POOR FIT | Stats of a giraffe. | Species files | none |
| RB50 | POOR FIT | Soaring in rings. Best reference so far for the Pteranodon. | R08, waits for clips (D392) | R08 |
| RB51 | POOR FIT | Take-off tests. | R08 | R08 |
| RB52 | POOR FIT | Glide motion. | R08 | R08 |
| RB53 | POOR FIT | Dives on meat from the air. Good for the Pteranodon and later the Fish Feeder. | R08, R06 | R08 |
| RB54 | POOR FIT | Ends the glide on a wall bump. | R08 | R08 |
| RB55 | SAME | Goes for badly hurt prey. | D520: hurt prey scores 1.5 below 30 % health | F2.19 |
| RB56 | SAME | Rules for valid prey. | `PreyRules.java`, `D.canTarget` | F2.19 |
| RB57 | SAME | A hit one fights back. | F2.21 stand or flee | F2.21 |
| RB58 | FAULT | Strikes only on ticks that divide by 20, so all vultures peck together. Nublar does not: each bite has its own start. | `BiteAttack.java:22` | F2.7 |
| RB59 | FAULT | Meat vanishes a stack at a time, with no clip. **Nublar has the same at the feeder**, fault 4. | `task/EatFromMeatFeeder.java:113-125` | F2.13 |
| RB60 | SAME | Rare acts have a low weight. | F2.3 idle weights | F2.3 |
| RB61 | SAME | Body leans into turns. | F2.25 for swimmers; lean on land waits (D337) | F2.25 |
| RB62 | POOR FIT | Swaps the whole control between air and ground. One control with modes is safer. | `HerdMoveControl` | R08 |
| RB63 | POOR FIT | Flyers take no fall damage. | R08 | R08 |
| RB64 | POOR FIT | Clips for flight. | D392 | R08 |
| RB65 | POOR FIT | Eggs on a timer without a mate. | F2.22 gates | none |
| RB66 | POOR FIT | Thrown eggs. | F1.9 | none |
| RB67 | POOR FIT | Spawn list and stats. | No natural spawns; all animals come from the lab | none |
| RB68 | FAULT | Two white parents give a random colour. Nublar does not have this: young inherit from both. | `D.java:3559` `CloneRoll.bredYoung` | F2.22 |
| RB69 | SAME | Sprinting people and flying arrows scare a flock. | D704, D713 noise places, D716 hearing | F2.21 |
| RB70 | SAME | The flight mixes "away" with the way it already runs, so it does not turn on the spot. | D710 herd flight heading with a 30° spread; D1193 turns on a curve | F2.18 |
| RB71 | SAME | The next flight goal lies in front. | D739, `ai.flee.min_gain_blocks` | F2.21 |
| RB72 | SAME | Long waits between small acts. | F2.3 idle weights | F2.3 |
| RB73 | IMPROVE | A bird lands on a big calm animal. See RA109. | no row | Design A8 |
| RB74 | TAKE | The bird calls and goes to the side when its seat moves. | no row | Design A8 |
| RB75 | SAME | A bird on its seat needs no thinking. | Costs less; used as is | Design A8 |
| RB76 | POOR FIT | Slow fall for birds. | R08 | R08 |
| RB77 | POOR FIT | Bird droppings from the air. The plan has no dung ("coprolites" is unassigned). | Unassigned backlog "The Dino Feed item, coprolites" | none |
| RB78 | SAME | Flat splats on the ground that never flicker. Same way for tracks and blood. | F2.14 flat pieces on real ground | F2.14 |
| RB79 | SAME | Small acts that only the player's game plays, with no message from the server. | Blink, breathing and tail lag are client only (F2.11, D745); idle picks `DinoAnimator.java` | F2.11 |
| RB80 | SAME | Voice by age and place. | D1084, D860 | F2.15 |
| RB81 | SAME | Clip choice by state. | `AnimationChoice.java` | F2.5 |
| RB82 | POOR FIT | Eggs on a timer. | F2.22 | none |
| RB83 | POOR FIT | Stats of a pigeon. | none | none |
| RB84 | IMPROVE | You see the food in the mouth: pick up at tick 6, swallow at 20, done at 25. The plan carries pieces at the mouth; our clips give the exact ticks. | D760 piece at the mouth (F2.13) | Design A5, F2.13 |
| RB85 | TAKE | A hit makes it drop its food. A player can rob a raptor. | D760: "a carrier drops its piece on AVOID, FIGHT or death"; the same for a bite in the mouth has no row | Design A5 |
| RB86 | POOR FIT | Short hops in the air. | R08 | R08 |
| RB87 | FAULT | The whole brain sleeps during a meal, so fear and love stand still. Nublar does not: the core group always runs. | `D.java:2947` | none |
| RB88 | SAME | A flight ends at a load; a meal goes on. | `D.java:2098`; "a load ends the flight" for R08 | R08 |
| RB89 | SAME | Idle layout. | F2.3 | F2.3 |
| RB90 | POOR FIT | Eggs on a timer. | F2.22 | none |
| RB91 | POOR FIT | Stats of a toucan. | none | none |
| RB92 | NUBLAR BETTER | Their sentry stands up for show. In the plan the sentry stands at the edge of the herd, looks out and raises the alarm. | `animation/DinoOneShots.java:17-19`; D858 | F2.12 |
| RB93 | SAME | Rise, stand and drop as clips. | Gallimimus `sentry` clip, `OneShotAction.SENTRY` | F2.12 |
| RB94 | SAME | A sentry looks at a visitor. | D858, F2.3 look within 8 blocks | F2.12 |
| RB95 | SAME | A hit ends the watch. | `DinoOneShots.java` ends the watch when it is no longer allowed | F2.12 |
| RB96 | POOR FIT | Taller box while it stands up. | F2.6 parts | F2.6 |
| RB97 | POOR FIT | The watch is short; it need not survive a reload. | `DinoOneShots.java` | none |
| RB98 | SAME | Idle layout. | F2.3 | F2.3 |
| RB99 | POOR FIT | Stats of a meerkat. | none | none |
| RB100 | SAME | A small animal kicks back when cornered. | D711 | F2.21 |
| RB101 | SAME | Same kick rule as the ostrich. | audit 199 | F2.7 |
| RB102 | POOR FIT | Eggs on a timer. | F2.22 | none |
| RB103 | POOR FIT | Stats of a kiwi. | none | none |
| RB104 | IMPROVE | Young climb on a swimming adult. See RA76. | D1199, backlog line 7528 | Design A7 |
| RB105 | TAKE | They slide off some seconds after the bank. | no row | Design A7 |
| RB106 | TAKE | The young lies still, looks the same way as the adult and does not steer. **In vanilla a mob on the back of a mob steers it**, so the young must say that it does not. | Vanilla `Mob.getControllingPassenger`; `Dinosaur` has no `canControlVehicle` | Design A7 |
| RB107 | IMPROVE | Wading is one of the calm acts. See RA32. | no row | Design A3 |
| RB108 | SAME | Young of tame parents are tame. | R03 | R03 |
| RB109 | SAME | Sit orders. | R04 (D804) | R04 |
| RB110 | POOR FIT | An orange on the head of a capybara. A joke from the web that does not fit the park. | none | none |
| RB111 | SAME | Taming and healing by food. | R03; feeding heals, `D.java:3779` | R03 |
| RB112 | SAME | Rears up and stares when you come near. | D702 warnings and reaction distance; Dilophosaurus intimidate display (F2.21) | F2.21 |
| RB113 | SAME | Hurt animals run to cover. | F2.21 flight; D738 cover | F2.21 |
| RB114 | POOR FIT | Climbing trees; no climbing species. | none, by design | none |
| RB115 | POOR FIT | Climbable blocks. | none, by design | none |
| RB116 | POOR FIT | A body turned to a wall. | F2.9 slopes | none |
| RB117 | POOR FIT | Climb clip. | none | none |
| RB118 | POOR FIT | Saved climb face. | none | none |
| RB119 | SAME | A lead pull wins. | F2.23 | F2.23 |
| RB120 | POOR FIT | Stats of a red panda. | none | none |
| RB121 | POOR FIT | Rolls into a ball. No species of ours can. Good reference for an ankylosaur. | none | none |
| RB122 | SAME | What counts as danger. | D704, D706, D713 | F2.21 |
| RB123 | SAME | Hiding as its own act. | F2.3 ladder | F2.3 |
| RB124 | SAME | Fire makes an animal run in every case. | audit 142, D322 burning animal runs to water | F2.12 |
| RB125 | FAULT | The peek is sent and no player ever sees it. Nublar sends no event without a reader: `VehicleClientInit.java:105` reads its own. | checked: the only other call, `PartEntity.java:351`, sends a vanilla event | none |
| RB126 | SAME | Clips that hold the last frame, and a sound just before the end. | `AnimationChoice.Loop.HOLD`, F2.5 markers | F2.5 |
| RB127 | SAME | State clock starts on the synced change. | F2.5 state with start tick | F2.5 |
| RB128 | SAME | Own state type, saved by name. | `DinoActivity.id()`; names in saves (java-best-practices.md) | F2.5 |
| RB129 | POOR FIT | Spikes that hurt on touch. No spiked species in Beta or Release 1. | none | none |
| RB130 | POOR FIT | Same. | none | none |
| RB131 | SAME | One kind of mob keeps away from another. | F2.21 villagers keep 8 to 12 blocks away (audit 263), roar fear (audit 115) | F2.21 |
| RB132 | POOR FIT | An animal worn as a hat. Small dinosaurs on a shoulder could follow in R02 for the Compsognathus. | R02 has no such row | none |
| RB133 | POOR FIT | A hat that hurts phantoms. | none | none |
| RB134 | POOR FIT | Saves for the hat. | none | none |
| RB135 | FAULT | Anyone can put a stack on a wild one or take it. Nublar does not have this: a player gives food and gets nothing back. | `D.java:3771-3820` | none |
| RB136 | POOR FIT | Collects any item. A dinosaur that steals tools annoys more than it pleases. | D760 carries food only | none |
| RB137 | SAME | Hunts small prey from a list. | `prey_preferences` in the species files, live bait F2.19 | F2.19 |
| RB138 | SAME | Sniffs and scrapes at the ground with soil bits. Our sniffground clips exist. | F2.3 idle pool has "sniff ground"; F2.14 dust | F2.14 |
| RB139 | POOR FIT | Quills. | none | none |
| RB140 | POOR FIT | Smaller box when curled. | none | none |
| RB141 | POOR FIT | Stats and taming of a hedgehog. | R03 | none |
| RB142 | FAULT | Random colour for the young. Nublar inherits, see RB68. | `D.java:3559` | F2.22 |
| RB143 | POOR FIT | Hovering insects. | none | none |
| RB144 | SAME | The body turns to where the head looks. | D1116 a standing animal turns its body with steps | F2.2 |
| RB145 | POOR FIT | Rain shelter. | see RA100 | none |
| RB146 | POOR FIT | Insects flee from frogs. | none | none |
| RB147 | SAME | Weighted choice of idle acts. | F2.3 | F2.3 |
| RB148 | POOR FIT | Biome list for spawns; no natural spawns. | none | none |
| RB149 | POOR FIT | Stats of a butterfly. | none | none |
| RB150 | NUBLAR BETTER | Runs straight when the way is clear and plans a path only when it is not. Nublar does this for bodies of any width, with fences and drops. | `ai/util/StraightWay.java` | F2.2 |
| RB151 | SAME | Costly tests take turns by the animal's number. | `SeekBank.java:131`, `SensorSpread.java`, F2.12 jobs spread (audit 133) | F2.13 |
| RB152 | POOR FIT | Rain stops the hunt. | none | none |
| RB153 | SAME | A frightened animal does not hunt. | F2.3 ladder | F2.3 |
| RB154 | POOR FIT | Stats of a dragonfly. | none | none |
| RB155 | SAME | Speed goes up with each stroke and down in the glide. | F2.25 light surge with each kick (D1072) | F2.25 |
| RB156 | SAME | One message starts the beat, and each player's game runs it. | F2.5 state and start tick; F2.25 bake of the kick | F2.25 |
| RB157 | SAME | A swimmer tries some turns until the water ahead is free. | `social/ContextSteering.java`; R07 for depth | R07 |
| RB158 | SAME | A new wish counts only when it differs enough, so no jitter. | Hysteresis in `ContextSteering`, `ThreatDisplay` | F2.2 |
| RB159 | SAME | Turns before the stroke. | F2.25 wide curves | F2.25 |
| RB160 | SAME | No player near, no idle motion. | F2.4 detail lines, F2.12 far animals | F2.4 |
| RB161 | SAME | Flees faster when the threat is closer. | F2.21 flight at the run or swim sprint | F2.21 |
| RB162 | FAULT | A young takes one parent's colour by a coin. Nublar mixes genes, `CloneRoll.bredYoung`. | `D.java:3559` | F2.22 |
| RB163 | POOR FIT | Stings. | none | none |
| RB164 | SAME | Glows by client math with an own offset for each animal. | `client/renderer/DinoGlowLayer.java`; D871 glowing animals | F2.20 |
| RB165 | POOR FIT | Melts on land. The Mosasaurus on land needs a rule of its own. | R07 | R07 |
| RB166 | POOR FIT | Bucket capture. | F4.5 cages | none |
| RB167 | SAME | Simple animals get a simple brain. | Capability set for each species, M6b (F2.3) | F2.3 |
| RB168 | POOR FIT | Crawls on all faces. | none | none |
| RB169 | POOR FIT | Path room for a flat body that tilts. | `social/BodyFit.java` for turns on the ground | none |
| RB170 | SAME | Grazes under water. | F2.13 for land plants; sea plants no species | none |
| RB171 | SAME | Washed ashore, goes back. | `SeekBank` is the mirror case; R07 | R07 |
| RB172 | SAME | Prey flees its own hunter, tries 10 spots and keeps a good way. | D739 three tries of the far point | F2.21 |
| RB173 | POOR FIT | Rolls like a ball when hit. | F2.7 knockback by mass | none |
| RB174 | POOR FIT | Brain off while it rolls. | none | none |
| RB175 | POOR FIT | Spikes. | none | none |
| RB176 | POOR FIT | Dries out on land; for the Mosasaurus later. | R07 | R07 |
| RB177 | TAKE | A hard push ends the meal, a light one does not. | audit 100: flinch at 5 % damage or more; the meal has no row | Design A5 |
| RB178 | POOR FIT | No turning, no jumping. | none | none |
| RB179 | POOR FIT | Buckets. | none | none |
| RB180 | POOR FIT | Stats of sea animals. | none | none |
| RB181 | TAKE | **Timers equal the clips**, so each act ends when its picture ends. Ours do not: a Brachiosaurus gets its water 17 ticks after its mouth touches the pond, and then the drink is cut at 5 of 20.7 seconds. | `D.java:2994-3000` fixed 100, 20 and 69 ticks; clip lengths in the animation files; the get-up is right (`DinosaurClipTimesTest.java`) | Design A5, F2.5 |
| RB182 | FAULT | Two of their timers miss the clip by 8 ticks. **Nublar has the same fault and larger**, fault 3. | `D.java:2994-3000` | Design A5 |
| RB183 | SAME | Few server triggers; the rest from the state. | F2.5: one pose state, GeckoLib triggers not used | F2.5 |

## Tally

| Verdict | RA | RB | Together |
| --- | --- | --- | --- |
| TAKE | 7 | 10 | 17 |
| IMPROVE | 4 | 7 | 11 |
| SAME | 55 | 86 | 141 |
| NUBLAR BETTER | 19 | 6 | 25 |
| POOR FIT | 41 | 64 | 105 |
| FAULT | 4 | 10 | 14 |
| **All** | 130 | 183 | 313 |

## Faults found in Nublar

Read in the code of this checkout. "New" means that no row of the plan names it as a fault of today's code. No fault was tried in the game.

| # | Fault | What the player sees | Where | Fix |
| --- | --- | --- | --- | --- |
| 1 | **Food that an animal cannot reach blocks all its other food.** The walk to an item on the ground has no reach test, no pause after a failed way, and it writes its goal again in each tick. The walk to a feeder ends as soon as another walk has the goal, and it then forgets the feeder. No hunt starts while the animal knows an item. Items nearer than 3 blocks are eaten also through a fence (`Eat.inReach` has no fence test). New for today's code; F2.13 plans the skip (BD-33 M56c) | A steak behind a fence, in a pit or on a ledge holds each hungry carnivore within 20 blocks at the wall. A full feeder stands beside it. The animal starves, or eats only when the item vanishes after 5 minutes. It also asks for paths all the time | `task/SetWalkTargetToFoodItem.java:58-69`; `task/WalkToNearestFeeder.java:123-147`; `D.java:2528-2532`; item sensor with no sight or reach test `D.java:2927-2932` | Design A1 |
| 2 | **A hunter does not notice a feeder that is filled later.** The hunt flag stays until the animal is full, and the walk to a feeder needs a brain with no hunt flag. New for today's code; D979 plans "feeder before hunt" | A raptor gets hungry, the player then fills the feeder, and the raptor walks past it. It eats there only when it comes near by chance | `task/SetHunting.java:69-71`; `task/WalkToNearestFeeder.java:36-39`; the only end of the flag `D.java:3128-3130` | Design A1 |
| 3 | **Meals and drinks do not fit their clips.** Fixed times of 100, 20 and 69 ticks against clips of 72 to 415 ticks. The get-up is right already. The lead reported clips that are cut short (playtest 0.0.36, from memory) | A Brachiosaurus lowers its neck for 83 ticks, gets all its water at tick 100 with its mouth just in the pond, and its neck jumps up in about 5 ticks. A Tyrannosaurus empties a feeder slot at tick 20; its mouth comes down at tick 28 | `D.java:2994-3000`; clip files in `assets/projectnublar/geckolib/animations/entity` | Design A5 |
| 4 | **One animal can empty the feeder slot in one meal: it eats until it is full or the slot is empty.** Planned: one serving for each bite (F2.13) | The food in the feeder vanishes at once, and a second animal gets none | `task/EatFromMeatFeeder.java:113-125` | Design A5, F2.13 |
| 5 | **The feet go to the water, and not the mouth.** A drink starts with the feet at most 2.24 blocks from the middle of the water block. The drink clip puts the mouth farther ahead: about 8 blocks for an adult Brachiosaurus and 3.5 for a Tyrannosaurus (computed from the models and clips). F2.13 plans head contact, with no numbers | At a narrow stream or a small pond the Brachiosaurus drinks from the grass on the far side | `task/Drink.java:31,56-58`; `task/SetWalkTargetToWaterSource.java:100-108` | Design A2 |
| 6 | **The nearest feeder hides the others.** The scan takes the nearest feeder that is not empty, not the nearest one with food that this animal eats. Small today, because feeders take meat only; it matters with the plant feeders of F3.5 | An animal beside a feeder with the wrong food does not go to the right one | `ai/sensor/NearestFeederSensor.java:60-61` | Design A1 |
| 7 | **Each player sees other attack, eat and drink clips.** The client rolls the variant. Planned: one synced state (F2.5) | Two players beside one animal see two different attacks | `animation/DinoAnimator.java:786-800` | F2.5 |

Known and planned already, seen again: a flinch at every damage, also from hunger (`D.java:4053`, audit 100); a bite lands 20 ticks after its start in all species, though the Dilophosaurus clip is 18 ticks long (`D.java:3065`, F2.5); an item that another animal took still feeds the eater (`task/Eat.java:73-84`, audit 468); a hit does not wake a sleeper (audit 84).

Looked for and not found: whole-cube block scans (`ai/NearestBlock.java` skips sections by palette), chunk loads by a search, entity scans in each tick for each animal, unsafe enum look-ups from saves or packets, counters sent in each tick, colours of the young that ignore a parent.
