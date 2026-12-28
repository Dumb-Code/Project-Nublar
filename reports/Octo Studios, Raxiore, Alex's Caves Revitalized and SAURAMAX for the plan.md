# Octo Studios, Raxiores Of Raxiore, Alex's Caves Revitalized and SAURAMAX: what improves Project Nublar

Studied in full: Re:Animal, Relics, OctoLib, Perception and Immersive UI (source), Raxiores Of Raxiore 0.6 and Alex's Caves Revitalized 0.5.0 (jars, decompiled), the SAURAMAX beta 0.01 datapack and its resource pack 0.01, and every animation clip in them. Each was compared with Nublar's code and plan on this branch. Package and D-numbers are those of `docs/plan/` here.

Detail: `research_notes/Octo Studios, Raxiore and Alex's Caves Revitalized/`. Files 01 to 15 describe each mechanic with its source line, 21 to 28 give each one a verdict, 31 to 38 hold the designs, 41 to 43 the Codex reviews of them. A code such as RA116 or CA98 is a row there.

## 1. Summary

- **3,077 mechanics have a row and a verdict.** 1,086 are already in Nublar's code or plan, and Nublar does 126 better. 388 are worth taking (120 new, 268 as an improvement of something planned). 1,163 do not fit, and 314 are mistakes to avoid.
- **55 designs come out of the 388 rows.** 53 have code in Nublar's own structure with tests and the places where it is called, one is a measured table (A4) and one is world data (H7). The rest are one-line additions to packages that exist (section 4).
- **The comparison also found faults in the mod of today.** The main ones: every bite is silent, a steak behind a fence can starve an animal beside a full feeder, and eggs that die in the Incubator are not counted.
- **The biggest wins for a player** are walking giants whose tails swing with their legs, a raptor that stops when you look at it, a charge that you can beat with a step aside, animals that eat and drink in time with their clips, and wounds that bleed and leave a trail.
- **No new clip, library or shader is needed.** All code is Nublar's own. It is written from the mechanism and the measured numbers, not from the mods' text.

## 2. Faults in the mod today

Read in the code and checked a second time. None was tried in a running game. Paths are below `common/src/main/java/net/dumbcode/projectnublar/`.

| What the player sees | Cause | Fix |
|---|---|---|
| **Every bite is silent.** The T. rex has three bite and three snarl sounds in the jar | Nothing calls `getAttackSound` (`entity/dinosaur/Dinosaur.java:3919`). The F2.15 event list has no attack either | Override vanilla's `playAttackSound()`; add "snarl" and "bite hit" to F2.15 |
| **A steak behind a fence holds each hungry carnivore at the wall.** It ignores a full feeder and the cow in its own pen. Within 3 blocks it eats the steak through the fence | `ai/task/SetWalkTargetToFoodItem.java:58` never gives up; `Dinosaur.java:2528` allows no hunt while meat is in view; `ai/task/Eat.java:64` tests the distance only | A1, a small repair until F2.13 |
| **A raptor walks past a feeder that you filled a moment ago** | The hunt flag stays until the animal is full (`ai/task/SetHunting.java:69`) | A1 |
| **A Brachiosaurus stops drinking with its mouth just in the pond**, and its neck jumps up | Fixed times of 100, 20 and 69 ticks against clips of 72 to 436 (`Dinosaur.java:2994`) | A5 |
| **A Brachiosaurus drinks from the grass on the far side of a small pond** | The feet go to the water; its mouth lands 8 blocks ahead (`ai/task/Drink.java:31`) | A2 |
| **Eggs that die in the Incubator are missing from "Failed"** and do not count toward the next edit slot | `block/entity/IncubatorBlockEntity.java:656` writes nothing to the ledger (D304) | Call `recordFailedEgg` before the egg is replaced, with the same overflow guard as in `PlacedEggEntity.java:500` |
| **An arrow at a tame animal whose owner is offline stops the server.** A melee hit is only lost | `Dinosaur.java:4048`: the owner is null. Only a command can tame today (audit 404, R03) | `isOwnedBy(player)`, one line, now |
| **Giants skate when they turn on the spot** | One leg pace for all turns (`animation/DinoAnimator.java:491`) | MV2 |
| **The tail of the T. rex and the Velociraptor curls into the turn** | The turn pose bends the tail joints by 10° each (`DinoAnimator.java:817`) | Leave the tail out when the F2.11 tail lag comes |
| **Lab: status panels cover each other; an empty Incubator shows nine rows; tabs past the window edge cannot be reached** | `client/machine/MachineRenderer.java:942`, `StatusDisplay.java:277`, `nublar-gui` `TabBarWidget.java:102` | E1, E2 |
| **One swipe on a touchpad runs through a whole row** in the gene and effect controls | `GeneControl.java:762`, `EffectPanel.java:533` | Vanilla's `ScrollWheelHandler` |
| **Subtitles lie over the speed and the key list** of a vehicle | `client/vehicle/VehicleHud.java:34` | E6 |
| **The generator bolt pulses with reduced motion on** (D313) | `client/screen/GeneratorScreen.java:407` | Hold frame 4 |
| **One animal can empty a feeder slot in one meal** | It takes portion after portion in one action until it is full (`ai/task/EatFromMeatFeeder.java:113`) | One portion for each bite (F2.13); A5 until then. A T. rex at 20 % hunger then eats 15 pieces of beef in about 112 seconds, so the food values need a playtest |
| **A genome edit can get lost when you switch machines.** You change a gene while an Apply is still on its way, then click the tab of another machine | The Sequencer holds the edit back until the answer comes. Only closing the screen sends it (`SequencerScreen.onClose`); `client/machine/MachineScreen.java:200` does not | E2 sends it first |
| **Wheat given to a hurt tame plant eater is gone and heals nothing** | `Dinosaur.java:3786`: wheat has no food value in vanilla, so the code throws. A TODO names it | Test the food value first, or use the value of the diet |
| Small: the Fossil Pouch dips in the hand at each pickup; a lying animal keeps a standing shadow; a pile of meat looks full until the last bite; any player with a Debug Stick changes the herds of all | Ledger 23 N1 to N3, 22 N3, 27 fault 6 | One line each |

Known and already planned, seen again: the T. rex voice in the rank contest of a Triceratops (F2.15), the fence scan of all starving animals (F3.2), the English message to all players when a fence breaks (F3.2), a flinch at each point of damage (audit 100), no animal fights back (F2.21), one bite time for all species (F2.5), each client picks its own clip (F2.5), raw T. rex subtitles (D352), sway in step (D360).

**Three rules of the plan would not work as written.**
- F2.21: the ram has no speed of its own. At the normal run of a Triceratops (4.0 blocks per second) it never reaches a player, who walks at 4.3 (G1).
- F2.19: the vanilla leap helper leaves out air drag. With normal drag an 8-block pounce lands after 4.2 blocks (computed, G2).
- F2.7: the test wants the tail whip to hit on both sides, but the clip swings to the right only (A4).

## 3. What to build

The last column: "answered" is decided, and "idea" is not needed by the plan and stays out of the packages unless the lead picks it (section 7). An empty field changes no decided rule; the lead still sees it when its package is planned.

### Walking, turning and clips

| Design | What changes in game | Package | Status |
|---|---|---|---|
| B1 | The tail of a walking T. rex, Velociraptor and Triceratops runs as a wave from hip to tip, in time with the legs. Measured today: 5.3°, 4.7° and 0° for the whole tail; the Raxiores T. rex swings 82° | F2.11 | |
| B2 | A walking animal bends into its curve and its tail rolls; a small lean on top | F2.11 | lean: idea |
| B3 | A T. rex bows its whole body to look down at you, the tail as counterweight | F2.11 | |
| MV1 | A giant that changes the side of its turn first ends the old turn | F2.2 | slower build-up: idea |
| MV2 | Feet step as far as the turn carries them | F2.11 | |
| MV8 | No stop at a small bend in tight ground | F2.2 | idea |
| MV4 | Within 16 blocks the pupils follow you before the head does | F2.11 | idea |

### Daily life

| Design | What changes in game | Package | Status |
|---|---|---|---|
| A2 | The mouth meets the food: a measured reach for each species and up to 6 standing places in one path search | F2.13 | |
| A3 | On calm days animals stand in the shallows | F2.3 | idea |
| A6 | Two animals walk up, face each other, call and answer. One shared rule for all such scenes | F2.18, F2.22 | |
| A7 | A small young crosses deep water on its parent's back | F2.22 | idea |
| A8 | Wild parrots sit on a calm giant and fly up when it moves | F2.8 | idea |
| A9 | A wet animal stops and shakes itself. It stays wet as long as the plan says | F2.3 | |
| CO8 | A calm animal looks at who walks past the fence, not only at who stands still | F2.3 | idea |
| G4 | Morning sun and noon shade | F2.12 | idea |
| G5 | "Today it fancies chicken": one wish a day, worth double | F2.23 | idea |
| G6 | In a crowded pen a search for a nest or an ambush place goes on where it stopped | F2.19, F2.22 | |
| G8 | Dinosaurs look up, come and call when a jukebox plays | F2.18 | idea |

### Hunting, fighting and wounds

| Design | What changes in game | Package | Status |
|---|---|---|---|
| H1 | **The raptor stops when you look at it.** Look away and it creeps on; walk home and it keeps up behind you. In a pack only the one that you watch stands still | F2.19 | answered |
| G1, CO6 | **The Triceratops charge.** Only the horns hurt: beside the frill or behind a wall you are safe. Its heading locks 0.4 s before it runs. No path search in the run. A wall dazes it. A longer run-up hits harder (×0.75 at 6 blocks to ×1.5 at 16) | F2.21 | answered |
| G2 | The raptor leap takes its time from the clip (9 ticks in the air, more for a long leap) and lands when the clip lands | F2.19 | |
| CO1 | **A wound bleeds.** Running costs blood, lying down closes the wound, and the spots lead you to the animal | F2.16 | answered |
| CO2, H2 | An animal judges a fight by who would fall first. A raptor respects diamond armour; three raptors do not take on a T. rex, four may. A lone raptor mostly leaves a polar bear or a tame wolf alone | F2.19, F2.21 | answered |
| CO3 | The pause between two strikes follows the fight: longer after a stopped strike, shorter in a stand-off | F2.21 | answered |
| CO4 | A clever hunter learns to which side you dodge its claws | F2.21 | idea |
| CO5 | It turns on the one who hurts it most; one arrow is not enough for a T. rex | F2.21 | |
| H4 | Four stages of anger that you can read: calm, uneasy, warning, attack. The leader calls the all-clear | F2.21 | idea |
| H5 | A horn chips, breaks and grows back. The bones are in the model already | F2.16 | idea |
| H6 | Two Triceratops lock horns over the lead; nobody is hurt | F2.18 | idea |
| G3 | Unguarded eggs are stolen. A sprint catches the thief, and one hit makes it drop the egg | F2.13, F2.22 | idea |
| G7 | Far hunters plan less than half as often, for the same chase | F2.19 | |
| CO7 | A mount has two strikes on one key: a tap bites, a hold winds up the strong one, and a second press calls it off. Only with an empty hand | R05 | |

### Genetics, darts, lab and screens

| Design | What changes in game | Package | Status |
|---|---|---|---|
| H3 | Courage, patience and judgement come from genes that exist, so each animal has a character | F2.3, F1.5 | birth draw: idea |
| C2 | The dart works like a drug: the animal runs on, slows and falls after 5 to 10 seconds. A T. rex takes three | F4.5 | answered |
| C5 | The first DNA of a species decodes its name letter by letter | F1.4 | idea |
| C1 | An optional strand puzzle at Synthesis lowers the risk of a failed egg by up to a quarter | after F1.6 | idea |
| C4 | The tracker shows the trail of a pinned animal | after the Beta | idea |
| E3 | The hover box marks the value that just changed | F2.17 | |
| E4 | The order wheel takes a flick, the wheel or the mouse | R04 | answered |
| E5 | The logo grid of a paddock sign works by keyboard, also with 150 logos | F3.4 | |
| E7 | A bite shows at the window's edge while a machine screen is open | F1.10 | idea |

### Effects and world

| Design | What changes in game | Package | Status |
|---|---|---|---|
| B4 | The shake of a roar or a heavy blow tilts toward the giant, also for one behind you | F2.14 | longer shake, tilt at a step: idea |
| MV3 | Water trembles with the steps of a T. rex that you do not hear yet | F2.14 | answered |
| B6 | A tail or claw swipe leaves one round arc at any frame rate | F2.14 | |
| MV5 | Fossil land generates faster, with every fossil in the same place | F1.1 | |
| MV6 | Some land is rich in one species, so travel and trade pay off | F1.1 | idea |
| H7 | Horsetail grows at the water, fallen trunks lie in the forest | R01 | trunks: idea |

### Performance

These mods are mostly slower than Nublar, so many of their cost rows are mistakes to avoid. Nublar already has a budget for path searches, block searches that skip empty sections, and no entity search while it draws. The gains, largest first by estimate:

| Where | Today or in the plan | After | How sure |
|---|---|---|---|
| New land with fossils (MV5, F1.1) | 8,000 to 18,000 blocks read for each vein that looks for a cave wall, 120 to 270 µs | 0 to 2,800 blocks, up to 47 µs, and the same place | Measured with real chunk sections in made-up land. The gain for a whole chunk is not known |
| Chases (G7, F2.19) | A far hunter plans 28 paths in 10 seconds | 12, for the same chase | Simulated |
| Charge of a Triceratops (G1, F2.21) | 17 to 45 path searches for a full run in the plan | None during the run; it tests its own way for solid blocks | Read in the plan |
| Roar of a T. rex (F2.21) | About 16 searches for mobs in the warning roar | 4; a mob that comes late still runs within a second | Computed |
| Nest and ambush searches (G6, F2.19, F2.22) | Start from nothing each time | Go on where they stopped, 1 path per try | Read in the plan |
| Meat behind a fence (A1) | A new path search again and again, out of the shared budget of 4 per tick | A pause after a failed walk | Read in the code |
| Water and feeders | Each animal looks for both every second, thirsty or not. A section with one feeder costs up to 4,096 block reads | F2.13 has both cures: a list of feeders, and a water search only for thirsty animals. Until then a feeder search can walk the block entities of the loaded chunks and read no block (CA29) | Read in the code |
| Starving animals | Each one, plant eaters too, reads 9,261 blocks per second for fences | F3.2 has the cure: only a breaker looks | Read in the code |
| Lab panels and logo grid (E1, E5, F1.10, F3.4) | Every panel and logo is drawn | A covered panel is one dot; 150 logos cost as much as 36 | Counted |
| Feeders on Fabric | Drawn also behind the camera (`client/renderer/CarnivoreFeederRenderer.java:62`) | The view test that `MachineRenderer.java:872` has | Read in the code, gain small |
| Jar size | 14.0 and 14.6 MB allowed by the build | Still bones out of the clip files (D336); then lower the limits toward 10 MB | Not measured |

**Build first:** the faults of section 2 with A1, A5, E1 and E2, then B1. For F2.19 and F2.21, start with G1, then H1. Designs that play a clip at a new speed (G1 at 6.4 blocks per second, G2, MV2) need a mock-up with the real clip before any code.

## 4. Small additions to packages that exist

Each is one line in its package. Numbers are start values. The first table changes no decided rule.

| Package | Additions |
|---|---|
| F1.4, F1.9, F1.10 | A dot on the sample slot whose species the drive still needs, never for unidentified amber (LA162). Shell bits fly in rings at stepped speeds, so few look like many (CB130). Generator numbers grouped in the player's language (LB-48) |
| F2.4, F2.20 | Shadow × 1.25 at rest (RC52). Glowing coats breathe with a slow wave (RC25) |
| F2.11 | The neck follows the head: it makes up a fifth and a tenth of the gap per tick (XA19). Tail joints are looser toward the tip and at rest (XA25, XB35). Idle strength 0.9 to 1.1 and a rare twitch by the animal's id (CB191, CB192). One ordered list of what the head looks at (XC168) |
| F2.14 | Crumbs of the real food through vanilla's item particle (CA38). Blood dries through three colours and lands in 3 to 5 drops (OL31, RC75). A bite in water splashes (SM79). Foam at the breast of a swimmer, white at first and then in the colour of the water (WA1). The planned 12 to 62 drops of a splash leave over 5 ticks, the middle ones later and higher (WA2) |
| F2.15 | Each variant plays once before one repeats (LB-145) |
| F2.17, F2.18 | The hover box does not flicker between two close animals (LB-8). Flight tries 32, 16, then 8 blocks (CA125) |
| F4.5 | The dart gun shows its darts as the vanilla item bar (LC79). Darts fall early: drag 0.97, gravity 0.04 (RC97). A dart stays in the hide until the animal wakes (RC122) |
| R01 | Plant patches on loose cells, trunks in the middle of a chunk, a conifer of 11 to 20 blocks (CB71, CB74, CB78) |
| R05 | Riding has no design yet. Start values: the seat follows the back bone (XB5), the camera stands 2 blocks farther back (CA232), one small strength bar (XA132), ice and water slow a mount (XB52) |
| R07, R08 | Numbers for the day the clips exist. Swimmers pitch by 35° and bank by 25° (CB155), leap (CA291) and flop back to the water (CA235). Flight stamina, speed and glide values (CA200, CA207, CA219). A tired flyer sinks but steers (CA209). Trails at the wing tips (OL115). Bubbles behind a swimmer that sprints under water (WA4) |
| BH.1 | A test that each species is in the right entity tags, so other mods treat it well (RC153). Remove 4 unused GUI classes and check 7 more (ledger 24, fault 6) |
| Tablet (not in the Beta) | "3 of 7 facts seen" (LB-344). Life counters per animal (LB-246). Need icons empty and turn red below 25 %, with a leaf or a steak by diet (SM87, SM88) |

**These change a decided rule or add a mechanic, so they are ideas like those in section 7:**

| Package | Idea |
|---|---|
| F2.7 | Quick and heavy strikes: damage × 0.8 and × 1.3 (XB76). A T. rex bite knocks a shield down (XC30) |
| F2.13 | A carried piece falls when its carrier is hurt (XC111); a higher rank may take it (XC113). Changes D760 |
| F2.18 | A badly hurt animal calls its herd (CA148, against D990). An alarm also draws hunters (CA339) |
| F2.19 | A stalker changes its pace every 40 to 100 ticks (XA82); the plan has one half speed |
| F2.21 | A dart or arrow that passes within 3 blocks startles (RC147). A blow of 5 % ends a roar (XB93) |
| R05 | A hunter leaves a player alone who sits on a strong mount (XA78) |

## 5. What stays out

| Not taken | Why |
|---|---|
| Relic levels, quality, charms, wands, ability trees (Relics) | They grow the player. Nublar's reward is the animal: genes, trust and the park |
| The six research puzzles as a gate | Sequencing is automatic (D544); at the tenth tube a puzzle is a chore. C1 is the bounded form |
| Grab, hold, throw and block; ducking; dances; side steps | No such clips. The rules are in files 11 and 12 for the day the artist makes them |
| Cave biomes, candy, nuclear and magnetic content, bosses | No dinosaur equivalent was found beyond what sections 3 and 4 list |
| Perception's post effects, outlines and coloured block light | They need own shaders (D355). Nublar already lays light on the ground without one (`GroundLight.java:37`) |
| Immersive UI's animated toasts and tooltips on every screen | Each machine has its own approved look. E3 takes the one useful part |
| Damage of a roar; a frill that takes less damage | The plan says no (backlog F2.21, F2.6). The frill has merit; H5 gives the horns a role instead |
| Datapack building (SAURAMAX): display entities, scoreboards, marker mobs | A mod has real entities. Its numbers for bleeding, stamina and tail blows are used |

## 6. Mistakes in these mods that Nublar should not copy

- **Moves and sounds by command text** (XB155, XB214), and 2,000 packets for the dust of one stomp (XC150).
- **Simple tests for every creature in every tick** (XC194).
- **A countdown synced each tick** (XA47). Save and send the end time once.
- **Easing by drawn frames**, so a fast computer sees another motion (XA30, XA33, LB-108).
- **A random range with its limits swapped** (XC32), and tests for "not a number" that are never true (XB193).
- **A strike that lands after the attacker is gone** (XC2).
- **A mixin into another mod that must hit**, or the game does not start (RC177).

Nublar was searched for each of these, and none was found.

## 7. Decisions of the lead

D-numbers show a decision of the plan that would change.

### Answered on 2026-12-28

| Subject | Answer |
|---|---|
| You look at a stalking raptor (H1) | It stands still, or it slips into cover. Cover within about 4 blocks, distance, character and some chance decide together |
| You walk at a lone raptor (H1) | It leaves for good, backs off and returns, or attacks. Courage and hunger, your weapon and armour, distance and some chance decide together |
| Roar before the jump (H1) | None after a stalk |
| Triceratops charge (G1, CO6) | 6.4 blocks per second. A run-up of 16 blocks hits twice as hard as one of 6 |
| Wounds (CO1) | They bleed, and an animal can die of it |
| A hunter follows blood | No, this is scope creep. The plan has no scent trails in the Beta, and a hunter that loses its prey has a search already (D712). Taken out of the design |
| Judging a fight (CO2, H2) | By who would fall first, armour included (changes D963, which adds up attack, armour and health). An animal with poor judgement can be wrong |
| Leaving a lost fight (H2) | At 20 to 40 % health by courage (was 30 % for all, D523). A parent with its young near stays longer |
| Pause between strikes (CO3) | It follows the fight, 0.5 to 7 seconds (changes D529) |
| Dart to sleep (C2, F4.5) | From the last needed dart: Velociraptor 5 s, Dilophosaurus and Gallimimus 5.5 s, Triceratops and T. rex 7 s, Brachiosaurus 10 s. Each extra dart takes 1 s off, never below 5 s |
| Tail whip of the Brachiosaurus (A4, F2.7) | It hits on the right and behind; the left flank is safe until the animal turns. The artist is asked for a swing to the left, and then both sides are dangerous |
| Steps beside water (MV3, F2.14) | Rings from 32 blocks; the first ones show at about 27 |
| Status panels (E1) | A panel that would cover another shrinks to its power dot. The Incubator has one row per egg |
| Order wheel (E4, R04) | Letting go picks the order; a click works too |

The code of H1 holds both answers as rules with tests. One part waits for F2.19: the search for the place of cover (the plan's "Hidden spot" search). Until then the raptor always stands still. The hunt cooldown must exist before H1.

### Not needed by the plan

These add something or change a rule that is decided. **None is in a package.** They stay a list of ideas until the lead picks one.

| # | Idea | If picked |
|---|---|---|
| 1 | CO4: may a clever animal aim at the side to which you always dodge? | Yes, 20° at most |
| 2 | H4: do light blows add up to anger, in place of an attack at the first scratch? | Yes; a heavy blow is answered at once |
| 3 | H5: do horns break, and grow back in two days per stage? Does a broken one drop an item? | Yes; no item in the Beta |
| 4 | H6: may the loser of a horn contest walk backward (D753)? | Yes, up to 3 s |
| 5 | G3: may Gallimimus, Velociraptor and Dilophosaurus steal eggs that a player placed? | Yes, never from an Incubator |
| 6 | A strike costs stamina: 3 %, or 8 % for a heavy one? | Yes |
| 7 | A3: which species stand in the shallows? | All but the Velociraptor |
| 8 | A7: do small young ride through deep water? | Yes, Brachiosaurus and Triceratops |
| 9 | A8: do wild parrots land on calm plant eaters? | Yes, 3 at most, with a switch |
| 10 | CO8: does a calm animal look at a walker up to 16 blocks away? | Yes |
| 11 | G4, G5, G8: sun and shade, a daily food wish, music? | Yes to all; missing shade costs nothing |
| 12 | H3: is each animal born a little different in character (D725, D726)? | Yes, ±0.15, inherited |
| 13 | MV1: do heavy animals need 10 to 15 ticks to reach their full turn, not 5 (D965)? | Later, with F2.9 |
| 14 | B2: a lean of up to 5° in a curve already in the Beta (D337)? | No, stay with D337 |
| 15 | MV4: may the pupils move by one texel now (D745)? | Yes |
| 16 | B4: may a roar shake the screen for up to 3 s, not about 1 (D324)? | No, stay with D324 |
| 17 | Does a rider feel only a quarter of his own mount's steps (D489)? | Yes |
| 18 | A faint streak behind the dart, so that you see a miss? | Yes |
| 19 | C1: an optional strand puzzle at Synthesis? | Yes, after a mock-up |
| 20 | C5: does a new species' name decode once? | Yes |
| 21 | The lab slot where the item on your cursor goes next glows softly? | Yes |
| 22 | E7: a red window edge when you are bitten in a machine screen? | Yes |
| 23 | May the paleontologist buy spare DNA tubes for 1 emerald, 8 a day? | Yes |
| 24 | MV6: may land favour one fossil species (D542)? | Yes, 3 times as often, in areas of about 256 blocks |
| 25 | C4: does the tracker show where a pinned animal has been? | Yes, after the Beta |
| 26 | A coloured light flash at a fence short circuit, without a shader (D491)? | After the Beta |
| 27 | Head icons of the species on Xaero's minimap? | Yes, a few JSON files |
| 28 | Does the player put a found skeleton together once, piece by piece, for its exhibit? | Yes, when the skeletal builder is planned |
| 29 | H7: do fallen trunks lie in the forest (not in the scope of R01)? | Yes |
| 30 | MV8: may a large animal walk on through a bend of up to 35° in tight ground, where it now stops at 15°? | Yes |
| 31 | B4: does the screen tilt sideways at a step, not only dip (D490)? | Yes |
| 32 | C2: does a badly hurt animal need fewer darts? | Yes: at 30 % health or less, 70 % of the points |

## 8. Coverage of the topics asked for

| Topic | Result |
|---|---|
| Animation, all clips | 718 clips measured: Re:Animal 171, Raxiores 309, Alex's Caves 108, SAURAMAX 130; and Nublar's 263 beside them. Gives B1 to B3, A2, A4, A5, G2 |
| Rendering, visual effects | B4, B6, MV3, MV4, section 4. The water effects of the original Alex's Caves were read too (file 15). Its dinosaurs, vehicles, hit boxes and particles are in earlier research: `reports/Reference mod survey for Beta.md` and `reports/Multipart entity hitbox systems.md` |
| AI, pathfinding | A1 to A9, G1 to G8, H1 to H4, H6, CO2 to CO5, CO8, MV1, MV8 |
| Performance, lightweight ways | The table in section 3. MV5 gave the same fossil in all 2,400 test cases |
| Gameplay, loop, feedback | H1, CO1, G3, G5, C1, C5, E1 to E7. Nublar's loop stays fossil, DNA, egg, paddock |
| Genetics, breeding | Nublar is ahead of all of them. H3 is the one addition |
| Crafting, achievements | Nublar's plan is ahead (F1.12, D493): it has the recipe unlock and the advancement tree already |
| Save data (NBT, components) | Already the same or better: versions, optional keys, clamped values, end times |
| Compatibility | Already the same or better: common tags, no hard link to other mods. Additions: the tag test and minimap icons |
| Structures, world | MV5, MV6, H7, the R01 numbers |
| Code practice | Section 6. The designs follow `docs/java-best-practices.md` |

## 9. What was checked and what was not

- **Checked:** each of the 3,077 rows has exactly one verdict (by script). All Java blocks of the designs were built into a scratch copy of the mod with Java 25: their 432 tests pass, and the Fabric side compiles. The mod's own tests pass with them, apart from the list of saved fields (`DinosaurFieldsTest`), which needs a row for each new field.
- **Reviewed:** by two fresh reviewers and then by Codex (GPT-6.3 Astra, three runs, files 41 to 43), against the code, the plan, the 26.2 sources and the mods. Each Codex finding was checked in the code before it was worked in. The repairs were built and tested, but not reviewed again.
- **Not checked:** nothing ran in the game. Most call sites (`text` and `diff` blocks) are not compiled; those of A1, A5, G7, MV1 and MV5 are. Costs at 100 animals are estimates, except the MV5 search. The gain of MV5 for a whole chunk is unknown until BH.1 profiles it.
- **Start values** are for the playtest. Each design names the source of its numbers or says that it is a guess.
- No mod code and no plan file was changed.
