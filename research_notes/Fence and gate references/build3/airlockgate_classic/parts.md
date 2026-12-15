# airlockgate_classic: parts list

> **Current model: `airlockgate_classic_v7.bbmodel` (123 cubes), built by `make_airlock_v7.py` from `airlockgate_classic.bbmodel`.**
> v4 adds the mesh parts the cage model missed (8 roof bars, 4 infill bars in each door leaf, the two lights on the left
> bolt housing), runs the four jamb posts down to the ground, closes the hinge and sign-plate gaps, and paints the
> texture at 1 px per unit. The large sign is the warning sign from the mod's Advanced Power Generator sheet (plate resized to 16 x 8); the small plate is a red-framed white sign in that sign's colours. The tables
> below describe the 99-cube cage that v4 starts from.


`airlockgate_classic.bbmodel` is the steel airlock cage and its two door sets only. The lead removed the
concrete supports and the fence (2026-12-14): the player places the advanced security fence. The earlier model
with the concrete and the fence is kept as `airlockgate_classic_full.bbmodel`.

Both models are built by `make_airlockgate_classic.py` from the JWE3 LOD0 meshes `gat_airlockgate_classic_frame`
and `gat_airlockgate_classic_doors`. Scale is 11.43 units per metre. Sizes and positions are rounded to 0.25
units. The script builds the full model, then removes the cubes listed below (their names are also in
`removed_cubes.txt`).

Pictures:
- Real-mesh views (full gate, doors placed as below): `real_az0.png` (back), `real_az180.png` (front),
  `real_az90.png` (end), `real_az35.png`, `real_az-35.png`, `real_top.png`. They are made by `real_views.py`.
- Cage model: `model2_front.png`, `model2_back.png`, `model2_left.png`, `model2_34.png`, `model2_top.png`.
- Full model: `model_front.png`, `model_back.png`, `model_left.png`, `model_right.png`, `model_34.png`,
  `model_top.png`.

## Overall (cage model)

| | units | blocks | metres |
|---|---|---|---|
| Along the gate (X) | 51.25 | 3.2 | 4.48 |
| Height (Y) | 50.75 | 3.2 | 4.43 |
| Depth (Z) | 64.0 | 4.0 | 5.60 |

- Cube count: 99 (cage 39, each door set 30).
- Position: nothing was moved after the removal. The cage spans X 66.75..118, Y 0..50.75, Z -32.5..31.5, the same
  as in the full model. X no longer starts at 0, and Z is centred on the full gate, not on the cage. Re-centring
  is a pure shift of all groups and was not done.
- Ground: the lowest kept parts are at Y 0: the four hinge plates and the two side-wall centre posts. They reach
  the ground line of the real mesh, so the cage did not stand on the removed concrete and the ground is unchanged.
- Swatches (one per game material): Walls_Extrusions02 is concrete grey (now only on the jamb posts), Girders_Steel
  is steel grey, Cladding_Painted_Grey is dark blue-grey, Steel_Generic_Grey001 is bright steel, and
  Powdercoat_Generic_Grey001 is grey.

## Cage (group `frame`, 39 cubes)

| Cubes | Copies (real piece, material) | Size in units (L x H x D) |
|---|---|---|
| jamb_post_a/b_front/back | jamb posts at the 4 airlock corners, Extrusions02 | 1.5 x 41.5..42.25 x 1.5..1.75 |
| jamb_plate_a/b_front/back | plates on the inner face of the jamb posts, Cladding | 1.25 x 40.75..41.75 x 0.25 |
| hinge_plate_a/b_front/back | hinge plates on the inner wall face where the doors hang, Cladding | 0.25 x 47.5 x 1.25 |
| side_bar_a/b_1..6 | side wall bars, Girders_Steel | 0.5 x 0.5..0.75 x 60.5 |
| side_mid_post_a/b | side wall centre post, Cladding | 0.75 x 48.25 x 0.75 |
| roof_beam_front/back/side_a/side_b: flange_top, flange_bottom, web | roof ring, I-section (312 tris), Cladding | flanges 2 wide x 0.25; web 2 high x 0.5 |
| roof_centre_beam | roof centre beam along the gate, Cladding | 47.5 x 0.75 x 0.75 |

## Door sets (front: `door_left`, `door_right`, `bar`; back: `door_back_left`, `door_back_right`, `bar_back`)

Each set has the same 30 cubes, copied from `gat_airlockgate_classic_doors`:

| Cubes (per leaf unless noted) | Copies | Size in units |
|---|---|---|
| stile_hinge, stile_meeting | leaf frame stiles (0.107 m), Cladding | 1.25 x 41 x 0.75 |
| rail_top, rail_bottom | leaf frame rails, Cladding | 19.75..20 x 1.25 x 0.75 |
| rail_mid | mid rail (z 1.485..1.693 m), Cladding | 19.75..20 x 2.25 x 0.75 |
| brace_upper, brace_lower | diagonal braces, read from the edge lines of the leaf mesh: the upper brace runs from the hinge-side top corner to the meeting stile at the mid rail (45.9 deg); the lower brace runs from the hinge-side bottom corner to the same point (38.5 deg); width 0.216 m | 27.3 and 22.8 x 2.5 x 0.75 |
| hinge_1..4 | hinge knuckles on the hinge stile, Cladding | 0.75 x 2.75..3 x 0.5 |
| left leaf: bar_housing; right leaf: bar_housing | bolt housings on the front face, Powdercoat | 7 x 2.75 x 1.75; 9.75 x 2.75 x 1.5 |
| right leaf: loop_side_a/b, loop_bottom | hanging loop under the right housing (672-tri chain loop), Powdercoat, as a U of 3 cubes | 0.5 x 2.5 x 0.5; 2.5 x 0.5 x 0.5 |
| left leaf: sign_plate; right leaf: sign_plate | sign plates, Steel (0.011 m thick, shown 0.25 thick) | 11.5 x 5.25 x 0.25; 5.25 x 3.5 x 0.25 |
| bar group: rods (one per set) | the two stacked bolt rods across the leaf joint, Steel, one cube | 9.75 x 2.25 x 0.75 |

## Removed for the cage model (128 cubes)

| Removed cubes | What they are | Cubes |
|---|---|---|
| end_block_low/high_body, _top, _chamfer_front/back/end_a/end_b | concrete end blocks under the end posts | 12 |
| footing_low, footing_high | concrete fence footings | 2 |
| buttress_a/b_core, _top, _end_front, _end_back, _base_plate | concrete buttress blocks and their base plates | 10 |
| curb_a/b_core, _top, _slope_front, _slope_back | concrete curbs under the two airlock side walls | 8 |
| rail_low_1..6, rail_high_1..6, rail_long_1..6 | fence rails (the long rails also ran over the cage roof) | 18 |
| post_1..4: collar, web, flange_a/b, cap, spike, tbar_hub, tbar_hub_45, tbar_rod, tbar_thin, tbar_knob_front/back, wire_front/back | the 4 fence posts with their caps, tensioner bars and side wires | 56 |
| clamp_low/high_1..2: arm_a, arm_b, plate, collar | rail clamps on the end posts | 16 |
| side_bracket_a/b_1..3 | brackets from the side-wall centre post out to the fence post (Cladding). Their only job is to tie the cage to the fence post, so they went with the fence | 6 |

The post insulators and the wire top caps were never in the model (dropped for size, see below).

## Kept parts that lost their support

- The four jamb posts (`jamb_post_*`) and their plates (`jamb_plate_*`) stood on the removed curbs. Their bottoms
  now end in the air: front posts and plates at Y 6.75, back posts at Y 6.0, back plates at Y 7.75. They still
  join the roof ring at the top and sit beside the hinge plates, which reach the ground. Nothing was added under
  them.
- With the curbs gone, the side walls are open from the ground up to the lowest side bar (Y 8).
- No cage cube is detached: the validator's floating check lists only the door sets, as in the full model (the
  real 0.25-unit gap between the hinge knuckles and the hinge plates).

## How the doors were placed

- The door file puts the leaf plane at local x 0.002..0.066 m and the hinge joints `def_l_gateDoor_joint` /
  `def_r_gateDoor_joint` at x -0.018, y -2.007 / +2.007. These are the outer edges of the two leaves, where the
  hinge knuckles are. The bone order in the extracted data is (x, up, along).
- The frame joints give `def_l/r_gate_joint` at x -2.3133 and `def_bl/br_gate_joint` at x 3.4066, height 0.229,
  along 0. Those x values do NOT fit the frame mesh:
  - -2.313 is 0.58 m inside the front hinge line, with nothing to hang the doors on.
  - 3.407 is 0.58 m behind the back end of the whole frame (the curbs ended at x 2.826).
- So the x of each line is taken from the opening. The side walls carry hinge plates (Cladding, 0.106 m wide)
  at x -2.948..-2.842 (front) and 2.437..2.543 (back), at exactly the y of the hinge knuckles. The hinge axis is
  put on the plate centres: front x -2.895, back x 2.490. In the closed pose the front leaves lie under the inner
  edge of the front roof beam, and the back leaves lie under the back roof beam (see `real_top.png`).
- Height: the frame joints' height of 0.229 m is used. The leaf bottom is 0.30 m above the ground line and the top
  is 3.89 m, under the roof ring at 4.13 m.
- Both lines use the same orientation (a pure translation), because the joints carry positions only. The bar
  housings face the front (-Z) at both lines, so at the back line they face into the airlock. If the game turns
  the back set 180 degrees, the back set must be rotated about its centre.
- Group origins:
  - Each door group is on its hinge axis: X 69.25 or 115.25; Z -31.25 at the front line and 30.25 at the back;
    Y 26.5 (the joint height).
  - `bar` and `bar_back` have their origin at the bolt centre (X 91.75, Y 21.75). This is taken from
    `def_c_bar_joint`. Its raw value (-1.97, -0.41, 0.09) does not read as a door-space position. Added to the
    left door joint, with the first axis along the gate, it gives along -0.04 m and up 1.60 m, which is the bolt
    centre.

## How the doors move

- Leaves: they swing about a vertical axis through the hinge joints. The joints sit on the outer leaf edges, on
  the hinge knuckles and the wall hinge plates.
  - The swing direction and angle are not in the mesh data. The game animation (`animations.manis...`) was not
    read.
  - The motion-graph sound names say "Door_L/R_Opening_Slide" (shared truck-tour gate sounds). That does not
    match a hinge. Not resolved.
- Bar: its motion is not in the mesh data. The motion graph plays "Opening_Unlock" sounds before the door motion,
  so the bar is probably the bolt that unlocks first. Its axis and distance are not known.

## Mesh pieces dropped (never modelled)

| Piece | Why |
|---|---|
| Roof rods (Girders, 8 rods 0.037 m square, 4.17 m long) and their 18 bolt plates | Under 0.5 units in two dimensions (0.4 x 0.4). The rule-4 alternative (one cube for the group) would make a solid roof, so it was not used. The roof is an open ring with a centre beam |
| Door rods (Girders, 4 per leaf, 0.025 m square) | Under 0.5 units in two dimensions (0.3 x 0.3) |
| Side-wall bolt plates (Girders, 22 pieces 0.009 m thick) | Flat plates 0.1 units thick (they round to 0) |
| Post insulators (fence, 16 pieces) and wire top caps (fence, 8 pieces) | Hidden in the concrete or under 0.5 units; they are fence parts, now out of scope anyway |
| Warning decals (Signs_Warning_Decal001, 2 per door set) | Flat decal planes; the steel plates under them are kept |
| Lights (PROP_Lights_Generic, 2 per door set, 0.4 units) and their 2 steel mounts (0.5 x 0.5 x 0.1) | Under 0.5 units in two dimensions |
| Bevels under about 0.6 units (leaf frame edges and others) | Smaller than the 0.25-unit grid can show well; the outlines are kept |

## Where the model still differs from the real mesh

- The roof is open, because the rods are dropped.
- The chain loop is a U of 3 cubes.
- The right leaf is a mirror of the left (the real one is offset by 0.006 m).
- The bolt rods are one cube.
