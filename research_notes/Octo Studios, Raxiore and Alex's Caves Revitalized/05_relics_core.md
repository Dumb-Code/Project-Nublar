# 05 · Relics 0.12.15 (NeoForge 1.21.1): common and server core

**Source root:** `/home/user/octo-studios/relics/src/main/java/it/hurts/sskirillss/relics`
**Scope:** everything except `client/`, `items/`, `entities/`, `effects/`, `blocks/`, `tiles/`.
**Files read:** 315 of 315 Java files (20,084 lines), read as a condensed line-numbered dump (imports, blank lines and brace-only lines removed). **Files not read:** none in scope.
**Read outside scope, only to describe the research mini-games:** `items/relics/base/data/research/ResearchTemplate.java`, `StarData.java`, a few template samples in `items/relics/`, and excerpts of the client research screens, `CrossroadsClues.java` and `DescriptionUtils.java`.
No bulk generated files are in scope. No keyframes, model boxes, AI goals, pathfinding, genetics or breeding code is in this scope. Nothing was built or run; every behaviour below comes from reading code. `[inf]` marks inference.

Relics is a mod of wearable items. Each relic holds abilities. An ability is gated by item level and rank, then opened, then "researched" by a card puzzle. Its numbers are rolled 0–10 and grow with level.

## A. Startup, registries, structure

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA1 | One entry class wires all content through deferred registers, one holder class per content type | about 15 `init/Relics*` classes | Relics.java:21-50 | Good split; use the same per-type registrar layout |
| LA2 | Optional-mod support is switched on only when the mod is present | FTB Teams provider only if `ftbteams` is loaded; IMC `dme-shaderblacklist` to `darkmodeeverywhere` | Relics.java:21-50 | Keep every optional hook behind a load check |
| LA3 | Three custom registries let add-ons register containers, growth curves and puzzles | `relic_containers`, `scaling_models`, `research_games` (only research_games is synced) | init/RelicsRegistries.java:17-30 | Registry for sequencing mini-games and growth curves |
| LA4 | Custom registries are forced to the front of registration order so later content can look them up | mixin on NeoForge GameData | mixin/GameDataMixin | Poor fit: order hack, not needed with lazy holders |
| LA5 | A missing puzzle screen crashes at startup, not when the player opens it | one screen factory per game id; duplicate throws; `validate()` throws on any game without screen | init/RelicsResearchScreens.java:18-40 | Strong: startup check that every machine game or species has its UI and assets |
| LA6 | Every block gets its block item automatically | one loop over registered blocks | init/RelicsBlocks.java:18-24 | Small boilerplate saver |
| LA7 | Creative tabs fill themselves: items declare which tab content they add | iterates all items with `ICreativeTabContent` | init/RelicsCreativeTabs.java:31-45 | Items own their tab entries (eggs, DNA variants) |
| LA8 | Extra item capability lets a boot hold fluid | fluid-handler capability | init/RelicsCapabilities.java | Poor fit: one item only |
| LA9 | Dispensers can throw the XP bottle | projectile dispenser behaviour | init/RelicsDispenserBehaviors.java:6-7 | Dispenser behaviour for feed or dart items |
| LA10 | Shared particle types with per-spawn options | `basic_colored`, `ghostly_fog` | init/RelicsParticles.java:20-21 | One tintable particle type instead of many |
| LA11 | Named effects, two of them one class | immortality, confusion, paralysis, vanishing, anti_heal, bleeding, glitch, flight, tremor (stun class), stun | init/RelicsMobEffects.java:14-23 | Bleeding, anti-heal, stun suit predator attacks and tranquillisers |
| LA12 | Projectile and effect entities registered with tight hitboxes | about 23 types | init/RelicsEntities.java:17+ | Poor fit: relic effects only |
| LA13 | Eight custom core shaders are registered for UI and space effects | relic_fracture, reveal_mask, reveal_panel, spot_glow, line_glow, astral_nebula, astral_glow, astral_void | init/RelicsCoreShaders.java:28-55 | reveal_mask / reveal_panel style suits a scanner fog reveal |
| LA14 | Client looks (post effects, renderers, styles) are supplier registries filled at init | static supplier lists and per-item maps | init/RelicsPostEffects.java:15, init/RelicsRelicStyles.java:16, init/RelicsRelicRenderers.java | Per-item style map without subclassing |
| LA15 | Keys: hold to research, hold for ability list; "held" is polled from the window, not from click events | research LEFT_SHIFT, ability list LEFT_ALT; respects conflict context | init/RelicsHotkeys.java:20-31 | Poll for hold-to-scan keys |
| LA16 | Sounds give each UI verb its own cue | table upgrade, reroll, reset; ability locked, cooldown, cast; connect stars, disconnect stars, finish research, and more | init/RelicsSounds.java:14+ | One cue per machine verb |
| LA17 | Loot modifiers registered as data-driven codecs | two codecs: relic loot, greed loot | init/RelicsLootCodecs.java:16-20 | Global loot modifier for amber or fossil drops |
| LA18 | Command argument types registered for tab completion | 4 argument types, context-free | init/RelicsCommands.java | Typed arguments for species and genes |
| LA19 | Generic function, predicate and large stream-codec helpers | Function2..10, Predicate2..10, composite codec up to 10 fields | misc/function, misc/predicate, misc/stream_codec/ExtendedStreamCodec.java:12-129 | Poor fit except the wide codec helper |
| LA20 | Duck interface carries a field added by mixin | `FluidWalkGraceAccessor` | misc/mixin | Standard technique for per-entity state |

## B. Item data: templates, components, lazy wrappers

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA21 | Each item declares its full behaviour once in code as a template; the stack stores only player progress | template = abilities + leveling + loot sub-builders, cached on first use | api/relics/IRelicTemplateHolder.java:61-201 | Strong: species template (definition) vs individual genome (state) |
| LA22 | Templates can be copied and edited by builders, so configs and events change a copy | `toBuilder` on template tree | api/relics/RelicTemplate.java:19-86 | Variant = base species builder + edits |
| LA23 | Other mods can change one stack's template by context without rebuilding it every read | event 1 collects (id, value) cache key entries or disables cache; event 2 builds only on cache miss | api/relics/data/RelicData.java:47-72; api/events/relic/GatherRelicTemplateCacheKeyEvent.java; ModifyRelicTemplateEvent.java:12 | Strong: stats by biome, age, mutation with a keyed cache |
| LA24 | Template cache is bounded and safe across threads | access-order LinkedHashMap LRU, cap 1024, computed outside the lock then re-checked; all caches registered and cleared on server stop and client logout | handlers/CacheHandler.java:18-80 | Reuse for any derived-data cache (genome to stats) |
| LA25 | Rank changes the template through the cache key | listener at HIGHEST adds `relics:rank` | handlers/RankHandler.java:89-97 | Growth stage as a cache key entry |
| LA26 | All relic progress lives in one item component | `relics:data` = abilities, leveling, statistic (required), options (optional) | init/RelicsDataComponents.java:36-137; api/relics/RelicComponent.java:21-27 | One component for a specimen/sample genome |
| LA27 | About 70 per-item fields are separate components, saved but not listed for network sync by the helper | names `<item>/<field>`, persistent only; fog exposure has a dummy network-only codec | init/RelicsDataComponents.java:36-137, :78-81 | Poor fit: per-item sprawl; group them |
| LA28 | Every relic item gets an empty data component by default | ModifyDefaultComponentsEvent sets EMPTY | init/RelicsDataComponents.java:135-137 | Default component avoids null checks |
| LA29 | Component fields default when absent, so old saves load | `optionalFieldOf` with defaults in every nested record | api/relics/abilities/AbilityComponent.java:33-41; api/relics/abilities/stats/StatComponent.java:22-26; LevelingComponent.java | Migration rule: every new field optional with default |
| LA30 | A bad stored override value is dropped instead of failing the item | `lenientOptionalFieldOf` | api/relics/abilities/stats/StatComponent.java:22-26 | Lenient codec for admin overrides |
| LA31 | Leveling keeps a ledger of where XP came from | component {rank, level, experience, source_experience map "ability.source"} | api/relics/LevelingComponent.java; api/relics/data/LevelingData.java:115-141 | Show "trust/XP earned by feeding, healing, observing" |
| LA32 | Ability state holds its own rolls, stats, mode, activation timers and on/off | {stats, statistic, mode "", rank_modifiers, activation{cooldown, cooldown_cap, ticking, charge}, enabled true} | api/relics/abilities/AbilityComponent.java:33-41; api/relics/abilities/activation/AbilityActivationComponent.java | Per-behaviour state block |
| LA33 | A stat stores its starting roll and an optional hard override | {override value, initial quality 0..10} | api/relics/abilities/stats/StatComponent.java:22-26 | Gene = rolled allele + optional forced value |
| LA34 | Visual options and rank toggles are stored per item | OptionsComponent{visually_flawless true}; RankModifierComponent{enabled true} | api/relics/OptionsComponent.java; RankModifierComponent.java | Cosmetic toggle stored with the specimen |
| LA35 | Data is read and written through short-lived view objects, never the raw component | RelicData, AbilitiesData, AbilityData, AbilityStatData; each set rebuilds immutable copies via toBuilder | api/relics/data/*.java; AbilitiesData.java:23-48 | Clean API over components; watch allocation |
| LA36 | Missing ability state is created on first read; toggle abilities start switched on | TOGGLEABLE starts ticking=true | api/relics/data/AbilityData.java:63-89 | Lazy migration; do it on load, not in getters |
| LA37 | Stacks missing stat rolls are rolled when the item is verified after load | verifyComponentsAfterLoad randomises | mixin/ItemMixin.java:44-69 | Roll-on-load hook for spawn-egg genomes |

## C. Quality, rarity, rolls

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA38 | Each stat rolls a quality 0–10 that sets its starting value | value = min + (max−min)/10·q, 5 decimals | api/relics/data/AbilityStatData.java:147-164 | Gene expression tiers |
| LA39 | Forced values are turned back into a quality for display | q = round((o−min)·10/(max−min)), clamped | api/relics/data/AbilityStatData.java:115-141 | Show stars for edited genomes |
| LA40 | A full reroll targets an overall grade first, then shapes stats to it, so the grade is uniform 0–10 and never the current one | pick target ≠ current; random per stat; raise lowest / lower highest until mean within 0.01; round | api/relics/data/AbilityData.java:196-261 | Strong: fair uniform specimen grade with varied per-gene spread |
| LA41 | Ability grade is the floored mean, and only a perfect set shows 10 | clamp 1..9 unless all 0 or all max | api/relics/data/AbilityData.java:495-521 | "Perfect" reserved for truly perfect |
| LA42 | Item grade is the mean over unlocked abilities that have stats, same perfect rule | 0, 10, else clamp(floor(avg),1,9) | api/relics/data/RelicData.java:122-152 | Whole-animal grade from gene groups |
| LA43 | One 0–1 completion score mixes rank/level progress and grade | (min(rank,max)+levelFraction)/(maxRank+1) + quality/10·0.2·(1−base), clamped | api/relics/data/RelicData.java:155-174 | Specimen completion bar |
| LA44 | A fully maxed item becomes "flawless": gold tint, `_flawless` texture, full-bright, item aura; player can turn the look off | progress ≥ 1 and option on | api/relics/data/RelicData.java:189-194; utils/FlawlessUtils.java:11-59; mixin/ItemRendererMixin.java:15-20 | Cosmetic prize for a perfect specimen |
| LA45 | Gold recolour of any colour is one HSB formula, so no second palette is needed | hue pulled toward 0.125 (clamped 0.10..0.16), sat 0.55+0.35s, bright 0.72+0.28b | utils/FlawlessUtils.java:23-47 | Procedural "elite" tint for UI text and particles |
| LA46 | Single stat reroll | uniform 0..10 | api/relics/data/AbilityData.java:263-267 | Re-run one gene |
| LA47 | Reroll costs XP points and needs an unlocked ability with stats | 150 XP points | api/relics/data/AbilityData.java:461-495 | Cost to resequence |
| LA48 | "Reroll until perfect" is one click; it stops when XP runs out and refuses if the client's idea of "already max" is stale | wasMaxQuality guard; loop on server | network/packets/leveling/C2SRerollAbility.java:32-57 | Bulk action with stale-state guard; add a spend cap |
| LA49 | Chance helper counts consecutive successes | at most 100 by default | utils/MathUtils.java:35-46 | Litter size / multi-mutation rolls |

## D. Levelling, ranks, growth curves

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA50 | Item max level is the sum of what each ability contributes, and grows with rank | Σ contribution(rank)·levelWeight | api/relics/data/RelicData.java:108-115 | Growth cap from traits |
| LA51 | Ability contribution compounds per rank | base 10, +25% ceil per rank: 10, 13, 17, 22, 28, 35 (computed) | api/relics/abilities/AbilityTemplate.java:72-78, :101-102 | Rank-gated cap curve |
| LA52 | Abilities unlock at a level and rank; progress to unlock is shown, never 100% before it is real | progress 0 below rank, else (level−req)/(max−req); percent capped 99 | api/relics/data/AbilityData.java:117-135, :270-298 | Honest progress bar |
| LA53 | XP to level L is the running sum of a growth curve | total(L) = floor(Σ curve(initialCost, step, i), i<L) | api/relics/data/LevelingData.java:215-246 | Data-driven XP curve; precompute it |
| LA54 | XP overflow carries across several levels and negative XP removes levels | loop with 1e-7 epsilon | api/relics/data/LevelingData.java:143-195 | Correct carry code to copy in spirit |
| LA55 | XP and level changes fire cancellable events | experience event carries ability and source | api/events/relic/leveling/*; api/relics/data/LevelingData.java:61-114 | Hook for perks and achievements |
| LA56 | Rank-up costs XP and rank points and raises the cap | XP = round(rankupCost·(rank+1)), 1 rank point; server only | api/relics/data/LevelingData.java:247-282; network/packets/leveling/C2SRankupRelic.java:31-55 | Prestige tier for a park facility |
| LA57 | Destroying a surplus copy pays rank points for that item type | reward 1+rank | api/relics/data/LevelingData.java:255; handlers/RankHandler.java:23-64 | Strong: recycle duplicate samples into species research points |
| LA58 | Rank points are per player per item type, survive death and cannot overflow | Map id→long, saturating add, ≤0 removes; synced on login, respawn, dimension change | handlers/RankHandler.java:23-64; init/RelicsAttachments.java:20-39 | Per-species research currency |
| LA59 | Dismantle and rank-up repeat safely | request id echoed back in a result packet; copy stack, change, then set slot | network/packets/leveling/C2SDismantleRelic.java:33; S2CDismantleResult.java:26; C2SRankupRelic.java:39-55 | Confirm packet for machine actions |
| LA60 | Passive lifetime statistic: time the item has been carried | +1 s every 20 ticks, metric `retention_time`, shown as d:hh:mm:ss | mixin/ItemMixin.java:33-41; api/relics/RelicTemplate.java:38-43; utils/MathUtils.java:48-81 | Animal "days in park"; store on entity, not rewrite item each second |
| LA61 | Per-ability counters feed the description screen | named metrics created lazily, addValue | api/relics/data/AbilityMetricData.java:22-43; RelicMetricData.java | Kills, meals, escapes per animal |
| LA62 | Seven named curve shapes are picked per stat by id | see "How it works 2" | init/RelicsScalingModels.java:20-68; scaling_models/*.java | Strong: data-driven growth curves for genes |
| LA63 | Designers give start value and end value; the code solves the growth factor, numerically if there is no formula | doubling ≤64, then 96-step bisection | api/scaling_models/ScalingModel.java:19-60 | Author targets, not coefficients |
| LA64 | A maxed item reaches exactly the stated target value | steps = max(1, contribution(maxRank)), evaluate at progress·steps, clamp to thresholds, 5 decimals | api/relics/data/AbilityStatData.java:166-195 | Guarantees balance at full growth |
| LA65 | Lower-is-better stats are detected from the numbers | target below initial | api/relics/abilities/stats/AbilityStatTemplate.java:33-36 | Hunger drain, aggression |

## E. Abilities, activation, predicates

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA66 | Seven activation kinds share one start/tick/end callback | NONE, INSTANTANEOUS, INTERRUPTIBLE, CYCLICAL, TOGGLEABLE, CHARGEABLE, CYCLE_MODE; stages START/TICK/END | api/relics/abilities/activation/AbilityActivationType.java:12-20 | Behaviour kinds for tools and handler items |
| LA67 | Named conditions gate casting or visibility and can be shown to the player | predicate types CAST, VISIBILITY | api/relics/abilities/activation/AbilityActivationPredicateType.java:4-5; api/relics/data/AbilityData.java:371-397 | "Why can't I?" list on machines |
| LA68 | If an active ability can no longer run it stops itself and runs its end step | canPlayerActivate false while ticking → END | api/relics/data/AbilityData.java:402-449 | Clean teardown of held effects |
| LA69 | Activation needs item in the right slot type, unlocked, enabled, off cooldown, conditions met | containers per ability | api/relics/data/AbilityData.java:397-408 | One gate function |
| LA70 | Cooldown keeps its largest value so the HUD can draw a fraction | cooldown, cooldown_cap | api/relics/data/AbilityData.java:326-369 | Cooldown arc on tools |
| LA71 | Modes cycle by key; any mod can veto | mode string; cancellable switch event with from/to; icon id+"_"+mode | api/relics/data/AbilityData.java:142-194; AbilityTemplate.java:31-110; api/events/relic/abilities/ability/AbilityModeSwitchEvent.java | Command modes for a handler whistle |
| LA72 | Declaring modes without an activation type makes it a mode switch automatically | non-empty modes and not active → CYCLE_MODE | api/relics/abilities/AbilityTemplate.java:31-110 | Sensible defaults in builders |
| LA73 | Rank modifiers are optional perks unlocked at a rank that the player can switch off | unlocked at rank; enabled default true | api/relics/data/AbilityRankModifierData.java:35-58 | Toggle for unlocked facility upgrades |
| LA74 | Description lines and XP sources can be visible, hidden or obfuscated by condition, rank or mode | VISIBLE/HIDDEN/OBFUSCATED chain; rank form shows required rank; default lang keys derived from ids | api/relics/VisibilityState.java:4-6; api/relics/abilities/ExperienceSourceTemplate.java:42-110; AbilityStatisticTemplate.java | Strong: dinopedia entries that reveal as studied |
| LA75 | One query object answers "which of my worn copies of ability X are usable, and their values" | lookup, located, active, forStat, sum/max/min/best, controller = first entry | utils/RelicStacks.java:29-246 | Query over a player's equipped tools |
| LA76 | Items are found across hands, inventory and Curios, each physical stack once with all the slot types it is in | identity de-dup | api/relic_containers/RelicContainer.java:25-61, :104-119; SlottedRelicContainer.java:16-45; relic_containers/*.java; init/RelicsRelicContainers.java:16-18 | Container abstraction for worn gear |
| LA77 | A slot reference can be sent over the network and resolved again | dispatch by container id; unknown id throws DecoderException; Curios uses (identifier, index); hand ref resolves only if that slot is still selected | api/relic_containers/RelicStackReference.java:14-21; relic_containers/*StackReference.java | Stable remote reference to an item |
| LA78 | Attribute modifiers get one id per item, attribute, slot and index, so two copies both count and can be removed | `<item>_<attribute>_<slot>_<index>[_tag]`; transient; reapplied only when value or operation changes | utils/EntityUtils.java:144-209 | Gear stacking without id clashes |

## F. Stacking and synergies

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA79 | Extra copies of a bonus give less each time | 2^(1−position): 100%, 50%, 25% ...; position counted per item or per shared group `modid:ability/stat` | api/relics/abilities/stats/StatStacking.java:50-146; AbilityStatStackingTemplate.java | Strong: several enrichment items or feeders with diminishing effect |
| LA80 | Six combine rules | ADDITIVE, MULTIPLICATIVE a+b+a·b around neutral, SEQUENTIAL a+(1−a)b, BEST, MIXED, PARALLEL (+UNDEFINED); neutral value per stat; result clamped | api/relics/abilities/stats/StatStackingType.java; StatStacking.java:167-206 | Pick rule per stat |
| LA81 | Best copy counts first, and rounded contributions still add up to the rounded total | sorted best first (lower-is-better aware); running-sum residual rounding | api/relics/abilities/stats/StatStacking.java:113-146 | Tooltips whose parts match the total |
| LA82 | Only compatible stats stack together | same type, neutral, group, lower-is-better, rounding presence | api/relics/abilities/stats/AbilityStatTemplate.java:38-42 | Safety rule for shared buffs |
| LA83 | Items that share a group can be listed as partners | scans templates | api/relics/data/AbilityStatData.java:212-260 | "Also stacks with" line |
| LA84 | Two or more items worn together unlock a joint bonus | conditions per partner: level, rank, quality, progress, containers, ability conditions | api/relics/synergies/SynergyTemplate.java; conditions/RelicConditionTemplate.java:16-47 | Set bonus: fence + sensor + station |
| LA85 | Partner pairing forms as many complete kits as possible, best with best | filter eligible, sort by progress, kits = smallest group size | api/relics/data/SynergyData.java:54-164 | Pairing for multi-part machines |
| LA86 | Kit strength scales with how far past the minimum each partner is | (p−min)/(1−min), binary if min ≥ 1, averaged, clamped; stat = min+(max−min)·progress | api/relics/data/SynergyData.java:280-288; SynergyStatData.java:72-87 | Smooth synergy strength |
| LA87 | Synergies have modes and rank perks like abilities | mode "disabled" removes it; perk at max listed rank | api/relics/data/SynergyData.java:172-215; SynergyRankModifierData.java:38-58; api/events/relic/abilities/synergy/SynergyModeSwitchEvent.java | Toggleable set bonus |

## G. Targeting (who an effect may touch)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA88 | Each player chooses, per ability, which creature groups it may hit or help | 9 groups with (harm, help) defaults: self(off,on), hostile(on,off), neutral(on,off), peaceful(on,off), tamed(off,off), own tamed(off,on), allied tamed(off,on), team players(off,on), other players(on,off) | api/relics/abilities/targeting/AbilityTargetingOption.java:7-40; api/relics/data/AbilityTargetingData.java:37-91 | Strong: turret, fence, dart and guard-animal targeting settings |
| LA89 | Choices persist per player and per ability, not per item | attachment key `itemid#ability` or `itemid#synergy#id`; selector→option→bool; copy on death | api/relics/AbilityTargetingComponent.java; PlayerAbilityTargetingComponent.java; init/RelicsAttachments.java:20-39 | Settings follow the player |
| LA90 | Creature is sorted into a group by a fixed order of checks | self, player, tamed, Enemy, NeutralMob, mob category, fallback by selector | utils/TargetingUtils.java:174-199, :222-248 | Threat classifier |
| LA91 | Harm never hits yourself or your own pets and respects server PvP, even through an owned creature | owner check + canHarmPlayer of owner | utils/TargetingUtils.java:201-220 | Essential for guard dinos |
| LA92 | Allies are: same UUID, owner/pet, same owner, or any team provider | works by owner UUID, so owner may be offline | utils/TargetingUtils.java:152-172 | Herd and keeper loyalty |
| LA93 | Team mods plug in as providers; a crashing provider is logged and skipped | ordered map id→provider, try/catch each | api/relics/abilities/targeting/AbilityTargetingApi.java:11-28 | Strong: hardened plugin seam |
| LA94 | Vanilla teams and FTB Teams supported; FTB resolves pet owners | isAlliedTo both directions; manager-loaded guard | compat/minecraft/MinecraftTargetingProvider.java; compat/ftbteams/FTBTeamsTargetingProvider.java:21-58 | Park staff teams |
| LA95 | One-call helpers check targeting then hurt or add effect | hurtEnemy, addHarmfulEffect, addBeneficialEffect, synergy forms | utils/TargetingUtils.java:110-150 | Central damage gate |
| LA96 | Target list for seeking effects is priority-ordered | players/monsters, then neutral, then rest; then distance; needs line of sight; no armor stands, creative, spectators | utils/EntityUtils.java:360-367 | Sensor target pick |

## H. Research flow and mini-games

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA97 | Three steps per ability: meet level/rank, click to open the lock, play a card game then draw the constellation | lockOpen, starsFound, researched | api/relics/data/AbilityData.java:453-459; network/packets/description/ability/C2SPacketAbilityUnlock.java:31-44 | Strong: DNA flow: unlock sample → read fragments → join sequence |
| LA98 | One card and star layout per ability drives all games | card 22×31 px shown ×5 (110×155); stars {index, x, y}; undirected links | items/relics/base/data/research/ResearchTemplate.java:22-85 (outside scope) | One authored genome card, six games |
| LA99 | Six registered puzzles, plus a final link stage that is not in the registry | details, puzzle, shards, recall, crossroads, rings; `gesture` = constellation | init/RelicsResearchGames.java:18-23; research/ConstellationStage.java:12-14 | Rotating sequencing methods |
| LA100 | Which game a player gets is fixed per player and ability, so reopening cannot reroll it | seed = hash(itemid#ability, player UUID); template may preset one | api/relics/data/ResearchData.java:92-116, :196-200 | Seed by (specimen, player) |
| LA101 | Player may swap to another game for XP, then cycle among visited ones free | swap 50 XP points; history list + index | api/relics/data/ResearchData.java:34, :125-164; network/packets/research/PacketChangeResearchGame.java:40 | Pay to change sequencing method |
| LA102 | The next game is prepared early so switching never stalls | pre-generate when one unvisited game remains | api/relics/data/ResearchData.java:125-130 | Pre-warm expensive generators |
| LA103 | A game that cannot build a fair board for this card is hidden or dropped | isAvailable(context) and prepare() gates | api/research/ResearchGame.java; api/relics/data/ResearchData.java:72-84, :175-194 | Validate generator per species |
| LA104 | Progress of each game is kept separately, so switching loses nothing | map game id → {int list progress, int list hints, guided}, immutable copies | api/research/ResearchGameState.java:8-21; api/relics/ResearchComponent.java:20-51 | Compact generic save for any puzzle |
| LA105 | Editing a card layout in an update resets unfinished research only | stored layoutId (murmur3 of stars and links) vs template; keeps lock and history | items/relics/base/data/research/ResearchTemplate.java:36-48; api/relics/data/ResearchData.java:249-271 | Strong: safe migration when puzzle data changes |
| LA106 | Admin or config with no stars means instantly researched | empty star map | api/relics/data/ResearchData.java:319-345 | Data switch to skip a puzzle |
| LA107 | Research percent shown: game is half, constellation the other half | p/2, or (1+p)/2 after stars found | api/relics/data/ResearchData.java:413-428 | Two-stage progress bar |
| LA108 | Final stage: draw the lines between found stars; wrong lines are ignored with no penalty | pair of star ids; all links → done | research/ConstellationStage.java:19-42 | Sequence assembly step |
| LA109 | Constellation hint points at the star with most missing lines | sorted by missing-link count | research/ConstellationStage.java:51-72 | "Start here" hint |
| LA110 | Detail game: find a zoomed 6×6 patch on a fogged card and hold still on it | one star per round, per-player order; exact pixel match; hold 500 ms; moving cancels | research/DetailResearchGame.java:7-20; ScanSample.java:12-45; client .../ScanResearchScreen.java:25, :132-197 | Microscope match game |
| LA111 | Puzzle game: unscramble 6 card tiles by swapping neighbours; stars appear as their tiles are placed | 2 columns × 3 rows; start 5–6 optimal swaps away with no tile placed | research/PuzzleResearchGame.java:19-146 | Fragment reassembly; see How it works 4 |
| LA112 | Recall game: study the card, then place a 10×10 patch from memory | tolerance 3 px; a hit also reveals up to 2 stars within 4 px; miss shows both spots | research/RecallResearchGame.java:12-158 | Memory match on gel bands |
| LA113 | Crossroads game: two strips give one coordinate each; click where they cross | two 8×8 px clues with a tick; accept ±11 screen units (2.2 px); reveals up to 3 nearby stars | research/CrossroadsResearchGame.java:10-65; client .../misc/CrossroadsClues.java:10-40 | Coordinate read-out game |
| LA114 | Ring game: move pegs on a rope net until no ropes cross and every star holds a peg | see How it works 7 | research/RingResearchGame.java:12-116; RingBoard.java:15-252; RingGenerator.java:20-373 | Untangle the helix: excellent fit |
| LA115 | Shard game: draw one route through the stars on a grid, turning exactly at two marked corners | see How it works 8 | research/ShardResearchGame.java:14-189; ShardGrid.java:22-362 | Trace-the-strand game |
| LA116 | Buying one hint or all hints | 50 XP each by default; "all" turns on guided mode that recomputes after every move | api/relics/data/ResearchData.java:440-444; network/packets/research/PacketResearchHint.java:48-80 | Paid assist |
| LA117 | Only one hint can be active; a second purchase waits | isHintActive per game | network/packets/research/PacketResearchHint.java:61; research/*ResearchGame.java | Prevents wasted spend |
| LA118 | Server owns the puzzle: client sends only moves; sound only if state changed | game id must match; finish volume 0.75; step pitch 0.75–1.25 | network/packets/research/PacketResearchAction.java:44-73 | Strong: server-authoritative minigame pattern |
| LA119 | Puzzle open request is a round trip listing allowed games | C2SOpenResearch → S2CResearchGames | network/packets/research/C2SOpenResearch.java:29; S2CResearchGames.java | Server decides choices |
| LA120 | Change of research state fires an event | PlayerResearchChangedEvent | api/events/relic/PlayerResearchChangedEvent.java | Achievement hook |
| LA121 | Research is stored on the player, not the item, keyed per ability; empty entries are deleted | attachment `player_research`, codec, copy on death | init/RelicsAttachments.java:20-39; api/relics/PlayerResearchComponent.java:22-27 | Strong: species knowledge belongs to the keeper |
| LA122 | Other players see only results, never puzzle progress or answers | trackers get {lockOpen, researched, starsFound=researched}, sent only when those change | handlers/PlayerResearchHandler.java:44-94 | Anti-leak sync |
| LA123 | Sync on login, respawn, dimension change and when another player starts tracking; full vs delta | `full` flag, manual codec | handlers/PlayerResearchHandler.java:20-55; network/packets/research/S2CSyncPlayerResearch.java:32-100 | Complete sync checklist for attachments |

## I. Loot and reward pacing

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA124 | At most one themed relic per loot roll, with a flat global chance then a weighted pick | chance 0.2 (config `relicGenChance`) | level/RelicLootModifier.java:46-94; config/LootConfigData.java:8 | Pacing knob for amber/fossils |
| LA125 | Where an item drops is data: dimension, biome, loot table patterns and weight | regex full match, literal fallback if regex invalid; all three lists must match | level/RelicLootModifier.java:100-132 | Species-by-biome dig loot |
| LA126 | Matching entries are built once when the server starts | cache of loot entries | level/RelicLootModifier.java:136-147 | Pre-index; clear on stop |
| LA127 | A curse trades loot for XP: rings can void chest or ore drops | per ring chance roll; +1 XP; metric `nullified_tables`; non-block tables and `c:ores` blocks | level/GreedLootModifier.java:33-82 | Poor fit: punishes the player's loot |
| LA128 | Piglin mask trades a whole stack at once with XP in proportion | up to N ingots per barter | mixin/PiglinAiMixin | Bulk trade with a trader NPC |
| LA129 | XP bottles and player XP are one shared currency for reroll, hints, swaps and rank-up | 150 / 50 / 50 / round(cost·(rank+1)) XP points | api/relics/data/AbilityData.java:461; ResearchData.java:34; LevelingData.java:247 (all under api/relics/data) | One sink currency; keep prices visible |
| LA130 | Exact vanilla XP maths so costs can be shown as levels lost | total(L): L²+6L; 315+37o+5o(o−1)/2; 1395+112o+9o(o−1)/2; inverse to 0.1 level | utils/EntityUtils.java:257-340 | "Costs 1.3 levels" in UI |

## J. Config

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA131 | Per-item config files exist only if the pack author opts in, with a warning that they are not auto-updated | `enabledExtendedConfigs` false; `relics`, `relics/loot`, `<route>/relics/<item>` | init/RelicsConfigs.java:19-34; config/RelicsConfigData.java:17 | Strong: defaults in code, opt-in full override |
| LA132 | Every ability number, curve id, unlock level, XP curve and loot entry is overridable | levelWeight, requiredLevel, levelContribution, stats{initial min/max, threshold min/max, scalingModel, target}, initialCost, step, entries{dimensions, biomes, tables, weight} | config/data/AbilityConfigData.java:18-24; StatConfigData.java:17-29; LevelingConfigData.java; LootEntryConfigData.java | Species tuning file shape |
| LA133 | Config load replaces the default template and rebuilds the loot cache | onLoadObject | config/data/RelicConfigData.java:25-45 | Reload hook invalidates caches |
| LA134 | Admin lists block problem attributes and entities from two effects | gravity, scale, Ars Nouveau entries | config/RelicsConfigData.java:27-60 | Tag or config blacklist for capture tools |
| LA135 | Auto GUI scale is forced to an even number on chosen screens | `enabledAutoScale` true | config/RelicsConfigData.java:22; mixin/WindowMixin.java:15-61 | Crisp pixel-art UI; use with care |

## K. Commands

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA136 | Op command tree edits the held relic | maximize, minimize, level, experience, rank, statistic; permission 2; SET/ADD/TAKE; "all" | commands/RelicsCommand.java:27-210 | QA tool for specimens |
| LA137 | Player-level and ability-level debug commands | player rank_points/lock/research; ability statistic/stat/quality/randomize | commands/RelicsCommand.java:211-470 | Reset puzzles during testing |
| LA138 | Arguments suggest what the held item actually has | 4 custom argument types | commands/arguments/AbilityArgument.java:30-60; AbilityStatArgument.java; *MetricArgument.java | Context-aware suggestions |
| LA139 | Maximize really means done | rank, level, research complete, quality 10 | commands/RelicsCommand.java:29-59 | One-shot test setup |

## L. Networking and validation

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA140 | About 50 payloads under one optional, versioned registrar with send helpers | version "1.0", optional(); toServer/Client/Tracking/TrackingChunk | network/NetworkHandler.java:65-135 | One registry; optional() hides version mismatch, avoid for required content |
| LA141 | Item actions are checked against the live menu: container id, spectator, still valid, slot range, slot active and real, relic item | three slot grades: action, editable, removable | client/screen/description/misc/DescriptionUtils.java:244-320 (called by server handlers) | Strong: one shared slot validator for machine GUIs (place it in common code) |
| LA142 | Packets also carry what the client believed (item, rank, count, max) so a stale click does nothing | optimistic concurrency | network/packets/leveling/C2SRankupRelic.java:31-55; C2SDismantleRelic.java:33; description/ability/C2SPacketAbilityUnlock.java:31-44 | Strong: stale-click protection |
| LA143 | Wrong container closes the screen with a red explanation | `info.relics.researching.wrong_container` | network/packets/description (IRelicValidator) | Player sees why it failed |
| LA144 | Totem-style pop-up animation can be triggered for any item | displayItemActivation | network/packets/PacketItemActivation.java:31 | Discovery flourish for a new species |
| LA145 | Effects on other entities are mirrored to watchers so visuals can render | add/update/remove as CompoundTag | mixin/LivingEntityMixin.java:80-111; network/packets/PacketSyncEntityEffects.java:43 | Tranquilliser state visible on dinos |
| LA146 | Server can push motion, particles, entity target | 3 small payloads | network/packets/S2CSetEntityMotion.java:34; S2CSpawnParticle.java:37; sync/S2CSyncEntityTargetPacket.java:29 | Target sync for gaze or head tracking |
| LA147 | Inventory satchel packets use capped varint arrays, finite-float checks, slot checks and UUIDs | cap = inventory size; merge list cap Short.MAX/32; deposit checks spectator, container id, stillValid | network/packets/item/astral_satchel/*.java | Hardened bulk-transfer pattern |
| LA148 | Server picks a path and the client animates items flying along it | list of positions | network/packets/item/astral_satchel/S2CAstralSatchelMotion.java:47; S2CCloseAstralSatchel.java:21; S2CAstralSatchelInventoryFull.java:23 | Visual item transport |
| LA149 | Held-item cycling keys accept any delta and wrap | floorMod | network/packets/item/cut_glass_boot/C2SCycleFluid.java:36; rider_flute/C2SCycleRiderFluteSlot.java:33 | Wrap, don't trust |
| LA150 | Ability, mode, perk, visual-option and targeting toggles each have a tiny packet | one class per verb | network/packets/abilities/*.java; description/**; targeting/*.java | Keep handlers small but share validation |
| LA151 | Bounce from a surface spawns speed-scaled clouds on clients | speed·5/0.1 cloud + 50·speed particles | network/packets/item/springy_boot/S2CBounceFromSurface.java:36 | Impact dust scaled by speed |

## M. Screen shake and colour-split feedback (`dev/`)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA152 | Server creates a positional screen effect that only nearby players receive | radius default 1, duration 20 ticks, amplitude 1, speed 5 Hz; sent to chunk trackers or one player | dev/shake/Shake.java:34-70; ShakeManager.java:18-40; dev/chromatic_aberration/*.java | Strong: T. rex footsteps and roars |
| LA153 | Effect follows an entity or stays at a point | anchor ENTITY id or POSITION | dev/anchor/Anchor.java; EntityAnchor.java; PositionAnchor.java | Shake follows the animal |
| LA154 | Strength fades in and out smoothly and with distance; far effects also shake slower | smoothstep; falloff 1−d/r; speed×falloff | dev/shake/Shake.java:100-232 | Distance feel without new assets |
| LA155 | Shake is directional: pitch by how much you look up/down at it, yaw by side, plus roll; camera also moves along the line to the source | per-axis frequency jitter 0.8–1.2 seeded from UUID | dev/shake/Shake.java:160-232 | Heavy steps read as coming from a side |
| LA156 | FOV can pulse with the same model | sine | dev/shake/Shake.java:190-191 | Roar punch |
| LA157 | Several shakes add up and are rotated into camera space | sum all; rotation ×10 degrees; offset via camera move(−z, y, x) | mixin/shakes/CameraMixin.java:17-56; AbstractClientPlayerMixin.java; GameRendererMixin.java:20-28 | Compose herds of footsteps |
| LA158 | Same manager drives a colour-split post effect | UUID map; same id replaces | dev/chromatic_aberration/ChromaticAberrationManager.java; mixin/chromatic_aberration/GameRendererMixin.java | Sting or tranquilliser feedback |

## N. Mixins: movement, rendering, input hooks

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA159 | Item data template is built when the item is constructed | only for relic items | mixin/ItemMixin.java:24-30 | Poor fit: calls overridable code from super constructor |
| LA160 | Item names of top items shimmer with a travelling gradient | 2 s period, triangle wave + cosine ease per character | mixin/ItemMixin.java:72-121 | Rare-specimen name |
| LA161 | Tooltip hint "hold key to research" in container screens | one line | mixin/ItemClientMixin.java:23-33 | Discoverability |
| LA162 | A bobbing badge on the inventory icon says something can be unlocked or researched | offset sin/cos(t·0.25)·0.75 px, scale 0.45·(1±0.1) | mixin/GuiGraphicsMixin.java:59-112 | Strong: "sample ready" badge; cache the check |
| LA163 | Held orb items spin and bob in first person | about 1°/tick, bob 0.05 | mixin/ItemInHandRendererMixin.java | Amber vial idle motion |
| LA164 | Post-processing chains are created lazily, resized with the window, run before world or after screen | stages LEVEL and SCREEN | mixin/GameRendererMixin.java:37-93; api/post_effects/PostEffect.java:6; RenderStage.java | Night-vision goggles, scanner overlay |
| LA165 | Custom particle render types are inserted into the vanilla order | indices 4, 5, 6 | mixin/ParticleEngineMixin.java | Fragile by index |
| LA166 | Any screen can host its own particles and ticking widgets | per-screen-class store with lifetime | mixin/ScreenMixin.java | Sparkles in a sequencer GUI |
| LA167 | Hovered slot-drag shows a preview of the split | container screen hook | mixin/AbstractContainerScreenMixin.java | Poor fit: inventory detail |
| LA168 | Slot clicks fire a mod event on both sides with vanilla legality checks | PICKUP, QUICK_MOVE, SWAP, THROW; skips result slots, inactive slots | mixin/AbstractContainerMenuMixin.java; MultiPlayerGameModeMixin.java; api/events/utility/ContainerSlotClickEvent.java | Drag-item-onto-item actions |
| LA169 | Drops are redirected into a floating satchel | creative screen, server packet listener, local player | mixin/CreativeModeInventoryScreenMixin.java; ServerGamePacketListenerImplMixin.java; LocalPlayerMixin.java | Poor fit: item-specific |
| LA170 | Space-like realm replaces world rendering | skips vanilla stars | mixin/LevelRendererMixin.java | Poor fit: one item's dimension view |
| LA171 | Glitch effect re-renders a model into a mask by repeating vanilla animation maths; tremor shakes the model | LivingEntityRenderer hook | mixin/LivingEntityRendererMixin.java | Tremor suits sedated or cold animals |
| LA172 | Stun locks camera, mouse and all keys except ESC | effects STUN/PARALYSIS | mixin/CameraMixin.java:14-19; MouseHandlerMixin.java; KeyboardHandlerMixin.java; LivingEntityMixin.java:67-78 | Poor fit for players; immobility hook suits tranquillised dinos |
| LA173 | Invisible-to-AI effect | canBeSeenByAnyone false | mixin/LivingEntityMixin.java | Scent-mask item |
| LA174 | Jump boost, air drag and ground friction scale with stats | air drag 0.91 up to 0.985; friction event | mixin/LivingEntityMixin.java:36-66; api/events/utility/LivingSlippingEvent.java; EntityBlockSpeedFactorEvent.java | Terrain traits |
| LA175 | Collision shape can be changed for fluid walking, passing leaves, air walking, phasing | 4 HEAD injects; sneak falls through; phasing only destroy speed ≥ 0 | mixin/BlockStateMixin.java:24-102 | Leaf pass-through suits large animals; merge into one hook |
| LA176 | Fluid surface can be treated as solid via event, with a grace counter so walkers do not sink between ticks | footprint check feet −1.25..+0.5; skips sneak edge guard | mixin/EntityMixin.java; PlayerMixin.java:41-101; api/events/utility/FluidCollisionEvent.java:9 | Wading animals |
| LA177 | Fall on a springy block or boot bounces; sneaking sends an expanding ground ring | fall ≤ −0.75, cooldown 5 ticks, volume clamp(0.5+0.5v,0.5,2), pitch max(0.1,2−0.75v); radius min(25, round((1+stat)·v)); one ring per tick; surface search ±8 | mixin/BlockMixin.java; utils/WorldUtils.java:44-72 | Strong: stomp shockwave for sauropods (cap radius) |
| LA178 | Portals are blocked while an item effect is running | entity hook | mixin/EntityMixin.java | Stop captured animals escaping by portal |
| LA179 | Using the flute takes priority over entity interaction | early intercept | mixin/PlayerMixin.java | Handler tool priority |

## O. Compatibility

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA180 | Air walking still works with Lithium installed | keeps empty chunk sections in its collision sweeper | mixin/compat/lithium/ChunkAwareBlockCollisionSweeperMixin.java:14-29 | Check custom collision under Lithium |
| LA181 | Relics keep working inside Sophisticated Backpacks | recursive tick, depth ≤ 5, visited UUIDs, write back only if changed | mixin/compat/sophisticatedbackpacks/BackpackItemMixin.java:31-66 | Strong: bounded recursion for stored samples or eggs |
| LA182 | Backpack menus report slot clicks too | same event | mixin/compat/sophisticatedcore/StorageContainerMenuBaseMixin.java:16+ | Cover modded menus |
| LA183 | Addons can redirect fluid, friction, block-speed and tooltip behaviour by event, not mixin | utility events | api/events/utility/*.java; TooltipDisplayEvent.java:11 | Offer events for add-ons |
| LA184 | In-game item page links to a wiki page built from the item id | URL per namespace and path | api/relics/IDocsEntry.java:11-14 | Dinopedia "open wiki" button |

## P. Description screen data (server-safe model of the UI)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA185 | Item book has ordered categories that hide when empty | relic 1, ability 2, synergy 3 | api/relics/description/DescriptionCategories.java; DescriptionCategory.java; description_categories/*.java | Dinopedia tabs |
| LA186 | Ordered sub-pages with their own show rules | description 1, experience 2 (only if unlocked with sources), statistics 3, targeting 4; relic 1-3; synergy 1, 4 | api/relics/description/DescriptionSubcategories.java:21-30; description_subcategories/*.java | Add-on extensible encyclopedia |
| LA187 | Requirements are objects with a test and a generated title | lang `relics.operation_condition.<cat>.<type>.<id>` | api/relics/description/OperationCondition.java:12-30; OperationType.java | Strong: one object drives both gate and tooltip |

## Q. Utilities

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LA188 | Delayed actions on server or client ticks, cancellable | new tasks queue separately to avoid concurrent modification; cleared on stop, logout, level unload | utils/ServerScheduler.java:13-64; ClientScheduler.java:19-75 | Short VFX sequences only; not saved |
| LA189 | Drop-or-give item | motion ±0.15 sideways, 0.1–0.3 up, pickup delay 20 | utils/EntityUtils.java:78-95 | Safe reward hand-off |
| LA190 | Look-at entity ray test honouring vehicles and pick radius | shooter-to-distance clip | utils/EntityUtils.java:97-141 | Scanner targeting |
| LA191 | Steer an entity toward a point | normalised direction × speed, sets velocity | utils/EntityUtils.java:37-41 | Projectiles only, not pathing |
| LA192 | Ground-hugging particle ring | points = ceil(2πr/step); walks each point up or down up to 16 tries; liquids count as solid; shrinks radius when spherical | utils/ParticleUtils.java:60-119 | Footstep and roar rings on terrain |
| LA193 | Particle burst on a cube shell | only surface cells, jitter ±0.5 | utils/ParticleUtils.java:33-53 | Hatch burst |
| LA194 | Lightning and line from particles | segments = max(min, dist·perBlock), ±jitter per vertex | utils/ParticleUtils.java:121-164 | Electric fence arcs |
| LA195 | Sphere of block positions without testing the whole cube | per-slice radius | utils/WorldUtils.java:15-31 | Area scans |
| LA196 | Find ground near a height | search down, then up, fallback to start | utils/WorldUtils.java:33-72 | Decal and spawn placement |
| LA197 | Block entity ticker type check | one generic helper | utils/TickerUtils.java:10-11 | Boilerplate |
| LA198 | Sprite sheet animation from `.mcmeta` or equal frames | (frame, ticks) list; loop by time mod total | utils/data/AnimationData.java:22-126 | GUI flipbooks from existing art |
| LA199 | Fluent sprite drawer with anchor, mirror, tint and frame | 9 anchors; reused single instance; restores shader colour | utils/data/GUIRenderer.java:62-227; SpriteAnchor.java; SpriteMirror.java | Fluent GUI blit, but not a singleton |
| LA200 | GUI scissor in scaled coordinates | converts and flips Y | utils/data/GUIScissors.java:7-25 | Vanilla has enableScissor; poor fit |
| LA201 | UI animation clock independent of ticks and pause | nanoTime since start; partial tick helper can ignore pause | utils/RenderUtils.java:23-36 | Smooth menu animation |
| LA202 | Saved world position record | dimension + Vec3 codec | utils/data/WorldPosition.java:15-28 | Return points (GlobalPos already exists) |

## How it works

### 1. Template, key and cache
State: a code-built template per item; an LRU of modified templates.
Steps on every read: (1) post a "gather key" event; listeners add (id, value) pairs or turn caching off. (2) Key = (item, pairs). (3) Hit: return it. (4) Miss: copy the default with its builder, post "modify template", store. The stack never stores the template, so balance changes apply to old items.

### 2. Growth curves (b = rolled start, t = target, n = level steps, m = solved factor)
- additive: b + m·n, m = (t−b)/n
- multiplicative_base: b·(1 + m·n), m = (t/b − 1)/n, 0 if b = 0
- exponential: b·(1+m)^n, m = (t/b)^(1/n) − 1, 0 if b = 0 or signs differ
- logarithmic: b + m·ln(n+1), m = (t−b)/ln(n+1)
- radical: b + m·√n, m = (t−b)/√n
- exponential_decay: b + (1 − e^(−n))·m, m = (t−b)/(1 − e^(−n))
- exponential_saturation: b − m·expm1(−n·|m|); no closed inverse, uses the base solver.
Base solver: 0 if n ≤ 0 or b = t. Pick sign from direction, double the guess up to 64 times until it overshoots, then bisect 96 times. The displayed value is evaluate(b, m, levelFraction·steps), clamped to thresholds.

### 3. Sequential games (shared base)
Star order = star ids sorted, shuffled with a Random seeded by (ability key, player UUID). Remaining = order minus found. The first remaining id is the current target. A correct answer appends it; the last one sets "stars found" and moves to the constellation stage. Progress = found/total. Hints = remaining ids not yet hinted.

### 4. Puzzle (tile swap)
- Generator, once at class load: breadth-first search from the solved order over swaps of orthogonally adjacent tiles (6 tiles, 7 adjacent pairs, 720 orders). This stores the exact distance of every order. Start list = orders at distance 5–6 with zero tiles in place. A player's board = start list[seeded random].
- Tile bounds: width 11 px; row tops 0, 10, 21, 31. A star needs every tile that contains it (edges inclusive) in its home place.
- Move: two adjacent indices. Solved order → stars found.
- Hint: a move is first·6+second. Among swaps that reduce distance, prefer one that keeps placed tiles, then most stars shown, then most tiles placed. Guided mode lists the whole optimal route (length = distance). A single hint clears when followed, and is recomputed if the player does something else.
- Progress = placed/6.

### 5. Detail and Recall
- Sample = square crop (6 or 10 px) centred on a star, clamped inside 22×31. An answer is [star id, x, y] of the crop's top-left, range-checked.
- Detail: card is fogged; the cursor is a lens. Holding the mouse 500 ms submits. Accept only an exact match. The goal panel shows the magnified crop.
- Recall state = [stage, target, (−1, missX, missY), found...]. STUDY: player looks; a click starts QUESTION. QUESTION: the crop is shown, the player places it from memory; accept squared offset ≤ 3². A hit adds the target plus up to 2 unfound stars within 4 px of the crop centre, nearest the target first. Target choice: random among unfound, not the one just missed if others remain; in guided mode, fixed seeded order and repeat on miss. MISSED: a click asks again.

### 6. Crossroads
Stars remaining in seeded order; target = first. Clues (screen units, card ×5, window 40): the column clue is a crop whose x window contains the star and whose y is random at least 35 away, with a tick at the star's x offset; the row clue mirrors it. Seed = game seed + star id. Player clicks a point; server accepts |dx|,|dy| ≤ 11. Reveals the target plus others within 3.2 card px, 3 at most. Hints = the list of targets that would clear the board.

### 7. Rings (untangle)
Objects: pegs (one per star, movable), sometimes fixed posts, ropes between pegs/posts. Win: every star has a peg exactly on it and no two ropes cross. Which peg sits on which star is free.
Input [peg, x, y] in screen units, clamped to 5..104 × 5..149. Within 8 of another peg → swap; within 8 of a star → snap; within 9 of a post → rejected.
Generator, seed = hash(stars, links), so all players share a board per card:
1. Reject cards with fewer than 3 stars or stars too near the border or each other (8 units).
2. If all stars are on one line, add 2 posts on the emptier side. If ≤ 4 stars, add a post on the top row and one on the bottom row, the best of 3 x positions; fail if closer than 9.
3. Candidate ropes: every pair except post–post; precompute which pairs of ropes cross (bit sets).
4. Ten passes: weight = length (pass 0), else length·(0.65..1.65) plus a penalty of √(area/points) if the rope is an authored link. Greedy shortest-first spanning tree where each considered rope bans all ropes crossing it. Add max(2,(12−stars)/2) extra ropes, lowest (deg a² + deg b² + 4 if authored). Skip a net equal to the authored one. Score = 6·ropes − Σ(length/spacing + authored) − Σ(degree−3)²; keep the best. Result is planar, so a solution exists.
5. Scramble: depth d from min(n−1, ceil(√n)) down to 1. Make up to min(2n², max(1, 200000/n²)) random chains of d swaps. Cost = |crossings − 2d| + 2·crowded crossings (within 8 of a post or 10 of another) + total length/(W+H) + random. Test the cheapest (n if d > 4 else 2n).
6. Proof of difficulty: search whether it can be untangled in d−1 swaps. Take the first crossing; only its 4 ends can fix it; lock each end in turn and try swapping it with every unlocked peg, recurse. Budget 200,000 nodes; over budget counts as "too easy" (rejected). Accept the first board that cannot be solved in d−1.
Hints: try every (peg, star) move; take one that solves, else one that never reduces pegs at home and strictly reduces (crossings + empty stars) when pegs at home do not rise; tie: previous hint, then more pegs at home. Code = peg·stars + star.
Progress = max(0, 1 − remaining_now/remaining_at_start). Boards cached by layout id; "no board" is cached too and hides the game.

### 8. Shards (route drawing)
Rounds: seeded star order minus found. Normally 2 stars per round (start = star with most neighbours closer than 4 px, end = same but not near start). With 3 left, a 3-star round through the most central one. With 5 left, choose the pair that keeps both this and the next grid most even. With 1 left, pair it with the farthest found star (Manhattan). Round id = last star; hint id = first.
Grid per round, seed = game seed + round id: lines run through the chosen stars' columns and rows (every assignment where each star is on a column or a row), filled to a spacing of 4, 5 or 3 px, inset 2. Try layouts from most even. Nodes = crossings, border points, stars. Shuffle neighbour lists. Depth-first search for a path start→end, length ≥ 7 nodes, budget max(10, shortest+4), pruned by BFS distance. Pick 2 turning nodes as "bends": ≥ 4 px from the border, not within 4 of a star or of each other. For 3-star rounds the third star must reach both ends through unused nodes. Cache by (star nodes, seed).
Player sees 8×8 crops around each bend with the corner shape, finds them on the card, and drags a thread.
Server check: path length 2..nodes; ends are stars; each step is an edge; no node twice; all round stars visited; each bend passed with exactly its two neighbours. Any route that satisfies this wins, not only the generated one.

### 9. Fair grade reroll
target = uniform 0..10, redraw while equal to current. Roll each stat 0..10. While mean is off by more than 0.01: push the lowest up (or highest down). Round to ints.

### 10. Synergy kits
For each partner item: find stacks in its allowed containers that meet level, rank, quality, progress and ability conditions, with no ability disabled. Sort by progress descending. kits = smallest group size. Kit i takes the i-th of each group. Kit progress = mean condition progress.

### 11. Diminishing stacking
Sort copies best first. Weight for position p (from 0) = 2^(−p). contribution = lerp(weight, neutral, value). Combine by rule. When rounding, round the running sum and give each row the difference, so rows add to the total.

## Faults not to copy

| # | Fault (in-game symptom) | Detail | Where (file:line) | Lesson |
|---|---|---|---|---|
| LA203 | A modified client can spawn damaging fire sparks anywhere, as any player | position, motion, damage, ignite, owner UUID and flawless all taken from the packet; unchecked casts and UUID parse can throw | network/packets/item/roller_skate/C2SCreateSpark.java:54-80 | Server computes all combat values |
| LA204 | A crafted packet can exhaust server memory | manual string codec allocates the client's int length | network/packets/targeting/C2SChangeAbilityTargetingOption.java:131-136 | Use bounded STRING_UTF8 |
| LA205 | Any mode string can be stored on an item | no check that mode exists or ability is unlocked; null not checked | network/packets/description/ability/C2SChangeAbilityMode.java:59-66 | Validate against template |
| LA206 | Unknown ability name throws on the server | getTemplate on null | network/packets/description/ability/C2SChangeAbilityEnabled.java:57-59 | Null-check client ids |
| LA207 | Client chooses the activation stage, so charge timing is client-driven [inf] | no container or spectator check in handler itself | network/packets/abilities/C2SActivateAbility.java:37+ | Server tracks charge |
| LA208 | Unbounded int list in puzzle input | no max size | network/packets/research/PacketResearchAction.java:35 | Cap list codecs |
| LA209 | Server packet handlers depend on a class in the client package; common handlers touch `Minecraft` | dedicated-server class-load risk [inf] | client/.../DescriptionUtils.java:244-320; network handlers; description_categories/*.java | Keep validators in common code |
| LA210 | Commands error out on a wrong ability name | null ability data used | commands/RelicsCommand.java:336, :377, :455 | Fail with a message |
| LA211 | Minimize does not fully reset an item | partial component reset | commands/RelicsCommand.java:60-89 | Reset by removing the component |
| LA212 | Command suggestion code is client-only annotated inside a common class | parse does no checking | commands/arguments/AbilityArgument.java:30-60 | Split client suggestion, validate on server |
| LA213 | Reading data writes data, on both sides, with unseeded randomness | stat roll created on first read with `new Random()`; client and server can disagree [inf] | api/relics/data/AbilityStatData.java:50-72; AbilityData.java:63-89 | Roll once on the server, pure getters |
| LA214 | Carried relics rewrite their component every second | sync traffic and re-equip risk [inf] | mixin/ItemMixin.java:33-41 | Batch counters |
| LA215 | XP curve is recomputed by looping; level-from-XP is quadratic | every bar draw | api/relics/data/LevelingData.java:215-246 | Precompute table |
| LA216 | Stat reads may run a 160-evaluation solver and new wrapper maps | hot path cost [inf] | api/scaling_models/ScalingModel.java:19-60; api/relics/data/AbilitiesData.java:47-48 | Cache derived values |
| LA217 | Negative values are clamped to about zero | default threshold minimum is Double.MIN_VALUE (positive) | api/relics/abilities/stats/AbilityStatTemplate.java:65 | Use −MAX_VALUE |
| LA218 | A missing required field drops the whole relic data | required codec fields | api/relics/RelicComponent.java:21-27 | Optional with default |
| LA219 | Targeting returns "no selector" when a template has two | toggles ignored [inf] | api/relics/abilities/targeting/AbilityTargetingTemplate.java | Handle both |
| LA220 | Curve ids from config are not validated | unknown id → null → crash [inf] | config/data/StatConfigData.java; AbilityStatData.java:166-180 | Validate and fall back |
| LA221 | Loading a config mutates the default template | reload cannot restore defaults | config/data/LootConfigData.java:20-25 | Copy before edit |
| LA222 | Rank requirement and rank modifiers are not in the config | cannot be tuned by packs | config/data/AbilityConfigData.java:18-24 | Export all fields |
| LA223 | Loot position is wrong at negative coordinates | (int) cast instead of floor | level/RelicLootModifier.java:59 | BlockPos.containing |
| LA224 | Loot index built once per JVM | stale after switching worlds [inf] | level/RelicLootModifier.java:136-147 | Clear on server stop |
| LA225 | Shake and colour-split lose their id over the network, so they cannot be replaced or stopped | codec drops uuid; client makes a new one, changing frequencies too | dev/shake/Shake.java:299-347; dev/chromatic_aberration/ChromaticAberration.java:140-183 | Encode every identity field |
| LA226 | Effect jumps to world origin when its entity unloads | anchor returns zero | dev/anchor/EntityAnchor.java:18 | End the effect |
| LA227 | Effect maps are static, truncate positions and are not cleared on logout [inf] | HashMap, (int) chunk math | dev/shake/ShakeManager.java:18-30 | Clear on disconnect |
| LA228 | Four separate collision-shape injects run on every collision query | hot path | mixin/BlockStateMixin.java:24-102 | One injector with early exit |
| LA229 | Large stomp sends hundreds to about 2,000 entities and packets [inf] | radius 25, one entity per column | mixin/BlockMixin.java | Client-side particles from one packet |
| LA230 | Unlock badge checks every ability every frame | per item icon | mixin/GuiGraphicsMixin.java:59-112 | Cache per tick |
| LA231 | Compat mixins have no plugin gating; they rely on Mixin skipping absent targets [inf] | listed in a `required: true` config | src/main/resources/relics.mixins.json | Use a mixin config plugin |
| LA232 | Client scheduler may be cleared from the server thread in singleplayer [inf]; neither queue is thread safe | level unload event | utils/ClientScheduler.java:42-46; ServerScheduler.java:15-41 | Check side |
| LA233 | Entity ray test searches a box sized by distance squared | wasted entity queries | utils/EntityUtils.java:108-109 | Expand by distance |
| LA234 | Sprite drawer is one shared mutable object and asks the GPU for texture size | not re-entrant; GL query per draw when size omitted | utils/data/GUIRenderer.java:30-99, :180-184 | New instance, pass sizes |
| LA235 | Encyclopedia and container registries are static mutable maps | order depends on load | api/relics/description/DescriptionSubcategories.java:21-30 | Use real registries |

## Ten strongest ideas
1. Server-authoritative, seeded mini-games with compact int-list saves and per-game progress (LA118).
2. Ring untangle generator with a bounded proof that the board needs d swaps (LA114).
3. Layout-hash migration that resets only unfinished research (LA105).
4. Species-style template plus event-keyed LRU cache; the stack holds only state (LA24).
5. Designer gives start and target; named curves solve the growth factor (LA63).
6. Diminishing 1, ½, ¼ stacking with group rules and matching tooltip rows (LA79).
7. Per-player, per-ability targeting groups with owner-aware safety and pluggable teams (LA88).
8. Positional, directional, fading screen shake anchored to an entity (LA152).
9. Research knowledge on the player, with other players sent results only (LA122).
10. Fair grade-first reroll so specimen grade is uniform while genes vary (LA40).

