package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_BONE_MEAL;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_CHIP;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_EGG_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SENSOR;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE;
import static net.dumbcode.projectnublar.block.entity.EggPrinterMachine.SLOT_SYRINGE_OUTPUT;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Placement, saves and paid work ticks shared by printer tests on both loaders. */
public final class EggPrinterFixtures {
    static final BlockPos MASTER = new BlockPos(5, 1, 5);

    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private EggPrinterFixtures() {
        throw new AssertionError("No instances");
    }

    /** Places the assembled item, facing north, with its full charge and no upgrades. */
    public static EggPrinterBlockEntity place(GameTestHelper helper, BlockPos master) {
        return creative(helper, master, BlockInit.EGG_PRINTER.assembledItem().get(), 0);
    }

    static EggPrinterBlockEntity creative(
            GameTestHelper helper, BlockPos master, Item item, float yaw) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setYRot(yaw);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        use(helper, player, master.below(), Direction.UP);
        return helper.getBlockEntity(master, EggPrinterBlockEntity.class);
    }

    /** Places both cells in a server world, with an empty buffer. */
    public static EggPrinterBlockEntity place(ServerLevel level, BlockPos master) {
        var registration = BlockInit.EGG_PRINTER;
        var state =
                registration
                        .block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, Direction.NORTH)
                        .setValue(MachineBlock.PARTS, registration.definition().fullPartsMask());
        level.setBlockAndUpdate(master, state);
        placePartCell(level, master);
        return (EggPrinterBlockEntity) level.getBlockEntity(master);
    }

    /**
     * Returns true for a puff beside a machine of two cells that faces north. The smoke starts at
     * the viewer's right, up to one block past the outline.
     */
    static boolean smokesBeside(ClientboundLevelParticlesPacket puff, BlockPos master) {
        double across = Math.hypot(puff.getX() - master.getX(), puff.getZ() - master.getZ() - 0.5);
        return across > 0.5 && across < 2.2;
    }

    /** Returns the printer's master block. */
    public static Block block() {
        return BlockInit.EGG_PRINTER.block().get();
    }

    /** Places the west cell alone for a power network whose master loads later. */
    public static void placePartCell(ServerLevel level, BlockPos master) {
        level.setBlockAndUpdate(
                master.west(),
                BlockInit.EGG_PRINTER
                        .partBlock()
                        .get()
                        .defaultBlockState()
                        .setValue(MachinePartBlock.FACING, Direction.NORTH)
                        .setValue(MachinePartBlock.CELL, 1));
    }

    private static void part(GameTestHelper helper, BlockPos master, Player player, int index) {
        player.setYRot(0);
        Item item = BlockInit.EGG_PRINTER.partItems().get(index).get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        use(helper, player, index == 0 ? master.below() : master, Direction.UP);
    }

    static EggPrinterMenu open(GameTestHelper helper, ServerPlayer player, BlockPos cell) {
        use(helper, player, cell, Direction.NORTH);
        helper.assertTrue(player.containerMenu instanceof EggPrinterMenu, "printer menu closed");
        return (EggPrinterMenu) player.containerMenu;
    }

    static ItemStack syringe() {
        return EggPrinterMachine.embryoSyringe(EntityInit.TYRANNOSAURUS_REX.get());
    }

    // The component's codec gives the test an independent copy of every saved genome field.
    static CompoundTag genome(GameTestHelper helper, ItemStack stack) {
        TypedDataComponent<?> component = stack.getTyped(DataComponentInit.DINO_DATA.get());
        helper.assertTrue(component != null, "missing genome");
        return component.encodeValue(NbtOps.INSTANCE).getOrThrow().asCompound().orElseThrow();
    }

    static EggPrinterBlockEntity ready(GameTestHelper helper, BlockPos pos, int count) {
        EggPrinterBlockEntity printer = place(helper, pos);
        prepare(printer, count);
        return printer;
    }

    static void prepare(EggPrinterBlockEntity printer, int count) {
        printer.getEnergyStorage().setEnergy(1000);
        printer.setItem(SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        printer.setItem(SLOT_SYRINGE, syringe().copyWithCount(count));
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 64));
        printer.queueRolls(new float[] {0.8F});
    }

    static EggPrinterBlockEntity reload(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var registries = helper.getLevel().registryAccess();
        var copy =
                (EggPrinterBlockEntity)
                        BlockEntity.loadStatic(
                                printer.getBlockPos(),
                                printer.getBlockState(),
                                printer.saveWithFullMetadata(registries),
                                registries);
        helper.assertTrue(copy != null && copy != printer, "printer did not reload");
        helper.getLevel().setBlockEntity(copy);
        return copy;
    }

    static EggPrinterBlockEntity client(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var copy = new EggPrinterBlockEntity(printer.getBlockPos(), printer.getBlockState());
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper,
                printer,
                copy,
                List.of(
                        MachineBlockEntity::isActive,
                        MachineBlockEntity::isPowered,
                        MachineBlockEntity::isDark,
                        MachineBlockEntity::issueMask,
                        MachineBlockEntity::screenOpen,
                        MachineBlockEntity::screenFlipGameTime,
                        MachineBlockEntity::doorAngleAtFlip,
                        MachineBlockEntity::powerFlipGameTime,
                        m -> m.clock(0),
                        m -> m.tier(0),
                        m -> m.tier(1),
                        MachineBlockEntity::dye,
                        m -> ((EggPrinterBlockEntity) m).eggShow(),
                        m -> ((EggPrinterBlockEntity) m).eggSpecies(),
                        m -> ((EggPrinterBlockEntity) m).platformBlend(),
                        m -> ((EggPrinterBlockEntity) m).needleBlend(),
                        m -> ((EggPrinterBlockEntity) m).lidBlend()));
        return copy;
    }

    // For work and output checks only. Tests of elapsed time wait for actual world ticks.
    static void tick(GameTestHelper helper, EggPrinterBlockEntity printer) {
        AllowedTick.allow(printer, helper.getLevel());
        MachineBlockEntity.serverTick(
                helper.getLevel(), printer.getBlockPos(), printer.getBlockState(), printer);
    }

    /** Returns the paid ticks of the print. */
    public static int progress(EggPrinterBlockEntity printer) {
        return printer.tasks().getFirst().progressTicks();
    }

    static void finish(GameTestHelper helper, EggPrinterBlockEntity printer) {
        tick(helper, printer);
        helper.assertValueEqual(printer.finishRunsNow(), 1, "running prints");
        tick(helper, printer);
        helper.assertValueEqual(printer.getItem(SLOT_EGG_OUTPUT).getCount(), 1, "output count");
    }

    static void build(GameTestHelper helper, BlockPos pos, List<Integer> order) {
        var player = makeMenuPlayer(helper, pos);
        int mask = 0;
        for (int index : order) {
            part(helper, pos, player, index);
            mask |= 1 << index;
            var printer = helper.getBlockEntity(pos, EggPrinterBlockEntity.class);
            helper.assertValueEqual(printer.partsMask(), mask, "parts");
            helper.assertValueEqual(printer.isAssembled(), mask == 15, "assembled");
            helper.assertTrue(player.getMainHandItem().isEmpty(), "part still in hand");
        }
    }

    static void checkDrops(GameTestHelper helper) {
        Map<Item, Integer> expected = new HashMap<>();
        expected.put(ItemInit.DEV_COMPUTER_CHIP.get(), 1);
        expected.put(ItemInit.LEVELING_SENSOR.get(), 1);
        expected.put(ItemInit.SYRINGE.get(), 1);
        expected.put(Items.BONE_MEAL, 20);
        for (var item : BlockInit.EGG_PRINTER.partItems()) {
            expected.put(item.get(), 1);
        }
        Map<Item, Integer> found = new HashMap<>();
        for (var entity : helper.getEntities(EntityTypes.ITEM, MASTER, 3)) {
            ItemStack stack = entity.getItem();
            found.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        helper.assertValueEqual(found, expected, "all drops");
    }

    static void stack(GameTestHelper helper, ItemStack actual, Item item, int count) {
        helper.assertTrue(
                actual.is(item) && actual.getCount() == count, "unexpected stack " + actual);
    }

    static void sensor(EggPrinterBlockEntity printer) {
        printer.setItem(SLOT_SENSOR, new ItemStack(ItemInit.LEVELING_SENSOR.get()));
    }

    static void energy(GameTestHelper helper, EggPrinterBlockEntity printer, int amount) {
        helper.assertValueEqual(printer.getEnergyStorage().getEnergy(), amount, "buffer FE");
    }

    static List<ItemStack> chips() {
        return List.of(
                ItemStack.EMPTY,
                new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()),
                new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()),
                new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
    }

    static void plainSyringe(GameTestHelper helper, EggPrinterBlockEntity printer) {
        helper.assertTrue(
                ItemStack.matches(
                        printer.getItem(SLOT_SYRINGE_OUTPUT),
                        new ItemStack(ItemInit.SYRINGE.get())),
                "empty syringe output");
    }

    static void failed(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var cracked = ItemInit.CRACKED_ARTIFICIAL_EGG.get();
        stack(helper, printer.getItem(SLOT_EGG_OUTPUT), cracked, 1);
        helper.assertFalse(
                printer.getItem(SLOT_EGG_OUTPUT).has(DataComponentInit.DINO_DATA.get()),
                "cracked shell contains an embryo");
        helper.assertValueEqual(printer.countItem(cracked), 1, "cracked eggs");
        helper.assertValueEqual(printer.countItem(ItemInit.UNINCUBATED_EGG.get()), 0, "eggs");
        helper.assertTrue(ItemStack.matches(printer.getItem(SLOT_SYRINGE), syringe()), "embryos");
        helper.assertValueEqual(printer.countItem(ItemInit.SYRINGE.get()), 2, "all syringes");
        plainSyringe(helper, printer);
        helper.assertValueEqual(printer.boneMeal(), 30, "gauge after failure");
        stack(helper, printer.getItem(SLOT_BONE_MEAL), Items.BONE_MEAL, 34);
    }

    static boolean printOne(GameTestHelper helper, EggPrinterBlockEntity printer) {
        printer.setItem(SLOT_SYRINGE, syringe());
        printer.setItem(SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 16));
        printer.getEnergyStorage().setEnergy(1000);
        finish(helper, printer);
        plainSyringe(helper, printer);
        printer.removeItem(SLOT_SYRINGE_OUTPUT, 1);
        var output = printer.removeItem(SLOT_EGG_OUTPUT, 1);
        if (output.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get())) {
            return true;
        }
        stack(helper, output, ItemInit.UNINCUBATED_EGG.get(), 1);
        return false;
    }

    static void issue(GameTestHelper helper, EggPrinterBlockEntity printer, MachineIssue issue) {
        helper.assertTrue((printer.issueMask() & (1 << issue.bit())) != 0, "missing " + issue);
    }

    static void swap(GameTestHelper helper, EggPrinterBlockEntity printer) {
        float drop = frame(printer, helper.getLevel().getGameTime()).dropPx;
        printer.setItem(
                SLOT_SYRINGE, EggPrinterMachine.embryoSyringe(EntityInit.VELOCIRAPTOR.get()));
        helper.assertValueEqual(progress(printer), 0, "swap");
        helper.assertValueEqual(printer.platformBlend().valueAtFlip(), drop, "continuous drop");
    }

    static void newClock(GameTestHelper helper, EggPrinterBlockEntity printer) {
        RunClock clock = client(helper, printer).clock(0);
        helper.assertValueEqual(
                clock,
                new RunClock(helper.getLevel().getGameTime(), 1, 10, true),
                "first paid tick");
    }

    static void animated(GameTestHelper helper, EggPrinterBlockEntity printer) {
        helper.assertTrue(printer.getBlockState().getValue(MachineBlock.ANIMATED), "renderer off");
    }

    static EggPrinterBlockEntity pause(GameTestHelper helper) {
        var printer = ready(helper, MASTER, 1);
        tick(helper, printer);
        tick(helper, printer);
        helper.assertTrue(printer.needleBlend().active(), "needle never started");
        printer.getEnergyStorage().setEnergy(0);
        for (int i = 0; i < 20; i++) {
            tick(helper, printer);
        }
        issue(helper, printer, MachineIssue.NO_POWER);
        return printer;
    }

    static void settled(GameTestHelper helper, EggPrinterBlockEntity printer) {
        long now = helper.getLevel().getGameTime();
        helper.assertFalse(
                printer.platformBlend().moving(now)
                        || printer.lidBlend().moving(now)
                        || printer.needleBlend().moving(now),
                "motion after reload");
    }

    private static EggPrinterBlockEntity fromUpdate(
            GameTestHelper helper, EggPrinterBlockEntity printer, CompoundTag tag) {
        var copy = new EggPrinterBlockEntity(printer.getBlockPos(), printer.getBlockState());
        copy.loadWithComponents(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        return copy;
    }

    static void compareFrames(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var tag = printer.getUpdateTag(helper.getLevel().registryAccess());
        var slow = fromUpdate(helper, printer, tag);
        var fast = fromUpdate(helper, printer, tag);
        var a = new PrinterFrame();
        var b = new PrinterFrame();
        long start = helper.getLevel().getGameTime();
        // 720 subdivisions per second represent both rates and 20 TPS exactly.
        for (int time = 0; time <= 7200; time++) {
            long now = start + time / 36;
            float partial = time % 36 / 36F;
            if (time % 24 == 0) {
                fill(a, slow, now, partial);
            }
            if (time % 5 == 0) {
                fill(b, fast, now, partial);
            }
            if (time % 120 == 0) {
                helper.assertValueEqual(a.dropPx, b.dropPx, "drop");
                helper.assertValueEqual(a.needleXPx, b.needleXPx, "needle");
                helper.assertValueEqual(a.railZPx, b.railZPx, "rail");
                helper.assertValueEqual(a.lidDegrees, b.lidDegrees, "lid");
                helper.assertValueEqual(a.eggCutPx, b.eggCutPx, "cut");
            }
        }
    }

    static PrinterFrame frame(EggPrinterBlockEntity printer, long now) {
        var result = new PrinterFrame();
        fill(result, printer, now, 0);
        return result;
    }

    private static void fill(
            PrinterFrame frame, EggPrinterBlockEntity printer, long now, float partial) {
        frame.set(
                printer.platformBlend(),
                printer.needleBlend(),
                printer.lidBlend(),
                printer.clock(0),
                printer.eggShow(),
                printer.eggHeightPx(),
                now,
                partial);
        // Server tests have no baked item. Use the same face for both frame rates.
        frame.setReach(4, 4);
    }

    static BlockHitResult ray(
            GameTestHelper helper,
            EggPrinterBlockEntity printer,
            ServerPlayer player,
            double x,
            double y) {
        var master = printer.getBlockPos();
        var facing = printer.getBlockState().getValue(MachineBlock.FACING);
        boolean top = y > 1;
        Direction outward = top ? Direction.UP : facing;
        double z = top ? 0.5 : -0.0625;
        Vec3 face = facing == Direction.NORTH ? new Vec3(x, y, z) : new Vec3(1 - z, y, x);
        face = face.add(master.getX(), master.getY(), master.getZ());
        var hit =
                helper.getLevel()
                        .clip(
                                new ClipContext(
                                        face.relative(outward, 1.5),
                                        face.relative(outward, -0.3),
                                        ClipContext.Block.OUTLINE,
                                        ClipContext.Fluid.NONE,
                                        player));
        var cell = x > 0 ? master : master.relative(facing.getCounterClockWise());
        helper.assertValueEqual(hit.getType(), HitResult.Type.BLOCK, "ray");
        helper.assertValueEqual(hit.getBlockPos(), cell, "hit cell");
        helper.assertTrue(hit.getLocation().distanceTo(face) < 0.001, "wrong face");
        return hit;
    }

    static void tool(
            GameTestHelper helper,
            ServerPlayer player,
            BlockHitResult hit,
            Item item,
            int count,
            int left) {
        var level = helper.getLevel();
        player.setItemInHand(HAND, new ItemStack(item, count));
        var result =
                level.getBlockState(hit.getBlockPos())
                        .useItemOn(player.getMainHandItem(), level, player, HAND, hit);
        helper.assertTrue(result.consumesAction(), "use would fall through to menu");
        stack(helper, player.getMainHandItem(), item, left);
    }

    static void bothColours(GameTestHelper helper, EggPrinterBlockEntity printer) {
        var player = makeMenuPlayer(helper, MASTER);
        tool(
                helper,
                player,
                ray(helper, printer, player, 0.25, 0.75),
                Items.DYE.pick(DyeColor.BLUE),
                2,
                1);
        tool(
                helper,
                player,
                ray(helper, printer, player, -0.44, 0.75),
                Items.DYE.pick(DyeColor.RED),
                2,
                1);
        helper.assertValueEqual(printer.dye(), new MachineDye(DyeColor.RED, DyeColor.BLUE), "dyes");
    }

    static void sendReadings(ServerPlayer player, EggPrinterMenu menu, EggPrinterMenu copy) {
        menu.broadcastChanges();
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        for (var packet : connection.sent()) {
            if (packet instanceof ClientboundContainerSetDataPacket data
                    && data.getContainerId() == menu.containerId) {
                copy.setData(data.getId(), data.getValue());
            }
        }
    }
}
