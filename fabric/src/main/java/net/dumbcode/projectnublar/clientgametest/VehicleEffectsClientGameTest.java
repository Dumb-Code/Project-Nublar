package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.EAST;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.leave;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.onField;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.parked;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.part;
import static net.dumbcode.projectnublar.clientgametest.VehicleRun.stop;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.client.vehicle.EffectState;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientState;
import net.dumbcode.projectnublar.client.vehicle.VehicleKeys;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Scene 2, part 3 (F4.3): what a vehicle leaves behind: the smoke of its exhaust, the smoke, sparks
 * and marks of its tyres, and the flames of a boost. The lead asked that the smoke of the truck
 * comes out of the black opening of its stack.
 *
 * <p>In code, for a Jeep and a truck: each puff of the exhaust shows first in the drawn opening, at
 * most 0.1 block from its middle and at most 0.19 wide, at rest, on the gas and at top speed; it
 * leaves the opening to the left on the truck and to the rear on the Jeep, and never gets ahead of
 * it; with nobody in the car there is none. Smoke, sparks and marks of a drift begin at the rear
 * tyres, in the colour of the ground, and the smoke goes to the outside of the turn. A brake from
 * top speed marks the ground behind every wheel with no gap until the car stands, and one from a
 * third of it leaves nothing. On sand, red sand, mud and snow a hard brake leaves marks in the
 * colour of the block, on top of what a player sees of it (F1.15). Flames come out of the opening
 * when a boost begins. Four cars that burn their tyres for six seconds never have more than 300
 * puffs, and each of them has some. A teleport leaves no streak, and a car that comes into view
 * with a boost pops no flame.
 *
 * <p>Each file but the last one is a sheet of cells with a white gap between them. Where the camera
 * stands beside the vehicle the driver's seat is empty, because the game never draws the tested
 * player in a view that is not his own. That is no fault. A puff that reaches into the ground or
 * into a wheel ends there in a straight line, as every particle of the game does. That is no fault
 * either. Where a vehicle is near enough to see its shadow, it is one round one, with no second,
 * smaller one in it; far away it fades. Known from the model of the Jeep, and no fault of a
 * picture: its far aerial is a thin line that is broken.
 *
 * <ul>
 *   <li>{@code f43_effects_truck_exhaust}: six cells, the exhaust stack behind the truck's cab from
 *       its left side. From left to right at idle, on the gas and at top speed; above in the tick
 *       in which a new puff comes out, below 4 ticks later. The stack has a black opening near its
 *       top on the side that looks to the camera. In each upper cell dark smoke covers that opening
 *       or a part of it, and the larger puffs are up and to the side of it. No smoke begins above
 *       the stack, beside it, behind it or on the cab. On the gas the smoke is thicker and darker
 *       than at idle. At top speed the truck drives away from its smoke: the newest puff is in the
 *       opening, and at most one older one is in the cell, to the rear of the stack.
 *   <li>{@code f43_effects_truck_exhaust_outside}: four cells, the truck in the player's own
 *       outside view, from behind and from the left. Left at idle, right on the gas; above in the
 *       tick of a new puff, below 4 ticks later. The smoke comes out of the side of the stack
 *       behind the cab, and there is more of it on the gas. It does not come out of its top.
 *   <li>{@code f43_effects_jeep_exhaust}: six cells in the same order, the rear left corner of the
 *       Jeep near the ground. The light smoke begins at the rear end of the left frame beam, under
 *       the bumper and beside the spare wheel. At idle it mostly rises, on the gas it drifts to the
 *       rear, and at top speed only the newest puff is in the cell. No puff begins in the air
 *       behind the car, under its middle or in the body.
 *   <li>{@code f43_effects_drift}: three lines: the Jeep on stone, the Jeep on dirt, the truck on
 *       stone. Left: a drift to the left from behind and above. One dark curved mark with a tread
 *       runs back over the ground from each rear wheel: two for the Jeep, four for the truck, which
 *       has two rear axles. None comes from a front wheel. Smoke rises at the rear wheels: grey on
 *       stone, brown on dirt. Small bright sparks fly behind them. Middle: the same moment in the
 *       player's outside view: the smoke begins at the rear tyres and not ahead of them, and it
 *       lies on the outside of the turn, on the right. In the Jeep he sits at the wheel; the cab of
 *       the truck hides its driver at this angle. Right: the same place as on the left almost two
 *       seconds later, with no vehicle and no smoke: the same two or four marks are whole, with no
 *       gap and no torn edge.
 *   <li>{@code f43_effects_backfire}: two cells, the Jeep and the truck, with a flame that has just
 *       come out of the exhaust, with its thick end in the opening: on the Jeep it points to the
 *       rear, on the truck to the left side, away from the cab.
 *   <li>{@code f43_effects_brake}: two cells, the Jeep and the truck, which have stopped from top
 *       speed, from above. A straight dark mark with a tread lies behind every wheel up to the
 *       wheel itself, with no gap. The marks of the front and the rear wheels of a side lie on one
 *       another, so there is one long line on each side, and nothing in it is cut out.
 *   <li>{@code f115_effects_loose_marks}: four cells, the Jeep after a hard brake on sand, on red
 *       sand, on mud and on snow, from above. A mark with the tread of the tyre lies behind the
 *       wheels on each side, as on stone, but it is a darker shade of its ground: dark yellow on
 *       sand, dark orange on red sand, almost black grey on mud and light grey on snow. Each is
 *       easy to see, and none is missing or half in the ground.
 *   <li>{@code f43_effects_crowd}: four parked cars that burn their tyres. Each one has faint grey
 *       smoke at its rear wheels, and through the smoke the cars are still to be seen.
 * </ul>
 */
public final class VehicleEffectsClientGameTest implements FabricClientGameTest {
    /** A new puff is drawn no farther than this from the middle of the drawn opening. */
    private static final double AT_THE_OPENING = 0.1;

    private static final double WIDEST_FIRST_PUFF = 0.19;

    /** In its first ticks a puff may be this far ahead of the opening: the rounding of a frame. */
    private static final double AHEAD = 0.15;

    /** A new puff of a tyre or a mark is this near to the point where a rear wheel stands. */
    private static final double AT_THE_WHEEL = 0.75;

    /** In the first 20 ticks on the gas. */
    private static final int PUFFS_ON_THE_GAS = 18;

    private static final int MOST_SMOKE = 300;
    private static final int SIX_SECONDS = 120;
    private static final double SLOW_DRIFT = 14;

    private static final int STONE_GREY = 0x9B9B9B;
    private static final int DIRT_BROWN = 0xB69982;

    /** The ground that a tyre presses its mark into, and the colour of a mark on it. */
    private static final Map<Block, Integer> LOOSE_GROUND =
            Map.of(
                    Blocks.SAND, 0x948B61,
                    Blocks.RED_SAND, 0x814C1E,
                    Blocks.MUD, 0x252727,
                    Blocks.SNOW_BLOCK, 0x999999);

    private static final int CYAN_SPARK = 0x66FAFF;
    private static final int ORANGE_SPARK = 0xFFAA29;

    /** From here on to higher x the field is dirt. */
    private static final int DIRT_FROM = 100;

    /** What the engine does while the smoke of its exhaust is looked at. */
    private enum Work {
        IDLE,
        GAS,
        TOP;

        String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The pictures for the judges. */
    private static final class Sheets {
        private static final String NOW = "_now";
        private static final String LATER = "_later";

        private final Map<VehicleKind, JudgeSheet> exhaust = new EnumMap<>(VehicleKind.class);
        private final JudgeSheet outside =
                new JudgeSheet(
                        "f43_effects_truck_exhaust_outside",
                        2,
                        List.of("idle" + NOW, "gas" + NOW, "idle" + LATER, "gas" + LATER));
        private final JudgeSheet drift =
                new JudgeSheet(
                        "f43_effects_drift",
                        3,
                        Stream.of("jeep_stone", "jeep_dirt", "truck_stone")
                                .flatMap(drive ->
                                        Stream.of("_beside", "_back", LATER).map(drive::concat))
                                .toList());
        private final JudgeSheet backfire =
                new JudgeSheet("f43_effects_backfire", 2, List.of("jeep", "truck"));
        private final JudgeSheet brake =
                JudgeSheet.whole("f43_effects_brake", 2, List.of("jeep", "truck"));
        private final JudgeSheet loose =
                JudgeSheet.whole(
                        "f115_effects_loose_marks", 2, List.of("sand", "red_sand", "mud", "snow"));

        Sheets() {
            List<String> cells =
                    Stream.of(NOW, LATER)
                            .flatMap(moment ->
                                    Stream.of(Work.values()).map(work -> work.word() + moment))
                            .toList();
            for (VehicleKind kind : VehicleKind.values()) {
                String name = "f43_effects_" + VehicleRun.word(kind) + "_exhaust";
                this.exhaust.put(kind, new JudgeSheet(name, Work.values().length, cells));
            }
        }

        void save(VehicleScene scene) {
            this.exhaust.values().forEach(sheet -> sheet.save(scene));
            for (JudgeSheet sheet :
                    List.of(this.outside, this.drift, this.backfire, this.brake, this.loose)) {
                sheet.save(scene);
            }
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = VehicleScene.createWorld(context);
                VehicleScene scene = new VehicleScene(context, world)) {
            scene.floor(Blocks.STONE, -40, -60, DIRT_FROM - 1, 60);
            scene.floor(Blocks.DIRT, DIRT_FROM, -60, 200, 60);
            Sheets sheets = new Sheets();
            for (VehicleKind kind : VehicleKind.values()) {
                String word = VehicleRun.word(kind);
                for (Work work : Work.values()) {
                    part(
                            scene,
                            word + ": the exhaust, " + work.word(),
                            () -> theExhaustSmokesOutOfItsOpening(scene, kind, work, sheets));
                }
                part(
                        scene,
                        word + ": the drift",
                        () -> aDriftSmokesAtTheRearTyres(scene, kind, Blocks.STONE, sheets));
                part(
                        scene,
                        word + ": the brake",
                        () -> aHardBrakeMarksTheGroundUnderEveryWheel(scene, kind, sheets));
                part(scene, word + ": a slow brake", () -> aSlowBrakeLeavesNoMark(scene, kind));
            }
            part(
                    scene,
                    "a drift on dirt",
                    () -> aDriftSmokesAtTheRearTyres(scene, VehicleKind.JEEP, Blocks.DIRT, sheets));
            looseGround(scene, "sand", Blocks.SAND, sheets);
            looseGround(scene, "red_sand", Blocks.RED_SAND, sheets);
            looseGround(scene, "mud", Blocks.MUD, sheets);
            looseGround(scene, "snow", Blocks.SNOW_BLOCK, sheets);
            scene.part("the sheets", () -> sheets.save(scene));
            part(scene, "a long drift", () -> theSmokeOfALongDriftStaysBelowTheLimit(scene));
            part(scene, "a teleport", () -> aTeleportLeavesNoStreak(scene));
            part(scene, "a car comes near", () -> aCarThatComesIntoViewPopsNoFlame(scene));
            part(scene, "the smoke command", () -> theSmokeCommandShowsAPuff(scene));
            part(scene, "a crowd", () -> aCrowdSharesTheSmoke(scene));
            scene.report();
        }
    }

    private static void looseGround(VehicleScene scene, String cell, Block ground, Sheets sheets) {
        part(
                scene,
                "a brake on " + cell,
                () -> aHardBrakeMarksLooseGround(scene, ground, sheets.loose.cell(cell)));
    }

    // ---- The exhaust ----

    private static void theExhaustSmokesOutOfItsOpening(
            VehicleScene scene, VehicleKind kind, Work work, Sheets sheets) {
        String name = VehicleRun.word(kind) + " " + work.word();
        UUID id = parked(scene, kind, -30, 0);
        if (work != Work.IDLE) {
            scene.hold(VehicleKeys.GAS);
        }
        if (work == Work.TOP) {
            scene.rollAt(id, VehicleRun.topSpeed(kind));
        }
        try (VehicleRun run = new VehicleRun(scene, id, name)) {
            Exhaust exhaust = new Exhaust(run);
            // At top speed one puff comes in four ticks, at idle one in two or three, and on the
            // gas at the start about one in each tick.
            boolean isGas = work == Work.GAS;
            run.ticks(isGas ? 20 : 45, exhaust::look);
            run.check(
                    exhaust.puffs >= (isGas ? PUFFS_ON_THE_GAS : 9),
                    "only " + exhaust.puffs + " puffs came out");
            run.check(
                    exhaust.followed >= 4,
                    "only " + exhaust.followed + " puffs were seen for four ticks");
            photographExhaust(run, kind, work, sheets);
        }
        if (work == Work.TOP) {
            stop(scene, id, name);
        }
        scene.releaseAll();
        aCarWithNobodyInItDoesNotSmoke(scene, id, name);
    }

    /** Takes the pictures in a tick in which a new puff has just come out, and 4 ticks later. */
    private static void photographExhaust(
            VehicleRun run, VehicleKind kind, Work work, Sheets sheets) {
        run.until(
                "a new puff comes out",
                12,
                now -> {
                    if (DrawnPuff.born(now.client(), DrawnPuff.SMOKE).isEmpty()) {
                        return false;
                    }
                    photographExhaust(run, now, work, work.word() + Sheets.NOW, sheets);
                    return true;
                });
        run.ticks(3, now -> {});
        run.ticks(1, now -> photographExhaust(run, now, work, work.word() + Sheets.LATER, sheets));
    }

    private static void photographExhaust(
            VehicleRun run, VehicleRun.Moment now, Work work, String cell, Sheets sheets) {
        VehicleKind kind = now.car().kind();
        VehicleSpec.Point opening = kind.spec().exhaust();
        double away = work == Work.TOP ? 3.2 : 2;
        VehicleSpec.Point eye =
                kind == VehicleKind.TRUCK
                        ? new VehicleSpec.Point(
                                opening.forward() - 0.3, opening.left() + away, opening.up() + 0.3)
                        : new VehicleSpec.Point(
                                opening.forward() - away * 0.8, opening.left() + away * 0.7, 1.2);
        run.pictureFrom(
                now.client(),
                sheets.exhaust.get(kind).cell(cell),
                VehicleRun.drawn(now.car(), eye, VehicleRun.END_OF_TICK),
                VehicleRun.drawn(now.car(), opening, VehicleRun.END_OF_TICK));
        if (kind == VehicleKind.TRUCK && work != Work.TOP) {
            // From behind and from the left, where the opening looks to.
            run.pictureOutside(now.client(), sheets.outside.cell(cell), EAST + 45, 12);
        }
    }

    /**
     * Follows each puff of the exhaust from its birth. On a road with no slide there is no other.
     */
    private static final class Exhaust {
        private final VehicleRun run;
        private final Map<SingleQuadParticle, VehicleSpec.Point> starts = new HashMap<>();
        private int puffs;
        private int followed;

        Exhaust(VehicleRun run) {
            this.run = run;
        }

        void look(VehicleRun.Moment now) {
            VehicleSpec spec = now.car().spec();
            for (SingleQuadParticle puff : DrawnPuff.born(now.client(), DrawnPuff.SMOKE)) {
                this.puffs++;
                requireInTheOpening(now, puff);
                this.starts.put(puff, spec.exhaust());
            }
            boolean isTruck = now.car().kind() == VehicleKind.TRUCK;
            for (DrawnPuff puff :
                    DrawnPuff.all(now.client(), DrawnPuff.SMOKE, VehicleRun.END_OF_TICK)) {
                if (!this.starts.containsKey(puff.particle())) {
                    continue;
                }
                VehicleSpec.Point place =
                        VehicleRun.onVehicle(now.car(), puff.place(), VehicleRun.END_OF_TICK);
                this.run.check(
                        place.forward() < spec.exhaust().forward() + AHEAD,
                        now.tick(),
                        "a puff of " + puff.age() + " ticks is ahead of its opening: " + place);
                if (isTruck) {
                    this.run.check(
                            place.left() > spec.exhaust().left() - 0.05,
                            now.tick(),
                            "a puff of " + puff.age() + " ticks went into the stack: " + place);
                }
                if (puff.age() == 4) {
                    this.followed++;
                    double out =
                            isTruck
                                    ? place.left() - spec.exhaust().left()
                                    : spec.exhaust().forward() - place.forward();
                    this.run.check(
                            out > 0.1,
                            now.tick(),
                            "after 4 ticks a puff has left the opening by only " + out);
                }
            }
        }

        private void requireInTheOpening(VehicleRun.Moment now, SingleQuadParticle puff) {
            VehicleSpec.Point opening = now.car().spec().exhaust();
            float moment = DrawnPuff.firstMoment(now.client(), puff);
            DrawnPuff first = DrawnPuff.at(now.client(), puff, moment);
            require(first != null, "A new puff never shows");
            double off = first.place().distanceTo(VehicleRun.drawn(now.car(), opening, moment));
            this.run.check(
                    off <= AT_THE_OPENING,
                    now.tick(),
                    "a puff shows first "
                            + off
                            + " blocks from the opening, at "
                            + VehicleRun.onVehicle(now.car(), first.place(), moment));
            this.run.check(
                    first.width() <= WIDEST_FIRST_PUFF,
                    now.tick(),
                    "a puff is " + first.width() + " blocks wide when it comes out");
            // Until the end of the tick it stays in the opening, which moves with the car.
            DrawnPuff last = DrawnPuff.at(now.client(), puff, VehicleRun.END_OF_TICK);
            double later =
                    last.place()
                            .distanceTo(
                                    VehicleRun.drawn(now.car(), opening, VehicleRun.END_OF_TICK));
            this.run.check(
                    later <= 2 * AT_THE_OPENING,
                    now.tick(),
                    "in its first tick a puff went " + later + " blocks away from the opening");
        }
    }

    /** The player gets out, and the engine stops with its smoke. */
    private static void aCarWithNobodyInItDoesNotSmoke(VehicleScene scene, UUID id, String name) {
        scene.getOut();
        try (VehicleRun run = new VehicleRun(scene, id, name + " with nobody in it")) {
            run.ticks(3, now -> {});
            run.ticks(
                    30,
                    now ->
                            run.check(
                                    DrawnPuff.born(now.client(), DrawnPuff.SMOKE).isEmpty(),
                                    now.tick(),
                                    "a puff came out"));
            run.ticks(
                    1,
                    now ->
                            run.check(
                                    DrawnPuff.living(now.client(), DrawnPuff.SMOKE).isEmpty(),
                                    now.tick(),
                                    "there is still smoke"));
        }
    }

    // ---- The drift ----

    private static void aDriftSmokesAtTheRearTyres(
            VehicleScene scene, VehicleKind kind, Block ground, Sheets sheets) {
        boolean isStone = ground == Blocks.STONE;
        String name = VehicleRun.word(kind) + (isStone ? "_stone" : "_dirt");
        UUID id = parked(scene, kind, isStone ? -20 : DIRT_FROM + 15, 50);
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.turnView(EAST, 20);
        scene.hold(VehicleKeys.GAS);
        scene.rollAt(id, VehicleRun.topSpeed(kind));
        try (VehicleRun run = new VehicleRun(scene, id, name + " in a drift")) {
            run.ticks(3, now -> {});
            scene.hold(VehicleKeys.LEFT, VehicleKeys.HANDBRAKE);
            Drift drift = new Drift(run, isStone ? STONE_GREY : DIRT_BROWN);
            run.ticks(30, drift::look);
            run.check(
                    drift.sparkColours.equals(List.of(CYAN_SPARK)),
                    "at the small charge the sparks are " + hex(drift.sparkColours));
            drift.sparkColours.clear();
            run.ticks(12, now -> {});
            run.ticks(6, drift::look);
            run.check(
                    drift.sparkColours.equals(List.of(ORANGE_SPARK)),
                    "at the full charge the sparks are " + hex(drift.sparkColours));
            drift.requireSeen();
            Vec3[] camera = photographDrift(run, sheets.drift, name);
            // The end of the drift fires a boost, and the exhaust pops.
            scene.release(VehicleKeys.HANDBRAKE);
            requireBackfire(run, kind, isStone ? sheets.backfire : null);
            scene.releaseAll();
            run.ticks(35, now -> {});
            run.ticks(
                    1,
                    now -> {
                        requireOnlyMarksAt(run, now, camera[1]);
                        run.pictureFrom(
                                now.client(),
                                sheets.drift.cell(name + Sheets.LATER),
                                camera[0],
                                camera[1]);
                    });
        }
        stop(scene, id, VehicleRun.word(kind) + " after a drift");
        leave(scene, id);
        scene.context.runOnClient(client -> client.particleEngine.clearParticles());
    }

    /** Takes the two pictures of a drift; returns the eye and the target of the one from beside. */
    private static Vec3[] photographDrift(VehicleRun run, JudgeSheet sheet, String name) {
        Vec3[] camera = {null, null};
        run.ticks(
                1,
                now -> {
                    VehicleSpec spec = now.car().spec();
                    camera[0] = VehicleRun.beside(now.car(), spec.tail() - 5, -5, 5);
                    camera[1] = VehicleRun.beside(now.car(), spec.rearPoint(), 0, 0.5);
                    run.picture(now.client(), sheet.cell(name + "_back"), VehicleRun.END_OF_TICK);
                    run.pictureFrom(
                            now.client(), sheet.cell(name + "_beside"), camera[0], camera[1]);
                });
        return camera;
    }

    /** The smoke of a drift lives for a second, and its marks for ten. */
    private static void requireOnlyMarksAt(VehicleRun run, VehicleRun.Moment now, Vec3 place) {
        for (String kind : List.of(DrawnPuff.SMOKE, DrawnPuff.TYRE_MARK)) {
            long near =
                    DrawnPuff.all(now.client(), kind, VehicleRun.END_OF_TICK).stream()
                            .filter(puff -> puff.place().closerThan(place, 5))
                            .count();
            run.check(
                    kind.equals(DrawnPuff.SMOKE) ? near == 0 : near >= 12,
                    now.tick(),
                    "after the drift " + near + " of " + kind + " are at its place");
        }
    }

    private static List<String> hex(List<Integer> colours) {
        return colours.stream().map(Integer::toHexString).toList();
    }

    /** Looks at everything that the tyres of a car in a left drift leave behind. */
    private static final class Drift {
        private final VehicleRun run;
        private final int groundColour;
        private final List<Integer> sparkColours = new ArrayList<>();
        private final List<Double> smokeToTheLeft = new ArrayList<>();
        private int marksLeft;
        private int marksRight;

        Drift(VehicleRun run, int groundColour) {
            this.run = run;
            this.groundColour = groundColour;
        }

        void look(VehicleRun.Moment now) {
            List<SingleQuadParticle> exhaust = DrawnPuff.fromExhaust(now);
            for (SingleQuadParticle puff : DrawnPuff.born(now.client(), DrawnPuff.SMOKE)) {
                if (!exhaust.contains(puff)) {
                    lookAtSmoke(now, puff);
                }
            }
            for (SingleQuadParticle spark : DrawnPuff.born(now.client(), DrawnPuff.SPARK)) {
                float moment = requireAtARearWheel(now, spark, "a spark");
                int colour = DrawnPuff.at(now.client(), spark, moment).rgb();
                if (!this.sparkColours.contains(colour)) {
                    this.sparkColours.add(colour);
                }
            }
            for (SingleQuadParticle mark : DrawnPuff.born(now.client(), DrawnPuff.TYRE_MARK)) {
                float moment = requireAtARearWheel(now, mark, "a mark");
                Vec3 place = DrawnPuff.at(now.client(), mark, moment).place();
                if (VehicleRun.onVehicle(now.car(), place, moment).left() > 0) {
                    this.marksLeft++;
                } else {
                    this.marksRight++;
                }
            }
        }

        private void lookAtSmoke(VehicleRun.Moment now, SingleQuadParticle puff) {
            float moment = requireAtARearWheel(now, puff, "a puff");
            DrawnPuff first = DrawnPuff.at(now.client(), puff, moment);
            this.run.check(
                    isNear(first.rgb(), this.groundColour),
                    now.tick(),
                    "smoke of the colour " + Integer.toHexString(first.rgb()));
            DrawnPuff last = DrawnPuff.at(now.client(), puff, VehicleRun.END_OF_TICK);
            if (moment < 0.6F) {
                Vec3 way = last.place().subtract(first.place()).scale(1 / (1 - (double) moment));
                this.smokeToTheLeft.add(
                        VehicleSpec.leftOf(way.x, way.z, now.car().getYRot(moment)));
            }
        }

        private float requireAtARearWheel(
                VehicleRun.Moment now, SingleQuadParticle particle, String what) {
            float moment = DrawnPuff.firstMoment(now.client(), particle);
            DrawnPuff first = DrawnPuff.at(now.client(), particle, moment);
            require(first != null, "A new particle never shows");
            VehicleSpec spec = now.car().spec();
            double nearest = Double.POSITIVE_INFINITY;
            for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
                if (!spec.steers(wheel)) {
                    double off =
                            first.place().distanceTo(VehicleRun.contact(now.car(), wheel, moment));
                    nearest = Math.min(nearest, off);
                }
            }
            this.run.check(
                    nearest <= AT_THE_WHEEL,
                    now.tick(),
                    what
                            + " begins "
                            + nearest
                            + " blocks from the nearest rear wheel, at "
                            + VehicleRun.onVehicle(now.car(), first.place(), moment));
            return moment;
        }

        void requireSeen() {
            double mean =
                    this.smokeToTheLeft.stream()
                            .mapToDouble(Double::doubleValue)
                            .average()
                            .orElse(Double.NaN);
            this.run.check(
                    this.smokeToTheLeft.size() >= 30,
                    "only " + this.smokeToTheLeft.size() + " puffs came from its tyres");
            this.run.check(
                    mean < -0.02,
                    "in a left turn the smoke goes to the left by " + mean + " blocks per tick");
            this.run.check(
                    this.marksLeft >= 20 && this.marksRight >= 20,
                    "it left "
                            + this.marksLeft
                            + " marks on the left and "
                            + this.marksRight
                            + " on the right");
        }
    }

    private static boolean isNear(int colour, int wanted) {
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs((colour >> shift & 0xFF) - (wanted >> shift & 0xFF)) > 2) {
                return false;
            }
        }
        return true;
    }

    // ---- The flames ----

    private static void requireBackfire(
            VehicleRun run, VehicleKind kind, @Nullable JudgeSheet sheet) {
        VehicleSpec.Point opening = kind.spec().exhaust();
        VehicleSpec.Point way = kind.spec().exhaustDirection();
        run.until(
                "a flame comes out",
                4,
                now -> {
                    if (backfire(now.car()) < 0) {
                        return false;
                    }
                    float moment = 0.3F;
                    List<DrawnVehicle.Pass> flames =
                            DrawnVehicle.of(now.client(), now.car(), moment).passes("backfire");
                    run.check(flames.size() == 1, now.tick(), flames.size() + " flames are drawn");
                    if (flames.isEmpty()) {
                        return true;
                    }
                    DrawnVehicle.Pass flame = flames.getFirst();
                    // The first strip: the corners 0 and 3 stand in the opening, 1 and 2 at its
                    // end.
                    Vec3 start = flame.place(0).add(flame.place(3)).scale(0.5);
                    Vec3 end = flame.place(1).add(flame.place(2)).scale(0.5);
                    Vec3 car =
                            VehicleRun.inWorld(now.car(), new VehicleSpec.Point(0, 0, 0), moment);
                    double off =
                            start.add(car).distanceTo(VehicleRun.drawn(now.car(), opening, moment));
                    run.check(
                            off < 0.05, now.tick(), "the flame begins " + off + " off the opening");
                    Vec3 out = end.subtract(start);
                    float yaw = now.car().getYRot(moment);
                    double along =
                            VehicleSpec.forwardOf(out.x, out.z, yaw) * way.forward()
                                    + VehicleSpec.leftOf(out.x, out.z, yaw) * way.left();
                    run.check(
                            along > 0.9 * out.length() && out.length() > 0.5,
                            now.tick(),
                            "the flame points " + out + ", not out of the opening");
                    if (sheet != null) {
                        photographFlame(run, now, moment, sheet);
                    }
                    return true;
                });
    }

    private static void photographFlame(
            VehicleRun run, VehicleRun.Moment now, float moment, JudgeSheet sheet) {
        VehicleKind kind = now.car().kind();
        VehicleSpec.Point opening = kind.spec().exhaust();
        VehicleSpec.Point eye =
                kind == VehicleKind.TRUCK
                        ? new VehicleSpec.Point(opening.forward() - 5, 3.5, opening.up() + 1)
                        : new VehicleSpec.Point(opening.forward() - 1.5, 4, 1.8);
        run.scene.watch(
                VehicleRun.drawn(now.car(), eye, moment),
                VehicleRun.drawn(now.car(), opening, moment));
        run.picture(now.client(), sheet.cell(VehicleRun.word(kind)), moment);
        run.scene.ownView(CameraType.THIRD_PERSON_BACK);
    }

    /** Returns the ticks since the exhaust began to pop, below 0 with no flame. */
    private static double backfire(VehicleEntity car) {
        return (float)
                VehicleProbe.call(
                        EffectState.class,
                        VehicleClientState.of(car).effects,
                        "backfire",
                        new Class<?>[] {float.class},
                        0F);
    }

    // ---- The marks of a brake ----

    private static void aHardBrakeMarksTheGroundUnderEveryWheel(
            VehicleScene scene, VehicleKind kind, Sheets sheets) {
        String word = VehicleRun.word(kind);
        UUID id = parked(scene, kind, -20, -20);
        scene.rollAt(id, VehicleRun.topSpeed(kind));
        try (VehicleRun run = new VehicleRun(scene, id, word + " that brakes hard")) {
            run.ticks(3, now -> {});
            scene.hold(VehicleKeys.BRAKE);
            Map<Integer, List<Vec3>> marks = new HashMap<>();
            run.until(
                    "it stands",
                    60,
                    now -> {
                        for (SingleQuadParticle mark :
                                DrawnPuff.born(now.client(), DrawnPuff.TYRE_MARK)) {
                            sort(now, mark, marks);
                        }
                        return now.car().car().speed <= 0;
                    });
            scene.releaseAll();
            run.ticks(
                    1,
                    now -> {
                        requireLines(run, now, marks);
                        double tail = kind.spec().tail();
                        run.pictureFrom(
                                now.client(),
                                sheets.brake.cell(word),
                                VehicleRun.beside(now.car(), tail - 5, 7, 9),
                                VehicleRun.beside(now.car(), tail - 3, 0, 0));
                    });
        }
        leave(scene, id);
        scene.context.runOnClient(client -> client.particleEngine.clearParticles());
    }

    /** The marks have the colour of the ground, and lie on the block that a player sees. */
    private static void aHardBrakeMarksLooseGround(
            VehicleScene scene, Block ground, Consumer<NativeImage> cell) {
        scene.floor(ground, -40, -56, 20, -40);
        UUID id = parked(scene, VehicleKind.JEEP, -20, -48);
        // Sand, snow and mud let a car drive at 70 % of its top speed.
        scene.rollAt(id, 0.7 * VehicleRun.topSpeed(VehicleKind.JEEP));
        try (VehicleRun run = new VehicleRun(scene, id, "jeep that brakes on " + ground)) {
            run.ticks(3, now -> {});
            scene.hold(VehicleKeys.BRAKE);
            run.until("it stands", 80, now -> now.car().car().speed <= 0);
            scene.releaseAll();
            run.ticks(
                    1,
                    now -> {
                        List<DrawnPuff> marks =
                                DrawnPuff.all(
                                        now.client(), DrawnPuff.TYRE_MARK, VehicleRun.END_OF_TICK);
                        run.check(marks.size() > 40, "it left " + marks.size() + " marks");
                        for (DrawnPuff mark : marks) {
                            run.check(
                                    isNear(mark.rgb(), LOOSE_GROUND.get(ground)),
                                    "a mark of the colour " + Integer.toHexString(mark.rgb()));
                            double above = mark.place().y - VehicleScene.GROUND_Y;
                            run.check(
                                    above > 0 && above < 0.03,
                                    "a mark lies " + above + " above the top of the block");
                        }
                        double tail = VehicleKind.JEEP.spec().tail();
                        run.pictureFrom(
                                now.client(),
                                cell,
                                VehicleRun.beside(now.car(), tail - 5, 7, 9),
                                VehicleRun.beside(now.car(), tail - 3, 0, 0));
                    });
        }
        leave(scene, id);
        scene.context.runOnClient(client -> client.particleEngine.clearParticles());
    }

    /** Gives a new mark to the wheel that has laid it: the one on its line and nearest to it. */
    private static void sort(
            VehicleRun.Moment now, SingleQuadParticle mark, Map<Integer, List<Vec3>> marks) {
        float moment = DrawnPuff.firstMoment(now.client(), mark);
        Vec3 place = DrawnPuff.at(now.client(), mark, moment).place();
        int nearest = 0;
        for (int wheel = 1; wheel < now.car().spec().wheelCount(); wheel++) {
            if (place.distanceTo(VehicleRun.contact(now.car(), wheel, moment))
                    < place.distanceTo(VehicleRun.contact(now.car(), nearest, moment))) {
                nearest = wheel;
            }
        }
        marks.computeIfAbsent(nearest, wheel -> new ArrayList<>()).add(place);
    }

    /** Each wheel has one line of marks with no gap, which ends at the wheel. */
    private static void requireLines(
            VehicleRun run, VehicleRun.Moment now, Map<Integer, List<Vec3>> marks) {
        VehicleKind kind = now.car().kind();
        // From top speed the Jeep rolls 19.6 blocks and the truck 15.4.
        double shortest = kind == VehicleKind.JEEP ? 17.5 : 13.5;
        double print = kind == VehicleKind.JEEP ? 0.4595 : 0.5625;
        for (int wheel = 0; wheel < kind.spec().wheelCount(); wheel++) {
            List<Vec3> line = marks.getOrDefault(wheel, List.of());
            run.check(line.size() > 20, "wheel " + wheel + " left " + line.size() + " marks");
            if (line.isEmpty()) {
                continue;
            }
            double length = line.getFirst().distanceTo(line.getLast());
            run.check(length > shortest, "the mark of wheel " + wheel + " is " + length + " long");
            for (int i = 1; i < line.size(); i++) {
                double gap = line.get(i).distanceTo(line.get(i - 1));
                run.check(
                        gap < 1.1 * print,
                        "the mark of wheel " + wheel + " has a step of " + gap + " at square " + i);
            }
            double end =
                    line.getLast()
                            .distanceTo(
                                    VehicleRun.contact(now.car(), wheel, VehicleRun.END_OF_TICK));
            run.check(
                    end < 2 * print, "the mark of wheel " + wheel + " ends " + end + " before it");
        }
    }

    private static void aSlowBrakeLeavesNoMark(VehicleScene scene, VehicleKind kind) {
        UUID id = parked(scene, kind, -20, -20);
        double speed = VehicleRun.topSpeed(kind) / 3;
        scene.rollAt(id, speed);
        try (VehicleRun run =
                new VehicleRun(scene, id, VehicleRun.word(kind) + " that brakes from a third")) {
            double[] fastest = {0};
            run.ticks(2, now -> fastest[0] = Math.max(fastest[0], now.car().car().speed));
            scene.hold(VehicleKeys.BRAKE);
            run.until(
                    "it stands",
                    40,
                    now -> {
                        int marks = DrawnPuff.living(now.client(), DrawnPuff.TYRE_MARK).size();
                        run.check(marks == 0, now.tick(), marks + " marks lie on the ground");
                        return now.car().car().speed <= 0;
                    });
            run.check(fastest[0] > speed - 1, "it rolled at only " + fastest[0]);
        }
        leave(scene, id);
    }

    // ---- The limit ----

    private static void theSmokeOfALongDriftStaysBelowTheLimit(VehicleScene scene) {
        UUID id = parked(scene, VehicleKind.JEEP, 0, 10);
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.hold(VehicleKeys.GAS, VehicleKeys.LEFT, VehicleKeys.HANDBRAKE);
        scene.rollAt(id, SLOW_DRIFT);
        try (VehicleRun run = new VehicleRun(scene, id, "jeep in a drift of six seconds")) {
            run.atMost(SLOW_DRIFT);
            requireSmokeWithinLimit(run, 60);
            run.ticks(
                    1,
                    now ->
                            run.check(
                                    now.car().car().drift != 0, now.tick(), "the drift has ended"));
        }
        stop(scene, id, "jeep after a long drift");
        leave(scene, id);
    }

    /** Runs for six seconds and counts the live puffs of all vehicles in each tick. */
    private static void requireSmokeWithinLimit(VehicleRun run, int least) {
        int[] most = {0};
        run.ticks(
                SIX_SECONDS,
                now -> {
                    int live = DrawnPuff.living(now.client(), DrawnPuff.SMOKE).size();
                    most[0] = Math.max(most[0], live);
                    run.check(live <= MOST_SMOKE, now.tick(), live + " puffs live");
                });
        run.check(most[0] >= least, "there were never more than " + most[0] + " puffs");
    }

    /** The player and three guests burn their tyres. That would be 900 puffs with no limit. */
    private static void aCrowdSharesTheSmoke(VehicleScene scene) {
        List<UUID> cars = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            VehicleKind kind = i == 1 ? VehicleKind.JEEP : VehicleKind.TRUCK;
            UUID car = VehicleRun.placed(scene, kind, onField(0, 7.0 * (i + 1)), EAST, 1);
            scene.seat(car, 0, VehicleRun.guest(scene, "Burner" + i, onField(-20, 7.0 * i)));
            scene.guestKeys(car, CarInput.GAS | CarInput.BRAKE);
            cars.add(car);
        }
        UUID own = parked(scene, VehicleKind.JEEP, 0, 0);
        cars.add(own);
        scene.hold(VehicleKeys.GAS, VehicleKeys.BRAKE);
        try (VehicleRun run = new VehicleRun(scene, own, "four cars that burn their tyres")) {
            requireSmokeWithinLimit(run, 200);
            run.ticks(
                    1,
                    now -> {
                        for (UUID id : cars) {
                            VehicleEntity car = VehicleScene.vehicle(now.client().level, id);
                            run.check(
                                    car.flag(CarModel.BURNOUT) || id.equals(own),
                                    car.kind() + " does not spin its wheels");
                            Vec3 rear = VehicleRun.beside(car, car.spec().rearPoint(), 0, 0);
                            long near =
                                    DrawnPuff.all(now.client(), DrawnPuff.SMOKE, 1).stream()
                                            .filter(puff -> puff.place().closerThan(rear, 3.5))
                                            .count();
                            run.check(
                                    near >= 15, "a " + car.kind() + " has only " + near + " puffs");
                        }
                        run.pictureFrom(
                                now.client(),
                                "f43_effects_crowd",
                                onField(-22, 11).add(0, 11, 0),
                                onField(-4, 11));
                    });
        }
        leave(scene, own);
        cars.remove(own);
        for (UUID car : cars) {
            scene.guestKeys(car, 0);
            scene.discard(car);
        }
    }

    // ---- Jumps in the way ----

    private static void aTeleportLeavesNoStreak(VehicleScene scene) {
        UUID id = parked(scene, VehicleKind.JEEP, -20, 40);
        scene.ownView(CameraType.THIRD_PERSON_BACK);
        scene.hold(VehicleKeys.GAS, VehicleKeys.LEFT, VehicleKeys.HANDBRAKE);
        scene.rollAt(id, VehicleRun.topSpeed(VehicleKind.JEEP));
        try (VehicleRun run = new VehicleRun(scene, id, "jeep that is teleported in a drift")) {
            run.ticks(20, now -> {});
            int before = marks(scene, -100, 100);
            run.check(before > 20, "before the teleport there are only " + before + " marks");
            double from = scene.onClient(id, VehicleEntity::getX);
            scene.releaseAll();
            Vec3 target = onField(80, -30);
            scene.input.command("tp " + id + " " + target.x + " " + target.y + " " + target.z);
            run.ticks(
                    15,
                    now -> {
                        for (String kind : List.of(DrawnPuff.SMOKE, DrawnPuff.TYRE_MARK)) {
                            long between =
                                    DrawnPuff.all(now.client(), kind, 1).stream()
                                            .filter(puff ->
                                                    puff.place().x > from + 12
                                                            && puff.place().x < target.x - 12)
                                            .count();
                            run.check(
                                    between == 0,
                                    now.tick(),
                                    between
                                            + " particles "
                                            + kind
                                            + " lie on the way of the teleport");
                        }
                    });
            run.ticks(
                    1,
                    now ->
                            run.check(
                                    now.car().position().closerThan(target, 1),
                                    "it is at " + now.car().position() + ", not at " + target));
        }
        leave(scene, id);
    }

    private static int marks(VehicleScene scene, double fromX, double toX) {
        return scene.context.computeOnClient(client ->
                (int)
                        DrawnPuff.all(client, DrawnPuff.TYRE_MARK, 1).stream()
                                .filter(puff -> puff.place().x > fromX && puff.place().x < toX)
                                .count());
    }

    /** The bit of a boost that has run for long is no new boost for a client that comes near. */
    private static void aCarThatComesIntoViewPopsNoFlame(VehicleScene scene) {
        scene.stand(onField(0, 8), onField(0, 0));
        UUID id = VehicleRun.placed(scene, VehicleKind.JEEP, onField(0, 0), EAST, 1);
        VehicleGuest driver = VehicleRun.guest(scene, "Boosted", onField(0, 5));
        scene.seat(id, 0, driver);
        double away = VehicleScene.FORGET_BLOCKS;
        scene.stand(onField(away, 8), onField(away + 10, 0));
        scene.until("the jeep is out of view", 100, client -> client.level.getEntity(id) == null);
        scene.change(level -> {
            var car = VehicleScene.vehicle(level, id).car();
            car.boostShare = 0.25;
            car.boostTicks = 4000;
        });
        scene.context.waitTicks(3);
        scene.stand(onField(0, 8), onField(0, 0));
        scene.await(id);
        try (VehicleRun run = new VehicleRun(scene, id, "a jeep that comes into view")) {
            int[] boosted = {0};
            run.ticks(
                    12,
                    now -> {
                        boosted[0] += now.car().flag(CarModel.BOOST) ? 1 : 0;
                        boolean pops =
                                !DrawnVehicle.of(now.client(), now.car(), 0.3F)
                                        .passes("backfire")
                                        .isEmpty();
                        run.check(!pops && backfire(now.car()) < 0, now.tick(), "its exhaust pops");
                    });
            run.check(boosted[0] >= 10, "its boost shows in only " + boosted[0] + " ticks");
        }
        scene.discard(id);
    }

    /** A server owner can make the smoke with a command, so the game has its picture. */
    private static void theSmokeCommandShowsAPuff(VehicleScene scene) {
        scene.context.runOnClient(client -> client.particleEngine.clearParticles());
        Vec3 place = onField(4, 4).add(0, 1.5, 0);
        scene.input.command(
                "particle projectnublar:vehicle_smoke{color:[0.5,0.5,0.5,0.8],size:1.5,life:20} "
                        + place.x
                        + " "
                        + place.y
                        + " "
                        + place.z);
        scene.until("the command shows a puff", 10, client -> hasPuffAt(client, place));
    }

    private static boolean hasPuffAt(Minecraft client, Vec3 place) {
        return DrawnPuff.all(client, DrawnPuff.SMOKE, 1).stream()
                .anyMatch(puff ->
                        puff.place().closerThan(place, 1)
                                && puff.width() > 1
                                && isNear(puff.rgb(), 0x808080));
    }
}
