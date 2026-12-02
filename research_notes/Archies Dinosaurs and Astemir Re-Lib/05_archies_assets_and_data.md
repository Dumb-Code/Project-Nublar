# Archie's Dinosaurs 1.0.8 (Fabric 1.21.1): art assets and data files

Source: unpacked jar `ec_ad` (mod id `ec_ad`). All numbers below are measured from the files by script, unless a line says "from looking at the image".
Scripts: `scratchpad/scripts-assets/*.py` (run with `python -I`, read-only on the jar). Nothing was copied into the repo.

## 0. How to read this file

- Units. Model coordinates are in geometry units. 16 units = 1 block (checked: the Archie model is 16 units wide and 33 high = 1.0 x 2.06 blocks, like a player). Sizes "in blocks" assume the mod renders at scale 1. The jar has no render scale, so the code may change it. Not determined.
- "Bones" do not count the empty `Model$Root` bone. "Depth" counts parent links down from `Model$Root` (root = 0).
- Bounding boxes are the union of all cube boxes. They ignore bone and cube rotations. They include saddles, harnesses and plants.
- Counts differ a little from the brief. On disk: 147 files under `models/`, 233 PNG under `textures/`, 173 OGG, 14 guidebook/lang languages. 64 more PNG sit inside the model files (see 1.1).

## 1. Models

### 1.1 File formats

| Folder | Files | Format |
|---|---|---|
| `models/entity` | 17 `.astemirmodel` | Custom container (see below). Not a Bedrock `.geo.json`. |
| `models/attachable` | 6 `.astemirmodel` | Same container. Held weapons (scythe, mace, bows, horn, claws). |
| `models/block` | 37 `.json` + 5 `.astemirmodel` | JSON block models (Java format, Blockbench export, `format_version` 26.3). The 5 egg models are `.astemirmodel`. |
| `models/item` | 82 `.json` | 57 `item/generated`, 4 `item/bow`, rest parents of block models. |
| `animations/player` | 7 `.astemiranim` | Player poses for weapons and riding. Out of scope. |

`.astemirmodel` layout (read from bytes): text `ASTEMIR-MODEL-1`, then a list of embedded PNG textures (name + bytes), then one JSON text.
- The creature textures are inside the model file. They are not in `textures/entity` (only 3 projectile textures are there).
- The JSON has `texture_width`, `texture_height`, `bones`, `locators`, `animations` (Bedrock-like, with Molang such as `q.anim_time * 360`).
- Bone keys: `name`, `pivot`, `parent`, `rotation`, `cubes`, `visible`, `binding`.
- Cube keys: `origin`, `size`, `faces`, `name`, `pivot`, `rotation`, `inflate`, `visible`.
- Every cube has 6 explicit face UVs (`uv` = x0,y0,x1,y1 + `rotation`). There is no box-UV shortcut and no `mirror` flag.
- Animations are inside the file: 8 to 20 clips per creature (idle, walk, attack, death ...).

### 1.2 Creature models (adult and baby)

All values from the JSON. "Std UV" = cubes whose 6 face UVs follow the standard box layout (west, north, east, south in one row; up and down above). "Mirror UV" = same layout with east and west swapped. "Custom UV" = neither. Plane = a cube with one zero size (a flat card, used for frills, leaves, fins).

| Model | Bones | Cubes | Planes | Inflated | Depth | Texture px | Embedded textures | Bbox blocks (W x H x L) | Std / mirror / custom UV | Locators | Clips |
|---|---|---|---|---|---|---|---|---|---|---|---|
| chorusoatl | 40 | 90 | 22 | 25 | 10 | 512x512 | 1 | 2.12 x 8.66 x 8.75 | 60 / 0 / 8 | 9 | 18 |
| chorusoatl_baby | 33 | 63 | 17 | 10 | 10 | 256x256 | 1 | 1.25 x 4.23 x 4.69 | 32 / 1 / 13 | 3 | 19 |
| coralosaur | 81 | 169 | 69 | 3 | 8 | 1024x1024 | 1 | 10.5 x 8.88 x 20.25 | 61 / 0 / 39 | 23 | 16 |
| coralosaur_baby | 16 | 38 | 10 | 3 | 6 | 256x256 | 1 | 5.12 x 3.09 x 8.47 | 24 / 0 / 4 | 2 | 14 |
| lushsaur | 30 | 102 | 12 | 21 | 8 | 512x512 | 1 | 5.0 x 3.97 x 11.5 | 78 / 4 / 8 | 10 | 17 |
| lushsaur_baby | 23 | 59 | 4 | 5 | 5 | 256x256 | 1 | 2.0 x 1.75 x 5.0 | 29 / 7 / 19 | 8 | 17 |
| obsidiceratops | 44 | 195 | 15 | 3 | 7 | 512x512 | 4 (main, glow, lava_low, lava_empty) | 4.25 x 4.56 x 9.0 | 66 / 4 / 110 | 8 | 12 |
| obsidiceratops_baby | 25 | 47 | 0 | 0 | 4 | 128x128 | 2 (main, glow) | 1.88 x 1.94 x 3.88 | 22 / 2 / 23 | 7 | 11 |
| sculkraptor | 27 | 29 | 9 | 2 | 5 | 128x128 | 1 | 0.88 x 2.05 x 3.12 | 16 / 1 / 3 | 1 | 8 |
| sculkraptor_baby | 25 | 26 | 8 | 2 | 5 | 64x64 | 1 | 0.5 x 1.44 x 2.0 | 10 / 0 / 8 | 1 | 8 |
| sculksaur | 41 | 100 | 37 | 9 | 7 | 512x512 | 2 (main, glow) | 3.38 x 6.51 x 12.31 | 38 / 8 / 17 | 21 | 14 |
| therimoss | 38 | 89 | 27 | 2 | 6 | 256x256 | 6 (main + 5 claw tiers) | 3.0 x 6.0 x 7.03 | 46 / 1 / 15 | 7 | 20 |
| therimoss_baby | 28 | 58 | 17 | 4 | 6 | 128x128 | 1 | 1.41 x 2.69 x 3.38 | 15 / 0 / 26 | 5 | 20 |
| archie (NPC) | 11 | 14 | 0 | 8 | 5 | 64x128 | 1 | 1.0 x 2.06 x 0.75 | 14 / 0 / 0 | 0 | 11 |
| sculkraptor_nest | 7 | 4 | 0 | 0 | 4 | 48x48 | 1 | 1.5 x 1.19 x 1.5 | 0 / 0 / 4 | 0 | 1 |
| sculkraptor_projectile | 1 | 2 | 0 | 0 | 1 | 16x16 | 1 | 0.19 cube | 2 / 0 / 0 | 1 | 1 |
| therimoss_projectile | 1 | 1 | 0 | 0 | 1 | 32x32 | 1 | 0.75 cube | 0 / 0 / 1 | 1 | 1 |

Notes from the table:
- Texel density is 1 texel per unit in every model (median 1.0, so 16 px per block). Some baby cubes use 0.67 (3 texels per 4.5 units); obsidiceratops has some at 2.0. So all texture detail is vanilla-density: one pixel is 1/16 block.
- Texture size follows model size. About 7 to 20 blocks long: 512 px (1024 for the 20-block coralosaur). About 3 to 7 blocks: 128 to 256 px. Under 1 block wide NPC and small birds: 64 to 128 px.
- Baby model texture is half the adult width (chorusoatl, lushsaur, therimoss, sculkraptor) or a quarter (coralosaur 1024 to 256, obsidiceratops 512 to 128).
- Baby length is about 0.43 to 0.64 of the adult (lush 5.0/11.5, chorus 4.69/8.75, obsidi 3.88/8.94, theri 3.38/7.03, sculkraptor 2.0/3.12, coral 8.47/20.25). Each baby is its own model file with its own (fewer) bones, not a scaled adult.
- 87 percent of cubes have whole-number sizes (943 of 1079, creature models only). The rest use halves or quarter fractions.
- Inflate is used on 110 cubes in the whole mod. Values: 0.5 (26 cubes), 0.1 (14), 0.02 (14), -0.01 (14), 0.01 (11), 0.25 (8), -0.05 (4), 1.0 (4), 0.75 (2). It is used for layers over a body (saddles, moss, armour-like pieces, hair on Archie) and to stop z-fighting (0.01, 0.02).
- Rotated cubes (cube `rotation`) are rare and are used for spikes, claws, horns. Whole bones are rotated more often (chorusoatl 10 bones, coralosaur 27).
- Planes: a flat card with one zero side. Used for fins, frills, kelp, coral, wings, leaves, tendrils. Coralosaur has 69, sculksaur 37, therimoss 27, chorusoatl 22.
- 117 faces carry a `texture` key; in the models sampled (sculksaur, therimoss_baby, rib_bow) the value is empty. So all faces use the model's main texture; the glow layer is a second texture drawn over the same UV layout by the renderer (the glow PNG has the same size as the main PNG).

### 1.3 Bone naming and hierarchy

Convention (measured from the name lists):
- Lowercase snake_case. Pairs end in `_left` / `_right` (sculksaur, sculkraptor, therimoss: `leg_left`) or are numbered (`leg1`, `leg2`; `right_leg1`; `left_leg2`).
- Top of every tree: `Model$Root` then `root` (all adult models). Some also have `ground`, `vfx`, `bb_main` (empty marker bones).
- Child segments get a suffix or a prefix of the parent: `sub_leg_left`, `sub_neck1`, `tail2`, `jaw1` > `jaw2`, `b_kelp1` > `b_kelp1_segment`, `t_coral1` (t = tail), `b_coral` (b = body), `h_tendril` (h = head).
- `_ik` suffix marks an IK-style helper bone for legs (`leg_right_ik`, `right_leg1_ik`, `thigh_right_ik`). These exist in obsidiceratops, sculkraptor, therimoss.
- Accessory bones are separate subtrees: `saddle`, `saddle_seat`, `saddle_head`, `harness`, `storage1..8` (coralosaur chest slots), `chain_*`, `gold_spear*`, `bamboo1..4`, `moss`, `wart1..14`.
- Typical spine: `root` > `body` > (`neck` > `head` > `jaw`) and (`tail` > `tail2`). Legs hang from `root` (obsidiceratops, therimoss, lushsaur) or from `body` (coralosaur).
- Most adults are 6 to 10 levels deep. Small birds and projectiles are 1 to 5.

Segmentation per creature (count of bones in the chain, from the bone-name lists):

| Creature | Neck | Tail | Jaw | Leg (per leg) | Other |
|---|---|---|---|---|---|
| chorusoatl | 2 (neck1, neck2) | none (no tail bone) | upper `jaw` + lower `down_jaw` + `down` group + `goatee` | 3 (leg, kee, foot) x 2 | wings 2 bones each + claw (wing1, wing11, claw1) |
| coralosaur | 0 (head on body) | 3 (tail, tail1, tail2) + tail fin | 1 + tongue | 1 bone x 4 (leg_right1, leg_left1, leg_right2, leg_left2) | 8 body kelp chains, 8 storage bones |
| lushsaur | 1 | 2 (tail1, tail2) | 1 | 1 bone x 4 | body split in `waist` + `body`; 4 horn bones; moss crest chain of 5 |
| obsidiceratops | 0 | 2 (tail, tail2) | 1 | 2 (leg + `_ik` child) x 4 | spikes: 3 per side |
| sculkraptor | 3 (neck, sub_neck1, sub_neck2) | 2 (tail, tail1) + 2 tendrils | 1 | 3 (leg_ik, leg, foot; plus thigh) x 2 | 2 arms, 3 back tendrils |
| sculksaur | 1 (+ throat) | 2 (tail1, tail2) | 3 (jaw1, jaw2, lowerteeth) | 3 (leg, sub_leg, foot) x 2 | 2 arms, `abdomen` with 6 warts (the shootable weak spots) |
| therimoss | 2 (neck, neck1) | 2 (tail, tail2) | 1 | 3 (leg, sub_leg, foot; plus thigh_ik) x 2 | 2 arms with hands (2 bones each), 4 bamboo bones on back |
| chorusoatl_baby | 2 | none | as adult | 3 x 2 | wings as adult |
| coralosaur_baby | 0 | 3 (tail, tail2, tail3) + fin | 1 | 1 x 4 | |
| lushsaur_baby | 0 | 3 (tail, tail2, tail3) | 1 | 1 x 4 | |
| obsidiceratops_baby | 0 | 2 | 1 | 2 (leg + `_ik`) x 4 | |
| sculkraptor_baby | 2 (neck, sub_neck1) | 2 | 1 | 4 (leg_ik, leg, sub_leg, foot) x 2 | |
| therimoss_baby | 2 | 2 | 1 | 3 x 2 | |

Pattern: tails use 2 bones (3 on the quadruped babies and the coralosaur). Necks use 1 to 3 bones. Jaw is 1 bone. Legs are 3 bones for bipeds and 1 to 2 bones for quadrupeds.

### 1.4 Locators

Locators are named attach points with a parent bone and a position. They carry particles, bites, passengers and sounds.
- Common names: `head`, `jaw`, `passenger`, `land`, `bite`, `ground` (feet or dust), `body`, `foot_*`, `*_attack`.
- Counts per creature: sculksaur 21, coralosaur 23, lushsaur 10, chorusoatl 9, obsidiceratops 8, therimoss 7, sculkraptor 1. Babies keep 1 to 8.
- Examples: coralosaur has 8 `storage_N_loc` plus `harness_leash`, 3 `upwater` bubble points and 4 leg locators. Therimoss has `beak_attack`, `claw_attack`, `claw_attack2`, `land`. Rideable creatures have `passenger`.

### 1.5 Attachable (held item) models

| Model | Bones | Cubes | Texture px | Textures embedded | Bbox blocks |
|---|---|---|---|---|---|
| chorus_scythe | 1 | 11 | 128x128 | 1 | 0.12 x 2.56 x 1.44 |
| lushsaur_mace | 2 | 9 | 64x32 | 1 | 0.88 x 1.5 x 0.88 |
| rib_bow | 12 | 18 | 128x128 | 1 | 1.0 x 1.13 x 1.48 |
| sculk_bow | 11 | 10 | 48x32 | 1 PNG + 1 TGA (`_mer`, 179 bytes, a metal/emissive/roughness map) | 0.44 x 1.81 x 0.88 |
| scorching_horn | 8 | 16 | 64x64 | 2 (main + glow) | 0.83 x 0.81 x 1.12 |
| therimoss_claws | 5 | 15 | 32x32 | 5 (copper, iron, gold, diamond, netherite) | 1.19 x 0.31 x 0.69 |

### 1.6 Block and item models (JSON)

- Amber blocks use vanilla parents: `cube_all` (6 models: bricks, ore, carved, cracked, polished, raw), `slab`, `slab_top`, `stairs`, `inner_stairs`, `outer_stairs`, `template_wall_post/side/side_tall` (2 sets: polished amber, amber bricks).
- Custom blockbench models (14, no parent): 7 totems, amber lantern (normal + hanging), 5 egg JSON models (the egg shapes you see are the `.astemirmodel` files), plus `amber_chain` (parent `block/block`, 2 crossed planes rotated 45 degrees).
- Totems: 64x64 texture, 4 to 17 elements, one footprint up to 16 x 16 x 16 (tidal totem 12 x 16 x 27, so it spans more than one block). Element counts: burning 4, fearful 8, lush 8, echo 10, soaring 12, tidal 13, tropic 17.
- Amber lantern: 32x32 texture, 3 elements, 8 x 13 x 8 units. Texture file is animated (`amber_lantern.png.mcmeta`, 32x256 strip = 8 frames of 32x32).
- Eggs (block): 1 to 2 cubes each, 0.44 to 1.06 blocks tall. Each egg has 5 crack-stage textures (`_0` to `_4`). The obsidiceratops egg adds an `emissive.png` (5 colours: orange `ff5500`, `aa5500`).
- Items: 57 of 82 use `item/generated` with one `layer0` texture. Bows use `item/bow` + 3 pulling states. Walls use `wall_inventory`. Armour pieces are plain `item/generated` icons.
- Blockstates (26): simple `""` variants for ores, bricks and eggs. Totems have `facing` (4) x `powered` x `waterlogged`. Lamp has `hanging` x `waterlogged`. Chain has `axis` x `waterlogged` (rotated with `x`/`y` 90).

## 2. Textures

### 2.1 Counts and sizes

| Category | Files (PNG) | Sizes |
|---|---|---|
| `block` | 20 | 16x16 (8), 32x32 (3), 64x64 (8), 32x256 lantern strip (1) |
| `item` | 66 | 16x16 (64), `item/model/chorus_scythe.png` 128x128, `item/model/lushsaur_mace.png` 64x32 |
| `entity` (loose) | 3 | projectiles: 32x32 (2), 16x16 (1) |
| `entity` (inside model files) | 64 | see 2.2 |
| `models/armor` | 12 | all 128x128; 6 sets x 2 layers; layer 1 and layer 2 are byte-identical in every set |
| `gui` | 7 | 256x256 (5 container backgrounds), 16x16 (2) |
| `gui/guidebook` | 93 | 576x320 pages (92), 128x64 (1) |
| `mob_effect` | 4 | 18x18 |
| `emitter` (particle sprites) | 28 | 16x16 up to 256x256; strips such as 160x16 |
| `item/` armour icons | 24 | 16x16; 6 sets x 4 pieces |

There is no sculkraptor armour. There are 6 armour sets (chorusoatl, coralosaur, lushsaur, obsidiceratops, sculksaur, therimoss).
There are no loose entity textures. There are no `.mcmeta` files except the animated lantern.

### 2.2 Creature textures: measured palette numbers

"Colours" = distinct RGB values among non-transparent pixels. "Cover 90%" = how many colours cover 90 percent of pixels. "Filled" = share of the sheet that is not transparent. "Neighbour change" = share of horizontally or vertically adjacent opaque pixel pairs that have different colours (high = noisy, low = flat areas). "Checker" = share of 2x2 blocks in a perfect checkerboard (a dither test). "Edge/inner light" = average lightness of edge pixels divided by inner pixels (below 1 = dark outline).

| Texture | px | Colours | Cover 90% | Filled | Mean lightness (0-255) | Mean saturation | Neighbour change | Checker | Edge/inner light |
|---|---|---|---|---|---|---|---|---|---|
| chorusoatl | 512 | 65 (+8 with alpha) | 13 | 14.5% | 71 | 0.42 | 0.43 | 1.9% | 1.01 |
| chorusoatl_baby | 256 | 11 | 8 | 11.4% | 64 | 0.37 | 0.54 | 2.8% | 1.22 |
| coralosaur | 1024 | 114 | 45 | 12.4% | 116 | 0.46 | 0.52 | 3.1% | 0.92 |
| coralosaur_baby | 256 | 73 | 32 | 32.5% | 143 | 0.44 | 0.62 | 3.6% | 1.0 |
| lushsaur | 512 | 63 | 18 | 18.4% | 103 | 0.40 | 0.49 | 2.3% | 0.92 |
| lushsaur_baby | 256 | 39 | 12 | 17.9% | 111 | 0.36 | 0.57 | 2.8% | 1.05 |
| obsidiceratops | 512 | 78 | 27 | 15.2% | 60 | 0.68 | 0.49 | 1.9% | 0.97 |
| obsidiceratops_baby | 128 | 34 | 16 | 45.4% | 64 | 0.68 | 0.62 | 2.4% | 0.87 |
| sculkraptor | 128 | 28 | 19 | 17.7% | 66 | 0.46 | 0.72 | 2.4% | 1.40 |
| sculkraptor_baby | 64 | 28 | 18 | 25.3% | 74 | 0.44 | 0.77 | 2.5% | 1.31 |
| sculksaur | 512 | 20 | 10 | 16.5% | 49 | 0.59 | 0.30 | 0.7% | 1.57 |
| therimoss | 256 | 84 | 33 | 39.8% | 85 | 0.72 | 0.52 | 2.5% | 1.03 |
| therimoss_baby | 128 | 89 | 34 | 39.1% | 88 | 0.77 | 0.65 | 2.6% | 1.12 |
| archie (NPC) | 64x128 | 41 | 19 | 27.2% | 122 | 0.47 | 0.50 | 0.8% | 1.09 |

What the numbers say:
- Adults use 20 to 114 colours on a 512 or 1024 sheet. Small sheets (64 to 128 px) use 28 to 89. So colour count does not grow with sheet size. Most pixels sit in a small core: 90 percent of pixels use 10 to 45 colours.
- Checkerboard share is 0.7 to 3.6 percent. The images do not use dither patterns. Texture comes from hand-placed single-pixel noise (neighbour change 0.43 to 0.77 means about every second pixel pair differs).
- Edge/inner lightness is about 1.0 for creatures. There are no dark outlines on creature textures. (Sculksaur and sculkraptor are above 1.3 because the edges are the lighter bone-colour parts.)
- Large sheets are mostly empty: only 11 to 18 percent of the 512 sheets are filled (coralosaur 12 percent of 1024). UV islands are packed in the top-left, with the lower part left free for accessory pieces.
- Hue shift in ramps: grouping colours by hue family and comparing the darkest third to the lightest third gives shifts of mostly under 15 degrees (a few families reach 20 to 30). Several ramps shift hue toward cooler tones in shadow (therimoss greens, sculkraptor cyan), others shift warmer (obsidiceratops reds, lushsaur browns). There is no single rule.
- Largest hue families (colours in one 40-degree hue band, so an upper limit of one ramp length): chorusoatl purple 37, coralosaur red 35, obsidiceratops red 35, lushsaur brown 24, therimoss green 24. Typical single shade ramps are 4 to 8 steps (smaller bands: 4 to 12 colours).

### 2.3 Style of the creature textures (from looking at the images and the numbers)

- Chorusoatl (looked at): purple-black scales on body, magenta-pink glowing membrane and chest. Dark purple dominates (`382b3b`, `453047`). Scale pattern is drawn as small rounded plates; wings are bright pink. Not noisy on the dark parts. Glow is drawn in the main texture (no separate glow sheet; 25 semi-transparent pixels).
- Coralosaur (looked at): sand-yellow belly and teal-green back, with red, pink, blue and yellow coral clusters drawn as small separate sprites. Harness and storage pieces (brown leather, grey metal) sit on the right half of the sheet. Most varied palette (114 colours).
- Lushsaur (looked at): stone grey-brown body plates in a brick-like grid with moss in 2 greens and small pink flowers. Plank-brown saddle and rope parts. Moss uses jagged hanging edges.
- Obsidiceratops (looked at): black obsidian plates with violet cracks, bright red-orange lava skin with a round bubble pattern, tan bone horns with purple eyes. High saturation (0.68). Lava is in the main sheet. Three extra sheets of the same layout: `lava_low` and `lava_empty` change the lava colours to dark (hunger state) and `glow` (7 colours, violet) is the emissive layer.
- Sculksaur (looked at): near-black teal (`0d1217` is 34 percent of its pixels), small teal and cream bone parts, tiny star-like highlight dots. Only 20 colours in total. Glow sheet: 9 colours, cyan (`009295`, `05625d`), 1.2 percent filled.
- Sculkraptor (looked at): dark grey and teal, cyan dots, cream bone accents. 28 colours on 128x128. Strong pixel noise (72 percent of neighbours differ).
- Therimoss (looked at): bright jungle greens (3 shades of grass) as shaggy fur with pointed fringe, brown trunk-like legs, a yellow bamboo and a blue eye. Fringes are drawn as zig-zag bottom edges.
- Light direction: not determined by script. By eye, the large flat areas are shaded top-light with darker bottom edges, but no clear single light source is visible on the unwrapped sheets.
- Detail scale: scales, fur tufts and plates are 3 to 6 pixels across. Lines such as vines and frills are 1 pixel wide.

### 2.4 Variants and layers

| Variant | How it is done |
|---|---|
| Baby | Separate model + separate texture, half or quarter size (see 1.2). The baby palette is a reduced copy of the adult palette (chorusoatl_baby only 11 colours). |
| Glow / emissive | Extra PNG, same size and same UV layout as the main texture: obsidiceratops `glow` (7 colours), obsidiceratops_baby `glow` (8), sculksaur `glow` (9), scorching_horn `glow` (9, with 24 semi-transparent pixels), obsidiceratops_egg `emissive` (5). |
| State swap | obsidiceratops `lava_low` and `lava_empty` (same layout, 72 to 73 colours). Egg crack stages `_0` to `_4` (13 to 16 colours each). |
| Tier colours | Therimoss claws: 5 textures (copper, iron, gold, diamond, netherite), 20 to 21 colours each, same shapes. The 256x256 `claw_*` layers on the therimoss model have 7 colours each and fill only 0.3 percent of the sheet. |
| Saddle / harness | Drawn as part of the main sheet (separate bones), not a separate texture. |
| Male/female, colour morphs | None found. There is one texture per creature stage. |
| Armoured | None on creatures. Armour is a player item (see 2.6). |

### 2.5 Items and blocks

Items (64 sprites, 16x16):
- Colours per sprite: median 14, range 4 to 32. Armour icons use 6 to 24 colours.
- The icons have a dark rim. The average lightness of edge pixels is 0.57 of the inner pixels (median across 63 sprites; range 0.23 to 1.55). This matches the vanilla item look of a darker outline.
- Armour pieces use each creature's palette (purple chorusoatl, teal coralosaur, grey-brown lushsaur, red-black obsidiceratops, dark teal sculksaur, green therimoss). From the sheet: icons are bulky, show the creature's material, and the shapes follow the vanilla armour silhouettes.
- Spawn eggs are not the vanilla two-tone egg template. They are drawn as a round egg with creature colours (looked at).
- The 5 theri claw icons are the same drawing with 24 colours each and a recoloured part.

Blocks (20 PNG):
- 16x16 cube textures have 9 to 15 colours (amber bricks 11, polished 12, ore 15, raw 9, carved 13). Edge/inner lightness is about 1.0, so there is no dark outline, like vanilla blocks.
- Amber blocks use one red-orange family (`850b33` dark to `e63c28` light; mean saturation 0.82 to 0.84) in 8 to 12 steps. Neighbour change 0.62.
- Amber ore has a dark base `1b142b` and `271e3d` (deepslate-like) with amber veins (15 colours).
- Totem textures are 64x64 with 11 to 13 colours each, mostly the same amber red, 17 to 41 percent filled.
- Egg textures: 16x16 (sculkraptor), 32x32 (chorusoatl, obsidiceratops, therimoss), 64x64 (lushsaur). 11 to 16 colours each.

### 2.6 GUI, effects, particles

- Container GUIs are 256x256 with the vanilla grey panel look (looked at): 5 backgrounds.
- Guidebook pages are 576x320 with a parchment look (looked at): tan paper, brown text `#573d19`, polaroid frames, tape and paper clips. Each creature has `infos` (3), `images` (1 to 2), `markers` (2), `popups` (1 to 4) and a `background`.
- Effect icons are 18x18: dazed (51 colours), fall_negation (12), hunger_reduction (7), tracked (21).
- Particle sprites (28): white/grey shapes tinted by the particle files (rings, smoke, wind, slashes, stars, bubbles); `light_2_glow` has a texture set file.

## 3. Sounds

### 3.1 Format (measured with ffprobe)

- 172 of 173 files: Ogg Vorbis, mono, 32 000 Hz. Bit rates seen: 42, 86 and 190 kbit/s. Total size 3.07 MB.
- One file (`mob/lushsaur/step1.ogg`) cannot be opened by ffprobe ("End of file"). Read by hand: mono, 32 000 Hz, 15 360 samples = 0.48 s.
- `sounds.json` has 141 events. 117 have a subtitle (`subtitles.ec_ad.<event>`). 0 events set `pitch`, `attenuation_distance`, `stream` or `weight`. One sound sets `volume`: `mob.sculksaur.death` = 4.0 (volume above 1 makes it audible farther).
- 25 events have no file of their own and reuse vanilla events (`"type":"event"`): all 6 armour equips (chain or leather), armour teleport (enderman), egg sounds (turtle egg lay, crack, break, hatch, pickup), `mob.dino.equip` (horse armour), lushsaur shear (sheep) and stomp explosion (generic explode), obsidiceratops feed/harvest lava (cow milk) and egg scorch (fire charge), sculkraptor/sculksaur tendril clicks (warden), sculksaur wart pop (slime break), therimoss block land/throw (gravel break), lushsaur mace attack (player sweep).
- 3 files are in the jar but not named in `sounds.json`: `sculkraptor/run.ogg`, `sculkraptor/walk.ogg` (unused), `sculksaur/death.ogg` (used through the volume entry).
- Archie's 24 voice lines (3.3 to 6.9 s each) have no subtitles; the text is in the lang file as speech lines.

Length statistics by event type (all creatures): hurt 0.33 to 1.32 s (median 0.65); idle 0.88 to 4.57 s (median 2.5); step 0.29 to 0.79 s (median 0.4); death 1.38 to 6.55 s (median 2.6).

### 3.2 Sound events per creature (variants / length in seconds)

| Creature | Files | Total s | Events (variants, length s) |
|---|---|---|---|
| chorusoatl | 28 | 45.8 | idle 3 (1.0-2.5), hurt 3 (0.33-0.49), death_ground 1 (1.88), death_air 1 (3.5), death_air_ground 1 (1.38), death_falling 1 (2.0), bite 1 (1.51), scream 1 (5.06), spit 1 (1.25), stomp 1 (1.94), step_heavy 2 (0.31), step_light 2 (0.36), flap_up 2 (0.6), flap_down 2 (0.6), glide 2 (4.5), land 1 (0.94), up 1 (1.73), tame 2 (2.3 and 3.4) |
| coralosaur | 11 | 39.6 | idle 3 (3.6-4.6), hurt 3 (1.1-1.3), death 1 (2.61), bite 1 (2.61), bury 1 (5.21), sleep 1 (2.61), wake 1 (10.42) |
| lushsaur | 23 | 44.3 | idle 5 (0.94-3.82), hurt 3 (1.32), death 1 (2.69), attack1-4 (0.53, 0.7, 1.25, 1.32), run_attack 1 (1.06), roar 1 (2.06), down 1 (2.62), up 1 (2.47), rest 1 (4.06), eat 1 (4.06), ear_ringing 1 (6.05), step 4 (0.48-0.65) |
| obsidiceratops | 22 | 47.2 | idle 4 (2.7-3.05), hurt 3 (0.6-0.65), death 1 (2.78), agro 1 (3.36), attack 2 (1.7), charge_agro 1 (0.86), charge_attack 1 (1.01), drink 2 (2.88 and 7.06), eat 1 (7.18), run 1 (1.01), walk 1 (2.23), step 4 (0.43-0.6) |
| sculkraptor | 20 | 22.8 | idle 3 (0.88-1.85), hurt 3 (0.37-0.48), death 1 (1.78), bite_attack 1 (1.07), ranged_attack 2 (1.83, 0.62), scream 1 (2.0), sculk_projectile 1 (0.74), sculk_tracker 2 (2.06), sniff 1 (2.98), step 3 (0.29-0.34); `tendril_clicks` and `nest.egg` reuse vanilla |
| sculksaur | 17 | 47.0 | idle 3 (1.04-3.53), hurt 2 (0.65, 0.82), death 1 (volume 4.0), attack 1 (1.39), charge_bite 1 (1.39), tail_attack 1 (2.18), roar 1 (5.57), sniff 1 (6.96), spawn 1 (5.22), explosion 1 (7.63), step 4 (0.53-0.79) |
| therimoss | 20 | 36.4 | idle 4 (1.27-4.0), hurt 2 (1.27), death 1 (2.63), beak 1 (3.42), melee 1 (2.63), throw 1 (2.56), eat 1 (5.36), fall 1 (0.99), land 1 (1.48), land_bigger 1 (1.45), climb_up 1 (0.75), climb_down 1 (0.75), step 4 (0.3-0.36) |
| archie | 24 | 108.9 | talk lines 1.6-6.9 s |
| items | 7 | 12.9 | chorus_scythe attack 2 (1.39, 1.38), spin (0.83); lushsaur_mace spin (1.63); scorching_horn (3.12); therimoss_claws attack (1.32); armor explosion (3.24) |

Patterns for a sound set: every creature has idle (3 to 5 variants), hurt (2 to 3), death (1), step (3 to 4 for walkers). Special events are 1 file. Hurt sounds are short (0.3 to 1.3 s). Footsteps are 0.3 to 0.8 s. Roars and screams are 2 to 5.6 s.

## 4. Blocks and items: what each is for

Names from `lang/en_us.json`.

Blocks (26 blockstates)
- Amber family (9 blocks): Amber Ore (needs stone tool; drops 2-3 Amber, Fortune works, Silk Touch gives ore), Raw Amber (storage block, beacon base), Polished Amber, Amber Bricks, Cracked Amber Bricks, Carved Amber (chiseled), slab/stairs/wall for polished and bricks, Amber Chain, Amber Lamp (needs glowstone dust; hanging or standing, waterloggable).
- 7 Totems: Tidal, Soaring, Lush, Burning, Tropic, Echo, Fearful. They are trophies for a mastered creature. They cannot be placed until all stamps of that creature are collected (`message.totem.cant_place`). Each has a fuel item tag (see 5.1).
- 5 Egg blocks: Chorusoatl, Lushsaur, Obsidiceratops, Sculkraptor, Therimoss. No Coralosaur egg (it breeds directly to a baby).

Items
- Material drops: Amber, Chorus Fossil, Coral Rib, Lush Core, Mossy Claw, Obsidian Horn, Raptor Talon, Sculk Toxin.
- Weapons and tools: Chorus Scythe (6-block spin, 150 percent damage, launches), Lush Mace (3-block spin, 150 percent, knockback), Rib Bow (arrows travel freely underwater), Sculk Bow + Sculk Tipped Arrow (marks targets for sculk mobs), Theri Claws in 5 tiers (copper, iron, gold, diamond, netherite; wall slide), Scorching Horn (summons tamed creatures; opens a pet list GUI with search and teleport).
- Armour: 6 sets x 4 pieces. Set bonuses (lang): Chorusoatl = teleport up to 45 blocks + slow falling; Coralosaur = summon Guardians in water + oceanic adaptation; Lushsaur = camouflage while sneaking (50 percent moving, 100 percent still) + resistance; Obsidiceratops = lava walking + fire immunity; Sculksaur = silences movement noise + Sculksaur explosion (blind, confuse, knockback); Therimoss = less hunger + speed burst.
- Food: Coral Stew (taming food, soup tag).
- Others: Archie's Guidebook; the Obsidian Horn can be tooted to stun Obsidiceratops.
- Spawn eggs: 7 items (chorusoatl, coralosaur, lushsaur, obsidiceratops, sculkraptor, sculksaur, therimoss).
- Effects: Dazed, Fall Negation, Hunger Reduction, Tracked.
- Damage type: `ec_ad:pus_arrow` (Sculk Tipped Arrow; extra damage to Sculksaur via tag; message "was obliterated by").

## 5. Data-driven gameplay (`data/`)

### 5.1 Recipes (61 normal + 39 Archie trades)

Crafting
- Amber: 4 Amber from a Raw Amber block (shapeless). 2x2 Amber makes Raw Amber. 2x2 Raw Amber makes 4 Polished Amber. 2x2 Polished makes 4 Amber Bricks. Bricks can be smelted to Cracked Bricks. Slabs (6), stairs (4), walls (6). Two brick slabs make Carved Amber. Stonecutter routes exist.
- Amber Chain: Amber between 2 iron nuggets. Amber Lamp: 4 Amber + glowstone dust.
- Guidebook: book + cobblestone + kelp (or buy from Archie for 1 book).
- Armour: the usual vanilla shapes, with 5 / 8 / 7 / 4 of the creature drop: Chorus Fossil, Coral Rib, Lush Core, Obsidian Horn, Sculk Toxin, Mossy Claw.
- Weapons: Chorus Scythe = 2 Chorus Fossil + 2 gold ingot. Lush Mace = Lush Core + 2 dripstone block. Rib Bow = 2 Raptor Talon + 3 Coral Rib + string. Sculk Bow = 2 Sculk Toxin + Obsidian Horn + 3 blaze rod. Scorching Horn = Obsidian Horn x2 + gold ingot. Sculk Tipped Arrow x4 = Sculk Toxin + stick + feather. Theri Claws = 2 Mossy Claw + 2 Coral Rib + metal + leather. Netherite Theri Claws = smithing (diamond claws + netherite ingot + upgrade template).
- Coral Stew: tube coral + fire coral + bubble coral + bowl.
- Totems: 7 Amber + 1 fuel item, shape ring with a hole at the bottom. Fuel by totem: Tidal = Coral Rib, Soaring = Chorus Fossil, Lush = Lush Core, Burning = Obsidian Horn, Tropic = Mossy Claw, Echo = Raptor Talon, Fearful = Sculk Toxin. The recipes are also unlocked as the reward of each Master advancement.

Archie trades (recipe type `ec_ad:archie_trade`; each has `requirement` = an advancement the player must have)
- Always: Spyglass 4-6 emerald, Compass 4-6, Map 2, Guidebook (1 book).
- Sell Amber: 1 Amber for 3-4 emerald (16 uses).
- After "spot" a creature: food and materials for 4 emerald: Coral Stew, Glow Berries x3, Magma Block x3, Melon x4, Chorus Fruit.
- After "kill" a creature: buy its drop for 12-24 emerald (Chorus Fossil, Coral Rib, Lush Core, Obsidian Horn, Mossy Claw, Raptor Talon); sell it for 6-12 emerald; swap it for vanilla items (Chorus Fossil to 3 Chorus Fruit, Mossy Claw to 3 cocoa, Lush Core to 3 glow ink, Obsidian Horn to 4 obsidian, Coral Rib to 4 coral blocks, Raptor Talon to Echo Shard); trade an egg for 2-4 drops (unlimited uses).
- After "tame" a creature: buy its egg for 32 emerald (unlimited uses).
- After "spot Sculksaur": craft Sculk Tipped Arrow by Arrow + Sculk Toxin (3 uses).
- Trades give 5 xp each.

### 5.2 Loot tables

Entities (8)
| Creature | Drops |
|---|---|
| Chorusoatl | Chorus Fossil 1-3 (+0-1 per Looting level) |
| Coralosaur | Coral Rib 1-3 (+0-1 Looting) |
| Lushsaur | Lush Core 1-3 (+0-1 Looting) |
| Obsidiceratops | Obsidian Horn 1-3 (+0-1 Looting) |
| Sculkraptor | Raptor Talon 1-3 (+0-1 Looting) |
| Therimoss | Mossy Claw 1-3 (+0-1 Looting) |
| Sculksaur | Sculk Toxin 5-6; Echo Shard 2-3; Netherite Scrap 1-2 (2 rolls); Diamond 3-4 (2 rolls); Gold Ingot 5-9 (2 rolls); enchanted Book; Experience Bottle 20-32; Sculk Bow (enchanted); and single items: Disc Fragment 5, Ender Pearl, Saddle, Name Tag, plus one empty entry (the file does not show the weights I could verify) |
| Archie | empty |

Blocks (26): amber ore (see above); all other blocks drop themselves.

### 5.3 Advancements (full tree)

28 advancements in `data/ec_ad/advancement` (+ 61 recipe-unlock advancements). Tree: root, then 7 creatures, each a chain spot > kill > tame > master (sculksaur has no tame step).

| Order | Id | Title | Description | Parent | Reward |
|---|---|---|---|---|---|
| 1 | root | Archie's Dinosaurs | Meet Archie | none (trigger: spot Archie) | none |
| 2 | spot_lushsaur | Spot a Lushsaur | Locate a Lushsaur in the Lush Caves biome. | root | 100 xp |
| 3 | kill_lushsaur | Defeat a Lushsaur | Best a Lushsaur in combat! | spot | 100 xp |
| 4 | tame_lushsaur | Tame a Lushsaur | Make a Lushsaur trust you enough to be tamed. | kill | 100 xp |
| 5 | master_lushsaur | Lushsaur Master | Discover, defeat, tame, and craft gear to master the Lushsaur! | tame | Lush Totem recipe |
| 2 | spot_therimoss | Spot a Therimoss | Locate a Therimoss in a Jungle biome. | root | 100 xp |
| 3-5 | kill_/tame_/master_therimoss | Defeat / Tame a Therimoss; Therimoss Master | same pattern | chain | master: Tropic Totem |
| 2 | spot_coralosaur | Spot a Coralosaur | Locate a Coralosaur in the Warm Ocean biome. | root | 100 xp |
| 3-5 | kill_/tame_/master_coralosaur | ... | same pattern | chain | master: Tidal Totem |
| 2 | spot_obsidiceratops | Spot an Obsidiceratops | Locate an Obsidiceratops in a Crimson Forest biome. | root | 100 xp |
| 3-5 | kill_/tame_/master_obsidiceratops | ... | same pattern | chain | master: Burning Totem |
| 2 | spot_sculkraptor | Spot a Sculkraptor | Locate a Sculkraptor in the Deep Dark biome. | root | 100 xp |
| 3-5 | kill_/tame_/master_sculkraptor | ... | master needs: spot, kill, tame and craft the Sculk Bow | chain | master: Echo Totem |
| 2 | spot_sculksaur | Spot a Sculksaur | Locate a Sculksaur in an Ancient City. | root | 100 xp |
| 3 | kill_sculksaur | Defeat a Sculksaur | Best a Sculksaur in combat! | spot | 100 xp |
| 4 | master_sculksaur | Sculksaur Master | Discover, defeat, and craft gear to master the Sculksaur! (no tame) | kill | Fearful Totem recipe |
| 2 | spot_chorusoatl | Spot a Chorusoatl | Locate a Chorusoatl in The End. | root | 100 xp |
| 3-5 | kill_/tame_/master_chorusoatl | ... | same pattern | chain | master: Soaring Totem |

Frames: all "task" except the 7 Master ones ("challenge"). Master needs: spot + kill + tame (not Sculksaur) + craft all 4 armour pieces (or the Sculk Bow for Sculkraptor). Icons: spawn egg (spot), drop item (kill), egg or stew (tame), armour helmet with attribute data (master).

### 5.4 Tags

- Biome tags (creature homes): Lushsaur = `lush_caves`; Coralosaur = `warm_ocean`; Obsidiceratops = `crimson_forest`, `soul_sand_valley`; Sculkraptor = `deep_dark`; Therimoss = `#is_jungle`; Chorusoatl = `end_barrens`, `end_highlands`, `end_midlands`, `small_end_islands`; Archie = union of all of these; amber fossil = desert ruined-portal biomes + badlands; craters = whole Overworld.
- Spawn blocks: Lushsaur on moss carpet, moss block, clay; Therimoss on grass block, podzol; Obsidiceratops on crimson nylium, netherrack; Chorusoatl on end stone; Sculkraptor on sculk.
- Egg hatch blocks: Lushsaur = grass, moss; Therimoss = grass; Obsidiceratops = crimson nylium, netherrack, magma; Chorusoatl = end stone (+ chorus plants nearby; preferred dimension: the End).
- Food tags: Chorusoatl = chorus fruit; Coralosaur = coral stew; Lushsaur = glow berries; Obsidiceratops = magma block; Therimoss = 14 foods (melon, pumpkin, cake, bamboo, bamboo block, apple, sweet berries, mushrooms ...).
- Behaviour: Lushsaur breaks vegetation (leaves, moss, bamboo, azalea) but not obsidian or wither-immune blocks; Therimoss protects logs and bamboo; wild Obsidiceratops breaks wart blocks and leaves; Coralosaur turns toward 7 fish-type entities; `dino_resists_damage_from` = warden, iron golem.
- Entity tags: `dinosaur` (7), `sculk` (warden + sculkraptor + sculksaur); Sculksaur is also tagged a boss (`c:bosses`).
- Item tags: two_handed (scythe, mace, claws), claw (5 tiers); armour, enchantment and tool tags so vanilla enchants (sharpness, fire aspect, mace enchants, bow enchants, unbreaking, vanishing) work.
- Game events (vibrations): `pus_arrow_aggro` 8, `sculkraptor_nest_aggro` 15, `sculksaur_armor_distraction` 4, `tracker_aggro` 8 (NeoForge data map `vibration_frequencies`). Wild Sculkraptors and Sculksaurs listen to the same events as the Warden.

### 5.5 Structures and worldgen

7 structure sets, all random-spread, using a custom structure type `ec_ad:custom_template` with NBT templates.

| Structure | Where | Spacing / separation (chunks) | Template size (blocks) | Notes |
|---|---|---|---|---|
| Lushsaur (sleeping creature) | Lush Caves, underground | 6 / 5 | 3x3x5 (adult), 5x3x5 (kid, weight 1 of 10) | 9:1 adult to kid |
| Therimoss | Jungle, land surface | 7 / 6 | 5x7x5 | |
| Obsidiceratops | Crimson Forest, Soul Sand Valley, Nether | 4 / 2 | 7x5x7 | most frequent |
| Coralosaur nest | Warm Ocean, buried 42 deep | 7 / 5 | 55x50x50 (65 410 blocks, 42 block types); plus 2 "break" templates 21x10x16 | the buried creature with coral |
| Amber fossil (ribcage) | desert ruined-portal biomes and badlands, ocean floor / surface | 18 / 9 | 5 variants, 8-13 x 3-6 x 6-10 | |
| Crater | Overworld, top layer | 24 / 12 | 5 variants 8x5x8 | scorched craters where amber fell |
| Big crater | Overworld | 36 / 18 | 5 variants 13x6x13 | stays 2 chunks from small craters |

No separate creature spawn-rule files exist in `data/`. Spawns of Sculkraptor, Sculksaur (after Warden), Chorusoatl and Archie come from code and the biome tags.

### 5.6 Other

- Damage type `ec_ad:pus_arrow` (scaling when caused by a non-player living entity).
- AlexsCaves compat: `data/alexscaves/tags/entity_types/resists_tremorsaurus_roar.json` makes the mod's creatures (and Archie) resist the Tremorsaurus roar.

## 6. Guidebook content (`guidebook/en_us.xml`)

14 languages; English summarised. Pages per creature: info (type, biome, drops, abilities), taming/breeding, crafting.

| Entry | Diet / type | Biome | Drop | Abilities (from guidebook) | Taming | Breeding / hatching |
|---|---|---|---|---|---|---|
| Introduction | | | | Hover white-outlined items; Esc closes. Lore: amber fell from the sky, craters and ancient bones mark where; Archie pays for amber; mastering a creature lets you cast a Totem in amber. | | |
| Lushsaur | Herbivore | Lush Caves, Dripstone Caves | Lush Core | Invisible when resting (off when tamed); tail stomp; charge; deflects projectiles; headbutt (dazes, breaks terrain); tail swing; can be saddled and ridden through caves | Keep offering Glow Berries; will not respond while camouflaged or avoiding danger | Glow Berries on two tamed adults; egg on grass or moss; nearby adults shorten hatching; Berries speed growth; adult sheds a Lush Core that regrows |
| Therimoss | Herbivore | Jungle | Mossy Claw | Leaps into treetops; climbs trees and breaks foliage; heavy impact that buries; triple claw swipe; throws a dirt block; hates deforestation; exploration mount | Build a 4x4 food pyramid (20 blocks; melon, pumpkin, cake, bamboo block, azalea leaves, mushroom block); then feed Bamboo, chance per try | Bamboo on two tamed adults; egg hatches easily; food speeds growth |
| Coralosaur | Carnivore | Warm Ocean | Coral Rib | Bubble stream refills air; retreats and buries; saddle lets boats be leashed; storage grows by adding chests; wide-arc bite; commands nearby sea life | Find its buried head via the bubble trail; keep offering Coral Stew | Any coral or Coral Stew on two tamed adults; baby grows underwater; fish or stew speeds growth; shears remove the saddle |
| Obsidiceratops | Herbivore | Soul Sand Valley, Crimson Forest | Obsidian Horn | Seeks lava to refill; stores up to 15 buckets of lava; one chest of storage; headbutt; tail whip (knockback); a blown Obsidian Horn stuns it; calm when full of lava, dangerous when low | 14-25 Magma Blocks while it is calm and its lava level stays high | Magma Blocks on two tamed adults; egg burns on contact; must stay near lava or it breaks |
| Sculkraptor | Carnivore | Deep Dark | Raptor Talon | Fights only in groups; finds targets by vibration; ranged poison projectile; pack scream knocks back and dazes; marks targets for other Deep Dark mobs | Cannot be tamed in the wild: defeat the nest guards, take the one viable egg, keep it dark | Egg hatches as a tamed baby; monster drops (rotten flesh, spider eye, bone) speed growth; Raptor Talon rallies the pack (30 s cooldown); Sculk Bow arrows mark targets |
| Chorusoatl | Herbivore | End Islands | Chorus Fossil | Flock attacks together; screech knocks back; saddle allows flight; bite; ranged energy spit | Separate one from the flock with Chorus Fruit; it may reject you and fly off | Chorus Fruit on two tamed adults; fragile egg breaks if handled too often; needs darkness, End Stone below, Chorus Plants near |
| Sculksaur | Carnivore | Deep Dark (Ancient City) | Sculk Toxin | Spawns after a Warden emerges; big damage boost; hunts by sound, vibration and smell; bite; tail whip; sonic roar; extra hostile to the Warden; cannot be tamed or bred | Not tameable | Shoot the warts on its side with arrows to drop Sculk Toxin |

Gear entries per creature: item recipes shown and the set bonus (Chorus Scythe spin 20 s cooldown; Chorusoatl teleport 15 s; Scorching Horn summon 5 s; Coralosaur Marine Command 4 s; Obsidiceratops lava dive; Sculksaur roar 30 s and 5 s poison on hits).

## 6b. Player journey (from advancements, recipes, trades, guidebook)

1. Craft the guidebook (book + cobblestone + kelp) or find Archie. Archie spawns in any creature biome, is an NPC you can ask about each creature, and he trades. The root advancement fires when you spot him.
2. Mine Amber Ore, sell Amber to Archie (3-4 emerald each), buy a Spyglass, Compass and Map. Amber also makes building blocks and the lamp.
3. Pick a creature and travel to its biome: Lush Caves / Jungle (Overworld, early) > Warm Ocean (needs breathing help) > Deep Dark > Crimson Forest / Soul Sand Valley (Nether) > The End outer islands (after the Ender Dragon). Archie gives directions in dialogue.
4. Spot it (100 xp). Archie then sells its food for 4 emerald.
5. Defeat it (100 xp). Its drop unlocks drop trades with Archie. Drops make armour and weapons.
6. Tame it (100 xp; Sculksaur cannot be tamed). Taming has a different puzzle per creature (berries, food pyramid, coral stew, magma blocks, nest egg, chorus fruit). Tamed creatures can be bred, ridden (saddle), and bought as eggs from Archie (32 emerald).
7. Craft the 4-piece armour (and weapon). Each set has a bonus and an ability key.
8. All steps done = the Master advancement (challenge). It unlocks the creature's Totem recipe (7 Amber + 1 creature fuel item). Totems need all stamps of that creature before they can be placed.
9. Seven masters = seven totems. Sculksaur is the "boss" with the best loot (Sculk Bow, netherite scrap, diamonds, echo shards).

## 7. Art reference sheet

One line per rule or measured number. Tag in brackets is the source.

Scale and density
- 16 geometry units = 1 block; texture density is 1 texel per unit = 16 px per block, on every creature, baby and attachable model. [models/*.astemirmodel, metrics script, median 1.0]
- Large predator or herd animal, 8 to 12 blocks long: 512x512 texture, 40 to 100 cubes, 30 to 45 bones. [chorusoatl, sculksaur, lushsaur, obsidiceratops; 1.2]
- Colossus, 20 blocks long: 1024x1024 texture, 169 cubes, 81 bones (69 flat plane cubes). [coralosaur]
- Mid-size biped, 7 blocks long and 6 high: 256x256, 89 cubes, 38 bones. [therimoss]
- Small raptor, 3 blocks long: 128x128, 29 cubes, 27 bones. [sculkraptor]
- Baby = about 0.43 to 0.64 of adult length, texture half or quarter of the adult, own model with 20 to 93 percent of the adult bone count (coral 16 of 81, obsidiceratops 25 of 44, lush 23 of 30, chorus 33 of 40). [baby models vs adult models]
- Bbox heights: coralosaur 8.9, chorusoatl 8.7 (wings up), sculksaur 6.5, therimoss 6.0, obsidiceratops 4.6, lushsaur 4.0, sculkraptor 2.05, Archie 2.06. [1.2]

Model structure
- Hierarchy starts `Model$Root` > `root` > `body`; head, tail and legs are children of body or root. [all entity models]
- Tail: 2 bones for most; 3 for coralosaur and the quadruped babies (lush, coral). [1.3]
- Neck: 1 to 3 bones; none when the head sits on the body (coralosaur, obsidiceratops, lushsaur baby). [1.3]
- Jaw: 1 bone for most creatures; sculksaur uses 3 (jaw1, jaw2, lowerteeth). [1.3]
- Legs: 3 bones for bipeds (leg > sub_leg > foot; chorusoatl leg > kee > foot); 1 bone for lushsaur and coralosaur quadrupeds; 2 for obsidiceratops (leg + ik). [1.3]
- A separate bone subtree for each accessory (saddle, harness, chest slots) so they can be hidden. [chorusoatl, lushsaur, coralosaur, therimoss]
- Typical cube size: median longest side 4 to 16 units. Whole-number sizes 87 percent of the time. [1.2]
- Use flat plane cubes (one zero side) for fins, leaves, frills, tendrils: 12 to 41 percent of cubes in adults (lushsaur 12, chorusoatl 24, therimoss 30, sculksaur 37, coralosaur 41). [planes column]
- Inflate: 0.5 for layers over a body (moss, saddle, hair), 0.01 to 0.02 to stop z-fighting, 0.1 for slight shells. Only 110 cubes in the whole mod use it. [inflate count]
- Every face has its own UV. 34 to 76 percent of cubes follow the standard box layout (lushsaur 76, chorusoatl 67, sculkraptor 55, therimoss 52, sculksaur 38, coralosaur 36, obsidiceratops 34); the rest are custom or mirrored. [UV columns]
- Locators (named points) mark head, jaw, bite, passenger, land, ground and particle spots: 1 to 23 per creature. [1.4]
- Each creature has 8 to 20 baked-in animation clips (idle, walk, attack, death plus extras). [clips column]

Texture style
- Creature sheet colour count: 20 to 114 distinct colours; 90 percent of pixels use only 10 to 45. [2.2]
- Sheets are only 11 to 18 percent filled for big adults; the rest is empty. [2.2]
- No dithering (checker share 0.7 to 3.6 percent) and no dark outline on creature textures (edge/inner lightness about 1.0). Texture is single-pixel noise (neighbour change 0.43 to 0.77). [2.2, style script]
- Light areas and dark areas are separated by 4 to 8 steps per hue ramp; hue shift between dark and light end is mostly under 15 degrees. [2.2]
- Dark creatures (sculksaur, sculkraptor, chorusoatl, obsidiceratops): mean lightness 49 to 71 of 255; bright ones (coralosaur 116, baby coralosaur 143). [2.2]
- Very saturated palettes for fantasy creatures: obsidiceratops 0.68, therimoss 0.72; muted for lushsaur 0.40, chorusoatl 0.42. [2.2]
- Glow layer = separate PNG with the same size and layout as the main texture, 7 to 9 colours, under 2 percent filled (obsidiceratops, sculksaur). [2.4]
- State change (lava low/empty) = a full copy of the main sheet with recoloured parts. [obsidiceratops lava_low, lava_empty]
- Baby texture is a re-drawn smaller sheet with a reduced or similar palette; NPC Archie uses a 64x128 player-like sheet with 41 colours. [2.2]
- Weapon and tier variants (5 claws) use the same shapes with recoloured metal parts, 20 to 21 colours each. [therimoss_claws]
- Egg textures: 5 crack stages from one base, 11 to 16 colours, same sprite changing a few pixels per stage. [block eggs]

Items and blocks
- Item sprite: 16x16, median 14 colours (range 4-32), dark rim (edge lightness 0.57 of inside). [2.5]
- Armour icons use 6 to 24 colours in the creature palette. [2.5]
- Block cube: 16x16, 9 to 15 colours, no outline, one hue family of 8 to 12 steps. [2.5]
- Totem block texture: 64x64 with 11 to 13 colours and 4 to 17 cubes in the JSON model. [totem models]
- Armour worn texture: 128x128, 19 to 59 colours; layer 1 and layer 2 files are identical. [textures/models/armor]
- Guidebook page: 576x320 parchment style; GUI container backgrounds: 256x256 vanilla grey. [2.1]

Sound
- Format for all mob sounds: OGG Vorbis, mono, 32 kHz. [3.1]
- Per creature: idle 3-5 variants (1-4.5 s), hurt 2-3 variants (0.3-1.3 s), death 1 file (1.4-6.5 s), steps 3-4 variants (0.3-0.8 s). [3.2]
- Attack and special calls 1 variant each; roars and screams 2-5.6 s. [3.2]
- A creature has 17 to 28 files and 23 to 47 seconds in total; small raptor 20 files and 23 s. [3.2]
- Reuse vanilla sound events for generic actions (egg events, armour equip, tendril clicks). [sounds.json]
- Almost every event has a subtitle (117 of 141); sounds.json sets no pitch and no attenuation. [sounds.json]

## 8. Could not determine / notes

- Render scale in code (so real in-game size may differ from the bbox here).
- Light direction on the textures (no single direction visible from the unwrapped sheets).
- The `texture` key on 117 faces (empty in the models sampled).
- `step1.ogg` of the lushsaur does not open in ffprobe (header read by hand: 0.48 s, mono, 32 kHz).
- Counts in the brief (152 model files, 291 textures, 188 sounds) differ from disk (147, 233 + 64 embedded, 173). Possible cause: the brief counted per language or included embedded data.
