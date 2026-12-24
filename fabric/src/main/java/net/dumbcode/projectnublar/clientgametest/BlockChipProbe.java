package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.ElectricFenceBlock;
import net.dumbcode.projectnublar.block.api.fence.BlockConnectableBase;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Places a block as a player does, hits it, lands on it and breaks it, and reads which sprite the
 * chips show that fly off. GameTest thread only, except where a method names another thread.
 *
 * <p>Vanilla gives every chip the particle sprite of the model of its block state ({@code
 * TerrainParticle}), and a state with no model has the missing texture. So the probe also asks for
 * that sprite of every state of a block, which covers the states that no player meets here.
 */
final class BlockChipProbe {
    private static final BlockPos PLACE = ProcessorScene.MASTER;
    private static final int REACH = 6;
    private static final int HEIGHT = 7;
    private static final int POST_DISTANCE = 2;
    private static final int SPOOLS = 8;
    private static final double STAND_OFF_BLOCKS = 2.5;
    private static final double MAX_EYE_DISTANCE = 4.3;
    private static final double LOOK_PAST_BLOCKS = 0.2;

    /** Above the three blocks of a safe fall, so the server sends the chips of a landing. */
    private static final double FALL_BLOCKS = 5.5;

    private static final int PLACE_TIMEOUT_TICKS = 20;
    private static final int HIT_TICKS = 12;
    private static final int LAND_TICKS = 45;
    private static final int BREAK_TICKS = 20;
    private static final int MAX_LANDINGS = 3;

    /** Fewer magenta pixels than this in a picture are no finding. */
    private static final int MIN_MAGENTA_PIXELS = 40;

    private static final int TILE_FACTOR = 2;
    private static final int TILES_PER_ROW = 6;

    private final IncubatorPlay play;
    private final SceneParts parts;
    private final TextureFindings findings;
    private final List<BufferedImage> tiles = new ArrayList<>();
    private final List<String> tileNames = new ArrayList<>();
    private @Nullable Path lastPicture;

    BlockChipProbe(IncubatorPlay play, SceneParts parts, TextureFindings findings) {
        this.play = play;
        this.parts = parts;
        this.findings = findings;
    }

    /** Checks one block. Each step is a part of the scene of its own. */
    void check(Block block) {
        String name = id(block).getPath();
        parts.run(name + " states", () -> checkStates(block));
        parts.run(
                name + " hit",
                () -> {
                    require(ready(block, GameType.SURVIVAL), "The item did not place it");
                    hit(block);
                });
        parts.run(
                name + " land",
                () -> {
                    require(ready(block, GameType.SURVIVAL), "The item did not place it");
                    land(block);
                });
        parts.run(
                name + " break",
                () -> {
                    require(ready(block, GameType.CREATIVE), "The item did not place it");
                    breakByHand(block);
                });
    }

    /** Saves the picture of all break bursts, and a text with the block of each tile. */
    void saveSheet() {
        require(lastPicture != null && !tiles.isEmpty(), "No break burst was photographed");
        int width = tiles.getFirst().getWidth();
        int height = tiles.getFirst().getHeight();
        int rows = (tiles.size() + TILES_PER_ROW - 1) / TILES_PER_ROW;
        var sheet =
                new BufferedImage(width * TILES_PER_ROW, height * rows, BufferedImage.TYPE_INT_RGB);
        for (int index = 0; index < tiles.size(); index++) {
            int[] pixels = tiles.get(index).getRGB(0, 0, width, height, null, 0, width);
            int left = index % TILES_PER_ROW * width;
            int top = index / TILES_PER_ROW * height;
            sheet.setRGB(left, top, width, height, pixels, 0, width);
        }
        PictureSheet.beside(lastPicture, "x13_breaks", sheet);
        PictureSheet.notes(lastPicture, "x13_breaks", tileNames);
        Constants.LOG.info("[X13] x13_breaks, {} in a row: {}", TILES_PER_ROW, tileNames);
    }

    private static Identifier id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    // ---- every state, by the lookups of vanilla ----

    private void checkStates(Block block) {
        List<BlockState> states = block.getStateDefinition().getPossibleStates();
        require(!states.isEmpty(), id(block) + " has no state");
        List<BlockState> chips =
                play.context.computeOnClient(client ->
                        states.stream().filter(state -> hasMissingChip(client, state)).toList());
        List<BlockState> faces =
                play.context.computeOnClient(client ->
                        states.stream().filter(state -> hasMissingFace(client, state)).toList());
        reportStates(block, "particle texture", chips, states.size());
        reportStates(block, "model face", faces, states.size());
    }

    private void reportStates(Block block, String what, List<BlockState> missing, int all) {
        if (!missing.isEmpty()) {
            findings.add(
                    id(block),
                    what
                            + " missing in "
                            + missing.size()
                            + " of "
                            + all
                            + " states, first "
                            + missing.getFirst());
        }
    }

    private static boolean hasMissingChip(Minecraft client, BlockState state) {
        var models = client.getModelManager().getBlockStateModelSet();
        return TextureFindings.isMissing(
                models.getParticleMaterial(state).sprite().contents().name());
    }

    /** Returns whether the world draws a face of the state with the missing texture. */
    private static boolean hasMissingFace(Minecraft client, BlockState state) {
        if (state.getRenderShape() != RenderShape.MODEL) {
            return false;
        }
        List<BlockStateModelPart> modelParts = new ArrayList<>();
        client.getModelManager()
                .getBlockStateModelSet()
                .get(state)
                .collectParts(RandomSource.create(0L), modelParts);
        for (BlockStateModelPart part : modelParts) {
            if (hasMissing(part, null)) {
                return true;
            }
            for (Direction side : Direction.values()) {
                if (hasMissing(part, side)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasMissing(BlockStateModelPart part, @Nullable Direction side) {
        return ItemQuads.sprites(part.getQuads(side)).stream().anyMatch(TextureFindings::isMissing);
    }

    // ---- placing ----

    /**
     * Places the block if it does not stand there already, empties the player's hand and switches
     * the mode. Returns whether the block stands.
     */
    private boolean ready(Block block, GameType mode) {
        if (!stands(block)) {
            place(block);
        }
        play.input.give(Map.of());
        play.input.gameMode(mode);
        return stands(block);
    }

    private boolean stands(Block block) {
        return !play.context.computeOnClient(client -> cells(client, block)).isEmpty();
    }

    /** Clears the place and puts the block there with a real use of its item. */
    private void place(Block block) {
        clear();
        play.input.gameMode(GameType.CREATIVE);
        if (block instanceof ElectricFenceBlock) {
            stringWires();
        } else {
            useItem(placer(block), PLACE);
        }
        play.context.waitFor(client -> !cells(client, block).isEmpty(), PLACE_TIMEOUT_TICKS);
        play.input.sync();
    }

    /** Returns the item that places a block. */
    private static Item placer(Block block) {
        if (block instanceof MachineBlock machine) {
            return machine.registration().assembledItem().get();
        }
        if (block instanceof MachinePartBlock) {
            for (Block other : BuiltInRegistries.BLOCK) {
                if (other instanceof MachineBlock machine
                        && machine.registration().partBlock().get() == block) {
                    return machine.registration().assembledItem().get();
                }
            }
        }
        Item item = block.asItem();
        require(item != Items.AIR, "No item places " + id(block));
        return item;
    }

    private void useItem(Item item, BlockPos at) {
        play.input.give(Map.of(0, new ItemStack(item)));
        play.input.select(0);
        play.input.useOn(IncubatorPlay.standBefore(at), at.below(), Direction.UP);
    }

    /** Puts wires between two low posts with the spool, the only way a player gets this block. */
    private void stringWires() {
        List<BlockPos> posts = List.of(PLACE.west(POST_DISTANCE), PLACE.east(POST_DISTANCE));
        Block post = BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
        for (BlockPos at : posts) {
            useItem(post.asItem(), at);
            play.context.waitFor(
                    client -> client.level.getBlockState(at).is(post), PLACE_TIMEOUT_TICKS);
        }
        play.input.give(Map.of(0, new ItemStack(ItemInit.WIRE_SPOOL.get(), SPOOLS)));
        for (BlockPos at : posts) {
            Stance stance = stance(List.of(at));
            play.input.useAt(
                    stance.feet(), stance.target(), hit -> hit.getBlockPos().equals(stance.cell()));
        }
    }

    /** Takes every block, item and chip of the block before away. */
    private void clear() {
        BlockPos from = PLACE.offset(-REACH, 0, -REACH);
        BlockPos to = PLACE.offset(REACH, HEIGHT, REACH);
        play.input.command(
                "fill %d %d %d %d %d %d minecraft:air"
                        .formatted(
                                from.getX(),
                                from.getY(),
                                from.getZ(),
                                to.getX(),
                                to.getY(),
                                to.getZ()));
        play.input.sync();
        play.context.waitFor(client -> {
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                if (!client.level.getBlockState(pos).isAir()) {
                    return false;
                }
            }
            return true;
        });
        play.clearGround();
        play.context.runOnClient(client -> client.particleEngine.clearParticles());
    }

    /** Returns the client's cells with the block, the nearest to the place first. */
    private static List<BlockPos> cells(Minecraft client, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        PLACE.offset(-REACH, 0, -REACH), PLACE.offset(REACH, HEIGHT, REACH))) {
            if (client.level.getBlockState(pos).is(block)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(PLACE)));
        return found;
    }

    // ---- the player's place ----

    private Stance stance(Block block) {
        List<BlockPos> cells = play.context.computeOnClient(client -> cells(client, block));
        return stance(cells);
    }

    /** Returns a place on the floor from which the crosshair meets one of the cells. */
    private Stance stance(List<BlockPos> cells) {
        return play.context.computeOnClient(client -> {
            for (BlockPos cell : cells) {
                for (AABB box : outline(client.level, cell).toAabbs()) {
                    Vec3 target = box.move(cell).getCenter();
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        Vec3 feet =
                                new Vec3(target.x, PLACE.getY(), target.z)
                                        .relative(side, STAND_OFF_BLOCKS);
                        if (sees(client, feet, target, cell)) {
                            return new Stance(cell, feet, target);
                        }
                    }
                }
            }
            throw new IllegalStateException("No place on the floor to reach any of " + cells);
        });
    }

    /** Returns the outline of a cell. A post gives its true one only to a ray, so ask the post. */
    private static VoxelShape outline(ClientLevel level, BlockPos cell) {
        return level.getBlockEntity(cell) instanceof BlockEntityElectricFencePole post
                ? post.getCachedShape()
                : level.getBlockState(cell).getShape(level, cell);
    }

    private static boolean sees(Minecraft client, Vec3 feet, Vec3 target, BlockPos cell) {
        Vec3 eye = feet.add(0, client.player.getEyeHeight(Pose.STANDING), 0);
        AABB body = client.player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        if (eye.distanceTo(target) > MAX_EYE_DISTANCE
                || !client.level.noCollision(client.player, body)) {
            return false;
        }
        // The crosshair looks on past the target, which matters for a thin wire.
        Vec3 end = target.add(target.subtract(eye).normalize().scale(LOOK_PAST_BLOCKS));
        BlockHitResult hit =
                client.level.clip(
                        new ClipContext(
                                eye,
                                end,
                                ClipContext.Block.OUTLINE,
                                ClipContext.Fluid.NONE,
                                client.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(cell);
    }

    private void aim(Stance stance) {
        play.input.aim(
                stance.feet(), stance.target(), hit -> hit.getBlockPos().equals(stance.cell()));
    }

    // ---- hit, land, break ----

    /** Holds the attack button on the block until the first chip, where vanilla gives one. */
    private void hit(Block block) {
        Stance stance = stance(block);
        String reason = play.context.computeOnClient(client -> noHitChips(client, stance.cell()));
        if (reason != null) {
            Constants.LOG.info("[X13] {} hit: no hit particles, {}", id(block), reason);
            return;
        }
        aim(stance);
        var keys = play.context.getInput();
        Optional<Burst> burst;
        try {
            burst =
                    watch(
                            "x13_hit_" + id(block).getPath(),
                            HIT_TICKS,
                            () -> keys.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT));
        } finally {
            keys.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        play.input.sync();
        report(
                block,
                "hit",
                burst.orElseThrow(() -> new IllegalStateException("No chip while it is hit")));
    }

    /** Returns why vanilla gives a hit on this block no chip, or null when it gives one. */
    private static @Nullable String noHitChips(Minecraft client, BlockPos cell) {
        BlockState state = client.level.getBlockState(cell);
        if (state.getDestroyProgress(client.player, client.level, cell) >= 1F) {
            return "one hit breaks it";
        }
        if (state.getRenderShape() == RenderShape.INVISIBLE) {
            return "its render shape is INVISIBLE";
        }
        return state.shouldSpawnTerrainParticles() ? null : "its state spawns no particles";
    }

    /** Lets the player fall on the block. Tries another cell when the player slips off. */
    private void land(Block block) {
        List<Vec3> tops = play.context.computeOnClient(client -> tops(client, block));
        if (tops.isEmpty()) {
            Constants.LOG.info("[X13] {} land: no cell of it has a free top", id(block));
            return;
        }
        for (Vec3 top : tops) {
            Optional<Burst> burst =
                    watch(
                            "x13_land_" + id(block).getPath(),
                            LAND_TICKS,
                            () -> play.input.stand(top.add(0, FALL_BLOCKS, 0), top));
            boolean landed =
                    play.context.computeOnClient(client ->
                            client.level.getBlockState(client.player.getOnPos()).is(block));
            if (burst.isPresent() && landed) {
                report(block, "land", burst.get());
                return;
            }
            burst.ifPresent(other -> delete(other.file()));
        }
        // A wire is thin and a player can fall past it; every other block must hold a player.
        require(
                block instanceof ElectricFenceBlock,
                "No landing on any of " + tops.size() + " tops gave a chip");
        Constants.LOG.info("[X13] {} land: a player does not land on it", id(block));
    }

    /** Returns the middles of the highest collision boxes with room for a player above them. */
    private static List<Vec3> tops(Minecraft client, Block block) {
        ClientLevel level = client.level;
        List<Vec3> found = new ArrayList<>();
        for (BlockPos cell : cells(client, block)) {
            VoxelShape shape = level.getBlockState(cell).getCollisionShape(level, cell);
            Optional<AABB> highest =
                    shape.toAabbs().stream().max(Comparator.comparingDouble(box -> box.maxY));
            if (highest.isEmpty()) {
                continue;
            }
            AABB box = highest.get().move(cell);
            Vec3 top = new Vec3(box.getCenter().x, box.maxY, box.getCenter().z);
            AABB body = client.player.getDimensions(Pose.STANDING).makeBoundingBox(top);
            if (level.noCollision(client.player, body.expandTowards(0, FALL_BLOCKS, 0))) {
                found.add(top);
            }
        }
        return found.stream().limit(MAX_LANDINGS).toList();
    }

    private void breakByHand(Block block) {
        String picture = "x13_break_" + id(block).getPath();
        aim(stance(block));
        Optional<Burst> burst =
                watch(
                        picture,
                        BREAK_TICKS,
                        () -> play.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT));
        if (burst.isEmpty()) {
            // The fence's own break skips the vanilla body with the chips.
            require(block instanceof BlockConnectableBase, "The break gave no chip");
            Constants.LOG.info("[X13] {} break: no chip for a player's break", id(block));
            burst = breakByLevel(block, picture);
        }
        Burst seen = burst.orElseThrow(() -> new IllegalStateException("No break gave a chip"));
        tiles.add(tile(seen.image()));
        tileNames.add(id(block).getPath());
        report(block, "break", seen);
    }

    /** Breaks a new block as the level itself does, for example when its support goes. */
    private Optional<Burst> breakByLevel(Block block, String picture) {
        place(block);
        Stance stance = stance(block);
        play.input.stand(stance.feet(), stance.target());
        BlockPos cell = stance.cell();
        return watch(
                picture,
                BREAK_TICKS,
                () ->
                        play.input.command(
                                "setblock %d %d %d minecraft:air destroy"
                                        .formatted(cell.getX(), cell.getY(), cell.getZ())));
    }

    // ---- chips ----

    /** Starts something and takes a picture in the first tick that shows a new chip. */
    private Optional<Burst> watch(String picture, int timeoutTicks, Runnable start) {
        play.pictures.hideHud(true);
        try {
            Set<Particle> before =
                    play.context.computeOnClient(MachineBreakClientGameTest::chipSet);
            start.run();
            for (int tick = 0; tick < timeoutTicks; tick++) {
                Map<Identifier, Integer> sprites =
                        play.context.computeOnClient(client -> newSprites(client, before));
                if (!sprites.isEmpty()) {
                    Path file = play.scene.capture(picture);
                    lastPicture = file;
                    return Optional.of(new Burst(sprites, file, Pictures.read(file)));
                }
                play.context.waitTick();
            }
            return Optional.empty();
        } finally {
            play.pictures.hideHud(false);
        }
    }

    private static Map<Identifier, Integer> newSprites(Minecraft client, Set<Particle> before) {
        Map<Identifier, Integer> sprites = new HashMap<>();
        for (Particle chip : MachineBreakClientGameTest.chips(client)) {
            if (!before.contains(chip)) {
                sprites.merge(MachineBreakClientGameTest.sprite(chip), 1, Integer::sum);
            }
        }
        return Map.copyOf(sprites);
    }

    /** Logs what the chips show. Keeps the picture only for a finding. */
    private void report(Block block, String step, Burst burst) {
        int magenta = magentaPixels(burst.image());
        Constants.LOG.info(
                "[X13] {} {}: chips {}, {} magenta pixels",
                id(block),
                step,
                burst.sprites(),
                magenta);
        if (burst.sprites().keySet().stream().anyMatch(TextureFindings::isMissing)) {
            findings.add(id(block), step + " particles show the missing texture");
        } else if (magenta >= MIN_MAGENTA_PIXELS) {
            findings.add(id(block), step + " picture has magenta pixels, not from the particles");
        } else {
            delete(burst.file());
        }
    }

    /** Returns the count of pixels with the missing texture's magenta in any light. */
    static int magentaPixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                if (red >= 40 && Math.abs(red - blue) <= 12 && green * 8 <= red) {
                    count++;
                }
            }
        }
        return count;
    }

    private static BufferedImage tile(BufferedImage image) {
        int width = image.getWidth() / TILE_FACTOR;
        int height = image.getHeight() / TILE_FACTOR;
        var tile = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int left = x * TILE_FACTOR;
                tile.setRGB(x, y, PictureSheet.mean(image, left, y * TILE_FACTOR, TILE_FACTOR));
            }
        }
        return tile;
    }

    private static void delete(Path picture) {
        try {
            Files.delete(picture);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot delete " + picture, exception);
        }
    }

    /**
     * A place from which the crosshair meets a cell.
     *
     * @param cell the cell
     * @param feet where the player stands
     * @param target the point that the player looks at
     */
    private record Stance(BlockPos cell, Vec3 feet, Vec3 target) {}

    /**
     * The new chips of one tick.
     *
     * @param sprites the count of chips with each sprite
     * @param file the picture of that tick
     * @param image the pixels of the picture
     */
    private record Burst(Map<Identifier, Integer> sprites, Path file, BufferedImage image) {}
}
