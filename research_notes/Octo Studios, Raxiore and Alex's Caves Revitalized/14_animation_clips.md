# Animation clips: every clip of the studied mods, measured

Scope: 171 Re:Animal clips (37 files), 309 Raxiores clips (31 keyframe classes and one GeckoLib file), 108 Alex's Caves Revitalized clips (baked into 19 model classes) and 130 SAURAMAX rig clips. 263 clips of Nublar's nine animation files were put through the same script, only to have the same numbers beside them. No clip was skipped. Relics, OctoLib, Perception and Immersive UI have no creature clips.

Method: each clip is sampled 40 times per second (keyframes with linear and Catmull-Rom curves, Molang maths evaluated). SAURAMAX stores one matrix per bone and tick, so its angles are turns against the first frame. Nothing was judged by eye and nothing was run in the game.

**Columns.** Ranges are the largest swing of one bone in that body area, in degrees. *Top speed* is the fastest bone in degrees per second. *Fastest at* is the moment when head, neck and body together move fastest: for an attack this is close to the strike. *Seam* is the largest jump between the last and the first frame; it only matters when the clip loops.

## What the clips show

| # | Finding | Numbers | Where |
|---|---|---|---|
| AN1 | A big theropod's tail moves as a wave from the hip to the tip. Each segment starts later and swings wider than the one before | Raxiores Tyrannosaurus walk, sideways: 13, 19, 33, 52 degrees over four segments; each lags 25 to 103 degrees of the stride. Alioramus walk: 14, 14, 20, 32 degrees with an even 45 degree lag. Giganotosaurus: 17, 10, 13, 25 | `tyranno_basic`, `alio_basic`, `giganoto_basic` walk |
| AN2 | The tail swings sideways once per stride and up and down twice per stride | Sideways is harmonic 1, vertical harmonic 2, in all eight Raxiores theropod walks and runs and in the Re:Animal ostrich | same clips |
| AN3 | Nublar's own walk clips hold the tail almost still sideways: Tyrannosaurus and Velociraptor 1 to 2 degrees, Triceratops none, Dilophosaurus 5 to 9, Gallimimus 10 to 14, Brachiosaurus 14 to 54 | Measured with the same script. A code layer can add the wave with no new clip | Nublar `move.walk` |
| AN4 | Turning is a set of still poses, not clips. Each pose holds one part of the turn (chest, neck, each tail segment, lean) and is mixed in by how far the animal turns | 12 to 13 delayed values per animal drive about 12 poses. Lean into a running turn: 9 degrees (Giganotosaurus), 11 (Triceratops), 17 to 22 (Alioramus); walking turn 5 degrees | `*_motions` classes; `Modeltyranno.java:437-487` |
| AN5 | A turning tail also rolls, so it droops outward instead of swinging flat like a door | Roll per segment 40, 40, 30, 20 for a yaw of 180 (Tyrannosaurus); Triceratops 18.7, 32, 16.3 for 20, 65, 90 | `tyranno_motions` tail_1 to tail_4; `trike_motions` tail_1 |
| AN6 | Looking up or down is shared by the whole body: hips tilt, tail counters, neck and head do the rest | Tyrannosaurus up: body -7.5, chest -5, neck +5, upper neck -35, head -20. Down: body 7.5, tail -10, chest 7.5, neck 20, head 45 | `tyranno_motions` neck_up, neck_down |
| AN7 | Large animals turn on the spot with a stepping loop, one per side | Tyrannosaurus 1.75 s, Giganotosaurus 1.5 s, Triceratops 1.5 s, Brachiosaurus 2.0 s, Spinosaurus 1.0 s, Alioramus 0.5 s; leg swing 31 to 67 degrees | `place_turn_*` |
| AN8 | Two animals that fight keep facing each other and step in four directions with four extra leg clips laid over one stance clip | Tyrannosaurus fight steps 2.5 s with 10 to 16 bones; Triceratops 2.0 s with 12 bones | `tyranno_fight`, `trike_fight` |
| AN9 | Attack clips strike early and recover long | Fastest moment at 5 to 38 % of the clip in 23 of 32 Raxiores attacks and at 40 to 67 % in 8 more: big bite 0.5 s of 1.5 s, Giganotosaurus bite 1.25 s of 3.5 s, Triceratops head swing 0.28 s of 1.0 s, Alioramus bite 0.08 to 0.1 s. Nublar's attacks peak at 24 to 88 % | table below |
| AN10 | A small attack uses few bones, a heavy one uses all | Alioramus weak bite 5 bones and 35 degrees of head swing; strong bite 9 bones and 83 degrees. Tyrannosaurus bite 13 bones; charge release 31 bones | `alio_basic`, `tyranno_basic` |
| AN11 | The same animal has a normal and an injured walk and idle, chosen by the injury | Spinosaurus walk 2.05 s, broken-leg walk 2.0 s: one foot swings 88 degrees against 47, and the head dips 63 against 7 | SAURAMAX `walk_broken`, `idle_broken` |
| AN12 | Idles are nearly still, with one or two short extra idles on top | Spinosaurus idle 4 s: body 2, head 4, arms 10 degrees. Ankylosaurus has one 21.6 s idle, so a repeat is hard to notice | SAURAMAX idles |
| AN13 | Bones at rest are left out, and joints that only copy a neighbour are not keyed | Raxiores walk 20 to 45 bones; SAURAMAX writes all 18 rig parts each tick (37,184 matrix writes over all clips) | tables below |
| AN14 | Young animals get their own shorter clips, not a scaled copy | Crocodile walk 1.25 s adult, 0.6 s baby; giraffe 1.75 and 1.15 s; capybara 1.0 and 0.8 s; but kiwi, penguin and pigeon babies are slower than adults (1.0 against 0.75 s) | Re:Animal |
| AN15 | Breathing, swimming and tail motion are written as sine formulas instead of keys, so they are small files and never show a seam | 14 of 171 Re:Animal clips and the Raxiores GeckoLib walk and run use them; every looping Re:Animal clip but one (toucan `eat`, 130 degrees) closes within 0.1 degree | Re:Animal crocodile, seal, ostrich |
| AN16 | Entering water is a pose laid over a swim loop, so one swim clip serves idle and fast swimming | Crocodile `land_pose`, `swim_pose`, `swim` 1.6 s, `dash_swim` 0.6 s | Re:Animal crocodile |
| AN17 | Baked clips with a key on every frame cost memory, not quality | ACR keeps 60 keys per second as text in classes: up to 6,162 keys per clip, 3.5 MB of model source for 19 creatures; playback searches the nearest key once per bone | ACR `*GeneratedModel` |

**Faults seen in the clips, not to copy.** `tyrannosaurus.animation.json` (Raxiores) holds two key values that are only a minus sign, which a strict reader refuses. Looping clips with a jump of more than 5 degrees where they repeat: Raxiores `trike_fight` step right (7) and `spino_more` turns on the spot (10); ACR Quakeosaurus `Catch` (22), Caveotaurus `Rev_Up` (40), Chimaerad `Run` (55) and Sunkocanthus `Land` (147). ACR leaves empty clips in place (Trekjara `IdleSound` and `preen` have no keys).


## Re:Animal: all clips


**ball**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |

**butterfly**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| walk | 0.6 | loop | 5 | 17 |  |  |  |  | 40.0 |  |  |  | 133 |  | 0.0 |
| fly | 1 | loop | 7 | 168 |  |  | 3.0 |  | 9.5 |  | 112.5 |  | 1659 | 0.25 | 0.0 |

**butterfly_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.butterfly_baby.idle | 0 | loop | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| animation.butterfly_baby.walk | 0.6 | loop | 5 | 17 |  |  |  |  | 40.0 |  |  |  | 133 |  | 0.0 |
| animation.butterfly_baby.fly | 1 | loop | 7 | 168 |  |  | 3.0 |  | 9.5 |  | 112.5 |  | 1659 | 0.25 | 0.0 |

**capybara_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| idle_sit | 1 | loop | 6 | 24 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| walk | 1 | loop | 6 | 212 | 6.2 |  | 5.0 |  | 72.5 |  |  |  | 394 | 0.12 | 0.0 |
| sitting | 0.5 | hold | 6 | 125 | 25.0 |  | 32.5 |  | 55.5 |  |  |  | 208 | 0.25 | 55.47 |
| getting_up | 0.5 | hold | 6 | 127 | 25.0 |  | 32.5 |  | 55.5 |  |  |  | 208 | 0.23 | 55.47 |

**capybara_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.capybara_baby.idle | 2.4 | loop | 1 | 10 | 4.0 |  |  |  |  |  |  |  | 3 | 2.1 | 0.0 |
| animation.capybara_baby.idle_sit | 1.5 | loop | 6 | 13 | 1.5 |  |  |  |  |  |  |  | 2 | 0.45 | 0.0 |
| animation.capybara_baby.walk | 0.8 | loop | 6 | 90 | 2.4 |  | 4.1 |  | 61.6 |  |  |  | 353 | 0.45 | 0.0 |
| animation.capybara_baby.sitting | 0.5 | hold | 6 | 55 | 20.0 |  | 25.0 |  | 45.0 |  |  |  | 126 | 0.25 | 45.0 |
| animation.capybara_baby.getting_up | 0.5 | hold | 6 | 55 | 20.0 |  | 25.0 |  | 45.0 |  |  |  | 126 | 0.25 | 45.0 |

**crocodile**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 4 | loop | 6 | 9 |  |  |  | 2.5 |  |  |  |  | 2 |  | 0.0 |
| walk | 1.25 | loop | 10 | 17 | 3.0 |  | 3.0 | 12.0 | 56.0 |  |  |  | 141 | 0.62 | 0.0 |
| swim | 1.6 | loop | 6 | 8 | 4.0 |  | 4.0 | 30.0 |  |  |  |  | 59 | 0.8 | 0.0 |
| swim_idle | 4 | loop | 6 | 9 |  |  |  | 4.0 |  |  |  |  | 3 |  | 0.0 |
| land_pose | 0 | loop | 4 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| swim_pose | 0 | loop | 4 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| bite | 1.0 | once | 3 | 23 | 10.6 |  |  |  |  |  |  | 30.0 | 144 | 0.25 | 0.0 |
| spinn | 1.583 | once | 7 | 39 |  |  | 360.0 | 13.8 | 20.9 |  |  |  | 508 | 1.01 | 0.0 |
| ambush | 4 | loop | 6 | 9 |  |  |  | 4.0 |  |  |  |  | 3 |  | 0.0 |
| bask | 4 | loop | 10 | 17 |  |  |  | 3.0 |  |  |  |  | 2 |  | 0.0 |
| hold | 0 | hold | 3 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| dash_land | 0.5 | loop | 10 | 16 | 3.0 |  | 3.0 | 18.0 | 64.0 |  |  |  | 396 | 0.25 | 0.0 |
| dash_swim | 0.6 | loop | 6 | 7 | 4.0 |  | 4.0 | 42.0 |  |  |  |  | 217 | 0.27 | 0.0 |

**crocodile_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.crocodile_baby.idle | 3 | loop | 2 | 2 |  |  |  | 6.0 |  |  |  |  | 6 |  | 0.0 |
| animation.crocodile_baby.walk | 0.6 | loop | 7 | 12 | 4.0 |  | 4.0 | 16.0 | 64.0 |  |  |  | 331 | 0.27 | 0.0 |
| animation.crocodile_baby.swim | 1.2 | loop | 7 | 7 | 10.0 |  | 10.0 | 56.0 | 16.0 |  |  |  | 146 | 1.17 | 0.0 |
| animation.crocodile_baby.swim_idle | 3 | loop | 6 | 6 |  |  |  | 12.0 |  |  |  |  | 13 |  | 0.0 |
| animation.crocodile_baby.bite | 1 | once | 3 | 12 | 15.0 |  |  |  |  |  |  | 30.0 | 260 | 0.25 | 0.0 |

**dragonfly**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| walk | 0.6 | loop | 3 | 15 |  |  |  |  | 40.0 |  |  |  | 133 |  | 0.0 |
| fly | 1 | loop | 8 | 184 |  |  |  |  | 9.5 |  | 67.5 |  | 883 |  | 0.0 |

**giraffe**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| grazing | 2.0 | once | 14 | 56 | 47.5 | 100.0 | 17.5 | 10.0 | 37.3 |  |  |  | 65 | 1.3 | 100.0 |
| getting_up | 1.6 | once | 14 | 50 | 47.5 | 100.0 | 17.5 | 10.0 | 37.3 |  |  |  | 83 | 1.12 | 100.0 |
| idle_graze | 5.5 | once | 10 | 214 | 21.9 | 30.2 |  |  |  |  |  |  | 113 | 1.73 | 0.0 |
| walk | 1.75 | loop | 11 | 292 |  | 4.0 | 2.5 | 14.5 | 50.7 | 27.7 |  |  | 131 | 0.05 | 0.0 |
| kick_front_left | 1.1 | once | 5 | 28 | 4.0 | 6.0 | 4.0 |  | 55.0 | 100.0 |  |  | 667 | 0.12 | 0.0 |
| kick_front_right | 1.1 | once | 5 | 28 | 4.0 | 6.0 | 4.0 |  | 55.0 | 100.0 |  |  | 667 | 0.12 | 0.0 |
| kick_rear_left | 1.1 | once | 5 | 28 | 8.0 | 10.0 | 5.0 |  | 95.0 | 80.0 |  |  | 633 | 0.12 | 0.0 |
| kick_rear_right | 1.1 | once | 5 | 28 | 8.0 | 10.0 | 5.0 |  | 95.0 | 80.0 |  |  | 633 | 0.12 | 0.0 |

**giraffe_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.giraffe_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.giraffe_baby.walk | 1.15 | loop | 11 | 376 |  | 4.0 | 2.5 | 14.5 | 50.8 | 27.8 |  |  | 198 | 0.02 | 0.0 |
| animation.giraffe_baby.grazing | 2.0 | once | 13 | 55 | 47.5 | 94.7 | 17.5 | 10.0 | 37.3 |  |  |  | 61 | 1.3 | 94.7 |
| animation.giraffe_baby.idle_graze | 5.5 | once | 9 | 198 | 21.9 | 32.4 |  |  |  |  |  |  | 107 | 5.2 | 0.0 |
| animation.giraffe_baby.getting_up | 1.6 | once | 13 | 47 | 47.5 | 94.7 | 17.5 | 10.0 | 37.3 |  |  |  | 79 | 1.12 | 94.7 |

**glow_stick**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.glow_stick.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |

**hedgehog_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 0.75 | loop | 8 | 215 | 10.0 |  | 5.0 |  | 72.5 |  |  |  | 481 | 0.1 | 0.0 |
| idle | 0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| dig | 4 | once | 8 | 75 | 20.0 |  | 12.0 |  | 65.0 |  |  |  | 350 | 3.75 | 0.0 |
| roll | 1.167 | once | 8 | 208 |  |  | 27.4 |  | 17.5 |  |  |  | 160 | 0.36 | 25.0 |
| scared | 0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| unroll | 1.167 | once | 8 | 223 |  |  | 27.4 |  | 17.5 |  |  |  | 160 | 0.53 | 25.0 |

**hedgehog_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.hedgehog_baby.idle | 0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| animation.hedgehog_baby.walk | 0.6 | loop | 7 | 100 |  |  | 3.9 |  | 58.0 |  |  |  | 318 | 0.32 | 0.0 |
| animation.hedgehog_baby.dig | 4 | once | 7 | 79 |  |  | 12.0 |  | 65.0 |  |  |  | 350 | 3.75 | 0.0 |
| animation.hedgehog_baby.roll | 1.167 | once | 7 | 132 |  |  | 27.4 |  | 17.5 |  |  |  | 160 | 0.36 | 25.0 |
| animation.hedgehog_baby.scared | 0 | loop | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| animation.hedgehog_baby.unroll | 1.167 | once | 7 | 138 |  |  | 27.4 |  | 17.5 |  |  |  | 160 | 0.53 | 25.0 |

**hippopotamus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 8 | 15 |  |  |  |  |  |  |  |  |  |  |  |
| idle_lay | 0 | loop | 6 | 11 |  |  |  |  |  |  |  |  |  |  |  |
| laying | 0.75 | once | 7 | 126 | 10.0 |  |  |  | 82.6 |  |  |  | 263 | 0.12 | 82.57 |
| getting_up | 0.75 | once | 7 | 126 | 10.0 |  |  |  | 82.6 |  |  |  | 263 | 0.38 | 82.57 |
| attack_1 | 0.583 | once | 8 | 90 | 45.7 |  | 7.3 |  | 12.4 |  |  | 74.3 | 1431 | 0.36 | 0.0 |
| attack_2 | 0.583 | once | 8 | 90 | 45.7 |  | 7.3 |  | 12.4 |  |  | 74.3 | 1431 | 0.36 | 0.0 |
| walk | 1.5 | loop | 6 | 192 | 6.2 |  | 5.0 |  | 72.5 |  |  |  | 394 | 0.12 | 0.0 |

**hippopotamus_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.hippopotamus_baby.idle | 0 | loop | 6 | 12 |  |  |  |  |  |  |  |  |  |  |  |
| animation.hippopotamus_baby.idle_lay | 0 | loop | 6 | 11 |  |  |  |  |  |  |  |  |  |  |  |
| animation.hippopotamus_baby.laying | 0.75 | once | 6 | 124 | 10.0 |  |  |  | 82.6 |  |  |  | 263 | 0.12 | 82.57 |
| animation.hippopotamus_baby.getting_up | 0.75 | once | 6 | 124 | 10.0 |  |  |  | 82.6 |  |  |  | 263 | 0.38 | 82.57 |
| animation.hippopotamus_baby.walk | 1.5 | loop | 6 | 192 | 6.2 |  | 5.0 |  | 72.5 |  |  |  | 394 | 0.12 | 0.0 |

**jellyfish_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 2 | loop | 9 | 63 |  |  |  |  |  |  |  |  | 4 |  | 0.0 |
| swim | 2 | loop | 11 | 163 |  |  |  |  |  |  |  |  | 58 |  | 0.0 |
| land | 4 | loop | 12 | 21 |  |  |  |  |  |  |  |  | 1 |  | 0.0 |

**jellyfish_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.jellyfish_baby.idle | 2 | loop | 5 | 35 |  |  |  |  |  |  |  |  | 4 |  | 0.0 |
| animation.jellyfish_baby.swim | 2 | loop | 7 | 119 |  |  |  |  |  |  |  |  | 58 |  | 0.0 |
| animation.jellyfish_baby.land | 4 | loop | 8 | 13 |  |  |  |  |  |  |  |  | 1 |  | 0.0 |

**kiwi_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 0.75 | loop | 4 | 110 | 7.4 |  | 14.8 |  | 72.5 |  |  |  | 481 | 0.05 | 0.0 |
| kick | 0.8 | once | 4 | 63 | 27.0 |  | 32.2 |  | 100.4 |  |  |  | 586 | 0.15 | 0.0 |
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |

**kiwi_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.kiwi_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.kiwi_baby.walk | 1 | loop | 3 | 76 |  |  | 6.0 |  | 77.5 |  |  |  | 318 | 0.2 | 0.0 |

**meerkat_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| walk | 1 | loop | 8 | 279 | 7.0 |  | 5.0 | 30.0 | 72.8 |  |  |  | 427 | 0.62 | 0.0 |
| ascend | 0.5 | hold | 8 | 141 | 60.0 |  | 80.0 | 100.0 | 80.0 |  |  |  | 309 | 0.23 | 100.0 |
| standing | 0 | hold | 8 | 15 |  |  |  |  |  |  |  |  |  |  |  |
| descend | 0.5 | hold | 8 | 141 | 60.0 |  | 80.0 | 100.0 | 80.0 |  |  |  | 309 | 0.25 | 100.0 |

**meerkat_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.meerkat_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.meerkat_baby.walk | 1 | loop | 8 | 268 | 4.8 |  | 5.0 | 10.0 | 72.8 |  |  |  | 427 | 0.88 | 0.0 |
| animation.meerkat_baby.ascend | 0.5 | hold | 8 | 159 | 60.0 |  | 80.0 | 87.5 | 80.0 |  |  |  | 249 | 0.23 | 87.5 |
| animation.meerkat_baby.standing | 0 | hold | 8 | 14 |  |  |  |  |  |  |  |  |  |  |  |
| animation.meerkat_baby.descend | 0.5 | hold | 8 | 159 | 60.0 |  | 80.0 | 87.5 | 80.0 |  |  |  | 249 | 0.25 | 87.5 |

**ostrich**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 1 | loop | 8 | 203 | 7.5 | 2.5 | 5.0 | 20.3 | 43.9 | 47.0 |  |  | 260 | 0.62 | 0.0 |
| run | 0.5 | loop | 11 | 138 | 10.0 | 2.5 | 5.0 | 33.8 | 83.0 | 60.6 | 6.0 |  | 1112 | 0.05 | 0.0 |
| kick_right | 0.6 | once | 9 | 53 | 10.0 | 10.0 | 10.0 |  | 100.0 | 110.0 | 30.0 |  | 1000 | 0.0 | 0.0 |
| kick_left | 0.6 | once | 9 | 53 | 10.0 | 10.0 | 10.0 |  | 100.0 | 110.0 | 30.0 |  | 1000 | 0.0 | 0.0 |
| courtship | 5 | once | 13 | 237 | 15.6 | 32.8 | 8.0 | 14.4 | 37.1 | 86.4 | 78.0 |  | 159 | 3.7 | 0.0 |
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| sitting | 0.5 | once | 8 | 45 |  | 4.0 | 1.5 |  | 72.7 | 141.1 |  |  | 518 | 0.28 | 141.12 |
| idle_sit | 1 | loop | 8 | 9 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| getting_up | 0.5 | once | 8 | 45 |  | 4.0 | 1.5 |  | 72.7 | 141.1 |  |  | 518 | 0.28 | 141.12 |

**ostrich_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.ostrich_baby.walk | 1 | loop | 8 | 203 | 7.5 | 2.5 | 5.0 | 20.3 | 43.9 | 47.0 |  |  | 260 | 0.62 | 0.0 |
| animation.ostrich_baby.run | 0.5 | loop | 10 | 137 | 10.0 | 2.5 | 5.0 | 33.8 | 83.0 | 60.6 | 6.0 |  | 1112 | 0.05 | 0.0 |
| animation.ostrich_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.ostrich_baby.sitting | 0.5 | once | 8 | 45 |  | 4.0 | 1.5 |  | 72.7 | 141.1 |  |  | 518 | 0.28 | 141.12 |
| animation.ostrich_baby.idle_sit | 1 | loop | 8 | 9 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| animation.ostrich_baby.getting_up | 0.5 | once | 8 | 45 |  | 4.0 | 1.5 |  | 72.7 | 141.1 |  |  | 518 | 0.28 | 141.12 |

**penguin_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 0.75 | loop | 4 | 128 | 15.5 |  | 10.0 |  | 72.5 |  |  |  | 481 | 0.0 | 0.0 |
| slide | 0 | loop | 8 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| dive | 0 | loop | 8 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| swim | 0.5 | loop | 8 | 25 |  |  |  |  |  |  | 73.0 |  | 448 |  | 0.0 |
| swim_idle | 0 | loop | 8 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| idle | 0 | loop | 6 | 12 |  |  |  |  |  |  |  |  |  |  |  |

**penguin_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.penguin_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.penguin_baby.walk | 1 | loop | 3 | 76 |  |  | 6.0 |  | 77.5 |  |  |  | 318 | 0.2 | 0.0 |
| animation.penguin_baby.slide | 0 | loop | 1 | 2 |  |  |  |  |  |  |  |  |  |  |  |

**pigeon_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fly | 1 | loop | 6 | 189 | 5.0 |  | 4.5 |  | 15.0 |  | 142.1 |  | 1900 | 0.62 | 0.0 |
| peck | 3 | once | 2 | 50 | 35.0 |  | 50.3 |  |  |  |  |  | 614 | 1.3 | 0.0 |
| idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| walk | 0.75 | loop | 4 | 110 | 7.4 |  | 8.9 |  | 72.5 |  |  |  | 481 | 0.05 | 0.0 |

**pigeon_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.pigeon_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.pigeon_baby.walk | 1 | loop | 3 | 76 |  |  | 6.0 |  | 77.5 |  |  |  | 318 | 0.2 | 0.0 |
| animation.pigeon_baby.peck | 3 | loop | 3 | 76 |  |  | 51.8 |  | 51.8 |  |  |  | 300 | 1.8 | 0.0 |

**red_panda_adult**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.red_panda.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.red_panda.walk | 1 | loop | 8 | 268 | 4.8 |  | 5.0 | 10.0 | 72.8 |  |  |  | 427 | 0.88 | 0.0 |
| animation.red_panda.ascend | 0.5 | hold | 8 | 113 | 60.0 |  | 80.0 | 85.0 | 80.0 |  |  |  | 360 | 0.25 | 85.0 |
| animation.red_panda.standing | 0 | hold | 8 | 11 |  |  |  |  |  |  |  |  |  |  |  |
| animation.red_panda.descend | 0.5 | hold | 8 | 113 | 60.0 |  | 80.0 | 85.0 | 80.0 |  |  |  | 421 | 0.25 | 85.0 |

**red_panda_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.red_panda_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.red_panda_baby.walk | 1 | loop | 8 | 268 | 4.8 |  | 5.0 | 10.0 | 72.8 |  |  |  | 427 | 0.88 | 0.0 |
| animation.red_panda_baby.ascend | 0.5 | hold | 8 | 155 | 60.0 |  | 80.0 | 87.5 | 80.0 |  |  |  | 369 | 0.23 | 87.5 |
| animation.red_panda_baby.standing | 0 | hold | 8 | 14 |  |  |  |  |  |  |  |  |  |  |  |
| animation.red_panda_baby.descend | 0.5 | hold | 8 | 155 | 60.0 |  | 80.0 | 87.5 | 80.0 |  |  |  | 369 | 0.25 | 87.5 |

**sea_urchin**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.sea_urchin.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.sea_urchin.wobbling | 0.75 | loop | 6 | 96 |  |  |  |  |  |  |  |  | 58 |  | 0.0 |

**seal**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 0 | loop | 6 | 12 |  |  |  |  |  |  |  |  |  |  |  |
| walk | 0.5 | loop | 6 | 124 | 10.0 |  | 20.0 | 5.0 |  |  | 27.5 |  | 222 | 0.3 | 0.0 |
| swim | 1.6 | loop | 8 | 153 | 4.0 |  | 11.8 | 19.9 |  |  | 16.0 |  | 39 | 0.8 | 0.0 |
| swim_idle | 2.4 | loop | 8 | 153 | 3.0 |  | 3.9 | 6.0 |  |  | 8.0 |  | 10 | 1.3 | 0.0 |
| lay_slap | 0.75 | loop | 6 | 65 |  |  |  |  |  |  | 27.5 |  | 331 |  | 0.0 |
| lay | 4.125 | loop | 6 | 11 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| laying | 0.667 | once | 6 | 104 | 36.6 |  | 80.7 | 4.8 |  |  | 156.7 |  | 489 | 0.18 | 156.66 |
| getting_up | 0.667 | once | 6 | 104 | 36.6 |  | 80.7 | 4.8 |  |  | 156.7 |  | 489 | 0.31 | 156.66 |

**seal_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.seal_baby.idle | 0 | loop | 6 | 12 |  |  |  |  |  |  |  |  |  |  |  |
| animation.seal_baby.walk | 0.5 | loop | 6 | 124 | 10.0 |  | 20.0 | 5.0 |  |  | 27.5 |  | 222 | 0.3 | 0.0 |
| animation.seal_baby.swim | 1.6 | loop | 8 | 153 | 4.0 |  | 11.8 | 19.9 |  |  | 16.0 |  | 39 | 0.8 | 0.0 |
| animation.seal_baby.swim_idle | 2.4 | loop | 8 | 153 | 3.0 |  | 3.9 | 6.0 |  |  | 8.0 |  | 10 | 1.3 | 0.0 |
| animation.seal_baby.lay_slap | 0.75 | loop | 6 | 65 |  |  |  |  |  |  | 27.5 |  | 331 |  | 0.0 |
| animation.seal_baby.lay | 4.125 | loop | 6 | 11 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| animation.seal_baby.laying | 0.667 | once | 6 | 104 | 36.6 |  | 80.7 | 4.8 |  |  | 156.7 |  | 489 | 0.18 | 156.66 |
| animation.seal_baby.getting_up | 0.667 | once | 6 | 104 | 36.6 |  | 80.7 | 4.8 |  |  | 156.7 |  | 489 | 0.31 | 156.66 |

**starfish**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 4 | loop | 6 | 57 |  |  |  |  | 3.0 |  |  |  | 3 |  | 0.0 |

**toucan**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.toucan_adult.fly | 1 | loop | 7 | 165 | 7.5 |  | 4.5 | 7.7 | 15.0 |  | 142.1 |  | 891 | 0.62 | 0.0 |
| animation.toucan_adult.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.toucan_adult.eat | 1.25 | loop | 8 | 144 | 61.0 |  | 5.0 | 8.3 | 5.2 |  |  |  | 516 | 0.38 | 130.0 |
| animation.toucan_adult.walk | 1 | loop | 5 | 148 | 5.6 |  | 7.0 | 10.2 | 72.5 |  |  |  | 283 | 0.5 | 0.0 |

**toucan_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.toucan_baby.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| animation.toucan_baby.walk | 1 | loop | 3 | 76 |  |  | 6.0 |  | 77.5 |  |  |  | 318 | 0.2 | 0.0 |

**vulture**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 0.75 | loop | 5 | 129 | 4.9 |  | 8.9 |  | 72.5 |  |  |  | 481 | 0.0 | 0.0 |
| fly | 1 | loop | 6 | 137 | 5.0 |  | 4.5 |  | 15.0 |  | 114.0 |  | 704 | 0.62 | 0.0 |
| gliding | 2 | loop | 7 | 165 | 2.5 |  |  |  | 5.0 |  | 95.1 |  | 587 | 0.58 | 0.0 |
| idle | 0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |

**vulture_baby**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.vulture_baby.walk | 0.75 | loop | 5 | 129 | 4.9 |  | 8.9 |  | 72.5 |  |  |  | 481 | 0.0 | 0.0 |
| animation.vulture_baby.flutter | 1 | loop | 6 | 135 | 2.5 |  | 2.2 |  | 7.5 |  | 57.0 |  | 352 | 0.62 | 0.0 |
| animation.vulture_baby.idle | 0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |

## Raxiores Of Raxiore: all clips

Clips of length 0 are the still poses of AN4 to AN6.


**tyrannosaurus(geckolib)**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| pozing1 | 0 | loop | 23 | 27 |  |  |  |  |  |  |  |  |  |  |  |
| pozing2 | 0 | loop | 22 | 25 |  |  |  |  |  |  |  |  |  |  |  |
| pozing4 | 0 | loop | 33 | 35 |  |  |  |  |  |  |  |  |  |  |  |
| pozing5 | 0 | loop | 23 | 25 |  |  |  |  |  |  |  |  |  |  |  |
| run | 1 | loop | 30 | 111 | 10.0 | 10.0 | 39.9 | 50.0 | 65.6 | 71.3 | 20.0 | 1.0 | 330 | 0.65 | 0.0 |
| bite | 3.042 | once | 33 | 177 | 78.4 | 62.8 | 23.1 | 109.0 | 35.1 | 54.2 | 65.8 | 76.0 | 457 | 0.68 | 11.27 |
| idle_poze | 0 | loop | 31 | 31 |  |  |  |  |  |  |  |  |  |  |  |
| stomping | 1.5 | once | 33 | 200 | 47.3 | 31.7 | 40.0 | 67.0 | 51.6 | 92.5 |  | 29.8 | 725 | 1.0 | 0.0 |
| sit | 1.083 | hold | 35 | 82 | 7.3 | 34.5 | 42.5 | 84.7 | 40.0 | 44.8 | 15.0 |  | 136 | 0.63 | 84.66 |
| tail_swing | 2 | once | 32 | 106 | 33.0 | 25.0 | 46.9 | 97.5 | 40.6 | 19.1 | 54.3 | 7.5 | 260 | 0.75 | 0.0 |
| eat | 4.417 | once | 36 | 198 | 72.2 | 59.4 | 37.1 | 67.9 | 31.3 | 53.6 |  | 62.0 | 255 | 1.61 | 0.0 |
| tail_hit | 3 | once | 33 | 340 | 22.0 | 60.9 | 360.0 | 122.5 | 54.3 | 87.6 |  | 17.5 | 1342 | 0.83 | 0.0 |
| idle | 21.542 | once | 41 | 136 | 6.0 | 8.0 | 8.0 | 51.4 | 10.0 | 8.0 | 10.0 | 47.5 | 80 | 2.85 | 0.51 |
| threat | 5 | once | 37 | 227 | 78.6 | 58.2 | 45.6 | 54.3 | 53.6 | 64.1 | 113.9 | 59.5 | 323 | 1.18 | 0.0 |
| sitting | 0 | loop | 23 | 24 |  |  |  |  |  |  |  |  |  |  |  |
| sit_pose | 1 | once | 23 | 24 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| stand | 1 | once | 35 | 70 | 7.3 | 34.5 | 42.5 | 84.7 | 40.0 | 61.3 | 15.0 |  | 245 | 0.12 | 84.66 |
| attack2 | 2.458 | once | 33 | 154 | 54.2 | 43.8 | 27.1 | 90.2 | 13.5 | 22.3 | 59.3 | 61.9 | 690 | 0.15 | 0.0 |
| attack3 | 3.25 | once | 31 | 213 | 69.1 | 34.9 | 38.4 | 92.5 | 55.9 | 49.5 | 94.2 | 56.8 | 690 | 1.25 | 0.0 |
| charge_release | 1.875 | once | 31 | 126 | 60.4 | 32.8 | 27.9 | 66.6 | 55.9 | 39.7 | 83.4 | 57.5 | 2300 | 0.05 | 83.38 |
| turn_right | 0 | loop | 10 | 10 |  |  |  |  |  |  |  |  |  |  |  |
| charge | 3.25 | once | 36 | 325 | 57.5 | 47.1 | 22.7 | 53.7 | 34.7 | 42.5 | 64.1 | 71.0 | 240 | 0.8 | 71.0 |
| turn_left | 0 | loop | 9 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| fight_poze | 0 | loop | 24 | 24 |  |  |  |  |  |  |  |  |  |  |  |
| target_roar | 6.417 | once | 38 | 232 | 68.2 | 62.1 | 36.2 | 83.2 | 22.2 | 19.7 | 157.2 | 61.2 | 391 | 0.5 | 15.01 |
| walk | 2 | loop | 31 | 131 | 20.0 | 20.0 | 20.0 | 30.0 | 51.0 | 89.5 | 40.0 |  | 367 | 1.3 | 0.0 |

**alio_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 8.0 | loop | 21 | 418 | 2.0 | 4.0 | 2.0 | 21.0 | 3.2 | 2.0 | 6.0 |  | 16 | 7.75 | 0.0 |
| scrach | 4.0 | once | 7 | 79 | 67.6 | 55.5 | 5.3 |  |  |  | 54.2 | 17.6 | 592 | 3.73 | 0.0 |
| sniff | 5.0 | once | 13 | 106 | 29.5 | 24.7 | 21.0 | 22.9 |  |  | 40.3 | 8.3 | 78 | 2.38 | 0.0 |
| roar | 4.0 | once | 6 | 64 | 82.9 | 42.8 | 15.3 | 18.4 |  |  |  | 99.4 | 1544 | 0.6 | 0.0 |
| rage_roar | 4.0 | once | 6 | 64 | 82.9 | 42.8 | 15.3 | 18.4 |  |  |  | 109.0 | 1690 | 0.6 | 0.0 |
| headshaking | 2.0 | once | 9 | 56 | 63.3 | 38.4 | 10.2 | 37.3 |  |  |  | 111.7 | 1721 | 1.07 | 0.0 |
| walking | 2.0 | loop | 23 | 254 | 7.6 | 14.0 | 14.2 | 31.5 | 60.6 | 100.8 |  |  | 264 | 0.9 | 0.0 |
| run | 2.0 | loop | 27 | 242 | 20.6 | 33.4 | 36.0 | 54.0 | 87.0 | 85.5 | 20.6 |  | 201 | 0.6 | 0.0 |
| rage_fw | 2.0 | loop | 15 | 120 | 10.5 | 14.7 | 6.7 |  | 18.3 | 13.9 |  | 3.5 | 68 | 0.85 | 0.0 |
| weak_bite | 1.0 | once | 5 | 21 | 35.0 | 17.7 | 12.0 |  |  |  |  | 60.4 | 721 | 0.08 | 0.0 |
| powerful_bite | 1.5 | once | 9 | 47 | 82.6 | 52.4 | 25.7 | 44.5 |  |  |  | 115.8 | 1381 | 0.1 | 0.0 |
| placeturn_left | 0.5 | loop | 22 | 98 | 34.4 | 54.2 | 24.5 | 40.4 | 66.6 | 71.8 | 68.7 |  | 896 | 0.43 | 0.0 |
| placeturn_right | 0.5 | loop | 21 | 94 | 34.4 | 54.2 | 24.5 | 40.4 | 66.6 | 71.8 | 68.7 |  | 896 | 0.43 | 0.0 |
| swim | 1.0 | loop | 26 | 191 | 12.0 | 12.0 | 12.0 | 24.0 | 76.5 | 82.2 | 3.5 | 2.0 | 317 | 0.93 | 0.0 |

**alio_more**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| crouch_walking | 2.0 | loop | 24 | 254 | 18.6 | 17.4 | 19.0 | 31.5 | 57.0 | 138.5 |  | 3.0 | 634 | 0.88 | 0.0 |
| run2 | 2.0 | loop | 28 | 235 | 28.8 | 34.7 | 24.0 | 31.0 | 81.0 | 120.9 |  | 77.9 | 390 | 1.88 | 0.0 |
| rage_fw | 2.0 | loop | 15 | 120 | 10.5 | 14.7 | 6.7 |  | 18.3 | 13.9 |  | 3.5 | 68 | 0.85 | 0.0 |
| sit | 3.0 | once | 28 | 177 | 72.6 | 22.0 | 23.9 | 50.5 | 117.4 | 101.5 |  |  | 683 | 1.9 | 117.39 |
| sit2 | 3.125 | once | 28 | 191 | 56.8 | 40.7 | 23.9 | 50.5 | 117.4 | 101.5 |  |  | 683 | 0.58 | 117.39 |
| sitting | 3.0 | loop | 28 | 135 | 1.0 | 3.0 | 2.0 | 4.0 | 3.0 | 2.5 | 2.5 |  | 7 | 0.18 | 0.0 |
| break_forward | 0.0 | loop | 17 | 17 |  |  |  |  |  |  |  |  |  |  |  |
| break_backward | 0.0 | loop | 17 | 17 |  |  |  |  |  |  |  |  |  |  |  |
| break_right | 2.083 | loop | 11 | 12 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| break_left | 0.0 | loop | 11 | 12 |  |  |  |  |  |  |  |  |  |  |  |

**alio_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| neck_1 | 0.0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| neck_2 | 0.25 | loop | 1 | 1 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| tail_1 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_2 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_3 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_4 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_run | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_walk | 0.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  |  |  |  |
| neck_up | 0.0 | loop | 6 | 6 |  |  |  |  |  |  |  |  |  |  |  |
| neck_down | 0.0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |

**alio_roar**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| scrach | 4.0 | once | 7 | 79 | 67.6 | 55.5 | 5.3 |  |  |  | 54.2 | 17.6 | 592 | 3.73 | 0.0 |
| sniff | 5.0 | once | 13 | 106 | 29.5 | 24.7 | 21.0 | 22.9 |  |  | 40.3 | 8.3 | 78 | 2.38 | 0.0 |
| roar | 4.0 | once | 6 | 64 | 82.9 | 42.8 | 15.3 | 18.4 |  |  |  | 99.4 | 1544 | 0.6 | 0.0 |
| rage_roar | 4.0 | once | 6 | 64 | 82.9 | 42.8 | 15.3 | 18.4 |  |  |  | 109.0 | 1690 | 0.6 | 0.0 |
| head_shake | 2.0 | once | 9 | 55 | 63.3 | 38.4 | 10.2 | 37.3 |  |  |  | 111.7 | 1721 | 1.07 | 0.0 |

**amarga**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| swim_fast | 2.0 | loop | 16 | 125 | 40.0 | 26.0 | 50.0 | 50.0 |  |  |  |  | 84 | 1.6 | 0.0 |
| run | 2.0 | loop | 4 | 68 |  |  |  |  | 60.0 |  | 60.0 |  | 194 |  | 0.0 |
| idle | 4.0 | loop | 16 | 125 | 14.0 | 6.0 | 36.0 | 28.0 | 5.0 |  | 5.6 |  | 28 | 3.25 | 0.0 |
| idle_flatwater | 4.0 | loop | 16 | 127 | 14.0 | 6.0 | 36.0 | 31.3 | 6.5 |  | 7.1 |  | 28 | 3.25 | 0.0 |
| eat | 20.0 | loop | 3 | 84 | 59.5 | 61.2 |  |  |  |  |  |  | 93 | 11.58 | 0.2 |
| bomb_left | 3.0 | once | 17 | 299 | 66.1 | 46.0 | 77.9 | 75.8 | 66.4 |  | 68.3 |  | 556 | 2.3 | 23.19 |
| bomb_right | 3.0 | once | 17 | 299 | 66.1 | 46.0 | 77.9 | 75.8 | 66.4 |  | 68.3 |  | 556 | 2.3 | 23.19 |
| walk | 4.0 | loop | 18 | 341 | 54.5 | 21.1 | 30.6 | 13.1 | 7.8 |  | 94.0 |  | 325 | 2.02 | 0.9 |
| swim | 2.0 | loop | 16 | 130 | 8.7 | 12.0 | 52.0 | 40.0 | 17.7 |  | 9.3 |  | 84 | 1.85 | 0.0 |
| walk_flatwater | 4.0 | loop | 15 | 161 | 5.0 | 15.0 | 24.0 | 18.0 | 7.5 |  | 58.7 |  | 137 | 3.7 | 0.0 |

**amarga_motion**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| neck_1 | 0.25 | loop | 1 | 1 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| neck_2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_3 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_rot | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_rot2 | 0.0 | loop | 10 | 10 |  |  |  |  |  |  |  |  |  |  |  |
| tail_1 | 0.25 | once | 5 | 5 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| tail_2 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_3 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_4 | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| land_idle | 2.0 | loop | 18 | 86 | 1.0 | 2.0 | 2.0 | 2.0 | 2.9 |  |  |  | 9 | 0.12 | 0.0 |

**brachio_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 8.875 | loop | 28 | 247 | 4.1 | 17.8 | 44.1 | 51.9 |  |  | 24.7 |  | 170 | 6.08 | 0.0 |
| wave | 7.0 | once | 32 | 563 | 30.6 | 41.6 | 42.2 | 73.3 | 55.0 |  | 93.7 |  | 266 | 6.48 | 0.0 |
| walk | 2.5 | loop | 28 | 291 | 10.0 | 25.5 | 30.1 | 57.2 | 47.7 |  | 46.9 |  | 174 | 0.8 | 0.0 |
| light | 0.5 | loop | 1 | 7 |  |  |  |  |  |  |  |  | 17 |  | 0.0 |

**brachio_more**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| angered | 4.25 | once | 33 | 346 | 40.6 | 0.0 | 71.4 | 60.1 | 48.3 |  | 82.9 |  | 1604 | 0.45 | 50.0 |
| angered2 | 4.25 | once | 32 | 337 | 63.3 | 0.0 | 71.9 | 60.1 | 48.5 |  | 82.9 |  | 413 | 0.45 | 9.24 |
| idle_angry | 3.0 | loop | 32 | 253 | 36.4 | 0.0 | 60.1 | 85.9 | 0.0 |  | 79.6 |  | 372 | 0.58 | 0.0 |
| neck_swing | 1.833 | once | 32 | 212 | 63.0 | 0.0 | 85.4 | 100.0 | 28.2 |  | 36.9 |  | 595 | 0.68 | 0.0 |
| stomp | 2.5 | once | 32 | 306 | 46.6 |  | 83.6 | 109.6 | 26.4 |  | 82.4 |  | 792 | 1.33 | 0.0 |
| run | 1.0 | loop | 27 | 200 | 35.5 |  | 52.8 | 82.6 | 69.6 |  | 68.8 |  | 405 | 0.7 | 0.0 |

**brachio_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| kill_rider | 1.5 | once | 12 | 68 | 107.3 |  | 173.9 | 32.6 |  |  |  |  | 1764 | 0.73 | 0.0 |
| walk_rot | 0.0 | once | 12 | 13 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y_rot | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y_rot2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y_rot3 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y_rot4 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y_rot5 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_x_rot | 0.0 | loop | 3 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| tail_swing_right | 4.0 | once | 11 | 54 |  |  | 33.3 | 121.2 |  |  |  |  | 201 | 1.35 | 13.0 |
| tail_swing_left | 4.0 | once | 11 | 54 |  |  | 33.3 | 121.2 |  |  |  |  | 201 | 1.35 | 13.0 |
| place_turn_right | 2.0 | loop | 32 | 282 | 5.0 |  | 24.6 | 29.9 | 33.1 |  | 49.1 |  | 156 | 0.25 | 0.0 |
| place_turn_left | 2.0 | loop | 32 | 297 | 5.0 |  | 24.6 | 29.9 | 33.1 |  | 49.1 |  | 184 | 0.25 | 0.0 |
| place_turn_left_tail | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| place_turn_right_tail | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| talk | 1.5 | once | 6 | 36 | 5.7 |  | 15.2 |  |  |  |  |  | 35 | 0.62 | 0.0 |
| swim | 4.0 | loop | 27 | 203 | 10.4 |  | 26.1 | 57.0 | 44.5 |  | 56.3 |  | 84 | 2.7 | 0.0 |

**giganoto_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk | 2.0 | loop | 26 | 361 |  | 10.0 | 13.9 | 36.6 | 49.6 | 75.5 | 12.7 |  | 353 | 0.03 | 0.61 |
| roar | 4.5 | once | 29 | 436 | 21.0 | 19.6 | 17.7 | 34.4 | 14.8 | 31.4 | 28.1 | 53.8 | 197 | 0.78 | 0.0 |
| roar2 | 4.5 | once | 21 | 256 | 21.6 | 19.6 | 17.7 | 34.4 |  |  | 28.2 | 53.8 | 181 | 0.78 | 0.0 |
| bite | 3.5 | once | 28 | 472 | 52.6 | 30.4 | 31.2 | 47.1 | 41.2 | 43.4 | 40.2 | 61.4 | 759 | 1.25 | 0.0 |
| idle | 4.0 | loop | 27 | 193 | 4.3 | 3.2 | 2.1 | 20.3 | 1.2 | 4.8 | 0.0 |  | 18 | 3.12 | 0.0 |
| run | 2.0 | loop | 26 | 268 | 6.4 | 7.7 | 10.1 | 58.6 | 47.2 | 54.6 | 11.6 |  | 269 | 0.15 | 0.0 |

**giganoto_grab**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| grab_charge | 6.75 | once | 6 | 44 | 16.5 | 10.0 | 4.0 | 5.0 |  |  |  | 7.9 | 74 | 4.88 | 0.0 |
| grab | 2.0 | once | 22 | 85 | 6.0 | 26.8 | 12.3 | 26.9 | 6.0 | 23.0 | 20.0 | 27.7 | 214 | 0.1 | 1.0 |
| gripping | 0.75 | loop | 4 | 4 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| guillotine_grip | 1.083 | once | 4 | 12 | 7.5 | 7.0 |  |  |  |  |  | 60.0 | 288 | 0.81 | 60.0 |
| drop | 1.5 | once | 11 | 28 | 0.8 | 9.5 | 2.9 | 3.1 |  |  |  | 25.8 | 61 | 0.3 | 0.0 |
| gigachad | 0.0 | loop | 7 | 10 |  |  |  |  |  |  |  |  |  |  |  |
| gigachading | 6.0 | once | 29 | 206 | 95.9 | 31.6 | 94.9 | 43.1 | 17.3 | 13.2 | 71.7 | 10.9 | 505 | 1.6 | 83.5 |
| guillotine | 2.75 | once | 28 | 434 | 42.6 | 33.4 | 21.3 | 37.3 | 28.6 | 31.7 | 25.3 | 18.7 | 467 | 0.9 | 0.0 |
| hang | 2.0 | loop | 29 | 124 | 4.3 | 2.5 | 1.0 | 7.0 | 1.8 | 3.0 |  | 11.2 | 132 | 1.28 | 0.0 |
| hang_cut | 1.0 | once | 29 | 168 | 67.5 | 23.8 | 8.5 | 34.1 | 21.6 | 27.8 | 20.9 | 80.0 | 871 | 0.03 | 80.0 |
| hang_forward | 2.0 | loop | 12 | 12 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| hang_right | 2.0 | loop | 21 | 203 | 5.9 | 13.5 | 9.4 | 15.2 | 18.5 | 35.6 | 16.7 |  | 219 | 1.03 | 0.0 |
| hang_left | 2.0 | loop | 21 | 203 | 5.9 | 13.5 | 9.4 | 15.2 | 18.5 | 35.6 | 16.7 |  | 219 | 1.03 | 0.0 |
| hang_start | 1.25 | once | 26 | 125 | 33.7 | 6.4 | 2.0 | 38.1 | 12.3 | 18.1 | 14.4 | 51.4 | 968 | 0.05 | 38.0 |

**giganoto_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| neck_up | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| neck_down | 0.0 | loop | 6 | 6 |  |  |  |  |  |  |  |  |  |  |  |
| idle2 | 8.0 | once | 5 | 40 |  | 9.6 | 7.0 |  |  |  |  |  | 15 | 0.1 | 0.0 |
| idle4 | 8.0 | once | 5 | 40 |  | 9.6 | 7.0 |  |  |  |  |  | 15 | 0.1 | 0.0 |
| idle3 | 4.0 | once | 6 | 47 | 27.9 | 14.5 | 5.0 |  |  |  |  | 61.4 | 318 | 2.68 | 0.0 |
| walk_turn_right | 2.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| walk_turn_left | 2.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| chase | 0.0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y | 0.0 | once | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y2 | 0.0 | once | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| tail1 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail3 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail4 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| run_turn_left | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| run_turn_right | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |

**giganoto_placeturn**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| place_turn_right | 1.5 | loop | 26 | 200 | 4.3 | 6.4 | 9.0 | 15.1 | 35.8 | 39.6 | 12.7 |  | 405 | 0.05 | 0.0 |
| place_turn_left | 1.5 | loop | 26 | 200 | 4.3 | 6.4 | 9.0 | 15.1 | 35.8 | 39.6 | 12.7 |  | 405 | 0.05 | 0.0 |
| place_turn_pos | 0.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  |  |  |  |

**giganoto_sit**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| stand | 4.5 | once | 29 | 304 | 32.8 | 32.5 | 59.8 | 37.0 | 83.9 | 84.0 | 111.7 |  | 443 | 2.48 | 69.0 |
| sit_idle | 2.0 | loop | 27 | 70 |  | 1.0 | 1.0 | 2.0 | 0.0 |  | 0.0 |  | 3 | 0.43 | 0.0 |
| ambush | 3.0 | once | 29 | 434 | 40.8 | 42.5 | 26.9 | 40.1 | 89.1 | 70.2 | 146.9 | 68.7 | 875 | 0.0 | 69.0 |
| sit | 2.5 | once | 29 | 221 | 21.4 | 36.4 | 11.6 | 35.3 | 51.8 | 78.8 | 60.7 |  | 272 | 1.0 | 69.0 |
| breath | 1.0 | once | 2 | 6 |  |  |  |  |  |  |  |  | 0 |  |  |
| open_mouth | 3.5 | once | 13 | 62 | 30.1 | 24.9 | 7.5 | 16.1 |  |  | 9.9 | 35.2 | 30 | 0.48 | 35.0 |
| close_mouth | 3.0 | once | 13 | 46 | 32.0 | 25.9 | 7.5 | 45.2 |  |  | 9.9 | 37.2 | 35 | 0.62 | 35.0 |
| hide | 5.0 | once | 20 | 429 | 51.5 | 36.0 | 23.3 | 52.2 | 90.5 | 60.0 | 104.7 |  | 386 | 1.48 | 2.5 |
| stomp_right | 2.0 | once | 29 | 268 | 19.0 | 24.6 | 20.2 | 33.4 | 53.8 | 59.1 | 32.5 | 8.6 | 753 | 0.8 | 0.0 |
| stomp_left | 2.0 | once | 29 | 279 | 19.0 | 24.6 | 20.2 | 43.0 | 64.9 | 51.8 | 32.5 | 9.2 | 753 | 0.8 | 0.0 |
| swim | 3.0 | loop | 26 | 167 | 3.0 | 8.3 | 19.6 | 14.3 | 34.9 | 51.9 | 7.9 |  | 87 | 1.07 | 0.0 |
| hide_y | 0.0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |

**giganoto_walk_back**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| walk_back | 2.0 | loop | 26 | 322 |  | 10.0 | 13.9 | 24.9 | 39.0 | 72.5 | 12.7 |  | 349 | 0.03 | 0.3 |

**ladrostalker**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| sit | 1.0 | once | 20 | 160 | 36.2 | 20.4 | 73.7 | 28.3 | 102.1 | 99.7 | 76.1 |  | 583 | 0.5 | 92.5 |
| siting | 1.5 | loop | 20 | 54 | 4.0 | 3.3 | 4.0 | 2.5 | 1.7 |  | 3.4 |  | 12 | 1.28 | 0.0 |
| drop | 1.25 | once | 21 | 225 | 111.3 | 137.3 | 127.3 | 73.6 | 112.1 | 137.6 | 95.3 | 55.6 | 2123 | 0.03 | 92.5 |
| stand | 0.5 | once | 20 | 109 | 12.9 | 38.5 | 33.9 | 20.9 | 92.5 | 90.0 | 97.5 |  | 741 | 0.18 | 92.5 |
| sleep | 1.75 | once | 22 | 97 | 146.2 | 88.5 | 18.0 | 13.5 | 4.9 |  | 81.0 | 51.5 | 329 | 0.12 | 98.0 |
| idle | 3.0 | loop | 15 | 96 | 3.2 | 10.0 | 12.3 | 24.0 |  |  | 9.0 |  | 27 | 2.83 | 0.0 |
| gripping | 0.0 | once | 6 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| gripping2 | 0.25 | once | 9 | 18 |  | 32.5 | 17.5 |  |  |  | 99.9 | 22.5 | 400 | 0.12 | 99.93 |
| walk | 1.0 | loop | 20 | 138 | 2.2 | 12.4 | 71.3 | 79.1 | 99.8 | 133.4 | 13.0 |  | 1160 | 0.1 | 0.0 |
| eat | 7.0 | once | 16 | 541 | 74.5 | 75.3 | 34.0 | 73.0 |  |  | 93.7 | 33.1 | 608 | 0.88 | 0.0 |

**ladrostalker_more**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| bite | 0.5 | once | 13 | 62 | 77.2 | 76.0 | 32.5 | 44.9 |  |  | 95.0 | 56.3 | 1140 | 0.03 | 0.0 |
| kill | 7.0 | once | 14 | 526 | 74.2 | 75.3 | 34.0 | 73.0 |  |  | 93.7 | 33.1 | 608 | 0.88 | 0.0 |
| run | 1.0 | loop | 20 | 149 | 7.0 | 20.0 | 60.0 | 65.9 | 76.8 | 114.2 | 23.8 |  | 1010 | 0.08 | 3.0 |
| turn_r | 0.0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| turn_l | 0.0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| sleeping | 2.0 | loop | 21 | 63 | 0.0 | 2.0 | 4.0 | 3.0 | 0.0 |  | 2.9 |  | 6 | 1.55 | 0.0 |
| wake | 0.75 | once | 22 | 59 | 99.5 | 89.2 | 14.5 | 12.0 | 0.0 |  | 75.4 |  | 326 | 0.35 | 98.0 |
| idle2 | 2.0 | once | 8 | 45 | 77.5 | 44.5 | 9.7 | 5.8 |  |  |  | 7.9 | 251 | 0.23 | 0.0 |
| idle3 | 4.292 | once | 9 | 63 | 22.9 | 38.0 | 20.0 | 26.2 |  |  |  | 4.3 | 120 | 3.16 | 0.0 |
| pickup | 1.0 | once | 12 | 81 | 84.9 | 74.7 | 21.0 | 10.7 | 33.3 | 25.8 |  | 32.2 | 470 | 0.28 | 0.0 |

**spino_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| down | 1.5 | once | 43 | 296 | 18.7 | 32.8 | 13.1 | 49.2 | 78.9 | 89.3 | 142.2 | 12.2 | 509 | 0.9 | 140.11 |
| sit | 4.0 | loop | 39 | 93 | 8.8 | 6.6 |  |  |  |  | 3.0 | 9.7 | 18 | 0.23 | 0.0 |
| raise | 2.0 | once | 43 | 383 | 25.2 | 37.8 | 38.4 | 57.1 | 71.6 | 91.5 | 140.1 | 20.1 | 843 | 0.98 | 140.11 |
| idle | 4.0 | loop | 34 | 226 | 4.3 | 4.6 | 3.2 | 62.2 | 12.0 | 3.0 | 18.8 |  | 67 | 3.75 | 0.0 |
| walk | 2.0 | loop | 46 | 424 |  | 14.8 | 40.9 | 66.3 | 64.9 | 76.0 | 18.8 |  | 529 | 1.05 | 0.0 |
| scent | 10.25 | once | 11 | 243 | 22.5 | 18.9 | 11.3 | 8.6 |  |  |  | 13.4 | 84 | 1.55 | 0.0 |
| attack | 0.5 | loop | 21 | 96 | 28.7 | 57.4 | 17.3 | 6.9 |  |  | 44.1 | 66.2 | 842 | 0.12 | 1.9 |
| run | 2.0 | loop | 46 | 389 | 7.0 | 15.0 | 38.8 | 48.3 | 74.2 | 114.1 | 23.5 |  | 531 | 0.1 | 0.87 |

**spino_mace**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| mace | 1.667 | once | 31 | 168 | 43.3 | 35.1 | 5.0 | 6.1 | 56.0 |  | 109.8 | 51.5 | 465 | 0.08 | 108.89 |
| mace_air | 1.0 | once | 36 | 124 | 35.4 | 41.2 | 11.1 | 23.3 | 56.0 |  | 131.8 | 49.7 | 611 | 0.05 | 108.89 |
| mace_ground | 1.75 | once | 47 | 272 | 34.5 | 60.5 | 43.3 | 66.0 | 74.2 | 93.5 | 149.4 | 66.5 | 819 | 0.55 | 102.56 |

**spino_more**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| place_turn_r | 1.0 | loop | 37 | 164 | 4.3 | 20.8 | 9.5 | 61.3 | 50.2 | 82.2 | 27.7 |  | 450 | 0.4 | 9.85 |
| place_turn_l | 1.0 | loop | 37 | 164 | 4.3 | 20.8 | 9.5 | 61.3 | 50.4 | 82.2 | 27.7 |  | 450 | 0.4 | 9.85 |
| eat | 2.0 | once | 17 | 112 | 60.0 | 37.5 | 24.9 |  |  |  | 6.9 | 41.8 | 457 | 0.55 | 0.0 |
| roar2 | 3.0 | once | 11 | 179 | 57.9 | 58.8 |  |  |  |  |  | 67.6 | 428 | 0.43 | 0.0 |
| roar_swim | 3.0 | once | 11 | 179 | 57.9 | 48.0 |  |  |  |  |  | 67.6 | 428 | 0.43 | 0.0 |
| swim | 1.5 | loop | 34 | 160 |  | 33.7 | 20.2 | 74.9 | 28.3 | 24.7 | 14.4 |  | 207 | 0.08 | 0.14 |
| swim2 | 0.752 | loop | 38 | 158 | 6.0 | 18.1 | 25.4 | 76.3 | 28.3 | 24.7 | 14.4 |  | 518 | 0.65 | 0.14 |
| swim_idle | 3.0 | loop | 34 | 152 |  | 12.9 | 6.9 | 74.9 | 28.3 | 24.7 | 14.4 |  | 104 | 0.2 | 0.14 |
| roar | 3.0 | once | 43 | 586 | 57.8 | 57.7 | 56.9 | 97.5 | 42.7 | 58.6 | 100.7 | 63.5 | 1006 | 0.43 | 0.0 |
| walk_turn_right | 2.0 | loop | 2 | 6 |  |  |  |  | 54.8 |  |  |  | 76 |  | 0.0 |
| walk_turn_left | 2.0 | loop | 2 | 6 |  |  |  |  | 44.8 |  |  |  | 62 |  | 0.0 |
| slash_left | 2.0 | once | 23 | 149 | 45.9 | 61.3 | 24.4 | 57.9 |  |  | 112.4 | 25.0 | 530 | 0.35 | 0.0 |
| slash_left2 | 2.0 | once | 14 | 80 | 22.0 | 66.1 | 8.2 | 64.9 |  |  | 45.7 |  | 350 | 0.38 | 0.0 |
| slash_right | 2.0 | once | 23 | 149 | 45.9 | 61.3 | 24.4 | 57.9 |  |  | 112.4 | 25.0 | 530 | 0.35 | 0.0 |
| slash_right2 | 2.0 | once | 14 | 80 | 22.0 | 66.1 | 8.2 | 64.9 |  |  | 45.7 |  | 350 | 0.38 | 0.0 |

**spino_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| body_x_rot | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| body_x_rot2 | 0.0 | loop | 19 | 19 |  |  |  |  |  |  |  |  |  |  |  |
| neck_x_rot_blocker | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| swim_body_y_rot | 0.0 | loop | 9 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_rot | 0.0 | loop | 11 | 11 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y1 | 0.0 | loop | 9 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y3 | 0.0 | loop | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y3_swim | 0.0 | loop | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| neck_y4 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_y1 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_y2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_y3 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_y4 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_y5 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_x_up | 0.0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| neck_x_down | 0.0 | loop | 9 | 9 |  |  |  |  |  |  |  |  |  |  |  |
| root_swim | 0.0 | once | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| on_stair_left | 8.083 | loop | 8 | 9 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| on_stair_right | 8.083 | loop | 8 | 9 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| on_stair_high_left | 0.0 | loop | 4 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| on_stair_high_right | 0.0 | loop | 4 | 5 |  |  |  |  |  |  |  |  |  |  |  |

**trike_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| run | 1.0 | loop | 60 | 472 | 8.0 | 20.0 | 20.0 | 41.5 | 60.9 | 113.3 | 94.3 |  | 771 | 0.38 | 0.0 |
| idle | 4.0 | loop | 40 | 318 | 1.1 | 1.3 | 4.0 | 35.0 | 2.6 | 2.0 | 4.0 |  | 26 | 3.12 | 0.0 |
| shake | 3.0 | once | 26 | 130 | 30.3 | 23.9 | 32.6 | 43.4 |  | 14.9 | 14.5 |  | 98 | 0.93 | 0.0 |
| bite | 1.25 | once | 6 | 20 | 33.1 | 12.5 |  |  |  |  |  | 31.9 | 344 | 0.1 | 0.0 |
| block | 0.5 | once | 14 | 58 | 22.7 | 24.5 | 11.1 |  |  |  | 4.0 |  | 559 | 0.0 | 0.0 |
| walk | 2.0 | loop | 40 | 458 | 4.0 | 18.7 | 26.9 | 30.6 | 44.6 | 99.0 | 72.0 |  | 275 | 1.88 | 0.0 |
| eat | 1.5 | once | 4 | 18 | 6.2 | 21.7 | 2.0 |  |  |  |  | 21.9 | 173 | 0.3 | 0.0 |
| quick_turn | 1.0 | once | 42 | 158 | 33.8 | 22.3 | 30.4 | 35.2 | 58.0 | 114.2 | 79.4 |  | 731 | 0.8 | 0.0 |
| swim | 1.5 | loop | 23 | 138 | 2.6 | 9.7 | 19.8 | 37.1 | 55.0 | 46.1 | 75.6 | 2.6 | 191 | 0.1 | 0.0 |

**trike_fight**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| parry | 3.0 | once | 45 | 694 | 126.4 | 49.3 | 52.5 | 81.9 | 67.6 | 97.5 | 82.2 | 44.3 | 1147 | 1.83 | 45.58 |
| fight_idle | 4.0 | loop | 41 | 319 | 1.1 | 1.3 | 4.0 | 35.0 | 2.6 | 2.0 | 4.0 |  | 26 | 3.12 | 0.0 |
| fight_walk | 2.0 | loop | 45 | 163 | 7.2 | 3.1 | 19.0 | 19.1 | 27.7 | 51.9 | 51.6 |  | 207 | 1.75 | 0.0 |
| fight_walk_front | 2.0 | loop | 12 | 95 |  |  |  |  | 28.0 | 42.0 | 49.2 |  | 84 |  | 1.0 |
| fight_walk_right | 2.0 | loop | 12 | 135 |  |  |  |  | 27.5 | 46.5 | 49.5 |  | 174 |  | 6.93 |
| fight_walk_left | 2.0 | loop | 12 | 120 |  |  |  |  | 31.9 | 40.3 | 64.9 |  | 136 |  | 2.0 |
| fight_walk_back | 2.0 | once | 12 | 142 |  |  |  |  | 41.0 | 46.0 | 51.4 |  | 158 |  | 0.0 |

**trike_horn**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| normal | 0.25 | loop | 1 | 2 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| broken | 0.25 | loop | 2 | 4 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |

**trike_more**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| rush | 1.0 | once | 4 | 7 | 30.9 | 6.0 |  |  |  |  |  |  | 73 | 0.25 | 28.0 |
| crash | 2.0 | once | 65 | 569 | 68.2 | 47.2 | 40.3 | 69.3 | 67.5 | 100.7 | 83.0 | 29.8 | 997 | 0.05 | 66.66 |
| roar | 5.0 | once | 6 | 34 | 32.4 |  | 10.8 |  |  |  |  | 36.6 | 54 | 0.38 | 0.0 |
| place_turn_right | 1.5 | loop | 43 | 217 | 13.7 | 17.2 | 17.5 | 23.8 | 31.3 | 83.4 | 59.7 |  | 432 | 0.12 | 0.0 |
| place_turn_left | 1.5 | loop | 43 | 217 | 13.7 | 17.2 | 17.5 | 23.8 | 31.3 | 83.4 | 59.7 |  | 432 | 0.12 | 0.0 |
| crouch_cancel | 1.5 | once | 42 | 178 | 10.2 | 21.5 | 37.5 | 32.3 | 28.4 | 49.0 | 41.1 |  | 202 | 1.1 | 45.58 |
| crouch | 1.5 | once | 42 | 181 | 16.7 | 23.6 | 37.5 | 57.3 | 28.4 | 49.0 | 41.1 |  | 202 | 0.25 | 45.58 |
| head_swing | 1.0 | once | 28 | 155 | 38.9 | 46.0 | 12.4 | 24.9 | 11.4 | 34.2 | 43.0 |  | 459 | 0.28 | 0.0 |
| fight_attack | 2.25 | once | 45 | 568 | 83.2 | 47.0 | 45.1 | 46.4 | 62.8 | 77.7 | 75.2 | 19.7 | 1075 | 0.65 | 0.0 |

**trike_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| neck_up | 0.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  |  |  |  |
| neck_down | 0.0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| neck_1 | 0.0 | once | 2 | 2 |  |  |  |  |  |  |  |  |  |  |  |
| neck_2 | 0.0 | once | 3 | 3 |  |  |  |  |  |  |  |  |  |  |  |
| tail_1 | 0.0 | loop | 3 | 3 |  |  |  |  |  |  |  |  |  |  |  |
| run_turn | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| walk_turn | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |

**trike_wrest**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| wrest | 0.5 | once | 44 | 181 | 23.3 | 39.3 | 23.8 | 51.5 | 18.7 | 55.6 | 37.6 |  | 594 | 0.05 | 39.3 |
| wresting | 1.25 | loop | 43 | 202 | 2.8 | 1.0 | 3.5 | 11.7 | 4.0 | 3.1 | 6.1 |  | 63 | 0.45 | 0.0 |
| wrest_defence | 0.5 | once | 3 | 13 | 22.0 | 8.2 | 4.5 |  |  |  |  |  | 462 | 0.0 | 0.0 |
| wrest_attack | 0.5 | once | 13 | 49 | 13.2 | 14.7 | 7.0 | 14.9 |  | 6.0 | 7.4 |  | 358 | 0.1 | 0.0 |
| wrest_backward | 0.0 | loop | 21 | 26 |  |  |  |  |  |  |  |  |  |  |  |
| wrest_forward | 2.0 | loop | 20 | 154 | 2.9 | 17.1 | 16.0 | 71.0 | 60.4 | 100.6 | 48.5 |  | 253 | 0.85 | 0.0 |
| wrest_left | 2.0 | loop | 12 | 80 |  |  |  |  | 52.9 | 56.3 | 53.4 |  | 196 |  | 0.0 |
| wrest_right | 2.0 | loop | 12 | 89 |  |  |  |  | 53.0 | 57.5 | 54.7 |  | 195 |  | 0.0 |
| parry2 | 2.25 | once | 61 | 581 | 49.6 | 47.8 | 41.9 | 81.1 | 53.0 | 100.5 | 83.7 | 29.8 | 1197 | 0.33 | 45.58 |

**tyranno_basic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| idle | 4.5 | loop | 25 | 257 | 1.9 | 5.4 | 4.0 | 48.3 | 6.0 | 3.0 | 13.4 |  | 38 | 3.38 | 0.0 |
| walk | 2.0 | loop | 28 | 286 | 7.6 | 11.9 | 23.4 | 51.6 | 77.3 | 70.6 | 31.0 |  | 285 | 0.08 | 0.0 |
| swim | 2.0 | loop | 29 | 190 | 2.1 | 8.0 | 17.4 | 53.1 | 81.3 | 85.6 | 17.9 |  | 354 | 0.6 | 0.0 |
| roar | 4.5 | once | 18 | 201 | 47.5 | 44.1 | 16.0 | 53.0 |  |  | 36.7 | 74.7 | 1490 | 3.1 | 0.0 |
| bite | 1.5 | loop | 13 | 97 | 34.8 | 33.0 | 17.3 | 66.9 |  |  | 38.0 | 67.9 | 842 | 0.5 | 0.0 |
| place_turn_left | 1.75 | loop | 31 | 191 | 14.5 | 24.7 | 24.6 | 80.0 | 40.7 | 55.5 | 33.4 |  | 390 | 0.25 | 0.0 |
| place_turn_right | 1.75 | loop | 31 | 191 | 14.5 | 24.7 | 24.6 | 80.0 | 40.7 | 55.5 | 33.4 |  | 390 | 0.25 | 0.0 |
| run | 2.0 | loop | 31 | 287 | 9.1 | 11.7 | 16.5 | 51.9 | 82.9 | 75.8 | 30.5 |  | 237 | 0.4 | 0.0 |
| idle2 | 2.75 | once | 6 | 37 | 17.6 | 9.2 | 5.4 |  |  |  |  | 13.2 | 139 | 1.05 | 0.0 |

**tyranno_fight**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| crouch | 1.5 | once | 29 | 137 | 21.5 | 26.9 | 45.0 | 67.2 | 24.0 | 49.6 | 36.7 |  | 299 | 0.68 | 57.33 |
| roar_fight | 4.5 | once | 18 | 224 | 34.5 | 26.9 | 17.2 | 39.4 |  |  | 36.7 | 73.5 | 1250 | 3.25 | 0.0 |
| fight_pose | 0.0 | once | 26 | 28 |  |  |  |  |  |  |  |  |  |  |  |
| fight_idle | 2.5 | loop | 24 | 79 | 3.1 | 3.0 | 2.0 | 6.0 | 2.0 | 1.0 | 7.0 |  | 8 | 2.12 | 0.0 |
| blocked | 0.5 | once | 17 | 65 | 48.4 | 40.6 | 11.8 | 46.7 | 3.0 | 5.0 | 33.0 |  | 1246 | 0.0 | 0.0 |
| fight_walk | 2.5 | loop | 23 | 122 | 9.8 | 16.2 | 25.3 | 33.3 | 33.9 | 49.4 |  |  | 218 | 1.48 | 0.0 |
| fight_walk_right | 2.5 | loop | 16 | 66 |  | 4.0 | 5.0 | 55.3 | 52.7 | 28.7 |  |  | 77 | 2.02 | 0.0 |
| fight_walk_left | 2.5 | loop | 13 | 54 |  |  |  | 79.0 | 27.9 | 23.5 |  |  | 111 |  | 0.0 |
| fight_walk_forward | 2.5 | loop | 16 | 68 |  |  |  | 33.4 | 27.2 | 44.2 |  |  | 87 |  | 0.0 |
| fight_walk_backward | 2.5 | loop | 17 | 55 |  |  |  |  | 63.9 | 37.4 |  |  | 150 |  | 0.0 |
| crouch_cancel | 1.5 | once | 29 | 102 | 40.7 | 18.2 | 45.0 | 83.9 | 19.7 | 29.2 | 36.7 |  | 181 | 0.33 | 57.33 |
| fight_bite | 1.0 | once | 24 | 144 | 44.8 | 46.3 | 27.2 | 46.3 | 13.0 | 16.0 | 51.5 | 59.1 | 907 | 0.12 | 0.0 |
| fight_attack_turn_r | 2.0 | once | 15 | 74 |  | 28.0 | 18.0 | 32.6 | 41.7 | 22.2 |  |  | 174 | 0.88 | 0.0 |
| fight_attack_turn_l | 1.75 | once | 16 | 64 | 13.0 | 20.0 | 32.1 | 37.0 | 33.0 | 41.0 |  |  | 168 | 0.7 | 0.0 |
| fight_attack | 1.75 | once | 32 | 313 | 33.8 | 47.4 | 49.9 | 81.0 | 81.4 | 105.4 | 72.7 | 69.7 | 912 | 0.53 | 0.0 |
| parry | 1.5 | once | 32 | 278 | 88.1 | 30.5 | 85.0 | 94.8 | 56.0 | 80.5 | 67.0 | 51.4 | 546 | 0.05 | 57.33 |

**tyranno_motions**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| neck_1 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| neck_2 | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| tail_1 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_2 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_3 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| tail_4 | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |
| body_y_rot | 0.0 | loop | 6 | 6 |  |  |  |  |  |  |  |  |  |  |  |
| neck_up | 0.0 | loop | 10 | 10 |  |  |  |  |  |  |  |  |  |  |  |
| neck_down | 0.0 | loop | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |

**tyranno_particle**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| position | 0.0 | loop | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |

## Alex’s Caves Revitalized: all clips


**Barreleye**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Swim | 1.0 | loop | 7 | 1393 |  |  | 66.8 |  |  |  |  |  | 233 | 0.43 | 0.0 |
| Flop | 0.5 | loop | 5 | 555 |  |  | 80.0 |  |  |  |  |  | 474 | 0.05 | 0.0 |

**Caniac**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| lunge | 1.75 | once | 5 | 1242 | 106.2 | 35.2 | 82.9 |  |  |  | 199.9 |  | 1328 | 0.9 | 0.0 |
| walk | 1.0 | loop | 8 | 2250 | 28.8 | 14.5 | 33.3 |  | 42.6 |  | 26.6 |  | 290 | 0.65 | 0.0 |
| idle | 5.236 | loop | 5 | 5775 | 11.5 | 11.5 | 5.7 |  |  |  | 5.7 |  | 7 | 1.15 | 0.0 |

**Caveotaurus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Run | 1.0 | loop | 8 | 1904 | 8.0 | 24.0 | 24.0 | 20.0 | 72.0 |  |  | 10.0 | 225 | 0.3 | 0.0 |
| Idle | 4.0 | loop | 4 | 767 |  | 4.0 |  | 20.0 |  |  |  |  | 31 | 0.45 | 0.0 |
| Attack | 1.0 | once | 3 | 717 | 42.3 | 112.3 |  |  |  |  |  | 37.4 | 654 | 0.62 | 0.0 |
| Walk | 1.0 | loop | 6 | 1489 |  | 20.0 | 14.0 | 20.0 | 60.0 |  |  |  | 188 | 0.25 | 0.0 |
| Dance | 0.5 | loop | 9 | 866 |  |  | 9.9 | 16.4 |  |  | 75.0 |  | 470 | 0.1 | 0.0 |
| Charge | 1.0 | loop | 7 | 1923 | 30.0 | 30.0 | 20.0 | 30.0 | 112.0 |  |  |  | 350 | 0.05 | 0.0 |
| Sit | 0.0 | loop | 5 | 5 |  |  |  |  |  |  |  |  |  |  |  |
| Idle_Break | 0.5 | once | 3 | 325 | 30.0 | 27.5 |  |  |  |  |  | 30.0 | 166 | 0.38 | 0.0 |
| Rev_Up | 0.75 | loop | 8 | 1815 | 46.7 | 40.6 | 40.3 | 72.1 | 33.8 |  |  | 39.9 | 418 | 0.68 | 40.0 |

**Chimaerad**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Walk | 1.0 | loop | 17 | 5383 | 20.0 | 5.0 | 15.0 | 41.0 | 62.5 | 191.9 | 65.0 |  | 1863 | 0.88 | 0.0 |
| Idle | 2.0 | loop | 3 | 370 |  |  | 10.0 | 10.4 |  |  |  |  | 16 | 1.5 | 0.0 |
| Sting | 0.5 | once | 2 | 386 |  |  |  | 124.3 |  |  |  |  | 1307 |  | 0.0 |
| Run | 0.5 | loop | 9 | 2013 | 19.7 |  | 19.9 | 111.2 | 125.0 |  | 125.0 | 24.0 | 1901 | 0.03 | 55.0 |

**Creenetic**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Walk | 1.5 | loop | 6 | 2543 | 30.4 |  | 20.3 |  | 53.4 |  |  |  | 159 | 0.93 | 0.0 |
| Idle | 2.0 | loop | 2 | 366 | 5.0 |  |  |  |  |  |  |  | 7 | 1.5 | 0.0 |
| Attack | 0.5 | once | 2 | 444 | 5.0 |  | 15.2 |  |  |  |  |  | 163 | 0.3 | 0.0 |
| Explode | 0.25 | loop | 2 | 252 | 10.0 |  | 5.0 |  |  |  |  |  | 317 | 0.18 | 0.0 |

**Grottomimus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| egggrab | 1.0 | once | 3 | 691 | 65.0 | 72.1 |  |  |  |  |  | 52.4 | 556 | 0.3 | 0.0 |
| coaxbreed | 1.0 | once | 2 | 563 | 72.8 | 78.7 |  |  |  |  |  |  | 645 | 0.93 | 0.0 |
| idlesound | 0.5 | once | 3 | 351 | 35.0 | 15.0 |  |  |  |  |  | 40.0 | 222 | 0.08 | 0.0 |
| Idle | 2.0 | loop | 5 | 415 | 5.0 | 7.7 | 2.0 | 15.3 |  |  |  |  | 23 | 1.78 | 0.0 |
| Egg_rub | 1.5 | loop | 4 | 1583 | 7.7 | 2.5 |  |  |  |  | 33.3 |  | 115 | 0.68 | 0.0 |
| Grabbed_Pose | 0.0 | hold | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| Run | 1.0 | loop | 12 | 3191 | 40.0 | 16.0 | 10.0 | 30.0 | 112.0 | 40.0 | 30.0 | 40.0 | 692 | 0.48 | 0.0 |
| Walk | 1.0 | loop | 9 | 1352 | 10.0 | 10.0 | 2.0 | 10.0 | 30.0 |  | 10.0 |  | 94 | 0.83 | 0.0 |

**GummyShark**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Lunge | 0.5 | loop | 8 | 858 | 10.0 |  | 30.0 | 70.0 |  |  |  | 10.0 | 433 | 0.1 | 0.0 |
| Swim | 1.0 | loop | 7 | 1258 | 10.0 |  | 10.0 | 40.0 |  |  |  |  | 247 | 0.1 | 0.0 |
| Land | 0.5 | once | 7 | 665 | 50.0 |  | 10.0 | 50.0 |  |  |  |  | 309 | 0.08 | 0.0 |
| Bite | 0.25 | once | 2 | 122 | 40.0 |  |  |  |  |  |  | 100.0 | 1236 | 0.18 | 0.0 |

**Hideophis**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Fly | 1.0 | loop | 9 | 1645 |  |  | 40.0 |  |  |  |  |  | 125 | 0.73 | 0.0 |

**Incendinsect**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation | 0.0 | hold | 7 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| Fly | 1.0 | loop | 7 | 1742 |  |  |  | 50.0 |  |  | 112.0 |  | 1384 |  | 0.0 |
| Idle | 1.0 | loop | 6 | 794 |  |  |  | 56.1 |  |  | 13.2 |  | 168 |  | 0.0 |

**PelicanEel**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Walkswim | 2.0 | loop | 5 | 1070 | 40.3 |  | 35.8 | 90.0 |  |  |  |  | 135 | 1.75 | 0.0 |
| consume | 1.5 | once | 2 | 339 | 32.5 |  |  |  |  |  |  | 35.0 | 285 | 1.4 | 0.0 |
| Sprintswim | 0.5 | loop | 5 | 703 | 27.5 |  | 50.9 | 105.0 |  |  |  |  | 622 | 0.4 | 0.0 |
| Land | 0.5 | loop | 5 | 673 | 35.0 |  | 50.9 | 59.1 |  |  |  |  | 608 | 0.43 | 0.0 |

**Pitolophus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Dance | 1.0 | loop | 7 | 1447 | 41.3 |  | 15.0 | 70.7 |  |  | 76.9 |  | 309 | 0.3 | 0.0 |
| Walk | 1.0 | loop | 8 | 1772 | 10.0 |  | 10.0 | 50.0 | 30.0 |  | 30.0 |  | 156 | 0.93 | 0.0 |
| Idle | 2.0 | loop | 4 | 360 | 4.0 |  | 4.0 | 40.0 |  |  |  |  | 63 | 0.62 | 0.0 |
| Headbutt | 0.5 | once | 1 | 119 | 100.0 |  |  |  |  |  |  |  | 618 | 0.35 | 0.0 |
| Roar | 1.5 | once | 5 | 2895 | 60.7 |  | 68.6 |  |  |  | 93.6 |  | 570 | 0.45 | 0.0 |
| Idle_Break_1 | 1.0 | once | 1 | 262 | 74.4 |  |  |  |  |  |  |  | 350 | 0.1 | 0.0 |
| Run | 0.5 | loop | 12 | 2083 | 4.0 |  | 12.0 | 80.0 | 70.0 | 70.0 | 70.0 |  | 495 | 0.23 | 0.0 |
| Sit | 0.0 | loop | 9 | 11 |  |  |  |  |  |  |  |  |  |  |  |
| Idle_Sound | 1.0 | loop | 2 | 270 | 10.0 |  |  |  |  |  |  |  | 30 | 0.25 | 0.0 |

**Prickler**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Roar | 1.0 | loop | 5 | 1722 | 5.0 |  |  | 61.5 |  |  | 80.0 | 10.0 | 546 | 0.53 | 0.0 |
| Lunge | 1.0 | loop | 8 | 2485 | 5.0 |  |  | 61.5 | 100.0 |  | 80.0 | 10.0 | 546 | 0.53 | 0.0 |
| Run | 0.5 | loop | 7 | 1157 | 10.0 |  | 10.0 | 50.0 | 112.0 |  | 50.0 |  | 692 | 0.18 | 0.0 |
| Idle | 2.0 | loop | 3 | 294 |  |  |  |  |  |  | 10.0 |  | 15 |  | 0.0 |
| Attack | 0.583 | once | 2 | 243 | 59.8 |  |  | 50.9 |  |  |  |  | 974 | 0.53 | 0.0 |
| Hidden | 0.0 | hold | 1 | 1 |  |  |  |  |  |  |  |  |  |  |  |

**Quakeosaurus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Dance | 1.0 | loop | 8 | 1646 | 51.8 | 20.8 | 75.0 | 71.3 |  |  |  | 22.5 | 224 | 0.2 | 0.0 |
| Walk | 2.0 | loop | 9 | 1973 | 10.0 | 10.0 | 30.0 | 10.0 | 30.0 |  |  |  | 47 | 1.93 | 0.0 |
| Run | 1.0 | loop | 10 | 2301 | 10.0 | 10.0 | 28.0 | 30.0 | 72.0 |  |  | 10.0 | 225 | 0.1 | 0.0 |
| Swim | 2.0 | loop | 7 | 992 | 30.0 | 30.0 |  | 30.0 |  |  |  |  | 47 | 1.6 | 0.0 |
| Bite | 0.5 | loop | 3 | 366 | 45.9 | 50.6 |  |  |  |  |  | 47.3 | 752 | 0.23 | 0.0 |
| Claw | 1.25 | loop | 8 | 2513 | 34.0 | 33.7 | 113.9 | 45.3 |  |  |  | 14.1 | 408 | 0.85 | 0.0 |
| Roar | 2.0 | loop | 8 | 4531 | 103.3 | 88.6 | 63.9 | 31.6 |  |  |  | 24.1 | 526 | 0.1 | 0.0 |
| Idle_Break_1 | 0.5 | once | 2 | 168 | 7.5 |  |  |  |  |  |  | 27.5 | 152 | 0.38 | 0.0 |
| Fishing | 0.0 | loop | 4 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| Catch | 1.0 | loop | 4 | 482 | 32.1 | 28.4 | 10.1 |  |  |  |  | 45.1 | 385 | 0.65 | 22.5 |
| Idle | 2.0 | loop | 6 | 377 | 8.0 |  | 8.0 | 8.0 |  |  |  |  | 13 | 0.68 | 0.0 |
| Sit | 0.0 | hold | 10 | 13 |  |  |  |  |  |  |  |  |  |  |  |

**Raydiate**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Swim | 1.0 | loop | 7 | 1457 |  |  | 75.8 |  |  |  |  |  | 224 | 0.15 | 0.0 |
| Idle | 3.0 | loop | 7 | 975 |  |  | 25.6 |  |  |  |  |  | 26 | 0.5 | 0.0 |
| Land_Flop | 0.5 | loop | 7 | 1100 |  |  | 95.0 |  |  |  |  |  | 562 | 0.38 | 0.0 |
| Barrel_Roll | 0.5 | loop | 1 | 6 |  |  |  |  |  |  |  |  | 720 |  | 0.0 |
| Explosion_Timer | 0.25 | loop | 1 | 21 |  |  |  |  |  |  |  |  | 0 |  |  |
| Death | 0.75 | loop | 1 | 101 |  |  |  |  |  |  |  |  | 0 |  |  |

**Shaftosaurus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| new | 0.0 | hold | 9 | 10 |  |  |  |  |  |  |  |  |  |  |  |
| new2 | 3.0 | once | 1 | 806 |  |  |  |  |  |  |  |  | 150 |  | 0.0 |
| Dance | 1.0 | loop | 5 | 1394 | 54.0 |  | 28.1 | 86.2 |  |  |  |  | 314 | 0.85 | 0.0 |
| Walk | 2.0 | loop | 10 | 4801 |  | 20.0 | 30.0 | 30.0 |  |  |  |  | 94 | 0.75 | 0.0 |
| Attack | 0.75 | once | 7 | 1086 | 33.8 |  | 60.0 | 110.2 |  |  |  |  | 2834 | 0.6 | 0.0 |
| Idle | 2.0 | loop | 3 | 423 |  |  | 2.5 | 20.0 |  |  |  |  | 31 | 1.75 | 0.0 |
| Idle_Break_1 | 1.0 | once | 2 | 360 | 50.8 | 22.5 |  |  |  |  |  |  | 223 | 0.88 | 0.0 |

**Sundile**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Bask | 2.0 | loop | 15 | 552 |  |  | 5.0 |  |  |  |  | 10.0 | 15 | 0.15 | 0.0 |
| Pose | 0.0 | loop | 13 | 14 |  |  |  |  |  |  |  |  |  |  |  |
| Walk | 1.0 | loop | 16 | 6162 | 25.0 |  | 140.4 | 45.3 | 112.4 | 140.4 |  | 5.0 | 1498 | 0.8 | 0.0 |
| Attack | 0.417 | once | 2 | 189 |  |  |  |  |  |  |  | 64.4 | 1051 |  | 0.0 |
| Idle | 2.0 | loop | 5 | 760 | 12.0 |  | 8.0 | 40.0 |  |  |  |  | 63 | 1.7 | 0.0 |

**Sunkocanthus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Swim | 0.5 | loop | 6 | 537 |  |  | 70.0 |  |  |  |  |  | 414 | 0.38 | 0.0 |
| Land | 0.5 | loop | 6 | 534 |  |  | 147.5 |  |  |  |  |  | 1463 | 0.05 | 147.5 |
| attack | 0.25 | loop | 1 | 67 |  |  | 55.0 |  |  |  |  |  | 598 | 0.05 | 0.0 |

**Trekjara**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| IdleSound | 0.75 | once | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| preen | 1.5 | once | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| Fly | 1.0 | loop | 12 | 2154 | 20.0 | 20.4 |  | 59.8 |  |  | 66.4 | 2.5 | 199 | 0.12 | 0.0 |
| GroundFly | 0.75 | loop | 11 | 1738 | 7.5 | 7.7 |  | 39.9 |  |  | 125.0 |  | 499 | 0.6 | 0.0 |
| Attack2 | 1.0 | once | 2 | 353 | 53.1 | 38.5 |  |  |  |  |  |  | 281 | 0.62 | 0.0 |
| Attack | 0.792 | once | 3 | 369 | 32.1 | 25.0 |  |  |  |  |  | 62.4 | 969 | 0.51 | 0.0 |
| Walk | 1.0 | loop | 10 | 3644 |  | 85.0 | 60.0 | 70.0 | 100.9 |  | 62.2 |  | 409 | 0.2 | 0.0 |
| Land Idle | 2.0 | loop | 9 | 809 | 7.5 | 7.7 |  | 35.7 |  |  |  |  | 54 | 1.65 | 0.0 |
| Dance | 0.75 | loop | 11 | 1295 | 47.9 | 65.0 |  |  |  |  | 67.8 |  | 353 | 0.6 | 0.0 |
| Sit | 0.0 | hold | 10 | 10 |  |  |  |  |  |  |  |  |  |  |  |

**Whirlterror**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| animation.model.new | 0.0 | hold | 2 | 4 |  |  |  |  |  |  |  |  |  |  |  |
| animation.model.new2 | 0.0 | hold | 6 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| animation | 0.0 | hold | 6 | 7 |  |  |  |  |  |  |  |  |  |  |  |
| Swim | 1.0 | loop | 6 | 1210 | 25.1 |  | 30.0 | 82.0 |  |  |  |  | 251 | 0.88 | 0.0 |
| Dash | 0.5 | loop | 7 | 457 |  |  | 15.0 | 60.0 |  |  |  |  | 355 | 0.08 | 0.0 |
| Bite | 0.5 | loop | 2 | 214 | 27.0 |  |  |  |  |  |  | 60.3 | 1378 | 0.4 | 0.0 |
| Flop | 0.5 | loop | 7 | 997 | 20.0 |  | 20.0 | 55.0 |  |  |  | 30.0 | 622 | 0.05 | 0.0 |
| Swirling Overlay | 1.0 | loop | 1 | 6 |  |  |  |  |  |  |  |  | 360 |  | 0.0 |

## Nublar: all clips


**brachiosaurus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| misc.idle | 8 | loop | 29 | 31 |  | 6.0 | 8.0 | 30.0 |  | 5.0 | 10.0 |  | 24 | 6.2 | 0.0 |
| idle2 | 5.042 | once | 15 | 49 | 10.1 | 13.7 | 7.0 | 10.2 |  |  |  | 22.1 | 15 | 4.09 | 0.0 |
| move.walk | 4.042 | loop | 37 | 368 | 4.9 | 7.5 | 10.0 | 54.0 | 50.0 | 37.3 | 47.2 | 2.0 | 129 | 2.49 | 2.02 |
| run | 2.792 | loop | 35 | 321 | 5.0 | 15.0 | 12.3 | 70.0 | 50.0 | 59.8 | 57.8 | 5.0 | 386 | 1.74 | 4.53 |
| swim | 0 | loop | 25 | 30 |  |  |  |  |  |  |  |  |  |  |  |
| drink | 20.72 | once | 36 | 5536 | 29.3 | 57.3 | 22.0 | 28.0 | 17.2 | 50.0 | 78.6 | 26.0 | 117 | 3.25 | 6.12 |
| eatingtall2 | 6.458 | loop | 32 | 290 | 42.2 | 15.1 | 3.0 | 31.0 | 2.8 | 14.1 | 13.0 | 27.4 | 60 | 3.93 | 0.0 |
| eat1 | 6.82 | loop | 12 | 775 | 18.5 | 15.2 |  |  |  |  |  | 26.0 | 88 | 2.76 | 0.03 |
| shakehead | 4.042 | loop | 14 | 448 | 30.2 | 24.5 | 9.7 |  |  |  |  | 15.0 | 81 | 2.41 | 0.0 |
| Stomp | 3 | loop | 33 | 344 | 12.5 | 29.5 | 32.1 | 44.8 | 20.0 | 32.5 | 67.0 | 21.9 | 197 | 2.02 | 0.0 |
| attack1 | 3.708 | loop | 34 | 317 | 67.4 | 56.7 | 17.4 | 117.2 | 15.0 | 24.1 | 32.3 |  | 157 | 1.83 | 0.0 |
| Neck Attack2 | 2.292 | loop | 31 | 204 | 54.4 | 52.1 | 10.0 | 38.0 | 32.1 | 32.1 | 27.3 |  | 434 | 1.18 | 0.0 |
| speak | 2 | once | 5 | 14 | 12.6 | 11.0 |  |  |  |  |  | 30.1 | 84 | 0.4 | 5.0 |
| roar | 9.5 | loop | 34 | 3752 | 17.0 | 26.0 | 60.7 | 46.4 | 31.6 | 41.9 | 78.5 | 28.0 | 1055 | 7.1 | 70.3 |
| sniffair | 10.042 | loop | 12 | 542 | 36.8 | 19.4 |  |  |  |  |  | 12.5 | 55 | 5.08 | 0.0 |
| call | 4.043 | loop | 11 | 453 | 24.5 | 22.1 |  |  |  |  |  | 45.2 | 230 | 0.8 | 17.43 |
| flinch | 3.125 | once | 20 | 214 | 67.8 | 30.1 | 16.6 | 25.5 |  | 19.0 | 39.0 |  | 184 | 0.43 | 0.0 |
| rest2 | 6.583 | hold | 34 | 213 | 20.6 | 28.9 | 21.0 | 28.9 | 59.8 | 63.0 | 89.5 |  | 186 | 0.48 | 67.01 |
| getup | 7 | hold | 34 | 206 | 22.9 | 28.9 | 21.0 | 24.6 | 59.8 | 63.0 | 89.5 |  | 83 | 6.5 | 67.01 |
| rest | 8.25 | hold | 35 | 230 | 22.9 | 71.3 | 21.0 | 36.5 | 59.8 | 63.0 | 89.5 |  | 185 | 0.48 | 67.01 |
| restidle | 1 | loop | 35 | 55 |  |  |  |  |  |  |  |  | 0 |  | 0.0 |
| dead | 8.25 | hold | 35 | 230 | 22.9 | 71.3 | 21.0 | 36.5 | 59.8 | 63.0 | 89.5 |  | 185 | 0.48 | 67.01 |
| tailwhip | 2.5 | loop | 35 | 2240 |  | 29.0 | 25.0 | 58.3 | 16.5 | 30.6 | 22.5 |  | 236 | 2.1 | 0.0 |
| sniffground | 14.708 | loop | 37 | 632 | 36.8 | 83.2 | 15.6 | 54.5 | 24.0 | 48.3 | 83.2 | 12.6 | 143 | 13.63 | 20.0 |
| Drinking2 | 21.792 | loop | 34 | 590 | 99.5 | 59.7 | 15.0 | 53.5 | 20.0 | 46.3 | 52.6 | 29.9 | 109 | 5.25 | 10.0 |
| lookright | 9.625 | once | 14 | 45 | 10.1 | 13.7 | 7.0 | 10.2 |  |  |  |  | 6 | 1.28 | 0.0 |
| lookleft | 9.625 | once | 14 | 45 | 10.1 | 13.7 | 7.0 | 10.2 |  |  |  |  | 6 | 1.35 | 0.0 |
| lowlevellookleft | 13 | once | 24 | 134 | 40.2 | 43.7 | 11.2 | 15.1 |  | 4.3 | 49.5 |  | 17 | 11.38 | 0.0 |
| lowlevellookright | 13 | once | 24 | 134 | 40.2 | 43.7 | 11.2 | 15.1 |  | 4.3 | 49.5 |  | 17 | 11.38 | 0.0 |

**brachiosaurus_sorna**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| misc.idle | 8 | loop | 25 | 27 |  | 6.0 | 6.0 | 30.0 |  | 5.0 | 10.0 |  | 24 | 7.95 | 0.0 |
| move.walk | 4.042 | loop | 34 | 340 | 4.9 | 7.5 | 10.0 | 54.0 | 50.0 | 37.3 | 47.2 | 2.0 | 129 | 2.49 | 2.02 |
| run | 2.792 | loop | 32 | 291 | 5.0 | 15.0 | 2.5 | 70.0 | 50.0 | 59.8 | 57.8 | 5.0 | 386 | 1.58 | 4.53 |
| drink | 20.72 | loop | 34 | 5099 | 29.3 | 57.3 | 22.0 | 28.0 | 17.2 | 50.0 | 78.6 | 26.0 | 117 | 3.25 | 6.12 |
| eatingtall2 | 6.458 | loop | 29 | 267 | 42.2 | 15.1 | 3.0 | 31.0 | 2.8 | 14.1 | 13.0 | 27.4 | 60 | 3.96 | 0.0 |
| eat1 | 6.82 | loop | 12 | 775 | 18.5 | 15.2 |  |  |  |  |  | 26.0 | 88 | 2.76 | 0.03 |
| shakehead | 4 | loop | 14 | 469 | 30.3 | 24.5 | 9.6 |  |  |  |  | 15.0 | 81 | 2.38 | 0.0 |
| Stomp | 3 | loop | 31 | 334 | 12.5 | 29.5 | 32.1 | 44.8 | 20.0 | 32.5 | 67.0 | 21.9 | 197 | 2.02 | 0.0 |
| attack1 | 2.667 | loop | 31 | 230 | 67.2 | 56.6 | 14.4 | 118.6 | 14.9 | 24.0 | 32.2 |  | 193 | 1.84 | 60.0 |
| Neck Attack2 | 2.292 | loop | 30 | 200 | 54.4 | 52.1 | 10.0 | 38.0 | 32.1 | 32.1 | 27.3 |  | 434 | 1.18 | 0.0 |
| speak | 2 | once | 4 | 11 | 12.6 | 11.0 |  |  |  |  |  | 30.1 | 84 | 0.4 | 5.0 |
| roar | 9.5 | loop | 34 | 3770 | 17.0 | 26.0 | 60.7 | 46.4 | 31.6 | 41.9 | 78.5 | 28.0 | 1055 | 7.1 | 70.3 |
| sniffair | 10.042 | loop | 12 | 542 | 36.8 | 19.4 |  |  |  |  |  | 12.5 | 55 | 5.08 | 0.0 |
| call | 4.043 | loop | 11 | 453 | 24.5 | 22.1 |  |  |  |  |  | 45.2 | 230 | 0.8 | 17.43 |
| lookleft | 1 | hold | 8 | 16 |  | 15.0 | 5.0 |  |  |  |  |  | 19 | 0.5 | 15.0 |
| lookright | 1 | hold | 8 | 16 |  | 15.0 | 5.0 |  |  |  |  |  | 19 | 0.5 | 15.0 |
| flinch | 3.125 | once | 20 | 214 | 67.8 | 30.1 | 16.6 | 25.5 |  | 19.0 | 39.0 |  | 184 | 0.43 | 0.0 |
| rest2 | 6.583 | hold | 33 | 208 | 20.6 | 28.9 | 21.0 | 28.9 | 59.8 | 63.0 | 89.5 |  | 186 | 0.48 | 67.01 |
| getup | 7 | hold | 33 | 201 | 22.9 | 28.9 | 21.0 | 24.6 | 59.8 | 63.0 | 89.5 |  | 83 | 6.5 | 67.01 |
| rest | 8.25 | hold | 34 | 225 | 22.9 | 71.3 | 21.0 | 36.5 | 59.8 | 63.0 | 89.5 |  | 185 | 6.25 | 67.01 |
| tailwhip | 2.5 | loop | 32 | 2057 |  | 29.0 | 25.0 | 58.3 | 16.5 | 30.6 | 22.5 |  | 236 | 2.1 | 0.0 |
| sniffground | 14.708 | loop | 36 | 629 | 36.8 | 83.2 | 15.6 | 54.5 | 24.0 | 48.3 | 83.2 | 12.6 | 143 | 13.63 | 8.39 |
| Drinking2 | 21.792 | loop | 30 | 523 | 99.5 | 59.7 | 15.0 | 53.5 | 20.0 | 46.3 | 52.6 | 29.9 | 109 | 5.25 | 10.0 |
| dead | 8.25 | hold | 34 | 225 | 22.9 | 71.3 | 21.0 | 36.5 | 59.8 | 63.0 | 89.5 |  | 185 | 6.25 | 67.01 |

**dilophosaurus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.333 | loop | 30 | 530 | 16.9 | 15.0 | 15.1 | 11.0 | 58.3 | 143.1 | 19.0 |  | 594 | 0.43 | 0.0 |
| run | 1 | loop | 33 | 491 | 13.9 | 20.6 | 9.6 | 8.6 | 80.7 | 148.9 | 6.7 |  | 791 | 0.45 | 0.0 |
| swim | 1.667 | loop | 31 | 574 | 9.1 | 31.2 | 17.5 | 34.6 | 93.0 | 105.7 | 20.0 |  | 370 | 1.44 | 0.0 |
| attack1 | 0.917 | once | 11 | 139 | 23.0 | 39.0 | 7.2 | 7.0 |  |  |  | 50.6 | 679 | 0.25 | 0.0 |
| flinch | 0.71 | once | 27 | 162 | 7.4 | 14.6 | 5.1 | 44.7 | 16.5 | 21.8 | 45.2 | 24.0 | 531 | 0.03 | 0.74 |
| call | 2.5 | once | 19 | 278 | 53.3 | 41.5 | 8.9 | 8.4 |  |  | 57.0 | 46.7 | 233 | 0.58 | 0.0 |
| call2 | 1.75 | once | 16 | 236 | 44.2 | 24.0 | 21.3 | 43.9 |  |  | 40.4 | 40.4 | 347 | 0.93 | 1.5 |
| eat1 | 3.583 | hold | 26 | 776 | 23.7 | 32.1 | 31.2 | 25.1 | 28.5 | 55.1 | 29.0 | 31.5 | 295 | 1.03 | 0.0 |
| drink | 3.958 | once | 20 | 1039 | 61.8 | 55.9 | 21.7 | 22.0 | 8.5 | 25.3 |  | 42.6 | 150 | 3.18 | 0.0 |
| spit | 1.917 | once | 28 | 442 | 51.0 | 59.4 | 24.9 | 27.3 |  |  |  | 78.4 | 576 | 1.11 | 0.0 |
| dead | 1.417 | hold | 31 | 562 | 39.8 | 40.0 | 84.0 | 38.5 | 94.0 | 153.8 | 48.3 |  | 686 | 0.56 | 152.8 |
| head_shake | 2.042 | once | 14 | 359 | 49.5 | 16.6 | 2.0 | 9.9 |  |  |  | 17.3 | 419 | 0.13 | 0.0 |
| speak | 1.857 | loop | 12 | 204 | 21.0 | 8.0 | 8.8 | 19.6 |  |  |  | 11.9 | 252 | 1.0 | 0.37 |
| speak2 | 1.5 | once | 7 | 29 | 24.0 | 14.1 |  |  |  |  |  | 25.2 | 111 | 0.65 | 0.0 |
| sniffground | 6.29 | loop | 24 | 1567 | 12.8 | 35.9 | 22.1 | 23.5 | 13.6 | 48.9 | 32.9 |  | 162 | 0.7 | 0.0 |
| sniffair | 4.542 | loop | 100 | 3364 | 9.6 | 36.5 | 30.8 | 39.3 |  | 11.6 | 56.1 | 10.3 | 232 | 3.54 | 7.42 |
| lookleft | 0.458 | hold | 4 | 10 | 9.0 | 17.0 |  |  |  |  |  |  | 73 | 0.13 | 17.0 |
| lookright | 0.458 | hold | 4 | 10 | 9.0 | 17.0 |  |  |  |  |  |  | 73 | 0.13 | 17.0 |
| scratch | 4.625 | loop | 100 | 2796 | 30.9 | 24.8 | 18.3 | 25.3 |  | 1.6 | 135.0 |  | 489 | 0.18 | 7.48 |
| rest | 2.88 | hold | 94 | 3766 | 18.5 | 35.8 | 23.9 | 20.7 | 89.6 | 101.9 | 49.5 |  | 275 | 0.68 | 87.02 |
| misc.idle | 3.542 | loop | 6 | 108 | 6.0 | 2.0 | 1.0 | 2.0 |  |  | 6.0 |  | 6 | 3.39 | 0.3 |
| sleep | 1.917 | loop | 38 | 855 | 28.2 | 34.3 | 20.0 | 31.5 | 6.2 | 14.4 | 15.4 |  | 121 | 0.55 | 34.32 |
| injured | 0.917 | once | 24 | 352 | 63.3 | 28.9 | 15.4 | 15.8 | 16.0 | 16.2 | 26.3 |  | 474 | 0.0 | 0.0 |
| sniffair_2 | 3.8 | once | 27 | 135 | 8.0 | 6.4 | 5.4 | 6.3 | 2.7 | 1.7 | 14.0 | 5.4 | 35 | 0.87 | 0.02 |
| curious | 4.917 | once | 13 | 533 | 20.1 | 14.9 | 19.5 | 16.1 |  |  |  | 7.5 | 112 | 1.88 | 0.76 |
| fold_frill | 3.583 | once | 12 | 72 |  |  |  |  |  |  |  |  | 183 |  | 73.47 |
| yawn | 3 | once | 27 | 127 | 9.4 | 6.5 | 3.6 | 4.8 | 5.7 | 6.0 | 25.4 | 49.2 | 131 | 1.9 | 0.04 |
| sneeze | 1.6 | once | 27 | 307 | 12.2 | 10.4 | 15.5 | 32.9 | 7.0 | 14.3 | 46.5 | 26.4 | 360 | 0.7 | 0.09 |
| shakebody | 1.917 | once | 10 | 98 | 10.0 | 10.0 | 3.2 | 2.1 |  |  | 13.3 |  | 82 | 0.5 | 0.0 |
| nesting | 2.5 | loop | 19 | 74 |  | 6.0 | 6.0 | 6.0 | 51.8 | 100.1 | 34.0 |  | 382 | 1.38 | 0.0 |
| getup | 2.77 | hold | 94 | 3564 | 18.5 | 35.8 | 24.0 | 10.9 | 89.6 | 102.1 | 49.5 |  | 340 | 2.01 | 87.02 |
| jump/fall | 2 | loop | 17 | 21 |  | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 |  | 25 | 1.0 | 0.0 |

**gallimimus**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.875 | loop | 29 | 402 | 9.5 | 15.5 | 9.5 | 13.7 | 54.6 | 125.7 | 17.2 |  | 502 | 1.15 | 0.0 |
| run | 0.792 | loop | 67 | 994 | 16.4 | 17.7 | 8.8 | 14.3 | 62.8 | 151.8 | 30.5 |  | 1040 | 0.05 | 0.0 |
| swim | 1.5 | loop | 32 | 173 | 3.9 | 7.3 | 7.3 | 53.5 | 87.7 | 100.7 | 100.8 |  | 589 | 0.35 | 0.74 |
| attack1 | 1.042 | once | 22 | 142 | 23.1 | 38.8 | 13.2 | 23.0 |  |  | 53.6 | 50.6 | 679 | 0.25 | 0.0 |
| attack2 | 0.833 | once | 33 | 203 | 8.2 | 48.2 | 54.0 | 34.5 | 74.1 | 74.0 | 72.2 | 34.4 | 913 | 0.73 | 0.0 |
| calling | 2.625 | once | 30 | 158 | 33.6 | 16.9 | 12.3 | 28.0 | 19.9 | 8.4 | 40.4 | 54.1 | 116 | 0.88 | 0.0 |
| misc.idle | 0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| rest | 0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| restidle | 0 | loop | 8 | 8 |  |  |  |  |  |  |  |  |  |  |  |
| lookright | 2.375 | once | 20 | 79 | 16.9 | 16.9 | 11.2 | 14.6 |  |  | 36.6 |  | 121 | 2.08 | 0.0 |
| lookleft | 2.375 | once | 20 | 79 | 16.9 | 16.9 | 11.2 | 14.6 |  |  | 36.6 |  | 121 | 2.08 | 0.0 |
| sentry | 4.74 | hold | 67 | 522 | 32.2 | 22.4 | 21.8 | 45.7 | 18.0 | 5.0 | 55.4 |  | 337 | 2.28 | 0.0 |
| sniffair | 7.88 | loop | 67 | 5221 | 2.4 | 47.7 | 37.1 | 28.5 | 20.5 | 2.3 | 85.3 | 4.7 | 141 | 3.95 | 0.0 |
| flinch | 1.208 | once | 30 | 439 | 64.6 | 29.5 | 15.7 | 16.0 | 16.2 | 16.2 | 26.7 |  | 522 | 0.15 | 0.0 |
| startled | 3.708 | loop | 17 | 550 | 32.3 | 34.9 | 19.2 | 12.5 |  |  | 36.9 |  | 314 | 1.53 | 0.0 |
| drink | 5 | loop | 34 | 2338 | 20.8 | 36.0 | 36.1 | 10.5 | 33.6 | 15.9 | 63.9 |  | 192 | 4.45 | 0.0 |

**triceratops**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 3 | loop | 22 | 308 |  |  | 2.5 | 17.5 | 50.2 | 74.8 | 44.7 |  | 507 | 2.88 | 0.0 |
| Sprint | 0.917 | loop | 30 | 252 | 9.3 | 5.0 | 25.0 | 57.5 | 78.3 | 56.7 | 81.6 |  | 660 | 0.89 | 0.0 |
| swim | 4 | loop | 34 | 44 | 6.0 | 6.0 | 10.0 | 20.0 | 40.0 | 40.0 | 40.0 | 10.0 | 63 | 0.05 | 0.0 |
| drink | 7.083 | once | 15 | 548 | 19.7 | 11.6 | 6.9 | 2.2 |  | 15.3 | 36.0 | 12.6 | 43 | 3.18 | 0.0 |
| eat1 | 6.667 | once | 12 | 226 | 27.7 | 15.7 | 3.2 |  |  | 8.4 | 19.1 | 13.2 | 45 | 2.21 | 0.0 |
| ram | 0.958 | loop | 30 | 238 | 7.3 |  | 25.4 | 57.5 | 85.7 | 57.3 | 92.5 |  | 658 | 0.25 | 0.0 |
| ramwindup | 2 | loop | 11 | 59 | 17.3 | 20.8 |  | 3.3 |  | 23.1 | 56.0 | 22.6 | 201 | 0.5 | 0.0 |
| speak | 2.792 | once | 6 | 33 | 8.5 | 14.1 |  |  |  |  |  | 13.8 | 26 | 2.01 | 0.0 |
| call | 2.25 | once | 27 | 191 | 13.4 | 12.5 | 7.0 | 30.4 | 20.7 | 33.5 | 51.3 | 26.1 | 342 | 0.75 | 0.0 |
| sniffground | 6 | loop | 25 | 956 | 19.7 | 28.8 | 2.7 | 10.9 | 11.0 | 19.0 | 22.4 | 28.4 | 79 | 2.38 | 7.0 |
| dead | 2.25 | hold | 29 | 1242 |  | 13.9 | 59.2 | 32.5 | 56.6 | 50.7 | 61.9 | 24.0 | 346 | 0.73 | 57.74 |
| rest | 2.294 | hold | 32 | 447 | 30.7 | 22.4 | 21.0 | 36.2 | 60.0 | 51.2 | 79.1 | 24.8 | 229 | 0.25 | 74.52 |
| lookleft | 3.198 | loop | 2 | 41 |  | 22.0 |  |  |  |  |  |  | 70 | 2.67 | 0.02 |
| lookright | 3.198 | loop | 2 | 41 |  | 22.0 |  |  |  |  |  |  | 70 | 2.67 | 0.02 |
| roar | 3.542 | loop | 33 | 1086 | 45.2 | 34.8 | 9.1 | 52.8 | 12.8 | 19.6 | 35.0 | 29.4 | 295 | 1.88 | 30.45 |
| headshake | 3 | once | 4 | 96 | 65.0 | 23.6 |  |  |  |  |  | 2.8 | 334 | 1.33 | 0.0 |
| sniffair | 5 | once | 3 | 18 | 19.6 | 37.2 |  |  |  |  |  |  | 32 | 2.73 | 0.0 |
| attack2 | 1.042 | once | 3 | 15 | 20.3 | 33.2 |  |  |  |  |  |  | 167 | 0.51 | 0.0 |
| attack1 | 1 | loop | 2 | 8 | 23.3 | 31.7 |  |  |  |  |  |  | 218 | 0.5 | 0.0 |
| injured | 3.167 | once | 20 | 98 | 32.5 | 40.7 | 2.5 |  |  | 17.5 | 19.7 | 21.5 | 247 | 1.61 | 0.0 |
| misc.idle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| restidle | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |
| getup | 0 | loop | 0 | 0 |  |  |  |  |  |  |  |  |  |  |  |

**tyrannosaurus_rex**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.67 | loop | 89 | 1677 | 8.2 | 6.0 | 4.9 | 6.6 | 48.9 | 156.6 | 11.2 | 1.5 | 510 | 0.23 | 0.92 |
| run | 1.25 | loop | 90 | 1348 | 21.3 | 11.0 | 7.6 | 14.6 | 55.3 | 100.5 | 38.2 |  | 557 | 0.18 | 3.02 |
| swim | 6 | loop | 35 | 43 | 8.0 | 10.0 | 10.0 | 15.0 | 60.0 | 60.0 | 10.0 | 8.0 | 125 | 3.62 | 0.0 |
| jump/fall | 4 | loop | 29 | 32 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 25 | 1.55 | 0.0 |
| misc.idle | 3.542 | loop | 6 | 108 | 6.0 | 2.0 | 1.0 | 2.0 |  |  | 6.0 |  | 6 | 3.39 | 0.3 |
| turn_left | 0 | hold | 19 | 21 |  |  |  |  |  |  |  |  |  |  |  |
| turn_right | 0 | hold | 19 | 21 |  |  |  |  |  |  |  |  |  |  |  |
| lookleft | 2.5 | hold | 6 | 24 | 14.1 | 16.9 | 5.6 |  |  |  |  |  | 32 | 0.28 | 0.0 |
| lookright | 2.5 | hold | 6 | 24 | 14.1 | 16.9 | 5.6 |  |  |  |  |  | 32 | 0.28 | 0.0 |
| sniffair | 6 | loop | 85 | 2012 | 6.9 | 33.4 | 19.2 |  |  |  | 36.9 |  | 440 | 2.18 | 26.11 |
| sniffground | 7.583 | loop | 89 | 4843 | 5.6 | 23.4 | 15.1 | 19.3 | 4.0 | 17.2 | 19.8 |  | 61 | 1.05 | 0.0 |
| drink | 10 | loop | 93 | 8338 | 40.9 | 38.5 | 31.6 | 27.0 | 28.1 | 91.6 | 45.4 | 31.2 | 546 | 1.3 | 0.0 |
| eat1 | 7.5 | loop | 89 | 5652 | 20.2 | 31.4 | 21.6 | 10.4 | 35.8 | 88.5 | 62.3 | 23.6 | 1491 | 1.1 | 4.98 |
| eat2 | 3.875 | once | 13 | 137 | 36.1 | 41.4 | 37.4 | 12.4 |  |  |  | 34.6 | 238 | 1.78 | 0.0 |
| attack1 | 1 | once | 12 | 60 | 15.5 | 29.4 | 15.5 |  | 9.7 |  | 9.6 | 46.0 | 277 | 0.58 | 0.0 |
| attack2 | 2.89 | loop | 89 | 2181 | 34.3 | 49.9 | 28.1 | 20.4 | 20.6 | 24.1 | 50.8 | 48.4 | 253 | 1.23 | 0.5 |
| stalk | 4.16 | loop | 29 | 1200 | 7.1 | 7.4 | 6.0 | 5.7 | 67.2 | 127.3 | 16.4 |  | 237 | 2.41 | 1.39 |
| call | 2.71 | loop | 90 | 1621 | 29.0 | 22.2 | 18.8 | 16.3 |  |  |  | 47.5 | 88 | 2.38 | 0.12 |
| call_2 | 2.88 | loop | 89 | 2540 | 30.1 | 13.8 | 5.7 | 12.1 | 1.5 | 7.2 | 5.9 | 42.3 | 80 | 1.8 | 0.0 |
| roar | 12.06 | loop | 88 | 9074 | 57.7 | 29.6 | 18.0 | 22.2 | 31.5 | 109.6 | 58.8 |  | 406 | 0.43 | 2.95 |
| roar_2 | 3.92 | loop | 90 | 2284 | 8.7 | 14.8 | 9.0 | 5.1 |  |  | 19.9 | 40.9 | 140 | 0.3 | 0.58 |
| shakehead | 3.33 | loop | 90 | 2660 | 31.0 | 13.3 | 9.3 |  | 8.9 | 6.4 | 35.1 |  | 171 | 1.93 | 2.88 |
| deadpose | 0 | hold | 32 | 49 |  |  |  |  |  |  |  |  |  |  |  |
| dead | 0.958 | hold | 33 | 477 | 45.0 | 39.9 | 83.9 | 38.6 | 94.0 | 153.7 | 47.5 |  | 812 | 0.38 | 152.8 |
| restidle | 4.542 | loop | 95 | 285 | 2.0 | 2.0 |  | 4.0 |  |  |  |  | 3 | 3.54 | 3.64 |
| getup | 3.38 | hold | 95 | 2819 | 25.8 | 18.2 | 8.7 | 13.1 | 71.4 | 87.6 | 59.3 |  | 234 | 2.45 | 71.29 |
| rest | 3.96 | hold | 90 | 3196 | 19.2 | 17.9 | 8.8 | 13.1 | 71.4 | 87.3 | 59.5 |  | 198 | 1.03 | 71.29 |
| scratch | 5.625 | loop | 89 | 4574 | 20.8 | 34.2 | 8.9 | 8.7 | 7.4 | 10.2 | 120.4 | 3.1 | 319 | 0.58 | 3.14 |
| scratch_2 | 4.583 | loop | 95 | 4542 | 36.5 | 19.3 | 18.3 | 5.9 | 1.5 | 6.5 | 135.6 | 2.5 | 366 | 0.4 | 0.51 |
| shakebody | 2.5 | once | 10 | 98 | 9.9 | 10.0 | 3.3 | 2.2 |  |  | 13.5 |  | 65 | 1.38 | 0.0 |
| speak | 2.958 | loop | 95 | 2301 | 22.9 | 8.9 | 2.5 | 8.8 | 4.6 | 9.0 | 66.0 | 32.0 | 137 | 1.28 | 0.63 |
| nesting | 2.5 | loop | 17 | 73 | 8.0 | 6.0 | 6.0 | 6.0 | 51.8 | 100.1 | 34.0 |  | 382 | 1.23 | 0.0 |
| sneeze | 4.708 | loop | 97 | 6091 | 16.6 | 34.3 | 25.1 | 25.9 | 1.6 | 19.7 | 42.6 | 24.1 | 554 | 3.06 | 2.08 |
| flinch | 1.417 | once | 23 | 331 | 65.3 | 29.6 | 15.7 | 16.1 | 16.0 | 16.2 | 26.5 |  | 316 | 0.0 | 0.0 |
| yawn | 4.6 | once | 16 | 74 | 13.0 | 7.1 | 1.0 |  | 0.1 | 1.8 | 6.7 | 42.5 | 79 | 3.17 | 0.04 |

**tyrannosaurus_rex_male**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.67 | loop | 89 | 1626 | 8.2 | 6.0 | 4.9 | 6.6 | 47.4 | 158.5 | 11.2 | 1.5 | 515 | 0.23 | 0.92 |
| run | 1.25 | loop | 89 | 1344 | 21.3 | 11.0 | 7.6 | 14.6 | 55.3 | 100.5 | 38.2 |  | 557 | 0.18 | 3.02 |
| swim | 6 | loop | 35 | 43 | 8.0 | 10.0 | 10.0 | 15.0 | 60.0 | 60.0 | 10.0 | 8.0 | 125 | 3.62 | 0.0 |
| jump/fall | 4 | loop | 29 | 32 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | 25 | 1.55 | 0.0 |
| misc.idle | 3.542 | loop | 6 | 108 | 6.0 | 2.0 | 1.0 | 2.0 |  |  | 6.0 |  | 6 | 3.39 | 0.3 |
| turn_left | 0 | hold | 19 | 21 |  |  |  |  |  |  |  |  |  |  |  |
| turn_right | 0 | hold | 19 | 21 |  |  |  |  |  |  |  |  |  |  |  |
| lookleft | 2.5 | hold | 6 | 24 | 14.1 | 16.9 | 5.6 |  |  |  |  |  | 32 | 0.28 | 0.0 |
| lookright | 2.5 | hold | 6 | 24 | 14.1 | 16.9 | 5.6 |  |  |  |  |  | 32 | 0.28 | 0.0 |
| sniffair | 6 | loop | 81 | 1416 | 6.9 | 33.4 | 19.2 |  |  |  |  |  | 50 | 2.18 | 0.09 |
| drink | 10 | loop | 93 | 8342 | 40.9 | 38.5 | 31.6 | 27.0 | 28.1 | 91.6 | 45.4 | 31.2 | 546 | 1.3 | 0.0 |
| sniffground | 7.583 | loop | 89 | 4844 | 5.6 | 23.4 | 15.1 | 19.3 | 4.0 | 17.2 | 19.8 |  | 61 | 1.05 | 0.0 |
| deadpose | 0 | hold | 32 | 49 |  |  |  |  |  |  |  |  |  |  |  |
| eat1 | 7.5 | loop | 89 | 5687 | 19.4 | 31.3 | 21.4 | 10.4 | 57.3 | 97.7 | 29.8 | 23.6 | 272 | 1.05 | 0.0 |
| eat2 | 3.875 | once | 13 | 137 | 36.1 | 41.4 | 37.4 | 12.4 |  |  |  | 34.6 | 238 | 1.78 | 0.0 |
| dead | 0.958 | hold | 33 | 477 | 45.0 | 39.9 | 83.9 | 38.6 | 94.0 | 153.7 | 47.5 |  | 812 | 0.38 | 152.8 |
| attack1 | 1 | once | 12 | 60 | 15.5 | 29.4 | 15.5 |  | 9.7 |  | 9.6 | 46.0 | 277 | 0.58 | 0.0 |
| attack2 | 2.89 | loop | 95 | 2350 | 34.3 | 49.9 | 28.1 | 20.4 | 20.6 | 24.1 | 50.8 | 48.4 | 253 | 1.26 | 0.5 |
| stalk | 4.16 | loop | 29 | 1145 | 7.1 | 7.4 | 6.0 | 5.7 | 67.2 | 127.3 | 16.4 |  | 237 | 2.41 | 1.39 |
| call | 2.71 | loop | 90 | 1621 | 29.0 | 22.2 | 18.8 | 16.3 |  |  |  | 47.5 | 88 | 2.38 | 0.12 |
| shakehead | 3.792 | loop | 95 | 2840 | 31.0 | 13.3 | 9.3 |  | 8.9 | 6.4 | 35.1 |  | 172 | 1.96 | 2.88 |
| getup | 3.38 | hold | 94 | 2816 | 25.8 | 18.2 | 8.7 | 13.1 | 71.4 | 87.6 | 59.3 |  | 234 | 2.45 | 71.29 |
| scratch_2 | 4.583 | loop | 95 | 4544 | 36.5 | 19.3 | 18.3 | 5.9 | 1.5 | 6.5 | 135.6 | 2.5 | 366 | 0.4 | 0.51 |
| rest | 3.96 | hold | 94 | 3506 | 25.8 | 17.9 | 8.8 | 13.1 | 71.4 | 87.3 | 59.5 |  | 198 | 1.0 | 71.29 |
| restidle | 4.542 | loop | 95 | 285 | 2.0 | 2.0 |  | 4.0 |  |  |  |  | 3 | 3.54 | 3.64 |
| nesting | 2.5 | loop | 17 | 73 | 8.0 | 6.0 | 6.0 | 6.0 | 51.8 | 100.1 | 34.0 |  | 382 | 1.23 | 0.0 |
| scratch | 6.67 | loop | 95 | 5218 | 59.7 | 21.4 | 7.7 | 10.3 | 4.0 | 5.2 | 132.9 | 5.1 | 602 | 6.02 | 1.37 |
| speak | 2.958 | loop | 95 | 2301 | 22.9 | 8.9 | 2.5 | 8.8 | 4.6 | 9.0 | 66.0 | 32.0 | 137 | 1.28 | 0.63 |
| roar_2 | 3.92 | loop | 90 | 2284 | 8.7 | 14.8 | 9.0 | 5.1 |  |  | 19.9 | 40.9 | 140 | 0.3 | 0.58 |
| flinch | 1.417 | once | 24 | 334 | 65.3 | 29.6 | 15.7 | 16.1 | 16.0 | 16.2 | 26.5 |  | 316 | 0.0 | 0.0 |
| shakebody | 2.5 | once | 10 | 98 | 9.9 | 10.0 | 3.3 | 2.2 |  |  | 13.5 |  | 65 | 1.38 | 0.0 |
| call_2 | 2.88 | loop | 89 | 2540 | 30.1 | 13.8 | 5.7 | 12.1 | 1.5 | 7.2 | 5.9 | 42.3 | 80 | 1.8 | 0.0 |
| roar | 12.06 | loop | 82 | 9038 | 57.7 | 29.6 | 18.0 | 22.2 | 31.5 | 109.6 | 58.8 |  | 406 | 0.43 | 2.95 |
| sneeze | 4.708 | loop | 97 | 6106 | 16.6 | 34.3 | 25.1 | 25.9 | 1.6 | 19.7 | 42.6 | 24.1 | 554 | 3.06 | 2.08 |
| yawn | 4.6 | once | 17 | 77 | 13.0 | 7.1 | 1.0 |  | 0.1 | 1.8 | 6.7 | 42.5 | 79 | 3.17 | 0.04 |

**velociraptor**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.33 | loop | 112 | 1511 |  | 11.5 | 6.8 | 8.0 | 41.8 | 157.2 | 12.4 |  | 639 | 1.18 | 2.66 |
| run | 0.75 | loop | 111 | 1714 | 4.7 | 12.9 | 13.5 | 20.4 | 74.3 | 134.3 | 18.8 | 2.8 | 877 | 0.62 | 5.06 |
| speak | 2.958 | loop | 53 | 1351 | 19.8 | 8.9 | 2.5 | 8.8 |  |  | 66.0 | 32.0 | 137 | 0.93 | 0.63 |
| speak_2 | 1.125 | once | 17 | 63 | 23.9 | 13.7 | 5.1 | 13.2 |  |  | 12.5 | 25.2 | 130 | 0.5 | 0.0 |
| right_claw_down | 0.5 | once | 1 | 2 |  |  |  |  |  | 60.2 |  |  | 361 |  | 60.23 |
| left_claw_down | 0.5 | once | 1 | 2 |  |  |  |  |  | 60.2 |  |  | 361 |  | 60.23 |
| swim | 4 | loop | 24 | 38 |  | 14.9 | 20.0 | 20.0 | 60.0 | 60.0 |  |  | 94 | 1.07 | 0.0 |
| lookaround | 5.458 | once | 18 | 396 | 12.2 | 23.4 | 15.7 | 15.1 |  |  | 22.3 | 5.5 | 99 | 1.53 | 0.0 |
| attack1 | 1.5 | loop | 14 | 80 | 32.1 | 39.7 | 28.7 | 22.4 |  |  | 57.1 | 38.3 | 231 | 0.62 | 1.0 |
| dead | 1.75 | hold | 31 | 253 | 48.0 | 39.0 | 85.7 | 25.5 | 94.8 | 55.9 | 39.0 | 22.6 | 459 | 0.78 | 92.49 |
| sniffair | 5.792 | loop | 112 | 4244 | 5.8 | 20.8 | 57.2 | 23.0 |  | 27.0 | 44.9 | 11.8 | 156 | 0.8 | 0.0 |
| jump/fall | 2 | loop | 18 | 22 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 |  | 25 | 0.48 | 0.0 |
| turn_left | 0 | hold | 12 | 13 |  |  |  |  |  |  |  |  |  |  |  |
| nesting | 2.5 | loop | 17 | 73 | 8.0 | 6.0 | 6.0 | 6.0 | 51.8 | 100.1 | 34.0 |  | 382 | 1.23 | 0.0 |
| drink | 6.583 | loop | 112 | 6278 | 25.5 | 32.4 | 33.1 | 27.9 | 34.0 | 79.8 | 82.9 | 22.1 | 315 | 5.43 | 2.42 |
| turn_right | 0 | hold | 13 | 15 |  |  |  |  |  |  |  |  |  |  |  |
| lookleft | 0.542 | hold | 6 | 12 | 7.5 | 25.0 | 7.5 |  |  |  |  |  | 83 | 0.18 | 25.0 |
| eat1 | 4 | once | 33 | 716 |  | 53.9 | 38.8 | 37.2 | 33.2 | 63.7 | 83.6 | 38.9 | 706 | 3.15 | 40.25 |
| sneeze | 4.62 | loop | 112 | 1918 | 17.2 | 34.9 | 26.7 | 25.5 |  |  |  | 24.9 | 173 | 3.01 | 1.39 |
| lookright | 4.333 | hold | 6 | 12 | 7.5 | 25.0 | 7.5 |  |  |  |  |  | 83 | 0.18 | 25.0 |
| pounce | 2.625 | once | 33 | 1122 | 42.0 | 62.6 | 44.7 | 41.7 | 94.2 | 143.1 | 73.9 | 46.8 | 1198 | 0.8 | 15.0 |
| startled | 3.708 | loop | 17 | 550 | 32.3 | 34.9 | 19.2 | 12.5 |  |  | 36.9 |  | 314 | 1.53 | 0.0 |
| misc.idle | 3.708 | loop | 17 | 550 | 32.3 | 34.9 | 19.2 | 12.5 |  |  | 36.9 |  | 314 | 1.53 | 0.0 |
| roar | 2.75 | loop | 24 | 461 | 40.5 | 27.2 | 33.0 | 25.6 |  |  | 54.6 | 40.3 | 348 | 1.58 | 0.0 |
| rest | 1.375 | hold | 24 | 316 |  | 34.0 | 21.1 | 23.9 | 76.4 | 88.9 | 52.6 |  | 382 | 1.25 | 76.45 |
| restidle | 0 | hold | 23 | 33 |  |  |  |  |  |  |  |  |  |  |  |
| scratch | 1.75 | loop | 30 | 246 | 10.1 | 21.0 | 22.1 | 23.1 | 78.7 | 115.7 | 55.8 | 15.0 | 686 | 0.1 | 17.0 |
| flinch | 1.417 | once | 22 | 312 | 65.3 | 29.6 | 15.7 | 16.1 | 16.0 | 16.2 | 26.5 |  | 316 | 0.0 | 0.0 |
| shakehead | 4.333 | loop | 112 | 3485 | 28.6 | 28.5 | 20.3 | 31.9 |  | 3.4 | 59.1 | 13.0 | 310 | 1.5 | 0.0 |
| headshake | 3.792 | loop | 61 | 2484 | 31.0 | 13.3 | 9.3 |  | 8.9 | 6.4 | 35.1 |  | 172 | 1.93 | 2.88 |
| sleep | 2.75 | hold | 25 | 266 |  | 41.3 | 88.4 | 34.9 | 76.4 | 38.9 | 46.2 |  | 137 | 0.65 | 86.75 |
| sniffground | 5.5 | loop | 112 | 4331 | 30.2 | 42.3 | 25.0 | 18.3 | 17.2 | 23.9 | 56.8 |  | 163 | 3.6 | 1.04 |
| attack2 | 1.708 | loop | 112 | 1949 | 50.3 | 15.8 | 19.5 | 18.6 | 13.0 | 15.1 | 101.8 | 16.5 | 501 | 1.28 | 3.75 |
| shakebody | 1.917 | once | 10 | 98 | 10.0 | 10.0 | 3.2 | 2.1 |  |  | 13.3 |  | 82 | 0.5 | 0.0 |
| stalk | 2.5 | loop | 112 | 2880 | 5.2 | 8.3 | 5.6 | 3.9 | 50.8 | 158.3 | 7.2 |  | 354 | 0.93 | 0.5 |
| sniffair_2 | 3.8 | once | 26 | 131 | 8.0 | 6.4 | 5.4 | 6.3 | 2.7 | 1.7 | 14.0 | 5.4 | 35 | 0.87 | 0.02 |
| yawn | 4.6 | once | 16 | 78 | 13.0 | 7.1 | 1.0 |  | 0.1 | 1.8 | 6.7 | 42.5 | 79 | 3.17 | 0.04 |

**velociraptor_sorna**

| Clip | Length s | Ends | Bones | Keys | Head | Neck | Body | Tail | Leg | Foot | Arm | Jaw | Top speed | Fastest at s | Seam |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| move.walk | 1.33 | loop | 112 | 1511 |  | 11.5 | 6.8 | 8.0 | 41.8 | 157.2 | 12.4 |  | 639 | 1.18 | 2.66 |
| run | 0.75 | loop | 110 | 1708 | 4.7 | 12.9 | 13.5 | 20.4 | 74.3 | 134.3 | 18.8 | 2.8 | 877 | 0.62 | 5.06 |
| speak | 1.125 | once | 17 | 63 | 23.9 | 13.7 | 5.1 | 13.2 |  |  | 12.5 | 25.2 | 130 | 0.5 | 0.0 |
| speak_2 | 1.125 | once | 17 | 63 | 23.9 | 13.7 | 5.1 | 13.2 |  |  | 12.5 | 25.2 | 130 | 0.5 | 0.0 |
| right_claw_down | 0.5 | once | 1 | 2 |  |  |  |  |  | 60.2 |  |  | 361 |  | 60.23 |
| left_claw_down | 0.5 | once | 1 | 2 |  |  |  |  |  | 60.2 |  |  | 361 |  | 60.23 |
| swim | 4 | loop | 24 | 38 |  | 14.9 | 20.0 | 20.0 | 60.0 | 60.0 |  |  | 94 | 1.07 | 0.0 |
| lookaround | 5.458 | once | 17 | 354 |  | 23.4 | 15.7 | 15.1 |  |  | 22.3 | 5.5 | 99 | 1.53 | 0.0 |
| attack1 | 1.5 | loop | 14 | 80 | 32.1 | 39.7 | 28.7 | 22.4 |  |  | 57.1 | 38.3 | 231 | 0.62 | 1.0 |
| dead | 1.75 | hold | 31 | 253 | 48.0 | 39.0 | 85.7 | 25.5 | 94.8 | 55.9 | 39.0 | 22.6 | 459 | 0.78 | 92.49 |
| sniffair | 5.792 | loop | 111 | 4238 | 5.8 | 20.8 | 57.2 | 23.0 |  | 27.0 | 44.9 | 11.8 | 156 | 0.8 | 0.0 |
| jump/fall | 2 | loop | 17 | 21 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 | 4.0 |  | 25 | 0.48 | 0.0 |
| turn_left | 0 | hold | 12 | 13 |  |  |  |  |  |  |  |  |  |  |  |
| nesting | 2.5 | loop | 17 | 74 | 8.0 | 6.0 | 6.0 | 6.0 | 51.8 | 100.1 | 34.0 |  | 382 | 1.23 | 0.0 |
| drink | 6.66 | loop | 111 | 6337 | 25.5 | 32.4 | 33.1 | 27.9 | 34.0 | 79.8 | 82.9 | 22.1 | 315 | 5.41 | 2.42 |
| turn_right | 0 | hold | 13 | 15 |  |  |  |  |  |  |  |  |  |  |  |
| lookleft | 0.542 | hold | 6 | 12 | 7.5 | 25.0 | 7.5 |  |  |  |  |  | 83 | 0.18 | 25.0 |
| eat1 | 4 | once | 33 | 716 |  | 53.9 | 38.8 | 37.2 | 33.2 | 63.7 | 83.6 | 38.9 | 706 | 3.15 | 40.25 |
| sneeze | 4.66 | loop | 111 | 1889 | 17.3 | 34.8 | 26.6 | 25.2 |  |  |  | 25.0 | 171 | 3.08 | 1.39 |
| lookright | 4.333 | hold | 6 | 12 | 7.5 | 25.0 | 7.5 |  |  |  |  |  | 83 | 0.18 | 25.0 |
| pounce | 2.625 | once | 32 | 1109 | 42.0 | 62.6 | 44.7 | 41.7 | 94.2 | 143.1 | 73.9 | 46.8 | 1198 | 0.8 | 15.0 |
| startled | 3.708 | loop | 17 | 550 | 32.3 | 34.9 | 19.2 | 12.5 |  |  | 36.9 |  | 314 | 1.53 | 0.0 |
| roar | 2.75 | loop | 24 | 461 | 40.5 | 27.2 | 33.0 | 25.6 |  |  | 54.6 | 40.3 | 348 | 1.58 | 0.0 |
| rest | 1.375 | hold | 24 | 316 |  | 34.0 | 21.1 | 23.9 | 76.4 | 88.9 | 52.6 |  | 382 | 1.25 | 76.45 |
| scratch | 1.75 | loop | 30 | 246 | 10.1 | 21.0 | 22.1 | 23.1 | 78.7 | 115.7 | 55.8 | 15.0 | 686 | 0.1 | 17.0 |
| flinch | 1.417 | once | 22 | 312 | 65.3 | 29.6 | 15.7 | 16.1 | 16.0 | 16.2 | 26.5 |  | 316 | 0.0 | 0.0 |
| shakehead | 4.333 | loop | 111 | 3437 | 28.6 | 28.5 | 20.3 | 31.9 |  | 3.4 | 59.1 | 13.0 | 310 | 1.5 | 0.0 |
| headshake | 3.33 | loop | 62 | 2495 | 31.0 | 13.3 | 9.3 |  | 8.9 | 6.4 | 35.1 |  | 171 | 1.93 | 2.88 |
| sleep | 2.75 | hold | 25 | 266 |  | 41.3 | 88.4 | 34.9 | 76.4 | 38.9 | 46.2 |  | 137 | 0.65 | 86.75 |
| sniffground | 5.5 | loop | 111 | 4325 | 30.2 | 42.3 | 25.0 | 18.3 | 17.2 | 23.9 | 56.8 |  | 163 | 3.6 | 1.04 |
| attack2 | 1.708 | loop | 111 | 1943 | 50.3 | 15.8 | 19.5 | 18.6 | 13.0 | 15.1 | 101.8 | 16.5 | 501 | 1.28 | 3.75 |
| shakebody | 1.917 | once | 10 | 98 | 10.0 | 10.0 | 3.2 | 2.1 |  |  | 13.3 |  | 82 | 0.5 | 0.0 |

## SAURAMAX: all rig clips

The rig is split in three parts that play separate clips at the same time: head (3 bones), body (10) and tail (5). So a Spinosaurus can bite while its legs walk. One matrix per bone and tick.


**anky_body**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| call_1 | 20 | 0.95 | 10 | mud4:9 arm:9 mud:5 | 46 | 0.16 | 0.0 |
| call_2 | 26 | 1.25 | 10 | mud:0 torso:0 mud4:0 | 0 | 0.0 | 0.0 |
| call_3 | 71 | 3.5 | 10 | mud5:32 arm2:32 mud4:22 | 242 | 0.29 | 0.0 |
| dig_1 | 36 | 1.75 | 10 | mud4:50 arm:50 mud:6 | 343 | 0.83 | 0.0 |
| idle | 433 | 21.6 | 10 | mud4:24 arm:24 mud:3 | 143 | 0.34 | 0.0 |
| run | 21 | 1.0 | 10 | mud5:103 arm2:103 mud4:90 | 495 | 0.4 | 0.0 |
| tail_hit | 36 | 1.75 | 10 | mud4:35 arm:35 mud5:27 | 307 | 0.26 | 0.0 |
| tail_l | 36 | 1.75 | 10 | mud4:34 arm:34 mud5:26 | 387 | 0.17 | 0.0 |
| tail_r | 36 | 1.75 | 10 | mud5:33 arm2:33 mud4:26 | 284 | 0.34 | 0.0 |
| walk | 31 | 1.5 | 10 | mud4:40 arm:40 mud5:36 | 243 | 0.5 | 0.0 |

**anky_head**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| call_1 | 21 | 1.0 | 8 | spin3:22 spin4:22 mud8:22 | 115 | 0.85 | 0.0 |
| call_2 | 27 | 1.3 | 8 | mud8:4 jaw:4 spin:4 | 24 | 0.5 | 0.0 |
| call_3 | 72 | 3.55 | 8 | jaw:37 mud8:25 spin:25 | 390 | 0.01 | 0.0 |
| dig_1 | 36 | 1.75 | 8 | mud8:23 jaw:23 spin:23 | 95 | 0.09 | 0.0 |
| idle | 433 | 21.6 | 8 | mud8:19 jaw:19 spin:19 | 27 | 0.12 | 0.0 |
| run | 21 | 1.0 | 8 | neck:12 mud8:6 jaw:6 | 73 | 0.7 | 0.0 |
| tail_hit | 36 | 1.75 | 8 | jaw:46 mud8:28 spin4:28 | 291 | 0.23 | 0.5 |
| tail_l | 36 | 1.75 | 8 | jaw:50 spin2:39 mud8:39 | 266 | 0.31 | 0.0 |
| tail_r | 36 | 1.75 | 8 | jaw:50 spin4:39 mud8:39 | 266 | 0.31 | 0.0 |
| walk | 31 | 1.5 | 8 | mud8:7 jaw:7 spin:7 | 38 | 0.17 | 0.0 |

**anky_tail**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| call_1 | 20 | 0.95 | 5 | mud3:10 tail3:10 tail2:5 | 68 | 0.58 | 0.0 |
| call_2 | 26 | 1.25 | 5 | tail3:19 mud3:19 tail2:17 | 154 | 0.08 | 0.0 |
| call_3 | 71 | 3.5 | 5 | tail3:56 mud3:56 tail2:38 | 664 | 0.56 | 0.0 |
| dig_1 | 36 | 1.75 | 5 | mud3:19 tail3:19 tail2:14 | 110 | 0.34 | 0.0 |
| idle | 433 | 21.6 | 5 | mud3:10 tail3:10 tail2:5 | 13 | 0.34 | 0.0 |
| run | 21 | 1.0 | 5 | mud3:41 tail3:41 tail2:19 | 157 | 0.45 | 0.0 |
| tail_hit | 36 | 1.75 | 5 | mud3:57 tail3:57 tail2:37 | 594 | 0.26 | 0.0 |
| tail_l | 36 | 1.75 | 5 | mud3:137 tail3:137 tail2:83 | 1129 | 0.34 | 0.0 |
| tail_r | 36 | 1.75 | 5 | mud3:137 tail3:137 tail2:83 | 1129 | 0.34 | 0.0 |
| walk | 31 | 1.5 | 5 | mud3:51 tail3:51 tail2:16 | 171 | 0.7 | 0.0 |

**spino_body**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| bite | 13 | 0.6 | 10 | leg3:25 leg2:21 arm7:16 | 217 | 0.58 | 0.0 |
| broken | 26 | 1.25 | 10 | arm1:83 arm7:79 foot2:70 | 758 | 0.04 | 70.0 |
| call_1 | 161 | 8.0 | 10 | arm7:33 arm1:20 torso:9 | 102 | 0.01 | 0.0 |
| call_2 | 121 | 6.0 | 10 | arm7:55 arm1:52 torso:18 | 66 | 0.13 | 0.0 |
| call_3 | 121 | 6.0 | 10 | arm1:98 arm7:90 foot2:62 | 592 | 0.12 | 0.0 |
| call_4 | 76 | 3.75 | 10 | arm1:27 arm7:22 torso:11 | 97 | 0.05 | 0.0 |
| drink | 51 | 2.5 | 10 | arm7:51 arm1:46 leg:46 | 111 | 0.14 | 0.0 |
| eat | 36 | 1.75 | 10 | arm1:20 body:18 torso:18 | 84 | 0.46 | 0.0 |
| eat2 | 93 | 4.6 | 10 | arm1:62 leg2:62 arm7:61 | 482 | 0.93 | 0.0 |
| hurt | 11 | 0.5 | 10 | arm1:26 arm7:23 torso:7 | 173 | 0.2 | 0.0 |
| idle | 81 | 4.0 | 10 | arm1:10 arm7:8 body:2 | 8 | 0.82 | 0.0 |
| idle_broken | 41 | 2.0 | 10 | leg:18 leg2:17 foot2:17 | 92 | 0.3 | 0.0 |
| idle_crouch | 81 | 4.0 | 10 | torso:1 arm7:1 body:1 | 2 | 0.1 | 0.0 |
| idle_water | 101 | 5.0 | 10 | foot2:17 foot:16 arm7:10 | 10 | 0.7 | 0.0 |
| respect | 41 | 2.0 | 10 | torso:58 arm1:58 arm7:58 | 77 | 0.68 | 0.0 |
| run | 25 | 1.2 | 10 | leg:63 leg2:62 foot:56 | 338 | 0.12 | 0.3 |
| run_water | 31 | 1.5 | 10 | foot2:160 foot:152 leg4:97 | 506 | 0.27 | 0.0 |
| sit | 26 | 1.25 | 10 | leg2:104 arm7:98 arm1:88 | 386 | 0.2 | 103.9 |
| sitting | 81 | 4.0 | 10 | arm7:14 arm1:4 torso:2 | 14 | 0.2 | 0.0 |
| slash | 27 | 1.3 | 4 | arm7:102 arm1:92 torso:25 | 1625 | 0.46 | 0.0 |
| sleep | 21 | 1.0 | 10 | arm1:92 leg3:54 arm7:48 | 188 | 0.3 | 91.9 |
| sleeping | 61 | 3.0 | 10 | torso:4 body:4 arm1:3 | 4 | 0.25 | 0.0 |
| stand | 21 | 1.0 | 10 | arm1:111 leg2:104 arm7:86 | 529 | 0.05 | 103.9 |
| swim | 41 | 2.0 | 10 | foot2:107 foot:103 leg4:68 | 201 | 0.23 | 0.0 |
| swim_fast | 64 | 3.15 | 10 | arm7:26 arm1:26 torso:25 | 56 | 0.59 | 0.2 |
| swim_idle | 46 | 2.25 | 10 | foot:18 foot2:11 leg4:6 | 30 | 0.2 | 0.0 |
| swim_slash | 27 | 1.3 | 10 | arm7:102 arm1:92 torso:25 | 1625 | 0.46 | 0.0 |
| turn_l | 21 | 1.0 | 10 | foot2:78 leg4:49 leg3:49 | 308 | 0.85 | 0.0 |
| turn_r | 21 | 1.0 | 10 | foot:78 leg2:49 leg:49 | 308 | 0.85 | 0.0 |
| wake | 31 | 1.5 | 10 | arm1:92 leg3:54 arm7:48 | 139 | 0.77 | 91.9 |
| walk | 42 | 2.05 | 10 | leg2:59 foot2:47 leg:42 | 179 | 0.29 | 0.0 |
| walk_broken | 41 | 2.0 | 10 | foot2:88 leg3:75 arm1:53 | 504 | 0.38 | 0.0 |
| walk_crouch | 41 | 2.0 | 10 | foot:95 arm1:71 arm7:69 | 327 | 0.55 | 0.0 |
| walk_water | 51 | 2.5 | 10 | leg4:77 arm7:75 arm1:74 | 248 | 0.58 | 0.0 |

**spino_head**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| bite | 14 | 0.65 | 3 | jaw:56 throat:51 head:44 | 1126 | 0.15 | 0.0 |
| broken | 26 | 1.25 | 3 | head:47 jaw:46 throat:31 | 475 | 0.32 | 44.6 |
| call_1 | 162 | 8.05 | 3 | head:72 jaw:45 throat:24 | 292 | 0.04 | 0.0 |
| call_2 | 72 | 3.55 | 3 | jaw:87 head:79 throat:57 | 132 | 0.21 | 0.0 |
| call_2_sit | 72 | 3.55 | 3 | jaw:47 head:40 throat:17 | 107 | 0.49 | 0.0 |
| call_3 | 122 | 6.05 | 3 | head:50 jaw:41 throat:40 | 520 | 0.12 | 0.0 |
| call_4 | 77 | 3.8 | 3 | head:59 jaw:53 throat:30 | 266 | 0.76 | 0.0 |
| drink | 52 | 2.55 | 3 | throat:107 jaw:70 head:68 | 259 | 0.61 | 0.0 |
| eat | 37 | 1.8 | 3 | head:75 jaw:69 throat:53 | 300 | 0.17 | 0.0 |
| eat2 | 94 | 4.65 | 3 | jaw:83 head:71 throat:41 | 796 | 0.67 | 0.0 |
| hurt | 11 | 0.5 | 3 | jaw:17 head:15 throat:6 | 163 | 0.1 | 0.0 |
| idle | 81 | 4.0 | 3 | throat:4 jaw:4 head:2 | 5 | 0.53 | 0.0 |
| idle_broken | 41 | 2.0 | 3 | head:13 throat:11 jaw:11 | 54 | 0.07 | 0.0 |
| idle_crouch | 81 | 4.0 | 3 | throat:4 jaw:3 head:3 | 4 | 0.35 | 0.0 |
| idle_water | 101 | 5.0 | 3 | throat:6 jaw:4 head:4 | 4 | 0.79 | 0.0 |
| respect | 41 | 2.0 | 3 | jaw:65 head:65 throat:55 | 87 | 0.9 | 0.0 |
| run | 24 | 1.15 | 3 | throat:18 jaw:9 head:8 | 72 | 0.7 | 0.2 |
| run_water | 31 | 1.5 | 3 | jaw:9 throat:9 head:9 | 29 | 0.3 | 0.0 |
| sit | 26 | 1.25 | 3 | head:25 jaw:20 throat:15 | 137 | 0.08 | 0.0 |
| sitting | 81 | 4.0 | 3 | jaw:6 head:6 throat:3 | 7 | 0.85 | 0.0 |
| slash | 26 | 1.25 | 3 | jaw:52 head:35 throat:21 | 207 | 0.04 | 10.0 |
| sleep | 21 | 1.0 | 3 | jaw:117 head:117 throat:112 | 206 | 0.5 | 116.7 |
| sleeping | 61 | 3.0 | 3 | throat:4 jaw:2 head:2 | 4 | 0.27 | 0.0 |
| stand | 21 | 1.0 | 3 | jaw:36 head:31 throat:26 | 207 | 0.6 | 0.0 |
| swim | 41 | 2.0 | 3 | throat:3 jaw:2 head:2 | 12 | 0.1 | 0.0 |
| swim_fast | 64 | 3.15 | 3 | throat:7 jaw:3 head:3 | 21 | 0.73 | 0.1 |
| swim_idle | 46 | 2.25 | 3 | jaw:3 head:3 throat:3 | 7 | 0.11 | 0.0 |
| turn_l | 21 | 1.0 | 3 | throat:39 jaw:38 head:38 | 124 | 0.15 | 0.0 |
| turn_r | 21 | 1.0 | 3 | throat:39 jaw:38 head:38 | 124 | 0.15 | 0.0 |
| wake | 31 | 1.5 | 3 | jaw:119 head:119 throat:112 | 332 | 0.6 | 116.7 |
| walk | 41 | 2.0 | 3 | throat:7 jaw:3 head:2 | 21 | 0.28 | 0.0 |
| walk_broken | 41 | 2.0 | 3 | throat:63 jaw:45 head:34 | 148 | 0.4 | 0.0 |
| walk_crouch | 41 | 2.0 | 3 | throat:9 jaw:9 head:9 | 21 | 0.12 | 0.0 |
| walk_water | 51 | 2.5 | 3 | jaw:9 throat:9 head:9 | 32 | 0.32 | 0.0 |

**spino_tail**

| Clip | Frames | Length s | Bones | Largest turns, degrees | Top speed | Fastest at, share | Seam |
|---|---|---|---|---|---|---|---|
| bite | 121 | 6.0 | 3 | tail3:45 tail2:27 tail:17 | 509 | 0.05 | 8.3 |
| broken | 26 | 1.25 | 3 | tail3:78 tail2:43 tail:23 | 285 | 0.28 | 78.1 |
| call_1 | 161 | 8.0 | 3 | tail3:30 tail2:21 tail:13 | 168 | 0.07 | 0.0 |
| call_2 | 121 | 6.0 | 3 | tail3:31 tail2:9 tail:4 | 47 | 0.97 | 8.3 |
| call_3 | 121 | 6.0 | 3 | tail3:116 tail2:43 tail:26 | 302 | 0.28 | 0.0 |
| call_4 | 76 | 3.75 | 3 | tail3:36 tail2:18 tail:13 | 191 | 0.05 | 0.0 |
| drink | 51 | 2.5 | 3 | tail3:13 tail2:8 tail:6 | 116 | 0.32 | 0.0 |
| eat | 36 | 1.75 | 3 | tail3:20 tail2:20 tail:11 | 126 | 0.57 | 0.0 |
| eat2 | 93 | 4.6 | 3 | tail3:56 tail2:38 tail:19 | 727 | 0.58 | 0.0 |
| hurt | 11 | 0.5 | 3 | tail3:14 tail:4 tail2:3 | 238 | 0.3 | 0.0 |
| idle | 81 | 4.0 | 3 | tail3:34 tail2:21 tail:8 | 46 | 0.44 | 0.0 |
| idle_broken | 41 | 2.0 | 3 | tail3:30 tail2:13 tail:8 | 128 | 0.38 | 0.0 |
| idle_crouch | 81 | 4.0 | 3 | tail3:35 tail2:14 tail:11 | 35 | 0.14 | 0.0 |
| idle_water | 101 | 5.0 | 3 | tail3:22 tail2:7 tail:4 | 16 | 0.78 | 0.0 |
| run | 24 | 1.15 | 3 | tail3:83 tail2:54 tail:16 | 225 | 0.74 | 0.3 |
| run_water | 31 | 1.5 | 3 | tail3:81 tail2:78 tail:33 | 347 | 0.93 | 0.0 |
| sit | 26 | 1.25 | 3 | tail3:80 tail2:45 tail:15 | 265 | 0.84 | 80.0 |
| sitting | 81 | 4.0 | 3 | tail3:2 tail2:2 tail:2 | 2 | 0.2 | 0.0 |
| slash | 101 | 5.0 | 3 | tail3:95 tail2:62 tail:23 | 579 | 0.13 | 28.9 |
| sleep | 21 | 1.0 | 3 | tail2:89 tail3:86 tail:40 | 217 | 0.45 | 86.1 |
| sleeping | 61 | 3.0 | 3 | tail2:1 tail:1 tail3:1 | 1 | 0.27 | 0.0 |
| stand | 21 | 1.0 | 3 | tail3:125 tail2:70 tail:24 | 355 | 0.3 | 80.0 |
| swim | 41 | 2.0 | 3 | tail3:66 tail2:49 tail:7 | 106 | 0.8 | 0.0 |
| swim_fast | 64 | 3.15 | 3 | tail3:54 tail2:53 tail:26 | 152 | 0.22 | 9.4 |
| swim_idle | 46 | 2.25 | 3 | tail3:23 tail2:21 tail:9 | 44 | 0.33 | 0.0 |
| turn_l | 21 | 1.0 | 3 | tail3:39 tail2:31 tail:31 | 271 | 0.45 | 0.0 |
| turn_r | 21 | 1.0 | 3 | tail3:39 tail2:31 tail:31 | 271 | 0.45 | 0.0 |
| wake | 31 | 1.5 | 3 | tail2:87 tail3:86 tail:57 | 222 | 0.53 | 86.1 |
| walk | 41 | 2.0 | 3 | tail3:73 tail2:28 tail:14 | 115 | 0.65 | 0.0 |
| walk_broken | 41 | 2.0 | 3 | tail3:136 tail2:84 tail:25 | 690 | 0.55 | 0.0 |
| walk_crouch | 41 | 2.0 | 3 | tail3:55 tail2:33 tail:20 | 114 | 0.93 | 0.0 |
| walk_water | 51 | 2.5 | 3 | tail3:81 tail2:80 tail:32 | 178 | 0.92 | 0.0 |
