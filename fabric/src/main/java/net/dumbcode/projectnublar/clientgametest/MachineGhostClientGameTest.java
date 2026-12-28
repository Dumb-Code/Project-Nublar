package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.ghost.MachineGhost;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The see-through copy of the part that a click would place (F1.15 M3). A player builds each of the
 * five builds part by part. Before each click, the ghost of the part in the hand shows.
 *
 * <ul>
 *   <li>{@code f115_ghost_<build>_0} to {@code _4}: the ghost of each part, blue on the four lab
 *       machines and green on the advanced generator, on the solid parts that stand. The first one
 *       of each build stands on free ground. It looks as "strong" on the approved page {@code
 *       ghosts-and-arms}: a clear colour, half see-through, with the edges of the model in it.
 *       {@code f115_ghost_incubator_2} has the dome of the lid, and {@code
 *       f115_ghost_egg_printer_3} the lid over the body.
 *   <li>{@code f115_ghost_<build>_0_placed} to {@code _4_placed}: the same view after the click.
 *       The solid part stands exactly where the ghost was.
 *   <li>{@code f115_ghost_blocked}: a stone stands in the place of the Incubator's arm. The ghost
 *       of the Base is red, and nothing else is.
 * </ul>
 */
public final class MachineGhostClientGameTest implements FabricClientGameTest {
    private static final BlockPos PLACE = new BlockPos(8, -60, -14);

    /** From the clicked cell to the player, who looks south along the longer side of the way. */
    private static final Vec3 AWAY = new Vec3(2.0, 0, -3.6);

    /** A point low on the first piece of every build. */
    private static final double AIM_HEIGHT = 0.1;

    private static final int LEAST_GHOST_PIXELS = 500;

    /** The least share of a placed part's pixels that its ghost showed before. */
    private static final double LEAST_COVERED = 0.85;

    /** The least share of the ghost's pixels that have its colour. */
    private static final double LEAST_COLOURED = 0.9;

    private static final int SETTLE_TICKS = 3;

    private enum Hue {
        BLUE,
        GREEN,
        RED;

        boolean isOf(int pixel) {
            int red = ARGB.red(pixel);
            int green = ARGB.green(pixel);
            int blue = ARGB.blue(pixel);
            return switch (this) {
                case BLUE -> blue > red && blue >= green;
                case GREEN -> green > red && green > blue;
                case RED -> red > green && red > blue;
            };
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            site.scene.input.command("fill -20 -61 -30 36 -61 16 minecraft:stone");
            site.scene.input.gameMode(GameType.CREATIVE);
            try (Restore _ = site.scene.processor.hideReadouts();
                    Restore _ = ProcessorScene.window(context, Site.WINDOW)) {
                for (MachineRegistration<?> machine :
                        List.of(
                                BlockInit.PROCESSOR_MACHINE,
                                BlockInit.SEQUENCER,
                                BlockInit.EGG_PRINTER,
                                BlockInit.INCUBATOR)) {
                    List<Item> parts = new ArrayList<>();
                    machine.partItems().forEach(part -> parts.add(part.get()));
                    Block block = machine.block().get();
                    build(site, machine.definition().name(), parts, block, Hue.BLUE);
                }
                List<Item> parts = new ArrayList<>();
                ItemInit.ADVANCED_GENERATOR_PARTS.forEach(part -> parts.add(part.get()));
                Block generator = BlockInit.ADVANCED_GENERATOR.get();
                build(site, "advanced_generator", parts, generator, Hue.GREEN);
                aStoneInTheWay(site);
            }
        }
    }

    /** Builds one build with real clicks, and looks at the ghost of each part before its click. */
    private static void build(Site site, String name, List<Item> parts, Block block, Hue hue) {
        // A machine faces the player, and the front of a generator points away from him.
        Direction facing = hue == Hue.GREEN ? Direction.SOUTH : Direction.NORTH;
        hold(site, null);
        aimAtTheGround(site);
        Path before = site.still("f115_ghost_" + name + "_ground");
        for (int part = 0; part < parts.size(); part++) {
            String picture = "f115_ghost_" + name + "_" + part;
            hold(site, parts.get(part));
            requireShown(site, picture, new MachineGhost.Shown(PLACE, facing, part, false));
            Path ghost = site.still(picture);
            requireHue(before, ghost, hue);

            site.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            site.scene.input.sync();
            hold(site, null);
            requireShown(site, picture + "_placed", null);
            site.context.runOnClient(client ->
                    require(
                            client.level.getBlockState(PLACE).is(block),
                            "No " + name + " at " + PLACE));
            Path placed = site.still(picture + "_placed");
            requireCovered(before, ghost, placed);
            if (part == 0) {
                aimAtTheBuild(site);
                before = site.still(picture + "_near");
            } else {
                before = placed;
            }
        }
        site.server(level -> level.removeBlock(PLACE, false));
        site.context.waitFor(client -> client.level.getBlockState(PLACE).isAir());
    }

    private static void aStoneInTheWay(Site site) {
        var incubator = BlockInit.INCUBATOR.definition();
        int besideTheMaster = incubator.rows();
        BlockPos stone =
                PLACE.offset(
                        new MachineShapes(incubator)
                                .turnedCellOffset(Direction.NORTH, besideTheMaster));
        site.scene.processor.scene.place(stone, Blocks.STONE);
        hold(site, null);
        aimAtTheGround(site);
        Path before = site.still("f115_ghost_blocked_ground");
        hold(site, BlockInit.INCUBATOR.partItems().getFirst().get());
        String picture = "f115_ghost_blocked";
        requireShown(site, picture, new MachineGhost.Shown(PLACE, Direction.NORTH, 0, true));
        requireHue(before, site.still(picture), Hue.RED);
    }

    private static void hold(Site site, @Nullable Item item) {
        ItemStack stack = item == null ? ItemStack.EMPTY : new ItemStack(item);
        site.scene.input.give(Map.of(0, stack));
        site.scene.input.select(0);
        site.context.waitTicks(SETTLE_TICKS);
    }

    private static Vec3 feet() {
        return Vec3.atBottomCenterOf(PLACE).add(AWAY);
    }

    private static void aimAtTheGround(Site site) {
        site.scene.input.aim(feet(), PLACE.below(), Direction.UP);
    }

    private static void aimAtTheBuild(Site site) {
        Vec3 target = Vec3.atBottomCenterOf(PLACE).add(0, AIM_HEIGHT, 0);
        site.scene.input.aim(feet(), target, hit -> hit.getBlockPos().getY() == PLACE.getY());
        site.context.waitTicks(SETTLE_TICKS);
    }

    private static void requireShown(
            Site site, String picture, MachineGhost.@Nullable Shown expected) {
        site.context.runOnClient(client -> {
            MachineGhost.Shown shown = MachineGhost.shown();
            require(
                    expected == null ? shown == null : expected.equals(shown),
                    picture + " shows " + shown + ", not " + expected);
        });
    }

    /** Requires that the ghost changed enough of the picture, and to its own colour. */
    private static void requireHue(Path before, Path ghost, Hue hue) {
        var changed = Pictures.changedPixels(Pictures.read(before), Pictures.read(ghost));
        long coloured = changed.stream().filter(pixel -> hue.isOf(pixel.rgb())).count();
        require(
                changed.size() >= LEAST_GHOST_PIXELS,
                ghost + " shows only " + changed.size() + " pixels of a ghost");
        require(
                coloured >= LEAST_COLOURED * changed.size(),
                ghost + ": " + coloured + " of " + changed.size() + " pixels are " + hue);
    }

    /** Requires that the part stands where its ghost was. */
    private static void requireCovered(Path before, Path ghost, Path placed) {
        var clean = Pictures.read(before);
        var seeThrough = Pictures.read(ghost);
        int part = 0;
        int covered = 0;
        for (var pixel : Pictures.changedPixels(clean, Pictures.read(placed))) {
            int was = clean.getRGB(pixel.x(), pixel.y());
            part++;
            if (Pictures.differs(was, seeThrough.getRGB(pixel.x(), pixel.y()), Pictures.CHANGE)) {
                covered++;
            }
        }
        require(
                covered >= LEAST_COVERED * part,
                ghost + " covers " + covered + " of the " + part + " pixels in " + placed);
    }
}
