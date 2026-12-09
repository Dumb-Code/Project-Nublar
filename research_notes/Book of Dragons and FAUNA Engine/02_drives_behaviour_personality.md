# Drives, behaviour and personality

FAUNA Engine 1.3 and Book of Dragons 1.4.2, Minecraft 1.21.1. Static, clean-room source study. The packed `bookofdragons.core` and licence/key-checking code were skipped. All gameplay examples are predictions from the supplied sources, without runtime measurements. All BoD data citations below are relative to `bod/data/bookofdragons/fauna/`. Java citations use filenames within the named package or host. “Inferred” identifies a predicted outcome or design judgement. Time is in simulation ticks unless marked as a count of evaluations. At 20 ticks/s, one Minecraft day is 24,000 ticks. (SteerTuning.java:28, DayCycle.java:8.)

## 1. System map

**From entity to feet.** The ten dragon bodies inherit `DragonBase`, which supplies the species nature. Construction applies species additions/removals, drops pursuits missing body capabilities, instantiates a separate drive, behaviour and handoff per selected recipe and builds the arbiter in recipe order. The body has to expose a halter for taming, arms for combat and a gullet for eating. The shared dragon builder enables taming, and the chassis defaults armed and eating to true. (DragonBase.java:93, DragonBase.java:233, DragonBase.java:378, FaunaProfile.java:66, FaunaBase.java:4630, Nature.java:93, Nature.java:173, Natures.java:144, FaunaMind.java:200, FaunaMind.java:308.)

**Tick order.** `customServerAiStep` → FAUNA ticker → enter species/trait/stat tuning scope → advance age and schedule → identity → senses → knowledge → reservoirs → score drives → pick holder and publish signals → start/brief/tick/debrief behaviour, elect ability and medium → run maneuver → route follower → steering → apply intent. A change of holder drops the previous behaviour. A behaviour can submit a direct destination or ask for a subject-relative maneuver. The route supplies an effective waypoint. Steering supplies a heading and fractional pace. The locomotion orchestrator consumes the cached intent, including species sprint permission and air pitch. (FaunaBase.java:647, FaunaTicker.java:75, Phase.java:3, FaunaTicker.java:115, FaunaTicker.java:156, FaunaMind.java:613, FaunaMind.java:1340, Verbs.java:44, Steering.java:91, FaunaBase.java:1685, FaunaBase.java:3173, DragonBase.java:538.)

### drive

- **Arousal** — combines warning pressures, anger and appetite inhibition. Arousal.java:7
- **BegDrive** — bids for an edible offer or a requested interaction with its holder. BegDrive.java:15
- **BidShape** — saturating need curves, sensory gates and trait interpolation. BidShape.java:5
- **BringDrive** — bids to find and deliver a gift, with an owner bond gate. BringDrive.java:3
- **BuckDrive** — assesses the unease caused by the current rider. BuckDrive.java:6
- **ComfortTuning** — declared defaults and coefficients for comfort (numerical ledger below). ComfortTuning.java:5
- **CommandDrive** — turns an accepted order and current listening into a bid. CommandDrive.java:5
- **Drive** — contract for scoring, occupying, subjects, reservoir release and outward wants. Drive.java:7
- **DriveContext** — read interface to individual, body, relations, places, gear and owner. DriveContext.java:16
- **Drives** — stable activity ordinals and host extension registry. Drives.java:7
- **DriveTuning** — declared defaults and coefficients for drive (numerical ledger below). DriveTuning.java:3
- **Election** — selects a target with incumbent retention. Election.java:8
- **EnmityDrive** — selects a nonritual enemy from anger and perceived menace. EnmityDrive.java:11
- **ExploreDrive** — weights fresh ground by energy. ExploreDrive.java:6
- **ForageDrive** — compares perceived morsels, appetite and looming bodies. ForageDrive.java:11
- **FriendDrive** — seeks a liked individual or answers a requested walk. FriendDrive.java:11
- **LoafDrive** — values a chest through belief about its opener. LoafDrive.java:13
- **Nearness** — distance discount with a nonzero far floor. Nearness.java:6
- **NoiseDrive** — weighs repeated unexplained sounds, including hunger-weighted meal cues. NoiseDrive.java:7
- **PackDrive** — turns company debt, distance and ties into a rejoin bid. PackDrive.java:14
- **PerchDrive** — weighs an owner's invitation to perch. PerchDrive.java:6
- **PilferDrive** — selects a held edible offer to steal or drives escape with loot. PilferDrive.java:12
- **PlayDrive** — selects a responding partner or plaything using contentment and temperament. PlayDrive.java:13
- **Presses** — clamped sum and strongest individual source of pressure. Presses.java:7 · nested Press (Presses.java:38)
- **PreyDrive** — weights hunger, provisioned food and an estimated quarry. PreyDrive.java:11
- **RescueDrive** — immediately bids for an unlocked owner rescue. RescueDrive.java:3
- **RestDrive** — balances debt, activity phase and safety. RestDrive.java:10
- **RivalDrive** — sums ritual pressure and remembers open disputes. RivalDrive.java:9
- **SniffDrive** — weighs the nearest calm unfamiliar responder. SniffDrive.java:14
- **SocialTuning** — declared defaults and coefficients for social (numerical ledger below). SocialTuning.java:7
- **SpaceDrive** — sums eligible crowd pressure and identifies its strongest source. SpaceDrive.java:10
- **SparDrive** — finds a requested eligible sparring partner. SparDrive.java:7
- **Stances** — outward social stance for the active drive. Stances.java:5
- **StuckDrive** — converts route failure pressure to an escape bid. StuckDrive.java:5
- **SurvivalTuning** — declared defaults and coefficients for survival (numerical ledger below). SurvivalTuning.java:5
- **ThreatDrive** — collects fear sources, social panic and enclosure danger. ThreatDrive.java:16
- **WanderDrive** — supplies the idle floor for the election. WanderDrive.java:3
- **WarnDrive** — anticipates the strongest fear, hostility or rivalry. WarnDrive.java:10

### behavior

- **AbilityElection** — derives a target, spent state, flight and commitment for the ability layer. AbilityElection.java:6
- **Behavior** — per-animal start, update and stop contract. Behavior.java:5
- **BehaviorTuning** — declared defaults and coefficients for behavior (numerical ledger below). BehaviorTuning.java:3
- **Bout** — opponent observations, size and recent-hit time. Bout.java:3
- **Bring** — picks up an offered gift and carries it to the owner. Bring.java:9
- **Buck** — alternates rearing and bolting under an unwelcome rider. Buck.java:9 · nested Rung (Buck.java:91)
- **Contest** — runs the display, duel and submission, recording a pair outcome. Contest.java:16 · nested Reason (Contest.java:384), Rung (Contest.java:391), Yield (Contest.java:399)
- **Duel** — pair-seeded encounter jitter and morale thresholds. Duel.java:7
- **Engage** — selects weapon, tracks commitment, closure and frustration, times strikes. Engage.java:16 · nested Weapon (Engage.java:526)
- **EngageTuning** — declared defaults and coefficients for engage (numerical ledger below). EngageTuning.java:3
- **Escort** — keeps company with one selected friend. Escort.java:10
- **Explore** — walks or flies exploratory legs with a directional bias. Explore.java:11
- **Fighter** — individual bravery, aggression, nervousness and energy for combat. Fighter.java:3
- **Fighting** — exposes target, weapon readiness and engagement state. Fighting.java:6
- **Flee** — keeps an escape heading away from a set of threat points. Flee.java:10
- **Forage** — approaches a pile and tries to take or consume the selected item. Forage.java:11
- **Hunt** — patrols, searches at the last estimate, or engages the selected target. Hunt.java:15
- **Investigate** — approaches a mystery sound and waits to complete a look. Investigate.java:9
- **Laddered** — names the current rung of a staged action. Laddered.java:3
- **Ladders** — registry of named stages in contests, crowding, bucking and pilfering. Ladders.java:11
- **Loaf** — mounts and sits on a chest or abandons the attempt. Loaf.java:10
- **MoveVerbs** — requests body movement, pursuit and social positioning. MoveVerbs.java:8
- **Obey** — returns to a stay post or follows the owner with catch-up and creep. Obey.java:13
- **Perch** — approaches an owner, lands and attempts to sit on them. Perch.java:12
- **Pilfer** — approaches the holder, takes food and escapes before eating. Pilfer.java:12 · nested Rung (Pilfer.java:79)
- **Play** — runs invitations, reciprocal chases, player tag and plaything interactions. Play.java:10 · nested Phase (Play.java:410)
- **Rejoin** — closes on the group's estimated centre. Rejoin.java:9
- **Rescue** — intercepts a falling owner and lands to release them. Rescue.java:13
- **Rest** — settles on a bed, beside packmates or at the current location. Rest.java:13
- **Roam** — samples candidate destinations and filters by terrain, bias and regard. Roam.java:12
- **Shoo** — steps off, warns and escalates if a crowder persists. Shoo.java:9 · nested Rung (Shoo.java:164)
- **Solicit** — approaches and looks at an individual within a selected standoff. Solicit.java:9
- **Spar** — displays and exchanges blows within a timed pair session. Spar.java:10
- **Unstick** — retries movement, changes medium and seeks an alternative. Unstick.java:6
- **Wander** — alternates a local destination with a herd-sensitive pause. Wander.java:12
- **Warn** — faces and displays toward the current warning subject. Warn.java:9

### nature

- **BringHandoff** — supplies the owner's location for delivery. BringHandoff.java:6
- **BuckHandoff** — supplies energy and whether the body has an air mode. BuckHandoff.java:7
- **ContestHandoff** — selects a rival, checks referee presence and records yield, exile or victory. ContestHandoff.java:20
- **EscortHandoff** — supplies the liked friend's identifier and estimated position. EscortHandoff.java:7
- **ExploreHandoff** — combines herd heading, territory, exile, reachability and social regard. ExploreHandoff.java:13
- **FightHandoff** — keeps the elected enemy and updates contact for hostile pursuit. FightHandoff.java:9
- **FleeHandoff** — passes the set of threat points and the leading threat. FleeHandoff.java:6
- **ForageHandoff** — selects a morsel, remembers the sought item and records a refusal. ForageHandoff.java:9
- **Handoff** — supplies behavioural inputs and reports results back to knowledge. Handoff.java:6
- **HandoffContext** — body, knowledge, combat, navigation and trait access for handoffs. HandoffContext.java:19
- **HuntHandoff** — keeps the prey target and supplies contact and targetless patrol context. HuntHandoff.java:10
- **InvestigateHandoff** — supplies the sound location and bravery-based dwell, clears or marks the sound. InvestigateHandoff.java:11
- **LoafHandoff** — keeps the chest and opener, removes the chest memory on failure. LoafHandoff.java:10
- **Nature** — per-entity pursuit/faculty factory and capability filtering. Nature.java:17 · nested Builder (Nature.java:152)
- **Natures** — standard, unrideable, grazer and optional catalogue recipes. Natures.java:68
- **ObeyHandoff** — supplies the owner, recorded post, crouch and safe drowsiness. ObeyHandoff.java:14
- **PerchHandoff** — supplies the invitation and declines it after failed attempts. PerchHandoff.java:8
- **PilferHandoff** — supplies an offer holder or the individual from whom loot was taken. PilferHandoff.java:10
- **PlayHandoff** — supplies partner, tag counters and roughness, then records a finished game. PlayHandoff.java:11
- **Pursuit** — one drive, behaviour, handoff and required capabilities. Pursuit.java:7
- **RejoinHandoff** — supplies the estimated centroid of eligible packmates. RejoinHandoff.java:6
- **RescueHandoff** — empty briefing hook, since the rescue behaviour queries the body directly. RescueHandoff.java:5
- **RestHandoff** — selects and confirms a bed and computes huddle distance. RestHandoff.java:15
- **ShooHandoff** — passes the strongest crowder, tolerance and radius, then records rebuff. ShooHandoff.java:12
- **SniffHandoff** — sets approach posture and records inspection after sufficient dwell. SniffHandoff.java:14
- **SolicitHandoff** — tracks a holder and adjusts standoff for an explicitly requested act. SolicitHandoff.java:14
- **SparHandoff** — briefs the sparring target with combat observations and blow count. SparHandoff.java:8
- **UnstickHandoff** — passes route failure and records the stuck location. UnstickHandoff.java:6
- **WanderHandoff** — supplies reachable range, flock heading and moving share. WanderHandoff.java:9
- **WarnHandoff** — selects the current warning subject and its estimate. WarnHandoff.java:7

### steer

- **Approach** — remembers approach distance for arrival slowdown. Approach.java:3
- **ContextRing** — angular interest, danger, temporal smoothing and heading selection. ContextRing.java:6
- **Flock** — separation, heading alignment and pull toward companions. Flock.java:10 · nested Mate (Flock.java:115), Neighbour (Flock.java:118)
- **Steering** — mixes terrain, risk, group and goal into motion intent. Steering.java:14
- **SteerTuning** — declared defaults and coefficients for steer (numerical ledger below). SteerTuning.java:6

### move

- **AsyncSolver** — worker pool, stale-job predicate and result delivery. AsyncSolver.java:12 · nested Delivery (AsyncSolver.java:84), Result (AsyncSolver.java:87)
- **Glide** — approach, turn and flare geometry for landing. Glide.java:6
- **ModeTransition** — named edges between locomotion media. ModeTransition.java:5
- **MoveTuning** — declared defaults and coefficients for move (numerical ledger below). MoveTuning.java:6
- **NavNode** — integer coordinates and locomotion medium. NavNode.java:7
- **NavPath** — ordered route steps, span and completion or partial progress. NavPath.java:6 · nested Outcome (NavPath.java:52), Step (NavPath.java:60)
- **NavSolver** — costed multimode path search, ground-first and column alternatives. NavSolver.java:17 · nested DangerField (NavSolver.java:425), Entry (NavSolver.java:431), Neighbor (NavSolver.java:438), NeighborSource (NavSolver.java:444), Pass (NavSolver.java:489), Prices (NavSolver.java:495), Progress (NavSolver.java:613), State (NavSolver.java:622), Tally (NavSolver.java:633)
- **Pocket** — tracks reachable cells, movement and enclosure-invalidating changes. Pocket.java:12 · nested State (Pocket.java:222)
- **PocketFill** — incremental flood over a terrain snapshot. PocketFill.java:17 · nested Cells (PocketFill.java:184), Verdict (PocketFill.java:187)
- **PocketQueue** — shared worker and bounded slices for enclosure measurement. PocketQueue.java:11 · nested Entry (PocketQueue.java:122)
- **Ribbon** — smooth route, project body onto it, prune and sample ahead. Ribbon.java:11 · nested Cursor (Ribbon.java:251)
- **RibbonTuning** — declared defaults and coefficients for ribbon (numerical ledger below). RibbonTuning.java:3
- **RouteFollower** — requests paths, consumes results, follows waypoints and detects failures. RouteFollower.java:21 · nested Failure (RouteFollower.java:1360), Reach (RouteFollower.java:1365), Status (RouteFollower.java:1368)
- **SolveRequest** — immutable solve inputs passed to a worker. SolveRequest.java:7

### maneuver (includes pattern)

- **Brief** — target, situation, distance band, urgency, body state and handedness. Brief.java:3
- **Ground** — legalises candidate points for ground, water or air and samples rings/fans. Ground.java:12
- **Maneuver** — waypoint issuing, progress counter and failure/success contract. Maneuver.java:10 · nested Status (Maneuver.java:88)
- **ManeuverRunner** — maintains a subject-relative movement until success or failed premise. ManeuverRunner.java:9
- **ManeuverTuning** — declared defaults and coefficients for maneuver (numerical ledger below). ManeuverTuning.java:5
- **Medium** — elects ground/air preference and biases water transitions. Medium.java:14 · nested Choice (Medium.java:212), Quarry (Medium.java:218), Verdict (Medium.java:228)
- **MediumTuning** — declared defaults and coefficients for medium (numerical ledger below). MediumTuning.java:3
- **MoveStyles** — scores legal movement primitives and constructs their patterns. MoveStyles.java:30 · nested Choice (MoveStyles.java:306), Primitive (MoveStyles.java:312)
- **MoveStylesTuning** — declared defaults and coefficients for movestyles (numerical ledger below). MoveStylesTuning.java:3
- **AirFlankManeuver** — cuts an aerial pass across a rear quarter. AirFlankManeuver.java:12
- **ArcManeuver** — walks a handed arc and adjusts radius as the target moves. ArcManeuver.java:13
- **BreakManeuver** — flies away and climbs to open separation. BreakManeuver.java:12
- **CloseManeuver** — closes to working reach, dwells or continues through the subject. CloseManeuver.java:11
- **CoverManeuver** — samples concealed vantage points around a target. CoverManeuver.java:14
- **CreepManeuver** — slow, directed approach to spring distance. CreepManeuver.java:12
- **FlankManeuver** — selects a side and samples for a rear approach. FlankManeuver.java:13
- **OrbitManeuver** — flies a handed ring until the required sweep. OrbitManeuver.java:13
- **StillManeuver** — holds position for a dwell, optionally requiring a freeze premise. StillManeuver.java:9
- **StoopManeuver** — cuts a lead-in, through-pass and climb-out. StoopManeuver.java:12
- **TargetedManeuver** — refreshes perceived subject and measures progress, arrival and budget. TargetedManeuver.java:10
- **WithdrawManeuver** — takes bounded hops along a fan away from the subject. WithdrawManeuver.java:12
- **Posture** — computes four preferred movement axes from situation, health, attention and traits. Posture.java:6 · nested TraitReader (Posture.java:39)
- **PostureTuning** — declared defaults and coefficients for posture (numerical ledger below). PostureTuning.java:3
- **Situation** — hunt, fight, posture, space, flee, travel, idle, social and court contexts. Situation.java:5
- **Subject** — estimated location, motion, facing and girth of target. Subject.java:6
- **Waypoints** — route, orbit, pace and gait interface for movement patterns. Waypoints.java:7

### Book of Dragons data and entity entry points

- Species template — example profile, six full-range traits, neutral styles, empty weights and smoothing. No dragon type selects the template. species/_template.json:traits, species/_template.json:movement.styles, species/_template.json:drives, DragonNatures.java:54.
- **deadly_nadder** — DeadlynadderEntity.java:26. Same species PACK 0.6, player AFRAID 0.22. species/deadly_nadder.json:relations, species/deadly_nadder.json:drives.
- **gronckle** — GronckleEntity.java:40. Same species PACK 0.7, player UNCOMFORTABLE 0.15. species/gronckle.json:relations, species/gronckle.json:drives.
- **hideous_zippleback** — HideousZipplebackEntity.java:26. Same species PACK 0.55, player AFRAID 0.3. species/hideous_zippleback.json:relations, species/hideous_zippleback.json:drives.
- **hobgobbler** — HobgobblerEntity.java:25. Same species PACK 0.95, player UNCOMFORTABLE 0.12. species/hobgobbler.json:relations, species/hobgobbler.json:drives.
- **monstrous_nightmare** — MonstrousnightmareEntity.java:41. Same species RIVAL 0.75, player ATTACKS 0.65. species/monstrous_nightmare.json:relations, species/monstrous_nightmare.json:drives.
- **nightfury** — NightfuryEntity.java:50. Same species UNCOMFORTABLE 0.55, player AFRAID 0.35. species/nightfury.json:relations, species/nightfury.json:drives.
- **skrill** — SkrillEntity.java:40. Same species UNCOMFORTABLE 0.6, player ATTACKS 0.55. species/skrill.json:relations, species/skrill.json:drives.
- **speed_stinger** — SpeedStingerEntity.java:36. Same species PACK 0.8, player ATTACKS 0.5. species/speed_stinger.json:relations, species/speed_stinger.json:drives.
- **terrible_terror** — TerribleTerrorEntity.java:25. Same species PACK 0.8, player AFRAID 0.28. species/terrible_terror.json:relations, species/terrible_terror.json:drives.
- **whispering_death** — WhisperingDeathEntity.java:25. Same species RIVAL 0.6, player ATTACKS 0.55. species/whispering_death.json:relations, species/whispering_death.json:drives.
- **Central mind sheet** — shared scalar and trait-dependent settings. mind.json:drives, mind.json:survival, mind.json:crowding, mind.json:bend, mind.json:obedience, mind.json:fatigue, mind.json:hunger, mind.json:reservoir, mind.json:rest, mind.json:larder, mind.json:social. Loading and resolution in MindSheet.java:31, MindValue.java:23.

## 2. Mechanics

### What each drive does

Each row describes the visible action, its bid and its local stopping conditions. All rows also share arbiter preemption and behaviour cleanup. A leaf can finish an action before its drive loses the next election. (Arbiter.java:99, FaunaMind.java:613.)

- **beg → Solicit.** Approaches a visible or remembered offer from a known holder. Craving × safety × nearness × enthusiasm × liking band (0.15–0.35). An asked-for nonfood offer for touch has a 0.35 × safety floor. Loses the bid when the offer disappears or alarm overwhelms it. (BegDrive.java:34, Solicit.java:51.)
- **bring → Bring.** Fetches a visible gift for the owner at 0.30, carries it back at 0.55 and lays it down within body width + 1.5 blocks. No owner unlock or gift means zero. (BringDrive.java:12, Bring.java:18.)
- **buck → Buck.** An unwelcome rider makes a wild animal bid on full unease. An owned animal tolerates pack, ignored and play partners. An uncomfortable rider uses the greater of fear and anger. Alternates bolts and rears until the rider ceases to qualify or another bid wins. (BuckDrive.java:30, Buck.java:33.)
- **command → Obey.** An accepted stay/follow order bids 0.70 × listening. Stay returns to the post and can doze, follow closes on the owner. Free order ends the bid. The command remains recorded during a competing activity. (CommandDrive.java:24, Obey.java:66.)
- **enmity → Hunt.** Attacks the strongest nonritual enemy. Heat counts immediately, cooler anger needs pressure and is discounted by the owner's word. Health, belief, 48-block nearness, offering, calm and 200-tick unreachable memories attenuate the bid. No menace ends it. (EnmityDrive.java:35, Hunt.java:94.)
- **explore → Explore.** Explores attractive fresh ground at 0.12 × freshness × energy. Rechecks destinations after pauses or failed routes. Freshness stays at 1 for nonterritorial animals and at least 0.2 for territorial animals. A stronger activity normally ends it. (ExploreDrive.java:20, MindContext.java:221, Explore.java:65.)
- **forage → Forage.** Pursues the best dropped morsel. Bid 0.70 × craving × (1 − looming) × nearness × appetite, adjusted for hunger on ordinary food. Chews, eats, takes an item or refuses a failed target. Enters at two body widths, leaves at 2.5. (ForageDrive.java:30, Forage.java:55.)
- **friend → Escort.** Walks with a liked individual once like exceeds 0.5 and a tie remains. Like × tie × felt company debt × separation gate. A visible requested walk gets priority and a floor of 0.35 × (1 − dominance). Ends on lost friend, paid company debt or competing need. (FriendDrive.java:30, Escort.java:23.)
- **loaf → Loaf.** Sits on a chest opened by a liked individual whose whereabouts it still believes. Chest belief × like × opener attendance, felt with ceiling 0.15 and sympathy threshold 0.75→0.25, reduced by arousal. Loses interest on loss of evidence, affection or access. (LoafDrive.java:27, Loaf.java:40.)
- **noise → Investigate.** Turns toward a mystery point after more than one effective noise. Meal sounds count in proportion to hunger. Bid 0.20 × bravery × square root of clamp((count − 1)/19). Investigation reports a completed look. No mystery point or insufficient count ends it. (NoiseDrive.java:26, Investigate.java:36.)
- **pack → Rejoin.** Regroups toward the estimated pack centroid. Company debt and sympathy set felt need. Separation beyond cohesion radius and mean tie-weighted relation intensity gate it. Excludes current play partners and broken ties. Ends on satiation, no centroid or preemption. (PackDrive.java:33, Rejoin.java:20.)
- **perch → Perch.** Responds to an owner's invitation with 0.70 × affection × listening. Already perched adds 0.10 capped at 0.70. Approaches, lands and attempts to mount, gives up after 40 failed close attempts, leaves perch on stop. (PerchDrive.java:20, Perch.java:38.)
- **pilfer → Pilfer.** Sidles up to a player holding edible food. Need is offer worth × food keenness × (1 − liking). Boldness lowers threshold. With loot it bids 0.70 × keenness, escapes and eats. Removing the offer or finishing loot removes the opportunity. (PilferDrive.java:31, Pilfer.java:36.)
- **play → Play.** Invites a play partner when sufficiently fed, rested, calm and accompanied. A requested tag or ongoing game has its own bid. Invites, chases, swaps roles, bats a plaything or teases a player. Ends on rounds, timeout, lost partner/session or preemption. (PlayDrive.java:37, Play.java:100.)
- **prey → Hunt.** Hunger or a provisioned prey cue drives a patrol or stalk. Prey must have EATS relation to be a target. Losing contact causes search at the last estimate, targetless hunger can still win and patrol. Food, competing bids or satiation end the hunt. (PreyDrive.java:35, Hunt.java:94.)
- **rescue → Rescue.** Instant bid 1 while unlocked and the owner is falling or held. Predicts interception, lifts off, reaches, carries, descends and sets the owner down. Bid clears when both danger and carry clear. (RescueDrive.java:12, Rescue.java:28.)
- **rest → Rest.** Sleep debt, phase of day and safety determine sleep pressure. Searches for bedding, then pack company, then settles locally. Cannot rest while carrying. Recovery or danger changes the election and stopping clears the sleep pose. (RestDrive.java:35, Rest.java:53.)
- **rival → Contest.** Ritual anger, alarm, proximity and presence drive a display or duel. A resolved dispute, a fleeing opponent outside a dispute, or a body already inclined to yield suppresses it. Visible open disputes resist interruption. Yield, victory, lost sight or timeout settle the encounter. (RivalDrive.java:28, Contest.java:130.)
- **sniff → Solicit.** A brave animal inspects the nearest visible calm responder who is unfamiliar and neither prey nor a disallowed rival. Bid 0.35 × curiosity × nearness × (1 − arousal). Familiarity, fear or anger suppress it. At standoff it records a look every 60 ticks. (SniffDrive.java:33, Solicit.java:51.)
- **space → Shoo.** Steps away, warns, then escalates if crowding persists. Sums eligible neutral crowd pressure and selects the worst offender. Excludes negative relations, pack, playmate, prey, afloat and liked individuals. Descends when pressure falls or the offender leaves. (SpaceDrive.java:34, Shoo.java:45.)
- **spar → Spar.** A visible requested sparring partner within 16 blocks bids 0.35 × nearness, an ongoing bout 0.35. Displays for up to 200 ticks or first blow, then fights. Ends after 240 ticks without a blow or 1,200 combat ticks. Same pair waits 600 ticks. (SparDrive.java:26, Spar.java:47.)
- **stuck → Unstick.** Route failure pressure evokes an urgent bid with threshold 0.5 unless the pocket is classified trapped. Retries locomotion, changes medium, marks failure and chooses an 8–24 block alternative. Each rung waits 40 ticks or another failure. Pressure cools after successful thinks. (StuckDrive.java:19, Unstick.java:35.)
- **threat → Flee.** Fear sums nearby fright, conditional pack contagion and enclosure fear. Urgent curve has ceiling 1. Runs away from the mean of sources, reaims after at least 20 ticks and a 22.5° direction change on a live route. Distance, relief or loss of threat ends it. (ThreatDrive.java:45, Flee.java:34.)
- **wander → Wander.** Always bids 0.05 before weighting. Chooses a local destination, pauses, and chooses again. Its only drive-level exit is a stronger activity or loss of eligibility in arbitration. (WanderDrive.java:13, Wander.java:72.)
- **warn → Warn.** Faces the subject of the strongest fear, hostility or ritual shadow at 60% of the action threshold. Capped at 0.20 before nearness and up to 75% earned relief. Stops as shadows disappear or an action wins. (WarnDrive.java:39, Warn.java:26.)

### Which animals can do it

Standard supplies 20 pursuits. Gronckle, Deadly Nadder, Hideous Zippleback, Monstrous Nightmare, Night Fury, Skrill and Whispering Death start there. Speed Stinger starts with the same list minus buck. Hobgobbler adds chest loafing and perch invitation to that unrideable list. Terrible Terror adds pilfer and perch. The engine grazer recipe is unused by these ten. The catalogue supplies optional pursuits and installs the associated chest/beckon faculties when needed. Only bring and rescue consult the per-drive bond gate in their score. The owner must exist, then bond level is min(10, 1 + floor(bond/100)). Rescue level 9 starts at 800 bond and bring level 7 at 600. (Natures.java:69, Natures.java:96, Natures.java:108, Natures.java:144, DragonNatures.java:24, DragonNatures.java:54, MindContext.java:151, BringDrive.java:12, RescueDrive.java:12, SocialBookTuning.java:58.)

All columns below are authored values. Trait columns are closed intervals in the order aggression, bravery, dominance, energy, nervousness, sympathy. Style columns are multipliers in the order close, arc, flank, withdraw, cover, creep, freeze, hold. Tracker is live representation capacity / forget age in ticks. Gated additions come from the species JSON in addition to the Java recipes above. (SpeciesProfile.java:115, SpeciesProfile.java:249, SpeciesProfile.java:281, SpeciesProfile.java:329, Knowledge.java:1552.)

| Species | Active | Six individual bands | Eight style multipliers | Tracker | Added by data | Sources |
|---|---|---|---|---|---|---|
| deadly_nadder | DAY | 0.1–0.45 / 0.4–0.75 / 0.55–0.95 / 0.55–0.95 / 0.4–0.8 / 0.55–0.95 | 1.1 / 1.1 / 1.1 / 1.0 / 0.8 / 0.7 / 0.9 / 1.0 | 12 / 12000 | rescue L9 | species/deadly_nadder.json:habit.active, species/deadly_nadder.json:traits, species/deadly_nadder.json:movement.styles, species/deadly_nadder.json:social, species/deadly_nadder.json:drives |
| gronckle | DAY | 0.05–0.3 / 0.5–0.85 / 0.2–0.55 / 0.5–0.65 / 0.1–0.4 / 0.6–0.95 | 1.2 / 0.7 / 0.0 / 0.7 / 0.3 / 0.0 / 0.8 / 1.4 | 8 / 2400 | rescue L9 | species/gronckle.json:habit.active, species/gronckle.json:traits, species/gronckle.json:movement.styles, species/gronckle.json:social, species/gronckle.json:drives |
| hideous_zippleback | NIGHT | 0.3–0.6 / 0.4–0.75 / 0.3–0.7 / 0.55–0.9 / 0.3–0.65 / 0.5–0.85 | 1.0 / 1.0 / 1.1 / 1.0 / 1.2 / 1.1 / 1.0 / 0.9 | 8 / 3600 | rescue L9 | species/hideous_zippleback.json:habit.active, species/hideous_zippleback.json:traits, species/hideous_zippleback.json:movement.styles, species/hideous_zippleback.json:social, species/hideous_zippleback.json:drives |
| hobgobbler | DAY | 0.05–0.3 / 0.05–0.3 / 0.02–0.2 / 0.75–1.0 / 0.6–0.95 / 0.5–0.9 | 0.8 / 1.0 / 0.6 / 1.4 / 1.2 / 0.8 / 1.3 / 0.5 | 16 / 900 | none | species/hobgobbler.json:habit.active, species/hobgobbler.json:traits, species/hobgobbler.json:movement.styles, species/hobgobbler.json:social, species/hobgobbler.json:drives |
| monstrous_nightmare | DAY | 0.7–1.0 / 0.1–0.45 / 0.6–0.95 / 0.5–0.75 / 0.55–0.95 / 0.0–0.25 | 1.4 / 0.9 / 0.6 / 0.8 / 0.5 / 0.4 / 0.7 / 1.2 | 8 / 12000 | rescue L9 | species/monstrous_nightmare.json:habit.active, species/monstrous_nightmare.json:traits, species/monstrous_nightmare.json:movement.styles, species/monstrous_nightmare.json:social, species/monstrous_nightmare.json:drives |
| nightfury | NIGHT | 0.35–0.65 / 0.55–0.95 / 0.5–0.95 / 0.5–0.9 / 0.15–0.6 / 0.15–0.55 | 0.9 / 1.1 / 1.3 / 1.0 / 1.4 / 1.4 / 1.2 / 0.9 | 20 / 6000 | rescue L9 | species/nightfury.json:habit.active, species/nightfury.json:traits, species/nightfury.json:movement.styles, species/nightfury.json:social, species/nightfury.json:drives |
| skrill | DAY | 0.6–0.9 / 0.6–0.95 / 0.6–0.95 / 0.65–1.0 / 0.3–0.65 / 0.0–0.25 | 1.3 / 1.1 / 1.0 / 0.8 / 0.4 / 0.3 / 0.5 / 1.0 | 6 / 6000 | rescue L9 | species/skrill.json:habit.active, species/skrill.json:traits, species/skrill.json:movement.styles, species/skrill.json:social, species/skrill.json:drives |
| speed_stinger | NIGHT | 0.55–0.9 / 0.45–0.8 / 0.35–0.75 / 0.7–1.0 / 0.2–0.55 / 0.6–0.9 | 1.1 / 1.2 / 1.4 / 0.9 / 0.9 / 1.0 / 1.0 / 0.7 | 12 / 3600 | none | species/speed_stinger.json:habit.active, species/speed_stinger.json:traits, species/speed_stinger.json:movement.styles, species/speed_stinger.json:social, species/speed_stinger.json:drives |
| terrible_terror | DAY | 0.3–0.6 / 0.3–0.65 / 0.05–0.35 / 0.7–1.0 / 0.3–0.65 / 0.55–0.9 | 0.9 / 1.2 / 1.1 / 1.3 / 1.2 / 1.1 / 1.2 / 0.6 | 12 / 1200 | bring L7 | species/terrible_terror.json:habit.active, species/terrible_terror.json:traits, species/terrible_terror.json:movement.styles, species/terrible_terror.json:social, species/terrible_terror.json:drives |
| whispering_death | NIGHT | 0.6–0.95 / 0.55–0.9 / 0.5–0.9 / 0.5–0.8 / 0.15–0.5 / 0.0–0.3 | 1.2 / 0.8 / 0.6 / 0.6 / 1.0 / 0.8 / 1.0 / 1.0 | 8 / 9000 | none | species/whispering_death.json:habit.active, species/whispering_death.json:traits, species/whispering_death.json:movement.styles, species/whispering_death.json:social, species/whispering_death.json:drives |

**Drive overrides.** Unlisted weights default to 1.0. Unlisted rise/decay default to 0.5 of the remaining gap per score and 0.005 points per elapsed tick. Each pair below is rise/decay. A declared switchBias is recorded as data only. (SpeciesProfile.java:138, SpeciesProfile.java:253, Arbiter.java:187.)

- **deadly_nadder** — weights wander 1.0, prey 0.95, threat 1.15, rival 0.45, enmity 1.15, pack 1.35, friend 1.2, play 1.3, explore 0.9, rest 1.0, noise 1.1. Smoothing wander 0.5/0.003, threat 0.85/0.0035, prey 0.3/0.006, pack 0.55/0.0025, play 0.6/0.004. Switch bias 2.0. (species/deadly_nadder.json:drives.weights, species/deadly_nadder.json:drives.smoothing, species/deadly_nadder.json:drives.switchBias.)
- **gronckle** — weights wander 0.7, prey 0.8, threat 0.9, rival 0.6, enmity 0.9, space 0.8, pack 1.1, friend 1.2, play 0.9, forage 1.3, beg 1.3, explore 0.5, rest 1.5, noise 0.7. Smoothing threat 0.7/0.005, prey 0.3/0.006, beg 0.4/0.004. Switch bias absent. (species/gronckle.json:drives.weights, species/gronckle.json:drives.smoothing.)
- **hideous_zippleback** — weights wander 1.0, prey 1.0, threat 0.9, rival 0.8, enmity 1.0, space 0.9, pack 1.0, friend 1.1, play 1.4, forage 1.0, beg 1.0, explore 1.2, rest 0.9, noise 1.2. Smoothing threat 0.8/0.004, prey 0.3/0.006, play 0.5/0.004. Switch bias absent. (species/hideous_zippleback.json:drives.weights, species/hideous_zippleback.json:drives.smoothing.)
- **hobgobbler** — weights wander 1.1, prey 0.5, threat 1.5, rival 0.2, enmity 0.3, space 0.5, pack 1.6, friend 1.2, play 1.1, forage 1.8, beg 1.7, loaf 1.5, explore 1.2, rest 0.7, noise 1.2. Smoothing threat 0.95/0.004, forage 0.5/0.003, beg 0.5/0.003. Switch bias absent. (species/hobgobbler.json:drives.weights, species/hobgobbler.json:drives.smoothing.)
- **monstrous_nightmare** — weights wander 1.0, prey 1.15, threat 1.0, rival 1.3, enmity 1.45, space 1.25, pack 0.15, friend 0.8, play 0.35, forage 1.0, beg 0.7, explore 0.85, rest 1.0, noise 0.85. Smoothing wander 0.5/0.003, threat 0.9/0.0025, prey 0.3/0.006, rival 0.6/0.002, enmity 0.7/0.002, beg 0.35/0.005. Switch bias 2.5. (species/monstrous_nightmare.json:drives.weights, species/monstrous_nightmare.json:drives.smoothing, species/monstrous_nightmare.json:drives.switchBias.)
- **nightfury** — weights wander 1.0, prey 1.1, threat 0.8, explore 1.3, noise 1.3. Smoothing wander 0.5/0.003, threat 0.8/0.004, prey 0.3/0.006. Switch bias 2.0. (species/nightfury.json:drives.weights, species/nightfury.json:drives.smoothing, species/nightfury.json:drives.switchBias.)
- **skrill** — weights wander 1.0, prey 1.0, threat 0.85, rival 1.3, enmity 1.4, space 1.3, pack 0.1, friend 0.6, play 0.2, forage 0.9, beg 0.6, explore 1.1, rest 0.9, noise 1.0. Smoothing threat 0.9/0.0025, prey 0.3/0.006, rival 0.6/0.002, enmity 0.7/0.002. Switch bias 2.0. (species/skrill.json:drives.weights, species/skrill.json:drives.smoothing, species/skrill.json:drives.switchBias.)
- **speed_stinger** — weights wander 1.0, prey 1.3, threat 0.9, rival 0.9, enmity 1.2, space 1.0, pack 1.4, friend 1.0, play 0.7, forage 1.0, beg 0.6, explore 1.1, rest 0.9, noise 1.1. Smoothing threat 0.8/0.004, prey 0.4/0.005, enmity 0.7/0.003. Switch bias absent. (species/speed_stinger.json:drives.weights, species/speed_stinger.json:drives.smoothing.)
- **terrible_terror** — weights wander 1.0, prey 0.9, threat 1.2, rival 0.5, enmity 0.8, space 0.7, pack 1.3, friend 1.1, play 1.2, forage 1.3, beg 1.4, perch 1.2, pilfer 1.4, explore 1.1, rest 0.8, noise 1.0. Smoothing threat 0.9/0.005, prey 0.4/0.006, beg 0.45/0.004. Switch bias absent. (species/terrible_terror.json:drives.weights, species/terrible_terror.json:drives.smoothing.)
- **whispering_death** — weights wander 0.9, prey 1.2, threat 0.85, rival 1.1, enmity 1.3, space 1.2, pack 0.2, friend 0.6, play 0.2, forage 1.0, beg 0.5, explore 0.9, rest 1.0, noise 1.3. Smoothing threat 0.8/0.003, prey 0.35/0.005, enmity 0.7/0.002, rival 0.6/0.002. Switch bias absent. (species/whispering_death.json:drives.weights, species/whispering_death.json:drives.smoothing.)

**Player activities enabled by species.** Book of Dragons registers FOLLOW as the tag engagement, HUNT as feeding through prey, SPAR as sparring and HUNT_TOGETHER as joint hunting. The stage order in each species controls which request is live. A general social play bid can exist independently of the requested tag. (DragonChecks.java:9, Checks.java:47, PlayDrive.java:37, PreyDrive.java:48, SparDrive.java:41.)

- deadly_nadder — approach → follow → touch → meal → rest → walk → mount. species/deadly_nadder.json:taming.stages.
- gronckle — touch → meal → rest → walk → gift → mount. species/gronckle.json:taming.stages.
- hideous_zippleback — approach → touch → follow → meal → rest → walk → mount. species/hideous_zippleback.json:taming.stages.
- hobgobbler — touch → follow → meal → hunt → rest → walk → hunt_together. species/hobgobbler.json:taming.stages.
- monstrous_nightmare — approach → defend → spar → hunt → meal → rest → walk → hunt_together → gift → mount. species/monstrous_nightmare.json:taming.stages.
- nightfury — approach → defend → follow → touch → meal → rest → walk → gift → mount. species/nightfury.json:taming.stages.
- skrill — approach → defend → spar → hunt → meal → rest → walk → hunt_together → gift → mount. species/skrill.json:taming.stages.
- speed_stinger — approach → spar → follow → hunt → meal → rest → walk → hunt_together. species/speed_stinger.json:taming.stages.
- terrible_terror — approach → touch → follow → meal → rest → walk. species/terrible_terror.json:taming.stages.
- whispering_death — approach → spar → touch → hunt → meal → rest → walk → hunt_together → gift → mount. species/whispering_death.json:taming.stages.

### Urgency, switching and personality

**What the player sees.** An animal can finish part of a meal, stay with an imperfect target or continue fleeing after the cause weakens. The winning drive, its choice of subject and its choice of footwork each keep a different kind of memory. Weighted drive scores do not directly specify movement speed. Hunt, for instance, requests a stalk or fight with a pace chosen by the engagement. (Arbiter.java:54, Arbiter.java:143, Election.java:18, MoveStyles.java:129, Hunt.java:113, Verbs.java:81.)

**Need to bid.** For normalized need x and threshold t, the usual felt bid is `C × x⁴/(x⁴ + max(t,0.0001)⁴)`, zero at zero. C is 0.70 for ordinary needs, 1 for urgent needs or a drive-specific ceiling. At threshold the bid is half the ceiling. A cue gate is the greater of normalized cue and need². Distance beyond a quiet zone grows linearly to the sensory horizon. The separate nearness discount interpolates between 1 at the subject and a far floor, commonly 0.25. (BidShape.java:9, BidShape.java:25, BidShape.java:37, BidShape.java:46, Nearness.java:10, Territory.java:46.)

**Bid to activity.** All constructed drives score even when one holds the animal. Raw = clamp(score × species weight × (1 − restraint), 0, 1). Rising bids advance by a fraction of the remaining distance once per scoring pass. Instant rescue takes the entire rise. Falling bids lose at most decay × elapsed ticks × settles, stopping at raw. The default settles multiplier is 1. Ally courage accelerates fear recovery. On a subject-dependent incumbent, raw ≤0.02 clears residual smoothing. A challenger needs a score strictly above 0.02 and at least `max(h, min(1.3h, 0.95))` against incumbent h. Recipe order breaks equal challenger scores. At a positive tie the current holder normally survives the preemption test. A satiating holder remembers its reservoir at entry and yields at a UUID/age draw of 35–75% of that level, except entry ≤0.001. Its effective score then becomes zero. If nothing else qualifies the arbiter can reseat it. Prey uses hunger, pack and friend use company. Rest explicitly declines reservoir release. Separate subject elections usually require double the still-valid incumbent's positive score, and discard an absent incumbent. Species JSON `switchBias` is **unused** in the supplied parser/arbiter. (Arbiter.java:54, Arbiter.java:73, Arbiter.java:121, Arbiter.java:143, Arbiter.java:156, Drive.java:21, ThreatDrive.java:55, RestDrive.java:25, PreyDrive.java:30, PackDrive.java:28, FriendDrive.java:25, Election.java:13, SpeciesProfile.java:138, SpeciesProfile.java:288.)

**Individual rolls.** The same UUID and species produce the same six readings. Separate salted unit draws supply bravery, energy and sympathy. For aggression, mix 40% independent draw with 60% of (energy + bravery) × (1 − sympathy)/2. For dominance the target is the mean of energy, bravery and aggression. For nerves it is (energy − bravery + 1)/2. Skew each draw about the midpoint using exponent 0.6 for extremes, 1.6666666 for dominance toward the middle. Only then interpolate within each species' sorted, clamped trait band. Missing bands are 0–1. Raw rolls drive the correlations before species bands are applied. The cache refreshes if UUID or profile identity changes. No parental roll appears in this path. (Seeds.java:26, Temper.java:15, Temper.java:41, Temper.java:57, TemperTuning.java:10, SpeciesProfile.java:249, FaunaMind.java:346.)

**Trait effects a player can distinguish.** Shared thresholds below are linear between their stated endpoints unless a different curve is named. The same trait can make one act more likely and another finish sooner.

- Aggression lowers prey/food θ 0.70→0.30 and rival θ 0.70→0.20. Boldness = mean(bravery, aggression) lowers stealing θ 0.60→0.15. Arousal is the largest warning shadow. Appetite retained = 1 − arousal × (0.40 + 0.55 × boldness). A threatening player can therefore suppress feeding even at the same hunger. (SurvivalTuning.java:14, SurvivalTuning.java:50, SocialTuning.java:9, PilferDrive.java:45, Arousal.java:11, ForageDrive.java:51, mind.json:survival, mind.json:drives.)
- Visible non-player pack members within 16 blocks lift courage above bravery by (1 − bravery) × 0.60 × sympathy × kin/(kin + 2). The owner-bond path also lifts bravery toward 1. Courage lowers hostility θ 0.45→0.12 and raises flight θ from 0.25 toward 0.9 × ((1−0.70)/0.70)^(1/4). Health multiplies flight θ by 0.35 + 0.65 × health fraction. Fear settlement multiplies decay by 1 + 1.6 × normalized courage lift. The fight share is the clamped ramp of mean(courage, aggression) across line ±0.10, multiplied by the health condition. Its line is 0.50 normally, 0.40 when cornered. (Courage.java:13, Courage.java:33, KnowTuning.java:67, Knowledge.java:410, Bend.java:12, Bend.java:22, BendTuning.java:10, ThreatDrive.java:55, SurvivalTuning.java:55, mind.json:bend, mind.json:survival.)
- Sympathy lowers company θ 0.75→0.25 and chest interest θ 0.75→0.25. A requested walk's minimum falls with dominance. Begging for a requested act uses 0.35→1 with sympathy. Arousal also suppresses curiosity. Inspecting a stranger uses bravery × remaining unfamiliarity × (1 − worst remembered fear/anger). Aggression above nerves changes the approach to stalking. (PackDrive.java:39, FriendDrive.java:36, LoafDrive.java:47, BegDrive.java:82, SniffDrive.java:39, SniffHandoff.java:32.)
- Guardedness = 0.60 × (1 − sympathy) + 0.40 × nervousness. Let w = max(1, body width in blocks). Space radius is 3w→8w, sleep huddle radius 1.25w→2.75w. Crowding is squared fractional penetration × manner × belief. Space θ goes 0.80→0.10 with aggression × (1 − sympathy). A solicitation starts as far out as max(4 blocks, 0.8 × personal space, 0.30 × sight × guardedness) and trust draws it down to 4. Larder looming takes the worst local body pressure, excluding the exempt body and prey. Presence factor starts at 0.85 and rises to 1 with manner, with alarm as an alternative. Guardedness scales heed 0.45→0.90. (Crowding.java:9, Crowding.java:30, Crowding.java:40, SocialTuning.java:105, Larder.java:188, Larder.java:206, mind.json:crowding, mind.json:larder.)
- Play appetite = 0.65 × sympathy + 0.35 × energy. Roughness = mean(dominance, aggression). Content θ 1.5→0.3 with appetite. Content is the product of rested, fed, unafraid, unangered and accompanied fractions. Rough animals may treat prey as a plaything while play want exceeds hunger. Comfort = (dominance + nervousness + 1 − sympathy)/3. At ≥0.5 the preference can switch from a responder to a plaything. Comfort also sets courtship familiarity and company time. Tag catch counts depend on mean(energy, nervousness) and spar hit counts on mean(aggression, dominance). (PlayDrive.java:56, PlayDrive.java:69, PlayDrive.java:89, PlayDrive.java:165, Bend.java:122, Courtship.java:686, Courtship.java:714, Courtship.java:728, mind.json:drives.)
- Dominance scales the species rivalry radius 0.75→1.25. Encounter superiority weights dominance 0.50, clamped relative size 0.30 and condition 0.20, with oriented pair jitter ±0.05. Back down at gap ≤−0.35. Yield health is 0.65→0.50 with bravery, plus up to 0.10 from a dominance deficit. Display holds 60 ticks, or 200 for a refereed household bout. A duel can lapse after 6,000 ticks plus 40 ticks' grace, or lose the subject after more than 30 unseen updates. (SocialTuning.java:71, SocialTuning.java:92, Duel.java:11, ContestHandoff.java:33, ContestHandoff.java:109, Contest.java:172, Contest.java:186.)
- In a fight, target commitment is mean(aggression, bravery) × (0.35 + 0.65 × health) minus observed attention × nerves × 1.4, clamped. Bravery sets approach rate 0.02→0.12 per update, retreat from commitment is twice as fast. Nervous, less brave individuals lean toward ranged choices when eligible. Energy sets dwell 30→10 ticks and leap wait 3–8 such rhythms. Patience = 0.75 × (0.5 + 0.5 × clamp(0.5 + 0.5 × (aggression − nerves))). Resume at 55% of patience. An attack on food prey selects melee. (Engage.java:45, Engage.java:91, Engage.java:195, Engage.java:351, Hunt.java:115.)
- Energy scales exploration directly, buck intervals 200→80 ticks, and locomotion's pace multiplier 0.85→1.15 using room to the speed limit. Bravery raises sound investigation, hunger weights meal noises. Energy alters rest thresholds and sleep recovery. Geometry, combat posture, movement-style priors and medium also consume traits as detailed below. (ExploreDrive.java:20, Buck.java:78, NoiseDrive.java:26, TemperTuning.java:20, SteerTuning.java:78, ReservoirTuning.java:8, RestDrive.java:45, Posture.java:13, MoveStyles.java:159, Medium.java:168.)

- Secondary trait thresholds affect timing and space. Investigation looks around for round(150 × bravery) ticks once within 3 blocks, or within 9 with sight. Losing a non-household contest marks exile for 168,000→72,000 ticks with bravery. Nervousness widens the threat danger sector: round(slots/8 × (0.5 + nerves)), clamped to [1, slots/4]. For the 16-slot ring the range is 1–3 slots. Bravery also reduces FOLLOW demand in a dangerous destination, steadiness and sympathy raise baseline compliance, and the owner's visible bond lifts the courage already obtained from kin. (InvestigateHandoff.java:29, Investigate.java:36, ContestHandoff.java:84, SteerTuning.java:71, Steering.java:75, Demand.java:9, Compliance.java:10, Knowledge.java:365.)
- Requested tag needs 2–4 catches from mean(energy, nerves), requested spar 3–6 blows and rodeo 1–3 bucks from mean(aggression, dominance). Each integer step uses floor(input × (spread + 1)) capped at the spread. Familiarity for calm company uses a comfort line 0.25→1.1 clamped to 0.30–0.95 and a duration of 15→30 minutes. Fear reduces the gain by up to half. Following the exploring animal can double the rate. (Courtship.java:686, Courtship.java:718, Courtship.java:728, Courtship.java:742, Courtship.java:752, mind.json:taming.)

### Needs, closeness and sleep

Inferred example: a quiet Gronckle may bed down while a more alert neighbour stays awake. A hungry dragon can patrol empty ground, avoid a meal under a looming body, ask for food or steal it if its repertoire allows. (species/gronckle.json:drives.weights, RestHandoff.java:23, Hunt.java:128, ForageDrive.java:51, BegDrive.java:34, DragonNatures.java:31.)

Food starts at 70/100. Time drains 13 points per 24,000 ticks but only to 30, consuming saturation first. Movement can drain it further outside Peaceful. Four exhaustion consume one saturation or food. Horizontal movement above 0.01 blocks costs 0.005 exhaustion/block walking, 0.1 sprinting, 0.01 swimming. Accelerating flight costs 0.02/tick, boosting flight 0.05/tick. A normal/sprint jump adds 0.05/0.2, a strike 0.1, breath 0.15, projectile 2. The chassis hunting flag starts at food ≤60 and clears at 100. The AI hunger input is independently 1 − food/100, refreshed every 20 ticks. A kill of believed EATS prey feeds the dragon in proportion to the victim's maximum health. (FaunaNeedsSystem.java:45, FaunaNeedsSystem.java:60, FaunaNeedsSystem.java:111, FaunaNeedsSystem.java:139, FaunaBase.java:2473, FaunaWorldEvents.java:173, FaunaTicker.java:119, Reservoirs.java:15, mind.json:hunger.)

Each 20-tick refresh adds (1 + 2 × normalized physical fatigue)/1200 to awake sleep debt. Sleeping subtracts 20/fillTicks. Energy shortens fillTicks from 6,000 to 3,000. Awake stamina regeneration falls to 30% at full sleep debt and sleeping removes that penalty. Company debt rises 1/300 per solitary refresh, falls 1/60 with a cared-for individual within cohesion radius. All three reservoirs clamp to [0,1]. Day or night habit sets one inactive half of a 24,000-tick cycle, with a 2,000-tick blend near the boundaries and UUID bedtime offset about ±1,000 ticks. During the active phase rest θ ranges from 0.90 (low energy) to 1.0 (high), inactive from 0.20 to 0.35, asleep effectively zero. Sleep safety subtracts fear, anger and unease from crowding. A carrying animal's rest bid vanishes. Bed search precedes a pack huddle. Stay suppresses travel to both. After 300 settling **updates** local sleep becomes possible. Weighted drowsiness ≥0.85 takes the overcome branch, achievable from a 0.70 ceiling only with sufficient rest weighting, e.g. Gronckle's 1.5. (Reservoirs.java:15, ReservoirTuning.java:6, FaunaStaminaSystem.java:38, FaunaTicker.java:29, Flock.java:18, DayCycle.java:20, DayCycle.java:43, RestDrive.java:35, RestHandoff.java:23, Rest.java:53, species/gronckle.json:drives.weights, mind.json:fatigue, mind.json:reservoir.)

### Relations, group activity and orders

A mild intruder gets space before a threat display. A rival can concede without a hit. A chase can turn into a game because a fed, rested individual selects a different subject or a different relation. Those choices emerge from local evidence. The individual display stages, tag rules and courtship requests are prescribed. (Shoo.java:45, Contest.java:172, PlayDrive.java:69, Bend.java:122, Play.java:128, DragonChecks.java:9.)

- **Company and household.** Pack pressure uses mean eligible pack intensity and separation from the estimated centroid. Ties fade with representation age to zero at 24,000 ticks. Free orders can drop a tie past 48 blocks from home. Friend uses a specific liked individual. Household means both animals are owned, which can include different owners. Peaceful visibility warms the relationship, aggression slows warmth, walking can increase it, shared games add familiarity. The referee condition checks for the animal's visible owner within 32 blocks. (Ties.java:13, PackDrive.java:33, FriendDrive.java:49, Knowledge.java:314, Knowledge.java:1460, Knowledge.java:1601, ContestHandoff.java:33.)
- **Play and spar.** An invite can wait for both partners, or join an unanswering plaything on its behalf. A normal two-sided romp ends after 300 ticks or 2–3 rounds. Tag distance is body clearance + 3.75 blocks, rearm at 3.75 times that distance before the next contact. The partners alternate pursuer. A player's requested tag uses catch/game counters and ends after 240 idle ticks. Pair replay cooldown scales from 48,000 to 4,800 ticks with appetite. Spar uses real fight logic within a marked bout, which witnesses exclude from ordinary retaliation. (Play.java:100, Play.java:145, Play.java:179, Play.java:254, Play.java:322, SocialTuning.java:101, MindContext.java:269, Spar.java:47, Knowledge.java:1024.)
- **Hunt together.** Prey need uses max(hunger, best provision) × remaining appetite. Attraction uses EATS intensity × believed presence × clear access divided by 0.5 + 0.5 × distance^1.5, clamped. Tethered or led prey uses distance zero. Recently unreachable prey gets a 0.25 multiplier for 200 ticks. A visible requester within 16 blocks lifts the bid to at least 0.35 × need if there is prey. A witnessed blow against the dragon's actual hunting target can award the cooperation act. This is player–dragon cooperation. The examined path contains no leader assigning attack slots. (PreyDrive.java:35, PreyDrive.java:79, HuntHandoff.java:20, Knowledge.java:469, DragonChecks.java:15.)
- **Danger and cornering.** A threat contributes alarm × fear share at full strength to a safe distance of 24 × (1 + 0.5 × remembered fear) blocks, fading to zero at 1.5 times that distance. Witnessed pack flight can supply a virtual threat behind the animal. Route failure adds 0.20 stuck pressure per failure, otherwise pressure retains 97% per think, dropping below 0.001 to zero. At ≥0.50 it counts as cornered for fight/flight allocation. Separately, a measured trapped pocket suppresses unstick and accumulates place danger according to remaining energy, hunger and bond, including a fear share that can enter the threat drive. A cornered dragon can therefore turn to fight without a universal forced attack. (ThreatDrive.java:66, ThreatDrive.java:112, FaunaMind.java:1413, FaunaMind.java:1435, MindContext.java:309, Knowledge.java:410, StuckDrive.java:19.)
- **Order acceptance.** Equilibrium starts at 0.15 + 0.15 × (1 − nerves) + 0.10 × sympathy, moves toward 1 with bond/1000, and falls with estrangement relative to the 0.50 permanent band. Multiply by four wear factors (1 − weight × urgent felt need), for hunger 0.55, fatigue 0.25, fear 0.75 and anger 0.50. Fatigue θ is 0.90. Absence multiplier is 0.5 raised to ticks without owner evidence divided by (12,000 × bondLevel^1.5). Listening floors at 0.30. Demand for STAY is 0.10 + 0.40 × worst alarm, for FOLLOW 0.10 + 0.50 × danger at owner × (1 − bravery), FREE zero. An unsettled obedience model initially accepts. Staff orders follow a separate fear ≥0.50 refusal rule. (Knowledge.java:1530, Obedience.java:26, Obedience.java:57, Obedience.java:101, Compliance.java:10, Demand.java:9, CommandComponent.java:177, mind.json:obedience.)
- **Order execution.** The accepted command still bids 0.70 × listening. For an ordered animal with owner off its back, compliance share suppresses prey, forage, play, pack, friend, explore, wander, noise, beg, perch, pilfer and bring at full strength, threat/rest at half strength. Space uses 0.75 ordered or 0.50 free. Calm against a particular opponent has separate conditions. A stay animal can doze after 1,200 ticks at the post. Follow sprint threshold is max(16 blocks, ring + 4), exits at 75%, creeping with a crouched owner caps walking pace at 0.30. (MindContext.java:166, ObedienceTuning.java:19, CommandDrive.java:24, ObeyHandoff.java:22, Obey.java:85, Obey.java:120, BehaviorTuning.java:75, mind.json:rest.stay_drowse_ticks.)

### From an intention to movement

A hunting Night Fury can creep or look for cover. A Gronckle can stand or close but its ground flank and creep aptitudes are both zero. The same target can therefore produce different routes even with the same species-level combat rules. At close range the selector drops concealment options. Speed Stinger's body and data disable air movement. (species/nightfury.json:movement.styles, species/gronckle.json:movement.styles, species/speed_stinger.json:movement.AIR, SpeedStingerEntity.java:36, MoveStyles.java:119.)

The handoff supplies an estimated subject, facing, velocity and girth. Combat also supplies attention, health, frustration, distance band, quiet time, handedness and fear. The runner refreshes the subject, drops a changed goal, tests the premise after 10 evaluations, then retains, finishes or replaces the pattern. The goal identity includes situation, subject UUID and rounded distance bounds. Reaching the same point or waiting on a solve suppresses redundant route orders. Failure can lead to reselection in the same update. (FaunaMind.java:1246, FaunaMind.java:1316, FaunaMind.java:1358, Brief.java:12, ManeuverRunner.java:20, Maneuver.java:45.)

**Selection.** Preferred posture has four coordinates: radial, tangential, covert and grip. Hunt favours forward movement and modest grip, with timidity and being watched increasing concealment. Fighting while hurt or frustrated takes weight off closing. Nerves add tangential movement, bravery counters it. The selector uses species aptitude × trait prior × squared posture affinity, with affinity before squaring equal to max(0, 1 − four-axis Euclidean distance/2). Incumbent gets ×1.08. All-zero legal choices fall back to close with score zero. Priors, bounded 0.6–1.4: close 0.7 + 0.4 bravery + 0.2 aggression; arc/flank 1.1 − 0.2 bravery + 0.2 nerves; withdraw 1.2 − 0.4 aggression; cover/creep/freeze 0.8 + 0.5 nerves − 0.2 bravery; hold 0.7 + 0.3 bravery + 0.3 aggression. (Posture.java:13, MoveStyles.java:129, MoveStyles.java:156, MoveStyles.java:332.)

| Situation | Legal primitives before body/distance filters |
|---|---|
| Hunt | All eight. Hunt issues a stalk brief. (Hunt.java:122, Verbs.java:173, MoveStyles.java:55.) |
| Fight | Close, arc, flank, withdraw, cover, creep. Withdraw can be withheld after a previous retreat or outside opening distance. (MoveStyles.java:40, ManeuverRunner.java:74.) |
| Posture / space | Posture admits arc, withdraw, close. Space admits withdraw and arc. (MoveStyles.java:49, Verbs.java:178.) |
| Court / social | Court admits close, arc, flank. Social admits arc, hold, flank, withdraw, close. (MoveStyles.java:51, Verbs.java:168.) |
| Flee / travel / idle | The selector defines withdraw or cover for flee, all eight by default for travel/idle. Normal Flee sends a direct escape order and records a flee brief for medium selection. It does not submit that brief as a maneuver request. Roaming can also send direct points. (MoveStyles.java:48, Verbs.java:96, Verbs.java:151, FaunaMind.java:1301, FaunaMind.java:1316, Wander.java:72.) |

**Ground patterns.** Air excludes hold, freeze, cover and creep. Spring distance = max(1 block, 1.5 widths) + 2→4 blocks with aggression. Inside that distance cover, creep and freeze are ineligible. The working ring is the greater of outer bound or inner bound + body width, after adding clearance for both bodies. (MoveStyles.java:63, MoveStyles.java:129, MoveStyles.java:211, MoveStyles.java:251, ManeuverTuning.java:66.)

| Style | What the body does and when it finishes |
|---|---|
| Close | Leads a moving target by min(20 ticks, 3 ticks/block × gap). Below grip 0.5 it closes and dwells in contact. At higher grip it passes through and exits beyond the ring. An illegal or stalled leg can fail. (MoveStyles.java:240, CloseManeuver.java:48, CloseManeuver.java:96.) |
| Arc | Advances 45–75° on the chosen hand. Radius correction is full inside the minimum and 35% otherwise. Abandons the premise on closure above 0.45 or opening above 0.45→0.25 with aggression, or excess distance above 4.5→1.5 blocks. (ArcManeuver.java:49, ArcManeuver.java:76, ManeuverTuning.java:78.) |
| Flank | Steps up to 45° toward the rear, samples four points over a 60° fan and accepts a legal point. Behind means facing dot bearing < −0.15. Target rotation over 35° invalidates the selected angle. The target has no reserved flank slot. (FlankManeuver.java:34, FlankManeuver.java:59.) |
| Withdraw | Opens the distance via four directions over 30°, limiting each hop to 10→22 blocks with nerves. Success needs requested separation + 1.5 blocks and ten updates. During fight backoff, fear adds up to 24 blocks and scales gait from half to full. (WithdrawManeuver.java:53, WithdrawManeuver.java:80, ManeuverTuning.java:62, MoveStyles.java:216.) |
| Cover | Samples eight points on a ring, legalises each and tests eye visibility. First occluded point wins, else uses the point attracting least attention. Vantage extends to twice spring range. A route can thus advertise cover on open ground. (CoverManeuver.java:42, CoverManeuver.java:71, ManeuverRunner.java:141.) |
| Creep | Walks at 0.35 × requested pace to a point 0.8 × spring distance short of the subject, updates a moved destination after 2 blocks, reconsiders on spring entry. (CreepManeuver.java:22, CreepManeuver.java:46.) |
| Freeze | Stops completely for the dwell. Can lose the premise if the subject enters spring range. No terrain concealment test is required. (StillManeuver.java:26, StillManeuver.java:37.) |
| Hold | Stops for the same energy-dependent dwell, 13→7 evaluations, without the spring check. High grip/low concealment anchors distinguish it from freeze. (StillManeuver.java:37, ManeuverTuning.java:74, MoveStylesTuning.java:10.) |

**Air patterns and medium.** Air close becomes a stoop through a predicted position with a cleared climb-out. Arc becomes a handed orbit to an accumulated angular sweep. Flank cuts across a rear quarter around 60°. Withdraw breaks away and climbs. Grounding constraints, valid terrain, takeoff capability and movement costs apply before these choices can run. A ground verdict can bias air cost by ×2 and an air verdict by ×0.5. Ground-oriented social, posture and hunting acts select ground preference. Outside those, a flying target >4 blocks off ground, a target >16 blocks higher, or one >20 blocks away running faster than 1.3 × ground speed can warrant air. Elective willingness is mean(bravery, energy) divided by air cost, threshold 0.5. Flee uses fear and how fast the target closes. A changed verdict normally waits two mode-change durations. Water quarry/swim-out overrides run before that hold. (MoveStyles.java:223, StoopManeuver.java:53, OrbitManeuver.java:44, AirFlankManeuver.java:66, BreakManeuver.java:38, Medium.java:67, Medium.java:97, Medium.java:163, MoveStyles.java:302.)

**Same situation, ten different profiles.** Inferred arithmetic using each band's midpoint, a healthy grounded animal hunting a stationary, inattentive subject outside spring range, no incumbent and no restraint on styles. The winning primitive and raw style score are below. This is a comparison of the movement selector conditional on HUNT already running. Species are free to select another drive in play. Inputs: Posture.java:19, MoveStyles.java:119, MoveStyles.java:159, MoveStyles.java:332, MoveStylesTuning.java:4.

| Species | Outside spring | Inside spring | Species evidence |
|---|---|---|---|
| deadly_nadder | creep 0.533 | close 0.485 | species/deadly_nadder.json:traits, species/deadly_nadder.json:movement.styles |
| gronckle | close 0.544 | close 0.544 | species/gronckle.json:traits, species/gronckle.json:movement.styles |
| hideous_zippleback | creep 0.796 | close 0.464 | species/hideous_zippleback.json:traits, species/hideous_zippleback.json:movement.styles |
| hobgobbler | creep 0.698 | withdraw 0.420 | species/hobgobbler.json:traits, species/hobgobbler.json:movement.styles |
| monstrous_nightmare | close 0.610 | close 0.610 | species/monstrous_nightmare.json:traits, species/monstrous_nightmare.json:movement.styles |
| nightfury | creep 0.923 | close 0.466 | species/nightfury.json:traits, species/nightfury.json:movement.styles |
| skrill | close 0.728 | close 0.728 | species/skrill.json:traits, species/skrill.json:movement.styles |
| speed_stinger | creep 0.691 | close 0.565 | species/speed_stinger.json:traits, species/speed_stinger.json:movement.styles |
| terrible_terror | creep 0.812 | close 0.394 | species/terrible_terror.json:traits, species/terrible_terror.json:movement.styles |
| whispering_death | close 0.659 | close 0.659 | species/whispering_death.json:traits, species/whispering_death.json:movement.styles |

**Body output.** A direct flee tests five bearings (0, ±0.8, ±1.6 radians), aiming 24 blocks on ground or 48 in air, preferring a distant reachable pocket cell when trapped. On an ordinary move the route can supply a direct flight line, smoothed ribbon, walking waypoint or mode transition. Steering reuses 16 angular slots. Interest combines route heading and group motion, danger comes from terrain, threats and adjacent bodies. Slots retain the strongest contribution per writer, blur and blend 65% current/35% prior interest, then maximize interest × (1 − danger) with a least-dangerous fallback. With no goal the animal holds. Speed combines energy-adjusted **movement** urgency, confidence, turning, ground break and arrival cut. The actuator stores direction, speed, medium and run flag. In the body, horizontal direction becomes yaw, flight demand becomes pitch limited to ±65°, sprint checks species capability, paralysis can suppress intent. (Verbs.java:96, RouteFollower.java:110, RouteFollower.java:497, ContextRing.java:92, ContextRing.java:108, FaunaMind.java:119, Steering.java:74, Steering.java:99, FaunaBase.java:1685, FaunaBase.java:3173, DragonBase.java:538.)

### Three worked outcomes

1. **A wild Gronckle warms to a keeper (inferred example).** Same-species company starts as PACK 0.7, a player as UNCOMFORTABLE 0.15. Assume a new, visible player, a calm unowned animal, no wall confinement, no recent hit and an individual brave enough for curiosity to win. With bravery 0.8, zero familiarity/fear/anger/arousal and near discount 1, sniff bids 0.28 versus weighted wander 0.035. From zero at default rise 0.5 the first scores are 0.14 and 0.0175. Sniff takes the subject and Solicit approaches at a guarded standoff. After 60 ticks there, the look introduces/habituates the player. A separate calm-company path awards familiarity proportional to elapsed minutes, scaled by fear and individual comfort, then liking up to the underlying pack line. For this nonnegative relation the line is 0.20 (0.15 intensity clamped to [0.20, 0.50]). Once projected as PACK, it can contribute company while nearby. Familiarity itself shuts off sniff, so the animal need not keep sniffing to warm further. Ownership still has a separate courtship path. (species/gronckle.json:relations, species/gronckle.json:traits, species/gronckle.json:drives.weights, SniffDrive.java:33, Arbiter.java:54, SniffHandoff.java:25, Solicit.java:51, Knowledge.java:119, Knowledge.java:1416, Knowledge.java:1625, Courtship.java:686, Bend.java:68, Bend.java:137, Knowledge.java:1262, Knowledge.java:1830.)
2. **One Speed Stinger is hit (inferred example).** A player deliberately hits one member for 20% of maximum health. The server routes a Hurt to the victim and offers witnesses to nearby minds. An observer needs a clear head, sight line to the incident and its own sight range. Same species normally means PACK 0.8, so an observer that knows the victim cares. Outside a spar, a deliberate blow to that friend can bend the attacker's relation to ATTACKS with at least 0.40 + 0.20 = 0.60 intensity and record anger. The victim's own injury instead splits learned fear and anger by courage, aggression, condition and cornering. Enmity, warning and flight compete on each mind. A different observer that only detects startled packmates can flee if ≥0.34 of qualifying represented packmates startled within 30 ticks and their mean horizontal velocity reaches 0.05 blocks/tick. One startled animal out of two qualifies, one out of three falls short. Cohesion and personal courage can instead help a witness stand. A single broadcast does not command every member to attack. (species/speed_stinger.json:relations, FaunaWorldEvents.java:207, FaunaWorldEvents.java:238, FaunaWorldEvents.java:265, Perception.java:130, Knowledge.java:817, Knowledge.java:1024, Knowledge.java:1830, Bend.java:148, Witness.java:16, ThreatDrive.java:66, ThreatDrive.java:134, Herd.java:41, FaunaMind.java:388, Courage.java:13.)
3. **A tamed animal refuses STAY (inferred example).** Take an owned Nadder with settled compliance 0.20 after hunger/fear/absence penalties and worst alarm 0.80. A regular player command tests listening = max(0.20, 0.30) against demand = 0.10 + 0.40 × 0.80 = 0.42. It fails before command application, shows three angry particles, sends the requester a refusal and locks out another attempt at that stance for 40 ticks. This is a deterministic consequence of perceived danger and learned compliance. A second outcome is possible even after an accepted order: with listening/share 0.40, the command bid is 0.28. A Nadder's raw fear score of 0.8, weighted by 1.15 and half-strength restraint, gives 0.736 before smoothing. If command is incumbent at 0.28, the challenger must reach 0.364. Its authored rise 0.85 from zero reaches about 0.626 on one score. The dragon flees, while the stored command can win again when the fear subsides. (species/deadly_nadder.json:drives.weights, species/deadly_nadder.json:drives.smoothing, CommandComponent.java:169, CommandComponent.java:198, CommandComponent.java:313, Obedience.java:47, Obedience.java:101, Demand.java:9, CommandDrive.java:24, MindContext.java:181, ObedienceTuning.java:22, Arbiter.java:54, Arbiter.java:131, FaunaMind.java:1493.)

### Authority, replication and persistence

The server owns perception, knowledge, reservoir refresh, scoring, smoothing, selecting, subject election and route decisions. The client receives the resulting visible state: six traits at 5 bits each, wariness at 8 bits, activity ordinal, begging/eating/refusal flags, stance and signed regard, separate pose bits and whether the order currently holds. Expression events go to tracking clients. Client tick consumes visual events. Food level is separately synchronized. Raw bids, stored urgency arrays, target rankings and path-search frontiers do not appear in these packets. (FaunaBase.java:647, FaunaTicker.java:156, FaunaMind.java:428, FaunaBase.java:1838, FaunaBase.java:1883, FaunaBase.java:1909, AnimSignalSync.java:19, AnimSignalSync.java:28, AnimSignalSync.java:43, AnimSignalSync.java:71, FaunaNeedsSystem.java:224, FaunaBase.java:2800.)

Mind save/load delegates to age/last tick, reservoir Sleep, the selected faculties, social book, obedience and courtship. The food component saves food points, saturation, exhaustion, heal timer and fractional time-drain accumulator. Obedience saves last owner evidence and post coordinates, then recomputes current compliance. Age does persist, but current drive, scores, subject, maneuver, route, company debt and pair-session maps have no entry in the mind save. UUID/profile regenerates personality. Faculty save is a hook, not a promise every transient observation survives. (MindClock.java:15, FaunaMind.java:1595, Reservoirs.java:34, FaunaNeedsSystem.java:261, Obedience.java:125, SocialBook.java:635, PairSession.java:13, FaunaMind.java:346.)

| State | Save or rebuild | What other clients receive |
|---|---|---|
| Order and resources | Command component saves stance/modifier selections and home. Separate needs and stamina components save food, saturation, exhaustion, regen pause and current stamina. (CommandComponent.java:62, FaunaNeedsSystem.java:261, FaunaStaminaSystem.java:132.) | Command, modifier, command-held, stamina and food level are chassis data. (FaunaBase.java:381, FaunaBase.java:398, FaunaBase.java:659, FaunaNeedsSystem.java:224.) |
| Personal relationships | Social rows keep UUID, liking, fear, familiarity, anger, bond and ritual marker. Separate records keep bouts, held relation bands, learned kind tendencies and individuals absent from the live tracker. Courtship keeps rung, buck/touch progress and current ask. (SocialBook.java:626, SocialBook.java:661, SocialBook.java:674, SocialBook.java:704, Courtship.java:775.) | The regular mind signals publish current stance/regard and activity. Individual attention, memory rows and partial pair rounds stay server-side on this path. (FaunaMind.java:428, FaunaBase.java:1883, PairSession.java:13.) |
| Environmental memory | Places saves danger marks with location, severity and age. Chests saves location, opener and time. Noises, Bedding, Larder, Beckons and Territory inherit the empty faculty save/load hooks in the supplied source. (Places.java:173, Chests.java:68, Faculty.java:14, Noises.java:7, Bedding.java:15, Larder.java:17, Beckons.java:8, Territory.java:13.) | Their downstream alert, sleep or action can be visible through poses or expression events. (FaunaBase.java:1838, FaunaBase.java:1909, Investigate.java:46, Rest.java:75.) |
| Target and locomotion | Current holder/target, filtered bids, route and maneuver state are constructed in memory. The body also gates autonomous drive while rider-steered or AI-disabled. (FaunaMind.java:308, FaunaMind.java:1595, RouteFollower.java:497, FaunaBase.java:3164.) | Movement and poses are observable. Neither route-search internals nor the ranked list of legal styles is part of the normal animation message. (FaunaTicker.java:190, FaunaBase.java:1883, AnimSignalSync.java:43.) |

### Numerical reference for section 2

**Central defaults.** Each bullet gives a full key in the shipped common sheet. A range is the low/high pair at input 0/1. Code fallback and shipped value agree for these keys. A cached species override, when present, takes precedence. (MindSheet.java:117, MindSheet.java:135.)

- drives.aloof_line = 0.5 (dimensionless). mind.json:drives.aloof_line, SocialTuning.java:20.
- drives.content_theta = 1.5 → 0.3 by appetite (dimensionless). mind.json:drives.content_theta, SocialTuning.java:57.
- drives.pack_theta = 0.75 → 0.25 by sympathy (dimensionless). mind.json:drives.pack_theta, SocialTuning.java:35.
- drives.rival_theta = 0.7 → 0.2 by aggression (dimensionless). mind.json:drives.rival_theta, SocialTuning.java:9.
- drives.space_theta = 0.8 → 0.1 by crowd_response (dimensionless). mind.json:drives.space_theta, SocialTuning.java:58.
- survival.enmity_theta = 0.45 → 0.12 by courage (dimensionless). mind.json:survival.enmity_theta, SurvivalTuning.java:21.
- survival.pilfer_theta = 0.6 → 0.15 by boldness (dimensionless). mind.json:survival.pilfer_theta, SurvivalTuning.java:50.
- survival.prey_theta = 0.7 → 0.3 by aggression (dimensionless). mind.json:survival.prey_theta, SurvivalTuning.java:14.
- survival.stuck_theta = 0.5 (dimensionless). mind.json:survival.stuck_theta, SurvivalTuning.java:39.
- survival.threat_theta_timid = 0.25 (dimensionless). mind.json:survival.threat_theta_timid, SurvivalTuning.java:7.
- crowding.guard_sympathy_share = 0.6 (dimensionless). mind.json:crowding.guard_sympathy_share, CrowdingTuning.java:8.
- crowding.huddle_bodies = 0.25 → 1.75 by guardedness (additional body widths). mind.json:crowding.huddle_bodies, CrowdingTuning.java:7.
- crowding.solicit_sight_share = 0.3 (dimensionless). mind.json:crowding.solicit_sight_share, CrowdingTuning.java:12.
- crowding.solicit_space_fraction = 0.8 (dimensionless). mind.json:crowding.solicit_space_fraction, CrowdingTuning.java:9.
- crowding.space_bodies = 3.0 → 8.0 by guardedness (body widths). mind.json:crowding.space_bodies, CrowdingTuning.java:6.
- bend.befriend_slack = 0.1 (dimensionless). mind.json:bend.befriend_slack, BendTuning.java:8.
- bend.cornered_relief = 0.2 (dimensionless). mind.json:bend.cornered_relief, BendTuning.java:12.
- bend.defend_floor = 0.4 (dimensionless). mind.json:bend.defend_floor, BendTuning.java:16.
- bend.fight_band = 0.1 (dimensionless). mind.json:bend.fight_band, BendTuning.java:11.
- bend.fight_line = 0.5 (dimensionless). mind.json:bend.fight_line, BendTuning.java:10.
- bend.remembered_individuals = 16 (courters). mind.json:bend.remembered_individuals, BendTuning.java:15.
- bend.tolerance_pack_max = 0.8 (dimensionless). mind.json:bend.tolerance_pack_max, BendTuning.java:7.
- bend.tolerance_span = 0.5 (dimensionless). mind.json:bend.tolerance_span, BendTuning.java:6.
- obedience.absence_power = 1.5 (dimensionless). mind.json:obedience.absence_power, ObedienceTuning.java:16.
- obedience.absence_ticks = 12000 (ticks at bond level 1). mind.json:obedience.absence_ticks, ObedienceTuning.java:15.
- obedience.baseline = 0.3 (dimensionless). mind.json:obedience.baseline, ObedienceTuning.java:17.
- obedience.c_eq_base = 0.15 (dimensionless). mind.json:obedience.c_eq_base, ObedienceTuning.java:7.
- obedience.c_eq_steadiness_weight = 0.15 (dimensionless). mind.json:obedience.c_eq_steadiness_weight, ObedienceTuning.java:8.
- obedience.c_eq_sympathy_weight = 0.1 (dimensionless). mind.json:obedience.c_eq_sympathy_weight, ObedienceTuning.java:9.
- obedience.d_follow_base = 0.1 (dimensionless). mind.json:obedience.d_follow_base, ObedienceTuning.java:28.
- obedience.d_follow_danger = 0.5 (dimensionless). mind.json:obedience.d_follow_danger, ObedienceTuning.java:29.
- obedience.d_stay_base = 0.1 (dimensionless). mind.json:obedience.d_stay_base, ObedienceTuning.java:26.
- obedience.d_stay_threat = 0.4 (dimensionless). mind.json:obedience.d_stay_threat, ObedienceTuning.java:27.
- obedience.late_line = 0.9 (dimensionless). mind.json:obedience.late_line, ObedienceTuning.java:14.
- obedience.quarrel_free = 0.5 (dimensionless). mind.json:obedience.quarrel_free, ObedienceTuning.java:25.
- obedience.quarrel_ordered = 0.75 (dimensionless). mind.json:obedience.quarrel_ordered, ObedienceTuning.java:24.
- obedience.w_anger = 0.5 (dimensionless). mind.json:obedience.w_anger, ObedienceTuning.java:12.
- obedience.w_fatigue = 0.25 (dimensionless). mind.json:obedience.w_fatigue, ObedienceTuning.java:13.
- obedience.w_fear = 0.75 (dimensionless). mind.json:obedience.w_fear, ObedienceTuning.java:11.
- obedience.w_hunger = 0.55 (dimensionless). mind.json:obedience.w_hunger, ObedienceTuning.java:10.
- obedience.word_floor = 0.6 (dimensionless). mind.json:obedience.word_floor, ObedienceTuning.java:18.
- fatigue.exertion = 2 (dimensionless). mind.json:fatigue.exertion, ReservoirTuning.java:10.
- fatigue.spent_regen = 0.3 (dimensionless). mind.json:fatigue.spent_regen, ReservoirTuning.java:11.
- hunger.drain_per_day = 13 (food points per day). mind.json:hunger.drain_per_day, FaunaNeedsSystem.java:24.
- hunger.time_floor = 30 (food points). mind.json:hunger.time_floor, FaunaNeedsSystem.java:25.
- reservoir.sleep_fill_ticks = 6000 → 3000 by energy (ticks to restore full debt). mind.json:reservoir.sleep_fill_ticks, ReservoirTuning.java:8.
- rest.stay_drowse_ticks = 1200 (ticks). mind.json:rest.stay_drowse_ticks, ComfortTuning.java:15.
- larder.loom_heed = 0.45 → 0.9 by guardedness (dimensionless). mind.json:larder.loom_heed, LarderTuning.java:8.
- larder.loom_presence = 0.85 (dimensionless). mind.json:larder.loom_presence, LarderTuning.java:9.
- social.grievous_damage = 8 (health points). mind.json:social.grievous_damage, SocialBookTuning.java:26.
- social.guard_level = 6 (bond level). mind.json:social.guard_level, SocialBookTuning.java:33.
- social.kind_acquaintances = 3 (acquaintance-equivalents). mind.json:social.kind_acquaintances, SocialBookTuning.java:24.
- social.lock_level = 6 (bond level). mind.json:social.lock_level, SocialBookTuning.java:34.
- social.permanent_band = 0.5 (dimensionless). mind.json:social.permanent_band, SocialBookTuning.java:21.
- social.side_level = 6 (bond level). mind.json:social.side_level, SocialBookTuning.java:32.
- social.stickiness = 0.9 (dimensionless). mind.json:social.stickiness, SocialBookTuning.java:11.

**Social thresholds in use.** Familiarity reduces the effect of ordinary opinion updates by a factor of 1 − 0.9 × familiarity. Kind-level warmth/fear/anger aggregates weighted observations and divides by three acquaintance-equivalents. The 16-individual cap evicts the lowest stored courtship rung other than the current writer. Grievous damage (8 HP) grades a second, squared weapon-cost component alongside the relative wound when computing betrayal. Side level 6 lets an owned animal take its owner’s side outside STAY and household conflicts; word has a minimum strength of 0.6. Guard and lock level 6 gate mounted enemy selection and explicit target lock. These are separate from the bring/rescue unlocks. (SocialBook.java:58, SocialBook.java:356, Courtship.java:757, SocialBookTuning.java:46, Knowledge.java:1645, LockComponent.java:105, LockComponent.java:145, mind.json:social, mind.json:bend.remembered_individuals, mind.json:obedience.word_floor.)

**Declared engine constants.** Grouped by unit. A value here describes the declaration. The behaviour sections identify the active branch where a caller uses a literal, a trait-derived replacement, or a more restrictive body rule. Dimensionless includes fractions, bids, gains, exponents and cost multipliers. A time counted by repeated behaviour updates stretches with the think period.

**ComfortTuning**

- dimensionless — BRING_FIND_BID 0.3, SNIFF_BID 0.35, BRING_CARRY_BID 0.55, REST_THETA_INACTIVE_LANGUID 0.2, REST_THETA_INACTIVE_TIRELESS 0.35, REST_THETA_ACTIVE_LANGUID 0.9, REST_THETA_ACTIVE_TIRELESS 1.0, REST_DOZE_BID 0.85. ComfortTuning.java:6, ComfortTuning.java:7, ComfortTuning.java:9, ComfortTuning.java:10, ComfortTuning.java:11, ComfortTuning.java:12, ComfortTuning.java:13, ComfortTuning.java:14.
- dimensionless — NOISE_CEILING 0.2, EXPLORE_BASE 0.12, EXPLORE_URGENCY 1.0, LOAF_CEILING 0.15, LOAF_THETA_FOND 0.25, LOAF_THETA_ALOOF 0.75. ComfortTuning.java:16, ComfortTuning.java:17, ComfortTuning.java:18, ComfortTuning.java:21, ComfortTuning.java:22, ComfortTuning.java:23.
- ticks — SNIFF_LOOK_TICKS 60, STAY_DROWSE_TICKS 1200, EXPLORE_PAUSE_TICKS 60, EXPLORE_RETRY_TICKS 20. ComfortTuning.java:8, ComfortTuning.java:15, ComfortTuning.java:19, ComfortTuning.java:20.

**DriveTuning**

- dimensionless — WANDER_FLOOR 0.05, SHARPNESS 4.0, DESPERATION 2.0, AMBIENT_CEILING 0.7, OVERWHELMED 0.5. DriveTuning.java:4, DriveTuning.java:5, DriveTuning.java:6, DriveTuning.java:7, DriveTuning.java:8.
- ticks — FREE_SETTLE_TICKS 60, FREE_GROUNDED_TICKS 600. DriveTuning.java:9, DriveTuning.java:10.

**SocialTuning**

- dimensionless — TERRITORY_RADIUS_SPREAD 0.25, RIVAL_THETA 0.7 → 0.2, FIGHT_GRADIENT_RELUCTANT 0.75, FIGHT_GRADIENT_KEEN 0.25, POSTURE_SHARE 0.5, POSTURE_STANDOFF_MULTIPLE 2.0, CONTEST_URGENCY 1.0, BACKDOWN_GAP 0.35. SocialTuning.java:8, SocialTuning.java:9, SocialTuning.java:10, SocialTuning.java:11, SocialTuning.java:12, SocialTuning.java:13, SocialTuning.java:14, SocialTuning.java:15.
- dimensionless — DUEL_JITTER 0.05, YIELD_HP_TIMID 0.65, YIELD_HP_BOLD 0.5, DOM_YIELD_BONUS 0.1, ALOOF_LINE 0.5, DOMINANCE_WEIGHT 0.5, SIZE_WEIGHT 0.3, CONDITION_WEIGHT 0.19999999. SocialTuning.java:16, SocialTuning.java:17, SocialTuning.java:18, SocialTuning.java:19, SocialTuning.java:20, SocialTuning.java:31, SocialTuning.java:32, SocialTuning.java:33.
- dimensionless — NEUTRAL_DOMINANCE 0.5, PACK_THETA 0.75 → 0.25, COMPANY_URGENCY 1.0, INVITE_NEAR_MULTIPLE 1.25, INVITE_FAR_MULTIPLE 2.5, TAG_REARM_MULTIPLE 3.75, TAG_REACH 1.25, INVITE_URGENCY 1.0. SocialTuning.java:34, SocialTuning.java:35, SocialTuning.java:36, SocialTuning.java:38, SocialTuning.java:39, SocialTuning.java:40, SocialTuning.java:41, SocialTuning.java:53.
- dimensionless — CHASE_URGENCY 1.0, FLEE_SHARE 1.0, PLAY_ENERGY_SHARE 0.35, CONTENT_THETA 1.5 → 0.3, SPACE_THETA 0.8 → 0.1, BEG_WILD_CEILING 0.15, BEG_BONDED_CEILING 0.35, PERCH_HOLD 0.1. SocialTuning.java:54, SocialTuning.java:55, SocialTuning.java:56, SocialTuning.java:57, SocialTuning.java:58, SocialTuning.java:59, SocialTuning.java:60, SocialTuning.java:61.
- dimensionless — ASKED_BID 0.35. SocialTuning.java:62.
- ticks — DISPLAY_DWELL_TICKS 60, REFEREED_DWELL_TICKS 200, DISPLAY_CRY_REST_TICKS 6000, MAX_DUEL_TICKS 6000, CONCEDE_GRACE_TICKS 40, SETTLED_COOLDOWN_TICKS 1200, PECKING_ORDER_TICKS 168000, SESSION_STALE_TICKS 12000. SocialTuning.java:21, SocialTuning.java:22, SocialTuning.java:23, SocialTuning.java:24, SocialTuning.java:25, SocialTuning.java:26, SocialTuning.java:27, SocialTuning.java:28.
- ticks — INVITE_DWELL_TICKS 60, MAX_INVITE_TICKS 240, MAX_BOUT_TICKS 300, TAG_IDLE_TICKS 240, TAG_TEASE_PAUSE_TICKS 20, PLAYED_COOLDOWN_KEEN 4800, PLAYED_COOLDOWN_RELUCTANT 48000, SETTLED_KEEP_TICKS 48008. SocialTuning.java:42, SocialTuning.java:43, SocialTuning.java:44, SocialTuning.java:45, SocialTuning.java:47, SocialTuning.java:50, SocialTuning.java:51, SocialTuning.java:52.
- ticks — SPAR_IDLE_TICKS 240, SPAR_DISPLAY_TICKS 200, SPAR_MAX_TICKS 1200, SPAR_COOLDOWN_TICKS 600. SocialTuning.java:63, SocialTuning.java:64, SocialTuning.java:65, SocialTuning.java:66.
- blocks — HOLD_NEAR 4.0, HOLD_FAR 8.0, INVITE_RANGE 16.0. SocialTuning.java:29, SocialTuning.java:30, SocialTuning.java:37.
- count — TAG_TEASE_HOPS 2, MIN_ROUNDS 2, ROUND_SPREAD 1. SocialTuning.java:46, SocialTuning.java:48, SocialTuning.java:49.

**SurvivalTuning**

- dimensionless — THREAT_THETA_BOLD 0.9 × (0.3/0.7)^(1/4), THREAT_THETA_TIMID 0.25, SAFE_SPAN 1.5, FLEE_URGENCY 1.0, RETREAT_REAIM_COS cos(22.5°), PREY_THETA 0.7 → 0.3, PREY_DISTANCE_HALF 0.5, PREY_DISTANCE_EXPONENT 1.5. SurvivalTuning.java:6, SurvivalTuning.java:7, SurvivalTuning.java:9, SurvivalTuning.java:10, SurvivalTuning.java:11, SurvivalTuning.java:14, SurvivalTuning.java:15, SurvivalTuning.java:16.
- dimensionless — PREY_UNREACHABLE_GATE 0.25, CONTRACT_FAR_FLOOR 0.25, ENMITY_THETA 0.45 → 0.12, ENMITY_URGENCY 1.0, PREY_SWITCH_BIAS 2.0, FORAGE_GIFT_FLOOR 0.35, APPETITE_ABSORB_PLACID 0.4, APPETITE_ABSORB_FIERCE 0.95. SurvivalTuning.java:17, SurvivalTuning.java:19, SurvivalTuning.java:21, SurvivalTuning.java:22, SurvivalTuning.java:23, SurvivalTuning.java:24, SurvivalTuning.java:25, SurvivalTuning.java:26.
- dimensionless — WARN_LEAD_SHARE 0.6, WARN_CEILING 0.2, WARN_LIKE_RELIEF 0.75, HUNT_URGENCY 1.0, FLEE_VANTAGE_MULTIPLE 2.0, PATROL_IDLE_MULTIPLE 4, PATROL_URGENCY 1.0, STUCK_THETA 0.5. SurvivalTuning.java:28, SurvivalTuning.java:29, SurvivalTuning.java:30, SurvivalTuning.java:31, SurvivalTuning.java:33, SurvivalTuning.java:35, SurvivalTuning.java:38, SurvivalTuning.java:39.
- dimensionless — STUCK_DECAY_PER_THINK 0.97, UNSTICK_URGENCY 1.0, PANIC_FRACTION 0.34, STARTLE_SPIKE 0.5, PILFER_THETA 0.6 → 0.15. SurvivalTuning.java:40, SurvivalTuning.java:46, SurvivalTuning.java:47, SurvivalTuning.java:49, SurvivalTuning.java:50.
- blocks — FLEE_DISTANCE 24, WAR_SPAN 48.0, STRIKE_RANGE 3.0, PATROL_RANGE_MIN 10, PATROL_RANGE_MAX 40, UNSTICK_RANGE_MIN 8, UNSTICK_RANGE_MAX 24. SurvivalTuning.java:8, SurvivalTuning.java:20, SurvivalTuning.java:32, SurvivalTuning.java:36, SurvivalTuning.java:37, SurvivalTuning.java:44, SurvivalTuning.java:45.
- ticks — FLEE_REAIM_MIN_TICKS 20, PREY_PATIENCE_TICKS 200, PATROL_MIN_INTERVAL_TICKS 40, STUCK_RUNG_TICKS 40, PANIC_MEMORY_TICKS 30. SurvivalTuning.java:12, SurvivalTuning.java:18, SurvivalTuning.java:34, SurvivalTuning.java:43, SurvivalTuning.java:48.
- radians — FLEE_BEARINGS 0, +0.8, −0.8, +1.6, −1.6. SurvivalTuning.java:13.
- count — APPETITE_ABSORB_AXES 2.0, STUCK_FAILURES_TO_ACT 5. SurvivalTuning.java:27, SurvivalTuning.java:41.
- pressure/failure — STUCK_PRESSURE_PER_FAILURE 0.2. SurvivalTuning.java:42.

**BehaviorTuning**

- blocks — BRING_REACH 1.5, RESCUE_PAST 24.0, RESCUE_REAIM 2.0, RESCUE_FLOOR 3.0, RESCUE_RISE 4.0, RESCUE_UNDER 10.0, RESCUE_DESCENT 12.0, WANDER_RANGE_MIN 6. BehaviorTuning.java:4, BehaviorTuning.java:5, BehaviorTuning.java:6, BehaviorTuning.java:8, BehaviorTuning.java:11, BehaviorTuning.java:13, BehaviorTuning.java:16, BehaviorTuning.java:24.
- blocks — WANDER_RANGE_MAX 20, FOLLOW_SPRINT_BLOCKS 16.0, FOLLOW_SIGHT_LIFT 1.0, FOLLOW_SPRINT_RING_MARGIN 4.0, BUCK_RANGE_MIN 10, BUCK_RANGE_MAX 20, BUCK_LIFT_BLOCKS 12, PILFER_ESCAPE_RANGE 12.0. BehaviorTuning.java:25, BehaviorTuning.java:32, BehaviorTuning.java:33, BehaviorTuning.java:36, BehaviorTuning.java:55, BehaviorTuning.java:56, BehaviorTuning.java:58, BehaviorTuning.java:64.
- blocks — LOAF_NEAR 2.0, LOAF_SEAT_TOLERANCE 0.25, PERCH_REACH 1.5. BehaviorTuning.java:66, BehaviorTuning.java:67, BehaviorTuning.java:68.
- ticks — RESCUE_LOOKAHEAD_TICKS 60.0, RESCUE_REALIGHT_TICKS 40, RESCUE_CARRY_TICKS 300, WANDER_PAUSE_MIN 40, WANDER_PAUSE_SPREAD 120, WANDER_RETRY_TICKS 20, FOLLOW_HIDDEN_PATIENCE_TICKS 200, SHOO_STEP_TICKS 40. BehaviorTuning.java:7, BehaviorTuning.java:14, BehaviorTuning.java:15, BehaviorTuning.java:19, BehaviorTuning.java:22, BehaviorTuning.java:26, BehaviorTuning.java:34, BehaviorTuning.java:46.
- ticks — SHOO_WARN_TICKS 80, BUCK_LEG_MIN_TICKS 40, BUCK_REAR_SLOW_TICKS 200, BUCK_REAR_FAST_TICKS 80. BehaviorTuning.java:47, BehaviorTuning.java:57, BehaviorTuning.java:59, BehaviorTuning.java:60.
- dimensionless — RESCUE_LINED 0.7, RESCUE_TURN_URGENCY 0.3, RESCUE_SETTLE_URGENCY 0.5, BRING_URGENCY 0.8, WANDER_URGENCY 1.0, HERD_SYNC 0.75, OBEY_URGENCY 1.0, COMPANION_RING_MULTIPLE 2.0. BehaviorTuning.java:9, BehaviorTuning.java:10, BehaviorTuning.java:17, BehaviorTuning.java:18, BehaviorTuning.java:21, BehaviorTuning.java:23, BehaviorTuning.java:30, BehaviorTuning.java:31.
- dimensionless — FOLLOW_SPRINT_EXIT_SHARE 0.75, FOLLOW_WALK_FLOOR 0.3, FOLLOW_CREEP_SHARE 0.3, REST_URGENCY 1.0, INVESTIGATE_URGENCY 1.0, SHOO_RELEASE_SHARE 0.66, SHOO_URGENCY 0.4, FORAGE_URGENCY 1.0. BehaviorTuning.java:35, BehaviorTuning.java:37, BehaviorTuning.java:38, BehaviorTuning.java:39, BehaviorTuning.java:41, BehaviorTuning.java:48, BehaviorTuning.java:49, BehaviorTuning.java:50.
- dimensionless — SOLICIT_URGENCY 0.3, SOLICIT_RING_MULTIPLE 2.0, BUCK_URGENCY 1.0, PILFER_LUNGE 1.0, PILFER_SIDLE_URGENCY 0.45, PILFER_LUNGE_URGENCY 1.0, LOAF_URGENCY 1.0, PERCH_URGENCY 1.0. BehaviorTuning.java:52, BehaviorTuning.java:53, BehaviorTuning.java:54, BehaviorTuning.java:61, BehaviorTuning.java:62, BehaviorTuning.java:63, BehaviorTuning.java:65, BehaviorTuning.java:69.
- blocks/tick — RESCUE_MIN_PACE 0.5. BehaviorTuning.java:12.
- count — FLIGHT_LEGS 3, ROAM_ATTEMPTS 10, PERCH_REFUSALS 40. BehaviorTuning.java:20, BehaviorTuning.java:42, BehaviorTuning.java:70.
- degrees — FULL_CIRCLE_DEGREES 360, ROAM_POLAR_SPAN_DEG 150, ROAM_POLAR_SPREAD_DEG 75. BehaviorTuning.java:27, BehaviorTuning.java:44, BehaviorTuning.java:45.
- seed integer — SALT_RANGE 1, SALT_ANGLE 2, ROAM_SALT_STEP 31. BehaviorTuning.java:28, BehaviorTuning.java:29, BehaviorTuning.java:43.
- evaluations — REST_SETTLE_TICKS 300. BehaviorTuning.java:40.
- body widths — FORAGE_LEAVE_SLACK_BODIES 0.5. BehaviorTuning.java:51.

**EngageTuning**

- dimensionless — BREATH_MIN_REACHES 2.0, MELEE_SLACK 1.6, FIRING_PACE 1.0, AIR_FIRE_CLOSURE 0.5, BREAK_CLEARANCE_COMMITTED_SHARE 0.35, BREAK_PATIENCE_MAX 0.75, BREAK_PATIENCE_SPREAD 0.5, BREAK_RESUME_SHARE 0.55. EngageTuning.java:4, EngageTuning.java:9, EngageTuning.java:11, EngageTuning.java:12, EngageTuning.java:16, EngageTuning.java:18, EngageTuning.java:19, EngageTuning.java:20.
- dimensionless — SPENT_FLOOR 0.35, OBSERVED_WEIGHT 1.4, COMMIT_RISE_MIN 0.02, COMMIT_RISE_MAX 0.12, COMMIT_FALL_MULTIPLE 2.0, MELEE_INNER_SHARE 0.7. EngageTuning.java:21, EngageTuning.java:22, EngageTuning.java:23, EngageTuning.java:24, EngageTuning.java:25, EngageTuning.java:35.
- blocks — BREATH_MAX_RANGE 20.0, BREATH_STAND_MAX 14.0, CLOSURE_EPSILON 0.75, BREAK_CLEARANCE 8.0, BREAK_BAND_WIDTH 4.0, MELEE_WORKING_STANDOFF 7.0. EngageTuning.java:5, EngageTuning.java:6, EngageTuning.java:14, EngageTuning.java:15, EngageTuning.java:17, EngageTuning.java:34.
- fuel ticks — BURST_WORTH_STARTING 25, BURST_SPENT 4. EngageTuning.java:7, EngageTuning.java:8.
- evaluations — SENSE_LOSS_GRACE 30, CLOSURE_WINDOW 30. EngageTuning.java:10, EngageTuning.java:13.
- ticks — DWELL_MAX_TICKS 30, DWELL_MIN_TICKS 10, BLOW_MEMORY_TICKS 45, COMMITMENT_LAPSE_TICKS 10. EngageTuning.java:26, EngageTuning.java:27, EngageTuning.java:33, EngageTuning.java:36.
- rhythms — LEAP_WAIT_MIN_RHYTHMS 3.0, LEAP_WAIT_MAX_RHYTHMS 8.0. EngageTuning.java:28, EngageTuning.java:29.
- score/evaluation — FRUSTRATION_RISE_PER_THINK 0.02, FRUSTRATION_DECAY_PER_THINK 0.005. EngageTuning.java:30, EngageTuning.java:32.
- score/blow — FRUSTRATION_RELIEF_PER_BLOW 0.39999998. EngageTuning.java:31.

**SteerTuning**

- count — SLOTS 16, PROBE_SAMPLES 3, VERTICAL_RELIEF_STEPS 4, THREAT_SKIRT_MIN 1. SteerTuning.java:7, SteerTuning.java:14, SteerTuning.java:41, SteerTuning.java:52.
- blocks — PROBE_BASE 1.5, PROBE_MAX_REACH 2.5, VERTICAL_REACH 4.0, VERTICAL_DEADZONE 0.5, VERTICAL_RELIEF_MIN 1.0, FLIGHT_FLOOR_COMFORT 2.0, FLIGHT_FLOOR 8.0, FLIGHT_FLOOR_FADE 4.0. SteerTuning.java:8, SteerTuning.java:10, SteerTuning.java:30, SteerTuning.java:31, SteerTuning.java:33, SteerTuning.java:35, SteerTuning.java:36, SteerTuning.java:37.
- blocks — THREAT_DANGER_RANGE 12.0. SteerTuning.java:48.
- dimensionless — PROBE_SPEED_GAIN 1.0, PROBE_FRONT_MIN_RATIO 2.0, DANGER_FALLOFF 0.35, DANGER_BLOCKED 1.0, DANGER_CLIFF 0.8, TEMPORAL_BLEND 0.35, BLUR 0.25, SUBSLOT_LEAN 0.5. SteerTuning.java:9, SteerTuning.java:13, SteerTuning.java:15, SteerTuning.java:16, SteerTuning.java:17, SteerTuning.java:18, SteerTuning.java:19, SteerTuning.java:20.
- dimensionless — TURN_SPEED_FLOOR 0.35, GROUND_TURN_SPEED_FLOOR 0.5, GROUND_TURN_CREEP 0.05, DECEL_FLOOR 0.3, VERTICAL_AVOID_GAIN 1.0, FLIGHT_FLOOR_GAIN 1.0, VERTICAL_RELEASE 0.25, VERTICAL_FLIP_MARGIN 0.5. SteerTuning.java:22, SteerTuning.java:23, SteerTuning.java:25, SteerTuning.java:29, SteerTuning.java:34, SteerTuning.java:38, SteerTuning.java:39, SteerTuning.java:40.
- dimensionless — GOAL_SPREAD_FRACTION 4, GROUND_BREAK_FORWARD 0.3, AIR_SPEED_FLOOR 1.5, THREAT_DANGER_WEIGHT 0.48000002, THREAT_SKIRT_RING_FRACTION 8, THREAT_SKIRT_SPREAD 0.5, THREAT_SKIRT_MAX_RING_FRACTION 4, ALIGNMENT_MULTIPLE 2.0. SteerTuning.java:42, SteerTuning.java:43, SteerTuning.java:47, SteerTuning.java:49, SteerTuning.java:50, SteerTuning.java:51, SteerTuning.java:53, SteerTuning.java:55.
- dimensionless — COHESION_MULTIPLE 2.0, SEPARATION_WEIGHT 0.9, ALIGNMENT_WEIGHT 0.45, COHESION_WEIGHT 0.3, FLOCK_SPREAD_FRACTION 4, SEPARATION_MIN_SHARE 0.75, AFT_ATTENTION 0.35. SteerTuning.java:56, SteerTuning.java:57, SteerTuning.java:58, SteerTuning.java:59, SteerTuning.java:60, SteerTuning.java:61, SteerTuning.java:62.
- step heights — CLIFF_DROP_STEPS 3.0. SteerTuning.java:11.
- body dimensions — PROBE_SIDE_BODIES 0.75, VERTICAL_RELIEF_BODIES 0.5, SEPARATION_BODIES 2.5. SteerTuning.java:12, SteerTuning.java:32, SteerTuning.java:54.
- degrees — TURN_SLOWDOWN_ANGLE 90.0, GROUND_TURN_STOP_ANGLE 135.0, GROUND_TURN_DEAD_BAND_DEGREES 25.0, MAX_FLIGHT_ANGLE_DEGREES 65.0. SteerTuning.java:21, SteerTuning.java:24, SteerTuning.java:26, SteerTuning.java:44.
- seconds — DECEL_RUNWAY_SECONDS 1.0. SteerTuning.java:27.
- ticks/second — TICKS_PER_SECOND 20.0. SteerTuning.java:28.
- radians — MAX_FLIGHT_ANGLE 65π/180, MAX_CLIMB_ANGLE 35π/180. SteerTuning.java:45, SteerTuning.java:46.

**MoveTuning**

- dimensionless — AIR_GROUND_PENALTY 1.25, LAND_DROP_STEEPNESS 2√2, CRUISE_CEILING_MULTIPLE 2, DETOUR_FACTOR 2.5, AERIAL_ARRIVAL_FRACTION 0.6, LOOKAHEAD_ARRIVALS 2.0, SHARP_CORNER_DOT 0.35, STRAIGHT_SEGMENT_DOT 0.85. MoveTuning.java:7, MoveTuning.java:11, MoveTuning.java:13, MoveTuning.java:22, MoveTuning.java:28, MoveTuning.java:31, MoveTuning.java:32, MoveTuning.java:33.
- dimensionless — DIVE_SLOPE tan(50°), GLIDE_SLOPE tan(20°), FLARE_RUNWAY 2.5. MoveTuning.java:39, MoveTuning.java:40, MoveTuning.java:42.
- path cost — HAZARD_AIR_MARGIN 2.0, TAKEOFF_COST 8.0, LAND_COST 8.0, WATER_ENTER_COST 4.0, WATER_EXIT_COST 4.0, SPLASH_DOWN_COST 6.0, CLIMB_ON_COST 5.0, CLIMB_OFF_COST 5.0. MoveTuning.java:8, MoveTuning.java:9, MoveTuning.java:10, MoveTuning.java:14, MoveTuning.java:15, MoveTuning.java:16, MoveTuning.java:17, MoveTuning.java:18.
- path cost — UNSUPPORTED_CENTRE_MALUS 2.5. MoveTuning.java:23.
- lattice steps — SKY_CLEARANCE_STEPS 4. MoveTuning.java:12.
- queue visits — NODE_CAP 5000. MoveTuning.java:19.
- blocks — SNAPSHOT_PAD 24, MIN_RANGE 64.0, MIN_SEGMENT 5.0, ARRIVAL_MARGIN 0.5, AIR_LATTICE_MIN_SPACING 2, SURFACE_ARRIVAL_MARGIN 2.0, STEP_DOWN_TOLERANCE 2.0, LOS_RAY_ELEVATION 0.5. MoveTuning.java:20, MoveTuning.java:21, MoveTuning.java:24, MoveTuning.java:26, MoveTuning.java:27, MoveTuning.java:29, MoveTuning.java:30, MoveTuning.java:34.
- blocks — STUCK_MIN_DISPLACEMENT 2.5, FLARE_HEIGHT 3.0, CLOSED_GOAL_SLOP 4, DOOR_THREAD_BLOCKS 3.0, DOOR_THREAD_LATERAL 1.0, DOOR_LINE_TOLERANCE 0.05, HOP_REACH 1.0, INVALIDATE_RANGE 8.0. MoveTuning.java:37, MoveTuning.java:41, MoveTuning.java:44, MoveTuning.java:46, MoveTuning.java:47, MoveTuning.java:48, MoveTuning.java:49, MoveTuning.java:50.
- count — MAX_SEGMENTS 6, STUCK_REPLANS 2, DOOR_LOOKAHEAD_NODES 4, LANDING_ATTEMPTS 3. MoveTuning.java:25, MoveTuning.java:38, MoveTuning.java:45, MoveTuning.java:52.
- ticks — SOLVE_BUDGET_TICKS 60, STUCK_WINDOW_TICKS 80, CLOSED_GOAL_TICKS 40, GROUND_BREAK_BUDGET_TICKS 40. MoveTuning.java:35, MoveTuning.java:36, MoveTuning.java:43, MoveTuning.java:51.

**RibbonTuning**

- degrees — L1_TURN_DEGREES 90.0. RibbonTuning.java:4.
- count — ARC_SAMPLES 3, AIM_BISECTIONS 3, PROJECT_WINDOW 2. RibbonTuning.java:5, RibbonTuning.java:6, RibbonTuning.java:8.
- dimensionless — FLYOVER_LEG_SHARE 0.5. RibbonTuning.java:7.
- radians — APPROACH_BEARINGS 0, π/2, −π/2, π. RibbonTuning.java:9.

**ManeuverTuning**

- blocks² — ABSORB_EPS_SQ 1.0. ManeuverTuning.java:6.
- evaluations — BLOCKED_TOLERANCE_TICKS 20, MIN_BEAT_TICKS 10, PREMISE_GRACE_TICKS 10, MIN_BEAT_TICKS_FAST 7, MIN_BEAT_TICKS_SLOW 13. ManeuverTuning.java:7, ManeuverTuning.java:16, ManeuverTuning.java:17, ManeuverTuning.java:51, ManeuverTuning.java:52.
- blocks — FLIGHT_CLEARANCE 4.0, ARRIVAL_SLACK 1.5, REAIM 2.0, PROGRESS_EPS 0.35, ARC_RECENTRE 2.5, WITHDRAW_HOP_MAX 16.0, WITHDRAW_RELEASE_SLACK 1.5, COVER_BAND_SLACK 3.0. ManeuverTuning.java:8, ManeuverTuning.java:9, ManeuverTuning.java:11, ManeuverTuning.java:15, ManeuverTuning.java:22, ManeuverTuning.java:32, ManeuverTuning.java:35, ManeuverTuning.java:37.
- blocks — SPRING_MARGIN 3.0, ARC_RETREAT_DISTANCE_EXTRA 3.0, SPRING_MARGIN_MIN 2.0, SPRING_MARGIN_MAX 4.0, WITHDRAW_HOP_MIN 10.0, WITHDRAW_HOP_MAX_CAP 22.0, ARC_RETREAT_DISTANCE_EXTRA_MIN 4.5, ARC_RETREAT_DISTANCE_EXTRA_MAX 1.5. ManeuverTuning.java:39, ManeuverTuning.java:46, ManeuverTuning.java:47, ManeuverTuning.java:48, ManeuverTuning.java:49, ManeuverTuning.java:50, ManeuverTuning.java:55, ManeuverTuning.java:56.
- body widths — ARRIVAL_BODIES 1.5, SPRING_BODIES 1.5. ManeuverTuning.java:10, ManeuverTuning.java:40.
- prediction ticks/block — TICKS_PER_BLOCK 3.0. ManeuverTuning.java:12.
- prediction ticks — MAX_LEAD_TICKS 20. ManeuverTuning.java:13.
- evaluations/block — ABORT_TICKS_PER_BLOCK 6.0. ManeuverTuning.java:14.
- count — AIR_BEATS_BEFORE_LANDING 4, FLANK_SAMPLES 4, WITHDRAW_SAMPLES 4, COVER_SAMPLES 8. ManeuverTuning.java:18, ManeuverTuning.java:26, ManeuverTuning.java:31, ManeuverTuning.java:38.
- ticks — AIR_QUIET_TICKS 160. ManeuverTuning.java:19.
- degrees — ARC_LEG_DEGREES 45.0, ARC_LEG_SPREAD 30.0, FLANK_SPREAD_DEGREES 60.0, FLANK_REAIM_DEGREES 35.0, WITHDRAW_SPREAD_DEGREES 30.0. ManeuverTuning.java:20, ManeuverTuning.java:21, ManeuverTuning.java:27, ManeuverTuning.java:28, ManeuverTuning.java:30.
- dimensionless — ARC_RADIUS_EASE 0.35, ARC_OPEN_EASE 1.0, FLANK_BEHIND_DOT -0.15, BACK_OFF_RUN_FEAR 0.5, BACK_OFF_PACE 0.5, CREEP_PACE 0.35, SPRING_SCALE 1.0, CREEP_ARRIVE_OF_UNSCALED_SPRING 0.8. ManeuverTuning.java:23, ManeuverTuning.java:24, ManeuverTuning.java:29, ManeuverTuning.java:33, ManeuverTuning.java:34, ManeuverTuning.java:36, ManeuverTuning.java:41, ManeuverTuning.java:42.
- dimensionless — CREEP_ARRIVE_SHARE 0.8, COVER_VANTAGE_MULTIPLE 2.0, STREAM_PASS_SLANT √2. ManeuverTuning.java:43, ManeuverTuning.java:44, ManeuverTuning.java:57.
- blocks/tick — COMMITTED_CLOSURE 0.45, ARC_RETREAT_OPENING_THRESHOLD 0.35, ARC_RETREAT_OPENING_MIN 0.45, ARC_RETREAT_OPENING_MAX 0.25. ManeuverTuning.java:25, ManeuverTuning.java:45, ManeuverTuning.java:53, ManeuverTuning.java:54.

**MediumTuning**

- dimensionless — AERIAL_ELECT 0.5, ELECT_BIAS 0.5, GROUNDED_BIAS 2.0, AMBIENT_MARGIN 1.5, FLEE_SPEED_MARGIN 1.3. MediumTuning.java:4, MediumTuning.java:5, MediumTuning.java:6, MediumTuning.java:10, MediumTuning.java:11.
- blocks — GROUND_REACH_CLIMB 16.0, FLIGHT_GAP 4.0, FLEE_ESCALATE_RANGE 20.0, SWIM_OUT_RANGE 24.0. MediumTuning.java:7, MediumTuning.java:8, MediumTuning.java:9, MediumTuning.java:12.

**MoveStylesTuning**

- dimensionless — CLOSE (0.9, 0.05, 0.05, 0.62), ARC (0.3, 0.8, 0.1, 0.65), FLANK (0.75, 0.7, 0.15, 0.75), WITHDRAW (0.2, 0.15, 0.1, 0.15), COVER (0.35, 0.25, 0.6, 0.35), CREEP (0.85, 0.05, 0.55, 0.4), FREEZE (0.1, 0.0, 0.75, 0.2), HOLD (0.35, 0.05, 0.05, 0.95). MoveStylesTuning.java:4, MoveStylesTuning.java:5, MoveStylesTuning.java:6, MoveStylesTuning.java:7, MoveStylesTuning.java:8, MoveStylesTuning.java:9, MoveStylesTuning.java:10, MoveStylesTuning.java:11.
- dimensionless — HOLD_BONUS 1.08, PRIOR_MIN 0.6, PRIOR_MAX 1.4, PRESS_BASE 0.7, PRESS_BRAVERY 0.4, PRESS_TENACITY 0.2, STAND_BRAVERY 0.3, STAND_TENACITY 0.3. MoveStylesTuning.java:13, MoveStylesTuning.java:14, MoveStylesTuning.java:15, MoveStylesTuning.java:16, MoveStylesTuning.java:17, MoveStylesTuning.java:18, MoveStylesTuning.java:19, MoveStylesTuning.java:20.
- dimensionless — ANGLE_BASE 1.1, ANGLE_BRAVERY 0.2, ANGLE_CONCERN 0.2, HIDE_BASE 0.8, HIDE_CONCERN 0.5, HIDE_BRAVERY 0.2, LETGO_BASE 1.2, LETGO_TENACITY 0.4. MoveStylesTuning.java:21, MoveStylesTuning.java:22, MoveStylesTuning.java:23, MoveStylesTuning.java:24, MoveStylesTuning.java:25, MoveStylesTuning.java:26, MoveStylesTuning.java:27, MoveStylesTuning.java:28.
- dimensionless — ARC_PACE 1.0. MoveStylesTuning.java:29.
- axis count — POSTURE_AXES 4. MoveStylesTuning.java:12.

**PostureTuning**

- dimensionless — STALK_BASE 0.5, STALK_TIMIDITY 0.15, STALK_OBSERVED 0.1, HUNT_GRIP_BASE 0.19, HUNT_GRIP_AGGRESSION 0.1, FIGHT_RADIAL_BASE 0.45, FIGHT_RADIAL_AGGRESSION 0.5, FIGHT_RADIAL_WOUND 0.95. PostureTuning.java:4, PostureTuning.java:5, PostureTuning.java:6, PostureTuning.java:7, PostureTuning.java:8, PostureTuning.java:9, PostureTuning.java:10, PostureTuning.java:11.
- dimensionless — FIGHT_TANGENTIAL_BASE 0.35, FIGHT_TANGENTIAL_NERVES 0.5, FIGHT_TANGENTIAL_BRAVERY 0.3, FIGHT_NERVES_AGGRESSION_DAMP 0.8, FIGHT_COVERT 0.27, FIGHT_TANGENTIAL_STRAIN 0.5, FIGHT_RADIAL_STRAIN 0.45, GRIP_BASE 0.3. PostureTuning.java:12, PostureTuning.java:13, PostureTuning.java:14, PostureTuning.java:15, PostureTuning.java:16, PostureTuning.java:17, PostureTuning.java:18, PostureTuning.java:19.
- dimensionless — GRIP_BRAVERY 0.4, GRIP_AGGRESSION 0.3, GRIP_WOUND 1.0, DISPLAY_RADIAL 0.3, DISPLAY_TANGENTIAL_BASE 0.6, DISPLAY_TANGENTIAL_AGGRESSION 0.3, SPACE_RADIAL 0.25, SPACE_TANGENTIAL_BASE 0.2. PostureTuning.java:20, PostureTuning.java:21, PostureTuning.java:22, PostureTuning.java:23, PostureTuning.java:24, PostureTuning.java:25, PostureTuning.java:26, PostureTuning.java:27.
- dimensionless — SPACE_TANGENTIAL_AGGRESSION 0.45, FLEE_TANGENTIAL 0.15, FLEE_COVERT_BASE 0.4, FLEE_COVERT_WOUND 0.5, COURT_RADIAL 0.85, COURT_TANGENTIAL 0.35, COURT_GRIP 0.7, SOCIAL_RADIAL 0.4. PostureTuning.java:28, PostureTuning.java:29, PostureTuning.java:30, PostureTuning.java:31, PostureTuning.java:32, PostureTuning.java:33, PostureTuning.java:34, PostureTuning.java:35.
- dimensionless — SOCIAL_TANGENTIAL 0.5, SOCIAL_GRIP 0.6. PostureTuning.java:36, PostureTuning.java:37.

## 3. Cost and scaling

- **Cadence.** Every active server AI tick checks nearest player against max(48 blocks, half simulation range), with a search radius one block beyond that line. UUID hash mod 20 staggers work. Senses and reservoirs refresh every 20 ticks. Knowledge, drive scoring, arbitration, behaviour, maneuver and route tick every 2 ticks near, every 8 far. Identity, steering and actuation still run each active tick. Paused/downed minds collapse on entry. Because rise is per score while decay uses elapsed ticks, identical danger can take four times as many world ticks to rise far away. At rise 0.5, three evaluations close 87.5% of a fixed gap. (FaunaTicker.java:92, FaunaTicker.java:117, Phase.java:3, Arbiter.java:54.)
- **Per animal.** Let K be retained bodies, D composed drives, M remembered morsels and O offers. Raw/smoothed score arrays cost O(D). Many drives rescan K, with nested work, e.g. evaluating each offer searches K for its holder, and forage candidate scoring can re-evaluate arousal over K. A rough ordinary score-pass accounting includes D, D×K, O×K and M×K terms before other lookups. Preserving one filtered, non-lost snapshot per age/edit count saves list construction across scores, while estimates, repeated shadow calculations and allocations still cost time. Per-profile mind tuning caches a resolved entry array. The ten profiles cap K at 6–20 after knowledge integration. Sensing/event discovery can still examine more entities than K. (Arbiter.java:23, MindContext.java:64, MindSheet.java:135, BegDrive.java:94, ForageDrive.java:36, Arousal.java:11, WarnDrive.java:61, Knowledge.java:1552, FaunaWorldEvents.java:269, species/skrill.json:social.trackerCapacity, species/nightfury.json:social.trackerCapacity.)
- **Every moving tick.** The mind rebuilds companion and neighbour lists, estimates positions, gathers threat points and feeds the steering ring even on ticks between thinks. At most 16 × 3 directional terrain samples for an ordinary active ground goal, with early exits per slot. At 50 or 100 active animals that reach the probe this is up to 2,400 or 4,800 directional samples per tick (inferred arithmetic, excludes inner collision/height work). A no-goal animal returns before terrain probes. A nearer body gets separation inside 2.5 widths, alignment inside 5, cohesion inside 10, using at least one block for width. A general neighbour must be visible, non-player, sufficiently wide and distinct from the combat target. (FaunaMind.java:119, FaunaMind.java:357, FaunaTicker.java:190, Flock.java:14, Steering.java:74, Steering.java:266.)
- **Group and event work.** One hit queries entities within the largest species sight radius, distance-filters them and performs observer-specific sight checks. The work repeats per hit, not per herd. Dense groups generating many hits therefore multiply observer work. Pair sessions use shared maps, canonical paired identities and a once-per-game-time stale sweep even though every mind calls it. Live idle limit 12,000 ticks. Settled records retained for up to 48,008 ticks in this sweep. One larder snub lasts 6,000 ticks and retains up to eight IDs. The courtship rung limit of 16 applies to courters, separately from K. (FaunaWorldEvents.java:207, FaunaWorldEvents.java:265, Perception.java:130, PairSession.java:13, PairSession.java:88, FaunaTicker.java:217, SocialTuning.java:52, Larder.java:82, Courtship.java:757.)
- **Navigation.** A follower refuses a second request while solving, suppresses the same reached goal and a closed goal within four Manhattan blocks for 40 ticks, tries a direct flight route, then requests a terrain source. A fixed pool of max(2, CPU count/2) works through requests. Stale generations can skip the solve or be discarded on delivery. One search pass stops on the 5,000th queue-loop visit; ground-first/air-column and fallback passes mean this is not an absolute per-animal or per-tick total. Server-side delivery drains the available results. Pocket measurement has its own single worker, one 1,024-cell chunk in flight, with 16,384 cells per measurement. Another request while queued can arrange a remeasure. (RouteFollower.java:497, RouteFollower.java:530, RouteFollower.java:666, AsyncSolver.java:13, AsyncSolver.java:33, AsyncSolver.java:66, NavSolver.java:44, NavSolver.java:186, PocketQueue.java:12, PocketQueue.java:38, PocketQueue.java:67.)
- **Interpretation for Nublar (inferred).** A shortlist reduces relationship work but cannot guarantee that every member of a 100-animal herd knows a particular witness. Per-animal async path work and constant-rate steering have different costs. The reference has no measured Nublar tick time. Nublar already specifies tests at herd scale, a path budget, and a correctness guard for immediate movement. Compare 20, 50 and 100 in a single group, plus five groups of 20, before extrapolating a dragon cost. (Knowledge.java:1552, FaunaTicker.java:117, Steering.java:266, reports/Dinosaur AI and pathfinding plan changes.md §4 and §6, docs/plan/engineering-backlog.md F2.5 and BH.1, D297–D298.)

## 4. Faults and limits

1. **Inert species switch bias.** Nadder/Night Fury/Skrill author 2.0, Nightmare 2.5. The Java species profile reads weights, smoothing and composition but has no switch-bias field. Drive switching uses a 30% band with a 0.95 ceiling; target switching takes an explicit argument usually fixed at 2.0. Tuning these four JSON numbers cannot produce the advertised species difference through either path. (species/deadly_nadder.json:drives.switchBias, species/nightfury.json:drives.switchBias, species/skrill.json:drives.switchBias, species/monstrous_nightmare.json:drives.switchBias, SpeciesProfile.java:138, SpeciesProfile.java:162, SpeciesProfile.java:288, Arbiter.java:131, Election.java:13.)
2. **Sniff loses its activity name in transit.** It is composed in the standard repertoire. The built-in ordinal list omits it and there is no supplied BoD registration for it. Lookup yields −1, serialized as 0 and decoded as NONE. Subject, posture and expression can still give the client evidence of the inspection. (Natures.java:78, Drives.java:8, Drives.java:63, AnimSignalSync.java:19, SniffHandoff.java:33, FaunaBase.java:1883.)
3. **Hobgobbler has an unusable perch pursuit.** Its Java nature includes perch plus beckons, but its actual profile explicitly disables perching. Body capability fitting asks only for Halter. The physical perch method requires canPerch. Terrible Terror supplies the enabling flag. Inferred consequence: a repertoire listing alone overstates which dragon can sit on a shoulder. (DragonNatures.java:24, Nature.java:93, HobgobblerEntity.java:25, TerribleTerrorEntity.java:25, Perch.java:46, FaunaBase.java:1282.)
4. **Flock centre depends on world coordinates.** Alignment downweights mates behind the animal. Cohesion also multiplies each mate's absolute position by attention, then divides by the number of mates, not the sum of weights. Inferred example: a single mate at x=1,000 with weight below 1 yields a “centre” at x<1,000 even before subtracting the observer position. Translating the encounter changes the steering result. Use relative displacements or normalize by total weight in an independent implementation. (Flock.java:34, Flock.java:49, Flock.java:61.)
5. **Mixed clocks change gameplay at distance.** Smoothed rise and several local dwell/stall counters advance per think; drive decay, day phase and many session deadlines use world ticks. At the LOD boundary response latency and duration can jump abruptly, even with continuous distance changes. (FaunaTicker.java:95, Arbiter.java:54, Maneuver.java:84, TargetedManeuver.java:47, Rest.java:58, Play.java:123.)
6. **Legal fallback and reported concealment.** With all legal aptitudes zero, the selector returns CLOSE, including in a situation where close was excluded. Inferred edge case for custom data. A cover attempt can use an exposed point of minimum attention, while the runner reports concealing based solely on chosen primitive. (MoveStyles.java:119, MoveStyles.java:156, CoverManeuver.java:71, ManeuverRunner.java:141.)
7. **Bounded knowledge and owner semantics.** Pack panic depends on the observed subset and a 0.34 threshold; one of three misses even when moving. Household checks owned status on each animal with no same-owner comparison. Copying this literally into adjacent paddocks would make residents of different keepers eligible to warm or referee as household (inferred). (ThreatDrive.java:134, FaunaMind.java:388, Knowledge.java:1460, Knowledge.java:1601, ContestHandoff.java:33.)
8. **Failure and work limits.** Worker exceptions can become a null path without identifying the exception to callers. Delivery drains all ready results; an individual cap or a worker pool does not bound server work on the tick many results arrive. A capped pocket on a non-TRAPPED verdict is treated as FREE. Treating unknown or capped reach as certainty is unsafe for a paddock design (inferred). (AsyncSolver.java:43, AsyncSolver.java:66, NavSolver.java:186, PocketQueue.java:67.)
9. **Hard-coded progression and discontinuities.** A food offering may alter three competing bids; a packmate entering sight can change both fear and recovery. These are meaningful differences, but a handful of staging gates, fixed turn-taking, role swaps, social data and body capability flags still prescribe what is possible. The standard grazer recipe is unused here. Perching, fetch, owner rescue and mounted target lock have narrow host paths. (Natures.java:97, Natures.java:108, DragonNatures.java:54, BegDrive.java:34, ForageDrive.java:51, EnmityDrive.java:82, Courage.java:29, Play.java:179, MindContext.java:151, LockComponent.java:105.)

**Unused in the supplied Java.** The following names have a declaration and no named call or method reference in the studied FAUNA/BoD Java. This is source-level evidence, not a claim about API users outside the supplied mods. The catalogue object is used internally even though its public accessor is unused. DriveTuning, MediumTuning and PostureTuning are unused as named classes outside their declarations/constructors in this decompilation. Literal values can survive Java constant inlining. (Natures.java:97, Natures.java:140, Natures.java:168, DriveTuning.java:3, MediumTuning.java:3, PostureTuning.java:3.)

- Behaviour/status accessors unused: huntingForFood (Hunt.java:60), romping (Play.java:74), postureLine and postureStandoff (SocialTuning.java:84, SocialTuning.java:88), biased (Medium.java:213), demanded and hopMax (WithdrawManeuver.java:34, WithdrawManeuver.java:38), verticalChoice (ContextRing.java:88).
- Navigation accessors/hooks unused: pending and workers (AsyncSolver.java:76, AsyncSolver.java:80), fills, measuring and remeasure (Pocket.java:59, Pocket.java:63, Pocket.java:82), hoverPoint, orbitCentre, orbitRadius, orbitHand, failures, debugRibbon, debugCursor, debugCut and invalidated (RouteFollower.java:377, RouteFollower.java:387, RouteFollower.java:391, RouteFollower.java:395, RouteFollower.java:461, RouteFollower.java:993, RouteFollower.java:997, RouteFollower.java:1001, RouteFollower.java:1307).
- Composition accessors unused: facultyIds, grazer and catalogue (Nature.java:63, Natures.java:136, Natures.java:140). No host call registers an extra drive ordinal or replaces a DragonNatures entry in the studied sources (Drives.java:40, DragonNatures.java:41, DragonNatures.java:54).

## 5. Comparison with Nublar

“Nublar today” means the current plan. The two AI reports and reconciliation provide historical implementation evidence; their proposals have weight only where the current plan supports them. All verdicts and landing packages are **inferred**. The search covered F2.0, F2.4, F2.5 and F2.6 and the three requested plan files, including terms for priority, hysteresis, keeper trust, refusal, orders, play, role swapping, alarms, stalking, flanks, sleep offsets, huddling, personal space, territory, path budgets and herd size. Background: docs/ai-behaviour-genetics-reconciliation.md §§Brain layout, Pack hunting, Paddock and care; reports/Entity AI and behaviour comparison.md §§Sensor scheduling, memories and switching, Nublar's brain today; reports/Dinosaur AI and pathfinding plan changes.md §§4–6. The comparisons assume independent Nublar code, existing cuboid GeckoLib assets and D355's shader rule (docs/plan/art-list.md F2.3, docs/plan/engineering-backlog.md D355, D403).

| Item | What the mod does | Nublar today | Verdict | Why it matters in game | Nublar package |
|---|---|---|---|---|---|
| Whole-brain utility election | Scores all eligible activities every think, with smooth rise and incumbent protection. (Arbiter.java:54, Arbiter.java:131.) | F2.0 “Which activity wins” specifies nine rungs, explicit critical needs and tame exceptions; full utility scoring was considered and rejected in the pathfinding report §6. F2.4 already specifies need bands and hysteresis (D265). | does not fit Nublar | A juvenile must reliably flee and a guarding parent must protect the clutch. An extra election could reverse both guarantees. | F2.0 |
| Retaining an individual target | A positive incumbent remains until a challenger has twice its subject score; a lost target can clear residue immediately. (Election.java:18, Arbiter.java:80.) | F2.0/F2.4 already choose easy prey, search the last seen spot, abandon failed hunts and resolve notice (D389, D520–D521). A margin between two otherwise eligible prey was not in plan after the search. | worth adding onto Nublar's version | Within the hunt rung a raptor could finish turning toward a viable stray as two similar prey cross, preserving the leader's shared target. | F2.4, F2.5 |
| Quiet familiarity and hand feeding | Calm company earns familiarity, then liking, and can change the individual's relation to the player. (Knowledge.java:1416, Courtship.java:686, Bend.java:68.) | F2.6 awards calm proximity trust and limited hand feeds. F2.0 credits the keeper who last filled a feeder by hand. Stress can cause refusal (D286–D287, D495, D497). | Nublar equal or stronger | Regular paddock care already has a predictable path to trust. Taming should not require the dragon minigames. | F2.6 |
| Whether an accepted stay is being obeyed | Distinguishes refusal, stored stance and current command holder, with specific feedback for refusal. (CommandComponent.java:198, CommandComponent.java:313, FaunaMind.java:1493.) | F2.0 “Which activity wins” already lets stay yield for food and water, then return. F2.6 has follow/stay/defend/go there (D496), stressed-feed refusal (D497), and F2.0 need icons (D149). | worth adding onto Nublar's version | A keeper could tell that “stay” is still set while the animal drinks. Showing the existing exception adds clarity without inventing a disobedience roll. | F2.6 |
| Social play | One pair tracks pursuit, separation, tag, swapped leader, rounds and cooldown. (Play.java:179, Play.java:322, SocialTuning.java:101.) | F2.0/F2.5 D107 already has content young chasing with existing run/pounce clips and no damage. The specific separation-before-retag and role-change rules were not in plan after the search. | worth adding onto Nublar's version | Young could take turns chasing and make visible space between tags, avoiding instant repeated catches in a small pen. | F2.5 |
| Group retaliation and alarm | Witnessed harm to a cared-for victim is assessed locally; flight also depends on fraction recently startled and their movement. (Knowledge.java:1024, FaunaMind.java:388, ThreatDrive.java:134.) | F2.0 specifies shared herd alarms and cross-species alert, F2.6 immediate Gallimimus flight, F2.5 nest defence (D218–D219, D230, D498). | Nublar equal or stronger | A dense herd should heed the sentry even if no other member has started running. | F2.5, F2.6 |
| Fight, warning and escape | Splits fear/anger by courage, aggression, injury and cornering; warning uses an earlier shadow bid. (Knowledge.java:410, WarnDrive.java:39, ThreatDrive.java:60.) | F2.0/F2.6 already weigh group threat, health, injury, no escape and parental defence, with species restrictions and bluff charges (D218, D523, D528). | Nublar equal or stronger | Predators can break off, a parent can stand, and a Gallimimus keeps its distinct escape response. | F2.0, F2.6 |
| Stalk and flank | Chooses an individual rear approach, cover point or creep from posture and species aptitudes. (MoveStyles.java:129, FlankManeuver.java:70, CoverManeuver.java:71.) | F2.0/F2.5 explicitly assign shared prey and flank places, end stalking when any prey-group member notices, and elect the leader to start hungry pack hunts (D520–D522). F2.6 includes combat arcs (D529). | Nublar equal or stronger | Two pack members should occupy complementary positions. Selecting each rear angle independently cannot guarantee it. | F2.5 |
| Personality and player genetics | Six deterministic, partially correlated UUID draws fit species bands. (Temper.java:15, Temper.java:41.) | F2.0 “How genes change behaviour” binds tendencies to inherited/editable genes, including food/water memory depth (D386). The reconciliation's gene-effect map explicitly ties visible outcomes to DNA choices. | does not fit Nublar | A second invisible personality roll could obscure what the player bought by changing DNA. Reuse the existing gene when a threshold needs individuality. | F2.0, genetics |
| Sleep, fatigue and daily routine | One active half-day plus individual bedtime offset. Debt also changes from exertion, sleeping and safety. (DayCycle.java:20, Reservoirs.java:15, RestDrive.java:35.) | F2.0/F2.4 include diurnal and cathemeral windows, individual/leader offsets, lost-sleep effects and stamina (D97–D98, D105, D150, D258–D261). | Nublar equal or stronger | A keeper can plan around a species' two sleep windows and recognize a tired animal the next day. | F2.4 |
| Sleep beside company | Rest prefers a remembered bed, then moves within a guardedness-scaled radius of the pack. (RestHandoff.java:23, Rest.java:58, Crowding.java:13.) | F2.0/F2.4/F2.5 already group rest, coordinate group windows and track company, including D105, D150 and D265. The exact size-aware personal settling distance was not in plan after the search. | worth adding onto Nublar's version | Local spacing can let a juvenile lie near company without 50 animals converging on the same point. Use per-animal reachable spots. | F2.4, F2.5 |
| Home territory and ownership | Territorial exploration, radius-weighted rivalry and off-home tie cuts; any two owned animals can be household. (MindContext.java:221, RivalDrive.java:64, Ties.java:13, Knowledge.java:1601.) | F2.5/F2.6 expressly select personal space, parents and nests; no home territory or paddock-as-territory (D165–D166, D219). | does not fit Nublar | Ownership must not turn neighbouring exhibits into one social unit or tether a herd to a home radius. | F2.5, F2.6 |
| Scaling and routing | Staggers thinking, but full-rate per-animal steer probes and asynchronous route requests continue. (FaunaTicker.java:95, Steering.java:266, AsyncSolver.java:33.) | F2.4/F2.5 and BH.1 budget and test actual searches, separation and large groups (D297–D298). Herd-size report §4 distinguishes single herds of 20, 50 and 100. | Nublar equal or stronger | A worker count cannot protect the server from a crowd of simultaneous path completions or unbounded last-member latency. | F2.5, BH.1 |
| Rescue, perching and riding | Selected species add bond-gated owner rescue, shoulder perching or fetch. (DragonNatures.java:24, RescueDrive.java:12, BringDrive.java:12, species/terrible_terror.json:drives.gates.) | F2.6 D487 defers riding to Triceratops, Gallimimus and Brachiosaurus. Flight is later for Pteranodon. The current loop is fossil, DNA, egg and paddock. | does not fit Nublar | Dragon-specific rewards would change the purpose of raising a dinosaur. | Later riding/flight only |
