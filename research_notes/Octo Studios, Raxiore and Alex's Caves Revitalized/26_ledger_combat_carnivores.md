# Ledger: combat, carnivores and wounds (Raxiores Of Raxiore XB1 to XB226, Sauramax SM1 to SM115)

One line for each catalogue row. The verdict is on merit. Where a decision of the lead rules an idea out, the line says so apart from the verdict.

- **Verdicts:** TAKE (new for Nublar), IMPROVE (makes a planned or built thing better), SAME (Nublar has it or plans it as good), NUBLAR BETTER, POOR FIT (with the reason), FAULT (their mistake, with the check of Nublar).
- **Paths:** Java files are under `common/src/main/java/net/dumbcode/projectnublar/`; `backlog:N` is a line of `docs/plan/engineering-backlog.md`; a package or D-number is in that file.
- **CO1 to CO8** are in `36_designs_combat.md`. **N1 to N6** are the faults at the end of this file.
- "-" in the last column: nothing to do.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
|---|---|---|---|---|
| XB1 | SAME | A big theropod gets its own health, armour, bite and speed. Nublar has the same set per species, with lower damage (16 against 30) | species data, T. rex 155 HP, armour 12, attack 16 (`data/projectnublar/species`) | - |
| XB2 | SAME | Armour as the difference between two giants; the Triceratops has the most armour of the six for the same reason | species data, Triceratops armour 14 | - |
| XB3 | POOR FIT | Numbers of a Spinosaurus; Nublar has no Spinosaurus and no clip for one | no Spinosaurus file in `geckolib/animations/entity` | - |
| XB4 | NUBLAR BETTER | An effect that slows the turn. Nublar already has a turn rate per animal from mass and size, and a wound can scale that | `Dinosaur.maxTurnDegrees` Dinosaur.java:2801, `turnCircle` :2718 | - |
| XB5 | IMPROVE | The rider sits at a fixed point above the body. A seat that follows the back bone moves with the walk | R05 backlog:11547; F2.8 back tops backlog:5563 | R05 (rider seat from the bake) |
| XB6 | SAME | A species that ignores one kind of damage. Nublar does it for berry bushes and scales fire by gene | D793 backlog:4276; `GenomeEffects` fire, Dinosaur.java:3922 | - |
| XB7 | IMPROVE | A ridden animal does not hurt its owner, the owner's other animals or a team mate | own group is spared: audit 198 backlog:5507; teams not named | R05, with vanilla `isAlliedTo` |
| XB8 | TAKE | One key gives two attacks: a tap is the quick one, a hold is the strong one | R05 has no key design ("no full design yet") backlog:11547 | CO7 |
| XB9 | TAKE | One press never fires twice | as XB8 | CO7 |
| XB10 | FAULT | Movement keys sent as own booleans, although vanilla sends the input. Nublar has no such packet for a ride | vehicles use one input path; R05 not built | R05: use vanilla `Input` |
| XB11 | TAKE | The rider reads "Ram [hold R]" only while a ram is possible, with the key that he bound | `client/vehicle/KeyList.java:11` does it for vehicles; R05 has none | CO7 |
| XB12 | IMPROVE | One line per move of the ridden animal; the vehicle list can draw it | `client/vehicle/KeyList.java:11` | CO7 |
| XB13 | NUBLAR BETTER | Rare colours by a random roll at spawn; Nublar gets them from the genome, which the player edits | `api/dinosaur/SkinProfile.java`; F1.5 genes | - |
| XB14 | NUBLAR BETTER | Four fixed skins against gene-made coats | `api/dinosaur/SkinProfile.java` | - |
| XB15 | NUBLAR BETTER | Weights of fixed skins | as XB14 | - |
| XB16 | POOR FIT | A Christmas skin once per world; a park animal keeps the looks of its genome | as XB14 | - |
| XB17 | POOR FIT | A joke name tag with music; it breaks the tone of a survival park | none, and not planned | - |
| XB18 | SAME | The pattern is a layer apart from the colour | `api/dinosaur/SkinProfile.java` | - |
| XB19 | POOR FIT | A limit on wild spawns. Dinosaurs never spawn by themselves, cloning is the only source | backlog:59 | - |
| XB20 | POOR FIT | Skin by biome of the spawn; no natural spawns | backlog:59 | - |
| XB21 | FAULT | Two tables give one animal two different skins. Nublar has one source, the genome | `api/dinosaur/SkinProfile.java` | - |
| XB22 | SAME | Adult and swim overlay drawn as layers | F2.10 and `SkinProfile` layers | - |
| XB23 | FAULT | Skin tests that overlap. Nublar's look is one value per layer | `SkinProfile` | - |
| XB24 | POOR FIT | An animal buried under sand jumps out. It needs a hide clip and a rise clip that do not exist. Bounded form: a predator that lies still in tall plants | no such clip; ambush style D709 (F2.19) | F2.19 ambush (planned) |
| XB25 | FAULT | Every clip test runs each client tick. Nublar picks one state | `DinoAnimator.heldState` DinoAnimator.java:410 | - |
| XB26 | NUBLAR BETTER | Clip timers sent every tick. Nublar plans one synced pose with its start time | F2.5 backlog:5259 | - |
| XB27 | SAME | A list of the clips that a fighting theropod needs. Block, parry, crouch and guard clips do not exist for the T. rex | T. rex clip list; new clips are the artist's (D331) | Art list, for the artist only |
| XB28 | POOR FIT | The same list for grab, hang and bury moves; none of these clips exists | no grab, hang or hide clip | waits for D532 clips |
| XB29 | POOR FIT | Clip list of a semi-aquatic hunter | no Spinosaurus | R07 as a check list |
| XB30 | FAULT | A throw clip that can never play. Nublar has the same class: a behaviour for idle clips that nothing starts | `IdleAnimationBehaviour` has no caller; F2.3 brings the idle clips | F2.3 |
| XB31 | IMPROVE | You see that a guard is broken. Nublar shows a hurt animal by its stance and wounds | injured stand-in below 30 % (F2.10), wounds D485 | F2.16 |
| XB32 | SAME | The neck comes round in a chain behind the look | F2.11 head look with a spring backlog:5978; `TurnEasing.java:21` | - |
| XB33 | SAME | The neck stops following in a strike, so the clip owns the neck | F2.11 strike claim backlog:5978 | - |
| XB34 | SAME | The tail drags behind a turn | F2.11 layer 10 "Tail lag" backlog:6025 | - |
| XB35 | IMPROVE | The tail is stiffer in some poses. One factor per pose on the planned spring | F2.11 springs per bone backlog:6025 | F2.11 (factor for run 1.0, rest 0.5) |
| XB36 | SAME | A heavy tail swings slower | one delay per species backlog:5368 | - |
| XB37 | SAME | The body leans into a turn. The lead moved the lean out of Beta | D337 (not in Beta); swim bank D1072 | - |
| XB38 | IMPROVE | The head goes up or down to the height of the prey in a strike | F2.11 head look; strike claim turns it off in the clip | F2.11: keep pitch at 50 % in a bite |
| XB39 | TAKE | The ridden animal looks where the rider looks, up and down too | R05 has no head rule | CO7 (R05), through the F2.11 head look |
| XB40 | TAKE | A calm animal watches the player who walks along the fence, then a mate that runs | F2.3 looks only at a still player within 8 blocks, 45-90 ticks | CO8 |
| XB41 | SAME | A long neck bends in an S as it turns | F2.11 springs per bone; F2.9 necks | - |
| XB42 | FAULT | Neck angles synced twice. Nublar computes the neck on the client | F2.11 "every layer steps on the client tick" backlog:6035 | - |
| XB43 | SAME | A swimmer tips up and down with its way | D1072 swim pitch and bank (F2.25) | - |
| XB44 | POOR FIT | A side-step walk blend; no sideways walk clip exists | six species have `walk` and `run` only | - |
| XB45 | IMPROVE | The side of a strike follows the turn, not a random number | attack choice by area, audit 53 (F2.21) | F2.21: same score, side of the turn wins |
| XB46 | SAME | A hidden animal fades slowly | F2.20 camouflage backlog:7815 | - |
| XB47 | SAME | A large animal turns slowly, also under a rider | `setYRot` easing Dinosaur.java:2659, `TurnEasing.java:21` | R05 uses it |
| XB48 | SAME | A big turn from a stand plays steps, no sliding feet | `updateTurnIntent` Dinosaur.java; D346 | - |
| XB49 | SAME | The turn clip starts above a rate, so it does not flicker | 1.5° per tick, BD-35 backlog:6006 | - |
| XB50 | SAME | The attacker tracks you, then locks its turn before the hit, so you can step aside | audit 199 backlog:5508 (last 2 or 6 ticks) | - |
| XB51 | SAME | One turning routine for all species | `TurnEasing.java:21`, `TurnCircle.java:56` | - |
| XB52 | IMPROVE | Ridden speed by ground: slower in water, little grip on ice | own speeds per species; ice has no rule for a ride | R05: vanilla block friction |
| XB53 | POOR FIT | A side-step stance for a ridden T. rex. No clip, and the T. rex is not ridden | R05 rides Triceratops, Gallimimus, Brachiosaurus | - |
| XB54 | SAME | One "may move" test per species | `Dinosaur.isImmobile` :2315, `HerdNeeds.mayLeaveFor` | - |
| XB55 | SAME | Steps of a giant are heard and felt within 32 blocks | F2.14 shake D324, F2.15 step sounds D993 | - |
| XB56 | SAME | As XB55 for a second species | as XB55 | - |
| XB57 | SAME | As XB55 for a third species | as XB55 | - |
| XB58 | NUBLAR BETTER | Large animals break leaves and logs in their way. Nublar does it by touch, with a limit per tick and the game rule | `BodyBreaks.java:85-95` | - |
| XB59 | FAULT | A second tree breaker that nothing calls. Nublar has one | `BodyBreaks.java` | - |
| XB60 | NUBLAR BETTER | A stuck animal gets a push. Nublar has a ladder of steps and tests the new place | `StuckLadder.java:58`, `SnapRung.java:39` | - |
| XB61 | SAME | A large body pushes small ones aside | `BodyPush` (F2.8) | - |
| XB62 | SAME | A swimmer floats at its water line and climbs out at a bank | `WaterMotion.floatTarget` :221, `SeekBank.java:44`, `ClimbOutOfWater.java:28` | - |
| XB63 | SAME | Wade, float and swim are states | `WaterMotion.nextMode` :187 | - |
| XB64 | IMPROVE | A big body that falls into water makes a splash that grows with its speed | F2.14 splashes; no speed factor named | F2.14: particles = 8 × blocks per tick × width, at most 40 |
| XB65 | POOR FIT | A charged leap out of the water under a rider; needs a swimmer with a leap clip | R07 D532; no Mosasaurus clip in the 26.2 folder | R07 |
| XB66 | SAME | The swim clip runs faster at speed | `MovementGait` cycle rate; D1072 | - |
| XB67 | SAME | An animal that swims too long looks for the shore | `SeekBank.java:44` | - |
| XB68 | FAULT | A swim wander that runs a bad command each tick. Nublar runs no commands from an animal | no command dispatch outside gametests | - |
| XB69 | SAME | A stance ends when the animal leaves the ground | state priority in `DinoAnimator.java:410` | - |
| XB70 | SAME | A strike has a wind-up, a hit moment and a recovery | F2.5 hit markers backlog:5291; recovery audit 360 backlog:5511 | - |
| XB71 | SAME | The bite hits at the jaws, not in front of the whole body | D335, D991 backlog:5497 | - |
| XB72 | SAME | One swing hurts each target once | F2.7 backlog:5477 | - |
| XB73 | IMPROVE | A wild animal hurts only its target. Nublar spares only its own group | audit 198 backlog:5507 | F2.7: a bite takes one target, a sweep all in its area (as planned) |
| XB74 | TAKE | The strike turns a little to where the target goes | the turn stops at the lock, no lead angle | CO4 |
| XB75 | SAME | A long animal can be hit along its whole body | F2.6 section parts backlog:5341 | - |
| XB76 | IMPROVE | A quick weak bite and a slow strong one. `attack1` is 1 s and `attack2` 2.9 s on the T. rex, but both hurt the same today | `Dinosaur.java:3065` one delay for both; F2.7 areas | F2.7: damage factor per clip (start 0.8 and 1.3) |
| XB77 | POOR FIT | A leap bite of a T. rex; no such clip. The Velociraptor has `pounce` and the plan uses it | D53 backlog:5769 | - |
| XB78 | SAME | A leap is one push, then a run | D53 pounce (F2.19) | - |
| XB79 | POOR FIT | A head swipe that blocks a blow; no parry clip exists | no parry or block clip | - |
| XB80 | IMPROVE | A roar in four growing pulses of sound, shake and dust. Damage by a roar is not wanted | roar rings D399, D502, shake D324 | F2.14: shake follows the mouth, 3 pulses in the 12 s roar |
| XB81 | POOR FIT | A roar that takes health; a player far away dies from a sound. The plan scares and slows instead | roar fear audit 115, slow D499 | - |
| XB82 | SAME | A roar that is stopped makes no more shake | F2.5 events come from the synced pose | - |
| XB83 | IMPROVE | Roars and calls never come at equal times | call jitter ±50 % (F2.18); strikes have no jitter | CO3 |
| XB84 | SAME | A roar shows a wave | D399 roar rings | - |
| XB85 | POOR FIT | A roar in the block stance; no stance clip | no crouch clip | - |
| XB86 | POOR FIT | A block stance for a duel; no clip. The Triceratops with lowered head (`ramwindup`) is the bounded form | F2.21 cornered and ram rules | - |
| XB87 | IMPROVE | A blow on the front of a Triceratops does less: the frill takes it | F2.6 has a head part ×1.5 and says "no frill part" (backlog:5363). Merit good, plan says no | - |
| XB88 | IMPROVE | An arrow at the frill does less | as XB87 | - |
| XB89 | POOR FIT | A guard meter that breaks; there is no guard | no guard clip | - |
| XB90 | SAME | One move at a time, with an early moment to stop it | recovery tick audit 360; stop by a heavy blow audit 100 | - |
| XB91 | POOR FIT | A timed counter of the rider; no counter clip | R05 has no such clip | - |
| XB92 | POOR FIT | No damage in the first ticks of a counter; players would see hits that do nothing | - | - |
| XB93 | IMPROVE | A strong blow stops a roar | a blow of 5 % stops a strike, audit 100; a roar is not named | F2.21: same rule for a warning roar |
| XB94 | TAKE | An animal whose bite you stopped waits longer before the next one | audit 100 stops the strike; no effect on the next | CO3 |
| XB95 | IMPROVE | The enemy learns your habit. A block needs a clip; learning the side of your dodge does not | none ("dodge" has no learning rule in F2.7 or F2.21) | CO4 |
| XB96 | IMPROVE | It gets more sure with each right guess | as XB95 | CO4 (lean 0 to 1) |
| XB97 | POOR FIT | Guess of the hit moment for a counter; no counter clip | as XB91 | CO4 uses the side only |
| XB98 | IMPROVE | The guess counts only if you are where it expects you | as XB95 | CO4: at most half of the bite's half-width |
| XB99 | TAKE | A long stare with no hit makes the animal bolder; no endless stand-off | circling 20-60 ticks D529; break-off D769; no growing step | CO3 |
| XB100 | TAKE | It forgets your habit after the fight | as XB95 | CO4 (1,200 ticks) |
| XB101 | POOR FIT | A special counter against horned animals; no clip | - | - |
| XB102 | SAME | A slow heavy bite with a long recovery | `attack2` 2.89 s and audit 360 | - |
| XB103 | SAME | A stomp answers an enemy at the side or below | Brachiosaurus `Stomp`, audit 205 ring, audit 53 choice | - |
| XB104 | SAME | A stomp throws up dust of the ground | F2.14 dust | - |
| XB105 | FAULT | A fake hit to move a player. Nublar uses vanilla knockback | knockback numbers audit 55 | - |
| XB106 | SAME | It stomps what stands close and off its line | audit 53 (F2.21) | - |
| XB107 | IMPROVE | A rider can stop the roar with the same key | R05 has no rule | CO7 (second tap ends the call) |
| XB108 | SAME | A bored animal calls by itself | F2.18 ambient calls ±50 % | - |
| XB109 | POOR FIT | Hold to charge a grab; no grab clip. Waits for the artist | D532 backlog:12837 | CO7 keeps the hold idea for the ram |
| XB110 | SAME | One number drives the wind-up you see | `ramwindup` clip by time | - |
| XB111 | POOR FIT | Small prey is carried, large prey is held. No carry or hang clip; the rule by mass is planned for later | Unassigned backlog:11754 (body mass limit) | Unassigned list |
| XB112 | POOR FIT | The mouth catches prey | as XB111 | Unassigned list |
| XB113 | POOR FIT | Held prey is moved to the mouth every tick; a passenger seat is steadier | as XB111 | Unassigned list: use a passenger |
| XB114 | POOR FIT | A held player shakes the mouse to get free. Good rule, no grab to escape from | as XB111 | Unassigned list: total turn of 3,000 to 7,000° as start value |
| XB115 | POOR FIT | Held prey thrashes | as XB111 | Unassigned list |
| XB116 | POOR FIT | The grip fits the prey's shape | as XB111 | Unassigned list |
| XB117 | POOR FIT | Prey in a boat is dragged | as XB111 | Unassigned list |
| XB118 | POOR FIT | Held prey does not choke in walls | as XB111 | Unassigned list |
| XB119 | POOR FIT | Held prey gets free when the holder is gone. A passenger does this by itself in vanilla | as XB111 | Unassigned list |
| XB120 | POOR FIT | Dropped prey never ends in a wall | as XB111; vanilla dismount finds a place | Unassigned list |
| XB121 | POOR FIT | A killing bite of five times the damage on held prey | as XB111 | Unassigned list |
| XB122 | POOR FIT | Two giants hold and drag each other. The best idea of the mod, and it needs a pair of clips | as XB111 | Unassigned list, first for the artist |
| XB123 | IMPROVE | A deep bite goes on hurting; it does not need the hold | no bleeding in plan or code | CO1 |
| XB124 | POOR FIT | The mouth stays on the wound while both move | as XB111 | Unassigned list |
| XB125 | POOR FIT | A hold breaks when the bodies drift apart | as XB111 | Unassigned list |
| XB126 | POOR FIT | Held prey is slow | as XB111 | Unassigned list |
| XB127 | POOR FIT | The rider circles held prey | as XB111 | Unassigned list |
| XB128 | POOR FIT | Step clips for a hold | as XB111 | Unassigned list |
| XB129 | IMPROVE | The last bite leaves a lasting wound | leg wound D707 (2,400 ticks, ×0.7 speed) | CO1 (a new D707 wound opens a bleed) |
| XB130 | IMPROVE | It lets go when another enemy matters more | F2.21 has no rule for more than one attacker | CO5 |
| XB131 | FAULT | A cooldown that counts from below zero upwards; hard to read. Nublar uses the end time of a memory | `ATTACK_COOLING_DOWN` of SmartBrainLib | - |
| XB132 | SAME | The attack fits the angle and the distance | audit 53 (F2.21) | - |
| XB133 | IMPROVE | The gap between two bites is never the same | every 40 ticks today, Dinosaur.java:3065 | CO3 |
| XB134 | SAME | A bent neck reaches less far | reach from the jaw at the hit tick, D335 backlog:5497 | - |
| XB135 | IMPROVE | A ridden animal bites at once on the key | R05 none | CO7 |
| XB136 | TAKE | A press that comes a moment too early still counts | R05 none | CO7 (10 ticks) |
| XB137 | IMPROVE | A run makes the claw hit harder. For the Triceratops ram it is the run-up | ram D992, fixed damage | CO6 |
| XB138 | TAKE | Running loads the next strike | ram D992 has a least way of 6 blocks, no more | CO6 |
| XB139 | IMPROVE | The length of a dash varies | ram ends at most 10 blocks past (audit 234) | F2.21: 8 to 10 blocks |
| XB140 | SAME | A charge keeps its line | ram lane D992 | CO6 |
| XB141 | POOR FIT | A leap from the water at prey on the shore; no swimmer and no clip | R07 | R07 |
| XB142 | IMPROVE | The leap hurts more after a long charge | as XB138 | CO6 |
| XB143 | IMPROVE | It strikes also when you slip past | the strike goes on at the lock | CO4 |
| XB144 | TAKE | A hunter sees that it would lose, by who falls first | score `attack*2 + armour*1.7 + health*1.4 + speed*0.3`, `DinoNeedsUtils.getThreatScore` | CO2 |
| XB145 | SAME | It roars before it fights | F2.21 warnings backlog:7923 | - |
| XB146 | TAKE | It sometimes lets a chance go by, so you cannot read it | no random step | CO3 |
| XB147 | SAME | A bite only in reach and height | `isWithinBiteReach` Dinosaur.java:2851; F2.7 | - |
| XB148 | POOR FIT | Rules for the leap from the water | as XB141 | R07 |
| XB149 | POOR FIT | It dives out of sight and comes up under you. No diving in Beta | F2.25 backlog:8750 | R07 (dive 80 to 200 ticks as start value) |
| XB150 | NUBLAR BETTER | A fixed list of water prey. Nublar has prey lists per clade and tag | `PreyRules`; clade tags backlog:4284 | - |
| XB151 | POOR FIT | A hit makes a diver come up | as XB149 | R07 |
| XB152 | IMPROVE | A roar can be stopped only in part of the clip | as XB93 | F2.21 with XB93 |
| XB153 | SAME | A short and a long roar | T. rex `roar` 12 s and `roar_2` 3.9 s, audit 882 | - |
| XB154 | IMPROVE | The rider's roar answers the key at once | R05 none | CO7 |
| XB155 | FAULT | Moves sent as text commands. Nublar calls methods | no command dispatch outside gametests | - |
| XB156 | SAME | Rare deep sounds of a calm giant | F2.15, F2.18 | - |
| XB157 | SAME | Two fighters circle, close in and step back | circling D529 (F2.21) | CO3 sets the pause |
| XB158 | SAME | It guards against a strong enemy | F2.21 stand, D528 bluff | CO2 gives the measure |
| XB159 | SAME | A weak one runs from a strong one | retreat below 30 % HP (F2.21), D722 | - |
| XB160 | SAME | Rest between two turns on the spot | BD-35 backlog:6006; `TurnGate` | CO8 uses rests of 200 to 500 ticks |
| XB161 | SAME | The first sight of you gives a warning roar | F2.21 "Warning first" backlog:7923 | - |
| XB162 | TAKE | The gap before a big attack changes with the mood | none | CO3 |
| XB163 | TAKE | Strike by distance, and a gap that varies by 30 % | audit 53 for the choice, none for the gap | CO3 |
| XB164 | IMPROVE | You see that a wild animal is weak enough to catch | no health link in F4.5 (points by mass, backlog:10669); hurt stance F2.10 | F4.5: fewer dart points below 30 % HP (lead decision) |
| XB165 | SAME | A hurt hunter leaves large prey alone | the score counts the health of now, `DinoNeedsUtils.getThreatScore` | CO2 |
| XB166 | TAKE | It turns on the one who hurts it most | no rule for several attackers in F2.21 | CO5 |
| XB167 | SAME | Two large hunters are rivals | F2.18 rivals; prey lists | - |
| XB168 | POOR FIT | It hunts only what an item has marked; hunger is Nublar's reason | `SetHunting`, F2.13 | - |
| XB169 | SAME | A calm animal lies down after a while | `Rest`, F2.12 | - |
| XB170 | SAME | Lying down and getting up take time | `GettingUpFromRestBehaviour` Dinosaur.java:3018 | - |
| XB171 | POOR FIT | It digs itself into sand and makes a mound of real blocks; no clip, and it changes the world | no such clip | - |
| XB172 | POOR FIT | It comes out in a wave that destroys sand | as XB171 | - |
| XB173 | SAME | No rest in water | `HerdNeeds.mayRest`; F2.25 | - |
| XB174 | NUBLAR BETTER | Their hunters have no hunger, thirst or carcass. Nublar has all three | `NeedState`, `EatCarcass`, `CarcassEntity` | - |
| XB175 | SAME | Food heals a tame animal | D775 backlog:11283 | - |
| XB176 | IMPROVE | You can tame it only when it is badly hurt. Taming is in Release 1 and has its own way | D804 backlog:13067 | R04, as XB164 |
| XB177 | SAME | A click of the owner mounts | R05 | - |
| XB178 | FAULT | An invisible animal carries the shake. Nublar shakes from the footstep on the client | F2.14 backlog:6886 | - |
| XB179 | SAME | The shake gets weak with distance | D395 (1 − d ÷ range)²; switch D396 | - |
| XB180 | SAME | The view swings softly to random points | F2.14; the aim never moves D995 | - |
| XB181 | TAKE | A rider does not feel the steps of his own animal, so a long ride is no strain | D489 says the reverse: a step shakes a rider whose mount stands on the ground | R05: own mount's step shake ×0.25 (lead decision) |
| XB182 | FAULT | Three copies of a sound to make it loud. Nublar has range per event | F2.15 ranges 96/64/48/20 | - |
| XB183 | SAME | Giants are heard from far | F2.15 ranges | - |
| XB184 | SAME | The pitch of each sound varies a little | D351; `soundJitter` Dinosaur.java:3652 | - |
| XB185 | IMPROVE | Bite, weak bite, threat and block have own sounds. In Nublar every bite is silent | `getAttackSound` Dinosaur.java:3919 has no caller | fault N1; F2.15 event list |
| XB186 | IMPROVE | A wound slows you, more with each one | leg wound D707 ×0.7 | CO1 |
| XB187 | FAULT | A slowness effect each tick to hold an animal. Nublar stops the way | `isImmobile` Dinosaur.java:2315 | - |
| XB188 | FAULT | One world-wide queue of late tasks. Nublar uses the timer of the behaviour | `BiteAttack.java:13` on SmartBrainLib | - |
| XB189 | FAULT | Fight state in save data and synced data. Nublar keeps it in fields | `NeedState`; F2.5 pose | CO3, CO4, CO5 are not saved |
| XB190 | FAULT | One tick method of 600 lines per species. `Dinosaur.java` is one class of 4,057 lines, but its parts are classes of their own | `Dinosaur.tick` :3082 | - |
| XB191 | SAME | Switches for block damage and turning | `BodyBreaks.java:85-95` game rule; config | - |
| XB192 | SAME | Ridden animals share their code | R05 plans one ride rule | - |
| XB193 | FAULT | A test for "not a number" that is never true. Nublar has none | searched `== Double.NaN` and `Float.NaN`: none | - |
| XB194 | FAULT | The list of hit targets goes to disk. Nublar keeps none in the save | F2.7 holds it in the attack | - |
| XB195 | FAULT | A strike searches 45 blocks. Nublar tests the target alone; F2.7 searches the attack area | `BiteAttack.java:29` | - |
| XB196 | FAULT | A stopped bite still hurts. In Nublar the hit is made only while the behaviour runs | `BiteAttack.doDelayedAction` :29 | - |
| XB197 | FAULT | One bite plays its sound several times. Nublar plays none at all | fault N1 | fault N1 |
| XB198 | FAULT | Steps by a counter drift from the feet. Nublar today plays vanilla steps by way walked; the plan uses clip keys | `playStepSound` Dinosaur.java:3641; D993 | F2.15 |
| XB199 | FAULT | One step sound for two feet. Same class today, as vanilla steps do not know the feet | as XB198 | F2.15 |
| XB200 | FAULT | One entity per step for the shake | F2.14 has none | - |
| XB201 | FAULT | A search of 100 blocks per frame for the shake. Nublar makes no search in a frame | F2.14 events | - |
| XB202 | FAULT | The shake is faster at a high frame rate | F2.14: use the time, not the frame | - |
| XB203 | FAULT | The shake doubles at 5 blocks | D395 is one smooth curve | - |
| XB204 | FAULT | Timers sent every tick. Nublar syncs changes only | synced list Dinosaur.java:271-406 | - |
| XB205 | FAULT | Real blocks put on the ground with no game rule. Nublar asks the rule first | `BodyBreaks.java:85-95` | - |
| XB206 | FAULT | Random numbers with the limits in the wrong order never vary. Checked: Nublar has none | searched `Mth.nextInt` and `nextInt(` with two limits | - |
| XB207 | FAULT | 600 packets for one stomp | F2.14: particles start on the client | - |
| XB208 | FAULT | It grabs the farthest prey, not the nearest. Nublar has no grab | - | - |
| XB209 | FAULT | Code of another species left in a copy. Same class in Nublar: the T. rex roar plays for all | `ThreatDisplay.java:43`; planned F2.15 | F2.15 |
| XB210 | FAULT | A loop over 100 slots that does nothing | none found | - |
| XB211 | FAULT | A test on every living thing in the world each tick. Nublar has none | Nublar's hooks are on the dinosaur | - |
| XB212 | FAULT | A command with no meaning is run | no command dispatch | - |
| XB213 | FAULT | A bad command fills the log each tick | no command dispatch | - |
| XB214 | FAULT | Sounds by command text | `playSound` calls | - |
| XB215 | FAULT | The charge is lost after the first of several hits | CO6 takes the factor once per ram | CO6 |
| XB216 | FAULT | Two sets of odds for one skin | one genome | - |
| XB217 | FAULT | One counter for all players | no natural spawn, backlog:59 | - |
| XB218 | FAULT | A month that does not exist | no date rule | - |
| XB219 | FAULT | It gets more careful for ever and stops fighting. CO3 has a limit of 100 ticks | no such rule today | CO3 |
| XB220 | FAULT | A wrong limit holds the neck to one side | F2.11 tests its limits | - |
| XB221 | FAULT | A limit on one side only | as XB220 | - |
| XB222 | FAULT | A roar pushes you askew | knockback audit 55 along the line | - |
| XB223 | FAULT | Left and right together give a random way | vanilla `Input` cancels them | R05 |
| XB224 | FAULT | A target is cleared for the wrong species | one class for all, `Dinosaur.java` | - |
| XB225 | FAULT | Methods of 600 lines | see XB190 | - |
| XB226 | FAULT | All clip tests for all animals each tick | one state, `DinoAnimator.java:410` | - |
| SM1 | POOR FIT | You eat an item and become a dinosaur. Nublar is about keeping dinosaurs, not being one | not planned | - |
| SM2 | IMPROVE | A new player finds the first recipe in his recipe book | F1.12 recipes and advancements backlog:3665 | F1.12: vanilla recipe advancements |
| SM3 | SAME | A warning before an action takes something from you | machine messages (F1.4c) | - |
| SM4 | NUBLAR BETTER | A loop of hunger, thirst, wounds and rest. Nublar has it for the animals, with herds and pens | `NeedState`; F2.12, F2.13, F2.16 | - |
| SM5 | SAME | Each species is one block of numbers | `api/dinosaur/SpeciesData.java`, `data/projectnublar/species` | - |
| SM6 | SAME | Step height, fall height and push resistance make a body heavy | `DinoNeedsUtils.java:377` safe fall; `SpeciesValidation.java:736` step height | - |
| SM7 | POOR FIT | The player's body and hearts are hidden | no change of form | - |
| SM8 | SAME | Values come back when a state ends; modifiers are safer than new base values | gene modifiers, `GenomeEffects` | - |
| SM9 | POOR FIT | Commands to heal and move the player's animal; vanilla `/tp` moves a dinosaur in one piece | one entity per dinosaur | - |
| SM10 | FAULT | Admin rules with no default, so a new world does not save. Nublar's config always has defaults | `config/SpeciesCoreConfig.java` | - |
| SM11 | POOR FIT | The F key as an extra key of a data pack; a mod registers its own key | vehicle keys, `client/vehicle/KeyList.java` | - |
| SM12 | POOR FIT | Calls and rest as items in the hotbar; keys do it better | as SM11 | CO7 |
| SM13 | POOR FIT | An item that is used without end, to find a held right click | a mod reads the key; aim of the dart gun is F4.7 | - |
| SM14 | POOR FIT | Invisible boxes that catch clicks | a mod has the event | - |
| SM15 | POOR FIT | Movement keys read by data tests | vanilla `Input` on the server | R05 |
| SM16 | IMPROVE | A low, slow walk to stalk. No crouch clip; the raptor and T. rex have `stalk` | D709 stalk (F2.19); `stalk` clip exists for both | F2.19 (planned) |
| SM17 | SAME | Slow walk and run of a giant | species speeds, T. rex run 6.5, Triceratops 4.0 blocks/s | - |
| SM18 | POOR FIT | A way round vanilla's sprint limit for the player's body | dinosaurs have their own stamina, `NeedState` | - |
| SM19 | SAME | Wade, float and swim | `WaterMotion.nextMode` :187 | - |
| SM20 | SAME | No sinking at the water line | `WaterMotion.floatTarget` :221 | - |
| SM21 | SAME | Sit down and get up lock the way for the clip's time | `GettingUpFromRestBehaviour` Dinosaur.java:3018 | - |
| SM22 | IMPROVE | A fall from 2.7 blocks breaks the leg of a giant. For a park this would kill animals at each slope | `SAFE_FALL_DISTANCE` DinoNeedsUtils.java:377; leg wound D707 | F2.16: a fall that takes 25 % HP opens a leg wound (as D707) |
| SM23 | SAME | A hurt leg takes the run away and shows a limp | D707, limp F2.10 backlog:5829 | - |
| SM24 | SAME | The body comes round slowly behind the wanted way | `TurnEasing.java:21` | - |
| SM25 | SAME | A sharp turn stops the animal and it steps round | `TurnCircle.effort` :66, `updateTurnIntent` | - |
| SM26 | SAME | A runner turns wide, a walker tight | `TurnCircle.java:56` | - |
| SM27 | SAME | The side of the turn clip comes from the turn | `TurnIntent` | - |
| SM28 | SAME | The head turns first, with its own delay | F2.11 head look | - |
| SM29 | SAME | The head does not look round while it eats | F2.11 strike and mouth claims | - |
| SM30 | SAME | A lying animal looks round, a sleeper does not | `NewcomerLook.mayLook` :161 | - |
| SM31 | IMPROVE | A tail blow goes to the side that the head aims at. The Brachiosaurus has one `tailwhip` | audit 53 choice by area; one clip | F2.7: the bake's area has both sides |
| SM32 | NUBLAR BETTER | Stamina is the player's food bar; Nublar has a stamina bar per animal | `NeedState` | - |
| SM33 | SAME | Stamina comes back after a pause, faster at rest | regen pause 40 ticks, F2.12 backlog:6160 | - |
| SM34 | IMPROVE | A heavy blow costs stamina, so a tail whip is not free | stamina falls with movement only, Dinosaur.java:2874; F2.7 names no cost | F2.7: 3 % for a bite, 8 % for a heavy strike; no strike below 10 % |
| SM35 | SAME | Water runs out faster than food | F2.12 rates per species | - |
| SM36 | SAME | Hunger and thirst hurt after a time at zero | 1 per 80 and 1 per 40 ticks, F2.12 | - |
| SM37 | POOR FIT | Standing in water fills the thirst; the animals drink with a clip | `Drink`; D384 backlog:4220 | - |
| SM38 | NUBLAR BETTER | Healing costs food. The lead ruled that it costs none | D771 backlog:6277 | - |
| SM39 | IMPROVE | No healing while hungry or while a wound is open | D771 has the hunger part | CO1 has the wound part |
| SM40 | TAKE | A bite bleeds; to run costs blood, to lie down closes the wound | no "bleed" in plan, specs or code | CO1 |
| SM41 | FAULT | Loss of blood kills by an explosion. CO1 kills by its own quiet way | `dieOfNeed` DinoNeedsUtils.java | CO1 |
| SM42 | IMPROVE | After the wound closes, the health comes back | D771 regen; `tickRegen` GenomeEffects.java:437 | CO1 |
| SM43 | TAKE | Drops of blood show you and a hunter the way of hurt prey | D174 drips only while eating; D712 lost prey goes to the last place seen | CO1 |
| SM44 | SAME | Heavy blows add up until a leg breaks | D707: 25 % strain gives a leg wound backlog:7182 | - |
| SM45 | IMPROVE | A heavy hit gives "Shock". For the player a short slowness is enough | slow D499 for the roar; knockback audit 55 | F2.7: no new effect |
| SM46 | POOR FIT | A command that heals all; vanilla `/effect` does it | - | - |
| SM47 | SAME | The bite hurts in its window, not at the click | F2.5 hit marker backlog:5291 | - |
| SM48 | IMPROVE | A light and a heavy strike with two gaps | one delay and one gap for all, Dinosaur.java:3065 | as XB76 |
| SM49 | IMPROVE | A heavy blow has its own loud sound and dust, only when it lands | art list "Bite hit", placeholder; F2.15 event list has none | fault N1; F2.15 |
| SM50 | SAME | A standing animal does not turn in its swing | audit 199 backlog:5508 | - |
| SM51 | SAME | A stunned animal does nothing | wall stun after a ram, audit 767 | - |
| SM52 | SAME | The hit is where the jaw, claw or tail is | D335, D991 backlog:5497 | - |
| SM53 | SAME | A volume and a tip together | D991 path of the bone | - |
| SM54 | SAME | One hit per target and swing | F2.7 | - |
| SM55 | SAME | A large model has large hit boxes | F2.6 section parts | - |
| SM56 | IMPROVE | Two hunters that bite at the same moment both hurt you | pack bites 20 ticks apart, audit 870 | F2.19 (planned way is better: you see each bite) |
| SM57 | SAME | A swing does not hit item frames and drops | only living targets, `BiteAttack.java:29`; F2.7 | - |
| SM58 | FAULT | A sight test in steps that nothing calls. Nublar uses vanilla's sight test | `BrainUtil.canSee` in `BiteAttack.java:31` | - |
| SM59 | TAKE | The rider's key says Eat, Drink or Hunt by what lies at the mouth | R05 has no such key | CO7 |
| SM60 | SAME | Small prey goes into the mouth and down | D535 swallow whole with the eat clip (F2.13); carry waits for clips D532 | - |
| SM61 | SAME | If the prey is gone, the meal ends | `EatCarcass`, `Eat` test the food | - |
| SM62 | POOR FIT | Live prey is held and chewed; no hold clip | D532; carcass meals are F2.13 | Unassigned list |
| SM63 | SAME | A step ends the meal | behaviours stop on a new goal | - |
| SM64 | SAME | Prey by lists of small and large kinds | `PreyRules`; clade tags backlog:4284 | - |
| SM65 | IMPROVE | Water counts at the moment of the gulp, with splashes | `Drink<>(100)` counts at the end, Dinosaur.java:2994 | F2.13: marker in `drink`, as F2.5 markers |
| SM66 | SAME | No meal in a fight | the fight activity runs alone, Dinosaur.java:3059 | - |
| SM67 | SAME | Four calls with four meanings | F2.18 calls and alarms | - |
| SM68 | IMPROVE | A walker calls with its head only | head overlay D341 over the walk (F2.11) | F2.11 (planned) |
| SM69 | SAME | The call comes from the head and is heard far | head-anchored calls audit 137, ranges F2.15 | - |
| SM70 | SAME | A stunned or eating animal does not call | F2.18 rules by state | - |
| SM71 | NUBLAR BETTER | Head, body and tail are separate rigs of up to 48 entities. One GeckoLib model does it | one entity per dinosaur | - |
| SM72 | POOR FIT | One script file per frame | GeckoLib clips | - |
| SM73 | SAME | Two clips mix for a set time | `DinoAnimator.java:104-125` 5, 2 and 7 ticks | - |
| SM74 | IMPROVE | A turn clip starts a little later in the clip when the body already turns | turn steps start from the gait clock | F2.10: no change needed, the phase follows the turn |
| SM75 | SAME | Head and tail stay in step with the legs | one clip for the whole body; one phase backlog:5823 | - |
| SM76 | SAME | A walk does not cut a strike off | flinch, roar, attack, then movement: `DinoAnimator.java:410` | - |
| SM77 | SAME | A runner bites with the head only | shared bones at `RUN_ATTACK_TRANSITION_TICKS` DinoAnimator.java:125; D341 | - |
| SM78 | SAME | Footsteps by clip, ground and water | D409, D993, F2.14 | - |
| SM79 | IMPROVE | A bite with the head in water splashes | splash rules F2.14 name feet and drinking | F2.14: one test at the hit tick |
| SM80 | IMPROVE | A small hit moves only the head; the legs go on | full-body flinch on every damage, Dinosaur.java:4053; audit 100 | F2.7, F2.11: flinch as a head overlay |
| SM81 | POOR FIT | A mark on rigs of an old version | no rigs in the world | - |
| SM82 | SAME | One colour input tints the whole model | `SkinProfile` tints | - |
| SM83 | SAME | Smooth way between two ticks | vanilla interpolation | - |
| SM84 | POOR FIT | A status line made of font pictures | Nublar has screens and panels (F1.10) | - |
| SM85 | POOR FIT | A replaced core shader for the status line; the lead wants none | standing rule | - |
| SM86 | POOR FIT | Invisible letters as spaces; vanilla has a space font | - | - |
| SM87 | IMPROVE | A need icon empties and its frame turns red | F2.24 and tablet show bars | tablet need row: red frame below 25 % |
| SM88 | IMPROVE | Leaf for a plant eater, meat for a hunter | diet in `data/projectnublar/diet` | tablet need row: icon by diet |
| SM89 | TAKE | A bleed sign shows only while the animal bleeds | no bleeding | CO1 (one line on the tablet) |
| SM90 | SAME | A health bar in ten steps is enough | status panel (F1.10) | - |
| SM91 | SAME | A bar shows how long a job takes | machine progress bars (F1.4c) | - |
| SM92 | POOR FIT | All vanilla screen art is replaced | standing rule: art follows each machine | - |
| SM93 | POOR FIT | Effects get dinosaur names, so "Wither" is "Shock"; it changes them for all players | own damage types, `data/projectnublar/damage_type` | - |
| SM94 | SAME | Sounds named by species and action | `sounds.json` `entity.<species>.<action>` | - |
| SM95 | NUBLAR BETTER | A chat line asks you to switch a setting off. Nublar follows the setting | boost view by "FOV Effects" backlog:10429 | - |
| SM96 | IMPROVE | Blood in four stages on the coat | decals D485 and D794 (F2.16) | F2.16 (planned) |
| SM97 | POOR FIT | A number ties all parts of a player's animal together | one entity with a UUID | - |
| SM98 | POOR FIT | You sit down and sleep to save; for a player who is a dinosaur | - | - |
| SM99 | POOR FIT | Your body stays in the world when you leave | animals always stay in the world | - |
| SM100 | POOR FIT | The body goes after a time | as SM99 | - |
| SM101 | POOR FIT | Harm done to the body comes to you later | as SM99 | - |
| SM102 | POOR FIT | If the body dies, you die | as SM99 | - |
| SM103 | SAME | The state comes back from the save | `saveContainer` Dinosaur.java:1051 | - |
| SM104 | POOR FIT | Boxes that follow by copied positions | F2.6 parts move with the body | - |
| SM105 | POOR FIT | State in scoreboards | fields and `NublarSaveContainer` | - |
| SM106 | FAULT | The pack changes world rules for all. Nublar changes none | searched for a set of a game rule in main code: none | - |
| SM107 | NUBLAR BETTER | 44 to 48 entities for one dinosaur; Nublar has one plus parts | F2.6 parts | - |
| SM108 | NUBLAR BETTER | 44 MB of frame files; Nublar's whole jar is to stay under 10 MB (the build allows 14.0 and 14.6 MB today) | GeckoLib clips | - |
| SM109 | FAULT | Hit points move every tick, also with no attack. Nublar plans them at the hit tick only | F2.5 and F2.7 bake | - |
| SM110 | SAME | Nothing starts again that already runs | `DinoAnimator.java:370` | - |
| SM111 | POOR FIT | One pack for many game versions; Nublar has one version | 26.2 only | - |
| SM112 | SAME | Clip files and game rules are apart; markers join them | D335 markers | - |
| SM113 | POOR FIT | Empty hooks of a generator | - | - |
| SM114 | NUBLAR BETTER | No goals for the player. Nublar plans them for the lab and each species | F1.12, D493 backlog:3683 | - |
| SM115 | NUBLAR BETTER | No animal AI, growth, genes or breeding | all in Nublar | - |

## Tally

| Verdict | XB | SM | All |
|---|---|---|---|
| TAKE | 17 | 4 | 21 |
| IMPROVE | 35 | 19 | 54 |
| SAME | 68 | 49 | 117 |
| NUBLAR BETTER | 9 | 9 | 18 |
| POOR FIT | 46 | 29 | 75 |
| FAULT | 51 | 5 | 56 |
| Sum | 226 | 115 | 341 |

## Faults found in Nublar

Read in the code, not run in the game.

| # | Where | What the player sees | Fix |
|---|---|---|---|
| N1 | `entity/dinosaur/Dinosaur.java:3913-3921`, `entity/dinosaur/carnivore/TyrannosaurusRexEntity.java:193`, `:205`, `:207` | Every dinosaur bite is silent. The T. rex has three bite sounds and three snarls in the jar (`sounds.json:79-92`) and never plays them. Nothing calls `getAttackSound`, `getAttackGrowlSound` or `getRoarSound` | Override vanilla's `playAttackSound()` in `Dinosaur` with `this.makeSound(this.getAttackSound())`: `Mob.doHurtTarget` calls it after a hit that hurt. Play the growl at the start of the strike. The F2.15 event list has no attack event, so the plan needs a line too |
| N2 | `Dinosaur.java:4045-4058` (`this.getOwner().is(player)`) | `getOwner()` is null while the owner is offline. A melee hit then does nothing: vanilla logs the error and goes on. An arrow hits in the tick of the arrow, and there the same error stops the server (read in the 26.2 code, not tried). Taming does not work yet, so today only an owner set by a command or in the save data gets there. Audit 404 has it for R03, in Release 1 | Turn it round now: `this.isOwnedBy(player)`. One line |
| N3 | `Dinosaur.java:4053` | A dinosaur that burns or is poisoned flinches at each point of damage, and the flinch hides its attack clip, so a bite comes with no movement to see. Planned: audit 100 (F2.7) | Flinch only from 5 % of the health, with a gap of 100 ticks, as planned |
| N4 | `entity/dinosaur/ai/behavior/need/SoloHuntingBehaviour.java:130` is the only place that sets an attack target | You can hit any dinosaur, also a T. rex, and it does not fight back. Planned: F2.21 | F2.21, with CO5 for more than one attacker |
| N5 | `Dinosaur.java:3065` (`new BiteAttack(20)`) | Every species hurts you 20 ticks after its strike starts, whatever the clip shows, and strikes again every 40 ticks. Planned: F2.5 and F2.7 | The hit marker of the clip; CO3 for the pause |
| N6 | `entity/dinosaur/ai/behavior/action/ThreatDisplay.java:43`; `entity/dinosaur/ai/behavior/action/BreakFenceBehaviour.java`, `doDelayedAction`; `Dinosaur.java:2388` | Each species threatens with the T. rex roar. All players on the server read a chat line with the place of a broken fence. A hit on a body part would lose its attacker, but nothing calls it yet. All three are known: F2.15, the fence package (backlog:9107), F2.6 | As planned |

**Checked and clean** (mistakes of the two mods that Nublar does not make): tests for "not a number" that are never true, random limits in the wrong order, moves by command text, a search of all animals in each frame, changed world rules, 600 particle packets for one effect, a timer sent every tick, a stopped bite that still hurts, and a cooldown that is lost (`BiteAttack` gets it from SmartBrainLib when the strike ends).
