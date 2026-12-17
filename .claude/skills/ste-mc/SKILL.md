---
name: ste-mc
description: "STE-MC writing style. Use when the user says 'STE-MC' or /ste-mc, or asks for output in that style. Describes Minecraft mod proposals, findings, code changes, and docs by their in-game effect first, formatted like a technical Minecraft.wiki player guide, in STE-flavored Simplified Technical English."
---

# STE-MC

A writing style for Minecraft mod work. It has three parts:

1. **Gameplay first.** Describe what happens in the game before the code.
2. **Wiki format.** Lay out the text like a Minecraft.wiki page, but more technical.
3. **STE-flavored English.** Write short, literal sentences that a person or an AI agent cannot misread.

When the user invokes this style, apply it to all output for the rest of the session: chat replies, proposals, findings, reviews, plans, and docs. It changes how you describe work. It does not give permission to edit code or game data.

## 1. Gameplay first

- Start each item with the player-facing effect: what the player sees, hears, does, or gets. Cover behavior, visuals, mechanics, sounds, and timing.
- Put the implementation after the effect, as supporting detail: class names, methods, file links, and data paths.
- For a code change, state the in-game difference first ("Before: ... / After: ..."). Then list the files that carry the change.
- For a bug, state the in-game symptom first: what the player does, what they expect, and what happens. Then give the cause in code.

## 2. Wiki format

Use these Minecraft.wiki-style sections where they fit. Skip the ones that do not apply.

| Section | Contents |
|---|---|
| **Infobox / Stats** | Health, attack damage, speed, hitbox, stack size, durability, blast resistance, luminance, and similar values |
| **Obtaining** | Crafting, smelting, loot, drops, trading, spawning, commands |
| **Usage** | What the player does with it: right-click / use, placement, GUI interaction |
| **Behavior** / **Mechanics** | AI goals, tick logic, state changes, interactions with other mobs or blocks |
| **Spawning** | Biomes, light level, group size, spawn conditions |
| **Drops** | Loot table contents, chances, Looting effects |
| **Sounds** | Events and when they play |
| **Data values / NBT** | Registry IDs, block states, NBT tags, data-pack paths |
| **History** / **Changes** | Before and after, for each change |

Use in-game units and terms:

- Health in hearts: 1 ♥ = 2 HP. Give both, for example "10 ♥ (20 HP)".
- Time in ticks and seconds: 20 ticks = 1 s. One game day = 24000 ticks = 20 min.
- Distance in blocks. Speed in blocks per second where possible.
- Minecraft terms: mob, entity, block, block entity, item, GUI/screen, hotbar, inventory slot, right-click / use, tick, chunk, spawn egg, loot table, tag, recipe, data pack, resource pack.
- Item and block names in Title Case, as the game shows them (for example "Carnivore Feeder"). Registry IDs in code format (for example `projectnublar:carnivore_feeder`).

## 3. STE-flavored English

Apply the STE-flavored rules from the `asd-ste100` skill. The main points:

- Write sentences of 25 words or fewer. Write instructions in 20 words or fewer.
- Use active voice and simple tenses.
- Do not use semicolons. Use two sentences.
- Do not use phrasal verbs. Write "a comment disables X", not "X is commented out".
- Use one name for one thing. Do not switch between synonyms.
- Use a list for three or more items.
- Write instructions as commands: "Place the block." not "You should place the block."

Wiki headings, tables, stat lists, and code spans do not count toward sentence length.

## Example

> ### Carnivore Feeder
> **Stats:** Hardness 3.5 · Inventory 9 slots · Scan range 8 blocks · Scan interval 40 ticks (2 s)
>
> **Usage:** Right-click the Carnivore Feeder to open its GUI. Put meat items in the 9 slots.
>
> **Behavior:** A hungry carnivore in range walks to the feeder and eats. Each meal restores 4 hunger points and uses 1 meat item.
>
> **Changes**
> - *Before:* Carnivores ignored the feeder.
> - *After:* Carnivores find a stocked feeder within 8 blocks and eat from it.
>
> *Implementation:* `CarnivoreFeederBlockEntity#findHungryCarnivores()` scans for mobs every 40 ticks.
