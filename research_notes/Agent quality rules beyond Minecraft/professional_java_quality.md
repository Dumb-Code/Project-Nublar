# Professional Java code quality outside Minecraft modding: guides, measurements, research evidence, tooling, and verdicts for the Project Nublar checklist

Date of research: 2026-12-01. Scope: re-test three conclusions of the earlier mod-sample pass (Javadoc on every public method is excessive; 19% comment-only lines is a "machine-written" tell because mods have 2-10%; Error Prone / NullAway / Checkstyle are low priority because no mod uses them) against professional sources.

Provenance tags used below:
- MEASURED-BY-ME = I ran the script on a shallow clone (method and error in Q2).
- READ = I fetched the page myself on 2026-12-01.
- SUB = a research sub-agent read it and I did not re-fetch it. Treat as MEDIUM unless a second source is given.
- UNVERIFIED = no primary text was read (snippet, memory, or secondary summary).

Files kept in the scratchpad (not in the project): scripts `C:\Users\kgumm\AppData\Local\Temp\claude\f7662c80793aaf73\a891190a-744a-476b-a414-ceac3275c5f1\scratchpad\scripts\jmeasure.py` (measurement), `...\scripts\validate.py` (tree-sitter cross-check), per-repo JSON in `...\scratchpad\out\<repo>.json`, clones in `...\scratchpad\clones\<repo>`.

---

## 1. Authoritative guidance (Effective Java, Google Java Style, OpenJDK, JSpecify, Google engineering practices, Javadoc rules)

### Takeaway
The authoritative guides are much looser on comments and Javadoc than the project checklist is, and they say little or nothing on method length, class length and nullness. Google's own Java style requires Javadoc only on visible members and explicitly makes it optional for "simple, obvious" members and for overrides. Effective Java item 56 (by memory, UNVERIFIED) scopes doc comments to exposed API elements. Google, OpenJDK and Google's review guide all say comments should explain why, not what, and all lean on tools (formatters, Error Prone) to enforce form.

### Cited Findings
Google Java Style Guide (READ; https://google.github.io/styleguide/javaguide.html; note the fetched version already allows Markdown Javadoc):
- 7.3 "At the minimum, Javadoc is present for every visible class, member, or record component" with exceptions. 7.3.1: "Javadoc is optional for 'simple, obvious' members" (the guide adds that the exception must not be used to omit information a typical reader needs). 7.3.2: Javadoc "is not always present on a method that overrides a supertype method". HIGH.
- 7.2: each Javadoc block starts with a summary fragment, a noun phrase or verb phrase, not a full sentence. 7.1.3: tag order `@param`, `@return`, `@throws`, `@deprecated`. HIGH.
- 7.3.4: "Whenever an implementation comment would be used to define the overall purpose or behavior of a class or member" it is written as Javadoc instead (paraphrase). TODO format `TODO:` plus link plus text (4.8.6.2). No asterisk boxes (4.8.6.1). HIGH.
- 4.4: column limit 100. 4.1.1: braces on `if/else/for/do/while`. 4.8.2.1: one variable per declaration. 4.8.2.2: locals declared when needed, not at the top of the block. 5.1: no prefixes or suffixes such as `mName`. 5.2.6: avoid one-character parameter names in public methods. HIGH.
- 4.8.4.3: every switch must be exhaustive. 4.8.4.4: switch expressions must use the new `->` style; no fall-through in new-style switches; old-style fall-through must carry a `// fall through` comment. HIGH.
- 6.1: `@Override` whenever legal. 6.2: "very rarely correct to do nothing in response to a caught exception"; an empty catch needs a comment. HIGH.
- The guide has NO rule on method length, class length or file length, NO nullness rule (only a note that `@Nullable` is a type-use annotation placed before the type, 4.8.5.1), and does not mention `var`. HIGH for "absent in the fetched text".

OpenJDK `var` guidance (READ via raw GitHub copy; https://raw.githubusercontent.com/openjdk/amber-docs/master/site/guides/lvti-style-guide.md; the openjdk.org copy returned 403):
- Principles P1 reading code matters more than writing it; P2 code should be clear from local reasoning; P3 readability should not depend on an IDE; P4 explicit types are a tradeoff. HIGH.
- G1 choose variable names that carry information; G2 minimise scope of locals; G3 use `var` when the initializer shows the type (constructors, well-named factories); G4 use `var` to split chained expressions; G5 do not worry about "program to the interface" for locals; G6 care with diamond and generic methods (`var x = new PriorityQueue<>()` infers `PriorityQueue<Object>`); G7 care with literals. HIGH.
- The project checklist item "`var x = new ArrayList<>()` infers `ArrayList<Object>`: state the type" is G6 and is a one-line rule at most.

OpenJDK style draft (READ; https://cr.openjdk.org/~alundblad/styleguide/index-v6.html; a draft, not normative; MEDIUM):
- "First and foremost, try to make the code simple enough that it's self explanatory." Warns that comments describing how code works "run the risk of getting out of sync". "Keep methods short"; gives no numeric limit; gives no class-size limit. States "all parameters / return values are assumed to be non-null unless explicitly stated otherwise". Do not check in commented-out code. Prefer `{@code}` / `{@link}` over HTML tags; `<p>` without closing tag.

Optional (READ; https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Optional.html): API note says Optional "is primarily intended for use as a method return type". It is a value-based class, so do not synchronize on it or compare with `==`. HIGH.

JSpecify (READ; https://jspecify.dev/docs/user-guide/):
- `@NullMarked` makes unannotated types non-null for a module, package, class or method; it does not cover subpackages. `@NullUnmarked` undoes it, "which supports adopting annotations incrementally". Unannotated code has "unspecified nullness": tools cannot check it and a `@Nullable` passed into an unannotated parameter gets no warning. Locals take no root-level annotation (tools infer). HIGH for the page content; the page does not itself recommend null-marking everything.

Google engineering practices, code review guide:
- "What to look for" (READ; https://google.github.io/eng-practices/review/reviewer/looking-for.html): comments should explain why, "should not be explaining what some code is doing"; reviewers ask for good names; over-engineering is a named risk: solve "the problem they know needs to be solved now", defer speculative features; tests should "actually fail when the code is broken"; style outside the guide is a "Nit:" and not a blocker. HIGH.
- "Small CLs" (READ; https://google.github.io/eng-practices/review/developer/small-cls.html): "1000 lines is usually too large" and about 100 lines is reasonable; file count matters ("a 200-line change in one file may be fine, 50 files too big"). HIGH. This is a policy statement, not a measured threshold.

Software Engineering at Google (free book):
- Ch. 8 Style Guides and Rules (READ; https://abseil.io/resources/swe-book/html/ch08.html): "Rules must pull their weight" (rules expected to be self-evident are left out, for example the C++ guide has no ban on `goto`); optimise for the reader; be consistent; avoid error-prone constructs. "Automate enforcement": error checkers (Error Prone for Java) and formatters in presubmit; an informal survey estimated about 90% of the C++ guide's rules can be checked automatically; change size is left to reviewers because "an arbitrary line limit" cannot capture complexity. Comments: documentation comments describe design or intent, implementation comments explain non-obvious choices, comments are required where intent is not obvious (fall-through, empty catch). HIGH.
- Ch. 9 Code Review (READ; https://abseil.io/resources/swe-book/html/ch09.html): small changes (about 200 lines), most reviews have exactly one reviewer, feedback within about 24 working hours, a separate "readability" approval for language style. HIGH.
- Ch. 10 Documentation (READ; https://abseil.io/resources/swe-book/html/ch10.html): code comments are reference documentation; function comments start with a declarative verb; "Returns:" boilerplate sections are not required, one prose comment may cover postconditions, parameters, return values and exceptions; API comments avoid implementation detail; docs live in source control, get owners and review. HIGH.

Effective Java 3rd ed. (Bloch): the book is not freely fetchable; the project checklist records that it was read in full. Items below are from memory and from the project checklist's own references:
- Item 56 "Write doc comments for all exposed API elements": the requirement is scoped to exposed API (public and protected members of exported types). UNVERIFIED (not fetched). MEDIUM. This is the key point against "Javadoc on every public method in a mod".
- Items most relevant to application and game code, per the checklist's own numbering: 17 minimise mutability, 18 composition over inheritance, 49-50 check parameters and defensive copies, 54 return empty collections, 55 Optional judiciously, 57 minimise local scope, 61 primitives over boxed, 67 optimise judiciously, 69-77 exceptions (use only for exceptional conditions; do not ignore), 78-84 concurrency. UNVERIFIED as to wording.

Javadoc rules from Oracle ("How to Write Doc Comments for the Javadoc Tool"): the page returned HTTP 403 and the web.archive copy was blocked. UNVERIFIED. I did not read it. The checklist's Javadoc rules (summary fragment, `{@code}`, tag order) match Google 7.1-7.2, which I did read.

JDK 25 `javac` doclint and lint option list (SUB; https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html): doclint groups are accessibility, html, missing, reference, syntax; syntax `-Xdoclint:(all|none|[-]group)[/access]`; `-Xdoclint/package:` filters by package. See Q5.

### Inferences
- The project rule "Javadoc every public type, every public method that is not an override, every `protected` member" is stricter than Google 7.3.1, which allows omission for "simple, obvious" members. The checklist's own table ("Javadoc on simple getters: required") deliberately overrides Google; no source I read supports that override.
- Nothing authoritative sets a numeric method length, class length or parameter count. Numeric limits in the checklist ("about 10-20 lines", "4 or fewer parameters", "well under 2000 lines") are project choices. Compare real thresholds in Q2 and Q5.
- Most of the formatting and naming section of the checklist is a restatement of Google style or Oracle 1999. The Google book says rules that readers already know "do not pull their weight" and that formatting should be enforced by a tool.

### Gaps
- Effective Java text and Oracle's "How to Write Doc Comments" page were not readable; Item 56 wording is UNVERIFIED.
- The OpenJDK developers' guide (openjdk.org/guide) returned 403; the JDK's own code-conventions file URL returned 404. Not covered.
- JEP 395 (records) and JEP 409 (sealed) returned 403 and were not read. Statements about records ("transparent carriers") rest on memory (UNVERIFIED).

---

## 2. Measurements of professionally maintained Java codebases

### Takeaway
Across 18 professionally maintained codebases (5 libraries, 4 engine or server libraries, 2 games, 7 applications), comment-only lines are 6-37% of non-blank lines (median of repos 20%), mostly Javadoc; implementation comments (`//` and `/* */`) are only 1.4-11.9% (median 3.5%). So 19% is inside the professional range and the "mods 2-10% so 19% is a tell" conclusion does not survive as stated; what does survive is that implementation comments in professional code are rare (about 3.5%) and Javadoc coverage on public methods is far below 100% outside the best-documented libraries (internal and game code: about 20-60%).

### Method (MEASURED-BY-ME)
- Corpus: 18 shallow clones (`git clone --depth 1`) made 2026-12-01; commits in the table. Per repo: all `*.java` files except `module-info.java` and `package-info.java`; "main" files = path has no segment named test, tests, testFixtures, generated, jmh, benchmarks, samples, examples, qa, android (the `android/` mirror of Guava), build, docs, buildSrc and similar, and file name is not `*Test(s).java`. Files whose first 1500 characters match "generated by / @generated / do not edit / auto-generated" are skipped (count recorded).
- Sample: a seeded random shuffle (seed 20261201) of the main files; the first 200 non-generated files with at least 4 lines. Caffeine has 165 eligible files and Gson 98 (below the 100 you asked for for Gson; all eligible files were used). Total: 3,463 files, 37,131 methods with bodies, 414,584 code lines.
- Parser: a one-pass state machine (no external parser) that strips comments and string literals, tracks braces, classifies blocks as type, method or other, and attaches the immediately preceding `/** */` or `///` doc comment to each declaration (annotations between are allowed). It counts methods and constructors with bodies, plus abstract and interface methods for doc analysis. Methods inside anonymous classes and lambdas are not counted separately; they count toward the length of the enclosing method.
- Validation (MEASURED-BY-ME, `validate.py`): against the tree-sitter-java 0.23.5 parser on 40 random files in each of 8 repos, my count of methods with bodies matched exactly in 5 repos and differed by at most 8 methods (2.7%) in the others (e.g. kafka 290 vs 298, jabref 259 vs 260, elasticsearch 656 vs 658). The public-method doc rate differs by up to 8 percentage points from a naive count of explicitly `public` methods because my count also treats interface methods as implicitly public (kafka 46% vs 39%); this is a definition difference, not a parser error.
- Definitions. "Comment-only line": a non-blank line with no code after comments and strings are removed. The denominator is all non-blank lines (code plus comment-only), after removing the licence header or any comment before the first code token. Split: Javadoc (`/** */` and `///` runs), block (`/* */`) and line (`//`). "Public non-override method": declared `public` (or in an interface without `private`) and without `@Override`; "doc" means a preceding doc comment (including `{@inheritDoc}`). "API" = in a public (or protected) top-level and nested type chain, and the path does not contain `/internal/`, `/impl/`, `/shaded/`, `/testing/` or `/hidden/`; "internal" = everything else public. Method length = lines from the declaration start to the closing brace (Checkstyle's default `MethodLength` counts the same way); "code lines" = non-blank, non-comment lines of the body. File-length and test-ratio use all main files, not the sample.
- Error. The sample medians of method length (n of 900-3,900 methods per repo) are stable to one line. Doc-rate percentages are clustered by file, so a 95% interval is about plus or minus 5 to 8 percentage points per repo, wider for the "internal" subset (n of 5-223). Test ratio counts raw non-blank lines in test directories over raw non-blank lines in main files, so it includes comments and is a crude proxy. Paper's repository holds only patched and added source (the vanilla server is generated from patches), so its server numbers describe Paper-authored code, not Mojang code.

### Cited Findings (all MEASURED-BY-ME; repo URL and 12-character commit)
Repos and commits: Guava https://github.com/google/guava 8430f19596cd; Caffeine https://github.com/ben-manes/caffeine a618bb91f12d (HEAD dated 2026-11-30); Gson https://github.com/google/gson ed271aa1fd99; Jackson-databind https://github.com/FasterXML/jackson-databind fe84afc7e001; Netty https://github.com/netty/netty c1cba1f5445f; libGDX https://github.com/libgdx/libgdx dc55e4e4ee47; jMonkeyEngine https://github.com/jMonkeyEngine/jmonkeyengine e8330670ad86; Minestom https://github.com/Minestom/Minestom 7d56d23776d5; Paper https://github.com/PaperMC/Paper d03ab77e914d; Mindustry https://github.com/Anuken/Mindustry 19a0f40d4451; Terasology https://github.com/MovingBlocks/Terasology 147a5cc27eaf; Kafka https://github.com/apache/kafka 77ab2ae7098c; Elasticsearch https://github.com/elastic/elasticsearch 8c7a5050a3f3; Cassandra https://github.com/apache/cassandra 4f9c25b38440; Bazel https://github.com/bazelbuild/bazel dbd767eb6f69; Gerrit https://github.com/GerritCodeReview/gerrit c2653fb375ad; JabRef https://github.com/JabRef/jabref 7fab1f1c5468; Signal-Server https://github.com/signalapp/Signal-Server 82ca35c07423.
Not measured (cut for time): LWJGL (generated bindings, little hand-written code), IntelliJ Community.

Table A. Comment-only lines, % of non-blank lines, licence header excluded (sample = files measured; code = code lines in sample). "Impl" = block + line comments.

| Repo | Kind | Sample files | Code lines | Comment-only % | Javadoc % | Impl % (block+line) |
| --- | --- | --- | --- | --- | --- | --- |
| Guava | library | 200 | 32,234 | 35.4 | 30.3 | 5.1 |
| Caffeine | library | 165 | 32,596 | 19.3 | 15.4 | 3.9 |
| Gson | library | 98 | 12,959 | 34.4 | 30.7 | 3.7 |
| Jackson-databind | library | 200 | 35,080 | 37.0 | 25.1 | 11.9 |
| Netty | library | 200 | 22,491 | 22.9 | 18.0 | 4.9 |
| libGDX | game library | 200 | 20,852 | 18.7 | 13.8 | 4.9 |
| jMonkeyEngine | game engine | 200 | 28,862 | 30.0 | 26.7 | 3.3 |
| Minestom | MC server lib | 200 | 11,885 | 20.6 | 18.9 | 1.7 |
| Paper | MC server | 200 | 10,924 | 29.9 | 28.5 | 1.4 |
| Mindustry | game | 200 | 35,602 | 5.9 | 2.5 | 3.3 |
| Terasology | game | 200 | 13,152 | 14.2 | 12.0 | 2.2 |
| Kafka | application | 200 | 26,028 | 22.6 | 18.5 | 4.1 |
| Elasticsearch | application | 200 | 28,789 | 14.2 | 11.0 | 3.2 |
| Cassandra | application | 200 | 27,289 | 18.9 | 15.0 | 4.0 |
| Bazel | application | 200 | 24,506 | 24.9 | 17.1 | 7.9 |
| Gerrit | application | 200 | 21,378 | 11.0 | 7.9 | 3.2 |
| JabRef | application | 200 | 15,559 | 9.4 | 6.6 | 2.8 |
| Signal-Server | application | 200 | 14,398 | 11.2 | 8.5 | 2.6 |

Group medians of the repo values: libraries 34.4% (range 19.3-37.0); engines and server libraries 25.2% (18.7-30.0); the two games 10.0% (5.9-14.2); applications 14.2% (9.4-24.9). Implementation comments: median 3.5% of non-blank lines over all 18 repos, middle half roughly 2.8-4.9%, extremes 1.4% (Paper) and 11.9% (Jackson-databind). Per-file median comment-only share is lower than the pooled value in the apps (Elasticsearch 7.9%, Cassandra 7.5%, Gerrit 8.3%, JabRef 6.0%, Signal 0%) because a few heavily documented files dominate.

Table B. Doc comments on public non-override methods (percent of methods with a doc comment). n = methods in sample.

| Repo | All public (n) | API-exposed (n) | Internal-path public (n) | Short bodies (3 code lines or fewer) | Longer bodies |
| --- | --- | --- | --- | --- | --- |
| Guava | 96.3 (936) | 99.5 (837) | 68.7 (99) | 96.7 | 95.9 |
| Caffeine | 62.8 (745) | 60.0 (522) | 69.5 (223) | 56.6 | 66.1 |
| Gson | 81.5 (384) | 92.8 (276) | 52.8 (108) | 84.3 | 78.9 |
| Jackson-databind | 58.9 (1,512) | 61.7 (1,424) | 13.6 (88) | 50.8 | 64.8 |
| Netty | 77.0 (526) | 80.4 (465) | 50.8 (61) | 69.6 | 83.4 |
| libGDX | 50.6 (1,600) | 52.1 (1,550) | 4.0 (50) | 46.5 | 53.4 |
| jMonkeyEngine | 63.9 (1,475) | 65.8 (1,431) | 0 (44) | 55.6 | 71.8 |
| Minestom | 40.5 (838) | 40.8 (830) | n=8 | 36.7 | 45.6 |
| Paper | 62.1 (741) | 62.5 (736) | n=5 | 50.3 | 74.1 |
| Mindustry | 17.6 (1,048) | 17.9 (1,027) | n=21 | 19.0 | 16.3 |
| Terasology | 27.3 (571) | 29.0 (510) | 13.1 (61) | 23.1 | 31.0 |
| Kafka | 39.4 (1,141) | 41.8 (981) | 25.0 (160) | 28.6 | 50.9 |
| Elasticsearch | 33.9 (825) | 35.2 (785) | 10.0 (40) | 26.0 | 41.7 |
| Cassandra | 30.6 (1,726) | 32.1 (1,590) | 12.5 (136) | 14.2 | 41.3 |
| Bazel | 39.1 (1,413) | 41.9 (1,271) | 14.8 (142) | 40.6 | 37.9 |
| Gerrit | 24.6 (1,001) | 25.0 (983) | n=18 | 23.8 | 24.8 |
| JabRef | 24.4 (664) | 25.7 (631) | n=33 | 12.9 | 35.4 |
| Signal-Server | 19.4 (516) | 19.3 (508) | n=8 | 5.9 | 27.0 |

Reading the table (caution: for application repos "API-exposed" mostly means "public method of a public class", not a published API, because applications have no published API; the library split by path is the only API/internal signal):
- Library API-exposed rate: Guava 99.5%, Gson 92.8%, Netty 80.4%, Jackson 61.7%, Caffeine 60.0%; median 80.4%. Only Guava comes close to 100%, and Caffeine and Jackson, widely used libraries, sit near 60%. Even in published libraries, "every public method documented" is not what professional maintainers do.
- Engines and server libraries: 40.5% (Minestom) to 63.9% (jMonkeyEngine); median of the four 56%. Games: 17.6% (Mindustry) and 27.3% (Terasology).
- Applications: 19-39%, median 31%.
- In internal-path code of libraries the rate is lower in 4 of 5 libraries (Jackson 13.6%, Gson 52.8%, Netty 50.8%) but Caffeine is the exception (69.5% internal vs 60.0% API). The internal sample is small (n of 61-223), so treat as direction only.
- Short bodies are not documented much less than long ones in libraries (Guava 96.7% vs 95.9%), but are documented much less in applications (Cassandra 14.2% vs 41.3%, Signal 5.9% vs 27.0%, JabRef 12.9% vs 35.4%). This matches Google 7.3.1 (optional for simple, obvious members) in application code.

Table C. Size distributions (sample methods; file length over all main files in the repo).

| Repo | Methods | Method span median / P90 / P99 | Code lines median / P90 | % methods over 50 lines (span / code) | File lines median / P90 / P99 | Files over 1000 lines % | Over 2000 lines % | Test-to-main line ratio |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Guava | 3,902 | 4 / 14 / 47 | 3 / 12 | 0.8 / 0.2 | 146 / 743 / 2,040 | 5.0 | 1.1 | 2.2 |
| Caffeine | 3,118 | 5 / 19 / 59 | 5 / 17 | 1.4 / 0.9 | 140 / 594 / 2,185 | 6.0 | 1.8 | 2.5 |
| Gson | 919 | 5 / 28 / 80 | 5 / 24 | 3.6 / 2.1 | 124 / 475 / 1,311 | 4.1 | 1.0 | 1.5 |
| Jackson-databind | 3,677 | 5 / 19 / 67 | 4 / 15 | 2.2 / 1.0 | 148 / 625 / 2,301 | 5.4 | 1.4 | 1.2 |
| Netty | 2,505 | 4 / 16 / 54 | 3 / 14 | 1.2 / 0.8 | 97 / 422 / 1,492 | 2.2 | 0.5 | 0.7 |
| libGDX | 2,160 | 4 / 17 / 72 | 3 / 15 | 1.9 / 1.4 | 95 / 430 / 1,388 | 2.4 | 0.4 | 0.2 |
| jMonkeyEngine | 2,814 | 4 / 21 / 79 | 4 / 17 | 2.1 / 1.5 | 142 / 543 / 1,610 | 3.4 | 0.3 | 0.3 |
| Minestom | 1,197 | 4 / 11 / 41 | 3 / 10 | 0.6 / 0.4 | 40 / 207 / 956 | 1.0 | 0.7 | 0.3 |
| Paper | 1,231 | 4 / 10 / 40 | 3 / 8 | 0.3 / 0.2 | 58 / 203 / 796 | 0.9 | 0.4 | 0.1 |
| Mindustry | 2,106 | 5 / 30 / 141 | 4 / 24 | 5.2 / 3.7 | 91 / 500 / 1,697 | 2.7 | 0.9 | 0.0 |
| Terasology | 1,241 | 4 / 18 / 60 | 4 / 16 | 1.4 / 1.0 | 48 / 199 / 586 | 0.1 | 0.0 | 0.1 |
| Kafka | 2,266 | 5 / 23 / 79 | 4 / 19 | 2.6 / 1.7 | 89 / 384 / 1,633 | 2.3 | 0.6 | 1.4 |
| Elasticsearch | 2,166 | 4 / 24 / 77 | 4 / 20 | 2.6 / 1.9 | 99 / 391 / 1,345 | 2.0 | 0.5 | 1.4 |
| Cassandra | 2,326 | 5 / 19 / 70 | 4 / 15 | 1.5 / 1.0 | 122 / 502 / 1,494 | 2.4 | 0.5 | 1.0 |
| Bazel | 1,894 | 6 / 22 / 87 | 4 / 17 | 2.9 / 1.9 | 100 / 497 / 1,690 | 3.2 | 0.3 | 3.1 |
| Gerrit | 1,408 | 7.5 / 31 / 69 | 6 / 26 | 3.9 / 1.7 | 76 / 310 / 1,391 | 1.5 | 0.4 | 0.2 |
| JabRef | 1,276 | 5 / 21 / 57 | 4 / 18 | 1.6 / 0.7 | 68 / 265 / 835 | 0.5 | 0.0 | 0.6 |
| Signal-Server | 925 | 7 / 28 / 80 | 6 / 21 | 2.8 / 1.1 | 43 / 192 / 826 | 0.5 | 0.1 | 1.0 |

Summary of the size data:
- Median method length: 4-7.5 lines (median of repos 5). Method P90: 10-31 lines (median of repos 20). P99: 40-141 lines (typically 60-80). Share of methods over 50 lines: 0.3-5.2%, median of repos 2.0%. The checklist's "aim for about 10-20 lines" is close to the 90th percentile of professional code: 10% of professional methods are longer than that.
- Files: median 40-148 lines; P90 192-743; P99 586-2,301. Files over 2,000 lines: 0-1.8% of files (median about 0.5%). The checklist's "well under 2000 lines" matches practice: the P99 file in most repos is around 1,400-2,300 lines.
- Test-to-source line ratio (crude): median 0.83 across repos; libraries 0.7-2.5, applications 0.2-3.1, game and engine 0.0-0.3 (Mindustry 0.0, Paper 0.1, Terasology 0.1, libGDX 0.2, jMonkeyEngine 0.3, Minestom 0.3). Professional game and engine code is thinly tested compared with library and server code. Paper's low ratio partly reflects that its test tree is small relative to the Paper-authored patches.

Table D. Language-feature and defensive-code usage, per 1,000 code lines (sample). `var` counts local `var x =` uses; "nullness" counts `@Nullable`, `@NonNull`, `@NotNull`, `@CheckForNull`, `@NullMarked`, `@ParametersAreNonnullByDefault` and similar; "broad catch" counts `catch (Exception e)` and `catch (Throwable t)`; "stream" counts `.stream()`.

| Repo | var | record | sealed | nullness | catch (all) | broad catch | arrow switch cases | instanceof pattern | Optional | stream |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Guava | 0 | 0 | 0.2 | 49.3 | 3.1 | 0.9 | 0 | 0.03 | 0.6 | 0.03 |
| Caffeine | 19.3 | 0 | 0 | 29.1 | 10.0 | 4.9 | 0 | 0.1 | 1.4 | 0.6 |
| Gson | 0 | 0 | 0 | 0.1 | 7.9 | 0.8 | 0 | 0 | 0.2 | 0 |
| Jackson-databind | 0.1 | 0 | 0 | 0 | 3.7 | 1.7 | 0 | 3.0 | 1.5 | 0.2 |
| Netty | 0 | 0 | 0 | 0.3 | 9.7 | 2.8 | 0 | 0 | 0 | 0.7 |
| libGDX | 0 | 0 | 0 | 0 | 4.3 | 1.9 | 0 | 0 | 0 | 0 |
| jMonkeyEngine | 0 | 0 | 0 | 0.3 | 2.8 | 0.7 | 0 | 0 | 0.03 | 0 |
| Minestom | 7.2 | 11.8 | 4.0 | 20.3 | 1.6 | 0.4 | 7.4 | 3.9 | 0 | 0.6 |
| Paper | 0 | 1.1 | 0 | 54.3 | 1.6 | 0.3 | 7.8 | 1.2 | 0.6 | 0.1 |
| Mindustry | 11.9 | 0 | 0 | 6.0 | 3.2 | 2.1 | 2.5 | 3.3 | 0 | 0 |
| Terasology | 0.2 | 0 | 0 | 0.1 | 1.7 | 0.5 | 0 | 0 | 2.1 | 1.1 |
| Kafka | 0.8 | 0.4 | 0.1 | 0 | 5.8 | 1.8 | 1.8 | 0.7 | 6.6 | 4.2 |
| Elasticsearch | 8.7 | 1.7 | 0.1 | 5.6 | 3.7 | 1.6 | 1.1 | 2.1 | 0.1 | 2.6 |
| Cassandra | 0 | 0 | 0.4 | 3.9 | 3.3 | 1.1 | 0 | 0 | 0.1 | 0.8 |
| Bazel | 0.3 | 0.1 | 0.2 | 5.1 | 2.2 | 0.3 | 0.9 | 0.3 | 0 | 0.2 |
| Gerrit | 1.6 | 0.05 | 0.1 | 4.4 | 6.3 | 2.4 | 0.8 | 0.7 | 4.2 | 2.8 |
| JabRef | 0.1 | 1.0 | 0.1 | 10.0 | 8.0 | 0.2 | 6.4 | 2.4 | 11.3 | 4.1 |
| Signal-Server | 0 | 4.0 | 0.1 | 11.7 | 9.3 | 1.3 | 3.7 | 0.9 | 9.3 | 4.7 |

- Broad catches: pooled over the 18 samples there are 2,007 `catch` clauses, of which 675 (33.6%) catch exactly `Exception` or `Throwable` (single-type catch; multi-catch with `Exception` was rare), at 1.6 per 1,000 code lines. Range 0.2 (JabRef) to 4.9 (Caffeine). Professional code, including Google-style libraries, catches `Exception` often. The checklist's "never catch Exception or Throwable except at a top-level boundary" is stricter than any codebase measured.
- Modern language features follow the baseline Java version, not the "professionalism" of the code. Guava, Gson, libGDX, jMonkeyEngine (older baselines) use none; Minestom (Java 25 baseline) has records at 11.8 and arrow-switch at 7.4 per 1,000 lines; Caffeine uses `var` heavily (19.3) and no records.
- Nullness annotations split the field in two. Heavy: Paper 54, Guava 49, Caffeine 29, Minestom 20, Signal 12, JabRef 10. Almost none: Kafka 0, Gson 0.1, libGDX 0, jMonkeyEngine 0.3, Terasology 0.1, Jackson 0, Cassandra 3.9.
- Streams and Optional: the real-time and game code uses them least (Mindustry 0 and 0, libGDX 0 and 0, Minestom 0.6 and 0, jMonkeyEngine 0 and 0.03, Terasology 1.1 and 2.1) while server applications use them most (Kafka 4.2 and 6.6, JabRef 4.1 and 11.3, Signal 4.7 and 9.3). This supports the checklist's "no streams or Optional in tick and render paths" as a real-time practice.

Build enforcement (what I read in build files; HIGH where I read the file, MEDIUM where only a string match in build files). "Fails the build" means the check is wired into the normal build and violations are errors.
- Minestom (https://github.com/Minestom/Minestom `build-src/src/main/kotlin/minestom.style.gradle.kts`, commit 7d56d23776d5; READ): builds on Java 25 by default (`JAVA_VERSION` default "25"); `-Werror` and `-Xlint:all` minus `requires-automatic`, `requires-transitive-automatic`, `exports`, `missing-explicit-ctor`; Error Prone 2.53.0 with about 100 named checks set to ERROR (examples: `MissingCasesInEnumSwitch`, `EmptyCatch`, `FutureReturnValueIgnored`, `UnusedMethod`, `UnusedVariable`, `MissingOverride`, `OperatorPrecedence`, `StringSplitter`, `PatternMatchingInstanceof`, `StatementSwitchToExpressionSwitch`, `WildcardImport`, `AlmostJavadoc`, `InvalidParam`, `InvalidLink`, `MissingSummary`, `EmptyBlockTag`, `LockNotBeforeTry`, `Finalize`, `NullableConstructor`, `FieldMissingNullable`, `ParameterMissingNullable`); it disables `ReferenceEquality`, `ArrayRecordComponent` (both with a TODO), `EnumOrdinal`, `ImmutableEnumChecker`, `FallThrough` (the javac lint covers it). Custom tasks forbid imports of `org.jspecify` and `org.checkerframework` (only JetBrains annotations allowed) and check that test classes are named after their fixture; `check` depends on all three. This is a Minecraft server library, on JDK 25, enforcing strict static analysis and no Javadoc-presence rule (only `MissingSummary` and tag validity).
- Caffeine (https://github.com/ben-manes/caffeine `gradle/plugins/src/main/kotlin/quality/errorprone.caffeine.gradle.kts` and `lifecycle/java-library.caffeine.gradle.kts`, commit a618bb91f12d; READ): Error Prone 2.50.0 via `net.ltgt.errorprone` 5.2.0 plus Picnic Error Prone Support; `-Xlint:all` always, `-Werror` when the build runs on CI with lint enabled; NullAway 0.14.4 with `error()`, `jspecifyMode = true`, `requireExplicitNullMarking { error() }`, `annotatedPackages` including its own packages; the same Gradle tree also has SpotBugs, PMD, JaCoCo, PIT and forbidden-apis plugins (string match only, MEDIUM).
- JabRef (https://github.com/JabRef/jabref `jablib/build.gradle.kts`, `build-logic/.../org.jabref.gradle.check.checkstyle.gradle.kts`, commit 7fab1f1c5468; READ): Checkstyle 10.23.0 on every module; Error Prone with `disableAllChecks = true` and only NullAway enabled, in `warn()` mode, for the package `org.jabref` (an incremental NullAway adoption on a large application); its checkstyle config has `JavadocMethod` with missing param and return tags allowed and no `MissingJavadocMethod` (validity of existing Javadoc only), plus rules for its `///` Markdown Javadoc.
- Kafka (https://github.com/apache/kafka `build.gradle`, `checkstyle/checkstyle.xml`, commit 77ab2ae7098c; READ): `-Xlint:all` minus `serial` and `try` with `-Werror` for `compileJava`; Checkstyle on all modules including tests; Spotless for import order only (`removeUnusedImports` left out on purpose); javadoc runs with `-Werror`. Size and complexity thresholds in its Checkstyle config (with the Checkstyle default in the file's own comments): `MethodLength` max 170, `ParameterNumber` max 13 (default 8), `CyclomaticComplexity` max 16 (default 10), `NPathComplexity` max 500 (default 200), `BooleanExpressionComplexity` max 5 (default 3), `ClassFanOutComplexity` max 55 (default 20), `JavaNCSS` method max 100. These are limits tuned up to the existing code, so they show what a mature Apache project tolerates, not what it wants.
- Elasticsearch (https://github.com/elastic/elasticsearch `build-tools-internal/src/main/resources/checkstyle.xml`, commit 8c7a5050a3f3; READ list of modules): Checkstyle covers line length, unused and star imports, one statement per line, one top-level class, `UpperEll`, `EqualsHashCode`, modifier order, `NeedBraces`, custom checks for hidden fields and string formatting; no Javadoc-presence check; Spotless and forbidden-apis present in 15 and 90 build files (string match, MEDIUM).
- Netty (https://github.com/netty/netty `pom.xml`, commit c1cba1f5445f; READ lines): `maven-checkstyle-plugin` with `failOnViolation=true` and `failsOnError=true`, config `io/netty/checkstyle.xml`; `revapi` API-compatibility checking in 16 files (MEDIUM).
- Paper (https://github.com/PaperMC/Paper `.checkstyle/checkstyle_base.xml`, commit d03ab77e914d; READ): Checkstyle 14.3.0 with many Javadoc format checks; comments in the config say `JavadocType` and `SummaryJavadoc` "checks all, but doesn't require. If we have a doc, it should be valid". `JavadocPackage` is required. This is the closest direct example of the rule "validate Javadoc when present, do not demand it".
- Gson: Spotless with google-java-format wired to `check`, `japicmp` and animal-sniffer present (READ pom lines; MEDIUM on the rest). libGDX: Spotless with an Eclipse formatter file. Cassandra: Checkstyle via its Ant build (string match). Gerrit: Error Prone referenced in 88 build files (Bazel; MEDIUM, enforcement level unread). Signal-Server, Mindustry: no static-analysis plugins found by string search. Guava: Error Prone appears in 10 build files, mostly as annotations; enforcement not confirmed. JMonkeyEngine and Terasology: Checkstyle and SpotBugs strings present, enforcement level unread. Bazel, Terasology, jMonkeyEngine: not read beyond string counts.
- Ratchet: no repo among the 18 uses `ratchetFrom` or a baseline file (string search of Gradle files). Minestom, Caffeine and JabRef each get to strictness by scoping to packages or by per-check severity.

### Inferences
- "Comment-only lines at 19% are a machine tell because mods have 2-10%": does not survive. Libraries range 19-37%, applications 9-25% (Kafka 22.6, Bazel 24.9, Cassandra 18.9), engines 19-30%. What the project should check is the split. In professional code Javadoc is 6-31% of lines but implementation comments (`//`, `/* */`) are 1.4-11.9% with a median of 3.5%. If the project's 19% is mostly Javadoc produced by the "Javadoc every public method" rule, it is ordinary for a library and heavy for a game (games measured 5.9% and 14.2%, applications median 14.2%). If it contains 10% or more implementation comments, it is above 17 of the 18 repos. I did not measure the project, so the split is unknown.
- Mods at 2-10% comment-only lines (earlier pass) are consistent with the two game codebases here (5.9% and 14.2%) and with low-documentation applications (JabRef 9.4%, Signal 11.2%, Gerrit 11.0%). So the earlier mod numbers describe game and application code, not a defect of the mods.
- Published API versus internal and game code: the difference is real. Library public API is documented at a median of 80% (Guava 99.5%); the same libraries' internal public methods and application and game code sit at 4-60% (median of apps 31%, games 18-27%).
- The only professional repo that approaches the checklist's "every public method has Javadoc" is Guava's public API (99.5%), a Google library written under a rule set whose Javadoc requirement has an explicit "simple, obvious" exception.
- Method-length data: 98% of professional methods are 50 lines or shorter; a hard cap near 90 lines would sit above the 99th percentile in 17 of 18 repos (P99 is 40-87 lines; only Mindustry is higher at 141), and a cap of 60-80 above it in about half. A cap near 20 lines would flag about 10% of professional methods.

### Gaps
- LWJGL and IntelliJ Community were not measured. Paper's vanilla server code is not in the repository.
- The API/internal split is by path and visibility, an approximation: e.g. package-private-looking public methods in `impl` packages, or `@ApiStatus.Internal` annotated types, are not distinguished; Gerrit's and Netty's package conventions are only partly captured.
- Test ratio is by directory name and raw lines (see error above). Enforcement for Gerrit, Guava, Bazel, JMonkeyEngine, Terasology and Cassandra is known only by string match.
- No file-level mutation or coverage data were collected.

---

## 3. Software-engineering research on what predicts maintainability and defects

### Takeaway
The evidence is thin for any numeric size or complexity threshold and for comment density; what has measured support is that size confounds most metrics, that cognitive complexity tracks reading time but not clearly correctness, that static-analysis findings shown at compile time or in review get acted on while dashboards do not, that review is mostly about understanding, and that coverage is a weak quality target. All findings in this section come from a sub-agent unless marked READ.

### Cited Findings
Size and complexity (SUB):
- El Emam et al., IEEE TSE 27(7), 2001: once class size is controlled, the apparent validity of OO metrics "largely disappears" (strong size confounding). Seen in an abstract only. MEDIUM. https://doi.org/10.1109/32.935855
- Landman, Serebrenik, Vinju (ICSME 2014; JSEP 2016): 17.8M Java methods in about 13K projects; the correlation of cyclomatic complexity with SLOC per method is only moderate, and rises with aggregation. Coefficient not retrieved. MEDIUM-HIGH on direction. https://ir.cwi.nl/pub/22662/
- Sonar's cognitive complexity white paper (SUB read, https://www.sonarsource.com/docs/CognitiveComplexity.pdf): a design with "human judgment" for increments (nesting adds, shorthand does not); the paper itself reports no empirical validation. The default threshold of 15 for rule S3776 could not be confirmed from Sonar's now login-only rule pages (UNVERIFIED).
- Muñoz Barón, Wyrich, Wagner, ESEM 2020 (SUB read; https://arxiv.org/pdf/2007.12520): a meta-analysis over 24,000 evaluations pooled from existing studies. Cognitive complexity versus comprehension time r = +0.54 (95% CI 0.24-0.75, 9 studies, 327 snippets, I-squared 85%); versus subjective ratings r = -0.29 (4 studies); versus correctness r = -0.13, which the authors read as little to no support. HIGH.
- Scalabrino et al., TSE 2019 (SUB read; https://www.cs.wm.edu/~denys/pubs/TSE'19-Understandability.pdf): 121 metrics, 63 participants, 444 evaluations; no single metric correlated significantly with perceived or actual understandability (a negative result). HIGH.
- Hofmeister, Siegmund, Holt, SANER 2017 (SUB): 72 professional C# developers found defects faster with full-word identifiers than with letters or abbreviations. MEDIUM-HIGH. The "about 20% faster" figure is UNVERIFIED.
- Sonar's default quality gate on new code (SUB; https://docs.sonarsource.com/sonarqube-server/quality-standards-administration/managing-quality-gates/introduction-to-quality-gates): at least 80% coverage, at most 3% duplicated lines, no new issues. A policy default, no empirical derivation found.

Duplication (SUB):
- Juergens et al., ICSE 2009 (https://arxiv.org/abs/1701.05472): what they measured was inconsistent edits to clones, with faults found in 3-23% of the inconsistent clones depending on the system (figure UNVERIFIED in the paper itself). MEDIUM.
- Rahman, Bird, Devanbu, MSR 2010 (https://www.microsoft.com/en-us/research/wp-content/uploads/2016/02/rahman2010cws.pdf): most bugs are not significantly associated with clones; clones may be less defect-prone than non-cloned code. HIGH on the abstract.
- Net: clones are not a general defect predictor in the studies found; the risk is in forgotten inconsistent changes.

Comments (SUB):
- Tan et al., iComment, SOSP 2007 (https://www.cs.purdue.edu/homes/lintan/publications/icomment_sosp07.pdf): 60 comment-code inconsistencies found in Linux, Mozilla, Wine, Apache, of which 33 were bugs and 27 bad comments. HIGH on the figures from the abstract.
- Radmanesh et al. 2024 (https://arxiv.org/abs/2409.10781): inconsistent code-comment changes are about 1.5 times as likely to introduce bugs; labels come from an LLM, so MEDIUM.
- Steidl, Hummel, Juergens, ICPC 2013 (https://teamscale.com/hubfs/26978363/Publications/2013-quality-analysis-of-source-code-comments.pdf): a model that flags trivial comments using comment-to-name coherence; validated by a 16-developer survey where nine of ten flagged examples were judged trivial. It is a comment quality model; it does not link comments to defects. HIGH.
- Comment density versus defects: results conflict. Aman et al. report modules with more comments than expected are 1.6-2.8 times as often faulty (read as comments marking hard code; UNVERIFIED snippets); one metrics study reports r = -0.42 between comment ratio and fault-proneness (https://arxiv.org/pdf/2310.03673, UNVERIFIED). No solid evidence that comment density reduces defects.

Static analysis (SUB read):
- Sadowski et al., "Lessons from Building Static Analysis Tools at Google", CACM 2018 (https://6826.csail.mit.edu/2020/papers/google-analysis-cacm.pdf): a nightly FindBugs dashboard "saw little use"; of 3,954 warnings triaged in "fixit" week, 44% led to a filed bug and 16% were fixed; in a developer survey 74% of compile-time findings were "real problems" versus 21% of findings in checked-in code; compile-time checks must have essentially no false positives, review-time checks may have up to 10% "effective" false positives. HIGH (the 57% fix-suggestion figure is LOW and not used).
- Johnson et al., ICSE 2013 (https://research.google/pubs/why-dont-software-developers-use-static-analysis-tools-to-find-bugs/): 20 developer interviews; barriers were false positives and how warnings are presented. MEDIUM (abstract level).
- Facebook, "Scaling static analyses" CACM 2019 (SUB, summary only; https://cacm.acm.org/magazines/2019/8/238344-scaling-static-analyses-at-facebook/pdf): diff-time deployment had a 70% fix rate versus 0% for an offline bug list (anecdote). UNVERIFIED.

Code review (SUB read unless marked):
- Bacchelli and Bird, ICSE 2013 (https://web.eecs.umich.edu/~weimerw/2018-481/readings/codereview.pdf): at Microsoft, of 570 classified review comments 29% were code improvements and 14% were defect related; finding defects was the top stated motivation, but understanding the change was the key need. HIGH.
- Sadowski et al., "Modern Code Review: A Case Study at Google", ICSE-SEIP 2018 (https://sback.it/publications/icse2018seip.pdf): median change size 24 lines; over 10% of changes touch one line; median one reviewer; reviews mainly address understandability and maintainability. HIGH.
- SmartBear/Cisco: review 200-400 lines at a time, under 500 lines per hour (https://smartbear.com/learn/code-review/best-practices-for-peer-code-review/). A vendor article about one Cisco team's observational data. MEDIUM-LOW.
- Google's guide gives "1000 lines is usually too large" (READ, link in Q1). Policy.

Testing (SUB read):
- Petrovic, Ivankovic, Fraser, Just, ICSE 2021 (https://arxiv.org/pdf/2103.07189): at Google about 15M mutants over six years; exposure to mutants correlated with more test hunks per file (Spearman 0.9) and fewer surviving mutants; mutants were coupled to 70% of 1,502 high-priority bugs. Observational; HIGH for the measurement, MEDIUM for causality.
- Inozemtseva and Holmes, ICSE 2014 (https://cs.ubc.ca/~rtholmes/papers/icse_2014_inozemtseva.pdf): 31,000 test suites over five Java systems: correlation between coverage and effectiveness is low to moderate once suite size is controlled. HIGH.

### Inferences
- Measured and usable: (a) size is a confounder, so a method-length cap is a reasonable proxy but does not by itself predict defects; (b) nesting-aware complexity tracks reading time, supporting a nesting and complexity cap over a raw line cap; (c) enforcement at compile time or in review beats a dashboard or advice, which supports putting rules in the build rather than in prompt text; (d) review exists mostly to build understanding, so a rule is worth its prompt text only if it prevents something a reviewer would otherwise have to catch.
- Not supported: any specific numeric threshold (15, 50 lines, 80% coverage), and comment density as a quality or defect predictor.
- Out-of-date comments sit next to real bugs (iComment, Radmanesh), which is a reason to prefer fewer comments that say why, and to validate Javadoc mechanically (doclint).

### Gaps
- No study on Javadoc or API documentation usefulness was found.
- Several primary pages returned 403 or 404 for the sub-agent (Wen et al. 2019, ACM pages, the Google mutation research page, Sonar rule pages). The Tricorder ICSE paper numbers were not read.
- Error Prone's own "near-zero false-positive" design statement was not fetched; only the CACM paper's statement (compile-time checks need essentially no false positives) is cited.

---

## 4. How AI-written code differs measurably from human code (2023-2026)

### Takeaway
Measured differences are weaker and more model-specific than folklore. Comment density varies about four-fold between models (Claude 3.7 Sonnet 16.4% vs GPT-4o 4.4%), so "high comment density" is a per-model habit, not a universal tell; detectors that work rely mainly on token predictability, not on comments; people cannot reliably tell AI code from human code at function level (about 50%); and evidence that tools in the loop beat prompt rules is indirect. Everything in this section is SUB unless marked READ.

### Cited Findings
Comment density and style:
- Sonar, "Coding Personalities of Leading LLMs" (READ by me; https://www.sonarsource.com/blog/llm-coding-personality-traits/; vendor data): 4,442 identical programming tasks (Sonar's study; the underlying Sabra et al. paper is Java); comment density Claude 3.7 Sonnet 16.4% (highest), GPT-4o 4.4%; lines of code for the same tasks Claude Sonnet 4 370,816 vs OpenCoder-8B 120,288; cognitive complexity 47,649 vs 13,965; Claude Sonnet 4 "consistently attempts to implement sophisticated safeguards and error handling" (no numeric defensive-code metric). HIGH that figures are as reported; vendor source; the page does not name a language.
- Zero-shot detection paper (https://arxiv.org/html/2506.06069): comment-to-code ratio plots on APPS for human and three LLMs; the text gives no numbers or direction. UNVERIFIED for direction.
- SemEval-2026 Task 13 system (https://neurips.cc/virtual/2026/157911): a depth-2 decision tree using only comment ratio and verb-in-comment ratio reached macro-F1 67.35; pretrained encoders dropped under distribution shift while comment features stayed useful. MEDIUM; abstract level.
- CodeGPTSensor (https://arxiv.org/html/2411.04704v1): ChatGPT function names reuse docstring words and are longer; variables more "meaningful"; code simpler (fewer lines, lower cyclomatic complexity), smaller vocabulary; output often carries explanatory text and placeholder comments. HIGH for gpt-3.5 in 2023; LOW for today's agentic models.
- No measured study of redundant "what" comments versus "why" comments in LLM code against human code was found by the sub-agent. A real gap.

Duplication and churn (vendor data, SUB):
- GitClear 2025 (http://www.gitclear.com/ai_assistant_code_quality_2025_research): 211M changed lines 2020-2024; copy/pasted lines 8.3% to 12.3% (2021 to 2024); moved (refactored) lines from about 25% to under 10%. No method for identifying AI authorship stated; time trend across all code; GitClear sells review analytics. The 2026 report (http://www.gitclear.com/the_ai_code_quality_maintainability_gap): 623M changes; block duplication per million changed lines +81%; "error-masking constructs" +47% (undefined). Neither has a comment metric. MEDIUM-LOW that the changes are caused by AI.

Smells and agent PRs:
- Paul, Zhu, Bayley, "Investigating the Smells of LLM Generated Code" (https://arxiv.org/abs/2510.03029; abstract only): in Java, four LLMs had 63.34% more code smells than professional reference solutions on average; the gap is bigger on complex tasks. MEDIUM.
- "Is LLM-Generated Code More Maintainable & Reliable than Human-Written Code?" (https://arxiv.org/html/2508.00700v1): Python on APPS with GPT-4o; fewer bugs, mixed smells (odds ratio 3.57 introductory versus 0.67 competition level). MEDIUM, small sample.
- AIDev dataset (https://arxiv.org/html/2602.09185v1): 932,791 agent PRs; in the over-500-star subset humans were accepted 76.8% against Claude Code 52.5% and Codex 65.3% (https://arxiv.org/html/2507.15003v1); in one rejection analysis (https://arxiv.org/html/2602.04226v1) "Too large", "No added value" appear only in agent PRs. The papers do not analyse duplication or style. MEDIUM.

Detectors:
- Shi et al., "Between Lines of Code", ICSE 2025 (https://arxiv.org/html/2401.06461v5): Python, CodeLlama-7B; mean log-likelihood machine versus human at temperature 0.2 is -1.503 vs -3.028 for comment tokens and -1.131 vs -2.740 for whitespace tokens; machine code is shorter and more predictable; DetectCodeGPT mean AUROC 0.8308. This shows machine comments and whitespace are more predictable, not that machine code has more comments. HIGH on numbers; small models, Python only.
- HMCorp / CodeGPTSensor (https://arxiv.org/html/2411.04704v1): fine-tuned detectors 0.992 (Python) and 0.967 (Java) accuracy; zero-shot and commercial detectors near chance (0.48-0.55); removing comments barely changed CodeGPTSensor (0.973 and 0.964); 44 professional developers scored about 50% at telling ChatGPT from human code. HIGH, gpt-3.5 and function-level only.
- Detectors collapse under distribution shift (https://arxiv.org/html/2602.02079v1: macro-F1 0.21 for unseen domain and language) and "humanised" rewrites fool untrained detectors (https://arxiv.org/html/2507.10583v3). MEDIUM-HIGH.

What maintainers name:
- Linux kernel coding-assistant policy (https://docs.kernel.org/process/coding-assistants.html), Ghostty (https://raw.githubusercontent.com/ghostty-org/ghostty/main/AI_POLICY.md), curl (https://daniel.haxx.se/blog/2025/07/14/death-by-a-thousand-s), Gentoo and NetBSD (https://www.theregister.com/2024/05/18/distros_ai_code/): they name process costs (unverified reports, review burden, accountability, copyright), not code style. The sub-agent found no credible maintainer source listing "too many comments" as the tell. MEDIUM.

What improves agent code:
- "Evaluating AGENTS.md" (https://arxiv.org/html/2602.11988): LLM-generated context files changed task success by -0.5% to -2% (not significant) and raised cost about 20-23%; developer-written files +2.4% (not significant) at up to +19% cost; authors advise keeping human files to non-obvious conventions. Test-based success, not style. HIGH on numbers.
- Lulla et al. (https://arxiv.org/html/2601.20404): with AGENTS.md median runtime -28.64% and output tokens -20.08% over 124 PRs; quality not measured. MEDIUM.
- Blyth et al. (https://arxiv.org/html/2508.14419v1): GPT-4o with Bandit and Pylint feedback loops cut readability and convention issues from 84-87% of snippets to 11-33%, and security issues from 43-45% to 13-15%. Not compared with prompt-rule conditions. HIGH that linters in the loop reduce flagged issues; LOW that they beat rules.
- Instruction-following degrades with many rules (IFScale, https://arxiv.org/abs/2507.11538: best frontier models about 68% at 500 simultaneous instructions; keyword task, not code); Anthropic's own guidance says to keep `CLAUDE.md` short and that hooks are deterministic where instructions are followed "most of the time" (https://code.claude.com/docs/en/best-practices; vendor opinion).

### Inferences
- Ranked properties that make code look machine-written (strongest evidence first): (1) low token-level perplexity, especially in comments and whitespace (replicated, but needs a model, not visible to a reader); (2) simple functions with a narrow vocabulary and long, docstring-echoing names (MEDIUM); (3) larger changes, more duplication and less refactoring in agent work (vendor trends and small samples); (4) defensive and safeguard-heavy code in some models (Sonar; no numbers); (5) comment density, but only as a per-model habit (16.4% vs 4.4% across two models).
- "19% comment lines is a machine tell" is not supported by this literature. The project-specific signal that would be a tell is trivial restating comments, which no study measured. The Steidl method (Q3) can measure trivial comments mechanically.
- No study shows that long rule files improve code style; the two direct tests found no significant gain and extra cost. Enforcing by tool is the approach with measurable effect in the loop (Blyth) and with the Google and Facebook enforcement results (Q3).

### Gaps
- No measurement of agent-written code's "what" versus "why" comment mix; no measurement of agent PR comment density; no evidence on identifier-renaming evasion. Cotroneo et al. (https://arxiv.org/pdf/2508.21634), Whodunit and CodeMirage numbers were not read.

---

## 5. Which rules can be enforced by tool with zero prompt text (JDK 25, multi-module Gradle)

### Takeaway
Formatting, imports, braces, naming case, equals/hashCode, empty catch, switch exhaustiveness, `@Override`, lint, javadoc validity, nullness inside chosen packages and package-dependency rules can all be enforced mechanically on JDK 25 today, and a live Minecraft-library build (Minestom) already does most of it at ERROR level. Only Spotless and ArchUnit have a real baseline; the others ratchet by per-check severity, per-package scope, or a diff filter.

### Cited Findings
Versions were read from GitHub release pages with `gh api` on 2026-12-01 by me (google-java-format v2.0.0 2026-10-30; Checkstyle 14.5.0 2026-11-29; Error Prone v2.53.0 2026-11-18; NullAway v0.14.4 2026-11-16) or by the sub-agent (others, SUB). Gradle 9.1+ is needed to run on Java 25 (SUB; https://docs.gradle.org/current/userguide/compatibility.html).
- Spotless with google-java-format (Gradle plugin 8.12.0, 2026-11-21, SUB). google-java-format 1.34.0 added Java 25 syntax (SUB, MEDIUM), and v2.0.0 is the latest (READ release tag; I did not confirm a "JDK 25 supported" sentence). v2.0.0 is described as a new layout engine that reformats more code, with a `--cleanup` pass on by default; Spotless exposes `cleanup(false)` and `maxLineLength` (SUB; https://github.com/diffplug/spotless/blob/main/plugin-gradle/README.md). Ratchet: `ratchetFrom 'origin/<branch>'` formats only files changed since that ref; CI shallow clones need `git fetch origin <branch>` first (SUB, HIGH). `aosp()` gives 4-space indent and 100 columns. False positives: none (a formatter). Setup effort S.
- Checkstyle 14.5.0 (READ release date; SUB for the rest). Checkstyle 14.x parses all Java 25 features and needs JRE 21+ (https://checkstyle.org/index.html, SUB HIGH). Gradle's built-in default Checkstyle is old (10.24.0), so set `toolVersion`. Checks (https://checkstyle.org/checks.html): `MethodLength`, `ParameterNumber`, `FileLength`, `CyclomaticComplexity`, `NPathComplexity`, `ClassFanOutComplexity`, `MagicNumber`, `EmptyCatchBlock`, `IllegalCatch`, `IllegalThrows`, `MissingJavadocMethod` (properties `scope`, `excludeScope`, `minLineCount`, `allowedAnnotations` default `Override`, `allowMissingPropertyJavadoc`; https://checkstyle.org/checks/javadoc/missingjavadocmethod.html). `maxWarnings = 0` makes warnings fail the build. No native baseline; per-file or per-path `suppressions.xml` is the usual route. `MagicNumber` is noisy in Minecraft code. Effort M.
- Error Prone 2.53.0 (READ date) with Gradle plugin `net.ltgt.errorprone` 5.2.0 (SUB; also read in Caffeine's version catalog). JDK 25: Error Prone's CI matrix includes JDK 25 and 2.42.0 (2025-09-17) added a javac API fix (SUB, MEDIUM, no explicit "supported" sentence); in practice Minestom builds with 2.53.0 on a Java 25 toolchain (READ above), which is the strongest confirmation I have. Needs JDK 21+ since 2.43.0. The Gradle plugin adds the required `--add-exports/--add-opens` automatically through a forked compiler, unless a custom `javaHome` or `executable` is configured on the compile task, where it skips (SUB; https://github.com/tbroyer/gradle-errorprone-plugin). Per-check severity API: `error()`, `warn()`, `disable()`, `excludedPaths`, `disableWarningsInGeneratedCode`. No changed-files mode. Effort M.
  - Already ERROR by default (SUB, https://errorprone.info/bugpatterns): `ReturnValueIgnored`, `EqualsHashCode`, `InfiniteRecursion`, `SelfAssignment`, `SelfEquals`, `MissingSuperCall`.
  - Worth promoting to ERROR (names confirmed present because Minestom sets them in a real build, READ): `MissingCasesInEnumSwitch`, `EmptyCatch`, `FutureReturnValueIgnored`, `MissingOverride`, `OperatorPrecedence`, `StringSplitter`, `DefaultCharset`, `Finalize`, `BadInstanceof`, `NonOverridingEquals`, `MutablePublicArray`, `NarrowingCompoundAssignment`, `LockNotBeforeTry`, `ClassInitializationDeadlock`, `AssignmentExpression`, `JdkObsolete`, `NullableConstructor`, `FieldMissingNullable`, `ParameterMissingNullable`, `NullableOptional`, `WildcardImport`, `MissingSummary`, `InvalidParam`, `InvalidLink`, `EmptyBlockTag`, `AlmostJavadoc`.
  - Others from the sub-agent's list, not set in Minestom (names not re-verified by me): `CatchAndPrintStackTrace`, `InconsistentCapitalization`, `ReferenceEquality` (Minestom disables it as a TODO), `ClassCanBeStatic`, `FallThrough` (Minestom relies on the javac lint instead).
  - `UnusedVariable` and `UnusedMethod` false-fire on reflection, mixin and event-bus handlers (SUB); Minestom runs both as ERROR in a library without such patterns. For a mod with Mixin and event subscribers they need exclusions. MEDIUM.
- NullAway 0.14.4 (READ date) with JSpecify 1.0.1 and Gradle plugin `net.ltgt.nullaway` 3.3.0 (also read in Caffeine's catalog). CI on JDK 25; JSpecify mode needs javac 22+ to read type-use annotations from bytecode; JDK 17/21 need `-XDaddTypeAnnotationsToSymbol=true` (SUB; https://github.com/uber/NullAway/wiki/JSpecify-Support). Requires Error Prone 2.36+. Scope is exactly one of `AnnotatedPackages` or `OnlyNullMarked`; unannotated third-party code is treated optimistically, so Minecraft calls such as `getBlockEntity()` are NOT checked unless modelled (SUB; https://github.com/uber/NullAway/wiki/Configuration). Uber's published overhead is about 10% build time (https://www.uber.com/blog/nullaway/) and 1.15x versus 2.8-5.1x for comparable tools (https://arxiv.org/abs/1907.02127); the same paper found 64% of remaining production NPEs came from unchecked library code. Adoption can be incremental by package (JabRef: NullAway in warn mode for `org.jabref` only, READ above). Effort M (annotating).
- PMD 7.30.0 supports Java 25 since 7.16.0 (SUB; https://github.com/pmd/pmd/releases); no baseline mechanism in PMD 7 (SUB, MEDIUM); false positives medium-high with broad rulesets. CPD for duplication: Gradle's `pmd` plugin does not include it; third-party `de.aaschmid.cpd` 3.5 needs PMD 7.4+ (SUB; https://github.com/aaschmid/gradle-cpd-plugin); `minimum-tokens` has no documented default (examples use 100). Given Q3's duplication evidence, CPD is low priority.
- SpotBugs 4.10.5 and Gradle plugin 6.5.15 with Java 25 changelog entries (SUB, MEDIUM, not mapped to versions); medium false-positive reputation; overlaps Error Prone and NullAway.
- ArchUnit 1.5.1 supports Java 25 class files since 1.4.1 (SUB, HIGH; https://github.com/TNG/ArchUnit/releases). Rules: `slices().matching(...).should().beFreeOfCycles()`; `noClasses().that().resideInAPackage("..common..").should().dependOnClassesThat().resideInAPackage("..client..")`; `FreezingArchRule.freeze(rule)` stores current violations and fails only on new ones, the one true baseline besides Spotless (https://www.archunit.org/userguide/html/000_Index.html). No false positives by design. Effort S-M.
- `javac -Xlint:all -Werror` on JDK 25 (SUB; https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html). New in recent JDKs: `dangling-doc-comments`, `lossy-conversions`, `this-escape`, `identity`. Noisy for a mod: `serial`, `this-escape`, `processing`, `try`, `classfile`, `options`. Real configurations: Minestom `-Xlint:all` minus four module keys with `-Werror`; Kafka `-Xlint:all,-serial,-try` with `-Werror` for `compileJava`; Caffeine `-Xlint:all` with `-Werror` on CI (all READ). Introduce `-Werror` last: it also fails on Error Prone warnings. Effort S.
- doclint (SUB; javac man page): off by default; groups accessibility, html, missing, reference, syntax; `-Xdoclint/package:` scopes by package; it can only validate existing comments, and "require Javadoc" is better done with Checkstyle `MissingJavadocMethod` because that has `scope`, `minLineCount` and `allowedAnnotations`.
- JaCoCo 0.8.16 (Java 25 support since 0.8.14) with `jacocoTestCoverageVerification` thresholds; PIT 1.30.2; both SUB; PIT is high cost and a poor fit for game-bootstrapped tests. Coverage is a weak target (Q3).
- OpenRewrite 8.122.0 for one-time mechanical fixes; Java 25 support and the licence of its static-analysis recipes not verified (SUB, UNVERIFIED).
- How others phase checks in: Picnic enabled Error Prone on 2 million lines in 50+ repositories by first taking a baseline, then rolling checks out in many small PRs (a 3,000-line PR was judged too big) with a zero-false-positive goal per check, 37,000 lines rewritten (https://jobs.picnic.app/en/blogs/picnic-loves-error-prone-producing-high-quality-and-consistent-java-code; SUB read, HIGH). Google applied the "no false positives at compile time" rule (Q3).

Summary table (setup effort S small, M medium, L large; JDK 25 status as established above):

| Tool | Rule classes it can enforce | JDK 25 | Effort | False-positive risk | Ratchet |
| --- | --- | --- | --- | --- | --- |
| Spotless + google-java-format (AOSP) | indentation, wrapping, braces layout, import order and unused imports, modifier order, spacing | likely; no explicit sentence (MEDIUM) | S | none | yes, `ratchetFrom` |
| Checkstyle 14.5 | naming case, braces, one statement per line, star imports, `UpperEll`, array style, method/file length, parameter count, complexity, `IllegalCatch`, `IllegalThrows`, empty catch, Javadoc presence by scope, TODO format | yes (HIGH) | M | low, `MagicNumber` noisy | suppressions only |
| Error Prone 2.53 | the check list above | yes in practice (Minestom, MEDIUM-HIGH) | M | low for chosen checks; `UnusedMethod/Variable` medium | per-check severity, `excludedPaths` |
| NullAway 0.14.4 + JSpecify | nullness in own packages | yes (HIGH) | M | low; JSpecify mode medium | by package |
| ArchUnit 1.5.1 | package cycles, common-vs-client dependency, forbidden APIs | yes (HIGH) | S-M | none | `FreezingArchRule` |
| javac lint + `-Werror` | rawtypes, unchecked, fallthrough, removal, deprecation, varargs, text-blocks, `this-escape` | yes | S | low after excluding noisy keys | per-key |
| doclint | Javadoc syntax, html, references; missing comments by access and package | yes | S | low | by package filter |
| PMD / CPD | duplication, misc | yes | M | medium-high | none |
| SpotBugs | bytecode bug patterns | MEDIUM | M | medium | filter files (UNVERIFIED) |
| JaCoCo / PIT | coverage / mutation thresholds | yes / MEDIUM | S / L | low | global |

### Inferences
- The best zero-prompt candidates are: Spotless (with `ratchetFrom`), `-Xlint` plus `-Werror` (last), an Error Prone ERROR list started from the names Minestom proves out, NullAway on the mod's own packages (JabRef's warn-mode start), ArchUnit for the package rules, and Checkstyle for the few things Error Prone and javac do not cover (naming case, method and parameter limits, Javadoc presence by scope, `IllegalCatch`/`IllegalThrows`).
- The earlier conclusion (c) "Error Prone / NullAway / Checkstyle are low priority because no mod uses them" does not survive. Professional Java projects of every kind in the sample use at least one of them in the build (Minestom, Caffeine, JabRef, Kafka, Netty, Paper, Elasticsearch), and the Google evidence in Q3 says the delivery point (compile or review time) is what makes static analysis work. That mods do not use them is a statement about hobbyist practice.
- Prompt text is the weakest enforcement channel (Q4), so any rule in the checklist that one of these tools can check should leave the prompt and enter the build.
- Caveat on what I did not do: I did not run any of these tools against Nublar; an Error Prone or NullAway adoption on Mojang-mapped code and Mixin classes may need exclusions I could not test.

### Gaps
- Error Prone has no explicit "JDK 25 supported" statement in what was read. SpotBugs baseline support, the exact SpotBugs JDK 25 release, OpenRewrite Java 25 support and licence, the `net.ltgt.nullaway` extension property names beyond what Caffeine uses, and Mojang's own nullness annotation coverage are UNVERIFIED.
- The Checkstyle suggested thresholds in the sub-agent report were its own and are not used here.
- Spotless 8.12.0 and Gradle 9.9.3 version numbers are from the sub-agent (SUB).
- Forbidden-apis and `ForbiddenImports`-style plugin support on JDK 25 was not checked (Elasticsearch and Caffeine use forbidden-apis, string match only).

---

## 6. Verdict for each rule class of `docs/java-best-practices.md`

Legend: KEEP = keep as a written rule; TOOL = enforce by tool and remove from the prompt; DROP = a strong model does this unprompted, remove; CHANGE = rewrite as stated. Evidence references point to Q1-Q5. Written rules should be project-specific traps a model cannot know; the measured evidence (Q4) says a long rule file costs adherence and cost without a proven gain.

| Checklist section | Rule class | Verdict | Evidence and how |
| --- | --- | --- | --- |
| Precedence | Local code beats external guides; "does its best" on touched code only | KEEP (one line each) | Google review guide: style outside the guide is a "Nit:" (Q1). TOOL support: Spotless `ratchetFrom` implements "do not reformat untouched code" (Q5). |
| Conflicts table | Indent 4, 100 columns, continuation, locals near first use, TODO format | TOOL | Spotless `aosp()` (4 spaces, 100) and Checkstyle `TodoComment`; Google 4.4, 4.8.2.2 (Q1). Remove from prompt after the formatter lands; keep only "no header comment" if no tool. |
| Conflicts table | "Javadoc on simple getters: required" | CHANGE | Contradicts Google 7.3.1 (optional for simple, obvious members) and measured practice (Q1, Q2). See the Javadoc rows below. |
| Deliberate deviations | No finalizers, no wildcard imports | TOOL | Error Prone `Finalize`, `WildcardImport` at ERROR (Minestom, Q2/Q5). |
| Deliberate deviations | No streams, boxing, varargs, `Optional` in tick and render paths | KEEP | Real-time code in the sample uses streams and Optional least (Mindustry 0/0, libGDX 0/0, Q2 Table D). Project-specific; cannot be tooled generically. |
| Formatting | One statement and one variable per line, braces everywhere, K&R, wrapping, spaces, blank lines | TOOL | google-java-format/Spotless plus Checkstyle `NeedBraces`, `OneStatementPerLine`; Elasticsearch enforces the same via Checkstyle (Q2). |
| Formatting | No wildcard imports, import order, `L` suffix, modifier order, array brackets on the type | TOOL | Checkstyle `AvoidStarImport`, `UpperEll`, `ModifierOrder`, `ArrayTypeStyle`; Elasticsearch config (Q2). |
| Formatting | Underscores in numeric literals of 5 or more digits | DROP | No tool or source requires it; no measured benefit. |
| Naming | Casing of classes, methods, fields, constants, packages | TOOL | Checkstyle naming checks; Google section 5 (Q1). |
| Naming | Verb methods, `isX/hasX`, `toX/asX`, factory names, descriptive names, no prefixes | DROP | Models do this unprompted; Google 5.1 and rules "that pull their weight" argument (Q1). |
| Naming | Put the unit in the name (`delayTicks`) | KEEP | Project-specific, short. |
| Files and class layout | One top-level class per file; files under 2000 lines | TOOL | Checkstyle `OneTopLevelClass`, `FileLength` max 2000; measured: 0-1.8% of files exceed 2000 lines (Q2 Table C). |
| Files and class layout | Member ordering rules | DROP | No measured value; Checkstyle `DeclarationOrder` is noisy. |
| Comments and Javadoc | Javadoc on every public type, public non-override method and protected member | CHANGE | Require Javadoc on public types and on public or protected methods that have non-obvious behaviour, preconditions, side effects, threading, or units, in chosen packages (data formats, registries, anything an addon or another module calls). Waive for overrides, simple getters, record accessors, private code. Basis: Google 7.3/7.3.1 (Q1); measured API doc rates 52-99% and internal and application 4-40% (Q2). Enforce presence by Checkstyle `MissingJavadocMethod` with `scope`, `minLineCount` and `allowMissingPropertyJavadoc` per package. |
| Comments and Javadoc | Summary fragment form, tag order, `{@code}`, `<p>`, no empty tags | TOOL | Checkstyle `SummaryJavadoc`, `JavadocParagraph`, `AtclauseOrder`, `NonEmptyAtclauseDescription`; Error Prone `MissingSummary`, `InvalidParam`, `InvalidLink`, `EmptyBlockTag` (Minestom, Q2); doclint. Paper validates Javadoc when present and does not require it (Q2). |
| Comments and Javadoc | Document every exception, `@param <T>`, `@implSpec` | CHANGE | Keep one line: document non-obvious contract (preconditions, side effects, thread affinity). Google ch. 10 says "Returns:" boilerplate is not required (Q1). |
| Comments and Javadoc | Implementation comments explain why not what | KEEP (one line) | Google review guide, OpenJDK style draft, Google ch. 8; research: out-of-date comments sit next to bugs (Q1, Q3). Professional implementation comment density is a median 3.5% of lines (Q2). Add a mechanical check for trivial restating comments if wanted (Steidl). |
| Classes and objects | Minimise accessibility, `final` fields, immutability, defensive copies | DROP (shorten to one line) | A strong model applies EJ 15-17 unprompted; Error Prone `MutablePublicArray` covers the array case (Q5). Keep the Minecraft-specific copies (`ItemStack.copy()`, `BlockPos.immutable()`). |
| Classes and objects | `equals`/`hashCode` pairing, no `Cloneable`, no `Serializable`, no finalizers, `AutoCloseable` | TOOL | Error Prone `EqualsHashCode` (default ERROR), `Finalize`; javac `-Xlint:serial,removal`; Checkstyle `EqualsHashCode` (Q5). |
| Classes and objects | Composition over inheritance, sealed interface for kinds, builder at 4+ parameters, singleton as enum, utility class form | DROP | Judgment rules that models apply from training; Checkstyle `HideUtilityClassConstructor` and `FinalClass` cover the mechanical ones. |
| Classes and objects | Never call an overridable method from a constructor; Minecraft `defineSynchedData` and `registerGoals` run before subclass fields are set | KEEP the Minecraft-specific sentence; TOOL the generic part | javac `-Xlint:this-escape` flags the generic case but is noisy (Q5); the Minecraft ordering trap is not in any source. |
| Classes and objects | `ordinal()` never used for values; `EnumMap`, `EnumSet` | TOOL or DROP | Error Prone `EnumOrdinal` exists but Minestom disables it (Q2); low value as prompt text. |
| Methods | "About 10-20 lines" | CHANGE | 10-20 lines is the 90th percentile of professional code (Q2 Table C). Use a tool limit with headroom: Checkstyle `MethodLength` about 60-80 on new code (98% of professional methods fit in 50) and `CyclomaticComplexity` about 15; Kafka's tolerated maxima are 170 and 16 (Q2). Keep "one job per method" as a one-liner. Evidence for any numeric value is weak (Q3). |
| Methods | "4 or fewer parameters" | CHANGE | Checkstyle `ParameterNumber` default is 7; Kafka tolerates 13 (Q2). Use 7 as a tool limit and keep "bundle travelling parameters in a record" as advice. |
| Methods | Guard clauses, no assignments in conditions, return expressions directly | DROP (assignment: TOOL) | Error Prone `AssignmentExpression` is ERROR in Minestom. Nesting-aware complexity tracks reading time (Q3), which a complexity cap enforces. |
| Methods | Parameter checks at the API boundary with `requireNonNull`, `checkIndex` | CHANGE | Mark the mod's own packages `@NullMarked` and enforce with NullAway; keep `requireNonNull` only for public entry points called from outside nullness-checked code and for data from packets or files. Mojang's jars are unannotated, so NullAway cannot check them (Q5). |
| Methods | Return empty collections; `Optional` rules | DROP (Optional: one line) | Optional is "primarily intended for use as a method return type" (Q1, READ). Error Prone `NullableOptional` exists. Keep the codec-field exception. |
| Methods | Overload and varargs rules | DROP | Models know them; no tool value. |
| Language features | `@Override` everywhere | TOOL | Error Prone `MissingOverride` (ERROR in Minestom), Google 6.1. |
| Language features | Switch expressions, exhaustive switches, no `default` on enum or sealed | TOOL | Error Prone `MissingCasesInEnumSwitch`, `StatementSwitchToExpressionSwitch` (Minestom); Google 4.8.4. Keep "no `default` so new constants fail to compile" as one sentence. |
| Language features | Lambdas vs anonymous classes, method references, streams, `var` | DROP | OpenJDK `var` guidelines G1-G7 are advisory; models follow them; one line on `var` with diamond (G6). |
| Language features | No raw types, unchecked suppressed narrowly | TOOL | `-Xlint:rawtypes,unchecked -Werror` (Q5). |
| Language features | No reflection in game or mod code | TOOL | ArchUnit `noClasses()` rule or forbidden-imports task (Minestom does a forbidden-import check, Q2). Keep the reason once ("use accessor, access widener or `ServiceLoader`"). |
| Language features | Magic numbers become named constants; tunable values go to config | KEEP the config rule; DROP the general magic-number rule | Checkstyle `MagicNumber` is noisy in Minecraft code (Q5). Project-specific config policy stays. |
| Language features | Primitives over boxed; `RandomSource`; fastutil; `static final Pattern` | KEEP the Minecraft and perf-specific items | `RandomSource` and fastutil are project knowledge; the generic boxing rule: Error Prone `BoxedPrimitiveEquality` default ERROR. |
| Exceptions and logging | Exceptions for exceptional conditions; standard exception types; wrap with cause; no `throws Exception` | DROP (mostly) | Models follow EJ 69-73; Checkstyle `IllegalThrows` covers throwing `RuntimeException`. |
| Exceptions and logging | "Never catch `Exception` or `Throwable` except at a top-level boundary" | CHANGE | Professional code catches `Exception` in a third of all catch clauses (675 of 2,007, 1.6 per 1,000 lines, Q2). Ban `catch (Throwable)` and `catch (Error)` by Checkstyle `IllegalCatch`; allow `catch (Exception)` when it logs or rethrows with context. |
| Exceptions and logging | Never swallow an exception; log with context; no `printStackTrace` | TOOL | Error Prone `EmptyCatch` and `CatchAndPrintStackTrace`; Checkstyle `EmptyCatchBlock` with comment text; Google 6.2. Keep `Constants.LOG` and the `{}` placeholder convention as one project-specific line. |
| Performance | Measure before optimising; no per-tick waste; evict caches; no static `Level` or `Entity` | KEEP (project-specific, short) | Generic "measure first" is universal; the tick and render list is project-specific and matches real-time practice (Q2). The static-holder rule is a Minecraft trap; consider an ArchUnit rule on static fields of type `Level`/`Entity`. |
| Performance | Size collections, `StringBuilder` in loops, no pooling | DROP | Models do it; no measured value. |
| Threads | Game-thread confinement, packet handler thread, Netty threads | KEEP | Minecraft-specific; not derivable from any generic source. |
| Threads | Locks, `volatile`, executors, interrupts, lazy init | DROP generic, TOOL partial | Error Prone concurrency checks (`LockNotBeforeTry` is in Minestom's list; `NonAtomicVolatileUpdate`, `DoubleCheckedLocking`, `SynchronizeOnNonFinalField`, `InterruptedExceptionSwallowed` are names from memory, UNVERIFIED). |
| Brain behaviours (SmartBrainLib) | `shouldKeepRunning`, cooldowns, one score scale, hysteresis | KEEP | Library-specific semantics and project incidents; no professional or tool source can replace them; this is the highest-value prompt text. |
| Tests | JUnit for logic without the game; name by behaviour; a test must fail on revert; doubles with tolerance | KEEP (short) | "Tests should actually fail when the code is broken" (Google review guide, READ). Coverage is not a target (Inozemtseva and Holmes). Game code professionals test little (ratio 0.0-0.3, Q2), so the "test the risky logic first" line is realistic. Drop "skip trivial getters tests". |
| Design limits | YAGNI, clear over clever | KEEP (one line) | Google review guide on over-engineering (READ). Measured evidence for AI over-abstraction is absent (Q4). |
| Design limits | No circular dependencies; common code never references client or loader classes | TOOL | ArchUnit `beFreeOfCycles()` and `noClasses()...dependOnClassesThat()`; `FreezingArchRule` as baseline (Q5). Highest-value tool: a client class loaded on a dedicated server crashes at run time. |
| Design limits | Keep dependencies current and free of known vulnerabilities | TOOL | Dependency bot (Dependabot or Renovate); not a prompt rule. |
| Sources section | seven-source merge | KEEP, but add this note's sources; drop the JetBrains blog, JAVAPRO and in28minutes from authority | Those three are blog-level; the primary sources here are Google, OpenJDK, JSpecify and Error Prone. |

### Inferences
- About half of the 124 rule items can leave the prompt: formatting, naming case, imports and literal style, `@Override`, equals/hashCode, serialization, finalizers, empty catches, switch exhaustiveness, lint, raw types, reflection ban, package dependencies, Javadoc form.
- The rules that should stay as text are the ones no tool or training corpus knows: Minecraft thread and construction-order traps, SmartBrainLib semantics, tick-path performance, config policy, `Constants.LOG`, units in names.
- Three numbers in the checklist are out of line with professional data and should change: Javadoc on every public method, about 10-20 lines per method, 4 parameters.

### Gaps
- I did not read or measure the project's code, so I cannot say which of these rules the existing code already breaks.
- Verdicts on rules whose tool is "named from memory" must be checked at https://errorprone.info/bugpatterns before use.

---

## 7. Where professional practice contradicts, supports, or does not transfer from the earlier mod-based conclusions

### Takeaway
Professional data contradicts two of the three earlier conclusions (the 19% tell and the low priority of Error Prone, NullAway and Checkstyle) and partly supports the third (Javadoc on every public method is excessive); it also shows that library rules written for published APIs do not transfer to internal or game code.

### Cited Findings
Contradicts (Q2, Q3, Q5):
- (b) "19% comment-only lines is a machine tell": libraries 19-37%, applications 9-25% and engines 19-30% sit around or above 19%; the games alone are near the mod range (5.9%, 14.2%). The AI-code literature does not support comment density as a tell either (Q4: 16.4% vs 4.4% across two models; a detector that works does not need comments).
- (c) "Error Prone, NullAway, Checkstyle low priority": Minestom, Caffeine and JabRef build on them, and Kafka, Netty, Paper, Elasticsearch and others use Checkstyle (Q2). Google's research says enforcement at compile or review time is where analysis works (Q3).

Supports (Q1, Q2):
- (a) "Javadoc on every public method is excessive": measured rates of 17.6-64% in games, engines and applications and 52-80% in most libraries; Google's own style makes Javadoc optional for simple, obvious members; the only near-100% case is Guava's API. Implementation comments at a median 3.5% of lines also support "comments should be mostly why, not what".
- Professional game and real-time code (libGDX, Mindustry, jMonkeyEngine, Minestom) uses streams and Optional least, which supports the tick-path rule.

Does not transfer from published libraries to a game mod:
- Javadoc on all exposed API (EJ 56 and the Guava and Gson rates) serves unknown external callers; a mod's own internal code has few external readers. Libraries also carry API-stability rules (revapi in Netty, japicmp in Gson and Kafka, Roseau in Caffeine) that a mod does not need.
- Library-grade test ratios (0.7-2.5 test lines per main line) do not appear in game and engine code (0.0-0.3).
- `Optional`, streams, `catch (Exception)` frequencies come from server and library code and do not describe tick-path code.

### Inferences
- The earlier pass measured the right thing (what hobbyist mods do) but drew a conclusion about quality from popularity. The professional sample says the project's real risk is not the amount of comments but rules in the prompt that a tool or a strong model already handles, and a few thresholds (method length, parameters, broad catch) that are stricter than any measured codebase.

### Gaps
- The professional sample has no Minecraft mods; Minestom and Paper are server software, the nearest professional analogue found. No professionally maintained Minecraft mod with enforcement tooling was found in this pass.
