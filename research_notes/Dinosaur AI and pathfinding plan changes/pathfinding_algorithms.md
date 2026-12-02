# Pathfinding for agents of very different body sizes in a large, editable block world: professional and academic practice mapped to Project Nublar

Retrieved 2026-12-01. Public sources only. "Cited Findings" are facts from the linked source; "Inferences" are mine and carry no source. Confidence marks: HIGH = I read the primary text; MEDIUM = I read the abstract or a vendor/author summary, or the source is a preprint; LOW = weak source; UNVERIFIED = I reached only a search-result summary.

Lead constraint applied to every proposal (message from the coordinator): no over-engineering, no added complexity or performance cost, must work inside the 20-tick server, vanilla navigation and entity system, chunk loading, block-grid world and game-thread world access. Each proposal below has: simplest form, cost and memory, lines-of-code scale and state to invalidate, and a verdict DO / DEFER (with the measurement) / REJECT.

Already settled in the plan (so not repeated as new): symmetric, ceil-based, centred footprint after Harabor's true clearance (hitbox design doc, "Pathfinding" section; D387 wide-body start node); per-search node multiplier `min(1, cap / (max(follow range,16) x 16))`; one large-species path per herd per tick; a second new search after a failure in the same tick returns "throttled"; per-search column cache; box-sweep shortcut and aim-point arrival fix; torso-width box for paths; corner clearance as a soft path cost; stuck ladder with 8 directions (D387); D346 no turning on the spot; D298 (short repair path to a node about 16 blocks ahead; lead default "keep the full re-path", pending BH.1); reachable-area fill of 6,000 blocks for fenced herds; "Pathfinding on a thread pool. Measure first." in Out of scope; Highrise-style coarse region graph for herd travel is only a design idea in the earlier survey note. The earlier notes already cover: Annotated A*, brushfire vs true clearance, HAA* abstract, Hybrid A* numbers (Dolgov), HZD size-class navmeshes, Recast one-mesh-per-radius, stuck-escalation ladders, ORCA/RVO, Pottinger formations, Game AI Pro ch. 17 (two queues, no path cache, bidirectional is poor). I cite those again only where a proposal needs them.

What vanilla navigation already does (needed to say what is a "small change"). Source: the toolchain copies of `PathFinder.java`, `PathNavigation.java`, `NodeEvaluator.java`, `WalkNodeEvaluator.java`, `BinaryHeap.java` in the session scratchpad (`C:\Users\kgumm\AppData\Local\Temp\claude\f7662c80793aaf73\a891190a-744a-476b-a414-ceac3275c5f1\scratchpad\`). The version is not stated in the files; they use `PathType`, `PathfindingContext` and jspecify annotations, so they are a recent release. Treat as MEDIUM until checked against the 26.2 toolchain (the backlog already has that check as a task). Facts read from them: A* with the heuristic multiplied by 1.5 (`neighbor.h = getBestH * 1.5F`, constant `FUDGING = 1.5F`); Euclidean `distanceTo` heuristic; open list is a binary heap ordered by f only (no g tie-break); a hard cap on visited nodes (`maxVisitedNodes x multiplier`); when no target is reached it returns the path to the node nearest the target, flagged not reached ("best so far"); a `PathNavigationRegion` built per search over a box of (max path length + offset) around the mob; a recompute throttle of 20 ticks in `recomputePath`; a stuck check every 100 ticks with a distance threshold; node objects created per search in an `Int2ObjectOpenHashMap`; per-node `costMalus` taken from `mob.getPathfindingMalus(PathType)` (soft costs and negative = blocked); closed doors and fences are `PathType` values read at search time; corner cutting through `canCutCorner` + `shouldTargetNextNodeInDirection` + `canMoveDirectly`.

---

## 1. Clearance for large bodies on grids and voxels

### Takeaway
For widths of 1 to about 9 blocks the simplest correct method is a centred, symmetric "does the w x w (x h) box fit here" test run on demand inside the node evaluator, with one search and one width threshold per animal. This is what Harabor's true clearance computes, and the plan already adopts it. Per-size navmeshes, HAA* graphs and persistent clearance maps pay for a bake or a dirty-region update that an on-demand test in an edited block world does not need. (HIGH on the method, MEDIUM on the cost estimate: no source measures it for a block world.)

### Cited Findings
- True clearance (largest free square anchored at a tile) makes Annotated A* complete: it finds a path for any agent size if one exists. Brushfire distance-to-obstacle clearance is not complete. Annotated A* opens a neighbour only if its clearance is at least the agent size; clearance can be computed on demand for each tile instead of stored. — [Harabor, AiGameDev 2009](https://users.cecs.anu.edu.au/~dharabor/data/papers/harabor-aigamedev09.pdf) (HIGH; read in the earlier note)
- HAA* experiment: 120 octile maps (50x50 to 320x320), 5 derived sets with 10 to 50 percent "soft obstacle" terrain, 720 maps, 100 problems per map, two agent sizes (1 tile and 4 tiles), 144,000 problem instances. The abstract graph is 4.0 to 18.5 percent of the original nodes (high-quality abstraction, cluster sizes 10/15/20; the edge share is up to 38.4 percent). Space as a whole is 8.7 percent to 63.8 percent of the original grid for the high-quality abstraction. The paper's own text says the worst-case one-step cost error inside a cluster grows with cluster size. — [Harabor and Botea, IEEE CIG 2008](https://users.cecs.anu.edu.au/~dharabor/data/papers/harabor-botea-cig08.pdf) (HIGH; I read Tables and method sections; I did not extract the path-quality or time charts as numbers)
- HAA* builds entrances per terrain capability and keeps the transition point that maximises clearance; "strong dominance" removes duplicate edges. It assumes a static map. — same paper (HIGH)
- Supreme Commander 2 handled large units with a "wall cushioning" pass in the editor that moves walls outward, closing gaps too small for large units and keeping large units from visually overlapping walls. Each movement type has its own cost field and portal graph. For a mixed selection the game used the "most restrictive movement type" path for all compatible units. — [Emerson, Game AI Pro 1 ch. 23](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter23_Crowd_Pathfinding_and_Steering_Using_Flow_Field_Tiles.pdf) (HIGH)
- The Recast/Detour agent model: build parameters are agent height, radius and maximum climb (`walkableHeight`, `walkableRadius`, `walkableClimb`). — [Detour `DetourNavMeshBuilder.h`](https://raw.githubusercontent.com/recastnavigation/recastnavigation/main/Detour/Include/DetourNavMeshBuilder.h) (HIGH, header comments)
- Mikko Mononen's funnel post: the algorithm assumes the portals are already shrunk by the agent radius, usually by shrinking the navmesh; a commenter reports the author saying that not shrinking "is about 100x more complicated". — [Digesting Duck, Simple Stupid Funnel](https://digestingduck.blogspot.com/2010/03/simple-stupid-funnel-algorithm.html) (MEDIUM: blog by the Recast author, comment is second-hand)
- Unity: a NavMesh Surface bakes for one "agent type" (radius, height, step height, max slope); several types are used when characters differ greatly in size. Default voxel size is one third of the agent radius; default tile size is 256 voxels, called "a good tradeoff between memory usage and NavMesh fragmentation". — [Unity NavMeshSurface / NavMeshBuildSettings docs](https://docs.unity3d.com/Packages/com.unity.ai.navigation@2.0/manual/NavMeshSurface) (UNVERIFIED: reached through a search-result summary, not the page itself)
- Unreal: when agents have different radii Recast creates one navmesh actor per agent type; a bug report says obsolete ones can persist. A forum reply says per-agent geometry export is awkward. — [Epic issue UE-229996](https://issues.unrealengine.com/issue/UE-229996); [Epic navigation docs](https://dev.epicgames.com/documentation/unreal-engine/navigation-system-in-unreal-engine?lang=en-US) (UNVERIFIED for the issue text; the docs page itself says nothing about multiple agents)
- HZD used four size-class navmeshes (small, medium, large, extra large) plus a swim mesh, built at run time around the player. — [Game Developer, HZD part 2](https://www.gamedeveloper.com/design/behind-the-ai-of-horizon-zero-dawn-part-2-) (HIGH, from earlier note)
- Minkowski sum: HZD builds each velocity obstacle by adding the two rectangles (the avoider's rectangle expands the obstacle's), reducing "two shapes" to "a point and a shape". This is the same operation as inflating walls by the body. — [Ros Martinez, Game AI Pro Online 2021 ch. 9](http://www.gameaipro.com/GameAIProOnlineEdition2021/GameAIProOnlineEdition2021_Chapter09_Obstacle_avoidance_for_robots_of_multiple_sizes_and_forms_in_Horizon_Zero_Dawn.pdf) (HIGH)
- Corridor-map clearance: each graph vertex carries a disk of radius equal to the maximum clearance around it, and the union of disks is the navigable space; this keeps a smoothed path inside free space. — [Langerak, Game AI Pro 3 ch. 20](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter20_Optimization_for_Smooth_Paths.pdf) (HIGH)
- Dragon Age: Origins post-mortem: the underlying grid used about 10 times more memory than the abstraction layer. A later sparse-grid design stores cells only where needed, supports 3D worlds, and lets the world change incrementally "in under a millisecond". Maximum memory for any DAO map went from 1,457,090 to 519,292 bytes. — [Sturtevant, AIIDE 2011](https://www.cs.du.edu/~sturtevant/papers/3dgrids.pdf) (HIGH, read)
- Voxel benchmarks exist: a Warframe 3D voxel set (start/goal x,y,z, optimal length). The page does not state the movement model or an agent size. — [Moving AI voxels page](https://www.movingai.com/benchmarks/voxels.html) (HIGH on what the page says)

### Inferences
- A centred test needs w x w block-column reads per node (and the body height in layers). For w = 9 that is 81 columns; with the planned per-search column cache each column is read once per search. No source measures this for Minecraft; the backlog's own estimate (Brachiosaurus about 144 reads per node, about 5 ms per path) is an estimate. Mark all cost numbers "not measured".
- The three representations map as: Annotated A* with on-demand clearance = the node evaluator reading blocks (no stored data, nothing to invalidate); per-size navmesh = a bake per width class that must be rebuilt for every chunk edit (the Recast tile cache exists for that, but it is a large dependency-free rewrite here); HAA* = a persistent hierarchy with a dirty-cluster rebuild per block edit. Only the first fits "no new state to invalidate".
- Tall animals: the second dimension (height) is the same test as width with a vertical column count; step height is the evaluator's `maxUpStep` equivalent. No source gives a better rule than "clearance per axis, box must fit"; the plan already has step height `max(1, ceil(height / 2) / 2)`.
- A wide-body test in a 3D grid needs a per-width layer only if results are cached. With no cache there is no per-width data at all.

### Gaps
- No public measurement of on-demand clearance cost in a block or voxel game.
- I could not read the Company of Heroes (Jurney) GDC 2007 talk; only Harabor's summary of it (earlier note).
- The Unity and Unreal multi-agent statements are from search summaries or forum posts, not the primary manuals.

---

## 2. Search algorithms and their fit

### Takeaway
Vanilla already runs the cheap, professionally recommended form: A* with an inflated heuristic (weight 1.5), a node cap and a best-so-far fallback. The proven wins beyond that need static or uniform-cost data (JPS, JPS+, goal bounding) or per-vertex persistent state (D* Lite), and none fit an edited, non-uniform 3D block world. Weighted A* is already in. Hierarchy is the only technique with a clear role, and only if a measurement shows long searches. (HIGH on the numbers quoted; MEDIUM on the fit judgements, which are mine.)

### Cited Findings
- A* implementation spread: in a DigiPen contest the fastest student A* found a path in about 200 us, the average took about 2,500 us, the slowest over 20,000 us; the chapter's advice, in priority order, is a good search space, preallocated memory, an inflated heuristic, octile heuristic, tie-breaking toward larger g, and "don't backtrack". Allocation during a search can add "at least an order of magnitude". — [Rabin and Sturtevant, Game AI Pro 1 ch. 17](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter17_Pathfinding_Architecture_Optimizations.pdf) (HIGH)
- Weighted A*: weights "in the neighborhood of 1.1 to 1.5 or higher" push toward the goal; larger weights suit terrain "filled with random obstacles that resemble columns or trees"; if significant backtracking is needed use a lower weight; the right value "must be discovered experimentally". — same chapter (HIGH)
- Tie-breaking toward larger g "can be quite significant in some maps"; an unordered array open list is best when the search typically holds under about 10 nodes (max 20 to 30). — same chapter (HIGH)
- Octile distance is the best grid heuristic for 8-way movement; straight-line underestimates and Manhattan overestimates. — same chapter (HIGH)
- Do not run many searches at once (separate open lists, cache thrash). Allow at most two: one queue for fast (short-distance) requests and one for slow. Bidirectional A* "is usually a poor choice" (often twice the work behind a barrier); the continent/island problem is better solved with a hierarchy whose top level fails fast. Caching paths is not recommended (too many unique paths). — same chapter (HIGH)
- JPS prunes symmetric moves on uniform-cost 8-neighbour grids and speeds A* by "an order of magnitude and more", with no memory overhead. — [Harabor and Grastien, AAAI 2011](https://users.cecs.anu.edu.au/~dharabor/data/papers/harabor-grastien-aaai11.pdf) (HIGH on the abstract)
- JPS+ (preprocessed JPS): one 40x40 example, A* 180.05 ns, JPS 15.04 ns, JPS+ 1.55 ns (116x). Requires a static map, eight stored numbers per cell, and a uniform-cost grid. Gains depend on openness: up to two orders of magnitude in open maps; in maze-like maps about 20 percent faster than JPS and about 2.5x faster than a highly optimized A*. — [Rabin, Game AI Pro 2 ch. 14](http://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter14_JPS_Plus_An_Extreme_A_Star_Speed_Optimization_for_Static_Uniform_Cost_Grids.pdf) (HIGH)
- Goal bounding: about 8 times faster on a grid. Constraints: static map, four 2-byte values per edge (32 values per node on an 8-edge grid), O(n^2) precomputation. Measured on GPPC and Moving AI maps (StarCraft, Warcraft III, Dragon Age): A* with goal bounding 8.2x faster than A*, JPS+ with goal bounding 7.2x faster than JPS+. It allows non-uniform costs only if they do not change during play. — [Rabin and Sturtevant, Game AI Pro 3 ch. 22](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter22_Faster_A_Star_with_Goal_Bounding.pdf) (HIGH)
- Theta* any-angle: A* paths on 8-neighbour grids are about 8 percent longer than shortest continuous paths; Theta* paths are about 4 percent shorter than A* paths and about 0.1 percent longer than the continuous shortest; post-smoothed A* (A* PS) is 1 to 3 percent shorter than A*. Runtime: Theta* is about 2 to 3 times slower than A* with the octile heuristic and about 2 times faster than A* PS with the straight-line heuristic; results vary with set-up and "there is no agreement on standard experimental setups". Efficiency depends on fast line-of-sight checks; Lazy Theta* is the suggested remedy. — [Nash and Koenig, Game AI Pro 2 ch. 16](http://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter16_Theta_Star_for_Any-Angle_Pathfinding.pdf) (HIGH)
- HPA*: up to 10 times faster than a highly optimized A* with paths within 1 percent of optimal (abstract). — [Botea, Mueller, Schaeffer 2004, summarised in search results](https://papersdb.cs.ualberta.ca/~papersdb/view_publication.php?pub_id=585) (UNVERIFIED: abstract through a search summary; the PDF host was not reachable)
- Shipped hierarchy examples: Dragon Age: Origins used two grid-abstraction levels above the grid; Company of Heroes used a hex-grid high level over a square grid. — Rabin and Sturtevant ch. 17 (HIGH)
- Flow fields (Supreme Commander 2): 1 m cells, 10 x 10 sectors, three per-sector fields (8-bit cost field with 255 = wall; integration field; 8-bit flow field). A path request runs A* over a portal graph, then queues flow-field tiles; tiles are cached by portal and shared across requests with different goals; "merging" A* makes later sources join earlier results. A line-of-sight pass gives exact direction near the goal. Agents with no field steer to the next portal. 50 to 70 percent of pathable space was clear (shared all-ones cost field). Work "is spread out" by a per-tick cap on tiles or grid squares. — Emerson, Game AI Pro 1 ch. 23 (HIGH)
- Incremental replanning: D* Lite (LPA* applied to robot navigation in unknown terrain) reuses earlier searches; the paper compares vertex expansions, accesses and heap percolates against D* on 7 sizes of random terrain with 10 to 40 percent obstacles, 50 maps each. Planning times for conventional replanning in large terrain "can be on the order of minutes". — [Koenig and Likhachev, AAAI 2002](http://idm-lab.org/bib/abstracts/papers/aaai02b.pdf) (HIGH on what it says; its setting is a robot discovering a map)
- Detour offers partial replanning inside a path corridor: `optimizePathTopology` "Attempts to optimize the path using a local area search. (Partial replanning.)" and `optimizePathVisibility`. — [DetourPathCorridor.h](https://raw.githubusercontent.com/recastnavigation/recastnavigation/main/DetourCrowd/Include/DetourPathCorridor.h) (HIGH, header comments only)
- Group-level pathfinding: one query for a whole group; the cost of using a narrower passage (group reconfigures) should be "comparable to the cost of taking a longer path". — [Mars and Chanut, Game AI Pro 2 ch. 20](http://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter20_Hierarchical_Architecture_for_Group_Navigation_Behaviors.pdf) (HIGH)
- Sturtevant's representation chapter: grids take hours to implement, have cheap dynamic cost and passability updates ("player-detected traps in DAO are marked with a few bits"), but are memory-heavy in large worlds and cost more per search; waypoint graphs struggle with unexpected changes. — [Sturtevant, Game AI Pro 1 ch. 18](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter18_Choosing_a_Search_Space_Representation.pdf) (HIGH)

### Inferences
- What each technique solves: weighted A* and a node cap = bounded cost per search; tie-breaking = fewer nodes in open ground; JPS/JPS+/goal bounding = symmetry on uniform static grids (Minecraft nodes carry per-block `costMalus`, step-up moves, a w x w footprint test and a changing world, so the uniform-cost and static preconditions fail); Theta* = shorter, straighter paths (vanilla's box-sweep shortcut already gets most of that cheaply); hierarchy = long searches and fast "no path"; flow fields = many agents sharing a goal; D* Lite = frequent replans on one persistent graph.
- Vanilla heap ordering is by f only. Rabin's tie-break toward larger g is a small change, but only inside a custom `PathFinder` (the vanilla `findPath` is private); the plan already overrides `createPathFinder`. Benefit unmeasured.
- Vanilla's 1.5 weight already sits at the top of the cited "1.1 to 1.5" range, and the plan's trees/forest worlds are the case the chapter calls favourable. Raising it further risks the "significant backtracking" case (fence pens with one gate).
- Flee/"many agents, one goal" is the only flow-field use case in this mod. A herd travelling to a leader's goal is already solved by following one path.

### Gaps
- No source gives measured speed-ups for any of these techniques on non-uniform 3D step-and-fall grids.
- Lazy Theta* and "Optimized Lazy Theta*": only named by Nash and Koenig; I could not retrieve the AAAI 2010 PDF.
- HPA* results table not read.

---

## 3. Big animals and vehicles that cannot turn on the spot

### Takeaway
The exact tools (Dubins, Reeds-Shepp, Hybrid A*, state lattices) are heavy: Hybrid A* is a search over (x, y, heading) at 50 to 300 ms per replan in its published setting. Shipped games with big creatures or vehicles run a normal planner, then shape the motion afterwards: string-pull with the agent radius, plan animations along the path, and steer toward a look-ahead point. The project's own design (2D path, corner test for body sweep, hard/soft turn gates) is already the cheap form. (HIGH on sources; the fit is inference.)

### Cited Findings
- Dubins car: with a bounded turning radius the shortest path between two configurations is a combination of at most three primitives (left, straight, right); ten possible words of length three; Reeds-Shepp (reversing allowed) has 46 words. — [LaValle, Planning Algorithms ch. 15](http://lavalle.pl/planning/ch15.pdf) (HIGH)
- Hybrid A* (x, y, heading): 160 m x 160 m area, 0.5 m cells, 72 headings, typical replans 50 to 300 ms, paths are "drivable" but not optimal; heuristic 1 gave close to an order of magnitude fewer nodes over Euclidean (21,515 vs 1,465 nodes in one open case); Voronoi-field costs push paths from obstacles without blocking narrow passages while plain potential fields make narrow passages effectively untraversable. — [Dolgov et al. 2008](https://cdn.aaai.org/Workshops/2008/WS-08-10/WS08-10-006.pdf) (HIGH)
- Pure pursuit (CMU tech report): choose a goal point one look-ahead distance ahead on the path and steer along the arc that reaches it. Longer look-ahead converges to the path "more gradually and with less oscillation" but "the longer the lookahead distance, the less curvy a path that can be followed"; the method does not model vehicle dynamics (a sharp curvature change at speed can skid the rear). — [Coulter, CMU-RI-TR-92-01](https://www.ri.cmu.edu/pub_files/pub3/coulter_r_craig_1992_1/coulter_r_craig_1992_1.pdf) (HIGH)
- Animation-driven locomotion (Ciupinski, shipped system): a high-level path guides incremental generation of an action path of "transfer" actions plus optional pre- and post-transfer actions; after string-pulling, two close 90-degree turns in opposite directions can make two sharp-turn animations impossible, so points are moved apart if there is room, with a fail-safe of stopping at the first turn, stepping, then running; planning "may cause significant CPU spikes", handled by delaying work by priority (new path lowest, standing characters' action stacks middle, moving characters highest). — [Game AI Pro 1 ch. 25](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter25_Animation-Driven_Locomotion_with_Locomotion_Planning.pdf) (HIGH)
- HZD: robots follow a navmesh path that is "string pulled" continuously; avoidance uses rectangle velocity obstacles, ignores the rear 120 degrees, selects up to 5 obstacles per update by conservative collision time, gives lower-priority robots no avoidance duty, scores candidates with a penalty for turning next to another obstacle; a stuck civilian that begins a 360-degree loop is forced to stop; cost about 60 us per entity in dense areas ("a herd of 20 robots fleeing") on a PlayStation 4. — Ros Martinez, Game AI Pro Online 2021 ch. 9 (HIGH)
- Assassin's Creed Syndicate: carriages avoided via a convex hull rather than a circle or ellipse, because even the tightest ellipse sent NPCs "far away from the sides"; parked vehicles patch the navmesh, with the patching time-sliced over several frames. — [Martel, Game AI Pro 3 ch. 15](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter15_Steering_against_Complex_Vehicles_in_Assassin’s_Creed_Syndicate.pdf) (HIGH)
- Driver San Francisco: a three-tier path scheme (route finding, mid-level planning, low-level optimiser); AI work was spread over frames at 60 fps and path updates happened roughly every second while the path appeared continuous. — [Jenner and Ocio Barriales, Game AI Pro 3 ch. 17](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter17_The_AI_of_Driver_San_Francisco.pdf) (HIGH on the structure; I did not extract further numbers)

### Inferences
- The plan's order (plan a 2D path, check body sweep at sharp nodes, gate speed by remaining turn) matches the shipped pattern (Ciupinski, HZD) and not the robotics pattern (Dolgov). Hybrid A* at 8 headings is at least 8 times the nodes of a 2D search (inference; the paper gives 72 headings), and its published 50 to 300 ms is one to six full 50 ms ticks: REJECT as the main search.
- Pure pursuit's own caveat is a hazard for wide bodies: a long look-ahead cuts corners. A look-ahead point that is only accepted after a box sweep (what vanilla `canMoveDirectly` does) removes the hazard.
- A cheap turn-radius approximation inside A*: add a cost per heading change, using the direction from `cameFrom`. It needs no extra state dimension, but states with different headings still merge per cell (the same loss of optimality Dolgov notes for Hybrid A*), so it is a tuning knob, not a guarantee.

### Gaps
- No public technical source on big-creature locomotion in Monster Hunter, Shadow of the Colossus, ARK, Jurassic World Evolution (see earlier note); I did not find new ones.
- State lattices (Pivtoraiko and Kelly) not read.
- Driver SF per-frame budgets not extracted.

---

## 4. Path quality after the search

### Takeaway
Shipped practice: string pulling with the agent radius already folded into the portals, line-of-sight shortcuts, and cost fields that discourage wall hugging, applied as a finite soft cost so narrow passages stay open. For this mod the vanilla corner-cut + box-sweep shortcut plays the string-pulling role, and the planned soft corner cost plays the wall-avoidance role. (HIGH on sources.)

### Cited Findings
- Funnel algorithm assumes portals already include the agent radius; poor A* corridors give sharp turns and the author prefers fixing the corridor over smoothing; one commenter reports a failure case in the simplified version. — [Mononen, Simple Stupid Funnel](https://digestingduck.blogspot.com/2010/03/simple-stupid-funnel-algorithm.html) (MEDIUM)
- MMO server pathfinding (Square Enix, Game AI Pro 1 ch. 20): NPC size is not used in the search, but the funnel algorithm uses the radius "to push the path away from the border polygons"; this "does not prevent large NPCs from intersecting with a collision boundary"; a table that avoids narrow passages gives "long detours"; a straight-line test to the goal runs first for short distances. One query takes about 4 microseconds; doors are handled by allowing or forbidding door polygons at run time; any other change needs a new table. — [Gravot et al., Game AI Pro 1 ch. 20](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter20_Precomputed_Pathfinding_for_Large_and_Detailed_Worlds_on_MMO_Servers.pdf) (HIGH)
- Supreme Commander 2 ran a blur pass over cost data "to add a cost gradient near walls to improve flow results when going down hallways and around jagged edges". — Emerson ch. 23 (HIGH)
- Voronoi-style cost fields push paths away from obstacles without making narrow passages untraversable; plain potential fields make them effectively untraversable. — Dolgov et al. (HIGH)
- Group path cost: a narrower passage should cost about the same as a detour. — Mars and Chanut (HIGH)
- Smoothing as optimisation: a corridor-map path is relaxed by iterative convex optimisation balancing length, curvature and clearance, "surprisingly simple" but an iterative solver. — Langerak ch. 20 (HIGH)
- Theta* and A* PS shorten paths by 1 to 4 percent on average versus plain 8-neighbour A* in the cited experiments. — Nash and Koenig (HIGH)

### Inferences
- Wall avoidance as a per-node `costMalus` (vanilla already sums `costMalus` into g) must stay finite and small relative to detour cost, or it copies the potential-field failure. A test that a gap one block wider than the body still routes is the guard.
- Corner offset for wide bodies: the plan's aim-point and symmetric footprint already put the animal's centre in the footprint centre; a separate offset step is not needed.
- "Natural-looking animal paths": no professional source found. Straighter paths (shortcuts) and soft wall avoidance are the only sourced levers.

### Gaps
- No source on animal-specific "desire path" realism; no numbers for wall-malus size.

---

## 5. Engineering for many agents

### Takeaway
Published designs agree on four things: bound each search (node cap or iteration count), run few searches at a time with short/long queues, spread any rebuild work under a fixed ms slice, and make one group query serve many members. Vanilla gives per-search caps and a 20-tick recompute throttle per navigation; the plan adds per-herd and failure throttles. A global per-tick queue is the only missing piece and should wait for a measurement. (HIGH on sources.)

### Cited Findings
- Two queues (fast and slow), at most two searches in flight, no time-slicing across many searches (separate open lists and cache thrash). — Rabin and Sturtevant ch. 17 (HIGH)
- Detour sliced queries: `initSlicedFindPath`, `updateSlicedFindPath(maxIter)` ("The maximum number of iterations to perform"), `finalizeSlicedFindPath`, and a partial finalise that returns "the path to the furthest" reached node. — [DetourNavMeshQuery.h](https://raw.githubusercontent.com/recastnavigation/recastnavigation/main/Detour/Include/DetourNavMeshQuery.h) (HIGH, header)
- Unity NavMeshQuery: call order BeginFindPath, UpdateFindPath (repeatable, runs "until the entire route is found or the specified number of iterations have been executed"), EndFindPath, GetPathResult; status InProgress/Success; the experimental struct is now obsolete. — [Unity docs via search](https://docs.unity.com/en-us/engine/current/script-reference/unityengine/experimental/ai/navmeshquery) (UNVERIFIED: search summary)
- Detour tile cache: obstacle add/remove requests go into a fixed queue (`MAX_REQUESTS` = 64); `update()` rebuilds touched tiles in steps and reports `upToDate`; the `dt` parameter is "Currently not used", so there is no real time budget in the engine's own code. — [DetourTileCache.h](https://raw.githubusercontent.com/recastnavigation/recastnavigation/main/DetourTileCache/Include/DetourTileCache.h) (HIGH)
- SC2: dirty sectors are rebuilt from a priority queue "where each item in the queue is given a time slice of a fixed number of milliseconds"; CPU use is capped by tiles or grid squares per tick. — Emerson ch. 23 (HIGH)
- Havok navigation: spread nav work "across multiple frames inside a defined time budget"; a starting foreground budget "about 3 ms" per frame, tuned per platform; updates become visible "at commit points". — [Havok blog, Asynchronous navigation processing](https://www.havok.com/blog/asynchronous-navigation-processing/) (MEDIUM: vendor blog)
- Group queries: one path query serves the whole group; each member keeps its own steering. — Mars and Chanut (HIGH)
- Merging A* in SC2: later sources prefer to join nodes already visited by earlier requests, so path results are shared. — Emerson (HIGH)
- Ciupinski: priority order for delaying locomotion planning (see section 3). (HIGH)
- Stuck handling in shipped code: HZD stops a looping agent; Detour's corridor partially replans; Pottinger path stack with temporary avoidance paths (earlier note). (HIGH/HIGH/HIGH)
- Moving-AI-style stress: "Pathfinding architecture: worst case more important than average" (Carmack, earlier note) (HIGH).

### Inferences
- Because vanilla caps visited nodes, per-search cost is already bounded. Slicing a search across ticks would also need to keep open and closed sets alive between ticks while blocks change underneath; Detour and Unity expose slicing, but both run on a static mesh snapshot.
- Published budgets are few: Havok "about 3 ms" per frame (a 16.7 ms frame target is inference; the post does not state the frame rate) and HZD about 60 us per entity for avoidance. I found no published per-tick path budget for a 20 Hz server. Any number for this mod is the project's own tuning.
- A herd's cost is the leader's search plus members' steering. HZD's neighbour limit (5 obstacles) is a published bound on steering work per member; the plan's capsule spacing with a circle broad phase serves the same role.

### Gaps
- No published queue sizes for a 20 Hz authoritative server; no figures for how often shipped games re-path.
- Unity and Unreal request-queue internals not found.

---

## 6. Threading

### Takeaway
The principle: workers search against an immutable copy of the data, the main thread applies results at commit points, and results are checked again before use because the world moved on. Preconditions are a snapshot that costs less than the search, and no shared mutable world access from workers. The lead's plan correctly lists thread pools as out of scope until measured. (MEDIUM: vendor and engine docs; one preprint.)

### Cited Findings
- Havok: updates are batched and become visible at commit points; this avoids "half-updated" crowds but delays route adaptation; timing differences "can alter emergent behavior across runs and make debugging harder"; async work can raise memory use; define "safe data-access boundaries" for custom path logic. — [Havok blog](https://www.havok.com/blog/asynchronous-navigation-processing/) (MEDIUM)
- Unity: one `NavMeshQuery` instance must not be shared between parallel jobs because path operations write into the query's buffers; use one per job. — [Unity issue tracker and docs via search](https://issuetracker.unity3d.com/issues/crash-on-navmeshquery-updateneighbourlink-when-entering-play-mode-in-a-project-that-uses-navmeshquery-from-ijobforextensions-dot-scheduleparallel-and-nativedisableparallelforrestriction) (UNVERIFIED)
- A 2026 arXiv preprint on a Recast-based multi-threaded pathfinder: workers search off the main loop, graph updates "pause all threads"; threads fall back to synchronous mode on single-core or under 512 MB RAM; reports about 4.5x over single-threaded at high agent counts, and a Table V time of 8.98 ms for a complex 3D terrain search (5,328 nodes) and 12.96 ms for a large open world (6,484 nodes). The paper does not say how results return to the main thread. — [arXiv 2602.04130v1](https://arxiv.org/html/2602.04130v1) (LOW: single preprint, no venue, numbers not independently checked)
- An indie developer reports that moving navmesh generation off the main thread fixed frame rate at the cost of late door-state updates. — [itch.io developer blog](https://itch.io/blog/543720/optimization-nav-mesh) (LOW)
- Flow-field integration memory is separate from other data so "integration work" can be spread across threads. — Emerson (HIGH)

### Inferences
- Hazards to name in the plan if threading is ever measured as needed: stale result (path built on blocks that have since changed) needs a cheap re-validation before use; a block edit during a search; allocation of the snapshot each request (vanilla's `PathNavigationRegion` is a view over chunks, not a copy, so it is not a snapshot in the immutable sense; another researcher covers Minecraft specifics); result ordering and determinism.
- Single-threaded bounded searches (node cap, one large path per herd per tick) are the cheaper lever and already planned.

### Gaps
- No studio postmortem with measured async-pathfinding numbers found. No primary Unreal async-query documentation retrieved.

---

## 7. Dynamic obstacles and world edits

### Takeaway
Engines handle edits with tile-level dirty regions and queued rebuilds (Recast tile cache, Unreal tiles, SC2 dirty sectors), and handle doors with run-time flags rather than geometry changes. A mod that reads blocks at search time has no persistent clearance data to invalidate, so most of this machinery is not needed. Only already-planned (or already-vanilla) path following needs to notice an edit. (HIGH on sources; the application is inference.)

### Cited Findings
- SC2: changed walls and hills mark the sector's cost field and portals dirty; the portal graph is rebuilt for the border nodes of dirty sectors and neighbours; affected paths are rebuilt; all of it via a time-sliced priority queue. "Cost stamps" record the original cost values so a building placed in the world can be undone. — Emerson (HIGH)
- Detour tile cache: obstacle requests queue, only touched tiles are rebuilt; up to 8 tiles per obstacle; compressed tiles. — DetourTileCache.h (HIGH)
- Unreal: the mesh is tile-based and only tiles marked dirty are rebuilt; generation modes Static, Dynamic, Dynamic Modifiers Only; guidance to avoid changes that touch many tiles. — [Epic navigation docs](https://dev.epicgames.com/documentation/unreal-engine/navigation-system-in-unreal-engine?lang=en-US) and [optimization page via search](https://dev.epicgames.com/documentation/ja-jp/unreal-engine/optimizing-navigation-mesh-generation-speed-in-unreal-engine) (MEDIUM; the optimization page was reached through a search summary)
- Doors: precomputed MMO tables support door open/close by allowing or forbidding the door polygons at run time; Sturtevant lists doors as "easy to mark" on waypoint graphs but dynamic changes not known in advance as costly; Detour off-mesh connections carry user flags and a travel direction that the query filter can reject. — Gravot ch. 20; Sturtevant ch. 18; DetourNavMeshBuilder.h (HIGH)
- Other agents as soft obstacles: Fuse raises edge costs on climb edges used by other bots; the chapter says this "is not updating dynamically" and can cause traffic jams. HZD ignores lower-priority robots and obstacles behind. — [Mueller, Game AI Pro 2 ch. 21](http://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter21_Dynamic_Obstacle_Navigation_in_Fuse.pdf); Ros Martinez (HIGH)
- Navmesh patching under parked vehicles was time-sliced; paths are rejected when physically blocked. — Martel ch. 15 (HIGH)
- Sparse dynamic grid: changes in "under a millisecond", edges stored in origin and destination so directed edges (such as a drop) work. — Sturtevant AIIDE 2011 (HIGH)
- Sturtevant: grid passability and cost changes are cheap; the cost of planning rises "if too many cells are re-weighted". (HIGH)

### Inferences
- With no stored clearance, "invalidation" reduces to two things: the per-search column cache (cleared at search start and end, per the plan) and the path being followed. Vanilla re-computes only on throttle, on stuck, or when the target changes; a block placed on the path is found by collision and the stuck check (vanilla 100 ticks; the plan 60 counted ticks).
- Closed gates: vanilla `PathType` already distinguishes closed doors and fences at search time; the plan states dinosaurs cannot open or break fences, so a closed gate is just a blocked node and an open one is walkable, read live. No edge object is needed.
- Other animals as soft obstacles: the plan already separates waiting (blocked by mates) from stuck (blocked by blocks) and lets members pass mates on fallback paths.

### Gaps
- Nothing published on invalidation rates for a block-edit world; no data on how often players edit near active paths.

---

## 8. Water, swimming, climbing and drops

### Takeaway
Engines use a separate mesh or separate agent type per medium (HZD swim mesh; Unity agent types; Minecraft already has separate ground, amphibious and water-bound navigations), and explicit directed links for climbs, drops and jumps (Detour off-mesh connections; Fuse climb mesh; sparse-grid directed edges). Transitions are explicit edges with their own cost and direction. (HIGH on sources.)

### Cited Findings
- HZD: swimming has its own navmesh. (HIGH, earlier note)
- Detour off-mesh connections: endpoints A and B, radius, flags, area id, and a direction field (A to B only, or bidirectional); `walkableClimb` is the maximum traversable ledge "(Up/Down)". — DetourNavMeshBuilder.h (HIGH)
- Fuse: traversal links are separate "climb meshes" searched by a small second A* after the navmesh path hits a designer-placed link; edges are normalised and increased when other bots use them. — Mueller ch. 21 (HIGH)
- Voxel navmeshes can include "non-standing" spaces (crouch, prone, swim) by annotating extra regions and letting the agent contort. — [Kirst, Game AI Pro 2 ch. 32](http://www.gameaipro.com/GameAIPro2/GameAIPro2_Chapter32_Extending_the_Spatial_Coverage_of_a_Voxel-Based_Navigation_Mesh.pdf) (HIGH on the idea)
- MMO server: falling polygons are simulated as a fixed fall with predictive motion; the size of the lookup table shrank by up to 20 percent from the reordering of falling polygons. — Gravot ch. 20 (HIGH)
- Sparse 3D grid with directed edges "such as the ability to jump down from a height that can't be climbed". — Sturtevant AIIDE 2011 (HIGH)
- 3D free-flight: sparse voxel octrees as the navigation structure, built at run time for dynamic levels, with a post-search smoothing; relevant only for flyers. — [Brewer, Game AI Pro 3 ch. 21](http://www.gameaipro.com/GameAIPro3/GameAIPro3_Chapter21_3D_Flight_Navigation_Using_Sparse_Voxel_Octrees.pdf) (HIGH on scope; I did not extract numbers)

### Inferences
- For this mod: ground navigation with a wading cost (plan: wading up to 0.55 of body height), a drop limit (plan: 3 blocks), and per-species step height are already node-level rules. Climb-out of water and big drops are the places where a directed edge (cost depends on direction) matters; vanilla `getNeighbors` already treats down-moves and up-moves separately, so no new graph structure is needed.
- Deep-water swimming for a species that can swim would use vanilla's separate water-bound or amphibious navigation, switched at shore cells.

### Gaps
- No source on transition handling at shore for very large animals.

---

## 9. Testing pathfinding

### Takeaway
The academic standard is bucketed scenario sets with a known optimal length, reported as success, length ratio, expansions and time per bucket. Maze sets with fixed corridor widths and room sets exist and map directly to "a w-wide body must pass a w-wide corridor". Pure property and soak tests are my own design, not sourced practice. (HIGH on Moving AI facts.)

### Cited Findings
- Scenario file: nine fields (bucket, map, width, height, start x,y, goal x,y, optimal length); optimal length uses sqrt(2) diagonals and assumes no corner cutting through walls; (0,0) is the upper-left corner. — [Moving AI formats](https://www.movingai.com/benchmarks/formats.html) (HIGH)
- Problems are random start/goal pairs; bucket number is the optimal length divided by 4; at most 10 problems per bucket per map; 100,000 pairs sampled (200,000 for width-1 mazes); unfilled buckets discarded; results reported by bucket "reduces the variance". — [Sturtevant, Benchmarks for Grid-Based Pathfinding, TCIAIG 2012](https://www.cs.du.edu/~sturtevant/papers/benchmarks.pdf) (HIGH)
- Map families: Baldur's Gate II (120 maps), Dragon Age: Origins (156 maps), Warcraft III, StarCraft (76 maps), random maps with 10 to 40 percent blocked, room maps (room sizes 8, 16, 32, 64; doors opened with probability 0.8; 512 x 512), and mazes (512 x 512, corridor sizes 1, 2, 4, 8, 16, 32). Maps are reduced to the largest connected component. The paper warns that scaling a map does not preserve its properties, and that artificial maps differ from designed maps. — same paper (HIGH)
- Metrics the paper uses to characterise maps: number of states, estimated longest shortest path, transit-node count and others. — same paper (HIGH)
- The Grid-based Path Planning Competition has run since 2012 on these maps. — Rabin and Sturtevant ch. 22 (HIGH)
- 3D voxel set from Warframe with a start/goal x,y,z and optimal length. — Moving AI voxels page (HIGH)
- HAA* evaluation method: 720 maps, 100 random problems each, two agent sizes, percentage path error `(apl - opl) / opl x 100`. — Harabor and Botea (HIGH)

### Inferences (mine, no source)
- Property test: for any returned path and body box, sweep the box between consecutive nodes through the block readers and assert it fits. A brute-force "does the box fit here" scan is the oracle for the node test; Harabor's completeness claim gives a second property (a path for width w exists whenever any exists).
- Scenario set: generate voxel mazes and rooms with corridor widths 1 to 9 and run each width class through bucketed start/goal pairs; compute optimal cost with an uncapped plain search; report success rate, cost ratio to optimal, nodes visited, time per request, partial-path rate, stuck events per 1,000 ticks.
- Soak: N herds of mixed species in a fenced pen for a fixed number of ticks with block edits scripted; assert maximum per-tick path time and zero unrecovered stuck animals.

### Gaps
- No public benchmark exists for large-body pathing in edited block worlds. Whether the Moving AI maps can be voxelised faithfully for width tests is untested.

---

## 10. Fit for a mod inside another game's entity system, and proposals

### Takeaway
Most professional techniques are overkill here. The vanilla mechanism (weighted A*, node cap, best-so-far, per-node cost, box-sweep shortcut) already contains the cheap form of what the sources recommend; the plan's existing items fill the main gaps. The new evidence supports a small set of additions, mostly test infrastructure and one soft cost, and it says to reject JPS, goal bounding, D* Lite, per-size navmeshes, Hybrid A* and flow fields until a measurement says otherwise.

### Cited Findings
(All findings are in sections 1 to 9. Technique-by-technique fit summary with the evidence behind each verdict is in the table below.)

### Inferences — technique verdicts and proposals

Technique: realistic for this mod? cheapest useful form.

| Technique | Realistic here? | Cheapest useful form |
|---|---|---|
| Annotated A*, true clearance | Yes, already in plan | On-demand centred w x w x h test in the node evaluator, column cache per search |
| Per-size navmesh, HAA*, persistent clearance map | No | none; would need dirty-region updates per block edit |
| Weighted A*, node cap, partial path | Already vanilla | Keep; tune per-species cap only |
| Tie-break toward larger g, octile heuristic | Maybe | A custom `PathFinder` already exists as an override point; measure nodes visited first |
| JPS, JPS+, goal bounding | No | none: uniform static grid only |
| Theta*, funnel | Mostly covered | vanilla box-sweep shortcut |
| HPA*-style hierarchy over chunks | Later, only if measured | a coarse region id for fast "no path" |
| Flow field / Dijkstra map | Only for flee, only if measured | bounded Dijkstra from the threat |
| D* Lite / LPA* | No | none |
| Hybrid A*, Reeds-Shepp, lattices | No | corner sweep test (already planned) |
| Pure pursuit / look-ahead | Yes, small | aim point accepted only after box sweep (vanilla) |
| Sliced or threaded search | Not now | node cap bounds cost |
| Path cache | No | none (Rabin) |
| One path per herd | Yes, already | leader's path, followers trail |
| Property and bucketed scenario tests | Yes | see P11 |

Proposals table. Evidence column gives the section. Tag: CONFIRMS = keeps a planned item, CHANGES = alters one, ADDS = new. Verdict: DO / DEFER (measurement) / REJECT. "Simplest form / cost, memory / LOC and state / verdict" fields are merged into the table cells.

| # | Proposal | Problem it solves | Evidence | Simplest form; cost and memory; LOC and state; verdict | How a test proves it | D-number, tag |
|---|---|---|---|---|---|---|
| P1 | Centred, symmetric, on-demand true-clearance footprint test as the node check, width and height per species, with the per-search column cache | Wide bodies stuck or sent into gaps they cannot enter; vanilla `floor(w+1)` skew | S1: Harabor completeness claim; SC2 wall cushioning; vanilla evaluator reads `PathType` per node | Already planned. Cost per node about w x w columns, not measured; the cache removes repeat reads. No persistent state (cache cleared at search start and end). Small LOC (inside the evaluator the plan is rewriting). **DO** (highest benefit against cost) | Differential test: node check vs brute-force box-fit scan on random voxel maps for w = 1 to 9; maze with corridor width w passes width w and fails width w+1 | D387 wide-body start node and part A "box-aware nodes": CONFIRMS |
| P2 | Per-search node cap by species and "best so far" partial path; walk the partial path then re-ask at the rate limit | Unbounded search spikes; no path to a goal behind a fence | S2/S5: Rabin (bounded search), Detour partial finalise, vanilla caps and returns nearest-to-target path | Already planned and vanilla. Cost bounded by cap; no new state. **DO** (exists) | Search on an unreachable goal stops at the cap and returns a partial path; log partial-path rate; assert max nodes visited per search never exceeds the cap | node multiplier item (backlog), D387: CONFIRMS |
| P3 | One search per herd (leader), followers trail it; a path that fits the herd costs about the same as a longer detour | Cost grows with herd size; corridors | S2/S5: Mars and Chanut (single query per group, narrow-passage cost comparable to a detour), SC2 merging A* | Already planned (trail, single file in corridors). No new state. **DO** (exists). The only addition is a soft cost term when the planned path width is below the herd's open-formation width; a cost number is the project's own tuning | Test: a herd with a 1-wide shortcut and a 4-wide detour picks the wider route when the detour is within the chosen cost margin; per-tick path count per herd is at most 1 | herd travel items: CONFIRMS |
| P4 | Open-ground preference as a small finite `costMalus` for nodes near solid blocks, scaled by body width | Wall hugging and corner clipping of wide bodies | S4: SC2 blur pass; Dolgov Voronoi field vs potential fields; MMO funnel pushes off borders; vanilla sums `costMalus` | Fold into the existing "corner clearance as a soft path cost" item. Extra reads: the ring around the footprint, which the footprint scan already touches (not measured). No new persistent state. About tens of LOC. **DO** if kept finite and small | Gap one block wider than the body still routes; in an open room with a wall on one side the path stays off the wall when an equal-length alternative exists; nodes visited rise by a bounded factor on the benchmark set | "Corner clearance as a soft path cost" (backlog): CONFIRMS and extends |
| P5 | Property test "a returned path is traversable for the animal's box" plus oracle fit scan | Silent regressions in clearance, drops, step height | S9 inference; HAA* evaluation counts problems and errors; Sturtevant benchmark practice | Test code only. No runtime cost. About 100 to 200 LOC with fixture maps. **DO** | The test itself: failing paths found by seeded random voxel maps are saved as fixtures | none (new test item): ADDS |
| P6 | Bucketed scenario regression set (rooms, mazes with corridor widths 1 to 9, forests, a pen with one gate), metrics per width class: success, cost ratio to optimal, nodes visited, time per request, stuck events | No way to compare changes or detect slowdowns | S9: Moving AI scenario format, buckets of optimal length / 4, corridor-width mazes, GPPC | Test and tool code; compute optimal with a slow uncapped plain search. Offline only. Medium LOC (a map generator plus a runner). **DO**, but run it in the unit-test tier, not the live server | Fixed seeds; thresholds on success rate and nodes visited; a PR that raises either fails | BH.1 profile item: ADDS (extends it) |
| P7 | Soak test: mixed herds in a pen with scripted block edits over a fixed tick count; assert max ms per tick, zero permanently stuck animals | Rare stuck states and spikes | S5, S7 inference; Carmack worst-case rule (earlier note) | Test only. **DO** (uses the stuck ladder already planned) | Counters: stuck episodes recovered by each ladder rung, path requests per minute, longest search | D387 stuck ladder: CONFIRMS |
| P8 | Global per-tick search budget with a short and a long queue; deferred requests retry next tick | Several herds re-pathing in the same tick | S5: Rabin (two queues), Havok (3 ms budget), SC2 time slice | Smallest form: a counter of searches started this tick across the server; extra requests wait one tick (the plan's per-herd and failure throttles already exist). About 40 LOC; state: a small queue. **DEFER**. Measure: worst tick time with all species herds re-pathing together in BH.1; if one tick's path time exceeds the lead's chosen budget, add it | Tick-time histogram under the soak test; assert searches started per tick is at most the cap | D298 profile; "one large-species path per herd per tick": CHANGES (adds a global cap) if adopted |
| P9 | Short repair path to a node about 16 blocks ahead on the old path (a local replan) | Full re-path spikes when stuck | S2: Detour corridor `optimizePathTopology` is a local partial replan; Pottinger path stack (earlier note); no numbers published | Bounded search (small node cap) before the full search. Cost: one extra small search on failure; no new state beyond the old path. About 30 LOC. **DEFER**. Measure: BH.1 stuck-recovery search time vs full re-path | Compare nodes visited and success of repair vs full re-path in the soak test | D298: CONFIRMS the lead default (keep full re-path until measured) |
| P10 | Tie-break larger g in the open list, and octile heuristic | Fewer expanded nodes | S2: Rabin ch. 17 | Needs a custom `PathFinder` search loop (vanilla `findPath` is private), plus heap comparison change. Gain not measured for a 1.5-weighted search over 3D nodes. About 50 LOC. **DEFER**. Measure: nodes visited per bucket on P6 with and without | Same P6 set | none: ADDS (candidate) |
| P11 | Pool Node objects and the node map across searches | Garbage per search | S2: Rabin (allocation can cost an order of magnitude); vanilla allocates per search | A custom evaluator that reuses a node pool. Medium LOC; state: the pool (cleared per search). **DEFER**. Measure: allocation rate per search in a JFR or profiler run | Compare GC time and ms per search | "Less garbage per herd tick" item: CONFIRMS and extends |
| P12 | Hierarchy over chunks or regions (HPA*/HAA* style), or a coarse region id for "no path" | Long searches; fast failure for unreachable goals | S2: HPA* up to 10x (UNVERIFIED), HAA* graphs 4 to 18.5 percent of nodes, Rabin (hierarchy fails fast) | Smallest form is the plan's bounded reachable-area fill (6,000 blocks) for fenced herds. A persistent hierarchy needs dirty regions per block edit. **REJECT** now; reopen only if BH.1 shows a long-journey search over the cap | Journey of 100+ blocks in open ground completes under the cap; if not, reopen | "Inside a fence, journey targets come from the reachable area": CONFIRMS |
| P13 | Flow field or Dijkstra map for flee | Many animals fleeing from one threat | S2: SC2 flow fields; HZD "herd of 20 fleeing" avoidance cost | Bounded Dijkstra from the threat within a radius, each member steps downhill. Cost about radius squared cells; state: a field per flee event. **DEFER**. Measure: path searches per tick when a herd flees (if each member searches) | Flee test: 20 members flee without a spike | none: ADDS (candidate) |
| P14 | Limit steering neighbours per member to the few most urgent by time to collision, ignore mates behind, lower priority yields | Per-member steering cost and mutual blocking | S3/S7: HZD (5 obstacles, rear 120 degrees ignored, priority), Pottinger (earlier note) | Part of the planned capsule spacing and view cones; the cap number is the project's own. **DEFER** the cap. Measure: herd tick ms at 20 members | Herd tick time vs members | "View cones for separation and cohesion": CONFIRMS |
| P15 | Do not cache paths or clearance across searches | Stale data after block edits | S2, S7: Rabin ch. 17; DAO grid practice | A rule, no code. **DO** (as a recorded rule) | n/a | none: CONFIRMS |
| P16 | Gates as per-search block reads (no persistent edge); closed gate = blocked, open = walkable | Door state in the path | S7: vanilla `PathType`; MMO door polygons checked at run time | Already vanilla and in the plan. **DO** (exists) | Path through an open gate; after the gate closes, a new search returns no path and the animal waits | fence and gate items: CONFIRMS |
| P17 | Path-ahead revalidation (check the next nodes' footprints every N ticks) | A block placed on the path | S7 inference | About 30 LOC; reads w x w x h per checked node per interval. **DEFER**. Measure: how often animals reach the 60-tick stuck threshold because of player edits in a playtest | Place a block on the path in a GameTest; animal re-paths within the chosen interval | D387 stuck ladder: ADDS (candidate) |
| P18 | Turn-radius cost term via heading change from `cameFrom` | Hard-gate stops at sharp turns | S3: Dolgov (merged states mean no optimality) | A per-node cost; no new state dimension; tens of LOC. **DEFER**. Measure: hard-gate stops and stall events per 100 journeys in playtest logs | Same count with and without | D346: ADDS (candidate) |
| P19 | Hybrid A*, Reeds-Shepp, state lattice planner | Exact turn-radius plans | S3: Dolgov 50 to 300 ms at 72 headings; Lavalle | **REJECT**: orders of magnitude over a tick budget; the corner sweep test covers the need | n/a | D346 and corner test: CONFIRMS |
| P20 | JPS, JPS+, goal bounding | Symmetric-path expansion | S2: Harabor and Grastien; Rabin ch. 14, 22 | **REJECT**: requires uniform cost and (JPS+, goal bounding) a static map plus preprocessing; Minecraft nodes have varying cost, step moves and an edited world | n/a | none: CONFIRMS |
| P21 | D* Lite / LPA* incremental replan | Frequent replans on one graph | S2: Koenig and Likhachev | **REJECT**: persistent per-vertex search state; the setting is a robot discovering terrain; replans are rare and bounded here | n/a | D298: CONFIRMS (keep full re-path) |
| P22 | Per-size navmesh bake, Recast tile cache, HAA* hierarchy | Multiple agent sizes | S1: Recast, Unity, Unreal, HZD; HAA* | **REJECT**: needs a bake and dirty-tile rebuild for every block edit; the on-demand test costs no stored data | n/a | none: CONFIRMS |
| P23 | Thread pool for searches | Search time | S6: Havok commit points; Unity per-job query; arXiv preprint | **REJECT** now (the plan already says measure first). Reopen only if capped searches measure above the lead's per-tick budget after P8; needs a snapshot cheaper than the search | n/a | Backlog "Out of scope": CONFIRMS |
| P24 | Time-sliced (resumable) searches | One long search blocks the tick | S5: Detour/Unity sliced queries; Rabin warns against simultaneous searches | **REJECT**: the node cap already bounds cost; slicing across ticks must survive block edits mid-search | n/a | none: CONFIRMS |
| P25 | Theta* / Lazy Theta* / funnel | Staircase paths | S2, S4: 4 percent shorter paths, 2 to 3 times slower than A* | **REJECT**: the vanilla box-sweep shortcut already shortens paths; the plan's sweep item covers it | n/a | "box-sweep shortcut" item: CONFIRMS |

### Ranked DO list (benefit against cost, my judgement)
1. P1 centred clearance footprint (already planned, largest benefit, no persistent state).
2. P2 node cap and partial path (already vanilla and planned).
3. P3 one search per herd (already planned).
4. P5 path-traversability property test (no runtime cost, catches the worst class of bug).
5. P6 bucketed scenario set (one-time cost, gives P8 to P11 their measurements).
6. P4 finite wall-avoidance cost (small, extends a planned item).
7. P7 soak test.
8. P15 no path cache, P16 gates as live reads (rules, already true).

### Gaps
- No measured cost for any of these in a Minecraft-class block world; every cost cell above is "not measured" unless a source number is named.
- No published pathfinding budget for a 20 Hz authoritative server.
- Sources I could not reach: Company of Heroes GDC 2007; HPA* full text; Lazy Theta* paper; the 0 A.D. pathfinder document (the Wildfire Games site and the Utrecht copy were unreachable); Unity and Unreal manual pages for multi-agent behaviour (search summaries only).
- The vanilla behaviour summary comes from toolchain source copies whose version is not stated in the files; the backlog already tasks a check against 26.2.
