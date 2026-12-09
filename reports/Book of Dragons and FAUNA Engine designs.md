# Book of Dragons and FAUNA Engine: designs D1 to D32

Date: 2026-12-09. Status: written to the lead's answers of 2026-12-08 and 2026-12-09; companion to `reports/Book of Dragons and FAUNA Engine for the plan.md`, which lists each decision. This file is the single source for the designs. Nothing here is in the plan yet.

Each design gives what the player sees, state, update steps as pseudo-code in Nublar's own architecture, start values with their source, data and config keys, tests, cost at 100 animals, and what not to copy. The pseudo-code is Nublar's own design; none of it is the mods' code. A value marked "Nublar's own" is a start value for playtest, not a measurement.

Review state: Codex (Astra, xhigh) reviewed D1 to D9 twice before the lead's answers (notes 09 and 10 in `research_notes/Book of Dragons and FAUNA Engine/`), then checked D1 to D13 against the answers (note 12: 54 findings, 6 blockers; all verified and fixed). It checked D14 to D22 (note 16: 122 findings, 23 blockers; log in note 16b). After the lead's answers of 2026-12-09 it re-checked D1, D2, D5, D6, D9 to D11 and D14 to D22 (note 17b: 110 findings, 6 blockers; all applied; log in note 17c) and checked the new designs D23 to D32 (note 17a: 135 findings, 9 blockers; 122 applied in full, 13 in part; log in note 17d). No review has seen the designs after these last two fix rounds, nor the lead's last 28 answers, which were written into D3, D10, D15, D19, D21 and D23 to D32. What a further check would find is left to the task plans and the code reviews of each package.

| Design | Package | Decisions it carries |
|---|---|---|
| D1 Keeper memory, and fear of non-player attackers | F2.6, F2.5 | P1, P1a, P1b, P2, P3, P4, P27, N24, I8 |
| D2 Flee and stand as a group | F2.5, F2.6 | P8, P9, N11, I1 |
| D3 Holding a target | F2.4, F2.5, F2.6 | P10, I2 |
| D4 Hunt approach per individual | F2.5 | P7, P26 |
| D5 Gene-scaled values | F2.0 | P21, P24, P25, I3 |
| D6 Readable reasons and food likes | F2.0, F2.6, F2.1 | P6, P13, I4 |
| D7 Wounds with effect | F2.6, F2.1, F2.3 | P5 |
| D8 Spreading work across a herd | F2.1, F2.2, F2.3, BH.1 | P20, I5 |
| D9 Field guide and tablet notes | Unassigned backlog, with the tablet | B1, N20 |
| D10 Senses: sight score, hearing ranges, noise investigation | F2.6 | P11, P14, P15, P22, P23, N1, N3 |
| D11 Giving, releasing and free roaming | F2.6 | P17, N7 |
| D12 Collapse and recovery for a tamed animal | F2.6 | P18 |
| D13 Three small rules: spit immunity, clone colours, paleontologist visit | F2.6, F1.5, F4.1 | P12, P16, P19 |
| D14 Body mass, weight classes and knockback | M0.B00, F2.1 | N13, N30 |
| D15 Water movement: waterline, bank toll and swim sprint | F2.1, F2.4 | N14, N15, N27, I6 |
| D16 Ground movement: reverse, two-block jump, agility gene and sleep debt | F2.1, F1.5, F2.0, F2.4 | N25, N26, N28, N29 |
| D17 Body contact: standing on a back, section push and stuck arrows | F2.1, F2.2, F2.3 | N34, N35, N36 |
| D18 Attention: food look and approach, newcomer look, touch look | F2.6, F2.5 | N2, N4, N12 |
| D19 Places: remembered danger and a remembered bed | F2.4, F2.5, F2.6 | N6, N10 |
| D20 Herd bonds: juvenile companion, keeper introduction, reunion calm | F2.5, F2.0, F2.6, F2.4 | N8, N22, N23 |
| D21 Carrying food and feeding young | F2.4, F2.0, F2.5, F2.3 | N32 |
| D22 Clip aliases, blinking and washable marks | F2.3, F2.6, F2.2 | N16, N17, N19 |
| D23 Space between animals: giving way, crowding, scraps and rivals | F2.5, F2.6, F2.4 | N37, N38, N39, N40 |
| D24 Fights and needs: breaking off, drowsiness, healing and the meal reserve | F2.6, F2.4 | N41, N42, N43, N44 |
| D25 Herd rest and pen size | F2.5, F2.4 | N45, N46 |
| D26 Keeper feeding and trust: feed heal, thrown food, need cue, defender | F2.6, F2.0 | N47, N48, N49, N51 |
| D27 Owner tools: sleep point, order wheel, call-off and whistle | F2.6, F2.4 | N53, N54, N55, N56 |
| D28 Play, fetch, after a collapse, and lead length | F2.5, F2.7, F2.6 | N57, N58, N59, N60 |
| D29 Dilophosaurus spit: holding fire, water, and spit on a hunt | F2.6 | N62, N63, N64 |
| D30 Body and wounds: berry bushes, wound kinds, variant size and movement | F2.1, F2.3, F2.2 | N65, N66, N67 |
| D31 Colour rules: linked layers, colour families, lightness and hidden colours | F2.2, F1.5, F2.5 | N68, N69, N70, N71 |
| D32 Named variants and the tablet variant page | F1.5, Tablet | N72, N74 |

Still open for the lead: nothing. Every question the designs raised is answered.

Left for the task plans (none needs a lead decision):
- Unset species values: `view_cone_degrees`, `follow_range` and the new `hearing` value (D10). Until set: no angle penalty, sight range from the follow-range attribute, hearing 1.0.
- The "go there" order needs a block-target input other than sneak-use, which D11 takes.
- Favourite and treat for the three herbivores wait for their plant diet tags (D6).
- Pack and herd ids are not saved; after a restart a fear row moves to the new pack when a stored attacker is seen again, else it fades into wariness of the species (D1).
- D13 needs the body layer named in the species palette data, and assumes a visiting paleontologist keeps its profession with no workstation; check both when built.
- D299 (cube cut) stays behind its profile gate and D328 (skip leg IK when not drawn) stays pending (D8).
- A reload never changes a wounded animal's missing health (set without a question, catalogue item B13b): no design holds it; it is a rule for the M0.B00 and F2.1 task plans.
- D16's sleep debt needs F2.4 to save the start of the sleep window and the ticks slept in it; if F2.4 does not, D16 adds both values.
- D17 and D21 read hit parts and mouth points that F2.1 part B and F2.3 have not built yet; D18's head turn shows on screen only once the F2.3 head-look layer exists. Until then each works as server state.
- D22's eyelid and mark layers must stay out of the baked skin key and draw as overlay passes on both render paths; this changes the layer-baking design of 2026-10-08.
- The built `DinoGroup.add` hands the lead to an outranking joiner at once, against the F2.5 rule that only contests change the leader; D20 relies on the rule, so the code needs its own fix in F2.5.
- The built `HerdNeeds.mayLeaveForNeeds` covers travelling followers only; the plan's rule also covers the leader. D18 uses the shared test, so the code needs its own fix in F2.5.
- The built hand-feed heal in `Dinosaur.mobInteract` (full food value, no wait, any player) is replaced by D26's rule when F2.6 is built.

### D1. Keeper memory: what one animal feels about one player, and about the packs that hurt it
Package: F2.6 (with the F2.5 group, the F2.0 `StartleWatch` in `DinoOneShots` and D10's pure sight queries `visual(o, t)` and `sees(o, t)`; D1's calls to them never start a detection roll and never write a Debug Stick line; "noticed this episode" reads the awareness roll's result). Serves also: D19 (place impacts ride part E), D23 part A (a part M display makes its target give way), D26 parts B and D (thrown meal, defender credit through `awardTrust`). Replaces the BL F2.6 "Reputation" bullet and the `PLAYER_REPUTATION` memory with a row per player. Decided (lead, 2026-12-08):
- P1: fear and familiarity per player beside trust; fear fades while the player is away; fear does not slow trust. Adds to D163, D286, D495.
- P1a: harm costs trust: −20 for a hit by that player, −5 for breaking its feeder or eaten tree in its space. Changes D286, D498.
- P1b: the warning and flee line follows the player, 0.5 to 1.5 × personal space, both ways. Changes D165, D218, D287, D492. D102 (aggressive mood) and the stress limit on owner safety stay as named branches.
- P2: every group member that sees a player hurt a mate or its young fears that player, a quarter of a direct hit, doubled for its own young; D10 `sees()`; no group attack. Adds to D63.
- P3: at the 6-block crossing a player in view never startles it; one noticed earlier this episode startles it unless trust > 40 % of the threshold; an unnoticed one unless > 70 %. Changes the FS F2.0 "startled at 6" row for players.
- P4: an adverse-only people prior from forgotten rows, at most 20 starting fear.
- P27: fear of non-player attackers (part J). Adds to D63, D438, D521 and also meets D60 and the BL F2.5 12-block stalker line: a seen waiting ambusher or stalker of a remembered key is a threat inside 12 × scale.
- P27, species prior (lead, 2026-12-08: "the strangers prior, as wariness of a species that hurt it before"): a dropped pack or species row adds to an adverse-only prior for that species, capped at 20 like the people prior (part L).
- P27, display (lead, 2026-12-08): a standing species plays its warning display at an animal it remembers as an attacker inside the grown radius, with no attack unless the existing fight rules start one (part M). Changes the FS F2.6 "warning display: a player or rival that the animal will attack" row: this display is not followed by an attack.
- N24 (lead, 2026-12-08): for 100 ticks after a player hits the animal, that player's care gives it no trust (part B). Adds to P1a.
Still open: none.

**What the plan already has.** Trust per player (D163, D286), the hand-filling keeper of a feeder (D495), herd alarms (D63), stress and a parent attack when its things break (D498), the place where it was hurt or a mate died (D61). This design adds a lasting fear of an identified player, pack or species that harmed the animal or a mate it saw, and a familiarity that decides how long it remembers a player.

**In game.** A daily keeper walks up to a raptor without a screech; a stranger gets one at 6 blocks; a player who hit it hard is warned at about 8. A Triceratops that saw a hard hit on a mate warns that player from up to 8.8 blocks; repeated harm takes the line to 12. A Gallimimus herd that saw a raptor pack attack runs from that pack sooner when it sees one of them waiting, and a raptor first seen inside 6 blocks startles the herd. A Triceratops that a raptor pack bit roars at one of that pack inside its grown radius (8 blocks, up to 12 after a bad bite) and does not charge. A player who hits an animal and feeds it at once sees it eat, but its trust does not rise for 5 s.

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
| `careLockUntil` | long game time; 0 = none. Set on a hit by this player (N24) | row (saved) |
| `feedCooldownUntil` | long game time; 0 = none. The D286 animal-wide feed wait (`taming.feed_cooldown_ticks` 2,400), one clock for the hand feed (D6 steps 5, 6), the feeder credit (D495) and the thrown meal (D26 part B) | saved on the animal (NBT `FeedCooldownUntil`) |
| `peoplePrior`, `priorAnchor` | float −20..0, long | saved on the animal |
| `ThreatBook` | ≤ 8 rows: key (GROUP id + type + ≤ 4 attacker UUIDs, or TYPE), `fearBase`, `fearAnchor`, `lastSeen` | saved on the animal (NBT `ThreatBook`) |
| `speciesPrior` | ≤ 8 entries: entity type → (prior float −20..0, anchor long) | saved on the animal (in `ThreatBook`) |
| `warningCooldownUntil` | long game time; the existing F2.6 warning cooldown, one per animal, shared by the player warning and part M | saved on the animal |
| witness queue | per level FIFO of incidents: victim group, candidates, impacts; an impact = (impact id, dimension, hitTime, victim id, UUID, parents and pos at the hit, sev, lethal flag, attacker id, UUID and key or NONE, `fearable`, `placeEligible`), plus a snapshot (eye position, box width and height, in water) per party that left the level; plus an entity id → pending-incident count map for every attacker and victim in the queue | server, not saved |
Every write clamps. Formulas sit in a pure `KeeperRules` class. "Optional row" = trust 0, not the owner and not care-locked (`careLockUntil <= now`).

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
B. awardTrust(p, amount): if now < row(p).careLockUntil → gain 0 (N24; every path: hand feed, presence,
   feeder credit, thrown meal, defender credit, any gesture that pays trust; D6 reads the field); else if stress >= 20 → record
   STALLED_STRESS, gain 0 (D163, all three paths); else
   trustCenti = min(cap*100, trustNow + 100*amount); a gain that would tame the animal to a player who is not
   online in this level stops at the threshold − 0.01 (D26 part B). If the animal is wild and this gain takes p from below
   the threshold to it, the animal tames to p and D493 "first tamed" is granted to p (the only place).
C. Reads (pure). fearNow = fearBase * fear_kept_per_day ^ (max(0, now - max(fearAnchor, lastSeen))/24000),
   lastSeen NEVER counts as fearAnchor. trustNow = max(0, trustCenti - 1000 * whole days since trustStamp);
   a write stores it and advances trustStamp by the consumed days.
D. Player events (server, in arrival order). Every fear change first re-anchors fear.
   accepted hand-feed (one result from the D6 resolver: player, food class): awardTrust(p, taming.feed_trust
     × class factor); fear -= feed_fear_relief; familiarity += feed_familiarity. Only this event and the
     thrown meal award the feed trust. (D6 checked and started feedCooldownUntil.)
   thrown meal (D26 part B, after its gates; it starts feedCooldownUntil): awardTrust(p, taming.feed_trust ×
     thrown_share × class factor), p = the row of the thrower UUID, online or not. No fear relief, no familiarity.
   defender credit (D26 part D, once per episode and keeper): awardTrust(K, taming.defend_trust).
   feeder meal (D495), called once per eat: at a bite at a feeder, or at eat() of a D21 piece of origin FEEDER.
     filler = the feeder's last hand-filler, or the filler saved on the piece. No filler (a hopper fill cleared
     it) → nothing, clock unchanged. Else if now >= feedCooldownUntil: feedCooldownUntil = now +
     feed_cooldown_ticks, then awardTrust(filler, taming.feeder_trust) (the lock and stress gates may make it 0).
     Else nothing.
   hurt by p (direct or projectile owner), once per hurt event with its final outcome:
     sev = min(1, dmg / (0.25 * maxHealth)), 1 if killed; fear += hit_fear(sev) = 20 + 60*sev;
     familiarity += hit_familiarity; trust -= hit_trust_loss; careLockUntil = max(careLockUntil,
     now + care_lock_ticks) (N24; the row is made if new); record the impact (part E)
   p breaks its feeder or eaten tree in its space: fear += break_fear; trust -= break_trust_loss
   p breaks its nest block or own egg: fear += nest_break_fear (D498 stress step and parent attack unchanged)
E. Witnesses (players and part J alike). Each hurt of a member of a group, or of a young animal with parents,
   records one impact (State), with fearable = an attacker that part D or J records, and placeEligible = D19
   part A's rule (damage type not in `projectnublar:no_danger_place`, no recent place impact of the victim
   within merge_radius and witness_gap_ticks). A hurt with neither records nothing; a hurt with no attacker
   (a fence shock, a fall) is a place impact with attacker NONE. At the end of the tick, one incident per
   victim group: the impacts, and the candidates (members plus the victims' parents, each once).
   The queue runs at witness.checks_per_tick `sees()` calls per level per tick, oldest incident first,
   starting in the hit tick itself, resumable; every sight test of every incident counts against it, so a
   busy tick only delays awards.
   No party is lost, a killing blow included:
   - Snapshot: when an entity with a pending count > 0 dies (`die()`) or is about to leave the level
     (despawn, discard, unload: NeoForge `EntityLeaveLevelEvent`, Fabric `ServerEntityEvents.ENTITY_UNLOAD`,
     both fired while it is still in the level), each of its pending incidents stores its snapshot, its
     count entry goes, and those incidents move to the head of the queue (urgent). An impact not yet built
     into an incident is built then. A test reads the snapshot for a party that left and the live entity for
     the others (D10 part 1 takes a snapshot target). With an empty queue an urgent incident resolves in the
     hit tick.
   - A candidate no longer in the level is skipped. Nothing else drops an incident.
   For candidate W, skipping impacts where W is the victim; each impact resolves on its own:
   - Fear (fearable impacts): per attacker key, impacts in falling sev; W saw it if sees(W, attacker, WITNESS)
     AND sees(W, victim, WITNESS) at the tick the test runs (D10, with its see-through exemption for both rays;
     sound and thermal notice do not count). The first seen
     impact of a key gives the award; that key's other impacts are not tested again for fear.
   - Place (placeEligible impacts, D19 part A): saw = sees(W, victim, WITNESS), whatever the attacker's presence or
     visibility; once per (W, impact id). A lethal impact tests no candidate of the victim's group: D19's
     mate-death pass marks them; only the victim's parents outside its group are tested.
   Where one pair is tested twice in a tick, the D10 sight cache answers the second. A test that runs after
   the hit tick reads the live entities where they are then.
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
     starts inside r. Standing species: part M. No attack target, no prey-list change. An entity
     whose key has no row uses fearNow = −(its type's species priorNow) (part L), else the species rule. Young, eggs, nests: unchanged.
H. People prior. priorNow = prior × 0.85^((now - priorAnchor)/24000). On an optional-row drop:
   c = clamp(round((trust - fear) × familiarity/100/3), -5, 0); store (clamp(priorNow + c, -cap, 0), now).
   A new row reads fearBase = min(prior cap, -priorNow), cause PRIOR. The cap is at most 20 and is applied
   on insert, on load and after a config change.
I. Keeping players. Rows with trust > 0 and the owner row sit outside the cap (D286 holds; such a row
   reaches trust 0 after ceil(trust / trust_decay_per_day) days away). Optional rows: at most max_rows.
   Once per 24,000 ticks per animal (phased by id), after each insert and on load: drop optional rows with
   away >= away_days and familiarity < keep_familiarity; over the cap evict lowest familiarity, then oldest
   lastSeen, then UUID. The cap runs after the write; a lower cap trims only optional rows. A care-locked row
   (a hitter at trust 0) is not optional until its lock ends, on insert, on load and after a cap change alike.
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
M. Display at a remembered attacker (P27). A step inside the D63 standing reaction (face the threat), not a
   FIGHT behaviour. Runs when: a standing species (`flee_or_stand` stand, or a carnivore whose D13
   stand-or-retreat test says stand), awake and not downed (D12), in no fight, hunt or flee; an entity e
   that matches a ThreatBook row (part J; a species-prior-only entity does not count) with sees(animal, e)
   and inside part G's r. Then: face e; if now >= warningCooldownUntil and the species has a Done display
   clip (table below): play it once, facing e; warningCooldownUntil = now + the species warning cooldown
   (D102 halves it in the aggressive mood, as for players). No Done clip: face only.
   A played display is aimed at e: e gives way (D23 part A, N37). Face only aims nothing.
   Never: ATTACK_TARGET, a fight record (D524), a bluff (D528, which runs only inside a fight), a herd
   alarm, a stress step. A fight starts only by the existing rules (it or its young is hurt, a guarded nest,
   a hunt); D102's "attack after a warning" stays for players only. The clip runs to its end unless a higher
   activity takes over; e leaving r or sight ends the facing after the clip.
   | Species | Clip (art list) | Today |
   | Tyrannosaurus | `roar`, Done (7.5 s) | display |
   | Triceratops | `roar`, Done | display |
   | Brachiosaurus | `roar`, Done | display |
   | Velociraptor (Nublar, Sorna) | threat display: Placeholder (Nublar), none (Sorna) | face only |
   | Dilophosaurus | `intimidate`: Needs conversion | face only |
   Sound: the species' threat sound only where the art list marks it Done; none is Done today, so silent.
```

**Art needed (already rows in the art list; part M works without them).** Velociraptor threat display (screech) clip; Dilophosaurus `intimidate` conversion; a Done threat sound per standing species.

**How part J fits the decided rules.** Unchanged: prey, avoid and never-attack lists (D438) and the D520 prey score (a hunter never reads fear); the flee list's members; the stand-or-retreat ratio and its re-check (D13, D523; fear never enters threat); the danger place (D61); the failed-target ring; the stalk end on notice (D521); the herd alarm (D63), which a startle still writes. Changed in reach only: D60 ambush and the 12-block stalker line, for remembered keys (header). Balance: prey that survived an ambush is harder to ambush again by that pack or species, if it sees the ambusher waiting; `threat_memory.effect` (0..1) scales that down in playtest.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Calm-minute trust, hand-feed base, feeder, decay | +1, `taming.feed_trust` 10, +2, −10 | trust per 1,200 eligible ticks / feed / meal / day, all behind stress < 20 | Taming speed, as decided | D163, D286, D495 |
| Hit and break trust loss | 20, 5 | trust | Harm undoes taming | P1a |
| Care lock after a hit | 100 | ticks; locked while now < hit + 100 | Feeding right after a hit buys nothing | N24; the mod: `taming.careful_ticks` 100 (CourtshipTuning.java:19), window `now - hurt < 100` (Representation.java:632-633, Knowledge.java:241-242) |
| Calm fear relief | 2 × (1 + 4 × trust/cap) | fear per calm minute | A trusted keeper calms a fright faster | Nublar's own; the mod eases fear 0.02 × (1 + 4 × like) per 1,200 ticks (SocialBookTuning.java:7-9, 19; SocialBook.java:449-458), a different input |
| Hand-feed fear relief, familiarity | 10, 5 | fear, points | One feed undoes a startle | relief Nublar's own (the mod: kindness 0.08, melt 1.25, SocialBook.java:367-387); familiarity `acts.note.familiarity` 0.05 |
| Calm-minute familiarity | 1 | per 1,200 ticks within 16 blocks | Keep line after 20 minutes near | Nublar's own |
| Hit severity | dmg ÷ (0.25 × max health), cap 1 | 0..1 | A sword hit on a raptor is severe | TouchSense.java:10-16 |
| Hit fear, familiarity | 20 + 60 × sev, 5 | fear, points | One hard hit is remembered | Nublar's own (the mod learns 0.5 of a blow, `acts.blow.learned`) |
| Witness fear | 0.25 × hit fear (5..20); × 2 for a parent of the victim | fear | Mates remember who hurt one of them | 0.25: `acts.witness.learned`; applied to the victim's hit fear and × 2: Nublar's own (P2). The mod sets RIVAL or ATTACKS at min(1, max(same-type intensity, 0.4 + dmg ÷ max health)) for an identified attacker and victim (Bend.java:148-150; Knowledge.java:1024-1052) |
| Witness sight tests | 512 | `sees()` calls per level per tick, all incidents | Delays a witness; a party that left is tested from its snapshot, so none is lost | Nublar's own |
| Feed wait | 2,400 | ticks, one clock per animal | A credited feeder, thrown or hand meal blocks the next credit and the next hand feed | D286, D495 (`taming.feed_cooldown_ticks`, BL F2.6 config) |
| Break fear | 10 (feeder, tree), 30 (nest, egg) | fear | Wrecking its things is remembered | Nublar's own |
| Fear kept per day away | 0.85 | factor | Fear 80 is 58 after 2 days away | `memory.feeling_kept_per_day` (SocialBook.java:170-181) |
| Away days, keep familiarity, optional player rows | 2, 20, 32 | days, points, rows | A passer-by is forgotten | `memory.away_days`, `kept_line` 0.2, `recent_rows` (SocialBook.java:541-581) |
| Return gap, presence gap | 40, 40 | ticks | | Nublar's own (2 sensor periods) |
| Line scale, keeper line | 0.5..1.5, known 60 and fear < 10 | factor, points | Raptor (6): keeper 3, stranger 6, feared 9 blocks | P1b range; terms Nublar's own |
| Startle trust lines, startle fear | 40 %, 70 %, 10 × surprise | of the cap, fear | | P3; fear `acts.surprise.learned` 0.1. The mod's ring is 8 blocks (`knowledge.startle_ring`), reference only |
| People prior per row, cap, divisor, wear | −5, ≤ 20, 3, 0.85/day | fear | | P4 cap; divisor `social.kind_acquaintances` 3; rest Nublar's own |
| Threat rows, effect | 8, 1.0 | rows, 0..1 | Reaction distance × 1.0..1.5 toward a remembered key | P27 |
| Species prior per drop, cap, divisor, wear, entries | −5, ≤ 20, 3, 0.85/day, 8 | fear, entries | A stranger pack of a species that hurt it is met up to 1.1 × farther | P27 (cap as P4); divisor `social.kind_acquaintances` 3; rest Nublar's own |

**Data and config keys.** No species key (reads `personal_space_radius`, `flee_or_stand`, `follow_range`, `stress_threshold`). Reads the planned `taming.feed_cooldown_ticks`, `.feed_trust`, `.feeder_trust` and D26's `.thrown_share`, `.defend_trust`. TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `keeper_memory.max_rows`, `.away_days`, `.keep_familiarity` | int, double, int | 4..128, 0.5..30, 0..100 | 32, 2, 20 |
| `keeper_memory.fear_kept_per_day`, `.calm_fear_step`, `.calm_trust_boost` | double, int, double | 0..1, 0..20, 0..10 | 0.85, 2, 4 |
| `keeper_memory.feed_fear_relief`, `.feed_familiarity`, `.hit_familiarity` | int | 0..100 | 10, 5, 5 |
| `keeper_memory.hit_fear_base`, `.hit_fear_scale`, `.break_fear`, `.nest_break_fear` | int | 0..100 | 20, 60, 10, 30 |
| `keeper_memory.hit_trust_loss`, `.break_trust_loss` | int | 0..100 | 20, 5 |
| `keeper_memory.care_lock_ticks` | int | 0..1,200 | 100 |
| `keeper_memory.witness_share`, `.witness_young_factor`, `.witness_checks_per_tick` | double, double, int | 0..1, 1..4, 16..4,096 | 0.25, 2, 512 |
| `keeper_memory.line_min`, `.line_max`, `.keeper_known`, `.keeper_max_fear` | double, double, int, int | 0.1..1, 1..3, 0..100, 0..100 | 0.5, 1.5, 60, 10 |
| `keeper_memory.people_prior_cap`, `.people_prior_per_row` | int | 0..20, 0..20 | 20, 5 |
| `startle.surprise_fear` | int | 0..100 | 10 |
| `threat_memory.max_rows`, `.effect` | int, double | 1..8, 0..1 | 8, 1.0 |
| `threat_memory.prior_cap`, `.prior_per_drop` | int | 0..20, 0..20 | 20, 5 |

**Tests.** Each asserts the change happened before any bound.
- Unit `KeeperRules`: fear 80, two reads at day 2 → both 58; 2 days unseen, then two sightings 20 ticks apart → 58 after each, for a player row and a threat row; a row never seen anchors on fearAnchor; trust 50 read at day 3 → 20; presence 1,199 ticks → no gain, 1,200 → +1; a 60-tick gap adds 0; prior −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with prior −50 or a config cap of 50 → a stranger starts at 20; a gain that would tame a wild animal to a player not online in its level → trust at the threshold − 0.01, still wild.
- Unit `KeeperBook`: cap 4 with 5 keepers of trust > 0 → all 5 kept; a save with the owner last reloads with the owner and ≤ 32 optional rows; a new row that gains trust in its first write is not evicted.
- Unit `KeeperBook`, lock under cap pressure: cap 8, eight optional rows of familiarity 30; player P (trust 10, familiarity 0) hits at T → trust 0, row kept; four new optional rows inserted at T + 50, a save and reload at T + 60 and a config cap of 8 → 4 at T + 70 each keep P's row with careLockUntil T + 100; P's feed at T + 99 → gain 0; at T + 100 → +10 (the row may go after T + 100; a new row has no lock).
- GameTest: a calm keeper behind a wall within 16 blocks gains +1 trust per 1,200 ticks and lastSeen does not change; at stress 25 trust stays and familiarity rises; a stressed animal eats from its keeper's feeder → trust unchanged, calm (feedCooldownUntil reset) → +2.
- GameTest, one feed clock (feeder hand-filled by P, then Q; stress 0): a raptor bites at the feeder at T → P +2, feedCooldownUntil T + 2,400; it eats a carried FEEDER piece with filler Q at T + 100 → Q +0; P's hand feed at T + 200 → TOO_RECENT, item kept; at T + 2,400 → accepted, +10 or its class. A hopper-filled feeder (no filler) eaten at T' → nobody gains, feedCooldownUntil unchanged, a hand feed at T' + 1 accepted.
- GameTest: a treat hand-feed → trust +20 exactly once; with `taming.feed_trust` 8 → +16; two uses in one tick → one feed; two players inside 2,400 ticks → only the first gains.
- GameTest: tamability −50 % → trust passes 100 and tames at its threshold; D493 granted once, to that player.
- GameTest: a hit costs the player 20 trust; a feeder break 5; each once.
- GameTest, N24 (stress held at 0 by the fixture, feed cooldown reset per case, three animals): hit at tick T then an accepted hand-feed in tick T → it eats, trust gain 0, fear relief and familiarity still apply; feed at T + 99 → gain 0; feed at T + 100 → +10. Presence minute and feeder meal completing at T + 50 → 0; a second hit at T + 60 moves the end to T + 160. Another player's feed at T → +10. Save and reload at T + 50 → still locked to T + 100.
- GameTest: Gallimimus herd of 6, one hit: 3 members that see attacker and victim gain 0.25 × the victim's hit fear; one behind a wall, one asleep, and one that sees the attacker but not the victim behind a wall gain 0.
- GameTest: one tick, five hits on five members at separate places: a member that saw only the fifth hit is credited for it; a struck member credited for another member's hit it saw, never its own; a parent of a hit young gets × 2, a non-parent that saw the same hit × 1.
- GameTest, impacts with D19 (herd of 6): one raptor bites mates at two spots 10 blocks apart in one tick → a witness of both gets two places and one fear award; a bite whose damage type a test pack adds to `projectnublar:no_danger_place` → fear, no place; two fence shocks (no attacker) at two spots → two places, no fear row; the biting raptor discarded before the queue reaches its incident → the places and the fear arrive from its snapshot.
- GameTest: a Triceratops witness of a hard hit (fear 20) warns the attacker at 8.5 blocks (inside 8.8) and cancels at 8.9; a keeper with known 60 and fear 0 walks to 4 blocks unwarned; a sneaking stranger with food is not warned (D287); the owner at stress above the threshold is warned; in the aggressive mood a standing animal warns the feared player outside its scaled radius (D102).
- GameTest, P3: a player in view enters 6 blocks → no startle; the tick after the player leaves sight (episode live) → startle at trust 40 %, none at 41 %; never noticed → startle at 70 %, none at 71 % (checked without the placeholder Gallimimus `startled` clip: herd alarm and flight).
- GameTest: a stranger with familiarity 10 and trust 0 is gone after the 2-day sweep; familiarity 30 is kept with fear × 0.72.
- GameTest, part J: pack A bites a Gallimimus for 8 (sev 0.8, fear 68) → one row for pack A; a stalking raptor of uninvolved pack B at 14 blocks → no flight; one of pack A → flight (12 × 1.34 = 16.1); effect 0 → no flight from either. After a restart, the stored biter is seen → the row re-keys to its new group; pack B still unmatched. A split leaves the row with the half that keeps the group id.
- GameTest, ambush: the same ambush with pack A (remembered), pack B and effect 0: the waiting pack A ambusher seen at 14 blocks → the prey flees before the spring; pack B and effect 0 → the spring at 6 and a predator startle.
- GameTest, part K: a raptor seen at 10 that walks to 4 → one approach startle; a raptor first revealed at 4 from behind a wall → one surprise startle, with an empty ThreatBook; a remembered Triceratops attacker revealed at 4 → no startle; a pig revealed at 4 → none.
- GameTest, standing route: a Triceratops hurt by a zombie (TYPE row; zombies have no group) faces a zombie between its base and grown radius and stops facing it outside; a skeleton (no row) at that distance → no reaction; effect 0 → no reaction beyond the base radius.
- GameTest, part M: a Triceratops bitten by pack A sees an A member inside r → `roar` once, facing it, warningCooldownUntil set; no ATTACK_TARGET, no fight record, no bluff, no herd alarm through the clip and 200 ticks after; a second display only after the cooldown; a player warning just played → no display until it ends; aggressive mood → cooldown halved, still no attack; pack A bites it → the existing fight starts. The A member at whom the `roar` played gets D23's GIVE_WAY. A Velociraptor with the same row faces, no clip, and its target gets no GIVE_WAY. A pack C raptor read only through the species prior → no display. A sleeping or downed Triceratops → nothing.
- GameTest: nine attacker keys → 8 rows, oldest out; an iron golem's hit makes no row.
- Unit `KeeperRules`, part L: a pack row of fear 60 leaves → raptor prior −5 (capped per drop); five such drops → −20, never lower; −10 at day 0 with a −5 drop at day 1 → −13.5, at day 2 → −11.475; a save with −50 or a config cap of 50 → −20 on load.
- GameTest, part L: after pack A's row leaves, a stalking raptor of uninvolved pack C at 12.2 blocks → flight (line 12 × 1.025 = 12.3 with prior −5); at 12.4 → none; a zombie at that distance → no change; a new row for pack C starts at fear 5 before its hit; effect 0 → no flight.
- GameTest: `/projectnublar debug roundtrip` keeps KeeperBook and ThreatBook (D391).
- GameTest: a one-hit kill of a Gallimimus in front of its herd of 12, with the queue pre-filled beyond 512 tests: the incident goes to the head of the queue; every member with `sees()` of attacker and the victim's snapshot has its witness fear by the next tick, the others none; no tick runs more than 512 `sees()` calls. A hard hit queued behind a full queue, then a fatal second hit on the same victim 10 ticks later: the first incident moves to the head and its awards arrive once each. A chunk unload that takes the herd and a queued incident: no award, no error, the queue and the count map empty; only the attacker unloaded, the herd loaded → the awards arrive from its snapshot.
- GameTest, cost: a herd of 100 Gallimimus (`group_max` raised for the test); in one tick a player, a raptor pack and a zombie hit 30 members: the test computes the expected awards from the fixture geometry; assert those awards > 0 and exact, each (witness, key) once, then that the queue drains within ceil(tests / 512) ticks, ≤ 32 optional player rows and ≤ 8 threat rows per animal, 0 KeeperBook payloads. Then an explosion kills 30 members in one tick: every expected award arrives once, no tick runs more than 512 `sees()` calls (counted), no place test for a group member of a lethal impact; worst tick and drain ticks reported. Timing measured apart (JFR).

**Cost.** Rows are per player, per attacking group or per attacker type, never per individual of a group or per herd mate. Averages over a full sensor period for the 5-player fixture, phased by entity id (ids sharing a phase bunch into one tick): 100 animals hold ≤ 500 trust or optional player rows and ≤ 800 threat rows and ≤ 800 species-prior entries (≈ 110 KB heap); 25 player-row updates per tick; threat lookups ≤ 8 per listed entity per scan, only for entities a sensor already found, none for an empty book. Witness work per incident: candidates C × (distinct attackers + impacts scanned) `sees()` calls (at most one ray per new pair per tick, through the vanilla sight cache); awards ≤ C × distinct keys. Worst case, a whole herd of 100 hit in one tick: about 2 × 100 × 100 = 20,000 tests, spread at 512 per tick over 40 ticks; awards arrive late, none lost (a party that left is read from its snapshot). No sight test runs outside the budget: a death or removal costs one snapshot per pending incident of that entity (a few doubles) and a move to the head of the queue, so the worst tick is 512 `sees()` calls whatever k members die at once. A lethal impact adds no place tests for its group (D19's mate-death pass marks them). Part M: no new scan; it reads part G's result for entities a sensor already lists, and starts at most one clip per animal per warning cooldown (10 to 20 s proposed, FS F2.6; at least 5 s when halved). N24: one long compare per trust award. No new packets (the clip uses the existing animation sync).

**Do not copy.**
- The mod's witness has no cone or sleep check and a kill uses another ray (Perception.java:130-137, FaunaWorldEvents.java:186-191): here a witness needs `sees()` of both attacker and victim.
- The mod keeps one opinion per individual it meets and never evicts visible ones (Knowledge.java:2037-2051): here non-players are one row per group or type, 8 at most.
- The mod's per-kind sum has no decay (SocialBook.java:58-115): here the species prior is adverse-only, capped at 20 and worn 0.85 per day.

### D2. Flee and stand as a group: no-way-out test, shared flee heading, herd defence
Package: F2.6 (Flee or stand, Lost sight and fleeing), F2.5 part A (herd steering) and part B (Calls and alarms). Serves or changes: D523 (gives "an animal with no flee path" its test; BL F2.6 "These never retreat" bullet); D13, D63, D485, D488 (served, unchanged); D40 (served: its reachable-area record keeps its boundary cells); D25 (its solo fill gives a lone animal its area); D23 (its SPACE_ACT entries into AVOID are never flights); D218 (changed for the adult Gallimimus, P9); PFC section 7 question 3 and PFC section 5 "Coordinated flight" (settled, P8).
Decided (lead, 2026-12-08):
- P8: a fleeing herd runs on one shared heading from the start; each animal's own escape is the fallback when its shared path is blocked. Settles PFC question 3. The front, rear, blocked-route and leader-lost scenes still run and must pass. `ai.flee.herd_heading` stays as a switch, on by default.
- P9: after 3 failed escape paths in a row, a cornered adult Gallimimus may kick or bite a threat inside reaction range, behind the existing target switches (D488, owner safety). Young of every species never do. Changes D218 for the adult Gallimimus only. "In a row" has no time window: only an escape, a new threat or the end of that flight resets it.
- N11: an animal in a closed pen first runs to the farthest point it can reach from the threat; only after that does a failed escape count. Adds to P9 and to the D523 count. Any cornered animal, a lone one included: the point comes from its group's D40 reachable area, or from D25's solo fill for an animal with no group area (no fill of D2's own).
- The D523 failed-escape test (I1) is unchanged.

**In game.** A surprised Gallimimus herd runs as one body. It turns along a fence that blocks its line. An animal whose line would pass the threat breaks off on its own escape. An adult Gallimimus trapped in a small pen first runs to the far side from the threat; there it fails three escapes, then kicks the threat that comes inside its reaction range (`attack1`/`attack2` "Cornered defence", Art Done). A young one keeps trying to flee. A raptor that retreats from a T. rex into a dead end turns and fights on, and retreats when a way opens.

**Assumptions.** (1) One escape attempt is one flee point (BL "Lost sight and fleeing": 16 blocks, re-pick on arrival or every 20 ticks) plus its walk, including any stuck-ladder rungs on that walk. (2) Shared flight uses the existing context steering and adds no path per member. (3) Collective retaliation is not in this design: it would change D13. "Herd defence" means a standing herd stands (D485), a cornered fighter fights on, and a cornered adult Gallimimus defends itself. (4) Flight needs no clip. Gallimimus walk and run are "Needs conversion" and its startled clip is a placeholder (Art). Flight plays whatever the ordinary `MovementGait` selector has, and tests check state and motion, not clips. (5) "Reaction range" is the radius of D1's `ReactionRule.resolve` for that threat: the player branch (P1b: 0.5 to 1.5 × personal space, with its exemptions) or the non-player branch (species rule distance, grown by a ThreatBook row).

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `FLEE_FAILS` | record (threat UUID, episode id, count 0..K, firstFail long game time) | server memory. D523: expiry `fail_window_ticks` after firstFail. P9: no timer; cleared with that threat's AVOID episode |
| far point | (cell BlockPos, area version int, tries 0..far_point_tries, path request or none, done boolean) | field on the flee behaviour, not saved; reset with the episode |
| reachable area (D40 group fill, or D25 `soloRoom`) | adds `boundary`: packed cells of the fill with an unfilled 4-neighbour (≤ 6,000), and result COMPLETE (D25); plus a ranking cache (area version, threat cell) → boundary order | group field (or the lone animal's field), filled in the existing fill pass; not saved, refilled after a reload |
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
//    FAILED    no flee point; no path (read only after D19 part C's single retry without the place cost has ended); path gain < min_gain_blocks; or the walk ends stuck after its last ladder rung
//    DELAYED   the path budget, the J16 throttle or FallbackBudget refused the search, or the D19 retry is deferred: attempt stays open, retried next tick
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

// 1b. Far point (N11). Before the first counted attempt of an episode (both counting paths), once:
area = D25 `recordFor(o)` (the group record of o's fit key holding o's feet, or a lone animal's soloRoom).
       No current result: one fill request (D40 runner, coalesced; DELAYED while
       it runs). Result not COMPLETE (OPEN or UNKNOWN), or o not in it: far point done (no step).
cands = area.boundary ranked by squared horizontal distance from the threat's cell, high first; tie: nearer
       o. Cached by (area version, threat cell), shared by every animal that reads that area.
next:  F = the first untried cand with dist²(F, threat) > dist²(o, threat); none: done. Target T = F moved
       horizontally toward o by o's half width w/2 (the body's edge, not its centre, at the boundary).
       o within far_point_arrive_blocks of T: done                         // already as far as it gets
       BodyFit.reachY at T for o's own box == NaN (the group fill does not prove o fits): skip F, next, no
       path; at most far_point_fit_tests such tests per episode, then done.
       tries == far_point_tries: done. Else tries += 1; one path to T (path budget, D19 part C retry; DELAYED
       keeps this request and T and runs next tick, never a new pick or try). NO_PATH, or PARTIAL ending more
       than far_point_arrive_blocks from T: next.
       Walk. Done when o is within far_point_arrive_blocks of T, or the walk ends stuck after its last ladder
       rung. A new area version mid-walk: next, from the new area's ranking (same counts).
// The far-point walk is never ESCAPED or FAILED: FLEE_FAILS is untouched until it is done; the escape gain
// (min_gain_blocks) applies only to the counted attempts after it.
// Fill pass (existing fill, no new cells): a filled cell with a 4-neighbour outside the fill joins boundary
// (4 reads of the fill's own set per cell). The farthest cell from an outside point is always a boundary cell.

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
on member m entering AVOID with an AVOID_TARGET from source s, or an alarm refresh from s:
  // D23's SPACE_ACT entries into AVOID are never flights: no FLEE_MODE, no FLEE_FAILS, no D523 count.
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
| far point: boundary cells by squared distance from the threat; far_point_arrive_blocks; far_point_tries; far_point_fit_tests | 2; 3; 16 | blocks; paths per episode; reach tests per episode | Where a penned animal runs first; when it has arrived; how many farther cells it tries when one fails | Nublar's own. FAUNA scans every cell of its own pocket fill and scores distance from the threat plus distance from the animal (`F/move/Pocket.java:147-165`, `F/core/Verbs.java:119-122`) |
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
| `ai.flee.far_point_arrive_blocks` | double | 1..8 | 2.0 | clamp |
| `ai.flee.far_point_tries`, `.far_point_fit_tests` | int | 1..8, 1..64 | 3, 16 | clamp |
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
- Unit, `FarPoint`: threat west of a closed area → F is on the east boundary; threat at (0,0) and boundary tips at (20,0), (19,10), (15,15) → F = (19,10) (squared distance 461, which no fixed 8 directions keep); a cell 3 blocks farther than o → picked (no 4-block gain needed); o already in the far corner with the threat in the middle → done at once (not the opposite corner, past the threat); an OPEN or UNKNOWN result → no step; a new area version → the next pick comes from the new ranking, tries not reset; a far-point walk leaves FLEE_FAILS at 0 and never gives ESCAPED or FAILED.
- Unit, `FarPoint` failures (fake path service): F's path NO_PATH → the second farthest is tried; a PARTIAL ending 5 blocks short → next; F whose target fails o's BodyFit → skipped with no path; a DELAYED request 10 ticks in a row → the same T requested again, tries 1; after 3 paths → done and the count starts.
- GameTest (N11, lone): one adult Gallimimus with no group in a closed 9 × 9 pen, a no-AI flee-list mob at one side → D25's solo fill runs once, the walk ends within 2 blocks of the far side before any FAILED; a T. rex alone in a pen whose far corner is a 1-wide notch → it goes to the farthest spot its body fits.
- Unit, `HerdFleeHeading`: members shifted by (1,000,000, 0, −1,000,000) give the same H; two members with opposite velocities keep H; coincident members and source give no flight; zero fleeing members end the flight with no division (no NaN); a threat 180° ahead re-aims in one step; with the threat behind, a 180° wanted change takes 4 steps.
- GameTest: a raptor fights a T. rex in a dead-end corridor 3 blocks wide, and its D523 re-check retreats. The search counter shows at least 3 real flee searches. The raptor then has the T. rex as `ATTACK_TARGET` and stays in FIGHT over 3 more re-checks. The far fence is then removed. Two events are asserted apart: within 100 ticks a probe returns PATH_AVAILABLE and `CORNERED` clears; then the raptor walks the committed path, an ESCAPED result is recorded, and it is past the gap within 200 ticks.
- GameTest (tags): a probe is pending against the T. rex when the raptor's opponent becomes a second T. rex: the probe result is discarded and no navigation changes. A raptor whose former pack hunt is cleared while it defends against B keeps B as its target (with D3).
- GameTest: same corridor with `ai.path_budget_per_tick` 0. The denial counter is above 0, no FAILED is counted, and `CORNERED` is never set.
- GameTest (N11 + P9): two adult Gallimimus in a closed 9 × 9 pen (a D40 area) with a no-AI mob from its flee list at one side: the first walk ends within 2 blocks of the far side, with FLEE_FAILS 0 on arrival; only then do 3 FAILED follow, and it attacks the mob once it is inside r, never before the third failure, and its activity is FIGHT, not AVOID. The mob moved outside r: `ATTACK_TARGET` and `DEFENDING` clear on that tick and AVOID resumes. A fence removed: the probe gives PATH_AVAILABLE and it flees. The same mob with a ThreatBook row (D1 part J): attacked at the grown r.
- GameTest (P9, players): wild Gallimimus, `targeting.wild_target_players` true → attacks a player inside r; false → no target. Tamed Gallimimus and a non-owner player: `targeting.tamed_attack_other_players` true → attacks; false → no target; its owner → never. A young Gallimimus and an adult Triceratops in AVOID never get `ATTACK_TARGET`. A Triceratops file with `cornered_defence` true is rejected.
- GameTest (P8 scenes, switch on): 12 Gallimimus. Threat behind: after 60 ticks every SHARED member's heading is within 45° of H. Threat in front: H re-aims in one step. Blocked route (fence across H): the herd turns along it, and a member whose fallback path fails switches to OWN and still gains distance. Leader lost (killed mid-flight): H still updates. Source despawned: the flight ends by `until`. One area hit on 20 members from one source starts exactly 1 flight. An alarm posted on a tick when no member is in AVOID: the flight starts at the first AVOID entry, and members entering AVOID up to 40 ticks later join it (still 1 flight).
- GameTest: `herd_heading` false creates no flight object, and each member uses the individual flee.
- GameTest (D23): a herd member that enters AVOID through a D23 GIVE_WAY (no AVOID_TARGET) → no flight object, no FLEE_MODE, no FLEE_FAILS, no D523 count; a member that then gets an AVOID_TARGET starts the flight.
- GameTest at 100 (test-only capacity override): 100 Gallimimus, alarm from one side. The test first requires a live shared flight (SHARED members > 0), steering evaluations > 0 and a rising mean distance from the source. Then it checks two separate counters: heading-pass member visits ≤ 100 per heading step (one fused pass), and steering evaluations ≤ 10 per herd per tick (their neighbour reads are counted apart and reported). In the blocked-route fixture at 100 it requires at least 1 fallback grant, and then ≤ 2 grants per tick.

**Cost.** One animal: O(1) per escape attempt; the far point reads one cached ranking (one sort of ≤ 6,000 boundary cells per area version and threat cell, shared by the herd), ≤ 16 reach tests and ≤ 3 paths per episode through the path budget (100 penned animals: at most 300 far-point paths, queued by `ai.path_budget_per_tick`; no fill of D2's own, a lone animal uses D25's solo fill); the fill pass adds 4 set reads per filled cell, at most 24,000 when it runs; a cornered animal adds one probe search per 60 ticks through the path budget. Herd of 100 in shared flight: one fused pass over the members per 20-tick step (count, relative positions, velocities and the front test together: 100 visits, 5 per tick on average) and one source lookup per step. Steering stays at 10 evaluations per herd per tick (member loops inside each, linear in n, PFC section 4 fact 4), and fallback paths at 2 per herd per tick. One flight per incident, so an area hit costs one flight start, not one per struck member. Nothing compares every member with every other.

**Do not copy.**
- The per-think pressure decay (note 02 fault 5) would make "no way out" depend on player distance; here a game-time window is used.
- FAUNA counts any route failure of any drive (`F/core/FaunaMind.java:1216-1231`). Here only terminal escape results against one threat count.
- A count-divided weighted centre (note 02 fault 4) would move H with world position; here only velocities and relative vectors are used, with a translation test.
- A per-animal startled-share scan (`F/core/FaunaMind.java:388-403`) is n² in a herd of 100; here one heading per herd per 20 ticks.
- FAUNA's far cell adds the distance from the animal itself (`F/move/Pocket.java:147-165`), so an animal already in the far corner is sent to the opposite corner, past the threat. Here only the distance from the threat counts.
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
//    A test by a hunter for which D10 blind(o) holds fails (D29 part D: spit blindness).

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
        every tick. The timer starts on the first tick the hunter is within 3 blocks and has clear sight of it (a block ray to the point; D10 blind(o) does not fail it, so a blind hunter's search can still end, D29 part D). It resets when that stops being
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
Package: F2.5 part B (Stalking and ambush, Pack hunting), with two gene values added to the F2.0 `BehaviourGenes` reader. Serves or changes: D54, D521, D522, D525, D112 (served); D431 (unchanged: the slot-against-ring comparison stays, and the leader's approach works with either formation); D53, D59, D60 and the 60-tick pack deadline (changed for edited animals, P7); D29 (the Dilophosaurus opening spit, N64).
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
| Dilophosaurus | `move.walk` Done | `run` Done | one opening `spit` when the spit is legal before it reaches `attack_reach` (D29 part C, N64); a pack leader or member only after the step 7 call, an ambusher only after it leaves the D60 ambush, then run into `attack_reach` and bite | yes, as raptor |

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
Package: F2.0 (`BehaviourGenes`, the effect registry, Debug Stick page); called from F1.5 `GenomeEffects.apply`; readers in F2.4 and F2.6. Serves or changes: D30 (kept: the gene and curve of each effect stay in Java), D13 and D112 (retreat ratio, below), D173, D523, D60 (not touched: F2.5 and D4 own the ambush draw); D16 (effect 6), D24 (rule 2 multiplies effect 4's drowsy chance by its spend factor).
Decided (lead, 2026-12-08):
- P21: Stress Tolerance moves the retreat ratio, 1.5 to 2.5 around 2, and the drowsy chance, 1/40 to 1/24 per second around 1/30. Extends D13/D112's retreat ratio and D173's gene directions. D523's 20-tick recheck uses the new ratio. Its low-health override and three fight-on exceptions stay in force. F2.4's drowsy roll (BL:4712) uses the same Stress Tolerance gene.
- P24, approved as config start values: aggression scales the F2.6 warning cooldown draw (× 0.67 at +100 %, × 1.33 at −100 %) and the notice (sight) range (+15 % at +100 %, −15 % at −100 %); Stress Tolerance moves the species stress threshold (+15 points at +100 %, −15 at −100 %). Fills the sizes of the BL F2.0 gene rows and D173.
- N29: the Agility gene scales turn rate inside a species range (effect 6; the gene, its Sequencer control and its readers are in design D16 rule 3).
- Clone variation is ± 5 % (`editing.variation_percent` = 5, left open by BL F1.5). It is a saved hatch draw that multiplies the effective stats and is never written back into the gene value; it does not touch the gene percentage that these effects read, so unedited clones get identical values for all six effects; only edits and heredity (D428) spread them.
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
| 4 | drowsy chance | stress_tolerance | MULTIPLY | 1/30 per second (BL:4712) | `genes.stress_tolerance.drowsy_spread` | 0.25 | the F2.4 REST drowsy roll × D24 rule 2's spend factor (1..2) |
| 5 | retreat ratio | stress_tolerance | ADD | `genes.retreat_threat_ratio` (BL:3467, 2) | `genes.stress_tolerance.retreat_ratio_spread` | 0.5 | F2.6 FIGHT stand-or-retreat and the D523 re-weigh |
| 6 | turn rate (N29, design D16 rule 3) | agility | MULTIPLY | species `movement.turn_rate_deg_per_tick` (D16) | `genes.agility.turn_rate_spread` | 0.3 | F2.1 `ContextSteering` turn cost, `TurnEasing.yawStep` and the body catch-up (D16); `GeneTuning` caches the factor, not the angle |

- Effect 2 and the sight sensor: the BL F2.6 sensor lists players "in follow range" (BL:5490). It lists them inside the largest R this animal can have (follow range × (1 + spread) × 1.5 for D102 × any other D10 range factor above 1, at most 128 blocks), then tests each player against the animal's own R. Without this a raised R finds no one beyond the base follow range.
- The config generation is a public read on `NublarConfig`: D14 compares it to recompute knockback resistance after a TOML-only change.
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
| `genes.agility.turn_rate_spread` | double | 0..0.6 | 0.3 | clamps (D16 rule 3) |

No species JSON key (YAGNI, JB "Design limits").

**Tests.**
- Unit: the config spec has no key that names a gene or a curve (registry and spec compared); every registry effect, the six including Agility, has exactly one spread key with one CF row.
- Unit: at gene 0 every effect returns its owner value exactly: drowsy 1.0 / 30.0, retreat from `genes.retreat_threat_ratio`, sight × 1, the species threshold, the unscaled cooldown draw, turn rate the species `movement.turn_rate_deg_per_tick` (D16's unit cases: Agility +100 % gives 13°, −100 % 7°, spread 0 the base).
- Unit: Stress Tolerance +12 % on base 50 gives 51.8 → 52; a pack species with base 60 at gene 0 gives 60; gene +150 % clamps to u 1 (65); drowsy at +100 % is 1/24 and at −100 % 1/40; `genes.retreat_threat_ratio = 3` at +100 % gives 3.5; sight at aggression −100 % is × 0.85.
- Unit: with every spread set to 0, gene ±100 % gives the owner values (the effect can be switched off by config).
- Unit: a config reload changes the generation; the next `tuning()` rebuilds once; a second read does not.
- GameTest: a player at 1.1 × the base follow range in open daylight: a raptor with aggression +100 % can notice them (score > 0, listed by the sensor); an unedited raptor does not list them.
- GameTest: a raptor with aggression +50 % and a fixed cooldown draw of 300 ticks warns again after 250 ticks; an unedited raptor with the same draw after 300.
- GameTest: a Triceratops with Stress Tolerance +100 % stands against an attacker at 2.3 × its threat; an unedited one retreats.
- GameTest: young of parents at Stress Tolerance +30 % and −30 % read their own gene; save and load give the same values.
- GameTest, 100 Gallimimus, 50 unedited and 50 at aggression +100 %: each rebuilds once at spawn. Set `genes.aggression.notice_range_spread` 0.15 → 0.30, reload, force one read each: exactly one rebuild per animal; edited animals' sight factor goes from × 1.15 to × 1.30, unedited ones stay × 1.

**Cost.** Per tick: one int compare per read. Per rebuild: 6 effects × (1 gene read + 1 multiply-add). 100 animals: 600 per reload, spread over first reads. Memory: about 50 bytes per animal.

**Do not copy.**
- A data key binds any trait or stat to any value (`MindSheet.java:204-223`): in Nublar that would break D30.
- Personality rolled from the UUID (note 07 §3.1): young would not inherit it.

### D6. Readable reasons: the player can see why an animal did what it did
Package: F2.0 (dinosaur hover-box provider), F2.4 (food classes), F3.3 (feeder gauge), F2.6 (feeding, warning, trust), F2.1 (Debug Stick). Serves: D18, D430, D495, D497 (unchanged), D15, D162; reads D1 and D12; D25 (NEEDS_ROOM), D26 (meal heal, NEEDS_YOU), D28 (WEAK). Decided (lead, 2026-12-08; the last line 2026-12-09):
- P13: the hover box shows one reason line in plain words with no numbers, beside the D430 breeding line (both lines when both apply). Changes D149 (icons only).
- P6: a favourite food gives 1.5 × the hand-feed trust (15), a treat 2 × (20), by hand only; an optional refused food, set by no Beta species, is skipped in feeders and from the hand until hunger is urgent. Changes D286's flat +10 and D195 (the feeder gauge keeps food identity, part H). The foods are in the table below.
- P5 (D7): an active wound ranks the hurt icon as if health were 50 %; it takes no text line and the ordinary worst-need ranking stays.
- P18 (D12): a downed animal shows "Collapsed" first; its owner may feed it for hunger only.
- N24 (D1): the player who hit it reads why its care earns no trust for 100 ticks (TRUST_STALLED, cause HIT).
- N7 (D11): the owner of an animal on "roam free" reads that order (ROAMING).
- N46 (D25), N47 and N49 (D26), N59 (D28): lines NEEDS_ROOM, NEEDS_YOU and WEAK; a hand meal heals a wounded tame by up to half its value (steps 0 and 6).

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
`HoverReason` is an enum with explicit `id`, `priority` and lang key (never `ordinal()`); each text variant is its own entry (TRUST_STALLED_HIT, TRUST_STALLED_STRESS, ROAMING_HERD, ROAMING_ALONE, NEEDS_YOU_HUNGER, _THIRST, _STAMINA, _ALONE), so the payload's reasonId names the line. `ReasonPicker.pick(inputs)` is pure. A reason held by a condition has expiry `Long.MAX_VALUE`.

**Reason list, highest priority first.**
| # | Code | Shown to this player when | Text | Ends |
| --- | --- | --- | --- | --- |
| 0 | COLLAPSED | D12 downed flag set (every player) | "Collapsed" | the animal stands |
| 1 | WARNING_YOU | a personal-space threat display (F2.6) targets this player; not the D497 refusal display | "Warning you: back away" | display ends |
| 2 | REFUSED_* | a current `feedOutcome` for this player | "Won't eat: too stressed" / "Won't eat: not hungry" / "Won't eat: fed too recently" / "Won't eat this" | expiry |
| 3 | NEEDS_YOU | a current D26 `needCue` for this player (the cued keeper only); one entry per need code | "Hungry: needs food" / "Thirsty: needs water" / "Worn out: needs rest" / "Lonely: needs its own kind" | expiry = the cue's `until`, or the cue's end (D26 part C) |
| 4 | TRUST_STALLED | cause HIT: D1 `row(this player).careLockUntil > now`, only the player who hit, any distance in range; read from D1's field. Else a current `trustStall` and the player within 16 blocks; any trust, zero included. HIT first when both hold | HIT: "Trust not rising: you hit it"; stress: "Trust not rising: stressed" | HIT: expiry = `careLockUntil`; stress: expiry or leaving 16 blocks |
| 5 | AFRAID_OF_YOU | D1 fearNow ≥ 30, latched off below 25 (re-read on each recipient scan, since fear fades while unseen); text by `flee_or_stand` and D1 `fearCause` | "Afraid of you" / "Hostile to you"; cause WITNESS: "…: saw you hurt its herd"; WITNESS_YOUNG: "…: saw you hurt its young" | latch off |
| 6 | ORDER_PAUSED | `orderPause` ≠ NONE | "Stay order kept: back after it eats" / "… drinks" / "Follow paused until it wakes" / "Follow paused until it is safe" | pause ends |
| 6 | ROAMING | D11 command ROAM_FREE, owner only; shares 6 with ORDER_PAUSED, as `orderPause` is NONE while roaming | in a group (`GroupManager.groupOf`): "Roaming free with its herd"; else "Roaming free, no herd near" | another order, owner change or release |
| 7 | WEAK | D28 `weakUntil > now` (every player) | "Weak after its collapse: can't run" | expiry `weakUntil`; a reset to 0 (full health) ends it |
| 8 | NEEDS_ROOM | D25 `NeedsRoom` (every player); held by condition, expiry `Long.MAX_VALUE` | "Needs more room" | condition false |
| 9 | KNOWS_YOU | familiarity ≥ 50, trust ≥ 50, fear < 10 | "Knows you" | condition false |
WEAK ranks above NEEDS_ROOM: weakness lasts at most a day, so a cramped animal that collapsed shows WEAK for that day and then "Needs more room"; the reverse order would hide WEAK for as long as the pen stays small.
The breeding line (D430), mood face and need icons are unchanged; the reason line sits below the breeding line.

**Update.**
```
A. Feed resolver, the one server path for a held food (vanilla interaction: the server resolves the sender
   and checks reach). One use per player per tick. Steps in order; the first match is the outcome:
   0 D12 downed: not the owner → PASS; the owner goes on with steps 3 to 5 and, if accepted, the eat path
     with the D26 part A heal (hunger, heal, one item, cooldown): no trust, no familiarity, no gesture, no
     D497 display or snap
   1 item in no dinosaur diet → PASS, no outcome
   2 stress ≥ 20 → STRESSED: D497 as decided (refusal, warning display, stress step, possible snap)
   3 not this species' diet, or a diet item whose food value for it is not above 0 (G21a) → WRONG_FOOD; its refused food while the hunger band is above URGENT → WRONG_FOOD
     (URGENT or HARMFUL: it goes on as plain food, class factor 1)
   4 hunger > 0.75 → NOT_HUNGRY
   5 now < D1 `feedCooldownUntil` (the animal-wide 2,400-tick wait, shared with feeder and thrown credits) → TOO_RECENT
   6 ACCEPTED: the D26 part A heal split first (v = the eater's bite value;
     healHp = min(missing, heal_share × v × hp_per_point); hunger += v − spent; the reserve is filled with v),
     then the existing eat path once (hunger += v − spent, one item consumed), start the
     cooldown (feedCooldownUntil = now + `taming.feed_cooldown_ticks`), then one accepted-feed result (player, class) to D1, which
     alone awards `taming.feed_trust` × class factor, fear relief and familiarity.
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
   a D1 row write (trust, familiarity, fear, cause, careLockUntil, trust decay materialised); a stress band
   change; an orderPause change; a need band change, a D26 `needCue` write or end, a D28 `weakUntil` write,
   a D25 `NeedsRoom` change; for the owner only, a D11 command change, owner change or group join or
   leave of this animal (ROAMING_HERD and ROAMING_ALONE are held by condition, expiry Long.MAX_VALUE); a D12 downed flag change; an eviction from feedOutcome or trustStall; and on each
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
   An eater debits one portion: the oldest portion it may eat. Eligibility and the bite value v are decided
   before the gauge changes: a named portion needs a finite diet value v > 0 for this eater (G21a; zero,
   negative or not in its diet → skipped), its refused food only in the URGENT or HARMFUL hunger band; an
   anonymous portion has v = the smallest positive value in the eater's diet, set apart from D21's display
   item (no positive value → skipped). No eligible portion → no debit, the gauge unchanged (D21's take finds
   none). Total % = the sum, as today. A feeder meal gives the D495 credit (+2) to the last hand-filler only,
   under D1's feedCooldownUntil, never a class factor; a hopper fill clears the filler.
   A D21 take gives no D495 credit: the credit comes once, when the piece is eaten (D21 part A).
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

**Data and config keys.** Diet file `data/projectnublar/diet/<species>.json` gains optional `favourite`, `treat`, `refused`: one item id each. At load each class item id is resolved through the item registry to its description id (the form `valid_food_items` uses, `DietReloadListener`) and must be a key there. A class entry that fails (unknown item, not in the diet, the same item twice, or a `refused` that would leave no other food with a value above 0) is dropped with one log line naming the file; the diet itself still loads. (A whole broken diet file is skipped as today, with no built-in retry.) No Beta diet file sets `refused` today; only `favourite` and `treat` of the three carnivores are set. When F2.4 moves diets to tags, the three keys move with them and the same checks hold. The gesture table is a Java map by model set, checked against the bake (missing clips drop out, BL F2.0). TOML, server:
| Name | Type | Range | Default | Validation rule |
| --- | --- | --- | --- | --- |
| `taming.favourite_factor`, `.treat_factor` | double | 1..4 | 1.5, 2 | clamp |
| `reasons.refusal_show_ticks`, `.stall_show_ticks` | int | 20..2,400 | 200, 1,200 | clamp |
| `reasons.afraid_on`, `.afraid_off` | int | 0..100 | 30, 25 | off < on, else both default |
| `reasons.knows_familiarity`, `.knows_trust` | int | 0..100 | 50, 50 | clamp |
| `debug.observation_slots`, `reasons.outcome_slots` | int | 1..32 | 8, 8 | clamp; fixed at entity creation |

**Tests.** Each asserts the line or state change first.
- Unit `ReasonPicker`: COLLAPSED beats every input, then warning; a current refusal beats NEEDS_YOU, NEEDS_YOU beats a stall, a stall beats AFRAID; HIT beats the stress stall; ROAMING beats WEAK, WEAK beats NEEDS_ROOM, NEEDS_ROOM beats KNOWS_YOU; NEEDS_YOU shows only to the cued player, WEAK and NEEDS_ROOM to every player; priorities unique except ORDER_PAUSED and ROAMING, which never hold together.
- Unit diet codec: `minecraft:beef` resolves to `item.minecraft.beef` and matches; a favourite not in the diet, two equal entries, a refused only food, or a refused whose other foods are all valued 0 or below → that entry dropped with one log line, the diet loads; a pack-only diet file with one bad class entry keeps its diet and its other entries.
- GameTest, each carnivore at hunger 0.5 and full health: T. rex raw beef → +15, cooked beef after the cooldown → +20; Velociraptor raw chicken → +15, cooked chicken → +20; Dilophosaurus raw porkchop → +15, cooked porkchop → +20; mutton for each → +10. Each feed raises hunger by that item's diet value and takes exactly one item; a treat in a feeder gives its filler +2, not +20.
- GameTest, refused-food mechanism on a GameTest-only diet file (a test species that refuses mutton): at hunger 0.5 mutton by hand → head gesture, mutton kept, "Won't eat this", trust unchanged; at hunger 0.2 (URGENT) the hand feed is eaten for +10.
- GameTest, part H: a feeder filled with 3 mutton then 3 beef: the test species eats the beef portions and skips the mutton at hunger 0.5, eats mutton at 0.2; a Velociraptor at the same feeder eats the mutton first (oldest); the total % matches the old gauge; save and reload keep the portions; a legacy save's fill is anonymous and eaten by both.
- GameTest, zero and negative values (GameTest-only diet: beef 4, mutton 0, porkchop −1): mutton or porkchop by hand → "Won't eat this", item kept, hunger unchanged; a feeder holding mutton then porkchop then beef → the bite takes beef (oldest eligible), hunger + 4; a feeder holding only mutton and porkchop → no bite, no D21 take, gauge and portions unchanged; an anonymous portion → eaten at v 4 (the smallest positive value).
- GameTest: raptor at stress 25, player A offers chicken → D497 display plays and stress rises (unchanged); A sees "Won't eat: too stressed", not WARNING_YOU; bystander B at 10 blocks gets no payload.
- GameTest: raptor at hunger 0.9 → `shakebody`, meat kept, NOT_HUNGRY; the same refusal at tick 150 → a new payload with expiry 350; at 350 NONE is sent.
- GameTest: A feeds, B feeds within 2,400 ticks → B refused, TOO_RECENT, B's trust unchanged.
- GameTest: Triceratops offered meat → `headshake`, "Won't eat this"; a stick → no clip, no outcome; Gallimimus refusal → `lookleft` or `lookright`; Sorna raptor refusal → no clip, line shown.
- GameTest: nine players refused in one tick → 8 outcomes kept; the first player's line goes to NONE when evicted.
- GameTest: animal at stress 25, a player with trust 0 at 10 blocks for 1,200 ticks → "Trust not rising: stressed"; the player moves from 16 to 17 blocks → NONE.
- GameTest, HIT (stress held at 0): player A hits the animal at tick T → A gets "Trust not rising: you hit it" with expiry T + 100, also at 20 blocks; player B at 5 blocks never gets it; a second hit at T + 60 sends a new payload with expiry T + 160; at T + 160 A's line goes to the next pick (NONE here); with stress 25 as well, A reads the HIT line, B the stress line.
- GameTest, ROAMING: the owner sets roam free near a herd → the owner reads "Roaming free, no herd near", then "Roaming free with its herd" in the tick it joins; another player reads no order line; the owner sets follow → NONE; one payload per change.
- GameTest: a player hits a Gallimimus hard in front of its herd → a mate that saw it has a row (fear 20) and no line; a second hard hit it sees → "Afraid of you: saw you hurt its herd"; a refused feed by the same player shows the refusal first; a bystander player sees no line; with the player unseen inside 24 blocks the line clears once fear falls below 25, with no other event.
- GameTest, D12 switch on: a downed raptor: every player sees "Collapsed"; a non-owner's food → PASS; the owner's raw chicken at hunger 0.5 → health rises by up to half the chicken's diet value and hunger by the rest (D26 part A), one item used, trust and familiarity unchanged, no gesture; at stress 25 → accepted the same way (step 0 skips step 2), no display or snap; standing up clears the line. The breeding line and the worst-need icon stay as ranked.
- GameTest: an adult ready to breed with a reason → both the breeding line and the reason line show.
- GameTest, new lines (D12 switch on): a tame that stands up from a collapse in a cramped pen (D25 NeedsRoom set) → every player reads "Weak after its collapse: can't run" with expiry weakUntil; healed to full → the next payload is "Needs more room"; with the D26 cue, the cued keeper reads "Hungry: needs food" over both and another player reads WEAK; the owner on roam free reads ROAMING over WEAK. One payload per change.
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
Package: F2.6 (rules, config), with F2.1 part B (the damage event of a section part, where D485 stores a decal) and F2.3 (the D92 limp selector). Serves or changes: D485, D06, D158, D523, D524, D528, D72, D430 (unchanged); D24 rule 3 (N43: mending pauses while starving).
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
| `woundPaused[3]`, `woundRemain[3]` | boolean; long ticks left at the pause | saved (D24 rule 3, N43) |
| leg speed modifier | transient attribute modifier `projectnublar:leg_wound` | rebuilt from the record |
| Snapshot `FunctionalWoundSync` | entity id, 3-bit mask, up to 3 end times (a paused slot sends `Long.MAX_VALUE`), ≤ 29 bytes | at most one per event, only when mask or ends changed; on start of tracking |

**Update.** Every event runs the same three steps: collect, rebuild, publish.
```
handle(event):                                    // events: section damage, need step, band change, hunger band, load, config reload
  before = snapshot()
  if !animal.isAdult(): clearAll()               // clearAll: strain, ends, pause, modifier; growth <= 0.75
  else:
    clearExpired(now)                             // a paused slot never expires
    if event is DAMAGE: addStrain(event)          // after expiry, so a torso hit still publishes an expiry
    if event is BAND_CHANGE: for each active s:   // a paused slot rescales woundRemain the same way
         woundEnd[s] = now + round((woundEnd[s] - now) * mendFactor[s] / newF); mendFactor[s] = newF
    if event is HUNGER_BAND (N43, D24 rule 3: fired when D24's starving(a) flips, hunger < needs.band.hunger.urgent
         × hunger maximum, no band hysteresis; hunger maximum 0 is never starving):
         becoming starving: for each active, unpaused s: woundRemain[s] = woundEnd[s] - now,
           woundPaused[s] = true                  // effects stay
         no longer starving: for each paused s: woundEnd[s] = now + woundRemain[s], woundPaused[s] = false
    // a wound made while starving starts paused at its full time (woundRemain = round(mendTicks / mendFactor))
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
- Events: section damage (D30 part B's one parent-side damage event: it carries the forwarding part's section and hit point; damage from the environment has no part and uses the source position when there is one, else the lowest leg; one accepted hit is counted once, one wound record and one strain add; in the far 4-part layout, HM:326, a ray past a missing leg misses as today); the CORE need step every 20 ticks phased by id; the contentment band change; the D24 starving(a) flip (N43); load (validate slots: end 0 or > 0, strain finite and ≥ 0, woundRemain ≥ 0; a pause whose animal is no longer starving resumes); a growth step that makes the animal an adult (nothing to clear, strain starts at 0).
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
- GameTest, N43: a leg wound with 1,000 ticks left; hunger drops to 0.2 (URGENT) → the wound stays, speed × 0.7, the end packet reads open; 3,000 ticks later fed to 0.5 → the wound ends 1,000 ticks after feeding; save and load mid-pause keep woundPaused and woundRemain; a band change while paused rescales the remainder; a leg wounded at hunger 0.2 lasts its full 2,400 ticks after feeding; a leg wound at hunger exactly 0.25 × max → not paused (D24 starving(a), no hysteresis).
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
Package: Unassigned backlog (the tablet row, BL:7266; not in Beta). Serves or changes: D493, D494; D32 part B (its `seenLooks` sits beside the known facts).
Decided (lead, 2026-12-08), built with the tablet:
- The tablet hosts the field guide, which fills in per player from watching. Still backlog; nothing in Beta.
- "Species page complete" is a fourth per-species advancement beside D493's three (first hatched, first raised to adult, first tamed). Adds to D493.
- The tablet gets an animated in-hand model. Settles D494 for the tablet. New art for the artist: an Art list row for the tablet model and its clips. The field-guide logic depends on neither, but the tablet is accepted only with the artist's approved, working animated in-hand model.
- N20: the tablet holds private notes of up to 512 characters, one per species page and one per animal in the park list, visible only to the player who wrote them, saved on edit. Adds to B1 and B2.
- Neighbour, designed with the tablet and not here: a list of all the player's park animals with mood, worst needs, wound state and place; what counts as "the player's park" is decided there.
- N20 follow-up (lead, 2026-12-09): a note of an animal that died or left the park list stays readable under "Former animals" until the player deletes it; when the list is full the oldest former-animal note goes first.

Still open: none.

**In game.** A player who watches a Triceratops herd graze, lie down at dusk and snort a warning finds those facts on its tablet page. Unseen facts show "?". Known facts are hedged at first and plain from 75 % of the page. Each player learns for themself. A new species file fills its own page with no guide code. BoD grants a starter set of facts when a player meets, kills, tames or bonds a dragon and adds learned facts on top (`Lore.java:190-217`); fact-by-fact observation is Nublar's own.

**State.**

| Field | Type and range | Lives where |
| --- | --- | --- |
| Fact id | record: kind (enum), resource id (namespaced, or none), window start and end (ticks, or none); saved and sent as separate fields, never one joined string | codec |
| Catalogue per species | fact ids built at load from species data, only for facts the species can earn; version number | server; sent at login and after each successful reload |
| Known facts | species id → insertion-ordered set of fact ids; ids outside the catalogue kept up to 32 per species and for at most 8 species no longer loaded, oldest dropped (Nublar's own) | saved on the player |
| `seenLooks` (D32 part B) | species id → insertion-ordered set of look ids | saved on the player beside known facts, same attachment and same death rule |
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

**Private notes (N20).** A text box on each species page and on each animal line of the park list. Only the writer can read it.

| Field | Type and range | Lives where |
| --- | --- | --- |
| species notes | species id → text, at most `tablet.species_note_cap` (64) entries | saved on the player (attachment, copied on death) |
| animal notes | animal UUID → (text, label, createdSeq long), at most `tablet.animal_note_cap` (256) entries. label = the animal's custom name, else its species name, at most 64 characters, written at the note's first save and refreshed on each save while the animal is in the park list | saved on the player, as above; never on the animal |
| `noteSeq` | long, the next createdSeq; only rises | saved on the player, as above |
| rate window | count and window start (game time), per player | server memory only |

```
// Client: the box sends SaveTabletNote(kind SPECIES|ANIMAL, id, text) 20 ticks after the last keystroke and on close.
// Opening a page sends RequestTabletNote(kind, id); the server answers with this player's own text, or none.
// Opening "Former animals" sends RequestFormerNotes; the server answers with this player's own former-animal
// notes as (UUID, label) pairs, at most animal_note_cap, by createdSeq: the only way a client learns them.
checks(player), for every save and request:            // any failed check drops the packet and keeps the old note
  sender = the connection's own player (no id in the packet names a player)
  rate: at most 5 saves or requests per player per 20 ticks (game time); more are dropped, one log line per minute
  player holds a tablet in either hand
onRequest(player, kind, id): checks; ANIMAL: id in the park list, or a former-animal note of this player
onSave(player, kind, id, text):                        // server
  checks
  text: at most 512 characters (code points; the codec also caps the read at 2,048 bytes); every character passes
        vanilla's chat-character test or is a line break (no §, no control characters)
  SPECIES: id is a loaded species this player has `met`;  ANIMAL: id is in this player's park list (B2's rule),
           or empty text for a former animal that has this player's note (the delete of a former-animal note;
           a former-animal note is read-only otherwise)
  empty text: delete the note
  new entry at the cap: ANIMAL drops the former-animal note with the lowest createdSeq (oldest made; an edit never
                        changes it; tie impossible, as noteSeq only rises; UUID as a last tie-break); if there is
                        none, or for SPECIES, refuse and show "Note limit reached"
  new ANIMAL entry: createdSeq = noteSeq++; label set. An edit keeps createdSeq and refreshes the label.
  store; the change is saved with the player (no packet back)
```
- A note never reaches another player: requests return only the asker's own map. Death and the animal's own data are not touched; the park list shows notes whose UUID is no longer listed under "Former animals" (no death hook, no work while the owner is offline).
- Limits: 512 characters (lead). BoD stores up to 100 pages of 1,024 characters (`NotesPad.java:29`, `78`; `SaveNotesMessage.java:13`). Caps, debounce and rate are Nublar's own; keys `tablet.species_note_cap` (int 1..256), `tablet.animal_note_cap` (int 1..2,048), `tablet.note_saves_per_second` (int 1..20, 5), each clamps.

**Tests.**
- Unit, note checks: 512 characters stored; 513 refused, old note kept; `§` or a control character refused; a line break stored; empty text deletes; a 2,049-byte packet fails to decode.
- GameTest: a species the player has not met and an animal outside its park list are refused; with no tablet in hand, refused; 6 saves in 20 ticks store 5.
- GameTest: players A and B write different notes on the same animal; each reads back only their own; B's request for A's species note returns B's own (none).
- GameTest: notes survive save, reload and the writer's death; the animal dies: its note shows under "Former animals"; at the cap a new animal note drops the oldest former-animal note, and with none to drop it is refused. The writer deletes a former-animal note (empty save) → gone; a non-empty save to a former animal → refused, note kept.
- GameTest, former notes from a fresh client (the client's caches cleared, reconnect): animal X dies and live animal Y leaves the park list → RequestFormerNotes returns exactly X and Y with their saved labels ("Rex", "Triceratops"); RequestTabletNote for each returns the text; player B's RequestFormerNotes returns only B's own; with no tablet in hand, or past the rate, the list request, the read and the delete are dropped.
- GameTest, oldest: former notes on UUIDs U1 > U2 (U1 sorts after U2) made in the order U1 then U2, U1 edited later, save and reload → at the cap a new note drops U1.
- Unit: every catalogue entry of the six species has an event that species can make (Gallimimus has `alarm`, no `warns`); a pack species with `hatch_success` 0 has no `hatch`; the `eats` facts equal the F2.4 resolved diet set of each species (today 8 for the raptor); 75 % fires the tier criterion and not completion.
- Unit: two items with the same path and different namespaces round-trip through save, catalogue sync and delta as two facts.
- GameTest: an observer 20 blocks away facing the eating animal gets `eats` and `met` once; one facing away, one behind a stone wall and one at 40 blocks get nothing; a solo T. rex gives no `group`.
- GameTest: five players arrive one by one at a formed group: five look tests, one `group` grant per player who faces it.
- GameTest: one player earns every fact of the Gallimimus catalogue end to end; progress reaches exactly 1.0, completion fires once and grants "Gallimimus page complete"; a second player's page is unaffected.
- GameTest, on a test diet tag: an item added to the tag gives an `eats` fact after reload, a removed one leaves the catalogue; a player who watches a raptor bite a diet item gains its `eats` fact.
- GameTest: reconnect with no new observation shows the same progress; a reload that reorders, removes and brings back a diet entry keeps a connected client equal to the server; a stale delta after a new catalogue is dropped; churn through 20 removed species keeps at most 8 retired species.

**Cost.** Notes: no per-tick work; one map lookup per save or request; at most (64 + 256) × 512 characters per player on disk, sent only one note at a time; a former-notes list is at most 256 × (16 bytes + 64 characters), sent only when the player opens "Former animals". Guide: 0 work in an interval with no event and no notice roll. Per event: tracking players × one set lookup, then distance, look and at most one ray per player who lacks the fact. Per notice roll: one set lookup, and the look test only for a player who lacks `met` or `group`. A test counts events, look tests, rays and grants in an active and an idle interval.

**Must exist first.** The tablet item and screen. For acceptance, the approved animated in-hand model (Art list row). The F2.0, F2.4, F2.5 and F2.6 events above. The D438 prey lists.

**Do not copy.** A per-dragon, per-tick loop over every level player with a timestamp map per pair (`DragonDiscoveryEventHandler.java:25`, `36-54`): Nublar works on events and the existing notice roll only.

### D10. Senses: sight score, hearing ranges, noise investigation
Package: F2.6 (Detection), with species keys for F2.1 and an IDLE behaviour for F2.0. Serves or changes: D162, D15, D165, D63 (served); D112 "detection + I points" and F2.7 hyper intelligence "+15 % detection" (served, kept on top of P22's product); BL F2.6 Detection "chance is 25 to 85 % by distance and activity" (the distance scale is now filled); BL F2.6 Detection last bullet and D262 "a nocturnal or cathemeral animal sees farther at night" (changed: graded darkness); BL F2.6 Detection, Sight bullet "Sneak scales range by 0.8, floor 2 blocks." (removed); BL F2.6 Sight "a cached line of sight" (changed: see-through blocks, N1); P11 (added to: the one-noise glance, N3); D29 (spit blindness, N64 follow-up: the blind term).
Decided (lead, 2026-12-08):
- P22: base visual chance = D162 activity level × sight score. The light term replaces the fixed night sight-range factor. It removes BL F2.6 Detection: "At night, one sight-range factor comes from the Nocturnal gene: a nocturnal or cathemeral animal sees farther at night, and a diurnal one sees less far." The plan's D112 (+ I points) and F2.7 hyper intelligence (+15 points) stay and are added once, with the result held to 0..100 %.
- Darkness: a cathemeral species (T. rex, Velociraptor, Dilophosaurus, D97) takes 0.4 × (1 − light ÷ 15), a diurnal species 0.8 × (1 − light ÷ 15). The Nocturnal gene shrinks this species term: +50 % halves it, +100 % removes it, linear between 0 and +100 %; a negative value adds nothing (lead, D10 answer). Changes D262 to this graded rule. Sleep and activity windows are not touched here (the FS F2.0 Nocturnal row still moves them).
- N1: an animal sees a player through blocks on a see-through list (block tag); it still cannot walk through them. Sight only: attacks, reach and paths keep vanilla's checks. The exemption is for a player target, and for D1's witness tests (P2 names D10's `sees()` for them); other sight of non-players keeps plain collider sight.
- N3: one unexplained noise makes an awake animal glance toward it with the existing head look, no path; two start the P11 walk.
- Sneaking: the D162 sneak level (25 %) stays, and so does the small-target term, which a shorter sneaking player raises by itself. The separate range factor goes: BL F2.6 Detection, Sight bullet, "Sneak scales range by 0.8, floor 2 blocks." The mods' 0.45 crouch term (`F/sense/SightSense.java:25`, `F/sense/SenseTuning.java:17`) is not taken.
- P14, P23: hearing range by sound type × the species hearing value; a moving listener hears less far, down to 40 % at a run; alarm calls are never reduced. Fills the unset hearing radius of BL F2.6 Detection "Sound".
- P11: after more than one unexplained noise from one place, a calm animal of any species walks there, looks around and returns. It never overrides fleeing, fighting, hunting or sleeping. New.
- P15: an optional species blind spot, 0 for all six species, stored and checked but not read by the live score. New species key.
- N64 follow-up (lead, 2026-12-09, D29 Q1): a Nublar animal hit by spit has a sight score of 0 while its spit Blindness lasts (600 ticks); it still hears and still gets herd alarms; a vanilla mob is unaffected. What the blind animal does about its current target: D29.
Set without a question:
- Vanilla game events reach 16 blocks at most (P14). Block (18) and fight (24) keep their base ranges; after hearing and motion, any vanilla event is cut to 16. Nublar's own events register at their greatest reach (hearing 2): voice 40, roar 128, call 128, alarm call 128.
- N1 follow-up (lead, 2026-12-09): `projectnublar:see_through` holds the electric fence wires, all vanilla fences and fence gates, iron bars, and glass panes, plain and stained (the lead added the glass panes himself).
Still open: none.
Values the F2.6 task plan must set, per species: `view_cone_degrees`, `follow_range` and `hearing` (unset in all six files). Until then: no angle penalty, sight range = the follow-range attribute the F2.6 sensor already uses, hearing 1.0.

**In game.** A keeper outside a wire fence, or behind a glass pane, is seen by the animals inside, which still cannot walk through it. A player who walks toward a Triceratops at noon in the open is noticed far off. At midnight, or in a dark cave, the same player gets much closer; a raptor in the same dark loses half as much, and an animal edited to +100 % Nocturnal loses nothing. Seen from the side, or while swimming, a player is noticed later. Breaking a block 15 blocks behind a resting raptor makes it hear; a Gallimimus that runs hears less than one that stands. One block broken behind a hedge makes nearby animals turn their heads toward it for a moment. A player who digs twice there makes one calm Gallimimus walk over, look and sniff, and walk back. If the player is there, the herd's normal startle and alarm follow.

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
| `projectnublar:see_through` | block tag | data pack; contents under Data and config keys |
| sight cache | (target id or snapshot party, pass, game tick, result) per observer, up to `sight_cache_size` entries | field on the animal, not saved |
| `behaviour.blind_spot_degrees` | double, ≥ 0 | species JSON, new, optional, 0 in all six files, not read by the score |
| `spitBlindUntil` | long game time: spit hit + 600 (written by D29 part B); 0 = none | saved on the Nublar animal (NBT `SpitBlindUntil`), so a reload keeps it beside vanilla's saved Blindness |
Nothing is synced.

**Update.**
```
// 1. Visual sample. visual(o, t): o's view of target t at the current tick -> (los, score, reason).
//    reason OK | OUT_OF_RANGE | NO_LOS | SCORE_NONPOSITIVE. Pure: no roll, no log, no memory write.
//    It does not test sleep: callers do, so a sleeping animal never sees.
blind(o) = o is a Nublar animal, now < o.spitBlindUntil and o.hasEffect(MobEffects.BLINDNESS)   // N64 follow-up
if blind(o): score = 0, SCORE_NONPOSITIVE (no ray). Blindness from another source, or after spitBlindUntil, is
//    not this term. Hearing (part 3), the glance and the herd alarm (D63) never read it. Other readers: D29.
R = sight range (follow range × existing factors: weather, aggressive mood 1.5 (D102), aggression gene
    0.85..1.15 (P24; D5 row 2, `genes.aggression.notice_range_spread`)); no sneak factor
d = eye-to-eye distance; if d > R: OUT_OF_RANGE
if not sightRay(o, t, pass) (part 1a; cached per pair, pass and tick): NO_LOS
//    t may be a snapshot (D1 part E: eye position, box width and height, in water, of a party that left the
//    level): the same formula, light read at the snapshot's block; cached under the snapshot's party.
off = angle between o's head look and t's eyes; outer = view_cone / 2, inner = outer × inner_cone_share
angle = 0 if no view cone; else 0 if off < inner; else 1 if off >= outer; else (off − inner) / (outer − inner)
        // inner = outer gives a step at outer, with no division
small = 0.3 × (1 − min(1, w × h / 1.08))                                         // w, h = target box
water = 0.35 if the target is in water
light = block-and-sky light at the target's block after night darkening (Level.getMaxLocalRawBrightness)
k     = species term (0.4 cathemeral, D97; else 0.8) × (1 − clamp(n, 0, 1)), n = o's Nocturnal gene fraction
score = 1 − d / R − angle − small − water − k × (1 − light / 15)                 // blind spot not read (P15)
reason = OK if score > 0, else SCORE_NONPOSITIVE
sees(o, t, use = NORMAL) = o awake and visual(o, t).reason == OK. D1 calls sees() (visual() plus the awake check)
for presence, lastSeen and witnesses at the tick it needs, so a sleeping animal neither sights nor witnesses; this
changes no roll timer and writes no Debug Stick line.
pass (the N1 exemption) = t is a player, any use; or use == WITNESS (D1 part E's fear and place tests, both
rays, any target). Every other non-player sight (D1 parts A, J, K, M toward animals, D18's newcomer look) is
NORMAL: plain collider sight, no exemption.

// 1a. sightRay(o, t, pass): one walk of the blocks between the eyes (vanilla BlockGetter.traverseBlocks),
//     no second ray. Per block: chunk not loaded -> blocked. Its collider shape (as vanilla's
//     LivingEntity.hasLineOfSight, ClipContext.Block.COLLIDER, no fluid) not hit by the segment -> next block
//     (a missed pane, bar, open gate or wire never counts, at any cap). Hit: pass and the block in
//     `projectnublar:see_through` -> passed += 1, passed > see_through_max_blocks -> blocked, else next block;
//     otherwise blocked. End reached -> clear. The result is kept for (t, pass, this tick); a second ask in
//     the tick reads it.
//     Attack, reach and path checks never call it: they keep vanilla's line of sight and collision.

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

// 4. Noise investigation (P11) and glance (N3). Note: on each heard event that is unexplained, meaning its source is not
//    in the animal's visible list, not its own group, parent or young, and not inside its explained place
//    or a live place of DinoGroup.handled.
if slot stale or empty or dist(pos, slot.pos) > place_radius: slot = (pos, 1, now)
else slot.count = min(cap, count + 1); slot.lastHeard = now
glance (N3), on the same note: if o is awake, its activity is IDLE and no behaviour holds LOOK_TARGET:
  g = round(40 × (1 − distance / range)); if g >= 6: LOOK_TARGET = the noise position, expiry g ticks.
  // The F2.3 head look layer turns the head; no path, no clip, no packet beyond vanilla's head rotation.
  // A higher activity, or any behaviour that sets LOOK_TARGET, replaces it at once.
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
| darkness | k × (1 − light/15); k = 0.4 cathemeral or 0.8 diurnal, × (1 − Nocturnal fraction, 0..1) | score | At night outdoors (light 4) a Triceratops loses 0.587 of its score, a raptor 0.293 | 0.8: `F/sense/SightSense.java:98-105`, `F/sense/SenseTuning.java:14-15`; grades: lead P22 and the D10 answer. FAUNA reads raw sky light (`LA/body/WorldSense.java:448`), so its term does not darken at night outdoors; Nublar uses the darkened light |
| see-through cap | 8 | tagged blocks whose collider the ray hits | A double fence line still lets sight through; a thick hedge of bars does not | Nublar's own count of blocks; FAUNA allows 8 casts, so at most 7 fence or gate blocks per ray (`LA/body/WorldSense.java:101-126`) |
| glance | round(40 × (1 − d/range)) ticks, none below 6 | ticks | A close sound gets a 2-second look, a faint one none | `LA/chassis/FaunaBase.java:1945-1956`, strength `F/sense/HearingSense.java:25-28` |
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
| `detection.dark_penalty.<diurnal,cathemeral>` | double | 0..1 | 0.8, 0.4 | clamp |
| `detection.see_through_max_blocks`, `.sight_cache_size` | int | 0..16, 4..64 | 8, 16 | clamp; 0 turns see-through off |
| `detection.glance_max_ticks`, `.glance_min_ticks` | int | 0..200, 0..200 | 40, 6 | clamp; min > max gives no glance, one log line |
| `detection.hyper_intelligence_points` | double | 0..1 | 0.15 | clamp |
| `detection.hearing_range.<eat,step,block,voice,fight,roar,long_call>` | double | 0..128 | 6, 12, 18, 20, 24, 64, 128 | clamp; base × 2 above a Nublar event's registered radius is cut to it, one log line |
| `detection.vanilla_event_max_blocks` | int | 1..16 | 16 | clamp |
| `detection.hearing_move_floor`, `.hearing_move_speed` | double | 0..1, 0.01..1 | 0.4, 0.25 | clamp |
| `detection.noise_place_radius`, `.noise_forget_ticks`, `.noise_count_cap` | double, int, int | 1..16, 20..2400, 2..20 | 4, 200, 20 | clamp |
| `detection.investigate_look_ticks`, `.investigate_cooldown_ticks`, `.explained_ticks`, `.investigate_max_ticks`, `.handled_places` | int | 20..200, 200..24000, 0..6000, 200..2400, 1..16 | 60, 1200, 600, 800, 4 | clamp; max_ticks raised to look_ticks + 100 if below, one log line |

Block tag `projectnublar:see_through` (N1 follow-up): `projectnublar:electric_fence` (the wires), `#minecraft:fences`, `#minecraft:fence_gates`, `minecraft:iron_bars`, `minecraft:glass_pane` and the 16 `minecraft:<colour>_stained_glass_pane` ids, listed one by one (no convention tag, so other mods' blocks join only through a data pack). The electric fence posts, glass blocks and stained glass blocks are off the list until the lead says otherwise.

Sound types to events (the species event tag lists them): eat = `eat`, `drink`; step = `step`, `swim`, `splash`, `hit_ground`; block = `block_place`, `block_destroy`, `fluid_place`, `fluid_pickup`; fight = `entity_damage`, `projectile_shoot`; voice = `projectnublar:voice` (speak, growl, hiss, snort); roar = `projectnublar:roar` (threaten); long call = `projectnublar:call` (gather, contact) and `projectnublar:alarm_call` (warn). The F2.5 calls are these events (BL F2.5 "Calls and alarms"). The alarm has its own event id, which vanilla keeps through delivery (`VibrationInfo`), so a listener can tell it from other calls. Nublar's events register with notification radius 40, 128, 128 and 128.

**Tests.**
- Unit, `SightScore`: a standing player at d = R/2, on axis, light 15, dry gives 0.5; in water 0.15; a crawling player (0.6 × 0.6) loses 0.2. At light 0 the darkness term for a Triceratops is 0.8 at Nocturnal 0, 0.4 at +50 %, 0 at +100 % and 0.8 at −50 %; for a Velociraptor 0.4 at 0 and 0.2 at +50 %. Score ≤ 0 gives SCORE_NONPOSITIVE.
- Unit, `SightScore` blind term (N64 follow-up): the standing player at d = R/2 above (score 0.5) gives score 0, SCORE_NONPOSITIVE, sees() false and final chance 0 for a Velociraptor with spit Blindness at hit + 599, and 0.5 again at hit + 600; the same raptor with only a potion Blindness, or with `spitBlindUntil` ahead but its Blindness cleared by command, gives 0.5. GameTest: a Gallimimus spit at t: at t + 300 it still hears a `block_destroy` 10 blocks away (noise slot set) and enters AVOID on its herd's alarm (D63); after save and load at t + 300 visual() still gives score 0 until t + 600.
- Unit, cone (120° cone: outer 60°, inner 48°): 47.9° gives 0, 54° gives 0.5, 59.9° gives 0.99, 60° gives 1. With `inner_cone_share` 1: 59.9° gives 0, 60° gives 1, no division. With no cone: 0 at 170°.
- Unit, chance: with I = 0 and no hyper intelligence, final = base at each D162 level. A raptor (I 8.05, hyper intelligence) with base 0.2 gives 0.4305; with base 0.9 gives 1.0. The same raptor with NO_LOS, OUT_OF_RANGE or SCORE_NONPOSITIVE (a dark player) gives 0. The Debug Stick line shows base and final.
- Unit, visual sample: positive geometry with a draw above final gives no notice while sees() is true. A player behind a wall gives NO_LOS and sees() false for a thermal raptor too. A sleeping observer gives sees() false. A D1 call to visual() leaves the roll due time and the Debug Stick log unchanged.
- Unit: the same player at noon and at midnight in open ground (a GameTest sets the time): a Triceratops' score drops by 0.587, a Velociraptor's by 0.293, and R is the same at both times (the old factor is gone).
- Unit: a sneaking player and a standing one at the same spot give the same R; the sneaking box (0.6 × 1.5) adds 0.05 to the small-target term.
- Unit, hearing: `block_destroy` with hearing 1, standing: heard at 16 blocks, not at 17; with hearing 0.5: heard at 9, not at 10; moving at 0.25: heard at 7, not at 8 (18 × 0.4 = 7.2). Hearing 2: `step` to 16 only, `projectnublar:voice` at 40, `projectnublar:roar` at 128. Hearing 0 hears nothing. Hearing 2.5 in a file fails the file.
- GameTest, hearing: a listener of radius 128 next to a section boundary, a `block_destroy` 20 blocks away in a visited section: not heard. A running Gallimimus at 60 blocks hears `projectnublar:alarm_call` and not `projectnublar:call` (gather). A Triceratops that hears a Gallimimus alarm call 20 blocks away gets no D63 reaction; at 6 blocks it does.
- GameTest: a sneaking player's steps 4 blocks behind a Triceratops are not heard; walking steps are.
- Unit (N1 tag): the shipped `projectnublar:see_through` resolves to exactly `projectnublar:electric_fence`, every member of `#minecraft:fences` and `#minecraft:fence_gates`, `minecraft:iron_bars`, `minecraft:glass_pane` and the 16 stained glass panes; it holds neither `projectnublar:low_security_electric_fence_post` nor `projectnublar:high_security_electric_fence_post`, and no glass block.
- GameTest (N1), each with an eye ray placed to hit the block's collider (asserted with a vanilla COLLIDER clip first): a player 6 blocks from a raptor behind an intact wire segment, a closed oak fence gate, a glass pane, a red stained glass pane, iron bars → OK; the same five with that entry removed from the tag → NO_LOS; behind a stone wall, a glass block, a red stained glass block or either post → NO_LOS. A player behind the fence inside attack reach is seen, but the raptor gets no hit and no path through. The ray reads each block once (block reads counted ≤ blocks on the segment).
- GameTest (N1, collider first): with `see_through_max_blocks` 0, an open fence gate the ray passes through without touching → OK, a closed gate it hits → NO_LOS; nine pane cells whose shapes the ray misses → OK at the default cap; a ray that hits nine tagged colliders → NO_LOS, eight → OK.
- GameTest (N1, by target): a player and a non-player newcomer side by side behind the same intact wire: sees(raptor, player) true, sees(raptor, newcomer) false (no D18 newcomer look); with use WITNESS, a hurt mate behind that wire counts as seen (D1 part E).
- GameTest (N3): one `block_destroy` 6 blocks from an idle, awake Gallimimus: LOOK_TARGET is the noise for round(40 × (1 − 6/16)) = 25 ticks, its head yaw turns toward it, and it makes no path. The same at 15 blocks: 3 ticks, below 6, no glance. A sleeping one, one in FEED and one in AVOID: LOOK_TARGET unchanged. A second break from the same place starts the walk (P11).
- Unit, `BlindSpot`: a file with b = 20° and a 120° cone loads, and its score and final chance equal those of b = 0 at 0°, 10° and 30°. A file with b > 0 and no view cone fails; b above 0.6 × inner fails.
- GameTest (P11), fixed seed: a player hidden behind a wall breaks two blocks 60 ticks apart (beyond the 40-tick listener cooldown), 10 blocks from a calm Gallimimus herd. First required: two accepted distinct events at one member, one group claim, one outbound path search, arrival within 3 blocks, a look of 60 ticks, one return path search (counted apart) and arrival within 2 blocks of the origin. Then: no other member leaves for the same noises, and a third break there inside 600 ticks moves nobody. One break alone moves nobody. A stressed animal, a sleeping one and a hungry hunter do not go.
- GameTest (P11, edges): two breaks 24 blocks away (follow range 32 in the test) give a real outward trip. Breaks inside a sealed box: the path fails, the claim is released, the cooldown is set, nobody walks. The investigator is put into REST mid-walk: the behaviour stops, the claim is released, and the cooldown is set.
- GameTest: the investigator meets the hidden player: the P3 startle and the herd alarm fire, and the herd flees (D2).
- GameTest at 100: 100 Gallimimus in one herd; 20 pairs of breaks from one place. First required: at least one completed investigation (departure and return). Then: investigators ≤ 1 at any tick; per event, range tests ≤ 100; noise slots ≤ 1 per animal; path searches = 2 per investigation. Reported apart: listeners per event, and range tests in one tick when all 100 send `projectnublar:call` on one tick.

**Cost.** Sight: one sample per awareness roll or D1 read (a few multiplications and one light read; a spit-blind observer costs one compare and one effect lookup, no ray); the line of sight comes from vanilla's per-tick sight cache, so a pair costs at most one ray per tick. Hearing: per event, vanilla visits the chunk columns and section rows that intersect a cube of the event's radius (radius 16: up to 3 × 3 columns; radius 128: up to 17 × 17 columns, each up to 17 rows) and offers the event to each listener there. Each offer is O(1) before our range test; only a heard event costs vanilla's occlusion test (up to 6 block-line rays, usually 1), and a listener with a vibration in flight drops every offer at the first check. 100 animals in one herd: one event heard by all costs 100 range tests and 100 slot updates. If each of 100 animals calls once per 1,200 ticks (F2.5 sets the real timing), that is about 0.08 calls per tick on average, but 10,000 range tests per calling cycle; a same-tick burst of 100 calls costs 10,000 range tests in one tick. See-through: the sight ray walks the same blocks as vanilla's ray, with one tag lookup per block; the cache keeps it at one ray per pair per tick, so 100 animals each sampling one player cost 100 rays, not 800. Glance: one memory write per heard noise per listener. Investigation: one claim per group, so 2 path searches per checked place, not 200.

**Do not copy.**
- FAUNA's darkness reads raw sky light, so at night in the open it adds nothing (`LA/body/WorldSense.java:448`). Here the darkened light is used, which the lead's night rule needs.
- FAUNA restarts a full ray after each fence it passes (`LA/body/WorldSense.java:101-126`), up to 8 rays per sample. Here one walk of the blocks counts the tagged ones.
- FAUNA's mystery count is a single counter for every unknown sound from anywhere (`F/know/Noises.java:47-59`). Here only noises from one place within 4 blocks add up, as P11 says.
- FAUNA forgets a checked place after 100 quiet ticks there (`F/know/Noises.java:47-64`). It scales other same-species sounds by 0.1, except call, roar and vocal (`F/sense/HearingSense.java:12-18`). Nublar uses its own group and parent relation to decide whether a noise is unexplained.

### D11. Giving, releasing and free roaming
Package: F2.6 (taming commands), with F2.5 part A (`JoinGroup`, `GroupManager`). Serves: D163, D286, D488, D493; uses D1's rows and D12's downed state; D20 (join hold), D27 (sleep point, order wheel CYCLE), D28 (fetch). Decided (lead, 2026-12-08):
- P17: an owner can give a tamed animal to a nearby player, or release it. Input: sneak and use an empty hand on the animal to arm; a plain use switches between give and release; a second sneak-use within 100 ticks confirms. Changes D496's input: owner sneak-use on the animal and plain use while armed are reserved here; the F2.6 task plan binds "go there" to a distinct block-target input.
- N7: a fifth order, "roam free": the animal lives with its herd as an untamed member would and keeps its owner; any other order can be given again (part F). Changes D496 (four orders) and the F2.5 rule "tamed animals stay out of groups" (`JoinGroup.canBeGrouped`).
- N7 follow-up (lead, 2026-12-09): yes, the same rule: being alone can stress a roaming tame and break its bond.
- N7 follow-up (lead, 2026-12-09): the young of a roaming tame are wild, as the nest rules say today.
Still open: none.

**In game.** The owner sneaks and right-clicks its tamed raptor with an empty hand. The action bar says "Give Rex to Alex? Sneak-use again to confirm · use to switch to Release". A second sneak-use within 5 s hands the raptor over: it stays where it stands, Alex sees "Sam gave you Rex", and Sam's clicks now do nothing. Release works the same way and the raptor is wild again. A plain right-click past "go there" sets "Roam free": a tamed Gallimimus walks to the nearest herd, grazes, travels and sleeps with it and flees with it, and stays Sam's; one more right-click and it follows Sam again. A roamer left with no herd near grows stressed and can go wild; chicks it has with its herd are wild.

**Assumptions.** (1) Owner plain use with an empty hand cycles the order (BL F2.6), now follow → stay → defend → go there → roam free → follow (roam free last: the four existing orders keep their places); sneak + empty hand is free on a dinosaur (sneak-click is the project's secondary action, as on generators and voltage signs). (2) Nothing existing can carry a recipient choice except the nearest player: no new item, no new screen, no new packet.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `pendingTransfer` | (owner UUID, action GIVE or RELEASE, recipient UUID or none, armTick, expiry = armTick + confirm_ticks) | server memory on the animal, not saved; cleared on confirm, expiry, owner change, collapse, unload |
| `lastTransfer` | long game time, `NEVER` (Long.MIN_VALUE) until the first transfer | saved on the animal |
| `lastOwnerUse` | (player UUID, game time) | server memory on the animal, not saved |
| owner UUID, tame flag, command, stay spot, defend and go-there targets | existing (BL F2.6); command gains ROAM_FREE (one more value of the same synced byte) | existing |

**Update.**
```
A. Interaction filter (vanilla entity interaction, server side: the server resolves the sender, checks reach
   and routes one hand per message). Only a MAIN_HAND message with an empty main hand counts; one per
   player per animal per tick (lastOwnerUse); a second message in that tick is consumed and does nothing.
   Not the owner, or the animal is downed (D12) → PASS for sneak-use (feeding and other uses unchanged).
   The owner's plain use with an empty main hand on a downed animal (D12) while the owner holds an item in the
   off hand → PASS, so the off-hand message reaches D6 step 0 (the downed feed; D18 part E does the same).
   The owner's plain use (empty main hand, not sneaking, not the downed off-hand case) reaches part C and the
   order cycle only as D27's OrderInputPayload(CYCLE), through D27's canOrder check; a vanilla MAIN_HAND
   message for that use is consumed with no change (the D27 client holds it back, so one that arrives is a
   second copy of a gesture).
B. Sneak-use by the owner:
   pending valid = owner == sender and now <= expiry
   no valid pending: arm. recipient = nearest player p != owner, same level, not spectator, alive, within
     transfer.recipient_range (8) of the owner. action = GIVE if a recipient exists, else RELEASE.
     pendingTransfer = (owner, action, recipient, now, now + confirm_ticks); action bar to owner.
   valid pending and now > armTick: confirm. Check now: sender is the owner, main hand empty, the animal
     within reach (vanilla), not downed, lastTransfer == NEVER or now - lastTransfer >= cooldown_ticks;
     GIVE: the armed recipient online, same level, not spectator, alive, within recipient_range of the
     owner. Any failure: clear pending, failure message, nothing changes. Else act (C) once, clear pending.
C. Plain use (or CYCLE) by the owner while a pending transfer is valid: switch GIVE <-> RELEASE (GIVE only if a
   recipient is found now) and update the action bar; armTick and expiry stay. No valid pending: the order
   cycle as today, except on a downed animal with an item in the owner's off hand: PASS (A), no cycle.
D. Act: one server ownership transition, in one tick.
   both: stop navigation; clear ATTACK_TARGET, defend target, go-there target, follow pause, pendingTransfer,
     D27 SleepPoint; a D28 FetchCarry is dropped at the animal's feet (D28's drop);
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
F. Roam free (N7). Set by the order cycle (plain use, owner check and one-per-tick guard as in A; a valid
   pending transfer takes plain use first, C). Entering ROAM_FREE: clear the stay spot, defend target,
   go-there target, follow pause and ATTACK_TARGET copied from the owner; stop navigation. Owner UUID and
   tame flag stay.
   Herd: JoinGroup.canBeGrouped(d) = alive, adult, species canFormGroup, and (!tame or command == ROAM_FREE).
   So it joins the nearest group of its species with room within 24 + 2 × body width, scanned every 40
   ticks while groupless, except during D20's join hold (just hand-fed by a keeper on the keeper line: no
   natural join or group founding for 200 ticks; only a D20 part F introduction places it then); with none,
   it forms a group with the nearest groupless animal of its species;
   with none, it lives groupless (short wander, as F2.0 allows groupless animals). It may lead or merge by
   dominance like any member. The stay block on HERD_TRAVEL, SOCIAL and BREED and FOLLOW do not apply: the
   activity ladder runs as for a wild animal (graze, travel, rest, flee, alarms, fights, hunts).
   Kept while roaming: owner safety (D1 part G; the owner is exempt while stress < stress_threshold),
   owner-only feeding while downed and the collapse rule (D12; stand-up keeps ROAM_FREE), give and release
   (A to D), the hunger and stress bond break (BL F2.6, N7 follow-up): the roamer's "alone" stress cause is
   the existing D271 predicate unchanged (an adult with no other adult of its species in its group; a young
   has none), as for a wild animal, so a lone adult roamer can lose its bond and a roaming juvenile cannot
   through this cause. D1 presence trust runs for every player as before.
   Breeding with its herd: the existing nest rules; its eggs and young are wild, untamed hatchlings with no
   owner (D17, N7 follow-up).
   Leaving ROAM_FREE (any other order, a GIVE, which sets STAY): GroupManager.leave(d) in the same tick (the
   existing leave path re-picks a leader), then the new order as today. RELEASE: it stays in its group as a
   wild member. Owner logout or another dimension: nothing changes; it keeps roaming and its owner. Load:
   ROAM_FREE is saved with the command; JoinGroup runs again.
   Owner's hover box (D6 reason line, owner only, priority of ORDER_PAUSED): "Roaming free with its herd"
   while in a group, else "Roaming free, no herd near". Action bar on the cycle: "{animal}: roam free".
```

**Messages (action bar, translation keys).**
| When | To | Text |
| --- | --- | --- |
| Order set to roam free | owner | "{animal}: roam free" |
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
| Herd join scan for a roamer | 24 + 2 × body width; every 40 ticks groupless, 200 as a leader | blocks, ticks | How soon a roamer finds a herd | Nublar's existing `JoinGroup` (JoinGroup.java:39, 43, 71) |
| New owner trust, old owner trust, others on release | tame threshold, 0, ≤ threshold − 1 | trust | Release alone never re-tames | Nublar's own |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `transfer.recipient_range` | double | 2..32 | 8 |
| `transfer.confirm_ticks` | int | 20..400 | 100 |
| `transfer.cooldown_ticks` | int | 0..24,000 | 1,200 |

**Tests.** The owner's plain use is sent as D27's OrderInputPayload(CYCLE) (part A).
- GameTest: owner A sneak-uses its tame raptor with player B at 5 blocks → armed GIVE to B; a second sneak-use 10 ticks later → owner B, tame, command STAY at the block, navigation stopped, targets cleared, B's D1 trust at the threshold with trustStamp now, A's row trust 0 with fear and familiarity unchanged; both messages sent; no D493 grant to B.
- GameTest: two MAIN_HAND sneak-use messages in the arming tick → armed only; an OFF_HAND message → nothing.
- GameTest: arm at 0, plain use at 99 (switch to RELEASE), sneak-use at 101 → nothing transferred, it arms anew.
- GameTest, stale: B walks to 9 blocks before the confirm → "too far", owner unchanged, pending cleared.
- GameTest, replay: after the gift, A's sneak-use, plain use and command packet do nothing; the animal never targets B and no longer copies A's attacker in defend mode.
- GameTest, other dimension: B in the Nether at the same coordinates → not armed as recipient (RELEASE offered); B leaves for the Nether between arm and confirm → "left", owner unchanged. A spectator at 3 blocks is never the recipient.
- GameTest, cooldown: B gives the animal back to A within 1,200 ticks → "Wait before passing…"; after 1,200 ticks it works. A new world at game time 100 can transfer (lastTransfer NEVER).
- GameTest, D12 switch on: a downed raptor → sneak-use does not arm; a pending transfer is cleared at the collapse; the owner's plain use with an empty main hand and cooked beef in the off hand → PASS, the off-hand message feeds it (D6 step 0), the order unchanged.
- GameTest, release then re-tame: A gives to B, B releases → wild, tame flag off, command, stay spot and targets cleared, B's trust 0; player C at the threshold cap before the release is now at threshold − 1; save and reload → still wild; C's next calm minute (+1) tames it to C and grants C "first tamed"; player D who already holds it is granted nothing on taming another; B got no grant from the gift.
- GameTest: plain use with nothing armed cycles follow → stay → defend → go there → roam free → follow; a sneak-use with nothing armed arms a transfer and leaves the order; with a transfer armed, plain use switches give and release and leaves the order; setting a go-there destination with the F2.6 block-target input arms no transfer. A non-owner's plain use changes nothing.
- GameTest, roam: a tamed Gallimimus on stay, with a defend target and a go-there target, set to roam free → stay spot and both targets cleared, owner and tame flag kept; a wild herd of 5 at 20 blocks → it (not in a D20 join hold) is a member within 40 ticks (+ phase), travels on the herd's next journey, flees with it on an alarm, rests with it at night.
- GameTest, roam alone: no herd within range → groupless, short wander, owner kept; a second roaming tame of its species comes near → the two form a group. A herd at group_max → not joined.
- GameTest, roam bond (hunger, thirst and other stress causes held off by the fixture): a lone adult roaming Gallimimus with no herd in range gains the "alone" stress cause each stress step as a wild one does; held there until stress reaches the BL F2.6 bond-break line → owner cleared, tame flag off. A roaming pair (two adults in one group) gets no alone cause. A tame juvenile (growth 0.4) set to roam free, alone → no alone cause, stress unchanged over 10 steps, owner kept.
- GameTest, roam join hold (D20): the owner (keeper line) hand-feeds its groupless roaming Gallimimus at tick 0 with a herd with room 20 blocks off → no group at tick 199; the owner feeds a member of that herd at tick 100 → it joins by introduction; with no second feed it joins at its first scan from tick 200. An unfed roamer joins within 40 ticks (+ phase).
- GameTest (D27, D28): GIVE and RELEASE each clear SleepPoint and drop a carried fetch item at the animal's feet once; an OrderInputPayload(CYCLE) from the owner cycles the order as a plain use, switches give and release while a transfer is armed, and two in one tick count once; a vanilla MAIN_HAND plain use by the owner (empty hand, not sneaking, not downed with off-hand food) is consumed: order and pending transfer unchanged.
- GameTest, roam young: a roaming tame breeds with a wild herd mate → its eggs hatch untamed, with no owner and command none.
- GameTest, leave: a roaming leader of a herd of 6 set to follow → out of the group in the same tick, the herd has a new leader, it follows the owner. GIVE from roam → STAY at its block, out of the group; RELEASE from roam → wild, still a member.
- GameTest, owner rules while roaming: the owner walks into its personal space unwarned, a stranger is warned; D12 switch on: downed while roaming, the owner's food is eaten, a stranger's is not; it stands up roaming and back in its group.
- GameTest, logout: the owner logs out for 24,000 ticks → still a member, owner UUID unchanged; after login, one plain use → follow. `/projectnublar debug roundtrip` keeps ROAM_FREE and it rejoins its herd.
- GameTest: `/projectnublar debug roundtrip` after a gift keeps the new owner and lastTransfer; a pending transfer is not saved.

**Cost.** Event only: one nearest-player search over the level's player list on arm, one re-check on confirm. Roam free: a roaming tame costs what a wild member costs (one JoinGroup scan per 40 ticks while groupless, per 200 as a leader, none as a follower), so 100 roaming tames add nothing a wild herd of 100 does not. No packet beyond the existing owner, tame and command sync.

**Do not copy.**
- The mod's free order only scores the command drive at zero (CommandDrive.java:24-25, Order.java:3-6): here roam free also re-opens herd membership through the existing `JoinGroup`, and leaving it removes the animal from its group in the same tick.
- The mod sends a dragon id for release and dragon and recipient ids for give, and checks ownership and the 12-block and 20-block ranges in separate places (GiveDragonMessage.java:18-29, 32-41; ReleaseDragonMessage.java:14-32, 42-46): here the animal and owner come from a server-validated vanilla interaction, the recipient is chosen on the server, and the one-use-per-tick guard covers repeated interaction messages.

### D12. Collapse and recovery for a tamed animal
Package: F2.6 (taming, server switches). Serves or changes: D104, D523, D496, D467, D156 and F3.3 live bait keep their rules, as stated below; D24 rule 3 (regen gate while down), D26 part A (the owner's meal heals), D28 part C (weak after stand-up).
Decided (lead, 2026-12-08), P18: a server switch, off by default, makes a tamed animal collapse and recover instead of dying. Extends D29 with an off-by-default tamed-collapse switch. An eligible collapse pre-empts a D535 killing hit. Actual deaths still use D535. D524 is written only through the normal end of a real fight. With the switch off nothing below runs.

**In game.** With the switch on, a tamed Velociraptor that takes a killing bite falls and stays down. Nothing it fights or hunts goes on attacking it, and it drops nothing. After about two minutes it stands up weak and goes back to its owner's order. Within one in-game day after that, a killing blow kills it as today. Hunger, thirst, lava, falls and its owner can still kill it.

**The one outcome of a lethal hit.** The decision sits in the animal's own `die(source)`. Vanilla 26.2 calls it only after armour and absorption (`actuallyHurt`) and after a failed totem check, with health at or below 0 (`LivingEntity.hurtServer:1242-1249`). There, before any kill credit, XP, loot, carcass or swallow, it decides once. Vanilla plays the death sound just before `die` (line 1245), so `getDeathSound()` returns the hurt sound when the hit in progress (stored by the animal's `hurtServer` override for that call) will collapse it.
```
die(source):
  if downed: realDeath(source); return                     // a hit that may still kill a downed animal (below)
  if switch && tamed && !liveBait && now >= collapseCooldownUntil && qualifies(source):
    collapse(source); return                               // no super.die: no credit, XP, loot, carcass, swallow
  realDeath(source)                                         // vanilla death, then D535 or carcass as decided
                                                            // (D19's mate-death marks run on this path only)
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
| `weakUntil` | long game time, D28's field; written by standUp() | saved (NBT `WeakUntil`, D28) |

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
           weakUntil = now + `taming.collapse_weak_ticks` (24,000) when the animal is still tame, the switch is on
             and health < max; else weakUntil = 0 (D28 part C, N59)
// Load with downUntil != 0 and now < downUntil: enterDowned() again (lock, pose, flag), same deadline.
// Load after downUntil: standUp() once on the first step; the cooldown still ends at the saved collapseCooldownUntil.
// Bond lost while down (BL F2.6 hunger or stress break): it stays down to downUntil, then stands up untamed.
```
- No death benefit from a collapse: no carcass (D156), meat, loot, kill credit, kill statistic, kill advancement or live-bait relief. A later real death gives them once, by its own rule.
- Needs while down run at the normal rate (game time; D467 when unloaded). Natural regen continues behind the D24 rule 3 gate (none while hunger is below 25 %, N43). The owner may hand-feed it (the existing act; hunger and the N47 heal, D26 part A; no trust). Need damage can kill it (D104).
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
- GameTest: 2,400 ticks (+ ≤ 20) after the collapse it stands with exactly 15 % of max health and weakUntil = stand-up time + 24,000; stood up untamed (bond lost while down) or at full health → weakUntil 0; with regen on and 40 % reached while down, it stands at 40 %; with regen on and hunger held at 0.2, health stays 1 while down and it stands at 15 %. The owner's cooked beef while down raises health by up to half its value (D26), trust unchanged.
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
Package: F2.6 (rule 1), F1.5 with F1.9 and F2.2 (rule 2), F4.1 with F1.12 (rule 3). Each rule stands alone. Serves also: D31 (rule 2's lightness window and distinct-colour check, N68 to N70).
Decided (lead, 2026-12-08):
- P12 (rule 1): after a full 600-tick spit blindness, no new spit blindness for 1,200 ticks; after an early wash, for twice the time the player was blind. Adds to D499.
- P12 follow-up (rule 1): milk ends spit blindness like a wash (no new spit blindness for twice the time blind); death clears both the blindness and the rest period. Adds to D499.
- P16 (rule 2): a new lab clone's unset colour layers may draw from the body's colour family. Changes the independent palette draw (BL F1.5).
- P19 (rule 3): one paleontologist visits each player once after that player's first fossil and sells the existing digsite maps. The visitor's offers are maps only, an exception to the D215 trade table; the D210 rule (no map without a site in range) stays.

#### 1. Spit blindness immunity (P12)
**In game.** Two Dilophosaurus cannot keep a player blind. After a full spit blindness, spit cannot blind the player for one minute; after an early wash in water or a bucket of milk, for twice the time they were blind. A player who dies and respawns can be blinded again at once. Damage, nausea, poison and the bite on a blind target stay as they are.

| State (saved on the player, data attachment not copied on death, so death clears it) | Type |
| --- | --- |
| `spitStart`, `spitEnd` (the spit contribution; 0 = none) | long, game time |
| `immuneUntil` | long, game time |

```
// Spit impact (F2.6 path, unchanged): damage from the projectile's launch snapshot (D7 head-wound factor);
// nausea and poison each by their own D499 switch and gene gate. Only new blindness is gated here:
if blindness switch (D499) && now >= immuneUntil && spitEnd == 0:
  add Blindness 600; spitStart = now; spitEnd = now + 600
// Spit ends (player tick, only while spitEnd != 0; also on a wash and on login):
full run (now >= spitEnd, never removed early): immuneUntil = spitEnd + fullImmuneTicks; spitStart = spitEnd = 0
early end at w: the D499 wash, or no Blindness left before spitEnd (milk removes every effect; also /effect clear):
  immuneUntil = w + 2 * (w − spitStart); spitStart = spitEnd = 0
  a wash removes only the spit's part: if the live Blindness instance ends at spitEnd, remove it and re-add the
  shorter hidden Blindness it carries, with its remaining time; if it ends later (another source), leave it
// Login: effects do not tick while offline, so shift both times by the offline gap: spitStart += gap; spitEnd += gap.
// Death: vanilla removes the effects; the new player starts with spitStart = spitEnd = immuneUntil = 0.
```
- A second spit during spit blindness neither refreshes nor lengthens it (`spitEnd != 0`). Blindness from other sources neither sets nor needs immunity.
- The follow-up bite (BL:5633) reads actual Blindness from any source: an immune player who is not blind gets no bite; one blinded by a potion still does. The 40-tick spit cooldown is unchanged.

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Blindness | 600 | ticks | D499 |
| Immunity after a full run | 1,200 | ticks | P12 (lead). BoD blocks re-application until application + 2 × duration, only 600 ticks after a full run (`Paralysis.java:37-43`, `70-72`) |
| Immunity after an early end (wash or milk) | 2 × time blind | ticks | P12 and its follow-up |

Key: `effects_on_player.spit_blind_immunity_ticks` (server, int 0..24,000, default 1,200, clamps). Tests:
- GameTest: spitter A hits at t; B hits at t + 100: blindness still ends at t + 600; a hit at t + 1,799 (player 7 blocks away) deals 4 damage and nausea, no blindness, no bite; a hit at t + 1,800 blinds.
- GameTest: a hit at t, water at t + 200: blindness gone; a hit at t + 599 does not blind; at t + 600 it does.
- GameTest: a hit at t, milk at t + 300: blindness gone; a hit at t + 899 does not blind; at t + 900 it does.
- GameTest: a hit at t, the player dies at t + 100 and respawns; a hit right after respawn blinds (and in a second run, a death at t + 700, inside the full-run window, gives the same result).
- GameTest: a player with a 900-tick potion Blindness is spit at and washed at t + 200: the potion's Blindness stays; and an immune, potion-blind player gets the bite, an immune sighted player 7 blocks away does not.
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
    candidates = its palettes whose hue range meets the circular band anchorHue ± span, and whose lightness range
                 meets the anchor's L ± `colors.lightness_step` (N70), with their own weights
    if none: roll as today
    else: pick by weight; hue uniform in (palette hue range ∩ band) on the circle; S in range, L in (palette range ∩
          that window) (neon guard); the first of up to `colors.max_draws` draws that passes D31 Rule 1 (drawn tints,
          after the donor shift); none passes: the unit fails and D31 Update A2 solves
  else: roll as today
// Donor palette shifts: once, written with the colour; D31's checks read the shifted colour; edits are never shifted. Skin set (D180), horn set and horn colour (D290) are choice genes: untouched.
// Families other than `body`, links and hidden colours: D31.
```

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Family chance | 0.5 | per unset layer | Nublar's own. BoD links a layer to its anchor at SAME 50, SIMILAR 35, NONE 15 (`deadly_nadder.json` `linkage.rules.body.mode_weights`; `GeneticsSpawner.java:292-325`) |
| Family hue span | 30 | degrees each side | Nublar's own |

Keys (common TOML): `colors.family_chance` (double 0..1, 0.5), `colors.family_hue_span` (int 0..180, 30); both clamp. Tests:
- Unit, fixed seeds: an edited body at hue 359° keeps it; a pattern palette at hue 0 to 3° is eligible and is drawn in at least one of 100 rolls at chance 1; a palette at 180° never is; with chance 1 every drawn hue lies within 359° ± 30° on the circle and every family-drawn L within the body's L ± 4; a hue-eligible palette whose lightness range lies 6 points above the body's L is never a candidate; every family draw is ≥ ΔE00 5 from each colour set before it (D31's unit cases).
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

**Cost.** Rule 1: three longs per player; one compare per tick only while a spit blindness runs; otherwise work only on a spit hit, a wash or login. Rule 2: one overlap test per loaded palette of each eligible layer, once per lab hatch. Rule 3: per due player ≤ `sites_per_attempt` (default 8) heightmap reads per 200 ticks; each live visitor one check per 100 ticks until removal; 0 once DONE and departed.

**Do not copy.**
- Rule 3: BoD tries up to ten sites on the iron milestone, and only a success stamps the spawn time; after a failure the player becomes eligible at the next Overworld check where 24,000 ticks have passed since that stamp, at first zero (`DrifterSpawnHandler.java:54-67`, `74-105`). Nublar retries every 200 ticks.
- Rule 1: BoD's window starts at application (`Paralysis.java:43`, `70-72`): Nublar measures from the actual end, by how the blindness ended.

### D14. Body mass, weight classes and knockback
Package: M0.B00 (class file, codec, listener, species `body` block), F2.1 (mass and knockback). Serves: D532 (later readers), D15, D16, D17 (size and profile only through this design's accessors), D30 (part C: variant profile and size). Decided (lead, 2026-12-08):
- N13: each species has an adult mass, scaled with growth; a hit moves a light animal more than a heavy one; carrying capacity and load slowing use the mass later. New species value; D532 later.
- N30: one shared file defines weight classes; a species names its class and may override single values. Changes the per-species movement values of M0.B00 and F2.5: the D525 rest-to-full-speed time ("a new species data value holds the time", BL F2.5) and the D382 wade share (BL F2.1 "Start share: 0.55") become class values with species overrides. Walk, run and switch speeds (D292), `stats.speed`, step height (BL F2.5 formula from height), `attack_reach` and `fence_break` (D536) stay per species.
- N13 follow-up (lead, 2026-12-09): "Scale to the model". The classes stay as proposed; each species' adult mass is the franchise mass × (in-game model height ÷ source height)³: Tyrannosaurus 3,820 kg, Velociraptor 425 kg, Triceratops 6,940 kg, Gallimimus 600 kg, Brachiosaurus 56,400 kg; Dilophosaurus keeps 400 kg, confirmed by the lead: its figure is already a real-animal mass, so it is not scaled (table in Formulas).
- N13 follow-up (lead, 2026-12-09): "Explosions too": mass also resists the push of an explosion, with the same resistance value as for hits, server side.
- N13 follow-up (lead, 2026-12-09): knockback curve: the capped log curve with maximum resistance 1.0; adults of 3,162 kg or more (T. rex, Triceratops, Brachiosaurus) are fully immovable.
Still open: none.

**In game.** A keeper's sword hit pushes a Velociraptor hatchling back as far as a vanilla mob, a grown raptor about a third as far, and a grown Triceratops does not move. A TNT or creeper blast, or a wind charge, pushes each animal by the same share as a hit. As a young animal grows, each hit or blast moves it less. A young animal also gets up to speed faster than its adult (D525). Nothing else changes: speeds, damage and health are as decided.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `WeightClassSheet` | map class name → `WeightClass` (4 values) | server memory: the installed sheet (last good kept) and the built-in sheet read once from the jar; not synced |
| `BodyProfile` per species and per skin variant (D30 part C) | adult mass kg, acceleration ticks, wade share, waterline (adult values) | in `SpeciesData` and its `variants[i].profile` (resolved at load), not synced |
| physical height | double blocks (part C) | entity field, set on the first server tick and on each growth step, not saved (the first tick after a load recomputes it) |
| size ratio | double, 1.0 for a neutral adult; physical height ÷ species base height | entity field, set with the physical height, not saved |
| current mass | double kg | derived on each growth step, not stored |
| knockback resistance | vanilla `KNOCKBACK_RESISTANCE` and `EXPLOSION_KNOCKBACK_RESISTANCE` base values, one value, 0..1 | entity attributes (both in `LivingEntity.createLivingAttributes`, which `Dinosaur.createAttributes` builds on); vanilla saves them; recomputed, never trusted from save |
| last applied generations | species reload generation and config generation (D5), two ints | entity fields, not saved (a load recomputes) |
Records: `WeightClass(double adultMassKg, int accelerationTicks, double wadeShare, double waterline)` and `BodyProfile` (same four fields, resolved). Pure rules in final utility class `BodyMass`: `heightBlocks`, `sizeRatio`, `profile`, `currentKg`, `knockbackResistance`, `accelerationTicks`, `brakingTicks`. Every other design reads size and body values only through `heightBlocks(animal)`, `sizeRatio(animal)` and `profile(animal)`, never through the `scale` attribute, `getScale()`, a box or `SpeciesData` directly. No sync of our own: knockback is server motion, the client gets the velocity packet, and no client reader of these values exists in Beta (vanilla marks `EXPLOSION_KNOCKBACK_RESISTANCE` syncable, so its own attribute update goes out when the value changes; see Cost). The join projection is unchanged: the plan names size, name, variants (BL 562); the built `SpeciesRegistry.syncPayload` sends id, base height, fossil period and the breeding switch (`SpeciesRegistry.java:276-290`); both keep every field they send today and get no body value.

**Update.**
```
A. Load (M0.B00, on every data load and /reload). WeightClassReloadListener reads the one resource
   projectnublar:body/weight_classes.json (the raw resource id, read with ResourceManager.getResource, so the
   top data pack's copy replaces the file whole). It is ordered before SpeciesReloadListener with the same
   platform ordering that puts fossil sets first. On the first load it also reads the jar's copy once and keeps
   it as the built-in sheet.
   decode: root keys "classes" (required) and "_"-notes; any other key fails the sheet; inside a class every
   key of WeightClass is required, "_" notes skipped, any other key fails. Values checked (Data keys).
   ok      → install, log "Loaded <n> weight classes".
   failed  → keep the last good sheet, log one error naming the file and the messages.
             No last good sheet (first load) → install the built-in sheet; if that fails too, throw
             IllegalStateException (a shipped-file bug, caught by ShippedSpeciesFilesTest before release).
B. Species resolve (inside SpeciesReloadListener.decodeAll, per file), against the sheet A installed in this same
   reload. Animals read only the BodyProfile inside SpeciesData, which SpeciesRegistry.replace publishes in one
   assignment, so no animal mixes a new sheet with old profiles.
   Block "body" is optional (like `movement` and `look`); inside it "weight_class" is required, with optional
   overrides "adult_mass_kg", "acceleration_ticks", "wade_share", "waterline", same ranges.
   block present, class in the installed sheet → BodyProfile = class values, each replaced by its override.
   block present, class not in the installed sheet → the file is broken → D436: the built-in species file;
             log names the file and the class.
   block absent (a pack file written before this block) → every other value of the file stays; the body block of
             the built-in species file is used, one info line. No built-in file (a pack's own species) →
             BodyProfile.FALLBACK, one warning.
   A body block taken from a built-in species file (D436 or block absent) looks its class up in the installed
   sheet, else in the built-in sheet, so a pack sheet that drops a class never leaves a shipped species without
   a profile (ShippedSpeciesFilesTest: every shipped species names a class of the built-in sheet).
   SpeciesData.FALLBACK (no file) gets BodyProfile.FALLBACK: 400 kg, 8 ticks, 0.55, 0.5.
   Per skin variant (D30 part C): the variant's `overrides.body` values (acceleration_ticks, wade_share,
   waterline) replace the species' resolved ones; `weight_class` and `adult_mass_kg` are not overridable (mass
   follows size through the cube). A broken override leaves the variant at the species profile (D30).
   BodyMass.profile(animal) = the profile of the animal's skin set (F2.2 `SkinVariant`), else the species'.
C. Size ratio, mass and knockback (F2.1, the growth-step hook: size change > 0.01 blocks or a new stat, BL F2.1;
   and in the 8-tick growth pass when SpeciesRegistry's reload generation or the config generation (D5) differs
   from the animal's last applied pair; on load the pair is unset, so the first pass recomputes).
   adultHeight  = the skin set's D30 profile base × the saved F1.5 `SizeRollFactor` (D30 part C), with later
                  size edits, then clamped by F2.1 to that
                  profile's height_range_min..height_range_max (card range, T. rex 3.78..6) as the last step, so
                  no roll or edit leaves the range.
   heightBlocks = adultHeight × the D155 growth curve share (0.08 at hatch, 1.0 grown): F2.1's physical height,
                  the value whose > 0.01 block change fires the growth step.
   sizeRatio    = heightBlocks ÷ the species' own base_height_blocks (never a variant's, D30).
                  Never read from the `scale` attribute, getScale(), the render offset (adultScaleOffset,
                  Velociraptor 0.6, `VelociraptorEntity.java:11`) or a box height (Gallimimus: movement box 2.6
                  high, base 3.3, BL 3603-3605), so it is the same with SCALE_MODE on or off (off keeps `scale` at
                  1.0 while the animal grows, `Dinosaur.java:524-529`). A neutral adult has sizeRatio 1.0.
   massKg    = adultMassKg × sizeRatio³
   resist    = max_resistance × clamp(log10(massKg ÷ m0) ÷ log10(m1 ÷ m0), 0, 1)
   set the KNOCKBACK_RESISTANCE and EXPLOSION_KNOCKBACK_RESISTANCE base values to resist (server only) when
   they differ. Hits: vanilla LivingEntity.knockback multiplies the push by (1 − resist). Explosions: vanilla
   ServerExplosion.hurtEntities pushes each entity by (1 − dist) × exposure × knockback multiplier
   × (1 − EXPLOSION_KNOCKBACK_RESISTANCE) and calls entity.push; explosion damage types are in the
   DamageTypeTags.NO_KNOCKBACK tag, so a blast never also runs the hit knockback. Wind charges go through the
   same method. No mixin and no event for the animal itself: the attribute is the vanilla hook. Fence shock
   keeps its own velocity rule (F3.1).
   Sections (once F2.1 part B parts exist; its "explosions find parts" typed-query hook, both loaders): the
   query a blast runs keeps, per animal, only the one section nearest the blast centre and drops the main box
   and the other sections, so a blast meets each animal once, also one that reaches only its tail. Vanilla
   measures distance, eye direction and exposure on that section; damage goes to the parent as F2.1 sets.
   A section is not living, so vanilla reads resistance 0 for it (ServerExplosion.java:182-200); its
   push(Vec3), which in 26.2 only ServerExplosion.hurtEntities calls, forwards impulse × (1 − the parent's
   EXPLOSION_KNOCKBACK_RESISTANCE) to the parent: one mass-scaled impulse per animal per blast.
D. Acceleration for the current size (D525 "a young animal uses the time for its own size"):
   BodyMass.accelerationTicks(animal) = max(2, round(profile(animal).accelerationTicks × sizeRatio))
   BodyMass.brakingTicks(animal)      = max(2, round(accelerationTicks(animal) × 2 ÷ 3))
   Every speed ramp calls these two, never the profile value: the D525 ground ramp, D15's swim ramp, D16's reverse.
   The Triceratops charge, Velociraptor pounce and a startle keep their own timing (D525). Minimum 2: no animal
   starts or stops in one tick (D525).
E. Later readers (D532, no behaviour now): BodyMass.currentKg(animal) and profile.adultMassKg(). D532's design
   decides any capacity or load factor and where it is stored.
```
Why the cube: the body scales the same in all three axes (F2.1 scales model and box from one height), so its volume, and its mass at one density, goes with the cube of the height ratio. The mod does the same: class mass × size³, size = box height ÷ type height (`GripRules.java:50-57`). A hatchling at 0.08 height has 0.000512 of the adult mass.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Resistance curve | (log10 m − 1) ÷ log10(316.2), clamped 0..1 | | 10 kg moves fully, 100 kg 60 %, 1,000 kg 20 %, ≥ 3,162 kg not at all; the same share for a hit and a blast | `FaunaStatSheet.java:136-138`: (log10 m − 1) ÷ 2.5 (the mod feeds class mass, not grown mass) |
| m0, m1, max resistance | 10, 3,162, 1.0 | kg, kg, share | Ends of the curve | same line: zero at 10, full at 10^3.5; m1 rounded to 3,162 (Nublar's own) |
| Mass growth law | adult × sizeRatio³ | | Young are much lighter | `GripRules.java:50-57` |
| Class masses light, medium, heavy, titanic | 150, 900, 2,400, 8,000 | kg | Default for a species with no override | the mod's masses have no unit (`bod/data/bookofdragons/fauna/physics.json:215-218`: light 60, medium 900, heavy 2,400, titanic 8,000); reading them as kg is Nublar's calibration; light 60 not taken, 150 Nublar's own |
| Class acceleration ticks (adult) | light 6, medium 8, heavy 20, titanic 30 | ticks | D525's adult start values | D525 |
| Acceleration at current size | max(2, round(adult ticks × sizeRatio)); braking 2/3 of it | ticks | A Velociraptor hatchling (0.08) starts in 2 ticks, a half-grown T. rex in 10 | Nublar's own start for D525's young rule, a playtest proposal like D525 |
| Class wade share, waterline | 0.55, 0.5 for every class | share of body height | D382, N14 starts | D382; N14 (the mod's float line: 0.40 to 0.65 over its five classes, 0.45 to 0.65 over the four that match ours, `physics.json:214-218`, not taken) |

Species values (N13 follow-up; resistance from the curve). Adult mass = franchise mass × (model height ÷ source height)³, rounded; model height = `base_height_blocks` of the species file; source height = the height the same source gives with that mass (game 2, `codebase-analysis.md:2776-2781`). Hatchling = adult × 0.08³.
| Species | Class | Adult mass kg | Hatchling mass kg | Arithmetic |
| --- | --- | --- | --- | --- |
| Tyrannosaurus | heavy | 3,820 | 1.96 | 8,400 × (4.0 ÷ 5.2)³ = 8,400 × 0.4552 = 3,823 → 3,820 (`tyrannosaurus_rex.json:37`) |
| Velociraptor | light | 425 | 0.22 | 226 × (2.1 ÷ 1.7)³ = 226 × 1.8850 = 426 → 425 (`velociraptor.json:35`) |
| Dilophosaurus | medium | 400 (not scaled; the lead confirmed 400 kg, 2026-12-09) | 0.20 | Not computable from the cited data, so not scaled. The mass is the lead's real-data 400 kg (largest specimen, about 7 m long, `codebase-analysis.md:2827-2831`), and no height is given for that animal: the data has hip heights only (1.50 to 1.75 m for the species, 1.36 m for the 283 kg first specimen), while 3.01 blocks (`dilophosaurus.json:35`) is the full box height. The lead confirmed on 2026-12-09 that it stays at 400 kg |
| Triceratops | heavy | 6,940 | 3.6 | 12,000 × (3.0 ÷ 3.6)³ = 12,000 × 0.5787 = 6,944 → 6,940 (`triceratops.json:35`) |
| Brachiosaurus | titanic | 56,400 | 28.9 | 56,000 × (12.43 ÷ 12.4)³ = 56,000 × 1.0073 = 56,407 → 56,400 (`brachiosaurus.json:35`) |
| Gallimimus | light | 600 | 0.31 | 450 × (3.3 ÷ 3.0)³ = 450 × 1.331 = 599 → 600 (`gallimimus.json:35`) |
Source: `docs/codebase-analysis.md:2757-2839`. D154's growth days stay as decided; its rule used the unscaled game-2 masses (`codebase-analysis.md:2852-2856`). Adult resistance: Velociraptor 0.65, Dilophosaurus 0.64, Gallimimus 0.71, the other three 1.0 (T. rex 3,820 ≥ 3,162). Every hatchling 0 except Brachiosaurus 0.18; at infant size (0.32) T. rex 0.44, Triceratops 0.54, Brachiosaurus 0.91, Velociraptor 0.06, Dilophosaurus 0.05, Gallimimus 0.12.

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| class name (key of `classes`) | string | `[a-z0-9_]{1,32}` | | ≥ 1 class; else the sheet fails |
| `adult_mass_kg` (class; species override) | number | 0.1..200,000 | per class | finite, in range, else the file fails |
| `acceleration_ticks` (class; override) | whole number | 1..200 | per class | in range |
| `wade_share`, `waterline` (class; override) | number | 0.2..1.0, 0.2..0.9 | 0.55, 0.5 | in range |
| `body` (species block) | object | | the built-in file's block | optional; absent → the built-in species file's block, other values of the file kept; no built-in file → `BodyProfile.FALLBACK`, one warning |
| `body.weight_class` (species) | string | a class in the installed sheet | | required inside `body`; unknown → D436 built-in file |
| TOML common `body.knockback_mass_zero_kg`, `.knockback_mass_full_kg` | double | 0.1..10,000, 1..1,000,000 | 10, 3,162 | full > zero, else both default, one warning |
| TOML common `body.knockback_max_resistance` | double | 0..1 | 1.0 | clamp |
Species-data reference: add the `body` block, its keys and the class file section; remove the planned D525 per-species time key.

**Tests.**
- Unit `WeightClassSheetCodecTest`: the shipped file decodes; an unknown class key fails naming its path; a `_basis` note passes; `wade_share` 1.5 fails; no classes fails.
- Unit `WeightClassReloadTest`: a good sheet, then a broken one → the first stays installed and one error is logged; first load broken → the built-in sheet; a test pack that replaces the single resource `projectnublar:body/weight_classes.json` with one holding only `light` → installed, and `heavy` is no longer in the installed sheet.
- Unit `SpeciesDataCodecTest` (decodeAll with a sheet and a built-in sheet): an override replaces only its value; a pack species naming `huge` → the built-in species file is used (D436) and the log names the class; with the `light`-only sheet, the shipped Triceratops file → D436, and its built-in block resolves `heavy` from the built-in sheet (adult mass 6,940, acceleration 20); a pack Velociraptor file with no `body` and `max_health` 99 → `max_health` 99 kept and the built-in body profile, one info line; a pack-only species with no `body` → `BodyProfile.FALLBACK` and one warning.
- Unit `BodyMassTest`: sizeRatio 0.5 → mass ÷ 8; resistance at 10, 100, 1,000, 3,162, 0 kg = 0, 0.400006, 0.800012, 1.0, 0 (tolerance 1e-6); zero ≥ full in config → defaults; `accelerationTicks` for adult ticks 20 at sizeRatio 1.0, 0.5, 0.08 = 20, 10, 2, and `brakingTicks` = 13, 7, 2; sizeRatio from a neutral adult Gallimimus (movement box 2.6, base 3.3) = 1.0 and mass 600; with a size gene of +10 % = 1.1 and mass 600 × 1.331. T. rex range ends: the lowest roll with a −30 % size edit → adultHeight clamped to 3.78, sizeRatio 0.945, mass 3,224 (± 1), resistance 1.0 (≥ 3,162) and ≥ D17's 2,400 line; the highest roll with +30 % → 6.0, sizeRatio 1.5, mass 12,893 (± 1). A T. rex skin variant with base_height_blocks 4.4 at its base → sizeRatio 1.1 (÷ 4.0, not 4.4), mass 5,084 (± 1); `profile` returns that variant's `acceleration_ticks` override, and the species value for a plain animal.
- Unit `ShippedSpeciesFilesTest`: every shipped species names a class of the shipped sheet.
- GameTest (fixtures: flat stone floor, mobs at rest with zero start velocity, every attribute at its default except the knockback base; the hit is the same `LivingEntity.knockback(0.4, 1, 0, source, damage, false)` call; displacement measured 10 ticks after the hit for every mob): Velociraptor hatchling and adult → the adult's displacement < 45 % of the hatchling's (resistance 0.65: about 35 %), and the hatchling's equals a vanilla pig's (± 10 %); a Triceratops adult moves < 0.05 blocks.
- GameTest, both SCALE_MODE settings: a Velociraptor (render offset 0.6) hatchling and a neutral adult, each spawned with the mode on and with it off → sizeRatio 0.08 and 1.0 and mass 0.22 and 425 (± 0.01, ± 1) in both modes, while the test also asserts that the `scale` attribute differs between the modes (so a build that read it fails).
- GameTest, explosion (both loaders; each case pairs the animal with a control of the same species, age and size whose two knockback bases the test sets to 0 after its first growth pass; each alone, at rest in open air, at the same offset from the blast point; the impulse is the horizontal velocity change read right after the blast, before either moves, so damage or death cannot change it): `ServerLevel.explode` of radius 4 with an `ExplosionDamageCalculator` that damages nothing and keeps knockback multiplier 1 → impulse ÷ control impulse = 1 − resistance (± 0.01): Velociraptor hatchling 1.0, adult 0.35, Triceratops adult 0 (< 1e-6 blocks/tick absolute); an ordinary non-griefing blast and a wind charge burst at the same point give the same ratios; both attributes of every tested mob read the same value.
- GameTest, sections (both loaders, once F2.1 part B parts exist; same pairs and measure): a blast whose sphere reaches only the tail section of an adult Velociraptor (its position beyond twice the radius) → the parent gets one impulse, 0.35 (± 0.01) of the control's; a blast reaching the main box and several sections → exactly one forwarded impulse on the parent (counter 1) of the single-section size; every section's own velocity stays 0.
- GameTest: a hatchling moved to adult growth by the test helper → its resistance changes on the next growth step; a save and load gives the same value. A test species with no mass override and a second one with an override: a `/reload` with a new class mass changes the first within 8 ticks and not the second. A stationary, fully grown adult: change only `body.knockback_max_resistance` in the TOML → exactly one recompute and the new value.
- GameTest, cost: 100 fully grown, motionless Gallimimus, one `/reload` → 100 recomputes in the next 8 ticks, then 0 over the next 200 ticks; 100 hits in one tick → 100 attribute reads, no allocation in the hit path (measured apart).

**Cost.** Load: one class file and one resolve per species file. Per animal: one cube and one log10 per growth step (at most every 8 ticks, usually far fewer) or per species or config reload; two int compares in the 8-tick growth pass; zero per tick otherwise. `accelerationTicks` is one multiply when a ramp starts. A hit or a blast reads one attribute, as vanilla; a blast meets one section per animal (a keep-nearest compare per found section in the query). At 100 animals: ≤ 100 recomputes after a reload, none at rest. No packet of our own; vanilla sends one attribute update for `EXPLOSION_KNOCKBACK_RESISTANCE` (syncable) to the watching players only when the value changes, so at most once per growth step or reload per animal. Nothing depends on herd size.

**Do not copy.**
- The mod resists by the class mass, so a hatchling is as hard to push as its adult (`FaunaStatSheet.java:120`): here the grown mass.
- The mod sends the raw physics sheet to clients to re-parse (`LibraryDataSets.java:46`): here nothing is sent; no client reads it.
- A failed first load throws with no fallback (`PhysicsSheetLoader.java:58-62`): here the built-in sheet.
- The mod's five classes also scale health and speed (`FaunaStatSheet.java:100-118`): here classes hold movement and mass only; health and speeds stay species values (B6, B7).

**Art needed.** None.

### D15. Water movement: waterline, bank toll and swim sprint
Package: F2.1 (Wading and swimming, path cost; BL F2.1 "Hitbox, culling and paths"), with F2.4 (stamina) and F2.5 part A (D525 ramp). Serves: D382, D383, D384, D525, I6, D30 (part C: variant values); reads D14's `BodyMass.heightBlocks`, `profile` (the animal's D30 variant profile), `accelerationTicks` / `brakingTicks`. Decided (lead, 2026-12-08):
- N14: a swimming animal settles at a set waterline, start half the body under water, tuned per species. Adds to D382 (BL F2.1: "A swimming animal does not bob like a vanilla mob").
- N15 (trial): a route pays a small toll each time it changes between land and water. Adds to D384.
- N27: an animal that flees or hunts across water swims up to 1.5 times faster, at the sprint stamina cost. Adds to D383.
- I6 (set without a question): swim at the approved depth, return to wading at a lower one, only when grounded.
- N15 follow-up (lead, 2026-12-09): the bank toll applies to every change between land and any water, shallow fords included.
- N27 follow-up (lead, 2026-12-09): calm swimming costs "more than walking but less than running": it drains stamina slowly. Start value chosen for his answer: half the running drain (full to empty in 120 s; running 60 s by D260), one config key. A swim sprint keeps the running drain.
- N27 follow-up (lead, 2026-12-09): below a third of its stamina, a calm swimmer that is not fleeing or hunting heads for the nearest bank the path search finds (part G). The answer does not say when it swims again; default (plainest reading, start value): it keeps out of swimming water until its stamina is back at two thirds, then its goals use water again.
Still open: none.
Technical start values (toll size, exit gap, settle speed, calm-swim drain) are config.

**In game.** A Triceratops hatchling in a deep pond floats with half its body under, its back and head clear, and comes to rest without bobbing. A Gallimimus walking along a bank where the depth changes every block keeps one gait. A herd heading to a feeder takes one crossing of the river, not three, and a ford counts as a crossing. A Gallimimus fleeing a raptor across a pond swims half again as fast and tires as fast as when it runs; a calm swimmer, or one that comes back into the water calm, tires half as fast, and a full animal swims calmly for 2 minutes before it is empty. A Triceratops that has swum a long way calmly turns for the nearest bank when it gets tired, climbs out and stays on land until it has its breath back; in the middle of a big lake with no bank in reach it swims on at its calm pace and turns once a bank comes in reach.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `waterMode` | enum LAND, WADE, SWIM, or unset | field, not saved: unset after every load or spawn until row 0 of A resolves it; the SWIM flag is synced in one byte on change only (reuse F2.1's swim signal if it already syncs one) |
| `swimFactor` | double 1.0..1.5 | field, not saved; 1.0 on every entry to and exit from SWIM |
| `floatVelocity` | double blocks/tick | field, not saved; set to the entity's vertical motion on entry to SWIM and whenever outside motion changed it (B) |
| `lastVy` | double blocks/tick | field, not saved: the entity's vertical motion on entry to SWIM, then the one the swim travel left after its own move |
| `column` | last probe: floor top (or DEEP), surface Y (or SUBMERGED), roof Y (or none), feet block pos, game time | field, not saved |
| `WaterTired` | boolean | saved on the animal (NBT `WaterTired`; absent → false); server only |
| `bankRetryAt` | long game time | field, not saved (a reload allows the next search at once) |
| `wade_share`, `waterline`, `acceleration_ticks` | D14 `BodyMass.profile(animal)`: the animal's D30 variant profile, else the species' | resolved at load through the class file, not synced |
Pure rules in final utility class `WaterMotion` (`swimEntryDepth`, `classify`, `nextMode`, `nextFloat`, `bankRays`: sample points and nearest-first hits over a column-reader interface).

**Update.**
```
P. Column probe (server; one call serves A and B). From the feet cell of the centre column:
   down through contiguous water, at most ceil(enter) + 1 cells: the floor = top of the solid collision shape
        below the last water cell; none found → DEEP (depth > enter, exact value unknown).
   up through contiguous water, at most ceil(h) + 2 cells: surface Y = topmost water cell's y +
        FluidState.getHeight(level, pos); the scan stops at the first non-water cell; if that cell has a
        collision shape the column is ROOFED (roof Y = its bottom); none found in the bound → SUBMERGED.
   Only contiguous water counts, so water under a ledge or in a separate pocket is never read.
   Reprobe when the feet block pos changes, else every 4 ticks (phased by id).
E. Entry depth and class, one function for travel and routing (WaterMotion):
   swimEntryDepth(animal) = wade_share × h, or for a species with a baked neck point (Brachiosaurus) the
        D382 long-neck depth from that point; h = D14 `BodyMass.heightBlocks(animal)`, wade_share from
        `BodyMass.profile(animal)`.
   classify(geometry, animal) = LAND (no water), WADE (depth ≤ entry), SWIM (depth > entry or DEEP).
   The path evaluator uses the same classify for "wadeable water is walkable ground" and for the 27-neighbour
   shore rule (BL F2.1). The per-search column cache (BL F2.5) holds geometry only; the class is computed per
   animal from it, so cells an adult wades never count as wadeable for its hatchling.
A. Mode (server, every tick while isInWater() or waterMode != LAND), rows checked in order:
   | from        | condition                                                   | to    |
   | 0. unset (first update after load or spawn; mode not saved): resolved by this row alone that tick, the
   |             rows below start on the next tick: no water in the feet cell or the cell above → LAND;
   |             depth > entry or DEEP → SWIM; exit ≤ depth ≤ entry → onGround() ? WADE : SWIM;
   |             depth < exit → WADE                                                          |
   | any         | no water in the feet cell or the cell above                  | LAND  |
   | LAND, WADE  | depth > entry, or DEEP                                      | SWIM  |
   | LAND        | water at the feet, depth ≤ entry (equality wades, D382)     | WADE  |
   | SWIM        | onGround() and depth < exit (I6)                            | WADE  |
   exit = entry − min(0.5 × entry, max(exit_gap_min_blocks, exit_gap_share × entry))   (always ≥ entry ÷ 2 > 0)
   Sync the SWIM flag on change. Entering or leaving SWIM sets swimFactor = 1.0.
B. Waterline (server, every tick while SWIM, in F2.1's swim travel that replaces vanilla water travel and its
   jump-bob; vanilla gravity and the AI jump are off while SWIM):
   target = surfaceY − waterline × h (feet height); ROOFED → min(target, roofY − h); SUBMERGED → feetY + 1
        (rise toward the unseen surface). While D384's climb-out kick runs, B is skipped that tick.
   Outside motion first: the entity's vertical delta movement differs from lastVy by > 1e-4 (a push, a hit's
        knockback, a blast, the climb-out kick) → floatVelocity = that vertical delta movement. After the swim
        travel's own move: verticalCollision (a ceiling, a floor) → floatVelocity = the vertical delta movement
        vanilla left after the collision; then lastVy = the vertical delta movement.
   ω  = min(omega_cap, sqrt(g ÷ (waterline × h)))       (per tick; a bigger body settles slower)
   k  = 1 ÷ (1 + ω + 0.48ω² + 0.235ω³)                  (≈ e^−ω; critically damped step, stable for any ω > 0)
   e  = feetY − target;  t = floatVelocity + ω × e
   floatVelocity = (floatVelocity − ω × t) × k
   vy = clamp(target + (e + t) × k − feetY, −0.8, 0.8)
   From rest the feet never pass the line; a body pushed down at 0.8 blocks/tick returns without rising above it.
C. Bank toll (path search). Vanilla A* adds a per-node malus (PathFinder.java:100-106: g = parent g +
   distance(current, neighbour) + neighbour costMalus), which cannot see an edge. Nublar's navigation returns a
   TollPathFinder (createPathFinder) that overrides the protected distance(from, to):
       distance = vanilla distance + (wet(from) != wet(to) ? bank_toll : 0);  wet = classify ≠ LAND (WADE counts)
   so each directed step that changes land ↔ water pays once; swimming along a bank pays nothing more. D383's
   lower wade cost and the water-depth costs stay node costs. Vanilla also adds distance to walkedDistance, so
   each change uses bank_toll blocks of the follow-range length limit; accepted for the trial.
   D384's retry near water runs once more with the toll off as well as the lower water cost; herd journey and
   fallback paths do not retry (BL F2.1).
D. Swim sprint (server, in the swim travel, every tick while SWIM):
   intent   = the D525 gait rule picks the run gait for the current move: an AVOID flee, or a hunt in its run phase
              (D4 step 4: STALK after d_s, RUSH, a chase of fleeing prey). Not a stalk walk, not a fight in place.
   eligible = intent AND stamina > 0 AND (stamina ≥ 1/3 or fleeing)            (D525)
   goal     = eligible ? swim_sprint_factor : 1.0 (swim_sprint_factor read live); it changes on the tick
              eligibility or the config changes.
   swimFactor moves toward goal by (swim_sprint_factor − 1) ÷ BodyMass.accelerationTicks(animal) per tick up,
   by max(swim_sprint_factor − 1, swimFactor − 1) ÷ BodyMass.brakingTicks(animal) down, and snaps to goal within
   one step: so a live change from 1.5 to 1.0 still brakes to 1.0 within brakingTicks.
   Swim speed = the calm swim pace × swimFactor.
   Stamina (F2.4's one stamina update, while SWIM): eligible, or swimFactor > 1.0 while it brakes → the running
   drain (D260), also at swim_sprint_factor 1.0 (a sprint keeps its cost when the boost is off); else the
   calm-swim drain = running drain × water.calm_swim_drain_share. Stamina never goes below 0.
F. Clip (client): the swim clip plays while the synced SWIM flag is set and the animal moves (today's branch reads
   isInWater, DinoAnimator.java:261-262; a wading animal walks). Its speed = the observed horizontal speed (the
   x − xo, z − zo measure gait.tick reads, DinoAnimator.java:138-141) ÷ the calm swim pace from the synced
   movement speed, clamped 0.5..1.5. A species with no swim clip keeps play()'s existing fallback. Nothing new
   is synced for swimFactor.
G. Tired swimmer heads for the bank (N27 follow-up; server). Check on F2.4's 20-tick need step, phased by id:
   waterMode SWIM, stamina < 1/3 of its maximum, no AVOID, FIGHT or HUNT (D525's flee and hunt), no SeekBank
   and no D384 climb-out running, now >= bankRetryAt → WaterTired = true; `SeekBank` starts (a behaviour above
   FEED and HERD_TRAVEL, below AVOID, FIGHT and HUNT; calm pace, calm-swim drain):
   1. D384's ledge search (12 × 4 area, ≤ 6 path tests). A ledge → D384's climb-out runs to it.
   2. None → bankRays: 8 bearings 45° apart, one sample every 2 blocks out to bank_search_radius (32), each
      one column probe (P) classified for this animal (E). A ray stops at its first LAND or WADE cell where
      BodyFit stands the box, or at a column that is not entity-ticking (no chunk is loaded or read). The ≤ 8
      hits nearest first; one path search to each through the need-walk budget, ≤ 3 searches, the first path
      that reaches its cell is swum; D384's kick runs at the edge.
   3. Nothing found, a path that fails on the way, or D384's 600-tick stop → SeekBank ends; the animal keeps
      its current goal at the calm pace (stamina stays at 0 at worst); bankRetryAt = now + bank_retry_ticks.
   End: waterMode LAND, or WADE and grounded → SeekBank ends. AVOID, FIGHT or HUNT starts → it ends that tick.
   While WaterTired and not in SWIM, this animal's own path searches (need walks, wander, picks, D384's retry)
   treat every cell it would SWIM in (E) as closed: it stays on land and in wadeable water and refills as F2.4
   sets. In SWIM (no bank found yet) its searches are unchanged, so its current goal keeps its path.
   Flight and hunts ignore it. Herd steering in HERD_TRAVEL is unchanged; a member it draws into deep water
   below a third heads for the bank at its next check. stamina >= bank_resume_share of its maximum →
   WaterTired = false. A reload keeps WaterTired; SeekBank itself is not saved and the next check starts it.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Waterline | 0.5 | share of body height under water | Half the body under | N14; the mod's float lines 0.40 to 0.65 by class (`bod/data/bookofdragons/fauna/physics.json:214-218`) not taken |
| g | 0.08 | blocks/tick² | How fast it settles | the mod: ω = sqrt(0.08 ÷ (line × height)) (`WaterEngine.java:316-317`); its damping 0.8 (`physics.json:192`) not taken: critically damped instead (Nublar's own) |
| ω cap | 1.0 | per tick | Fastest settle, small bodies | Nublar's own |
| Vertical speed clamp | ± 0.8 | blocks/tick | No launch out of the water | `WaterEngine.java:157` |
| Settle time, 1 block under to within 0.05 | Velociraptor hatchling 5, Triceratops hatchling 6, Gallimimus 22, T. rex 24, Brachiosaurus 42; waterline 0.9 Brachiosaurus 57; ω cap 0.2 → 24 for a body whose cap binds (waterline × h ≤ 2 blocks, uncapped ω ≥ 0.2); a larger body keeps its own time (waterline 0.9 Brachiosaurus: uncapped ω 0.085, still 57) | ticks | | computed from P and B above |
| Swim entry depth | wade_share × h (0.55), long neck per D382 | | D382, unchanged | D382 |
| Exit gap | min(0.5 × entry, max(0.25 blocks, 0.2 × entry)) | | No flicker on a ragged bank; a hatchling can still leave SWIM | Nublar's own; the mod exits at half its entry depth (`FaunaBase.java:4312, 4351`; `physics.json:207-208`) |
| Bank toll | 4 | path cost per land ↔ water step | One crossing beats two | the mod: 4 in, 4 out (`MoveTuning.java:14-15, 132-133`) |
| Swim sprint factor | 1.5 | × swim pace | Flight and chase in water | N27; the mod: AI sprint × 1.5 (`WaterEngine.java:91`, `physics.json:197`) |
| Sprint ramp | up over `BodyMass.accelerationTicks`, down over `brakingTicks` | ticks | Gallimimus adult 6 up, 4 down; hatchling 2, 2 | D525 through D14 |
| Sprint stamina | the running drain while sprinting or braking, at any `swim_sprint_factor` | | Tires as on land | D260 |
| Calm-swim stamina | 0.5 × the running drain: full to empty in 120 s | share | Calm swimming tires, slower than running | the lead's answer (more than walking, less than running); the size is a start value chosen for it (Nublar's own) |
| Bank turn | below 1/3 of the stamina maximum | share | A tired calm swimmer turns for land | the lead's answer (N27 follow-up); 1/3 is D525's line |
| Bank search | D384's 12 × 4 area first, then 8 rays × 16 samples (2 blocks apart, 32 blocks), ≤ 3 path searches; again after 200 | blocks, ticks | Finds a bank in a pond or a river; in a big lake it swims on until one is in reach | Nublar's own |
| Back into deep water | at 2/3 of the stamina maximum | share | It rests its breath on land first: from 0, 80 s at rest, 160 s walking (D260) | Nublar's own start value (plainest reading of "heads for the bank") |

**Data and config keys.** From D14's class file (species and a D30 skin variant may override): `waterline` (0.2..0.9, 0.5), `wade_share` (0.2..1.0, 0.55), `acceleration_ticks` (1..200). TOML common, section `water`; out of range clamps:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `water.bank_toll` | double | 0..32 | 4 | clamp; 0 turns the trial off |
| `water.swim_sprint_factor` | double | 1.0..1.5 | 1.5 | clamp; the lead's cap is 1.5 |
| `water.calm_swim_drain_share` | double | 0.1..0.9 | 0.5 | clamp; share of the running drain (`needs.stamina_run_seconds`); the range keeps it a drain below running |
| `water.bank_search_radius`, `.bank_retry_ticks` | int | 8..64, 20..2,400 | 32, 200 | clamp |
| `water.bank_resume_share` | double | 0.34..1.0 | 0.67 | clamp; above the 1/3 turn line, so it cannot flip back at once |
| `water.exit_gap_share`, `.exit_gap_min_blocks` | double | 0.05..0.5, 0..1 | 0.2, 0.25 | clamp; the gap is also capped at half the entry depth |
| `water.omega_cap` | double | 0.2..1.5 | 1.0 | clamp |

**Tests.**
- Unit `WaterMotionTest.nextFloat`: for h ∈ {0.01, 0.168, 3.3, 12.43}, waterline ∈ {0.2, 0.9}, ω cap ∈ {0.2, 1.5}, from 1 block under at rest and from the line at vy −0.8, 600 ticks: the error never changes sign from rest, the feet never rise above the line in the push-down case, |vy| ≤ 0.8 always, final |e| < 1e-6 and |floatVelocity| < 1e-6; h 3.0, waterline 0.5: within 0.05 block by tick 21, not by tick 20; h 12.43, waterline 0.9, ω cap 0.2 → 57 ticks (the cap does not bind), h 3.3 at cap 0.2 → 24. Reconcile: settled at the line (e 0, floatVelocity 0), an outside vertical motion of +0.4 differing from lastVy → the next step starts from floatVelocity 0.4 and returns to within 0.05 of the line without passing below it; a step whose move reports a vertical collision with vy 0 after it → floatVelocity 0 next step.
- Unit `WaterMotionTest.nextMode`, h 2.0 (entry 1.1, exit 0.85), explicit start modes: LAND 1.1 → WADE; LAND 1.11 → SWIM; LAND DEEP → SWIM; SWIM 1.0 grounded → SWIM; SWIM 0.8 not grounded → SWIM; SWIM 0.8 grounded → WADE; SWIM no water → LAND; unset at 1.0: grounded → WADE, not grounded → SWIM, and that SWIM at 1.0 not grounded stays SWIM on the next ordinary update (row 0 runs before the LAND → WADE row); unset at 0.5 → WADE, at 1.2 → SWIM, no water → LAND. Hatchling h 0.24: exit 0.066 > 0, and SWIM at 0.05 grounded → WADE.
- Unit `WaterMotionTest.probe` on block fixtures: flowing water (surface = cell y + its fluid height, not the block top); 8-deep water under a Gallimimus → DEEP after ≤ 3 down reads; a roofed flooded cave → ROOFED and target ≤ roof − h; water under an overhang separated by a stone cell → not read.
- Unit `WaterMotionTest.classify`: one column of depth 1.5 → WADE for a Gallimimus adult (entry 1.815), SWIM for its hatchling (0.145) from the same cached geometry; the Brachiosaurus at a depth above 0.55 h but under its neck depth → WADE, and its path evaluator marks the cell walkable.
- Unit `TollPathFinderTest`: on a line of fixed node classes, total cost = base + 0, 4, 8, 16 for 0, 1, 2, 4 changes; a one-cell channel crossing = base + 8; a shallow ford = base + its D383 wade costs + 8; a 10-cell swim along the bank after one entry = base + 4; `bank_toll` 0 → base.
- GameTest, I6: a Gallimimus (h 3.3, entry 1.815, exit 1.452) starts in WADE and walks a bank whose depth alternates 1.7 and 1.9 every block, then 3 grounded blocks at 1.50, then a grounded 0.5-deep end: it passes sample points at blocks 4, 8, 12 and 16 within 200 ticks; the mode changes exactly twice (WADE → SWIM once, still SWIM on the grounded 1.50 blocks, SWIM → WADE once at the 0.5 end) and the client shows exactly two clip changes (walk → swim → walk).
- GameTest, reload: a Gallimimus swimming, not grounded, at depth 1.7 (inside exit..entry) is saved and loaded → SWIM on its first update and still SWIM after the next ordinary update; the same grounded at 1.7 → WADE.
- GameTest, outside motion: a Gallimimus settled at the waterline gets a vertical push of 0.4 → it is back within 0.05 of the line within 60 ticks and never below it; the same with a stone block 0.5 above its top → it stops at the block, then settles at the line with no tick of upward motion while touching the block after the first.
- GameTest, toll: a feeder across a river; route A crosses once (2 changes), route B twice over a sand bar island (4 changes) and is 4 cost cheaper without tolls → `bank_toll` 4 picks A, `bank_toll` 0 picks B.
- GameTest, retry: a feeder whose only route is too costly in water for the first search → the first search fails (counted), a second search for the same feeder with the lower water cost and the toll off succeeds and its path is used; a herd journey to the same place runs one search and no retry.
- GameTest, calm swim: a full-stamina Gallimimus swims calmly in a pond for 600 ticks → stamina falls by 600 ÷ 2,400 of its maximum (± 5 %), half the fall of a running Gallimimus over the same 600 ticks; `water.calm_swim_drain_share` 0.25 → a quarter of the running fall.
- Unit `WaterMotionTest.bankRays` (fake column reader): land at 6 blocks on bearing 90° and at 10 on 0° → hits [90° at 6, 0° at 10], each ray stopped at its hit (reads counted); no land within 32 → no hit after exactly 8 × 16 probes; a non-ticking column at 12 on a ray → that ray stops with no hit and no load; a cell where the box does not stand → skipped, the ray goes on.
- GameTest, tired swimmer: a Gallimimus swims calmly across a 40 × 40 pond toward a feeder, stamina set to 0.34 of its maximum → it holds its course; at the first check below 1/3 → SeekBank, it reaches the nearest bank (10 blocks off, not the feeder's bank 25 off) and climbs out; on land it takes a land route to the feeder or none, never a swim, until stamina reaches 2/3, then crosses; the same below 1/3 while fleeing a raptor or hunting → no SeekBank, the flee or hunt runs on; a raptor starts a chase during SeekBank → AVOID that tick. In a 120 × 120 lake from its centre → no bank found, it keeps its goal at the calm pace, stamina stays at 0 and never below, one search per 200 ticks (counted); once a bank is within 32 blocks → it heads there. A bank only in a non-ticking chunk → not found, loaded chunk count unchanged. Save and load on land with WaterTired at 0.5 → still no swim until 2/3. `bank_resume_share` 0.5 → it swims again at 0.5.
- GameTest, sprint: a calm Gallimimus enters a pond → swimFactor 1.0; a raptor starts a chase → 1.5 after exactly 6 ticks, stamina falls at the running rate (± 5 %); the flee ends → 1.0 within 4 ticks; at stamina 0 while fleeing → goal 1.0 that tick, 1.0 within 4 ticks, stamina never below 0; it leaves the pond sprinting and comes back calm → 1.0 on entry; a T. rex in a stalk walk in water and one below a third stamina in a hunt keep 1.0; a hatchling reaches 1.5 in 2 ticks. Live config: mid-sprint at 1.5, `swim_sprint_factor` reloaded to 1.0 → swimFactor 1.0 within 4 ticks while the flee goes on, stamina still at the running rate (± 5 %); with 1.0 from the start a flee in water keeps swimFactor 1.0 and stamina falls at the running rate (± 5 %), a calm swim at the calm rate.
- GameTest, cost: 100 Gallimimus swimming in one lake → per tick ≤ 100 probes of ≤ 9 reads (6 up, 3 down), 0 mode packets while the modes hold; all 100 set below 1/3 in a 120 × 120 lake → first ≥ 1 bank search counted, then ≤ 5 searches started in any tick and ≤ 1 per animal per 200 ticks; 20 adult Brachiosaurus in a deep lake → each probe ≤ ceil(h) + 2 up and ≤ ceil(entry) + 1 down reads (counted); a herd path across a river adds one cached geometry read per node.

**Cost.** Per swimming or wading animal: one probe of ≤ ceil(h) + 2 up and ≤ ceil(entry) + 1 down reads (Gallimimus 6 + 3) when its feet block changes, else every 4 ticks, plus a few multiplies per tick; land animals not in water pay one `isInWater()` test. Path search: one cached geometry read and one compare per node, two class reads per edge in `distance`. One packet per mode change. At 100 swimmers the bound is the sum of each animal's ceil(h) + 2 + ceil(entry) + 1 when all change block at once (entry ≤ h): 900 block reads per tick for 100 adult Gallimimus (9 each, about 225 when settled), ≤ 2,900 for 100 adult Brachiosaurus (≤ 15 up, ≤ 14 down); linear in swimmers, nothing grows with herd size squared. Bank search (G): only for a tired calm swimmer, at most one per animal per 200 ticks: D384's ≤ 6 path tests, then ≤ 128 column probes (a Gallimimus ≤ 9 reads each, ≤ 1,152 reads) and ≤ 3 path searches inside the need-walk budget; the check is phased over 20 ticks, so 100 tired swimmers start ≤ 5 searches in any tick (≤ 5,760 reads) and about 600 reads per tick on average while none finds land. WaterTired adds one compare per SWIM cell in that animal's own searches.

**Do not copy.**
- The mod's swim/walk thresholds are shares of the class float line (`FaunaBase.java:4312, 4351`), so a lower float line also lowers the depth at which it swims: here entry stays D382's wade share and the waterline only sets how high it floats.
- The mod's tolls are fixed constants (`MoveTuning.java:14-15`): here one config value that can turn the trial off.
- The mod settles by a velocity keep factor on top of constant gravity and lift (`WaterEngine.java:154-157, 300-318`): here one critically damped step to a target height, which cannot drift or swing.

**Art needed.** None new. Swim clips are done for Dilophosaurus and Gallimimus; the other four swim rows are already on the art list (export, conversion or check in game). Until then those species play what F2.3's clip availability (`DinoAnimationAvailability`) gives for a missing swim clip; this design adds no clip choice.

### D16. Ground movement: reverse, two-block jump, agility gene and sleep debt
Package: F2.1 (rules 1, 2; the agility readers in steering and turning), F2.3 (the reverse gait and the jump clip), F1.5 with F2.0 (rule 3: gene), F2.4 (rule 4). Each rule stands alone. Serves: D346, D525, D387, D536, D30 (rule 3 turn rate from the variant profile), D173, D428, D105, D272. Size only through D14's `BodyMass` accessors. Boundary: D47's jump gene (F1.5) stays its own rule and route.
Decided (lead, 2026-12-08):
- N25 (rule 1): an AI animal may back up a few blocks at one third speed before it turns. Adds to D346 and D525.
- N26 (rule 2): Velociraptor and Gallimimus jump a two-block rise of terrain or solid blocks, never a fence or wall block. Changes the one-block step rule of F2.1 (BL F2.5 step height, Gallimimus 1.0) for these two species.
- N29 (rule 3): a new editable, inherited gene scales turn rate inside a species range. Adds a gene to F1.5 and F2.0.
- N28 (rule 4): sleep debt slows stamina recovery, down to 30 % at full debt; D105's halving is the first step of the debt. D525's two stamina lines (below a third: no sprint except to flee; at zero: walk) stay unchanged.
- N26 follow-up (lead, 2026-12-09): the jump grows with size: the rise limit is 2 × size ratio, capped at 2 blocks, so a young animal jumps only when that limit passes its step height.
- N29 follow-up (lead, 2026-12-09): Agility donors are ocelot +30 %, cat +20 %, rabbit +20 % and turtle −30 %; Agility has no trade-off pair (D45's five pairs stay as they are).
- N25 follow-up (lead, 2026-12-09): an animal backs up when it leaves a feeder or drinking spot it faced, on a turn of more than 120° with no room to step-turn, and when it flees into a dead end; never while ridden, never toward a threat that is behind it.
Still open: none.

#### 1. Reverse (N25)
**In game.** A Triceratops that has eaten at a feeder in a narrow pen steps back two blocks, slowly, then turns and walks off, instead of grinding its nose along the trough while it turns. A raptor that runs into a dead end backs out, then turns; a Gallimimus that flees into a dead end does the same, unless its threat stands behind it.
```
Starts (server) on one of three triggers (N25 follow-up), each checked at its own event:
  1. departure: on the tick it ends an eat or drink at a feeder or drinking spot it faced and its next move
     starts, whatever that move's direction;
  2. tight turn: at the F2.5 turn gate, on the tick it stops a turn: its next path point is > 120° off its
     facing and the gate's room test finds no room to step-turn;
  3. blocked flight: on the tick a fleeing animal's next forward step is blocked (the box collides or a
     footprint column has no ground) and the turn gate's room test, run by this trigger, finds no room to
     step-turn (a dead end), with or without a pending turn;
  AND not ridden, AND no threat in the rear half-plane (a threat memory whose target t has
  (t − position) · facing < 0: any backward step would close on it), AND the first backward step passes the
  step test below.
Runs: a REVERSE operation of the dinosaur's own move control, server-owned, set by the reverse behaviour each tick
  (not vanilla strafe: it forces speed modifier 0.25, ends after one tick and turns an unwalkable strafe into
  forward travel, MoveControl.java:50-82, 119-126). Forward input −1, yaw held; TurnEasing holds the body.
  Speed: each tick the backward speed grows by half the D525 forward step, up to walk speed ÷ 3 (so it is reached
  in 2/3 × `BodyMass.accelerationTicks(animal)`, D14); braking over `BodyMass.brakingTicks(animal)`.
  Step test, every tick before the move, on the hitbox (not the herd probe, so a solo animal has it too):
    the box moved by this tick's backward step fits (no collision); every footprint column under it has ground
    (P12c GroundSupport FULL: no rim, no hang); no fence-like block (D387 test) in it; no water deeper than its
    wade depth (D15). Then: not ridden, and no threat in the rear half-plane (as at the start; a fleeing
    animal keeps backing while its threat stays ahead of abeam). Any fails → stop with speed 0 that tick: no
    braking step in the refused direction.
  Also stop: departure (trigger 1) once backed clear, i.e. its box front is ≥ departure_clear_blocks from the
  faced feeder or water block (the room test is not read before that); triggers 2 and 3 when the turn gate
  finds room; any trigger after reverse_max_blocks or reverse_max_ticks. These stops brake over brakingTicks,
  and each braking step must pass the same step test, else speed 0 at once. Then the D346 step-turn.
  Cooldown: an end game time field, reverse_cooldown_ticks, so it never rocks back and forth.
  Synced boolean REVERSING: set on start, cleared on stop (two writes per reverse, packets on change only).
Clip (client, MovementGait): gait REVERSE only when REVERSING is set AND signed speed along the body facing
  < −0.015 blocks/tick. A backward knockback with REVERSING clear plays the normal gait.
  REVERSE plays the active model's own walk clip backward: the B123b gait clock runs on signed distance, so it
  falls, and the clip is posed at clock mod length. Build check first: the F2.3 gait path poses the walk clip at a
  falling time with no snap at the loop seam, and each foot event fires once per loop. If GeckoLib 5's path
  cannot, REVERSE plays the walk clip forward at the backward speed (the ordinary gait fallback).
  A model whose walk clip is not Done (Velociraptor Sorna model: Needs export; Gallimimus: Needs conversion)
  plays what F2.3's clip availability gives for a missing walk clip; its reverse is accepted by displacement
  only, and the visual check of REVERSE runs only on models with a Done walk clip.
```
- Values: walk ÷ 3 and half the forward acceleration per tick (`WalkEngine.java:136-143`); D525 braking; 120°, 3 blocks, 60 ticks, cooldown 100 ticks, departure clear 1 block Nublar's own start values. "Behind" is the rear half-plane, the lead's "never toward a threat that is behind it" as written (no narrower cone).
- Keys (TOML `movement.reverse`): `max_blocks` double 0..6, 3; `max_ticks` int 0..200, 60; `cooldown_ticks` int 0..1,200, 100; `departure_clear_blocks` double 0.5..3, 1; clamp; `max_blocks` 0 turns rule 1 off.
- Tests: GameTest, a Triceratops at a feeder in a 4-wide pen moves backward ≥ 1 block and ≤ 3 (displacement along its facing measured), then turns, never above walk ÷ 3 + 0.01; with a wall right behind it, it does not back up. A Triceratops in a 4-wide pen whose next path point is 150° off its facing backs up, then turns; at 90° off it step-turns and does not back. A threat that appears behind a reversing Triceratops, or one that moves from its side to behind it, stops it within 1 tick with no further backward displacement above 0.01 block. A reverse that starts 1 block from a rim stops with every footprint column on ground; one stopped by `max_ticks` with the rim one braking step behind ends with every footprint column on ground. Departure in open terrain: a Triceratops leaving a feeder, and one leaving a drinking spot, with room all round and a next path point straight ahead → each backs until its box front is ≥ 1 block from the faced block (and ≤ 3 blocks), then walks on. A Gallimimus that flees into a 2-wide dead end from a threat at its side, 10° ahead of abeam, backs ≥ 1 block, never above walk ÷ 3 + 0.01, then turns; the same with no pending turn (a straight dead end, next path point straight ahead) backs too; with the threat straight behind it, or 75° from straight back (outside a 120° cone but behind), it never backs. With a rear block whose path type is not WALKABLE (a slab step behind it), a reversing Triceratops moves backward or stops, never forward (vanilla strafe would turn this into forward travel). Unit `MovementGait`: REVERSING set and speed −0.02 → REVERSE with a falling clock; REVERSING clear and speed −0.02 (knockback) → not REVERSE; +0.02 → WALK. Unit gait clock: 30 ticks backward then 30 forward return the clock to its start.
- Cost: one start test per trigger event (an eat or drink end, a stopped turn, a blocked flee step); per backing tick one box test and ≤ footprint ground reads (≤ 60 ticks). Two synced writes per reverse. None at rest.

#### 2. Two-block jump (N26)
**In game.** A Gallimimus herd crosses a rocky slope by jumping up a two-block ledge; a Velociraptor jumps onto a two-block stone wall top. Neither jumps a fence, a wall block, a gate or an electric fence; a paddock fence holds them exactly as before, also with a mound beside it. A young one jumps lower: a three-quarter-size Gallimimus clears 1.5 blocks, and a hatchling only steps up as today.
```
Species key movement.two_block_jump (boolean, default false). true is valid only for projectnublar:velociraptor and
  projectnublar:gallimimus; true on any other species fails the file (D436: built-in file, log names the key).
  A new species gets it only by a design decision that adds its id to that list.
Rise limit (N26 follow-up): maxRise = min(2.0, 2.0 × BodyMass.sizeRatio(animal)) (D14, 1.0 for a neutral adult); never more,
  also for an animal above adult size. An animal is a jumper only while maxRise > its step height (BL F2.5,
  at least 1.0), so a young below size ratio 0.5 makes no jump edge and walks as today.
Node expansion (FenceAwareNodeEvaluator overrides getNeighbors, which is public; vanilla's getMobJumpHeight is private
  and its neighbour search is bound to maxUpStep, WalkNodeEvaluator.java:121-155, 229-235, 269-271):
  super.getNeighbors first. Then, for a jumper, for each horizontal direction where super gave no usable node:
  find the landing floor f1 in that column above the node's floor f0 with step height < f1 − f0 ≤ maxRise; if
  JumpEdge.test(f0 node, landing) passes, add the landing node (vanilla's getNode cache, so one node per position).
  No extra malus on the landing node: vanilla nodes are shared by position (NodeEvaluator.java:40-46) and A* adds
  the node's malus on every arrival (PathFinder.java:100-106), so a malus would also charge a walk onto that
  plateau from above. The edge already costs its 3-D length (2.24 for a 2-block rise against 1.41 for a ramp step).
JumpEdge.plan (pure; one plan used by the test and by the flight): from the take-off box (its centre p0 on f0)
  to the landing node centre p1 (horizontal distance d), per tick k from 0 (vanilla travelInAir order,
  LivingEntity.java:2448-2476: move by the motion, then vy = (vy − 0.08) × 0.98):
    vy(0) = the launch speed for a rise of (f1 − f0) + 0.25 under gravity 0.08 and drag 0.98;
    kUp   = the first tick whose box bottom is ≥ f1 + 0.01; kDown = the first later tick, on the way down, whose
            box bottom would pass below f1 + 0.01 (the box then lands on f1);
    horizontal motion = 0 before kUp (the box rises beside the riser face), then d ÷ (kDown − kUp) per tick
            toward p1 until kDown. The plan is the list of boxes at every tick, with boxes every 0.5 block
            between two tick boxes that lie farther apart.
JumpEdge.test (pure rule over a BlockGetter; run at planning and again at launch on the plan from the live
  take-off point):
  swept volume = the plan's boxes, grown by 1 block horizontally (boundary margin).
  refused if any block in the swept volume is fence-like: vanilla PathType FENCE, BlockTags FENCES, WALLS,
    FENCE_GATES (open or closed), an electric post or wire (isFenceOrWire on the raw state, so D536's fence opening
    never applies), a collision shape taller than 1 block (D387).
  refused if any plan box (without the margin) collides with any block (riser face, overhang, apex, landing), or
    the landing is not sturdy: every footprint column GroundSupport FULL and the support under the centre
    isFaceSturdy UP.
Fence tops: for a jumper, a node whose support block is fence-like is BLOCKED (vanilla types a node over a fence
  as walkable), so an animal on a mound beside a fence never steps onto the fence top.
Launch (path follower): the jump edge is the pair (node i, node i+1) with floor rise > step height. Vanilla's own
  trigger starts it (MoveControl.tick: rise > step height and horizontal distance² < max(1, width)); the dinosaur's
  jump then builds the plan from the live take-off box and re-runs JumpEdge.test and the rise test against the
  current maxRise: pass → a server-owned JUMP operation of the move control flies the plan: each tick it sets
  the motion to the plan's (vy(0) at launch, the plan's horizontal motion from kUp; the approach speed is
  replaced, so a slow or fast approach flies the same checked boxes) and gives no other move input; it ends on
  landing (onGround) or at kDown + 10 ticks; a hit, push or collision (position off the plan's box by > 0.01) ends it
  and vanilla physics finish the fall. Fail → no jump, the path is dropped and planned again. One launch per
  edge (the node index is kept) and none within jump_gap_ticks of the last (an end game time field). Not saved:
  a jump in flight at a save finishes under vanilla physics after the load.
Steering herd followers do not plan jumps; a stuck follower's fallback path (BL F2.5) may contain one.
Clip: Velociraptor, Nublar model: `jump/fall` (Art list: Done). Velociraptor, Sorna model (`jump/fall` Needs export)
  and Gallimimus (Jump Missing): the walk or run clip keeps playing through the jump; while those gait clips
  are not Done either (Sorna walk and run: Needs export; Gallimimus walk and run: Needs conversion), F2.3's
  clip availability decides what plays, and the jump is accepted by its motion only.
```
- D536 and the fence rules are untouched: no jump edge passes near a fence-like block, and fence breaking keeps its own F29 rule. D47's jump gene ("a strong jump edit can clear the 3-block low-security fence") stays a separate rule on its own route and never uses JumpEdge.
- Values: 2 blocks (`FaunaBase.java:1451-1457`, `FaunaWalkNodeEvaluator.java:24, 38-41`); 2 × size ratio for young, the lead's rule (N26 follow-up); launch for rise + 0.25 (`WalkEngine.java:32-35`); 1-block margin, 0.5-block sample, jump gap 10 ticks Nublar's own.
- Keys: species `movement.two_block_jump` as above. TOML `movement.jump_gap_ticks` int 0..100, 10, clamp.
- Tests: Unit `JumpEdgeTest`: maxRise at size ratio 1.2, 1.0, 0.75, 0.5, 0.08 = 2.0, 2.0, 1.5, 1.0, 0.16; a 2-block stone rise passes for an adult and for an adult at size ratio 1.2 and fails for a Gallimimus at 0.75, which passes a 1.5-block rise; at 0.5 and at hatchling size (0.08) no jump edge is made (maxRise ≤ step height 1.0); a 2.5-block and a 3-block rise fail for every size; a 2-block rise topped by an oak fence, a cobblestone wall, an open and a closed gate, or a Low Security post fails; a fence 1 block beside the landing fails; a slab-topped landing fails. Unit `JumpEdgeTest.plan`, a solid 2-block ledge with the take-off box touching its face: horizontal motion 0 until the box bottom is ≥ f1 + 0.01, no plan box collides with the riser, the last box is over the landing node centre (± 0.05); a 1-block overhang above the riser top at apex height fails; a plan built from the same take-off point is the same at approach speeds 0.05 and 0.4. Unit: `two_block_jump` true on Triceratops fails the file. Unit, node expansion: the same plateau node reached from above by walking has no jump edge (no launch, cost of a flat step), reached from below has one. GameTest: an adult Velociraptor reaches food on a 2-block ledge with no ramp; with a 1.5-block fence in front of the same ledge it does not jump. A Gallimimus in a Low Security paddock, food outside, a 2-block mound touching the fence and a second one 2 blocks from it: it never leaves in 6,000 ticks. A path planned over a jump edge, then a gate placed in its swept volume: no launch, a new path. A hatchling Gallimimus does not jump a 2-block rise; a Gallimimus at size ratio 0.75 jumps a 1.5-block rise and not a 2-block one. GameTest: an adult Velociraptor reaches a solid 2-block ledge at walk speed and at run speed → it lands on the ledge both times, within 0.3 block of the landing node centre, with no horizontal collision during the JUMP operation. GameTest, ownership (a counter of N26 launches, the JUMP operation only): a Velociraptor and a Gallimimus walking terrain with no jump edge → 0 N26 launches; a separate positive fixture, a D384 climb-out kick and a D47 jump-gene jump (once F1.5 builds it), each happens on its own route and adds 0 to the N26 counter.
- Cost: only for the two species, and only while maxRise > step height; a candidate only for a direction where vanilla gave no usable node, ≤ 4 per expanded node; each candidate reads ≤ (ceil(width) + 3)² × (ceil(height) + 4) blocks, failed candidates included; all inside vanilla's per-path node cap, apart from the herd's 2-fallback-searches limit (that counts searches). GameTest, cost: 100 Gallimimus on rough terrain for 1,200 ticks, counters for node expansions, jump candidates, block reads and refusals; recorded before and after the change.

#### 3. Agility gene (N29)
**In game.** A Velociraptor edited to Agility +30 % turns noticeably tighter in a chase; one bred down turns wider. An unedited animal turns as today. Young inherit the gene.
```
Gene registry (F1.5): new number gene `agility`, group core stats (with speed), editable from 70 % DNA with the
  normal slider range (±10 % at 70 % to ±30 % at 100 %), inherited by D428 (midpoint plus the parents' spread).
  Donors (N29 follow-up; in the donor table as D173 set them for Stress Tolerance): ocelot +30 %, cat +20 %,
  rabbit +20 %, turtle −30 %. No trade-off pair: D45's five pairs stay as they are.
Effect (D5 registry, D30: gene and curve in Java): effect 6, turn rate, gene agility, MULTIPLY:
  tuning.agilityFactor = 1 + spread × u, u = clamp(gene % ÷ 100, −1, 1)   (cached; D5 generation rule)
  maxTurn = movement.turn_rate_deg_per_tick read live from the animal's D30 variant profile (the species value
            for a plain animal or a broken override) × tuning.agilityFactor
  So the species range is base × (1 − spread) to base × (1 + spread); a species or variant pack reload takes
  effect at once, as only the factor is cached. No clone variation (D5: it reads the gene).
Readers, all with the same maxTurn: Dinosaur.MAX_TURN_PER_TICK (10°, a constant today) is removed;
  ContextSteering's turn cost (MAX_TURN_DEGREES) and TurnEasing.yawStep take maxTurn as a parameter;
  BODY_MAX_STEP becomes max(15°, 1.5 × maxTurn) so the body can still catch up. D346's fall with ground speed
  applies on top of maxTurn (the cap before the speed scaling), so a standing animal still steps through a turn.
```
- Sequencer: the chromosome grid has an "Agility" bar in the core-stats group; the gene control shows the number slider and the donor chips; the Basic view effect panel shows "Agility +12 %"; the hover line reads "Agility · turns faster or slower". New language keys, no new art (the bar and slider are code-drawn).
- Values: spread 0.3 Nublar's own (the mod's turn aptitude spans 3.5 to 9.5° per tick, `physics.json:278-282`, not taken); species base 10° per tick for all six (the built constant).
- Keys: species `movement.turn_rate_deg_per_tick`, number 2..30, optional, default 10. TOML `genes.agility.turn_rate_spread`, double 0..0.6, default 0.3, clamps. The body catch-up holds at every setting through the 15° floor of BODY_MAX_STEP, not through the spread bound (base 10, −100 %, spread 0.3: maxTurn 7°, 1.5 × 7 = 10.5°, body step 15°).
- Tests: Unit (D5 suite): gene 0 gives the species base exactly; +100 % gives 13°, −100 % gives 7°; spread 0 gives the base; species bases 8 and 12 at +100 % give 10.4 and 15.6. Unit: a species reload from base 10 to 12 with no config change gives 13 → 15.6 at +100 %. Unit: a skin variant with `turn_rate_deg_per_tick` 12 at gene 0 → 12, a plain animal of the species → 10, the variant with a broken override → 10. Unit `TurnEasing` body step: maxTurn 7 → 15° (floor branch), maxTurn 13 → 19.5° (scaled branch). Unit `ContextSteering`: maxTurn 13 → a heading 13° off has no turn cost; maxTurn 7 → it costs 6 × 0.002. Unit `TurnEasing`: maxTurn 13 lands on a 90° target with no overshoot and the body catches up; at walk-pace ground speed the step is the D346 share of 13. Unit, breeding with fixed draws (D428): parents +30 % and −10 %, draw mean 0.8 → young +22 %, mean 0.5 → +10 %. GameTest: the young's egg stores +22 %, the hatched animal keeps it, save and load keep it. GameTest: a sequencer edit to +20 % gives agilityFactor 1.06 on the next tuning build. GameTest: two Velociraptors, Agility +30 % and −30 %, ordered to the same 120° turn at run speed: the first finishes in fewer ticks. Unit: the gene list holds `agility`; an old genome without it reads 0. Unit: the Agility donors are exactly ocelot +30 %, cat +20 %, rabbit +20 % and turtle −30 %; no D45 trade-off pair names `agility`.
- Cost: one multiply per tuning rebuild (D5) and one per maxTurn read, none per tick beyond reading a field.

#### 4. Sleep debt (N28)
**In game.** A raptor kept awake through one night recovers its stamina at half speed the next day, as today; kept awake through a second night, at 30 %. Once it has slept a full sleep, it recovers at normal speed again. Sleep alone does not lift the penalty: a short nap does not.
```
State (saved on the animal): SleepDebt double 0..1; SleepDebtWindow long, the start game time of the last window
  already settled; the F2.4 full-sleep count of the current window and that window's start (saved with it; if
  F2.4 does not save its count, this adds SleepWindowStart and SleepWindowTicks). Not synced (the tired icon shows).
Full sleep (F2.4 count, D272: total sleep ≥ sleep.full_share of the animal's own window, rouses do not reset it):
  the tick the count first reaches the share in window W → sleepDebt = 0, SleepDebtWindow = W.
Window end (the first server tick at or after the end of W, and once on load):
  SleepDebtWindow == W → nothing (already settled); else sleepDebt = min(1, sleepDebt + per_missed_window),
  SleepDebtWindow = W. So each window is settled once: a reload, a rouse or a repeated event cannot charge twice.
  A window that started and ended while the animal was unloaded is not charged (it lived none of it).
  Old save (no SleepDebtWindow): sleepDebt 0, SleepDebtWindow = the current window's start if one runs, else the
  last ended window's.
Stamina recovery (F2.4, each recovery step): rate = the F2.4 rate (120 s at rest, 240 s walking, D260)
  × (1 − (1 − recovery_floor) × sleepDebt), awake or asleep. D105's separate halving is replaced by this factor;
  D105's tired rule (contentment rest part ≤ 50 until the next full sleep) stays and ends on the same event.
```
- Values: floor 0.3 decided (N28; the mod: `spent_regen` 0.3, `mind.json:139-142`, applied as 1 − 0.7 × fatigue, `FaunaStaminaSystem.java:41-44`). Debt per missed window 5/7 is Nublar's own calibration so one missed window gives exactly D105's 0.5 and two reach the floor.
- Keys: TOML `needs.sleep_debt.recovery_floor` double 0..1, 0.3; `needs.sleep_debt.per_missed_window` double 0..1, default 5/7 (written as 0.7142857142857143, the code constant 5.0 / 7.0); clamp.
- Tests: Unit `SleepDebtTest`: debt 0, 5/7, 1 → factor 1, 0.5 (± 1e-9), 0.3; settling window W twice charges once; a full sleep mid-window clears the debt at once and the window end adds nothing; three naps adding to 0.6 of the window → full; 1,200 ticks of a 2,000-tick nap window → full; 1,000 of an 8,000-tick window cut by damage → missed. GameTest: a raptor kept awake one window regains half the stamina of a rested one over 1,200 ticks (± 5 %), after two windows 30 %; a raptor with debt 5/7 asleep recovers at half rate until its count reaches the share, then at full rate. GameTest, reload (full_share 0.6): a debted animal saves after sleep totalling 59 % of its window, loads → debt unchanged; then sleeps 2 % more of that same window → exactly one reset (debt 0) on the tick its total reaches 60 %; reload after a window end but before it is settled → charged once; reload after it is settled → not charged again; an old save loads with debt 0.
- Cost: one event per animal per window and one at full sleep; one multiply per recovery step. Nothing per tick added.

**Cost at 100 animals.** Reverse and jump work runs only for the animals that start one; jump candidates sit inside vanilla's per-path node cap and are measured by the cost GameTest. Agility and sleep debt are a multiply each. Nothing grows with herd size squared.

**Do not copy.**
- The mod's reverse is a motor input with no rule of its own for when or how far (`WalkEngine.java:136-143`): here an AI backs at most 3 blocks and only on the three triggers of the N25 follow-up.
- The mod's hop turns only an input path type FENCE into BLOCKED before vanilla's node check (`FaunaWalkNodeEvaluator.java:158-160`); that is no test of the whole jump: here the swept volume with a margin, electric posts and wire on the raw state, gates in any state and shapes taller than one block, at planning and at launch.
- The mod scales recovery by fatigue on every awake tick (`FaunaStaminaSystem.java:41-44`), so an animal that missed no sleep recovers slower late in its day: here debt moves only on a missed window or a full sleep. (Its stamina setter runs on regenerating ticks, but the synced value is quantized to 0.5 first, lines 58, 125-127.)

**Art needed.**
- Gallimimus Jump clip: already on the Art list as Missing ("Jump gene"); it now also serves N26. Until then the gait clip plays through the jump.
- Velociraptor Sorna model `jump/fall`: already on the Art list as Needs export. Until then the Sorna model's gait clip plays through the jump.
- No reverse clip: the walk clip plays backward (B125b: no reverse clip requirement).
- Gait clips that reverse and the jump fall back on, already on the Art list: Velociraptor Sorna model Walk and Run (Needs export, art-list 541-542) and Gallimimus Walk and Run (Needs conversion, art-list 1350-1351). Until they are Done those models play what F2.3's clip availability gives, and reverse and jump are accepted by displacement and landing, not by the clip.

### D17. Body contact: standing on a back, section push and stuck arrows
Package: F2.1 part B (rules 1, 2: section parts), F2.2 with F2.3 (rule 3: render layer). Each rule stands alone. Builds on the planned F2.1 part B section parts (BL F2.1 "Scope, part B"; none built yet: today `FenceAwareNodeEvaluator` and the main box only): per-section boxes on both sides every tick from the baked pose, IDs `parentId + i + 1`, chunk-section part buckets, "parts receive hits only". Reads size only through D14's `BodyMass.currentKg(animal)` and `heightBlocks(animal)`. Follows D485's wound record for rule 3. Serves D30 (part B: a stuck arrow is the shot's mark, no wound record).
Decided (lead, 2026-12-08):
- N34 (rule 1): a player can stand on the back of a large animal while it stands still. Changes F2.1 hit parts ("target only", BL F2.1 "Parts receive hits only").
- N35 (rule 2): each body section gently pushes players and small animals aside, once per creature. Changes F2.1 collision (main box only).
- N36 (rule 3): up to 24 arrows stay stuck where they hit, move with the body and drop off over time. Adds to D7 and D485.
- N34 follow-up (lead, 2026-12-09): "large" is by current mass, 2,400 kg or more (`contact.stand_min_mass_kg`). With D14's masses (current = adult × size ratio³): every adult Tyrannosaurus (3,820 kg), Triceratops (6,940 kg) and Brachiosaurus (56,400 kg), and their young from 86 %, 70 % and 35 % of adult height ((2,400 ÷ adult)^(1/3): 0.857, 0.702, 0.349); Velociraptor (425 kg), Dilophosaurus (400 kg) and Gallimimus (600 kg) never. The smallest card adult Tyrannosaurus (3.78 blocks, ratio 0.945) weighs 3,220 kg and qualifies.
- N34 follow-up (lead, 2026-12-09): a player who slides off a back takes normal fall damage, as from any ledge.
- N35 follow-up (lead, 2026-12-09): any small animal is pushed, the pusher's own young and small herd mates included.
- N34 follow-up (lead, 2026-12-09): no rule for a back beside a fence: a player may step from a back over a fence, as from any block pillar.
- N36 follow-up (lead, 2026-12-09): a stuck arrow that ends falls off visibly, client only, then is gone; no entity, no item.
- N36 follow-up (lead, 2026-12-09): a Piercing arrow leaves no stuck arrow.
- N36 follow-up (lead, 2026-12-09): on death the arrows go with the animal; the carcass shows none.
Still open: none.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `BACK_OPEN` | boolean | synced entity data, written on change only |
| `stillSince` | long game time | field, not saved |
| `standers` | set of player UUIDs, ≤ players online | server field, not saved; rebuilt every tick from supported contact (rule 1), so a player leaves it on the first tick without support |
| `StuckArrows` | ≤ 24 × (near-layout section byte, point in that section's rest frame 3 × short, direction 2 bytes, kind byte), oldest first | saved (NBT `StuckArrows`); sent whole on change and to a new tracker when not empty |
| `firstArrowSeq` | int, the insert number of the oldest entry (entries hold consecutive numbers: inserts append, removals take the oldest) | field, not saved (0 after a load: every client gets a fresh snapshot then); sent with the list |
| `nextDropAt` | long game time; unset while the list is empty | saved with the list |
| part layout column `walkable` | boolean per section | F2.1 part layout table: true for the two torso sections only |
Pure rules: `BackRules` (open, flank pick), `SectionPush` (pick, guard, vector), `StuckArrowList` (add, evict, drop catch-up). Final utility classes or records; the list is an immutable record replaced on change.

#### 1. Standing on a back (N34)
**In game.** A keeper jumps onto a still Triceratops and stands on its back. When the animal starts to walk, the back stops holding the keeper, who slides off the nearer flank and lands beside it. A keeper who walks into the animal's side or stands under a Brachiosaurus passes through as today.
```
Server, every tick (in the existing movement tick, no scan):
  qualifies = alive, not dying, not ridden, onGround, waterMode != SWIM (D15), standing (not lying awake or
              asleep, F2.0 Resting; not downed, D12 downed flag),
              BodyMass.currentKg(animal) ≥ stand_min_mass_kg (D14; N34 follow-up)
  still     = horizontal ground speed < 0.015 blocks/tick (MovementGait.MOVING_SPEED), |vy| < 0.01 (not falling
              or sliding), yaw change ≤ 2°/tick, and the move control has no operation (move, REVERSE, jump)
              and no turn intent
  stillSince = still ? (stillSince or now) : unset
  open = qualifies AND still AND now − stillSince ≥ open_delay_ticks
  Close before motion: on the tick a move or turn intent, a lie-down (F2.0 Resting or sleep) or a D12 collapse
  starts while BACK_OPEN is set, BACK_OPEN is cleared and the move or pose change starts on the next tick, so a
  moving or lowering back never carries a player. Standing up again opens it after open_delay_ticks of stillness.
  BACK_OPEN changes → set synced data (one packet per change).
Both sides: a walkable part's canBeCollidedWith(mover) is true only while BACK_OPEN, mover is a Player that is not
  a spectator, not flying, not fall-flying, not riding, AND mover's box bottom ≥ the part's box top − 0.01. Vanilla
  collides with the part's whole box (EntityGetter.java:54-69, Entity.java:2358-2364); the last test makes it
  one-way, so it holds only a player already above the back: sides and underside stay open.
Server contact: standers is rebuilt every tick: for an open animal, each server player within its union box + 2
  blocks that passes the same player filters as the collision (not a spectator, not flying, not fall-flying,
  not riding) AND whose last server move had verticalCollisionBelow AND whose box bottom is within 0.01 of a
  walkable part's top AND overlaps that part horizontally → standers. A player without that support this tick
  (hovering in the gap, flying, riding, walked off) is not in it. Vanilla's floating check reads the previous
  verticalCollisionBelow and noBlocksAround, which reads blocks only (ServerGamePacketListenerImpl.java:524-527,
  1135-1171), so a still player on a back would read as floating. A common mixin on noBlocksAround returns false
  for a player in some animal's standers of this tick (both loaders; verify the target at build).
Release (server): BACK_OPEN goes false → for each stander of the last open tick, BackRules.flankClear(player, side) on the nearer flank
  (perpendicular to the body yaw, side of the player's offset), else the other flank: sweep the player's box
  sideways, every 0.25 block, until it clears the animal's union box by 0.1; refused when the swept box collides
  with a block or touches a fence-like, fire, lava, cactus, powder snow or no_push_into cell (rule 2's list), or
  when the first collision surface under the cleared box is lava, fire or none (void). Any drop height passes:
  the fall from back height is a normal fall. Pass → a slide of slide_speed toward that flank; none passes → no
  slide (the player drops through the non-solid body to the ground under it). The push goes to the client as
  vanilla knockback does (velocity set and marked hurt: one motion packet). Then normal gravity, vanilla
  fall-distance accumulation and normal fall damage (N34 follow-up).
No fence rule: a back beside a fence opens as anywhere else (N34 follow-up).
Never: other mobs stand on backs (only players collide); the main box and non-walkable parts stay non-solid.
```
- Values: 1-block margin and 10-tick hold in the mod (`FaunaMultipartComponent.java:177-185, 215-231`) are not needed here (the flag does not depend on a player above); open delay 10 ticks, 2° per tick, slide 0.3 blocks/tick, 0.01 contact tolerance, 0.1 flank clearance Nublar's own.
- Tests: GameTest, a still adult Triceratops: a test player placed above its torso lands on it and stays 100 ticks and is in `standers`. The animal walks → `BACK_OPEN` false before its first moving tick (the player is carried ≤ 0.01 blocks); the player ends on the ground within 40 ticks, beside the body. Beside a Low Security fence on the near flank, the slide goes to the far flank. Release on level ground with a real test player (an adult Triceratops and an adult Brachiosaurus, flat floor): the slide goes to the nearer flank (the fall from back height is allowed); a 3-high stone wall 0.5 block beside the nearer flank → the far flank; walls on both flanks → no slide, the player drops through to the floor under the body; fall distance accumulates as vanilla. The same Triceratops lies down (F2.0 Resting) → `BACK_OPEN` false before its pose changes and the stander slides off; it stands up and is still for 10 ticks → open again; asleep or downed (D12) it never opens. `standers`: a test player held each tick 0.03 above the back with no vertical collision, a flying player and a player riding a horse over the back are never in it; a player who walks off the edge leaves it on that tick, and only then does vanilla's floating check count again. A player walking into the torso's side and a player jumping up under a Brachiosaurus belly pass through. A Triceratops dropped from 3 blocks and one sliding after a hit do not open. A Velociraptor and a Triceratops hatchling never open. A still young Triceratops at size ratio 0.69 (2,280 kg) does not open, at 0.71 (2,484 kg) it does. A zombie dropped on the open back falls through. Unit: with a pack that sets the heavy class mass to 3,000 kg, the line stays at 2,400 (a 2,500 kg Triceratops opens); `stand_min_mass_kg` 3,000 closes it. Client GameTest (hidden desktop, a real client, the server's flight setting off): the player stands on a Brachiosaurus back 200 ticks (past vanilla's 80-tick floating limit) with no kick and no rubber-band; jumps and lands on it again; walks off the edge and falls; changes dimension while on it → no longer a stander. Client GameTest, fence crossing (separate from the forced-release fixture): a still adult Triceratops beside a Low Security fence; the real test player walks from its open back across the fence and lands on the far side; the crossing succeeds and `BACK_OPEN` stays true throughout. GameTest: a test player who slides off a still adult Brachiosaurus when it starts to walk takes the vanilla fall damage for its measured fall distance (± 0.5 health).
- Cost: per animal per tick a few compares; per open animal ≤ players-online tests per tick; one packet per open or close. Collision work only for players above an open back.

#### 2. Section push (N35)
**In game.** A Brachiosaurus that turns its long tail near a keeper nudges the keeper aside instead of passing through. Chickens by a Triceratops's legs get edged away, also when a chicken walks into the leg of a standing Triceratops. A herd of Gallimimus walking in a column keeps its spacing as today, and nobody is ever pushed into a live fence or off a cliff.
```
Dinosaur.pushEntities: super.pushEntities() first, unchanged: vanilla's main-box push, both ways, and entity
  cramming (LivingEntity.java:3203-3225, Entity.java:1863-1888). F2.5 relies on it ("Vanilla pushing keeps bodies
  apart", BL F2.5 Paths and stuck). Parts are never pushable and never push (isPushable false), so no vanilla push
  reaches a part. Section push owns only pairs whose main boxes do not touch this step: one impulse owner per pair.
Server, a contact pass per level every push_period_ticks, spread over the ticks by chunk-section hash:
  each tick, the sections holding parts (F2.1 part buckets) that are due this tick by their hash are processed;
    the parts of those sections and of their neighbour sections go into one transient 2-block cell grid, so a
    lookup crosses section seams;
  candidates = per section holding parts, one query for LivingEntity over that section's box grown by 2 blocks,
    kept when its owner is this section (owner = the section of the candidate's position if it holds parts,
    else the lowest-keyed section holding parts whose grown box contains that position): each candidate is
    visited once per pass. Kept when an animal: a Project Nublar dinosaur, or a vanilla entity whose type's
    MobCategory is CREATURE, AMBIENT, AXOLOTLS, WATER_CREATURE, WATER_AMBIENT or UNDERGROUND_WATER_CREATURE (bats
    and fish included); never an `Enemy`, a player (client rule below), a part, riding or a spectator. Kept when
    small: c's height (BodyMass.heightBlocks(c) for a dinosaur, else its box height) and box width each ≤
    push_small_ratio × BodyMass.heightBlocks(pusher) (the box-relative idea
    of D535's swallow rule; dinosaur young, the pusher's own young and its herd mates included);
  for each candidate c: the parts in the grid cells c's box grown by push_margin covers, skipping c's own parts
    and parts whose parent's main box touches c (vanilla owns that pair), at most 64 part box tests per
    candidate per pass (a constant), nearest cells first (the rest skipped this pass and counted); per parent, the
    one part whose grown box intersects c and whose centre is nearest c's centre (never the main box, never the
    first found); one push per parent per candidate per pass.
  This covers a moving body and a still body that a moving candidate walks into.
Client, every tick: candidates = the local player only (vanilla: the client pushes only its local player,
  ClientLevel.java:543-548; player motion is client-owned), against this animal's parts, the same pick.
For each picked pair (push_speed 0: rule 2 is off and nothing below runs): u = horizontal (c − centre of the
  part); |u| < 1e-4 (centres coincide) → u = the parent's right side (perpendicular to its body yaw), and if the
  guard refuses that, its left side. v = u per axis × min(1, 1 ÷ |u|) × push_speed
  guard(c, v) → c.push(v) — never the pusher (one-way), never vertical.
guard(c, v) (server for animals, client for the local player):
  d = (c's current horizontal velocity + v) ÷ (1 − k), where k = c's horizontal keep factor this tick in vanilla
  travel (LivingEntity.java:2448-2476): on ground the block friction under it × 0.91 (0.546 on ordinary ground,
  0.892 on ice), in the air 0.91, in water its travel's water drag (0.8, a fish 0.9, AbstractFish.java:105-108);
  k at most 0.95. At least 0.5 blocks along v. Because d starts from c's current velocity, a residue from
  earlier nudges is checked again on every push. Sweep c's box from where it is to where d puts it, sampled
  every 0.25 blocks. Refuse when any block cell the swept box touches is fence-like (D387 test, electric posts and wire on the raw state, gates in any
  state), fire, lava, cactus, powder snow or in tag projectnublar:no_push_into, or when the ground under any sample
  centre is more than 1 block below c's feet (no push off a ledge, none into the void).
```
- Values: margin 0.2 blocks and 0.05 blocks/tick per axis × min(1, 1/distance), once per target per pass (`FaunaMultipartComponent.java:233-262`); period 4 ticks for animals Nublar's own (players every tick, as vanilla); 2-block cells, 0.25-block samples, 64 part box tests per candidate per pass, keep factor cap 0.95 Nublar's own; keep factors from vanilla travel (ground 0.6 × 0.91 = 0.546, ice 0.98 × 0.91, air 0.91, water 0.8, fish 0.9).
- Player pushes stay client-side as vanilla's are: the server does not compute or check them (a push only moves the pushed player, so ignoring it gains nothing). The client uses the server's values (server config, below).
- Tests: Unit `SectionPushTest`: a target touching three sections gets one push, from the part nearest its centre; a target touching the main box gets none from section push; the vector never passes 0.05 per axis; a target with a lava block 0.4 blocks along v gets none; a target already moving 0.1 blocks/tick toward a fence 0.6 blocks away gets none; a diagonal push past a wire cell gets none; a 2-block drop along v gets none; an animal never picks its own parts; a target whose centre coincides with the part centre gets one push of push_speed along the parent's right side, or its left side when the right is refused; push_speed 0 → no vector is computed and no push; a target moving 0.1 toward lava 1.0 block away gets a push on ordinary ground (d 0.33 → 0.5) and none on ice (d 1.39) or in the air (d 1.67). Unit: no_push_into with a misspelled required id → the tag fails to load (logged) and the core checks still refuse lava and a Low Security post; an optional entry for a missing mod block → the tag loads with the rest. GameTest: a chicken beside a walking Triceratops leg moves away and is pushed ≤ 1 time per period; a chicken walking into the tail of a standing Brachiosaurus is pushed; a chicken between a Triceratops and a Low Security fence is not pushed toward the fence; a silverfish and a baby zombie are not pushed; a Triceratops hatchling beside its mother is pushed; a cod beside a wading Triceratops leg and a bat at a Brachiosaurus tail are pushed; a chicken on packed ice beside a walking leg with lava 1.5 blocks away, nudged on every pass for 200 ticks, never enters the lava; a chicken standing on a chunk section seam with one Brachiosaurus's sections on both sides → exactly one impulse per pass (counters: box tests, unique contacts, impulses); 20 adult and 20 young Triceratops packed in one pen with 10 chickens → every candidate ≤ 64 box tests and ≤ 1 impulse per parent per pass; two Gallimimus with no group are each handled once per pass; a herd of 20 Gallimimus in a column: spacing as before (vanilla push kept), 0 section pushes between adults (not small), and cramming still hurts at the game rule's count. GameTest, both entities: a Gallimimus whose main box and leg part both touch a chicken gives one vanilla impulse each way and no section impulse. Client GameTest: the local player at a Brachiosaurus tail tip is nudged once per tick at most and ends on the inside of the fence behind it, also with a diagonal contact and while walking toward the fence; a client whose own TOML holds push_speed 0.1 uses the server's 0.05.
- Cost: server, per pass, per section holding parts: one grid insert per part of it and of its neighbour sections, one LivingEntity query (each candidate kept by its one owner; non-animals and large dinosaurs dropped by a type and size compare), per small candidate ≤ 8 cells and ≤ 64 part box tests. Linear in animals plus candidates; no pair loop. GameTest, cost: 50 and 100 Gallimimus in one pen, 20 chickens, 3 players, 1,200 ticks: counters for candidate visits, pairs after dedup, box tests, still animals touched, and the worst tick; the worst tick at 100 stays ≤ 2.2 × the worst at 50.

#### 3. Stuck arrows (N36)
**In game.** Arrows shot into a Triceratops stay in its flank, neck or leg where they hit and move with that part as it walks. With many arrows in it, they fall out faster; a single arrow stays about half a minute, then drops off.
```
Server, on damage that lands (D30 part B's one parent-side damage event, the same one D485 uses for a wound; it
  carries the forwarding part's section and hit point; damage from the environment has no part and uses the source
  position when there is one, else the lowest leg; one accepted hit is counted once: one wound record, one strain add):
  cap = arrow_max (read now). cap > 0, direct entity an AbstractArrow (arrow, spectral, tipped), not a trident,
  pierce level 0 (a Piercing arrow leaves none), the animal not dying after the hit → add (near-layout section,
  the arrow's position in that section's rest frame and its motion direction there, both in unscaled model units
  (÷ the animal's model render scale: the F2.2 render scale, which carries the render offset, Velociraptor 0.6,
  and D14's sizeRatio; never the raw `scale` attribute, which legacy mode leaves at 1), kind normal | spectral |
  tipped).
  Section: the hit part's own section in the near layout. A far-layout part stands for several sections (D485):
  the point goes through that part's baked rest transform into model space, and the section among those it
  replaces whose baked rest box holds the point, else the nearest one (ties: lowest section index), is stored
  with the point in its own rest frame. So the stored frame never depends on the layout in use.
  A hit that leaves a stuck arrow stores no D485 wound record (D30 part B).
  Insert: first the drop catch-up below at the old count; then while size ≥ cap remove the oldest; append (its
  insert number is firstArrowSeq + its index); nextDropAt = list was empty ? now + interval(1) :
  min(nextDropAt, now + interval(new count)), so a burst only shortens the wait from now on. Mark dirty.
Drop, checked every 20 ticks phased by entity id (≤ 19 ticks late against intervals ≥ 120) and once on load:
  while list not empty and now ≥ nextDropAt: remove the oldest (firstArrowSeq + 1); nextDropAt += interval(count
  after the removal); mark dirty. Empty → nextDropAt unset.
Load: decode refuses > 24 entries; trim the oldest beyond the current cap (0 clears); then the drop catch-up.
  A cap lowered by a config reload trims at the animal's next drop check.
Send: dirty → one packet with the whole list and firstArrowSeq at the end of the server tick (hits in one tick
  send once); start tracking → one snapshot, only when the list is not empty. Nothing is sent once the animal
  is dying.
Arrow item: the arrow is discarded on hit as vanilla does for pierce 0 (AbstractArrow.java:494-496); nothing
  spawns, so the list is never ammunition. Vanilla's arrow count (AbstractArrow.java:461-468) stays as vanilla keeps
  it; only AvatarRenderer draws it (ArrowLayer), so a dinosaur shows one arrow per lodged hit.
Death: the list goes with the animal; the carcass (`CarcassEntity`, a plain entity, BL:3632) draws none.
Client: StuckArrowLayer, a GeckoLib 5 GeoRenderLayer in the F2.3 code-layer order after the skin and wound layers.
  The list goes into the render state through a GeckoLib data ticket (the renderer never reads the entity).
  Per arrow, once per list change or detail switch: from the rest-pose model, the ray from the stored point along
  the stored direction, among the bones of the stored section, picks the nearest hit that passes D485's
  visible-skin checks (a face part not hidden inside another cube, an opaque skin texel at the hit point); no
  such hit → the nearest point on a visible face of those bones to the stored point (ties: lowest bone index,
  then cube, then face order) → (bone, point on that face). addPerBoneRender (the hook GeckoLib's own BlockAndItemGeoLayer uses) on
  that bone: draw vanilla net.minecraft.client.model.object.projectile.ArrowModel with the vanilla arrow, spectral
  or tipped texture, through a vanilla entity cutout render type. Shaft half inside the skin (start value).
  Drawn within arrow_render_distance only. No own shader.
  Fall-off (client only): on a list packet for a live, tracked animal, each old entry whose insert number is
  below the new firstArrowSeq left the list (drop or eviction) and is drawn from its last posed point, falling
  under gravity 0.05 per tick, for up to 20 ticks or until it reaches the ground, then gone; no entity, no
  item, nothing sent. A snapshot at the start of tracking, the animal dying, and the end of tracking replace or
  clear the client list with no fall-off.
```
- Values: 24 cap, tridents and piercing arrows excluded, oldest dropped first, interval 20 × max(1, 30 − count) ticks: one arrow 580 ticks, 24 arrows one per 120 ticks (`StuckArrows.java:23-37, 70-72, 99-105`); timers in game time here, not tick count; 20-tick check and 20-tick fall-off Nublar's own; fall-off gravity 0.05 per tick (vanilla arrow, `AbstractArrow.getDefaultGravity`).
- Tests: Unit `StuckArrowListTest`: the 25th arrow evicts the first; with cap 3 the 4th evicts the first; cap 0 adds nothing; drop interval at 1 and 24 arrows = 580 and 120; a hit every 100 ticks never delays the first drop past the first hit + 580; late burst: 1 arrow at tick 0, then 23 more at tick 500 → no drop before 580, exactly one at 580, the next at 720 (580 + interval(23)), and the same schedule after a save and load at tick 510; a load 1,600 ticks after a list of 5 was given nextDropAt + 500 removes 3 (due at + 500, + 1,020, + 1,560) and keeps 2; insert numbers: two identical hits (same point, direction, kind) at cap 1 → the second packet's firstArrowSeq is one higher, so the client drops exactly one arrow; a saved list of 10 loads as 4 under cap 4; codec round trip keeps every field; a decode with 25 entries is refused. GameTest: 3 arrows into a Triceratops leg, flank and tail → 3 entries with the right near-layout sections and 0 D485 wound records; the same 3 hits while the server uses the far layout → the same 3 sections; a trident and a Piercing I arrow → none; a lethal arrow → no entry and no list packet after the death; after 580 ticks (+ ≤ 19) with 1 arrow it is gone; save and reload keep the list and nextDropAt; 3 hits in one tick → 1 packet; a late tracker gets 1 snapshot, a tracker of an animal with none gets none. GameTest, no ammunition: for ordinary, Infinity, creative and Piercing shots, the player's arrows and the item entities in the area are the same after expiry, eviction, death and reload as right after the shots. Client GameTest: an arrow in a walking Triceratops leg moves with the leg bone (its screen position follows the bone across 20 ticks); far layout: `arrow_render_distance` 64, the player goes beyond 64 + the D326 gap so the server switches to the far layout, then comes back to 62 blocks (inside 64, still in the gap) → the test asserts the far layout is in use and the tail-tip arrow is drawn at the tip bone (within 0.1 block of its posed point) while the tail bends, and still against a fixed world marker while the animal stands; then closer than 64 − the gap → near layout, the arrow on the same bone and face point; after the animal grows from 0.5 to 0.9, the same; a client joining later sees the same arrows; a dropped arrow is drawn below its last point for ≤ 20 ticks, then not drawn, and no arrow item entity appears; two identical hits at cap 1 → one fall-off; a lethal arrow and an animal leaving tracking → no fall-off drawn. Client unit, face pick: a ray through a hollow merged section (no cube on the ray) → the nearest visible face point; overlapping cubes → the outer face, never the face inside the other cube; a face whose texel at the hit is clear → the next visible hit along the ray.
- Cost: an event per arrow hit; per animal with arrows one compare per 20 ticks: 100 compares per 20 ticks at 100 animals, 5 per tick on average and, since the phase is entity id mod 20, up to 100 on one tick when every id shares a residue (one long compare each); per change one packet of ≤ 24 × 10 bytes + entity id, count and firstArrowSeq (≤ 255 bytes plus the payload id) to each tracker. Client: one ray pick per arrow per list change; ≤ 24 small models per animal in range; at 100 animals in view within 32 blocks that is ≤ 2,400 arrow models only if every animal is full. GameTest, cost: 100 animals with arrows, between deadlines → no list change; consecutive ids → 5 compares on every tick; ids all ≡ 0 mod 20 → 100 compares on one tick in 20 and 0 on the others; 100 per 20 ticks in both.

**Data and config keys** (TOML server, section `contact`, synced to clients by the config loader as `processor.base_run_time_ticks` is, BL:543; out of range clamps):
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `contact.stand_min_mass_kg` | double | 100..100,000 | 2,400 | clamp; its own line: a change to the heavy class mass (D14) does not move it |
| `contact.stand_open_delay_ticks`, `.slide_speed` | int, double | 0..100, 0..1 | 10, 0.3 | clamp |
| `contact.push_margin`, `.push_speed` | double | 0..0.5, 0..0.1 | 0.2, 0.05 | clamp; push_speed 0 turns rule 2 off |
| `contact.push_period_ticks`, `.push_small_ratio` | int, double | 1..20, 0.1..1 | 4, 0.5 | clamp |
| `contact.arrow_max` | int | 0..24 | 24 | clamp; 0 turns rule 3 off and clears lists on load |
| client TOML `render.arrow_render_distance` | int | 8..64 | 32 | clamp |
Block tag `projectnublar:no_push_into` (magma block, sweet berry bush, wither rose): an extension only; the core guard checks are code and do not depend on it. A vanilla id is a required entry (a misspelling fails this tag only, logged as vanilla does, TagLoader.java:76-110); an id from another mod is written `"required": false` and skipped when missing (TagEntry.java:59-76). The part layout table gets the `walkable` column (bake input, F2.1 part B).

**Cost at 100 animals and 5 players.** Standing: O(1) per animal per tick plus ≤ 5 player tests per open animal. Push: one pass per level per period, linear in animals plus small candidates, measured by the cost GameTest; ≤ 100 one-player tests per client. Arrows: work on hits, 5 compares per tick on average (100 per 20 ticks, peak 100 on one tick with skewed ids), and on drops. No loop over herd pairs: nothing grows with the square of the herd.

**Do not copy.**
- The mod scans every player in the level for every body every tick to decide standing (`FaunaMultipartComponent.java:187-212`): here one synced flag from the animal's own stillness.
- The mod's stuck arrows go on a random cube face from a seed, not where they hit (`StuckArrows.java:23-37`, `StuckArrowLayer.java:74-83`): here the hit point in the part's rest frame.
- The mod syncs arrows as a whole CompoundTag in entity data and drops by `tickCount` phase (`StuckArrows.java:88-89, 102`): here a compact record list, one packet per change, and a game-time anchor.
- The mod's push has no guard against fences or ledges (`FaunaMultipartComponent.java:233-247`): here a guard per target.

**Art needed.** None. Vanilla arrow model and textures.

### D18. Attention: food look and approach, newcomer look, touch look
Package: F2.6 (N2, N12), F2.5 part A (N4); all three write the look of the F2.0 CORE behaviour. Serves: D163, D286, D287, D6 part A, D1 part G, D11, D496 (inputs unchanged); D26 part C (its NEED_CUE look kind). Decided (lead, 2026-12-08):
- N2: a hungry, calm animal turns its head to food a nearby player holds and walks up to be fed (look and approach). Adds to D287.
- N4: herd members near a newcomer look at it once when it joins. Nothing is saved. New.
- N12: an empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks. No trust. New.
- N2 follow-up (lead, 2026-12-09): "somewhere in between one and every": at most `attention.walkers_per_player` animals walk up to one player at once; the other eligible animals keep looking. The lead confirmed 3 as the start value (config, 1 to 16).
- N2 follow-up (lead, 2026-12-09): a player's held food ranks after feeders and before diet blocks among the F2.4 food sources: a grazing animal walks to the keeper; one with a reachable dropped item, carcass or feeder eats that. The four decided sources keep their order.
Still open: none.

**What the plan already has.** `DinosaurLookAtTarget` (built, CORE, `Dinosaur.java:1192`) turns the vanilla head yaw and pitch toward `LOOK_TARGET` and stops while resting, drinking or dying. That is server state only: the renderer has no head bone pass (`DinosaurRenderer.java:43-46`), so a look shows on screen only once the F2.3 head-look layer (planned, BL "Head look") spreads that yaw and pitch over the neck. F2.0 has the idle act "look at a mate or a still player within 8 blocks" (`behaviour.look_at_player_radius` 8); `look_at_player` is false for the three carnivores until F2.6 detection fires (BL F2.0). This design adds three short look writers and one FEED walk. No clip and no sound.

**In game.** A keeper holds wheat by the Triceratops pen: two hungry Triceratops turn their heads and walk up; each stops where the keeper can reach it and waits. The keeper feeds one; the other keeps waiting. With six hungry Gallimimus at the fence, three walk up and the other three only look, until one of the three is fed or leaves. A stranger who stands with wheat sees a hungry Gallimimus come to the edge of its flight distance and stop; the stranger crouches and it comes the rest of the way. When a new Gallimimus joins a herd, the mates near it glance at it one after another for 2 s, also those lying awake. A keeper who knows a raptor clicks it with an empty hand: it turns its head to them.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `LOOK_TARGET` | vanilla memory, written with an expiry | server memory (existing) |
| `attention` | (kind, target entity id, the tracker object written, until long) or empty | field on the animal, not saved |
| `pendingNewcomerLooks` | ≤ 5 entries (newcomer id, joinAt long, notBefore long); a full queue refuses a new entry | field on the animal, not saved |
| approach run | (runId long, holder UUID, stop kind FEED / EDGE, standPoint or none, lastPathAt long, lastPathPos, lastSeenAt long, waitStart long or unset, ≤ 1 queued path request (runId, holder, destination)) | fields on `ApproachFoodHolder`, not saved; runId from a per-animal counter |
| `blockedHolders` | ≤ 2 entries (player UUID, until long), oldest out | field on the animal, not saved |
| `FoodAttention` | per level: player UUID → ≤ `walkers_per_player` leases (animal UUID, until long, stand point or none); the live leases are the walker count | server, not saved; a player's entry removed on logout, dimension change, level unload; a lease removed on its animal's removal |
| `FOOD_APPROACH_COOLDOWN` | unit memory, expiry `approach_cooldown_ticks` | server memory |
| `touchLookUntil` | long game time; 0 = none | saved on the animal (NBT `TouchLookUntil`) |
`AttentionKind` is an enum with an explicit priority (never `ordinal()`): NEED_CUE (D26 part C) > TOUCH > FOOD > NEWCOMER. `look` returns the enum `LookResult` STARTED, BUSY or TARGET_GONE. Eligibility rules sit in a pure `AttentionRules` class. "Calm": the food look and approach use D6's feed gate (stress < 20, D287); the touch look uses the CALM stress band (FS "Stress bands": under `stress_threshold` − 20, 0 to 29 at the default 50), as N12 gives no trust.

**Update.**
```
A. Look writer (all kinds). look(a, kind, target, ticks) -> LookResult:
   First, on every call: a.attention set and (expired, or LOOK_TARGET no longer holds the very tracker object
     a.attention wrote, reference compare) -> clear a.attention.
   TARGET_GONE: target removed, dead or in another level.
   BUSY (may pass later): a asleep, drinking, dying, downed (D12), in AVOID, FIGHT or HUNT, or in a threat
     display; LOOK_TARGET set by another writer (a feeder, water or food walk, a contest face-off, a D10 noise
     glance); a.attention owned by a kind of higher priority.
   Lying awake is no veto: the stopIf of DinosaurLookAtTarget (Dinosaur.java:1192, stops while resting) lets a
     tracker owned by a.attention run while the animal lies awake; the head turns, the body stays down.
   STARTED: t = new EntityTracker(target, true); LOOK_TARGET = t with expiry ticks; a.attention = (kind, target,
     t, now + ticks). A refresh of the same kind and target, while owned, rewrites the expiry of t only.
   Callers start a cooldown, lease or walk only on STARTED. A newcomer queue entry (part D) is admitted apart
   from look: it stays on BUSY and drops on TARGET_GONE.
B. Food look (N2). F2.6 player sensor, every 20 ticks, first due phased by id. Players read: those within
   max(food_look_radius, approach_radius), and the holder of a's running approach up to approach_give_up. For
   each with sees(a, p) (D10): the running approach's holder gets lastSeenAt = now. A species with
   `look_at_player` false also needs a live awareness episode in which a D10 roll noticed p (BL F2.0; sees()
   alone is not a notice):
     offer(a, p) = the hand that a real click of p on a would feed from, as a dry run with no write. Vanilla tries
       the main hand, then the off hand only when the main hand's interaction and use both pass (26.2
       Minecraft.java:1695-1747):
       - main hand holds an item in a dinosaur diet: D6 part A answers the click (it passes only at its steps 0
         and 1) -> the main hand if wouldAccept, else none (a refused main hand blocks the off hand);
       - main hand empty: part E answers; it passes to the off hand only for a non-owner with an item there
         (case 3) -> the off hand if p is not the owner and wouldAccept, else none (the owner's click is D496's);
       - main hand holds any other item: none (its own vanilla use can take the click).
     wouldAccept(a, p, stack) = FeedResolver.wouldAccept: D6 part A steps 1 to 5 as a dry run (in a dinosaur
       diet; stress < 20; in this species' diet with a diet value > 0, G21a; its refused food only in URGENT or
       HARMFUL; hunger <= 0.75; no animal-wide feed cooldown). D6 step 0 (owner care of a downed animal) stays a
       feed-only path: a downed animal gets no attention (part A).
     eligible(a, p) = a awake, not downed, not in AVOID/FIGHT/HUNT, offer(a, p) exists.
   Glance: the nearest eligible p within food_look_radius, look or refresh (FOOD, p, look_ticks). A running
   approach looks at its holder at any distance up to approach_give_up.
C. Approach (N2). `ApproachFoodHolder`, a FEED behaviour ranked after feeders and before diet blocks among the
   F2.4 food sources (N2 follow-up; "the first source with a reachable target wins"). Holder: the nearest
   eligible p within approach_radius that is not in blockedHolders and whose FoodAttention entry holds fewer than
   walkers_per_player live (not expired) leases, or one of a's. Any species, any age (hatchlings need feeding,
   BL F2.0 Babies).
   line(a, p) = the distance at which D1 part G would start a warning or a flee for p now: x.r after D492's
     hungry factor, or the notice range in D102's aggressive standing branch; x = ReactionRule.resolve(a, p).
   standPoint(a, p) (FEED only): 8 points round p, every 45°, at box gap approach_min_gap + 0.5 from p's box,
     at the height BodyFit.standY gives from p's feet. A point passes when: a's box fits there; the box gap to p
     is >= approach_min_gap; p.isWithinEntityInteractionRange(box, 0) holds for one of a's hit-part boxes there
     (the main box until F2.1 parts exist); a block clip from p's eyes to the nearest point of that box
     (ClipContext.Block.OUTLINE, as vanilla's crosshair pick, Entity.pick) meets no block; and the box keeps
     (w_a + w_o)/2 + 0.5 from every other live lease's stand point of p. The passing point nearest a; worked out
     again with each path request.
   Start, all true:
   - x exempt (owner, keeper line, D287) -> stop kind FEED, and standPoint(a, p) exists; not exempt -> EDGE,
     and p is farther than line(a, p) + approach_edge_margin;
   - ladder: REST not running; a tame on "stay" may go and returns to its saved spot after (D108, as for food
     and water); on a journey, the shared journey-detour test allows it: HerdNeeds.mayLeaveForNeeds, the start
     test of the feeder, water and food-item walks (Dinosaur.java:1196-1199; BL F2.5: a member, the leader
     too, steps off a journey for food only below 25 %, URGENT or HARMFUL);
   - no FOOD_APPROACH_COOLDOWN; look or refresh (FOOD, p, look_ticks) is STARTED; then add a's lease
     (a, now + 40, standPoint) to p's entry, re-checking the count in the same call (game thread, so no two
     take the last); runId = the next counter value.
   runFor(approach_max_ticks). shouldKeepRunning, each tick: p online, same level, alive; eligible(a, p); the
   journey-detour test; a's lease still in p's entry (refreshed to now + 40; only a's own lease is touched); no
   higher activity; p within approach_give_up; lastSeenAt within 40 ticks; x resolved again: not exempt while p
   is within line(a, p) -> end in this tick (D1 part G then warns or flees); else the stop kind follows the
   exemption (p crouches with food -> FEED; p stands up -> EDGE). FOOD look refreshed every 20 ticks.
   Better source: every 20 ticks the F2.4 source picker runs its own test for the sources ranked above held
   food (dropped item, carcass, feeder); one reachable -> end (no cooldown), and FEED takes that source.
   Leases: an expired lease drops on any read of p's entry. A cap change (config reload) trims every entry at
   once to the new cap, keeping the earliest leases; a walker whose lease is gone ends at its next
   shouldKeepRunning (navigation stopped, it goes back to looking, no cooldown). A walker the server skips does
   not move (its navigation ticks with it), so a slot freed by expiry never gives two moving walkers.
   Path: to standPoint (FEED) or toward p (EDGE), when none is live or p moved > 2 blocks since lastPathPos, at
   most once per 20 ticks, through the need-walk budget. One request per run waits at most: a newer one
   replaces it. A result is used only while the run with that runId, holder and destination is live, else it is
   dropped; an end cancels the run's waiting request. A budget refusal stays queued and the run goes on. No
   path, no passing standPoint, or a path whose end cannot meet the stop, is a path failure.
   Step guard, each tick: a step that would bring the box gap to p under approach_min_gap (FEED), or p within
   line(a, p) (EDGE), is not taken: a stops steering and waits. A player who closes in is never pushed.
   FEED stop: at a's box, the standPoint tests (range, gap, clear clip) hold; face p, wait.
   EDGE stop: line(a, p) < p's distance (as D1 part G measures it) <= line(a, p) + approach_edge_margin; face
   p, wait.
   End (stop): remove a's own lease from p's entry (never another's); cancel its waiting path request; clear
   WALK_TARGET if this behaviour wrote it; a stay tame walks back to its spot. FOOD_APPROACH_COOLDOWN is set by
   every end except: an accepted feed, a path failure, a better source, a lease taken away. A path failure puts
   (p, now + approach_cooldown_ticks) in blockedHolders instead, so the next start (≤ 20 ticks) may take
   another holder or a lower source. Ends: an accepted D6 feed of a; eligible false; the journey-detour test
   false; not exempt with p within line(a, p) (as decided: D287 "any other act"); give-up distance or 40 ticks
   unseen; a higher activity; a better source; the lease gone; path failure; approach_wait_ticks at a stop with
   no feed; approach_max_ticks. No end changes stress, trust or fear.
D. Newcomer look (N4). After each successful GroupManager change, one join event (entrants, residents), residents =
   the target group's members before the change: tryJoin -> ({joiner}, members); tryMerge -> (moved members,
   `into`'s members before the move); create -> two events, each founder the resident of the other. JoinGroup's
   roam-free join (D11) uses tryJoin; D20 part F uses GroupManager.transfer -> ({newcomer}, members), which
   fires once and only on success. Each event is handled once, in its tick; a later rejoin is a new event.
   Match: the entrants are put in a 2-D grid of newcomer_radius cells (one pass). For each resident m, awake
   and not downed (lying awake counts): n = the nearest entrant within newcomer_radius of m among the 9 cells
   round m, reading at most newcomer_scan_max entrants; none -> skip. Queue (n, joinAt = now, notBefore = now +
   (m.id mod 20)) unless n is already queued; a full queue refuses the new entry, never an older one.
   CORE, each tick, the head entry with notBefore <= now, while m's own NEWCOMER look is not running: n removed,
   in another level, out of m's group, beyond newcomer_radius, or not seen (sees(m, n)) -> the entry drops;
   else look(m, NEWCOMER, n, look_ticks): STARTED -> the entry leaves and the next entry's notBefore becomes at
   least now + look_ticks (each look holds its full time from its own start); BUSY -> it stays for the next
   tick; TARGET_GONE -> it drops. An entry drops at joinAt + newcomer_window. A reload drops the queue.
E. Touch look (N12). Server, vanilla entity interaction, a MAIN_HAND message with an empty main hand, one per
   player per animal per tick (the D11 guard). touchLook(a, p): eligible when a is awake (lying awake counts),
   not downed, in the CALM stress band, not in AVOID/FIGHT/HUNT, not in a threat display, D6 KNOWS_YOU holds for
   p (familiarity >= 50, trust >= 50, fear < 10) and now >= a.touchLookUntil. Then if look(a, TOUCH, p,
   look_ticks) is STARTED: touchLookUntil = now + touch_cooldown_ticks. No trust, familiarity, fear or stress
   change on any path.
   1 owner: D11 (sneak-use, plain use while armed) and the D496 order cycle run unchanged; when their step
     accepts the use (no failure message), touchLook(a, p) also runs. It never changes their result. Except:
     a downed (D12) and the off hand holds an item -> PASS, so the off-hand message reaches D6 step 0.
   2 non-owner, sneaking or not, off hand empty: touchLook(a, p); SUCCESS when it looked, else PASS.
   3 non-owner, an item in the off hand: PASS, no touch; the off-hand message that follows acts (D6 feed, or
     vanilla).
   Client prediction (it decides whether vanilla `Minecraft.startUseItem` sends the off-hand message): an empty
   main hand on a dinosaur returns CONSUME when the off hand is empty, or when the local player is the synced
   owner and the synced downed flag (D12) is off (one act per click, D434); else PASS.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Food look radius | 8 | blocks | Who glances at the bucket | BL F2.0 `look_at_player_radius` 8; the mod adds offers from every visible holder (Perception.java:59) |
| Look hold | 40, refreshed per 20-tick pass | ticks | A glance, not a stare | Nublar's own; the mod notes a look every 60 ticks at standoff (SniffHandoff.java:45) |
| Calm | food: stress < 20; touch: CALM band (< threshold − 20) | points | Food: same line as hand feeding; touch: the calm face the player sees | D287, D1 part A; FS "Stress bands" |
| Approach radius, give-up | 8, 10 | blocks | Only a near animal walks over | Nublar's own |
| Feed stop, minimum gap, stand points | vanilla entity interaction range from the player's eyes to a part box (3), never closer than 1.0; 8 points at gap 1.5, 45° apart | blocks | Stops where the hand reaches, never pushes, never across a fence | `Player.isWithinEntityInteractionRange` (26.2 `Player.java:1979-1985`), `Entity.pick` (OUTLINE clip); gap and points Nublar's own; the mod stops at max(4, 0.8 × personal space, 0.3 × sight × guardedness), easing to 4 with trust (Crowding.java:43-48, CrowdingTuning.java:9-13), arrived within standoff + 0.25, + 0.5 once asking (Solicit.java:57) |
| Edge margin | 1.0 | blocks beyond the D1 line (D102 notice range, D492 included) | A stranger is met at the edge, not warned | Nublar's own |
| Approach speed | 0.6 | speed setting | A slow, readable walk | herd graze walk (`FollowFormation.java:51`); the mod walks at pace 0.3 (Solicit.java:66) |
| Wait at the stop, longest walk, cooldown | 200, 600, 1,200 | ticks | No begging loop | Nublar's own |
| Newcomer look radius, entrants read, queue, window | 16, 8, 5, 200 | blocks, entrants, entries, ticks | Nearby mates only; a merge costs one look per resident; 5 looks of 40 fill the window | Nublar's own |
| Touch cooldown | 40 | ticks, never below | Clicking does not spin the head | N12; the mod's pet reach is 6 blocks (PetTuning.java:7), not taken: vanilla reach |
| Knows the player | familiarity 50, trust 50, fear < 10 | points | Same line as the D6 "Knows you" text | D6 |

**Data and config keys.** No species key: `look_at_player` (F2.0) is read as is. TOML, server; out-of-range values clamp unless stated.
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `attention.food_look_radius`, `.approach_radius` | double | 2..16 | 8, 8 | clamp |
| `attention.approach_give_up` | double | 3..24 | 10 | must exceed `approach_radius`, else radius + 2 |
| `attention.approach_min_gap`, `.approach_edge_margin` | double | 0.5..2.5, 0..4 | 1.0, 1.0 | clamp |
| `attention.approach_speed` | double | 0.2..1.2 | 0.6 | clamp |
| `attention.look_ticks` | int | 10..200 | 40 | clamp |
| `attention.touch_cooldown_ticks` | int | 40..1,200 | 40 | clamp (N12: never below 40) |
| `attention.approach_wait_ticks`, `.approach_max_ticks`, `.approach_cooldown_ticks` | int | 20..1,200, 100..2,400, 0..24,000 | 200, 600, 1,200 | wait < max, else both default |
| `attention.newcomer_radius`, `.newcomer_scan_max` | double, int | 4..32, 1..16 | 16, 8 | clamp |
| `attention.walkers_per_player` | int | 1..16 | 3 | clamp; start value (N2 follow-up); a change trims live leases (part C) |
The newcomer window (200 ticks) and queue (5) are constants.

**Tests.** Each asserts the look or walk first, then the bound. Fixtures set stress, hunger, D1 rows (trust, familiarity, fear), detection and growth; foods are from the species' diet file.
- Unit `AttentionRules`: NEED_CUE beats TOUCH beats FOOD beats NEWCOMER; look() returns BUSY and writes nothing while LOOK_TARGET holds a tracker it did not write, and the same call clears a stale `attention`; TARGET_GONE for a removed target; `wouldAccept` false at hunger 0.8, inside the feed cooldown, at stress 20, for a refused food above URGENT, for a diet item of value 0; `offer`: main hand wheat accepted → main; main hand a refused food and off hand a plain one → none; main empty, off hand wheat, non-owner → off; the same for the owner → none; main hand a sword, off hand wheat → none.
- Client GameTest (hidden desktop): a non-owner clicks a hungry Triceratops with (empty main, wheat off), (refused food main, wheat off), (wheat main), and the owner with (empty main, wheat off) → the feed happens from exactly the hand `offer` named and nothing is fed where it named none; the owner of a downed raptor with (empty main, chicken off) → the D6 step-0 feed.
- GameTest (server state): Triceratops at hunger 0.5, a keeper (D1 known 60, fear 0) holds wheat at 6 blocks → LOOK_TARGET tracks the keeper inside 40 ticks; it walks and stops with `isWithinEntityInteractionRange` true and box gap ≥ 1.0; the hand feed is accepted (+10, plain food, D6); no new walk inside the 2,400-tick feed cooldown.
- Client GameTest, written once the F2.3 head-look layer exists: the same scene → the rendered head bone turns to within 20° of the keeper inside 40 ticks.
- GameTest, reaction types (hunger 0.5, stranger trust 0, familiarity 0, fear 0, noticed): crouching with the species' food → a Gallimimus (apple), a Triceratops (wheat), a Velociraptor (chicken) and a hatchling Triceratops each reach the FEED stop with no warning or flight and accept the feed; standing → each stops at the EDGE stop with the player outside the line, no warning, no flight; the player then crouches → it comes on to the FEED stop. A Triceratops in D102's aggressive mood → its EDGE stop lies outside its notice range. The standing player walks toward an EDGE-stopped Gallimimus → it takes no step closer.
- GameTest: the crouching stranger stands up at the FEED stop → the approach ends in that tick, cooldown set, the D1 warning (Triceratops) or flight (Gallimimus) follows.
- GameTest, fence: keeper A within numeric reach but behind a closed glass pane, keeper B farther and reachable → no stand point on A's side passes; A's path fails and A is blocked; it walks to B within 20 ticks with no FOOD_APPROACH_COOLDOWN, B's click feeds it, and it does not path to A again inside 1,200 ticks.
- GameTest, carnivore notice: a Velociraptor with sees() true and a missed roll for the holder → no look, no walk; after a noticed roll → look and walk.
- GameTest, sources: a hungry Gallimimus with a dropped apple at 3 blocks and a keeper with wheat at 6 → eats the apple; with a reachable feeder and the keeper → eats at the feeder; on grass with no item, carcass or feeder → walks to the keeper. Waiting at the keeper's stop, an apple dropped 3 blocks away → the run ends within 20 ticks, no cooldown, it eats the apple; a path result that arrives after that end is dropped (no walk to the keeper).
- GameTest, ladder: a tame on stay walks to its owner's wheat and back to its saved spot; a leader and a follower, on a roaming and on an urgent journey, at hunger 0.5, 0.2 and 0.0 → the walk starts exactly when `HerdNeeds.mayLeaveForNeeds` allows it and stops in the tick it turns false; a sleeping animal, one at hunger 0.8, at stress 20 → no look, no walk; a hunting raptor → none.
- GameTest, walkers: 6 hungry Gallimimus, one keeper with wheat → all 6 look, exactly 3 walk, each to its own stand point, box gaps between them ≥ the resting gap; one of the 3 is fed → a fourth walks within 20 ticks; a second keeper → up to 3 more walk to that keeper; `walkers_per_player` 1 → exactly 1 walks; 16 → all 6 walk; the cap lowered from 3 to 1 mid-walk → 2 walkers stop at their next tick and look, 1 goes on. An adult Triceratops, a Gallimimus and a hatchling Triceratops walk up, then the keeper steps between them → no box gap to the keeper falls under 1.0 by the animals' own steps. The keeper logs out or changes dimension → every run ends at its next tick and the entry is gone.
- GameTest, lease (`walkers_per_player` 1): the walker's path requests are budget-refused for 80 ticks (budget 0 for the test) → it still runs and holds the lease past 60 ticks; a second animal cannot take it; the walker ends → the second takes it within 20 ticks. The walker's ticks are skipped for 60 ticks → the second takes the expired slot, and the first stops at its next tick without moving.
- GameTest: the keeper walks from 8 to 9 blocks during an approach → it goes on; to 11 blocks → it ends within 20 ticks with cooldown 1,200; a walk waiting 150 ticks at a stop still runs, and ends at 200. `approach_radius` 12, `food_look_radius` 8, keeper at 10 → it walks; with the approach blocked by cooldown, no glance at 10.
- GameTest, ownership: a feeder walk takes LOOK_TARGET during a food glance → the next pass does not overwrite it; a touch refused because the feeder walk owns the look leaves `touchLookUntil` unchanged.
- GameTest, N4: a groupless Gallimimus joins a herd of 8 → each awake resident within 16 blocks that sees it, lying awake included, turns to it once, starts spread over ≤ 20 ticks; one behind a wall or asleep does not; two joiners in the same tick, and two 5 ticks apart → residents look at both, in order, each look held 40 ticks; six joins inside 200 ticks → five looks, the sixth refused, none displaced; a feeder walk holds LOOK_TARGET at the join → the entry waits and the look starts after the walk ends, inside the window; leave and rejoin → a second round; a merge of 3 into 8 → only the 8 residents look, each at a moved member, and the 3 never look at each other; a merge where one moved member is 30 blocks from the other two, next to resident r → r looks at that member; create → each founder looks at the other; a join at world game time 0 is looked at.
- GameTest, N12: familiarity 60, trust 60, fear 0, empty hands, calm raptor → LOOK_TARGET is the player, also when the non-owner crouches; two players click at ticks 0 and 39 → one look; at 40 → a second; save and reload at tick 20, click at 30 → no look. Trust and familiarity after 4,000 ticks of clicks every 10 ticks equal those of a matched control animal with the player present and no clicks. A stranger → nothing. Non-owner with wheat in the off hand on a Triceratops → the D6 feed happens and no touch look; a torch in the off hand → no touch. Owner: a plain click cycles the order (D496) and looks; a sneak-click arms D11 and looks; a failed confirm (recipient too far) → no look.
- GameTest, touch gates (threshold 50): stress 25 (CALM) → it looks; stress 30 (UNEASY) → nothing; asleep → nothing; lying awake → LOOK_TARGET is the player and the head yaw turns while it stays down; a threat display → nothing.
- GameTest, cost: 100 hungry Gallimimus in one herd, 5 players with wheat at the fence for 2,400 ticks → ≥ 1 look and ≥ 1 walk per player first; then ≤ 3 walkers per player at every tick; part C path requests ≤ 1 per walker per 20 ticks, every search inside the need-walk budget, refused ones queued; stand-point work ≤ 8 points per request; a merge of 50 into 50 → ≤ 50 + 8 × 50 distance checks; 0 new packets beyond vanilla head rotation. Timing measured apart.

**Cost.** Part B adds to the existing 20-tick player pass one `sees()` and at most two `wouldAccept` dry runs (resolved diet arrays, F3.3) per player within 8 blocks, plus one `sees()` for an active holder up to 10 blocks: for 100 animals and 5 players, phased by id, ≤ 50 cheap checks per tick on average. Part C: walkers ≤ `walkers_per_player` × players (15 for 5 players at the start value 3), each ≤ 1 path request per 20 ticks, all through the need-walk budget, so search work per tick stays at the budget; per request ≤ 8 stand points (a box fit, a range test, one block clip, ≤ 2 lease gaps each); per walker per tick one `ReactionRule.resolve` and one step guard; every 20 ticks one source-picker test; linear in walkers. Part D: per join event one pass over the entrants into the grid and ≤ 8 distance checks per resident, one `sees()` per queued look at its turn, ≤ 5 queued per animal. Part E: event only. No packet: head yaw and pitch use vanilla sync.

**Do not copy.**
- The mod's begging lifts a bid for a non-edible item the animal asked for by touch to at least 0.35 × (1 − the holder's alarm) (BegDrive.java:40-43, 85-90): here only food the D6 resolver would accept.
- The mod's standoff stops at 4 blocks or more (Crowding.java:46-47), outside hand reach: here the walk ends where the feed can happen.
- The mod's inspection walks up to the stranger and may stalk it (SniffHandoff.java:33-34): here a newcomer gets a look only, with no path.
- The mod's petting needs a 10-tick hold and turns the player's camera (PetTuning.java:4, 11): here one click, and the player's view never moves.

**Art needed.** None. All three use the head look. Build dependency, not art: the look shows on screen only after the F2.3 head-look layer; until then it is server head yaw and pitch only, and the GameTests check that state.

### D19. Places: remembered danger and a remembered bed
Package: F2.4 (danger memory, BL "Danger memory"; sleep), F2.5 part A (rest spread, spot picks, journeys), F2.6 (witnesses through D1 part E). Serves: D61, herd decision 28, D108, D384 (one shared retry), D20 part C, D23 part E (rival skip), D25 part A (resting minimum, rest pull), D27 part A (sleep point). Decided (lead, 2026-12-08):
- N6: up to 8 dangerous places per animal, merged within 3 blocks, each for one day; a place where it saw a mate hurt counts; routes cost more near a place; a feeder and an exit stay reachable. Changes D61 (BL F2.4: "a spot where the animal took damage or a group mate died is a soft path cost within 6 blocks. It lasts 24,000 ticks", one spot).
- N10: at rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. Changes herd decision 28 ("sleep where they stop") and removes the BL F2.4 and F2.0 "Not in Beta" line "A search for shelter before sleep".
- N10 follow-up (lead, 2026-12-09): yes, leaves count as cover: any block that blocks motion overhead, leaves included, so a tree crown is a bed.
- N6 follow-up (lead, 2026-12-09): no sleep near a danger place: rest-spot and bed picks skip spots within range of a live place; if every spot is in range, the animal lies down where it stands without sleep (lost sleep, D105). Changes the BL F2.4 Sleep line "no danger memory exists" to this local rule.
- N6 follow-up (lead, 2026-12-09): graze spots and a leader's journey targets also avoid places, with the all-skipped fallback (part D).
- N10 follow-up (lead, 2026-12-09): a juvenile rests at its companion's side first (D20 part C); that night its Bed is neither written nor counted, and it uses its own Bed on nights apart.
- N6 follow-up (lead, 2026-12-09): starvation, thirst and the generic kill do not mark a place; the tag `projectnublar:no_danger_place` ships with `minecraft:starve`, `minecraft:generic_kill` and `{"id": "projectnublar:thirst", "required": false}`.
Still open: none.

**In game.** A Gallimimus shocked at the paddock gate walks around that corner for the rest of the day, but still walks through the gate when it is the only way to the feeder. Its mates that saw it happen avoid the corner too, and the herd no longer grazes or ends a journey there. At night a Triceratops herd lies down round its leader, away from the gate, and the members that found a spot under the trees or the barn roof go back to the same spot each night; a calf lies beside its companion. A herd penned so tight that every spot lies near the gate lies down but does not sleep.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `DangerPlaces` | dimension id + ≤ 8 entries (pos packed long, until long game time) | saved on the animal (NBT `DangerPlaces`); dropped on load in another dimension and on a dimension change. Replaces the D61 single spot, which is not built (no migration) |
| `lastOwnMark` | (pos, game time) | field, not saved |
| mate deaths of this tick | per level: group → (the group's member ids as they stood before its first death of the tick, ≤ max_places death places merged within merge_radius, newest kept) | server memory, emptied by the end-of-tick roster pass; not saved |
| place impact in the D1 witness queue | (impact id, victim id, victim pos, dimension and hitTime at the hit, attacker id or NONE) | D1 queue, not saved |
| `Bed` | (dimension id, pos packed long, covered boolean, failedNights 0..10) or none | saved on the animal (NBT `Bed`) |
| `bedNight` | (dimension id, long: start game time of the sleep window or long rest the last pick ran for) | saved |
| `bedTry` | (dimension id, pos, deadline long) or empty | saved (NBT `BedTry`) |
| roof cache | (column, start height) → covered | `DinoGroup` field for one spread, cleared at its end; not saved |
| spot grid | cell (graze spacing) → reserved spots (pos, body width) | `DinoGroup` field, updated on reserve and release; not saved |
| pick counter | (game time, picks ≤ 5) | `DinoGroup` field, not saved |
A dimension change drops `DangerPlaces`, `Bed`, `bedNight` and `bedTry` together. Pure rules sit in `DangerRules` (merge, evict, cost) and `BedRules` (choice, covered, room, failed nights). Nothing is synced.

**Update.**
```
A. Marks (server, event). mark(a, pos, until): until <= now -> no mark. A live place within merge_radius (3D):
   until = max(until, its until), position kept. Else insert; a ninth evicts the earliest until. Expired entries
   drop on every read and on save. A damage type in tag `projectnublar:no_danger_place` (starvation, thirst,
   generic kill) makes no mark, for own harm and witnessed harm alike, and a mate death by such a type marks no
   place (a `/kill` only ever kills, so the tag entry has an effect only here). A mark made or merged within
   range of where a sleeping a lies wakes it into lying awake (sleep gate, part F).
   - Own harm: a hurt event: mark(a, a's feet, now + life_ticks), unless lastOwnMark lies within merge_radius
     and is younger than own_gap_ticks.
   - Mate death (D61; not for a tagged type, above): in the dead animal's die(source), on the real-death path
     only (D12 realDeath; a collapse leaves it alive and is no death). Its group is read before
     GroupManager.leave(this) (Dinosaur.java:1842-1846). Deaths of one group's members in one tick (no tagged
     type) are collected with the member ids as they stood before the first death (so a group that the deaths dissolve still marks its survivors); at the end of the tick one pass over those ids marks each loaded survivor at the distinct death places
     (merged within merge_radius, at most max_places, newest kept): mark(m, place, now + life_ticks); ≤ G × 8
     marks per group per tick. The tag test reads the DamageSource passed to die(): hunger and thirst deaths
     reach die() with damageSources().starve() (DinoNeedsUtils.java:305-308), so they mark nothing.
   - Witnessed harm (N6): each hurt of a group member, or of a young with saved parents, records one place
     impact with its own impact id. It rides D1 part E's incident: same candidates (the victim excluded),
     budget, urgent rule and flush. An attackerless impact is urgent when the victim dies and flushes when the
     victim leaves the level; D1's count map then holds the victim only. Per candidate W and impact: W already
     holds a live place within merge_radius of the impact pos with until >= impact.hitTime + life_ticks −
     witness_gap_ticks (credited for that spot inside the gap) -> skipped, no test. Else saw = sees(W, victim,
     WITNESS) at the test tick (D10; where D1 tests the same pair in that tick, the sight cache answers). A
     lethal impact is not tested for members of the victim's group: the mate-death pass marks them. The attacker's
     visibility does not matter for the place; fear stays under D1's own once-per-attacker-key rule. saw ->
     mark(W, impact pos, impact.hitTime + life_ticks), once per (W, impact id), only in W's dimension; an impact
     with hitTime + life_ticks <= now is dropped untested.
B. Route cost. FenceAwareNodeEvaluator, for every path search of animal a with ≥ 1 live place (need walks,
   wanders, journeys, fallback paths, rest and graze walks, flight, D2's far-point run, hunts):
   box = bounds of all places grown by range; a node outside box costs nothing extra; inside,
   extra = max over places of path_cost × (1 − d / range) for d < range (d: node centre to place, 3D).
   Once per node per search: extra is folded into the malus the evaluator assigns from the node's path type
   (terrain malus + extra), never added to a value already set; a per-search set of charged positions
   (LongOpenHashSet, cleared in prepare()) guards a node returned to several predecessors. It never turns a
   node blocked.
C. Reachability guarantee (a feeder and an exit stay reachable):
   1 the cost is finite and blocks no node, but a costed search can still stop at its node or length limit
     (PathFinder.java:83-108) before it finds a path; point 2 covers that;
   2 a first search that is REACHED (its end inside the target's close-enough) stands, with no retry. A costed
     search that ends NO_PATH or PARTIAL gets one retry with the place cost off. That retry also drops D384's
     lower water cost and D15's bank toll only where D384's retry applies to the request (a walk to food, water
     or a feeder, or a hunt reach test, failing in or near water; herd journey and fallback paths never, BL
     F2.1, D15 part C): never a second retry. The retry is a new search through the same budget, charged by its
     node limit (BL F2.5), from fresh node costs. Refused by the budget: DEFERRED, kept with its target and run
     when a slot is free, never a failure (D2 counts a refusal as DELAYED). The retry's result is the request's
     result: REACHED, or PARTIAL or NO_PATH, which the caller handles as today (D2's count, the herd repick,
     the need walk's give-up);
   3 places never choose, remove or move a destination except through part D's picks, which always keep a
     candidate: food source order, feeder and water choice and D2's far point are unchanged.
D. Destination picks (N6 follow-up): graze spots in both graze pickers (FollowFormation.pickSpot for members,
   LeaderJourney.grazeMove for the leader; 8 samples each) and a leader's journey target. A candidate that passes
   every existing test is skipped when it lies within range of the picker's live places (≤ 8 distance checks);
   all such candidates skipped -> the pick runs again over the same candidates without this filter (no new
   samples). A journey target has no height until its last leg (LeaderJourney.journeyTarget, Y NaN): there the
   test is horizontal only (a place counts at any height), reads no block and loads no chunk. When the last leg
   resolves the standing point (nextLeg -> DinoGroup.retarget), that point is tested in 3D; in range -> the
   leg chooser's other offsets (JourneyPolicy.chooseLeg) are tried with the filter; none passes -> the first
   usable point is kept (the same all-skipped rule).
E. Bed: when. Once per sleep window or long rest (herd decision 28: night or long pause), when bedNight differs
   from (this dimension, this rest's start): a herd leader first, at the spread start; each follower in
   FollowFormation.restSpread's once-per-spread pick; a groupless animal, a following tame and a young that
   follows a parent in a new `PickBed` step at REST entry, before it lies down. bedNight = (dimension, the
   rest's start) (saved: a rouse or a reload does not pick again). At most 5 picks per group per tick (the pick
   counter); a member over the count picks on the next tick. Not for: a tame on "stay" (D108: it sleeps on its
   spot; Bed neither used nor written); a daytime pause of ≤ 400 ticks (no rest spread: members lie in their
   slots); an animal already lying.
F. Bed: candidates and choice. Candidates: the Bed and 8 samples: a follower inside herd radius R round the
   leader's chosen spot and within 24 blocks of itself; the leader, a groupless animal and a following tame
   within solo_radius of itself; a young that follows a parent within young_radius of the parent. A test may
   inject the candidates (seeded RandomSource).
   Bed deferred, tested first, before any block read: in another dimension; for a follower outside R round the
     leader's spot; for a young that follows a parent beyond young_radius of the parent; beyond bed.max_walk of
     the picker; its column not entity-ticking (no chunk load) -> not a candidate tonight, kept, no failed night.
   stand(c) = the feet height reachY gives at c when the straight line stands; else the height at c where
     BodyFit.standY stands this box, nearest the picker's feet, probed 0, +1, −1, ... ±8 (the journey height
     limit, JourneyPolicy.JOURNEY_MAX_HEIGHT_DIFF); NaN when none, or when the column is not entity-ticking.
   reach(c) = stand(c) != NaN
     AND, for a fenced herd, c's column is in the herd's reachable-area fill (BL F2.5, bounded fill of 6,000)
     AND, for a follower, c inside R round the leader's spot
     AND spacing from every reserved spot in the 9 grid cells round c: the graze spacing for a sampled candidate;
       the resting hard minimum (w_a + w_b)/2 + 0.5 for the Bed and for D25's pull points
     AND stand(c) not within range of a live place of its own (N6 follow-up; ≤ 8 distance checks)
     AND the straight line stands (reachY != NaN), or the one path search of this pick reaches c.
   Path search: at most one per pick, through the herd fallback budget, for the first candidate, in this
     order, whose only failed test is the straight line: the Bed, then covered candidates roomiest first, then
     the rest roomiest first, then D25's pull points in their order, only when the choice left the search unused.
     Refused by the budget -> not reached tonight, no failed night.
   Rival (D23 part E): a candidate within ps(a) of a's live rival is skipped; all skipped -> the choice runs again
     over the same candidates without this filter. A Bed skipped for the rival is not used tonight.
   covered(c) = a probe of c's column from stand(c) + D14 `BodyMass.heightBlocks(a)` up to roof_reach blocks higher finds a
     block that blocks motion (leaves count, N10 follow-up); a fluid never counts. ≤ roof_reach reads, cached per
     (column, start height) for the spread.
   room(c) = min(graze spacing, distance to the nearest reserved spot in the 9 cells round c): exact below the
     graze spacing (the cells cover that distance), equal above it. Roomiest = the highest room(c); ties by the
     shorter straight distance from the picker, then the sample order.
   Order of the rest choice, the first that applies (the one statement of it; D20 part C, D25 and D27 read it):
     0 the owner's sleep point (D27 part A) passes there -> tonight's spot. A roaming tame in a group (D11 roam
       free) tries it only when the point lies inside R tonight (a follower: R round the leader's chosen spot;
       the leader: R round where it stands at the spread start); outside -> deferred, kept, no failed night, and
       it rests with the herd by 1 to 5 (N53 follow-up, D27). A tame that is not a herd member: unchanged.
     C a juvenile with a Companion: a side point of its companion passes (D20 part C) -> tonight's spot.
     On a night of 0 or C the Bed is neither used, written nor counted (N10 follow-up, D27). Else the bed choice:
     1 Bed passes reach and is covered -> Bed.
     2 a covered candidate passes reach -> the roomiest of them; it becomes the Bed when the Bed is absent or
       uncovered (a covered Bed that fails tonight is kept; this spot is for tonight only).
     3 Bed passes reach (uncovered) -> Bed.
     4 the roomiest candidate that passes reach -> tonight only; it becomes the Bed when no Bed exists.
     5 where it stands.
     After 1 to 5: D25 part A (rest pull) for an adult herd member with no Bed at this pick may move the spot.
     Last: the sleep gate below, on the spot where it lies.
   Sleep gate (F2.4 Sleep; replaces "no danger memory exists"): sleep may start only while the spot where the
     animal lies is not within range of a live place of its own; tested at every sleep start (the drowsy roll)
     and when a mark is made or merged at a sleeper (part A: it wakes into lying awake; not damage, so no
     WAKE_LOCK and no SLEEP_COOLDOWN). Once no live place is in range, the normal rolls let it sleep again. The
     window is settled once by its full-sleep count (D16 rule 4, D272): sleep before a block and after it counts;
     a window short of the full share is lost sleep (D105). This holds for every lie-down (choice 5, part G's
     deadline, a tame on stay, a sleep point, a companion's side); an active threat stops sleep as today.
   Failed nights, at most one per night, for a physical failure only: the Bed is a candidate (not deferred) and
     fails stand(c), the fill, or the straight line with this pick's path search run and failed ->
     failedNights += 1 at the pick; a walk to the Bed that misses its deadline -> += 1 at the deadline. Lying at
     the Bed -> failedNights = 0; failedNights reaching fail_nights forgets the Bed. Not counted: a deferred Bed;
     a Bed skipped for a danger place or for a rival (D23 part E); a spacing or budget refusal; a Bed held by
     another member's reservation; a sleep-point night (D27) or a night beside a companion (D20 part C). Neither
     time nor distance forgets a Bed (N10: while it stays reachable).
   Reserve the chosen spot as the rest spot (group.reserveSpot; the grid updates with the body width).
G. Bed: walk and deadline. Walk as today (steer at graze speed 0.6, the herd's budgeted fallback path when stuck).
   bedTry = (dimension, spot, deadline), written once at the pick and saved: in a sleep window deadline =
   min(now + deadline_ticks, window end − full_share × window length), never before now (a late pick lies down
   at once); in a long pause now + deadline_ticks. A sleep-point night (0) or a companion night (C) also writes
   bedTry (the spot and the capped deadline) while the Bed is neither used, written nor counted; D20 part C reads
   the companion's bedTry as its rest destination. At the deadline, or after 2 failed fallbacks (today's repick
   count), it lies down where it stands (today's "stuck close by: this place is its spot"). After a reload in
   the same dimension a live bedTry reserves its spot again while its group's rest spread runs and the spot
   keeps the resting minimum to the reserved spots; else bedTry is cleared and it lies down where it stands.
H. Spacing and clustering. A bed is an ordinary reserved rest spot: the graze spacing between sampled spots,
   the resting hard minimum (w + 0.5 beside a resting body, herd decisions 4 and 24) for the Bed and D25's pull
   points, and the 10-tick unstack are unchanged. Two beds closer than the resting minimum: the member that
   picks first keeps its bed; the other picks as today and keeps its own bed for later nights.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Places per animal, merge distance | 8, 3 | entries, blocks | One gate cannot fill the memory | N6; the mod: 8 and 3 (KnowTuning.java:35-37, Places.java:60, 71) |
| Place range, life | 6, 24,000 from the hit | blocks, ticks | The soft cost reaches 6 blocks for one day | D61; the mod's mark fades over 6,000 ticks (Places.java:125-130), not taken |
| Path cost | 8 × (1 − d/6) | extra node cost, once per node | A detour of a few blocks wins; a long one does not | the mod: 8 × severity × fade × reach (KnowTuning.java:38, Places.java:93-94); severity not taken: a seen hurt counts as its own (N6). The mod adds 0.03 to 0.15 per heard fight, scaled by hearing strength (Places.java:41-48), not taken |
| Own-harm gap, witness gap | 20, 100 | ticks, per place within 3 blocks (witness: per witness) | Fire or cactus ticks make one mark; a witness credited at a spot skips a second sight test there | Nublar's own |
| Roof reach | 10 | blocks above the body | A tree crown or roof counts | the mod: a solid block within 10 above (api/ShelterProbe.java:25-31) |
| Solo search radius, young radius, candidates | 12, 8, 8 | blocks, blocks, spots | | solo Nublar's own (the mod: min(nav range, sight ÷ 2), Bedding.java:151); young: BL F2.0 Babies (search box 8, lab hatchling 8 blocks); 8 = `HerdArea.SPOT_CANDIDATES` |
| Bed walk horizon, stand probe | 48, ±8 | blocks | A far Bed waits for a nearer night; a terrace counts | horizon Nublar's own; D27's sleep point uses the same horizon; probe = the journey height limit (`JourneyPolicy.java:149`) |
| Picks per group per tick | 5 | picks | A 100-member spread takes ≤ 20 ticks | Nublar's own |
| Bed walk deadline | 300, capped to keep full_share of the window | ticks | Never loses the night (a full sleep is 0.6 of the window, D272) | the mod gives up after 300 Rest ticks (Rest.java:58) |
| Failed nights | 3 | nights | A walled-off bed is given up; time alone never forgets it | Nublar's own |
| Bed search | once per rest | | | the mod searches its disk on demand when it has no bed, at most once per 400 ticks (Bedding.java:72-79, RestHandoff.java:27-29), and probes the block it stands on every 100 ticks (Bedding.java:46-52) |

**Data and config keys.** Damage-type tag `projectnublar:no_danger_place`: ships with `minecraft:starve`, `minecraft:generic_kill` (required) and `{"id": "projectnublar:thirst", "required": false}` (optional until F2.4 registers that type); a pack may add types. TOML, server; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `danger.max_places` | int | 1..8 | 8 | clamp; a lower value trims on load |
| `danger.merge_radius`, `.range` | double | 0.5..6, 1..16 | 3, 6 | merge < range, else both default |
| `danger.life_ticks` | int | 1,200..72,000 | 24,000 | clamp |
| `danger.path_cost` | double | 0..32 | 8 | clamp; 0 turns route cost off |
| `danger.own_gap_ticks`, `.witness_gap_ticks` | int | 0..200, 0..1,200 | 20, 100 | clamp |
| `bed.roof_reach`, `.solo_radius`, `.young_radius` | int, double, double | 1..32, 4..24, 4..16 | 10, 12, 8 | clamp |
| `bed.max_walk` | double | 8..96 | 48 | clamp |
| `bed.deadline_ticks`, `.fail_nights` | int | 60..1,200, 1..10 | 300, 3 | clamp |

**Tests.** Each asserts the mark, cost or bed first, then the bound.
- Unit `DangerRules`: marks 2 blocks apart merge (until = the later, position kept); 4 apart stay two; a ninth evicts the earliest until; a mark with until ≤ now is not made; an entry past `until` is gone on read; cost at d 0, 3, 6 = 8, 4, 0. Evaluator: one node reached from two predecessors, in either order, has malus = terrain + extra once; a retry search starts from terrain malus only.
- Unit `BedRules`: choice order 0, C, 1 to 5 with a covered and an uncovered Bed; failed nights count once per night at the pick or the deadline, never for a deferred Bed, a danger place, a rival, spacing, a budget refusal, a sleep-point night or a companion night; 10 failed nights decode and encode; room(c): two legal candidates whose nearest reserved spots lie at 0.5 and 0.9 × the graze spacing → the 0.9 one; both with empty cells → the one nearer the picker.
- GameTest: a Gallimimus hurt by a cactus row → one place, not one per damage tick; a hit at a second spot 10 blocks away 50 ticks later → a second place; starvation damage → no place, a cactus → a place; a herd mate killed with `/kill` → no member gets a place, a mate that dies of a fall out of sight → every member does; mates that die of hunger and of thirst (both `die(starve())`) → no place; the D12 switch on, a tamed member collapses from a killing bite → no place, and its later real death → places for every member of the roster it had; the shipped tag loads with the thirst entry missing; a tag with a bad required id fails to load with a log line.
- GameTest: two routes to a feeder, the short one past a place → it takes the long one (≤ 12 blocks longer); the long route walled off → it walks past the place and eats.
- GameTest, guarantee: a paddock whose only gate holds a place and whose node cap makes the costed search fail → one retry without cost reaches the feeder; with the budget full, the retry is DEFERRED and runs later (it arrives; attempts counted, every one inside the budget); a costed first search that reaches → no retry; a feeder walk near water → one retry drops place and water cost together and no second retry runs; a herd journey and a fallback path near water with a live place → their retry drops the place cost only (water cost and toll kept), and with no place → no retry; the retry fails too → the caller's normal failure (D2 counts it); a threat present → the costed flee path goes through the gate and D2 counts no failure.
- GameTest, witness: herd of 6, a mate shocked at a fence (no attacker) → the 3 members with `sees()` of the victim get a place; one behind a wall and one asleep get none; a raptor bite seen → place and D1 fear; a hit from an attacker hidden behind a wall with the victim in view → place, no D1 fear; one raptor hurts mates at two spots 10 blocks apart in one incident → a witness of both gets two places and one D1 award. The same spot hit twice 50 ticks apart, the first seen only by A and the second only by B → A and B each get a place; A sees both → one place, and its second sight test is skipped.
- GameTest, mate deaths in one tick: a herd of 20, 5 members killed by falls at 5 spots 10 blocks apart in one tick → one roster pass at the end of the tick, each survivor holds 5 places, and no member of the herd runs a sight test for those lethal impacts (counter 0); 12 killed at 12 spots → each survivor holds 8, the newest, ≤ 8 × 8 marks counted; two killed 2 blocks apart → one place.
- GameTest, delay: a place impact queued behind a full queue for 200 ticks → the place ends at hitTime + 24,000, not later; an impact older than a day when tested → no place. A mate killed by fall damage (no attacker) → urgent: places in that tick.
- GameTest: a mate dies out of sight → every member has a place (D61). An animal moved to the Nether mid-walk to a tonight-only spot → its places, Bed, bedNight and bedTry drop, and its first rest there picks.
- GameTest, picks: a herd grazing near a place picks no graze spot inside 6 blocks, for members and for the leader's own graze move; all 8 candidates inside → it picks one of the same candidates; a leader with a place picks no journey target within 6 blocks horizontally, also of a place 20 blocks below; the last leg resolving onto a point within 6 blocks → another leg offset; all candidates inside → it picks one anyway.
- GameTest, sleep gate: a herd of 5 at night with a place covering half its rest area → every member lies outside 6 blocks of it and sleeps; a pen where every candidate and the standing spot lie within 6 blocks of a place → each lies down where it stands, does not sleep, and the window counts as lost sleep (D105); the place expires → it sleeps the next night. A mate dies out of sight 4 blocks from a sleeper after sleep began → the sleeper wakes and lies awake; with `life_ticks` 1,200 the place expires mid-window → it sleeps again, and with its total at the full share no lost sleep is counted.
- GameTest, companion night: a calf with a reachable Bed and a companion lying 5 blocks away lies beside the companion, its Bed unchanged and no failed night counted, its bedTry holds the side point with the capped deadline; a tame at its sleep point (D27) → bedTry holds the point, Bed unchanged; the companion 30 blocks away (apart) → the calf lies on its Bed.
- GameTest, order: a tame juvenile with a sleep point and a companion → lies at the sleep point (D27); a roaming tame herd follower whose sleep point lies inside R round the leader's chosen spot → lies at the point, Bed unchanged; the point outside R → it lies inside R by choices 1 to 5, the point kept, no failed night; a following tame (not a herd member) with the point 30 blocks away → lies at the point; an adult Gallimimus with no Bed whose pick lies farther than 3 widths from its nearest mate → D25's pull moves it after the choice; a Bed within ps of a live rival → not used tonight, no failed night; every candidate near the rival → the choice runs again over them without the rival filter.
- GameTest: `/projectnublar debug roundtrip` keeps places, Bed, bedNight and bedTry; after 24,000 ticks the places are gone. A reload mid-walk with two members whose beds lie closer than the resting minimum → one keeps its reservation and walk, the other lies where it stands; neither counts a failed night.
- GameTest, bed (injected candidates: one covered under a leaf canopy, the rest open, all reachable): a Triceratops herd of 5 at night → the member offered the covered spot walks there and lies within 1 block; its Bed holds that spot, covered; save and reload; the next night it lies there again. Cover removed → it uses the spot uncovered while no covered candidate passes; a covered candidate the next night → that one becomes the Bed. A herd leader and a groupless animal each pick and reach their covered spot; a young that follows a parent picks within 8 blocks of it.
- GameTest, first pick: a covered spot on a terrace 3 blocks up a ramp (no Bed yet) → picked and becomes the Bed; a covered spot behind a wall with an open route round it → reached by the pick's one path search and becomes the Bed.
- GameTest: the Bed walled off → it lies elsewhere, the Bed kept, failedNights 1; after 3 such nights it is forgotten; `fail_nights` 1 and a place within 6 blocks of the Bed for one night → skipped, kept, no failed night, used after the place expires; a Bed beyond R when the herd rests elsewhere → not used and not counted, the member lies within R. A Bed unused for 4 days and still reachable → used. A juvenile's Bed 40 blocks from the parent it follows → deferred, kept, no failed night; the family rests near it later → used; a Bed 200 blocks away → deferred with no reach test run (counter 0).
- GameTest: a 4-wide and a 2-wide covered gap: the Triceratops does not take the 2-wide one; a pond under an oak crown → the water never counts as a roof; a low roof under a tall canopy → covered.
- GameTest: a pick at window end − 4,000 ticks of an 8,000-tick window caps the deadline at window end − 4,800 (lies down at once); an unbroken window with the bed reached → full sleep (D272) counted apart from the arrival check; a rouse after lying → no new pick.
- GameTest: a tame Triceratops on stay sleeps on its spot with a covered spot 5 blocks away; no Bed written. A following tame picks a Bed.
- GameTest: two members whose beds are 1 block apart → one uses its bed, the other a normal spot, both keep the resting gap, neither counts a failed night.
- GameTest, cost: 100 Gallimimus in one herd, 30 hurt at one fence in one tick → place impacts ≤ 30 and each witness gets its places as D1's budget allows; at the next night's spread, member ids chosen to share one phase: ≤ 5 picks per tick; each member visits ≤ 9 candidates, ≤ 9 grid cells per candidate, ≤ 17 stand probes per candidate, ≤ 10 roof reads per (column, height) not cached, ≤ 1 path search per pick inside the fallback budget; worst tick and totals reported from access counters. Timing measured apart.

**Cost.** Marks: event only; the deaths of one group in one tick cost one roster pass (≤ G × 8 marks). Place impacts: one per hurt event, as D1 records them (vanilla's hurt cooldown bounds hurts per victim); each rides D1's queue and budget (512 tests per tick) with one `sees(W, victim, WITNESS)` per candidate, skipped for a witness already credited at that spot inside the gap (≤ 8 distance checks), a sight-cache hit where D1 tests the same pair. No sight test runs outside D1's budget (a party that leaves is snapshotted); a lethal impact adds no place tests for group members. Route cost: one box test per node, ≤ 8 distance checks inside it, once per node per search, only for animals with places; at most one retry per request, through the budget. Graze and journey picks: ≤ 8 distance checks per candidate (8 candidates), only for pickers with places, and at most one rerun over the same candidates. Sleep gate: ≤ 8 distance checks per sleep start and per mark at a sleeper. Beds: once per rest per animal, ≤ 5 picks per group per tick (100 members: ≥ 20 ticks); per member the deferral tests first, then ≤ 9 candidates × (≤ 9 grid cells, each holding a few spots because spots keep their spacing; ≤ 17 cached stand probes when the straight line fails; ≤ 10 roof reads, cached; the existing reach test), and ≤ 1 path search per pick in the fallback budget (2 per herd per tick). The spot grid replaces the all-pairs spacing scan, and room(c) reads only the 9 cells, so a 100-member spread grows linearly. At 100 animals: ≤ 800 places (≈ 14 KB saved). Nothing grows with the square of the herd.

**Do not copy.**
- The mod marks a place for every fight it only hears (Places.java:44-49): here only harm the animal took or saw.
- The mod's marks fade over 6,000 ticks and the weakest is evicted (Places.java:71-80, 125-130): here D61's full day, the oldest out.
- The mod scans every 2-block cell of a disk for roofs (Bedding.java:97-120): here 9 candidates with a bounded column probe once per rest.
- The mod's remembered bed is never saved, so a reload forgets it (G37: the bed codec has no save caller): here it is saved.

**Art needed.** No new art. Existing art-list rows that this design leans on stay open and are not blockers; bed choice, arrival and sleep state are tested without visuals, and a visible rest is checked only on a rig whose clips for it are Done. Open rows: Tyrannosaurus Sleep and Sit (tame stay) (Needs export); Velociraptor Nublar model Get up (wake up) (Needs conversion); Velociraptor Sorna model Walk and Sleep (Needs export), Sit (tame stay) (Needs conversion); Dilophosaurus `sleep`, `restidle` (Placeholder), Sit (rest) (Needs conversion), Get up (Missing); Triceratops Rest idle, Get up, Sleep (Placeholder); Brachiosaurus Rest idle, Rest (lie down), Sleep (Placeholder); Gallimimus Walk (Needs conversion), Sleep and Get up (Missing), Sit (rest) and Rest idle (Placeholder).

### D20. Herd bonds: juvenile companion, keeper introduction, reunion calm
Package: F2.5 part A (companion data, rest and walk), F2.0 (D107 play partner), F2.5 part B with F2.6 (introduction), F2.4 (stress step). Serves: D107, I7 (its own row), D265, D271 (unchanged), D286, D438 (unchanged), D524 (unchanged), D19 beds (N10), D18 part D (this design's part F is a join it hears), D27 part A (an owner's sleep point comes first at rest). Decided (lead, 2026-12-08):
- N8: each juvenile keeps one preferred companion and rests, walks and plays beside it; one saved one-way link per juvenile, no pair table (two may prefer each other; several may prefer one). Adds to the F2.5 herd data and to the D107 partner pick. With N10 (D19, N10 follow-up of 2026-12-09): a young rests beside its companion first; that night its D19 Bed is neither written nor counted, and it uses the Bed again when the two are apart.
- N22: once per day, a keeper on the D1 keeper line who hand-feeds two animals of one species near each other moves the newcomer into that herd calmly, as a follower (part F). Adds to F2.5 joining (`JoinGroup`) and gives the D286 hand-feed a second, non-trust effect. Contests then run as decided (BL F2.5 part B, D524). Never rewrites D438 lists, fear rows or hunting rules; prey scoring reads the new membership as after any join.
- N23: a young animal's no-cause stress relief is doubled for one stress step (1,200 ticks) after it rejoins an adult of its herd or its owner; never with a predator in sight. Changes D265's "−5 per step with no active cause" for that one step; D271 (which animals have the alone cause) is unchanged.
- N22 follow-up (lead, 2026-12-09): "Only animals with no herd": an introduction moves only a groupless newcomer; an animal already in a herd is refused and stays where it is.
- N22 follow-up (lead, 2026-12-09): a groupless animal that a keeper on the keeper line has just hand-fed does not join a herd by itself for 200 ticks (the feed window), so the keeper can feed a member of the herd they choose (part F, join hold). Adds to `JoinGroup`'s 40-tick scan.
- N22 follow-up (lead, 2026-12-09): "once per day" counts per introduced animal (a saved stamp on it).
- N22 follow-up (lead, 2026-12-09): the newcomer makes no leader challenge for one in-game day (24,000 ticks) after its introduction; the end is an absolute game time saved on it, so an unload cannot extend it.
- N8 follow-up (lead, 2026-12-09): any juvenile of its species may be the companion; the least growth gap is still preferred. No age-gap limit.
- N23 follow-up (lead, 2026-12-09): a reunion counts only after at least 600 ticks apart.
Still open: none.

**What the plan already has.** `JoinGroup` puts a groupless animal into the nearest group of its species with room every 40 ticks; a leader merges into an outranking group every 200; followers never switch (`JoinGroup.java:19-27, 84-119`). Babies are never group members (`JoinGroup.canBeGrouped`, `JoinGroup.java:121-124`; BL F2.5: young count toward the group only as adults): a bred young follows a parent (`FollowParent`: search 8 × 4 × 8, stop at 3, stop following at 16), a lab hatchling follows an adult it finds within 16 blocks, else stays within 8 of its hatch point (BL F2.1). Leadership changes only through contests (BL F2.5 part B); today `DinoGroup.add` hands the lead to an outranking joiner at once (`DinoGroup.java:187-199`). Growth bands: young ≤ 0.5, adult > 0.75 (BL F2.1); BL F2.5 "Adults join a juvenile's fight" calls the ≤ 0.5 band juvenile, and this design does too. A young has no "alone" stress cause (D271). D107 play: content young chase each other with existing clips.

**In game.** Two Triceratops calves of one clutch follow their mother side by side and lie down together at night; when one grows up the other picks a new friend, the nearest in age if there is a choice. A keeper the herd knows feeds a lone Gallimimus and then a member of the main herd beside it: the lone one joins that herd as a follower, the mates glance at it once, and it does not challenge the leader on its first day. A Gallimimus that already has a herd stays in it. A Velociraptor chick that lost its parents for a minute calms down twice as fast when an adult of its pack comes back, but not while a T. rex is in view; a chick that strays for a few seconds gets no such calm.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `Companion` | (target UUID, apartSince long game time or `NEVER`) or none; one-way | saved on the juvenile (NBT `Companion`); server only |
| `pickCursor`, `contactCursor`, `nextCompanionPick` | int, int, long | fields, not saved (first due phased by id) |
| `pickBest` | (candidate UUID, rank key) or none: the best candidate of the running sweep (part A) | field, not saved: a reload starts a new sweep |
| `besideMode` | boolean: walks at its companion's side (part D) | field, not saved |
| `sideClaims` | 4 slots (claimant UUID or none) for the 4 side points round this animal's rest spot, with the rest start they belong to | field on the companion, not saved; reset when its rest start differs |
| `CompanionIndex` per level | target UUID → loaded linkers; ≤ one entry per loaded juvenile | server, not saved; entry made on link or linker load, removed on unlink, linker unload or removal |
| `introducedAt` | long game time; `NEVER` (`Long.MIN_VALUE`) when absent, also in old saves | saved on the animal (NBT `IntroducedAt`) |
| `noChallengeUntil` | long game time (absolute end of the challenge hold); `NEVER` when absent, also in old saves | saved on the animal (NBT `NoChallengeUntil`) |
| `pendingIntro` per level | player UUID → (animal UUID, species, game time); 1 entry per player | server, not saved; removed on logout, dimension change, level unload |
| `joinHoldUntil` | long game time (absolute), `NEVER` | saved on the animal (NBT `JoinHoldUntil`); absent = `NEVER` |
| `Reunion` | lastContact long or `NEVER` (last verified contact), reunionAt long or `NEVER` (absolute), predatorSeenAt long or `NEVER` | saved on the young (NBT `Reunion`); absent = all `NEVER` |
| `contactKin` | UUID of the last kin found, or none | field, not saved (the sweep finds it again) |
Every time rule tests `x == NEVER` before it subtracts. Pure rules sit in `CompanionRules`, `IntroductionRules` and `ReunionRules`. Nothing is synced.

**Update.**
```
A. Companion pick (N8). Every pick_interval ticks, first due phased by id, while juvenile a (alive, growth <= 0.5,
   not downed, D12) has no Companion. Visit the next pick_candidates raw entries of a's shared nearby-entity
   memory from pickCursor (BL F2.5: no own entity query); the cursor wraps, so every entry is visited within
   ceil(n / pick_candidates) passes. Candidate c: same species, growth <= 0.5, alive, within pick_radius
   (any growth gap, N8 follow-up). Rank (N8 follow-up: the closest in age first): least |growth gap|; ties:
   c's Companion names a, then same herdOf (part G; both none counts as same), then nearest. Each pass keeps
   the better of pickBest and its entries; nothing is written before the sweep ends. When pickCursor wraps (a
   full sweep), pickBest is re-checked as a candidate now (loaded, alive, growth, radius): passes -> write
   a's link only, CompanionIndex add; fails or none -> no link this sweep. pickBest = none; the next sweep starts.
B. Companion end. Same cadence while linked. p = level.getEntity(target) (one hash lookup). a clears its own
   link only (never another animal's field) when: a grows past 0.5; p loaded and (not alive, or growth > 0.5);
   or apart: p not in this level, or farther than together_radius -> apartSince = now if NEVER; inside ->
   apartSince = NEVER; apartSince != NEVER and now - apartSince >= apart_ticks -> clear. On p's death or
   removal (die(), discard), every loaded linker in CompanionIndex[p] clears at once; an unloaded linker
   ends by the apart rule. A dimension change of either side is "not in this level".
C. Rest beside (N8). A young picks its rest spot in D19's `PickBed` step at REST entry (D19 part E); picks run
   one at a time on the game thread, so each sees the earlier picks of the night. Order, the first that
   passes (the same order as D19 part F): 0 the owner's sleep point (D27 part A); C the companion's side;
   then D19's bed choice 1 to 5 as decided (a's Bed, else a pick within young_radius of the parent). A tame on
   stay is not picked (D19 part E).
   Companion's side: restDest(p) = p's tonight spot when p picked for this rest (its saved bedTry spot: a
   sleep point, a side point or a D19 choice), else p's block when p already lies; else none (p has not
   picked: the bed choice tonight). Needs restDest(p) within 8 blocks of a. Side points: restDest(p) ± g along x and
   along z (p's final facing is not known while it walks), g = (w_a + w_p)/2 + 0.5 (the resting gap, herd
   decisions 4 and 24), nearest to a first; all four are tried before the bed choice. c passes when: D19 reach(c)
   as for a young that follows a parent (fit and straight-line reach, the fenced fill, no live danger place
   in range); the resting gap (w_a + w_b)/2 + 0.5 from p's other claimed sides, from every lying body among
   a's first 8 nearby-entity entries and from reserved rest spots of herdOf(a) (D19 grid); and the parent
   line: within 16 blocks of a's followed adult (FollowParent's line; parent safety first), for a lab
   hatchling with no adult inside its 8-block hatch circle, with neither no parent test. Pass -> claim that
   slot in p.sideClaims; bedTry = (c, D19 part G deadline, capped by the window as there); walk at graze
   speed 0.6; lie down on arrival or at that deadline where it stands. A night beside a companion neither
   uses, writes nor counts a's Bed (D19 part F). p, when it picks after a, goes to its own companion's side
   (a, if p links to a) or its own choices. Adults have no Companion: herd rest spreads, reserved spots and
   beds are unchanged.
D. Walk beside (N8). Young are not formation members, so travel orders and graze spots are unchanged. Every
   20 ticks (with part G): s = p's side point nearest a (left or right of p's facing, gap g); besideMode = p
   loaded within 8 blocks, p not in besideMode, s within 16 blocks of a's followed adult, and BodyFit.reachY
   != NaN at s (one reach test; a fence or drop between fails it). In besideMode a's FollowParent target is s,
   re-pathed as FollowParent re-paths; a path to s that fails ends besideMode until the next check; else plain
   FollowParent. One young per check on the game
   thread, so a mutual or circular set always leaves one on plain follow. A young with no adult to follow (a lab
   hatchling inside its 8-block hatch circle) samples its idle wander target within 6 blocks of p, in that circle.
E. Play partner (N8, D107). When the F2.0 Play act starts for content young y: partner = its Companion if
   within the play radius, content, in IDLE, in no running or reserved Play act, and its own active rig has the
   act's Done clips; else the pick as decided. The pair is reserved for both in that one game-thread step (both
   free and eligible, else no reservation and the decided pick runs). Clips are the Play act's: an act whose
   clip is not Done drops out of the idle pool (BL F2.0), so a model with no Done run does not play; its
   companion bond still rests and walks. Turns, touch swap and parting follow I7 (its own plan row).
F. Introduction (N22). Event: D1 receives an accepted hand-feed result from D6 part A step 6 for player p and
   animal b (a downed owner feed gives none); read after D1's awards for that feed.
   keeperLine(x, p) = D1 known(x, p) >= keeper_known (60), fearNow < keeper_max_fear (10), stress < 20 (D1 part G).
   admissible(n) = D11's JoinGroup.canBeGrouped (alive, adult growth > 0.75, species canFormGroup, not tame
   or D11 ROAM_FREE) and not downed (D12): the one admission check of a normal join.
   e = pendingIntro[p]. Match: e exists, now - e.time < window_ticks (half-open: the same boundary as the join
   hold), a = e's animal loaded in this level, alive, not downed, a != b, same species, distance(a, b) <=
   pair_radius, keeperLine(a, p) and keeperLine(b, p) now.
     Roles: if b has a group, G = it and n = a (the keeper feeds the newcomer first); else G = a's group, n = b.
     Refuse (no change, no stamp) if G is none, n in any group (N22 follow-up: only animals with no herd),
     !admissible(n), (n.introducedAt != NEVER and now - n.introducedAt < 24,000) (per introduced animal), or
     G.size() + 1 > G.capacity().
     Else GroupManager.transfer(n, G, now), one game-thread call: re-checks room, that n is still groupless and
     admissible(n); then, together, puts n in G as a follower (it never takes the lead in this join; only an
     absent leader triggers the election as today), n.introducedAt = now and n.noChallengeUntil = now + 24,000
     (absolute, saved; challenge hold, N22 follow-up); then GroupManager publishes the one D18 part D join
     event; returns true. Any failed check returns false, changes nothing and publishes nothing.
     On true: pendingIntro[p] cleared. The caller publishes no event of its own.
     No trust, fear, familiarity, stress, D438 list or threat row is written; the two feeds keep their own D1
     awards. Prey scoring reads n's new membership as after any join (BL F2.6 same-group and stray rules).
     The leader-challenge behaviour (ChallengeGroupLeader, which only a follower starts against its leader)
     does not start for n while now < n.noChallengeUntil; after it, contests run as decided (BL F2.5 part B,
     D524: margin and cooldown). n's hold stops no other member's challenge of the leader.
   Every event that does not complete an introduction sets pendingIntro[p] = (b, species, now), replacing e. A
   refused feed (D6 gives no accepted result) is no event: pendingIntro stays as it was.
   Join hold: when that event's animal b has no group, admissible(b) and keeperLine(b, p) hold,
   b.joinHoldUntil = now + window_ticks (saved, absolute: an unload or reload does not shorten it). While
   now < joinHoldUntil, JoinGroup's own scan skips b as the scanner and as a found animal (join, pairing,
   create: no other groupless animal founds a group with it); GroupManager.transfer ignores the hold. At
   now == joinHoldUntil the match above has also ended, so one boundary rules both. A feed by a player off
   the keeper line sets none, so a stranger cannot stall herd forming.
G. Reunion contact (N23). Every 20 ticks, first due phased by id, for a young y (growth <= 0.5).
   herdOf(y) (read by D23, D25): y has saved parent UUIDs -> the group of the first loaded saved parent, else
   none (parents unloaded: no stranger herd stands in); y has none (a lab hatchling, BL F2.1) -> the group of
   the adult y follows; else none.
   kin(e) = alive, same species, growth > 0.75, within near_radius of y, and (a saved parent of y; or in the
   group of any loaded saved parent of y; or, for a young with no saved parents, in herdOf(y)).
   contact = a kin among y's saved parents (UUID lookups), contactKin (one lookup), the adult y follows, and
   the next 8 entries of y's nearby-entity memory (vanilla NEAREST_LIVING_ENTITIES, not the visible list)
   from contactCursor; or y's owner online in this level within near_radius (the same nearness test as an
   adult, no sight test).
   contact: if lastContact != NEVER and now - lastContact >= apart_min_ticks (600, N23 follow-up):
     reunionAt = now. Then lastContact = now; contactKin = that kin (none for the owner).
   lastContact is the last verified contact, so the 600 ticks count from it, whatever the list length: kin
   kept in contact is re-verified each check by its lookup.
   While reunionAt != NEVER, the same 8 entries are also tested: predator(e, y) and sees(y, e) (D10) ->
   predatorSeenAt = now. predator(e, y): a dinosaur that can hunt now (adult of the F2.0 hunting set, awake,
   not downed) whose prey pick (BL F2.6 carnivores, the one used by its hunt sensor) accepts y: y's clade in
   prey_preferences and not in never_attacks, or the own-species rule (a starving carnivore of y's species
   outside y's group and family); or a mob whose attack target is y. No other entry is read.
   Load: lastContact != NEVER -> lastContact = now (unloaded time is not time apart: a mother and chick that
   unload together make no reunion). A young's first contact after hatch, an old save or spawn is no reunion
   (lastContact NEVER).
H. Stress step (F2.4, cadence 1,200 ticks by id, unchanged; runs after part G in the same tick).
   factor = 1. If reunionAt != NEVER: if now - reunionAt <= calm_ticks and no active cause and
   (predatorSeenAt == NEVER or predatorSeenAt < reunionAt): factor = relief_factor. reunionAt = NEVER and
   predatorSeenAt = NEVER (consumed or expired, never twice).
   No active cause: stress -= stress_relief_per_step x factor, clamped at 0 as decided. An active cause adds
   as decided and the window is used up. Live-bait relief, trust and hunting are unchanged.
   A predator seen at any check of the window cancels the doubling (technical default: "never with a
   predator in sight" is read over the window's checks, so the step scans nothing).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Pick radius, entries per pass, interval | 16, 8, 200 | blocks, raw entries, ticks | Pairs form within seconds | Nublar's own; interval as `JoinGroup` merges (JoinGroup.java:43); the mod scans up to every known contact, returning early at one that wants company (FriendDrive.java:49-65) |
| Apart limit, together radius | 24,000, 16 | ticks, blocks | A day apart ends the bond | the mod's tie fades over 24,000 ticks (Ties.java:13, CompanyTuning.java:8) |
| Beside gap | (w_a + w_p)/2 + 0.5 | blocks | Lies next to it, not on it | herd decisions 4 and 24 (resting gap) |
| Intro window, pair radius | 200, 8 | ticks, blocks | Two feeds in one visit, side by side | Nublar's own |
| Intro repeat | 24,000, fixed | ticks | Once a day | N22 |
| Newcomer challenge hold | 24,000, fixed | ticks | No display at its new leader on its first day; then the normal margin and cooldown | N22 follow-up (one in-game day) |
| Keeper line | known 60, fear < 10, stress < 20 | points | Only a real keeper introduces | D1 part G, `keeper_known`, `keeper_max_fear` |
| Reunion near, apart minimum | 8, 600 | blocks, ticks | A short stray is no reunion | near Nublar's own, the mod counts kin within 16 blocks (Courage.java:34-38); 600 the lead's answer (N23 follow-up) |
| Relief factor, calm window | 2, 1,200 | ×, ticks | −10 instead of −5 for one step | N23; the mod speeds fear decay by 1 + 1.6 × lift, lift ≤ 0.6, so ≤ 1.96 (Courage.java:21-27, KnowTuning.java:68-70) |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `companion.pick_radius`, `.together_radius` | double | 4..32 | 16, 16 | clamp |
| `companion.pick_candidates`, `.pick_interval_ticks` | int | 1..16, 20..1,200 | 8, 200 | clamp |
| `companion.apart_ticks` | int | 1,200..120,000 | 24,000 | clamp |
| `introduction.window_ticks`, `.pair_radius` | int, double | 20..1,200, 2..16 | 200, 8 | clamp |
| `reunion.near_radius`, `.apart_min_ticks`, `.calm_ticks` | double, int, int | 2..16, 600..6,000, 1,200..2,400 | 8, 600, 1,200 | clamp; apart ≥ 600 (N23 follow-up: at least 600); calm ≥ one stress step |
| `reunion.relief_factor` | double | 1..4 | 2 | clamp |
The once-per-day repeat and the newcomer challenge hold (24,000 each) are decided values, not keys. No age-gap key: the lead set no limit (N8 follow-up).

**Tests.** Each asserts the effect first, then the bound.
- Unit `CompanionRules`: less growth gap beats a candidate naming a, a same-herd one and a nearer one; on an equal gap, naming a beats same herd, same herd beats nearer; a hatchling (growth 0.02) with a juvenile at 0.50 as the only candidate links to it; growth 0.50 is a juvenile, 0.51 is not (pick and end); `apartSince` resets inside 16 blocks; 23,999 apart keeps, 24,000 clears.
- GameTest: 1 groupless Gallimimus young alone → no link; 3 young (growth 0.10, 0.12, 0.30) → all three linked within 400 ticks, (0.10, 0.12) mutual, 0.30 points at 0.12; `/projectnublar debug roundtrip` and a chunk unload and reload keep the links.
- GameTest: 8 adults nearer than one young candidate → the young links to it within 2 passes (the ninth entry); raw entries visited ≤ 8 per pass. 8 nearer young of the same herd (gap 0.2, two of them linked to a) and a ninth, non-reciprocal young of another herd with gap 0.02 → a links to the ninth at the end of the sweep and to nobody before it; the ninth removed mid-sweep → no link that sweep, the next sweep links the best left.
- GameTest: A→B, C→B; B dies → A and C clear in that tick and relink (A↔C) within 400 ticks; B grows to 0.51 → A clears at the next check; B then links to C → A's link to B stays (links are one-way); A unloaded and reloaded 30 blocks away → C's link unchanged, A's own link ends by the apart rule after 24,000 ticks; old save with a link to a missing UUID → cleared after 24,000 ticks.
- GameTest, rest: two Triceratops calves of one mother at night → the second lies at a centre gap ≤ g + 0.5 from the first and ≥ the resting gap from every lying body; a third and a fourth calf linked to the same one, picking in one tick → each claims another side, never one side twice; a chain A→B→C → B lies beside C's spot, A beside B's spot, all gaps ≥ the resting gap; a calf with a reachable Bed whose companion already lies 5 blocks away lies beside the companion, its Bed unchanged and no failed night counted; when the companion has not picked yet, the calf lies on its Bed, and a companion linked back to it then lies beside it; a companion still walking to a spot 6 blocks off → the calf goes beside that spot, not beside the walker; a companion 20 blocks from the second calf's mother → it lies by its mother. Sides: the nearest side inside a live danger place and the second clear → the second; all four inside → its Bed; a pick at window end − 4,000 of an 8,000-tick window → lies down at once (D19 G cap); a lab hatchling with no adult → only sides inside its hatch circle; a tame calf with an owner's sleep point → the point (D27), and its companion lies beside the point.
- GameTest, walk: mother walks 40 blocks with two linked calves → for ≥ 80 % of sampled ticks the follower is within g + 1 of its companion's side and within 16 of the mother; a mutual pair → exactly one in besideMode each check; a fence between the companion and its side point → plain FollowParent, never on the far side of the fence or beyond 16 of the mother.
- GameTest, play (Velociraptor, Nublar model: run and pounce Done): 3 content young, A↔B linked → A and B start the chase together; B at stress 25 and C set content → A plays with C; B already in a chase with D → A plays with C, B's chase unchanged; A's companion a Sorna-model chick → A plays with C; a Sorna-model chick → no Play act starts, its companion still walks beside.
- GameTest, N22: Gallimimus herd G of 5 and a groupless adult n, spawned in the test tick; a keeper (known 60, fear 0) feeds n, then a G member 4 blocks away, both before n's first `JoinGroup` scan → n is in G in that tick as a follower even with dominance 30 % above G's leader; the G members within 16 blocks glance at n once (D18); a join-event subscriber sees exactly one event, and in it n is in G with `introducedAt` and `noChallengeUntil` already set; the reverse order (G member first, then n) gives the same. n in herd H of 3 → refused: n stays in H, H keeps 3, no stamp, no event, G unchanged. n at growth 0.75 → refused; at 0.76 → joins; a juvenile at growth 0.4 (past the legacy baby stage) → refused; n downed between the feeds → refused at the transfer's re-check.
- GameTest, N22 join hold: a keeper (known 60, fear 0) hand-feeds a groupless adult Gallimimus 10 blocks from a herd with room → it has no group at tick 100; the keeper feeds a member of a second, farther herd at tick 150 within 8 blocks of it → it joins that herd as a follower; with no second feed it joins the nearest herd at its first scan from tick 200; a second feed at tick 199 → introduced, at tick 200 → no match (the hold has ended too); another groupless adult beside it scanning at tick 100 → no group founded with it, at tick 200 → may found one; a chunk unload at tick 50 and reload at tick 120 → still held to tick 200; a groupless animal fed by a stranger, or not fed, joins within 40 ticks as today.
- GameTest, N22 refusals (no join, no stamp, then the second feed is the new pending entry): a stranger by D287; fear 15 for one; stress 25 on the first animal between the feeds; the first animal tamed by its feed (not roam free); a NOT_HUNGRY refusal as second feed (no event: the first feed stays the pending entry, and a third, accepted feed within the window still introduces); feeds 300 ticks apart; 10 blocks apart; a raptor and a Gallimimus; G full (a T. rex into a T. rex pair, capacity 2); a downed owner feed; a newcomer already in a herd. A groupless tame on D11 roam free joins.
- GameTest, N22 repeat: a fresh animal and an old save with no `IntroducedAt` → first introduction succeeds; the test then takes n out of its group again (groupless, both later feeds before its next scan) and saves; from two independent copies of that save (so no D6 2,400-tick feed cooldown links them), a second keeper on the same n 23,999 ticks after the introduction → refused; at 24,000 → succeeds; a roundtrip in between keeps the stamp. Each feed gives exactly its usual D1 award.
- GameTest, N22 challenge hold: n introduced with dominance 30 % above G's leader → no challenge from n through tick 23,999 after the introduction, also across a chunk unload of 5,000 ticks and a roundtrip; from tick 24,000 it challenges by the normal margin and cooldown; another G follower that outranks G's leader still challenges the leader in n's first day as decided; an old save with no `NoChallengeUntil` → no hold.
- GameTest, N22 no other writes: a lone Velociraptor introduced into a raptor pack of 3 (capacity 6) → it is in the pack; every animal's `prey_preferences`, `never_attacks`, ThreatBook and KeeperBook rows equal before and after (except the feeds' own awards); a T. rex prey pick scores n with the stray factor before the join and without it after, as for a natural join of the same pack; a raptor pack plus a Gallimimus fed by one keeper → no join.
- Unit `ReunionRules`: relief 5 → 10 inside the window with no cause and no predator; 5 with a predator seen in the window (also one seen at the reunion tick); a predator seen before the reunion only → 10; a cause → its normal gain (+2 per cause), no relief, the window used up; window opened at the step tick → used by that step, not the next; never two doubled steps for one window; lastContact 599 before a contact → no window, 600 → a window; load resets a set lastContact to the load tick; `NEVER` never subtracted.
- GameTest, N23: a raptor chick at stress 40, no cause, out of contact for 600 ticks, an adult of its parents' pack comes within 8 blocks → next step −10, the step after −5; out of contact for one sweep only (< 600 ticks) → no window, −5; 599 ticks → no window, 600 → a window, also with 40 other animals in its nearby list (a 5-page sweep) and the pack adult as the 30th entry; that adult staying beside it through 2,400 ticks of a 5-page sweep → never a window; a chunk unload and reload mid-sweep with the adult beside it → no window; a ninth-entry adult of the pack → still found within one sweep; a T. rex visible as the ninth entry during the window → −5; a T. rex behind a wall → −10; a juvenile T. rex (growth 0.4: prey clades match, but no hunt activity) or a downed adult T. rex in view → −10; an adult of another pack within 8 → no window; both parents unloaded and an adult of a stranger pack within 8 → no window; a groupless stranger adult → no window; its pack adult at 12 blocks → no window; continuous contact → never a window; first contact after spawn → none; a roundtrip between reunion and step → still −10; a tame chick whose owner returns within 8 blocks behind a wall (out of sight) → −10.
- GameTest, cost: 100 Gallimimus, 50 young, 40 of them in one 12-block cluster, spawned in one tick, 24,000 ticks → companion raw visits ≤ 8 per free young per 200 ticks, one hash lookup per linked young per 200 ticks; contact ≤ 8 entries + 5 lookups per young per 20 ticks; per tick, entries visited ≤ (young due that tick, counted) × 13, and every young checks once per 20 ticks; a second run with all 50 young given ids in one phase slot → all due in one tick, visits that tick ≤ 50 × 13 = 650, reported; all 50 reunited in one tick → predator tests only on the same 8 entries, 0 extra entries visited, no full-list scan at any step; 0 new packets. Timing measured apart.

**Cost.** Companion: ≤ 8 raw entries per free juvenile per 200 ticks; one hash lookup per linked juvenile per 200 ticks; ≤ one UUID link and one index entry per juvenile (100 animals: ≤ 100 links, ≈ 2 KB saved). Rest: ≤ 4 side points per lie-down, each one D19 reach test, ≤ 8 lying-body and ≤ 3 claim distance checks; walk: one side-point target and one reach test per 20 ticks. Introduction: event only, one map entry per player; the challenge hold is one compare when a challenge would start; the join hold is one compare per scan. Reunion: 50 young × (8 entries + ≤ 5 lookups) ÷ 20 ticks ≈ 33 checks per tick spread by id phase; predator tests only on those entries while a window is open, no full-list scan. Nothing grows with the square of the herd.

**Do not copy.**
- The mod picks a friend by scanning up to every known animal on each pass (FriendDrive.java:49-65): here one saved link, picked from ≤ 8 entries a pass.
- The mod's company store is not saved, so a reload resets it (Reservoirs.java:34-40 saves only "Sleep"): here the link is saved.
- The mod lets a tame of the same species soften alarm toward any person within 6 blocks, owner or not (Vouch.java:12-25): here only a keeper on the keeper line, and only herd membership changes.
- The mod's owner feeding warms the tame toward every visible disliked housemate (Knowledge.java:901-903, 1579-1590): here no relation value changes.
- The mod counts kin courage over every visible pack contact each pass (Courage.java:33-44): here ≤ 8 entries a check and one event per reunion.

**Art needed.** No new clip. Rest, lie-down and walk use the clips as decided per species. Play (part E) uses D107's run (Velociraptor: pounce) only where Done: the Velociraptor Nublar model has `run` and `pounce` Done; the Velociraptor Sorna model's `run` and `walk` Need export and it has no `pounce`; the Gallimimus `run` and `move.walk` Need conversion (D345). Until those rows are Done, those young do not play (BL F2.0 idle pool rule) and still walk and rest beside their companion. D18's head look shows the newcomer glance.

### D21. Carrying food and feeding young
Package: F2.4 (sources, head contact, eat path), F2.0 (feeding spots and queue), F2.5 part B (parents and young), F2.1 (carcass pool), F2.3 (drawing the piece at the mouth), F3.3 (feeder gauge). Serves: D6 part H, D57 and D111 (rank, wait order, wait ring, claim times, turn limit, the 30-s alternative: unchanged), D160 (need cooldown: unchanged; it starts only when a meal meets the need), D195 (a take debits the gauge as a bite does), D495 (the filler's credit comes when the piece is eaten), D500 and D343 (mouth points, listener only when needed), P20 (draw line margin), D107 (unchanged), D19 danger places (soft cost, unchanged); reads D18's look writer. F2.7 meat components: unchanged, since a piece never becomes an item. Also serves D23 part C (scraps: dropped pieces and the dropped-meat take), D24 rule 4 (a piece eaten fills the meal reserve), D26 part B (the thrower's credit), D28 part B (fetch shares the mouth). Decided (lead, 2026-12-08):
- N32: an animal that gets no place at a feeder or carcass (it joined the queue) takes one piece at its turn and eats it nearby; a carnivore parent carries a piece to its young from any meat source it may eat from (carcass, carnivore feeder, dropped meat). Changes the BL F2.4 head-contact rule ("Eating and drinking count only when the head touches the food, water or feeder"): the take needs head contact, eating a carried piece does not.
- N32 follow-up (lead, 2026-12-09): yes, young (growth ≤ 0.5) take and carry a piece like any animal.
- N39 follow-up (lead, 2026-12-09, D23): a parent never blocks the piece it dropped for its own young (part C).
Still open: none.
A dropped piece is a food-piece entity, not an item, so no food or genome value is created: players and hoppers cannot take it (technical default).

**What the plan already has.** Sources in order: dropped items, carcasses, feeders, diet blocks (BL F2.4). A feeder or carcass edge gives spots; a hungry animal that finds every spot claimed joins a queue; within a group higher dominance first, then the longest wait; between groups the longest wait; an eater leaves when full, or after 600 ticks while others wait; a herd member with no spot may use other food after 30 s (BL F2.0 "Feeding together", D57, D111). Plant blocks use block claims and dropped items have no claim, so neither has a queue. A bite takes one item and adds its tier value; a scavenger bite takes one share of the carcass pool (species hunger × growth) into hunger with no item (BL F2.1, F2.4). D6 part H: the feeder keeps portions by item plus one anonymous bucket; an eater debits the oldest portion it may eat. Raw meat from a carcass carries a genome component (BL F2.7). Each young saves its parents' UUIDs (BL F2.5). Activity ladder: AVOID, FIGHT, HUNT, FEED, REST, HERD_TRAVEL, … (BL F2.0 part A). Mouth points per species, with the opening point between the front teeth (D500, BL F2.3). Carrying a carcass or a player needs artist clips (BL "Not in Beta", D516); one small piece at the mouth is no body contact and needs no clip.

**In game.** Six Velociraptors at a two-spot Carnivore Feeder: the leader and the next eat at the tray; each of the others, when its turn comes, snatches one chicken and trots 8 to 12 blocks off to eat it, so the line moves fast. A T. rex mother eats at a Triceratops carcass 30 blocks from her nest, picks up one piece of meat and carries it home; her hatchling looks up, and the meat goes from her mouth to the hatchling, which eats it. A full raptor mother whose chick is hungry walks to the feeder, waits her turn, takes one chicken and brings it. A raptor that a player scares while carrying drops the chicken on the ground.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `CarriedFood` | piece (`FoodPiece`), kind TAKE_AWAY / FOR_YOUNG, phase WALK / OFFER, young UUID (FOR_YOUNG only), deadline long (absolute), offerDeadline long or `NEVER` (set in OFFER), repickUsed boolean, source packed long (where it took), eatPoint packed long or none | saved on the carrier (NBT `CarriedFood`); server |
| `FoodPiece` | immutable record: food = an item id (feeder portion, dropped item) or a carcass species id or ANONYMOUS(feeder class MEAT / PLANT); value float, finite, > 0 (hunger units, fixed at the take); display item id; origin FEEDER / CARCASS / DROPPED; filler UUID or none (FEEDER only); thrower UUID or none (DROPPED only, D26 part B) | inside `CarriedFood`, a `FoodPieceEntity` or a pending drop; no ItemStack, no components |
| `CARRIED_ITEM` | ItemStack of the display item, count 1, no components, built new; EMPTY when none; shared with D28 fetch (one carried thing at a time) | synced entity data, written on take, on end and on load (D28 restores the display of a saved FetchCarry) |
| `FoodPieceEntity` | (FoodPiece, despawnAt long, forYoungOf UUID or none: the carrier of a FOR_YOUNG piece it dropped, D23 part C); synced `DISPLAY_ITEM` (count 1, no components), set before `addFreshEntity`, so the pairing bundle carries it to every client that starts tracking (vanilla `ServerEntity.sendPairingData` sends non-default entity data) | entity, saved; drawn by vanilla `ThrownItemRenderer` through `ItemSupplier.getItem()` = `DISPLAY_ITEM` |
| `PendingPieceDrops` per level | ≤ one entry per failed drop: (FoodPiece, pos, despawnAt, forYoungOf) | level saved data; retried every 20 ticks; an entry past despawnAt is removed (as the piece would have despawned) |
| queue purpose | FEED or FOR_YOUNG, on each queue entry | F2.0 queue entry field, not saved (as the queue) |
| `YoungIndex` per level | parent UUID → loaded young ids | server, not saved |
`CarryKind`, `PieceOrigin`, `CarryPhase` and the feeder class are enums with an explicit `id` for NBT (never `ordinal()`). Pure rules sit in `FoodCarryRules`. One `FoodCarrier` per animal owns every write; each transition first checks that the holder's `CarriedFood` is still that piece, so a second callback in one tick (death, AVOID, a behaviour stop) finds none and does nothing.
Decode (load of `CarriedFood`, a `FoodPieceEntity` or a pending drop): absent tag = none (legacy saves). Invalid record: an unknown enum id, a value that is not finite or not > 0, an unknown food item or carcass species, FOR_YOUNG with no young UUID, a missing deadline, OFFER with no offerDeadline. An invalid record is dropped once with one log line: no piece, no drop, no eat, no debit (its source was debited at the take and is never re-debited), CARRIED_ITEM EMPTY. An unknown display item alone keeps the piece and draws `minecraft:beef`. An absent `forYoungOf` is none.

**Update.**
```
A. Piece moves (server, game thread).
   eligible(x, piece) (at every take for x, every hand-over and every eat of a FoodPieceEntity): item food ->
     in x's diet with a diet value > 0 (G21a), x's refused food only in URGENT or HARMFUL (D6); carcass ->
     x eats carcasses (F2.1 scavenger set), its own species' carcass only while it starves (BL F2.6 own
     species); ANONYMOUS(class) -> x's diet holds that class (the feeders x may use, D6 part H). A parent's
     take for its young checks eligible(y, piece) for the young it carries to.
   take(a, source): only if a.CarriedFood and a.FetchCarry (D28) are none, a alive, not downed (D12), and the
     serving is eligible. piece = source.takeServing(a), one call that debits exactly one serving or nothing
     (Optional):
     feeder: the D6 part H debit of the oldest portion a may eat, anonymous included (the bite order); food =
       its item, or ANONYMOUS(the feeder's class) for an anonymous portion; value = a's bite value of it;
       display = its item (anonymous: the first item of a's diet tag, display only); filler = the feeder's
       last hand-filler at this take (D495) or none (a hopper fill cleared it).
     carcass: one scavenger share of the pool, as a bite (BL F2.1); food = the carcass species; value = the
       share; display = that species' raw meat item; filler none.
     dropped meat item (parents only, part C; skipped while blocked, D23 part C): the ItemEntity's stack
       shrinks by 1 (discarded at 0); food = the item; value = the item's tier value; display = the item;
       thrower = the item's thrower UUID, always (D26 part B).
     None: false. Else a.CarriedFood = piece; CARRIED_ITEM = new display stack. A take is not a bite: no eat
     path, no hunger, no cooldown, no meal reserve (D24 rule 4).
   eat(holder, piece, x): holder = the carrier or a FoodPieceEntity; x = the eater (the carrier itself, the
     young at a hand-over, or any animal at a FoodPieceEntity). One game-thread step: the holder still holds
     this very piece (else nothing); x alive, loaded, not downed (a downed animal eats only by D12 owner care)
     and eligible(x, piece) (else nothing: the holder keeps it). Then clear only that holder (its CarriedFood
     and CARRIED_ITEM, or discard the entity; x's own CarriedFood is never touched), then x's eat path once
     with v = x's bite value of the item for an item food, else piece.value (eat clip where Done; the need
     cooldown only if this meal meets the need, BL F2.4, D160; the D24 rule 4 meal reserve fill with v).
     Origin FEEDER with a filler: one D1 feeder meal for x (D495 +2 to the filler, x's animal-wide cooldown
     and the filler's care lock on x). Origin DROPPED with a thrower: D26 part B's snapshot is taken at the start
     of eat(), before x's eat path; its credit is keyed by the thrower UUID, no live player needed. Each here and nowhere else.
   contact(a, y) (hand-over and offer): box gap <= hand_over_gap, |feet y difference| <= 1 and the segment
     between the two eye points hits no block collider (vanilla LivingEntity.hasLineOfSight): no hand-over
     through a fence or a floor.
   drop(a, at): one game-thread step: piece = a.CarriedFood (none -> nothing); clear a.CarriedFood and
     CARRIED_ITEM first (so a callback during the spawn finds nothing to move); then FoodPieceEntity(piece)
     with DISPLAY_ITEM set and forYoungOf = a's UUID when the carry was FOR_YOUNG (else none), at `at` when BodyFit.reachY reaches the ground there, else at a's feet (default
     `at`: a's position + horizontal facing × (w/2 + 0.5)). addFreshEntity false: a alive in this level and
     not leaving it -> a.CarriedFood = piece again and CARRIED_ITEM set (retry next tick); in the death step
     or before a dimension change -> PendingPieceDrops entry at that position (single owner, saved; delivered
     when its chunk accepts the spawn, never twice).
   FoodPieceEntity: a dropped-food source for animals (F2.4 source order, first; skipped while blocked, D23
   part C), eaten only by eat(); despawns at despawnAt = spawn + 6,000; the vanilla spawn and its pairing data
   carry DISPLAY_ITEM; value, filler, thrower stay on the server.
B. Take-away turn (N32 part 1). Queue entries carry a purpose: FEED (a hungry eater, admitted and removed by
   the hunger rule as today) or FOR_YOUNG (a parent's provide trip, part C: admitted and kept whatever the
   parent's hunger, removed when it has no wanted young left). A granted turn has one owner, q, and one
   outcome fixed at the grant, when a freed spot goes to the next queued q by the existing order (D57, D111):
   q joined the queue (every spot was claimed when it came), not downed, CarriedFood and FetchCarry none, and
   the source holds a serving eligible for q (for FOR_YOUNG: for the young) -> a TAKE of exactly one serving:
   kind FOR_YOUNG for a FOR_YOUNG entry, else TAKE_AWAY; any age (N32 follow-up), hungry or full, the last
   waiter too. Otherwise a full turn. Wait ring, rank, claim expiry, the 30-s alternative and leaving the
   queue beyond 8 blocks are unchanged.
   TAKE: q walks to the spot and claims it as today; on head contact take(q, source) at the bite moment of its
   eat clip (Done species; the Gallimimus and the Velociraptor Sorna model take at contact with no clip, as
   their bites do), then releases the claim at once (the queue picks the next) and sends the same one-shot
   feeder-departure event as an ordinary meal end, so D16 trigger 1 (back off the spot, then turn) runs through
   the one move controller before the walk below starts.
   Then `EatCarriedFood` (FEED, ahead of ordinary food seeking; TAKE_AWAY only): eatPoint = the first of 8
   samples on a ring of eat_away_min..max blocks round the source (CarriedFood.source, saved, so a load picks
   again from it) with BodyFit.reachY != NaN, outside the wait radius, the spots and their walk lanes, inside
   the herd area for a herd member; samples outside every live D19 danger place are tried first, the rest
   after (places stay a soft cost). None: q's own wait point on the 6-block ring (outside spots and lanes by
   D111). Walk at graze speed 0.6 through the need-walk path budget (D19 route cost applies). A budget
   refusal (DEFERRED, D19 part C) keeps its one request queued: not a failure. NO_PATH or PARTIAL: eat where
   it stands if outside the spots and lanes, else one path to its wait point. At the point, or that path
   failing, or at deadline = take time + take_away_max_ticks: eat(q, piece, q) where it stands once outside
   the spots and lanes; on a spot or lane it first steps straight out of them (shortest move), and eats where
   it stands at deadline + 100 at the latest. Still hungry: it may queue again, as any eater.
C. Parent carry (N32 part 2). Parent: an adult (growth > 0.75) of a carnivore species (the F2.0 hunting set:
   T. rex, Velociraptor, Dilophosaurus) with own young in YoungIndex. wanted(y), the one validator used live,
   on every re-pick and on load: y alive, loaded in the parent's level, actual growth <= 0.5, within
   carry_range, hunger <= 0.75 (WANTS or lower), not claiming a spot or queued at a source. Pick: the
   hungriest wanted young, tie nearest.
   Trigger 1, its own meal: at the end of a full turn (a spot it got without queuing) at a carcass or
     carnivore feeder (full, or the turn limit) with a wanted y: take(parent, source) as its last head contact,
     then release the spot (one more serving in the same turn's owner, never a second owner).
   Trigger 2, provide: every 20 ticks, phased by id, a parent with a wanted y, CarriedFood and FetchCarry
     none, not in AVOID, FIGHT or HUNT, on no tame stay or follow order, thirst not URGENT: `ProvideForYoung`
     (FEED, ahead of ordinary food seeking; runs full or hungry). It goes to the first reachable meat source
     by the F2.4 order: dropped meat (not blocked, D23 part C) -> take at head contact; carcass or carnivore
     feeder -> a free spot: claim it, one take, release (as a TAKE); every spot claimed: join the queue with
     purpose FOR_YOUNG; its turn is part B's FOR_YOUNG TAKE (one serving, hungry or full).
   Both: kind FOR_YOUNG, young = y, deadline = now + trip_max_ticks, saved.
   `CarryToYoung` (FEED, ahead of ordinary food seeking): path to y at the need-walk speed; re-path only when
   y moved > 2 blocks, at most once per 20 ticks. Delivery glance: inside 8 blocks of y, before the hand-over,
   at most once per 20 ticks: when y holds no live D18 attention of any kind and runs no ApproachFoodHolder,
   look(y, FOOD, parent, 40) through D18's look writer (y only looks); a held-food look or walk is never taken
   over, and the glance just waits for the next 20-tick check while y stays inside 8.
   Hand-over, checked each tick in WALK and OFFER: wanted(y), y awake, not in AVOID or FIGHT, and contact(parent,
   y) -> eat(parent, piece, y). Not yet: phase OFFER on the first contact, offerDeadline = now + offer_wait_ticks
   (set once, absolute); y farther than hand_over_gap in OFFER -> the parent re-paths to it (phase OFFER kept,
   deadlines unchanged). At offerDeadline: y within hand_over_gap + 2 with contact's floor and wall test ->
   drop(parent, y's feet) (y finds dropped food first, BL F2.4); else drop(parent) at its own drop point.
   wanted(y) false on the way: re-pick once (repickUsed) by the same pick; none -> drop(parent). deadline ->
   drop(parent). One piece per trip.
   A piece dropped from a FOR_YOUNG carry holds forYoungOf = the parent: by D23 part C (lead, 2026-12-09) the
   parent never blocks it for any of its own young, so y eats it with the parent standing over it; any other
   larger body, and the parent for any other eater, blocks it as any dropped piece.
D. YoungIndex. The young's saved parent UUIDs are the authority (BL F2.5); parents keep no list. A young adds
   itself under each saved parent on hatch and on load, and removes itself on unload, removal, death,
   dimension change or growth past 0.5. A parent absent at hatch, or a young from an old save, is found once
   both are loaded.
E. Ends (ladder: AVOID, FIGHT, HUNT above FEED; REST, HERD_TRAVEL and below rank lower, so a carrier finishes
   first). AVOID or FIGHT start, D12 downed, death (in the death step, once): drop(a). HUNT start, URGENT thirst,
   a tame stay or follow order: TAKE_AWAY → eat(a, piece, a) where it stands; FOR_YOUNG → drop(a). Dimension
   change: drop(a) before it leaves (a failed spawn goes to PendingPieceDrops at the origin, part A).
F. Reload. A loaded CarriedFood (decoded as in State) sets CARRIED_ITEM and resumes its saved phase with its
   saved absolute deadlines; a load itself never eats or drops. TAKE_AWAY walks on to eatPoint (picked again
   from the saved source if none saved). FOR_YOUNG resolves y by UUID and runs part C's wanted(y) and pick,
   exactly as live: false -> the one re-pick if unused, else drop. A deadline that passed while unloaded
   fires on the first tick, exactly as live.
G. Drawing (F2.3, client). The render state takes CARRIED_ITEM on extract (a vanilla ItemStackRenderState; the
   renderer never reads the entity). A carried-item layer, last in the F2.2 layer order, draws it at the
   active model's D500 opening point (measured per model: the Velociraptor Nublar and Sorna rigs each need
   their own) from the bone-position listener (added only on frames where the animal carries, D343), flat
   across the mouth line, at item_scale world size, dividing out the pose scale. Shown by the D8 band() rule
   on the 32-block line with the P20 4-block margin: on nearer than 28, off farther than 36. An active model
   with no measured D500 point draws no piece; the carry still works unseen.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Pieces per carrier | 1 | piece | One visible piece, no hoard | N32; the mod refuses a second while carrying (CarryComponent.java:28-33) |
| Serving | one bite: a D6 portion at the eater's bite value, or one scavenger share | hunger units | A take is worth what a bite is; nothing is created | BL F2.1, F2.4; D6 part H |
| Eat-away ring | 8..12 | blocks from the source | Eats in sight, out of the line (wait radius 6) | Nublar's own |
| Take-away limit, lane step-out cap | 400, + 100 | ticks | Never wanders off with it; never eats on a spot or in a lane unless stuck there | Nublar's own |
| Carrier growth | any age, no key | growth fraction | A queued hatchling takes and carries too | N32; lead (N32 follow-up) |
| Carry range | 48 | blocks | A parent does not cross the map; bred young follow within 16 anyway | Nublar's own; FollowParent stops at 16 (BL F2.1) |
| Hand-over gap, offer wait, trip limit | 1.5, 200, 1,200 | blocks, ticks, ticks | Mouth to mouth; a sleeping young finds it on waking | Nublar's own; gap below the arrival 1.75 + w/2 (BL F2.4) |
| Dropped piece life | 6,000 | ticks | Lasts as a dropped item does | vanilla `ItemEntity.LIFETIME` 6,000 |
| Item draw size | 0.5 | blocks | Readable on a T. rex and a raptor | Nublar's own; the mod draws at scale 1 by default (CarrySpec.java:9) with per-rig overrides, dividing out the pose scale (CarriedItemLayer.java:90-94) |
| Draw line | 32, margin 4 | blocks | No flicker at the line | F2.3 layer line; P20 |

**Data and config keys.** No species key ("carnivore" is the F2.0 hunting set). TOML, server unless stated; out-of-range values clamp unless stated:
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| `food_carry.eat_away_min`, `.eat_away_max` | double | 6..24 | 8, 12 | min < max, else both default |
| `food_carry.take_away_max_ticks`, `.offer_wait_ticks`, `.trip_max_ticks` | int | 100..2,400, 20..1,200, 200..6,000 | 400, 200, 1,200 | clamp |
| `food_carry.carry_range`, `.hand_over_gap` | double | 16..96, 0.5..3 | 48, 1.5 | clamp |
| `food_carry.item_scale` (client) | double | 0.25..1 | 0.5 | clamp |

**Tests.** Each asserts the move first, then the bound.
- Unit `FoodCarryRules`: TAKE when queued, including the last waiter, a young at growth 0.3 and a hatchling at growth 0.08; a leader that found a free spot → full turn; a FOR_YOUNG entry → a FOR_YOUNG take, hungry or full; a FEED entry that turns full leaves the queue, a FOR_YOUNG entry of a full parent stays and leaves when its last wanted young is gone; parent pick takes the hungriest wanted young; a young at hunger 0.8, queued, or growth 0.51 → not wanted; eligible(): a Triceratops is offered a carcass piece → false; a T. rex its own species' carcass piece → false, true while starving; an anonymous MEAT piece for a herbivore → false.
- GameTest, feeder: Carnivore Feeder seeded with known portions, 2 spots, 4 raptors at hunger 0.5 → the first two eat full turns; the third and fourth turns are TAKEs; at each actual TAKE the test logs the portion list and asserts that the oldest portion eligible then (anonymous included, wherever it stands then) falls by exactly 1; the spot is free within the eat clip length + 20 ticks, each eats 8 to 12 blocks away and its hunger rises by exactly one bite value; total debits = bites + takes; the queue order equals the F2.0 order test (leader, rank, wait). A queued take with a clear rear exit → the carrier backs off the spot (D16 trigger 1) before the next eater arrives; with a blocked rear exit → it turns in place and leaves; neither eats on a spot or lane.
- GameTest, carcass: a dead Triceratops carcass with a known pool, 2 spots, 3 T. rex → the third's TAKE lowers the pool by one share; eaten away, hunger + one share; a pool with 0.3 of a share left → the TAKE carries 0.3 and the pool is empty; no item entity at any time.
- GameTest, conservation: a carrier killed, made to flee (AVOID) and downed in the same tick → exactly 1 FoodPieceEntity, CARRIED_ITEM empty, pool or portions debited once; another animal eats the piece → hunger + value once and the piece is gone; a player and a hopper cannot take it. Apart: an uneaten piece despawns at 6,000.
- Unit `FoodCarrier` (fake source and spawner): take on a depleted source → false, no field; take while carrying, or while FetchCarry is set → false, source unchanged; spawner returns false on a live carrier → the carrier keeps the piece and drops on the next call; a spawner that calls drop() and eat() back during its spawn → the nested calls find no piece, one entity results; spawner false in the death step and before a dimension change → one PendingPieceDrops entry, delivered once when the spawner accepts, saved across a reload; drop then eat in one tick → the eat finds none; eat by a holder that no longer holds that piece → nothing; a young carrying its own piece B receives piece A → A's holder is cleared, the young keeps B.
- Unit, decode: an unknown kind id, value NaN, 0 or negative, FOR_YOUNG with no young, OFFER with no offerDeadline, an unknown food item → dropped once with one log line, no debit, no drop, CARRIED_ITEM empty; an unknown display item → the piece kept, drawn as `minecraft:beef`; a saved FoodPieceEntity or pending drop with no `forYoungOf` → none, with one → kept across save and load; no tag → no piece.
- GameTest, D495: player A fills the feeder by hand, player B tops it up (last hand-filler B); a raptor takes → the eat gives B +2 once on the eater's row, A nothing; the piece dropped and eaten by another raptor → B +2 on that raptor's row once; the eater's animal-wide feed cooldown running → 0; B care-locked on the eater (B hit it) → 0; a hopper fill before the take → filler none, nobody credited; a hopper fill after the take → still B; an unload, reload and eat → +2 once. A take itself gives nobody anything.
- GameTest, N48 and N44: player P drops a chicken; a raptor mother takes it and hands it to her chick → P gains 7.5 on the chick's row once (D26 part B), P offline at the hand-over → 0; the chick's meal reserve = the piece's value (D24 rule 4), the mother's reserve unchanged by the take.
- GameTest, parent: a T. rex mother at a carcass 30 blocks from her hungry hatchling → after her meal the pool falls by 1 share, she walks to it, the hatchling looks at her once on entry, eats (hunger + one share), she never holds two; the hatchling asleep → the piece lies at its feet after 200 ticks with forYoungOf = the mother, and it eats it on waking while she still stands over it; a hungry raptor beside it does not take it while she stands there; a TAKE_AWAY piece dropped in fright → forYoungOf none; a full raptor mother with a hungry chick 6 blocks away and a Carnivore Feeder 20 blocks away, both spots taken → she queues while full, takes exactly one portion at her turn and hands it over; the same with the mother hungry → one portion, handed over, her hunger unchanged; she is the last waiter → the same; debits = 1 each. A Triceratops parent → never makes a FOR_YOUNG carry, and a queued Triceratops still takes away at a herbivore feeder.
- GameTest, hand-over: the chick behind a fence 1 block away → no hand-over through it; on a ledge 2 blocks above → none; downed → none (only D12 owner care feeds it); the chick walks away in OFFER → the mother follows and hands over at contact, never at a distance; at the offer deadline with the chick 10 blocks off → the piece lands at the mother's drop point, not at the chick; the chick joins a feeder queue on the way → re-picked as live; the chick unloads apart → re-pick, else drop; it returns before the deadline → handed over.
- GameTest, look: a chick walking to a keeper who holds food (a D18 FOOD look and approach lease) → the delivery glance never takes its look, the approach keeps running; the approach ends inside 8 blocks → one glance at the next 20-tick check.
- GameTest, parent ends: the young dies on the way → re-pick once, else the piece is dropped; a trip blocked for 1,200 ticks → dropped; a mother made to hunt mid-trip → dropped; a TAKE_AWAY raptor ordered to follow → eats where it stands.
- GameTest, save: save, unload the chunk and reload (not only the roundtrip command) mid-walk, mid-offer, before an eat point was picked and after the deadline passed while unloaded → the piece is kept, the phase and deadlines are the saved ones, the eat point is picked from the saved source, it is eaten or dropped once, no second debit; a young from an old save and a parent absent at hatch → found after both load, parent first or young first; a mother with nine wanted young, one growth-frozen at 0.3 and the hungriest → she carries to that one, and the index lists all nine; a young moved to the Nether → gone from the index at once, back when it returns.
- GameTest, eat point: all ring samples inside a danger place → it eats at one of them; a pen too small for the ring → it eats at its wait point, never on a spot or lane; the exit path budget-refused for 60 ticks → it waits for the queued request, no failure; the deadline reached on the tray → it steps off the spot, then eats.
- Fabric client GameTest (hidden desktop): an observer that starts tracking mid-carry sees the piece within one tick; the T. rex's piece is drawn at the opening point within 0.1 block while it walks; a Nublar-model Velociraptor with a measured point draws its piece, a Sorna-model one with none draws nothing while it carries; at 27 → 37 → 30 → 27 blocks the piece goes off once past 36, stays off at 30 and comes back once inside 28; a client that joins after a beef and a chicken piece were dropped (and after a server reload) draws each with its own item; CARRIED_ITEM and DISPLAY_ITEM sync are ≤ 32 bytes each and carry no component, value, filler or thrower.
- GameTest, cost: 30 raptors (6 parents with 12 young, 12 others) at 2 carnivore feeders and one carcass, and 10 Triceratops at a herbivore feeder, for 2,400 ticks, young moving → first ≥ 1 juvenile take, ≥ 1 parent delivery and ≥ 1 Triceratops take-away, counted; then ≤ 1 path request per carrier per 20 ticks within the BL F2.5 budget; carry entity-data writes = 2 per piece; carry transfers counted apart from vanilla item and feeder updates; debits = bites + takes. Timing measured apart.

**Cost.** Event-driven: a take, eat or hand-over is one step; carriers are at most the queue turnovers plus one per parent with a hungry young, not the herd size. A carrier adds one path per trip, re-paths ≤ 1 per 20 ticks through the existing budgets, ≤ 8 reach tests for the eat point. Parent: one YoungIndex read per 20 ticks (≤ its own young). Network: 2 entity-data changes per piece of ≤ 32 bytes; a dropped piece is one vanilla spawn whose pairing data carries DISPLAY_ITEM (≤ 32 bytes), and one removal. Pending drops: only failed spawns at death or departure, one retry each per 20 ticks. Client: one item draw per carrier inside the draw line.

**Do not copy.**
- The mod moves a whole ground stack into the mouth (CarryComponent.java:32-44): here one serving, debited once from a counted source.
- The mod draws the piece at the head bone or a named carry bone with a default offset and per-rig overrides of offset, angle and scale (CarrySpec.java:8-20, CarriedItemLayer.java:47-62): here the measured D500 opening point per species, with no offset table.
- The mod saves where the piece came from as a victim id, which bars stashing it (CarryComponent.java:51-58, 64-68, 120-128): here no stash and no theft; the piece is eaten, handed over or dropped, and only the feeder filler (D495) and the thrower (N48) are kept.

**Art needed.** No new clip or model. The take and eat use each species' eat clip where the Art list marks it Done (T. rex, Velociraptor Nublar model, Dilophosaurus, Triceratops `eat1`; Brachiosaurus `eatingtall2`); the Gallimimus Eat row is Missing and the Velociraptor Sorna `eat` Needs export, so they take and eat with no clip until Done, as their bites do. Walking with a piece uses the walk clip; the Velociraptor Sorna `walk` Needs export and the Gallimimus `move.walk` Needs conversion (D345). The carcass piece draws as the species raw meat item: all six raw meat sprites are Ready to import (Art list, F2.1); until imported the piece draws as vanilla `minecraft:beef`. The D500 mouth points per model are F2.3 measuring work (the two Velociraptor rigs apart); until a model has them its piece is not drawn.

### D22. Clip aliases, blinking and washable marks
Package: F2.3 (rules 1 and 2), F2.6 with F2.2 (rule 3). Each rule stands alone.
Decided (lead, 2026-12-08):
- N16 (rule 1): a species file may point a named action at another existing clip of that species; a bad name fails the file. No template language. Adds to F2.3 clip selection.
- N17 (rule 2): awake animals near the player blink on rigs that have closed-eye layers; a rig without them never blinks. Moving pupils wait for a movable pupil and are not designed here. New.
- N19 (rule 3): an owner can put a washable mark on an animal. It does not touch DNA or the genetic colour layers and wears off; other players see it (G65a: so another visitor can identify it). The overlay and the applicator are new art. New; Art list need.
- N19 follow-up (lead, 2026-12-09): a mark lasts 72,000 ticks (3 in-game days); 16 dye colours; the applicator is the "Animal Marker" (16 uses, the proposed recipes); a mark comes off in water, by the owner's sneak-use with any marker, and a new mark replaces an old one.
- N17 follow-up (lead, 2026-12-09): an animal lying down awake (F2.0 "Resting") has its eyes open and blinks like any awake animal; only sleep closes the eyes. Replaces today's eyelid layer while resting (`CommonClientClass.java:109`).
Still open: none.

#### 1. Clip alias (N16)
**In game.** A species whose artist made one clip that fits two actions can use it for both with one line of data, for example `"call": "roar"` for a species with a roar clip and no call clip. No code change and no copied clip.

**Today.** `AnimationChoice` gives each action an ordered list of candidate clip names; a species plays the first it has, or a random one of those it has for the variant actions attack, eat, drink and idle, else the action's fallback (`AnimationChoice.java:7-16`). The client asks `DinoAnimationAvailability`; the server reads lengths with `DinoAnimationLengths` from the classpath file (`DinoAnimationLengths.java:23-29`), which F2.1's bake replaces with baked tables per model: length, event and hit ticks, moved bones (BL 3710-3715). F2.0 adds a separate server-picked idle pool (`idle_pool`, BL 3227, 3264-3268).

**Aliasable actions**: every `AnimationChoice` name in lower case (`walk`, `run`, `attack`, `flinch`, `roar`, `call`, `sentry`, `startled`, `idle`, `sit`, `rest`, `swim`, `eat`, `drink`, `get_up`, `dead`) and any action F2.3 adds later (for example limp). An `idle` alias replaces the main idle (the first idle candidate: the one `mainIdleOnly`, the get-up fallback and herd travel play); the variant pick and the F2.0 `idle_pool` keep naming their own clips, and a pool entry may name the same clip.

```
// Species file, new optional key:  "animation_aliases": { "call": "roar" }
load (server, inside SpeciesReloadListener.decodeAll, BL 559): the file fails (D436: built-in file used, the log
  names the file and key) if a key is not an action id; a value is not a string of 1..64 characters; no model of
  this species has the value as a baked clip; or the clip fails the action's bake rules on every model that has it
  (an attack alias needs a `hit` marker and a striking bone, D335).
  Keys are action ids, values are clip names: two namespaces. A value is resolved once and never looked up as a
  key, so {"call": "roar", "roar": "call"} is two direct maps; no chain or loop can exist.
resolve(model, action), per active model (Velociraptor Nublar and Sorna JP3 have different clips, BL 3959-3961):
  the alias, if that model's baked table has the clip and it passes the action's bake rules; else today's
  candidates on that model. Cache (entity type, model id, action key) → the validated alias or the available
  candidate set with each clip's immutable metadata (length, events); never a drawn clip. Action keys keep
  the main idle (IDLE_MAIN: the alias or the first idle candidate) apart from the variant idle pick (today's
  weighted draw), so an idle alias never enters the variant draw. A species' entries are dropped when its
  aliases change, all entries on a bake or resource reload.
start(action): an alias -> its clip; else today's weighted draw (AnimationChoice.pick) from the cached set,
  drawn anew at every start of attack, eat, drink and variant idle, so each run may differ; only the running
  instance is frozen.
Server-owned actions (every action the server starts or times: attack, flinch, roar, call, sentry, startled, eat,
  drink, get_up, sit, rest, dead): resolve once at the start. The synced pose state (BL 3681-3684: animation id,
  start tick, loop flag) carries that clip id and the logical action id (one more byte, its lower-case name's
  explicit id, never the enum ordinal), both saved with the running action. Pose, length, server events, hit
  tick and striking bone all come from that one baked clip until the action ends, also across a reload during
  the action.
Client-chosen loops (walk, run, swim, main idle): the client resolves with the alias map it holds.
sync: SpeciesClipAliasesPayload. At login a full snapshot; the client replaces its whole map (never keeps a
  previous server's). After a reload only the species whose effective map (after any D436 fallback) changed,
  each with its full new map (empty = removed); no packet when nothing changed. Codec: species ≤
  SpeciesSyncPayload.MAX_SPECIES; per species the entity type id and ≤ the AnimationChoice count of entries
  (action id as its lower-case name ≤ 32 characters, clip name ≤ 64); a longer string, a count over the bound
  or an unknown action id fails the decode of the whole packet: the client keeps its last valid maps (no
  partial install) and logs one line. Each species map is built and validated complete before it replaces
  the old one. Never the enum ordinal.
client: a clip its resources lack (a resource pack) → the synced logical action's own candidates, then the
  fallback, visual only: the missing clip's client events do not fire; server events are unchanged. One log
  line per species.
  The bake hash check on join (BL 3713) keeps its own mismatch rule.
```
- An alias can name only a clip of the same species' models, so BL 3268 ("never play another species' clip") holds.
- Tests: Unit, the codec: an unknown action key, a value on no model, and an attack alias to a real clip with no `hit` marker each fail the file and leave the built-in values; an attack alias to a marked clip loads; `{"call": "roar", "roar": "call"}` loads, and each action resolves to the other's native clip; a snapshot packet with one valid species and one entry with an unknown action id → decode fails, the client's previous map (holding a valid alias) is unchanged; a count over the bound → the same. Unit, draws (fixture bake table with two attack clips, seeded RandomSource): two attack starts on one rig with rolls 0.1 and 0.9 → the two clips, each run's length its own clip's; an `idle` alias → the main idle plays the alias, the variant draw never returns the alias clip unless the pool names it. Unit, per model (fixture bake tables): an alias whose clip only the Nublar Velociraptor model has → that model plays it with its length, the Sorna model plays its own candidate with its own length. GameTest (Brachiosaurus: `call` 4.0432 s = 81 ticks, `roar` 9.5 s = 190 ticks, both Done, Art 1171-1172): first assert the two clip ids differ and their lengths are 81 and 190; with a test pack `"call": "roar"` a call one-shot carries clip id `roar` and lasts 190 ticks; a reload that removes the alias during that call leaves it on `roar` to tick 190; the next call is `call`, 81 ticks, on server and client. Client GameTest: after login the client map equals the server's; a no-op reload sends 0 alias packets; a reload whose Brachiosaurus file breaks (D436, built-in has no alias) sends one packet that removes it; joining a second server with no aliases keeps none; a client resource pack lacking `roar` draws the native call while the server still times 190 ticks; the same for a client that starts tracking mid-call after a reload removed the alias (the synced action id says `call`), and a native roar on that client falls back through the roar candidates, never to `call`.
- Cost: validation once per species per reload; one snapshot per login, a packet per reload only on change; candidate sets cached, one weighted draw per action start as today; one byte more in the pose state of a running server-owned action; no per-tick work.
- Do not copy: FAUNA chains up to 8 templates and, on a loop or a missing template, logs a problem and loads the rest (`BindingSource.java:49`, `120-140`). Nublar has no templates and fails the file.

#### 2. Blink (N17)
**In game.** A Triceratops or Gallimimus near the player, standing or lying down awake, closes its eyes for a moment every 5 to 20 seconds; so does one that lies collapsed (D12) but awake. A sleeping or dead animal does not blink: its eyes stay shut.

**Which rigs blink.** A rig blinks when the active model, skin set and gender has a wired eyelid layer; the check reads the layer list, so a set blinks as soon as F2.2 wires its eyelids. Wired today: Triceratops Nublar (JP) female and male (Art:893, 906) and Gallimimus JP female and male (Art:1279, 1287) (`CommonClientClass.java:109`, `123`, `149`, `165`). Done, not wired: Velociraptor Nublar female (Art:431, `CommonClientClass.java:72`); the male shares the female file only after the artist confirms (Art:423). Ready to import: Gallimimus JW (Art:1301, 1308), Triceratops Sorna (Art:937, 947), Velociraptor Sorna (Art:472, 482). No eyelids: T. rex (Missing, Art:245-246), Dilophosaurus, Brachiosaurus.

```
// Client only. No server timer, no packet, nothing saved.
// Per animal: BlinkClock {long next, long closedUntil, boolean wasEligible}, owned by that animal's DinoAnimator (one per entity),
// never by the shared renderer, so animals never blink in step.
sleepShut = sleeping (the synced sleep state)            // sustained sleep closure (N17 follow-up: only sleep)
deadShut  = dead (the death render, deathTime > 0)       // apart from sleep; no blink work either
// Resting awake and a living, awake D12 collapse are neither (N17 follow-up: lying awake = eyes open and
// blinking): today's eyelid-while-resting rule is removed; a downed animal is not forced shut.
client tick, for each animal whose layers run this tick (the layer runner's client tick, BL 4253-4260):
  eligible = blink_distance > 0 && an eyelid layer on this model, skin and gender && !sleepShut && !deadShut
             && distance to camera <= blink_distance
  if !eligible: closedUntil = 0; wasEligible = false; continue
  if !wasEligible || restart (D397 rule, BL 4260: first tick in view, a move > 16 blocks in one tick, not
       stepped > 10 ticks):                                  // also waking, coming into range, a layer re-enabled
       next = now + draw(1..400); closedUntil = 0; wasEligible = true   // open on the restart tick
  else if now >= next: closedUntil = now + close_ticks; next = now + 100 + draw(0..300)
render state extraction: eyelidVisible = sleepShut || deadShut || now < closedUntil
draw: reads eyelidVisible only and writes nothing.
```

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Gap between blink starts | 100 to 400 | ticks, uniform | `FaunaDispatcher.java:56-65` (the reset draw: 100 + a draw of 0 to 300) |
| First blink after a restart | 1 to 400 | ticks | Nublar's own: never on the restart tick |
| Eyes closed | 3 | ticks | Nublar's own |
| Distance | 32 | blocks to the camera | Nublar's own |

Keys (client TOML, clamp): `detail.blink_distance_blocks` (int 0..64, 32; 0 = no blinking, checked first), `detail.blink_close_ticks` (int 1..10, 3).
- Tests: Unit, `BlinkClock` with injected draws: restart draw 1 → open on the restart tick, closed on ticks +1 to +3, open on +4; restart draw 400 → first closed tick +400, none before; gap draws 0 and 300 → the next start exactly 100 and 400 ticks after the previous one; the observation window runs from the restart tick to +400 + close_ticks − 1, so it holds the last allowed start and all its closed ticks; blink distance 0 → never closed, also at distance 0; sleeping or dead → eyelid visible and the clock not stepped; downed and awake → blinks like a standing animal, eyelid not shown between blinks; resting awake → the same; a clock whose next lies in the past when it becomes eligible again (waking, coming back inside blink range, the layer disabled then re-enabled) → restarts open, first closed tick ≥ +1 after that tick, never in that tick; two animals with different draws keep separate deadlines; two extractions in one tick give the same bit and leave the clock unchanged; the animal removed → its clock goes with its animator. Client GameTest: a Triceratops at 10 blocks, standing, lying down awake and collapsed (D12) awake, each shows its eyelid layer for 3 ticks in a row at least once in the 403 ticks from the restart tick to +402; lying down awake it also shows no eyelid on most of those ticks (open eyes, not today's resting eyelid); at 40 blocks never; a sleeping Triceratops shows it every tick; a Dilophosaurus never draws an eyelid layer; on the baked and the layered render path after a resource reload; the network log shows no packet from blinking.
- Cost: per animal in view, a few compares per client tick and a draw every 100 to 400 ticks; per frame one bit read; nothing on the server.
- Do not copy: FAUNA runs the timer on the server for every animal and sends the blink as an event (`FaunaDispatcher.java:56-65`, `FaunaBase.java:2931`): Nublar keeps it local to the viewer.

#### 3. Washable mark (N19)
**In game.** An owner uses the marker on their animal: a coloured mark appears on its flank, and every player sees it. It wears off after three in-game days; a swim washes it off sooner, rain does not. The owner can rub it off with a sneak-use of any marker, or mark over it in a new colour. The mark never reaches DNA, eggs, clones or the colour layers.

| State | Type | Lives where |
| --- | --- | --- |
| `markColour` | int, 0 = none, else dye id + 1 | synced entity data (on change only); saved on the animal |
| `markUntil` | long, absolute game time | saved on the animal, server only |
| `wetAccrued` | int 0..`wash_ticks`: game ticks of observed continuous immersion | saved on the animal (NBT `MarkWet`) |
| `lastWetObs` | long game time of the last tick it was seen wet, `NEVER` | server field, not saved (a load resumes, see below) |

```
use (server, mobInteract with InteractionHand.MAIN_HAND holding the marker; a click on a body part reaches
  it once, D434). The marker acts from the main hand only: a marker in the off hand is never read, so an
  empty main hand runs D11 and D18 part E as decided, and a main-hand marker click is never an empty-hand
  click (no D11 arm, no touch look). The client predicts SUCCESS for the owner's main-hand marker click, else
  as D18 part E.
  not the animal's owner now (F2.6; after a transfer the former owner is not, D11) → refused, item unchanged,
     action bar "Not your animal".
  sneak → remove: if markColour != 0: clearMark(); no use spent; never applies.
  else, the animal's active layout (model, skin set, gender) not in `projectnublar:mark_layouts` → refused,
     no use spent, action bar "This animal can't be marked yet".
  else → apply (a new mark replaces an old one; the same colour is a refresh): code = marker dye id + 1
     (1..16; white is 1); if markColour != code: markColour = code (one synced change);
     markUntil = now + duration_ticks; wetAccrued = 0; lastWetObs = NEVER; one use spent.
server tick of the animal, only while markColour != 0:
  if now >= markUntil: clearMark()
  else if isInWater():
     wetAccrued += (lastWetObs != NEVER && now - lastWetObs <= 20) ? now - lastWetObs : 1
                  // ticks the entity skipped inside a short gap count; after an unload or a longer gap the
                  // exposure resumes from what was saved, unloaded time is not counted
     lastWetObs = now; if wetAccrued >= wash_ticks: clearMark()
  else: wetAccrued = 0; lastWetObs = NEVER                    // one observed dry tick resets it
load: markColour outside 0..16 → 0 with one log line; lastWetObs = NEVER; if markColour != 0 && now >=
  markUntil: clearMark()     (game time; no D-row governs it)
draw (client): colour = DyeColor.byId(markColour - 1), decoded once at extraction; markColour 0 = no pass.
clearMark(), the only way a mark ends: markColour = 0 (one synced change); markUntil = 0; wetAccrued = 0;
  lastWetObs = NEVER
```
`projectnublar:mark_layouts`: a data list of layout ids (model, skin set, gender) whose mark overlay row is Done, each with its overlay texture; validated on load (an unknown model or texture fails the entry with one log line). It grows as the artist delivers overlays and confirms shared UV layouts; until a layout is listed, its animals cannot be marked and no use is spent.
- Rain does not wash a mark off; rain stays off until the lead says otherwise.
- Animal Marker item: one item; its dye colour (one of the 16, a component) and its uses (vanilla `max_damage` 16 and `damage`) are stored on the stack. Fresh: 16 shapeless data recipes, 1 stick + 1 white wool + 1 dye → a marker of that dye's colour, damage 0 (16 uses). Recolour: marker + another dye → an own special recipe (`MarkerRecolourRecipe`, a custom crafting recipe with its own assemble): the result is a copy of the input marker with every component kept (damage included) and only the colour changed; vanilla shapeless and transmute recipes do not fit (shapeless makes its fixed result; transmute applies the input's components over the result, so the old colour would stay). Each apply adds 1 damage; at 16 it breaks. It is in the mod's creative tab. `colour` in the pseudo-code is the marker's colour.
- Render order (rules 2 and 3), on both paths: F2.2's baked path, where `applyRenderLayers` returns at once (`2026-10-08-dino-layer-baking-design.md:69-74`), and the layered fallback. Skin (baked texture or layers) → coat overlays → eyelid overlay → mark overlay → wound marks. Eyelid and mark are overlay passes outside the bake: never in the genome bake key, each with the F2.2 overlay bone mask (BL 3925-3930), cleared on a resource reload, drawn with the same vanilla entity render type as `DinoLayer` (no own shader). No mark pass when markColour == 0 or the layout is not in `projectnublar:mark_layouts` (a mark stays saved and draws again if its layout is listed later).
- Not genetic: not in the genome, the sequencer or F1.5 colour layers; eggs, young and clones start unmarked.
- Ships when both art rows are Done; GameTests use a test-only marker and texture.

| Value | Start | Unit | Measured from |
| --- | --- | --- | --- |
| Duration | 72,000 | ticks | `paint/paint.json:3`; lead (N19 follow-up) |
| Wet time to wash | 40 ticks in a row | game ticks of observed immersion; observations ≤ 20 apart count their gap | `paint/paint.json:7-10`; `PaintComponent.java:94-113` counts every wet tick and resets on a dry one (water only in BoD); the 20-tick gap is Nublar's own |
| Marker uses | 16 | uses | Nublar's own; lead (N19 follow-up) |

Keys (server TOML, clamp): `marks.duration_ticks` (int 1,200..168,000, 72,000), `marks.wash_ticks` (int 1..200, 40).
- Tests: GameTest, through the real `mobInteract` route: the owner marks a tamed raptor → colour set, one use spent, one synced change; a non-owner's use is refused, item and mark unchanged; a use on a body part spends exactly one use; after a GIVE transfer (D11) the former owner's use is refused and the new owner's works; a sneak-use with the marker in the main hand removes the mark, spends nothing, applies nothing and arms no D11 transfer (no pending transfer, no action bar); a marker in the off hand with an empty main hand → D11 runs as decided, the mark and the marker unchanged; a same-colour refresh moves `markUntil` and sends 0 colour updates, another colour exactly 1. A white and a black marker each apply (markColour 1 and 16), replace, save and load, draw as white and black, and are removed; a saved markColour of 17 → 0 on load with one log line. An animal whose layout is not in `projectnublar:mark_layouts` → refused, no use spent, no mark; for each listed layout (test list: one per model, female and male) → applied, drawn and removed. GameTest, washing: 39 wet ticks, 1 dry, 39 wet → kept; 40 in a row → cleared on the 40th; `wash_ticks` 1 → cleared on the first wet tick; 200 → kept at 199, cleared at 200; a new mark after 30 wet ticks needs a fresh 40; the animal's ticks skipped for 5 game ticks while wet (a test hook that skips its entity tick) → the 40 game ticks still clear it on time, not 45; 200 ticks of rain in the open → kept. GameTest, marker: each of the 16 dyes with a stick and white wool crafts a marker of that colour with 16 uses; a blue marker with one use left + a red dye → a red marker with one use left, whose next apply breaks it; the 16th apply of a fresh marker breaks it; a red marker on a blue-marked animal → red, `markUntil` restarted. GameTest, time and save: the mark ends on the tick of `markUntil`; saved before and loaded after it → cleared on load; saved after 30 wet ticks → cleared after 10 more wet ticks after the load; three unload and reload cycles inside one continuous swim → cleared once 40 wet ticks have accrued, never restarted; remove, save, load, reapply → a new mark with its full time. GameTest: genome bytes equal before and after; an egg of a marked parent hatches unmarked. Fabric client GameTest (the client observes; the owner is a server-side test player): the mark layer shows within 2 ticks of the apply, removal clears it, a client that joins after the apply sees it, on the baked and the layered path after a resource reload. Client check on the first real layout whose art row is Done, apart from the test texture: the mark shows on both flanks and from above, and removal leaves no mark texel.
- Cost: one int synced per animal; per marked animal per tick one long compare and one stored-flag read; 100 marked animals: 200 such reads per tick, no block read. One synced change per colour change and per clear.
- Do not copy: BoD throws the paint (`paint/paint.json:2`, a paintball item), so any player can mark any animal: here only the owner.

**Art needed.**
- Mark overlay texture, one per model texture layout: Tyrannosaurus, Velociraptor Nublar, Velociraptor Sorna (JP3 model, Needs export), Dilophosaurus, Triceratops, Brachiosaurus JP1, Brachiosaurus JP3 (Needs export), Gallimimus. A white patch the game tints, on both flanks and seen from above, flat, no shine. Every other Beta skin set and gender uses its model's overlay only after the artist confirms it shares that UV layout: T. rex Buck male; the Velociraptor crest and quill sets; Dilophosaurus JPTG and JWD; Triceratops Sorna; Brachiosaurus JW; Gallimimus JW. A set with its own layout needs its own overlay. Each overlay, once Done, is listed in `projectnublar:mark_layouts`; an unlisted layout cannot be marked.
- Marker item sprite, 16 × 16, vanilla style, with a white part that the game tints with the dye colour.
- For blinking only, not required: eyelid layers for the JP T. rex (Art:245-246), Dilophosaurus and Brachiosaurus.

### D23. Space between animals: giving way, crowding, scraps and rivals
Package: F2.6 (displays, `GiveWay`, `Shoo`), F2.5 part B (rival memory, herd steering), F2.4 (scraps). Serves: D165 and D166 (personal space: N38 adds the answer toward animals; no home territory: unchanged), D57 and D111 (feeding order: unchanged; no animal with a spot or queue place is shooed), D524 (fight record: read; N40 adds the rival), D528 (bluff: the target's own response comes first), D108 and D496 (a stay or go-there spot is kept), D63 and D164 (herd alarm and roar fright: unchanged), D438 (lists: read only; a predator and its prey never crowd), D21 (dropped pieces; its `forYoungOf` mark), D19 (picks, beds), D20 (`herdOf` of a young), D1 part M (its displays), D16 (reverse triggers: unchanged). Decided (lead, 2026-12-09):
- N37: an animal at which a warning display is aimed gives way for up to 80 ticks, longer the closer it stood; no fight. Changes the F2.6 warning display, which only faced its target.
- N38: an animal crowded inside its personal space by an animal of another herd or species steps back up to 40 ticks, warns up to 80, stops when the other leaves; no attack, no grudge; herd mates keep the feeding queue. Adds to D165 and D166 (answered only toward players).
- N39: a hungry animal skips a dropped piece of food while a larger animal stands over it, and picks another or waits; hunger keeps rising; feeders do not change. A dropped item had no claim.
- N40: an adult keeps its personal-space distance from its last rival for one in-game day; the memory never starts a fight. Adds to D524.
- N38 follow-up (lead, 2026-12-09): at a feeder or carcass the feeding queue wins: an animal that holds a spot or a queue place there is not shooed (part B).
- N38 follow-up (lead, 2026-12-09): a predator and its prey (D438) never crowd each other; only the hunt and flee rules answer them (part B).
- N39 follow-up (lead, 2026-12-09): a parent never blocks the piece it dropped for its own young (part C; D21 part C marks the piece).
How the rows fit (resolved in their wording): N38's warn phase is a display, so N37 makes the crowder give way. N40 keeps its distance with N38's step and with its picks. Displays aimed at an animal: the leader contest (`ChallengeGroupLeader` faces both, `ThreatDisplay` plays `roar` and its sound), D1 part M at a remembered attacker when it plays a clip (face only aims nothing), the F2.6 warning before an attack (with D528 the first and second warning of one fight are one encounter; the bluff run itself is no display), and N38's warn phase. Each crowded animal answers for itself: two animals inside each other's space both step back. A vanilla animal has no personal space: it never shoos, it is only a crowder, and it gives way to a display aimed at it. "Steps back" is a walk away, not D16's reverse gait (D16's three triggers stay). AVOID by a threat, FIGHT and HUNT end every space act. The hand-over from mouth to mouth (D21 part C) is a direct transfer, never a dropped piece; N39 meets it only when D21 drops the piece for a young that missed the hand-over.
Still open: none.

**In game.** A Triceratops of a second herd walks up to a grazing one. The first steps away for two seconds; when the other keeps coming, it stops, faces it and roars, and the newcomer turns off and keeps clear for a few seconds. Nobody is hurt and nothing is remembered. A cow that wanders into a Triceratops's space is roared off and ambles back to grazing after a few seconds. A Gallimimus that walks past a resting T. rex gets no roar and no step back: between hunter and prey only the hunt and the flight count. At a feeder nobody is shooed out of the queue, whatever herd it belongs to. After a leader contest the two step apart. A small raptor that smells a dropped chicken under a T. rex's snout leaves it and takes another piece, or waits, getting hungrier, until the T. rex moves off; a T. rex hatchling eats the piece its mother dropped for it while she stands over it. Two T. rex that fought keep apart for the rest of the day: neither grazes, rests or waits for food beside the other, and they walk the journey apart.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `SPACE_ACT` | GIVE_WAY (warner UUID, until long, keepOut double) or SHOO (crowder UUID, phase STEP / WARN, phaseStart long, stepOnly boolean) | server memory, expiry at its end (GIVE_WAY ≤ `give_way_max_ticks`, SHOO ≤ step + warn ticks; ≤ 200 and ≤ 400 at the key maxima); not saved, a reload ends it |
| `giveWayRestUntil`, `shooRestUntil` | long game time | fields, not saved |
| `shooCursor`, `scrapCursor` | int list index | fields, not saved |
| `Rival` | (UUID, until long game time) or none | saved on the animal (NBT `Rival`); server only |
| `VanillaGiveWay` per level | vanilla entity id → (warner id, until, keepOut, away point, last path tick) | server, not saved; removed at until, on entity removal and on level unload |
Pure rules sit in `SpaceRules` (inside test, crowder test, give-way time, coalesce and rest, scrap block test, rival update). Nothing new is synced; the display uses the existing clip and sound sync.

**Update.**
```
A. Give way (N37). Event: one aimed display starts (list in the header). If t is itself displaying (a
   contest), this runs when t's own display ends. A D528 target response (a flee species flees, a standing
   animal runs its stand-or-retreat test) runs first; t then needs no AVOID_TARGET, ATTACK_TARGET or hunt
   target. t awake, not downed (D12), alive, same level, now >= t.giveWayRestUntil, on no stay order and
   not at a reached go-there spot (D108: stay blocks social moves; D496). d = horizontal distance(t, warner).
   ticks = round(give_way_max x clamp(1 - d / (reach_factor x ps(warner)), 0, 1)); ticks < 1: nothing.
   t holds a live GIVE_WAY: coalesced, nothing changes (no new warner, no later until). t holds a SHOO: replaced.
   t a Nublar dinosaur: SPACE_ACT = GIVE_WAY(warner, now + ticks, ps(warner)). t a vanilla Animal:
   VanillaGiveWay entry (warner, now + ticks, ps(warner)). At its end (until or cleared): t.giveWayRestUntil =
   end + give_way_rest_ticks, so a crowd of warners holds t at most give_way_max of every give_way_max + rest.
   ps(x) = x's personal_space_radius (D165, as F2.6 reads it). dir(from, x) = horizontal unit(x - from), or
   the reverse of x's body facing when the centres are under 0.01 apart. away = warner + dir x (keepOut + w/2).
   `GiveWay` (AVOID; the AVOID activity enters on AVOID_TARGET, or on SPACE_ACT GIVE_WAY while t is inside(warner,
   t) of part B; flight behaviours require AVOID_TARGET, so this is never a flight: D2's FLEE_MODE, FLEE_FAILS
   and D523 count read nothing of it; a CORE check clears SPACE_ACT in the tick an AVOID_TARGET, ATTACK_TARGET
   or hunt target appears, so flight, fights and hunts win). runFor(until - now). Walk to away at graze speed
   0.6: one path at start through the need-walk budget, a new one only after the warner moved > 2 blocks,
   at most once per 20 ticks. t no longer inside: the behaviour stops, SPACE_ACT stays to until, and t's
   picks (graze spot, food or water point, wait point, eat point, wander target, bed candidate) skip points
   within keepOut of the warner (one UUID lookup per pick; D19 part D's all-skipped rerun applies).
   No ATTACK_TARGET, D524 record, D1 row, stress.
   Vanilla Animal (goal or brain AI): a mixin at the head of `Mob.serverAiStep` (one empty-map check per
   vanilla mob tick; an id lookup only when the map has entries) reads its entry. Live, warner loaded, the mob
   inside(warner, mob), not panicking (hurt in the last 100 ticks, on fire or freezing), not leashed or ridden:
   path to away at speed 1.0 (once, then as above), tick its navigation, move, look and jump controls, and
   skip its goals and brain for this tick. Else its own AI runs unchanged; at until the entry is removed.
B. Crowding (N38). inside(a, e): horizontal centre distance < ps(a), the vertical extents of the two boxes
   overlap (one floor), and vanilla hasLineOfSight(a, e) (block colliders: a fence, wall or floor between them
   fails it; tested last, and every 20 ticks while a shoo runs). The same test starts and ends a shoo.
   crowder(a, e): e an Animal (a Nublar dinosaur or a vanilla animal; no player, no Enemy), alive,
   inside(a, e), not sameHerd(a, e), no D1 ThreatBook row matches e (D1 parts G and M answer it), not
   queued(e), and not huntPair(a, e).
   queued(e): e holds a claimed spot or a queue entry at a feeder or carcass (F2.0; the per-animal test D21's
   wanted(y) reads; the queue drops an entry beyond 8 blocks, so e is at that source). The queue wins there.
   huntPair(a, e): a's D438 `prey_preferences` or `avoids` holds e's clade, or e's (a dinosaur) holds a's (a
   clade sits in one list at most, so `never_attacks` is never one of them). Only the hunt and flee rules
   answer such a pair. A vanilla animal has no lists: only a's are read.
   sameHerd: same DinoGroup; a saved parent or young of a; herdOf(e) == herdOf(a) != none (D20 part G, so a
   young counts with its herd); or both groupless and of one species (neither is of another herd or species).
   Every 20 ticks, first due phased by id, for a that is awake, not downed, in no AVOID, FIGHT or HUNT, with no
   SPACE_ACT, now >= shooRestUntil:
     Rival (N40) first: a's live Rival r, resolved by UUID in this level, with inside(a, r) -> crowder r,
       stepOnly = not crowder(a, r).
     Else read up to shoo_entries entries of NEAREST_LIVING_ENTITIES from shooCursor; an entry at
       horizontal distance >= ps(a), or the list end, sets shooCursor = 0 (the list is sorted by distance);
       else shooCursor += entries read. Every body inside ps(a) is tested within ceil(k / shoo_entries)
       checks for k bodies inside (100: 13 checks, 260 ticks). The first crowder e: stepOnly = false.
     SPACE_ACT = SHOO(e, STEP, now, stepOnly).
   `Shoo` (AVOID; the activity also enters on SPACE_ACT SHOO; same clearing; runFor(step + warn ticks)),
   checked each tick: e gone, or not inside(a, e): end.
     STEP: walk to a + dir(e, a) x (ps(a) - d + w/2), fixed at STEP start, graze speed 0.6, one path through
       the need-walk budget, a new one only after e moved > 2 blocks, at most once per 20 ticks. A tame on a
       stay order or at a reached go-there spot stands instead.
     After shoo_step_ticks: stepOnly -> end; else WARN: stop, face e, play the species warning clip once
       where the Art list marks it Done and warningCooldownUntil has passed (D1 table; then set the cooldown),
       else face only. WARN is a directed display aimed at e: part A runs for e at its start. It raises no D63
       herd alarm and no D528 bluff; D164's roar fright of nearby passive mobs and villagers stays as decided.
     After shoo_warn_ticks: end. On any end the move and e's pressure stop; a playing clip runs to its end
       unless a higher activity takes over (D1 part M; the T. rex `roar` is 150 ticks).
   End: shooRestUntil = now + shoo_cooldown_ticks. Never ATTACK_TARGET, D524, D1 row, stress, saved data.
C. Scraps (N39). In the F2.4 food search (dropped-items source) and D21's dropped-meat take, for a hungry animal
   a (hunger in WANTS or lower). Candidates: the dropped-food entries of its item list (diet ItemEntity or D21
   FoodPieceEntity), nearest first; each search tests up to 8 from scrapCursor and the next search goes on
   after the last tested (wraps), so a ninth piece is reached.
   blocked(p): one getEntitiesOfClass(Animal, box at p grown by maxHalfWidth + scrap_reach horizontally and
   1 vertically). Blocker L: not a, not the parent that dropped this piece for its young when a is one of
   its young (the FoodPieceEntity's `forYoungOf` == L's UUID and a's saved parent UUIDs hold it, D21 part
   C, BL F2.5; for any other eater that parent blocks as any body does), alive, standing (not lying, asleep or downed), larger (volume w x w x h
   above a's; h = D14 `BodyMass.heightBlocks` for a dinosaur, the box height for a vanilla animal; w the box
   width), L's box grown by scrap_reach horizontally holds p, and L's feet y within p.y - 1 .. p.y + 1.
   maxHalfWidth = the largest box half width of any loaded species at full growth (cached on species reload).
   The first unblocked candidate is the target; all tested blocked -> the next source in the F2.4 order; none ->
   no target this search (it waits; hunger drains as decided). While it walks to p: every 20 ticks and at the
   take or eat, blocked(p) -> drop the target and search again. No claim, nothing saved; feeders and plant
   claims unchanged.
D. Rival (N40). On each D524 result between two dinosaurs (win by retreat, retreat or kill), each adult side
   (growth > 0.75 at that moment) replaces its Rival: opponent alive -> (opponent UUID, now + 24,000);
   opponent killed -> none (the last rival is dead). The memory is read only here; no sensor, target or
   fight rule reads it.
E. Keeping the distance (N40), outside AVOID, FIGHT and HUNT, while Rival is live and r is loaded in this
   level (one hash lookup per pick):
   - picks skip a point within ps(a) of r: graze spot (FollowFormation.pickSpot), D19 bed candidates (a Bed
     inside is not used tonight and is not a failed night), the D111 wait point, the D21 eat point, the idle
     wander target, a leader's journey target. All skipped: a need pick (graze spot, wait point, eat point,
     bed) runs again without this filter (D19 D) and r's stepOnly shoo does not run while a walks to or uses
     it; a wander or journey pick takes nothing this time;
   - a feeding turn whose spot lies within ps(a) of r is passed once per wait: a keeps first place, the next
     waiter eats; at a's next turn it eats there wherever r stands;
   - part B's stepOnly shoo when inside(a, r), across groups and during HERD_TRAVEL, except
   - HERD_TRAVEL with r in a's group: no stepOnly shoo; HerdMoveControl adds r to its neighbour masks with
     radius ps(a) instead of the hard minimum (one extra neighbour per evaluation).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Give-way time | round(80 × (1 − d ÷ (2 × ps(warner)))) | ticks | 80 at the warner, 40 at the edge of its space, none at twice its space | 80: the mod's `challengeWindow = round(80 × heard strength)`, 80 = alarm half-life 400 ÷ 5 (Representation.java:342-347, MannerTuning.java:13, KnowTuning.java:15); distance term Nublar's own (Nublar has no heard-strength input; distance stands in for it) |
| Give-way rest | 80 after each give-way | ticks | A crowd of warners holds an animal at most half the time; it still reaches food and water | Nublar's own |
| Step, warn | 40, 80 | ticks | Short and readable | N38; the mod's dwell 40 then 80 (Shoo.java:135-137) |
| Step target, speed | out to ps + w/2, graze 0.6 | blocks, speed setting | Clears its own space | the mod backs to between its space and space + width at 0.4 (Shoo.java:84-87); target and speed Nublar's own (herd graze speed) |
| End rule | not inside (distance ≥ ps, other floor, or a block between) | blocks | "Stops when the other leaves" | Nublar's own; the mod steps down below 0.66 of its tolerance (Shoo.java:139-141) |
| Shoo rest, entries | 200 after each shoo, 8 per check | ticks, entries | No rocking; bounded scan | Nublar's own |
| Scrap reach | 1.0 around the larger body's box, feet within 1 of the piece | blocks | "Stands over" it | Nublar's own; not the BL F2.4 arrival gate (1.75 + w/2, an eater's arrival before head contact); the mod weighs every body inside the eater's own space (Larder.java:183-195) |
| Rival memory | 24,000 from the result | ticks | One in-game day | N40, D524 |

**Data and config keys.** No species key (reads `personal_space_radius`). TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `space.give_way_max_ticks`, `.give_way_rest_ticks`, `.give_way_reach_factor` | int, int, double | 0..200, 20..400, 1..4 | 80, 80, 2 |
| `space.shoo_step_ticks`, `.shoo_warn_ticks`, `.shoo_cooldown_ticks` | int | 0..200, 0..200, 20..2,400 | 40, 80, 200 |
| `space.shoo_entries` | int | 1..16 | 8 |
| `space.scrap_reach_blocks` | double | 0.5..2 | 1.0 |
The rival day (24,000) is decided, not a key.

**Tests.** Each asserts the effect first, then the bound.
- Unit `SpaceRules`: give-way at d 0, 8, 12, 16 with ps 8 → 80, 40, 20, 0; a second warner while one is live → same warner and until; a display at end + 79 → none, at end + 80 → starts; sameHerd for one group, parent and young, a young whose herdOf is the group, two groupless Gallimimus (same), groupless against a member (crowder), two species (crowder), a cow (crowder); inside() false through a fence, with no vertical overlap, true for overlapping centres with dir = reverse facing; blocked(p) at the box + 1.0 exactly → true, + 0.01 → false, feet 1.01 below p → false, a villager or a zombie → false, the `forYoungOf` parent over its own young's piece → false for that young and for its sibling, true for an unrelated smaller eater, a parent over a piece with no `forYoungOf` → true for its own young; queued(e) with a spot or a queue entry → no crowder, a cow at the feeder with neither → crowder; huntPair T. rex (prey list holds ornithomimosaurid) and Gallimimus → true both ways, Triceratops and Gallimimus → false; rival: retreat with B, then kill C → none.
- GameTest, N38 (A Triceratops of herd G, B Triceratops of herd H): B AI off at 7.9 → A steps, and the shoo ends on the tick the distance reaches 8 with no roar. A with a wall at its back, B AI off at 6 → at tick 40 A faces B and plays `roar` once; the shoo ends at 120; no ATTACK_TARGET, D524 record or ThreatBook row, stress unchanged; no new shoo before tick 320, one after. B at 8.0 → none. B with AI → B gives way and leaves 8; A's shoo ends that tick. A and B both with AI at 6 → both step back. B 4 blocks away behind a fence, or 4 blocks above on a floor → none. A tame A on a stay order → it moves < 0.5 and warns at tick 40. At the key maxima (200, 200) with B held → the shoo ends at 400.
- GameTest, exemptions: a G mate at 3 blocks, A's own calf and a groupless Triceratops pair → no shoo; H's calf following its H mother inside 8 → shoo; a T. rex with a hunt target near a Gallimimus → hunt and flee rules only, no SPACE_ACT on either; a Gallimimus held (AI off) inside a full resting T. rex's space → no SPACE_ACT on either over 400 ticks, while the same Gallimimus held inside A's space → A shoos it; sleeping A → none; at a herbivore feeder a Gallimimus of herd H holding a spot, and another holding a queue place in the wait ring, each inside A's space → no shoo of either over 400 ticks and the F2.0 order test passes for both herds; a third H Gallimimus standing at the feeder with no spot and no queue place → A shoos it.
- GameTest, herd of 100: one H Triceratops and A's Rival each behind 8 nearer G mates of A → A steps from the Rival at its first check and shoos the Triceratops within 13 checks.
- GameTest, N37: a Triceratops with a ThreatBook row plays part M at a pack-A raptor 6 blocks away → the raptor walks to ≥ 8 blocks and comes no closer until tick 50 (round(80 × 0.625)); the same raptor holding a hunt target → no give-way, the hunt runs; a Sorna-model raptor as warner (no Done clip, face only) → no give-way; a sleeping target → none; a tame on stay → it stays within 0.5 of its spot. Two warners take turns at the only food and water source of an urgent-hungry and urgent-thirsty raptor → it eats and drinks within 400 ticks, and no give-way is longer than 80 or starts within 80 of the last. A D528 bluff (warning, run, second warning) at a standing Triceratops → its stand-or-retreat test runs; at most one GIVE_WAY that fight, none while it holds AVOID_TARGET or ATTACK_TARGET. A crowder warned beside a G herd and three cows → only the crowder holds GIVE_WAY; no G member gets AVOID_TARGET or an alarm from it. A cow with its own AI warned at 4 blocks → it is ≥ 8 away within 60 ticks, comes no closer until its until tick, then its stroll or tempt moves it again; a cow hit during it panics at once. Contest: both animals keep apart for their ticks after the displays end. A reload during a give-way → no SPACE_ACT, no error.
- GameTest, N39: hungry raptor, chickens at 4 and 10 blocks, an adult T. rex standing over the near one → it eats the far one; one chicken only → it does not come within the T. rex's reach for 600 ticks and its hunger falls as with no food; the T. rex walks off → it eats within 40 ticks; another raptor over the piece → eaten (not larger); the T. rex lying beside it, or standing 3 blocks off it, or on a floor above it → eaten; a villager or iron golem over it → eaten; eight chickens each under a T. rex and a ninth free → the ninth eaten within two searches; a FoodPieceEntity behaves the same; a Carnivore Feeder beside the T. rex → the queue runs as decided. A T. rex mother misses the hand-over and drops the piece at her hungry hatchling's feet, standing over it → the hatchling eats it within 40 ticks; a hungry raptor beside it (not her young) → it does not take that piece while she stands there.
- GameTest, N40: T. rex A and B of two groups fight until B retreats at T → both hold Rival until T + 24,000; through T + 23,999 no graze, rest or wait pick of either lies within 10 blocks of the other; all candidates inside → the need pick is used and no stepOnly shoo runs while A eats there, a wander pick takes nothing; B walked to 6 blocks of A while A grazes → A steps away, no warn; B at the only feeder → A eats at its second turn; at T + 24,000 the memory is gone; roundtrip and a chunk unload keep it; no ATTACK_TARGET from it through the day; a juvenile (growth 0.7) in the fight writes none; A retreats from B, then kills C → A holds none. Rival in A's own group on a journey, and rivals in two groups travelling side by side → after settling, ≥ 80 % of sampled ticks with the two ≥ 10 blocks apart.
- GameTest, cost: 100 Gallimimus (herd G) and 20 Triceratops (herd H) in one pen, 2,400 ticks → shoos > 0 first; then ≤ shoo_entries entries read per animal per check, ≤ 1 SPACE_ACT per animal, ≤ 1 path request per space act plus 1 per 20 ticks, ≤ 8 scrap queries per search, 0 new packet types, one clip start and one sound per played warn. Repeated at shoo_entries 16 with every animal phased to one tick → ≤ 120 × 16 entry tests in that tick. Timing measured apart.

**Cost.** Crowding: ≤ shoo_entries list entries per animal per check; 100 animals at the default: 40 entry tests per tick on average, and when phases meet at most N × shoo_entries in one tick (1,600 at 100 animals and 16), all plain compares; one line-of-sight ray only for an entry that passes every other test, and one per 20 ticks while a shoo runs. Give-way: one event per aimed display, ≤ 1 path plus 1 per 20 ticks; vanilla: one empty-map check per vanilla mob tick, an id lookup only while entries exist. Scraps: ≤ 8 box queries per food search that has dropped food, each over the sections around one piece. Rival: one hash lookup per pick, one extra steering neighbour. No pair table: each animal holds ≤ 1 SPACE_ACT, 2 rest times, 2 cursors and 1 Rival (≈ 40 bytes saved). Clip and sound: one clip state change and one sound per played warn through the existing sync; no new packet type. Nothing grows with the square of the herd.

**Do not copy.**
- The mod keeps a pressure and crowding value for every animal it knows (Representation.java:325-341, Knowledge.java:1195-1225): here one act, one rest time and one rival per animal.
- The mod lets a warn escalate to an attack (Shoo.java:108-117): here the shoo ends after the warn.
- The mod lowers appetite for every looming body by a squared depth and trait weights (Larder.java:183-195, Arousal.java:30-33): here one clear test, the piece skipped while a larger body stands over it.

**Art needed.** No new clip. The warn plays each species' warning clip where Done (D1 part M table: Tyrannosaurus, Triceratops, Brachiosaurus `roar`); the Velociraptor screech (Placeholder), Dilophosaurus `intimidate` (Needs conversion) and the Gallimimus (no warning clip, D218) face only, and the warn still counts as a display. Walking away uses the walk clip as decided per species.

### D24. Fights and needs: breaking off, drowsiness, healing and the meal reserve
Package: F2.6 (rule 1, the fight re-check), F2.4 (rules 2 to 4: sleep, regen, hunger). Each rule stands alone. Serves: D523 (its re-check and never-retreat cases), D524 (not written by a break-off), D389 (hunts keep it), D496 (defend mode answers new harm), D528, D529, D2 (`CORNERED`, `DEFENDING`, fight episode), D5 effect 4, D16 (sleep debt), D105, D272, D109, D7, D12, D26, D258 to D261, D15, D21, D525, N61 and N62 (spit). Decided (lead, 2026-12-09):
- N41: a fight that is not a hunt ends after 200 ticks with no hit landed and no ground gained; the never-retreat cases stay. Adds to D523 (retreat on health only). A break-off is not a D524 retreat.
- N42: the drowsy roll rises up to 2 times with the stamina spent that day; never sleep outside the rest window. Changes the flat drowsy roll of F2.4 (BL F2.4 Sleep: 1/30 per second).
- N43: no natural healing while hunger is urgent (below 25 %); healing does not cost hunger. Adds to D109.
- N44: a meal fills a hidden reserve equal to the food's tier value; sprinting and fighting spend it before hunger drops; no new bar. Adds to the F2.4 hunger rule.
How the rows fit (resolved in their wording): N41's clock does not run while a warning display or a D528 bluff of the fighter plays, so a T. rex roar (7.5 s) and a bluff cannot end a fight before its first strike; D529 circling counts like any other movement. "No hit landed" is a hit by either fighter on the other (direct or by its projectile); a third party, fire or a fall is no hit of this fight. N42: "that day" is the last 24,000 ticks of game time, whatever the animal's rhythm; it multiplies D5's gene factor on the same roll; D16's debt is neither read nor written by it. N43 treats D7's wound mending as natural healing, so a wound clock pauses while hunger is urgent; D12's stand-up floor of 15 % is the collapse rule, not regen, and stays. N44: F2.4 hunger drains by time only (D258), so "sprinting and fighting spend it before hunger drops" means sprinting and strikes now cost hunger, the reserve paying first; the time drain never touches the reserve; stamina costs are unchanged. Costs are measured from the mod.
- N44 follow-up (lead, 2026-12-09): a second meal tops the reserve up to that food's value; meals do not add up (4 units left and a 2-unit meal leave 4; 2 left and a 4-unit meal leave 4).
Still open: none.

**In game.** A raptor that cannot reach a player on a ledge snaps at the air, then after 10 s turns away and goes about its day; it comes back only if the player hits it or its owner is attacked. A Brachiosaurus, a mother over her chick and a cornered animal fight on. A raptor pack that chased all day settles to sleep first when its night window comes, never earlier. A wounded raptor that is starving does not heal, and its leg wound stays until it is fed. A T. rex that has just eaten a whole cow can chase a goat across the paddock with no visible change to its hunger; the same chase on an empty stomach shows on the hunger readout.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `FightWatch` | opponent UUID, episode id (D2), fromHunt boolean, bestGap double, noProgress int ticks, lastCheck long, displayTicks int (display or bluff ticks since lastCheck) | field on the fight behaviour, not saved (fights are not saved; a reload starts a new watch) |
| `FIGHT_BROKEN_OFF` | (opponent UUID, episode id) | server memory, expiry `break_off_memory_ticks` |
| `SpendRing` | float[24] stamina units, each finite ≥ 0; long ringHour = game time ÷ 1,000 of the newest slot | saved (NBT `SpendRing`); absent or invalid → zeros, one log line |
| `nextRegenAt` | long game time or none | field, not saved; on load none (scheduled by the next eligible step, no catch-up) |
| `MealReserve`, `ExertionDebt` | floats, finite; 0..hunger maximum, ≥ 0 hunger units | saved (NBT `MealReserve`, `ExertionDebt`); not synced; invalid → 0 |
D7 owns its pause fields (`woundPaused`, `woundRemain`). Pure rules in `FightWatchRules`, `DrowsyRules`, `RegenGate`, `MealReserveRules`.

**Update.**
```
1. Break-off (N41). A non-hunt fight starts when FIGHT runs with ATTACK_TARGET o for a new D2 episode or a new
   o; fromHunt = the target came from this animal's hunt (D521 included): D389 governs, nothing here runs.
   start: bestGap = gap (D389's gap measure), noProgress = 0, lastCheck = now.
   hit landed (after-damage event, damage > 0, the attacker or the projectile's owner is one fighter and the
     victim the other): noProgress = 0 on each live watch of that pair.
   D523 20-tick re-check (same phase): gap < bestGap - gain_blocks -> bestGap = gap, noProgress = 0;
     else noProgress += (now - lastCheck) - displayTicks. lastCheck = now, displayTicks = 0.
     noProgress >= break_off_ticks and not neverRetreat -> close(this, o).
   neverRetreat (D523, unchanged): Brachiosaurus; a parent that guards young or eggs; no flee path (D2
     CORNERED present); a cornered adult Gallimimus (D2 DEFENDING).
   close(x, y), keyed by (x, episode), a second call does nothing: clear x's ATTACK_TARGET; an attack track
     of x whose hit tick has not come ends with no hit; FIGHT_BROKEN_OFF = (y, episode). Then the same for y
     when y is a dinosaur with a live non-hunt watch on x and no neverRetreat case (both stalled by the same
     hits and gap); a hunt of y (D389) or a never-retreat y fights on. No D524 record, no AVOID_TARGET, no stress.
   While FIGHT_BROKEN_OFF lasts, its sensors and the F2.6 warning do not target y again. New harm after the
   break-off starts a fight as decided, as a new episode: y hurts x or x's young, or, in defend mode (D496,
   the vanilla tamable pattern), y becomes the owner's new last attacker or victim.
2. Drowsy (N42). Every F2.4 stamina debit c > 0 (the spend calls only; a clamp after a lowered maximum, a
   reload or a set is no debit): advance SpendRing to hour = gameTime / 1,000 (zero each skipped slot, at
   most 24), slot += c. DaySpent = the sum of the 24 slots (the last 24,000 ticks).
   REST drowsy roll, per second, only inside the animal's own sleep window and behind every decided sleep
   gate (D272, D19 sleep gate, threat, hunger): chance = (1/30) x tuning.drowsyFactor (D5 effect 4) x f;
     f = 1 + clamp(DaySpent / (spend_full_bars x stamina maximum), 0, 1); stamina maximum 0 -> f = 1.
   The rouse roll (1/240) is unchanged. A rest outside the window (tired, a herd pause) never rolls drowsy.
3. Regen gate (N43). starving(a) = hunger maximum > 0 and hunger < needs.band.hunger.urgent (0.25) x maximum:
   one numeric test, no band hysteresis, read by both paths below. Hunger maximum 0: never starving.
   Natural regen: interval = stats.health_regen_ticks_per_half_heart / the D109 factor (content 1.25, normal
   1, distressed 0.5); key absent or 0: no natural regen. Each need step: eligible = not starving, health <
   max, interval exists. Not eligible -> nextRegenAt = none. Eligible and nextRegenAt none -> nextRegenAt = now
   + interval (once, at the change). now >= nextRegenAt -> heal half a heart, nextRegenAt = now + interval.
   No backlog. A heal never changes hunger or thirst.
   D7 wounds: D7's HUNGER_BAND event fires when starving(a) flips (need step and load); D7 pauses and resumes,
   rescales paused time on a D109 band change and starts a wound made while starving paused (D7 handle()).
   D12: regen while down follows this gate; standUp() keeps max(health, 15 %). Hand feeds (D6, D26 part A)
   are not natural healing and are unchanged.
4. Meal reserve (N44).
   fill: once per completed eat-path call, v = the food's original positive value for this eater (an item's
     tier value as F2.4 scales it, before D26's heal split; a scavenger share; a D21 piece's value at x's eat;
     a swallow-whole meal): MealReserve = min(hunger maximum, max(MealReserve, v)). Idle grazing (F2.4's flat
     needs.idle_graze_hunger, no tier value), a take (D21) and carrying fill nothing.
   spend(c): r = min(MealReserve, c); MealReserve -= r; ExertionDebt += c - r. The F2.4 need step applies
     the debt in its own hunger write: hunger -= ExertionDebt, clamped at 0; ExertionDebt = 0.
   costs, only these: (a) sprint: on each tick where F2.4's running stamina debit runs (the D525 run gait;
     in water D15's `eligible`, read at that debit, whatever swimFactor shows): spend(d x sprint_cost_per_block
     x hunger maximum), d = horizontal distance moved this tick, capped at its top run speed per tick; a move
     above twice that cap (a teleport) charges 0. (b) fight: at the attack track's hit tick of a melee strike
     (bite, ram, whip, stomp, kick; D7's strike factor does not change it): spend(strike_cost x maximum);
     a Dilophosaurus spit when a blob leaves the mouth: spend(spit_cost x maximum); a held spit (N62) nothing.
   Not costs: walking, wading, calm swimming (D15), displays, healing, the time drain (D258, unchanged).
   A species reload that lowers the hunger maximum clamps the reserve. Nothing reads the reserve but spend.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| No-progress limit | 200 of fight time, display ticks not counted | ticks | 10 s of nothing ends a fight | N41; D389 |
| Ground gained | gap below the best by more than 1 | blocks | Closing in counts | D389; the mod tests 0.75 over 30 evaluations (Engage.java:300-306, EngageTuning.java:13-14) |
| Break-off memory | 600 | ticks | The fight does not restart by itself | Nublar's own start value, the length of D389's failed-target time (`needs.failed_target_ticks`) |
| Drowsy factor | 1 + min(1, spent in the last 24,000 ticks ÷ (2 × stamina max)) | × | 1 rested; 2 after two full bars spent | N42 (cap 2); 2 bars and the 24 hourly slots Nublar's own. The mod adds (1 + 2 × current spent share) ÷ 1,200 debt per 20-tick refresh (Reservoirs.java:15-22), a different input |
| Drowsy with gene | 1/30 × (0.75..1.25) × (1..2) | per second | 1/40 to 1/12 | D5 effect 4 × N42 |
| Regen interval | base ÷ D109 factor | ticks | Content heals sooner, distressed later | D109 (rates × 1.25 and × 0.5) |
| Regen gate | hunger < 0.25 | share | Feed before it mends | N43; the mod scales regen by clamp((food − 10) ÷ 90) (Vitals.java:14-18) and charges 6 exhaustion per health (FaunaNeedsSystem.java:91-104), not taken |
| Sprint cost | 0.00025 | × hunger max per block | 360 blocks of sprint = 9 % of the bar beyond the reserve | the mod: 0.1 exhaustion per sprinted block, 4 exhaustion per food point of 100 (FaunaNeedsSystem.java:63-70, 128-129). Nublar's own departure: a swim sprint pays the land rate (the mod charges any swim 0.01 per block, FaunaNeedsSystem.java:126-127) |
| Strike cost | 0.00025 | × hunger max per melee strike | | the mod: 0.1 per melee attack (FaunaNeedsSystem.java:147-149) |
| Spit cost | 0.005 | × hunger max per launched blob | A spitter pays more per shot | the mod: 2.0 per projectile attack (FaunaNeedsSystem.java:155-157); stamina stays free (N61) |
| Reserve size | one meal's food value, at most the hunger max | hunger units | One meal buys one hard chase; meals top up, never add up | N44 and its follow-up |

**Data and config keys.** No species key. TOML, server; out-of-range values clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `fight.break_off_ticks`, `.break_off_memory_ticks` | int | 20..2,400, 0..2,400 | 200, 600 |
| `fight.break_off_gain_blocks` | double | 0.25..4 | 1.0 |
| `sleep.drowsy_spend_full_bars` | double | 0.5..10 | 2 |
| `needs.exertion.sprint_cost_per_block`, `.strike_cost`, `.spit_cost` | double | 0..0.01, 0..0.01, 0..0.05 | 0.00025, 0.00025, 0.005 |
The ×2 drowsy cap, the 25 % regen line (`needs.band.hunger.urgent`) and the reserve rule are decided.

**Tests.** Each asserts the effect first, then the bound.
- Unit `FightWatchRules`: gap 1.01 below the best → progress, 1.0 → none; a hit by either fighter → progress; a hit by a third mob, fire or a fall → none; opponent healed between checks with no hit → none; 150 display ticks in a 200-tick span → noProgress 50, not 0; 199 counted ticks → on, 200 → break off; each neverRetreat case → on; close() twice → one effect.
- GameTest, N41 break-off: a raptor fighting a player on a 3-block ledge (the player never hits) → at the first re-check with 200 counted ticks ATTACK_TARGET clears, no D524 record for either, no AVOID; the player stays inside its space 600 ticks → no new target; after 600 → a warning may start again.
- GameTest, N41 new harm (separate fixtures): the player hits it at tick 100 of the 600 → a new fight; a tame raptor in defend mode broke off from a wild raptor, which then hits its owner → it targets that raptor at once.
- GameTest, N41 pairs: two raptors of two groups, neither able to reach the other, both non-hunt → both close on the same re-check, no D524 record for either; one with an attack wind-up past its start at the break-off → no hit lands; a raptor hit every 100 ticks by its opponent → no break-off; a raptor hunting a Gallimimus on the ledge → D389 ends it once (one end, failed target ring), N41 adds nothing; a Brachiosaurus, a Triceratops with its baby within 8 and a CORNERED raptor against an unreachable opponent → still fighting at tick 600, and their opponent's own watch closes alone. A T. rex that roars (150 ticks), bluffs and roars again, then strikes at tick 360 → no break-off. Save and load mid-fight → the fight ends (memories not saved), no record, no error.
- Unit `DrowsyRules`: spent 0, 1, 2, 3 bars → × 1, 1.5, 2, 2; gene +100 % and 2 bars → 1/12; −100 % and 0 → 1/40; stamina maximum 0 → × 1, finite; debits at hours 0 and 23 counted at hour 23, the hour-0 one gone at hour 24; a 30-hour gap zeroes the ring once; a lowered maximum's clamp adds nothing; injected draw 0.05: rested (1/30 ≈ 0.033) stays awake, 2 bars (1/15 ≈ 0.067) sleeps.
- GameTest, N42 (injected random source, one draw per second shared by both): two raptors, one chased for 2 bars that day → in its window it falls asleep first; a cathemeral animal that spent 2 bars before its first window → × 2 in both windows that day; outside its window a 2-bar raptor in a herd pause never sleeps; save and load keep the ring; an old save loads at 0.
- Unit `RegenGate`: hunger 0.25 → heals, 0.2499 → not; hunger maximum 0 → heals; base 100 → 80 content, 100 normal, 200 distressed; key absent or 0 → never; eligible after starving → first heal one interval later, then one per interval, none caught up.
- GameTest, N43: a hurt raptor at hunger 0.24 for 2,400 ticks → health unchanged; fed to 0.5 → first heal one interval later, not a burst; hunger falls only by the drain while it heals. A leg wound with 1,000 ticks left, 3,000 ticks at hunger 0.2, then fed → the wound ends 1,000 ticks after feeding; a wound taken at hunger 0.2 → starts paused at full time; save and load during the pause keep it. A downed raptor (D12 on) at hunger 0.2 → no regen, stands at 2,400 with 15 %; at 40 % while down → stands at 40 %.
- Unit `MealReserveRules`: top-up, no sum: reserve 4 and meal 2 → 4, reserve 2 and meal 4 → 4 (not 6), ten meals of 1 from 0 → 1; a smaller meal never lowers it; spend 3 from 2 → reserve 0, debt 1; clamp at the hunger max; hunger maximum 0 → reserve 0, debt 0; a non-finite saved value → 0.
- GameTest, N44: a raptor eats a chicken (value v) → reserve v; it sprints 100 blocks → reserve v − 0.025 × max, hunger unchanged beyond the time drain (control raptor that does not run); sprint until the reserve is 0 → hunger then falls by 0.00025 × max per block; it walks 100 blocks → no change; a calm swim → none; a swim sprint → the land rate, also with `swim_sprint_factor` 1.0; braking after a flee (swimFactor still above 1, not eligible) → none; stamina 0 → no sprint, no cost; with a full and an empty reserve, stamina falls the same and sprint eligibility is the same, on land and in water; knocked back 6 blocks → no cost; 10 melee strikes → 0.0025 × max; one spit launched → 0.005 × max, a held spit → 0; a tame hand-fed cooked beef that heals it (D26) → reserve = the beef's full value; a D21 piece eaten → reserve = piece value, the carrier's reserve unchanged; idle grazing at full hunger → reserve unchanged; save and load keep reserve and debt.
- GameTest, cost: 100 Gallimimus with empty reserves for 2,400 ticks, 20 fleeing, 10 raptor fights with strikes → the test first requires hits > 0, live watches > 0, reserve spends > 0 and ≥ 1 break-off; then ≤ 1 watch update per fighter per 20 ticks, ≤ 1 HUNGER entity-data write per animal per need step from exertion, 0 new packet types, D7 snapshots only on a pause or a resume.

**Cost.** Rule 1: a few compares per fighter per 20-tick re-check (D523 already runs it), one compare per damage event. Rule 2: one add per stamina debit (≤ 24 slot clears after a long gap), a 24-float sum per drowsy roll (once per second, only in REST inside the window). Rule 3: one compare per need step. Rule 4: one max per meal, one spend per sprinting tick or strike, server floats only; the synced HUNGER value is written in the existing need-step write, not per sprinting tick. D7's pause and resume use its existing snapshot, at most one per flip. 100 animals: at most a few hundred float operations per tick, no scan, no new packet type. Saved: 24 floats + 3 numbers per animal. Nothing grows with the square of the herd.

**Do not copy.**
- The mod breaks off from a frustration value that only unanswered hits build (Engage.java:313-320): here a plain 200-tick test of hits and ground.
- The mod's saturation is also spent by the time drain (FaunaNeedsSystem.java:77-84): here only sprinting and strikes draw on the reserve.
- The mod charges hunger for every healed point and doubles healing in sleep (FaunaNeedsSystem.java:91-104, Vitals.java:14-18): healing here is free and only stops while hunger is urgent.

**Art needed.** None. Breaking off uses the walk clip; sleep uses the clips as decided (D19 art rows).

### D25. Herd rest and pen size
Package: F2.5 part A (rest pull, reachable area), F2.4 (stress cause), F2.0 (hover line). Each rule stands alone. Serves: herd decision 28, D19 parts E to H (beds, reach, danger places, deadline), N10, D40 (the reachable-area fill: this design owns its runner and its versions), D2 (its result COMPLETE and boundary), D6 (a new reason line), D20 (`herdOf`), D23 part E (rival filter), D161 and D265 (the stress step: +2 per active cause each 1,200-tick step, −5 in a step with none; unchanged), D106 (unchanged: its "no crowding stress" is about the herd count, which splits a herd; N46's cause is floor area, which no herd count changes), D536 and D166 (unchanged). Decided (lead, 2026-12-09):
- N45: an adult with no bed that is farther than 3 body widths from its nearest herd mate walks closer before it lies down. Changes herd decision 28 ("spread out and lie down where the herd stops").
- N46: below a species minimum of reachable area the hover box says "Needs more room" and the animal gains one stress step per in-game day; no blame on players, no fence breaking. Changes the Beta rule that enclosure space is not a stress input (FS F2.0 "Not in Beta" and FS F2.4 "Stress inputs"; block comfort stays out). Adds "cramped" to D161's causes. Merges M89b (recommended the daily stress step), B67b (recommended no pen distress) and G22c (recommended a reason line and no stress), which disagreed; the lead chose the line and the step.
How the rows fit (resolved in their wording): "an adult with no bed" is an adult herd member (growth > 0.75) with no D19 `Bed` at its pick; an animal with a Bed keeps N10 unchanged. Its first pick, pulled by N45, becomes its Bed (D19 choices 2 and 4), so the herd keeps sleeping close on later nights. "Nearest herd mate" is measured where the mates lie: their committed rest spots. Three body widths is closer than D19's graze spacing between reserved spots for the small species (Gallimimus 3.6 against 4.2), so N45's points and the Bed candidate keep the resting hard minimum to other reserved spots instead (exact D19 change in the report). "One stress step" is one D161 step in which "cramped" is an active cause: +2 and no relief in that step. The daily gate (24,000 ticks) only decides in which 1,200-tick step the cause is active.
- N45 follow-up (lead, 2026-12-09): the walk-closer rule runs at night and in rests longer than 400 ticks (herd decision 28), not in short journey pauses: there members keep their travel slots.
- N46 follow-up (lead, 2026-12-09): minimum reachable area, one flat value per species (`behaviour.min_room_cells`), start values for playtest, double the proposed ones: Tyrannosaurus 3,200, Brachiosaurus 3,200, Triceratops 2,048, Velociraptor 1,152, Dilophosaurus 1,152, Gallimimus 800 cells. Not per adult: herd size stays out of stress (D106).
- N46 follow-up (lead, 2026-12-09): an area closed only by natural ground (a ravine, a sinkhole, a cave pocket) counts like a built pen.
Still open: none.

**In game.** On its first night in a new paddock a Gallimimus herd lies down in a loose cluster round its leader, each animal within a few steps of a mate, and returns to those beds each night; one that finds no spot near the herd lies where the bed rules put it. A raptor pack shut in a 20 × 20 barn shows "Needs more room" in the hover box to anyone who looks, and gets a little more stressed each day; give it a bigger pen or open the gate and the line goes away within seconds. A wild raptor that fell into a small sinkhole shows the same line. On a short daytime pause on a journey the herd lies down in its travel order, with no walk closer. Nobody is blamed and no fence is broken. A herd in open country, on an island in the sea, or in a big paddock crossed by a stream never shows the line; a pen at the edge of the loaded area is not judged until it is loaded.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `RoomRecord` | fit key (width rounded up to 0.5, height rounded up to 1), dimension, start cell, result COMPLETE / OPEN / UNKNOWN, floor cells 0..6,000, cell set (packed longs, ≤ 6,000 traversed cells) with D2's `boundary`, version int, stale boolean, measuredAt long, readers (UUIDs of animals that resolved to it) | not saved; refilled after a reload |
| `DinoGroup.rooms` | ≤ 4 RoomRecords (one per fit key and component); `DinoGroup.room` = the leader's record (the one D2 and D19 read); a fifth evicts the oldest, whose readers re-resolve | group field |
| `soloRoom` | one RoomRecord | field on a lone animal |
| `RoomFills` | per level: FIFO of jobs (fit key, dimension, start cell, waiters), one running job with its restart count; `AreaWatch`: chunk pos → records and the running job whose cells touch that chunk | server memory |
| `NeedsRoom` | boolean | saved on the animal; read by D6 |
| `nextRoomCheck`, `lastRoomStep` | long game time; `NEVER` when absent (old saves) | saved |
Pure rules in `RestPullRules` and `RoomRules`; `NEVER` is tested before any subtraction. Nothing new is synced: D6 sends the line.

**Update.**
```
A. Rest pull (N45), night or long rest. In D19 part F, after choices 1 to 5 (never on a night of choice 0 or C:
   the owner's sleep point and the companion side keep their priority), for an adult herd member a with no Bed
   at this pick. Not for the leader's first pick (no mate has a spot yet; the first follower pulls to it).
   s = D19's chosen point (choice 5: where a stands). w = a's fit width. d = 3D distance between feet points.
   m = the nearest committed rest spot of a mate: the reserved spots (a reloaded live bedTry included) in the
     (2k+1)² spot-grid cells round s, k = ceil(3w / cell size) (a cell is the graze spacing, wider than w, so
     k <= 3); none there -> the leader's spot. A mate that has not picked yet is not read: its own pick comes
     later and measures to the spots, so every adult that pulls ends within 3w of a spot a mate lies on.
   d(s, m) <= 3w -> no change.
   Else r* = max(hardMinResting(w, w_m), 3w - 0.5); points p_k = m + r* x direction(bearing(m -> s) + k x 45°),
   k = 0, +1, -1, +2, -2, +3, -3, 4; a point with d(stand(p), m) > 3w is skipped. A point is usable when it
   passes D19 reach() (stand, the fill, inside R round the leader's spot, the resting hard minimum to every
   reserved spot in its 9 cells, no live danger place in range, and the straight line, or the pick's one path
   search if the choice left it unused; never a second search), and D23 part E's rival filter (no rerun
   without it here: none passes -> s stays). s covered (choice 2): covered(p) points first in k order, then the
   others. The first usable point replaces s; none -> s stays.
   Bed, as D19 decides: a pull point from choice 4, or a covered one from choice 2, becomes the Bed; an
   uncovered point that replaced a covered s is tonight only (no Bed written, so an uncovered point never takes
   the place of a covered Bed candidate for good). Then D19 part G walks there with its deadline (at the
   deadline it lies where it stands, no pull); failed nights stay D19's.
   A daytime pause of ≤ 400 ticks runs no D19 pick (D19 part E), so A never runs there: tired members lie in
   their travel slots as today.
B. Fill (the D40 fill; this runner serves D2, D19 and N46). One RoomFills runner per server level: FIFO, one
   job at a time, at most room.fill_cells_per_tick traversed cells per tick; a job whose every waiter died,
   unloaded or left the dimension is dropped.
   Traversal for the job's fit key box, from the start cell, over 4-neighbours: n is entered when BodyFit.standY
   finds a height for the box at n no more than max(1, maxUpStep()) above and getMaxFallDistance() below the
   current cell (legal steps and drops, as the animal walks: a 1.5-high fence is never stepped). A ford (the
   box stands on the bottom in shallow water, D14 wade_share) is floor. Deep water is crossed by swimming (D15)
   and is traversed but not floor. Lava and fire are not entered.
   A column that is not entity-ticking (ServerLevel.isPositionEntityTicking false) -> stop, UNKNOWN (no chunk
   is loaded or read). Traversed cells reach the cap 6,000 -> stop, OPEN (open land, a sea round an island, a
   pen over the cap). The frontier empties first -> COMPLETE. floor = floor cells reached.
   Versions (AreaWatch). Each record and the running job register the chunks their cells touch. A common mixin
   at the tail of ServerLevel.updatePOIOnBlockStateChange (Level.setBlock calls it on every state change; calls
   off the server thread, from world generation, are ignored: no record covers a non-ticking column) reads one
   chunk entry; a change whose old and new state differ in empty collision or in fluid, at a cell of a set or a
   4-neighbour of one (≤ 5 set reads per record there):
     record -> version += 1, stale = true; its readers re-resolve (C); one refill queued (coalesced, at most one
       per record per room.refill_gap_ticks);
     running job -> dirty: when it ends it is discarded and queued again; a third restart in a row -> UNKNOWN.
   A completion whose (fit key, dimension, version) no longer matches its record is discarded.
C. Room per animal (N46). recordFor(a) = the record of a's fit key and dimension whose cell set holds a's feet
   cell: a member reads its group's rooms; a young with herdOf(y) != none (D20 part G) that group's rooms; a
   lone animal (no group, tames included) its soloRoom. None -> one fill request from a's feet (coalesced per
   group, fit key and component; a lone animal its own), a added to the job's waiters.
   cramped(a) = recordFor(a) is COMPLETE, not stale, and floor < min_room_cells(a). OPEN -> not cramped.
   UNKNOWN, stale or none -> NeedsRoom unchanged, and no stress (D).
   Re-resolve (one hash read, NeedsRoom on change -> a D6 input) at: a's own daily check; a's load; a group join
   or leave; a herdOf change (the young's D20 part G step); a fit-key change (growth); a dimension change; and
   one pass over a record's readers on its new result, stale mark or eviction, and over a job's waiters when it
   ends. D2's "soloRoom of a member outside its group's area" is recordFor(o) (change in the report).
D. Measure. Daily check per animal at nextRoomCheck (every 24,000 ticks, first due phased by id; overdue on
   load -> one check, never one per missed day): re-resolve; a record older than 24,000 ticks -> one refill
   (coalesced). On load with NeedsRoom set, the check is due within 200 ticks (phased), since no record
   survives a reload.
E. Stress (D161 step, 1,200 ticks, unchanged cadence). cramped(a) is recomputed at the step (one hash read:
   current record, a's feet in it): cramped and (lastRoomStep == NEVER or now - lastRoomStep >= 24,000) ->
   "cramped" is an active cause this step: + needs.stress_per_cause, no relief this step; lastRoomStep = now.
   Not cramped with a current record -> NeedsRoom = false. So at most one step per in-game day, also when the
   flag flips on and off, and never from a saved flag, a released animal or an opened gate.
F. Hover (D6). New reason NEEDS_ROOM, "Needs more room", shown to every player in hover range while NeedsRoom;
   priority 8, below WEAK (7, D28) and ORDER_PAUSED/ROAMING (6); KNOWS_YOU becomes 9. Full D6 order: 0
   COLLAPSED, 1 WARNING_YOU, 2 REFUSED_*, 3 NEEDS_YOU, 4 TRUST_STALLED, 5 AFRAID_OF_YOU, 6 ORDER_PAUSED and
   ROAMING, 7 WEAK, 8 NEEDS_ROOM, 9 KNOWS_YOU. Held by condition (expiry MAX).
G. Never: a player row, trust, fear or blame; a fence attack or break (D536 and F29 unchanged); a flee.
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Pull distance | 3 × fit width | blocks, feet to feet (3D) | Gallimimus 3.6, Triceratops ≈ 7.5 | N45; the mod pulls a bedless sleeper to 1.25 to 2.75 × max(1, width) of its pack centre by guardedness (RestHandoff.java:29-37, CrowdingTuning.java:7), not taken |
| Pull point radius, tries; mate search | max(resting minimum, 3w − 0.5); 8; k ≤ 3 rings | blocks; points; grid cells | Inside the line, never on a mate | Nublar's own; resting gap 0.5 (herd decisions 4 and 24) |
| Fill cap, slice | 6,000; 1,024 per tick | cells | Bounded measure | D40; slice: the mod's 1,024 expansions per step (PocketQueue.java:55); the mod caps at 16,384 (PocketQueue.java:70), not taken |
| Fill steps | up max(1, maxUpStep), down getMaxFallDistance | blocks | The area the animal can walk, not more | vanilla Entity/Mob values |
| Refill gap, restarts | 200; 3 | ticks; restarts in a row | A busy pen (a piston door) cannot hold the runner | Nublar's own |
| Check | once per 24,000 | ticks | One measure and at most one step a day | N46 |
| Stress | one step: +2, no relief that step | points | A small daily nudge; the line is the main sign | N46; D161, `needs.stress_per_cause` |
| Species minimum | T. rex 3,200, Brachiosaurus 3,200, Triceratops 2,048, Velociraptor 1,152, Dilophosaurus 1,152, Gallimimus 800 (about a 57 × 57, 45 × 45, 34 × 34 and 28 × 28 square) | cells (standable blocks of floor) | Below it the line and the daily step | the lead (N46 follow-up): twice the square of 4 × personal space (10, 10, 8, 6, 6, 5) |
| Minimum against the fill cap | largest 3,200 = 53 % of 6,000 | cells | A closed pen under any minimum ends COMPLETE before the cap unless it holds more than 2,800 cells of deep water, so it is told from open land (OPEN at the cap); no cap change | Nublar's own check |

**Data and config keys.** Species JSON `behaviour.min_room_cells`: optional int 0..6,000; above the fill cap fails the file (D436: the built-in file is used, the log names the key). Absent: a species with a built-in file takes that file's value (an older pack's replacement file keeps the room rule); a species with none takes round(2 × (4 × `personal_space_radius`)²), the lead's doubled rule of thumb, capped at 6,000. An explicit 0 is a pack's deliberate "no minimum". The six Beta files set the lead's values (Formulas). TOML, server: `room.fill_cells_per_tick` int 64..8,192, default 1,024; `room.refill_gap_ticks` int 20..2,400, default 200; clamp. The 3-width pull and the one-day check are decided, not keys.

**Tests.** Each asserts the effect first, then the bound.
- Unit `RestPullRules`: dist 3w → no pull, 3w + 0.01 → pull; Gallimimus (w 1.2) r* = 3.1; the first passing point is k = 0, then +45°, −45°; a point inside the resting minimum of another reserved spot fails; a point within ps of a live rival fails; a Triceratops (w 2.5, cell 5.5) with a mate's spot 6.5 blocks away in the second ring → no pull (k = 2 reads it); no reserved spot near → the leader's spot; a mate's spot 5 blocks above and 1 across (d 5.1 > 3.6) → pull; s covered with ring points covered at k = +2 only → k = +2 chosen and written as Bed; s covered and no covered point → an uncovered point tonight, Bed absent.
- GameTest, N45: Gallimimus herd of 6, no Beds, night, injected D19 candidates all ≥ 8 blocks from any reserved spot → each follower lies within 3.6 blocks of a mate and ≥ the resting minimum from every lying body; each spot is its Bed; save and load; next night each lies on its Bed (choice 1 or 3) with no pull. A member that has a Bed 10 blocks from the herd → lies on its Bed, no pull. A pull point inside 6 blocks of a danger place → skipped, the next point taken; all 8 blocked by walls → lies at D19's choice. A juvenile at growth 0.6 and a groupless adult → no pull. A pick at window end − 4,000 of an 8,000-tick window → lies at once (D19 deadline), no pull walk. A member whose unreserved mate stands 1 block away when it picks → it pulls to a reserved spot, the mate picks next, and both end within 3.6 of a lying mate. Leader's spot 20 blocks from every follower candidate → the first follower lies within 3.6 of it. A tame with an owner's sleep point (choice 0) 10 blocks from the herd → lies on the point, no pull. A pick whose choice used the path search and whose ring points all need a path → s stays, path searches for the pick = 1.
- GameTest, short pause: a tired Gallimimus in a 200-tick daytime journey pause, its slot 4.2 blocks from its nearest mate → it lies in its slot, moves < 0.5 block, no pull, no Bed, no reserved spot; the same herd in a 600-tick daytime rest → the follower pulls to within 3.6 of a mate (D19 part E runs).
- GameTest, D19 change: two Beds 2 blocks apart (above the resting minimum, below graze spacing) → both used the next night, no failed night.
- Unit `RoomRules`: COMPLETE 1,151 floor against 1,152 → cramped; 1,152 → not; OPEN → not; UNKNOWN, stale or none → unchanged and no cause; the step rule at lastRoomStep + 23,999 → no cause, + 24,000 → cause; lastRoomStep NEVER → cause (no overflow); min_room_cells absent for a built-in species → the built-in value, for a new species with personal space 7 → 1,568, with 14 → 6,000 (capped), explicit 0 → never cramped; the six built-in files → 3,200, 3,200, 2,048, 1,152, 1,152, 800.
- Unit fill (fake level): a 2-block step → not entered for a box with maxUpStep 1; a 3-block drop entered, a 4-block drop not; a ford counts as floor, deep water is traversed and not floor; a non-ticking neighbour → UNKNOWN with 0 chunk loads.
- GameTest, N46: a Velociraptor pack of 3 in a closed pen of 1,151 cells → after the first check NeedsRoom; a viewer with no other reason within 24 blocks reads "Needs more room"; a second viewer whose row is past KNOWS_YOU reads "Needs more room", one with a current refusal reads the refusal; over 24,000 ticks exactly one cramped step (stress +2 and no relief in that step, against a control pack in a 1,152-cell pen with none); the fence moved out to 1,600 cells → the record goes stale, one refill, the neutral viewer's line goes to NONE and the second viewer's to KNOWS_YOU; no further cramped step over 48,000 ticks; no fence block damaged over 72,000 ticks; no player row, trust or fear changes. A lone raptor in the same pen → its own fill, same result. Flag flipped off and on in one day → still one step. Save and load keep NeedsRoom, nextRoomCheck and lastRoomStep; unloaded for 3 days → one check and at most one step on load. A tame on stay in a 10 × 10 shed → COMPLETE 100, the line (the row includes tames). A pack-made replacement raptor file without `min_room_cells` → the 1,151-cell pen still shows the line. A wild raptor in a 20 × 20 sinkhole of natural stone with no built block on its edge → COMPLETE 400, the line and the daily step.
- GameTest, fill shapes: a 15 × 15 island in a sea → OPEN, no line; a herd in open country → OPEN at the cap, no line; a 60 × 60 T. rex paddock split by a 2-wide deep-water channel → one COMPLETE record, floor 3,480 ≥ 3,200, no line; a closed T. rex pen of 2,500 floor cells (< 3,200) plus a 50 × 60 deep lake → COMPLETE at 5,500 traversed, the line; with a 50 × 80 lake (6,500) → OPEN at the cap, no line (the known limit); the same split by a 2-high wall → two records, each side's members read their own side's floor; a 20 × 20 pen with one side in a non-ticking chunk → UNKNOWN, NeedsRoom unchanged, no stress step, loaded chunk count unchanged; a pen gate opened while its fill runs → the job restarts, the result is OPEN, no stress step; a cramped raptor teleported out to open land → no cramped step at the next stress step, then its own fill OPEN and the line off; a young whose parent's group is cramped → its line on; the parent leaves the group (herdOf none, no own record yet) → its own fill, line per that result; the parent unloads → herdOf none, its own fill.
- GameTest, cost (test-only `group_max` override): herds of 50 and of 100 Gallimimus with ids sharing one phase, plus 20 lone animals, 48,000 ticks → first: actual pulls ≥ 1, fills ≥ 1 per herd and per lone animal, ≥ 1 solo fill completed; then: fills ≤ 1 per record per day plus one per stale mark, ≤ 1 per lone animal per day; traversed cells per tick ≤ 1,024; reader passes ≤ 1 per record result; per pick ≤ 49 grid cells for the mate search, ≤ 8 points with ≤ 9 cells each, ≤ 1 path search; 0 new packets besides D6 lines.

**Cost.** N45: per member once per night, ≤ 49 grid cells for the mate search and ≤ 8 points × 9 cells, each through the D19 reach test, inside the pick's one path search; members' picks stay phased over ≤ 20 ticks. N46: per animal one hash read per daily check and per stress step; fills ≤ 6,000 cells each, one per record per day plus refills after real block changes (≤ 1 per record per 200 ticks), one per lone animal per day (100 lone animals: 600,000 cells a day, 25 cells per tick on average, ≤ 1,024 in any tick); a block change costs one chunk lookup and ≤ 5 set reads per record there; one reader pass per record result, linear in its readers. Memory: ≤ 4 records per group and one per lone animal, ≤ 6,000 cells each. Saved: about 20 bytes per animal. Nothing grows with the square of the herd.

**Do not copy.**
- The mod pulls each bedless sleeper toward its pack centre (RestHandoff.java:29-37), which stacks a big herd on one point: here toward the nearest mate's spot, with the resting minimum kept.
- The mod builds danger near a trapped animal's pocket centre and lets it break walls (FaunaMind.java:1444-1465): here a line and one daily step, and D536 alone decides fences.
- The mod measures a pocket per animal up to 16,384 cells (PocketQueue.java:70): here one fill per herd component and body size, a solo fill only for a lone animal, once a day or after a real block change.

**Art needed.** None. Lying down and sleep use the clips as decided (D19 art rows); the hover line is text.

### D26. Keeper feeding and trust: feed heal, thrown food, need cue, defender
Package: F2.6 (feeding, trust), F2.0 (hover provider, ambient call), F2.4 (dropped-food eat path). Serves or changes: D286 (hand-feed trust and its animal-wide 2,400-tick trust wait `feedCooldownUntil`, one clock for hand, feeder and thrown credits), P6, D163 (gate kept), D495 (unchanged: +2 to the last hand-filler under that same wait), D160 (unchanged: the 6,000-tick need cooldown after eating is the food wait, apart from the trust wait), D106 and D271 (read, unchanged: "alone" runs only for an adult with no other adult of its species in its group and becomes urgent after 72,000 ticks), D6 parts A and D, D1 parts B and D, D12 (downed meal), D18 part A, D21 part A, D24 rule 4 (meal reserve), D109 and N43. Decided (lead, 2026-12-09):
- N47: a hand-fed meal heals a wounded tame by up to half its food value, once per 2,400 ticks; the rest goes to hunger (M70a option 2). Replaces the built full heal with no wait; adds to the D6 feed rule (part A).
- N48: the player who threw or dropped food gets half the hand value, 5 (favourite 7.5, treat 10), when the animal eats it, under the same wait and hunger gate. Adds to D286 and P6 (hand only) (part B).
- N49: when a trusted keeper comes back within 16 blocks, an animal with an urgent need faces them once, calls, and shows its reason line until the need is met or 1,200 ticks pass. No extra trust. Adds to D6 (hover only) (part C).
- N51: a keeper who hits an attacker of a tame animal gains +5 trust once per attack; never for hitting its prey. Adds to D286 (a new trust source) and D495 (shares only D1's awardTrust gates with it) (part D).
- N48 follow-up (lead, 2026-12-09): thrown food credits its thrower whenever the animal eats it, for the item's whole life on the ground (6,000 ticks) or in a D21 piece; no age gate (part B).
- N49 follow-up (lead, 2026-12-09): the need cue goes to the owner and to any player whose row has trust > 0 (part C).
- N51 follow-up (lead, 2026-12-09): the defender credit has no daily limit; the per-attack rules of part D stay (part D).
Rows against approved designs, resolved here: (1) D12 and D6 step 0 let the owner feed a downed tame; a downed tame is a wounded tame, so N47's heal applies to that meal too (no trust, no familiarity); the collapse still ends at `downUntil`. The downed path and its gates are stated once in part A. (2) D21's dropped-meat piece kept no thrower; it now keeps the thrower's UUID (part B). (5) D28 fetch (N58) and this credit never act on one unit: eaten pays, fetched never pays (part B). (3) "Trusted keeper" (N49) is the owner or a player whose row has trust > 0 (the asked wording: "a player who has trust with the animal"); "comes back" is an observed departure out of 16 blocks and a return at least 1,200 ticks later (M93b). (4) D24 (N44) exists: an accepted meal fills the reserve with its gross value v, hunger with v minus what healed, and health with the heal.
Still open: none.

**Built today.** `Dinosaur.mobInteract` (Dinosaur.java:1878-1885): any player who holds a diet item heals a wounded tame at once by the item's vanilla `FOOD` nutrition, takes one item, adds no hunger, has no cooldown, no hunger gate and no trust; a diet item with no `FOOD` component (wheat) throws (TODO at 1883). This branch is removed: every held food on a dinosaur goes through the D6 resolver, and the heal happens only in part A.

**In game.** A keeper hand-feeds cooked beef to a tame raptor with 5 hearts missing: it gains 5 health and a little hunger, and the next meal within 2 minutes is refused. A keeper throws raw chicken over the fence to a nervous wild raptor; when it eats it, that keeper gains 7.5 trust. A keeper back from a long trip finds a hungry Gallimimus: it turns, gives its call, and the box reads "Hungry: needs food" until it eats. A keeper who hits a zombie that is biting their friend's tame raptor gains 5 trust with it, once for that fight.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| item thrower | vanilla `ItemEntity.thrower` (`EntityReference`; its UUID read through an accessor, no live player needed), saved by vanilla as `Thrower` | vanilla, on the item entity |
| `FoodPiece.thrower` | UUID or none; set for origin DROPPED from the item at the take | inside D21 `CarriedFood` or `FoodPieceEntity`, saved |
| `KeeperPresence` | ≤ 8 entries: UUID → (inside boolean, departedAt long or `NEVER`); the owner and players with trust > 0 only | saved on the animal (NBT `KeeperPresence`) |
| `needCue` | ≤ 8 entries: UUID → (need code HUNGER / THIRST / STAMINA / ALONE, until long, delivered boolean) | saved (NBT `NeedCue`) |
| `lastCueCall` | long game time, `NEVER` | saved with `needCue` |
| `DefenceLog` | ≤ 8 attacks: (key = attacker's F2.5 group id, else its UUID; ≤ 8 attacker UUIDs; lastHurt long; ≤ 4 paid keeper UUIDs) | saved on the tame (NBT `DefenceLog`) |
| `recentPrey` | (UUID, until long) or none | saved on the animal |
| `DefenceIndex` per level | attacker UUID → tame entity ids with an open attack | server, not saved; rebuilt from loaded tames' logs; entries removed on close, owner change, tame unload or removal |
Every `NEVER` (Long.MIN_VALUE) is tested before a subtraction. Nothing new is synced: lines go through D6's payload, the call through the existing pose state. Pure rules sit in `MealRules` (heal split, credit gate), `CueRules` (return, need, delivery) and `DefenceRules` (attack, match).

**Update.**
```
A. Meal heal (N47). Three inputs, kept apart:
   eligibility = D6 steps 1 and 3 (in this species' diet with a diet value > 0, G21a; the refused-food rule);
   v = x's bite value of the item in hunger units, the one value of the meal (today the diet file's value,
     Velociraptor cooked beef 10; once F2.4's tiers land, the tier ratio scaled to the species' hunger, D159);
   heal HP from v at hp_per_point (≤ 1) HP per hunger unit.
   In D6 step 6 (ACCEPTED) and in the downed-owner meal below, before the eat path:
     missing = max − health. Tame, missing > 0 and hp_per_point > 0:
       healHp = min(missing, heal_share × v × hp_per_point); spent = healHp / hp_per_point; heal(healHp).
     Else healHp = spent = 0 (hp_per_point 0 = no healing and no food spent on it).
   Then the eat path once: hunger += v − spent; the D24 rule 4 reserve fill with the gross v; one item; the
   wait starts (feedCooldownUntil = now + feed_cooldown_ticks). healHp <= heal_share × v. A wild animal and a
   thrown or carried meal never heal. D7 wound ends are not touched. N43: a meal, not natural healing.
   Downed (D12 switch on), the one path for a held food on a downed animal: not the owner -> PASS (item kept,
   no outcome). The owner: D6 step 1, step 3 (diet, value), step 4 (hunger <= 0.75), step 5 (the shared
   wait), refusals as D6 with no gesture; no stress gate (D6 step 0 skips step 2: no refusal, display or snap
   while down). Accepted -> the heal and eat path above; no trust, familiarity or gesture. A downed animal runs
   no food search and takes or eats no D21 piece (D12, D21), so no other route feeds or heals it.
B. Thrown food (N48). Vanilla sets `thrower` when a player drops an item from the hand or the inventory screen
   (LivingEntity.createItemStackToDrop with thrownFromHand; ServerPlayer.drop); vanilla saves it and
   `restoreFrom` keeps it. Death drops, block and mob drops, dispensers (no setThrower) and items that enter a
   feeder have none.
   Merging: a common mixin at the head of ItemEntity.tryToMerge cancels the merge when the two throwers' UUIDs
   differ (one absent counts as different), so one stack has one thrower; equal throwers merge as vanilla.
   One consume operation per eaten serving, on the game thread (an F2.4 bite on a dropped ItemEntity takes one
   item; a D21 piece's eat()): snapshot first = (x's hunger before the meal, the food class for x, thrower
   UUID, wait open = now < feedCooldownUntil, x's stress). Then the bite or eat path runs once.
   Then the credit, once, from the snapshot (no age gate: an item credits at any age of its life, N48
   follow-up):
     gate: a thrower UUID; hunger before <= 0.75; wait not open;
       eligible food (the refused-food rule of D6 step 3); x not downed; stress < 20 (D6 step 2 order: x eats,
       nothing commits, D1 records STALLED_STRESS for the thrower's row).
     pass -> commit feedCooldownUntil = now + feed_cooldown_ticks; then D1 thrownMeal(UUID, class) ->
       awardTrust(row of that UUID, feed_trust × thrown_share × class factor); the N24 care lock may make it 0,
       as for the hand. No fear relief, no familiarity, no heal.
     fail -> the bite still runs (F2.4 eats dropped food as decided); no credit, no commit.
   The thrower need not be online or in x's level: the row is keyed by UUID. A gain that would tame the animal
   to a player who is not online in x's level stops at the threshold − 0.01 (taming, D493 and its messages
   need that player); the next credit or minute of presence while that player is there tames it.
   D21: a take from a dropped item saves the item's thrower UUID in the piece, whether the player is online or
   not; the piece's eat runs this snapshot and credit for its eater x (the carrier, a young at a hand-over, or
   any eater of a FoodPieceEntity). A feeder portion keeps D495 only.
   D28 fetch (N58): each unit is either eaten (this credit) or fetched (no credit), never both. A fetcher takes
   a diet item only when it is not hungry (D28 part B); the unit it takes leaves the stack, FetchCarry keeps no
   thrower, and the item it gives back or drops has no thrower, so no eater of it is ever credited. The merge
   rule above keeps a returned item out of any thrown pile (no thrower = different), so it cannot take on a
   thrower by merging. Only the owner picking it up and dropping it again makes a new throw, and that pays only
   when an animal eats it, under this gate and the shared wait: a drop, fetch and drop again loop pays nothing.
   Sources in one tick (hand D6, feeder D1, thrown and carried here) each read feedCooldownUntil at their own
   commit; the first commit wins and every later one sees the wait. A refusal (D6 steps 2 to 5) or a failed
   gate never commits. A D18 approach whose holder's offer becomes refused this way ends as D18 decides.
C. Need cue (N49). Inside D1 part A (every 20 ticks, phased), over the players it already lists:
   Presence, trusted players only (N49 follow-up: the owner or trust > 0):
     p inside 16: an entry with departedAt != NEVER and now − departedAt >= cue.away_ticks -> a return;
       then inside = true, departedAt = NEVER. No entry -> a new one (inside, NEVER): a first meeting, or the
       first pass after both were unloaded together, is never a return.
     an entry with inside = true whose player is not inside 16 at this pass, or offline -> inside = false,
       departedAt = now (an observed departure; it survives the animal's unload, so a keeper who walks off,
       lets the chunk unload and comes back is a return at the first pass after the load).
     Full (8): the owner always has an entry (it evicts the oldest non-owner entry with no live cue); another
       ninth player gets none.
   need on a return (worst first): hunger, thirst, stamina in URGENT or HARMFUL (F2.0 bands); ALONE when the
     D271 alone cause is active and has run >= 72,000 ticks (D106; the F2.0 timer from the first step below
     the group minimum). None -> the return is used, nothing else.
   Return with a need: needCue[p] = (need, now + cue.show_ticks, delivered false). needCue full with live
     entries -> departedAt is kept and the return is tried at the next pass (no entry is evicted early).
   Delivery, one per pass, the oldest undelivered entry whose p is inside 16 and whose need still holds, when a
     can act (awake, not downed, not in AVOID, FIGHT or HUNT) and (lastCueCall == NEVER or now − lastCueCall >=
     cue.call_gap): look(a, NEED_CUE, p, 40) (D18 part A, kind ranked above TOUCH):
       STARTED -> one turn intent toward p (F2.1 turn rule, no spin); one call through the F2.0 ambient call act
         (its clip where Done, its contact sound where Done, its call game event, the herd stagger; the ambient
         scheduler restarts from now); lastCueCall = now; delivered = true.
       BUSY -> stays pending. TARGET_GONE -> delivered = true, no call.
     So each returning keeper gets its own face and call, one call_gap apart, inside its line's life.
   End of an entry: the need is met (leaves URGENT/HARMFUL; ALONE: the alone cause ends, company is back), or
     now >= until. Leaving 24 blocks only hides the line (D6 range exit); back inside before until shows it
     again. A reload keeps the entries: a delivered one never calls again, a pending one still may.
   Nothing writes trust, fear or familiarity.
   D6: new line NEEDS_YOU, to p only, priority between REFUSED_* and TRUST_STALLED; text by need code:
   "Hungry: needs food", "Thirsty: needs water", "Worn out: needs rest", "Lonely: needs its own kind";
   expiry = until; a need band change and a needCue write or end are D6 part D inputs.
D. Defender credit (N51).
   Prey: t's HUNT target now, or recentPrey (written when a hunt target is cleared: until = now + attack_gap;
     saved). Prey is never an attacker (P9 lets a cornered Gallimimus kick its hunter).
   Attack: a hurt of tame t (owner set) with health lost > 0 by an attacker e that D1 records (a player, part
     D; an animal or hostile mob, part J; direct or projectile owner), not prey. Key: e's F2.5 group id (a pack
     bite is one attack), else e's UUID (two zombies are two attacks). Each hurt lists e (≤ 8 UUIDs; a ninth
     member is not listed and pays nothing) and sets lastHurt. A new key while 8 attacks are open opens none
     (no credit for it; nothing is evicted, so nothing pays twice).
   Close: every listed attacker dead or removed; now − lastHurt >= attack_close_ticks (24,000); t's owner
     changes (GIVE, RELEASE, bond lost: the whole log and its index entries are cleared). Unload of t removes
     its index entries; the saved log comes back with it. Until it closes, an attack's paid keepers stay paid
     across pauses and reloads: one credit per (attack, keeper).
   Award, at a hurt of a living x with health lost > 0 by player K (direct or projectile owner; each loader's
   after-damage event, checked against the loader at build time), on the game thread: for each t in
   DefenceIndex[x.uuid] (same level): its attack listing x is open and now − lastHurt < attack_gap (x is
   attacking t now); x and K both within defend_radius of t at this hit (a local defence, never remote
   damage); x != K; x not owned by K (a tame or other ownable entity), not leashed to K, not ridden by K and
   not carrying K; t still tame; fewer than 4 keepers paid and K not among them -> add K; D1
   awardTrust(K, defend_trust).
   Left farmable, bounded: each credit needs an attack that really hurt t near it in the last 200 ticks; the
   same attacker or pack pays a keeper once until it is dead, gone or idle a day; a player accomplice pays once
   a day and loses 20 trust and its care per hit (P1a, N24); no daily cap on top (N51 follow-up).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Heal share, health per food point | 0.5, 1 | of the meal value v, health per hunger unit | Cooked beef (10) heals a raptor at most 5 health | `Vitals.MEAL_HEAL_SHARE` 0.5, `HP_PER_NUTRITION` 1, `nutritionSpentHealing` (Vitals.java:8-9, 20-31; FaunaNeedsSystem.java:167-190, the rest × 5 into food at line 186) |
| Thrown share | 0.5 | × hand trust × class | 5, 7.5, 10 | N48; the mod's `Delivery.DROPPED` 0.5 (Delivery.java:5) |
| Thrown credit life | the item's life, 6,000 (N48 follow-up) | ticks | A pile credits until it despawns; the 2,400-tick wait bounds it to about 3 credits | vanilla `ItemEntity` LIFETIME; the mod keeps the thrower UUID with each sensed item (WorldSense.java:535) |
| Away time, line life, call gap | 1,200, 1,200, 200 | ticks | One cue per return, one call per keeper | away: M93b; life: N49; gap Nublar's own |
| Urgent alone | 72,000 | ticks of the alone cause | When "Lonely" cues | D106 |
| Defend trust, attack gap, attack close, defend radius | 5, 200, 24,000, 16 | trust, ticks, ticks, blocks | One pack attack = one credit per keeper; only a defence on the spot | N51; gap, close and radius Nublar's own (the mod pays DEFEND when a keeper hurts a seen enemy of the animal, Knowledge.java:469-478) |

**Data and config keys.** No species key. TOML, server; clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `taming.feed_heal_share`, `.feed_heal_hp_per_point` | double | 0..1, 0..1 | 0.5, 1 (0 = no heal) |
| `taming.thrown_share` | double | 0..1 | 0.5 |
| `taming.defend_trust`, `.defend_attack_gap_ticks`, `.defend_attack_close_ticks`, `.defend_radius` | int, int, int, double | 0..20, 20..1,200, 1,200..72,000, 4..32 | 5, 200, 24,000, 16 |
| `cue.away_ticks`, `.show_ticks`, `.call_gap_ticks` | int | 200..24,000, 200..6,000, 20..1,200 | 1,200, 1,200, 200 |

**Tests.** Each asserts the change first, then the bound.
- Unit `MealRules`: v 10, missing 10 → healHp 5, spent 5, hunger + 5, reserve fill 10; missing 2 → heal 2, hunger + 8, reserve 10; full → heal 0, hunger + 10; wild → 0; share 0 → 0; hp_per_point 0 → heal 0, hunger + 10; hp_per_point 0.5, missing 10 → healHp 2.5, hunger + 5. Credit gate: hunger before 0.75 → pass, 0.76 → fail; wait open → fail; stress 20 → fail.
- GameTest N47: tame raptor (max 35) at 30 health, hunger 0.5, cooked beef by hand → health 35, hunger + 5 points, D24 reserve 10, one item; wounded again to 25 and hunger set to 0.5: a feed at T + 2,399 → TOO_RECENT, health 25, item kept; at T + 2,400 → accepted, health 30. A healthy tame → health unchanged, hunger + 10, reserve 10. A GameTest-only diet giving cooked beef 20 to a test species → heal 10. Wheat on a tame Triceratops → no exception, D6 outcome. A non-owner's feed of a wounded tame heals too (D6 lets any player feed).
- GameTest, downed (D12 switch on): the owner feeds the downed raptor at hunger 0.5 → health up by up to half the value, hunger by the rest, one item, trust and familiarity unchanged, no gesture; at stress 25 → accepted the same way, no display or snap; a second owner feed within 2,400 ticks → TOO_RECENT, health unchanged; player B's food → PASS, item kept, health unchanged; P's dropped chicken at its feet → not eaten while down; it stands at `downUntil`, not earlier.
- GameTest N48: player P drops cooked chicken (treat) by a raptor at hunger 0.5 → when the bite runs, P +10; raw chicken → +7.5; beef → +5; a second thrown item within 2,400 ticks → eaten, +0; a hand feed after a thrown credit inside 2,400 → TOO_RECENT. Care lock (P hit it at T − 99) → 0 and the wait committed; at T − 100 → credit. Stress 25 → eaten, no credit, no wait (Q's hand feed in the next tick is accepted), P's stall recorded. A GameTest species' refused food above URGENT → not eaten, no credit.
- GameTest N48, snapshot: a chick at hunger exactly 0.75 eats P's chicken at a hand-over and, in a second fixture, from the ground → P credited in both (hunger read before the meal).
- GameTest N48, thrower identity: a dispenser's beef, P's death drop, a broken block's drop → eaten, trust unchanged. P logs out before the bite → P's row + 5 by UUID (read after P logs in again). A raptor mother takes P's chicken while P is in another dimension → the piece keeps P; her chick eats it → P + 7.5 once. Save and reload with the item on the ground → P credited. P's chicken eaten at item age 5,990 (just before despawn) → P + 7.5 (no age gate). A credit that would tame a wild raptor while P is offline → trust at the threshold − 0.01, not tamed; P returns and stays near it 1,200 ticks → tamed to P.
- GameTest N48, merging: P drops 3 beef and Q 5 beef on one spot → two item entities stay; a dispenser beef beside P's → no merge; P's two drops merge; the raptor eats from P's stack → P credited, from the anonymous one → nobody; the same in the other drop order; a mother takes from Q's stack and hands it to her chick → Q credited.
- GameTest N48 with D28 fetch: P drops 2 raw beef by P's full (not hungry) gene raptor → it fetches one unit, P's trust unchanged; the returned beef lies beside P's other beef → two item entities (no merge); a hungry raptor eats the returned beef → nobody credited; a second hungry raptor eats P's remaining beef → P + 5 once. P picks the returned beef up and drops it again; the full fetcher brings it back 3 times in 2,400 ticks → P's trust unchanged.
- GameTest, one tick: A's hand feed, a bite of B's thrown item and a feeder bite with filler C in the same tick → exactly one credit and one commit; a D18 approach toward A ends when another source commits first.
- GameTest N49: the owner leaves to 30 blocks (an observed departure) and returns to 15 after 1,200 ticks with a Dilophosaurus at hunger 0.2 → LOOK_TARGET the owner within 40 ticks, one `call` clip, the owner reads "Hungry: needs food" with expiry + 1,200; after 1,199 → nothing; returns to 17 → nothing, to 16 → cue. Fed to WANTS → NONE in that tick; unfed → NONE at + 1,200. A player with trust 5 (below the keeper line) → cued (N49 follow-up); a stranger with trust 0 → nothing. An owner meeting it for the first time, and an owner and animal unloaded together and loaded again → nothing. The owner walks off, the chunk unloads, the owner returns 3,000 ticks later → cue at the first pass after the load. ALONE: the alone cause at 71,999 ticks → no cue, at 72,000 → "Lonely: needs its own kind"; another adult joins its group → the line ends in that tick; stress 30 from another cause with no alone cause → no ALONE cue. First call with lastCueCall NEVER → STARTED and one call. Two keepers return 50 ticks apart → two calls 200 ticks apart, two lines. Nine keepers return together → 8 cues; the ninth is cued at the first pass after an entry ends while it is still inside 16. Drinking at the return (look BUSY) → the line shown, no call, lastCueCall unchanged; one call at the first pass after it stops. Leaves 24 blocks and comes back inside the line's life → line shown again, no second call. Reload with one delivered and one pending entry → both lines back, one call (the pending one). A T. rex → faces, no clip, no sound, line shown. D1 trust, fear and familiarity equal those of a matched animal with no cue.
- GameTest N51: a zombie bites player A's tame raptor; keeper K within 16 hits the zombie at 199 ticks after its last bite → K + 5; a second K hit → 0; a K hit at 200 → 0; a K hit before the first bite → 0. The zombie pauses 400 ticks, bites again, K hits → 0 (same attack); reload mid-attack, K hits → 0; the zombie dies, a second zombie bites, K hits it → + 5. K shoots the zombie from 40 blocks → 0; the zombie 20 blocks from the tame when hit → 0. A raptor pack of 3 bites: K hits two members → + 5 once. Nine zombies in turn: the ninth opens no attack and pays 0. Five zombies one after another in one in-game day, each killed before the next bites, K hits each → K + 25 (no daily cap). Five keepers hit the zombie → 4 credited. The tame hunts a Gallimimus that kicks it (P9): K hits the Gallimimus → 0, also after a reload inside recentPrey. K's wolf bites the tame, K hits the wolf → 0. Player B hits the tame, K hits B → K + 5, B − 20 (P1a); B hits again after 300 ticks, K hits B → 0. A gives the tame to K mid-attack → log cleared, K's next hit → 0. Stress 25 → 0 and the D6 stall line. Owner at the trust cap → no change.
- GameTest, cost: 100 tame raptors and one zombie that bites each in turn (100 open attacks on one attacker), 5 keepers hitting it for 2,400 ticks → first ≥ 1 award; then per keeper hit ≤ 100 index records traversed, ≤ 100 awards, D6 sends only on change; ≤ 8 attacks per tame. 100 tames, 5 keepers, 30 zombies → credits only from listed attackers, index lookups ≤ 1 per player hurt event; need-cue checks ride D1 part A (no new scan); 0 new packet types. Timing measured apart.

**Cost.** Part A: arithmetic in an existing event. Part B: one snapshot and the gates per eaten serving (one bite per 60 ticks per eater); the merge mixin adds one UUID compare per vanilla merge test. Part C: per player already listed by D1 part A, one entry read and one band read per 20 ticks; ≤ 8 presence and ≤ 8 cue entries per animal; at most one call per animal per 200 ticks. Part D: one hash lookup per hurt event caused by a player, plus its bucket: the tames that attacker hurt in the last day (100 in the worst case, each O(1), each award one D1 write); per tame ≤ 8 attacks × (8 + 4) UUIDs. Nothing grows with the square of the herd. Network: D6 payloads on change only.

**Do not copy.**
- The mod lets the heal take its share of any eaten item, by any route (FaunaNeedsSystem.java:167-190): here only a hand meal of a tame, inside the D6 wait.
- The mod pays a dropped meal later at half share with no wait of its own (Delivery.java:5, M97): here the animal-wide 2,400-tick wait and the hunger gate hold.
- The mod pays DEFEND and HUNT_TOGETHER, so hurting the animal's prey also pays (Knowledge.java:476-478): here prey never pays.

**Art needed.** The cue works without any of it: the face turn (look) and the line always; the clip and the sound only where Done.
| Model | Call clip | Contact call sound | Cue today |
| --- | --- | --- | --- |
| Tyrannosaurus | `dramaticcall` Needs export (Art:290) | Missing (Art:326) | face and line only; art needed: the clip export and a contact call sound |
| Velociraptor, Nublar | `roar` Done (Art:517) | call_1, 2 Ready to import (Art:571) | clip; silent until import |
| Velociraptor, Sorna | `call` Needs export (Art:547) | same files, Ready to import (Art:571) | face and line only |
| Dilophosaurus | `call` Done (Art:779) | call_1..13 Ready to import (Art:808) | clip; silent until import |
| Triceratops | `call` Needs conversion (Art:981) | call_1..3 Ready to import (Art:1013) | face and line only |
| Brachiosaurus | `call` Done (Art:1171) | call_1..3 Ready to import (Art:1200) | clip; silent until import |
| Gallimimus | `calling` Done (Art:1354) | broadcast, bellow, chirp Ready to import (Art:1376) | clip; silent until import |

### D27. Owner tools: sleep point, order wheel, call-off and whistle
Package: F2.6 (handling), F2.4 (sleep), F2.0 (tame-command step). Serves or changes: D496, D108, D19 parts E to G, D20 part C, D11 (part A: the plain use arrives as a payload, below), D18 part E, D22 (input unchanged), D23 part E (rival, read), D12, D498 (cleared by a call-off), D524 (unchanged). Decided (lead, 2026-12-09):
- N53: an owner can set a sleeping place for a tame: it walks there at sleep time, uses it as its bed while it can reach it, and roams by day. Adds to N10 (D19), D496 (part A).
- N54: a plain use still cycles the order; a held use opens a five-slot order wheel. One new GUI art item. Adds to D496 (part B).
- N55: one owner-only call-off clears the attack target of every owned animal within 16 blocks; it starts no attack. Adds to D496 (part C).
- N56: a whistle bound to one owned animal; within 32 blocks the animal walks over on a normal path; never a teleport, never storage; the whistle item is new art. Adds to D496 (part D).
- N53 follow-up (lead, 2026-12-09), against the recommendation: a roaming tame (D11 roam free, a herd member) uses its owner's sleep point only when the point lies inside its herd's rest radius R that night; otherwise it rests with the herd by D19's choices and the point is kept. A tame that is not a herd member is unchanged (part A; D19 part F choice 0).
- N53 follow-up (lead, 2026-12-09): setting or clearing a sleep point never changes the order; a follower follows, a defender defends, a roamer roams with its herd by day (part A).
- N53 follow-up (lead, 2026-12-09): a tame juvenile with both a sleep point and a companion goes to the sleep point, and the companion lies beside it there (D19 part F order 0 before C; D20 part C: the companion that links to it takes a side point of its saved bedTry spot).
- N55 follow-up (lead, 2026-12-09): after a call-off each dropped target is left alone for 1,200 ticks, saved with the animal; the hold ends early when that target hurts the animal, its owner or its young (part C).
- N56 follow-up (lead, 2026-12-09): a whistled animal takes the follow order when it arrives (a roamer leaves its herd, a tame on stay leaves its spot) (part D).
- N56 follow-up (lead, 2026-12-09): the whistle wakes a sleeping tame; the sleep it already had counts toward the night (D19 sleep gate, D272), a night short of the full share is lost sleep (D105) (part D).
- N56 follow-up (lead, 2026-12-09), against the recommendation: the Keeper Whistle recipe is shapeless, 1 bone + 1 iron nugget (part D).
- N56 follow-up (lead, 2026-12-09): the whistle can be dyed; crafting it with a dye colours its binding layer through vanilla 26.2's dye recipe (part D).
Rows against approved rules, resolved here: (1) D108 pins a tame on "stay" (and at a go-there destination) day and night, so the sleep point is used under follow and defend, under roam free only inside the herd's R (above), and kept unused while it stays; "roams by day" cannot hold on stay. (2) D496 follow teleports beyond 18 blocks; a whistle walk and a bed walk suspend that teleport (part A, part D).
Still open: none.

**Inputs on an owned dinosaur.** Every row is a server step behind the D11 filter (server resolves sender and reach; one per player per animal per tick).
| Input (owner) | Effect | From |
| --- | --- | --- |
| Use, empty main hand, released before 10 ticks | order cycle, sent as OrderInputPayload(CYCLE) | D496 |
| Use held 10 ticks, empty main hand, not sneaking | order wheel | N54 |
| Use, empty main hand, downed (D12), an item in the off hand | no hold-back, no cycle or wheel: the off-hand message reaches D6 step 0 (the downed feed) | D11 part A, D18 part E |
| Sneak-use, empty main hand | give or release | D11 |
| Use with any item in `#minecraft:beds` / sneak-use with one | set / clear sleep point | N53 |
| Use with the Animal Marker / sneak-use with it | mark / remove | D22 |
| Use with the Keeper Whistle | bind | N56 |
| Key "Call off attacks" (default V, remappable; vanilla 26.2 binds V only as the F3 + V debug chord, `Options.keyDebugDumpVersion`) | call-off | N55 |
A non-owner's empty hand stays the D18 touch; food stays D6. The owner's off-hand food on a healthy animal feeds nothing: the empty main hand gives the order input (D18 `offer` = none for the owner).

**In game.** A keeper uses a bed on a roaming tame Triceratops in the barn: from then on, on each night its herd rests round the barn, it lies on that spot, and on nights the herd rests in the far meadow it lies with the herd; by day it grazes with its herd; a following raptor with a point sleeps there and follows again in the morning. Holding right-click on a tame raptor for half a second opens a ring of five orders. Two tame raptors chase a pig; the keeper presses V and both let go, and leave that pig alone for a minute. A keeper blows the whistle (crafted from a bone and an iron nugget, its cord dyed red) bound to "Rex" from the paddock gate: Rex walks round the pond to the keeper and follows; if Rex is behind a fence, the keeper reads "Rex can't reach you".

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `SleepPoint` | (dimension id, pos packed long) or none | saved on the animal; not synced |
| hold count | (entity id, ticks held) | client only, not saved |
| defend stamps | (owner lastHurtByMob timestamp, owner lastHurtMob timestamp): the vanilla owner-hurt target pattern's two stamps | saved on the animal (NBT `DefendSeen`), so a reload does not copy a called-off incident again |
| `lastCallOff` per player | long; absent before the first press | server map, written before the query, removed on logout |
| `CallOffHold` | ≤ 4 entries (target UUID, until long, absolute game time), oldest until out; expired entries drop on read and save | saved on the animal (NBT `CallOffHold`) |
| `HoldIndex` per level | held target UUID → holder entity ids | server, not saved; entry made on write or holder load, removed on expiry, early end, holder unload or removal |
| `bound_animal` | data component on the whistle stack: (animal UUID, name text) | the item; no animal data |
| `minecraft:dyed_color` | vanilla `DataComponents.DYED_COLOR` on the whistle stack, absent = undyed | the item |
| `WhistleCall` | (caller UUID, order at the call, deadline long, best distance, bestAt long) or none | server field on the animal, not saved: a reload ends the call, order unchanged |

**Update.**
```
A. Sleep point (N53). Set: owner, bed item, not sneaking, animal not downed: SleepPoint = (its dimension, its
   block) (it stands there, so the body fits); the bed is not used up; action bar "{animal} will sleep here".
   Sneak: clear, "{animal} picks its own bed again". Cleared also by a D11 GIVE or RELEASE and a bond break.
   A set or a clear never changes the order (N53 follow-up). Per order at rest time: FOLLOW, DEFEND, ROAM_FREE
   -> the point is tried; STAY, and GO_THERE in either phase -> D108 keeps it on its spot or on its way, the
   point is kept unused.
   Rest (D19 part E timing, once per sleep window or long rest): D19 part F choice 0, tested as D19 tests the Bed:
     deferred (not tried tonight, kept): another dimension; beyond bed.max_walk (48) of the animal; its column
       not entity-ticking; the pick's one path search refused by the budget; ROAM_FREE in a group (N53
       follow-up) and the point outside the herd's rest radius R tonight: for a follower, R round the leader's
       chosen spot (D19 part F's follower test); for the leader, R round where it stands
       at the spread start, since the herd lies round its spot and the point must not move the herd. A
       groupless roamer (no herd of its species found yet), a follower and a defender have no R test.
     passes: D19 reach(c) as for the Bed (fit, the fenced herd fill, the resting hard minimum from every
       reserved spot, no live danger place in range, the straight line or the pick's one path search); not
       within ps(a) of a live rival (D23 part E: skipped tonight).
     Pass -> tonight's spot, reserved as its rest spot (in a group); D19's Bed is neither used, written nor
     counted that night. Fail or deferred -> C (a juvenile's companion side, D20 part C), then D19 choices 1 to
     5 as decided; the point is kept; no failed night is counted either way.
   Walk: D19 part G (graze speed 0.6, deadline). A follower or defender stops following at REST entry, so the
   D496 follow teleport does not pull it back; it follows again on waking (FOLLOW pauses while it sleeps).
   A juvenile with a companion p: the point first (choice 0); p comes to its side only when p links to it and
   p's own choice 0 does not pass (D20 part C); a one-way link, or p's own passing point, leaves p on its own.
B. Order wheel (N54). Client: use key pressed with the crosshair on a dinosaur whose synced owner is the local
   player, main hand empty, not sneaking, not riding, and not (the synced downed flag (D12) on and an item in the
   off hand): the loader's client use-key hook holds back the vanilla interaction (checked against the loader at
   build time). Each client tick while the key is held on that
   animal: count + 1. Released before hold_ticks -> send OrderInputPayload(entityId, CYCLE). Count reaches
   hold_ticks -> open OrderWheelScreen; no packet. Crosshair leaves first -> nothing is sent.
   Screen (not a pause screen): five slots, follow, stay, defend, go there, roam free, the current one
   marked; a click, or keyboard focus (Tab, arrows) and Enter, sends OrderInputPayload(entityId, PICK, orderId)
   and closes; each slot narrates its order and "selected" for the current one; Esc, the animal removed,
   farther than 8 blocks, or a synced owner change closes it with no packet.
   Server, both kinds: one check canOrder(sender, a): a = the parent of the addressed entity or body part
   (D434), alive in the sender's level; sender is a's owner now, alive, not spectator, not a passenger, not
   sneaking, main hand empty; not (a downed (D12) and an item in the sender's off hand); the sender is within
   vanilla entity interaction reach of a's box + wheel_reach_margin (2), and a block clip (COLLIDER) from the
   sender's eye to the nearest point of a's box or one of its part boxes hits no block (no order through a
   wall); not more than one order input per player per animal per tick (D11 lastOwnerUse); orderId one of five
   explicit ids (never ordinal()). Any failure -> refused, no change. CYCLE: the D496 cycle step exactly
   (D11 part C switches give and release while a transfer is armed). PICK: refused while a transfer is armed;
   else the same step set to that order (D11 part F enter and leave rules; GO_THERE as the cycle sets it, the
   F2.6 block-target input sets its destination); the current order -> no change. D18 part E's owner touch
   look runs when the step accepts.
   One path per gesture: the owner's plain empty-hand use reaches the order step only as this payload. A
   vanilla MAIN_HAND interaction for that use (the client held it back, so one that arrives is a second copy
   of a gesture) is consumed with no order change and no touch look. Sneak-use and the downed off-hand PASS
   stay on the vanilla path (D11 parts A and B).
C. Call-off (N55). Client: the key acts only with no screen open and F3 not held (vanilla's F3 + V chord
   never sends it) -> CallOffPayload(). Server: sender alive, not spectator; t = lastCallOff[sender]; t
   present and now - t < repeat_ticks -> ignored; else lastCallOff[sender] = now, before the query, so an
   empty press counts too. Query Dinosaur entities in the sender's box ± range (every dinosaur in the box is
   inspected, owned or not); keep owner == sender and box-centre distance <= range. For each d, every case
   alike (an ordered defend, a hunt, a fight, a parent defending its young, nest or egg (D498), young
   provoke, an adult joining a juvenile's fight): clear ATTACK_TARGET and the defend target; cancel a strike
   in its wind-up (no damage lands from it); end a hunt or fight through its normal stop, with no D524 result
   for d or its opponent and no failed-target entry; set d's defend stamps to the owner's present
   lastHurtByMob and lastHurtMob timestamps, so the vanilla owner-hurt pattern (a copy only when a stamp
   changes) does not copy the abandoned incident again. The owner's combat record, other owners' animals and
   vanilla pets are not touched. No target is set.
   Hold (N55 follow-up): each entity d dropped (its attack target, defend target, hunt target or fight
   opponent; ≤ 2 distinct per call-off) -> CallOffHold add (UUID, now + hold_ticks), an existing entry for it
   renewed, a fifth evicts the earliest until; HoldIndex add. While an entry is live, every writer of d's target
   (hunt and prey scans, fight start, the owner-hurt and owner-attack copies, D498 nest, egg and young defence,
   young provoke, an adult joining a juvenile's fight) skips that UUID as if absent; other
   entities are untouched. Early end: a hurt with health lost > 0 of d, d's owner, or d's young (a living animal
   whose saved parent is d; an egg or nest is not young) whose attacker (direct or projectile owner) is a held
   UUID -> on the game thread, one HoldIndex lookup for the attacker, each holder in the same level checks the
   victim and removes its entry; the same hurt then reaches the sensors as decided and may give d that target.
   Nothing else ends a hold early (a nest provocation with no hurt, or the owner's own new hit on that entity,
   leaves it held). Other dropped targets stay held. Afterwards the sensors run as decided for every other
   entity.
   Action bar "Called off {n}" or "Nothing to call off".
D. Whistle (N56). Item, stack size 1. Use on an owned tame: unbound -> bind (UUID, name); bound to it ->
   "Already bound to {name}"; bound to another -> refused, "Bound to {name}: sneak-use in the air to unbind";
   not the owner -> "Not your animal". Sneak-use in the air: unbind. Use in the air, bound: call.
   Call (server): a = level.getEntity(uuid) in the caller's level (loaded only: no chunk loading, no storage).
   None, or box-centre distance > call_range (32) -> "{name} is too far to hear". Not the caller's -> binding
   cleared, "Not your animal any more". Downed -> "Not while it is down". Else WhistleCall = (caller, its order,
   now + call_max_ticks, best = box-centre distance, bestAt = now); vanilla item cooldown cooldown_ticks.
   Asleep -> it wakes (N56 follow-up); the night is settled by D19's sleep gate as at any wake.
   `AnswerWhistle`, in the tame-command step: path to the caller through the need-walk budget at D496 follow
   speeds (N59's no-sprint rule applies); re-path when the caller moved > 2 blocks, at most once per 20 ticks;
   a budget refusal waits, never fails. AVOID, FIGHT and HUNT pause the walk. The follow teleport does not run
   while a call is live. Progress: the distance below best - 1 -> best and bestAt update.
   Arrival: box gap <= follow stop distance 2 and D21 contact(a, caller) (|feet y difference| <= 1, the eye line
   hits no block collider; no arrival through a fence or a floor) -> (N56 follow-up) command FOLLOW (D11 part F
   leaves a roaming group), "{name} is here".
   NO_PATH, a PARTIAL path (vanilla Path.canReach() false), or now - bestAt >= stall_ticks -> "{name} can't
   reach you". Caller > call_range + 8, in another level or offline, the deadline, downed, the caller no
   longer its owner (GIVE, RELEASE, bond break), or any order write (the order setter clears WhistleCall)
   -> the call ends. Every end stops the walk's navigation. Every end except arrival leaves the order as it
   was, with its D496 rules (a follower beyond 18 blocks teleports as it would have without the call).
   Recipe (N56 follow-up): `data/projectnublar/recipe/keeper_whistle.json`, type `minecraft:crafting_shapeless`,
   ingredients `minecraft:bone` and `minecraft:iron_nugget`, result 1 Keeper Whistle (unbound, undyed).
   Dye: `data/projectnublar/recipe/keeper_whistle_dye.json`, vanilla 26.2 `DyeRecipe` (serializer
   `minecraft:crafting_dye`; fields `target` = the whistle, `dye` = `#minecraft:dyes`, `result` = the whistle):
   one whistle plus one or more dyes in the grid; it copies the stack's components (so `bound_animal` stays) and
   sets `minecraft:dyed_color` (`DyedItemColor.applyDyes`, so a re-dye mixes with the old colour as for leather).
   Client item model: the base layer untinted, the binding layer with tint source `minecraft:dye` (vanilla
   `Dye`, `default` = the binding's undyed colour from the sprite).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Hold to open the wheel | 10 | client ticks | A click still cycles | the mod: staff hold ≥ 10 ticks (RattlestaffItem.java:99-103); BoD cycles on sneak-use (CommandWheelInputHandler.java:36-59), not taken (D11 owns sneak-use) |
| Wheel reach margin | 2 | blocks beyond vanilla reach | A step back keeps the pick valid | Nublar's own |
| Sleep point walk horizon | 48 | blocks | A far point waits for a nearer night | D19's Bed horizon `bed.max_walk` (the point is used as its bed) |
| Call-off range, repeat | 16, 10 | blocks, ticks | | range N55; repeat Nublar's own |
| Call-off hold, entries | 1,200, 4 | ticks, held targets per animal | A called-off hunter leaves that prey alone for a minute | hold N55 follow-up; entries Nublar's own |
| Whistle range, cooldown, walk limit, stall | 32, 100, 600, 100 | blocks, ticks, ticks, ticks | A walk that gains no block in 5 s gives up | range N56; cooldown DragonWhistleItem.java:152; limit and stall Nublar's own |

**Data and config keys.** No species key. TOML, server unless stated; clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `orders.wheel_hold_ticks` (client) | int | 5..40 | 10 |
| `orders.wheel_reach_margin` | double | 0..4 | 2 |
| `call_off.range`, `.repeat_ticks`, `.hold_ticks` | double, int, int | 4..32, 1..100, 200..6,000 | 16, 10, 1,200 |
| `whistle.call_range`, `.cooldown_ticks`, `.call_max_ticks`, `.stall_ticks` | double, int, int, int | 8..64, 0..1,200, 100..2,400, 20..400 | 32, 100, 600, 100 |
The sleep point reads D19's `bed.max_walk`; it has no key of its own.

**Tests.** Each asserts the effect first, then the bound.
- GameTest N53: the owner uses a red bed on a following tame Triceratops in a covered barn spot, walks it 20 blocks away → at the sleep window it walks to the point and lies within 1 block; its D19 Bed unchanged; next morning it follows (order FOLLOW unchanged by the set); save and reload → the point kept, the next night the same. A point 40 blocks away by a walkable route round a wall → used (the path search runs); the barn gate closed → it sleeps by D19's pick, the point kept, no failed night; the gate opened → back at the point. The point at 49 blocks → deferred that night, kept; at 47 → used. A crowded barn: another body reserved within the resting minimum of the point → not used tonight, kept. A live danger place on the point → skipped, used after it expires; its live rival within ps(a) of the point → skipped tonight. On stay and on go-there: sleeps on its spot, the point kept. DEFEND → used, defends again next morning. Sneak-use with a bed → cleared. A non-owner's bed use → nothing. A GIVE → cleared. A juvenile with a point and a companion that links back → lies at the point and the companion beside it; a one-way link → the companion picks its own spot; a companion with its own passing point (another owner) → it sleeps at its own point; the juvenile's point walled off → it lies at its companion's side (C).
- GameTest N53 roaming: a roaming tame Gallimimus follower with a point inside R round the leader's chosen spot → lies at the point, its Bed unchanged, still a member and ROAM_FREE next morning; the herd rests elsewhere with the point 30 blocks outside R → lies by D19's choices inside R, the point kept, no failed night; the next night the herd rests round the point again → back at the point. The same tame as herd leader: the point inside R of where it stands at the spread start → lies there and the herd spreads round it; outside → picks by D19, point kept. A groupless roaming tame (no herd of its species) with the point 30 blocks away → sleeps at the point.
- Client GameTest N54 (hidden desktop): a click of 9 ticks on an owned raptor → one CYCLE (follow → stay) and no vanilla interaction sent; a hold of 10 → the wheel opens, no order change; pick roam free → ROAM_FREE, one payload; Tab to each of the five slots → each narrates its order, Enter on defend → DEFEND, one payload; Esc → no payload; the crosshair leaves at tick 5 → nothing. Sneak-click → D11 arms, no wheel. The healthy owner with food in the off hand: a click → one CYCLE, no feed (D18 `offer` none). A guest with the same off-hand food → the D18 feed from the off hand, no payload. D12 switch on, the owned raptor downed, food in the off hand, a hold of 10 → no wheel, no payload, the D6 step 0 feed. F3 + V → no CallOffPayload; V alone → one. Until the wheel art is Done, the five slots are vanilla buttons with narration; when it is Done the same focus, selection and narration checks run on the ring at GUI scales 1, 2 and 3.
- GameTest N54 server: PICK from a non-owner, for an animal in another level, from 3 blocks beyond reach + 2, through a wall at 3 blocks, from a sneaking or riding owner, with a downed animal and food in the owner's off hand, an unknown order id, or two in one tick → refused, order unchanged; a stale PICK after a GIVE → refused; PICK with a transfer armed → refused; PICK of the current order → no change; PICK stay from roam free → out of its group in that tick (D11); a PICK addressed to a body part → the parent changes. One gesture sent both as a vanilla interaction and a CYCLE payload → the order changes once.
- GameTest N55: two tame raptors attacking a pig, one defending against a zombie, and a tame parent attacking a player at its nest, 10 blocks from the owner; V → all four lose their targets in that tick, a strike in its wind-up deals no damage, no D524 record for any side; with the pig, the zombie and the player passive, the defender does not copy the owner's old attacker again, also after a save and reload. Hold: for 1,199 ticks neither pig hunter targets the pig, even hungry and with the pig the only prey in range, also after a save and reload; at 1,200 → it may hunt it again. The player provokes the nest again with no hurt → the parent does not defend against that player inside the hold; the player hits its chick → the parent defends at once. The zombie hits the defending raptor's owner → the defender targets it in that tick; the zombie hits the other raptor → that one fights it again. The owner hits a new mob → the defender copies it; the owner hits the held zombie → no copy inside the hold. Six call-offs on six different targets → ≤ 4 entries, the earliest ends out. A hurt by an unheld attacker → HoldIndex lookup finds nothing, no entry changes. A tame at 17 blocks → unchanged; at 16 → cleared. Another player's tame and a vanilla wolf whose owner the zombie hit → unchanged; the owner's lastHurtByMob unchanged. The first press → acts; two presses 5 ticks apart → the second ignored; an empty press then a press 5 ticks later → the second ignored. No ATTACK_TARGET set by the call-off on any animal. Logout → the player's lastCallOff entry gone.
- GameTest N56: bind to Rex, call at 30 blocks → Rex paths (no position jump > 2 blocks per tick at any tick), arrives with contact, command FOLLOW (N56 follow-up); from each of STAY, DEFEND, GO_THERE and ROAM_FREE → FOLLOW on arrival; at 33 blocks → "too far", no walk; behind a closed fence → "can't reach you", order unchanged, no teleport; the caller across a one-block wall from Rex → no arrival; a path that ends partial 2.5 blocks away → "can't reach you"; Rex boxed in with no progress for 100 ticks → "can't reach you"; caller walks to 45 blocks mid-walk → call ends, order unchanged, navigation stopped; the owner cycles the order mid-walk → call ends, new order kept; a GIVE mid-walk → call ends; a second call at + 99 ticks → blocked by the cooldown, at + 100 → works; a whistle bound to another animal used on Rex → refused; after a GIVE the old owner's call → binding cleared; Rex unloaded → "too far"; Rex asleep with its full share slept → wakes, walks, no lost sleep; asleep at a quarter share → wakes, lost sleep; reload mid-walk → no call, order unchanged.
- GameTest N56 recipe and dye: 1 bone + 1 iron nugget in any two grid slots → one unbound, undyed Keeper Whistle; an iron ingot + string → no result. A whistle bound to Rex + red dye → one whistle, still bound to Rex, `minecraft:dyed_color` set to red's colour; + red and yellow → the mixed colour; dyed red then blue → the vanilla mix of the two; two whistles + a dye → no result; a whistle + a stick → no result. Client GameTest (hidden desktop): the dyed whistle's binding layer draws in the dye colour and the base layer unchanged; an undyed one draws the sprite's own binding colour.
- GameTest, cost: 100 tame raptors owned by one player and 100 of another owner within 16 blocks, call-off pressed every tick for 100 ticks → 10 queries, each inspecting ≤ 200 dinosaurs and changing only the 100 owned; 0 targets set; each owned raptor ≤ 4 hold entries; then 1,000 hurt events by unheld attackers → 1,000 HoldIndex lookups, 0 holder visits. Timing measured apart.

**Cost.** Sleep point: one extra candidate per rest pick, inside D19's budget. Wheel: client-side count; ≤ 1 payload per click or pick. Call-off: one entity box query per accepted press, at most one per repeat_ticks per player, linear in all dinosaurs in the box, owned or not. Hold: ≤ 4 UUID compares per target write of a holder; one hash lookup per hurt event with a living attacker, then only that attacker's holders (each O(1)). Whistle: one level lookup per call; one walker per call with ≤ 1 path request per 20 ticks in the need-walk budget. No synced data added.

**Do not copy.**
- BoD forces a chunk to find the bound dragon and can store it (the region ticket WhistleStable.java:75-77, its cleanup DragonWhistleItem.java:221-230, storage DragonWhistleItem.java:113-138): here the whistle reads only a loaded animal and holds only its UUID and name.
- BoD calls only under open sky in the Overworld (DragonWhistleItem.java:174-179): here a walk path decides.
- BoD cycles stances with sneak-use (CommandWheelInputHandler.java:36-59): here sneak-use stays D11's.

**Art needed.** (1) Order wheel GUI: a ring with five order slots and icons (one GUI art item); until Done the wheel draws five vanilla buttons with text and narration. (2) Keeper Whistle item sprite, 16 × 16, with the binding as a separate layer drawn in a light neutral tone, tinted by the `minecraft:dye` tint source (G33c, N56 follow-up); the item ships when it is Done, GameTests use a test texture. (3) A whistle sound; until Done the whistle is silent. No clip: the walks use each model's Done walk clip.

### D28. Play, fetch, after a collapse, and lead length
Package: F2.5 (keeper tag), F2.7 (fetch), F2.6 (after a collapse, lead), F2.1 (gait limit). Serves or changes: D107, I7, D20 parts D and E, D21 part A (mouth slot, contact), D108, D112 and D171 (item carrying quirk), D12, D7, D92, D525 (gait limit), D6, P8c (unchanged), D26 part B (thrown-food credit and its merge rule, read). Decided (lead, 2026-12-09):
- N57, trial: a tame juvenile invites its owner to the chase game once per in-game day; 2 to 4 catches or 240 ticks; no trust. Adds to D107 (part A). "240 ticks" is read as 240 ticks with no catch, as in the recommendation shown with the question (G23b).
- N58, keeper game: a tame with the Item carrying gene (F2.7) brings back an item its owner dropped, within 16 blocks, one at a time, with the walk clips. Adds to the F2.7 gene (part B).
- N59: a tame that stands up from a P18 collapse cannot sprint for one in-game day or until full health; the hover box shows it. Adds to P18, D12 (part C).
- N60: the distance at which a lead snaps is a species value, start vanilla's 12 blocks for all, tuned for Brachiosaurus and Tyrannosaurus. Changes vanilla's fixed 12 (part D).
- N57 and N58 follow-up (lead, 2026-12-09): a tame on stay, or at its go-there destination, may play keeper tag inside play_radius of its spot and fetch items within fetch_radius of its spot, then walks back to the spot. Adds to D108 (a "stay" blocks social moves: keeper tag and fetch become the exceptions, like its walks to food and water) (parts A and B).
- N58 follow-up (lead, 2026-12-09), against the recommendation: a fetcher that is not hungry brings back food of its own diet like any item; a hungry one eats it (F2.4). A unit it fetches never pays D26's thrown-food credit (part B).
Rows against approved rules, resolved here: (1) D21 and fetch share the one mouth: one carried thing at a time. (2) Fetch answers the owner's drops as a keeper game; D171's 2-to-5-minute quirk timer does not gate it. (3) D26 part B (N48) cancels item merges between different throwers; fetch reads that rule, so a pile is one thrower's (part B).
Still open: none.

**In game.** A keeper's tame raptor chick runs up once a day, darts off twice and waits: the keeper chases and touches it, then it chases the keeper back; after a few catches, or 12 s with no catch, it stops. A keeper with a llama-gene Triceratops drops a stick: it walks over, picks it up in its mouth and drops it at the keeper's feet, one stick at a time. A raptor chick told to stay by the gate still plays tag round that spot, a gene Triceratops on stay fetches round its spot, and each walks back to its spot after. A raptor that stood up after a collapse walks and trots but cannot sprint until the next day or until it heals fully; its box reads "Weak after its collapse: can't run". A lead on a Brachiosaurus snaps at its own species distance.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `keeperTagAt` | long game time of the last invitation, `NEVER` | saved on the juvenile (NBT `KeeperTagAt`) |
| keeper game | (phase INVITE / CHASED / CHASER, catches, target 2..4, startAt, lastCatchAt, armed, origin pos) | fields on `KeeperTagGame`, not saved: a reload ends the game, the day stamp stays |
| `FetchCarry` | (ItemStack, count 1, with its components; owner UUID; drop point O packed long; deadline long) or none | saved on the animal (NBT `FetchCarry`) |
| fetch trip | (reserved item entity UUID, O, deadline long) or none | field, not saved: a reload frees the reservation |
| `FetchBoard` per owner and level | ≤ 16 candidate item entity ids, built at; reservations item id → fetcher UUID | server, not saved; removed on logout and after 200 ticks unasked |
| `PendingFetchDrops` per level | ≤ one entry per failed terminal drop: (ItemStack, pos, despawnAt) | level saved data; retried every 20 ticks |
| `fetchSkip` | ≤ 4 (item entity UUID, until long), oldest out | field, not saved |
| `CARRIED_ITEM` | D21's synced display stack: count 1, no components, built new | synced entity data, on take, end and load only |
| `weakUntil` | long game time; 0 = none | saved (NBT `WeakUntil`) |
| `lead_snap_distance` | species value, blocks | species data; carried in `SpeciesProjection` (species sync) |

**Update.**
```
A. Keeper tag (N57). `InviteKeeperTag`, IDLE, checked every 100 ticks, first due phased by id. Start, all true:
   tame, growth <= 0.5 (the juvenile band of D20); any order but GO_THERE on its way (STAY, and GO_THERE at its
   destination, play round their spot: N57 follow-up); the F2.0 Play act's content condition; awake, not
   downed, not weak(a) (part C), no activity above IDLE running, no D107 Play act running; the active model has a Done run clip (BL F2.0: an act with a missing clip drops
   out until its row is Done); now - keeperTagAt >= 24,000 (or NEVER); the owner online in this level, not
   spectator or riding, within invite_radius with sees(juvenile, owner) (D10). Then keeperTagAt = now (saved:
   once per day, played or not); target = 2 + random(0..2); owner's action bar "{name} wants to play: catch
   it!"; origin = here, or for STAY and GO_THERE at its destination the spot (D108 spot).
   One movement owner: while the game runs, KeeperTagGame alone writes the juvenile's navigation and move
   target; the FOLLOW walk and its teleport pause (as for a whistle call, D27), the D108 spot hold pauses, D20
   besideMode is off, and the D107 Play act and Fetch do not start. At any end on STAY or GO_THERE at its
   destination: back to the spot by D108's return walk (as after a walk to food or water). Speed: the fastest
   gait the F2.1 gait limit allows it now (D525).
   Every move target lies inside play_radius of origin and BodyFit.reachY stands there.
   INVITE: face the owner (LOOK_TARGET by this behaviour; D18 part A writers leave it); twice: run hop_dist
     away from the owner, stop 20 ticks facing it. Then CHASED, armed.
   CHASED: keep a box gap >= part_gap from the owner, inside play_radius of origin.
   CHASER: wait swap_pause ticks, then path to the owner (<= 1 request per 10 ticks, need-walk budget).
   catch: armed, box gap <= catch_gap and D21 contact(juvenile, owner) (|feet y difference| <= 1, the eye line
     hits no block collider: no catch through a fence or a floor). catches + 1; lastCatchAt = now; armed =
     false; swap CHASED <-> CHASER (I7 turns).
   armed becomes true when the box gap reaches part_gap (I7: the pair parts before the next catch counts).
   The owner accepts by touching it; an owner who ignores it ends the game by the no-catch clock.
   End: catches == target; now - max(startAt, lastCatchAt) >= no_catch_ticks (240); owner farther than give_up,
   outside play_radius + part_gap of origin, offline or in another level; any higher activity, the sleep
   window, stress >= 20 or the content condition false; any hurt; downed; weak(a); an order change or transfer.
   Nothing writes trust, familiarity, fear or stress (D1 presence runs as always). Contact deals no damage.
   D20: the Companion link stays; the companion's Play act does not start with it until it ends. Clip: the
   model's run only; the Velociraptor pounce stays a young-with-young and hunt clip (D107, D521), never aimed
   at a player.
B. Fetch (N58). `FetchForOwner`, IDLE, every 20 ticks phased by id. Eligible: tame; the Item carrying gene
   expressed in its genome now (BehaviourGenes quirk); owner online in this level within fetch_radius; any
   order but GO_THERE on its way (N58 follow-up: STAY, and GO_THERE at its destination, also need the owner
   within fetch_radius of the spot); awake, not downed, no activity above IDLE; D21 CarriedFood none,
   FetchCarry none and no trip.
   spotBound(a) = order STAY, or GO_THERE at its destination: every candidate's drop point O and the hand-off
   point must lie within fetch_radius of the spot; the owner leaving fetch_radius of the spot while it carries
   -> drop(a). At any end (give, drop, a freed reservation) a spotBound animal walks back to the spot by
   D108's return walk; the D108 spot hold pauses while a trip or FetchCarry is live.
   hungry(a) = F2.4's dropped-food sensor would run for a now (its "while hungry" test, one shared function:
   hunger at or below the WANTS line 0.75 outside the D160 need cooldown, or hunger URGENT). Food = an item in
   a's diet with a diet value > 0 (G21a).
   Candidates: FetchBoard[owner], built at most once per 20 ticks, when an eligible fetcher of that owner asks:
   one Level.getEntities(ItemEntity type, the owner's box ± fetch_radius, test, list, 16) call; test: alive,
   not empty, on the ground, vanilla pickup `target` none, vanilla thrower (getOwner()) == the owner, not in
   this animal's fetchSkip; nearest to the owner first. Never a candidate: another player's drop; death, block
   and mob drops and dispenser output (no thrower); an item a fetcher brought back (spawned with `target` = the
   owner: it merges with no drop and never counts); a D21 FoodPieceEntity (not an item). Food while hungry(a)
   is never a candidate for a (F2.4 eats it; N58 follow-up); food while not hungry is a candidate like any
   item. Merged stacks: D26 part B's merge mixin cancels a merge between different throwers (one absent counts
   as different), so a pile is one thrower's and a returned item (no thrower) never joins a thrown pile. A
   fetch carries nothing the owner could not pick up by walking the same route, so no per-unit origin is kept.
   Credit (D26 part B): each unit is eaten (credit to its thrower) or fetched (never a credit), never both. The
   take removes the unit from the stack; FetchCarry keeps no thrower; give and drop spawn it with no thrower.
   The owner who picks it up and drops it again makes a new throw, which pays only when an animal eats it,
   under D26's gate and the shared 2,400-tick wait, so a drop-fetch-drop loop pays nothing.
   sameArea(x) = BodyFit.reachY stands at x, and for an animal in a fenced herd x's column is in the herd's
   reachable-area fill (D19 reach's fill term).
   Reserve: the nearest unreserved candidate whose drop point O passes sameArea; trip = (item, O, now +
   trip_max_ticks: one deadline for the whole journey). One reservation per animal, one animal per item.
   Walk at walk speed (the movement the model plays today) through the need-walk budget, re-path <= 1 per 20
   ticks.
   Take, at a box gap <= take_gap and D21 contact: one game-thread step, checked now: the reserved item alive,
     not empty, thrower the owner, `target` none; this animal still eligible (gene, owner, order); food and
     hungry(a) now -> the trip ends, nothing taken (F2.4 may eat it); CarriedFood and FetchCarry none. Then
     one unit: carried = a copy of the stack with count 1 (components kept); the item's stack shrinks
     by 1 (discarded at 0); FetchCarry = (carried, owner, O, deadline); CARRIED_ITEM = display; the reservation ends. A check false or the item gone -> the trip ends, nothing taken.
   Deliver: path to the owner; hand-off at a box gap <= hand_over_gap with D21 contact(animal, owner), the
     owner within fetch_radius of O and sameArea(the owner's feet): give(a). Then the next item, one at a time.
   give(a) / drop(a): one game-thread step, the single mouth transition: s = FetchCarry (none -> nothing);
     clear FetchCarry and CARRIED_ITEM first (a callback during the spawn finds nothing); then ItemEntity(s):
     give at the owner's feet, no thrower, `target` = the owner, pickup delay 0; drop at its own feet, no
     thrower, `target` none, default pickup delay. addFreshEntity false: a alive in this level and not leaving
     it -> FetchCarry = s again, CARRIED_ITEM set, retry next tick; in the death step or before a dimension
     change -> a PendingFetchDrops entry at that position (one owner of the item; spawned when its chunk accepts
     it, once; removed at despawnAt = entry time + 6,000, as the item would have despawned).
   Ends: a path failure to the item -> fetchSkip(item, now + 1,200); any outbound end frees the reservation.
     While carrying: a path failure to the owner; the owner gone, beyond fetch_radius of O (spotBound: or of
     the spot) or out of sameArea;
     the deadline; any activity above IDLE starting (AVOID, FIGHT, HUNT, FEED, REST); downed; an order change;
     a GIVE, RELEASE or bond break; a dimension change (before it leaves) -> drop(a); in the death step once,
     before loot. A gene read false after the take ends nothing: the carried item is still delivered.
   Load: FetchCarry decoded (count 1 and a known item, else dropped once with one log line) -> CARRIED_ITEM set
     again; a saved deadline already past -> drop(a) on its first tick; FetchCarry and a D21 CarriedFood both
     saved -> CarriedFood kept, the fetched item dropped on its first tick.
   The F2.7 carrying inventory is never touched. D21 take refuses while FetchCarry is set, and fetch while
   CarriedFood is set; each transition checks that its field still holds that stack, so a second callback in
   one tick finds none.
C. After a collapse (N59). weak(a) = tame, the D12 switch on, now < weakUntil and health < max health, read
   live wherever a gait is chosen. D12 standUp(): tame, switch on and health < max -> weakUntil = now +
   weak_ticks (one field: a later stand-up sets it anew, never adds); else weakUntil = 0. The D12 CORE need
   step (every 20 ticks, phased) writes weakUntil = 0 once weak(a) is false (bookkeeping only).
   While weak(a): the F2.1 gait limit allows no sprint on every path (walk, follow, chase, keeper tag, flee,
   swim), as D525 treats an animal below a third of stamina, with no flee exception (the row). D7's leg-wound
   slow and D92's limp below 30 % health apply as decided; it stands at 15 % health, so it also limps until 30 %.
   D6: line WEAK, every player, priority 7 (D6 order), "Weak after its collapse: can't run", shown while
   weak(a), expiry weakUntil; a weakUntil write, reaching full health, a bond loss and a switch change are D6
   part D inputs, so the line goes at once. With the D12 switch off nothing sets it.
D. Lead length (N60). Dinosaur overrides Leashable.leashSnapDistance() (26.2 default 12.0) with the species'
   lead_snap_distance; vanilla reads it in tickLeash (beyond it: LEAD_BREAK sound, leashTooFarBehaviour drops
   the lead and one lead item). The row changes the snap only: Dinosaur also overrides
   canHaveALeashAttachedTo to compare with vanilla's 12.0 (its other tests kept), so tying a lead on, and
   moving it to a fence knot (vanilla searches a 32-block box, Leashable.leashableInArea), stay as today.
   Distance is box centre to box centre. leashElasticDistance (6), the elastic pull, collision, body fit and
   the P8c herd drag are unchanged: the pull moves the body only through vanilla collision, so a fence holds
   it. Same value at every age (the hatchling option was not chosen).
```

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Catches, no-catch end | 2 to 4, 240 | catches, ticks | A short game | N57 (240 with no catch: G23b); the mod: 2 + up to 2 by temper (CourtshipTuning.java:59-60, Courtship.java:728-735); its 240-tick wait (Play.java:265-271) is a stationary wait phase that a catch resets, not this clock |
| Invite hops, pause | 2 × hop_dist 3, 20 | blocks, ticks | Reads as "catch me" | the mod: two hops of one tag distance, 20-tick look (Play.java:279-306); distance Nublar's own |
| Catch gap, part gap, swap pause | 0.5, 4, 20 | blocks, blocks, ticks | A touch; part before the next | I7; the mod arms at 3.75 × its tag reach (Play.java:187, 205), not taken: a catch here is a touch |
| Invite radius, play radius, give-up | 8, 12, 16 | blocks | | Nublar's own |
| Fetch radius, take gap, hand-over gap, trip limit, board size | 16, 0.5, 1.5, 1,200, 16 | blocks, ticks, items | | radius N58; rest Nublar's own (hand-over as D21) |
| Weak time | 24,000 | ticks | One in-game day | N59 |
| Lead snap | 12 for all | blocks, centre to centre | Shipping start | N60; vanilla `Leashable.leashSnapDistance` 12.0; the mod snaps at 6 (LeadComponent.java:8, 19) |
Playtest trial settings for N60's tuning (not shipped): Tyrannosaurus 16, Brachiosaurus 20 (their boxes are 4.0 and 12.43 blocks high, species `base_height_blocks`, so a player at a Brachiosaurus's feet is already about 5 blocks from its centre). A trial value is kept when a keeper walking the animal along a fence line and through a gate at walk speed does not snap the lead, and a closed fence still holds the body under tension.

**Data and config keys.** Species JSON `behaviour.lead_snap_distance`: number, optional, 4..32, default 12; outside the range the file fails (D436: built-in file used, the log names file and key). TOML, server; clamp:
| Name | Type | Range | Default |
| --- | --- | --- | --- |
| `keeper_tag.invite_radius`, `.play_radius`, `.give_up` | double | 4..16, 6..24, 8..32 | 8, 12, 16 |
| `keeper_tag.hop_distance`, `.catch_gap`, `.part_gap` | double | 1..6, 0..1.5, 2..8 | 3, 0.5, 4 |
| `keeper_tag.no_catch_ticks`, `.swap_pause_ticks` | int | 100..600, 0..60 | 240, 20 |
| `fetch.radius`, `.take_gap`, `.hand_over_gap` | double | 4..24, 0.25..1.5, 0.5..3 | 16, 0.5, 1.5 |
| `fetch.trip_max_ticks` | int | 200..6,000 | 1,200 |
| `taming.collapse_weak_ticks` | int | 0..72,000 | 24,000 |
The once-per-day gap (24,000), the 2-to-4 catch range and the board size (16) are fixed values, not keys.

**Tests.** Each asserts the effect first, then the bound.
- Unit `KeeperTagRules`: target draws 2, 3 and 4 only; armed false after a catch, true at part_gap; ends at catches == target and at 240 ticks with no catch, not at 239.
- GameTest N57: a tame Velociraptor chick (Nublar model) at stress 0 with its owner at 6 blocks in view → invitation, two hops, CHASED; the test player's box moved to touch it → catch 1, roles swap; a touch before they part 4 blocks → not counted; parted, then touched by the chick → catch 2; with target 2 → ends. No catch for 240 ticks → ends; 239 → still running. The owner standing still across a fence with the chick pressed to it → no catch, ends at 240. While it runs: no FOLLOW move or teleport writes and no Play act or fetch starts; the owner leaves play_radius + 4 of origin → ends. The order cycled mid-game → ends. A weak chick (part C) → no invite. A chick on stay with the owner at 6 blocks → invites; every move target within 12 of its spot; the owner steps beyond play_radius + 4 of the spot → ends; at the end it walks back and stands within 1 block of its spot; the same at a go-there destination; on its way to a go-there destination → no invite. A second invitation at + 23,999 → none; at + 24,000 → one; save and reload in between keeps the stamp; a reload mid-game ends it. D1 rows equal those of a control chick. Owner at 9 blocks → no invite. A Sorna-model chick and a Gallimimus chick (run not Done) → no invite. A hit by the owner ends the game and costs trust (P1a).
- GameTest N58: a tame Triceratops with the gene; the owner drops a stick named "Toy" with Unbreaking 10 blocks away → it walks, takes one (FetchCarry set, one CARRIED_ITEM write), gives it at the owner's feet (FetchCarry cleared, one ItemEntity with no thrower and the owner as `target`); the owner picks up exactly one "Toy" with the same components; at every tick the world, the carrier and the owner hold the dropped count and components between them. A stack of 64 named sticks → one taken, 63 stay; delivered one at a time. Item at 17 blocks → ignored; 16 → fetched. The owner walks 20 blocks from the drop point mid-trip → dropped once at the fetcher's feet; the owner outside a closed fence, or on a floor above → no hand-off, dropped once. Two fetchers of one owner and two sticks → each reserves one; one stick → one fetcher. The owner's 3 sticks dropped on another player's 1 → two item entities stay (D26 merge rule); only the owner's 3 are fetched. Another player's stick, a dispenser's stick → never taken. The returned stick → merges with no drop and is not fetched again. A hopper takes the stick in the take tick, or a D21 take of meat beside it → nothing duplicated. Wheat for a hungry Triceratops → eaten, never reserved; for a full one (hunger 0.9) → fetched, one unit at a time, the owner's trust unchanged (D26: no credit); the full one turns hungry between the reserve and the take → nothing taken, it eats the wheat, the owner credited per D26; it turns hungry while carrying → dropped once with no thrower, eaten, nobody credited. The returned wheat beside the owner's thrown wheat → two item entities. A gene-negative sibling → nothing; the gene read false after the take → still delivered. Killed while carrying → exactly one "Toy" with its components; the same with its chunk refusing the spawn → one pending entry, spawned once later. Frightened (AVOID) → dropped once. Save, unload, reload mid-trip → still carried, display shown again, delivered once; reload with the deadline passed → dropped once; a save holding both CarriedFood and FetchCarry → food kept, the stick dropped once. A player who starts tracking mid-trip sees only the display (count 1, no name, no enchantment). Spawn refused while alive → kept, retried, one stick. On stay: a stick 10 blocks from the spot → fetched and handed over with the owner 6 blocks from the spot, then it walks back within 1 block of the spot; a stick 17 blocks from the spot → never reserved; the owner walks 17 blocks from the spot mid-carry → dropped once, back to the spot; on its way to a go-there destination → no fetch. An order change mid-trip → dropped once. A raptor mother with CarriedFood → no fetch; while fetching → no D21 take. An animal without the gene → nothing.
- GameTest N59 (D12 switch on): a raptor stands up at tick S → cannot sprint at S + 23,999 (chase speed capped as D525's tired limit), nor when it flees or swims; at S + 24,000 → sprints; healed to full at S + 100 → sprints at S + 101 (no wait for the 20-tick step) and the line goes; the hover line shows to every player with expiry S + 24,000; its bond broken at S + 500 → sprints at once, no line; the switch turned off and reloaded → sprints, no line; it stands at full health (regen while down) → never weak; it stands untamed (bond lost while down) → not weak; a leg wound still slows it by 30 %; reload at S + 1,000 → still weak until S + 24,000. Switch off → never weak.
- GameTest N60: a raptor on a lead, holder at a centre distance of 11.9 → held; 12.1 → snaps once, one lead item, LEAD_BREAK. A test species file with 16 → 15.9 held, 16.1 snaps once; tying on at 11 works and at 13 is refused (vanilla 12 kept); a fence knot takes the lead within 12. A Brachiosaurus adult and hatchling and a T. rex adult with 20 and 16: the holder behind a closed fence at 15 pulls → the body stays on its side, held; through an open gate → it follows. A file with 3 or 40 → fails, the built-in value used. A leashed herd leader still drags its herd (P8c).
- GameTest, cost: 100 tame juveniles with the gene and 5 owners for 2,400 ticks, at least one delivery per fetcher → ≤ 1 invitation check per juvenile per 100 ticks, ≤ 1 fetch check per animal and ≤ 1 board build per owner per 20 ticks, ≤ 1 path request per walker per 10 or 20 ticks inside the budget, ≤ 2 CARRIED_ITEM writes per fetched item; 0 new packet types. The same with 500 other players' item entities beside the owners, at 50 and 100 animals → item entities inspected per 20 ticks ≤ 5 × the items in the owners' boxes, the same at 50 and 100. Timing measured apart.

**Cost.** Keeper tag: one check per tame juvenile per 100 ticks; a game is one pair, distance checks per tick and ≤ 1 path per 10 ticks. Fetch: one candidate query per owner per 20 ticks, shared by all that owner's fetchers (≤ 16 kept; it inspects the item entities in the owner's box, not per animal); per fetcher one board read per 20 ticks; walkers are only those animals. Weak: one compare per gait choice. Lead: one species read per leash tick (vanilla already ticks it). Network: 2 entity-data writes per fetched item; D6 payloads on change; species sync grows by one number per species.

**Do not copy.**
- The mod's tag ring arms at 3.75 × a reach of half widths + 3.75 blocks (Play.java:187, 322-324), so a "catch" is several blocks apart: here a touch.
- The mod snaps every lead at 6 blocks (LeadComponent.java:19): here vanilla's 12 stays the start.
- The mod rolls up to three stacked impairments and lengthens them per collapse (IncapacitationComponent.java:25-26, 104-105, 131-158): here one no-sprint state that never stacks.

**Art needed.** None new. Keeper tag uses the Done run clips: T. rex `run`, Velociraptor Nublar `run`, Dilophosaurus `run`, Triceratops `Sprint `, Brachiosaurus `run`; the Velociraptor Sorna (`run` Needs export) and Gallimimus (`run` Needs conversion) do not invite until those rows are Done (BL F2.0: an act with a missing clip drops out). Fetch has no clip of its own and no art gate: every model with the gene fetches with the movement it plays today, the Done `move.walk` (T. rex, Velociraptor Nublar, Dilophosaurus, Triceratops, Brachiosaurus); the Sorna `walk` (Needs export) and the Gallimimus `move.walk` (Needs conversion) are pending rows, and those models walk as they do today. The carried item draws only where D21's D500 mouth points exist.

### D29. Dilophosaurus spit: holding fire, water, and spit on a hunt
Package: F2.6 (BL "Dilophosaurus spit", "Threat display", "Flee or stand"), F2.5 part B (the hunt approach of D4), F2.3 (splash draw). Serves or changes: the F2.6 spit lines (BL:5628-5635), D499, D505, D528, D4 (its Dilophosaurus row), D13 rule 1 (unchanged, read only), D7 (head-wound factor, unchanged), D10 (its blind term, N64 follow-up).
Decided (lead, 2026-12-09):
- N62: a Dilophosaurus holds its spit when its owner or a herd mate is in the line of fire: the clip ends with no blob and the 40-tick wait starts. Adds to the F2.6 spit.
- N63: a spit blob that hits water ends there, at the surface, with a splash. Adds to D499 (the wash rule acts on a player in water; this rule acts on the blob in flight).
- N64: a Dilophosaurus may open a hunt with a spit and then bite; it also spits at a player or a threat it warns or defends against. Settles "bite or spit" in D4's Dilophosaurus row (exact change in the final message).
- Pulls against F2.6 "The projectile ignores the shooter's species except the target" (BL:5632): herd mates are Dilophosaurus, so a blob already passes through them; N62 still holds the spit for them (no blob, wait starts), because the row says so. N62 covers the release only.
- N64 follow-up (lead, 2026-12-09, Q1): every hit target gets what BL:5631 lists: 4 damage × the D7 head factor, Blindness 600 ticks, a short Nausea, Poison when the shooter has the poison gene (FS F2.0). A Nublar animal hit by spit also has a D10 sight score of 0 while its spit Blindness lasts (600 ticks); it still hears and still gets herd alarms (part D). A vanilla mob gets the effects only: in vanilla 26.2 Blindness is read only by the camera and `Player.isMobilityRestricted` (`Camera.java:136`, `Player.java:1963`). The D499 switches and the D13 immunity stay player rules. Adds to the F2.6 spit and to D10's score (P22).
- N62 follow-up (lead, 2026-12-09, Q2, against the recommendation): a blob already in flight hits an owner who steps into its path like any player: damage and the F2.6 player effects (D499 switches, D13 rule 1). BL:5632 as written; the release check (part A) is unchanged. Pulls against BL:5593 "The owner is safe" (Taming): the owner stays safe from the animal's choices (it never targets the owner and holds the release, N62), not from a blob already in the air.
Still open: none.

**In game.** A tamed Dilophosaurus facing an intruder does not spit while its keeper or a herd mate stands in the arc: it plays its spit clip with no blob and spits again when the way is clear. A spit whose arc meets a pond ends in a splash on the water; a player fully under water cannot be hit, but a player whose head is above the surface is hit before the blob reaches the water. A lone Dilophosaurus on a hunt stops once, spits at its prey from up to 10 blocks, then runs in and bites; a pack spits only after the attack call. Against a player who stays after its warning or bluff, its first attack is a spit, even close up; a blinded target is bitten, not spat at again. A keeper who steps into a spit already in the air is hit like any player. A raptor or a Gallimimus hit by spit is blind for 600 ticks: it loses what it chased or fled as if that had slipped out of view, but it still hears and still runs with its herd's alarm. A zombie or a sheep hit by spit carries the effects and acts as before.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `spitReadyAt` | long game time: release or hold tick + 40 | saved on the animal (NBT `SpitReadyAt`); read on load, never counted down |
| `sightTarget`, `sightSince` | UUID; long game time, start of the current unbroken sight of that target | fields on the fight and hunt behaviours, not saved (a reload restarts the 20 ticks) |
| `spitOpenerUsed` | boolean, one per hunt | field on the hunt behaviour, cleared at hunt start (D4 step 1); not saved (a reload ends the hunt) |
| `firstAttackSpit` | boolean: the fight began at the end of a warning or a bluff (D177, D528) | field on the fight behaviour; cleared by the first release or hold, or when the target hurts the Dilophosaurus; not saved |
| spit clip phase, `clipTarget` | as F2.6 (one track, no animation packet per tick); the target at clip start | not saved: a reload during the clip fires nothing and sets no wait |
| blob `LaunchDamage` | float: 4 × the D7 head factor at release (D7 part, D13 rule 1) | NBT on the projectile |
| blob `SpitTarget` | UUID: the target at release, the one Dilophosaurus the blob may hit (BL:5632) | NBT on the projectile |
| `spitBlindUntil` (D10) | long game time: hit + 600, on a hit Nublar animal | NBT `SpitBlindUntil` on the animal (D10 State) |
| blob owner | the shooter, vanilla `Projectile` owner | vanilla save and add-entity packet; the damage source is `minecraft:spit` (blob, shooter) |
Nothing new is synced. The client moves and draws the blob with the same step; it never ends it or applies a hit: the server decides every hit and discard (vanilla remove packet). The splash is one server particle send per water end (vanilla `ServerLevel.sendParticles`).

**Update.**
```
Step model (one function, used by the prediction and by the blob): v0 = direction from the F2.6 release point to
   the target (x, z, y at one third of its height) with y raised by 0.2 × horizontal distance (BL:5630),
   normalised × 1.5; no random spread. Each tick: segment pos -> pos + v; then v = v × 0.99 − (0, 0.06, 0).
A. Hold fire (N62). Server event at tick 7 of `spit` (D505), before the projectile exists.
   0. Release check: the target is alive, is clipTarget, is still the attack target of the running FIGHT or HUNT,
      is not in the D27 call-off set, lies ≤ 10 blocks away, and is in sight now (vanilla hasLineOfSight).
      Fails -> treated as a hold (below).
   1. path = segments of the step model until the first of: a segment meets the target's box grown by 0.3 (vanilla's
      largest projectile margin); a solid-block hit; a water-surface hit (B rule); 10 segments. The last segment
      ends at that point, so nothing behind the target, a wall or the water counts.
   2. For each segment: one entity query on the segment's box grown by hold_margin; add the returned count to the
      level's hold budget for this tick. Each returned entity is mapped to its parent (a part -> its animal);
      each parent is tested once per attempt (set of ids). protected(p) when:
        p's UUID == the shooter's current owner, or
        p != shooter and herd(p) == herd(shooter), both not none. herd(x) = x's DinoGroup id (roaming tames of N7
        included); for a young without one, herdOf(x) of D20 part G; else none (none never equals none).
      The target is tested like any other body (N62: a protected target holds the spit).
      Bodies of a protected animal: every part box it has now (active near or far layout, current growth and size,
      F2.1), else its own box; a player: its box. A body grown by hold_margin is met when it contains the segment
      start or AABB.clip hits the segment.
   3. hold = any protected body met, or the level's hold budget for this tick is spent (never an unchecked shot).
   hold  -> no projectile; the clip plays to its end; spitReadyAt = now + 40. Counts as the spit for the hunt
            opener and for firstAttackSpit (C), and for D528's "the real attack follows".
   clear -> release with the step model; spitReadyAt = now + 40; blob LaunchDamage, SpitTarget.
B. Blob flight (N63). Projectile tick; the server alone decides:
   solid = level.clip(segment, COLLIDER, Fluid.NONE); any = level.clip(segment, COLLIDER, Fluid.WATER).
   water = any is not MISS and (solid is MISS or dist(any) < dist(solid) − 1e-4): a point on the actual fluid shape
          (flowing water is lower; a waterlogged block's water surface counts; its solid face is `solid`).
   entity = vanilla entity hit on the segment, cut at the nearer of solid and water (vanilla margin), skipping
          every Dilophosaurus except SpitTarget (BL:5632). The owner is not skipped (N62 follow-up).
   Nearest of entity, water, solid wins; MISS never counts; ties: entity, then water, then solid.
     entity -> F2.6 hit: damage LaunchDamage, source minecraft:spit (blob, shooter); the BL:5631 effects
               (any player, the owner included: D499 switches and D13 rule 1; a Nublar animal: part D); discard.
     water  -> end at the water point: no damage, no effect; one splash send; discard.
     solid  -> F2.6 block hit; discard.
   Born in water: the release point lies below the fluid surface of its cell (y < cell y + fluid height) -> it ends
          there at once: splash, no hit (spitReadyAt is already set).
   A player whose head is above water is hit before the surface and gets the hit; the D499 wash check then washes
          them, and D13 rule 1 sets immunity to 2 × the time blind (early end). A submerged player is never reached.
C. Spit choice (N64). FIGHT and HUNT. While either runs, each tick: target changed or vanilla
   getSensing().hasLineOfSight(target) false, or the Dilophosaurus is spit-blind (D10 blind) -> sightTarget =
   target, sightSince = now.
   legal = target ≤ 10 blocks, now − sightSince ≥ 20 (BL:5628), now ≥ spitReadyAt, target has no Blindness.
   HUNT (prey, a mob or an animal): the opener may start for a lone hunter once its approach starts; for a pack
          leader or member only after the D4 step 7 attack call; for an ambusher only after it leaves the D60
          ambush. On the first 20-tick step (phased by id) where it may start, legal holds, !spitOpenerUsed and the
          hunter is not yet in attack_reach: stop, face, play `spit`; spitOpenerUsed = true (also when A holds).
          Then the D4 approach goes on and ends in the bite. One opener per Dilophosaurus per hunt.
   FIGHT against a player (after the intimidate display, D177, D505, or a bluff, D528) or a non-player threat it
          stands against (F2.6 stand-or-retreat, a warned remembered attacker of D1 once the fight rules start a
          fight). First match wins:
     1. target has Blindness (any source, D13) -> approach and bite (BL:5633); no spit.
     2. firstAttackSpit -> spit as soon as legal, at any distance; until then face and close as F2.6, no bite.
     3. in attack_reach -> bite (F2.6 melee).
     4. legal -> spit; else approach as F2.6. The 40-tick wait is the only limit (N61).
D. A hit Nublar animal (N64 follow-up). At the entity hit: spitBlindUntil = now + 600 beside the Blindness 600
   (a second hit renews both). While D10 blind(o), every sight read of the animal fails: visual() and sees()
   (score 0: no detection roll, no D1 sighting or witness), the visible-entity list its own sensor writes (empty:
   no prey pick, no flee-list sighting), D3's hunt sight event (Update 0) and part C's sight count. Hearing, the
   N3 glance, P11 and the herd alarm (D63, D2) run as usual. A target it already had follows the existing
   lost-sight rules, nothing new:
     lone hunter: D3 Update 4 (P10): predict where the prey was heading, then search the last seen spot; no
       sight event gives the D389 watchdog progress, so the watchdog ends the hunt.
     pack leader: D3 Update 3: search the last seen spot; an empty search ends the pack hunt (D55). A pack
       member that alone is blind ends nothing (D3).
     fighter (FIGHT): walks to the last seen spot and searches there (BL:5585, BL:5693).
     fleeing (AVOID): AVOID_TARGET runs to its 100 to 200-tick expiry (BL:5586) with no sighting to renew it;
       a herd alarm still renews the flight (D2: flight end 200 ticks after the last alarm refresh).
   D3's empty look at a spot is a block ray to a point, not a sight of an animal: it runs, so a search can end.
   A vanilla mob gets no spitBlindUntil and no change.
```
- A spit uses vanilla damage type `minecraft:spit` (the llama spit's type; F2.6 names none). It is not in the D30 shot group, so its wound mark is D485's "any other hit" (D30 part B).
- A hold sends nothing extra: the clip was started by the F2.6 server trigger and plays out.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| hold_margin | 0.5 | blocks around each protected body | A keeper half a block off the arc still holds the spit | Nublar's own (the recommendation put to the lead). FAUNA holds fire when a liked creature's centre lies within the attack's path radius + half its width of the eye-to-aim line (`Engage.java:153-170`, `toLine` 175-180) |
| Gravity, drag | 0.06, 0.99 | blocks/tick², factor per tick | The arc; at 10 blocks and equal height it peaks 0.85 blocks above the straight line (computed with this step) | vanilla llama spit (`LlamaSpit.getDefaultGravity`, `getAirDrag`), whose 1.5 speed and 0.2 aim rise F2.6 already uses (`Llama.java:340-348`) |
| Spread | 0 | | Every spit flies the predicted arc | Nublar's own: F2.6 names none; the llama uses 10 (`Llama.java:347`) |
| Predicted steps | ≤ 10 | segments of 1.5 blocks | Covers the 10-block range | F2.6 speed (D505) |
| Hold budget | 4,096 | candidates per level per tick | Only a crowd far beyond 100 animals turns spits into holds | Nublar's own |
| Wait after a hold | 40 | ticks | Same as after a release | N62, BL:5633 |
| Opener per hunt | 1 | spit | One spit, then the bite | N64 |
| Animal blind time | 600 | ticks | A hit Nublar animal sees nothing for 30 seconds | BL:5631 (Blindness 600); N64 follow-up |
| Spit range, sight | 10, 20 | blocks, ticks in a row | unchanged | BL:5628 |

**Data and config keys.** Server TOML: `ai.spit.hold_margin_blocks` (double 0..2, 0.5, clamp; 0 still holds for a body the path touches); `ai.spit.hold_checks_per_tick` (int 256..65,536, 4,096, clamp). No species key: the spit is the Dilophosaurus' own F2.6 attack.

**Tests.**
- Unit `SpitPathTest`: for targets at 4, 7 and 10 blocks, level and 3 blocks above and below, the predicted points equal, tick by tick, those of an independently launched test blob with the same release point and velocity within 0.001 blocks (the test logs the largest deviation); at 10 blocks level the arc peaks 0.85 ± 0.02 above the line. The path stops at the target box, at a wall in front of the target and at a water surface; every query box is at most 2.5 blocks a side at the default margin.
- Unit `SpitHoldGeometryTest`: a body that holds the release point holds; bodies 0.45 and 0.55 blocks off a segment (margin 0.5) hold and do not; a body behind the target or behind a wall does not.
- GameTest, hold (N62): a tamed Dilophosaurus and a zombie target 8 blocks away; the owner 0.4 blocks off the arc -> no projectile, the clip ends, spitReadyAt = tick 7 + 40; at 0.6 blocks -> one projectile. A herd mate standing across the arc with only its tail part in it and its parent box clear -> hold. A protected target (a herd mate set as the target) -> hold. A groupless young whose saved parent is in the shooter's group -> hold. Two groupless wild Dilophosaurus, one the shooter -> it spits. A wild Dilophosaurus of another group, or another player (not the owner), in the line -> it spits and that body is hit.
- GameTest, in flight (N62 follow-up): the owner steps into the arc 2 ticks after the release -> the owner's hurt event amount is 4, Blindness 600 by D13 rule 1, Nausea by its D499 switch, the blob is discarded and the target behind is not hit; the same with the owner immune (D13) -> damage, no Blindness. A tracking client never loses the blob before the server discards it.
- GameTest, damage: a shooter with a head wound at release (factor 0.6) healed before impact -> the hurt event amount is 2.4; the shooter's target changed in flight -> the blob still hits SpitTarget only among Dilophosaurus.
- GameTest, water (N63): target beyond a 4-block pond, the arc dipping into it -> the blob ends at the surface (y within 0.1 of the water top), no damage, one splash send, target's D13 state unchanged; pond drained -> the target is hit. Open air to the target -> hit, no splash; a dry wall -> ends at the face, no splash. Flowing water at the edge -> ends at its own lower surface. A waterlogged stair -> ends at its water surface where that comes first, else on its solid face with no splash. A mob standing in shallow water with its box above the surface on the arc -> hit; a swimmer fully under water 6 blocks away -> never hit. A player standing chest-deep -> loses health (hurt amount 4), then is washed at the next wash check; the D13 window after it is 2 × the time blind. A Dilophosaurus with its mouth under water -> the blob ends at once, no hit, spitReadyAt set.
- GameTest, release check: the target killed at clip tick 5, moved behind a wall at tick 5, called off (D27) at tick 4, or replaced by another target at tick 3 -> no blob, spitReadyAt set. A one-tick break of sight 5 ticks before a legal step -> no spit on that step.
- GameTest, hunt (N64): a lone Dilophosaurus hunting a sheep 14 blocks away in the open -> exactly one spit when ≤ 10 blocks with 20 ticks of sight, then it runs and bites; spit count for the hunt = 1. A pack of three in slots with the sheep fully visible -> no spit before the call, then at most one spit each. An ambusher -> no spit while it waits. spitReadyAt in the future until attack_reach -> no spit, it bites. A herd mate on the arc at the legal moment -> a hold, no second try, then the bite. A blind sheep -> no spit, a bite.
- GameTest, fight: a player who stays after the intimidate display, standing inside attack_reach -> the first attack is a spit, then bites; the same after a bluff. A potion-blind player at 7 blocks -> it closes and bites, no spit. An immune sighted player at 7 blocks -> spat at (damage, no blindness). A Velociraptor attacking the Dilophosaurus at 7 blocks is spat at, at 1 block bitten; the hurt event amount is 4, its health falls by vanilla's armour result for 4 damage at armour 4 (`velociraptor.json` defense 4), it has Blindness 600 and Nausea, Poison only with the shooter's poison gene, and `spitBlindUntil` = hit + 600. A hit sheep gets the same effects and goes on wandering; a hit zombie keeps its target and walks on to it.
- GameTest, blind (N64 follow-up), each animal hit by a test-launched blob with a Dilophosaurus shooter: a lone Velociraptor hunting a running pig 10 blocks ahead -> its next D3 sight event fails, LOST_TARGET is set (PREDICT), it picks no other prey and makes no D1 sighting until hit + 600, and a pig in view at hit + 600 is a sight event again. A raptor pack leader -> it searches the last seen spot, the search ends empty and every member's target is cleared within 1 tick of that (D55). A lone fleeing Gallimimus with the raptor in plain view -> AVOID ends within 200 ticks of the hit; in a herd whose alarm is renewed every 100 ticks it keeps fleeing with the herd. A spit-blind Dilophosaurus with a target at 7 blocks -> no spit before hit + 600 + 20.
- GameTest, reload: with clear sight and a still target, observe a release at t (one blob). Save at t + 10 and load -> no clip before t + 40; the first legal step after it starts exactly one clip, which releases exactly one blob. Start a clip, save at clip tick 3, load -> no blob from the old clip; the next clip releases one.
- GameTest, cost: 50, then 100 Dilophosaurus of one herd in a 16 × 16 area spit at zombies level, at 45° and down a 6-block cliff for 1,200 ticks: holds > 0, releases > 0, impacts > 0; queries per attempt ≤ 10; per-tick candidates never above the budget; the largest candidate count per query is recorded for 50 and 100 and does not double.

**Cost.** Per spit attempt: ≤ 10 entity queries, each on a box ≤ 2.5 blocks a side at the default margin (1.5-block segment + 2 × 0.5); its result holds only what fits in that box, and the per-level budget caps the total each tick (a saturated crowd gets holds, never unchecked shots). Per tick, only while a Dilophosaurus fights or hunts: one cached vanilla sight ray. Per blob tick: one extra fluid clip on top of F2.6's block and entity tests. Per hunt: one boolean. Per hit Nublar animal: one saved long; its blind sight reads skip the ray (D10). Nothing per idle animal; no roster walk.

**Do not copy.**
- FAUNA tests one straight eye-to-aim line against each candidate's centre, within the attack's path radius + half its width, and within the blast radius + half its width of the aim point (`Engage.java:153-170`): Nublar steps the blob's real arc and tests the real bodies and parts.
- FAUNA ends a projectile when it is already inside water, or when its block hit lies in a water cell (`ExtinguishEffect.java:18-22`): Nublar clips each step at the actual water surface.
- FAUNA holds fire for any other creature it sees now whose goodwill to it is greater than its anger at the target (`Engage.java:163`): Nublar holds for the owner and herd mates only (N62), seen or not.

**Art needed.** None new; the existing rows and what plays until they are Done:
- `spit` clip: Done (Art:778, Dilophosaurus "Attack 2 (spit)").
- Threat display (intimidate): Needs conversion (Art:767); there is no `intimidate` clip in the animation file. This design reads only the F2.6 warning state on the server (its end, the bluff), never the clip; how the warning looks until the conversion is F2.6's.
- Spit projectile blob: Missing (Art:820, agent-made, D504); until Done the blob draws with vanilla's llama spit renderer. Spit particle: Ready to import (Art:822). Splash on hit: Missing (Art:821, D504); until Done the server sends vanilla `minecraft:splash` particles at the end point.
- "Spit launch and spit hit" sounds: Missing (Art:798): no spit sound plays until they are Done.
- Tests count projectile entities and hits on the server, so release and hold are observed without any of this art.

### D30. Body and wounds: berry bushes, wound kinds, variant size and movement
Package: F2.1 (part A: sweet berry bush; part C: variant overrides with M0.B00's species codec), F2.3 with F2.1 part B (part B: wound kinds), F2.2 (variants). Serves or changes: vanilla hazard damage for every species (part A); D485's kind rule, D17 rule 3 (part B); F2.2 `look.variants` (cosmetic until now), D14's size ratio, D16's turn rate key, D292 (walk, run and switch speeds, now also per variant), D411 (the blend reads the variant's switch speed), D436 (a broken override falls back inside its own file) (part C). Reads D7 (unchanged), D19 (unchanged).
Decided (lead, 2026-12-09):
- N65 (part A): no dinosaur of any species or age takes damage from sweet berry bushes. No fire or lava immunity. Changes "every species takes vanilla hazard damage". The lead's words: "all of them can ignore berry bushes"; confirmed on 2026-12-09: no dinosaur of any species or age.
- N66 (part B): the kind of wound mark follows its cause in three groups a data pack can extend: a shot leaves a puncture or a stuck arrow, a strike a bite or scratch, a spike a scratch. Adds to D485 (its kind rule) and N36 (D17 rule 3). D485 gives a blunt attack (ram, tail, stomp, fist) a bruise; these are strikes, so by N66 they leave a scratch (small for a weak hit). Keeping D485's bruise for them would be an amendment to N66, the lead's to make. A fall is in no group and keeps D485's bruise rule.
- N67 (part C): a skin variant may override size and movement values only, each checked; a broken override falls back to the species values. Changes F2.2 (variants were cosmetic) and D436 for an override (part C).
Still open: none.

#### A. Sweet berry bushes (N65)
**In game.** A herd walks through a berry patch and nobody gets hurt, hatchlings included. The bush still slows them as it slows any animal. Cactus, fire and lava still hurt every dinosaur; the Heat Resistance gene still only reduces fire and lava damage by its percent (BL:1606).
```
Dinosaur.isInvulnerableTo(ServerLevel level, DamageSource source):     // vanilla hook LivingEntity.isInvulnerableTo
  return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(level, source)
```
- Vanilla 26.2 (`SweetBerryBushBlock.entityInside`, sources jar :82-91): every living entity but a fox or a bee is slowed by `makeStuckInBlock(0.8, 0.75, 0.8)`; a bush of age 1 to 3 deals 1 damage of type `minecraft:sweet_berry_bush` when the entity moved ≥ 0.003 blocks on x or z (`HURT_SPEED_THRESHOLD`, :36). The slowing stays: the row names damage only. `LivingEntity.hurtServer` returns at its `isInvulnerableTo` check (sources jar :1177; the method :3977), so no hurt sound, no knockback, no D7 strain, no wound (part B), no D19 place, no D1 harm event. The path type stays vanilla's `DAMAGING` for bushes and cactus (`WalkNodeEvaluator.getPathTypeFromState`, sources jar :505, the bush and cactus branch :520): the bush still slows, so routing round it stays right. (Sources jar = `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar`; a decompiled copy numbers these lines 3985 and 514.)
- A hard-coded vanilla key, not a tag: a tag could let a pack add fire or lava, which the row rules out. Nothing saved, nothing synced.
- Tests: GameTest, parameterized over all six species at growth 0, 0.25, 0.5, 0.75 and 1.0: each animal is walked (navigation, not teleport) through a row of age-3 bushes for 100 ticks: health unchanged, no hurt event, no wound record, no D19 place; its horizontal speed inside the bush is ≤ 0.8 × its speed on grass (slow checked apart from damage). Controls in the same run: a moving vanilla pig on the same path loses health (the test can fail); an age-0 bush hurts neither; each animal on cactus, in fire and in lava for 40 ticks loses health. Cost: one key compare per damage event.

#### B. Wound kinds by cause (N66)
**In game.** An arrow in a Triceratops flank stays there (D17); a trident or a Piercing arrow leaves a small round puncture. A raptor bite leaves tooth marks, a claw, a ram or a zombie's blow a scratch, a cactus a scratch. A fall still bruises the lowest leg, with several bruises after a hard fall.
```
Damage-type tags (data, extendable; "replace": false):
  projectnublar:wound/shot   = minecraft:arrow, minecraft:trident, minecraft:mob_projectile
  projectnublar:wound/spike  = minecraft:cactus, minecraft:sweet_berry_bush
  projectnublar:wound/strike = minecraft:player_attack, minecraft:mob_attack, minecraft:mob_attack_no_aggro,
                               minecraft:sting, minecraft:mace_smash, minecraft:spear
One event: resolve runs once per accepted damage on the parent (after vanilla's invulnerability check and armour,
  health lost > 0). The same call stores the D485 record, runs D17 rule 3 and gives D7 its DAMAGE event, so a hit
  forwarded from a part (BL:3695-3697) is counted once. Contact: a hit that came through a part carries that part's
  section and hit point (D485); environmental damage reaches the parent with no part: the source position when the
  source has one, on the nearest part box (ties: lowest section index); else the lowest leg, as D485's fall.
  A rejected hit (berry bush, part A) never reaches resolve.
WoundKinds.resolve(source, attack, hit) -> kind or NONE. strong = health lost ≥ 10 % of maximum health (D485).
  Groups in order, first match: shot, then spike, then strike (a type in two groups takes the first).
  in shot   -> D17 rule 3 takes the arrow (AbstractArrow, not a trident, pierce 0, arrow_max > 0, the animal not
               dying after the hit) ? NONE
               (the stuck arrow is the mark; no wound record) : PUNCTURE
  in spike  -> SCRATCH
  in strike -> by the D485 attack kind, read after group membership: jaw -> BITE; every other strike (claw,
               blade, blunt ram, tail, stomp, fist, mace, and a strike with no attack kind: a vanilla mob's melee,
               a type a pack added) -> strong ? SCRATCH : SMALL_SCRATCH
  none      -> D485 unchanged: a fall -> strong ? BRUISES : BRUISE, on the lowest leg; any other hit -> SMALL_SCRATCH
```
- Size, place, spread, count (8, oldest out), healing and the client draw stay D485's. PUNCTURE has D485's arrow size (0.15 block, "any other attacker or hit uses the arrow size"); a spike has no attacker, so its scratch uses the arrow size too. PUNCTURE heals like a bruise and leaves no scar: D485 scars only a bite or a scratch.
- The record's kind byte gains PUNCTURE (D485 stores kind in the wound record; saved and sent as today, one small packet per new wound). A save written before PUNCTURE existed decodes as today (no new field).
- The Dilophosaurus spit is `minecraft:spit` (D29), in no group: its mark is D485's small scratch.
- A pack extends a group by a tag file with "replace": false; an id from another mod is written `{"id": ..., "required": false}`. A bad required id fails that tag only (vanilla `TagLoader` logs it); that group is then empty and its types fall through to the next rule, the other groups work.
- Tests: Unit `WoundKindsTest` (tags injected): arrow with D17 able -> NONE; the same arrow killing the animal -> PUNCTURE; arrow with pierce 1 -> PUNCTURE; arrow with `arrow_max` 0 -> PUNCTURE; trident -> PUNCTURE; cactus -> SCRATCH; raptor jaw -> BITE; raptor claw at 9.9 % of max health -> SMALL_SCRATCH and at 10 % -> SCRATCH; Triceratops ram strong -> SCRATCH; a `mob_attack` with no attack kind at 5 % and 15 % -> SMALL_SCRATCH and SCRATCH; fall at 9.9 % -> BRUISE and at 10 % -> BRUISES; magic -> SMALL_SCRATCH; a type in both shot and strike -> PUNCTURE. GameTest: a test pack adds `minecraft:wind_charge` to the shot group and `minecraft:falling_anvil` to the strike group; after `/reload` a wind charge hit on a Gallimimus gives a PUNCTURE record and an anvil hit (no attack kind) a SCRATCH or SMALL_SCRATCH by its strength; without the pack, SMALL_SCRATCH for both. GameTest: a zombie's melee on a Gallimimus -> one scratch record by strength. GameTest, one event: a raptor bite that lands on a Triceratops' neck part -> exactly one wound record and one D7 strain add; a Triceratops walked into cactus -> one SCRATCH record on its lowest leg per hit; a fall from 6 blocks -> one record on the lowest leg; a berry bush contact -> no record and no strain. GameTest: 3 arrows into a Triceratops -> 3 stuck arrows and 0 wound records; a trident -> 1 PUNCTURE record and 0 stuck arrows; save and reload keep the PUNCTURE. Cost: up to 3 tag lookups per damage event.

#### C. Size and movement per skin variant (N67)
**In game.** A data pack can make its desert Gallimimus a little taller and quicker than the plain one; everything that reads size (hitbox, hit parts, mass and knockback, step height, the jump, standing on its back) follows. A typo in a variant's numbers leaves that variant at the species values and logs the mistake; the species still loads.
```
Species file (M0.B00, SpeciesReloadListener): before the species decode, each look.variants entry's optional
  "overrides" block is detached from the JSON, and `look.variants[].overrides` is a known key to the unknown-key
  check (`SpeciesValidation.unknownKeys`, today it fails the whole file, `SpeciesReloadListener.java:270-281`).
  The base file is decoded and validated as today; a broken base still takes D436's built-in file.
  Then each detached block is parsed alone, with only these keys (each the species key's own type and range):
    growth:   base_height_blocks, height_range_min, height_range_max
    stats:    speed
    movement: walk_speed, run_speed, walk_to_run_switch_speed, turn_rate_deg_per_tick (D16)
    body:     acceleration_ticks, wade_share, waterline (D14 class values)
  "_" notes skipped. Merged profile = species values, each replaced by its override, then every cross rule of the
  species file (height_range_min ≤ height_range_max, D16 and D14 ranges) checked on the merged profile.
  Not an object, any unknown key, wrong type, out-of-range value or failed cross rule -> the override is broken:
  this variant keeps id, biome_group and texture_set and resolves to the species values of the same file; one
  error names the file, the variant id and the key path. The base record and the sibling variants load
  (D436 exception: an override never sends the file to the built-in fallback).
  Result: SpeciesData.variants[i].profile = a resolved VariantProfile, or the species' own profile. Published
  with the species record in one assignment (D14 part B), so no animal mixes old and new values.
Animal (server): profile(animal) = the profile of its skin set (F2.2 `SkinVariant`, from the genome); a skin
  set that no longer exists in the data (a retired variant) -> the species profile.
  Every reader of an overridable value reads profile(animal), never the species record directly; size and the
    body values only through D14's `BodyMass.heightBlocks`, `sizeRatio` and `profile`.
  Size: the hatch height draw (F1.5 "Size with the gender weights") draws from the variant's base and range and
    saves one number, `SizeRollFactor` = drawn height ÷ the base it was drawn from (DinoData, saved with the
    rolled variation, BL:1577). adultHeight = profile base × SizeRollFactor × size edits, clamped last to the
    profile's range (no range in profile or species: no clamp). It is re-resolved, never re-rolled, on growth,
    a skin change, a reload and load. Legacy: an animal saved before the factor -> factor = its saved rolled
    height ÷ the species base, else 1.0; written once on load.
    D14 sizeRatio = adultHeight × growth share ÷ the species' own base_height_blocks (never the variant's), so
    the variant's size goes into render, hitbox and hit parts (F2.1's render and box scale) and into mass, step
    height, D16's jump rise and D17's stand line (D14's `BodyMass.sizeRatio`, never the raw `scale` attribute).
  Model: an override never changes the model. A skin change that selects another model (Velociraptor Sorna,
    BL:3959) is F2.2's: the recompute then reads that model's baked F2.1 part tables, sockets and bounds; no bake
    at runtime.
  Recompute: on the D14 growth-step path, on a genome change (skin change included) and when the species reload
    generation differs (≤ 8 ticks after a /reload), as for a species value. One recompute refreshes the box,
    the part boxes, the render scale and the movement values together.
Client: the join projection (BL:562, `SpeciesProjection`, "variants join the projection when F2.2 fills them")
  carries per variant id its resolved base_height_blocks and walk_speed, run_speed, walk_to_run_switch_speed;
  sent at join and after a /reload, as today's species payload. The animal's skin set and genome already reach the
  client. `Dinosaur.scaleFactor()` multiplies by the variant factor (profile base ÷ species base) on both sides,
  so culling (`DinosaurRenderer.getBoundingBoxForCulling`), the legacy manual scale (`scaleModelForRender`) and
  the part render scale (D17) agree; the scale is applied once: by the `scale` attribute with SCALE_MODE on, by
  hand with it off (`Dinosaur.java:524-529`, `DinosaurRenderer.java:152-159`). The D411 blend reads the variant's
  switch speed from the projection.
```
- Not overridable: health, damage, needs, behaviour, `body.weight_class`, `adult_mass_kg` (mass follows size through the cube, D14), `movement.two_block_jump` (a capability gated by entity type, D16). A key outside the list makes the override broken, so it cannot be used to change other stats.
- Sync: no new packet per animal; the projection grows by 4 floats per variant (join and reload only). Movement itself is server motion.
- Bred young take the skin set from one parent (F2.5) (Velociraptor: base set, crest and quills each from a random parent, D249), and with it that set's profile. A named variant (D32) sets no size or movement itself; its skin set's profile applies.
- Tests: Unit `VariantOverrideCodecTest`: a Tyrannosaurus variant with `base_height_blocks` 4.4 and `run_speed` 9.5 resolves to those and the species values elsewhere; `stats.speed` 0.05 and 2.0 accepted, 0.049 broken; `max_health` in overrides broken; `height_range_min` 6.5 (above the bundled maximum 6.0) broken; `height_range_min` 5.5 with `height_range_max` 5.0 broken; "overrides" as a string, and `run_speed` as a string, broken; a broken variant keeps its texture_set, logs one line with file, id and key, its sibling variants keep their overrides, and the species record is the pack file's own, not the built-in; a file whose base is broken still takes the built-in file (D436). GameTest (genes neutral, no clone variation, gender weight 1, SizeRollFactor pinned at 1.0): an adult of that variant has sizeRatio 1.1, mass 3,820 × 1.331 = 5,084 kg (± 1) with SCALE_MODE on and off, knockback resistance 1.0, and its torso part box is 1.1 × as wide as a plain adult's (± 0.01); an arrow aimed at its head part hits that part. A hatchling of the variant is 0.08 × 4.4 blocks tall. Size: an animal with SizeRollFactor 1.05 -> 4.62 blocks; the variant base changed to 4.0 by /reload -> 4.2 blocks and the factor unchanged; the range narrowed to 4.0..4.1 -> 4.1; the variant retired -> 4.0 × 1.05 = 4.2 (species base 4.0); five reloads -> the same height each time; a legacy save with rolled height 4.2 and no factor -> factor 1.05. A `/reload` that changes the variant's `run_speed` changes the animal's run speed within 8 ticks; a reload that breaks it returns the species value within 8 ticks, and the server counts a recompute only when a value changed (0 for an unchanged variant). A Velociraptor whose skin set changes from a Nublar set to the Sorna set: after the recompute an arrow at its head hits the head part at the Sorna model's place. Client GameTest, SCALE_MODE on and off, also after a rejoin: the variant adult renders 1.1 × as tall as a plain adult (render-state scale), its culling box 1.1 × as tall, and its blend switches at the variant's switch speed. A young bred from a variant parent with that parent's skin set has the variant's profile; with the other parent's set, the species values. GameTest, cost: 100 animals of one variant after `/reload`: ≤ 100 recomputes in 8 ticks, then 0 over 200 ticks; one resolve per variant per reload.

**Data and config keys.** Species `look.variants[].overrides` (optional object, keys and rules above). Damage-type tags `projectnublar:wound/shot`, `/spike`, `/strike` (contents above). Saved: `SizeRollFactor` in DinoData (float > 0; a non-finite or ≤ 0 value loads as the legacy conversion). No TOML key.

**Cost.** Part A: one compare per damage event. Part B: ≤ 3 tag lookups per damage event that stores a wound. Part C: one resolve per variant per reload; 4 floats per variant in the join and reload payload; per animal the existing recompute path (D14: one cube and one log10 per growth step or reload), one profile lookup by skin index. Nothing per tick; nothing grows with the herd.

**Do not copy.**
- FAUNA merges a variant lazily on first use and lets it override whole identity and body blocks (`VariantGameplay.java:23-46`): Nublar resolves at load, allows size and movement keys only, and logs a broken override at load, not when the first animal appears.
- FAUNA lists its spike group as cactus and sweet berry bush and makes no species immune by default (`tags/damage_type/spikes.json`): Nublar keeps the group for wounds and makes every dinosaur ignore bush damage (N65).

**Art needed.** "Wound decal: puncture", a small round hole for a shot that leaves no stuck arrow: a new Art list row, agent-made (D330) from the asset-repo damage tiles like the other wound decals. Until it exists the client draws a PUNCTURE with the small-scratch tile (D485's mark for "an arrow, a trident or any other hit" today), so the rule works without it. The other wound decals (bite, bruise, bruises, scratch, small scratch) and scar decals stay on the Art list as Missing; no wound art is Done today, so every mark is a stored record that draws when its tile exists (D485). No new clip or sound.

### D31. Colour rules: linked layers, colour families, lightness and hidden colours
Package: F1.5 (lab hatch colour roll, Edit tab, `DinoData`), F2.2 (layers, the bake's colour step), F2.5 (heredity at laying). Builds on D13 rule 2 (P16): its keys `colors.family_chance` (0.5) and `colors.family_hue_span` (30°), its order (resolve morph, outline offset and edits first; donor shifts once) and its limit (lab clones' unset layers only). Serves or changes: P16, BL F1.5:1629-1639 (palette roll, neon guard), F2.2 "Layers and colours" (BL:3905, 3924), F2.5 "Choice traits" (BL:5331, "colour layers ... each come from one parent"), D428 (number genes, unchanged), D179 (morph, unchanged).
Decided (lead, 2026-12-09):
- N68: species data may link two marking layers so their colours are related; they never get the same colour, and any two layers of an animal must stay clearly different. Set on none of the six species. The lead: "they should never be an exact match, there needs to be enough differentiation between any layer". Changes F2.2 (each layer alone).
- N69: a species file may sort its colour layers into any number of families, each with its own lead layer and at least two layers; only a new lab clone's unset layers follow a family; a species that names none behaves as P16 says. Extends P16 (one body family).
- N70: a matching colour also lies within one lightness step of the layer it follows. Extends P16 (hue only).
- N71: an animal can carry a hidden second colour on colour layers only, which can show in its young; the Sequencer shows it; colours never blend. Changes F2.5 (each layer from one parent).
- Pull, N68 against N70 and P16: a follower must be close (hue ± span, one lightness step) yet clearly different. Resolved by numbers (Rules 1, 2; sampled evidence below) and by a deterministic solver that never commits a colour that breaks Rule 1 or a link (Update A, E). A family member that cannot fit leaves the family for that clone (the family is a chance, P16); a link and the difference rule never yield.
- Pull, N68 against F2.5 and N71: inherited layers can come out too close. Resolved at laying (Update C) from the parents' own alleles; the case where none fits is settled by the N71 follow-up below.
- N68 and D179: "clearly different" is measured on the tint as drawn (Rule 1), so it covers a morph animal too; F2.2's morph tint must leave the six species room (test below). Row default; D179 unchanged.
- N71 follow-up (lead, 2026-12-09, Q1): of a young's two inherited colours on a layer, the one from the more common palette shows and the rarer one hides (dominance rank, Rule 9); equal rank is one 50/50 draw at laying.
- N71 follow-up (lead, 2026-12-09, Q2): on a layer that would clash (Rule 1), the young shows its other inherited colour; a fresh palette roll, a colour neither parent carries, comes only when no pick of the parents' colours fits (Update C).
Still open: none.

**In game.** A clone's stripes sit near its body colour in hue and brightness but never melt into it; any two of its colours are told apart at a glance on the animal as drawn. A pack can make face and leg markings always match in tone. Two brown parents can hatch a young with a grey belly that neither shows, because one of them carried it; the Sequencer shows each layer's hidden colour beside the visible one. Colours never mix into a blend.

**Rules.**
1. "Clearly different" (N68): ΔE00 (CIEDE2000, Sharma 2005; sRGB D65 to CIELAB) between the two layers' drawn tints is at least `colors.min_difference` (5.0). Drawn tint = `LayerTint.drawn(data, slot)`, F2.2's one function that the bake also calls: the saved RGB, then F1.5's per-layer saturation and tint strength, then the D179 morph tint, then the bake's lift of each channel by 255 ÷ 195 with a clamp at 255 (BL:3924). Opacity changes how much of a layer covers the ones below, not its tint; the check compares tints. Example: #FFC3C3 and #C3FFC3 are ΔE00 43.4 apart as saved and both draw #FFFFFF (ΔE00 0): refused.
2. "One lightness step" (N70): `colors.lightness_step` = 4 HSL lightness points (L = (max + min) ÷ 2 of the saved RGB, in %), one third of the 12-point band 26 to 38 of every rolled colour (BL:1639). A follower's L is within ± 4 of its lead's L.
3. Match (P16 + N69 + N70): a follower's colour lies in its lead's hue ± the family's span (circular) AND within one lightness step AND passes Rule 1 against every other active layer.
4. Colour layers: the named layers of F1.5's palette data, each mapped to one colour slot 0..7 of `DinoData.layerColors`. Active layers of an animal = the slots that its gender's and skin set's drawn layers use (F2.2 layer list; male-only slots on males only). Draw layers that share one slot (today's Dilophosaurus `pattern`, `red`, `whiteoutline` on slot 3, `CommonClientClass.java:76-82`) are one colour layer and are not compared; an artist who wants them apart gives them their own slots. Fixed layers (claws, teeth, nostrils, eyes, mouth) are not colour layers. Rule 1 holds for every pair of active layers (≤ 28 pairs).
5. Families (N69): `look.colour_families`. None listed → one implicit family: lead = the layer named `body` (D13; F1.5's palette data names which slot is `body` for the six species), members = every other colour layer that is no link follower and no outline layer; a species without `body` has no family (D13 skips). Each family may set its own `chance` and `hue_span`; absent → D13's two keys (a data-format default; the six species set none).
6. Links (N68): `look.colour_links` pairs (lead, follower). The follower always matches its lead by Rule 3 (no chance), is inherited with its lead as one unit, and moves with it on an edit. Shipped species list none. An outline layer (BL:1638, an HSL offset from its source) is a link with a fixed offset: its colour is always source ⊕ offset.
7. Hidden colour (N71): each colour layer holds a shown colour and a hidden colour or NONE (the shown colour carried twice). Only shown colours draw and only they are checked by Rule 1. For a link, the two shown colours are one parental copy and the two hidden colours the other (phase = slot).
8. Saved animals are never re-checked or changed on load, reload or growth: an old animal keeps any pair that is too close. Every colour that is produced (a clone roll, a laying, an edit) passes Rule 1 and its link against the layers it will sit beside, and a new clone never copies a too-close pair from an old drive (Update A0).
9. Dominance rank (N71 follow-up): rank(c, layer) = the weight of the heaviest palette of that layer whose hue, saturation and lightness ranges hold c (saved HSL), 0 if none (an edited colour outside every palette is rarest). Of two copies the higher rank shows; equal ranks: one 50/50 draw at laying.

**Evidence (sampled, not a proof).** Computed on drawn tints, 8-bit HSL to RGB, no slider or morph change: 432 leads (hue every 10°, S 20, 27.5, 35, L 26, 30, 34, 38); followers on hue ± 30° every 5°, S 20 to 35 every 5, L ± 4 every 1 inside 26 to 38. The roll box never clamps (highest channel 131, drawn 171). The guarantee is the solver of Update A and E, not this table.
| Check | Result |
| --- | --- |
| Best follower ΔE00 per lead, the worst lead | 8.6 (hue 290°, S 27.5, L 26) |
| Share of a lead's window ≥ 5 | worst 50 % (hue 300°, S 27.5, L 26), mean 78 %; 16 draws all miss at the worst lead with chance 0.5^16 ≈ 1.5 × 10⁻⁵ |
| Leads with no follower at ΔE00 8 and 10 | 0 and 7: 10 is too strict for N70 |
| One step of lightness alone (same hue and S) | 3.6 to 6.8: a lightness-only follower is often refused |
| Followers that fit around one lead, pairwise ≥ 5 (greedy; leads hue every 20°, S 20 and 35, L 26, 32, 38) | worst 8 (hue 120°, S 35, L 26), median 16 |
| Roll-box points pairwise ≥ 11 (greedy on the scan grid of Update A) | 29 |
| Saved values instead of drawn tints | worst best follower 7.0, worst share 34 %, 2 and 39 leads empty at 8 and 10 |

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| `layerColors` | 8 ARGB ints (F1.5; alpha 0 = unset, 0xFF = set) | `DinoData`, saved, in `copy`, `equals` and `hashCode` (so two eggs of different colours never stack), in the entity accessor and the item component (F1.5) |
| `HiddenColours` | 8 slots, each 24-bit RGB or absent (presence by slot, no sentinel: opaque white is a colour) | never in `DinoData` and never in its codecs. Entity: a `Dinosaur` field saved under `hidden_colours`, not in any entity data accessor. Item (egg, embryo syringe, sample, drive): component `projectnublar:hidden_colours`, absent when all NONE. Sequencer: its block entity save, not in its block update tag. Codec: list of `{slot 0..7, rgb 0..0xFFFFFF}`; absent key → all NONE; a bad or duplicate slot is dropped with one log line |
| `SequencerEditView` | see Update D | sent to the Sequencer menu's viewer only |
| tie draw of Rule 9 | drawn and spent at laying | not stored |
| families, links, outlines, scan grids | species data resolved to slots at load; candidate grids converted to Lab once per reload | `SpeciesData` (server) |
Who reads the hidden colours: the server; the Sequencer screen through the view. An item's holder's client receives the item component, because vanilla sends every item component (`DataComponentType.Builder.build` uses the save codec when no network codec is set; a stripped codec would let the creative inventory erase it); no tooltip or other screen shows it. Trackers of an animal or a Sequencer never get it.

**Update.**
```
LayerTint.drawn: Rule 1. passes(c, slot, set) = Rule 1 for c against every active slot in set (drawn tints).
final(c) = donor shift(c) (D13, data hue shift; produced layers only, edits are never shifted). Rules 1 to 3 read
  final colours; the shift is written once, with the colour.
unit = a layer with its link follower and its outline, if any; a follower or outline is never a unit alone.
scanGrid(region): on each axis both ends of the range and every step inside (H 5°, S 5, L 2 points), fixed order;
  the whole roll box is 72 × 4 × 7 = 2,016 points.

A. Lab hatch roll (F1.5, called by F1.9). Resolve first (D13): gender, skin set, morph; fixed = the drive's edited
   colour layers, as saved; active = Rule 4.
 A0 Template check on current data and config: each fixed pair passes Rule 1, each fixed link and outline keeps its
    relation. A failing pair releases its later slot for this clone (unset); the drive keeps its values, the
    Sequencer flags it (D). An old animal on load is not checked (Rule 8).
 A1 Random pass, units in order: family leads, family members, link leads in no family, other unset layers.
    member of F: random < chance(F) ? matchDraw : plainDraw; link follower: always matchDraw; outline: source ⊕ offset.
    matchDraw: palettes of the layer whose hue range meets lead hue ± span(F) and lightness meets lead L ± step, by
      weight; H in (range ∩ band), S in range, L in (range ∩ window), neon guard; no palette -> plainDraw (member)
      or the unit fails (follower).
    plainDraw: today's roll (palette by weight, then H, S, L; neon guard).
    A candidate is accepted when final(candidate), its follower and its outline all pass Rules 1 and 3.
    Up to max_draws candidates per unit; a unit with none -> stop A1.
 A2 Solver (only when A1 stopped): drop every A1 result; solve(fixed, active): units in the same order; for each,
    the first passing candidate of scanGrid over the regions in order: match window (member, follower), its palettes,
    the roll box (a recovery colour outside the layer's palettes; never for a follower, whose region is its window).
    A unit with a follower tries at most 8 lead candidates that pass, each with the follower's window grid.
    Deterministic: the same function runs at Apply (B) and at load (E), so on the data and config Apply checked it
    always finds colours.
 A3 solve fails (data or config changed since Apply): release the last fixed slot, back to A2; at most 8 times.
    The no-edit case passes at load (E), so it ends.
 Write: shown = final colours; hidden = NONE for every produced layer; released slots are produced like unset ones.

B. Edit (F1.5 Apply, server). The F1.5 edit request carries changes, never a whole genome: the view version and,
   for colours, (slot, colour, slider values) entries, ≤ 8 (D32 adds its fields); it has no hidden field. The
   server builds the new genome from its own copy:
   - stale view version -> refused, "Data changed, check again"; more than one Apply per menu per 10 ticks -> "Busy".
   - an edited link lead moves its follower: follower = new lead ⊕ (old follower − old lead) in HSL (H circular,
     S and L clamped 0..100); an edited outline source moves its outline by the offset; a follower or outline
     edited alone -> refused, "Linked to <lead>".
   - each edited or moved layer passes Rule 1 against every slot active for either gender, and a moved follower
     stays in its lead's window (Rule 3); else refused, "Too close to <layer>" or "<follower> cannot follow".
   - solve(new fixed) finds colours for every unset layer, for each gender and skin set the drive can hatch;
     else refused, "No room for <layer>".
   - pairs of two unedited layers are not checked (Rule 8).
   - alleles: a layer with hidden NONE first stores its old shown colour as hidden; then shown = the new colour;
     hidden equal to shown -> NONE. A link's follower does the same, so phase holds.
   A refused Apply keeps the genome and sends the reason in a new view (D).
C. Laying (F2.5 heredity; the egg stores the result, components as in State):
   each unit (a link with its follower, an outline with its source) takes one copy from each parent: the parent's
     shown or hidden copy at 50/50 (NONE counts as the shown colour); both layers of a link take the same copy.
   shown = the higher Rule 9 rank of the unit's lead copies (the follower shows the copy of its lead); hidden = the
     other (NONE if equal).
   Rule 1 on the young's active shown set: build the table of the ≤ 4 candidate colours per layer and Rule 1 for
     every cross-layer pair (≤ 28 × 16 ΔE00); search the units in order with backtracking, picks tried in a random
     order: the first assignment where every pair passes wins (a later layer can make an earlier one change pick).
   none (N71 follow-up): the rank order yields once: the hidden copy may show, search again; still none -> the layer
     that fails first takes a fresh roll by A for that unit, with the young's other layers fixed; its hidden copy is kept.
D. Sequencer view (Edit tab, Advanced view): `SequencerEditView` to the menu's viewer on open, after each Apply,
   when the drive or sample changes, and after a reload or config change while open (version + 1): version, active
   slots per gender, links, outline offsets, the effective min_difference, lightness_step and spans, the hidden
   colours, flagged pairs (A0 on current data) and the last refusal reason (colour part ≤ 8 slots, < 300 bytes; D32
   adds its variant fields). Each layer row
   shows its swatch and "Hidden" with that colour, or "Hidden: none"; a flagged pair reads "Too close: <a> and <b>".
   The screen runs B's pair and link checks on the view and greys Apply with the same reason; the server decides.
E. Load check (each reload, and each change of a colors.* key): for each species, each active set (gender × skin set)
   and each morph state (none, albino, melanistic): solve(no fixed) with palette regions only must succeed. A failure
   fails the file (D436: the built-in file loads); the log names species, layers and state. A built-in file that
   fails under the configured colors.* values: those values fall back to their defaults, one log line.
```
- No blend anywhere: a young's shown colour equals, bit for bit, a copy of a parent, or the last-step roll of Update C.
- A bred young never runs the family draw (D13, P16), so N69 and N70 act on lab clones only; links act on clones, edits and laying.

**Formulas and start values.**
| Value | Start | Unit | What it changes in play | Measured from |
| --- | --- | --- | --- | --- |
| Minimum difference | 5.0 | ΔE00 on drawn tints | Two layers never look alike | Nublar's own, set by the evidence table; FAUNA compares palettes with a coarse family-and-shade distance and a fine component distance (`PaletteCoord.java:23`, `40`), not taken |
| Lightness step | 4 | HSL L points | A follower's brightness stays near its lead's | the plan's 26..38 band ÷ 3 (BL:1639) |
| Draws per unit | 16 | | The solver is rarely needed | Nublar's own |
| Scan grid | H 5°, S 5, L 2 points | | none (recovery only) | Nublar's own |
| Lead candidates per linked unit in the solver | 8 | | none | Nublar's own |
| Apply rate | 1 per menu per 10 ticks | | a faster click reads "Busy" | Nublar's own |
| Copy pick | 50/50 per parent | | A carried rarer colour shows in about a quarter of young of two carriers | Nublar's own |
| Dominance | Rule 9 rank: heaviest holding palette weight; tie 50/50 | | The common colour shows, a rare one can skip a generation and come back | N71 follow-up (lead). FAUNA ranks rarity tiers (common 1 to very rare 4, `PhenotypeResolver.java:45-53`) and blends two different alleles by rank distance (55/35/15/5 %, `18-37`; `PaletteLayerResolver.java:95-114`); Nublar takes only the order and never blends |
| Family chance, hue span | 0.5, 30° | | unchanged | D13 rule 2 |

**Data and config keys.**
| Name | Type | Range | Default | Validation |
| --- | --- | --- | --- | --- |
| species `look.colour_families` | list of `{lead, members, chance?, hue_span?}` (colour layer names) | ≥ 2 layers each; chance 0..1; hue_span 0..180 | absent (implicit family, Rule 5) | each name a colour layer; a layer in at most one family; lead not in its members; no link follower or outline layer in a family; else the file fails (D436) |
| species `look.colour_links` | list of `{lead, follower}` | | absent on all six | both colour layers; a layer in at most one link; a follower leads no link; else the file fails |
| `colors.min_difference` | double | 1..10 | 5.0 | clamp; then load check E |
| `colors.lightness_step` | int | 1..50 | 4 | clamp; then E |
| `colors.max_draws` | int | 1..64 | 16 | clamp |

**Tests.**
- Unit `ColourDistanceTest`: Sharma pair 1, Lab (50, 2.6772, −79.7751) against (50, 0, −82.7485), gives 2.0425 and pair 17, (50, 2.5, 0) against (73, 25, −18), gives 27.1492 (± 1e-4); RGB 0x503550 has HSL L 26.08; `LayerTint.drawn` of #FFC3C3 and #C3FFC3 is #FFFFFF for both.
- Unit, edges on drawn tints: a pair at 4.99 refused, 5.01 accepted (found by a search in the test); a tint-strength change that brings two layers to 4.9 refused; Rule 2: ΔL 3.9 accepted, 4.1 refused.
- Unit, sampled, fixed seeds, chance 1: a 5-layer family, 1,000 rolls with the lead across the box and 200 with an edited lead at hue 300°, S 27.5, L 26: every produced pair ≥ 5 drawn, every member in the window or counted as left; a 7-layer family: every pair ≥ 5.
- Unit, forced failures (`max_draws` 1, palettes 2° wide): A2 runs, the result passes Rules 1 and 3 for every unit; the same drive solved at Apply and at hatch gives the same colours; ΔE00 counts stay within Cost.
- Unit, load E: two layers with the same single-colour palette, a link whose follower palettes never meet the lead's window, a one-layer family, a follower inside a family, a layer in two families: each fails the file and the built-in file loads; a species without `body` has no implicit family; with no families listed and a link, the follower is not a family member; a male-only slot is checked on males only; the six built-in files pass for both genders and all three morph states.
- Unit, P16 parity: no family named → lead `body`, members as Rule 5, same draws as D13 rule 2 where Rules 1 and 2 pass; the neon guard holds on 1,000 rolls.
- Unit, donor shift: an earlier layer whose shift would land on an edited, unshifted layer is refused, final pair ≥ 5; a shifted follower at L 26 stays in its window; the shift is applied once.
- Unit, outline: the outline always equals source ⊕ offset bit for bit; a source candidate whose outline fails is skipped.
- GameTest, template: a drive with slots 3 and 4 equal (old save): the clone keeps slot 3, gets slot 4 ≥ 5 from all; the drive keeps both values and the view flags the pair. Separately, an old animal with slots 3 and 4 equal loads unchanged.
- GameTest, Apply: slot 2 within 4.9 of slot 1 refused with the reason, genome unchanged; 5.1 applied; lead edited from hue 30° to 90° moves the follower by 60°; a move within 4.9 of a third layer refused; a follower edited alone refused; a request with an old view version refused; a second Apply within 10 ticks reads "Busy"; `min_difference` changed to 8 with the menu open: a new view arrives and an Apply at 6 is refused.
- Unit, alleles: a homozygous red layer edited to blue → shown blue, hidden red; edited back to red → hidden NONE; saved, reloaded and bred, a young can show red.
- GameTest, sync: a second player tracking a carrier gets entity data with no hidden colours; the Sequencer's block update tag has none; the menu viewer's view has them; two eggs with equal shown and unequal hidden colours do not stack; an NBT without `hidden_colours` loads all NONE with shown colours unchanged; a hidden opaque white round-trips as a colour; the request codec has no hidden field.
- Unit, heredity (Rule 9, palettes injected): parents A (slot 1 red, hidden NONE) and B (blue, NONE); red's weight 10, blue's 5 → every young shows red, hides blue, RGB bit for bit. Two such young bred: over 400 seeded young, blue shows in 20 to 30 %. A tie gives both shown colours over 200 young.
- Unit, laying: a link whose lead's copies favour parent A while the follower's favour B: the follower always shows the copy of its lead. Slot 2 must take its other copy because of slot 5: found. Every copy combination conflicting under the rank order: the young shows a hidden copy on the failing layer; with that failing too, one fresh roll ≥ 5 from all, hidden kept, and no other slot leaves its parents' copies.
- Client GameTest (hidden desktop): the Advanced view shows the hidden swatch of a carrier's layer and "Hidden: none" on a clone.

**Cost.** Only at a lab hatch, a laying, an Apply and a reload; ΔE00 is a few dozen arithmetic operations on Lab values converted once. Hatch: A1 ≤ 8 units × 16 × 8 = 1,024 ΔE00; A2 (only after A1 failed; rare, see Evidence) ≤ 2,016 × 7 × 8 units + 4 linked units × 8 × 260 × 8 ≈ 180,000; A3 (only after a data or config change between Apply and hatch) ≤ 9 × A2. Apply: one solve, ≤ A2, at most one per menu per 10 ticks. Laying: ≤ 448 ΔE00 plus ≤ 4⁸ table steps; the last-step roll ≤ one unit of A. Load: one solve per species, active set and morph state. No per-tick work; the view is < 300 bytes, sent only on the events in D. 100 loaded adults cost nothing.

**Do not copy.**
- FAUNA lets two layers of one linkage group take the SAME colour (`deadly_nadder.json` `linkage.rules.body.mode_weights`: SAME 50, SIMILAR 35, NONE 15; `GeneticsSpawner.java:292-325`): N68 forbids an exact match.
- FAUNA blends two alleles of different or equal rank in a set ratio (`PhenotypeResolver.java:18-37`, `PaletteLayerResolver.java:103-113`): N71 says colours never blend.

**Art needed.** None. The hidden swatch is drawn by the existing Sequencer swatch code with a text label; no new sprite.

### D32. Named variants and the tablet variant page
Package: F1.5 (part A: species data, Sequencer, edit request), Unassigned backlog, the tablet (part B: built with D9). Serves or changes: F1.5 skin-variant choice (BL:1704, 1710), F1.5 edit checks (BL:1579-1586: edit slots D116 and D140, changed for a named variant's trait genes; isolation, unchanged; gene range D223, BL:1753), `GenomeRisk` (BL:1610-1616, D225; changed: a named variant's trait genes add no per-edit risk), skin eligibility D180 and D248 (unchanged), raptor look heredity D249 (unchanged), F2.2 "Not in Beta" named raptors (unchanged: no shipped species gets a named variant), D5 (its gene effects read the traits, unchanged), D30 part C (a skin set's size and movement), D9 (per-player facts, their save and sync), B1.
Decided (lead, 2026-12-09):
- N72 (part A): a species file may define named variants: one skin set plus at most the four behaviour traits, chosen only in the Sequencer at 100 % DNA, never rolled. New: named variants were not in Beta.
- N72 follow-up (lead, 2026-12-09): a named variant may set any of the seven behaviour traits, aggression, intelligence, herd or pack size, tamability, nocturnal, stress tolerance and agility, with no limit on how many one variant sets ("Any of the seven, no limit"). Replaces "at most the four behaviour traits" in N72.
- N74 (part B): the tablet guide gets one variant page per species, listing the skin sets and morphs the player has seen; no separate nature page. Adds to B1.
- Combination with N67 (D30 part C): a named variant sets behaviour traits only; a skin set may set size and movement. A named variant's animal gets both: its skin set's profile (D30) and its trait genes. They touch different values, so nothing has to win.
- N72 follow-up (lead, 2026-12-09, Q1): picking a named variant counts as one skin-set pick; its trait genes use no edit slots and add no genome risk. Changes, for those genes only, the F1.5 rules "the edit count fits the drive's edit slots" (BL:1583; D116, D140) and the per-edit terms of `GenomeRisk` (2 %, 1 % and 5 % per edit, BL:1613-1615; D225). Replaces the design's former default (each set trait one edit).
- N72 follow-up (lead, 2026-12-09, Q2, against the recommendation): each trait gene the variant sets must be isolated in the drive first, like a hand edit (BL:1584, unchanged).
Still open: none.

#### A. Named variants (N72)
**In game.** At 100 % DNA a pack's Velociraptor file can offer "Blue" in the skin list of the Sequencer: picking it puts on Blue's skin set and sets her temperament genes, shown on the gene bars and locked while Blue is picked. Clearing Blue brings back the drive's own gene edits. Blue takes no edit slots and adds no risk, but each gene she sets must be isolated first; until then her entry is greyed with the genes still to isolate. A clone never hatches as Blue by chance, and Blue's young are ordinary raptors that inherit her looks and genes the normal way.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| species `look.named_variants` | ≤ 16 entries `{id, skin, traits: {gene: percent}}` | `SpeciesData`, resolved at load; sent per menu in D31's `SequencerEditView` (same version), not in the join projection |
| `namedVariant` | absent, or a snapshot `{id, skin, traits}` taken at Apply | `DinoData` (drive and clone), saved (key `namedVariant`), in `copy`, `equals`, `hashCode` and the genome sync; absent on an old save and on every bred young |
| own edits | F1.5 gene overrides, kept unchanged under a variant | `DinoData` |
| `NamedVariants.TRAIT_GENES` | `aggression`, `intelligence`, `herd_size`, `pack_size` (one trait, "herd or pack size"), `tamability`, `nocturnal`, `stress_tolerance` (D173), `agility` (D16) | production constant |
Effective gene value on a drive = the snapshot's value for a trait it sets, else the own edit.

```
Load (M0.B00 codec): ≤ 16 entries; id [a-z0-9_]{1,32}, unique in the file; skin = `base` or a look.variants id of
  this species; traits: any subset of TRAIT_GENES, no count limit, each value finite in −100..+100 (the gene limit,
  independent of the TOML). Any fault fails the file (D436, the species file rule). Shipped files have none.
View (server -> the Sequencer menu's viewer, in SequencerEditView): for the drive's species, each entry's id, skin,
  traits clamped to the current 100 % slider range (± 30, BL:1753) and whether its skin is open for this drive (the
  rule for picking that skin set by hand: D180, D248 unlocks, a male-only set only with gender choice Male), and
  the trait genes the drive has not isolated, each with the Isolated view's count (BL:1370, "Aggression 2/4").
  Resent with version + 1 after a reload or a change of editing.slider_range while the menu is open.
Sequencer (client): the skin list (unlocks at 100 %, BL:1710) shows the skin sets, then the named variants (lang
  `named_variant.<namespace>.<species>.<id>`); a closed one is greyed with the reason in words (D354): its skin
  reason, or "Isolate first: Aggression 2/4, Agility 1/3" (lang `sequencer.named_variant.isolate_first`, the genes
  not isolated in TRAIT_GENES order with their counts); it cannot be picked. Picking one shows its skin and
  traits on the preview and the bars, which lock ("Set by <name>"). Picking a skin set or clearing it removes the
  overlay: the bars show the drive's own edits again. Shown under "Unapplied changes" until Apply.
Apply (server; the F1.5 edit request carries changes only: view version, gene changes, D31's colour changes, skin
  choice, namedVariant KEEP | CLEAR | SET id):
  view version stale (a reload, a config change, another drive in the slot) -> refused, "Data changed, check again".
  SET id: the drive's species DNA % read on the server (never from the request) is 100; the id exists for this
    species; its skin is open for this drive (as in View); every trait gene it sets is isolated in the drive
    (read on the server, BL:1584), else refused, "Isolate first: <genes>"; then snapshot = {id, skin, traits clamped to the current
    100 % range}; skin = snapshot.skin.
  a gene change on a trait the active snapshot sets -> refused, "Set by <name>"; other gene changes edit own edits.
  CLEAR: snapshot removed; the own edits act again. Reset on a locked bar does nothing.
  slots and risk (N72 follow-up): the pick counts as one skin-set pick under F1.5's rule for a skin choice; the
    snapshot's trait genes count in neither the edit count of BL:1583 nor GenomeRisk's per-edit terms. Own edits
    count as today, also while a variant masks them (so CLEAR needs no new slot check).
  any check fails -> nothing changes; the reason comes back in a new view.
Hatch: the clone's genes = the drive's effective values, then the per-clone variation as usual; namedVariant = the
  snapshot; the hatch roll never writes one otherwise.
Breeding: namedVariant is not inherited; looks by F2.5 (one parent; raptors D249: base set, crest and quills each
  from a random parent); number genes by D428.
Readers: D5 effects, every BehaviourGenes reader and D4's x inputs read the clone's genes as any edit. The skin
  set's D30 profile applies as for any animal.
Data change: a drive keeps its snapshot; the view marks "Changed in data" when the loaded entry differs or is gone;
  KEEP keeps the snapshot, SET takes the new values; animals keep their genes. File validity never depends on the TOML.
```
- Tests:
  - Unit `NamedVariantTraitsTest`: `TRAIT_GENES` equals the eight ids above; each is a registered gene (`GeneInit`) and a number gene that the shipped Sequencer's Edit tab builds a slider for (the same list the screen reads); `speed`, `size`, `color` and `gender` are not in it.
  - Unit `NamedVariantCodecTest`: `blue`, skin `nublar`, all eight ids set, loads (no cap); a gene outside the set, a value of 101 or NaN, a skin the species lacks, a duplicate id and 17 entries each fail the file and the built-in file loads. A value of 40 loads; the view shows 30; with the range narrowed to ± 20 an Apply gives 20; a reload after that loads the same file and a second Apply gives the same genome.
  - GameTest, Apply: a 99 % drive with a request that claims 100 % is refused, genome unchanged; at 100 % the drive gets the snapshot, skin `nublar`, aggression +20; SET with an aggression change in the same request is refused; a `health` change with Blue picked applies and keeps Blue; a drive swapped after the view is refused as stale; a mixed raptor skin without both D248 unlocks, and male-only quills with gender Female or Random, are refused. N72 follow-up: a 3-trait variant with its three genes isolated, on a drive with 0 free edit slots, applies; `GenomeRisk`'s edit count and its three values are equal before and after, and the slot use equals that of the same drive with the variant's skin set picked by hand. With `agility` among its genes and not isolated: the view lists `agility` with its count, the screen greys the entry with "Isolate first: Agility n/m", and a forged SET is refused with that reason, genome unchanged.
  - GameTest, overlay: own aggression +10, SET blue (+20) → 20, SET a second variant (−5) → −5, CLEAR → +10; a refused Apply changes nothing; Reset on a locked bar changes nothing; a reload that removes `blue` keeps the snapshot and a hatch gives +20; `blue` back at +25: KEEP keeps +20, SET gives +25.
  - GameTest, hatch: with clone variation pinned to 0, a clone has skin `nublar`, aggression exactly +20 and `namedVariant` blue; its warning cooldown factor reads × (1 − 0.2/3) (D5 row 1). 1,000 hatches from a drive with no pick never give `namedVariant`.
  - GameTest, breeding with injected D428 draws 0.9, 0.9, 0.9: Blue (+20) × a plain raptor (+4) lays an egg whose sample reads 18.4; the young hatches (variation pinned 0) and reloads at 18.4, cooldown × (1 − 0.184/3); no `namedVariant`; with pinned draws, base set, crest and quills come from the parents D249 names.
  - Client GameTest (hidden desktop): a client without the pack lists Blue with its traits; on a drive with `aggression` not isolated Blue is greyed and reads "Isolate first: Aggression" with the Isolated view's count; a reload that changes Blue while the menu is open gives a new view, and an Apply on the old version is refused.
  - GameTest: save and reload keep `namedVariant`; an NBT without it reads as absent.
- Cost: one validation per entry per reload; the view only to the Sequencer viewer, ≤ 16 × (32 + 64 + 8 × 32 + 8 × 4) bytes (the last part: genes not isolated and their counts); work only on Apply and at hatch. Nothing per tick.

#### B. Tablet variant page (N74)
**In game.** Each species in the tablet guide has a second page, "Variants", beside its fact page. It lists the skin sets the player has seen on a live animal ("JW") and the morphs ("Albino"), also on an animal that sleeps or has not noticed the player. A look the player has not seen is not listed; with none seen the page reads "No variants seen yet". Each player's page fills from their own watching. Seeing variants does not move the fact page's progress or its "page complete" advancement.

**State.**
| Field | Type and range | Lives where |
| --- | --- | --- |
| look id | kind (SKIN or MORPH), species id (namespaced), local id (`base`, a `look.variants` id, `albino` or `melanistic`); saved and sent as separate fields | codec |
| look catalogue per species | skin set ids in data order (first 64; more are logged once and not tracked), then both morphs | server; sent at login and after each successful reload with D9's catalogue version v, in chunks of ≤ 16 species |
| `seenLooks` | species id → insertion-ordered set of look ids | saved on the player beside D9's known facts, in the same attachment, with the same death rule |
| look ids no longer in the catalogue | kept up to 32 per species and for at most 8 species no longer loaded, oldest dropped (D9's retired-id rule) | as above; not listed on the page |

```
Look scan (server, per player, every 40 ticks, phased by player id; skipped when the player has every catalogue
  look of every loaded species):
  for each Dinosaur in one entity query of the 32-block box around the player:
    look = (species, the resolved skin set id, F2.2 SkinVariant; its morph or NONE)
    if seenLooks has the skin AND (morph NONE or seenLooks has the morph): continue    // two set lookups
    observe gate as D9: ≤ 32 blocks, ≤ 60° from the player's look, one clear-sight ray; fail -> continue
    add what is new; send one delta (v, species id, look ids) to that player
  The animal's state does not matter (asleep, unaware, out of its follow range): the player sees it.
Sync: on login and after each successful reload, after D9's catalogue: the look catalogue (v), then this player's
  seenLooks snapshot (v, chunks of ≤ 16 species); deltas tagged v; a client drops a delta whose v is not its own.
Page (client): skin sets of the current catalogue in data order (base set first), then morphs; names from lang
  `skin.<species namespace>.<species path>.<id>` and `morph.projectnublar.<id>`; a missing key shows the raw id.
  No count of unseen looks.
```
- A named variant (part A) is not a look id: the page shows its skin set like any other. Gender, horn set and horn colour are not listed (the row names skin sets and morphs).
- No client request: the page reads the synced set. The server never takes a look id from a client.
- Tests:
  - GameTest: a player 20 blocks away facing an albino Gallimimus of the JW set gets (SKIN jw) and (MORPH albino) and one delta; facing away, behind a stone wall or at 40 blocks gets nothing; a sleeping albino Gallimimus already in place when the player walks up facing it is recorded; a normal JP Gallimimus then adds (SKIN jp) only; a second scan sends nothing. Two players: each sees only their own looks.
  - GameTest, progress: a player who already has `met` for the Gallimimus sees a new look: fact progress equal before and after. A player's first-ever sighting: the fact page equals the same run with the look scan switched off by the test.
  - GameTest: reconnect shows the same page; after death: kept. A reload that removes the JW variant hides it from a connected player's page, keeps it saved and shows it again when it returns; a delta with the old v is dropped; a 33rd retired id drops the oldest.
  - Unit: species `a:raptor` and `b:raptor` both with skin `jw` are two looks through save, catalogue, snapshot and delta; `b`'s page text comes from `skin.b.raptor.jw`, and with no such key reads "jw".
  - Unit, bytes: a catalogue chunk of 16 species × 66 looks and a snapshot chunk of the same size encode below 64 KiB; a 65th skin set is logged and not tracked. GameTest: a remote client joins a server with 256 species and gets every chunk.
  - GameTest, cost: 100 Gallimimus of 3 looks and 5 players over 1,200 ticks: ≤ 5 × 30 entity queries, rays only for looks a player lacks, deltas ≤ 5 × 3; a player with every look makes no query.
- Cost: per player per 40 ticks one entity query of the 32-block box and two set lookups per animal in it; a ray only for a new look; one small delta per newly seen look. Linear in players × nearby animals; nothing per animal tick; nothing grows with the square of the herd.

**Formulas and start values.** Traits per named variant: any of the seven, no limit (N72 follow-up). Trait value: data range −100..+100, applied clamped to the 100 % DNA slider range, ± 30 % (BL:1753). Named variants per species: 16 (Nublar's own, a payload bound). Look scan period: 40 ticks (Nublar's own). Observe gate: D9's 32 blocks and 60°. Retired ids: D9's 32 per species, 8 species. Catalogue: 64 skin sets per species, 16 species per chunk (Nublar's own).

**Data and config keys.** Species `look.named_variants` (above). No TOML key.

**Do not copy.**
- FAUNA's preset sets trait scores that it then rounds to ranks (100, 90, 85 to ranks 1, 2, 2; `GeneticsPreset.java:29-31`): Nublar writes the gene percent as given, inside the edit range, and reports nothing hidden.
- Book of Dragons marks a variant seen on a distance-only encounter, from a per-dragon loop over every player in the level (`DragonDiscoveryEventHandler.java:36-46`, `70-75`): Nublar scans per player over nearby animals only and uses D9's observe gate.
- Book of Dragons gives a milestone for a seen variant (`DiscoveryManager.java:58-63`): N74 adds no advancement.

**Art needed.** None for the rules. The variant page is text inside the tablet screen; the tablet itself waits for its animated in-hand model and screen art (D9, B1). Named variant skin sets use existing skin sets; a pack that adds one brings its own textures.
