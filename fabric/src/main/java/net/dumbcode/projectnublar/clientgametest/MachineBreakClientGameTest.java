package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P7 (Task 15). A player breaks a machine with the left mouse button, the crosshair on one of
 * its blocks. First a creative player breaks a cell of a finished Fossil Processor, then a block of
 * an Egg Printer built from its parts; a creative break is instant, so no mining chips mix in. Then
 * a survival player, who breaks a block with one press too, does the same to a second Processor and
 * a second Egg Printer. In both modes the player also breaks a four-cell Incubator at the pedestal.
 *
 * <p>Code checks: every block of each broken machine is air on the server and on the client. The
 * test watches the client's block chips ({@link TerrainParticle}): it notes the chips that exist
 * before the break, then for at most {@value #BURST_TIMEOUT_TICKS} ticks it waits for the burst,
 * which comes in a server packet. Over {@value #WATCH_TICKS} ticks every new chip that it sees is
 * counted once: at least {@value #MIN_CHIPS} and at most {@value #MAX_CHIPS} new chips, so a cloud
 * over the whole machine or a second burst fails. In the first tick that shows the burst, the
 * middle of the new chips lies within half a block of the broken block's centre, and every new chip
 * shows the plain sprite {@code minecraft:block/iron_block} (guess G6), not a piece of a machine's
 * texture sheet. In survival the machine's drops lie at the machine once: each part item of the
 * Processor exactly once, all four Egg Printer parts once and all five Incubator parts once.
 *
 * <p>Pictures, taken in the tick that the burst is first seen, the camera three blocks from the
 * machine (G7 is the spread and speed of the burst: judge the look, not the numbers):
 *
 * <ul>
 *   <li>{@code f14c_p07_processor_burst.png}: the place where the Processor stood, with one burst
 *       of small grey chips about the size of one block at the broken cell, and no chips over the
 *       rest of the machine's place. No chip shows the machine's colours or markings.
 *   <li>{@code f14c_p07_egg_printer_burst.png}: the same for the Egg Printer: one block-sized burst
 *       of grey chips at the broken block.
 *   <li>{@code f18_incubator_burst.png}: one burst at the pedestal, none at the arm or lid.
 * </ul>
 */
public final class MachineBreakClientGameTest implements FabricClientGameTest {
    private static final int MIN_CHIPS = 32;
    private static final int MAX_CHIPS = 64;
    private static final int BURST_TIMEOUT_TICKS = 20;
    private static final int WATCH_TICKS = 20;
    private static final double MAX_CENTRE_OFFSET_BLOCKS = 0.5;
    private static final Identifier PLAIN_CHIP =
            Identifier.withDefaultNamespace("block/iron_block");
    private static final BlockPos CREATIVE_PROCESSOR = ProcessorScene.MASTER;
    private static final BlockPos SURVIVAL_PROCESSOR = ProcessorScene.MASTER.east(10);
    private static final BlockPos CREATIVE_PRINTER = new BlockPos(4, -60, -10);
    private static final BlockPos SURVIVAL_PRINTER = new BlockPos(14, -60, -10);
    private static final BlockPos CREATIVE_INCUBATOR = new BlockPos(-4, -60, 0);
    private static final BlockPos SURVIVAL_INCUBATOR = new BlockPos(22, -60, 0);
    private static final double STAND_OFF_BLOCKS = 3.0;
    private static final int DROP_SETTLE_TICKS = 10;

    /** The largest value of the attribute. A machine needs 105 to break in one tick. */
    private static final double INSTANT_BREAK_SPEED = 1024;

    private static final Field ENGINE_GROUPS = field(ParticleEngine.class, "particles");
    private static final Field GROUP_PARTICLES = field(ParticleGroup.class, "particles");
    private static final Field SPRITE = field(SingleQuadParticle.class, "sprite");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            scene.command("fill -6 -61 -16 24 -61 8 minecraft:smooth_stone");
            scene.command("time set noon");
            scene.place(CREATIVE_PROCESSOR);
            scene.place(SURVIVAL_PROCESSOR);
            input.gameMode(GameType.CREATIVE);
            placePrinter(input, CREATIVE_PRINTER);

            breakProcessor(input, CREATIVE_PROCESSOR, "f14c_p07_processor_burst");
            breakPrinter(input, CREATIVE_PRINTER, "f14c_p07_egg_printer_burst");
            requireNoDrops(input, CREATIVE_PROCESSOR);
            requireNoDrops(input, CREATIVE_PRINTER);
            breakIncubator(input, CREATIVE_INCUBATOR, "f18_incubator_burst");
            requireNoDrops(input, CREATIVE_INCUBATOR);

            input.gameMode(GameType.SURVIVAL);
            breakAtOnce(input);
            placePrinter(input, SURVIVAL_PRINTER);
            input.give(Map.of());
            breakProcessor(input, SURVIVAL_PROCESSOR, null);
            requireDrops(input, SURVIVAL_PROCESSOR, machineParts(BlockInit.PROCESSOR_MACHINE));
            breakPrinter(input, SURVIVAL_PRINTER, null);
            requireDrops(input, SURVIVAL_PRINTER, machineParts(BlockInit.EGG_PRINTER));
            breakIncubator(input, SURVIVAL_INCUBATOR, null);
            requireDrops(input, SURVIVAL_INCUBATOR, machineParts(BlockInit.INCUBATOR));
        }
    }

    /**
     * Lets the survival player break any block with one press, as before F1.14. Chips of the mining
     * would mix with the burst that this test counts. The mining itself is in {@link
     * LabBlocksClientGameTest}.
     */
    private static void breakAtOnce(PlayerInput input) {
        input.world
                .getServer()
                .runOnServer(server ->
                        input.player()
                                .getAttribute(Attributes.BLOCK_BREAK_SPEED)
                                .setBaseValue(INSTANT_BREAK_SPEED));
        input.context.waitFor(client ->
                client.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED)
                        == INSTANT_BREAK_SPEED);
    }

    private static void breakIncubator(PlayerInput input, BlockPos core, @Nullable String picture) {
        input.world
                .getServer()
                .runOnServer(server -> IncubatorFixtures.place(server.overworld(), core));
        MachineAssemblyClientGameTest.Fixture.waitForMachine(
                input.context, core, IncubatorFixtures.block());
        List<BlockPos> cells = new ArrayList<>();
        for (int cell = 0; cell < 4; cell++) {
            cells.add(IncubatorFixtures.cell(core, cell));
        }
        Block part = BlockInit.INCUBATOR.partBlock().get();
        Vec3 feet = Vec3.atBottomCenterOf(core.west()).add(0, 0, -STAND_OFF_BLOCKS);
        breakAndWatch(
                input,
                feet,
                core.west(),
                state -> state.is(IncubatorFixtures.block()) || state.is(part),
                cells,
                picture);
    }

    private static void placePrinter(PlayerInput input, BlockPos core) {
        Vec3 feet = Vec3.atBottomCenterOf(core).add(0, 0, -STAND_OFF_BLOCKS);
        Map<Integer, ItemStack> items = new HashMap<>();
        var parts = BlockInit.EGG_PRINTER.partItems();
        for (int i = 0; i < parts.size(); i++) {
            items.put(i, new ItemStack(parts.get(i).get()));
        }
        input.give(items);
        input.select(0);
        input.useOn(feet, core.below(), Direction.UP);
        // The front foot remains a target while the body is missing.
        Vec3 foot = Vec3.atBottomCenterOf(core).add(0.15, 0.12, -0.5);
        for (int i = 1; i < parts.size(); i++) {
            input.select(i);
            input.useAt(feet, foot, hit -> hit.getBlockPos().equals(core));
        }
        input.context.waitFor(
                client -> client.level.getBlockState(core).is(BlockInit.EGG_PRINTER.block().get()));
    }

    private static void breakProcessor(PlayerInput input, BlockPos master, String picture) {
        Block machine = BlockInit.PROCESSOR_MACHINE.block().get();
        Block part = BlockInit.PROCESSOR_MACHINE.partBlock().get();
        List<BlockPos> cells = new ArrayList<>();
        for (BlockPos cell : BlockPos.betweenClosed(master, master.offset(-1, 2, 1))) {
            cells.add(cell.immutable());
        }
        // The cell above the master, on the front: the machine's front faces north.
        BlockPos target = master.above();
        Vec3 feet = Vec3.atBottomCenterOf(master).add(0, 0, -STAND_OFF_BLOCKS);
        breakAndWatch(
                input, feet, target, state -> state.is(machine) || state.is(part), cells, picture);
    }

    private static void breakPrinter(PlayerInput input, BlockPos core, String picture) {
        Block master = BlockInit.EGG_PRINTER.block().get();
        Block part = BlockInit.EGG_PRINTER.partBlock().get();
        Vec3 feet = Vec3.atBottomCenterOf(core).add(0, 0, -STAND_OFF_BLOCKS);
        breakAndWatch(
                input,
                feet,
                core,
                state -> state.is(master) || state.is(part),
                List.of(core, core.west()),
                picture);
    }

    /**
     * Aims at a block of a machine, breaks it with the left button, requires the whole machine gone
     * and checks the burst of chips. Saves a picture in the tick that the burst is seen.
     */
    private static void breakAndWatch(
            PlayerInput input,
            Vec3 feet,
            BlockPos target,
            Predicate<BlockState> isMachine,
            List<BlockPos> cells,
            @Nullable String picture) {
        input.aim(
                feet,
                PlayerInput.faceCentre(target, Direction.NORTH),
                hit -> cells.contains(hit.getBlockPos()));
        BlockPos broken =
                input.context.computeOnClient(
                        client -> ((BlockHitResult) client.hitResult).getBlockPos().immutable());
        input.context.runOnClient(client ->
                require(
                        isMachine.test(client.level.getBlockState(broken)),
                        "The crosshair is not on the machine at " + broken));
        Set<Particle> before = input.context.computeOnClient(MachineBreakClientGameTest::chipSet);
        input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);

        Set<Particle> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        input.context.waitFor(
                client -> {
                    for (Particle chip : chips(client)) {
                        if (!before.contains(chip)) {
                            seen.add(chip);
                        }
                    }
                    return seen.size() >= MIN_CHIPS;
                },
                BURST_TIMEOUT_TICKS);
        List<Particle> first = List.copyOf(seen);
        input.context.runOnClient(client -> checkBurst(first, broken));
        if (picture != null) {
            ClientGameTestScreenshots.capture(input.context, picture);
        }
        for (int tick = 0; tick < WATCH_TICKS; tick++) {
            input.context.waitTick();
            input.context.runOnClient(client -> {
                for (Particle chip : chips(client)) {
                    if (!before.contains(chip)) {
                        seen.add(chip);
                    }
                }
            });
        }
        require(
                seen.size() <= MAX_CHIPS,
                "The break at "
                        + broken
                        + " gave "
                        + seen.size()
                        + " chips, more than "
                        + MAX_CHIPS);
        input.context.runOnClient(client -> checkSprites(seen, broken));
        input.world.getServer().runOnServer(server -> requireGone(server.overworld(), cells));
        input.context.runOnClient(client -> requireGone(client.level, cells));
    }

    private static void checkBurst(List<Particle> chips, BlockPos broken) {
        double x = 0;
        double y = 0;
        double z = 0;
        for (Particle chip : chips) {
            Vec3 centre = chip.getBoundingBox().getCenter();
            x += centre.x;
            y += centre.y;
            z += centre.z;
        }
        Vec3 middle = new Vec3(x / chips.size(), y / chips.size(), z / chips.size());
        double offset = middle.distanceTo(Vec3.atCenterOf(broken));
        require(
                offset <= MAX_CENTRE_OFFSET_BLOCKS,
                "The middle of the burst is "
                        + offset
                        + " blocks from the broken block "
                        + broken
                        + ": "
                        + middle);
    }

    private static void checkSprites(Collection<Particle> chips, BlockPos broken) {
        Map<Identifier, Integer> sprites = new HashMap<>();
        for (Particle chip : chips) {
            sprites.merge(sprite(chip), 1, Integer::sum);
        }
        require(
                sprites.keySet().equals(Set.of(PLAIN_CHIP)),
                "The chips of the break at " + broken + " show " + sprites);
    }

    private static void requireGone(BlockGetter level, List<BlockPos> cells) {
        for (BlockPos cell : cells) {
            require(
                    level.getBlockState(cell).isAir(),
                    "The machine's block at " + cell + " is still " + level.getBlockState(cell));
        }
    }

    private static Map<Item, Integer> machineParts(MachineRegistration<?> machine) {
        Map<Item, Integer> parts = new HashMap<>();
        for (var part : machine.partItems()) {
            parts.merge(part.get(), 1, Integer::sum);
        }
        return Map.copyOf(parts);
    }

    /** Requires exactly these drops lying at the machine, counted by item. */
    private static void requireDrops(PlayerInput input, BlockPos at, Map<Item, Integer> expected) {
        input.context.waitTicks(DROP_SETTLE_TICKS);
        Map<Item, Integer> drops = drops(input, at);
        require(
                drops.equals(expected),
                "The break at " + at + " dropped " + names(drops) + ", not " + names(expected));
    }

    private static void requireNoDrops(PlayerInput input, BlockPos at) {
        input.context.waitTicks(DROP_SETTLE_TICKS);
        Map<Item, Integer> drops = drops(input, at);
        require(drops.isEmpty(), "The creative break at " + at + " dropped " + names(drops));
    }

    private static Map<Item, Integer> drops(PlayerInput input, BlockPos at) {
        return input.world
                .getServer()
                .computeOnServer(server -> {
                    Map<Item, Integer> found = new HashMap<>();
                    for (ItemEntity item :
                            server.overworld()
                                    .getEntitiesOfClass(
                                            ItemEntity.class, new AABB(at).inflate(4))) {
                        found.merge(
                                item.getItem().getItem(), item.getItem().getCount(), Integer::sum);
                    }
                    return Map.copyOf(found);
                });
    }

    private static Map<Identifier, Integer> names(Map<Item, Integer> items) {
        Map<Identifier, Integer> named = new HashMap<>();
        items.forEach((item, count) -> named.put(BuiltInRegistries.ITEM.getKey(item), count));
        return named;
    }

    /** Returns the client's block chips now. Client thread only. */
    private static List<Particle> chips(Minecraft client) {
        List<Particle> found = new ArrayList<>();
        try {
            Map<?, ?> groups = (Map<?, ?>) ENGINE_GROUPS.get(client.particleEngine);
            for (Object group : groups.values()) {
                for (Object particle : (Collection<?>) GROUP_PARTICLES.get(group)) {
                    if (particle instanceof TerrainParticle chip) {
                        found.add(chip);
                    }
                }
            }
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read the client's particles", exception);
        }
        return found;
    }

    private static Set<Particle> chipSet(Minecraft client) {
        Set<Particle> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(chips(client));
        return set;
    }

    private static Identifier sprite(Particle chip) {
        try {
            return ((TextureAtlasSprite) SPRITE.get(chip)).contents().name();
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read the sprite of " + chip, exception);
        }
    }

    private static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Cannot read " + owner.getName() + "." + name, exception);
        }
    }
}
