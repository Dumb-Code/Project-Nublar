# Brief template: Codex fix round

Resume the clip's own Codex session (`--resume <session id>`, model and effort named again, a new `--name`). One class of fault per round where possible. If the lead changed the order since the last brief, say first what no longer applies.

```
Pass <n> of the <Species> `<clip>`. Same folder, same rules. Keep every check of the earlier passes green.
<No longer applies: ... (for example a beat the lead cut; its target picture is void).>
<Inherited, do not repair: ... (faults that are in a given start or end pose).>

What the controller measured on your last pass in the live Blockbench app (worst value, time):
<the check lists: exposed faces / seams / jank / cubes pushed through / float, as they apply>
Pictures: `ref/<file>.png`.

What the lead said, in the lead's words:
<quotes>

For each fault: the cause as far as the cube map shows it, and what a fix must and must not do.
<A fix moves the cubes that cover the fault together with it. It does not rotate a cube into a diamond that
sticks out elsewhere, and it does not nudge until a number drops.>

Targets: <limits per check>. Look at close-ups from two sides at every flagged time, even when the numbers pass.
Re-export, refresh the sheets, append "Pass <n>" to handin.md with the lists before and after and the faults you
can still see. Stop only for a tool that will not run.
```

The controller, after every hand-in:

1. Load the export into the live Blockbench project (`__reload('<path>', {'animation.<clip>': '<clip>'})`, then the effect
   keys again) and run `__checks('<clip>')` (bind pose, every tick).
2. Go through every listed line with the check table in the README: fault, inherited, or covered (say by what). For
   an inherited or covered line, run the check again on the rest of its listed span (`t0`, `t1`).
3. Look at a whole-clip filmstrip and at close-ups of every part the lead has complained about so far. Check the
   lowest point of the part that carries the weight, and that each contact can be seen in a view a player has.
4. A build with a fault from this list is not handed to the lead as ready. Send it back, or, when the lead asked to
   see the passes, send it as a progress report with the faults first.
5. A build that passes gets a fresh-eye review of that export before it is called ready.
