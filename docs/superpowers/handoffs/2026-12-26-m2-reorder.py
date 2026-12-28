"""Redraft M2 in its new order. Reads the plan files at a git ref, writes them into the worktree.
Usage: python reorder.py <worktree> [ref]      Re-run after the ref changes: every edit asserts that its target exists.
"""
import json, re, subprocess, sys
from pathlib import Path

ROOT, REF = Path(sys.argv[1]), (sys.argv[2] if len(sys.argv) > 2 else "HEAD")
OUT = Path(__file__).parent
MAP = {5: 8, 6: 9, 7: 10, 8: 26, 9: 11, 10: 12, 11: 13, 12: 5, 13: 6}
ORDER = [1, 2, 3, 4, 12, 13, "G", 5, 6, 7, 9, 10, 11, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 8]
G = "F2.@"          # the new package, F2.7, kept apart until the old F2.7 has its new number
BL = "docs/plan/engineering-backlog.md"
ledger = []         # (old package, first line of the block, where it went, why)


def show(p):
    return subprocess.run(["git", "show", f"{REF}:{p}"], cwd=ROOT, check=True, stdout=subprocess.PIPE).stdout.decode("utf-8").replace("\r\n", "\n")


def renum(t):
    # "old F2.5" names a number from before 2026-12-22 and stays
    t = re.sub(r"(?i)(\bold )?(F2\.)(\d+)(?!\d|\.\d)", lambda m: m[0] if m[1] else f"{m[2]}{MAP.get(int(m[3]), int(m[3]))}", t)
    t = t.replace(G, "F2.7")
    num = lambda x: int(x.split(".")[1])
    def in_order(m):
        ids = re.findall(r"F2\.\d+", m[0])
        if len(set(ids)) != len(ids) or ids == sorted(ids, key=num):
            return m[0]
        it = iter(sorted(ids, key=num))
        return re.sub(r"F2\.\d+", lambda _: next(it), m[0])
    return re.sub(r"(?m)^(- \*\*Depends on:\*\*|\*\*Built by:\*\*) .*$",
                  lambda l: re.sub(r"F2\.\d+(?!\d)(?:, F2\.\d+(?!\d))+(?: and F2\.\d+(?!\d))?(?! to )", in_order, l[0]), t)


def sub1(t, a, b):
    assert t.count(a) == 1, (t.count(a), a[:110])
    return t.replace(a, b)


text = show(BL)
m2 = text.index("\n## M2. Dinosaurs") + 1
m3 = text.index("\n## M3. Park") + 1
head, body, tail = text[:m2], text[m2:m3], text[m3:]
parts = re.split(r"(?m)^(?=### F2\.\d+: )", body)
intro, sec = parts[0], {int(re.match(r"### F2\.(\d+)", p)[1]): p for p in parts[1:]}
assert sorted(sec) == list(range(1, 26))


def block_at(lines, i):
    """A line with everything indented under it (blank lines inside an indented table count)."""
    ind = len(lines[i]) - len(lines[i].lstrip())
    j = i + 1
    while j < len(lines):
        l = lines[j]
        if l.strip() == "":
            k = j
            while k < len(lines) and lines[k].strip() == "":
                k += 1
            if k < len(lines) and len(lines[k]) - len(lines[k].lstrip()) > ind:
                j = k
                continue
            break
        if len(l) - len(l.lstrip()) <= ind:
            break
        j += 1
    return j


def take(pkg, start, why="", to="F2.7"):
    """Cut one block out of a package and return its text."""
    lines = sec[pkg].split("\n")
    hits = [i for i, l in enumerate(lines) if l.lstrip().startswith(start)]
    assert len(hits) == 1, (pkg, len(hits), start)
    i, j = hits[0], block_at(lines, hits[0])
    got = lines[i:j]
    ind = len(got[0]) - len(got[0].lstrip())
    sec[pkg] = "\n".join(lines[:i] + lines[j:])
    out = "\n".join(l[ind:] for l in got)
    ledger.append((f"F2.{pkg}", out, to, why))
    return out


def ed(pkg, a, b):
    sec[pkg] = sub1(sec[pkg], a, b)


# ---------------------------------------------------------------- F2.2: every block gets a place
STAY, GRP, GONE = "F2.2", "F2.7", "out"
old2 = sec[2]


def f22(start, to, why=""):
    return take(2, start, why, to)


grp = {k: [] for k in ("who", "lead", "move", "young", "rest", "food", "water", "cost", "accept", "left", "config")}

for s, w in [
    ("- **Travel shape:**", "wedge and rows"), ("- **Bands:**", "bands"), ("| Species | Band limit", ""),
    ("| Gallimimus | 24 |", "bands"), ("| Triceratops | 6 |", "bands"), ("| Brachiosaurus | 5 |", "bands"),
    ("- **A hole in the wedge:**", "wedge"), ("- **Waiting:**", "slots on a trail"), ("- **Journeys:** every 2 to 5 min", "timer with no reason"),
    ("- **Journey start:**", "timer with no reason"), ("- **Journey pauses:**", "slots"), ("- **Urgent journeys:**", "journey machinery"),
    ("- **Rest on a journey:**", "journey machinery"), ("- **Herd area:** 6 ×", "one formula for all species"),
    ("- **Grazing:** a member keeps a spot", "standing on a spot is not grazing"), ("- Members avoid neighbours' spots", "graze spots"),
    ("- Graze walk 0.6", "one speed set for all species"), ("- A follower ramps", "slots"), ("- **Slot spacing**", "slots"),
    ("- A member outside the area walks", "herd area"), ("- [ ] Capsule herd spacing", "trail and single file"),
    ("- [ ] `FallbackBudget`", "paths of slot followers"), ("- [ ] View cones for separation", "steering of the formation"),
    ("- [ ] When herd tests end", "done: the file says 6 to 12"), ("- A far member with gaps", "paths of slot followers"),
    ("- A fenced Gallimimus herd makes journeys", "timed journeys"), ("- **Logs and leash:**", "journey log; the leash rule goes to F2.7"),
    ("- Herd steps P1 to P13", "history of the old herd code"), ("- P12c (cliff edges", "history of the old herd code"),
    ("- `GroupManager`, `DinoGroup`, `Dominance`", "list of the old herd classes"),
]:
    f22(s, GONE, w)

grp["who"] += [f22("- **A part that stays apart:**", GRP), f22("- **After a restart** a herd", GRP)]
grp["who"].append(f22("- [ ] Newcomer look (D732)", GRP))
grp["who"].append(f22("- [ ] Members of different herds step aside", GRP))
grp["who"].append(f22("- **Today in the code:** a herd's capacity", GRP).replace("- **Today in the code:** a herd's capacity is set when the herd forms. A `/reload` that changes `group_size_max` does not reach existing herds. This package corrects it.",
                  "- [ ] A `/reload` that changes `group_size_max` reaches the herds that exist (D437)."))
grp["lead"].append(f22("- **A leader that does not tick**", GRP).replace(", and the journey ends", ""))
grp["move"] += [f22("- **Need detours:**", GRP), f22("- **Packs of hunters:**", GRP), f22("- **Pens:** a roaming journey", GRP),
                f22("- **Deep water:** the leader", GRP), f22("- **On arrival:** at the end of a journey", GRP),
                f22("- Inside a closed pen a grazing spot", GRP), f22("- [ ] Two herds that meet at a gap", GRP)]
grp["young"] += [f22("- **Young up to half grown** are no herd members", GRP).replace(" and hold no place in the wedge", ""), f22("- **Young at a fence or a bank:**", GRP),
                 f22("- [ ] Young that cannot jump are not left behind", GRP), f22("- [ ] Juvenile companion (D736)", GRP)]
grp["rest"].append(f22("- **Clips:** every clip of a species plays in a fitting state.", GRP))
grp["move"].append("- A leashed leader makes no graze moves.")
grp["cost"] += [f22("- [ ] The spacing debug message", GRP), f22("- [ ] Less garbage per herd tick.", GRP),
                f22("- A herd of a species 2 blocks wide or more gets one search", GRP)]
grp["config"] += [f22("- Herd values stay in species config", GRP), f22("| `attention.newcomer_radius`", GRP), f22("| `companion.pick_radius`", GRP)]
grp["accept"] += [f22("- After a journey ends, every member of a five-animal", GRP), f22("- A 20-animal herd passes a 2-wide corridor", GRP),
                  f22("- The server tick stays inside the budget (estimates", GRP), f22("- Two herds sent to one spot", GRP),
                  f22("- Newcomer look: a groupless Gallimimus", GRP), f22("- Juvenile companion: three young", GRP),
                  f22("- Two herds of six Triceratops walk", GRP)]
produce_gm = f22("- `GroupManager` (extended)", GRP)

# F2.2 lines that stay, with the herd words taken out
ed(2, "### F2.2: Herd travel", "### F2.2: Walking and pathfinding")
ed(2, "F2.2 makes large and long dinosaurs walk through gaps, corridors and forests, and makes a herd travel and graze as one group.",
   "F2.2 makes one dinosaur of any size walk well: through gaps, corridors and forests, and round corners. It has no herds: they come in F2.@.")
ed(2, "- **Specs:** design section 11.9, `docs/dinosaur-hitboxes-and-movement-design.md` (\"Movement\", the planning half of \"Anti-clipping and IK\", its decisions register) and `docs/superpowers/specs/2026-10-08-herd-movement-redesign.md`.",
   "- **Specs:** `docs/dinosaur-hitboxes-and-movement-design.md` (\"Movement\", the planning half of \"Anti-clipping and IK\", its decisions register).")
sec[2] = re.sub(r"(?m)^- \*\*Touches:\*\* `FenceAwareNavigation`.*$",
                "- **Touches:** `FenceAwareNavigation`, `FenceAwareNodeEvaluator`, every class of `J/entity/dinosaur/ai/behavior/social/` and `ai/util/`, `Dinosaur` (dimensions, turning, the behaviour lists), the block-change mixins of both loaders, species config.", sec[2], count=1)
ed(2, "**In game:** large and long dinosaurs walk through gaps, corridors and forests without spinning, wedging or clustering. A herd travels as a wedge behind its leader and grazes together.",
   "**In game:** one Triceratops in a paddock walks through every gap that its body fits, goes round trees, turns on a curve, and does not get stuck. A fence holds the animals that cannot jump it or break it. Until F2.@, animals of one species share a paddock and each does its own thing.")
lines = sec[2].split("\n")
i = next(k for k, l in enumerate(lines) if l.startswith("- **Herd travel.** A herd grazes"))
ledger.append(("F2.2", lines[i], GONE, "timed journeys, wedge"))
lines[i] = "- **One animal walks well.** Eating, drinking, hunting and herds all stand on this.\n- **The old herd code comes out.** The parts that move one body stay."
sec[2] = "\n".join(lines)
ed(2, "need does not change that. Herds come first (D486).", "need does not change that (D486).")
a, b = sec[2].index("#### Starting point"), sec[2].index("#### Herd design already decided")
sec[2] = sec[2][:a] + """#### Starting point

- F2.2 was built as herd travel and merged on 2026-12-24. Its lines about one animal below are built. This package is open again for the scope that follows.
- The code audit of 2026-12-26 is a first pass: some classes were only skimmed. Read each class in full before it stays or goes.

#### Scope: take the herd code out

- [ ] One dinosaur moves with no herd code. The move control of every dinosaur is `HerdMoveControl` today, and swimming, drinking, feeding, resting, hunting, the walk and run clips, lab hatchlings, the Debug Stick and the block-change mixins call into the herd package. Give each of them a one-animal path first.
- [ ] The code for one body gets a home of its own, outside the herd package: `BlockReads`, `BodyFit`, `PathProbe`, `ProbeGrid`, `GroundSupport`, `NodeSupport`, `BodyMove`, `MoveOperation`, `BodyOperations`, `JumpFlight`, `ClimbOut`, `LedgeSearch`, `TurnCircle`, `TurnRoom` and `SpeedStep`.
- [ ] Four parts are lifted out of classes that go: the save round trip of `GroupManager` (for F2.@), the trunk shape of `HerdSpacing`, the rule "no step up onto a fence" of `BodyGuard`, and vanilla's speed law in `GroundSpeed`.
- [ ] Each other class that moves one body is judged again against the rules below: turn gate, turn easing, bend brake, backing up, stuck detection and the stuck ladder. No herd call stays in them.
- [ ] The herd classes go, with their tests: joining, leader, journeys, wedge, bands, slots, trail, graze spots and jam repairs.
- [ ] A world that was saved with herds loads with no error and no lost animal. The saved group id of an animal stays in its save for F2.@.
- [ ] Until F2.@, no adult belongs to a herd. It wanders, drinks, eats and rests on its own. A young still follows its parent or an adult near it (F2.1).

""" + sec[2][b:]
ed(2, "#### Herd design already decided\n", "#### Rules already decided\n")
sec[2] = re.sub(r"(?s)##### Travel and journeys\n.*?(?=##### Speeds)", "", sec[2])
ed(2, "- Ground speed is quadratic in the speed setting through `GroundSpeed`.",
   "- Ground speed is quadratic in the speed setting through `GroundSpeed`.\n- Walking drains 25 % less stamina.")
ed(2, "Two Brachiosaurus in line stay 6.55 blocks apart. The rule holds between herds too.",
   "Two Brachiosaurus in line stay 6.55 blocks apart. The rule holds between any two dinosaurs. The two gaps have no source: F2.@ sets the distances inside a group per species.")
ed(2, "- Box-aware nodes. Members pass through mates on fallback paths only. Vanilla pushing keeps bodies apart.", "- Box-aware nodes. Vanilla pushing keeps bodies apart.")
ed(2, "- Blocked by blocks is stuck and asks for a fallback path. Blocked by members is waiting.", "- Blocked by blocks is stuck and asks for a new path. Blocked by another animal is waiting.")
ed(2, "  - A sitting follower stands still. No idle variants while travelling.", "  - No idle variants while the animal walks.")
ed(2, "#### Scope: movement and herd travel", "#### Scope: movement")
ed(2, "the leader takes the roomier turn. Case 2: one route only, with a legal tight turn; the leader takes it and arrives.\n  - A spine danger term in follower steering.",
   "the animal takes the roomier turn. Case 2: one route only, with a legal tight turn; the animal takes it and arrives.")
ed(2, "- [ ] Inside a fence, journey targets come from the reachable area, found by a bounded fill of at most 16,384 blocks of ground.\n  - Open ground keeps 156 to 314 blocks.\n  - A fenced herd picks targets inside its paddock only.\n",
   "- [ ] The reachable area of an animal is measured by a bounded fill of at most 16,384 blocks of ground. An animal in a closed pen picks no walk target outside it.\n")
grp["move"].insert(0, "- A fenced herd picks its targets inside its paddock only (D40), from the reachable area of F2.2.")
ledger.append(("F2.2", "- A fenced herd picks targets inside its paddock only.", GRP, ""))
ledger.append(("F2.2", "- Open ground keeps 156 to 314 blocks.", GONE, "journey length with no source"))
ledger.append(("F2.2", "- A spine danger term in follower steering.", GONE, "steering of the formation"))
ed(2, "  - Two detectors exist. `ProgressMonitor` (40 ticks, 0.5 block) owns one change: a steering follower asks for a herd fallback path. The detector of this item owns the other: an animal starts the first ladder rung. Episode logs for both are test-only or debug-gated.",
   "  - Episode logs are test-only or debug-gated.")
ledger.append(("F2.2", "- `ProgressMonitor` (40 ticks, 0.5 block): a steering follower asks for a herd fallback path.", GONE, "paths of slot followers"))
ed(2, " Nothing opens a gate. The herd fallback path uses the same line-up.", " Nothing opens a gate.")
ed(2, "- The herd and need-walk tests count every path search attempt per tick: the leader's, failed ones and second attempts.", "- The walk tests count every path search attempt per tick, failed ones and second attempts too.")
ed(2, "A member waiting behind a mate does not.", "An animal that waits behind another one does not.")
ed(2, "- A 30-block fence row placed across a herd route 30 blocks ahead: each member whose route", "- A 30-block fence row placed across the routes of six animals 30 blocks ahead: each animal whose route")
ed(2, "a herd that walks to the edge of the loaded land for 2,400 ticks loads no chunk", "six animals that walk to the edge of the loaded land for 2,400 ticks load no chunk")
ed(2, "for every dinosaur, in a herd or not.", "for every dinosaur.")
ed(2, "GameTests on both loaders, in common code.\n", """GameTests on both loaders, in common code.

- A search of the code finds no caller of a herd class outside the tests that go with it.
- Each of the six species, alone in a paddock with water and food, walks, drinks, eats, rests and gets up for one in-game day with no herd class in the jar.
- A world with a saved herd from the 0.0.36 build loads: every animal is there, and the log has no error.
""")

i = sec[2].index("#### Scope: movement\n")
sec[2] = sec[2][:i] + re.sub(r"(?m)^- \[ \] ", "- [x] ", sec[2][i:])
ed(2, "#### Scope: movement\n\nBuild in this order.\n", "#### Scope: movement\n\nBuilt by 2026-12-24, with herd code around it. Check each line again when that code is out.\n")

# ---------------------------------------------------------------- group lines of the other packages
t = take
grp["move"] += [t(3, "- A follower on a journey leaves the line to eat"), t(3, "- It rests on a roaming journey only at critical stamina").replace("- It rests", "- A follower rests")]
ed(3, "- **Depends on:** F2.1, F2.2\n- **Takes from them:** the status bytes and the Debug Stick readout of F2.1, the herd journey code of F2.2, and",
   "- **Depends on:** F2.1, F2.2\n- **Takes from them:** the status bytes and the Debug Stick readout of F2.1, the walking of F2.2, and")
ed(3, "In. Flying flocks out | F2.2 |", "In. Flying flocks out | F2.@ |")
ed(3, "| Herding: Dominance/Group Leaders, Communication. Call (cards) | SOCIAL | In. Turf wars out | F2.18 |", "| Herding: Dominance/Group Leaders, Communication. Call (cards) | SOCIAL | In. Turf wars out | F2.@ (leaders), F2.18 (calls, rivals) |")
ed(3, "rounded, at least 1 | F2.2 |", "rounded, at least 1 | F2.@ |")
ed(3, "(feeding spots, spacing) | F2.1, F2.2, F2.13, F2.18 |", "(feeding spots, spacing) | F2.1, F2.2, F2.13, F2.@, F2.18 |")
ed(3, " A herd or pack member uses its leader's offset, so the group sleeps together.", "")
grp["rest"].append("- A herd or pack member uses its leader's sleep offset (F2.3), so the group sleeps together.")
ledger.append(("F2.3", "- A herd or pack member uses its leader's offset, so the group sleeps together.", GRP, ""))
ed(3, "| Short wander | 2 | until arrival | Groupless animals and leaders only. Herd members keep graze spots |", "| Short wander | 2 | until arrival | Every adult until F2.@, which sets who wanders in a group |")
ed(3, "| Sentry | leader only | clip length | Keeps its 30 % per 200 to 400 ticks |", "| Sentry | none until F2.@ | clip length | F2.@ sets who stands watch and when |")

# old F2.12: needs
ed(12, "- **Depends on:** F2.1, F2.2, F2.3, F2.6, F2.10\n", "- **Depends on:** F2.1, F2.2, F2.3\n")
ed(12, "the activity ladder and `BehaviourGenes` of F2.3, the group and rest rules of F2.2, the swim stamina of F2.1, the damage event of F2.6 (audit 84) and the sleep and rest clips of F2.10.",
   "the activity ladder and `BehaviourGenes` of F2.3, the walking of F2.2 and the swim stamina of F2.1. Every species has a rest clip already.")
ed(12, "- REST plays the species' own `sleep` clip while the animal sleeps (F2.12).", "- REST plays the species' own `sleep` clip while the animal sleeps (F2.12). A species with no sleep clip yet keeps its rest clip.")
ed(12, "through the damage event of F2.6, not through a sensor that looks once per second. (audit 84)", "through the hit that Minecraft reports for the whole animal, not through a sensor that looks once per second. F2.6 moves it to its own damage event. (audit 84)")
ed(12, "It counts from the first step. `group_size_min`", "It counts from the first step. The \"alone\" cause starts with F2.@: before that no animal has a group, so none counts as alone. `group_size_min`")
for s in ["- **Reunion (D751):**", "- [ ] **Watch (D858):**", "- In a group with 3 or more adults, the watch (D858)", "- Rest spots (D738): followers pick",
          "- A covered pull point that replaces", "- Rest pull (D773):", "- At night it rests beside its companion"]:
    grp["rest"].append(t(12, s))
grp["move"].append(t(12, "- **Danger places (D734):** graze-spot picks").replace("live danger places (above)", "live danger places (F2.12)"))
ed(12, "#### Scope: herd rules\n\n##### Herd area and grazing\n\n\n", "")
ed(12, "Order: a juvenile's companion side first (F2.2, D736); then the bed choices; then, for an adult herd member with no bed, the F2.2 rest pull (D773).",
   "Order: a juvenile's companion side first (F2.@, D736); then the bed choices; then, for an adult herd member with no bed, the F2.@ rest pull (D773).")
ed(12, "at most 5 picks per group per tick (F2.2).", "at most 5 picks per group per tick (F2.@).")
grp["left"].append(t(12, "- A sleeping young does not wake when the leader"))
grp["rest"].append(t(12, "- The bed choice replaces the step of F2.2").replace("the step of F2.2 in which", "the old step in which"))
for s in ["- A diurnal Gallimimus herd lies down after 16,000", "- **Shifted herbivore.**", "- A raptor chick apart from its pack", "- A sleeping herd of 5 Triceratops", "- Rest pull: a Gallimimus herd of 6"]:
    grp["accept"].append(t(12, s))
ed(12, "- The band byte goes out only on change:", "- One animal of each species lies down in its own sleep window, or in both of them, within its own offset, and gets up after it.\n- The band byte goes out only on change:")
ed(12, "eat, drink, sleep and rest clips, and eat and drink sounds. Not done until those rows are Done (no Placeholder, no To check).",
   "eat, drink, sleep and rest clips, and eat and drink sounds. This package uses the clips that exist. The rows still to come are a gate of F2.10, F2.15 and the M2 exit gate.")
for k in ("| `sleep.watch.min_adults`", "| `sleep.watch.two_from`", "| `reunion.near_radius`"):
    grp["config"].append(t(12, k))

# old F2.13: food and water
ed(13, "makes a hungry or thirsty animal find food and water, and makes a herd share one source without a fight.", "makes a hungry or thirsty animal find food and water, and lets many animals share one source without a fight.")
ed(13, "- **Depends on:** F2.11, F2.12\n- **Takes from them:** the neck reach of F2.11 and the needs of F2.12.", "- **Depends on:** F2.12\n- **Takes from them:** the needs of F2.12.")
ed(13, "a herbivore grazes what its head can reach, and a herd shares one tree or one feeder. Each animal takes its own spot, and the others wait their turn. The herd walks to water together.",
   "a herbivore grazes what its head can reach, and several animals share one tree or one feeder. Each animal takes its own spot, and the others wait their turn. Herds go to water and food together from F2.@ on.")
ed(13, "- **Shared food.** A herd gathers at one feeder or one tree.", "- **Shared food.** Several animals eat at one feeder or one tree.")
ed(13, "A herd gathers around one tree, and each animal eats from its own block.", "Around one tree, each animal eats from its own block.")
grp["water"] += [t(13, "- [ ] **Herd water trip** (D273)."), t(13, "- A herd member does not trek alone.")]
grp["cost"].append(t(13, "- [ ] Herd journey and fallback path requests"))
ed(13, "##### Herd travel that needs F2.12\n", "##### Routes\n")
grp["food"].append(t(13, "- [ ] **A herd gathers at one source.**").replace("F2.2 owns the travel: its journey code starts a herd-meal journey to that source. This package does not change how a herd moves.", "The herd then goes there together."))
ed(13, "Within one group the higher dominance goes first (the leader first), then the longest wait.", "From F2.@ on, the higher dominance goes first within one group (the leader first), then the longest wait.")
ed(13, "- **Grazing together:** a herd gathers around one tree or plant patch.\n  - The search starts near the group's food position. It skips", "- **Grazing together:** several animals share one tree or plant patch.\n  - From F2.@ on, the search starts near the group's food position. It skips")
grp["food"].append(t(13, "- [ ] **Midnight graze (D863):**"))
sec[13] = re.sub(r"##### Sleep\n\n+(?=#### )", "", sec[13])
ed(13, "- Neck reach is an F2.11 code layer (D333). It closes the last height gap between the snout and the surface.",
   "- Neck reach is an F2.11 code layer (D333). It closes the last height gap between the snout and the surface. Until F2.11 is in, an animal that has arrived (next bullets) may eat and drink also when its mouth stops short, so no animal starves beside its food.")
ed(13, "- [ ] A herd looks out while it drinks. Each animal looks left and right for 40 to 80 ticks before it drinks, with its head look. In a herd of 3 or more adults, one keeps watch at the edge and drinks last; the next time another one does. An animal with thirst below 25 % drinks first and takes no watch. (audit 879)",
   "- [ ] Each animal looks left and right for 40 to 80 ticks before it drinks, with its look clips. F2.11 adds the head look. (audit 879)")
grp["water"].append("- [ ] A herd looks out while it drinks. In a herd of 3 or more adults, one keeps watch at the edge and drinks last; the next time another one does. An animal with thirst below 25 % drinks first and takes no watch. (audit 879)")
ledger.append(("F2.13", "- A herd looks out while it drinks: one adult keeps watch at the edge and drinks last (audit 879)", GRP, "the look before a drink stays in food and water"))
ed(13, "- **Behaviour genes.** A Velociraptor with wolf DNA counts as lonely with 3 mates near it (minimum 5). An unedited one does not. A Velociraptor", "- **Behaviour genes.** A Velociraptor")
grp["accept"].append("- A Velociraptor with wolf DNA counts as lonely with 3 mates near it (minimum 5). An unedited one does not.")
ledger.append(("F2.13", "- A Velociraptor with wolf DNA counts as lonely with 3 mates near it (minimum 5). An unedited one does not.", GRP, ""))
grp["config"] += [t(13, "| `feeding.herd_wait_ticks`"), t(13, "| `sleep.midnight_graze.start_tick`")]
grp["left"] += [t(13, "- A herd whose water or food lies far outside"), t(13, "- Two swimmers of two herds")]
for s in ["- GameTest: a follower on a roaming journey", "- A Triceratops herd with grass at its beds", "- A thirsty Triceratops herd member does not leave",
          "- Herd water trip: a Triceratops herd of 4", "- A herd of 4 Triceratops drinks: all 4"]:
    grp["accept"].append(t(13, s))
i = sec[13].index("#### Art\n")
sec[13] = sec[13][:i] + sec[13][i:].replace("- See its rows in the Art list. Not done until those rows are Done (no Placeholder, no To check).",
    "- See its rows in the Art list. This package uses the clips that exist. The rows still to come are a gate of F2.10, F2.15 and the M2 exit gate.", 1)

# neck reach and the wake on a hit go to the packages that build them
ed(11, "- **Depends on:** F2.9, F2.10\n", "- **Depends on:** F2.9, F2.10, F2.13\n")
sec[11] = re.sub(r"(- \*\*Takes from them:\*\* .*?)\.?\n", lambda m: m[1] + ". The neck reach here meets the food and water of F2.13: from then on the head must touch them.\n", sec[11], count=1)
ed(6, "- **Depends on:** F2.4, F2.5\n", "- **Depends on:** F2.4, F2.5, F2.12\n")
sec[6] = re.sub(r"(- \*\*Takes from them:\*\* .*?)\.?\n", lambda m: m[1] + ". The wake on a hit (F2.12, audit 84) moves to the damage event of this package.\n", sec[6], count=1)

# F2.17, 18, 19, 21, 22, 23
ed(17, "- **Depends on:** F2.2, F2.12, F2.13, F2.16", "- **Depends on:** F2.2, F2.12, F2.13, F2.@, F2.16")
ed(17, "the feeding of F2.13, the reachable area of F2.2", "the feeding of F2.13, the company of F2.@, the reachable area of F2.2")
ed(17, "(the F2.2 group admission check, growth above 0.75)", "(the F2.@ group admission check, growth above 0.75)")
ed(18, "### F2.18: Calls, leaders and rivals", "### F2.18: Calls, alarms and rivals")
ed(18, "F2.18 gives each herd and pack one leader and a voice: calls that gather, warn and alarm.", "F2.18 gives each herd and pack a voice: calls that gather, warn and alarm. It also lets a rival contest the lead.")
ed(18, "- **Depends on:** F2.12, F2.15, F2.17\n- **Takes from them:** the call sounds of F2.15, the needs of F2.12, and the room rule of F2.17.",
   "- **Depends on:** F2.12, F2.@, F2.15, F2.17\n- **Takes from them:** the groups and leaders of F2.@, the call sounds of F2.15, the needs of F2.12, and the room rule of F2.17.")
ed(18, "**In game:** each herd has one leader, and a rival challenges it with a display and no damage.", "**In game:** a rival challenges the leader of its herd with a display and no damage.")
ed(18, "- **Leaders.** Each herd and pack has one leader. A rival challenges", "- **Rivals.** A rival challenges")
ed(18, "only decides which animal leads (F2.18, D486).", "only decides which animal leads (F2.@, D486).")
ed(18, "##### Dominance and leaders\n", "##### Rivals\n")
grp["who"] += [t(18, "- Graze spots avoid other species. No mixed groups.").replace("Graze spots avoid other species. No mixed groups.", "Groups never mix species."),
               t(18, "- **Group split:**"), t(18, "- A lone member looks for another pack in range"), t(18, "- [ ] Two paddocks side by side never share one leader.")]
grp["lead"].append(t(18, "- Dominance comes from size, age and the aggression gene. It picks"))
grp["cost"].append(t(18, "- `JoinGroup` filters the shared nearby-entity memory"))
grp["left"] += [t(18, "- A young that cannot follow (tired"), t(18, "- A member that stays unloaded through a merge")]
ed(18, "#### Carried from F2.2\n\n\n", "")
for s in ["- 20 Gallimimus in one paddock (maximum 12)", "- Six Gallimimus form one herd with one leader", "- Two Gallimimus groups 6 blocks apart"]:
    grp["accept"].append(t(18, s))
sec[19] = re.sub(r"- \*\*Depends on:\*\* F2\.13, F2\.16, F2\.18", "- **Depends on:** F2.13, F2.@, F2.16, F2.18", sec[19], count=1)
ed(19, "the food search of F2.13 and the leaders and alarms of F2.18.", "the food search of F2.13, the packs and leaders of F2.@ and the alarms of F2.18.")
grp["move"].append(t(19, "- [ ] The leader of a pack roams its home area").replace(", and the pack follows in the wedge. F2.2 has the journey of a pack whose home area lacks food or water.", ", and the pack stays with it."))
sec[19] = re.sub(r"#### Scope: movement and herd travel\n\n+(?=#### )", "", sec[19])
grp["accept"].append(t(19, "- A Velociraptor pack with food and water in its home area").replace(" (built in F2.2)", ""))
sec[21] = re.sub(r"- \*\*Depends on:\*\* F2\.6, F2\.7, F2\.17", "- **Depends on:** F2.@, F2.6, F2.7, F2.17", sec[21], count=1)
ed(21, "the alarms and leaders of F2.18,", "the groups of F2.@, the alarms of F2.18,")
sec[22] = re.sub(r"- \*\*Depends on:\*\* F2\.4, F2\.17, F2\.21", "- **Depends on:** F2.4, F2.@, F2.17, F2.21", sec[22], count=1)
sec[22] = re.sub(r"(- \*\*Takes from them:\*\* )", r"\1the groups of F2.@, ", sec[22], count=1)
sec[23] = re.sub(r"- \*\*Depends on:\*\* F2\.13, F2\.21", "- **Depends on:** F2.13, F2.@, F2.21", sec[23], count=1)
sec[23] = re.sub(r"(- \*\*Takes from them:\*\* )", r"\1the herds of F2.@, ", sec[23], count=1)
for p in (6, 10, 12, 13):
    assert "#### Carried from F2.2\n" in sec[p], p


# ---------------------------------------------------------------- repairs after the Codex reviews of 2026-12-26 (old numbers)
# F2.2: complete the callers, fix the keep list, own the spacing and the pen
ed(2, "- [ ] One dinosaur moves with no herd code. The move control of every dinosaur is `HerdMoveControl` today, and swimming, drinking, feeding, resting, hunting, the walk and run clips, lab hatchlings, the Debug Stick and the block-change mixins call into the herd package. Give each of them a one-animal path first.",
"""- [ ] One dinosaur moves with no herd code. 27 classes outside the herd package import it today (GameTests not counted). Give each of them a one-animal path first:
  - The move control: `HerdMoveControl` drives every dinosaur. It also decides which of walk, jump, climb-out and backing up moves the body, and it starts the climb-out of a swimmer (`LedgeSwimmer`).
  - Paths: `DoorAim`, `FenceAwareNavigation`, `FenceAwareNodeEvaluator`, `JumpEdge`, `PathFollow`, `PathSearch`, `StepRule` and `StraightWay`.
  - Body: `Dinosaur`, `BodyPush`, `DinoBodyRotationControl`, `SwimEffort`, `SwimTravel`, `WaterNodes`, `WaterProbe`.
  - Needs: `Drink`, `EatFromMeatFeeder`, `FoodWay`, `Rest`, `DinoNeedsUtils` (stamina). The sleep test in `HerdNeeds` and the young that follow an adult (`CalfFollow`) are not herd rules and stay.
  - Clips, tools and data: `DinoOneShots`, `MovementGait`, `DebugStick`, `LabHatchling`, `ModLangProvider` and the block-change mixin of each loader.
  - Readers that go through `Dinosaur`: `ChaseWalk`, `DinosaurLookAtTarget`, `CarnivoreDinosaur`, `DinoStatus`, `DinoAnimator` and `DinosaurRenderer` (leader crown).""")
ed(2, "`TurnCircle`, `TurnRoom` and `SpeedStep`.\n- [ ] Four parts are lifted out of classes that go: the save round trip of `GroupManager` (for F2.@), the trunk shape of `HerdSpacing`, the rule \"no step up onto a fence\" of `BodyGuard`, and vanilla's speed law in `GroundSpeed`.",
"""`TurnCircle`, `TurnRoom` and `SpeedStep`.
  - `BodyFit`, `BodyOperations`, `JumpFlight`, `ClimbOut` and `SpeedStep` call classes that go. Cut those calls first. The chase pace in `SpeedStep` is behaviour, not body.
- [ ] Two parts are lifted out of classes that go: the rule "no step up onto a fence" of `BodyGuard`, and vanilla's speed law in `GroundSpeed`.
- [ ] Any two dinosaurs keep the minimum spacing, and an animal that waits behind another one does not count as stuck. Today both work only inside a herd (`HerdSpacing.applies`).
- [ ] An animal in a closed pen picks no stroll target outside it. Today only the journeys of a herd read the measured area.""")
ed(2, " An animal in a closed pen picks no walk target outside it.\n", "\n")
ed(2, "- [ ] The herd classes go, with their tests: joining, leader, journeys, wedge, bands, slots, trail, graze spots and jam repairs.",
"""- [ ] The herd classes go, with their tests: joining, leader, journeys, wedge, bands, slots, trail, graze spots and jam repairs.
  - 55 GameTest classes and helpers import the herd package, and many of them test one body. They get fixtures of their own first. The test registration and the required-test list follow.""")
ed(2, "The saved group id of an animal stays in its save for F2.@.", "The save container keeps keys that no code reads, so the old herd keys stay. F2.@ decides if it reads them or drops them.")
ed(2, "  - One record per group, body size and area part, and one per lone animal. A block change", "  - One record per animal. F2.@ adds one per group, body size and area part. A block change")
ed(2, "See Art list → each species and Eggs and hatching. Not done until those rows are Done (no Placeholder, no To check).\n\n- See its rows in the Art list. Not done until those rows are Done (no Placeholder, no To check).",
   "- This package uses the clips that exist. The rows still to come are a gate of F2.10, F2.15 and the M2 exit gate.")
ed(2, "- A search of the code finds no caller of a herd class outside the tests that go with it.", """- A search of the code finds no caller of a herd class outside the tests that go with it.
- Two dinosaurs that belong to no herd walk at each other and stand side by side: no trunk ends up inside the other, and the one that waits does not start the stuck ladder.
- A lone animal in a closed pen strolls for one in-game day: no walk target lies outside the pen.""")

# F2.3
ed(3, "The \"alone\" stress cause runs from the first step for an adult", "From F2.@ on, the \"alone\" stress cause runs from the first step for an adult")
ed(3, "| Look at a mate, or a still player within 8 blocks | 2 | 45 to 90 ticks | Head look, no clip |", "| Look at an animal of its species, or a still player, within 8 blocks | 2 | 45 to 90 ticks | It faces it. F2.11 adds the head look |")
ed(3, " `HealthyState` true and false cases.", "")
ed(3, "- GameTest: when two activities can start, the higher rung runs, for each adjacent pair of rungs.", "- GameTest: when two activities can start, the higher rung runs, for each adjacent pair of rungs. A rung with no behaviour yet gets a test behaviour.")
ed(3, "- The package is not done until those rows are Done (no Placeholder, no To check). A species whose idle clips are missing plays a shorter pool until those clips land. The M2 exit gate needs all of them.",
   "- A species whose idle clips are missing plays a shorter pool until those clips land. The rows are a gate of F2.10 and the M2 exit gate, not of this package.")
ed(3, "| F2.18 (dominance), F2.21 |", "| F2.@ (dominance), F2.21 |")
ed(17, "#### Acceptance (both loaders)\n", "#### Acceptance (both loaders)\n\n- Unit tests: `HealthyState` true and false cases.\n")

# F2.12: needs and sleep of one animal
ed(12, "They sleep in their own window with one animal on watch.", "They sleep in their own window.")
ed(12, "- **Sleep.** Animals sleep in their window, one at a time.", "- **Sleep.** Animals sleep in their window and do not all lie down in the same moment.")
ed(12, "Below the group minimum, the \"alone\" cause adds stress each step. The hover box shows", "The \"alone\" cause under Stress sets when it counts. The hover box (F2.17) shows")
ed(12, " Order: a juvenile's companion side first (F2.@, D736); then the bed choices; then, for an adult herd member with no bed, the F2.@ rest pull (D773). A night beside a companion neither uses, writes nor counts the juvenile's bed. Herd members pick inside the herd's rest area, at most 5 picks per group per tick (F2.@).", "")
grp["rest"].append("- Order of the bed choice: a juvenile's companion side first (D736); then the bed choices of F2.12; then, for an adult herd member with no bed, the rest pull (D773). A night beside a companion neither uses, writes nor counts the juvenile's bed. Herd members pick inside the herd's rest area, at most 5 picks per group per tick.")
ed(12, "or a monster that attacks one of its herd or hurt one in the last 200 ticks. A zombie that only stands near lets the herd sleep (audit 545).", "or one that hurt it in the last 200 ticks. A zombie that only stands near lets it sleep (audit 545).")
grp["rest"].append("- A monster that attacks a member, or hurt one in the last 200 ticks, wakes the whole herd (audit 545).")
ed(12, "- Herd members in REST fall asleep", "- Six animals of one species in REST fall asleep")
ed(12, " A dinosaur does not sleep while a monster in its box attacks its herd.", "")
ed(12, "- A Triceratops herd with one covered spot under a leaf canopy: the member that picks it", "- Four Triceratops with one covered spot under a leaf canopy: the one that picks it")
ed(12, "No member sleeps within 6 blocks of a live danger place", "None sleeps within 6 blocks of a live danger place of its own")
ed(12, "- A zombie 5 blocks from a sleeping herd, with no target: the herd sleeps on. It attacks one member: the herd wakes. 200 ticks after", "- A zombie 5 blocks from a sleeping animal, with no target: it sleeps on. The zombie attacks it: it wakes. 200 ticks after")
grp["accept"].append("- A zombie 5 blocks from a sleeping herd, with no target: the herd sleeps on. It attacks one member: the herd wakes. (audit 545)")
ed(12, "- A player skips two nights: a Triceratops herd has no sleep debt and full stamina recovery, as after two real nights. A herd with a hunter beside it counts both as lost.", "- A player skips two nights: a Triceratops has no sleep debt and full stamina recovery, as after two real nights. One with a hunter beside it that targets it counts both as lost.")
ed(12, "- Hit a sleeping Triceratops: its own movement stays 0 until the get-up ends, and it walks within 20 ticks after that. A push during the get-up moves it. A noise that it only looks at does not start the get-up. (audit 232)",
   "- Hit a sleeping Triceratops: its own movement stays 0 until the get-up ends, and it walks within 20 ticks after that. A push during the get-up moves it. (audit 232)")
ed(12, " A T. rex that roars its warning over a slow walk keeps walking. (audit 373)", " (audit 373)")
ed(21, "#### Acceptance (both loaders)\n", "#### Acceptance (both loaders)\n\n- A noise that a sleeping Triceratops only looks at does not start its get-up. (audit 232)\n- A T. rex that roars its warning over a slow walk keeps walking. (audit 373)\n- Mates that saw a Gallimimus hurt at a fence walk round that spot too. (D734)\n")
zzz = t(12, "- [ ] Zzz particles and bubbles while an animal sleeps.", to="F2.14", why="needs the nostril points of F2.14")
sec[12] = re.sub(r"(?s)#### Scope: Dino VFX\n.*?(?=#### Scope: needs and stress)", "", sec[12], count=1)

# F2.13: food and water of one animal
ed(13, "- Eating and drinking count only when the head touches the food, water or feeder. Feeders follow the same rule. Taking a piece to carry (D760) needs head contact; eating a carried piece does not.",
   "- In this package an animal eats, drinks and takes a piece to carry (D760) when it has arrived (below).\n- From F2.11 on, eating and drinking count only when the head touches the food, water or feeder. Feeders follow the same rule. Taking a piece to carry needs head contact; eating a carried piece does not.")
ed(13, " Until F2.11 is in, an animal that has arrived (next bullets) may eat and drink also when its mouth stops short, so no animal starves beside its food.", "")
ed(13, "Then head contact decides the bite.", "From F2.11 on, head contact then decides the bite.")
ed(13, "- An animal eats only from a stand point where its head touches the food, water or feeder.", "- An animal eats only from a stand point where it has arrived. F2.11 repeats it with head contact.")
ed(13, "- [ ] An animal does not eat or drink through a fence, but it can reach over one. The way", "- [ ] An animal does not eat or drink through a fence. From F2.11 on, it can reach over one: the way")
ed(13, " A Brachiosaurus in a closed pen with a 3-block fence eats the high leaves of a tree outside. With leaves at 2 blocks behind the same fence it does not. No reach touches a live wire. (audit 470)", " (audit 470)")
ed(13, "Its thirst goes down bit by bit while its mouth is at the water.", "Its thirst goes down bit by bit while it drinks. F2.11 adds the test that its mouth is at the water.")
ed(13, "- A Brachiosaurus at 90 % thirst lifts its head sooner than one at 20 %", "- A Brachiosaurus at 90 % thirst stops sooner than one at 20 %")
ed(11, "#### Acceptance (both loaders)\n", """#### Acceptance (both loaders)

- An animal eats and drinks only from a stand point where its head touches the food, water or feeder. No animal starves beside food that it has arrived at.
- A Brachiosaurus in a closed pen with a 3-block fence eats the high leaves of a tree outside. With leaves at 2 blocks behind the same fence it does not. No reach touches a live wire. (audit 470)
- A Brachiosaurus that is full lifts its head at once; the time in which the head goes down fills no thirst. (audit 855)
""")
ed(13, "plays its graze behaviour (its eat clip) at a grass", "plays its graze behaviour (its eat clip, or its idle clip until it has one: the Gallimimus) at a grass")
ed(13, "grazes a grass or plant block in its reach with its eat clip.", "grazes a grass or plant block in its reach, as above.")
piece = t(13, "- [ ] Carried food piece (D760, BD-21 part G)", to="F2.14", why="needs the mouth points of F2.14; carrying itself stays in food and water")
sec[13] = re.sub(r"#### Scope: Dino VFX\n\n+(?=#### )", "", sec[13])
i = sec[14].index("#### Scope: from the audit of 2026-12-22")
sec[14] = sec[14][:i] + "#### Scope: sleep and carried food\n\nThe states come from F2.12 and F2.13. This package draws them.\n\n" + zzz + "\n" + piece + "\n\n" + sec[14][i:]
assert sec[13].count("(eater id, group id, dominance, join time)") == 2
sec[13] = sec[13].replace("(eater id, group id, dominance, join time)", "(eater id, join time; F2.@ adds the group and its dominance)")
ed(13, "  - The carnivore rules stay: rank order and scavenging.", "  - The carnivore rules stay: scavenging, and from F2.@ on the rank order.")
ed(13, "F2.3 owns the claim map and the rule.", "F2.13 owns the claim map and the rule.")
ed(13, " The herd fallback budget does the same.", "")
ed(13, "a stuck need walk or leader journey first asks", "a stuck need walk first asks")
t(13, "- Herd followers do not need it.", "paths of slot followers", "out")
ed(13, "#### Scope: herd rules\n\n##### Spacing and bodies\n", "#### Scope: spacing at a source\n")
ed(13, "while a member stands on its spot", "while an animal stands on its spot")
ed(13, "Danger and the herd rules still come first.", "Danger still comes first, and from F2.@ on the rules of the group.")
ed(13, "- **Thirst transitions.** Remove the water from a healthy Triceratops herd.\n  - Each member passes", "- **Thirst transitions.** Remove the water from four healthy Triceratops.\n  - Each one passes")
ed(13, "No member attacks the fence.", "None attacks the fence.")
ed(13, "- **Herd at one tree.** A herd of six Gallimimus", "- **Six at one tree.** Six Gallimimus")
ed(13, "in their reach band, eats from six different blocks.", "in their reach band, eat from six different blocks.")
ed(13, "Their stand points keep the 2.2-block spacing.", "Their stand points keep the minimum spacing of F2.2.")
ed(13, "- **Idle grazing.** A content Gallimimus herd of 6 with hunger at 0.9 on a grass field idles by grazing.\n  - Each member grazes", "- **Idle grazing.** Six calm Gallimimus with hunger at 0.9 on a grass field idle by grazing.\n  - Each one grazes")
ed(13, "- A herd of six Gallimimus around one oak eats from", "- Six Gallimimus around one oak eat from")
ed(13, "- A content Gallimimus herd idles by grazing.", "- Six calm Gallimimus idle by grazing.")
ed(13, " Mates that saw it avoid the spot too.", "")
ed(13, "- A herd that failed to reach its food waits up to 600 ticks. Open the gate: a member starts", "- Four animals that failed to reach their food wait up to 600 ticks. Open the gate: one starts")

# F2.@: shared memory, what was not carried, sizes
grp["water"] = [x.replace("(a water spot that members wrote into the group memory, F2.13, or a search from the herd area)", "(a water spot that members wrote into the group memory, or a search from the herd area)").replace("(F2.13 \"A herd gathers at one source\", D385)", "(\"A herd gathers at one source\" below, D385)") for x in grp["water"]]
grp["water"].insert(0, "- The group has a memory of water and food places that its members found. F2.13 keeps the places of each single animal.")
grp["rest"].append("- By day, the leader of a grazing Gallimimus herd stands sentry with a 30 % chance every 200 to 400 ticks. Only the leader does.")
ledger.append(("F2.3", "- Sentry: leader only, 30 % per 200 to 400 ticks", GRP, ""))
grp["move"] += ["- A walk that ends because the animal rests is not an arrival.", "- Until F2.19, hunters with a group mate hunt each for itself (D1110)."]
grp["accept"].append("- The path-budget test of F2.2 runs again with a group: the searches of a leader and of its mates count, and the budget holds.")

# later packages: numbers and herd words
ed(10, "Get up: herd work.", "Get up: F2.12.")
ed(10, "- Herd clips calling, sentry and startled: herd work.", "- Clips calling, sentry and startled: F2.@ and F2.18.")
ed(18, "follow the F2.15 rule \"Calls wait for the ground\"", "follow the rule \"Calls wait for the ground\" (Scope: sounds)")
ed(18, "with the context steering: it runs", "with the group movement of F2.@: it runs")
ed(18, "A stuck member asks a herd fallback path along the heading.", "A stuck member asks for a path of its own along the heading.")
ed(18, "or when its fallback path fails.", "or when that path fails.")
ed(19, "the dominance of F2.18 sets the order", "the dominance of F2.@ sets the order")

intro = sub1(intro, "  - The herd makes at least one journey per day inside the fence.", "  - The herd moves to another place inside the fence at least once a day, for water, food or rest.")
intro = sub1(intro, "a package can start when every package in its line is done.", """a package can start when every package in its line is done.

**Tests that need a later package** run in that later package. These lines stand in an earlier one:

| Line in | What it needs | Runs in |
| --- | --- | --- |
| F2.5 | The sound of a roar for a player who joins late | F2.15 |
| F2.5 | The debug list of heard blocks. The leg record | F2.21. F2.9 |
| F2.6 | Blood from a live dinosaur, on any body part | F2.20 |
| F2.7 | No turn during a sweep or a stomp | F2.21 |
| F2.10 | Warning, pack, stalk and nesting clips in a fitting state | F2.18, F2.19, F2.21, F2.22 |
| F2.11 | The tail of a pouncing raptor | F2.19 |
| F2.14 | Dust of a ram that hits | F2.21 |
| F2.17 | The breeding line of the hover box | F2.22 |
| F2.18 | No call in a stalk, an ambush and a chase | F2.19 |
| F2.19 | The stalk distance of a remembered attacker | F2.21 |""")


ed(2, "  - Herd and IK code read block shapes directly, never through `noCollision`.", "  - Movement and IK code read block shapes directly, never through `noCollision`.")
ed(13, "No two members graze one block at the same time.", "No two graze one block at the same time.")
ed(13, "the members eat in FEED and remove the blocks they eat.", "they eat in FEED and remove the blocks they eat.")

def put(*keys):
    # The rule lines are inputs to the design, not tasks yet, so they lose the check box.
    return "\n".join(re.sub(r"^- \[ \] ", "- ", x) for k in keys for x in grp[k])


F27 = f"""### F2.@: Herds and packs

F2.@ gives each species its own group life: who belongs to a group, who leads it, how close it stays, what it does now and why it changes.

- **Size:** XL
- **Depends on:** F2.1, F2.2, F2.3, F2.12, F2.13
- **Takes from them:** the walking of F2.2, the activity ladder of F2.3, the needs and sleep of F2.12, the food and water of F2.13, and the young that follow an adult of F2.1.
- **Specs:** design section 11.9. Feature specs "Groups: herds, packs, leaders, breeding, nests" and "Dinosaur behaviour" (the healthy day of each species).
- **Research:** `research_notes/Herd and pack behaviour/` (in work since 2026-12-26 in a cloud session), `research_notes/Dinosaur AI and pathfinding plan changes/large_herd_structure.md`.
- **Research designs:** `BD-<n>` is design D<n> in `reports/Book of Dragons and FAUNA Engine designs.md`. The task plan takes the detail from there.
- **Touches:** a new group package beside `J/entity/dinosaur/behaviour/`, `Dinosaur` (behaviour lists, saved group id), species data files.

**In game:** a herd goes to water because it is thirsty and moves on because the grass is eaten. A pack lives as a pack between hunts. The six species do not look alike.

#### At a glance

- **A reason for every move.** A group moves for water, food, rest or danger. No timer sends it off.
- **Six species, six group lives.** No rule or number covers all species, unless the lead chooses that.
- **Large groups hold.** The code has no limit of 20: that was a test value. The species file sets the size, and a group above it splits.

#### Not in Beta

- Mixed groups of two species.
- Home territory and scent trails.

#### Where else group behaviour lives

| Part | Package |
| --- | --- |
| Calls, alarms, herd flight, contests for the lead, crowding, giving way | F2.18 |
| Pack hunts: roles, ring, drive and ambush | F2.19 |
| Closing up under threat, warnings, a herd whose leader fights | F2.21 |
| Play, guarding young, families that stay together in a split | F2.22 |
| A keeper who brings a lone animal into a herd | F2.23 |

#### Open: the design per species

The lead answers these for each species, one species at a time, after the research is in. No task plan starts before that.

| Species | Group size today (working value) | Design |
| --- | --- | --- |
| Gallimimus | 6 to 12 | Open |
| Triceratops | 4 to 6 | Open |
| Brachiosaurus | 3 to 5 | Open |
| Velociraptor | 3 to 6 | Open |
| Tyrannosaurus | 1 to 2 | Open |
| Dilophosaurus | 1 to 3 | Open |

- **Who** belongs: size, sexes, ages, how a group splits and joins.
- **Leading:** is there a leader, how is it chosen, what does it decide, what happens when others do not follow.
- **Distance** between mates when they feed, walk, rest and are alarmed.
- **Shape** on the move, and when a group walks in a line.
- **Reasons to move,** how far and how often.
- **Rest and watch:** together or in turns, how close, who looks out.
- **Young:** whom they follow and where they stay.
- **Two groups that meet.**
- **Between hunts,** for the hunters.

#### Rules to confirm for each species

These rules come from the old F2.2 and from other packages. A D number marks an answer of the lead. The design per species keeps, changes or drops each one. "Journey" means any move of the group to another place. "Slot", "herd area" and "graze spot" are words of the old system: the design says what takes their place, if anything does.

##### Who belongs

{put("who")}

##### Leading

{put("lead")}

##### Moving

{put("move")}

##### Young

{put("young")}

##### Rest and watch

{put("rest")}

##### Food and water

{put("water", "food")}

##### Cost and debug

{put("cost")}

#### Scope

- [ ] Each species has its own group design, answered by the lead, in the feature spec "Groups: herds, packs, leaders, breeding, nests".
- [ ] A group forms, splits, joins and is saved by the rules of its species.
- [ ] A group rests, feeds, drinks and moves for a reason that a player can see.
- [ ] Each species keeps its own distances and its own shape on the move.
- [ ] Groups work in a closed paddock, through a gate, in a forest and at water.
- [ ] A data pack that allows larger groups than the species file gets groups that still move and rest.
- [ ] The "alone" stress cause of F2.12 starts to count.

#### Known faults of the old herds

The new design must not bring these back.

{put("left")}

#### Config (defaults)

{grp["config"][0]}

| Key | Default |
| --- | --- |
{chr(10).join(grp["config"][1:])}

#### Produces

- The shared memory of a group: water and food places.
{produce_gm.replace("`GroupManager` (extended): a herd", "A herd")}

#### Art

- No new clips. Groups use the clips that each species has.

#### Acceptance (both loaders)

Tests carried over from the old packages. The design per species changes them where it changes a rule.

{put("accept")}

"""
sec["G"] = F27

# ---------------------------------------------------------------- intro, order, head, tail
intro = sub1(intro, "**Herds first.** Herds must move and behave properly before hunger, thirst, attack and flee join herd play. Every new behaviour is tested on the Gallimimus first.",
             "**One animal first.** One animal walks well (F2.2), lives by its needs (F2.12, F2.13) and only then joins a herd or a pack (F2.@). Each species is built and tested on its own; no species stands in for another.")
sec = {k: re.sub(r"\n{3,}", "\n\n", v) for k, v in sec.items()}
new_body = intro + "".join(sec[k].rstrip("\n") + "\n\n" for k in ORDER)

head = sub1(head, "| F2.1 to F2.25 | A paddock of each species", "| F2.1 to F2.26 | A paddock of each species")
head = sub1(head, "feeders in F3.5, dinosaurs in F2.13.", "feeders in F3.5, dinosaurs in F2.17.")
head = sub1(head, "F2.2 owns herd queues and stall thresholds.", "F2.2 owns stall thresholds. F2.@ owns the groups.")
a, b = head.index("### Old package numbers"), head.index("## M0. Port and foundation")
old_tab = renum(head[a:b]).replace("| Old | New |", "| Before 2026-12-22 | Now |")
old_tab = sub1(old_tab, "The packages from M2 on were split and numbered again on 2026-12-22, in build order. Old reports, handoffs, task plans and code comments keep the old numbers, and some old numbers now belong to another package. Read an old number with this table.",
               "The packages from M2 on were numbered again on 2026-12-22 and M2 once more on 2026-12-26, each time in build order. Old reports, handoffs, task plans and code comments keep the old numbers, and some old numbers now belong to another package. Read an old number with the table of its date.")
# the left column of the old table keeps its own numbers
src_rows = [l for l in head[a:b].split("\n") if l.startswith("| ")]
new_rows = [l for l in old_tab.split("\n") if l.startswith("| ")]
for s, n in zip(src_rows[1:], new_rows[1:]):
    if s.startswith("| ---"):
        continue
    old_tab = old_tab.replace(n, "| " + s.split(" | ")[0][2:] + " | " + n.split(" | ", 1)[1], 1)
old_tab = sub1(old_tab, "| F2.5 part A | F2.2 |", "| F2.5 part A | F2.2 walking and pathfinding, F2.7 herds and packs |")
old_tab = sub1(old_tab, "F2.18 calls, leaders and rivals, F2.19 hunting", "F2.7 leaders and joining, F2.18 calls, alarms and rivals, F2.19 hunting")
titles = {k: re.match(r"### F2\.\d+: (.+)", v)[1] for k, v in sec.items() if k != "G"}
tab2 = "| 2026-12-22 to 2026-12-26 | Now |\n| --- | --- |\n| F2.2 | F2.2 walking and pathfinding, F2.7 herds and packs |\n" + "".join(
    f"| F2.{o} | F2.{MAP[o]} {titles[o][0].lower() + titles[o][1:]} |\n" for o in sorted(MAP)) + "| F2.18 | F2.18 calls, alarms and rivals, F2.7 leaders and joining |\n\n"
k = old_tab.index("| Before 2026-12-22 | Now |")
old_tab = old_tab[:k] + tab2 + old_tab[k:]
rest_head = head[b:]
new_head = renum(head[:a]) + old_tab + renum(rest_head)

for a_, b_ in [
    ("- F2.2 adults join a juvenile's fight", "- F2.@ adults join a juvenile's fight"),
    ("The F2.2 group join accepts a tame on roam free", "The F2.@ group join accepts a tame on roam free"),
    ("- F2.12 bed (D738) and F2.2 rest pull:", "- F2.12 bed (D738) and F2.@ rest pull:"),
    ("- F2.2 juvenile companion (D736):", "- F2.@ juvenile companion (D736):"),
    ("- F2.2 roam free (D735):", "- F2.@ roam free (D735):")]:
    tail = sub1(tail, a_, b_)
assert tail.count("the M2 acceptance lists of F2.1 to F2.25 pass") == 3
tail = tail.replace("the M2 acceptance lists of F2.1 to F2.25 pass", "the M2 acceptance lists of F2.1 to F2.26 pass")
# register rows that are about groups point at the new package
GROUP_ROWS = ["D1110", "D36", "D40", "D56", "D111", "D273", "D437", "D478", "D732", "D736", "D1094", "D1106", "D1107", "D1108", "D1109", "D1112", "D1113",
              "D1114", "D1116", "D1117", "D1118", "D1196", "D1198", "D1199"]
rows = tail.split("\n")
for d in GROUP_ROWS:
    n = [i for i, l in enumerate(rows) if l.startswith(f"| {d} |")]
    assert len(n) == 1, d
    c = rows[n[0]].split(" | ")
    if d == "D273":
        c[1] = c[1].replace("F2.13", G)
        rows[n[0]] = " | ".join(c).replace("F2.2 adds a herd water trip", "F2.@ adds a herd water trip")
        continue
    assert "F2.2" in c[1], (d, c[1])
    c[1] = re.sub(r"F2\.2(?!\d)", G, c[1])
    rows[n[0]] = " | ".join(c)
tail = "\n".join(rows)
tail = sub1(tail, 'What the build leaves open stands under "Carried from F2.2" in F2.6, F2.10, F2.12, F2.13, F2.18, BH.1 and BH.2.',
            'What the build leaves open stands under "Carried from F2.2" in F2.6, F2.10, F2.12, F2.13, BH.1 and BH.2, and under "Known faults of the old herds" in F2.@.')
tail = tail.replace("F2.5 to F2.8, all open packages", "F2.5 to F2.7 and F2.8, all open packages")
for d, a_, b_ in [("D72", "F2.2", "F2.22"), ("D430", "F2.2, F2.17", "F2.17, F2.22"), ("D751", "F2.12", G), ("D773", "F2.12", G), ("D858", "F2.12", G), ("D863", "F2.13", G)]:
    tail = sub1(tail, f"| {d} | {a_}", f"| {d} | {b_}")
tail = sub1(tail, "- F2.12 reunion (D751):", "- F2.@ reunion (D751):")
tail = sub1(tail, "Load A, Load B, herd AI for 20 animals) on", "Load A, Load B, herd AI for 20 animals; now a gate of F2.@) on")
tail = tail.rstrip("\n") + "\n- **2026-12-26 (draft, waits for the lead's review):** M2 in a new order: one animal walks, then lives by its needs, then joins a herd or a pack. F2.2 becomes walking and pathfinding and opens again. New package F2.@ herds and packs. Needs and food move up to F2.12 and F2.13. The marching system of the old F2.2 (wedge, bands, slots, timed journeys, graze spots) is out.\n"
# this changelog line tells how an earlier numbering went, so its numbers stay
told = "The body-part package is split into F2.5 to F2.8, so the later M2 packages move up by 3: F2.6 to F2.21 of earlier the same day are now F2.9 to F2.24."
tail = renum(sub1(tail, told, "@TOLD@"))
new = new_head + renum(new_body) + sub1(tail, "@TOLD@", told.replace("split into F2.5 to F2.8", "split into F2.5 to F2.8 (numbers of that day)"))
assert "@" not in re.sub(r"[^F]@", "", "".join(re.findall(r"F2\.@", new))) and "F2.@" not in new
# ---------------------------------------------------------------- repairs after the second Codex review (NEW numbers, on the final text)
def P(n, a, b, count=1):
    global new
    i = new.index(f"\n### F2.{n}: ")
    j = re.compile(r"\n### |\n## ").search(new, i + 5).start()
    part = new[i:j]
    assert part.count(a) == count, (n, part.count(a), a[:100])
    new = new[:i] + part.replace(a, b) + new[j:]

def cutscope(n, a, b, text):
    global new
    i = new.index(f"\n### F2.{n}: ")
    x = new.index(a, i); y = new.index(b, x)
    new = new[:x] + text + new[y:]

# F2.2: the removal in an order in which every step builds and plays
P(2, "Its lines about one animal below are built.", "A ticked line below is built, with herd code around it. The table \"Where the code differs today\" lists the exceptions found so far. Read the code of a rule before you build on it.")
cutscope(2, "#### Scope: take the herd code out\n", "#### Rules already decided\n", """#### Scope: take the herd code out

The steps stand in build order. After each one the mod builds, its tests run and the game is playable. The old herds work until step 7.

- [ ] **1. Tests and an old world first.** Save a world with herds from the 0.0.36 build. Give every test of one body a fixture of its own.
  - 55 GameTest classes and helpers import the herd package. 22 more use its test scenes without an import. `HerdGameTests` also holds growth, health and eating tests that stay.
  - 59 unit-test files lie in the herd package, with 853 lines in the required-test list. 5 unit tests outside it import it.
- [ ] **2. Body shape and physical rules.** These classes get a home of their own, outside the herd package: `BlockReads`, `BodyFit`, `PathProbe`, `ProbeGrid`, `GroundSupport`, `NodeSupport`, `BodyMove`, `MoveOperation`, `BodyOperations`, `JumpFlight`, `ClimbOut`, `LedgeSearch`, `TurnCircle`, `TurnRoom`, `SpeedStep` and `CornerCost`.
  - `BodyFit`, `BodyOperations`, `JumpFlight`, `ClimbOut` and `SpeedStep` call classes that go. Cut those calls first. The chase pace in `SpeedStep` is behaviour, not body.
  - Lifted out of classes that go: the step rule of `BodyGuard` (no step onto a fence or another shape that does not carry the body), the speed law and the moving threshold of `GroundSpeed`, and the fall speed that `JumpFlight` reads.
- [ ] **3. One move control for one animal.** `HerdMoveControl` drives every dinosaur today. The new one decides which of walk, jump, climb-out and backing up moves the body, and starts the climb-out of a swimmer (`LedgeSwimmer`).
  - Turn gate, turn easing, bend brake, backing up, stuck detection and the stuck ladder are judged again against the rules below. No herd call stays in them.
- [ ] **4. The measured area for one animal.** `RoomRecords` and `RoomFills` can measure for one animal, but no lone animal asks. F2.17 ("Needs more room") and F2.21 (flight in a pen) read it. It is no rule for where an animal may go: a Velociraptor or a Gallimimus strolls over an unpowered fence that it can jump (D754; lead, 2026-12-27).
- [ ] **5. Two dinosaurs close to each other.** The bodies do not walk into each other: they push apart by weight, as today (`BodyPush`), and a path does not end in a standing body. There is no fixed gap. How close two animals stand comes from what they do: a pair, a family, a fight, a group (F2.10, F2.21, F2.22). `HerdSpacing` stays with the old herds and goes with them.
  - An animal that waits behind another one does not count as stuck. Today that works only inside a herd.
  - In a passage for one, the animal that is in it goes first. If none is, the one in more need goes, then the heavier one, then the one with the lower entity id. If two have met inside, the other backs out where it has room (lead, 2026-12-27).
- [ ] **6. Needs, young and readers.** 27 classes of the mod outside the herd package import it (tests not counted). Those that steps 2 to 5 did not free get a one-animal path here:
  - Paths: `DoorAim`, `FenceAwareNavigation`, `FenceAwareNodeEvaluator`, `JumpEdge`, `PathFollow`, `PathSearch`, `StepRule` and `StraightWay`.
  - Body: `Dinosaur`, `BodyPush`, `DinoBodyRotationControl`, `SwimEffort`, `SwimTravel`, `WaterNodes`, `WaterProbe`.
  - Needs: `Drink`, `EatFromMeatFeeder`, `FoodWay`, `Rest`, `DinoNeedsUtils` (stamina).
  - Clips, tools and data: `DinoOneShots`, `MovementGait`, `DebugStick`, `LabHatchling`, `ModLangProvider` and the block-change mixin of each loader.
  - Readers that go through `Dinosaur`: `ChaseWalk`, `DinosaurLookAtTarget`, `CarnivoreDinosaur`, `DinoStatus`, `DinoAnimator` and `DinosaurRenderer` (leader crown).
  - The sleep test in `HerdNeeds`, the young that follow an adult (`CalfFollow`) and the parent that goes back for its young (`YoungGuard`) stay. Their herd questions go.
- [ ] **7. The herd classes go**, with their tests: joining, leader, journeys, wedge, bands, slots, trail, graze spots, jam repairs, the look at a newcomer and the companion of a young (D736). F2.7 designs what comes back.
  - In the same task: the test registrations of both loaders, the generated test data, the required-test list and the protected-file list. The build fails when one of the two lists names a file that is gone.
  - Until F2.7, no adult belongs to a herd. It wanders, drinks, eats and rests on its own. A young still follows its parent or an adult near it (F2.1).
  - The group sizes and dominance values in the species files stay for F2.7.
- [ ] **8. The old world loads.** The world of step 1 loads with no error and no lost animal, and again after a save. The save container keeps keys that no code reads, so the old herd keys stay. A spawn egg and a change of dimension still drop them. F2.7 decides if it reads them.

#### Where the code differs today

A check of the ticked lines against the code on 2026-12-26. The task plan settles each row: change the code, or write the built value into the rule. The values are start values.

| Rule | The code today |
| --- | --- |
| Minimum spacing, waiting | Only for members of a herd, also between two herds. Members that pass each other can be let through (step 5) |
| Stuck after 60 ticks with less than 2 blocks | Slow species get a longer window: 79 ticks for a Triceratops, 85 for a Brachiosaurus. An animal that wants to walk slowly needs less way. Near the end of its path an animal does not count as trying |
| The sideways run of the stuck ladder lasts 60 ticks | It can end early, and lasts up to 120 while another animal blocks it |
| Room to turn at every angle | Tested in steps of at most 15°. A torso box that is already in a block is left out; with both in a block there is no room |
| Search limit of 200 places | On land. In deep water a search may look at 560 |
| No animal stops in one tick | Lying down stops it at once, and so does a step that is not safe. Nothing uses the exemption for a charge or a pounce yet |
| Sprint limit by stamina | It knows a chase that has started, not a flight. F2.21 adds the flight |
| A get-up with no clip plays idle in development only | It plays idle in every build |
| Turning circle above the walk speed | A second circle acts at the walk, and the two blend |
| A tight turn stops, or starts the reverse | An animal can keep its pace through a turn. The reverse does not start when the way back is blocked |
| Idle clip below the moving speed | The gait is held for a moment, and an animal that speeds up shows the walk sooner |
| Area fills run first in, first out | A fill that has to wait, or whose animal jumps or falls, is skipped until it can run |
| A second search in a tick sets "throttled" | It reports "refused", like a search that the budget refuses. A new path to the same goal needs the budget too |
| Step height 2.5 for the Brachiosaurus | For an adult of normal size. It grows with the animal |
| The ladder does not try the same lane again | It picks at random between equal runs, so it can |
| A changed block gives a new path at the next tick | It can come later: after a fence report, in a jump, or when the budget is used up |
| The debug commands `pin`, `again` and `clear` each search | `clear` only removes the pin. `pin` needs a position |
| Unknown ground is measured when it is loaded | When the game also ticks its animals there |
| One cache serves every block look-up of a search | Some look-ups still read the level directly |

""")
P(2, "  - Split the clearance box by job: torso width for paths, whole model for spacing.", "  - Split the clearance box by job: torso width for paths, the trunk from chest to hip for spacing.")
P(2, "- Box-aware nodes. Vanilla pushing keeps bodies apart.", "- Box-aware nodes. Two bodies that touch push each other apart by their weight.")
P(2, "Two cases in open ground also use the slow steps: a goal right beside the animal, and the look at a newcomer. It never", "In open ground it also uses the slow steps for a goal right beside it. It never")
P(2, "  - No idle variants while the animal walks.", "  - No idle variants while the animal walks.\n  - An animal that sits, lies or sleeps does not move its feet. No walk starts before it stands.")
P(2, " Each new result, stale mark or eviction of a record sets the F2.17 room state of the animals that read it at once; F2.17 charges the cramped step at most once a day.", " Each new result, stale mark or eviction of a record calls `RoomRecords.onChange`. F2.17 sets the room state from it.")
P(2, "  - A block by mates is waiting. Stuck starts", "  - A block by another animal is waiting. Stuck starts")
P(2, "- [x] Leaves that a walking dinosaur breaks drop", "- [x] Leaves that a running dinosaur breaks drop")
P(2, " The one longer search of F2.6 has its own cap, 4 times as high (audit 540).", " F2.6 adds one longer search with its own cap, 4 times as high, and tests it (audit 540).")
P(2, "- A lone animal in a closed pen strolls for one in-game day: no walk target lies outside the pen.", "- A calm Velociraptor whose stroll target lies behind an unpowered fence within its jump rise jumps it. A fence above its jump rise, or a powered one, holds it.")
P(2, "walks, drinks, eats, rests and gets up for one in-game day with no herd class in the jar.", "walks, drinks, eats, rests and gets up for one in-game day with no herd class in the jar. This checks what exists today; F2.5 and F2.6 rebuild needs and food.")
P(2, "- A world with a saved herd from the 0.0.36 build loads: every animal is there, and the log has no error.", "- A world with a saved herd from the 0.0.36 build loads, saves and loads again: every animal is there, and the log has no error.\n- A Gallimimus with no herd jumps a fence to drink, and its young cannot follow: it goes back to the young.")
P(2, "- An animal held for 60 ticks starts the ladder.", "- An animal held for its whole stuck window starts the ladder.")
P(2, "starts the ladder at 60 counted ticks. (audit 874)", "starts the ladder at the end of its stuck window. (audit 874)")

# F2.3
P(3, "Each rule is a start condition with its own GameTest.", "Each rule is a start condition with its own GameTest. A rule about a behaviour that does not exist yet uses a test behaviour.")
P(3, "  - A shifted member keeps its own window and naps alone, also in a herd.", "  - An animal with a shifted window keeps its own window. F2.7 tests it inside a herd.")
P(3, "| Herd sway stays on |", "| The sway of F2.2 stays on |")
P(3, "| Greet a mate | 1 | clip length, cooldown 1,200 | Speak clip, species that have it |", "| Greet an animal of its species within 8 blocks | 1 | clip length, cooldown 1,200 | Speak clip, species that have it |")
P(3, "| Herbivores only. See \"Idle grazing\" |", "| Herbivores only. Off until F2.6 brings \"Idle grazing\" |")
P(3, "a fixture pool with a rare act (cooldown 3,600) and a filler act, and a random source", "a fixture pool with a rare act (cooldown 3,600) and two filler acts, and a random source")

# F2.5
P(5, " Every species has a rest clip already.", " The Gallimimus has only a standing pose as its rest clip, so it stands while it rests until F2.12 brings the clip. The Brachiosaurus lies down with a stand-in pose (Art list).")
P(5, "Every player gets the hover box.", "Every player gets the hover box (F2.17).")
P(5, "| The journey start needs 75 % stamina after a 2 to 5 minute gap |", "| Start value for playtest |")
P(5, "the wound clock (D707) listens to it.", "the wound clock of F2.16 (D707) listens to it.")
P(5, "It adds no stress. F2.5 caps the rest part of contentment (BD-16 rule 4).", "It adds no stress. F2.17 caps the rest part of contentment (BD-16 rule 4).")
P(5, "so a herd settles one at a time.", "so animals that lie near each other settle one at a time.")
P(5, "so a herd that loads together does not work in one tick.", "so animals that load together do not work in one tick.")
P(5, " An animal that only lifts its head after a noise stays down.", " An animal that only lifts its head after a noise stays down (F2.21 brings the noise and tests it).")
P(5, "- [ ] A sleeping, thirsty herd costs nothing.", "- [ ] Sleeping, thirsty animals cost nothing.")
P(5, " The planned slow walk under a warning roar goes on. (audit 373)", " (audit 373)")
P(5, "- [ ] A herd is rested after a night that you slept through.", "- [ ] Animals are rested after a night that you slept through.")
P(5, "- One animal of each species lies down in its own sleep window, or in both of them, within its own offset, and gets up after it.", "- One animal of each species goes to sleep in its own sleep window, or in both of them, within its own offset, and gets up after it. A species with a usable clip lies down.")

# F2.6
P(6, "  - Each spot is a stand point from which the head touches the tray (F2.6 head contact).", "  - Each spot is a stand point at which the animal has arrived at the tray (\"Head contact and arrival\").")
P(6, "When a spot frees, the queue picks the next eater. From F2.7 on, the higher dominance goes first within one group (the leader first), then the longest wait. Between groups and species, the longest wait goes first.", "When a spot frees, the animal that has waited longest eats next. From F2.7 on, the higher dominance goes first within one group (the leader first), then the longest wait.")
P(6, "never targets a mate for food.", "never targets an animal of its own species for food.")
P(6, "lies inside a mate's spacing. The first free block wins.", "lies inside another animal's spacing. The first free block wins.")
P(6, "  - A starving animal does not eat a mate.", "  - A starving animal does not eat its own species.")
P(6, "A herbivore that is content or idle plays its graze behaviour", "A herbivore in IDLE plays its graze behaviour")
P(6, "a herbivore that is content or idle grazes a grass", "a herbivore in IDLE grazes a grass")
P(6, "- **Graze moves:** a grazer starts a graze move at 8 blocks from its spot and stops at 4.\n", "")
P(6, "- The animal finds a stand point from which its mouth reaches. Each species has a reach envelope and a contact tolerance.", "- The animal finds a stand point from the reach envelope of its species. The envelope and a contact tolerance are measured on the model here; F2.13 uses them for contact.\n- The server decides contact, from the envelope, also with no player near. The neck that a player sees follows that decision.")
P(6, "an eater latches onto a dropped item once its head reaches it and holds until the item drifts 0.5 block past contact", "an eater latches onto a dropped item once it has arrived at it and holds until the item drifts 0.5 block past that reach")
P(6, "- The animal walks there, plays its drink clip to the end and refills bit by bit (audit 855).", "- The animal walks there, plays its drink clip and refills bit by bit until it is full (audit 855).")
P(6, "the animal takes one serving at head contact:", "the animal takes one serving when it has arrived:")
P(6, "F2.22 builds the parent carry, and this package draws the piece (BD-21 parts A, B, E, F).", "F2.22 builds the parent carry, and F2.14 draws the piece (BD-21 parts A, B, E, F).")
P(6, "- **Route stats (BD-33, rows M75b, B64b):** each animal counts", "- A walk that ends because the animal rests is not an arrival.\n- **Route stats (BD-33, rows M75b, B64b):** each animal counts")
P(6, "When it is full, it lifts its head: the drink clip blends out, so a small drink is short and a very thirsty animal goes on, through a second round of the clip if it must. The time in which the head goes down does not count as drinking (Brachiosaurus about 5 s).", "When it is full, the drink clip blends out, so a small drink is short and a very thirsty animal goes on, through a second round of the clip if it must. From F2.13 on, the time in which the head goes down does not count as drinking (Brachiosaurus about 5 s).")
P(6, "- [ ] Open the gate, and the hungry herd walks to the feeder within seconds.", "- [ ] Open the gate, and the hungry animals walk to the feeder within seconds.")
P(6, "- [ ] A herd that sees food behind its closed fence does not slow down the herd next door.", "- [ ] Animals that see food behind their closed fence do not slow down the paddock next door.")
P(6, "a 5.25-block open edge gives 3 Gallimimus spots (1.25 wide, gap 0.5).", "a 5.25-block open edge gives 3 spots for a test body 1.25 wide (gap 0.5).")
P(6, "  - It does not attack a live fence (F2.6 test, linked here, not repeated). With the fence unpowered, the F29 fence break still follows only its own 50 % rule.", "  - It does not attack a live fence (tested in F2.5).")
P(6, "- A Brachiosaurus with 6 walled-in feeders:", "- The path-budget test of F2.2 runs again with animals that look for food and water: failed searches and second attempts count, and the budget holds.\n- A Brachiosaurus with 6 walled-in feeders:")
P(6, "- A Brachiosaurus with 6 walled-in feeders:", "- A Brachiosaurus with 6 walled-in food sources (test feeders until F3.5):")
P(6, "- A Brachiosaurus at 90 % thirst stops sooner than one at 20 %, and both are full.", "- Two Brachiosaurus that already drink, one at 90 % and one at 20 % thirst: the first stops sooner, and both are full.")

# F2.7: what the first pass lost, and tests with normal group sizes
P(7, "- **A leader that does not tick** for 100 ticks while its members do is replaced by the strongest member that ticks.", "- **A leader that does not tick** for 100 ticks while its members do is replaced by the strongest member that ticks. The move that it led ends.\n- A leader that is dragged away brings its group along. A leader that is outside its pen on its own eats and drinks there alone and goes home.")
P(7, "- Herd journey and fallback path requests use", "- A member far behind asks for a path of its own. It keeps its place in the line while its asks are at most 20 ticks apart.\n- A group path lines up with an open gate like the path of one animal (F2.2).\n- Herd journey and fallback path requests use")
P(7, "- A 20-animal herd passes a 2-wide corridor in single file and regroups.", "A test of one herd that is larger than the species file allows raises the maximum for the test, and sets it back at the end. The tests of the limit itself keep the normal maximum.\n\n- A 20-animal herd passes a 2-wide corridor and regroups.")
P(7, "- A Velociraptor with wolf DNA counts as lonely with 3 mates near it (minimum 5). An unedited one does not.", "- A Velociraptor with wolf DNA (minimum 5) and 3 mates near it lacks company. An unedited one does not. Neither gets the \"alone\" stress: that needs an animal with no other adult (D271).")
P(7, "- A zombie 5 blocks from a sleeping herd, with no target: the herd sleeps on. It attacks one member: the herd wakes. (audit 545)", """- A zombie 5 blocks from a sleeping herd, with no target: the herd sleeps on. It attacks one member: the herd wakes, and no awake member goes to sleep. 200 ticks after its last attack it no longer blocks sleep; the cooldown after damage still counts for the animal that was hit. (audit 545)
- A player skips two nights: a Triceratops herd has no sleep debt. A herd with a hunter beside it that attacks a member counts both as lost. (audit 784)
- A member far behind that asks every 20 ticks gets its path.
- A fenced Gallimimus herd ends each move at its goal, not because it made no progress.
- A 30-block fence row across the way of a herd: each member whose route passes within 8 blocks gets one new path to its old goal, the others none, inside the budgets. (BD-37, row B61a)
- A herd that walks to the edge of the loaded land for 2,400 ticks loads no chunk. (audit 683)""")

# F2.8 to F2.26: owners, order and herd words
P(8, "- **Depends on:** F1.14, F2.3, F2.4", "- **Depends on:** F1.14, F2.3, F2.4, F2.5")
P(8, "and the final model scale of F2.4.", "the final model scale of F2.4, and the sleep of F2.5.")
P(8, "- [ ] Half of a herd sleeps on its other side,", "- [ ] Half of all animals sleep on their other side,")
P(8, "- A client that joins during a roar hears it at the synced tick, with no sound packet.", "- A client that joins during a roar sees it at the synced tick. How it hears the rest is a test of F2.15.")
P(8, "- For each attack clip, with its short blend", "- For each attack clip that has a marker (the ram has none), with its short blend")
P(9, "- **Depends on:** F2.4, F2.5, F2.8", "- **Depends on:** F2.4, F2.5, F2.7, F2.8")
P(9, "and the pose state and the bake tables of F2.8.", "the pose state and the bake tables of F2.8, and the groups of F2.7 for the check that a body part is no member.")
P(12, "- **Depends on:** F2.8", "- **Depends on:** F2.5, F2.8, F2.10")
P(12, "- **Takes from them:** the pose state", "- **Takes from them:** the rest and sleep states of F2.5, the flinch of F2.10, the pose state")
P(13, "| 9 | Neck reach | client | Brings the snout to the water or food surface. |", "| 9 | Neck reach | client | Brings the snout to the water or food surface. It draws the contact that the server decided (F2.6) |")
P(15, "- [ ] Gameplay sounds (roars, calls) start from server clip events, not only from keyframes, because Dynamic FPS skips frames.", "- [ ] Gameplay sounds (roars, calls) start from server clip events, not only from keyframes, because Dynamic FPS skips frames. A player who arrives in the middle of a roar hears the rest of it, started by the client from the synced pose state.")
P(16, "such a shot leaves a puncture (F2.12, D794)", "such a shot leaves a puncture (F2.16, D794)")
P(17, "feeding claims and contentment on (F2.5 budget).", "feeding claims and contentment on (F2.6 budget).")
P(18, "In Beta, dominance only decides which animal leads (F2.7, D486).", "In Beta, dominance decides which animal leads and who eats first (F2.7, D486).")
P(18, "  - A call that F2.15 holds while the animal is in the air", "  - A call that this package holds while the animal is in the air")
P(19, "A pack leader never switches by score (F2.18).", "A pack leader never switches by score (\"Lost target\" above).")
P(20, "- **Depends on:** F2.1, F2.5", "- **Depends on:** F2.1, F2.5, F2.17")
P(20, "- **Takes from them:** the needs of F2.5,", "- **Takes from them:** the needs of F2.5, the hover box of F2.17,")
P(21, "the 12-block stalker line below,", "the 12-block stalker line of F2.19,")
P(21, "at the tight slot spacing (personal space + 1).", "at the close distance of its species (F2.7).")
P(21, "| Dilophosaurus | its intimidate clip | `spit` (F2.20) |", "| Dilophosaurus | its intimidate clip | `spit` (F2.24) |")
P(21, "In a pack only the leader warns. Members hold their slots.", "In a pack only the leader warns. Members stay where they are.")
P(21, "The members hold their slots, as in the warning.", "The members stay where they are, as in the warning.")
P(21, "- A T. rex that roars its warning over a slow walk keeps walking. (audit 373)", "- A T. rex whose warning clip starts over a slow walk that has another reason keeps walking: the rest rule of F2.5 does not stop it. A display at a player stops it first (\"A player target starts the display\"). (audit 373)")
P(24, "while the members hold their slots.", "while the members stay where they are.")

new = sub1(new, "Rule 162 of F2.8 gives other mods", "Rule 162 of F2.9 gives other mods")
new = sub1(new, "- F2.7 adults join a juvenile's fight:", "- F2.22 adults join a juvenile's fight:")
new = sub1(new, "Answered 2026-11-30 (lead): with F2.2 |", "Answered 2026-11-30 (lead): with the herds (now F2.7) |")
new = sub1(new, "it is solved later, with the herds (F2.2) |", "it is solved later, with the herds (F2.7) |")
new = sub1(new, "The old body-part package F2.8 is split into four, F2.8 to F2.26 |", "The old body-part package is split into four, now F2.8, F2.9, F2.10 and F2.26 |")
new = sub1(new, "and refuses to breed (F2.22) and to bond (F2.23).", "and refuses to breed (F2.22) and to be fed by hand (F2.23).")
x = new.index("**Tests that need a later package** run"); y = new.index("| F2.19 | The stalk distance", x); y = new.index("\n", y) + 1
new = new[:x] + """**Tests that need a later package** run in that later package. These lines stand in an earlier one:

| Line in | What it needs | Runs in |
| --- | --- | --- |
| F2.5 | Lying down and getting up of a species that has no lying pose or get-up clip yet | F2.12 |
| F2.6 | The mouth touches the food, the water or the item | F2.13 |
| F2.7 | The call of an animal that lacks company | F2.18 |
| F2.8 | The sound of a roar for a player who joins late | F2.15 |
| F2.8 | The debug list: the heard block and the arrow hit. The leg record | F2.21. F2.11 |
| F2.9 | Blood from a live dinosaur, on any body part, and the land claim that forbids it | F2.20 |
| F2.10 | No turn during a sweep or a stomp | F2.21 |
| F2.12 | Clips in a fitting state: calls and startle. Stalk and pounce. Warning. Nesting. Spit | F2.18. F2.19. F2.21. F2.22. F2.24 |
| F2.12 | The dust and the sound of a footstep | F2.14, F2.15 |
| F2.13 | The tail of a pouncing raptor | F2.19 |
| F2.14 | Dust of a ram that hits, dry and in rain | F2.21 |
| F2.16 | The scratch of a real ram | F2.21 |
| F2.17 | The breeding line of the hover box | F2.22 |
| F2.17 | The server tick with calls on. The warning line before the water line | F2.18. F2.21 |
| F2.18 | No call in a stalk, an ambush and a chase. The pack attack call | F2.19 |
| F2.18 | A player in view startles no animal | F2.21 |
| F2.19 | The stalk distance of a remembered attacker | F2.21 |
| F2.21 | Spit that a fence, bars or a pane stop | F2.24 |
""" + new[y:]

(ROOT / BL).write_text(new, encoding="utf-8", newline="\n")
json.dump(ledger, open(OUT / "ledger_moves.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)

# ---------------------------------------------------------------- the other files
def write(p, t):
    (ROOT / p).write_text(t, encoding="utf-8", newline="\n")


p = "docs/plan/feature-specs.md"
s = show(p)
s = sub1(s, "It ties F2.12 (needs), F2.2 (groups) and F2.21", "It ties F2.12 (needs), F2.@ (groups) and F2.21")
s = sub1(s, "**Built by:** F2.3, F2.12, F2.13, F2.17, F2.18 and F2.22.", "**Built by:** F2.3, F2.12, F2.13, F2.@, F2.17, F2.18 and F2.22.")
s = sub1(s, "**Built by:** F2.1, F2.5, F2.6, F2.7, F2.8, F2.9 and F2.16.", "**Built by:** F2.1, F2.2, F2.5, F2.6, F2.7, F2.9, F2.16 and F2.8.")
s = sub1(s, "**Built by:** F2.2, F2.18, F2.19, F2.21, F2.22 and F2.23.", "**Built by:** F2.@, F2.18, F2.19, F2.21, F2.22 and F2.23.")
s = sub1(s, "**Engineering:** backlog F2.2.", "**Engineering:** backlog F2.@.")
s = sub1(s, "F2.18 supplies dominance.", "F2.@ supplies dominance.")
s = sub1(s, "- Below the group minimum, stress rises over time. \"Alone\" becomes urgent after 3 in-game days (72,000 ticks).", "- An adult with no other adult of its species in its group gets stress over time (D271). A group below its minimum gets none, but it lacks company.")
s = sub1(s, "- **Spacing.** Mates keep space from snout to tail.\n", "")
s = sub1(s, "- **Herds.** A Gallimimus herd grazes over a wide area. Then it follows its leader on a journey as a wedge, or in single file through a corridor.",
         "- **Herds.** A herd moves for a reason: water, food, rest or danger. Each species has its own way to live together. The design per species is open (F2.@).")
s = sub1(s, "- **Formation.** A wedge in open ground, at most 3 abreast. Single file in corridors.\n", "- **Shape and distance.** Open, per species (F2.@).\n")
s = sub1(s, "- **Journeys.** Every 2 to 5 minutes, 156 to 314 blocks. The leader waits at most 10 s for stragglers.\n", "- **When and how far a herd moves.** Open, per species (F2.@). No timer starts a move.\n")
s = sub1(s, "| Travelling with the herd | The leader starts a journey every 2 to 5 minutes, or a need pulls it outside the herd area | The leader arrives, and the herd settles to graze |",
         "| Travelling with the herd | Water, food, rest or danger moves the herd. Open, per species (F2.@) | The herd arrives |")
s = sub1(s, "| Keeping together (spacing, wedge, single file) | Always, while in a herd or pack | Never |", "| Keeping together (distance and shape per species, open) | Always, while in a herd or pack | Never |")
s = sub1(s, "The pack roams behind the leader in a wedge and naps together.", "The pack roams with its leader and naps together.")
s = sub1(s, "Grazes low plants in its herd area. Holds a spot for 30 to 90 s, then moves a short way. Drinks", "Grazes low plants. Drinks")
s = sub1(s, "| Travel | Travels behind the leader every 2 to 5 minutes |", "| Travel | Open (F2.@) |")
s = sub1(s, "| Pace | Slow, heavy (speed 0.35). Graze walk 0.6, journey 0.8, catch-up 1.2 of base |", "| Pace | Slow, heavy (speed 0.35) |")
s = sub1(s, "The herd grazes spread over its herd area: radius 14.4 blocks for 5 animals (1.2-wide body). Each keeps a spot 30 to 90 s |", "The herd grazes together. How far apart is open (F2.@) |")
s = sub1(s, "| Leader | Moves every 20 to 40 s. Starts a journey every 2 to 5 minutes with a call. Stands sentry while the herd grazes |", "| Leader | Open (F2.@) |")
s = sub1(s, "| Pace | Fast and light (speed 0.75). Graze walk 0.6, journey 0.8, catch-up 1.2 |", "| Pace | Fast and light (speed 0.75) |")
s = sub1(s, "| None | Wedge travel, sentry,", "| None | Herd travel, sentry,")
s = sub1(s, "| Night | No journeys from sunset. Members leave their slots, spread out and lie down.", "| Night | The herd stays in one place from sunset, and its members lie down.")
s = sub1(s, " In a short daytime pause, members lie in their travel places (D773).", " In a short daytime pause, members lie down where they stand (D773).")
s = renum(s)
i = s.index("**Engineering:** backlog F2.3, F2.5, F2.6, F2.17, F2.18 and F2.22 (new package).")
k = s.index("\n", i); l = s[i:k]
for a_, b_ in [("the idle pool (from F2.5)", "the idle pool (F2.3)"), ("the stress-band idle shift (from F2.12)", "the stress-band idle shift (F2.5)"), ("stress and company\", F2.2 and F3.5)", "stress and company\", F2.6, F2.7 and F3.5)")]:
    l = sub1(l, a_, b_)
s = s[:i] + l + s[k:]
write(p, s)

p = "docs/plan/art-list.md"
s = show(p)
s = sub1(s, "feeders (F3.5) and dinosaurs (F2.13)", "feeders (F3.5) and dinosaurs (F2.17)")
for x in ("| Sleep Zzz | Sleeping animal | Missing | ", "| Sleep bubbles | Sleeping animal | Missing | "):
    s = sub1(s, x + "F2.12 |", x + "F2.14 |")
write(p, renum(s))

p = "docs/project-plan.md"
s = show(p)
s = sub1(s, "Species core, herd travel, behaviour model, appearance, body-part hits, legs and necks on terrain, clips, body motion, needs, food and water, dust and water effects, sounds, wounds, contentment, calls and leaders, hunting, special genes, detection and warnings, breeding, hand-feeding, Dilophosaurus spit, natural swimming",
         "Species core, walking and pathfinding, behaviour model, appearance, needs, food and water, herds and packs, clip timing, body-part hits, attacks, legs and necks on terrain, clips, body motion, dust and water effects, sounds, wounds, contentment, calls and rivals, hunting, special genes, detection and warnings, breeding, hand-feeding, Dilophosaurus spit, natural swimming, standing on a back")
i = s.index("F2.2 (herd travel) is done (2026-12-24)")
s = s[:i] + "In the draft of 2026-12-26, F2.2 is open again as walking and pathfinding, and herds move to the new F2.@. " + s[i:]
a = s.index("| F2.3 Behaviour model and gene effects | Nothing.")
b = s.index("\n", s.index("| F2.25 Natural swimming |")) + 1
s = sub1(s, "The later packages no longer wait for F2.1, F2.2 and F2.4", "The later packages no longer wait for F2.1 and F2.4")
a = s.index("| F2.3 Behaviour model and gene effects | Nothing.")
b = s.index("\n", s.index("| F2.25 Natural swimming |")) + 1
done = {1, 4}
secs_new = re.split(r"(?m)^(?=### F2\.\d+: )", new[new.index("\n## M2. Dinosaurs"):new.index("\n## M3. Park")])[1:]
rows = []
for x in secs_new:
    n, title = re.match(r"### F2\.(\d+): (.+)", x).groups()
    if int(n) in done:
        continue
    deps = [int(d) for d in re.findall(r"F2\.(\d+)", re.search(r"\*\*Depends on:\*\* (.*)", x)[1]) if int(d) not in done]
    rows.append(f"| F2.{n} {title} | {', '.join(f'F2.{d}' for d in deps) or 'Nothing. Its scope waits for your review'} |\n")
s = renum(s[:a]) + "".join(rows) + renum(s[b:])
write(p, s)

p = "docs/codebase-analysis.md"
s = sub1(show(p), "| Herd size raises the minimum pen size (D774) | F2.1, F2.2 |", "| Herd size raises the minimum pen size (D774) | F2.1, F2.@ |")
s = sub1(s, "| A hungry animal warns before it starves | F2.8 |", "| A hungry animal warns before it starves | F2.21 |") if "| A hungry animal warns before it starves | F2.8 |" in s else s
s = renum(s)
for q in ("A hungry animal warns before it starves", "A sight score decides when an animal notices"):
    assert s.count(q) == 1, q
s = re.sub(r"(\| A hungry animal warns before it starves \| )F2\.\d+ \|", r"\1F2.21 |", s)
s = re.sub(r"(\| A sight score decides [^|]*\| )[^|]*\|", r"\1F2.21, F3.2 |", s)
s = re.sub(r"(\| Herd size raises the minimum pen size \(D774\) \| )[^|]*\|", r"\1F2.7, F2.17 |", s)
write(p, s)
p = "docs/config-reference.md"
s = sub1(show(p), "set how dinosaurs travel and live together (F2.2).", "set how dinosaurs walk (F2.2) and live together (F2.7).")
write(p, s)
p = "docs/species-data-reference.md"
s = show(p)
assert s.count("| planned: F2.19 |") >= 3
s = re.sub(r"(?m)^(\| `(?:egg_clutch_min|egg_clutch_max|hatch_success)` .*)planned: F2\.19 \|$", r"\1planned: F2.22 |", s)
s = sub1(s, "No Beta file sets it: F2.14 measures it", "No Beta file sets it: F2.24 measures it")
s = sub1(s, "| `reach_band` | Not in the codec; added by F2.10 |", "| `reach_band` | Not in the codec; added by F2.13 |")
write(p, renum(s))

# guides that still carried the numbers of an earlier scheme: each one set by its subject
for p, eds in {
    "docs/animation-clip-guide.md": [("fixes or reviews a dinosaur clip in F2.7.", "fixes or reviews a dinosaur clip in F2.12."), ("foot placement on steps (F2.6)", "foot placement on steps (F2.11)"), ("**Quality bar** (F2.7)", "**Quality bar** (F2.12)")],
    "docs/animation-clip-sheets/rest_down.md": [("legs fold is not in F2.7.", "legs fold is not in F2.11.")],
    "docs/dinosaur-hitboxes-and-movement-design.md": [("older render scales; F2.6 measures", "older render scales; F2.9 measures"), ("before the leg IK (F2.8).", "before the leg IK (F2.13).")],
    "docs/minecraft-art-style-guide.md": [("the F2.11 effect tasks", "the F2.14 effect tasks"), ("[plan F2.13]", "[plan F2.16]")],
    "docs/performance-baseline.md": [("The path budget of F2.13 spreads", "The path budget of F2.6 spreads"), ("walking dinosaurs (F2.13, above)", "walking dinosaurs (F2.6, above)"), ("This matters for F2.9, F2.11 and F2.14.", "This matters for F2.11, F2.13 and F2.14.")],
    ".agents/skills/run-package/SKILL.md": [
        ("F2.1, F2.2, F2.3, F2.4, F2.5, F2.6, F2.9, F2.10, F2.14 to F2.16, F2.19,", "F2.1 to F2.4, F2.7 to F2.9, F2.11, F2.12, F2.14 to F2.16, F2.19,"),
        ("F1.14, F2.7, F2.8 and F2.11 to F2.13, F2.17, F2.18, F2.20, F2.21,", "F1.14, F2.5, F2.6, F2.10, F2.13, F2.17, F2.18, F2.20, F2.21, F2.26,")],
}.items():
    s = show(p)
    for x, y in eds:
        s = sub1(s, x, y)
    if p.endswith("style-guide.md"):
        assert s.count("[plan F2.11]") == 2
        s = s.replace("[plan F2.11]", "[plan F2.14]")
    if p.endswith("clip-guide.md"):
        s = re.sub(r"F2\.7(?=[ )]| task)", "F2.12", s)
    write(p, s)

p = "tools/plan-tracker/status.json"
s = show(p)
s = sub1(s, '"F2.13": {"note": "Built early', '"F2.6": {"note": "Built early')
i = s.index('"F2.2": {"all": "Done", "note": "')
s = s[:i] + '"F2.2": {"note": "Draft of 2026-12-26, waits for the lead: open again as walking and pathfinding; the herd code comes out and herds move to F2.7. Before that: ' + s[i + len('"F2.2": {"all": "Done", "note": "'):]
s = re.sub(r"(?<=waits for it; )F2\.10|F2\.10(?= no longer waits)", "F2.12", s)
s = re.sub(r'    \{"package": "F2\.2", "label": "T".*?\]\},\n', "", s, count=1, flags=re.S)   # the herd plan is history; F2.2 gets a new one
s = sub1(s, "The old parts B and C are F2.5 to F2.9 and F2.16", "The old parts B and C are F2.8 to F2.11, F2.16 and F2.26")
s = sub1(s, "turn clips for four species (artist, F2.10)", "turn clips for four species (artist, F2.12)")
s = sub1(s, "the clips of the Sorna models (F2.10)", "the clips of the Sorna models (F2.12)")
j = json.loads(s)
assert not any(x["package"] == "F2.2" for x in j["plans"])
write(p, s)
print("sections", len(secs_new), "| ledger", len(ledger), "|", {k: sum(1 for l in ledger if l[2] == k) for k in (GRP, GONE)})
