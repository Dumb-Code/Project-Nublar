package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.CuboidGizmo;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * The lab's blocks in the hands of a survival player: the cracks of mining, the boxes that show the
 * room of a machine, and the colour on a map (F1.14 scene S1; audits 180, 609 and 754).
 *
 * <ul>
 *   <li>The player holds the left button on a side cell of an idle Sequencer, of one that works, of
 *       a advanced generator and on a cable. {@code f114_cracks_<name>_30} shows thin cracks over
 *       the whole model, also on the cell that the player does not mine; {@code
 *       f114_cracks_<name>_70} shows more and wider ones in the same places. {@code
 *       f114_cracks_<name>_stopped}, after the button is up, shows the clean model again. When the
 *       block breaks, no cracks stay.
 *   <li>The player holds the first part of the advanced generator with one stone in its place, in
 *       each of the four directions. {@code f114_boxes_<direction>}: one red box at the stone, seen
 *       through it, and green boxes round the other 15 blocks of the place. {@code
 *       f114_boxes_assembled}: the same with the finished generator in the hand.
 *   <li>A click with a Processor Base beside a wall. {@code f114_boxes_wall}: six red boxes at the
 *       blocks of the wall that stand in the machine's place, no green box and no machine. They go
 *       after 3 seconds, and the item is still in the hand.
 *   <li>{@code f114_lab_map}: the player holds a map of a lab on a stone floor. Each machine,
 *       generator and cable is light metal grey on the darker grey of the stone.
 * </ul>
 */
public final class LabBlocksClientGameTest implements FabricClientGameTest {
    private static final BlockPos IDLE = new BlockPos(4, -60, 0);
    private static final BlockPos WORKING = new BlockPos(12, -60, 0);
    private static final BlockPos GENERATOR = new BlockPos(22, -60, 0);
    private static final BlockPos CABLE = new BlockPos(31, -60, 0);
    private static final BlockPos PLACE = new BlockPos(8, -60, -14);
    private static final BlockPos WALLED = new BlockPos(8, -60, -25);

    private static final int LOW_STAGE = 3;
    private static final int HIGH_STAGE = 7;
    private static final int MINE_TIMEOUT_TICKS = 400;
    private static final int STATE_TIMEOUT_TICKS = 300;
    private static final int SETTLE_TICKS = 3;

    /** A crack changes at least this share of the pixels of a part of the model. */
    private static final double LEAST_CRACKED = 0.01;

    /** The clean model again: a few pixels may differ. */
    private static final double MOST_CLEAN = 0.002;

    private static final int CRACK_SLACK = 8;

    /** The two line colours of the boxes ({@code PlacementBoxes}). */
    private static final int FREE_COLOUR = 0xFF55FF55;

    private static final int BLOCKED_COLOUR = 0xFFFF5555;
    private static final int LINE_SLACK = 40;
    private static final int LEAST_LINE_PIXELS = 30;
    private static final long SHOWN_MILLIS = 3_000;
    private static final long MILLIS_SLACK = 700;

    /** The lab for the map: every column from here to there is the floor or a block of the lab. */
    private static final BlockPos LAB_FIRST = new BlockPos(0, -60, 5);

    private static final BlockPos LAB_LAST = new BlockPos(24, -60, 14);
    private static final int MAP_SIDE = 128;
    private static final int MAP_COLOUR_SHIFT = 2;
    private static final int EMPTY_HOTBAR = 8;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            PlayerInput input = site.scene.input;
            input.command("fill -20 -61 -30 36 -61 16 minecraft:smooth_stone");
            try (Restore _ = site.scene.processor.hideReadouts()) {
                mineTheLab(site);
                showTheRoom(site);
                clickBesideAWall(site);
            }
            drawTheMap(site);
        }
    }

    // The cracks (audit 180).

    /**
     * A block to mine.
     *
     * @param name its name in the pictures
     * @param core the block that holds the machine
     * @param feet where the player stands
     * @param aim the point to look at
     * @param isSide true for a block that the test may mine
     * @param low a corner of the part of the model whose pixels are read
     * @param high the opposite corner
     */
    private record Target(
            String name,
            BlockPos core,
            Vec3 feet,
            Vec3 aim,
            Predicate<BlockPos> isSide,
            Vec3 low,
            Vec3 high) {}

    private static void mineTheLab(Site site) {
        PlayerInput input = site.scene.input;
        site.server(level -> {
            MachineChainClientGameTest.placeSequencer(level, IDLE);
            MachineChainClientGameTest.placeSequencer(level, WORKING);
        });
        site.place(GENERATOR, Direction.EAST);
        site.scene.processor.scene.line(CABLE.west(), 3);
        SequencerPlayer.beginRiggedSynthesis(site.world, WORKING);
        input.gameMode(GameType.SURVIVAL);
        input.give(Map.of());
        input.select(EMPTY_HOTBAR);
        site.context.waitFor(
                client -> !isAnimated(client, IDLE) && isAnimated(client, WORKING),
                STATE_TIMEOUT_TICKS);

        mine(site, sequencer("idle", IDLE), 0);
        mine(site, sequencer("working", WORKING), 0);
        Vec3 side = Vec3.atLowerCornerOf(GENERATOR);
        mine(
                site,
                new Target(
                        "generator",
                        GENERATOR,
                        side.add(2, 0, -2.8),
                        side.add(1.5, 0.7, 0.1),
                        pos -> !pos.equals(GENERATOR) && pos.getX() < GENERATOR.getX() + 3,
                        side.add(3.1, 1.2, 0.1),
                        side.add(3.8, 1.8, 0.1)),
                0);
        Vec3 cable = Vec3.atLowerCornerOf(CABLE);
        // A cable breaks seven times as fast as a machine, so the player is slower here.
        mine(
                site,
                new Target(
                        "cable",
                        CABLE,
                        cable.add(0.5, 0, -1.6),
                        cable.add(0.5, 0.5, 0.375),
                        CABLE::equals,
                        cable.add(0.1, 0.4, 0.375),
                        cable.add(0.9, 0.6, 0.375)),
                1);
    }

    /** The player mines the lower west cell; the pixels are those of the upper east cell. */
    private static Target sequencer(String name, BlockPos master) {
        Vec3 corner = Vec3.atLowerCornerOf(master);
        return new Target(
                name,
                master,
                corner.add(0, 0, -2.6),
                corner.add(-0.5, 0.5, 0.25),
                pos -> pos.getX() == master.getX() - 1,
                corner.add(0.15, 1.15, 0.25),
                corner.add(0.85, 1.85, 0.25));
    }

    private static boolean isAnimated(Minecraft client, BlockPos master) {
        return client.level.getBlockEntity(master) instanceof SequencerBlockEntity machine
                && machine.isPowered()
                && machine.getBlockState().getValue(MachineBlock.ANIMATED);
    }

    /** Mines the target with stops at 30 % and 70 %, lets go, then mines it until it breaks. */
    private static void mine(Site site, Target target, int fatigue) {
        PlayerInput input = site.scene.input;
        input.command("effect give @p minecraft:mining_fatigue infinite " + fatigue + " true");
        input.aim(target.feet(), target.aim(), hit -> target.isSide().test(hit.getBlockPos()));
        site.world.getConnection().waitForChunksRender();
        // The stopped machine stands still in all the pictures. A player can mine all the same.
        site.scene.freeze();
        String name = "f114_cracks_" + target.name();
        Path clean = site.still(name + "_clean");
        PixelBox region = region(site, clean, target);
        requireCracks(site, target, -1);

        input.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        double low;
        double high;
        try {
            low = crackTo(site, target, LOW_STAGE, clean, region);
            high = crackTo(site, target, HIGH_STAGE, clean, region);
        } finally {
            input.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        require(
                low >= LEAST_CRACKED && high > low,
                name + ": cracks on " + low + " of the pixels at 30 % and " + high + " at 70 %");
        site.context.waitTicks(SETTLE_TICKS);
        requireCracks(site, target, -1);
        double left = changed(clean, site.still(name + "_stopped"), region);
        require(left <= MOST_CLEAN, name + ": cracks on " + left + " after the player stopped");

        site.thaw();
        input.command("effect clear @p");
        input.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        try {
            site.context.waitFor(
                    client -> client.level.getBlockState(target.core()).isAir(),
                    MINE_TIMEOUT_TICKS);
        } finally {
            input.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        site.context.waitTicks(SETTLE_TICKS);
        site.context.runOnClient(client ->
                require(
                        client.level.destructionProgress().isEmpty(),
                        name + ": the broken block left its cracks"));
    }

    /** Waits for a stage of the mining and takes its picture; returns the share of new pixels. */
    private static double crackTo(
            Site site, Target target, int stage, Path clean, PixelBox region) {
        site.context.waitFor(
                client -> client.gameMode.getDestroyStage() >= stage, MINE_TIMEOUT_TICKS);
        requireCracks(site, target, stage);
        Path picture = site.still("f114_cracks_" + target.name() + "_" + stage + "0");
        site.context.runOnClient(client ->
                require(
                        client.gameMode.getDestroyStage() == stage,
                        "The picture of "
                                + target.name()
                                + " came too late: the mining is at "
                                + client.gameMode.getDestroyStage()));
        return changed(clean, picture, region);
    }

    /** Requires one mined block at this stage, and one pass of its cracks over a machine; or -1. */
    private static void requireCracks(Site site, Target target, int stage) {
        site.context.runOnClient(client -> {
            var progress = client.level.destructionProgress();
            if (stage < 0) {
                require(progress.isEmpty(), "Cracks without mining at " + target.name());
            } else {
                BlockPos mined = BlockPos.of(progress.keySet().iterator().nextLong());
                require(
                        progress.size() == 1
                                && target.isSide().test(mined)
                                && progress.get(mined.asLong()).last().getProgress() == stage,
                        "Wrong mining progress at " + mined + ": " + progress);
            }
            if (client.level.getBlockEntity(target.core()) == null || target.core().equals(CABLE)) {
                return;
            }
            DrawnMachine drawn = DrawnMachine.of(client, target.core());
            int all = drawn.passes("destroy_stage_");
            int wanted = stage < 0 ? 0 : 1;
            require(
                    all == wanted
                            && (stage < 0 || drawn.passes("destroy_stage_" + stage) == wanted),
                    target.name() + " draws " + all + " passes of cracks at stage " + stage);
        });
    }

    private static PixelBox region(Site site, Path picture, Target target) {
        Pixel first = site.pixelAt(picture, target.low());
        Pixel second = site.pixelAt(picture, target.high());
        PixelBox box =
                new PixelBox(
                        Math.min(first.x(), second.x()),
                        Math.min(first.y(), second.y()),
                        Math.max(first.x(), second.x()),
                        Math.max(first.y(), second.y()));
        require(box.area() > 0, "No pixels to read in " + picture);
        return box;
    }

    private static double changed(Path clean, Path picture, PixelBox region) {
        BufferedImage before = Pictures.read(clean);
        BufferedImage after = Pictures.read(picture);
        int changed = 0;
        for (int y = region.top(); y < region.bottom(); y++) {
            for (int x = region.left(); x < region.right(); x++) {
                if (Pictures.differs(before.getRGB(x, y), after.getRGB(x, y), CRACK_SLACK)) {
                    changed++;
                }
            }
        }
        return (double) changed / region.area();
    }

    // The boxes of the room (audit 609).

    private static void showTheRoom(Site site) {
        site.scene.input.gameMode(GameType.CREATIVE);
        ItemStack chassis = new ItemStack(ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            showTheRoom(site, chassis, direction, "f114_boxes_" + direction.getName());
        }
        ItemStack assembled = new ItemStack(BlockInit.ADVANCED_GENERATOR.get());
        showTheRoom(site, assembled, Direction.NORTH, "f114_boxes_assembled");
        site.scene.input.give(Map.of());
        site.context.waitTicks(SETTLE_TICKS);
        site.context.runOnClient(client ->
                require(boxes(client).isEmpty(), "An empty hand shows boxes: " + boxes(client)));
    }

    private static void showTheRoom(Site site, ItemStack held, Direction direction, String name) {
        PlayerInput input = site.scene.input;
        BlockPos stone =
                AdvancedGeneratorCells.cellPos(
                        PLACE, direction, AdvancedGeneratorCells.cell(1, 2, 0));
        site.scene.processor.scene.place(stone, Blocks.STONE);
        input.give(Map.of(0, held));
        input.select(0);
        input.aim(
                Vec3.atBottomCenterOf(PLACE).relative(direction.getOpposite(), 2),
                PLACE.below(),
                Direction.UP);
        site.context.waitTicks(SETTLE_TICKS);
        Map<BlockPos, Integer> expected = new HashMap<>();
        for (int cell = 0; cell < AdvancedGeneratorCells.CELLS; cell++) {
            BlockPos pos = AdvancedGeneratorCells.cellPos(PLACE, direction, cell);
            expected.put(pos, pos.equals(stone) ? BLOCKED_COLOUR : FREE_COLOUR);
        }
        Map<BlockPos, Integer> shown = site.context.computeOnClient(LabBlocksClientGameTest::boxes);
        require(shown.equals(expected), name + " shows " + shown + ", not " + expected);
        Path picture = site.still(name);
        requireLines(picture, FREE_COLOUR);
        requireLines(picture, BLOCKED_COLOUR);
        site.scene.processor.scene.place(stone, Blocks.AIR);
    }

    private static void clickBesideAWall(Site site) {
        PlayerInput input = site.scene.input;
        // The Processor's place reaches west, south and up from the clicked block.
        Map<BlockPos, Integer> wall = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(WALLED.west(), WALLED.west().south().above(2))) {
            wall.put(pos.immutable(), BLOCKED_COLOUR);
        }
        wall.keySet().forEach(pos -> site.scene.processor.scene.place(pos, Blocks.STONE));
        ItemStack base = new ItemStack(BlockInit.PROCESSOR_MACHINE.partItems().getFirst().get());
        input.gameMode(GameType.SURVIVAL);
        input.give(Map.of(0, base));
        input.select(0);
        input.aim(Vec3.atBottomCenterOf(WALLED).add(0, 0, -2.5), WALLED.below(), Direction.UP);
        site.context.runOnClient(client ->
                require(boxes(client).isEmpty(), "Boxes before the click: " + boxes(client)));
        long clicked = Util.getMillis();
        input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        input.sync();
        Map<BlockPos, Integer> shown = site.context.computeOnClient(LabBlocksClientGameTest::boxes);
        require(shown.equals(wall), "The click beside the wall shows " + shown + ", not " + wall);
        requireLines(site.still("f114_boxes_wall"), BLOCKED_COLOUR);

        long last = Util.getMillis();
        while (last - clicked <= SHOWN_MILLIS + MILLIS_SLACK
                && !site.context.computeOnClient(client -> boxes(client).isEmpty())) {
            last = Util.getMillis();
            site.context.waitTick();
        }
        long shownMillis = last - clicked;
        require(
                Math.abs(shownMillis - SHOWN_MILLIS) <= MILLIS_SLACK,
                "The red boxes showed for " + shownMillis + " ms");
        require(
                ItemStack.matches(input.stack(0), base),
                "The click that failed took the item: " + input.stack(0));
        site.server(level ->
                require(level.getBlockState(WALLED).isAir(), "A machine stands in the wall"));
    }

    /**
     * Returns the block and the line colour of each box that the client drew in its last tick.
     * Client thread only.
     */
    private static Map<BlockPos, Integer> boxes(Minecraft client) {
        Map<BlockPos, Integer> boxes = new HashMap<>();
        for (var gizmo : client.getPerTickGizmos()) {
            if (!(gizmo.gizmo() instanceof CuboidGizmo box)) {
                continue;
            }
            int colour = box.style().stroke();
            if (colour != FREE_COLOUR && colour != BLOCKED_COLOUR) {
                continue;
            }
            BlockPos pos = BlockPos.containing(box.aabb().getCenter());
            Integer other = boxes.put(pos, colour);
            require(other == null || other == colour, "A red and a green box at " + pos);
            require(
                    gizmo.isAlwaysOnTop() == (colour == BLOCKED_COLOUR),
                    "Only a red box shows through its block: " + pos);
        }
        return boxes;
    }

    private static void requireLines(Path picture, int colour) {
        BufferedImage image = Pictures.read(picture);
        int found = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (!Pictures.differs(image.getRGB(x, y), colour, LINE_SLACK)) {
                    found++;
                }
            }
        }
        require(
                found >= LEAST_LINE_PIXELS,
                picture + " has " + found + " pixels of the colour " + Integer.toHexString(colour));
    }

    // The map (audit 754).

    private static void drawTheMap(Site site) {
        Set<Block> lab = buildTheLab(site);
        PlayerInput input = site.scene.input;
        ItemStack map =
                site.scene.onServer(level -> MapItem.create(level, 0, 0, (byte) 0, false, false));
        input.give(Map.of(0, map));
        input.select(0);
        input.stand(new Vec3(12.5, -60, 3), new Vec3(12.5, -60, 4));
        site.context.waitFor(client -> isDrawn(client, map, lab), STATE_TIMEOUT_TICKS);
        site.scene.processor.capture("f114_lab_map");
    }

    /** Places each machine, generator and cable of the mod once and returns the blocks. */
    private static Set<Block> buildTheLab(Site site) {
        var scene = site.scene.processor.scene;
        site.scene.input.gameMode(GameType.CREATIVE);
        site.scene.processor.place(new BlockPos(2, -60, 6));
        BlockPos printer = new BlockPos(6, -60, 6);
        BlockPos incubator = new BlockPos(10, -60, 6);
        site.server(level -> {
            EggPrinterFixtures.place(level, printer);
            IncubatorFixtures.place(level, incubator);
            // A Creative Generator comes with it, on its east side.
            MachineChainClientGameTest.placeSequencer(level, new BlockPos(16, -60, 6));
        });
        Fixture.waitForMachine(site.context, printer, EggPrinterFixtures.block());
        Fixture.waitForMachine(site.context, incubator, IncubatorFixtures.block());
        site.place(new BlockPos(8, -60, 11), Direction.EAST);
        scene.place(new BlockPos(20, -60, 6), BlockInit.BASIC_GENERATOR.get());
        scene.line(new BlockPos(16, -60, 11), 4);
        scene.place(new BlockPos(20, -60, 11), BlockInit.GOLD_POWER_CONDUIT.get());
        return Set.of(
                BlockInit.PROCESSOR_MACHINE.block().get(),
                BlockInit.PROCESSOR_MACHINE.partBlock().get(),
                BlockInit.EGG_PRINTER.block().get(),
                BlockInit.EGG_PRINTER.partBlock().get(),
                BlockInit.INCUBATOR.block().get(),
                BlockInit.INCUBATOR.partBlock().get(),
                BlockInit.SEQUENCER.block().get(),
                BlockInit.SEQUENCER.partBlock().get(),
                BlockInit.CREATIVE_GENERATOR.get(),
                BlockInit.BASIC_GENERATOR.get(),
                BlockInit.ADVANCED_GENERATOR.get(),
                BlockInit.POWER_CONDUIT.get(),
                BlockInit.GOLD_POWER_CONDUIT.get());
    }

    /** Returns true when the map shows metal at each block of the lab and stone at the floor. */
    private static boolean isDrawn(Minecraft client, ItemStack map, Set<Block> lab) {
        var id = map.get(DataComponents.MAP_ID);
        var data = id == null ? null : client.level.getMapData(id);
        if (data == null) {
            return false;
        }
        Set<Block> found = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(LAB_FIRST, LAB_LAST)) {
            var state = client.level.getBlockState(pos);
            int column = pos.getX() - data.centerX + MAP_SIDE / 2;
            int row = pos.getZ() - data.centerZ + MAP_SIDE / 2;
            int colour = (data.colors[column + row * MAP_SIDE] & 0xFF) >> MAP_COLOUR_SHIFT;
            if (colour != (state.isAir() ? MapColor.STONE : MapColor.METAL).id) {
                return false;
            }
            found.add(state.getBlock());
        }
        found.remove(Blocks.AIR);
        require(found.equals(lab), "The lab of the map has " + found + ", not " + lab);
        return true;
    }
}
