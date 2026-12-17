# Concept renders

Run these commands from the repository root. The tools read the mod's GeckoLib geometry and original PNG textures.

## Draft animation clips

Use Python 3.12, NumPy, Pillow and an ffmpeg build with libx264 and libwebp_anim. The animation file may be anywhere. The output directory is created as needed.

```text
python tools/concept-render/clip_draft.py <species> <animation.json> <clip_name> --out <path prefix> [--from-clip <mod clip name>[@<seconds>]] [--no-inherit] [--ground sand|dirt|grass] [--dust <events.json>] [--views side,front34,top] [--fps 20] [--sheet-fps 6] [--hold 1.0]
```

Species names are `tyrannosaurus_rex`, `velociraptor`, `dilophosaurus`, `triceratops`, `brachiosaurus` and `gallimimus`. For example, to replay the neck fixture from its lying pose in PowerShell:

```powershell
$out = 'build/anim-drafts/_tooltest'
python tools/concept-render/clip_draft.py triceratops "$out/neck.json" neck_test --from-clip rest --ground dirt --dust "$out/dust.json" --out "$out/neck"
```

**Starting pose.** `--from-clip rest@3.46` samples the species' mod clip at 3.46 seconds. Omit the time to use its last key, including the outgoing value. The opening hold shows this pose. During the draft, each unkeyed rotation, position or scale channel keeps its local from-clip value. Each keyed channel supplies its whole value from the first sample. With `--no-inherit`, missing channels use the model's bind pose after the opening hold. Without a from-clip, playback starts at draft time zero. The model uses the adult scale and the baked male texture. Runtime IK, breathing, head look and other game layers are outside this preview.

**Outputs.** MP4 and looping animated WebP show the selected views in argument order, at 720 × 480 per view. The camera scale is fixed across views and times. Both six-column sheets always include the exact final pose. The videos freeze the complete last frame for the closing hold. Timing is rounded up to whole video frames. A zero closing hold still shows the endpoint once.

**Measurements.** `_checks.txt` uses model pixels, independent of the image resolution. Zero height is the lowest bind-pose foot. A negative height gives the penetration of the named bone's lowest cube corner. Foot columns track horizontal displacement between consecutive samples whose soles are within 0.5 model px of that plane. Rotation changes use the largest absolute local Euler component per bone. The loop comparison includes scale and checks the authored endpoint. The cube-pair table compares separating-axis clearance with the bind pose for direct parent and child bones. It estimates separation of the geometry, including transparent portions of cubes.

**Dust.** Give either a bone name (its pivot is projected to the ground at event time) or `"at": [x, y, z]` in blocks relative to the ground origin. Coordinates use the renderer's mirrored Bedrock X, Y up and forward toward negative Z. Size is sprite width, spread is the maximum random offset on each horizontal axis, rise is vertical travel, and optional throw is total horizontal travel in X and Z. Times are draft seconds. The random seed is fixed. Each event records its supplied plan reference or `guess` in the checks. This example's event values are guesses.

```json
[{"t":0.1,"bone":"footRightRear","count":6,"size":[0.55,0.7],"spread":0.28,"rise":[0.18,0.35],"throw":[1.5,0.55],"life":0.5,"source":"guess"}]
```

The four D340 dust frames use the ground-block tint lightened by 30% and fade from 55% toward 20% opacity. The ground and shadow are preview approximations.

## Running dust trails

`python tools/concept-render/dust_trail.py velociraptor grass loop` renders the running D340 dust concept under `build/concept-render/`. Use `still 0.25` in place of `loop` for a single pose.

## VFX mock-ups

`python -B tools/concept-render/vfx_mockups.py` builds the offline VFX plates and HTML mock-up. Its `--placements` and `--match` modes produce landmark sheets and game-capture comparisons.

## Wound decals

`python tools/concept-render/wound_decals.py` renders the D485 wound studies under `build/concept-render/wounds/`. It also reads the sibling ProjectNublar-Assets checkout.
