# Agent clip tools

> **Retired 2026-12-12 (lead, D331).** Agents make no new clips. The artist makes every new clip. This page stays only for clip fixes that add no new motion (bone renames, static keys, keys past the end, hold clips) and as reference.

Tools for an agent that makes or fixes a dinosaur clip. The rules for a clip (when an agent may make one, the taste rules, the hand-in) are in `docs/animation-clip-guide.md`. Read that first. This page is the tool reference: the route, the commands, the settings of every check and what each check cannot see.

## The route

| Stage | Tool | Who | What it is for |
| --- | --- | --- | --- |
| 1. Map the model | Live Blockbench app | Controller | Numbered cube map and joint sheets, before any pose |
| 2. Block the key poses | Live Blockbench app | Controller | Set a pose, render four to six views into one picture, look at it, change it |
| 3. Mechanics | Blender 5.2 with mcblend | Controller or Codex builder | Timing curves, ground contact on the mesh, planted feet, bake, mcblend export, Blender-side audits |
| 4. Checks | Live Blockbench app | Controller | Exposed faces, seams, jank, cubes pushed through, on the exported clip. After every rebuild |
| 5. Effects and export | Live Blockbench app, GeckoLib plugin | Controller | Particle key at a locator, GeckoLib animation file, `.bbmodel`, reopen and compare |
| 6. Fresh-eye review | A model that did not build the clip | Reviewer | Judges the pictures of that exact export against the guide |

- The controller is the Claude session that owns the clip. There is one Blockbench app, and it is the lead's. Only the controller drives it. A Codex builder gets the map and the blocked poses as files and does stage 3. Do not choose the route from a tool list: a tool that is listed is not an app that is connected.
- Say plainly how the motion was made. The keys are numbers written by scripts. The eyes on the renders and the checks decide if they are right. Do not call a file conversion "animating in Blender".

## Files

| File | Runs in | Contents |
| --- | --- | --- |
| `import_rig.py` | Blender | Makes the start `.blend` of a build: mcblend import of a species' geometry with its texture |
| `kit.py` | Blender | `Rig` (pose from file values, lowest mesh point, values back from a baked pose), `pchip` and `track`, `setup_look`, `camera`, `render_frames`, `mcblend_export`, `check_export` |
| `sheet.py` | System Python with Pillow | Contact sheet from `render_frames` output |
| `blockbench_tools.js` | Live Blockbench, through the MCP tool `risky_eval` | Pose-and-look, cube map, joint sheet, the four checks |
| `examples/triceratops_sit/` | Blender | The worked example `build_sit.py` and its blocked pose `seat_pose.json` (editor values) |
| `briefs/` | | Templates for a Codex build, a Codex fix round and a fresh-eye review |

The example is the Triceratops sit draft of 2026-12-04. It is a draft: the lead has not approved it, the belly tuck value is not confirmed, and the review of pass 14 said no. Copy its structure, not its claim to be finished. To run it from the repo root (`<assets>` is `common/src/main/resources/assets/projectnublar`, `<work>` is any scratch folder):

```powershell
$blender = "C:\Program Files\Blender Foundation\Blender 5.2\blender.exe"
& $blender -b --python tools/anim-clip/import_rig.py -- <assets>/geckolib/models/entity/triceratops.geo.json <assets>/textures/entity/triceratops/male/triceratops.png <work>/triceratops.blend
& $blender -b <work>/triceratops.blend --python tools/anim-clip/examples/triceratops_sit/build_sit.py -- <assets>/geckolib/models/entity/triceratops.geo.json <work>/sit.blend <work>/render
python tools/anim-clip/sheet.py <work>/render <work>/sheet.png 20 side,rear34,front34,top 7
```

The example renders every fourth frame (5 pictures per second) from four cameras. For the fast parts, call `kit.render_frames` once more with every frame of that span and make a second sheet.

## Sign rule (it cost one build)

Blockbench keyframe values are editor values. The animation file and `kit.py` use file values.

- rotation: file = [−x, −y, z] of the editor value
- position: file = [−x, y, z] of the editor value

Convert once, where editor values enter a script (the example does it at the end of `fk_pose`). Test the sign of each axis with one render before you key anything.

## Live Blockbench

- The app must be running with the Blockbench MCP plugin. The tools are `mcp__blockbench__*`. Load the `blockbench-use` and `blockbench-animation` skills first.
- Do not start the app from a tool (`blockbench_launch`). Use the app the lead has open.
- `risky_eval` runs the code as a script and returns the value of its last expression as JSON: no `return`, no comments, no `console`. Return plain data, not Blockbench objects.

### Start a project

1. `create_project` with format `geckolib_model`.
2. `from_geo_json` with `<assets>/geckolib/models/entity/<species>.geo.json`.
3. Texture: `create_texture` from the species' PNG file, then `apply_texture` to all cubes (read both tool schemas first; the calls were not re-run for this page). The textures are larger than the UV size in the geometry (Triceratops: a 1024 bitmap on a 256 UV base). Keep the project's UV size as the geometry gives it; do not set it to the bitmap size.
4. `set_mode` `animate`.
5. Load the helpers, once per app session (code below).
6. Create the clip (`create_animation` with the name, the length and the loop mode) or load one (`__reload`). `__key` needs the clip to exist.

```
const src = require('fs').readFileSync('<repo>/tools/anim-clip/blockbench_tools.js', 'utf8').split('\n').filter(l => l.charCodeAt(0) !== 47).join('\n'); eval(src); Object.keys(window).filter(k => k.startsWith('__')).length
```

### Helpers

Every helper that renders puts the lead's camera and the timeline back when it is done, also when it fails. The single check helpers move the timeline and leave it; `__checks` puts it back. A helper selects the clip it works on.

| Helper | Use |
| --- | --- |
| `__key(clip, t, {bone: {r, p}})` | Set or change keys at one time (editor values) |
| `__shots(clip, [[t, view], ...], png, {cols, w, h})` | Render any mix of times and named views into one picture. Views are in `__V` (`side`, `front34`, ...); add your own as `{pos, tgt, span}` |
| `__colorShots(...)` | The same with each bone group in a flat colour (`__pal`), to see which cube is which |
| `__reload(path, {fileName: projectName})` | Load an animation file (a path) into the project. It imports first; only when the import made the file's clips does it remove the old clips of the file's name or the project name and rename the new ones. A failed import leaves the old clip. mcblend writes `animation.<name>`; the project clip is `<name>`, so always pass the map: `__reload('<work>/sit_mcblend.json', {'animation.sit': 'sit'})`. It replaces the whole clip, effect keys included: add those again |
| `__low(threshold)` | Lowest mesh point of every bone that is under the threshold, in model pixels (ground = 0) |
| `__lowOf(bone)` | Lowest mesh point of one bone's own cubes; `null` for a bone with no cubes (a pivot-only bone: ask for the child that carries the cubes) |
| `__pairGap(boneA, boneB)` | Smallest distance between the cubes of two bones in the pose on screen, sampled on a 7 × 7 grid per face; `null` if either has no cubes |
| `__cubeMap(dir, __mapViews(cz))` | Numbered map of every cube from 11 views, plus `cubes.json` (number, bone, parent, size, world box). A view is `{file, name, pos, tgt, span, up}` |
| `__modelMap(dir, {roles})` | The model map as data, bind pose: writes `model_map.md` and `model_map.json` (bone tree, joints with overlap and gap at rest and the faces each side hides, every cube with its six faces as open / partly hidden (share, edge, covering cube) / hidden with a 6 × 6 mask, and all cube pairs within 1 px with the default model's own seams). `roles` overrides what a cube is called, by cube number. Takes about 4 s per model |
| `__landmarks(clip, t, png, title, view, groups, joints, {segments})` | Joint sheet: textured model, real cube outlines through the skin, named pivots with heights, segment lengths, ground line. `groups` are `{name, color, bones}`, `joints` are `{bone, label, dx, dy}`, `segments` are label pairs. `__LM_triceratops` and `__LM_tyrannosaurus` are filled-in presets |
| `__checks(clip, {t0, t1, cubes})` | Runs the four checks below with the settings of the table (bind pose, every tick) and returns all four lists. `t0` and `t1` limit all four to a time window on the same ticks (a window outside the clip is refused). `cubes: true` lists seams and poke per cube pair instead of per bone pair |
| `__exposure`, `__connCheck`, `__jank`, `__pokeCheck` | The single checks (table below) |
| `__limbCheck(clip, {sockets, bones, t0, t1})` | Three lists for limbs. `inside`: for every cube and every cube of a bone above it in its chain, the share of its volume that is inside the other (6 × 6 × 6 points), listed when more than 15 points over the default pose; the depth of `__pokeCheck` cannot see a shin buried in a thigh, because depth inside a slab stops at half its thickness. `sockets` (pairs like `['thighLeft', 'hips']`): how far a limb's pivot moves from its default place against the body, how far it travels and how often it changes direction. `bones`: range, travel and changes of direction per local channel (wobble) |
| `__underline(z, half)` | Underside profile from both sides around a point on the pose on screen: finds a V-shaped notch at the ground |

### Check settings

One table for the settings, the units and the limits. The guide's section 6 points here. The baseline is the bind pose (`Animator.showDefaultPose()`), never the clip's first frame; a clip that starts lying down would hide its faults in the baseline. The sample interval is one tick (0.05 s).

Each list gives one line per bone and face, or per bone pair: the largest value, its time, and the first and last time it was listed. The largest value can hide a second fault of the same line at another time (an inherited fault at the end pose over a new one in the middle), and the worst cube pair of two bones can hide a second pair. When a line is inherited or covered at its worst time, run the check again with `t0` and `t1` on the rest of its listed span, and with `cubes: true` to see every cube pair. A fast beat that the beat plan names is taken out of the jank check the same way: run it on the time before and after the beat.

| Check | What it measures | Unit | Listed from | A listed line is |
| --- | --- | --- | --- | --- |
| `__exposure` | Cube faces that no camera sees in the bind pose (62 directions, no ground) and that show in the clip (37 directions from the horizon up, ground plane in) | Screen pixels summed over the 37 views. One view is 700 × 700 over 140 model px, so one model pixel of area, seen face-on in one view, is 25 px | more than 6 px | a fault from 25 px up: fix it, or name the face, its time and why it stays. The mouth interior with the jaw open is exempt. When several cubes of one bone have a face that points the same way, the line shows the largest one only |
| `__connCheck` | Cube pairs of different bones that are within 0.3 model px of each other in the bind pose, and how much further apart they get than in the bind pose. One line per bone pair (its worst cube pair) | Model px | growth over 0.4 px | a candidate, not yet a hole. Look at it from two sides. It is a fault if a player can notice it: you can see through, or see a notch. A joint need not be fully covered: the models have seams in their default state, and a seam of that size is fine (lead, 2026-12-05). Fine: teeth against the opposite jaw, a leg leaving the belly, a place another cube covers (say which). The line names the worst cube pair by its cube-map numbers; `{cubes: true}` gives one line per cube pair |
| `__jank` | Per bone and channel, on the clip's own curves: sharp reversals (a change of direction with more than 1.2° or 0.25 px on both sides) and the largest step in one tick | Degrees or px per tick | 2 or more reversals, or a step over 9° or 1.6 px | a fault, except a step inside a beat that the beat plan names as fast |
| `__pokeCheck` | How much deeper a cube sits inside a cube of an unrelated bone than in the bind pose (4 × 4 × 4 sample points per cube; pairs on the same bone are left out). `__checks` gives two lists: `poke` for unrelated bones and `poke_joint` for a bone and its direct parent (`{family: true}` on the single check) | Model px | more than 2 px | a candidate; the line names the worst cube pair by its cube-map numbers. A leg folded into its own trunk is how a pose is made. It is a fault if the cube shows on the far side or passes through a part it should go round: look from the far side. The cubes of one limb are not exempt: a foot or ankle that goes into the shin or thigh of its own leg is a fault when it shows (the rex roll had 4.5 px for most of the clip under a "own folded leg" exemption). Slide the segments with position keys until they lie against each other |
| Blender: planted feet (the example) | Horizontal move of a foot joint in one tick, outside its step window widened by one tick before and two after | Model px per tick | printed for every foot | a fault from 0.4 px |
| Blender: landing (the example) | How far the hips and the shoulders come back up above their lowest point so far, once the descent is under way; the per-tick rows print both heights | Model px | printed | a fault over 0.05 px on a multi-ton animal (no rebound) |
| Blender: `kit.check_export` | Every exported key against the baked pose at that key's frame, rotation and position each on its own. A channel the export leaves out is compared with rest. It does not compare the motion between keys: judge that on a render of the export | Degrees, model px | printed, with FAIL | a fault over 0.1° or 0.05 px |
| Reopen (by hand, controller) | After the GeckoLib export: load the animation file into a fresh project and compare with the working clip: length, loop mode, bone count, the pose at the first and last frame and at three times in between, and each effect key (time, effect, locator) | | | a fault on any difference. It does not show that an effect plays in game |

What the checks cannot see:

- An ordinary outer face in an ugly place (a thigh that sits on the flank like a plate, a corner pointing down, a belly that sags). Only close-ups find these.
- A hole between two cubes that never touched. A V-shaped notch on the far edge of a joint whose near edge still touches (gap 0). Use `__underline` and close-ups.
- A cube that comes out on the far side of the body, if its sample points stay shallow.
- A trunk that hovers while one foot is on the ground. Check the lowest point of the part that carries the weight (`__lowOf`), not only "something touches".
- A contact that is timed right but hidden behind the belly from the side. Look at the order of contacts in the views a player has.

Endpoints that are given: when a clip must start or end on another clip's pose, that pose can carry faults of its own (the Tyrannosaurus rest pose shows both ankle caps, 272 and 267 px). List those as inherited, with the ruling that fixes the endpoint, and do not repair them inside the transition.

## Blender

- `Rig.set_pose` takes file values (degrees, pixels). `Rig.lowest(bones)` gives the lowest mesh point in pixels. `Rig.clip_values(bone)` reads file values back from the evaluated pose.
- Timing: `kit.track(keys, t)` is a monotone cubic through `(time, [x, y, z])` keys. It does not overshoot between keys. Write an overshoot as its own key, and only where the guide wants one.
- Ground clamp: lift a segment only when its far end is under the ground by more than its tolerance. A clamp that tests the whole segment rotates the tail into the air when the tail base sits a little under the ground.
- Export: the clip is frames 1 to N + 1. `kit.mcblend_export` keys the bind pose at frame 0 itself (mcblend writes every key as an offset from frame 0) and then exports. It writes smooth keys by default; pass `interpolation="LINEAR"` when a smooth tangent moves a bone between two equal keys of a held contact.
- Sheets: `kit.render_frames` then `sheet.py <dir> <out.png> <scene fps> <cam,cam> [cols]`. Render every fourth frame for a whole-clip sheet (5 pictures per second) and every frame for the fast parts (20 per second). Reference sheets from `tools/anim-refs/grab.py` are 6 per second unless you pass `--fps 5`; compare at the same rate.

### Blender IK: what it can and cannot do

- An IK constraint on bone B with `use_tail=False` drives B's parents, and the effector is the parent's tail, not B's head. The mcblend bones are short stubs, so the target must be corrected by iteration (see the example).
- `chain_count` must stop below the root bone, or the whole model turns.
- A locked IK axis is held at the rest angle, not at the keyed angle.
- In a deep fold the answer flips from key to key. Smooth the baked leg curves over a few keys in that span, and hand over to the authored fold when the fold is complete.
- A limb that is nearly straight at rest (the Triceratops foreleg) must not get its bend from the shoulder-to-foot distance: one pixel of body shift swings the elbow by 15 degrees. Author the flex as a slow curve and let the upper leg ride inside the shoulder cubes.

## Effects, export, reopen

1. Effect file: `create_particle_effect` (or load the pack's file). Locator: `add_locator` on the bone that carries the contact, at the contact point.
2. Key: `manage_particle_keyframes` on the clip: time, effect name, locator. Set the timeline to that time and render the frame. Three different facts, reported as such: the key is in the file; the effect was seen drawn in the Blockbench preview; the effect was seen in game.
3. Sound keys: no procedure has been tried yet. Report sound as not done.
4. `geckolib_export_animations` for the selected clip, and save the `.bbmodel`.
5. Reopen (the last row of the check table). Two files have a hash: the builder's mcblend export and the final GeckoLib animation file with the effect keys. Write the SHA-256 of the final file into the hand-in; every sheet, video and review says which of the two it was made from, and a review is of the final file.

## Rig facts that bite

Read the species' cube map before you trust any of these for another model.

- Where the legs hang. Triceratops: all four legs hang from `Root`. Tyrannosaurus: both legs hang from `root`. Such a limb stays where it was when the body moves, unless the clip moves it: carry the upper leg with the body and keep the foot planted or stepping. Brachiosaurus: the forelegs already follow the hips; a second carry motion would move them twice.
- A cube can hang from a chain you do not expect. Triceratops: `Hipsbone` (the rump cube), `body` and `tail1` are three children of `hips`; along the outline the rump cube lies between the body and the tail base. The under-tail cube `tailUnder` hangs from the belly chain (`chest`, `belly`, `belly2`). The left and right forearm pivots differ.
- Corrections that share one cause share one driver. In the example the rump tuck, the tail-base rise and the under-tail slide are all multiplied by `q`, the lift of the tail base. They then hold at every frame and not only in the end pose.

## Codex

- Start every run with `python tools/codex-launch/codex_launch.py --model <model> --effort <effort> --name <name> --prompt-file <file>`. A fix round adds `--resume <session id>` and still names the model and the effort. The launcher sets the temp folder of its child, checks the model line of the log and exits; the job runs on. Its last message lands in `.cache/codex-launch/<name>.last.md`. A name that is used again deletes the earlier log and last message: use a new name per round.
- Builder: `gpt-6.3-astra`, effort high. One Codex session per clip; fix rounds resume it.
- A builder works only in the folder its brief names, and does not drive the Blockbench app. Give it: the cube map and joint sheets, the blocked poses (editor values, with the sign rule), the faults of the last attempt with times and sizes, the lead's rulings in the lead's words. Tell it not to stop for a pixel-level measurement.
- When the lead changes the order (a beat is cut, a look is rejected), write a new brief that says what no longer applies before you resume. A target picture from an earlier brief is otherwise still a target.
- To stop a run, stop only its own process tree: find the process whose command line holds `<name>.last.md` (every run has it; a resumed run also holds its session id) and stop that tree (`taskkill /T /PID <pid>`). Other sessions use Codex too; never stop Codex by image name.

## Review

- The reviewer did not build the clip and is not weaker than the builder. For package work the run-package skill sets it: a fresh Opus subagent looks at the pictures; `gpt-6.1-terra` (effort high) can be a second judge. A clip built by Codex is reviewed by Claude, a clip built by Claude by Codex or a fresh Claude subagent.
- A review is of one export (its hash). After any rebuild the old verdict is void.
- Motion and sound are the lead's to judge in the end. A reviewer of stills says "not verified" for what stills cannot show.

## Work folders

- The task brief names the folder a run may write in; it wins. The controller's scratch work (blends, frames, look pictures) can go outside the repo when its task allows: `Documents\Minecraft Modding\Animation Work\<clip>\`.
- Drafts for the lead and for Codex go under `build/anim-drafts/<clip>/` (not committed): video, GeckoLib animation file, `.bbmodel`, sheets, `cube_map/`, briefs, reviews.
- A clip goes into the mod's animation file only after the lead approves it.
