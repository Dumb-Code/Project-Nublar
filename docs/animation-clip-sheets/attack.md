# attack: bite, claw and horn strikes

**Open rows:** Tyrannosaurus: To check in game (Attack 1 bite: `attack1`, 16 bones, 8 not in the model) and Needs conversion (Attack 2: rex file `attack2`, 17 of 34 bones match). Velociraptor: To check in game (claw strikes `left_claw_down`, `right_claw_down`, 1 bone each); Needs export (Nublar bite: jptlw file `attack1`); Needs export (Sorna claw strikes: JP3 file); Needs conversion (Sorna bite: JP3 `attack1`, 14 of 28 bones not in the JP3 model). Triceratops: To check in game (`attack1`, 2 bones; `attack2`, 3 bones) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** combat and hunting ("Animations, sounds and visual effects per species" "Why each clip is needed": attacks). Each attack clip carries one `hit` marker that sets the hit tick; the bake fails without it, and `attack_reach` counts from the striking bone (jaw, horn, claw or tail tip) at that tick (D335). The attack sound starts with the action, before the hit (Archie's guide 3a).
**Length and loop:** one-shot. House: T. rex `attack1` 1 s; Velociraptor `attack1` 1.5 s, claw clips 0.5 s with keys from 0 to 0.17 s, `pounce` 2.63 s; Triceratops `attack1` 1 s, `attack2` 1.04 s, `ram` 0.96 s, `ramwindup` 2 s; Dilophosaurus `attack1` 0.92 s; Gallimimus `attack1` 1.04 s, `attack2` 0.83 s (`research_notes/Animation clip references/01_house_numbers.md`). Share of the clip before the hit: 19 % to 72 % across 23 Archie's attacks; bites 29 % to 60 %, a horn 19 % (Archie's guide 3a).

## Beats

**Big biped (Tyrannosaurus bite).** Times on the 2 s blocky bite (`minecraft-up-tyrannosaurus-rex-bite-blend1-01`); film times from the re-timed ambush (`films-jp1-rex-attack-01`) in the text.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | head | Wind-up the other way: neck −9.5° at 0.5 s (blocky bite). From cover the head rises first and the chest follows (film 0 to 0.35 s). | Body still. |
| 0.5 to 0.625 | head, jaw | Head drives forward; gape +65° at 0.625 s (blocky bite). On film the snout projects ahead of the chest and pitches down (0.85 s). | Body follows the head (film 0.35 s). |
| 0.625 to 0.875 | jaw | Jaw shuts to +5° at 0.79 s: the `hit` key (see below). The neck is still going forward, +29.7° at 0.875 s; head −20.5° and body +9.7° at 0.75 s (blocky bite). On film the muzzle sweeps below the hips to grass height 0.8 s after it pitched down (0.85 to 1.65 s). | — |
| 0.875 to 2.0 | head | Recovery: on film the neck reverses 0.15 s after the low point and the head reaches its next high point 0.75 s later, mouth open (1.8 to 2.55 s); stance again at 2.0 s (blocky bite). | Slower than the strike (rule 10). |
| Grab variant | neck | Grab, two fast side shakes of the whole neck, then a throw with a head flick; the body turns into the throw (`films-jp1-rex-attack-02`, no clock). | — |
| Drag variant | head | After the prey drops, the head pulls free and rises with the jaw open to a high point 0.45 s later, pauses 0.1 s, and returns to the prey in 0.35 s (`documentaries-dn-yuty-attack-01` 4.45, 4.9, 5.0 and 5.35 s). | Head stays low on the prey 1.3 s (same record). |

From cover to the low point takes 1.65 s on film (`films-jp1-rex-attack-01`).

**Small biped (Velociraptor bite and claws).** Times on the 2 s blocky kick (`minecraft-up-velociraptor-kick-01`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.3 | head | Head aims at the target before the strike (`science-portugal-secretary-kick-01`); head +30.6° at 0.31 s (blocky kick). Short sniff pumps, then a drop-lunge (`films-jp1-raptor-sniff-01`, no clock). | Arms spread to balance: −120° at 0.25 s, ±140° roll at 0.58 s (blocky kick). |
| 0.3 to 0.8 | head, neck | Lunge head first; the neck extends at the end; the body follows and the tail lifts as a counterweight (`films-sws-raptor-attack-test-01`). | Tail1 +36° at 0.68 s; body −54.8° at 0.81 s (blocky kick). |
| 0.88 to 1.07 | feet | Strikes one after the other: right leg −80° at 0.88 s, left −80° at 1.01 s; lower legs +130° at 0.93 s and +154° at 1.07 s (blocky kick). Contact lasts 0.015 s on a secretary bird (`science-portugal-secretary-kick-01`): `hit` on the first full extension (see below). | Neck1 +45° at 0.875 s, tail2 +32° at 0.85 s, jaw 31.7° at 0.94 s (blocky kick). |
| 1.07 to 2.0 | legs | The leg recoils from its long diagonal reach (`science-trust-secretary-kick-01`); recovery slower than the strike (`films-sws-raptor-attack-test-01`). | Arms keep the balance (`science-trust-secretary-kick-01`). |

**Heavy quadruped (Triceratops horn).** Times on the 1 s blocky attack (`minecraft-fa-triceratops-attack-1-01`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | neck | Wind-up: neck +20° at 0.5 s while the lower forelegs bend −26° (blocky attack). A slow head bow is a valid longer wind-up: 60° over 2 s (`minecraft-bed-goat-ram-attack-01`). Before contact the head can turn to show the frill side-on (`documentaries-pp-trike-fight-01`). A threat before a charge drops the head so horns and frill face forward, one step in (`films-ct-pachy-threat-01`, first-pass time). | Head +12.4° at 0.41 s; beak 18.8° at 0.40 s (blocky attack). |
| 0.5 to 0.75 | neck | Thrust: neck to −14.5° at 0.75 s as the forelegs release (blocky attack). `hit` at the end of the thrust (see below). The release runs about four times faster than the bow (`minecraft-bed-goat-ram-attack-01`). | Forefeet stay planted (inference). |
| 0.75 to 1.0 | neck | Back to stance at 1.0 s (blocky attack). | — |
| Shove | hind legs | Nose to nose, the hind legs dig in (`documentaries-pp-trike-fight-01`). A full horn lock has the skull about 45° nose-down (`science-farke-triceratops-horns-01`). | — |

**Where the `hit` marker goes.** No record shows the first frame of contact, so every placement below is an inference: the marker goes on the first frame where the striking bone reaches the target at full reach, because `attack_reach` is measured from that bone at that tick (D335).

- Bite (T. rex `attack1`, Velociraptor `attack1`): the key where the closing jaw meets the prey, 0.79 s on the blocky bite, 40 % into the clip (Archie's bites: 29 % to 60 %, Archie's guide 3a).
- Claw and kick (Velociraptor claw clips, kick): the first frame the striking foot or claw is fully extended, 0.88 s on the blocky kick; in the house claw clips, the down key inside 0 to 0.17 s (read it in the file).
- Horn (Triceratops `attack1`, `attack2`): the end of the thrust, where the horn tip is farthest forward, 0.75 s on the blocky attack; that is 75 % of the clip, against 19 % for Archie's one horn attack (numbers only).

## Open first

Two video records per body class, best first, then the blocky files.

- **Big biped (Tyrannosaurus):** 1. `films-jp1-rex-attack-01` (A, frames, re-timed): head leads from cover, neck extends, muzzle sweeps below the hips, then lifts. Tooth contact is hidden by the prey. 2. `documentaries-dn-yuty-attack-01` (B, frames, re-timed): head lifts off the prey with an open jaw and drops back. Bodies overlap; jaw contact hidden.
- **Small biped (Velociraptor):** 1. `films-sws-raptor-attack-test-01` (B, frames): puppet lunge, fast strike, slower recovery. Workshop, small in frame; no beat times. 2. `science-trust-secretary-kick-01` (B, frames): a bent leg unfolds into a long diagonal, then recoils. Slow replay: its seconds are not real time.
- **Heavy quadruped (Triceratops):** 1. `documentaries-pp-trike-fight-01` (B, frames): frill shown side-on before contact, hind legs dig in during the shove. Cuts every 2 to 4 s. 2. `films-ct-pachy-threat-01` (B, frames): ceratopsian stand-in drops the head so horns and frill face forward. Ends before any charge; first-pass times.
- **Blocky files:** `minecraft-up-tyrannosaurus-rex-bite-blend1-01` (A, file): wind-up, gape, jaw shut 0.08 s before the neck peaks. `minecraft-up-velociraptor-kick-01` (A, file): two staggered leg strikes with arms spread. `minecraft-fa-triceratops-attack-1-01` (A, file): neck up, neck down, forelegs bend and release.

## Numbers from blocky rigs

- Lengths: 0.8 s (`minecraft-bb-prototype-dinosaur-bite-01`), 1 s (`minecraft-fa-triceratops-attack-1-01`), 2 s (`minecraft-up-tyrannosaurus-rex-bite-blend1-01`, `minecraft-up-velociraptor-kick-01`, `minecraft-bed-goat-ram-attack-01`).
- Jaw or beak 18.8° to 65°; neck −9.5° then +29.7° (T. rex), +20° then −14.5° (Triceratops), +45° (raptor); body −54.8°, legs −80° and lower legs +130° to +154° (raptor) (same records).
- Prototype bite: jaw −38° held from 0.15 to 0.3 s while two neck joints reverse from +10°/+15° to −12°/−18° (`minecraft-bb-prototype-dinosaur-bite-01`).
- Weak: the goat ram keys one bone; take only its slow-bow, fast-release ratio.
- House, numbers only: Velociraptor `attack1` jaw 34°, neck 28°; Triceratops `ram` head 58°, tail 37.5° (01_house_numbers.md).

## Species notes

- **Tyrannosaurus:** check and convert the artist's clips; keep their keys. Striking bone: the jaw (jawLower1 to jawLower5, lowerJaw6B). Air trails on the bite ("Animations, sounds and visual effects per species" effects matrix).
- **Velociraptor:** the claw clips key one bone each; the bites are exports and a conversion. Striking bone: the jaw or a claw; feet end in `toeLeft`/`toeRight`. Air trails on claws and pounce ("Animations, sounds and visual effects per species" effects matrix).
- **Triceratops:** two short clips to check. Striking bone: a horn on `head`. The ram hit raises body-impact dust (D404).

## Code layers

Head look can aim the head through the wind-up; turn it down with the control bone from the strike to the end of the recovery (D348; inference). Tail lag stays on (D403). Breathing stays in code (D338). A hit that keys only upper bones can play while the legs keep moving (Archie's guide 3c; D341 for head clips).

## Faults to avoid

- No wind-up the other way before the strike (rule 6).
- A strike as slow as its wind-up, or a recovery faster than the strike (rules 7 and 10).
- Jaw and neck peaking on the same key (rule 2; the jaw shuts 0.08 s before the neck peaks in `minecraft-up-tyrannosaurus-rex-bite-blend1-01`).
- One start-up for every attack: each attack needs its own first 0.3 to 0.6 s, so the player can tell them apart (`actiongames-mh-yamazaki-startup-craft-01`; the same tells are the source of rule 6).
- No `hit` marker, or one placed before the striking bone reaches the target (guide section 6; D335).

## Gaps

- No live attack with a full clock for any analogue (`research_notes/Animation clip references/07_science.md`: no tier A attack footage). The hit keys are inference from the contact poses; no film record shows the tooth or claw contact.
- No Triceratops charge on film; time to contact with a moving target is code, not clip (Archie's guide 3a).
