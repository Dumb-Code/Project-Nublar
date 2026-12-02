# Clean Java practice for a modern multiloader Minecraft mod, and an audit of docs/java-best-practices.md

Research date 2026-12-01. About 30 public pages fetched; 26.x material is mostly the NeoForge 26.1 docs and primer plus Fabric docs. Confidence tags: HIGH = primary official doc read in full for that claim; MEDIUM = primary source, partly read, or an inference from one source; LOW = listing page, search snippet or one weak source; UNVERIFIED = could not fetch or confirm. The project code was not read (research only); the audit judges the checklist text.

## 1. Official guidance: what NeoForge and Fabric tell mod authors (and what changed 1.21 to 26.x)

### Takeaway
26.1 is a real break: Mojang removed obfuscation, the JDK floor is 25, and registries, data components, loot and recipe serializers changed shape. Official docs now stress sided class isolation, DeferredRegister, StreamCodec payloads with split client/server handlers, attachments with explicit dirty/sync rules, and tags in `c:`.

### Cited Findings
- 26.1 (NeoForge): vanilla is deobfuscated, official Mojang names are used; JDK 21 to 25; vanilla uses Java 25 features such as statements before `super()` (JEP 447). HIGH — [NeoForge 26.1 primer](https://docs.neoforged.net/primer/docs/26.1/)
- 26.1 (Fabric): first unobfuscated version; "Yarn is no longer officially supported"; Loom 1.15 and Gradle 9.4.0; plugin `net.fabricmc.fabric-loom`; `modImplementation`/`modCompileOnly` become `implementation`/`compileOnly`; `remapJar` becomes `jar`; IntelliJ 2025.3+ needed for mixins. HIGH — [Fabric 26.1 post](https://fabricmc.net/2026/03/14/261.html)
- Fabric API 26.1 renames and removals: `ItemGroupEvents` became `CreativeModeTabEvents`; `HudRenderCallback` removed for `HudElementRegistry`; `ColorProviderRegistry` replaced by `BlockColorRegistry`; `fabric-convention-tags-v1` and `fabric-loot-api-v2` removed; the `fabric` mod id is gone, depend on `fabric-api`. HIGH — [Fabric 26.1 post](https://fabricmc.net/2026/03/14/261.html)
- 26.1 registries (NeoForge): loot entries/functions/conditions register their `MapCodec` directly (`*Type` classes removed, `getType` became `codec`); `RecipeSerializer` is a record of `MapCodec` + `StreamCodec`; villager trades are a datagen registry; `Level#random` is protected, use `getRandom()`. HIGH — [26.1 primer](https://docs.neoforged.net/primer/docs/26.1/)
- 26.1 data components: components attach through `DataComponentInitializers` during reload; `Item.Properties#delayedComponent`; new `ItemStackTemplate` immutable type and `ItemInstance` interface. HIGH — [26.1 primer](https://docs.neoforged.net/primer/docs/26.1/). Primer text was read only to char 100000 of 323293; entity/AI, render-state and AT sections were NOT read (gap).
- GameTest env changed in 26.1: `TimeOfDay` replaced by `ClockTime`; new `Timelines` environment. HIGH — [26.1 primer](https://docs.neoforged.net/primer/docs/26.1/)
- Sides: use `Level#isClientSide()` as the default logical-side check; avoid static fields accessed from both logical sides ("silent" bugs); client-only classes are absent on a dedicated server and give `NoClassDefFoundError`; `@Mod(dist=...)` isolates client entry classes; test on a dedicated server. In modern versions the physical server is a subset of the client. HIGH — [NeoForge sides (26.1)](https://docs.neoforged.net/docs/concepts/sides/); older Forge docs say the same of block/BE classes calling `Minecraft.getInstance()` — [Forge sides 1.21.x](https://docs.minecraftforge.net/en/1.21.x/concepts/sides/)
- Registries: use `DeferredRegister`/`DeferredHolder` (holder is a `Supplier`); do not query registries during registration; datapack registries load at world load, need a `Codec` and optionally a network codec (null = not synced); `RegistrySetBuilder` for datagen. HIGH — [NeoForge registries (26.1)](https://docs.neoforged.net/docs/concepts/registries/)
- Networking: payload is a `record` implementing `CustomPacketPayload` with a `StreamCodec` and `Type`; handlers run on the main thread by default; `executesOn(NETWORK)` opts out; exceptions inside `enqueueWork` are silently dropped unless you attach `exceptionally`; client-bound handlers register through `RegisterClientPayloadHandlersEvent` (fired only on the physical client); size caps 1 MiB to client, under 32 KiB to server. HIGH — [NeoForge payloads](https://docs.neoforged.net/docs/networking/payload/)
- Attachments: no serializer means not persisted; mutating the returned object needs `setChanged`/`setUnsaved(true)`; entity data is not copied on death unless `copyOnDeath`; `StreamCodec` sync resends the whole attachment each time; item data should use data components, level-wide data `SavedData`. HIGH — [Attachments](https://docs.neoforged.net/docs/datastorage/attachments/)
- `SavedData` needs `setDirty()`; shared data goes in the overworld. HIGH for 1.21.1 only (page is the 1.21 version; no codec/data-fixer content) — [SavedData 1.21.1](https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata/)
- Tags: new tags go in `c:` when other mods would want them (plural names, folder + overall tag); otherwise the mod's namespace; check vanilla then `Tags.*` first; tags merge additively; generate with `TagsProvider`s. HIGH — [NeoForge tags](https://docs.neoforged.net/docs/resources/server/tags/)
- Class tweakers (Fabric): successor name of access wideners, not tied to a MC version, need Loader 0.18.0 and Loom 1.12; `.classtweaker` file, `transitive-` prefix, `validateAccessWidener` task; only vanilla classes. HIGH — [Fabric class tweakers](https://docs.fabricmc.net/develop/class-tweakers/). No NeoForge AT page read (gap).
- Fabric docs now show a "Porting to 26.2" guide and a 26.3 page selector, so the target moves fast. MEDIUM — [Fabric develop index](https://docs.fabricmc.net/develop/)

### Inferences
- The checklist's "ResourceLocation-free" `Identifier` use matches 26.x names, so it already targets 26.x. A rule set that says "for 26.1+ only" and pins an "if 1.21.x do this instead" column would stop agents mixing the two eras.
- "Update the loader docs to 26.2" is a likely near-term task (Fabric docs already carry 26.2/26.3); items marked 26.1 should be re-checked at each port.

### Gaps
- NeoForge primer sections on rendering/render state, mob AI and AT format (chars 100000+) were not read.
- No official source found for exact Mojang nullability annotation used in 26.x; the checklist says `@Nullable` without a package.
- No NeoForge docs page on data fixing/versioning was found; Fabric codec page URL returned 404.

## 2. Multiloader architecture, mixins and side safety

### Takeaway
Two approaches exist: Architectury (adds a runtime API dependency, `@ExpectPlatform`) or a plain common+fabric+neoforge Gradle template (MultiLoader-Template) with ServiceLoader-style abstraction; the plain template fits the project's no-new-dependency rule. Mixin etiquette from Lithium and RimWorld's Harmony community is the same: patch only when no API exists, keep patches small and switchable.

### Cited Findings
- Architectury docs describe `common`, `fabric`, `neoforge` modules with the Architectury API dependency and `@ExpectPlatform`; MultiLoader-Template keeps most code in `common` and is lighter. MEDIUM (search-snippet level) — [Architectury project structure](https://docs.architectury.dev/api/getting-started/project-structure), [MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template). Neither page was read in full; ServiceLoader/mixin handling inside the templates NOT confirmed.
- Lithium contribution rules: mixins self-contained, grouped into patch sets, every new patch gets a config switch; code copied from vanilla is marked `[VanillaCopy]` for update checks; performance changes need a test case or benchmark (a profiler graph or counter is accepted); 4 spaces, lines under 120, always braces, `this.` qualification, `@Override`. HIGH — [Lithium CONTRIBUTING](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md)
- RimWorld Harmony etiquette: weigh subclass/comp alternatives before patching; postfix is the most compatible, prefix that skips the original conflicts; transpilers last; keep patches narrow; do not ship the Harmony DLL. MEDIUM (one wiki, other-game analogy) — [RimWorld Harmony wiki](https://rimworldwiki.com/wiki/Modding_Tutorials/Harmony)
- On 26.1 locals have real names and no obfuscation, which makes mixin local capture easier but not safer across versions. MEDIUM — [Fabric bytecode page](https://docs.fabricmc.net/develop/mixins/bytecode) (page is about bytecode only; the `@Unique`/naming guidance I wanted was NOT on it).
- Dedicated-server classloading: isolate client code in its own class, check `Dist` first, or use a separate `@Mod(dist=CLIENT)` class; clientbound payload handlers register only on the client event. HIGH — [NeoForge sides](https://docs.neoforged.net/docs/concepts/sides/), [payloads](https://docs.neoforged.net/docs/networking/payload/)
- ArchUnit rules run in plain JUnit (`archunit-junit5`), use `noClasses().that().resideInAPackage("..common..").should().dependOnClassesThat()...`; low setup. HIGH for the tool, MEDIUM for fitness to a mod (no mod example read) — [ArchUnit guide](https://www.archunit.org/userguide/html/000_Index.html)

### Inferences
- An ArchUnit rule "common must not depend on `net.minecraft.client..` or loader packages" turns the checklist's prose rule ("common code never references loader or client-only classes") into a test. Caveat: Minecraft's own common classes may reference client classes through `@OnlyIn`-style stubs, so the rule needs scoping to the mod's packages.
- Mixin counts: no source gave a numeric threshold; I cannot cite "overuse of mixins" as measured, only the Lithium/Harmony conventions.

### Gaps
- Fabric mixin hygiene page (`@Unique`, `mod$` prefixes, refmap behaviour on unobfuscated 26.x) not found; MixinExtras use not sourced.
- Service-loader pattern in real multiloader templates not verified.

## 3. Performance practice for entity-heavy mods

### Takeaway
Public sources agree on a short list: no per-tick scans or allocations that can be cached, throttle expensive AI/path work, measure with a profiler. Primary-source depth is thin (mostly mod listings); most evidence is "optimisation mods fix this".

### Cited Findings
- Optimisation mods target: per-tick hazard scanning during path following (Mobtimizations), per-call allocation in a pure function fixed by caching (Collections Of Optimizations), throttled mob AI (AEP), distant-entity freezing (Does It Tick). LOW to MEDIUM (listing pages, no benchmarks) — search snippets cited via [Mobtimizations](https://www.curseforge.com/minecraft/mc-mods/mobtimizations), [Collections Of Optimizations](https://www.curseforge.com/minecraft/mc-mods/collections-of-optimizations), [AEP](https://modrinth.com/mod/aep)
- All Roads Lead to Rome (NeoForge 1.21.1) caps new path computations per tick (configurable, 3 or 4) and hooks `Brain.tick`/`PathNavigation.createPath`; Lithium includes sensor-level fixes (goat item sensor) and aims to preserve behaviour. LOW — [All Roads Lead to Rome](https://www.curseforge.com/minecraft/mc-mods/all-roads-lead-to-rome), [Lithium](https://www.curseforge.com/minecraft/mc-mods/lithium)
- A Paper patch fixed `Chunk.getEntities` copying lists to arrays and casting every element, costly when called often. LOW (patch mirror, old version) — [Paper patch 0380](https://ayakael.net/mirrors/papermc/src/commit/40881ad67394b20e107554c39902a0891d36b1a8/Spigot-Server-Patches/0380-Performance-improvement-for-Chunk.getEntities.patch)
- MCreator wiki: tick code matters most; setting a synced value every tick can send packets to every client; store nearest-entity query results. LOW — [MCreator high-performance wiki](https://mcreator.net/wiki/how-make-high-performance-minecraft-mods)
- Attachments resend the full value on every sync with the `StreamCodec` overload; so a per-tick `setData` on a synced attachment is a bandwidth bug. HIGH — [Attachments](https://docs.neoforged.net/docs/datastorage/attachments/)
- Lithium itself accepts profiler evidence or a counter as proof of gain. HIGH — [Lithium CONTRIBUTING](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md)

### Inferences
- Throttling mods work on vanilla Brains; if Nublar runs its own SmartBrainLib sensors at its own rates, third-party throttlers will not see them. Nublar should expose its scan intervals as config or data.
- The existing project survey already holds the per-area lessons, so this section adds only the "synced attachment per tick" and "path-start cap" items.

### Gaps
- Nothing found from ModernFix or Lithium developers stating "what mods do wrong" as a write-up; the ModernFix search returned only listings. Spark docs (profiler how-to) URL 404.
- GeckoLib 5 render-state and performance guidance not fetched (wiki URL 404). The `geckolib` skill in the harness covers it but was not used as a cited source.
- SmartBrainLib wiki sensor/behaviour pages not fetched (only the home page); the checklist's SBL rules are neither confirmed nor contradicted here.

## 4. Data-driven design, codecs, save safety and compat

### Takeaway
Registries and datapack registries carry a codec and optional network codec; tags in `c:` are the cross-mod contract; attachments/SavedData need explicit dirty and sync handling. Data-fixer/versioning guidance is missing from the official pages I could read.

### Cited Findings
- Datapack registries need a `Codec`, load at world load, and sync only if a network codec is given. HIGH — [Registries](https://docs.neoforged.net/docs/concepts/registries/)
- Tag conventions (see section 1). HIGH — [NeoForge tags](https://docs.neoforged.net/docs/resources/server/tags/)
- Factorio: per-save migrations run once and are recorded; `on_load` may only rebuild non-saved state; data stage runs three rounds so mods adjust others' prototypes without load-order hacks; unknown properties are ignored or defaulted. HIGH — [Factorio data lifecycle](https://lua-api.factorio.com/latest/auxiliary/data-lifecycle.html)
- Attachments and SavedData dirty rules (section 1). HIGH.

### Inferences
- What should be JSON, not code: species stats, loot, recipes, tags, structure and worldgen are all datapack-capable in 26.1 (loot types, recipe serializers, trades are codec/registry driven). Evidence that "species stats as a datapack registry" is the community norm was NOT found; it is an inference from the registry docs. Cost: a datapack registry with a network codec needs sync and reload-safety work.
- Codec validation: no source fetched on `DataResult` messages. UNVERIFIED beyond the checklist's own "DataResult" mention.

### Gaps
- No source on data fixers, `DataFixerUpper` use by mods, or NBT versioning conventions. The Fabric codecs page 404.
- Migration etiquette for worlds (renaming ids, keeping old ids with remap) not found.

## 5. Testing and CI

### Takeaway
Both loaders have a working GameTest path in 26.x (NeoForge: data-driven `test_instance` JSON or `RegisterGameTestsEvent`, `runGameTestServer`; Fabric: server game tests in `build`, client game tests via `runClientGameTest`), and JUnit works on Fabric through `fabric-loader-junit` with Bootstrap.

### Cited Findings
- NeoForge GameTest: test instances in `data/<ns>/test_instance/*.json` or via `RegisterGameTestsEvent`; environments in `test_environment`; templates are `.nbt` structures; `gradlew runGameTestServer` exit code equals failed required tests; `client` and `gameTestServer` run configs enable it. HIGH — [NeoForge GameTest](https://docs.neoforged.net/docs/misc/gametest/)
- Fabric: `fabricApi { configureTests {...} }` creates a `gametest` source set; server tests run in `build`; client tests run with `runClientGameTest`; CI suggests `runProductionClientGameTest` with `useXVFB`; network synchronizer may fail on GitHub Actions (JVM flag workaround). HIGH — [Fabric automated testing](https://docs.fabricmc.net/develop/automatic-testing)
- JUnit on Fabric: `fabric-loader-junit`, `useJUnitPlatform()`, `SharedConstants.tryDetectVersion()` + `Bootstrap.bootStrap()` in `@BeforeAll` when touching registry classes; upload `build/reports` on CI failure. HIGH — [Fabric automated testing](https://docs.fabricmc.net/develop/automatic-testing)

### Inferences
- The checklist says JUnit for "logic that runs without the game"; Bootstrap-needing tests (ItemStack, codecs of registry objects) are in a grey zone the checklist does not name. A one-line rule: "Tests that need `Bootstrap` go in a shared base class and stay few."

### Gaps
- No source on NeoForge's JUnit setup or unit-test conventions; no CI examples from well-run mods read.

## 6. Modern Java style, static tooling and noise

### Takeaway
Records, sealed types and switch exhaustiveness are supported by the JDK; JSpecify `@NullMarked` plus NullAway is the lowest-friction nullness gate; Error Prone needs JDK 21+ and Spotless can ratchet so adoption does not reformat the repo.

### Cited Findings
- JSpecify: `@NullMarked` on package/module makes unannotated types non-null; `@Nullable` marks exceptions; packages are not hierarchical; adopt incrementally with `@NullUnmarked`. HIGH — [JSpecify user guide](https://jspecify.dev/docs/user-guide/)
- NullAway: Error Prone plugin, Error Prone 2.36.0+, requires `AnnotatedPackages` or `OnlyNullMarked`, overhead usually under 10%, JSpecify mode "under development". MEDIUM — [NullAway](https://github.com/uber/NullAway)
- Error Prone must run on JDK 21+ (JDK 17 only up to 2.42.0); Gradle plugin is external (tbroyer). HIGH — [Error Prone install](https://errorprone.info/docs/installation)
- Spotless: `googleJavaFormat()`, `palantirJavaFormat()` or `eclipse()`; `importOrder()`, `removeUnusedImports()`; `ratchetFrom 'origin/main'` formats only changed files. HIGH — [Spotless Gradle](https://github.com/diffplug/spotless/tree/main/plugin-gradle)
- Vanilla itself uses JEP 447 on Java 25 (see section 1). HIGH.
- Lithium code style: 4 spaces, 120 cols, braces always, `@Override`, `this.` — matching the checklist on indent and braces, but not on 100 cols. HIGH — [Lithium CONTRIBUTING](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md)
- JEP 409 (sealed classes): fetch returned 403, so no verified citation. UNVERIFIED by fetch — [JEP 409](https://openjdk.org/jeps/409). I know it states sealed types support exhaustive pattern matching; treat as MEDIUM from background knowledge.

### Inferences
- The checklist's heavy Javadoc rule (every public non-override method, `<p>`, `@implSpec`, `package-info`) is the "enterprise Java" habit most likely to read as noise to mod devs; Lithium asks to "document non-trivial code" only (from the CONTRIBUTING summary). This is the one rule I would soften.
- Spotless, NullAway, ArchUnit, Error Prone ranked by value for setup: (1) Spotless with `ratchetFrom` (one Gradle block), (2) ArchUnit side rules (one test class), (3) JSpecify `@NullMarked` per package + NullAway (annotations needed), (4) Error Prone (JDK 21+ flags, wider compile cost). Checkstyle was not researched.

### Gaps
- No written "enterprise noise" criticism specific to mods was found; the claim rests on Lithium's lighter doc rules.
- Modrinth/CurseForge reviewer criticism write-ups: none found (searches returned only docs). Exemplar mods (Create, Farmer's Delight, AE2, Mekanism, Botania, Sodium, Alex's Caves) were not examined this session beyond Lithium; structural conventions shared by them are UNVERIFIED.

## 7. Outside Minecraft (lead's scope addition): what transfers and what does not

### Takeaway
Three outside sources add real value: Game Programming Patterns (measure first; data locality only on hot loops), Factorio's data lifecycle (migrations and load-restriction discipline), and RimWorld Harmony etiquette (patch last, postfix first). Sources for ECS/Unity DOTS, Skyrim, Vintage Story, and Effective Java/JEP text were not fetched.

### Cited Findings
- Game Programming Patterns, Data Locality: flat contiguous arrays and hot/cold field splitting beat pointer chasing in hot loops, but apply only after profiling shows cache misses; costs abstraction and virtual dispatch. HIGH — [Data Locality](https://gameprogrammingpatterns.com/data-locality.html)
  - Maps to a mod: matches the checklist's "measure before and after" and "do not pool small objects". Does NOT transfer: Minecraft entities are heap objects owned by vanilla; a mod cannot restructure them into arrays. A mod can only reduce how often it touches them and cache per-species lookups.
- Factorio lifecycle (section 4). HIGH — [Factorio data lifecycle](https://lua-api.factorio.com/latest/auxiliary/data-lifecycle.html)
  - Maps: migrations run once per save and are recorded (the model for a Nublar data-version field and fixer); `on_load` restrictions mirror "do not mutate world state in registration/load events". Does NOT transfer: Factorio is deterministic lockstep multiplayer, so its rules are stricter; Minecraft servers are authoritative and syncs by packets.
- RimWorld Harmony (section 2). MEDIUM — [RimWorld wiki](https://rimworldwiki.com/wiki/Modding_Tutorials/Harmony)
  - Maps: Minecraft mixins are the same trade; prefer events, `@Inject` at HEAD/TAIL over `@Redirect`/`@Overwrite` (the latter is my inference, not in the page). Does NOT transfer: Minecraft has two loaders with different mixin tooling.
- Effective Java (EJ), Google Java Style: already encoded in the checklist; not re-fetched.

### Inferences
- ECS lesson "do systems on data, not objects" is out of reach in vanilla Minecraft; only transfers to mod-owned data (park state, herd state) if kept in flat structures. Not sourced here.

### Gaps
- No Skyrim, Vintage Story, Unity DOTS/Bevy ECS sources were fetched (tool budget). Treat any claims about those as absent.

## 8. Audit of docs/java-best-practices.md against the findings

### Takeaway
The checklist is strong on general Java and brains, and has no confirmed wrong rule. It is weak or silent on Minecraft platform rules (sides, payload thread/size, attachments, registries, tags, datagen, mixins, class tweakers, testing, tooling) and carries some enterprise-Java ceremony.

### Cited Findings
Verdicts: C = CONFIRMED, X = CONTRADICTED/OUTDATED/over-strict, M = MISSING.

| # | Checklist rule | Verdict | Evidence and confidence |
|---|---|---|---|
| 1 | No reflection; use ServiceLoader, AW/AT, or mixin accessor | C (partly) | Docs push interfaces/registries/class tweakers; no source forbids reflection outright. MEDIUM |
| 2 | Never hold Level/Entity in static; evict on chunk unload | C | [NeoForge sides](https://docs.neoforged.net/docs/concepts/sides/) on static fields across logical sides. HIGH |
| 3 | Packet handler changes state only on game thread, check the thread | C, add detail | Default is main thread; `executesOn(NETWORK)` and `enqueueWork` exceptions silently dropped ([payloads](https://docs.neoforged.net/docs/networking/payload/)). HIGH |
| 4 | Bound every length read from a packet | C, add numbers | 1 MiB clientbound, 32 KiB serverbound. HIGH |
| 5 | Codec/StreamCodec, no Serializable | C | Registries, payload, attachments docs. HIGH |
| 6 | Constructor must not call overridable methods; Entity ctor calls `defineSynchedData` | C | General EJ; JEP 447 allows pre-`super()` statements in 26.1 vanilla, so a mod may compute before `super()` but still cannot touch `this`. MEDIUM |
| 7 | "Optional record components via `optionalFieldOf` allowed" | C | Standard codec idiom (checklist's own claim; no source needed). LOW as a citation |
| 8 | No streams/boxing/Optional in tick paths without measurement | C | Per-tick scans/allocation are what optimisation mods fix. MEDIUM (listings) |
| 9 | Javadoc required on every public non-override method, `<p>`, `@implSpec`, `package-info` | X (over-strict) | Lithium requires doc of "non-trivial" code only; Google style allows skipping trivial. This is the biggest "enterprise noise" risk. MEDIUM |
| 10 | 100-column lines | neutral | Lithium uses 120; Google 100; no mod standard. LOW |
| 11 | `Constants.LOG` with `{}` placeholders | C | Matches SLF4J usage in loader docs (not separately fetched). LOW |
| 12 | Brain rules (shouldKeepRunning, cooldowns, hysteresis) | not verifiable | SmartBrainLib wiki sub-pages not read; source was an unrelated skill file. UNVERIFIED |
| 13 | Singletons as enum | C but rarely needed | Registries replace singletons for game objects. MEDIUM |
| 14 | "Common code never references loader or client-only classes" | C, but unenforced | NeoForge sides doc; add ArchUnit test. HIGH for the rule, MEDIUM for the tool fit |
| 15 | Records for data carriers, sealed interfaces for kinds | C | JEP 409 not fetchable; MEDIUM from background |
| 16 | `Identifier` naming | C for 26.x | Matches 26.1 docs (`Identifier.fromNamespaceAndPath`). HIGH. Wrong for 1.21.x (`ResourceLocation`) — state the version |
| 17 | Access widener/transformer | X (naming) | Fabric calls them class tweakers (Loader 0.18, Loom 1.12). HIGH |
| 18 | `@Nullable` without naming package | M | JSpecify `@NullMarked` + NullAway is the gate that makes it checkable. MEDIUM; Mojang's own annotation UNVERIFIED |
| 19 | Tests: JUnit for non-game logic | C, M detail | Bootstrap needs, GameTest on both loaders, `runGameTestServer`, `runClientGameTest`. HIGH |

Missing rules to add (all with sources above):
- M1 Side isolation: client entry class with `@Mod(dist=CLIENT)` or a `Dist` check; clientbound handlers only via `RegisterClientPayloadHandlersEvent`; test on a dedicated server. HIGH — [sides](https://docs.neoforged.net/docs/concepts/sides/)
- M2 Register through `DeferredRegister` only; never query a registry during registration. HIGH — [registries](https://docs.neoforged.net/docs/concepts/registries/)
- M3 Attach data right: item data in data components, level data in `SavedData`, entity data in attachments with serializer; call `setChanged` after mutating; do not per-tick `setData` on a synced attachment. HIGH — [attachments](https://docs.neoforged.net/docs/datastorage/attachments/)
- M4 Tags: new cross-mod tags go in `c:` (plural, folder plus overall tag); generate with `TagsProvider`. HIGH — [tags](https://docs.neoforged.net/docs/resources/server/tags/)
- M5 Mixin hygiene: use only when no event/API exists; self-contained; one config switch per patch; mark vanilla copies `[VanillaCopy]`; prefer non-cancelling injections. HIGH for Lithium rules, MEDIUM for the rest — [Lithium](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md), [Harmony](https://rimworldwiki.com/wiki/Modding_Tutorials/Harmony)
- M6 Datagen for tags, loot, recipes, models, registries (the docs present a provider per registry). HIGH — [tags datagen](https://docs.neoforged.net/docs/resources/server/tags/), [registries](https://docs.neoforged.net/docs/concepts/registries/)
- M7 World-save migration: a version field on mod-owned save data plus a one-shot migration, per the Factorio model. MEDIUM — [Factorio](https://lua-api.factorio.com/latest/auxiliary/data-lifecycle.html); official NeoForge data-fixer guidance NOT found
- M8 Tooling: Spotless with `ratchetFrom`, ArchUnit side tests, JSpecify `@NullMarked` + NullAway. HIGH/MEDIUM as in section 6
- M9 Per-species scan and path-start caps exposed as data/config. LOW to MEDIUM (inference from throttling mods)
- M10 State the era: every rule that depends on version names it (Java 25 and Mojang names from 26.1; Loom plugin id; `implementation` not `modImplementation`). HIGH — [Fabric 26.1](https://fabricmc.net/2026/03/14/261.html)

### Inferences
- The premise "code that experienced mod devs judge clean" is best served by fewer ceremony rules (Javadoc, `package-info`, `@implSpec`) and more platform rules (M1 to M8). That contradicts the checklist's weighting, not its correctness.
- A short "platform rules" section (about 15 lines) added to the checklist, plus Spotless and one ArchUnit test, would give most of the value for the least setup.

### Gaps
- Not verified: whether the project's actual code already breaks M1 to M8 (research only; the code was not audited).
- Exemplar-mod structural study, reviewer criticism write-ups, Spark and GeckoLib 5 render guidance, and SmartBrainLib sub-pages remain open and need a follow-up pass.
