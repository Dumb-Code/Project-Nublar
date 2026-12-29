package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.ghost.MachineGhost;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineBlock;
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
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The see-through copy of the part that a click would place (F1.15 M3). A player builds each of the
 * five builds part by part. Before each click, the ghost of the part in the hand shows. A Basic
 * Generator and a finished Processor go down in one click.
 *
 * <p>The pictures show the hand and the hotbar, because F1 hides the ghost. The outline of the
 * aimed block is off. The checks do not read the bottom of the pictures.
 *
 * <ul>
 *   <li>{@code f115_ghost_<build>_0} to {@code _4}: the ghost of each part, blue on the four lab
 *       machines and green on the advanced generator, on the solid parts that stand. The first one
 *       of each build stands on free ground. It looks as "strong" on the approved page {@code
 *       ghosts-and-arms}: a clear colour, half see-through, with the edges of the model in it.
 *       {@code f115_ghost_incubator_2} has the dome of the lid, and {@code
 *       f115_ghost_egg_printer_3} the lid over the body.
 *   <li>{@code f115_ghost_<build>_0_adventure} to {@code _4_adventure}: the same view with the same
 *       part in the hand in adventure mode, where a click places nothing. There is no ghost.
 *   <li>{@code f115_ghost_<build>_0_placed} to {@code _4_placed}: the same view after the click.
 *       The solid part stands exactly where the ghost was.
 *   <li>{@code f115_ghost_basic_generator_0} and {@code f115_ghost_finished_processor_0}: the whole
 *       generator in green and the whole machine in blue, each with its {@code _adventure} and its
 *       {@code _placed} picture.
 *   <li>{@code f115_ghost_f1}: the view of {@code f115_ghost_processor_0} with F1. There is no
 *       ghost.
 *   <li>{@code f115_ghost_blocked}: a stone stands in the place of the Incubator's arm. The ghost
 *       of the Base is red, and nothing else is.
 *   <li>{@code f115_ghost_blocked_later}: an armor stand stands on the Base of a Processor. The
 *       ghost of the Body around it is red.
 *   <li>{@code f115_ghost_off_hand}: the Body is in the off hand and the main hand is empty. The
 *       ghost of the Body is blue.
 * </ul>
 */
public final class MachineGhostClientGameTest implements FabricClientGameTest {
    private static final BlockPos PLACE = new BlockPos(8, -60, -14);

    private static final Supplier<Item> BODY =
            () -> BlockInit.PROCESSOR_MACHINE.partItems().get(ProcessorMachine.BODY).get();

    /** From the clicked cell to the player, who looks south along the longer side of the way. */
    private static final Vec3 AWAY = new Vec3(2.0, 0, -3.6);

    /** A point low on the first piece of every build. */
    private static final double AIM_HEIGHT = 0.1;

    private static final int LEAST_GHOST_PIXELS = 500;

    /** The least share of a placed part's pixels that its ghost showed before. */
    private static final double LEAST_COVERED = 0.85;

    /** The least change of a pixel under a ghost, which can be close to the tone behind it. */
    private static final int LEAST_GHOST_CHANGE = 12;

    /** The least share of the ghost's pixels that have its colour. */
    private static final double LEAST_COLOURED = 0.9;

    private static final int SETTLE_TICKS = 3;

    /** The time in which a new item in the hand comes up and stands still. */
    private static final int HAND_TICKS = 20;

    /** The height of the hotbar and all that shows over it, in pixels of the window. */
    private static final int HOTBAR_HEIGHT = 140;

    /** What went wrong. The scene goes on, so that one run gives every picture. */
    private final List<String> faults = new ArrayList<>();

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
            try (Restore _ = site.scene.processor.hideReadouts();
                    Restore _ = hideOutline(site);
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
                    String name = machine.definition().name();
                    onFreeGround(site, name, () -> build(site, name, parts, block, Hue.BLUE));
                }
                List<Item> parts = new ArrayList<>();
                ItemInit.ADVANCED_GENERATOR_PARTS.forEach(part -> parts.add(part.get()));
                Block generator = BlockInit.ADVANCED_GENERATOR.get();
                String name = "advanced_generator";
                onFreeGround(site, name, () -> build(site, name, parts, generator, Hue.GREEN));
                onFreeGround(site, "basic_generator", () -> aBasicGenerator(site));
                onFreeGround(site, "finished_processor", () -> aFinishedMachine(site));
                onFreeGround(site, "f1", () -> f1HidesTheGhost(site));
                onFreeGround(site, "blocked", () -> aStoneInTheWay(site));
                onFreeGround(site, "blocked_later", () -> aStandInTheWayOfALaterPart(site));
                onFreeGround(site, "off_hand", () -> aPartInTheOffHand(site));
            }
        }
        require(faults.isEmpty(), String.join("\n", faults));
    }

    /** Runs a part of the scene in creative mode with nothing at the place. */
    private void onFreeGround(Site site, String name, Runnable steps) {
        note(
                name,
                () -> {
                    site.scene.input.gameMode(GameType.CREATIVE);
                    site.server(level -> level.removeBlock(PLACE, false));
                    site.context.waitFor(client -> client.level.getBlockState(PLACE).isAir());
                    hold(site, null, null);
                    aimAtTheGround(site);
                    steps.run();
                });
    }

    /** Runs a step. When it fails, notes that and goes on. */
    private void note(String name, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException | AssertionError failure) {
            Constants.LOG.error("Playtest fault: {}", name, failure);
            faults.add(name + ": " + failure.getMessage());
        }
    }

    /** Builds one build with real clicks, and looks at the ghost of each part before its click. */
    private void build(Site site, String name, List<Item> parts, Block block, Hue hue) {
        // The front of an Advanced Generator points away from the player. The others face him.
        boolean away = block == BlockInit.ADVANCED_GENERATOR.get();
        Direction facing = away ? Direction.SOUTH : Direction.NORTH;
        Path before = picture(site, "f115_ghost_" + name + "_ground");
        for (int part = 0; part < parts.size(); part++) {
            String picture = "f115_ghost_" + name + "_" + part;
            hold(site, parts.get(part), null);
            var expected = new MachineGhost.Shown(PLACE, facing, part, false);
            Path ghost = requireGhost(site, picture, expected, hue);

            click(site);
            hold(site, null, null);
            requireShown(site, picture + "_placed", null);
            site.context.runOnClient(client ->
                    require(
                            client.level.getBlockState(PLACE).is(block),
                            "No " + name + " at " + PLACE));
            Path placed = picture(site, picture + "_placed");
            Path clean = before;
            note(picture, () -> requireCovered(clean, ghost, placed));
            if (part == 0) {
                aimAtTheBuild(site);
                before = picture(site, picture + "_near");
            } else {
                before = placed;
            }
        }
    }

    private void aBasicGenerator(Site site) {
        Block generator = BlockInit.BASIC_GENERATOR.get();
        build(site, "basic_generator", List.of(generator.asItem()), generator, Hue.GREEN);
    }

    private void aFinishedMachine(Site site) {
        var processor = BlockInit.PROCESSOR_MACHINE;
        List<Item> whole = List.of(processor.assembledItem().get());
        build(site, "finished_processor", whole, processor.block().get(), Hue.BLUE);
    }

    /**
     * Requires this ghost for the held items, and none for them in adventure mode. Then compares
     * the pictures of the two, and returns the one with the ghost.
     */
    private Path requireGhost(Site site, String picture, MachineGhost.Shown expected, Hue hue) {
        requireShown(site, picture, expected);
        site.scene.input.gameMode(GameType.ADVENTURE);
        site.context.waitTicks(SETTLE_TICKS);
        requireShown(site, picture + "_adventure", null);
        Path clean = picture(site, picture + "_adventure");
        site.scene.input.gameMode(GameType.CREATIVE);
        site.context.waitTicks(SETTLE_TICKS);
        requireShown(site, picture, expected);
        Path ghost = picture(site, picture);
        note(picture, () -> requireHue(clean, ghost, hue));
        return ghost;
    }

    private static void f1HidesTheGhost(Site site) {
        Path clean = site.still("f115_ghost_f1_ground");
        hold(site, BlockInit.PROCESSOR_MACHINE.partItems().getFirst().get(), null);
        requireShown(
                site,
                "f115_ghost_f1",
                new MachineGhost.Shown(PLACE, Direction.NORTH, ProcessorMachine.BASE, false));
        Path hidden = site.still("f115_ghost_f1");
        int changed = Pictures.changedPixels(Pictures.read(clean), Pictures.read(hidden)).size();
        require(changed < LEAST_GHOST_PIXELS, hidden + " shows " + changed + " new pixels");
    }

    private void aStoneInTheWay(Site site) {
        var incubator = BlockInit.INCUBATOR.definition();
        int besideTheMaster = incubator.rows();
        BlockPos stone =
                PLACE.offset(
                        new MachineShapes(incubator)
                                .turnedCellOffset(Direction.NORTH, besideTheMaster));
        site.scene.processor.scene.place(stone, Blocks.STONE);
        hold(site, BlockInit.INCUBATOR.partItems().getFirst().get(), null);
        requireGhost(
                site,
                "f115_ghost_blocked",
                new MachineGhost.Shown(PLACE, Direction.NORTH, IncubatorMachine.BASE, true),
                Hue.RED);
        site.scene.processor.scene.place(stone, Blocks.AIR);
    }

    private void aStandInTheWayOfALaterPart(Site site) {
        placeAProcessorBase(site);
        Vec3 onTheBase = Vec3.atBottomCenterOf(PLACE.above());
        site.server(level -> {
            var stand = new ArmorStand(level, onTheBase.x, onTheBase.y, onTheBase.z);
            stand.setNoGravity(true);
            level.addFreshEntity(stand);
        });
        site.context.waitFor(client -> !stands(client.level).isEmpty());
        hold(site, BODY.get(), null);
        requireGhost(
                site,
                "f115_ghost_blocked_later",
                new MachineGhost.Shown(PLACE, Direction.NORTH, ProcessorMachine.BODY, true),
                Hue.RED);
        site.server(level -> stands(level).forEach(ArmorStand::discard));
        site.context.waitFor(client -> stands(client.level).isEmpty());
    }

    private static List<ArmorStand> stands(Level level) {
        return level.getEntitiesOfClass(ArmorStand.class, new AABB(PLACE.above()));
    }

    private void aPartInTheOffHand(Site site) {
        placeAProcessorBase(site);
        hold(site, null, BODY.get());
        requireGhost(
                site,
                "f115_ghost_off_hand",
                new MachineGhost.Shown(PLACE, Direction.NORTH, ProcessorMachine.BODY, false),
                Hue.BLUE);
        click(site);
        int withBody = 1 << ProcessorMachine.BASE | 1 << ProcessorMachine.BODY;
        site.context.runOnClient(client ->
                require(
                        client.level.getBlockState(PLACE).getValue(MachineBlock.PARTS) == withBody,
                        "The click did not place the Body from the off hand"));
    }

    private static void placeAProcessorBase(Site site) {
        hold(site, BlockInit.PROCESSOR_MACHINE.partItems().getFirst().get(), null);
        click(site);
        aimAtTheBuild(site);
    }

    private static void click(Site site) {
        site.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        site.scene.input.sync();
    }

    private static void hold(Site site, @Nullable Item inMainHand, @Nullable Item inOffHand) {
        site.scene.input.give(
                Map.of(0, stack(inMainHand), Inventory.SLOT_OFFHAND, stack(inOffHand)));
        site.scene.input.select(0);
        site.context.waitTicks(HAND_TICKS);
    }

    private static ItemStack stack(@Nullable Item item) {
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** The outline of the aimed block would count as a change that has not the ghost's colour. */
    private static Restore hideOutline(Site site) {
        site.context.runOnClient(client -> client.gameRenderer.setRenderBlockOutline(false));
        return () ->
                site.context.runOnClient(client -> client.gameRenderer.setRenderBlockOutline(true));
    }

    /** Saves a picture with the HUD. */
    private static Path picture(Site site, String name) {
        site.context.runOnClient(client -> client.particleEngine.clearParticles());
        return site.scene.processor.capture(name);
    }

    private static Vec3 feet() {
        return Vec3.atBottomCenterOf(PLACE).add(AWAY);
    }

    private static void aimAtTheGround(Site site) {
        site.scene.input.aim(feet(), PLACE.below(), Direction.UP);
    }

    private static void aimAtTheBuild(Site site) {
        Vec3 clicked = Vec3.atBottomCenterOf(PLACE).add(0, AIM_HEIGHT, 0);
        // The first piece of a Sequencer or an Incubator stands beside the clicked cell.
        Vec3 target =
                site.context.computeOnClient(client -> {
                    BlockState build = client.level.getBlockState(PLACE);
                    AABB piece = build.getShape(client.level, PLACE).bounds().move(PLACE);
                    return piece.contains(clicked)
                            ? clicked
                            : piece.getBottomCenter().add(0, AIM_HEIGHT, 0);
                });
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

    /** Returns the changed pixels above the hotbar. */
    private static List<Pixel> changed(BufferedImage before, BufferedImage after) {
        int hotbar = after.getHeight() - HOTBAR_HEIGHT;
        return Pictures.changedPixels(before, after).stream()
                .filter(pixel -> pixel.y() < hotbar)
                .toList();
    }

    /** Requires that the ghost changed enough of the picture, and to its own colour. */
    private static void requireHue(Path before, Path ghost, Hue hue) {
        var changed = changed(Pictures.read(before), Pictures.read(ghost));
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
        for (var pixel : changed(clean, Pictures.read(placed))) {
            int was = clean.getRGB(pixel.x(), pixel.y());
            part++;
            if (Pictures.differs(
                    was, seeThrough.getRGB(pixel.x(), pixel.y()), LEAST_GHOST_CHANGE)) {
                covered++;
            }
        }
        require(
                covered >= LEAST_COVERED * part,
                ghost + " covers " + covered + " of the " + part + " pixels in " + placed);
    }
}
