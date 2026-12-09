# Book of Dragons and FAUNA Engine: designs D1 to D13

Date: 2026-12-08. Status: updated to the lead's answers of 2026-12-08; companion to `reports/Book of Dragons and FAUNA Engine for the plan.md`, which lists each decision. This file is the single source for the designs. Nothing here is in the plan yet.

Each design gives what the player sees, state, update steps as pseudo-code in Nublar's own architecture, start values with their source, data and config keys, tests, cost at 100 animals, and what not to copy. The pseudo-code is Nublar's own design; none of it is the mods' code. A value marked "Nublar's own" is a start value for playtest, not a measurement.

Review state: Codex (Astra, xhigh) reviewed D1 to D9 twice before the lead's answers (notes 09 and 10 in `research_notes/Book of Dragons and FAUNA Engine/`), then checked all thirteen designs against the answers (note 12: 54 findings, 6 blockers). All 54 were verified and fixed; none was rejected. That last fix round has not been re-checked.

| Design | Package | Decisions it carries |
|---|---|---|
| D1 Keeper memory, and fear of non-player attackers | F2.6, F2.5 | P1, P1a, P1b, P2, P3, P4, P27, I8 |
| D2 Flee and stand as a group | F2.5, F2.6 | P8, P9, I1 |
| D3 Holding a target | F2.4, F2.5, F2.6 | P10, I2 |
| D4 Hunt approach per individual | F2.5 | P7, P26 |
| D5 Gene-scaled values | F2.0 | P21, P24, P25, I3 |
| D6 Readable reasons and food likes | F2.0, F2.6, F2.1 | P6, P13, I4 |
| D7 Wounds with effect | F2.6, F2.1, F2.3 | P5 |
| D8 Spreading work across a herd | F2.1, F2.2, F2.3, BH.1 | P20, I5 |
| D9 Field guide | Unassigned backlog, with the tablet | B1 |
| D10 Senses: sight score, hearing ranges, noise investigation | F2.6 | P11, P14, P15, P22, P23 |
| D11 Giving and releasing a tamed animal | F2.6 | P17 |
| D12 Collapse and recovery for a tamed animal | F2.6 | P18 |
| D13 Three small rules: spit immunity, clone colours, paleontologist visit | F2.6, F1.5, F4.1 | P12, P16, P19 |

Still open for the lead:
- D1: should a standing species play its warning display at an animal it remembers as an attacker? Until answered, it only turns to face it.
- D10: does any positive Nocturnal gene value remove the darkness term, or only +50 % and above? And does −50 % or below give a cathemeral carnivore the full term? Until answered, any positive value removes it and zero or negative values leave the species term.
- D13: when spit blindness ends early by milk or by the player's death, does the "twice the time blind" immunity apply? Until answered, every early end counts like a wash.

Left for the task plans (none needs a lead decision):
- Unset species values: `view_cone_degrees`, `follow_range` and the new `hearing` value (D10). Until set: no angle penalty, sight range from the follow-range attribute, hearing 1.0.
- The "go there" order needs a block-target input other than sneak-use, which D11 takes.
- Favourite and treat for the three herbivores wait for their plant diet tags (D6).
- Pack and herd ids are not saved; after a restart a fear row moves to the new pack when a stored attacker is seen again, else it fades into wariness of the species (D1).
- D13 needs the body layer named in the species palette data, and assumes a visiting paleontologist keeps its profession with no workstation; check both when built.
- D299 (cube cut) stays behind its profile gate and D328 (skip leg IK when not drawn) stays pending (D8).

### D1. Keeper memory: what one animal feels about one player, and about the packs that hurt it
Package: F2.6 (with the F2.5 group, the F2.0 `StartleWatch` in `DinoOneShots` and D10's pure sight queries `visual(o, t)` and `sees(o, t)`; D1's calls to them never start a detection roll and never write a Debug Stick line; "noticed this episode" reads the awareness roll's result). Replaces the BL F2.6 "Reputation" bullet and the `PLAYER_REPUTATION` memory with a row per player. Decided (lead, 2026-12-08):
- P1: fear and familiarity per player beside trust; fear fades while the player is away; fear does not slow trust. Adds to D163, D286, D495.
- P1a: harm costs trust: −20 for a hit by that player, −5 for breaking its feeder or eaten tree in its space. Changes D286, D498.
- P1b: the warning and flee line follows the player, 0.5 to 1.5 × personal space, both ways. Changes D165, D218, D287, D492. D102 (aggressive mood) and the stress limit on owner safety stay as named branches.
- P2: every group member that sees a player hurt a mate or its young fears that player, a quarter of a direct hit, doubled for its own young; D10 `sees()`; no group attack. Adds to D63.
- P3: at the 6-block crossing a player in view never startles it; one noticed earlier this episode startles it unless trust > 40 % of the threshold; an unnoticed one unless > 70 %. Changes the FS F2.0 "startled at 6" row for players.
- P4: an adverse-only people prior from forgotten rows, at most 20 starting fear.
- P27: fear of non-player attackers (part J). Adds to D63, D438, D521 and also meets D60 and the BL F2.5 12-block stalker line: a seen waiting ambusher or stalker of a remembered key is a threat inside 12 × scale.
- P27, species prior (lead, 2026-12-08: "the strangers prior, as wariness of a species that hurt it before"): a dropped pack or species row adds to an adverse-only prior for that species, capped at 20 like the people prior (part L).
Still open:
1. P27 says a standing animal "warns" a feared pack sooner, but the plan's warning display is for players only. Should a standing animal play its warning display (no attack) at a remembered non-player attacker inside the grown radius? Until answered: it faces that attacker (the D63 standing reaction) inside the grown radius, with no display.

**What the plan already has.** Trust per player (D163, D286), the hand-filling keeper of a feeder (D495), herd alarms (D63), stress and a parent attack when its things break (D498), the place where it was hurt or a mate died (D61). This design adds a lasting fear of an identified player, pack or species that harmed the animal or a mate it saw, and a familiarity that decides how long it remembers a player.

**In game.** A daily keeper walks up to a raptor without a screech; a stranger gets one at 6 blocks; a player who hit it hard is warned at about 8. A Triceratops that saw a hard hit on a mate warns that player from up to 8.8 blocks; repeated harm takes the line to 12. A Gallimimus herd that saw a raptor pack attack runs from that pack sooner when it sees one of them waiting, and a raptor first seen inside 6 blocks startles the herd.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `KeeperBook` | UUID → `KeeperRow` | saved on the animal (NBT `KeeperBook`); server only; game-thread-only class |
| `trustCenti` | int, hundredths, 0..100 × the animal's tame threshold (`trust_to_tame` ÷ tamability, D286, D112) | row |
| `trustStamp`, `lastNearSample` | long game time | row |
| `trustNearTicks`, `famNearTicks` | int 0..1,199 | row |
| `fearBase`, `fearAnchor`, `fearCause` | float 0..100, long, byte HIT / WITNESS / WITNESS_YOUNG / BREAK / STARTLE / PRIOR (D6 reads it) | row |
| `familiarity` | int 0..100, never falls | row |
| `lastSeen` | long, last tick `sees(animal, player)` was true; `NEVER` (Long.MIN_VALUE) until the first | row |
| `peoplePrior`, `priorAnchor` | float −20..0, long | saved on the animal |
| `ThreatBook` | ≤ 8 rows: key (GROUP id + type + ≤ 4 attacker UUIDs, or TYPE), `fearBase`, `fearAnchor`, `lastSeen` | saved on the animal (NBT `ThreatBook`) |
| `speciesPrior` | ≤ 8 entries: entity type → (prior float −20..0, anchor long) | saved on the animal (in `ThreatBook`) |
| witness queue | per level FIFO of incidents: victim group, impacts (attacker id, UUID, key, victim id, victim's parents, sev), candidates; plus an entity id → pending-incident count map for every attacker and victim in the queue | server, not saved |
Every write clamps. Formulas sit in a pure `KeeperRules` class. "Optional row" = trust 0 and not the owner.

**Update.**
```
A. Presence. F2.6 player sight sensor, every 20 ticks, first due phased by entity id.
   For each player inside taming.near_radius (16) from the sensor's range query, seen or not (lead):
     elapsed = (now - lastNearSample <= 40) ? now - lastNearSample : 0;  lastNearSample = now
     famNearTicks += elapsed; at 1,200: familiarity += 1, famNearTicks -= 1,200;
       if stress >= 20: record STALLED_STRESS for p (D6)
     if stress < 20: trustNearTicks += elapsed; at 1,200: trustNearTicks -= 1,200, awardTrust(p, 1),
       fearBase -= calm_fear_step * (1 + calm_trust_boost * trust/cap)
   sighting(row) for each player with `sees(animal, player)`: if lastSeen != NEVER and now - lastSeen > 40:
     fearBase = fearNow (read with the old lastSeen), fearAnchor = now; then lastSeen = now.
B. awardTrust(p, amount): if stress >= 20 → record STALLED_STRESS, gain 0 (D163, all three paths); else
   trustCenti = min(cap*100, trustNow + 100*amount). If the animal is wild and this gain takes p from below
   the threshold to it, the animal tames to p and D493 "first tamed" is granted to p (the only place).
C. Reads (pure). fearNow = fearBase * fear_kept_per_day ^ (max(0, now - max(fearAnchor, lastSeen))/24000),
   lastSeen NEVER counts as fearAnchor. trustNow = max(0, trustCenti - 1000 * whole days since trustStamp);
   a write stores it and advances trustStamp by the consumed days.
D. Player events (server, in arrival order). Every fear change first re-anchors fear.
   accepted hand-feed (one result from the D6 resolver: player, food class): awardTrust(p, taming.feed_trust
     × class factor); fear -= feed_fear_relief; familiarity += feed_familiarity. Nothing else awards it.
   feeder meal, last hand-filler (D495, animal-wide cooldown): awardTrust(filler, taming.feeder_trust)
   hurt by p (direct or projectile owner), once per hurt event with its final outcome:
     sev = min(1, dmg / (0.25 * maxHealth)), 1 if killed; fear += hit_fear(sev) = 20 + 60*sev;
     familiarity += hit_familiarity; trust -= hit_trust_loss; record the impact (part E)
   p breaks its feeder or eaten tree in its space: fear += break_fear; trust -= break_trust_loss
   p breaks its nest block or own egg: fear += nest_break_fear (D498 stress step and parent attack unchanged)
E. Witnesses (players and part J alike). Each hurt by an attacker on a member of a group, or on a young
   animal with parents, records one impact. At the end of the tick, one incident per victim group: the
   impacts, and the candidates (members plus the victims' parents, each once).
   The queue runs at witness.checks_per_tick sight tests per level per tick, oldest incident first,
   starting in the hit tick itself, resumable; a busy tick only delays awards.
   A killing blow is never lost:
   - Urgent incident: a hit that kills the victim (`die()` ran), or whose attacker dies or is removed in
     the same tick, is tested in full in the hit tick, ahead of the queue and outside the budget. Bound:
     one victim group, at most G candidates (group_max plus the victims' parents), two `sees()` per
     candidate and impact.
   - Flush: when an entity with a pending count > 0 dies (`die()`) or is about to leave the level
     (despawn, discard, unload: NeoForge `EntityLeaveLevelEvent`, Fabric `ServerEntityEvents.ENTITY_UNLOAD`,
     both fired while it is still in the level), every pending test of its incidents runs at once, in
     that call, outside the budget. An impact not yet built into an incident is built and tested then.
   - Gone: an incident whose attacker or victim is no longer in the level when its turn comes awards
     nothing and is dropped, with no error; a gone candidate is skipped. Death and despawn always flush
     first, so this happens only through a chunk unload, where the other party or the candidates may
     leave the level before the flushed entity.
   For candidate W, per attacker key, impacts in falling sev, skipping impacts where W is the victim:
     W saw it if sees(W, attacker) AND sees(W, victim) at the tick the test runs (D10; its ray goes through
     the vanilla per-tick sight cache; sound and thermal notice do not count). The first seen impact
     gives the award. A test that runs after the hit tick reads the entities where they are then.
   Award, once per (W, attacker key) per incident: fear += round(witness_share × hit_fear(sev)) ×
     (W is a parent of that victim ? 2 : 1); cause WITNESS or WITNESS_YOUNG. No alarm (the hurt writes the
     F2.5 panic timer, D63). No attack: fear only moves the line of part G.
F. Player startle (P3). StartleWatch.inside(id) is still called for every threat inside 6 blocks. At a
   player's crossing: `sees(animal, p)` now → no startle; else a live awareness episode for p that existed before
   this check's roll → startle if trust ≤ 40 % of the cap; else → startle if trust ≤ 70 %. Computed in
   integer hundredths. On a startle: fear += startle_fear × surprise, surprise = (1 - knew) × (1 - trust/cap),
   knew 0.5 or 0. The clip plays only where the Art list marks `startled` Done (Velociraptor, Nublar model);
   else no clip and the flee or warning starts at once.
G. ReactionRule.resolve(animal, entity) → (radius r, exempt). Warning start and cancel, the attack, the flee
   start and D6 read it; D2's player-facing branches read it too.
   player: r = personal_space × clamp(1 + 0.5*fearNow/100 - 0.5*known/100, 0.5, 1.5), known =
     min(100*trust/cap, familiarity). Exempt: the owner while stress < stress_threshold (BL F2.6 owner
     safety); known >= 60, fear < 10 and stress < 20; D287 (calm, sneaking, its food in hand). Branch D102:
     in the aggressive mood a standing species warns at its notice range, as decided, not at r. D492's
     hungry factor applies after this rule. A warning starts when a noticed, non-exempt player is inside r
     and cancels outside r or follow range.
   non-player with a ThreatBook row: r = the species rule's own distance for that entity (the 12-block
     stalker line, also for a seen waiting ambusher of that key; personal space otherwise) ×
     (1 + threat_memory.effect × 0.5 × fearNow/100), applied once. Flee species: the existing flee path
     starts inside r. Standing species: still open 1. No attack target, no prey-list change. An entity
     whose key has no row uses fearNow = −(its type's species priorNow) (part L), else the species rule. Young, eggs, nests: unchanged.
H. People prior. priorNow = prior × 0.85^((now - priorAnchor)/24000). On an optional-row drop:
   c = clamp(round((trust - fear) × familiarity/100/3), -5, 0); store (clamp(priorNow + c, -cap, 0), now).
   A new row reads fearBase = min(prior cap, -priorNow), cause PRIOR. The cap is at most 20 and is applied
   on insert, on load and after a config change.
I. Keeping players. Rows with trust > 0 and the owner row sit outside the cap (D286 holds; such a row
   reaches trust 0 after ceil(trust / trust_decay_per_day) days away). Optional rows: at most max_rows.
   Once per 24,000 ticks per animal (phased by id), after each insert and on load: drop optional rows with
   away >= away_days and familiarity < keep_familiarity; over the cap evict lowest familiarity, then oldest
   lastSeen, then UUID. The cap runs after the write; a lower cap trims only optional rows.
J. Non-player attackers (ThreatBook). A row is made only by harm: hurt by an animal (a Nublar dinosaur or a
   vanilla Animal) or a hostile mob (Enemy), direct or projectile owner, any group included, or a part E
   award for such an attacker. Key: the attacker's F2.5 group id (with its type and up to 4 attacker UUIDs)
   when it has a group, else its entity type. Fear += hit_fear(sev) when hurt, the part E award when it
   saw; same fading, same sighting rule as part A with `sees(animal, entity)`. Match: an entity in a group matches only a row of that
   group id; if the stored group id no longer exists (restart, split) and the entity's UUID is stored, the
   row re-keys to its current group; an unmatched retired row fades and leaves by the cap. An ungrouped
   entity matches its TYPE row. Reads only when a sensor already lists the entity, skipped when the book
   is empty. At most 8 rows (also trimmed on load and after a config change), oldest lastSeen out;
   a row that leaves (cap or fade below 1) feeds part L.
K. Predator startle (P27). DinoOneShots, every 10 ticks, over the existing sensor output: keep the ids of
   threats (DinoOneShots.isThreat, non-player) with `sees(animal, t)` at the previous check. Per threat, once:
   `sees` now, not before, and inside 6 → surprise startle; else entering 6 (StartleWatch) → approach
   startle. One shared 400-tick cooldown. The book is not read: the first encounter counts.
L. Species prior (P27). priorNow = prior × 0.85^((now - anchor)/24000), per entity type. When a ThreatBook
   row of type T leaves: c = clamp(-round(fearNow/3), -prior_per_drop, 0); store (clamp(priorNow(T) + c,
   -prior_cap, 0), now) together. A new row of type T starts at fearBase = -priorNow(T) before its first
   gain; an entity of type T with no matching row reads it in part G. The entry never makes a type start
   friendlier. At most 8 entries, oldest anchor out. prior_cap is at most 20 and is re-applied on insert,
   on load and after a config change.
```

**How part J fits the decided rules.** Unchanged: prey, avoid and never-attack lists (D438) and the D520 prey score (a hunter never reads fear); the flee list's members; the stand-or-retreat ratio and its re-check (D13, D523; fear never enters threat); the danger place (D61); the failed-target ring; the stalk end on notice (D521); the herd alarm (D63), which a startle still writes. Changed in reach only: D60 ambush and the 12-block stalker line, for remembered keys (header). Balance: prey that survived an ambush is harder to ambush again by that pack or species, if it sees the ambusher waiting; `threat_memory.effect` (0..1) scales that down in playtest.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Calm-minute trust, hand-feed base, feeder, decay | +1, `taming.feed_trust` 10, +2, −10 | trust per 1,200 eligible ticks / feed / meal / day, all behind stress < 20 | Taming speed, as decided | D163, D286, D495 |
| Hit and break trust loss | 20, 5 | trust | Harm undoes taming | P1a |
| Calm fear relief | 2 × (1 + 4 × trust/cap) | fear per calm minute | A trusted keeper calms a fright faster | Nublar's own; the mod eases fear 0.02 × (1 + 4 × like) per 1,200 ticks (SocialBookTuning.java:7-9, 19; SocialBook.java:449-458), a different input |
| Hand-feed fear relief, familiarity | 10, 5 | fear, points | One feed undoes a startle | relief Nublar's own (the mod: kindness 0.08, melt 1.25, SocialBook.java:367-387); familiarity `acts.note.familiarity` 0.05 |
| Calm-minute familiarity | 1 | per 1,200 ticks within 16 blocks | Keep line after 20 minutes near | Nublar's own |
| Hit severity | dmg ÷ (0.25 × max health), cap 1 | 0..1 | A sword hit on a raptor is severe | TouchSense.java:10-16 |
| Hit fear, familiarity | 20 + 60 × sev, 5 | fear, points | One hard hit is remembered | Nublar's own (the mod learns 0.5 of a blow, `acts.blow.learned`) |
| Witness fear | 0.25 × hit fear (5..20); × 2 for a parent of the victim | fear | Mates remember who hurt one of them | 0.25: `acts.witness.learned`; applied to the victim's hit fear and × 2: Nublar's own (P2). The mod sets RIVAL or ATTACKS at min(1, max(same-type intensity, 0.4 + dmg ÷ max health)) for an identified attacker and victim (Bend.java:148-150; Knowledge.java:1024-1052) |
| Witness sight tests | 512 | per level per tick | Delays a witness; killing blows and flushes run outside it; only a chunk unload drops one | Nublar's own |
| Break fear | 10 (feeder, tree), 30 (nest, egg) | fear | Wrecking its things is remembered | Nublar's own |
| Fear kept per day away | 0.85 | factor | Fear 80 is 58 after 2 days away | `memory.feeling_kept_per_day` (SocialBook.java:170-181) |
| Away days, keep familiarity, optional player rows | 2, 20, 32 | days, points, rows | A passer-by is forgotten | `memory.away_days`, `kept_line` 0.2, `recent_rows` (SocialBook.java:541-581) |
| Return gap, presence gap | 40, 40 | ticks | | Nublar's own (2 sensor periods) |
| Line scale, keeper line | 0.5..1.5, known 60 and fear < 10 | factor, points | Raptor (6): keeper 3, stranger 6, feared 9 blocks | P1b range; terms Nublar's own |
| Startle trust lines, startle fear | 40 %, 70 %, 10 × surprise | of the cap, fear | | P3; fear `acts.surprise.learned` 0.1. The mod's ring is 8 blocks (`knowledge.startle_ring`), reference only |
| People prior per row, cap, divisor, wear | −5, ≤ 20, 3, 0.85/day | fear | | P4 cap; divisor `social.kind_acquaintances` 3; rest Nublar's own |
| Threat rows, effect | 8, 1.0 | rows, 0..1 | Reaction distance × 1.0..1.5 toward a remembered key | P27 |
| Species prior per drop, cap, divisor, wear, entries | −5, ≤ 20, 3, 0.85/day, 8 | fear, entries | A stranger pack of a species that hurt it is met up to 1.1 × farther | P27 (cap as P4); divisor `social.kind_acquaintances` 3; rest Nublar's own |

**Data and config keys.** No species key (reads `personal_space_radius`, `flee_or_stand`, `follow_range`, `stress_threshold`). TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `keeper_memory.max_rows`, `.away_days`, `.keep_familiarity` | int, double, int | 4..128, 0.5..30, 0..100 | 32, 2, 20 |
| `keeper_memory.fear_kept_per_day`, `.calm_fear_step`, `.calm_trust_boost` | double, int, double | 0..1, 0..20, 0..10 | 0.85, 2, 4 |
| `keeper_memory.feed_fear_relief`, `.feed_familiarity`, `.hit_familiarity` | int | 0..100 | 10, 5, 5 |
| `keeper_memory.hit_fear_base`, `.hit_fear_scale`, `.break_fear`, `.nest_break_fear` | int | 0..100 | 20, 60, 10, 30 |
| `keeper_memory.hit_trust_loss`, `.break_trust_loss` | int | 0..100 | 20, 5 |
| `keeper_memory.witness_share`, `.witness_young_factor`, `.witness_checks_per_tick` | double, double, int | 0..1, 1..4, 16..4,096 | 0.25, 2, 512 |
| `keeper_memory.line_min`, `.line_max`, `.keeper_known`, `.keeper_max_fear` | double, double, int, int | 0.1..1, 1..3, 0..100, 0..100 | 0.5, 1.5, 60, 10 |
| `keeper_memory.people_prior_cap`, `.people_prior_per_row` | int | 0..20, 0..20 | 20, 5 |
| `startle.surprise_fear` | int | 0..100 | 10 |
| `threat_memory.max_rows`, `.effect` | int, double | 1..8, 0..1 | 8, 1.0 |
| `threat_memory.prior_cap`, `.prior_per_drop` | int | 0..20, 0..20 | 20, 5 |

**Tests.** Each asserts the change happened before any bound.
- Unit `KeeperRules`: fear 80, two reads at day 2 → both 58; 2 days unseen, then two sightings 20 ticks apart → 58 after each, for a player row and a threat row; a row never seen anchors on fearAnchor; trust 50 read at day 3 → 20; presence 1,199 ticks → no gain, 1,200 → +1; a 60-tick gap adds 0; prior −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with prior −50 or a config cap of 50 → a stranger starts at 20.
- Unit `KeeperBook`: cap 4 with 5 keepers of trust > 0 → all 5 kept; a save with the owner last reloads with the owner and ≤ 32 optional rows; a new row that gains trust in its first write is not evicted.
- GameTest: a calm keeper behind a wall within 16 blocks gains +1 trust per 1,200 ticks and lastSeen does not change; at stress 25 trust stays and familiarity rises; a stressed animal eats from its keeper's feeder → trust unchanged, calm → +2.
- GameTest: a treat hand-feed → trust +20 exactly once; with `taming.feed_trust` 8 → +16; two uses in one tick → one feed; two players inside 2,400 ticks → only the first gains.
- GameTest: tamability −50 % → trust passes 100 and tames at its threshold; D493 granted once, to that player.
- GameTest: a hit costs the player 20 trust; a feeder break 5; each once.
- GameTest: Gallimimus herd of 6, one hit: 3 members that see attacker and victim gain 0.25 × the victim's hit fear; one behind a wall, one asleep, and one that sees the attacker but not the victim behind a wall gain 0.
- GameTest: one tick, five hits on five members at separate places: a member that saw only the fifth hit is credited for it; a struck member credited for another member's hit it saw, never its own; a parent of a hit young gets × 2, a non-parent that saw the same hit × 1.
- GameTest: a Triceratops witness of a hard hit (fear 20) warns the attacker at 8.5 blocks (inside 8.8) and cancels at 8.9; a keeper with known 60 and fear 0 walks to 4 blocks unwarned; a sneaking stranger with food is not warned (D287); the owner at stress above the threshold is warned; in the aggressive mood a standing animal warns the feared player outside its scaled radius (D102).
- GameTest, P3: a player in view enters 6 blocks → no startle; the tick after the player leaves sight (episode live) → startle at trust 40 %, none at 41 %; never noticed → startle at 70 %, none at 71 % (checked without the placeholder Gallimimus `startled` clip: herd alarm and flight).
- GameTest: a stranger with familiarity 10 and trust 0 is gone after the 2-day sweep; familiarity 30 is kept with fear × 0.72.
- GameTest, part J: pack A bites a Gallimimus for 8 (sev 0.8, fear 68) → one row for pack A; a stalking raptor of uninvolved pack B at 14 blocks → no flight; one of pack A → flight (12 × 1.34 = 16.1); effect 0 → no flight from either. After a restart, the stored biter is seen → the row re-keys to its new group; pack B still unmatched. A split leaves the row with the half that keeps the group id.
- GameTest, ambush: the same ambush with pack A (remembered), pack B and effect 0: the waiting pack A ambusher seen at 14 blocks → the prey flees before the spring; pack B and effect 0 → the spring at 6 and a predator startle.
- GameTest, part K: a raptor seen at 10 that walks to 4 → one approach startle; a raptor first revealed at 4 from behind a wall → one surprise startle, with an empty ThreatBook; a remembered Triceratops attacker revealed at 4 → no startle; a pig revealed at 4 → none.
- GameTest, standing route: a Triceratops hurt by a zombie (TYPE row; zombies have no group) faces a zombie between its base and grown radius and stops facing it outside; a skeleton (no row) at that distance → no reaction; effect 0 → no reaction beyond the base radius.
- GameTest: nine attacker keys → 8 rows, oldest out; an iron golem's hit makes no row.
- Unit `KeeperRules`, part L: a pack row of fear 60 leaves → raptor prior −5 (capped per drop); five such drops → −20, never lower; −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with −50 or a config cap of 50 → −20 on load.
- GameTest, part L: after pack A's row leaves, a stalking raptor of uninvolved pack C at 12.2 blocks → flight (line 12 × 1.025 = 12.3 with prior −5); at 12.4 → none; a zombie at that distance → no change; a new row for pack C starts at fear 5 before its hit; effect 0 → no flight.
- GameTest: `/projectnublar debug roundtrip` keeps KeeperBook and ThreatBook (D391).
- GameTest: a one-hit kill of a Gallimimus in front of its herd of 12, with the queue pre-filled beyond 512 tests: in that tick every member with `sees()` of attacker and victim has its witness fear, the others none. A hard hit queued behind a full queue, then a fatal second hit on the same victim 10 ticks later: the first incident's awards arrive in the second hit's tick, once each. A chunk unload with a queued incident: no award, no error, the queue and the count map empty.
- GameTest, cost: a herd of 100 Gallimimus (`group_max` raised for the test); in one tick a player, a raptor pack and a zombie hit 30 members: the test computes the expected awards from the fixture geometry; assert those awards > 0 and exact, each (witness, key) once, then that the queue drains within ceil(tests / 512) ticks, ≤ 32 optional player rows and ≤ 8 threat rows per animal, 0 KeeperBook payloads. Timing measured apart (JFR).

**Cost.** Rows are per player, per attacking group or per attacker type, never per individual of a group or per herd mate. Averages over a full sensor period for the 5-player fixture, phased by entity id (ids sharing a phase bunch into one tick): 100 animals hold ≤ 500 trust or optional player rows and ≤ 800 threat rows and ≤ 800 species-prior entries (≈ 110 KB heap); 25 player-row updates per tick; threat lookups ≤ 8 per listed entity per scan, only for entities a sensor already found, none for an empty book. Witness work per incident: candidates C × (distinct attackers + impacts scanned) `sees()` calls (at most one ray per new pair per tick, through the vanilla sight cache); awards ≤ C × distinct keys. Worst case, a whole herd of 100 hit in one tick: about 2 × 100 × 100 = 20,000 tests, spread at 512 per tick over 40 ticks; awards arrive late, none lost except through a chunk unload. Unbudgeted work: an urgent incident or a flush costs at most 2 × G `sees()` per impact in its group (G = 100 for the test herd: 198 calls for a one-hit kill, one tick); the worst unbudgeted tick is a sweep or explosion that kills k members of one herd, ≤ 2 × G × k calls, rays capped at one per (candidate, entity) pair by the sight cache, so ≤ G × (k + attackers) rays. No packets.

**Do not copy.**
- The mod's witness has no cone or sleep check and a kill uses another ray (Perception.java:130-137, FaunaWorldEvents.java:186-191): here a witness needs `sees()` of both attacker and victim.
- The mod keeps one opinion per individual it meets and never evicts visible ones (Knowledge.java:2037-2051): here non-players are one row per group or type, 8 at most.
- The mod's per-kind sum has no decay (SocialBook.java:58-115): here the species prior is adverse-only, capped at 20 and worn 0.85 per day.

### D2. Flee and stand as a group: no-way-out test, shared flee heading, herd defence
Package: F2.6 (Flee or stand, Lost sight and fleeing), F2.5 part A (herd steering) and part B (Calls and alarms). Serves or changes: D523 (gives "an animal with no flee path" its test; BL F2.6 "These never retreat" bullet); D13, D63, D485, D488 (served, unchanged); D218 (changed for the adult Gallimimus, P9); PFC section 7 question 3 and PFC section 5 "Coordinated flight" (settled, P8).
Decided (lead, 2026-12-08):
- P8: a fleeing herd runs on one shared heading from the start; each animal's own escape is the fallback when its shared path is blocked. Settles PFC question 3. The front, rear, blocked-route and leader-lost scenes still run and must pass. `ai.flee.herd_heading` stays as a switch, on by default.
- P9: after 3 failed escape paths in a row, a cornered adult Gallimimus may kick or bite a threat inside reaction range, behind the existing target switches (D488, owner safety). Young of every species never do. Changes D218 for the adult Gallimimus only. "In a row" has no time window: only an escape, a new threat or the end of that flight resets it.
- The D523 failed-escape test (I1) is unchanged.

**In game.** A surprised Gallimimus herd runs as one body. It turns along a fence that blocks its line. An animal whose line would pass the threat breaks off on its own escape. An adult Gallimimus trapped in a corner of a small pen fails three escapes, then kicks the threat that comes inside its reaction range (`attack1`/`attack2` "Cornered defence", Art Done). A young one keeps trying to flee. A raptor that retreats from a T. rex into a dead end turns and fights on, and retreats when a way opens.

**Assumptions.** (1) One escape attempt is one flee point (BL "Lost sight and fleeing": 16 blocks, re-pick on arrival or every 20 ticks) plus its walk, including any stuck-ladder rungs on that walk. (2) Shared flight uses the existing context steering and adds no path per member. (3) Collective retaliation is not in this design: it would change D13. "Herd defence" means a standing herd stands (D485), a cornered fighter fights on, and a cornered adult Gallimimus defends itself. (4) Flight needs no clip. Gallimimus walk and run are "Needs conversion" and its startled clip is a placeholder (Art). Flight plays whatever the ordinary `MovementGait` selector has, and tests check state and motion, not clips. (5) "Reaction range" is the radius of D1's `ReactionRule.resolve` for that threat: the player branch (P1b: 0.5 to 1.5 × personal space, with its exemptions) or the non-player branch (species rule distance, grown by a ThreatBook row).

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `FLEE_FAILS` | record (threat UUID, episode id, count 0..K, firstFail long game time) | server memory. D523: expiry `fail_window_ticks` after firstFail. P9: no timer; cleared with that threat's AVOID episode |
| `DEFENDING` | unit | server memory, set and cleared by part 2b; AVOID does not run while it is present |
| `CORNERED` | record (opponent UUID, fight episode id, retestDue long game time) | server memory, expiry `cornered_hold_ticks`; held past expiry while a retest is DELAYED |
| retreat candidate | path + (opponent UUID, fight episode id) | field on the fight behaviour, not saved; dropped on any opponent or activity change |
| `FLEE_MODE` | enum SHARED / OWN, set to SHARED on joining a flight | server memory, expires with `AVOID_TARGET` |
| `DinoGroup.flight` | incident (source UUID), H (unit x, z), last source position Vec3, until and lastStep (long game time) | group field, server only, not saved; cleared on flight end |
| `behaviour.cornered_defence` | boolean | species JSON; true only in `gallimimus.json` |
Nothing is synced. The Debug Stick line adds "cornered".

**Update.**
```
// 1. Escape result. AVOID activity, flee behaviour. Each attempt ends with exactly one terminal result:
//    ESCAPED   path end and walk both gain >= min_gain_blocks of distance from the threat
//    FAILED    no flee point; no path; path gain < min_gain_blocks; or the walk ends stuck after its last ladder rung
//    DELAYED   the path budget, the J16 throttle or FallbackBudget refused the search: attempt stays open, retried next tick
//    CANCELLED activity changed, the threat changed or left: no result
// Counting runs for a D523 retreat from a fight (episode = fight episode; failures count only inside
// fail_window_ticks from the first), and for AVOID of an adult Gallimimus (P9; episode = the AVOID episode
// of that threat, from AVOID_TARGET set to cleared; no window). Never for a young animal's AVOID.
// DELAYED neither counts nor resets.
on FAILED:  if FLEE_FAILS.threat != threat or its episode differs: FLEE_FAILS = (threat, episode, 0, now)
            count += 1; next attempt due at now + retry_ticks
            if count >= fail_count: CORNERED = (threat, episode, now + retest_ticks); clear FLEE_FAILS
on ESCAPED: clear FLEE_FAILS
// A SHARED-mode failure is never FAILED here: the member switches to OWN with zero strikes.

// 2a. Cornered fighter (D523). FIGHT activity, conditions read on change.
on CORNERED set: ATTACK_TARGET = opponent if it is still a valid target under the existing rules
                 (alive, D488 switches, owner safety, babies never target players); else clear CORNERED
D523 re-check (existing, every 20 ticks): CORNERED present -> never retreat
// 2b. Cornered adult Gallimimus (P9). Checked each tick of its running flee behaviour (AVOID) or attack
//     behaviour (FIGHT). eligible = adult, CORNERED.opponent == the AVOID threat, threat alive, and
//       player: (r, exempt) = D1 ReactionRule.resolve; not exempt; never the owner; a wild animal needs
//               targeting.wild_target_players, a tamed one targeting.tamed_attack_other_players (D488)
//       other:  on the species flee list; r = D1 ReactionRule.resolve, its non-player branch
//     eligible and distance <= r -> set DEFENDING and ATTACK_TARGET = threat. AVOID requires DEFENDING
//       absent, so FIGHT runs one defence: attack1/attack2 at that one target, no warning (D218).
//     DEFENDING and (not eligible, distance > r, or CORNERED cleared) -> clear DEFENDING and ATTACK_TARGET
//       on that tick; AVOID resumes and the escape attempts continue.
retest at retestDue (absolute game time, phase by entity id): one flee search as a probe, tagged with
       CORNERED's opponent and episode; the path is not set on the navigation. Probe results:
       PATH_AVAILABLE (a path whose end gains >= min_gain_blocks from the opponent) -> clear CORNERED (and DEFENDING),
         keep it as the retreat candidate; a fighter commits it at the next D523 re-check only if it still
         retreats, a Gallimimus commits it at once (its AVOID resumes). The walk is a normal attempt:
         ESCAPED or FAILED is counted after the walk.
       FAILED -> retestDue += retest_ticks, refresh expiry. DELAYED -> keep CORNERED, try next tick.
       A probe or candidate whose tag no longer matches the current opponent and episode is discarded.

// 3. Shared heading H (default; ai.flee.herd_heading). GroupManager.
// The herd alarm (BL F2.5) only writes the members' avoid memories; the flight starts at AVOID entry, so an
// alarm that lands before any member is in AVOID loses nothing.
on member m entering AVOID from source s, or an alarm refresh from s:
  if the group's flight has source s: until = now + 200; m joins (FLEE_MODE = SHARED); return
  if this is an alarm refresh: return                                     // nobody in AVOID yet
  v = m.pos - s.pos; if |v| == 0: return                                  // m flees by own rule
  flight = (s, H = unit(v), until = now + 200); m: FLEE_MODE = SHARED      // one flight per incident
every heading_step_ticks:
  if now > until: end flight; return
  source position = entity position if loaded, else the last kept position
  one fused pass over the group's members (the only member loop of the step):
     for each member in AVOID with FLEE_MODE SHARED: n += 1; sumRel += m.pos - source.pos;
        sumVel += m.velocity; ahead |= (source within front_cone of H and within 16 blocks of m)
  if n == 0: end flight; return                                          // before any division
  if ahead: H = unit(sumRel) if nonzero                                  // emergency re-aim, no turn limit
  else if |sumVel / n| >= mover_speed: H = rotateToward(H, unit(sumVel), max_turn)
member in SHARED, HerdMoveControl steering (at most 10 evaluations per herd per tick, due after max(2, ceil(n/10))):
  steer at m.pos + H * lookahead_blocks; speed 1.4 within 7 blocks of the threat, else 1.25
  ProgressMonitor measure = horizontal distance from the source; stuck -> FallbackBudget path to m.pos + H * 16
  -> OWN when the threat is inside personal space and dot(H, m.pos - source.pos) < 0, or the fallback path FAILED
member in OWN (fallback, or switch off): the BL individual flee; part 1 counts as set above
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| fail_count K | 3 | failed attempts in a row | Tries before a retreating fighter fights on, or an adult Gallimimus defends (P9) | Nublar's own (lead P9: 3); FAUNA adds 0.2 stuck pressure per failed route against a 0.5 line and decays it ×0.97 per think (`F/core/FaunaMind.java:1413-1420`, `F/drive/SurvivalTuning.java:39`) |
| fail_window_ticks | 200 | ticks | Older failures do not add up for a retreating fighter (D523); the P9 count has no window | Nublar's own |
| retry_ticks | 10 | ticks | Least gap between counted failures | Nublar's own |
| min_gain_blocks | 4 | blocks | Least distance gain that counts as an escape | Nublar's own |
| retest_ticks; cornered_hold_ticks | 60; 100 | ticks | How often a cornered animal looks for a way out; how long "cornered" lasts with no new failure | Nublar's own |
| mover_speed | 0.05 | blocks/tick, on the mean velocity | Below it, H keeps its value | `F/know/Herd.java:53` (`mean.length() < walking`), `F/know/KnowTuning.java:66` |
| heading_step_ticks | 20 | ticks | How often H is recomputed | the F2.5 manager step |
| max_turn_degrees | 45 | degrees per step | Smooth turns; a full reversal takes 4 steps unless the threat is ahead | Nublar's own |
| front_cone_degrees | 60 | degrees, half-angle | Threat ahead re-aims at once | Nublar's own |
| lookahead_blocks | 8 | blocks | Steering target ahead of each member | Nublar's own |
| flight end | 200 | ticks after the last alarm refresh | Upper end of `AVOID_TARGET` (BL F2.6) | plan |
The FAUNA herd flight, for reference: when the share of known pack mates startled in the last 30 ticks is at least 0.34 (`F/core/FaunaMind.java:388-403`, `F/drive/SurvivalTuning.java:47`) and the startled mates' mean horizontal velocity reaches 0.05 blocks/tick (`F/know/Herd.java:36-53`), the share adds to the threat bid and an avoidance source sits 24 blocks behind that mean heading (`F/drive/ThreatDrive.java:73-75, 121-123, 135-136`). With either gate unmet, the share adds nothing. The animal flees from the mean of its threat points (`F/behavior/Flee.java:71-73`), so that source alone makes it run with its mates. Nublar keeps its event alarm, takes the same speed test on the mean, and steers along H directly.

**Data and config keys.** TOML server, section `ai.flee`, and one species JSON key.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.cornered_defence` | boolean | | false; true in `gallimimus.json` | true is allowed only in the Gallimimus file (P9); true in any other species file fails the file and the built-in file is used (D436) |
| `ai.flee.fail_count` | int | 1..10 | 3 | clamp |
| `ai.flee.fail_window_ticks` | int | 20..2400 | 200 | D523 count only; clamp; raised to fail_count × retry_ticks if below, one log line |
| `ai.flee.retry_ticks` | int | 1..100 | 10 | clamp |
| `ai.flee.min_gain_blocks` | double | 0..16 | 4.0 | clamp, finite |
| `ai.flee.retest_ticks` | int | 20..600 | 60 | clamp |
| `ai.flee.cornered_hold_ticks` | int | 40..2400 | 100 | clamp; raised to retest_ticks + 20 if below, one log line |
| `ai.flee.herd_heading` | boolean | | true | wrong type → default |
| `ai.flee.heading_step_ticks` | int | 10..100 | 20 | clamp |
| `ai.flee.mover_speed` | double | 0.01..0.5 | 0.05 | clamp |
| `ai.flee.max_turn_degrees` | double | 5..180 | 45 | clamp |
| `ai.flee.front_cone_degrees` | double | 0..90 | 60 | clamp |
| `ai.flee.lookahead_blocks` | double | 2..32 | 8 | clamp |

**Tests.**
- Unit, `FleeFailCounter`: 3 FAILED for one threat → cornered; FAILED, FAILED, new threat, FAILED → not; 50 DELAYED between failures change nothing; CANCELLED never counts; ESCAPED resets. D523: FAILED at t 0, 100, 250 → not (window). P9: FAILED at t 0, 300 and 600 with path-budget denials between → cornered; FAILED, FAILED, AVOID episode ends, FAILED → not.
- Unit, `HerdFleeHeading`: members shifted by (1,000,000, 0, −1,000,000) give the same H; two members with opposite velocities keep H; coincident members and source give no flight; zero fleeing members end the flight with no division (no NaN); a threat 180° ahead re-aims in one step; with the threat behind, a 180° wanted change takes 4 steps.
- GameTest: a raptor fights a T. rex in a dead-end corridor 3 blocks wide, and its D523 re-check retreats. The search counter shows at least 3 real flee searches. The raptor then has the T. rex as `ATTACK_TARGET` and stays in FIGHT over 3 more re-checks. The far fence is then removed. Two events are asserted apart: within 100 ticks a probe returns PATH_AVAILABLE and `CORNERED` clears; then the raptor walks the committed path, an ESCAPED result is recorded, and it is past the gap within 200 ticks.
- GameTest (tags): a probe is pending against the T. rex when the raptor's opponent becomes a second T. rex: the probe result is discarded and no navigation changes. A raptor whose former pack hunt is cleared while it defends against B keeps B as its target (with D3).
- GameTest: same corridor with `ai.path_budget_per_tick` 0. The denial counter is above 0, no FAILED is counted, and `CORNERED` is never set.
- GameTest (P9): an adult Gallimimus in a 5 × 5 pen with a no-AI mob from its flee list: after 3 FAILED it attacks the mob once it is inside r, never before the third failure, and its activity is FIGHT, not AVOID. The mob moved outside r: `ATTACK_TARGET` and `DEFENDING` clear on that tick and AVOID resumes. A fence removed: the probe gives PATH_AVAILABLE and it flees. The same mob with a ThreatBook row (D1 part J): attacked at the grown r.
- GameTest (P9, players): wild Gallimimus, `targeting.wild_target_players` true → attacks a player inside r; false → no target. Tamed Gallimimus and a non-owner player: `targeting.tamed_attack_other_players` true → attacks; false → no target; its owner → never. A young Gallimimus and an adult Triceratops in AVOID never get `ATTACK_TARGET`. A Triceratops file with `cornered_defence` true is rejected.
- GameTest (P8 scenes, switch on): 12 Gallimimus. Threat behind: after 60 ticks every SHARED member's heading is within 45° of H. Threat in front: H re-aims in one step. Blocked route (fence across H): the herd turns along it, and a member whose fallback path fails switches to OWN and still gains distance. Leader lost (killed mid-flight): H still updates. Source despawned: the flight ends by `until`. One area hit on 20 members from one source starts exactly 1 flight. An alarm posted on a tick when no member is in AVOID: the flight starts at the first AVOID entry, and members entering AVOID up to 40 ticks later join it (still 1 flight).
- GameTest: `herd_heading` false creates no flight object, and each member uses the individual flee.
- GameTest at 100 (test-only capacity override): 100 Gallimimus, alarm from one side. The test first requires a live shared flight (SHARED members > 0), steering evaluations > 0 and a rising mean distance from the source. Then it checks two separate counters: heading-pass member visits ≤ 100 per heading step (one fused pass), and steering evaluations ≤ 10 per herd per tick (their neighbour reads are counted apart and reported). In the blocked-route fixture at 100 it requires at least 1 fallback grant, and then ≤ 2 grants per tick.

**Cost.** One animal: O(1) per escape attempt; a cornered animal adds one probe search per 60 ticks through the path budget. Herd of 100 in shared flight: one fused pass over the members per 20-tick step (count, relative positions, velocities and the front test together: 100 visits, 5 per tick on average) and one source lookup per step. Steering stays at 10 evaluations per herd per tick (member loops inside each, linear in n, PFC section 4 fact 4), and fallback paths at 2 per herd per tick. One flight per incident, so an area hit costs one flight start, not one per struck member. Nothing compares every member with every other.

**Do not copy.**
- The per-think pressure decay (note 02 fault 5) would make "no way out" depend on player distance; here a game-time window is used.
- FAUNA counts any route failure of any drive (`F/core/FaunaMind.java:1216-1231`). Here only terminal escape results against one threat count.
- A count-divided weighted centre (note 02 fault 4) would move H with world position; here only velocities and relative vectors are used, with a translation test.
- A per-animal startled-share scan (`F/core/FaunaMind.java:388-403`) is n² in a herd of 100; here one heading per herd per 20 ticks.
- The pocket flood fill and cage breaking (`F/move/PocketQueue.java:12-14`, `F/core/FaunaMind.java:1444-1465`) are not taken: failures only, and fence parity D536.

### D3. Holding a target: switch margin and lost-target search
Package: F2.4 (prey pick, food and water, predator reach tests), F2.5 part B (pack hunting), F2.6 (Lost sight and fleeing). Serves or changes: D520, D389, D62, D55 (served, unchanged; this design defines the D55 "target lost" event, Update 3); D16 (changed for lone hunters, P10); D57, D111, D385, D386 (unchanged: the margin does not touch herd destinations, claims, the queue or the nearest-live-spot choice of a remembered-spot trek); BL F2.5 "Target change" after a herd alarm (kept, exempt from the margin).
Decided (lead, 2026-12-08):
- P10: a lone hunter that loses sight first checks where its prey was heading (up to 40 ticks of movement), then searches the last seen spot. Changes D16 for lone hunters. Packs, and the T. rex pair (a group hunt, D54), keep D16 and D55 unchanged.

**In game.** A lone raptor that runs at one Gallimimus does not turn back and forth when a similar one crosses its path. It changes only for a clearly better prey, for example a hurt young one. A lone grazer that walks to one feeder does not swap to another one nearly as near. A lone raptor that loses a running pig behind a hedge first checks where the pig was heading, then the spot where it last saw it. A pack whose leader loses its prey searches the last seen spot. When the leader finds that spot empty, the whole pack gives up at once.

**Assumptions.** (1) The activity ladder stays. The margin acts inside an activity on one prey, and on one unclaimed destination that an animal picks for itself. (2) The prey score is the plan's (food value ÷ target threat × D520 factors), with no distance term added. Place choices use "nearest" today. Their score here is 1 ÷ (1 + distance in blocks), so all place scores are on one scale (JBP "Brain behaviours").

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| incumbent prey | the existing hunt target memory, tagged with its hunt episode id | server memory (existing) |
| hunt episode id | long, new per hunt start or real switch; the pack hunt record holds the pack's id | field on the hunt behaviour |
| last observed score | double, set at each sight event of the prey | field on the hunt behaviour |
| `TARGET_TRACK` | up to 2 samples (pos Vec3, game time long) from sight events | field on the hunt behaviour, not saved |
| `LOST_TARGET` | record (uuid, lastPos, lostAt long, phase SEARCH / PREDICT, P Vec3, predictExpiry long) | server memory, expiry = hunt end |
| empty-look start | long game time, or none | field on the hunt behaviour; reset as in Update 3 |
| all `ai.target.*` numbers | see Data and config keys | TOML, server |
Nothing is synced or saved. The Debug Stick line shows "lost: search" or "lost: predict".

**Update.**
```
// 0. Sight event. HUNT activity: the hunt behaviour tests LOS to its own target every track_interval_ticks
//    (phased by entity id). Visible: push (pos, now) into TARGET_TRACK and store the last observed score.
//    First failed test: the loss starts (Update 3). Progress for the D389 watchdog comes only from sight events.

// 1. Prey pick. F2.4 prey scan (first due phased by id).
candidates = shared visible list minus failed-target ring, in score order
reach-test them in that order, at most 6 tests per scan (existing cap); best = first that passes, or none
no hunt running and no lockout: target = best (none -> no hunt)
hunt running, incumbent invalid, by reason (existing rules, no election on that scan):
      reach retest failed or D389 watchdog -> hunt ends, target into the failed ring, 50-69 tick lockout
      dead, removed, unloaded, other dimension -> hunt ends, lockout
hunt running, incumbent valid, lone hunter or T. rex pair chaser:
      s = inc visible ? score(inc) : last observed score * lost_score_factor
      switch only if best != none and score(best) >= margin_prey * s
hunt running, pack leader: no margin switch. Its only change is the BL F2.5 one: once per hunt, after a
      herd alarm, to a baby or a stray within 8 blocks of the old target.
on a real switch: end the old episode (clear TARGET_TRACK, LOST_TARGET, the D4 style and waypoint,
      cancel an active ambush or approach); new episode id; new watchdog with the new gap and health;
      a pack leader pushes the new target once to eligible members (BL F2.5 rule)

// 2. Place pick. Only where one animal picks an unclaimed destination for itself, before any claim: a solo
//    animal's feeder, water or food-item choice from a search, or a herd member's on its D36 urgent detour.
//    Not a remembered-spot trek (it keeps the nearest live spot, D385, D386); not a herd journey destination;
//    not once it holds a feeding-spot claim or a queue place (D57, D111: claims free after 5 s or 10 s,
//    30 s turn limit, dominance order stay as they are).
keep the current destination while it still holds food or water (tested before each walk, BL F2.4)
      and score(best) < margin_place * score(current)

// 3. Loss of sight (packs and pairs: D16, D55; lone hunters: Update 4 first).
SEARCH: walk to lastPos and search there with the idle-pool look and sniff acts (no clip needed;
        a missing clip drops out of the pool).
empty look (SEARCH point lastPos, PREDICT point P): within 3 blocks of the point the sight test runs
        every tick. The timer starts on the first tick the hunter is within 3 blocks and has clear sight of it. It resets when that stops being
        true, on a phase change, on a new prey, and when the prey is seen. Search end (empty) = the timer
        reaches search_look_ticks (PREDICT: empty_look_ticks). Time spent walking there never counts.
lone hunter: the D389 watchdog ends the hunt (unchanged); an empty search end does nothing more.
pack, target lost (D55) = the first of: the target is dead, removed, unloaded or in another dimension;
        it enters the failed ring; or the leader's search ends empty.
        -> the manager ends the pack hunt and calls `InvalidateAttackTarget` once on each member whose
           target carries this pack hunt's episode id; the 50-69 tick lockout follows. A member that has
           left HUNT (AVOID, or FIGHT against another opponent) keeps its own target. A member that only
           loses sight itself ends nothing.

// 4. Predict (P10; lone hunters only, never a pack member, pack leader or pair), at loss:
if TARGET_TRACK has 2 samples with distinct times and |horizontal v| >= predict_min_speed and lead > 0:
     v = (p1 - p0) / (t1 - t0); P = p1 + v * predict_lead_ticks, clipped to predict_max_blocks from p1
     phase PREDICT, predictExpiry = now + predict_expiry_ticks; one path search to P (DELAYED waits)
else SEARCH
PREDICT ends -> SEARCH when: the path FAILED; the walk is stuck (BL stuck rule); now >= predictExpiry;
     or the empty-look timer at P (sight to P + half the prey's height) reaches empty_look_ticks.
     Prey seen in any phase -> hunt goes on.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| margin_prey | 2.0 | × score | One D520 factor alone (1.5) does not steal a running hunt | `F/drive/Election.java:14` (2.0, target choice). FAUNA's activity barrier is a different rule, max(h, min(1.3 h, 0.95)) (`F/arbiter/Arbiter.java:131-133`), and is not taken |
| margin_place | 2.0 | × score | A solo grazer changes destination only for one at about half the distance | Nublar's own, after `F/drive/Election.java:14` |
| lost_score_factor | 0.5 | × last observed score | A seen prey takes over from a hidden one more easily | Nublar's own |
| search_look_ticks | 40 | ticks | How long the searcher looks at an empty spot before a pack gives up | Nublar's own |
| track_interval_ticks | 10 | ticks | Sight-event spacing; velocity samples | Nublar's own |
| predict_lead_ticks | 40 | ticks, fixed at loss | how far ahead the hunter guesses | Nublar's own. FAUNA extrapolates by the time elapsed since the last fix, capped at 40 ticks (`F/know/DriftEstimator.java:12-31`) |
| predict_max_blocks | 16 | blocks | cap on the guess | Nublar's own (FAUNA caps at its sight radius, `F/know/DriftEstimator.java:24`) |
| predict_min_speed | 0.05 | blocks/tick | slower prey get the plain search | Nublar's own, same value as `F/know/KnowTuning.java:66` |
| predict_expiry_ticks | 100 | ticks | a stalled prediction cannot outlast this | Nublar's own |
| empty_look_ticks | 20 | ticks | an empty look this long ends the prediction | Nublar's own. FAUNA needs the estimate within 3 blocks and visible for round(150 × bravery) ticks, from 80 ticks unseen (`F/know/Knowledge.java:1067-1085`, `F/behavior/Hunt.java:95-105`) |
| watchdog, failed ring, lockout | 200, 600, 50-69 | ticks | unchanged | BL F2.4 Predator reach tests (D389) |

**Data and config keys.** TOML server, section `ai.target`. No species JSON key.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `ai.target.margin_prey`, `.margin_place` | double | 1.0..10.0 | 2.0, 2.0 | clamp, finite; 1.0 turns the margin off |
| `ai.target.lost_score_factor` | double | 0.0..1.0 | 0.5 | clamp |
| `ai.target.search_look_ticks` | int | 10..200 | 40 | clamp |
| `ai.target.track_interval_ticks` | int | 2..40 | 10 | clamp |
| `ai.target.predict_lead_ticks` | int | 0..100 | 40 | clamp; 0 skips the predict phase |
| `ai.target.predict_max_blocks` | double | 0..32 | 16.0 | clamp |
| `ai.target.predict_min_speed` | double | 0.0..1.0 | 0.05 | clamp |
| `ai.target.predict_expiry_ticks` | int | 20..400 | 100 | clamp |
| `ai.target.empty_look_ticks` | int | 1..200 | 20 | clamp |

**Tests.**
- Unit, margin rule with an injected scorer: incumbent 1.0, challenger 1.99 keeps; 2.00 switches; a pack leader never switches by margin, even at 3.0; no hunt and no lockout takes best, and no candidate gives no hunt; a hidden incumbent compares with its last observed score × 0.5, and a later health change of the hidden prey does not change that value.
- Unit, predict maths: one sample or equal times give SEARCH; lead 0 gives SEARCH with no path request; P is clipped to 16 blocks.
- GameTest, prey margin with the real scorer and health-driven threat: a hungry T. rex hunts adult Gallimimus A. The test records the scorer's values for A and for each challenger, and asserts that the T. rex switches exactly when the challenger's score is at least 2 × A's.
- GameTest: on a switch, the old target's lost state and D4 waypoint are cleared, and the watchdog's best gap equals the new gap.
- GameTest (B11): a lone raptor's reach retest of prey A fails on the same tick that reachable prey B is in sight. The hunt ends, A is in the failed ring, the lockout runs, and B is not targeted before the lockout ends.
- Unit, empty-look timer: a 60-tick walk to the spot gives 0 counted ticks on arrival; 39 qualifying ticks do not end the search and 40 do; a block placed between hunter and spot at tick 20 resets the count to 0.
- GameTest (R01): a pack member that left the hunt to defend against B keeps B as its target when the pack hunt of A ends; the other members are cleared.
- GameTest: with `ai.target.margin_prey` 3.0, the T. rex keeps A where the 2.0 run switched (the config value is read).
- GameTest: a pack leader changes target once after a herd alarm. A later prey with 3 × the score does not change it.
- GameTest (D55): a pig breaks sight with a raptor pack leader and stops out of sight 20 blocks away. The leader walks to the last seen spot, the search ends empty, and within 1 tick every member has no target and the lockout starts. A member that alone loses sight of the prey does not end the hunt.
- GameTest (D16 kept for packs): a pig runs behind a wall from a raptor pack. The leader's path target is never beyond the last seen spot; no member enters PREDICT.
- GameTest (P10): a pig runs behind a wall at 0.2 blocks/tick from a lone raptor. The raptor's first path target is within 1 block of P. It reaches P, the empty look ends PREDICT, and it walks to the last seen spot. A wall that blocks the path to P sends it to SEARCH within 100 ticks.
- GameTest, place margin: a solo Gallimimus walks to a feeder 12 blocks away. A second feeder 10 blocks away does not change its target; a third at 3 blocks does. A herd member holding a queue place never changes feeder. A solo Gallimimus trekking to remembered water spots at 12 and 10 blocks goes to the 10-block spot (nearest live spot, no margin).
- GameTest at 100: 100 Gallimimus in one herd and 5 hungry raptors. Per scan: incumbent scores ≤ 1 per hunter, reach tests ≤ 6 per hunter, and herd members run no place margin.

**Cost.** One hunter: one LOS test per 10 ticks (it replaces the hunt's own sight check), one per tick only while it looks at an empty spot (at most search_look_ticks + the time to reach clear sight), +1 incumbent score per scan, and, for a lone hunter, at most one extra path per loss. A solo grazer: +1 score per search. Pack of 100: only the leader picks, and the loss event clears members once. A herd of 100 grazers adds nothing (herd destinations and claims are unchanged). No work grows with herd size squared.

**Do not copy.**
- The FAUNA search counts per-think ticks of mind age (note 02 fault 5). Here sight events, phases and expiries use game time, so a far hunter searches as long as a near one.
- FAUNA's `switchBias` species value is never read (note 02 fault 1). Here the margin is a read config value with a test that proves it.
- FAUNA keeps an unreachable prey as a candidate at × 0.25 (`F/drive/PreyDrive.java:95`). Here the failed ring removes it, as the plan says.

### D4. Hunt approach chosen per individual
Package: F2.5 part B (Stalking and ambush, Pack hunting), with two gene values added to the F2.0 `BehaviourGenes` reader. Serves or changes: D54, D521, D522, D525, D112 (served); D431 (unchanged: the slot-against-ring comparison stays, and the leader's approach works with either formation); D53, D59, D60 and the 60-tick pack deadline (changed for edited animals, P7).
Decided (lead, 2026-12-08):
- P7 approach: the genes move the stalk-to-sprint distance (6 to 14 blocks, was 8 in D53, D59), let a very aggressive edited hunter run at once (RUSH), and let a careful one come from behind a prey that faces it (STALK_REAR).
- P7 timing: the genes bias the single F2.5 ambush draw inside 600 to 1,200 ticks (D60) and move the pack leader's attack deadline to 30 to 120 ticks (was 60).
- P7: an unedited animal behaves as decided. So the gene inputs read edits and inheritance only, not hatch clone variation (Gene inputs); at zero shift every number is the plan's (8 blocks, 600 to 1,200 ticks, 60 ticks).
- P26 intelligence: the midpoint of the species range moved by the gene, no roll at hatch. One rating reader serves every D112 user (here, D5 and D10): I = clamp(m × (1 + g_i) × (1.15 if the individual carries hyper intelligence, else 1), 0, 10), m = (`intelligence_rating_min` + `_max`) / 2 (FS F2.0 "Hyper intelligence adds 15 %"). No clone variation and no roll enter I. The style input is the saved gene shift, x_i = clamp(g_i + h, −1, 1) (Gene inputs).
- Clone variation is ± 5 % (`editing.variation_percent` = 5). Rechecked: no unedited animal leaves STALK. The design leaves variation out of x (P7). Even if ± 5 % reached x, the closest case is the rear situation with x_a +0.05 and x_i −0.05: RUSH 0.978 against STALK 0.985. RUSH first wins from the rear at x_a ≥ 0.066 (x_i 0), STALK_REAR from the front at x_i ≥ 0.087 (x_a 0), so the nearest boundary is 6.6 %.

**In game.** Two raptors with different DNA edits hunt differently. One with hoglin DNA breaks into a run from about 11 blocks, or at once when its prey turns away. One with wolf DNA, whose prey faces it, walks in a wide arc at half speed to come from behind, then pounces from about 6.5 blocks. A hurt hunter rushes less. When any prey of the group notices a stalker, every stalk ends at once (D521).

**Assumptions.** (1) Only the T. rex, the Velociraptor and the Dilophosaurus hunt (D390; FS F2.0 profile: the Gallimimus has "Hunting style: None"). (2) The gene inputs are the saved gene fractions, not the 0-10 ratings: a rating capped at 10 lets a raptor (midpoint 7 × 1.15 = 8.05 with hyper intelligence) rise at most 0.24, and the shipped `carried_over.aggression_level` is 80 for every species. (3) Styles are movements, not clips. Each plays through the ordinary `MovementGait` selector. A missing clip changes only what the player sees.

**Gene inputs.** `BehaviourGenes` exposes x_a = clamp(g_a, −1, 1) and x_i = clamp(g_i + h, −1, 1). g is the gene's saved effective fraction after the donor-share rule (G14), from edits and heredity (D428). Hatch clone variation (± 5 %) is left out, and intelligence has no hatch roll (lead), so an unedited lab clone has x = 0 exactly (P7). h = 0.15 when this individual carries the hyper intelligence special gene and its species does not carry it from hatch (`default_special_gene`, BL M0.B00), else 0. So the Velociraptor's innate gene gives no shift, an animal without the gene gives none, and a Dilophosaurus given the gene by edit gets 0.15, the same 15 % the rating reader adds. h is added before the clamp, so x_i never exceeds 1. Clone variation (± 5 %) is a separate draw saved at hatch on the effective stats (BL F1.5 "Per-clone variation rolls at hatch"); it is never written back into g. Hoglin DNA at full effect gives x_a 0.87, wolf DNA x_i 0.75 and chicken DNA x_i −0.5 (FS F2.0 donor table).

**Styles per Beta species (Art status).** STALK = walk at 0.5 to the spring distance d_s, then run. STALK_REAR = the same, via a waypoint behind the prey. RUSH = run now.
| Species | Walk at 0.5 | Run | End of approach | Ambush (D60) |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | `move.walk` Done; its `stalk` clip awaits export (Art: Needs export) and is used only once the export is verified for the model | `run` Done | run into `attack_reach`, then the FIGHT attack | no |
| Velociraptor | `move.walk` Done (D59) | `run` Done | `pounce` Done on the Nublar model, at min(8, d_s); a model with no baked `pounce` runs into `attack_reach` and bites | yes; waits with the idle "stand" act (no clip; Idle 1 is a placeholder) |
| Dilophosaurus | `move.walk` Done | `run` Done | run into `attack_reach`, then bite or `spit` in FIGHT | yes, as raptor |

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `HUNT_STYLE` | enum STALK / STALK_REAR / RUSH | server memory, expiry = hunt end |
| d_s, pounceAt | double, blocks | fields on the hunt behaviour, set at hunt start |
| rear waypoint, prey yaw at pick, STALK_REAR refused | Vec3, float degrees, boolean | fields on the hunt behaviour, cleared by a D3 target change |
| ambush deadline | long game time | the F2.5 ambush behaviour (sole owner) |
| pack call time callAt | long game time | the F2.5 pack hunt record |
| `behaviour.hunt_styles` | list of style names | species JSON |
Nothing is saved or synced. The pose state plays the clips. The Debug Stick line shows the style.

**Update.**
```
// 1. Hunt start. HUNT activity, stalk behaviour start: lone hunter, T. rex pair chaser, pack leader.
//    Members take their slots (or the D431 ring if it wins) and never pick. The pair circler keeps 180°.
d_s = spring_blocks * clamp(1 + 0.5 * x_a - 0.25 * x_i, 0.75, 1.75); pounceAt = min(8, d_s)

// 2. Style choice. At start, and on each 20-tick hunt step (phased by id) when legality changes
//    (d_s or 2 * d_s crossed, stamina falls below or returns to 1/3, health crosses 50 %, the prey turned
//    > 35°, the waypoint reached or refused). Output: the legal style with the highest value in the table
//    below; the current style counts × 1.08; with none legal, STALK.
// 3. Interrupt (D521, event): the target or its group notices the hunter -> every stalk of every hunter
//    on that target (all pack members) ends on that tick. What follows is decided apart: a fleeing target
//    is chased with the gait rule below; a target that stands gets the F2.6 stand-or-retreat test.
// 4. Ends: STALK and STALK_REAR walk at 0.5 to d_s, then run. RUSH runs at once. The raptor pounces at
//    pounceAt; the others run into attack_reach. Then the FIGHT attack (a hunt of a mob has no display).
//    Gait (D525): stamina >= 1/3 may run; below 1/3 the hunter walks (no hunting run); at 0 the chase ends.
// 5. STALK_REAR waypoint W = prey.pos + dir(prey yaw + 180° ± rear_offset, the hunter's side)
//    * (d_s + rear_extra_blocks); one path, charged to ai.path_budget_per_tick; no path -> refused.
// 6. Ambush (D60 trigger and cover unchanged). The F2.5 ambush behaviour alone draws r once from the
//    animal's random and sets deadline = start + 600 + round(600 * u), u = clamp(r + 0.5 * (x_i - x_a), 0, 1).
//    Always inside 600-1,200 ticks; at zero shift u = r. (D5 row 8 must
//    not set a second wait.)
// 7. Pack leader at hunt start: callAt = start + round(60 * clamp(1 + 0.5 * (x_i - x_a), 0.5, 2.0)).
//    All attack when every member holds its place (slot or ring), or at callAt.
```

**Style table.** value = clamp(base + wa × x_a + wi × x_i, 0.6, 1.4) × situation factor. Situation from the prey's body yaw (a player's look yaw): front = the hunter is within 60° of the prey's facing, rear = more than 120° from it, side = between.
| Style | base | wa | wi | front | side | rear | legal only if |
| --- | --- | --- | --- | --- | --- | --- | --- |
| STALK | 1.0 | −0.3 | 0 | 1.0 | 1.0 | 1.0 | always (every hunter) |
| STALK_REAR | 0.8 | −0.6 | +0.8 | 1.15 | 1.0 | not legal | in `hunt_styles`, not refused this hunt |
| RUSH | 0.8 | +0.8 | −0.2 | 0.85 | 1.0 | 1.15 | in `hunt_styles`; distance ≤ 2 × d_s; stamina ≥ 1/3. Also × min(1, 0.5 + health fraction) |
Worked examples (raptor). Zero shift: STALK in every situation (front 1.0 against 0.92 and 0.68). Wolf DNA: STALK_REAR at the front (1.61) and side (1.4), STALK at the rear. Hoglin DNA: RUSH in all three (front 1.19 against STALK 0.74), and still at 25 % health (0.89). Chicken DNA: STALK at the front and side, RUSH at the rear (1.04). Axolotl DNA (x_a 0.15): STALK at the front (0.96 against 0.82) and side, RUSH from the rear (1.06). Polar bear DNA (x_a 0.45): RUSH at the front (0.99 against STALK 0.87) and side (1.16).

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| spring_blocks | 8 | blocks | Stalk-to-run distance at zero shift | plan (D53, D59) |
| spring weights; clamp | 0.5 (x_a), 0.25 (x_i); 0.75..1.75 | × | Aggressive hunters run sooner, clever ones later | Nublar's own. FAUNA widens its spring margin from 2 to 4 blocks with aggression (`F/maneuver/ManeuverTuning.java:66-67`) |
| value clamp | 0.6..1.4 | × | No gene zeroes or more than doubles a style | `F/maneuver/MoveStyles.java:171` |
| style bases, weights, situation factors | table above | × | Which approach an edited hunter takes | Nublar's own |
| current-style bonus | 1.08 | × | No flip between near-equal styles | `F/maneuver/MoveStyles.java:140` |
| re-aim turn | 35 | degrees | A prey turn that re-picks | `F/maneuver/ManeuverTuning.java:28` |
| front / rear cone | 60 / 120 | degrees | What counts as "the prey faces the hunter" | Nublar's own |
| rear_offset, rear_extra, waypoint reached | 45°, 2 blocks, within 2 blocks | degrees, blocks | Where and when the arc ends behind the prey | Nublar's own |
| rush range | 2 × d_s | blocks | No run from farther than 16 blocks at zero shift | Nublar's own |
| ambush and call gene weights; call clamp | 0.5, 0.5; 0.5..2.0 | × | Patient and clever hunters wait longer, aggressive ones shorter | Nublar's own |
| stalk speed | 0.5 | speed setting | unchanged | plan (D59) |

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.hunt_styles` | list of `stalk`, `stalk_rear`, `rush`, `ambush`, `pounce` | — | T. rex `[stalk, stalk_rear, rush]`; Velociraptor all five; Dilophosaurus all but `pounce`; others absent | The list must be a subset of a Java capability set per entity type (Beta: T. rex `stalk, stalk_rear, rush`; Velociraptor all five; Dilophosaurus all but `pounce`; Gallimimus, Triceratops, Brachiosaurus none, D390 and FS F2.0 profile). A hunter's list must contain `stalk`. An unknown name, a name outside the set, a hunter's list without `stalk`, or any list on a non-hunter fails the file and the built-in file is used (D436). At run time the pounce also needs `pounce` in the active model's bake table; ambush start checks `ambush` |
| `ai.hunt.spring_blocks` | double | 2..32 | 8.0 | clamp |
| `ai.hunt.spring_weight_aggression`, `.spring_weight_intelligence` | double | 0..2 | 0.5, 0.25 | clamp |
| `ai.hunt.spring_min_factor`, `.spring_max_factor` | double | 0.25..4 | 0.75, 1.75 | clamp; min > max resets both, one log line |
| `ai.hunt.style.<stalk,stalk_rear,rush>.<base,aggression,intelligence>` | double | −2..2 | table above | clamp |
| `ai.hunt.situation.<front,rear>.<stalk,stalk_rear,rush>` | double | 0..3 | table above | clamp |
| `ai.hunt.style_hold_bonus`, `.reaim_degrees`, `.front_cone_degrees`, `.rear_cone_degrees` | double | 1..2, 0..180 | 1.08, 35, 60, 120 | clamp; front ≤ rear |
| `ai.hunt.rear_offset_degrees`, `.rear_extra_blocks`, `.rush_max_factor` | double | 0..90, 0..16, 1..4 | 45, 2, 2.0 | clamp |
| `ai.hunt.ambush_gene_weight`, `.call_gene_weight` | double | 0..2 | 0.5, 0.5 | clamp |

**Tests.**
- Unit, style choice at the variation edge: rear situation, x_a +0.05 and x_i −0.05 gives STALK; x_a 0.065 gives STALK and 0.067 gives RUSH; front, x_i 0.086 gives STALK and 0.088 gives STALK_REAR.
- Unit, style choice: the six worked raptors give the listed winners. With RUSH and STALK_REAR illegal the result is STALK. A style missing from `hunt_styles` never wins.
- Unit, `BehaviourGenes` and the rating reader: hoglin DNA at full effect gives x_a 0.87; the same raptor's rating capped at 10 does not change x_a. Innate: an unedited Velociraptor gives I = 8.05 and x_i = 0. Absent: an unedited Dilophosaurus gives I = 3 and x_i = 0. Acquired: a Dilophosaurus given hyper intelligence by edit gives I = 3.45 and x_i = 0.15; with an intelligence edit already at x_i 1 it stays at 1. An unedited clone with variation draws −5 % and +5 % gives x_a = x_i = 0 and the same I. After save and load, g, the saved variation draw, I and x are unchanged.
- Unit, ambush deadline with injected r = 0, 0.5, 1: unedited 600, 900, 1,200 ticks; chicken-DNA Dilophosaurus 600, 750, 1,050; hoglin-DNA raptor 600, 639, 939.
- Unit, species file: an empty hunter list, a rush-only list, `pounce` on a Dilophosaurus file and any list on a Gallimimus file are rejected, and the built-in file loads. A Velociraptor file with all five loads.
- GameTest (P7, unedited, normal entry: hatched from a lab egg at the shipping `editing.variation_percent` 5, with fixed draws −5 % and +5 %): every hunter walks at 0.5 to 8 blocks; a raptor pounces at 8; an ambush with injected r = 0, 0.5, 1 ends at 600, 900, 1,200 ticks; a pack attacks at the latest 60 ticks after start.
- GameTest: a hoglin-DNA raptor with a sheep facing away 14 blocks off runs at once; 30 blocks off it walks first and runs inside 23 blocks.
- GameTest: a wolf-DNA raptor with a sheep facing it 20 blocks off passes within 2 blocks of a point behind the sheep, then pounces within 6.5 blocks. With a wall behind the sheep it walks straight.
- GameTest (D525): a hoglin-DNA raptor at d_s with stamina 0.34 runs, at exactly 1/3 runs, at 0.32 walks, and at 0 its chase ends. A hunter that crosses d_s during a 20-tick step changes style at that step.
- GameTest (D521): a Gallimimus herd notices a stalking pack: within 1 tick no member is in a stalk (asserted on the stalk state). Then, separately: members with stamina ≥ 1/3 run and one below walks. A Triceratops target that stands instead gets the stand-or-retreat test, and the stalk still ends on the same tick.
- GameTest (D431): with each formation, a hoglin-DNA leader's pack attacks at the latest 34 ticks (round(60 × 0.565)) after start.
- GameTest: a raptor model with no baked `pounce` runs into `attack_reach` and bites; a T. rex with no exported `stalk` clip still stalks at 0.5 with its walk clip.
- GameTest at 100: a pack of 100 Velociraptors (test-only capacity override) hunts one prey: style choices ≤ 1 per 20 ticks (the leader), rear paths 0 for members, and path searches per tick ≤ `ai.path_budget_per_tick`.

**Cost.** One hunter: one choice over at most 3 styles at start and on a legality change (checked on the 20-tick step), and at most one waypoint path per choice through the path budget. Ambush and call time: one formula each per hunt. A pack of 100: one choice and one call time; members add nothing. 100 lone hunters: five choices per tick on average when their ids are uniformly phased over the 20-tick step. If all 100 ids share one phase, up to 100 choices (a few multiplications each) fall on one tick in 20. Their waypoint paths still pass `ai.path_budget_per_tick` and queue for later ticks.

**Do not copy.**
- FAUNA falls back to CLOSE even where CLOSE is excluded (note 02 fault 6). Here the fallback is STALK, which the file check requires of every hunter.
- FAUNA picks each rear angle with no reserved place (`F/maneuver/pattern/FlankManeuver.java`). Here pack members keep the F2.5 places, and only a lone hunter or the pair chaser goes behind.
- FAUNA's cover, freeze and hold need concealment or still poses (`F/maneuver/pattern/CoverManeuver.java:42, 71`, `F/maneuver/pattern/StillManeuver.java:26-37`). Here they are not taken: no clip exists (D53).

### D5. Gene-scaled values: Java effect, data numbers
Package: F2.0 (`BehaviourGenes`, the effect registry, Debug Stick page); called from F1.5 `GenomeEffects.apply`; readers in F2.4 and F2.6. Serves or changes: D30 (kept: the gene and curve of each effect stay in Java), D13 and D112 (retreat ratio, below), D173, D523, D60 (not touched: F2.5 and D4 own the ambush draw).
Decided (lead, 2026-12-08):
- P21: Stress Tolerance moves the retreat ratio, 1.5 to 2.5 around 2, and the drowsy chance, 1/40 to 1/24 per second around 1/30. Extends D13/D112's retreat ratio and D173's gene directions. D523's 20-tick recheck uses the new ratio. Its low-health override and three fight-on exceptions stay in force. F2.4's drowsy roll (BL:4712) uses the same Stress Tolerance gene.
- P24, approved as config start values: aggression scales the F2.6 warning cooldown draw (× 0.67 at +100 %, × 1.33 at −100 %) and the notice (sight) range (+15 % at +100 %, −15 % at −100 %); Stress Tolerance moves the species stress threshold (+15 points at +100 %, −15 at −100 %). Fills the sizes of the BL F2.0 gene rows and D173.
- Clone variation is ± 5 % (`editing.variation_percent` = 5, left open by BL F1.5). It is a saved hatch draw that multiplies the effective stats and is never written back into the gene value; it does not touch the gene percentage that these effects read, so unedited clones get identical values for all five effects; only edits and heredity (D428) spread them.
- P26: an individual's intelligence comes from D4's one rating reader: I = clamp(m × (1 + g_i) × (1.15 if it carries hyper intelligence, else 1), 0, 10), m = (`intelligence_rating_min` + `_max`) / 2; no roll at hatch, no clone variation. D5 reads no intelligence; every D112 intelligence effect reads I from that reader.

**In game.** Two clones of one species differ by their genes: a raptor edited to more aggression warns again sooner and sees players from farther; a calm-bred Triceratops stays calm longer, settles to sleep sooner and stands its ground longer before it retreats. An unedited animal behaves exactly as the plan says. Young inherit the effects with their genes. A server owner changes only the spread number of each effect.

**Rules.**
- D30: in Beta each effect's gene, combine rule and curve (linear in u) are fixed in a Java registry. Data holds only one number per effect, its spread. No data key can name a gene or a curve. Pack-defined bindings stay on the post-Beta D30 backlog row (BL "Gene editing by data pack").
- Personality stays genetic. The input is the saved gene percentage, read through `BehaviourGenes` (never the clipped `carried_over.aggression_level`, 80 for every species). Clone variation and hyper intelligence do not enter it. No second random roll; the engine's per-UUID trait roll is not heritable (note 07 §3.1) and is not taken.
- u = clamp(gene % ÷ 100, −1, 1); an unedited animal has u = 0. Combine rule per effect, in Java: MULTIPLY (base × (1 + spread × u)) or ADD (base + spread × u). The base is always the owner's value, so u = 0 returns it exactly.
- D112 intelligence effects are not converted (already `genes.intelligence.*` in BL F2.0 config); they take I from D4's rating reader (P26). D528 bluff stays in F2.6. The ambush wait stays the F2.5 draw, biased by D4 (P7).

| # | Effect | Gene | Rule | Base (owner) | Spread key | Start value | Reader |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | warning cooldown | aggression | MULTIPLY, sign − | the F2.6 draw, 200 to 400 ticks (BL:5510) | `genes.aggression.warning_cooldown_spread` | 1/3 (set as 1.0 / 3.0) | F2.6 FIGHT warning; D102 halves on top |
| 2 | sight range | aggression | MULTIPLY | R, the sight range that the D10 sight score divides by (`score = 1 − d / R − …`, P22) | `genes.aggression.notice_range_spread` | 0.15 | CORE `DetectionService`, read once per animal from `tuning()`; D102 × 1.5 on top; hearing ranges (P14) are not scaled |
| 3 | stress threshold | stress_tolerance | ADD, rounded half up | `behaviour.stress_threshold` of the loaded species | `genes.stress_tolerance.threshold_spread` | 15 points | F2.4 stress meter; D44 −20 after it |
| 4 | drowsy chance | stress_tolerance | MULTIPLY | 1/30 per second (BL:4712) | `genes.stress_tolerance.drowsy_spread` | 0.25 | F2.4 REST drowsy roll |
| 5 | retreat ratio | stress_tolerance | ADD | `genes.retreat_threat_ratio` (BL:3467, 2) | `genes.stress_tolerance.retreat_ratio_spread` | 0.5 | F2.6 FIGHT stand-or-retreat and the D523 re-weigh |

- Effect 2 and the sight sensor: the BL F2.6 sensor lists players "in follow range" (BL:5490). It lists them inside the largest R this animal can have (follow range × (1 + spread) × 1.5 for D102 × any other D10 range factor above 1, at most 128 blocks), then tests each player against the animal's own R. Without this a raised R finds no one beyond the base follow range.
- One config contract: `genes.retreat_threat_ratio` stays the base and always applies; the spread key only adds to it, so no key replaces another. No saved TOML needs a conversion: CF has no `genes.*` key.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Effect registry entry (key, gene, rule) | immutable, Java | code (D30) |
| Spread per effect | double | server TOML |
| `GeneTuning` (the factor or offset per effect, and the config generation it was built from) | immutable record | on the animal, server memory; not saved, not synced |

**Update.**
```
// Event: GenomeEffects.apply (F1.5): spawn, load, genome change, growth step.
animal.tuning = GeneTuning.build(registry, configSnapshot, BehaviourGenes.of(genomeEffects))
// Event: server TOML reload -> NublarConfig installs a new snapshot and generation++ in one assignment.
tuning(): if tuning.generation != config.generation: tuning = GeneTuning.build(...)   // records the new generation
          return tuning
// Readers apply the factor or offset to their own base: cooldown = draw(200..400) * tuning.warningFactor()
```
- TOML has no failure path: a number out of range clamps, a wrong type takes its default (CF "Wrong values").
- Debug Stick (operator or creative): a sneak-use cycles one effect per use in the action bar, for example `stress threshold 52 · Stress Tolerance +12 % (u 0.12) · base 50 + 15 u`. Holder only, through the existing exact-number path; no chat (BH.1).

**Formulas and start values.** All spreads are Nublar's own start values, tuned in playtest. Ranges at u = ±1: warning × 1.33 to × 0.67; sight × 0.85 to × 1.15; threshold −15 to +15 points; drowsy 1/40 to 1/24 per second; retreat ratio 1.5 to 2.5.

**Data and config keys** (server TOML; each gets one CF row, `NublarConfigTest`).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `genes.aggression.warning_cooldown_spread` | double | 0..0.9 | 1.0 / 3.0 | clamps |
| `genes.aggression.notice_range_spread` | double | 0..0.9 | 0.15 | clamps |
| `genes.stress_tolerance.threshold_spread` | int | 0..50 | 15 | clamps |
| `genes.stress_tolerance.drowsy_spread` | double | 0..0.9 | 0.25 | clamps |
| `genes.stress_tolerance.retreat_ratio_spread` | double | 0..1 | 0.5 | clamps |

No species JSON key (YAGNI, JB "Design limits").

**Tests.**
- Unit: the config spec has no key that names a gene or a curve (registry and spec compared).
- Unit: at gene 0 every effect returns its owner value exactly: drowsy 1.0 / 30.0, retreat from `genes.retreat_threat_ratio`, sight × 1, the species threshold, the unscaled cooldown draw.
- Unit: Stress Tolerance +12 % on base 50 gives 51.8 → 52; a pack species with base 60 at gene 0 gives 60; gene +150 % clamps to u 1 (65); drowsy at +100 % is 1/24 and at −100 % 1/40; `genes.retreat_threat_ratio = 3` at +100 % gives 3.5; sight at aggression −100 % is × 0.85.
- Unit: with every spread set to 0, gene ±100 % gives the owner values (the effect can be switched off by config).
- Unit: a config reload changes the generation; the next `tuning()` rebuilds once; a second read does not.
- GameTest: a player at 1.1 × the base follow range in open daylight: a raptor with aggression +100 % can notice them (score > 0, listed by the sensor); an unedited raptor does not list them.
- GameTest: a raptor with aggression +50 % and a fixed cooldown draw of 300 ticks warns again after 250 ticks; an unedited raptor with the same draw after 300.
- GameTest: a Triceratops with Stress Tolerance +100 % stands against an attacker at 2.3 × its threat; an unedited one retreats.
- GameTest: young of parents at Stress Tolerance +30 % and −30 % read their own gene; save and load give the same values.
- GameTest, 100 Gallimimus, 50 unedited and 50 at aggression +100 %: each rebuilds once at spawn. Set `genes.aggression.notice_range_spread` 0.15 → 0.30, reload, force one read each: exactly one rebuild per animal; edited animals' sight factor goes from × 1.15 to × 1.30, unedited ones stay × 1.

**Cost.** Per tick: one int compare per read. Per rebuild: 5 effects × (1 gene read + 1 multiply-add). 100 animals: 500 per reload, spread over first reads. Memory: about 50 bytes per animal.

**Do not copy.**
- A data key binds any trait or stat to any value (`MindSheet.java:204-223`): in Nublar that would break D30.
- Personality rolled from the UUID (note 07 §3.1): young would not inherit it.

### D6. Readable reasons: the player can see why an animal did what it did
Package: F2.0 (dinosaur hover-box provider), F2.4 (food classes), F3.3 (feeder gauge), F2.6 (feeding, warning, trust), F2.1 (Debug Stick). Serves: D18, D430, D495, D497 (unchanged), D15, D162; reads D1 and D12. Decided (lead, 2026-12-08):
- P13: the hover box shows one reason line in plain words with no numbers, beside the D430 breeding line (both lines when both apply). Changes D149 (icons only).
- P6: a favourite food gives 1.5 × the hand-feed trust (15), a treat 2 × (20), by hand only; an optional refused food, set by no Beta species, is skipped in feeders and from the hand until hunger is urgent. Changes D286's flat +10 and D195 (the feeder gauge keeps food identity, part H). The foods are in the table below.
- P5 (D7): an active wound ranks the hurt icon as if health were 50 %; it takes no text line and the ordinary worst-need ranking stays.
- P18 (D12): a downed animal shows "Collapsed" first; its owner may feed it for hunger only.

**In game.** Raw beef is a T. rex's favourite and cooked beef its treat: each builds trust faster than mutton. A full T. rex offered beef shakes its head, the beef stays in the hand, and the box says "Won't eat: not hungry". A Gallimimus that saw a player hit its herd mate shows that player "Afraid of you: saw you hurt its herd". A tame Triceratops on "stay" walks off to drink: "Stay order kept: back after it drinks". A tester with the Debug Stick reads "You: last attempt 6 s ago · 22.0 b · sound · 25 % · missed". Exact values stay on the Debug Stick (D149, D18).

**Assumptions.** (1) A hand-feed inside the animal-wide 2,400-tick cooldown, or above hunger 0.75, is refused with the item kept (FS F2.6: feeding "works" only then; D286: no trust). (2) An item in no dinosaur diet gives no reaction (vanilla pass). (3) Order-pause lines show to every player.

**Food classes (lead, 2026-12-08).** Items from each species' diet file (`data/projectnublar/diet/<species>.json`).
| Species | Favourite (× 1.5, +15) | Treat (× 2, +20) | Refused |
| --- | --- | --- | --- |
| Tyrannosaurus | `minecraft:beef` | `minecraft:cooked_beef` | none |
| Velociraptor | `minecraft:chicken` | `minecraft:cooked_chicken` | none |
| Dilophosaurus | `minecraft:porkchop` | `minecraft:cooked_porkchop` | none |
| Triceratops, Brachiosaurus, Gallimimus | none | none | none |
Carnivores: the favourite is the species' own meat raw, the treat the same meat cooked; mutton and every other diet meat is plain food (+10). Herbivores get no picks until their real plant diets (the planned F2.4 diet tags) exist; the picks are proposed then. So no Beta species has a refused food today: the refused-food step and its key stay (the lead approved the mechanism) and no species file uses them yet. Rule for when one does: the animal skips its refused food in feeders and from the hand, except when its hunger band is URGENT or HARMFUL (`needs.band.hunger.urgent`, 0.25), when it eats it as plain food. The Gallimimus diet file has no meat, though FS F2.0 makes it an omnivore (dropped meat, eggs); F2.4 owns that gap.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `orderPause` | byte: NONE, STAY_EATING, STAY_DRINKING, FOLLOW_ASLEEP, FOLLOW_FLEEING | synced entity data, on change |
| `feedOutcome` per player | UUID → (reason byte, expiry), ≤ 8; a ninth evicts the oldest | server memory with expiry; not saved |
| `trustStall` per player | UUID → (STALLED_STRESS, game time), written by D1 `awardTrust`; current 1,200 ticks | server, not saved; same bound and eviction |
| recipient state per player in range | (sent reason incl. NONE, sent expiry, distance band <16 / 16..24, AFRAID latch) | server, not saved; made on range entry or start of tracking; removed on range exit, stop tracking, logout, dimension change |
| `ObservationLog` | 8 slots of primitives, one per actual roll: player UUID, game time, distance, channel (SIGHT, SOUND, THERMAL), D10 reason (OK, OUT_OF_RANGE, NO_LOS, SCORE_NONPOSITIVE; sight only), base %, final %, result (NOTICED, MISSED) | server, not saved, fixed arrays |
| client reason cache | entity id → (reason, expiry) | client; dropped on stop tracking |
`HoverReason` is an enum with explicit `id`, `priority` and lang key (never `ordinal()`). `ReasonPicker.pick(inputs)` is pure. A reason held by a condition has expiry `Long.MAX_VALUE`.

**Reason list, highest priority first.**
| # | Code | Shown to this player when | Text | Ends |
| --- | --- | --- | --- | --- |
| 0 | COLLAPSED | D12 downed flag set (every player) | "Collapsed" | the animal stands |
| 1 | WARNING_YOU | a personal-space threat display (F2.6) targets this player; not the D497 refusal display | "Warning you: back away" | display ends |
| 2 | REFUSED_* | a current `feedOutcome` for this player | "Won't eat: too stressed" / "Won't eat: not hungry" / "Won't eat: fed too recently" / "Won't eat this" | expiry |
| 3 | TRUST_STALLED | a current `trustStall` and the player within 16 blocks; any trust, zero included | "Trust not rising: stressed" | expiry or leaving 16 blocks |
| 4 | AFRAID_OF_YOU | D1 fearNow ≥ 30, latched off below 25 (re-read on each recipient scan, since fear fades while unseen); text by `flee_or_stand` and D1 `fearCause` | "Afraid of you" / "Hostile to you"; cause WITNESS: "…: saw you hurt its herd"; WITNESS_YOUNG: "…: saw you hurt its young" | latch off |
| 5 | ORDER_PAUSED | `orderPause` ≠ NONE | "Stay order kept: back after it eats" / "… drinks" / "Follow paused until it wakes" / "Follow paused until it is safe" | pause ends |
| 6 | KNOWS_YOU | familiarity ≥ 50, trust ≥ 50, fear < 10 | "Knows you" | condition false |
The breeding line (D430), mood face and need icons are unchanged; the reason line sits below the breeding line.

**Update.**
```
A. Feed resolver, the one server path for a held food (vanilla interaction: the server resolves the sender
   and checks reach). One use per player per tick. Steps in order; the first match is the outcome:
   0 D12 downed: not the owner → PASS; the owner goes on with steps 3 to 5 and, if accepted, the eat path
     only (hunger, one item, cooldown): no trust, no familiarity, no gesture, no D497 display or snap
   1 item in no dinosaur diet → PASS, no outcome
   2 stress ≥ 20 → STRESSED: D497 as decided (refusal, warning display, stress step, possible snap)
   3 not this species' diet → WRONG_FOOD; its refused food while the hunger band is above URGENT → WRONG_FOOD
     (URGENT or HARMFUL: it goes on as plain food, class factor 1)
   4 hunger > 0.75 → NOT_HUNGRY
   5 animal-wide 2,400-tick cooldown running → TOO_RECENT
   6 ACCEPTED: the existing eat path once (hunger += the diet value of that item, one item consumed),
     start the cooldown, then one accepted-feed result (player, class) to D1, which alone awards
     `taming.feed_trust` × class factor, fear relief and familiarity.
   Outcomes go to feedOutcome[player] (refusals: expiry now + 200; ACCEPTED clears it). Refusals keep the
   item. Steps 3 to 5: gesture(player), except while downed.
   F2.4's food search (dropped items) skips the refused food above the URGENT band; feeders use part H.
B. Gesture: one clip request "start if not playing" through the pose state, chosen by the active model set
   from clips the Art list marks Done: T. rex `shakehead`; Velociraptor Nublar model `shakebody` (its head
   shake); Dilophosaurus `head_shake`; Triceratops `headshake`; Brachiosaurus `shakehead`; Gallimimus
   `lookleft` or `lookright`, the side away from the player. Velociraptor Sorna model: none (head shake and
   look clips await export). No usable clip: the ordinary selector plays nothing. No sound, no particle.
   The F2.3 head-look layer, once built, turns the head away for 20 ticks.
C. Order pause. The CORE tame-command step that lets "stay" walk to food or water and pauses follow
   while asleep or in AVOID sets orderPause on entry and NONE on return. On change only.
D. Recipient update. Recompute the pick for one player on any input change: range entry or start of
   tracking; distance band change (read each F2.6 20-tick sensor scan); the sent expiry passing; a feed
   outcome (also an identical one: its expiry moved); a trustStall write; a threat display start or end;
   a D1 row write (trust, familiarity, fear, cause, trust decay materialised); a stress band change; an
   orderPause change; a D12 downed flag change; an eviction from feedOutcome or trustStall; and on each
   recipient scan, D1 fearNow crossing the AFRAID on or off line. Send DinoReasonPayload(entityId,
   reasonId, expiry) when (reason, expiry) differs from the sent pair, NONE included. Range exit sends NONE.
   The AFRAID latch is kept while a higher line masks it.
E. Client. The hover-box provider shows COLLAPSED while the synced downed flag is set, else the cached
   reason if now < expiry, else the orderPause line, below the breeding line. Unknown ids: ignore.
F. Observation log. DetectionService (F2.6) writes the player's slot at each actual awareness roll only, as
   D10 says (a sight roll with its visual() reason, base and final; a sound roll; a thermal check, F2.7);
   never for D1's visual() or sees() calls. A new player takes the oldest slot.
G. Debug Stick (creative or operator, existing gate; action bar only, BH.1). One server-side page selector
   per holder, sneak-use advances (shared with D5's tuning page). Observation page: the holder's most
   recent roll while it is in the log, one line per D10 reason:
   OK: "You: 3 s ago · 14.2 b · sight · base 40 % · final 48 % · noticed" (or "missed");
   OUT_OF_RANGE: "… · sight · out of range"; NO_LOS: "… · sight · no line of sight";
   SCORE_NONPOSITIVE: "… · sight · sight score 0 or less"; sound: "… · sound · final 60 % · missed";
   thermal (F2.7, its own channel): "… · thermal · noticed"; no slot: "You: no recent record";
   then "· trust 42 · fear 5 · known 30".
H. Feeder gauge with food identity (extends D195, F3.3). The gauge keeps its total % and the overflow
   slots as decided, and also saves portions by item: an ordered list of (item id, portions), at most 16
   ids; a 17th id and a legacy save's existing fill go to one anonymous bucket that every diet eater may
   use. Filling adds portions under the item's id (overflow stacks keep their item and convert in order).
   An eater debits one portion: the oldest portion it may eat; its refused food only in the URGENT or
   HARMFUL hunger band; anonymous portions always. Total % = the sum, as today. A feeder meal gives the
   D495 credit (+2) to the last hand-filler only, never a class factor; a hopper fill clears the filler.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Favourite, treat factor | 1.5, 2 | × hand-feed trust (+15, +20) | Choosing the right food tames faster | P6; the mod's `taming.meal_favourite` 1.5, `taming.meal_treat` 2 (`mind.json`) |
| Refusal line shown for | 200 | ticks | Long enough to read after a missed feed | Nublar's own (the mod's strip holds 7,000 ms, BookStrip.java:22) |
| Stall line current for | 1,200 | ticks | One calm minute, the D286 trust step | window Nublar's own |
| AFRAID line on, off | 30, 25 | D1 fear | No flicker at the edge | Nublar's own |
| KNOWS_YOU lines | familiarity 50, trust 50, fear < 10 | points | Marks a real keeper | Nublar's own |
| Head turned away | 20 | ticks | Reads as refusal, not threat | Nublar's own |
| Outcome and observation slots | 8, 8 | per animal | One paddock's visitors | Nublar's own |
| Gauge ids per feeder | 16 + anonymous | entries | Bounds feeder save size | Nublar's own |
| Hover range, look time | 24, 5 | blocks, ticks | Unchanged | D149 (the mod: server checks every 2nd tick, 48 blocks, 40 ticks, AskReading.java:26-29, 50-72) |

**Data and config keys.** Diet file `data/projectnublar/diet/<species>.json` gains optional `favourite`, `treat`, `refused`: one item id each. At load each class item id is resolved through the item registry to its description id (the form `valid_food_items` uses, `DietReloadListener`) and must be a key there. A class entry that fails (unknown item, not in the diet, the same item twice, or a `refused` that would leave no other food) is dropped with one log line naming the file; the diet itself still loads. (A whole broken diet file is skipped as today, with no built-in retry.) No Beta diet file sets `refused` today; only `favourite` and `treat` of the three carnivores are set. When F2.4 moves diets to tags, the three keys move with them and the same checks hold. The gesture table is a Java map by model set, checked against the bake (missing clips drop out, BL F2.0). TOML, server:
| Name | Type | Range | Default | Validation rule |
| --- | --- | --- | --- | --- |
| `taming.favourite_factor`, `.treat_factor` | double | 1..4 | 1.5, 2 | clamp |
| `reasons.refusal_show_ticks`, `.stall_show_ticks` | int | 20..2,400 | 200, 1,200 | clamp |
| `reasons.afraid_on`, `.afraid_off` | int | 0..100 | 30, 25 | off < on, else both default |
| `reasons.knows_familiarity`, `.knows_trust` | int | 0..100 | 50, 50 | clamp |
| `debug.observation_slots`, `reasons.outcome_slots` | int | 1..32 | 8, 8 | clamp; fixed at entity creation |

**Tests.** Each asserts the line or state change first.
- Unit `ReasonPicker`: COLLAPSED beats every input, then warning; a current refusal or stall beats AFRAID; unique priorities.
- Unit diet codec: `minecraft:beef` resolves to `item.minecraft.beef` and matches; a favourite not in the diet, two equal entries, or a refused only food → that entry dropped with one log line, the diet loads; a pack-only diet file with one bad class entry keeps its diet and its other entries.
- GameTest, each carnivore at hunger 0.5: T. rex raw beef → +15, cooked beef after the cooldown → +20; Velociraptor raw chicken → +15, cooked chicken → +20; Dilophosaurus raw porkchop → +15, cooked porkchop → +20; mutton for each → +10. Each feed raises hunger by that item's diet value and takes exactly one item; a treat in a feeder gives its filler +2, not +20.
- GameTest, refused-food mechanism on a GameTest-only diet file (a test species that refuses mutton): at hunger 0.5 mutton by hand → head gesture, mutton kept, "Won't eat this", trust unchanged; at hunger 0.2 (URGENT) the hand feed is eaten for +10.
- GameTest, part H: a feeder filled with 3 mutton then 3 beef: the test species eats the beef portions and skips the mutton at hunger 0.5, eats mutton at 0.2; a Velociraptor at the same feeder eats the mutton first (oldest); the total % matches the old gauge; save and reload keep the portions; a legacy save's fill is anonymous and eaten by both.
- GameTest: raptor at stress 25, player A offers chicken → D497 display plays and stress rises (unchanged); A sees "Won't eat: too stressed", not WARNING_YOU; bystander B at 10 blocks gets no payload.
- GameTest: raptor at hunger 0.9 → `shakebody`, meat kept, NOT_HUNGRY; the same refusal at tick 150 → a new payload with expiry 350; at 350 NONE is sent.
- GameTest: A feeds, B feeds within 2,400 ticks → B refused, TOO_RECENT, B's trust unchanged.
- GameTest: Triceratops offered meat → `headshake`, "Won't eat this"; a stick → no clip, no outcome; Gallimimus refusal → `lookleft` or `lookright`; Sorna raptor refusal → no clip, line shown.
- GameTest: nine players refused in one tick → 8 outcomes kept; the first player's line goes to NONE when evicted.
- GameTest: animal at stress 25, a player with trust 0 at 10 blocks for 1,200 ticks → "Trust not rising: stressed"; the player moves from 16 to 17 blocks → NONE.
- GameTest: a player hits a Gallimimus hard in front of its herd → a mate that saw it has a row (fear 20) and no line; a second hard hit it sees → "Afraid of you: saw you hurt its herd"; a refused feed by the same player shows the refusal first; a bystander player sees no line; with the player unseen inside 24 blocks the line clears once fear falls below 25, with no other event.
- GameTest, D12 switch on: a downed raptor: every player sees "Collapsed"; a non-owner's food → PASS; the owner's raw chicken at hunger 0.5 → hunger rises, one item used, trust and familiarity unchanged, no gesture; at stress 25 → refused with no display or snap; standing up clears the line. The breeding line and the worst-need icon stay as ranked.
- GameTest: an adult ready to breed with a reason → both the breeding line and the reason line show.
- GameTest: tame Triceratops on stay walks to water → STAY_DRINKING; back on its spot → NONE.
- GameTest: player inside a T. rex's space gets WARNING_YOU while the display runs (with the `roar` clip or with no clip); leaves → NONE at display end. A raptor's warning shows the line also when its placeholder `roar` stand-in is taken out of the clip set.
- GameTest: warning, then refusal, then KNOWS_YOU in order for one tracked player; out of 24 blocks (NONE) and back (line sent again) with the same entity tracked.
- GameTest: no input change for 2,400 ticks with a player at 10 blocks → 0 payloads after the first.
- GameTest: Debug Stick: a player behind cover at 12 blocks → after its next roll the page reads "sight · no line of sight"; an animal at aggression −100 % (sight range 0.85 × follow range) and a player between the two → "out of range"; a dark player in the open → "sight score 0 or less"; in front at 8 blocks after a success → base, final, "noticed", distance within 0.5 blocks; a thermal raptor's F2.7 notice through a wall → a THERMAL slot, never counted as a sight OK; 200 D1 `sees()` calls between rolls → no log write; nine players in range → the evicted holder reads "You: no recent record".
- GameTest, cost: one herd of 100 Gallimimus (`group_max` raised for the test), the 5-player fixture moving in 24 blocks for 2,400 ticks: assert ≥ 1 reason transition and ≥ 1 log write per player first; then payloads only on (reason, expiry) changes. Sequential ids and ids sharing one phase; timing measured apart.

**Cost.** Per sensor pass, per animal, per tracked player in follow range: one distance-band and expiry check, and one log write per actual roll (every 200 ticks per player in range, every 20 inside twice the personal space; a player behind cover still rolls and writes). For the 5-player fixture, averaged over a full 20-tick period (ids sharing a phase bunch into one tick): 100 animals give 25 checks and 2.5 to 25 log writes per tick, all primitive; picks only on input changes; more players scale both linearly. Feeding: one resolver run per use; a feeder debit scans at most 17 portion entries; the gauge saves at most 17 (id, count) pairs per feeder. Network: 1 byte of entity data on an order-pause change; one 13-byte payload to one player per change of that player's (reason, expiry). No new client-to-server packet: feeding and the Debug Stick are item uses the server already resolves and range-checks.

**Do not copy.**
- The mod plays the roar and angry-villager particles for every refusal (RefusalTelegraph.java emit): here a head gesture, and the D497 warning only when stressed.
- The mod refuses all food unless the animal is begging at that player (FeedingInteractionHandler.java:27-34): here each refusal names one cause.
- The mod's debug snapshot is built but never sent (FaunaDebug.java:90): here the Debug Stick page has its own GameTest.

### D7. Wounds that change what the animal can do
Package: F2.6 (rules, config), with F2.1 part B (the damage event of a section part, where D485 stores a decal) and F2.3 (the D92 limp selector). Serves or changes: D485, D06, D158, D523, D524, D528, D72, D430 (unchanged).
Decided (lead, 2026-12-08), P5:
- A leg wound cuts top speed by 30 % for about 2,400 ticks and selects the limp walk where the species has a done limp clip. Adds to D92.
- A head, leg or tail wound cuts strikes from that section to 60 %. Adds to D485.
- A leg-wounded animal counts as hurt prey for D520 (the 1.5 factor, once). Adds to D520.
- An active wound ranks the hurt icon as if health were 50 %. Adds to D149.
- Never for hatchlings and juveniles: only adults (growth above 0.75, BL:3645) take a functional wound.

**Kept as decided.** Section multipliers: head × 1.5, neck × 1.25, torso and legs × 1.0, tail × 0.5 (HM:95, D06). Decals and scars where each hit lands (D485). Limp below 30 % health (D92). D520's hurt factor below 30 % health. The D523 re-weigh and break-off and the D524 half dominance read health only.

**In game.** Two iron-sword hits on a Velociraptor's leg a few seconds apart lame it: it moves slower for about two minutes. A head-wounded T. rex bites softer; a tail-wounded Brachiosaurus whips weaker. A T. rex hunting a herd picks the lamed Gallimimus. A wounded animal at full health shows the hurt icon. A content animal mends sooner. Young animals take decals only.

**State.** One wound record per adult. Three slots: HEAD, LEG, TAIL. Neck and torso keep decal and multiplier only.

| Field | Type and range | Lives where |
| --- | --- | --- |
| `strain[3]` | float ≥ 0, health lost on that section | saved |
| `strainTick[3]` | long, game time of the last strain change | saved |
| `woundEnd[3]` | long, game time; 0 = no wound | saved; in the snapshot |
| `mendFactor[3]` | float, the D109 regen factor stored with each end | saved |
| leg speed modifier | transient attribute modifier `projectnublar:leg_wound` | rebuilt from the record |
| Snapshot `FunctionalWoundSync` | entity id, 3-bit mask, up to 3 end times, ≤ 29 bytes | at most one per event, only when mask or ends changed; on start of tracking |

**Update.** Every event runs the same three steps: collect, rebuild, publish.
```
handle(event):                                    // events: section damage, need step, band change, load, config reload
  before = snapshot()
  if !animal.isAdult(): clearAll()               // clearAll: strain, ends, modifier; growth <= 0.75
  else:
    clearExpired(now)
    if event is DAMAGE: addStrain(event)          // after expiry, so a torso hit still publishes an expiry
    if event is BAND_CHANGE: for each active s:
         woundEnd[s] = now + round((woundEnd[s] - now) * mendFactor[s] / newF); mendFactor[s] = newF
  rebuildEffects()                                // remove only its own modifier; add effects from the final state
  if snapshot() != before: send()                 // one packet per event at most

addStrain(DAMAGE{section, healthLost}):           // one finalised damage event of a section part, after armour (F2.1 part B)
  if !animal.isAdult() || slot(section) == NONE: return            // adults only (growth > 0.75)
  s = slot(section); if woundEnd[s] != 0: return                    // one per section; hits do not extend it
  limit = share * animal.getMaxHealth()
  strain[s] = max(0, strain[s] - limit * (now - strainTick[s]) / leakTicks) + healthLost; strainTick[s] = now
  if strain[s] >= limit: strain[s] = 0; mendFactor[s] = contentment.regenFactor()   // D109: 1.25 / 1.0 / 0.5
                         woundEnd[s] = now + round(mendTicks / mendFactor[s])

rebuildEffects():
  LEG active                 -> speed × (1 − legSpeedCut); D92 limp selector = health < 30 % OR leg wound
  any slot active            -> at the attack track's hit tick (FIGHT, HUNT): damage × strikeFactor when the striking bone (D335) is in an active slot;
                                spit reads the factor at launch and keeps it on the projectile for impact damage only;
                                nausea, poison and blindness keep their own D499 switches and are not scaled
  LEG active                 -> HUNT prey pick: needs.prey_hurt_factor applies once (also when below 30 % health)
  any slot active            -> hurt need ranks as min(health %, 50 %) in the D149 ranking (client reads the mask)
```
- Events: section damage (falls through the D485 decal resolver, the lowest leg; in the far 4-part layout, HM:326, a ray past a missing leg misses as today); the CORE need step every 20 ticks phased by id; the contentment band change; load (validate slots: end 0 or > 0, strain finite and ≥ 0); a growth step that makes the animal an adult (nothing to clear, strain starts at 0).
- Other speed modifiers (the D12 `projectnublar:downed` lock) have their own ids: rebuild never adds or removes them, and their removal never touches the wound. A wound that ends during a collapse is cleared at the next need step from its own `woundEnd`.
- Herd: journeys run at the leader's speed; a leg-wounded follower still catches up (1.2 × 0.7 = 0.84 of base, above the journey's 0.8).
- Hatchlings and juveniles (growth ≤ 0.75): decals only, by the lead's answer. A slowed young animal would also pass the 16-block `FollowParent` line, and no parent rule waits.
- Clips: the Art list marks no limp clip done for any species (Art:286, 494, 540, 755, 972, 1148, 1332: placeholder or missing); the T. rex `injured` needs conversion (Art:297; retarget, Art:173). The leg wound works with no clip: the cut is an attribute, and the ordinary selector plays limp only where the species has a done limp clip, else walk.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Wound limit | 0.25 | share of max health, as health lost after armour | Raptor (35): 8.75; Triceratops (140): 35 | Nublar's own. BoD counts the accepted part-hit amount toward a flat 6 (`DragonBase.java:472-481`, `nightfury.json:limit`) |
| Leak | limit ÷ 600 | health per tick | A full limit drains in 600 ticks with no hit | Nublar's own rate; BoD drains 0.01 per entity update, 600 updates for 6 (`DragonBase.java:503-505`, `nightfury.json:mend_per_tick`) |
| Mend time | 2,400 | ticks at regen factor 1.0 | 2 min slow or weak | `nightfury.json:grounded_ticks` |
| Mend, content / distressed | 1,920 / 4,800 | ticks | Care shortens it | D109 × 1.25 / × 0.5 |
| Leg speed cut | 0.3 | share of top speed | Slower in every gait | Nublar's own |
| Strike factor | 0.6 | × damage | Weaker strikes | Nublar's own |
| Hover rank value | 50 | % health equivalent | Hurt icon competes with other needs | Nublar's own |

Worked: a Triceratops leg (limit 35) leaks 0.058 health per tick; five 8-health hits after armour in quick succession pass 35, three cannot. The sword example assumes about 5.8 health lost per iron-sword hit on a raptor (vanilla armour rule, inferred).

**Data and config keys** (server TOML).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `wounds.share_of_max_health` | double | 0.01..1 | 0.25 | clamps |
| `wounds.leak_ticks` | int | 20..24,000 | 600 | clamps |
| `wounds.mend_ticks` | int | 20..168,000 | 2,400 | clamps |
| `wounds.leg_speed_cut` | double | 0..0.9 | 0.3 | clamps |
| `wounds.strike_factor` | double | 0..1 | 0.6 | clamps |
| `wounds.hover_rank_percent` | int | 1..69 | 50 | clamps |

The Debug Stick shows strain, limit and end tick per slot. Exact times stay off the hover box (D149).

**Tests.**
- GameTest: a raptor leg takes 5 health, no wound; 80 ticks later 5 more (strain 8.83 ≥ 8.75): exactly one wound and one packet, speed × 0.7. The same pair 100 ticks apart (8.54) or 700 ticks apart: no wound.
- GameTest: a head-wounded T. rex bite deals 0.6 × its unwounded bite and its speed is unchanged; a T. rex picks the leg-wounded of two equal full-health Gallimimus; a head-wounded Gallimimus beside an unwounded one gets no prey preference.
- GameTest: a leg wound expires, then a torso hit arrives before the need step: one packet with an empty mask, and the speed cut is gone.
- GameTest: two band changes during one wound (uneasy → content → distressed): the end equals now + remaining × 1.0 / 1.25, then × 1.25 / 0.5 (stored factor used each time).
- GameTest: save during a wound, load after its end: no speed cut on the first tick; a hit on that tick starts fresh strain.
- GameTest: a fall of 10 health strains LEG; a hit aimed at a leg in the far 4-part layout that misses adds nothing.
- GameTest: a head-wounded Dilophosaurus spits; the wound mends while the glob flies; impact damage is 4 × 0.6.
- GameTest: a hatchling (growth 0.3) and a juvenile (growth 0.7) losing half their health on a leg: decal, no wound, no packet; at growth 0.76 the same hits wound.
- GameTest: a leg-wounded raptor of a species with no done limp clip plays walk and moves at 0.7 speed.
- Client GameTest: a full-health leg-wounded Gallimimus with all needs above 70 shows the hurt icon; after the wound ends it shows none.

**Cost.** Per adult: 0 per tick outside events; 3 long compares per need step. 100 animals with balanced ids: on average 15 compares per tick (ids on one residue bunch them on one tick in 20). Packets: at most one per event, only on change. Save: about 60 bytes.

**Do not copy.**
- A tick countdown on the animal (`DragonBase.java:494-495`): a skipped tick would lengthen the wound. Nublar stores an end game time.
- One wound rule on one species with a flat limit (`nightfury.json:part`, `limit`): Nublar scales the limit by max health on every species.

### D8. Spreading client and server work across a herd
Package: F2.1 part B (client leg IK, server neck and tail bend), F2.2 (keyframe frame skip), F2.3 (layer runner, tail lag), BH.1 (distance band, fast-path switches). Serves or changes: D393 and HM:662 (rates unchanged, phased), D299 (stays behind its profile gate), D328 (stays pending), D397, D403.
Decided (lead, 2026-12-08), set without a question (P20): a 4-block margin on each side of every distance line, as config start values:
- the D326 lines: the server distance band at 64 and 128, the part layout at 64, and the client cube cut at 48 only if D299 passes its profile gate. Answers D326 (`perf.d326_gap_blocks`, `detail.d326_gap_blocks`).
- the lines this design adds: D393's client leg IK lines at 32, 48 and 64; the F2.3 layer hold at 32; each F2.2 frame-skip step; the 32-block server bend cadence (HM:662). Adds to D393, F2.2, F2.3 and HM:662 (`detail.added_gap_blocks`, `perf.added_gap_blocks`).
Still open: D299 (cube cut, behind its profile gate) and D328 (skip IK when not drawn); this design does not decide them.

**In game.** In a herd 40 blocks away, the every-other-tick leg work and the every-fourth-tick bend work of a group with spread ids fall on different ticks instead of the same one. Phasing by id is not a limit: animals whose ids share a phase still solve together, and no frame-time gain is promised before the BH.1 profile measures it. An animal grazing on a detail line stops switching leg modes. A herd resting inside 32 blocks costs almost no tail-lag work until something moves.

**What exists, kept.** Sensor and slow-work phase by id (BH.1). Body pose re-solve only on change, cache 10 ticks offset per animal (F2.1 part C). Legs freeze and feet pin when the animal stops (F2.1 part B): the leg rest; nothing is added. D328 skip-if-not-drawn stays pending and separate.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Client bands: legs (0 full, 1 half, 2 root shift, 3 none), layers (0 run, 1 hold), skip step (≥ 0), cube cut (0, 1; only if D299 passes) | byte each; unset on spawn and after a qualifying teleport | field on the client entity |
| Render sample counter | int, render frames of this animal | field on the client entity (not ticks) |
| Server bend band (0 every tick, 1 every 4) | byte | field on the server entity |
| Nearest player distance | the BH.1 sensor's value | brain memory (BH.1), re-measured on start of tracking |
| Tail-lag rest flag, still count, held driving pose (posed hip and tail-root bones), held leg capsules, held ground plane | boolean, byte, floats | client entity |
| Bend inputs and output at the last solve (server) | exact copies: root position, yaw history, body-pose bytes, baked spine sample for this tick, growth, bend side; joint angles | server entity |

**Update.**
```
due(gameTime, period, id) = floorMod(gameTime + id, period) == 0       // the BH.1 phase rule
band(d, lines[], was, gap):
  if was unset: return the band of d with no gap                        // first sample from the real distance
  b = was
  while b < lines.length && d >= lines[b] + gap: b++                    // farther only past line + gap
  while b > 0 && d < lines[b-1] - gap: b--                              // nearer only inside line − gap
  return b

// Client tick, per tracked animal (F2.1/F2.2 distance measure unchanged).
// Qualifying teleport: the animal or the camera moved > 16 blocks in one tick (the D397 rule) -> all bands unset,
// the next frame samples a pose and the next tick solves IK.
legBand = band(d, [32, 48, 64], legBand, gapAdded)                     // P20 added lines
if legBand == 1 && !due(level.getGameTime(), 2, id): reuse the last IK result, lerped      // D393 rate
layerBand = band(d, [32], layerBand, gapAdded)                          // hold past 32 (F2.2), as decided
if D299 passed: cubeCut = band(d, [48], cubeCut, gapD326)               // D326 line; else no cube cut
// Render frame: skip step from the F2.2 formula (distance ÷ 20, size rule kept), banded with gapAdded.
// Sample bones when floorMod(sampleCounter + id, skip + 1) == 0 (inferred reading of "skip"); first frame always samples.
// The clip clock and its keyframe events advance every tick whatever the sampling; server events run from the start tick.

// Server: bend band from the BH.1 nearest-player value (gapAdded); BH.1 forced band 0 (target, threat, fence contact) forces every tick.
if bendBand == 1 && !due(gameTime, 4, id): keep the last bend                 // HM:662 rate
// BH.1 distance band [64, 128] and the part layout [64] (HM:326, server-owned) use gapD326.
// Nearest-player latency: start of tracking re-measures at once; a player who teleports while already tracking
// is seen at the next BH.1 sensor run: at most 20 × (1 + band) ticks, so ≤ 60 ticks (stated, tested).
```

**Rest.**
- Client tail lag (visual only): rest when for `chain_rest_updates` ticks the posed driving bones (hip and tail root, after clips and body pose), the posed leg capsules and the ground plane each stay within `chain_rest_eps` of their held values, and the spring's velocity and residual are below `chain_rest_eps`. Every tick and before every draw it compares those three against the held values and wakes on any change or restart; a clip identity or layer weight alone is not trusted. The client switch ships `off` and is set `on` only when the leg-only and ground-plane tests below pass. A resting layer still adds its held state every frame, so it is not "not run" and never fires the 10-tick restart (D397, D403). Any restart event clears the rest. Ten updates last 0.5 s here (client tick, inside 32 blocks).
- Server bend: rest only at a proven fixed point. The bend is a deterministic function f(inputs, previous state) (HM:654). Rest when (a) every input is bit-equal to the previous update's inputs, (b) the previous update's output equals its own starting state (f made no step), and (c) the per-level change map has no change in any chunk that the chain's tested cells touch since that update. Then f returns the held state again, every joint included, so hit parts equal a fresh solve. A moved root, a changed yaw history, a new body-pose byte, a clip that moves any spine joint, a chunk load or unload, or a block change wakes it before the next solve. No threshold, so no drift adds up. If a builder cannot keep f deterministic (for example a solver that reads state outside these inputs), the server bend never rests and only the client rests.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Gap | 4 | blocks, each side | No mode flicker at a line | `RigLod.java:74-86`, Entity path only (F27) |
| Client rest after | 10 | client ticks (0.5 s) | Tail lag rests | Nublar's whole-chain test; FAUNA counts per link in contact, 10 updates below 0.002 blocks (`AxialChain.java:489-495`, `1069-1083`; 2 s at quarter rate) |
| Client rest threshold | 0.002 | blocks per tick, spring velocity and residual | | `AxialChain.java:494` |
| Half-rate phase | id mod 2 | | legs 32 to 48 | D393 rate; phase form `RigLod.java:98-100` (AxialPass path; FAUNA's leg path through the FAUNA-typed overload is unverified, `RigLod.java:35-37`) |
| Quarter-rate phase | id mod 4 | | server bend past 32 | HM:662 rate |

**Counts.** Balanced fixture (sequential ids), whole group in one band: average per tick. Phasing spreads a balanced group; it is not a hard limit. A same-phase group (all ids ≡ 0 mod 4) keeps today's peak: 200 chains on one tick in 4 at 100 animals.

| Work | Rule | 20 | 50 | 100 |
| --- | --- | --- | --- | --- |
| Client leg IK, 32 to 48 | every 2 ticks | 20 on even ticks → 10 every tick | 50 → 25 | 100 → 50 |
| Server bend past 32 (neck + tail) | every 4 ticks | 40 chains on 1 tick in 4 → 10 | 100 → 24 or 26 | 200 → 50 |
| Tail-lag keep-out tests, resting Gallimimus inside 32 (5 tail parts × (2 leg capsules + ground)) | rest | 300 → 0 + 20 wake checks | 750 → 0 + 50 | 1,500 → 0 + 100 |
| Server bend wake checks for resting chains | rest, per due update | 40 input compares + one change-map read per distinct chunk that the chain's tested cells and their solver neighbours touch: ≤ 4 per chain for a footprint under 16 blocks (≤ 160) | 100 + ≤ 400 | 200 + ≤ 800 |
| Distance searches | BH.1 sensor | 0 new | 0 new | 0 new |

**Data and config keys.**

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `detail.d326_gap_blocks` (client, cube cut) | int | 0..16 | 4 | clamps |
| `detail.added_gap_blocks` (client, legs, layers, skip) | int | 0..16 | 4 | clamps |
| `perf.d326_gap_blocks` (server, band, part layout) | int | 0..16 | 4 | clamps |
| `perf.added_gap_blocks` (server, bend cadence) | int | 0..16 | 4 | clamps |
| `perf.chain_rest` (server) | enum `on`, `off`, `compare` | | `on` | BH.1 fast-path switch; `compare` solves anyway and logs mismatches |
| `detail.chain_rest` (client) | enum `on`, `off`, `compare` | | `off` until its tests pass | as above |
| `perf.chain_rest_updates` (client) | int | 2..100 | 10 | clamps |
| `perf.chain_rest_eps` (client) | double | 0.0001..0.1 | 0.002 blocks | clamps |

**Tests.**
- Unit `DetailBandTest`, gap 4: unset at 35 gives 1 (no gap on first sample); from 0, 35 stays 0, 36 gives 1; from 1, 29 stays 1, 27 gives 0; from 0, one check at 70 gives 3. Gap 0 gives today's lines.
- Unit: D326 gap 4 with added gap 0: the part layout holds at 66 coming out and the leg band switches at 32 exactly; the reverse setting: the leg band holds at 35 and the part layout switches at 64 exactly.
- Unit `PhaseTest`: sequential ids: 50 due per tick at period 2; 25 at period 4 (24 or 26 chains for 50 animals). Same-residue ids: all due on one tick (documented, not a cap).
- Client GameTest (Fabric, hidden desktop): 100 sequential-id Gallimimus at 40 blocks: every animal solves exactly 100 times in 200 ticks, and the per-tick count is 49 to 51.
- GameTest, `perf.chain_rest = compare`: a grazing herd for 2,400 ticks logs at least one rest, one wake and one fresh solve, and no mismatch (part boxes equal).
- GameTest: a Brachiosaurus tail bent against a log rests; the root moves 0.001 blocks: wake, and the new parts equal a fresh solve; a clip moves only a middle tail joint: no rest; the log is removed: wake on the next due tick and the tail part moves back.
- GameTest: a player teleports next to a band-2 animal from outside tracking range: band 0 and the full layout on the tick tracking starts. A player who already tracks it teleports to 10 blocks: band 0 within 60 ticks, not later.
- GameTest: a tail resting across a four-chunk corner: one wake check reads 4 chunks; a block change in any one of them wakes it.
- Client unit: tail lag, body still 10 ticks with the spring still moving: no rest; spring settled: rest, keep-out tests 0; first turn: step resumes from the held state with < 1° change in that frame.
- Client unit: rest held, then an idle clip moves only a leg (root speed, yaw and layer weights unchanged): wake before the draw and a keep-out test runs; the ground plane drops one block: wake.
- Client unit: first render after spawn and after a 100-block teleport (animal or camera) samples a pose; a footstep marker that falls between two samples still plays once.
- Frame gate: 20 Gallimimus inside 32 blocks keep the F2.3 gate with `detail.chain_rest` on and off.
- Measurement, not a pass mark: the BH.1 profile records frame time for 20 and 100 Gallimimus at 40 blocks, sequential and same-phase ids.

**Cost.** Per animal per tick: ≤ 4 client band calls and ≤ 1 server band call, each walking at most the crossed lines; 1 `due` call per reduced-rate solve; no allocation, no new distance search (the BH.1 sensor gives the server distance).

**Do not copy.**
- The band memo in a static map keyed by boxed entity id (`RigLod.java:17`, `31-33`): Nublar keeps the band on the entity.
- A per-link rest counter with a motion threshold (`AxialChain.java:494`): on the server that could hold a pose that a fresh solve would change.

### D9. Field guide that fills in from watching
Package: Unassigned backlog (the tablet row, BL:7266; not in Beta). Serves or changes: D493, D494.
Decided (lead, 2026-12-08), built with the tablet:
- The tablet hosts the field guide, which fills in per player from watching. Still backlog; nothing in Beta.
- "Species page complete" is a fourth per-species advancement beside D493's three (first hatched, first raised to adult, first tamed). Adds to D493.
- The tablet gets an animated in-hand model. Settles D494 for the tablet. New art for the artist: an Art list row for the tablet model and its clips. The field-guide logic depends on neither, but the tablet is accepted only with the artist's approved, working animated in-hand model.
- Neighbour, designed with the tablet and not here: a list of all the player's park animals with mood, worst needs, wound state and place; what counts as "the player's park" is decided there.

**In game.** A player who watches a Triceratops herd graze, lie down at dusk and snort a warning finds those facts on its tablet page. Unseen facts show "?". Known facts are hedged at first and plain from 75 % of the page. Each player learns for themself. A new species file fills its own page with no guide code. BoD grants a starter set of facts when a player meets, kills, tames or bonds a dragon and adds learned facts on top (`Lore.java:190-217`); fact-by-fact observation is Nublar's own.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Fact id | record: kind (enum), resource id (namespaced, or none), window start and end (ticks, or none); saved and sent as separate fields, never one joined string | codec |
| Catalogue per species | fact ids built at load from species data, only for facts the species can earn; version number | server; sent at login and after each successful reload |
| Known facts | species id → insertion-ordered set of fact ids; ids outside the catalogue kept up to 32 per species and for at most 8 species no longer loaded, oldest dropped (Nublar's own) | saved on the player |
| Progress | known ∩ catalogue ÷ catalogue | computed, never saved |

**Fact kinds.** A kind enters a species' catalogue only when that species can earn it.

| Kind | Built from | Earned when the observer sees |
| --- | --- | --- |
| `met` | — | any qualifying observation of the species |
| `eats` + item id | the same resolved item set that the F2.4 food check uses at runtime (the species diet file and, once they exist, its F2.4 diet tags, BL:4747, 4762), rebuilt with the catalogue at each data and tag reload; today the file's keys are description ids such as `item.minecraft.beef` (`diet/velociraptor.json:2-10`), and a key that resolves to no item is left out with one log line | a bite of that item (F2.4) |
| `refuses` | D497 | a stressed animal refuses food |
| `sleeps` + window | each species window (`sleep_windows`, or the built-in diurnal window) | the animal asleep in its effective window (D150 offset, nocturnal gene) that derives from this species window |
| `warns` | species with a warning display (D230); not Gallimimus (D218) | a warning display (F2.6) |
| `alarm` | flee species only (D218) | a flight with the alarm call |
| `group` | `group_size_min` ≥ 2 | a group of at least max(2, `group_size_min`) adults |
| `hunts` + clade id | meat-eaters (D390): `prey_preferences` clades not in `avoids` or `never_attacks` (D438), and only a clade that some loaded species has | a hunt start on that clade |
| `calms` | D287, D286 | a hand-feed that gains trust |
| `hatch` | only when `hatch_success` > 0 and `features.breeding` is on | a nest egg of the species hatching (F2.5) |

**Update.**
```
observe(player, animal, fact):                       // one check, shared by both hooks
  if knows(player, fact): return                     // set lookup first
  if distanceSq(player, animal) > 32 * 32: return    // 32 blocks: BoD's distance-only encounter, EncounterDetectionSystem.java:8-13
  if angle(player look, animal) > 60°: return        // server-side look check, Nublar's own
  if !clearSight(player eye, animal): return         // one ray, solid blocks block it
  grant(fact), and `met` if new; send one delta tagged with the catalogue version; criteria below

// Hook 1, animal events (eat, refuse, sleep start, warning, alarm flight, hunt start, trust gain, hatch, group formed):
for player in animal's tracking players: observe(player, animal, factFor(event))      // group: once per group, at the leader
// Hook 2, arrival: the F2.6 notice roll already visits each player in follow range (D15).
// On that visit, only for that player: observe(player, animal, met); at a group leader also observe(player, leader, group).
```
- Sync: on login and after each successful reload the server sends the catalogue (version v), then this player's known-fact snapshot (v), then deltas tagged v. A client drops a delta whose version is not its catalogue's.
- Tier: 0 not met; 1 met and progress < 0.75; 2 progress ≥ 0.75 (`Lore.java:32`, `228-229`). Text: lang `guide.projectnublar.fact.<kind>.<tier>`, arguments from species data; unknown facts show "?".
- Criteria: `projectnublar:guide_tier` (species, tier 2) and a separate `projectnublar:guide_complete` (species) that fires only on the change from below 1.0 to 1.0. One advancement per species, "<Species> page complete", uses `guide_complete`, beside the three D493 advancements.

**Tests.**
- Unit: every catalogue entry of the six species has an event that species can make (Gallimimus has `alarm`, no `warns`); a pack species with `hatch_success` 0 has no `hatch`; the `eats` facts equal the F2.4 resolved diet set of each species (today 8 for the raptor); 75 % fires the tier criterion and not completion.
- Unit: two items with the same path and different namespaces round-trip through save, catalogue sync and delta as two facts.
- GameTest: an observer 20 blocks away facing the eating animal gets `eats` and `met` once; one facing away, one behind a stone wall and one at 40 blocks get nothing; a solo T. rex gives no `group`.
- GameTest: five players arrive one by one at a formed group: five look tests, one `group` grant per player who faces it.
- GameTest: one player earns every fact of the Gallimimus catalogue end to end; progress reaches exactly 1.0, completion fires once and grants "Gallimimus page complete"; a second player's page is unaffected.
- GameTest, on a test diet tag: an item added to the tag gives an `eats` fact after reload, a removed one leaves the catalogue; a player who watches a raptor bite a diet item gains its `eats` fact.
- GameTest: reconnect with no new observation shows the same progress; a reload that reorders, removes and brings back a diet entry keeps a connected client equal to the server; a stale delta after a new catalogue is dropped; churn through 20 removed species keeps at most 8 retired species.

**Cost.** 0 work in an interval with no event and no notice roll. Per event: tracking players × one set lookup, then distance, look and at most one ray per player who lacks the fact. Per notice roll: one set lookup, and the look test only for a player who lacks `met` or `group`. A test counts events, look tests, rays and grants in an active and an idle interval.

**Must exist first.** The tablet item and screen. For acceptance, the approved animated in-hand model (Art list row). The F2.0, F2.4, F2.5 and F2.6 events above. The D438 prey lists.

**Do not copy.** A per-dragon, per-tick loop over every level player with a timestamp map per pair (`DragonDiscoveryEventHandler.java:25`, `36-54`): Nublar works on events and the existing notice roll only.

### D10. Senses: sight score, hearing ranges, noise investigation
Package: F2.6 (Detection), with species keys for F2.1 and an IDLE behaviour for F2.0. Serves or changes: D162, D15, D165, D63 (served); D112 "detection + I points" and F2.7 hyper intelligence "+15 % detection" (served, kept on top of P22's product); BL F2.6 Detection "chance is 25 to 85 % by distance and activity" (the distance scale is now filled); BL F2.6 Detection last bullet and D262 "a nocturnal or cathemeral animal sees farther at night" (changed: graded darkness); BL F2.6 Detection, Sight bullet "Sneak scales range by 0.8, floor 2 blocks." (removed).
Decided (lead, 2026-12-08):
- P22: base visual chance = D162 activity level × sight score. The light term replaces the fixed night sight-range factor. It removes BL F2.6 Detection: "At night, one sight-range factor comes from the Nocturnal gene: a nocturnal or cathemeral animal sees farther at night, and a diurnal one sees less far." The plan's D112 (+ I points) and F2.7 hyper intelligence (+15 points) stay and are added once, with the result held to 0..100 %.
- Darkness: an animal with the Nocturnal gene ignores the light term; otherwise a cathemeral species (T. rex, Velociraptor, Dilophosaurus, D97) takes half, 0.4 × (1 − light ÷ 15), and a diurnal species the full 0.8. Changes D262 to this graded rule. Sleep and activity windows are not touched here (the FS F2.0 Nocturnal row still moves them).
- Sneaking: the D162 sneak level (25 %) stays, and so does the small-target term, which a shorter sneaking player raises by itself. The separate range factor goes: BL F2.6 Detection, Sight bullet, "Sneak scales range by 0.8, floor 2 blocks." The mods' 0.45 crouch term (`F/sense/SightSense.java:25`, `F/sense/SenseTuning.java:17`) is not taken.
- P14, P23: hearing range by sound type × the species hearing value; a moving listener hears less far, down to 40 % at a run; alarm calls are never reduced. Fills the unset hearing radius of BL F2.6 Detection "Sound".
- P11: after more than one unexplained noise from one place, a calm animal of any species walks there, looks around and returns. It never overrides fleeing, fighting, hunting or sleeping. New.
- P15: an optional species blind spot, 0 for all six species, stored and checked but not read by the live score. New species key.
Set without a question:
- Vanilla game events reach 16 blocks at most (P14). Block (18) and fight (24) keep their base ranges; after hearing and motion, any vanilla event is cut to 16. Nublar's own events register at their greatest reach (hearing 2): voice 40, roar 128, call 128, alarm call 128.
Still open:
1. P22: "an animal with the Nocturnal gene ignores it". Does any positive Nocturnal value count, or only +50 % or more (the value that moves the window one step, FS F2.0)? Does −50 % or less give a cathemeral carnivore the full 0.8? Until answered: any positive Nocturnal value gives 0; zero or negative values keep the species term.
Values the F2.6 task plan must set, per species: `view_cone_degrees`, `follow_range` and `hearing` (unset in all six files). Until then: no angle penalty, sight range = the follow-range attribute the F2.6 sensor already uses, hearing 1.0.

**In game.** A player who walks toward a Triceratops at noon in the open is noticed far off. At midnight, or in a dark cave, the same player gets much closer; a raptor in the same dark loses half as much, and an animal with the Nocturnal gene loses nothing. Seen from the side, or while swimming, a player is noticed later. Breaking a block 15 blocks behind a resting raptor makes it hear; a Gallimimus that runs hears less than one that stands. A player who digs twice behind a hedge makes one calm Gallimimus walk over, look and sniff, and walk back. If the player is there, the herd's normal startle and alarm follow.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| noise slot | (pos BlockPos, count int 0..`noise_count_cap`, lastHeard long game time) or empty | field on the animal, not saved; one slot per animal; stale (older than `noise_forget_ticks`) on every read counts as empty |
| investigation | (origin Vec3, dest BlockPos, heard long, claim id, lookUntil long or unset, phase OUT / LOOK / BACK) | fields on the InvestigateNoise behaviour, not saved |
| `INVESTIGATE_COOLDOWN` | unit | server memory, expiry `investigate_cooldown_ticks` |
| explained place | (pos, until long game time) or empty | field on the animal, not saved |
| `DinoGroup.investigation` | (member UUID, place, claim id, until long) or empty | group field, not saved: one claim per group |
| `DinoGroup.handled` | ring of `handled_places` (place, until long) | group field, not saved |
| `behaviour.view_cone_degrees`, `follow_range` | planned keys (SR) | species JSON, unset in all six files |
| `behaviour.hearing` | double 0..2 | species JSON, new, optional |
| `behaviour.blind_spot_degrees` | double, ≥ 0 | species JSON, new, optional, 0 in all six files, not read by the score |
Nothing is synced.

**Update.**
```
// 1. Visual sample. visual(o, t): o's view of target t at the current tick -> (los, score, reason).
//    reason OK | OUT_OF_RANGE | NO_LOS | SCORE_NONPOSITIVE. Pure: no roll, no log, no memory write.
//    It does not test sleep: callers do, so a sleeping animal never sees.
R = sight range (follow range × existing factors: weather, aggressive mood 1.5 (D102), aggression gene
    0.85..1.15 (P24; D5 row 2, `genes.aggression.notice_range_spread`)); no sneak factor
d = eye-to-eye distance; if d > R: OUT_OF_RANGE
if not o's line of sight to t (vanilla per-tick sight cache: one ray per new pair per tick): NO_LOS
off = angle between o's head look and t's eyes; outer = view_cone / 2, inner = outer × inner_cone_share
angle = 0 if no view cone; else 0 if off < inner; else 1 if off >= outer; else (off − inner) / (outer − inner)
        // inner = outer gives a step at outer, with no division
small = 0.3 × (1 − min(1, w × h / 1.08))                                         // w, h = target box
water = 0.35 if the target is in water
light = block-and-sky light at the target's block after night darkening (Level.getMaxLocalRawBrightness)
k     = 0 if o has the Nocturnal gene (Still open 1); else 0.4 for a cathemeral species (D97); else 0.8
score = 1 − d / R − angle − small − water − k × (1 − light / 15)                 // blind spot not read (P15)
reason = OK if score > 0, else SCORE_NONPOSITIVE
sees(o, t) = o awake and visual(o, t).reason == OK. D1 calls sees() (visual() plus the awake check) for presence,
lastSeen and witnesses at the tick it needs, so a sleeping animal neither sights nor witnesses; this changes no roll timer and writes no Debug Stick line.

// 2. Awareness roll (BL F2.6: one per episode, every 200 ticks; every 20 inside 2 × personal space;
//    first due phased by id). o awake, player in follow range:
v = visual(o, player); base = D162 level × v.score if v.reason == OK, else 0       // P22
final = 0 if base == 0, else clamp(base + I / 100 + (0.15 if o carries hyper intelligence), 0, 1)
//    I = the D112 intelligence rating (D4 rating reader). A heard player event (part 3) uses the same
//    final with base = its D162 level. Noticed if a draw < final.
Debug Stick, per actual roll only: reason, base, final, result.
Thermal detection (F2.7) stays its own channel behind walls, by F2.7's range and rule: it makes no visual
sample, and D1 never counts it as sight.

// 3. Hearing. The F2.6 VibrationSystem listener (species event tag, 40-tick cooldown, BL F2.6). The test
//    runs in the User's canReceiveVibration, before vanilla's occlusion ray:
range = base(type) × min(hearing, 2) × move; then min(range, 16) for a vanilla event; min(range, 128)
move  = 1 − 0.6 × min(1, own horizontal speed / 0.25); 1 for `projectnublar:alarm_call` only
heard if range > 0 and distance <= range (distance between block positions, vanilla's measure)
Listener radius = the largest range this animal can have (<= 128). Vanilla picks sections by the event's
radius and filters by the listener's radius (GameEventDispatcher.post, EuclideanGameEventListenerRegistry.
getPostableListenerPosition), so the 16 cut above is what holds the limit.
Vanilla ignore_vibrations_sneaking stays: a sneaking player's steps are silent (VibrationSystem.isValidVibration).
A heard alarm call is a sound only. The alarm reaction stays F2.5's: the herd alarm in the group, and
other herbivore species within 8 blocks (D63); a hurt member's panic box is unchanged.

// 4. Noise investigation (P11). Note: on each heard event that is unexplained, meaning its source is not
//    in the animal's visible list, not its own group, parent or young, and not inside its explained place
//    or a live place of DinoGroup.handled.
if slot stale or empty or dist(pos, slot.pos) > place_radius: slot = (pos, 1, now)
else slot.count = min(cap, count + 1); slot.lastHeard = now
// Behaviour InvestigateNoise: IDLE activity (rung 9), tried before the idle pool. AVOID, FIGHT, HUNT,
// FEED, REST, HERD_TRAVEL, BREED and SOCIAL always win; a higher activity that starts stops it.
start if: slot not stale, count >= 2, not explained, stress band calm, no INVESTIGATE_COOLDOWN, and
          DinoGroup.investigation empty, expired or held by a member no longer loaded
  snapshot origin = own position, dest = slot.pos, heard = slot.lastHeard; clear slot
  claim DinoGroup.investigation = (self, dest, new claim id, now + investigate_max_ticks); runFor the same
OUT:  one path to dest (ai.path_budget_per_tick; a denial retries next tick), at the idle wander speed.
      No path, or a path that ends more than 3 blocks from dest: stop.
      Within 3 blocks: lookUntil = now + investigate_look_ticks; idle-pool look and sniff acts (a missing
      clip drops out; with none, the animal stands)
LOOK: at lookUntil: DinoGroup.handled += (dest, now + explained_ticks); explained place = same; phase BACK
BACK: one path to origin through the same budget (a herd member: the existing walk back into the herd area)
stop (any reason: done, preempted, no path, runFor end, death or unload): release the claim if its id is
      still ours; INVESTIGATE_COOLDOWN. Another member reads `handled` at its own start: no herd scan.
// A hidden player found on the way is handled by the existing rules: detection roll, the P3 startle,
// the herd alarm (D63) and the species answer (flee, warn, stand).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| distance term | 1 − d / R | score | Far players are noticed less | `F/sense/SightSense.java:19-21, 57-59` |
| inner cone | 0.8 × outer half-angle | degrees | Full sight inside it | Nublar's own: one key gives both cones, at FAUNA's least ratio 1.25 (`F/sense/SenseTuning.java:10`, `F/sense/SightSense.java:77-79`) |
| angle penalty | 0 → 1, linear; 0 with no cone | score | Side and rear approaches are noticed later | `F/sense/SightSense.java:61-75` (edge cases tested before the division), `F/sense/SenseTuning.java:11` |
| small target | up to 0.3, reference 1.08 (blocks²) | score | Small or crouched bodies are noticed later | `F/sense/SightSense.java:107-110`, `F/sense/SenseTuning.java:18-19` |
| water | 0.35 | score | A swimmer is noticed later | `F/sense/SightSense.java:24`, `F/sense/SenseTuning.java:16` |
| darkness | k × (1 − light/15); k 0 Nocturnal gene, 0.4 cathemeral, 0.8 diurnal | score | At night outdoors (light 4) a Triceratops loses 0.587 of its score, a raptor 0.293 | 0.8: `F/sense/SightSense.java:98-105`, `F/sense/SenseTuning.java:14-15`; grades: lead P22. FAUNA reads raw sky light (`LA/body/WorldSense.java:448`), so its term does not darken at night outdoors; Nublar uses the darkened light |
| seen line | score > 0 | | No notice at 0 or below | `F/sense/SightSense.java:53-55`, `F/sense/SenseTuning.java:9` |
| final chance | base + I points + 15 points (hyper intelligence), 0..100 %; 0 if the visual gate fails | | Clever animals notice more often | plan D112, BL F2.6 "Hyper intelligence: +15 % detection" (read as points, like I) |
| type ranges | eat 6; step, swim 12; block 18; voice 20; fight 24; roar 64; long call 128 | blocks | How far each sound carries | `F/sense/SenseTuning.java:21-38`; lead P14 |
| vanilla event limit | 16 | blocks, after hearing and motion | Block, fight, step and eat sounds stop at 16 | `GameEvent.DEFAULT_NOTIFICATION_RADIUS` (Minecraft 26.2); lead P14 |
| hearing cap | 2.0 | × | Keenest ear | `F/sense/SenseTuning.java:39`, `F/sense/HearingSense.java:17` |
| moving listener | 1 − 0.6 × min(1, speed / 0.25) | × | 40 % at 0.25 blocks/tick or faster | `F/sense/HearingSense.java:14, 30-32`, `F/sense/SenseTuning.java:45` |
| alarm exception | ×1 | | Alarm calls carry while running | lead P14 (FAUNA reduces every kind) |
| place_radius; noise_forget_ticks | 4; 200 | blocks; ticks | What counts as "one place"; when a lone noise is forgotten | Nublar's own (FAUNA keeps one point and counts all unknown sounds, decaying 0.025 per tick after 100 quiet ticks, `F/know/Noises.java:47-82`) |
| trigger | count ≥ 2 | noises | "More than one" | lead P11; FAUNA bids 0.2 × bravery × sqrt((n − 1)/19), 0 at n ≤ 1 (`F/drive/NoiseDrive.java:26-38`) |
| look; cooldown; explained; handled places | 60; 1,200; 600; 4 | ticks; ticks; ticks; places per group | How long it looks, how soon again, how long a checked place is ignored | Nublar's own (FAUNA forgets a checked place after 100 quiet ticks there, `F/know/Noises.java:47-64`) |
| investigate_max_ticks | 800 | ticks | Claim and behaviour lifetime: out, look and back | Nublar's own; the SmartBrainLib behaviour default (60 ticks, `ExtendedBehaviour` runtimeProvider) is too short |
| blind spot | 0.9 × (1 − off/b), b ≤ 0.6 × inner | score | Stored, not read in Beta | `F/sense/SightSense.java:81-96`, `F/sense/SenseTuning.java:12-13` |

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `behaviour.hearing` | double | 0..2 | 1.0 when absent | finite, in range, else the file fails (D436) |
| species `behaviour.blind_spot_degrees` | double | 0..0.6 × inner half-angle | 0 (all six) | > 0 needs `view_cone_degrees`; out of range fails the file |
| `detection.inner_cone_share` | double | 0.1..1 | 0.8 | clamp |
| `detection.small_penalty`, `.water_penalty` | double | 0..1 | 0.3, 0.35 | clamp |
| `detection.dark_penalty.<diurnal,cathemeral,nocturnal_gene>` | double | 0..1 | 0.8, 0.4, 0 | clamp |
| `detection.hyper_intelligence_points` | double | 0..1 | 0.15 | clamp |
| `detection.hearing_range.<eat,step,block,voice,fight,roar,long_call>` | double | 0..128 | 6, 12, 18, 20, 24, 64, 128 | clamp; base × 2 above a Nublar event's registered radius is cut to it, one log line |
| `detection.vanilla_event_max_blocks` | int | 1..16 | 16 | clamp |
| `detection.hearing_move_floor`, `.hearing_move_speed` | double | 0..1, 0.01..1 | 0.4, 0.25 | clamp |
| `detection.noise_place_radius`, `.noise_forget_ticks`, `.noise_count_cap` | double, int, int | 1..16, 20..2400, 2..20 | 4, 200, 20 | clamp |
| `detection.investigate_look_ticks`, `.investigate_cooldown_ticks`, `.explained_ticks`, `.investigate_max_ticks`, `.handled_places` | int | 20..200, 200..24000, 0..6000, 200..2400, 1..16 | 60, 1200, 600, 800, 4 | clamp; max_ticks raised to look_ticks + 100 if below, one log line |

Sound types to events (the species event tag lists them): eat = `eat`, `drink`; step = `step`, `swim`, `splash`, `hit_ground`; block = `block_place`, `block_destroy`, `fluid_place`, `fluid_pickup`; fight = `entity_damage`, `projectile_shoot`; voice = `projectnublar:voice` (speak, growl, hiss, snort); roar = `projectnublar:roar` (threaten); long call = `projectnublar:call` (gather, contact) and `projectnublar:alarm_call` (warn). The F2.5 calls are these events (BL F2.5 "Calls and alarms"). The alarm has its own event id, which vanilla keeps through delivery (`VibrationInfo`), so a listener can tell it from other calls. Nublar's events register with notification radius 40, 128, 128 and 128.

**Tests.**
- Unit, `SightScore`: a standing player at d = R/2, on axis, light 15, dry gives 0.5; in water 0.15; a crawling player (0.6 × 0.6) loses 0.2. At light 0 the darkness term is 0.8 for a Triceratops, 0.4 for a Velociraptor, and 0 for a Triceratops and a Velociraptor with the Nocturnal gene. Score ≤ 0 gives SCORE_NONPOSITIVE.
- Unit, cone (120° cone: outer 60°, inner 48°): 47.9° gives 0, 54° gives 0.5, 59.9° gives 0.99, 60° gives 1. With `inner_cone_share` 1: 59.9° gives 0, 60° gives 1, no division. With no cone: 0 at 170°.
- Unit, chance: with I = 0 and no hyper intelligence, final = base at each D162 level. A raptor (I 8.05, hyper intelligence) with base 0.2 gives 0.4305; with base 0.9 gives 1.0. The same raptor with NO_LOS, OUT_OF_RANGE or SCORE_NONPOSITIVE (a dark player) gives 0. The Debug Stick line shows base and final.
- Unit, visual sample: positive geometry with a draw above final gives no notice while sees() is true. A player behind a wall gives NO_LOS and sees() false for a thermal raptor too. A sleeping observer gives sees() false. A D1 call to visual() leaves the roll due time and the Debug Stick log unchanged.
- Unit: the same player at noon and at midnight in open ground (a GameTest sets the time): a Triceratops' score drops by 0.587, a Velociraptor's by 0.293, and R is the same at both times (the old factor is gone).
- Unit: a sneaking player and a standing one at the same spot give the same R; the sneaking box (0.6 × 1.5) adds 0.05 to the small-target term.
- Unit, hearing: `block_destroy` with hearing 1, standing: heard at 16 blocks, not at 17; with hearing 0.5: heard at 9, not at 10; moving at 0.25: heard at 7, not at 8 (18 × 0.4 = 7.2). Hearing 2: `step` to 16 only, `projectnublar:voice` at 40, `projectnublar:roar` at 128. Hearing 0 hears nothing. Hearing 2.5 in a file fails the file.
- GameTest, hearing: a listener of radius 128 next to a section boundary, a `block_destroy` 20 blocks away in a visited section: not heard. A running Gallimimus at 60 blocks hears `projectnublar:alarm_call` and not `projectnublar:call` (gather). A Triceratops that hears a Gallimimus alarm call 20 blocks away gets no D63 reaction; at 6 blocks it does.
- GameTest: a sneaking player's steps 4 blocks behind a Triceratops are not heard; walking steps are.
- Unit, `BlindSpot`: a file with b = 20° and a 120° cone loads, and its score and final chance equal those of b = 0 at 0°, 10° and 30°. A file with b > 0 and no view cone fails; b above 0.6 × inner fails.
- GameTest (P11), fixed seed: a player hidden behind a wall breaks two blocks 60 ticks apart (beyond the 40-tick listener cooldown), 10 blocks from a calm Gallimimus herd. First required: two accepted distinct events at one member, one group claim, one outbound path search, arrival within 3 blocks, a look of 60 ticks, one return path search (counted apart) and arrival within 2 blocks of the origin. Then: no other member leaves for the same noises, and a third break there inside 600 ticks moves nobody. One break alone moves nobody. A stressed animal, a sleeping one and a hungry hunter do not go.
- GameTest (P11, edges): two breaks 24 blocks away (follow range 32 in the test) give a real outward trip. Breaks inside a sealed box: the path fails, the claim is released, the cooldown is set, nobody walks. The investigator is put into REST mid-walk: the behaviour stops, the claim is released, and the cooldown is set.
- GameTest: the investigator meets the hidden player: the P3 startle and the herd alarm fire, and the herd flees (D2).
- GameTest at 100: 100 Gallimimus in one herd; 20 pairs of breaks from one place. First required: at least one completed investigation (departure and return). Then: investigators ≤ 1 at any tick; per event, range tests ≤ 100; noise slots ≤ 1 per animal; path searches = 2 per investigation. Reported apart: listeners per event, and range tests in one tick when all 100 send `projectnublar:call` on one tick.

**Cost.** Sight: one sample per awareness roll or D1 read (a few multiplications and one light read); the line of sight comes from vanilla's per-tick sight cache, so a pair costs at most one ray per tick. Hearing: per event, vanilla visits the chunk columns and section rows that intersect a cube of the event's radius (radius 16: up to 3 × 3 columns; radius 128: up to 17 × 17 columns, each up to 17 rows) and offers the event to each listener there. Each offer is O(1) before our range test; only a heard event costs vanilla's occlusion test (up to 6 block-line rays, usually 1), and a listener with a vibration in flight drops every offer at the first check. 100 animals in one herd: one event heard by all costs 100 range tests and 100 slot updates. If each of 100 animals calls once per 1,200 ticks (F2.5 sets the real timing), that is about 0.08 calls per tick on average, but 10,000 range tests per calling cycle; a same-tick burst of 100 calls costs 10,000 range tests in one tick. Investigation: one claim per group, so 2 path searches per checked place, not 200.

**Do not copy.**
- FAUNA's darkness reads raw sky light, so at night in the open it adds nothing (`LA/body/WorldSense.java:448`). Here the darkened light is used, which the lead's night rule needs.
- FAUNA's mystery count is a single counter for every unknown sound from anywhere (`F/know/Noises.java:47-59`). Here only noises from one place within 4 blocks add up, as P11 says.
- FAUNA forgets a checked place after 100 quiet ticks there (`F/know/Noises.java:47-64`). It scales other same-species sounds by 0.1, except call, roar and vocal (`F/sense/HearingSense.java:12-18`). Nublar uses its own group and parent relation to decide whether a noise is unexplained.

### D11. Giving and releasing a tamed animal
Package: F2.6 (taming commands). Serves: D163, D286, D488, D493; uses D1's rows and D12's downed state. Decided (lead, 2026-12-08), P17: an owner can give a tamed animal to a nearby player, or release it. Input: sneak and use an empty hand on the animal to arm; a plain use switches between give and release; a second sneak-use within 100 ticks confirms. Changes D496's input: owner sneak-use on the animal and plain use while armed are reserved here; D496 keeps its fourth command, and the F2.6 task plan binds "go there" to a distinct block-target input.

**In game.** The owner sneaks and right-clicks its tamed raptor with an empty hand. The action bar says "Give Rex to Alex? Sneak-use again to confirm · use to switch to Release". A second sneak-use within 5 s hands the raptor over: it stays where it stands, Alex sees "Sam gave you Rex", and Sam's clicks now do nothing. Release works the same way and the raptor is wild again.

**Assumptions.** (1) Owner use with an empty hand cycles follow, stay, defend, go there as today (BL F2.6); sneak + empty hand is free on a dinosaur (sneak-click is the project's secondary action, as on generators and voltage signs). (2) Nothing existing can carry a recipient choice except the nearest player: no new item, no new screen, no new packet.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `pendingTransfer` | (owner UUID, action GIVE or RELEASE, recipient UUID or none, armTick, expiry = armTick + confirm_ticks) | server memory on the animal, not saved; cleared on confirm, expiry, owner change, collapse, unload |
| `lastTransfer` | long game time, `NEVER` (Long.MIN_VALUE) until the first transfer | saved on the animal |
| `lastOwnerUse` | (player UUID, game time) | server memory on the animal, not saved |
| owner UUID, tame flag, command, stay spot, defend and go-there targets | existing (BL F2.6) | existing |

**Update.**
```
A. Interaction filter (vanilla entity interaction, server side: the server resolves the sender, checks reach
   and routes one hand per message). Only a MAIN_HAND message with an empty main hand counts; one per
   player per animal per tick (lastOwnerUse); a second message in that tick is consumed and does nothing.
   Not the owner, or the animal is downed (D12) → PASS for sneak-use (feeding and other uses unchanged).
B. Sneak-use by the owner:
   pending valid = owner == sender and now <= expiry
   no valid pending: arm. recipient = nearest player p != owner, same level, not spectator, alive, within
     transfer.recipient_range (8) of the owner. action = GIVE if a recipient exists, else RELEASE.
     pendingTransfer = (owner, action, recipient, now, now + confirm_ticks); action bar to owner.
   valid pending and now > armTick: confirm. Check now: sender is the owner, main hand empty, the animal
     within reach (vanilla), not downed, lastTransfer == NEVER or now - lastTransfer >= cooldown_ticks;
     GIVE: the armed recipient online, same level, not spectator, alive, within recipient_range of the
     owner. Any failure: clear pending, failure message, nothing changes. Else act (C) once, clear pending.
C. Plain use by the owner while a pending transfer is valid: switch GIVE <-> RELEASE (GIVE only if a
   recipient is found now) and update the action bar; armTick and expiry stay. No valid pending: the order
   cycle as today.
D. Act: one server ownership transition, in one tick.
   both: stop navigation; clear ATTACK_TARGET, defend target, go-there target, follow pause, pendingTransfer;
     the old owner's later command packets fail the existing owner check (BL F2.6). The animal-wide
     feed cooldown is kept. lastTransfer = now. The existing owner, tame and command sync send once.
   GIVE: owner = recipient, tame flag stays; command = STAY, stay spot = the current block.
     D1: the recipient's row is materialised (made with trustStamp = now if new) and set to trust = the tame
     threshold, fear and familiarity kept; the old owner's row materialised, trust 0, fear and familiarity
     kept, now an ordinary row; then D1's optional-row cap runs. No D493 grant.
   RELEASE: owner = none, tame flag cleared, command none, stay spot cleared; the animal is wild, as an
     untamed hatchling is (D17). D1: the old owner's row trust 0; every other row clamped to at most
     threshold − 1, so only a later qualifying gain (D1 awardTrust) can tame it again.
E. Advancement (D493 "first tamed"): only from D1 awardTrust, when that player's own qualifying gain takes a
   wild animal across the threshold. Never on a gift, a release, a load or a read of a stored balance.
```

**Messages (action bar, translation keys).**
| When | To | Text |
| --- | --- | --- |
| Armed GIVE | owner | "Give {animal} to {player}? Sneak-use again to confirm · use to switch to Release" |
| Armed RELEASE | owner | "Release {animal}? Sneak-use again to confirm · use to switch" (no recipient: "No player near to give to") |
| Given | owner / recipient | "You gave {animal} to {player}" / "{owner} gave you {animal}" |
| Released | owner | "{animal} is wild again" |
| Failed | owner | "{player} is too far away" / "{player} left" / "Wait before passing {animal} on again" / "Not your animal any more" / "Not while it is down" |

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Recipient range | 8 | blocks from the owner | "Standing nearby" | Nublar's own (the mod: 20 blocks between players, GiveDragonMessage.java:40) |
| Confirm window | 100 | ticks from arming, never extended | A stray click never gives an animal away | P17 |
| Transfer cooldown | 1,200 | ticks per animal | No ping-pong of one animal | Nublar's own |
| Owner to animal | vanilla interaction reach | blocks | The owner stands at the animal | the mod: 12 blocks (ReleaseDragonMessage.java:14, 42-46) |
| New owner trust, old owner trust, others on release | tame threshold, 0, ≤ threshold − 1 | trust | Release alone never re-tames | Nublar's own |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `transfer.recipient_range` | double | 2..32 | 8 |
| `transfer.confirm_ticks` | int | 20..400 | 100 |
| `transfer.cooldown_ticks` | int | 0..24,000 | 1,200 |

**Tests.**
- GameTest: owner A sneak-uses its tame raptor with player B at 5 blocks → armed GIVE to B; a second sneak-use 10 ticks later → owner B, tame, command STAY at the block, navigation stopped, targets cleared, B's D1 trust at the threshold with trustStamp now, A's row trust 0 with fear and familiarity unchanged; both messages sent; no D493 grant to B.
- GameTest: two MAIN_HAND sneak-use messages in the arming tick → armed only; an OFF_HAND message → nothing.
- GameTest: arm at 0, plain use at 99 (switch to RELEASE), sneak-use at 101 → nothing transferred, it arms anew.
- GameTest, stale: B walks to 9 blocks before the confirm → "too far", owner unchanged, pending cleared.
- GameTest, replay: after the gift, A's sneak-use, plain use and command packet do nothing; the animal never targets B and no longer copies A's attacker in defend mode.
- GameTest, other dimension: B in the Nether at the same coordinates → not armed as recipient (RELEASE offered); B leaves for the Nether between arm and confirm → "left", owner unchanged. A spectator at 3 blocks is never the recipient.
- GameTest, cooldown: B gives the animal back to A within 1,200 ticks → "Wait before passing…"; after 1,200 ticks it works. A new world at game time 100 can transfer (lastTransfer NEVER).
- GameTest, D12 switch on: a downed raptor → sneak-use does not arm; a pending transfer is cleared at the collapse.
- GameTest, release then re-tame: A gives to B, B releases → wild, tame flag off, command, stay spot and targets cleared, B's trust 0; player C at the threshold cap before the release is now at threshold − 1; save and reload → still wild; C's next calm minute (+1) tames it to C and grants C "first tamed"; player D who already holds it is granted nothing on taming another; B got no grant from the gift.
- GameTest: plain use with nothing armed cycles follow → stay → defend → go there as today; setting a go-there destination with the F2.6 block-target input arms no transfer.
- GameTest: `/projectnublar debug roundtrip` after a gift keeps the new owner and lastTransfer; a pending transfer is not saved.

**Cost.** Event only: one nearest-player search over the level's player list on arm, one re-check on confirm. No per-tick work, no packet beyond the existing owner, tame and command sync.

**Do not copy.**
- The mod sends a dragon id for release and dragon and recipient ids for give, and checks ownership and the 12-block and 20-block ranges in separate places (GiveDragonMessage.java:18-29, 32-41; ReleaseDragonMessage.java:14-32, 42-46): here the animal and owner come from a server-validated vanilla interaction, the recipient is chosen on the server, and the one-use-per-tick guard covers repeated interaction messages.

### D12. Collapse and recovery for a tamed animal
Package: F2.6 (taming, server switches). Serves or changes: D104, D523, D496, D467, D156 and F3.3 live bait keep their rules, as stated below.
Decided (lead, 2026-12-08), P18: a server switch, off by default, makes a tamed animal collapse and recover instead of dying. Extends D29 with an off-by-default tamed-collapse switch. An eligible collapse pre-empts a D535 killing hit. Actual deaths still use D535. D524 is written only through the normal end of a real fight. With the switch off nothing below runs.

**In game.** With the switch on, a tamed Velociraptor that takes a killing bite falls and stays down. Nothing it fights or hunts goes on attacking it, and it drops nothing. After about two minutes it stands up weak and goes back to its owner's order. Within one in-game day after that, a killing blow kills it as today. Hunger, thirst, lava, falls and its owner can still kill it.

**The one outcome of a lethal hit.** The decision sits in the animal's own `die(source)`. Vanilla 26.2 calls it only after armour and absorption (`actuallyHurt`) and after a failed totem check, with health at or below 0 (`LivingEntity.hurtServer:1242-1249`). There, before any kill credit, XP, loot, carcass or swallow, it decides once. Vanilla plays the death sound just before `die` (line 1245), so `getDeathSound()` returns the hurt sound when the hit in progress (stored by the animal's `hurtServer` override for that call) will collapse it.
```
die(source):
  if downed: realDeath(source); return                     // a hit that may still kill a downed animal (below)
  if switch && tamed && !liveBait && now >= collapseCooldownUntil && qualifies(source):
    collapse(source); return                               // no super.die: no credit, XP, loot, carcass, swallow
  realDeath(source)                                         // vanilla death, then D535 or carcass as decided
qualifies(source): source.getEntity() (the shooter for a projectile) is a living attacker that is not the owner,
                   and the damage type does not bypass invulnerability (/kill, the void)
```
- Every other death is a real death: hunger and thirst damage (D104), fall, fire, lava, drowning, suffocation, the owner's blow, `/kill`. Effect damage follows vanilla lethality: Poison stops at 1 health (26.2 `PoisonMobEffect`), Wither can kill.
- The attacker reads the result from the victim: a hunter's killing-hit code (D535 swallow, the kill feed) runs only when the victim is dead after the hit. A collapse leaves it alive at 1 health, so nothing is swallowed and nothing is eaten. A real death, also during the cooldown, follows D535 if the victim is small enough and ordinary death otherwise.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| `downUntil` | long, game time; 0 = standing | saved on the animal |
| `collapseCooldownUntil` | long, game time = `downUntil` + cooldown, set at the collapse | saved |
| downed flag | boolean | synced entity data, on change |
| downed lock | transient speed modifier `projectnublar:downed` (× 0) | rebuilt from `downUntil` |
| `DOWNED` | brain memory, present while down | server memory, rebuilt from `downUntil` |

**Update.**
```
collapse(source):
  setHealth(1); downUntil = now + downTicks; collapseCooldownUntil = downUntil + cooldownTicks
  enterDowned()
  // fights and hunts: an opposing FIGHT behaviour ends through its normal end, which writes D524 once;
  // a hunt-only or shooter-only collapse writes no D524 result. A hunter clears only this hunt's target,
  // gains no food, and writes no failed-target entry (that stays for reach failure and the D389 watchdog).
enterDowned(): DOWNED set; downed lock added; downed flag true; stop navigation; clear its own targets;
               pose: the active model's done `rest` clip held on its last frame, else no clip (stationary idle pose)

// While down: every activity except CORE needs and stress requires DOWNED absent (one shared start condition).
// isTargetable() = false, so hunt and fight sensors skip it and running behaviours stop on their next shouldKeepRunning.
// hurtServer while down: a hit that qualifies() returns false at once (no damage, no knockback, no deadline change,
// no fight record); any other damage applies normally and can reach die() -> realDeath.

// CORE need-and-stress step, every 20 ticks phased by id; also on load and on a server config reload:
if downed && (now >= downUntil || !switch): standUp()
standUp(): remove only the downed lock (D7 rebuilds its own leg-wound modifier from its own deadlines);
           health = max(health, standShare * maxHealth); DOWNED cleared; downed flag false; downUntil = 0
           pose: `getup` only after an actual `rest` hold of a model whose `getup` is done; else none
           the stored command (follow, stay, defend, go there with its destination) is kept and runs again as usual (D496)
// Load with downUntil != 0 and now < downUntil: enterDowned() again (lock, pose, flag), same deadline.
// Load after downUntil: standUp() once on the first step; the cooldown still ends at the saved collapseCooldownUntil.
// Bond lost while down (BL F2.6 hunger or stress break): it stays down to downUntil, then stands up untamed.
```
- No death benefit from a collapse: no carcass (D156), meat, loot, kill credit, kill statistic, kill advancement or live-bait relief. A later real death gives them once, by its own rule.
- Needs while down run at the normal rate (game time; D467 when unloaded). Natural regen continues. The owner may hand-feed it (the existing act; hunger only). Need damage can kill it (D104).
- Hover box: the hurt icon and the D6 reason line "Collapsed" in plain words, first in the reason order while down.
- Clips (Art list, done, per active model): `rest` hold for the Tyrannosaurus (Art:304), the Nublar Velociraptor (`rest`, `restidle`, Art:519) and the Triceratops (Art:989). The Sorna Velociraptor (Art:528-556), Dilophosaurus, Gallimimus and Brachiosaurus have no done lying clip: they keep the stationary idle pose. `getup` is done for the Tyrannosaurus (Art:306) and Brachiosaurus (Art:1173); only the Tyrannosaurus plays it, after its `rest` hold. No death or sleep clip is used: `dead` would read as a carcass.

**Formulas and start values.**

| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Down time | 2,400 | ticks | Two minutes on the ground | Nublar's own. BoD has no fixed time: it ends incapacitation when current health reaches 35 % by any means (`IncapacitationComponent.java:24`, `47-52`) |
| Stand health | 0.15 | share of max health, or more if regen raised it | Stands weak and limps (D92, below 30 %) | Nublar's own; BoD's down line is 15 % (`IncapacitationComponent.java:23`, `54`) |
| Cooldown | 24,000 | ticks after the scheduled stand-up | One collapse per in-game day; no farming | Nublar's own. BoD has none; a repeat during staged recovery resets the stage timer, a fresh recovery rolls a bounded set of impairments, and the count lengthens later stages (`IncapacitationComponent.java:79-108`, `131-156`) |

**Data and config keys** (server TOML).

| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `taming.collapse` | boolean | | false | the lead's switch; read in `die()` and at each need step |
| `taming.collapse_down_ticks` | int | 200..24,000 | 2,400 | clamps |
| `taming.collapse_stand_health_share` | double | 0.01..1 | 0.15 | clamps |
| `taming.collapse_cooldown_ticks` | int | 0..168,000 | 24,000 | clamps |

**Tests** (each on its own animal; regen off unless stated).
- GameTest, switch off: a tamed raptor takes a killing T. rex bite: real death, carcass and drops once, as today.
- GameTest, switch on: the same bite: health 1, downed, no carcass, no drops, no kill statistic; the T. rex's hunt ends, its hunger is unchanged, no D524 record (hunt only).
- GameTest: a tamed raptor in an active fight with a wild raptor collapses: the fight ends once and D524 gives one win and one retreat; an arrow from a skeleton collapses another one with no D524 record.
- GameTest: a tamed raptor holding a totem survives the bite by the totem, with no collapse; a bite that absorption reduces below its health does nothing to the collapse state; a collapse plays the hurt sound and no death sound.
- GameTest: a tamed young animal that fits the D535 size rule collapses and is not swallowed; with the switch off, or during its cooldown, the same bite swallows it (D535) and leaves no carcass.
- GameTest: while down, a verified hostile `hurtServer` call does nothing: same `downUntil`, no record. The owner's sword kills it; lava kills it; hunger 0 damage kills it; `/kill` kills it; Poison leaves it at 1 health.
- GameTest: a fall from a height that deals more than its health kills a tamed raptor outright.
- GameTest: 2,400 ticks (+ ≤ 20) after the collapse it stands with exactly 15 % of max health; with regen on and 40 % reached while down, it stands at 40 %.
- GameTest: each of follow, stay, defend and go there (with a destination) is the same after stand-up and runs.
- GameTest: a leg wound (D7) that outlasts the collapse still slows it after stand-up; one that expired while down does not; a head wound still weakens its bite.
- GameTest: a second killing bite 1,000 ticks after stand-up is a real death, with one set of drops.
- GameTest: switch turned off while down: it stands at the next need step. Save while down, load before `downUntil`: still down, immobile, flag set, stands at the same game time. Load after `downUntil` + 30,000: stands once; the cooldown is already over.
- GameTest: a downed Gallimimus and a downed Sorna Velociraptor stay still with no clip and start no activity; a downed T. rex holds `rest` and plays `getup`; a Nublar Velociraptor holds `rest` and stands with no clip.
- Client GameTest: the hover box of a downed animal shows the hurt icon and "Collapsed".

**Cost.** Switch off: one boolean read per death. On: one check per death; while down, 1 long compare per need step (every 20 ticks). 100 tamed animals with 50 down: on average 2.5 compares per tick with balanced ids. One synced flag change at each collapse and each stand-up.

**Do not copy.**
- It ignores all damage but the owner's and bypassing damage while down, with no time limit (`IncapacitationComponent.java:47-52`, `184-194`): with no regen it never stands. Nublar has a fixed down time and lets need and environment damage through.
- It collapses at 15 % health even without a killing blow (`IncapacitationComponent.java:54`): tames leave fights early.
- Its recovery stages count server ticks (`IncapacitationComponent.java:103-110`): skipped ticks slow them.
- The option is on by default (`ModCommonConfig.java:62-67`): Nublar ships it off.

### D13. Three small rules
Package: F2.6 (rule 1), F1.5 with F1.9 and F2.2 (rule 2), F4.1 with F1.12 (rule 3). Each rule stands alone.
Decided (lead, 2026-12-08):
- P12 (rule 1): after a full 600-tick spit blindness, no new spit blindness for 1,200 ticks; after an early wash, for twice the time the player was blind. Adds to D499.
- P16 (rule 2): a new lab clone's unset colour layers may draw from the body's colour family. Changes the independent palette draw (BL F1.5).
- P19 (rule 3): one paleontologist visits each player once after that player's first fossil and sells the existing digsite maps. The visitor's offers are maps only, an exception to the D215 trade table; the D210 rule (no map without a site in range) stays.
Still open: when spit blindness ends early by milk or by the player's death (not a wash), does the "twice the time blind" window apply? Until answered the builder treats any early end like a wash.

#### 1. Spit blindness immunity (P12)
**In game.** Two Dilophosaurus cannot keep a player blind. After a full spit blindness, spit cannot blind the player for one minute; after an early wash in water, for twice the time they were blind. Damage, nausea, poison and the bite on a blind target stay as they are.

| State (saved on the player, data attachment copied on death) | Type |
| --- | --- |
| `spitStart`, `spitEnd` (the spit contribution; 0 = none) | long, game time |
| `immuneUntil` | long, game time |

```
// Spit impact (F2.6 path, unchanged): damage from the projectile's launch snapshot (D7 head-wound factor);
// nausea and poison each by their own D499 switch and gene gate. Only new blindness is gated here:
if blindness switch (D499) && now >= immuneUntil && spitEnd == 0:
  add Blindness 600; spitStart = now; spitEnd = now + 600
// Spit ends (checked when spitEnd != 0: on the player's tick at spitEnd, on a wash, milk, death, and on login):
full run (now >= spitEnd, never removed early): immuneUntil = spitEnd + fullImmuneTicks; spitStart = spitEnd = 0
early end at w (D499 wash; milk or death until "Still open" is answered): immuneUntil = w + 2 * (w − spitStart)
  a wash removes only the spit's part: if the live Blindness instance ends at spitEnd, remove it and re-add the
  shorter hidden Blindness it carries, with its remaining time; if it ends later (another source), leave it
// Login: effects do not tick while offline, so shift both times by the offline gap: spitStart += gap; spitEnd += gap.
```
- A second spit during spit blindness neither refreshes nor lengthens it (`spitEnd != 0`). Blindness from other sources neither sets nor needs immunity.
- The follow-up bite (BL:5633) reads actual Blindness from any source: an immune player who is not blind gets no bite; one blinded by a potion still does. The 40-tick spit cooldown is unchanged.

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Blindness | 600 | ticks | D499 |
| Immunity after a full run | 1,200 | ticks | P12 (lead). BoD blocks re-application until application + 2 × duration, only 600 ticks after a full run (`Paralysis.java:37-43`, `70-72`) |
| Immunity after an early end | 2 × time blind | ticks | P12 |

Key: `effects_on_player.spit_blind_immunity_ticks` (server, int 0..24,000, default 1,200, clamps). Tests:
- GameTest: spitter A hits at t; B hits at t + 100: blindness still ends at t + 600; a hit at t + 1,799 deals 4 damage and nausea, no blindness, no bite; a hit at t + 1,800 blinds.
- GameTest: a hit at t, water at t + 200: blindness gone; a hit at t + 599 does not blind; at t + 600 it does.
- GameTest: a player with a 900-tick potion Blindness is spit at and washed at t + 200: the potion's Blindness stays; and an immune, potion-blind player gets the bite, an immune sighted player does not.
- GameTest: a spit from a head-wounded Dilophosaurus deals 4 × 0.6; with nausea and poison switched off, only damage and blindness apply.
- GameTest: blinded at t, log out at t + 300 for 3,000 ticks: on return 300 ticks of blindness remain and the window ends 1,200 ticks after that.

#### 2. Lab clone colour family (P16)
**In game.** A freshly hatched lab clone's other colours often sit near its body colour. Colours the player edited, colours of bred young and colours of living animals never change.

- "Colour family": the body layer's hue ± `colors.family_hue_span` degrees on the hue circle (0 to 359). It uses the hue ranges the palettes already have (BL F1.5:1634-1639); no new palette key. The anchor layer is the one named `body` in the species palette data (planned F1.5 key); a species without one skips the rule.
- It runs only in the per-clone hatch roll of a lab egg (BL F1.5:1629, called by F1.9). Bred young take each colour layer from one parent (D428, D429), so it never runs for them. A saved animal is never rolled again.

```
// Lab hatch colour roll (F1.5). Resolve existing states first, for every layer including body:
// a morph replaces the roll (D179); an outline layer keeps its HSL offset; an edited layer keeps its edit.
anchorHue = body edited ? its saved hue : body rolled once as today (palette by weight, then H, S, L; neon guard)
for each other layer that is still unset:
  if random < familyChance:
    candidates = its palettes whose hue range meets the circular band anchorHue ± span, with their own weights
    if none: roll as today
    else: pick by weight; hue uniform in (palette hue range ∩ band) on the circle; S and L in range (neon guard)
  else: roll as today
// Then donor palette shifts, once, as today. Skin set (D180), horn set and horn colour (D290) are choice genes: untouched.
```

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Family chance | 0.5 | per unset layer | Nublar's own. BoD links a layer to its anchor at SAME 50, SIMILAR 35, NONE 15 (`deadly_nadder.json` `linkage.rules.body.mode_weights`; `GeneticsSpawner.java:292-325`) |
| Family hue span | 30 | degrees each side | Nublar's own |

Keys (common TOML): `colors.family_chance` (double 0..1, 0.5), `colors.family_hue_span` (int 0..180, 30); both clamp. Tests:
- Unit, fixed seeds: an edited body at hue 359° keeps it; a pattern palette at hue 0 to 3° is eligible and is drawn in at least one of 100 rolls at chance 1; a palette at 180° never is; with chance 1 every drawn hue lies within 359° ± 30° on the circle.
- Unit: with no eligible palette the roll equals today's; a morph roll and an edited pattern layer are unchanged; the neon guard holds on 1,000 rolls; donor shifts apply once.
- GameTest: a bred young never calls the rule (call counter 0); an existing animal loads with the same colours.

#### 3. Paleontologist visit after the first fossil (P19)
**In game.** Soon after a player's first fossil, a paleontologist walks up near them, sells the digsite maps it can find, and leaves after two in-game days. It comes once per player.

| State | Type | Lives where |
| --- | --- | --- |
| `visit` | NONE, PENDING (visit id, next attempt), DONE (visit id) | saved on the player (attachment, copied on death) |
| visit id, `leaveAt` | UUID, long game time | saved on the visitor |

- Trigger: the F1.12 "First fossil" advancement (D137). Its reward function runs `/projectnublar visitor queue @s` (function permission level). On login, a player who has the advancement and state NONE is queued too, so existing players also get their visit. Queue on PENDING or DONE does nothing.
```
queue(player): if NONE -> PENDING(new visit id, nextAttempt = now + (uuid hash mod attemptTicks)); add to the due queue
// Due queue ordered by nextAttempt; only players whose time has come do work.
attempt(player):
  nextAttempt = now + attemptTicks; requeue
  if player not in the Overworld: return                                        // stays PENDING
  for i in 1..sitesPerAttempt: point on the ring ringMin..ringMax from the player (angle and radius drawn)
    skip an unloaded chunk; y = MOTION_BLOCKING_NO_LEAVES; need a solid top, 2 air blocks, no fluid, |y − player y| <= maxYGap
    first valid site: maps = Digsite Map (14 emeralds and a compass) and Species Digsite Map (21 and a compass,
      species by F4.1's selection), prices and search from BL:6654 and F4.1; each only if its destination exists
      within `maps.search_radius_blocks` (D210); if no map: return (stays PENDING)
      create the visitor: paleontologist profession (F4.1), villager xp 1 so vanilla ResetProfession keeps the job,
      visit id, leaveAt = now + stayTicks, home = its spawn point, radius homeRadius, offers = maps
      if level.addFreshEntity(visitor) returned true: visit = DONE(visit id); action-bar line; return
// No site: stays PENDING; next attempt at nextAttempt, no limit, no log line per attempt.
// Visitor: its trade generation stays map-only after trades and level-up; trading is refused once now >= leaveAt;
// it is removed on load or at its first phased 100-tick check after leaveAt.
// A visitor that loads with the id of a player still PENDING sets that player DONE (a save cut between the two).
```
- No feature switch: D29 now holds the breeding switch and the P18 collapse switch only, and P19 adds none. A killed visitor does not come back (DONE).

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Attempt period | 200 | ticks | Nublar's own |
| Ring | 24 to 48 | blocks from the player | Nublar's own; BoD draws each axis −48 to +47, so a site can be on the player (`DrifterSpawnHandler.java:120-123`) |
| Sites per attempt | 8 | | Nublar's own; BoD 10 (`DrifterSpawnHandler.java:120`) |
| Height gap | 16 | blocks | Nublar's own |
| Stay | 48,000 | ticks from the actual spawn | `DrifterSpawnHandler.java:139` |
| Home radius | 16 | blocks around the visitor's spawn | radius from `DrifterSpawnHandler.java:141`; BoD centres it on the player, the spawn centre is Nublar's own |

Keys (server TOML, each clamps): `visitors.paleontologist.attempt_ticks` (20..24,000), `.ring_min_blocks`, `.ring_max_blocks` (8..96; if min > max both take their defaults and the log names them once), `.sites_per_attempt` (1..32), `.max_y_gap_blocks` (1..64), `.stay_ticks` (1,200..168,000), `.home_radius_blocks` (4..64). Tests (sample points pinned by a test seed):
- GameTest: a first fossil on open ground with both destinations in range: one visitor 24 to 48 blocks away within 200 ticks with exactly the two map trades; with one destination, one map; with none, no visitor and still PENDING.
- GameTest: trade with the visitor until it levels up: its offers stay the maps. At `leaveAt` it refuses to trade and is gone within 100 ticks.
- GameTest: a second fossil, a regranted advancement and a repeated queue command give no second visitor; DONE survives death and a restart.
- GameTest: a failed attempt (pillar over open ocean) stays PENDING; the next due attempt uses a land site.
- GameTest: a player who already has the advancement logs in after the update: one visit. Two players earn it on one tick: two visitors.
- GameTest: a save taken after the visitor's insertion and before the player's DONE: on load the visitor sets DONE, no second visitor.
- GameTest: 20 players with PENDING log in together: the first attempts spread over 200 ticks; due-attempt count, sites sampled and visitor checks are counted per tick.

**Cost.** Rule 1: three longs per player; work only on a spit hit, the spit end, a wash, milk, death or login. Rule 2: one overlap test per loaded palette of each eligible layer, once per lab hatch. Rule 3: per due player ≤ `sites_per_attempt` (default 8) heightmap reads per 200 ticks; each live visitor one check per 100 ticks until removal; 0 once DONE and departed.

**Do not copy.**
- Rule 3: BoD tries up to ten sites on the iron milestone, and only a success stamps the spawn time; after a failure the player becomes eligible at the next Overworld check where 24,000 ticks have passed since that stamp, at first zero (`DrifterSpawnHandler.java:54-67`, `74-105`). Nublar retries every 200 ticks.
- Rule 1: BoD's window starts at application (`Paralysis.java:43`, `70-72`): Nublar measures from the actual end, by how the blindness ended.
