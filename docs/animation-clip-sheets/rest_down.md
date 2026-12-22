# rest_down: lie down to rest

**Open rows:** Brachiosaurus: Placeholder. Stand-in: `rest2` (REPO `rest`). One lying pose cannot serve rest, sit and sleep (`research_notes/Animation clip references/00_inventory.md`). The Dilophosaurus and Gallimimus rest lie-downs are filed as "Sit (rest)" rows of type `sit`; their beats are in sit.md.
**Plays when:** resting (lying down awake) starts when the animal is tired or the herd pauses, and ends when stamina recovers or the leader gets up ("Dinosaur behaviour", Rest). In the stamina "wants" band the animal lies down with its rest clip ("Dinosaur behaviour", Stamina and sleep). The Brachiosaurus rests in open ground at night and sleeps ("Dinosaur behaviour"). Order: rest, then rest idle or sleep, then get up ("Animations, sounds and visual effects per species" "Why each clip is needed"; "Dinosaur behaviour" ladder).
**Length and loop:** hold on the last frame; the last pose is the first pose of rest idle ("Animations, sounds and visual effects per species" states this for the Triceratops; the same for the Brachiosaurus is inference). Mod clips: Brachiosaurus `rest2` 6.58 s and `rest` 8.25 s, both hold last frame; Tyrannosaurus `rest` 3.46 s, Triceratops `rest` 2.29 s, Velociraptor `rest` 1.375 s (`research_notes/Animation clip references/01_house_numbers.md`). Use 7 to 9 s for the Brachiosaurus (`science-rbb-giraffe-down-01`: support change about 8 s, first-pass time; class table: everything slow, and the one quick sauropod move is the drop from a rear). An elephant calf goes from the forefoot brace to the flank on the ground in about 2 s, and its legs settle 0.8 s later (`parksims-pz-elephant-liedown-01` t=1.75 to 4.6, timing checked). An adult is slower (inference).

## Beats

Sauropod (Brachiosaurus). Two live orders exist: forequarters first (giraffe, cow, horse) and hindquarters first (elephant, rhino) (`research_notes/Animation clip references/07_science.md`). The table uses the giraffe order: the long neck and high shoulders match the Brachiosaurus (inference). All times in this table are first-pass times: the giraffe record has no timing check, so a time can be off by 0.5 s or more. The elephant order follows the table.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.5 | neck base | The neck base starts down first and the head arrives last (class table; rule 1); the head checks the ground before the drop (`research_notes/Animation clip references/04_parksims.md`). The stance widens and the trunk pitches down at the front (`science-rbb-giraffe-down-01` t=1.5). | All four feet carry the weight; forefeet spread. The tail tip lifts a little as the head goes down (rule 12; size is inference). |
| 1.5 to 3.5 | forelegs | Forelegs fold; the forequarters go low while the pelvis stays high (giraffe t=3.5). The two forelegs do not fold on the same tick (rule 4); the gap is inference. | Support: hind feet and folded forelegs. The neck starts to rise again (giraffe t=3.5). |
| 3.5 to 5.0 | neck | Neck comes upright while the hindquarters sink (giraffe t=5): head and hips trade height. | One distal limb projects to the side (giraffe t=5). The tail comes to rest on the ground (inference). |
| 5.0 to 8.5 | hips | Hind legs fold, one after the other (rule 4); the pelvis settles and the trunk reaches the ground. The neck ends diagonally up (giraffe t=8.5). | After belly contact the body dips a little further and comes back: one small settle (rule 13). Support: trunk on the ground. |
| 8.5 to 9.0 | none | Small settles, then the rest-idle first pose: legs folded, neck up (`parksims-jwe3-brachio-lying-01` t=9.0, first-pass time). | Hold last frame. |

Elephant order (alternative, timing checked on a calf): the trunk swings out as the weight shifts (`parksims-pz-elephant-liedown-01` t=0 to 1.25). The near forefoot reaches forward to brace (t=1.75). The hindquarters sit while the forefeet stay in front (t=2.75). The chest tips and the lower shoulder drops (t=3.3), and the flank meets the ground (t=3.8). The calf then lies on its side; that side pose belongs to sleep, not to rest (inference; `craft-pucora2019-herbivores-restdown-01` notes put side lying in deep sleep only). Wild adults lower the hindquarters with the forelegs braced, then flex the forelegs until chest and elbows touch (`science-mckay-elephant-down-01`). The rhino tucks one hind leg, lowers that haunch, reaches the forefeet forward and sinks the chest (`science-owensmith-rhino-rest-01`).

## Open first

Sauropod (Brachiosaurus), the only class with an open row:

1. `parksims-pz-elephant-liedown-01` (A, frames, timing checked): Planet Zoo elephant calf. Read the hindquarters-first order: brace, sit, chest tip, flank. Do not copy the roll onto the side, or the calf speed.
2. `science-rbb-giraffe-down-01` (A, frames): giraffe. Read the three stages: shoulders down, neck back up, pelvis last. First-pass times; the far leg is hidden by the watermark.
3. `science-mckay-elephant-down-01` (B, page): wild Asian elephants, hindquarters first. No timing.
4. `science-ahrens-horse-down-01` (B, frames): horse; about 1.5 s from the first carpal fold to the flank on the sand (first-pass time). Shoulders first. Skip the roll after it.
5. `minecraft-up-triceratops-sit-start-01` (A, file, checked_by opus): blocky quadruped lie-down with the neck and tail counterweight. 1 s is far too fast for a sauropod (rule 11).

## Numbers from blocky rigs

- Lengths: 1 s, hold last frame (`minecraft-up-triceratops-sit-start-01`, `minecraft-up-barinasuchus-sit-start-01`, `minecraft-up-ulughbegsaurus-sit-start-01`). Bones keyed 13 to 16.
- Neck +25° at 0.625 s and tail +30° at 0.75 s, then tail +22.5° at 1.0 s as the legs fold to −77.5° (triceratops). Body −25° at 0.71 s (triceratops), −15° at 0.75 s (barinasuchus), −30° at 0.79 s (ulughbegsaurus).
- Leg joints fold 77.5° to 90° by 1.0 s. The triceratops keys its left leg first (−57.5° at 0.625 s); both legs reach −77.5° at 1.0 s.
- Weak for a sauropod: all are 1 s drops (rule 11). Use them for the order of neck, tail and leg keys only.
- Mod Brachiosaurus `rest2`: body 21°, neck 15.4°, head 13.9°, tail 22.9°, 34 bones; `rest`: neck 65.0° (01_house_numbers.md).

## Species notes

- **Brachiosaurus:** Root holds hips and the hind legs (thighLeft, thighRight to footLeftRear, footRightRear); hips holds body, tail1 to tail5 and the front legs (deltLeft, deltRight to footLeftFront, footRightFront); body holds shoulder1, which holds chest and neck1 to neck7 (01_house_numbers.md). About 29 t: the neck base leads and the head arrives last; holds of 4 s or more (class table). The tree has body_breathing and shoulder1_breathing bones: leave them to the breath layer (inference). The rest pose must differ from the sit and sleep poses (00_inventory.md). Rest on the chest, not on the side (inference; `craft-pucora2019-herbivores-restdown-01` notes keep side lying for deep sleep).

## Code layers

- Turn head look down with the control bone during the drop (D348; inference), and let it back in for rest idle.
- Breathing is code (D338); do not key the breathing bones.
- Tail lag and footfall bounce do not apply: the animal does not turn or walk.
- "Animations, sounds and visual effects per species" does not say how the feet-on-ground layer ("Species core") behaves while the legs fold; see Gaps.

## Faults to avoid

- A drop that reads as a fall: blocky 1 s drops and the WWD 0.5 s drop (`documentaries-wwd25-torvo-liedown-01`) are too fast for this mass (rule 11).
- Two feet leave or touch the ground on the same tick (rule 4).
- The trunk rotates before the loaded feet are set; name the support at every main pose (rule 5).
- No tail counterweight while the head goes down (rule 12).
- No small settle after belly contact (rule 13).
- A get-up that is this clip with its key times reversed: the get-up needs its own timing and head path (rule 23).

## Gaps

- No sauropod lie-down in any source; the beats are giraffe and elephant stand-ins.
- The giraffe times are first-pass; no timing-checked forequarters-first record exists.
- Forequarters-first against hindquarters-first is a stand-in choice (inference). Read the mod Brachiosaurus `getup` (7 s, 01_house_numbers.md) first, so that the new lie-down's timing and head path differ from it (rule 23).
- Whether the feet-on-ground layer turns off while the legs fold is not in F2.15.
