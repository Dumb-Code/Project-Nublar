# The doors of the Jeeps

The artist's three Jeep models have their doors as cubes of the bone `body`. In the game a door
swings, and for that it needs a bone of its own. `split_doors.py` makes the two bones `door_left`
and `door_right`: it moves the cubes of each door there and cuts the sill, the one cube that a door
shares with the body, on a line between two texels. It moves no texel and changes no texture.

The mirrors stay in `body`: a Jeep with its doors off keeps them, and they do not swing with a door.

| What | Where |
| --- | --- |
| The artist's exports, which the script reads | `common/src/test/resources/vehicle-doors/<jeep>.before.geo.json` |
| The models of the game, which the script writes | `common/src/main/resources/assets/projectnublar/geckolib/models/entity/vehicle/<jeep>.geo.json` |
| The proof that no face changed | `VehicleModelFilesTest` |

The names are `jeep_open`, `jeep_roll_bar` and `jeep_soft_top`. Never edit the models of the game
by hand: the next run of the script writes over them.

## After the artist updates a Jeep

1. Put the new export over its `.before.geo.json` file.
2. Run `python -B tools/vehicle-doors/split_doors.py`. With `--check` it writes nothing and fails
   when a model of the game is not the one that it would write.
3. When it stops with "0 cubes for the ...", the artist has moved or resized that cube. Put its new
   origin and size into the table at the top of the script. When the door itself is at another
   place, change its hinge too.
4. When the texture is new, put its checksum into `VehicleModelFilesTest.noTextureFileChanged`.
5. Run `python -B tools/vehicle-masks/cut_masks.py`, which cuts the dye masks anew, and then
   `VehicleModelFilesTest`, `VehicleMasksTest`, `DyeTargetTest` and `RiderFitTest`.
