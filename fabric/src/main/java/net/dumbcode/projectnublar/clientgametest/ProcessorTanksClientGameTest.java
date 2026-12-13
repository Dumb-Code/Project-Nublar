package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.3 P10. Five Processors in one row. A survival player upgrades machines 2, 3 and 4 with a
 * right-click (the iron, the gold and the diamond tank and chip) and puts the same upgrades into
 * the screen slots of machine 5, one tier after the other, with the mouse.
 *
 * <p>Code checks: the four tiers hold 2000, 3000, 4000 and 8000 mB and run 4800, 3600, 2400 and
 * 1200 ticks; at each tier, machine 5 has the same tiers, tank size and run time as the machine
 * with the right-clicks, on the server, and the same synced tiers on the client, which choose the
 * model's tanks; a right-click takes the item from the hand; a new upgrade on a slot gives the old
 * one back to the pointer.
 *
 * <p>The tanks are small upright blue cylinders with a light grey band, in a row along the foot of
 * each machine's left and right sides. The two pictures show the two sides of the same row, so add
 * the tanks of both pictures. The machines stand one behind the other, so each picture shows their
 * sides: light grey drums with a dark grey cap. The drum has the blue letters "PN" on one side
 * only, the one that the picture from the east shows. Its other side is plain.
 *
 * <ul>
 *   <li>{@code f13_p10_tanks_east.png}: the five machines from the east. Machine 1 is at the right
 *       end of the row and machine 5 at the left end.
 *   <li>{@code f13_p10_tanks_west.png}: the same machines from the west. Machine 1 is at the left
 *       end and machine 5 at the right end.
 * </ul>
 *
 * <p>The right count: machine 1 (no upgrade) has 1 tank in each picture, 2 in all. Machine 2 (iron)
 * has 2 tanks in one picture and 1 in the other, 3 in all. Machine 3 (gold) has 2 and 2, 4 in all.
 * Machine 4 (diamond) has 4 and 4, 8 in all. Machine 5, upgraded through its screen, looks the same
 * as machine 4 in both pictures.
 *
 * <p>F1.4c P8 (Task 12, D143), after those pictures, with the hover box shown: the player
 * right-clicks machine 1 with a Netherite Tank Upgrade. Code checks: the hand is empty, the
 * machine's tank tier is 4 on the server and on the client, and the hover box says "Tank: tier 4".
 * Through the screen the player then puts water buckets one by one into the water slot and takes
 * each empty bucket back: {@value #NETHERITE_BUCKETS} buckets go in (the tank holds {@value
 * #NETHERITE_BUCKETS} x 1000 mB) and the next one stays a full bucket in the slot. Machine 5 takes
 * the Netherite Tank in its tank slot with the mouse, and the Diamond Tank comes back to the
 * pointer.
 *
 * <ul>
 *   <li>{@code f14c_p08_netherite_screen.png}: machine 1's screen with the Netherite Tank in the
 *       tank slot, the full water bucket still in the water slot and the water gauge full.
 *   <li>{@code f14c_p08_netherite_tanks.png}: machine 1 from the east, close: it shows the Diamond
 *       tanks (4 small blue cylinders on this side), as machine 4 does: no netherite model exists.
 * </ul>
 */
public final class ProcessorTanksClientGameTest implements FabricClientGameTest {
    private static final int SPACING_BLOCKS = 3;
    private static final int TIERS = 4;
    private static final List<BlockPos> ROW =
            IntStream.rangeClosed(0, TIERS)
                    .mapToObj(index -> MASTER.south(SPACING_BLOCKS * index))
                    .toList();
    private static final BlockPos SCREEN_MACHINE = ROW.getLast();
    private static final List<Integer> TANK_MB = List.of(2000, 3000, 4000, 8000);
    private static final List<Integer> RUN_TICKS = List.of(4800, 3600, 2400, 1200);
    private static final List<Supplier<Item>> TANKS =
            List.of(
                    ItemInit.IRON_TANK_UPGRADE,
                    ItemInit.GOLD_TANK_UPGRADE,
                    ItemInit.DIAMOND_TANK_UPGRADE);
    private static final List<Supplier<Item>> CHIPS =
            List.of(
                    ItemInit.IRON_COMPUTER_CHIP,
                    ItemInit.GOLD_COMPUTER_CHIP,
                    ItemInit.DIAMOND_COMPUTER_CHIP);
    private static final int TANK_ITEM = 9;
    private static final int NETHERITE_TIER = 4;

    /** The Netherite tank's buckets: guess G4, the Diamond value plus the Diamond step. */
    private static final int NETHERITE_BUCKETS = 12;

    private static final int BUCKET_MB = 1000;
    private static final int FIRST_BUCKET_INDEX = 9;
    private static final int EMPTY_HOTBAR = 8;
    private static final int HOVER_TICKS = 40;
    private static final int CHIP_ITEM = 10;
    private static final WindowSize WIDE = new WindowSize(1280, 720, 2);
    private static final double ROW_MIDDLE_Z = 7.0;
    private static final double CAMERA_DISTANCE = 8.5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.command("fill -8 -61 -6 16 -61 20 minecraft:smooth_stone");
            ROW.forEach(scene::place);
            scene.command("gamemode survival @p");
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
            try (Restore _ = scene.hideReadouts()) {
                requireTier(scene, ROW.getFirst(), 0);
                requireTier(scene, SCREEN_MACHINE, 0);
                for (int tier = 1; tier < TIERS; tier++) {
                    BlockPos clicked = ROW.get(tier);
                    rightClick(scene, clicked, TANKS.get(tier - 1).get());
                    rightClick(scene, clicked, CHIPS.get(tier - 1).get());
                    requireTier(scene, clicked, tier);
                    putIntoSlots(scene, tier);
                    requireTier(scene, SCREEN_MACHINE, tier);
                }
                scene.give(Map.of());
                ROW.forEach(scene::powerUp);
                try (Restore _ = scene.window(WIDE)) {
                    captureRow(scene, 5.0 + CAMERA_DISTANCE, "f13_p10_tanks_east");
                    captureRow(scene, 3.0 - CAMERA_DISTANCE, "f13_p10_tanks_west");
                }
            }
            netherite(scene);
        }
    }

    /** The Netherite Tank by right-click and by the screen slot, and its 12 buckets (P8). */
    private static void netherite(ProcessorScene scene) {
        PlayerInput input = new PlayerInput(scene.context, scene.world);
        ProcessorPlayer player = new ProcessorPlayer(input, scene);
        BlockPos machine = ROW.getFirst();
        input.give(Map.of(0, new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get())));
        input.select(0);
        player.rightClick(machine);
        require(
                input.stack(0).isEmpty(),
                "The right-click left " + input.stack(0) + " in the hand");
        requireTankTier(scene, machine, NETHERITE_TIER);
        String tier = "Tank: tier " + NETHERITE_TIER;
        scene.context.waitFor(
                client -> GeneratorHoverClientGameTest.hudText(client).contains(tier), HOVER_TICKS);
        fillWithBuckets(scene, input, player, machine);
        putNetheriteIntoTheSlot(scene, input);

        try (Restore _ = scene.hideReadouts()) {
            scene.scene.view(
                    machine.getX() + 4.5,
                    -59.5,
                    machine.getZ() + 0.5,
                    machine.getX(),
                    -59.5,
                    machine.getZ() + 1.0);
            scene.context.runOnClient(client -> ProcessorScene.requireInView(client, machine));
            scene.capture("f14c_p08_netherite_tanks");
        }
    }

    /**
     * Puts water buckets one by one into the water slot through the screen and takes each empty
     * bucket back, until the tank is full and the next bucket stays full in the slot.
     */
    private static void fillWithBuckets(
            ProcessorScene scene, PlayerInput input, ProcessorPlayer player, BlockPos machine) {
        Map<Integer, ItemStack> buckets = new HashMap<>();
        for (int bucket = 0; bucket <= NETHERITE_BUCKETS; bucket++) {
            buckets.put(FIRST_BUCKET_INDEX + bucket, new ItemStack(Items.WATER_BUCKET));
        }
        input.give(buckets);
        player.open(machine, EMPTY_HOTBAR);
        for (int bucket = 0; bucket < NETHERITE_BUCKETS; bucket++) {
            int index = FIRST_BUCKET_INDEX + bucket;
            scene.moveToMachine(index, SLOT_WATER);
            scene.world
                    .getServer()
                    .waitFor(
                            server ->
                                    ProcessorScene.machine(server.overworld(), machine)
                                            .getItem(SLOT_WATER)
                                            .is(Items.BUCKET),
                            HOVER_TICKS);
            scene.clickSlot(Panel.PROCESSOR, SLOT_WATER);
            scene.clickSlot(Panel.PROCESSOR, scene.inventorySlot(index));
        }
        scene.moveToMachine(FIRST_BUCKET_INDEX + NETHERITE_BUCKETS, SLOT_WATER);
        scene.context.waitTicks(HOVER_TICKS);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ProcessorBlockEntity processor =
                            ProcessorScene.machine(server.overworld(), machine);
                    require(
                            processor.waterMb() == NETHERITE_BUCKETS * BUCKET_MB
                                    && processor.tankMb() == NETHERITE_BUCKETS * BUCKET_MB,
                            "The Netherite tank holds "
                                    + processor.waterMb()
                                    + " of "
                                    + processor.tankMb()
                                    + " mB");
                    require(
                            processor.getItem(SLOT_WATER).is(Items.WATER_BUCKET),
                            "Bucket "
                                    + (NETHERITE_BUCKETS + 1)
                                    + " went in: "
                                    + processor.getItem(SLOT_WATER));
                });
        int empty = input.count(stack -> stack.is(Items.BUCKET));
        require(empty == NETHERITE_BUCKETS, "The inventory holds " + empty + " empty buckets");
        scene.parkMouse();
        scene.context.waitTicks(2);
        scene.capture("f14c_p08_netherite_screen");
        input.closeScreen();
    }

    /** Machine 5 takes the Netherite Tank in its tank slot; the Diamond Tank comes back. */
    private static void putNetheriteIntoTheSlot(ProcessorScene scene, PlayerInput input) {
        input.give(Map.of(TANK_ITEM, new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get())));
        input.select(0);
        input.useAt(
                Vec3.atBottomCenterOf(SCREEN_MACHINE).add(3, 0, 0),
                PlayerInput.faceCentre(SCREEN_MACHINE.above(), Direction.EAST),
                hit -> ProcessorPlayer.isCell(hit, SCREEN_MACHINE));
        scene.context.waitForScreen(ProcessorScreen.class);
        scene.parkMouse();
        putIntoSlot(scene, TANK_ITEM, SLOT_TANK_UPGRADE, ItemInit.DIAMOND_TANK_UPGRADE);
        input.closeScreen();
        requireTankTier(scene, SCREEN_MACHINE, NETHERITE_TIER);
    }

    private static void requireTankTier(ProcessorScene scene, BlockPos master, int tier) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ProcessorBlockEntity machine =
                            ProcessorScene.machine(server.overworld(), master);
                    require(
                            machine.tier(ProcessorMachine.TANK_UPGRADE) == tier
                                    && machine.tankMb() == NETHERITE_BUCKETS * BUCKET_MB,
                            "The machine at "
                                    + master
                                    + " has tank tier "
                                    + machine.tier(ProcessorMachine.TANK_UPGRADE)
                                    + " and "
                                    + machine.tankMb()
                                    + " mB");
                });
        scene.context.waitFor(client ->
                client.level.getBlockEntity(master) instanceof ProcessorBlockEntity machine
                        && machine.tier(ProcessorMachine.TANK_UPGRADE) == tier);
    }

    private static void rightClick(ProcessorScene scene, BlockPos master, Item upgrade) {
        scene.scene.machines.hold(new ItemStack(upgrade));
        scene.useOn(master, Direction.EAST);
        scene.context.runOnClient(client ->
                require(
                        client.gui.screen() == null && client.player.getMainHandItem().isEmpty(),
                        "The right-click did not put in " + upgrade));
    }

    /** Opens machine 5 and puts the tank and the chip of the tier into their slots. */
    private static void putIntoSlots(ProcessorScene scene, int tier) {
        scene.give(
                Map.of(
                        TANK_ITEM,
                        new ItemStack(TANKS.get(tier - 1).get()),
                        CHIP_ITEM,
                        new ItemStack(CHIPS.get(tier - 1).get())));
        scene.open(SCREEN_MACHINE, Direction.EAST);
        putIntoSlot(scene, TANK_ITEM, SLOT_TANK_UPGRADE, tier == 1 ? null : TANKS.get(tier - 2));
        putIntoSlot(scene, CHIP_ITEM, SLOT_CHIP_UPGRADE, tier == 1 ? null : CHIPS.get(tier - 2));
        scene.close();
    }

    private static void putIntoSlot(
            ProcessorScene scene, int inventoryIndex, int slot, @Nullable Supplier<Item> old) {
        scene.moveToMachine(inventoryIndex, slot);
        scene.context.runOnClient(client -> {
            ItemStack carried = client.player.containerMenu.getCarried();
            require(
                    old == null ? carried.isEmpty() : carried.is(old.get()),
                    "The pointer holds " + carried + " after the click on slot " + slot);
        });
        if (old != null) {
            scene.clickSlot(Panel.PROCESSOR, scene.inventorySlot(inventoryIndex));
        }
    }

    private static void requireTier(ProcessorScene scene, BlockPos master, int tier) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ProcessorBlockEntity machine =
                            ProcessorScene.machine(server.overworld(), master);
                    require(
                            hasTier(server.overworld(), master, tier)
                                    && machine.tankMb() == TANK_MB.get(tier)
                                    && machine.getFluidTank().getCapacity(0) == TANK_MB.get(tier)
                                    && machine.ticksLeft() == RUN_TICKS.get(tier),
                            "The machine at "
                                    + master
                                    + " has "
                                    + machine.tankMb()
                                    + " mB and "
                                    + machine.ticksLeft()
                                    + " ticks per run at tier "
                                    + tier);
                });
        scene.context.waitFor(client -> hasTier(client.level, master, tier));
    }

    private static boolean hasTier(BlockGetter level, BlockPos master, int tier) {
        return level.getBlockEntity(master) instanceof ProcessorBlockEntity machine
                && machine.tier(ProcessorMachine.TANK_UPGRADE) == tier
                && machine.tier(ProcessorMachine.CHIP_UPGRADE) == tier;
    }

    private static void captureRow(ProcessorScene scene, double cameraX, String picture) {
        scene.scene.view(cameraX, -60, ROW_MIDDLE_Z, 4.0, -59.0, ROW_MIDDLE_Z);
        scene.context.runOnClient(client -> {
            for (int index = 0; index < ROW.size(); index++) {
                ProcessorScene.requireInView(client, ROW.get(index));
                require(
                        hasTier(client.level, ROW.get(index), Math.min(index, TIERS - 1))
                                && ProcessorScene.machine(client.level, ROW.get(index)).isPowered(),
                        "Machine " + (index + 1) + " has wrong tanks or no power in " + picture);
            }
        });
        scene.capture(picture);
    }
}
