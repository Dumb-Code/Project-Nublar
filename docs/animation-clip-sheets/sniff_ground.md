# sniff_ground: nose to the ground

**Open rows:** Gallimimus: sniff ground Missing. Velociraptor: sniff ground Needs export on both models (Nublar row: REPO JP3 file `sniffground`; JP3 row: JP3 file `sniffground`; bones match) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** detection and idle acts; Beta has no scent trails (`docs/plan/feature-specs.md` "Animations, sounds and visual effects per species" "Why each clip is needed"). A hungry animal sniffs air and ground more; an uneasy one sniffs more ("Dinosaur behaviour", Hunger and Stress). Waiting Gallimimus at a full feeder stand nearby, sniff and look around ("Dinosaur behaviour", What the player sees).
**Length and loop:** loop. Mod sniff-ground clips: Dilophosaurus 6.29 s, Triceratops 6 s, T. rex 7.58 s, Brachiosaurus 14.7 s (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 6 to 8 s (inference from the 4.95 s low hold in `documentaries-pp-juvrex-sniffground-01` plus a lower and a lift). Mid biped 7 to 9 s (inference from the 1.9 s bow and the two low sweeps in `craft-billnguyen-rex-display-01`, and the 8.7 s low-then-tall loop in `parksims-pk-dilo-loop-01`).

## Beats

Both feet planted; the weight stays over the feet while the head reaches ahead of them (`science-ethogram-elephant-ground-01`: legs almost still; `documentaries-pp-juvrex-sniffground-01`: feet planted in the low holds). Sniff sounds start on each short pump at the ground.

**Small biped (Velociraptor)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.65 | head | Neck folds down to the surface in about 0.65 s (`documentaries-pp-mononykus-curious-01` 3.25 to 3.9 s); knees bend into a low crouch with the snout near the surface (`films-jp1-raptor-crouch-leap-01` 1.2 s). | Tail held up (`parksims-jwe2reel-raptor-sniff-01`). |
| 0.65 to 5.6 | head | Nose hovers just above the ground with only slight drift for about 4.95 s (`documentaries-pp-juvrex-sniffground-01` 0 to 4.95 s), with short sniff pumps (`films-jp1-raptor-sniff-01`). | Body still. |
| 5.6 to 6.2 | tail | Tail tip flips up, then sweeps down while the nose is still low (`documentaries-pp-juvrex-sniffground-01` 4.95 s). | The head starts up 0.6 s after the tail flick (same record, 5.55 s). |
| 6.2 to 7.5 | head | Head and chest rise; upright with both feet braced about 0.6 s after the head starts up, held about 0.7 s (`films-jp1-raptor-crouch-leap-01` 1.4 to 2.7 s). | Knees straighten after the head; tail lowers last. |

**Mid biped (Gallimimus)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.9 | neck base | The neck pitches down and slightly inward; the muzzle reaches its first low point 1.9 s later (`craft-billnguyen-rex-display-01` 15.9 to 17.8 s). A Gallimimus brings the neck level with the back and the head close to the ground (`films-ct-galli-sniff-01`). | Tail lifts as the head goes down (rule 12; `parksims-jwe2reel-crested-sniff-01`, first-pass time). |
| 1.9 to 2.8 | head | Low hold about 0.9 s with short sniff bobs of about −10° and +7.5°, 0.125 to 0.25 s apart (`craft-billnguyen-rex-display-01` 17.8 s; `minecraft-dtn-dog-sniff-sneeze-01` 0.25 to 0.75 s). | Body still. |
| 2.8 to 5.35 | head | One low side sweep: the head swings out to one side in 1.35 s, then back across the front and down in 1.2 s; the record adds a second, smaller sweep (`craft-billnguyen-rex-display-01` 18.7 to 21.35 s, then 21.75 to 23.95 s). The bill reaches the next patch ahead of the feet, then tracks back under the head (`science-ethogram-elephant-ground-01` 1 to 1.75 s, first-pass time). | Feet stay put (same record). Hold drifts 1 to 3° (rule 9). |
| 5.35 to 7.5 | neck | Head lifts off the ground in about 1 s (`science-ethogram-elephant-ground-01` 3.25 to 4.25 s, first-pass time) and the neck rises to a tall alert (`parksims-pk-dilo-loop-01` 6.7 s, first-pass time). | The change in neck height is what reads (same record). |

## Open first

- **Small biped:** `documentaries-pp-juvrex-sniffground-01` (A, frames, timing checked): a small theropod holds the nose just above the sand for 4.95 s and again for 3.0 s, feet planted; the tail flicks before the head lifts; the bounding turn between the holds is not this clip. Then `films-jp1-raptor-crouch-leap-01` (B, frames, timing checked): a raptor crouched with the snout near the surface, then rising. Also `documentaries-pp-mononykus-curious-01` (A, timing checked): a 0.65 s neck drop to a 2.15 s low hold; the log hides the contact.
- **Mid biped:** `craft-billnguyen-rex-display-01` (A, frames, timing checked): a 1.9 s bow, a 0.9 s low hold and two low side sweeps; the snout stays above the ground; a fan-made Blender T. rex. Then `science-ethogram-elephant-ground-01` (A, frames, first-pass): one patch, the next patch, hover, withdraw, legs still; skip the flehmen curl at the end. Also `films-ct-galli-sniff-01` (B, first-pass): a CG Gallimimus with the neck level and the head low, and `parksims-pk-dilo-loop-01` (B, first-pass): the tall alert after a low sniff.
- **Blocky file:** `minecraft-dtn-dog-sniff-sneeze-01` (A, file, checked_by opus): small sniff bobs before the sneeze breaks them; use only the bobs.

## Numbers from blocky rigs

- `minecraft-up-tyrannosaurus-rex-sniff-blend-01` (B): 3 s, 6 bones; neck −15° at 0.5 s, then −26.25° at 0.864 s; head 25.8° at 1.28 s; body −14.3° and tail1 9.3° at 2.0 s; neck yaw ±10°.
- `minecraft-dtn-dog-sniff-sneeze-01`: head bobs −10°, +7.5°, −10°, +7.5° at 0.25, 0.375, 0.5, 0.75 s.
- `minecraft-bed-sniffer-search-01`: 2 s loop; head reaches [+38.3, −21.6, −17.4]° at 1.875 s while the legs walk ±35°. Weak for an in-place sniff: the sniffer walks.
- Mod: Dilophosaurus `sniffground` 100 bones, body 22.1°, neck 28.4°, tail 23.5°; Triceratops neck 27.4°; T. rex neck 17.8°; Brachiosaurus neck 77.7° (01_house_numbers.md).

## Species notes

- **Velociraptor:** both rows are exports of the JP3 `sniffground`: keep the keys. neck1 to neck5; tail1 to tail4 carry the raised tail and the flick.
- **Gallimimus:** neck1 to neck8 make the long bow from its tall S-neck (`research_notes/Animation clip references/02_films.md`); legs stay straight as in its graze pose (`actiongames-isle-galli-graze-01`). Keep the bill above the ground: beak contact is `ground_peck` (inference; rule 19).

## Code layers

Turn head look down with the control bone while the head is at the ground; let it ease back in for the tall alert (D348, D403). Neck reach stays off; key the snout at a nominal ground height. Breathing, tail lag and footfall bounce stay in code.

## Faults to avoid

- Head down with no tail lift (rule 12).
- Smooth head sweeps with no holds (rule 8).
- Sniff bobs large and evenly spaced (rule 15; the dog file keeps them small).
- A Gallimimus sniff with beak strikes that reads as `ground_peck` (rule 19).
- Feet that slide as the head reaches ahead (rule 5).

## Gaps

- No ornithomimid or ratite sniffing the ground in a clear, timed shot: the Gallimimus beats rest on a fan-made Blender T. rex, an elephant, a game Dilophosaurus loop and a blocky dog; the only Gallimimus record is a series head-low walk at first-pass times. The kiwi hover (`science-cunningham-kiwi-scent-01`) is text only.
- The sniff pumps themselves are not timed in any video record; they come from a blocky dog file.
