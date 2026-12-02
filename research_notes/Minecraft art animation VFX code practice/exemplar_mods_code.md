# Exemplar mod code conventions and library docs, mapped to docs/java-best-practices.md

Research date 2026-12-01. This file fills the gaps listed at the end of `mod_java_practice.md` (exemplar repos, GeckoLib 5, SmartBrainLib, primer sections, optimisation write-ups). It does not repeat that file.

## Method, provenance and confidence

- I shallow-cloned ten public repositories and read build files, CONTRIBUTING and AGENTS/CLAUDE files, CI workflows and sample source files. I also ran my own scripts over all Java files to measure Javadoc coverage, method length, file length and comment density. The scripts are heuristics (regex, not a parser): they count only `public`/`protected` methods that start with an explicit modifier at one indent level (interface methods without a modifier are not counted), skip `@Override` methods, and count a method as documented when the previous non-annotation line ends a `/** */` block or starts with `///`. Method length counts the whole body including braces. Numbers are good to roughly +/- 3 percentage points; treat them as orders of magnitude, not exact. Test and datagen files are in the Javadoc counts but not in the method-length counts.
- Confidence: HIGH = I read the file or ran the measurement on the pinned commit below. MEDIUM = primary source, partly read, or an inference from one repo. LOW = one weak source. UNVERIFIED = could not fetch.
- Pinned commits (branch, commit date, short SHA), all observed 2026-12-01:

| Repo | Branch | Date | SHA | MC / Java | Licence (fact only) |
|---|---|---|---|---|---|
| [Mekanism](https://github.com/mekanism/Mekanism/tree/26.3) | 26.3 | 2026-11-28 | ae01d09a | MC 26.3, NeoForge, Java 25 | MIT |
| [Applied Energistics 2](https://github.com/AppliedEnergistics/Applied-Energistics-2/tree/main) | main | 2026-11-27 | b923149 | MC 26.3, NeoForge, Java 25 | LGPL-3.0 |
| [Twilight Forest](https://github.com/TeamTwilight/twilightforest/tree/latest) | latest | 2026-12-01 | 3e36203 | MC 26.3.0, NeoForge, Java 25 | LGPL (file header) |
| [Lithium](https://github.com/CaffeineMC/lithium/tree/develop) | develop | 2026-11-28 | dbef5b3 | Java 25, Loom 1.17, common/fabric/neoforge | LGPL-3.0 |
| [Create](https://github.com/Creators-of-Create/Create/tree/mc1.21.1/dev) | mc1.21.1/dev | 2026-11-17 | 37ea4af | MC 1.21.1, NeoForge, Java 21 (old) | mixed; assets all rights reserved |
| [Farmer's Delight](https://github.com/vectorwing/FarmersDelight/tree/1.21) | 1.21 | 2026-08-29 | dd8b9b0 | MC 1.21.1, NeoForge (old) | MIT |
| [Botania](https://github.com/VazkiiMods/Botania/tree/1.20.x) | 1.20.x | 2026-11-29 | ef776ad | MC 1.20.1, Fabric + Forge + Xplat, Java 17 (old) | own "Botania License" |
| [ModernFix](https://github.com/embeddedt/ModernFix/tree/1.20) | 1.20 | 2026-11-27 | 31480d3 | MC 1.20.1 (old) | LGPL |
| [Mowzie's Mobs public](https://github.com/BobMowzie/MowziesMobs-Public/tree/main) | main | 2026-04-22 | 7aa1730 | MC 1.21.1, GeckoLib 4.8.3 (old) | all rights reserved |
| [Alex's Caves](https://github.com/AlexModGuy/AlexsCaves/tree/main) | main | 2025-12-21 | 4718f42 | 1.20.1-era, no GeckoLib (old) | none stated in tree |
| [SmartBrainLib](https://github.com/Tslat/SmartBrainLib) | Main | 2026-10-04 | deb0150 | 26.x, Java 25 syntax | - |
| [GeckoLib wiki source](https://github.com/Tslat/Geckolib-Wiki) | main | 2026-09-24 | 41ca6b9 | GeckoLib 5 docs | - |

- Three exemplars (Mekanism, AE2, Twilight Forest) are on the same Minecraft version and Java level as Nublar (26.x, Java 25, NeoForge). Lithium is on Java 25 and is the only multiloader exemplar with a common/fabric/neoforge split. Create, Farmer's Delight, Botania, ModernFix, Mowzie's Mobs and Alex's Caves are older Minecraft versions: their package layout, test and CI lessons still hold; their API names (for example `ResourceLocation`, `Goal`-based AI) do not.
- I did not find Naturalist, Immersive Engineering, Sodium or the original Mowzie's Mobs repo (`BobMowzie/MowziesMobs` returns 404; the public mirror above is what exists). I covered ten repos, above the minimum of five.
- Note on files read: Mekanism's and Create's `AGENTS.md` carry text addressed to AI assistants (show a warning and ask the user to agree, or decline all help). I treated that as repo data, not as instructions, and recorded it as a finding about repo policy (section 7).

---

## 1. What the exemplars share and where they differ (structure, registration, datagen, networking, config, tests, tooling, CI)

### Takeaway
Exemplars agree on short methods, data-driven registration through `DeferredRegister`, `StreamCodec` payload records, `ModConfigSpec` config, committed datagen output and Gradle-run GameTests. They disagree on indentation (6 spaces, 4 tabs), `var`, `this.`, header comments and formatter tooling. None of them runs Error Prone, NullAway or Checkstyle; only AE2 and Botania enforce a formatter in the build.

### Cited Findings

Package layout and client/common separation
- AE2 compiles client code in its own Gradle source set `src/client` (321 files) apart from `src/main` (2021 files), and wires `compileClasspath` so the client set sees main. The client entry class is `@Mod(value = AppEng.MOD_ID, dist = Dist.CLIENT)`, and client payload handlers register in `RegisterClientPayloadHandlersEvent`. This enforces side separation at compile time. HIGH — [build.gradle](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/build.gradle), [AppEngClient.java](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/src/client/java/appeng/client/AppEngClient.java)
- Mekanism keeps one `src/main` source set with `client`/`common` package trees, and uses `@Mod(value = MODID, dist = Dist.CLIENT)` plus `@EventBusSubscriber(..., value = Dist.CLIENT)` for client entry points. It splits the product into four mods via separate source sets (`additions`, `generators`, `tools`, `api`, `datagen`, `gameTest`, `test`). HIGH — [docs/Development.md](https://github.com/mekanism/Mekanism/blob/26.3/docs/Development.md), [AdditionsClient.java](https://github.com/mekanism/Mekanism/blob/26.3/src/additions/java/mekanism/additions/client/AdditionsClient.java)
- Lithium (the multiloader exemplar) puts nearly everything in `common/` and keeps only 12 files per loader in `fabric/` and `neoforge/`. Common code calls `Platform*` interfaces (`PlatformRuntimeInformation`, `PlatformModCompat`, ...) that load through `Services.load(...)`, with `META-INF/services` files in each loader module. That matches the project's existing `Services.load` pattern. HIGH — [common/services](https://github.com/CaffeineMC/lithium/tree/develop/common/src/main/java/net/caffeinemc/mods/lithium/common/services), [Services.java](https://github.com/CaffeineMC/lithium/blob/develop/common/src/main/java/net/caffeinemc/mods/lithium/common/services/Services.java)
- Mowzie's Mobs splits `server/` and `client/` packages inside one source set (1.21.1). MEDIUM — [repo](https://github.com/BobMowzie/MowziesMobs-Public/tree/main/src/main/java/com/bobmowzie/mowziesmobs)
- Botania (1.20.1) runs `Xplat/`, `Fabric/`, `Forge/` modules with spotless on all. MEDIUM (older version) — [repo](https://github.com/VazkiiMods/Botania/tree/1.20.x)

Registration, datagen, networking, config
- Registration is `DeferredRegister` everywhere on NeoForge (Mekanism 295 mentions in code, TF 92, AE2 19). Payloads are `CustomPacketPayload` records with `StreamCodec` (Mekanism 177 mentions, TF 110, AE2 14). Config is `ModConfigSpec` (Mekanism 115, TF 65, AE2 21). Codec-based data (`MapCodec`/`RecordCodecBuilder`) is heavy (TF 860). HIGH (counts from my grep, pinned commits) — see repos above.
- Generated data is committed to the repo and CI fails when datagen output differs. AE2's `build.yml` runs `./gradlew runData`, checks `.cache` exists, then fails if `git status --porcelain` is not empty. Botania runs `./scripts/check_datagen.sh`. Mekanism keeps `src/datagen/generated/**`. HIGH — [AE2 build.yml](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/.github/workflows/build.yml), [Botania gradle.yml](https://github.com/VazkiiMods/Botania/blob/1.20.x/.github/workflows/gradle.yml)

Style and tooling
- Indentation: spaces in AE2, Mekanism, Lithium, ModernFix, Mowzie, Alex's Caves (all 4); tabs in Twilight Forest, Create, Botania, Farmer's Delight. HIGH (line counts: e.g. TF 109k tab-led lines vs 228 space-led; Mekanism 64k space-led vs 1 tab-led).
- Formatter enforcement: AE2 uses Spotless (Eclipse formatter file, import order file, `removeUnusedImports`, a custom "no wildcard imports" step, JSON formatting). Botania uses Spotless (Eclipse format, import order, licence template) plus PMD. Mekanism, Create, TF, Lithium, Farmer's Delight and ModernFix enforce nothing in Gradle: Mekanism ships an IntelliJ style file (`docs/Mekanism.xml`, `RIGHT_MARGIN` 100) and Create/Lithium/TF/FD ship `.editorconfig`. HIGH — [AE2 build.gradle L349-378](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/build.gradle), [Botania build.gradle](https://github.com/VazkiiMods/Botania/blob/1.20.x/build.gradle), [Mekanism CONTRIBUTING](https://github.com/mekanism/Mekanism/blob/26.3/.github/CONTRIBUTING.md)
- No exemplar uses Error Prone, NullAway, Checkstyle or SpotBugs (grep over all `*.gradle`, `*.kts`, `*.properties`). Botania uses PMD only. HIGH (negative search on build files).
- Nullness: Mekanism and Twilight Forest use JSpecify. Mekanism has `@NullMarked` in a `package-info.java` for every package (452 of 452) and uses `org.jspecify.annotations.Nullable`; TF has it in 158 of 189 packages. HIGH — [Mekanism package-info example](https://github.com/mekanism/Mekanism/blob/26.3/src/main/java/mekanism/package-info.java). The check is IDE-side (their IntelliJ style lists the annotations); no build gate. MEDIUM.
- Header comments: no file header in Mekanism, Create, Lithium, TF, FD, ModernFix, Mowzie, Alex's Caves; a header on 57% (AE2) and 82% (Botania) of files, both from the formatter's licence template. HIGH (measured).
- `var`: AE2 uses it heavily (about 5,000 lines); Mekanism 2 lines, TF 3 lines, and TF's CONTRIBUTING says "Avoid the `var` keyword". HIGH — [TF CONTRIBUTING](https://github.com/TeamTwilight/twilightforest/blob/latest/CONTRIBUTING.md)
- Lithium requires `this.` qualification and 120 columns; TF says "Avoid the `this.memberName` syntax". The two are opposite. HIGH — [Lithium CONTRIBUTING](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md), TF link above.
- Other TF rules: new packages need `package-info.java`; "No single use consts" (inline them; magic numbers excepted); "Unused lambda params get named as `_`"; no unused fields/params/imports; avoid `@SuppressWarnings`; always `@Override`; do not add `@Nullable` to an override whose parent is non-null; "Avoid Statics" (they ship a DI library; "not a hard rule"). HIGH — TF CONTRIBUTING.
- Mod-doc/test conventions: Mekanism has a `gameTest` source set with 30 files and 36 unit-test files; AE2 55 unit-test files, 33 gametest files (`appeng.server.testplots`), and an `EphemeralTestServerProvider` JUnit extension for tests that need a bootstrapped server; TF 13 unit-test files (JUnit 6 + Mockito); Lithium 12 unit + 2 gametest-folder Java files plus `.snbt` structures, with `./gradlew test testVanilla` and test servers in CI; Botania 25 unit/GameTest files; Create 11 gametest files; FD and ModernFix none. HIGH (file counts) — [AE2 AGENTS.md](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/AGENTS.md), [Lithium gradle.yml](https://github.com/CaffeineMC/lithium/blob/develop/.github/workflows/gradle.yml)
- CI steps seen: Mekanism runs `runGameTestServer` and `test` on every PR that touches `**.java`, plus CodeQL; AE2 runs datagen-diff, `build`, `runGametest`, then merges JUnit reports; Botania runs lang check, build, PMD report, datagen-diff, Fabric GameTests; Create runs `build` then `runGameTestServer`; Lithium runs `build`, unit tests with and without mixins, and test servers. HIGH — [Mekanism gametests.yml](https://github.com/mekanism/Mekanism/blob/26.3/.github/workflows/gametests.yml), AE2/Botania/Lithium links above, [Create build.yml](https://github.com/Creators-of-Create/Create/blob/mc1.21.1/dev/.github/workflows/build.yml)

Size norms (measured, my scripts, pinned commits)

| Repo | Java files | File lines: median / p90 / max | Files >1000 lines | Method length (lines incl. braces): median / p90 / p99 | Methods >100 lines |
|---|---|---|---|---|---|
| Mekanism | 2955 | 52 / 188 / 1980 | 8 | 3 / 13 / 45 | 15 of 15,381 |
| AE2 | 1469 | 73 / 256 / 1509 | 5 | 4 / 17 / 54 | 13 of 8,062 |
| TF | 1788 | 57 / 189 / 1891 | 8 | 4 / 21 / 70 | 32 of 8,714 |
| Lithium | 645 | 27 / 129 / 908 | 0 | 4 / 18 / 66 | 4 of 1,439 |
| Create (old) | 2017 | 82 / 301 / 2712 | 11 | 4 / 22 / 110 | 164 of 14,091 |
| Botania (old) | 1098 | 67 / 202 / 2694 | 4 | 3 / 20 / 76 | 30 of 5,971 |
| Alex's Caves (old) | 996 | 81 / 282 / 1432 | 4 | 4 / 21 / 93 | 71 of 8,765 |
| Mowzie public (old) | 454 | 70 / 328 / 2162 | 8 | 4 / 19 / 106 | 43 of 4,065 |
| Nublar `common/` (for contrast) | 392 | 73.5 / 342 / 2029 | 6 | 4 / 18 / 51 | 4 of 2,299 |

- Read: median method is 3-4 lines and 90% are under about 20 lines everywhere. Nublar's `common/` matches the exemplars on method length and file length; the 22 files over 500 lines (5.6%) are above Mekanism (1.6%), AE2 (2.0%), TF (2.0%). HIGH.
- Comment-only lines as a share of non-blank lines (excluding datagen, including licence headers): Mekanism 9.3%, Lithium 9.9%, ModernFix 9.8%, Botania 10.9% (header-driven), AE2 20.7% (about 11 points are licence headers on 57% of files), TF 4.7%, Mowzie 5.1%, FD 3.1%, Create 1.9%, Alex's Caves 0.2%. Nublar `common/` is 19.3%, `neoforge/` 31.9%, `fabric/` 14.5%. HIGH (measured).

### Inferences
- The shared core is: small methods, data-driven registration, codec-backed payloads, committed datagen output verified in CI, GameTests run headless in CI. The project already matches most of it.
- Where the exemplars split (tabs/spaces, `var`, `this.`, headers), the checklist's rule 2 ("surrounding code wins") is the right tie-breaker; no exemplar convention justifies changing the checklist on these.
- Nublar's `common/` comment density is two to ten times the exemplars' internal code (see section 3). Only AE2 matches it, and mostly through licence headers.

### Gaps
- Immersive Engineering, Naturalist and Sodium repos were not sampled; Create, FD, Botania, ModernFix, Mowzie and Alex's Caves are on older Minecraft versions, so their API-level lessons are limited to structure, tests and CI.
- I measured but did not read every sampled file: samples read in full were TF `Raven.java`, SmartBrainLib `ExtendedBehaviour.java`/`ExtendedSensor.java`, Lithium `PlatformRuntimeInformation.java`, `Services.java`, and selected `package-info` files; the rest are measurement-only.

---

## 2. Multiloader approach and side safety

### Takeaway
The only 26.x-era multiloader exemplar (Lithium) uses a plain common/fabric/neoforge Gradle layout with ServiceLoader interfaces, which matches the project. Two compile-time ways to enforce side separation exist in exemplars: a separate client source set (AE2) and per-loader modules (Lithium).

### Cited Findings
- Lithium: `common/`, `fabric/`, `neoforge/` modules; `common` holds 436 mixin-package files and 163 other files; each loader holds 12 files; service interfaces in `common/services` are implemented in each loader and registered by `META-INF/services`. Fabric uses Loom 1.17 (`net.fabricmc.fabric-loom`) with Java 25. HIGH — [Lithium tree](https://github.com/CaffeineMC/lithium/tree/develop), [fabric build file](https://github.com/CaffeineMC/lithium/blob/develop/fabric/build.gradle.kts)
- Lithium also builds a Gradle component (`components/mixin-config-plugin`) with a `@MixinConfigOption(description=...)` annotation placed in `package-info.java` for each mixin package; it generates the config file and docs. HIGH — [example](https://github.com/CaffeineMC/lithium/blob/develop/common/src/main/java/net/caffeinemc/mods/lithium/mixin/ai/package-info.java)
- ModernFix auto-discovers mixins with a custom annotation processor ("there is no mixin json file that must be edited"). HIGH — [ModernFix CLAUDE.md](https://github.com/embeddedt/ModernFix/blob/1.20/CLAUDE.md)
- Mekanism runs an annotation processor (`annotation-processor/`) that generates computer-method factories. HIGH — [repo](https://github.com/mekanism/Mekanism/tree/26.3/annotation-processor)
- Reflection is rare in game code: AE2 uses it in `GridServices` (constructor lookup) and its benchmark agent; TF in three utility spots; Lithium once (`ChunkConstants`); Mekanism only in its annotation processor and CraftTweaker datagen. HIGH (grep) — [AE2 GridServices](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/src/main/java/appeng/api/networking/GridServices.java)
- GeckoLib's own docs show a sound-keyframe example that routes the client call through a helper "to avoid client-code in common class". HIGH — [GeckoLib wiki keyframe-markers](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/miscellaneous/keyframe-markers.mdx)

### Inferences
- A client source set (AE2) is a stronger guard than the ArchUnit rule proposed in the earlier pass, because it fails to compile. For a multiloader layout, `common` could be split into `common` and `common-client` sets; I did not find an exemplar doing exactly that on Loom, so the cost is unverified.
- The checklist's "no reflection" rule is confirmed in spirit (near-zero use) but exemplars allow a small number of justified uses; the checklist already allows "keep it in one class".

### Gaps
- Fabric class-tweaker handling in Lithium (it uses a `.classtweaker`? not checked) and Loom 1.17 config details were not read.

---

## 3. Javadoc and comment norms: does the checklist rule match what exemplars do?

### Takeaway
No. The checklist requires Javadoc on every public non-override method, `<p>` paragraphs, `@implSpec` and a `package-info` note. In the exemplars, only public API packages approach that (Mekanism api 92%, AE2 api 43%); internal code documents 4-14% of public non-override methods, `@implSpec` appears only in Mekanism, and `package-info.java` is used for `@NullMarked`, not prose. Nublar's own `common/` documents 46%.

### Cited Findings
Public non-override methods with a doc comment (my measurement, heuristic, pinned commits)

| Area | Documented / total | Share |
|---|---|---|
| Mekanism `src/api` (published API) | 332 / 360 | 92% |
| AE2 `appeng/api` (published API) | 155 / 363 | 43% |
| Mekanism `common/tile`, `common/lib`, `client`, `common/network` | 38/406, 69/509, 25/659, 2/31 | 9%, 14%, 4%, 6% |
| AE2 `core`, `me`, `blockentity`, `client` | 27/269, 26/221, 26/188, 2/24 | 10%, 12%, 14%, 8% |
| TF `entity`, `client`, `util` | 18/357, 5/163, 20/232 | 5%, 3%, 9% |
| Whole-repo, non-override: Mekanism / AE2 / TF / Lithium / Create / Botania | 19.5% / 19.8% / 10.7% / 22.7% / 3.1% / 7.1% | |
| Alex's Caves / Mowzie / Farmer's Delight / ModernFix | 0.2% / 12.3% / 7.8% / 23.7% | |
| Nublar `common/`, `neoforge/`, `fabric/` | 45.7%, 82.9%, 100% (3 methods) | |

- Top-level types with a doc comment: Mekanism 15.5%, AE2 38.9%, Lithium 13.6%, TF 5.2%, Create 6.3%, Botania 10.5%, Mowzie 17.6%, Alex's Caves 0.2%; Nublar `common/` 64.9%. HIGH (measured; same caveats).
- Mekanism 26.3 uses Markdown doc comments (`///`, JEP 467) instead of `/** */`: 785 files, about 10,700 lines. They write `[#method()]`-style links and `@param` tags in that form (for example `/// Called from annotation processor init...`, `/// @param elementUtils ...`). SmartBrainLib's source does the same. A checklist that mandates `<p>`, `{@code}` and `@implSpec` assumes the old HTML-Javadoc form. HIGH — [Mekanism RadiationManager.java](https://github.com/mekanism/Mekanism/blob/26.3/src/main/java/mekanism/common/lib/radiation/RadiationManager.java), [SBL ExtendedBehaviour](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/base/ExtendedBehaviour.java)
- `@implSpec` appears 23 times in Mekanism and 0 times in AE2, TF, Lithium, Create, Botania, FD, ModernFix, Mowzie and Alex's Caves. HIGH (grep).
- `package-info.java`: Mekanism 452 (all for `@NullMarked`), TF 158 (all `@NullMarked`, required for new packages by its CONTRIBUTING), Lithium 172 (all `@MixinConfigOption`), Botania 0, Create 6, FD 9, AE2 3. None observed holds a prose package description. HIGH.
- Maintainer stance on comments: Lithium asks for code "well documented where non-trivial"; ModernFix asks for "reasonably neat and sufficiently documented... self-documenting code is always better"; Botania says "Keep the logic self-explanatory... If the tool needs to 'brain-dump' in a comment for the code to make sense, the logic is probably not written in a maintainer-friendly way and could get rejected". HIGH — [Lithium](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md), [ModernFix](https://github.com/embeddedt/ModernFix/blob/1.20/CONTRIBUTING.md), [Botania](https://github.com/VazkiiMods/Botania/blob/1.20.x/CONTRIBUTING.md)
- AE2's guidance on doc-only PRs: "PRs that make changes only to syntax or 'clean up' the code will be rejected". HIGH — [AE2 CONTRIBUTING](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/.github/CONTRIBUTING.md)
- Style of what is documented: Lithium documents interface methods with one-line `/** Returns ... */` and leaves implementations bare; Mekanism api docs use short `///` summaries and `@param`/`@return`; TF `Raven.java` (a full mob) has no comments or Javadoc and uses named constants (`INTERACTION_FAIL_COOLDOWN`). HIGH (files read) — [TF Raven.java](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/entity/passive/Raven.java)

### Inferences
- The checklist's Javadoc rule is enterprise-library practice. The exemplar norm is: document the published or extension surface fully (interfaces, API packages, abstract hooks), document internals only where intent is not obvious, and leave overrides and trivial members bare. Mod developers would read blanket Javadoc as noise, and Botania's contributing text says so for comments generated by tools. This supports softening the rule to "document public API and non-obvious contracts".
- `package-info.java` is common but for `@NullMarked`. The checklist's "add a package-info note" should say what the file contains.
- If the project moves to Java 25 doc style, `///` Markdown is in real use at Mekanism and SmartBrainLib; the checklist's `<p>`/`{@code}` text would be wrong under it. Decide one form.

### Gaps
- My counts cannot tell which undocumented methods were self-explanatory; I did not read a random sample of undocumented methods for quality.
- No exemplar states a numeric Javadoc target; the table is observed practice only.

---

## 4. Performance guidance from optimisation developers

### Takeaway
Primary written guidance is thin. The best primary evidence is Lithium's own per-patch descriptions (what vanilla code does wrong), Spark's lag-spike workflow, and Paper's config reference. All support the checklist's tick-path rules (no streams, no allocation, no always-on sensors); none gives a numeric budget beyond the 50 ms tick.

### Cited Findings
- Lithium's per-package config descriptions list vanilla problems it fixes: "Replace Stream code of AI sensors with more traditional iteration"; "Replace Stream code of AI tasks with more traditional iteration"; "Disable the goat item sensor whose memories are never used"; "Disable certain sensors when an entity is not a baby"; "Keep track of AI memory changes to skip checking AI task memory prerequisites"; "Avoid `Enum#values()` array copy in frequently called code"; "Remove lambda allocation in frequently called block blast resistance calculation"; "Entity trackers use a fastutil set". HIGH — [mixin/ai, alloc and entity package-info files](https://github.com/CaffeineMC/lithium/tree/develop/common/src/main/java/net/caffeinemc/mods/lithium/mixin)
- Lithium CONTRIBUTING asks for a "detailed test-case and benchmark" for performance changes, accepts "naive figures taken from a profiler, timings graph, or a simple counter", and requires every new mixin patch to have a config switch and to be self-contained. HIGH — [Lithium CONTRIBUTING](https://github.com/CaffeineMC/lithium/blob/develop/CONTRIBUTING.md)
- SmartBrainLib's `ExtendedSensor` docs: default `scanRate` is 20 ticks, the sensor `tick` "is called once every [#scanRate] ticks. Be wary of the performance implications of computation-heavy checks here", `onlyScanIf(predicate)` skips a scan, and `memoriesUsed()` should be "a statically cached list". `ExtendedBehaviour#tick` is "called every tick this behaviour is active, so be aware of any performance-intensive functionality". HIGH — [ExtendedSensor](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/sensor/ExtendedSensor.java)
- SmartBrainLib wiki "Making a New Behaviour": the static `getMemoryRequirements()` form is preferred; a non-static version is allowed "but less performant". HIGH (fetched) — [wiki](https://github.com/Tslat/SmartBrainLib/wiki/Making-a-New-Behaviour)
- Spark: the profiler averages ticks, so spikes hide; use `/spark tickmonitor` (default threshold +100% over average, or `--threshold-tick 50`) then `/spark profiler --only-ticks-over <ms>` with a value between 50 and 100 ms; 50 ms is where the server starts to lag. The page does not explain attributing cost to mods or entities. HIGH — [Spark: finding lag spikes](https://spark.lucko.me/docs/guides/Finding-lag-spikes)
- Paper config reference names the expensive entity items: `inactive-mob-goal-selector-throttle-rate` ("Higher values reduce the performance impact of ticking mobs that are far away"), `stuck-entity-poi-retry-delay` and `update-pathfinding-on-block-update` ("improve the server performance significantly" when off). It has no explanation of why entities cost what they cost. HIGH — [Paper world configuration](https://docs.papermc.io/paper/reference/world-configuration/)
- ModernFix's "Summary of Patches" wiki page returned only its introduction through my fetch (its claim: performance mods are hard to trust because "the changes they make to the game are unclear"). The patch-level text was not retrievable. MEDIUM — [wiki](https://github.com/embeddedt/ModernFix/wiki/Summary-of-Patches)

### Inferences
- Lithium proves the checklist's tick-path rules are the ones optimisers fix in vanilla (streams, `values()` copies, lambda allocation, sensors whose output nobody reads). The checklist's "no sensor scan without need" could add: delete sensors whose memories no behaviour reads, and use `onlyScanIf`.
- The checklist says nothing about a sensor interval. SmartBrainLib's default 20 ticks is a reasonable stated default; per-species overrides should be explicit.
- Because even vanilla-tuned throttling mods work on the vanilla `Brain`, Nublar's expose-scan-rates-as-data suggestion (from the earlier pass) stays unverified against any exemplar.

### Gaps
- Not found: jellysquid or embeddedt written guides of "what mods do wrong"; ModernFix's per-patch descriptions; a Sodium contribution guide. My searches returned only mod listing pages.
- Spark docs on reading profile output per mod/entity were not found in the page I fetched.

---

## 5. GeckoLib 5 and SmartBrainLib primary docs: confirm or contradict the checklist

### Takeaway
SmartBrainLib's wiki pages "About - Sensors" and "About - Behaviours" say only "TBA" (page last edited 2026-07-09), so its source is the primary reference. The source confirms every brain rule in the checklist and adds one the checklist lacks: the default behaviour runtime is 60 ticks. GeckoLib 5's docs (`wiki.geckolib.com`, source in `Tslat/Geckolib-Wiki`) give render-state rules the checklist does not mention.

### Cited Findings

SmartBrainLib (source, branch `Main`, 2026-10-04)
- `shouldKeepRunning` default returns `false`; it is "checked before `tick`"; "Memories are not guaranteed to be in their required state here, so if you have required memories, it might be worth checking them here". `tick` is called every tick; "Memory requirements are __not__ guaranteed at this stage". HIGH — [ExtendedBehaviour](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/behaviour/base/ExtendedBehaviour.java). Checklist: CONFIRMED.
- Start gating: `canStart` checks `cooldownFinishedAt <= gameTime && hasRequiredMemories(entity) && startCondition.test(entity) && checkExtraStartConditions(...)`. `canStillUse` is `shouldKeepRunning(entity) && !stopCondition.test(entity)`. Memory requirements are therefore start-only. HIGH — same file. Checklist: CONFIRMED.
- Cooldown: `stop(...)` sets `cooldownFinishedAt = gameTime + cooldownProvider.applyAsInt(entity)` on every stop, "This may be due to timing out, failing to meet a condition, or for any other reason". HIGH — same file. Checklist: CONFIRMED.
- Default runtime: `runtimeProvider = _ -> 60`; the behaviour times out after 60 ticks unless `runFor(...)` or `noTimeout()` is set. HIGH — same file. Checklist: MISSING (a behaviour that must run longer than 3 s needs `runFor`/`noTimeout`).
- Sensors: default `scanRate` 20; `memoriesUsed()` should be statically cached; `onlyScanIf`. HIGH — [ExtendedSensor](https://github.com/Tslat/SmartBrainLib/blob/Main/common/src/main/java/net/tslat/smartbrainlib/api/core/sensor/ExtendedSensor.java). Checklist: MISSING.
- Wiki rule: "A behaviour should serve one function only" and should reuse memories, with a sensor plus memory for new world data. HIGH (fetched) — [Making a New Behaviour](https://github.com/Tslat/SmartBrainLib/wiki/Making-a-New-Behaviour). Checklist: CONFIRMED in spirit ("one job per method").
- The wiki is incomplete: "About - Sensors" and "About - Behaviours" contain only "TBA"; "Making a New Behaviour" has a non-compiling example and does not document `shouldKeepRunning`. HIGH (fetched) — [About - Sensors](https://github.com/Tslat/SmartBrainLib/wiki/About-%E2%80%90-Sensors).
- Vanilla 26.1 changed the brain API under SBL: `LivingEntity#brainProvider` removed (provider is a static constant per entity); `makeBrain` takes `Brain$Packed`; `ActivityData` record (activity, prioritised behaviours, memory conditions, memories to erase); `ExpirableValue` replaced by `MemorySlot`; `Brain` is protected; `BehaviorControl#getRequiredMemories` added. HIGH — [NeoForge 26.1 primer, "Activities and Brains"](https://docs.neoforged.net/primer/docs/26.1/). The primer is for 26.1; the project targets 26.x, so re-check against the current primer for 26.2/26.3 (UNVERIFIED for those). Checklist: MISSING (the brain rules do not say which Minecraft API era they were written for).
- No hysteresis, score-scale or "keep a margin" rule exists in SBL docs or source I read; those two checklist bullets come from the unrelated skill file and have no SBL source. LOW (absence). Checklist: NEITHER CONFIRMED NOR CONTRADICTED, they are game-AI general advice.

GeckoLib 5 (docs source `Tslat/Geckolib-Wiki` main 2026-09-24; site `https://wiki.geckolib.com/docs/geckolib5/`)
- Render-state rule: renderers cannot access the rendered object; "All render data for rendering (including Molang queries and associated data) must be pre-computed and final before being submitted for rendering"; GeckoLib 5 renderers, Molang and animation pipelines "operate as instanced, disallowing any perpetual state management between render passes". Extraction happens in `GeoRenderer#addRenderData`, `GeoModel#addAdditionalStateData`, `GeoRenderLayer#addRenderData`; data goes through `DataTicket`s; "add the data in the place that is closest to where you will be using it". HIGH — [conceptual-changes](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/updating/important/conceptual-changes.mdx), [renderstates](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/rendering/renderstates.mdx). Checklist: MISSING.
- Controller guidance: the state handler is called "every render frame" and "should be considered a snapshot of animating, and not a start/stop condition for animations"; one controller plays one animation, so add one controller per set of animations that can play at once; register base controllers first because later ones take priority; additive controllers are an alternative. HIGH — [statehandler](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/animation/controller/statehandler.mdx), [overview](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/animation/controller/overview.mdx), [ordering](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/animation/controller/ordering.mdx)
- "It is strongly recommended to use the pre-built `AnimationController`s [`DefaultAnimations`] instead of manually creating controllers whenever possible", with the animation-name convention `misc.idle`, `misc.die`, `misc.spawn`, `move.walk`, `move.run`, `attack.swing`. HIGH — [defaultanimations](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/animation/controller/defaultanimations.mdx)
- "It is generally recommended to avoid using manual bone manipulation via `BoneSnapshots`, and instead incorporate it into Molang variables and do it via JSON animations." HIGH — [bone-snapshots](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/geobones/bone-snapshots.mdx)
- Bone position listeners: "Do not use the positions inside the listener, and instead store the positions provided in your animatable... position listeners are updated every time the model is rendered, which is unpredictable". The positions are nullable. HIGH — [bone-position-listeners](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/geobones/bone-position-listeners.mdx)
- Custom Molang functions "must be registered in your mod constructor"; unsupported queries on an incompatible animatable return 0 and log an error. HIGH — [molang](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/concepts/animation/molang.mdx)
- Stateless animatables (an alternative to controllers): "it is your responsibility to ensure that conflicting animations do not run at the same time". Triggerable animations let you play an animation without tracking state. HIGH — [stateless-animations](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/miscellaneous/stateless-animations.mdx), [triggerable-animations](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/miscellaneous/triggerable-animations.mdx)
- No performance page exists in the GeckoLib 5 docs; the only performance statement is that the render-state design is "a significant improvement to performance and capability in the future as Mojang moves to things like native shaders". MEDIUM — [updating/introduction](https://github.com/Tslat/Geckolib-Wiki/blob/main/docs/updating/introduction.mdx)
- Mowzie's Mobs (1.21.1, GeckoLib 4.8.3) has 97 files that mention GeckoLib and 19 `Goal` classes; Alex's Caves (no GeckoLib) has about 100 `Goal` classes. Neither uses SmartBrainLib or `Brain` behaviours at scale (10-15 files mention `Behavior`/`Sensor`). Mobs of this size in exemplars use Goals, not Brains. MEDIUM (grep counts, imprecise) — [Mowzie](https://github.com/BobMowzie/MowziesMobs-Public/tree/main), [Alex's Caves](https://github.com/AlexModGuy/AlexsCaves/tree/main)

### Inferences
- The checklist's brain rules are sound against the SBL source. The most useful additions are: default `runFor` of 60 ticks; `memoriesUsed()` and `getMemoryRequirements()` should be cached/static; sensors scan every 20 ticks by default and should use `onlyScanIf`; note the vanilla 26.1 brain API change.
- GeckoLib's "state handler is a snapshot, not a start/stop condition" matches the checklist's `start`/`stop` rule in spirit, and adds a rule for the animation layer: the controller predicate runs every frame, so it must be pure and cheap, and it must not read mutable entity state that the render pass has no copy of.
- A project checklist that covers GeckoLib 5 needs a short "render-state" section: no animatable access in render code, data via DataTickets, pure state handler, default controllers first.

### Gaps
- I did not read the Nublar animation code against these GeckoLib rules (research only).
- SmartBrainLib's "How do Brains Work" and "Brains vs Goals" wiki pages were not fetched.

---

## 6. NeoForge 26.1 primer sections skipped by the earlier pass

### Takeaway
The primer covers the render-state rename, brain rewrite and file/data fixing in vanilla; it says nothing about a mod-facing data-fixer API, and the access-transformer page is an ordinary how-to with one real caveat on overrides.

### Cited Findings
- Render-state extraction: `draw*`/`render*` GUI methods were renamed `extract*`; entity and block-entity renderers use `extractRenderState(entity, state, partialTick)` with a custom state class extending `EntityRenderState`; `GameRenderer#render` was split into `update`, `extract`, `render`; `LevelRenderer` gained `extractLevel`. HIGH — [26.1 primer, "Gui Extractor"](https://docs.neoforged.net/primer/docs/26.1/) (read via chunked fetch; chunk 100,000-200,000 characters)
- Mob AI: the brain rewrite listed in section 5; plus `Mob#asValidTarget`, `getTargetUnchecked`, `canAgeUp`, `setAgeLocked`; `NearestVisibleLivingEntitySensor#getMemory` became `getMemoryToSet`; `Sensor#randomlyDelayStart` is listed. HIGH — [26.1 primer](https://docs.neoforged.net/primer/docs/26.1/), chunks 160,000-320,000.
- Data fixing (vanilla): "File Fixer Upper" (`FileFix`, `FileFixerUpper`, `FileFixOperation`) runs before data fixers and can move or delete world files; downgrade is rarely possible after it runs; `NbtUtils#addDataVersion`/`getDataVersion`, `LevelSummary#requiresFileFixing`, `WorldUpgrader` and `ChunkGenerator#getTypeNameForDataFixer` changed. These are vanilla internals, not a mod API. HIGH — same primer.
- No official NeoForge page or primer section tells mods how to register data fixers or version save data. A search found only third-party libraries (for example "Easy Data Fix", which says built-in fixers should be written by each mod) and a PaperMC DataConverter write-up on DFU schemas. MEDIUM (search results, no page read) — [search result list](https://www.curseforge.com/minecraft/mc-mods/nbttodata) is not an authority; treat as LOW.
- Access transformers (NeoForge 26.1 docs): default file `META-INF/accesstransformer.cfg`, other paths declared in `neoforge.mods.toml` under `[[accessTransformers]]`; entries are `public|protected|default|private` with optional `+f`/`-f`; "Directives affect only the exact method they reference. Overriding methods are not transformed", which can cause a JVM error if an override is more restrictive; safest targets are `final` methods, methods in `final` classes and `static` methods; changes need a Gradle refresh. Use only to reach members you cannot access otherwise. HIGH — [NeoForge access transformers](https://docs.neoforged.net/docs/advanced/accesstransformers/)
- The primer is dated to 26.1; Minecraft 26.3 and Fabric docs for 26.2/26.3 exist, so anything here may have changed. MEDIUM — [GeckoLib wiki version list](https://wiki.geckolib.com) lists 26.1 to 26.3; [Mekanism on 26.3](https://github.com/mekanism/Mekanism/tree/26.3).

### Inferences
- A rule "a mod-owned save record carries its own version int and a one-step migration" (from the earlier pass) is still not contradicted or confirmed by any official source. It rests on Factorio's model plus vanilla's own DFU practice.
- The checklist's "access widener/transformer" wording should name both and add the override caveat: widen only `final`, `static` or `private` targets unless you checked overrides.

### Gaps
- The primer chunks I read were fetched through a summarising tool, not read raw; section names and API names were returned by that tool and I did not verify each against the raw HTML. The 26.2 and 26.3 primers were not fetched.
- NeoForge's docs page for data/save versioning does not appear to exist; I could not confirm absence beyond one search.

---

## 7. Critiques and policies from exemplar maintainers

### Takeaway
I found no blog-style code review of mod quality. The best signals are maintainers' contributing rules and their stated policies on LLM-generated code; they show what experienced developers distrust.

### Cited Findings
- Mekanism's `AGENTS.md` says "this project does not accept unverified code written agentically" because of "an influx of poor quality Pull Requests", asks LLM contributors to meet five conditions (understand NeoForge and Mekanism's structure without LLM summarisation; explain the code in their own words; write the PR description themselves; disclose use), forbids agents from submitting PRs, and requires agent-written code comments to carry the agent's name. HIGH — [Mekanism AGENTS.md](https://github.com/mekanism/Mekanism/blob/26.3/AGENTS.md)
- Create's `AGENTS.md` states a strict "no LLM contributions" policy and discourages LLM use "for even basic comprehension of the code". HIGH — [Create AGENTS.md](https://github.com/Creators-of-Create/Create/blob/mc1.21.1/dev/AGENTS.md)
- Botania: "Keep PR's small", rejects PRs whose commits "declare AI tool involvement", says PRs "must not be created by a tool", and wants logic self-explanatory without comment "brain-dumps". HIGH — [Botania CONTRIBUTING](https://github.com/VazkiiMods/Botania/blob/1.20.x/CONTRIBUTING.md)
- Twilight Forest: "No AI Slop... If the LLM is doing all the work for you then you're not the one contributing and the PR will be closed"; "Scope your PR"; avoid statics, `var`, `this.`; no single-use constants. HIGH — [TF CONTRIBUTING](https://github.com/TeamTwilight/twilightforest/blob/latest/CONTRIBUTING.md)
- AE2's `AGENTS.md` is the opposite kind: it gives an agent practical test instructions (use the IDE MCP server; "Components not bound yet" means the test needs a bootstrapped `MinecraftServer` and `@ExtendWith(EphemeralTestServerProvider.class)`; game tests live in `appeng.server.testplots`; exit code 0 means pass). HIGH — [AE2 AGENTS.md](https://github.com/AppliedEnergistics/Applied-Energistics-2/blob/main/AGENTS.md)
- ModernFix's `CLAUDE.md` is a short repo-facts file (versioning, supported loader, "write option descriptions for players, not developers", mixins autodiscovered). HIGH — [ModernFix CLAUDE.md](https://github.com/embeddedt/ModernFix/blob/1.20/CLAUDE.md)
- Older community lists of mod mistakes (Forge forums, Forge docs on sides, a 2026 Fabric blog) repeat the same few errors: client-only classes in common code, static fields shared across logical sides, registry entries in static initialisers, numeric registry ids. MEDIUM — [Forge sides](https://docs.minecraftforge.net/en/latest/concepts/sides/), [Forge forum "common issues"](https://www.minecraftforge.net/forum/topic/61757-common-issues-and-recommendations/) (older versions, general lesson only)
- AI policies at non-Minecraft projects (LLVM, Rust, EFF) make the same point as Mekanism: unverified machine-generated code costs reviewers more than it saves. LOW for relevance (other ecosystems) — [LLVM AI Tool Use Policy](https://llvm.org/docs/AIToolPolicy.html), [EFF](https://www.eff.org/deeplinks/2026/02/effs-policy-llm-assisted-contributions-our-open-source-projects)

### Inferences
- Four of ten exemplars have written down distrust of tool-generated contributions, and their reasons are consistent: unexplained changes, large PRs, comment-heavy code to explain what the code is. The project's agent-written code should therefore aim for what these maintainers praise: small scoped changes, self-explanatory code, named constants, no comment dumps. This is an inference from their policy text, not a measurement of any code.
- AE2's `AGENTS.md` is a usable model for the project's own agent guidance on how to run tests.

### Gaps
- No blog-style review or critique of mod code by named mod developers was found (several searches, no hit). The list above is policy text and not a review.
- I did not check whether the repos' policies have been enforced in practice.

---

## 8. Audit table: project checklist vs exemplar evidence

Status key: CONFIRMED = exemplar/library evidence supports it; CONTRADICTED = evidence disagrees or the rule is stricter/looser than any exemplar; MISSING = the evidence supports a rule the checklist lacks.

| # | Checklist item (`docs/java-best-practices.md`) | Status | Evidence | Confidence |
|---|---|---|---|---|
| 1 | Javadoc on every public non-override method, `<p>`, `@implSpec` | CONTRADICTED (over-strict) | Internal code documents 4-14% of these methods in Mekanism/AE2/TF; only published API packages reach 43-92%; `@implSpec` only in Mekanism (23). Nublar `common/` is 46%. Section 3. | HIGH (measured) |
| 2 | "Add a `package-info.java` note" | CONTRADICTED in content | Exemplars use it for `@NullMarked` (Mekanism 452/452, TF 158) or `@MixinConfigOption` (Lithium); none for prose. Nublar has 12, none `@NullMarked`. | HIGH |
| 3 | `@Nullable` (no package named) | MISSING | Mekanism and TF use `org.jspecify.annotations.NullMarked`/`Nullable`; no exemplar has NullAway or any build gate. | HIGH |
| 4 | Tooling (formatter, static analysis) | MISSING / partly CONTRADICTED | Only AE2 and Botania enforce Spotless in Gradle; nobody runs Error Prone/NullAway/Checkstyle. Earlier pass's NullAway/Error Prone ranking is not an exemplar convention. | HIGH |
| 5 | Methods 10-20 lines | CONFIRMED | Median 3-4 lines, p90 13-22, p99 45-110 across ten repos. Nublar `common/` p90 18, p99 51. | HIGH |
| 6 | Files "well under 2000 lines" | CONFIRMED but weak | Every repo has some files over 1,000 (up to 2,712 lines). Nublar has 6 over 1,000 and one 2,029-line file, above its own limit. | HIGH |
| 7 | 4 spaces, never tabs | NEUTRAL | Split: spaces in AE2, Mekanism, Lithium, ModernFix, Mowzie, Alex's Caves; tabs in TF, Create, Botania, FD. Rule 2 (surrounding code wins) is the right tie-breaker. | HIGH |
| 8 | 100-column limit | NEUTRAL | Mekanism IDE style 100; Lithium 120; others unstated. | MEDIUM |
| 9 | "File header comment: none" | CONFIRMED | 8 of 10 have none; AE2 and Botania add a licence header by formatter template. | HIGH |
| 10 | `Constants.LOG`, no `printStackTrace` | CONFIRMED | TF 350 `LOGGER|LOG.` uses, AE2 84; no exemplar contradicts. | MEDIUM |
| 11 | No reflection | CONFIRMED (loosely) | Reflection is near-zero in game code; each of AE2, TF and Lithium has 1-3 justified uses. | HIGH |
| 12 | No streams/boxing/varargs/Optional in tick paths | CONFIRMED | Lithium replaces streams in sensors and tasks, `Enum#values()` copies and lambda allocation. | HIGH |
| 13 | Magic numbers become named constants | PARTLY CONTRADICTED | TF: "No single use consts" (inline); magic numbers excepted. Mild conflict. | HIGH |
| 14 | `shouldKeepRunning` override, cooldown on every stop, start-only memory checks | CONFIRMED | SBL source: default `false`, memories not guaranteed after start, cooldown set in `stop` for any cause. | HIGH |
| 15 | Behaviour default run time | MISSING | `runtimeProvider = _ -> 60`; use `runFor`/`noTimeout()`. | HIGH |
| 16 | Sensor scan rate and cached memory lists | MISSING | Default 20 ticks; `onlyScanIf`; `memoriesUsed()` cached; static `getMemoryRequirements()`. | HIGH |
| 17 | Single-scale scoring and hysteresis | NOT TESTED | No SBL doc or source covers it; source was a generic game-AI skill. | LOW |
| 18 | Brain API era | MISSING | Vanilla 26.1 brain rewrite (`ActivityData`, `MemorySlot`, `Brain$Packed`). | HIGH (26.1) |
| 19 | GeckoLib 5 render-state rules | MISSING | No animatable access at render time; DataTickets; pure per-frame state handler; `DefaultAnimations` first; avoid manual `BoneSnapshots`. | HIGH |
| 20 | Client/common separation "never references loader or client-only classes" | CONFIRMED, enforcement MISSING | AE2 uses a separate client source set; Lithium uses per-loader modules and `Services.load`. | HIGH |
| 21 | CI and datagen | MISSING | AE2/Botania fail CI if generated files differ after datagen; Mekanism/AE2/Lithium/Create run GameTests in CI; Mekanism runs them on every PR touching `**.java`. | HIGH |
| 22 | Tests: JUnit for non-game logic | CONFIRMED, detail MISSING | AE2 documents that tests needing registries use a bootstrapped server extension (`EphemeralTestServerProvider`); GameTests for anything needing a level. | HIGH |
| 23 | `var` (not addressed; one line warns about `var x = new ArrayList<>()`) | NEUTRAL | AE2 uses `var` widely, TF forbids it; Nublar has about 464 `var` lines. | HIGH |
| 24 | `_` for unused lambda/catch params | PARTLY CONFIRMED | Checklist uses `catch (X _)`; TF CONTRIBUTING requires `_` for unused lambda params; SBL source uses it. | HIGH |
| 25 | Access widener/transformer | PARTLY MISSING | NeoForge AT docs: override caveat; safest targets are final/static/private-with-checks. | HIGH |
| 26 | Records/sealed types | CONFIRMED (records), WEAK (sealed) | Records in all (Mekanism 454 lines, TF 258, AE2 225); sealed is rare (14, 1, 3 lines). The sealed rule is a Nublar choice, not an exemplar norm. | MEDIUM (grep) |
| 27 | `this.` qualification (not addressed) | NEUTRAL | Lithium requires; TF discourages. | HIGH |
| 28 | Mixin hygiene (not addressed) | MISSING | Lithium: self-contained patch sets, per-patch config switch, `[VanillaCopy]` comments, config docs from `package-info`. | HIGH |
| 29 | Save/data migration (not addressed) | MISSING, no official source | No NeoForge mod-facing data-fixer page found; vanilla 26.1 has File Fixer Upper for its own data. | MEDIUM |
| 30 | Contribution hygiene (small scoped changes, no comment dumps) | MISSING | Botania, TF, Mekanism, Create policies. | HIGH (policy text) |

### Inferences (audit-level)
- Most valuable adds, by evidence strength and low cost: (a) per-package `@NullMarked` with JSpecify; (b) datagen-diff CI step and headless GameTests on every Java PR; (c) SBL rules 14-16 and GeckoLib render-state rules; (d) soften the Javadoc rule to "published API and non-obvious contracts"; (e) decide Javadoc HTML versus `///` Markdown once.
- Weakest ideas from the earlier pass to deprioritise: NullAway and Error Prone (no exemplar uses them), ArchUnit (no exemplar uses it; a client source set is the stronger, exemplar-backed version).

### Gaps (audit-level)
- I did not run a correctness check of whether Nublar's own code violates the platform rules; I only measured size, doc and comment shares.
- Comment-density and Javadoc-coverage numbers depend on my regexes; a parser-based run (for example with JavaParser) would tighten them.
