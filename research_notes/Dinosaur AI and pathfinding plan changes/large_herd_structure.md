# Large herd structure: one group with one leader, or several groups that travel together (herds of 50 to 100)

Date 2026-12-01. Research only. Checkout m1/fossil-to-egg, HEAD c0716fc. Confidence tags: HIGH = primary text read; MEDIUM = abstract, search summary of a primary, or one secondary; LOW or UNVERIFIED = secondary summary only. "Inference" always means my own reasoning, not a source. Every number marked "(arithmetic)" is mine, from the facts in the brief.

Sources read for this note: Pottinger parts 1 and 2 (Game Developer), Game AI Pro 2 ch.20 (local text copy of the chapter), Game AI Pro 1 ch.23 (local text copy), Reynolds' boids page, Couzin et al. 2005 (full PDF text) and 2002 (PDF, only search summary plus fragmentation lines), Torney et al. 2018 review (PMC5882982), Game Developer HZD part 1 and theHunter article, Total War wiki, GDC Vault session pages, and the plan lines listed below. Roughly 24 fetches and searches.

## 1. Game-AI literature on large group movement

### Takeaway
No source states the size at which one formation stops working. The literature gives three structures instead: a group entity with one path per group, a hierarchy of groups (group of groups) controlled by a layer above movement, and formations that halve themselves at an obstacle and rejoin. The standard cure for all-pairs neighbour checks is a spatial structure or a neighbour cap.

### Cited Findings
- Pottinger (Age of Empires) on formations: a formation "has facing", and each unit keeps a unique relative position; formations "generally cannot reshape or break apart", and the author suggests that a formation could split and reform past an obstacle when no path around it exists. HIGH (read). [Coordinated Unit Movement, part 1](https://gamedeveloper.com/programming/coordinated-unit-movement)
- Pottinger part 2: a group moves "at the maximum speed of its slowest unit"; a more complex option lets "slower units get a temporary speed boost in order to catch up". HIGH. [Implementing Coordinated Movement](https://gamedeveloper.com/programming/implementing-coordinated-movement)
- Pottinger part 2 on splitting: "we can pick a split point and create two formations out of our single formation"; the halves "move to the rejoin position and then merge back into one formation". For obstacles: find "the first place along our formation's path where it will not be in collision" and reform there; "the line of infantry will break, walk around the obstacle, and reform on the other side". HIGH. Same URL.
- Pottinger part 2 on gaps: "a smaller formation can fit through small gaps in walls or treelines", but scaling is "pretty useless for formations where the units are already shoulder to shoulder". HIGH. Same URL.
- Pottinger part 2 on size: the article sets no group maximum. It says only that "most games will have a practical upper limit to how many units can be involved in a compound collision". HIGH. Same URL. Part 1 gives no group size limit either.
- Pottinger: the commander computes the group's route and the other units reuse it (one path per group). HIGH. Same URL.
- Game AI Pro 2 ch.20 (Mars and Chanut): "a navigation behavior cannot split or merge groups". The preferred approach is to treat the group hierarchy as an external parameter, and "a higher-level control layer is in charge of organizing groups". HIGH (local text copy of the PDF). [Game AI Pro 2 ch.20](https://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter20_Hierarchical_Architecture_for_Group_Navigation_Behaviors.pdf)
- Same chapter: the architecture "can be used to create hierarchies with more than one level", which "allows a complex structure and choreography for groups of entities with no actual additional cost". Members read the group's orders from the previous update, so "the delay grows linearly with its depth". HIGH. Same URL.
- Same chapter, observation of real pedestrians: groups "avoid collisions ... while remaining together, but if needed, they are able to split and merge back afterward"; as density rises "groups tend to form a tight lane". The chapter says flocking terms apply to "a large number of entities" but the same strategy "can be used for groups of only a few members". HIGH. Same URL.
- Same chapter: one path query per group is enough; a group may use a narrower passage if the cost of the narrower shape is "comparable to the cost of taking a longer path". HIGH. Same URL.
- Reynolds, boids: the straightforward implementation "has an asymptotic complexity of O(n2)" because each boid considers every other boid; a spatial data structure cuts it "down to nearly O(n)". Each boid reacts only to flockmates inside a neighbourhood (distance and angle). HIGH. [Reynolds, boids](https://www.red3d.com/cwr/boids/)
- Reynolds' page cites a school of "32 subschools each containing 33 fish" (Cool School), that is a flock built as a group of groups of about 1,056 members. HIGH that the page says it; the source of the example is Reynolds' own earlier work. Same URL.
- Reynolds' PS3 crowd paper: simple implementations are too slow because cost grows as the square of the population; spatial hashing is the standard fix; his PS3 version shows up to 15,000 individuals at 60 frames per second. MEDIUM (abstract and a citing paper; full text not read). [Search record of the 2006 SIGGRAPH Sandbox paper](https://unpaywall.org/10.1145%2F1183316.1183333)
- Supreme Commander 2 flow-field tiles target "hundreds to thousands" of agents; the chapter's cause was units colliding and stopping when each followed its own fixed path. HIGH (local text copy). [Game AI Pro 1 ch.23](https://www.gameaipro.com/GameAIPro/GameAIPro_Chapter23_Crowd_Pathfinding_and_Steering_Using_Flow_Field_Tiles.pdf)
- Military-style echelons: a Georgia Tech lecture slide lists Fire Team (2), Squad (10), Platoon (3 to 4 squads), Company as the chain for games with many units. LOW (course slide, secondary, not the original talk). [Georgia Tech formations lecture](https://faculty.cc.gatech.edu/~surban6/2018sp-gameAI/lectures/2018_02_08_formations.pdf)
- Company of Heroes squads with a squad leader and element leaders: only a search summary of a PDF. UNVERIFIED.
- Wolcen GDC AI Summit talk "Steering, Formations, and a Trail of Blood" (Dolui and Hancox): the session page names contextual steering and Roman rank-and-file formations; it gives no group size or splitting. [GDC Vault](https://www.gdcvault.com/play/1027241/AI-Summit-Steering-Formations-and). The talk video itself was not watched.
- Total War formation documentation: a formation is built from numbered blocks, and "several blocks can be grouped together in a spanning block". The page does not describe splitting, maximum size or narrow gaps. MEDIUM. [Total War wiki](https://wiki.totalwar.com/w/Group_Formations_documentation.html)

### Inferences
- Pottinger's "halve and rejoin" and the Game AI Pro 2 "organise groups above the movement layer" are the same idea as D106: movement code moves one group; a layer above decides how many groups exist. The mod's `GroupManager` is that layer.
- Reynolds' O(n squared) to near O(n) cure and the neighbour caps in the earlier note (Detour 6 neighbours) apply to the herd-mate check whatever the group structure is. Both are cheap fixes for the all-pairs part only.
- A deep hierarchy costs one tick of delay per level (Game AI Pro 2). For a herd with a lead group and sub-groups that is one extra level, so one tick of delay, which is invisible at 20 ticks per second. This assumes sub-leaders read the lead group's order; it is my reading.

### Gaps
- No source states a size at which one formation fails, how groups are ordered to split, or how a "group of groups" is kept together at a gap. The nearest text is Pottinger's halving and rejoin point. Pottinger's two articles do not mention group maximums.
- Company of Heroes, StarCraft II and Total War movement talks: no readable talk text found; only description pages.
- Game AI Pro 3 and later RTS chapters were not searched in full.

## 2. Shipped games with large animal herds, flocks or crowds

### Takeaway
Public primary sources are thin. The two that exist describe a herd as a non-physical group agent with shared data and role limits (Horizon) and a leader that decides when the herd leaves and followers that follow after their current activity (theHunter). Neither states herd sizes, sub-groups or off-screen handling.

### Cited Findings
- Horizon Zero Dawn: each herd is its own agent, a group agent "responsible for coordinating all agents within it" that "doesn't physically exist in the game world"; a machine can act alone or sit as a child of a group; the group holds a blackboard; roles are capped ("a limit on how many machines can fill a particular role within a herd"); herds "increase in size and diversity" as players explore. The article gives no herd size and says nothing about herds far from the player. MEDIUM (a third-party summary of the GDC AI material). [Game Developer, Behind the AI of HZD part 1](https://gamedeveloper.com/design/behind-the-ai-of-horizon-zero-dawn-part-1-)
- theHunter: Call of the Wild: a leader "decides" when to move on; the others follow when "done with their current activity"; deer live in "single-gender herds" most of the year; the article says "large herds of lower ranking animals" roam the valleys and gives no number, no LOD and no despawn rule. MEDIUM. [Game Developer, theHunter animal AI](https://www.gamedeveloper.com/design/thehunter-call-of-the-wild-designing-believable-simulated-animal-ai)
- Total War: Warhammer II article: "thousands and thousands of units on screen"; logic is decoupled from display ("the logic generates the 'future' whilst the display renders the 'now'") and spread over many frames. It says nothing about grouping or LOD of simulation. MEDIUM. [Game Developer, Total War Warhammer II](https://gamedeveloper.com/design/designing-i-total-war-warhammer-ii-i-to-handle-tons-of-units-and-massive-battles)
- Red Dead Redemption 2 wildlife: no developer statement on herd size or despawn found. A fan-run page claims distant animals run cheaper state machines; that is not a Rockstar statement. LOW. [Search result, rockstar-files.pages.dev](https://rockstar-files.pages.dev/reports/10_misc/0959_Animal_Behaviour_System.html)
- Reynolds, Cool School, 32 subschools of 33 fish, is the only published numbered example of a large moving group built from sub-groups (see question 1). HIGH.

### Inferences
- The one published structure for a herd in a shipped game (Horizon) is a group object above the animals, which matches the mod's `DinoGroup`. Nothing in these sources contradicts several movement groups under one identity, and nothing supports it either; the sources are silent.
- The theHunter rule "followers finish their activity, then follow" gives desynchronised starts. This was already adopted in the earlier notes.

### Gaps
- Far Cry, Assassin's Creed wildlife, Planet Zoo, Jurassic World Evolution, Ark, Minecraft-like mobs: no primary technical write-up with herd sizes found in this pass. The earlier note (creature_ai_design.md) also failed to reach Planet Zoo and JWE. RDR2 herd sizes: not found. Horizon and theHunter herd sizes: not published in what I read.
- How distant or non-ticking members are handled in any shipped game: not found. The mod's own limit (entities tick only near players) is a Minecraft fact, not a published game technique.

## 3. Animal-behaviour science (reference only)

### Takeaway
Models say a few informed individuals can steer a large group and need a smaller share as the group grows. Real large ungulate herds are loose, fission-fusion systems made of bands, and elephants are tiered (family unit, bond group, clan). Dinosaur herd evidence from trackways is weak; none of it sets a herd size for the mod.

### Cited Findings
- Couzin, Krause, Franks and Levin 2005: "as group size became larger this relationship became increasingly nonlinear, meaning that the larger the group, the smaller the proportion of informed individuals needed to guide the group with a given accuracy. Thus for sufficiently large groups only a very small proportion of informed individuals is needed to achieve close to maximal accuracy." HIGH (read the full text). [Nature 433:513, PDF copy](https://www.cs.princeton.edu/courses/archive/fall24/cos597C/bib/nature03236.pdf)
- Same paper, in the figure caption: informed individuals "tend to occupy a frontal position within the group", and the group becomes elongated as the share of informed individuals first rises; the figure with fragmentation uses N = 50 and the conflict figure N = 100. Group sizes were limited by computer time; the authors say the results "are likely to be independent of absolute group size, within the constraints of maintaining cohesion". The paper also plots a probability of group fragmentation against how strongly informed individuals weigh their preferred direction. HIGH. Same URL.
- Couzin et al. 2002: each individual has a zone of repulsion (highest priority, personal space), then an orientation zone and an attraction zone; groups with a greater than 50 % chance of fragmenting occupy the low-zone-width corner of parameter space (N = 100); fragmentation rises as the field of perception narrows. MEDIUM (PDF text partly read; zone description from a search summary). [Couzin et al. 2002, J Theor Biol 218:1](https://www.cs.princeton.edu/courses/archive/fall24/cos597C/bib/couzinKJRF.pdf)
- Wildebeest: herds range "from tens of individuals to up to 400 000"; membership is "usually weakly cohesive and dynamic"; the herd shows "volatile fission-fusion dynamics" and alternates "between grazing and marching bands", switching "multiple times a day"; which individuals influence decisions is "unclear". HIGH. [Torney et al. 2018](https://pmc.ncbi.nlm.nih.gov/articles/PMC5882982)
- Elephants: a multi-tier fission-fusion society of family units, bond groups and clans, clans sometimes several hundred animals; groups split and fuse within hours and over years. MEDIUM (search summary of several papers; no headcounts for units). [ElephantVoices, social network](https://www.elephantvoices.org/an-elephant-s-social-network)
- Cape buffalo: large groups split more often than small ones (Lake Manyara). LOW (search summary only). [Search result](https://pmc.ncbi.nlm.nih.gov/articles/PMC5882983)
- Sauropods: Myers and Fiorillo 2009 argue some sauropods segregated herds by age from two bone beds, warn that trackways are a weak basis for behaviour claims (two animals at one place were not necessarily there together), and think this was not present in all sauropods. MEDIUM (abstract-level summary). [ADS record](https://ui.adsabs.harvard.edu/abs/2009PPP...274...96M). Mussaurus (Pol et al. 2021) reports age segregation inside a herd. MEDIUM. [Scientific Reports](https://link.springer.com/10.1038/s41598-021-99176-1)

### Inferences
- Couzin 2005 supports a "one informed leader steers many" picture, but in that model followers follow local neighbours, not a leader's trail, and the paper's own figure shows fragmentation risk and an elongated group. It does not say that one leader should lead 100. It says a lead share can shrink with size, which a design with sub-leaders (a few informed animals in 100) also satisfies.
- The wildebeest and elephant data show that large real aggregations are made of bands that merge and split. They support sub-groups that keep station on each other as natural looking, and they do not support any particular band size.
- Trackway evidence is too weak to set herd structure for dinosaurs (Myers and Fiorillo).

### Gaps
- No peer-reviewed numbers for band size inside a migrating wildebeest or bison column were found. No headcounts for elephant family units or bond groups.
- I did not find a source that studies a moving column's length against the number of animals.

## 4. Trade-offs: one group, several groups, one identity with sub-groups

### Takeaway
The plan already splits above the maximum (D106). The code facts show that one group of 100 has four separate size limits (neighbour checks, steering cadence, trail length, join radius) that all grow with herd size, while a group of about 20 stays inside the limits the code was tuned for. The evidence supports several movement groups; it does not support a new "herd identity" object unless a gameplay rule needs the whole herd.

### Plan lines (engineering-backlog.md, as read 2026-12-01)
- L4755 "A herd grazes over a wide area. Every 2 to 5 minutes the leader starts a journey. The herd follows as a wedge that turns into single file in corridors."
- L4756 "Each herd and pack has one leader."
- L4794 "on a roaming journey the leader waits at most 200 ticks for followers whose slot is on the trail. It walks slowly at 0.6, never stops. Urgent trips never wait."
- L4959 "Group split: above its maximum, a group splits into two groups, each with its own leader. Crowding gives no stress."
- L5119 "20 Gallimimus in one paddock (maximum 12) form two herds, each with a leader. Their stress does not rise from crowding."
- L7258 (D106) "a herd above its maximum splits into two herds, each with its own leader. No crowding stress."
- L7195 (D52) "The company part of contentment reads the group size."
- L4988 `JoinGroup` "filters the shared nearby-entity memory and runs no entity query of its own."
- From assumption_audit.md section E (Group size): D106 "already gives several herds instead of one herd of 100, if `group_size_max` stays small. The lead's '50 or 100 for some species' is not in species data yet (Gallimimus 20 as a test value; F2.5 sets 6-12)"; the 100-member column is "about 140 blocks ... longer than the 128 base trail", and "part of it can sit outside simulation distance, where entities do not tick".
- Not found in the plan: any rule that two split groups travel together, follow each other's route, or share an alarm beyond the 8-block alarm (D63). The plan therefore gives several independent herds after a split.

### Cited Findings (code facts from the brief, local files)
- Steering evaluations are capped at 10 per herd per tick; herd-mate checks are all-pairs (1,600 / 10,000 / 40,000 per tick at 20 / 50 / 100); leader trail 128 blocks; join radius about 25.6 blocks; herd area radius about 61 at 100 (about 27 at 20). Source: the brief and `assumption_audit.md` section 0 (about 25 times the pair work of 20 at 100, "not 5 times"). HIGH (measured from code by the earlier audit).
- Groups are not saved ("`GroupManager` weak map"); after a reload groups form again through `JoinGroup`, cooldown 40 ticks groupless and 200 in a group. HIGH (audit).

### Comparison table
Cost numbers marked (arithmetic) are mine from the cap and the all-pairs counts. Milliseconds: not measured; the measurement is "herd tick ms at 20, 50 and 100 members" with `HerdTimings` (audit P14).

| Aspect | A. One group, one leader | B. Several groups, each with leader (D106 as written) | C. One identity, movement sub-groups with sub-leaders following the lead group's route |
|---|---|---|---|
| Herd-mate checks per tick at 20 / 50 / 100 | 1,600 / 10,000 / 40,000 | 1,600 / about 3,500 (3 groups of about 17) / about 8,000 (5 of 20) (arithmetic) | Same as B inside each sub-group |
| Steering cadence per member | every 2 / 5 / 10 ticks (cap of 10 per herd) | every 2 ticks at every size (each group has its own cap; total evaluations rise with group count, 10 per group per tick, so total cap work x5 at 100) (arithmetic) | Same as B |
| Path searches per journey | 1 | 1 per group (5 at 100), each journey is every 2 to 5 minutes; fallbacks per group (2 per tick) | 1 per sub-group if each plans its own route to the shared target; 1 if sub-leaders copy the lead trail (but the 128-block trail must then span the whole herd) |
| Column length at 100 | about 140 blocks (about 33 rows of 3) > 128-block trail | about 28 blocks per 20 (arithmetic), well inside the trail | Same as B; sub-groups spaced by an offset |
| Narrow gap or fence | one 140-block single file; the leader waits at most 200 ticks (L4794); followers beyond the wait are left behind | each group queues as it arrives; groups pass the gap one after another (inference); groups travelling independently could still meet at the gap with no cross-group yielding (risk) | Same as B; sub-group order at a gap decided by arrival, no new rule needed (inference) |
| Part of the herd in non-ticking chunks | the tail of a 140-block column can be outside simulation distance and freeze; the leader waits up to 200 ticks, then leaves them | a frozen group is smaller and more likely whole in or whole out; it re-joins when it ticks again | same as B |
| Save and reload | one group re-forms via `JoinGroup` only if all members lie within about 25.6 blocks of a member; a herd of 100 (radius about 61) can come back as several groups | each reload already gives several groups; consistent with design | needs a way to rebuild the herd identity (not saved); if identity is derived from nearby groups, nothing is saved |
| Leader death | one contest for 100 animals; a long column with no leader for a while | only that group has a contest; the other groups go on | sub-leader death is local; lead-group leader death needs a rule to name a new lead group |
| Joining and leaving | one big group re-ranks 100 slots; D106 splits when over maximum | small groups re-rank 20 slots; join and leave are local | same as B plus identity bookkeeping |
| Look to a player | one long column | several visible clusters moving in step; looks like marching bands (wildebeest) but trackways do not confirm it for dinosaurs | same as B |
| Existing code reused | all existing code, plus raising four limits | all existing code; D106 already planned | B plus a new relation between groups (new state, new rules) |
| Gameplay identity (breeding, ownership, alarm) | one group is one herd | each group is a herd; alarm across groups only by the 8-block box (D63); "company" reads group size (D52) | one herd for gameplay; needs an id and a rule that rebuilds it |

### Inferences
- Option A needs four changes to reach 100 safely: a neighbour cap or order-based neighbour list instead of all-pairs; a steering cap that scales with group size; a trail at least as long as the column (or one that scales with n); a join radius that fits the herd radius (25.6 against 61). Option B needs none of them as long as the maximum stays near the size the code was tuned and measured at.
- The risk in B is not cost. It is behaviour between groups: no all-pairs check across groups, so two groups can meet at a gap or a fence and block each other, and their journey targets are independent so they do not travel together unless a rule makes them.
- Option C is only needed if a gameplay rule must treat 100 animals as one herd. In the plan I found no such rule (alarm uses an 8-block box, D63; contentment reads group size, D52). I did not check breeding rules in Part B or ownership.
- Pottinger and Game AI Pro 2 both say to put group organisation above the movement layer. That matches B or C, and does not say which size to choose.

### Gaps
- No source states a published threshold. The claim "groups of about 20 are the right movement unit" is a property of the mod's current tuning (test value 20, join radius, wedge width), not of the literature.
- Cross-group behaviour at a gap is untested in the mod; I have no code read of how groups see each other (vanilla entity push still applies).

## 5. The cheapest design the evidence supports for herds of 50 to 100 inside Minecraft

### Takeaway
Keep one `DinoGroup` as the movement unit at roughly the size the code was built for, let D106 split larger crowds, and add one small rule so groups of one species that are near each other and idle choose the same journey target. Add a herd identity only if a gameplay rule needs it. This is my recommendation from the facts above, not a published method.

### What stays as it is
- One leader per group, trail following in lanes, steering cap per group, `FallbackBudget` per group, `JoinGroup` radius, D106 split on exceeding `group_size_max`, no crowding stress, dominance contests, groups not saved.

### The smallest change (proposed)
1. Treat `group_size_max` as the size of a movement group (about 20 for the large herd species; a value to measure, not a published number). A species whose lore calls for herds of 100 then spawns 5 groups.
2. A "travel together" rule: when a group's leader starts a roaming journey, it looks at same-species groups whose leaders are within a set radius (start: twice the join reach, about 51 blocks; a guess to tune in game) and, if one already has an active journey, adopts the same target instead of drawing a new one. Each leader runs its own one search to that target. No sub-leader trail copying.
3. No new herd object. Gameplay that needs "the whole herd" reads nearby same-species groups the same way the alarm reads a box.
4. If measurement shows the group-size limit is hit at 20 for a rule other than steering (for example the all-pairs check at 40), also replace the all-pairs check by a nearest-k check in trail order. Not needed for B.

### What it costs at 20, 50 and 100
- Neighbour checks per tick: 1,600; about 3,500; about 8,000 (arithmetic, groups of at most 20). Against 1,600 / 10,000 / 40,000 for one group.
- Steering: every member evaluated at the 20-member cadence at all sizes; total evaluations per tick rise from 10 to 10 x groups (arithmetic).
- Searches per journey: 1 / 3 / 5, each journey every 2 to 5 minutes; fallbacks stay at 2 per group per tick, so up to 10 per tick for five groups (audit D297/D298 already raised this for five herds).
- Milliseconds at any size: not measured. Measurement: herd tick ms at 20, 50 and 100 with `HerdTimings`, one group against groups of 20, near a player at normal simulation distance.

### New state to keep or save
- None saved. The "join a nearby journey" rule reads nearby groups' current journey target at journey start; no herd id, no parent id. Groups already re-form after reload through `JoinGroup`.
- If a herd identity is required later: an id derived at runtime from nearby same-species groups; saving it is not needed unless a rule must survive a reload.

### What a test would prove
- 100 Gallimimus (5 groups of 20) cross a 3-block gap in a fence; all members arrive on the far side within a time limit; no group has more than one leader; each group re-forms within its wedge after the gap.
- No member waits more than N ticks for a new heading (N = 2 at every herd size, against about 10 at 100 in one group today). Assert with the per-member last-evaluation tick.
- A 100-member herd travelling a 140-block leg: no member falls outside the group's join radius; with part of the herd outside simulation distance, the others do not stall for more than 200 ticks.
- A save and reload leaves groups that re-form with no group above the maximum, and journey targets for groups within the travel-together radius agree after the next journey start.
- Two groups meeting at a gap: both pass, neither stuck more than N ticks (the main unproven risk of B and C).
- Counters: path starts per journey at most the number of groups; `FallbackBudget` grants at most 2 per group per tick.

### Conditions for the recommendation
- It holds if the lead's wish for "50 or 100 for some species" is a visual and spawn-count wish and not a rule that all 100 act as one herd.
- If the lead wants the whole herd to be one (for example one leader that all 100 follow, one breeding pool), the choice flips to A with the four limit changes listed in question 4, or to C with an id, and both cost more than B.
- If measurement shows that 5 groups at once cost more than the single group at 100 (unlikely from the check counts, but not measured), the rule must stay on A.

### Gaps
- No published source for the group size at which a trail-following herd fails; 20 is a test value of the mod.
- No evidence that players prefer one mass or visible clusters; the wildebeest "marching bands" description is the only support for clusters, and dinosaur herd behaviour is hypothesis only.
- I did not read the mod's code for breeding, ownership or alarm range beyond what the audit and plan lines state.
