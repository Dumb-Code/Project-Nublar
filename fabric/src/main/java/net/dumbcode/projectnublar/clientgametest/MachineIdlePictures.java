package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The machines at rest with power, for the plain run and for the runs beside Sodium and Iris: an
 * Egg Printer, a Sequencer and a Basic Generator with no dye, and an Egg Printer with orange glass.
 * GameTest thread only.
 *
 * <p>The run beside Sodium compares its four pictures with those of the run with no other mod. The
 * environment variable {@value #BASELINE_VARIABLE} names the folder with the pictures of that run.
 */
final class MachineIdlePictures {
    /** The folder with the four pictures of a run with no other mod. */
    static final String BASELINE_VARIABLE = "NUBLAR_IDLE_BASELINE";

    private static final BlockPos SEQUENCER = EggPrinterScene.MASTER.east(6);
    private static final BlockPos GENERATOR = EggPrinterScene.MASTER.east(10);
    private static final MachineDye ORANGE_GLASS = new MachineDye(null, DyeColor.ORANGE);
    private static final int REST_TIMEOUT_TICKS = 200;
    private static final int CAMERA_SETTLE_TICKS = 5;

    /** The far view of the seams, where the smaller sizes of a texture show. */
    private static final double FAR_BLOCKS = 15;

    /** From the machine to the camera: high over the west side, which holds one end of the seam. */
    private static final Vec3 ROOF_WEST = new Vec3(-0.7, 1.1, -0.5);

    /** The limits of two pictures of one machine: guesses until a first run has measured them. */
    private static final double MAX_CHANGED_SHARE = 0.05;

    private static final double MAX_MEAN_DIFFERENCE = 4;

    private final EggPrinterScene scene;

    /** Puts the Sequencer and the Basic Generator beside the scene's Egg Printer. */
    MachineIdlePictures(EggPrinterScene scene) {
        this.scene = scene;
        scene.input.gameMode(GameType.CREATIVE);
        scene.world
                .getServer()
                .runOnServer(server ->
                        MachineChainClientGameTest.placeSequencer(server.overworld(), SEQUENCER));
        Fixture.waitForMachine(scene.context, SEQUENCER, BlockInit.SEQUENCER.block().get());
        scene.processor.scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
        scene.input.gameMode(GameType.SPECTATOR);
        awaitBlockModel(SEQUENCER);
        scene.settleChunks();
    }

    /**
     * Saves the four pictures {@code <prefix>_egg_printer}, {@code _sequencer}, {@code _generator}
     * and {@code _orange_glass}, and returns them in this order.
     */
    List<Path> take(String prefix) {
        List<Path> pictures = new ArrayList<>();
        this.scene.loadIdle(true, MachineDye.NONE);
        requireNoColour(EggPrinterScene.MASTER);
        this.scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.SHEET);
        pictures.add(this.scene.picture(prefix + "_egg_printer"));

        requireNoColour(SEQUENCER);
        this.scene.look(cells(SEQUENCER), EggPrinterScene.SHEET);
        pictures.add(this.scene.picture(prefix + "_sequencer"));

        requireNoColour(GENERATOR);
        this.scene.look(new AABB(GENERATOR), EggPrinterScene.SHEET);
        pictures.add(this.scene.picture(prefix + "_generator"));

        this.scene.loadIdle(true, ORANGE_GLASS);
        // First the camera: the renderer draws no printer that is out of the picture.
        this.scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.SHEET);
        this.scene.context.runOnClient(EggPrinterScene::requireRendererAtRest);
        pictures.add(this.scene.picture(prefix + "_orange_glass"));
        return List.copyOf(pictures);
    }

    /**
     * Compares the four pictures with those of the run with no other mod, when {@value
     * #BASELINE_VARIABLE} names them. A run beside Sodium must name them.
     */
    void compareWithPlainRun(List<Path> pictures) {
        String folder = System.getenv(BASELINE_VARIABLE);
        if (folder == null || folder.isBlank()) {
            require(
                    !FabricLoader.getInstance().isModLoaded("sodium"),
                    "Beside Sodium, " + BASELINE_VARIABLE + " must name the plain run's pictures");
            return;
        }
        for (Path picture : pictures) {
            // The files begin with a number that counts the pictures of the run.
            String name = picture.getFileName().toString().replaceFirst("^\\d+_", "");
            Path plain = find(Path.of(folder), name);
            BufferedImage before = Pictures.read(plain);
            BufferedImage now = Pictures.read(picture);
            PictureSheet.beside(picture, name.replace(".png", "_beside_plain"), before, now);
            compare(name, before, now, Pictures.middle(now, 1));
        }
    }

    private static Path find(Path folder, String name) {
        try (var files = Files.list(folder)) {
            return files.filter(file ->
                            file.getFileName().toString().replaceFirst("^\\d+_", "").equals(name))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No " + name + " in " + folder));
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + folder, exception);
        }
    }

    /**
     * Saves each view twice from one place, drawn by the block model and by the renderer, and both
     * beside each other as {@code <prefix>_<view>_pair}: the back and the glass of the Egg Printer
     * and the roof of the Sequencer from near and from {@value #FAR_BLOCKS} blocks.
     */
    void takePairs(String prefix) {
        this.scene.loadIdle(true, MachineDye.NONE);
        this.scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.BACK);
        pair(prefix + "_printer_back", EggPrinterScene.MASTER, EggPrinterScene.CLOSED_BOX);
        this.scene.look(EggPrinterScene.CLOSED_BOX, EggPrinterScene.ABOVE);
        pair(prefix + "_printer_glass", EggPrinterScene.MASTER, EggPrinterScene.CLOSED_BOX);
        lookFrom(EggPrinterScene.CLOSED_BOX, EggPrinterScene.ABOVE, FAR_BLOCKS);
        pair(prefix + "_printer_glass_far", EggPrinterScene.MASTER, EggPrinterScene.CLOSED_BOX);

        AABB sequencer = cells(SEQUENCER);
        this.scene.look(sequencer, ROOF_WEST);
        pair(prefix + "_sequencer_roof", SEQUENCER, sequencer);
        lookFrom(sequencer, ROOF_WEST, FAR_BLOCKS);
        pair(prefix + "_sequencer_roof_far", SEQUENCER, sequencer);
    }

    private void pair(String name, BlockPos master, AABB box) {
        requireNoColour(master);
        BufferedImage block = Pictures.read(this.scene.picture(name + "_block"));
        setRenderer(master, true);
        this.scene.context.waitFor(client -> Pictures.rendererDrawsBody(client, master));
        this.scene.settleChunks();
        Path file = this.scene.picture(name + "_renderer");
        BufferedImage renderer = Pictures.read(file);
        PictureSheet.beside(file, name + "_pair", block, renderer);
        compare(name, block, renderer, this.scene.boxOf(box));
        setRenderer(master, false);
        awaitBlockModel(master);
        this.scene.settleChunks();
    }

    /**
     * Gives the resting machine to its renderer, or back to the block model, on this client only,
     * so that nothing but the drawer changes between two pictures.
     */
    private void setRenderer(BlockPos master, boolean animated) {
        this.scene.context.runOnClient(client -> {
            var state = client.level.getBlockState(master);
            client.level.setBlock(
                    master,
                    state.setValue(MachineBlock.ANIMATED, animated),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
    }

    private void awaitBlockModel(BlockPos master) {
        this.scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(master) instanceof MachineBlockEntity machine
                                && machine.isPowered()
                                && !machine.getBlockState().getValue(MachineBlock.ANIMATED)
                                && !Pictures.rendererDrawsBody(client, master),
                REST_TIMEOUT_TICKS);
    }

    /** Requires a block model with no dye mask and no face that waits for a colour. */
    private void requireNoColour(BlockPos pos) {
        this.scene.context.runOnClient(client -> {
            require(
                    GeneratorLookClientGameTest.requireTexturedModel(client, pos).stream()
                            .noneMatch(sprite -> sprite.getPath().contains("mask")),
                    "The undyed block at " + pos + " draws a mask");
            require(!hasTintedFace(client, pos), "A face at " + pos + " waits for a colour");
        });
    }

    private static boolean hasTintedFace(Minecraft client, BlockPos pos) {
        var state = client.level.getBlockState(pos);
        List<BlockStateModelPart> parts = new ArrayList<>();
        client.getModelManager()
                .getBlockStateModelSet()
                .get(state)
                .collectParts(RandomSource.create(state.getSeed(pos)), parts);
        for (BlockStateModelPart part : parts) {
            boolean tinted =
                    part.getQuads(null).stream().anyMatch(quad -> quad.materialInfo().isTinted());
            for (Direction side : Direction.values()) {
                tinted |=
                        part.getQuads(side).stream()
                                .anyMatch(quad -> quad.materialInfo().isTinted());
            }
            if (tinted) {
                return true;
            }
        }
        return false;
    }

    /** Returns the box round the cells of a machine that faces north. */
    private AABB cells(BlockPos master) {
        return this.scene.context.computeOnClient(client -> {
            require(
                    client.level.getBlockEntity(master) instanceof MachineBlockEntity,
                    "No machine at " + master);
            var definition =
                    ((MachineBlockEntity) client.level.getBlockEntity(master)).definition();
            AABB box = new AABB(master);
            for (int cell = 1; cell < definition.cellCount(); cell++) {
                var offset = definition.cellOffset(cell);
                BlockPos place = master.offset(-offset.getX(), offset.getY(), offset.getZ());
                box = box.minmax(new AABB(place));
            }
            return box;
        });
    }

    private void lookFrom(AABB box, Vec3 direction, double blocks) {
        double eyeHeight =
                this.scene.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        Vec3 eye = box.getCenter().add(direction.normalize().scale(blocks));
        this.scene.input.stand(eye.subtract(0, eyeHeight, 0), box.getCenter());
        this.scene.world.getConnection().waitForChunksRender();
        this.scene.context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    private static void compare(
            String what, BufferedImage first, BufferedImage second, Pictures.PixelBox box) {
        require(
                first.getWidth() == second.getWidth() && first.getHeight() == second.getHeight(),
                "The two pictures of " + what + " have different sizes");
        Difference difference = Difference.of(first, second, box);
        EggPrinterScene.checkGuessedLimit(
                "Machines at rest",
                difference.changedShare() <= MAX_CHANGED_SHARE
                        && difference.mean() <= MAX_MEAN_DIFFERENCE,
                String.format(
                        Locale.ROOT,
                        "%s: %s, limits %.0f %% and %.0f",
                        what,
                        difference,
                        MAX_CHANGED_SHARE * 100,
                        MAX_MEAN_DIFFERENCE));
    }
}
