# Verdicts, group B: Archie, Sculkraptor, Sculksaur, Chorusoatl

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below) and the old report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. These four mobs are a trader companion, a blind sculk raptor, a sculk boss and an End flyer, so most rows are fantasy; the mechanics under them were judged on merit. Vanilla 26.2 checked through the minecraft-modding tools where a row says so.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| B-001 to B-017 | not a fit | old report section 3; F4.1 backlog 7988 | — | The trader companion (merchant base, singleton, UUID-seeded stock, advancement-gated trades, iron sword) is a different reward loop; Nublar's trader is the vanilla-format paleontologist (F4.1). |
| B-018 | not a fit | — | — | Archie's own attack and hurt clips. |
| B-019 | not a fit | — | — | Archie's gait numbers (a human companion). |
| B-020 | not a fit | — | — | Companion goal list. |
| B-021 | not a fit | — | — | Companion melee that never hits players. |
| B-022 | in plan | backlog 6621, 6628 | F2.6 (M2) | Standing still during a strike is planned for every species. |
| B-023 | plumbing | — | — | Navigation factory. |
| B-024 | not a fit | — | — | Crouch-dependent swim height of a humanoid. |
| B-025 | not a fit | D720 | — | Archie's run-away instead of death; Nublar's tame collapse (D720) is its own rule. |
| B-026 | not a fit | D720 | — | Recovery immunity of the companion; Nublar's downed state is designed in R04. |
| B-027 | not a fit | — | — | Companion refusal and leave. |
| B-028 | not a fit | backlog 4304 | — | Lone despawn; Nublar animals are persistent. |
| B-029 | not a fit | — | — | Companion passive heal. |
| B-030 | not a fit | — | — | Companion chat warning of nearby wild dinosaurs. |
| B-031 | not a fit | — | — | Companion biome hints. |
| B-032 | not a fit | — | — | Companion voiced chat network message. |
| B-033 | not a fit | — | — | Companion crouch pose. |
| B-034 | not a fit | F4.1 backlog 7998 | — | Companion menu; the paleontologist dialogue screen is already planned (D485). |
| B-035 | not a fit | — | — | Companion death override. |
| B-036 | in plan | backlog 8834 | R04 (Release 1) | Follow start and stop distances are set in R04 (7 and 2). |
| B-037 | in plan | backlog 8835 | R04 (Release 1) | Run to catch up, walk when close, with a gap: from the first Archie's research. |
| B-038 | improves plan | backlog 8834 | R04 (Release 1) | R04 says "teleports beyond 18 to a checked spot" but not which spot; use vanilla `TamableAnimal.maybeTeleportTo` / `canTeleportTo` checks (10 tries within ±3, ±1, not beside the owner, walkable, no leaves, box free; checked in 26.2). |
| B-039 | not a fit | — | — | Companion walking away when refused. |
| B-040 | not a fit | — | — | Companion walks to a player with its menu open. |
| B-041 | in plan | backlog 3826 | F2.0, F2.6 (M2) | Fighting back when hurt is the temperament rule; the universal-anger skip is vanilla. |
| B-042 | in plan | backlog 8837 | R04 (Release 1) | Defend mode uses the vanilla tamable pattern, which already excludes creepers, ghasts and the owner's own pets. |
| B-043 | not a fit | — | — | Chorusoatl stats; a fantasy flyer. |
| B-044 | not a fit | — | — | Flyer state enum. |
| B-045 | not a fit | — | — | Chorusoatl clip list and lengths. |
| B-046 | in plan | backlog 6142-6150 (calls and alarms) | F2.5 part B (M2) | The alarm call that brings mates onto the intruder is the planned herd alarm; the push of intruders by a scream is fantasy. |
| B-047 | in plan | backlog 4369 | F2.1 part B (M2) | One hit tick per attack clip with its own sound. |
| B-048 | in plan | backlog 4369 | F2.1 part B (M2) | Same: one hit tick, from the clip marker. |
| B-049 | in plan | backlog 6754-6797 | F2.6 (M2) | The spit fires at a clip tick from a mouth point; the ridden-aim branch is riding. |
| B-050 | later | backlog 8722 | R02e (Release 1) | A bite in flight belongs to the Pteranodon flight design. |
| B-051 | later | backlog 8722 | R02e (Release 1) | Take-off and landing clips are on the R02e clip list (D392). |
| B-052 | later | D392 backlog 8722 | R02e (Release 1) | An air death that falls, then plays a landing death, matches R02e's planned air death clip; the ground death is the F2.1 carcass. |
| B-053 | not a fit | backlog 59 | — | Spawn rolls for baby and take-off; Nublar has no natural spawns. |
| B-054 | not a fit | — | — | A path favour for its own spawn blocks. |
| B-055 | later | backlog 8722 | R02e (Release 1) | Flight pitch from velocity and roll from yaw rate (clamp 60°) are reference for Pteranodon banking. |
| B-056 | later | backlog 8722 | R02e (Release 1) | Land when a downward ray finds ground; reference for the landing-spot scan. |
| B-057 | later | backlog 8722 | R02e (Release 1) | No gravity while flying. |
| B-058 | later | backlog 8722 | R02e (Release 1) | Take-off impulse values. |
| B-059 | later | D487; backlog 8722 | R04 / R02e (Release 1) | Ridden flight physics; only if a flyer is ever ridden (D487 lists ground species only). |
| B-060 | later | backlog 8722 | R02e (Release 1) | Unridden flight and fluid drag values. |
| B-061 | later | D487, D761 | R04 (Release 1) | Owner-only riding, mount speed values and camera distance by age are riding design start values. |
| B-062 | in plan | D757 backlog 4185; 5065 | F2.1 part A, F2.3 (M2) | Per-species turn, look and body values are species data already. |
| B-063 | later | backlog 8722 | R02e (Release 1) | A shorter box in flight. |
| B-064 | in plan | D497 | F2.6 (M2) | A failed feed that makes the animal warn and snap is D497; the 50 % chance taming is replaced by trust (D286). |
| B-065 | in plan | D350; backlog 5119 (F2.3 sounds) | F2.3 (M2) | Own sound events per species with loudness classes. |
| B-066 | in plan | backlog 8833 | R04 (Release 1) | Sit is the stay order. |
| B-067 | in plan | backlog 6267-6300 | F2.5 part B (M2) | Breeding with an egg carrier and laying on matching ground. |
| B-068 | in plan | D730 backlog 6730 | F2.6 (M2) | Animals walk up to a player who holds food they accept. |
| B-069 | in plan | backlog 3758 | F2.0 (M2) | A goal list by priority is the activity ladder. |
| B-070 | not a fit | — | — | Take-off chance seeded per animal. |
| B-071 | improves plan | backlog 4369 | F2.6 (M2) | Weighted attack choice by range (melee 5, ranged 12 to 45, baby ranges smaller) supports the attack-choice rule in A-048. |
| B-072 | later | backlog 8722 | R02e (Release 1) | Air attack values. |
| B-073 | later | backlog 8722 | R02e (Release 1) | Take off when the target is far; Pteranodon flight design. |
| B-074 | in plan | backlog 5965-5983 | F2.5 part A (M2) | Flock following is the planned herd travel. |
| B-075 | later | backlog 8722 | R02e (Release 1) | Air roaming band (25 up, at least 15 over ground) is reference for the height band. |
| B-076 | in plan | D287, D702 | F2.6 (M2) | A player who holds the right food gets no warning; Nublar adds the sneak. |
| B-077 | not a fit | — | — | Sculkraptor stats and Warden base. |
| B-078 | in plan | D387 backlog 6116 | F2.5 part A (M2) | Path costs for fire, cactus and powder snow are planned; Archie's zero fire cost suits a fire-immune mob only. |
| B-079 | not a fit | — | — | Sculkraptor clip list. |
| B-080 | in plan | backlog 6757-6766 | F2.6 (M2) | Spit aim rises by 0.2 × horizontal distance in both; Nublar adds hold fire. |
| B-081 | in plan | backlog 4369 | F2.1 part B (M2) | Hit tick from the clip. |
| B-082 | in plan | backlog 4275 | F2.1 part A (M2) | Nublar keeps a carcass instead of removing the body. |
| B-083 | in plan | backlog 6628 | F2.6 (M2) | No move during a strike. |
| B-084 | in plan | backlog 8833 | R04 (Release 1) | Stay stops the walk and clears the target. |
| B-085 | not a fit | D700 | — | The Warden anger table is replaced by Nublar's per-player fear and familiarity rows. |
| B-086 | not a fit | — | — | Anger and listener save keys of a Warden clone. |
| B-087 | in plan | BD-38 backlog 6601 | F2.6 (M2) | Creative and spectator players are never targets. |
| B-088 | improves plan | backlog 6579-6592; D704 | F2.6 (M2) | A push or touch by an unnoticed player should count as a sure notice (no roll); the plan's detection has no contact case. |
| B-089 | in plan | backlog 6586 | F2.6 (M2) | Sound uses a vanilla `VibrationSystem` listener with a species event tag, a radius and a 40-tick cooldown. |
| B-090 | in plan | D498 | F2.5 part B (M2) | A player near or breaking a nest provokes the parents. |
| B-091 | in plan | backlog 6142-6150 | F2.5 part B (M2) | One member's alarm moves the group. |
| B-092 | in plan | backlog 6649 (stand or retreat) | F2.6 (M2) | A carnivore retreats when its group threat is too small; a pack below its minimum flees. |
| B-093 | in plan | backlog 6576 | F2.6 (M2) | Weapons and hits are loud acts with a higher notice chance. |
| B-094 | not a fit | backlog 6296-6300 | — | A nest built by 4 raptors as a home; Nublar's pair builds the nest and there is no home territory (D165). |
| B-095 | in plan | backlog 3758 | F2.0 (M2) | Prioritised brain activities. |
| B-096 | plumbing | — | — | Memory helper. |
| B-097 | not a fit | — | — | Spawn-block path favour. |
| B-098 | plumbing | — | — | Target memory accessor. |
| B-099 | in plan | backlog 5119 | F2.3 (M2) | Own idle, hurt and death sounds; blocking vibrations like wool is fantasy. |
| B-100 | not a fit | — | — | Sculkraptor gait numbers. |
| B-101 | in plan | backlog 3758 | F2.0 (M2) | Brain with sensors and memories (SmartBrainLib in Nublar). |
| B-102 | in plan | backlog 6714 | F2.6 (M2) | Flee point away from the threat, kept in a memory. |
| B-103 | not a fit | — | — | Sonic screech activity. |
| B-104 | not a fit | — | — | Screech prep. |
| B-105 | in plan | backlog 6229; D499 | F2.5 part B, F2.6 (M2) | The pack waits until all are ready before it strikes (slot fill or call time); the daze is the D499 slowness. The sonic beam is fantasy. |
| B-106 | in plan | backlog 6754 | F2.6 (M2) | A ranged attack only inside a band (Nublar: within 10 blocks, after 20 ticks of sight). |
| B-107 | in plan | backlog 6671 | F2.6 (M2) | Attack cooldown between strikes (20 to 60 ticks). |
| B-108 | in plan | backlog 6649-6675 | F2.6 (M2) | Fight activity with approach, ranged and melee. |
| B-109 | in plan | D713 backlog 6598 | F2.6 (M2) | Repeated noises send one member to check. |
| B-110 | in plan | backlog 3848 | F2.0 (M2) | Sniff is an idle act; anger from sniffing is fantasy. |
| B-111 | in plan | backlog 6579 | F2.6 (M2) | Nearest-entity sensor. |
| B-112 | in plan | D713 | F2.6 (M2) | A disturbance place that expires. |
| B-113 | in plan | backlog 8834; BD-38 backlog 8857 | R04 (Release 1) | Follow with re-path limits is planned. |
| B-114 | in plan | backlog 8837 | R04 (Release 1) | Defend copies the owner's attacker or victim. |
| B-115 | plumbing | — | — | Target-from-anger behaviour. |
| B-116 | not a fit | backlog 6298 | — | A nest entity with one egg; Nublar nests are blocks with egg entities. |
| B-117 | not a fit | — | — | Nest placement by a spawn helper. |
| B-118 | in plan | backlog 6326 | F2.5 part B (M2) | Parents that see a player near their eggs warn and attack. |
| B-119 | not a fit | — | — | A nest only creative players can break. |
| B-120 | not a fit | D17 | — | Taking an unguarded egg to hatch a tame; Nublar hatchlings start wild. |
| B-121 | not a fit | backlog 6299 | — | Nest despawn; Nublar nest blocks stay and are reused. |
| B-122 | not a fit | old report section 3 | — | Boss with weak points. |
| B-123 | in plan | backlog 4351-4356 | F2.1 part B (M2) | Neck and tail hit parts that pass hits to the body. |
| B-124 | not a fit | old report section 3 | — | Wart armour of a boss. |
| B-125 | not a fit | old report section 3 | — | In-wall cancel and boss damage tag. |
| B-126 | not a fit | D700 | — | Warden anger table. |
| B-127 | not a fit | — | — | Boss bar. |
| B-128 | in plan | D488 | F2.6 (M2) | Server switch for wild animals targeting players. |
| B-129 | not a fit | — | — | Emerging from the ground. |
| B-130 | not a fit | — | — | Boss clip list. |
| B-131 | not a fit | — | — | Sonic wave with Darkness. |
| B-132 | in plan | backlog 4369 | F2.1 part B (M2) | Hit tick from the clip. |
| B-133 | in plan | backlog 4369; 6628 | F2.1 part B, F2.6 (M2) | Tail sweep as an arc hit with no turning during the sweep (Brachiosaurus tail whip). |
| B-134 | in plan | backlog 4369 | F2.1 part B (M2) | Hit tick from the clip. |
| B-135 | not a fit | — | — | Bonus damage against sculk. |
| B-136 | in plan | backlog 6621-6640 | F2.6 (M2) | Roar first, then attack, is the threat display. |
| B-137 | plumbing | — | — | Roar target from anger. |
| B-138 | plumbing | — | — | Attack target from anger. |
| B-139 | in plan | D769 backlog 6657 | F2.6 (M2) | A fight with an unreachable target breaks off after 200 ticks with no hit. |
| B-140 | not a fit | D536; backlog 6054 | — | Smashing walls; Nublar animals break only unpowered fences, and large species break logs only when charging. |
| B-141 | not a fit | — | — | Path through walls when enraged. |
| B-142 | in plan | species data | F2.1 part A (M2) | Speeds, turn and gait values per species are species data. |
| B-143 | improves plan | backlog 6579-6592 | F2.6 (M2) | Same as B-088: contact is a sure notice. |
| B-144 | improves plan | backlog 6586; D857 | F2.6 (M2) | Nublar's hearing listener should return true from `VibrationSystem.User.canTriggerAvoidVibration` (as the Warden does, checked in 26.2), so sneaking past a dinosaur counts for vanilla's avoid-vibration advancement. |
| B-145 | in plan | backlog 6576; D716 | F2.6 (M2) | Weapons and hits raise the notice chance; hearing by sound type. |
| B-146 | in plan | backlog 3758 | F2.0 (M2) | Prioritised activities with an idle mix of stroll and wait. |
| B-147 | in plan | backlog 6649 | F2.6 (M2) | Fight activity. |
| B-148 | not a fit | — | — | Boss sonic boom timing. |
| B-149 | improves plan | backlog 4369 | F2.6 (M2) | A 50/50 tail or bite in reach supports the attack-choice rule (A-048). |
| B-150 | in plan | backlog 3848 | F2.0 (M2) | Sniff idle act. |
| B-151 | plumbing | — | — | Dead code. |
| B-152 | in plan | backlog 6579 | F2.6 (M2) | Nearest-entity sensor. |
| B-153 | in plan | D713 | F2.6 (M2) | Disturbance place. |
| B-154 | in plan | backlog 4308 | F2.1 part A (M2) | Prey tables decide targets. |
| B-155 | in plan | backlog 4304 | F2.1 part A (M2) | Persistent, no despawn. |
| B-156 | in plan | backlog 6628 | F2.6 (M2) | No move or turn during strikes. |
| B-157 | in plan | backlog 5119 | F2.3 (M2) | Own sound events. |
| B-158 | not a fit | — | — | Companion crouch hides vibrations. |
| B-159 | not a fit | — | — | No trade sounds. |
| B-160 | not a fit | — | — | No fall damage for a flyer; Nublar ground animals take fall damage. |
| B-161 | not a fit | D335 | — | Two reach values that disagree is a bug in Archie's; Nublar has one `attack_reach` from the striking bone. |
| B-162 | in plan | backlog 3848 | F2.0 (M2) | Idle stroll and wait. |
| B-163 | improves plan | backlog 8834 | R04 (Release 1) | Same as B-038: use vanilla's teleport spot checks. |
| B-164 | improves plan | backlog 6029-6034 | F2.5 part A (M2) | When a new path's node 1 is nearer than node 0 at the same height, start at node 1, so an animal does not step back before it walks off. |
| B-165 | decision | none found ("shield", "disable") | F2.6 (M2) | Should a heavy strike (T. rex bite, Triceratops ram, Brachiosaurus stomp) knock down a raised shield, as an axe does? |
| B-166 | not a fit | — | — | Shadow shrink while emerging. |
| B-167 | plumbing | — | — | Target memory accessor. |

## Summary

| Verdict | Count |
|---|---|
| in plan | 64 |
| improves plan | 8 |
| decision | 1 |
| later | 14 |
| waits for art | 0 |
| not a fit | 72 |
| plumbing | 8 |
| **Total** | **167** (B-001 to B-017 share one line) |

**Decision rows**

1. B-165: should heavy dinosaur strikes disable a raised shield (F2.6)?

**Improves plan rows, best first**

1. B-088 and B-143: contact by an unnoticed player is a sure notice, with no roll (F2.6).
2. B-038 and B-163: the R04 follow teleport uses vanilla `TamableAnimal.canTeleportTo` spot checks (R04).
3. B-144: the hearing listener triggers vanilla's avoid-vibration advancement for a sneaking player (F2.6).
4. B-164: start a new path at node 1 when node 1 is nearer at the same height (F2.5 part A).
5. B-071 and B-149: weighted attack choice by range supports A-048 (F2.6).
