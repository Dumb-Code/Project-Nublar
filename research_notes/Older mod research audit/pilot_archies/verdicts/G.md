# Verdicts, group G: blocks, eggs, items, armour, weapons, effects, menus, recipe types, sounds, particles, root files

Plan base: `m1/fossil-to-egg`, up to D930. "Backlog" = `docs/plan/engineering-backlog.md` line. Nublar's lab egg is a placed entity that cracks in 3 stages read from game time and hatches 60 s after placing (F1.9, backlog 2907); a nest egg waits 3 days first (D247). A hatchling is wild (D17). Armour, weapons, totems and the trader are left out (`docs/codebase-analysis.md` 12.8, report section 3).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| G-001, G-002, G-005, G-012, G-032, G-035, G-110, G-112 | plumbing | — | — | Mod id, entrypoint, registration order, translation key constants, block entity types and helpers, default item settings. |
| G-003, G-004, G-008 | not a fit | F4.1 (digsites); D165, D166 | — | Natural spawns of wild creatures in biomes; Nublar's animals come from eggs, not world spawns. |
| G-006, G-007, G-010 | not a fit | — | — | Arrow damage type, sculk vibration game events, fantasy tag sets. |
| G-009 | not a fit | F2.4 (food), F3.1 (fence breakers) | — | Per-creature block tags for breakable, edible and egg ground; Nublar keeps its own tags per feature. |
| G-011 | not a fit | — | — | Totem fuel, claw and edible item tags. |
| G-013 to G-015, G-059 to G-072, G-109 | not a fit | 12.8 §3 (armour sets) | — | Armour materials, stats, set bonuses, abilities, tooltips and cooldowns. |
| G-016 | in plan | D893; backlog 2907 | F1.9 (M1, done) | Egg block that breaks when pushed; Nublar's placed egg is an entity that dinosaurs push, and explosions or attacks destroy it. |
| G-017 | in plan | backlog 2907 ("Shake: 60 s in 3 stages") | F1.9 (M1, done) | Egg stages raised on random ticks, with a crack sound; Nublar reads 3 stages from game time, so every client and a reload agree. |
| G-018 | later | D17, D807 | R04 (Release 1) | The hatchling is tamed to the egg's owner; Nublar's hatchling is wild, and "an owner on a hatch" comes with R04. Its 20-minute baby age is not a fit (F2.1 growth). |
| G-019, G-021, G-024 | not a fit | D247 | — | Hatch gated by a dusk window, sky light or darkness; Nublar's hatch times are fixed. |
| G-020 | later | backlog 2931 (nest bonus that speeds a hatch) | Unassigned backlog | Two adults near the egg triple its hatch chance: reference for the "parents help a hatch" or nest bonus row. |
| G-022 | not a fit | — | — | Lava check scans 1,331 blocks every random tick; a performance trap with a fantasy rule. |
| G-023, G-031, G-033 | not a fit | — | — | Hot egg that burns walkers and carriers, and ember particles. |
| G-025 | in plan | backlog 6300 (nest eggs on a floor block from a tag) | F2.5 (M2) | Egg needs a ground block from a tag. |
| G-026 | in plan | backlog 2907 (space check and action-bar message) | F1.9 (M1, done) | Feedback when an egg cannot hatch where it is placed. |
| G-027 | later | D807 | R04 (Release 1) | The placer owns the egg and the hatchling. |
| G-028, G-029 | not a fit | backlog 2907 | — | Honeycomb pauses an egg and an axe resumes it; Nublar's hatch times are fixed and have no pause. |
| G-030, G-122 | in plan | D893 | F1.9 (M1, done) | A player who takes or breaks an egg gets the egg item back. |
| G-034 | in plan | D895 | F1.9 (M1, done) | Synced hatch action state on the egg; Nublar plays the crack-apart hatch beat. |
| G-036 | decision | see E-388; backlog 2299 | F1.5b (M1) | Amber ore that glows at light 10, gives 3 to 7 XP and sparkles; the same choice as E-388 (should amber ore glint, and should it give XP?). |
| G-037 to G-039 | later | backlog 9113 (park decoration sets) | Unassigned backlog (candidates) | Amber building blocks, chain and lamp; with E-652 an amber set could join the decoration candidates, built from vanilla block families. |
| G-040 to G-045 | not a fit | 12.8 §3 (totems) | — | Totems, their auras and their placement gate. |
| G-046, G-047, G-049, G-050 | not a fit | D499 | — | Fall negation, hunger reduction and tracked effects. |
| G-048 | in plan | D499 | F2.6 (M2) | Dazed adds nausea, slowness and blindness; D499 gives the stomp and close roar a short slow with vanilla effects and a server switch each. |
| G-051, G-053 | not a fit | — | — | Item list and properties of the fantasy mod. |
| G-052 | not a fit | — | — | Coral stew food. |
| G-054 | later | backlog 9063 (a guide book) | Unassigned backlog | Guidebook item that opens the book screen. |
| G-055 | in plan | D496 | F2.6 (M2) | An item sends owned animals to the block the player points at: the planned "go there" command. |
| G-056 | in plan | D784; backlog 8850 | R04 (Release 1) | A horn that calls the player's pets after a long use; the Keeper Whistle calls one bound animal. Its teleport list is not a fit. |
| G-057 | not a fit | — | — | Goat-horn item that calms a fantasy creature. |
| G-058 | not a fit | — | — | Tipped arrow. |
| G-073 to G-085, G-103 to G-108, G-120, G-121 | not a fit | D494; F4.3 (guns blocked) | — | Weapon and bow stats, combos, spins, action timings, config-driven item components and tooltips. |
| G-086 to G-090, G-119 | later | D761, D807 | R04 (Release 1) | Mount menus with saddle, gear and chest slots that open only when saddled: reference for mount storage. The trader menu (G-087) is not a fit. |
| G-091 | not a fit | backlog 7990 (vanilla trade format) | — | Data-driven trade pseudo-recipe; Nublar's paleontologist uses vanilla villager trades. |
| G-092 | not a fit | 12.8 §3 (Bedrock particles) | — | Astemir particle emitter ids. |
| G-093, G-094, G-095, G-113, G-114, G-116 to G-118 | not a fit | "No stand-ins" rule | — | Sound event lists of the fantasy mod (judged one by one in group E). |
| G-115 | decision | see E-575; D499 | F2.6 (M2) | `ear_ringing` plays with the dazed effect; the same choice as E-575. |
| G-096 | plumbing | — | — | Fabric mod metadata. |
| G-097 to G-100 | plumbing | — | — | Access widener and mixin configs (the mixins are judged in group I). |
| G-101 | not a fit | — | — | Stale `pack_format`. |
| G-102 | in plan | backlog 380 (placeholder URLs and the missing logo in `fabric.mod.json`) | M0.P1 (M0) | Metadata asks for an icon file that does not exist; Nublar's plan already fixes its own missing logo. |
| G-111 | plumbing | — | — | Spawn egg items. |

## Summary

122 rows.

| Verdict | Rows |
|---|---|
| in plan | 11 |
| improves plan | 0 |
| decision | 2 |
| later | 13 |
| waits for art | 0 |
| not a fit | 82 |
| plumbing | 14 |

### Decisions and improvements, best first

1. G-036 (decision, same as E-388): should amber ore glint or glow, and give XP?
2. G-115 (decision, same as E-575): an ear ring with the stomp daze.
