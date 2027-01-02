# Feature specs

Mirror of the shared page sub-tab "Feature specs" under "Beta and Release 1 project plan". Back to the [roadmap](../project-plan.md).

This page gives each feature in player terms: how it plays, what it looks and sounds like, its numbers, and what is still open. Art status lives only in the Art list.

## How to read this page

- **Cloning parity.** Cloning is 1:1 with the 2022 Cloning Guide video (https://youtu.be/W9cMQUB4EdM). Where the spec (`_Cloning Process.docx`) or a lead decision differs, the spec or the decision wins. Each machine feature lists its differences from the video.
- **Machine looks.** The video sets behaviour only: the flow, the timings, the screen contents and what each machine does. The look of each machine comes from the current models and textures (`geo/block/*.geo.json`, `textures/block/*.png`, `textures/gui/*.png`).
  - Each animation drives a bone that the current model has. If a part is missing, the spec adapts the animation to existing parts or lists an open question for the artist.
  - If the cubes exist but share a bone, a developer moves them into a bone of their own, with no art change.
  - A screen follows the video for its contents (slots, gauges, tabs, buttons, tooltips) and the current GUI texture for its art.
- **Motion.** Machine motion runs in code on game time, never on the frame rate. Every player sees the same motion.
- **Units.** 20 ticks = 1 second. 1 px = 1/16 block.
- **Not set and proposals.** "Not set" means that no source gives the value. "(proposal, lead decides)" marks a value that this page suggests. Neither is a requirement until the lead confirms it.
- **Art needed** names the things in the Art list. Only the Art list gives art status.
- **Today in the code** describes the current code only. Code never proves that a requirement is met.

## M1. Fossil to egg

M1 gives a survival player the whole lab chain: find fossils and amber, extract and edit DNA, synthesise an embryo, print and incubate an egg, and hatch a baby. All four machines are complete, with building, screens, upgrades, power, animations, sounds, recipes and art.

### F1.1 Fossils and amber

Fossil ore and amber hide in the right rock at the right depth, and each find carries a species, a quality and a DNA label.

#### At a glance

- **Learn where to dig.** Each species lies in its own biome groups and depth band. Deserts and badlands hold the most ore. Below y 35 the player finds only the Dilophosaurus.
- **See before you break.** The ore shows the bone piece and its quality before the player breaks it. Each of the four qualities has its own look.
- **Fossils per break:** one, and Fortune adds extra fossils by the vanilla ore formula (as diamond ore). Fortune can also raise the quality by one tier; all fossils of one break share one quality. Silk Touch drops the ore block.
- **Amber hides its species.** The amber item and its tube show "Unknown species". The species shows only when the Sequencer sequences the tube.
- **Fossil pouch.** The pouch collects fossils and amber by itself as the player mines. The player also puts them in through the pouch screen, or with a click on the pouch as on a bundle. A right click on the pouch takes one stack out.

#### Differences from the 2022 video

- Terracotta is not a host stone in Beta. Deepslate is. The video names stone, sandstone and terracotta.
- Amber is in Beta. The video shows no amber.
- Quality tiers, DNA labels and the pouch are new. The video fossil has a name only.

#### Fossil ore

- Fossil ore generates in stone, sandstone and deepslate.
- Three forms in M1: single ore, small cluster, skeleton cluster. The digsite deposit comes with the digsites (F4.1).
- Veins per chunk and blocks per vein: single ore 1.03545 and 1, small cluster 0.51415 and 4, skeleton cluster 0.25675 and 15, amber 0.42 and 3. These are config values, tuned in the M1 playtests (D541, D1204).
- A vein try picks a time period first, by period rarity, then one species of that period with equal chance, then a height in that species' band (D542). New species change the shares.
- Each try is a vein of its own species, so the fossils per chunk rise with the period-first pick: a default world about 2.5 → 5.8 fossil blocks per chunk (D557). The lead sets the target after the count. A vein takes the biome group of its own height.
- One cluster holds one species. A skeleton cluster holds the bones of one animal.
- A skeleton cluster holds a piece above the card's "quantity max" in about 1 of 20 clusters.
- The ore shows the bone piece and its quality as an overlay, before the player mines it.
- **Overlay look:** it takes the host stone tint at a random strength of 0 to 90%. It has one of four opacity levels (25, 43, 72 or 100%) and a random rotation per block.

#### Fossil blocks per species

- Code makes each fossil block: the host stone with the fossil overlay on top.
- All seven Beta species have fossil blocks.
- A species has a block for a piece only when the sprite of that piece exists, in this repo or in the assets repo `Dumb-Code/ProjectNublar-Assets`. Each new sprite adds its block.
- In a vein, each block rolls its own piece. If the vein's species has no block for that piece, the game skips that block, and the stone stays.
- A vein never needs every piece. A vein never takes another species.
- In Beta every piece of a species' fossil set has a block, so no Beta vein has a gap.

| Species | Body plan | Pieces with a block |
| --- | --- | --- |
| Tyrannosaurus | Biped | Skull, arm, leg, neck, ribcage, tail, foot, hand, pelvis |
| Velociraptor | Biped with sickle claw | Skull, arm, sickle-claw leg, neck, ribcage, tail, pelvis |
| Gallimimus | Biped | Skull, arm, leg, neck, ribcage, tail, pelvis |
| Dilophosaurus | Biped | Skull, arm, leg, neck, ribcage, tail, pelvis |
| Triceratops | Quadruped | Skull, quadruped leg, neck, ribcage, tail, pelvis |
| Brachiosaurus | Sauropod | Skull, quadruped leg, sauropod neck, ribcage, tail, pelvis |

- **Skulls:** each species has its own skull sprite in fresh, fragmented and fossilized looks: `assets/sprites/fossils_bones/<species>/<species>_{fresh,fragmented,fossilized}_skull.png`. The T. rex folder is spelled `tyranosaurus`.
- **Shared pieces:** the biped arm, biped leg, biped sickle-claw leg, quadruped leg, neck, sauropod neck, ribcage, tail and pelvis, each in three looks. They are in `assets/sprites/fossils_bones/_common/` and in the mod folder `textures/block/fossil_overlay/common/`. The shared tail is in the mod folder only. The shared pelvis uses the T. rex pelvis art as a placeholder.
- **T. rex pieces:** the skull, foot, hand and pelvis are T. rex art in three looks, in the mod. The T. rex uses the shared arm, leg, neck, ribcage and tail.
- **No sprite yet:** a generic pelvis of its own (the placeholder stands in), a generic foot and spine, the T. rex tooth, the Velociraptor toe claw and the Triceratops horn. Except for the pelvis, no species has a block for these pieces until the sprite exists (Art list → Fossils and amber).

#### Drops

- One fossil per break, more with Fortune. No jacket step: the broken ore drops the fossil at once.
- **Fortune** adds extra fossils by the vanilla ore formula, and gives a chance of one tier higher for all fossils of the break. Amber ore keeps its own drops. The tier-up chance is +7.5 % per Fortune level, so Fortune III gives +22.5 %. It is a config value inside the band of +5 % to +10 %.
- **Silk Touch** drops the ore block.

#### Fossil items

- A fossil item knows its species, piece, quality and biome.
- Name style: "Common Tyrannosaurus Skull Fossil". A client config option shows the genus only (default) or the full species name everywhere a species name shows: Tyrannosaurus Rex, Brachiosaurus Altithorax, Dilophosaurus Wetherilli, Gallimimus Bullatus, Triceratops Horridus, Velociraptor Mongoliensis.
- **Special pieces:** the skull, the tooth and the claw. They have species art and give 1.5 × the DNA of a bone of the same quality (config value).
  - Special pieces serve DNA and trades only. No recipe uses them.
  - Other bones use generic art.
- **Pelvis:** every species has a pelvis piece. The T. rex pelvis has its own art. The other five share one pelvis sprite, the T. rex art for now, until the artist draws a generic pelvis.
- **Neck:** every species has a neck piece. The Brachiosaurus neck is the sauropod neck. A skeleton cluster can hold a neck.

| Quality | Weight | DNA yield |
| --- | --- | --- |
| Fragmented | 40 | 5% |
| Poor | 20 | 7.5% |
| Common | 15 | 10% |
| Pristine | 4 | 30% |

- All weights and yields are config values.
- An agent makes the Poor look by code: the Common bone broken in two, with the stone showing through the break. The lead checks it in game.

#### Amber

- **Ore look:** each amber ore shows its own host stone (stone, deepslate or sandstone) with a see-through amber layer on top. The layer holds the amber flecks of the assets-repo ore texture `amber_ore.png`. An agent cuts the layer: exactly the 77 amber pixels stay.
- Amber ore drops an amber item. The item shows "Unknown species".
- The tube that the Fossil Processor makes from amber also hides the species. Sequencing reveals the species on the drive entry (F1.4).
- Beta has no Identification Tag.
- Amber has a random DNA yield from 0 to 80%, and no quality.
- The species rolls at the end of processing, from the species valid at its depth and biome. Every Beta species has the amber weight 0.05.

#### DNA labels

- A test tube shows its DNA % in its tooltip only, not on the icon.
- DNA states: Unidentified, Identified, Full (just synthesised).
- Only an amber tube shows the Unidentified state, and it keeps that state. Its DNA becomes Identified only on the drive, when the Sequencer sequences it.
- A fossil tube and a DNA syringe show their species at once.

#### Rarity

- Rarity = ore rarity × period rarity × species share × piece share × quality share.
- Example: with the card's weights (skull 25 of 250), a pristine T. rex skull is about 1 in 200 T. rex ores. With the Beta set (25 of 345) it is 1 in 273.
- Species share: an equal share for each species that is valid at that depth and biome.
- Period rarity: Cretaceous 2.95, Jurassic 2.8. These are the example values of the periods table.
- If no species is valid for a depth and biome, no fossil ore generates there.
- Amber with no valid species takes the species of the nearest depth band.

#### Fossil generation per species

A biome cell gives the share of ore of that species in the biome group, in percent. A dash means no ore. A species never generates in a biome group that its row does not list. All values are config values, and playtests tune them.

| Species | Period and age | Depth | Desert | Badlands | Plains | Forest | Taiga | Hills | Swamp | River | Caves |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | Late Cretaceous, 83.6 to 65 Ma | y 40 to 75 | 75 | 75 | 35 | 60 | 60 | 15 | – | – | – |
| Triceratops | Late Cretaceous, 68 to 65 Ma | y 55 to 75 | 75 | 75 | 35 | 60 | 60 | 15 | – | 15 | 15 |
| Gallimimus | Late Cretaceous, 73 to 68 Ma | y 50 to 72 | 75 | 75 | – | – | – | – | – | 35 | 15 |
| Velociraptor | Late Cretaceous, 75 to 71 Ma | y 45 to 70 | 75 | 75 | 35 | – | – | 15 | 30 | 15 | 15 |
| Brachiosaurus | Late Jurassic, 154 to 150 Ma | y 35 to 55 | 35 | 75 | 35 | 60 | – | 15 | 30 | 15 | 15 |
| Dilophosaurus | Early Jurassic, 201.3 to 182.7 Ma | y −20 to 30 | 75 | 75 | – | – | – | – | – | 15 | 15 |

- The T. rex band, y 40 to 75, is fixed. The other Cretaceous bands spread around it by age: an older species lies deeper.
- The Dilophosaurus is the only Beta fossil in deepslate. From y 30 to 35, no Beta fossil generates.
- Biome groups list vanilla biomes, and each group except Caves also takes the matching common biome tag, so modded biomes join. A modded cave biome takes the group of the land above it:
  - Desert: desert. Badlands: badlands, eroded badlands, wooded badlands. Plains: plains, sunflower plains.
  - Forest: forest, flower forest, birch forest, old growth birch forest, dark forest, pale garden.
  - Taiga: taiga, old growth pine taiga, old growth spruce taiga.
  - Hills: windswept hills, windswept gravelly hills, windswept forest, meadow, cherry grove, stony peaks.
  - Swamp: swamp, mangrove swamp. River: river. Caves: dripstone caves, lush caves.
- No Beta fossils: jungle, savanna, snowy biomes (snowy taiga, grove, frozen river and the others), ocean and beach, stony shore, mushroom fields, deep dark, sulfur caves. These stay out also when a common tag lists them.

#### Fossil pouch

- 27 slots.
- It picks up fossils and amber by itself from any inventory slot.
- It merges equal fossils (same species, piece, quality and biome group) into one stack. Fossils of different biome groups stay apart.
- The player can put fossils and amber into the pouch by hand, in two ways: in the pouch screen, or by a left click on the pouch item with the fossil on the cursor, as with a vanilla bundle. The pouch refuses all other items.
- The player takes fossils out in the pouch screen, or with a right click on the pouch item, which puts one stack on the cursor, as with a vanilla bundle.
- Use the pouch on a Fossil Processor to move its fossils into the Processor's input. Hoppers feed the Processor directly, not the pouch, because the pouch is an item and not a block.
- **Screen:** 27 slots in 3 rows of 9 above the player inventory. The player takes fossils out and puts fossils in. The screen looks like a leather pouch: the title sits on a stitched leather strap with folded tails, a second strap labels the inventory, and the slots sit in light-tan trays. No fullness bar.

#### Sounds

- Vanilla stone break and item pickup sounds. No source asks for more.

#### Art needed

See Art list → Fossils and amber (ore overlays, fossil and amber sprites, pelvis), Lab items (fossil pouch, DNA looks).

#### Today in the code

- Fossil veins generate for the Cretaceous only, at y 40 to 56, under every overworld biome. Fossil blocks exist for the T. rex only. Fossils hold the DNA yield of their quality.
- **Old worlds after M1:** fossils already dug up keep their bone. Old fossil and amber ore still in the ground becomes air when its chunk loads, and old ore blocks in chests or inventories are lost. Start a new world for M1 play.
- No pouch and no DNA state labels.
- Amber ore blocks exist, but nothing places them in the world. Each amber ore is its host stone (stone, deepslate or sandstone) with the amber nugget sprite on every face.

**Engineering:** backlog F1.1.

**Changed since last review:** The fossils per chunk rise with the period-first pick (D557). The pouch takes amber by hand and empties into the Processor on use. No hopper reaches the pouch. Ore overlay uses four fixed opacity levels. Every species has a pelvis piece, with the T. rex art as a placeholder for the other five. No tooth in the T. rex set. An agent makes the Poor look by code. No Identification Tag: sequencing alone identifies amber. Fortune tier-up is +7.5 % per level. Per-species biome and depth table added. Fossil blocks for all six species, one for each piece with a sprite in the assets repo. A vein block with no block for its piece stays stone. No species stands in for another in fossil ore. Amber ore shows its host stone with an amber layer that an agent cuts from the assets-repo ore texture. Amber weight 0.05 for all. Pouch: bundle-style click, stacks by biome group, agent-made sprite. A right click on the pouch takes one stack out. Start values for veins per chunk and blocks per vein. Biomes with no Beta fossils stay out when a common tag lists them.

---

### F1.2 DNA from animals

A syringe takes DNA or a bird embryo from a vanilla animal.

#### At a glance

- **Draw DNA.** The player right-clicks a vanilla animal with an empty syringe. The syringe fills with a random share of that animal's DNA.
- **It hurts.** The animal takes a small hit. Many draws can kill it.
- **Embryos.** A chicken or a turtle in love mode gives an Embryo Syringe instead. Its tooltip names the donor.
- **Where it goes.** The DNA syringe goes straight into the Sequencer. The embryo syringe goes into synthesis (F1.6).
- **Not every mob.** Some mobs give no usable DNA.

#### Differences from the 2022 video

- The embryo syringe goes into synthesis, not into the Egg Printer.
- A draw hurts the animal a little. The video shows no damage.
- A turtle in love mode also gives an embryo. A parrot gives DNA only, because a vanilla parrot has no love mode.
- Some mobs give no usable DNA.

#### DNA draw

- Input: an empty syringe, used on a living vanilla animal. Things that are not alive give nothing.
- Output: a DNA Filled Syringe with a random 0 to 100% of the animal's genome.
- Tooltip: "DNA Filled Syringe / 64% Red Parrot DNA" (D593).
- **Damage:** 1 HP per draw by default. No cooldown. Draws can kill the animal. Example: 10 draws kill a 10 HP cow.

#### Embryo draw

- A chicken or a turtle in love mode gives an Embryo Syringe. It holds the animal's embryo.
- One item serves all three donors. Its tooltip names the donor, for example "Embryo Syringe (Turtle)".
- An embryo draw has no effect on the animal: it stays in love mode and takes no damage.
- The Embryo Syringe and the dinosaur-embryo syringe (F1.6) are two items with their own looks.
- The Embryo Syringe uses the 1.12 texture `embryo_filled_syringe.png`.

#### Donors and variants

- Variants keep their own entries: each parrot colour, each tropical fish colour, each cat breed.
- Colour isolation needs the 15 tropical fish colours other than black.
- Allay, strider, tadpole, happy ghast and sulfur cube are not donors. A syringe on one of them does nothing: it stays empty, the mob takes no damage, and no message shows (D560).
- A draw from a non-donor or an object gives no DNA.
- Villager DNA gives every gene a random value each time it is used.
- No Identification Tag in Beta. An amber tube stays Unidentified until the Sequencer sequences it (F1.1, F1.4).

#### Animation and sound

- Vanilla item swing for the player. Vanilla hurt flash on the animal. No source asks for more.
- Syringe draw: no sound of its own. It plays an existing vanilla sound.
- Animal hurt: vanilla sound.

#### Art needed

See Art list → Lab items (syringe sprites).

#### Today in the code

- A syringe on a mob gives a random 0 to 100%, and the embryo draw works.
- No non-donor rule.

**Engineering:** backlog F1.2 (vanilla animals).

**Changed since last review:** Turtles give embryos. An embryo draw leaves the animal in love mode with no damage. No Identification Tag in Beta. The syringe draw uses an existing vanilla sound. The Embryo Syringe uses the 1.12 texture.

---

### F1.3 Fossil Processor

The Fossil Processor is the first machine. It turns a fossil or an amber into one DNA test tube, with sand and gravel as by-products.

#### At a glance

- **Build it.** The player builds the processor from four parts.
- **Load it.** The player fills its tank with water, puts in an empty test tube and a filter, and feeds one fossil.
- **Wait.** After 4 minutes a tube comes out with the species and the DNA %.
- **Upgrade it.** Better filters give more DNA. Better chips cut the time. Bigger tanks hold more water.
- **Automate it.** Hoppers and pipes can run it with no player.

#### Differences from the 2022 video

- The diamond tank holds 8 buckets, not 4. The video shows 4000 mB.
- One run gives one tube, and the result keeps decimals, for example 1.25%. The video shows whole "genetic data" counts of 2 and 5.
- By-products fill the 3 × 3 grid. The video shows only a tube.
- It accepts amber, works with hoppers and pipes, and needs power.

#### Building

- Build order: base, body, lid, tanks. The lid and the tanks can face either way.
- **Dye:** the cap, the band under it, the foot and the trim take the colour. The screens and their frames, the meters, the hazard stripes, the tanks and the "PN" logo do not (F1.10).
- Look: the current model (`processor.geo.json`, texture `processor.png`).
- Each build step shows its placed part, so the base, drum and lid cap need bones of their own. Today their cubes sit in one root bone `FossilProcessor`. A developer moves them into their own bones, with no art change.

#### Screen

- Art: the current `gui/processor.png`. A standard 9 × 4 player inventory.
- Same screen style, screen motion and screen cost as F1.4. The screen keeps the slate colours of its texture: chips and messages are dark slate, not the Sequencer navy. The accent colours stay.
- A status bar runs down the left outside edge (F1.10).
- The screen draws no title.
- **Left column, top to bottom:** filter slot (grey mesh-disc outline when empty), bucket slot (grey bucket outline), tall slim water gauge with tick marks and animated blue water.
- **Top centre:** fossil slot. Under it, a down arrow that fills white with progress. It glows softly while it fills.
- **Under the arrow, left of centre:** 3 × 3 output grid.
- **Right column, level with the filter:** empty test tube slot (grey tube outline).
- **Right column, bottom:** tank slot and chip slot (grey outlines). They take the upgrades (F1.10).
- **Tooltips:** gauge "500mB / 2000mB". The filter icon shows a green wear bar. The arrow has no tooltip.

##### What the Processor screen adds to the F1.4 style

- **Status chip** at the top right. It shows one of these:
  - the next input: "Insert a filter", "Add water", "Insert a test tube" or "Insert a fossil"
  - the run with its time left: "Processing · 3m 53s"
  - "Done"
  - the fault that holds the run when all inputs are in: "No power" or "Output full".
  - The chip shows the time left, and the arrow fill shows the progress. So the screen shows the time only once.
  - The time changes in place.
- **Next input.** The inputs come in this order: filter, water, test tube, fossil. Only the first missing input glows.
  - Only that slot shows a label: "Filter" or "Water" at its right, "Test tube" under it, "Fossil" at its right.
  - The upgrade slots never glow. Upgrades are optional.
- **Empty-slot icons.** The texture draws the outlines of the filter, bucket, test tube, tank and chip. The fossil slot shows a faint fossil icon.
- **Water gauge.** A short notch on the left edge marks the water for one run. It is amber while the tank holds less than one run.
- **Done.** The DNA tube in the grid glows green, and the message "Tube ready: T. rex 9.2%" shows.
- **Messages** show at the bottom edge of the machine panel, above the inventory. Example: "+1000 mB water" after a water bucket.

#### Inputs and outputs

- One fossil or one amber at a time.
- An empty test tube.
- Water by bucket (the bucket comes back) or by pipe.
- A filter.
- Hoppers and pipes can feed all of them.
- **Output:** one DNA tube per run. Extraction never fails. The tube names the species and shows the DNA % with decimals.
- **By-products** in the 3 × 3 grid: about 70 % sand or gravel, 25 % iron or gold nuggets and 1 % diamond. That is about 1 diamond in 100 runs. Config values.

#### Numbers

- The fossil's DNA yield (F1.1) is the base. The filter adds a boost on top. Each better filter adds less than the one before.
- Tube DNA = fossil yield × filter multiplier: iron ×1.15, gold ×1.20, diamond ×1.25.
- Wear only shortens a filter's life. The boost depends only on the filter type, so the same fossil on the same filter type always gives the same percent, and its tubes stack.

| Fossil | Yield | Iron filter | Gold filter | Diamond filter |
| --- | --- | --- | --- | --- |
| Fragmented | 5% | 5.75% | 6% | 6.25% |
| Poor | 7.5% | 8.6% | 9% | 9.4% |
| Common | 10% | 11.5% | 12% | 12.5% |
| Pristine | 30% | 34.5% | 36% | 37.5% |

- Pacing: an average fossil gives about 9 % on a new iron filter, so about 6 fossils reach 50 % DNA.
- Water per run: a config value. The task plan proposes the start value, and playtests set it.

#### Upgrades

| Tier | Water tank | Run time (chip) | Power (chip) | Filter boost | Filter durability |
| --- | --- | --- | --- | --- | --- |
| Base | 2 buckets | 4 min | 20 FE/tick | – | – |
| Iron | 3 buckets | 3 min | 28 FE/tick | +15% | 150 runs |
| Gold | 4 buckets | 2 min | 44 FE/tick | +20% | 250 runs |
| Diamond | 8 buckets | 1 min | 92 FE/tick | +25% | 500 runs |

- Wear never lowers a filter's boost. Boosts and durability are config values.
- **Tank tiers** change the model. Each tier shows its own bone: `base_tanks` (default), `iron_tanks`, `gold_tanks`, `diamond_tanks`.
- **Chips** are the 3 shared chips (iron, gold, diamond, F1.10). Each chip tier changes the look by a texture swap on an existing bone. No new part.

#### Power

- It uses power only while it runs. See the table for the power per chip tier (F1.11).

#### Animation

- None. No part of the model moves.

#### Sounds

- Run loop and run finished.
- Start and fault sounds.
- Each sound uses the Processor's own asset where one exists, and a generic lab sound for the rest. The artist also makes sounds of its own for each machine.

#### Faults

- With no power, water, tube or filter, or with a full grid, it stops and shows the reason.
- Fault smoke and dark model (F1.10).

#### Art needed

See Art list → Fossil Processor (models, tank looks, chip texture swap, sounds, screen), Lab items (machine part sprites, filters, chips, tank upgrades).

#### Open questions

- Chip look: which existing bone takes the texture swap for each chip tier? The artist proposes it, and the lead approves it.

#### Today in the code

- Runs on a 4-minute timer with a filter and a 2000 mB tank.
- It rejects amber, rounds the result, has no by-products or hopper support, draws no real power and does not animate.

**Engineering:** backlog F1.3.

**Changed since last review:** Filter wear only shortens a filter's life and no longer lowers its DNA bonus (D556). The player can dye it (D539). No Processor animation. Power per chip tier set. Water per run is a config value. Screen style of F1.4. The status chip shows the time left, and the arrow has no tooltip. One glow in input order, a one-run notch on the gauge, tank and chip slots. The status chip names a fault, in red for "No power" and "Output full" (D533), and no warning tab (D531).

---

### F1.4 Sequencer: sequencing and drives

The player reads DNA samples onto a hard drive and watches each species fill toward 100%.

#### At a glance

- **Build and dye it.** The player builds the Sequencer from four parts and can dye it.
- **Insert a drive.** A Hard Drive or an SSD holds the DNA data.
- **Feed samples.** Each tube or DNA syringe adds its DNA % to that species on the drive. The empty tube or syringe comes back.
- **Plan genes.** The Isolated view shows which animals each gene still needs.
- **Share drives.** The drive keeps the data and can move to another Sequencer or another player.
- **No guide needed.** The input needed next glows, and each empty slot shows the item that it takes.

#### Differences from the 2022 video

- The info card shows the real time period and diet. The video shows a placeholder ("Diet: Apple"), and the narrator says it is wrong.
- Variants and the biome share are new.
- The blue paint takes dye. The video tints two other parts.
- The door opens with the screen. The video never shows the model with the screen open.
- The run uses up a sample's DNA, and the empty tube or syringe comes back for reuse.
- The monitor glows whenever the Sequencer has power.

#### Building

- Build order: base, door, computer, monitor. The door and the computer go in either order. The monitor goes after the computer.
- Look: the current model (`sequencer.geo.json`, texture `sequencer.png`).
- Bones: `Sequencer` (base), `Door`, `computer`, `monitor_primary`, `mainBody`.
- Behind the door the model has a tube tray, 3 system racks and 4 chip cubes.
- **Dye:** right-click with any of the 16 vanilla dyes. The blue paint takes the colour: the roof, the stripes and the trim. The screens and their frames, the vents, the hazard stripes and the "PN" logo do not (F1.10, D539).

#### Screen

- **Art:** the current `gui/sequencer.png` (frame and tab shapes), `gui/center_pieces.png` (ring arcs and "PN" logo) and the page texture of each tab. The new screen parts sit on this art and keep its look.
- All three tabs show the "PN" logo with ring arcs in the middle.
- **Font:** the plain Minecraft font in mixed case, with its normal shadow. No styled font.
- Status bar on the left outside edge, with a tick at its top while a process runs.
- Three tabs at the top: Sequence, Edit, Synthesis. The chosen tab is brighter, and a short cyan line under its name marks it.
- **Pop-ups:** clicking a slot opens a pop-up with a title and one slot: "Insert Hard Drive", "Insert Genetic Material", "Collect Leftover Item". The main screen dims.

##### Screen style (all three tabs)

- **Shapes.** A button takes the shape of the frame's tabs: a 45° trapezoid in the tab blue (`#163758`) with a light edge (`#5398AC`).
  - Small controls, chips and messages have 45° cut corners.
  - No button, chip or message has round ends.
- **Panels.** Lists and cards keep the current dark panels with a thin border. The info card has light corner brackets.
- **Colours.**
  - Cyan: progress and the chosen item.
  - Amber: the input needed next, or a tank below one run.
  - Green: ready, done or a gain.
  - Red: a failure or a loss.
  - Purple: an isolated gene, on every tab.
- **One glow.** Only the thing that the player must use next glows: a slot, a button or a list.
  - The glow is a soft, slow pulse, about one pulse in 2 s.
  - The DNA helix and the embryo picture also glow while they fill.
  - No dashed or moving borders.
- **Empty slots.** Each empty slot shows a faint icon of the item that it takes. Only the slot needed next shows a label under it, for example "Drive".
- **Status chip.** A small chip gives the machine state: the next input ("Insert a drive"), the run ("Sequencing 42%") or "Done". Its icon and colour follow the state.
- **Event messages.** A short message shows after an event, for example "+4% Velociraptor DNA" or "Embryo syringe ready".
  - It stays about 2 s.
  - At most one message shows at a time.
- **Scroll bars.** Each list that can grow scrolls: the species list, the gene list and the Edit-tab animal list.
  - A thin bar at the right edge shows the position.
  - The mouse wheel or a drag on the bar scrolls the list.
- **Hover.** Hover lights a button, a tab or a row. Gene bars and donor rows show a small tooltip.
- **Type roles.** Titles, the chosen tab, names, stats and values are bold. Labels and hints stay regular. The font has one size, so bold takes the place of a type scale.
- **Text fit.** A font pack can make text about a quarter wider. Each label box leaves that room where the layout has space. A label that still does not fit ends in "…" and shows its full text on hover (D353).
- **Colour plus shape.** No colour is the only cue. Each colour that means something also has an icon, a shape or a word, for example a mark on an isolated gene and a "!" on a failure (D354).

##### Screen motion (all three tabs)

The screen uses the Material Design 3 motion rules (https://m3.material.io/styles/motion). Motion only decorates. It never delays content.

- A click shows its result in the same frame. The motion plays on top of the new state.
- Text never fades. A label that changes, for example "Sequencing 42%", changes in place.
- **Tab change:** the page slides about 10 px and cross-fades in 0.24 s. The new page shows from the first frame.
- **View change** (Regular and Isolated, Basic and Advanced): a cross-fade in 0.18 s.
- **Markers:** the tab line, the view line and the Basic and Advanced underline slide to the new choice. They move on a spring: stiffness 380, damping 0.8.
- **Values:** percentages, bars, sliders, tanks, the DNA mix and the risk bar move to a new value in about 0.15 s.
- **Selected row:** its fill grows to full width and gets its 45° cut corners. It moves on a fast spring: stiffness 800, damping 0.6.
- **Work that runs:** the run icon of the status chip steps through a square, a circle and a diamond. The bar of the row that runs waves, and the wave goes flat when the run ends.
- **Pop-ups:** the pop-up shows from the first frame. An outline grows out of the clicked slot to the pop-up in 0.3 s, and the screen dims. On close the pop-up goes at once, and the outline goes back into the slot in 0.2 s.
- **Panels that open on demand:** the animal picker, the gene control and the narrow-window card. Each one shows from the first frame and slides 8 to 12 px in about 0.2 s. A click outside closes it at once.
- **Feedback:** hover fades in a light highlight. A click sends a ripple out from the cursor, inside the control.
- **Scrolling** eases to its new position.
- **Messages and tooltips** ease in and out on the M3 emphasized curves.
- **Settings:** two client config options.
  - Reduced motion: no slides, fades, shape changes, waves, ripples or pulses. Each change still shows at once.
  - Contrast: standard, medium or high. Medium and high make dim text, borders, tracks and lines brighter. Each level uses fixed colour values.
- Screen motion is client-only. It uses the frame time and changes nothing in the world.
  - A long frame never makes a spring jump past its target or shake (proposal, lead decides).

##### Narrow window (all three tabs)

The frame is 351 px wide. When the scaled window is narrower, the screen uses a 320 px layout. Example: a 1280 × 1024 window at GUI scale 4.

- **Frame:** the two outer 160 px halves of `gui/sequencer.png`, side by side, with the "PN" logo in the new middle. No part of the texture stretches.
- **Sequence and Isolated:** the list fills the width. A click on a row opens its card in the place of the list, with a "Back" link.
  - The card slides 12 px in from the right in 0.22 s. Back slides the list in from the left.
- **Edit:** the Basic and Advanced labels sit under the tabs. The preview takes the rest of the width. The animal picker and the gene control open over it.
- **Synthesis:** the tanks get narrower around the embryo picture. Each amount shows under its bar.

##### Screen cost (all machine screens)

Every machine screen draws on the client only. It must stay cheap on the minimum PC of `docs/performance-baseline.md`. That PC can use integrated graphics (D309).

- **No shader passes.** Glow, blur and light effects are sprites with an alpha value. No screen uses a post-process pass or a custom shader.
- **Effects in slices.** A light or wave effect on a bar draws as slices of 5 to 10 px or as one scrolling strip. It never draws one quad for each pixel column.
- **Panel tiles.** A nine-slice panel that repeats a tile uses a tile of 16 px or more. Otherwise the panel stretches.
- **3D models.** A screen draws at most two 3D models at a time: the animal and the Steve model. List rows show no 3D models.
- **Layout.** The screen places its parts when it opens and when the window size changes. It never places them again in each frame.
- **Colours.** Each machine has fixed colour values in code. The screen computes no colours in each frame.
- **Motion.** Springs, slides and fades need no limit. They are small calculations in each frame.
- **Check.** The fps with the screen open stays at 95 % or more of the fps with a chest screen open. Playtests on the minimum PC tune this start value. The method is in `docs/performance-baseline.md`.

##### Sequence tab

- "Regular" and "Isolated" labels under the tabs. A cyan line marks the chosen view.
- Drive slot top left. Status chip top right.
- **Species list** centre left. It scrolls.
  - Each row has the name, a thin progress bar and the % ("Tyrannosaurus 88%"). A bar at 100% is green.
  - The hovered row is lighter. A click selects a row, and the selected row is filled blue.
- **Info card** on the right: a turning 3D model of the selected animal fills about two thirds of the card's height. A chip on the model area gives the name. Below the model: the time period and diet ("Cretaceous · Carnivore").
- **Clone stats** in one short row at the bottom of the card: Hatched and Failed, for example "12" and "3". Failed is red.
  - Hatched and Failed count the eggs of the species made from this drive.
  - A failed egg counts on its drive the same way as a hatch.
  - Later, with the variants of F2.4: Skins, the skin variants that the player unlocked, out of the species total ("2/5"). What unlocks a variant: value open, lead decides.
- **Bottom row:** input slot left (with count), a double-helix track, leftover slot right (with count).
- The helix fills from left to right with progress. Tooltip "9s (13%)".
  - Its strands stay fixed. While a sample runs, light flows along the lit part toward a bright read head at the fill edge, and new rungs flash.
  - When the run ends, one sweep of light crosses the helix.
  - The light draws in 5 px slices (Screen cost).

##### Isolated view

- **Gene list** on the left. It scrolls.
  - Each row has the gene name, one small square for each animal that the gene needs, and a count ("Strength 2/4").
  - A square fills when its animal reaches 100%. A gene with all squares full is isolated, and its row is purple.
- **Gene card** on the right: the selected gene, its state ("Locked" or "Isolated") and the animals that it needs.
  - Each animal row has the animal's colour swatch, a bar and its % ("Turtle 94%"). At 100% a tick replaces the %.
  - The last line gives the next step: "Next: Turtle to 100%" in amber, or "Edit it in the Edit tab →" in purple. A click on the purple line opens the Edit tab.
- The status chip counts the isolated genes ("4 of 19 isolated").

#### Sequencing

- **Drive:** Hard Drive or SSD.
- **Samples:** genetic material tubes and DNA syringes.
- The run uses up the sample's DNA. The empty tube or syringe returns to the leftover slot, and the player can use it again.
- Each sample adds its DNA % to its species entry, up to 100%. A second sample never resets progress.
- The drive records each biome's share of a species. Variants keep their own entries.
- **Amber:** an Unidentified amber tube adds its DNA to the entry of its hidden species. The drive entry names the species. Sequencing is the only step that identifies amber DNA.
- **Info card for a vanilla animal:** the time period "Modern" and the real diet of the animal. Each vanilla animal has a data entry for its diet.
- **Capacity:** no limit on a drive. The data lives on the drive item, so players can swap drives.

| Drive | Time per sample | Power while sequencing |
| --- | --- | --- |
| Hard Drive | 20 s | 20 FE/tick |
| SSD | 10 s | 42 FE/tick |

- It uses power only while it sequences (F1.11).

#### Animation and light

- **Door:** bone `Door` swings 90 degrees about Y on its hinge (pivot [23.5, 13.5, -2], a vertical door edge).
  - It opens while any player has the screen open, and closes when the last player leaves.
  - Each swing takes half a second. The open door shows the racks and chips inside.
- **Screen:** the arc rings turn slowly, one turn per 20 s. The helix grows with progress.
- **Monitor glow:** a lit texture on bone `monitor_primary` whenever the Sequencer has power.
  - While the Sequencer works, the monitor scrolls a readout and the whole glow pulses about every 2 s.
  - While it is idle, the glow is lit and still (D517).
- **Meters (D518):** the green bars show real progress.
  - On the small screen, the left bar is sequencing and the right bar is synthesis. The bar on the monitor shows the job that runs.
  - A job that stops partway keeps its progress on its bar. With no progress the bars are empty.
- **Small screen:** a ring turns while the Sequencer works.
- **Power fails:** both screens close to a line, then to a dot, then go black. The housing and the lamps fade to dark. An idle Sequencer does the same.
- **Power comes back:** both screens open again, and the bars load from empty up to the progress that each job had.
- All of this moves smoothly, not in steps. F1.2 builds it. The speeds and times are set in playtest.

#### Sounds

- **Start:** a circuit switches on (a shared lab sound).
- **Run loop:** the Sequencer's own computer sound.
- **Sample done:** a chirp, the same computer sound at a higher pitch.
- **Door open and close:** silent until the artist's sound exists (D517).
- Each sound uses the Sequencer's own asset where one exists, and a generic lab sound for the rest. The artist also makes sounds of its own for each machine.

#### Faults

- With no power it stops and shows the reason (F1.10).

#### Art needed

See Art list → Sequencer (models, dye mask, lit monitor, door animation, sounds, screen frame, Sequence tab, info card, empty-slot icons, next-input glow, status chip and event message, motion sprites), Screens (GUI) (pop-up slot dialog, status bar, scroll bar), Lab items (Hard Drive, SSD).

#### Today in the code

- Sequencing works and writes to the drive.
- Variants and the biome share are missing. Colour completion stays at 1/16.
- The card shows "Cretaceous / Apple". No dye. The door shows or hides but never opens.

**Engineering:** backlog F1.4.

**Changed since last review:** The dye colours the blue paint, not the black parts (D539). Labels fit a font a quarter wider or end in "…" (D353). No colour is the only cue (D354). The monitor stays as a fourth build part. Amber is identified only by sequencing. Vanilla animals show "Modern" and their real diet. Power per drive set. The monitor glows whenever powered and animates while working. Screen style and motion for all three tabs: tab-shaped buttons, one soft glow on the next input, status chip, empty-slot icons, event messages, scroll bars, M3 motion that never delays content. Clone stats on the info card. The Isolated view shows the animals each gene needs. Screen cost rules for every machine screen (D309, D311). The model fills most of the info card. Light flows along the helix. Every tab has a narrow-window layout. Pop-ups grow an outline out of their slot. The run icon changes shape, and the running bar waves. Rows and markers move on springs. Reduced-motion and contrast options. Bold type roles. The fps check is 95 % of a chest screen. A spring step rule for long frames is a proposal.

---

### F1.5 Sequencer: gene editing

The player designs the dinosaur: base species, donor animals, gender, colours and isolated genes, and sees the risk before synthesis.

#### At a glance

- **DNA gates.** At 50% the player can clone, pick donor animals and move their sliders. At 70% the player can edit genes. At 80% the chosen gender is sure. Attack and defense edits need 90%.
- **Edit slots.** A new drive has 2 edit slots. Each 3 clones of a species hatched from it add one more for that species.
- **Live preview.** A turning preview shows size and colour changes at once.
- **Advanced view.** Isolated genes get a slider or a list.
- **Risk panel.** It shows the chance of incubation failure and the stat trade-offs before the player commits.

#### Not in Beta

- Data-pack editing of genes. Gene effects live in code in Beta.

#### Differences from the 2022 video

- Editing needs 70%. The video edits at 50%.
- At most 3 donors, opening at 50, 75 and 100%. The video shows 3, 5 and 9 rows at 50, 55 and 100%.
- Below 80%, gender has a 30% chance of a random result. The video says it is always random.
- Colour is set per layer, and each layer has saturation, opacity and tint strength. The video has hue and lightness only.
- The risk panel is new.
- Attack and defense edits need 90%, and clones hatched unlock more edit slots. The video has no such gates.
- The square donor toggles in the video are a prototype, "not how it will be in the release". Beta uses a row click and an animal click.

#### Screen

Same frame, screen style, screen motion and screen cost as F1.4.

- **View switch:** "Basic" and "Advanced" at the top left, as two plain words. A cyan underline sits under the chosen word and slides to the other word on a click. The other word is a little darker than the normal dim text. No box.

##### Basic view

- **Left:** stacked rows. Row 1 is the base dinosaur, marked "Base". The rest are donor rows.
  - Each row has the animal's colour swatch, its name, its % and a slider under them.
  - The slider has a thin white handle with a small gap on each side. The filled part of the track shows the animal's colours. A dot marks the end of the track.
- **Open donor row:** a "+ Add donor" button with a soft amber glow.
  - A click on it changes it to "Pick one →" and opens the animal picker. The picker glows.
  - A click on an animal fills the row at once and closes the picker. The slider, the DNA mix, the effects and the risk change in the same frame.
  - A click on a filled donor row opens the picker to swap that donor.
  - The player drags the slider of the row to set its share.
- **Locked row:** the next donor row that the DNA % has not opened. It shows "Locked" and the % that opens it ("100% DNA").
- **DNA mix:** a bar under the rows with one part for each animal, in that animal's colours, and the total ("100%").
- **Animal colours:** each animal has a set of three colours. Its swatch, slider, DNA mix part and effect bars use them.
  - A donor's colours follow its in-game look, for example white to brown for the wolf.
  - The base dinosaur uses the screen's blues (cyan to blue), never its skin colours.
- **Centre:** a framed 3D preview of the animal, with a Steve model beside it for scale. A chip at its top left gives the species and its DNA ("T. rex · 88% DNA").
  - Every animal is scaled to fit the preview box. Nothing is cut off.
  - The preview turns slowly on its own. The player drags it to turn it. The mouse wheel zooms toward the pointer (1× to 4×), a double-click resets, and a corner button opens a large Inspect view (D811).
  - The Steve model looks toward the mouse, like the player model in the vanilla inventory.
  - Below 30 % DNA the animal draws solid black with no texture, under a light censor static. From 30 % the preview shows the real animal.
  - While the picker is open, the preview moves left to stay in view. When the picker closes, the preview gets the space back.
- **Animal picker:** a raised list of sequenced animals at the right. It shows only after a click on a donor row. Each row has the colour swatch, the name and the %. It scrolls.
  - Animals that are not in the mix are dim. The chosen row is solid blue.
  - A click outside the picker closes it at once.
- **Bottom:** a wide panel with two columns of effect rows.
  - Each title is green (plus), red (minus) or white (zero), with its value at the right ("+50%").
  - The bar under each title shows each donor's part of the effect, in that donor's colours. A loss is all red (D888).
  - Two small donor-colour swatches sit on the bar. Click one to send it to the first or the second listed colour layer. The swatch swap stays.

##### Advanced view

- **Left:** chromosome grid, 4 columns by about 22 rows of small bars. Hover shows the gene name, and "locked" for a locked gene ("Speed · locked").
  - Locked bars are dim, in the colour of their gene group. A colour strip at the left marks each group.
  - Purple = isolated, can edit. Red with a white outline = selected. A white outline marks the bar under the mouse.
  - A key under the grid reads "Purple: editable".
- **Gene control:** a raised panel at the right. It shows only after a click on a purple gene. With no gene picked, the preview uses the whole right side. A click outside the panel closes it at once.
  - Top line: the gene name, and the edit slots ("Edits") with one mark for each slot. A used slot is filled.
  - "From" with a chip for each animal that gives the gene, with its colour swatch.
  - Gender: a button that cycles Male, Female, Random ("‹ Male ›"), and a "Reset Gene" button. A line under it shows whether the gender is sure ("Sure at 80%" with a tick).
  - Number gene: a box with the %, a "Reset" button, and a slider centred on 0 with its range at each end ("−22%", "+22%"). The handle gets thinner while the player drags it.
  - Choice gene (special gene, Triceratops horn set, Triceratops horn colour): a list. The Phenotype gene, which holds the skin variant, has its own list (D811).
  - **Phenotype gene (D811).** The game calls each skin set a "variant" (Brachiosaurus: Nublar, Sorna). The Edit tab shows a species name where a look has one (D1241): the Nublar and Sorna Brachiosaurus are Altithorax and Brancai, the Nublar and Sorna Velociraptor are Mongoliensis and Galtuul, and the curved Triceratops horns are Prorsus, the straight and upturned ones Horridus. Every other look shows the name of its set: Nublar, Sorna, JP, JPTG or JW. There is no hybrid mode: a mixed look is the result of the Phenotype picks. A click on the Phenotype gene's bar puts its list at the left in place of the grid, and the preview fills the right side. Rows: "Variant ‹Nublar›" (the model); then the layers in paint order: Base, Belly and the pattern layers, each with its variant ("Stripes · Sorna"); then the detail colours (eyes, mouth, nostrils, teeth, claws or toes). Base, Belly and each detail layer have a "‹Variant›" button; detail layers keep the model's shapes and take only the colour. Each pattern has a tick box, and any number can be on together. The player drags Belly and the patterns by a grip to change the order; a lower row draws on top, Base stays first and the details last. The layer picks open at 100 % DNA once the drive has hatched every variant; until then the Variant row picks a whole variant and a small amber chip in the list says what is missing ("Hatch a Sorna"). A mixed look uses no edit slot and adds no risk.
  - **Colour gene (D811).** The Colour gene opens the approved colour window (C5 B, D583). Its layer list shows Base, Belly and the patterns that are on, each pattern with its variant ("Stripes · Sorna"); detail layers take their variant's colour and are not listed. The window keeps its wheel and brightness strip, sliders, presets, Natural, Random, Reset and Apply, and adds the hidden colour line.
  - **Named variants (D800).** At 100 % DNA some species offer named variants in the Variant row of the Phenotype gene. Each gives a skin set and fixed behaviour-gene values. A pick locks those gene bars. It uses no edit slot and adds no risk, but each gene it sets must be isolated first. A clone never gets one by chance, and young do not inherit the name. The six species have none.
- **Colour:** While the colour gene is picked, a raised colour window opens over the gene grid side, with a close mark. The preview moves right and stays fully visible.
  - The window holds a large colour wheel (about 82 GUI px) with a brightness strip, a list of every editable colour layer (it scrolls when needed), and saturation, opacity and tint strength for the selected layer.
  - Claws, teeth, nostrils, eyes, eyelids and mouth are not listed.
  - "Save preset" saves the layer colours for the species on the hard drive. The list has no cap and scrolls. A click loads a preset as a try; Apply keeps it.
  - No two colour layers of an animal show the same shade; a slightly different shade is enough. A new, edited or inherited colour that comes too close to another layer shifts a little, and the animal keeps the shifted colour. Apply never refuses a colour for this. A linked layer moves with its lead. Animals already saved keep their colours (D796).
  - Each layer also shows its hidden colour, or "Hidden: none" (D799).

##### Risk panel

- It shows the chance of incubation failure, the stat trade-offs and the chance of abnormal behaviour.
- It shows chances only, never the rolled result.
- Position: a strip under the effect panel in both views, and a one-line summary on the Synthesis tab.
- The strip shows "Hatch risk" with a short bar from green through amber to red, and "Odd behaviour" with its %. The effect rows show the trade-offs.

#### DNA gates and slots

| DNA % | What unlocks |
| --- | --- |
| 50% | Clone. First donor slot. Donor sliders move |
| 70% | Gene edits. Gene sliders unlock |
| 75% | Second donor slot |
| 80% | Chosen gender is sure. Below 80%, 30% chance of random |
| 90% | Attack and defense edits |
| 100% | Third donor slot (maximum 3) |

- Base and donors total 100%. All gates are config values.
- The player picks one option in each gene category.
- **Clone-count limit:** a new drive starts with 2 edit slots. Each 3 clones of a species hatched from it add one edit slot for that species. Slots are used by each edited number gene, the colour gene (one for all layers), a sure gender, the horn set, the horn colour and each special gene.
  - The hard drive stores the count, so a shared drive shares its unlocks.
  - The count counts hatches. Each egg remembers its drive. After a hatch, the drive count rises the next time that drive is in a Sequencer.

#### Gene values

- Gene values come from the "Vanilla Animal DNA Effects" table.
- A donor at 50% share gives its full table value. A smaller share scales it down in a line. An unsigned table value is an increase.
- **Gene slider range by DNA %:** ±10 % of the species base at 70 %, growing in a line to ±30 % at 100 %. Example: ±17 % at 80 %.
- Every gene group changes the animal: core stats, needs, behaviour, breeding and survival.
- A strong jump edit can clear the 3-block low-security fence: jump height = 1.25 blocks × (1 + 5 × gene %), at most 4 blocks. Tyrannosaurus, Triceratops and Brachiosaurus gain no jump.
- **Agility (D757).** A number gene in core stats. A higher value makes the animal turn faster, a lower value wider. Donors: ocelot +30 %, cat +20 %, rabbit +20 %, turtle −30 %. It has no trade-off pair. Young inherit it.
- Mob variants change colour only, never genes. Green parrot DNA gives a raptor a green colour shift. No skin has the name "Delta".
- The cosmetic extras of the older design doc stay: turtle DNA gives a greener skin, and rabbit DNA raises the albino chance. Pink axolotl, black cat, blue parrot, horse and calico cat DNA raise their pigment condition the same way (D939). Stat numbers come only from the new donor table.

#### Risk

Risk curves are config values that playtests tune.

- **Incubation failure** = 25 % × (donor share ÷ 50 %)² + 2 % per edit.
- **Abnormal behaviour** = 10 % × (donor share ÷ 50 %)² + 1 % per edit.
- **Trade-off strength** is the share of a stat gain that its paired stat loses. It is 20 % + 60 % × (donor share ÷ 50 %)² + 5 % per edit, at most 100 %.
- Example: a 40 % bee donor with no edits gives 16 % failure, 6 % abnormal behaviour and 58 % trade-off.
- **Bird DNA is the safe filler.** Chicken and parrot count at half their share in these three values. 50 % chicken gives about 6 % failure, and any other donor at 50 % gives 25 % (D868).

**Stat trade-offs** come in six rows. They grow with donor share and edit count.

| Gain | Cost |
| --- | --- |
| Speed up | Lower stamina maximum (D869) |
| Strength up | Higher hunger |
| Size up | Lower speed, higher hunger |
| Defense up | Lower speed |
| Health up | Lower regeneration |
| Intelligence up | Fewer eggs, and half as strong, lower stress tolerance (D867) |

**Abnormal behaviour** is a separate list. A risky genome can roll one entry at hatch:

- Stresses easily (threshold −20).
- Flipped day and night.
- Loner (maximum group 1).
- More aggressive (+30 %, still warns).

#### Animation and sound

- The preview turns slowly and shows size and colour changes at once.
- Vanilla button clicks. No source asks for more.

#### Limits

- No edit gives -100% size.
- Sliders reach their maximum.
- The total never passes 100%.
- The game checks every edit.

#### Art needed

See Art list → Sequencer (Edit tab: base page, donor rows, effect panel, chromosome grid, gender and reset buttons, colour wheel, number slider, risk panel, Basic and Advanced switch, next-input glow).

#### Today in the code

- The edit tab is a prototype.
- The preview cuts off large animals and does not turn. The Steve model looks up in one fixed pose.
- The game does not check edits and does not save layer colours.
- Only gender and size change the animal.

**Engineering:** backlog F1.5. F1.5b holds the changes of D867 to D869 and the lines that F1.5 left open (D877).

**Changed since last review:** Donor pick by row click then animal click. A strong jump edit can clear the low-security fence. Gene slider range and risk curves set. Clone-count edit slots added. Mob variants change colour only. Edit-tab preview fits its box, turns by itself and by drag, and shows a black animal under censor static below 30 % DNA. Steve looks toward the mouse. Triceratops horn set and horn colour are choice lists. Basic and Advanced switch with a sliding trapezoid. Donor rows with a three-colour set per animal, an "+ Add donor" button and a locked row. DNA mix bar. A donor pick fills its row in the same frame. Gene control with "From" chips, edit-slot marks and a centred slider. Locked gene bars take their group colour. The animal picker and the gene control show only on demand, and the preview uses their space. Agility gene. Named variants at 100 % DNA. A colour too close to another layer shifts a little.

---

### F1.6 Sequencer: synthesis

The Sequencer joins the designed genome with a bird embryo and makes a dinosaur-embryo syringe.

#### At a glance

- **Fill four tanks.** Water, sugar, bone matter and plant matter.
- **Start the run.** The player inserts a bird-embryo syringe, checks the risk summary and presses Begin.
- **Watch it grow.** A glowing embryo picture fills from the bottom over 10 minutes.
- **Collect.** The output is a syringe with a dinosaur embryo that carries the genome.
- **Cancel is safe.** Cancel gives back the syringe and the unused ingredients.

#### Differences from the 2022 video

- The input is a bird-embryo syringe, not an empty test tube.
- The output is a dinosaur-embryo syringe, not a "Tyrannosaurus Test Tube".
- The tooltip shows the donor mix, edits, failure chance and gender. The video shows size, speed, colour hex codes and gender.
- It needs power.
- A Diamond Chip also speeds up synthesis. The spec gives synthesis no diamond chip.

#### Screen

- Same frame, screen style, screen motion and screen cost as F1.4.
- **Four corner groups:** Water top left, Sugar bottom left, Bone Matter top right, Plant Matter bottom right.
  - Each has a slot above its label and a long bar below it. The amount shows at the right of the label ("75%", "12/16").
  - The bar fills with the ingredient's colours. An empty bar is a dark track. A dot marks the end of the track.
  - A white tick on the bar marks what one run uses. Below its tick, a tank's label and tick turn amber, and its slot glows.
- **Status chip** top left: the missing input ("Add bone matter", "Insert a bird embryo"), "Ready", "Synthesizing 42%" or "Done".
- **Risk summary** top right: the failure chance and the gender ("Risk 14% · Male"). It shows before the player presses Begin.
- **Centre:** a large glowing outline of an embryo curled inside a DNA helix. It fills with bright cyan from the bottom up as the run goes, with a soft glow.
- **Top centre:** the "Begin" button, in the tab shape, under the top bar.
  - It is dim while an input is missing.
  - It is green with a soft glow when every input is in. Then it is the only thing that glows.
  - It reads "Cancel" while running.
- **Bottom:** input slot, a right arrow that fills cyan, output slot. Under the arrow the run time counts down ("9m 12s"). Tooltip "9m 59s (0%)".
  - The arrow has a plain fill, with no wave and no moving head.
- When the run ends, the output slot glows green and the message "Embryo syringe ready" shows.
- **Pop-ups** when a slot is clicked: "Insert Water", "Insert Bone Matter", and "Insert Syringe" in place of "Insert Test Tube".
- **Upgrade slots:** one outlined box "Upgrades" at the bottom left, under Sugar, holds the chip slot and the tank slot (F1.10).

#### Inputs

- Water (bucket or pipe), sugar, bone matter, plant matter, a bird-embryo syringe.
- The genome comes from the Edit tab.
- **Bone matter:** bone meal, or a bone block that counts as 9 bone meal.
- **Plant matter:** an item tag list in config. Leaves, saplings, wheat, kelp, grass, flowers, and the same items of other mods.
- The input slot accepts only a donor embryo syringe. A run starts only with a genome at or above the clone threshold, so a run cannot fail at the start.
- **Ingredients per run:** the task plan reads them from the video at 7:20-7:35 as config defaults. Playtests set them. The video bars fall during a run: Sugar 48 to 40, Plant Matter 60 to 58.

#### Output

- A syringe with a dinosaur embryo that carries the genome. The artist makes its sprite. Until then it is the Embryo Syringe with a pale yellow fill, as the embryo vials in the film.
- The syringe shows the species icon of the DNA test tube at the bottom left. A species with no icon yet shows none.
- Shift on the tooltip shows the breakdown: species, donor mix, edits, failure chance, gender ("may be random" below 80%).

#### Tiers

| Tier | Tank size | Water / each matter (buckets / items) | Run time (chip) | Power (chip) |
| --- | --- | --- | --- | --- |
| Base | 100% | 1 / 16 | 10 min | 20 FE/tick |
| Iron | 150% | 1.5 / 24 | 7 min | 30 FE/tick |
| Gold | 200% | 2 / 32 | 4 min | 55 FE/tick |
| Diamond | 250% | 2.5 / 40 | 2 min | 115 FE/tick |
| Netherite | 300% | 3 / 48 | – | – |

- Water fills in half-bucket steps.
- Netherite is a tank tier only. There is no netherite chip.
- It uses power only while it runs (F1.11).

#### Upgrade looks

Every upgrade changes the look.

- **Chips:** the 3 shared chips (F1.10). Chip tiers use the 4 chip cubes in the current model (`computer_chip01` to `04`, inside `mainBody`).
  - Chips that show behind the door: no upgrade 0, iron 1, gold 2, diamond 4. An empty socket shows its blue contact.
  - A developer moves the chip cubes into bones of their own, with no art change.
- **Tank tiers:** a texture swap on an existing bone. No new part.

#### Animation

- **When the run starts** (D930, `docs/mockups/2026-12-17-synthesis-start-animation-approved.mp4`): the rings and the embryo gather into a small, bright point while light runs in along the DNA helix. Then they open again, a faint ring spreads out, and the light goes down to the real progress. It takes about 3.5 s, calm and smooth, with no bounce or pulse.
- **While the run makes progress:** the embryo floats gently, the rings turn in cyan, and the embryo and the arrow fill. Before Begin and with no power, the embryo is still.
- Reduced motion shows the running state at once, with no float.
- Screen only. No model motion.

#### Sounds

- The Sequencer's start sound, working loop and power-down sound, and a done sound of its own. All are in the mod.
- Begin and Cancel: vanilla click.
- Each sound uses the Sequencer's own asset where one exists, and a generic lab sound for the rest. The artist also makes sounds of its own for each machine.

#### Faults and cancel

- With no power or a missing ingredient it stops and shows the reason (F1.10).
- Cancel gives back the bird-embryo syringe and the ingredients that the run did not use.
- A cancelled run uses no DNA from the drive.

#### Art needed

See Art list → Sequencer (Synthesis tab, sounds, computer pieces per chip tier, tank texture swap), Lab items (syringe with bird embryo, syringe with dinosaur embryo, netherite tank upgrade).

#### Today in the code

- Synthesis runs for 10 minutes with 500 mB of water and 8 each of bone meal, sugar and plant matter.
- It gives a test tube, and a crafting recipe makes the egg.
- Water tiers and the netherite tank do not match the spec.
- The diamond chip has a synthesis time of −1, so the Sequencer refuses it.

**Engineering:** backlog F1.6.

**Changed since last review:** A Diamond Chip cuts synthesis to 2 minutes. Bone blocks count as 9 bone meal. Cancel returns unused ingredients and uses no DNA. Power per chip tier set. The dinosaur-embryo syringe gets a new sprite. Tank amounts and a tick for one run. A low tank turns amber and its slot glows. Status chip and risk summary at the top. Tab-shaped Begin button that glows green when ready. Countdown under the arrow. Chip and tank slots on the tab. The arrow keeps a plain fill. A start animation, and an embryo that floats during the run.

---
### F1.7 Egg Printer

F1.7 is a 3D printer that builds an egg around the embryo, layer by layer, in front of the player.

#### At a glance

- **Build.** The player builds the printer from a base and three parts.
- **Load.** The player loads bone meal and the dinosaur-embryo syringe.
- **Print.** The needle sweeps back and forth over the platform. The species' egg grows from the bottom up for 10 minutes.
- **Output.** The unincubated egg and the empty syringe come out.
- **Idle.** An idle printer shows a ghost egg.
- **Failure.** One print in ten fails unless a Leveling Sensor is installed. The egg breaks with an effect and the embryo dies. The player gets a cracked artificial egg, the bone meal and the empty syringe.

#### Differences from the 2022 video

- The output is the unincubated egg. The video's crafting step that joins an artificial egg and a test tube (video 12:22-12:45) is removed. The artificial egg stays only as the failed-print result, the cracked artificial egg.
- The syringe carries a dinosaur embryo from synthesis. The video loads a bird-embryo syringe (video 11:38).
- The platform lowers only 0.5 px as the egg grows, because the current model has no more room below `Panel`. The original lowered it one egg length (6.5 px).

#### Building

Match the build order of video 11:12-11:33.

- **Order.** Base first. Then needle, platform and body in any order.
- **Dye.** The shell takes the colour, with the walls of the print chamber. The lid frame, the handles, the vents and the lights do not (F1.10).
- **Glass.** The window of the lid takes a dye of its own. With no dye it is clear, as today (F1.10).
- **Model.** The current model `egg_printer.geo.json`, texture `egg_printer.png`. Bones: `Printer` (root), `base`, `Panel` (platform), `Body` with `power_port` (cable port), `rail` (cross-rail) with `needle`, `Egg`, `Door` (glass lid).
- **Parts in the model.** Platform = bone `Panel`. The base, the cross-rail and the needle have bones of their own: `base`, `rail` and `needle`. `Body` is the case.

#### Screen

Match the screen of video 11:35-12:18.

- **Art.** The current `gui/egg_printer.png`, `bonemeal_bar.png` and `egg.png`. The status bar is at the far left (F1.10).
- **Left column, top to bottom.** Bone meal gauge, bone meal slot, syringe slot.
- **Centre.** A large egg picture. Thin progress lines along its top and bottom edges grow with the print (low confidence).
- **Right column.** Egg output slot on top, empty-syringe slot below. Tooltip "10m 0s (0%)".
- **Upgrade slots:** chip and Leveling Sensor, side by side under the egg picture. The status chip is at the top right. After a broken egg it says "Print failed" in red (D970, D975).

#### Inputs, outputs and numbers

| Aspect | Value |
| --- | --- |
| Inputs | Bone meal and a dinosaur-embryo syringe |
| Outputs | Unincubated egg and the empty syringe |
| Failed print | Embryo dies. Cracked artificial egg and the empty syringe come out. The bone meal stays in the gauge |
| Bone meal | 16 per egg, so a stack of 64 prints 4 eggs. Config value |
| Time | 10 min. Iron chip 8 min, gold 6 min, diamond 4 min |
| Failure chance | 10 % without the Leveling Sensor, 0 % with it |

#### Upgrades

- The Leveling Sensor sets the break chance from 10 % to 0 %.
- Chips (the 3 shared chips, F1.10) set the time.
- Each upgrade changes the look. The chips and the sensor each get a texture swap on an existing bone. No new part.

#### Power and light

- It uses power only while it prints: 20 FE per tick at base tier. Iron chip 26, gold 37, diamond 58 FE per tick.
- The Leveling Sensor costs no extra power (F1.11).
- The green and red lamps and the 2 by 3 panel of the current texture glow whenever the printer has power. They animate while it prints.

#### Animations

Match the print motion of video 11:46-12:01.

- **Needle raster.** While it prints, the needle moves along X on the cross-rail, and the cross-rail moves along Z on the side rails.
  - Each moves 2 px each way as a triangle wave.
  - X makes one back-and-forth per 20 ticks. Z makes one per 4 ticks.
  - Both rest in the centre when idle.
- **Platform.** Bone `Panel` lowers with progress while a job runs or an egg waits in the output. It lowers 0.5 px at most.
- **Egg.** The species' egg model (F1.9) with the printed texture builds from the bottom up on the platform as the print goes. The cut face is solid cream (#F7F1DD). At the end the egg rests on `Panel`.
- **Idle.** With no job and no egg in the output, the platform shows a ghost egg: the plain egg of the printer model, 35 % solid (D972).
- **Lid.** Bone `Door` turns 60 degrees about X on its hinge, pivot [8, 16.62, 7.17] (the back top edge). It stays open while any player has the screen open or an egg waits in the output.
- **Smoothing.** Each part moves smoothly to its new position in half a second.

#### Effects and sounds

- **Failed print.** The egg on the platform plays an egg-break effect.
- **Sound events.** Start, print loop, finished, egg breaks, lid open, lid close and power-down. The lead picked start, finished, lid open and lid close by ear (D976, D978).
- **Sound assets.** Each sound uses the printer's own asset where one exists, and a generic lab sound for the rest. The artist also makes sounds of its own for each machine.

#### Failure

- 10 % chance of a failed print without the sensor.
- With no power it stops and shows the reason.

#### Art needed

See Art list → Egg Printer (models, texture swaps, ghost egg, animations, sounds, screen) and Lab items (machine part sprites, Leveling Sensor). Also Eggs and hatching (printed egg textures, egg-break effect, egg sprites).

#### Open questions

- Which existing bones take the texture swaps for the chips and the Leveling Sensor? The artist proposes them, and the lead approves them.

#### Today in the code

- The build, the print, the failed print, the screen, the dyes, the idle look, the sounds and the recipes are in the code.
- The platform, the needle, the cross-rail and the lid move, the egg grows on the platform, and the lamps, the screens and the meters run while it prints.
- An installed chip or Leveling Sensor does not change the look yet. That art waits for the artist.
- Nobody has seen the new printer in the game yet. It waits for the shared in-game round.

**Engineering:** backlog F1.7.

**Changed since last review:** The player can dye the shell and, apart from it, the glass of the lid (D539). Output is the unincubated egg. A failed print gives a cracked artificial egg. Platform lowers 0.5 px. Chips and sensor get texture swaps, no new part. 16 bone meal per egg. Power draw per tier set. Lamps glow whenever powered and animate while printing. Chip and Leveling Sensor slots on the screen.

---

### F1.8 Incubator

F1.8 is a warm nest under a glass lid where a robot arm turns the eggs until they are ready to hatch.

#### At a glance

- **Build and feed.** The player builds the incubator from its parts, adds leaves as plant matter and keeps it powered.
- **Lamp.** Its built-in lamp is the base bulb. Bulbs make it faster and brighter.
- **Place eggs.** The player drags each egg to a spot on the bed in the screen.
- **Turning.** Every 5 minutes each egg gets a turn. The lid opens, the arm reaches the real egg, rolls it over and folds back.
- **Stall.** Without power or plant matter it stops. An egg stalled for 5 minutes dies.

#### Differences from the 2022 video

- It needs power and plant matter, and a stalled egg dies. The video shows none of this.
- Incubation can fail from genome risk. The video shows no failed incubation.
- The hot bulb takes 15 minutes. The narrator says "50 minute" at video 14:28, a speech error.
- Each egg turns every 5 minutes. The original used a timer of about 30 s that each player saw differently.
- The build has no lift part. The current model has no lift post, and the lid lifts without one. The video builds a lift (video 12:45).

#### Building

Match the build of video 12:34-12:54, without the lift.

- **Parts, in order.** Base, nest, lid, arm base, arm. 5 parts. Only placed parts show.
- **Arm side.** The arm sits on the left as the player faces it.
- **Model.** The current model `incubator.geo.json`, texture `incubator.png`. Bones:
  - `body`, `nest`, `arm_base`.
  - `cover`: glass dome, lamp cap, two small tabs on one edge.
  - The arm chain `RoboticHand1` to `RoboticHand6` with a two-finger claw.
- **Glass.** It stays see-through with shaders. The dome takes a dye of its own (F1.10).
- **Dye.** The pedestal, the arm base and the lid cap take the colour. The arm, the nest, the screen, the vents and the red button do not (F1.10).
- **Nest.** An empty bed: a tray with no wool and no hay. Eggs lie at half size.
- **Port.** A cable port on the back of the pedestal.
- **Leaves.** The raised leaves of the nest show only while plant matter is in. The bed stays empty until the player fills it with plant matter.

#### Screen

Match the screen of video 12:50-13:32.

- **Art.** The current `gui/incubator.png`. Status bar on the left (F1.10). Player inventory below.
- **Bed pane.** One large pane at the top. Eggs show as small egg markers at their real bed spot.
- **Plant matter.** Bottom left of the pane: a plant icon (a sprout outline when empty), the plant matter count and a long bar. Adding leaves plays a small icon and bar animation.
- **Bed fill.** The bed in the pane fills with plants as plant matter goes in, as in 1.12: bare wood when empty, then dark green, then leaves when full. It empties as the plant matter drains.
- **Placing.** A small square under the held egg is green with a check where the egg can go, and red with a cross where it cannot. The bed keeps its own colour. A placed egg can be dragged to a new spot.
- **Egg tooltip.** Name, progress %, time left, "Press shift for DNA breakdown". Time left stops at 0.
- **Upgrade slots:** bulb and container (F1.10), at the bottom right of the bed.

#### Inputs and outputs

- **Inputs.** Unincubated eggs placed by the player. Plant matter from the plant matter tag list of F1.6. Power.
- **Lamp.** The built-in lamp is the base bulb. The machine runs with no bulb item. A bulb item is an upgrade.
- **Outputs.** Incubated eggs, taken from the bed.

#### Capacity and timing

The bed holds 9 eggs from the start.

| Container | Plant matter |
| --- | --- |
| None | 100 |
| Small | 150 |
| Large | 200 |

| Lamp | Time | Per % | Power (FE per tick) | Light level |
| --- | --- | --- | --- | --- |
| Base lamp | 30 min | 18 s | 20 | 9 |
| Warm bulb | 25 min | 15 s | 25 | 11 |
| Warmer bulb | 20 min | 12 s | 33 | 13 |
| Hot bulb | 15 min | 9 s | 46 | 15 |

- Every species takes 30 minutes at the base lamp. The time is a config value, and playtests tune it.
- Plant matter drains per machine, not per egg. The rate is a config value, and playtests set it.
- It needs power to run. Containers cost no extra power (F1.11).
- It gives block light whenever it has power, also with no egg. The light level follows the lamp tier in the table.

#### Lamp glow

- The lamp texture glows in its bulb colour whenever the Incubator has power, also with no egg.
- Colours: warm white for the base lamp, yellow for the warm bulb, orange for the warmer bulb, red-orange for the hot bulb. These are placeholders. The artist sets the final colours.
- Vanilla block light has no colour. The colour shows only in the lamp texture.

#### Upgrades

- The bulb changes the lamp glow: an emissive texture per tier on the lamp cap of `cover`, with no new part.
- Every upgrade changes the look. Containers get a texture swap on an existing bone. No new part.

#### Animations

Match the lid and arm of video 13:36-13:46.

- **Lid.** Bone `cover` lifts straight up 16 px, one block.
  - It is up while a player has the screen open, while the arm works, and until it is back beside the lid.
  - It is fully up before the arm reaches.
  - Each lift and each lowering takes 1 s with a sine ease.
  - The two small tabs on one edge of the lid do not change the lift.
- **When.** Each egg is due for a turn 5 minutes after its last turn, counted while it incubates.
  - The arm visits every egg. When any egg is due, the lid opens, and then the arm turns to the egg that waited longest.
  - The game remembers each egg's last turn over a save and reload.
- **Reach.** The arm reaches the real egg wherever it lies, with no preset positions. Eggs lie at random tilts that show where the claw grips.
- **Turn.**
  - `RoboticHand1` turns the arm to the egg about Y.
  - `RoboticHand2` (shoulder) and `RoboticHand3` (elbow) reach as a two-link arm with 10 px links.
  - `RoboticHand4` (wrist) points the hand at the egg and rolls the egg over in about 2.5 s. Then the arm lets go.
  - About 8 s for the first egg and 5.5 s for each next egg. After the turn, the `RoboticHand1` turn gives a small settle shake.
- **Next egg.** The arm lifts its claw, goes across, comes down on the next due egg and repeats. The roll direction flips each time.
  - When no egg is due, the arm folds back home.
  - If the player takes the egg away, the arm goes home at once.
- **Speed.** Every arm move runs at an even speed. No ease in or out.
- **Claw.** The two fingers `RoboticHand5` and `RoboticHand6` turn about Y in opposite directions. They open while the arm reaches, close to grip, and open at release.

#### Sounds

- **Events (proposal, lead decides).** Arm move, heater hum, lid up and down, egg placed, egg done.
- **Assets.** Each sound uses the Incubator's own asset where one exists (the arm move), and a generic lab sound for the rest. The artist also makes sounds of its own for each machine.

#### Failure

- Without power or plant matter, incubation stops. The screen shows "No power" or "No plant matter".
- An egg stalled for 5 minutes dies. Config value. A dead egg, and a failed one, leaves a Cracked Artificial Egg at its spot.
- Incubation failure rolls at 100 % from the genome risk.

#### Art needed

See Art list → Incubator (models, texture swaps, animations, sounds, screen), Lab items (bulbs, container upgrades, machine part sprites).

#### Open questions

- Which existing bone takes the texture swap for the containers? The artist proposes them, and the lead approves them.

#### Today in the code

- It holds 3 eggs only, because the container upgrades are plain items.
- 18 s per %, with bulbs at 15, 12 and 9 s. Plant matter 64, 128 and 192. No power draw.
- It gives light only while it incubates.
- The arm, the lid and the eggs never move or show. The renderer only shows or hides `nest`, `cover`, `arm_base` and `RoboticHand1`.

**Engineering:** backlog F1.8.

**Changed since last review:** The bed holds 9 eggs. The containers raise the plant matter limit, and the plant tanks go. The arm is longer, the lid lifts one block, and the eggs draw at half size. A dead egg leaves a Cracked Artificial Egg. The player can dye the body and, apart from it, the glass dome (D539). 5 parts, no lift. Empty nest bed. Built-in lamp is the base bulb. Each egg turns every 5 minutes. Claw fingers move. Power and light per bulb tier set. Stalled eggs die. Lamp glows and gives light whenever powered, also with no egg. Lamp colour per bulb tier set. Bulb, container and plant tank slots on the screen.

---

### F1.9 Eggs and hatching

F1.9 gives each kind of dinosaur a real egg that rocks while it incubates, cracks on the ground, and hatches a baby that nobody has seen before.

#### At a glance

- **Egg models.** Each species has its egg model from the asset repo, with a printed or a natural texture.
- **Incubation.** In the incubator each egg rocks now and then.
- **Hatch.** The player places the incubated egg on the ground. An egg that will hatch starts to shake at once, then shakes harder and cracks in stages. One that will fail lies still and whole.
- **Baby.** 60 s after placing, a baby steps out at the start of its growth.
- **Physics.** Dinosaurs can push a placed egg.
- **Variation.** The hatch rolls the clone's own variation and can fail.

#### Differences from the 2022 video

- The video spawns an adult at once on right-click (video 15:05-15:15). Beta places an egg that shakes, cracks and hatches a baby.
- A hatch can fail.
- In the video, each clone's look comes only from its edits. Beta adds a random roll at hatch.
- Eggs rock while they incubate. The video and the original have no egg wobble.

#### Egg models and items

| Species | Egg model (asset repo folder) |
| --- | --- |
| Brachiosaurus | `round` |
| Tyrannosaurus | `tyrannosaurus` |
| Triceratops | `tall_3` |
| Gallimimus | `normal` |
| Velociraptor | `velociraptor` |
| Dilophosaurus | `velociraptor` |

- **Natural egg.** One texture per species, in the colours of its species on the shared model.
- **Printed egg.** It has a QR-code mark. One texture per egg model, 5 in total, plus a species tint in code.
- **Placed egg.** It is an entity, not a block. Dinosaurs can push it.
- **Sprites.** The unincubated egg and the incubated egg have their own sprites.
- **Tooltip.** Species, donor mix, the player's edits, chance of incubation failure, chosen gender ("may be random" below 80%). No rolled traits. In the incubator it also shows progress % and time left (video 13:00).

#### Animations and timing

- **Wobble while incubating.** Each egg rocks gently side to side (about 4°) at a random moment every 30 to 90 s. The egg in the claw does not rock.
- **Lab egg.** 60 s from placing to hatching. The shake starts at once, with no wait before it.
- **Natural (nest) egg.** It waits 3 in-game days (72,000 ticks) after laying. Then the 60 s shake starts.
- **Chirps.** A nest egg chirps for the last 5 minutes before it shakes, and a placed lab egg chirps while it shakes. It is the quiet sound of its hatchling (D862).
- **Before hatch.** The placed egg shakes, then cracks, in 3 stages of 20 s. Each stage rocks harder.

| Stage | Seconds | Rock interval | Look |
| --- | --- | --- | --- |
| 1 | 0 to 20 | Every 4 s | Whole egg |
| 2 | 20 to 40 | Every 2 s | First crack |
| 3 | 40 to 60 | Every second | Second crack and shell chips |

#### Hatch success

- Hatch success is a separate roll from incubation failure.
- A lab egg uses the lab hatch rate of its species. The species data holds it, apart from the nest rate. Config values, and playtests tune them.
- A nest egg uses the nest hatch rate of its species (F2.22). Config values.

| Species | Lab hatch start value | Nest hatch rate |
| --- | --- | --- |
| Tyrannosaurus | 75 % | 6 % |
| Velociraptor | 95 % | 25 % |
| Dilophosaurus | 95 % | 16 % |
| Gallimimus | 95 % | 15 % |
| Triceratops | 75 % | 11 % |
| Brachiosaurus | 75 % | 6 % |

- The lab start values go by size: 95 % for small species, 75 % for large species.

#### The hatchling

- A baby at the start of growth.
- The hatch rolls the clone's variation: stats within ± 8 % (D725), size by gender weights, layer colours, and its pigment genes: about 1 clone in 20 shows a condition (D940).
- Two unedited clones of one species are nearly alike. Edits, donors and breeding make the visible differences.
- The hatchling has no owner. It stays wild until a player tames it.

#### Effects and sounds

- **Effects.** Crack overlays per stage. Shell particles at the hatch.
- **Sounds.** Rock tap, crack per stage, hatch, broken egg. The 2020 board card "Egg" lists sounds and gives no names.

#### Failure and edge cases

- A failed hatch leaves a broken egg that stands until a player hits it. It drops 1 Cracked Artificial Egg (D893).
- A failed nest egg is different: it cracks open, drops tissue and vanishes (F2.22).
- With no room for the baby, the egg waits and retries every 5 s. It tells players within 8 blocks on the action bar.
- A player who breaks a placed egg gets the egg item with its genome. An explosion or an attack destroys the egg and its genome (D893).
- An egg whose time passed while its chunk was unloaded hatches when the chunk loads.

#### Art needed

See Art list → Eggs and hatching (egg models per species, natural and printed egg textures, crack stages, wobble and shake, sounds, shell particle, egg sprites), each species (Sprites: species icon). The nest uses vanilla blocks (F2.22).

#### Open questions

- Egg models: the artist questions on the asset repo eggs are in the Art list (question 9). Example: the `normal` and `velociraptor` models have the same cubes, so the Gallimimus and raptor eggs have one shape.

#### Today in the code

- Right-clicking an incubated egg spawns an adult dinosaur at once.
- No egg model, no wobble, no hatch roll, and growth never starts.

**Engineering:** backlog F1.9.

**Changed since last review:** Egg models per species from the asset repo. Printed egg textures per model with a species tint. Lab hatch start values by size. Nest eggs wait 3 days, and a failed nest egg drops tissue. Hatchlings are wild. Clone stats vary by ± 8 %.

---

### F1.10 Machine building, upgrades, linked tabs, faults

F1.10 sets the shared rules for every lab machine: it is built from parts, upgraded by hand, linked by screen tabs, and says clearly why it stopped.

#### At a glance

- **Build.** The player crafts each part and right-clicks it onto the base in order. The model grows piece by piece.
- **Upgrade.** The player right-clicks upgrades onto a machine, or puts them in its upgrade slots, and the machine looks different.
- **Dye.** The player dyes each machine, and the glass of a machine takes a colour of its own.
- **Tabs.** With machines linked, the player moves between their screens with tabs and never closes the window.
- **Faults.** A stopped machine puffs smoke, goes dark and names the problem.
- **Screens.** A machine screen closes when the machine is broken or the player is more than 8 blocks away (D434).

#### Differences from the 2022 video

- Tabs between linked machines are new. The video opens each machine on its own.
- Power, faults and warnings are new.
- Every part and upgrade has a survival recipe. The video uses the creative inventory.

#### Building

- Each machine is built from crafted parts in a set order, by right-clicking each part onto the machine. Each placed part shows as a bone of the current model.
- An unfinished machine opens no screen. A use shows "Add the <part> first" above the hotbar.
- An unfinished machine runs no task. It takes no items, fluid or energy from hoppers, pipes or cables.
- Orders per machine are in F1.3, F1.4, F1.7 and F1.8.
- Part names follow the video: Base, Needle, Platform, Body (Egg Printer). They do not use the design doc's Chassis, Lid, Printer Frame and Dome.
- **Creative items.** The Processor, the Sequencer, the Egg Printer and the Incubator each have two creative-only items. Each item places the whole machine.
  - Assembled: all parts, no upgrades.
  - Max-upgraded: all parts, with every upgrade the machine takes, at its best tier. Example: the Incubator holds the hot bulb and the large container, and the Egg Printer holds the Leveling Sensor.
  - Both arrive with full stored energy. The Processor also arrives with a full water tank.
- Parts can be reused to build another machine. Breaking any part drops every item once.
- The hitbox matches the model. Breaking one machine never breaks its neighbours.
- Break particles use the machine texture and are fewer than today.

#### Upgrades

- **Install.** Right-click the machine with the upgrade item, or put the item in its upgrade slot on the machine screen. Both ways do the same. Replacing an upgrade gives the old one back. Example: a gold chip over an iron chip returns the iron chip.
- **Upgrade slots.** Every machine screen has one slot for each upgrade that the machine takes.
  - Processor: tank and chip (F1.3).
  - Sequencer: chip and tank, on the Synthesis tab (F1.6).
  - Egg Printer: chip and Leveling Sensor (F1.7).
  - Incubator: bulb and container (F1.8).
  - A slot takes only its own upgrade. With the slot empty, the machine works at its base tier.
  - The screen design of each machine sets where its slots go.
- **Look.** Every upgrade changes the look, with no new part. The Processor tanks and the Sequencer chips use parts of the current models. Every other upgrade gets a texture swap on an existing bone.
- **Chips.** 3 shared chip items (iron, gold, diamond). Each fits the Processor, the Sequencer and the Egg Printer.
- **Cap.** At most 3 upgrades per machine. No machine has more than 3 upgrade slots today, so the cap limits nothing. No upgrade blocks another.

#### Dye and glass

The approved look is `docs/mockups/2026-12-08-machine-dye-and-glass.png`. Each machine on all 16 dyes: `docs/mockups/2026-12-08-dyes-<machine>.png`, and `docs/mockups/2026-12-08-dyes-<machine>-glass.png` for the glass.

- **Machines.** Fossil Processor, Sequencer, Egg Printer, Incubator, Basic Generator and Large Generator. The Creative Generator and the feeders take no dye.
- **Dye.** Right-click with any of the 16 vanilla dyes. It uses one dye, and none in creative. The same colour again uses nothing. A dye never opens the screen.
- **Where the player clicks.** A dye on the glass colours the glass. A dye on any other part colours the body. The two colours are apart, and each machine keeps both.
- **Glass.** The Egg Printer and the Incubator have glass. Dyed glass is about 30 % solid, so the eggs stay easy to see (start value, tuned in game).
- **Clear it.** Right-click with a wet sponge removes the colour of the part that the player clicks. The sponge stays wet and is not used up.
- **Paint only.** The dye never colours a screen, a screen frame, a control panel, a vent, a light, a hazard stripe, a sign or a logo.
- **Lights stay easy to see.** A light on a body of its own colour changes its shade:

| Lights | On this dye | New shade | Machines |
| --- | --- | --- | --- |
| Red | Red | Light orange | Egg Printer |
| Yellow and amber | Yellow | Dark amber | Egg Printer |
| Green | Green | Bright green | Egg Printer |
| Green | Lime | Bright green | Large Generator (the two port lamps) |
| Blue | Light blue | Royal blue | Egg Printer, Incubator |
| Blue | Cyan | Royal blue | Egg Printer |

#### Power

- A machine with no power stops. A machine that does no work uses no power.
- A machine's own buffer covers short gaps only. With no power coming in, a machine runs at most 5 s on its charge, then stops and shows "No power".
- Only chips and bulbs cost extra power. Each run of a faster tier costs more energy:

| Tier | Upgrades | Extra energy per run |
| --- | --- | --- |
| 1 | Iron chip, warm bulb, SSD | 5 % |
| 2 | Gold chip, warmer bulb | 10 % |
| 3 | Diamond chip, hot bulb | 15 % |

- Filters, the Leveling Sensor, containers and tanks cost no extra power.
- Power enters through any block of a machine. A generator or a conduit can touch any part (D276).

#### Screen

- **Tabs.** Tabs link the screens of linked machines. Linked machines are all machines on one conduit or generator network. The screen stays open on a switch.
- **Tab icons.** Bone (Processor), DNA (Sequencer), egg (Egg Printer), nest (Incubator). Each has an active and an inactive look. The 8 tab sprites exist in the assets repo.
- **Tab position.** A row of tabs along the top-left outside edge, in chain order, like vanilla creative tabs.
- **Far tab.** A linked machine more than 8 blocks away has an inactive tab with the tooltip "Too far". The tab is grey and sits a little lower than the other tabs, so colour is not the only cue.
- **Status bar.** The green bar outside the left edge of every machine screen (video 1:07, 2:53, 11:38, 12:50). The green height is the stored energy. A red tick at the top shows that the machine runs.
- **Vanilla behaviour.** The world behind darkens like vanilla screens. Screens survive a window resize. Shift-click works.
- **Hover box.** Looking at a machine for a quarter second shows a small box near the crosshair, for example "Working 42 %" or the fault. It also lists the installed upgrades. The box has a Nublar frame in the Sequencer style, not the vanilla tooltip frame.
- **Status display.** A panel floats above each machine.
  - It has one progress bar per task: processing, sequencing, synthesis, printing. The Incubator has one bar per egg.
  - A dot at the left of the panel shows powered or unpowered.
  - The panel has a Nublar frame in the Sequencer style. The bars and the text sit on it.
  - The panel shows within 12 blocks of the player. The range is a client config value.
  - A client key and a client config switch turn the panels off and on. The switch changes only the view of that player. The key has no default binding.
- **Power symbol.** The status panel above the machine shows a powered or unpowered dot. The machine body shows no symbol. The two icons differ in shape, not only in colour.
- **Widget look.** Sliders, dropdown arrows, buttons, text boxes and scroll bars on every machine screen use Nublar sprites. Each machine screen has its own set, in the colours and shapes of its own screen texture and approved mock-up (D513).
  - The Sequencer set uses slanted cyan and dark-blue bars. Its buttons take the 45° tab shape of the Sequencer frame, or 45° cut corners.
  - Other machine screens never use Sequencer elements (cyan frames, slanted bars, tab trapezoids).
  - No widget has round ends.
  - Until that art exists, sliders and dropdown arrows use the vanilla 26.2 sprites, and buttons and text boxes use plain code-drawn frames.

#### Faults and effects

- A stopped machine shows the reason in the status chip of its screen: no power, output full, no filter, no plant matter, no egg, species missing.
  - A missing input shows as the next input ("Insert a filter"), not as a second message.
  - No machine screen has a warning tab or another message outside its frame (D531).
- **Chip colours** on every machine screen (D533):
  - Red: the machine stopped and no item is missing ("No power", "Output full").
  - Amber: the player must add something ("Insert a filter", "No plant matter").
  - Blue: the machine works. Green: the run is done.
  - Each chip also has an icon and a text, so colour is never the only cue (D354).
- There is no "No bulb" fault, because the Incubator's built-in lamp is the base bulb (F1.8).
- **Several faults.** The hover box, the status panel and the status chip show the first in this order: no power, then setup (species missing, no filter), then input (no input, no plant matter, no egg), then output full.
- **Power loss.** 3 puffs of vanilla large smoke over 1 s, and the lights and screens go off. The housing gets only a little darker (D540). One puff when it starts again.
- The working look stops 3 s after work stops.
- **Powered glow.** On the Processor, the Sequencer, the Egg Printer and the Incubator, these texture regions glow: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid.
  - They light whenever the machine has power. They animate while the machine works.
  - The Processor model stays still. A texture animation is not model motion.
  - The Incubator lamp follows its own colour rule (F1.8).

#### Performance

- With the four lab machines at work, the server tick grows by less than 2 ms.
- With the lab in view, the client keeps at least 90 % of its frame rate.
- Both values compare with the same world without the machines, on the developer's own PC. The tick time is the F3 integrated-server value: the median of three readings one minute apart.
- Each machine package meets this gate for its machine. BH.1 measures the whole park.
- This is the starting gate. It is tuned after the 26.2 machines are measured.
- The machine package states the measuring method in its task plan (D285), because F3 shows whole milliseconds.

#### Sounds

- No shared machine sound: no sound for a placed part, an installed upgrade, a power loss or a power return. The base part plays the normal block place sound.
- Each machine may get its own part-placed and upgrade-installed sounds from the artist, in its own package (D470). Until they exist, the normal block place sound plays.
- Tab switch: vanilla click.

#### Art needed

See Art list → Machine shared parts (linked-machine tabs, pop-up slot dialog, status bar, power symbol, status panel, hover box frame, the Nublar widget kit), Lab items (machine part sprites), and the glow mask of each machine.

#### Today in the code

- Only the Incubator assembles part by part.
- No tabs, no fault smoke. Break drops are incomplete.
- The machines cause visible lag in the lead's playtest of 2026-10-24.

**Engineering:** backlog F1.10.

**Changed since last review:** Every machine takes a dye, its glass takes a dye of its own, and a wet sponge clears both (D539). No warning tab: the status chip names the fault (D531), in red when the machine stopped and no item is missing (D533). A machine screen closes when the machine is broken or the player is more than 8 blocks away (D434). Part names follow the video. 3 shared chips. Upgrades change the look with no new part. Extra power only for chips and bulbs. No "No bulb" fault. Two creative items per machine: assembled and max-upgraded, both with full energy. Status panel above each machine, 8 blocks, per-player toggle. Glow regions set for all four machines. Machine performance gate set. Nublar widget look for sliders, dropdown arrows, buttons, text boxes and scroll bars, one set for each machine screen in its own colours and shapes; only the Sequencer uses its cyan bars and tab-shaped buttons. No widget has round ends. Upgrades also go in through upgrade slots on every machine screen. Status bar: green = stored energy, red tick = running. Tabs in a row at the top-left edge; a far tab is inactive. Nublar frames for the hover box and the status panel. Fault order set. An unfinished machine opens no screen. Fault smoke is vanilla large smoke. The status display key is unbound. No shared machine sound.

---

### F1.11 Lab power

F1.11 is the lab's power: a fuel-burning Basic Generator and a power conduit run the whole lab.

#### At a glance

- **Fuel.** The player builds a Basic Generator and feeds it coal or any other furnace fuel.
- **Look.** Its flame glows, smoke rises and it lights the room while it burns.
- **Conduit.** A thin conduit cable carries the power to the machines.
- **Draw.** Machines draw power only while they work, and faster chips draw more.
- **Out of fuel.** The generator gives what its buffer holds. Then each machine runs a few seconds on its own charge, stops and says "No power".
- **On and off.** The player switches a generator off and on.
- **Not in Beta.** No comparator output and no power meter block.

#### Differences from the 2022 video

- Power is new. The video machines run with no power source.

#### Building and fuel

- **Basic Generator.** One block. **Dye:** the black frame takes the colour. The control panel, the side vents and the yellow handle do not (F1.10).
- **Power conduit.** The mod's own thin cable block. Other mods' energy cables also work. Until an artist makes its look, an agent-made plain cable on the vanilla copper texture stands in.
- **Fuel.** Any furnace fuel, burned at the furnace rate. One coal lasts 80 s. It burns while it has fuel, also with no load.
- **On and off.** A button on the generator screen, or sneak + right-click on the block, switches the generator. An off generator burns no fuel and shows no flame, light or smoke. Its stored energy still goes to the network until it is empty.

#### Output and network

- The Basic Generator makes 200 FE per tick while it burns. Its buffer holds 20,000 FE, 5 s of full output.
- It sends energy to conduits, machines and other mods' cables. Other mods' cables can take its full output.
- Each tick, the running machines get their draw first. The power left over charges the machine buffers. The generator keeps in its own buffer only what is left after that.
- One Basic Generator runs all four machines at base tier plus a first paddock of about 10 fence posts. A post draws 10 FE per tick.
- **Overload.** When the demand on a network is more than its supply, the generator trips and stops. It stays off until the player removes load or adds a generator, or, from F3.1, brings in enough outside power.
- **Conduit capacity.** A network has no capacity limit. It carries all the energy that its generators make.
- **Outside cables.** Other mods' cables connect to generators, machines and the Dinosaur Feeder (D515). From F3.1 a Power Cable also accepts outside power (see Power grid → Other mods). Posts and pylons accept no outside cables.

#### Saving and unloaded chunks

- Generators and machines keep their stored energy over a reload.
- While a generator's chunk is not loaded, its fence keeps its last power state.
- When the chunk loads, the generator burns fuel for the time that passed. No forced chunk loading. The machines get the work that this fuel paid for, and their buffers end as in a lab that stayed loaded (audit 426).

#### Screen, look and sounds

- **Screen.** A steel housing with a fuel slot and a lightning-bolt meter. The bolt fills with the output and pulses while the generator makes power; it is grey with a slash when off and red on overload. The screen also shows the stored energy, the load, the state and fuel time, and an On/Off switch (D512).
- **Animation.** The original has none. The flame glows while it burns. A smoke puff rises every 2 s (proposal, lead decides).
- **Light.** Light level 13 while it burns, like a lit furnace.
- **Creative Generator (creative only).** A plain cube, as in 1.12.2. It uses the five 1.12.2 coal generator textures: top, bottom, front, left and right.
- **Hover box.** Always on. A client setting hides it. It shows the state ("Burning", "Idle", "No fuel", "Off" or "Overload" in the fault colour; "No fuel" comes with F3.1, D1007), the load ("Load: 180 / 200 FE/t", and with F3.1 also the total with the parts that are not loaded, D1008) and the fuel time left ("Fuel: 1:20").
- **Sounds.** Run loop, ignite, fuel out (events: proposal, lead decides). The generator gets sounds of its own.

#### Failure

- Out of fuel, the generator runs on its buffer for about 5 s.
- Then each machine runs on its own charge for at most 5 s. It then stops and shows "No power", whatever charge it holds.
- So "No power" shows up to about 10 s after the fuel ends.
- The fence lamps fade post by post over about 2 s (F3.1).

#### Power numbers

All values are config values, and playtests tune them.

| Value | Basic Generator | Large Generator (F1.11b) |
| --- | --- | --- |
| Output while it burns | 200 FE per tick | 800 FE per tick (4 ×) |
| Buffer | 20,000 FE (5 s) | 80,000 FE (5 s) |
| Burn rate | Furnace rate: coal 80 s | Half the furnace rate: coal 160 s |
| Energy per coal | 320,000 FE | 2,560,000 FE |
| Coal per in-game day | 15 | 7.5 |
| Posts it runs with no other load | 20 | 80 |

Machine draw in FE per tick, with the run time in brackets. Machines draw only while they work. A faster tier draws base × speed × run-cost factor. The factor is 1.05, 1.10 or 1.15, so each run costs 5, 10 or 15 % more energy. Burn times are the vanilla furnace burn times. The config sets the generator output and buffer.

| Machine | Base | Tier 1 (iron chip, warm bulb, SSD) | Tier 2 (gold chip, warmer bulb) | Tier 3 (diamond chip, hot bulb) |
| --- | --- | --- | --- | --- |
| Fossil Processor | 20 (4 min) | 28 (3 min) | 44 (2 min) | 92 (1 min) |
| Sequencer: synthesis | 20 (10 min) | 30 (7 min) | 55 (4 min) | 115 (2 min) |
| Sequencer: sequencing | 20 (Hard Drive, 20 s) | 42 (SSD, 10 s) | – | – |
| Egg Printer | 20 (10 min) | 26 (8 min) | 37 (6 min) | 58 (4 min) |
| Incubator | 20 (30 min) | 25 (25 min) | 33 (20 min) | 46 (15 min) |

- Lab peaks with all four machines at work: 80 FE per tick at base, 169 at tier 2, 311 at tier 3.
- Starter park: 4 base machines (80) and 10 low-security posts (100) need 180 of the 200 FE per tick.
- A second paddock of 10 posts with the lab at work needs 280 FE per tick. The Basic Generator trips.
- One Large Generator runs about 48 posts beside a tier 3 lab, and 72 beside a base lab.

#### Art needed

See Art list → Lab power (Basic Generator, Creative Generator, flame glow and smoke, generator sounds, conduit).

#### Today in the code

- A coal generator gives 0.2 FE per tick (4 FE each second) and loses its energy on reload.
- Machines only pretend to draw power, so nothing uses it. No conduit exists.
- A placed Creative Generator shows the missing-texture cube. It has no blockstate, model or texture.

**Engineering:** backlog F1.11 (machine power).

**Changed since last review:** The player can dye the Basic Generator (D539). Basic Generator makes 200 FE per tick with a 20,000 FE buffer. Overload trips the generator. Conduits have no capacity limit. Catch-up burn on chunk load. Machine draw per tier set. The Creative Generator is the 1.12.2 cube with the five 1.12.2 coal generator textures. Leftover power charges the machine buffers first. A machine runs at most 5 s on its own charge. The player can switch a generator off and on. The hover box shows load and fuel time.

---

### F1.12 Lab recipes and advancements

F1.12 makes every lab item craftable in survival, and its advancements guide the player from the first fossil to the first hatch.

#### At a glance

- **Recipes.** The player crafts every part, upgrade and tool from vanilla materials. Better tiers cost better metals.
- **Advancements.** They pop up at each step of the chain.
- **Species milestones** (D493). Each species has three advancements: first hatched, first raised to adult and first tamed. First tamed comes with taming in Release 1 (R04).
- **Goal.** A new player can reach a hatched baby with no creative mode and no trades.
- **Unlock.** The recipe book unlocks the lab parts when the player picks up the first fossil or amber.

#### Differences from the 2022 video

- All lab items have survival recipes. The video uses the creative inventory.
- The unincubated egg crafting recipe (video 12:22-12:45) is removed.

#### What has a recipe

- Every lab block, part, upgrade and tool has a recipe from vanilla materials. No part comes only from loot or trades.
- **Lab recipes:**
  - 17 machine parts: Processor 4, Sequencer 4, Egg Printer 4, Incubator 5.
  - Tank upgrades: iron, gold, diamond, netherite.
  - 3 filters, 3 shared chips, Hard Drive, SSD.
  - Syringe, test tube.
  - 3 bulbs, 2 container upgrades, Leveling Sensor.
  - Basic Generator, power conduit, fossil pouch.
  - No Identification Tag.
- **No recipe.** The two creative items of each lab machine, assembled and max-upgraded (creative only), fossils and amber (world drops), machine outputs (tubes, filled syringes, eggs, the cracked artificial egg).
- **Bone meal.** A cracked artificial egg crafts into 3 bone meal (D974).
- **Ids.** `basic_generator` replaces `coal_generator`. A `*_base` part item starts each machine in survival.

#### Materials and cost

- The tier names iron, gold, diamond and netherite set the metal of each upgrade tier.
- The backlog section "Recipes and progression gates" holds every grid.
- No lab part uses a stone material. The parts are machines and computers smaller than a player. Quartz slabs take the place of smooth stone.
- The base machines need some gold and quartz slabs. So the first lab needs gold and a Nether trip for nether quartz.
- No recipe uses special pieces. Beta has no emerald tank, no netherite Processor tank and no Ender SSD.
- The four machines alone cost about 50 iron value, 4 gold ingots and 14 quartz slabs. Each machine has one gold ingot in its precision part.
- With the Basic Generator, the Hard Drive, the Iron Filter and a syringe, the first setup costs about 66.
- The player crafts each upgrade fresh. A higher tier never uses up the lower tier. One exception: the Netherite Tank Upgrade is a Diamond Tank Upgrade plus a netherite ingot.
- **Materials by use:**
  - Copper for wiring: Sequencer Monitor, conduit, Wire Spool, pylon, chips.
  - Blaze powder in the Hot Bulb.
  - Nether quartz in the quartz-slab parts, the SSD and the Leveling Sensor.
  - Netherite only in the Sequencer tank (300 %).
- **Output per craft.** 3 test tubes.

#### Trades

- The Paleontologist sells chips, the Hard Drive, the Gold Filter and lab machine parts (F4.2). So a player can skip the gold and quartz gate by trade.
- The no-trade route stays possible.

#### Advancements and creative tabs

- **Advancements.** First fossil, first amber, first DNA tube, first species at 50% genome, first edit, first embryo, first egg, first hatch, first fully upgraded machine.
- **Creative tabs.** Ordered by chain stage.
- **Creative variants.** The creative tabs hold each fossil in all four qualities, a dinosaur-embryo syringe and an incubated egg for each species, and the cracked artificial egg.
- **Creative machines.** The creative tabs hold two items for each lab machine: the assembled machine and the max-upgraded machine (F1.10).
- **Acceptance.** A survival player reaches a hatched baby with no creative mode and no trades.

#### Art needed

See Art list → Lab items. Advancement icons reuse these item sprites.

#### Today in the code

- One recipe exists, the unincubated egg, and Beta removes it. No advancements.

**Engineering:** backlog F1.12 (lab items).

**Changed since last review:** 17 machine-part grids approved. No stone parts, quartz slabs instead. First lab needs gold and nether quartz. Upgrades crafted fresh except the netherite tank. Paleontologist trades. New ids. No Identification Tag. Two creative items per lab machine.
## M2. Dinosaurs

M2 makes the seven Beta species into living animals: Tyrannosaurus, Velociraptor, Brachiosaurus, Triceratops, Dilophosaurus, Gallimimus and Parasaurolophus.

- Each species hatches small, grows smoothly, eats, drinks, rests, sleeps and leaves a carcass when it dies.
- Each species looks, moves and sounds like itself. It has its own skins, clips, sounds and effects, and never borrows another species' assets.
- Animals form herds and packs, pick leaders, breed and guard nests. They warn a player before they attack.

The milestone ends with a playtest: a paddock of each species shows every need, group behaviour and threat response.

The features: "Dinosaur behaviour" (the model that ties the others together), "Species core", "Appearance", "Animations, sounds and visual effects per species", "Needs: hunger, thirst, stamina, sleep, stress and company", "Groups: herds, packs, leaders, breeding, nests", "The player: threat displays, detection, keeper memory", "Special genes and quirks, DNA from your own dinosaurs".

### Dinosaur behaviour

**Built by:** F2.3, F2.5, F2.9, F2.10, F2.17, F2.18 and F2.22.

"Dinosaur behaviour" is one model for everything a dinosaur does, what a well-kept dinosaur looks like, and how a park keeper sees that an animal is content or in trouble. It ties F2.5 (needs), F2.10 (groups) and F2.21 (the player) together and links to their rules by id.

#### At a glance

- **One thing at a time.** A dinosaur rests, eats, drinks, travels with its herd, calls, hunts, fights or flees. The more urgent activity wins: a fleeing Gallimimus does not stop to graze.
- **A daily rhythm.** A Gallimimus herd grazes and travels by day and lies down together at night. A fed T. rex patrols, sniffs the air and roars now and then.
- **Shared food.** A herd gathers around one feeder or one tree. Each animal takes its own place, and the others wait their turn. A content herbivore grazes in its spare time and leaves the grass in place.
- **Read at a glance.** Content animals lie down, sniff, look around, graze and call softly. Hungry, thirsty, lonely or stressed animals pace to food and water, call more, rest less and turn aggressive.
- **Hover box.** Any player who looks at a dinosaur sees a mood face and the icon of the need it lacks most. When a reason applies to that player, one more line says why the animal acts as it does. Otherwise there is no reason line (D715).
- **Neglect kills.** If the park keeps failing them, animals lose health and die. They never attack a fence. Animals break only an unpowered fence: every species but the Gallimimus breaks a Low Security fence, and the Tyrannosaurus, the Triceratops, the Brachiosaurus and the Parasaurolophus also break a High Security fence (D536).
- **Escape.** A hyper-intelligent animal that notices a dead fence section walks there and climbs out.

#### Not in Beta

- Scent trails and the scent gene. A predator that loses its prey uses sight only (see "Hunting", D712).
- Home territory. Animals defend only their personal space and their young.
- Turf wars.
- Diving and fully aquatic swimming (no aquatic Beta species; the Mosasaurus brings both in R07) and flight (Pteranodon is not in Beta).
- Block comfort as a stress input. Enclosure space counts only below the minimum for the species and the herd size ("Needs: hunger, thirst, stamina, sleep, stress and company", Stress and company, D774).
- Disease.
- The Lysine Pills item.
- The cocoa allergy quirk of the parrot.
- A knockdown from a heavy hit and a stumble while fleeing. Both need fall clips, and no species has one (D527).
- A predator that grabs, shakes, throws or carries its prey, an ambush from water, and a temperature need (D532).

#### The seven species

| Species | Diet | Sleep windows | Group (minimum, range) | Personal space | Answer to a threat |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | Carnivore | Cathemeral: 22:00 to 03:00 and 13:00 to 15:00 | 1, solo or pair of 1 to 2 | 10 blocks | Stands or retreats. Roar, then attack |
| Velociraptor | Carnivore | Cathemeral: 02:00 to 05:00 and 12:00 to 14:30 | 3, pack of 3 to 6 | 6 blocks | Stands or retreats. The leader screeches, then the pack attacks |
| Dilophosaurus | Carnivore | Cathemeral: 08:00 to 11:00 and 14:00 to 16:00 | 1, loose group of 1 to 3 | 6 blocks | Stands or retreats. Intimidate display and hoot, then spit |
| Triceratops | Herbivore, low plants | Diurnal: 22:00 to 06:00 | 4, herd of 4 to 6 | 8 blocks | Stands, roars and charges |
| Brachiosaurus | Herbivore, high leaves | Diurnal: 22:00 to 06:00 | 3, herd of 3 to 5 | 10 blocks | Defends: bellow, then tail whip and stomp. Never flees |
| Gallimimus | Omnivore | Diurnal: 22:00 to 06:00 | 6, herd of 6 to 12 | 5 blocks (startles at 6 by surprise, D704) | Flees. The herd bolts as one |
| Parasaurolophus | Herbivore, low plants and high leaves | Diurnal: 22:00 to 06:00 | 5, herd of 5 to 10 | 7 blocks | Calls a warning, then the herd flees. A cornered one hits back |

- A player near an animal's young or eggs provokes it at any distance it can see. The Brachiosaurus does not guard its eggs, only its young (D864). Herbivores also guard their herd area.
- A player who breaks a nest block or an egg is attacked by the guarding parents at once. A player who breaks a feeder, a nest block or a tree that an animal eats from, close to that animal, raises its stress (D498).
- "Stands or retreats": a carnivore adds its group's threat to its own. It retreats from an attacker whose threat is more than 2 × its own. Its Stress Tolerance gene moves this line from 1.5 × to 2.5 × (D722).
- The personal-space radii are config start values by body size. Playtests tune them.

#### What a dinosaur can be doing

Each activity below is in Beta. "Ends when" names what stops it. The ladder after the tables says which activity wins.

##### Feeding

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Eating (feeder, item, block, carcass) | Hunger falls below 75 % | Full. The cooldown starts |
| Drinking | Thirst falls below the seek line (75 %) | Full. The cooldown starts |
| Grazing and browsing (herbivores) | A hungry herbivore finds a free diet block in its height band | Full. The cooldown starts |
| Scavenging a carcass or dropped meat | A hungry carnivore finds a carcass or meat within reach | Full, or the carcass is empty |
| Eating together, waiting its turn | Mates reach one food source | Its turn ends, or the source is empty |

- Height bands: low plants for Triceratops, high leaves for Brachiosaurus.
- Feeders are shared by all animals of their diet. A herd gathers at one tree or plant patch, and each animal claims a different block. Mates share a carcass by feeding spots. See "Feeding together".
- Group feeding applies to all species. The source's size and the eaters' body widths set how many eat at once. Within a group the higher dominance eats first, then the longest wait.

##### Hunting

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Hunting | A hungry adult carnivore with no hunt cooldown, stamina at 40 % or more and no stocked feeder that it knows and can reach (one with an aggression gene of +50 % or more hunts anyway) picks prey by clade | Prey dies, prey is lost, or stamina reaches zero. A hunt cooldown follows |
| Hunting with the pack (Velociraptor pack, T. rex pair) | The pack leader picks prey. Members take flank places | The leader's chase ends, prey is lost, or under half the members still chase |

- A lone predator that loses sight of its prey first checks where the prey was heading, up to 2 s of its run ahead. Then it searches the last seen spot. A pack and a T. rex pair search the last seen spot only (D712).
- A hunter prefers easy prey. Young, hurt and stray animals come first (D520).
- A stalk ends the moment the prey, or an animal of its group, notices the hunter. The hunter then sprints after prey that flees. Prey that stands turns the hunt into a fight (D521).
- Hungry pack members make the leader start a hunt, also when the leader is fed. Only the leader starts and leads it (D522).

##### Groups and movement

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Travelling with the herd | Water, food, rest or danger moves the herd. Open, per species (F2.10) | The herd arrives |
| Keeping together (distance and shape per species, open) | Always, while in a herd or pack | Never |
| Pack life between hunts (Velociraptor, 3 to 6) | Always, while in a pack | Never |
| Rank contest (no damage) | A member passes the leader in dominance (size, age, aggression gene, fight record), or the leader dies | One display each. The higher dominance leads |
| Following a parent, guarded by adults (baby) | Hatch | Grown past the young band |
| Walking, running, sprinting | Every move | n/a |
| Swimming and wading | It enters water | Back on land |
| Jumping and falling | A ledge, or the jump gene | Landing |

- A hungry pack journeys to find prey. Otherwise it roams its home area near its leader. It defends no home territory.
- A pack that loses its leader flees to safety first. Then the two members with the highest dominance contest the lead.
- Fights move rank. A win raises an animal's dominance for one in-game day, and a retreat lowers it. A badly hurt animal (below 30 % health) counts for half. So a beaten or wounded leader can lose the lead in a contest (D524).
- An animal gathers speed and slows down over a short time, longer for a heavier body. A Gallimimus is at full speed almost at once. A Brachiosaurus needs about 1.5 s (D525).
- A tired animal (stamina below a third) does not sprint, except to flee or to finish a chase that has already started. At zero stamina it only walks (D525).
- An animal backs up a few blocks, slowly, to leave a feeder or a dead end, or before a tight turn with no room (D753).
- The Velociraptor and the Gallimimus jump up a two-block ledge, young ones lower. They also jump over a fence, wall or gate that they can clear, with or without power. So no fence within their reach holds these two species: a 3-block Low Security fence holds them on level ground, not from a 1-block mound beside it (D754).
- Small animals go round deep water. Large animals wade.
- An animal in water wades while the water is no deeper than about half its body height (start 0.55, tuned in game). In deeper water it swims (D382).
- A long-necked animal (Brachiosaurus) keeps wading while most of its neck stays above the water, also when its body is under.
- A wading animal walks a little slower than on land. It crosses a shallow river rather than walk around it (D383).
- A swimming animal does not bob like a vanilla mob, at any depth.
- It floats at its species' own waterline, set from its model, and comes to rest with no bob (D742). On a ragged bank it keeps one gait. A route prefers one river crossing to two, and a ford counts as a crossing (D743).
- A swimming animal has weight (D1072). It surges a little with each kick, drifts on when it stops and turns in a curve. It rolls a little into the turn, and its nose tips down as it enters deep water and up as it climbs out. A heavy animal takes longer and turns wider.
- An animal that flees or hunts across water swims half again as fast and tires in about 60 s. Calm swimming tires it slowly. A tired calm swimmer heads for the nearest bank and stays on land until it has its breath back (D755).
- A wading or swimming animal climbs out where the shore lets it. In deep water it swims to a dry ledge and climbs up (D384).
- A very thirsty animal that stands in water drinks there. A hunter follows prey into shallow water (D384).

##### Rest

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Sleeping | Inside its sleep window, sleep need low, on dry ground, no threat near, not starving | The window ends, damage, or a threat in reach |
| Resting (lying down awake) | Tired, or a herd rest pause | Stamina recovers, or the leader gets up |
| Idling | Nothing else applies | Any other activity starts |

- Idling means strolls and stands in the rhythm of the species, and small acts: looking, sniffing, scratching. Herbivores also graze (see "Feeding together", idle grazing).
- **Small acts have a reason, and a reason gives only a chance (D1248).** A dinosaur may look at who walks by, shake its head after a drink, yawn near its bedtime or shake itself after a swim. At other times it does not. With no reason it stands and breathes. After about 2 minutes it is used to somebody who stays near.
- **A look is a real search (D1249).** Near by, within 10 blocks, an animal smells food and water. Up to 32 blocks it finds only what it looks at and can see. At a new place it looks both ways before it walks on. At a blocked way the route search decides, and the animal looks toward the way that it found before it walks it.
- **Searching.** A hungry or thirsty animal that knows no food or water stands half as long, walks briskly, and only sniffs and looks.

##### Conflict and moods

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Warning display (every species) | A player or rival that the animal will attack, a remembered attacker that it sees, or an animal of another herd or species that crowds it | Before an attack: the clip ends, then it attacks, or stops if the target left. At a remembered attacker: a species with a display plays it and the attacker gives way; a species with none only faces it, and the attacker does not give way. At a crowding animal: the animal comes round to face it or plays its display, and the crowding animal gives way. No attack follows either of these two (D706, D765, D766) |
| Fighting | A target after a warning, or a hit on the animal | The target dies or leaves, or stamina reaches zero |
| Fighting back, guarding young and nest | The animal or its young is hurt or threatened | The threat leaves |
| Fleeing | A threat comes too near | The threat is far, or the flee time ends |
| Aggressive mood | Unmet needs or high stress, a player in its personal space, a player near its young, the aggression gene | Needs met and stress back down |
| Calm mood (between passive and aggressive) | Needs met, stress low | Stress rises, or a threat |

- Eggs count as young. A parent that sees a player near its eggs warns and attacks.
- These flee: the Gallimimus, babies, a pack below its minimum (from big threats), and a pack that lost its leader (to safety first). An adult Gallimimus that fails 3 escapes in a row may kick or bite a threat inside its reaction distance, where the switches for player targets allow it. Young keep fleeing (D711).
- A fleeing species flees with no warning when a noticed player comes inside its reaction distance: half to 1.5 times its personal space, closer for a known keeper, sooner for a feared player (D702).
- A calm animal (stress below 20) lets a sneaking player who holds its food into its personal space, with no warning. Any other act, or more stress, brings back the warning, unless the player is a keeper it knows well (D702).
- A standing animal retreats from an attacker with more than 2 × its threat; its Stress Tolerance gene moves this from 1.5 × to 2.5 × (D722). A carnivore adds its group's threat to its own. The Brachiosaurus defends and does not flee.
- A fight is weighed again while it runs. Threat asks who would fall first: it counts the health that is left, the armour and the strength of the blows. So a lone raptor attacks a player with bare hands and leaves one with an iron sword alone. An animal can be wrong, a dull one more than a clever one (D1256). An animal that now faces more than 2 × its threat (1.5 to 2.5 × after a Stress Tolerance edit, D722), or that is badly hurt while its opponent is not, breaks off and retreats. Badly hurt is below 30 % health, from 20 % for a bold animal to 40 % for a timid one. A parent with its own young near leaves 10 points later, and the strength of the opponent does not drive it off. The Brachiosaurus and an animal with no way out fight on (D523, D1250). A fight that is not a hunt ends after 10 s of fighting with no hit and no ground gained; time spent warning or bluffing does not count (D769).
- A Triceratops, a Tyrannosaurus, a Velociraptor or a Dilophosaurus may bluff first. After its warning it runs at the target, stops short and warns again. It attacks only if the target still stays. A calm animal bluffs more often than an aggressive one. A Triceratops charges faster than a player sprints, and a ram from 16 blocks away hits twice as hard as one from 6 (D1255). A hurt animal, a parent that guards young and a hunter never bluff (D528).
- Between its strikes a fighter circles its opponent. It walks an arc just outside reach with its head turned to the opponent, then closes in and strikes again. The pause follows the fight, from half a second to 7 seconds: a fighter whose strike was stopped waits longer, and one that waits for nothing grows bolder (D1257). The Brachiosaurus stands its ground and does not circle (D529).

##### Social life and breeding

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Calling (warn, gather, threaten) | A threat, a journey start, a contest, or a lost mate | The clip ends |
| Contact and ambient calls | At the species call rate (see the healthy routines) | The clip ends |
| Socialising: contact calls, greeting a mate, keeping company | Mates near, idle time | Another activity starts |
| Play: content young chase each other (no damage) | Two content young of one species are near each other in idle time (proposal, lead decides) | Another activity starts |
| Courting and mating | A calm male and female, a built nest or a free laying spot near, the fertility roll passes | Mating is done. Both get a cooldown |
| Nest building and egg laying | A mated female, 1 in-game day (24,000 ticks) after mating | The clutch is laid |

- Babies call twice as often.
- Loneliness is a cause of stress, not a need of its own.
- Play uses existing clips only (run, Velociraptor pounce). No new clip.
- Mating has two more gates: full health, and no own young under half grown within 16 blocks.
- The female builds a nest from vanilla blocks of her surroundings, then lays her eggs in it (F2.22).
- A stressed animal refuses offered food. It plays its warning and gains a little stress, and a stressed carnivore may snap at the player (D497).
- Riding is not in Beta. It comes with taming in Release 1 (R04) for the Triceratops, the Gallimimus and the Brachiosaurus (D487).
- A server switch, on by default, lets wild dinosaurs target players (D488). The switch for tamed dinosaurs comes with R03.

##### Which activity wins

When two activities can start, the higher rung runs. The "always on" layer runs beside every rung: looking, moving, following a parent, joining a group, and the need and stress tick.

| Rung | Activity | Why it is here |
| --- | --- | --- |
| 1 | Fleeing | A flee species or a baby that does not run first dies first |
| 2 | Fighting (warning, attack, guarding young) | Damage and a threat to young beat every need |
| 3 | Hunting | A hungry carnivore with stamina and no stocked feeder to use, or with an aggression gene of +50 % or more |
| 4 | Eating and drinking | Hunger and thirst |
| 5 | Resting and sleeping | Stamina and the sleep window |
| 6 | Travelling with the herd | The leader's journey |
| 7 | Courting, mating, nesting | Only a calm animal breeds |
| 8 | Socialising (calls, rank contests, greeting) | Group life when nothing is urgent |
| 9 | Idling | Fills all other time |

Rules that cut across the ladder:

- **Journeys.** When the leader's thirst falls below 75 %, the herd's next journey goes to water, and all drink together ("Groups: herds, packs, leaders, breeding, nests", Herd travel). A herd member leaves the journey line only for an urgent need: hunger or thirst below 25 %. It eats or drinks, then rejoins. Fight chases are the other exception.
- **Rest on a journey.** A follower rests on a roaming journey only at critical stamina. On an urgent trip it rests whenever tired.
- **Sleep.** An animal that is starving or very thirsty (below 25 %) does not sleep. An exhausted one that lies down first rests until it can walk again. A threat in reach stops sleep and wakes a sleeper. A noise close by wakes it too ("The player: threat displays, detection, keeper memory", D857). Groups of 3 or more take turns on watch ("Needs: hunger, thirst, stamina, sleep, stress and company", D858).
- **Lost target.** A lone predator first checks where its lost target was heading, then searches the last seen spot. A pack and a pair search the last seen spot (D712).
- **Alarms.** A startled herd member writes a herd alarm, so the herd flees as one. Alarm calls cross species: any herbivore that hears one becomes alert and reacts by its own rule. Groups never mix.

```mermaid
flowchart TB
    ALL["Always on: look, move, follow parent, join group, need and stress tick"]
    ANY["Any activity"]
    subgraph LADDER["Activity ladder: the higher rung wins"]
        direction TB
        R1["1 Fleeing"]
        subgraph R2["2 Fighting"]
            direction LR
            WARN["Warning display"] --> ATK["Attack"] --> REC["Recovery"]
        end
        R3["3 Hunting"]
        R4["4 Eating and drinking"]
        subgraph R5["5 Resting and sleeping"]
            direction LR
            REST["Rest"] --> SLEEP["Sleep"] --> UP["Get up"]
        end
        R6["6 Travelling with the herd"]
        R7["7 Courting and nesting"]
        R8["8 Socialising"]
        R9["9 Idling"]
    end
    ALL -.- LADDER
    NOTE4["Starving: health falls, aggressive, never attacks a fence"] -.- R4
    ANY -->|"threat near (flee species, baby)"| R1
    ANY -->|"hurt, young threatened, player in personal space"| WARN
    WARN -->|"target left the personal space: no attack"| R9
    SLEEP -->|"damage or threat wakes it"| R1
    R9 -->|"hunger below 75 %, or thirst below the seek line"| R4
    R4 -->|"full, cooldown starts"| R9
    R9 -->|"hungry carnivore, no hunt cooldown, stamina 40 % or more"| R3
    R3 -->|"kill made: eat"| R4
    R3 -->|"stamina zero: chase ends, rest"| REST
    R9 -->|"leader starts a journey"| R6
    R6 -->|"arrived, herd grazes"| R9
    R6 -->|"need urgent: leave the line"| R4
    R9 -->|"tired, or sleep window"| REST
    UP -->|"rested, window ends"| R9
    R9 -->|"calm pair, nest near, roll passed"| R7
    R7 -->|"eggs laid, cooldown"| R9
    R9 -->|"rival or mate near, call due"| R8
    R9 -->|"content young near each other: chase, no damage"| R8
    R8 -->|"clip ends"| R9
```

#### A healthy dinosaur

A healthy, needs-met dinosaur meets every part of this table at once.

| Part of "needs met" | Healthy when |
| --- | --- |
| Hunger | Never below 25 %. Back above 90 % after each full meal, then a cooldown with no food search |
| Thirst | Never below 25 %. Back above 75 % after each drink. Seeks water at 75 %, runs to it at 25 % |
| Stamina | Above a third outside a chase. 40 % or more to start a hunt (D1253). A herd leader is at 75 % or more when it starts a journey |
| Sleep | Sleeps in each of its sleep windows each in-game day. Damage or a threat does not wake it |
| Company | Its group near it has at least the species minimum (see "The seven species") |
| Stress | In the calm band all the time |
| Food reachable | Its head reaches a diet source by a path its body fits (see below) |
| Water reachable | Water whose surface its head reaches, from a stand point it can walk to |
| Safe | No hunter or larger animal of another species targets it within 10 × 5 × 10 blocks. Not hurt in the last 2 minutes |
| Health | Full or regenerating, above the limp line (30 % health) |
| Contentment | In the content band (see "Contentment") |

- **Company.** "Near" means inside the herd area, or within 16 blocks for a pack or pair (16 blocks: proposal, lead decides).
- **Food reachable.** The source is plants in its height band, a feeder of its kind, or carcasses and meat. At a shared source it gets a feeding spot or a free block within its wait time (see "Feeding together").
- **Safe.** The threat box and the 2 minutes (2,400 ticks) also drive the sleep rule. A separate place memory keeps up to 8 places for 1 in-game day each: where the animal was hurt, where it saw a group mate or its young hurt, and where a group mate died. It walks round them when it can, and it does not sleep near them. Starvation, thirst and the /kill command leave no danger place, for the animal or for its group (D734).

##### Stress bands

The client gets three stress bands: calm, uneasy, stressed. Higher stress is worse (the design doc's "keep above 50" is a typo).

- Each species has one threshold in its species data, default 50, with no gender split.
- Stressed is at the threshold and above. Uneasy starts 20 below it. Calm is under that.
- With a threshold of 50: calm is 0 to 29, uneasy 30 to 49, stressed 50 to 100. Playtests tune the values.

##### Daily routine

**Time.** One in-game day is 24,000 ticks, 20 real minutes. Day time 0 is 06:00 on the in-game clock, 6,000 is noon, 12,000 is sunset (18:00), 18,000 is midnight. Daytime is 06:00 to 18:00, night is 18:00 to 06:00.

- The three herbivores are diurnal. They sleep 22:00 to 06:00 (16,000 to 24,000 ticks).
- T. rex, Velociraptor and Dilophosaurus are cathemeral. Each species has its own two windows, in its table below. They are config defaults, and playtests tune them.
- Each animal rolls a fixed offset of up to ±30 minutes (500 ticks) at hatch. A herd or pack uses its leader's offset, so the group sleeps together.
- A herbivore that the nocturnal gene shifts one step gets cathemeral windows of its own species (table below). It keeps its own windows and naps alone, also in a herd.
- The nocturnal window is 10:00 to 18:00 (4,000 to 12,000 ticks, 8 h), the same total as a diurnal sleep.
- Idle lists name only clips that exist or that the Art list already requires. Playtests tune the call rates.

**Windows of shifted herbivores.** Config start values. Playtests tune them.

| Species | Night window | Day window | Total sleep |
| --- | --- | --- | --- |
| Triceratops | 00:00 to 04:00 (18,000 to 22,000) | 11:00 to 13:00 (5,000 to 7,000) | 6 h |
| Brachiosaurus | 01:00 to 04:00 (19,000 to 22,000) | 15:00 to 16:00 (9,000 to 10,000) | 4 h |
| Gallimimus | 23:00 to 03:00 (17,000 to 21,000) | 09:30 to 11:00 (3,500 to 5,000) | 5.5 h |

A shifted Triceratops grazes in the late evening and at dawn, and rests through the midday heat. The largest herbivore sleeps least, because it browses for most of the day.

##### Tyrannosaurus (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Cathemeral. Sleeps 22:00 to 03:00 (16,000 to 21,000 ticks). Naps 13:00 to 15:00 (7,000 to 9,000 ticks). Config default |
| Daytime | Patrols its paddock at a walk. Stops to sniff the air and the ground. Drinks once or twice a day |
| Feeding | Eats at a feeder or carcass below 75 % hunger, then ignores food during the cooldown |
| Pair feeding | A pair shares one feeder or carcass. Both eat at once if there is room for two. If not, the leader eats first |
| Night | Lies down and sleeps with Zzz and bubbles. Snow cover in snow biomes. Wakes with a yawn and a shake, and patrols until dawn |
| Alone or in its group | Alone is normal. A pair keeps within 16 blocks. In a hunt, one chases and one circles to cut off the prey |
| Idle behaviours | Idle, look left and right, sniff air, sniff ground, shake head, shake body, scratch, speak, startled, breathing, yawn, sneeze |
| Calls | Rare. A growl or call about every 5 minutes. A full roar only as a warning or contest |
| Pace | Slow, heavy walk (speed 0.50). Stalks at half pace with its walk clip (its stalk clip once the export is verified), sprints at 8 blocks when unedited; gene edits move this from 6 to 14 blocks ("Groups: herds, packs, leaders, breeding, nests", D709). Screen shake near the player |
| Player near | Rolls to notice the player by distance and activity. A noticed player inside its warning distance (10 blocks for a stranger, D702) gets a roar warning, then an attack |
| Player leaves | A player who leaves during the roar is not hit. A player near its young provokes it at any distance it can see |

##### Velociraptor (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Cathemeral. Naps 02:00 to 05:00 (20,000 to 23,000 ticks) and 12:00 to 14:30 (6,000 to 8,500 ticks). Config default |
| Daytime | The pack roams with its leader and naps together. Members sniff, look around and keep a few blocks apart |
| Feeding | The pack shares one feeder or carcass. The leader eats first, then the others by rank and wait time, as many as the source has spots |
| Night | Pack members lie down near each other and nap together, on the leader's offset. One at the edge keeps watch in turns (D858). Zzz and bubbles |
| Alone or in its group | Needs 3 or more. A lone raptor calls often, paces and gets stressed. It joins any raptor pack in range |
| Idle behaviours | Idle 1, idle 2, look left and right, look around, sniff air, sniff ground, shake head, shake body, scratch, speak, sneeze, yawn, startled |
| Calls | Chatty. A soft contact call between mates about every minute. Screech only as a warning, with its own clip and sounds |
| Pace | Quick and light (speed 0.65). Creeps at half pace with its walk clip, then runs at 8 blocks when unedited (6 to 14 with gene edits, "Groups: herds, packs, leaders, breeding, nests", D709) and pounces with its pounce clip from 8 blocks at most |
| Ambush | A hungry raptor hides in cover by a path and springs out |
| Player near | Personal space 6 blocks, the base of its warning distance (D702). The pack notices together, and only the leader screeches the warning (proposal, lead decides). Members hold flank places |
| Player leaves | A player who leaves during the warning is not hunted |
| Intelligence | Every raptor hatches with hyper intelligence. It raids chests and climbs out at a dead fence section |

##### Dilophosaurus (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Cathemeral. Naps 08:00 to 11:00 (2,000 to 5,000 ticks) and 14:00 to 16:00 (8,000 to 10,000 ticks). Config default |
| Daytime | Naps in a quiet spot. Between the naps it drinks and waits still |
| Night | Walks its paddock, sniffs, waits still near water or a feeder. Eats at the feeder or a carcass |
| Ambush | A hungry Dilophosaurus hides in cover by a path and springs out at prey. In a group, one hides and the others drive the prey toward it (D865) |
| Alone or in its group | Alone is normal. Up to 3 share a paddock and hunt together |
| Idle behaviours | Idle 1, idle 2, curious, speak, look left and right, sniff air, sniff ground, head shake, shake body, scratch, startled, call 2, yawn, sneeze |
| Calls | Hoots and soft calls about every 2 to 3 minutes |
| Pace | Medium (speed 0.55). Stands still for long spells |
| Player near | Personal space 6 blocks, the base of its warning distance (D702). Intimidate display with the frill open, and a hoot as a warning |
| Player stays | It spits at up to 10 blocks. The spit blinds for 30 s and gives a short nausea. Going into water washes the spit and its effects off (D499). It bites a blinded player |

##### Triceratops (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Diurnal. Sleeps 22:00 to 06:00 |
| Daytime | Grazes low plants. Drinks with the herd on a herd water trip |
| Feeding | The herd gathers at one plant patch or feeder. Each animal eats its own block or spot |
| Travel | Open (F2.10) |
| Night | No journeys from sunset. Members spread out, lie down one by one and sleep. Around midnight the herd gets up, grazes near its beds for a minute or two and lies down again (D863). One animal at the edge keeps watch in turns (D858) |
| Alone or in its group | Needs 4 or more. Below that it calls, wanders to find a herd and gets stressed |
| Idle behaviours | Idle 1, idle 2, graze, eat 2, drink 2, look left and right, sniff air, sniff ground, head shake, shake body, scratch, startled, speak, snort, yawn, sneeze |
| Idle grazing | A content Triceratops grazes a low plant or grass block in reach with its graze clip. A little hunger gain, and the block stays |
| Calls | A call or snort about every 2 to 3 minutes. Calls at a journey start |
| Pace | Slow, heavy (speed 0.35) |
| Player near | Turns its head to a still player within 8 blocks. Personal space 8 blocks |
| Threat | A player who threatens it, its young or its herd, or comes inside its warning distance (D702), gets a roar, a ram wind-up and a charge. Against a hunter or a real threat the herd closes up around its leader, with the young on the safe side (D859) |

##### Brachiosaurus (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Diurnal. Sleeps 22:00 to 06:00 |
| Daytime | Browses high leaves or the tall feeder, and rears on its hind legs to reach. Stays in open ground. Travels slowly with its herd |
| Feeding | The herd spreads around one tall tree. Each animal takes its own high leaf blocks, and eats all it can reach before it walks on (D866) |
| Night | Rests in open ground and sleeps. Around midnight the herd gets up, grazes near its beds for a minute or two and lies down again (D863). One animal at the edge keeps watch in turns (D858) |
| Alone or in its group | Needs 3 or more. A lone animal broadcasts calls and gets stressed |
| Idle behaviours | Idle 1, idle 2, look left and right, low look left and right, sniff air, sniff ground, shake head, shake body, scratch, startled, speak, drink 2, yawn, sneeze |
| Idle grazing | A content Brachiosaurus browses a high leaf block in reach with its eat clip. A little hunger gain, and the block stays |
| Calls | Deep broadcast calls about every 2 to 3 minutes, which carry far |
| Pace | Very slow (speed 0.25). Ripples in water and screen shake nearby |
| Player near | Mostly ignores players: aggression 1 to 2. Looks at a still player within 8 blocks. Personal space 10 blocks |
| Threat | The herd closes up around its leader, with the young on the safe side (D859). A roar warning (its bellow), then a tail whip and a stomp. It does not flee |
| Eggs | Lays its eggs and walks away. The herd protects the hatched young (D864) |

##### Gallimimus (healthy routine)

| Aspect | Healthy behaviour |
| --- | --- |
| Active hours | Diurnal. Sleeps 22:00 to 06:00 |
| Daytime | The herd grazes together. How far apart is open (F2.10) |
| Leader | Open (F2.10) |
| Feeding | At a feeder or plant patch the herd gathers. Each animal takes a different spot or block |
| Omnivore | Eats dropped meat and eggs that it finds. Uses both feeder kinds. Gets the blood effects after meat |
| Night | The herd stays in one place from sunset, and its members lie down. They settle one at a time (proposal, lead decides). One or two at the edge keep watch in turns with the sentry clip (D858) |
| Alone or in its group | Needs 6 or more. A small herd calls often and is easily startled (proposal, lead decides) |
| Idle behaviours | Idle 1, idle 2, ground peck, look left and right, sniff air, sniff ground, head shake, shake body, scratch, speak, startled, sentry (leader), burp, yawn, sneeze |
| Idle grazing | A content Gallimimus pecks a grass or plant block in reach with its ground peck clip. A little hunger gain, and the block stays |
| Calls | Frequent chirps between mates about every minute. A call at each journey start |
| Pace | Fast and light (speed 0.75) |
| Player near | Startled at 6 blocks by surprise only: never by a player in view, by one noticed earlier and now out of sight only at familiarity 40 or less, by an unnoticed one only at 70 or less (D704). Flees a noticed player inside its reaction distance: 2.5 to 7.5 blocks around its 5-block personal space, closer for a known keeper, sooner for a feared player (D702). One startled animal makes the whole herd run |

##### Common to all seven

- Babies take one extra nap each day and a longer night sleep. They call twice as often.
- Content young play: they chase each other with no damage.
- A visitor who watches a healthy animal for 2 minutes sees at least 3 different acts. No two herd mates do the same act on the same tick (proposal, lead decides).
- A content herbivore looks at a still player within 8 blocks. A content carnivore looks only after it notices the player (proposal, lead decides).

#### Feeding together

Animals share their food. Herbivores and carnivores gather around one food source, so a park never needs one feeder per animal. A herbivore herd can gather around one tree. One herbivore feeder serves several species (Triceratops, Parasaurolophus, Gallimimus), and one carnivore feeder serves "all carnivore animals".

##### Feeding spots and turns

- **Feeders.** All feeders of all kinds are shared. Hungry animals of the feeder's diet gather around it.
- **Feeding spot.** Each eater takes a spot on an open side of the feeder: a stand point from which its head touches the tray (section 11.9).
- **How many.** The feeder's size and the eaters' body widths set how many eat at once. The others wait nearby and take turns.
- **Turn order.** Within a group, the higher dominance eats first, so the leader eats first. Then the longest wait goes first. This holds for every species and every source.
- **Between groups.** Between groups and between species, the longest wait goes first.
- **Claims.** A claim on a feeder spot frees after 5 s (100 ticks) if the animal has not arrived. A claim on a plant block frees after 10 s (200 ticks).
- **Turn end.** The eater leaves its spot when it is full (hunger back above 90 %). If others wait, it also leaves after a turn limit of 30 s. It then waits again if it is still hungry.
- **Cooldown.** The need cooldown starts when the animal is full.
- **Waiting.** A waiting animal stands within 6 blocks of the source, outside the feeding spots and the walk lanes to them, and plays idle acts.
- **No fights at the source.** A waiting animal never pushes an eater off a spot and never attacks a mate for food.

##### Herds, trees and plants

- **Herd meals.** Queue first. The herd travels to one food source together, and each member claims its own spot there.
- **No spot.** A member with no spot waits up to the 30 s turn limit. Then it may use other food inside the herd area. All regroup after the meal.
- **Trees and plant patches.** A herd gathers around one tree or plant patch. Each animal claims a different leaf or plant block inside its reach band. No two animals target the same block.
- **Spacing.** The animals spread around the source and keep herd spacing. Brachiosaurus takes the high leaves, smaller animals take the low plants.
- **Neighbours' targets.** Members avoid neighbours' spots while grazing. They also avoid a block that a mate claims, and a stand point inside a mate's spacing.

##### Omnivores and carcasses

- **Omnivore.** The Gallimimus eats plants and small meat: dropped meat and eggs. It uses the herbivore feeders and the carnivore feeders, and it takes turns there like any eater.
- **Carcasses.** The carnivore rules stay: scavenging and rank order. A starving animal takes its own species only outside its group and family.
- **Carcass spots.** A carcass uses the same spot model as a feeder. Its body box sets its edge.

##### Idle grazing

- A content or idle herbivore plays its graze behaviour (its eat clip) at a grass or plant block in its reach.
- Each idle graze adds a small hunger gain, `needs.idle_graze_hunger` (1 % of the hunger maximum, proposal, lead decides).
- By default an idle graze does not remove the block, so a content herd does not strip its pasture. A hungry animal still eats and removes the block, or one growth stage of a crop.
- An idle grazer uses the same block claims as a hungry eater, so no two animals use one block.

##### How many eat at once

Each eater takes a stretch of the source's open edge: its body width plus a gap of 0.5 blocks. The source takes eaters while free edge is left, and mixed sizes share one edge the same way. An edge that faces a wall, a fence or deep water has no spots.

Body width is the herd fit box width. The Gallimimus is 1.25 blocks wide, so it takes 1.75 blocks of edge.

| Example | Open edge | Eater | Eat at once |
| --- | --- | --- | --- |
| Low Herbivore Feeder in the fence line, one long side open | 5.25 blocks (Feeder 5 model width, to check in the task plan) | Gallimimus, 1.75 blocks each | 3 |
| Same feeder, standing free, three sides open | 5.25 + 4.88 + 4.88 blocks (model bounds) | Gallimimus | 3 + 2 + 2 = 7 |
| Very Tall Herbivore Feeder, one long side open | 5.25 blocks (Feeder 6) | Adult Brachiosaurus, 3.68 wide + 0.5 | 1 |
| One oak, low leaves and grass around it | Not an edge: one block per animal | Gallimimus herd of 6 | 6, each on its own block |

The Brachiosaurus width is its movement box. Its fit box may be wider.

##### What the player sees

- Eight Gallimimus at one Low Herbivore Feeder: three eat side by side, five stand nearby, sniff and look around. The leader ate first.
- When one eater is full, it walks off and the next one steps in.
- At a tall tree, a Brachiosaurus herd stands around the crown, each animal with its head in a different part of the leaves.
- A fed Gallimimus herd grazes through the afternoon. Each animal pecks at its own grass block, its hunger rises slowly, and the grass stays.

Engineering: feeding spots and the wait queue live on the feeder registry ("Needs: hunger, thirst, stamina, sleep, stress and company", F3.5). Block claims with an expiry live in the F2.9 grazing search. F2.9 owns the spot model and the order rule. F2.10 supplies dominance. See backlog F2.9 "Scope: feeding together".

#### When needs fail

Each need has four bands: satisfied, wants, urgent, harmful. A need that the park does not supply makes the animal aggressive. Then it loses health and dies.

- It never attacks a fence. Animals break only an unpowered fence: every species but the Gallimimus breaks a Low Security fence, and the Tyrannosaurus, the Triceratops, the Brachiosaurus and the Parasaurolophus also break a High Security fence (D536), at any need level, 50 % per check (fence parity F29).
- A hyper-intelligent animal climbs out at a dead fence section.
- One stress step is 1 minute, 1,200 ticks. Each active cause adds 2 stress per step. Playtests tune both.
- "Not set" values are open questions.

##### Hunger

| Band | Range | Behaviour change | Visible signal |
| --- | --- | --- | --- |
| Satisfied | 75 to 100 % | No food search. After a meal, a 5-minute cooldown (6,000 ticks, config) with no search. An urgent need skips it | Normal small acts. Plant bits or a bloody mouth fade after the meal |
| Wants | 25 to 75 % | Seeks food. A carnivore hunts if its hunt cooldown is over and stamina is at 40 % or more. Stress +2 per step | Sniffs air and ground more. Walks to the feeder. A carnivore stalks |
| Urgent | Below 25 % | Runs to food. Does not sleep. Natural healing stops (D771). Leaves the herd line on a journey | Running gait toward food. More calls and growls (proposal, lead decides) |
| Harmful | 0 % | Loses 1 health each 4 s (config). Turns aggressive. Never attacks a fence | Hurt flash and its own hurt sound at each loss. Limp below 30 % health |

- Food source order: dropped meat or items, carcasses, feeders, diet blocks.
- A starving carnivore may take its own species at the card weight (T. rex 5 %), never its own group or family.
- At 0 % a Velociraptor lasts about 2.3 minutes, a T. rex about 10.

##### Thirst

| Band | Range | Behaviour change | Visible signal |
| --- | --- | --- | --- |
| Satisfied | 75 to 100 % | No water search. A 5-minute cooldown after a drink, as for hunger | Water drips from the mouth after a drink |
| Wants | 25 to 75 % | The water search starts and widens on each miss. Stress +2 per step | Walks to a shore point. Drinks with its head at the surface. Drink clip and sound |
| Urgent | Below 25 % | Runs to water. Does not sleep. Leaves the herd line on a journey | Running gait toward water |
| Harmful | 0 % | Energy falls. Loses 1 health each 2 s (40 ticks, config), so it dies faster than from hunger | Hurt flash and hurt sound. Limp below 30 % health |

Playtests tune the thirst damage.

##### Stamina and sleep

| Band | Range | Behaviour change | Visible signal |
| --- | --- | --- | --- |
| Satisfied | 75 to 100 % stamina. Slept in its window | A herd leader may start a journey. A carnivore may hunt | Normal gait and idle |
| Wants | A third to 75 % | No new roaming journey for a leader. Rests at a herd pause | Lies down with its rest clip. Yawns |
| Urgent | Below a third | No new hunt (none below 40 %, D1253). A follower on a roaming journey rests only at critical stamina | Lies down, rest idle. Slow walk. Breathes faster (D338) |
| Harmful | 0 % | A chase ends at once. A hunt cooldown follows (120 s, proposal, lead decides), and the hunter rests until its stamina is full (D969). Prey and players escape | The predator stops, pants (fast breathing and breath sound) and lies down |

Sleep rules:

- An animal sleeps in its window when its sleep need is low, on dry ground, with no threat near.
- Damage wakes it, and it stays awake 10 s. After damage it does not sleep again for 5 to 7 minutes. A natural stir ends the sleep with no such wait, and the animal lies down again.
- A full sleep is sleep that adds up to 60 % of the animal's own sleep window. A short wake does not reset the count. A window with no full sleep is lost sleep.
- Lost sleep caps the rest part of contentment at 50 until the next full sleep. The hover box shows the tired icon.
- Lost sleep slows stamina regeneration: half rate after one missed window, 30 % after two or more. One full sleep ends it. It gives no stress (D756).

##### Company (part of stress)

| Band | Range | Behaviour change | Visible signal |
| --- | --- | --- | --- |
| Satisfied | Group near it at or above the species minimum | Normal group life | Soft contact calls. Greets a mate with its speak clip |
| Wants | Below the minimum, but with at least one other adult of its species in its group | Calls to gather. Joins any same-species group in range. No stress from company. A hatchling looks for an adult within 16 blocks | More contact calls. Looks around |
| Urgent | Alone: no other adult of its species in its group | Stress +2 per step from the first step | Calls often, paces |
| Harmful | Stress reaches the stressed band | Stressed-band results (below) | See stress |

Loneliness has no bar of its own. It is part of stress:

- A lone adult of a social species gets stress from the first step and reaches the stressed band in about 25 minutes. Two or more adults together get no company stress, even below the group minimum, so a cloned pair can breed up to a full pack or herd.
- The hover box shows the "lonely" icon when loneliness is the main cause of stress.
- The company part of contentment reads the group size.
- T. rex and Dilophosaurus have a minimum of 1, so being alone never fails this need.
- A group above its maximum splits into two groups, each with its own leader. Crowding causes no stress. A bigger herd only needs more room ("Needs: hunger, thirst, stamina, sleep, stress and company", Room, D774).
- Young do not count toward the group size until they are adult.

##### Stress

| Band | Range (threshold 50, default) | Behaviour change | Visible signal |
| --- | --- | --- | --- |
| Calm | 0 to 29 | Neutral mood. Can breed | Small acts and strolls of a calm animal, rests often, soft calls |
| Uneasy | 30 to 49 | Can still breed | Calls twice as often, looks around and sniffs more |
| Stressed | 50 to 99 | Aggressive. No breeding | Growls and warning calls, three times as many calls, paces, no relaxed acts |
| Harmful | 100 | Stress itself does no damage. Hunger and thirst cause the damage | As stressed |

Stress inputs:

- **Causes.** Each active cause adds 2 stress per step: hungry, thirsty, alone. A pen below the room that the herd needs is a cause in one step per in-game day (cramped, D774). Lost sleep is not an input.
- **Relief.** Fed, watered and in company −5 per step, so a full meter clears in one in-game day. A young that rejoins an adult of its herd after at least 30 s apart gets −10 in the next step, but not with a predator in sight (D751). A live-bait kill −20. No other drift. Maximum 100.
- **Step.** One step is 1 minute, 1,200 ticks.
- **Threshold.** One value per species, default 50. The Stress Tolerance gene moves it by up to 15 points either way (D724, see "How genes change behaviour"). Playtests tune all values.

#### Contentment

Contentment is one score from 0 to 100 that sums up how the animal is doing now. Higher is better. It is a readout with effects of its own, and stress stays as it is.

It reads the animal's present state: its needs, stress, health and safety. It never reads the genome. Genes change it only through the state they change (see "How genes change behaviour"). So a player can always see why an animal is unhappy, for example "thirsty and lonely".

##### Its parts

Each part scores 0 to 100.

| Part | Weight | Scores 100 when | Scores 0 when | Reason word below 70 |
| --- | --- | --- | --- | --- |
| Hunger | 20 | Hunger at 75 % or more | Hunger at 0 | hungry |
| Thirst | 20 | Thirst at 75 % or more | Thirst at 0 | thirsty |
| Rest | 10 | Stamina at 75 % or more, and it slept in its last sleep window | Stamina at 0. A missed sleep window caps the part at 50 until the next full sleep | tired |
| Company | 15 | Its group near it is at or above the species minimum | No mate near it. Between: mates near ÷ (minimum − 1) | lonely |
| Stress | 15 | Stress 0 | Stress 100 | stressed |
| Health | 10 | Full health | 0 health | hurt |
| Safety | 10 | No threat in its 10 × 5 × 10 box, and not hurt in the last 2 minutes | A threat in its box. Hurt in the last 2 minutes scores 50 | in danger |

- The hunger and thirst scales between the two ends are a proposal, lead decides.
- A species with a group minimum of 1 (T. rex, Dilophosaurus) always scores 100 for company.
- The safety part does not use the 1-day place memory.

##### The score

The score is the weighted mean of the parts. It never rises above the lowest part plus 50, so one failing need always shows. When hunger or thirst is at 0, it never rises above 30, so an animal with no food or no water is distressed.

Example: a fed, rested Velociraptor at full health with stress 40, thirst 30 % and no mates near it. Parts: hunger 100, thirst 40, rest 100, company 0, stress 60, health 100, safety 100. The weighted mean is 67. The lowest part is 0, so the score is 50: uneasy, "lonely and thirsty".

| Band | Score | What it means |
| --- | --- | --- |
| Content | 70 to 100 | Its needs are met. This is the healthy state |
| Uneasy | 40 to 69 | One or more needs slip. A keeper has time to act |
| Distressed | 0 to 39 | A need fails, or the animal is in danger or badly hurt |

A band changes only when the score passes the line by 5 points, so the readout does not flicker.

##### Contentment and stress

Stress stays the gate for breeding, taming and aggression (section 11.10). Contentment never gates them. A thirsty animal whose stress is still low is calm, so it can breed. But it is uneasy, so the keeper sees the problem early.

##### Effects of its own

Playtests tune these effects.

| Band | Effect | Example |
| --- | --- | --- |
| Content | Grows 10 % faster. Natural health regen 25 % faster | A content T. rex calf reaches full size in about 41 in-game days, not 45 |
| Uneasy | None | |
| Distressed | Grows 25 % slower. Natural health regen at half rate | A distressed T. rex calf takes about 60 in-game days |

Contentment has no effect on breeding or taming (stress gates them), on fence attacks (fence parity), or on disease (not in Beta).

##### Readouts

Every player gets a readout.

| Readout | Who sees it | What it shows |
| --- | --- | --- |
| Hover box | Every player who looks at the animal for 5 ticks, within 24 blocks | The name, a mood face, the worst need's icon, and one reason line in plain words with no numbers (D715) |
| Visible cues | Everyone | The body and voice signals in "What the player can see" |
| Exact numbers | A Debug Stick holder in creative, or an operator | The score, each part, the stress value, each need value and the current activity (F2.1 debug status) |

Hover box details:

- The mood face has the colour of the band. It shows two need icons if both needs are below 70. It shows no band words.
- Example: "Gallimimus", a yellow face and a water-drop icon.
- Need icons: hunger, thirst, tired, lonely, stressed, hurt, threatened.
- Reason line (D715): one line that says why the animal acts as it does, for example "Won't eat: not hungry", "Afraid of you: saw you hurt its herd" or "Needs more room". Only the most important reason shows. It sits below the breeding line. Exact values stay on the Debug Stick.
- It is the same hover box as on machines and feeders (F1.10), with the same client switch.

#### What the player can see

The hover box names the problem. The animal's body and voice show it without a look at any box.

| State | All species |
| --- | --- |
| Content | Small acts and rests, grazing or feeding at a calm pace, soft calls, sleep at night with Zzz and bubbles |
| Hungry | Sniffs air and ground, heads for food, carnivores stalk. Short-tempered: it warns a player in its space sooner and attacks if the player stays (D492). After a meal: plant bits, blood drips, bloody mouth |
| Thirsty | Walks to water, drinks, water drips |
| Tired | Yawns, lies down, slow walk. A predator gives up its chase |
| Lonely | Calls to gather more often, looks around |
| Stressed | Calls more, paces, warns sooner |
| Hurt or starving | Hurt flash and own hurt sound, a flinch at a hard hit, limp below 30 % health |

Per species, what tells a keeper content from stressed. Clips and sounds are the species' own, with no stand-ins. The stressed signs are a proposal, lead decides.

| Species | Content signs | Stressed signs |
| --- | --- | --- |
| Tyrannosaurus | Slow patrol, sniffing, scratch and shake body, breath sound, sleeps through the night | Growls, roars without a target, paces the fence line |
| Velociraptor | Pack close together, soft calls, sneezes, sleeps in turns | Screeches and hisses, lone raptor calling, restless look around, pacing |
| Dilophosaurus | Curious head tilts, speak, still waits by water | Hoots, half-open frill without a target (needs the intimidate clip), pacing |
| Triceratops | Grazing, snorts, herd spread out | Growls, head shakes, faces the keeper, ram wind-up sooner |
| Brachiosaurus | High browsing, slow look around, deep calls, rests in open ground | Bellows, stomps, keeps moving, does not lie down |
| Gallimimus | Ground pecking, burps, chirps, sentry by the leader, spread herd | Bunched herd, startles at small things, screech alarm calls, runs often |

Effects that help a keeper (all in Beta): drinking drips, plant bits, blood drips and bloody mouth, foggy breath, yawn, sneeze, snort, Zzz and bubbles, snow cover while sleeping in snow, footprints and dust trails.

#### Behaviour profile per species

Temperament ratings are out of 10. Active hours, personal space and threat answers are in "The seven species".

| Species | Aggression | Intelligence | Group tendency | Metabolism | Group size and kind |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 7 | 3 to 4 | 2 to 3 | 7 to 8 | 1 to 2, solo or pair |
| Velociraptor | 7 to 9 | 6 to 8 | 6 to 9 | 5 to 6 | 3 to 6, pack |
| Dilophosaurus | 5 to 6 | 2 to 4 | 3 to 5 | 4 to 6 | 1 to 3, loose group that hunts together |
| Triceratops | 5 to 7 | 1 to 2 | 6 to 7 | 5 to 7 | 4 to 6, herd |
| Brachiosaurus | 1 to 2 | 0.5 to 1 | 5 to 7 | 8 to 10 | 3 to 5, herd |
| Gallimimus | 1 to 3 | 2 to 3 | 7 to 10 | 7 to 8 | 6 to 12, herd |
| Parasaurolophus | Not set | 2 to 3 (guess) | Not set | Not set | 5 to 10, herd |

| Species | Diet and feeding style | Hunting style | Signature behaviours |
| --- | --- | --- | --- |
| Tyrannosaurus | Prey by clade on its card, players and villagers included. Scavenges. Carnivore feeder | Solo or pair. Stalks, then sprints. In a pair one chases, one circles | Roar with screen shake. Breaks an unpowered fence of either kind (D536). Stalk |
| Velociraptor | Scavenges. Carnivore feeder, live bait | Pack: one target, flank places, attack together. Creep, then pounce. Hides by paths when hungry | Pack flank and pounce. Hyper intelligence from hatch. Sneeze. Laugh call. Breaks an unpowered Low Security fence (D536) |
| Dilophosaurus | Carnivore feeder, live bait | With its group. Hides by paths and springs out. Spit blinds and poisons | Intimidate display. Spit blob. Curious head tilt. Breaks an unpowered Low Security fence (D536) |
| Triceratops | Grazes low plants. Herbivore feeder at ground height | None | Ram wind-up and charge. Low grazing. Snort. Breaks an unpowered fence of either kind (D536) |
| Brachiosaurus | Browses high leaves, rears to reach. Very Tall Herbivore Feeder | None | High browsing on hind legs. Bellow. Ripples and screen shake. Breaks an unpowered fence of either kind (D536) |
| Gallimimus | Pecks low plants, eats dropped meat and eggs. Herbivore and carnivore feeders | None | Herd travel, sentry, startle, burp. Breaks no fence (D536) |
| Parasaurolophus | Grazes low plants, stands up on two legs for high leaves. Herbivore feeder | None | Walks on four legs, runs on two. One of three crests by fossil biome. Loud herd call. Breaks an unpowered fence of either kind (D536) |

- Every Dilophosaurus carries poison from hatch. Every Velociraptor carries hyper intelligence from hatch: it opens chests and climbs out at a dead fence section.
- The Brachiosaurus herd keeps to open ground.
- Genes move every column of these tables. See "How genes change behaviour".

#### How genes change behaviour

Genetic editing while cloning changes the dinosaur's behaviour. Each gene group must change the animal in Beta (section 11.6). The groups are core stats, needs, behaviour, and breeding and survival.

**How a gene reaches behaviour.**

- A gene holds a percent change from the species base. The donor table supplies the percents, and it wins over the code (section 11.6).
- Each clone's stats also vary a little at hatch, even with no edits (F1.5). Intelligence and the gene effects on behaviour read the genes only, not this variation. So two unedited raptors have the same intelligence, warning cooldown and sight range (D726).
- F1.5 turns the genome into the animal's values: base × (1 + gene %).
- The behaviour code reads those values only: need rates, group sizes, dominance, reach, the sleep hours. It never reads the genome directly.
- Energy, Aggression and Stress Tolerance also change how long a calm animal walks and stands, by up to a third at ±100 % (D1247).
- Contentment reads the state that results (see "Contentment").

A percent in the "Range or limit" column is a donor value from the donor table, unless the cell says otherwise. Playtests tune the effect sizes. An effect size that is still open is marked "proposal, lead decides".

##### Behaviour genes

Section 11.6: aggression, intelligence, herd size, pack size, tamability, nocturnal.

| Gene | What it changes in behaviour | Range or limit |
| --- | --- | --- |
| Aggression | Default aggression, dominance, temperament, notice range (bullets below) | Hoglin +87 %, polar bear +45 %, axolotl +15 % |
| Intelligence | Search radius, retry delay, failed-target memory, detection chance (bullets below) | Wolf +75 %, dolphin +75 %, cat +50 %, fox +30 %, sheep −25 %, chicken −50 % |
| Herd size, pack size | The company minimum and maximum: how many mates it needs for low stress, and how big a group it joins | Section 11.16 group size × (1 + gene %), rounded, at least 1 |
| Tamability (domesticity) | Lowers the trust a player needs to tame it ("Taming", Release 1). No effect in the Beta | Trust threshold ÷ (1 + gene %), never below a quarter of the base |
| Stress Tolerance | Raises the species stress threshold, so the animal stays calm longer. It also falls asleep sooner in its sleep window and stands its ground longer before it retreats (D722). A basic number gene, not a special gene | Calm donors, for example cat and sheep. Donor values: not set (F1.5 task plan). At +100 %: threshold +15, drowsy chance × 1.25, retreat only from 2.5 × its threat. At −100 %: threshold −15, × 0.75, retreat from 1.5 × (D724, D722) |
| Nocturnal | Moves the sleep window (bullets below). Darkness costs a nocturnal or cathemeral animal less sight; its sight range does not grow at night (D723) | One step at most (proposal, lead decides). Spider +75 %, bat +25 % |

- **Aggression.** Species base, out of 10: T. rex 7, Velociraptor 7 to 9, Dilophosaurus 5 to 6, Triceratops 5 to 7, Gallimimus 1 to 3, Brachiosaurus 1 to 2.
  - It is one of the three dominance inputs, so a high gene leads and wins rank contests more often (dominance weight 0.2, proposal, lead decides).
  - At +50 % or more, a species that is neutral when fed warns and attacks by gene.
  - An aggressive animal notices players farther away and warns sooner. At +100 % it notices players 15 % farther away and its warning cooldown is a third shorter. At −100 % it notices them 15 % less far and waits a third longer (D724). Players who want "sport hunting" raise it.
- **Intelligence.** How efficient and smart the animal is in what it does and what it puts first. A low value makes it more prone to inefficient decisions and less able to meet its needs.
  - It also feeds the social and stress genes, and a group "guides" a low-intelligence animal.
  - Species base: Brachiosaurus 0.5 to 1, Triceratops 1 to 2, Gallimimus 2 to 3, Dilophosaurus 2 to 4, T. rex 3 to 4, Velociraptor 6 to 8. Hyper intelligence adds 15 %.
  - An animal's intelligence is the middle of its species range, moved by its intelligence gene and by hyper intelligence, at most 10. Nothing is rolled at hatch (D726).
  - With intelligence I on the 0 to 10 scale after genes: (1) the food and water search radius is × (0.75 + 0.05 × I), and the retry delay is ÷ the same factor.
  - (2) A failed target stays remembered × (1 + 0.05 × I), so the animal stops trying an unreachable feeder sooner.
  - (3) The detection chance (F2.21) rises by I points.
  - (4) It remembers more food and water spots: 1 below 4, 2 from 4, 3 from 7 (D386, start values).
  - Example: an unedited Velociraptor (intelligence 8.05: the middle, 7, plus its hyper intelligence) searches × 1.15, an unedited Brachiosaurus (intelligence 0.75) × 0.79. The raptor's search ring is about 46 % wider, so it finds a new feeder sooner (D726).
- **Herd size, pack size.** Herd size acts on herbivores, pack size on carnivores. A larger minimum makes a small group lonely sooner (company part of contentment).
  - Rounding: proposal, lead decides.
  - Donors: wolf +75 % ("max pack size of carnivores"), sheep and cow +50 % ("herd size for herbivores"), goat +25 %, dolphin +20 %. Cat and ocelot lower it.
- **Tamability donors.** Wolf +100 %, cat +45 %, horse +40 %, parrot +30 %, mule +30 %, llama +25 %, axolotl +15 %, ocelot −35 %, hoglin −75 %.
- **Stress Tolerance.** The design doc calls it "Lower Threshold Stress".
- **Nocturnal.** At +50 % or more the window moves one step toward nocturnal (diurnal to cathemeral to nocturnal). At −50 % or less it moves one step back (proposal, lead decides).
  - A smaller value moves the window edges by up to 2 hours, the bat's "mild reversal".
  - A diurnal herbivore moved one step gets cathemeral windows of its own (see "Daily routine").

##### Need genes

Section 11.6: stomach capacity, eat rate, thirst, energy. Each one changes how fast a need drains or fills. So it changes how often the animal seeks food, water or rest, and so its contentment.

| Gene | What it changes in behaviour | Range or limit |
| --- | --- | --- |
| Stomach capacity (hunger) | How much it eats and how fast hunger drains, so how often it walks to food and waits at a shared feeder. High hunger raises stress and lowers energy | T. rex hunger 80 (card). Panda +75 %, llama +30 %, camel −25 %. A larger size also raises hunger |
| Eat rate | How long a bite takes. A slow eater holds a feeding spot longer, so the queue at a shared feeder moves slower | Panda −10 % |
| Thirst | How fast thirst drains, so how often it walks to water. Lack of water lowers energy and kills faster than hunger | T. rex thirst 70 (card). Camel −30 % |
| Energy (metabolism) | The stamina maximum: how long a chase lasts, when a herd leader may start a journey (75 % stamina), and how often it rests | Section 11.16 energy (Gallimimus 203, Brachiosaurus 244). Camel +35 %, sniffer −25 % |

The sniffer donor gives a "decrease in metabolism for herbivores".

##### Stat genes that shape behaviour

| Gene | What it changes in behaviour | Range or limit |
| --- | --- | --- |
| Size | Dominance, reach and body width (bullets below). A bigger size also costs more hunger and less speed | Inside the species range. T. rex adult 3.78 to 6 blocks (card). Hoglin +75 %, polar bear +50 %, rabbit −75 % |
| Speed | Chase and escape. A faster predator closes the gap before its stamina ends. Faster prey escapes. Herd walk speeds scale with it | Edit limits (section 11.6). Fox +70 %, rabbit +50 %, turtle −50 % |
| Strength and defense (with health) | The fight or flee choice (bullets below) | Polar bear strength +50 %, defense +75 %. Panda defense −50 % |
| Jump | It climbs ledges it could not climb before, so it reaches more ground and food. Large dinosaurs cannot jump | Frog +43 %, horse +30 %. Cap below 8 blocks |
| Underwater capacity | Deep water costs less on its path, so it wades or swims where others walk around (section 11.10 water rule) | Turtle +125 %, dolphin +75 %, nautilus +35 % |
| Heat resistance | A lower path cost near fire, lava and magma, scaled by the gene. It also takes less fire damage (F1.5) | Hoglin fire resistance +55 % |
| Health regen | It recovers sooner after a fight, so its health part of contentment returns sooner | Axolotl +55 %, sniffer +43 % |
| Immunity | Shorter Poison, from a Dilophosaurus spit or a potion (F1.5). No behaviour change | Section 11.6 |
| Fertility, egg clutch, gestation time | The breeding roll, the clutch size and the days to laying (F2.22) | Mule fertility −40 %, frog clutch +25 %, armadillo gestation +40 % |

There is no vision gene. Night sight is part of the Nocturnal gene (see "Behaviour genes").

- **Size.** Size is a dominance input. A bigger animal browses higher (reach band × growth, F2.9). A wider body means fewer animals fit at one feeder, and herd spacing grows.
- **Strength and defense.** The prey pick compares threat, so a stronger animal takes bigger prey and is a threat to more animals. Very high stress raises attack damage.
  - A standing animal compares its threat with the attacker's. A carnivore adds the summed threat of its group.
  - It retreats when the attacker's threat is more than 2 × its own. The Stress Tolerance gene moves this from 1.5 × to 2.5 × (D722).
- **Jump.** A strong jump edit can clear the 3-block low-security fence. It never clears the 8-block high-security fence.

##### Special genes

Section 11.6: all seven are in Beta.

| Gene | What it changes in behaviour | Range or limit |
| --- | --- | --- |
| Hyper intelligence | Takes items from chests, notices when an electric fence is off. +15 % to intelligence and to food and water detection | Slots: 1 at 50 %, 2 at 75 %, 3 at 100 % DNA. Every Velociraptor carries it from hatch |
| Camouflage | Players find it hard to see while it stands still. A camouflaged ambusher waits no longer. Hiding costs stamina, and at about half stamina the animal shows itself (D871) | T. rex, Velociraptor, Dilophosaurus |
| Thermal detection | It senses players through walls within a range, so a hidden player still gets noticed and warned. A player close to fire, lava or a lit campfire is hidden from it (D870) | T. rex, Velociraptor, Dilophosaurus. Range: set in the F2.21 task plan |
| Poison | Its bite, and the Dilophosaurus spit, poisons. Its choices do not change | Found in the Dilophosaurus. Every Dilophosaurus carries it from hatch |
| Gender swapping | Changes gender only in a one-gender group (bullets below). Its skin stays | 10 in-game days |
| Lysine contingency | It needs lysine from food, or it falls into a coma and dies (bullets below) | Any species |
| Bioluminescence | Its own choices do not change. Darkness does not hide it, so prey and hunters see it at night as by day (D871) | All seven species. One glow mask per species, shared by all its skin sets |

- **Hyper intelligence.** After it notices an unpowered fence, it walks to the dead section and climbs out. This is an approved exception to fence parity.
- **Gender swapping.** It starts only when no animal of the other gender is in the group. It commits on day 8 if no animal of the other gender came, and finishes on day 10.
- **Lone female.** A female with this gene that is completely alone can, very rarely, lay one fertile egg with no male. The young is a weaker copy of its mother (D872).
- **Lysine contingency.** Lysine comes from lysine-rich plants, chicken or eggs. A carnivore eats lysine plants only when no other lysine is near.
  - A full reserve lasts 3 in-game days. Lysine-rich food (chicken, eggs) tops it up.
  - When the reserve is empty, the animal falls into a coma (sleep) and dies 1 in-game day later (config). Playtests tune it.

##### Diet genes and quirks

Section 11.6: diet genes and quirks are in Beta.

| Gene | What it changes in behaviour | Range or limit |
| --- | --- | --- |
| Grass eating, mushroom eating | Adds grass or mushroom blocks to a herbivore's diet, so it grazes new blocks and finds food in more places | Goat, sheep, cow (grass). Mooshroom (mushrooms). Sniffer: torchflower seeds, +25 % regen while it eats them |
| Clucking | It clucks at a random moment every 2 to 5 minutes (config) | Chicken, "small chance" |
| Sound imitation | It copies the sound of a mob near it, as a parrot does, at a random moment every 2 to 5 minutes (config) | Parrot, "small chance" |
| Item carrying | From Release 1 (R04): a tame animal carries a few items for its owner, like a llama with a chest | Llama |
| Spit (llama) | It spits now and then, like a llama. Small knockback, no damage | Llama, "small chance of spit ability (no venom)" |

##### Abnormal behaviour from heavy editing

A genome with many donors or many edits can roll one abnormal behaviour at hatch (section 11.6). The chance grows with donor share and edit count. An animal has at most one.

- Stresses easily (threshold −20).
- Flipped day and night.
- Loner (maximum group 1).
- More aggressive (+30 %).

Every abnormal animal still warns before it attacks. The Debug Stick names the abnormal behaviour.

##### Heredity of behaviour genes

| Gene | How a bred young gets it | Range or limit |
| --- | --- | --- |
| Number genes (aggression, intelligence, herd and pack size, tamability, nocturnal, the need and stat genes) | The middle value of its parents plus the clone variation | Inside the edit limits |
| Choice genes (special gene, skin, Triceratops horn set, Triceratops horn colour) | Each comes from one parent, picked at random | One parent |
| Pigment genes | One copy of each gene from each parent. A condition shows with two copies (D936). Vitiligo and chimerism are not passed on | Two copies to show |
| Colour layers | One copy per parent. The more common palette shows and the other copy hides. A tie is drawn once at laying. The shown colour blends 0 to 25 % toward the other copy; the copies passed on stay unblended. A clashing layer tries the parents' copies before a slight tint shift (D799) | Small blend, no drift |
| Quirks | Each parent that has the quirk passes it with a 50 % chance | 50 % per parent |
| Abnormal behaviour | It can take the abnormal behaviour of one parent | One parent, 50 % |

- Two calm, sociable parents breed a calm, sociable young.
- The egg stores the mix when it is laid, and a player can sample it. The small variation rolls at hatch.

#### Art needed

See Art list → each species, Dinosaur effects, Dinosaur hover box. Shared with F2.14.

- Idle clips: idle 1, idle 2, yawn, sneeze, sit, curious, ground peck, sentry, startled, shake body, scratch, speak, limp.
- Calls: contact, nest, mating, hatchling. Hurt sounds.
- The dinosaur hover box shows the name, 3 mood faces and 7 need icons. When a reason applies to the player who looks, it also shows one reason line in plain words, and the breeding line when that applies. Code draws the text (D715).

#### Today in the code

- Behaviour runs as one list of tasks in the dinosaur.
- Each species config sets `activity_window` (D97). Only the three cathemeral configs (Dilophosaurus, Tyrannosaurus, Velociraptor) also set `sleep_windows`, with their two D98 windows. A diurnal species uses the built-in window, 16,000 to 24,000 ticks.
- The idle pick only changes the standing clip.
- No species looks at a player, flees, or warns a player before an attack. Every species plays the T. rex roar.
- Stress and social do nothing. No contentment score and no hover box for dinosaurs exist.
- No animal swims. An animal in deep water sinks to the bottom and drowns if it cannot climb out.

**Engineering:** backlog F2.3, F2.5, F2.9, F2.17, F2.18 and F2.22 (new package). Scope owned here: the activity ladder, the strolls, the small acts and the looks (F2.3), what stress changes in them (F2.5), the temperament mapping (from F2.21). It adds feeding together (with "Needs: hunger, thirst, stamina, sleep, stress and company", F2.9, F2.10 and F3.5), contentment, and the behaviour gene readers (with F1.5).

**Changed since last review:** A lone predator first checks where its lost prey was heading (D712). The hover box adds one reason line (D715). Stress Tolerance also moves drowsiness and the retreat line, and the aggression and Stress Tolerance effects have sizes (D722, D724). Intelligence is the middle of the species range moved by the genes, with no roll (D726). Up to 8 danger places, also from harm it saw (D734). No healing while starving (D771). Lost sleep builds up: 30 % stamina regeneration after two missed windows (D756). A young calms faster when it rejoins its herd (D751). A pen too small for the species and the herd size adds stress (D774). Bluff charges and circling in a fight are in Beta (D528, D529). Hunters prefer young, hurt and stray prey (D520). A stalk ends when the prey's group notices the hunter (D521). Hungry members make the leader hunt (D522). A fight is weighed again while it runs (D523). Fights move rank (D524). Speed builds up and falls off by body size, and a tired animal does not sprint (D525). Animals wade up to about half their height, long necks deeper, cross shallow rivers a little slower and climb out at ledges (D382 to D384). Intelligence sets how many food and water spots an animal remembers (D386). Pairs count as company: only a lone adult gets the alone stress. Herd water trips. No scent trails. No home territory. Brachiosaurus defends. Carnivores stand or retreat by threat. Raptors hatch hyper-intelligent. Gallimimus is an omnivore. Loneliness is part of stress. Lost sleep gives no stress. Nest from vanilla blocks. Animals wade, then swim, by water depth against body height, with no vanilla bobbing. Triceratops horn set and horn colour come from one parent. Small acts have a reason and a chance, strolls differ by species, and looks find food, water and the way (D1247 to D1249).
### Species core

**Built by:** F2.1, F2.2, F2.6, F2.7, F2.8, F2.11, F2.16 and F2.26.

"Species core" gives the six species their own stats, smooth growth, real-size bodies, hits that land where you aim, and a carcass when they die.

#### At a glance

- **Cloned only.** Dinosaurs never spawn in the world. Cloning is the only source.
- **Smooth growth.** A hatchling is small and weak. Over in-game days it grows smoothly to adult size, and its body, hitbox and stats grow with it.
- **Young need care.** Young animals follow a parent, cannot hunt and need care.
- **Aimed hits.** An arrow in the head hurts more than an arrow in the tail.
- **Natural pose.** The body leans a little to fit uneven ground, and hits still land where you aim (D380).
- **Carcass.** A dead dinosaur leaves a carcass that drops meat, bones and special pieces. It decays after one in-game day.
- **No two alike.** Each clone differs in stats, size, layer colours and rare pigment conditions.

#### Not in Beta

- Baby models. The adult model scales down.

#### Behaviour

- **Clone variation.** Each clone differs in stats, size (with gender weights), layer colours and rare pigment conditions. The roll happens at hatch.
- **Growth.** Growth is smooth, with no steps. Size, hitbox and stats grow with the animal. Health grows faster early: at a quarter grown, a young animal already has half of the way to adult health (D485).
- **Movement box.** It covers torso and legs. An animal fits any gap that its body fits.
- **Hit parts.** They cover the visible body: one head, a neck chain, two torso parts, one part per leg, a tail chain.
  - No arm parts and no frill part.
  - Parts follow the real clips.
- **Attacks land with the clip.** A bite hits when the jaws close in its clip, and reach counts from the jaws, horns, claws or tail tip that strike (D335). Each attack hits only where that part passes: a tail whip behind and to the sides, a bite in front (D991).
- **Terrain.** Neck and tail bend away from blocks. Feet sit on the ground.
- **Weight.** Each species has an adult mass, and young animals are much lighter. A hit or a blast pushes a light animal more than a heavy one. Most hatchlings fly back as far as a pig, and a Brachiosaurus hatchling a little less. A grown Tyrannosaurus, Triceratops or Brachiosaurus does not move (D741).
- **Standing on a back.** A player can stand on the back of a still adult Tyrannosaurus, Triceratops or Brachiosaurus, or of a large young one. When the animal starts to move, turns or lies down, the player slides off to one side. A fall from the back hurts as a normal fall (D762).
- **Body push.** A neck, leg or tail gently pushes the player and small animals aside, young dinosaurs included. The push can move them into a fence, fire or lava, or off a ledge (D763).
- **Wounds that matter.** A few hard hits on an adult's leg in a short time lame it: it moves slower for about 2 minutes. A wounded head, leg or tail strikes softer. A content animal mends sooner, and a starving one does not mend. Such a wound also bleeds. Running costs the most blood, and lying down closes the wound, so a hurt animal looks for a quiet place. An animal can bleed to death. The player can follow the blood spots, and hunters do not. A hunter prefers a lamed animal. Young animals get marks only (D707, D1254).
- **Berry bushes.** A sweet berry bush neither slows nor hurts a dinosaur, at any age. Cactus, fire and lava still hurt (D793).
- **Carcass.** A carcass stays for a time and then decays. It drops meat and bones and gives a DNA sample.

#### Stats

Tyrannosaurus has a real species card. The other five species use interim working values until their real cards exist. Each real card replaces its column.

| Stat | Tyrannosaurus | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| Health | 155 | 35 | 40 | 40 | 140 | 300 |
| Damage | 16 | 8 | 6 | 3 | 13 | 12 |
| Defense | 12 | 4 | 3 | 2 | 14 | 10 |
| Speed | 0.50 | 0.65 | 0.55 | 0.75 | 0.35 | 0.25 |
| Energy | 203 | 149 | 135 | 203 | 162 | 244 |
| Group size | 1 to 2 | 3 to 6 | 1 to 3 | 6 to 12 | 4 to 6 | 3 to 5 |
| Full size (in-game days) | 45 | 29 | 31 | 31 | 47 | 57 |
| Hit parts | 13 | 12 | 11 | 12 | 12 | 17 |
| Adult mass (kg) | 3,820 | 425 | 400 | 600 | 6,940 | 56,400 |

- Tyrannosaurus extra card values: regen half a heart per 15 ticks, hunger 80, thirst 70.
- Full size is at the neutral growth rate. Contentment changes the rate (F2.17). Playtests tune it.
- The hit-part layouts are in `docs/dinosaur-hitbox-layouts.html`.

#### Size

- **Scale:** 1 metre = 1 block.
- **Tyrannosaurus:** most adults are 4 to 6 blocks tall, 5 on average. Some are as small as 3.8 or as tall as 6.2 (D1240). An average hatchling is 0.40 blocks and an infant 1.60.
- **Young of every species:** use the T. rex ratios. Hatchling is 8 % and infant is 32 % of adult height. Playtests tune them.
- **Triceratops:** most adults are 3 to 4 blocks tall at the top of the frill, 3.5 on average. Some are as small as 2.9 or as tall as 4.1 (D1240).
- **Brachiosaurus:** most adults are 12 to 15 blocks tall, 13.5 on average. Some are as small as 11.7 or as tall as 15.3 (D1245).
- **Interim adult heights until real cards exist:**
  - Dilophosaurus about 3 blocks.
  - The other two species stay near their size today.

#### Hit damage

| Part | Head | Neck | Torso | Legs | Tail |
| --- | --- | --- | --- | --- | --- |
| Damage multiplier | ×1.5 | ×1.25 | ×1.0 | ×1.0 | ×0.5 |

#### Carcass and drops

- A carcass lasts 1 in-game day (24,000 ticks), then it decays.
- A carcass shows its age. Its colour darkens and dulls in 4 steps over the day. Code tints the skin, so it needs no new art (D526).
- A right-click on any part of the carcass, head, leg or tail, harvests once per click. Looking at any part of a dinosaur or a carcass shows its name, never "part" (D434).
- Drops: raw and cooked meat per species, fresh bones, tissue.
- Special drops: only the named pieces, the Velociraptor toe claw, the Triceratops horn and the T. rex tooth. No other species drops teeth.
- Each species has a death clip and a dead pose (see "Animations, sounds and visual effects per species").

#### Models

- One adult model per species. No baby model: the adult scales down.

#### Art needed

See Art list → each species (Sprites: raw and cooked meat), Fossils and amber (fresh bones, soft tissue, Tyrannosaurus tooth, Velociraptor toe claw, Triceratops horn).

#### Today in the code

- The six species walk in the game, but their data holds old placeholder stats.
- Death leaves no carcass.
- Each species has one plain box with no hit parts.

**Engineering:** backlog F2.1.

### Appearance

**Built by:** F2.4.

"Appearance" makes each animal show its own genome: gender, skin set, layer colours and its pigment genes.

#### At a glance

- **Gender.** Males and females look different.
- **Skin set from the dig site.** The biome group that gave most of the DNA sets the skin set. At 100 % DNA the player picks any set.
- **Unique colours.** Each colour layer has its own tint, so no two clones look the same. A colour that a clone roll, a laying or an edit gives is never the same shade as the animal's other layers: a too-close colour shifts a little (D796). Animals already saved keep their colours.
- **Eyeshine** (D812). The eyes of every species glow in the dark, as a spider's do. The glow keeps the eye's pattern at full brightness: the iris glows in the species' eyeshine colour, the pupil at 55 % of it, and the highlight stays white. It stands out at night and in caves. Closed eyelids hide it: a blink, sleep and death. Each species has its own colour: the Tyrannosaurus green-yellow, the Dilophosaurus mustard, the Velociraptor amber gold, the Triceratops orange-red, the Brachiosaurus light green, the Gallimimus light blue and the Parasaurolophus pale lemon.
- **Pigment genes.** Fourteen hidden colour genes, such as albino, melanistic and piebald, plus vitiligo with age and the rare chimera. About one clone in twenty shows one. Carriers look normal and pass them to their young (D936).
- **Raptor looks.** A Velociraptor from Nublar biomes is a Nublar raptor. One from Sorna biomes is a Sorna raptor. Mixed looks come from breeding or advanced editing.
- **Triceratops horns.** Each Triceratops shows one of four horn sets in one of three horn colours. The player picks and edits both in the Sequencer. Bred young inherit them.
- **Stuck arrows.** Arrows stay where they hit and drop off over time (D764).

#### Not in Beta

- The named raptors Blue, Charlie, Delta and Echo.
- The T. rex Big Eatie and Little Eatie sets.
- The JW looks for T. rex, Velociraptor and Triceratops.

#### Layers and colours

- Male and female have different textures.
- Each editable layer varies in colour, tint, opacity and strength.
- Claws, teeth, nostrils, eyes and mouth never change.
- Colour editing has a primary and secondary colour mode and a per-layer mode.
- Pigment conditions move the colours of the normal layers. Piebald, abundant, vitiligo and chimera patches are masks that code makes from the model. No condition has a texture of its own.
- A colour that a clone roll, a laying or an edit gives is never the same shade, as drawn, as the animal's other colour layers. A slightly different shade is enough, and a too-close colour shifts a little (D796). Animals already saved keep their colours.
- A species file may link two marking layers, so that their colours stay related but never equal. None of the six species does this (D796).
- A new lab clone's unset layers may take colours near its body colour: near in hue and within one lightness step (D718, D798). A species file may sort its layers into more families, each with its own lead layer (D797). Edited, inherited and saved colours never change.
- The female Dilophosaurus is 10 % larger than the male: 3.31 against 3.01 blocks.
- **Failure:** a copied layer does not count. A male skin that copies the female skin is missing art.

#### Skin sets in Beta

Each set is complete, with every layer, for both genders. "Yes" means that the set needs every layer for that gender.

| Species | Set | Female | Male |
| --- | --- | --- | --- |
| Tyrannosaurus | JP (Rexy female, "Ember" male) | Yes | Yes |
| Velociraptor | Nublar | Yes | Yes |
| Velociraptor | Sorna (JP3) | Yes | Yes |
| Dilophosaurus | JP (JP female, JWD male) | Yes | Yes |
| Dilophosaurus | JPTG (its JP3 set) | Yes | Yes |
| Triceratops | JP | Yes | Yes |
| Triceratops | JP3 Sorna | Yes | Yes |
| Brachiosaurus | Nublar (JP female, JW male) | Yes | Yes |
| Brachiosaurus | Sorna (JP3) | Yes | Yes |
| Gallimimus | JP | Yes | Yes |
| Gallimimus | JW | Yes | Yes |

- **Velociraptor crest and quills:** layers, not sets. Every body can have either crest, and every male can have head quills or none.
- **Dilophosaurus JPTG:** one body for both genders. The male's colours have 65 % of the strength of the female's, the frill too.
- **Velociraptor Sorna:** uses its own JP3 model (`velociraptor_adult_JP3.bbmodel`) and the Sorna clip list.
- **Brachiosaurus Sorna (JP3):** uses its own JP3 model.
- **Skin sets on other models (D809):** every skin set also draws on the other models of its species. The body layers move onto the other model. The model keeps its own eyes, mouth, nostrils, teeth and claws, in the set's colours. A female set draws only the female look, a male set only the male look.
- **Size and movement per skin set (D795):** a skin set can make an animal taller or shorter and change its walking, running and turning speeds.

#### Skin set by biome group

- The one biome group with the largest share of the sequenced DNA decides. A tie gives the JP/Nublar base set, also when both groups belong to one set.
- Amber counts by its biome group.
- DNA from a syringe draw or from remains has no fossil biome, so it does not count.
- At 100 % DNA the player picks any set.

A dash means that the species has no ore in that group. Velociraptor cells give the base set only.

| Species | Desert | Badlands | Plains | Forest | Taiga | Hills | Swamp | River | Caves |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | JP | JP | JP | JP | JP | JP | – | – | – |
| Triceratops | JP | JP3 Sorna | JP | JP3 Sorna | JP3 Sorna | JP3 Sorna | – | JP | JP |
| Velociraptor | Nublar | Sorna | Nublar | – | – | Sorna | Nublar | Nublar | Sorna |
| Gallimimus | JP | JW | – | – | – | – | – | JP | JW |
| Brachiosaurus | Sorna | Nublar | Nublar | Sorna | – | Sorna | Nublar | Nublar | Nublar |
| Dilophosaurus | JP | JPTG | – | – | – | – | – | JP | JP |

- In the game: a player who digs in the obvious place (desert or badlands) gets a classic look. A player who wants a rare look digs in a minor biome on purpose.

#### Pigment genes

Fourteen colour conditions are hidden genes that every species can carry (D936, D937). Real animals show them rarely: albinism about 1 in 10,000 to 30,000, black big cats about 10 %, piebald deer under 1 to 2 %.

- **Four genes, two copies each.** Each young gets one copy of each gene from each parent. A condition shows only with two copies, so a carrier looks normal. Two carriers give about one showing young in four.
  - **Dark pigment:** albino, amelanistic, ino, hypomelanistic, isabelline, melanistic.
  - **Yellow pigment:** axanthic, xanthic, cyan.
  - **Red pigment:** anerythristic, erythristic.
  - **Pigment cells:** leucistic, piebald, abundant (stripes that grow and merge).
- **Looks stack.** Conditions on different genes show together. The first one, in the order of the list above, sets how light the animal is. The second adds its colour on top. A melanistic, erythristic Tyrannosaurus is wine-red. An animal that loses its yellow or its red turns neutral, never blue or lavender. About 1 lab clone in 500 shows two conditions.
- **Coloured animals.** A hypomelanistic or isabelline animal keeps its own colour, paler: a blue animal is a paler blue. The other conditions give their own colours.
- **No two alike (D949).** Each animal rolls its own strength for a colour condition at hatch: 60 to 100 % of the way from its natural colours to the condition's colours. Two xanthic animals are both clearly yellow, one softer than the other. A young rolls its own strength; it does not inherit its parents'.
- **Patches are its own (D950).** Young inherit a condition, never its patches: every animal rolls its own patch layout at hatch.
  - **Piebald:** each animal has one of four patterns:
    - white feet, belly, face and tail tip with a few dark islands (50 to 75 % white)
    - white splashes with soft edges (12 to 30 %)
    - rounded dark spots on white (60 to 80 %)
    - mottled (45 to 70 %).
  - **Abundant:** each animal rolls how far its stripes grow, from slightly thicker stripes (20 %) to stripes merged into dark blocks with a little base colour showing (100 %) (D953). At 100 % each pattern has grown by half its own area.
- **They filter the animal's own colours.** A condition changes the shown layer colours, the player's picks and inherited colours included, and the copies passed on stay unchanged. It works on every skin set and both sexes.
- **Eyes, mouth, claws and the other detail layers change too**, as the condition needs: albino red-pink eyes, ino pink eyes, amelanistic orange eyes. This is the one exception to "fixed layers never change".
- **Two conditions are not genes and are never passed on (D937):**
  - **Vitiligo:** white flecks appear on 1 adult in 50 in the first 10 in-game days after it is fully grown. An animal that stays stressed a long time is twice as likely to get it (D945). Each animal has one of two patterns: a frosting over 20 to 45 % of the body, or patches that start at the face and cover 8 to 25 %. It spreads at its own speed, over 10 to 40 in-game days. About a third stop spreading part way and stay lightly spotted for life (D951). An animal that shows a pigment condition never gets vitiligo.
  - **Chimerism:** 1 egg in 500, lab or nest, hatches with two colour sets across its body and two eye colours, one of them pale blue (D946). Its second colour set is a normal palette roll of its species, and each half has its own pigment genes. The split runs nose to tail, across the body or slanted, rolled per animal; 1 chimera in 5 shows a patchwork of large blocks of each set instead of one line (D952).

**Rarity per lab clone (D940, D941).** About 1 clone in 20 shows a condition, as before. The rest of the time a clone may still carry one copy.

| Tier | Conditions | Carries one copy | Shows |
| --- | --- | --- | --- |
| Common | Melanism, hypomelanism, erythrism | 1 in 8 | 1 in 100 |
| Uncommon | Abundism, xanthism, isabellinism, piebaldism | 1 in 20 | 1 in 330 |
| Rare | Albinism, amelanism, anerythrism, axanthism, ino, leucism | 1 in 40 | 1 in 800 |
| Very rare | Cyanism | 1 in 100 | 1 in 1,000 |

**Fossil biome (D947, D948).** Fossils from some biomes make some genes likelier, by that biome's share of the sequenced DNA: up to +50 % on both chances at a 100 % share. For pigment, a fossil or amber from lush caves, badlands, a desert, a swamp or a dark forest remembers its exact biome as well as its biome group. These fossils stack per biome. Skin sets still use the groups.

- The exact biome decides first:

| Exact biome | Favours |
| --- | --- |
| Snowy biomes | Leucism, albinism |
| Jungle, dark forest | Melanism, abundism |
| Badlands, savanna | Erythrism |
| Desert, beach | Isabellinism, hypomelanism |
| Swamp, lush caves | Xanthism, axanthism, cyanism |

- A biome not in that table uses its group: taiga white, forest dark, desert pale, swamp and river xanthism, axanthism and cyanism. Plains, hills and caves favour nothing.

**Donors (D939).** Rabbit DNA raises the albino chance (D579). The same rule gives pink axolotl leucism, black cat melanism, blue parrot axanthism, horse vitiligo and calico cat chimerism. Each adds up to 5 percentage points.

**Sequencer (D939).**

- A syringe or egg sample shows what the animal carries ("Carries: albinism") (F2.20).
- The Phenotype gene has a Pigment row. A condition unlocks on the drive once the player has hatched or sampled one. A pick uses one edit slot and adds the normal edit risk, and the preview shows it at once. Vitiligo and chimerism cannot be picked.

**What it does in play (D938).**

- **Albinism, weak sight (D942):** an albino notices players and animals 15 % less far away, 30 % less far in bright daylight. It hears normally. Example: a Velociraptor that notices a walking player at 32 blocks notices at 27, or 22 by day.
- **Melanism, night hunter (D944):** darkness hides a melanistic carnivore better, so prey notices it less at night. Its sleep windows move 2 hours later. Example: a T. rex that sleeps 22:00 to 03:00 and 13:00 to 15:00 sleeps 00:00 to 05:00 and 15:00 to 17:00.
- **Piebaldism, weaker body (D943):** 10 % less health and 1 point lower hatch rate. Example: a piebald T. rex has 140 health, and its nest eggs hatch 5 % instead of 6 %.
- The other conditions change only the look.

All chances and sizes are start values, tuned in playtest.

#### Velociraptor crest and quills

- **From fossils:** a raptor from Nublar biomes comes out Nublar, with the Nublar crest. A raptor from Sorna biomes comes out Sorna, with the Sorna crest.
- **Quills:** a male Sorna clone always has quills on his head. Quills on the arms come when the artist has painted them.
- **Mixed looks:** a Nublar or Sorna body with either crest, and a male with or without head quills. They come only from:
  - Nublar × Sorna breeding.
  - The Sequencer's Phenotype picks (D811).
- **Nublar × Sorna young:** takes each look trait from a random parent, one roll per trait: base skin set, crest, quills. A mother passes on the quills of the males of her set.

#### Mixed looks of two skin sets

- **Every species with two skin sets (D810):** a young of two parents with different sets takes each body layer group (base, belly, pattern) whole from a random parent.
- **Layer order:** each pattern layer keeps its place against the belly from its own set. A layer the artist painted under the belly (the Stegosaurus 'back', the Brachiosaurus Sorna red) draws under the young's belly, the others over it, each in the artist's order.
- **Details:** eyes, teeth, mouth, nostrils and claws keep the shapes of the young's own model. Only their colour comes from a parent.
- **Sex:** a female young mixes the female sets of both parents' types, a male young the male sets.
- **Model:** the young draws the model of the parent whose base it takes.
- **In the Sequencer (D811):** at 100 % DNA, once every variant of the species has hatched at least once on the drive, the player mixes variants layer by layer with the Phenotype gene: the model, base, belly, detail colours, and any number of pattern layers in an order the player sets.

#### Triceratops horn sets and horn colours

- **Horn sets:** the model has four horn sets. Each animal shows exactly one horn set.
- **Horn colours:** Brown, Grey and Black, from the art's colour files. Each animal shows exactly one horn colour. The colour is a choice among the files, not a tint layer.
- **Clones with no pick:** all 12 horn looks are equally likely.
- **Yellow horn tips (D954):** yellow that fades down from the horn tips, and on the nose horn, on any horn colour. About 1 lab clone in 10 has them; the player can also pick them in the Sequencer.
- **Genes:** horn set, horn colour and yellow tips are look genes. The player picks and edits each one in the Sequencer, like the other look choices.
- **Bred young:** takes each horn trait from a random parent, one roll per trait.

#### Stuck arrows

- Up to 24 arrows stay stuck where they hit and move with that body part (D764).
- One arrow drops off after about 30 s. More arrows drop faster, down to one every 6 s at 24. A dropping arrow is seen to fall.
- A Piercing arrow and a trident leave none. A carcass shows none. A stuck arrow never comes back as an item.

#### Art needed

See Art list → each species (Skins and textures: JP, JP3/Sorna and JW sets, crest and quill variants, Triceratops horn files. Models: Velociraptor Sorna, Brachiosaurus JP3).

#### Open questions

- Shared layers (eyes, teeth, claws, nostrils): the artist confirms that one file is right for both genders.

#### Today in the code

- All of this is in the mod, but for these parts:
  - Arm quills wait for their paint.
  - The sample text and the unlock by a sample come with F2.20.
  - Stress does not change the vitiligo chance before F2.5.
  - The effects of a condition on sight, hiding, sleep and health come with the packages that own them.

**Engineering:** backlog F2.4.

**Changed since last review:** The lead's answers for F2.4 are in: the eyeshine colours, the piebald and vitiligo patterns, two conditions on one animal, two skin sets for the Dilophosaurus, and head quills on every male Sorna clone (D1120 to D1143).

### Animations, sounds and visual effects per species

**Built by:** F2.12, F2.13 and F2.14 to F2.16.

"Animations, sounds and visual effects per species" gives each species its own clips, its own sounds and the full set of dinosaur effects, so it moves, calls and reacts like itself.

#### At a glance

- **Own voice.** A T. rex roars with its own roar, a Velociraptor screeches, a Dilophosaurus opens its frill and hoots.
- **Feeding effects.** A drinking animal drips water, a feeding carnivore gets a bloody mouth, a herbivore drops plant bits.
- **Big animals feel big.** A large animal shakes the screen when it roars near you, leaves fading footprints and sends ripples across water.
- **Falls raise dust.** A dying animal raises a burst of dust where its body lands. So do a Triceratops ram and a Brachiosaurus stomp (D404).
- **Herds sound like herds.** The nearest animals play every footstep. The rest of the herd adds weight to those steps, so a large herd sounds bigger and never turns into a wall of noise (D405).
- **Sleep.** A sleeping animal shows Zzz and bubbles.
- **Injury.** Below 30 % health an animal limps.
- **No stand-ins.** A species never plays another species' clip or sound.
- **Clean joints.** No gap or seam opens at a neck, leg or tail joint while the animal moves.
- **Alive.** The head turns toward what the animal watches, the tail swings out behind a turn, the snout meets the water when it drinks, and a tired animal pants.

#### Not in Beta

- The effects for sea reptiles and pterosaurs.
- Baby model clips.
- Turn lean: the body leaning into a turn. It can come after Beta, once the leg IK works (D337).
- Knockdown and stumble clips (D527).
- Moving pupils. They wait for a model with a movable pupil (D745).

#### Animation rules

- Each species has the 2020 board clip list plus every clip that a Beta behaviour needs. Clips are keyframed.
- **No stand-ins.** A clip from another species, an empty clip or a copy counts as missing.
- **Own models.** The Velociraptor Sorna model and the Brachiosaurus JP3 model carry their own clip sets. The Sorna set has 21 clips, with head shake.
- **One clip for two actions** (D744). A data pack's species file may let one existing clip of a species serve two actions, for example its roar as its call.
- **Limp.** Limp is in Beta for every species.
  - Limp replaces walk below 30 % health (config). Playtests tune it.
  - Each species needs its own limp clip. Until then the T. rex and the Triceratops use their injured clip.
- **Own clips needed:** Brachiosaurus rest, sit and sleep, Triceratops sit, Dilophosaurus roar older and roar young. The existing clips stay as placeholders and count as missing.
- **T. rex card extras on every species:** startled, shake body, scratch, speak.
- **Dilophosaurus warning:** its intimidate clip, converted from the asset repo. If the player stays, it spits.
- **Play:** uses existing clips (run, Velociraptor pounce). Play needs no new clip.
- **Nesting:** the T. rex and the Velociraptor play their nesting clip while the female builds her nest. The other four species play an idle clip.
- **Art order:** the Gallimimus eat clip comes first.
- **Who makes a new clip:** the artist, always (D331). The agent-made Gallimimus `drink` stays as a placeholder until the artist replaces it.
- **Quality bar.** No clip opens a hole or seam that the rest pose does not have, pokes a part through the body, flickers, or slides a planted foot. A loop ends on its first pose.
- **Code layers on top of the clips** (D333):
  - **Head look.** The head and neck turn toward the look target. The turn spreads over the neck bones, and each joint stops before it opens a gap. Roars and other actions pause it.
  - **Short head clips over walking.** Look, speak and similar clips that move only the head, neck, jaw or tail play while the legs keep walking. The head keeps its normal tilt (D341).
  - **Neck reach.** When the animal drinks or eats, the neck bends a little so the snout meets the water or food surface.
  - **Tail lag.** The tail swings out behind a turn and settles. A light tail overshoots a little. A heavy tail settles slowly with no overshoot. The tip trails more than the base, so the tail bends. It never passes through the animal's own legs or into the ground (D403).
  - **Breathing.** A slow sway per species, never doubled with a clip's own sway. Big animals breathe slower: a calm Brachiosaurus every 10 s, a Velociraptor every 5 s. In the cold the breath puffs as the chest sinks (D994). As stamina falls below a third, the breathing gets faster and deeper, so a tired animal pants (D338). The breathing never moves a planted foot (D342). Each animal breathes on its own rhythm, a little faster or slower than the others, so a herd at rest never breathes in step (D360).
  - **Footfall bounce.** Each step gives the body a light dip and settle, so the weight shows (D347).
  - **Control bones.** A clip can turn a code layer down at exact times, for example head look off during a roar (D348). When such a clip ends early, the layer eases back in (D403).
  - **Body lean.** The body lifts and tilts a little to fit uneven ground, and the hit parts follow it ("Species core", D380). It shows at every distance.
  - **Feet on the ground.** Legs bend so the feet sit on slopes and steps (F2.8). Full within 32 blocks, a little less often to 48, and a cheaper leg shift to 64 (D393). A foot that a clip lifts stays lifted over a step (D403).
  - **No pops.** A code layer fades in and out. None switches on or off in one frame, and none drifts (D403).
  - The other layers run within 32 blocks. Farther animals play only their clip, with fewer pose updates the farther they are. The 32-block line has a 4-block margin on each side, so an animal near it does not switch back and forth (D803).
- **Blinking** (D745). An awake animal within 32 blocks of the player closes its eyes for a moment every 5 to 20 s. The lid sweeps down over the eye, holds, and lifts again, so a blink is smooth, not a sudden swap. It also blinks while it lies down awake. Only sleep and death keep the eyes shut. An animal whose model has no closed-eye layer never blinks.

#### Sound rules

- Each species has its own full set. Design scale: about 30 sounds per species, 53 for the T. rex.
- A T. rex roar never serves another species.
- Footsteps play in time with the walk and run clips. Young footsteps sound higher and quieter.
- **Herd footsteps** (D405). For each player, the footsteps of one species share a pool. The 4 animals nearest the player play every step, in time with their feet. Every other step of that species plays no sound of its own. It adds to a herd level, and the level makes the steps that play louder. Dust, footprints and screen shake still come from every step. The number 4 and the loudness are start values for playtest.
- **Action sounds, T. rex first.** Breathing and low growls follow what the animal does. A walking T. rex breathes every few strides and growls now and then. A running T. rex breathes hard. A resting T. rex growls low now and then. A feeding T. rex growls over its food. Other species get these rows when their sounds are reviewed (D394).
- **Every call plays.** Short sounds play from memory, so ten dinosaurs can call at once while music plays, and no call drops (D349).
- **No two the same.** Every dinosaur sound plays at a slightly random pitch and volume, so two roars in a row differ. A hatchling sounds higher (D351).
- **Bigger is deeper.** The size of an adult sets its pitch. A big T. rex sounds deeper than a small one, so a player can judge its size by ear (D860).
- **Clean levels.** Each kind of sound has one loudness, so a roar is always louder than a footstep. No sound crackles. Sounds from an animal fade and pan with distance (D350).
- **Subtitles.** Roars, calls, threat sounds, hurt and death show a subtitle, for example "Tyrannosaurus roars" (D352).
- Hatchlings have their own sounds per species. A pitched adult voice does not count.
- Yawn, sneeze and snort have their own sounds per species. One shared carnivore eat sound is accepted.
- The Velociraptor threat screech has its own clip and its own sounds, apart from the pack call.
- **Sourcing:** source the dinosaur sounds from Jurassic World Evolution 3. Shared sounds can serve as placeholders meanwhile. They count as Missing on the Art list.
- **Failure:** a species that plays another species' clip or sound is a defect.

#### Why each clip is needed

| Clip | Beta behaviour that uses it |
| --- | --- |
| Walk, run, swim | Movement, chase, flight |
| Jump / fall | Ledges, jump gene |
| Turn left, turn right | Not used. No dinosaur turns on the spot: it walks every turn on a curve, and backs out of a dead end (D346) |
| Idle 1, idle 2 | Idle acts |
| Rest, rest idle, get up | Rest and stamina |
| Sleep | Sleep need |
| Sit | Idle sit |
| Drink | Thirst, head at the water |
| Eat (graze, high leaves, ground peck, carcass) | Hunger, head at the food |
| Sniff air, sniff ground | Detection and idle acts (Beta has no scent trails) |
| Look left, look right, shake head | Idle and detection |
| Call, call 2, call 3 | Warn, gather, threaten |
| Threat display (roar, screech, intimidate, bellow, alarm call) | Warning before an attack, rank contest |
| Attacks (bite, claws, horns, ram, spit, tail whip, stalk, pounce) | Combat and hunting |
| Flinch / injured | Hit reaction |
| Limp | Low-health walk below 30 % health |
| Death | Death and carcass pose |
| Nesting | Female builds a nest and lays eggs (T. rex and Velociraptor only) |
| Startled, sentry | Herd alarm, herd watch and the night watch of the Gallimimus |
| Startled, shake body, scratch, speak | Idle acts on every species (the T. rex card extras) |
| Yawn, sneeze | The yawn and sneeze effects (the effect needs the motion) |

The species sections below list what each species needs. The Art list gives the status of each clip and sound.

#### Tyrannosaurus

**Clips**

- **2020 board list:** walk, run, swim, drink, eat 1, eat 2, attack (bite), attack 2, call 1, call 2, rest, sleep, look left and right, roar 1, roar 2, roar 3, injured, sniff air, sniff ground, shake head, limp, death.
- **Added by a Beta behaviour:** idle, jump/fall, turn left and right, rest idle, get up, sit, stalk, flinch, nesting, yawn, sneeze, startled, shake body, scratch, speak.
  - Limp uses the injured clip until its own limp clip exists.
- **Blocked or not in Beta:** an own tranquilised clip (D08, see "Guns"). A tranquilised animal uses its sleep or rest clip (F4.5). Baby model clips.

**Sounds**

| Sounds | Used for |
| --- | --- |
| roar, growl, call (contact call) | Warning, threat display, gather |
| attack snarl, bite hit, hurt, death | Combat, hit reaction, death |
| eat (flesh rip, crunch), drink, sleep | Needs |
| heavy footstep | Walk and run |
| breath, idle growl | Idle |
| walk breath, walk growl | Walking |
| run breath | Running |
| eat growl | Feeding |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

- The eat sound can be the one shared carnivore eat sound.
- Hatchling sounds are an own set, not a pitched adult voice. This applies to every species.
- Attack breath has no sound yet. It stays Missing on the Art list.

#### Velociraptor

**Clips**

- **2020 board list (Nublar):** walk, run, swim, jump, drink, eat, attack (bite), attack 2 (claw strikes), call, call 2, call 3, idle 1, idle 2, sit, sleep, sniff air, sniff ground, look left and right, limp, death.
- **2020 board list (Sorna):** 21 clips: the Nublar list plus head shake, on its own JP3 model.
- **Added by a Beta behaviour:** turn left and right, rest, rest idle, get up, screech threat display (its own clip, apart from the pack call), pounce, startled, shake body, scratch, speak, flinch, nesting, yawn, sneeze.

**Sounds**

| Sounds | Used for |
| --- | --- |
| call (contact call), hiss, growl, laugh | Gather, threat |
| threat screech (own sounds, apart from the pack call) | Warning, threat display |
| attack snarl, bite, pounce charge, hurt, death | Combat, hit reaction, death |
| eat, drink, snore | Needs |
| footstep | Walk and run |
| exhale | Idle |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

#### Dilophosaurus

**Clips**

- **2020 board list:** walk, run, swim, jump, drink, eat, attack 1 (bite), attack 2 (spit), call, call 2, speak, curious, idle 1, idle 2, sit, sleep, sniff air, sniff ground, look left and right, shake head, limp, death.
- **Added by a Beta behaviour:** turn left and right, rest, rest idle, get up, intimidate threat display (converted from the asset repo), roar older, roar young, startled, shake body, scratch, flinch, yawn, sneeze.

**Sounds**

| Sounds | Used for |
| --- | --- |
| call, hoot (intimidate display), roar, grunt | Warning, threat display, gather |
| spit launch, spit hit, bite hit, hurt, death | Combat, hit reaction, death |
| eat, drink, sleep | Needs |
| footstep | Walk and run |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

#### Triceratops

**Clips**

- **2020 board list:** walk, run, swim, jump, drink, eat, graze, attack (horn attack 1), attack 2 (horn attack 2), call, call 2, idle 1, idle 2, sit, sleep, sniff air, sniff ground, look left and right, shake head, limp, death.
- **Added by a Beta behaviour:** turn left and right, rest, rest idle, get up, roar threat display, ram wind-up, ram, injured/flinch, yawn, sneeze, startled, shake body, scratch, speak.
  - Sit needs its own clip, apart from rest.
  - The last pose of rest (the lie-down) is the rest pose. Rest idle holds that pose for the whole rest.
  - Limp uses the injured clip until its own limp clip exists.

**Sounds**

| Sounds | Used for |
| --- | --- |
| call (contact call), social, small roar, domination display, growl, hiss | Warning, threat display, gather |
| pre-charge, attack, bite, hurt, death | Combat, hit reaction, death |
| graze and chew, drink, sleep | Needs |
| heavy footstep | Walk and run |
| exhale | Idle |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

#### Brachiosaurus

**Clips**

- **2020 board list:** walk, run, swim, jump, drink, eat, stand on hind legs and eat, attack (neck attack, stomp), call, call 2, idle 1, idle 2, sit, sleep, sniff air, sniff ground, look left and right, shake head, limp, death.
- **Added by a Beta behaviour:** turn left and right, rest, rest idle, get up, bellow threat display, tail whip, flinch, yawn, sneeze, startled, shake body, scratch.
  - Rest, sit and sleep each need their own clip.
- **JP3 model:** its own clip set for the JP3 skin set.

**Sounds**

| Sounds | Used for |
| --- | --- |
| call (contact call), broadcast, roar, bellow, growl | Warning, threat display, gather |
| attack snarl, stomp, tail whip, hurt, death | Combat, hit reaction, death |
| leaf rip and chew, drink, sleep | Needs |
| heavy footstep | Walk and run |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

#### Gallimimus

**Clips**

- **2020 board list:** walk, run, swim, jump, drink, eat, ground peck, attack (kick, bite), call (also the alarm call), call 2, idle 1, idle 2, sit, sleep, sniff air, sniff ground, look left and right, shake head, sentry, limp, death.
- **Added by a Beta behaviour:** turn left and right, rest, rest idle, get up, startled, shake body, scratch, speak, flinch, yawn, sneeze.
- **Art order:** the drink and eat clips come first.

**Sounds**

| Sounds | Used for |
| --- | --- |
| broadcast (contact call), bellow, chirp, screech, growl | Warning, threat display, gather |
| bite, hurt, death | Combat, hit reaction, death |
| eat and peck, meat eat (omnivore), drink, sleep | Needs |
| light footstep | Walk and run |
| burp | Idle |
| nest call, mating call, hatchling sounds | Breeding and young |
| yawn, sneeze, snort | Idle and the yawn, sneeze and snort effects |

#### Dinosaur effects (all in Beta)

Every effect in the matrix is in Beta. Screen shake has a config switch.

- **Screen shake** (D489, D490). A footstep gives the view one short downward dip, stronger for a heavier animal. A roar shakes the view with smooth noise. Footsteps and stomps shake only a player who stands on the ground. Roars shake every player in range. The held item stays still (D995).
- **Status effects** (D499). A big stomp and a close T. rex roar slow the player for about 2 s. Venom uses blindness, nausea and poison. Each effect has its own server switch.
- **Mouth effects** (D500). Saliva, breath, venom and water start inside the mouth, between the jaws. They never start at a jaw tip.
- **Roar saliva** (D501). Small droplets fly off the teeth, tongue and lips at uneven moments. Thin strands between the teeth stretch, hold a moment and snap.
- **Roar breath** (D502). Faint, uneven rings of air leave the mouth, widen to about a head length and fade. In cold places faint mist leaves with them.
- **Water after a drink** (D503). Water runs out of the mouth along the seam between the jaws as thin strands that thin out in about 2.5 s. On water each piece makes a small ripple.
- **Dilophosaurus spit** (D504). A small ragged black glob with trailing flecks flies in an arc. It lands as a round splash and leaves a black splat that stays a short time.
- **Drips and chips.** Blood drips, plant bits and ground chips bounce once on solid ground and settle.

| Effect | T. rex | Raptor | Dilo | Trike | Brachio | Galli |
| --- | --- | --- | --- | --- | --- | --- |
| Spit particles when roaring | yes | yes (screech) | yes | yes | yes (bellow) | no |
| Breath rings and mist when roaring | yes | no | no | yes | yes (bellow) | no |
| Drinking water drips | yes | yes | yes | yes | yes | yes |
| Blood drips when eating | yes | yes | yes | no | no | yes (meat) |
| Bloody mouth overlay | yes | yes | yes | no | no | yes |
| Bloody claw overlay | yes | yes | yes | no | no | no |
| Plant bits from the mouth | no | no | no | yes | yes | yes |
| Foggy breath in cold biomes | yes | yes | yes | yes | yes | yes |
| Yawn effect | yes | yes | yes | yes | yes | yes |
| Sneeze effect | yes | yes | yes | yes | yes | yes |
| Snort effect | yes | yes | yes | yes | yes | yes |
| Fading footprints | large biped | small biped | small biped | quadruped | sauropod | small biped |
| Dust trail when walking and running | yes | yes | yes | yes | yes | yes |
| Body-impact dust | death, landing | death, landing | death, landing | death, landing, ram | death, landing, stomp | death, landing |
| Air trails on attack clips | bite | claws, pounce | bite | horns, ram | tail whip, neck | kick |
| Screen shake near a large walker or roar | yes | no | no | yes | yes | no |
| Snow cover overlay while sitting or sleeping in snow | yes | yes | yes | yes | yes | yes |
| Wound where a hit lands, and a scar after some heal (D485) | yes | yes | yes | yes | yes | yes |
| Splash rings in water | yes | yes | yes | yes | yes | yes |
| Wet skin below the waterline and on the back in rain | yes | yes | yes | yes | yes | yes |
| Sand, dirt and mud coats | yes | yes | yes | yes | yes | yes |
| Water ripples near large animals | yes | no | no | yes | yes | no |
| Sleep Zzz | yes | yes | yes | yes | yes | yes |
| Bubbles while sleeping | yes | yes | yes | yes | yes | yes |
| Spit blob (physics projectile) and splash | no | no | yes | no | no | no |

- The bloody mouth overlay has its own texture per species.
- The Gallimimus gets blood drips and a bloody mouth because it is an omnivore.
- **Effects start at the body part** (D339):
  - Mouth effects start inside the mouth, between the upper and the lower jaw, never at a jaw tip (D500): roar spit, foggy breath, water after a drink, blood drips and plant bits while eating, and the yawn (D514).
  - Splash rings and ripples start where a leg, the snout or the tail crosses the water surface. A fast part makes a bigger splash than a slow one.
  - A drinking animal makes a small splash when its snout meets the water.
  - An effect outside the mouth, for example a snort or a sneeze from the nostrils (D514), starts at the existing bone nearest the place, with an offset where its pivot is too far away.
- **Dust from the ground** (D340): the dust puffs take the colour of the ground under each foot, a little paler, so sand makes sand-coloured dust, snow white dust and grass light brown dust. Each puff starts as a small cloud at the foot and breaks up into specks as it fades, as campfire smoke does. Each puff has its own size and opacity, is thrown back behind the foot and stays low to the ground. Larger and faster animals make more and bigger dust, and a Brachiosaurus raises dust at all four feet. The dust takes the colour that vanilla's own block particles have, so grass gives brown dust and a resource pack that recolours a block recolours its dust too (D357). In the rain under open sky no dinosaur raises dust, not even with a stomp or a ram. In dry weather every species raises dust at a walk, on every ground, but only a few small, faint puffs, a lot less than at any faster movement. A trot raises more, a sprint the most, and a moving herd never fills the screen (D358, D374).
- **Body impacts** (D404). A body that hits the ground raises one burst of the same dust, in the colour of the ground: every species when its body lands in its death clip, the Triceratops when its ram hits, the Brachiosaurus when its stomp lands, and every species when it lands from a drop. A death burst spreads along the body, and its puffs fly outward and stay low. A stomp and a ram also send up a second cloud that climbs, so a player sees it from across the park. It is as much dust as every foot of that species landing at a run at once. A large animal's fall also shakes the screen as one of its footsteps does. A fall into water makes splashes, not dust. A carcass that the player finds later raises no dust.
- **Ground strength** (D406). Loose ground such as sand, gravel and snow raises more dust. Hard ground such as stone raises less, but in dry weather never none. The colour and the look of each puff stay the same. Loose ground starts at 1.5 times the dust and hard ground at half. Both are start values for playtest (D410).
- **Footprints on soft ground** (D407). A footstep leaves a print on dirt, grass, sand, gravel, snow, mud and clay. Stone, planks and glass take no print, apart from the short wet trail of an animal that comes out of water.
- **The right foot** (D409). Each puff and each print starts at the foot that landed.
- **Open sky** (D408). Snow builds up and rain wets the back only under open sky. An animal under a roof, a tree canopy or a cave ceiling stays clear.
- **Glow.** Glowing eyes and bioluminescent patterns look lit without a shader pack (D355).
- **Snow builds up** (D366, D373). The longer an animal rests in snow or in snowfall, the more snow lies on its back and runs part way down its upper sides. Legs stay clear. Once it moves, the snow fades slowly. In a place too warm for snow it melts fast, but on a high peak in a warm land it stays. In water it is gone at once.
- **Overlays in steps** (D367, D373). Snow, coats and blood show in 4 steps, as patches. Skin holds little, as on elephants, rhinos and crocodilians, so the skin pattern still shows at the last step. Blood stays in small patches at the front of the jaws.
- **Blood fades** (D369). A bloody mouth or claws step down over time after feeding or a fight, and clear at once when the animal drinks or swims.
- **Wounds** (D485, D794). A hit leaves a wound where it lands, and the kind of wound follows the cause. A bite leaves tooth marks. Any other blow, for example claws, a ram, a tail or a zombie's hit, leaves a scratch, or a small scratch when it is weak. A cactus leaves a scratch. An arrow that stays in the body is the mark itself. A trident or a Piercing arrow leaves a small round puncture. A fall bruises the lowest leg. A data pack can add more causes to these groups. The wound has the size of what struck, so a Velociraptor's claws leave a small scratch on a Triceratops and a large one on a Gallimimus. A wound can spread over more than one body part, and a bite wider than a neck closes round it, with tooth marks on both sides. An animal shows at most 8 wounds. They fade as it heals, and are gone at full health or after one in-game day. A bad bite or scratch (20 % or more of maximum health) heals into a pale scar that stays. A smaller one leaves a scar that fades over 7 in-game days. The decals are placeholders until the artist draws the real ones.
- **Wet skin** (D368). After a swim, the parts that were under water look a little darker. In rain the back does too. The skin dries in about 20 to 60 s, faster in sunlight or near fire.
- **Ground coats** (D370 to D373). Walking on sand, dirt or mud coats the feet and shins, faster at a run. Resting on it coats the belly. No coat reaches the back or flanks. Red sand gives a reddish coat. Mud builds faster and stays longer. Each coat fades once the animal leaves its ground, and water washes off the parts under the surface. Two can show at once, for example muddy feet and a dusty belly. Grass gives no coat.

#### Art needed

See Art list → each species (Animations, Sounds), Dinosaur effects.

#### Open questions

- T. rex sounds: the artist names the folder that holds the real T. rex recordings (D91). New dinosaur sounds come from Jurassic World Evolution 3.
- Animation speed that follows body size: not built. The lead parked this decision (D14).
- The walk and run clips mix by speed over the whole range from amble to run, so the gait changes smoothly with the feet in step. All six species do it, also at a steady pace between the two. F2.2 builds it (D411, changed by the lead on 2026-12-27).

#### Today in the code

- Only the T. rex has sounds in the mod.
- Every species plays the T. rex roar as its warning, which is a defect.
- No dinosaur effect exists.
- Every species walks and runs at the same body speeds. Each species' walk and run clips show its own pace, so the feet slide.
- A resting Triceratops lies down, then stands again while it rests, because its rest idle and get up clips are empty.
- A Dilophosaurus stands in its bind pose when idle, resting or sleeping: those four clips are empty.
- No head turns toward anything. The tail never lags.
- Every bite lands 20 ticks after the attack starts, whatever the species' clip.
- Seams open at the bent neck and leg joints of every species, most already in the rest pose.

**Engineering:** backlog F2.12.

**Changed since last review:** The blink sweeps the lid down and up row by row (D745). A species file may let one clip serve two actions (D744). Awake animals blink, also while they lie down awake, and only sleep and death keep the eyes shut. Moving pupils wait for a movable pupil (D745). The kind of wound follows its cause, and a shot can leave a small round puncture (D794). Walk and run mix around the switch speed (D411). The tail bends as it lags and stays out of the legs and the ground. Code layers fade and never pop or drift. A layer eases back in when a clip ends early. A lifted foot stays lifted over a step (D403). A body that hits the ground raises dust: a death fall, a Triceratops ram and a Brachiosaurus stomp (D404). Herd footsteps share a pool, so a herd sounds like a herd (D405). Dust strength follows the ground, footprints show on soft ground only, snow and rain need open sky, and each puff and print starts at the foot that landed (D406 to D409). The dust ground factors start at 1.5 and 0.5 (D410). Breathing and low growls follow what a T. rex does: walking, running, resting and feeding (D394). Every species raises a little faint dust at a walk, on every ground, a lot less than at any faster movement (D374). Overlays are patchy and blend with the skin, and stay in small zones (D373). Snow builds up and fades, snow and blood show in 4 steps, blood washes off in water, and wet skin shows after a swim or rain (D366 to D369). Sand, dirt and mud coats are in Beta (D370 to D372). The body leans to fit uneven ground at every distance, and feet stay on the ground out to 64 blocks (D380, D393). Every call plays, sounds vary in pitch and volume, levels are clean, and vocals get subtitles (D349 to D352). Dust takes vanilla's block particle colour and grows with speed (D357, D358). Each animal breathes on its own rhythm (D360). Glow looks lit with no shader pack (D355). Head clips over walking keep the head's normal tilt (D341). Breathing never moves a planted foot (D342). A light footfall bounce and control bones (D347, D348). Animals step as they turn, never spinning on the spot (D346). Mouth effects start inside the mouth, between the jaws; other effects start at the bone nearest the place (D500). Yawns leave the mouth, sneezes the nostrils (D514). Agents make no new clips; the artist makes every new clip (D331). A quality bar for every clip, and code layers for head look, short head clips over walking, neck reach, tail lag and breathing (D333). Panting breath (D338). Turn lean waits until after Beta (D337). Effects start at the body part, and the dust trail takes the colour of the ground (D339, D340). Gallimimus gets blood drips and a bloody mouth. Screen shake only on T. rex, Triceratops and Brachiosaurus. T. rex and Dilophosaurus get bloody claws. Only T. rex and Velociraptor play a nesting clip. Per-species walk and run speeds are open. Triceratops rest idle holds the last pose of its lie-down.
### Needs: hunger, thirst, stamina, sleep, stress and company

**Built by:** F2.5, F2.9 and F2.19.

Dinosaurs get hungry, thirsty, tired, sleepy, lonely and stressed, and a park that neglects them pays for it.

#### At a glance

- **Carnivores.** A hungry carnivore hunts, scavenges a carcass or eats dropped meat.
- **Herbivores.** A hungry herbivore grazes the plants its head can reach and removes the block, or one growth stage of a crop. A content herbivore grazes when idle, gains a little hunger and leaves the block in place.
- **Herds eat together.** A herd gathers around one tree or plant patch, and each animal eats a different block.
- **Water.** A thirsty animal walks to water, comes in on a curve so that it faces it, and drinks with its head at the surface.
- **Escape.** A tired predator gives up the chase, so a player can escape.
- **Neglect kills.** A starving or stressed animal turns aggressive, loses health and dies.

#### Needs in Beta

- Hunger, thirst, stamina and sleep, stress.
- Loneliness is part of stress, with no bar of its own.
- The needs feed the contentment score and its hover box. See "Dinosaur behaviour", Contentment.

#### Feeding

- **Prey.** Carnivores rank prey by clade, as on the T. rex card. Players and villagers are prey. Only meat-eaters hunt. A herbivore defends itself but never hunts (D390).
- **Easy prey.** Among the prey that it can take, a hunter prefers a young animal, a hurt animal (below 30 % health, or with a leg wound; it counts once) and a stray (alone, or outside its herd area) (D520, D707).
- **Small prey.** A hunter swallows a kill that is much smaller than itself. It eats once, and nothing is left: no carcass and no drops. A player or a villager is never swallowed (D535).
- **Lost hunts.** A predator that cannot close in or hurt its prey for 10 s gives up and tries elsewhere. A sprint chase still lasts until the predator tires (D389).
- **Scavenging.** Carnivores eat carcasses and dropped meat. A kill of a player lowers hunger.
- **Plants.** Herbivores eat grass, leaves and plants as blocks. Brachiosaurus eats high leaves, Triceratops low plants.
- **Other mods.** Diet lists accept other mods' plants and meat.
- **Head contact.** Eating and drinking count only when the head touches the source. Taking a piece to carry needs head contact too; eating a carried piece does not (D760).
- **Food value.** Five food tiers by item tag set the food value. The food value does not come from clade.
- **Cooldown.** After an animal meets a need, a cooldown starts. During it, the animal does not look for that need. Values: see "Dinosaur behaviour", When needs fail, Hunger.
- **Remembered spots.** An animal remembers where it last ate and drank. When nothing is near, it walks back there. A herd animal tells its leader, and the herd goes together (D385). A clever animal remembers more spots, and an old spot is forgotten after a few days (D386).
- **Moving on.** A hungry animal that finds nothing wanders away from the ground it has stripped (D386).
- **Favourite food.** Each carnivore has a favourite and a treat: its own meat raw and cooked. Tyrannosaurus beef, Velociraptor chicken, Dilophosaurus porkchop. In Release 1, by hand they build trust faster (R04). Herbivores get theirs when their plant diets exist. A species may have a refused food: it skips it in feeders, from the hand and on the ground until its hunger is urgent. No Beta species has one (D708).
- **Take away.** An animal that waits its turn at a feeder or carcass takes one piece when its turn comes and eats it 8 to 12 blocks away. Young animals do this too. A carrier that a threat scares drops the piece (D760).
- **Feeding young.** A carnivore parent takes one piece of meat from a carcass, a carnivore feeder or dropped meat and carries it to its hungry young. It gives the piece mouth to mouth, or leaves it at the young's feet after about 10 s (D760, F2.22).
- **Scraps.** A hungry animal leaves a dropped piece of food while a larger animal stands over it. It takes another piece, or waits and gets hungrier. Feeders do not change. A parent never blocks the piece it dropped for its own young (D767).
- **Meal reserve.** A meal fills a hidden reserve as large as its food value. Sprinting and strikes use the reserve first, then hunger. A second meal tops the reserve up to its own value; meals do not add up. No new bar (D772).

Rules that "Dinosaur behaviour" holds in full:

- Grazing together, block claims and herd spacing: see "Dinosaur behaviour", Feeding together, Herds, trees and plants.
- Shared feeders and carcasses, feeding spots and turns: see "Dinosaur behaviour", Feeding together, Feeding spots and turns.
- Spot gap 0.5 blocks, turn limit 30 s, wait ring 6 blocks, claim expiry 5 s (feeder spot) and 10 s (plant block): see "Dinosaur behaviour", Feeding together.
- Idle grazing and `needs.idle_graze_hunger` (1 % of the hunger maximum, proposal, lead decides): see "Dinosaur behaviour", Feeding together, Idle grazing.
- The Gallimimus omnivore diet: see "Dinosaur behaviour", Feeding together, Omnivores and carcasses.

#### Sleep

- Each species is diurnal, nocturnal or cathemeral. The nocturnal gene moves the window.
- T. rex, Velociraptor and Dilophosaurus are cathemeral, each with its own two sleep windows. The three herbivores are diurnal.
- Windows and offsets: see "Dinosaur behaviour", A healthy dinosaur, Daily routine.
- **Bed.** At rest time an animal checks a few spots it can reach, once, and prefers a covered one: under a roof or a tree crown. It goes back to that bed each night while it can reach it. A young rests beside its companion, and uses its own bed on nights apart. A bed it cannot reach for three nights is forgotten (D738).
- **Danger places.** An animal does not sleep within 6 blocks of a place it remembers as dangerous. If every spot is that near, it lies down awake, and the night counts as lost sleep (D734).
- **Drowsy.** An animal that spent much stamina that day falls asleep sooner in its window, up to twice as fast. It never sleeps outside its window (D770).
- **Turns on watch.** In a group of 3 or more, one adult at the outer edge gets up, looks outward for 30 s and lies down again. After a short gap another takes a turn, often on another side. Bigger herds have 2 or 3 on watch. A player waits for the gap or comes from behind (D858).
- **Midnight graze.** A Triceratops or Brachiosaurus herd gets up near midnight, grazes close to its beds for a minute or two and sleeps again (D863).
- Watch and midnight graze do not count as lost sleep.
- Lost sleep (contentment cap 50, slower stamina regeneration, no stress, D756): see "Dinosaur behaviour", When needs fail, Stamina and sleep.

#### When needs fail

Need bands: see "Dinosaur behaviour", When needs fail. These rules are held there in full:

- An unmet need makes the animal aggressive, then it loses health and dies. It never attacks a fence.
- Seek food below 75 % hunger, run to food below 25 %. Starvation: 1 health each 4 s at zero hunger, config. A Velociraptor lasts about 2.3 minutes, a T. rex about 10.
- Seek water below 75 % thirst, run to water below 25 %. At zero thirst: 1 health each 2 s (40 ticks), config. Lack of water lowers energy and kills faster than hunger.
- Need cooldown: 5 minutes (6,000 ticks) after a meal or a drink, config. An urgent need skips it.
- A chase ends when the predator's stamina is zero. A hunt cooldown follows.
- Stress at 100 does no damage. Hunger and thirst cause the damage.
- No natural healing while hunger is below 25 %. Healing costs no hunger (D771).

#### Stress and company

Stress and company bands: see "Dinosaur behaviour", When needs fail, Stress and Company (part of stress). These rules are held there in full:

- Stress inputs: hungry, thirsty and alone add 2 per step. A pen below the room that the herd needs adds 2 in one step per in-game day (cramped, D774). Fed and in company −5. A live-bait kill −20. Maximum 100. Block comfort is not an input.
- One stress step is 1 minute (1,200 ticks). Playtests tune it.
- An adult with no other adult of its species in its group gets stress over time (D271). A group below its minimum gets none, but it lacks company. The hover box shows the "lonely" icon when loneliness is the main cause. The company part of contentment reads the group size.
- Stress threshold: one value per species in the species data, default 50, no gender split. Higher stress is worse. The Stress Tolerance gene moves it by up to 15 points either way (D724).
- **Reunion.** A young that rejoins an adult of its herd after at least 30 s apart loses stress twice as fast (−10) in its next step. A predator in sight cancels it (D751).
- **Room.** Each species needs a minimum floor area that it can walk to: Tyrannosaurus and Brachiosaurus 3,200 blocks, Triceratops 2,048, Velociraptor and Dilophosaurus 1,152, Gallimimus 800. This is the need of a lone animal. Each further adult of a herd adds a quarter of it, up to 4 times the species value; young add nothing. A Tyrannosaurus pair needs 4,000 blocks, five need 6,400. Herd size is not a stress cause by itself. Below the need the hover box says "Needs more room", and the animal gets one stress step per in-game day. An area closed by natural ground counts too. No player is blamed and no fence is broken (D774).

#### Fire

- A dinosaur notices fire within a radius around its body. It moves away before it reaches the fire.
- A dinosaur whose body box catches fire runs to water within 5 blocks, else out of the fire.
- The radius: value open, lead decides.

#### Numbers

Hunger and thirst maximums per species. Playtests tune them. The drain, regen and bite rates had no source, so the lead set them on 2026-10-19 (register D258 to D261): hunger full to empty in 2 in-game days, thirst in 1 in-game day, stamina full again after 120 s at rest, one bite per 3 s. A full stamina bar lasts energy ÷ 4 seconds of running: Tyrannosaurus and Gallimimus 51 s, Velociraptor 37 s, Dilophosaurus 34 s, Triceratops 41 s, Brachiosaurus 61 s (D969). The land drain is species data; the rest are config values.

| Species | Hunger | Thirst |
| --- | --- | --- |
| Tyrannosaurus | 80 | 70 |
| Velociraptor | 27 | 23 |
| Dilophosaurus | 27 | 23 |
| Gallimimus | about 40 | about 35 |
| Triceratops | 67 | 58 |
| Brachiosaurus | 160 | 140 |

#### Animations, sounds and effects

- **Animations.** Eat, drink, rest, get up and sleep clips per species (F2.12).
- **Sounds.** Eat, drink and sleep sounds per species (F2.15).
- **Effects.** Drinking drips, blood drips and bloody mouth, plant bits, Zzz and bubbles, snow cover while sleeping in snow.

#### Art needed

See Art list → each species (eat, drink, rest and sleep clips and sounds), Dinosaur effects. Shared with F2.12.

#### Today in the code

- Hunger, thirst and stamina tick, with defects.
- The stamina maximum is 0, so every chase ends at once.
- Hunger never clears.
- An animal that drinks still dies of thirst on day 3.
- Stress and social do nothing.
- No dinosaur reacts to fire or to damage. Nothing senses a hurt, no panic or flee behaviour runs, and the mod does not change the path cost of fire. The panic was switched off on 1.20.1 too. Path costs keep paths away from water and fire, but an animal that stands still never moves when fire spreads under it.

**Engineering:** backlog F2.5.

**Changed since last review:** Favourite foods and treats (D708). Queued animals take food away, and carnivore parents feed their young (D760). Scraps under a larger animal are left (D767). A hidden meal reserve pays for sprints and strikes (D772). A remembered bed, and no sleep near a danger place (D738, D734). Drowsiness grows with the day's effort (D770). Lost sleep builds a debt (D756). No healing while starving (D771). A young calms faster when it rejoins its herd (D751). A pen too small for the species and the herd size shows "Needs more room" and adds stress (D774). A hunter swallows a small kill whole (D535). Hunters prefer young, hurt and stray prey (D520). Animals remember food and water spots and go back to them (D385, D386). A stalled hunt ends after 10 s, and only meat-eaters hunt (D389, D390). Stress has no drift: +2 per cause and −5 relief per step. Only a lone adult gets the alone cause. Need rates are set (D258 to D261). The sleep cooldown follows damage only, and a full sleep is 5 minutes. Loneliness is part of stress, with no bar. Lost sleep gives no stress. Stress at 100 does no damage. Need cooldown is 5 minutes. A herd shares one tree or feeder. Idle grazing keeps the block. Gallimimus is an omnivore. Food tiers by item tag. A dinosaur moves away from fire within a radius (value open), and out of fire in its body box.

### Groups: herds, packs, leaders, breeding, nests

**Built by:** F2.10, F2.18, F2.19, F2.21, F2.22 and F2.23.

Herds travel together, packs hunt together, a leader rules each group, and calm pairs nest and raise young.

#### At a glance

- **Herds.** A herd moves for a reason: water, food, rest or danger. Each species has its own way to live together. The design per species is open (F2.10).
- **Leaders.** A rival challenges the leader with a threat display, and nobody gets hurt.
- **Packs.** A Velociraptor pack picks one prey, spreads around it and strikes together.
- **Breeding.** A calm, fed male and female mate. The female builds a nest from the blocks around her and lays a clutch.
- **Guarding.** Both adults guard the eggs and the young. A Brachiosaurus guards only its young.

#### Not in Beta

- Turf wars.
- False eggs.
- A nest model. The nest is vanilla blocks from the surroundings.
- A ball that a lone juvenile plays with. It comes when its model and sprite exist (D737).

#### Groups and leaders

- Animals of one species form herds and packs. Groups never mix species.
- Each group has one leader. A dominance value from size, age and the aggression gene picks it. The leader picks where the group goes.
- Fights move the dominance value: a win raises it for one in-game day, a retreat lowers it, and a badly hurt animal counts for half (D524). See "Dinosaur behaviour", Groups and movement.
- A rank contest is a threat display with no damage.
- Animals call to warn, gather or threaten.
- A pack below its minimum flees big threats. A lone member looks for another pack in range. If it finds none, it is lonely.

Rules that "Dinosaur behaviour" holds in full:

- Group size per species, and young do not count until adult: see "Dinosaur behaviour", The seven species, and When needs fail, Company.
- A group above its maximum splits into two groups, each with its own leader. Crowding causes no stress, and a bigger herd only needs more room: see "Dinosaur behaviour", When needs fail, Company, and "Needs: hunger, thirst, stamina, sleep, stress and company", Room (D774).
- A pack that loses its leader flees to safety first, then the top two by dominance contest the lead: see "Dinosaur behaviour", What a dinosaur can be doing, Groups and movement.
- Alarm calls cross species: see "Dinosaur behaviour", Which activity wins.
- Play of content young, no damage, existing clips: see "Dinosaur behaviour", Social life and breeding.

#### Living together

- **Newcomers.** When an animal joins a group, the members near it look at it once (D732).
- **Introductions.** A keeper whom both animals know well can bring a lone animal into a herd. The keeper hand-feeds a lone adult and an adult of the same species in a herd with room, within 10 s, with the two at most 8 blocks apart. The lone animal joins that herd as a follower. It does not challenge the leader for one in-game day.
  - Only an animal with no herd joins this way, at most once per in-game day for each animal.
  - A lone animal that such a keeper has just fed waits 10 s before it joins a herd by itself, so the keeper can choose the herd (D750).
- **Companions.** Each juvenile picks one other juvenile of its species near it as its companion, the closest in age. It walks and rests beside its companion and plays with it first. One in-game day apart ends the bond (D736).
- **Crowding.** An animal of another herd or species that comes into an animal's personal space makes it step back for up to 2 s. If the other stays, it comes round on a curve to face the other and warns for up to 4 s. It stops when the other leaves. Nobody attacks, and nothing is remembered.
  - Herd mates, Gallimimus of two herds, Brachiosaurus herds that feed together, animals that wait in a feeding queue, and a predator and its prey never shoo each other (D766, D1252).
- **Giving way.** An animal at which a warning display is aimed walks away and keeps clear for up to 4 s, longer the closer it stood. There is no fight (D765).
- **Rivals.** After a fight, each adult keeps its personal-space distance from its last rival for one in-game day. It does not graze, rest or wait for food beside the rival. The memory never starts a fight (D768).
- **Witnesses.** A group member that sees a player hurt a mate, or a parent that sees a player hurt its own young, fears that player: about a quarter of the fear of a direct hit, twice that for its own young. It counts the hardest hit that it saw, once. It warns or flees from that player sooner. The group does not attack together (D703).
- **Remembered attackers.** An animal remembers the pack or herd that hurt it, or hurt a mate or its young in its view. When the attacker belongs to neither, it remembers the species.
  - A flee species then flees from that pack or herd sooner, also from a member that waits in ambush. So prey that survived an ambush is harder to ambush again.
  - A predator first seen close startles it when it is awake, can reach the animal, and is hungry or hunts: at 6 blocks for a predator as tall as itself, farther for a larger one and nearer for a smaller one, from 3 to 12 blocks.
  - A standing species plays its warning display at a remembered attacker and does not attack (D706).
- **Play turns.** Young at play take turns: a touch swaps chaser and chased, and the two must part before the next catch counts.

#### Closing up under threat

- A Triceratops or Brachiosaurus herd that sees a hunter, hears an alarm or has a hurt member (a fence shock does not count, D990) closes up around its leader. The young go to the safe side. The nearest adults walk round to face the threat (D859).
- Raptors look for young and stray animals, so a closed herd is hard to hunt. The danger is the animal that stands far away.
- A player starts it only as a real threat: after a hit, at a warning, or when the herd fears that player. A trusted keeper walks through a grazing herd.
- About 10 s after the last sign of danger the herd spreads out and grazes.

#### Hunting together

- **Who hunts in groups.** Velociraptors hunt in packs. A T. rex hunts alone or as a pair. A Dilophosaurus group hunts together.
- **Drive and ambush.** One Dilophosaurus hides and stays still. The others drive the prey toward it, and it springs out. Prey that stands its ground gets the normal pack hunt (D865).
- **Starting a hunt.** The leader starts the hunt when it is hungry. It also starts one when a member is very hungry (below 25 %) or when half the adults want food. A member never starts or leads a hunt (D522).
- **Seen while stalking.** The stalk ends at once when the prey or an animal of its group notices a hunter. The hunters sprint, and a Velociraptor in range pounces (D521). A Velociraptor that stalks a player acts in another way: when the player looks at it, it stands still or slips into cover, and it comes closer when the player looks away. When the player walks straight at a lone one, it leaves, backs off and returns, or attacks (D1260).
- **T. rex pair.** One chases, and one circles to cut off the prey.
- **Pack strength.** A pack adds its strength: the sum of its adults, capped at 4 × the leader. So a pack attacks prey that a lone hunter avoids.
- **Ambush.** Hungry Velociraptors and Dilophosaurus hide in cover by paths and spring out at prey.
  - Raptors leap with the existing pounce clip.
  - Stalkers use the walk clip at half speed.
- **Hungry pack.** A hungry pack journeys to find prey. For the rest of the time: see "Dinosaur behaviour", Groups and movement.
- **Giving up.** The pack give-up rule: see "Dinosaur behaviour", Hunting.
- **Edited hunters.** Gene edits change the approach.
  - An aggressive hunter runs from farther away, 6 to 14 blocks, or at once.
  - A clever hunter can walk round to come from behind prey that faces it.
  - Edits also move the ambush wait inside 30 to 60 s, and the pack leader's wait before the attack inside 1.5 to 6 s.
  - An unedited animal hunts as above (D709).

#### Herd travel

- **Shape and distance.** Open, per species (F2.10).
- **Two herds.** When two herds meet at one spot, members of different herds step aside for each other. Two Gallimimus herds mix into one loose crowd and part when a leader calls and sets off. Now and then one animal leaves with the other herd. If one herd bolts, the other bolts too (D1252).
- **Brachiosaurus.** An adult Brachiosaurus stays in open ground.
- **When and how far a herd moves.** Open, per species (F2.10). No timer starts a move.
- **Paddocks.** A herd goes where its members can get to. A fence that they can clear does not hold them, also when they are calm.
- **Water trips.** When the leader's thirst falls below 75 %, its next journey goes to the known water: a spot where a member drank before (D385). The herd drinks together at spots along the shore, like a herd meal, then regroups.
- **Detours.** The urgent-need detour (below 25 %): see "Dinosaur behaviour", Which activity wins, Journeys.
- **Herd flight.** A fleeing herd runs at its full run (D960) as one body in one direction, each animal on its own line a little to either side. It turns along a fence that blocks its way. An animal whose way is blocked, or whose line would pass the threat, escapes on its own (D710).
- **Trapped in a pen.** An animal that flees in a closed pen first runs to the far side from the threat. That run counts as neither an escape nor a failure. Only failed escapes after it can make the animal cornered (D739).
- **Night rest.** At night and in long rests the herd lies down close together. An adult with no bed of its own walks to within 3 body widths of a mate before it lies down. In a short daytime pause, members lie down where they stand (D773).

#### Feeding as a group

Group feeding, turn order and herd meals: see "Dinosaur behaviour", Feeding together. Group mates share one feeder, carcass or plant source, and the park never needs one feeder per animal.

#### Breeding and nests

- **Mating.** A male and a female mate. Breeding gates (calm pair, nest or free laying spot, fertility roll, full health, no own young under half grown within 16 blocks): see "Dinosaur behaviour", Social life and breeding.
- **Walk together.** Before it mates, a pair walks side by side for about a minute and calls to each other. Stress or a hit ends it. It tells the player to leave the pair in peace (D861).
- **Gestation.** 1 in-game day (24,000 ticks) from mating to laying. Playtests tune it.
- **Young.** A bred young is male or female at 50/50. Breeding has no cap per area.
- **Nest.** The female builds a nest from vanilla blocks of her surroundings.
  - Examples: leaves in a forest, sand in a desert, gravel by water.
  - She plays her nesting clip (T. rex, Velociraptor) or an idle clip. Then she lays egg entities in the nest.
  - The nest size follows the egg class.
- **No nest.** With mobGriefing off, or with no room for a nest, she lays the eggs on the ground.
- **Reuse.** The nest blocks stay after the hatch, and the pair uses the nest again.
- **Chirps.** In the last 5 minutes before the shake, the eggs chirp, and the parents come back and stay at the nest (D862).
- **Guarding.** Eggs count as young. Parents that see a player near their eggs warn and attack. Adults guard nests and young.
- **Brachiosaurus nests.** A Brachiosaurus leaves its eggs, so its nest is the easiest to take eggs from. The herd protects the hatched young (D864).
- **Heredity.** Gene mix, egg sample and hatch variation: see "Dinosaur behaviour", How genes change behaviour, Heredity of behaviour genes.
- **Hidden colours.** Each colour layer can carry a hidden second colour. A young takes one colour per layer from each parent: the more common colour shows, and the rarer one hides. So a young can show a colour that neither parent shows. The shown colour blends a little (0 to 25 %) toward the other parent's copy, but the copies the young passes on stay unblended, so colours never drift to one shade. The Sequencer shows the hidden colours (D799).

#### Natural clutches

Every clutch is large, and most eggs fail. Config values. Playtests tune them.

| Species | Clutch | Nest hatch | Babies per clutch (mean) | Clutches with no baby |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | 12 to 24 | 6 % | 1.08 | 33 % |
| Velociraptor | 8 to 13 | 25 % | 2.63 | 5 % |
| Dilophosaurus | 12 to 24 | 16 % | 2.88 | 4 % |
| Gallimimus | 15 to 30 | 15 % | 3.38 | 3 % |
| Triceratops | 15 to 25 | 11 % | 2.20 | 10 % |
| Brachiosaurus | 15 to 30 | 6 % | 1.35 | 25 % |

- Each nest hatch rate is the drafted rate × 1.25. The T. rex card gives 5 %, and the game uses 6 %.
- A nest egg hatches 3 in-game days (72,000 ticks) after laying, then shakes for 60 s.
- A failed nest egg cracks open, drops tissue and vanishes. The player can take the tissue to the Fossil Processor for DNA.
- One raptor clutch makes a minimum pack of 3. A Gallimimus pair reaches its minimum herd of 6 in 1 or 2 clutches.
- A natural clutch is worth about one to three lab eggs. Lab eggs keep their own rates.

#### When groups fail

A neglected paddock stops breeding.

#### Animations and sounds

- **Animations.** Call at a journey start. Sentry while the leader keeps watch. Startled when a predator comes close (3 to 12 blocks by its size against the animal's), or when a player surprises it (see "The player: threat displays, detection, keeper memory"). Nesting clip. Pounce (Velociraptor), stalk (T. rex, once its export is verified; until then it stalks with its walk clip).
- **Sounds.** Contact call, alarm call, mating call, nest call and hatchling call per species (F2.15).

#### Art needed

See Art list → Eggs and hatching (natural egg textures), each species (Animations: nesting, sentry, startled. Sounds: calls).

#### Today in the code

- Gallimimus herd travel is on the M0.P0 integration build. In the lead's playtest of 2026-10-24 herd travel looked fine. Members of different herds did not step aside for each other, and the spacing debug message did not name the distances it compares.
- Leaders by dominance, packs and nests do not work.
- Breeding lays one egg that shares the mother's genome.

**Engineering:** backlog F2.10.

**Changed since last review:** Two Gallimimus herds that meet mix and part again (D1252). Rivals, warners and newcomers come round on a curve (D346). New section "Living together": newcomers, keeper introductions, juvenile companions, crowding, giving way, rivals, witnesses, remembered attackers, play turns. Keeper tag moves to Release 1 (R04). Gene edits change how hunters approach and wait. A fleeing herd runs together, each animal a little off the herd's heading. A penned animal runs to the far side first. The herd sleeps close together. Hidden colours in heredity. A play ball waits for its art. Hungry members make the leader start a hunt (D522). A stalk ends when the prey's group notices the hunters (D521). Fights move rank (D524). Water trips go to a spot where a member drank before (D385). Herd water trips when the leader's thirst falls below 75 %. Herd meals queue first. Urgent needs allow a detour from a journey. Nest from vanilla blocks, no nest model. Large clutches where most eggs fail, and failed eggs drop tissue. Group feeding for every species. Crowding gives no stress, but a bigger herd needs a bigger pen (D774).

### The player: threat displays, detection, keeper memory

**Built by:** F2.21, F2.23 and F2.24.

Dinosaurs notice you, warn you before they strike, run or stand by species, and remember each player.

#### At a glance

- **Noticing.** An animal notices a player by sight or sound. A sneaking player far away often stays hidden.
- **Warning.** Before it attacks, a dinosaur comes round to face the player, stops and gives its own warning. A T. rex roars. A Dilophosaurus spreads its frill in its intimidate display. An animal that stalked the player or lay in ambush gives no warning before it jumps. It may roar during the jump (D1251).
- **Backing off.** A player who backs off avoids the fight.
- **Species answers.** A Gallimimus runs, a Triceratops charges, and a Brachiosaurus swings its tail.
- **Keepers.** A calm, hungry animal takes food from your hand. It remembers who fed it and who hurt it.

#### Not in Beta

- Scent trails.
- Vision that needs movement.
- Home territory. Personal space takes its place.
- Taming, orders and the owner tools. They come in Release 1 (R04).

#### Warnings and threat answers

- A standing species gives a warning before its usual attack on a player, with its own clip and its own sound. An attack out of a stalk or an ambush has no warning (D1251). A player who appears inside its warning distance (D702) still gets the warning, and the answer follows when the clip ends. A cornered adult Gallimimus kicks or bites with no warning (D711). Young keep fleeing.
- A player who leaves the warning distance during the warning takes no hit (D702).
- **Aggressive animals.** An aggressive animal notices players 50 % farther away, and its warning cooldown halves.
  - A standing species attacks a player outside its personal space, after a warning.
  - Fleeing species still flee.
- **Roar.** A T. rex roar scares passive mobs, monsters and villagers near it for a few seconds. Villagers keep 12 blocks from a loose T. rex, and 8 from a loose Velociraptor or Dilophosaurus.
- **Spit.** A Dilophosaurus spit blinds. With the poison gene it also poisons.
  - It does not spit while a herd mate stands in the line of fire. It plays the spit clip with no spit and tries again later (D790).
  - A spit that meets water stops at the surface with a splash (D791).
  - It may open a hunt with one spit before it is close enough to bite, and then bite. In a fight that starts after its warning or bluff, its first attack is a spit, even close up. Otherwise, against a player or a threat it stands against, it bites when close and spits from farther away. A blind target gets a bite. A dinosaur hit by spit sees nothing for 30 s, but it still hears and still gets herd alarms (D792).
- **Bluff charge.** A Triceratops, a Tyrannosaurus, a Velociraptor or a Dilophosaurus may run at the target after its warning, stop short and warn again. It uses the run clip, and it hits nothing. If the target still stays, the real attack follows (D528). In a Velociraptor pack only the leader bluffs.
- **Circling.** Between two strikes a fighter walks an arc around its opponent with its walk clip, head turned to the opponent. The Brachiosaurus does not circle (D529).
- **Warning distance per player** (D702). The warning and flee distance follows the player: from half the personal space to 1.5 times it. A keeper that the animal knows well and does not fear comes closer, or gets no warning. A player it fears is warned or fled from sooner. Example, a Velociraptor: keeper 3 blocks, stranger 6, feared player 9.
- **Memory of each player** (D700). An animal keeps fear and familiarity for each player. A hit, a broken feeder or a broken nest makes it fear that player. Fear fades over days while that player stays away. Familiarity never falls, and an animal forgets a passer-by it hardly knows after 2 in-game days away.
- **Wary of people** (D705). When an animal forgets a player who hurt it, it keeps a small wariness of people. A new player then starts with a little fear, at most 20 of 100. It never makes a stranger start friendlier.
- **Startle by surprise** (D704). A player who comes within 6 blocks startles the animal only by surprise. A player in view never startles it. A player it noticed earlier but cannot see now startles it unless its familiarity is above 40 of 100. A player it never noticed startles it unless its familiarity is above 70.
- **Breaking off** (D769). A fight that is not a hunt can end after 10 s of fighting with no hit landed and no ground gained. Time spent warning or bluffing does not count. A fighter that breaks off leaves that opponent alone for 30 s, unless the opponent hurts it or its young. The opponent breaks off too only when it is a dinosaur that is not hunting and may retreat. The Brachiosaurus, a parent that guards young and an animal with no way out fight on.
- **Cornered Gallimimus** (D711). An adult Gallimimus that fails 3 escapes in a row kicks or bites a threat that comes close. The D488 server switch for wild dinosaurs still applies. When the threat backs off, it flees again. Young never do this.

Rules that "Dinosaur behaviour" holds in full:

- Answer per species (Gallimimus flees, Triceratops attacks, Brachiosaurus defends with a bellow, tail whip and stomp): see "Dinosaur behaviour", The seven species.
- Carnivores stand or retreat by group threat, 2 × rule, 1.5 × to 2.5 × by the Stress Tolerance gene (D722): see "Dinosaur behaviour", The seven species.
- A fight is weighed again while it runs, and a badly hurt animal breaks off (D523): see "Dinosaur behaviour", Conflict and moods.
- Personal space: warn then attack, fleeing species flee at once with no warning: see "Dinosaur behaviour", Conflict and moods.
- Personal-space radii (T. rex 10, Brachiosaurus 10, Triceratops 8, Dilophosaurus 6, Velociraptor 6, Gallimimus 5, Parasaurolophus 7 blocks): see "Dinosaur behaviour", The seven species.
- Young provoke always, and eggs count as young: see "Dinosaur behaviour", The seven species.

#### Detection

- Animals detect by sight and sound only.
- A lone predator that loses sight of its target first checks where it was heading, then searches the last seen spot (D712).
- The detection chance starts from a base of 25 % to 85 % by activity. Distance, the side of the animal's view, a small or crouching body, water and darkness at the player's position lower it. A player that scores nothing is not noticed. Intelligence raises the chance. The final chance is 0 % to 100 % (D723).
- The same score decides when an animal first notices another animal: prey a predator, or a predator its prey. Once it has noticed the other animal, it keeps it in view while it can see it (D723).
- Darkness costs the three carnivores half as much as the herbivores. The Nocturnal gene shrinks the darkness cost: +50 % halves it, +100 % removes it (D723).
- The detection range stays apart from the personal space.
- Animals see players and other animals through electric fence wires, fences, fence gates, iron bars and glass panes. They cannot walk, bite or spit through them. Through such a block an animal watches and may warn, and it starts a hunt only when it has a way round. Fence posts and glass blocks stop sight (D729).
- Animals hear by sound type. Base ranges: eating 6 blocks, steps and swimming 12, a placed or broken block 18, a voice 20, fighting 24, a roar 64, a long call 128. The species' hearing scales them. A running animal hears less far, down to 40 %; running does not shorten an alarm call. Then eating, steps, swimming, blocks and fighting stop at 16 blocks, and every sound at 128 (D716).
- **Sleeping animals** hear at about a third of that: a walking player at 4 blocks, a sprinting one at 8, a broken block at 6. A sneaking player makes no sound and can walk right up (D857).
- A woken animal lifts its head and looks toward the noise. If it notices nothing, it goes back to sleep. Its mates sleep on, unless it calls an alarm.
- A noise that an awake animal cannot explain makes it glance toward it (D731). After a second noise from the same place, one calm animal of the group walks there, looks around and walks back. It never does this while it flees, fights, hunts or sleeps (D713).

#### Hand-feeding and keepers

- **Hand-feeding.** A player sneaks up to a calm animal with its food and feeds it by hand. Feeding works once every 2 minutes, and only while the animal is hungry.
- Every player sees the contentment band and worst need in the hover box: see "Dinosaur behaviour", Contentment.
- **Food in hand** (D730). A hungry, calm animal turns its head to a nearby player who holds its food, walks up and waits to be fed. At most 3 animals walk up to one player at a time; the others watch. A stranger is met at the edge of the warning distance, and the animal comes all the way when the player crouches.
- **Touch** (D740). An empty-hand touch on a calm animal that knows the player makes it turn its head and look, at most once per 2 s. The animal must be awake (lying awake counts), and it must not flee, fight, hunt or warn. A touch gives no trust.
- **Lead length** (D788). A lead snaps at 12 blocks for every species. Playtests tune it for the Brachiosaurus and the Tyrannosaurus.

#### Numbers

| Value | Start value |
| --- | --- |
| Detection base: sneak | 25 % |
| Detection base: walk or stand | 40 % |
| Detection base: sprint, jump or hit | 60 % |
| Detection base: loud acts (weapon, block breaking, vehicle, noise) | 85 % |
| Notice roll | Every 10 s (200 ticks) for each player in range. Every 20 ticks for a player inside twice the personal space |
| Warning length | As long as the species clip |
| Warning inside the warning distance | The warning plays at once. The answer follows when the clip ends (D702) |
| Warning cooldown | 10 to 20 s (proposal, lead decides) |
| Spit | 4 damage, 30 s of blindness for a player who looks toward it, range 10 blocks. A raised shield stops all of it. After a full blindness, no new spit blindness for 1 minute. After a wash in water or a bucket of milk, none for twice the time the player was blind. Death clears both (D714) |
| Approach to hand-feed | A calm animal lets a sneaking player who holds its food into its personal space, with no warning |

Playtests tune the detection levels.

#### Warning clips and sounds

| Species | Warning clip | Warning sound |
| --- | --- | --- |
| Tyrannosaurus | Short roar | Roar |
| Velociraptor | Screech | Screech, apart from the pack call |
| Dilophosaurus | Intimidate display, then spit if the player stays | Hoot during the frill display |
| Triceratops | Roar, then ram wind-up and ram | Snort (domination display) |
| Brachiosaurus | Bellow | Bellow |
| Gallimimus | None: it flees at once (D218). The alarm call plays as it starts to run | Alarm screech |

- **Effects.** Spit particles on a roar, breath rings and screen shake on a large roar, air trails on attacks, Dilophosaurus spit blob and splash.

#### Art needed

See Art list → each species (Animations: warning clips. Sounds: warning sounds), Dinosaur effects. Shared with F2.12.

#### Today in the code

- Every species plays the T. rex roar as its warning. This is a defect.
- Detection chance does not work.

**Engineering:** backlog F2.21.

**Changed since last review:** A losing fighter leaves at 20 to 40 % health by courage (D1250). No warning before a jump out of a stalk or an ambush (D1251). A new hunt needs 40 % stamina (D1253). Taming, the orders and the owner tools move to Release 1 (R04). Bluff charges and circling (D528, D529). A fight is weighed again while it runs (D523). No warning skip radius: a player inside the personal space still gets the warning, and the notice roll runs every 20 ticks near the animal. No vision gene. No scent trails. No home territory: personal space instead. Brachiosaurus defends instead of fleeing. Carnivores stand or retreat by group threat. Every player sees contentment. A hand-feed counts once per 2 minutes while the animal is hungry. A sneaking player with its food can come close to feed a calm animal. Each animal remembers fear and familiarity per player; the warning distance follows the player; a startle needs surprise. Sight by distance, angle, size, water and darkness; sight through fences and panes; hearing by sound type; noise checks. A fight with no progress ends after 10 s. A cornered adult Gallimimus kicks. Lead length. Food look and approach, touch look. Spit holds for mates, stops at water, opens hunts and cannot keep a player blind.

### Special genes and quirks, DNA from your own dinosaurs

**Built by:** F2.20.

Seven special genes and donor quirks change what an animal can do, and the player's own dinosaurs supply fresh DNA.

#### At a glance

- **Edit tab.** The player adds a special gene from a donor animal.
- **Velociraptor.** Every Velociraptor hatches with hyper intelligence. It raids chests and climbs out where a fence section has no power. Whether it opens doors is decided with the fences (D759).
- **Dilophosaurus.** Every Dilophosaurus hatches with poison, so its bite and spit poison.
- **Glow.** A glow squid donor gives glowing patterns.
- **Fresh DNA.** A syringe draw from a live dinosaur, the bones and tissue of a carcass, or a sample from an egg give much more DNA than a fossil.

#### Not in Beta

- The cocoa allergy quirk.
- The Lysine Pills item.

#### Special genes

All seven special genes are in Beta. Donors that do not exist give their gene by command or in creative mode.

| Gene | Donors | Effect | Compatible Beta species |
| --- | --- | --- | --- |
| Camouflage | Cuttlefish (by command until it exists) | Hard to see while still. Costs stamina | T. rex, Velociraptor, Dilophosaurus |
| Gender swapping | Vanilla frog in Beta | One animal changes gender in a one-gender group. A female that is completely alone can, very rarely, lay one fertile egg (D872) | All |
| Bioluminescence | Glow squid | Glow-in-the-dark patterns. Darkness does not hide the animal | All seven |
| Lysine contingency | Chicken. Soy does not exist in Beta | Needs lysine from food, or coma and death | All |
| Poison | Cave spider, bee | Bite or spit poisons the victim | Dilophosaurus, every one from hatch |
| Hyper intelligence 1.0 and 2.0 | Camel, parrot, wolf, fox, mule | Raids chests, detects dead fence sections, +15 % intelligence and food and water detection | 1.0: Velociraptor, Dilophosaurus, Gallimimus. 2.0: Velociraptor. Every Velociraptor from hatch |
| Thermal detection | Bat, tree frog, squid, glow squid, salmon, pit viper | Senses players through walls. Fire, lava and campfires hide a player | T. rex, Velociraptor, Dilophosaurus |

Rules that "Dinosaur behaviour" holds in full (see "Dinosaur behaviour", How genes change behaviour, Special genes):

- Gender swapping: only with no animal of the other gender in the group. 10 in-game days, commits on day 8. The skin stays.
- Lysine: a full reserve lasts 3 in-game days. Lysine-rich food (chicken, eggs) tops it up. When it is empty: coma (sleep), then death 1 in-game day later. Carnivores eat lysine plants only with no other source. Config values, tuned in playtest.
- Hyper intelligence fence escape: it walks to the dead section and climbs out. This is an approved exception to fence parity. Other animals keep away from fences. Only the Velociraptor and the Gallimimus also jump a fence that they can clear, with or without power ("Species core", D754).
- Special gene slots: 1 at 50 %, 2 at 75 %, 3 at 100 % DNA.

#### Diet genes, quirks and other genes

- Diet genes (grass, mushroom blocks), quirks and donor palette shifts are in Beta.
- Quirks: chicken clucking, parrot sound imitation, llama item carrying and llama spit.
- Villager DNA gives every gene a random value each use.
- Stress Tolerance is a basic number gene, not a special gene. It raises the species stress threshold. Calm donors give it, for example cat and sheep.

Rules that "Dinosaur behaviour" holds in full: quirk timing (every 2 to 5 minutes, config) and the 50 % chance to pass a quirk. See "Dinosaur behaviour", How genes change behaviour, Diet genes and quirks, and Heredity of behaviour genes.

#### DNA from your own dinosaurs

| Source | DNA yield |
| --- | --- |
| Syringe draw from a live dinosaur | 25 to 50 % |
| Remains (fresh bones, tissue) in the Fossil Processor | 50 % |
| Sample from an egg | Does not harm the egg |

Fresh material gives much more DNA than a fossil.

#### Items, skins, effects and sounds

- **Items.** Lysine-rich food (chicken, eggs), soft tissue, fresh bones. No Lysine Pills item.
- **Skins.** One bioluminescence glow mask per species, shared by all its skin sets. The Parasaurolophus has one for each crest.
- **Effects.** Bioluminescent glow, the camouflage look. Vanilla poison and blindness effects.
- **Sounds.** Clucking plays a chicken cluck. Imitation plays the imitated mob's sound.

#### Art needed

See Art list → each species (Skins: bioluminescence glow mask), Fossils and amber (soft tissue, fresh bones).

#### Today in the code

Special genes, quirks and remains have no code.

**Engineering:** backlog F2.20 (remains, live syringe and egg sample included).

**Changed since last review:** Every Velociraptor hatches hyper-intelligent. Every Dilophosaurus hatches with poison. No Lysine Pills item. No cocoa allergy. Stress Tolerance is a basic number gene. Camouflage and thermal detection fit the three carnivores only. Item carrying and fetch come with taming in Release 1 (R04).

---
## M3. Park

M3 turns a working lab into a working park.

- Players build electric fences that behave exactly like the original 1.12.2 fence: wires, lamps, shocks and repairs.
- A power grid of generators and pylons feeds the lab and long fence lines.
- Feeders keep carnivores and herbivores fed from outside the paddock. A live-bait feeder lets a carnivore hunt.
- Every park block has a survival recipe from vanilla materials.
- No machine and no feeder gives a comparator output.

The milestone ends with a playtest of a powered, fed paddock.

The features: "Fences: 1:1 with the 1.12.2 fence", "Power grid: Large Generator, pylons, fence power", "Feeders: carnivore, herbivore, live bait", "Park recipes", "Fence gates: modern, JP basic, airlock".

### Fences: 1:1 with the 1.12.2 fence

**Built by:** F3.2 and F3.4.

"Fences: 1:1 with the 1.12.2 fence" is an electric fence that plays exactly like the original 1.12.2 fence, plus a switch to cut a section and fence sounds. Every rule below is a parity rule unless it says "addition". The plan's parity rows F1 to F32 list each parity fact.

#### At a glance

- **Build.** The player places posts and strings wires between them with a Wire Spool.
- **Power.** Power spreads post by post, and the lamps light one after another.
- **Shock.** A live wire shocks anything that touches it and throws it back. Dropped items and experience orbs are safe (D1003).
- **Dead fence.** Without power, any animal can climb the wire, and every species but the Gallimimus can tear through it. A Velociraptor or a Dilophosaurus tears only through a Low Security fence (D536).
- **Cut and repair.** A player cuts one wire at a time and repairs it with a spool.
- **Sounds.** A live fence hums when the player comes near. A shock zaps. A wire snaps when an animal tears it.
- **Voltage sign.** An empty-hand click on a wire hangs a voltage sign, and more clicks change its look. A sneak-click removes it.
- **Paddock sign.** A flat island sign on a wall, a post or a gate names what lives inside. The player designs it in its own screen.

#### Not in Beta

- The overhanging fence. Gates are F3.3.
- Decorative fences.
- The film's four fence kinds.

#### Posts and wires

- Two posts: low security is 3 blocks high with 6 wires. High security is 8 blocks high with 8 wires.
- Only posts of one type link.
- Right-click post A with a spool, then post B. Wires string between them, and B becomes the next start. With too few spools the start stays at A (D1002).
- Wires follow any slope. A solid block on the line leaves a gap.
- A post turns to face its wires. An empty-hand click on a post flips it 180°.
- The outline and the collision box of a post turn with the post.
- Wires are solid. The crosshair picks one wire and outlines it. A click breaks only that wire, at once.

#### Spools

- Longest span: 15 blocks.
- Cost: ceil(distance ÷ 20 × post height) spools. Free in creative.
- A message says when a span is too long or the spools are too few.
- The spool icon shows, in 10 stages, how much of the stack a pending span uses. It uses the 10 stage sprites of the asset repo.
- The original had 12 stages. The 10 stages are a deviation from parity row F22, for art reasons.

#### Cut wires and repairs

- A cut wire hangs bent up to 30°.
- A cut end on a powered run sparks, and the sparks glow.
- Four repairs. Each uses 1 spool and plays the place sound at pitch 0.8:
  - Click the top or bottom of a wire.
  - Click a wire end.
  - Use a spool on a face beside the gap.
  - Place the spool as a block in the gap.

#### Voltage sign

- An empty-hand click on a wire hangs a voltage sign.
- Each next empty-hand click on the wire shows the next look: 1, 2, 3, then 1 again (`voltage_warning1` to `3`).
- Sneak + click removes the sign.
- Empty-hand clicks on a post still flip the post.
- No sign item and no recipe.

#### Paddock sign

The mock-up is `docs/mockups/2026-12-16-paddock-sign-screen.html`. It shows each view and the motion.

- The sign is a flat cut-out of an island, about one block in size, with a disc and a logo on it. It hangs on a wall, a fence post or a gate, and faces the player who places it.
- A new sign is a blank, shaded Isla Nublar (1993).
- A new blank sign opens the sign screen when it is placed. Later an empty-hand click opens it. Done keeps the design, and Cancel drops the changes.
- A broken sign drops as an item with its design. Sneak + click on a sign with a blank sign in the hand copies the design to that item.
- The sign drops when the wall, post or gate behind it goes.
- Survival recipe (F3.7): any wooden sign and one iron ingot.

##### What the player picks

| Tab | Choices |
| --- | --- |
| Logo | Animals, arrows, warnings, park logos, or a blank disc |
| Shape | Eight islands and an octagon. Flat or shaded look. Name plank on or off |
| Colour | Disc, outline, island, logo, wood and text, each in any colour |

- **Logo tab.** A scrolling grid with a search box and five groups: All, Animals, Arrows, Warnings, Park. Two short rows on top show the animals within 32 blocks and the last three logos. A search gives a list with names.
- **Islands.** Isla Nublar (1993), Isla Sorna, Isla Nublar (Jurassic World), Isla Muerta, Isla Tacaño, Isla Pena, Isla Matanceros and Lockwood's Sanctuary. The name shows when the mouse is over the shape.
- **Names.** Some animals have more than one picture, for example a skull and a claw for the Baryonyx. All of them carry the plain name of the animal, so a search shows them together, and the plank shows only that name. The nearby row shows one picture for each animal.
- **Usual colours.** A logo brings its own disc and outline colour, for example red for the Tyrannosaurus and green for the Triceratops. After the player picks a colour, a new logo leaves the colours alone. "Reset colours" brings the usual colours back.
- **Colour tab.** A colour wheel, a brightness bar and eight ready colours. A click on a part of the big sign also picks that part. Warning signs and the Project Nublar logo keep their own colours.
- **Name plank.** A wooden plank under the sign with the name of the logo. With the plank the sign is about 1.2 blocks wide, and on three islands and the octagon about 1.3 blocks high, so that the plank does not cover the logo.
- **Lettering.** The outlined Jurassic Park style of the artist's old signs, with a tall first letter. The name fills the plank. It has the colour of the disc until the player changes it.

##### Sign screen

- Two see-through panels over the softly blurred world. The sign is large on the left, and the three tabs are on the right. Menu text keeps the game font.
- The sign is the brightest thing on the screen. Behind it lies a dark, quiet amber nugget with a faint edge: no glint and no bright core.
- Material Design 3 parts: search bar, tabs, connected button groups, switch, list, filled and text buttons. This is the one screen with round button ends (D882).
- Each chosen item has a tick or a frame, not only a colour.
- It fits the 320 × 240 window: the sign panel gets narrower and the grid shows fewer columns.

##### Sign screen motion

The rules of F1.4 "Screen motion" apply: a click shows its result in the same frame, text never fades, and reduced motion turns all of it off. The springs are the Material 3 Expressive values:

| Spring | Stiffness | Damping | Used for |
| --- | --- | --- | --- |
| Fast | 800 | 0.6 | Buttons, logos under the mouse, the small jump of the sign after a change |
| Default | 380 | 0.8 | The sign that flies between the wall and the screen, page slides, the amber that changes its shape |
| Slow | 200 | 0.8 | The panels that slide in and out |
| Effects | 1600 | 1 | Blur and scrolling, which never overshoot |

- **Open and close.** The sign flies from its place on the wall into the screen, and back on Done or Cancel.
- **A new logo or shape.** The sign jumps a little, and the amber turns into the next nugget.
- **Button groups.** The pressed and the chosen button grow, and their neighbours give way.
- **Tab line.** Its front edge leads and its back edge follows.

#### Removal

- Break one end post: its wires hang unpowered.
- Break both end posts: the wires go.
- The Fence Remover removes one wire line.
- The Creative Fence Remover removes a whole fence.

#### Power and shock

- One fed post powers the whole connected fence.
- One broken wire block kills that wire.
- A live wire deals ½ heart through armour, throws the entity back and bursts sparks (the number is in F3.2).
- A death message names the fence. Dinosaurs take the shock too.
- A shock uses no energy.
- Fuel ends: the lamps go dark post by post within seconds.

#### Climbing and breaking

- An unpowered wire is a ladder for every living entity.
- Mobs always path around wires and posts.
- Animals break only an unpowered fence: every species but the Gallimimus breaks a Low Security fence, and the Tyrannosaurus, the Triceratops, the Brachiosaurus and the Parasaurolophus also break a High Security fence (D536). A breaker rolls 50 % per check, within 10 blocks, once. It ignores live wires.
- A hyper-intelligent animal climbs out at a dead section (addition).

#### Additions to the original

- A switch or a redstone signal cuts a section. The switch is a lever like the vanilla lever, on a metal post plate.
- A paddock sign with a logo and a name, which the player designs in its own screen (D879 to D885).
- Posts, spool and Fence Remover get survival recipes (F3.7).
- The fence gets five sounds (see Sounds).
- Vanilla fences and walls hold dinosaurs with normal collision. Dinosaurs cannot break them.
- The Velociraptor and the Gallimimus jump over a fence, wall or gate that they can clear, with or without power. A 3-block Low Security fence on level ground is above their reach, but not from a 1-block mound beside it, and not for an animal with a strong jump gene (D754, D575).
- A live fence stops a vehicle like a wall and shocks the driver once.

#### Numbers

| Value | Rule |
| --- | --- |
| Post buffer | 350 FE |
| Post loss | 10 FE per tick |
| Post share | Above 300 FE, shares up to 300 FE per tick |
| Dark after no supply | 1.75 s |
| Lamp light | 10 (low post), 15 (high post) |

#### Animations

- No keyframed clip.
- A powered post shows its lit lamp model and gives light.
- Each cut wire keeps one fixed bend.

#### Sounds

The original fence had only the repair sound. The other sounds are additions.

| Sound | When it plays |
| --- | --- |
| Hum loop | Near a live fence |
| Shock zap | A live wire shocks something |
| Wire snap | A T. rex breaks a wire |
| Power-up hum | The fence gets power |
| Power-down click | The fence loses power |
| Place sound, pitch 0.8 | A repair |

#### Effects

- Spark particle: small (scale 0.25), short-lived, glowing, falls with gravity.

#### Models and items

- Models: low and high posts with lit and unlit tops, wires, and a voltage sign hanging on a wire. The switch is a small new model: a lever on a metal post plate. The paddock sign is a flat picture in tinted layers and needs no model.
- Items: low post, high post, Wire Spool, Fence Remover, Creative Fence Remover (creative only), switch, Paddock Sign.

#### Art needed

See Art list → Fences: posts, lamps, textures, wires, voltage signs, switch lever and post plate, paddock sign, sounds, sparks, 10 spool stages, item sprites.

#### Today in the code

- Posts, wires, three of the four repairs and the shock work.
- Lamps never light, cut wires are invisible and sparks never show.
- The outline and the collision box of a post do not turn with the post. They are a fixed upright box or the wire boxes. Only the aim check uses the turned post shape.
- The shock counts as thorns damage.
- Every post does work every tick.

**Engineering:** backlog F3.2.

**Changed since last review:** More species break an unpowered fence: all but the Gallimimus, and the Velociraptor and the Dilophosaurus only the Low Security fence (D536). Voltage sign comes from an empty-hand click, with no item. Clicks cycle its three looks, and a sneak-click removes it. Spool shows 10 stages. Five fence sounds added. No decorative fences. Switch is a lever on a post plate. The outline and the collision box of a post turn with the post. Paddock sign and its screen added (D879 to D885).

### Power grid: Large Generator, pylons, fence power

**Built by:** F3.1.

"Power grid: Large Generator, pylons, fence power" is a Large Generator and pylon lines that carry power from the lab to every fence line of a large park. The Large Generator is built earlier, in the M1 package F1.11b (D830).

#### At a glance

- **Start small.** One basic generator runs the four lab machines and a first paddock of about 10 fence posts.
- **Grow.** The fences of a larger park need more power than the machines, so the player builds a Large Generator.
- **Pump.** The player works a pump handle on the machine to switch it on and off (D530).
- **Dye.** The Large Generator is pine green. The player can dye it (D534).
- **Displays.** Three number displays on the machine show the stored energy, the output and the fuel. Seven drawers light up with the load. Its GUI screen shows four fuel slots, the bolt of the Basic Generator (green by the output, grey with a slash when off, red on overload), the green status bar of F1.10 as the energy bar, and the network status (D977).
- **Pylons.** The player puts a pylon head on top of a fence pole and sets the height of that pylon pole. Pylons hum.
- **Links.** The player links pylons to each other and to fence posts with the Wire Spool, up to 32 blocks apart. A pylon cable hangs in a curve and follows any slope.
- **Fuel ends.** The generator runs on its buffer for about 5 s. Then the lamps go dark post by post over about 2 s.
- **Overload.** When the load is more than the supply, the Large Generator warns and runs on its buffer. When the buffer is empty, its breaker trips. It stays off until the player uses the pump.

#### Not in Beta

- Backup generators.
- Comparator output from any machine or feeder.
- A power meter block.
- Forced chunk loading.

#### Generators

- Beta has a basic generator and a Large Generator.
- A generator burns any furnace fuel. It burns while it has fuel, also with no load.
- The Large Generator makes fuel last longer.
- Overload of a Basic Generator: it trips and stops at once. It starts again when the player removes load, adds a generator or brings in enough outside power.
- Overload of a Large Generator:
  - It gives the missing energy from its buffer and shows the overload on its displays.
  - If the load falls below the supply in time, it works on as before.
  - When the buffer is empty, the breaker trips. The generator stops and gives no energy.
  - It stays off until the player uses the pump, also after the player removes load or adds a generator.

#### Pump and breaker of the Large Generator

- The breaker panel is on the right side, next to the displays. The pump handle is at its right edge.
- A right-click on the pump handle switches the generator. A right-click on any other part opens the GUI screen.
- **On.** One click starts three pump strokes. The breaker charges and closes, and the engine starts about 3 s after the click.
- **Off.** One click gives one pump stroke, and the breaker opens. The fuel stops. The stored energy still goes to the network until it is empty.
- **After a trip.** The first click switches it off. The next click starts it.
- The button on the GUI screen and sneak + right-click also work. They move the pump in the same way.
- A new Large Generator is off.
- The end of the fuel does not open the breaker. The generator starts again when it gets fuel.

#### Pylons and cables

- Pylons carry power across long distances with a small loss per link (D826).
- The player links pylon to pylon and pylon to post with the Wire Spool.
- A pylon also feeds the nearest post within 4 blocks, with no link. The distance counts across the ground, whatever the height of the pole. The info box names the post, or says that none is near.
- The pylon head sits on top of a fence pole block. One pole block serves as a fence pole or a pylon pole.
- A pylon pole is a plain block the player stacks by hand to any height, with the Pylon Head on top. It looks like a fence post. A fence post keeps 3 blocks (low) or 8 blocks (high), as fence parity says, and takes a Pylon Head on top with no extra pole blocks.
- A pylon cable goes in any direction and follows any slope. It hangs in a curve.
- It needs free air. The spool refuses when something stands in the way and shows the blocks in red for 10 seconds. A block that is placed in the cable later cuts it.
- A cut cable and a broken pylon give the spools back. The Fence Remover takes off one cable.

#### Fences on the grid

- Fences draw from the grid: each post uses 10 FE per tick and holds 350 FE.
- A large fence needs more feed points: pylons or generators.

#### Other mods

- Other mods' cables connect to generators, machines, the Dinosaur Feeder and Power Cables. Posts and pylons stay closed to them.
- An outside cable can take the full output of a generator. It takes nothing out of a Power Cable or a machine.
- **Outside power in a Power Cable.** Any side of a Power Cable or a Gold Power Cable accepts power from another mod. That power runs everything on the line: machines, feeders, fences and pylons. The line needs no Nublar generator.
- **Order.** The generators pay first, up to their output. Outside power covers the rest. A generator that is off still gives what its buffer holds, as in F1.11. When no generator gives power, outside power runs the whole line.
- **Overload.** A line trips only when its generators and the outside power together make less than the load. The generator then stops, and outside power still feeds the line with what comes in. A tripped Basic Generator starts again when the outside power of the last second covers what the generator cannot make. A tripped Large Generator still needs its pump. A Large Generator uses its own buffer only after the outside power, and it gives no warning while outside power covers the load.
- **Too little outside power.** With no generator at work, nothing trips. The line shares what it gets. Machines and posts that get too little run out and stop.
- **Outside power stops.** The line runs on what its cables hold. They fill up to 1 s of the line's load plus 200 FE (proposal, lead decides). Beside a generator that lasts longer, because the cables pay only the missing part. If the line used all that came in, the cables are empty and the power ends at once.
- **Idle line.** With no generator at work, a line uses at least 10 FE per tick of its outside power, as much as one post (proposal, lead decides). So an idle lab loses its power when its cables are empty. That takes about 1 s for a lab that was idle, and about 30 s for a lab that used 280 FE per tick just before.
- **Same rules as generator power.** Outside power has the same priorities, the same feed points and the same spread from post to post. The cable block where it enters counts as a generator for the loss per block.
- **Unloaded chunks.** Nublar cannot see another mod's generator. When that generator unloads and its power stops, a loaded fence goes dark. A fence keeps its last state only when its own Power Cable leads into the unloaded land. Outside power that still comes in keeps the loaded part of a line at work.
- **Time away.** Outside power gives no work for the time when the lab was not loaded (F1.15). Only Nublar fuel does.
- **Server switch.** `power.cables_accept_outside_power` closes the Power Cables to outside power. Direct connections to machines and feeders stay open.

#### Readouts

- The hover box is always on. A client setting hides it.
- While outside power comes in, the hover box of a generator adds a line, for example "Outside power: 120 FE/t". The number is what outside power paid for the load, as an average of the last second. The load line, the screen and the displays show the part that the generators carry.

#### When the power fails

- Fuel ends: the generator runs on its buffer for about 5 s.
- Then each post runs on its own 350 FE, and the lamps fade post by post over about 2 s.
- While a generator's chunk is not loaded, its fence keeps its last power state.
- When the chunk loads, the generator burns fuel for the time that passed. The machines get the work that this fuel paid for, and their buffers end as in a lab that stayed loaded (audit 426).

#### Numbers

| Value | Rule |
| --- | --- |
| Basic Generator, coal | Lasts 80 s |
| Basic Generator load | The four base-tier machines plus about 10 posts |
| Large Generator output | 800 FE per tick (4 × the Basic Generator) |
| Large Generator fuel | Lasts 2 × longer |
| Large Generator load | 80 posts alone, or about 48 posts beside a fully upgraded lab |
| Pylon link range | 32 blocks |
| Pylon feed range | 4 blocks, to the nearest post |
| Pylon cable cost | ceil(length ÷ 20) spools per cable. The pole height does not count |
| One feed point | About 31 posts on a closed loop, by the parity share of 300 FE per tick |

- Playtests tune the Large Generator values.

#### Screen

- The Large Generator has a screen of its own: four fuel slots, the bolt of the Basic Generator (green by the output, grey with a slash when off, red on overload), the green status bar of F1.10 as the energy bar, and the network status (D977).

#### Animations

The approved look is `docs/mockups/2026-12-08-large-generator-full-run.mp4` (D530).

- **Displays (rear door).** Each display has a red number from 00 to 99 and a column of 4 lights.
  - Left, green lights: stored energy in % of the buffer.
  - Middle, blue lights: output, the load in % of the supply.
  - Right, amber lights: fuel, the burn time left in % of the lit item.
- **Bolt (rear door, under the displays).** It shows the state by colour and shape.
- **Drawers (right side).** Seven drawers show the load, from the top down. One more drawer lights for each seventh of the supply. The last two have hazard stripes, so they light only near an overload.
- **Breaker flags.** One flag is yellow when the breaker is charged and white when it is not. The other is red when the breaker is closed and green when it is open.
- **Port lamps.** The lamp above each cable port is lit while the generator gives power.

| State | Displays and bolt | Drawers and lamps | Body and smoke |
| --- | --- | --- | --- |
| No power | Dark | Dark | Still, no smoke |
| Power on | All displays show 88, then the real values. The bolt turns green | The drawers light one by one and go out again | The engine jolts and gives a burst of smoke |
| Idle (on, no load) | Output 00. The bolt is green and steady | Drawers and port lamps dark | A slight shake. Thin, pale smoke |
| Working | The output follows the load. The bolt pulses | Drawers follow the load. Port lamps on | A stronger shake. More smoke, also from the side vents |
| Overload | Output 99 blinks and its lights are red. The bolt blinks red | The two striped drawers and the tail lamps blink | A hard shake. Black smoke |
| Tripped | Output shows two dashes. The bolt stays red | Drawers and port lamps dark | The engine stops |
| Off | Output shows two dashes. The bolt is grey with a yellow slash. When the stored energy is empty, the displays go out one by one | Dark after the displays | Still, no smoke |

- **Smoke.** All smoke leaves the vents: the roof slots, and the louvres on the left and right side.
- The speeds, times and smoke rates are start values from the approved clip, set in playtest.
- The original generator had no model and no animation.

#### Sounds

- Generator sounds of its own.
- A hum loop near a pylon.

#### Models and items

- Models: Large Generator (D519), pylon head on a fence pole, power line between pylons.
- The Large Generator stands flat on the ground. It is 2 blocks wide, 4 blocks long and a little more than 2 blocks high.
- Its hull is pine green. **Dye:** right-click with any of the 16 vanilla dyes, as on the Sequencer. The whole painted hull takes the colour. The vent slots, the signs, the logo, the displays, the lamps and the metal of the ports do not (D534). A wet sponge brings back the pine green (F1.10, D539).
- The displays are on the rear door. The breaker, the pump and the drawers are on the right side. The wire rack and a fence warning sign are on the left side. The logo is on the roof.
- It has one cable port on the left side and one on the right side. Each port is at the centre of a block face of the bottom row, so a conduit and other mods' cables line up with it. The ports are a look only: power leaves through any block of the machine, as in D276.
- Items: Large Generator, pylon head.

#### Art needed

See Art list → Power: Large Generator, pylons, power line.

#### Today in the code

- The mod has one coal generator and one Creative Generator, both with no model.
- It makes 0.2 FE per tick, so it cannot run even one fence post.
- No pylon or Large Generator exists.

**Engineering:** backlog F3.1 (pylons, Large Generator and fence power).

**Changed since last review:** Power Cables accept power from other mods (D1200, draft). A wet sponge clears the dye of the Large Generator (D539). A pylon pole is a plain block stacked by hand. Pylon head sits on a fence pole, and only pylon poles take any height. Pylon cable acts like a fence wire and costs ceil(length ÷ 20) spools. Overload trips the generator. Unloaded chunks keep their power state. No comparator output or power meter. The Large Generator has number displays, load drawers and a pump that switches it (D530). On overload it runs on its buffer, after any outside power, and after a trip it needs the pump. It is pine green, and the player can dye it (D534).

### Feeders: carnivore, herbivore, live bait

**Built by:** F3.5 and F3.6.

"Feeders: carnivore, herbivore, live bait" is seven in-ground feeder hatches that keep a paddock fed from outside the fence. Two are for carnivores, four for herbivores and one for live bait.

#### At a glance

- **Place and fill.** The player places a feeder on the ground like any block, with no digging. Only its hatch lid shows. The player fills it by hand, with a hopper or with a pipe, from outside the paddock.
- **Timer.** The player sets the feeding timer on the feeder screen: 2, 5, 10 or 20 minutes.
- **Power.** The hatch needs power to move. In a blackout a shut hatch stays shut, and the info box says so.
- **Open.** On the timer, the hatch doors slide apart and the food rises out of the ground. Carnivores get meat on a platform. Herbivores get a potted plant on a lift, at the height of their reach.
- **Heights.** The lift is low for a Triceratops or a Gallimimus, and very tall for a Brachiosaurus.
- **Shared.** Hungry animals gather around the open hatch and eat side by side. The rest wait their turn.
- **Close.** The hatch stays open until all animals finish eating. After 5 s with no bite, the food sinks and the hatch closes. An empty feeder always closes.
- **Live bait.** The player leads a vanilla animal to the Live-Bait Feeder and right-clicks it. At the set interval, one animal comes out on a chain from the feeder's pole, and a carnivore hunts it.

#### Not in Beta

- The Fish Feeder (a cage, for sea reptiles).
- "Dino Feed". With an empty feeder, herbivores eat vanilla plants.
- Comparator output.
- Dye on a feeder. Its hatch is bare metal in the ground (D539).

#### The seven feeders

Each feeder is a block of its own. In each model, y = 0 is the ground. The original mod had no feeder.

| Feeder | Model | For |
| --- | --- | --- |
| Small Carnivore Feeder | Feeder 1 (3 × 3 hatch) | All carnivores |
| Large Carnivore Feeder | Feeder 2 (5.25 × 4.88 hatch), more feeding spots | All carnivores |
| Low Herbivore Feeder | Feeder 5 | Triceratops, Gallimimus |
| Medium Herbivore Feeder | Feeder 3 | Any herbivore that reaches its food |
| Tall Herbivore Feeder | Feeder 4 | Any herbivore that reaches its food |
| Very Tall Herbivore Feeder | Feeder 6 | Brachiosaurus |
| Live-Bait Feeder | Feeder 1 with a pole (new art) | All carnivores, bait by size |

- Feeders 3 and 4 ship in Beta.
- Code draws the chain of the Live-Bait Feeder from the pole to the animal, like a lead.

#### Clips in the models

| Model | Clips |
| --- | --- |
| Feeder 1 | "Give me some meat" (9 s, holds its last frame). "Idle" (1 s) |
| Feeder 2 | "Give me some meat" (9 s). "Idle" (1 s) |
| Feeder 5 | "Open Feeder" (8 s). "idle(open)" (1 s). "idle" (no motion) |
| Feeder 3 | "Open Feeder" (8 s, plays once). "idle(open)" (1 s). "idle" (no motion) |
| Feeder 4 | The same clips as Feeder 3 |
| Feeder 6 | "Open Feeder" (8 s, lifts a much taller tree). "idle" and "idle2" (no motion) |
| Live-Bait Feeder | The Feeder 1 clips. The chain holds the animal that is out |

- Feeder 1 "Give me some meat": the doors slide apart at 0.75 to 2 s. The meat platform rises 14 px at 3 to 4.4 s.
- Feeder 3 "Open Feeder": the doors slide apart in 1 s. The potted tree rises 55 px (about 3.4 blocks) at 0.5 to 5 s, with a bounce.

#### Feeder motion

| Feeder | Motion | When it plays |
| --- | --- | --- |
| All feeders | Closed | Only the hatch lid shows. The food waits under the ground |
| Food feeders | Open | The timer fires, and the feeder holds food and has power. Doors slide apart, food rises. Holds its last frame |
| Food feeders | Open loop | Loops while the hatch stays open ("Idle" or "idle(open)") |
| Food feeders | Close | After 5 s with no bite. An empty feeder always closes |
| Live-Bait Feeder | Release | At the set interval, with power, the hatch opens and one animal comes out on the chain |
| All feeders | Fill look | Empty look at an empty gauge, full look when the gauge holds food |

- A carnivore platform rises in one smooth motion, with the meat on it for the whole rise.
- As dinosaurs eat, the meat pieces on the platform disappear one at a time, in step with the food left.
- Feeder 6 has no open loop. It holds its open pose.
- Until the artist delivers the close clip, code plays the open clip in reverse.
- No new bait animal comes out while the last one lives.

#### The hatch

- Every feeder is an in-ground hatch. Only the hatch is a block.
- The renderer draws the shaft and the rising food with no blocks below. No digging and no block clearing.
- The hatch opens on a feeding timer. The player picks the interval on the screen: 2, 5, 10 or 20 min.
- An opening lasts until all animals finish eating. The hatch closes after 5 s with no bite.
- The block shows its fill look.

#### Food

- The player fills a feeder by hand, hopper or pipe, and can do it from outside the paddock.
- The gauge stores the food. An item goes into the gauge when all of its points fit.
- The slots hold the inputs that do not fit as an overflow buffer.
- Herbivore feeders take four food tags:
  - Leaves and saplings.
  - Crops and produce: wheat, carrots, potatoes, beetroot, melon, pumpkin, apples, berries.
  - Grass and ferns, including seagrass and kelp.
  - Hay bales. A hay bale counts as 9 wheat.
- Carnivore feeders take meat of the carnivore diet.
- Other mods' food in the tags counts.

#### Eating together

- A dinosaur eats only when its head touches the food. Each herbivore feeder lifts its food to one height, for the reach of its species.
- Every feeder is shared by all animals of its diet, of every species. One herbivore feeder serves, for example, Triceratops, Parasaurolophus and Gallimimus.
- Animals gather around it and take feeding spots along its open sides.
- The feeder's size and the animals' body widths set how many eat at once.
- The rest wait nearby and take turns: within a group the higher dominance first, then the longest wait.
- A paddock never needs one feeder per animal.

#### Live bait

- **Loading.** The player leads a vanilla animal to the Live-Bait Feeder on a lead and right-clicks the feeder. The feeder stores the animal in an internal pen and counts the animals of each type.
- **Release.** The player sets an interval on the screen: 2, 5, 10 or 20 min. At each interval, one animal comes out on the chain.
- **No other release.** No new animal comes out while the last one lives. No release on hunger or on a redstone signal.
- **Bait by size.** A small carnivore hunts a chicken, a rabbit, a pig or a sheep. A large carnivore also hunts a cow, a horse or a goat.
- **Effect.** The hunt lowers stress and counts as a hunt.

#### Numbers

| Value | Rule |
| --- | --- |
| Gauge | 0 to 100 % |
| Overflow | The 3 × 3 slots |
| Live-bait stress relief | −20 (start value, proposal, lead decides) |
| Eaters at once | One per stretch of open edge = eater's body width + 0.5 blocks |
| Turn limit | 30 s while others wait |
| Wait range | Within 6 blocks |
| Spot claim | Frees after 5 s if the animal has not arrived |
| Feeding timer | 2, 5, 10 or 20 min, picked on the screen |
| Open time | Until all animals finish eating. Then 5 s with no bite closes the hatch |
| Food per bite, gauge points per item | Not set |

- Example: 3 Gallimimus eat at once on one 5.25-block side.

#### Screens

All three screens use the lab GUI style (`processor.png`). Every feeder screen has the timer interval buttons (2, 5, 10, 20 min).

| Screen | Used by | Shows |
| --- | --- | --- |
| Herbivore | All four herbivore heights | 3 × 3 food slots, a green gauge, the food %, "Eating: X of Y" |
| Carnivore | Small and large | 3 × 3 meat slots, a red gauge |
| Live-Bait | Live-Bait Feeder | Pen count per animal type, release interval buttons, the animal on the chain, the next release |

#### Sounds

- Hatch open and close, food lift, bait release (proposal, lead decides).

#### Models and items

- Feeders 1 to 6, each with an empty and a full look and a close clip.
- The Live-Bait Feeder is Feeder 1 with a pole (new art). Code draws the chain from the pole to the animal, like a lead.
- One item per feeder: seven items.

#### Art needed

See Art list → Feeders: models, the Live-Bait pole, empty and full looks, open and close clips, sounds, item sprites, three screens.

#### Today in the code

- One carnivore feeder (Feeder 1) exists with its open clip and its full and empty looks.
- It skips its third slot and does not save its contents. Eating does not raise hunger.
- Its platform does not rise smoothly, and the meat shows only when the platform reaches the top. The meat shows all or nothing, whatever the food left.
- No herbivore or live-bait feeder exists, and no feeder has a screen.

**Engineering:** backlog F3.5.

**Changed since last review:** Every feeder is an in-ground hatch. The old model heights (2.9 to 8.7 blocks) were mostly shaft below the ground. Every feeder screen has timer buttons. Hatch stays open until all animals finish. Each feeder gets a close clip. Code draws the live-bait chain. The carnivore platform rises smoothly with the meat on it. Meat pieces disappear one at a time as dinosaurs eat.

### Park recipes

**Built by:** F3.7.

"Park recipes" lets the player craft every fence, power and feeder block of the park in survival from vanilla materials.

#### At a glance

- **Survival only.** A survival player builds a whole park without creative mode or trades.
- **Crafting table.** Posts, spools, generators, pylons and feeders all come from the crafting table.
- **Feeders.** Each feeder has its own recipe. A taller feeder uses the feeder below it as an ingredient, so it costs more.
- **Creative only.** Only the Creative Fence Remover stays creative only.
- **Advancements.** They mark the first paddock, the first feeder fill, the first live-bait hunt and the first Large Generator.

#### Not in Beta

- Decorative fences.

#### Recipe rules

- Each machine, part and upgrade has a recipe from vanilla materials. No part comes only from loot or trade.
- Posts, Wire Spool and Fence Remover get survival recipes. The original 1.12.2 items came from the creative tab only. This is an approved addition to fence parity.
- The backlog section "Recipes and progression gates" holds every grid. One recipe per feeder.
- The Large Carnivore Feeder uses the Small Carnivore Feeder. Each taller herbivore feeder uses the feeder below it. So a bigger feeder always costs more.
- Copper is the wiring metal. The Wire Spool uses iron and copper and gives 4 per craft.
- The Power Conduit gives 16 per craft.

#### Items

| Group | Items |
| --- | --- |
| Fence | Low post, high post, Wire Spool, Fence Remover, fence switch, Paddock Sign, the gates of F3.3 |
| Power | Large Generator, pylon head |
| Feeders | The seven feeders of F3.5 |
| Creative only | Creative Fence Remover |
| No item | Voltage sign. An empty-hand click hangs it |

- New ids: `small_carnivore_feeder` and `large_carnivore_feeder` replace `carnivore_feeder_one` and `carnivore_feeder_two`.

#### Numbers

- Spool use per fence span: ceil(distance ÷ 20 × post height).
- A pylon cable costs ceil(length ÷ 20) spools.

#### Advancements

- "First paddock": a closed, powered fence loop around a dinosaur.
- First feeder fill.
- First live-bait hunt.
- First Large Generator.

#### Art needed

See Art list → Fences, Power, Feeders (item sprites).

#### Today in the code

- No park item has a recipe.

**Engineering:** backlog F3.7 (park items).

**Changed since last review:** Park recipes approved with changes. Bigger feeders use the smaller feeder as an ingredient. Copper is the wiring metal. Carnivore feeder ids renamed. No voltage sign item.

---

### Fence gates: modern, JP basic, airlock

**Built by:** F3.3.

"Fence gates: modern, JP basic, airlock" is three gates that let the player, animals and vehicles through an electric fence.

#### At a glance

- **JWE modern gate and JP basic gate.** One wide door slides into the panel beside it. Each gate comes in five sizes.
- **Airlock Gate.** A roofed cage with a door set at each end, long enough for a Ford Explorer.
- **Build.** The player crafts and fits each gate part by part, like a lab machine. The two sliding gates start from two normal fence posts, which take the look of the gate during assembly. A Wire Spool strings the fence wires to the gate, and the gate's cables line up with them.
- **Pick a size.** The player picks the size on the panels. Low or High Security posts make the gate low or high.
- **Dye.** A dye colours the door of the modern gate and of the JP basic gate, and a wet sponge clears it. The Airlock Gate takes no dye.
- **Open.** An empty-hand click or a redstone signal opens the door. It opens by itself for a driven vehicle and for a driverless tour.
- **Power.** The door moves only while its fence has power. Power passes through the gate, and the cables above its panels shock.
- **Airlock modes.** One door set at a time, the other set shuts itself, or each set on its own. A sneak-click on the bolt housing switches the mode.
- **Animals.** A powered gate holds every dinosaur. Without power, a Tyrannosaurus, a Triceratops or a Brachiosaurus can break it. No animal opens a gate by itself, but a dinosaur on a pressure plate that is wired to a powered gate opens it (D1006).

#### Sizes

| Size | For | Height | Opening |
| --- | --- | --- | --- |
| A, real size | Both fences | 5.6 blocks | 5 blocks |
| B low | Low Security fence | 3 blocks | 5 blocks |
| B high | High Security fence | 8 blocks | 5 blocks |
| C low | Low Security fence, small | 3 blocks | 2.7 blocks |
| C high | High Security fence, large | 8 blocks | 7.2 blocks |
| Airlock Gate | Both fences | 3.4 blocks | 3.6 blocks |

- The Jeep fits through every gate. The Ford Explorer is too wide for C low.
- Beside a High Security fence, the top 2 wires pass above a size A gate, and the top 5 pass above the Airlock Gate. They stop at the last fence post, or the player strings them over the gate to the next post.

#### Not in Beta

- The other fence and gate designs of the games.

#### Art needed

See Art list → Fences (gate models, gate sounds, gate items).

**Engineering:** backlog F3.3.

**Changed since last review:** New feature.

---

## M4. World and vehicles

M4 fills the world beyond the park and the roads inside it.

- Digsites, paleontologists and Paleo-Illager camps show the player where to dig and give fossils, maps and trades.
- A driven Jeep Wrangler, an FMTV truck and a self-driving Ford Explorer tour carry players through the park.
- A dart gun, transport cages and a flatbed behind the Jeep or the FMTV truck move a sleeping dinosaur to another paddock.
- Other guns are in Beta, but the lead has not picked the kinds, so that feature is blocked.

The milestone ends with a playtest: find a digsite by map, clear an illager site and run a tour loop.

The features: "Digsites, paleontologists, Paleo-Illager sites, maps", "Vehicles: Jeep Wrangler, FMTV truck, Ford Explorer tours", "Guns", "Dinosaur cages: dart gun, seven cages, flatbeds".

### Digsites, paleontologists, Paleo-Illager sites, maps

**Built by:** F4.1 and F4.2.

"Digsites, paleontologists, Paleo-Illager sites, maps" adds digsites with fossil deposits, paleontologist traders and loot, illager-held sites to clear, and maps that lead to them.

#### At a glance

- **Digsite.** Tents around a large exposed fossil deposit, with chests, paleontologist villagers and an iron golem.
- **Paleontologist.** Trades fossils, amber, special pieces, maps, tools and parts for emeralds.
- **Lab worker.** Any lab machine is its workstation, so a paleontologist can also work in the player's lab.
- **Golem joke.** Paleontologists give iron golems fossil pieces, and a golem drops its piece when it dies.
- **Maps.** A map leads to a digsite up to 2,000 blocks away and can name its species. Paleontologists sell most maps. Cartographers and wandering traders also sell them, at a higher price.
- **Illager sites.** Pillagers and vindicators guard some sites and attack on sight. Clearing them gives the site's fossils, chests and machines.

#### Not in Beta

- The item that keeps illagers neutral.
- "Ancient plight".
- The paleobotanist. It ships in Release 1 with the plants.

#### Digsites

- A digsite has a large fossil deposit, paleontologist traders and loot chests.
- Sites range from abandoned and empty to large excavations with machines. Larger sites are rarer and hold more and bigger veins.
- Exposed veins show the fossils of the biome's formation. No broken or half-buried structures.
- Parts: sleeping tents, machine tents, quarries, storage boxes, and exposed bones like the Velociraptor skeleton of the first film. Trailer houses are not in Beta: section 11.3 does not select them, and they wait on the Unassigned backlog.
- A builder of the team makes new digsite structures. The 2020 builds that the board marks as finished are not used.
- A friendly digsite camp has an iron golem.
- A digsite chest holds 1 to 3 fossils, maybe an amber, a pickaxe or a fossil pouch, and a little bread (start values).

#### Paleo-Illager sites

- Some digsites are Paleo-Illager sites. Illagers guard them and attack.
- The guards are a mix of pillagers and vindicators.
- A site is small and poor, or large and rich.
- Clearing it gives fossils, chests and machines.
- A Paleo-Illager site has no golem.

#### Paleontologist

- A new villager profession.
- Any lab machine is its workstation: the Fossil Processor, the Sequencer, the Egg Printer or the Incubator. No new workstation block.
- It lives at digsites and, rarely, in villages.
- A paleontologist lab house appears in villages, in Default, Spruce and Desert styles. The team builder makes it.
- Trades for emeralds: maps, fossils, amber and special pieces (bought and sold), tools, chips, the Hard Drive, the Gold Filter and lab machine parts. The trade table is below.
- About once per in-game day, a paleontologist near a golem gives it one fragmented fossil of a local species. The golem holds it like a poppy and drops it when it dies.
- Soon after a player's first fossil, one paleontologist walks up to that player, usually from out of view. It sells only the digsite maps it can find and leaves after two in-game days. It comes once per player (D721).

#### Maps

- A map leads to a digsite and can name a species. A species map leads to a digsite in a biome where that species' fossils generate.
- Paleontologists are the main sellers.
- Cartographers and wandering traders also sell digsite maps and species maps, at a higher price.

#### Numbers

| Value | Rule |
| --- | --- |
| Map search range | A digsite up to 2,000 blocks away |
| Digsite spacing | 42 chunks, separation 28 (start values; F4.1 also measures 34 and 22, then the lead decides, D997) |
| Hero of the Village gift | 1 to 3 empty test tubes, or 1 empty syringe |
| Trades per level | 2, picked at random from the level's list, as for vanilla villagers |
| Lab house spawn rate | The normal rate of a village house |

#### Paleontologist trades

These are start values that playtests tune.

- Maps cost the vanilla map price. Other goods cost the draft price plus 25 %, rounded up.
- A fossil that a paleontologist sells is of a local species: a species whose fossils generate near the villager.
- A lab machine part trade rolls its part when the trade appears.

| Level | Trades (the player gives → the player gets) |
| --- | --- |
| Novice | 6 fragmented fossils → 1 emerald. 1 emerald → 3 empty test tubes. 2 emeralds → 3 empty syringes. 5 emeralds → 1 fossil pouch |
| Apprentice | 4 poor fossils → 1 emerald. 14 emeralds and a compass → 1 Digsite Map |
| Journeyman | 2 common fossils → 1 emerald. 1 amber → 2 emeralds. 5 emeralds → 1 common fossil. 4 emeralds → 1 Iron Filter |
| Journeyman (parts) | 5 emeralds → 1 Iron Computer Chip. 8 emeralds → 1 Hard Drive. 3 emeralds → 1 lab machine part, or 5 emeralds for a precision part |
| Expert | 1 pristine fossil → 2 emeralds. 21 emeralds and a compass → 1 Species Digsite Map |
| Master | 13 emeralds → 1 pristine fossil. 30 emeralds → 1 pristine special piece. 1 special piece → 5 emeralds. 13 emeralds → 1 amber |
| Master (parts) | 8 emeralds → 1 Gold Computer Chip. 16 emeralds → 1 Diamond Computer Chip. 8 emeralds → 1 Gold Filter |

- **Cartographer.** Its Master list gets one map trade: a Digsite Map for 28 emeralds and a compass, or a Species Digsite Map for 42 emeralds and a compass. 4 uses.
- **Wandering trader.** Its rare list can offer a Digsite Map for 35 emeralds or a Species Digsite Map for 53 emeralds.
- **In the game.** A player with emeralds and no gold can buy the precision parts. So the player can skip the gold gate of the first lab.

#### Screen

- **Dialogue first (D485, proposal, lead decides).** A right-click on a paleontologist opens a short dialogue screen: its greeting and four buttons, Trade, Digsites, Fossils and Goodbye.
    - Trade opens the vanilla trade screen with the same offers.
    - Digsites: a line about digsites and the maps it sells.
    - Fossils: a tip that names one local species and its fossil depth, for example "Tyrannosaurus bones lie in stone between y 40 and 75 around here."
    - Each topic has a few lines, picked at random. Text only, no voice.
    - Vanilla buttons and one new panel sprite, which an agent makes.
- The vanilla trade screen.

#### Sounds

- Villager work sound at a lab machine: none named. Each machine keeps its own sounds (F1.3 to F1.8).

#### Models, skins and items

- Models: digsite pieces, the lab house and the Paleo-Illager camp, built by the team builder. No workstation model: the lab machines serve.
- Paleontologist villager skin: the texture exists in the asset repo (`misc/paleontologist`).
- Paleo-Illager skin: a skin of its own on the vindicator model, drawn by the artist.
- Items: Digsite Map.

#### Art needed

See Art list → Digsites and villagers.

#### Today in the code

- Nothing exists. Digsites, the profession, illager sites and maps have no code.

**Engineering:** backlog F4.1.

### Vehicles: Jeep Wrangler, FMTV truck, Ford Explorer tours

**Built by:** F4.3 and F4.4.

"Vehicles: Jeep Wrangler, FMTV truck, Ford Explorer tours" lets the player drive a Jeep Wrangler and an FMTV truck, and a 1992 Ford Explorer runs park tours on a track that the player lays.

#### At a glance

- **Assembly.** The player builds a vehicle part by part, like a lab machine. Each part shows on the model as it goes on.
- **Body decides.** A Jeep body makes a Jeep. An Explorer body makes a Ford Explorer, which also needs a Tour Computer. A truck chassis makes an FMTV truck, which also takes a cab and a cargo deck.
- **Driving.** The player drives the Jeep or the FMTV truck around the park. A vehicle needs no fuel.
- **Looks.** Dye colours a vehicle and is used up. A Wrench changes its variation: the Jeep has 3, the Explorer 4 and the FMTV truck only 1.
- **Motion.** The wheels turn with the speed, the front wheels steer, and the doors swing open when a player gets in or out.
- **Handling.** Each vehicle drives like a small arcade car. It drifts, jumps off ramps and rides the slipstream of another vehicle. The body rocks on its springs, the headlights light the road at night, and the wipers run in rain and snow.
- **Hits.** At low speed a vehicle pushes mobs and players aside. At high speed it hurts what it hits.
- **Tours.** The player lays a visible road-marker track and sets stops. The Ford Explorer follows the track and stops at each stop. Off the track, the player drives the Explorer by hand.

#### Not in Beta

- Gyrosphere, monorail, aircraft and boats.
- The helicopters and the closed truck with trailer of the asset repo.
- Vehicle damage, wrecks and repair. They come in a later release (D206, Unassigned backlog). The hit rules below stay.
- A Tour Station. The player starts each tour by hand.
- Fuel.
- Spins and rolls in the air.

#### Assembly

- Three vehicles in Beta: the Jeep Wrangler and the FMTV truck (driven), and the 1992 Ford Explorer (tour).
- Order: body, 4 wheels placed one by one, seats. The FMTV truck takes 6 wheels. The Explorer adds a Tour Computer last.
- The body sets the vehicle: Jeep, Explorer or FMTV truck. Wheels and seats serve all three. Only the Explorer takes a Tour Computer.
- The body rests on the ground until it has wheels. A wheel goes on where the player clicks. A see-through ghost of the next part shows while he holds it.
- The body, each wheel and the seats show on the model when placed. The Tour Computer has no model part and shows in the tooltip.
- To take a vehicle back, the player sneaks and uses the Wrench on it while it stands empty: the last part comes off. A few hits break it into all its parts.

#### Variations and colour

- Every variation ships. A Wrench used on an assembled vehicle moves it to its next variation.
- Jeep: 1 roll bar, 2 soft top, 3 open.
- Explorer: 1v roof rack, 2v, 3v, 4v.
- FMTV truck: one variation.
- One key opens and closes the soft top of the Jeep.
- On the Jeep a dye colours the body, and sneak and use colours the stripes. On the FMTV truck it colours the whole camouflage. A wet sponge takes the dye off.

#### Collisions

- **Leaves and vines.** Above 4 blocks per second a driven vehicle breaks natural leaves and vines in its path. Thick leaves cost some speed. A log stops it. Player-placed leaves stay.
- Slow hits push mobs and players aside with no damage. From half of its top speed a vehicle hurts what it hits: 2 hearts, up to 10 hearts at top speed.
- An adult Tyrannosaurus, Triceratops or Brachiosaurus stops a vehicle.
- A parked vehicle is solid in the shape of its model, and a player can walk through its gaps. An adult Triceratops, Tyrannosaurus or Brachiosaurus moves a parked Jeep, and an adult Tyrannosaurus or Brachiosaurus also the FMTV truck. Animals of about the size of a cow or more shove a Jeep a little.
- A vehicle stops at a fence as at a wall. A live fence shocks the driver once, and a gate opens for a driven vehicle (F4.4).
- Two moving vehicles bump and stop. A moving one pushes a parked one slowly ahead.
- Riders take half of the fall damage, and only on falls of more than about 10 blocks.
- In water up to 1 block deep a vehicle drives at half speed. In deeper water it crawls along the bottom.
- Behind a closed roof no bite or punch reaches the riders. Arrows, spit and explosions do.

#### Handling

| Move | How the driver does it | What happens |
| --- | --- | --- |
| Steer | A and D | The vehicle turns only while it rolls, and keeps its speed |
| Drift boost | Hold the handbrake (Space) while steering at speed | The rear slides out and smoke builds. A short drift charges a small boost, a long drift a full one. Let go for the speed burst |
| Burnout start | Hold brake and gas at standstill, then let go of the brake | The rear wheels spin and smoke, and the vehicle leaps off |
| Slipstream | Drive close behind another moving vehicle | After a moment the vehicle gains speed and keeps it for a short time after it pulls out |
| Jump | Drive off a ramp | The nose drops slowly, and W and S shift it a little. A flat landing keeps the speed. A nose-first or tail-first landing costs half of it and does no damage |

- Road, dirt, grass, sand, mud and ice have their own grip and speed.
- A new boost replaces a weaker one. Boosts do not add up.
- A touring Explorer counts as a vehicle to follow. On the tour track the Explorer has none of these moves.
- The server config holds the handling of each vehicle. Each player sets his own keys in the Controls screen.

#### Riders

- One key moves a rider to the next free seat. Riders can shoot, eat and use items from their seat.
- Players stand and ride on the roofs and on the truck's deck.
- The FMTV truck carries goods in 27 slots.
- **Winch:** a key hooks the Jeep's rope onto a tree, a post or another vehicle ahead, and the gas pulls the Jeep out.
- **Radio:** a music disc in a vehicle plays from the moving vehicle.
- **Find my car:** a dot on the locator bar shows the player his parked vehicle.

#### Views and lights

- The driver view is that of a car game: the dashboard stands still, the hands hold the wheel, and the road moves. The outside view follows the vehicle. One key looks back.
- The driver sees his speed as a small number in the corner and as a needle on the dashboard.
- The headlights go on in the dark while somebody drives. They light the road for every player near. A key switches them.

#### Tours

- The Explorer follows a track that the player puts in the road. It stops at each stop and can tour with no driver.
- The track is a visible road-marker block.
- The Explorer stops at stop markers. It also stops and honks for anything on the track.
- At a stop the Explorer plays a chime. Its riders see "Stop 2 of 4" and the stop's name.
- The player names each stop marker in a name field like the anvil's.
- The redstone lamp of a stop marker lights while the Explorer stands at the stop.
- Players can board at any time, also while the Explorer moves.
- A gap in the loaded track stops the tour start, and a gap farther away stops the car there. Both show where the gap is (proposal, lead decides).

#### Numbers

| Value | Rule |
| --- | --- |
| Explorer seats | 4 |
| Jeep seats | 4 (D1180) |
| FMTV truck seats | 2, and standing room on the deck |
| Track speed | 0.25 blocks per tick (estimate, proposal, lead decides) |
| Stop time | Not set (config) |
| Top speed | Jeep 28 blocks per second in 4 s, FMTV truck 20 in 6.5 s |
| Drift | From 40 % of top speed. Small boost after 1 s, full after 2 s: +25 % top speed for 1 s or 2 s |
| Slipstream | Up to 6 blocks behind. After 1.5 s: +15 % top speed, kept for 2 s after leaving |
| Bad landing | More than 30° off the ground slope. The vehicle loses half its speed |

These are start values for the playtest.

#### Animations

- Code drives all motion. No keyframed clips.
- The wheels spin with the speed, and the front wheels steer.
- The doors swing open when a player gets in or out, where the model has door parts.
- The body moves on springs: nose up on the gas, down on the brake, outward in a turn, down on a landing.
- The wipers sweep, the steering wheel turns with the front wheels.

#### Sounds

- Engine idle, drive, start and stop, horn and door, one set for the Jeep and one for the FMTV truck.
- Crash (slow and hard), tyre skid, wheels on dirt, boost, slipstream wind, landing, building parts, winch, drift charge.
- Stop chime of the tour.

#### Effects

- Drift smoke in the colour of the ground, with sparks as the boost charges, and tyre marks that fade in 10 seconds. Hard braking at high speed leaves tyre marks, too. The marks show the tread of the vehicle.
- A running engine shakes the body a little and smokes from the exhaust, more on the gas.
- Short backfire pops from the exhaust on a boost.
- Short wind lines in a slipstream. A dust ring and a short shake on a landing, sparks on a bad one.
- A faint beam in front of the headlights.

#### Models

| Model | Variations | Size (blocks) |
| --- | --- | --- |
| Jeep | 3 | 2.97 × 2.85 × 5.89 (1.4 times its file) |
| Explorer | 4, with and without wheels, plus `Wheels.bbmodel` | About 3.32 × 2.7 to 3.1 × 6.13 |
| FMTV truck | 1, with a group for each wheel and each door | 3.99 × 3.81 × 11.67 |

- The "without wheels" models and the wheels are the basis of the assembly stages.
- The repo models have no chassis, engine or Tour Computer group of their own, so the assembly stages use the body, the wheels and the Explorer cabin only. A developer splits each wheel into a group of its own, with no art change.
- No vehicle has clips.
- Track block and stop marker.

#### Items and recipes

| Item | Recipe |
| --- | --- |
| Wrench | 3 iron on a diagonal and 1 copper |
| Wheel | A slime block and 1 iron. 4 wheels per craft |
| Seats | 5 leather |
| Jeep body | About 10 iron and 1 glass pane |
| Explorer body | About 20 iron, with a block of iron, and 3 glass panes |
| FMTV truck chassis | About 28 iron, with 2 blocks of iron and 2 iron trapdoors (start value, open) |
| FMTV truck cab | 5 iron and 1 glass pane (start value, open) |
| FMTV truck cargo deck | 3 iron and 1 chest (start value, open) |
| Tour Computer | A comparator, 2 redstone and 1 gold |
| Tour track | 6 iron, 1 redstone and 2 smooth stone. 16 per craft, like a powered rail |
| Tour stop marker | A tour track and a redstone lamp |

- Grids: backlog "Recipes and progression gates".

#### Art needed

See Art list → Vehicles.

#### Today in the code

- Nothing exists. Vehicles and the tour track have no code. A driving mock-up shows the handling and the looks: `build/mockups/f4.3/vehicles` on the lead's computer.

**Engineering:** backlog F4.3.

**Changed since last review:** The vehicles drive like real cars, with springs, headlights and wipers. Air tricks are out, and the handling can be configured.

### Guns

**Built by:** F4.7, parked.

"Guns" puts some guns in Beta. The lead has not picked the kinds, so this feature is blocked on D08.

#### At a glance

- **Not decided.** The design doc names three kinds: tranquilizer, stun and capture, and lethal.
- **Blocked.** Do not start until the lead decides D08.
- **Not blocked:** the dart gun. It comes with the cages (F4.5).

#### What is known

- Behaviour: not decided.
- Items: the Guns List names 15 finished guns. The lead picks which ship (D08).
- Models: one model for each gun that ships.
- Ammo: one ammo for each gun kind that ships, for example a dart, a taser cartridge or a shotgun shell (proposal, lead decides).
- Sounds: shot and reload for each gun that ships. Dart and taser hits (proposal, lead decides).

#### Open questions

- D08: which kinds, and which models ship?

#### Art needed

See Art list → Guns (blocked, list only).

#### Today in the code

- Nothing exists.

**Engineering:** backlog F4.7.

---

### Dinosaur cages: dart gun, seven cages, flatbeds

**Built by:** F4.5 and F4.6.

"Dinosaur cages: dart gun, seven cages, flatbeds" lets the player put a dinosaur to sleep, load it into a cage and tow it to another paddock.

#### At a glance

- **Dart.** A dart gun puts a dinosaur to sleep. A heavier animal needs more. It falls asleep 5 to 10 seconds after the last dart that it needs, a Velociraptor first and a Brachiosaurus last. More darts make it a little faster, but from the third extra dart on each one costs a tenth of its health, and it can die (D1259).
- **Load a dinosaur.** The player clicks a sleeping dinosaur beside an open cage, and it moves inside. An awake dinosaur can also walk in on a lead or after food, and the player darts it through the bars.
- **Ride.** The dinosaur lies in the cage in its sleep or rest pose. The player sees it through the bars. It stays asleep while the door is shut.
- **Handle a cage.** An empty-hand click opens and shuts the door. An empty cage can be picked up as an item. A click moves a cage between the ground and the flatbed beside it.
- **Tow.** The cage rides on a flatbed trailer. The Jeep tows the five smaller cages. The FMTV truck (F4.3) tows the large and the cargo cage.
- **Towing feel.** A loaded trailer makes drifts and air tricks extremely hard, but not impossible.
- **Release.** The player opens the door, and the dinosaur wakes and walks out. It is the same animal, with its genes, growth, name and memory of players. It keeps its herd until it has been more than 32 blocks from it for 3 Minecraft days or joins another herd. Let out more than 32 blocks from its old place, it forgets its bed, water, feeders and danger places (D996).

#### Cages

One cage holds one dinosaur. Any dinosaur goes into any cage that it fits, lying down.

| Cage | Outside, W × H × L (blocks) | Made to fit |
| --- | --- | --- |
| Baby stego | 2.2 × 2.3 × 4.0 | Hatchlings |
| Raptor | 3.5 × 3.1 × 5.1 | Velociraptor |
| Para | 4.4 × 5.2 × 7.0 | Gallimimus, when its lying clip exists |
| Trike | 4.0 × 4.0 × 9.0 | Triceratops |
| Stego | 4.6 × 6.0 × 9.0 | Dilophosaurus, when its lying clip exists |
| Large | 5.1 × 5.1 × 13.1 | Tyrannosaurus |
| Cargo | 5.0 × 7.6 × 17.3 | Brachiosaurus, when its narrower lying pose exists |

- An adult Brachiosaurus lies 5.8 blocks wide today, which is wider than the cargo cage.
- The large and the cargo cage are too wide for a gate with a 5-block opening. They pass the C high gate (F3.3).

#### Open questions

- How long does a darted dinosaur sleep in the open?
- How much slower does a vehicle drive with a loaded cage?

#### Not in Beta

- A cage with a dinosaur inside as an inventory item.

#### Art needed

See Art list → Dinosaur cages, and the lying clips of the Brachiosaurus, the Gallimimus and the Dilophosaurus.

**Engineering:** backlog F4.5.

**Changed since last review:** New feature.

---

## Release 1

Release 1 comes after the Beta. This part describes R04. R01 to R06 are described in the Engineering backlog only.

### Taming

**Built by:** R03, R04 and R05.

A calm dinosaur that trusts you can be tamed. Its owner gives it orders, cares for it with keeper tools, and rides three species.

#### At a glance

- **Taming.** A calm animal can be tamed. Then it follows, stays and defends its owner.
- **Trust.** Standing near a calm animal and feeding it by hand build trust. 100 trust tames.
- **Owner tools.** An order wheel, give and release, a call-off key, the Keeper Whistle, a sleeping place and a washable mark.
- **Riding.** The Triceratops, the Gallimimus and the Brachiosaurus (D487).

#### Blocked

- Taming by stun and calming food. It waits on the guns (D08, D486).

#### Open

- An owner on a hatch without sneaking. The R03 task plan writes the rule.
- Riding and mount storage have no full design yet (D487, D761).

#### Taming and trust

- A calm, low-stress animal can be tamed. It does not attack its owner while its stress stays below its stress threshold. A spit already in the air can still hit the owner (D790).

| Activity | Starts when | Ends when |
| --- | --- | --- |
| Tame commands: follow, stay, defend, go there, roam free (D735), guard here | Trust reaches the taming line | Hunger or stress breaks the bond |

- Trust rises while a player is near a calm animal, and hand-feeding gives a big boost. Trust rises only while stress is below 20. A hand-feed counts once per 2 minutes for each animal, and only while its hunger is 75 % or lower. A hit costs that player 20 trust, and for 5 s after a hit that player's care gives no trust (D701, D752).
- An animal that eats from a feeder trusts the last player who filled it by hand a little more. A hopper fill gives none (D495).
- **Feeding to tame.** A hand-feed (F2.23) gives trust once every 2 minutes, and only while the animal is hungry.
- **Stress and the bond.** Taming trust rises only below stress 20 (calm band). In the uneasy band taming trust does not rise. In the stressed band a tame bond ends, and the owner is no longer safe.
- Taming reads stress, not contentment. Contentment has no effect on taming.
- **Memory of each player** (D700). Each animal also keeps trust for each player. Fear does not slow trust. A calm minute near the animal takes away more fear the more it trusts that player (D808).
- **Warning distance** (D702). Its owner gets no warning while its stress stays below its stress threshold. A keeper's "knows well" also needs trust.
- **Startle by surprise** (D704). A player it noticed earlier but cannot see now startles it unless its trust is above 40 % of the taming line. A player it never noticed startles it unless its trust is above 70 %.
- **Tamability gene.** It lowers the trust a player needs to tame it. Trust threshold ÷ (1 + gene %), never below a quarter of the base.
- **Favourite food.** By hand, the favourite and the treat of a carnivore build trust faster.
- **First tamed** (D493). Each species gets its third advancement, first tamed.

#### Orders and owner tools

- The owner can send a tamed animal to a block: it walks there and stays (D496). A tamed animal that falls behind its owner runs to catch up.
- **Tame "stay".** It blocks journeys, social moves and breeding only. The animal may walk to food and water, then it returns to its spot. It may also play keeper tag and fetch near its spot, also at a reached go-there spot, then it returns (D785, D786). It sleeps on its spot.
- **Tame rhythm.** A tame animal keeps its species rhythm. It sleeps in its window and calls. Follow pauses while it sleeps.
- **Meals heal** (D775). A hand-fed meal heals a wounded tame by up to half the food's value. The rest fills hunger. It counts as the feed of those 2 minutes.
- **Asking for help** (D777). When its owner, or a player it trusts, comes back within 16 blocks after a minute away, an animal with an urgent need turns its head to that player and calls once. That player's hover box shows the need, for example "Hungry: needs food", until the need is met or 1 minute passes. No extra trust.
- **Roam free** (D735). The fifth order. The tame joins a herd of its species and lives as a wild member does: it grazes, travels, sleeps and flees with it. It keeps its owner. Alone it gets stressed, and the bond can break as for any tame. Its young are wild.
- **Order wheel** (D782). A click with an empty hand cycles the order. Holding the use key for half a second opens a wheel with the six orders.
- **Give or release** (D719). The owner sneaks and uses an empty hand on the animal: this offers it to the nearest player within 8 blocks, or releases it when nobody is near. A click switches between give and release. A second sneak-use within 5 s confirms. A given animal stays where it stands for its new owner. A released animal is wild again.
- **Call off** (D783). A key (R by default, D1001) makes every animal of the owner within 16 blocks drop its attack target. It leaves that target alone for 1 minute unless the target hurts it, its owner or its young. The key starts no attack.
- **Keeper Whistle** (D784). The owner binds a whistle to one animal. A blow calls it from up to 32 blocks: it walks over on a normal path, then follows. It never teleports and is never stored. It wakes a sleeping animal. The whistle is crafted from 1 bone and 1 iron nugget and can be dyed.
- **Sleeping place** (D781). The owner uses a bed item on a tame to set its sleeping place. On follow or defend, at sleep time, it walks there and sleeps there when the place is within 48 blocks and it can reach it. A roaming tame in a herd uses it only when the place lies inside that night's herd rest area. On stay or go there it sleeps on its spot. By day it follows its order. Setting the place never changes the order, and the place is kept when it is not used.
- **Mark** (D747). The owner puts a coloured mark on its animal with an Animal Marker (16 dye colours, 16 uses). Every player sees it. It lasts 3 in-game days. Water washes it off, rain does not. The owner can rub it off or mark over it. It never touches DNA, eggs or young.
- **Collapse** (D720). A server switch, off by default. With it on, an attack that would kill a tamed animal makes it collapse instead. It lies still for 2 minutes, nothing attacks it, and it drops nothing. Then it stands up with low health. This works once per in-game day. Hunger, thirst, falls, fire, lava and its owner can still kill it. The hover box shows "Collapsed".
- **Weak after a collapse** (D787). A tame that stands up from a collapse cannot sprint for one in-game day, or until full health. The hover box shows "Weak after its collapse: can't run".
- **Item carrying.** A tame animal carries a few items for its owner, like a llama with a chest.
- **Fetch** (D786). A tame with the item-carrying gene brings back an item its owner dropped within 16 blocks, one at a time. A hungry one eats a dropped item of its own diet instead; it brings back any other item. A tame on stay, or at the spot it was sent to with go there, fetches near its spot and walks back after.
- **Keeper tag.** A tame juvenile invites its owner to its chase game once per in-game day. It runs off and waits to be caught, then chases the owner. The game ends after 2 to 4 catches or 12 s with no catch. It gives no trust. A tame on stay plays round its spot and walks back to it. A trial (D785).

#### Owner rules in wild behaviour

- A server switch, on by default, lets tamed dinosaurs attack other players (D488).
- **Breaking off** (D769). On defend, a hit on or by its owner starts a new fight.
- **Cornered Gallimimus** (D711). It never attacks its owner, and the switch for tamed attacks applies.
- **Spit.** A Dilophosaurus does not spit while its owner stands in the line of fire (D790).
- **Reunion** (D751). A young that rejoins its owner after at least 30 s apart also loses stress twice as fast.
- **Bed.** A tame young with a sleeping place set by its owner goes there first, and its companion lies beside it (D781).
- **Giving way.** A tame on stay keeps its place (D765).
- **Standing on a back.** A collapse also slides the player off.

#### Riding

- Riding for the Triceratops, the Gallimimus and the Brachiosaurus (D487). Mount storage is decided with riding (D761).

#### Numbers

| Value | Start value |
| --- | --- |
| Trust to tame | 100, divided by the tamability gene |
| Trust near a calm animal | +1 per minute within 16 blocks |
| Trust from a hand-feed | +10 once per 2 minutes for each animal, while its hunger is 75 % or lower. Its favourite food gives +15 and its treat +20 (D708) |
| Trust decay | −10 per in-game day |
| Trust lost | −20 when that player hits the animal. −5 when that player breaks its feeder, or a tree it eats from, close to it (D701) |
| No trust after a hit | For 5 s after a player hits the animal, that player's care gives no trust (D752) |
| Trust from thrown food | Half the hand-feed value (+5, favourite +7.5, treat +10) to the player who threw or dropped it, when the animal eats it, with the same wait and hunger rules (D776) |
| Trust for defending a tame | +5 to a player who hits an attacker of a tame animal, once per attack. Never for hitting its prey (D779) |

Playtests tune the trust values.

#### Animation

- **Sit.** The sit clip plays for "stay".

#### Art needed

See Art list → Release 1 (R04 rows: mark overlays, keeper tools), each species (Animations: sit).

#### Today in the code

- Taming does not work.

**Engineering:** backlog R03.
