# Agent-authored keyframe clips for cuboid GeckoLib creatures: rules, workflow and audit of the project rules

Date 2026-12-01. About 17 tool calls. Search was thin: several targets (Mojang animator statements, GeckoLib wiki easing page, Blockbench tutorials, GDC talk bodies) returned no usable text. Those are listed in Gaps, not filled from memory. Labels: HIGH = primary source read this session; MEDIUM = single secondary source or a search snippet; LOW = inference; UNVERIFIED = not found.

Already in the repo, not repeated: the GeckoLib survey (N1-N9 data faults, spring/tail-lag/look-at plan) and the Beta resources report (clip checker proof, IK bake, additive-mode trap). This file covers only what is new, wrong or missing.

## 1. Vanilla and Bedrock animation style (sniffer, camel, armadillo, frog, warden, breeze, creaking)

### Takeaway
No public Mojang-animator statement on timing, pose counts or easing was found. Only the Bedrock data model is documented. Any "vanilla style" numbers (pose counts, loop lengths) must come from our own reading of vanilla assets, which the project forbids extracting; so treat vanilla-style claims as UNVERIFIED and use the published data model plus references.

### Cited Findings
- Bedrock animations are channel based (rotation, position, scale), each channel a list of keyframes; skeleton resets to the geometry rest pose each frame and channels from all active animations are added per axis first, then converted to a transform. [HIGH] — [Microsoft Learn: Animations Overview](https://learn.microsoft.com/en-us/minecraft/creator/documents/animations/animationsoverview)
- A keyframe has a "pre" and "post" value, so a curve can be continuous or have a deliberate discontinuity (instant jump) at a key. [HIGH] — same page
- The vanilla quadruped walk is not keyed at all: it is a Molang cosine driven by distance moved (`cos(anim_time*38.17)*80` on legs, opposite signs on diagonal pairs), so stride is tied to distance travelled and feet cannot slide for speed changes. [HIGH] — same page
- `lerp_mode` is `linear` or `catmullrom` per keyframe object in the Bedrock schema. [MEDIUM, third-party mirror] — [bedrock.dev Schemas](https://bedrock.dev/docs/stable/Schemas.md)
- Mojang's published animations document does not mention easing curves, pose counts or loop lengths; the Learn page does not cover `lerp_mode` at all (search found only the schema mirror). [HIGH for absence on that page]
- Sniffer reveal coverage mentions "shuffling feet and a wildly active snout"; this is press paraphrase, not an animator statement. [LOW] — [Windows Central](https://www.windowscentral.com/gaming/minecraft/heres-our-first-in-game-look-at-minecrafts-chonky-sniffer-mob)
- Player feedback (opinion only, not evidence of Mojang practice): some find camel/sniffer/armadillo walks "too realistic" for Minecraft; others find old mobs stiff next to new ones; a commenter says vanilla style keeps limbs stiff without bending. [LOW] — [Minecraft Feedback](https://feedback.minecraft.net/hc/en-us/community/posts/44608709433485-Make-IDLE-ANIMATIONS-to-all-mobs-and-WALKING-ANIMATIONS-more-vanilla-style)

### Inferences
- A distance-driven cosine cycle (vanilla's own method) is a strong argument for procedural/Molang legs on walk and run in our mod, and baked keys only for non-locomotion clips (drink, roar, eat). The survey already lists distance-driven walk as a GeckoLib 5 item; this is independent confirmation from the Bedrock primary doc. [LOW-MEDIUM]

### Gaps
- No Mojang animator talk, dev post or interview giving timings, easing or key counts for sniffer, camel, armadillo, frog, warden, breeze, creaking. Next step if wanted: Minecraft Live segments and Mojang artist posts; Minecraft Wiki mob pages do not list keyframe data.
- Inspecting vanilla JSON/Java animation constants was not done (project rule: no extraction of game files).

## 2. The 12 principles on blocky rigs, with numbers

### Takeaway
The principles transfer, but the primary summaries give no frame counts. Concrete numbers must come from the project's own measured references (video clip frame-counting) and from biomechanics. A cuboid rig makes two principles harder (squash/stretch is mostly unavailable; smooth arcs need position keys to hide seams, as the raptor drink showed).

### Cited Findings
- Principle list and definitions (anticipation, follow through/overlap, slow in/slow out, arcs, timing, secondary action, straight-ahead vs pose-to-pose). The article gives NO numbers for frames, spacing or offsets. [HIGH for content, absence of numbers confirmed] — [Wikipedia: Twelve basic principles of animation](https://en.wikipedia.org/wiki/Twelve_basic_principles_of_animation)
- Follow-through/overlap: parts start at different times, leader first, rest trail; practical Blockbench step is to offset tail keyframes from body keys. [MEDIUM, search summary only; the Spine page itself gave no numbers] — [Esoteric Software blog](https://de.esotericsoftware.com/blog/Follow-through-and-overlapping-action-Animating-with-Spine-8)
- Guerrilla (Horizon) machines: body follows head 6 frames later, tail 12 frames later (per the repo's earlier report). [UNVERIFIED this session: the talk text could not be read; the GDC Vault page is paywalled] — [GDC: Breathing Life into the Machines of Horizon Zero Dawn](https://gamedeveloper.com/art/video-breathing-life-into-the-machines-of-i-horizon-zero-dawn-i-)
- Ostrich/emu: walking is an inverted-pendulum gait with duty factor below 0.5 marking the walk-run style change in birds; head bobbing has a hold phase and a thrust phase and stabilises head height in quail (not ratite-measured). [MEDIUM] — [Hancock et al. 2007](https://people.ohio.edu/stevensn/documents/Hancock%20et%20al%202007%20Tinamous%20early%20view.pdf), [Nyakatura and Andrada](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC3987125/), [PMC3107644](https://pmc.ncbi.nlm.nih.gov/articles/PMC3107644)
- Foot sliding: practitioners keep foot translation linear/planted and fix slide by editing the graph. [LOW, one anonymous animator quote from search snippet; generic Maya/Blender, not blocky]. — [Pluralsight walk cycle](https://www.pluralsight.com/blog/tutorials/12-steps-walk-cycle-animation)

### Inferences
- Phase offsets for tail/neck chains should be derived per clip: offset each chain bone by a small constant fraction of the cycle (start with 1 key-frame-time per bone along the chain, then judge by eye). The "6 and 12 frames" figure is a starting hypothesis only. [LOW]
- Do not use squash/stretch on cuboid rigs; replace with scale keys only on whole-body breathing or the throat flap, and verify no cube seams open (the drink clip's seams were the dominant cost). [LOW]

### Gaps
- No source with contact/passing/up/down pose positions in degrees for bipeds on blocky rigs. Williams' Survival Kit not accessible. Walk-cycle pose tables must be built from the project's own reference videos.
- No ratite phase table (hind-limb phase, head-vs-foot lag) found.

## 3. Dinosaur and large-animal locomotion references

### Takeaway
Theropod speed estimates are method-limited; use them only for relative speed order and stride-per-hip-height scaling, which the repo already does. Game values stay tuned in game (project rule).

### Cited Findings
- Alexander's trackway formula v = 0.25 g^0.5 stride^1.67 h^-1.17 (Ruiz correction 0.226); Froude ~17 treated as fast running; large theropods probably limited to fast walking; method poor at moderate speeds. [MEDIUM, mixed-quality summary] — [PMC7220109](https://pmc.ncbi.nlm.nih.gov/articles/PMC7220109), [Scientific American](https://www.scientificamerican.com/article/tyrannosaurs-were-power-walkers/)
- Late Triassic theropod trackways: step width decreases with speed (relative stride length is the speed proxy). [MEDIUM] — [PMC5550975](https://pmc.ncbi.nlm.nih.gov/articles/PMC5550975)
- Trackway speeds were overestimated on compliant substrates in extant-bird tests. [MEDIUM] — [LJMU paper](https://researchonline.ljmu.ac.uk/id/eprint/26667/1/Speed%20from%20fossil%20trackways%20calculations%20not%20validated%20by%20extant%20birds%20on%20compliant%20substrates.pdf)

### Gaps
- No gait phase tables, head/tail counter-motion amplitudes or sauropod-specific numbers retrieved. The repo's own science note (36 sources) is the better reference; not re-fetched.

## 4. GeckoLib and Bedrock technical practice

### Takeaway
Bedrock gives linear and catmullrom only; the GeckoLib wiki easing page could not be read. Technical rules below come mainly from the repo's earlier verified findings; this session adds the Bedrock data model facts and flags two accuracy issues.

### Cited Findings
- Rotations are degrees, XYZ order; vertices are translated, rotated, then scaled; missing bones in an animation are ignored; scale accepts a scalar. [HIGH] — [Microsoft Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/animations/animationsoverview)
- Names: start with a letter, lowercase recommended, alphanumerics, underscores, periods. [HIGH] — same
- Molang expressions can be used for keyframe values, so procedural sine motion (breathing, tail sway) can live inside a clip. [HIGH] — same
- Easing in Blockbench is a curve shaping progress between keys (AzureLib doc); Blockbench expressions are not kept in glTF/FBX exports. [MEDIUM] — [AzureLib: Animating in Blockbench](https://moddedmc.wiki/en/project/azurelib/latest/docs/blockbench/animating_in_bb)
- Catmull-Rom needs four keys (p0..p3) per segment; at a loop seam the neighbour keys must wrap or the curve pops. [MEDIUM, one engine's implementation (Eyelib); matches the repo's N5 finding that 927 looping channels lack a seam wrap] — [DeepWiki Eyelib](https://deepwiki.com/TT432/eyelib/5.2-keyframes-and-interpolation)

### Inferences (scriptable checks on an .animation.json; own code, no dependency) [LOW-MEDIUM, mine]
1. Loop seam: for every channel of a looping clip, value(0) == value(length) within 0.01 deg/px, and with catmullrom a duplicate seam key exists.
2. No key at t >= length (the repo already found 11 bones at 4.75 s in a 4.74 s clip).
3. Euler wrap: any consecutive key pair differing by more than 180 deg on an axis is a flip risk; flag, do not auto-fix.
4. Max angular velocity per bone (deg per frame) against a per-bone budget; flag keys that move more than N deg in one frame (the drink clip's "jerk" was found only by a flicker check, after all single-frame checks passed).
5. Direction-reversal count per channel (flicker). Already built for drink as `flicker.py`; port it.
6. Phase offsets: for tail/neck chains, cross-correlate adjacent bones; flag chains where all bones peak on the same frame (the "all bones in sync" mistake).
7. Foot contact: sample world foot position (needs rig pose code) during stance; slide per frame must be ~0 relative to ground travel; foot height at contact within 0.2 px of ground.
8. Rest-pose-only channels and out-of-range magnitudes (repo N1/N2).
9. Self-intersection and seam checks need geometry; the repo's seam/poke scripts exist outside the repo; porting them is the high-value step.
Not scriptable from keys alone: whether motion "reads" as heavy, anticipation quality, weight. These need rendered review.

### Gaps
- GeckoLib wiki easing list (wiki.geckolib.com paths 404'd via fetch), blend/transition recommendations, GeckoLib 5 loop seam behaviour: UNVERIFIED this session; rely on the repo survey `[v]` items.

## 5. What respected mod animators publish; beginner mistakes

### Takeaway
Little retrievable. No Alex's Mobs/Naturalist/Mowzie/Unusual Prehistory animator essays were found. Mistake lists below come from general animation teaching and the project's own history, flagged as such.

### Cited Findings
- General beginner mistakes named across sources: stiff first pass needing a refinement pass; sliding feet from eased foot curves; seams/pops when the loop is not cycled. [LOW] — [Pluralsight](https://www.pluralsight.com/blog/tutorials/12-steps-walk-cycle-animation), [Blender Studio training](https://studio.blender.org/training/animation-fundamentals/5d70e50c679d15ec6e69297b)
- Project-owned evidence (strongest in this file): the 20-version gallimimus drink. User corrections that recur across versions: stiff / not mimicking references, cubes disconnecting, head always pointing down against the reference, too much head lift per swallow, jerking back and forth, neck clipping through the body. [HIGH, local] — `docs/superpowers/handoffs/2026-11-02-gallimimus-drink-clip-handoff.md`

### Gaps
- No Blockbench-community tutorial text, Mowzie/Alex's/Ice and Fire animator commentary. "What makes players call an animation janky" has only generic and forum opinion; no study.

## 6. Agent-driven and LLM-authored animation

### Takeaway
Published evidence says: LLMs plan high-level motion plausibly but place body parts poorly, make unreliable timing, and accumulate errors across joints; a render-review loop works but is expensive and its reviewer misreads fine 3D detail. The realistic ceiling for an agent is a good first draft of coarse-motion clips verified by numeric checks, with the lead approving the look. Agents should not be asked to nail secondary-motion polish without reference-derived numbers.

### Cited Findings
- LLM high-level plans score 4.5-4.7/5 feasibility, but body-part placement accuracy is 50-75% (best 73.5%); best whole-body animation 3.29/5 vs 4.57 for oracle. Errors accumulate; one wrong key joint ruins a motion; upper arm/leg worst; accuracy falls as motions get longer; timing comes out in whole/half seconds with little precise control; rotation direction and magnitude are weak. [HIGH, primary] — [arXiv 2505.21531](https://arxiv.org/html/2505.21531v2)
- What helped: piece-by-piece queries, hierarchical low-level planning, self-reflection, stronger models; authors recommend LLMs do planning and specialised models/constraints do joint dynamics. [HIGH] — same
- Kubrick: an LLM writes Blender Python, a VLM reviewer sees key-frame screenshots plus armature start/end coordinates and returns Pass/Reject with suggestions; max 15 iterations; RAG cut average iterations 20.25 to 11.90; no with/without-review quality metrics reported; VLM misreads subtle 3D details and orientation; human-in-loop raises success. [HIGH, primary; but video-generation context] — [arXiv 2408.10453](https://arxiv.org/html/2408.10453v2)
- Other work found by search but not read: Re2MoGen (LLM keyframe planning via MCTS + RL), MLLM keyframe designer/animator (2406.10740), Microsoft Research LLM animation on rigged Unity models. [UNVERIFIED content] — [arXiv 2604.17807](https://arxiv.org/pdf/2604.17807), [arXiv 2406.10740](https://arxiv.org/html/2406.10740v3)
- No published work found on LLM authoring of GeckoLib/Bedrock cuboid clips specifically. [absence, MEDIUM: one broad search]

### Inferences
- The drink clip's 20 versions fit these findings: the agent built a solver (poses, IK, seam slides) rather than hand-keying, and the costs came from verifiable geometry (seams, poke-through), not from motion plans. Good per-iteration yield came from adding a numeric check that mirrors each user complaint (flicker.py, back_poke.py). [MEDIUM, from local handoff]
- Recommended workflow (mine, LOW-MEDIUM): (1) reference first: frame-count a reference into a table of key poses with times, from the plan's reference; no invented values. (2) Keys only: 5-9 key poses per clip at whole-frame times, joint-by-joint hierarchical, big bends on few joints; (3) breakdown/overlap pass by offsetting chain bones; (4) run scripted checks (section 4); (5) render a contact sheet at key and in-between frames and review as a fresh agent that sees only the sheet and the reference, not the author's reasoning; (6) one user review, then stop iterating when limits are model-side (the handoff reached this at v19).
- The check that was missed was a jerk across frames; add a per-bone velocity/reversal check to the default suite before any render review.

### Gaps
- No quantified benefit of contact-sheet review for keyframe quality (Kubrick gives none). Video-model review: not found.

## 7. Outside-Minecraft craft (lead scope addition): how each maps to cuboid GeckoLib rigs

### Takeaway
Most outside talks target IK/procedural systems on skinned rigs. Their principles transfer; their mechanisms mostly do not without extra code.

### Cited Findings and mapping
- David Rosen, Overgrowth, GDC 2014: very few key poses (a commenter says 13 keyframes total), responsiveness first, spring-style interpolation, spring damper on crouching; [LOW, forum summaries only; talk text paywalled] — [GDC Vault](https://gdcvault.com/play/1020583), [forum thread](https://discussions.unity.com/t/an-indie-approach-to-procedural-animation-gdc-video-talk/538228). Maps: sparse keys plus code springs is exactly the repo's C2-C6 plan. Does NOT transfer: Overgrowth is humanoid with IK and physics; our rigs have no foot IK in clips.
- Gwen Frey, The Flame in the Flood, GDC 2017 (not 2016): quadruped locomotion without transition clips; boar with rigid spine, wolf with procedural spine. [MEDIUM] — [GDC summary](https://gamedeveloper.com/art/video-animating-pups-boars-other-quadrupeds-in-i-the-flame-in-the-flood-i-). Flag: the earlier repo report dates this "GDC 2016" and the speaker as "Frey"; this search found 2017 and no Alex Frey. Maps: gait by speed, freeze at stop. Does not transfer: a procedural spine needs bones our theropod models do not have.
- Richard Oud, Horizon machines, GDC 2018: believable beasts built from real-animal reference (chickens, emus, kangaroos) per press; [MEDIUM] — [GamesRadar](https://www.gamesradar.com/horizon-zero-dawns-mechanical-animals-were-inspired-by-angry-chickens-and-emus-fighting-kangaroos). Maps: reference-first practice. Does not transfer: hundreds of skinned joints; our chains are 5-8 stiff cubes.
- Locomotion biomechanics (section 3) maps as relative facts only.

### Gaps
- Hytale, Monster Hunter, Jurassic World Evolution dev talks: not retrieved; no claim made.

## 8. Three-way audit of the project animation rules

Rules audited: `.claude/rules/animations.md`; the repo CLAUDE.md "Animations, art and GUI" lines; memory rules cited in the brief (clip-existence rule, "cuboid models only", "implement assets that exist", "say limits early", "agent playtest before human", "do not reopen approved looks"); and the survey/Beta report recommendations.

CONFIRMED
- "Never write code, tests, plan rules or questions for a clip that does not exist": consistent with the Bedrock model (a missing bone or animation is simply ignored, so a missing clip fails silently) and with the drink history where a missing/unchecked clip cost time. [MEDIUM]
- Cuboid-only models: consistent with the drink lessons (all seam problems came from cubes with mid-height pivots; rig edits are the lead's call). [HIGH, local]
- "Say limits early, stop after 2 trade-off rounds": the drink handoff reached the same conclusion at v19 and the cited LLM papers show accumulating error with iteration. [MEDIUM]
- "Do not reopen approved looks": consistent with Kubrick's note that review quality caps final quality; more iterations of the same reviewer do not help. [LOW]
- Survey rules A4 (no bezier; catmull on both ends; duplicate seam key): confirmed independently as loop-seam logic; Eyelib's 4-key description fits. [MEDIUM]

CONTRADICTED (or needing correction)
- Beta report attributes "Frey, quadruped GDC 2016" and "Oud: body follows head 6 frames later, tail 12 frames later". This session found the quadruped talk is Gwen Frey, GDC 2017, and could not verify 6/12 frames. Treat the numbers as unverified hypotheses, not rules. [MEDIUM]
- Anything that treats the headless "detachment" check as a seam/poke check: already corrected in the Beta report; the drink handoff shows seam and poke-through needed bespoke Blender scripts (`back_poke.py`, `crack_ids.py`). Note `qa_clip.py` itself missed neck1 poking through the back because the rest pose already sits 1.1 px above the chest top. Contradicts any rule saying a single poke/overlap check suffices. [HIGH, local]

MISSING from the project rules (proposed, each tied to evidence above)
1. No written rule that an agent clip starts from a frame-counted reference table (key pose times and angles) before keys exist. Source: LLM timing is coarse (whole/half seconds) per arXiv 2505.21531. [MEDIUM]
2. No default numeric suite on every agent clip: loop seam, key at t>=length, >180 deg Euler jumps, per-bone velocity and reversal count, chain phase offsets, rest-only channels, out-of-range values (section 4). The drink lesson: "every check that passed on single frames still missed the jerk". [HIGH local]
3. No "fresh reviewer sees contact sheet + reference only" step, and no limit on iterations. Kubrick used max 15; the drink took 20. Suggest cap 8 and then escalate to lead with limits stated. [LOW, my number]
4. No rule to prefer position keys over large rotations to hide seams (raptor drink approach) or to cap bends per joint by cube sizes (neck1-neck8 limits in the handoff). [HIGH local]
5. No rule that walk/run should be distance-driven or at least stride-checked against speed; vanilla uses a distance-driven cosine. Foot slide is a clip defect speed changes cannot fix (Beta report). [HIGH for vanilla fact]
6. No rule on loops: 0..length first=last, key times snapped to whole frames, no keys beyond length. [HIGH local: sentry defect, drink "snapped to whole frames"]
7. No statement of the realistic ceiling: agents produce checked, coarse, reference-based clips; polish of secondary motion and "feel" needs the lead's in-game review. This disagrees with any premise that agents can iterate to final quality unaided.

Disagreement with the lead's premise: partly. Agent authoring is viable for functional clips (drink, eat, idle variants), where the drink shows it can reach a user-approved result, but the evidence (50-75% placement accuracy, error accumulation, reviewer blindness to subtle 3D) says expect 8-20 rounds unless numeric checks replace human review of seams and jerks, and do not rely on image review alone.

## Not done / unresolved
- GeckoLib wiki easing types, transition-tick guidance, additive behaviour (404s).
- Mojang animator statements; vanilla pose counts and loop lengths.
- Mowzie's/Alex's/Naturalist/Ice and Fire animator commentary; Blockbench community mistake lists.
- Rosen, Frey, Oud talk contents beyond summaries; Hytale, Monster Hunter, JWE dev talks.
- Gait phase tables for ornithomimids, sauropods.
