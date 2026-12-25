# F2.2 pictures, round 1: judge 1

39 pictures looked at: 32 PASS, 7 FAIL. Feet were compared on enlarged crops with a pixel grid. Block distances use the camera of the scene (field of view 30 degrees; about 53 pixels per block for the Brachiosaurus walk, 123 for the Gallimimus walk; the turns projected onto the ground plane). They are readings from pixels, good to about 0.1 block in the walks and 0.3 block in the turns.

## TurnAndStart (24)

| Picture | Verdict | What it shows |
| --- | --- | --- |
| turn_brachiosaurus_0 | PASS | Side view, four feet flat on the grass, the turn has just begun. |
| turn_brachiosaurus_1 | PASS | Turned well round; the right front leg is in a new pose, so the legs do move. All visible feet are flat. |
| turn_brachiosaurus_2 | FAIL | The body turned about 30 degrees more, but both right legs hold the same pose under the body as in picture 1 (difference about 0.1 block). The right hind foot is flat in both and is about 0.8 block further on the grass: it is carried round with the body. |
| turn_brachiosaurus_3 | PASS | The left hind leg has moved forward under the body, so there is a step. The left legs are now the near ones; the right front leg is hidden, so the right side cannot be followed. |
| turn_tyrannosaurus_rex_0 | PASS | Both feet flat, head and neck already bend. |
| turn_tyrannosaurus_rex_1 | PASS | Right heel up, left foot forward: a real step. |
| turn_tyrannosaurus_rex_2 | FAIL | Neck, body and tail bend well, but the legs hold nearly the pose of picture 1 (right heel up, toes down, left foot flat in front). The right toes are about 0.8 block and the left heel about 0.4 block further on the grass. |
| turn_tyrannosaurus_rex_3 | PASS | Both feet flat in a new pose, clear bend of neck, body and tail. The tail hides part of the right foot. |
| start_brachiosaurus_0 | PASS | Stands, four feet flat, legs side by side. |
| start_brachiosaurus_1 | FAIL | The body went 0.1 block forward. The near hind foot, toes at ground height in both pictures, is about 1 block further BACK. The far front foot, flat in both, is about 0.85 block further back; the far hind foot, flat in both, about 0.4 block forward. The feet slide from the standing pose into the walk pose. |
| start_brachiosaurus_2 | PASS | The two far feet stay on their place, the near front foot comes down, the near hind foot lifts. |
| start_brachiosaurus_3 | PASS | The same: far feet still, near feet in the air or landing. |
| stop_brachiosaurus_0 | PASS | Mid step; near feet flat. |
| stop_brachiosaurus_1 | PASS | Near feet within 2 pixels of picture 0. |
| stop_brachiosaurus_2 | PASS | Near feet still, far front foot lands, far hind foot in the air. |
| stop_brachiosaurus_3 | FAIL | It stands, but the near front foot, flat in picture 2, is about 0.75 block further forward and flat again; the body went 0.27 block. The walk clip moved on by only about 0.07 of a cycle, too little for a step of a foot that has just been put down. It slides in the blend to the idle clip. |
| start_gallimimus_0 | PASS | Stands, feet side by side, shadow there. |
| start_gallimimus_1 | FAIL | The body went 0.45 block forward, but the far foot is about 0.4 block further BACK and only just off the grass; the near foot is 0.8 block forward and flat. The same change of pose as with the Brachiosaurus. Less certain: a quick step of the near foot between the two pictures cannot be ruled out. |
| start_gallimimus_2 | PASS | Near foot on its place (5 pixels), the body passes over it by 0.8 block. |
| start_gallimimus_3 | PASS | Far foot landed in front, near foot in the air. |
| stop_gallimimus_0 | PASS | Far foot flat, near foot swings through. |
| stop_gallimimus_1 | PASS | Far foot nearly still (about 0.09 block forward), near foot swings forward. |
| stop_gallimimus_2 | PASS | Far foot still, near foot lands heel last. |
| stop_gallimimus_3 | FAIL | The body went 0.02 block, but the far foot slid about 0.25 block forward and the near foot about 0.16 block back, both at ground height. The legs are still in a stride and not side by side as in start_0, so the slide is not over yet. |

The common fault of the starts and stops: the slide is in the blend between the idle clip and the walk clip, not in the walk. The cause is inferred from the pictures and notes, not from the code. The code check of place per leg phase cannot see it, because the phase of the walk clip says nothing about where a blended foot is.

The turns: the notes give 173 degrees in 0.39 cycle and 178 degrees in 0.53 cycle, all in 30 ticks. The feet stand about 1.8 blocks (Brachiosaurus) from the middle; half a circle is more than 5 blocks of way, 0.39 cycle carries about 1.4 blocks. So the legs move, but they cannot keep up with the body.

## Leaves (6)

| Picture | Verdict | What it shows |
| --- | --- | --- |
| leaves_wall | PASS | Head, neck, chest and near leg out on the left; hip, tail and far leg in the leaves; near foot on the grass. |
| leaves_floor | PASS | The legs go down into the leaves, the body is not lifted onto them. The feet themselves are mostly hidden by the leaves. |
| wood_run | PASS | From behind and above: clean lane behind the Tyrannosaurus, a little wider than its body, chips of leaves in the lane. |
| wood_lane | PASS | Straight lane right through, both sides whole. |
| wood_drop | PASS | A sapling item in the lane, with its shadow. |
| wood_whole | PASS | No hole in the top or in the near side. The inside cannot be seen from here. |

## HerdCorridor (4)

| Picture | Verdict | What it shows |
| --- | --- | --- |
| corridor_before | PASS | 12 animals: leader, 2, then rows of 3. The left column is a little uneven. No wall in view, as allowed. |
| corridor_inside | PASS | Four animals in the corridor one behind the other, no body in the stone; the others leave it or wait their turn. |
| corridor_after | PASS | Clean wedge 1-2-3-3-3. |
| corridor_end | PASS | 12 animals in the wedge behind the leader, no two bodies in each other. The rows are no closer than in corridor_after, and several animals have a leg stretched back, so "closed up" and "stands" are weak in this picture. |

## HerdBands (3), beside part B of the approved picture

| Picture | Verdict | What it shows |
| --- | --- | --- |
| bands_open | FAIL | Two good wedges with clear grass, but the third band is no wedge: its first animal walks alone about 10 blocks ahead, and the other 11 are a loose heap at the left edge that faces in all directions. Cure: take the picture later, when the last band has its shape too (test the slots of the third band, not only the way of the last animal), and move the camera with it. |
| bands_gap | PASS | One animal in the gap, one behind the other before and after it, no large hole; the first band has its shape again. |
| bands_after | PASS | Three wedges 1-2-3-3-3 with clear grass between them, as in part B. |

## BodyBox (2)

| Picture | Verdict | What it shows |
| --- | --- | --- |
| box_gap | PASS | Head and upper neck are above the stone beam; the white box round trunk and legs ends just under it. The near pillar hides the back half of the box. |
| box_shadow | PASS | Round shadow under the hip; the feet cover its left half and the head is cut off at the top. A camera a little further back would show both. "As wide as before" cannot be seen in one picture. |

## Other things that look wrong

1. Brachiosaurus, start_0 to start_1: the head jumps about 1.5 blocks back and 0.9 up in about 5 ticks, against the direction of the walk. The same blend as the sliding feet.
2. box_gap: the neck stands upright from the chest, which is lower than the beam. So the neck must have gone through the stone on the way. No picture shows that moment; this follows from the pose.
3. wood_run: the head and neck of the Tyrannosaurus are inside leaves that still stand; brown pixels of it show through them. Only the box breaks leaves, not the head in front of it.
4. Herd rows (corridor_inside, corridor_after, corridor_end, all band pictures): the tail tip of an animal reaches over or into the head and neck of the one behind it. The approved picture has a little of this too.
5. bands_open, third band: a tail lies across the hip of a neighbour (about x 110, y 403).
6. corridor_inside: the last animal stands across the way, its neck over the tail of its neighbour; the tail tip of the animal that leaves the corridor touches the wall (about x 705, y 370).
7. Gallimimus walk: the toes of the swinging foot stay at ground height (stop_0, stop_1), so the foot scrapes the grass.
8. Brachiosaurus model in motion: open dark slits at the front knee (turn_1, turn_2), and the thigh plate stands off the hip (turn_2, turn_3). These are only the places that caught the eye, not a full check of the joints.

No leg through the ground and no floating crown seen. The Brachiosaurus and Tyrannosaurus pictures and the views from above have no shadows; those cameras are more than 16 blocks away, where the game draws none, so this is no fault.
