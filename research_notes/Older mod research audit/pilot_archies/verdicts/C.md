# Verdicts, group C: Coralosaur, Lushsaur, Obsidiceratops, Therimoss

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md` and the old report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. The four mobs are a buried sea serpent, a burrowing shelled herbivore, a lava ceratopsian and a wall-climbing biped; the mechanics under them were judged on merit.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| C-001 | not a fit | — | — | Coralosaur stat block. |
| C-002 | not a fit | BD-39 backlog 4197; D485 | — | A health reset that contradicts the stat block is a bug in Archie's; the plan's one max-health wrapper that keeps the missing health already guards this trap. |
| C-003 | in plan | backlog 4347-4353 | F2.1 part B (M2) | Head and tail parts that pass damage to the body; the sinking when buried is fantasy. |
| C-004 | plumbing | — | — | State enum. |
| C-005 | not a fit | — | — | A buried ambush pose that mobs cannot detect. |
| C-006 | not a fit | — | — | A buried serpent that gives water breathing. |
| C-007 | not a fit | backlog 4304 | — | Despawn when no player is near; Nublar animals are persistent. |
| C-008 | later | D532 backlog 9084 (candidates) | Unassigned backlog (prey handling) | Grab a victim by making it ride the attacker is a cheap carry trick for the "grab, shake or throw prey" candidate; it needs an artist clip first (D331). |
| C-009 | later | D532 backlog 9084 | Unassigned backlog (prey handling) | Drag the held victim down; same candidate. |
| C-010 | not a fit | — | — | Burying a victim in sand. |
| C-011 | in plan | backlog 4369 | F2.1 part B (M2) | A bite with one hit tick and reach; the wall smash before it is out (D536). |
| C-012 | not a fit | — | — | Roar that summons Guardian minions. |
| C-013 | not a fit | — | — | Minion spawn spot finder. |
| C-014 | not a fit | — | — | Turning fish hostile by replacing their goals. |
| C-015 | not a fit | — | — | Wake-up that places structures. |
| C-016 | not a fit | — | — | Own structure placement (its break effect fires at one spot: a bug). |
| C-017 | in plan | backlog 6591 (F2.4 wake rules) | F2.4, F2.6 (M2) | Damage wakes a sleeping animal. |
| C-018 | not a fit | backlog 4357, D741 | — | Ignoring 75 % of arrows is an arbitrary immunity; Nublar uses section multipliers and mass-based knockback. |
| C-019 | not a fit | D286 | — | Taming by 5 stews with an unsaved counter (a bug); Nublar's trust is saved per player. |
| C-020 | in plan | backlog 4184 (diet item ids) | F2.4 (M2) | Diet foods come from species data. |
| C-021 | later | D761; backlog 8934 | R04 (Release 1) | Saddle plus chest storage on a mount is mount storage and item carrying. |
| C-022 | later | D487 | R04 (Release 1) | Owner-only riding as an adult; riding design values. |
| C-023 | later | D487 | R04 (Release 1) | Rider primary and special attacks. |
| C-024 | later | backlog 8700 (R02 Mosasaurus) | R02 (Release 1) | Aquatic travel (acceleration 0.25, drag 0.7), the stranded flop and a dolphin trail are reference for the Mosasaurus. |
| C-025 | in plan | species data | F2.1 part A (M2) | Gait and turn values per species. |
| C-026 | in plan | backlog 4275 | F2.1 part A (M2) | Nublar keeps a carcass instead of removing the body. |
| C-027 | in plan | D788 backlog 6734 | F2.6 (M2) | Lead length per species; the harness locator is gear Nublar does not plan. |
| C-028 | in plan | backlog 6628 | F2.6 (M2) | No move or turn during strikes and rests. |
| C-029 | plumbing | — | — | State reset. |
| C-030 | in plan | backlog 5119 | F2.3 (M2) | Own sleep, wake, hurt and death sounds. |
| C-031 | in plan | backlog 3758 | F2.0 (M2) | Goal list by priority is the ladder. |
| C-032 | in plan | backlog 8837; 3826 | F2.6 (M2), R04 | Retaliation and defend mode. |
| C-033 | in plan | backlog 4450 | F2.1 part B (M2) | A clip request fails while an exclusive clip plays. |
| C-034 | not a fit | — | — | Guardian minion. |
| C-035 | not a fit | — | — | Minion name. |
| C-036 | not a fit | — | — | Lushsaur stat block. |
| C-037 | not a fit | D536 | — | A headbutt that breaks blocks; Nublar animals break only unpowered fences, and logs only while charging. |
| C-038 | in plan | backlog 4369 | F2.1 part B (M2) | Bite with a hit tick. |
| C-039 | in plan | backlog 4369, 6628 | F2.1 part B, F2.6 (M2) | Tail swing as an arc hit at a clip tick; reference for the Brachiosaurus tail whip. |
| C-040 | in plan | D499 | F2.6 (M2) | A stomp that slows the player about 2 s. |
| C-041 | not a fit | — | — | A tail mace that regrows. |
| C-042 | in plan | backlog 6636 (Triceratops `roar`, then `ramwindup`) | F2.6 (M2) | Roar as the warning before a charge. |
| C-043 | in plan | backlog 5616 | F2.4 (M2) | Eating a block as sheep do, with `mobGriefing` on. |
| C-044 | not a fit | none found ("shear") | — | Shearing moss off a fantasy back. |
| C-045 | not a fit | — | — | Random burrowing. |
| C-046 | not a fit | — | — | Hiding from raiders by burrowing. |
| C-047 | not a fit | — | — | Hit count to dig out a buried animal. |
| C-048 | not a fit | — | — | Dig cooldown. |
| C-049 | in plan | backlog 6703-6704; 6576 | F2.6 (M2) | A flee species flees a noticed player; sneaking lowers the notice chance. |
| C-050 | in plan | backlog 6627; 6054 | F2.6, F2.5 part A (M2) | Charge details, and large species break plants and logs only while charging. |
| C-051 | in plan | backlog 3758 | F2.0 (M2) | Goal list. |
| C-052 | in plan | backlog 4450 | F2.1 part B (M2) | No-clip gate. |
| C-053 | plumbing | — | — | State enum. |
| C-054 | not a fit | D286 | — | Chance taming after 5 feeds and a mount speed boost. |
| C-055 | in plan | backlog 4919 (get up), 8833 | F2.3 (M2), R04 | Sit-down and get-up clips with the state set by the clip. |
| C-056 | not a fit | — | — | Arrow immunity and a damage cut against named attackers. |
| C-057 | later | D487 | R04 (Release 1) | Riding values. |
| C-058 | in plan | backlog 4347 | F2.1 part B (M2) | Head and tail parts; the buried rules are fantasy. |
| C-059 | plumbing | — | — | Spawn favour and small overrides. |
| C-060 | plumbing | — | — | Save keys. |
| C-061 | in plan | backlog 6267 | F2.5 part B (M2) | Egg carrier flags. |
| C-062 | not a fit | — | — | Obsidiceratops stat block. |
| C-063 | not a fit | — | — | Walking on lava. |
| C-064 | in plan | backlog 3796 (need bands) | F2.0, F2.4 (M2) | A three-step fullness that changes behaviour; Nublar's continuous needs with bands cover it. |
| C-065 | not a fit | — | — | Lava stored in a tame and taken out with buckets. |
| C-066 | in plan | backlog 5644; 5076 | F2.4, F2.3 (M2) | Search for water on a 60-tick step, face it, then drink; Nublar picks drink clip variants by the idle pool rules. |
| C-067 | in plan | D492 | F2.4, F2.6 (M2) | A hungry animal warns sooner and attacks if the player stays (from the first Archie's research). |
| C-068 | in plan | backlog 6627 | F2.6 (M2) | Charge timing; Archie's warn 81 ticks and charge 180 sit near the plan's 7 to 9 s. |
| C-069 | improves plan | backlog 4369 | F2.6 (M2) | Weighted hit and tail by range supports the attack-choice rule (A-048). |
| C-070 | in plan | backlog 4239 | F2.1 part A (M2) | Swim only above the wade depth. |
| C-071 | not a fit | D286 | — | Chance taming by magma blocks. |
| C-072 | decision | none found ("thin", "starv", "body condition") | F2.2 (M2) | Archie's crossfades the skin by fullness; should a starving Nublar animal look worse through a code tint, like the carcass age tint (D526)? |
| C-073 | plumbing | — | — | State enum. |
| C-074 | not a fit | — | — | Lava particles while wading lava. |
| C-075 | later | D487 | R04 (Release 1) | Riding values. |
| C-076 | plumbing | — | — | Save keys. |
| C-077 | not a fit | — | — | Therimoss stat block. |
| C-078 | plumbing | — | — | State enum. |
| C-079 | not a fit | — | — | Wall climbing; no climbing species. |
| C-080 | not a fit | — | — | Climbable surface rule. |
| C-081 | not a fit | D754 | — | Ledge mantle for a climber; Nublar's jumpers use checked jump edges. |
| C-082 | not a fit | — | — | Climb physics. |
| C-083 | in plan | D754 backlog 4266 | F2.1 part A (M2) | A forward leap from a clip tick is the Velociraptor and Gallimimus jump. |
| C-084 | improves plan | BD-36 backlog 5154; 4931 | F2.3 (M2) | Count an animal as in the air only after 6 airborne ticks, and play a landing only after 8; the plan's held calls and the jump/fall clip have no such threshold, so a step down could flicker them. |
| C-085 | decision | D335 backlog 4369 | F2.1 part B, F2.6 (M2) | Nublar allows one hit tick per attack clip; should a combo clip (the Velociraptor `attack 2` claw strikes) land a hit at each strike instead? |
| C-086 | in plan | backlog 4369 | F2.1 part B (M2) | Bite at a hit tick with a reach. |
| C-087 | not a fit | — | — | Throwing a dirt block. |
| C-088 | not a fit | old report section 3 | — | Worn claws gear. |
| C-089 | in plan | backlog 5644; 3894 | F2.4, F2.0 (M2) | Grazing search with shared food sources. |
| C-090 | in plan | backlog 5616 | F2.4 (M2) | The eat clip removes the block. |
| C-091 | in plan | D498 | F2.5 part B, F2.6 (M2) | Breaking a tree the animal eats from near it raises its stress; feast taming is out (D286). |
| C-092 | in plan | backlog 4184 | F2.4 (M2) | Diet items from species data. |
| C-093 | in plan | backlog 3758 | F2.0 (M2) | Goal list. |
| C-094 | in plan | backlog 4919; 8833 | F2.3 (M2), R04 | Sit and stand clips. |
| C-095 | not a fit | — | — | Climb clips. |
| C-096 | in plan | backlog 4347 | F2.1 part B (M2) | Neck parts; riding values are R04. |
| C-097 | plumbing | — | — | Small overrides and save keys. |
| C-098 | later | backlog 8934 | R04 (Release 1) | A carrying tame drops its load on death. |
| C-099 | not a fit | — | — | Nothing to add: vanilla's animal experience drop already applies. |
| C-100 | in plan | backlog 3880 (ambient calls) | F2.0 (M2) | Calls run on a per-species interval. |
| C-101 | not a fit | — | — | Lead only while saddled. |
| C-102 | not a fit | — | — | No suffocation while buried. |
| C-103 | in plan | backlog 4244 | F2.1 part A (M2) | Water does not drag or push a wading animal. |
| C-104 | not a fit | — | — | Breeds only when tamed; Nublar animals breed wild. |
| C-105 | not a fit | — | — | Air refill for `NoAI` mobs. |
| C-106 | later | D532 | Unassigned backlog (prey handling) | Victim reset on dismount, part of the grab trick (C-008). |
| C-107 | not a fit | backlog 59 | — | Spawn check; no natural spawns. |
| C-108 | plumbing | — | — | Save keys. |
| C-109 | in plan | backlog 5066 | F2.3 (M2) | Per-species head turn speed overrides `getHeadRotSpeed`. |
| C-110 | not a fit | — | — | Minion goals. |
| C-111 | not a fit | — | — | Minion persistence. |
| C-112 | in plan | backlog 3826 | F2.0 (M2) | Passive and neutral temperaments never start a fight. |
| C-113 | in plan | D374; old report section 5 | F2.3 (M2) | Ground chips take the texture of the block under the body. |
| C-114 | plumbing | — | — | Synced fields. |
| C-115 | improves plan | BD-36 backlog 5154 | F2.3 (M2) | Same rule as C-084: under 6 airborne ticks counts as grounded for clips. |
| C-116 | plumbing | — | — | Held item mapping. |
| C-117 | in plan | backlog 4354 | F2.1 part B (M2) | Use on a part goes to the parent once. |

## Summary

| Verdict | Count |
|---|---|
| in plan | 44 |
| improves plan | 3 |
| decision | 2 |
| later | 10 |
| waits for art | 0 |
| not a fit | 46 |
| plumbing | 12 |
| **Total** | **117** |

**Decision rows, best first**

1. C-085: may a combo attack clip land more than one hit (Velociraptor claw strikes), or does D335's one hit tick stay (F2.1 part B, F2.6)?
2. C-072: should a starving animal look worse through a code tint, as the carcass age does (F2.2)?

**Improves plan rows, best first**

1. C-084 and C-115: "in the air" needs 6 airborne ticks, and a landing 8, so held calls and the jump/fall clip do not flicker on a step down (F2.3).
2. C-069: weighted attack choice by range supports A-048 (F2.6).
