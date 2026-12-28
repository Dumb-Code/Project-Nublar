# Ledger: Alex's Caves Revitalized, creatures and AI (CA1 to CA410)

Source catalogue: `08_acr_creatures_ai.md`. Designs: `37_designs_creatures.md` (G1 to G8).

- `D/` = `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/`. `Dinosaur.java:n` is in that folder. `species/` = `common/src/main/resources/data/projectnublar/species/`.
- A package (F2.x, R0x), a D-number or an "audit n" is an entry of `docs/plan/engineering-backlog.md`. It means "planned", not "built", unless a code file stands beside it.
- "—" under "Nublar today" for a POOR FIT means that nothing of this kind exists and none is wanted.
- "other agent": turning feel, tail motion and bite timing are designed in another file.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
|---|---|---|---|---|
| CA1 | NUBLAR BETTER | A giant's stats as one vanilla speed attribute; Nublar states walk and run in blocks per second, so the numbers mean what you see | species/tyrannosaurus_rex.json:82-83 | — |
| CA2 | NUBLAR BETTER | Its .2382 attribute with a 1.98 multiplier hides the real speed. Its charge speed (10 b/s) is far above our Triceratops run of 4.0 | species/triceratops.json:82-83 | G1 uses our own speed |
| CA3 | POOR FIT | No flight before Pteranodon clips exist (D392). Keep 600 ticks of flight as a reference | R08, D392 | R08 note |
| CA4 | SAME | A light runner; the Gallimimus fills this place | species/gallimimus.json:84-85 | — |
| CA5 | SAME | A mid-size herbivore mount; the Gallimimus and Triceratops fill it in Release 1 | R05, D487 | — |
| CA6 | SAME | A slow heavy herbivore; the Triceratops and Brachiosaurus fill it | species/triceratops.json, brachiosaurus.json | — |
| CA7 | POOR FIT | A sail-backed candy-cave animal. Only its basking idea is worth taking (CA185) | No such species planned | — |
| CA8 | POOR FIT | A small schooling fish; Nublar has no small fish species in Beta | R06, R07 | — |
| CA9 | POOR FIT | A fantasy saw fish | R07 has the Mosasaurus only | — |
| CA10 | POOR FIT | A stinging insect; no insects planned | No plan entry found | — |
| CA11 | POOR FIT | A magnetic creeper; not a dinosaur | No plan entry found | — |
| CA12 | POOR FIT | A candy shark | No plan entry found | — |
| CA13 | POOR FIT | A deep-sea fish | No plan entry found | — |
| CA14 | POOR FIT | A deep-sea eel | No plan entry found | — |
| CA15 | POOR FIT | A plant mimic monster | No plan entry found | — |
| CA16 | POOR FIT | A flying serpent | No plan entry found | — |
| CA17 | POOR FIT | A boss's swarm insect | No boss planned | — |
| CA18 | POOR FIT | An acid ray you ride | No such liquid planned | — |
| CA19 | SAME | How far away you see each species. Nublar sets it per species in chunks and refuses a bad value | `tracking_range_chunks` in species JSON; F2.1 audit 535 | — |
| CA20 | NUBLAR BETTER | A chain breaks into pieces when a middle animal dies or unloads. Nublar's herd is one group object that keeps places for an hour | D/ai/behavior/social/DinoGroup.java, GroupManager.java | — |
| CA21 | NUBLAR BETTER | Theirs takes the first animal that fits. Nublar's leader is the strongest, can be challenged, and is replaced when it does not tick | D/ai/behavior/social/HerdLeading.java, ChallengeGroupLeader; F2.2 | — |
| CA22 | SAME | Slow natural healing. Nublar's comes from genes and needs | D/GenomeEffects.java `tickRegen`; D771 (F2.12) | — |
| CA23 | NUBLAR BETTER | Theirs only turns off teleports. Nublar's search knows body width, height and fences | D/ai/util/FenceAwareNavigation.java, FenceAwareNodeEvaluator.java | — |
| CA24 | SAME | An animal lays only when it is free to | F2.22 (laying rules), Dinosaur.java:3766 | — |
| CA25 | SAME | A short effect at laying | F2.22 audits 34 and 52 (sound, dig particles) | — |
| CA26 | SAME | A group fills up to its size limit | D/ai/behavior/social/JoinGroup; group_size in species JSON | — |
| CA27 | NUBLAR BETTER | Followers pick a random point near the leader. Nublar's wedge has a place for each animal | D/ai/behavior/social/FollowFormation, TravelFollow; F2.2 | — |
| CA28 | TAKE | Animals react to a jukebox. Nublar's stay deaf to music. No dance clip exists, so they look, come closer and answer with a call | No hit for jukebox or music in code or plan; F2.21 hearing (D713) is for danger noises | G8 |
| CA29 | IMPROVE | A good cheap search: it walks the block entities of the loaded chunks and reads no block. That suits feeders. For a jukebox none is needed: vanilla sends a game event every 20 ticks within 10 blocks | D/ai/NearestBlock.java:23; vanilla JukeboxSongPlayer:69 | G8; the feeder search until the list of F2.13 exists |
| CA30 | POOR FIT | A patch for another mod's animal | — | — |
| CA31 | SAME | Only the same species flocks | D/ai/behavior/social/JoinGroup | — |
| CA32 | IMPROVE | A roar scatters nearby animals. Planned (D/audit 115), but with a search every 5 ticks of the roar; one scan at the sound does the same | F2.21 roar fear 30 x 10 blocks, audit 115 | F2.21, design note after G8 |
| CA33 | POOR FIT | A pet's roar that gives a potion effect. Nublar's fear comes from behaviour, not from potion icons | F2.21 roar fear | — |
| CA34 | POOR FIT | Works by reading the call stack. Nublar can ask the rider or the herd directly | R05; F2.21 | — |
| CA35 | POOR FIT | A bellow that gives Weakness; same reason as CA33 | F2.18 calls | — |
| CA36 | POOR FIT | A war-cry buff for players; not a park animal's job | R04, R05 | — |
| CA37 | POOR FIT | Only needed for the potion effect above | — | — |
| CA38 | IMPROVE | Bits of the food that is really eaten fly from the mouth. Planned only as plant bits and blood drips; vanilla's item particle shows beef, wheat or an apple with no new art | F2.14 (plant bits), D339 mouth point | F2.14, design note after G8 |
| CA39 | NUBLAR BETTER | Clip time from one synced start tick. Nublar and GeckoLib keep one-shots in step and a late viewer gets the current state | Dinosaur.java:283 `ONE_SHOT`; F2.5 | — |
| CA40 | POOR FIT | Dinosaurs never spawn by nature in Nublar | Backlog line 59 (cloning is the only source) | — |
| CA41 | POOR FIT | Spawn rule; same reason | as CA40 | — |
| CA42 | POOR FIT | Frog spawns | — | — |
| CA43 | POOR FIT | Boss arena magma | No boss planned | — |
| CA44 | POOR FIT | A boss slam fix. Nublar's stomp does not cut terrain | F2.21 stomp ring (audit 205) | — |
| CA45 | POOR FIT | Boss terrain damage | — | — |
| CA46 | POOR FIT | Natural cliff nests; no wild animals | as CA40 | — |
| CA47 | POOR FIT | World generation of wild pterosaurs | as CA40 | — |
| CA48 | SAME | One action at a time drives the clip. Nublar has flags today and one action id in the plan | Dinosaur.java:283, 362-377; F2.5 | — |
| CA49 | SAME | Damage on the frame where the jaws close. Today a bite lands after 20 ticks for all species; planned from the clip | D/ai/behavior/action/BiteAttack; F2.5, D335 | other agent |
| CA50 | SAME | A second attack with its own hit tick | F2.7, D991 (each attack its own area) | other agent |
| CA51 | NUBLAR BETTER | Theirs adds widths. Nublar will measure from the striking bone | F2.7, D335 | other agent |
| CA52 | SAME | Damage by target kind and push | F2.7; damage in species JSON | — |
| CA53 | SAME | A roar now and then when nothing happens | F2.3 idle pool; F2.18 ambient calls | — |
| CA54 | IMPROVE | The scare works through the loud part of the clip. Same finding as CA32 | F2.21 audit 115; clip `roar` 12.06 s, `roar_2` 3.92 s | F2.21 note |
| CA55 | SAME | A short call | Dinosaur.java:366; F2.15 | — |
| CA56 | NUBLAR BETTER | Theirs shakes per distance walked, so a shake can miss the foot. Nublar's comes from the footfall | F2.14, D324, D489, D490 | — |
| CA57 | SAME | The roar shakes the camera while it is loud | F2.14, D324 | — |
| CA58 | SAME | A rider feels it as well | F2.14, D395; R05 | — |
| CA59 | SAME | Feet meet the ground | F2.9, D381, D956 | — |
| CA60 | SAME | Head look limits | F2.11 head look | — |
| CA61 | SAME | An order of what matters most. Nublar's is an activity ladder that a player can read on the AI card | F2.3 activity ladder | — |
| CA62 | NUBLAR BETTER | A tag of prey. Nublar scores prey by clade, food value, age and wounds | D/PreyRules.java; D520 | — |
| CA63 | NUBLAR BETTER | A new path every 10 ticks whatever happens. Nublar searches when the prey moved and shares a budget | D/ai/behavior/action/ChaseWalk.java:35; D/ai/SearchControl.java:17 | G7 goes further |
| CA64 | POOR FIT | A boss bar for taming is loud and hides the animal's own signs. Nublar shows trust in the hover box | R03, D715 | — |
| CA65 | POOR FIT | Taming starts by a fight with the player. Nublar tames by care (lead decision D286) | R03, D286 | — |
| CA66 | POOR FIT | The duel itself: beating an animal to tame it. In Nublar harm costs trust | R03, D701 | — |
| CA67 | TAKE | It asks for one food at a time. Without the duel this is a small daily wish: a reason to keep more than one food | No hit for craving or wish; food classes D708 are fixed per species | G5 |
| CA68 | SAME | Progress survives a reload | R03 trust is saved per player | — |
| CA69 | SAME | Who may get on | R05, audit 267 | — |
| CA70 | SAME | Rider controls | R05 | — |
| CA71 | SAME | Speed limit when ridden | R05, audit 297 | — |
| CA72 | IMPROVE | A key held for swimming up is remembered for 6 ticks, so few packets are sent. Nice for swimming mounts | R05, R06 | R05 note: 6-tick window |
| CA73 | SAME | The ridden animal strikes what you look at | R05 attack on order | — |
| CA74 | SAME | A roar key for the rider | R05; F2.21 roar | — |
| CA75 | SAME | The seat follows the body | R05 seat locator; F2.8 | — |
| CA76 | SAME | Follow, sit, wander | R04 wheel, D782 | — |
| CA77 | NUBLAR BETTER | Theirs swaps the whole navigation at the shore. Nublar's one search covers land, wading and swimming | D/WaterProbe.java, D/WaterNodes.java; D382 | — |
| CA78 | SAME | A swimmer gets out over a ledge | D/ai/behavior/social/BodyOperations.java (`climbOnPath`), D384 | — |
| CA79 | SAME | Speed and drag in water | D/SwimTravel.java; F2.25, D1072 | — |
| CA80 | SAME | The swim pose comes in with depth | F2.25; D/SwimTravel.java | — |
| CA81 | FAULT | Any other change to the speed breaks running. Nublar runs by a walk modifier and never rewrites the base for it | Dinosaur.java:2753 `runBlocksPerTick`; no `setBaseValue` for running | — |
| CA82 | NUBLAR BETTER | Old saves are guessed by value. Nublar writes a version number | util SaveVersion, used in D/PlacedEggEntity.java:288 | — |
| CA83 | SAME | Cooldowns survive a reload | Dinosaur.java:2039; F2.1 audit 538 test | — |
| CA84 | POOR FIT | A name-tag joke that swaps sounds; no sounds for it | F2.15 | — |
| CA85 | SAME | Follow the owner; the plan adds a teleport beyond 18 | R04 | — |
| CA86 | POOR FIT | A shore predator that seeks water. No current species lives so; the Spinosaurus is not in the plan | F2.1 (tired swimmers go to land) | — |
| CA87 | IMPROVE | A swim path tested with the whole body. Planned for path nodes; a free swimmer needs it as well | F2.1 swim nodes (row B54b); R07 | R07 note |
| CA88 | POOR FIT | Fishing: no fishing clip and no fishing species | geckolib/animations/entity has none | — |
| CA89 | IMPROVE | A capped search for a place on a bank. The bank is not needed, the capped search is | F2.12 bed: up to 8 spots; F2.13 | G6 |
| CA90 | POOR FIT | Fish drift to the fisher; needs CA88 | — | — |
| CA91 | POOR FIT | Catching fish; needs CA88 | — | — |
| CA92 | NUBLAR BETTER | Theirs stops at 38 degrees and spins. Nublar's animals turn on a circle and step round | D/ai/behavior/social/TurnGate, TurnCircle; F2.2 | other agent |
| CA93 | SAME | The faster, the wider the turn | `turn_radius_blocks`; F2.2 audit 873 | other agent |
| CA94 | SAME | As CA59 | F2.9 | — |
| CA95 | IMPROVE | Charge or bite, by distance and a dice roll per tick. Planned start of 6 blocks and more is clearer to read | F2.21 charge rules | G1 |
| CA96 | SAME | A bite with reach and sight test | D/ai/behavior/action/BiteAttack; F2.7 | — |
| CA97 | SAME | An idle call | F2.18 | — |
| CA98 | IMPROVE | The animal aims while it winds up, then its heading is fixed. This makes the step aside fair | F2.21 wind-up to 15 degrees or 15 ticks | G1 |
| CA99 | IMPROVE | It steers a little, and only toward a target still in front of it. The plan has the 2 degrees, not the cone | F2.21, audit 143 | G1 |
| CA100 | IMPROVE | It runs along its heading with no path search. The plan searches a path every 4 to 8 ticks in the same run | F2.21 charge details (backlog 8045) | G1 |
| CA101 | SAME | Each body is hit once per charge | F2.7, D992 | G1 |
| CA102 | IMPROVE | A wall counts after two ticks with no progress ahead. So a shoulder that brushes a tree does not stun it | F2.21 wall stun (audit 767), front only | G1 |
| CA103 | IMPROVE | A crash stops, stuns and can break a horn. The stop and stun are planned; the horn is new | F2.21, audit 767; horn bones exist in triceratops geo | H5 |
| CA104 | IMPROVE | Horns grow back in 12,000 ticks each. Bounded with CA103 | earlier verdict on regrowth: later, needs art | H5 |
| CA105 | POOR FIT | A crash only stuns after a potion trick. Nublar's crash always stuns, which a player can read | F2.21, audit 767 | — |
| CA106 | POOR FIT | Belongs to taming by stun, which waits for the guns | R04, D486 and D807 | — |
| CA107 | POOR FIT | A drink that enrages it | — | — |
| CA108 | POOR FIT | Feeding a stunned animal tames it: planned later with darts only | D486, D807 | — |
| CA109 | NUBLAR BETTER | Theirs is born tame. In Nublar a hatchling still has to trust you | R03, D286 | — |
| CA110 | FAULT | Anybody can drive your animal. Planned: the owner only | R05, audit 267 | — |
| CA111 | SAME | Rider sprint | R05 stamina | — |
| CA112 | IMPROVE | The rider starts the charge and a second press stops it. The plan has the ride but no stop key | R05 | R05 with G1: `ChargeRun.cancel` |
| CA113 | SAME | Rider bite | R05 | — |
| CA114 | SAME | As CA70; no strafe at a run is right for a heavy animal | R05, audit 266 turn cap | — |
| CA115 | SAME | Seat height from the legs | R05 seat locator | — |
| CA116 | SAME | As CA85 | R04 | — |
| CA117 | SAME | Which animals it attacks by itself | D/PreyRules.java; F2.21 | — |
| CA118 | IMPROVE | One test for "may charge now". The plan names cases in many places | F2.21; D/ChargeFlag.java:7 (nothing starts a charge yet) | G1 |
| CA119 | SAME | Charge state in the save. Nublar needs only the cooldown there | Dinosaur.java:2039 | G1 |
| CA120 | SAME | Run clip scaled to the real speed | F2.10, F2.11; D/animation gait | — |
| CA121 | NUBLAR BETTER | Slows before a jump or wall. Nublar brakes for bends and its own stopping distance | D/BodyMass.java; F2.2 audit 873 | — |
| CA122 | SAME | Order of goals | F2.3 | — |
| CA123 | SAME | Dust at a run | F2.14, D340, D358 | — |
| CA124 | SAME | Hurt one and the herd runs | F2.18, D710 | — |
| CA125 | IMPROVE | Three flee distances, far to near, before it gives up. The plan has a shared heading and own escape | F2.18, D710 | F2.18 note: 32/16/8 blocks |
| CA126 | POOR FIT | One species makes others breed. Nublar breeds by needs, room and mate | F2.22 | — |
| CA127 | SAME | Distance between bodies, not centres | F2.2 trunk gap; F2.22 audit 81 | — |
| CA128 | SAME | Skips chunk parts without the block | D/ai/NearestBlock.java:23 | — |
| CA129 | TAKE | An animal steals an egg from a nest. In Nublar nothing raids a nest, so a guard has little to guard against | No hit for a nest or placed-egg raid; F2.22 has guards; dropped eggs only D167 | G3 |
| CA130 | TAKE | It runs with the egg in its mouth, and you see it | Carried food piece planned D760; no egg | G3 |
| CA131 | TAKE | It runs away in short legs, then stops far off. This gives you time to follow | — | G3 |
| CA132 | POOR FIT | A world list of moved egg blocks. Nublar's egg is an entity and needs none | D/PlacedEggEntity.java:66 | G3 needs no list |
| CA133 | POOR FIT | Rubbing doubles the hatch roll. Nublar's egg has a clock, no roll, and no nest speed bonus | D/PlacedEggEntity.java:128; F1.9 | — |
| CA134 | IMPROVE | A foster parent. The plan has a parent link and an adult of its species nearby, not an adopter from another species | F2.1 CalfFollow; F2.22 audit 812 | F2.22 idea only |
| CA135 | SAME | Young follow | D/ai/behavior/social/CalfFollow; audit 436 gap | — |
| CA136 | SAME | Family defends each other | F2.22 guards | — |
| CA137 | SAME | No teleport for young of a wild parent | R04 teleport is for owners only | — |
| CA138 | TAKE | Hit the thief and the egg drops | — | G3 |
| CA139 | NUBLAR BETTER | Hatch position passed through a thread. Nublar's egg entity has its own place | D/PlacedEggEntity.java:66 | — |
| CA140 | IMPROVE | What must be saved for a thief: egg, time left | D760 saves a carried piece | G3 |
| CA141 | SAME | Turns to what it works on | F2.3 look target | — |
| CA142 | SAME | Hit and sound frames per action | F2.5 markers | other agent |
| CA143 | SAME | As CA59 | F2.9 | — |
| CA144 | SAME | The body turns no faster than allowed | D/DinoBodyRotationControl.java; F2.2 | other agent |
| CA145 | NUBLAR BETTER | Threat by width only. Nublar uses clade, size and hunger of the predator | F2.18 audit 593; `flee_or_stand` | — |
| CA146 | SAME | Flees larger predators | F2.18, F2.21 | — |
| CA147 | SAME | Simple melee | D/ai/behavior/action/BiteAttack | — |
| CA148 | IMPROVE | A last bellow at half health. The plan has retreat by ratio but no call for help tied to it | F2.21 D722, F2.18 alarms | F2.18 note |
| CA149 | SAME | Grazes plants | F2.13 feeding spots | — |
| CA150 | POOR FIT | Less damage from named attackers; Nublar uses body mass and hit part | F2.6, F2.7 | — |
| CA151 | POOR FIT | One in three tames by tea; Nublar's trust is not a dice roll | R03, D286 | — |
| CA152 | IMPROVE | Hand-feeding always shows the eat clip and crumbs. Planned; crumbs of the real item are new | F2.23; F2.14 | F2.14 note |
| CA153 | FAULT | Anybody can steer. As CA110 | R05, audit 267 | — |
| CA154 | SAME | As CA70 | R05 | — |
| CA155 | SAME | As CA75 | R05 | — |
| CA156 | SAME | As CA73 | R05 | — |
| CA157 | IMPROVE | The target is chosen again on the hit frame. Good for a ridden strike, where the rider turns during the wind-up | F2.5 candidate once per hit tick; R05 | R05 note |
| CA158 | SAME | As CA74 | R05 | — |
| CA159 | SAME | Step sounds | Dinosaur.java:3641; F2.15 | — |
| CA160 | NUBLAR BETTER | As CA82 | util SaveVersion | — |
| CA161 | SAME | Four-leg solver | F2.9 D956 | — |
| CA162 | SAME | Mood and action synced as small values | Dinosaur.java:399-401; F2.3 | — |
| CA163 | SAME | Tail or head strike | F2.7, clips `Neck Attack2`, `tailwhip` | other agent |
| CA164 | SAME | Strikes while it still moves | F2.7 | other agent |
| CA165 | IMPROVE | A chase plans less often when the prey moved little, or after success or failure. Nublar's far hunters plan at the same rate as near ones | D/ai/behavior/action/ChaseWalk.java:35; library re-plans at 2 blocks | G7 |
| CA166 | NUBLAR BETTER | Hunts by tag | D/PreyRules.java | — |
| CA167 | SAME | Grazes; the plant really goes | F2.13 stand-and-strip D866 | — |
| CA168 | SAME | As CA152 | F2.23 | — |
| CA169 | SAME | Sound at the open mouth | F2.5, F2.15 clip events | — |
| CA170 | POOR FIT | A drink makes it mine rock. No work animals in the plan | — | — |
| CA171 | POOR FIT | Searches limestone for CA170; as a search it is worse than ours | D/ai/NearestBlock.java:23 | — |
| CA172 | IMPROVE | Gives up when it makes no progress, and skips that goal for a while. Nublar plans both for food and hunts; food on the ground has neither today | D/ai/behavior/need/EatCarcass.java; F2.13 ring 64/600; D389 | G7, G6, faults 1 and 2 |
| CA173 | SAME | Stands beside the thing, not in it | F2.13 feeding spots | — |
| CA174 | POOR FIT | One swing breaks a patch of rock: work animal | — | — |
| CA175 | POOR FIT | A fall makes a nuclear blast | — | — |
| CA176 | SAME | Follows food in your hand | F2.23, D730 | — |
| CA177 | SAME | Herd joins the defence | F2.18, F2.21 | — |
| CA178 | SAME | Step sound | F2.15 | — |
| CA179 | FAULT | As CA81 | Dinosaur.java:2753 | — |
| CA180 | NUBLAR BETTER | As CA82 | util SaveVersion | — |
| CA181 | POOR FIT | Candy cave spawn | as CA40 | — |
| CA182 | SAME | Bite numbers | F2.7 | — |
| CA183 | SAME | Attack cancels the rest | F2.12 damage wake | — |
| CA184 | SAME | A sleeper notices only loud players | F2.21, D857 | — |
| CA185 | TAKE | It lies in the sun and gets something from it. Nublar's animals ignore sun and shade in daily life | No hit for basking or shade; only wet skin dries faster in sun (D368) | G4 |
| CA186 | IMPROVE | Turns toward the warmth. A side-on body to the sun reads well with the rest clip | — | G4 |
| CA187 | TAKE | The best search in this file: few path tests per try, and the next try goes on where the last stopped | F2.12 bed: 8 spots, 5 picks; no resume | G6 |
| CA188 | SAME | As CA128 | D/ai/NearestBlock.java:23 | — |
| CA189 | TAKE | It gets up and walks off after a time, so spots change hands | F2.3 sit cooldown only | G4 |
| CA190 | SAME | Stands still while it rests | D/ai/task/Rest.java | — |
| CA191 | SAME | Soft change into the pose | F2.10 clip blends | — |
| CA192 | POOR FIT | Shoot a sleeping animal to get its teeth. Earlier verdict on shed parts: later, needs art | reports/Book of Dragons and FAUNA Engine systems.md:5467-5476 | — |
| CA193 | POOR FIT | Teeth grow back; needs CA192 | same | — |
| CA194 | POOR FIT | Coloured teeth; needs CA192 | same | — |
| CA195 | POOR FIT | Frozen by a sweet | — | — |
| CA196 | POOR FIT | Candy loot in code; Nublar's loot is data | carcass loot table, F2.1 audit 481 | — |
| CA197 | SAME | State saved | Dinosaur.java:2039 | — |
| CA198 | POOR FIT | Teeth brew potions | — | — |
| CA199 | POOR FIT | An effect that steals food from players | — | — |
| CA200 | IMPROVE | Flight stamina: 600 ticks out, +3 per tick on the ground. Good start value | R08, D434 (stamina) | R08 note |
| CA201 | POOR FIT | The rider hangs from the feet; our plan has a saddle | R08 | — |
| CA202 | POOR FIT | Only for a hanging rider | — | — |
| CA203 | POOR FIT | Only for a hanging rider | — | — |
| CA204 | SAME | Safe place to get off | R05, audit 298 | — |
| CA205 | SAME | As CA72, 8 ticks | R05 | — |
| CA206 | SAME | A flyer is slow on foot | R08 | — |
| CA207 | IMPROVE | Speeds up at .22 and brakes at .5 of the gap per tick. Good first values | R08: no flight design until clips exist (D392) | R08 note |
| CA208 | IMPROVE | Sinks gently when just over the ground, so it lands | R08 | R08 note |
| CA209 | IMPROVE | A tired flyer sinks but still steers | R08, D434 | R08 note |
| CA210 | FAULT | Undoes a damping by dividing by 0.6. Nublar owns the motion of its animals in one place | Dinosaur.java:1538 `travel` | — |
| CA211 | SAME | Speed cap of a wild flyer | R08 | — |
| CA212 | SAME | Preening when still. Raptors have `scratch` and `shakebody` for it | F2.3 idle pool; velociraptor clips | — |
| CA213 | SAME | Idle call | F2.18 | — |
| CA214 | SAME | Tempt and tame | R03, F2.23 | — |
| CA215 | IMPROVE | Only the own family joins a fight; pets of another player do not. The plan's alarm asks the herd only | F2.18; R04 guard audit 275 | R04 note |
| CA216 | SAME | Your own mount does not catch your clicks | R05, audit 390 (clicks pass through) | — |
| CA217 | SAME | Saved stamina | F2.1 | — |
| CA218 | POOR FIT | Patch for another mod | — | — |
| CA219 | IMPROVE | Glide model: height becomes speed. The plan names Just Cause flight as the feel; these numbers are a start | R08 | R08 note |
| CA220 | SAME | Look steers, flaps cost stamina | R08, D434 | — |
| CA221 | IMPROVE | Wild flyers use the same flight rules as ridden ones, so both look alike | R08 | R08 note |
| CA222 | IMPROVE | Now and then a dive with a pull-up; it tests the air below first | R08 | R08 note, needs a clip |
| CA223 | SAME | Glides only well above ground | R08 | — |
| CA224 | FAULT | As CA210 | Dinosaur.java:1538 | — |
| CA225 | SAME | The rider's own client leads, the server checks | R05, audit 297 | — |
| CA226 | SAME | Lean, pitch and tail lag are drawn on the client | F2.11, D397; D337 | other agent |
| CA227 | POOR FIT | Wing sweep on top of the clip; needs a flight clip first | D392 | — |
| CA228 | POOR FIT | Hanging rider | — | — |
| CA229 | POOR FIT | Hanging rider | — | — |
| CA230 | POOR FIT | Hanging rider | — | — |
| CA231 | POOR FIT | Patch for another mod | — | — |
| CA232 | IMPROVE | The camera stands farther back on a big mount. The plan restores the camera but names no distance | R05, audit 654 | R05 note: +2 blocks |
| CA233 | NUBLAR BETTER | Looks for water when stranded, on a budget. Nublar's land animals look for a bank the same way | D/ai/behavior/need/SeekBank, `water.bank_retry_ticks`; F2.1 | R07 for a stranded Mosasaurus |
| CA234 | SAME | Nearest first, then best kind | D/ai/NearestBlock.java:23; D/ai/WaterSpots.java | — |
| CA235 | IMPROVE | A stranded swimmer flops toward water | R07 | R07 note |
| CA236 | IMPROVE | A leap is flown in the head with the right air drag before the jump. The planned vanilla helper leaves drag out and falls short: 4.2 blocks for an 8-block leap at 45 degrees | F2.19 audit 99 (LongJumpUtil) | G2 |
| CA237 | IMPROVE | It picks the best of a few leaps by speed and height | F2.19 audit 99 (first angle that works) | G2 |
| CA238 | IMPROVE | The take-off speed for a height. G2 solves it directly, without 24 steps | — | G2 |
| CA239 | SAME | As CA128 | D/ai/NearestBlock.java:23 | — |
| CA240 | SAME | Never reads unloaded land | D/ai/NearestBlock.java (loaded chunks only); F2.2 audit on chunk loads | — |
| CA241 | POOR FIT | Own liquids | — | — |
| CA242 | POOR FIT | Fish schools; no school species in Beta. The rule "join within 8, leave over 11" is a good margin | D/ai/behavior/social/JoinGroup | — |
| CA243 | POOR FIT | A ring of fish. No herd clip; the idea of a herd that mills round is not natural for ours | F2.2 grazing | — |
| CA244 | POOR FIT | Fish followers | — | — |
| CA245 | SAME | Three or more fight, one or two flee. The plan compares the two sides | F2.21, D722 retreat ratio; audit 592 | — |
| CA246 | SAME | Bite | F2.7 | — |
| CA247 | POOR FIT | A fish as an anvil | — | — |
| CA248 | SAME | Water animal on land | R07 | — |
| CA249 | SAME | Swim clip follows speed | F2.25 | — |
| CA250 | SAME | Lure takes over the movement for a moment | D/ai/behavior/social/BodyOperations.java | — |
| CA251 | SAME | Fish control | F2.25 | — |
| CA252 | POOR FIT | A dash of a fish; raptors have the pounce | F2.19 | — |
| CA253 | SAME | Bite | F2.7 | — |
| CA254 | POOR FIT | A saw on the head | — | — |
| CA255 | SAME | Dries out | R07 | — |
| CA256 | IMPROVE | A grown young never attacks the player who bred it. Carried over to animal parents: the plan spares herd and young; the reverse, young to parent, is not named after the young leaves the herd | D/PreyRules.java; F2.7 audit 198 | F2.22 note |
| CA257 | SAME | Prey by kind and reach | D/PreyRules.java; F2.19 reach tests | — |
| CA258 | IMPROVE | Search gaps of 8 and 12 ticks and "moved under 1 block". Same idea as CA165 | D/ai/behavior/action/ChaseWalk.java:35 | G7 |
| CA259 | SAME | Goes straight when the way is free | D/ai/util/StraightWay.java | — |
| CA260 | SAME | Idle swim | R07 | — |
| CA261 | SAME | An advancement for seeing an animal close by. The field guide pages fill in by watching | D727 (Unassigned backlog) | — |
| CA262 | SAME | Clocks that do not lose precision | F2.5 client clocks | — |
| CA263 | POOR FIT | Spawn | as CA40 | — |
| CA264 | SAME | Colour variants | F2.4 `variants`, genome | — |
| CA265 | SAME | Feeding calms it for a while | F2.23, D805 (fear -10) | — |
| CA266 | SAME | As CA261 | D727 (Unassigned backlog) | — |
| CA267 | POOR FIT | Attacks all players within 8 | F2.21 detection is richer | — |
| CA268 | IMPROVE | A swimmer grabs somebody on the bank. It fits the Mosasaurus later | R07, D484 breach | R07 note |
| CA269 | IMPROVE | Up first, forward later, so it clears the edge | R07, D532 | R07 note |
| CA270 | SAME | Bite in water | F2.7, R07 | — |
| CA271 | POOR FIT | Leaps for fruit; our Gallimimus strips plants on foot | F2.13, D866 | — |
| CA272 | SAME | As CA235 | R07 | — |
| CA273 | SAME | Air | R07 | — |
| CA274 | SAME | Pose blends | F2.25, F2.11 | — |
| CA275 | POOR FIT | Spawn depth | as CA40 | — |
| CA276 | POOR FIT | Reputation with a deep-sea people | — | — |
| CA277 | POOR FIT | A joke advancement on a leash. Nublar has leads | D788 | — |
| CA278 | SAME | Client clocks | F2.25 | — |
| CA279 | SAME | Swim control | F2.25, D1072 | — |
| CA280 | SAME | Carry in a bucket. Nublar will use cages | F4.5 | — |
| CA281 | POOR FIT | An eel's pouch | — | — |
| CA282 | SAME | Chase numbers | F2.19 | — |
| CA283 | POOR FIT | Needs CA281 | — | — |
| CA284 | FAULT | As CA406 | Dinosaur.java:271-406 syncs states, no blend | — |
| CA285 | SAME | Wander | Dinosaur.java:2987 stroll | — |
| CA286 | NUBLAR BETTER | Remaining ticks in the save. Nublar saves the end time and copes with the unloaded time | D/PlacedEggEntity.java:210-216 | — |
| CA287 | POOR FIT | Spawn | as CA40 | — |
| CA288 | POOR FIT | Iron heals a ray | — | — |
| CA289 | POOR FIT | Steer with bait on a stick; Nublar steers with the seat | R05 | — |
| CA290 | POOR FIT | Boost from bait | R05 sprint | — |
| CA291 | IMPROVE | A leap out of water when you look up at speed | R07, D484 | R07 note |
| CA292 | IMPROVE | Wild ones leap as well | D484 breach splash | R07 note |
| CA293 | IMPROVE | The rider's client shows its cooldown at once | R05 stamina bar | R05 note |
| CA294 | FAULT | The server guesses the leap from motion. Nublar's jump is an operation that the server starts | D/ai/behavior/social/BodyOperations.java | — |
| CA295 | SAME | Swim travel | D/SwimTravel.java | — |
| CA296 | SAME | Wander in water | R07 | — |
| CA297 | POOR FIT | Cracks like a golem; Nublar draws wounds | F2.16, D485 | — |
| CA298 | POOR FIT | Nuclear or frost blast at death | — | — |
| CA299 | SAME | Saved | Dinosaur.java:2039 | — |
| CA300 | SAME | Softer falls by size | F2.1 falls; D/BodyMass.java | — |
| CA301 | SAME | Follows bait | F2.23, D730 | — |
| CA302 | IMPROVE | The fight steps are a plain class with a unit test. This is the right form for a charge | D/ai/behavior/social/ProgressMonitor and other pure classes do so | G1, G2 |
| CA303 | SAME | Gives up an approach after 24 ticks | D389 hunt watchdog | — |
| CA304 | POOR FIT | A poison sting | F2.20 has poison as a gene | — |
| CA305 | SAME | Flees until out of sight | F2.18, F2.21 | — |
| CA306 | IMPROVE | A chewing nod as one half sine over 18 ticks. The clips `eat1` do it for most species, not for the Gallimimus, which has none | clip list: gallimimus has no eat clip; F2.11 code layers | F2.11 note |
| CA307 | SAME | Path prices for water and fire | D/PathCosts.java | — |
| CA308 | POOR FIT | Spawn | as CA40 | — |
| CA309 | SAME | Vanilla breeding | F2.22 | — |
| CA310 | SAME | Smooth fuse | F2.5 start tick | — |
| CA311 | POOR FIT | Creeper fuse | — | — |
| CA312 | POOR FIT | Creeper blast | — | — |
| CA313 | POOR FIT | Pulls metal | — | — |
| CA314 | SAME | One effect on one frame, once | F2.5 `hitDone`, BD-34 | — |
| CA315 | POOR FIT | A shock wave list. A stomp ring is planned without one | F2.21, audit 205 | — |
| CA316 | POOR FIT | Creeper rules | — | — |
| CA317 | SAME | Saved and clamped | Dinosaur.java:2098 | — |
| CA318 | POOR FIT | Turns into a block | F2.20 camouflage D871 is the skin only | — |
| CA319 | POOR FIT | Starts hidden | — | — |
| CA320 | SAME | Bursts out of hiding | F2.19 ambush, spring 8 blocks | — |
| CA321 | POOR FIT | Break its hiding block | — | — |
| CA322 | SAME | Attack by range with cooldowns | F2.7, F2.19, F2.24 | — |
| CA323 | SAME | Frames per attack; leap .7 ahead and .48 up | F2.5; F2.19 | G2 compares |
| CA324 | IMPROVE | A shot aims higher with distance: 0.15 x distance | F2.24 spit | F2.24 check |
| CA325 | NUBLAR BETTER | Hops when stuck. Nublar has a ladder of answers | D/ai/behavior/social/StuckLadder, StuckDetector | — |
| CA326 | POOR FIT | Joke advancement | — | — |
| CA327 | SAME | Saved values are clamped | Dinosaur.java:2098 | — |
| CA328 | POOR FIT | An arrow that roots; no such ammo | D764 stuck arrows | — |
| CA329 | POOR FIT | A saw disc | F4.7 guns parked | — |
| CA330 | SAME | One of its kind per victim | F2.21 slow effects D499 | — |
| CA331 | POOR FIT | Saw disc save | — | — |
| CA332 | SAME | Own damage types as data | damage types of F2.7, F3.2 | — |
| CA333 | IMPROVE | A flyer speeds up slowly and brakes a little faster | R08 | R08 note |
| CA334 | IMPROVE | The tail goes where the head went: a ring of old headings, read later per part. Nublar's parts use yaw history with a delay per species | F2.6, audit on tail delay (10 and 20 ticks); D397 | other agent |
| CA335 | SAME | Parts are not saved; a hit goes to the animal | F2.6; audit 163 | — |
| CA336 | SAME | Bank in a turn | D337 | other agent |
| CA337 | SAME | Hears vibrations | F2.21, plain game event listener, D716 | — |
| CA338 | SAME | Startle | F2.18, D706; clip `startled` | — |
| CA339 | IMPROVE | An animal's alarm draws hunters to the noise. In Nublar an alarm only warns the herd | F2.18 alarms; D713, D731 investigate noise | F2.18 note |
| CA340 | POOR FIT | A stew that lures all mobs | — | — |
| CA341 | SAME | Join and split by numbers | D/ai/behavior/social/GroupManager; F2.2 | — |
| CA342 | POOR FIT | Flies in caves | — | — |
| CA343 | POOR FIT | Spawn | as CA40 | — |
| CA344 | SAME | Goes to dropped food | D/ai/task/SetWalkTargetToFoodItem.java | fault 1 |
| CA345 | SAME | Saved | Dinosaur.java:2039 | — |
| CA346 | IMPROVE | Small creatures sit on fixed places of a big one. For Nublar: vanilla parrots or a resting Pteranodon on a Brachiosaurus | F2.8 back standing, D762 | F2.8 idea, later |
| CA347 | FAULT | Slots in a static map, lost on reload | Static maps in D/ai are keyed by level only | — |
| CA348 | SAME | A shared list for a group | D/ai/behavior/social/LevelBodies | — |
| CA349 | POOR FIT | Boss swarm | — | — |
| CA350 | IMPROVE | Steers with eight probes and no path. Useful for a flyer | D/ai/behavior/social/ContextSteering (ground) | R08 note |
| CA351 | IMPROVE | Sight test kept for 4 ticks unless the target moved half a block | F2.21 sight; vanilla Sensing caches per tick | F2.21 note |
| CA352 | POOR FIT | Boss orbit | — | — |
| CA353 | SAME | Idle roam | F2.3 | — |
| CA354 | POOR FIT | Launch from the boss | — | — |
| CA355 | POOR FIT | Parasites heal the boss | — | — |
| CA356 | POOR FIT | Parasites take damage | — | — |
| CA357 | POOR FIT | Waits for the boss | — | — |
| CA358 | POOR FIT | Bucket of lava insects | — | — |
| CA359 | SAME | Pitch from speed | F2.25, F2.11 | — |
| CA360 | SAME | A point on the body without the model | F2.5 baked poses, F2.6 | — |
| CA361 | SAME | Idle animals look at each other | F2.3 idle pool (look at a mate, 45 to 90 ticks) | — |
| CA362 | SAME | One graze routine for all | F2.13 | — |
| CA363 | POOR FIT | Any dinosaur becomes a boss minion | — | — |
| CA364 | POOR FIT | Swaps its goals | — | — |
| CA365 | SAME | A state change gives back what was there | F2.3, BD-33 | — |
| CA366 | POOR FIT | Side change | — | — |
| CA367 | POOR FIT | Young fight as minions | — | — |
| CA368 | POOR FIT | Saved minion | — | — |
| CA369 | POOR FIT | Boss list | — | — |
| CA370 | FAULT | Stops healing by reading the call stack | No StackWalker in our mod code | — |
| CA371 | POOR FIT | Minion skins | — | — |
| CA372 | POOR FIT | Minion skins | — | — |
| CA373 | SAME | Each animal has its own speed | genome speed gene, F2.1 audit 865 | — |
| CA374 | NUBLAR BETTER | The clip runs at that speed. Nublar's gait follows the ground speed | F2.11; D/animation | — |
| CA375 | SAME | Sets a modifier only when it is wrong | GenomeEffects; F2.1 audit 562 | — |
| CA376 | POOR FIT | Patch for another mod | — | — |
| CA377 | SAME | Keeps walking in the lunge | F2.7 attack on the move | other agent |
| CA378 | SAME | Colour variant | F2.4 | — |
| CA379 | SAME | Two colours vary apart | F2.4, genome colour genes | — |
| CA380 | POOR FIT | Patch for another mod | — | — |
| CA381 | POOR FIT | Patch for another mod | — | — |
| CA382 | POOR FIT | Resource-pack fix for hanging riders | BH.2 | — |
| CA383 | POOR FIT | Guide book of another mod | — | — |
| CA384 | POOR FIT | Light rays of a block | no own shaders (judge rule 6, D69) | — |
| CA385 | POOR FIT | Cave size | — | — |
| CA386 | SAME | Standard render types under shader packs | D69, D355 | — |
| CA387 | SAME | One made texture, kept until a reload | F2.4 skin bake cache | — |
| CA388 | POOR FIT | Holograms through a framebuffer. Nublar's sequencer screen draws with standard types | D355 | — |
| CA389 | POOR FIT | Post effects | D355 | — |
| CA390 | POOR FIT | Rewrites shader packs | D355 | — |
| CA391 | POOR FIT | Cave light | — | — |
| CA392 | POOR FIT | Volcano | — | — |
| CA393 | POOR FIT | Sword arc | — | — |
| CA394 | POOR FIT | Submarine; Nublar has a jeep | F4.3 | — |
| CA395 | FAULT | A saved tooth count is read the wrong way round. Nublar has a round-trip test for each saved field | F2.1 audit 538 | — |
| CA396 | FAULT | A saved panic is thrown away on load. In Nublar each unsaved field needs a reason | F2.1 audit 538 | — |
| CA397 | FAULT | Time stored in 32 bits. Nublar's times are long; its few casts come after a division into days | Dinosaur.java:385, 390 (LONG) | — |
| CA398 | FAULT | Speed by magic numbers. Not in Nublar | Dinosaur.java:2753 | — |
| CA399 | FAULT | Changes a value that somebody set on purpose. Nublar asks a version | util SaveVersion | — |
| CA400 | FAULT | Slow and easily broken. Not in Nublar | no StackWalker in the mod | — |
| CA401 | FAULT | Hits or misses by class name. Not in Nublar's play code | names are used in debug logs only | — |
| CA402 | FAULT | Work each tick for each animal. Nublar has no such listener | per-animal clocks, D/ai/SensorSpread.java:12 | — |
| CA403 | FAULT | A stranger can take your mount. Planned: the owner only | R05, audit 267 | — |
| CA404 | FAULT | Scans a 61-block box again and again. The plan has the same class: every 5 ticks of a roar of up to 241 ticks | F2.21, audit 115 (not built yet) | F2.21 note |
| CA405 | FAULT | Reads 1,734 blocks each second per animal. Nublar has the same class, and worse: a starving animal reads about 9,700 | Dinosaur.java:2918-2930 | fault 3 |
| CA406 | FAULT | A packet each tick for a blend. Nublar syncs states and lets the client blend | Dinosaur.java:271-406 | — |
| CA407 | FAULT | Six copies of swim code. Nublar has one | D/SwimTravel.java, D/WaterProbe.java | — |
| CA408 | FAULT | Synced values added to foreign classes. Nublar defines them in its own class only | Dinosaur.java:267 | — |
| CA409 | FAULT | Shared state lost on reload. Nublar's herds are saved; static maps hold levels only | F2.2 (a herd is the same after a restart) | — |
| CA410 | FAULT | A fall destroys your base. Nothing like it in Nublar | — | — |

## Tally

| Verdict | Rows |
|---|---|
| TAKE | 9 |
| IMPROVE | 54 |
| SAME | 164 |
| NUBLAR BETTER | 25 |
| POOR FIT | 132 |
| FAULT | 26 |
| **Total** | **410** |

## Faults found in Nublar

Each one was read in the code. None was run in the game.

1. **A hungry animal that sees food behind a fence keeps asking for a path.**
   - Where: `D/ai/task/SetWalkTargetToFoodItem.java`, the whole class: it sets no cooldown. Its twin for water has one of 40 ticks after a walk with no way (`SetWalkTargetToWaterSource.java:36-50`), with the comment that without it "an animal at water behind a wall plans a path every few ticks".
   - What a player sees: a steak dropped outside a pen makes every hungry carnivore that sees it use places of the path budget (4 per tick for the whole world). Other animals start their walks later.
   - Fix: the same `cooldownFor` in the constructor, 40 ticks while `CANT_REACH_WALK_TARGET_SINCE` is set. F2.13 later replaces it with its failed-target memory.
   - Same class as: CA172.
2. **A carnivore that sees meat it cannot reach never hunts.**
   - Where: `D/Dinosaur.java:2528-2532`: `isHuntingBlocked` is true while the animal remembers a visible wanted item, and `SoloHuntingBehaviour.checkExtraStartConditions` also stops for any such item within 20 blocks (`foodOnTheGround`). Neither asks if the animal can get to it.
   - What a player sees: a steak lies outside the fence, and a hungry T. rex ignores the cow in its own pen until the steak despawns (5 minutes in vanilla).
   - Fix: both tests skip an item that the animal failed to reach. A short memory of the failed item (id and end time, 600 ticks as in the failed-target ring of F2.13) serves this and fault 1.
   - Same class as: CA172. I found no line for it in the plan.
3. **A park of starving animals reads about a million blocks per second.**
   - Where: `D/Dinosaur.java:2917-2926`. While an animal starves, the fence scan reads each block of a box of 10 blocks around its body, about 9,700 blocks and more for a large body, every 20 ticks. The library makes a new object per block. Plant-eaters do it as well.
   - The one reader of the result is `BreakFenceBehaviour`, which starts only with the memory `WANTS_TO_BREAK_FENCE`. Only a starving hunter with a target gets that memory (`SoloHuntingBehaviour.java:126`).
   - What a player sees: the server gets slower as a neglected park starves. The size of the slowdown was not measured.
   - Fix: use the radius only while the animal has `WANTS_TO_BREAK_FENCE`. The scan interval of 100 that BH.1 plans makes the cost 5 times smaller but leaves the plant-eaters in it.
   - Same class as: CA405.
4. **A nearer feeder with the wrong food hides a farther one with the right food (not visible yet).**
   - Where: `D/ai/sensor/NearestFeederSensor.java`, the last test of `doTick`: it asks `!feeder.isEmpty()`. The walk and the meal both ask `holdsFoodFor(animal)`.
   - What a player sees: nothing with today's data, because a feeder takes 8 meats and all three carnivore diets hold the same 8. With a data pack that changes a diet, or with the plant feeders of F3.5, an animal starves beside a stocked feeder while its own food is a few blocks farther.
   - Fix: `feeder.holdsFoodFor(entity)` in the sensor.
5. **Hitting a tame dinosaur whose owner is offline is an error; from an arrow it stops the server (known, audit 404).**
   - Where: `D/Dinosaur.java:4048`: `this.getOwner().is(player)` with no test for null.
   - What a player sees: an error when a stranger hits such an animal. Taming is not in Beta, so only animals tamed in older saves reach it.
   - Fix: planned with R03. The null test is one line and can go in now.
6. **A pile of meat does not get smaller while a dinosaur eats from it (cosmetic).**
   - Where: `D/ai/task/Eat.java:82`: `shrink(1)` changes the stack inside the item entity. Vanilla sends a stack to the clients only when it is set.
   - What a player sees: a pile of 10 steaks looks like 10 until the last one is eaten.
   - Fix: copy, shrink, `setItem`. It fits in the stolen-steak work of F2.13 (audit 468).

### Plan texts with the same class of fault (nothing built yet)

- **F2.21, roar fear (audit 115), as CA404:** "The search runs every 5 ticks". The T. rex clip `roar` is 12.06 s long, so one roar makes 48 searches of a 60-block box. See the notes at the end of `37_designs_creatures.md`.
- **F2.21, charge details (backlog line 8045):** the run "refreshes its path every 4 to 8 ticks", 17 to 45 searches in 7 to 9 s. The same text allows 2 degrees of turn per tick, so most of these paths cannot be walked. See G1.
- **F2.19, pounce (audit 99):** the vanilla leap helper leaves air drag out. Without `setDiscardFriction(true)` an 8-block leap at 45 degrees lands after 4.2 blocks. See G2.

### Checked, no fault of this class

- CA81, CA179, CA398: running never rewrites the base speed.
- CA82, CA160, CA180, CA399: saves carry a version (`util/SaveVersion.java:14`).
- CA397: times are 64-bit; the few casts come after a division into days.
- CA370, CA400, CA401: no stack walk and no class-name test in play code (`gametest/ChunkLoadWatch.java` is a test helper).
- CA408: all synced values are defined in `Dinosaur.java:267-406`.
- CA347, CA409: static maps in the AI are keyed by level.

