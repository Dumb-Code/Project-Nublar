# <Species name>

<One or two sentences: what the player meets. The in-game effect comes first.>

## In the game

- <What it eats, and what it hunts.>
- <When it runs.>
- <How small the hatchling is, and how long it grows.>
- <Which unpowered fences it breaks.>

## Stat box

An adult with no gene for size, speed or strength. The test `SpeciesPagesTest` compares these rows with the species file and the code.

| Value | Number | Source |
| --- | --- | --- |
| Health | <health> (<health ÷ 2> hearts) | `stats.max_health` |
| Attack damage | <damage> (<damage ÷ 2> hearts) | `stats.attack_damage` |
| Hitbox (width × height) | <width> × <height> blocks | `<Species class>`: `BOX_WIDTH`, `BOX_HEIGHT` |
| Walk speed | <speed> blocks per second | `movement.walk_speed` |
| Run speed | <speed> blocks per second | `movement.run_speed` |
| Group size | <least> to <most> animals | `group.group_size_min`, `group.group_size_max` |
| Growth | <days> in-game days | `growth.growth_days` |
| Adult mass | <mass> kg | `body.adult_mass_kg` |
| Fence height that its body needs | above <step height> blocks | `MassRules.stepHeight` of `MOVEMENT_BOX_HEIGHT`, or `movement.adult_step_height_blocks` when the file has it |
| Fence height that its jump needs | above 2 blocks, or: no jump | `movement.two_block_jump` |
| Unpowered fences that it breaks | none, or: Low Security only, or: Low Security and High Security | D536 |

Data: `common/src/main/resources/data/projectnublar/species/<species>.json`. The meaning of each key: `docs/species-data-reference.md`.

## How to use this template

1. Copy this file to `docs/species/<species>.md`. The name is that of the species file. Leave this part out.
2. Fill each row of the stat box from its source. Keep the rows, their names and their order.
3. Write a whole mass with a comma after the thousands, such as 3,820 kg. Write no zeros at the end of a number: 4, not 4.0.
4. The row "Fence height that its body needs" is the step height. A fence that is higher holds the animal while it walks. The row for the jump counts for a species with `two_block_jump`.
5. Write only what the files and the code of the project say. Write no facts about the real animal.
6. Add the species to `SpeciesPagesTest`.
