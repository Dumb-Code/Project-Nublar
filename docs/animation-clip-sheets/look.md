# look: look left, look right, look around

**Open rows:** Velociraptor: Needs export, JP3 file `lookleft`, `lookright`, `lookaround` (bones match). Triceratops: To check in game, mod `lookleft` and `lookright` (2 bones each) (`research_notes/Animation clip references/00_inventory.md`). Nothing stands in; the sheet is the check for the export and the in-game test.
**Plays when:** idle and detection ("Animations, sounds and visual effects per species" "Why each clip is needed"). Look left and right are in every idle list; the Velociraptor also has look around ("Dinosaur behaviour"). Look clips move only the head, neck, jaw or tail, so they play over walking and keep the head's normal tilt (D341). The turn toward a real target is the code head look (D333), not this clip.
**Length and loop:** one-shot or hold on the last frame. Mod look clips: Velociraptor `lookleft` 0.54 s and `lookright` 4.33 s (hold last frame, 6 bones), `lookaround` 4.33 s (18 bones); Triceratops `lookleft` and `lookright` 3.2 s (loop, 2 bones); Tyrannosaurus 2.5 s; Gallimimus 2.375 s; Dilophosaurus 0.46 s; Brachiosaurus 9.6 s (`research_notes/Animation clip references/01_house_numbers.md`). Small biped: 2 to 3 s per side, 5 to 6 s for look around (`films-jp1-raptor-look-01`: about 5.5 s from the first sideways turn at t=2.85 to facing front at t=8.35). Heavy quadruped: 3 to 5 s per side (class table: hold 2 s or more). Video times are timing checked unless marked first-pass.

## Beats

Small biped (Velociraptor). Upright body. No foot moves; the legs belong to the idle or walk under the clip (D341). A raptor can look while it walks: the JP3 raptor turns its muzzle forward and then a little to the side as it advances (`films-jp3-raptor-sentry-01` t=1.6 to 2.5).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.4 | head | Head snaps toward the side in 0.3 to 0.4 s (`documentaries-pp-mononykus-curious-01` t=0.85 to 1.25 and 2.6 to 2.9). | Neck peaks 2 ticks (0.1 s) after the head (rule 2). |
| 0.4 to 1.3 | none | Hold (mononykus: 0.35 to 1.35 s). A head roll of about 15°, held 0.25 s, fits here (`films-jp1-raptor-curious-01` t=6.65 to 7.0). | Body still: yaw under 5° (`research_notes/Animation clip references/08_craft.md` rule 15). |
| 1.3 to 1.7 | head | Second, smaller step further to the same side: the turn comes in steps 0.8 to 0.95 s apart (`films-jp1-raptor-look-01` t=2.85, 3.65, 4.6). | Neck peaks 2 ticks after the head (rule 2). |
| 1.7 to 2.5 | none | Hold: the near raptor keeps the profile for about 0.8 s (jp1-look t=4.6). Look right: start with a different first beat, for example the roll before the snap (rule 25). | Hold the last frame, as the mod clips do (01_house_numbers.md). |

Look around: three or four steps to new directions with holds, ending at the front (`films-jp1-raptor-look-01`: sideways at t=2.85, across at t=3.65, profile held at t=4.6, sweep back at t=5.4, front at t=8.35). Two animals look in different directions (same, take).

Heavy quadruped (Triceratops). The body stays planted. The head and neck turn in steps (class table).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.8 | head | Head and neck turn 10 to 15° to one side (`craft-tippett-centrosaurus-look-01` t=6.0, first-pass). A calf turns its head out to the front in about 1 s (`films-cc-babytrike-idle-01` t=0 to 0.95). Slow start, fast middle, overshoot and settle (`films-sws-rex-rehearsal-01`: real mass). | neck1 and neck2 peak 2 ticks apart, after the head (rule 2). |
| 0.8 to 1.8 | none | Hold 0.5 to 1 s (tippett; the calf pauses 0.25 s at t=0.95). | none |
| 1.8 to 2.6 | head | Second step of 10 to 15° further (tippett). | neck1 and neck2 peak after the head (rule 2). |
| 2.6 to 4.6 | none | Hold 2 s or more (class table), drifting 1 to 3° (rule 9). | Return to the carry pose, or hold the last frame. |

Both timing-checked ceratopsian head moves return faster than they go out: the calf turns out in 0.95 s and back in 0.45 s (`films-cc-babytrike-idle-01` t=1.2 to 1.65); the Pachyrhinosaurus tips its nose up over 1.4 s and down in 0.45 s (`films-ct-pachy-startled-01` t=2.1 to 2.55). Rule 10 sets no ratio for a head-only glance: use these times.

The look clip is a head-only overlay (D341): it keys head, neck, jaw and tail only. The class table lets the shoulders follow only in a whole-body clip, so the 45° shoulder turn of `actiongames-pot-eotri-look-01` does not belong in this clip. The two neck bones carry the turn, inside the joint fix.

## Open first

Small biped (Velociraptor): 1. `films-jp1-raptor-look-01` (A, frames, timing checked): upright raptors in a doorway; the turns in steps, the 0.8 s profile hold, two animals looking different ways. Low camera. 2. `documentaries-pp-mononykus-curious-01` (A, frames, timing checked): small theropod; the 0.3 to 0.4 s snaps and the 0.35 to 1.35 s holds. Only the head and neck are in frame. Then `films-jp1-raptor-curious-01` (A, frames, timing checked) for the 15° roll held 0.25 s (t=6.65), and `films-jp3-raptor-sentry-01` (B, frames, timing checked), the JP3 design, for a look over a walk.
Heavy quadruped (Triceratops): 3. `films-cc-babytrike-idle-01` (A, frames, timing checked): calf Triceratops; head out, short pause, return on planted feet. Calf speed: slow it. 4. `films-ct-pachy-startled-01` (A, frames, timing checked): Pachyrhinosaurus; the head swings clear, tips up 30° over 1.4 s, holds 0.5 s and comes down in 0.45 s. A startle, so slow the turn for a look. Then `craft-tippett-centrosaurus-look-01` (B, frames): small 10 to 15° steps with holds on a planted body; first-pass times.
Blocky: `minecraft-up-psilopterus-lookout1-01` (A, file, re-measured): head yaw 30° at 2.08 s, with a separate jaw accent of 19.4° at 0.10 s.

## Numbers from blocky rigs

- Lengths 2 s (`minecraft-up-talpanas-lookout-blend-01`, `minecraft-up-telecrex-lookout-blend2-01`), 3 s (`minecraft-up-psilopterus-lookout1-01`, `minecraft-up-velociraptor-lookout-blend1-01`); all but talpanas re-measured.
- Bones keyed: 1 (talpanas) to 7 (velociraptor).
- Head yaw 20° held from 0.04 to 0.98 s, then −20° at 1.02 s (talpanas); 30° at 2.08 s (psilopterus); −47.7° at 0.76 s (telecrex). Neck1 yaw ±23.85° near 1.11 s and head pitch −35° at 2.08 s (velociraptor).
- Body pitch −23.2° (velociraptor), −12.5° (psilopterus), −11.25° (telecrex).
- Weak: the velociraptor and telecrex files key the body, arms or tail pitch, so they cannot play over walking (D341). Talpanas changes side in 0.04 s, too fast to read.

## Species notes

- **Velociraptor:** the JP3 (Sorna) model carries its own clip set ("Animations, sounds and visual effects per species"). Bones in the mod tree: neck1 to neck5, head, headA, head2 (01_house_numbers.md). About 15 to 20 kg: snaps of 0.3 to 0.4 s and holds of 0.35 to 1.35 s (mononykus), a 0.8 s profile hold (jp1-look).
- **Triceratops:** neck1, neck2, head (01_house_numbers.md); the mod look clips key 2 bones with a neck peak of 22°. 6 to 12 t: turns in steps and holds of 2 s or more (class table).

## Code layers

- Turn the code head look down with the control bone while the clip plays (D348); both drive the head yaw (inference).
- D341: key only head, neck, jaw and tail. No hips, shoulders, arms or legs.
- Leave breathing, tail lag and footfall bounce to code.

## Faults to avoid

- A smooth, even pan from side to side (rule 8).
- Head and neck arrive on the same key (rule 2); the head must move first (rule 1).
- Keys on the body, shoulders or legs: they fight the walk under the clip (D341; rule 22).
- Holds of one frozen key (rule 9).
- Look left and look right as exact mirrors that share their first 0.5 s of motion (rule 25).

## Gaps

- No adult Triceratops look in clear view; the heavy-quadruped beats rest on a CG calf, a CG Pachyrhinosaurus and a go-motion puppet.
- How far two neck bones can turn before a seam opens is for the joint fix check.
