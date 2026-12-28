# Ledger: movement, turning, riding, world generation, client and data

Rows XA1 to XA164 come from `10_ror_entities_client.md`, rows CB1 to CB262 from `09_acr_client_world_data.md`. Each catalogue row has one line. The verdict is on merit; a lead decision that rules a row out stands beside it.

**Short forms.** `J/` = `common/src/main/java/net/dumbcode/projectnublar/`. `BL 4602` = line 4602 of `docs/plan/engineering-backlog.md`. A class name with no path was read in `J/`. `MV1` to `MV8` = the designs in `35_designs_movement_world.md`. "Note" = a small addition for the task plan of that package. A `FAULT` row is a fault of the other mod; the text says whether Nublar has the same kind.

**How far the checks went.** "Planned" rows were read in the plan text. Code rows were read in the code, but nothing was run. Where a row says "not looked for", nobody searched the whole code for it.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
|---|---|---|---|---|
| XA1 | SAME | Heavy animals turn at a capped rate and never snap | J/entity/dinosaur/Dinosaur.java:2657 (setYRot), TurnEasing.java:46 | none |
| XA2 | IMPROVE | A slow build-up gives weight. Nublar has a build-up, but it is 5 ticks for every species. Take it from the weight, and brake a change of side | MassRules.java:271, TurnEasing.java:51 | MV1 |
| XA3 | NUBLAR BETTER | Turn rate comes from species data, growth and the Agility gene, not from one attribute | Dinosaur.maxTurnDegrees 2801, D757, D965 | none (MV1 keeps it) |
| XA4 | IMPROVE | Their giants turn at 2 degrees per tick and keep it at a run. Nublar has 2.4 on the spot; the lead's calm half turns are slower. Rates noted, not copied | TurnCircle.slowTurnDegrees:56 | MV1 |
| XA5 | FAULT | Their code scales the same rate twice through a chain of type tests. Nublar has one reader for the rate | Dinosaur.maxTurnDegrees 2801: class not present | none |
| XA6 | NUBLAR BETTER | Full speed through each turn gives wide arcs into fences. Nublar slows a runner on a curve by species circle | TurnGate.curveSpeed, D1100, D1111 | none |
| XA7 | NUBLAR BETTER | A vanilla jump at each step looks wrong for a giant. Nublar has step height by size and a climb step rule | BL 4194-4199, 4627 (D387) | none |
| XA8 | NUBLAR BETTER | The neck reads the wanted way from loose entity data. Nublar syncs a turn intent and plans "head goes first" | Dinosaur.getTurnIntent 2761; F2.11 (audit 886) | none |
| XA9 | SAME | A swimmer turns and pitches toward its target | F2.25, D1072 (BL 8750) | none |
| XA10 | NUBLAR BETTER | One line slows the animal by the angle and stops it above 60 degrees. Nublar decides by free ground, danger and speed. Only its stop at 15 degrees in tight ground is too early | TurnGate.decide, walkingTurnShare | MV8 |
| XA11 | FAULT | Two move controls that nothing uses. Nublar has one, HerdMoveControl | J/entity/dinosaur/ai/behavior/social/HerdMoveControl.java | none |
| XA12 | SAME | The body settles behind the head after a while | DinoBodyRotationControl.java, TurnEasing.bodyStep | none |
| XA13 | NUBLAR BETTER | They force the body to the head each tick, so the neck never leads | DinoBodyRotationControl.java; F2.11 head look | none |
| XA14 | SAME | The animal speeds up gradually | SpeedStep, MassRules.accelerationTicks, D525 | none |
| XA15 | POOR FIT | A sideways skid slides the feet, and no species has a skid clip. Nublar brakes over 2/3 of the start time | MassRules.brakingTicks | none |
| XA16 | SAME | Turn build-up is not saved, which is right | Dinosaur.turnRate (not saved) | none (MV1 the same) |
| XA17 | IMPROVE | Held poses mixed in by the amount of the turn. Nublar has turn_left and turn_right poses for two species and plans code motion | DinoAnimator TURN_LEFT_POSE; F2.11 | the turn pose design of the other agent |
| XA18 | IMPROVE | Useful weights for each part of the body | F2.11 tail chain D403 | the turn pose design of the other agent |
| XA19 | IMPROVE | The neck follows the head: its two joints make up a fifth and a tenth of the gap per tick. F2.11 splits the look over the neck joints but gives no lag between them | F2.11 head look (BL 5978) | the turn pose design of the other agent |
| XA20 | FAULT | A clamp with twice the same limit holds the Triceratops neck at full bend. No such clamp found in Nublar's turn code | TurnEasing, MassRules.maxTurn (limits tested in MassRulesTest) | none |
| XA21 | SAME | A resting animal looks at what moves near it | F2.11 head look; newcomer look D732 (BL 4602) | none |
| XA22 | FAULT | They sort all entities in range each tick while one looks. Nublar uses shared sensors | SmartBrainLib sensors, BL 111 | none |
| XA23 | IMPROVE | A chain where each joint follows the one before by 30 % per tick. Fits long necks | F2.11 tail lag chain D403 | the turn pose design of the other agent |
| XA24 | SAME | Tail as a dragged rope with a largest bend per joint | F2.11 tail lag spring chain D403; tail offsets test BL 5471 | none |
| XA25 | IMPROVE | Joints get looser toward the tip: 80, 60, 60, 70 degrees standing | D403 has one spring per joint, no such table | the tail design of the other agent |
| XA26 | SAME | The body rolls only in a fast turn (speed to the 4th power) | D337 turn lean, after the Beta (BL 5999) | the turn pose design of the other agent |
| XA27 | SAME | Tail and body pitch on slopes and in jumps | F2.9 body pose D380 | none |
| XA28 | SAME | Followers step once per tick and are drawn between two ticks | LegClock.java, F2.11 layer runner | none |
| XA29 | FAULT | They treat plain numbers as angles, so large values go the wrong way round. Nublar interpolates only real angles as angles (search of lerp calls on yaw: none) | DinosaurRenderer.java and J/client: class not found | none |
| XA30 | FAULT | A lean that eases per frame depends on the frame rate. No such easing found in Nublar's client code | J/client: class not found | none |
| XA31 | FAULT | A lag with no wrap spins the long way at 180 degrees. Nublar wraps the difference and tests it | TurnEasingTest, BL 5471 | none |
| XA32 | POOR FIT | Helpers for vanilla model parts; Nublar's models are GeckoLib bones | F2.11 layer runner | none |
| XA33 | FAULT | Followers move on in the draw call, so their speed depends on the frame rate. Nublar moves state in clientTick | DinoAnimator.clientTick | none |
| XA34 | IMPROVE | A turn on the spot begins at a wide angle and ends at a narrow one. Nublar uses 15 degrees for both in tight ground. The steps must also fit the turn | TurnGate.decide; DinoAnimator.stepRate | MV8, MV2 |
| XA35 | IMPROVE | A ridden animal turns to the camera by a tenth of the gap per tick, and attack phases lock the turn | R05 rider turn cap (audit 266) | R05 note |
| XA36 | SAME | Rider keys pick a way relative to the camera | R05 (BL 11547-11611) | none |
| XA37 | POOR FIT | A second steering mode for each player is one more setting. The camera-relative one is enough | R05 | none |
| XA38 | SAME | A walk backward has its own clip there. Nublar already walks backward, but its legs still step forward; the walk clip played in reverse is planned | ReverseMove.java; F2.10, D753 (BL 5818) | F2.10 as planned |
| XA39 | POOR FIT | Fight steps in four directions need four clips that do not exist (D331) | clip list: none has a side step | none |
| XA40 | SAME | Clips fade into each other from the pose shown | DinoAnimator class comment (hand-over), RestartableAnimationController | none |
| XA41 | SAME | A clip that does not show costs nothing | F2.5 baked poses; GeckoLib stops the controller | none |
| XA42 | NUBLAR BETTER | Walk and run are mixed by limb swing. Nublar picks the gait by speed with a least hold time, so no foot is in two gaits | MovementGait.java (HOLD_TICKS 8) | none |
| XA43 | NUBLAR BETTER | They tune the clip rate by hand to hide sliding. Nublar takes it from the measured stride | MovementGait.LegClip, strides table | none (MV2 for turns) |
| XA44 | SAME | One clear order of actions over the walk | DinoAnimator.main | none |
| XA45 | FAULT | About 30 states updated each tick per animal. Nublar has one priority chain | DinoAnimator.main | none |
| XA46 | POOR FIT | Two animation systems side by side | GeckoLib only (F1.13) | none |
| XA47 | FAULT | Up to 110 synced countdowns per animal. Nublar syncs flags and one-shot actions, no countdown | Dinosaur.java TURNING_LEFT_STATE, OneShotAction | none |
| XA48 | POOR FIT | A player animation system that does nothing | no such system | none |
| XA49 | FAULT | An unfinished state would hurt everything near a player who moves. Nothing like it in Nublar | F2.7 own hit areas D991 | none |
| XA50 | POOR FIT | Poses for riders on vanilla player parts. Nublar has rider poses for vehicles already | J/client/vehicle/RiderPose | R05 can reuse RiderPose |
| XA51 | POOR FIT | Prey in the jaws. The plan holds this until the artist makes clips | Unassigned backlog BL 11753, D331, D532 | none now |
| XA52 | FAULT | The victim is found by a text id in a scan of all entities each frame. Nublar does no entity scan while drawing | J/client: no getEntities call | none |
| XA53 | POOR FIT | Which prey fits the grab depends on its size. Nublar has this for a whole swallow | D535 (BL 7646); grab waits for clips | none now |
| XA54 | POOR FIT | Pulling a held body by speed, not by teleport. Good note for the later grab | BL 11753 | note for D532 |
| XA55 | POOR FIT | Held prey frees itself when its holder is gone. The grab must have this from the first version | BL 11753 | note for D532 |
| XA56 | POOR FIT | Shake the mouse to break free. Strong, but it needs the grab and its clips | BL 11753 | note for D532 |
| XA57 | POOR FIT | Prey hangs from the mouth. Needs three clips | BL 11753 | none now |
| XA58 | POOR FIT | Two Triceratops lock horns. Needs a pair clip; Nublar's rivals fight with their present clips | F2.18 rivals | note for D532 |
| XA59 | POOR FIT | Both fighters are pushed back to a fixed distance, 0.1 of the error per tick. Useful for any pair clip later | F2.8 body push, F2.18 | note for D532 |
| XA60 | POOR FIT | A duel of jab and parry is a fighting game loop, not animal behaviour | F2.18 rivals | none |
| XA61 | POOR FIT | A guard bar with a timed block on an animal. Same reason | F2.7 | none |
| XA62 | SAME | The rider sits on the moving back | R05: one seat point per species as a model locator (BL 11573) | none |
| XA63 | IMPROVE | The normal draw of a passenger must be left out, with a flag that is always put back. A note for the seat draw | R05 | R05 note |
| XA64 | FAULT | Each drawn creature searches 64 blocks per frame. Nublar has no search while drawing | J/client: no getEntities call | none |
| XA65 | FAULT | Four copies of one rider layer. Nublar plans one seat point per species | R05 (BL 11573) | none |
| XA66 | FAULT | The seat uses client-only numbers on the server, so the two sides disagree | R05 seat locator; F2.6 bakes poses for the server | none |
| XA67 | SAME | Camera pulls back on a big mount and walls pull it closer | R05 (BL 11573); vehicles BL 10492 | none |
| XA68 | SAME | Steps and roars shake the screen, weaker with distance | F2.14, D324, D395, D396 | none (MV3 adds water) |
| XA69 | FAULT | The shake is a hidden creature in the world. Nublar shakes on the client | F2.14 (BL 6885) | none |
| XA70 | FAULT | The camera sorts a 100-block box each frame | F2.14: no search in the plan | none |
| XA71 | SAME | Tail hit boxes pass damage on | F2.6 (BL 5341), PartEntity | none |
| XA72 | NUBLAR BETTER | Hit boxes follow the tail only while a client looks. Nublar bakes the poses for the server | F2.5, F2.6 | none |
| XA73 | FAULT | Any player can move the hit boxes. Nublar's parts are placed by the server | F2.6 | none |
| XA74 | FAULT | The server fallback for the boxes is never called | F2.6: the server is the source | none |
| XA75 | SAME | Effects start at named bones | F2.14 throat, mouth and breath points (BL 6912) | none |
| XA76 | POOR FIT | A cache for vanilla model parts that overwrites a vanilla method | GeckoLib bones | none |
| XA77 | IMPROVE | A big animal changes its target only for a real hurt: chance = damage x 0.05, then 15 to 30 ticks of rest. Nublar has one target change per hunt, but no rule for a hit by another enemy | F2.19 (BL 7600) | F2.21 note |
| XA78 | IMPROVE | A small hunter leaves a player alone who sits on a strong animal | F2.19, F2.21: no rule found for a mounted player | R05 / F2.21 note |
| XA79 | SAME | A tame animal defends its owner | R04 defend mode (BL 11437) | none |
| XA80 | FAULT | One time stamp for two kinds of hits loses one of them. Not looked for in all of Nublar; the plan keeps one memory per cause | F2.21 attacker memory | none |
| XA81 | SAME | A tall animal finds targets above and below | F2.21 detection by view and hearing | none |
| XA82 | IMPROVE | The stalker goes behind a target that looks at it, and changes its pace every 40 to 100 ticks. F2.19 hides and drives, but does not change the pace | F2.19, D865 (BL 7595-7611) | F2.19 note |
| XA83 | SAME | Fish flee what comes near | vanilla fish; F2.25 | none |
| XA84 | SAME | A small plant eater flees | F2.21 (BL 662: Gallimimus flees) | none |
| XA85 | FAULT | 139,000 block reads every 40 ticks to find seagrass. Nublar's search skips sections and goes near to far | J/entity/dinosaur/ai/NearestBlock.java | none |
| XA86 | SAME | A hunter gives way to a stronger plant eater | F2.21 fight or flee | none |
| XA87 | SAME | A plant eater runs from a stronger hunter | F2.21 fight or flee, flee_or_stand BL 617 | none |
| XA88 | POOR FIT | A second attack goal with speed 0 as a stance | F2.7 attacks are actions | none |
| XA89 | FAULT | Two tags with nearly the same name, one of them empty | TagInit.java: one constant per tag | none |
| XA90 | POOR FIT | A hunter under the sand is a surprise, but no species does it and no clip exists | F2.19 ambush at cover (BL 7605) | none |
| XA91 | SAME | A burst from the ambush with dust | F2.19 ambush, F2.14 dust | none |
| XA92 | FAULT | Hiding places real sand, so players can farm it. No Nublar animal places blocks but for nests | F2.22 nests from local blocks | none |
| XA93 | FAULT | About 6,000 block reads per tick and broken builds when it stands up | none in Nublar | none |
| XA94 | SAME | A hidden animal shows no box or name | F2.20 camouflage (BL 7867) | none |
| XA95 | FAULT | Villagers should flee but never do, and the test runs each tick. Nublar uses the list that villagers already read | F2.21 (BL 8173) | none |
| XA96 | FAULT | 25 goals on one animal. Nublar uses a brain with ranks | SmartBrainLib, F2.3 | none |
| XA97 | FAULT | Three goals that nothing uses | not looked for in all of Nublar; BH.1 cleans up | none |
| XA98 | SAME | A wide animal aims at the middle of its footprint | FenceAwareNavigation, PathFollow.java | none |
| XA99 | SAME | The path skips points that lie on one straight way | StraightWay | none |
| XA100 | FAULT | Their test for a wall on that short way always says free. Nublar sweeps the body box | StraightWay | none |
| XA101 | NUBLAR BETTER | Giants pass doors there. Nublar aims at the free part of an open door, and closed doors stay closed | DoorAim, BL 4199 | none |
| XA102 | TAKE | A place is rich or poor by a number from the seed, with nothing saved. No wild dinosaurs in Nublar, but it fits fossils | VeinPick.java (equal chance, D542) | MV6 |
| XA103 | POOR FIT | Their health and damage numbers. Nublar has its own cards | species data, F2.1 | none |
| XA104 | NUBLAR BETTER | Giants appear at 64 blocks there. Nublar tracks all species to 160 | EntityInit.java:52-76, D964 | none |
| XA105 | NUBLAR BETTER | Fixed step heights. Nublar takes them from the size | F2.1, F2.2 (BL 4194) | none |
| XA106 | POOR FIT | Wild spawns. All Nublar dinosaurs come from the lab | no natural spawn in the plan (R02 fossils) | none |
| XA107 | FAULT | Lifts the health limit for every mod. Nublar does not touch it | AttributesInit.java | none |
| XA108 | POOR FIT | Tame by food at low health. The lead decided another way | R03 taming, D486 | none |
| XA109 | FAULT | The feed counter does nothing: the first meal always tames | R03 trust rules | none |
| XA110 | SAME | Drops that are parts of the animal | F2.1 carcass loot tables (loot_table/carcass) | none |
| XA111 | NUBLAR BETTER | Young are random. Nublar's young inherit genes and colours | F2.22 (BL 8332) | none |
| XA112 | NUBLAR BETTER | Rare skins and biome skins. Nublar has both, from genes and the biome of the DNA | F2.4, D810, D811; pigment conditions | none |
| XA113 | POOR FIT | Any skin by name from a resource pack. Nublar's looks come from genes and skin sets that a pack can replace | F2.4 skin sets | none |
| XA114 | FAULT | Up to 8 draws of the whole model for one look. Nublar bakes one skin | J/client/renderer/bake/SkinBaker | none |
| XA115 | SAME | Eyes shine at night | GlowMasks.eyeshine, D812 | none |
| XA116 | SAME | Wounds on the skin | F2.16 | none |
| XA117 | SAME | The drawn size is the real size | Dinosaur.scaleFactor 960 | none |
| XA118 | FAULT | Animation timers go into the save. Nublar saves needs and states, no clip timer | Dinosaur.java:2056-2083 | none |
| XA119 | FAULT | Numbers in loose entity data, and a test for NaN that is never true. Nublar uses typed fields and isNaN | BodyMass.ratioOfBox:95 | none |
| XA120 | FAULT | All player settings go over the net at each change. Nublar has small payloads | J/network/NublarPayloads.java | none |
| XA121 | SAME | World data for single events | saved data of Nublar's own | none |
| XA122 | POOR FIT | The server believes the hold time of a key from the client. Nublar checks each packet | BL 121 | none |
| XA123 | POOR FIT | Own packets for the walk keys. The game sends them already | R05; vehicles use VehicleClientHooks.localHeld | none |
| XA124 | FAULT | Settings may never reach the server at login. Nublar's shared settings are a synced server file | NublarConfig SERVER_SPEC | none |
| XA125 | SAME | A slider for screen shake | D396: the game's own Distortion Effects setting (BL 6888) | none |
| XA126 | FAULT | A settings file that is never registered. Nublar registers its specs | J/config/NublarConfig.java | none |
| XA127 | FAULT | Two channels with no check of the direction | c2s and s2c packages in J/network | none |
| XA128 | FAULT | A packet can set the target of any creature | BL 121: each packet is checked for reach and right | none |
| XA129 | FAULT | Delayed actions in a list are lost at a restart. Nublar uses tick deadlines | F1.15, Dinosaur.nextRegenGameTime | none |
| XA130 | SAME | A short list of keys while riding | D1050 for vehicles (BL 10430) | R05: use the same list |
| XA131 | SAME | A hint how to hide that list | D1050 | none |
| XA132 | IMPROVE | One bar for charge or guard beside the hotbar. One small bar for the strength of the mount is enough | R05: stamina of the ridden animal | R05 note |
| XA133 | POOR FIT | A white screen. Hard on the eyes, and guns wait (D08) | F4.7 parked | none |
| XA134 | IMPROVE | A stunned animal also stops turning. The ram that ends at a wall stuns for 2 seconds; the turn must stand still too | F2.21 (BL 8177): "no step and no attack", turn not named | F2.21 note |
| XA135 | SAME | A hit in the leg slows the animal | D707 (BL 12965) | none |
| XA136 | POOR FIT | A scent drink that calls hunters. The Beta has no scent (BL 626, 6244) | Live-Bait Feeder F3.6 does this job | none |
| XA137 | POOR FIT | A thrown flash bottle | F4.7 parked (D08) | none |
| XA138 | POOR FIT | A settings screen through a server menu | loader config screens | none |
| XA139 | POOR FIT | Hide the health of the mount | R05 | none |
| XA140 | NUBLAR BETTER | A test command that forces actions, open to all players. Nublar's needs operator rights and changes only the operator's view | BL 5312, MachineCommand.java:139 | none |
| XA141 | SAME | Items in creative tabs | CreativeTabInit.java | none |
| XA142 | POOR FIT | Their items and woods | R01 has its own plants | none |
| XA143 | SAME | An effect at a moment of a clip | F2.7 hit tick, F2.10 clip events | none |
| XA144 | FAULT | Sparks made once per drawn frame, so more at a high frame rate. Nublar makes particles in ticks only | AdvancedGeneratorSmoke, ElectricFenceBlock | none (MV3 is per tick) |
| XA145 | POOR FIT | A marker "ready to tame" | R03 trust display | none |
| XA146 | SAME | The artist places effects with helper bones | F2.14 points, D348 control bones | none |
| XA147 | SAME | Dust in the colour of the ground | F2.14 dust D340 | none |
| XA148 | IMPROVE | Shared step sounds by size class. Good for small sound files | F2.15; Dinosaur.java:618 (no step sound yet) | F2.15 note |
| XA149 | SAME | Loud calls carry far | F2.15, F2.18 | none |
| XA150 | SAME | A call warns the player of a stalker | F2.18, BL 7546: no contact call in a stalk. The silence is meant | none |
| XA151 | SAME | Lag formulas for head and tail | F2.11 D403 | none |
| XA152 | SAME | Empty bones between the tail parts, so code can turn on top of the clip | D348 control bones | none |
| XA153 | POOR FIT | Models as Java files | GeckoLib geo files | none |
| XA154 | POOR FIT | A new biome through a change of the biome source. Nublar makes no biomes | R01 plants only | none |
| XA155 | FAULT | A new random object for each biome look-up. Nublar makes a few per vein only | AmberOreFeature.cavePositions | MV6 uses a plain hash |
| XA156 | FAULT | A new set at each call, forced at top priority | loader biome modifiers (BL 891) | none |
| XA157 | FAULT | One static seed for all worlds. Nublar's features have no state | FossilFeature, AmberOreFeature: stateless | none |
| XA158 | POOR FIT | Colour code that always gives white | none | none |
| XA159 | FAULT | The ground is flattened again at each load of a chunk, over players' builds | Nublar places ore only at generation | none |
| XA160 | SAME | A structure from a file with an offset | F4.1 jigsaw digsites (BL 10117) | none |
| XA161 | FAULT | About 500 static methods and client classes in shared code. Nublar uses hooks | VehicleClientHooks.java | none |
| XA162 | FAULT | Empty classes | BH.1 clean-up | none |
| XA163 | FAULT | Ground is read per frame for poses that never play | F2.9 samples 5 points per foot (D381) | none; a shared table was tried and dropped (MV7) |
| XA164 | SAME | A point beside an animal in its own directions | F2.6 parts, F2.13 reach | none |
| CB1 | POOR FIT | Splits a cave biome into regions. Nublar makes no biomes; the idea of a region from the seed goes to fossils | VeinBiomes.java | MV6 (idea only) |
| CB2 | POOR FIT | Wavy borders from noise. A nearest-centre border is enough for fossils | none | MV6 (simpler) |
| CB3 | SAME | Biomes are read at the place of the vein | VeinBiomes.groupAt | none |
| CB4 | POOR FIT | Closes lava at the world floor after a cave carve | no carving in the plan | none |
| CB5 | POOR FIT | Soft borders between painted regions | no painted regions | none |
| CB6 | POOR FIT | One floor height for all regions | no terrain shaping | none |
| CB7 | POOR FIT | Dry land stays 2 above water. Players build moats by hand | F3.2 | none |
| CB8 | SAME | The cheap test comes first | ConfigSwitchPlacement, VeinPick before any block read | none |
| CB9 | POOR FIT | One feature runs many terrain passes | no terrain shaping | none |
| CB10 | POOR FIT | One sure boss per place | no wild dinosaurs | none |
| CB11 | POOR FIT | A whole landscape from formulas | F4.1 uses jigsaw pieces | none |
| CB12 | SAME | A place turned by a hash | jigsaw pieces turn by themselves (F4.1) | none |
| CB13 | POOR FIT | Hill shape by formula | no terrain shaping | none |
| CB14 | POOR FIT | A pond in the shape of a footprint. A nice sight, but digsites come from the team builder | F4.1 structures (BL 10117) | idea for the team builder |
| CB15 | POOR FIT | Rivers that join smoothly | no terrain shaping | none |
| CB16 | POOR FIT | Round river bed | no terrain shaping | none |
| CB17 | POOR FIT | Shallow shelf at the rim of a pool | players build pools (R06) | none |
| CB18 | POOR FIT | Keeps higher ground when it carves | no carving | none |
| CB19 | POOR FIT | No single water columns at a border | no water placed | none |
| CB20 | POOR FIT | A deep sea chamber | R06 enclosures are built by players | none |
| CB21 | POOR FIT | A tunnel under water between two pools | R06; steering through a tunnel D532 | none |
| CB22 | POOR FIT | Bands of stone by height | D138: depth bands for species in place of rock layers (BL 832) | none |
| CB23 | POOR FIT | A plan for each region is kept in a limited memory. MV6 needs none: nine hashes | StructureGuard, one per vein | none |
| CB24 | SAME | Large things are looked for by coarse cells | vanilla structure sets for digsites (F4.1) | none |
| CB25 | POOR FIT | Tries 16 directions until the shape fits | jigsaw does the fit (F4.1) | none |
| CB26 | POOR FIT | Gives marks to places and takes the best | vanilla placement for digsites | none |
| CB27 | NUBLAR BETTER | Predicts where a structure will be. Nublar reads the structure starts that the game already holds | StructureGuard.of, D929 | none |
| CB28 | IMPROVE | Look a thing up once per chunk, not per block. The search for a cave wall does the opposite | AirSeek.find (reads the whole band) | MV5 |
| CB29 | SAME | Work for a column stays out of the height loop | no noise in Nublar's features | none |
| CB30 | SAME | One place decides what may be replaced | StructureGuard.stateAt, FossilBase.hostOf | none |
| CB31 | IMPROVE | Only the height range that can matter is read | AirSeek.find reads all sections of the band | MV5 |
| CB32 | POOR FIT | Air above pools | no pools placed | none |
| CB33 | POOR FIT | Closed roof over a flooded cave | no pools placed | none |
| CB34 | POOR FIT | Wall decoration by noise | no terrain shaping | none |
| CB35 | POOR FIT | Joins a made wall to rock | no terrain shaping | none |
| CB36 | POOR FIT | Clears plants from a way | no terrain shaping | none |
| CB37 | POOR FIT | Finds the floor of a cave by the longest run of air | digsites start at the surface (F4.1) | none |
| CB38 | POOR FIT | Mud on river banks | D404 mud is an effect on animals | none |
| CB39 | NUBLAR BETTER | Later features cannot harm the place, but it needs a mixin on each block write. Nublar's ore avoids structures by itself | StructureGuard, D929 | none |
| CB40 | POOR FIT | Biomes painted again after the carve | no biomes | none |
| CB41 | POOR FIT | Larger caves of another mod | none | none |
| CB42 | POOR FIT | Canyons by formula | no terrain shaping | none |
| CB43 | POOR FIT | Rolling cave floor | no terrain shaping | none |
| CB44 | SAME | Never removes ore or a block with contents | FossilBase.hostOf: only host stone is replaced | none |
| CB45 | POOR FIT | Cuts thin spikes | no terrain shaping | none |
| CB46 | POOR FIT | Needs a cave of some height | no such feature | none |
| CB47 | POOR FIT | New stone colours for an old shape | fossil hosts are stone, deepslate and sandstone | none |
| CB48 | POOR FIT | Places rock pillars | no terrain shaping | none |
| CB49 | POOR FIT | Shape of a pillar | no terrain shaping | none |
| CB50 | POOR FIT | Changes the carve test of another mod | none | none |
| CB51 | POOR FIT | Reads pieces of another mod's structure | StructureGuard reads all pieces by vanilla calls | none |
| CB52 | POOR FIT | Wider cave near a set piece | no carving | none |
| CB53 | TAKE | One centre per region, found from the seed with nothing saved. Fits rich fossil land | VeinPick.java: the same mix everywhere | MV6 |
| CB54 | POOR FIT | Size of a volcano | no volcano | none |
| CB55 | POOR FIT | Outline with tongues | no such region | none |
| CB56 | POOR FIT | Lava streams | no volcano | none |
| CB57 | POOR FIT | Lava that never climbs | no volcano | none |
| CB58 | POOR FIT | Layers of a volcano | no volcano | none |
| CB59 | SAME | Few ticks started at generation | ore blocks start no tick; written with UPDATE_CLIENTS | none |
| CB60 | POOR FIT | Takes over the placement of another mod | none | none |
| CB61 | POOR FIT | Heights of a chunk read once | FossilColumnPlacement reads one column | none |
| CB62 | POOR FIT | Ready-made waterfalls | none | none |
| CB63 | POOR FIT | Decoration of a lava field | none | none |
| CB64 | POOR FIT | Columns of basalt | none | none |
| CB65 | POOR FIT | Removes shapes of another mod | none | none |
| CB66 | SAME | One list of what counts as natural stone | FossilBase.hostOf | none |
| CB67 | SAME | A placement rule in data. Nublar has three of its own | PlacementModifierInit.java, worldgen/placement/ | none |
| CB68 | SAME | Two more such rules | StructureGuard does this per block | none |
| CB69 | SAME | Keeps structures apart | vanilla exclusion zones for digsites (F4.1) | none |
| CB70 | IMPROVE | A choice by a hash of the place, not by the shared random source, so another feature cannot move it. The cave move does this already; the species choice can | AmberOreFeature.cavePositions; VeinPick uses the vein's random | MV6 |
| CB71 | IMPROVE | Patches of flowers on loose cells: 30 % of 7 x 7 cells, radius 2 to 3. A good start for wild plants | R01 (BL 11166) | R01 note |
| CB72 | POOR FIT | Plants wait until the ground is done. The game's feature steps do this | vanilla feature steps | none |
| CB73 | POOR FIT | Fewer plants in a dry biome | no biomes | none |
| CB74 | IMPROVE | Large trees stay in the middle 6 x 6 of a chunk, so no tree is cut off and no neighbour chunk is written | R01 wood sets | R01 note |
| CB75 | SAME | Simple tall plant | R01 | none |
| CB76 | POOR FIT | Reef mounds | no such block planned | none |
| CB77 | TAKE | Asks a section first whether it holds the wanted block, then reads it | NearestBlock does it for animals; AirSeek does not | MV5 |
| CB78 | IMPROVE | A conifer in numbers: 11 to 20 high, crown 3 to 4, lowest fifth bare | R01 wood sets | R01 note |
| CB79 | POOR FIT | Rock shapes from a small table | no rocks planned | none |
| CB80 | POOR FIT | A spawn for another mod's animal | no wild spawns | none |
| CB81 | POOR FIT | Spawn weights | no wild spawns | none |
| CB82 | IMPROVE | Each region has its own life. For Nublar: its own fossils | D542 equal chance | MV6 |
| CB83 | SAME | Placed features in data | common/src/generated/resources/data/projectnublar/worldgen | none |
| CB84 | POOR FIT | Replaces files of another mod | StructureGuard needs no such change | none |
| CB85 | POOR FIT | Spawns in strange fluids | no wild spawns | none |
| CB86 | SAME | Look by the biome | D811 | none |
| CB87 | POOR FIT | Fog and light by region | no regions; the park is the player's land | none |
| CB88 | SAME | The nest takes the local blocks | F2.22 (BL 8336) | none |
| CB89 | POOR FIT | A lava of its own | none planned | none |
| CB90 | IMPROVE | A puddle that removes itself. For the spit on the ground an effect is cheaper than a block | F2.24 spit (BL 8655) | none; keep the particle way |
| CB91 | POOR FIT | Ground that cools when its boss sleeps | none | none |
| CB92 | POOR FIT | Marks lava as placed or temporary | none | none |
| CB93 | SAME | A hazard that breaks no blocks | mobGriefing rules (BL 4323) | none |
| CB94 | SAME | No holes from a stomp | F2.7 stomp hurts, breaks nothing | none |
| CB95 | POOR FIT | A hidden animal is a block that wakes. Nublar hides the real animal | F2.20 camouflage (BL 7815) | none |
| CB96 | POOR FIT | Families of coloured sweets | dyes D539 | none |
| CB97 | IMPROVE | A reed that stands in water, with a small offset by place | R01 plants | R01 note |
| CB98 | SAME | Small plants from vanilla classes | R01, D365 | none |
| CB99 | SAME | Eggs as large as the species | F1.9 egg models | none |
| CB100 | IMPROVE | A parent at the nest speeds the hatch. Nublar has a fixed wait in the Beta (D247); a nest bonus is in the backlog | BL 2986, 11722 | Unassigned backlog, note: a second roll only while a parent guards |
| CB101 | POOR FIT | Stone sets | park decoration sets are in the backlog (BL 11782) | none |
| CB102 | SAME | A horn calls your animals | Keeper Whistle D784 (BL 11450) | none |
| CB103 | POOR FIT | A horn that makes allies stronger. A park has no battle | R04 | none |
| CB104 | POOR FIT | Food with a risk | none | none |
| CB105 | POOR FIT | Bait on a stick steers a mount | R05 steers with the keys | none |
| CB106 | POOR FIT | A tool from a tail spike | no tools in the plan | none |
| CB107 | POOR FIT | A whip for one use | D08 | none |
| CB108 | POOR FIT | A thrown disc | D08 | none |
| CB109 | SAME | A shot that holds an animal | F4.5 dart gun puts it to sleep (BL 10623) | none |
| CB110 | POOR FIT | Sweets in colours | none | none |
| CB111 | POOR FIT | A helmet from a fish | none | none |
| CB112 | POOR FIT | Small animals in a bucket. Nublar's hatchlings are not that small | F4.5 cages | none |
| CB113 | SAME | Old names still load | IdAliases.java, D891 (BL 1793) | none |
| CB114 | SAME | Order in the creative tab | CreativeTabInit.java | none |
| CB115 | POOR FIT | A weapon with a battery | D08 | none |
| CB116 | SAME | A short table of whole costs is easy to read | F1.10 cost tables | none |
| CB117 | POOR FIT | Works around the order of a hit | none | none |
| CB118 | POOR FIT | Hits that irradiate | none | none |
| CB119 | POOR FIT | A part of a point is given by chance. Nublar does it for vein counts | FossilRarity.wholeAttempts | none |
| CB120 | POOR FIT | An enchantment for one sword | none | none |
| CB121 | POOR FIT | Tools that charge in the sun | power comes from generators (F3.1) | none |
| CB122 | SAME | A bar on the item for its charge | vanilla item bar; Processor filters | none |
| CB123 | POOR FIT | Enchantments for one item | none | none |
| CB124 | SAME | A slow effect for capture | F4.5 sleep dart | none |
| CB125 | POOR FIT | Potions | none planned | none |
| CB126 | POOR FIT | Potions from an animal part | none planned | none |
| CB127 | POOR FIT | An animal is an anvil | none | none |
| CB128 | POOR FIT | A spawn that brings a second animal, by loose data | no wild spawns | none |
| CB129 | POOR FIT | A boss calls insects | no bosses | none |
| CB130 | IMPROVE | Bits fly out in a ring with speeds in steps, so few bits look like many. For the shell bits of a hatch | F1.9 egg shell bits (ParticleInit EGG_SHELL_BIT) | F1.9 note, small |
| CB131 | POOR FIT | Insects protect a host | none | none |
| CB132 | POOR FIT | Animals that come back as enemies. Not the tone of the park | none | none |
| CB133 | POOR FIT | Coloured drops | none | none |
| CB134 | SAME | The rider is safe from the ground of his mount | R05 seat above water and hazard | none |
| CB135 | SAME | Prey lists as data | species diet data (F2.1), tags | none |
| CB136 | SAME | Young follow the parent | F2.22 | none |
| CB137 | SAME | An advancement given by code | F1.12, D493 | none |
| CB138 | FAULT | Finds who called by reading the call stack. Slow and breaks with each change. Not in Nublar's plan | F2.18 passes the caller | none |
| CB139 | SAME | The server checks each ride packet | BL 121, VehicleMoveCheck | none |
| CB140 | SAME | Repairs for other mods can be switched off | BH.2 | none |
| CB141 | POOR FIT | Repairs another mod's book | none | none |
| CB142 | POOR FIT | A forced pack for guide pages | Field Guide data files (BL 11057) | none |
| CB143 | SAME | Guide pages with a live animal | Field Guide pages BL 11057; tablet D727 | none |
| CB144 | POOR FIT | A rude joke on the title screen | none | none |
| CB145 | SAME | A name tag changes the look | NamedVariants in J/api/dinosaur | none |
| CB146 | SAME | List of client set-up | CommonClientClass.initClient, VehicleClientInit | none |
| CB147 | SAME | An item looks different in the hand | vanilla 26.2 item model by context | none |
| CB148 | SAME | Client-only motion stays off the server | DinoAnimator, VehicleClientState | none |
| CB149 | SAME | The legs go as far as the body goes | MovementGait.java, LegClock.java | none (MV2 does it for turns) |
| CB150 | NUBLAR BETTER | Stride numbers typed by hand. Nublar measured its clips and scales them with the size | MovementGait strides, ModelClips.followScale:170 | none |
| CB151 | SAME | The tail lags behind a turn, 8 degrees per tick, at most 50 | D403 | the tail design of the other agent |
| CB152 | TAKE | Steps and roars move water near by. Nublar promises it but has no rule for steps beside water | feature-specs "Water ripples near large animals"; F2.14 has D339 only | MV3 |
| CB153 | POOR FIT | Sparks gather before a special attack | animals warn by voice and pose (F2.21) | none |
| CB154 | SAME | Holds the last pose while a clip fades | DinoAnimator stop pose, hand-over | none |
| CB155 | IMPROVE | Swim pitch at most 35 degrees and 5 per tick; bank = twice the turn, at most 25 | F2.25, D1072: no bank found | F2.25 note |
| CB156 | POOR FIT | Poses of a flyer | R08 waits for clips (D392) | R08 note |
| CB157 | POOR FIT | Poses of a sea animal | R07 | R07 note |
| CB158 | POOR FIT | The body pulses faster when hurt. Nublar's breathing already follows effort | D338, D994 | none |
| CB159 | POOR FIT | A roll as an attack | none | none |
| CB160 | POOR FIT | Dust from a wounded body looks like stone | F2.16 wounds, blood rules | none |
| CB161 | IMPROVE | One line for a bank: turn x 0.65, at most 4 per tick and 35 in all, back at 2.5 per tick | D337 (after the Beta) | the turn pose design of the other agent |
| CB162 | POOR FIT | Models as packed text in Java | GeckoLib files | none |
| CB163 | SAME | Adds clips on top of each other by weight | GeckoLib, F2.11 layer runner | none |
| CB164 | POOR FIT | List of their clips | own clips only (D331) | none |
| CB165 | POOR FIT | List of their clips | own clips only (D331) | none |
| CB166 | POOR FIT | List of their clips | own clips only (D331) | none |
| CB167 | POOR FIT | Fields that nothing uses | none | none |
| CB168 | SAME | Seat and food point follow a bone | R05 locator, F2.14 points | none |
| CB169 | SAME | Order of the layers | DinoAnimator class comment | none |
| CB170 | IMPROVE | Drops the body by 0.8 of the largest leg height and lifts each leg by the rest. Too rough near by, right for far animals | F2.9 has full leg joints to 48 or 64 blocks (BL 5608) | none; a shared table was tried and dropped (MV7) |
| CB171 | SAME | The look is split over neck and head | F2.11 head look | none |
| CB172 | SAME | The tail lag is split over two parts | D403 | none |
| CB173 | IMPROVE | The same for four legs, with one answer kept per foot | F2.9, D381: 5 points per foot, no shared memory | none; a shared table was tried and dropped (MV7) |
| CB174 | SAME | An action fades in and out | MAIN_TRANSITION_TICKS in DinoAnimator | none |
| CB175 | POOR FIT | The walk clip as digging. It would show a walk on the spot | no digging | none |
| CB176 | SAME | Biped with a seat | R05 | none |
| CB177 | POOR FIT | Horns break off | F2.16 wounds stay on the skin | none |
| CB178 | SAME | A vehicle moves when it idles | J/client/vehicle/BodyMotion | none |
| CB179 | POOR FIT | Teeth to harvest show on the model | none | none |
| CB180 | POOR FIT | A fish as an anvil | none | none |
| CB181 | POOR FIT | Poses of a flyer with a rider | R08 (D392) | R08 note |
| CB182 | POOR FIT | A saw that spins by its own clock | none | none |
| CB183 | POOR FIT | A simple fish | live fish at a feeder are Candidates (D532) | none |
| CB184 | POOR FIT | Grazing by code: neck and head bend down. Nublar has eat clips for each species | DinoAnimator EAT; F2.13 neck reach | none |
| CB185 | POOR FIT | A creature that explodes | none | none |
| CB186 | POOR FIT | Parent rubs the egg. Needs a clip | F2.22 with present clips | none |
| CB187 | POOR FIT | Poses of a shark | R07 | none |
| CB188 | POOR FIT | A small flying insect | none | none |
| CB189 | POOR FIT | A jaw that grows for its prey | D535 swallow | none |
| CB190 | POOR FIT | A hidden pose | F2.20 camouflage | none |
| CB191 | IMPROVE | One animal moves a little faster or wider than the next. Very cheap life in a herd; the legs must keep their rate | F2.11 idle sway; IdleSway.java has its own phase, no strength per animal | F2.11 note: idle strength 0.9 to 1.1 by id |
| CB192 | IMPROVE | A small twitch now and then from the id and the time, nothing saved | F2.11 blink D745 is the same kind; no ear or tail twitch | F2.11 note |
| CB193 | IMPROVE | The eyes follow the player. Nublar has no pupil bone, but the pupil can move by one texel in the eye picture | D745: moving pupils wait | MV4 |
| CB194 | POOR FIT | A flying snake | none | none |
| CB195 | IMPROVE | Each part repeats the way of the head 4 ticks later. A good rule for long necks | D403 springs | the turn pose design of the other agent |
| CB196 | SAME | Held keys send only every few ticks | vehicle input packets (VehicleClientHooks.localHeld) | none |
| CB197 | IMPROVE | A sign that fills while the attack of the mount rests | R05 | R05 note, with XA132 |
| CB198 | SAME | A loop sound that ends itself | LoopSet.java, WorkLoops.java | none |
| CB199 | SAME | The same with a fill | R05 | none |
| CB200 | SAME | The camera distance by mount | R05 (BL 11573) | none |
| CB201 | POOR FIT | Flight keys | R08 | none |
| CB202 | POOR FIT | The boss bar for taming. The hover box shows it | F2.17, R03 | none |
| CB203 | POOR FIT | Clear view in acid | none | none |
| CB204 | SAME | Passengers drawn once, in their seats | VehicleRiders, VehicleSeats | none |
| CB205 | SAME | Only one effect may pass the particle limit | ParticleInit.java; F2.14 budgets | none |
| CB206 | POOR FIT | Curved light for a blast | none | none |
| CB207 | POOR FIT | One emitter with a strength | AdvancedGeneratorSmoke | none |
| CB208 | SAME | Sparks round a charged body | ElectricFenceBlock sparks, F3.2 | none |
| CB209 | SAME | A vanilla effect in another colour | dust puffs with a tint (DustPuffOptions) | none |
| CB210 | POOR FIT | Rings for a hearing animal | none | none |
| CB211 | SAME | A glowing part of an item | item models with a glow part (F1.4c) | none |
| CB212 | FAULT | The item keeps who holds it in a side table. Nublar's 26.2 item models get the holder from the game | F1.4c item models: class not present | none |
| CB213 | SAME | Glowing eyes | DinoGlowLayer, D812 | none |
| CB214 | POOR FIT | A flash before a blast | none | none |
| CB215 | SAME | Four steps of damage on the skin | F2.16 | none |
| CB216 | POOR FIT | A thrown item that spins | none | none |
| CB217 | SAME | Things that stick to an animal at fixed points | F2.16 stuck arrows | none |
| CB218 | SAME | Riders are drawn at the seat bone | R05 (BL 11573) | none |
| CB219 | POOR FIT | A player carried in the feet | R08; carry waits for clips (BL 11753) | none |
| CB220 | IMPROVE | The wanted food floats over the animal. The hover box shows needs only when you look at one animal | F2.17 hover box, need bands BL 4811 | F2.17 note: only for the animal looked at, no floating icons in the park |
| CB221 | POOR FIT | Eggs in the arms | no clip | none |
| CB222 | POOR FIT | A horn on the head of a player | none | none |
| CB223 | POOR FIT | Another picture for a changed animal | SkinBaker does this | none |
| CB224 | POOR FIT | Changes to another mod | none | none |
| CB225 | POOR FIT | Changes to another mod | none | none |
| CB226 | SAME | Plain renderer set-up | DinosaurRenderer.java | none |
| CB227 | SAME | A vehicle with weight in its steering | VehicleHandling, BodyMotion | none |
| CB228 | SAME | The seated player looks only so far round | VehicleRiders, RiderPose | none |
| CB229 | POOR FIT | Air inside a closed vehicle | boats are not in F4.3 (BL 10364) | none |
| CB230 | SAME | Wheels, needles and levers follow the keys | SpeedNeedleLayer, WiperStroke | none |
| CB231 | SAME | The driver sits in the seat and leans with it | RiderPose, VehicleClientHooks.body | none |
| CB232 | SAME | Camera in the seat, further out behind | VehicleView; BL 10492 | none |
| CB233 | SAME | Render types are kept, not made anew | Nublar uses the renderer's own types | none |
| CB234 | POOR FIT | A player under a flyer | R08 | none |
| CB235 | POOR FIT | Rewrites the shaders of other packs. Far too fragile | D355: no own shaders | none |
| CB236 | POOR FIT | Keeps the rewritten shaders on the disk. The way of naming by content is sound | not needed | none |
| CB237 | POOR FIT | Gives game values to shader packs | D355 | none |
| CB238 | POOR FIT | Fog under shader packs | no own fog | none |
| CB239 | SAME | Asks whether a shader pack runs, with no hard link | BH.2 (BL 11030), D1026 | none |
| CB240 | POOR FIT | Puts drawing targets back after an effect | no post effects | none |
| CB241 | POOR FIT | A hologram with its own target | no hologram planned | none |
| CB242 | POOR FIT | Cuts the hand out of the hologram | no hologram planned | none |
| CB243 | POOR FIT | Hologram with scan lines needs an own shader | D355; the Sequencer screen draws its helix in the GUI | none |
| CB244 | POOR FIT | A plain fallback for the hologram | no hologram planned | none |
| CB245 | POOR FIT | Marks a special draw | none | none |
| CB246 | SAME | Plain vanilla ways of drawing, so shader packs work | D355 (BL 85) | none |
| CB247 | SAME | A small colour strip in place of a shader | glow masks as textures (D355) | none |
| CB248 | SAME | Pictures made at run time from the present art | SkinBaker, GlowMasks | none (MV4 uses it) |
| CB249 | FAULT | An empty class | BH.1 clean-up | none |
| CB250 | POOR FIT | Repairs for a mod that changes player models | BH.2 only when a fault shows (BL 11029) | none |
| CB251 | SAME | A list of advancements | F1.12, F3.7, D493 | none |
| CB252 | SAME | One helper for advancements by code | F1.12 | none |
| CB253 | POOR FIT | Adds to the advancements of another mod | none | none |
| CB254 | SAME | A damage type in data | damage type projectnublar:electric_fence (BL 9008) | none |
| CB255 | SAME | Recipes in data | generated recipes, F3.7 (BL 9998) | none |
| CB256 | SAME | Recipes take tags | recipe rows with common tags | none |
| CB257 | SAME | Loot in data, with looting | carcass loot tables (BL 4422) | none |
| CB258 | FAULT | Empty tables hide drops that code makes. Nublar's drops are in loot tables | BL 917, loot_table/carcass | none |
| CB259 | SAME | Drops by tool | loot_table/blocks | none |
| CB260 | SAME | Tags that packs can extend | TagInit.java, fossil_group tags (BL 853) | none |
| CB261 | SAME | Each sound has a subtitle. Seven T. rex sounds in Nublar still have plain text such as "t.rex roar"; the fix is planned | sounds.json; D352 (BL 7119) | F2.15 as planned |
| CB262 | SAME | Block states and models are generated | ModModelProvider | none |

## Tally

| Verdict | XA | CB | Sum |
|---|---|---|---|
| TAKE | 1 | 3 | 4 |
| IMPROVE | 16 | 21 | 37 |
| SAME | 49 | 83 | 132 |
| NUBLAR BETTER | 15 | 3 | 18 |
| POOR FIT | 36 | 148 | 184 |
| FAULT | 47 | 4 | 51 |
| **All** | **164** | **262** | **426** |

## Faults found in Nublar

Read in the code, not seen in a running game. The numbers are calculated from the species data and the clip lengths.

| # | Where | What the player sees | Cause | Fix |
|---|---|---|---|---|
| 1 | `J/entity/dinosaur/animation/DinoAnimator.java:491` (`stepRate`), `:129` | A Tyrannosaurus or Brachiosaurus that turns on the spot skates: its body goes round about 137 (Tyrannosaurus) or 200 degrees (Brachiosaurus) in one cycle of its legs. The legs march at full pace while the turn only starts or ends | The pace is 0.75 of the walk for every turn. It does not look at how fast the body turns | MV2 |
| 2 | `J/api/dinosaur/MassRules.java:271`, `J/entity/dinosaur/ai/behavior/social/TurnEasing.java:52` | A 20 tonne animal is in its full turn after a quarter of a second, and flips from a left turn to a right turn between two ticks | The build-up is a fifth of the top turn for every species, as D965 decided (so a change is a lead decision), and a rate the other way counts as 0 | MV1 |
| 3 | `J/entity/dinosaur/ai/behavior/social/TurnGate.java:66` | A Brachiosaurus that turns half round while it walks its smallest curve needs about 150 ticks, and after 85 its turn counts as one with no end, although it goes on as it must | The limit is 85 ticks for all. On the spot at the lowest Agility a half turn takes about 113, but there the shortest stuck window (40 ticks) hides the fault | MV1, `turnLimitTicks` |
| 4 | `J/entity/dinosaur/ai/behavior/social/TurnGate.java:357` | In a forest or a lane a large animal stops at each small bend above 15 degrees and starts again | One angle for "stop" and for "go on" | MV8 |
| 5 | `J/worldgen/AirSeek.java:59` | More work for each new chunk with a vein that seeks a cave, so slower world generation. The size of the effect is not measured | It reads the whole chunk and depth band, 12,000 to 17,000 positions for the two largest bands, also in sections with no air | MV5 |
| 6 | Plan, F2.14 | The feature spec promises ripples near large animals, and the art list has the sprite, but no rule in F2.14 makes them for steps beside water | Gap in the plan | MV3 |

**Already known and planned, so no new work:** the legs step forward while an animal walks backward (F2.10, D753, `BL 5818`), and seven Tyrannosaurus sounds have a plain text as subtitle (`sounds.json`, F2.15, D352, `BL 7119`).

**Looked for and not found in Nublar:** easing by drawn frames, entity searches while drawing, particles made per drawn frame, synced countdowns, settings that only one side knows, hit boxes placed by a client.
