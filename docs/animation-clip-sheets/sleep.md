# sleep: sleep

**Open rows:** Tyrannosaurus: Needs export, Rex file `sleeping` (bones match). Velociraptor: the Nublar model's `sleep` is done (2.75 s, not an open row); the JP3 (Sorna) model Needs export, JP3 file `sleep`, `sleep2` (bones match). Dilophosaurus: Placeholder, `sleep` is an empty clip. Triceratops: Placeholder, the rest clip stands in; no own sleep pose. Brachiosaurus: Placeholder, `rest` (8.25 s, REPO `sleep`) stands in. Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal sleeps inside its sleep window, on dry ground, with no threat near and not starving ("Dinosaur behaviour", Rest). It shows Zzz and bubbles ("Animations, sounds and visual effects per species"), and snow builds up in snow ("Animations, sounds and visual effects per species" effects). Damage or a threat wakes it; a natural stir ends the sleep and the animal lies down again ("Dinosaur behaviour", Stamina and sleep). A group sleeps on its leader's offset ("Dinosaur behaviour"). Order: rest, sleep, get up ("Dinosaur behaviour" ladder).
**Length and loop:** every sleep clip is an entry: it starts on the last keys of the rest clip before it (Species notes), moves into the sleep pose and holds its last frame. After the last key only the code breath moves. The mod's own entries work this way: Velociraptor Nublar `sleep` 2.75 s and the Brachiosaurus stand-in `rest` 8.25 s, both hold last frame (`research_notes/Animation clip references/01_house_numbers.md`). Entry lengths (inference): small and mid biped 2.5 to 4 s, big biped and heavy quadruped 3 to 5 s, sauropod 6 to 8 s. One lying pose cannot serve rest, sit and sleep (00_inventory.md). A sleep entry is a quiet action: no dip before it (rule 6).

## Beats

Small biped (Velociraptor) and mid biped (Dilophosaurus, Gallimimus): a bird-like curl from the sternal rest pose. Support: belly and folded legs throughout. Times are timing checked.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.0 (Dilophosaurus 0 to 1.6) | head | Velociraptor and Gallimimus: the neck folds inward and the head tucks against the flank (`parksims-pk-raptor-guardnest-02` t=7.9; `actiongames-isle-beipi-sleep-01`; `science-gao-mei-sleep-01`: head behind the right elbow, tail curled on the same side). Dilophosaurus: the neck reaches forward, pauses halfway for about 0.6 s, and the chin reaches the ground (`parksims-pk-dilo-restidle-01` t=0 to 1.6). | Neck groups peak 2 ticks (0.1 s) apart, head first (rule 2). |
| 1.0 to 2.2 | tail | Velociraptor: after the head is in, the tail sweeps forward round the body and closes the curl in about 1.2 s (raptor t=8.85 to 10.05). Dilophosaurus: the neck stays bent with the chin down (`minecraft-fa-dilophosaurus-sleep-2-01`, neck about +60°). | Tail groups peak 2 ticks apart, base first (rule 2). |
| 2.2 (last key) | none | Last key: the curl. Hold it (raptor t=10.05: head tucked for about 5.8 s). A Gallimimus can instead let the upright neck droop slowly over the entry (`science-lesku-ostrich-sleep-01`, REM droop, source-video seconds). | Breathing is code. |

Big biped (Tyrannosaurus) and heavy quadruped (Triceratops): the head goes down on the ground. Support: belly and folded legs.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.3 | head | T. rex: the head drops and the snout rolls a little to the side; the jaws close as the cheek reaches the ground (`films-reb-rex-settle-01` t=0 to 1.3). The JWE3 rex puts the chin down in 0.5 to 0.7 s (`parksims-jwe3-rex-sleep-getup-01` t=0 to 0.5; `parksims-jwe3-rex-restdown-01` t=20.35 to 21.05). Triceratops: head and beak flat, frill upright (`documentaries-pp-trike-sleep-01`), lowered over about 2 s (`parksims-jwe2-trike-lying-01`, first-pass times). | Neck groups peak 2 ticks apart, head first (rule 2). |
| 1.3 to 2.5 | hind leg; Triceratops: neck | T. rex: a raised hind foot finishes lowering after the head is down (`films-reb-rex-settle-01` t=2.0). Triceratops: neck pitch lower than in rest idle (`minecraft-up-triceratops-sleep-01` +12.5° to +17.5° against +22.5° to +27.5° in `minecraft-up-triceratops-sit-01`). | The head settles once on the ground (inference). |
| 2.5 (last key) | none | Hold. The JWE3 rex stays low for 8.45 s (`parksims-jwe3-rex-sleep-getup-01` t=0.5). The T. rex jaw may hang a little open (`films-reb-rex-sleep-01` notes; `actiongames-mh-anja-sleep-01`). A heavy sleeper does not react at all (`documentaries-ia-glyptodont-sleep-01`). | Breathing is code. |

Sauropod (Brachiosaurus). No real sauropod sleep pose is known (`research_notes/Animation clip references/07_science.md`); all times are inference.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 3.0 | neck base | From the upright-neck rest pose the neck base lowers first and the head arrives last (class table). | Neck groups peak 2 ticks apart, base first (rule 2). |
| 3.0 to 6.0 | neck | The neck curls forward, or folds back so the head rests on the flank or the ground (`science-giraffes-angolan-sleep-01`; its 54.5 s median and 121.9 s mean are sleep bout lengths, not transition times). JWE3 shows the curled-forward end pose only, on a second animal already posed, with the head not seen reaching the ground (`parksims-jwe3-brachio-lying-01` t=17). | none |
| 6.0 to 8.0 (last key) | tail | The tail curls toward the body to the JWE3 end pose (t=17); the start and length of the wrap are inference. | Hold the last frame. |

## Open first

Small biped (Velociraptor): 1. `parksims-pk-raptor-guardnest-02` (A, frames, timing checked): neck fold (t=7.9) before the tail sweep (t=8.85 to 10.05), 5.8 s tucked hold. It sleeps on a nest; the pose fits a plain sleep. 2. `actiongames-isle-beipi-sleep-01` (B, frames): the tucked bird-style pose; editor scrubbing, poses only.
Mid biped (Dilophosaurus, Gallimimus): 3. `parksims-pk-dilo-restidle-01` (A, frames, timing checked): chin-down with the halfway pause; skip the side roll. 4. `science-lesku-ostrich-sleep-01` (A, frames, checked_by opus): eyes can stay open in slow-wave sleep; the neck droops slowly in REM.
Big biped (Tyrannosaurus): 5. `parksims-jwe3-rex-sleep-getup-01` (A, frames, timing checked): chin down and an 8.45 s low hold; skip the dust. 6. `films-reb-rex-settle-01` (B, frames, timing checked): head drop with a roll and closing jaws; grass hides the contact.
Heavy quadruped (Triceratops): 7. `documentaries-pp-trike-sleep-01` (B, frames): head and beak flat, frill upright; infrared. 8. `parksims-jwe2-trike-lying-01` (B, frames): the 2 s head lowering; probably an injured animal. Both first-pass.
Sauropod (Brachiosaurus): 9. `parksims-jwe3-brachio-lying-01` (B, frames): the curled end pose only; first-pass. 10. `parksims-pz-elephant-liedown-01` (A, frames, timing checked): 5.95 s of stillness once down; the side lying is deep sleep.
Blocky files: `minecraft-up-velociraptor-sleep-01` and `minecraft-up-triceratops-sleep-01` (A, file, checked_by opus).

## Numbers from blocky rigs

- Loops, used here for the pose only: 2.25 s (`minecraft-bed-fox-sleep-01`, re-measured), 6 s (`minecraft-fa-dilophosaurus-sleep-2-01`, re-measured), 8 s (`minecraft-up-velociraptor-sleep-01`, `minecraft-up-triceratops-sleep-01`, `minecraft-up-brachiosaurus-sleep-01`). None has an entry: the Unusual Prehistory and Fossils clips drive 10 to 22 bones by expressions with no timed keys, so their "beats" are samples of an oscillation, and that oscillation is the breath that is code here.
- Curl: tail1 yaw −35° to −45°, tail2 peaking about 0.667 s later (velociraptor); body roll −90°, head yaw −115°, tail −125° (fox); lowerBody roll −100°, neck +58.5° to +61.5° (FA dilophosaurus, on its side).
- Neck +12.5° to +17.5° (triceratops); brachiosaurus peaks neck −23.75°, head +34.75°, jaw up to 10°. Jaw 10° in all three Unusual Prehistory clips.

## Species notes

- **Tyrannosaurus:** entry 3 to 5 s, hold last frame (inference). Starts on the last keys of `rest` (3.46 s): hips lowered 24.8 units, neck1 9.6°, tail1 −17.3°; `restidle` holds the same hips and tail (mod file `tyrannosaurus_rex.animation.json`). A side-lying sleep (`documentaries-pp-tarbo-wake-01`) is a second pose, not this row.
- **Velociraptor:** the Nublar `sleep` (2.75 s, 25 bones) starts on the last keys of the Nublar `rest` (hips −10°, lowered 19 units, neck1 5°, tail1 −7.72°) and ends at neck1 41.38°, tail1 −12.27° (mod file `velociraptor.animation.json`). JP3 model: export `sleep` and `sleep2`; they start from the JP3 rest pose.
- **Dilophosaurus:** the mod `rest`, `restidle` and `sleep` are empty; start on the last pose of the converted "Sit (rest)" clip (sit.md). Entry 2.5 to 4 s, hold (inference). Frill shut (inference).
- **Gallimimus:** no lying clip yet; start on the last pose of its new "Sit (rest)" clip. neck1 to neck8: tuck or droop. Entry 2.5 to 4 s, hold (inference).
- **Triceratops:** starts on the last keys of `rest` (2.29 s): hips lowered 11.41 units, neck1 yaw 22.38°, head −30.69°, tail1 yaw 9.91° (mod file `triceratops.animation.json`). Entry 3 to 5 s, hold. Lie on the chest; side lying is for deep sleep only (inference; `craft-pucora2019-herbivores-restdown-01` notes).
- **Brachiosaurus:** starts on the last keys of `rest2` (6.58 s, the rest stand-in): Root roll −21° and lowered 17.39 units, body 21°, neck1 2.46°, neck2 −11.27°, neck4 10.68°, head1 −13.87°. `rest` (8.25 s) and `restidle` end with the same Root and body but neck1 65.02°, neck2 28.73°, neck4 28.81° (mod file `brachiosaurus.animation.json`). Entry 6 to 8 s, hold. Leave body_breathing and shoulder1_breathing to code (inference).

## Code layers

- Breathing is the only motion after the entry, and it is code (D338, D360). Zzz and bubbles are effects ("Animations, sounds and visual effects per species").
- Turn head look off with the control bone for the whole sleep (D348; inference: the animal is asleep).
- No tail lag or footfall bounce.

## Faults to avoid

- A sleep pose that matches the rest or sit pose (rule 19; 00_inventory.md).
- A keyed sway on the breath rhythm (guide section 1, item 5).
- Neck groups, or tail groups, reach the curl on the same key (rule 2); the head goes in before the tail sweeps (`parksims-pk-raptor-guardnest-02`).
- A dip before the entry: a quiet action needs none (rule 6).
- A tail wrap that passes into the legs or the ground (guide section 6: no part through the body).

## Gaps

- No known real sauropod sleep pose and no timed sauropod sleep entry. JWE3 shows a lying Brachiosaurus already posed with the neck curled forward and the tail wrapped; the blocky file holds a lowered neck and raised head with no entry; the giraffe gives a living folded-neck pose.
- No live animal record times the change from rest to sleep; the times come from games and a film. The ostrich chick figure of 8 to 40 s is sleep onset after stillness, not motion (`science-lyamin-ostrich-chick-rest-01`).
- No ceratopsian sleep has checked times; the Triceratops head lowering is a first-pass time. The Dilophosaurus sleep rests on one game loop and one blocky file.
