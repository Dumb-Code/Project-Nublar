# F2.3: what holds of the third plan review (13)

All 12 findings are accepted, with these notes. Check each against the code first; a wrong one goes into "Rejected review findings" with its evidence. Take the smallest correction that meets the finding.

- **1:** the fault is accepted, the form is free. A release must also end the order, the path request and the asked step of a walk whose target the same writer set again for the same goal, and must leave those of a replacement alone.
- **6 (climb out):** not by cancelling the path, because a swimmer would then sit in deep water until the next climb phase. The climb in progress is known on the animal and not in one behaviour object: the hunt start, `IdleAct` and `Stroll` of every rung wait while a climb path of any rung is in progress. A walk of FIGHT or of another rung replaces the path as today. Add the test IDLE to HUNT with a climb path in progress and prey in sight. Departure 12 and its rejection say this, or go.
- **7:** accepted. In a search that is not urgent, somebody gives a look or a sniff at most, once per stop, and then the two NEED looks come.
- **8 (check look):** no chance. The lead picked "about every 30 s", and with `looks.chance` a Brachiosaurus would look every 150 s. So the time to the next check look is drawn anew each time, from 0.5 to 1.5 times the interval: 30 s on average, never in a beat. The global rule names this look as its one exception beside the searching looks. The tests give the drawn time. `looks.chance` and `act_chances` are validated as 0 or more and below 1, and the greet test takes a chance below 1 with a steered draw.
- **9:** every test that counts acts gives its occasions, its stands and its draws. No test may fail by chance.
- **10:** first look for the smallest way with no new tick hook (for example: the shares of a tick go by the looks that were active when the tick began, a look that starts in this tick reads from the next tick on, and a look that is done asks for nothing). Take a level-tick hook only if that cannot hold the budget. The test at 4,096 allows for looks that are finished.
- Line 1786: the sentence that Codex gives.

## After the correction

- **Claw tap in a search:** it stays as the third act that somebody can get in a search stop. The lead's answer on row 10 ("only when the Velociraptor is hungry or somebody is inside its personal space") is later and more exact than "only sniffs and looks".
- **Arrival looks** come only at the end of a walk of `Stroll`, not after a drink or a meal. Accepted.
- **L7:** the offset 0 for all GameTests through `GameTestInit.onServerStarted`, with an environment for the offset tests, is accepted in place of changed spawn helpers.
