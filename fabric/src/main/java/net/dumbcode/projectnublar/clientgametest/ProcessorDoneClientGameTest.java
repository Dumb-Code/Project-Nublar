package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_START;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/**
 * F1.3 P5. Three runs end while the player looks at the screen: a T. rex fossil, a Triceratops
 * fossil and a piece of amber, each with a new iron filter.
 *
 * <p>Code checks: the fossil tubes hold their species, 35 % DNA (34.5 % rounded to a whole percent,
 * D545), the fossil's biome group and the source FOSSIL; the amber tube is unidentified with the
 * source AMBER; the first grid slot has the one green glow, the chip reads "Done" and the arrow has
 * no glow and no fill. The message is "Tube ready: ..." when that fits in the panel and "Ready:
 * ..." when it does not. The amber tube's message, its tooltip and the whole screen name no
 * species, and its icon is the plain full tube. In the first run a water bucket waits in its slot,
 * because the tank has no room. The machine takes it right after the run: the message of the tube
 * stays until its end and no water message replaces it or follows it.
 *
 * <p>The two fossil pictures have templates ({@link ScreenTemplate}), with the message as its own
 * part. The amber picture has none: its percent is random.
 *
 * <p>Every picture shows the slate panel with the green chip "Done", a full tube with a soft green
 * glow in the first slot of the 3 x 3 grid, sand in the second one and no amber glow. The fossil
 * slot and the test tube slot are empty, and the arrow is dark with no glow. The message is a dark
 * box with a green bar at its left end, over the bottom edge of the slate panel and inside its
 * width. Nothing lies right of the panel (D531).
 *
 * <ul>
 *   <li>{@code f13_p05_done_short_message.png}, mock-up {@code step6_done}: the message reads
 *       "Ready: Tyrannosaurus 35%". The tube has a small T. rex mark. The gauge is full and an
 *       empty bucket is in the bucket slot, but no text names water.
 *   <li>{@code f13_p05_done_long_message.png}, mock-up {@code step6_done}: the message reads "Tube
 *       ready: Triceratops 35%". The tube has a small Triceratops mark.
 *   <li>{@code f13_p05_done_amber.png}: the message reads "Tube ready: Unidentified" and a percent
 *       (a random one, 0 to 92). The tube is a plain full tube with no animal mark. No species name
 *       is in the picture.
 *   <li>{@code f14b_p09_stacked_tubes.png}: the first output slot holds a stack of two filled
 *       Tyrannosaurus DNA tubes after both fossils have run through the same filter.
 *   <li>{@code f114_p52_done_last_tick.png}: a run at normal speed in its last tick. The chip is
 *       green and reads "Done", and the arrow has no glow, although the machine still counts as
 *       working in this tick (F1.14 P52).
 * </ul>
 */
public final class ProcessorDoneClientGameTest implements FabricClientGameTest {
    private static final double PRISTINE_ON_NEW_IRON_FILTER = 0.35;
    private static final double TOLERANCE = 1e-9;

    /** Leaves room for less than a bucket in the tank of 2000 mB until one run is over. */
    private static final int WATER_BEFORE_THE_RUN = 1250;

    private static final int FULL_TANK = 2000;

    /** A little more than the 2.4 s of a message, for the ticks that a slow machine adds. */
    private static final int MESSAGE_TIMEOUT_TICKS = 100;

    private static final int AFTER_MESSAGE_TICKS = 20;

    /** The run ends in the first of these ticks, and the machine stops in a later one. */
    private static final int END_TICKS = 5;

    private static final int TUBE_X = 59;
    private static final int TUBE_Y = 66;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.place(MASTER);
            scene.power(MASTER);
            try (Restore _ = scene.hideReadouts();
                    Restore _ = scene.reducedMotion();
                    Restore _ = scene.onlySand()) {
                scene.open(MASTER, Direction.NORTH);
                finishRexWithAWaitingBucket(scene);
                finishTriceratops(scene);
                finishAmber(scene);
                stackTwoTubes(scene);
                finishAtNormalSpeed(scene);
            }
        }
    }

    /**
     * P52: steps a run over its end. The last tick is paid, so the menu still says that the machine
     * works while the chip says Done.
     */
    private static void finishAtNormalSpeed(ProcessorScene scene) {
        load(scene, ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.PRISTINE));
        scene.context.waitFor(client ->
                client.level.getBlockEntity(MASTER) instanceof ProcessorBlockEntity machine
                        && machine.isActive()
                        && machine.clock(0).running());
        ScreenFrames frames = ProcessorScreensClientGameTest.frames(scene);
        try (Restore _ = frames.freeze()) {
            int run =
                    scene.world
                            .getServer()
                            .computeOnServer(server ->
                                    ProcessorScene.machine(server.overworld(), MASTER)
                                            .clock(0)
                                            .runTimeTicks());
            scene.advanceRunTo(run - 1);
            scene.context.waitTicks(2);
            scene.checkFrame(frame ->
                    require(frame.arrowGlows(), "The arrow has no glow in the last tick but one"));
            boolean seen = false;
            for (int tick = 0; tick < END_TICKS; tick++) {
                frames.step(1);
                scene.context.waitTicks(2);
                if (scene.frame(ProcessorDoneClientGameTest::isDoneWhileActive) && !seen) {
                    seen = true;
                    scene.capture("f114_p52_done_last_tick");
                }
            }
            require(seen, "No tick had the status Done while the machine still worked");
        }
    }

    /** Requires a dark arrow at Done; returns whether the menu then still says "works". */
    private static boolean isDoneWhileActive(ProcessorFrame frame) {
        if (frame.status() != Kind.DONE) {
            return false;
        }
        require(!frame.arrowGlows(), "The arrow glows beside the chip " + frame.chip());
        int flags = frame.menu().data(MachineMenu.DATA_FLAGS);
        return (flags & MachineBlockEntity.FLAG_ACTIVE) != 0;
    }

    private static void stackTwoTubes(ProcessorScene scene) {
        try (Restore _ = scene.frozenTicks()) {
            scene.world
                    .getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        var machine = ProcessorScene.machine(level, MASTER);
                        for (int slot = 0; slot < OUTPUT_SLOT_COUNT; slot++) {
                            machine.setItem(OUTPUT_SLOT_START + slot, ItemStack.EMPTY);
                        }
                        machine.getFluidTank().fill(0, Fluids.WATER, FULL_TANK, false);
                        machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
                        machine.setItem(
                                SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), 2));
                        machine.setItem(
                                SLOT_INPUT,
                                FossilItem.create(
                                                EntityInit.TYRANNOSAURUS_REX.getId(),
                                                FossilPiece.NECK,
                                                Quality.PRISTINE,
                                                BiomeGroup.DESERT)
                                        .copyWithCount(2));
                        require(
                                machine.getItem(SLOT_INPUT).getCount() == 2
                                        && machine.getItem(OUTPUT_SLOT_START).isEmpty(),
                                "The stacking test requires two fossils and an empty grid");
                        boolean turbo = MachineTurbo.isOn();
                        try {
                            MachineTurbo.set(true);
                            ProcessorScene.charge(machine);
                            ProcessorFixtures.runTurboCycle(level, machine);
                            require(
                                    machine.getItem(SLOT_INPUT).getCount() == 1
                                            && machine.getItem(OUTPUT_SLOT_START).getCount() == 1,
                                    "The first run did not produce one tube and leave one fossil");
                            ProcessorScene.charge(machine);
                            ProcessorFixtures.runTurboCycle(level, machine);
                            require(
                                    machine.getItem(SLOT_INPUT).isEmpty()
                                            && machine.getItem(SLOT_FILTER).getDamageValue() == 2,
                                    "Both fossils must run through the same filter");
                            requireStackedTubes(machine.getItem(OUTPUT_SLOT_START));
                        } finally {
                            MachineTurbo.set(turbo);
                        }
                    });
            scene.context.waitFor(
                    client ->
                            client.gui.screen() instanceof ProcessorScreen screen
                                    && screen.getMenu()
                                                    .getSlot(OUTPUT_SLOT_START)
                                                    .getItem()
                                                    .getCount()
                                            == 2,
                    80);
            scene.checkFrame(frame ->
                    requireStackedTubes(frame.menu().getSlot(OUTPUT_SLOT_START).getItem()));
            scene.parkMouse();
            scene.captureAndCompare("f14b_p09_stacked_tubes", new Region(362, 163, 44, 44));
        }
    }

    private static void requireStackedTubes(ItemStack output) {
        require(
                output.is(ItemInit.TEST_TUBE_ITEM.get())
                        && output.getCount() == 2
                        && output.has(DataComponentInit.DNA_DATA.get()),
                "Expected both DNA tubes in the same grid slot, found " + output);
        DNAData sample = DNAData.fromStack(output);
        require(
                sample.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                        && Math.abs(sample.getDnaPercentage() - PRISTINE_ON_NEW_IRON_FILTER)
                                <= TOLERANCE,
                "The stacked tubes do not both hold 35% Tyrannosaurus DNA");
    }

    private static void finishRexWithAWaitingBucket(ProcessorScene scene) {
        scene.change(machine -> {
            machine.getFluidTank().fill(0, Fluids.WATER, WATER_BEFORE_THE_RUN, false);
            machine.setItem(SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        });
        load(scene, ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.PRISTINE));
        scene.change(machine ->
                require(
                        machine.waterMb() == WATER_BEFORE_THE_RUN
                                && machine.getItem(SLOT_WATER).is(Items.WATER_BUCKET),
                        "The bucket must wait for the run's end, the tank has "
                                + machine.waterMb()
                                + " mB"));
        scene.finishRun();
        requireFossilTube(scene, EntityInit.TYRANNOSAURUS_REX.get());
        scene.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().waterMb() == FULL_TANK
                        && screen.getMenu().getSlot(SLOT_WATER).getItem().is(Items.BUCKET));
        String message = "Ready: Tyrannosaurus 35%";
        requireDone(scene, message);
        scene.captureScreen("f13_p05_done_short_message", ScreenTemplate.MESSAGE);
        requireNoWaterMessage(scene, message);
    }

    private static void finishTriceratops(ProcessorScene scene) {
        load(scene, ProcessorScene.fossil(EntityInit.TRICERATOPS.getId(), Quality.PRISTINE));
        scene.finishRun();
        requireFossilTube(scene, EntityInit.TRICERATOPS.get());
        requireDone(scene, "Tube ready: Triceratops 35%");
        scene.captureScreen("f13_p05_done_long_message", ScreenTemplate.MESSAGE);
    }

    private static void finishAmber(ProcessorScene scene) {
        load(scene, AmberItem.create(DepthBand.CRETACEOUS, BiomeGroup.DESERT));
        scene.finishRun();
        DNAData sample = tubeSample(scene);
        require(
                sample.getState() == DnaState.UNIDENTIFIED
                        && sample.getSource() == DnaSource.AMBER
                        && sample.getBiomeGroup() == BiomeGroup.DESERT
                        && sample.getDnaPercentage() > 0,
                "The amber run gave a wrong sample: "
                        + sample.getState()
                        + ", "
                        + sample.getSource()
                        + ", "
                        + sample.getDnaPercentage());
        requireDone(
                scene,
                "Tube ready: Unidentified " + DNAData.percentText(sample.getDnaPercentage()) + "%");
        scene.checkFrame(ProcessorDoneClientGameTest::requireNoSpecies);
        scene.capture("f13_p05_done_amber");

        scene.context.runOnClient(client -> {
            ItemStack tube =
                    ProcessorFrame.screen(client).getMenu().getSlot(OUTPUT_SLOT_START).getItem();
            Set<Identifier> icon = ItemQuads.sprites(ItemQuads.of(client, tube));
            require(
                    icon.equals(Set.of(Constants.modLoc("item/test_tube_full"))),
                    "The amber tube's icon draws " + icon);
        });
        ProcessorFrame away = scene.context.computeOnClient(ProcessorFrame::new);
        scene.pointAtSlot(Panel.PROCESSOR, OUTPUT_SLOT_START);
        scene.checkFrame(frame -> {
            require(
                    frame.linesNotIn(away).contains("Unidentified DNA"),
                    "The tube's tooltip reads " + frame.linesNotIn(away));
            requireNoSpecies(frame);
        });
    }

    /** Empties the grid, waits for the last message's end and puts in one run's inputs. */
    private static void load(ProcessorScene scene, ItemStack input) {
        scene.change(machine -> {
            for (int slot = 0; slot < OUTPUT_SLOT_COUNT; slot++) {
                machine.setItem(OUTPUT_SLOT_START + slot, ItemStack.EMPTY);
            }
        });
        scene.context.waitFor(
                client -> {
                    if (!(client.gui.screen() instanceof ProcessorScreen screen)) {
                        return false;
                    }
                    ProcessorFrame frame = new ProcessorFrame(client, screen);
                    return !frame.menu().getSlot(OUTPUT_SLOT_START).hasItem()
                            && frame.hasNoMessage();
                },
                MESSAGE_TIMEOUT_TICKS);
        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(SLOT_INPUT, input);
        });
    }

    private static DNAData tubeSample(ProcessorScene scene) {
        return scene.world
                .getServer()
                .computeOnServer(server -> {
                    ItemStack tube =
                            ProcessorScene.machine(server.overworld(), MASTER)
                                    .getItem(OUTPUT_SLOT_START);
                    require(
                            tube.is(ItemInit.TEST_TUBE_ITEM.get())
                                    && tube.getCount() == 1
                                    && tube.has(DataComponentInit.DNA_DATA.get()),
                            "The run did not give one DNA tube, but " + tube);
                    return DNAData.fromStack(tube);
                });
    }

    private static void requireFossilTube(ProcessorScene scene, EntityType<?> species) {
        DNAData sample = tubeSample(scene);
        require(
                sample.getEntityType() == species
                        && Math.abs(sample.getDnaPercentage() - PRISTINE_ON_NEW_IRON_FILTER)
                                <= TOLERANCE
                        && sample.getBiomeGroup() == BiomeGroup.DESERT
                        && sample.getSource() == DnaSource.FOSSIL
                        && sample.getState() == DnaState.IDENTIFIED,
                "The tube holds " + sample.getEntityType() + " at " + sample.getDnaPercentage());
    }

    private static void requireDone(ProcessorScene scene, String message) {
        scene.checkFrame(frame -> {
            require(
                    frame.status() == Kind.DONE
                            && frame.chip().text().equals("Done")
                            && frame.chip().look().equals("chip_ok"),
                    "The screen is not done: " + frame.status() + ", " + frame.chip());
            frame.requireAtRest();
            frame.requireOnlyGlow("glow_slot_ok", TUBE_X, TUBE_Y);
            frame.requireNoLabel();
            frame.requireMessage(message, "message_bar_ok");
            require(
                    frame.menu().getSlot(OUTPUT_SLOT_START + 1).getItem().is(Items.SAND),
                    "The by-product is not in the second grid slot");
        });
    }

    /** Follows the tube's message to its end: no other text may take its place or come after it. */
    private static void requireNoWaterMessage(ProcessorScene scene, String tubeMessage) {
        int quietTicks = 0;
        for (int tick = 0; tick < MESSAGE_TIMEOUT_TICKS; tick++) {
            Optional<String> shown = scene.frame(ProcessorFrame::message);
            require(
                    shown.isEmpty() || (quietTicks == 0 && shown.get().equals(tubeMessage)),
                    "The message " + shown + " wiped or followed the tube's message");
            quietTicks = shown.isEmpty() ? quietTicks + 1 : 0;
            if (quietTicks == AFTER_MESSAGE_TICKS) {
                return;
            }
            scene.context.waitTick();
        }
        throw new IllegalStateException("The tube's message never ended");
    }

    private static void requireNoSpecies(ProcessorFrame frame) {
        var species = FossilTable.current().species();
        require(!species.isEmpty(), "The fossil table has no species to look for");
        for (var entry : species) {
            String name =
                    BuiltInRegistries.ENTITY_TYPE
                            .getValue(entry.species())
                            .getDescription()
                            .getString();
            require(!frame.mentions(name), "The screen of an amber run names " + name);
        }
    }
}
