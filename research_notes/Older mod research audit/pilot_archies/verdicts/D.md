# Verdicts, group D: client code (renderers, models, layers, player animation, particles, client roots)

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (F2.2 4609 on, F2.3 4851 on, R04 8756 on), `docs/plan/feature-specs.md` and the old report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. The old research already ruled out three of Astemir's client systems: the Bedrock-format particle runtime, the post-processing effects (D355) and the player animation system (old report section 3).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| D-001 | not a fit | old report section 3 | — | An armour set ability key; armour sets are a different reward loop. |
| D-002 | later | D487 | R04 (Release 1) | Left-click mounted attack; the first research noted two mounted attacks as riding reference. |
| D-003 | later | D487 | R04 (Release 1) | Right-click mounted attack; same. |
| D-004 | plumbing | — | — | Conditional key mapping class. |
| D-005 | plumbing | — | — | Client init order. |
| D-006 | not a fit | old report section 3 | — | Armour renderers. |
| D-007 | not a fit | old report section 3 | — | Armour model layers. |
| D-008 | later | D761 | R04 (Release 1) | Of the four screens only the mount inventory screen has a Nublar use, with mount storage; the others are companion and fantasy screens. |
| D-009 | not a fit | — | — | Totem and amber decor blocks in cutout. |
| D-010 | plumbing | — | — | Packet registration. |
| D-011 | later | backlog 8949 | R04 (Release 1) | Render state for a mounted head yaw; riding. |
| D-012 | plumbing | — | — | Renderer registration. |
| D-013 | not a fit | — | — | Tipped arrow renderer. |
| D-014 | not a fit | D494 | — | Held weapon models; animated in-hand models are decided per item (D494), and no weapon is planned. |
| D-015 to D-021 | not a fit | old report section 3 | — | Player body clips for weapons; the player animation system stays out. |
| D-022 to D-028 | not a fit | old report section 3 | — | Rider body clips per mount; the player animation system stays out, and R04 riding has no rider clips. |
| D-029 | not a fit | backlog 5242 | — | A cube spit model; Nublar's blob is a ragged glob drawn from `spitparticles.png` (D504). |
| D-030 to D-036 | not a fit | old report section 3 | — | Armour models. |
| D-037 to D-042 | not a fit | D494 | — | Animated held weapon models; no weapon is planned and in-hand models are decided per item. |
| D-043 | plumbing | — | — | Model registration. |
| D-044 | plumbing | — | — | Egg model registration. |
| D-045 | plumbing | — | — | Held model registration. |
| D-046 | plumbing | — | — | Layer ids. |
| D-047 | in plan | D812 backlog 4657 | F2.2 (M2) | A full-bright no-cull eyes layer is the planned eyeshine glow layer (vanilla `SpiderEyesLayer` style). |
| D-048 | in plan | backlog 3013, 3031 | F1.9 (M1) | Egg textures by hatch stage are Nublar's three crack stages. |
| D-049 | not a fit | D355 | — | Egg glow with bloom needs post-processing shaders. |
| D-050 | plumbing | — | — | Egg renderer factory. |
| D-051 | later | backlog 8949 | R04 (Release 1) | Camera at the seat point is the R04 riding reference (seat locator, saved camera view). |
| D-052 | not a fit | — | — | Rope from a mount to a boat. |
| D-053 | later | backlog 8949 | R04 (Release 1) | Several passengers on indexed seat points; riding design. |
| D-054 | later | backlog 8949 | R04 (Release 1) | One rider drawn at the saddle seat point; riding design. |
| D-055 | later | backlog 8949 | R04 (Release 1) | Rider head yaw held to 75° and eased back past 135° is a start value for the riding design. |
| D-056 | not a fit | — | — | Nest entity clip. |
| D-057 | in plan | backlog 5242 | F2.3 (M2) | A spit blob with a trail of flecks. |
| D-058 | not a fit | — | — | Thrown block rotation. |
| D-059 to D-063 | not a fit | — | — | Companion renderer, sit pose, head look, held items and shadow. |
| D-064 | not a fit | — | — | Flyer clip set. |
| D-065 | later | backlog 8722 | R02e (Release 1) | Body pitch and roll from flight is Pteranodon banking reference. |
| D-066 | in plan | backlog 5065-5073 | F2.3 (M2) | Head look with per-species yaw and pitch limits and easing. |
| D-067 | later | backlog 8948 | R04 (Release 1) | Saddle bones shown when saddled; only with the riding design. |
| D-068 | not a fit | D176 | — | A code-made sit pose; Nublar plays sit only where the species has its own sit clip (D176), and agents make no new motion (D331). |
| D-069 | later | backlog 8949 | R04 (Release 1) | Seat offsets per saddle state. |
| D-070 | not a fit | — | — | Forced block light on a fantasy flyer. |
| D-071 | in plan | backlog 4452 | F2.1 part B (M2) | Effects start from clip events. |
| D-072 | not a fit | — | — | Sea serpent clip set. |
| D-073 | later | D761 | R04 (Release 1) | Chest bones per storage slot belong to mount storage; the other bones are fantasy. |
| D-074 | later | backlog 8949 | R04 (Release 1) | Seats per saddle state; the victim seat is the grab trick (C-008). |
| D-075 | later | backlog 8949 | R04 (Release 1) | Camera at the rider's seat. |
| D-076 | not a fit | — | — | Sea serpent render settings. |
| D-077 | in plan | backlog 4452; 5065 | F2.1 part B, F2.3 (M2) | Clip events and head look. |
| D-078 | not a fit | — | — | Lushsaur clip set. |
| D-079 | later | D337 backlog 9068 | Unassigned backlog (turn lean) | Roll into turns (max 15°, 0.8, 0.2) is the deferred turn lean; the first research gave these start values. |
| D-080 | not a fit | — | — | Moss, saddle and mace bones. |
| D-081 | in plan | backlog 5077-5082 | F2.3 (M2) | Tail physics chain is the planned tail lag with chained springs. |
| D-082 | in plan | backlog 5065 | F2.3 (M2) | Head look limits; seats are R04. |
| D-083 | in plan | backlog 4452 | F2.1 part B (M2) | Clip event effects. |
| D-084 | in plan | backlog 5064 | F2.3 (M2) | An attack played over a walk by weight is the planned "warning over a slow walk" overlay. |
| D-085 | not a fit | D176 | — | Code sit pose. |
| D-086 | not a fit | — | — | Saddle and dead spear bones. |
| D-087 | decision | none found ("thin", "starv", "body condition") | F2.2 (M2) | Same choice as C-072: a skin change by fullness, done in Nublar as a code tint like the carcass age (D526)? |
| D-088 | not a fit | — | — | Glowing baby texture. |
| D-089 | later | D337 backlog 9068 | Unassigned backlog (turn lean) | Roll into turns (20°, 1.3, 0.3) for a heavy quadruped: a turn lean start value. |
| D-090 | in plan | backlog 4452 | F2.1 part B (M2) | Clip event effects. |
| D-091 | plumbing | — | — | Clip name prefixes. |
| D-092 | later | D337 backlog 9068 | Unassigned backlog (turn lean) | Raptor turn roll (15°, 1.2, 0.3); its sit pose is out (D176). |
| D-093 | plumbing | — | — | Shadow and clip event wiring. |
| D-094 | not a fit | — | — | Boss clip set. |
| D-095 | not a fit | — | — | Wart bones. |
| D-096 | in plan | backlog 4414; 5077 | F2.1 part B (M2) | Leg IK and tail chain are planned. |
| D-097 | not a fit | D355 | — | Bloom glow pulse of a boss. |
| D-098 | later | D337 backlog 9068 | Unassigned backlog (turn lean) | Turn roll values; the rest is boss render setup. |
| D-099 | in plan | backlog 4452 | F2.1 part B (M2) | Clip event effects. |
| D-100 | not a fit | — | — | Climber clip set. |
| D-101 | not a fit | — | — | Wall tilt. |
| D-102 | not a fit | — | — | Held thrown block. |
| D-103 | not a fit | — | — | Claw gear textures. |
| D-104 | later | backlog 8949 | R04 (Release 1) | Archie's rider is drawn at another place than its camera (two offset sets); R04's one seat locator per species should feed both. |
| D-105 | in plan | backlog 4452 | F2.1 part B (M2) | Clip event effects. |
| D-106 | later | backlog 8949 | R04 (Release 1) | A rider that leans into turns (yaw rate × 2, ±45°, eased 0.2) is code only, no player clip; a riding design start value. |
| D-107 | not a fit | old report section 3 | — | Bedrock-format particle emitter files; Nublar uses vanilla particles. |
| D-108 | not a fit | old report section 3 | — | Fantasy emitter files. |
| D-109 | in plan | D357 backlog 5255 | F2.3 (M2) | Ground crumbs from the block under the body use vanilla `TerrainParticle` colours. |
| D-110 | in plan | D760 backlog 5233 | F2.3 (M2) | A held item drawn at a bone is the carried food piece at the mouth point. |
| D-111 | later | backlog 8722 | R02e (Release 1) | Take-off dust. |
| D-112 | in plan | D500 backlog 5223 | F2.3 (M2) | Effects at measured points; the landing burst is R02e. |
| D-113 | in plan | D324 backlog 5199 | F2.3 (M2) | Roar shake. |
| D-114 | in plan | D409 backlog 5142 | F2.3 (M2) | Footstep keys per foot. |
| D-115 | later | backlog 8722 | R02e (Release 1) | Flap and glide sounds. |
| D-116 | in plan | backlog 5250 | F2.3 (M2) | Sleep bubbles at the nostrils. |
| D-117 | not a fit | — | — | Wake-from-burial effect. |
| D-118 | in plan | backlog 5247 | F2.3 (M2) | Splash rings where legs cross the water surface. |
| D-119 | in plan | backlog 5247 | F2.3 (M2) | Splash only at a surface crossing. |
| D-120 | in plan | D500 backlog 5234 | F2.3 (M2) | Roar particles at the mouth; minion and camouflage effects are fantasy. |
| D-121 | not a fit | — | — | Weapon swing shake. |
| D-122 | not a fit | — | — | Rotation shake for items. |
| D-123 | improves plan | D490 backlog 5208; D741 backlog 4210 | F2.3 (M2) | The plan's footstep dip is "stronger for a heavier animal" with no curve; read the F2.1 body mass and use Archie's as the start: reach min(18, 5 + 2√mass), strength clamp(0.4 + log10(1 + 0.2 × mass), 0.4, 3). |
| D-124 | in plan | D404 backlog 5285 | F2.3 (M2) | A body impact adds to the shake. |
| D-125 | in plan | D324 backlog 5199 | F2.3 (M2) | Roar shake with noise. |
| D-126 | not a fit | — | — | Ultrasonic screech shake. |
| D-127 | not a fit | — | — | Explosion shake. |
| D-128 | not a fit | — | — | Burrow particles. |
| D-129 | in plan | backlog 5250 | F2.3 (M2) | Sleep effects. |
| D-130 | in plan | D404 backlog 5273; 5209 | F2.3 (M2) | Stomp dust with shake; young animals' shake is a planned playtest check. |
| D-131 | in plan | D404 backlog 5275 | F2.3 (M2) | Death body impact with shake. |
| D-132 | in plan | backlog 4452 | F2.1 part B (M2) | A sound at a clip event. |
| D-133 | in plan | backlog 5234 | F2.3 (M2) | Roar spit and plant bits from the mouth. |
| D-134 | in plan | D351, D860 backlog 5157-5160 | F2.3 (M2) | Footsteps with pitch jitter and a higher young voice. |
| D-135 | not a fit | — | — | A charge trail with a precedence bug. |
| D-136 | in plan | D514 backlog 5228 | F2.3 (M2) | Snort effects start at the nostrils. |
| D-137 | in plan | D351 backlog 5157 | F2.3 (M2) | Step sound with pitch by age. |
| D-138 | in plan | backlog 5234 | F2.3 (M2) | Eat and drink particles at the mouth. |
| D-139 | in plan | D340, D409 backlog 5252-5259 | F2.3 (M2) | Dust per foot at its footstep key. |
| D-140 | in plan | D404 backlog 5275 | F2.3 (M2) | Death thud shake. |
| D-141 | not a fit | — | — | Silent walking steps are a bug in Archie's; Nublar's walk keys play (5138). |
| D-142 | in plan | backlog 5242 | F2.3 (M2) | Spit trail. |
| D-143 | in plan | backlog 5240 | F2.3 (M2) | Spit effects. |
| D-144 | in plan | D409 backlog 5142 | F2.3 (M2) | Steps with dust and shake; its ignored shake argument is a bug. |
| D-145 | in plan | backlog 5245 | F2.3 (M2) | Air trails on tail swipes. |
| D-146 | not a fit | — | — | Boss blast wind-up. |
| D-147 | later | D491 backlog 9069 | Unassigned backlog | The teal light flash and shockwave are the coloured light flash that waits for own shaders (D491). |
| D-148 | not a fit | — | — | Boss emerge effects. |
| D-149 | in plan | D404 backlog 5275 | F2.3 (M2) | Death dust and shake. |
| D-150 | in plan | D324 backlog 5199 | F2.3 (M2) | Roar shake; tendril puffs are fantasy. |
| D-151 | not a fit | — | — | Tendril listen effects. |
| D-152 | decision | none found ("flies", "insect") | F2.3 (M2) | Should an old carcass (D526 age steps) draw a few fly particles, an agent-made effect sprite (D330)? |
| D-153 | in plan | D351 backlog 5157 | F2.3 (M2) | Step sound and shake for adults. |
| D-154 | in plan | D404 backlog 5275 | F2.3 (M2) | Death thud. |
| D-155 | not a fit | — | — | Climb sounds. |
| D-156 | in plan | backlog 5245; D404 | F2.3 (M2) | Swipe effects at the striking bone and a strike shake. |

## Summary

| Verdict | Count |
|---|---|
| in plan | 45 |
| improves plan | 1 |
| decision | 2 |
| later | 23 |
| waits for art | 0 |
| not a fit | 74 |
| plumbing | 11 |
| **Total** | **156** (shared lines count every ID in their range) |

**Decision rows, best first**

1. D-152: should an old carcass draw a few fly particles (F2.3)?
2. D-087: a skin change by fullness, as a code tint (F2.2); the same choice as C-072.

**Improves plan rows**

1. D-123: the footstep shake reads the F2.1 body mass, with Archie's curve as the start value for reach and strength (F2.3, D490).
