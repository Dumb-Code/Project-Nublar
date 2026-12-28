# Ledger: Raxiores Of Raxiore 0.6, plant eaters, blocks, items and data (XC1 to XC239)

Catalogue: `12_ror_procedures_rest_data.md`. Designs H1 to H7: `38_designs_herbivores.md`. G, CO and MV are designs of the files 35 to 37.

`Dinosaur.java` and other bare class names are files of `common/src/main/java/net/dumbcode/projectnublar`. "Backlog" with a number is a line of `docs/plan/engineering-backlog.md`. The verdict is on merit; a decision of the lead that rules a row out stands apart in the same line.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
|---|---|---|---|---|
| XC1 | POOR FIT | One mega tick with hand-counted string timers. Useful only as a list of the clocks a fighting animal needs | Brain memories with expiry and typed synced values: `Dinosaur.java:267-406`, `getFightingBehaviours` 3059 | nowhere |
| XC2 | FAULT | A swing queued on a global list still lands after the attacker died or was stunned | Not in Nublar: the bite's hit sits in the brain behaviour and ends with it (`BiteAttack.java` `doDelayedAction`). No queued server work found | nowhere |
| XC3 | NUBLAR BETTER | One cube in front of the snout; a tail or side hit needs another cube | F2.7, D991: hit area per attack from the path of the striking bone | nowhere |
| XC4 | SAME | A long animal can be hit from its nose, not its middle | Body boxes and parts: `Dinosaur.isWithinBiteReach` 2851, `DinosaurPart.java`; F2.6 | nowhere |
| XC5 | IMPROVE | The swing bends a few degrees toward the target, so big animals miss less at the edge while a side-step still works | F2.7 turn lock and D991 areas; no aim help found | F2.7, with the strike area of D991; not designed here |
| XC6 | SAME | A long swing hurts each body once | F2.7 "once per body"; D992 saves the bodies a ram hit | F2.7 |
| XC7 | SAME | Look for victims, then line of sight, then hit | `BiteAttack.java` (`canSee`, reach); F2.7 | F2.7 |
| XC8 | SAME | No hits on friends and family | F2.7: no friendly hits on group or young | F2.7 |
| XC9 | SAME | One place cancels wrong hits | F2.7 (audit 100), R05 (audit 329) | F2.7 |
| XC10 | SAME | Heavy animals turn slowly | D757: `movement.turn_rate_deg_per_tick` 2 to 30, with the Agility gene (`SpeciesCoreConfig.java` `agility.turn_rate_spread`) | nowhere |
| XC11 | NUBLAR BETTER | Tuning is copied into each animal so old saves follow a change | Species data is read by reference and again at `/reload` (F2.1; `SkinState.java`) | nowhere |
| XC12 | SAME | Shared distance and bearing maths | Vanilla `Mth` and `DinoBodyRotationControl.java` | nowhere |
| XC13 | POOR FIT | Damage and delay read from a comma text | Species JSON with codecs (`SpeciesData.java:640`) | nowhere |
| XC14 | POOR FIT | A raised shield still slows you | F2.21 audit 206: a blocked ram, tail whip or stomp gives no slow and half the push. The lead has decided against the slow; on merit a slow hides that the block worked | nowhere (decided) |
| XC15 | IMPROVE | A stomp that catches you slows you and you cannot jump away | F2.21 ring of the stomp (audit 205); slow only when not blocked | F2.21: no-jump part not taken, a player would call it lost control |
| XC16 | POOR FIT | A failed parry spins your body and takes your controls for 2 s. A player hates that | F2.7 has recover ticks instead (6 and 16) | nowhere |
| XC17 | POOR FIT | As XC16, plus two formulas for the same spin (their bug) | Guard and parry belong to the other agent; no such formula in Nublar | nowhere |
| XC18 | TAKE | An animal or player held in jaws must not choke in a wall | R05 has it for riders only (audit 301) | Rule for the grab design of the other agent |
| XC19 | POOR FIT | The hit turns the victim's body for 2 s, checked for every creature in the world each tick | Clip `flinch` or `injured`; F2.10 line 5814 | nowhere |
| XC20 | POOR FIT | Effect that shortens jumps | Not planned; vanilla has no such effect and the ring of the stomp must stay jumpable (audit 205) | nowhere |
| XC21 | TAKE | Bleeding hurts with each step, more the faster you go, so you choose: move and bleed, or stand | F2.16 and D707 wounds slow by body part; no bleed found in the plan | CO1 (`36_designs_combat.md`) |
| XC22 | TAKE | A honey bottle stops the bleeding | None ("bleed", "honey bottle": no hit) | CO1: a counter-item is not in it; vanilla milk or honey would fit |
| XC23 | SAME | A big animal heals slowly when it rests | `GenomeEffects.tickRegen`, `Dinosaur.java:3089`; per species, Triceratops 386 ticks per half heart (D922) | nowhere |
| XC24 | POOR FIT | A tame animal gets 60 more health | D486: no stat bonus for a rank; stats come from genes | nowhere |
| XC25 | SAME | A shot at the rider meets the mount | R05 (audit 329: his own arrows pass; crosshair audit 390). Damage of others still hits the rider | R05 task plan may add it |
| XC26 | FAULT | Target copied to the client on every attack in the world | Not in Nublar: values are written on change (`customServerAiStep` 2935) | nowhere |
| XC27 | SAME | Pets of one owner do not fight | F2.7; R03 | R03 |
| XC28 | POOR FIT | Tie a cow to yourself and the predator that comes is tamed at once | R03 tames by trust over days (backlog 11231). D1056: no pets as live bait | nowhere |
| XC29 | SAME | A kill heals the victor | A carcass feeds, a fed animal heals (F2.1, F2.19 line "gets hunger back") | nowhere |
| XC30 | IMPROVE | A heavy bite knocks the shield down for 7 s | F2.7 (audit 261, 534): a shield stops the strike and wears. Vanilla has `LivingEntity.getSecondsToDisableBlocking` (3947), which the Warden uses | F2.7: override it for the T. rex bite, no new code path |
| XC31 | POOR FIT | Flag reset by hand at the end of each attack | SmartBrainLib `whenStopping`, `Dinosaur.java:3069` | nowhere |
| XC32 | FAULT | Swapped bounds: waits meant to vary are always the same, so animals tick like clocks | Checked: no swapped `nextInt` or `randomBetween` in Nublar | nowhere |
| XC33 | TAKE | Each Triceratops fights in its own way: brave, hasty, clever | Genes only: seven behaviour genes (D800); D725 and D726: clones nearly alike, no roll | **H3** in F2.3 and F1.5 |
| XC34 | SAME | Skins by number | `SkinState.java`, `HornLook.java` | nowhere |
| XC35 | SAME | Timeline of a short bite: hit at tick 9 of 25 | F2.7 hit tick per attack; the Triceratops has `attack1`, `attack2` | F2.7 |
| XC36 | IMPROVE | A sideways swing of the horns at what stands beside the head | F2.7 areas; `attack2` (1.04 s, neck and head) can carry it | F2.7: give `attack2` a hit area to the sides |
| XC37 | TAKE | Two horned animals that swing at each other lock horns instead of hurting each other | F2.18: a contest is a display at a distance | **H6** in F2.18 |
| XC38 | POOR FIT | The animal learns its reach from hits and misses. D991 knows the true reach, so there is nothing to learn | D991, `isWithinBiteReach` | nowhere |
| XC39 | IMPROVE | A short horn lunge from 12 blocks, hit window 13 ticks | F2.21 ram from 6 blocks with the hit on horn contact (D992) | G1 (`37_designs_creatures.md`) and CO6 (`36_designs_combat.md`) |
| XC40 | TAKE | Lunge against lunge becomes a duel | As XC37 | **H6** |
| XC41 | POOR FIT | As XC38 for the lunge | D992 | nowhere |
| XC42 | IMPROVE | A cooldown that differs per animal by its patience | F2.21 attack cooldown 20 to 60 ticks, by aggression | H3: patience moves the draw |
| XC43 | TAKE | The shove comes again and again in a duel | F2.18 | **H6** phase SHOVE |
| XC44 | POOR FIT | An armed counter-blow. Reads as cheating when the animal knows your next hit | Guard belongs to the other agent | nowhere here |
| XC45 | FAULT | A chance that is always true | No such roll found in Nublar's AI | nowhere |
| XC46 | IMPROVE | Hits on the frill do less than hits on the flank | F2.7 sections and the head wound slot (D707). No frontal guard | Horns take the strain: **H5**. The guard itself: other agent |
| XC47 | POOR FIT | Blow in the right moment does nothing at all | as XC44 | nowhere |
| XC48 | POOR FIT | Each blow taught shifts numbers nobody sees | D524 fight record already makes a victor bolder: dominance +10 % | nowhere |
| XC49 | POOR FIT | The animal learns the rhythm of your clicks and counters. Clever, but in a park a player fights a Triceratops once a week and never learns that it learns | D523 re-check; nothing like it | nowhere |
| XC50 | POOR FIT | A 3 s spinning sweep. No clip for it | Triceratops clips: `attack1`, `attack2`, `ram`, `ramwindup` | nowhere without a clip |
| XC51 | FAULT | Heavy animals are thrown as far as light ones: max where min was meant | Checked: resistance from body mass (D741), with GameTests | nowhere |
| XC52 | POOR FIT | Counter out of a duel, no clip | as XC50 | nowhere |
| XC53 | POOR FIT | Counter against a T. rex, no clip | as XC50 | nowhere |
| XC54 | IMPROVE | The body moves by a table of speed per phase of the clip, so feet fit the clip | `MovementGait.java` fits the clip rate to the ground speed; F2.7 turn lock | G1 has its own speed; no new table |
| XC55 | TAKE | The charge gathers pace, and a long run-up hits harder | F2.21 ram at the run speed, 4.0 blocks per second (D960). A player walks 4.3, so he outwalks it | G1 (`37_designs_creatures.md`) and CO6 (`36_designs_combat.md`); the pace can build up over 60 ticks, see the note in file 38 |
| XC56 | SAME | A missed charge brakes and turns round | F2.21 (audit 234): runs at most 10 blocks past, brakes, turns | nowhere |
| XC57 | TAKE | Both animals of a duel know each other and start together | F2.18 face-off (`ChallengeGroupLeader.java` `faceOff`) | **H6** |
| XC58 | TAKE | Heads stay together at a fixed distance | None | **H6** `lockedGap` |
| XC59 | TAKE | A duel ends when they part | BD-37 row M72b ends a face-off when one leaves | **H6**, same exit |
| XC60 | TAKE | A shove with next to no damage | F2.18: contests with no damage | **H6**: none at all |
| XC61 | IMPROVE | In a stand-off it circles, comes on or backs off by distance | D529 circling 30° to 90°, forward only; D753 reverse of 3 blocks | D529 and D753 as planned; **H4** shows the stand-off |
| XC62 | POOR FIT | Sideways steps from three blended clips. No sideways clip exists | D529 says so | nowhere without a clip |
| XC63 | SAME | It steps round on the spot with a dead zone | D346 step-turn; `Dinosaur.updateTurnIntent`, `DinoAnimator` `STEP_TURN_PACE` | nowhere |
| XC64 | TAKE | It weighs: how many hits can I take, how many can he? | `DinoNeedsUtils.java:77` adds up attack, armour and health; F2.21 uses the sum with ratio 2 (D722) | **H2** in F2.21, on the strength of CO2 |
| XC65 | POOR FIT | Windows in which a block counts | Guard belongs to the other agent | nowhere here |
| XC66 | TAKE | Enough blows from the front break a horn off. It grows back | F2.16 wounds have no horn; special drop only from a carcass (F2.1) | **H5** in F2.16 |
| XC67 | FAULT | A broken horn drops again each tick | No horn drop in Nublar yet; H5 drops on the change only, with a test | H5 |
| XC68 | TAKE | The strain fades in a calm time | D707: strain leaks over 600 ticks | **H5** `fadeTicks` |
| XC69 | POOR FIT | Set-up of the rhythm model | as XC49 | nowhere |
| XC70 | TAKE | A crouch before the fight tells you to go | F2.21: `roar`, then `ramwindup`. No step before the roar | **H4** adds the uneasy step; no crouch clip exists |
| XC71 | POOR FIT | Forgets the rhythm | as XC49 | nowhere |
| XC72 | NUBLAR BETTER | Pushes itself off walls every 30 ticks | `StuckLadder.java`, `BodyFit.java`, `GapTurns.java` | nowhere |
| XC73 | SAME | Heavy steps shake the ground | F2.15 step sounds from keys in the clip (D409); D324 shake, backlog 6880 | nowhere |
| XC74 | IMPROVE | Your own mount does not shake your view | D324 has a client switch, no rule for the own mount | R05: skip the shake of the animal that you sit on |
| XC75 | SAME | The tail swings out in a turn | F2.11 tail lag, backlog 6057 | nowhere |
| XC76 | SAME | List of clips for a horned animal | F2.10 line 5785 lists 21 wishes | nowhere |
| XC77 | IMPROVE | You can feel the pack come closer in steps | F2.19: stalk, then the leader's call after 30 to 120 ticks | **H1**: the nerve is the step, shown by creep, freeze and strike |
| XC78 | SAME | Only a healthy pack hunts | F2.19 end below half the members; D523 30 % health; stamina above a third | nowhere |
| XC79 | IMPROVE | A mate that joins knows what the pack is doing | `GroupManager.java`; pack plan D1020 | H1: mates make each other braver |
| XC80 | TAKE | Waiting makes it bolder | D709 biases the ambush wait (600 to 1,200 ticks); nothing for a stalk | **H1** nerve |
| XC81 | TAKE | No stalk lasts for ever | F2.19 gives an ambush 600 to 1,200 ticks (D709) and a stalk no limit | **H1** `longestTicks` |
| XC82 | TAKE | A hurt pack goes | D523: below 30 % health a fighter breaks off; half the members | **H1**: 40 % while it only stalks |
| XC83 | IMPROVE | A blow makes the raptor jump back and think again | D524, D523 | H1: a hit ends the wait. The step back after a bite: other agent |
| XC84 | POOR FIT | Now and then one attacks out of turn by chance | All attack at the leader's call (audit 870). Chance hides the reason from the player | H1: the nerve does it, with a reason |
| XC85 | TAKE | Turn your back and it comes | D709: front 60°, back 120°, for the choice of approach only | **H1** |
| XC86 | TAKE | Run and it gets bolder, walk at it and it loses heart | None | **H1** |
| XC87 | TAKE | Look at it and it stops | None for a player: D521 ends a stalk when an animal takes the hunter as its threat, which a player never does. `reports/Proposed new dinosaur animations.md:70` has "freeze when watched" as an idea | **H1** |
| XC88 | IMPROVE | It ducks when near. No crouch clip | D53 waits for the clip "Crouch-then-leap" | later, with the clip |
| XC89 | TAKE | It strikes from farther when you come toward it | Fixed reach plus 1 block (`BiteAttack.java` `FOLLOW_THROUGH_BLOCKS`) | **H1** `LOOK_AHEAD_TICKS` |
| XC90 | POOR FIT | Weak bite out of the crouch | D53 | nowhere |
| XC91 | SAME | Timeline of a bite | F2.7 | nowhere |
| XC92 | IMPROVE | Bite, then away from you for 1 to 4 s | audit 870 gives 20 ticks between bites of a pack; D529 circles | other agent (hit and run) |
| XC93 | FAULT | Hurts by touch every tick with no swing | Not in Nublar: each hit has an attack behaviour | nowhere |
| XC94 | SAME | Stops walking when near enough | `ChaseWalk.java` `hasReachedTarget` | nowhere |
| XC95 | IMPROVE | A hurt raptor sits down apart to heal | D922 heal at one rate, awake or asleep; F2.12 rest | F2.12: a retreat from a fight ends in a rest, clip `rest` exists |
| XC96 | SAME | Scratches and calls between hunts | F2.3 idle picks, F2.18 calls | nowhere |
| XC97 | SAME | Turns on the spot | as XC63 | nowhere |
| XC98 | SAME | Tail in four parts follows | F2.11 tail lag | nowhere |
| XC99 | SAME | Head follows you | F2.11 head look | nowhere |
| XC100 | SAME | Goals behind small tests | Brain activities, `startCondition` | nowhere |
| XC101 | SAME | Clip list for a middle-sized hunter | Velociraptor has `stalk`, `pounce`, `roar`, `startled`; the Sorna model has no `stalk` | H1 uses `move.walk` first |
| XC102 | POOR FIT | Plumbing | `Dinosaur` fields | nowhere |
| XC103 | FAULT | Spawns on any place and light | Nublar has no wild spawn of dinosaurs (no mob spawn in either loader's biome changes) | nowhere |
| XC104 | SAME | Random skin; random start of the body clock so a herd does not move in step | Hatch roll (`CloneRoll.java`); `SensorSpread.java`, offsets per id | nowhere |
| XC105 | FAULT | Runs a command each tick to undo left hands | Not handled and not needed in Nublar: no dinosaur holds an item in a hand | nowhere |
| XC106 | SAME | Active by day, quiet by night | D97 activity windows, `SpeciesData.java:671` | nowhere |
| XC107 | SAME | Sits now and then | F2.3 short sit; `Rest.java` | nowhere |
| XC108 | SAME | Lies down, sleeps, wakes | F2.12; `isSitting`, `isRising` | nowhere |
| XC109 | SAME | It notices a sneaker later, also in its sleep | F2.21 detection: sneak 25 %, sprint 60 %; D857 sleeping | nowhere |
| XC110 | SAME | What it fears is a list in data | Clades and prey lists: `PreyRules.java`, tags `clade/<clade>` (F2.1) | nowhere |
| XC111 | TAKE | A thief that you corner drops the loot | D1056: raptors steal only food; no drop rule found | F2.13: a carried piece falls when its carrier is hurt (one line, no design) |
| XC112 | SAME | Walks to food on the ground and takes it | `SetWalkTargetToFoodItem.java`, `Eat.java` | nowhere |
| XC113 | IMPROVE | One takes the food of another | F2.13: rank order at a carcass, D760 take-away (backlog 6541) | F2.13: a higher rank may take a carried piece |
| XC114 | IMPROVE | The robbed one steps back, the thief runs | F2.18 give way (D765) | with XC113 |
| XC115 | SAME | Food shows in the mouth while it eats | D760 carried piece, backlog 6541 | nowhere |
| XC116 | SAME | A stack is eaten one item at a time | `Eat.java` (`foodItemstack.shrink(1)`) | nowhere |
| XC117 | POOR FIT | Drops what it cannot eat | No dinosaur picks up other items | nowhere |
| XC118 | POOR FIT | A bite takes food out of your bag | D1056 (lead): only food that lies about, not from players. On merit a good shock, but a player cannot guard against it | nowhere (decided) |
| XC119 | POOR FIT | A shield stops the theft | as XC118 | nowhere |
| XC120 | FAULT | Cooldown written on the victim instead of the thief | Not in Nublar | nowhere |
| XC121 | SAME | Quick nip | F2.7 | nowhere |
| XC122 | FAULT | Reach bonus asks the wrong creature | Not in Nublar: `isWithinBiteReach(target)` asks the target | nowhere |
| XC123 | SAME | A blow stops the meal | `isHuntingBlocked`, flinch state; F2.7 (audit 100): a heavy hit stops the act | nowhere |
| XC124 | NUBLAR BETTER | Walk or run clip by speed | `MovementGait.java`: smoothed, with a hold and a leg clock | nowhere |
| XC125 | IMPROVE | A follower keeps 22 blocks away | F2.19 spring distance 6 to 14 | H1: watched from up to 24 blocks |
| XC126 | SAME | Goals behind tests | as XC100 | nowhere |
| XC127 | SAME | Clips in three parts: enter, stay, leave | `rest`, `restidle`, `getup` (`AnimationChoice.java`) | nowhere |
| XC128 | SAME | A grazer runs from what it sees in front | F2.21 blind spot field (D717), D218 flee | nowhere |
| XC129 | POOR FIT | A burst of light blinds all round. An invented organ | F2.24 has the spit of the Dilophosaurus | nowhere |
| XC130 | IMPROVE | The defence is used up where you can see it | None | The idea carries **H5**: a horn that is gone hits less |
| XC131 | FAULT | Picks a random missing part | Not in Nublar; H5 picks the horn by the side of the blow | nowhere |
| XC132 | FAULT | Used parts never come back | H5 has a growth time, with a test | H5 |
| XC133 | POOR FIT | Shear a living animal for loot | Horn drop: see the lead question of H5 | nowhere |
| XC134 | IMPROVE | Grazes and at last eats the block | `GrazeSpots.java`; feature-specs 1631: diet blocks are eaten, idle grazing leaves the block | nowhere: their scan of 216 blocks per tick is a cost fault |
| XC135 | POOR FIT | Walks on the sea floor | D742 floats at a waterline | nowhere |
| XC136 | SAME | Tail, neck and lean in code | F2.11; lean after Beta (D337) | nowhere |
| XC137 | SAME | Clip list, one never plays | `AnimationChoice.java` | nowhere |
| XC138 | SAME | Skins by weight | F2.4 skin sets and genes | nowhere |
| XC139 | SAME | A giant shrugs off small harm | D793: berry bush does nothing (`isInvulnerableTo`); armour 10 | nowhere |
| XC140 | TAKE | A gentle giant bears some blows before it turns. Several hits in half a second count once | F2.21: after any damage the answer comes at once | **H4** in F2.21 |
| XC141 | TAKE | You see its temper before it strikes | F2.21: roar only | **H4** uneasy step, clip `shakehead` or `headshake` |
| XC142 | IMPROVE | Its rage ends | D769 after 200 ticks with no hit | **H4** cools by time |
| XC143 | POOR FIT | Counts kills, laughs | None | nowhere |
| XC144 | SAME | Tail swat at what stands behind | F2.21, F2.7: tail whip behind and at the sides, clip `tailwhip` | nowhere |
| XC145 | SAME | Opens its rage with a roar and a shaking ground | F2.21: `roar` 9.5 s; D324 shake within 96 blocks | nowhere |
| XC146 | POOR FIT | The roar itself hurts all round it | F2.21: a warning does no harm | nowhere |
| XC147 | POOR FIT | A second roar kills by a share of your health | as XC146 | nowhere |
| XC148 | FAULT | A choice out of reach is never drawn again, so it stands still between 5 and 10 blocks | No attack choice in Nublar yet (one `BiteAttack`) | Note for F2.21: draw only among the attacks that reach |
| XC149 | SAME | Stomp with dust of the ground | F2.21 (audit 205); F2.14 dust; clip `Stomp` | nowhere |
| XC150 | FAULT | 2,000 packets for one stomp | Checked: every `sendParticles` in Nublar is one packet with a count | nowhere |
| XC151 | POOR FIT | Neck sweep that also hits behind | D991 areas | nowhere |
| XC152 | TAKE | A calm call settles the herd | F2.18 calls gather, warn and alarm; none ends an alarm. D859 ends by time (200 ticks) | **H4** all-clear call; no healing |
| XC153 | POOR FIT | Kills who climbs on | R05 rides the Brachiosaurus; backlog 11044: you can stand on animals | nowhere |
| XC154 | SAME | Steps and shake | as XC73 | nowhere |
| XC155 | SAME | Leans into a turn | D337: after Beta | nowhere |
| XC156 | SAME | Looks at its mates | F2.3 idle pick "Look at a mate", backlog 4864 | nowhere |
| XC157 | SAME | Two that look at each other talk | F2.18 greeting and answer (D1019) | nowhere |
| XC158 | SAME | The neck follows in a wave | F2.11 head look over the neck bones | nowhere |
| XC159 | SAME | Turns on the spot | as XC63 | nowhere |
| XC160 | SAME | Breaks leaves on its way | `BodyBreaks.java:91`, mobGriefing kept; only at a run (backlog 4578) | nowhere. Breaking logs: poor fit in a park |
| XC161 | SAME | Every 7th tick | `BodyBreaks.java` works on the movement box | nowhere |
| XC162 | NUBLAR BETTER | Floats by three pushes | D742 waterline, damped step; `SwimTravel.java` | nowhere |
| XC163 | IMPROVE | Swims about when nothing is wrong | D755 calm swim; land animals go to a bank (`SeekBank.java`) | nowhere for the six land species |
| XC164 | SAME | Goal tests and clips | as XC100 | nowhere |
| XC165 | SAME | Tail follows the leader | F2.11 tail lag | nowhere |
| XC166 | SAME | Neck bends joint by joint | F2.11 | nowhere |
| XC167 | SAME | Turns the short way round | Vanilla `Mth.rotLerp`; backlog 5368 | nowhere |
| XC168 | IMPROVE | One place decides where the head looks: rider, target, way, mate | `DinosaurLookAtTarget.java`: newcomer before look target; F2.11 | F2.11: write the order down as one list |
| XC169 | NUBLAR BETTER | Hit place from the head pose that the client sent | D991 and the bake | nowhere |
| XC170 | IMPROVE | The rider locks the head of his mount | R05 (audit 266): the rider looks round freely | R05: not needed then |
| XC171 | SAME | Tips up and down in water | F2.11 slope and swim layers; D742 | nowhere |
| XC172 | SAME | Turns on the spot | as XC63 | nowhere |
| XC173 | IMPROVE | A bite with the head turned reaches less far | D991 area turns with the animal; reach does not shrink | other agent (bite) |
| XC174 | SAME | A ridden animal does not dodge | R05 (audit 295): brain off while the owner steers | nowhere |
| XC175 | IMPROVE | A roar pushes you back | F2.21: no push from a roar | nowhere: the ram and the stomp push (audit 55) |
| XC176 | TAKE | A flask that dazzles a predator | Dart gun for capture (backlog 10629); nothing that dazzles ("flash", "flare", "stun grenade": no hit) | Idea for the park tools (Release 1), needs an item sprite |
| XC177 | TAKE | Dazzled animals stop for 5 s | D1041: the spit blinds players; nothing blinds a dinosaur | with XC176 |
| XC178 | POOR FIT | Eating it makes you ill | Vanilla spider eye does this | nowhere |
| XC179 | POOR FIT | Pushes off solid blocks along its whole body each time | `BodyFit.java` | nowhere |
| XC180 | NUBLAR BETTER | Four probes and a nudge | `StuckLadder.java` | nowhere |
| XC181 | SAME | Is there water? | `WaterProbe.java` | nowhere |
| XC182 | POOR FIT | Hunts in three dimensions in the sea | No sea hunter in Beta; R02 species | note for a later water species |
| XC183 | FAULT | Large animals go through portals after a search of the whole box each tick, and can land in lava | D1075: no search for room at a portal. Vanilla handles the travel | nowhere |
| XC184 | SAME | Sends keys only on change | Vanilla `LocalPlayer` sends its keys only when they change (`lastSentInput`) | R05 |
| XC185 | IMPROVE | Holding the key charges the attack | R05 has no attack design yet | R05 task plan |
| XC186 | POOR FIT | Keys for up and down | The three mounts walk | nowhere |
| XC187 | SAME | A heavy mount turns like a heavy animal | R05 (audit 266): own turn rate | nowhere |
| XC188 | POOR FIT | Steers under water with a dead zone | No swimming mount | nowhere |
| XC189 | POOR FIT | Option: only forward | Vanilla input is enough | nowhere |
| XC190 | IMPROVE | The view goes farther out on a big mount | R05 reference: a third-person view that walls pull closer | R05: computed by the client, not synced each tick |
| XC191 | SAME | Switches with a label | Config screen, comfort switches (R05) | nowhere |
| XC192 | POOR FIT | Locks the roar key | R05 has no roar key | nowhere |
| XC193 | IMPROVE | Shows the keys when you mount | Vanilla shows its line for getting off; no plan line for the ride keys | R05 task plan |
| XC194 | FAULT | Simple tests run for every creature each tick | Checked: Nublar has only level tick listeners (`LevelWork.java`) | nowhere |
| XC195 | POOR FIT | Health bar sent to the player each tick | Vanilla draws the mount's hearts | nowhere |
| XC196 | FAULT | Test commands ignore the named animal | Nublar's debug command asks the watched animal (row M133b) | nowhere |
| XC197 | POOR FIT | Plumbing | other agent (grab) | nowhere |
| XC198 | NUBLAR BETTER | A shake is an invisible creature | D324: footstep and roar events, no entity | nowhere |
| XC199 | NUBLAR BETTER | Shake falls off with distance, with a slider | D324, D395 (falls with the square of the distance), D396 (vanilla's Distortion Effects slider), D489, D490 | nowhere |
| XC200 | FAULT | A typing error sets the shake to 0 | Nublar has no such text field | nowhere |
| XC201 | FAULT | Replaces the sky by reflection and swallows errors | No sky code in Nublar | nowhere |
| XC202 | FAULT | 1,100 lines that do nothing each frame | Checked: no empty render listener | nowhere |
| XC203 | SAME | An axe strips the new logs | R01 (audit 106) | nowhere |
| XC204 | SAME | Shears take a fern | R01 drops; vanilla loot condition | R01 |
| XC205 | SAME | Leaves drop a cone | R01 drops | R01 |
| XC206 | POOR FIT | Shelf mushrooms on trunks. New art for a set piece | R01 has five plants, no mushroom. Vanilla's fallen trees carry mushrooms already (`TreeFeatures.java:168`) | **H7** uses vanilla mushrooms |
| XC207 | SAME | Low plants share a template | R01; D365 own models; audit 494 tags | nowhere |
| XC208 | SAME | Two-block horsetail | R01 Horsetail | **H7** places it |
| XC209 | SAME | Whole wood family | R01 four sets (audit 106) | nowhere |
| XC210 | FAULT | A wood that cannot be made or found | R01 acceptance: each block places, crafts, breaks and drops | nowhere |
| XC211 | SAME | Leaves let light through | Vanilla leaves | R01 |
| XC212 | FAULT | Wooden doors sound like stone | R01 acceptance does not name the sound | R01: add one line, sounds of oak |
| XC213 | SAME | Raw and cooked meat | D962: raw 3, cooked 8 | nowhere |
| XC214 | POOR FIT | Quick snack | No mushroom items | nowhere |
| XC215 | SAME | A salad gives its bowl back | audit 480 for feeders; vanilla remainder | nowhere |
| XC216 | POOR FIT | Bacteria to eat or throw | as XC176 | nowhere |
| XC217 | POOR FIT | Each species is tamed by its own dish | R03: trust by diet food over days | nowhere: a burger that tames breaks the tone |
| XC218 | SAME | Horn as an item | F2.1 special drop; sprite Missing (art-list 2287) | H5 waits for it |
| XC219 | POOR FIT | A thigh is cut on the stonecutter | Carcass stages give meat by hand (F2.1) | nowhere |
| XC220 | SAME | Cooking times | Smelt, smoke, campfire exist for all six meats, 0.35 experience each | nowhere |
| XC221 | POOR FIT | Burger with T. rex meat | as XC217 | nowhere |
| XC222 | FAULT | A recipe asks for an item that cannot be had | F1.12: every lab item can be made in survival, no such recipe found | nowhere |
| XC223 | POOR FIT | A dish of nine wild things | R01 plants feed animals | nowhere |
| XC224 | SAME | Recipes of a wood set | R01 | nowhere |
| XC225 | SAME | Loot tables of blocks | datagen in `common/src/generated` | nowhere |
| XC226 | SAME | Tags steer behaviour | `clade/<clade>` tags (F2.1) | nowhere |
| XC227 | SAME | Block tags | datagen; audit 494 | nowhere |
| XC228 | FAULT | Logs that are no logs: no charcoal | R01 audit 106 tests fire, fuel and stripping; "charcoal" has no hit in the plan | R01: add the tag `minecraft:logs_that_burn` to the test |
| XC229 | NUBLAR BETTER | No advancements | F1.12 (backlog 3665), D493 | nowhere |
| XC230 | POOR FIT | One biome with no monsters | A park is built where the player wants | nowhere |
| XC231 | FAULT | Spawns listed twice, so twice as many | Checked: Fabric adds by code (`ProjectNublarFabric.java:161`), NeoForge by one modifier each | nowhere |
| XC232 | POOR FIT | Wild dinosaurs per biome | All dinosaurs come from the lab | nowhere |
| XC233 | SAME | Giant trees from saved pieces | Vanilla 26.2 has `template` as a feature (`Feature.java:151`), so no code is needed. No giant tree is planned | note for R01 |
| XC234 | POOR FIT | Trees 48 blocks tall. A new wood theme nobody asked for | R01 wood sets have no names yet | nowhere |
| XC235 | IMPROVE | Fallen trunks lie in the forest | None. Vanilla 26.2 has `fallen_tree` (`Feature.java:63`) | **H7** |
| XC236 | TAKE | Horsetail grows only at the water | R01 "worldgen in listed biomes", no design yet | **H7**; vanilla does it for sugar cane (`VegetationFeatures.java:662`) |
| XC237 | SAME | Patches of ferns | R01 | **H7** gives the pattern |
| XC238 | SAME | Mud and sea grass | Vanilla | nowhere |
| XC239 | FAULT | Test pieces shipped in the jar | Checked: `herd_*.nbt` are left out (`multiloader-loader.gradle:64`) | nowhere |

## Tally

| Verdict | Rows |
|---|---|
| TAKE | 30 |
| IMPROVE | 31 |
| SAME | 85 |
| NUBLAR BETTER | 10 |
| POOR FIT | 56 |
| FAULT | 27 |
| Sum | 239 |

## Faults found in Nublar

Read in the code, not run in the game. File 26 lists some of the same places; they are here because rows of this catalogue led to them.

| # | Where | What the player sees | Fix |
|---|---|---|---|
| 1 | `entity/dinosaur/ai/behavior/action/ThreatDisplay.java:43`, started by `ai/behavior/social/ChallengeGroupLeader.java:92` | Two Triceratops, Gallimimus or raptors settle their rank, and both roar with the voice of a T. rex. The same call starts in `LargeCarnivoreFight.java:88` | Play `entity.getRoarSound()` and nothing when it is null. Only the T. rex overrides it (`TyrannosaurusRexEntity.java:193`). F2.21 has the same line for warnings, not for rank contests |
| 2 | `entity/dinosaur/Dinosaur.java:2962` (`new ThreatDisplay<>(34)`) | The roar of a rank contest breaks off after 1.7 s. The Triceratops clip lasts 3.54 s and the Brachiosaurus clip 9.5 s | End the pose after the length of the clip, as `DinoOneShots.start` does with `DinoAnimationLengths.lengthTicks`, and keep the face-off (`FACE_OFF_TICKS`, 40) as long |
| 3 | `ThreatDisplay.java`, header comment | Nothing. It says "not wired into any activity group", and `Dinosaur.getAlwaysRunningBehaviours` runs it. The next reader may delete a live class | Correct the comment |
| 4 | `entity/dinosaur/animation/AnimationChoice.java:26` (`FLINCH` lists only `flinch`) | A Triceratops that is hit shows nothing, although its hit clip `injured` (3.17 s) is in its file and fits the model | Known: F2.10 renames it (backlog 5814). Until then one more name in the list does it |
| 5 | `entity/dinosaur/animation/OneShotAction.java:14`, clip `call` of the Triceratops, started by `LeaderJourney.java:326` | The leader of a Triceratops herd stops for 45 ticks to call before each journey, and only its head, jaw, body and tail move: 21 of the 27 bones of the clip are not in the model | Known as Q11 of the art list (artist). Until then the leader can play `speak`, where 2 of 6 bones are missing, or set off at once |
| 6 | `docs/plan/engineering-backlog.md` F2.21 with D960 (plan, not code) | A Triceratops that charges at 4.0 blocks per second never reaches a player who walks away at 4.3 | G1, decision G1-a in file 37 |
| 7 | `entity/dinosaur/Dinosaur.java:4048` (`this.getOwner().is(player)`) | A hit on a tame dinosaur whose owner is offline is an error on the server (`getOwner()` is null there); a melee hit is only logged and lost, an arrow would stop the server (read in the code, not tested). Taming is not in the game yet, so only a command gets there | `this.isOwnedBy(player)`. Known for R03 (backlog 11356) |
| 8 | `entity/dinosaur/HerbivoreDinosaur.java` and `Dinosaur.actuallyHurt` 4044 | You can hit a plant eater until it dies. It does not run, warn or strike | Known: F2.21. H2 and H4 give the rules |

**Checked and clean**, the faults of this mod that Nublar does not make: random limits in the wrong order (XC32), hits that land after the attacker is gone (XC2), 2,000 packets for one stomp (XC150), work for every creature in each tick (XC19, XC194), push that ignores the weight (XC51), breaking blocks with mobGriefing off (XC160), double entries for world generation (XC231), test structures in the jar (XC239).
