package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.client.screen.GeneratorScreen;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.4c P16 (Tasks 19 to 21, D243). A survival player crafts Gold Power Conduits at a crafting
 * table, fuels a Basic Generator through its screen, loads two Fossil Processors through their
 * screens and swaps a line of placed Power Conduits for Gold Power Conduits with right-clicks.
 *
 * <p>The layout: the generator, a line of {@value #LINE} Power Conduits east of it, Processor 1 at
 * the line's east end (it touches only the last conduit) and Processor 2 against the generator's
 * west side (no conduit between them).
 *
 * <p>Code checks:
 *
 * <ul>
 *   <li>The craft: 8 Power Conduits around 1 gold ingot, placed one by one with the mouse, give 8
 *       Gold Power Conduits, which the player takes from the result slot; the grid is empty after.
 *   <li>Processor 1 alone at work: the generator's hover box says "Line loss 5 %" and "Load: L /
 *       200 FE/t". The test works L out from its own layout: the loss of the line is the count of
 *       conduits times {@code power.conduit_loss.copper}; the price of Processor 1's rated draw
 *       {@code d} is {@code d x 10000 / (10000 - loss)} in hundredths of an FE, rounded up; L is
 *       the price in whole FE, rounded up.
 *   <li>Processor 2 at work too: the load rises by exactly Processor 2's rated draw (it pays no
 *       loss).
 *   <li>The swap: the test gives the player {@value #LINE} Gold Power Conduits; a right-click on
 *       each conduit of the line with one in the hand replaces it in place. After the line, {@value
 *       #LINE} Power Conduits are back in the inventory and no Gold Power Conduit is left; every
 *       block of the line is a Gold Power Conduit; both Processors still have power.
 *   <li>Processor 2's fossil taken out through its screen, Processor 1 alone at work on the gold
 *       line: the hover box says "Line loss 2 %" and the load is the gold line's price.
 * </ul>
 *
 * <p>Pictures:
 *
 * <ul>
 *   <li>{@code f14c_p16_conduits.png}: the first two conduits of the line from close by, after the
 *       first swap: a Gold Power Conduit (gold block texture) beside a Power Conduit (copper
 *       texture), both thin cables of one shape.
 *   <li>{@code f14c_p16_line_loss.png}: the generator under the crosshair, its hover box with
 *       "Load: L / 200 FE/t" and the line "Line loss 5 %" under it.
 * </ul>
 */
public final class ConduitTiersClientGameTest implements FabricClientGameTest {
    private static final int LINE = 20;
    private static final BlockPos GENERATOR = new BlockPos(8, -60, 0);
    private static final BlockPos FIRST_CONDUIT = GENERATOR.east();

    /** Processor 1's master: its cells reach west, so its west column touches the last conduit. */
    private static final BlockPos FAR = GENERATOR.east(LINE + 2);

    /** Processor 2's master: its east column touches the generator's west side. */
    private static final BlockPos NEAR = GENERATOR.west();

    private static final BlockPos TABLE = new BlockPos(8, -60, -8);
    private static final int EMPTY_HOTBAR = 8;
    private static final int GRID_CENTRE = 5;
    private static final int RESULT_SLOT = 0;
    private static final int RECIPE_COUNT = 8;
    private static final int COAL = 16;
    private static final int FUEL_SLOT = 0;
    private static final int HOVER_TIMEOUT_TICKS = 200;
    private static final long HUNDREDTHS = 100L;
    private static final long WHOLE = 10_000L;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            ProcessorPlayer processors = new ProcessorPlayer(input, scene);
            Scene power = scene.scene;
            scene.command("fill -4 -61 -12 34 -61 6 minecraft:smooth_stone");
            scene.command("time set noon");
            power.place(TABLE, Blocks.CRAFTING_TABLE);
            power.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
            power.line(FIRST_CONDUIT, LINE);
            scene.place(FAR);
            scene.place(NEAR);
            input.gameMode(GameType.SURVIVAL);

            craftGoldConduits(input, scene);
            fuel(input, scene);
            processors.load(FAR, EMPTY_HOTBAR, ProcessorPlayer.fossil(), true);
            int farDraw = awaitWork(input, FAR);
            long copperLoss = (long) LINE * NublarConfig.copperConduitLoss();
            long farPrice = price(farDraw, copperLoss);
            int percent = lossPercent(farPrice, farDraw);
            requireHover(input, load(farPrice), percent);
            ClientGameTestScreenshots.capture(context, "f14c_p16_line_loss");

            processors.load(NEAR, EMPTY_HOTBAR, ProcessorPlayer.fossil(), true);
            int nearDraw = awaitWork(input, NEAR);
            long bothPrice = farPrice + nearDraw * HUNDREDTHS;
            require(
                    load(bothPrice) == load(farPrice) + nearDraw,
                    "The test's own sums disagree: " + bothPrice + " and " + farPrice);
            requireHover(input, load(bothPrice), lossPercent(bothPrice, farDraw + nearDraw));

            swapLine(input);
            requirePowered(input, FAR);
            requirePowered(input, NEAR);

            processors.takeFossil(NEAR, EMPTY_HOTBAR);
            input.closeScreen();
            input.world
                    .getServer()
                    .waitFor(
                            server -> !ProcessorScene.machine(server.overworld(), NEAR).isActive(),
                            40);
            long goldLoss = (long) LINE * NublarConfig.goldConduitLoss();
            long goldPrice = price(farDraw, goldLoss);
            requireHover(input, load(goldPrice), lossPercent(goldPrice, farDraw));
        }
    }

    /** Crafts 8 Gold Power Conduits at the table with the mouse and keeps them. */
    private static void craftGoldConduits(PlayerInput input, ProcessorScene scene) {
        Item copper = BlockInit.POWER_CONDUIT.get().asItem();
        Item gold = BlockInit.GOLD_POWER_CONDUIT.get().asItem();
        input.give(
                Map.of(0, new ItemStack(copper, RECIPE_COUNT), 1, new ItemStack(Items.GOLD_INGOT)));
        input.select(EMPTY_HOTBAR);
        input.useOn(Vec3.atBottomCenterOf(TABLE).add(0, 0, -3), TABLE, Direction.NORTH);
        input.context.waitForScreen(CraftingScreen.class);
        scene.parkMouse();
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(0));
        for (int cell = 1; cell <= 9; cell++) {
            if (cell != GRID_CENTRE) {
                scene.pointAtSlot(Panel.CRAFTING, cell);
                input.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                input.sync();
            }
        }
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(1));
        scene.clickSlot(Panel.CRAFTING, GRID_CENTRE);
        input.context.waitFor(
                client -> client.player.containerMenu.getSlot(RESULT_SLOT).getItem().is(gold));
        scene.clickSlot(Panel.CRAFTING, RESULT_SLOT);
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(2));
        input.world
                .getServer()
                .runOnServer(server -> {
                    var menu = input.player().containerMenu;
                    for (int cell = 1; cell <= 9; cell++) {
                        require(
                                !menu.getSlot(cell).hasItem(),
                                "Grid cell " + cell + " is not empty");
                    }
                    require(
                            menu.getCarried().isEmpty(),
                            "The pointer still holds " + menu.getCarried());
                });
        input.closeScreen();
        int crafted = input.count(stack -> stack.is(gold));
        int left = input.count(stack -> stack.is(copper) || stack.is(Items.GOLD_INGOT));
        require(
                crafted == RECIPE_COUNT && left == 0,
                "The craft gave "
                        + crafted
                        + " Gold Power Conduits and left "
                        + left
                        + " ingredients");
    }

    /** Opens the generator with an empty hand and moves coal into its fuel slot. */
    private static void fuel(PlayerInput input, ProcessorScene scene) {
        input.give(Map.of(ProcessorPlayer.FOSSIL_INDEX, new ItemStack(Items.COAL, COAL)));
        input.select(EMPTY_HOTBAR);
        input.useOn(Vec3.atBottomCenterOf(GENERATOR).add(0, 0, -3), GENERATOR, Direction.NORTH);
        input.context.waitForScreen(GeneratorScreen.class);
        input.clickSlot(
                input.inventorySlot(ProcessorPlayer.FOSSIL_INDEX), GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.clickSlot(FUEL_SLOT, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        input.closeScreen();
        input.world
                .getServer()
                .runOnServer(server -> {
                    GeneratorBlockEntity generator =
                            GeneratorLookClientGameTest.generator(server.overworld(), GENERATOR);
                    require(generator.hasFuel(), "The clicks put no coal in the generator");
                });
    }

    /** Waits until the Processor works on the server; returns its rated draw. */
    private static int awaitWork(PlayerInput input, BlockPos master) {
        input.world
                .getServer()
                .waitFor(
                        server -> {
                            var machine = ProcessorScene.machine(server.overworld(), master);
                            return machine.isActive() && machine.ratedDrawFePerTick() > 0;
                        },
                        HOVER_TIMEOUT_TICKS);
        return input.world
                .getServer()
                .computeOnServer(server ->
                        ProcessorScene.machine(server.overworld(), master).ratedDrawFePerTick());
    }

    /** Aims at the generator and waits until its hover box shows the load and the loss. */
    private static void requireHover(PlayerInput input, long load, int percent) {
        int supply = NublarConfig.basicOutputFePerTick();
        String loadLine = "Load: " + load + " / " + supply + " FE/t";
        String lossLine = "Line loss " + percent + " %";
        input.aim(Vec3.atBottomCenterOf(GENERATOR).add(0, 0, -3), GENERATOR, Direction.NORTH);
        input.context.waitFor(
                client -> {
                    List<String> lines = GeneratorHoverClientGameTest.hudText(client);
                    return lines.contains(loadLine) && (percent < 1 || lines.contains(lossLine));
                },
                HOVER_TIMEOUT_TICKS);
        input.context.runOnClient(client -> {
            List<String> lines = GeneratorHoverClientGameTest.hudText(client);
            require(
                    percent >= 1 || lines.stream().noneMatch(line -> line.startsWith("Line loss")),
                    "The hover box shows a loss line under 1 %: " + lines);
        });
    }

    /** Swaps each Power Conduit of the line for a Gold Power Conduit with a right-click. */
    private static void swapLine(PlayerInput input) {
        Item copper = BlockInit.POWER_CONDUIT.get().asItem();
        Item gold = BlockInit.GOLD_POWER_CONDUIT.get().asItem();
        input.give(Map.of(0, new ItemStack(gold, LINE)));
        input.select(0);
        for (int index = 0; index < LINE; index++) {
            BlockPos conduit = FIRST_CONDUIT.east(index);
            Vec3 feet = Vec3.atBottomCenterOf(conduit).add(0, 0, -2);
            input.useAt(feet, Vec3.atCenterOf(conduit), hit -> hit.getBlockPos().equals(conduit));
            input.world
                    .getServer()
                    .runOnServer(server ->
                            require(
                                    server.overworld()
                                            .getBlockState(conduit)
                                            .is(BlockInit.GOLD_POWER_CONDUIT.get()),
                                    "The right-click did not swap the conduit at " + conduit));
            if (index == 0) {
                input.stand(
                        new Vec3(FIRST_CONDUIT.getX() + 1.0, -60, FIRST_CONDUIT.getZ() - 1.5),
                        Vec3.atCenterOf(FIRST_CONDUIT).add(0.5, 0, 0));
                input.world.getConnection().waitForChunksRender();
                ClientGameTestScreenshots.capture(input.context, "f14c_p16_conduits");
            }
        }
        int back = input.count(stack -> stack.is(copper));
        int goldLeft = input.count(stack -> stack.is(gold));
        require(
                back == LINE && goldLeft == 0,
                "After the swaps the inventory holds "
                        + back
                        + " Power Conduits and "
                        + goldLeft
                        + " Gold Power Conduits");
    }

    private static void requirePowered(PlayerInput input, BlockPos master) {
        input.world
                .getServer()
                .waitFor(
                        server -> ProcessorScene.machine(server.overworld(), master).isPowered(),
                        40);
    }

    /** The price of a draw at a loss, in hundredths of an FE, rounded up (Task 21's rule). */
    private static long price(int draw, long loss) {
        long numerator = draw * HUNDREDTHS * WHOLE;
        long denominator = WHOLE - loss;
        return (numerator + denominator - 1) / denominator;
    }

    /** The load line's value: the price in whole FE, rounded up. */
    private static long load(long priceHundredths) {
        return (priceHundredths + HUNDREDTHS - 1) / HUNDREDTHS;
    }

    /** The lost share of the price as a whole percent, rounded half up. */
    private static int lossPercent(long priceHundredths, int draw) {
        long lost = priceHundredths - draw * HUNDREDTHS;
        return (int) ((lost * 200 + priceHundredths) / (2 * priceHundredths));
    }
}
