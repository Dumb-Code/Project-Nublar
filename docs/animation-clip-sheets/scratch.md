# scratch: scratch or rub

**Open rows:** Velociraptor: To check in game, the mod `scratch` (11 of 41 bones not in the model). Triceratops, Brachiosaurus, Gallimimus: Missing, nothing stands in (`research_notes/Animation clip references/00_inventory.md`). The Tyrannosaurus and the Dilophosaurus have a `scratch` clip (`research_notes/Animation clip references/01_house_numbers.md`).
**Plays when:** an idle act on every species, one of the T. rex card extras ("Animations, sounds and visual effects per species" "Why each clip is needed"). Idling means standing, looking, sniffing, scratching and short sits ("Dinosaur behaviour", Rest). Scratch is in the idle list of all six ("Dinosaur behaviour").
**Length and loop:** one-shot that returns to the idle pose (rule 22: one small act, then back). Mod scratch clips loop: Velociraptor 1.75 s, Dilophosaurus 4.625 s, Tyrannosaurus 6.125 s (01_house_numbers.md). Small biped 2 to 2.5 s (`minecraft-up-velociraptor-scratch-blend1-01` 2 s, with the recovery stretched; inference). Mid biped 4.5 to 5.5 s (`documentaries-pp-deino-scratch-01`: 5.5 s from the first beak lift to the low hold). Heavy quadruped 6 to 7.5 s (`parksims-pzreel-elephant-scratch-01`: the trunk drops at 4.45 s, after the rub; `parksims-pz-elephant-scratch-02`: a step forward at 7.35 s, clear of the object at 8.5 s). Sauropod 8 to 10 s (inference, class table "everything slow"). Video times here are timing checked unless marked first-pass.

## Beats

Small biped (Velociraptor): head to the arm. Both feet stay planted; the clip has no leg keys.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.17 | head | Head pitches about 30° toward the left arm (`minecraft-up-velociraptor-scratch-blend1-01` +30° at 0.167 s). | neck1 peaks +30° at 0.25 s, about 2 ticks after the head (same; rule 2). |
| 0.17 to 0.5 | arm | Upper arm lifts to −90° at 0.333 s and eases to −81° at 0.5 s (same). The head reaches before the arm does (`research_notes/Animation clip references/06_minecraft.md`). | Forearm and finger peak 1 tick after the upper arm (inference). |
| 0.5 to 1.6 | neck | The snout works at the arm: neck1 deepens to +54° by 1.58 s (same). Two or three short nibbles at the arm feathers (`actiongames-isle-beipi-scratch-01`: beak nibbles the arm; no timing). | Quills on the arm lift with the nibbles (inference). |
| 1.6 to 2.4 | arm | Arm drops first, then neck and head return (inference; the file returns all at 2.0 s). Make the return slower than the reach (inference). | Tail makes one small counter drift (inference). |

Variant, only if the rig reaches: a foot scratch. One foot lifts at 0.25 s while the other stays planted, the toes fold under the breast by 0.75 s and the head comes down to them by 2.0 s (`science-birding-gull-scratch-01`; first-pass times in playback seconds, playback speed not calibrated, so they may not be real time). Support: one foot, with the tail as balance.

Mid biped (Gallimimus): beak to the breast. Both feet planted; the torso stays square (`documentaries-pp-deino-scratch-01` t=0). The record shows the sweeps but no beak contact; the nibbles are inference.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.0 | head | The beak lifts and reaches level to one side (deino t=0 to 0.75), then holds 0.25 s. | Neck groups peak 2 ticks (0.1 s) apart, head first (rule 2). |
| 1.0 to 1.85 | head | The head swings across the front of the chest; the beak points down at the breast (t=1.0 to 1.85). | Lower neck follows (inference). |
| 1.85 to 3.4 | head | The beak works at the breast feathers: 2 to 3 short nibbles (inference). | Body still. |
| 3.4 to 4.3 | head | The beak hangs in front of the shoulder for about 0.9 s (t=3.4). | none |
| 4.3 to 5.5 | head | Head lifts and returns to the carry pose (t=4.3 to 5.5). Skip the open-bill snap at t=4.3: it is a fly snap, not a scratch. | Neck groups peak 2 ticks apart on the way back, head first (rule 2). |

Hand variant: a close-up shows the hand claws raking the chest in 3 strokes of about 0.7 s each (`documentaries-pp-deino-scratch-01` notes; first-pass time).

Heavy quadruped (Triceratops) and sauropod (Brachiosaurus): rump rub on a solid object. The elephant records serve both; the elephant's trunk is its relief sign, and the head or neck takes that part here (inference). Sauropod: stretch each row by about 1.3 (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.75 | head | The head reaches forward, then lifts, as the hindquarters press back into the object (`parksims-pzreel-elephant-scratch-01` t=0 to 0.75: trunk forward, then curled up above the tusks). | Legs braced; weight back onto the hind feet and the object (inference). |
| 0.75 to 2.0 | tail | A delayed relief sign: the tail flicks up and out after the head is high (reel t=1.35 to 1.85; `parksims-pz-elephant-scratch-02` t=1.9). | Sauropod: the neck base lifts first, the head last (class table). |
| 2.0 to 4.5 | hips | The hindquarters shift against the object with small weight shifts (reel t=2.85; in game t=2.75), and the tail flicks a second time (reel t=3.5). The head stays high for about 3.3 s (in game t=1.45 to 4.75). Vary the shift sizes (inference). | Weight moves from one hind foot to the other (inference). Forefeet planted. |
| 4.5 to 6.0 | head | The head drops after the rubbing stops (reel t=4.45 to 5.1; in game t=4.75 to 5.45); the weight moves forward (in game t=5.95). | Forefeet take the weight back. |
| 6.0 to 7.5 | body | Settle clear, in place. The in-game elephant steps forward at t=7.35 and clears the object at t=8.5; keep the clip in place (inference). | Tail lowers last. |

## Open first

Small biped (Velociraptor): 1. `science-birding-gull-scratch-01` (A, frames): gull; the support switch to one foot and the foot path under the breast, for the foot variant. Uncalibrated playback; do not scale the toe strokes to a raptor. 2. `actiongames-isle-beipi-scratch-01` (B, frames): feathered theropod, hand to the face and beak to the arm feathers; editor scrubbing, poses only. Then `minecraft-up-velociraptor-scratch-blend1-01` (A, file, checked_by opus), the source of the table: head-first reach to the arm; do not copy the return of all bones on one key at 2.0 s.
Mid biped (Gallimimus): 3. `documentaries-pp-deino-scratch-01` (B, frames, timing checked): Deinocheirus; the beak sweep across the breast on a still body. No contact is visible; skip the bill snap. Then 1 (gull) for a foot scratch.
Heavy quadruped (Triceratops) and sauropod (Brachiosaurus): 4. `parksims-pzreel-elephant-scratch-01` (A, frames, timing checked): animator playblast; trunk lift first, delayed tail flick, trunk drop after the rub. The view changes before the elephant leaves the post. 5. `parksims-pz-elephant-scratch-02` (A, frames, timing checked): the same rub in game: a 3.3 s high hold, then the weight forward and one step off the object. Then `minecraft-up-psittacosaurus-scratch1-01` (A, file, checked_by opus): arm −97.5°, neck roll 30° and head roll 14.3°, all at 1.5 s.

## Numbers from blocky rigs

- Lengths 1.5 s (`minecraft-up-barinasuchus-scratch-blend1-01`, re-measured), 2 s (`minecraft-up-velociraptor-scratch-blend1-01`, `minecraft-up-psittacosaurus-scratch1-01`).
- Bones keyed: 2 (barinasuchus), 6 (psittacosaurus), 7 (velociraptor).
- Arm: −90° at 0.333 s (velociraptor), −97.5° at 1.5 s (psittacosaurus), second segment 76.45° at 1.35 s (barinasuchus). Neck +54.33° at 1.58 s (velociraptor), roll 30° at 1.5 s (psittacosaurus). Head +30° at 0.167 s (velociraptor). Body −7.07° and tail 9.66° at 0.5 s (psittacosaurus).
- Weak: psittacosaurus puts the arm, neck and head peaks on one key at 1.5 s (neck and head: rule 2); barinasuchus moves the arm with no contact target.
- Mod scratch clips: neck 19.5° to 26.4°, head 9.8° to 30.9°, body 12.5° to 21.6°, 41 to 100 bones keyed (Velociraptor, Dilophosaurus, Tyrannosaurus; 01_house_numbers.md).

## Species notes

- **Velociraptor:** bicepLeft, forearmLeft, leftMiddleFinger, quills14 to quills17 on the arms; neck1 to neck5 (01_house_numbers.md). Short arms: check that the snout meets the arm with no part through the body.
- **Gallimimus:** neck1 to neck8; armLeft1, armLeft2, leftArmMiddleFinger and the right chain. The long neck brings the beak to the breast; the body stays still.
- **Triceratops:** hips, body, tail1 to tail4, neck1, neck2, head. No reference shows a forelimb or hind foot reaching the head; the rub needs no reach (inference).
- **Brachiosaurus:** hips, body, tail1 to tail5, neck1 to neck7. The neck replaces the trunk as the relief sign (inference).

## Code layers

- Turn head look down with the control bone while the head works at the body (D348; inference for scratch).
- Breathing, tail lag and footfall bounce stay code.

## Faults to avoid

- No part away from the contact reacts: the elephants lift trunk and tail (`research_notes/Animation clip references/04_parksims.md` taste notes). This makes the rub a whole-body act: rule 22's 2° limit for a one-part quirk does not fit it, nor the raptor's head-and-arm scratch (inference).
- Shifts of one size at equal gaps (rule 15).
- Neck and head peak on one key (rule 2).
- The body centre is not over the loaded foot when a foot lifts (rule 5).
- The hand or snout passes into the body (guide section 6: no part through the body).

## Gaps

- No ceratopsian or sauropod scratch: both rest on elephants. The rub needs a block or log behind the animal; "Animations, sounds and visual effects per species" does not say how the game finds one.
- No reference for a free-standing heavy-quadruped scratch.
- No ornithomimid record shows the beak touching the body; the Gallimimus nibbles are inference.
- Whether the Velociraptor foot scratch fits the rig is not known.
