# Species data reference

Each Beta species has one file, `data/projectnublar/species/<species>.json`. The file name is the path of the entity id: `tyrannosaurus_rex.json` holds `projectnublar:tyrannosaurus_rex`. A data pack can replace a file.

The keys sit in blocks, such as `stats` and `group`. Each block has a `_basis` note that names the source of its values. A key that starts with `_` is a note, and the game skips it. Any other unknown key stops the file from loading, also inside an object such as `dominance_weights` or a list entry such as a `sleep_windows` window. Both load-condition keys are allowed at the top level. Fabric reads only `fabric:load_conditions`, and NeoForge reads only `neoforge:conditions`. Each loader ignores the other loader's key. A file whose conditions are met loads with its own values. The keys of `prey_preferences` are free-form clade names. The keys of `fossil.biomes` must match the biome groups listed below. A value that breaks a rule also stops the file from loading. Every number must be finite: a number too large to read, such as `1e400`, reads as infinity and stops the file.

How to read the table:

- Block "root" means the key is at the top of the file, outside a block.
- "Whole number" rejects a fraction: `45.5` is an error, not 45.
- "Read by" names the class that reads the key. `SpeciesReloadListener` loads and checks every file. The other classes read their keys from the loaded record of the dinosaur's species, on the server.
- "planned: <package>" means no code reads the key yet. That work package adds the reader.
- A `carried_over` key keeps a 1.20.1 value under its old name. "until <package>" names the work package that replaces it. "until M2" means no package is named yet.
- The blocks `movement` and `look` are optional. All six Beta files have `look`, and none has `movement` yet.

## Keys

| Key | Block | Type | Rule | Read by |
| --- | --- | --- | --- | --- |
| `entity_type` | root | id | Required. A registered entity type. At most one file for each type; a second file that names the same type does not load | `SpeciesReloadListener` |
| `clade` | root | string | Optional. The key of other species' `prey_preferences` | planned: F2.1 |
| `max_health` | `stats` | number | Required. Not negative | `DinoNeedsUtils` |
| `health_regen_ticks_per_half_heart` | `stats` | whole number | Optional. Not negative. Ticks to heal half a heart (1 health point) for an animal that is left alone; the health regen gene divides it by its factor. Absent: the species does not heal by itself. All six Beta files have it (D922) | `GenomeEffects` (from F1.5b); planned: F2.1, F2.9 |
| `attack_damage` | `stats` | number | Required. Not negative | `DinoNeedsUtils` |
| `defense` | `stats` | number | Required. Not negative. Sets the armour value | `DinoNeedsUtils` |
| `speed` | `stats` | number | Required. 0.05 to 2.0 | planned: F2.1, F2.9 |
| `energy` | `stats` | number | Required. Not negative. The stamina maximum | `DinoNeedsUtils` |
| `hunger` | `stats` | number | Required. Not negative | planned: F2.1, F2.9 |
| `thirst` | `stats` | number | Required. Not negative | planned: F2.1, F2.9 |
| `group_size_min` | `group` | whole number | Required. At most `group_size_max`. In animals | planned: F2.2 |
| `group_size_max` | `group` | whole number | Required. In animals. The group capacity | `JoinGroup` |
| `dominance_weights` | `group` | object: `age`, `size`, `aggression` (numbers) | Required. Each weight 0 to 1, and the three sum to 1 (to 0.001) | `Dominance` |
| `egg_clutch_min` | `breeding` | whole number | Required. At most `egg_clutch_max` | planned: F2.19 |
| `egg_clutch_max` | `breeding` | whole number | Required | planned: F2.19 |
| `hatch_success` | `breeding` | number | Required. 0 to 1. The chance that a nest egg hatches | planned: F2.19 |
| `lab_hatch_success` | `breeding` | number | Required. 0 to 1. The chance that a lab egg hatches | planned: F1.9 |
| `incubation_minutes` | `breeding` | whole number | Required. In minutes | planned: F1.9 |
| `growth_days` | `growth` | whole number | Required. In-game days from hatch to full size | planned: F2.1 |
| `base_height_blocks` | `growth` | number | Required. 0.01 to 15. The adult height, in blocks | `CloneRoll` (the height range of the size roll); planned: F2.1, F2.4 |
| `height_range_min` | `growth` | number | Optional. 0.01 to 15. At most `height_range_max`. The size roll at hatch gives no adult below it: the factor is at least `height_range_min` ÷ `base_height_blocks` | `CloneRoll`; planned: F2.1 |
| `height_range_max` | `growth` | number | Optional. 0.01 to 15. The size roll at hatch gives no adult above it: the factor is at most `height_range_max` ÷ `base_height_blocks` | `CloneRoll`; planned: F2.1 |
| `young_size_ratios` | `growth` | object: `hatchling`, `infant` (numbers) | Required. Fractions of the adult height | planned: F2.1 |
| `gender_size_weights` | `growth` | object: `male`, `female` (numbers) | Optional. The size roll at hatch multiplies the rolled size by the weight of the rolled gender; 1 with no weights | `CloneRoll`; planned: F2.1 |
| `activity_window` | `behaviour` | one of `diurnal`, `nocturnal`, `cathemeral` | Required | `SpeciesData`, `Dinosaur` |
| `sleep_windows` | `behaviour` | list of objects: `start`, `end` (day ticks) | Optional, default empty. A cathemeral species needs it. Each window is inside 0 to 24,000 and starts before it ends | `SpeciesData` (for `Rest`, `HerdNeeds`, `JourneyPolicy`) |
| `shifted_sleep_windows` | `behaviour` | list of objects: `start`, `end` (day ticks) | Optional, default empty. The windows of a diurnal herbivore that the nocturnal gene shifts | planned: F2.9 |
| `call_interval_ticks` | `behaviour` | whole number | Required. Ticks between two calls | planned: F2.15 |
| `stress_threshold` | `behaviour` | whole number | Required | planned: F2.9 |
| `flee_or_stand` | `behaviour` | one of `flees`, `stands`, `stands_or_retreats`, `defends` | Required | planned: F2.18 |
| `personal_space_radius` | `behaviour` | number | Required. In blocks | planned: F2.18 |
| `intelligence_rating_min` | `behaviour` | number | Required. At most `intelligence_rating_max` | planned: F2.18 |
| `intelligence_rating_max` | `behaviour` | number | Required | planned: F2.18 |
| `default_special_gene` | `behaviour` | string | Optional. The gene every animal carries from hatch | planned: F2.17 |
| `tracking_range_chunks` | `behaviour` | whole number | Required. In chunks | planned: F2.1 |
| `follow_range` | `behaviour` | number | Optional. In blocks | planned: F2.18 |
| `view_cone_degrees` | `behaviour` | number | Optional. In degrees | planned: F2.18 |
| `attack_reach` | `behaviour` | number | Optional. In blocks, for the hit tick | planned: F2.5 |
| `walk_speed` | `movement` | number | Optional. In blocks per second | planned: F2.7 |
| `run_speed` | `movement` | number | Optional. In blocks per second | planned: F2.7 |
| `walk_to_run_switch_speed` | `movement` | number | Optional. In blocks per second. The walk becomes a run at this speed | planned: F2.7 |
| `egg_model` | `look` | id | Optional. A registered shell shape. Defaults to `projectnublar:normal` | `EggModels`, `SpeciesValidation`, `SpeciesRegistry` |
| `egg_tint` | `look` | hex colour | Optional. Shell tint in `#RRGGBB`. Defaults to white (`#FFFFFF`) | `SpeciesRegistry`, `EggVisual` |
| `variants` | `look` | list of objects: `id`, `biome_group`, `texture_set` (strings) | Optional, default empty. At most 16 entries. Each text has at most 64 characters, and an `id` has at least 1. No Beta file sets it | `BaseSpecies`, `SpeciesValidation`; drawn from F2.4 |
| `named_variants` | `look` | list of objects (see "Named variants") | Optional, default empty. At most 16 entries. Variants with a name and gene values of their own, which the player picks in the Variant row of the Edit tab. No Beta file sets it | `BaseSpecies`, `SpeciesValidation` |
| `palettes` | `look` | list of objects (see below) | Optional, default empty. At most 96 entries. Each variant and layer can have one entry per sex or one for both. The hatch rolls natural colours for layers with an applicable entry | `CloneRoll`, layer recolour |
| `colour_range` | `look` | number | Optional, default 1.0. 0 to 3. Scales how far each rolled colour lies from its layer's centre: below 1 narrows the species' colours, above 1 widens them | `CloneRoll` |
| `colour_families` | `look` | list of objects (see "Colour families and links") | Optional, default empty. Layers that often hatch in a colour near their lead layer. No Beta file sets it | `ColourUnits`, `SpeciesValidation` |
| `colour_links` | `look` | list of objects (see "Colour families and links") | Optional, default empty. Layers that always follow the colour of another layer. No Beta file sets it | `ColourUnits`, `SpeciesValidation` |
| `diet` | `diet` | id | Required. The diet file, `data/projectnublar/diet/<path>.json` | `Dinosaur` (through `DietReloadListener`) |
| `prey_preferences` | `diet` | object: clade to number | Optional, default empty. The weight of each prey clade. The weights carry no direction yet: an avoided or no-go clade has a positive weight too. A reader must not treat a weight as a preference until the lead decides the format. The T. rex `diet` `_basis` names each card row | planned: F2.1, F2.16 |
| `period` | `fossil` | string | Required. The geological period of the species' fossils. A species without a depth pair needs a configured period band to enter the table | `FossilTable` |
| `depth_min` | `fossil` | whole number | Optional. A y level, may be negative. Give both depth ends or neither. At most `depth_max`. With neither, the species takes its period's band | `FossilTable` |
| `depth_max` | `fossil` | whole number | Optional. The inclusive upper y level, paired with `depth_min` | `FossilTable` |
| `biomes` | `fossil` | object of biome groups to whole percentages | Required. Each percentage is 0 to 100. Fossil placement requires a positive percentage for the origin's group | `FossilTable` |
| `fossil_set` | `fossil` | id string | Optional in the file. The species needs a loaded set to enter the table. All six Beta files use `projectnublar:<species>` | `FossilTable` |
| `amber_weight` | `fossil` | number | Optional. Relative weight for selecting a species from amber. The default is 0. All six Beta files set `0.05` | `FossilTable` |
| `eat_rate_per_day` | `carried_over` | number | Required. Above 0, at most 100: a safety ceiling for the daily need schedule, not a balance value | `DinoNeedsUtils`, `Dinosaur`; until F2.9 |
| `drink_rate_per_day` | `carried_over` | number | Required. Above 0, at most 100: a safety ceiling for the daily need schedule, not a balance value | `DinoNeedsUtils`, `Dinosaur`; until F2.9 |
| `max_days_without_food` | `carried_over` | whole number | Required. At least 1 | `Dinosaur`; until F2.9 |
| `max_days_without_water` | `carried_over` | whole number | Required. At least 1 | `Dinosaur`; until F2.9 |
| `stamina_drain_per_second` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.9 |
| `uncomfortable_threshold` | `carried_over` | number | Required. A fraction of a need's maximum | `DinoNeedsUtils`; until F2.9 |
| `rage_threshold` | `carried_over` | number | Required. A fraction of a need's maximum | `DinoNeedsUtils`, `HerdNeeds`; until F2.9 |
| `can_form_group` | `carried_over` | boolean | Required | `JoinGroup`; until F2.2 |
| `max_social_need` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.9 |
| `taming_trust_threshold` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.18 |
| `vision_quality` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.18 |
| `aggression_level` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.18 |
| `intelligence` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.18 |
| `fertility_chance` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.19 |
| `immunity` | `carried_over` | number | Required | `DinoNeedsUtils`; until M2 (no package named yet) |

The fossil biome groups are `caves`, `hills`, `desert`, `badlands`, `plains`, `forest`, `taiga`, `swamp` and `river`, in priority order. The tag `projectnublar:fossil_group/none` excludes a biome from every group. Amber selection uses species whose depth overlaps the amber's period band and whose `biomes` object gives the amber's group a positive percentage. If no candidate has positive weight, selection falls back to the nearest depth, breaking ties by species id.

## Colour palettes

The `look.palettes` list gives the natural colours of the colour layers. At hatch, the game uses the entries for the rolled sex and the entries for both sexes. For an uncoloured layer with palettes, it picks a palette by weight, then rolls hue, saturation and lightness inside its ranges. It resolves offsets after the palette rolls. A layer with no player colour or applicable roll keeps its texture colour. Albino and melanistic hatches skip the palette roll.

Each entry names a `layer` (the layer's texture name, `base` for the base pass). Omit `variant` for the animal's own set. Set `sex` to `male` or `female`, or omit it for both sexes. Give each entry either a non-empty `palettes` list or an `offset`.

| Key | Type | Rule |
| --- | --- | --- |
| `palettes` | list of objects | Each palette has `hue`, `saturation`, `lightness` and an optional `weight`. An empty list stops the file. A palette with the same three ranges as one before it is left out, and the log gets one warning for the layer |
| `hue` | range of whole numbers | Required in each palette. `[20, 40]`, or one number for a range of one value. Degrees, 0 to 359. The start is at most the end; a red that crosses 0 is two palettes |
| `saturation`, `lightness` | range of whole numbers | Required in each palette. HSL percent, 0 to 100 |
| `weight` | whole number | Optional, default 10. Above 0. A weight of 0 or less stops the file |
| `offset` | object: `from` (a layer name), `hue`, `saturation`, `lightness` (whole numbers) | Shifts the source colour. Hue offset −180 to 180, saturation and lightness offsets −100 to 100. The source must have palettes in the same variant. A sex-specific entry can use a source for its sex or both sexes. A shared entry needs a shared source |
| `median` | object: `saturation`, `lightness` (numbers from 0 to 100) | Optional. The texture layer's median saturation and lightness. The renderer uses these values to apply the colour while keeping the texture detail |

The shipped natural palettes use the measured colour spread of each texture layer, from the 10th to the 90th percentile. The base is measured without the texels that another layer repeats in the same colour. A layer with a median saturation below 12 is near-grey: each of its palettes has one hue, the mean hue of the texels by chroma, and its rolls end at most 2 saturation points from the median after `colour_range`. Palettes of one layer with equal ranges are one palette with the sum of their weights. `tools/palettes/draft_palettes.py` writes `look.palettes` and `look._basis` and keeps the other keys. The Natural button uses the species palettes. The Random button uses any hue with saturation 20 to 35 and lightness 26 to 38.

### Colour families and links

The lists name layers of `look.palettes` by their layer name. A family or a link holds in every variant and sex that has its lead layer. Where the lead is missing, the other layers of the entry are layers like any other.

| Key | List | Type | Rule |
| --- | --- | --- | --- |
| `lead` | `colour_families` | layer name | Required. The layer that the members match. It is not in its own `members` |
| `members` | `colour_families` | list of layer names | Required. At least one |
| `chance` | `colour_families` | number | Optional. 0 to 1. The chance that a member hatches in a colour near the lead's. Default: `colors.family_chance` of the server config |
| `hue_span` | `colour_families` | whole number | Optional. 0 to 180. How far in degrees, each way, the hue of a match can be from the lead's. Default: `colors.family_hue_span` |
| `lead` | `colour_links` | layer name | Required. The layer that the follower follows |
| `follower` | `colour_links` | layer name | Required. It always takes a colour near the lead's |

Each name must be a layer with `palettes`, not a layer with an `offset`. A layer is in one family and in one link at most. A link follower is in no family and leads no link.

A species that lists no family has one by itself: the lead is the layer `base`, else `body`, and the members are all other layers but link followers and offset layers. A species with neither layer has no family. A species that lists a family has only the listed ones.

### A shade for each layer

No two colour layers of an animal may look the same shade. So each species needs palettes that can give every layer of the animal's own set a shade of its own, for each sex. The game checks this at each data pack load, after the other rules. It goes through the layers in this order: family leads, family members, link leads, then the others. An offset layer and a link follower go with the layer that they follow. Each layer takes the first colour of its palettes that is at least `colors.min_difference` (3.5 ΔE00) from the layers before it, on the colour that the game draws. The check tries hues in steps of 5 degrees, saturations in steps of 5 and lightnesses in steps of 2, and both ends of each range. A link follower must have palette colours inside its lead's hue ± `colors.family_hue_span` and lightness ± `colors.lightness_step`.

When a layer finds no colour, the file does not load, and the log names the species, the sex and the layer. When a built-in file of the mod fails with the `colors` values of the server config, the whole game uses the default `colors.min_difference`, `colors.family_hue_span` and `colors.lightness_step` until these values change, and the log gets one line. The game tests the values at each data load and each time the server config loads or changes. At a world start the data packs load before the server config, so the files are checked with the default values first, and again when the config loads with other ones. A later change of the config checks the files at the next `/reload`.

## Named variants

A named variant is a skin set with a name and gene values of its own, for example a Velociraptor with the name `blue`. The player can pick one in the Variant row of the Edit tab at 100 % DNA of the species. A pick puts on the skin set and sets the genes. It uses no edit slot.

```json
"named_variants": [
  {
    "id": "blue",
    "genes": { "aggression": 40, "intelligence": 25, "agility": 10 }
  }
]
```

| Key | Type | Rule |
| --- | --- | --- |
| `id` | string | Required. 1 to 32 characters: small letters, digits and `_`. Once in each file |
| `skin` | string | Optional. The skin set: an `id` of `look.variants`. Without the key, the variant has the species' own set. An empty text or `null` is no `id` and stops the file. Until F2.4 the animal draws its own set with every skin |
| `genes` | object: gene name to number | Required. At least one gene. The percent of each gene, −100 to 100. Only these genes: `aggression`, `intelligence`, `social`, `tamability`, `nocturnal`, `stress_tolerance`, `agility` |

The animal gets each value cut to the range of the gene sliders at 100 % DNA, `editing.slider_range.at_full` in the [server config](config-reference.md). With a range of 30, `40` gives +30 and `-45` gives −30. The log names each gene that the range cuts.

A fault in one entry, or a list that is too long, stops the file from loading.

## Fossil set files

Place a set at `data/<namespace>/fossil_sets/<path>.json` and refer to it with `<namespace>:<path>` in the species file's `fossil.fossil_set`. A data pack can replace a set by providing the same id. The server loads the sets and rebuilds `FossilTable` on data pack reload.

| Key | Type | Rule |
| --- | --- | --- |
| `pieces` | list of objects | Required. Each piece name occurs once. The weights must sum to a positive number at most 2,147,483,647 |
| `piece` | string | Required in each entry. Use the saved name in `FossilPiece` for a piece registered for this species |
| `weight` | whole number | Required in each entry. Relative draw weight from 0 to 2,147,483,647 |
| `quantity_max` | whole number | Required in each entry. Skeleton cluster limit from 1 to 2,147,483,647. `fossils.over_max_chance` controls rolls above the limit |

Keys starting with `_` are notes at the root and inside piece entries. Other unknown keys and invalid values cause the loader to log and omit the set. `FossilTable` omits and logs species with no usable depth, no loaded set or no registered block pieces. An entry with no block for that species keeps its weight. If drawn, its position stays host stone and the table logs a warning about the entry when it rebuilds.

## Keys that are not in the files yet

These keys are in the backlog, but no format is settled. The codec does not know them, so a file that has one does not load.

| Key | Status |
| --- | --- |
| `flee_list` | Not in the codec; added by F2.18 |
| `reach_band` | Not in the codec; added by F2.10 |
| `idle_weights` | Not in the codec; added by F2.3 |

`risk_behaviours` is also outside the species codec. The settings apply to all species and live under `editing.risk_behaviour` in the [server config](config-reference.md).
