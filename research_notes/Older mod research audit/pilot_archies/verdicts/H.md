# Verdicts, group H: data (recipes, advancements, loot tables, tags, damage types, worldgen, structures)

Plan base: `m1/fossil-to-egg`, up to D930. "Backlog" = `docs/plan/engineering-backlog.md` line. The amber building set (judged at E-652) is a "later" candidate for the park decoration sets (backlog 9113); every recipe, unlock and loot row of that set follows it. Trader, totems, armour and weapons are left out (`docs/codebase-analysis.md` 12.8, report section 3).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| H-001 to H-009, H-050, H-051, H-062, H-078 to H-082, H-101 to H-107 | later | backlog 9113; E-652 | Unassigned backlog (candidates) | Crafting, stonecutter and smelting recipes of the amber building set; vanilla recipe types cover them if the set is built. |
| H-010 to H-048 | not a fit | 12.8 §3; backlog 7990 (vanilla trades) | — | Trader companion trades on a custom recipe type; Nublar's paleontologist uses vanilla villager trades. |
| H-049, H-063, H-064, H-067, H-090, H-099, H-100 | not a fit | 12.8 §3 (totems) | — | Totem recipes. |
| H-052 to H-056, H-058 to H-061, H-066, H-068 to H-077, H-083 to H-089, H-091 to H-098 | not a fit | 12.8 §3; D494 | — | Armour, weapon, bow, claw and arrow recipes. |
| H-057 | not a fit | — | — | Coral stew. |
| H-065 | later | backlog 9063 (a guide book) | Unassigned backlog | Guidebook recipe. |
| H-108 to H-114 | not a fit | D493 ("No defeat step") | — | Kill advancements. |
| H-115 to H-121 | not a fit | D493 | — | Mastery challenges that need a kill and crafted gear. |
| H-122 to H-135, H-170, H-171, H-180, H-197 to H-203 | later | backlog 9113; E-652 | Unassigned backlog (candidates) | Recipe-book unlocks of the amber set. |
| H-136 to H-169, H-172 to H-179, H-182 | not a fit | — | — | Recipe-book unlocks of armour, weapons, totems, coral stew and the horn. |
| H-181 | later | backlog 9063 | Unassigned backlog | Guidebook recipe unlock. |
| H-183 | not a fit | 12.8 §3 | — | Tab root granted on spotting the trader. |
| H-184 to H-190 | later | D727; backlog 9029 | Unassigned backlog (tablet field guide) | "Spotted" advancements from a custom trigger; the field guide fills in from what each player sees. D493's three advancements have no "spot" step. |
| H-191 to H-196 | in plan | D493 | R04, F2.6 | First tamed advancement per species. |
| H-204 to H-209, H-212, H-214, H-220 to H-224 | later | backlog 9113; E-652 | Unassigned backlog (candidates) | Self-drop loot of the amber set. |
| H-210 | in plan | backlog 873 ("Amber ore keeps its own drops") | F1.1 (M1, done) | Amber ore loot with Silk Touch, Fortune and explosion decay; Nublar's amber ore has its own drop rule. |
| H-211, H-215 to H-217, H-226, H-228, H-229 | not a fit | 12.8 §3 | — | Totem loot. |
| H-213, H-218, H-219, H-225, H-227 | not a fit | D893 | — | Egg blocks drop only with Silk Touch; Nublar's placed egg gives the egg item to any player's hit. |
| H-230 to H-236 | not a fit | F1.1 (fresh pieces from a dead dinosaur) | — | Kill drops of fantasy creatures and a boss haul; Nublar's dead dinosaurs give fresh bone pieces under its own rules. |
| H-237, H-238 | plumbing | — | — | Empty loot tables. |
| H-239, H-257 | not a fit | — | — | Arrow damage type and its tags. |
| H-240 | later | backlog 9049 (trace and generic fossils) | Unassigned backlog | Exposed ribcage fossils in deserts and badlands, weathered by a bone processor; vanilla's `minecraft:fossil` feature already places such skeletons, so a Nublar surface fossil would start from it. |
| H-241, H-242 | not a fit | — | — | Craters. |
| H-243 to H-246 | not a fit | D165, D166 | — | Creature dens and sites placed by world generation; Nublar animals come from eggs and have no home site. |
| H-247 | plumbing | — | — | Entity tag of the mod's dinosaurs. |
| H-248 to H-256, H-258 | not a fit | — | — | Fantasy breathing, spawn, hatch, food, totem, weapon, biome, dimension and vibration tags. |
| H-259, H-260 | decision | backlog 9141 (common tags for inputs) | BH.3 (Beta hardening) | Archie's tags its own ore, raw block and gem with `c:` tags. Choice: should Nublar's amber and fossil ores join `c:ores`? Ore-finding mods would then see them, but ore-doubling mods might process them too. |
| H-261 | plumbing | — | — | Mineable and tool-tier tags. |
| H-262 to H-264 | not a fit | — | — | Armour, enchantment and piglin tags. |
| H-265 | improves plan | backlog 8599 (BH.3) | BH.3 (Beta hardening) | A tag for another mod works, but a second copy sits under a wrongly nested `data/data/` path and never loads; BH.3 can add a resource test that fails any data file at a nested `data/data/` or `assets/assets/` path. |
| H-266 | not a fit | — | — | Ground cracks placed by code during an animation. |

## Summary

266 rows.

| Verdict | Rows |
|---|---|
| in plan | 7 |
| improves plan | 1 |
| decision | 2 |
| later | 71 |
| waits for art | 0 |
| not a fit | 181 |
| plumbing | 4 |

### Decisions and improvements, best first

1. H-259, H-260 (decision): should Nublar's amber and fossil ores carry `c:ores`, given ore-doubling mods?
2. H-265 (improves): a resource test that fails data files at a nested `data/data/` or `assets/assets/` path.
