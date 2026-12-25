# Review of Task 5: split of `BodyFit`

**No findings** (no MUST FIX, no NOTE).

## How it was checked
- **Move, member by member.** A script cut the old `BodyFit` (HEAD) and the four new files into members and compared them token by token, without comments and without the `BodyFit.` / `BlockReads.` qualifier. All 74 distinct old members (fields, constants, constructors, methods) are there with the same tokens. The only new members are the 8 pass-on methods and the private constructor of `BlockReads`.
- **Pass-on methods.** Each of the 8 calls the method of the same name with the same arguments in the same order (`cells`, `fullSupport`, `touchesHazard`, `touchesHazardInWater`, `isFenceLike`, `isFree` twice, `isBrokenCover`). Every method that was public is still public in `BodyFit`.
- **Access.** Private to package-private only: `feetAt`, `boxCellsEmpty`, `EPSILON`; `BlockReads.hitsOnlyCovers`, `isHazard`; the two constructors; the `PathProbe` fields `box`, `context`, `width`, `readAsAir`. Each has a reader in another class of the package. Nothing private became public.
- **Compile.** Plain `javac` 25 (no Gradle, output in scratch) over HEAD's `common` and `nublar-gui` (main) and `common` tests with the five changed files on top: no error and no `-Xlint` warning in the five files or their callers. The one error of the run is in the untouched `InMemoryConfig` (sealed `ILoadedConfig`), from my hand-made classpath. Not run: Error Prone, Checkstyle, Spotless, tests, the two loader builds.
- **Static initialisation.** `BlockReads` reads only compile-time constants of `BodyFit`, and `BodyFit` has no static field that calls `BlockReads`: no order problem.
- **Comments.** Each old comment is in the new files with the same words; only the class comment of `BodyFit` gained one sentence. No link to `BodyFit.PathProbe` or `BodyFit.NodeSupport` is left in the repository's code.

## Lines of the task
- `BlockReads` is public and holds the 15 named methods. `PathProbe` and `NodeSupport` are files of their own in `S`. Built.
- `BodyFit` keeps the named instance methods, the three factories, its constants and the static methods. `CELL_TOLERANCE` moved with its only reader `cells`; no other class names it. Built.
- `FenceAwareNodeEvaluator`: two field types, two imports, four Javadoc links, nothing else. Built.
- "No other caller changes": built. "Find the ground" copies stay as they were (`hasGround`, `scanColumn`, `NodeSupport.grounded`): built.
- Move map in the report: there, and right.
- Tests: none added, removed or changed. No line in `archunit-store`, no new package pair.
