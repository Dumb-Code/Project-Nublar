# Open animation clips by type

Made by `tools/anim-refs/inventory.py` from `docs/plan/art-list.md`. Do not edit by hand.

M = Missing, P = Placeholder, V = Needs conversion, E = Needs export, C = To check in game, B = Blocked. Two letters = two rows (for example the Velociraptor Nublar and Sorna models).

| Clip type | Tyrannosaurus | Velociraptor | Dilophosaurus | Triceratops | Brachiosaurus | Gallimimus |
| --- | --- | --- | --- | --- | --- | --- |
| `guard_nest` | M | M | M | M | M | M |
| `hatch` | M | M | M | M | M | M |
| `yawn` | M | M | M | M | M | M |
| `limp` | P | MM | M | P | M | M |
| `sneeze` | M |  | M | M | M | M |
| `startled` | M |  | M | M | M | P |
| `shake_body` |  | M | M | M | M | M |
| `call` | ME | MMMME |  | EV | M | M |
| `sleep` | E | E | P | P | P | M |
| `turn` | V | E | M | M | M | M |
| `idle` |  | MPMM | MP | MV |  | MP |
| `jump` |  | E | M | M | M | M |
| `rest_idle` |  |  | P | P | P | P |
| `sit` | E | VV | V | P | P | P |
| `scratch` |  | C |  | M | M | M |
| `get_up` |  | V | M | P |  | M |
| `death` |  | EV |  |  | P | M |
| `roar` | ME |  | VV |  |  |  |
| `eat` | C | E |  | E | C | M |
| `threat_display` | E | P | V |  |  |  |
| `injured_flinch` | V | M |  |  |  | V |
| `sniff_ground` |  | EE |  |  |  | M |
| `crouch_leap` |  | M |  |  |  |  |
| `shake_head` |  | E |  |  |  | M |
| `curious` |  |  | M |  |  |  |
| `rear_feed` |  |  |  |  | M |  |
| `rest_down` |  |  |  |  | P |  |
| `ground_peck` |  |  |  |  |  | M |
| `speak` |  |  |  |  |  | M |
| `swim` | C | EV |  | V | C |  |
| `attack` | CV | CEEV |  | CC |  |  |
| `stalk` | E |  |  |  |  |  |
| `tranquilised` | B |  |  |  |  |  |
| `walk` |  | E |  |  |  | V |
| `run` |  | E |  |  |  | V |
| `drink` |  | E |  | E |  | C |
| `sniff_air` |  | E |  | C |  |  |
| `look` |  | E |  | C |  |  |
| `frill` |  |  | V |  |  |  |
| `clip_set` |  |  |  |  | E |  |
| `sentry` |  |  |  |  |  | V |

## Rows

| Species | Asset | Type | Status | Used for | Where / reference |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | Call 2 | `call` | Missing | Second call | None in any file |
| Tyrannosaurus | Roar 3 | `roar` | Missing | Threat variety | None |
| Tyrannosaurus | Guard nest | `guard_nest` | Missing | Adult guards the nest and young | None |
| Tyrannosaurus | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Tyrannosaurus | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Tyrannosaurus | Sneeze | `sneeze` | Missing | Sneeze effect needs the motion | None |
| Tyrannosaurus | Startled (extra) | `startled` | Missing | Stand-or-flee reaction. T. rex card extra, wanted for every species | None in the mod or the rex file |
| Tyrannosaurus | Limp | `limp` | Placeholder | Low-health walk. Replaces the walk below 30 % health, a config value | Stand-in: the Injured clip. Each species needs a new limp clip |
| Tyrannosaurus | Swim | `swim` | To check in game | Water | `swim`: 14 of 35 bones not in the model |
| Tyrannosaurus | Eat 2 | `eat` | To check in game | Hunger, variety | `eat2`: 13 bones only. Check that the body moves |
| Tyrannosaurus | Attack 1 (bite) | `attack` | To check in game | Attack | `attack1`: 16 bones, 8 not in the model |
| Tyrannosaurus | Call | `call` | Needs export | Warn or gather the pair | Rex file `dramaticcall` (bones match). Old: tyrannosaurus_adult_calling.dca |
| Tyrannosaurus | Roar 2 | `roar` | Needs export | Threat variety | Rex file `roar2` (bones match) |
| Tyrannosaurus | Sleep | `sleep` | Needs export | Sleep need | Rex file `sleeping` (bones match). Old: tyrannosaurus_adult_sleeping.dca |
| Tyrannosaurus | Sit (tame stay) | `sit` | Needs export | Taming: stay | Rex file `resting/sit` (bones match) |
| Tyrannosaurus | Stalk (extra) | `stalk` | Needs export | Slow hunting approach | REPO dinosaurs/tyrannosaurus/animations/tyrannosaurus.animation.json `stalk` |
| Tyrannosaurus | Snarl (extra) | `threat_display` | Needs export | Short warning | Rex file `snarl` (3 bones) |
| Tyrannosaurus | Attack 2 | `attack` | Needs conversion | Attack | Rex file `attack2`: 17 of 34 bones match the model |
| Tyrannosaurus | Injured | `injured_flinch` | Needs conversion | Low health | Rex file `injured`: 36 of 75 bones match. Old: tyrannosaurus_adult_injured.dca |
| Tyrannosaurus | Turn left and right | `turn` | Needs conversion | Turn in place | `turn_left`, `turn_right` hold one body pose with no leg steps. 9 of their 23 bones are not in the model |
| Tyrannosaurus | Tranquilised | `tranquilised` | Blocked (D08) | Guns are blocked | Rex file `tranqed` |
| Velociraptor | Call 2 | `call` | Missing | Second call | None |
| Velociraptor | Call 3 | `call` | Missing | Third call | None |
| Velociraptor | Idle 2 | `idle` | Missing | Standing idle | None |
| Velociraptor | Limp | `limp` | Missing | Low-health walk. Replaces the walk below 30 % health, a config value | None. Each species needs a new limp clip |
| Velociraptor | Injured or flinch | `injured_flinch` | Missing | Hit reaction | No flinch or injured clip in any raptor file |
| Velociraptor | Guard nest | `guard_nest` | Missing | Adult guards nest and young | None |
| Velociraptor | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Velociraptor | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Velociraptor | Shake body (extra) | `shake_body` | Missing | Idle variety. T. rex card extra, wanted for every species | None. The mod `shakebody` is the head shake (see Head shake) |
| Velociraptor | Idle 1 | `idle` | Placeholder | Standing idle | Stand-in: `misc.idle` is a copy of the `startled` clip |
| Velociraptor | Threat display (screech) | `threat_display` | Placeholder | Warning before attack. Needs its own clip, apart from the pack call | Stand-in: `roar`, the pack call clip |
| Velociraptor | Attack 2 (claw strikes) | `attack` | To check in game | Attack | `left_claw_down`, `right_claw_down` (1 bone each) |
| Velociraptor | Scratch, speak (extra) | `scratch` | To check in game | Idle variety | `scratch` (11 of 41 bones not in the model), `speak` |
| Velociraptor | Swim | `swim` | Needs export | Water | Mod `swim`: 16 of 36 bones not in the model. Use jptlw file `swim` |
| Velociraptor | Attack (bite) | `attack` | Needs export | Attack | Mod `attack1`: 14 of 28 bones not in the model. Use jptlw file `attack1` |
| Velociraptor | Death | `death` | Needs export | Death | Mod `dead`: 17 of 48 bones not in the model. Use jptlw file `death` |
| Velociraptor | Sniff ground | `sniff_ground` | Needs export | Detection and idle. Scent trails are not in Beta | REPO JP3 file `sniffground` (bones match) |
| Velociraptor | Turn left and right | `turn` | Needs export | Turn in place | Mod clips: 10 of 23 bones not in the model. Use jptlw file `turn_left`, `turn_right` |
| Velociraptor | Sit (tame stay) | `sit` | Needs conversion | Taming: stay | REPO animations/nublar/velociraptor_adult_nublar_sitting.dca |
| Velociraptor | Get up (wake up) | `get_up` | Needs conversion | Stand after sleep | REPO animations/nublar/velociraptor_adult_nublar_wakingUp.dca |
| Velociraptor | Crouch-then-leap | `crouch_leap` | Missing, only if the lead schedules it | A crouch before the leap. In Beta, raptors leap with the `pounce` clip | None |
| Velociraptor | Call 2 | `call` | Missing | Second call | None in the JP3 file |
| Velociraptor | Call 3 | `call` | Missing | Third call | None |
| Velociraptor | Idle 1 | `idle` | Missing | Standing idle | None. The JP3 clip `animation` has a length of 0 |
| Velociraptor | Idle 2 | `idle` | Missing | Standing idle | None |
| Velociraptor | Limp | `limp` | Missing | Low-health walk. Replaces the walk below 30 % health, a config value | None |
| Velociraptor | Walk | `walk` | Needs export | Moving | JP3 file `walk` (bones match) |
| Velociraptor | Run | `run` | Needs export | Chase, pack hunt, flee | JP3 file `run` (bones match) |
| Velociraptor | Jump | `jump` | Needs export | Jump gene | JP3 file `jump/fall` (bones match) |
| Velociraptor | Drink | `drink` | Needs export | Thirst | JP3 file `drink`, `drink2` (bones match) |
| Velociraptor | Eat | `eat` | Needs export | Hunger | JP3 file `eat` (bones match) |
| Velociraptor | Attack 2 (claw strikes) | `attack` | Needs export | Attack | JP3 file `left_claw_down`, `right_claw_down` (1 bone each) |
| Velociraptor | Call | `call` | Needs export | Pack call | JP3 file `call` (bones match) |
| Velociraptor | Sleep | `sleep` | Needs export | Sleep need | JP3 file `sleep`, `sleep2` (bones match) |
| Velociraptor | Sniff air | `sniff_air` | Needs export | Detection | JP3 file `sniffair` (bones match) |
| Velociraptor | Sniff ground | `sniff_ground` | Needs export | Detection and idle. Scent trails are not in Beta | JP3 file `sniffground` (bones match) |
| Velociraptor | Look left and right | `look` | Needs export | Detection | JP3 file `lookleft`, `lookright`, `lookaround` (bones match) |
| Velociraptor | Head shake | `shake_head` | Needs export | Idle. Only the Sorna list has it | JP3 file `shakehead` (bones match) |
| Velociraptor | Swim | `swim` | Needs conversion | Water | JP3 file `swim`: 16 of 36 bones not in the JP3 model |
| Velociraptor | Attack (bite) | `attack` | Needs conversion | Attack | JP3 file `attack1`: 14 of 28 bones not in the JP3 model |
| Velociraptor | Death | `death` | Needs conversion | Death | JP3 file `death`: 17 of 48 bones not in the JP3 model |
| Velociraptor | Sit (tame stay) | `sit` | Needs conversion | Taming: stay | REPO animations/sorna/velociraptor_adult_sorna_sitting.dca. The JP3 file `rest`, `rest2` can possibly serve: artist to check |
| Dilophosaurus | Get up | `get_up` | Missing | Stand after rest | None |
| Dilophosaurus | Jump | `jump` | Missing | Jump gene | None |
| Dilophosaurus | Idle 2 | `idle` | Missing | Standing idle | None |
| Dilophosaurus | Limp | `limp` | Missing | Low-health walk. It replaces the walk below 30 % health, a config value | None. Each species needs a new limp clip |
| Dilophosaurus | Curious | `curious` | Missing | Head tilt toward something new | None |
| Dilophosaurus | Turn left and right | `turn` | Missing | Turn in place | None |
| Dilophosaurus | Guard nest | `guard_nest` | Missing | Adult guards nest and young | None |
| Dilophosaurus | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Dilophosaurus | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Dilophosaurus | Sneeze | `sneeze` | Missing | Sneeze effect needs the motion | None |
| Dilophosaurus | Startled (extra) | `startled` | Missing | Stand-or-flee reaction. Wanted for every species | None |
| Dilophosaurus | Shake body (extra) | `shake_body` | Missing | Idle variety. Wanted for every species | None |
| Dilophosaurus | Sleep | `sleep` | Placeholder | Sleep need | Stand-in: `sleep` is an empty clip (0 bones) |
| Dilophosaurus | Rest idle | `rest_idle` | Placeholder | Lying idle | Stand-in: `restidle` is an empty clip |
| Dilophosaurus | Idle 1 | `idle` | Placeholder | Standing idle | Stand-in: `misc.idle` is an empty clip |
| Dilophosaurus | Threat display (intimidate, open frill) | `threat_display` | Needs conversion | Warning before attack: the intimidate clip. If the player stays, the Dilophosaurus spits | REPO dinosaurs/dilophosaurus/animations/intimidate.dca |
| Dilophosaurus | Fold frill | `frill` | Needs conversion | Close the frill after the display | REPO animations/fold_frills.dca |
| Dilophosaurus | Roar (older) | `roar` | Needs conversion | Roar clip of its own | REPO animations/roar_older.dca |
| Dilophosaurus | Roar (young) | `roar` | Needs conversion | Roar clip of its own | REPO animations/roar_young.dca |
| Dilophosaurus | Sit (rest) | `sit` | Needs conversion | Rest need | Mod `rest` is empty. REPO animations/old/dilophosaurus_adult_resting.dca (older rig: check fit) |
| Triceratops | Jump | `jump` | Missing | Jump gene | None |
| Triceratops | Idle 2 | `idle` | Missing | Standing idle | None |
| Triceratops | Turn left and right | `turn` | Missing | Turn in place | None |
| Triceratops | Guard nest | `guard_nest` | Missing | Adult guards nest and young | None |
| Triceratops | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Triceratops | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Triceratops | Sneeze | `sneeze` | Missing | Sneeze effect needs the motion | None |
| Triceratops | Startled (extra) | `startled` | Missing | Stand-or-flee reaction. Wanted for every species | None |
| Triceratops | Shake body (extra) | `shake_body` | Missing | Idle variety. Wanted for every species | None |
| Triceratops | Scratch (extra) | `scratch` | Missing | Idle variety. Wanted for every species | None |
| Triceratops | Rest idle | `rest_idle` | Placeholder | Lying idle. It holds the rest pose, the last pose of `rest`, for the whole rest | Stand-in: `restidle` is an empty clip, so the animal stands again after it lies down. It needs a `restidle` that holds the last pose of `rest` |
| Triceratops | Get up | `get_up` | Placeholder | Stand after rest, from the rest pose | Stand-in: `getup` is an empty clip. It needs its own `getup` clip |
| Triceratops | Sleep | `sleep` | Placeholder | Sleep need | Stand-in: the rest clip. No own sleep pose |
| Triceratops | Sit | `sit` | Placeholder | Sit and tame stay. The rest clip cannot serve it | Stand-in: `rest` |
| Triceratops | Limp | `limp` | Placeholder | Low-health walk. It replaces the walk below 30 % health, a config value | Stand-in: `injured`. Each species needs a new limp clip |
| Triceratops | Attack 1 (horn) | `attack` | To check in game | Attack | `attack1` (2 bones) |
| Triceratops | Attack 2 | `attack` | To check in game | Attack | `attack2` (3 bones) |
| Triceratops | Sniff air | `sniff_air` | To check in game | Detection | `sniffair` (3 bones) |
| Triceratops | Look left and right | `look` | To check in game | Detection | `lookleft`, `lookright` (2 bones) |
| Triceratops | Eat 2 (extra) | `eat` | Needs export | Hunger variety | REPO model `eat2` (bones match) |
| Triceratops | Drink 2 (extra) | `drink` | Needs export | Thirst variety | REPO model `drink2` (bones match) |
| Triceratops | Call 2 | `call` | Needs export | Second call | REPO model `call2` (5 bones: check after export) |
| Triceratops | Swim | `swim` | Needs conversion | Water | `swim`: 18 of 34 bones not in the model (REPO model is the same) |
| Triceratops | Call | `call` | Needs conversion | Herd call | `call`: 21 of 27 bones not in the model (REPO model is the same) |
| Triceratops | Idle 1 | `idle` | Needs conversion | Standing idle | Mod `misc.idle` is empty. REPO models/triceratops_blockbench.bbmodel `weirdidlething`: 8 of 17 bones match |
| Brachiosaurus | Stand on hind legs to eat | `rear_feed` | Missing | Reach the highest leaves | No clip has this name. Artist to check if `eatingtall2` rears up |
| Brachiosaurus | Call 2 | `call` | Missing | Second call | None |
| Brachiosaurus | Jump | `jump` | Missing | Jump gene | None |
| Brachiosaurus | Limp | `limp` | Missing | Low-health walk. It replaces the walk below 30 % health, a config value | None. Each species needs a new limp clip |
| Brachiosaurus | Turn left and right | `turn` | Missing | Large animal turns in place | None |
| Brachiosaurus | Guard nest | `guard_nest` | Missing | Adult guards nest and young | None |
| Brachiosaurus | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Brachiosaurus | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Brachiosaurus | Sneeze | `sneeze` | Missing | Sneeze effect needs the motion | None |
| Brachiosaurus | Startled (extra) | `startled` | Missing | Stand-or-flee reaction. Wanted for every species | None |
| Brachiosaurus | Shake body (extra) | `shake_body` | Missing | Idle variety. Wanted for every species | None |
| Brachiosaurus | Scratch (extra) | `scratch` | Missing | Idle variety. Wanted for every species | None |
| Brachiosaurus | Rest idle | `rest_idle` | Placeholder | Lying idle | Stand-in: `restidle` is a copy of the sleep clip |
| Brachiosaurus | Death | `death` | Placeholder | Death | Stand-in: `dead` is a copy of the sleep clip. No death clip anywhere |
| Brachiosaurus | Rest (lie down) | `rest_down` | Placeholder | Rest need. One lying pose cannot serve rest, sit and sleep | Stand-in: `rest2` (REPO `rest`) |
| Brachiosaurus | Sit | `sit` | Placeholder | Sit and tame stay. It needs its own clip | Stand-in: `rest2` (REPO `rest`) |
| Brachiosaurus | Sleep | `sleep` | Placeholder | Sleep need. It needs its own clip | Stand-in: `rest` (8.25 s, REPO `sleep`). It ends in almost the same lying pose as `rest2` |
| Brachiosaurus | Swim | `swim` | To check in game | Water | `swim` has no length set: check that it loops |
| Brachiosaurus | Eat (second clip) | `eat` | To check in game | Hunger variety | `eat1` (REPO `eatingtall`, 12 bones) |
| Brachiosaurus | JP3 model clip set | `clip_set` | Needs export | All clips for the JP3 model | REPO models/brachiosaurus_adult_JP3.bbmodel (24 clips). Check the bone names match |
| Gallimimus | Eat | `eat` | Missing | Hunger. First in the art queue | None |
| Gallimimus | Ground peck (graze low) | `ground_peck` | Missing | Omnivore feeding (GroundPeck) | None |
| Gallimimus | Call 2 | `call` | Missing | Second call | None |
| Gallimimus | Sleep | `sleep` | Missing | Sleep need | None |
| Gallimimus | Get up | `get_up` | Missing | Stand after rest | None |
| Gallimimus | Jump | `jump` | Missing | Jump gene | None |
| Gallimimus | Idle 2 | `idle` | Missing | Standing idle | None |
| Gallimimus | Limp | `limp` | Missing | Low-health walk. It replaces the walk below 30 % health (config value) | None. Each species needs a new limp clip |
| Gallimimus | Death | `death` | Missing | Death | None |
| Gallimimus | Sniff ground | `sniff_ground` | Missing | Detection and idle. No scent trails in Beta | None |
| Gallimimus | Head shake | `shake_head` | Missing | Idle | None |
| Gallimimus | Turn left and right | `turn` | Missing | Turn in place | None |
| Gallimimus | Guard nest | `guard_nest` | Missing | Adult guards nest and young | None |
| Gallimimus | Hatch | `hatch` | Missing | Young comes out of the egg | None |
| Gallimimus | Yawn | `yawn` | Missing | Yawn effect needs the motion | None |
| Gallimimus | Sneeze | `sneeze` | Missing | Sneeze effect needs the motion | None |
| Gallimimus | Shake body (extra) | `shake_body` | Missing | Idle variety. Wanted for every species | None |
| Gallimimus | Scratch (extra) | `scratch` | Missing | Idle variety. Wanted for every species | None |
| Gallimimus | Speak (extra) | `speak` | Missing | Short vocal. Wanted for every species | None |
| Gallimimus | Sit (rest) | `sit` | Placeholder | Rest need | Stand-in: `rest` is a copy of the static idle pose, not a lying pose |
| Gallimimus | Rest idle | `rest_idle` | Placeholder | Lying idle | Stand-in: `restidle` is the same static pose |
| Gallimimus | Idle 1 | `idle` | Placeholder | Standing idle | Stand-in: `misc.idle` is one static pose (8 bones) |
| Gallimimus | Startled | `startled` | Placeholder | Reaction before running | Stand-in: `startled` is a copy of the Velociraptor startled clip |
| Gallimimus | Drink | `drink` | To check in game | Thirst. A 5 s loop: the body tips forward, the neck arches down to the water, two sips with a swallow lift, then back to the idle pose | `drink`. Agent-made with mcblend (D331: the lead gave this row to an agent). Head and neck shape after the Prehistoric Kingdom Update 15 cinematic |
| Gallimimus | Flinch | `injured_flinch` | Needs conversion | Hit reaction | `flinch`: 16 of 30 bones not in the model |
| Gallimimus | Walk | `walk` | Needs conversion | Moving | `move.walk`. Agent fix (D345): each foot slides 5 to 7.5 px forward when it lands, and a foot sinks about 1 px into the ground. The clip check finds both |
| Gallimimus | Run (flee) | `run` | Needs conversion | Gallimimus runs from threats | `run`. Agent fix (D345): a foot sinks about 1 px into the ground |
| Gallimimus | Sentry (upright watch) | `sentry` | Needs conversion | Alert before fleeing | `sentry`. Agent fix (D345): 11 bones have a key at 4.75 s in the 4.74 s clip. No new motion |
