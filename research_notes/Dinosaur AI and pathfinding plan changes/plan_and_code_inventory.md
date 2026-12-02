# Dinosaur AI and pathfinding: plan and code inventory (read-only, 2026-12-01)

Branch `m1/fossil-to-egg`, HEAD c0716fc. Nothing built, tested or run. Line numbers are for that checkout.

Abbreviations: **BL** = `docs/plan/engineering-backlog.md` (7,930 lines; the brief's ranges hold). **FS** = `docs/plan/feature-specs.md`. **HM** = `docs/dinosaur-hitboxes-and-movement-design.md`. **HS** = `docs/superpowers/specs/2026-10-08-herd-movement-redesign.md`. **RC** = `docs/ai-behaviour-genetics-reconciliation.md` (2026-10-10, recommendations, partly superseded). **JBP** = `docs/java-best-practices.md`. **PB** = `docs/performance-baseline.md`. **CR** = `docs/config-reference.md`. **SDR** = `docs/species-data-reference.md`. **J/** = `common/src/main/java/net/dumbcode/projectnublar/`. **SOC** = `J/entity/dinosaur/ai/behavior/social/`.

Register status words (BL:7123-7127): "Answered" = lead answer. "Lead decision pending" = the plan's default ships until the lead answers; in those rows the 5th column is the **default**, not a decision. "Blocked" = step stops.

---

## 1. DECIDED

### 1a. Global constraints and milestone rules

| Id | Pkg | Decision (key numbers verbatim) | Status | Where |
|---|---|---|---|---|
| Global: Playtest numbers | all | "Every number that the lead marked 'tune in playtest' is a config value with the stated default. Never hard-code it." | Rule | BL:54 |
| Global: Numbers | all | "Do not invent a number that no source gives. Write 'not set' and add a register row." | Rule | BL:57 |
| Global: Libraries first | all | SBL 2 ticks the brain ("Remove the manual brain tick"); "Gate sensors with `onlyScanIf` and set a scan rate per entity. No always-on block scan."; use built-in sensors/behaviours for nearby entities, players, hurt-by, attack targets, flee, follow, breeding; Nublar code only where no hook exists (stamina chases, dominance, nests, herd formation) | Rule | BL:107-112 |
| Global: Game time | all | "Timers use game time, not tick counts. A server that skips ticks of far entities must not slow needs, cooldowns or herd travel." | Rule | BL:117 |
| Global: Performance gates | all | Mojang minimum and recommended PCs, never a developer's PC; "Server gates for one paddock use half the tick budget: under 25 ms"; full park 100 dinosaurs at 20 TPS = BH.1 Load B | Rule (D284, D285) | BL:118 |
| Risk 6 | F2.4 | Sensor cost "About 22 ms per tick at 100 dinosaurs, with aligned spikes near 440 ms (estimate)"; fix: feeder registry per level, water sensor only while thirsty, `onlyScanIf`, start offset per sensor; test 20 animals one paddock under 25 ms | Rule | BL:136, 156-158 |
| Risk 7 | F2.4, F2.5, BH | Tick skipping: F2.4 owns needs/cooldowns, F2.5 owns "herd queues and stall thresholds", BH owns far-animal tests | Rule | BL:137, 159-161 |
| M2 exit gate | M2 | "A Gallimimus herd travels. A Velociraptor pack hunts. A calm pair lays a clutch. A dinosaur gives a threat display before it attacks a player."; 20 Gallimimus 30/60 fps; 20 animals one paddock under 25 ms | Gate | BL:2945-2946 |
| Herds first | M2 | "Herds must move and behave properly before hunger, thirst, attack and flee join herd play. Test on the Gallimimus only... F2.5 part A comes before F2.4." | Rule | BL:2948 (also 4368, 4932) |
| HS: no own pathfinder | F2.5 | "vanilla `GroundPathNavigation` sizes nodes to 3 x 3 x 4. Keep it. Do not write a pathfinder." | Spec rule | HS:151 |

### 1b. "Herd design already decided" (BL:4789-4846) — all lead-decided

| Topic | Decision | Where |
|---|---|---|
| Travel shape | wedge in open ground, 1 to 3 abreast, single file where narrow; "At most 3 abreast" | BL:4793 |
| Waiting | roaming: leader waits at most 200 ticks for followers whose slot is on the trail; walks slowly at 0.6, never stops; urgent trips never wait | BL:4794 |
| Journeys | every 2 to 5 min, 156 to 314 blocks, loaded legs of at most 24 blocks, target at most 8 blocks above or below | BL:4795 |
| Journey start | leader needs 75 % of max stamina (150 Gallimimus); no roaming journey from day time 12,000 to morning; walking drains 25 % less | BL:4796 |
| Pauses | leader rest pauses; daytime rest up to 400 ticks members keep slots; night pauses until morning | BL:4797-4800 |
| Urgent journeys | unplanned walk out of herd area = urgent journey; dragged leader starts one | BL:4801 |
| Need detours | follower leaves only at urgent band (below 25 %) (D36) | BL:4802 |
| Rest on journey | roaming: only at critical stamina; urgent: when tired | BL:4803 |
| Herd area | 6 × graze-square area (radius × √6); Gallimimus 14.4 blocks for 5, 27.4 for 20 | BL:4807 |
| Grazing | spot 30 to 90 s, then short move at 50 % chance | BL:4808 |
| Speeds | graze walk 0.6, leader graze move 0.8, journey 0.8, regroup/catch-up 1.2; ground speed quadratic via `GroundSpeed`; follower ramps with gap | BL:4813-4815 |
| Slot spacing | personal space + 2 open, + 1 tight; Gallimimus 4.2 and 3.2, personal space 2.2 | BL:4819-4822 |
| Hard minimum | 2.2 open, 1.7 (`w + 0.5`) tight and beside a resting body | BL:4823 |
| Fit box | larger of hitbox and visible model w/h × growth, margin 0 (Gallimimus 1.25 wide), length excluded | BL:4825 |
| Hitbox | Gallimimus 1.2 × 2.6; part A replaces with 0.80 × 2.39 movement box | BL:4826 |
| On arrival | members close up to slot spacing around leader (D478) | BL:4828 |
| Paths and stuck | "Box-aware nodes. Members pass through mates on fallback paths only. Vanilla pushing keeps bodies apart." "Blocked by blocks is stuck and asks for a fallback path. Blocked by members is waiting." | BL:4832-4833 |
| Clips | calling at roaming journey start, sentry, startled at threat within 6 blocks | BL:4837-4840 |
| Smoothing | idle sway in code; "Drop limit 3 blocks"; softer easing; no slow-down near walls | BL:4841-4843 |
| Logs/leash | one log line per journey end; leashed leader makes no graze moves | BL:4845 |
| GameTest limits | follow real ground speeds (HS decision 18: travel 1200 ticks, corridor 1500 ticks) | BL:4846; HS:276 |

HS also holds lead decisions 1-33 (HS:246-298); BL:4789-4846 restates the current ones. HS decisions 3 ("32 to 64 blocks") and 4 ("3 blocks") are replaced by 25 and 24 (HS:290, 289).

### 1c. HM movement/tree/hitbox decisions (lead, 2026-10-09/10)

| Topic | Ruling | Where |
|---|---|---|
| Node aim | keep vanilla aim point; fix the arrival test | HM:127 |
| Clearance split | paths/gaps use scaled torso-and-legs width; herd spacing uses whole scaled model; per-species config can change it | HM:128 |
| Corner test | "A soft cost in the planner, never a hard rule" | HM:129 |
| Follower clipping | spine danger term in context steering | HM:130 |
| Corridors | wedge → single file when the path narrows | HM:131 |
| Single-file gap / pitch | snout to tail tip; chest rule default; values per-species config, tuned in playtest | HM:132-133 |
| Trail guard | capacity grows with column ("never below 128"); past tail follows animal ahead | HM:134, 554-555 |
| Last-resort snap | allowed, also with a player near | HM:135 |
| Brachiosaurus | movement box 3.68 × 8.87, stays out of forests | HM:136 |
| Large-species paths | "At most one large-species path per herd per tick" | HM:137 |
| Leaves/logs | per-species pass/break/solid; Brachiosaurus, Triceratops, adult T. rex break leaves; logs only when charging; `mobGriefing` off: leaves pass, logs solid | HM:143-147 |
| Block filter | one per-species filter, five code paths | HM:148 |
| Growth | smooth, 26.2 `scale` attribute the one scale source | HM:154 |
| Tests | GameTests in common code | HM:165 |
| Assets | "Design only for animations and models that exist" | HM:164 |
| Hit parts / part scan | own parts (no MoreHitboxes jar), chunk-section buckets, part counts by distance, direct block reads "never `noCollision`" | HM:88, 106 |

### 1d. Register rows (decisions register BL:7121-7813) touching AI or pathing

"Default" = the row is pending and this is the plan default.

| D | Pkg | Decision / default (key numbers) | Status | BL line |
|---|---|---|---|---|
| D06 | F2.1 | section parts in Beta | Answered | 7144 |
| D13 | M0.B00, F2.6 | one `stress_threshold` per species, default 50; Brachiosaurus defends; personal space replaces territory; carnivores stand unless attacker threat > 2 × group sum | Answered | 7151 |
| D14 | F2.3 | animation speed by body size: "not decided" | **Blocked** | 7152 |
| D15 | F2.6 | one notice roll every 200 ticks per player, `detection.episode_ticks` | Answered | 7153 |
| D16 | F2.6 | scent not in Beta; lost target → search last seen spot | Answered | 7154 |
| D19 | F2.6 | roar scares mobs/villagers; villagers flee loose carnivores | Answered | 7157 |
| D29 | M0.B00 | only a `breeding` switch; "No vehicle, herd-travel or per-feature worldgen switches" | Answered | 7167 |
| D35 | F3.1, F2.5 | vanilla fences/walls hold dinosaurs; no breaking | Answered | 7173 |
| D36 | F2.5 | journey exceptions: need detours only at urgent band (below 25 %), fight chases | Answered | 7174 |
| D38 | F3.1 | every living entity climbs an unpowered wire (F26) | Answered | 7176 |
| D40 | F2.5 | fenced herd: journey targets inside paddock; bounded fill 6,000 blocks; open world 156-314 | Answered | 7183 |
| D42 | F2.7 | thermal detection and camouflage: T. rex, Velociraptor, Dilophosaurus | Answered | 7185 |
| D44 | F1.5 | `risk_behaviours`: threshold −20, flipped day/night, loner (max group 1), aggression +30 % | Answered | 7187 |
| D46 | F2.7, F3.1 | hyper-intelligent animal walks to dead section, climbs out (exception to F27) | Answered | 7189 |
| D47 | F1.5 | strong jump edit clears 3-block fence; high fence holds | Answered | 7190 |
| D49 | F1.5, F2.4 | nocturnal gene: window step at ±50 %, edges up to 2 h | Answered | 7192 |
| D50 | M0.B00, F2.6 | Brachiosaurus: roar, tail whip, stomp; never flees | Answered | 7193 |
| D54 | F2.5 | T. rex pairs: one chases, one circles; Dilophosaurus groups hunt together | Answered | 7197 |
| D55 | F2.4, F2.5 | pack gives up: leader stops, target lost, or under half still chase; no flight from lost hunt | Answered | 7198 |
| D56 | F2.6, F2.5 | packs journey only when hungry; else wander home area | Answered | 7199 |
| D58 | F2.4, F2.5 | pack threat = sum of adults, cap 4 × leader | Answered | 7201 |
| D59 | F2.5 | stalking now with walk clip at half speed | Answered | 7202 |
| D60 | F2.5 | ambush: hungry Velociraptor and Dilophosaurus | Answered | 7203 |
| D61 | F2.4, F2.6 | hurt place = soft path cost for 24,000 ticks (replaces 2,400); safety part recovers 2,400 ticks (D229) | Answered | 7204 |
| D63 | F2.5 | alarms cross species; no mixed groups | Answered | 7206 |
| D70 | BH.1, F2.5 | vanilla hot-path mixin: "measure Brachiosaurus movement on 26.2 first. Patch vanilla code only if the tests show lag" | Answered | 7213 |
| D75 | F4.2 | slow vehicle pushes mobs, fast vehicle hurts; threshold config | Answered | 7218 |
| D92 | F2.3 | limp below 30 % health (tuned in playtest) | Answered | 7244 |
| D98 | F2.0, F2.4 | cathemeral windows (T. rex 16,000-21,000 and 7,000-9,000, etc.) "config defaults tuned in playtest" | Answered | 7250 |
| D100 | F2.0 | contentment score adopted; stress stays the gate | Answered | 7252 |
| D102 | F2.0, F2.6 | aggressive: notice range +50 %, warning cooldown halved | Answered | 7254 |
| D105 | F2.0, F2.4 | lost sleep: rest part ≤ 50, stamina regen half, no stress | Answered | 7257 |
| D106 | F2.0, F2.5 | group above max splits; no crowding stress; "alone" urgent after 72,000 ticks | Answered | 7258 |
| D108 | F2.0, F2.6, F2.5 | tame keeps rhythm; "stay" blocks journeys, social, breeding only | Answered | 7260 |
| D110 | F2.0 | contentment weights 20/20/10/15/15/10/10, cap worst + 50, bands 70/40, hysteresis 5, hover 24 | Answered | 7269 |
| D111 | F2.0, F2.4, F2.5, F3.3 | feeding: gap 0.5, turn limit 30 s, wait ring 6, claims 5 s / 10 s, herd meals hybrid queue first, 30 s wait | Answered | 7270 |
| D112 | F2.0 + 5 | intelligence search × (0.75 + 0.05 × I); retreat above 2 × threat; heat resistance lowers fire path cost; camouflaged ambusher waits the same | Answered | 7271 |
| D149 | F2.0, F1.10 | hover box icons only | Answered | 7327 |
| D150 | F2.0 | sleep offset ±500 ticks at hatch; group uses leader's offset | Answered | 7328 |
| D151 | F2.5 | pack loses leader: flee to safety, then top-2 contest; below minimum flees big threats | Answered | 7329 |
| D158 | F2.1 | part counts T. rex 13, Triceratops 12, Brachiosaurus 17, Velociraptor 12, Dilophosaurus 11 | Answered | 7336 |
| D161 | F2.4 | stress step 1,200 ticks, +2 per cause, "tuned in playtest" | Answered | 7339 |
| D162 | F2.6 | detection 25/40/60/85 %, "Tuned in playtest" | Answered | 7340 |
| D163 | F2.6 | trust rises near calm animal; hand-feed boost; only while stress below 20 | Answered | 7341 |
| D164 | F2.6 | roar frightens mobs | Answered | 7342 |
| D165 | F2.6, M0.B00 | personal space T. rex 10, Brachiosaurus 10, Triceratops 8, Dilophosaurus 6, Velociraptor 6, Gallimimus 5 (config, tuned) | Answered | 7343 |
| D166 | F2.6, F2.5 | no home territory | Answered | 7344 |
| D182 | F2.0, F1.5 | shifted herbivore windows (Triceratops 18,000-22,000 and 5,000-7,000, etc.) | Answered | 7360 |
| D201 | F3.3, F2.4 | live-bait animals by carnivore size | Answered | 7386 |
| D218 | F2.6 | flee species flees a noticed player in personal space, no warning | Answered | 7416 |
| D219 | F2.5, F2.6 | eggs count as young; parents warn and attack | Answered | 7430 |
| D229 | F2.0 | safety part recovers 2,400 ticks after a hit | Answered | 7440 |
| D230 | F2.3, F2.6 | warning sound per species | Answered | 7441 |
| D252 | F2.0 | nocturnal window 4,000-12,000 | Answered | 7463 |
| D258-D261 | F2.4 | hunger 2 days, thirst 1 day, stamina 60 s run / 120 s rest / 240 s walk, bite 60 ticks — "config defaults, tuned in playtest" | Answered | 7478 (D260); BL:4402 |
| D262 | F1.5, F2.6, F2.7 | no vision gene; night sight from Nocturnal gene | Answered | 7480 |
| D265 | F2.0, F2.4 | stress: no drift, +2 per cause per 1,200-tick step, −5 with none, hysteresis 10 | Answered | 7483 |
| D269 | M0.P0 | keep P12c; herd baseline is P12c; then 13 herd GameTests "5 pass and 8 fail" | Answered | 7487 |
| D271 | F2.0, F2.4, F2.5 | pairs count as company; alone only with no other adult | Answered | 7489 |
| D272 | F2.4, F2.0 | sleep cooldown only after damage; full sleep 6,000 ticks | Answered | 7490 |
| D273 | F2.5, F2.0 | herd water trip when leader thirst below 75 % | Answered | 7491 |
| D284 | M0.P1 | perf target = Mojang min and recommended PCs, never the lead's PC | Answered | 7509 |
| D285 | M0.P1 | tick time = F3 integrated-server value, median of 3 readings | Answered | 7510 |
| D286, D287 | F2.0, F2.6 | trust values; sneak-with-food approach | Answered | 7518-7519 |
| D291 | F2.0, F2.1 | wade then swim by depth/height; "no vanilla floating" | Answered | 7523 |
| D292 | M0.B00, F2.3 | per-species walk speed, run speed, switch: "value open, lead decides"; default: shared body speeds | **Lead decision pending** | 7524 |
| D297 | F2.4, F2.5 | proposal: charge path budget by node limit. **Default: "Keep the count of searches. The BH.1 profile measures the search time per species first"** | **Pending** | 7536 |
| D298 | F2.4, F2.5 | proposal: short repair path 16 blocks ahead. **Default: "Keep the full re-path. The BH.1 profile measures the re-path spikes first"** | **Pending** | 7537 |
| D299 | F2.2 | default "Skip no cubes" until BH.1 profile | Pending | 7538 |
| D322 | F2.4, F2.5 | fire avoidance in a radius in M2; "The radius: value open, lead decides"; fire check under 1,000 block reads per animal per second | Answered (radius open) | 7594 |
| D323 | BH.1 | default: "Each task plan picks its own method" for peak-tick gates | Pending | 7602 |
| D326 | F2.1, F2.2, BH.1 | default: "One line per switch" (no distance-band gap) | Pending | 7605 |
| D328 | F2.1 | default: "Solve every animal within 32 blocks" (IK) | Pending | 7607 |
| D333 | F2.3 | head look, tail lag, head overlay, neck reach | Answered | 7612 |
| D337 | F2.3 | turn lean deferred to after Beta | Answered | 7616 |
| D346 | F2.5, F2.3 | "Yes, all species." body turn rate falls with ground speed; standing animal turns only while legs step | Answered | 7632 |
| D380, D381, D393 | F2.1 | body pose synced 3 bytes; ground sampler; leg IK 32/48/64 bands | Answered | 7668-7669, 7681 |
| D382 | F2.1, F2.0 | wade share start 0.55, "tuned in game" | Answered | 7670 |
| D383 | F2.1 | wading slowdown start 90 %, wadeable water cheaper on path | Answered | 7671 |
| D384 | F2.1 | climb-out, path retry near water (need walks and reach tests only), drink in water, chase into shallows | Answered | 7672 |
| D385 | F2.4, F2.5 | "Solo treks, herds share" remembered spots | Answered | 7673 |
| D386 | F2.4, F2.0 | foraging drift; 1-3 spots by intelligence; spots expire after 3 days (start value) | Answered | 7674 |
| D387 | F2.5 | stuck rung 8 directions, random tie, skip hazards; wide-body start node; hazard escape; slabs keep step; leaf box reaches up; no search below world floor | Answered | 7675 |
| D388 | F2.5 | waypoint nudge "Keep as a fallback": test item only | Answered | 7676 |
| D389 | F2.4 | hunt watchdog 200 ticks, "Stamina-aware" | Answered | 7677 |
| D390 | F2.0 | only meat-eaters hunt | Answered | 7678 |
| D403 | F2.1, F2.3, BH.1 | stay on GeckoLib 5; AzureLib as reference only | Answered | 7695 |
| D411 | F2.0, F2.3 | idle pool never repeats a clip back to back; walk-run blend waits for D292 | Answered | 7696 |
| D415 | F1.10, BH.1 | JFR events for herd ticks; "no home-made timer" | Answered | 7721 |
| D417 | BH.1 | spark for tick time per system | Answered | 7723 |
| D418 | F2.1, BH.1 | hit code never depends on `getEntities` order (Moonrise matrix row later dropped by D472) | Answered | 7724 |
| D419 | BH.1, BH.2 | far-paddock check with ServerCore activation range — **replaced by D472** | Answered, superseded | 7725 |
| D425 | BH.2 | pack guide: add `projectnublar:*` to Async mod `synchronizedEntities` | Answered | 7731 |
| D431 | F2.5 | prototype two-rule ring for pack hunts; "keep it only if it removes code" | Answered | 7737 |
| D437 | F2.5 | `/reload` of `group_size_max` reaches herds: fixed with F2.5 | Answered | 7757 |
| D438 | M0.B00 | prey lists `prey_preferences`, `avoids`, `never_attacks` | Answered | 7758 |
| D467 | M0.B00 | far-chunk animal counts one day; "Animals do not starve while no player is near" | Answered | 7794 |
| D472 | BH.1, BH.2 | drop the whole optimization-mod matrix; "No agent, tester or lead runs Nublar beside another mod"; replaces D363, D418, D419, D420, D421, D423, D424 matrix rows | Answered | 7799 |
| D478 | F2.5 | herd closes up on arrival | Answered | 7805 |

---

## 2. PLANNED BUT NOT BUILT (backlog tasks; status in project-plan: M2 "Not started", `docs/project-plan.md`:27)

### M2 order
- "**Order inside M2** (proposal, lead decides): F2.1 part A, F2.5 part A, F2.0 part A, F2.2, F2.1 part B, F2.3, F2.4, F2.5 part B, F2.7, F2.6, F2.0 part B." BL:2950. OPEN.

### F2.0 behaviour model (BL:2952-3368)
| Task | Line | Acceptance | Open marks |
|---|---|---|---|
| Activity ladder CORE, AVOID, FIGHT, HUNT, FEED, REST, HERD_TRAVEL, BREED, SOCIAL, IDLE; start/stop on memories "with no per-tick polling"; empty rung falls through | 2996-3018 | GameTest per adjacent rung pair (3308) | — |
| Rules across ladder (follower leaves at < 25 %; REST not while urgent; tame stay; AVOID/FIGHT ignore REST) | 3023-3029 | 3309-3310 | — |
| Need bands (pure) 0.75/0.25/0 hunger & thirst; stamina 0.75/0.33/0; band change is an event | 3030-3035 | unit 3307 | — |
| Stress bands CALM/UNEASY/STRESSED, margin 20, hysteresis | 3036-3039 | unit 3307 | — |
| Species behaviour profile keys (`activity_window`, `sleep_windows`, `idle_pool`, `call_interval_ticks`, `look_at_player`, temperament) | 3040-3067 | — | — |
| Sleep windows via `SmartBrainSchedule.byDaytime` | 3069-3076 | 3311 | baby nap "values in the task plan" (3074) |
| Idle pool via SBL `OneRandomBehaviour`; weights table | 3081-3096 | 3312-3313 | "Start weights ... (proposal, lead decides)" 3085; config 3255-3259 |
| Band shifts pool | 3109-3112 | 3314 | sniff/yawn ×2 "(proposal, lead decides)" 3112 |
| Ambient calls, game time, stagger | 3113-3117 | 3315 | jitter 0.5 "(proposal, lead decides)" 3262 |
| Debug Stick readout; HealthyState (pure) | 3118-3124 | 3316 | — |
| Feeding together: `FeedingSpots`, claims, queue, no fights, `FoodClaims`, idle grazing, herd meal | 3130-3168 | 3318, 3346-3358 | idle graze hunger 0.01 "(proposal, lead decides)" 3155; 6,000-tick feeder test "(proposal, lead decides)" 3348 |
| Contentment (pure), update on change only, sync on change, hover box | 3174-3199 | 3319, 3359-3361 | — |
| `BehaviourGenes` reader | 3205-3226 | 3320, 3365 | — |
| Part B proof: healthy-state 72,000-tick GameTest per species, need transitions, perf 20 animals < 25 ms | 3228-3233 | 3324-3366 | — |

### F2.1 species core (BL:3369-3684) — AI/path items
| Task | Line | Acceptance |
|---|---|---|
| `FenceAwareNodeEvaluator` mob-aware check across whole body width (BodyFit probe) | 3424 | "An adult T. rex does not path through a 1-wide gap" 3624 |
| Water path cost by depth vs height, underwater gene; wadeable cheaper (D383) | 3425-3428 | 3625-3626 |
| Wade/swim (D382), depth rule, shore cell 27 neighbours, wade 90 %, no bob | 3429-3435 | 3626-3627 |
| Climb-out 12 × 4 area, ≤ 6 path tests, kick at 0.6, stop 600 ticks (D384) | 3436 | 3628 |
| Retry near water with lower water cost (D384) | 3437 | — |
| Babies follow parent: SBL `FollowParent` box 8 × 4 × 8, stop 3, stop following 16; lab hatchling 16-block search, stays within 8 | 3460-3461 | 3634, 3636 |
| Remove 15 unused memory types; unique ids `HAS_GROUP`, `IS_GROUP_LEADER` | 3469 | — |
| Debug status 2 bytes on change, holder only | 3476-3478 | 3629 |
| Hit tick, `attack_reach` from striking bone, arc 90°, "turn toward target 30° per tick at most" (start values) | 3512-3517 | — |
| Part count switch at 64 blocks with gap "(proposal, lead decides, D326)" | 3522-3523 | 3661 |
| Body pose (part C) re-solve on move/turn/grow or 10-tick cache | 3583-3590 | 3672 |

### F2.4 needs (BL:4362-4740)
| Task | Line | Acceptance | Open |
|---|---|---|---|
| Need rates D258-D261 | 4402-4410 | 4686-4691 | config, tuned in playtest |
| Stress meter, 1,200-tick step offset by id | 4430-4440 | 4688-4689 | start values table "(proposal, lead decides)" 4442-4449 |
| Need cooldown as memory with expiry and codec | 4462-4465 | 4687 | — |
| Stamina chase: SBL `InvalidateAttackTarget.invalidateIf(stamina <= 0)`, `HUNT_COOLDOWN`; pack hunt gate | 4467-4475 | 4686 | `needs.hunt_cooldown_seconds` 120 "(proposal, lead decides)" 4657 |
| Sleep: drowsy 1/30, rouse 1/240 per s; threat box 10 × 5 × 10 every 20 ticks | 4477-4489 | 4697-4698 | — |
| Prey pick one scored pass; enclosure test cache 100 ticks; pack threat | 4497-4501 | 4707-4708 | — |
| Grazing height band: 16 columns within 12 blocks every 40 ticks, < 200 reads | 4505-4519 | 4695 | — |
| Head contact, arrival `≤ 1.75 + width ÷ 2` horiz, `≤ body height + 1` vert | 4522-4528 | 4696 | — |
| Water sensor 8 × 2 every 60 ticks, +8 per failure; face water 15°/tick, 0.35 approach, < 20°, give up 60 ticks | 4532-4537 | 4715 | — |
| Fire avoidance in a radius | 4556-4560 | — | "The radius: value open, lead decides." 4558 |
| Shared scan under `needs.sensor_budget_blocks`, target < 1,000 reads, < 0.1 ms | 4566-4567 | 4716 | key "set in the task plan" 4658 |
| Sensor offset `scanRate(e -> base + (e.getId() & 15))` | 4577 | — | — |
| **Path budget** `ai.path_budget_per_tick`, queue next tick; herd uses hitbox design split | 4578-4580 | — | default 4 "(estimate)" 4659; node-limit charging "(proposal, lead decides, D297)" |
| **Path repair** short path 16 blocks ahead "(proposal, lead decides, D298)" | 4581-4584 | — | pending |
| Danger memory soft path cost 6 blocks, 24,000 ticks | 4585 | — | — |
| Fire check cheap test; "The task plan picks the design." | 4586-4588 | — | design open |
| Timers game time, clamp 40 ticks | 4592 | 4690 | — |
| Search backoff 20/40 → 600, failed-target ring 64 × 600 ticks, change map, ≤ 6 path tests, palette prefilter | 4595-4607 | 4717-4720 | — |
| Remembered spots, trek ≤ 2,400 ticks at 80 %, herd hands spot to leader | 4609-4622 | 4700-4703 | expiry "start value, tuned in game" 4613 |
| Predator reach tests ≤ 6 per scan, retest 40 ticks, watchdog 200 ticks, lockout 50-69 | 4624-4632 | 4709-4711 | prey ratio default off |

### F2.5 groups (BL:4742-5170) — part A in build order
| Task | Line | Acceptance |
|---|---|---|
| Read 26.2 `followThePath`, `getEntityPosAtNode`, `WalkNodeEvaluator` | 4852-4853 | — (HM open item 950) |
| Per-species block filter for 5 readers (`Entity.collide` mixin, `BodyFit`, evaluator, sweep, IK) | 4854-4856 | 5100 |
| Arrival test at aim point, box-sweep shortcut, symmetric footprint | 4857-4858 | 5099 |
| Movement box from torso+legs; `scale` attribute; clearance split | 4859-4862 | 5104 |
| Turn gates hard/soft/anti-orbit; D346 no turn on the spot | 4863-4865 | 5102 |
| Stuck ladder, snap last rung | 4866-4867 | 5105 |
| Leaves pass/break; logs only when charging; climb leaf box (D387) | 4868-4873 | — |
| Capsule spacing, circle broad phase, chest rule, trail growth | 4874-4877 | 5103 |
| Corner clearance soft cost; spine danger term | 4878-4879 | — |
| Brachiosaurus open ground; "At most one large-species path per herd per tick"; 144 cell reads, "about 5 ms per path (estimate)" | 4880-4882 | 5107, 5121, 5124 |
| `FallbackBudget` tolerates gaps; stall thresholds > 20 ticks or scaled by elapsed time | 4883-4884 | 5110 |
| Less garbage per herd tick | 4885-4886 | — |
| View cones for separation and cohesion | 4887-4888 | — |
| Different herds step aside, keep hard minimum | 4889 | 5120 |
| Spacing debug message names distances | 4890 | — |
| Fenced journeys from bounded fill 6,000 (D40) | 4891-4893 | 5115 |
| Gallimimus `group_size` back to 6-12; restore `hasGroup` guard in `SetHunting` | 4894-4895 | 5119 |
| Hungry carnivore group journeys; else roam; "The roam radius is a config value in the task plan." | 4896-4899 | 5117 |
| Herd water trip (D273) | 4900-4903 | 5116 |
| Node multiplier `min(1, cap ÷ (max(follow range, 16) × 16))`, cap from species data start 200 | 4904-4907 | 5121 |
| One failed new search per tick → "throttled" | 4908-4909 | 5122 |
| Per-search column cache around `BodyFit`, J13 compare switch | 4910-4912 | 5123 |
| Step height `max(1, ceil(height ÷ 2) ÷ 2)` (Gallimimus 1.0, Brachiosaurus 2.5); fence-like step 0 (D387) | 4913-4914 | 5109, 5124 |
| Wide-body start node; hazard escape cost ≥ 8; no search below world floor (D387) | 4915-4917 | 5108 |
| Nudge at 0.25 blocks: test item only (D388) | 4918 | — |
| Stuck detection: every 2 ticks +2, trying counter, 2-block move resets, stuck at 60 if trying ≥ 1/3 | 4919-4923 | 5125 |
| Rung: 8 directions, ≤ 8 steps, ground within 2 below, random tie, skip hazards, walk 60 ticks | 4924-4927 | 5106 |
| Perf: Load A 2-3 ms, Load B 9-15 ms + repath spikes, herd AI < 1 ms avg / < 5 ms any tick "(estimates, profile in the PR)" | 5111-5114 | — |

Part B (4929-5065): calls/alarms (panic timer 100-199 ticks, 8 × 4 × 8; cross-species within 8), dominance contests (weights from `dominance_weights`, cooldown 1,200-2,400, margin 10 % "(estimate)" 4952), pack collapse, group split, pack hunting slots (±60°, ±120°, 180°, radius 6, 60 ticks, 20-tick step "(estimates)" 4966-4968), D431 ring prototype (4974), T. rex pair, stalking (0.5, sprint/pounce at 8, flee species treats stalker as threat within 12), ambush (600-1,200 ticks, spring at 6), engineering rules (4986-4990), mate search (40-79 ticks, 1 in 20, ≤ 6 path tests, ≤ 300 ticks), young guarding event map (10-tick check, 400-tick event life, retry `10 << min(failures, 8)` capped 200). Acceptance 5127-5164.

### F2.6 player (BL:5171-5381)
| Task | Line | Acceptance |
|---|---|---|
| Detection sight + sound only; sight 20-tick sensor, sneak × 0.8 floor 2, per-species view cone, cached LOS; sound `VibrationSystem` listener, 40-tick cooldown; roll per 200 ticks, every 20 ticks inside 2 × personal space; radius ≤ 128 | 5203-5215 | 5354-5356 |
| Threat display one track, cooldown 200-400 ticks (start value) | 5227-5234 | 5357-5361 |
| Flee or stand, retreat at > 2 × threat; aggressive mood | 5251-5257 | 5362-5364 |
| Personal space radii (start values, "Playtests tune the radii") | 5261-5272 | 5363 |
| Lost sight → last seen spot; flee `AVOID_TARGET` 100-200 ticks, point 16 blocks away, sprint inside 7, speeds 1.25 and 1.4, re-pick every 20 ticks | 5279-5283 | 5366 |
| Taming, commands (follow 7/2/teleport 18) | 5285-5301 | 5367-5372 |
| Roar fear: "a tag, a config value and a tick event, never a goal replacement" | 5309-5314 | 5373 |
| Dilophosaurus spit: 10 blocks, 20 ticks LOS | 5316-5324 | 5374 |
View-cone degrees: no value in BL (key listed BL:584; value UNCONFIRMED/not set).

### F2.7 (BL:5423-5429): hyper intelligence "opens doors, takes items from chests and detects unpowered fences"; no path-cost rule for doors.

### F3.1 fences (BL:5522-5827): F27 "Mobs path around wires and posts (always blocked nodes)"; "Remove the open-node exception" (5594); "Delete `allNeedsAtZero` from `FenceAwareNodeEvaluator`" (5689); T. rex break as SBL behaviour (5687); hyper-intelligent climb-out reads `FENCE_IS_LIVE` (5690); GameTests 5792-5793, 5822.

### F4.2 vehicles: no animal-reaction task beyond D75 push/hurt and detection "vehicle" = loud act 85 % (BL:5208).

### BH.1 (BL:6577-6711)
| Task | Line | Open |
|---|---|---|
| Profile park, Load A, Load B; "Nobody has profiled 26.2"; SBL profiler + herd timings | 6600-6607 | — |
| JFR events for herd tick (D415); spark (D417); worst ticks via `/tick query` | 6608-6610 | D323 pending |
| Measure D297-D299 inputs: search time and nodes per search per species, repath spikes | 6611-6614 | — |
| Slow-work intervals class: needs 20, group join 40/200, grazing 40 (est.), water 60 (est.), fence 100 (est.), reputation 24,000 | 6619-6630 | estimates |
| Distance band: 20-tick sensor, 0 within 64, 1 within 128, 2 beyond; target/threat/fence → band 0; `scanRate(e -> base + band × base + (id & 15))`; idle `cooldownFor` grows (100 ticks at band 2, estimate) | 6632-6640 | gap "(proposal, lead decides, D326)" 6637; "Open: a simpler alternative rule ... The task plan picks one." 6641 |
| Server safety: level unload clears per-level maps; no static Entity; only two vanilla-hook exceptions (F2.5 collide filter, F2.1 part query); 8 pending units per tick (estimate) | 6643-6653 | — |
| Fast-path switches (off, compare, JVM break) for part index, column cache, need-search sleep, bone masks | 6655-6661 | — |
| Out of scope: "Pathfinding on a thread pool. Measure first."; presized visited set mixin unless Brachiosaurus test shows lag | 6686-6690 | — |
| Acceptance: player 200 blocks away → needs, stamina, growth normal rate | 6701 | — |

---

## 3. BUILT (code today; graphify-checked; nothing run)

### Brain (`J/entity/dinosaur/Dinosaur.java`, 2,028 lines)
- Uses only SBL's default 3 groups: core (`getAlwaysRunningBehaviours` :1190), idle (`getIdleBehaviours` :1211), fight (`getFightingBehaviours` :1259). No custom activities, no `SmartBrainSchedule`, no `getAdditionalTasks` (grep: none in `common`). The F2.0 10-rung ladder does not exist.
- **Sensors (5)**, `getSensors` :1159-1185: `NearestWaterSourceSensor` radius 20; `NearestFeederSensor` radius 20; SBL `NearbyLivingEntitySensor` (default); SBL `NearestItemSensor` radius `FOOD_ITEM_RANGE`; SBL `NearbyBlocksSensor` radius 10 for electric fences while starving, `scanRate` = `scan.fence_sensor_interval_ticks` (CR:58, default 20). No hurt-by sensor, no start offsets, no `onlyScanIf` (BL:4736 says same). `NearbyDinosaurSensor` (`J/.../ai/sensor/NearbyDinosaurSensor.java`, 80 lines) is registered (`J/registry/SensorTypesInit.java:26`) but not in `getSensors`.
- **Core behaviours (10)**, :1191-1205: `DinosaurLookAtTarget`, `MoveToWalkTarget`, `SetHunting`, `SetWalkTargetToWaterSource` (close-enough 3), `WalkToNearestFeeder`, `SetWalkTargetToFoodItem`, SBL `FollowParent`, `JoinGroup` (cooldown 40 groupless / 200 in group, radius 24 + 2 × width; SOC/JoinGroup.java:39-71), `ThreatDisplay(34)`, `FollowFormation`.
- **Idle**: one `FirstApplicableBehaviour` with 10 children (:1213-1254): `Drink(100)`, `EatFromMeatFeeder(20)`, `Eat(69)`, `Rest(69)`, `GettingUpFromRestBehaviour(69)`, `SoloHuntingBehaviour`, `SoloHuntRoamBehaviour` (radius 40, 7), `ChallengeGroupLeader`, `LeaderJourney`, `SetRandomWalkTarget` (10, 4) for groupless.
- **Fight (4)**, :1260-1268: `InvalidateAttackTarget` (creative/dead only, no stamina rule), `SetWalkTargetToAttackTarget` speed 1.5, `BreakFenceBehaviour(20)`, `AnimatableMeleeAttack(20)`.
- **Memories**: 40 custom types in `J/registry/MemoryModuleTypeInit.java:27-129` (feeding 8, mood/turf 5, need flags 13, discovery/hunting 5, group 5, `BRAIN_OVERRIDE` 1, breeding 7 counting list types, `PLAYER_REPUTATION`). None has an expiry or codec there.
- **Scoring/selection code**: no utility scorer. Only `ContextSteering` scores headings (SOC/ContextSteering.java: 12 headings :16, `HYSTERESIS = 0.05` :34, `STOP_SCORE = -0.3` :39, `DANGER_BLOCKED_FAR 0.5` :41, `TURN_COST_PER_DEGREE 0.002` :21). `DinoNeedsUtils.getThreatScore` per BL:4500.

### Navigation and movement (4 custom control classes)
| Class | File:line | One line |
|---|---|---|
| `FenceAwareNavigation` extends `GroundPathNavigation` | `J/entity/dinosaur/ai/util/FenceAwareNavigation.java:10-21` | overrides only `createPathFinder`; **`setCanPassDoors(true)`** :19; no arrival/sweep/stuck override |
| `FenceAwareNodeEvaluator` extends `WalkNodeEvaluator` | `J/.../ai/util/FenceAwareNodeEvaluator.java:52-121` | fences = `FENCE` unless `allNeedsAtZero` → `OPEN` (:108-111); cliff rim → `DAMAGING_IN_NEIGHBOR` malus 8, no-ground → `BLOCKED` (P12c, :88-93); `BodyFit.PathProbe` box test → `BLOCKED` (:94-95). No water-cost override |
| `HerdMoveControl` extends `MoveControl` | SOC/HerdMoveControl.java:76 (1,306 lines) | modes stop/steer/path/unstack/side-step; guard 0.6 ahead (:81); evaluate every 2 ticks (:116); `PATH_HOLD_TICKS 20` (:128); box refresh 100 (:120) |
| `DinoBodyRotationControl` extends `BodyRotationControl` | `J/entity/dinosaur/DinoBodyRotationControl.java` (34 lines) | eased body yaw (P12b) |
| Turning | `Dinosaur.java:279` `MAX_TURN_PER_TICK = 10F`; `setYRot` eased via `TurnEasing.yawStep` :1095-1108 | no speed-dependent turn gate (D346 not built) |
| Look | no custom `LookControl`; `getMaxHeadYRot` 2, `getHeadRotSpeed` 2 (:1062-1069) | — |
| Step height | `Attributes.STEP_HEIGHT, 1.0D` (:1622); `FOLLOW_RANGE 35` (:1615) | F2.5 per-species step not built |
| Speeds | `GroundSpeed` (SOC, 106 lines) quadratic law; `JourneyPolicy` speeds 0.8 (:112, :138), wait 0.6 (:179); `FollowFormation.GRAZE_SPEED 0.6` (:51) | — |

### Herd and leader code (SOC: 32 files, about 8,150 lines)
Largest: `HerdMoveControl` 1,306; `DinoGroup` 1,052; `FollowFormation` 681; `JourneyPolicy` 499; `HerdLeading` 498; `BodyFit` 496; `HerdBodies` 342; `ContextSteering` 301; `HerdDebugVisuals` 265; `HerdSpacing` 253; `LeaderJourney` 234; `LeaderTrail` 213 (capacity 128, :14); `TravelOrder` 190; `GroundSupport` 182; `GroupManager` 170. Others: `HerdNeeds`, `LargeCarnivoreFight`, `ClearanceBox`, `JoinGroup`, `HerdArea`, `GroundSpeed`, `ChallengeGroupLeader`, `TurnEasing`, `GrazeSchedule`, `FallbackBudget`, `DebugShapes`, `Dominance`, `RunGait`, `TickTimer`, `ProgressMonitor`, `HerdTimings`, `HerdState`. Journey constants `JourneyPolicy.java:107-229` (journeys every 2,400 + up to 3,600 ticks, 156-314 blocks, legs 24, max height diff 8, wait 200, short rest 400, stamina 0.75).

### Stuck, budgets, time-slicing
- Stuck: `ProgressMonitor` `WINDOW_TICKS 40`, `MIN_PROGRESS 0.5` (SOC/ProgressMonitor.java:13-14); `FollowFormation.isStuck/stuck` :584-596; all-headings-masked 10 ticks (FollowFormation.java:75-76); `ContextSteering.MAX_WAIT_TICKS = 4 × 40` (:92). Stuck → fallback path only for herd followers; no ladder, no snap.
- `FallbackBudget` `PER_TICK 2`, `COOLDOWN_TICKS 60` (SOC/FallbackBudget.java:15-16); drops a member that stops asking (:9-11).
- `DinoGroup.MAX_EVALUATIONS_PER_TICK 10` (:57); `HerdMoveControl.EVALUATE_EVERY_TICKS 2` (:116). These are the only per-tick caps. No `ai.path_budget_per_tick`, no distance band, no LOD (CR has no `ai.*` key).
- Timing: `TickTimer` 600-tick window (SOC/TickTimer.java:10), `HerdTimings` recorded at FollowFormation.java:170, HerdLeading.java:86, HerdMoveControl.java:767; shown by Debug Stick (`J/item/DebugStick.java:100`).
- Swim: none. `IS_SWIMMING_STATE` synced flag (Dinosaur.java:268); no float/swim behaviour (no `FloatToSurface`/`setCanFloat` in `common`). BL:3680 says animals sink and drown.
- Groups are not saved: `GroupManager` weak-key map (SOC/GroupManager.java:19-31); no `SavedData` in SOC.
- Debug visuals: `HerdDebugVisuals` 4 layers (steering, travel, graze, clearance/path nodes), every 5 ticks, view range 128, ≤ 600 particles per draw (SOC/HerdDebugVisuals.java:54-58); toggled by Debug Stick off-hand use (DebugStick.java:37-60); sneak-use toggles tight spacing.

### Tests (counted by `@Test`/`@ParameterizedTest` annotations; pass state UNCONFIRMED, nothing run)
- Unit, SOC: 21 files, 316 tests — DinoGroupTest 45, JourneyPolicyTest 49, ContextSteeringTest 29, HerdSpacingTest 24, HerdBodiesTest 22, TravelOrderTest 20, GroundSupportTest 15, ClearanceBoxTest 14, GroupManagerTest 12, HerdAreaTest 12, LeaderTrailTest 11, DominanceTest 9, GrazeScheduleTest 7, GroundSpeedTest 7, HerdNeedsTest 7, RunGaitTest 7, TurnEasingTest 7, FallbackBudgetTest 6, ProgressMonitorTest 6, TickTimerTest 4, DebugShapesTest 3 (`common/src/test/java/net/dumbcode/projectnublar/entity/dinosaur/ai/behavior/social/`). Also `DinoNeedsUtilsTest` 7, `SleepWindowTest` 4, `StartleWatchTest` 7, `MovementGaitTest` 22.
- GameTests registered in `J/gametest/GameTestInit.java`: `HerdGameTests` 26 (`J/gametest/HerdGameTests.java`, 1,985 lines), of which 15 are herd movement/group (five/twenty form one herd, stronger newcomer, dead member ×2, twenty beside leftover, grazing holds hard minimum, grazing stays put, small leader keeps graze, stacked separate, travels along trail :788, crosses forest :817, passes corridor :857, never enters low gap :898, skirts water :951), 1 scale, 10 species/needs. `DinosaurNeedGameTests` 5, `DinosaurSaveGameTests` 4.
- Fabric client GameTests: `GallimimusHerdClientGameTest` (314 lines), `VelociraptorClientGameTest` (96 lines) in `fabric/src/main/java/net/dumbcode/projectnublar/clientgametest/`.
- No maze, determinism, seeded-replay or soak test found.

### TODO(BUG)/TODO(DEAD) in AI areas
| Marker | File:line | Gist |
|---|---|---|
| DEAD | Dinosaur.java:1214 | Panic behaviour commented out |
| DEAD | ai/behavior/action/ThreatDisplay.java:16 | says "commented out of Dinosaur.getCoreTasks()", but it is wired at Dinosaur.java:1204 (stale marker) |
| DEAD | ai/behavior/action/IdleAnimationBehaviour.java:7 | not wired |
| DEAD | SOC/LargeCarnivoreFight.java:18; ai/task/StartTurfWar.java:19; ai/task/SetMateFromNearbyDinosaurs.java:20 | not wired |
| DEAD | Dinosaur.java:1415; `J/registry/MemoryModuleTypeInit.java:108` | social drain branch; `BRAIN_OVERRIDE` |
| BUG | Dinosaur.java:1672 | `PLAYER_REPUTATION` never populated |
| BUG | Dinosaur.java:1300; `J/util/DinoNeedsUtils.java:207`, :388 | social drain never runs; `isSociallyDrained` reads stamina |
| BUG | HerbivoreDinosaur.java:13; Dilophosaurus/Velociraptor/Triceratops `canTarget` (:58, :53, :56) | ignore super result |
| BUG | CarnivoreDinosaur.java:64 | `||` vs `&&` |
| BUG | Dinosaur.java:404, 844, 986, 1373, 1655, 1715, 1724, 1883; PartEntity.java:185, 256 | non-AI or part/save faults listed for completeness |

---

## 4. OPEN (plans mark open, undecided, deferred or "set in playtest/task plan")

| Item | Mark | Where |
|---|---|---|
| M2 package order | "proposal, lead decides" | BL:2950 |
| D14 speed by body size | Blocked, "not decided" | BL:7152 |
| D292 per-species walk/run/switch speeds | "value open, lead decides" | BL:7524, 568, 3930; SDR:58-60 |
| D411 walk-run band width | "value open, lead decides with D292" | BL:3936 |
| D297 path budget by node cost | pending | BL:4579, 7536 |
| D298 short repair path | pending | BL:4581, 7537 |
| D299 cube skip | pending | BL:7538 |
| D323 peak-tick method | pending | BL:6610, 7602; PB:73 |
| D326 hysteresis on distance switches | pending | BL:3523, 6637, 7605 |
| D328 IK skip off-screen | pending | BL:3544, 7607 |
| BH.1 distance-band rule choice | "Open ... The task plan picks one." | BL:6641 |
| `ai.path_budget_per_tick` | 4 "(estimate)" | BL:4659 |
| `needs.sensor_budget_blocks` | "set in the task plan" | BL:4658 |
| Fire avoidance radius | "value open, lead decides" | BL:4558, D322 |
| Fire check design | "The task plan picks the design." | BL:4588 |
| Hunt cooldown 120 s | proposal, lead decides | BL:4657; FS:1967 |
| Stress start values | proposal, lead decides | BL:4442-4449 |
| Idle weights, sit/greet cooldowns, call jitter, idle graze hunger, sniff/yawn shifts | proposal, lead decides | BL:3085, 3112, 3155, 3255-3262 |
| Shared-feeder 6,000-tick test | proposal, lead decides | BL:3348, 4726 |
| Baby nap values | "values in the task plan" | BL:3074 |
| Carnivore roam radius | "config value in the task plan" | BL:4899 |
| Arrival margin for D478 test | "within a margin the task plan sets" | BL:5101 |
| Dominance weights/cooldown/margin | "(estimate)" | BL:4952 |
| Pack slot angles, radius 6, 60 ticks, 20-tick step | "(estimates)" | BL:4966-4968 |
| Herd perf budgets | "(estimates, profile in the PR)" | BL:5111-5114 |
| Slow-work intervals grazing 40, water 60, fence 100 | "(estimate)" | BL:6627-6629 |
| Idle cooldown at band 2 = 100 ticks | "estimate" | BL:6640 |
| 8 pending units per tick | "(estimate)" | BL:6652 |
| Personal-space radii, detection levels, trust | "Playtests tune" | BL:5272; FS:3100 |
| Wade share 0.55, wade speed 90 %, body pose caps | "tuned in game" | BL:3430, 3434, 3587 |
| Spot expiry 3 days | "start value, tuned in game" | BL:4613 |
| Stress step, need rates, windows, limp line | "tuned in playtest" | D161, D258-D261, D98, D92 |
| In-line pitch, leaf mode | "per-species config, tuned in playtest" | HM:133, 603 |
| Tracking ranges per species | proposal, lead decides | BL:589 |
| Company "near" 16 blocks | proposal, lead decides | FS:1727 |
| Velociraptor leader-only warning; herd settles one at a time; small herd easily startled; no two mates same act same tick; carnivore look after notice | proposal, lead decides | FS:1789, 1850, 1851, 1862, 1863 |
| Play (young chase) | proposal, lead decides | FS:1626 (BL:3021, 3080 lists it as in scope) |
| View-cone degrees | key listed, no value | BL:584 (value not set) |
| HM open items: neck reach IK; 26.2 path-following check | open | HM:943-950; risk R1 HM:906 |
| HM risks untested: R3 updater fight, R4 capsule/corner tuning in forests | "Untested" | HM:908-909 |
| Deferred after Beta: turn lean (D337), turf wars, false eggs, crouch before pounce, breeding cap, leaves cost 8 when desperate, leader fight chase (HS 32), leader water/food detour on journey, scent, home territory, movement-based vision, taming by stun, shelter search, flight/aquatic | Not in Beta | BL:4763-4773, 5190-5195, 3235-3245, 4383-4387, 6848; FS:1516-1525 |
| BH.1 out of scope: thread-pool pathfinding ("Measure first"), presized visited set | out of scope | BL:6688-6690 |

---

## 5. SILENT check (present/absent in the plans)

| Topic | Verdict | Lines |
|---|---|---|
| Large-body clearance in path search | PRESENT | BL:3424, 4859-4862, 4880-4882, 4910-4915; HM:382-453, 613-620 |
| Turning radius / turn-in-place limits | PRESENT (rule, no body turn-rate number decided) | BL:4863-4865 (D346); BL:3517 (30°/tick to target, start value); BL:4537 (15°/tick drink); HM:455-474 (source values only, HM:626-628) |
| Path request budgets, queues, time-slicing | PRESENT | BL:4578-4580 (budget 4 est., queue next tick, D297); 4881; 4908; 4883-4884; HS:158, 189 (2 fallback per herd per tick, 60-tick cooldown); HS:121 (10 evaluations per herd per tick) |
| Asynchronous pathfinding | PRESENT only as out of scope | BL:6688 "Pathfinding on a thread pool. Measure first."; D425 (Async mod pack guide) BL:7731 |
| Hierarchical or cached paths | ABSENT (no path cache, no hierarchy). Only per-search column cache BL:4910-4912 and failed-target ring 4598 | — |
| Behaviour when no path exists | PRESENT | BL:4595-4607 (backoff, failed ring), 4617 (trek hop), 3437 (water retry), 4908 (throttled), 4972 (unreachable pack slots); HM:486 (accept clipping) |
| Stuck detection and recovery | PRESENT | BL:4866-4867, 4919-4927, D387, D388, D298; HM:561-579; HS:153-158 |
| Local avoidance between animals of different sizes | PARTIAL: herd capsules and inter-herd step-aside (BL:4874-4879, 4889), mixed-size feeding spots (3131-3132), graze spots avoid other species (4942). No general rule for different-species animals passing each other outside feeding | — |
| Swimming and water crossing | PRESENT | BL:3425-3439 (D291, D382-D384); FS:1584-1590 |
| Climbing, stepping and drops | PRESENT | BL:4913-4914, 4924, 4841 (drop limit 3), 4785 (P12c), 3436, 5124; F26 wire climb BL:5593 |
| Doors, gates, fences in path costs | Fences PRESENT (F27 BL:5594, 5635, 5689). Gates: not in Beta (BL:6846). Doors: ABSENT as a path rule; only "opens doors" for hyper intelligence (BL:5424; FS:1791, 3136) |
| Perception model and update rates | PRESENT: sight 20-tick sensor, cone, cached LOS; sound 40-tick cooldown; rolls 200/20 ticks (BL:5203-5215); threat box every 20 ticks (4487); smell ABSENT by decision (D16). Cone angle values ABSENT |
| Memory expiry | PRESENT | BL:4465, 4508, 4534 (6,000), 4585 (24,000), 4598 (600), 4613, 5213, 5280 (100-200), 4482 (200) |
| AI LOD by distance to players | PRESENT | BL:6632-6641 (D326 pending, alternative open); visual LOD 3538-3544, 3522 |
| AI when chunks unloaded / player far | PRESENT | BL:117, 159-161, 6586, 6701; D467 (BL:7794); claims end on unload 3140, 3152; loaded legs 4795 |
| Decision re-evaluation rate and hysteresis | PARTIAL: band hysteresis (3039, 4434, 3184), distance-switch hysteresis pending (D326), JBP:298-299 choice margin. Activity re-evaluation rate: only "no per-tick polling" (2997). No activity-switch hysteresis rule | — |
| Group panic / alarm spread | PRESENT | BL:4934-4942; D63 |
| Predator hunt tactics | PRESENT | BL:4961-4985, 4467-4475, 4624-4632 |
| AI debug tooling (score tables, overlays) | PARTIAL: Debug Stick readout (3118-3119, 3476-3478), spacing message (4890), journey log (4845), body-pose debug view (3591), JFR/spark (6608-6609). Herd debug visuals exist in code but no backlog task names them. Score tables: ABSENT |
| Automated AI and pathfinding tests | PRESENT as GameTests per acceptance (corridor 5103, doorway 5107, 1-wide gap 3624, forest canopy 5100), 72,000-tick healthy-state run (3324), median of 20 runs (3365). Mazes, determinism, seeded replay: ABSENT |
| Per-tick time budget on player hardware | PRESENT | BL:118, 4566-4567, 4716, 5111-5114, 6604-6606; PB:5-16 |
| Save/load of AI state | PARTIAL: cooldown memory with codec (4465), remembered spots survive reload (4703), dominance from saved values (4951), sleep offset saved (3073), parent UUIDs (5157), NBT version + D391 round-trip (6593-6594). Group/herd/journey persistence: ABSENT |

---

## 6. CONSTRAINTS that bind any proposal (quoted)

### Lead's standing rules found in plans
| Rule | Quote | Where |
|---|---|---|
| No new dependency (when JDK/MC has it) | "No new dependency when the JDK or Minecraft has the function." | BL:100 |
| Own code on library hooks, no forks | "Write Nublar code only where no hook exists ... Build it on the library's base classes ... Do not fork a library." | BL:112 |
| Clean-room specs | "They are clean-room specifications. Build each from its description only." | BL:194 |
| No other-mod checks | "No optimization-mod test matrix: no agent, tester or lead runs Nublar beside another mod (D472). Prove a third-party interface with a GameTest or a source check." | BL:6684; D472 BL:7799 |
| Player-hardware targets | "The targets are Mojang's minimum and recommended Java PCs, never a developer's own PC." | BL:118; PB:7 |
| Numbers not invented; tuned values are config | BL:54, 57 | — |
| Speeds/values tuned in game | "Start share: 0.55 of the body height, tuned in game." / "start 90 %, tuned in game" | BL:3430, 3434, 3587, 4613. A rule "speeds calibrated in game, not from science": ABSENT as plan text |
| Never design for a missing clip | "Acts with a missing clip drop out of the pool until the Art list row is Done. Never play another species' clip." | BL:3084; HM:164; "No stand-ins" BL:63-66; `.claude/rules/animations.md` |
| Herds first | BL:2948, 4368, 4932 | — |
| Don't infer from silence; smallest commitment | "Do not infer the answer from silence ... Build the version with the smallest gameplay commitment. Put any value behind a config key." | BL:233-234 |
| Not-decided items stay closed | "Do not open again, unprompted, the decisions that the lead marked 'not decided'" | BL:59 |
| Don't write a pathfinder | "Keep it. Do not write a pathfinder." | HS:151 |
| No ORCA by default | "Use them only if capsule separation oscillates head-on" | HM:519 |
| Cuboid models only | ABSENT in BL/FS/HM (memory-file rule only) | — |

### Complexity and cost limits (coordinator addition)
| Quote | Where |
|---|---|
| "Keep the code as simple, well formatted, clean, documented and readable as possible." | BL:99 |
| "Keep the codebase as light as feasibly possible ... No speculative abstractions. No utility layer for one caller. ... Measure before you optimize, but never leave known per-tick waste." | BL:100 |
| "Review your own work as an adversary does. Do not add or remove code only for the sake of it." | BL:101 |
| "Do not copy library code. Do not write a second version of a library feature." | BL:107 |
| "Gate sensors with `onlyScanIf` and set a scan rate per entity. No always-on block scan." | BL:109 |
| Three rules: static geometry; "One network object runs each power grid"; "Work happens only on change." | BL:113-116 |
| "Server gates for one paddock use half the tick budget: under 25 ms." | BL:118 |
| Activity start/stop "built on memories, with no per-tick polling" | BL:2997 |
| Band change "writes or clears ... once, never each tick" | BL:3034 |
| Contentment "Update on change. Never each tick." | BL:3178 |
| Claims "No per-tick scan." | BL:3141, 4576 |
| Shared scan "under 1,000 reads, under 0.1 ms, no aligned spike" | BL:4567 |
| "A search runs at most 6 path tests." | BL:4605 |
| "At most one large-species path per herd per tick." | BL:4881; HM:137 |
| "A second new search in the same tick after a failure returns no path" | BL:4908 |
| Herd AI "under 1 ms on average, under 5 ms in any tick"; Load A 2-3 ms; Load B 9-15 ms | BL:5112-5114; HS:187-188 |
| Engineering rules: `JoinGroup` "runs no entity query of its own"; typed queries; "No log call in a per-tick or per-entity path." | BL:4988-4990 |
| D431 ring: "keep it only if it removes code" | BL:4974 |
| Slow-work intervals: "One class holds every slow-work interval." | BL:6621 |
| "No tick mixin on a vanilla base class and no global per-entity hook." (two exceptions, profiled) | BL:6648-6650 |
| Fast-path switches: off, compare, JVM break | BL:6655-6661 |
| Out of scope: thread-pool pathfinding "Measure first"; mixin "unless the Brachiosaurus test on 26.2 shows lag" | BL:6688-6690; D70 BL:7213 |
| D297/D298/D299 defaults: keep simple until the BH.1 profile measures | BL:7536-7538 |
| D415: "no home-made timer" (JFR) | BL:6608 |
| Roar fear: "a tag, a config value and a tick event, never a goal replacement" | BL:5314 |
| JBP: "Measure before and after optimising ... revert a change with no gain." "no streams, boxing, varargs calls or `Optional`" in tick paths; "no block or entity scans that a cache, event or interval can replace" | JBP:247-252 |
| JBP brain rules: one scale for scores; "The current choice keeps a margin (hysteresis)"; tick paths follow Performance rules | JBP:296-300 |
| JBP: "YAGNI: no speculative abstraction, feature or extension point." "add none [dependencies] without a reason" | JBP:311-315 |
| Packets/payload limits; sync on change | BL:120-121, 3035, 3185 |

---

## 7. Contradictions

| # | Conflict | Lines |
|---|---|---|
| 1 | Plans cite old code paths `J/entity/ai/behaviour/social/*`, `entity/ai/FenceAwareNavigation.java`; code is at `J/entity/dinosaur/ai/behavior/social/` and `J/entity/dinosaur/ai/util/` | BL:4749; HM:396, 430, 472, 590; HS:162 vs SOC |
| 2 | Pushing: "Vanilla pushing keeps bodies apart" (decided) vs HM capsule rule "No pushing ... Do not rely on vanilla pushing" | BL:4832; HS:143 vs HM:518 |
| 3 | Stuck window: BL F2.5 plans 60 counted ticks, 2-block reset; HS and code use 40 ticks, 0.5 blocks | BL:4919-4923 vs HS:156; ProgressMonitor.java:13-14 |
| 4 | Stuck ladder content: HM 5 rungs (skip node, repath with cost, reverse, follower leave slot, snap) vs BL rung "8 directions ... walk 60 ticks" then snap; BL never lists HM rungs 1-4 | HM:567-573 vs BL:4866-4867, 4924-4927 |
| 5 | Herd AI 5 ms: BL "under 5 ms in any tick" for 20 animals vs HM "about 5 ms" average at Load B (100) | BL:5114 vs HM:815 |
| 6 | Fence sensor interval: CR/code 20 ticks vs BH.1 slow-work 100 ticks (estimate) | CR:58, Dinosaur.java:1172 vs BL:6629 |
| 7 | Doors: code lets every dinosaur path through doors (`setCanPassDoors(true)`); plans give door use to hyper intelligence only, no path rule | FenceAwareNavigation.java:19 vs BL:5424; FS:1791 |
| 8 | Fences in paths: code opens fence nodes when `allNeedsAtZero`; F3.1 parity F27 says always blocked and deletes it | FenceAwareNodeEvaluator.java:108 vs BL:5594, 5689 |
| 9 | ThreatDisplay marker says unwired; code wires it in core | ThreatDisplay.java:16 vs Dinosaur.java:1204 |
| 10 | Turning: F2.3 acceptance "A T. rex that turns hard on the spot" vs D346 "No turning on the spot" | BL:4307 vs BL:4865, 7632 |
| 11 | Species speeds: FS routine tables give speeds (T. rex 0.50, raptor 0.65, Dilophosaurus 0.55, Triceratops 0.35, Brachiosaurus 0.25, Gallimimus 0.75) while D292 per-species speeds are "value open" and the default is shared body speeds | FS:1772, 1787, 1804, 1821, 1837, 1855 vs BL:7524 |
| 12 | Herd area: BL "Gallimimus: 14.4 blocks for 5" (radius formula) vs FS "14.4 blocks across for 5 animals" (diameter wording) — UNCONFIRMED which is meant | BL:4807 vs FS:1846 |
| 13 | D419 (far-paddock check with ServerCore) answered, then replaced by D472; row still reads "Accepted as drafted" | BL:7725 vs 7799 |
| 14 | PB gate line numbers are from 2026-10-25 (e.g. "4457" herd AI) and no longer match BL (now 5114) | PB:62-69, 107 |
| 15 | RC (2026-10-10) defaults superseded by later lead answers: H3 hurt-place cost 2,400 ticks (now 24,000, D61); P1 Dilophosaurus hunts alone (now pack, D54); P4 "At most 3 eat at once" (now spot model, BL:3368); P6/P7 `territory_radius` (removed, D166); company "+1 per step" (now +2, D265); H2 ambush near "a scent trail" (no scent, D16) | RC:295, 298, 300-301, 319-320, 332 |
| 16 | Code brain vs plan: 3 SBL groups and a `FirstApplicableBehaviour` idle vs the 10-activity ladder; no stamina invalidate in fight; no hurt sensor; Panic dead | Dinosaur.java:1190-1268 vs BL:2996, 4470, 4736 |
| 17 | `HerdSpacingTest` count: HM says 22 circle tests; code has 24 | HM:520, 925 vs HerdSpacingTest.java |
| 18 | Report R3 (Multipart hybrid) leg IK "Full IK within 16 blocks, none past 32"; superseded by D393 (32/48/64) | reports/Multipart hitbox hybrid design.md (per subagent, ~585) vs BL:3538-3542 |

---

## 8. Existing complexity (counts only)

| Measure | Count | Where |
|---|---|---|
| Largest AI-area classes (lines) | Dinosaur 2,028; HerdMoveControl 1,306; DinoGroup 1,052; FollowFormation 681; JourneyPolicy 499; HerdLeading 498; BodyFit 496 | see section 3 |
| Herd package | 32 files, about 8,150 lines | SOC |
| Longest methods (heuristic brace count, approximate) | `FollowFormation.graze` 115 (:408); `HerdMoveControl.moveToward` 98 (:800); `HerdLeading.travel` 97 (:152); `HerdMoveControl.evaluate` 88 (:910); `HerdMoveControl.tick` 83 (:686); `FollowFormation.travel` 83 (:231); `Dinosaur.processNewDay` 63 (:1457); `LargeCarnivoreFight.tick` 57 (:65) | — |
| Brain | 5 sensors; 10 core behaviours; 10 idle children in one `FirstApplicableBehaviour`; 4 fight behaviours; 3 SBL activity groups | Dinosaur.java:1159-1268 |
| Custom memory types | 40 | MemoryModuleTypeInit.java |
| Custom navigation classes | 2 (`FenceAwareNavigation` 22 lines, `FenceAwareNodeEvaluator` 121 lines); plus 2 controls (`HerdMoveControl`, `DinoBodyRotationControl` 34) | — |
| Herd constants | HerdMoveControl 28 primitive `static final` constants (:79-185); JourneyPolicy 33 (:107-229); ContextSteering 18 (:16-92) | — |
| Tests | 316 unit tests in 21 SOC files; 26 + 5 + 4 server GameTests; 2 dinosaur client GameTests | section 3 |
| Plan scale (see below) | F2.0 activity ladder 10 rungs; F2.5 part A 29 checklist items (BL:4852-4927); F2.4 config table 24 rows (BL:4640-4665); F2.0 config table 35 rows (BL:3249-3285) | — |

---

## 9. Earlier reports: verdicts already on record (read by a Sonnet subagent by keyword and line range; spot lines, not every line read)

Report paths: `reports/<name>.md`; R8 = `research_notes/Agent quality rules beyond Minecraft/professional_game_engineering.md`.

| Topic | Verdict on record | Where |
|---|---|---|
| Hybrid A* | REJECTED ("50 to 300 ms per replan ... Use only the corner-only heading test") | Multipart hitbox hybrid design.md:275, 398 |
| HAA* hierarchy | REJECTED ("Described for static maps. Minecraft terrain changes.") | Multipart hitbox hybrid design.md:400 |
| ORCA / RVO2 | REJECTED by default (assume discs) | Multipart hitbox hybrid design.md:399; HM:519 |
| Navmesh per size class | "already native: one clearance threshold per size class in the node evaluator" | Multipart hitbox hybrid design.md:401 |
| Thread-pool pathfinding | DEFERRED B25.10 "Measure first" | Reference mod survey for Beta.md:368 |
| Brain dormancy / tick-skip | REJECTED; keep S25/T9 distance band | Entity AI and behaviour comparison.md:375 (C19); Optimization and tech mod survey for Beta.md:759-775 (T9) |
| Velocity flocking; followers copy leader target | DROPPED B26.4, B26.5 | Reference mod survey for Beta.md:376-380 |
| JC3 herd goal 3/8/16; straight-line climber walk | DROPPED B26.13, B26.11 | JurassiCraft 3 survey for Beta.md:492-494 |
| JC3 vanilla-goal architecture | "Do not take the vanilla-goal architecture" | JurassiCraft 3 survey for Beta.md:192-204 |
| Morale flee for small pack | DEFERRED B18.9 | Entity AI and behaviour comparison.md:355 |
| Path budget 4 per tick, queue, back-off cap 400 | S8 (cap later 600 per J6) | Reference mod survey for Beta.md:824-839; JurassiCraft 3 survey for Beta.md:393, 750-780 |
| Node cap 200, one failed search per tick, column cache, step height, 60-tick progress test | J16, J17 (in BL F2.5) | JurassiCraft 3 survey for Beta.md:976-1015 |
| Perception order (interest, range, FOV, then LOS), stagger; off-thread world access impossible | R8 recommends | R8:120, 242 |
| Path queue with short and long queues, per-tick cap; "do not cache paths" | R8 recommends | R8:103, 121 |
| Utility scores with commitment bonus; per-animal decision/score debug table | R8 recommends ([TOOL]) | R8:97-98, 114-116, 249 |
| AI LOD by ms budget (nanoTime), widen interval for farthest | R8 recommends; numbers "guess until profiled" | R8:122 |
| Determinism as a goal | REJECTED ("DOES NOT TRANSFER as a goal") | R8:160 |
| Seeded brain replay, save-reload identity, ms-per-tick threshold with N animals, queue-cap test | R8 recommends ([TEST]) | R8:191-192, 247 |
| Ice and Fire CE | flight stamina deferred to Release 2; Uranus path navigation not read | Ice and Fire CE and Jupiter review.md:71, 77 |
| Groups not saved ("re-form after a restart") | STATES | Entity AI and behaviour comparison.md:81 |

R8 items are not in any plan file today (UNCONFIRMED beyond keyword search): utility scoring, decision score table, short/long path queues, ms-budget LOD, seeded replay.
