package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_BULB;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_CONTAINER;
import static net.dumbcode.projectnublar.block.entity.IncubatorMachine.SLOT_PLANT_MATTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A machine that the player leaves in the middle of a turn. Each case has its own world. */
final class IncubatorAway {
    private static final MachineDye DYE = new MachineDye(DyeColor.RED, DyeColor.CYAN);
    private static final int THIRD_OF_RUN = 12_000;

    /** The claw holds the egg and turns it. */
    private static final int HOLDS_TICKS = 100;

    private static final int START_TICKS = 300;
    private static final int GO_ON_TICKS = 400;
    private static final int UNLOAD_TICKS = 1200;
    private static final int STAY_AWAY_TICKS = 100;
    private static final int FAR_BLOCKS = 400;
    private static final int TICKS_PER_UNIT = 600;
    private static final float HALF_TURN = 180;

    private final IncubatorPlay play;

    private IncubatorAway(ClientGameTestContext context, TestSingleplayerContext world) {
        play = new IncubatorPlay(context, world);
    }

    static void relog(ClientGameTestContext context) {
        Kept before;
        TestWorldSave save;
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorAway away = new IncubatorAway(context, world);
            try (Restore _ = away.play.scene.window(IncubatorScreenStressClientGameTest.WINDOW)) {
                before = away.leaveInTurn("f18_x8_relog_before");
            }
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            IncubatorAway away = new IncubatorAway(context, world);
            try (Restore _ = away.play.scene.window(IncubatorScreenStressClientGameTest.WINDOW)) {
                away.checkBack("relog", before);
            }
        }
    }

    static void unload(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorAway away = new IncubatorAway(context, world);
            try (Restore _ = away.play.scene.window(IncubatorScreenStressClientGameTest.WINDOW)) {
                Kept before = away.leaveInTurn("f18_x8_unload_before");
                away.goAwayAndBack();
                away.checkBack("unload", before);
            }
        }
    }

    /** Starts a turn, stops the world while the claw holds the egg, and lets it run again. */
    private Kept leaveInTurn(String picture) {
        play.calmWorld();
        play.input.gameMode(GameType.CREATIVE);
        play.renewMachine();
        play.scene.power(MASTER);
        play.world
                .getServer()
                .runOnServer(server -> {
                    var machine = IncubatorPlay.machine(server);
                    machine.setItem(SLOT_BULB, new ItemStack(ItemInit.WARM_BULB.get()));
                    machine.setItem(
                            SLOT_CONTAINER, new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
                    Bed.TURN.load(machine, DYE, EggPrinterScene.FULL_ENERGY_FE, THIRD_OF_RUN, 0);
                });
        play.context.waitFor(
                client -> {
                    ArmEvent event = IncubatorPlay.machine(client.level).armEvent();
                    return event.kind() == ArmEvent.Kind.TURN
                            && client.level.getGameTime() - event.startGameTime() >= HOLDS_TICKS;
                },
                START_TICKS);
        try (Restore _ = play.scene.frozenTicks()) {
            play.context.waitTicks(2);
            play.worldPicture(
                    picture, IncubatorBuildAndTurnClientGameTest.OPEN, EggPrinterScene.SHEET);
            Kept kept = kept();
            require(
                    kept.arm().kind() == ArmEvent.Kind.TURN && kept.arm().chainStep() == 1,
                    "The machine is not in its first turn: " + kept.arm());
            Constants.LOG.info("[F18] X8 left with {}", kept);
            return kept;
        }
    }

    private Kept kept() {
        return play.world.getServer().computeOnServer(Kept::of);
    }

    private void goAwayAndBack() {
        Vec3 far = IncubatorPlay.standBefore(MASTER.east(FAR_BLOCKS));
        play.input.stand(far, far.add(0, 1, 5));
        int chunkX = SectionPos.blockToSectionCoord(MASTER.getX());
        int chunkZ = SectionPos.blockToSectionCoord(MASTER.getZ());
        play.world
                .getServer()
                .waitFor(
                        server ->
                                server.overworld().getChunkSource().getChunkNow(chunkX, chunkZ)
                                        == null,
                        UNLOAD_TICKS);
        play.context.waitFor(client -> client.level.getBlockEntity(MASTER) == null);
        play.context.waitTicks(STAY_AWAY_TICKS);
        play.input.stand(IncubatorPlay.standBefore(MASTER), Vec3.atCenterOf(MASTER));
    }

    /** Compares the machine with the one that the player left, and lets the arm go on. */
    private void checkBack(String name, Kept before) {
        play.world.getConnection().waitForChunksRender();
        Fixture.waitForMachine(play.context, MASTER, IncubatorFixtures.block());
        try (Restore _ = play.scene.frozenTicks()) {
            play.context.waitTicks(2);
            play.world.getConnection().waitForClientboundPackets();
            Kept after = kept();
            Constants.LOG.info("[F18] X8 {} came back with {}", name, after);
            play.worldPicture(
                    "f18_x8_" + name + "_after",
                    IncubatorBuildAndTurnClientGameTest.OPEN,
                    EggPrinterScene.SHEET);
            after.requireKept(before);
            List<String> server =
                    play.world
                            .getServer()
                            .computeOnServer(s -> IncubatorPlay.bed(IncubatorPlay.machine(s)));
            play.context.runOnClient(client -> {
                var machine = IncubatorPlay.machine(client.level);
                require(
                        IncubatorPlay.bed(machine).equals(server)
                                && machine.dye().equals(DYE)
                                && machine.bedded(),
                        "The client shows " + IncubatorPlay.bed(machine) + ", not " + server);
                requireLegalPose(client);
            });
        }
        int place = before.arm().place();
        play.context.waitFor(
                client -> {
                    requireLegalPose(client);
                    return IncubatorPlay.machine(client.level).eggSpin(place) == HALF_TURN;
                },
                GO_ON_TICKS);
    }

    /** Requires a pose that the arm can have and that cuts neither the machine nor its lid. */
    private static void requireLegalPose(Minecraft client) {
        var machine = IncubatorPlay.machine(client.level);
        long now = client.level.getGameTime();
        ArmFrame frame = new ArmFrame();
        ArmTimeline.pose(machine.armEvent(), now, 0, frame);
        float lift = machine.lid().heightPx(now, 0);
        require(
                ArmSolver.solve(frame)
                        && ArmClearance.frameClear(
                                frame, lift, new EggSpot[0], 0, IncubatorPlay.NONE),
                "The arm is in the machine at "
                        + frame.toHandPose()
                        + " with the lid at "
                        + lift
                        + ", by "
                        + machine.armEvent());
    }

    /**
     * What must come back.
     *
     * @param eggs the kind, the species and the spot of each egg, but not its turn
     * @param slots the leaves, the bulb and the container
     * @param progress the paid ticks of each egg
     */
    private record Kept(
            List<String> eggs,
            List<ItemStack> slots,
            List<Integer> progress,
            int gauge,
            MachineDye dye,
            ArmEvent arm,
            long gameTime) {
        /** Server thread only. */
        static Kept of(MinecraftServer server) {
            var machine = IncubatorPlay.machine(server);
            List<String> eggs = new ArrayList<>();
            List<Integer> progress = new ArrayList<>();
            for (int place = 0; place < EGG_PLACES; place++) {
                eggs.add(
                        machine.eggKind(place)
                                + " "
                                + machine.eggSpecies(place)
                                + " "
                                + machine.eggSpot(place));
                progress.add(IncubatorFixtures.progress(machine, place));
            }
            return new Kept(
                    List.copyOf(eggs),
                    List.of(
                            machine.getItem(SLOT_PLANT_MATTER).copy(),
                            machine.getItem(SLOT_BULB).copy(),
                            machine.getItem(SLOT_CONTAINER).copy()),
                    List.copyOf(progress),
                    machine.plantMatter(),
                    machine.dye(),
                    machine.armEvent(),
                    server.overworld().getGameTime());
        }

        void requireKept(Kept before) {
            require(eggs.equals(before.eggs), "Eggs " + before.eggs + " became " + eggs);
            for (int slot = 0; slot < slots.size(); slot++) {
                require(
                        ItemStack.matches(slots.get(slot), before.slots.get(slot)),
                        "Slots " + before.slots + " became " + slots);
            }
            require(dye.equals(before.dye), "The dye " + before.dye + " became " + dye);
            long elapsed = gameTime - before.gameTime;
            long most = elapsed / TICKS_PER_UNIT + 1;
            require(
                    elapsed >= 0 && gauge <= before.gauge && gauge >= before.gauge - most,
                    "Plant matter " + before.gauge + " became " + gauge);
            for (int place = 0; place < EGG_PLACES; place++) {
                int more = progress.get(place) - before.progress.get(place);
                require(
                        more >= 0 && more <= elapsed,
                        "Place " + place + " got " + more + " ticks in " + elapsed);
            }
        }
    }
}
