# F2.2 pictures, round 1: judge 2

Judged alone, from the 39 pictures, their notes files, the Task 30 table and the Javadoc of each scene. I read no other judge's report.

Result: 32 PASS, 7 FAIL. No picture is a "cannot be judged".

Pixel measures come from the pictures. The scale is about 60 px per block for the Brachiosaurus walk and about 120 px per block for the Gallimimus walk; both come from the positions in the notes. The camera stands still inside a start series and inside a stop series.
A FAIL of a series sits on the picture where the fault shows against the picture before it.

## TurnAndStart

| Picture | Verdict | What I see |
| --- | --- | --- |
| turn_brachiosaurus_0 | PASS | Stands side-on, four feet flat. The first picture of the series. |
| turn_brachiosaurus_1 | PASS | Body turned about 49 degrees; the legs are in a stride that differs from picture 0. |
| turn_brachiosaurus_2 | FAIL | Body turned a further 29 degrees, but the visible legs have the same pose as in picture 1 (right hind knee, straight right front leg), flat on the grass. The feet turned with the body. |
| turn_brachiosaurus_3 | FAIL | A further 30 degrees; the right hind foot is again at almost the same place relative to the body. It looks like a statue on a turntable. |
| turn_tyrannosaurus_rex_0 | PASS | Low stance, both feet flat, head already bent into the turn. |
| turn_tyrannosaurus_rex_1 | PASS | Right foot on its toes behind, left foot forward and flat: a clear step. |
| turn_tyrannosaurus_rex_2 | PASS | The left foot is now under the body, the right one is still on its toes. Neck and tail bend into the turn. |
| turn_tyrannosaurus_rex_3 | PASS | Both feet in new places; strong bend of neck, body and tail. |
| start_brachiosaurus_0 | PASS | Stands, feet in pairs. The first picture of the series. |
| start_brachiosaurus_1 | FAIL | The body went 0.1 block (6 px), but all four feet are elsewhere. The far front foot is on the grass about 40 px (0.7 block) further BACK, the far hind foot about 22 px further forward. The head jumps back about 80 px (1.3 blocks). The stand pose changes to the walk pose with the feet on the ground. |
| start_brachiosaurus_2 | PASS | Both far feet stay within 1 px; the near feet are in the air. |
| start_brachiosaurus_3 | PASS | The far feet stay in place; the near front foot comes down. |
| stop_brachiosaurus_0 | PASS | Mid-stride; three feet down, far hind foot behind. |
| stop_brachiosaurus_1 | PASS | The planted feet stay within 2 px; the far hind foot lifts. |
| stop_brachiosaurus_2 | PASS | The same: planted feet within 1 px. |
| stop_brachiosaurus_3 | FAIL | It stands, but the near front foot, planted in 0 to 2, is 40 px (0.7 block) further forward while the body went 0.27 block. The clip moved on only about 0.07 cycle, too little for a step. |
| start_gallimimus_0 | PASS | Stands, both feet side by side. The first picture of the series. |
| start_gallimimus_1 | FAIL | The near foot is flat in both pictures, but 100 px (0.8 block) further forward; the body went 0.45 block. No picture shows that foot lifted, and the clip moved on only about 0.15 cycle. |
| start_gallimimus_2 | PASS | The near foot stays (5 px, 0.04 block); the far leg swings through. |
| start_gallimimus_3 | PASS | The far foot is down in front, the near one is lifted behind. |
| stop_gallimimus_0 | PASS | Far foot planted, near foot swings. |
| stop_gallimimus_1 | PASS | The far foot slips about 10 px (0.08 block), hardly visible; the near foot swings forward. |
| stop_gallimimus_2 | PASS | The far foot stays (1 px); the near foot lands. |
| stop_gallimimus_3 | FAIL | It stands, but the body went only 0.02 block while the far foot moved about 29 px (0.24 block) forward and the near foot about 21 px (0.18 block) back. Both feet slide together into the stand pose. |

Turn of the Brachiosaurus, measured: I projected the feet onto the ground with the camera of the scene. The camera distance is an estimate (about 28 blocks). The right hind foot sits at -1.4, -1.6 and -1.8 blocks along the body in pictures 1, 2 and 3, and sweeps about 0.9 block over the grass between two pictures. The notes agree: 173 degrees in 30 ticks with 0.39 walk cycle.

Start and stop: the slide is in the change between the stand pose and the walk pose, not in the walk. The code check cannot see it: it compares the way of the body with the phase of the walk clip, and that ratio stays right while the poses blend.
To settle the three fast cases (start_gallimimus_1, stop_gallimimus_3, stop_brachiosaurus_3) beyond doubt, take one picture per tick over the pose change. By the written rule (a foot on the ground in two pictures stands at the same place) they fail as they are.

## Leaves

| Picture | Verdict | What I see |
| --- | --- | --- |
| leaves_wall | PASS | Front half out on the left, hip and tail in the leaves, near foot flat on the grass. |
| leaves_floor | PASS | The legs go down into the one-block leaves; it does not stand on top. The feet themselves are hidden by the leaves. |
| wood_run | PASS | A lane about 3 blocks wide behind the animal, leaf chips over the ground of the lane. |
| wood_lane | PASS | A clean straight lane, both sides whole. |
| wood_drop | PASS | A sapling over the grass of the lane, with its shadow. |
| wood_whole | PASS | No leaf is missing. |

## HerdCorridor

| Picture | Verdict | What I see |
| --- | --- | --- |
| corridor_before | PASS | Leader with crown in front, then 2, then rows of 3. |
| corridor_inside | PASS | One file between the walls, no body in the stone. |
| corridor_after | PASS | A clean wedge again, at most 3 abreast. |
| corridor_end | PASS | The same closed wedge behind the leader; the bodies are clear of each other. |

## HerdBands

| Picture | Verdict | What I see |
| --- | --- | --- |
| bands_open | FAIL | Only the first two bands are wedges. The third is a loose heap of 11 animals that face in many directions, some up and some down the picture, with its first animal alone about 10 blocks ahead. That is not part B of the approved picture. Cure: take the picture later, when the third band walks in its wedge. If it never forms one in the open, it is a fault of the game. |
| bands_gap | PASS | One animal in the gap, others close before and behind it, no large hole in the file. |
| bands_after | PASS | Three clean wedges, each with one animal in front, clear grass between them. This matches part B. |

## BodyBox

| Picture | Verdict | What I see |
| --- | --- | --- |
| box_gap | PASS | Neck and head rise above the beam (the neck is already in front of the wall); the white box ends just below the beam. |
| box_shadow | PASS | A round shadow under the hips, partly behind the feet. The head is cut off, which does not matter here. |

## Other things that look wrong

1. Brachiosaurus start: neck and head snap back about 1.3 blocks between the first two pictures.
2. bands_open, first band: one animal of the second row walks diagonally out of its slot, and its tail lies across the head of the animal behind it.
3. bands_open, third band: in the heap, the tail of one animal starts in the hip of its neighbour, seen from above. The camera angle can cause this; a side picture would tell.
4. corridor_inside: one animal at the entrance stands across the way, its head over the tail of the next one. In the file, snouts lie over the tail of the animal in front in most herd pictures. From above I cannot tell if they touch.
5. corridor_inside: the tail tip of the animal that leaves the corridor touches the corner of the stone.
6. wood_run: the head and neck of the Tyrannosaurus are inside leaves that are not broken yet; only the body breaks them.
7. Brachiosaurus walk: the segments of the back tilt against each other, so a dark slab stands up on the back (start 1 to 3, stop 0 to 2), and thin light lines show at the ankles. In turn picture 0 of the Tyrannosaurus a small pale triangle pokes through the thigh. These look like faults of the model, not of this package.
8. No shadow shows under the Brachiosaurus or the Tyrannosaurus in the turn, start, stop and gap pictures, nor under the herds from above. The game fades shadows with distance, so the far camera is the likely cause, but no picture proves the shadow of a large animal. The notes give 1.4 for the Brachiosaurus.
9. Camera: in the Brachiosaurus stop pictures the near front foot touches the lower edge. Move the camera down or back a little.

I saw no leg through the ground and no floating crown.
