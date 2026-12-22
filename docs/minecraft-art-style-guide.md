# Minecraft art style guide for agent-made art

Read this guide before an agent (Claude, Codex or another) makes or reviews a sprite, a texture, a mask or a GUI piece for this mod. It gives the rules of the current vanilla style (the style of the 1.14 Texture Update and later).

Each rule has a tag that tells you how much to trust it:

- **[measured]**: measured from vanilla texture files on this PC (2026-11-30). The sample is small: 6 item sprites (bundles, leather, string), 3 block textures (stone, deepslate, sandstone) and 16 GUI files. No particle or entity file was in the sample.
- **[source]**: from a published guide. The short name points to "Sources" at the end.
- **[trial]**: learned from the Codex art trial of 2026-11-30 (the lead's verdicts).
- **[decision]**: the lead's answer in the plan register (`docs/plan/engineering-backlog.md`, the D number), or the lead's verdict in a mock-up review (the date).
- **[plan]**: a rule of the plan files in `docs/plan/` with no D number of its own, for example a start value in a task.
- **[unsourced]**: general knowledge with no checked source. Verify against a real vanilla file before you rely on it.

Mojang has no public art style document. The published rules come from the Blockbench guide and from teams that match vanilla texture by texture.

## 1. Project rules come first

- The Art list (`docs/plan/art-list.md`) says which art an agent may make. Never make other art unasked.
- Use the sizes and values of the plan. If the plan gives no value, choose one and say that it is a guess.
- Existing art stays real pixels. Crop, recolour and composite the mod's files by code. An image model redraws every pixel, so never say that a generated image uses the real art.
- All models stay cuboid. Glow is a plain full-bright texture with no bloom (D355). A state never differs by colour only (D354).
- A GUI element uses the design of the machine screen that it sits on: its colours, frame shapes and slot look. The Sequencer is blue and cyan. The Processor is grey stone. Never put Sequencer elements (cyan frames, slanted bars, tab trapezoids) on the screen of a different machine. A widget that many machines share needs one look for each machine. [trial]
- An approved mock-up is the design (`docs/mockups/`, `build/concept/`). Find it before you draw. Cut its pieces into sprites with the same shapes, sizes, colours and positions. Do not design the piece again. Draw new only what no mock-up shows, and say so. [trial]
- Text is drawn by the game font. Never put text into a sprite. [trial]

## 2. How to work

1. Find the nearest vanilla sprite and the nearest mod sprite. Read their pixels first. [trial]
2. Take the palette from those files. Add a new colour only when no existing colour fits. [source F32, COMP]
3. Draw the shape in the midtone with its outline. Add one shadow and one highlight. Add more shades only where they are necessary. Add surface detail last. [source BB]
4. Draw by code on the true pixel grid: pencil, line, fill. No brush, no filter, no blur, no scaling with smoothing. [source BB]
5. Show the result in context before you report: an item in an inventory slot at GUI scales 1 to 4 beside real items, a block as a 3 × 3 wall, a GUI sprite on its real screen texture, a machine texture on its real model. A sheet of loose sprites is not sufficient. [trial]
6. Open the picture and look at it. Report every guess.

Image generation is permitted only for a draft of a small new sprite. Then your own code must put it on the true grid, set the palette and make the alpha hard (effect exception: 10.4). Typical faults of generated pixel art are too many colours, soft edges and pixels that are off the grid. [source AI-PIXEL]

## 3. Palette

- An item sprite has 3 to 9 opaque colours. The median is 7. [measured]
- A block texture has 4 to 7 colours. [measured]
- One material has one ramp of 5 to 6 steps. A small second material (a tie, a strap) has 2 to 3 steps. [measured]
- The luminance steps are small in the shadows and larger toward the highlight. [measured]
- Hue shift depends on the material: [measured]
  - Leather keeps its hue (less than 4° of change). It loses saturation toward the highlight.
  - Sandstone and cord shift 12° to 13° toward yellow from shadow to highlight.
  - Stone and deepslate are grey. Deepslate has a slightly blue shadow.
- Saturation decreases from shadow to highlight in every coloured ramp. [measured]
- The general rule of pixel art (shadows toward blue or purple, highlights toward yellow) is correct for some materials only. Measure the nearest vanilla material. [source PMC, measured]
- Do not put the darkest colour directly beside the lightest colour. Put a middle shade between them. [source F32]
- Use the same ramp for the same material in all sprites of the mod. [source WOTR]

## 4. Outline

- An item has an outline of 1 px. [source COMP, BB]
- The outline is the dark end of the item's own ramp. It is not pure black and not a separate line colour. About 40 % of the edge pixels are the darkest shade of their material. [measured]
- The outline has shading. The bottom and right edges are darker than the top and left edges. [measured, source WOTR]
- A thick black outline with a flat fill looks wrong. The lead rejected three pouches for this. [trial]
- Plants and thin strands (string) can have light edge pixels. [measured, source WOTR]

## 5. Light and shading

- The light comes from the top left, for items and for blocks. [measured, source BB]
- Give an item much shading and a block little shading. [source PMC-FORUM, weak]
- Avoid these faults: [source BB]
  - Pillow shading: rings of shade that follow the outline.
  - Banding: lines of shade that hug each other or the outline.
  - Pancake shading: light on one side and shadow on the other with no regard to the shape.
  - Noise from a filter or a brush.
  - Jagged lines.
- Dithering is rare. A checkerboard is in less than 1 % of the 2 × 2 windows of an item and in about 2 % of a block. Use it only for rough materials, and only a little. [measured]
- Published guides ask for much dithering on rough stone, sand and wood. Those guides are for 32 × 32 packs. At 16 × 16, obey the measured values. [source F32, measured]
- About a quarter of the opaque pixels have no neighbour of the same colour, in items and in blocks. Thus single pixels of texture are normal. A single pixel that is far from its ramp in colour is a fault. [measured, source F32]
- Do not leave a large area in one colour. [source F32]

## 6. Shape and size

- An item is 16 × 16. A closed, solid item fills about half of the cell. Its margins are 2 px at the left and right and 1 px at the top and bottom. [measured]
- All item and block textures use hard alpha: 0 or 255. Partial alpha is only in some GUI files (hotbar, tooltip). [measured]
- Make the silhouette say what the item is. Check it at GUI scale 1 on slot grey `#8B8B8B`. [source WOTR, trial]
- A small mark inside the body (2 to 4 px) reads as a glint at GUI scale 1. Put the identity into the silhouette or into a large colour area. [trial]
- A new item must not look the same as a vanilla item. Change the colour and one shape feature at least. [trial]
- Tools point from the bottom left (handle) to the top right (head). [unsourced]

## 7. Materials

| Material | How to draw it | Tag |
| --- | --- | --- |
| Leather, hide | One warm ramp of 6 steps, hue constant, saturation lower in the highlight. Soft clusters, no dithering | [measured] |
| Cord, string | 2 to 3 pale steps that shift toward yellow. Light edge pixels are permitted | [measured] |
| Smooth metal | Few shades with high contrast. No dithering | [source F32] |
| Rough metal | A little dithering | [source F32] |
| Raw stone | Grey ramp of 4 to 5 steps, single-pixel texture, few checkerboards | [measured] |
| Wood | Lines along the grain | [source F32] |
| Bone, tusk | Smooth steps, a middle shade on each edge, almost no dithering | [source F32] |
| Cloth, paper | Smooth steps. Cloth has a faint line pattern | [source F32] |
| Glass | Detail on the frame only | [source F32] |
| Gem, slime, honey | Smooth steps, no dithering | [source F32] |
| Liquid | No rule found. Animated liquid textures are exempt from the small-palette rule | [source F32] |

## 8. Blocks and ores

- A block texture must look good alone and as a wall. Check a 3 × 3 wall early. [source BB]
- An ore uses the stone texture as its background. [source F32]
- Since 1.17 each vanilla ore has its own shape, not only its own colour. No source gives the shape rules. [source SR, weak]
- Rules for a border at the block edge: no source found. Look at the nearest vanilla block.

## 9. Entity textures and cuboid models

- One texture pixel covers one model unit. Do not stretch a texture and do not mix resolutions. [source BB]
- Top and front faces are lighter. Bottom and back faces are darker. [source BB]
- Use as few cubes as possible. Do not build a slope from steps. [source BB]
- Overlays (blood, snow, mud) follow the mod's mask rule: one grey fill-order mask on the species UV map (D367).
- No vanilla entity texture was measured. Verify against a real file.

## 10. Particles and effects

This section covers agent-made effect art (D330): particle sprites, footprints, wound decals, and the overlay masks on a species texture. The plan holds the full rules and the start values, and wins over this section.

### 10.1 Where the design is

Read these before you design, draw, place or brief an effect:

- **Rules:** `docs/plan/feature-specs.md`, "Animations, sounds and visual effects per species" "Dinosaur effects" (the effect table per species and the rules under it).
- **Start values and code rules:** the F2.11 effect tasks in `docs/plan/engineering-backlog.md` (mouth points, sizes, rates, the dust values per species).
- **Who makes it, and its size:** the "Dinosaur effects" rows of `docs/plan/art-list.md`.
- **The lead's answers, in the lead's words:** D330, D339, D340, D355, D357, D366 to D374, D399, D404 to D410, D485 and D500 to D505 in the plan register.
- **Approved looks:** `docs/mockups/2026-12-02-vfx-mockups.html` (made with `tools/concept-render/vfx_mockups.py`), the 2026-11-04 dust, blood and coat renders in `docs/mockups/`, and the dust sprites in the mod (`textures/particle/dust_0.png` to `dust_3.png`).
- **The lead's effect list:** `PN Feature Docs/Dino VFX.txt` (outside the repo, beside it in `Documents/Minecraft Modding/`).
- **Existing effect art:** the assets repo `Dumb-Code/ProjectNublar-Assets`, branch `master`, folder `assets` ("REPO" in the Art list). Examples: `assets/dinosaurs/dilophosaurus/textures/spitparticles.png` (the spit), `assets/dinosaurs/_common/textures/damage_overlay_*.png` (the wounds). Search it before you say that no art exists. Read the tree with `gh api`; do not clone it.

### 10.2 Before you draw or place an effect

1. Find what exists: the Art list row, the approved mock-ups, the assets repo. Build from what the lead approved. Do not design it again. [decision 2026-12-02]
2. Find references: the lead's `Dino VFX.txt`, the films, and Jurassic World Evolution 3 through public footage and descriptions. Name each reference in the brief. Numbers from another mod are not a design for this mod. Use them only where no reference exists, and say so. [decision 2026-12-02]
3. Decide the material: dust, saliva, water, venom, breath or blood. Each one behaves differently (10.4). The dust style is not the style of every effect. [decision 2026-12-02]
4. Look at the model. List the head bones with their pivots and cube boxes. Make a placement sheet: the posed head, the bones outlined, the start point and an arrow for the direction. Check the sheet before you draw the effect. [decision 2026-12-02]
5. Draw the animal as the game draws it: all texture layers of the species (`SpeciesLayers`, `DinoLayer`), the default colours, and the state rules (for example the Dilophosaurus frill). Animate it as GeckoLib does: easing, catmullrom keys, pre and post values. Make a sheet of poses through the clip and look at it before you add the effect. [decision 2026-12-02]
6. Use the values of the plan. If the plan gives no value, choose one and say that it is a guess.

### 10.3 Where an effect starts

- **Mouth effects** (saliva, breath, venom, water after a drink, blood drips and plant bits while eating, and the yawn) start inside the mouth, between the upper and the lower jaw. On these models the mouth is the gap between the `jawUpper*` bones and the `jawLower*` bones, hinged at the back, with `throat*` bones behind. The Triceratops mouth front is its beak: `beakUpper*` and `beakLower*`. A mouth effect never starts at a jaw tip or at a bone pivot. [decision D500]
  - Each species gets three mouth points, measured on its posed model and kept in the species data: the throat point inside the mouth, the opening point between the front teeth or the beak tips, and the mouth line from the jaw hinge through the opening. [decision D500]
  - Saliva and venom: at the throat point, or on the teeth, tongue and lips.
  - Breath: at the opening point, and leaves along the mouth line.
  - Water after a drink: along the seam between the upper and the lower beak or jaw, at the front of the mouth only. Never at the back near the jaw hinge, and never from points under the jaw. [decision D503]
- **Feet:** each dust puff and each footprint starts at the foot that landed. [decision D409]
- **Water:** splashes and ripples start where a leg, the snout or the tail crosses the water surface. A fast part makes a bigger splash. [decision D339]
- **Nostrils:** a sneeze and a snort start at the nostrils. [decision D514]
- **Other effects:** at the bone nearest the place, with an offset where its pivot is too far away. No model change. [decision D500]
- **Direction:** dust is thrown back behind the foot and stays low. A fast animal may drag some dust forward where that looks right. [decision D340]
  - For other effects, choose the direction by what drives them: kicked and ground effects lag behind the animal, and breath, drips, Zzz and blood move with it. This is a default, not a ruling: the lead said "motion can follow forward if it makes sense". [unsourced]

### 10.4 How each material looks

- **Dust** (D340, D357, D374):
  - The style of vanilla campfire smoke, in the mod's own pixels: 16 × 16, opaque flat grey with small light and dark patches, a lumpy outline.
  - The frames play by age: one cloud at the foot that breaks up into specks.
  - Code tints it with the vanilla particle colour of the block under the foot, 30 % paler.
  - A walk raises only a few small, faint puffs, a lot less than any faster movement.
  - Rejected looks: a shine at the top left ("too round and bubble like"), scattered grains ("too sparse"), dense opaque brown lumps, a fainter centre pixel or holes in a full frame. [decision 2026-11-03]
- **Roar saliva** (D501): small droplets of 1 to 3 effect pixels, flung off the teeth, tongue and lips at uneven moments, in different sizes. Thin strands between the teeth stretch, hold a short time and snap. Never a jet from the throat, never an even rate, never solid chunks.
- **Roar breath** (D399, D502): faint rings of air that are uneven, wobbling and broken, never clean circles (clean small rings look like a special attack). Faint, lumpy mist puffs show with them, only where foggy breath shows (cold places). Each one grows to about one head length of its animal. The art is 3 faint ring sprites and 4 faint puff sprites of 16 × 16, each a short flipbook that breaks up with age, built from the dust sprites (D340).
- **Water after a drink** (D503): several thin strands of 3 to 8 effect pixels that thin out. The last one is gone after about 2.5 s. Never one drop. On water each piece makes a small ripple.
- **Dilophosaurus venom** (D504): black, thick and glossy. In flight, a small ragged glob with flecks and short streaks, shaped from `spitparticles.png`. At the hit, a round splash of droplets and a flat splat that stays a short time. No pointed shapes.
- **Blood drips, plant bits and ground chips:** bounce once on solid ground and settle. [plan F2.13]
- **Size:** one effect pixel is one pixel of the animal's own texture, or half that. A liquid piece is a few such pixels, so it stays small against the head. [plan F2.11]
- **Alpha:** dust is opaque. Liquid sprites and the breath rings and mist can use partly transparent pixels. This is the one exception to the hard-alpha rule of sections 2 and 13. [plan F2.11]

### 10.5 Overlays on the animal

- Each species has three grey fill-order masks on its UV map: a body mask that serves snow and the three ground coats, a mouth mask and a claw mask for blood. Dark pixels fill first: crevices, edges and the lower body. Code makes the 4 steps and colours them. [decision D367]
- Keep them subtle. Bare skin holds little, as on elephants, rhinos and crocodilians. Use low opacity and small areas, also at the last step. The skin pattern still shows at the last step. Never cover the full body. [decision D367, D373; lead review 2026-11-04]
- The target look is halfway between renders v2 and v3 (`docs/mockups/2026-11-04-trex-coats-v2.png`, `-halfway.png`, `-v3.png`). Render v3 is the strongest a coat goes, with less snow at the last step than v3. [decision D373]
- Snow lies on the back and part way down the upper sides. The legs stay clear. [decision D366, D373]
- Ground coats cover the feet, the shins and the belly, never the back or the flanks. [decision D370 to D373]
- Blood stays in small patches at the front of the jaws. [decision D367, D373]
- Wound decals start from the assets repo tiles (`damage_overlay_*.png`) and are placeholders until the artist draws the real ones. Scar decals are pale recolours of the bite, scratch and small scratch tiles, cream as the Dilophosaurus scar skins. [decision D485]
- Do not use the Dilophosaurus full-skin wound files (cuts and scars) of the assets repo. They fit the older model, not the mod's v2 model. [decision D485]
- A glow must look lit with no shader pack. A halo, if wanted, is painted into the texture. [decision D355]

### 10.6 Vanilla facts

- Vanilla frame counts: splash 4, bubble pop 5, sweep attack 8, soul 11, campfire smoke 12, sonic boom 16. Flame, heart and crit are one frame. [source MCW-PART]
- Native size, shapes and fade rules: no source found, and no vanilla particle was measured.

### 10.7 Checks

- Show a new effect sprite in a mock-up on the real model and the real ground colours before you make the files. [decision 2026-11-03]
- A faint effect that moves cannot be judged from a still picture. Show it moving, or leave the judgement to the playtest. [decision 2026-11-29]
- A reviewer check tests the real rule, for example "starts inside the mouth, between the jaws", not a weaker one such as "not inside the head". [decision 2026-12-02]
- These checks are for agent-made art only. Never audit or judge the artists' art. [decision 2026-12-01]

## 11. GUI

This mod's machine screens do not use the vanilla grey look. This section gives their style. The plan holds the full rules and wins over this section.

### 11.1 Where the design is

Read these before you design, draw or brief a screen piece:

- **Rules:** `docs/plan/feature-specs.md`, F1.4 "Screen style", "Screen motion", "Narrow window" and "Screen cost". They apply to every machine screen. Then the "Screen" section of the machine: F1.3 Processor, F1.4 to F1.6 Sequencer, F1.7 Egg Printer, F1.8 Incubator, F1.10 shared parts (tabs, status bar, hover box, status panel), F1.11 Generator.
- **The lead's answers, in the lead's words:** D289, D300 to D319, D353, D354, D459 and D460 in the plan register.
- **Approved mock-ups:** `docs/mockups/2026-10-29-sequencer-screens-approved.html`, `docs/mockups/2026-10-29-processor-screen-approved.html`, `docs/mockups/2026-10-30-sequencer-m3e-mockup.html`, and the package folders in `build/concept/<package>/`.
- **Egg Printer and Incubator:** the screens of the "Project Nublar Cloning Guide" video (https://youtu.be/W9cMQUB4EdM): 11:35 to 12:18 and 12:50 to 13:32.
- **History of the style:** `docs/superpowers/handoffs/2026-10-29-machine-guis-sequencer-style-handoff.md`.
- **Code rules:** `.claude/rules/gui.md` (sprites, GUI pixels, vanilla `Font`, narration).

### 11.2 The direction

- The goal: the player sees where each item goes and what the machine does, with no guide. [decision D300]
- Keep the current art. The texture of each machine, its frame and its parts stay. New parts sit on top of that art. On the Sequencer: the blue striped panel, the ring arcs, the "PN" logo and the DNA helix. [decision D300]
- Use a hybrid: the approved mock-ups on the real textures, with Material Design 3 parts on top. These parts are tab indicators, connected toggles, tonal chips, M3 sliders and progress bars, and M3 motion. A full M3 restyle is not the direction. [decision 2026-10-29]
- Modern app and sci-fi HUD elements are good when they serve the goal. Soft glows and soft light are permitted, because the screens are not strict pixel art. [decision 2026-10-27]
- Keep it clean, not busy: [decision D300]
  - Only one thing glows: the thing that the player must use next.
  - Only the slot needed next shows a label.
  - Flat chips. Stat rows with no box and thin dividers.
  - Corner marks only on the info card.
  - At most one message at a time.
- Do not show the same value two times. Example: the Processor chip shows the time left, so its arrow has no tooltip. [decision D307]
- Panels that are not always needed open on demand. Example: the Edit-tab animal picker opens on a click on a donor row. [decision D314]

These looks were rejected. Do not propose them again: [decision 2026-10-27 to 2026-10-30]

- A full M3 pixel-art restyle (flat tonal panels, no stripes or rings, stepped corners). It "strips too much of the original design".
- A "machine" restyle, and smooth web looks.
- Pill buttons. Dashed or moving borders on the next input (D301).
- Step tracker, gate-tick bar, segmented ring, scan sweep, rich hover card.
- Styled fonts (for example Silkscreen). Text that fades.
- Colours that change with the content (dynamic colour) (D309).
- Turning helix strands and end collars (D316). A wavy fill on the Synthesis arrow (D319).

### 11.3 One design for each machine

- "F1.4 style" or "Sequencer style" on a machine screen means the design language: status chip, one glow, slot label, empty-slot icons, messages, motion. The colours, frame shapes and slot look come from the texture of that machine. [decision D306]
- **Sequencer:** navy and cyan. A button takes the 45° trapezoid of the frame tabs, in `#163758` with a light edge `#5398AC`. Small controls, chips and messages have 45° cut corners. [decision D301]
- **Processor:** the slate colours of `processor.png`. Chips and messages are dark slate, not navy. The accent colours stay. [decision D306]
- **Other machines:** take the colours and shapes from the machine's own texture and its approved mock-up.
- Trapezoid buttons and slanted cyan bars are Sequencer shapes. They go only on the Sequencer, because only the Sequencer frame has those tabs. A shape is correct for a machine only if that machine's texture or approved mock-up shows it. [trial]
- The shared widgets (sliders, dropdown arrows, buttons, text boxes, scroll bars) have one set for each machine screen, in the colours and shapes of that machine's texture. [decision D513]
- No button, chip or message on any screen has round ends. [decision D301] The one exception is the paddock sign screen, which follows Material Design 3. [decision D882]
- The hover box and the status panel float in the world, not on a machine screen. They use a Nublar frame in the Sequencer style. [decision D459, D460]
- A piece has no approved design: first use an element that the lead already approved for the same job (example: a warning uses the existing alert status chip). If no approved element fits, stop and ask the lead. Never fill the gap with your own idea. [trial]

### 11.4 Colours and text

- **Colour meanings:** cyan for progress and the chosen item, amber for the input needed next or a low tank, green for ready, done or a gain, red for a failure or a loss, purple for an isolated gene. [decision D300]
- On a texture that is not blue, chips and messages use the palette of that texture. [decision D306]
- No colour is the only cue. Each colour that means something also has an icon, a shape or a word. [decision D354]
- Colours are fixed values in code. A contrast option gives brighter fixed values. [decision D309, D313]
- Text uses the vanilla font in mixed case, with its normal shadow. Bold marks titles, the chosen tab, names, stats and values. [decision D300, D318]
- A label box leaves room for text a quarter wider. A label that does not fit ends in "…" and shows its full text on hover. [decision D353]

### 11.5 Glow and motion

- The glow is a soft, slow pulse, about one pulse in 2 s. It is a sprite with an alpha value. No shader. [decision D309; D305 is a default, the lead decides]
- Motion follows the Material Design 3 motion rules (https://m3.material.io/styles/motion), with the values of F1.4 "Screen motion". [decision D303, D312]
- Motion only decorates. A click shows its result in the same frame, and the motion plays on top of the new state. [decision D303]
- Text never fades. A label that changes (for example "Sequencing 42%") changes in place. [decision D303]
- A reduced-motion option turns all motion off. Each change still shows at once. [decision D313]

### 11.6 Vanilla facts

- Vanilla slot: 18 × 18, centre `#8B8B8B`, top and left edge `#373737`, bottom and right edge `#FFFFFF`. [measured]
- Vanilla container panel: `#C6C6C6`, with `#FFFFFF`, `#555555` and `#000000` in the frame. [measured]
- A stretched sprite needs a `.png.mcmeta` with `gui.scaling`: `stretch`, `tile` or `nine_slice` with `width`, `height` and `border`. [source MCW-RP]
- Keep a nine-slice border smaller than half of the sprite. [source MCW-RP, weak]
- A nine-slice panel that repeats a tile uses a tile of 16 px or more. [decision D309]
- Vanilla button sprites and the rules for hover and disabled states were not in the sample, and no source gives them.

### 11.7 Checks

- Check each widget at its real size in the game (a slider is 20 px high) and at GUI scales 1, 2 and 3. [trial]
- Check the screen in a narrow window: the 320 px layout of F1.4. [decision D317]
- Show a mock-up on the real screen texture of its machine. Load the texture files or composite them by code. Never use a generated image of the existing art.

### 11.8 Other design guides

- `ui-ux-pro-max` (a Claude plugin): use only its palette, contrast, visual hierarchy, spacing and widget-state guidance (hover, focus, disabled). Ignore its web fonts, CSS and framework code. Codex does not have this plugin.
- `landing-page-design` and `design-to-motion` (in `.agents/skills/`): these are for web pages, not for machine screens. Do not use their fonts, corner radii, spacing scales or layouts for a screen in the game.
- Material Design 3: use its motion rules, and its parts only where the plan names them. Do not use its colour system, shapes or type scale.

## 12. Emissive parts

- Vanilla glow is a second texture layer that the game draws at full brightness. It gives no block light. [source MCW-GLOW]
- A glow mask keeps the real colour of the lit pixels. All other pixels are transparent.
- Only lights go into the mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid. Painted trim and logos are not lights. [trial]
- A lamp that must glow in a colour needs that colour in its texture. A grey lamp cap glows grey. [trial]
- Show a mask at night and in daylight, in three states: powered with no glow, powered with glow, no power. [trial]

## 13. What makes art look wrong

- A black outline, a flat fill, a lumpy silhouette. [trial]
- More than about 10 colours in an item. [measured, source F32]
- Soft edges, partial alpha, pixels off the grid. [source AI-PIXEL] (Exception: liquid and breath effect sprites, 10.4.)
- Pillow shading, banding, filter noise, much dithering. [source BB]
- Two px outlines where vanilla uses 1 px. [source COMP]
- A style from another screen or another material on the wrong surface. [trial]
- Text in a sprite. [trial]
- The style from before 1.14 ("programmer art") as a model. [source COMP]

## 14. Gaps

- The measured sample is small. Measure more vanilla files before you rely on a number for tools, food, metal items, ores, particles or entity textures. The script is `build/codex-art-trial/i-vanilla-style-measurements/measure.py` (trial output, not in git).
- No source and no measurement for: tool direction, block edge borders, ore shape rules, particle size and fade, vanilla button states, how vanilla paints eye layers, liquids.

## Sources

| Short name | Source |
| --- | --- |
| BB | Blockbench wiki, "Minecraft Style Guide": https://www.blockbench.net/wiki/guides/minecraft-style-guide |
| F32 | Faithful 32x texturing guidelines: https://docs.faithfulpack.net/pages/textures/f32-texturing-guidelines |
| COMP | Compliance texturing guidelines: https://gist.github.com/Pomi108/2257f47eb42350ba39fc6ec32548448c |
| WOTR | Wanderers of the Rift art guidelines: https://wanderers-of-the-rift.github.io/wotr-docs/docs/art/style-guide/Art%20Guidelines |
| MCW-RP | Minecraft.wiki, Resource pack: https://minecraft.wiki/w/Resource_pack |
| MCW-PART | Minecraft.wiki, Particles (Java Edition): https://minecraft.wiki/w/Particles_(Java_Edition) |
| MCW-GLOW | Minecraft.wiki, Glow Squid: https://minecraft.wiki/w/Glow_Squid |
| PMC | Planet Minecraft, palettes and hue shifting: https://www.planetminecraft.com/blog/tutorial-palettes-and-hue-shifting/ |
| PMC-FORUM | Planet Minecraft forum post on the Jappa style (one post, seen as a search summary only) |
| SR | Screen Rant on the 1.17 ore textures: https://screenrant.com/minecraft-caves-cliffs-update-ore-texture-change-fix/ |
| AI-PIXEL | https://dev.to/handsupmin/why-ai-pixel-art-looks-fake-and-how-i-turned-it-into-real-pixel-art-5b1b and https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5 |
