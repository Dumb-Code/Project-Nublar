# Brief template: fresh-eye review of a clip

A model that did not build the clip judges the pictures: a fresh Opus subagent for package work (run-package skill), or Codex for a clip Claude built; `gpt-6.1-terra` (effort high) can be a second judge. Render the sheets from the final build in the live Blockbench app first and name the export's SHA-256 in the brief; a review of old sheets is worth nothing, and a rebuild voids the verdict.

```
# Review task: <Species> `<clip>` draft, pass <n>, export SHA-256 <hash> (read-only; write only `<folder>/review<n>.md`)

Fresh eye. Judge the PICTURES against the project's guide and the references. Do not edit any clip file. No commit.

Look at, in `<folder>`:
- whole-clip sheets, one tile per 0.2 s: side, front three-quarter, rear three-quarter or top
- every-tick sheets of the fast parts: <which, from when to when>
- close-ups: <final pose and the parts the lead has complained about>
- `cube_map/landmarks_*.png` (joints and real cube outlines)
- <a silhouette comparison with the clips it must differ from, if any>
- the reference sheet `<file>` (open it; if it does not display, say so at the top)
- measured: `<file>` with the check lists, the hips and shoulder height curves, the first-motion time of each chain,
  and the difference of the first and last pose from the poses they must match
The clip: <length, what happens, what it serves>.

Check against `docs/animation-clip-guide.md` section 4 (rules 1 to 25) and section 6, the clip's sheet in
`docs/animation-clip-sheets/` <or, where the clip type has no sheet: the brief `<file>`>, and the reference records
named there (read `take`, `beats`, `notes`; no downloads).
Rulings already made by the lead (check that the clip keeps them, do not argue with them):
<the rulings, in the lead's words>

Write the review (under 70 lines):
1. Rules 1 to 25: pass, fail, does-not-apply or not-verified (a still cannot show it and no measurement was given),
   one short line each, with time and view for a fail. Name the export hash at the top.
2. Every fault you can SEE: time, view, body part, size, and the rule or ruling it breaks.
3. Does it read as <what it should read as>, and does it differ from <what it must differ from> at thumbnail size?
4. The three changes that would improve it most. Verdict in one line: good enough to try in game as a draft,
   yes or no. Do not soften it.
```

What to do with the review:

- Check each finding against the clip before you act (`superpowers:receiving-code-review`). Say which you reject and why.
- The reviewer sees ordinary faces in ugly places that the exposed-face check cannot see. Take those seriously.
- A fix for a reviewer's point goes through the same checks and close-ups as any other change. The lowered-thigh fix of 2026-12-04 answered a review point and crushed the hind legs.
- Write down what happened to each finding: fixed (in which pass), rejected (why), or open. The fixed build gets a new review; the old one does not cover it.
