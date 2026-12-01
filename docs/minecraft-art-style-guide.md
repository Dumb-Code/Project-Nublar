# Minecraft art style guide for agent-made art

Read this guide before an agent (Claude, Codex or another) makes or reviews a sprite, a texture, a mask or a GUI piece for this mod. It gives the rules of the current vanilla style (the style of the 1.14 Texture Update and later).

Each rule has a tag that tells you how much to trust it:

- **[measured]**: measured from vanilla texture files on this PC (2026-11-30). The sample is small: 6 item sprites (bundles, leather, string), 3 block textures (stone, deepslate, sandstone) and 16 GUI files. No particle or entity file was in the sample.
- **[source]**: from a published guide. The short name points to "Sources" at the end.
- **[trial]**: learned from the Codex art trial of 2026-11-30 (the lead's verdicts).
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

Image generation is permitted only for a draft of a small new sprite. Then your own code must put it on the true grid, set the palette and make the alpha hard. Typical faults of generated pixel art are too many colours, soft edges and pixels that are off the grid. [source AI-PIXEL]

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

- Vanilla frame counts: splash 4, bubble pop 5, sweep attack 8, soul 11, campfire smoke 12, sonic boom 16. Flame, heart and crit are one frame. [source MCW-PART]
- Native size, shapes and fade rules: no source found, and no vanilla particle was measured.
- The mod's own rule applies: campfire-smoke style, 16 × 16, no shine, no dense lumps, no centre dot (D340).

## 11. GUI

- Vanilla slot: 18 × 18, centre `#8B8B8B`, top and left edge `#373737`, bottom and right edge `#FFFFFF`. [measured]
- Vanilla container panel: `#C6C6C6`, with `#FFFFFF`, `#555555` and `#000000` in the frame. [measured]
- A stretched sprite needs a `.png.mcmeta` with `gui.scaling`: `stretch`, `tile` or `nine_slice` with `width`, `height` and `border`. [source MCW-RP]
- Keep a nine-slice border smaller than half of the sprite. [source MCW-RP, weak]
- Vanilla button sprites and the rules for hover and disabled states were not in the sample, and no source gives them.
- This mod's machine screens do not use the vanilla grey look. Their rules are in the project `CLAUDE.md`, section "GUI design (nublar-gui)". Take colours and frame shapes from the screen texture that the sprite sits on.
- Check each widget at its real size in the game (a slider is 20 px high) and at GUI scales 1, 2 and 3. [trial]

## 12. Emissive parts

- Vanilla glow is a second texture layer that the game draws at full brightness. It gives no block light. [source MCW-GLOW]
- A glow mask keeps the real colour of the lit pixels. All other pixels are transparent.
- Only lights go into the mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid. Painted trim and logos are not lights. [trial]
- A lamp that must glow in a colour needs that colour in its texture. A grey lamp cap glows grey. [trial]
- Show a mask at night and in daylight, in three states: powered with no glow, powered with glow, no power. [trial]

## 13. What makes art look wrong

- A black outline, a flat fill, a lumpy silhouette. [trial]
- More than about 10 colours in an item. [measured, source F32]
- Soft edges, partial alpha, pixels off the grid. [source AI-PIXEL]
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
