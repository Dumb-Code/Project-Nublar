# shake_head: head shake

**Open rows:** Velociraptor: Needs export, JP3 file `shakehead` (bones match); only the Sorna list has it. Gallimimus: Missing, nothing stands in (`research_notes/Animation clip references/00_inventory.md`). The other four species have a head shake in the mod (`research_notes/Animation clip references/01_house_numbers.md`).
**Plays when:** idle and detection ("Animations, sounds and visual effects per species" "Why each clip is needed": look left, look right, shake head). Head shake is in the idle list of both species ("Dinosaur behaviour"). Look, speak and similar clips that move only the head, neck, jaw or tail play over walking (D341); a head shake is such a clip (inference).
**Length and loop:** one-shot. Mod head shakes: Dilophosaurus `head_shake` 1.65 s, Tyrannosaurus `shakehead` 3.08 s, Triceratops `headshake` 3 s, Brachiosaurus `shakehead` 4.04 s; the Velociraptor `shakebody`, which is a head shake, 4.33 s (01_house_numbers.md, 00_inventory.md). Small biped 1.0 to 1.5 s and mid biped 1.2 to 1.8 s (`science-aquarium-penguin-shake-01`: reversals in 0.5 s, settled at 0.875 s, first-pass times read at 8 frames per second; the rest is lead-in and settle, inference). Use the export as it is for the Velociraptor; check it against these beats.

## Beats

Small biped (Velociraptor) and mid biped (Gallimimus). The penguin and panda records serve both; the penguin times are first-pass times; mid-biped times in brackets (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.2 (0 to 0.3) | head | The head drops a little before the shake (`actiongames-pot-eotri-shake-01`: head to its lowest point first, first-pass). Optional: a head shake is a quiet act and rule 6 asks no dip. | Body and legs unkeyed (D341). |
| 0.2 to 0.7 (0.3 to 0.9) | head | Three to four side-to-side reversals in about 0.5 s on a fixed trunk (`science-aquarium-penguin-shake-01` t=0.125 to 0.5). Couple yaw with roll so the path is diagonal (`minecraft-bed-panda-headshake-01` ±20° yaw and roll). | Upper neck peaks 1 tick (0.05 s) after the head (inference; see Faults). |
| 0.7 to 1.0 (0.9 to 1.3) | head | Each reversal smaller than the last (inference); the head steadies (penguin t=0.625). | Arms settle after the head (penguin flipper lowers after the head; inference for arms). |
| 1.0 to 1.4 (1.3 to 1.8) | neck | Head and neck return to the carry pose (penguin t=0.875). | Tail tip may make one small late drift (inference). |

No feet leave or load the ground; the legs belong to the idle or walk under the clip.

## Open first

Small biped (Velociraptor): 1. `science-aquarium-penguin-shake-01` (A, frames, checked_by opus): penguin; the number of reversals in 0.5 s on a fixed trunk. First-pass times read at 8 frames per second; it clears salt, so do not label it a sneeze. 2. `parksims-jwe2reel-raptor-sniff-01` (B, frames): a game dromaeosaur tossing its head with an object in the jaws; quick and light. A toss, not a shake; first-pass times.
Mid biped (Gallimimus): 1 (penguin), then 3. `documentaries-pp-deino-scratch-01` (B, frames, timing checked): Deinocheirus for the Gallimimus neck; neck sweeps of 0.75 to 0.85 s with short holds on a still body (t=0 to 1.85). A beak sweep and a snap, not a shake: do not copy the sweeps as reversals.
Blocky files: 4. `minecraft-up-psittacosaurus-shake-01` (A, file, re-measured): neck and head roll ±10°; skip its trunk and tail keys for an overlay clip. 5. `minecraft-bed-panda-headshake-01` (B, file, re-measured): yaw and roll coupled at ±20° on a 1.10 s period; one joint, expression-driven.
Trigger idea: `science-sauer-ostrich-yawn-01` (B, page): resting ostriches flick the head sideways to clear mucus; no timing.

## Numbers from blocky rigs

- Lengths: 1.10 s period (`minecraft-bed-panda-headshake-01`), 2 s (`minecraft-up-psittacosaurus-shake-01`), 4.5 s (`minecraft-up-tyrannosaurus-rex-shake-blend-01`).
- Bones keyed: 0 (panda, expression-driven), 7 (tyrannosaurus), 9 (psittacosaurus).
- Head: ±20° yaw and roll (panda); −10° roll at 0.58 s (psittacosaurus); −30° pitch with the jaw at 40° at 2.5 s (tyrannosaurus). Neck roll +10° at 0.52 s (psittacosaurus), so the neck leads the head by 0.06 s.
- Weak: psittacosaurus also keys body roll 10° and tail −19.3°, and the tyrannosaurus clip is a whole-body shake with an open mouth; neither can play over walking (D341).
- Mod head shakes: neck 13.5° to 24.5°, head 3.0° to 32.1°, 4 to 112 bones keyed (Dilophosaurus, Tyrannosaurus, Triceratops, Brachiosaurus, Velociraptor `shakebody`; 01_house_numbers.md).

## Species notes

- **Velociraptor:** the JP3 (Sorna) model has its own clip set of 21 clips with head shake ("Animations, sounds and visual effects per species"). Bones: neck1 to neck5, head, headA, head2, 13 jaw bones (01_house_numbers.md tree of the mod model; the JP3 file's bones match, 00_inventory.md). A light head: small, fast reversals (class table, 4 to 6 Hz).
- **Gallimimus:** neck1 to neck8, head, HeadLower, jaw bones (01_house_numbers.md). The neck stands in a tall S (`research_notes/Animation clip references/02_films.md`). Put the reversals in neck6 to neck8 and the head; keep neck1 to neck3 still (inference, as in speak.md). About 4 Hz (class table).

## Code layers

- D341: the clip may play over walking. Key only head, neck, jaw and tail bones.
- Turn head look down with the control bone while the head shakes (D348); the code turn would fight the yaw reversals (inference).
- Leave breathing, tail lag and footfall bounce to code.

## Faults to avoid

- Keys on the hips, chest, arms or legs: they fight the walk under the clip (D341), and bones outside the head, the neck and their direct parent must stay within 2° of the idle pose (rule 22).
- Equal reversals for the whole shake: let each be smaller than the last. Rule 15's two poses per second does not fit a shake: the class table sets the rate.
- Neck and head peak on the same key (rule 2). At 4 Hz a half-cycle is 0.125 s, so rule 2's 0.1 s step would put neck and head in opposite phase. Offset the peaks by 1 tick (0.05 s) here (inference).
- Yaw plus roll large enough to open a seam at the upper neck (rule 21).

## Gaps

- No dromaeosaur or ornithomimid head shake in clear view; the penguin and the panda are stand-ins.
- The decaying reversals and the 1-tick neck offset are inference.
