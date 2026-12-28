"""Second step after reorder.py: clip timing, body parts and legs come before food and herds (lead, 2026-12-27).
Usage: python move_up.py <worktree> <folder with the output of reorder.py>   Reads the second, writes the first."""
import re,sys,json
from pathlib import Path
OUT,SRC=Path(sys.argv[1]),Path(sys.argv[2])
MAP={8:6,9:7,11:8,6:9,7:10,10:11}
BL="docs/plan/engineering-backlog.md"
KEEP=["The body-part package is split into F2.5 to F2.8 (numbers of that day), so the later M2 packages move up by 3: F2.6 to F2.21 of earlier the same day are now F2.9 to F2.24."]
RANGES={"F2.8 to F2.10 and F2.26":"F2.6, F2.7, F2.11 and F2.26","F2.7 to F2.9, F2.11, F2.12":"F2.6 to F2.8, F2.10, F2.12","F2.5 to F2.7 and F2.8, all open packages":None}
num=lambda x:int(x.split(".")[1])
def renum(t):
    held={}
    for i,(a,b) in enumerate([(k,k) for k in KEEP]+[(a,b) for a,b in RANGES.items() if b]):
        if a in t: held[f"@@{i}@@"]=b; t=t.replace(a,f"@@{i}@@")
    left=[m[0] for m in re.finditer(r"F2\.(\d+)(?: to |–)F2\.(\d+)",t) if {int(m[1]),int(m[2])}&set(MAP) and not (int(m[1])<=5 and int(m[2])>=12)]
    if left: print("   range to look at:",left)
    t=re.sub(r"(?i)(\bold )?(F2\.)(\d+)(?!\d|\.\d)",lambda m:m[0] if m[1] else f"{m[2]}{MAP.get(int(m[3]),int(m[3]))}",t)
    def order(m):
        ids=re.findall(r"F2\.\d+",m[0])
        if len(set(ids))!=len(ids): return m[0]
        it=iter(sorted(ids,key=num)); return re.sub(r"F2\.\d+",lambda _:next(it),m[0])
    t=re.sub(r"(?m)^(- \*\*Depends on:\*\*|\*\*Built by:\*\*) .*$",lambda l:re.sub(r"F2\.\d+(?!\d)(?:, F2\.\d+(?!\d))+(?: and F2\.\d+(?!\d))?(?! to )",order,l[0]),t)
    for k,b in held.items(): t=t.replace(k,b)
    return t
def one(t,a,b):
    assert t.count(a)==1,(t.count(a),a[:90]); return t.replace(a,b)
for f in sorted(p for p in SRC.rglob("*") if p.is_file()):
    rel=f.relative_to(SRC).as_posix(); t=f.read_text(encoding="utf8"); n=t; print(rel)
    if rel==BL:
        x=n.index("- **Hard minimum spacing:**"); y=n.index("\n",x)
        n=n[:x]+"- **Space between two bodies:** F2.2 sets no gap; two bodies push apart by weight. The old herds kept 1.0 block between two trunks in open ground and 0.5 in tight ground. Both numbers have no source. F2.7 sets the distances inside a group per species."+n[y:]
        n=one(n,"| Minimum spacing, waiting | Only for members of a herd, also between two herds. Members that pass each other can be let through (step 5) |","| Minimum spacing, waiting | Only for members of a herd, also between two herds. The spacing goes with the herd code (step 5) |")
        n=one(n,"replaces the hard minimum spacing while","sets the distance while")
        n=one(n,"Their stand points keep the minimum spacing of F2.2.","No two stand in each other.")
        n=one(n,"each member keeps the hard minimum spacing from members of the other herd too.","no member stands in a member of the other herd. The distances are part of the design of this package.")
        n=one(n,"- **Depends on:** F2.4, F2.5, F2.7, F2.8\n","- **Depends on:** F2.4, F2.5, F2.8\n")
        n=one(n,"the pose state and the bake tables of F2.8, and the groups of F2.7 for the check that a body part is no member.","and the pose state and the bake tables of F2.8.")
        n=one(n,"and the young that follow an adult of F2.1.\n","and the young that follow an adult of F2.1.\n- **Also checks:** a body part of F2.9 is no member of a herd or a pack.\n")
    # lead, 2026-12-27: what the body can clear decides, not the power
    if rel==BL:
        for x,y in [
          ("gives an onto and an over jump edge, only when it holds no powered electric post or wire at that moment. A powered fence is never a jump target. For a jumper, a node on a powered post or wire stays blocked.",
           "gives an over jump edge, with or without power (lead, 2026-12-27; F2.2 builds it, until then a powered fence is no jump target). An onto jump edge needs a fence with no power, because a live wire shocks what stands on it."),
          ("So a vanilla fence or wall, and an unpowered fence whose top is within the rise limit, do not hold these two species.","So no fence or wall whose top is within the rise limit holds these two species, also not with power."),
          ("The plan is refused when its swept boxes, grown by 1 block, touch a powered electric post or wire,","The plan is refused when its swept boxes touch a powered electric post or wire (F2.2 takes out today's extra margin of 1 block),"),
          ("The D47 jump gene keeps its own rule.","From F2.2 on, the rise limit also counts the jump gene: it is the higher one of this limit and the jump height of D575. Today no path plans a jump above 2 blocks, so no gene carries an animal over a Low Security fence."),
          ("never leaves in 6,000 ticks while the fence is powered, and jumps out from the mound with the power off.","jumps out from the mound, with and without power, and takes no shock (F2.2 changes the test that kept it in under power)."),
          ("Power switched on between planning and launch: no launch.","Power switched on between planning and launch: an onto jump does not launch, an over jump does."),
          ("a Velociraptor or a Gallimimus strolls over an unpowered fence that it can jump (D754; lead, 2026-12-27).","a Velociraptor or a Gallimimus strolls over any fence that it can clear, with or without power (D754; lead, 2026-12-27).\n  - The jump of a path counts what the animal can really clear: its size and its jump gene (D47, D575). Power is no reason to stay in. A jump that would touch a live wire is not taken."),
          ("- A calm Velociraptor whose stroll target lies behind an unpowered fence within its jump rise jumps it. A fence above its jump rise, or a powered one, holds it.",
           "- A calm Velociraptor whose stroll target lies behind a fence within its jump rise jumps it, with and without power, and takes no shock. A fence above its jump rise holds it: a 3-block Low Security fence on level ground.\n- A Velociraptor with a +30 % jump gene clears a powered 3-block Low Security fence on level ground. With the highest gene it does not clear the 8-block fence. (D47, D575)"),
          ("jump onto or over a vanilla fence or wall, and an unpowered fence, whose top is within their jump rise (F2.1, D754).","jump over any fence or wall whose top is within their jump rise, with or without power (F2.1, D754)."),
          ("also onto or over an unpowered fence within that rise (F2.1, D754).","also over a fence within that rise, with or without power (F2.1, D754)."),
          ("jump onto or over a fence, wall or gate whose top is within their jump rise and that holds no powered post or wire (F2.1, D754).","jump over a fence, wall or gate whose top is within their jump rise, with or without power (F2.1, D754)."),
          ("jump onto or over an unpowered post or wire within their jump rise (F2.1, D754) |","jump over a post or wire within their jump rise, with or without power (F2.1, D754) |"),
          ("an unpowered post or wire whose top is within their jump rise is a jump target (F2.1 jump edge, D754). A powered post or wire stays blocked for them.","a post or wire whose top is within their jump rise can be jumped over, with or without power (F2.1 jump edge, D754). They never land or walk on a live one."),
          ("jump a vanilla fence or wall, and an unpowered fence, whose top is within their jump rise","jump any fence or wall whose top is within their jump rise, with or without power"),
          ("They may jump onto or over a fence, wall or gate whose top is within their jump rise and that has no power; a powered fence is never a jump target | Answered |","They may jump onto or over a fence, wall or gate whose top is within their jump rise. Changed 2026-12-27 (lead): power does not matter; an animal that can clear a fence may jump over it. This replaces \"a powered fence is never a jump target\" | Answered |"),
        ]: n=one(n,x,y)
        for x,y in [
          ("- A fenced herd picks its targets inside its paddock only (D40), from the reachable area of F2.2.","- A herd picks its targets where its members can get to, jumps counted (reachable area of F2.2). So a herd that cannot clear its fence picks places inside, and one that can may go out, also when it is calm (lead, 2026-12-27; replaces the paddock rule of D40)."),
          ("- **Pens:** a roaming journey never leaves a pen by a jump. While the ground of a herd is not measured, the herd makes only journeys of at most 24 blocks with no jump. A herd whose measure met a fence or a wall takes no jump on a roaming journey, also when the pen is too large to measure whole. An urgent trip keeps its jumps.","- **Fences:** no rule keeps a herd in. What its members can clear decides, on a calm journey as on an urgent trip, with or without power (lead, 2026-12-27; replaces D1119 for herds). The task plan says what a herd does whose members cannot all clear the fence."),
          ("- Inside a closed pen a grazing spot lies in the pen.","- A grazing spot lies where the animal can get to."),
          ("a fenced herd picks journey targets inside its paddock only. A bounded fill finds the area (6,000 blocks, T12). Open world keeps 156-314 blocks | Answered |","a fenced herd picks journey targets inside its paddock only. A bounded fill finds the area (6,000 blocks, T12). Open world keeps 156-314 blocks. Changed 2026-12-27 (lead): no rule keeps a herd in; a herd that can clear the fence may leave, also when calm | Answered |"),
          ("a herd whose measure met a fence or a wall takes no jump on a roaming journey. With `size.use","a herd whose measure met a fence or a wall takes no jump on a roaming journey (taken back by the lead on 2026-12-27: any animal that can clear a fence may jump it). With `size.use"),
          ("no path plans a jump above 2 blocks, so no gene carries an animal over a Low Security fence.","no path plans a jump above 2 blocks, so no gene carries an animal over a Low Security fence. This holds for every species whose jump the gene can raise, so also for the Dilophosaurus."),
        ]: n=one(n,x,y)
        i=n.index("| D46 |"); j=n.index("\n",i); n=n[:i]+one(n[i:j],"also jump an unpowered fence whose top","also jump a fence, with or without power, whose top")+n[j:]
    if rel=="docs/plan/feature-specs.md":
        n=one(n,"They also jump onto or over a fence, wall or gate whose top they can reach and that has no power; a powered fence holds them. So a vanilla fence or wall, and an unpowered fence within their reach, do not hold these two species:","They also jump over a fence, wall or gate that they can clear, with or without power. So no fence within their reach holds these two species:")
        n=one(n,"- **Paddocks.** A fenced herd picks journey targets inside its paddock only.","- **Paddocks.** A herd goes where its members can get to. A fence that they can clear does not hold them, also when they are calm.")
        n=one(n,"also jump an unpowered fence whose top they can reach","also jump a fence that they can clear, with or without power")
        n=one(n,"jump onto or over a fence, wall or gate whose top they can reach, also an electric fence with its power off. A powered fence holds them. A 3-block Low Security fence on level ground is above their reach, but not from a 1-block mound beside it (D754).","jump over a fence, wall or gate that they can clear, with or without power. A 3-block Low Security fence on level ground is above their reach, but not from a 1-block mound beside it, and not for an animal with a strong jump gene (D754, D575).")
    n=renum(n)
    if rel==BL:
        a=n.index("\n## M2. Dinosaurs")+1; b=n.index("\n## M3. Park")+1
        ps=re.split(r"(?m)^(?=### F2\.\d+: )",n[a:b]); body=sorted(ps[1:],key=lambda p:int(re.match(r"### F2\.(\d+)",p)[1]))
        # the last section carries the end of the milestone: it must stay last
        assert re.match(r"### F2\.26",ps[-1]) and body[-1] is ps[-1] or body[-1]==ps[-1]
        n=n[:a]+ps[0]+"".join(body)+n[b:]
        n=n.rstrip("\n")+"\n- **2026-12-27 (lead):** clip timing, body parts, and legs, necks and tails come before food and herds: F2.6, F2.7 and F2.8. Food is F2.9, herds and packs F2.10, attacks F2.11. F2.2 is paths and movement only; strolls, pauses, mood and genes are F2.3. Any dinosaur that can clear a fence may jump it, calm or not, alone or in a herd, power on or off; the jump gene counts (changes D40, D754 and D1119).\n"
        # the F2.2 block follows the design of 2026-12-27 and its check by Codex
        a=n.index("### F2.2: Walking and pathfinding"); b=n.index("### F2.3: ",a); w=n[a:b]
        for x,y in [
          ("- **Specs:** `docs/dinosaur-hitboxes-and-movement-design.md`","- **Specs:** `docs/superpowers/specs/2026-12-27-f2.2-walking-and-pathfinding-design.md` comes first: where a line below differs from it, the design holds. Then `docs/dinosaur-hitboxes-and-movement-design.md`"),
          ("#### Scope: take the herd code out\n","""#### Scope: the new walking (design of 2026-12-27)

The work order stands in the design, section 7. The rule numbers are those of its section 5.

- [x] **First: the mock-up of the animations,** with the real clips. The lead approved the paces, the open turn and the dead end on 2026-12-27. Its numbers stand in the design, section 4.
- [ ] Every pace from amble to run, mixed from the walk clip and the run clip. No new clip (lead, 2026-12-27). It takes the place of the walks of F1.15.
- [ ] One body for search, planner and step check (rule 1), with head room over neck and head. The trunk counts only in a turn.
- [ ] One driver of path and movement (rule 4), and one calculation of turn and speed (rule 6). No body turns while it stands. The calm half turns on the smallest circle: 4 s, 6 s, 9.5 s, 2.5 s, 1.4 s and 2.7 s for Tyrannosaurus, Triceratops, Brachiosaurus, Gallimimus, Velociraptor and Dilophosaurus.
- [ ] A kept curve is checked in every tick (rule 5), on slopes, at edges and at water too (rule 10).
- [ ] A way through a corner that failed is closed for the order (rule 2). Doors, gates, steps, take-offs and climbs are entered lined up (rule 4). An act needs the right direction (rule 9).
- [ ] The way out of a dead end, checked backward, and once only (section 4, rule 7).
- [ ] All that turns a standing body goes: the step turn, the body that follows the head, the turn to a newcomer and to prey beside it, the turn in a jump, the held turn poses. The list with files: `docs/superpowers/handoffs/2026-12-27-f2.2-code-facts.md`. Every order ends: arrived, waiting or no way (rules 7 and 9).
- [ ] One jump rule with the jump gene for search, take-off and stuck steps (rule 3). The search no longer reads `allNeedsAtZero`, on land and in water.
- [ ] Two animals at a passage: a fixed winner, and an end to the meeting for both (rule 8).
- [ ] The search and the walk call the same blocks dangerous (rule 11).
- [ ] Parked vehicles: a search reads the solid parts of the vehicles near its way once, and the step check reads them as they are now. Docks and decks (F1.15) and shoving (D1161) stay.
- [ ] Food, water and items in reach are not walked to. Reach is asked again when the food is taken or the thirst is filled (rule 9). Rest starts after the stop.
- [ ] The Tyrannosaurus ducks (rule 12). Built last.
- [ ] The measuring test of the design, section 6, with the faults of the trial as tests.

#### Scope: take the herd code out
"""),
          ("The steps stand in build order. After each one","The steps stand in build order; the new walking above is built between them (design, section 7). After each one"),
          ("  - Turn gate, turn easing, bend brake, backing up, stuck detection and the stuck ladder are judged again against the rules below. No herd call stays in them.","  - Turn easing, backing up and the stuck steps stay where the design keeps them. The planner takes the place of the turn gate's choice, the bend brake's choice and the shortcut's choice. No herd call stays in them."),
          ("  - A hard turn gate, a soft gate and the anti-orbit guard.","  - A hard turn gate, a soft gate and the anti-orbit guard. The planner of the design replaces them, at every pace."),
          ("Then the legs step back softly to the default pose.","Then the legs of Tyrannosaurus, Gallimimus, Velociraptor and Dilophosaurus step back softly to the default pose. Triceratops and Brachiosaurus keep the stance in which they landed (lead, 2026-12-27)."),
          ("The clip speed follows the real ground speed, so no foot slides while the speed changes.","The clip speed follows the real ground speed. How much the feet slide at the new walks, the mock-up shows."),
          ("passes a gap 3 wide and 6 high. Trunks stop it.","passes a gap 3 wide. Trunks stop it. Built for a gap 6 high; with head room it needs 13 until F2.8 (design, section 4)."),
          ("add a nudge. It moves the path on when","add a nudge. Not needed any more when the planner is the one driver; it must never skip a door, a gate or a take-off. It moves the path on when"),
          ("No fit: the position stays, the rung fails and the ladder's own retry follows (BD-37, row B81b).","No fit: the position stays and the rung fails (BD-37, row B81b). That uses up a try; the design, rule 7, says how the order ends."),
          ("The old path is walked meanwhile.","The old path is walked meanwhile, only as far as it is safe (design, rule 5)."),
          ("an adult Brachiosaurus in a doorway 3 wide and 6 high each find a path on the first search.","an adult Brachiosaurus in a doorway 3 wide and 13 high each find a path on the first search. A doorway 6 high gives the Brachiosaurus no path."),
          ("- A Gallimimus walks under a 3-high canopy.","- A Gallimimus walks under a 3-high canopy of leaves. Under a solid roof it needs 4."),
          ("At walking pace both turn at the rates of D965. (audit 878)","At walking pace both turn at the calm rates of the design. (audit 878)"),
          ("does not start the stuck ladder.\n- A calm Velociraptor","does not start the stuck ladder. It goes on, or ends its order, in a bounded time.\n- A calm Velociraptor"),
        ]: w=one(w,x,y)
        n=n[:a]+w+n[b:]
        n=one(n,"- Delete `allNeedsAtZero` from `FenceAwareNodeEvaluator` and the","- Delete `allNeedsAtZero` (F2.2 takes it out of the path search) and the")
        # no body turns on the spot (lead, 2026-12-27)
        for x,y in [
          ("at most 3 blocks and 60 ticks, then step-turns (D346).","at most 3 blocks and 60 ticks. From F2.2 on: it backs out and starts to curve as soon as its trunk is clear, then walks off with no stop. It never turns on the spot and never goes back and forth."),
          ("the F2.2 turn gate finds no room to step-turn;","F2.2 finds no room for its smallest circle;"),
          ("and there is no room to step-turn, the room test of the hard turn gate starts the F2.1 reverse (D753, BD-16).","and there is no room for its smallest circle, the F2.1 reverse starts (D753, BD-16): it backs out and curves as soon as its trunk is clear."),
          ("  - No turning on the spot (D346). In open ground an animal walks its turns on a curve: tight for the Tyrannosaurus, wide for the Brachiosaurus. Between fences with no room for the curve it turns with slow, small steps. In open ground it also uses the slow steps for a goal right beside it. It never spins with still legs.","  - **No turning on the spot, with no exception** (D346, D1193 as changed by the lead on 2026-12-27). The body turns only while it walks, forward or backward, on a curve no tighter than the smallest circle of its species. With no room for it, it walks on, or backs out of a dead end once, already turning as it leaves, and walks off. It never goes back and forth like a car. The step turn that was built here goes out."),
          ("- A Brachiosaurus that turns round in a pen steps through the turn. In open ground it walks a curve. No species spins on the spot with still legs (D346).","- No species turns its body in a tick in which it stands, in a pen, a lane or open ground (D346). In open ground a Brachiosaurus turns round on one curve; in a dead end too narrow for it, it backs out once, already turning as it leaves, and walks off."),
          ("- For the artist: turn clips with steps. The Gallimimus, Dilophosaurus, Triceratops and Brachiosaurus have none, and the feet of a Brachiosaurus slide a little in a turn. The Tyrannosaurus and Velociraptor have one held turn pose each.\n",""),
          ("- The turn pose keeps the clip of the old file when the resources are loaded again in the middle of a turn, until that turn ends. An animal that comes back","- An animal that comes back"),
          ("Standing or turning in place, the whole body plays it.","Standing, the whole body plays it."),
          ("- A T. rex that turns hard on the spot swings its tail,","- A T. rex that walks a hard turn swings its tail,"),
          ("A standing animal turns only while its legs step | Answered |","A standing animal turns only while its legs step. Changed 2026-12-27 (lead): a standing animal does not turn its body at all | Answered |"),
          ("Between fences with no room it takes slow, small steps | Answered |","Between fences with no room it takes slow, small steps. Changed 2026-12-27 (lead): no turning on the spot anywhere, also not with small steps; with no room it backs out once, already turning as it leaves, never back and forth like a car | Answered |"),
        ]: n=one(n,x,y)
        a=n.index("- Standing turn (BD-35, row B125b):"); b=n.index("\n",a)+1
        n=n[:a]+"- Standing turn (BD-35, row B125b): out. No animal turns while it stands (lead, 2026-12-27).\n"+n[b:]
        # the second check by Codex, and the mix of walk and run comes from F2.12 (lead, 2026-12-27)
        for x,y in [
          ("- [x] In tight ground a dinosaur stops, turns, then walks. In open ground it slows while it turns.","- [x] A dinosaur turns while it walks and slows for it. (Built with a stop and a turn on the spot in tight ground; that goes out, see the new walking above.)"),
          ("When the next path point is more than 120° off the facing and there is no room for its smallest circle,","When the way on needs a turn for which its smallest circle has no room, and the way back is free,"),
          ("`MovementGait` picks idle below moving speed, so an animal held at a wall has no stepping gait to wait for. It must still be able to turn.","An animal held at a wall does not turn (lead, 2026-12-27)."),
          ("- [x] A dinosaur that gets a new path walks straight off, with no step back.","- [x] A dinosaur that gets a new path walks straight off, with no step back where its smallest circle has room."),
          ("The movement box does not count, because it never turns. Clear width of a full turn: Brachiosaurus 6.2 blocks, Tyrannosaurus 4, Triceratops 4, Dilophosaurus 3.4, Gallimimus 2.5, Velociraptor 1.4. (audit 182)","From the new walking on, the trunk is tested along the curve that the body walks, not round feet that stand. The old widths for a full turn on the spot are void. (audit 182)"),
          ("The circle acts above the walk speed only. All values","The circle acts at every pace (lead, 2026-12-27). All values"),
          ("and a Gallimimus after about 6. No foot slides during the change (D525).","and a Gallimimus after about 6. The step goes on through the change with no jump (D525)."),
          ("it makes no move away from the goal in the first 10 ticks. (audit 47)","with room for its smallest circle it makes no step back. (audit 47)"),
          ("- An adult Triceratops turns round in a dead end 5 wide and backs out of one 3 wide. A half-size one turns round in the one 3 wide. A single post inside the turn makes the adult back out too. (audit 182)","- An adult Triceratops turns round in a dead end where its circle of 8 blocks and its trunk fit, and backs out of one 3 and one 5 wide, once. A half-size one turns round where half of that fits. A single post inside the turn makes the adult back out too. (audit 182)"),
          ("the measured radius of a T. rex is 4 to 6 blocks and that of a raptor 1.5 to 3.","the measured radius of a T. rex is 5 to 6 blocks and that of a raptor 2 to 3."),
          ("- [ ] Walk-to-run blend (D411, AzureLib review AZ11).","- [ ] Walk-to-run blend (D411, AzureLib review AZ11). **F2.2 builds it, over the whole range from amble to run** (lead, 2026-12-27; design of F2.2, section 1). Of the lines below, F2.12 keeps the footstep keys, the young animals and the limits of the leg rate."),
          ("The Triceratops gallops in another foot order, so it does not mix: it changes clip at the switch with the normal crossfade (audit 883).","The Triceratops mixes too: on the approved mock-up its legs line up with a small shift for the front ones (audit 883, changed 2026-12-27)."),
          ("  - Width of the band: the walk plays alone up to 1.15 times the walk speed of the animal, and the run alone from 1.85 times (lead, 2026-12-22; start values, tuned in playtest) (audit 862).","  - Width of the band: the table in section 1 of the F2.2 design (approved 2026-12-27; it replaces 1.15 to 1.85 times the walk speed, audit 862)."),
          ("- [ ] A trip is a clear walk or a clear run. The AI walks at the walk speed of the species or below it. A chase and a flight run at its run speed (D960). One place turns a speed setting into a ground speed (the setting squared, times the walk speed), and a steady speed inside the band where walk and run mix moves to the nearer edge of the band. An animal passes through the band only while it speeds up, brakes, or is slowed by a wound or the ground. (audit 856)","- [ ] A trip may go at any pace from amble to run, also steadily between walk and run (lead, 2026-12-27; this replaces \"a clear walk or a clear run\"). A chase and a flight run at the run speed (D960). One place turns a wish for a pace into a ground speed; F2.2 builds it. (audit 856)"),
          ("- Unit test over the speed settings of all behaviours, for a healthy adult of each species: no steady ground speed lies inside the band. A Triceratops that walks to water plays the walk clip all the way, and a fleeing Gallimimus the run clip. (audit 856)","- Unit test over the paces of all behaviours, for a healthy adult of each species: each lies in its range from amble to run. A fleeing Gallimimus plays the run clip. (audit 856)"),
          ("- Unit test for the five species that mix:","- Unit test for all six species:"),
          (" The Triceratops changes clip with no jump and never shows a mixed pose. (audit 883)"," (audit 883)"),
          ("  - At rest it paddles round on the spot at the same rate, so it is never locked in a small pool.","  - At rest it does not turn on the spot either (lead, 2026-12-27). In a pool too small for its circle it swims out forward or backward."),
        ]: n=one(n,x,y)
        i=n.index("| D411 |"); j=n.index("\n",i); w=n[i:j]; assert w.endswith("| Answered |"); n=n[:i]+w[:-len("| Answered |")].rstrip()+" Changed 2026-12-27 (lead, on a mock-up): speed is a range from amble to run, all six species mix over it, also at a steady pace, and F2.2 builds it | Answered |"+n[j:]
        # closing check by Codex: whole lines, found by their start
        def ln(start,new):
            global n
            assert n.count("\n"+start)==1,(n.count("\n"+start),start[:80]); i=n.index("\n"+start)+1; j=n.index("\n",i); n=n[:i]+new+n[j:]
        ln("- Walk speed, run speed and the walk-to-run switch are per species, in the species data.","- F2.2 sets the pace range and the mix of walk and run for each species (D960 for the run speeds). Stamina reads if the order walks or sprints, not the clip that shows (it replaces the switch at 1.5 times the walk speed, audit 862).")
        ln("  - Around the switch speed, the pose mixes the walk and run clips by ground speed,","  - All six species use the approved mix of F2.2 (design, section 4), with its common point of the step, its length of the step and its shift for each leg. F2.12 keeps this mix.")
        ln("  - Both clips run on one shared cycle phase,","  - The footstep keys (D409) give one landing for each contact of a foot on the common point of the step, also while the share changes (audit 883).")
        ln("  - A Nublar bone updater samples the second clip","  - It samples two clips only while both show. No third controller (F2.4).")
        ln("- Unit test per species, as adult and as hatchling: just below and just above each edge of the band","- Unit test for each of the six species, as adult and as hatchling: below the band the walk clip plays alone, above it the run clip, and inside it both have weight, also for the Triceratops. A hatchling that walks spends no run stamina. The speed sweep reports the drift of the planted feet. (audit 862)")
        n=one(n,"At walking pace both turn at the calm rates of the design. (audit 878)","At walking pace both stay within the calm rate and the smallest circle of the design, and reach that rate where the pace and the circle allow it. (audit 878)")
        i=n.index("**Tests that need a later package**"); a=n.index("\n| --- |",i); a=n.index("\n",a+1)+1; b=n.index("\n\n",a)
        rows=sorted(n[a:b].split("\n"),key=lambda l:int(re.match(r"\| F2\.(\d+)",l)[1])); n=n[:a]+"\n".join(rows)+n[b:]
    if rel=="docs/plan/feature-specs.md":
        n=one(n,"| Turn left, turn right | A stepping turn on the spot in tight ground. No species spins with still legs (D346) |","| Turn left, turn right | Not used. No dinosaur turns on the spot: it walks every turn on a curve, and backs out of a dead end (D346) |")
        x=n.index("- Around the switch speed the walk and run clips mix by speed,"); y=n.index("\n",x)
        n=n[:x]+"- The walk and run clips mix by speed over the whole range from amble to run, so the gait changes smoothly with the feet in step. All six species do it, also at a steady pace between the two. F2.2 builds it (D411, changed by the lead on 2026-12-27)."+n[y:]
    if rel=="docs/plan/art-list.md":
        n,c=re.subn(r"\| Turn left and right \| (Turn in place|Large animal turns in place) \| [^|]+ \|","| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed |",n); assert c==6,c
    if rel=="docs/dinosaur-hitboxes-and-movement-design.md":
        n=one(n,"- In tight ground, a dinosaur stops, turns with slow small steps, then walks. In open ground, it walks its turns on a curve.","- A dinosaur walks every turn on a curve and never turns on the spot. With no room for the curve it backs out once, already turning as it leaves, and walks off.")
        n=one(n,"| Turn gates | Turn in place when tight, curve when open |","| Turn gates | Curve when open; with no room, once back out; never in place (lead, 2026-12-27) |")
        n=one(n,'as a path cost or as a "turn in place here" flag.','as a path cost.')
        n=one(n,"Then turn in place.","Then go forward again on a curve.")
    if rel=="docs/codebase-analysis.md":
        n=one(n,"- A herd in a fence selects journey targets inside its paddock only (D40).","- In the plan, a herd goes where its members can get to. A fence that they can clear does not hold them (D40, changed 2026-12-27). The code still keeps a herd in its paddock.")
    if rel=="docs/project-plan.md":
        n=one(n,"| F2.7 Body parts that take hits | F2.5, F2.10, F2.6 |","| F2.7 Body parts that take hits | F2.5, F2.6 |")
        n=one(n,"needs, food and water, herds and packs, clip timing, body-part hits, attacks, legs and necks on terrain, clips,","needs, clip timing, body-part hits, legs, necks and tails on terrain, food and water, herds and packs, attacks, clips,")
        n=one(n,"| F2.13 Head, tail and body motion | F2.9, F2.8, F2.12 |","| F2.13 Head, tail and body motion | F2.8, F2.9, F2.12 |")
        n=one(n,"| F2.21 Detection, warnings, fight or flee | F2.10, F2.7, F2.11,","| F2.21 Detection, warnings, fight or flee | F2.7, F2.10, F2.11,")
        L=n.split("\n"); idx=[i for i,l in enumerate(L) if re.match(r"\| \**F2\.\d+\b",l)]
        run=[]; 
        for i in idx:
            if run and i==run[-1][-1]+1: run[-1].append(i)
            else: run.append([i])
        for r in run:
            rows=sorted((L[i] for i in r),key=lambda l:int(re.match(r"\| \**F2\.(\d+)",l)[1]))
            for i,x in zip(r,rows): L[i]=x
        n="\n".join(L)
    if rel=="docs/dinosaur-hitboxes-and-movement-design.md":
        n=one(n,"- An adult Brachiosaurus passes a gap 3 wide and 6 high. Trunks stop it.","- An adult Brachiosaurus passes a gap 3 wide. Trunks stop it. From the new F2.2 on, the gap must be 13 high until F2.8.")
        n=one(n,"It passes a gap 3 wide and 6 high. A gap 2 wide","It passes a gap 3 wide, and 13 high until F2.8. A gap 2 wide")
    if rel.endswith("status.json"): n=one(n,"F2.6 to F2.8, F2.16 and F2.26","F2.6 to F2.8, F2.11, F2.16 and F2.26")
    if rel.endswith(".json"): json.loads(n)
    (OUT/rel).write_text(n,encoding="utf8",newline="\n")
# no package may need a later one
t=(OUT/BL).read_text(encoding="utf8"); bad=[]
for p in re.split(r"(?m)^(?=### F2\.\d+: )",t)[1:]:
    k=int(re.match(r"### F2\.(\d+)",p)[1]); d=re.search(r"\*\*Depends on:\*\*(.*)",p)[1]
    bad+=[(k,x) for x in map(int,re.findall(r"F2\.(\d+)",d)) if x>=k]
print("needs a later package:",bad or "none"); print([re.match(r"### (F2\.\d+: .*)",p)[1] for p in re.split(r"(?m)^(?=### F2\.\d+: )",t)[1:]])
