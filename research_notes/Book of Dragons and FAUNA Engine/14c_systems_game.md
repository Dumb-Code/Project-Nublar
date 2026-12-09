# Gameplay systems from FAUNA Engine 1.3 and Book of Dragons 1.4.2

[Decisions](#decision-index) · [Improvements](#improvement-index) · [Uncovered systems](#uncovered-index) · [All 62 immediate ledger verdicts](#take-now-check)

## Part 1. Systems

Each ledger ID has one owner. A system owns its data variants, configuration, save fields and packets when they serve the same player action or implementation. The source references in each block identify the main rules. The [ledger](13c_ledger_game.md) gives evidence for every assigned ID.

“Already in the plan” means a rule in the canonical plan. The [decision paper](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20for%20the%20plan.md) and [designs D1–D13](../../reports/Book%20of%20Dragons%20and%20FAUNA%20Engine%20designs.md) carry additional approved work awaiting transcription. An explicit rejection counts as paper coverage. A related feature counts only if it carries some part of the mechanism. The cost lines estimate server work, client work and persistence risks at 100 animals.

Plan references use [feature specifications](../../docs/plan/feature-specs.md), [engineering backlog](../../docs/plan/engineering-backlog.md), [species data reference](../../docs/species-data-reference.md), [art list](../../docs/plan/art-list.md) and [milestone status](../../docs/project-plan.md). D1–D13 preceded by “design” refer to the research designs. Built status is limited to named classes located through the Nublar code graph. An accepted milestone or a design alone is insufficient.

<a id="s1"></a>

### S1. Anatomical appearance loci, masks and layer suppression

- **Rows:** 8–10, 598–620, 1984–2225, 2815–2819 (273).
- **What it is:** A species assigns mask and channel expression slots by body region and can suppress a layer entirely. Face and limb colours can share a locus without sharing the same mask. Mask count and channel count determine expression slots, with up to four colour channels per mask. The underscore template rows describe authoring examples and never create a live individual. [05 §2 Genome · SpeciesGeneticsConfig.java:109 · 05 §2 Genome · Locus.java:26 · 05 §2 Genome · fauna/genetics/whispering_death.json:disabled_layers]
- **In the paper today:** verdict row: “Can a survival player edit one animal's genes at a workstation?” (workstation access) · P16, design D13 (editable colour layers only).
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A FAUNA species file can give two marking masks one shared inherited colour, so face and limb markings stay matched across generations; Nublar's planned layers each inherit their own colour. Dropping a whole layer is equal: Whispering Death lists five disabled layers, and a Nublar species draws only the layers of its own set.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.2 (engineering-backlog 3903–3905, feature-specs 2467–2479): each species draws only the layers of its own set, fixed anatomy is never tinted, and a Triceratops shows one of four horn sets in one horn colour. This covers whole-layer suppression and horn choice only, not a colour shared between layers. (Take now row 10.)
  - **b. Decision** — Decided N68 (lead, 2026-12-09): Allowed in species data, never an exact match. Two marking layers may be linked so that their colours are related, but they never get the same colour: any two layers of an animal must stay clearly different. Set on none of the six species until an artist asks. Asked as: Should two marking layers of one species share one inherited colour? Today: each editable layer has its own tint and inherits on its own (F2.2 “Layers and colours”); the F1.5 primary and secondary colour mode is an edit tool only. Options: keep one colour per layer; let a species file name layer pairs that share one colour gene while each keeps its own mask. Recommendation: allow named shared pairs in species data, one colour gene per pair with separate masks, so one edit or one inheritance keeps face and limb markings matched; set none on the six species until an artist asks for a pair. Package: F2.2 appearance.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s2"></a>

### S2. Palette rarity pools and asset selection

- **Rows:** 1, 17–20, 1228–1342 (120).
- **What it is:** Biome pools choose a rarity tier, pick an asset within it and fall back when no eligible slot exists. Intentional duplicate entries can weight the outcome. A pool uses its first matching biome override, a facility unused by all ten shipped species. No shipped species uses the biome override. [05 §2 Genome · PalettePoolRegistry.java:57 · 05 §2 Genome · PalettePoolRegistry.java:97; SpeciesGeneticsConfigRegistry.java:6 · 05 §2 Genome · PalettePoolRegistry.java:97]
- **In the paper today:** P16, design D13 · verdict row: “Can one colour layer's draw follow another's?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A family and weighted pool can give fresh clones coherent colours while keeping each layer editable.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Already in the plan** — F1.5 (engineering-backlog 1629–1638): the hatch colour roll picks a palette by its own weight (default 10) from about 6 palettes per colour layer, then a hue, saturation and lightness inside its ranges; a morph replaces the roll. This covers weighted per-layer selection only.
  - **b. Improve** — At pack load, report a palette listed twice in one layer's list (FAUNA's implicit weighting) and a layer whose palette list is empty or weighs 0 in total; such a layer uses the species' plain layer colour, never a rarer palette (FAUNA falls upward to very rare first). Package: F1.5 gene editing. Cost at 100 animals: Pack reload only — zero work for 100 adults. (Take now row 18.)
- **Cost and risk:** One weighted draw per eligible pool at creation, zero rerolls for 100 adults. Clients receive the resolved appearance — duplicate asset entries can silently change odds.

<a id="s3"></a>

### S3. Correlation between layers

- **Rows:** 11–14, 1343–1370 (32).
- **What it is:** A linkage group rolls its anchor once — each following layer reuses it, draws a related palette, or rolls independently. The first expressed member of a linkage group anchors later colour choices. [05 §2 Genome · GeneticsSpawner.java:300; LinkRule.java:11; LinkRuleRegistry.java:7; PaletteTaxonomyRegistry.java:10 · 05 §2 Genome · GeneticsSpawner.java:300]
- **In the paper today:** P16, design D13 · verdict row: “Can one colour layer's draw follow another's?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A FAUNA species sorts its colour layers into linkage groups, each anchored by its first expressed member, and rolls same, related or free per layer by species weights (SAME 50, SIMILAR 35, NONE 15 on the Deadly Nadder body). P16/design D13 gives a lab clone one body anchor, one 0.5 chance and one ±30° band, and is not yet in the plan.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Already in the plan** — F2.2 keeps edited and inherited colours. P16/design D13 (lead, 2026-12-08) lets a new lab clone's unset layers draw from the body hue ± 30° at chance 0.5. This covers one body-anchored family on lab clones only.
  - **b. Decision** — Decided N69 (lead, 2026-12-09): Any number of families. A species file may sort its colour layers into families, each with its own lead layer and at least two layers. Only a new lab clone's unset layers follow a family; a species that names none behaves as P16 says. Asked as: Should a species have more than one colour family, each with its own anchor? Today: P16/design D13 links every unset layer of a lab clone to the body hue at chance 0.5 and ±30°. Options: keep one body family; allow up to two named groups per species (for example body and accent), each with its own anchor layer, chance and band; add FAUNA's three-way same, related and free weights per group. Recommendation: allow up to two named groups per species, each with its own anchor, chance and band from D13's keys, on lab clones only; an edited, inherited or saved colour never changes. Package: F2.2 appearance.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s4"></a>

### S4. Species presets and behavioural variants

- **Rows:** 21–25, 1113, 1149, 1745, 1801–1802 (10).
- **What it is:** A named variant can replace both the appearance and gameplay profile. An ordinary animal can separately roll the same rare coat. Preset scores 100/90/85 for CON/PRW/VIG quantize to ranks 1/2/2 and resolve to 40/47.8/47.8 in this species. [05 §2 Genome · VariantGameplay.java:23; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Genome · fauna/genetics/nightfury.json:color_loci.b.pool.entries.VERY_RARE · 05 §2 Genome · GeneticsPreset.java:28]
- **In the paper today:** verdict row: “Individuality. Can inherited, editable genes change temper or rank?”
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. Both keep a rare coat apart from temper: an ordinary Night Fury can roll the albino palette, and a Nublar morph is a tint only. BoD can also author a named variant that sets look and temperament together; Nublar has no such preset, and its named raptors are not in Beta.
- **Ruling in the way:** P25/design D5 limits unedited clone variation to ±5%. Keep the small clone spread, which preserves the usefulness of deliberately selecting and editing DNA.
- **Proposals:**
  - **a. Improve** — Check a preset at both gene-range endpoints and report the actual resulting value for each clamped or quantized input before publishing the profile. Package: F1.5 gene editing. Cost at 100 animals: Pack reload only, zero extra ticks or packets for 100 adults.
  - **b. Already in the plan** — F2.2, “Layers and colours,” defines albino/melanistic as tints, while F1.5 separately edits behaviour traits, so a rare coat alone grants no aggression. BoD's ordinary animals have the same split. (Take now row 22.)
  - **c. Decision** — Decided N72 (lead, 2026-12-09): Yes. A species file may define named variants: one skin set plus any of the seven behaviour genes (aggression, intelligence, herd or pack size, tamability, nocturnal, stress tolerance, agility), with no limit on how many one variant sets. Chosen only in the Sequencer at 100 % DNA, never rolled. (The question offered at most four traits; the lead took all seven.) Asked as: Should a species file define named variants that set both a look and a temperament? Today: the named raptors Blue, Charlie, Delta and Echo are not in Beta (feature-specs 2471–2475), and a donor mob variant changes colour only (feature-specs 689). Options: no named variants; named variants of look only; named variants of look plus behaviour traits. Recommendation: allow a named variant made of one skin set plus at most the four F1.5 behaviour traits, chosen only at the Sequencer at 100 % DNA and never rolled on an ordinary clone. Package: F1.5 gene editing.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s5"></a>

### S5. Parental crossover and missing-locus fallback

- **Rows:** 26–28, 33, 1775, 3090 (6).
- **What it is:** The engine can take a maternal and paternal allele and honour a locked locus. When either parent lacks the allele pair, the child gets the locus default on both alleles, so the other parent's allele is lost [GeneticsCrossover.java:68-72]. The BoD offspring factory returns no baby, so its crossover path is dead [DragonBase.java:307-309]. Dead in BoD, crossover independently draws one allele per pair from each parent. [05 §2 Genome · GeneticsCrossover.java:31 · 05 §2 Genome · GeneticsCrossover.java:40 · 05 §2 Genome · DragonBase.java:307]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” · verdict row: “Can a survival player edit one animal's genes at a workstation?”
- **What Nublar has for the same job:** Built Dinosaur.spawnChildFromBreeding spawns a live baby that copies the mother's DinoData (Dinosaur.java:1712-1733); getBreedOffspring only creates the entity. Planned F2.5 adds two-parent nests, with a midpoint and spread for numerical traits and a one-parent choice for categorical traits.
- **Verdict on merit:** Nublar better. Working lab and nest inheritance make selective breeding possible in survival.
- **Ruling in the way:** none. The implementation detail can be settled in F2.5 breeding within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — If one parent lacks a previously introduced optional locus, use the species default only for that parent's half and keep the other parent's allele, once, when writing the offspring genome. This keeps more of the pedigree than FAUNA, which resets both alleles to the default. Package: F2.5 breeding. Cost at 100 animals: At most one lookup per missing locus at conception among 100 adults — store only the offspring result.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s6"></a>

### S6. Eggs, juveniles and maturity

- **Rows:** 34, 236, 1776, 3106 (4).
- **What it is:** The final build treats its animals as adults — roost residence has no egg, nest-clutch or juvenile transition. Older egg text survives without a route to a hatchling. BoD 1.4.1 (7 November 2026): juvenile stages were removed. [05 §2 Genome · FaunaBase.java:4640 · 05 §2 Roosts, 06 §§2,4 · DragonBase.java:307 · 06 §9 history · FaunaBase.java:4640; 06 §9]
- **In the paper today:** verdict row: “Growth. Do animals grow up?” · verdict row: “Nesting. Do animals build nests and lay eggs?”
- **What Nublar has for the same job:** Built Dinosaur.spawnChildFromBreeding spawns the bred young, sets it as a baby and places it (Dinosaur.java:1712-1733); getBreedOffspring only creates the entity. The current incubated egg yields an adult (paper verdict rows Growth/Nesting). Planned: F2.1 species `growth_days` (species-data-reference 38), F1.9 lab hatch of a baby (engineering-backlog 2505–2528), F2.5 breeding and guarded nests.
- **Verdict on merit:** Nublar better. Raising a hatchling makes guarding a nest and building a paddock meaningful.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F1.9 hatches a baby from a lab egg, F2.1 grows it over the species `growth_days`, and F2.5 supplies breeding and guarded nests — the studied build cannot produce those offspring.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s7"></a>

### S7. Stable animal genome and appearance storage

- **Rows:** 35–37, 862–863, 871, 881, 1764, 1834, 2795–2804, 3235–3237 (22).
- **What it is:** The saved record distinguishes allele pairs, the expression layout and the individual draws that selected a visible mask or colour. Packing an expression into four bits makes a large layout vulnerable to index aliasing. An appearance draw packs locus, four-bit expression index, side, dormancy and a 32-bit asset hash into eight bytes. [05 §2 Genome · PaletteDraws.java:171 · 05 §2 Genome · GenotypeRelayout.java:3 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · PaletteDraws.java:171; PaletteDraws.java:271]
- **In the paper today:** I8, P16, design D13.
- **What Nublar has for the same job:** Planned F1.5 and F2.2 (feature-specs, “Layers and colours”). The Sequencer edits traits and layer colours, and breeding passes parental looks to young.
- **Verdict on merit:** Theirs better. FAUNA saves each resolved mask and asset draw beside the alleles and relayouts old genomes, so a living animal keeps its look through a pack update; Nublar plans to save accepted edits in the genome (engineering-backlog 1557) but names no layout version or conversion for saved colours. Their draw key is a 32-bit hash with a 4-bit index, which can collide or alias.
- **Ruling in the way:** none. The implementation detail can be settled in F2.2 appearance within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Version the colour-layer map and key each saved colour and skin draw by a stable layer and asset id, never a hash or a slot index. Add reload fixtures: an old save loads after a layer is added, removed or reordered and shows the same colours. Package: F2.2 appearance. Cost at 100 animals: One pass per affected genome on upgrade — zero steady-state work for 100 animals.
  - **b. Improve** — Build a generation trace only when diagnostics are enabled — at the normal setting allocate zero trace records per hatch. Package: F1.9 hatching. Cost at 100 animals: 100 hatches allocate zero traces — existing adults are untouched.
  - **c. Already in the plan** — F1.5, engineering-backlog 1557, requires validated edits to be saved in the genome — F2.2 shows that individual's genome. This covers saved edits only. I8 separately extends this to changes of data and art. (Take now row 862.)
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s8"></a>

### S8. Individual skin composition and cache

- **Rows:** 38–39, 1163, 1759, 1815, 1960, 3107 (7).
- **What it is:** The client bakes a skin for an expressed genome, reuses it and invalidates the relevant cache on a resource reload. The skin cache aims for 64 and keeps entries still in use. [05 §2 Genome · GeneticsTextureCompositor.java:68 · 05 §2 Genome · GeneticsTextureCache.java:26; CacheEviction.java:9]
- **In the paper today:** verdict row: “Do creatures draw with no own shader?”
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins, one texture per genome (engineering-backlog 3919–3923), with a bounded cache (C3) and ordinary rendering without own shaders (D69/D355). The bake and the 100-skin result are planned and unverified.
- **Verdict on merit:** Theirs better. FAUNA ships a working per-genome skin bake with a 64-entry cache that keeps in-use entries and has a fallback texture; Nublar's bake and its 100-skin check (C3) are planned and not yet run, so no performance edge can be claimed before both are measured on one workload.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Already in the plan** — F2.2 (engineering-backlog 3919–3923) and D69 plan a CPU layer bake into one texture per genome; C3 adds the particular 100-distinct-skin stress case. Planned and unverified.
  - **b. Improve** — Run C3 as a measured test on one 100-skin paddock: skins resident in the cache, what an animal shows while its bake is pending or evicted, and frame time; keep the bakes of animals in view from eviction. Package: F2.2 appearance. Cost at 100 animals: One test scene; at runtime one in-use flag per cached skin.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

<a id="s9"></a>

### S9. Combat aptitudes and conversion to physical stats

- **Rows:** 40–42, 44–45, 76–91, 621–630, 1432–1441, 1768–1770, 1959, 2775–2794, 3089 (66).
- **What it is:** Six paired aptitude ranks resolve into bounded species values. Curves translate them into health, protection, speeds, damage, stamina and regeneration — recalculation preserves the current health fraction. Aptitude is round(100 × (10 − mean rank)/9), using rank 5 when a rank is missing. [05 §2 Stat sheet · FaunaStatResolver.java:27 · 05 §2 Stat sheet · FaunaStatSheet.java:81 · 05 §2 Stat sheet · StatsComponent.java:49]
- **In the paper today:** verdict row: “Stats. Does species data set an animal's combat stats?”
- **What Nublar has for the same job:** Built SpeciesData (species-data-reference, stats) supplies maximum health and damage. Planned F1.5 bounds edits by DNA and species — P25/design D5 adds ±5% for unedited clones.
- **Verdict on merit:** Nublar better. Readable species baselines and small editable variation make lab outcomes easier to predict.
- **Ruling in the way:** P25/design D5 limits unedited clone variation to ±5%. Keep the small clone spread, which preserves the usefulness of deliberately selecting and editing DNA.
- **Proposals:**
  - **a. Improve** — When an accepted data change alters maximum health, keep the missing health: new current health = new maximum − old missing health, clamped to 1 to the new maximum, and a dead animal stays dead (paper 3.2, set without a question: a reload never changes a wounded animal's missing health). Package: M0.B00 species data. Cost at 100 animals: At most 100 recalculations on reload — no new ticking or packets beyond changed health.
  - **b. Already in the plan** — F1.5, feature-specs 685–687, limits edits to ±10 % of the species base at 70 % DNA up to ±30 % at 100 %; P25 adds a distinct ±5 % clone start range. This covers the species baseline and edit limits only. (Take now row 42.)
  - **c. Not for Nublar** — A rank-to-aptitude layer that interpolates each raw score between species floor and ceiling and then applies impairment (FaunaStatSheet.java:81-93). Nublar sets a stat directly as the species base moved by the gene share the Sequencer slider shows (feature-specs 684–687), so a player reads the stat change straight off the edit; an extra rank curve would hide what the edit did.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s10"></a>

### S10. Weight classes and body mass

- **Rows:** 46–47, 92–95, 345–346, 364, 3278–3345 (77).
- **What it is:** Five reference classes set starting masses — FAUNA scales an individual by size, while other entities use explicit species or tag records before a bounding-box fallback. Five weight classes assign masses of 10, 60, 900, 2400 and 8000. [05 §2 Stat sheet · fauna/physics.json:weight_classes · 05 §§1–2 Grip, 06 §5 · GripRules.java:47 · 05 §§1–2 Grip, 06 §5 · GripRules.java:63, fauna/grip.json:default_density]
- **In the paper today:** L3 (prey mass limit only) · N13 (adult mass scaled with growth; knockback now, carrying later).
- **What Nublar has for the same job:** Nothing in the species-data-reference defines body mass. Planned F2.1 has scaled body size — later L3/D532 mentions maximum prey mass without a species mass scale.
- **Verdict on merit:** Theirs better. FAUNA ships five weight classes (10, 60, 900, 2,400 and 8,000) and mass lookups for other entities, so knockback and carrying read one shared scale; Nublar's N13 approves a growth-scaled adult mass but sets no values or growth curve yet.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. N13 brings mass forward for F2.1 knockback; keep the carry use in D532 and specify it before the first playable grab, since scale differences are central to the outcome.
- **Proposals:**
  - **a. Decision** — Decided N13 (lead, 2026-12-08): each species has an adult mass scaled with growth; a hit moves a light animal more than a heavy one now, and carrying capacity and load slowing use it later. Question: should predators and prey have comparable body masses before an animal can carry another? Today: D532/L3 names a mass cutoff but gives no common mass calculation. Options: Use species-pair lists, five fixed masses, or per-species adult mass scaled by the cube of relative size. Recommendation: Use species adult mass and cubic growth scaling on grip attempts so a juvenile and adult can differ without two prey lists. Package: F2.1 species core (knockback), D532 prey handling (carrying).
  - **b. Later** — D532 prey handling. Compare the five reference masses (10, 60, 900, 2,400 and 8,000) against adult and juvenile envelopes before choosing any species mass.
  - **c. Improve** — Write N13 into F2.1: an adult mass per species (or through its N30 weight class), an individual's mass = adult mass × (current height ÷ adult height)³, and knockback taken scaled down as mass rises, with start values set in the task plan and tuned in playtest. Package: F2.1 species core. Cost at 100 animals: One stored value per species and one recalculation per growth step — zero per-tick work.
- **Cost and risk:** Five class records or one shared lookup per species — at 100 animals evaluate only on growth or pickup. A client may display the result, but the server owns mass and eligibility.

<a id="s11"></a>

### S11. Carrying capacity from mass and body plan

- **Rows:** 48–49, 99 (3).
- **What it is:** Carrying capacity is a comparison of payload mass with the carrier's own mass times the lift of its weight class: FEATHER and LIGHT 0, MEDIUM 1.2, HEAVY and TITANIC 1, so two animals of one class and mass get the same lift [fauna/physics.json:213-217; GripRules.java:83]. Passing the jaw-width test alone does not make a load flyable. Flight carrying capacity is mass times lift, giving 1080 for medium and 2400 for heavy carriers. [05 §2 Stat sheet · fauna/physics.json:weight_classes · 05 §2 Stat sheet · GripComponent.java:411, GripRules.java:83]
- **In the paper today:** L3 (mass cutoff only) · N13 (growth-scaled mass for carrying later).
- **What Nublar has for the same job:** L3/D532 is a later candidate with a prey-mass cutoff. There is no specified capacity formula or body-plan lift multiplier.
- **Verdict on merit:** Theirs better. FAUNA sets a concrete payload cap — carrier mass times its weight class's lift — so the two lightest classes carry nothing and a medium carrier of 900 lifts 1,080; Nublar's L3 names a mass cutoff with no formula.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep the D532 deferral and decide the lift calculation when the lead selects a real carrier.
- **Proposals:**
  - **a. Decision** — Decided N13 (lead, 2026-12-08): Yes, with knockback now. Each species has an adult mass, scaled with growth. A hit moves a light animal more than a heavy one. Carrying capacity and load slowing use it later. Asked as: Should carrying capacity multiply the carrier's mass by a lift factor? Today: N13 (lead, 2026-12-08) makes growth-scaled mass the later input for carrying; L3 names a maximum mass without a lift factor. Options: mass alone; mass times a lift per weight class (FAUNA); mass times a lift per species body plan. Recommendation: mass times a lift per species for active aerial carriers only, and mass alone for a ground jaw hold, since wing loading should limit flight separately from a ground jaw hold. Package: D532 with R02e Pteranodon.
- **Cost and risk:** Five class records or one shared lookup per species — at 100 animals evaluate only on growth or pickup. A client may display the result, but the server owns mass and eligibility.

<a id="s12"></a>

### S12. Handling a moving load

- **Rows:** 50–58, 100, 362, 1848 (12).
- **What it is:** Payload divided by capacity feeds speed, turn authority, inertia, gravity, climb, dive and stall calculations. The source leaves ground speed unchanged. Loaded air and water speeds multiply by (1 + load) raised to minus nonnegative drag. [05 §2 Stat sheet · GripComponent.java:459 · 05 §2 Stat sheet · FaunaStatSheet.java:182]
- **In the paper today:** N13 (carrying capacity and load slowing use growth-scaled mass later).
- **What Nublar has for the same job:** Later L3/D532 has an admission limit for carrying. There is no rule changing the carrier’s speed, climb, inertia or stall speed once loaded.
- **Verdict on merit:** Theirs better. A clearly slowing carrier gives the player a way to judge which prey it can transport safely.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep the D532 deferral and assess loaded movement separately from permission to grab.
- **Proposals:**
  - **a. Decision** — Decided N13 (lead, 2026-12-08): carrying capacity and load slowing use the growth-scaled mass later. Still open for D532: the slowing curve and the gaits it touches. Today: L3 has a pickup cutoff and no loaded movement rule. Options: Keep unloaded movement, scale air and water speed only, or scale every gait and stall. Recommendation: Scale air and water speed by (1 + prey mass/capacity) to the power of minus drag, keep FAUNA's speed, climb, inertia and stall responses as calibration alternatives, and retain ground movement until ground drag is studied. Package: D532 prey handling.
- **Cost and risk:** At most 50 disjoint carrier/victim pairs among 100 animals. Recalculate the load ratio when mass or attachment changes — apply cached multipliers to normal motion and reject client-reported weights.

<a id="s13"></a>

### S13. Species and individual letter grades

- **Rows:** 59–61 (3).
- **What it is:** The guide assigns the species a letter from its expected midrange and assigns an individual a letter from its current effective scores. Letter thresholds are S at 75, A at 60, B at 45, C at 30 and D below. [05 §2 Stat sheet · DragonStatGrader.java:11 · 05 §2 Stat sheet · DragonPageSpread.java:523]
- **In the paper today:** verdict row: “Can a survival player edit one animal's genes at a workstation?” (species grade) · verdict row: “Stats. Does species data set an animal's combat stats?”
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Gap (Nublar has nothing for it). BoD shows a species grade from its expected midrange beside an individual's grade from its current condition-adjusted scores, so a keeper can tell a weak pedigree from a strong animal that is hurt; no Nublar screen shows a species baseline beside an animal's current condition.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Already in the plan** — F1.5 exposes the edited gene values at the Sequencer. This covers editable trait values only; B1/design D9 carries the later observational account.
  - **b. Later** — Tablet (B1, B2). Show an animal's species baseline beside its current condition-adjusted values (wound, hunger, stress), so a keeper can tell poor genes from a passing injury.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s14"></a>

### S14. Healing paid for from food

- **Rows:** 62–65 (4).
- **What it is:** Natural recovery adds exhaustion and food can go to recovery before it supplies ordinary nutrition, linking treatment to the feeding economy. Natural healing every 40 ticks scales with clamp((food−10)/90,0,1) and doubles in sleep. [05 §2 Stat sheet · FaunaNeedsSystem.java:167 · 05 §2 Stat sheet · FaunaNeedsSystem.java:111; Vitals.java:5]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Built: a hurt tame dinosaur fed a diet item heals by the item's nutrition and uses the item (Dinosaur.java:1878-1884). Planned: species `health_regen_ticks_per_half_heart` (species-data-reference 23; F2.1, F2.4), 25 % faster when content and half rate when distressed (feature-specs 2129–2133); F2.4 and F3.3 hunger and feeders, with DinosaurFeederBlockEntity as the built feeder foundation. Natural regen costs no food.
- **Verdict on merit:** Theirs better. FAUNA's natural healing spends 6 exhaustion per health point, so a recovering animal draws on its food and eats sooner; Nublar's healing — direct on a hand feed, or a free species regen rate — takes nothing from the hunger bar.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Decision** — Decided N43 (lead, 2026-12-09): Stops while starving. No natural healing while hunger is urgent (below 25 %). Healing does not cost hunger. Asked as: Should natural healing cost hunger? Today: the planned species regen is free and moved only by contentment; the built hand feed heals a tame by the item's nutrition. Options: free regen; regen draws a set hunger cost per heart; regen also stops while hunger is urgent. Recommendation: natural regen draws a set amount of hunger per heart healed (start value tuned in playtest) and stops while hunger is urgent, so a wounded animal visibly eats more; the hand-feed heal stays as it is, since it already spends the food item. Package: F2.4 needs.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

<a id="s15"></a>

### S15. Appetite, nutrition and exhaustion

- **Rows:** 66–69, 116, 859, 1479, 1771, 1814, 1932 (10).
- **What it is:** A fullness state, saturation, metabolism and exhaustion govern appetite and prey food yield — timers and the species diet control when the animal seeks another meal. Hunger starts at 70/100 and switches hunting on at 60 or below until full. [05 §2 Stat sheet · FaunaNeedsSystem.java:60 · 05 §2 Stat sheet · FaunaNeedsSystem.java:92 · 05 §2 Taming, 06 §§2,5 · FaunaBase.java:2469]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Built DinoNeedsUtils reads species needs, and DinosaurFeederBlockEntity is the feeder foundation. Planned F2.4/F3.3 adds the hunger, thirst, food selection and service rules for a paddock.
- **Verdict on merit:** Theirs better. A FAUNA meal fills a saturation buffer that exertion spends first (each 4 exhaustion takes one point) before hunger falls, so a fed animal can run and fight for a while without getting hungry again; Nublar's planned hunger, thirst and five food tiers have no buffer between a meal and exertion.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.4, feature-specs 2890–2939, accounts for hunger and thirst — F3.3 gives diet-specific feeders. This covers diet, hunger, thirst and feeders only.
  - **b. Decision** — Decided N44 (lead, 2026-12-09): Yes. A meal fills a hidden reserve equal to the food's tier value; sprinting and fighting spend it before hunger drops. No new bar. Asked as: Should a meal fill a short reserve that running and fighting use before hunger drops? Today: F2.4 hunger, thirst and five food tiers (feature-specs 2903–2920), with no buffer between a meal and exertion. Options: no reserve; a reserve per meal that exertion spends first. Recommendation: a meal adds a hidden reserve equal to its food tier value, spent first by sprinting and fighting and then by hunger, with no new bar on screen. Package: F2.4 needs.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

<a id="s16"></a>

### S16. Stamina, fatigue and action spending

- **Rows:** 70–74, 860, 1478, 1839–1840 (9).
- **What it is:** Continuous exertion, a discrete action and awake fatigue draw on the same reserve. Recovery starts after a delay and clients see quantized values. A discrete action spend pauses recovery 40 ticks, even when it empties the bar; only continuous drain that reaches zero pauses it 200 ticks [FaunaStaminaSystem.java:73-74, 89-90]. [05 §2 Stat sheet · FaunaStaminaSystem.java:38 · 05 §2 Stat sheet · FaunaStaminaSystem.java:81 · 05 §2 Stat sheet · FaunaStaminaSystem.java:125]
- **In the paper today:** verdict row: “Needs. Do needs include thirst and a stress meter?”
- **What Nublar has for the same job:** Built DinoNeedsUtils reads the nonnegative species energy maximum (species-data-reference line 27). F2.4 plans exertion and recharge by activity — the 40/200-tick recovery pause is not specified. F2.6 ends a chase at zero stamina and needs stamina above 0.33 plus a hunt cooldown before the next hunt (engineering-backlog 4701–4704).
- **Verdict on merit:** Theirs better. A single authoritative reserve prevents an empty animal from immediately repeating an expensive move.
- **Ruling in the way:** none. Keep this with F2.4 needs so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.4 needs. Compare a 40-tick pause after a discrete action and a 200-tick pause after continuous drain reaches zero against the species' energy curve and the 0.33 hunt threshold before authoring action costs.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

<a id="s17"></a>

### S17. Host physics sheet and safe reload

- **Rows:** 75, 1108, 1154 (3).
- **What it is:** A single host sheet defines movement, weight classes, body plans and stat curves. Species select profiles, and the loader retains the last valid physics table on malformed input; with no earlier good sheet, a malformed first load fails [PhysicsSheetLoader.java:58-64]. One host-wide physics sheet supplies shared movement coefficients, weight classes, body plans and aptitude curves, which individual species select by name. [05 §2 Stat sheet, pack authoring and shipped physics · PhysicsSheetLoader.java:41; PhysicsSheet.java:38; fauna/physics.json:weight_classes; fauna/physics.json:body_plans · 05 §2 Pack authoring, 06 §8 · PhysicsSheetLoader.java:65; SpecReader.java:9]
- **In the paper today:** N30 (shared weight-class file with per-species overrides).
- **What Nublar has for the same job:** Built SpeciesData and SpeciesReloadListener validate per-species values (M0.B00) and fall back to the mod's built-in file for a broken species file (SpeciesReloadListener.java:46-59). There is no host-wide movement sheet with last-good atomic reload.
- **Verdict on merit:** Theirs better. Testing shared movement coefficients once can keep ten species from acquiring incompatible movement rules.
- **Ruling in the way:** none. The implementation detail can be settled in M0.B00 species data within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — On reload, parse the whole N30 weight-class file before replacing the last valid one, and keep that one on a malformed field; on a first load with no valid file, use the mod's built-in class file, as species files do. Package: M0.B00 species data (N30). Cost at 100 animals: One extra temporary table on pack reload and no extra animal ticks.
  - **b. Already in the plan** — N30 (lead, 2026-12-08): a shared file defines weight classes (inertia, mass, waterline and the like), and a species names its class and may override single values. This covers class values only, not every movement coefficient.
- **Cost and risk:** One validated table per loaded host, with one temporary table during reload. All 100 animals read shared values — no per-animal copies or mandatory save migration.

<a id="s18"></a>

### S18. Wild requests and readable prompts

- **Rows:** 102–105, 126–128, 745–746, 1407–1408, 1411, 1413, 1416, 1419, 1421, 1424, 1427, 1430, 1476, 3091–3093, 3243 (24).
- **What it is:** A calm wild animal offers a species-appropriate request to a particular person, waits for a response and expires it — unrequested actions pay less. An unanswered request expires after 1200 ticks. [05 §2 Taming, 06 §§2,5 · Courtship.java:378; DragonChecks.java:8; 06 §9 BoD 1.4.1, 2026-11-07 · 05 §2 Taming, 06 §§2,5 · Courtship.java:403]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels · P13, design D6 · verdict row: “Taming. Does winning trust go through stages with species requests?” · verdict row: “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Gap (Nublar has nothing for it). A calm wild BoD animal asks one keeper for a species-fitting act and drops the request after 1,200 ticks, so the keeper knows what to do next; Nublar's trust routes and D6's reason line explain a refused or stalled action, but no animal asks for anything.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Already in the plan** — F2.6, feature-specs 3167–3193, uses calm proximity and hungry hand-feeding. P13/design D6 carries the separate one-line reason for a refused feed or stalled trust. This covers the ordinary trust routes only.
  - **b. Decision** — Decided N49 (lead, 2026-12-09): Yes, once per return. When a trusted keeper comes back within 16 blocks, an animal with an urgent need faces them once, calls, and shows its reason line until the need is met or 1,200 ticks pass. No extra trust. Asked as: Should a hungry, calm animal ask a nearby keeper it knows for food? Today: trust comes from proximity and hand feeds (D286); N2 makes a hungry animal look at and approach food a player holds; the request ladder is not taken (paper 3.6). Options: no request; one food request with no ladder; several request types. Recommendation: one request only — a hungry, calm animal that knows the keeper faces them and shows a D6 reason line such as "Hungry: wants food from you" until fed or 1,200 ticks pass, with no trust beyond the normal hand feed. Package: F2.6 taming.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s19"></a>

### S19. Quiet approach, company and care credit

- **Rows:** 106, 109–111, 129–133, 1475, 3094–3096 (13).
- **What it is:** Approaching quietly, staying, and walking together can pay familiarity. Saturation, temperament, harm and visible weapons change whether that time counts. Repetition saturates at .8, clears below .35 and decays with a 1200-tick half-life. [05 §2 Taming, 06 §§2,5 · CourtshipTuning.java:17 · 05 §2 Taming, 06 §§2,5 · Courtship.java:718]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels · verdict row: “Taming. Does winning trust go through stages with species requests?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Theirs better. BoD counts company only while the keeper stays quiet — no harm, no visible weapon — and the payout saturates and fades with a 1,200-tick half-life; Nublar's +1 trust per minute within 16 blocks ignores what the keeper does there. P1a and N24 add a trust loss and a 100-tick lock after a hit, not a rule for conduct while nearby.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Already in the plan** — F2.6, feature-specs 3188–3193, gives +1 trust per minute within 16 blocks for a calm animal. This covers timed proximity only.
  - **b. Decision** — Decided N50 (lead, 2026-12-09): Keep. Every minute near a calm animal counts for trust, whatever the keeper does. Asked as: Should proximity trust count only while the keeper behaves quietly near the animal? Today: +1 trust per minute within 16 blocks of a calm animal (D286); P1a costs 20 trust for a hit and N24 locks care trust for 100 ticks after it; P1 keeps fear from slowing trust. Options: count all time within 16 blocks; skip a minute in which the keeper sprinted nearby or held a weapon. Recommendation: a minute counts only if the keeper did not sprint within 16 blocks and held no weapon in the main hand during it; P1's rule that fear does not slow trust stays. Package: F2.6 taming.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s20"></a>

### S20. Hoard gifts and giver credit

- **Rows:** 112, 1377, 1387, 1391, 1395, 1402, 1406, 1449 (8).
- **What it is:** A pack can assign a species a hoard item and credit the giver according to the gift payoff. What counts as treasure varies between species. Gifting improves liking using like 0.16. [05 §2 Taming, 06 §§2,5 · Courtship.java:464 · 05 §2 Species phenotype, 06 §3 · fauna/species/nightfury.json:identity.hoard_item · 05 §2 Mind, acts · fauna/mind.json:acts.gift]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels (gift as a request).
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Regular care is a better park trust signal than accumulating minerals an animal wants to hoard.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Leave hoarded minerals out of taming. An easy-to-mine favourite would replace ordinary enclosure care with bulk ore delivery.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s21"></a>

### S21. Hand feeding, favourites, treats and dropped food

- **Rows:** 108, 117–125, 861, 1371–1376, 1378–1386, 1388–1390, 1392–1394, 1396–1401, 1403–1405, 1447, 1878, 3097, 3245 (45).
- **What it is:** Animals distinguish disliked, staple, favourite and treat items, and recognize a thrower with reduced credit — a successful offer and actual nutrition are separate checks. A favourite gives 1.5 times the care reward. [05 §2 Taming, 06 §§2,5 · DragonBase.java:339, DragonBase.java:433; RefusalTelegraph.java:9 · 05 §2 Taming, 06 §§2,5 · CourtshipTuning.java:38]
- **In the paper today:** P6, P13, design D6 · 3.2 technical rule (food trust only for positive nutrition) · verdict row: “Taming. Does winning trust go through stages with species requests?”
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Theirs better. BoD also credits a keeper whose thrown food the animal eats, at reduced credit, so a nervous animal can be fed from outside its space; Nublar's P6 favourite (15) and treat (20) rewards are paid by hand only, and dropped food earns nothing.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Improve** — Pay food trust only for an item with positive nutrition for that species, so an inert pack item cannot farm trust (paper 3.2, set without a question). Package: F2.6 taming. Cost at 100 animals: One nutrition lookup per accepted feed — zero idle work.
  - **b. Decision** — Decided N48 (lead, 2026-12-09): Half the hand value. The player who threw or dropped food gets 5 trust (favourite 7.5, treat 10) when the animal eats it, under the same wait and hunger gate. Asked as: Should food a keeper drops or throws earn trust when the animal eats it? Today: P6/design D6 pays a favourite 15 and a treat 20 by hand only; F2.6 gives +10 for a hand feed once per 2 minutes while hunger is 75 % or lower; dropped food earns nothing. Options: no trust for dropped food; reduced trust for the player who dropped it; full trust. Recommendation: the player who dropped the item gets half the hand-feed trust (5) when the animal eats it within 200 ticks, under the same 2-minute cooldown and hunger gate, so a keeper can start with a nervous animal from a distance. Package: F2.6 taming.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s22"></a>

### S22. Fear of confinement

- **Rows:** 134 (1).
- **What it is:** Confinement can prevent a wild animal from accepting care even if the keeper offers a preferred interaction. Confining a wild animal can suppress care credit. The test applies only to an unowned animal that is actually trapped, and the player is told it is trapped [Knowledge.java:173, 1231-1232, 253-255]. [05 §2 Taming, 06 §§2,5 · Courtship.java:658; 06 §9 BoD 1.4.1, 2026-11-07]
- **In the paper today:** 3.5 Confinement fear and breaking out of a pen · N11 (cornered animal in a closed pen).
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars. Crowding causes no stress (feature-specs 3031). N11 (lead, 2026-12-08): a cornered animal in a closed pen first runs to the farthest point it can reach before a failed escape counts. Nothing tests whether one animal has room.
- **Verdict on merit:** Gap (Nublar has nothing for it). FAUNA checks whether an unowned animal is actually trapped, then withholds care credit and tells the player; a powered paddock holding a large herd says nothing about whether one animal in it has room.
- **Ruling in the way:** D536 keeps fence behaviour under the park containment rules. Keep the containment rule, since a keeper should be able to predict whether an occupied paddock is secure.
- **Proposals:**
  - **a. Not for Nublar** — Withholding all care credit while an unowned animal is shut in would block taming inside the paddock where every Nublar clone hatches and lives; trust accrual stays as P1 and D286 set it.
  - **b. Already in the plan** — N11 (lead, 2026-12-08): a cornered animal in a closed pen first runs to the farthest point it can reach; only then does a failed escape count. This covers escape behaviour inside a closed pen only.
  - **c. Decision** — Decided N46 (lead, 2026-12-09): Show it and add stress. Below a species minimum of reachable area the hover box says "Needs more room" and the animal gains one stress step per in-game day. No blame on players, no fence breaking. Asked as: Should an animal shut in a space too small for it show that it is trapped, with no trust penalty? Today: crowding causes no stress (feature-specs 3031) and D536 fences must hold; nothing tests the room one animal has. Options: no sign; a D6 reason line; a stress rise. Recommendation: a D6 reason line such as "Trapped: needs more room" when the animal's reachable area, checked at most once per in-game minute, is below a species minimum; no stress and no trust change. Package: F2.6 handling.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s23"></a>

### S23. Invitation tag and exchanging the chase

- **Rows:** 135–137, 1460, 1463 (5).
- **What it is:** An invitation turns following into a timed chase between one keeper and one animal, with catches and a defined end. Follow becomes a tag invitation with a retreat about 3.75 times reach and two 20-tick pauses. [05 §2 Taming, 06 §§2,5 · Play.java:145 · 05 §2 Taming, 06 §§2,5 · Courtship.java:728]
- **In the paper today:** I7 · verdict row: “Does the young animals' tag game say when roles swap and when the next catch counts?”
- **What Nublar has for the same job:** Planned F2.5: two content young of one species chase each other in idle time with no damage (feature-specs 1693, D107), and I7 swaps chaser and chased. Nothing lets a keeper join the game.
- **Verdict on merit:** Gap (Nublar has nothing for it). BoD invites one keeper into a timed tag game with catches and a set end; Nublar's planned chase and I7's role swap are between two young animals only.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D107/F2.5 already includes juvenile chase play, and I7 supplies the role swap and catch interval. This covers animal–animal play only.
  - **b. Decision** — Decided N57 (lead, 2026-12-09): Yes, as a trial. A tame juvenile invites its owner to the chase game once per in-game day; 2 to 4 catches or 240 ticks; no trust. Asked as: Should a tame juvenile invite its keeper to tag? Today: the D107 chase is between two content young; a keeper cannot join. Options: no keeper tag; a tame juvenile invites its owner. Recommendation: trial for tame juveniles only — at most one invitation per in-game day, using the existing chase movement and no new clip; a touch by the keeper counts a catch, and the game ends after 2 to 4 catches or 240 ticks with no catch, with no trust payout. Package: F2.5 social play.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s24"></a>

### S24. Friendly sparring with a keeper

- **Rows:** 138–141, 276, 1461 (6).
- **What it is:** A crouch signal starts a friendly duel — spacing, counted hits and a separate friendly damage path distinguish it from a real attack. Three crouches in 30 ticks accept an existing invitation. [05 §2 Taming, 06 §§2,5 · PlayBow.java:20 · 05 §2 Taming, 06 §§2,5 · Knowledge.java:908, Courtship.java:728]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** D163/F2.6 covers calm taming, and P1a/design D1 deducts 20 trust for a hit by the keeper. F2.5 plans a no-damage rank contest between herd members (feature-specs 1637). Nothing defines an agreed friendly bout between a keeper and an animal or exempts a keeper's sparring blow.
- **Verdict on merit:** Gap (Nublar has nothing for it). Nublar's planned rank contest already does no damage between herd members, but nothing lets a keeper and a tame agree on a friendly bout; BoD starts one with a crouch signal and keeps its blows off the harm route.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — A keeper hitting a dinosaur must always read as harm (P1a: −20 trust; N24: a 100-tick trust lock). A hidden three-crouch signal that makes blows friendly is hard for a visitor to discover and would let a player hit animals without that cost.
  - **b. Already in the plan** — F2.5 rank contest (feature-specs 1637): a no-damage display between herd members when one passes the leader in dominance. This covers animal–animal contests only.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s25"></a>

### S25. Held touch, brushing and gesture feedback

- **Rows:** 107, 142–146, 831–832, 837, 1185, 1409, 1412, 1414, 1418, 1422, 1426, 1428, 1464, 1877, 1944, 3199–3206, 3250 (29).
- **What it is:** A raised hand or brush performs a visible gesture checked against posture and mood — the brush repeats and submits a care event. A raised empty hand becomes visible within 32 blocks after ten held ticks. The brush hook pays a gift event — its configured 40-point value is unused. [05 §2 Taming, 06 §§2,5 · PettingComponent.java:40; HeldUse.java:12; HoldMark.java:3; PetTuning.java:3 · 05 §2 Taming, 06 §§2,5 · TamingInteractionHandler.java:115 · 05 §2 Taming, 06 §§2,5 · SpeciesChannelInteractionHandler.java:47]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels (touch as a request only) · N12 (calm look at an empty-hand touch).
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder. N12 (lead, 2026-12-08) adds a calm look at an empty-hand touch; F2.3 supplies head look (feature-specs 2619). There is no planned brush or held grooming action.
- **Verdict on merit:** Theirs better. BoD has a held touch and a repeating brush that the animal answers by posture and mood; N12 approves only a calm head turn to an empty-hand touch, and Nublar has no brush.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep D163/D286/D495 for trust, and consider a separate cosmetic grooming response with no payout.
- **Proposals:**
  - **a. Decision** — Decided N12 (lead, 2026-12-08): an empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks, with no trust. A brush item and a held grooming action are outside that answer. Package: F2.6 taming.
  - **b. Needs art** — Only a bespoke grooming-response clip for a brush waits on art — the Art list has no species grooming-response clip. N12's look uses the F2.3 head look and needs no new clip.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s26"></a>

### S26. Shearing, regrowth and scale drops

- **Rows:** 147–151, 657–666, 875, 1861, 1879, 1982 (19).
- **What it is:** An owner consumes tool durability to collect species scales, then waits for regrowth. Drops can also serve as coloured decorative blocks. Each successful shearing costs 28–36 points of tool durability. [05 §2 Taming, 06 §§2,5 · ShearingComponent.java:39; ShearingInteractionHandler.java:12 · 05 §2 Taming, 06 §§2,5 · ShearingComponent.java:50]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.1 plans meat, tissue, fresh bones and three named special drops on harvest. Nothing specifies keeper shearing, a renewable scale drop or regrowth.
- **Verdict on merit:** Gap (Nublar has nothing for it). Collecting renewable shed material gives an exhibit a product, but repeated shearing of intact scales lacks a good husbandry basis.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Cutting scales off a living animal with shears for a product, then waiting for regrowth, treats an exhibit animal as a wool farm and has no husbandry basis.
  - **b. Later** — F2.5 nesting. Carry a naturally shed scute or quill found near a used nest or sleeping spot to the S36 occupancy sign; it is never a DNA source.
  - **c. Needs art** — A shed scute (or feather) item sprite for S26b; the Art list has none.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s27"></a>

### S27. Mount trial, struggle inputs and assistance

- **Rows:** 152–160, 163, 711, 767–770, 792, 835, 838, 876, 889, 1829, 1855–1856, 1860, 3207–3229, 3251 (48).
- **What it is:** A rideable adult tests the player's directional inputs against a drifting cursor and spirit meter. Fierceness adds timed presses — unrideable species use a different adoption route and the legacy ritual path is bypassed. The server drifts a cursor from radius .3 with outward bias .7 and directional taps of .13. [05 §2 Taming, 06 §5 · TameCircleQte.java:47 · 05 §2 Taming, 06 §5 · TameCircleQte.java:125]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Feeding and familiar presence suit a park better than breaking every adult through an action minigame.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Feeding and familiar presence suit a park better than breaking every adult through an action minigame.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s28"></a>

### S28. Adoption, giving and release

- **Rows:** 161–162, 574–576 (5).
- **What it is:** Adoption records the owner, while estrangement can remove equipment — the book allows release, handover to a nearby player and renaming. An owner can release a tame in range of 12 blocks and drop its gear. [05 §2 Taming, 06 §5 · FaunaBase.java:4705 · 06 §§1,2,6 · ReleaseDragonMessage.java:29 · 06 §§1,2,6 · GiveDragonMessage.java:32]
- **In the paper today:** P17, design D11 · verdict row: “Server authority. Does a command to a tamed animal check its owner?”
- **What Nublar has for the same job:** Planned F2.6, P17/design D11. A tame has one owner who can give it to a nearby keeper or release it.
- **Verdict on merit:** Same. Both servers resolve the acting owner and check range before giving or releasing (BoD also checks the recipient within 20 blocks); P17/design D11 adds an arm-and-confirm step and rechecks the recipient within 8 blocks at confirmation, approved but not yet in the plan.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.6 checks sender against owner UUID and range, with at most one command packet per player per tick (engineering-backlog 5611). P17/design D11 (lead, 2026-12-08) adds give and release with an arm-and-confirm step and a recheck of the recipient. (Take now row 161.)
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

<a id="s29"></a>

### S29. Bond ranks and gated perks

- **Rows:** 164–169, 172, 174, 176, 560 (10).
- **What it is:** Care accumulates across ten bond ranks. Orders, recall range, book disclosures, secondary attacks, cargo, targeting, assistance, scavenging and rescue unlock at different ranks — rank eight has no dedicated perk. Bond gains 105 times credited payment weighted by familiarity, capped at 1000. [05 §2 Taming, 06 §5 · Knowledge.java:346 · 05 §2 Taming, 06 §5 · SocialBookTuning.java:31; 06 §9 BoD 1.4.1, 2026-11-07 · 05 §2 Taming, 06 §5 · BondingThreshold.java:5]
- **In the paper today:** 3.5 Request ladder, bucking minigame, bond levels.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder.
- **Verdict on merit:** Nublar better. Ten ranks would put too much of the park behind one animal’s care grind.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Ten ranks would put too much of the park behind one animal’s care grind.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s30"></a>

### S30. Owner commands, modifiers and order wheel

- **Rows:** 177–182, 184–185, 830, 833, 854, 1809–1810 (13).
- **What it is:** The stance wheel selects Stay, Follow or Free — a remembered modifier distinguishes resting, guarding, trailing, heeling or roaming. Sneak-use cycles Stay, Follow and Free on an owned animal. [05 §2 Orders, 06 §§4–6 · CommandWheelInputHandler.java:36 · 05 §2 Orders, 06 §§4–6 · CommandComponent.java:62 · 05 §2 Orders, 06 §§4–6 · CommandWheelScreen.java:15; CardRenderer.java:6; Modifier.java:3]
- **In the paper today:** P13, design D6 · N7 (fifth order, roam free) · verdict row: “Does an order pass or fail against the animal's current compliance?”
- **What Nublar has for the same job:** Planned F2.0/F2.6, D496. A tame takes follow, stay, defend and go there (the owner points at a block, and the animal walks there and stays) from its owner, each owner use cycling the order (feature-specs 1696; engineering-backlog 5605–5611). N7 (lead, 2026-12-08) adds a fifth order, roam free. D6 supplies a visible reason for the current order state.
- **Verdict on merit:** Nublar better. Four plain orders, including walking one animal to a chosen block, cover paddock handling and are easy to read in a busy enclosure.
- **Ruling in the way:** D496 sets four owner orders (follow, stay, defend, go there) and N7 adds roam free. Keep the plain orders — an additional input mode needs a distinct handling job.
- **Proposals:**
  - **a. Already in the plan** — D496/F2.6 gives the owner follow, stay, defend and go there; N7 (lead, 2026-12-08) adds roam free — use P13/design D6 for the explanation when one cannot be performed.
  - **b. Decision** — Decided N54 (lead, 2026-12-09): Cycle and wheel. A plain use still cycles the order; a held use opens a five-slot order wheel. One new GUI art item. Asked as: Should the owner pick an order from a wheel instead of cycling through them? Today: each owner use cycles the order with an action-bar message (engineering-backlog 5607); go there needs a separate block-target input (P17), and N7 brings the orders to five. Options: keep the cycle; a hold-to-open order wheel; modifier keys. Recommendation: keep the plain-use cycle and add a hold-use (10 ticks or more) on an owned animal that opens a five-slot order wheel, so any order is one pick away; the wheel is one new GUI art item. Package: F2.6 handling.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

<a id="s31"></a>

### S31. Graded obedience and refusal

- **Rows:** 186–192, 867, 1477 (9).
- **What it is:** The demand of an order is weighed against individual compliance, needs, mood and absence, then a refusal delay blocks immediate retries. The check is a threshold against the current state, not a dice roll: the same order gets the same answer until hunger, fatigue, fear, anger, bond or time away change [Obedience.java:56-58; Compliance.java:10-32]. Steadiness and sympathy give compliance a base of .15+.15×steadiness+.1×sympathy. [05 §2 Orders, 06 §§4–6 · Compliance.java:10 · 05 §2 Orders, 06 §§4–6 · Obedience.java:101 · 05 §2 Orders, 06 §§4–6 · CommandComponent.java:252]
- **In the paper today:** 3.5 Graded obedience · P13, design D6 · verdict row: “Does an order pass or fail against the animal's current compliance?”
- **What Nublar has for the same job:** Planned F2.0/F2.6, D496. A tame takes follow, stay, defend and go there from the owner, and N7 approves a fifth order, roam free. D6 shows why an order is paused (eating, drinking, asleep, fleeing); otherwise a tame obeys until hunger or stress breaks the bond.
- **Verdict on merit:** Theirs better. BoD weighs each order against bond, temperament, hunger, fatigue, fear and time away, so obedience grows with care and drops when the animal is hungry or scared, and the same order gets the same answer until the state changes; Nublar's tame obeys any order until hunger or stress breaks the bond.
- **Ruling in the way:** D496 sets four owner orders and N7 adds a fifth. Keep the plain orders — an additional input mode needs a distinct handling job.
- **Proposals:**
  - **a. Not for Nublar** — Grading obedience on top of trust would let a tame the player raised refuse an order for reasons the keeper cannot see on screen; Nublar pauses orders only for eating, drinking, sleep and danger and says why, which keeps handling predictable.
  - **b. Already in the plan** — P13/design D6: an order paused for eating, drinking, sleep or fleeing shows its reason in the hover box (for example "Stay order kept: back after it eats"). This covers the reason for a paused order only.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

<a id="s32"></a>

### S32. Selecting animals and issuing group staff orders

- **Rows:** 193–205, 405, 1822, 1824, 1969 (17).
- **What it is:** Binding selects an owned group. Tap versus hold and aiming at empty space, a block, a mob or a roost determine whether it moves, stays, attacks or returns home. Staff clicks under ten ticks and holds of at least ten ticks issue different orders with a 20-tick cooldown. [05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:345 · 05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:100 · 05 §2 Orders, 06 §§4–6 · RattlestaffItem.java:300]
- **In the paper today:** P17, design D11 (separate input needed for a point order · group selection is open) · N18 (group moves from the tablet).
- **What Nublar has for the same job:** D496/F2.6 defines follow, stay, defend and go there (one animal to a block) for an owned individual. P17/design D11 separates point input from giving/release. N18 (lead, 2026-12-08) puts group moves on the tablet's animal list. Nothing authorizes multiselect, group attack or a group call-off now.
- **Verdict on merit:** Theirs better. BoD binds a group and moves, holds or calls it off with one staff, spreading the group's destinations on a spiral; Nublar moves one animal at a time now, and group moves wait for the tablet (N18).
- **Ruling in the way:** D496 sets four per-animal orders and N18 puts group moves on the tablet. Re-open only group selection and movement, because it could reduce repeated handling during a paddock transfer.
- **Proposals:**
  - **a. Decision** — Decided N18 (lead, 2026-12-08): group move orders are given from the tablet's animal list. Question was: should one keeper order several selected animals to move together? Package: Tablet backlog.
  - **b. Decision** — Decided N55 (lead, 2026-12-09): Yes. One owner-only call-off clears the attack target of every owned animal within 16 blocks. It starts no attack. Asked as: Should a keeper be able to call off several of its animals' attacks at once? Today: defend mode copies the owner's last attacker or victim per animal (engineering-backlog 5609), and no command stops all of them; group attack is not taken. Options: no group stop; one call-off for owned animals near the keeper. Recommendation: one owner-only call-off that clears the attack target of every animal the keeper owns within 16 blocks and starts no attack; the input is set in the task plan. Package: F2.6 handling.
- **Cost and risk:** A proposed selection of eight bounds a click to eight owner checks and at most eight queued moves. No herd scan for idle keepers — reject other owners, stale UUIDs and repeated attack inputs.

<a id="s33"></a>

### S33. Binding, recalling and storing one animal

- **Rows:** 206–209, 213, 368 (6).
- **What it is:** A dyed whistle remembers one owner-bound animal, checks sky and dimension, and calls a nearby animal into Follow — distant storage has its own release system below. A whistle works under open sky in the Overworld with a 100-tick cooldown. [05 §2 Orders, 06 §§4–6 · DragonWhistleItem.java:64, data/minecraft/tags/item/dyeable.json:values · 05 §2 Orders, 06 §§4–6 · DragonWhistleItem.java:117 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:120]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage.
- **What Nublar has for the same job:** Planned F2.6, P17/design D11. A tame has one owner who can give it to a nearby keeper or release it. D496 Follow starts at 7 blocks, stops at 2 and teleports beyond 18 to a checked spot (engineering-backlog 5607). Nothing binds one animal to an item or calls it from a distance.
- **Verdict on merit:** Theirs better. A dyed BoD whistle binds one owned animal and calls it into Follow from nearby with a cooldown, so a keeper can pick one animal out of a group without walking up to it; a Nublar owner must use an order on the animal itself.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — Storing a dinosaur in an item, or calling a distant one by removing it and respawning it beside the keeper, moves an animal past gates and fences; a keeper must walk a dinosaur through the park.
  - **b. Decision** — Decided N56 (lead, 2026-12-09): Yes, a whistle. Bound to one owned animal; within 32 blocks the animal walks over on a normal path. Never a teleport, never storage. The whistle item is new art. Asked as: Should an owner be able to call one bound tame from nearby so that it walks over? Today: an order needs a use on the animal itself; D496 Follow starts beyond 7 blocks. Options: no call; a call item bound to one animal that walks it over by a normal path. Recommendation: a keeper whistle binds one owned animal; within 32 blocks it sets Follow and the animal walks a normal path, with a 100-tick cooldown; if no path exists the keeper gets an action-bar line such as "Can't reach you", and the call never teleports. Package: F2.6 handling.
  - **c. Needs art** — A keeper whistle item sprite (dyeable, one colour per bound animal) for S33b; the Art list has none.
- **Cost and risk:** The server resolves the owner and the addressed animals per command — an uncapped group order could address all 100 at once. Save ownership or binding, and reject stale, remote and duplicate requests.

<a id="s34"></a>

### S34. Claiming a multi-block roost and tracking tenants

- **Rows:** 214–217, 221–224, 238–239, 406, 873–874, 3191–3198 (21).
- **What it is:** A dragon checks eligible controllers, joins compatible residents and heartbeats its tenancy. The world controller and the resident each persist their side, with migration for old single-occupant saves. The animal checks at most four candidate POIs within eight blocks every 20 ticks staggered by animal. [05 §2 Roosts, 06 §§2,4 · RoostTenancyComponent.java:54; Roosts.java:14; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Roosts, 06 §§2,4 · RoostNetwork.java:21, RoostTuning.java:4; RoostBlock.java:22 · 05 §2 Roosts, 06 §§2,4 · RoostTuning.java:4]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage · verdict row: “Nesting. Do animals build nests and lay eggs?”
- **What Nublar has for the same job:** Planned F2.5 gives local-material nests, eggs and guarding. No controller claims residents or keeps a tenant list — D165/D166 exclude territorial homes.
- **Verdict on merit:** Gap (Nublar has nothing for it). FAUNA keeps a two-sided tenant record for each roost and upgrades an old single-resident save into the resident list without losing the animal; Nublar has no shelter or register that lists residents.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — Obligatory homes that animals claim and must return to would tie a herd to one spot, while Nublar herds roam their paddock so a keeper can rotate paddocks without trespass fights (D165, D166).
  - **b. Later** — Tablet (B2). If the park register, or a later shared shelter, stores residents, upgrade an old single-resident record into the new list and keep the animal's identity, as RoostControllerBlockEntity.java:44-50 does.
- **Cost and risk:** A naive 100 residents checking four candidates costs 400 candidate checks per scheduled round. Cache claims and reconcile both saved sides before counting a resident twice.

<a id="s35"></a>

### S35. Roost module API and effective capacity

- **Rows:** 218–220, 237, 3234 (5).
- **What it is:** A connected controller passes a capacity through ordered habitat modules — admission checks can reject a host or cap residents. Duplicate module IDs are rejected. Capacity starts at blocks plus one, so a nine-block site holds ten before modules modify it. [05 §2 Roosts, 06 §§2,4 · RoostBlockEntity.java:170; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Roosts, 06 §§2,4 · RoostBlockEntity.java:170; RoostModule.java:13 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · RoostBlockEntity.java:47]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). Composable habitat limits would be useful for exhibit design only if the park later measures enclosure suitability.
- **Ruling in the way:** none. No package owns shelters yet: F3.1 is Beta fence parity, and F2.5 breeding has no cap per area (feature-specs 3068).
- **Proposals:**
  - **a. Later** — No package yet: a future habitat or shelter design (not F3.1, which is Beta fence parity). If shelters get capacity, scope it to optional shelter slots and carry the nine-block example with base capacity ten as a stress case only — never limit ordinary paddocks, since breeding has no cap per area.
- **Cost and risk:** At nine connected controller blocks the unmodified source site holds ten. Calculate admission on entry/module edit — 100 animals outside the site add zero module ticks.

<a id="s36"></a>

### S36. Animal-made scale piles and occupancy decoration

- **Rows:** 227–228, 449–459, 667–676, 1115 (24).
- **What it is:** A successful claim decorates the site with species-coloured scale piles. Individual pile layers determine the visible depth and what the block can drop. A claim tries two to six scale piles, capped at six existing piles, in a ±15 horizontal and ±6 vertical box. [05 §2 Roosts, 06 §§2,4 · ScaleDecorationModule.java:27 · 05 §2 Roosts, 06 §§2,4 · ScaleDecorationModule.java:74]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.5 builds and guards nests from local blocks; the eggs show an active clutch, and the nest blocks stay after the hatch for reuse (feature-specs 3069–3075). Nothing shows a recent occupant after it leaves.
- **Verdict on merit:** Gap (Nublar has nothing for it). Visible eggs and the nest blocks that stay after the hatch already mark a clutch site; nothing shows that an animal recently lived or slept at a spot after it leaves.
- **Ruling in the way:** none. Keep this with F2.5 nesting so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.5 nesting. Trial one sign of a recent occupant per used nest or sleeping site after the animal leaves, using ordinary local nest material in a pilot (or the S26b shed scute), cleared after a set time — use the source pile range of one to four as a comparison.
  - **b. Needs art** — A custom shed-scute pile (one to four stages) for the chosen dinosaur, needed only if the trial wants species material; a pilot can use ordinary local nest blocks. The Art list has no shed-scute pile.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

<a id="s37"></a>

### S37. Finding shelter and remembering a bed

- **Rows:** 229–235, 1811, 3099–3100 (10).
- **What it is:** An animal tests local cover, occasionally searches a wider area for a better bed and remembers its source and quality — exhaustion or a stay command can override that choice. An animal samples overhead cover at its current position every 100 ticks. The bed codec has no live save caller, so the remembered shelter is not restored from disk. [05 §2 Roosts, 06 §§2,4 · Bedding.java:72 · 05 §2 Roosts, 06 §§2,4 · Bedding.java:97 · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · Bedding.java:97; ShelterProbe.java:132]
- **In the paper today:** N10 (covered rest spot, remembered bed).
- **What Nublar has for the same job:** Planned F2.5, “Breeding and nests.” Mates lay eggs in a nest and guard their young. Beside a resting body the hard minimum spacing is the body width plus a 0.5-block clearance (`w + 0.5`, 1.7 for Gallimimus; engineering-backlog 5072). N10 (lead, 2026-12-08) approves a covered rest spot that the animal remembers.
- **Verdict on merit:** Theirs better. Shelter-aware bedding makes a roofed enclosure useful even outside breeding season.
- **Ruling in the way:** none. N10 settles the shelter choice for F2.4 needs and F2.5 herds.
- **Proposals:**
  - **a. Decision** — Decided N10 (lead, 2026-12-08): at rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. Package: F2.4 needs, F2.5 herds.
  - **b. Already in the plan** — F2.5 keeps rest spacing beside a resting body at body width plus a 0.5-block clearance (`w + 0.5`, engineering-backlog 5072). This covers spacing only; shelter choice is S37a.
- **Cost and risk:** At the source’s 100-tick local check, 100 staggered residents average one cover sample per tick. Wider searches are more expensive — keep them on rest transitions and do not force chunk loads.

<a id="s38"></a>

### S38. Wild encounter selection and habitat filters

- **Rows:** 240–244, 258–259, 890–981, 1104, 1121, 1124, 1160–1161, 1215, 1227, 1516, 1880–1887, 1893–1899, 1931, 1973–1974, 3244, 3253, 3346–3365 (147).
- **What it is:** A host pass chooses eligible loaded terrain and applies per-species biome, time, moon, weather, structure, group and nearby-block predicates — a lightning event is a separate entry. The engine runs host spawn passes on a hash-staggered 1200-tick interval while mob spawning is enabled. [05 §2 Wild population · FaunaSpawner.java:42 · 05 §2 Wild population · SpawnRule.java:149, FaunaSpawner.java:238; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Spawn; 06 §3 species Table B · spawn/deadly_nadder.json:special[0]]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage · P19, design D13 (visitor placement) · verdict row: “Gameplay loop. Is there a survival route to a first animal?”
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births. P19/design D13 places one paleontologist visitor on loaded ground near the player.
- **Verdict on merit:** Gap (Nublar has nothing for it). FAUNA picks each arrival from loaded ground near players, filtered by biome, time, weather and nearby blocks; Nublar has no wild encounters, and only P19/design D13's visitor needs a placement rule.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — A free wild adult would remove the main reason to find DNA and incubate an egg; every Nublar animal starts as a clone the player made.
  - **b. Already in the plan** — P19/design D13 (lead, 2026-12-08): the paleontologist visitor appears only on a loaded chunk, on a solid top with two air blocks and no fluid, on a ring around the player, tried on a due queue. This covers the visitor's placement only.
  - **c. Improve** — Prefer a visitor site outside the player's view, so the paleontologist walks in rather than appearing in sight; after a set number of attempts any valid site is accepted. Package: F4.1 paleontologist. Cost at 100 animals: One view-angle test per candidate site, only while a visit is pending — the animals add nothing.
- **Cost and risk:** One host pass every 1,200 ticks in BoD, plus loaded-region candidate checks — avoid per-player duplicate chunk scans. A newly created animal needs its normal save and tracking state.

<a id="s39"></a>

### S39. Regional population, dwell and despawn

- **Rows:** 245–254, 1772, 3151–3190 (51).
- **What it is:** Regional budgets, local caps, species share and a fluctuating abundance determine how many adults can appear. Player dwell, homes and the visible approach area filter candidates. A 512-block regional budget allows 14 roostless animals and three more per extra player. [05 §2 Wild population · spawn_settings.json:roostless_cap; SpawnSpecies.java:15 · 05 §2 Wild population · spawn_settings.json:density_cap · 05 §2 Wild population · SpawnSettings.java:72]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (wild population only) · B2 (park roster with the tablet).
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births. B2 (lead, 2026-12-08) lists the player's park animals on the tablet; what counts as the park is designed with it.
- **Verdict on merit:** Theirs better. FAUNA counts animals per 512-block region, keeps loaded density under caps and tells an absent animal from a roosted one in a saved census; Nublar's B2 roster is approved for the tablet but has no rule yet for an animal in an unloaded chunk.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Not for Nublar** — Despawning unwatched animals and refilling regions would make a keeper's clones vanish while the keeper is away; every Nublar animal is a cloned or bred individual that stays until it dies.
  - **b. Later** — Tablet (B2; see G148). The park roster tells an animal in an unloaded chunk from a lost one by a saved last-known place and state, as FAUNA's census separates absent and roosted animals; it depends on what counts as the player's park.
- **Cost and risk:** The reference checks local density in a 256-block radius and regional budgets on 512-block cells. Counting loaded records remains server-side — never remove a park animal merely because its keeper is offline.

<a id="s40"></a>

### S40. Melee move catalogue, timing and energy

- **Rows:** 260, 262–263, 273–274, 277–279, 281, 310, 631–641, 853, 869, 1110, 1157, 1804, 1914, 1934, 3241, 3382–3383, 3510–3515, 3518–3527 (47).
- **What it is:** Species provide ordinary and reserved melee definitions. The controller walks through windup, active contact and recovery, then applies effect, charge, stamina and cooldown rules — reload discards transient strike state. Separate windup, active and recovery windows default to 8/4/10 ticks with a 40-tick cooldown. [05 §2 Melee · OmniMeleeAttackHandler.java:131; IPrimaryAttackHandler.java:5; IRangedAttackHandler.java:3; RiderPackets.java:7 · 05 §2 Melee · MeleeAttackDefinition.java:27 · 05 §2 Melee · OmniMeleeAttackHandler.java:373]
- **In the paper today:** I8 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Planned D335/F2.1 (backlog 3698–3703, 5508) requires one baked hit marker, a tell and recovery. The hitter is the server and the accepted contact tick is singular.
- **Verdict on merit:** Theirs better. Each FAUNA move sets its own windup, active and recovery windows (8/4/10 ticks by default), cooldown and stamina cost in data; Nublar's attack timing comes only from the clip and its one hit marker, with no per-move energy cost.
- **Ruling in the way:** D335 and F2.1 require a baked clip marker and one hit tick, from the striking bone. Keep one clip-authored hit tick so the moment of contact matches what a visitor sees.
- **Proposals:**
  - **a. Already in the plan** — D335/F2.1, engineering-backlog 3698–3703 and 5508, bakes one hit marker per attack clip, runs display, hit tick and recovery as one track and checks the cone on the server. The full warning display has exceptions: a hunt of a mob attacks with no display, and after damage the display is skipped (engineering-backlog 5510–5512). This covers the single contact marker and recovery only. (Take now row 263.)
  - **b. Not for Nublar** — Do not substitute the FAUNA four-tick active window for D335’s one baked hit tick — a keeper should see one contact when the jaw or horn reaches the target.
- **Cost and risk:** At 100 resting animals, zero active windows need a hit query. Run one server hit event per committed attack and send the action transition — reject a replay after unload.

<a id="s41"></a>

### S41. Melee origins, arc and victim selection

- **Rows:** 264–272, 275, 1942, 3516–3517 (13).
- **What it is:** During an active strike, the server orders eligible targets, resolves multipart roots, checks reach and a 3D arc and accepts contact only through clear space. The hit arc is a three-dimensional cone about the tracked head using half the authored full angle (90° default, 180° all shipped bites). [05 §2 Melee · OmniMeleeAttackHandler.java:405 · 05 §2 Melee · CombatReach.java:38; IMeleeAttackHandler.java:7 · 05 §2 Melee · OmniMeleeAttackHandler.java:429]
- **In the paper today:** verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Planned D335/F2.1 (engineering-backlog 3698–3705, 4469) measures striking-bone to nearest part on one server hit tick. It starts at a 90° arc, turns up to 30° per tick and applies damage once to each eligible candidate.
- **Verdict on merit:** Theirs better. A miss behind a wall and a single hit on a multipart victim are both legible to the keeper.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Improve** — Check the intended victim first and collapse every candidate part to its parent UUID before applying the existing one-hit-per-clip rule, so one strike that meets two parts of the same parent damages it once (with a test for that case); reject any path to the nearest part that crosses a solid obstruction. Package: F2.1 species core. Cost at 100 animals: One dedup set per active strike and at most two short loaded-only clearance rays per candidate — no idle animal scans.
  - **b. Already in the plan** — D335/F2.1, engineering-backlog 3698–3705 and 4469, measures from the striking bone at the one hit tick to the nearest part and filters by arc; sweeps and potions return the parent once. This covers reach and the single hit occurrence only — one strike meeting two parts of the same parent is S41a. (Take now rows 266, 268.)
- **Cost and risk:** One narrow-phase query per committed strike — all 100 attacking together can multiply part candidates. Exclude blocked paths, collapse parts to parent UUIDs, and replicate only accepted outcomes.

<a id="s42"></a>

### S42. Mouth origin, range and ally-safe aim

- **Rows:** 282–287, 307, 309, 1063, 1821, 3389 (11).
- **What it is:** A valid mouth origin, reach, line to target and ally clearance gate an aimed attack. Rider assistance may lead a moving target and the AI can tolerate a short loss of aim. A submerged mouth cancels breath and a crippled breath feature blocks firing. [05 §2 Ranged · OmniAttackHandler.java:148 · 05 §2 Ranged · FaunaBase.java:2455 · 05 §2 Ranged · attacks/terror_flame.json:reach, FaunaBase.java:1723]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.6 plans a 10-block limit, 20 consecutive ticks of sight, a tick-7 mouth-wide release at 1.5 blocks/tick and aim raised by 0.2 × horizontal distance (engineering-backlog 5626–5635). It ignores the shooter’s species except the target.
- **Verdict on merit:** Theirs better. A spit that originates at the mouth and stops at cover can be learned and avoided, and FAUNA holds fire when a friendly bystander stands in the shot's path or blast (Engage.java:154-170); Nublar's spit only ignores the shooter's own species at impact.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Use the species spit reach as a strictly positive maximum — if the server cannot resolve the mouth position or a clear path, cancel that attempt. Package: F2.6 Dilophosaurus. Cost at 100 animals: One range check and up to one loaded-only ray per attempted spit among 100 animals.
  - **b. Already in the plan** — F2.6 specifies a 10-block Dilophosaurus range, 4 damage and blindness — the guarded mouth/range check above adds an implementation detail. (Take now row 287.)
  - **c. Decision** — Decided N62 (lead, 2026-12-09): Yes. A Dilophosaurus holds its spit when its owner or a herd mate is in the line of fire: the clip ends with no blob and the wait starts. Asked as: Should a Dilophosaurus hold its spit when its owner or a friendly animal steps into the line of fire? Today: the projectile ignores the shooter's species except the target (engineering-backlog 5632); nothing protects the owner or an animal of another species. Options: fire anyway; hold the shot. Recommendation: at tick 7 the server cancels the release if the owner, another animal of the same owner or a herd mate is within half a block of the line to the aim point; the clip finishes without a blob and the 40-tick wait starts. Package: F2.6 Dilophosaurus.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s43"></a>

### S43. Instant, charged, burst and stream delivery

- **Rows:** 288–291, 827, 848, 982, 990, 1009, 1014, 1025, 1030, 1043, 1052, 1062, 1070, 1075, 1107, 1921, 3375, 3394–3400, 3405–3410 (33).
- **What it is:** Definitions select instant, charged, burst or continuous delivery with separate start, firing and release phases. A standalone breath simulator also exists without a live call path. An instant attack fires on press and repeats after a default 20-tick cooldown. The WD rings attack recipe and the standalone breath simulator are unused. [05 §2 Ranged · InstantDelivery.java:8 · 05 §2 Ranged · BurstDelivery.java:9 · 05 §2 Ranged · StreamDelivery.java:9]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose. A second single shot is planned as the llama-donor quirk: an occasional spit with small knockback and no damage (feature-specs 2320).
- **Verdict on merit:** Theirs better. FAUNA lets a species fire instant, charged, burst or stream attacks with separate start, firing and release phases; Nublar plans two single-shot spits only — the Dilophosaurus venom spit and the llama-donor quirk.
- **Ruling in the way:** P12/design D13 fixes the blindness interval and immunity window. Keep the timed protection because repeated exposure should leave a player an opportunity to retreat.
- **Proposals:**
  - **a. Not for Nublar** — Charged, burst and stream delivery: a stream or burst keeps a player in the line of fire for its whole length, while a single telegraphed spit can be seen coming and stepped away from; no planned dinosaur has an organ that would sustain a stream.
  - **b. Already in the plan** — F2.6 Dilophosaurus spit (10 blocks, 4 damage, blindness, tick-7 release; engineering-backlog 5628–5633) and the llama-donor spit quirk (small knockback, no damage; feature-specs 2320). This covers single-shot delivery only.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s44"></a>

### S44. Fuel, charges, regeneration and phase restore

- **Rows:** 292–294, 868, 1812, 1816–1818, 3230, 3401–3404 (13).
- **What it is:** Fuel and charge counts gate actual emission, but restoring the displayed counters alone need not restore the authoritative ranged phase. Stream fuel defaults to 100, drains one per active tick, regenerates 20 per second while idle and waits 100 ticks if empty. [05 §2 Ranged · FuelConfig.java:7, AttackController.java:191 · 05 §2 Ranged · AttackController.java:157 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · OmniAttackHandler.java:596; OmniAttackHandler.java:611]
- **In the paper today:** I8 (a reload in mid-attack cannot repeat a hit).
- **What Nublar has for the same job:** Planned F2.6 releases the spit at tick 7 of its clip and waits 40 ticks before the next — a blinded target gets a bite (engineering-backlog 5628–5635). I8 asks that a reload in mid-attack cannot repeat a hit. There is no replenishing fuel meter.
- **Verdict on merit:** Gap (Nublar has nothing for it). Finite volleys can make a dangerous animal easier to approach after it exhausts a defensive attack.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Save a committed spit's phase (before or after the tick-7 release) and the end time of its 40-tick wait, so a spit interrupted by a reload neither fires twice nor skips its wait; this extends I8's no-repeat-hit case to the ranged phase and is separate from the planned cooldown value itself. Package: F2.6 Dilophosaurus. Cost at 100 animals: One phase byte and one timestamp per spitting or cooling-down animal, updated on change only, with zero idle projectile traffic.
  - **b. Not for Nublar** — A continuous 100-unit breath tank would give one biological spit the controls of a sustained weapon.
- **Cost and risk:** One saved end time per cooling-down animal, at most 100 for this herd. Derive HUD state after load — a stale display counter must never authorize another shot.

<a id="s45"></a>

### S45. Projectile sweep, friendly filters and impact

- **Rows:** 295–297, 850–851, 983, 987, 991, 995, 1010, 1012, 1015, 1026, 1029, 1031, 1034, 1044, 1048, 1053, 1057, 1064, 1068, 1071, 1073, 1076, 1080, 1907, 1977, 3231–3232, 3384, 3386, 3390–3392, 3455–3457 (38).
- **What it is:** A server projectile inherits launch motion and tests each travelled segment for cover and victim contacts. Damage and ordered impact rules depend on the carrier — a saved shot can lose its initial speed. Projectile launch adds owner velocity to normalized aim times emitter speed. A shot can be held at the mouth for a delay before it flies, and that delay does not survive a reload [AttackProjectileEntity.java:199-202; ledger row 3232]. The unused WD rings projectile and its collision recipe have no live firing path. [05 §2 Ranged · AttackProjectileEntity.java:187 · 05 §2 Ranged · AttackProjectileEntity.java:320 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · AttackProjectileEntity.java:376; AttackProjectileEntity.java:473]
- **In the paper today:** P5, design D7 (wound factor carried from launch) · P12, design D13 (impact effects).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose. The projectile ignores the shooter's species except the target (engineering-backlog 5632).
- **Verdict on merit:** Theirs better. Checking cover before a target prevents a fast shot from crossing paddock walls.
- **Ruling in the way:** none. The implementation detail can be settled in F2.6 Dilophosaurus within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Sweep from the previous position to the proposed position, truncate at the first solid block, then accept the nearest valid victim before that point; a valid victim excludes the shooter's own species unless it is the target (engineering-backlog 5632). Package: F2.6 Dilophosaurus. Cost at 100 animals: One bounded segment query per live shot per server tick — idle animals cost zero.
  - **b. Improve** — Save each live spit's launch data (speed and direction) once, and state in F2.6 whether a spit has any hold at the mouth before release; if it has, save the remaining hold too, so a chunk unload neither changes the shot nor drops its start delay. Ordinary spit keeps fixed damage. Package: F2.6 projectile persistence. Cost at 100 animals: One scalar and one vector per live shot, zero work for a paddock with no shots.
- **Cost and risk:** One sweep per active projectile tick — a paddock with no shots has zero collision work. The server snapshots damage and validates the first contact before publishing impact.

<a id="s46"></a>

### S46. Attack fire, broken blocks and safe defaults

- **Rows:** 302–304, 712–713, 3233 (6).
- **What it is:** The attack definition and server switches separately gate ignition and block destruction. The installed defaults are safe, but a pre-initialization lookup in the studied code can yield the opposite result. Attack fire needs definition permission, world permission and mob griefing. The authored pierce setting is dead in the sampled hit handler. [05 §2 Ranged · ExplosionEffect.java:36, ModCommonConfig.java:42 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · ModCommonConfig.java:102]
- **In the paper today:** I8.
- **What Nublar has for the same job:** Planned F3.1/D536 lets named species break particular fences according to power and fence rules. No biological projectile may acquire those permissions merely through its rendering configuration.
- **Verdict on merit:** Nublar better. World changes from an attack would undermine fences and nearby player builds.
- **Ruling in the way:** D536 keeps fence behaviour under the park containment rules. Keep the containment rule, since a keeper should be able to predict whether an occupied paddock is secure.
- **Proposals:**
  - **a. Improve** — Use I8 for safe config startup with two separate cases: (1) a fire or block-damage switch read before the config loads returns off (the studied code returns on, ModCommonConfig.java:102-115); (2) with both switches loaded off, an active attack makes zero world edits. Package: F2.6 Dilophosaurus. Cost at 100 animals: Two checks per attempted impact only — 100 animals without a live shot perform none.
- **Cost and risk:** Two server permission checks per relevant impact — the client draws the effect without editing terrain. Unsafe startup defaults or an improperly restored projectile could destroy a paddock.

<a id="s47"></a>

### S47. Local wound threshold and grounded recovery

- **Rows:** 311–314, 856, 1114, 1159, 1857 (8).
- **What it is:** Strain on a particular tail section can ground a Night Fury — partial strain mends, the active injury expires, and hitting it again cannot keep the animal grounded indefinitely. Accepted hits on the Night Fury tail7 add strain until six damage grounds the animal for 2400 ticks. [05 §2 Injury, 06 §§3–5 · DragonBase.java:472, fauna/wounds/nightfury.json:part · 05 §2 Injury, 06 §§3–5 · DragonBase.java:493 · 05 §2 Injury, 06 §§3–5 · DragonBase.java:509]
- **In the paper today:** P5, design D7 · verdict row: “Can damage to one body section disable one ability, apart from health?”
- **What Nublar has for the same job:** Planned F2.3: a limp below 30 % health (D92) and decals where each hit lands (D485). P5/design D7 (lead, 2026-12-08) approves part wounds with their own effects, not yet in the plan.
- **Verdict on merit:** Theirs better. BoD ships a working part wound — strain on the Night Fury's tail grounds it for 2,400 ticks, and further hits cannot extend it; the current Nublar plan has only a health-based limp and decals, and P5/design D7's part wounds are approved but not yet entered.
- **Ruling in the way:** P5/design D7 specifies four part-wound effects. Keep the part-specific rules because keepers can see the disability in the affected movement or attack.
- **Proposals:**
  - **a. Already in the plan** — D92/F2.3 supplies a limp below 30 % health and D485 saves a decal where each hit lands. This covers the health limp and decals only; P5/design D7 (lead, 2026-12-08) adds section strain, part wounds and the non-extending wound timer for F2.1, F2.3 and F2.6.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s48"></a>

### S48. Visible arrows and wound evidence

- **Rows:** 315, 1835 (2).
- **What it is:** Stuck arrows are visible and tracked — the studied animals provide no general localized wound-decal display. Stuck arrows are visible while there are no blood decals on the BoD body. [05 §2 Injury, 06 §§3–5 · StuckArrows.java:23 · 05 §2 Saved state and tracked state · FaunaBase.java:390]
- **In the paper today:** verdict row: “Are wounds shown on the body?” · P5, design D7 · N36 (up to 24 stuck arrows).
- **What Nublar has for the same job:** Planned F2.1/F2.3, P5/design D7. Wounds have part-specific effects. D485 separately bounds the visible decals. N36 (lead, 2026-12-08) approves stuck arrows for F2.2.
- **Verdict on merit:** Theirs better. BoD shows each arrow stuck in the bone it hit, moving with the body, up to 24; Nublar's D485 decal shows a wound but not which arrow hit, and N36's stuck arrows are approved but not yet in the plan.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D485/F2.1/F2.3 puts decals on struck parts, at most 8. This covers wound marks only.
  - **b. Already in the plan** — N36 (lead, 2026-12-08): up to 24 arrows stay stuck where they hit, move with the body and drop off over time (F2.2).
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s49"></a>

### S49. Collapse, protection and natural revival

- **Rows:** 316–320, 716, 865, 1819–1820, 3246 (10).
- **What it is:** An owned animal below the source threshold can collapse, eject its rider and reject ordinary damage. It revives after sufficient natural healing and remembers the event. An owned animal at positive health of 15 percent or less can collapse without a lethal hit. [05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:47; companion design D12 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:72 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:50; companion design D12]
- **In the paper today:** P18, design D12.
- **What Nublar has for the same job:** Planned F2.6, P18/design D12. The default-off switch covers qualifying tames facing lethal damage and allows recovery.
- **Verdict on merit:** Theirs better. A BoD tame collapses at 15 % health or below, before a killing blow, and stands again as soon as its health reaches 35 % by any healing, so care speeds its recovery; P18/design D12 catches only a lethal hit and stands the animal on a fixed 2,400-tick timer, and is not yet in the plan.
- **Ruling in the way:** P18/design D12 confines optional collapse to eligible tames and defaults it off. Keep the server switch off by default — parks can opt into rescuing valued tames without changing all deaths.
- **Proposals:**
  - **a. Already in the plan** — Ordinary death is F2.1 with D535 (carcass, or swallowed by a much larger hunter). P18/design D12 (lead, 2026-12-08) adds an off-by-default switch: a tame hit by a qualifying killing blow collapses for 2,400 ticks, stands at 15 % health and has a one-day cooldown; it is approved and not yet in the plan. Use the design for the new switch.
- **Cost and risk:** At most one saved downed record per eligible tame — only changes require client tracking. Natural healing can be scheduled with ordinary health updates and lethal-hit handling must be atomic.

<a id="s50"></a>

### S50. Accumulated impairments after recovery

- **Rows:** 43, 321–324, 1841 (6).
- **What it is:** Recovery can roll several impairment stages — the lifetime collapse count and remaining stages weaken effective aptitudes until timed healing removes them. A first recovery rolls one or two impairments at 70/30 percent and the fifth or later always rolls three out of breath, special, running and flight. [05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:131, CrippledFeature.java:5 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:103; companion design D12 · 05 §2 Injury, 06 §§3–5 · IncapacitationComponent.java:158]
- **In the paper today:** P18, design D12 (recovery consequences).
- **What Nublar has for the same job:** Planned F2.6, P18/design D12. The default-off switch covers qualifying tames facing lethal damage and allows recovery.
- **Verdict on merit:** Theirs better. A recovered BoD tame carries one to three timed impairments that heal in stages, so a rescue has a visible cost for a while; P18/design D12 stands the animal weak at 15 % health with no after-effect beyond the D92 limp and a one-day cooldown.
- **Ruling in the way:** P18/design D12 confines optional collapse to eligible tames and defaults it off. Keep the server switch off by default — parks can opt into rescuing valued tames without changing all deaths.
- **Proposals:**
  - **a. Not for Nublar** — The lifetime collapse count that makes every later recovery stage longer (24,000 + 12,000 ticks per earlier collapse) leaves a repeatedly rescued tame weaker for longer each time, a hidden growing penalty a keeper cannot see or cure.
  - **b. Decision** — Decided N59 (lead, 2026-12-09): Yes. A tame that stands up from a collapse (P18) cannot sprint for one in-game day or until full health; the hover box shows it. Asked as: Should a tame that stands up after a P18 collapse stay weakened for a while? Today: P18/design D12 stands it at 15 % health, so it limps below 30 % (D92), with a one-day collapse cooldown and no other after-effect. Options: no after-effect; one timed impairment that never stacks. Recommendation: one impairment for one in-game day after standing — it cannot sprint — that never stacks, ends early at full health and shows in the D6 hover line. Package: F2.6 taming.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s51"></a>

### S51. Paralysis, action suppression and reapplication

- **Rows:** 325–330, 339, 1874 (8).
- **What it is:** Paralysis suppresses movement, attacks and interactions, including on eligible non-FAUNA entities. It has an immunity list, expiry protection and state restoration. Paralysis blocks movement, flight and jumping with −100 percent attribute modifiers. [05 §2 Injury, 06 §§3–5 · StillnessImpl.java:8 · 05 §2 Injury, 06 §§3–5 · Paralysis.java:37, Paralysis.java:70 · 05 §2 Injury, 06 §§3–5 · tags/entity_type/paralysis_immune.json:values]
- **In the paper today:** P12, design D13 (repeat protection only).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose. F4.3 names a tranquilizer, stun and capture kind, blocked on D08 (feature-specs 4104–4115).
- **Verdict on merit:** Theirs better. BoD's paralysis stops movement, attacks and item use, holds a mob's AI and restores it afterwards, and gives immunity after it ends; Nublar has no reversible immobilization — the Dilophosaurus spit blinds, and F4.3's tranquilizer is undecided (D08).
- **Ruling in the way:** P12/design D13 fixes the blindness interval and immunity window. Keep the timed protection because repeated exposure should leave a player an opportunity to retreat.
- **Proposals:**
  - **a. Not for Nublar** — Paralysis from a Dilophosaurus spit: a blinded player can still walk away, while a paralysed one cannot retreat or interact; the spit keeps its blindness.
  - **b. Later** — F4.3 weapons (D08). If the tranquilizer ships, hold the dinosaur's AI state and orders while it is down and restore them when the effect ends, with a short immunity after, as Paralysis.java:43-59 does.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s52"></a>

### S52. Defensive volleys of spines

- **Rows:** 306, 331 (2).
- **What it is:** A species volleys separate physical spikes, each independently aimed or launched and then lost rather than recovered. The Nadder's tail barrage fires 3 to 7 spikes at speed 3 and 6 damage each after a 30-tick windup, with a 200-tick cooldown [SpikeBarrageAbility.java:17-23]. Its separate precise beam is a mouth stream, not a volley: five bolts each active tick at speed 2, each living 30 ticks, with 5 damage and 5 fire seconds, for up to 200 ticks on 100 fuel [attacks/precise_beam.json:3-12]. [05 §2 Ranged · attacks/precise_beam.json:emitters · 05 §2 Injury, 06 §§3–5 · SpikeBarrageAbility.java:45, SpikeProjectile.java:17]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** No dinosaur use. The spined herbivore analogue has contact defence, with no supported dinosaur that shoots detachable bolts.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — The spined herbivore analogue has contact defence, with no supported dinosaur that shoots detachable bolts.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s53"></a>

### S53. Burning coat and rain extinction

- **Rows:** 332–333 (2).
- **What it is:** A flaming skin attempts contact damage and goes out in water or rain independently of ordinary attack projectiles. Water or rain extinguishes the coat and ground contact gives a .2 chance to place permitted fire. [05 §2 Injury, 06 §§3–5 · SelfImmolationAbility.java:68; NightmareImmolationLayer.java:36; JacketFlameParticle.java:12; ModParticles.java:10 · 05 §2 Injury, 06 §§3–5 · SelfImmolationAbility.java:72]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A wet or dry skin can alter appearance, but none of the planned dinosaurs sets touching visitors alight.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A wet or dry skin can alter appearance, but none of the planned dinosaurs sets touching visitors alight.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s54"></a>

### S54. Two-actor flammable gas ignition

- **Rows:** 334 (1).
- **What it is:** One animal’s gas can be ignited by another source, allowing a two-step world interaction. Zippleback can ignite gas from any source within ±16 horizontal and ±8 vertical, bypassing the usual bond and charge gates. [05 §2 Injury, 06 §§3–5 · GasIgniteAbility.java:71]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath only).
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A defensive secretion has a dinosaur analogue in spit, but no planned species creates combustible gas clouds.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A defensive secretion has a dinosaur analogue in spit, but no planned species creates combustible gas clouds.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s55"></a>

### S55. Flash blast and emergency retreat

- **Rows:** 335–336 (2).
- **What it is:** A Fury can deliver a flash strike as an escape response, distinct from normal directional projectile fire. Night Fury's flash strikes for eight within two blocks and hides self and rider for 100 ticks with a 6000-tick cooldown. [05 §2 Injury, 06 §§3–5 · LightningStrikeAbility.java:59 · 05 §2 Injury, 06 §§3–5 · LightningStrikeAbility.java:81, NightfuryEntity.java:79]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** D523/F2.6: stand or retreat is rechecked every 20 ticks of a fight with current health; a fighter below 30 % health breaks off when its opponent is above it; the Brachiosaurus, a guarding parent and an animal with no way out fight on (engineering-backlog 8329).
- **Verdict on merit:** Same. Both break off a losing fight on low health, with different triggers: D523 rechecks every 20 ticks and a fighter below 30 % health retreats from a stronger opponent, while the Night Fury escapes behind a flash on a 6,000-tick cooldown. The flash, blast and invisibility themselves have no dinosaur use.
- **Ruling in the way:** none. Keep the flash, blast and invisibility out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — The flash strike (8 damage within 2 blocks) and 100 ticks of invisibility: no planned dinosaur has an organ that flashes, and an animal that turns invisible would vanish from a keeper's view in its own paddock.
  - **b. Already in the plan** — D523 (engineering-backlog 8329): a health-checked stand-or-retreat test every 20 ticks of a fight, a break-off below 30 % health against a stronger opponent, and three fight-on exceptions. This covers the low-health escape only.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s56"></a>

### S56. Lightning shield and conductive beam

- **Rows:** 305, 337–338, 1746 (4).
- **What it is:** Skrill’s shield is a timed, weather-sensitive ability, with a separate beam presentation along a moving carrier. Skrill’s 200-tick lightning shield opens with eight area damage within eight blocks, reduces incoming damage to 15 percent, retaliates for four and has a 2400-tick cooldown. [05 §2 Injury, 06 §§3–5 · LightningShieldAbility.java:103]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A horn or plated body offers physical defence, but none can sustain an electric shield or aim a lightning beam.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A horn or plated body offers physical defence, but none can sustain an electric shield or aim a lightning beam.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s57"></a>

### S57. Digesting stone into a trade material

- **Rows:** 340, 696 (2).
- **What it is:** A tame Gronckle can digest a particular mineral input and produce an item. Its branded iron material has no further working use in the studied build. A tamed Gronckle digests six dripstone, four sandstone, two raw iron blocks and two magma blocks for 6000 ticks into 2–4 Gronckle Iron. [05 §2 Injury, 06 §§3–5 · GronckleEntity.java:82, GronckleIronRecipe.java:12 · 06 §§1–4 · ModItems.java:142, recipe/viking_anvil.json:result]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. Swallowing gastroliths is a feeding analogue, but it cannot supply a keeper with worked iron.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Swallowing gastroliths is a feeding analogue, but it cannot supply a keeper with worked iron.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s58"></a>

### S58. Delayed pack alarm

- **Rows:** 341 (1).
- **What it is:** A jumping Speed Stinger delays a pending call until it lands. A Speed Stinger delays its call until landing from a hop. [05 §2 Injury, 06 §§3–5 · SpeedStingerEntity.java:35]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Gap (Nublar has nothing for it). A jumping Speed Stinger holds its pending call and plays it on landing, so the call clip never starts in mid-air; Nublar plays calls at once and has no hold for an airborne animal. Herd alarms and shared flight (P8) are separate and stay immediate.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 coordinates pack roles and F2.3 separates the raptor pack call from its threat screech. P8/design D2 covers a fleeing herd’s shared direction. This covers immediate calls and shared flight only.
  - **b. Improve** — Hold a non-urgent call (contact, ambient or pack call) made while the animal is airborne until it touches the ground, and drop it after 40 ticks; alarm calls and threat screeches play at once. Package: F2.3 clips and sounds. Cost at 100 animals: One held call per airborne animal, cleared on landing — no work for grounded animals.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s59"></a>

### S59. Grabbing prey, grip stance and load attachment

- **Rows:** 342–344, 347, 349–350, 358–360, 365–366, 782, 841, 847, 852, 864, 888, 1169, 1175–1176, 1182, 1193, 1654–1666, 1823, 1851, 1854, 3254–3277 (62).
- **What it is:** Grip requires two contacts, a fitting victim and eligible controller state — held bodies follow the attachment instead of continuing ordinary motion. Both contact points must reach a target across the swept path between the previous and current grip origins. [05 §§1–2 Grip, 06 §5 · GripReach.java:37; LimbReachComponent.java:34; 06 §9 BoD 1.4, 2026-10-27 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:208, GripState.java:4 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:387]
- **In the paper today:** L3.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. Checking two contact points avoids prey visibly attaching through a jaw or across a gap.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Later** — D532 prey handling. Use L3 for the two required contacts and mass cutoff — retain idle, reaching and holding as three separate states and release immediately when the attachment ceases to be valid.
  - **b. Needs art** — The first chosen action (grab, shake, throw or carry) waits for its artist-made contact clip (D516, D532), and also for a prey-hold pose and jaw or foot grip locators on the first approved carrier. None has an Art list entry; physical prey attachment waits for them.
- **Cost and risk:** At most 50 disjoint pairs for 100 animals — evaluate the two contacts on acquisition and update only actual attachments. Send the change of holder, validate mass server-side and reject stale victims.

<a id="s60"></a>

### S60. Restoring an interrupted carry

- **Rows:** 352 (1).
- **What it is:** The saved carry record can bind the original living target on reload when both entities are present and remain in reach. This determines whether an interrupted capture resumes without another pickup. An unloaded non-player captive can reconnect by UUID when both load alive and still within reach. [05 §§1–2 Grip, 06 §5 · GripComponent.java:208]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. A chunk boundary must not clone prey or leave a missing animal immobilized.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Later** — D532 prey handling. Keep a pending captive UUID while the captive is not loaded; rebind when both are loaded alive and in reach; clear it only when the captive is found dead, gone or out of reach. Test both load orders (holder first, captive first) without forcing either chunk to load.
- **Cost and risk:** One UUID match when both entities are available, at most 50 disjoint pairs for 100 animals. Clear broken references and avoid causing a missing chunk to load.

<a id="s61"></a>

### S61. Capturing players and escape QTE

- **Rows:** 348, 353–355, 714, 793, 842, 1187, 1192, 1780 (10).
- **What it is:** An enabled server can allow a grabbed player to enter a directional escape sequence — mistakes reset progress and completion releases the captive. Escape generates max(3,round((3+2×holder weight ordinal)×size)) random directions and buffers at most eight inputs. [05 §§1–2 Grip, 06 §5 · GripComponent.java:411 · 05 §§1–2 Grip, 06 §5 · GripComponent.java:477 · 05 §§1–2 Grip, 06 §5 · ArrowSequenceQte.java:55, GripComponent.java:532]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** D532 candidate (engineering-backlog 7304): a predator that grabs, shakes or throws prey, or carries a carcass or a player in its jaws; each needs an artist-made contact clip (D516), and no species has one.
- **Verdict on merit:** Theirs better. FAUNA ships a working hold with a way out: a grabbed player escapes, and the same player cannot be re-grabbed at once (GripComponent.java:401-402); Nublar keeps carrying a player only as a D532 candidate with no hold, release or re-grab rule.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Not for Nublar** — The forced directional key sequence: it takes control from a grabbed visitor and turns a dinosaur attack into a button test.
  - **b. Later** — D532 prey handling. If carrying a player is chosen, release the player onto a safe spot after a set time or when the holder is hurt, and block a re-grab of the same player for a set time.
  - **c. Needs art** — The jaw-carry contact clip for the chosen carrier (D516); the Art list has none.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s62"></a>

### S62. Catching a falling owner

- **Rows:** 175, 356, 361 (3).
- **What it is:** A sufficiently bonded animal can intercept its falling owner through a specialised catch that bypasses some ordinary acquisition rules. Level 9 permits a capable dragon to catch its falling owner. [05 §2 Taming, 06 §5 · fauna/species/nightfury.json:drives.gates · 05 §§1–2 Grip, 06 §5 · GripComponent.java:295]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A later riding mount might soften its landing, but automatic midair keeper rescue has no park requirement.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A later riding mount might soften its landing, but automatic midair keeper rescue has no park requirement.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s63"></a>

### S63. Grabbing moving structures and optional Sable physics

- **Rows:** 357, 363, 849, 1191, 1206–1207 (6).
- **What it is:** The optional moving-deck bridge has coordinate, mass and collision support but this build has no live path that acquires a deck as prey. The optional moving-deck grab has no live acquisition path in this build. [05 §§1–2 Grip, 06 §5 · GripComponent.java:615; Decks.java:10 · 05 §§1–2 Grip; 06 §5 escape · GripRules.java:79]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. Dinosaurs could step onto a transport deck, but lifting or seizing an entire moving vehicle is a different job.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Dinosaurs could step onto a transport deck, but lifting or seizing an entire moving vehicle is a different job.
- **Cost and risk:** For 100 animals, at most 50 disjoint carrier/victim pairs need joint updates — unpaired animals need no solve. Sync attachment changes, validate both UUIDs and clear stale or duplicated holds.

<a id="s64"></a>

### S64. Plush enrichment toys, recipes and play physics

- **Rows:** 367, 370–371, 388, 407–411, 642–656, 701–710, 751, 1119, 1876 (37).
- **What it is:** Placeable plushes have species skins and crafting recipes. Once placed they bounce, slide, squeak, can be dyed or retrieved, and can attract an animal as a play target. Collisions above .12 reflect velocity by toy restitution and above .4 can squeak. [06 §§1–4 · PlushItem.java:32; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1–4 · PlushEntity.java:181 · 06 §§1–4 · PlushEntity.java:357; PlushRenderer.java:27; PlushTints.java:20; PlushSkins.java:21]
- **In the paper today:** §3.1 unnumbered art deferral: “toys for young animals” · N9 (ball for a lone juvenile, when art exists).
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Theirs better. BoD ships placeable toys that bounce, slide and squeak and draw an animal to play; N9 wants a ball for a lone juvenile but only once its model and sprite exist, so Nublar has no working toy.
- **Ruling in the way:** N9 (lead, 2026-12-08) wants a ball for a lone juvenile once its model and sprite exist. Keep the art gate.
- **Proposals:**
  - **a. Decision** — Decided N9 (lead, 2026-12-08): a ball for a lone juvenile is wanted, later, when its art exists; the ball model and sprite go on the art list as a need. Trial scope: one lone juvenile and one claimed ball, with no hunger, trust or stress payout. Package: F2.5 social play.
  - **b. Needs art** — A ball for a lone juvenile, with a placed entity model and an item sprite (N9's art need) — the Art list has no enrichment-ball entry yet. The trial waits for both.
- **Cost and risk:** Cost depends on active toy bodies and local play candidates. A single ball should not prompt 100 path searches — synchronize its motion, and remove its entity before returning the item.

<a id="s65"></a>

### S65. Applying, washing and fading animal paint

- **Rows:** 372–387, 389–404, 578–583, 870, 1118, 1789, 1862, 1908, 1981 (44).
- **What it is:** Normal and luminous paintballs mark an individual without changing its inherited skin. Water, a sponge and expiry remove the marks through separate paths. Paintballs stack to 16 and launch at speed 1.5, marking an individual with dye colour distinct from the genotype. [06 §§4–6 · PaintballItem.java:33, PaintballEntity.java:36; 06 §9 BoD 1.4.2, 2026-11-18 · 05 §2 Other care, 06 §4 · PaintComponent.java:94, paint/paint.json:washes.ticks · 06 §§4–6 · WashingInteractionHandler.java:19; Washable.java:7]
- **In the paper today:** N19 (owner-applied washable mark).
- **What Nublar has for the same job:** N19 (lead, 2026-12-08) approves an owner-applied washable mark in F2.6 that does not touch DNA and wears off; the overlay and applicator are new art. Nothing is designed yet.
- **Verdict on merit:** Theirs better. BoD ships a working mark — paintballs colour an animal apart from its genes, and water, a sponge or expiry remove it; N19 approves the same idea for Nublar, but its design and art do not exist yet.
- **Ruling in the way:** none. N19 puts the mark in F2.6; tracking and through-wall Glowing stay with the tracking beacon backlog.
- **Proposals:**
  - **a. Decision** — Decided N19 (lead, 2026-12-08): an owner can put a washable mark on an animal that does not touch its DNA and wears off; the mark overlay and applicator are new art. Package: F2.6.
  - **b. Needs art** — A removable animal paint-mark overlay and applicator item sprite for the pilot species (N19's art need). Neither is an animal-paint asset on the Art list — the marking trial waits for both.
  - **c. Later** — Tracking beacon backlog. Keep the mark's visibility, duration and who may apply it apart from tracking and Glowing: the source's luminous paint also makes the animal glow through walls for 72,000 ticks and adds it to a tracking list (glow_paint.json:3-6), which belongs with the beacon design, not the N19 mark.
- **Cost and risk:** At most one active colour/expiry per marked animal, up to 100 records here. Send mark changes to observers and reject non-owner repainting under the proposed keeper rule.

<a id="s66"></a>

### S66. Painter-owned tracking records

- **Rows:** 584–586, 1740–1741 (5).
- **What it is:** Each painter has a list of marked individuals and last sightings — expiry and repainting reconcile per-observer records with the shared mark. A painter can track up to 32 animals excluding their own tames, with one shared mark per animal and separate painter membership. [06 §§4–6 · PaintMarks.java:15, PaintComponent.java:72 · 06 §§4–6 · PaintMarks.java:23 · 06 §§4–6 · PaintMarks.java:68]
- **In the paper today:** L4 (pin display only) · N19 (owner mark).
- **What Nublar has for the same job:** Tracking beacon backlog L4. The planned compass row can show distance for up to six pinned animals.
- **Verdict on merit:** Theirs better. A dated last sighting is more useful than a magically current location when an animal leaves simulation.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. Under N19 only the owner marks an animal, while BoD tracks only animals the painter does not own; a dated last sighting shown to other keepers needs its own rule for who may see the owner's marked animals. Compare the reference 32 tracked animals per painter with L4’s six displayed pins, and show an age for an unloaded last sighting.
- **Cost and risk:** The source permits 32 entries per painter. For five keepers that is at most 160 personal entries — send authorized last sightings and never load an absent animal to answer a page.

<a id="s67"></a>

### S67. Six map pins and distance strip

- **Rows:** 587–588, 759–762, 1739, 3373 (8).
- **What it is:** Owners or painters can pin an animal to a compass strip — the server sends positions and the client chooses where to draw the strip. Pins cap at six owned or tracked animals and show compass direction and distance in 112×30 rows. [06 §§4–6 · PinnedHud.java:26, PinnedPlacesMessage.java:138; 06 §9 BoD 1.4.2, 2026-11-18 · 06 §§1,6 · PinnedPlacesMessage.java:37, PinnedPlacesMessage.java:48; ClientPins.java:17]
- **In the paper today:** L4.
- **What Nublar has for the same job:** Tracking beacon backlog L4: the source's six-entry pin list and compass row with distance, kept as a reference for a beacon that is not designed (engineering-backlog 7285).
- **Verdict on merit:** Theirs better. BoD ships a working compass strip with six pinned animals, direction and distance; L4 only keeps that six-entry list as a reference for a backlog beacon, with no rule for who may see a pin or how a stale position shows.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. L4 keeps six pins as a reference only. Preserve one owner-scoped entry per target UUID; who may see a pin, how a target in another dimension shows and how old a sighting may be are set in the beacon design.
- **Cost and risk:** At most six positions per player per update — five pinning players receive up to 30. The server verifies list ownership and no full-herd snapshot is needed.

<a id="s68"></a>

### S68. Saddle, chest and mounted inventory

- **Rows:** 170, 591–595, 783, 866, 1858–1859 (10).
- **What it is:** Hand-fitting a chest is owner- and bond-gated, while the mounted inventory path checks the rider and can bypass the hand route. A capable animal has equipment and an optional cargo inventory. Level 5 permits fitting a chest to a rideable tame by hand. [05 §2 Taming, 06 §5 · SaddleInteractionHandler.java:31 · 06 §§4–6 · OpenDragonGUIMessage.java:23 · 06 §§4–6 · DragonInventoryMenu.java:45]
- **In the paper today:** L1 (mounts only) · N33 (mount storage decided with riding) · verdict row: “Server authority. Does a command to a tamed animal check its owner?”
- **What Nublar has for the same job:** Planned F2.7 quirk: a tame animal with the llama-derived item-carrying gene carries a few items for its owner, like a llama with a chest (feature-specs 2319; engineering-backlog 5786); the slot count and mounted access are not set. F2.6 has owner handling and D487 defers mounted gear. There is no saddle or mounted inventory.
- **Verdict on merit:** Theirs better. BoD gives a rideable tame a saddle slot and a cargo inventory of set size, opened by hand by its owner or from the saddle by its rider; Nublar's planned item-carrying quirk gives a gene-carrying tame a few owner slots with no set count and no mounted access.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Check that only the current owner can change the single saddle slot; keep saddle access and any panniers with N33 (mount storage decided with riding); review the reference 17-slot screen only if mounted cargo is proposed.
  - **b. Already in the plan** — F2.7 item-carrying quirk (feature-specs 2319; engineering-backlog 5786): a tame animal with the llama-derived gene carries a few items for its owner. This covers owner cargo only; the slot count is not set.
- **Cost and risk:** One 17-slot screen per actual viewer. Server-side ownership and rider checks are needed on every mutation to prevent a passenger or other client opening another keeper’s inventory.

<a id="s69"></a>

### S69. Advancements and event criteria

- **Rows:** 413–437, 697, 1105, 1512–1514, 1920 (31).
- **What it is:** The advancement tree listens for meetings, kills, trust, chapter progress, diets and other milestones — criteria can restrict species, class or favourite foods. Earn kill on sight when you bring one species chapter to 75 percent. [06 §4 Advancements · advancement/bad_omen.json:criteria · 06 §4 Advancements · advancement/kill_on_sight.json:criteria · 06 §§1–4,8 · DragonTrigger.java:27; ModAdvancementTriggers.java:8]
- **In the paper today:** B1, design D9 (observation) · P19/design D13 (first fossil).
- **What Nublar has for the same job:** Planned D493 (engineering-backlog 8285): three advancements per species — first hatched, first raised to adult and first tamed; F1.12 advancements pop up at each step of the lab chain (feature-specs 1478–1480). B1/design D9 approves a fourth per-species advancement, a completed tablet page, only with the later tablet.
- **Verdict on merit:** Theirs better. BoD's tree listens for meetings, kills, trust, chapter progress, diets and favourite foods, with criteria by species or class; Nublar has D493's three milestones per species plus the F1.12 lab chain.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D493 specifies three milestones per species (first hatched, first raised to adult, first tamed) and F1.12 the lab-chain advancements. This covers those milestones only.
  - **b. Later** — Tablet (B1/design D9). Completing a species page is a fourth advancement per species, approved only with the tablet.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

<a id="s70"></a>

### S70. Recipe discovery and locked-crafting enforcement

- **Rows:** 438–448, 1106, 1120, 1170–1171 (15).
- **What it is:** Recipe criteria unlock individual craftables — both the ordinary crafting screen and automated crafter have hooks to enforce restrictions. Unlock the ball plush recipe when you acquire leather. [06 §4 Recipe unlocks · advancement/recipes/ball_plush.json:criteria · 05 §1 Mixins · CrafterLockedRecipeMixin.java:16 · 05 §1 Mixins · CraftingLockedRecipeMixin.java:14]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F1.12/D78: the recipe book unlocks the lab parts when the player picks up the first fossil or amber (feature-specs 1482). F1.1–F1.9 use fossil, DNA and machine inputs to gate the route to an animal. Nothing blocks crafting a recipe before it is unlocked.
- **Verdict on merit:** Theirs better. Both unlock recipes by a milestone, but BoD also blocks a locked recipe at the crafting grid and in the automated crafter; Nublar's unlock only shows the recipe in the book.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F1.12/D78: the recipe book unlocks the lab parts at the first fossil or amber, and F1.1–F1.9 gate animal production on fossils, sequenced DNA, an egg and incubation. This covers recipe discovery only. Do not gate ordinary crafting on keeper bond milestones.
  - **b. Decision** — Decided N73 (lead, 2026-12-09): Keep. A lab recipe works whenever its materials are there; the recipe book only shows it later. Asked as: Should a lab recipe work before the player has unlocked it? Today: the recipe book shows lab-part recipes at the first fossil or amber (feature-specs 1482); a valid recipe crafts by hand or in a crafter whether or not the book shows it. Options: the unlock shows the recipe only; crafting by hand and in a crafter is blocked until the unlock. Recommendation: keep the unlock as display only — blocking needs a crafting-grid hook and a crafter hook on both loaders, and the lab parts are already gated by their own materials (D78). Package: F1.12 recipes.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s71"></a>

### S71. Viking anvil workstation

- **Rows:** 412, 460, 693 (3).
- **What it is:** The Viking anvil is a crafted, placeable job-site block and has a matching block drop. Its job-site role is separate from the resident’s stock. A strength-5, blast-resistance-1200 Viking Anvil acts as a job site for the Hooligan profession. [06 §§1–4 · VikingAnvilBlock.java:12, ModVillagers.java:17; Trades.java:7; TradesImpl.java:8 · 06 §4 Recipes · recipe/viking_anvil.json:pattern · 06 §4 Loot · loot_table/blocks/viking_anvil.json:pools]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. The paleontologist can work at an existing lab machine without a second anvil block.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — The paleontologist can work at an existing lab machine without a second anvil block.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s72"></a>

### S72. Generated chest contents and animal loot tables

- **Rows:** 461–476, 1116 (17).
- **What it is:** Chest tables supply themed scale and food pools. A table needs a referencing chest to affect a player — the existence of a JSON table alone does not place loot. The boulder roost chest pool main rolls 1 time(s) for 4–8 gronckle scales if a chest references the table. [06 §4 Loot · loot_table/chests/boulder_roost.json:pools.0 · 06 §4 Loot · loot_table/chests/strike_roost.json:pools.1]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils. Each digsite chest names its own loot table, fossils join vanilla loot through an inject pool scaled by `worldgen.chest_fossil_percent` (100), and no table's contents or roll counts are set yet (engineering-backlog 6633–6642).
- **Verdict on merit:** Theirs better. BoD ships chest tables with set contents and roll ranges (the boulder roost rolls 4–8 Gronckle scales once); Nublar's F4.1 names a loot table per digsite chest but sets no contents or roll counts. Animal drops are a separate matter (G143).
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1 (engineering-backlog 6633–6642) names a loot table for each digsite chest and adds fossils to vanilla loot through inject pools. This covers named tables only.
  - **b. Improve** — Set each digsite chest table's roll count and contents (fossils, amber, tools, food) as start values tuned in playtest, and test that a generated chest rolls inside them. Package: F4.1 digsites. Cost at 100 animals: Structure generation only — zero work for animals.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s73"></a>

### S73. Roost structures, pool pieces and processors

- **Rows:** 487–501, 694, 1127, 1888–1892, 1901–1905 (27).
- **What it is:** Roost archetypes have biome filters and weighted placement — markers and dressed templates make the chosen site recognizable in the world. The roost barrens jigsaw structure uses size 1, start-height offset 0 with WORLD_SURFACE_WG, beard_thin terrain adaptation and maximum distance 80. [06 §4 Structures · worldgen/structure/roost_barrens.json:start_height · 06 §4 Structures · worldgen/template_pool/roost_cave.json:elements · 06 §§1–4 · DragonSpawnProcessor.java:37; ModStructureProcessors.java:9]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (homes only).
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils. Digsites are data-only jigsaw structures: depth 3 to 4, heightmap WORLD_SURFACE_WG, terrain adaptation beard_thin, spacing 42 and separation 28, optional pieces from pools with an empty fallback, and paleontologists and golems at marker spots (engineering-backlog 6633–6641).
- **Verdict on merit:** Same. Both assemble sites from jigsaw pools on WORLD_SURFACE_WG with beard_thin terrain adaptation and marker spots, and F4.1 sets depth, spacing and an empty fallback for optional pieces. What the site holds differs: a fossil deposit, not a live adult.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Already in the plan** — F4.1 (feature-specs 3862–3866; engineering-backlog 6633–6641) plans jigsaw digsites with pools, an empty fallback and markers, and a paleontologist lab house in villages (feature-specs 3880). The fossil deposit at the end is a separate park-specific choice.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

<a id="s74"></a>

### S74. Explorer maps and destination tags

- **Rows:** 507–512, 1125, 1900, 1983 (9).
- **What it is:** An explorer map resolves a particular roost structure tag, letting a trader direct a visitor to a known destination. The cliff roost map is consumed on success to create a vanilla map with a red X using search radius 200. The Strike map has no matching destination tag, trader or creative entry and is unreachable. [06 §4 Items · ModItems.java:58, DragonRoostMapItem.java:63 · 06 §4 Items · ModItems.java:99, DragonRoostMapItem.java:63 · 05 §§1–2; 06 §1 implementation map · DragonRoostMapTrade.java:13; FixedTrade.java:11]
- **In the paper today:** P19, design D13.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Same. A map to the next digsite extends the fossil hunt through familiar map mechanics.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, “Paleontologist trades,” already sells digsite maps — P19/design D13 uses the existing maps on the first-fossil visit.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s75"></a>

### S75. First milestone visit and wandering trader stock

- **Rows:** 513–525, 687–692 (19).
- **What it is:** A first iron milestone can introduce the Drifter — later attempts use a separate timed roll. He leaves after a limited stay and offers food, equipment and maps. First iron unlocks a Drifter attempt per player, sampling up to ten ground sites with independent offsets −48 to +47 in each horizontal axis. [06 §§1–4 · DrifterSpawnHandler.java:54, DrifterSpawnHandler.java:115; FixedTrade.java:11 · 06 §§1–4 · DrifterSpawnHandler.java:74 · 06 §§1–4 · DrifterSpawnHandler.java:139]
- **In the paper today:** P19, design D13.
- **What Nublar has for the same job:** Planned F4.1 (feature-specs 3877–3890): a resident paleontologist and map stock. P19/design D13 (lead, 2026-12-08) approves one visit after a player's first fossil, for F4.1 and F1.12, offering only maps whose destination exists; it is not yet in the plan.
- **Verdict on merit:** Theirs better. BoD ships a visit triggered by a player's first iron, with a limited stay and maps; Nublar's counterpart, P19/design D13's one-time paleontologist visit after the first fossil, is approved but not yet in the plan.
- **Ruling in the way:** P19/design D13 limits the first-fossil visit to one and to existing digsite maps. Keep the single visit — it teaches map trading without an unlimited source of travelling suppliers.
- **Proposals:**
  - **a. Already in the plan** — F4.1 plans the resident paleontologist and map stock. This covers map stock and resident traders only; P19/design D13 is the separate one-time visit, approved for F4.1 and F1.12 and not yet in the plan.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s76"></a>

### S76. Resident villager profession and levelled trades

- **Rows:** 526–535 (10).
- **What it is:** A resident Hooligan unlocks different goods and increasingly specialized roost maps through five profession levels. A level 1 Hooligan sells a book for one iron. [06 §4 Trades · ModForgeEvents.java:26 · 06 §4 Trades · ModForgeEvents.java:32 · 06 §4 Trades · ModForgeEvents.java:56]
- **In the paper today:** P19, design D13 (visitor trade subset).
- **What Nublar has for the same job:** Planned F4.1 uses a paleontologist, a lab-machine workstation and mapped digsite offers. P19/design D13 approves a separate maps-only introductory visit after the first fossil.
- **Verdict on merit:** Same. Both have a resident villager with five profession levels and repeat trades that include maps; Nublar's planned paleontologist adds fossil and amber trades and takes any of the four lab machines as its workstation (engineering-backlog 6644–6655), which fits the park rather than doing the trading job better.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1, feature-specs 3877–3934 and engineering-backlog 6644–6655, specifies the resident paleontologist, its lab-machine workstation and digsite-map trades — planned, not built.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s77"></a>

### S77. Observer-specific field discovery and completion

- **Rows:** 538–549, 567–568, 744, 1515, 1732, 1735–1736, 1798, 3252, 3370 (22).
- **What it is:** Each observer learns separate facts from actual encounters and actions, with unknown rumours, completion percentages and unread markers. Variant discovery can progress separately from the base species. Meeting within 32 blocks grants an encounter even without a look test. [06 §§1,2,6 · EncounterDetectionSystem.java:11; companion design D9 · 06 §§1,2,6 · AskReading.java:139, DragonBase.java:144 · 06 §§1,2,6 · Lore.java:190; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** B1, design D9 · verdict row: “Progression. Does a player unlock species facts by watching?”
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. BoD records witnessed actions and nearness per observer, tracks variants apart from the base species and marks unread entries; D9's per-player facts cover witnessed actions but track no variants and have no unread marker.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet backlog. Use B1/design D9 for player-specific evidence and the fourth advancement — do not issue a second design for the same discovery rules.
  - **b. Needs art** — The animated in-hand tablet model required by B1/design D9 is a condition of accepting the tablet only; event recording and fact logic can be built when their own dependencies exist. The Art list names tablet sprites (Not in Beta) but no animated model.
  - **c. Later** — Tablet backlog (B1/design D9). Track variant facts (skin sets, morphs seen) apart from the base species; the unread marker is S81a.
- **Cost and risk:** Polling all 100 animals against five visitors would examine 500 pairs per pass. Deliver qualified observation events to actual observers — persist each newly discovered fact once.

<a id="s78"></a>

### S78. Guide index and species-page types

- **Rows:** 536, 550, 552–556, 1088, 1092, 1521, 1758, 3371–3372 (13).
- **What it is:** The class index leads to identity, diet, habitat and nature spreads. Unknown sections use rumour text and pack data can supply the species account. The index links classes, owned animals, tracked marks and manual with a font switch. Tidal has no eligible shipped species and its chapter is omitted [BookManager.java:97-104; ClassProgress.java:33-55]. [06 §§1,2,6 · IndexSpread.java:48 · 06 §§1,2,6 · SpeciesFacts.java:153, FoodIcon.java:8 · 05 §§1–2; 06 §§2–6 · SpeciesFacts.java:153; Lore.java:56]
- **In the paper today:** B1, design D9, L5.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. BoD ships identity, diet, habitat and nature spreads per species plus pages for seen variants; Nublar shares pages built from species data (L5, D9), but D9's fact catalogue has no variant or nature page and the tablet is later.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet B1. Use L5’s shared species data to populate diet, habitat and behaviour on one species page before templating additional species.
  - **b. Decision** — Decided N74 (lead, 2026-12-09): Yes. The tablet guide gets one variant page per species, listing the skin sets and morphs the player has seen. No separate nature page. Asked as: Should the tablet guide have a variant page and a nature page per species beside D9's fact list? Today: D9 builds per-player facts (met, eats, refuses, sleeps, warns, alarm, group, hunts, calms, hatch) on one species page; nothing shows the skin sets or morphs a player has seen. Options: facts only; add a variant page; add a nature page. Recommendation: one variant page per species listing the skin sets and morphs the player has seen; no separate nature page, since D9's behaviour facts already cover it. Package: Tablet backlog.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

<a id="s79"></a>

### S79. Individual profiles and park roster

- **Rows:** 537, 557–559, 561–562, 596–597, 1737–1738, 1788, 3105 (12).
- **What it is:** The personal animal index opens individual condition, direction, bond and relationship details — an ownership check also gates the equipment query. The My Dragons index paginates owned animals ten per spread with bond word and pin. [06 §§1,2,6 · DragonListSpread.java:27; ClientDragonRegistry.java:7; DragonRegistryEntry.java:12; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1,2,6 · DragonPageSpread.java:495, BookCompass.java:10; ClientDragonPages.java:13 · 06 §§4–6 · OpenDragonGUIFromBookMessage.java:30, RenameDragonMessage.java:40]
- **In the paper today:** B2 · 3.5 Relationship history page for an owned animal.
- **What Nublar has for the same job:** Approved tablet backlog B2 (lead, 2026-12-08): a list of the player's park animals with mood, worst needs, wound state and place. What counts as the player's park, who may view it and how an animal in an unloaded chunk shows are decided with the tablet.
- **Verdict on merit:** Theirs better. BoD opens a dossier for each owned animal — condition, direction, bond and relationships, live or last seen — gated by owner; B2 approves a park list but leaves membership, viewing permission and offline location undecided.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet B2. B2 carries the whole-park register; its membership, viewing permission and offline-location rules are set in the tablet design. Test one park containing 100 animals, including two owners and at least one animal in an unloaded chunk.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

<a id="s80"></a>

### S80. Private species, variant and individual notes

- **Rows:** 563–566 (4).
- **What it is:** Free text is stored separately for species, variants and individual UUIDs. Editing transmits bounded text from the current observer. A notes message reads at most 100 pages of 1024 characters each. [06 §§1,2,6 · NotesSpread.java:10, SaveNotesMessage.java:13; 06 §9 BoD 1.4, 2026-10-27 · 06 §§1,2,6 · DragonNotesSpread.java:8, SaveNotesMessage.java:13; NotesPad.java:13 · 06 §§1,2,6 · SaveNotesMessage.java:13]
- **In the paper today:** N20 (private notes per animal and per species).
- **What Nublar has for the same job:** B1/design D9 approves the later per-player observed-fact guide and B2 the park roster. N20 (lead, 2026-12-08) adds private tablet notes of up to 512 characters per animal and per species; nothing is designed yet.
- **Verdict on merit:** Theirs better. BoD ships free-text notes per species, per variant and per individual, sent as bounded text by the observer; N20 approves notes per animal and per species for the later tablet, with no design yet and no variant notes.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Decision** — Decided N20 (lead, 2026-12-08): the tablet holds private notes of up to 512 characters, per animal and per species. Notes per variant are outside that answer. Package: Tablet backlog.
  - **b. Later** — Tablet backlog. Prototype N20 with one 512-character individual note and one species note, and two players editing their own notes about the same animal; a separate variant notebook is not part of N20.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

<a id="s81"></a>

### S81. Guide presentation and readable font

- **Rows:** 569–573, 589–590, 743, 763–766, 1093, 1733–1734, 1765, 3102 (17).
- **What it is:** Page turns, layered paper, discovery strips and a first-use hint communicate progress — an optional readable typeface and development layout tools alter presentation. A page slides across the 384×256 book during navigation. [06 §§1,2,6 · BookOfDragonsScreen.java:19, PageTurnLesson.java:13; BookDepth.java:18; PageTurn.java:25; PageTurnGlow.java:23 · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · BookText.java:25]
- **In the paper today:** B1, design D9, L5.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. Readable type and unread markers help a keeper consult the guide in the field.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Improve** — Give the tablet a readable-font option and show an unread mark only when at least one previously unknown fact is recorded. Package: Tablet backlog. Cost at 100 animals: Local font selection and one changed observer entry per new fact — no park-wide updates.
  - **b. Later** — Tablet backlog. Carry B1/D9 and L5. Test the guide at two GUI scales and in readable type with every fact still undiscovered.
- **Cost and risk:** At 100 animals dispatch observed events or a requested page, never a full animal-by-player poll every tick. The client draws the open page — store per-player records and validate ownership and text length.

<a id="s82"></a>

### S82. Persistent animal-to-animal relationships

- **Rows:** 577, 1451, 1781, 1790–1791, 2674–2675, 2678–2679, 2682–2683, 2686–2687, 2690–2691, 2694–2696, 2698–2700, 2703–2704, 2707–2708, 2711–2712, 2715–2734, 3103–3104 (49).
- **What it is:** Live, recent and long-term relation records have separate caps and forgetting rules. Conflicting copies and crowds have caused lost relationships in multiplayer. The release's memory settings keep 32 recent non-visible records and up to 100 long-term records from familiarity .2 after 48000 ticks away. [06 §§1,2,6 · assets/book/rider_manual.json:peace · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · MemorySheet.java:7; SocialBook.java:172; 06 §9 BoD 1.4.2, 2026-11-18; fauna/mind.json:memory · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · SocialBook.java:154]
- **In the paper today:** verdict row: “Does an animal know other animals as individuals, with a graded relation?” · 3.5 Relationship history page for an owned animal.
- **What Nublar has for the same job:** Built Dinosaur saves family and mate UUIDs (Dinosaur.java:169-170) and has group and leader state. Planned F2.5 keeps a dominance value from size, age and the aggression gene, moved by fights for one in-game day (feature-specs 3022–3025). N8 (lead, 2026-12-08) adds one preferred companion per juvenile as a trial. The verdict table explicitly declines a general animal-to-animal affinity ledger — design D1 is separate keeper and attacker memory.
- **Verdict on merit:** Gap (Nublar has nothing for it). BoD keeps a graded record of other individuals — live, recent and long-term, with separate caps and forgetting — so an animal can remember a former rival or warm to a newcomer; Nublar saves only family and mate IDs, herd rank and a one-day fight effect, plus N8's one juvenile companion.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Already in the plan** — F2.5 stores herd membership and rank, the built entity saves family and mate UUIDs, and N8 adds one preferred companion per juvenile. This covers those narrow social links only.
  - **b. Not for Nublar** — Do not store 32 recent plus 100 long-term social rows per animal or resolve duplicates by taking the higher affinity — preserve the authoritative keeper row and the bounded group record instead.
  - **c. Decision** — Decided N40 (lead, 2026-12-09): Yes, for one day. An adult keeps its personal-space distance from its last rival for one in-game day. The memory never starts a fight. Asked as: Should an adult remember one former rival for a while after a fight? Today: a fight moves dominance for one in-game day (D524); nothing else between two animals is remembered. Options: no rival memory; one remembered rival per adult for a set time. Recommendation: each adult remembers its last rival for one in-game day after a fight and keeps its personal-space distance from it, and the memory never starts a fight; introducing a newcomer stays with N22's same-species introduction. Package: F2.5 herds.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s83"></a>

### S83. Creative spawn eggs, tab and operator tools

- **Rows:** 677–686, 698–700, 834, 1517, 1950 (16).
- **What it is:** Registered creative eggs, an operator tame stick, gene shuffle and book commands expose testing routes outside ordinary survival. An operator-level-two creative stick instantly tames, fills bond to 1000, equips a saddle and sets Stay. The debug-toggle message has no live sender in this release. [06 §§2,4 · ModItems.java:144 · 06 §§1–4 · DragonDebugTameStick.java:22 · 06 §§1–4 · GeneShuffle.java:31]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DebugStick, and a creative egg tab with one incubated egg per species and sex at 100 % DNA (CreativeTabInit.java:156-175); the mod has no spawn egg yet (HerdGameTests.java:1476-1482). F2.6 I4/design D6 plans a keeper-facing explanation of the last detection result.
- **Verdict on merit:** Theirs better. BoD's operator stick makes a known tame specimen at once (bond 1000, saddle, Stay); Nublar's creative eggs give a chosen species and sex at 100 % DNA but still hatch an untamed baby, and nothing creates a set genome or a tame adult for a test.
- **Ruling in the way:** none. The implementation detail can be settled in F1.5 Sequencer diagnostics within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Add one operator-only diagnostic that shows a preset's actual species-clamped result for the selected animal and changes nothing — the animal and the survival inventory stay as they are. Package: F1.5 Sequencer diagnostics. Cost at 100 animals: One calculation per operator request and no scanning of the other 99 animals.
  - **b. Improve** — Add an operator-only fixture command that spawns an adult of a named species with a set genome and, on request, tamed to the operator, so a test starts from a known specimen; it never enters survival inventories. Package: F2.1 Debug Stick tools. Cost at 100 animals: One spawn per command — no tick cost for the other animals.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s84"></a>

### S84. Name-triggered skins and alternate art packs

- **Rows:** 1098, 1164, 1767, 3783–3793 (14).
- **What it is:** A matching custom name selects a predefined appearance — nicknames can therefore change what a visitor sees without a genetic edit. A custom name can select a predefined species skin: the skin manager maps a species and a lower-cased custom name to a texture or a genetics preset, and the renderer reads it; this is separate from the production-disabled NBD model style switch (G156). [05 §2 Pack authoring, 06 §8 · assets/bookofdragons/nametags/_template.json:stormfly; NametagSkinManager.java:24-53; FaunaRenderer.java:728-759 · 05 §2 Pack folders; 06 §§8–9 · assets/bookofdragons/nametags/deadly_nadder.json:2-4]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Nublar better. Inherited appearances are useful in a breeding record — changing coats by renaming obscures them.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Inherited appearances are useful in a breeding record — changing coats by renaming obscures them.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s85"></a>

### S85. Wind sampling and response

- **Rows:** 101, 717–720, 724, 1144, 1208–1209, 1564–1569 (15).
- **What it is:** An optional wind provider and shared tuning control flight drift, lean, sway, membranes, attack particles and ridge lift. fullStrength sets the wind strength treated as full (default 1.15, range 0.1–3.0). [06 §7 · ModCommonConfig.java:75 · 06 §7 · ModCommonConfig.java:86 · 05 §§1–2 Physics sheet · fauna/physics.json:flight.ridge_lift]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Crosswinds give a later flyer a learnable response to weather.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Sample one wind vector per active local flight group and compare a calm run with a crosswind run before enabling drift or ridge lift.
- **Cost and risk:** Cache a local sample for nearby airborne animals with the same environment. Work follows active flight rather than 100 residents — the server owns drift, the client may add visual lean.

<a id="s86"></a>

### S86. Seat camera, perspective, springs and wall clearance

- **Rows:** 96–97, 726–742, 752, 777, 1197–1198, 1203–1204, 1752, 1766, 1945 (28).
- **What it is:** A species seat supplies the viewpoint — camera distance, saved perspective, FOV, spring behaviour and collision determine how a ride feels to the player. thirdPersonDistance sets chase distance in blocks (default 8.0, range 4.0–100.0). [06 §7 · ModClientConfig.java:72 · 06 §7 · ModClientConfig.java:116 · 06 §7 · ModClientConfig.java:138]
- **In the paper today:** L1 · verdict row: “Camera. Is a mount camera specified?”
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. BoD ships a working seat camera that restores the saved perspective and shortens zoom at walls, though it applies the rider lean outside the wall test, so the final view can end inside a wall (CameraPositionMixin.java:167-194); Nublar has only L1's note for later riding.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. L1 carries the seat and restored view as notes. Check wall clearance on the final camera position, after lean and springs, so the view never ends inside a block; evaluate optional camera springs in first and third person.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s87"></a>

### S87. Mounted instruments and configurable reticle

- **Rows:** 754–758, 784–791, 1965 (14).
- **What it is:** The mounted display replaces or suppresses vanilla bars, displays resources and abilities, and in third person draws a central reticle whose style, size and colour the player sets. A separate target-lock bracket of fixed size 20 marks a locked target [RiderHud.java:98-113]. [06 §§2,5–7 · RiderHud.java:26]
- **In the paper today:** L1 (comfort switches only).
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. A rider can read stamina and aim while keeping nearby obstructions in view.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Start with one stamina gauge for the ridden individual and a target indicator only when that animal can use an aimed action; a player-set central reticle is a separate comfort option.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s88"></a>

### S88. Rider seating and model-layer poses

- **Rows:** 1100, 1166, 1172–1174, 1188–1189 (7).
- **What it is:** Seat profiles and the renderer transform rider, cape and equipment layers on different body shapes. L1 notes that the source's player animation file holds four clips (riding idle, lean left, lean right, staff use) as a reference only. Pack authors edit seat and mounted pose offsets, timing and blending in bod/assets/bookofdragons/rider_poses (9 shipped files). [05 §2 Pack folder index · assets/bookofdragons/rider_poses/deadly_nadder.json:seat · 05 §1 Mixins · CapeLayerRiderMixin.java:17 · 05 §1 Mixins · PlayerModelRiderPoseMixin.java:18]
- **In the paper today:** L1.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. Mirrored lean and species seat offsets keep the rider attached to different body shapes.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. L1's four poses are the source's reference only; the Nublar pose set is chosen in the riding package for the three D487 species (Triceratops, Gallimimus, Brachiosaurus). Check the rider, cape and equipment mesh at the same draw transform on those species.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s89"></a>

### S89. Species voice banks, range and subtitles

- **Rows:** 803–807, 810, 814–815, 1111, 1518, 3528–3755 (238).
- **What it is:** Species map named actions to sound events, pitch, variation and audible range. Silence is an authored option, and registered samples have their own attenuation and subtitles. Authored audible distances are 20 ordinary, 48 call/roar/dive, 80 Fury dive, 24/30/36 flap and 64 whistle, independent of AI hearing radius. [05 §2 Sound · FaunaSoundHelper.java:66 · 05 §2 Sound · SoundRanges.java:27; SoundRange.java:3 · 06 §§1–4,8 · ModSounds.java:10, assets/bookofdragons/sounds.json:nightfury_idle]
- **In the paper today:** C5 (sound-marker timing only).
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Theirs better. Each of their sound events has its own audible distance (20 blocks ordinary, 48 for a call or roar, 80 for the Night Fury dive), so a roar carries farther than a step. Nublar plans loudness classes but no hearing distance per sound, and its T. rex recordings still count as placeholders (D91).
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D349–352 and D405/F2.3 specify per-species recordings, every call playing, subtitles, random pitch and volume, and the four-nearest footstep pool. They set no audible distance per sound.
  - **b. Improve** — Give each sound class its own audible distance in the sound definitions (attenuation distance), starting from the reference's 20 blocks for ordinary sounds and 48 for calls and roars, set by ear in playtest. The distance is a sound value only and never the AI hearing radius. Package: F2.3 species audio. Cost at 100 animals: Zero ticks and zero packets — one value per sound event, read by the client sound engine.
- **Cost and risk:** 100 distinct calls can coincide. D349 retains real calls while D405 pools footfalls per listener — audio decoding and mixing are client costs, without any reason to serialize a playhead.

<a id="s90"></a>

### S90. Per-animal voice gates

- **Rows:** 808–809 (2).
- **What it is:** Each animal spaces repetitions of the same call — locally generated flap sounds bypass the ordinary gate. Two animals have independent gates. A per-animal voice gate refuses a second start of the same voice key within 20 ticks, a genuine repeat included; it does not know which action started the sound. [05 §2 Sound · VoiceGate.java:7-17 · 05 §2 Sound · FaunaSoundHelper.java:83]
- **In the paper today:** nothing (C5 tests a sound marker lost after a time jump, a different fault).
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Theirs better. Their per-animal cooldown stops one call starting twice, and Nublar has no such guard. The cooldown is blunt: it also drops a deliberate repeat inside 20 ticks.
- **Ruling in the way:** D349 requires every distinct call to play. Keep distinct calls audible and deduplicate only a repeated playback of the same occurrence.
- **Proposals:**
  - **a. Improve** — Deduplicate the same animal, sound slot and action occurrence within 20 ticks while allowing a distinct deliberate call and calls by other animals. Test one replayed occurrence (it plays once) and two distinct calls of the same slot 10 ticks apart (both play). Package: F2.3 species audio. Cost at 100 animals: One lookup per attempted repeat — at most one bounded stamp per active slot and animal, with no periodic broadcast.
- **Cost and risk:** At most one bounded occurrence stamp per active sound slot per animal. A duplicate trigger sends zero new playback, but a simultaneous call from another UUID must still sound.

<a id="s91"></a>

### S91. Network routing, login projections and payload bounds

- **Rows:** 829, 877–880, 882, 1906, 1952, 3242 (9).
- **What it is:** The engine routes server messages by recipient and sends static datasets on join. Oversize serialized data warns but still travels as a whole. FAUNA requires protocol 9 and Book of Dragons separately requires protocol 7 with direction-specific codecs. [05 §2 Network · FaunaNetwork.java:115, ControlNetwork.java:34 · 05 §2 Network · NeoForgeNetwork.java:107; Channel.java:10; NetworkFactory.java:5; PacketContext.java:6; ClientPacketHandler.java:19 · 05 §2 Network · DataSync.java:40, SyncDataPacket.java:20]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built cross-loader species loading in SpeciesReloadListener (M0.P2/M0.B00) and the species snapshot SpeciesSyncPayload: on join and after `/reload` the server sends the breeding switch and one projection per species (entity type, adult height, geological period). The decode refuses more than 256 projections before it reads or allocates one (SpeciesSyncPayload.java:17-37, SpeciesProjection.java:23-31). No byte budget is measured.
- **Verdict on merit:** Same. Both send a static data snapshot to a joining player. FAUNA routes messages per recipient but only warns about an oversize set; Nublar refuses an oversize species count before it allocates.
- **Ruling in the way:** none. The implementation detail can be settled in M0.B00 cross-loader sync within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Measure the serialized size of the species snapshot at 6 and at 256 species, then set a byte limit from that measurement. Split it into chunks only if the measured size comes near the packet limit, and keep refusing an over-length declared count before allocation. Package: M0.B00 cross-loader sync. Cost at 100 animals: No periodic traffic for 100 existing animals — one snapshot per joining client.
  - **b. Later** — BH.1 performance. Measure one initial login and a simultaneous five-player rejoin at 100 animals before committing to payload sizes.
- **Cost and risk:** Login cost follows players times the static payload, not 100 ordinary entity ticks. Chunk oversized datasets and bound declared lengths before allocation — keep ownership-sensitive deltas private.

<a id="s92"></a>

### S92. Multipart restore and reported hit geometry

- **Rows:** 824, 884–887, 1181, 1216, 1777, 1813 (9).
- **What it is:** An elected renderer reports posed hit parts to the server — there are validation, stale-report and no-renderer cases. Storing and restoring an entity also tests whether a single hit-part set survives. The server elects a rider or spectator-excluding part reporter within 48 blocks and retains it to 56. [05 §2 Network · FaunaMultipartComponent.java:159, ReporterElection.java:9 · 05 §2 Network · PartReport.java:7 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · DragonBase.java:389, FaunaMultipartComponent.java:36]
- **In the paper today:** C1 · 3.5 Hit parts placed from a client’s rendered pose · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Built Dinosaur as the entity foundation. F2.1/D403 plans server-located body parts — C1 carries the one-set restore test and I8 carries protection against a repeated strike.
- **Verdict on merit:** Nublar better. Server geometry keeps collision independent of which visitor is watching the animal.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Already in the plan** — D06/F2.1 part B places section parts on the server, and D403 leaves out hitbox positions from clients; the parent is hit once for a sweep. These rules say nothing about how many part sets a restored animal has.
  - **b. Improve** — C1: an animal saved to NBT, unloaded with its chunk and added again has exactly one set of hit parts. Test it after a full chunk unload and re-add, and after an entity is stored and released by an item. Package: F2.1 hit parts. Cost at 100 animals: One part rebuild per animal on load — zero steady-state work.
- **Cost and risk:** 100 multipart residents can multiply the broad-phase array by the part count. Use server section buckets, reconstruct each set once on load and reject client pose as damage authority.

<a id="s93"></a>

### S93. Visual emitter shape, colour, geometry and seeded playback

- **Rows:** 843, 988–989, 996–1008, 1013, 1018–1024, 1035–1042, 1049–1051, 1058–1061, 1069, 1074, 1081–1087, 1481–1485, 1511, 1978–1979, 3381, 3385, 3411–3418, 3492–3499 (74).
- **What it is:** A recipe decides where, when and how many visual particles to emit. The client can reconstruct bursts from a seed and phase rather than synchronizing each particle. A visual emitter can attach to the source, the projectile or the impact point. The WD rings visual emitter is unused. [05 §2 Attack field defaults · VisualEmitter.java:15 · 05 §2 Attack field defaults · EmissionConfig.java:19 · 05 §2 Attack field defaults · BreathReplay.java:11, BreathRandom.java:7]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Theirs better. Their clients rebuild a burst from one seed and phase, so two visitors see the same impact without a packet per particle. Nublar's planned effects are drawn per client and can differ between viewers.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering. The rule does not block seeded playback, which works with ordinary client particles.
- **Proposals:**
  - **a. Not for Nublar** — A general emitter recipe language (shapes, colour ramps and geometry per attack, read from packs) adds no effect a visitor would see: the park has six species with a short, fixed list of authored effects (F2.3 effect table), each placed from the species mouth points and start values.
  - **b. Improve** — Seed the Dilophosaurus spit impact burst from the animal id and the game tick of the hit, so every client in range draws the same splash and splat with ordinary particles and no extra packet. Package: F2.3 Dino VFX with F2.6 Dilophosaurus spit. Cost at 100 animals: One seed per impact — zero work for animals that do not spit.
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

<a id="s94"></a>

### S94. Projectile motion and impact responses

- **Rows:** 984, 992, 1011, 1016, 1027, 1032, 1045, 1054, 1065, 1072, 1077, 1480, 1500–1510, 3434–3439, 3500–3509 (39).
- **What it is:** A projectile can extinguish in water, slide with friction or follow an ordered list of gravity, buoyancy, drag, ring and wind modifiers. Slide impact reflects a carrier with default bounciness .35, friction .88 and at most three bounces. The WD rings impact recipe is unreachable in shipped combat. [05 §2 Attack field defaults · ExtinguishEffect.java:16, ExtinguishImpact.java:6 · 05 §2 Attack field defaults · SlideEffect.java:16, SlideImpact.java:10 · 05 §2 Attack field defaults · GravityMod.java:11]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned D504/F2.3 draws a ragged glob in an arc. F2.6/D505 sets 1.5 blocks/tick and a 0.2 × horizontal-distance aim rise. No general modifier chain is defined.
- **Verdict on merit:** Theirs better. Predictable drop and an explicit water impact let a keeper learn how a small spit travels.
- **Ruling in the way:** none. Keep this with F2.6 Dilophosaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.6 Dilophosaurus. Test one wall impact on an identical launch, using the fixed spit damage: the glob stops at the wall face and splashes there. Defer general modifier chains unless a second projectile needs them.
  - **b. Decision** — Decided N63 (lead, 2026-12-09): It stops at the surface. A spit blob that hits water ends there with a splash. Asked as: What does a spit glob do when it crosses into water in flight? Today: F2.6 washes the spit effects off a player who goes into water (D499) but sets nothing for a glob in flight. Options: Stop at the water surface with a small splash, or continue under water with drag and a shorter range. Recommendation: Stop at the surface with a splash, so water is a clear refuge from spit and agrees with the wash rule. Package: F2.6 Dilophosaurus.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

<a id="s95"></a>

### S95. Muzzle socket and flash overlay

- **Rows:** 986, 994, 1047, 1056, 1067, 1079, 1495–1496, 3378, 3387, 3449–3454 (16).
- **What it is:** A muzzle definition names a bone and local offset and can draw a charge-dependent glow or texture at the mouth. A muzzle overlay can fade a texture or vary palette glow size from .2 to .8. [05 §2 Attack field defaults · MuzzleConfig.java:15, MuzzleAnchor.java:9 · 05 §2 Attack field defaults · MuzzleConfig.java:47]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** F2.6/D505 plans release on tick 7 of the 1.92-second spit clip when the mouth is widest, and F2.3/D504 supplies the visual glob. D500 and F2.3 keep per-species mouth points in species data, measured on the posed model: a throat point, an opening point and the mouth line (engineering-backlog 4404–4408). There is no charge glow at the mouth.
- **Verdict on merit:** Same. Both author the mouth origin of a shot: FAUNA names a bone and offset, Nublar keeps mouth points per species in species data (D500).
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Improve** — The server launch point of the spit is the species opening point scaled by the animal's growth, and the drawn glob leaves the same point. Check one mouth point at two growth sizes. D505 already specifies the tick-7 release. Package: F2.6 Dilophosaurus with F2.3 Dino VFX. Cost at 100 animals: One point transform per shot — zero work for animals that do not spit.
  - **b. Not for Nublar** — A charge glow or flash at the mouth before the spit: the glob is a dark venom (D504), and a glow would read as fire, not venom. The 1.92-second spit clip already shows that a shot is coming.
- **Cost and risk:** One socket transform per active shot among 100 animals — use the existing pose, render the effect locally and let the server choose the origin so clients cannot shoot around walls.

<a id="s96"></a>

### S96. Temporary world lighting from attacks

- **Rows:** 985, 993, 1017, 1028, 1033, 1046, 1055, 1066, 1078, 1497–1499, 3388, 3440–3448 (22).
- **What it is:** Source lights, moving projectile lights and brief impact lights place temporary light in the world. A per-level ledger limits and removes them. Dynamic light can follow source and projectile at level 15 every two ticks for four ticks, spaced two blocks with up to eight points by default. [05 §2 Attack field defaults · LightConfig.java:11 · 05 §2 Attack field defaults · LightScribe.java:27, LightLedger.java:9; LightScribeData.java:14; LightScribeEvents.java:10]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. None of the planned dinosaurs has luminous spit or a light-producing defensive display.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — None of the planned dinosaurs has luminous spit or a light-producing defensive display.
  - **b. Later** — D491 (a light flash for a fence short circuit or a lab accident, parked in the backlog). If it is taken up, a plain temporary block light serves it without a shader: a capped number of light points per level, each removed after a life of a few ticks and never saved.
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

<a id="s97"></a>

### S97. Resource-pack models, localization and atlases

- **Rows:** 1091, 1094–1097, 1099, 1102, 1138–1139, 1747, 1784, 3101 (12).
- **What it is:** Resource folders supply block states, model parents, textures, languages and atlas sources — the host resolves a namespaced visual resource before drawing. Pack authors edit block state alternatives and multipart selection in bod/assets/bookofdragons/blockstates (12 shipped files). [05 §2 Pack folder index · assets/bookofdragons/blockstates/placeable_gronckle_scales.json:multipart · 05 §2 Pack folder index · assets/bookofdragons/lang/de_de.json:advancements.bookofdragons.dragon_hunter.description · 05 §2 Pack folder index · assets/minecraft/atlases/blocks.json:sources]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Same. Ordinary resource packs can supply names and art without changing animal saves.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — Global constraints (engineering-backlog 97): all player-facing text goes through translation keys in `en_us.json`, and D352 adds subtitle keys. D362: every particle type, sound event and block has a `projectnublar:` id, and each particle type a vanilla-style definition, so resource packs retune them by id. D434/IF2: a unit test follows every model, parent and texture reference of item definitions, models and blockstates. D69 covers only the skin bake and render path.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

<a id="s98"></a>

### S98. Clip slots, layered pose and expression signals

- **Rows:** 836, 1089–1090, 1101, 1787, 1806–1808, 1828, 1837–1838, 1910, 1961–1964 (16).
- **What it is:** Shared or species-specific bindings connect an action to a clip, expression or procedural look target independently of the gameplay data. Pack authors edit bindings that associate named controller states, animation layers and events with species in bod/assets/bookofdragons/animation_bindings (11 shipped files). [05 §2 Pack folder index · assets/bookofdragons/animation_bindings/deadly_nadder.json:extends · 05 §§1–2; 06 §1 implementation map · FaunaAnimator.java:21; FaunaDispatcher.java:11 · 05 §§1–2; 06 §1 implementation map · HeadGazes.java:15; FaunaHeadTrackingSystem.java:18; HeadLookSolver.java:6; FaunaLookControl.java:6]
- **In the paper today:** verdict row: “Animation. Are masked layers and blends from the current pose specified?” · verdict row: “Can a pack rebind animation states to clips?”
- **What Nublar has for the same job:** Planned F2.3. Species clips drive footfalls and body actions, with reduced distant pose work under P20/I5/design D8.
- **Verdict on merit:** Theirs better. Named slots allow species with different clips to share the same behaviour.
- **Ruling in the way:** none. The implementation detail can be settled in F2.3 animation bindings within the stated gameplay rule.
- **Proposals:**
  - **a. Already in the plan** — F2.3 art checks (engineering-backlog 4135–4140): a missing clip logs once per species with the expected path, and a validate-on-load switch checks every clip against its model. F2.0 (engineering-backlog 3268): an idle act with a missing clip drops out of the data-defined idle pool. N16 (lead, 2026-12-08): a species file may point a named action at another existing clip of that species, and a bad name fails the file. None of these is a general multi-layer expression system.
  - **b. Improve** — Resolve each named action to a clip id once at resource reload and send an action change as that id, never as a per-tick animation string. Package: F2.3 animation bindings. Cost at 100 animals: One shared table per species on reload and one lookup per action transition at 100 animals.
- **Cost and risk:** For 100 visible animals client cost follows active clips and distance — bind slots on reload and publish transitions rather than per-frame poses. Reject missing required slots at data load.

<a id="s99"></a>

### S99. Species assembly and pack registration

- **Rows:** 1112, 1145, 1918, 1953, 1956, 1958, 2805–2814 (16).
- **What it is:** The host installs known entity types and species readers in code, then supplies profiles and species-specific resources — adding data alone does not register a new dragon entity. A host is registered in Java, with a species class, component profile, renderer wrapper and cross-registry identifiers before packs can tune it. [05 §2 Pack authoring, 06 §8 · DeadlynadderEntity.java:25, ModEntities.java:28 · 05 §1 Entity and world routes; 06 §1 · BookOfDragons.java:60; ModEntities.java:28; ModBlocks.java:17; ModItems.java:30 · 06 §§1,3,8; 05 §1 entity route · DeadlynadderEntity.java:16; DeadlyNadderRenderer.java:8; fauna/species/deadly_nadder.json:identity]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” · verdict row: “What happens to a bad species file?” · verdict row: “Entity code. Can a pack add a new creature with species data alone?”
- **What Nublar has for the same job:** Built SpeciesReloadListener and SpeciesData, M0.B00 (engineering-backlog 557–580 — species-data-reference). A common reload reads species JSON only for registered entity types: a file that names an unregistered `entity_type` is broken and the built-in file loads (SpeciesReloadListener.java:46-52). Each of the six species has its own entity class and registration (EntityInit.java:54-61). The login projection carries entity type, adult height and geological period (SpeciesProjection.java:23).
- **Verdict on merit:** Same. In both mods a new creature needs a code registration before data can tune it; Nublar's species files, like their profiles, only change the values of registered types.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00, engineering-backlog 557–580 and species-data-reference lines 3–15, loads validated data records for registered entity types on both loaders through one common listener. A data pack can replace a species file; it cannot add a new hatchable species.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

<a id="s100"></a>

### S100. Pack validation and last usable data

- **Rows:** 1146–1148, 1150–1153, 1155–1156, 1158, 1760–1761, 3240 (13).
- **What it is:** Different readers handle collisions, bad references and malformed overlays differently. A template may be skipped and some earlier pack layers may survive rejection of a later one. Two resource IDs resolving to the same species candidate produce a collision warning. The source parser ignores allow_downgrade and the nested pool-level link_group. [05 §2 Pack authoring, 06 §8 · SpeciesAssets.java:100 · 05 §2 Pack authoring, 06 §8 · VariantGameplay.java:39 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · SpeciesGeneticsJsonLoader.java:49; SpeciesGeneticsJsonLoader.java:93]
- **In the paper today:** verdict row: “What happens to a bad species file?”
- **What Nublar has for the same job:** Built SpeciesReloadListener names the file and invalid field, then uses the matching built-in or fallback record (M0.B00, engineering-backlog 638–645). There is no specified transaction across multiple genotype layers.
- **Verdict on merit:** Theirs better. Errors should identify the offending species and leave valid animals usable.
- **Ruling in the way:** none. The implementation detail can be settled in M0.B00 species data within the stated gameplay rule.
- **Proposals:**
  - **a. Already in the plan** — Built in M0.B00: a second species file that names an entity type already loaded does not load, and its error line names both file ids. Files load in sorted file-id order, so the first id keeps the species (SpeciesReloadListener.java:220-239, 310-321; species-data-reference, `entity_type` row). A change to which file wins would be a separate decision. FAUNA's handling of ordered overlay layers is item d.
  - **b. Improve** — Keep one documented sample outside the loadable species set and test that it contributes zero registered species. Package: M0.B00 pack format. Cost at 100 animals: One reload assertion — zero animal or network work.
  - **c. Improve** — Validate referenced items and attack IDs together before publishing a species or variant, and report its ID and offending reference. Package: F2.1 species data. Cost at 100 animals: A lookup per reference on reload — zero extra per-animal work.
  - **d. Improve** — Apply an ordered genetic pack as one validated result — one failed layer leaves the previous published set intact and emits one diagnostic. Package: Post-Beta data-pack genetics, D30. Cost at 100 animals: One staging copy per reload — zero per-tick cost for 100 adults.
  - **e. Improve** — Isolate a rejected optional appearance variant from its valid base species — omit that variant, name it once, and verify the base can still hatch. Package: F2.2 appearance. Cost at 100 animals: One validation pass on reload and no extra tick work for 100 animals.
  - **f. Already in the plan** — M0.B00 already rejects a bad species file with a named error and uses a validated built-in or fallback record (engineering-backlog 638–645, 685–691). (Take now row 1760.)
  - **g. Later** — Post-Beta data-pack genetics, D30. A pack-authored mind curve that binds any trait or aptitude to the low and high end of a behaviour value (ledger row 1152; none of the ten shipped profiles uses it). For Beta, I3 and design D5 (approved 2026-12-08) keep each gene effect's low and high end as config numbers, with the gene and its curve fixed in Java (D30).
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

<a id="s101"></a>

### S101. Genetic pack discovery and priority

- **Rows:** 1109, 1162, 1754–1756, 1936 (6).
- **What it is:** The host can discover additional species genetics in an external pack folder and install them in priority order. Data-defined appearance pools and Java-defined gene effects have different compatibility costs. Pack authors edit species genome and pool definitions in bod/data/bookofdragons/fauna/genetics (11 shipped files). [05 §2 Pack folder index · data/bookofdragons/fauna/genetics/_template.json:attributes · 05 §2 Pack authoring, 06 §8 · ModEvents.java:59 · 06 §9 history · SpeciesGeneticsJsonLoader.java:49]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?”
- **What Nublar has for the same job:** Built GeneTable is the Java registry foundation. D30/F1.5 keeps gene effects in code during Beta and explicitly parks pack-authored gene definitions until after Beta.
- **Verdict on merit:** Theirs better. Their host finds genetics packs in a pack folder and installs them in priority order, so add-on breeders extend gene pools without a new mod build. Nublar keeps gene definitions in Java through Beta (D30) and has no pack discovery, priority or migration rule.
- **Ruling in the way:** D30 keeps gene effects in a Java registry during Beta — editable pack definitions are post-Beta. Keep the Beta boundary so a changing registry cannot invalidate the first generation of edited animals.
- **Proposals:**
  - **a. Later** — Post-Beta data-pack genetics, D30. Reject an unsupported gene-pack version before merging it and show the pack ID once — ordinary species data and existing genomes stay readable.
  - **b. Already in the plan** — F1.5/D30 assigns data-pack-editable gene definitions to the post-Beta backlog (engineering-backlog 1563) and uses a Java registry during Beta. This is only the scheduling decision: it sets no discovery, priority or migration rule. (Take now row 1754.)
  - **c. Later** — Post-Beta data-pack genetics, D30. Pack discovery in a folder, a priority order between packs, and a migration rule so that a living animal keeps its genome and appearance when a pack extends its pool (I8).
- **Cost and risk:** Shared gene packs load once, not per animal. On update 100 existing genomes keep their saved values — restrict inputs to validated pack resources.

<a id="s102"></a>

### S102. Migrations and stable resource identifiers

- **Rows:** 1177–1180, 1742, 1744, 1940–1941 (8).
- **What it is:** Compatibility adapters upgrade identifiers, entity and item records and keep host and engine keys separate on disk. Per-player discovery attachments migrate legacy discovery data, while world saved data stores owner entries, whistle bodies, painted marks and snapshots. [06 §1 Network, §§5–6 · DragonDiscoveryAttachment.java:33, DragonRegistryData.java:22 · 06 §1 Network, §§5–6 · RenamedIds.java:7 · 05 §§1–2; 06 §1 implementation map · SaveKeys.java:5]
- **In the paper today:** I8 (living animals) · C1 (entity restore).
- **What Nublar has for the same job:** Built IdRedirects, M0.B00 (engineering-backlog 559–563): the saved species ids of DinoData and DNAData and the saved gene names pass through a redirect table before lookup; both tables are empty at ship (IdRedirects.java:7-26, DinoData.java:103-115). Nothing migrates a component layout or player-held progress. The login projection carries entity type, adult height and geological period (SpeciesProjection.java:23).
- **Verdict on merit:** Theirs better. Their adapters carry identifiers, item records and per-player discovery across updates; Nublar has built redirect tables for species and gene ids only.
- **Ruling in the way:** none. The implementation detail can be settled in F1.9 save compatibility within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Round-trip one DNA item, one saved animal and one stored egg after a component-format change — require each to retain its species, quantity and private state. Package: F1.9 save compatibility. Cost at 100 animals: Three upgrade fixtures and one conversion per old record, with no repeated herd work.
  - **b. Improve** — Put new private component fields under one namespaced container and round-trip an unknown neighbouring field unchanged. Package: M0.B00 save compatibility. Cost at 100 animals: One container lookup at load/save — 100 loaded adults do no ongoing work.
  - **c. Already in the plan** — M0.B00, engineering-backlog 559–563, built the redirect of renamed species and genes in DNA items and living animals (IdRedirects.java). It covers ids only, not a component layout or player progress. (Take now row 1744.)
  - **d. Later** — Tablet. Migrate a player's discovery progress (B1 records, B2 roster) when its format or a species id changes, so an older park keeps its history (ledger row 1742).
- **Cost and risk:** A batch of 100 loads or saves performs at most one pass per record. Clients receive the relevant projected fields — UUID deduplication and atomic writes protect against duplicate bodies or lost items.

<a id="s103"></a>

### S103. GPU renderer and third-party display adapters

- **Rows:** 1140, 1165, 1184, 1194–1196, 1757, 1773, 1778, 1792–1793, 1926–1929, 1946–1947 (17).
- **What it is:** A dedicated rendering backend needs buffer and shader accessors and compatibility work for third-party graphics and hardware. Historical fixes include invisible entities and vertex bursts. FAUNA 1.2 (12 November 2026): a Polytone incompatibility could hide entities and was fixed. [05 §1 Mixins · ShaderInstanceAccessor.java:8 · 06 §9 history · 06 §9, MRF]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves · verdict row: “Rendering. Are like models drawn in one GPU batch?” · verdict row: “Do creatures draw with no own shader?”
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Theirs better. Their own GPU backend draws many like models in one batch, which per-entity ordinary rendering does not. It pays for this with shader accessors and fixes after other graphics mods hid entities.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering. The paper (3.6) re-opens it only if the 100-skin test shows draw calls as the bottleneck (B147).
- **Proposals:**
  - **a. Later** — BH.1 performance. Keep ordinary rendering for Beta. If the 100-skin test (C3, B147) shows draw calls as the bottleneck, re-open batching of like models.
  - **b. Not for Nublar** — Adapters and fixes for other graphics mods (shader accessors, the Polytone fix for hidden entities, the vertex-burst fix): Nublar's animals draw through GeckoLib's ordinary entity path, with no own buffer or shader that another graphics mod can break, and D472 runs no test beside other mods.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

<a id="s104"></a>

### S104. Optional minimap species icons

- **Rows:** 1103, 1199–1200 (3).
- **What it is:** Two optional map integrations identify animals using species-specific radar imagery without changing server-side senses or tracking rules. An optional JourneyMap radar hook supplies species icons by reflection. [05 §§1,2 Platform boundary, 06 §§1,8–9 · JourneyMapIcons.java:15 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · assets/xaerominimap/entity/icon/definition/bookofdragons/deadlynadder.json:variants]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). Minimap users could recognise different paddock species without inspecting every marker.
- **Ruling in the way:** none. Keep this with Tracking beacon backlog so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — Tracking beacon backlog. Try one optional minimap provider with one existing species icon (the T. rex egg and DNA icon, Art list "Species icon (egg and DNA)", Done) in the interface fixture — ask its API only about animals already tracked by that client.
  - **b. Needs art** — The egg and DNA species icons of the other five Beta species, which wait for the artist (D471), and a separate marker only where an existing icon is unreadable at minimap size. The source itself draws its ordinary GUI species textures (JourneyMapIcons.java:67-69).
- **Cost and risk:** Project only animals already tracked by the viewer. Up to 100 visible icons cost client draws — no new entity tracking, saves or hidden-position disclosures.

<a id="s105"></a>

### S105. Loader services and version adapters

- **Rows:** 1210–1214, 1748, 1762–1763, 1795–1796, 1930, 1933, 1935, 1943, 1948–1949, 1951, 1955, 1957 (19).
- **What it is:** Common services adapt registries, events, menus and attributes to the loader. FAUNA 1.1 has no recovered changelog, and several early release claims are historical hints. BoD 1.4 (27 October 2026): the host gained a NeoForge 1.21.1 port. The legacy camera access-transformer entries are commented out. The studied FAUNA build binds its service layer to NeoForge directly. [05 §§1,2 Platform boundary, 06 §§1,8–9 · Services.java:14-20, NeoForgeServices.java:15 · 05 §§1,2 Platform boundary, 06 §§1,8–9 · Services.java:20, StackIOImpl.java:12 · 06 §9 history · 06 §9, MR 1.4; BookOfDragonsNeoForge.java:34]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built cross-loader species loading in SpeciesReloadListener (M0.P2/M0.B00). Exact transport and adapter guarantees beyond the species projection need a separate check.
- **Verdict on merit:** Same. Nublar runs one common code base on Fabric and NeoForge, which the studied NeoForge-only FAUNA build lacks; FAUNA keeps version adapters for stacks, attributes and saves, which Nublar, on one game version, does not need today.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — Architecture (engineering-backlog 36–37), built in M0.P2/M0.B00 on 26.2: game logic lives in `common`; each loader module holds only registration glue, platform services, datagen and the client entrypoint; packets use vanilla custom payloads, registered once per loader (D263). It does not cover adaptation to another game version.
  - **b. Later** — The next game-version port after 26.2 (no package yet). A thin version boundary for item stacks, attributes and saves, only if Nublar then ships for two game versions at once.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

<a id="s106"></a>

### S106. Optional-mod creature, item and biome tags

- **Rows:** 1122–1123, 1130–1131, 1225–1226, 1799, 1873, 1875 (9).
- **What it is:** Optional entity, item and biome tag entries let an installed pack participate without requiring every outside mod to load. Pack authors edit entity membership tags in bod/data/bookofdragons/tags/entity_type (6 shipped files). [05 §2 Pack folder index · data/bookofdragons/tags/entity_type/aquatic.json:replace · 06 §§3,4,8; 05 §2 Pack folder index · tags/item/dragon_food.json:values · 06 §9 and 08 topic 24 · 06 §9 MR 1.4.1; tags/item/dragon_food.json:values; tags/worldgen/biome/has_roost_cliff.json:values]
- **In the paper today:** 3.5 Reaction multiplier for other mods’ creatures (targeting scope only).
- **What Nublar has for the same job:** Built entity tags `land_food_source` and `aquatic_food_source` (TagInit.java:17-18). Species data names a `diet` tag id and biome tags in `fossil.biomes` (M0.B00, engineering-backlog 571–573). Prey choice uses clade lists, not entity tags. The login projection carries entity type, adult height and geological period.
- **Verdict on merit:** Same. Pack tags can add eligible food or a biome without introducing bespoke AI for another mod.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00 built the land and aquatic food-source entity tags and reads the species diet tag and biome tags, so a pack adds a food creature, a food item or a biome by tag. F2.4 reads them for eating.
  - **b. Not for Nublar** — An entity tag of social candidates: the shipped tag holds only `minecraft:player` (social_candidates.json:2-5), and Nublar's herds form within one species (N22), so the tag would add no animal that a keeper sees join a herd.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

<a id="s107"></a>

### S107. Shoulder perching

- **Rows:** 1525–1526, 1836 (3).
- **What it is:** Terrible Terror can sit on its owner’s shoulder and remembers its footing — Hobgobbler’s drive lacks the working perch connection. The Hobgobbler includes a perch drive but has no usable shoulder perch unlike the tame Terror. Row 1836 is a different job: the server publishes an animal's carried item as entity data. [06 §§1–4,8 · DragonNatures.java:24, PerchInteractionHandler.java:8 · 06 §§1–4,8 · PerchMemory.java:11, ShoulderFooting.java:17 · 05 §2 Saved state and tracked state · FaunaBase.java:391]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** Gap (Nublar has nothing for it). A small animal that rides on its keeper's shoulder moves between paddocks without a lead or a cage; Nublar has no way to carry a small animal.
- **Ruling in the way:** none.
- **Proposals:**
  - **a. Needs art** — A shoulder-sitting clip for a small species. The Compsognathus (R02) has no model or clips yet, and no Beta species has such a clip; the perch, its pose and a safe dismount wait for that clip.
  - **b. Later** — D532 prey handling. Row 1836, an item an animal carries that is sent as entity data on change, belongs with carried items (S68 cargo, D532), not with perching.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s108"></a>

### S108. Stealing inventory and blocking chest lids

- **Rows:** 1167, 1527–1528, 1976 (4).
- **What it is:** A Terror can steal from a hand, while a Hobgobbler can sit on a chest and prevent its lid opening — the theft record can identify a victim. A Terrible Terror can pilfer a held item. [06 §§1–4,8 · DragonNatures.java:24, ChestBlockMixin.java:15]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Planned F2.7 hyper intelligence: every Velociraptor opens doors and takes items from chests (engineering-backlog 5750–5753, feature-specs 1863). No theft from a hand and no chest blocking.
- **Verdict on merit:** Theirs better. Their small dragons take from a hand and hold a chest shut as well as raid it; Nublar plans only the raptor's chest raid.
- **Ruling in the way:** none.
- **Proposals:**
  - **a. Already in the plan** — F2.7 hyper intelligence: a Velociraptor opens doors and takes items from chests (engineering-backlog 5751; feature-specs 1863).
  - **b. Not for Nublar** — Taking an item from a player's hand: every hand feed (D287, N2) would risk the loss of a tool or a lab item, and the player has no way to guard the hand slot.
  - **c. Not for Nublar** — Sitting on a chest to hold its lid shut: none of the six Beta species is small enough to sit on a chest, and it would lock a keeper out of storage with nothing for a visitor to watch.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s109"></a>

### S109. Leash range and breaking

- **Rows:** 1529 (1).
- **What it is:** The source checks distance from the holder and breaks an ordinary leash with an audible cue when the animal goes out of reach. An ordinary leash breaks with its sound once the holder is more than six blocks away. [06 §§1–4,8 · LeadComponent.java:17]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built: a dinosaur takes the vanilla lead, which snaps at 12 blocks (vanilla `Leashable.leashSnapDistance`; Nublar does not change it). A leashed herd leader drags its herd and starts no journey or graze move of its own (P8c; HerdLeading.java:177-193, LeaderJourney.java:80-97, engineering-backlog 5095). Planned F2.0/F2.6, D496: a tame takes owner orders from the owner.
- **Verdict on merit:** Nublar better. A lead on a herd leader brings its whole herd along (built), and the vanilla lead snaps at a set 12 blocks; FAUNA only snaps its lead sooner, at 6 blocks.
- **Ruling in the way:** none. A lead is a vanilla item, not an owner order (D496 four orders; N7 adds a fifth).
- **Proposals:**
  - **a. Already in the plan** — Built (P8c): a leashed leader drags its herd and makes no journey or graze move of its own (engineering-backlog 5095); the vanilla lead snaps at 12 blocks for every species.
  - **b. Decision** — Decided N60 (lead, 2026-12-09): A value per species. The distance at which a lead snaps starts at vanilla's 12 blocks for all and is tuned for Brachiosaurus and Tyrannosaurus. Asked as: Should the distance at which a lead snaps differ by species? Today: every dinosaur uses the vanilla 12 blocks, measured to the animal's centre. Options: Keep 12 for all; a species value in species data; a shorter value for hatchlings and juveniles. Recommendation: A species value with 12 as the start for every species, tuned in playtest for the Brachiosaurus and the T. rex, whose bodies are several blocks long. Package: F2.6 handling.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s110"></a>

### S110. Individual temperament and behaviour thresholds

- **Rows:** 1805, 2573–2632, 3088 (62).
- **What it is:** Species define six temperament ranges — an animal UUID seeds the draws and the values influence drive and care thresholds. deadly nadder draws aggression within 0.1–0.45 for its UUID-derived character. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:traits.aggression · 05 §2 Genome, Stat sheet, Taming and Roosts; 06 §§2–6 · Temper.java:15; Temper.java:30; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** P7, P21, P24, P25, P26, I3, designs D4 and D5 · 3.5 Personality from the animal’s ID · verdict row: “Behaviour choice. Do an animal's traits change which activity wins?” · verdict row: “Individuality. Can inherited, editable genes change temper or rank?” · verdict row: “Can one trait change more than one behaviour?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities.
- **Verdict on merit:** Nublar better. Heritable behaviour gives a breeder control that an invisible UUID roll cannot provide.
- **Ruling in the way:** P26/design D4 fixes intelligence at the gene-adjusted species midpoint. Keep the gene-adjusted midpoint so a deliberate edit has a reproducible gameplay effect.
- **Proposals:**
  - **a. Already in the plan** — F2.0 “How genes change behaviour” (engineering-backlog 3390–3405): one `BehaviourGenes` reader turns edited, inherited genes into behaviour parameters, for example aggression (temperament line at +50 %, notice range, warning cooldown), tamability (trust threshold) and stress tolerance (stress threshold). The approved designs D4/D5 and P21, P24–P26 (lead, 2026-12-08) set the sizes of these effects; they are not in the plan yet. The six UUID-seeded temperament draws are left out on purpose (paper 3.5 “Personality from the animal’s ID”; D5: no second random roll).
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s111"></a>

### S111. Sight, blind spots and observer geometry

- **Rows:** 2633–2636, 2638–2640, 2642–2644, 2646–2648, 2650–2652, 2654–2656, 2658–2660, 2662–2664, 2666–2668, 2670–2672 (31).
- **What it is:** Species tune radius, cone angles, a close blind area and night vision — these inputs govern which observers or threats an animal can see. deadly nadder uses sight radius in blocks 52. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.sightRadius · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.blindSpot]
- **In the paper today:** P3, P15, P22, I4, designs D1, D6 and D10 · verdict row: “Senses. Is sight fully specified?”
- **What Nublar has for the same job:** Built NearbyDinosaurSensor finds nearby entities. Planned F2.6 checks player activity — P15/P22/design D10 add cone, light, distance and size, with a close blind spot set to zero on the six Beta species.
- **Verdict on merit:** Theirs better. Their close blind area ahead of the snout is live (18° on the Deadly Nadder), so a keeper can learn a safe line of approach. Nublar's sight adds light, size and water terms (D10), but its blind spot is stored and never read, so no approach angle helps a keeper.
- **Ruling in the way:** P15 (lead, 2026-12-08): species data gets an optional blind spot, 0 for all six species and not read by the score. Keep it dormant in Beta.
- **Proposals:**
  - **a. Already in the plan** — F2.6 Detection (engineering-backlog 5480–5494) specifies the base checks: a 20-tick sight sensor with a species view cone and cached line of sight, sneak range × 0.8, one roll per 200 ticks and every 20 ticks inside twice the personal space, and a night factor from the Nocturnal gene. Design D10 (approved, not yet in the plan) adds the visibility score from distance, angle, size, water and light. The blind-spot field of P15 is dormant.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s112"></a>

### S112. Remembering keepers, harms and crowd eviction

- **Rows:** 855, 1785–1786, 1797 (4).
- **What it is:** A persistent relationship must survive recent-encounter eviction, a crowd arriving and the keeper relogging. The source release history documents regressions in each area. BoD 1.4.2 (18 November 2026): loss of short-term memory could reset a relationship and was fixed. [05 §2 Saved state · Courtship.java:775 · 06 §9 history · 06 §9, MR 1.4.2; SocialBook.java:20]
- **In the paper today:** P1, P1a, P1b, P2, P3, P4, P27, I8, C2, C4, design D1 · verdict row: “Memory. Can harm leave fear of one player after the alarm ends?” · verdict row: “Witnessed events. Does a bystander remember who deliberately hurt a mate?” · verdict row: “Performance. Can one dense group still cost work that grows with the square of its size?”
- **What Nublar has for the same job:** Built Dinosaur is the entity foundation — the paper reports trust data but no working trust writer. Planned D286/F2.6 is per-player trust — approved design D1 adds keeper fear/familiarity, protected rows and capped stranger memory.
- **Verdict on merit:** Theirs better. Their shipped store keeps a relationship through a crowd and a relog since the 1.4.2 fix. Nublar's protection of keeper rows is an approved design (D1) that is not yet in the plan, and its crowd and relog checks (C2, C4) have not run.
- **Ruling in the way:** P1/P27/design D1 limit saved memory and identify which attackers qualify. Keep the caps and protect the owner, who must remain familiar even in a crowded visitor enclosure.
- **Proposals:**
  - **a. Already in the plan** — D286/F2.6 (planned) tracks trust per player: +1 per minute within 16 blocks, −10 per in-game day, +10 for a hand feed (engineering-backlog 5596–5600). Design D1 (approved 2026-12-08, not yet in the plan) keeps every row with trust above 0 and the owner row outside the cap; only optional rows (no trust, not the owner) can be evicted, those away long and little known first, then the lowest familiarity, the oldest last-seen and the UUID. C2 (relog and restart) and C4 (100 animals and 5 players in one paddock) are paper checks, not yet in the plan or run.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s113"></a>

### S113. Species elemental and status immunity

- **Rows:** 2735–2764 (30).
- **What it is:** Species data specifies damage or effect immunities individually, so identical exposure can affect one species and leave another unharmed. deadly nadder ignores fire damage according to its body profile. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:body.immune.fire · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:body.immune.lava]
- **In the paper today:** P12, design D13 (post-spit protection).
- **What Nublar has for the same job:** Planned F2.0 gene rows: Heat Resistance lowers the path cost near fire, lava and magma and the fire damage taken, and Immunity shortens Poison (feature-specs 2277–2279). Both scale with the gene; no species is immune by nature. P12/design D13 is a different job: a player's protection from repeated spit blindness (F2.6).
- **Verdict on merit:** Theirs better. Their species data makes one species immune to a hazard that hurts another (the Nadder ignores fire and spikes), so the same exposure reads differently per species. Nublar has only gene-scaled resistances that every species shares.
- **Ruling in the way:** none. P12/design D13 governs a player's spit protection, a different job.
- **Proposals:**
  - **a. Already in the plan** — F2.0 Heat Resistance and Immunity genes (feature-specs 2277–2279): less fire damage and a lower fire path cost, and shorter Poison, scaled by the gene. P12/design D13 stays with D499 for the player's protection after a full 600-tick spit blindness.
  - **b. Decision** — Decided N65 (lead, 2026-12-09): All of them. No dinosaur takes damage from sweet berry bushes. No fire or lava immunity. (The recommendation was the three large adults only.) Asked as: Should a species ignore damage from a small vanilla hazard? Today: every species takes vanilla hazard damage, and only the two genes change it. Options: No innate immunity; a species list of ignored hazards in species data. Recommendation: A species list limited to sweet berry bushes for the adult T. rex, Triceratops and Brachiosaurus, so a large animal takes no damage when it walks through a bush; no fire or lava immunity. Package: F2.1 species core.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s114"></a>

### S114. Species daily activity windows

- **Rows:** 2765–2774 (10).
- **What it is:** Species declare when their daily cycle is active — the schedule can influence when visitors find a resident awake. deadly nadder follows a day activity schedule. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:habit.active · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/whispering_death.json:habit.active]
- **In the paper today:** verdict row: “Data. Can a pack tune AI curves and animation bindings, not only species values?” (species sleep data).
- **What Nublar has for the same job:** Built species keys `activity_window` (diurnal, nocturnal or cathemeral) and `sleep_windows`, read by `SpeciesData`, `Dinosaur`, `Rest`, `HerdNeeds` and `JourneyPolicy` (species-data-reference, `activity_window` and `sleep_windows` rows). Planned F2.0: each animal rolls a fixed offset of up to ±500 ticks at hatch, and a herd or pack uses its leader's offset (engineering-backlog 3257, feature-specs 1817).
- **Verdict on merit:** Same. Different hours for activity make a dawn visit and a night visit feel different.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — Built in M0.B00/M0.P2: species day, night and cathemeral windows and the sleep windows, read by rest, herd needs and journeys (engineering-backlog 3254–3256). Planned separately in F2.0: the per-animal hatch offset of up to ±500 ticks, shared by a group through its leader (engineering-backlog 3257).
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

<a id="s115"></a>

### S115. Hearing event tags, ranges and investigation

- **Rows:** 1143, 1925, 2637, 2641, 2645, 2649, 2653, 2657, 2661, 2665, 2669, 2673 (12).
- **What it is:** Event tags identify audible actions, and each species scales the range at which it can hear. The host coefficients differ for a Nadder and a Whispering Death. deadly nadder uses hearing multiplier 1.45. [05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/game_event/fauna_can_listen.json:values · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:senses.hearingSkill · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/whispering_death.json:senses.hearingSkill]
- **In the paper today:** P11, P14, P23, design D10 · verdict row: “Is hearing fully specified?”
- **What Nublar has for the same job:** Planned F2.6 and approved P14/P23/design D10 use ranges of 6, 12, 18, 20, 24, 64 or 128 blocks times species hearing, with vanilla game events capped at 16 blocks after scaling. P11 carries repeated-source investigation. The species hearing value is unset in all six files and reads 1.0 until the F2.6 task plan sets it (D10).
- **Verdict on merit:** Theirs better. FAUNA ships a calibrated hearing value per species (1.45 for the Nadder). Nublar's approved ranges multiply by a species hearing value that no Beta species has yet, and they are not in the plan.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.6 Detection (engineering-backlog 5491): a `VibrationSystem` listener with a species event tag, a radius and a 40-tick cooldown; the radius is unset. Approved on 2026-12-08 and not yet in the plan: P14/P23 and design D10 (ranges by sound type × species hearing, vanilla events at most 16 blocks, a moving listener down to 40 %), P11 (walk to a place after more than one unexplained noise) and N3 (a glance at one noise).
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s116"></a>

### S116. Territory radius, exclusion and homebound roaming

- **Rows:** 183, 2676–2677, 2680–2681, 2684–2685, 2688–2689, 2692–2693, 2697, 2701–2702, 2705–2706, 2709–2710, 2713–2714 (20).
- **What it is:** A species defines its territorial radius and whether territorial action is enabled — homebound roaming uses an established home reference. deadly nadder sets territory radius in blocks to 17. [05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:social.territoryRadius · 05 §2 Species phenotype; 06 §3 species tables · fauna/species/deadly_nadder.json:social.territorial]
- **In the paper today:** 3.5 Home territory, exile, turf wars.
- **What Nublar has for the same job:** Planned F2.5. Ranked herds travel together, protect young and use group and species limits — D165/D166 exclude fixed home territories and turf wars.
- **Verdict on merit:** Theirs better. A territorial animal keeps a home range and returns to it, which makes a large paddock look lived in; Nublar has only a personal-space radius (D165) and no home range.
- **Ruling in the way:** D165/D166 exclude home territory and turf wars. Keep the ruling for herds: herds need room to travel, whereas permanent contested home blocks reward staying in one place. The paper (3.6) keeps a territory for solitary carnivores as a candidate for a later look.
- **Proposals:**
  - **a. Not for Nublar** — Fixed territories, exile and turf wars for herds: herd areas let a keeper rotate paddocks with no trespass fights, and a travelling herd needs no invisible border.
  - **b. Later** — F2.0 dinosaur behaviour, later look (paper 3.6). A home range with a return preference for a solitary carnivore (the T. rex, the Dilophosaurus), without turf wars between herds.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

<a id="s117"></a>

### S117. Fear multiplier for unfamiliar modded creatures

- **Rows:** 715 (1).
- **What it is:** A server setting can scale a creature’s reaction to unfamiliar entities, separate from adding a species to an explicit prey list. strangerReaction scales fear and hostility toward non-threatening creatures from other mods (default 1.0, range 0.0–1.0). [06 §7 · ModCommonConfig.java:52-60]
- **In the paper today:** 3.5 Reaction multiplier for other mods’ creatures.
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities. Species data lists prey by clade in three lists, `prey_preferences`, `avoids` and `never_attacks` (D438); a creature in no list gets no prey or avoid reaction.
- **Verdict on merit:** Same. Both can keep a decorative mob from other mods from panicking an exhibit: Nublar by default through its explicit lists, FAUNA by setting its server multiplier to 0.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — A server multiplier for reactions to other mods' creatures: Nublar's explicit prey, avoid and never-attack lists (D438) already leave an unlisted creature alone, so the setting would only add a second, overlapping control for server owners to learn.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s118"></a>

### S118. Weight-class float line and buoyant restoring force

- **Rows:** 98, 1696–1703 (9).
- **What it is:** Weight class supplies a target surface line. Lift, damping and righting influence where and how the body settles rather than just switching the animal into a swim animation. From Feather to Titanic, float line takes 0.4, 0.45, 0.5, 0.6, 0.65 respectively. [05 §2 Physical body · fauna/physics.json:weight_classes.*.float_line · 05 §§1–2 Physics sheet · fauna/physics.json:water.lift · 05 §§1–2 Physics sheet · fauna/physics.json:water.damping]
- **In the paper today:** N14, N30.
- **What Nublar has for the same job:** F2.1 already specifies stable surface swimming without bobbing, and I6 separates enter and exit depths. N14 (lead, 2026-12-08) approves a waterline per species for F2.1 swimmers, starting at half the body under water; N30 approves weight classes in one shared file that may hold such values, with species overrides. Neither is in the plan yet. R02d Mosasaurus is planned — it has no marine float-line calibration.
- **Verdict on merit:** Theirs better. A calibrated float line keeps a swimmer at a believable height without oscillating at the surface.
- **Ruling in the way:** none. N14 decides the rule; R02d tunes the marine values.
- **Proposals:**
  - **a. Decision** — Decided N14 (lead, 2026-12-08): a swimming animal settles at a set waterline per species, starting at half the body under water. N30 lets a shared weight class hold the line, with a species override. The resting line and its damping are separate from I6's swim and wade depths. Package: F2.1.
  - **b. Later** — R02d Mosasaurus. Measure the resting waterline at adult and juvenile size against the N14 start of 0.5 and the reference 0.40–0.65 body fractions.
- **Cost and risk:** One restoring calculation per simulated swimmer: zero for 100 land animals or up to 100 for a marine exhibit. Replicate ordinary motion — wrong calibration can cause repeated surface transitions.

<a id="s119"></a>

### S119. Submerged steering, stroke and glide

- **Rows:** 1690–1695, 1704–1710 (13).
- **What it is:** The water controller applies different steering authority, stroke acceleration, glide loss, sprint and side movement under water. The physics sheet sets water movement parameter turn (turn) to 0.7. [05 §§1–2 Physics sheet · fauna/physics.json:water.turn · 05 §§1–2 Physics sheet · fauna/physics.json:water.stroke · 05 §§1–2 Physics sheet · fauna/physics.json:water.glide_bleed]
- **In the paper today:** verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus: free movement in depth, a path round or over an obstacle in the way, and open water above it (engineering-backlog 7228). F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Theirs better. Their stroke and glide values (stroke 2.0, glide loss 0.025) give an underwater swimmer a measured change of speed; Nublar's R02d steering has no stroke or glide numbers.
- **Ruling in the way:** none. Keep this with R02d Mosasaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02d Mosasaurus. Compare one powered stroke with one unpowered glide at the same initial speed on an AI-driven Mosasaurus, and tune turn and damping in the pool.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s120"></a>

### S120. Surface entry, breach and skimming

- **Rows:** 1711–1714, 1717–1722, 3129 (11).
- **What it is:** Water entry and exit use different shares of the float line. A breach, skim, leap or porpoising action has its own speed and timing gates. The physics sheet sets water movement parameter breach_speed (breach speed) to 0.25. [05 §§1–2 Physics sheet · fauna/physics.json:water.breach_speed · 05 §§1–2 Physics sheet · fauna/physics.json:water.enter_share · 05 §§1–2 Physics sheet · fauna/physics.json:water.exit_share]
- **In the paper today:** I6 · verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers. R02d plans a breach splash where the Mosasaurus breaks the surface at speed (D484, engineering-backlog 7229), with no rule for when it breaches.
- **Verdict on merit:** Theirs better. A swimmer that breaches, leaps or skims at set speeds and timings (breach at 0.25 blocks per tick, leaps up to 4 blocks) gives visitors a show above the water; Nublar plans the splash but not the trigger.
- **Ruling in the way:** none. Keep this with R02d Mosasaurus so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02d Mosasaurus. Set when a breach, leap or skim starts (a speed and timing gate; the reference breaches at 0.25 blocks per tick) and what happens on re-entry. The breach splash is planned (D484), and the grounded swim-to-wade gait change is I6, a separate rule.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s121"></a>

### S121. Breath reserve and surfacing

- **Rows:** 1715–1716, 3369 (3).
- **What it is:** A diving species carries a finite breath reserve and a low-air threshold, separate from steering or buoyancy. The physics sheet sets water movement parameter breath_ticks (initial diving breath reserve) to 600. [05 §§1–2 Physics sheet · fauna/physics.json:water.breath_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:water.air_low · 05 §§1–2; 06 §§2–6 · MonstrousnightmareEntity.java:40; fauna/species/monstrous_nightmare.json:body]
- **In the paper today:** verdict row: “Can a species travel under water?”
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers.
- **Verdict on merit:** Theirs better. A visible return to breathe gives the keeper an enclosure constraint and visitors a predictable surface appearance.
- **Ruling in the way:** none. Resolve the open gameplay choice in R02d Mosasaurus before assigning implementation.
- **Proposals:**
  - **a. Decision** — Must an aquatic reptile periodically surface to breathe? Today: R02d reserves aquatic travel — the plan gives no submerged reserve here, and the paper (3.2) leaves the choice to the Mosasaurus. Options: Allow indefinite diving, force a fixed reserve, or vary the reserve by species. Recommendation: Plan a species reserve with a return-to-surface threshold and compare breathing intervals in open water, starting at 600 ticks, before settling the value. Test a roofed pool separately, only to check that the animal refuses the route or escapes. Package: R02d Mosasaurus.
- **Cost and risk:** One deadline per submerged breathing animal, with normal movement doing the return-to-surface check. Save remaining air on unload so a reconnect cannot grant a free dive.

<a id="s122"></a>

### S122. Air steering, attitude and automatic banking

- **Rows:** 858, 1530–1543, 1552–1554, 1557–1559, 1563, 1584–1603, 1617–1624, 1842, 1844–1846, 3366 (55).
- **What it is:** Airborne steering blends pitch, yaw, roll and bank with speed and attitude — AI pursuit and automatic bank use their own response values. The physics sheet sets airborne steering and lift parameter turn_rate (maximum AI turn rate) to 15. [05 §§1–2 Physics sheet · fauna/physics.json:flight.turn_rate · 05 §§1–2 Physics sheet · fauna/physics.json:flight.banking · 05 §§1–2 Physics sheet · fauna/physics.json:ai_bank.max]
- **In the paper today:** L2 (glide and flare only) · verdict row: “Do any species fly?”
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips; D392 names the JurassiCraft 3.1.0 banking as a reference once they exist (engineering-backlog 7235).
- **Verdict on merit:** Theirs better. A smooth bank into a turn and a stable recovery are visible from the aviary path; R02e is autonomous flight, and no D487 mount flies.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Trial one autonomous banked turn and one levelling recovery at low and high speed — use the reference turn-rate value 15 as a comparison.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s123"></a>

### S123. Airspeed, altitude exchange, glide and stall

- **Rows:** 1544–1551, 1555–1556 (10).
- **What it is:** Climb drains speed, a dive gains it, and the controller has separate stall entry and recovery conditions as the nose angle changes. The physics sheet sets airborne steering and lift parameter glide_bleed (speed lost while gliding) to 0.0011. The stall gate works only under a rider: it needs a nonzero species stall speed, a nose-up pitch of 80° or more and a throttle below the stall speed, and it recovers under 45°; without a rider the stall clears. [05 §§1–2 Physics sheet · fauna/physics.json:flight.glide_bleed · 05 §§1–2 Physics sheet · fauna/physics.json:flight.dive_gain · 05 §§1–2 Physics sheet · fauna/physics.json:flight.stall_angle · FlightEngine.java:46-49, 222-241]
- **In the paper today:** L2 · verdict row: “Do any species fly?”
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Trading height for speed makes unpowered flight and a slowing approach visibly distinct.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. L2 carries terrain-following glide. Compare the reference glide bleed 0.0011, climb bleed 0.075 and dive gain 0.4 during the aviary glide trial. The 80° stall is a ridden gate and does not match autonomous flight; a stall for AI flight would be part of the R02e flight design.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s124"></a>

### S124. Takeoff clearance and landing flare

- **Rows:** 1570–1572, 1635–1645, 3139–3140, 3150 (17).
- **What it is:** Takeoff tests headroom and sets the launch impulse. Landing transitions into a flare near the ground, with a bounded number of attempts. The physics sheet sets descent and flare parameter flare_decay (flare decay) to 0.78. [05 §§1–2 Physics sheet · fauna/physics.json:landing.flare_decay · 05 §§1–2 Physics sheet · fauna/physics.json:takeoff.headroom · 05 §2 Engine thresholds · MoveTuning.java:7 (landing_attempts)]
- **In the paper today:** L2.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. An animal should clear its roof and visibly flare before contacting a perch or the ground.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Validate launch headroom: a launch blocked by a roof leaves stamina unchanged (the source takes 8 stamina before the headroom check, FaunaBase.java:4571-4572; L2 records this fault). Check separately one blocked landing, the flare (L2) and the reference limit of three approach attempts.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s125"></a>

### S125. Dive braking, impact warning and dive whistle

- **Rows:** 1646–1650, 1826, 1967, 1980, 3247–3248 (10).
- **What it is:** A terrain-ahead probe starts braking according to range and speed. The Night Fury whistle plays when the dragon flies, charges its attack and holds throttle above 0.8 for 20 ticks in a row; it reads no descent or terrain, so it is a speed and charge cue, not a collision warning. The physics sheet sets braking before terrain parameter range (range) to 25. [05 §§1–2 Physics sheet · fauna/physics.json:dive_break.range · 05 §§1–2; 06 §1 implementation map · DiveBreakComponent.java:11 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · DragonSoundClientHelper.java:10-28; NightfuryEntity.java:58]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Braking from a terrain-ahead probe (25 blocks) gives a pull-out distance that protects the flyer in terrain too tight for a deep dive.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Compare one clear and one obstructed dive with the reference 25-block braking range. A dive sound tied to speed, like the Fury whistle, tells a keeper below that a fast flyer comes, but it gives no warning of terrain.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s126"></a>

### S126. Mount entry, dismount, steering and server input

- **Rows:** 171, 725, 771–774, 776, 778–781, 816–818, 820–823, 825–826, 828, 839–840, 845, 883, 1183, 1186, 1190, 1459, 1625–1634, 1803, 1827, 1843, 1850, 1852–1853, 1966, 1968 (47).
- **What it is:** The current rider sends axes, view and action edges for land and air movement, with different conditions for dismounting on the ground and in flight. A saddled unoccupied tame accepts an empty-handed rider with flight restricted by ownership. [06 §§2,5–7 · RidingInteractionHandler.java:13 · 06 §§2,5–7 · RideClientEvents.java:275, fauna/physics.json:throttle.cruise_hold_ticks · 06 §§2,5–7 · KeyBindings.java:13, RideClientEvents.java:222]
- **In the paper today:** L1.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** Theirs better. Server-checked controls and a safe dismount matter wherever a large rideable dinosaur crosses an enclosure.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Use L1 for the seat. Require one authoritative current rider and reject all input from a previously dismounted player; a dismount, also from a moving mount (B77a), puts the player on a safe free spot beside the animal.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s127"></a>

### S127. Throttle, braking and reserve boost

- **Rows:** 1604–1616, 1825, 1830, 1832–1833, 1849 (18).
- **What it is:** Throttle, braking, cruise and overdrive have separate steps and ramp times — the rider and AI can feed the same motion state. The throttle works in flight; on the ground it resets to zero. The physics sheet sets throttle and overdrive parameter step (step) to 0.2. [05 §§1–2 Physics sheet · fauna/physics.json:throttle.step · 05 §§1–2 Physics sheet · fauna/physics.json:throttle.boost_ramp_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:throttle.cruise_hold_ticks · FlightEngine.java:66-69; ThrottleComponent.java:246-257]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. Planned D525: ground speed builds up over 6 to 30 ticks by species and brakes in two thirds of that time (engineering-backlog 5117–5122).
- **Verdict on merit:** Theirs better. Their flight throttle gives cruise, braking and overdrive set steps and ramp times; Nublar plans ground ramps (D525) but no flight throttle.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. The three D487 mounts walk: a ground rider's sprint and brake use D525's ramp times and its stamina gait limits, and any rider boost is compared against them, not against an airborne throttle.
  - **b. Later** — R02e Pteranodon. The airborne throttle (cruise, braking, overdrive) belongs with flight, which is autonomous and separate from D487.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s128"></a>

### S128. Mounted evasive roll and dodge

- **Rows:** 775, 844, 846, 872, 1573–1583, 1847 (16).
- **What it is:** A directional double-tap can trigger an evasive move with a fixed stamina charge, animation and recovery. A double lateral tap dodges six blocks over 14 ticks for 12 stamina. The roll works only in flight, off the ground. [06 §§2,5–7 · fauna/physics.json:ride.dodge_distance; 06 §9 BoD 1.4, 2026-10-27 · 05 §§1–2 Physics sheet · fauna/physics.json:ride.dodge_ticks · 05 §§1–2 Physics sheet · fauna/physics.json:ride.dodge_stamina · RollComponent.java:43-44]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package.
- **Verdict on merit:** No dinosaur use. The roll needs a ridden flyer, and Nublar's three D487 mounts (Triceratops, Gallimimus, Brachiosaurus) walk.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Not for Nublar** — An airborne barrel roll for a rider: none of the three D487 mounts flies, and the Pteranodon is not a mount. A ground sidestep for a ridden animal would be a separate movement choice for D487 riding.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s129"></a>

### S129. Unshipped rider fins and vestigial controls

- **Rows:** 819, 1523, 1560–1562, 1831 (6).
- **What it is:** The fin input has tuning, a packet and tracked data, but the sampled build has no bound key or shipped unlock for it. Fins have input, metadata and an unlock translation but no bound key or shipped unlock (dead). [06 §§1–4,8 · FinComponent.java:8, ControlMessageFins.java:15 · 05 §2 Saved state and tracked state · FaunaBase.java:383]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** No dinosaur use. Pteranodon can steer with wings, but the unbound auxiliary-fin control has no species-equivalent use.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Not for Nublar** — Pteranodon can steer with wings, but the unbound auxiliary-fin control has no species-equivalent use.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s130"></a>

### S130. Ground acceleration, turn and gait response

- **Rows:** 1651–1653, 3367 (4).
- **What it is:** Ground animals accelerate over time, couple turning to current speed and enable species-specific travel actions such as walking through a door. The physics sheet sets ground acceleration and steering parameter accel_time (time to reach ground speed) to 0.75. [05 §§1–2 Physics sheet · fauna/physics.json:ground.accel_time · 05 §§1–2 Physics sheet · fauna/physics.json:ground.turn_speed_coupling · 05 §§1–2; 06 §§2–6 · SpeedStingerEntity.java:35; fauna/species/speed_stinger.json:movement]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned D525: ground speed builds up over 6 to 30 ticks by species and brakes in two thirds of that time (engineering-backlog 5117–5122). D346: the body turn rate falls as ground speed falls. D411 blends the walk and run clips around the switch speed, visual only. The walk and run speeds themselves are still open (engineering-backlog 568).
- **Verdict on merit:** Same. Arrival and heading changes must respect an adult’s body size on a narrow paddock path.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D525 (acceleration and braking times per species) and D346 (turn rate tied to ground speed) cover the physical response; F2.3/D411 covers only the look of the walk-to-run blend. N29 (lead, 2026-12-08) adds an agility gene that scales turn rate; N31 leaves door opening by a Velociraptor to buildings and fences (F3.1).
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

<a id="s131"></a>

### S131. Multi-medium route search and completion budgets

- **Rows:** 1751, 1937, 3108–3122, 3127–3128, 3130, 3148–3149, 3239 (23).
- **What it is:** Movement media have different route costs, clearance and viable transitions. Per-search limits do not cap the finished results drained on a server tick. The maximum visited nodes per search pass is 5000. The splash-down and climb-transition costs include routes unused by shipped animals. [05 §2 Engine thresholds · MoveTuning.java:7 (node_cap) · 05 §2 Engine thresholds · MoveTuning.java:7 (snapshot_pad) · 05 §2 Saved state and tracked state; 06 §§4,5,7 · AsyncSolver.java:66]
- **In the paper today:** 3.5 Path search on worker threads · verdict row: “Pathfinding. Does one route search cover ground, air and water?” · verdict row: “Is there a per-herd cap on new fallback paths each tick?”
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Theirs better. One route search plans across ground, water and air with a cost for each change of medium (water entry and exit 4, take-off and landing 8). Nublar's routes are ground routes; N15's land-water toll is only an approved trial.
- **Ruling in the way:** Paper §3.6, “Path search on worker threads,” keeps searches on the game thread. Keep game-thread budgets because a herd reaching a gate can create a burst of simultaneous path requests. A game-thread search returns no deferred results, so it needs no budget for draining completions.
- **Proposals:**
  - **a. Already in the plan** — For ground searches: the built FallbackBudget lets one herd start at most 2 fallback paths per tick, one per member every 60 ticks (FallbackBudget.java:9-16), and F2.4/F2.5 (engineering-backlog 4824–4826 and 5139) queue need walks under a per-level path budget charged by node limit, with at most one large-species path per herd per tick. N15 (lead, 2026-12-08, not yet in the plan) adds a small toll each time a route changes between land and water. (Take now row 3239.)
  - **b. Later** — R02e Pteranodon. Air routes with take-off and landing costs belong to the flight design.
- **Cost and risk:** At 100 animals a single gate can create simultaneous searches. Built FallbackBudget allows two new fallback paths per herd per tick with a 60-tick member cooldown — no client routes or forced chunk loads.

<a id="s132"></a>

### S132. Chunk-safe sight and navigation queries

- **Rows:** 1168, 1782, 1954 (3).
- **What it is:** A query must distinguish loaded terrain from terrain that would require a chunk ticket. A shipped fix stopped raycasts from loading chunks and tripping the server watchdog. BoD 1.4.1 (7 November 2026): raycasts that loaded chunks and triggered the watchdog were fixed. [05 §1 Mixins · ClientBlockChangeMixin.java:13 · 06 §9 history · 06 §9, MR 1.4.1 · 05 §§1–2; 06 §1 implementation map · ChunkTickets.java:6; NeoForgeChunkTickets.java:12]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget. The built path fit query reads blocks through the path's own chunk view, which never loads a chunk; an unloaded cell reads as air, so the answer is "fits" (BodyFit.java:168-182). A planned ground scan counts an unloaded chunk as no ground (engineering-backlog 3721).
- **Verdict on merit:** Theirs better. A sight line through an unloaded paddock must not generate terrain and stall the server.
- **Ruling in the way:** none. The implementation detail can be settled in F2.0 sensors and F2.1 combat within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Stop a look or clearance ray at the first unavailable chunk and return unknown, not air as the path query does — assert zero requested chunk loads for 100 animals facing the simulation boundary. Package: F2.0 sensors and F2.1 combat. Cost at 100 animals: One loadedness check per crossed chunk — zero forced loads and no saved data.
  - **b. Later** — Tracking beacon. A beacon that forces a chunk adds its ticket and releases it once it has found the animal (row 1954); a passive beacon reads saved positions and loads no chunk.
- **Cost and risk:** One loadedness check per chunk crossed, bounded by the query range. A herd at a chunk boundary forces zero loads — clients must not supply visibility results.

<a id="s133"></a>

### S133. Phase timings, workload staggering and flight diagnostics

- **Rows:** 1794, 1916–1917, 1939, 1970–1971, 3238 (7).
- **What it is:** The phase and navigation monitors measure different server work, and the entity clock can stagger scheduled checks. The earlier release claim of a 33% gain has no matched Nublar workload. FAUNA 1.2 (12 November 2026): the release reported 33 percent higher server performance without a comparable Nublar workload. A temporary watch traces one entity's flight for a chosen tick count, and a spin watch logs a grounded, unridden animal that turns 720° in 100 ticks while it moves less than 1.5 blocks, then stays quiet for 600 ticks (development builds only). [06 §9 history · 06 §9, MRF · 05 §1 Entity and world routes; 06 §1 · PerfClock.java:8 · 05 §1 Entity and world routes; 06 §1 · NavStats.java:15 · FlightWatch.java:12; SpinWatch.java:17-42]
- **In the paper today:** P20, I5, I8, C4, design D8 · verdict row: “Performance. Can one dense group still cost work that grows with the square of its size?” · verdict row: “Optimization. Is work spread over ticks and by distance?”
- **What Nublar has for the same job:** Planned BH.1, engineering-backlog 6994 onward. Test whole-herd server and client cost — D8/I5 stagger pose work and I8/C4 cover dense memory.
- **Verdict on merit:** Theirs better. Their spin watch and per-entity flight trace find an animal stuck turning in place or a flyer that behaves oddly, which tick timings alone do not show; Nublar's BH.1 measures times but has no such watch.
- **Ruling in the way:** none. The implementation detail can be settled in BH.1 performance within the stated gameplay rule.
- **Proposals:**
  - **a. Not for Nublar** — A home-made smoothed timer for server phases and navigation (smoothing 0.025): BH.1 measures with JDK Flight Recorder events (D415, which rules out a home-made timer), spark (D417) and the SmartBrainLib and herd sections, which give the same per-system and per-species times with no timer code in the mod.
  - **b. Already in the plan** — BH.1 Profiling (engineering-backlog 7017–7031): tick time per system with spark, JFR events for slow machine, network and herd ticks, Load B with 100 dinosaurs in five herds, and per-species search time, nodes per search and re-path spikes. F2.4 phases sensors by entity ID (line 4822). (Take now rows 1794, 3238.)
  - **c. Later** — R02e Pteranodon. A bounded per-entity flight trace for a chosen number of ticks, server and client side (row 1970).
  - **d. Improve** — In development runs, an animal on the ground and not ridden that turns 720° in 100 ticks while it moves less than 1.5 blocks logs one line with its activity, route and target, then stays quiet for 600 ticks, so an animal stuck at a gate is found (row 1971). Package: F2.0 herd movement. Cost at 100 animals: One yaw sum per grounded animal per tick in development runs only — zero in a release build.
- **Cost and risk:** A few numeric accumulators per measured phase rather than per resident. The 100-animal run pays timer reads — diagnostics stay server-local until an authorized request.

<a id="s134"></a>

### S134. Animal component lifecycle and saved state

- **Rows:** 857, 1909, 1911–1913, 1919 (6).
- **What it is:** The host sequences interaction, AI, physics, save/load and metadata callbacks. Component order and ownership determine which handler consumes an action and who persists it. Host interaction and rider inputs precede server components and the living event in the animal tick. [05 §1 Entity and world routes; 06 §1 · FaunaBase.java:2770; FaunaTick.java:12; FaunaComponentRegistry.java:20 · 05 §1 Entity and world routes; 06 §1 · FaunaComponentRegistry.java:56; IFaunaComponent.java:7 · 05 §1 Entity and world routes; 06 §1 · DragonBase.java:398; IFaunaInteractionHandler.java:9]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built Dinosaur save path: it writes a save version, its genome (`dino_data`), needs and their schedules, days without food and water, and its behaviour values, and reads them back (Dinosaur.java:780-799). Planned BH.1 (D391): `/projectnublar debug roundtrip` saves a dinosaur, loads it into a fresh copy, saves again and lists every changed field (engineering-backlog 7010–7011).
- **Verdict on merit:** Theirs better. A dinosaur restored by a chunk load must resume once with one owner, inventory and condition.
- **Ruling in the way:** none. The implementation detail can be settled in F2.1 entity lifecycle within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Each new saved part of a dinosaur (care, ownership, cargo) joins the D391 round-trip field list, is attached once on load, and is not created a second time when synced entity data arrives. Package: F2.1 entity lifecycle. Cost at 100 animals: Linear only in saved components on those 100 saves, with zero extra idle updates.
  - **b. Improve** — When two handlers can claim one keeper action (washing, tack, feeding, taming), a fixed order decides and the action triggers exactly once (row 1913). Package: F2.6 player interactions. Cost at 100 animals: One ordered check per keeper use — zero idle work.
- **Cost and risk:** A batch of 100 loads or saves performs at most one pass per record. Clients receive the relevant projected fields — UUID deduplication and atomic writes protect against duplicate bodies or lost items.

<a id="s135"></a>

### S135. Keeper diagnostics and developer overlays

- **Rows:** 1800, 3249 (2).
- **What it is:** The release history ties unexplained AI behaviour to observer feedback. A separate developer key toggles the roost diagnostic display. BoD 1.4 split from the library while shipping senses, memory and social relationships together, with the historical AI-quirks notice giving no measured effect on bug reports. [06 §9 and 08 topic 24 · 06 §9 MR 1.4; 08 topic 24 · 05 §2 Saved state and tracked state; 06 §§4,5,7 · KeyBindings.java:22; ClientForgeEvents.java:43]
- **In the paper today:** P13, I4, design D6 · verdict row: “Readable behaviour. Can a player see what a wild animal wants, or why to wait?”
- **What Nublar has for the same job:** Built Debug Stick, with a switch for its herd's debug visuals (DebugStick.java:51-63). Built hover box for block entities only (HoverBoxOverlay.java:73-89). Planned F2.0 (unchecked): the Debug Stick readout for operators and a dinosaur hover box for every player (engineering-backlog 3302–3304). Approved on 2026-12-08, not yet in the plan: P13 (one plain reason line for every player) and I4/design D6 (the holder's latest detection record on the Debug Stick).
- **Verdict on merit:** Nublar better. A keeper needs the reason an approach failed without reading another player’s private trust.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — Built: the Debug Stick and its herd visuals. F2.0 (planned, unchecked): the dinosaur hover box for every player and the operator readout. P13 (a public reason line) and I4/design D6 (a detection record for the Debug Stick holder) are approved for different audiences and wait for their plan entry.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s136"></a>

### S136. Climbing capability and missing traversal implementation

- **Rows:** 1524 (1).
- **What it is:** The Nightmare profile advertises climbing, but no functioning wall-climb route or usable climb physics was found in the studied build. Nightmare declares climbing but the shipped profile lacks usable climb physics and a live AI route (dead). The library itself has working wall-contact climbing: it starts on a forward push against a wall and reads the species' climb sheet, so a species with a usable sheet could climb (ClimbEngine.java:287-311). [06 §§1–4,8 · MonstrousnightmareEntity.java:40-41, fauna/physics.json:ground · ClimbEngine.java:287-311]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F3.1 (F26): an unpowered wire is a ladder for every living entity, a powered wire is not. Planned F2.7/F3.1: a hyper-intelligent Velociraptor that notices a dead fence section walks there and climbs out (feature-specs 1569, 1863; engineering-backlog 5752).
- **Verdict on merit:** Nublar better. Nublar plans climbing where it matters to a park, over a dead fence, with a rule a keeper can learn; FAUNA's wall climb ships unused by any species.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Free climbing of any wall: walls and fences are the keeper's containment, and climbing stays limited to an unpowered wire (F26) so a sound, powered paddock holds.
  - **b. Already in the plan** — F26 (unpowered wire as a ladder for every living entity) and the F2.7/F3.1 raptor climb-out at a dead fence section.
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

<a id="s137"></a>

### S137. Dormant species entries and empty guide class

- **Rows:** 1522 (1).
- **What it is:** Deathgripper has an identity and a rider pose but no registered live animal. A user cannot encounter it through the shipped species roster. Deathgripper has a roster ID and rider pose but no entity (dead). The guide builds its classes only from species with a gameplay profile and hides a secret species until the player has met it, so the dormant entry adds no empty chapter, and completion counts only the listed species. [06 §§1–4,8 · DragonType.java:24, assets/bookofdragons/rider_poses/deathgripper.json:seat · BookManager.java:97-104; ClassProgress.java:33-56]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9, a tablet design not yet in the plan. Field observations unlock facts for the individual player and L5 takes text from species data.
- **Verdict on merit:** Same. Both keep entries a player cannot meet out of the guide: BoD filters its shipped guide, and Nublar's tablet design unlocks facts only from the player's own observations.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Later** — Tablet. List a species only once it has an encounter or hatch route, as the shipped BoD guide filter does, so every chapter can be completed (design D9).
- **Cost and risk:** Zero runtime animals use the dead entry. Do not reserve a required discovery or allocate individual state for it.

<a id="s138"></a>

### S138. Optional wakes and water-surface rendering

- **Rows:** 1205, 1779 (2).
- **What it is:** A water integration can suppress duplicate wakes and adapts rendering to the optional mod — a historical version also needed a camera-horizon water fix. BoD 1.4.1 (7 November 2026): water showing at the camera horizon on 1.20.1 was corrected. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignWakes.java:18-29 · 06 §9 history · 06 §9, MR 1.4.1]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Planned R02d Mosasaurus. F2.1 and I6 specify a depth threshold and a separate shallower exit for surface swimmers. Planned F2.3: splash rings and ripples start where a leg, the snout or the tail crosses the water surface (feature-specs 2847). Nothing covers a second mod's wakes.
- **Verdict on merit:** Gap (Nublar has nothing for it). Their bridge adds their species to an optional wake mod's exclusion list, so a swimmer shows one wake; with such a mod installed, Nublar's ripples would draw beside a second wake.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Later** — R02d Mosasaurus. If an optional wake mod is present, add Nublar's species to its exclusion list so only Nublar's own ripples draw; prove the interface by a source check, as D472 asks.
  - **b. Already in the plan** — F2.3 contact ripples and splash rings where a body part crosses the surface (feature-specs 2847).
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s139"></a>

### S139. Flight turbulence, streaks and procedural motion controls

- **Rows:** 747–750, 1753 (5).
- **What it is:** Clients can scale flight turbulence separately from speed lines or procedural motion, making the sensation of speed configurable. turbulenceStrength scales fast-flight shake (default 1.0, range 0.0–3.0). [06 §7 · ModClientConfig.java:171 · 06 §7 · ModClientConfig.java:174 · 06 §7 · ModClientConfig.java:177]
- **In the paper today:** L1 (comfort).
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Client switches and a 0–3 strength scale for shake and speed streaks let a player turn down motion that makes them unwell; Nublar has comfort switches only as a pointer for later riding (L1).
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — D487 riding. Rider camera comfort switches for the three land mounts (L1): a shake strength from 0 to 3 with 1.0 as default, and speed streaks on or off. Turning both off must leave the server path identical.
  - **b. Later** — R02e Pteranodon. A comfort switch only for effects that a player watching the flyer sees, such as screen shake from a nearby dive or landing; the Pteranodon is not a mount.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s140"></a>

### S140. Fetching or scavenging for an owner

- **Rows:** 173 (1).
- **What it is:** A particular bonded species can bring found items to its owner — ordinary foraging for the animal's own hunger is a separate behaviour. Level 7 enables Terrible Terror to scavenge and bring items to its owner. [05 §2 Taming, 06 §5 · fauna/species/terrible_terror.json:drives.gates]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players.
- **What Nublar has for the same job:** Planned F2.7 quirk: the Item carrying gene lets a tame animal carry a few items for its owner, like a llama with a chest (feature-specs 2319). No animal finds an item and brings it back.
- **Verdict on merit:** Gap (Nublar has nothing for it). A tame animal that brings back an item its keeper dropped gives a hands-on enrichment game; Nublar's carrying gene only stores items.
- **Ruling in the way:** none.
- **Proposals:**
  - **a. Decision** — Decided N58 (lead, 2026-12-09): Yes, as a keeper game. A tame with the Item carrying gene brings back an item its owner dropped: within 16 blocks, one at a time, with the walk clips. Asked as: Should a tame animal with the Item carrying gene bring back an item its owner dropped? Today: the gene lets a tame animal carry a few items like a llama chest (F2.7); no animal picks up or returns an item. Options: No fetching; return only an item the owner dropped nearby, one at a time; fetch any item it finds. Recommendation: Return only an item the owner dropped within 16 blocks inside the paddock, one at a time, to the owner's feet, with the existing walk clips and no new clip, so it is a keeper game and not an item courier. Package: F2.7 quirks.
- **Cost and risk:** Check only the interacting pair among the 100, then synchronize a change of mount, inventory or hold. Clear the attachment on unload and validate player permission before altering control or items.

<a id="s141"></a>

### S141. Fireproof scalemail item and missing armour effect

- **Rows:** 369, 695 (2).
- **What it is:** The recipe yields an item that survives fire and stacks to 16. Its tooltip advertises wearer immunity, but the equipment effect has no implementation. The fireproof scalemail shaped recipe uses 8 #dragon scales, 1 slime ball to produce 1 fireproof scalemail. [06 §4 Recipes · recipe/fireproof_scalemail.json:pattern · 06 §§1–4 · FireproofScalemailItem.java:17, ModItems.java:139]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing provides scale-based fireproof player armour. F2.1 limits special dinosaur drops to the named tooth, claw and horn.
- **Verdict on merit:** No dinosaur use. A scale sample belongs in a park collection, but crafting fireproof armour from frequently harvested dinosaurs would reward farming hides.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — A scale sample belongs in a park collection, but crafting fireproof armour from frequently harvested dinosaurs would reward farming hides.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s142"></a>

### S142. Optional first-person hand gesture integration

- **Rows:** 1141, 1202 (2).
- **What it is:** An optional client hook supplies a first-person arm animation when another compatible mod is present. Punchy integration invokes optional arm poses and clips for caretaker gestures. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignArms.java:38]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.6 includes hand-feeding and its player action. Nothing specifies an optional first-person gesture adapter for a brush or another client animation mod.
- **Verdict on merit:** Gap (Nublar has nothing for it). A visible hand reaching for a calm animal could improve close handling without assigning trust for every click.
- **Ruling in the way:** none. Keep this with F2.6 handling after the grooming decision so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.6 handling after the grooming decision. Bind at most one optional first-person hand pose per brush action and use the ordinary client animation if the optional integration is missing.
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s143"></a>

### S143. Animal death drops

- **Rows:** 477–486, 1117 (11).
- **What it is:** Species death tables determine which materials drop and in what quantities, separately from chest loot and from renewable shearing. deadlynadder drops 3–5 deadlynadder scales on death with a 0–1 increment per Looting level. [06 §4 Loot · loot_table/entities/deadlynadder.json:pools · 06 §4 Loot · loot_table/entities/whispering_death.json:pools]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.1 Death and carcass (engineering-backlog 3626–3639): a carcass stays one in-game day; each player use takes one stage and drops 1 to 2 raw meat plus the Looting level; the last stage leaves the species' fresh bones at 9 in 10 each, plus tissue; the only special drops are the Velociraptor toe claw, the Triceratops horn and the T. rex tooth. D535 is the exception: a hunter swallows a much smaller kill whole, with no carcass and no drops (feature-specs 2913).
- **Verdict on merit:** Nublar better. The carcass system gives predators and keepers a use for a kill without making a scale collection its main reward.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.1 specifies the carcass stages, raw meat with Looting, fresh bones and tissue, and only the toe claw, horn and tooth as special drops. D535 covers only an eligible small kill that is swallowed whole and drops nothing.
- **Cost and risk:** Crafting, trading, generation or death triggers the work — 100 idle animals add no tick or sync traffic. Save rolled inventory or milestone once and reject duplicate rewards after reload.

<a id="s144"></a>

### S144. Species-specific prey and the native food web

- **Rows:** 1217–1224, 1871–1872 (10).
- **What it is:** Aquatic and terrestrial prey enter different entity tags. The authored prey list includes ordinary livestock and optionally named species supplied by other mods. The dragnlivestock optional entities entries participate through 2 tags. [06 §§3,4,8; 05 §2 Pack folder index · tags/entity_type/aquatic.json:values; tags/entity_type/dragon_prey.json:values · 05 §2 Pack folder index; 06 §§2–4,8 · tags/entity_type/aquatic.json:values]
- **In the paper today:** design D3, P10, I2 · verdict row: “Hunting. Do pack members coordinate?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities. Built entity tags `land_food_source` and `aquatic_food_source` (TagInit.java:17-18). Species data ranks prey by clade in three lists (D438, engineering-backlog 572). The cross-mod rule covers only plants and meat in diet lists (feature-specs 2917); no rule says how another mod's creature gets a clade.
- **Verdict on merit:** Theirs better. Their prey tags name other mods' livestock directly, with optional entries, so a hunter's live food web grows with the modpack; Nublar's clade rule has no way to place an outside creature in a prey clade.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — M0.B00, engineering-backlog 572–574, defines prey preferences, avoids and never-attacks by clade. F2.5 sets pack roles — P10/I2/design D3 addresses retention.
  - **b. Improve** — Define how a pack places another mod's entity type in a prey clade (for example, one entity tag per clade with optional entries) and skip the entry without an error when that mod is absent. Package: M0.B00 species data with F2.1 species core. Cost at 100 animals: One tag lookup per prey candidate already scanned — zero extra ticks.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s145"></a>

### S145. Projectile render geometry and colour over lifetime

- **Rows:** 1487–1494, 2824, 2829, 2834, 2837, 2840, 2843, 2848, 2852, 2855, 2858, 2862, 2866, 2871, 2876, 2882, 2888, 2894, 2899, 2905, 2908, 2911, 2915, 2920, 2926, 2932, 2938, 2940, 2944, 2949, 2952, 2955, 2959, 2964, 2970, 2976, 2982, 2987, 2992, 2997, 3003, 3008, 3014, 3019, 3025, 3030, 3035, 3040, 3044, 3049, 3053, 3056, 3060, 3065, 3070, 3075, 3081, 3087, 3376, 3379–3380, 3393, 3458–3491 (103).
- **What it is:** A visual recipe can draw a billboard, pixel quad, cube, beam or animated model. The curves, colour bands and geometry can change independently of the projectile hit test. An emitter may render a textured billboard with frame timing, optional flat orientation, spin, emissive lifetime and selected blend. The WD rings render settings are unused. [05 §2 Attack field defaults · BillboardRender.java:23, BillboardStrategy.java:16 · 05 §2 Attack field defaults · BeamRender.java:10, BeamStrategy.java:8 · 05 §2 Attack field defaults · ModelRender.java:16, ModelBodyRenderer.java:19]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Planned F2.3 Dilophosaurus spit (D504): a small ragged black glob with trailing flecks flies in an arc, lands as a round splash and leaves a black splat that stays a short time (feature-specs 2812). Ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Theirs better. One recipe can give a shot a billboard with frame timing, spin and size and colour curves, so a pack can change how a shot looks; Nublar's spit is one fixed authored effect.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — Beams, cubes, animated models and emissive materials for shots: the park's one projectile is the Dilophosaurus spit, a dark glob that needs none of them.
  - **b. Already in the plan** — D504/F2.3: the glob, its trailing flecks, the splash and the short-lived splat.
- **Cost and risk:** Cost follows visible shots and their active emitters, not the number of animals or skins: a few Dilophosaurus spits at a time in a park. Cap the emitters per shot, draw them within 32 blocks only, and keep the hit test on the server.

<a id="s146"></a>

### S146. Particle cooling, lifetime and movement

- **Rows:** 1486, 2820–2823, 2825–2828, 2830–2833, 2835–2836, 2838–2839, 2841–2842, 2844–2847, 2849–2851, 2853–2854, 2856–2857, 2859–2861, 2863–2865, 2867–2870, 2872–2875, 2877–2881, 2883–2887, 2889–2893, 2895–2898, 2900–2904, 2906–2907, 2909–2910, 2912–2914, 2916–2919, 2921–2925, 2927–2931, 2933–2937, 2939, 2941–2943, 2945–2948, 2950–2951, 2953–2954, 2956–2958, 2960–2963, 2965–2969, 2971–2975, 2977–2981, 2983–2986, 2988–2991, 2993–2996, 2998–3002, 3004–3007, 3009–3013, 3015–3018, 3020–3024, 3026–3029, 3031–3034, 3036–3039, 3041–3043, 3045–3048, 3050–3052, 3054–3055, 3057–3059, 3061–3064, 3066–3069, 3071–3074, 3076–3080, 3082–3086, 3419–3427 (221).
- **What it is:** Emitters simulate growth, cooling, fading and an ordered chain of motion modifiers per particle — different emitters within a single attack can use different physics. Visual simulation supports grow-in, cooling, shrink, flicker and optional collision over a default lifetime of 60 ticks; the default motion list is empty and shrink is off. The WD rings motion settings are unused. [05 §2 Attack field defaults · EmitterSim.java:19-30, ParticleSim.java:32-47 · 05 §2 Ranged definitions and emitter tuning · attacks/flaming_drool.json:emitters[0].sim · 05 §2 Ranged definitions and emitter tuning · attacks/fury_bolt.json:emitters[4].sim.movement[0]]
- **In the paper today:** 3.5 Own animation runtime, GPU skinning and instancing, GPU particles, simulated water waves.
- **What Nublar has for the same job:** Planned F2.3 named effects with their own lifetimes and fades: ring and puff sprites that break up with age, a mist puff that lives 1.0 to 1.5 s, breath rings that widen and fade, drink strands that thin out in about 2.5 s (engineering-backlog 4400–4401, feature-specs 2808–2812). Ordinary rendering without own shaders (D69/D355).
- **Verdict on merit:** Theirs better. Each of their emitters sets its own lifetime, grow-in, shrink and motion list, so parts of one effect can age differently from data; Nublar sets life and fade per named effect in code.
- **Ruling in the way:** D69/D355 retain ordinary rendering without a mod-specific shader. Keep the graphics rule, since the six-species park must remain usable on both loaders with ordinary rendering.
- **Proposals:**
  - **a. Not for Nublar** — The temperature and cooling model and the ordered chain of motion modifiers (wind and the like) per particle: the six species have no fire or heat effect, and their effects drift and fade without a simulated force.
  - **b. Already in the plan** — F2.3 gives each named effect its lifetime and fade (dust and puff sprites that break up with age, the mist puff life of 1.0 to 1.5 s, drink strands of about 2.5 s).
- **Cost and risk:** Cost scales with visible particle count, affected light positions and viewers. Keep gameplay collision server-side and cap client emitters or temporary lights — do not persist cosmetic particles.

<a id="s147"></a>

### S147. Authoritative damage tags and status attribution

- **Rows:** 1142, 1922–1924 (4).
- **What it is:** Damage tags distinguish shots, spikes and ordinary contact attacks so observers and victim effects can process the relevant source. Pack-defined shot damage groups projectiles such as arrows and tridents with optional wind charge. [05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/shot.json:values · 05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/spikes.json:values · 05 §1 Entity and world routes; 06 §1 · data/faunaengine/tags/damage_type/strike.json:values]
- **In the paper today:** P2, P5, P27, designs D1 and D7 · verdict row: “Combat. Does the server place hit parts without a client's rendered pose?”
- **What Nublar has for the same job:** Built Dinosaur as the entity foundation. F2.1/D403 plans server-located body parts — C1 carries the one-set restore test and I8 carries protection against a repeated strike.
- **Verdict on merit:** Theirs better. Their shot, spike and strike groups are tags a pack can extend (an optional wind charge joins the shots), so a new projectile gets the right reaction; Nublar forwards the source and the struck part but has no source groups.
- **Ruling in the way:** D403 gives the server authority over body parts. Keep the server authoritative: two visitors looking from opposite sides of a fence must see the same damage outcome.
- **Proposals:**
  - **a. Already in the plan** — D06/F2.1 forwards one source with the struck section and its multiplier (engineering-backlog 3696) — P2/P27/design D1 uses attributable harm. Neither sorts damage into groups.
  - **b. Decision** — Decided N66 (lead, 2026-12-09): Yes, three groups. A shot leaves a puncture or a stuck arrow, a strike a bite or scratch, a spike a scratch. A data pack can extend the groups. Asked as: Should the kind of wound mark follow a group of damage sources that a pack can extend? Today: D485 places wound decals where each hit lands, sized by the attacker, and N36 keeps arrows stuck; no rule sorts damage by source. Options: Keep the attacker size alone; add shot, strike and spike groups as damage-type tags. Recommendation: Three tag groups a pack can extend — a shot (arrow, trident, mob projectile, optional wind charge) leaves a puncture or a stuck arrow, a strike leaves a bite or a scratch sized by the attacker, a spike leaves a scratch. Package: F2.3 wounds with F2.1.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s148"></a>

### S148. World-level ledgers and offline record ownership

- **Rows:** 1938 (1).
- **What it is:** A version adapter locates persistent world-level ledgers and delegates their serialization, independently of the live entity record. A world-save adapter retrieves persistent ledgers and lets each ledger write itself. The BoD registry is one server-wide record keyed by animal UUID and by owner. [05 §§1–2; 06 §1 implementation map · Saved.java:10; SavedBook.java:7; SavedImpl.java:10 · DragonRegistryData.java:22-35]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** B2 approves a park roster with condition and location. Nothing yet specifies an authoritative world index for unloaded specimens — the park membership definition waits for the tablet. Built: a per-level `SavedData` owner for power networks (PowerNetworkManager.java:96-106), so the world-save facility exists.
- **Verdict on merit:** Theirs better. Their server-wide registry keeps one record per animal while it is unloaded; Nublar has the save facility and an approved roster but no animal index.
- **Ruling in the way:** none. The implementation detail can be settled in Tablet B2 backlog within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Keep one roster record per animal UUID for the whole server, with its dimension and place as fields. A spawn, a dimension change, an unload or a death updates the record in place without loading the animal — opening the roster must load zero animal chunks. Package: Tablet B2 backlog. Cost at 100 animals: At most one entry per park animal, 100 entries for 100 animals, and no idle polling.
- **Cost and risk:** One UUID-indexed entry per animal, 100 for this park. Writes are event-driven and tablet reads use saved state — reject duplicate identity or a read from another park.

<a id="s149"></a>

### S149. Entity tracking fields and update precision

- **Rows:** 1972 (1).
- **What it is:** Server state is discretized before being published: position-related motion, angles and reservoirs use different precision so tiny changes need not dirty a field. Tracked motion uses steps of .005, angles .1 degree and reservoirs .5 before publication. [05 §§1–2; 06 §1 implementation map · Quantum.java:3]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built synced fields on each dinosaur: genome data, family and mate UUIDs, growth-stage flags, group leader, head position (a vector), the one-shot action byte, the travel flag, and hunger, thirst and stamina as floats (Dinosaur.java:167-180, 785-787). F2.1 plans server-authoritative movement and part state — the ledger's three precision cutoffs are a possible improvement.
- **Verdict on merit:** Theirs better. Quantized fields reduce bandwidth while leaving nearby visitors a stable view of motion.
- **Ruling in the way:** none. The implementation detail can be settled in BH.1 entity sync within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — Before the dirty comparison, quantize the synced head position to 0.005 block and the synced hunger, thirst and stamina values to 0.5; the server keeps full precision for every rule. Package: BH.1 entity sync. Cost at 100 animals: At most one comparison per field already sampled — 100 still animals send no changed-field packets.
- **Cost and risk:** With 100 tracked animals and multiple observers, bytes scale with recipients and changed fields. Cache static projections, reject oversized or unauthorized input and never persist display-only copies as authority.

<a id="s150"></a>

### S150. Alternative model replacement, arms and rider-layer compatibility

- **Rows:** 1201, 1783 (2).
- **What it is:** Optional replacement-model handling and a later rider-model compatibility fix affect what a player sees when custom cosmetic layers and mounting meet. BoD 1.4.1 (7 November 2026): rider-model conflicts were corrected. [05 §§1,2 Platform boundary, 06 §§1,8–9 · ForeignModels.java:19 · 06 §9 history · 06 §9, MR 1.4.1]
- **In the paper today:** L1 (seat and rider animations only).
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned alternative model replacement, arms and rider-layer compatibility system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A visitor’s cosmetic model should not disappear merely because the player mounts a dinosaur.
- **Ruling in the way:** none. Keep this with D487 riding so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — D487 riding. Verify one rider with alternate player layers and one vanilla rider share the same seat transform and preserve cosmetics after dismount.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s151"></a>

### S151. Species-specific attacks and hunt approach

- **Rows:** 261, 280, 308, 3368 (4).
- **What it is:** AI can reserve a special attack for a particular situation, gate the approach by reach, and prefer melee while hunting even if ranged fire is available. AI starts its approach at .8 times upcoming strike reach with body widths and a 3.25-block coarse allowance. [05 §2 Melee · OmniMeleeAttackHandler.java:185, 484-487 · 05 §2 Melee · CombatReach.java:17 · 05 §2 Ranged · Engage.java:46-55, 91]
- **In the paper today:** P7, P10, P26, I2, designs D3 and D4 · verdict row: “Does a lone hunter's approach vary by individual?”
- **What Nublar has for the same job:** Planned F2.0. CORE and ordered activity priorities arbitrate behaviour — data and genes vary thresholds inside eligible activities. Planned F2.1 (D335): `attack_reach` counts from the striking bone at the hit tick. Planned F2.6: the spit needs a target inside 10 blocks and 20 ticks of sight, and a blind target gets a bite.
- **Verdict on merit:** Theirs better. Their AI picks the move by situation (melee on a hunt, a reserved move only where it fits, each move gated by its own reach); Nublar's approved approach styles (D4) end a Dilophosaurus approach in "bite or spit" with no rule for which.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 provides hunt roles and target selection. Approved on 2026-12-08 and not yet in the plan: P7/P26/design D4 (the individual approach: stalk, stalk from the rear or rush) and P10/I2/design D3 (pursuit after loss of sight).
  - **b. Decision** — Decided N64 (lead, 2026-12-09): Spit on hunts too. A Dilophosaurus may open a hunt with a spit and then bite; it also spits at a player or a threat it warns or defends against. (The recommendation was to bite only on a hunt.) Asked as: Which attack may a Dilophosaurus use on a hunt, and which when it warns or defends? Today: design D4 ends its approach in "bite or spit"; F2.6 sets the spit's range, sight time and cooldown, and a blind target gets a bite. Options: Spit and bite in both; spit only at a player or threat it defends against, bite to kill prey; spit first in both. Recommendation: Spit at a player or a threat it warns or defends against, and bite on a hunt, so the spit blinds an attacker while a hunt ends in a visible bite. Package: F2.6 Dilophosaurus.
- **Cost and risk:** At 100 animals only actual strikes, injuries, calls or expiries need this work. The client receives the outcome — the server checks source, target and occurrence so parts or reloads cannot multiply damage.

<a id="s152"></a>

### S152. In-game settings and accessibility

- **Rows:** 795, 1749–1750 (3).
- **What it is:** An in-game settings screen exposes client options. Early hints mention accessibility and editing settings but do not identify all the original switches. The client config screen exposes settings by area using lists, sliders, style and wind subpages. [06 §§2,5–7 · DragonConfigScreen.java:26, WindCompatScreen.java:7; ConfigList.java:36; ValueSlider.java:8; DragonSettings.java:8 · 06 §9 history · 06 §9, CF 1.2 hint; ModClientConfig.java:17 · 06 §9 history · 06 §9, CF 1.2 hint; DragonConfigScreen.java:26]
- **In the paper today:** L1 (mount comfort), B1/design D9 (readable guide).
- **What Nublar has for the same job:** Planned F2.3: one screen-shake level per client (D324) with a client off switch, distance falloff (D395), and the shake multiplied by the vanilla Distortion Effects setting (D396) (engineering-backlog 4382–4389). Planned BH.1: Nublar's own config screen with a local, a server and a client part, a Reset button on each row, an "Effects quality" preset (Low, Medium, High) and a cost label next to each effect switch (D356, D434; engineering-backlog 7080–7088). B1/D9 and L1 carry later reading and mounted comfort work.
- **Verdict on merit:** Same. Accessible text and configurable discomfort effects help a keeper play without modifying a settings file.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — D396 (shake follows Distortion Effects) for accessibility, D395 for distance, and the BH.1 config screen with presets, Reset buttons and cost labels (D356, D434). L1 keeps mount comfort with later riding (D487). The old release hint gives no exact switch to port. (Take now row 1749.)
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s153"></a>

### S153. Releasing a stored animal atomically

- **Rows:** 210–212, 1975 (4).
- **What it is:** A distant recall can remove a live animal into storage and later materialize it — an unloaded location or rejected destination is a possible failure. A distant call serializes and removes the dragon, then respawns it behind the caller, about 20 blocks up for fliers. If the stored body fails to decode or the world refuses it, the record goes back into storage. [05 §2 Orders, 06 §§4–6 · WhistleStable.java:135 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:72 · 05 §2 Orders, 06 §§4–6 · WhistleStable.java:156-177; LegacyStacks.java:7; TerrainUtils.java:13]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage (storage rejected).
- **What Nublar has for the same job:** §3.6 rejects whistle storage. The plan has no pocket-stable item with a two-phase release — D532 prey handling currently concerns physical contacts. There is no planned releasing a stored animal atomically system.
- **Verdict on merit:** Gap (Nublar has nothing for it). If a later transport stores a living animal, a failed release must leave exactly one recoverable animal.
- **Ruling in the way:** none. §3.6 rejects whistle storage; D532 covers grip, shake, throw and carry, not storing an animal in an item.
- **Proposals:**
  - **a. Later** — Only with a separately approved animal storage or transport design (none exists; no package yet). Admit one UUID only after the destination accepts it — if that fails, retain exactly one stored record, as BoD does.
  - **b. Not for Nublar** — Do not let a whistle remove a live adult from its paddock on demand — the failure-atomic restore above applies only if a later authorized transport stores it.
- **Cost and risk:** No charge until release. A stored animal needs one authoritative UUID and one commit on the server — roll back if placement fails so 100 transfers cannot create copies.

<a id="s154"></a>

### S154. Egg-item save upgrades

- **Rows:** 1774 (1).
- **What it is:** The 1.4.1 history reports that old eggs disappeared when egg content was removed. This is evidence of a migration failure, not a surviving hatching mechanic: the studied build's offspring factory returns nothing. BoD 1.4.1 (7 November 2026): egg content was removed and older eggs reportedly disappeared. [06 §9 history · 06 §9, wiki dragon-egg attribution; DragonBase.java:306-309]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F1.9 keeps a species and development state for each egg — the Incubator saves turn time and angle. The placed egg is an entity that stores its hatch game time and a copy of the `DinoData`, and hatches at once on chunk load if that time has passed (engineering-backlog 2510–2514). M0.B00 redirects named species, but there is no specified removed-egg format migration.
- **Verdict on merit:** Gap (Nublar has nothing for it). Neither mod migrates an egg across a format change: BoD's record is a reported loss, and Nublar's eggs persist within a version only.
- **Ruling in the way:** none. The implementation detail can be settled in F1.9 eggs and hatching within the stated gameplay rule.
- **Proposals:**
  - **a. Improve** — When an egg ID or format changes, migrate its species, genome and incubation progress once — verify a nearly hatched egg yields exactly one original offspring. Package: F1.9 eggs and hatching. Cost at 100 animals: One migration per old egg, zero adult tick or sync cost.
  - **b. Later** — F1.9 eggs and hatching. Exercise the migration with one egg in inventory and one placed beside the Incubator before changing any saved egg identifiers.
- **Cost and risk:** Pay once when a legacy egg is read. No adult tick or rendering impact — retain genome and remaining incubation to prevent a free reroll or two hatchlings.

<a id="s155"></a>

### S155. Rider HUD layout editor

- **Rows:** 794 (1).
- **What it is:** Players can drag HUD groups to different anchors and retain the positions — eye-level keeper information and mount instruments occupy different display spaces. A drag-and-drop HUD editor snaps anchors to thirds and clamps widgets inside the screen. [06 §§2,5–7 · ModClientConfig.java:345, HudPlacesScreen.java:13; 06 §9 BoD 1.4.2, 2026-11-18]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned rider hud layout editor system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A player with limited vision may need separate anchors, but moving every gauge is not necessary for basic riding.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Try two fixed instrument placements at the smallest supported GUI size before offering free placement.
- **Cost and risk:** Only the local user, selected animal or authorized operator incurs the action. Avoid 100-animal HUD scans, save local preferences and validate every debug or inventory mutation on the server.

<a id="s156"></a>

### S156. Alternate species model selection

- **Rows:** 753, 1519 (2).
- **What it is:** An optional alternate style uses species-specific substitute art only if the corresponding client model actually exists. nbdDragons lists the species using alternate NBD art when available (default empty list). In 1.4.2 the selector is development-only: it returns false in a production build even when the model exists and the list names the species. [06 §7 · ModClientConfig.java:190, 306-307 · 06 §§1–4,8 · DragonStyles.java:15; DragonStylesScreen.java:18]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Built DinosaurRenderer as the display entry point. F2.2/F2.3 plans CPU-baked skins with bounded cache (C3) and ordinary rendering without own shaders (D69/D355). There is no planned alternate species model selection system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A resource pack can offer a stylistic model without changing the specimen’s genetics.
- **Ruling in the way:** none. Keep this with F2.2 post-Beta resource packs so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — F2.2 post-Beta resource packs. Test one optional model override with the same saved genome, keeping the ordinary species model when the asset is missing. The idea stands on its own merit as a pack fallback; the source never shipped it to players.
- **Cost and risk:** At 100 distinct skins the primary pressure is client cache or GPU memory — static resources need no animal tick or save. Bound client allocation and never accept appearance data as proof of a hit.

<a id="s157"></a>

### S157. Despawn and persistence for unloaded wildlife

- **Rows:** 255–257 (3).
- **What it is:** Distance, age and exposure can remove a wild individual. Ownership, a resident claim and other persistence conditions exempt certain animals. Despawn requires 600 ticks of life, more than 64 blocks of separation and 6000 unwatched ticks before a .0005 chance each tick. [05 §2 Wild population · DespawnRule.java:13 · 05 §2 Wild population · FaunaBase.java:3630 · 05 §2 Wild population · FaunaBase.java:3614]
- **In the paper today:** 3.5 Wild adult spawning, roosts as homes, whistle storage.
- **What Nublar has for the same job:** Planned F1.1–F1.9. A player obtains a species through fossil or amber, DNA, printed egg and incubation — F2.5 supplies further births. Built: every dinosaur requires persistence, so none despawns (Dinosaur.java:935-938).
- **Verdict on merit:** Theirs better. Both keep a valuable animal through an unload — Nublar every dinosaur, BoD tame, roosted, paired and other lasting animals — and BoD also thins wild animals nobody watches, applying the same chance over the time a chunk was away; Nublar has no wild turnover.
- **Ruling in the way:** F1.1–F1.9 and the paper §3.6 retain the fossil-to-egg route. Keep cloned founders, since finding a free adult or teleporting one past a fence bypasses a central park investment.
- **Proposals:**
  - **a. Already in the plan** — Built: every dinosaur requires persistence and never despawns. F2.0/F2.4 follow game time for needs and cooldowns when ticks are skipped (engineering-backlog 117, 159–161). Keep the park specimen when nobody is nearby.
  - **b. Not for Nublar** — Despawning unwatched wild animals: every Nublar dinosaur is a cloned founder or the young of the player's own animals, so removing one that nobody watches would delete the player's lab work.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

<a id="s158"></a>

### S158. Template pool weights and block processors

- **Rows:** 1126, 1128–1129, 3756–3782 (30).
- **What it is:** Template-pool weights select structure pieces and a processor changes blocks as pieces are placed — individual structures reuse this machinery. Pack authors edit weighted structure selection and placement in bod/data/bookofdragons/worldgen/structure_set (5 shipped files). The unnumbered boulder roost template is absent from the shipped cave selection pool. The roost processor turns a marker block into a roost controller with its archetype set as the piece is placed. [05 §2 Pack folder index · data/bookofdragons/worldgen/structure_set/roost_barrens.json:structures · 06 §4 Structures · worldgen/processor_list/dragon_spawn.json:processors; DragonSpawnProcessor.java:37-53 · 06 §4 Structures · worldgen/template_pool/roost_barrens.json:elements[0]; structure/stoker_den.nbt (manifest only)]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils. The digsites are jigsaw structures, data only: optional pieces use pools with an empty fallback, and paleontologists and golems stand at fixed spots through mob pools or a data marker (engineering-backlog 6633–6641).
- **Verdict on merit:** Theirs better. Their processor turns a marker into a configured block as a piece is placed, so one template can carry live machinery; Nublar's digsites have no placement step beyond pools and data markers.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1 jigsaw site assembly (engineering-backlog 6633–6641): deposit, tents, loot chests with their own tables, paleontologists and a golem through pools and data markers, `/locate` with no code.
  - **b. Improve** — Use vanilla processors, pools and data markers first; add a Nublar placement processor only for a digsite block that needs data set at placement and that a data marker cannot give. Package: F4.1 digsites. Cost at 100 animals: One check per placed block of a digsite piece, at world generation only — zero animal work.
- **Cost and risk:** A pack or loader creates shared records once — 100 animals reuse them. Client projection changes on reload or join — partial publication or malformed external data is the main risk.

<a id="s159"></a>

### S159. Airframe tuning by body shape

- **Rows:** 1467–1474 (8).
- **What it is:** Flight body plans adjust separate airborne response coefficients, allowing a flapping, soaring or hovering species to feel different while sharing a controller. The flight plan sets top speed by build (falcon 0.9, condor 0.98, sparrow 0.85, hummingbird 0.75, loong 1.1). [05 §2 Body plans · fauna/physics.json:body_plans.*.top_speed · 05 §2 Body plans · fauna/physics.json:body_plans.*.bank_yaw]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R02e Pteranodon, D392/D484, L2. Air travel, glide and landing await the species and its approved flight clips.
- **Verdict on merit:** Theirs better. Differences in turning, dive and lift can give a later flyer its own silhouette in motion.
- **Ruling in the way:** D392/D484 defer species flight to R02e and its clips. Keep the R02e timing, since the first useful test requires a flying animal with the appropriate motion.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Use one aerial body profile for the first flyer and test its bank, inertia and lift independently before adding another airframe.
- **Cost and risk:** One shared coefficient set per airframe (five in the source), read by each active flyer's flight update — values such as stall speed are read while it flies. Work follows the number of animals in the air, not the park's 100 animals.

<a id="s160"></a>

### S160. Roost habitat mutations, claim footprint and saved module upgrade

- **Rows:** 225–226, 1743 (3).
- **What it is:** An installed habitat module records the archetype and decoration seed. A bounded survey captures the footprint once and older controllers upgrade that footprint into module data. A one-time Manhattan flood out to 32 records the footprint of a generated structure. [05 §2 Roosts, 06 §§2,4 · HabitatModule.java:7 · 05 §2 Roosts, 06 §§2,4 · StructureFootprintModule.java:28-49; ModBlockEntities.java:12 · 06 §1 Network, §§5–6 · RoostControllerBlockEntity.java:30]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned R03 (Release 1): the aquatic enclosure rule — a water body is an enclosure when solid blocks or fences close its shore — and an acceptance check for a closed pool, an open shore and an underwater link (engineering-backlog 7258, 7263). The enclosure marker waits on the Unassigned backlog (line 7281). Enclosure space is not a stress input (feature-specs 2954). Nothing stores or upgrades a surveyed footprint.
- **Verdict on merit:** Theirs better. A footprint surveyed once, saved and upgraded with the mod lets a builder change an enclosure without a full resurvey; Nublar's planned water check has no stored footprint.
- **Ruling in the way:** none.
- **Proposals:**
  - **a. Later** — The enclosure marker (Unassigned backlog). A general land enclosure that caches its footprint once and upgrades its saved data with the mod; carry the 32-block flood as an upper-bound comparison.
  - **b. Already in the plan** — R03 aquatic enclosure rule and its check for a closed pool, an open shore and an underwater link.
  - **c. Improve** — Survey a water enclosure once, save its footprint, and survey again only when a block on its shore changes; upgrade an older saved footprint instead of dropping it. Package: R03 aquatic enclosure. Cost at 100 animals: One bounded survey per enclosure on a change — zero work per animal tick.
- **Cost and risk:** A claim, bed search or footprint can inspect many blocks — stagger work for 100 residents and cache the result. Save the controller and resident IDs — confirm occupancy on load before awarding capacity.

<a id="s161"></a>

### S161. Allele dominance and colour blending

- **Rows:** 2–7 (6).
- **What it is:** Paired alleles are resolved by rarity and zygosity. Equal tiers can blend colours, while structural alleles choose a part without a colour blend. The lower of two rarity modifiers wins, turning default allele weights 40/30/20/10 into 64/27/8/1 percent before pool fallback. [05 §2 Genome · ModifierConfig.java:75; 06 §9 BoD 1.4, 2026-10-27 · 05 §2 Genome · PaletteLayerResolver.java:103]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance).
- **What Nublar has for the same job:** Built: `getBreedOffspring` only creates the baby entity, and `spawnChildFromBreeding` copies the mother's genome to it (Dinosaur.java:1706-1727). F2.5 plans two-parent midpoint and spread for numerical traits and one-parent choice for categorical traits (engineering-backlog 5328–5331).
- **Verdict on merit:** Theirs better. A paired allele can stay hidden and show in a later generation, and equal-rank colours blend (45:55); BoD applies this to generated coats even though its breeding is off. Nublar's choice traits copy one parent's visible value.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F2.5 chooses a parent for each colour layer, skin, horn set, horn colour, special gene and morph, plus the morph roll (engineering-backlog 5331). Keep the actual inherited value available for editing in F1.5. It stores no hidden allele.
  - **b. Decision** — Decided N71 (lead, 2026-12-09): Yes, colour layers only. An animal can carry a hidden second colour that can show in its young. The Sequencer shows it; colours never blend. Asked as: Should a dinosaur carry a hidden second colour allele that can show in its young? Today: F2.5 takes each colour layer from one parent; an animal carries only the colour it shows. Options: Keep one-parent choice; hidden carrier alleles for colour layers with a dominance order; carriers plus a blend of equal-rank colours. Recommendation: Hidden carriers for colour layers only, with the carried allele readable where the genome is edited (F1.5) and no blending, so a breeder can still plan while two parents can give a colour neither shows. Package: F2.5 breeding with F1.5 editing.
- **Cost and risk:** Two alleles per expressed locus are resolved at hatch or edit. A hundred existing adults need no repeated blend — the server persists the selected expression.

<a id="s162"></a>

### S162. Offspring mutation and new structural alleles

- **Rows:** 29–32, 2565–2572 (12).
- **What it is:** Dead in BoD: mutation settings apply to inherited alleles, individual palette slots and structural genes, but the shipped offspring factory returns no offspring and never calls the crossover path. Dead in BoD, inherited alleles mutate independently at .02 by default. [05 §2 Genome · GeneticsCrossover.java:69 · 05 §2 Genome · GeneticsCrossover.java:156 · DragonBase.java:306-309]
- **In the paper today:** verdict row: “Genetics. Does a baby inherit from both parents?” (parental inheritance).
- **What Nublar has for the same job:** Built: `getBreedOffspring` creates the baby entity, and `spawnChildFromBreeding` copies the mother's genome to it (Dinosaur.java:1706-1727). F2.5 plans two-parent midpoint and spread for numerical traits and one-parent choice for categorical traits, plus the normal `editing.morph_chance` roll (engineering-backlog 5328–5331). The Unassigned backlog holds gene mutation in the Sequencer and mutation from sibling breeding (line 7286).
- **Verdict on merit:** Nublar better. Explicit editing gives the keeper a way to introduce new traits without silently changing a carefully bred line.
- **Ruling in the way:** none. Retain the current scope for this system.
- **Proposals:**
  - **a. Not for Nublar** — Generic random structural changes at every hatch: they would silently change a carefully bred line, and the Sequencer already offers an intentional route to a changed trait.
  - **b. Already in the plan** — F2.5 keeps the normal morph-chance roll on bred young (`editing.morph_chance`).
  - **c. Later** — Unassigned backlog: gene mutation in the Sequencer and mutation from sibling breeding.
- **Cost and risk:** At 100 animals the server rolls or converts only at creation, breeding, edit or load — clients display the saved result. Persist each result once and validate edits server-side to prevent rerolling.

<a id="s163"></a>

### S163. Colour taxonomy and distance calculations

- **Rows:** 15–16, 2226–2564, 3098 (342).
- **What it is:** A circular family and shade taxonomy measures the distance between palettes, while the fine comparison measures component differences. The catalogue entries implement the comparison, separate from the decision to link layers. The taxonomy counts circular distance among six hues twice and adds the maximum saturation, temperature or lightness difference for a coarse match. [05 §2 Genome · PaletteCoord.java:23 · 05 §2 Genome · PaletteCoord.java:40]
- **In the paper today:** P16, design D13 (family choice only).
- **What Nublar has for the same job:** Planned F2.2, with P16/design D13 for fresh clones. Species define editable layers, sex-specific textures and albino/melanistic tints.
- **Verdict on merit:** Theirs better. A reusable family-distance lookup permits economical variations within a recognisable species coat.
- **Ruling in the way:** P16/design D13 restricts correlated colours to unset layers on a new clone. Keep P16’s fresh-clone limit, since a new family draw must not erase an inherited or edited layer.
- **Proposals:**
  - **a. Already in the plan** — F2.2 exposes primary, secondary and layer colour editing. P16/design D13 covers the fresh-clone choice by hue only: another layer's palette is picked inside the body hue ± a span, and its saturation and lightness roll within the palette's range. Neither ranks candidates by saturation, temperature or lightness.
  - **b. Decision** — Decided N70 (lead, 2026-12-09): Yes, hue and lightness. A matching colour must also lie within one lightness step of the layer it follows. Asked as: Should a fresh clone's matching colours also follow the body's lightness, not only its hue? Today: P16/design D13 matches hue within a span; saturation and lightness roll freely within the palette. Options: Keep hue-only matching; add lightness to the match; rank candidates by a coarse and a fine distance over hue, saturation, temperature and lightness, as the source does. Recommendation: Add lightness to the match — a candidate must lie within the hue span and within one lightness step of the body — so a family looks related in brightness too, while saturation and temperature stay free. Package: F1.5 lab hatch roll with F2.2 appearance.
- **Cost and risk:** A pack-wide distance table is computed at reload. One fresh clone looks up its family — 100 loaded adults incur zero updates, and clients do not choose the authoritative coat.

<a id="s164"></a>

### S164. Keeper cooperation with hunting and live prey

- **Rows:** 113–115, 1410, 1415, 1417, 1420, 1423, 1425, 1429, 1431, 1446, 1452 (13).
- **What it is:** Helping against a real combatant, damaging the animal’s current prey and presenting leashed live prey pay distinct owner-attributed rewards. Defending the animal against an existing enemy credits the player's intervention. [05 §2 Taming, 06 §§2,5 · Knowledge.java:469-486, 849 · 05 §2 Taming, 06 §§2,5 · FaunaWorldEvents.java:160]
- **In the paper today:** 3.5 Trust credit for a player seen defending a mate.
- **What Nublar has for the same job:** Planned F2.6 (feature-specs 3167–3193). Calm proximity within 16 gives +1 trust/minute, a qualifying hand feed gives +10 per two minutes, and the threshold is 100 divided by tamability. Planned F2.0/F3.3 also credits the keeper who filled a qualifying feeder. A live-bait kill lowers the animal's stress by 20, with no trust (feature-specs 2954; live bait for the Velociraptor and the Dilophosaurus, 2197–2198).
- **Verdict on merit:** Theirs better. They tell apart three keeper acts — defending the animal against an existing enemy, helping its hunt and delivering live prey — and credit each on its own; Nublar credits only proximity and feeding.
- **Ruling in the way:** D163/D286/D495 retain hand feeding, proximity and a single taming threshold. Keep the single trust threshold: park tending should progress while a keeper spends time with the herd.
- **Proposals:**
  - **a. Not for Nublar** — Trust for hitting the animal's current prey and double credit for leash-delivered live prey: both reward a keeper for making kills inside the paddock; normal hunting and live bait still feed the animal.
  - **b. Decision** — Decided N51 (lead, 2026-12-09): Yes, +5 once per attack. A keeper who hits an attacker of a tame animal gains its trust. Never for hitting its prey. Asked as: Should a keeper who fights off an attacker of a tame animal gain its trust? Today: trust comes only from calm proximity, hand feeds and feeder fills (D286, D495). Options: No credit; a one-off trust gain for hurting an animal or player that attacked this animal in the last few seconds. Recommendation: A one-off gain (start value +5, set in playtest) once per attack, only against an attacker of this animal and never for hitting the prey it hunts. Package: F2.6 taming.
  - **c. Already in the plan** — A live-bait kill lowers stress by 20, apart from trust (feature-specs 2954).
- **Cost and risk:** At 100 animals charge active interactions and scheduled need checks, not every keeper/animal pair each tick. Send feedback to participants and validate actor, range, cooldown and payout server-side.

<a id="s165"></a>

### S165. Learning from keeper actions and witnessed harm

- **Rows:** 1442–1445, 1448, 1450, 1453–1458, 1462, 1465–1466 (15).
- **What it is:** A keeper’s actions separately alter recognition, liking, fear and familiarity. Witnessed harm teaches a fraction of a direct response, while an owner’s surprise response can be damped. A direct blow changes recognition and liking using learned 0.5, like 0.03. Pressing a warned animal teaches aversion (learned 0.25) and crowding it changes liking (0.1). [05 §2 Mind, acts · fauna/mind.json:acts.blow · 05 §2 Mind, acts · fauna/mind.json:acts.witness · fauna/mind.json:acts.press, acts.push]
- **In the paper today:** P1, P1a, P1b, P2, P3, P4, P27, C2, C4, design D1.
- **What Nublar has for the same job:** Planned F2.0/F2.6, P1/P1a/P2/P4/P27 and design D1. Remember identified attackers and individual keepers, cap the entries, and retain damage history across a relog.
- **Verdict on merit:** Theirs better. Their animals learn from more kinds of keeper act — pressing on after a warning and crowding as well as harm, witnesses and care. Nublar's approved design D1 covers harm, witnessed harm, startles damped by trust, feeds and breaking a feeder or nest, and is not yet in the plan.
- **Ruling in the way:** P1/P27/design D1 limit saved memory and identify which attackers qualify. Keep the caps and protect the owner, who must remain familiar even in a crowded visitor enclosure.
- **Proposals:**
  - **a. Already in the plan** — D286/F2.6 (planned) tracks keeper-specific trust. Approved on 2026-12-08 and not yet in the plan (design D1): P1 fear and familiarity per player, P1a trust loss on harm, P2 fear from witnessed harm, P3 a startle damped by trust, P4 and P27 capped priors.
  - **b. Decision** — Decided N52 (lead, 2026-12-09): Keep. Walking on after a warning teaches the animal nothing; the warn-then-attack rule applies. Asked as: Should walking on after a warning, or pushing into an animal, change how it feels about that player? Today: design D1 counts harm, witnessed harm, startles, feeds and breaking its feeder or nest; neither act teaches anything. Options: Neither; pressing a warning adds fear; both. Recommendation: Pressing on after a warning adds a small fear (a start value well below a light hit, set in playtest); crowding adds nothing, because a separate push credit makes taming harder to explain. Package: F2.6 taming.
- **Cost and risk:** A naïve 100-animal all-pairs scan reaches 9,900 directed pairs before players. Use phased candidate checks and bounded memory — publish reasons only to the relevant visitor and keep authority on the server.

<a id="s166"></a>

### S166. Illustrated controls manual

- **Rows:** 551, 1863–1870 (9).
- **What it is:** Eight control pages, shown in four two-page spreads, explain ground, air, water, fighting, taming, keeping, staff and peaceful controls. They can be read independently of the observation journal. The air manual page illustrates steer, throttle, cruise, boost, brake, strafe, dodge, dive, look, land using 10 entries. [06 §§1,2,6 · RiderManual.java:28, assets/book/rider_manual.json:pages; 06 §9 BoD 1.4, 2026-10-27; 06 §6 manual pages · 06 §§1,6 · book/rider_manual.json:pages; RiderManualSpread.java:20 · BookManager.java:93-95]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Approved tablet backlog B1/design D9. Field observations unlock facts for the individual player and L5 takes text from species data — the tablet is planned.
- **Verdict on merit:** Theirs better. A control guide can teach a new keeper how to interact without revealing undiscovered species facts.
- **Ruling in the way:** B1/design D9 and B2 put the guide and park register on the later tablet. Keep this at tablet planning so observations and the park roster can use the same animal identity model.
- **Proposals:**
  - **a. Later** — Tablet backlog. Write one control spread for each implemented control family, starting with keeper interaction — leave riding pages until D487 supplies actual controls.
- **Cost and risk:** Eight reference pages in four spreads are static client content. One open tablet incurs layout work and no 100-animal scan, save update or private roster disclosure.

<a id="s167"></a>

### S167. Moving sound loops and crossfades

- **Rows:** 811–813 (3).
- **What it is:** The sound follows a moving source — sample duration is cached and adjusted by pitch so a successor starts near the end of the previous loop. Looping voices follow the moving actor and start muted. [05 §2 Sound · ChannelVoice.java:20 · 05 §2 Sound · TakeLengths.java:20]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.3, D349–352/D405. Species calls play with subtitles, varied pitch and volume — nearest four per species supply the audible herd footsteps.
- **Verdict on merit:** Theirs better. A continuous movement sound should follow the animal smoothly without leaving a second loop when it turns away.
- **Ruling in the way:** none. Keep this with R02e Pteranodon/F2.3 audio so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon/F2.3 audio. Test one tracked flyer at two playback pitches — stop its loop on unload, despawn and loss of tracking.
- **Cost and risk:** Only audible moving sounds have a client loop and cached sample length. One stop on losing the tracker prevents an orphan — no world save or loop-position packet is necessary.

<a id="s168"></a>

### S168. Village smithy and job-site injection

- **Rows:** 502–506, 1132–1137 (11).
- **What it is:** A smithy enters village template pools and a profession uses the registered work site. These additions can exist independently of wild roost generation or wandering traders. Pack authors edit the weights of village house pool entries in bod/data/minecraft/worldgen/template_pool/village/desert (1 shipped file). [06 §4 Structures · data/minecraft/worldgen/template_pool/village/desert/houses.json:elements · 05 §2 Pack folder index · data/minecraft/worldgen/template_pool/village/desert/houses.json:name]
- **In the paper today:** P19, design D13 (paleontologist only).
- **What Nublar has for the same job:** Planned F4.1, feature-specs 3841–3934. Generated digsites, a paleontologist and purchased maps lead to fossils.
- **Verdict on merit:** Nublar better. A village lab and existing workstation make a better introduction to fossils than a dedicated smithing profession.
- **Ruling in the way:** none. Keep the cited park rule.
- **Proposals:**
  - **a. Already in the plan** — F4.1 specifies the paleontologist village lab and an existing lab machine as its workstation, with no separate workstation block.
- **Cost and risk:** Cost follows loaded candidate chunks, structures and eligible players. Do not scan the whole herd or load remote regions — save counts and reject duplicate population registrations.

<a id="s169"></a>

### S169. Wind-driven lean, chains and membranes

- **Rows:** 721–723, 1667–1689 (26).
- **What it is:** A wind sample separately drives body lean, chain response and membrane amplitude. These are visible even when the aerodynamic force on the animal is unchanged. The physics sheet sets wind response (lean) parameter gust_yaw (gust yaw) to 150. [05 §§1–2 Physics sheet · fauna/physics.json:wind.lean.gust_yaw · 05 §§1–2 Physics sheet · fauna/physics.json:wind.membranes.amplitude]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Planned F2.3. Species clips drive footfalls and body actions, with reduced distant pose work under P20/I5/design D8. Its code layers (tail lag, breathing, footfall bounce, body lean on uneven ground; feature-specs 2617–2625) take no wind input, and no membrane is driven.
- **Verdict on merit:** Theirs better. A wind sample sways the body, chains and wing membranes on its own, so a flyer or a tail reacts to a breeze; Nublar's code layers react only to the animal's own motion.
- **Ruling in the way:** none. Keep this with R02e Pteranodon so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon. Trial one visible wing membrane and one near-viewer chain with the same local wind sample — disable both beyond the pose-work distance band, inside the P20/I5/design D8 schedule.
- **Cost and risk:** Work scales with actual movers or riders: 100 simultaneously active animals can each need one movement update. Keep camera and cosmetic work local — validate authoritative motion and clear stale rider input.

<a id="s170"></a>

### S170. Energy charges for specific actions

- **Rows:** 1723–1731 (9).
- **What it is:** Distance, jumps, flight, boost and discrete attacks add different exhaustion or stamina costs. The reference may spend for a takeoff before passing its headroom test. Flying accrues .04 exhaustion per block plus .02 per powered tick or .05 per boost tick. [05 §2 Stamina and engine thresholds · FaunaNeedsSystem.java:28-39 · 05 §2 Stamina and engine thresholds · FaunaBase.java:4564-4576]
- **In the paper today:** L2 (takeoff cost paid before checking headroom).
- **What Nublar has for the same job:** Planned F2.4 rates (engineering-backlog 4638–4641): stamina runs from full to empty in 60 s of running and refills in 120 s at rest or 240 s while walking. No other action has its own cost.
- **Verdict on merit:** Theirs better. Each action has its own cost — walking 0.005 per block, sprinting 0.1, a jump 0.05, an attack 0.1, flight 0.04 per block plus 0.02 per powered tick — while Nublar drains stamina only by running time. Their take-off is charged before it can fail, so the gain is the separate tariffs, not a fair charge.
- **Ruling in the way:** none. Keep this with R02e Pteranodon and D487 riding so it can be tested in its intended setting.
- **Proposals:**
  - **a. Later** — R02e Pteranodon and D487 riding. Charge a take-off only after its headroom check passes, correcting the source fault that L2 records. When designing R02e, compare the other source tariffs, including 0.04 exhaustion per airborne block and 0.02 per powered tick, against the F2.4 running drain.
- **Cost and risk:** At most 100 timed state updates per due interval, staggered by ID, with meters published on change. Save game-time deadlines and reject repeated feed or action credit.

<a id="s171"></a>

### S171. Putting down, dropping and throwing prey

- **Rows:** 351 (1).
- **What it is:** The release mode selects a quiet set-down, a falling drop or a throw that inherits an impulse. This is independent of whether a saved capture can be reconnected. Release distinguishes setting down, dropping and flinging, with fling gain two and thrown drag .99. [05 §§1–2 Grip, 06 §5 · GripComponent.java:208, fauna/physics.json:grip.fling; 06 §9 BoD 1.4, 2026-10-27]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D532 candidate (feature-specs 1582), L3. Two contacts and a prey-mass cutoff are carried forward — the candidate has no scheduled implementation.
- **Verdict on merit:** Theirs better. Setting down a captured animal could support feeding or transport while a strong fling would change combat.
- **Ruling in the way:** D532 parks prey handling for a later lead decision. Keep D532 parked — resolve this detail against the anatomy of a selected carrier before committing every species to it.
- **Proposals:**
  - **a. Later** — D532 prey handling. Carry the set-down and drop cases — compare the reference fling gain 2 and drag 0.99 only if throwing has a dinosaur use approved for that species.
- **Cost and risk:** For 100 animals, at most 50 disjoint carrier/victim pairs need joint updates — unpaired animals need no solve. Sync attachment changes, validate both UUIDs and clear stale or duplicated holds.

<a id="s172"></a>

### S172. Route following, missed arrivals and retries

- **Rows:** 3123–3126, 3131–3138, 3141–3147 (19).
- **What it is:** Partial paths, arrival tolerances and progress checks decide when a follower is stuck or should straighten through a door. Recent failed goals can be avoided temporarily. The arrival tolerance in blocks is 0.5. A route chains up to 6 partial segments; a follower that moves less than 2.5 blocks in 80 ticks replans up to twice; a closed goal is avoided for 40 ticks within 4 blocks; a follower looks 4 nodes ahead for a door and straightens 3 blocks before it, within 1 block sideways. [05 §2 Engine thresholds · MoveTuning.java:7 (arrival_margin) · 05 §2 Engine thresholds · MoveTuning.java:7 (stuck_replans) · MoveTuning.java:24-47]
- **In the paper today:** I1, design D2 · verdict row: “Is there a per-herd cap on new fallback paths each tick?”
- **What Nublar has for the same job:** Built HerdMoveControl, NearbyDinosaurSensor, LeaderTrail and FallbackBudget. F2.0/F2.5 retain game-thread routes and a per-herd fallback budget.
- **Verdict on merit:** Theirs better. Their follower chains partial routes, pauses a goal it just failed to reach and lines up with a door before it; Nublar limits how many searches start but specifies none of these route-following controls.
- **Ruling in the way:** Paper §3.6, “Path search on worker threads,” keeps searches on the game thread. Keep game-thread budgets because a herd reaching a gate can create a burst of simultaneous path requests.
- **Proposals:**
  - **a. Already in the plan** — The built FallbackBudget (2 new paths per herd per tick, one per member every 60 ticks) and the F2.4 per-level path budget for need walks, which queue for the next tick (engineering-backlog 4822–4826). I1/design D2 is a separate rule: it counts failed flee routes for the cornered decision.
  - **b. Improve** — A large animal that crosses a gate lines up on the gate's centre line a few blocks before it, checked a few path nodes ahead (reference: 4 nodes, 3 blocks, 1 block sideways). Package: F2.0 herd movement. Cost at 100 animals: One look-ahead over a few nodes per animal near a gate — zero for the rest.
  - **c. Improve** — A goal that a route search just failed to reach is skipped for 40 ticks within 4 blocks, so an animal does not retry the same closed spot each tick. Package: F2.0 herd movement. Cost at 100 animals: One small remembered goal per animal with a failed search — zero extra path searches.
- **Cost and risk:** All 100 may request routes or queries together. Use game-thread budgets, stagger work, reject unloaded chunks and separate profiling from network or save traffic.

<a id="s173"></a>

### S173. Live editor for rider poses

- **Rows:** 796–802, 1915, 3374 (9).
- **What it is:** A developer picks bones, mirrors a pose and previews it while mounted. A saved profile can be reloaded without rebuilding the animal. The ungated client /riderpose command opens the mount’s pose editor. [06 §§2,5–7 · RiderPoseScreen.java:59, RiderPoseCommand.java:31]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Later D487/L1. Three species are candidates for riding, with a per-model seat and saved camera perspective. There is no Beta riding package. There is no planned live editor for rider poses system.
- **Verdict on merit:** Gap (Nublar has nothing for it). A live editable seat pose reduces iteration on large dinosaur models even if ordinary players never open an editor.
- **Ruling in the way:** D487 defers riding to three later mounts. Keep the D487 schedule — a mount-specific control can be assessed once a rideable species and its seat exist.
- **Proposals:**
  - **a. Later** — D487 riding. Preview one seat and two mirrored leans on each of the three later mount candidates — keep editing local and validate saves in the development environment.
- **Cost and risk:** One local developer and mounted subject at a time. Store profile edits outside world gameplay, never accept arbitrary client file paths and send no herd-wide pose updates.

<a id="s174"></a>

### S174. Unreachable crucible screen

- **Rows:** 1520 (1).
- **What it is:** The crucible screen is present in the client development resources but has no installed opener. It cannot be used as a survival workstation. The dev-only crucible screen has no installed opener (dead). [06 §§1–4,8 · DevTools.java:6]
- **In the paper today:** nothing.
- **What Nublar has for the same job:** Nothing in the named plan for this job.
- **Verdict on merit:** No dinosaur use. A laboratory machine would have a real crafting or sample-processing role — this development screen has no such reachable job.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Do not add an empty laboratory screen — park machinery already has specific inputs and outputs.
- **Cost and risk:** No opener means zero server ticks or live screens for 100 animals. Registering a new opener would require a real menu with validated player access.

<a id="s175"></a>

### S175. Damage, explosions and airbursts

- **Rows:** 298–301, 3377, 3428–3433 (11).
- **What it is:** An impact handler can choose an explosion strength from charge and launch speed or trigger at an interpolated airburst distance. This damage-delivery decision is separate from visual emission and temporary light. Explosion strength interpolates over charge and scales by 1+speedGain×max(0,current/launchSpeed−1). [05 §2 Ranged · ExplosionImpact.java:31 · 05 §2 Ranged · ExplosionImpact.java:48]
- **In the paper today:** 3.5 Stealing from the hand, shoulder perching, fetch, owner rescue, breath weapons, grabbing players (breath arsenal only).
- **What Nublar has for the same job:** Planned F2.6 (engineering-backlog 5626), P12/design D13. Dilophosaurus spit ranges 10 blocks, deals 4 damage and applies 600 ticks of blindness followed by 1,200 ticks of protection after a full dose.
- **Verdict on merit:** No dinosaur use. A splash of blinding saliva can hit a nearby visitor, but a speed-scaled explosive airburst has no planned dinosaur source.
- **Ruling in the way:** none. Keep this out of the dinosaur feature set.
- **Proposals:**
  - **a. Not for Nublar** — Retain the single-target spit effect and ordinary body impacts — an airburst introduces explosive area damage into populated exhibits.
- **Cost and risk:** Cost follows live shots, effects or completed interactions rather than the resident count. Bound lifetime and target/block queries — save committed actions and check owner plus world permissions on the server.

## Part 2. Decisions, improvements and omissions

<a id="decision-index"></a>

### A. Every decision (39)

| ID | Question | Today’s rule | Recommendation | Package |
| --- | --- | --- | --- | --- |
| [S1b](#s1) | Should two marking layers of one species share one inherited colour? | Each editable layer has its own tint and inherits on its own (F2.2); the primary and secondary colour mode is an edit tool only. | **Decided N68 (lead, 2026-12-09):** Allowed in species data, never an exact match. Two marking layers may be linked so that their colours are related, but they never get the same colour: any two layers of an animal must stay clearly different. Set on none of the six species until an artist asks. The recommendation was: Allow named shared layer pairs in species data, one colour gene per pair with separate masks; set none on the six species until an artist asks. | F2.2 appearance |
| [S3b](#s3) | Should a species have more than one colour family, each with its own anchor? | P16/design D13 links every unset layer of a lab clone to the body hue at chance 0.5 and ±30°. | **Decided N69 (lead, 2026-12-09):** Any number of families. A species file may sort its colour layers into families, each with its own lead layer and at least two layers. Only a new lab clone's unset layers follow a family; a species that names none behaves as P16 says. The recommendation was: Allow up to two named groups per species, each with its own anchor, chance and band from D13's keys, on lab clones only; edited, inherited or saved colours never change. | F2.2 appearance |
| [S4c](#s4) | Should a species file define named variants that set both a look and a temperament? | Named raptors are not in Beta; a donor mob variant changes colour only. | **Decided N72 (lead, 2026-12-09):** Yes. A species file may define named variants: one skin set plus any of the seven behaviour genes (aggression, intelligence, herd or pack size, tamability, nocturnal, stress tolerance, agility), with no limit on how many one variant sets. Chosen only in the Sequencer at 100 % DNA, never rolled. (The question offered at most four traits; the lead took all seven.) The recommendation was: Allow a named variant of one skin set plus at most the four F1.5 behaviour traits, chosen only at the Sequencer at 100 % DNA, never rolled on an ordinary clone. | F1.5 gene editing |
| [S10a](#s10) | Should predators and prey have comparable body masses before an animal can carry another? | D532/L3 names a mass cutoff but gives no common mass calculation. | Decided N13 (lead, 2026-12-08): adult mass per species scaled with growth; knockback now, carrying and load slowing later. | F2.1 species core, D532 prey handling |
| [S11a](#s11) | Should carrying capacity multiply the carrier's mass by a lift factor? | N13 makes growth-scaled mass the later carrying input; L3 names a maximum mass without a lift factor. | **Decided N13 (lead, 2026-12-08):** Yes, with knockback now. Each species has an adult mass, scaled with growth. A hit moves a light animal more than a heavy one. Carrying capacity and load slowing use it later. The recommendation was: Mass times a lift per species for active aerial carriers only, mass alone for a ground jaw hold, since wing loading should limit flight separately. | D532 with R02e Pteranodon |
| [S12a](#s12) | Should a carried animal slow its carrier after passing the pickup check? | L3 has a pickup cutoff and no loaded movement rule. | Decided N13 (lead, 2026-12-08): load slowing uses growth-scaled mass later. Open: scale air and water speed by (1 + prey mass/capacity) to the power of minus drag, FAUNA's other responses as calibration alternatives, ground unchanged. | D532 prey handling |
| [S14a](#s14) | Should natural healing cost hunger? | Planned species regen is free and moved only by contentment; the built hand feed heals a tame by the item's nutrition. | **Decided N43 (lead, 2026-12-09):** Stops while starving. No natural healing while hunger is urgent (below 25 %). Healing does not cost hunger. The recommendation was: Regen draws a set hunger cost per heart and stops while hunger is urgent; the hand-feed heal stays. | F2.4 needs |
| [S15b](#s15) | Should a meal fill a short reserve that running and fighting use before hunger drops? | F2.4 hunger, thirst and five food tiers, no buffer between a meal and exertion. | **Decided N44 (lead, 2026-12-09):** Yes. A meal fills a hidden reserve equal to the food's tier value; sprinting and fighting spend it before hunger drops. No new bar. The recommendation was: A meal adds a hidden reserve equal to its food tier value, spent first by sprinting and fighting, no new bar. | F2.4 needs |
| [S18b](#s18) | Should a hungry, calm animal ask a nearby keeper it knows for food? | Trust from proximity and hand feeds (D286); N2 look-and-approach to held food; request ladder not taken. | **Decided N49 (lead, 2026-12-09):** Yes, once per return. When a trusted keeper comes back within 16 blocks, an animal with an urgent need faces them once, calls, and shows its reason line until the need is met or 1,200 ticks pass. No extra trust. The recommendation was: One food request only: face the keeper and show a D6 reason line until fed or 1,200 ticks pass, no extra trust. | F2.6 taming |
| [S19b](#s19) | Should proximity trust count only while the keeper behaves quietly near the animal? | +1 trust per minute within 16 blocks (D286); P1a and N24 cover hits only. | **Decided N50 (lead, 2026-12-09):** Keep. Every minute near a calm animal counts for trust, whatever the keeper does. The recommendation was: A minute counts only if the keeper did not sprint within 16 blocks and held no weapon in the main hand; P1 fear rule stays. | F2.6 taming |
| [S21b](#s21) | Should food a keeper drops or throws earn trust when the animal eats it? | P6/design D6 pays favourites and treats by hand only; dropped food earns nothing. | **Decided N48 (lead, 2026-12-09):** Half the hand value. The player who threw or dropped food gets 5 trust (favourite 7.5, treat 10) when the animal eats it, under the same wait and hunger gate. The recommendation was: The player who dropped it gets half the hand-feed trust (5) when the animal eats it within 200 ticks, under the same cooldown and hunger gate. | F2.6 taming |
| [S22c](#s22) | Should an animal shut in a space too small for it show that it is trapped, with no trust penalty? | Crowding causes no stress; D536 fences must hold; nothing tests the room one animal has. | **Decided N46 (lead, 2026-12-09):** Show it and add stress. Below a species minimum of reachable area the hover box says "Needs more room" and the animal gains one stress step per in-game day. No blame on players, no fence breaking. The recommendation was: A D6 reason line ("Trapped: needs more room") when its reachable area, checked at most once per in-game minute, is below a species minimum; no stress or trust change. | F2.6 handling |
| [S23b](#s23) | Should a tame juvenile invite its keeper to tag? | The D107 chase is between two content young; a keeper cannot join. | **Decided N57 (lead, 2026-12-09):** Yes, as a trial. A tame juvenile invites its owner to the chase game once per in-game day; 2 to 4 catches or 240 ticks; no trust. The recommendation was: Trial for tame juveniles: one invitation per in-game day, existing chase movement, 2 to 4 catches or 240 ticks, no trust payout. | F2.5 social play |
| [S25a](#s25) | Should calm tames respond to a brush between feedings? | F2.6 grants trust for proximity and eligible food — there is no grooming action. | Decided N12 (lead, 2026-12-08): an empty-hand touch on a calm animal that knows the player makes it turn and look, at most once per 40 ticks, with no trust. | F2.6 taming |
| [S30b](#s30) | Should the owner pick an order from a wheel instead of cycling through them? | Each owner use cycles the order (engineering-backlog 5607); go there needs a separate input; N7 makes five orders. | **Decided N54 (lead, 2026-12-09):** Cycle and wheel. A plain use still cycles the order; a held use opens a five-slot order wheel. One new GUI art item. The recommendation was: Keep the plain-use cycle and add a hold-use (10 ticks or more) that opens a five-slot order wheel; one new GUI art item. | F2.6 handling |
| [S32a](#s32) | Should one keeper order several selected animals to move together? | D496 offers four owner orders per animal — B2 is a roster, without a mass command. | Decided N18 (lead, 2026-12-08): group move orders are given from the tablet's animal list. | Tablet backlog |
| [S32b](#s32) | Should a keeper be able to call off several of its animals' attacks at once? | Defend mode copies the owner's last attacker per animal; no command stops all; group attack not taken. | **Decided N55 (lead, 2026-12-09):** Yes. One owner-only call-off clears the attack target of every owned animal within 16 blocks. It starts no attack. The recommendation was: One owner-only call-off that clears the attack target of every owned animal within 16 blocks and starts no attack. | F2.6 handling |
| [S33b](#s33) | Should an owner be able to call one bound tame from nearby so that it walks over? | An order needs a use on the animal itself; D496 Follow starts beyond 7 blocks. | **Decided N56 (lead, 2026-12-09):** Yes, a whistle. Bound to one owned animal; within 32 blocks the animal walks over on a normal path. Never a teleport, never storage. The whistle item is new art. The recommendation was: A keeper whistle binds one owned animal; within 32 blocks it sets Follow and walks a normal path, 100-tick cooldown, action-bar line on failure, never a teleport. | F2.6 handling |
| [S37a](#s37) | Should roof cover affect where a tired dinosaur lies down? | F2.4 defines fatigue and sleep and F2.5 defines rest spacing — there is no scored shelter choice. | Decided N10 (lead, 2026-12-08): at rest time an animal checks reachable spots once, prefers a covered one, and returns to it each night while it stays reachable. | F2.4 needs, F2.5 herds |
| [S42c](#s42) | Should a Dilophosaurus hold its spit when its owner or a friendly animal steps into the line of fire? | The projectile ignores the shooter's species except the target; nothing protects the owner or another species. | **Decided N62 (lead, 2026-12-09):** Yes. A Dilophosaurus holds its spit when its owner or a herd mate is in the line of fire: the clip ends with no blob and the wait starts. The recommendation was: At tick 7 cancel the release if the owner, another animal of the same owner or a herd mate is within half a block of the line; clip ends without a blob, 40-tick wait starts. | F2.6 Dilophosaurus |
| [S50b](#s50) | Should a tame that stands up after a P18 collapse stay weakened for a while? | P18/design D12 stands it at 15 % health (D92 limp), one-day collapse cooldown, no other after-effect. | **Decided N59 (lead, 2026-12-09):** Yes. A tame that stands up from a collapse (P18) cannot sprint for one in-game day or until full health; the hover box shows it. The recommendation was: One impairment for one in-game day after standing (no sprint), never stacking, ending early at full health, shown in the D6 hover line. | F2.6 taming |
| [S64a](#s64) | Should an enrichment ball give small dinosaurs something to push? | F2.5 includes social play — there is no physical keeper-placed toy. | Decided N9 (lead, 2026-12-08): a ball for a lone juvenile, later, when its model and sprite exist; trial one lone juvenile and one claimed ball, no hunger, trust or stress payout. | F2.5 social play |
| [S65a](#s65) | Can a keeper temporarily mark a dinosaur so another visitor can identify it? | The tracking beacon is parked at L4 — F2.2 colours are inherited or edited. | Decided N19 (lead, 2026-12-08): an owner can put a washable mark on an animal that does not touch its DNA and wears off; overlay and applicator are new art. | F2.6 |
| [S70b](#s70) | Should a lab recipe work before the player has unlocked it? | The recipe book shows lab-part recipes at the first fossil or amber; a valid recipe crafts by hand or in a crafter regardless. | **Decided N73 (lead, 2026-12-09):** Keep. A lab recipe works whenever its materials are there; the recipe book only shows it later. The recommendation was: Keep the unlock as display only — blocking needs a crafting-grid hook and a crafter hook on both loaders, and lab parts are already gated by their materials (D78). | F1.12 recipes |
| [S78b](#s78) | Should the tablet guide have a variant page and a nature page per species beside D9's fact list? | D9 builds per-player facts on one species page; nothing shows skin sets or morphs seen. | **Decided N74 (lead, 2026-12-09):** Yes. The tablet guide gets one variant page per species, listing the skin sets and morphs the player has seen. No separate nature page. The recommendation was: One variant page per species listing skin sets and morphs the player has seen; no separate nature page. | Tablet backlog |
| [S80a](#s80) | May a keeper write private tablet notes about an individual animal? | B1 records observed facts and B2 lists park animals — neither grants editable notes. | Decided N20 (lead, 2026-12-08): private tablet notes of up to 512 characters, per animal and per species; variant notes are outside that answer. | Tablet backlog |
| [S82c](#s82) | Should an adult remember one former rival for a while after a fight? | A fight moves dominance for one in-game day (D524); nothing else between two animals is remembered. | **Decided N40 (lead, 2026-12-09):** Yes, for one day. An adult keeps its personal-space distance from its last rival for one in-game day. The memory never starts a fight. The recommendation was: Each adult remembers its last rival for one in-game day and keeps its personal-space distance from it; the memory never starts a fight. | F2.5 herds |
| [S94b](#s94) | What does a spit glob do when it crosses into water in flight? | F2.6 washes the spit effects off a player who goes into water (D499) but sets nothing for a glob in flight. | **Decided N63 (lead, 2026-12-09):** It stops at the surface. A spit blob that hits water ends there with a splash. The recommendation was: Stop at the surface with a splash, so water is a clear refuge from spit and agrees with the wash rule. | F2.6 Dilophosaurus |
| [S109b](#s109) | Should the distance at which a lead snaps differ by species? | Every dinosaur uses the vanilla 12 blocks, measured to the animal's centre. | **Decided N60 (lead, 2026-12-09):** A value per species. The distance at which a lead snaps starts at vanilla's 12 blocks for all and is tuned for Brachiosaurus and Tyrannosaurus. The recommendation was: A species value with 12 as the start for every species, tuned in playtest for the Brachiosaurus and the T. rex, whose bodies are several blocks long. | F2.6 handling |
| [S113b](#s113) | Should a species ignore damage from a small vanilla hazard? | Every species takes vanilla hazard damage, and only the Heat Resistance and Immunity genes change it. | **Decided N65 (lead, 2026-12-09):** All of them. No dinosaur takes damage from sweet berry bushes. No fire or lava immunity. (The recommendation was the three large adults only.) The recommendation was: A species list limited to sweet berry bushes for the adult T. rex, Triceratops and Brachiosaurus, so a large animal takes no damage when it walks through a bush; no fire or lava immunity. | F2.1 species core |
| [S118a](#s118) | Should a swimming species rest at its own waterline? | Decided N14 (lead, 2026-12-08): a waterline per species, starting at half the body under water; N30 lets a shared weight class hold it. | Build N14 in F2.1, apart from I6's swim and wade depths; tune the Mosasaurus line in R02d. | F2.1 |
| [S121a](#s121) | Must an aquatic reptile periodically surface to breathe? | R02d reserves aquatic travel — the plan gives no submerged reserve here, and the paper (3.2) leaves the choice to the Mosasaurus. | Plan a species reserve with a return-to-surface threshold and compare breathing intervals in open water, starting at 600 ticks, before settling the value. Test a roofed pool separately, only to check that the animal refuses the route or escapes. | R02d Mosasaurus |
| [S140a](#s140) | Should a tame animal with the Item carrying gene bring back an item its owner dropped? | The gene lets a tame animal carry a few items like a llama chest (F2.7); no animal picks up or returns an item. | **Decided N58 (lead, 2026-12-09):** Yes, as a keeper game. A tame with the Item carrying gene brings back an item its owner dropped: within 16 blocks, one at a time, with the walk clips. The recommendation was: Return only an item the owner dropped within 16 blocks inside the paddock, one at a time, to the owner's feet, with the existing walk clips and no new clip, so it is a keeper game and not an item courier. | F2.7 quirks |
| [S147b](#s147) | Should the kind of wound mark follow a group of damage sources that a pack can extend? | D485 places wound decals where each hit lands, sized by the attacker, and N36 keeps arrows stuck; no rule sorts damage by source. | **Decided N66 (lead, 2026-12-09):** Yes, three groups. A shot leaves a puncture or a stuck arrow, a strike a bite or scratch, a spike a scratch. A data pack can extend the groups. The recommendation was: Three tag groups a pack can extend — a shot (arrow, trident, mob projectile, optional wind charge) leaves a puncture or a stuck arrow, a strike leaves a bite or a scratch sized by the attacker, a spike leaves a scratch. | F2.3 wounds with F2.1 |
| [S151b](#s151) | Which attack may a Dilophosaurus use on a hunt, and which when it warns or defends? | Design D4 ends its approach in "bite or spit"; F2.6 sets the spit's range, sight time and cooldown, and a blind target gets a bite. | **Decided N64 (lead, 2026-12-09):** Spit on hunts too. A Dilophosaurus may open a hunt with a spit and then bite; it also spits at a player or a threat it warns or defends against. (The recommendation was to bite only on a hunt.) The recommendation was: Spit at a player or a threat it warns or defends against, and bite on a hunt, so the spit blinds an attacker while a hunt ends in a visible bite. | F2.6 Dilophosaurus |
| [S161b](#s161) | Should a dinosaur carry a hidden second colour allele that can show in its young? | F2.5 takes each colour layer from one parent; an animal carries only the colour it shows. | **Decided N71 (lead, 2026-12-09):** Yes, colour layers only. An animal can carry a hidden second colour that can show in its young. The Sequencer shows it; colours never blend. The recommendation was: Hidden carriers for colour layers only, with the carried allele readable where the genome is edited (F1.5) and no blending, so a breeder can still plan while two parents can give a colour neither shows. | F2.5 breeding with F1.5 editing |
| [S163b](#s163) | Should a fresh clone's matching colours also follow the body's lightness, not only its hue? | P16/design D13 matches hue within a span; saturation and lightness roll freely within the palette. | **Decided N70 (lead, 2026-12-09):** Yes, hue and lightness. A matching colour must also lie within one lightness step of the layer it follows. The recommendation was: Add lightness to the match — a candidate must lie within the hue span and within one lightness step of the body — so a family looks related in brightness too, while saturation and temperature stay free. | F1.5 lab hatch roll with F2.2 appearance |
| [S164b](#s164) | Should a keeper who fights off an attacker of a tame animal gain its trust? | Trust comes only from calm proximity, hand feeds and feeder fills (D286, D495). | **Decided N51 (lead, 2026-12-09):** Yes, +5 once per attack. A keeper who hits an attacker of a tame animal gains its trust. Never for hitting its prey. The recommendation was: A one-off gain (start value +5, set in playtest) once per attack, only against an attacker of this animal and never for hitting the prey it hunts. | F2.6 taming |
| [S165b](#s165) | Should walking on after a warning, or pushing into an animal, change how it feels about that player? | Design D1 counts harm, witnessed harm, startles, feeds and breaking its feeder or nest; neither act teaches anything. | **Decided N52 (lead, 2026-12-09):** Keep. Walking on after a warning teaches the animal nothing; the warn-then-attack rule applies. The recommendation was: Pressing on after a warning adds a small fear (a start value well below a light hit, set in playtest); crowding adds nothing, because a separate push credit makes taming harder to explain. | F2.6 taming |

<a id="improvement-index"></a>

### B. Every improvement (47)

| ID | Rule | Package | Cost at 100 animals |
| --- | --- | --- | --- |
| [S2b](#s2) | At pack load, report a palette listed twice in one layer's list and a layer whose palette list is empty or weighs 0; such a layer uses the species' plain layer colour, never a rarer palette. | F1.5 gene editing | Pack reload only — zero work for 100 adults. |
| [S4a](#s4) | Check a preset at both gene-range endpoints and report the actual resulting value for each clamped or quantized input before publishing the profile. | F1.5 gene editing | Pack reload only, zero extra ticks or packets for 100 adults. |
| [S5a](#s5) | If one parent lacks a previously introduced optional locus, use the species default only for that parent's half and keep the other parent's allele, once, when writing the offspring genome. | F2.5 breeding | At most one lookup per missing locus at conception among 100 adults — store only the offspring result. |
| [S7a](#s7) | Version the colour-layer map and key each saved colour and skin draw by a stable layer and asset id, never a hash or a slot index; reload fixtures show an old save keeps its colours after a layer is added, removed or reordered. | F2.2 appearance | One pass per affected genome on upgrade — zero steady-state work for 100 animals. |
| [S7b](#s7) | Build a generation trace only when diagnostics are enabled — at the normal setting allocate zero trace records per hatch. | F1.9 hatching | 100 hatches allocate zero traces — existing adults are untouched. |
| [S8b](#s8) | Run C3 as a measured test on one 100-skin paddock: skins resident, what an animal shows while its bake is pending or evicted, and frame time; keep bakes of animals in view from eviction. | F2.2 appearance | One test scene; at runtime one in-use flag per cached skin. |
| [S9a](#s9) | When an accepted data change alters maximum health, keep the missing health: new current = new maximum − old missing, clamped to 1 to the new maximum; a dead animal stays dead. | M0.B00 species data | At most 100 recalculations on reload — no new ticking or packets beyond changed health. |
| [S10c](#s10) | Write N13 into F2.1: adult mass per species (or through its N30 weight class), individual mass = adult mass × (current height ÷ adult height)³, knockback taken scaled down as mass rises; start values in the task plan. | F2.1 species core | One stored value per species and one recalculation per growth step — zero per-tick work. |
| [S17a](#s17) | On reload, parse the whole N30 weight-class file before replacing the last valid one and keep that one on a malformed field; on a first load with no valid file, use the mod's built-in class file. | M0.B00 species data (N30) | One extra temporary table on pack reload and no extra animal ticks. |
| [S21a](#s21) | Pay food trust only for an item with positive nutrition for that species (paper 3.2, set without a question). | F2.6 taming | One nutrition lookup per accepted feed — zero idle work. |
| [S38c](#s38) | Prefer a visitor site outside the player's view so the paleontologist walks in; after a set number of attempts accept any valid site. | F4.1 paleontologist | One view-angle test per candidate site, only while a visit is pending. |
| [S41a](#s41) | Check the intended victim first and collapse every candidate part to its parent UUID before the one-hit-per-clip rule, so one strike meeting two parts of one parent damages it once (tested); reject any path to the nearest part that crosses a solid obstruction. | F2.1 species core | One dedup set per active strike and at most two short loaded-only clearance rays per candidate — no idle animal scans. |
| [S42a](#s42) | Use the species spit reach as a strictly positive maximum — if the server cannot resolve the mouth position or a clear path, cancel that attempt. | F2.6 Dilophosaurus | One range check and up to one loaded-only ray per attempted spit among 100 animals. |
| [S44a](#s44) | Save a committed spit's phase (before or after the tick-7 release) and the end time of its 40-tick wait, so a reload neither fires twice nor skips the wait; extends I8 to the ranged phase, separate from the cooldown value. | F2.6 Dilophosaurus | One phase byte and one timestamp per spitting or cooling-down animal, updated on change only. |
| [S45a](#s45) | Sweep from the previous position to the proposed position, truncate at the first solid block, then accept the nearest valid victim before that point; a valid victim excludes the shooter's own species unless it is the target. | F2.6 Dilophosaurus | One bounded segment query per live shot per server tick — idle animals cost zero. |
| [S45b](#s45) | Save each live spit's launch speed and direction once, state in F2.6 whether a spit holds at the mouth before release, and save any remaining hold, so a chunk unload changes nothing; ordinary spit keeps fixed damage. | F2.6 projectile persistence | One scalar and one vector per live shot, zero work for a paddock with no shots. |
| [S46a](#s46) | Use I8 for safe config startup with two cases: a fire or block-damage switch read before config load returns off, and with both loaded off an active attack makes zero world edits. | F2.6 Dilophosaurus | Two checks per attempted impact only — 100 animals without a live shot perform none. |
| [S58b](#s58) | Hold a non-urgent call (contact, ambient or pack call) made while airborne until the animal touches the ground, dropping it after 40 ticks; alarm calls and threat screeches play at once. | F2.3 clips and sounds | One held call per airborne animal, cleared on landing — no work for grounded animals. |
| [S72b](#s72) | Set each digsite chest table's roll count and contents (fossils, amber, tools, food) as start values tuned in playtest, and test that a generated chest rolls inside them. | F4.1 digsites | Structure generation only — zero work for animals. |
| [S81a](#s81) | Give the tablet a readable-font option and show an unread mark only when at least one previously unknown fact is recorded. | Tablet backlog | Local font selection and one changed observer entry per new fact — no park-wide updates. |
| [S83a](#s83) | Add one operator-only diagnostic that shows a preset's actual species-clamped result for the selected animal and changes nothing. | F1.5 Sequencer diagnostics | One calculation per operator request and no scanning of the other 99 animals. |
| [S83b](#s83) | Add an operator-only fixture command that spawns an adult of a named species with a set genome and, on request, tamed to the operator; it never enters survival inventories. | F2.1 Debug Stick tools | One spawn per command — no tick cost for the other animals. |
| [S89b](#s89) | Give each sound class its own audible distance in the sound definitions (attenuation distance), starting from the reference's 20 blocks for ordinary sounds and 48 for calls and roars, set by ear in playtest. The distance is a sound value only and never the AI hearing radius. | F2.3 species audio | Zero ticks and zero packets — one value per sound event, read by the client sound engine. |
| [S90a](#s90) | Deduplicate the same animal, sound slot and action occurrence within 20 ticks while allowing a distinct deliberate call and calls by other animals. Test one replayed occurrence (it plays once) and two distinct calls of the same slot 10 ticks apart (both play). | F2.3 species audio | One lookup per attempted repeat — at most one bounded stamp per active slot and animal, with no periodic broadcast. |
| [S91a](#s91) | Measure the serialized size of the species snapshot at 6 and at 256 species, then set a byte limit from that measurement. Split it into chunks only if the measured size comes near the packet limit, and keep refusing an over-length declared count before allocation. | M0.B00 cross-loader sync | No periodic traffic for 100 existing animals — one snapshot per joining client. |
| [S92b](#s92) | C1: an animal saved to NBT, unloaded with its chunk and added again has exactly one set of hit parts. Test it after a full chunk unload and re-add, and after an entity is stored and released by an item. | F2.1 hit parts | One part rebuild per animal on load — zero steady-state work. |
| [S93b](#s93) | Seed the Dilophosaurus spit impact burst from the animal id and the game tick of the hit, so every client in range draws the same splash and splat with ordinary particles and no extra packet. | F2.3 Dino VFX with F2.6 Dilophosaurus spit | One seed per impact — zero work for animals that do not spit. |
| [S95a](#s95) | The server launch point of the spit is the species opening point scaled by the animal's growth, and the drawn glob leaves the same point. Check one mouth point at two growth sizes. | F2.6 Dilophosaurus with F2.3 Dino VFX | One point transform per shot — zero work for animals that do not spit. |
| [S98b](#s98) | Resolve each named action to a clip id once at resource reload and send an action change as that id, never as a per-tick animation string. | F2.3 animation bindings | One shared table per species on reload and one lookup per action transition at 100 animals. |
| [S100b](#s100) | Keep one documented sample outside the loadable species set and test that it contributes zero registered species. | M0.B00 pack format | One reload assertion — zero animal or network work. |
| [S100c](#s100) | Validate referenced items and attack IDs together before publishing a species or variant, and report its ID and offending reference. | F2.1 species data | A lookup per reference on reload — zero extra per-animal work. |
| [S100d](#s100) | Apply an ordered genetic pack as one validated result — one failed layer leaves the previous published set intact and emits one diagnostic. | Post-Beta data-pack genetics, D30 | One staging copy per reload — zero per-tick cost for 100 adults. |
| [S100e](#s100) | Isolate a rejected optional appearance variant from its valid base species — omit that variant, name it once, and verify the base can still hatch. | F2.2 appearance | One validation pass on reload and no extra tick work for 100 animals. |
| [S102a](#s102) | Round-trip one DNA item, one saved animal and one stored egg after a component-format change — require each to retain its species, quantity and private state. | F1.9 save compatibility | Three upgrade fixtures and one conversion per old record, with no repeated herd work. |
| [S102b](#s102) | Put new private component fields under one namespaced container and round-trip an unknown neighbouring field unchanged. | M0.B00 save compatibility | One container lookup at load/save — 100 loaded adults do no ongoing work. |
| [S132a](#s132) | Stop a look or clearance ray at the first unavailable chunk and return unknown, not air as the path query does — assert zero requested chunk loads for 100 animals facing the simulation boundary. | F2.0 sensors and F2.1 combat | One loadedness check per crossed chunk — zero forced loads and no saved data. |
| [S133d](#s133) | In development runs, an animal on the ground and not ridden that turns 720° in 100 ticks while it moves less than 1.5 blocks logs one line with its activity, route and target, then stays quiet for 600 ticks, so an animal stuck at a gate is found (row 1971). | F2.0 herd movement | One yaw sum per grounded animal per tick in development runs only — zero in a release build. |
| [S134a](#s134) | Each new saved part of a dinosaur (care, ownership, cargo) joins the D391 round-trip field list, is attached once on load, and is not created a second time when synced entity data arrives. | F2.1 entity lifecycle | Linear only in saved components on those 100 saves, with zero extra idle updates. |
| [S134b](#s134) | When two handlers can claim one keeper action (washing, tack, feeding, taming), a fixed order decides and the action triggers exactly once (row 1913). | F2.6 player interactions | One ordered check per keeper use — zero idle work. |
| [S144b](#s144) | Define how a pack places another mod's entity type in a prey clade (for example, one entity tag per clade with optional entries) and skip the entry without an error when that mod is absent. | M0.B00 species data with F2.1 species core | One tag lookup per prey candidate already scanned — zero extra ticks. |
| [S148a](#s148) | Keep one roster record per animal UUID for the whole server, with its dimension and place as fields. A spawn, a dimension change, an unload or a death updates the record in place without loading the animal — opening the roster must load zero animal chunks. | Tablet B2 backlog | At most one entry per park animal, 100 entries for 100 animals, and no idle polling. |
| [S149a](#s149) | Before the dirty comparison, quantize the synced head position to 0.005 block and the synced hunger, thirst and stamina values to 0.5; the server keeps full precision for every rule. | BH.1 entity sync | At most one comparison per field already sampled — 100 still animals send no changed-field packets. |
| [S154a](#s154) | When an egg ID or format changes, migrate its species, genome and incubation progress once — verify a nearly hatched egg yields exactly one original offspring. | F1.9 eggs and hatching | One migration per old egg, zero adult tick or sync cost. |
| [S158b](#s158) | Use vanilla processors, pools and data markers first; add a Nublar placement processor only for a digsite block that needs data set at placement and that a data marker cannot give. | F4.1 digsites | One check per placed block of a digsite piece, at world generation only — zero animal work. |
| [S160c](#s160) | Survey a water enclosure once, save its footprint, and survey again only when a block on its shore changes; upgrade an older saved footprint instead of dropping it. | R03 aquatic enclosure | One bounded survey per enclosure on a change — zero work per animal tick. |
| [S172b](#s172) | A large animal that crosses a gate lines up on the gate's centre line a few blocks before it, checked a few path nodes ahead (reference: 4 nodes, 3 blocks, 1 block sideways). | F2.0 herd movement | One look-ahead over a few nodes per animal near a gate — zero for the rest. |
| [S172c](#s172) | A goal that a route search just failed to reach is skipped for 40 ticks within 4 blocks, so an animal does not retry the same closed spot each tick. | F2.0 herd movement | One small remembered goal per animal with a failed search — zero extra path searches. |

<a id="uncovered-index"></a>

### C. Systems rated Theirs better or Gap with no paper coverage (31)

| ID | System | What is missing |
| --- | --- | --- |
| [S24](#s24) | Friendly sparring with a keeper | It never judges a keeper-initiated, nonlethal spar with its own invitation, spacing, hit credit and end condition. |
| [S26](#s26) | Shearing, regrowth and scale drops | It omits owner shearing, tool wear, one or two item drops and the regrowth timer as a renewable collection loop. |
| [S35](#s35) | Roost module API and effective capacity | It rejects roosts as homes but does not assess a composable admission and capacity rule for a park enclosure. |
| [S36](#s36) | Animal-made scale piles and occupancy decoration | It leaves out residents placing layered species-coloured signs of occupancy that can drop the corresponding material. |
| [S42](#s42) | Mouth origin, range and ally-safe aim | It gives the blindness ruling without evaluating an unobstructed mouth, finite AI range and an ally-safe line to the target. |
| [S58](#s58) | Delayed pack alarm | (Nublar has nothing for it). A jumping Speed Stinger holds its pending call and plays it on landing, so the call clip never starts in mid-air; Nublar plays calls at once and has no hold for an airborne animal. Herd alarms and shared flight (P8) are separate and stay immediate. |
| [S60](#s60) | Restoring an interrupted carry | It has no rule for reconnecting exactly one captive by UUID after carrier and prey unload and return. |
| [S70](#s70) | Recipe discovery and locked-crafting enforcement | Both unlock recipes by a milestone, but BoD also blocks a locked recipe at the crafting grid and in the automated crafter; Nublar's unlock only shows the recipe in the book. |
| [S72](#s72) | Generated chest contents and animal loot tables | BoD ships chest tables with set contents and roll ranges (the boulder roost rolls 4–8 Gronckle scales once); Nublar's F4.1 names a loot table per digsite chest but sets no contents or roll counts. Animal drops are a separate matter (G143). |
| [S83](#s83) | Creative spawn eggs, tab and operator tools | It does not assess operator-only instant adoption, controlled genotype shuffles or guide-reset tools for reproducible exhibits. |
| [S85](#s85) | Wind sampling and response | It carries terrain glide but no method to sample optional wind and convert that sample into drift, stamina or takeoff effects. |
| [S94](#s94) | Projectile motion and impact responses | It omits the choice and ordering of projectile drag, buoyancy and impact responses such as sliding or extinguishing in water. |
| [S104](#s104) | Optional minimap species icons | It does not assess provider-specific radar icons or tracking already-visible dinosaurs on an optional minimap. |
| [S125](#s125) | Dive braking, impact warning and dive whistle | It leaves out a forward terrain probe and braking distance that can prevent a steep dive ending in a collision. |
| [S127](#s127) | Throttle, braking and reserve boost | It does not assess a rider’s discrete throttle, cruise hold, boost ramp and braking response. |
| [S132](#s132) | Chunk-safe sight and navigation queries | It does not specify that a live sight or navigation ray must return unknown at a missing chunk without loading terrain. |
| [S134](#s134) | Animal component lifecycle and saved state | It omits ordered save, load, interaction and metadata callbacks for independently installed animal components. |
| [S142](#s142) | Optional first-person hand gesture integration | It does not address a third-party arm-pose hook for a keeper’s visible hand interaction. |
| [S148](#s148) | World-level ledgers and offline record ownership | It approves a roster but leaves open how an unloaded individual remains queryable without creating a chunk ticket. |
| [S149](#s149) | Entity tracking fields and update precision | It omits separate dirty-field precision for motion, rotation and resources to avoid resending unchanged visual state. |
| [S154](#s154) | Egg-item save upgrades | It omits migration of an egg item that has been removed or replaced while a player is raising it. |
| [S155](#s155) | Rider HUD layout editor | It mentions movable hover anchors and later rider comfort, but has no editor for dragging and snapping individual HUD groups. |
| [S156](#s156) | Alternate species model selection | It omits an optional replacement species model that gracefully falls back when the selected art pack lacks the asset. |
| [S158](#s158) | Template pool weights and block processors | Their processor turns a marker into a configured block as a piece is placed, so one template can carry live machinery; Nublar's digsites have no placement step beyond pools and data markers. |
| [S159](#s159) | Airframe tuning by body shape | It parks flight but gives no reusable per-build profile for bank, lift, drag and turning characteristics. |
| [S160](#s160) | Roost habitat mutations, claim footprint and saved module upgrade | It omits the one-time claim survey, saved structure bounds and upgrade path to a habitat module. |
| [S166](#s166) | Illustrated controls manual | It accepts species prose but does not assess an illustrated reference for controls that is readable without discovering facts. |
| [S167](#s167) | Moving sound loops and crossfades | C5 covers a duplicated sound marker, but no row covers a moving continuous loop timed from measured sound duration and pitch. |
| [S169](#s169) | Wind-driven lean, chains and membranes | A wind sample sways the body, chains and wing membranes on its own, so a flyer or a tail reacts to a breeze; Nublar's code layers react only to the animal's own motion. |
| [S171](#s171) | Putting down, dropping and throwing prey | L3 assesses acquisition but leaves the set-down, normal drop and optional fling physically indistinguishable in the decision record. |
| [S173](#s173) | Live editor for rider poses | It names seat locators and poses but omits an interactive developer editor with mirrored limbs and live reload while mounted. |

## Part 3. Checks

- Input ledger IDs: 1–3793 (3793). Sum of the 175 system counts: 3793. Distinct assigned IDs: 3793.
- Unplaced rows: none. Multiply placed rows: none.
- Of 62 “Take now” rows, 19 are already in the canonical plan, 13 are new to that plan but already carried by the approved paper, and 30 are new comparisons or proposals. A new comparison can still end in deferral or rejection. The source numbers state the studied implementation; a plan match means the specific park requirement identified in the audit is already covered.

<a id="take-now-check"></a>

### Every Take now row

| Ledger row | System | Disposition | Rule or remaining difference |
| --- | --- | --- | --- |
| 10 | [S1](#s1) Anatomical appearance loci, masks and layer suppression | Already in the plan | F2.2 species-specific editable layers exclude fixed anatomy. The plan covers the visible result — a generic disable flag would be an implementation choice. |
| 18 | [S2](#s2) Palette rarity pools and asset selection | New to plan | F1.5 already weights each palette (default 10, engineering-backlog 1629–1638); a load report of a repeated palette entry or an empty palette list, with a plain-colour fallback, is new (S2b). |
| 22 | [S4](#s4) Species presets and behavioural variants | Already in the plan | F2.2 makes albinism a tint — F1.5/F2.0 determine temperament through separate traits; BoD's ordinary animals have the same split. A named look-plus-temper variant is S4c. |
| 25 | [S4](#s4) Species presets and behavioural variants | New to plan | Species/slider limits exist, but reporting what survives preset quantization is a new editor safeguard. |
| 28 | [S5](#s5) Parental crossover and missing-locus fallback | New to plan | F2.5 inherits from parents — an older parent missing a newly introduced locus needs an explicit fallback. |
| 36 | [S7](#s7) Stable animal genome and appearance storage | New to plan — already carried by paper | I8 protects the existing genome across data/art upgrades. The canonical saved-edit rule alone does not specify layout conversion. |
| 42 | [S9](#s9) Combat aptitudes and conversion to physical stats | Already in the plan | F1.5 feature-specs 687 limits edits relative to the species base, from ±10% to ±30% as DNA quality rises. This covers edit limits only; the study's aptitude conversion layer is S9c. |
| 44 | [S9](#s9) Combat aptitudes and conversion to physical stats | New to plan | M0.B00 applies changed health data on reload — keeping the missing health (not the fraction) during it is additional (paper 3.2 technical rule). |
| 161 | [S28](#s28) Adoption, giving and release | Already in the plan | F2.6 requires the sender’s UUID to equal the recorded owner (engineering-backlog 5611). |
| 212 | [S153](#s153) Releasing a stored animal atomically | New to plan | Whistle storage was rejected in §3.6. Rolling back an unsuccessful release of a stored body applies only if a later, separately approved transport design stores an animal. |
| 238 | [S34](#s34) Claiming a multi-block roost and tracking tenants | New to plan | There is no tenant ledger in the plan to migrate. Keep this only as a migration case for the B2 register or a later shelter (S34b). |
| 263 | [S40](#s40) Melee move catalogue, timing and energy | Already in the plan | F2.1/D335 and F2.6 already specify a readable windup, one hit tick and recovery (backlog 3698–3703, 5508). The source’s 8/4/10 timing is declined. |
| 265 | [S41](#s41) Melee origins, arc and victim selection | New to plan | One damage event per victim is planned. Trying the intended target before bystanders is a separate order of operations. |
| 266 | [S41](#s41) Melee origins, arc and victim selection | Already in the plan | F2.1 applies damage once per candidate and measures the nearest part (backlog 3701–3705); sweeps and potions return the parent once. Melee deduplication of two parts of one parent is S41a. |
| 268 | [S41](#s41) Melee origins, arc and victim selection | Already in the plan | D335/F2.1 gives striking bone to nearest victim part, including jaw, horn, claw and tail (backlog 3700 and 4469). |
| 269 | [S41](#s41) Melee origins, arc and victim selection | New to plan | The cone and reach are specified — a short loaded-only obstruction check against the actual contact path adds protection at walls. |
| 287 | [S42](#s42) Mouth origin, range and ally-safe aim | Already in the plan | F2.6 specifies 10 blocks for Dilophosaurus — a zero value granting limitless range is incompatible with that finite range. |
| 297 | [S45](#s45) Projectile sweep, friendly filters and impact | New to plan | The specific block-first sweep along the entire tick segment adds a fast-shot collision guarantee. |
| 313 | [S47](#s47) Local wound threshold and grounded recovery | New to plan — already carried by paper | Design D7 discards new strain for an already active section. It already prevents hits extending that wound. |
| 352 | [S60](#s60) Restoring an interrupted carry | New to plan | L3 specifies how to take hold — keeping a pending captive across either load order and clearing only a confirmed invalid one is additional, carried as Later with D532 (S60a). |
| 808 | [S90](#s90) Per-animal voice gates | New to plan | C5 tests a sound marker lost after a time jump. An occurrence stamp that stops one call playing twice is a different audio safeguard. |
| 862 | [S7](#s7) Stable animal genome and appearance storage | Already in the plan | F1.5 requires validated gene edits to be saved in the genome (backlog 1557) — the particular BoD binary keys need not be adopted. |
| 871 | [S7](#s7) Stable animal genome and appearance storage | New to plan — already carried by paper | I8/P16 explicitly protect existing animals from a redraw — F2.2’s per-animal layers alone do not specify migration of resolved draw identities. |
| 1146 | [S100](#s100) Pack validation and last usable data | Already in the plan | M0.B00 already refuses a second species file for an entity type that has loaded and names both file ids (SpeciesReloadListener.java:310-321); the first file id in sorted order keeps the species. |
| 1147 | [S100](#s100) Pack validation and last usable data | New to plan | A deliberately non-loadable example and a zero-species assertion are new — underscore metadata fields already have separate semantics. |
| 1153 | [S100](#s100) Pack validation and last usable data | New to plan | M0.B00 uses the built-in species on an invalid file. Keeping an otherwise valid base when one optional variant fails is more granular. |
| 1154 | [S17](#s17) Host physics sheet and safe reload | New to plan | Species fallback exists — transactional retention of the previous host movement sheet is a distinct reload policy. |
| 1156 | [S100](#s100) Pack validation and last usable data | New to plan | Validating the reference from a reserved move to an actual attack definition is outside the current numeric species schema. |
| 1216 | [S92](#s92) Multipart restore and reported hit geometry | New to plan — already carried by paper | C1 explicitly calls for restoring a single hit-part set. D403 already determines authority, but does not by itself specify this inter-mod regression. |
| 1744 | [S102](#s102) Migrations and stable resource identifiers | Already in the plan | M0.B00 explicitly redirects renamed species and genes in saved items and living animals (engineering-backlog 559–563). |
| 1749 | [S152](#s152) In-game settings and accessibility | Already in the plan | D396 scales screen shake by the vanilla Distortion Effects setting, D395 sets its distance falloff, and BH.1 plans the config screen with an Effects quality preset, Reset buttons and cost labels (D356, D434). The historical hint does not identify a more specific accessibility feature. |
| 1754 | [S101](#s101) Genetic pack discovery and priority | Already in the plan | D30 explicitly assigns editable gene definitions to post-Beta — F2.2 already takes appearance data. This is existing later scope, not Beta work. |
| 1759 | [S8](#s8) Individual skin composition and cache | New to plan — already carried by paper | F2.2 already bakes skins — C3 adds the explicit cache-limit case for 100 distinct appearances. |
| 1760 | [S100](#s100) Pack validation and last usable data | Already in the plan | M0.B00 gives a malformed file a named diagnostic and built-in/fallback record (backlog 638, 645, 685, 691). The original crash trigger is unknown. |
| 1764 | [S7](#s7) Stable animal genome and appearance storage | New to plan — already carried by paper | I8 explicitly forbids data or art revisions from rerolling existing genome or stats. |
| 1774 | [S154](#s154) Egg-item save upgrades | New to plan | Egg progression survives ordinary saves. Migrating a removed egg item while retaining a nearly completed hatch is an additional test. |
| 1777 | [S92](#s92) Multipart restore and reported hit geometry | New to plan — already carried by paper | C1 is the accepted restore regression. The same requirement is cited for both the compatibility row and its version-history evidence. |
| 1781 | [S82](#s82) Persistent animal-to-animal relationships | New to plan | C2 covers keeper records. BoD’s historical fix also covers animal relations, for which the plan has no general persistent affinity graph. |
| 1782 | [S132](#s132) Chunk-safe sight and navigation queries | New to plan | Budgeted paths exist. A zero-chunk-load requirement on animal sight and clearance rays is a separate test. |
| 1785 | [S112](#s112) Remembering keepers, harms and crowd eviction | New to plan — already carried by paper | C2/design D1 require durable keeper memory across relog and restart — recent-memory eviction must not erase it. |
| 1786 | [S112](#s112) Remembering keepers, harms and crowd eviction | New to plan — already carried by paper | C4/I8/design D1 explicitly protect keeper progress and bound entries in view during crowding. |
| 1790 | [S82](#s82) Persistent animal-to-animal relationships | New to plan | The source’s recent versus long-term animal acquaintance store is additional — retain the bounded park relationships instead. |
| 1794 | [S133](#s133) Phase timings, workload staggering and flight diagnostics | Already in the plan | BH.1 Load B (backlog 7003–7022) already measures 100 animals — the source’s reported 33% is not a transferable gain. |
| 1797 | [S112](#s112) Remembering keepers, harms and crowd eviction | New to plan — already carried by paper | C4/design D1 already carries the crowded-keeper persistence check. No three-layer store is required to satisfy it. |
| 1800 | [S135](#s135) Keeper diagnostics and developer overlays | New to plan — already carried by paper | P13/I4/design D6 already require plain keeper feedback and a Debug Stick reason — this release record adds no measured benefit. |
| 1912 | [S134](#s134) Animal component lifecycle and saved state | New to plan | A universal component round-trip and metadata lifecycle guarantee is new beyond individual saved fields. |
| 1916 | [S133](#s133) Phase timings, workload staggering and flight diagnostics | Already in the plan | BH.1 records the tick time per system with spark (D417) and JFR events for slow herd ticks (D415, which rules out a home-made timer); a smoothed phase-time series adds nothing (backlog 7019–7026). |
| 1917 | [S133](#s133) Phase timings, workload staggering and flight diagnostics | Already in the plan | BH.1 measures search time, nodes per search and re-path spikes for each species (backlog 7028–7030); a separate smoothed navigation series is not needed. |
| 1938 | [S148](#s148) World-level ledgers and offline record ownership | New to plan | B2 approves a roster — an offline durable world index and ownership/update contract are additional. |
| 1940 | [S102](#s102) Migrations and stable resource identifiers | New to plan | M0.B00 covers renamed IDs. A component-format round trip preserving state in each specimen container is more specific. |
| 1941 | [S102](#s102) Migrations and stable resource identifiers | New to plan | A private namespaced subrecord and unknown-neighbour preservation are new save-format constraints. |
| 3097 | [S21](#s21) Hand feeding, favourites, treats and dropped food | New to plan — already carried by paper | P6 specifies food multipliers, and the paper sets food trust for positive nutrition only without a question (S21a). Trust for dropped food is S21b. |
| 3103 | [S82](#s82) Persistent animal-to-animal relationships | New to plan | D1 uses bounded attacker and keeper records. The 32-recent/100-long-term general animal store is a different proposal, declined. |
| 3104 | [S82](#s82) Persistent animal-to-animal relationships | New to plan | Choosing the better-known of two copies is new — prefer a single authoritative relationship record. |
| 3230 | [S44](#s44) Fuel, charges, regeneration and phase restore | New to plan | I8 addresses repeat hits after reload. Saving the spit's release phase and the end of its 40-tick wait beside the planned cooldown is additional (S44a). |
| 3231 | [S45](#s45) Projectile sweep, friendly filters and impact | New to plan | Saving a live shot's launch data and any hold at the mouth is additional; fixed-damage Dilophosaurus spit needs no speed-scaled damage (S45b). |
| 3233 | [S46](#s46) Attack fire, broken blocks and safe defaults | New to plan — already carried by paper | I8 explicitly requires safe values before config load — the combined attack/world-edit test in this system is the extra work. |
| 3235 | [S7](#s7) Stable animal genome and appearance storage | New to plan | Their 4-bit index aliases at 16 and their asset key is a 32-bit hash; key saved colours by stable layer and asset id and test reload with a changed layer map (S7a). |
| 3237 | [S7](#s7) Stable animal genome and appearance storage | New to plan | Avoiding work when hatch tracing is off is new and has no effect on a living adult. |
| 3238 | [S133](#s133) Phase timings, workload staggering and flight diagnostics | Already in the plan | F2.4 phases each sensor by entity ID and BH.1 varies periods by distance (backlog 4822, 7056) — the source’s exact 2/8 decision cadence is unnecessary. |
| 3239 | [S131](#s131) Multi-medium route search and completion budgets | Already in the plan | F2.4 and F2.5 already bound path work (backlog 4824, 5139). The game-thread design precludes a queue of uncapped worker callbacks. |
| 3240 | [S100](#s100) Pack validation and last usable data | New to plan | I8 protects live animals. Atomic publication of all ordered pack layers needs a new loader guarantee. |
