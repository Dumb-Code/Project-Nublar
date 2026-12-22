package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.7 P4. The dyes of the Fossil Processor and the Basic Generator, the colour of a Sequencer from
 * an older world, and the crafts of the Egg Printer's parts.
 *
 * <p>What to look for:
 *
 * <ul>
 *   <li>{@code f17_p04_sheet_processor} and {@code f17_p04_sheet_generator}: the approved sheet on
 *       the left, the game on the right in the same places. Only the cap and the feet of the
 *       Processor and only the frame of the generator take the colour; the logo, the hazard
 *       stripes, the screens and the yellow bars do not. The "PN" logo is on the left side.
 *   <li>{@code f17_p04_generator_inventory} and {@code _hand}: the item of the Basic Generator is
 *       black and grey as before, beside the red generator in the world.
 *   <li>{@code f17_p04_old_sequencer}: a red Sequencer. Its save has the colour where the version
 *       before this package wrote it.
 *   <li>{@code f17_p04_craft_<item>}: the six crafts of the Egg Printer. The needle's three items
 *       stand in the middle column. The Cracked Artificial Egg gives 3 bone meal.
 * </ul>
 *
 * <p>Code checks: each dye that a creative player uses on the machine reaches the client's colours;
 * the generator's item draws no dye mask; the old Sequencer keeps red after its load and after a
 * save and a new start of the world; each craft takes its items and gives its result with its
 * count, and a grid with one wrong item gives nothing.
 */
public final class MachineDyesAndPrinterCraftsClientGameTest implements FabricClientGameTest {
    private static final String PROCESSOR_SHEET = "2026-12-08-dyes-fossil-processor.png";
    private static final String GENERATOR_SHEET = "2026-12-08-dyes-basic-generator.png";

    /**
     * The view of the two approved sheets: from the viewer's left and from above, so that the side
     * with the "PN" logo of the Processor shows. The Egg Printer's sheets show the other side.
     */
    private static final Vec3 SHEET_VIEW = new Vec3(0.52, 0.42, -0.74);

    private static final AABB PROCESSOR_BOX = new AABB(-1, 0, 0, 1, 3, 2).move(MASTER);
    private static final AABB GENERATOR_BOX = new AABB(0, 0, 0, 1, 1, 1).move(MASTER);
    private static final Vec3 STAND = Vec3.atBottomCenterOf(MASTER).add(0, 0, -3);

    /** The item in the hand and, behind it, the dyed generator in the world. */
    private static final Vec3 HAND_STAND = Vec3.atBottomCenterOf(MASTER).add(-1, 0, -2.5);

    private static final int SYNC_TIMEOUT_TICKS = 100;

    /** The hand comes up again after a change of its item. */
    private static final int HAND_TICKS = 15;

    private static final int GRID_WIDTH = 3;
    private static final int FIRST_STORAGE_SLOT = 9;
    private static final char NOTHING = '.';

    /** The Egg Printer's base with an iron ingot in the place of the dropper. */
    private static final String WRONG_BASE = "IIIUUU...";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        showDyes(context);
        showOldSequencer(context);
        craftParts(context);
    }

    private static void showDyes(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            scene.input.command("gamerule minecraft:advance_time false");
            try (Restore _ = scene.processor.window(EggPrinterScene.SHEET_WINDOW);
                    Restore _ = scene.narrowView();
                    Restore _ = scene.processor.hideReadouts()) {
                scene.processor.place(MASTER);
                scene.processor.powerUp(MASTER);
                showSheet(
                        scene,
                        "processor",
                        PROCESSOR_SHEET,
                        PROCESSOR_BOX,
                        entity ->
                                entity instanceof ProcessorBlockEntity processor
                                        && processor.dye().isNone());

                world.getServer()
                        .runOnServer(server -> server.overworld().destroyBlock(MASTER, false));
                context.waitFor(client -> client.level.getBlockEntity(MASTER) == null);
                scene.processor.scene.place(MASTER, BlockInit.BASIC_GENERATOR.get());
                showSheet(
                        scene,
                        "generator",
                        GENERATOR_SHEET,
                        GENERATOR_BOX,
                        entity ->
                                entity instanceof GeneratorBlockEntity generator
                                        && generator.dye().isNone());
            }
            try (Restore _ = scene.processor.hideReadouts()) {
                showGeneratorItem(scene);
            }
        }
    }

    /** Dyes the machine at the master cell with each colour in turn and saves its sheet. */
    private static void showSheet(
            EggScene scene,
            String machine,
            String approved,
            AABB box,
            Predicate<BlockEntity> undyed) {
        scene.context.waitFor(
                client -> undyed.test(client.level.getBlockEntity(MASTER)), SYNC_TIMEOUT_TICKS);
        List<Path> pictures = new ArrayList<>();
        for (DyeColor colour : PictureSheet.DYE_ORDER) {
            if (colour != null) {
                dye(scene, colour);
            }
            scene.input.gameMode(GameType.SPECTATOR);
            scene.context.waitTicks(2);
            scene.look(box, SHEET_VIEW);
            pictures.add(scene.picture("f17_p04_" + machine + "_" + PictureSheet.dyeName(colour)));
        }
        PictureSheet.dyes(approved, "f17_p04_sheet_" + machine, pictures);
    }

    /** Uses one dye on the master's front and waits until the client tints the block with it. */
    private static void dye(EggScene scene, DyeColor colour) {
        Fixture fixture = scene.processor.scene.machines;
        scene.input.stand(STAND, Vec3.atCenterOf(MASTER));
        scene.input.gameMode(GameType.CREATIVE);
        fixture.hold(new ItemStack(Items.DYE.pick(colour)));
        fixture.use(MASTER, Direction.NORTH);
        fixture.hold(ItemStack.EMPTY);
        scene.context.waitFor(
                client -> MachineDyeCache.client().dye(MASTER).body() == colour,
                SYNC_TIMEOUT_TICKS);
    }

    /** Shows the generator's item in the inventory and in the hand, beside a dyed generator. */
    private static void showGeneratorItem(EggScene scene) {
        dye(scene, DyeColor.RED);
        ItemStack generator = new ItemStack(BlockInit.BASIC_GENERATOR.get());
        scene.context.runOnClient(client -> {
            for (ItemDisplayContext place :
                    List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
                Set<Identifier> sprites = ItemQuads.sprites(ItemQuads.of(client, generator, place));
                require(
                        sprites.stream().noneMatch(sprite -> sprite.getPath().contains("dye")),
                        "The Basic Generator's item draws a dye mask in " + place + ": " + sprites);
            }
        });
        scene.input.give(Map.of(0, generator, FIRST_STORAGE_SLOT, generator));
        scene.input.select(0);
        scene.input.stand(HAND_STAND, Vec3.atCenterOf(MASTER));
        scene.world.getConnection().waitForChunksRender();
        scene.context.waitTicks(HAND_TICKS);
        scene.processor.capture("f17_p04_generator_hand");
        scene.input.gameMode(GameType.SURVIVAL);
        scene.input.openInventory();
        scene.input.parkMouse();
        scene.processor.capture("f17_p04_generator_inventory");
        scene.input.closeScreen();
    }

    /**
     * Loads a Sequencer from the save of the version before this package, which has its colour at
     * the root of the save and no compound of the mod, then saves the world and opens it again.
     */
    private static void showOldSequencer(ClientGameTestContext context) {
        TestWorldSave save;
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            world.getServer()
                    .runOnServer(server -> {
                        ServerLevel level = server.overworld();
                        SequencerBlockEntity placed =
                                MachineChainClientGameTest.placeSequencer(level, MASTER);
                        loadOldSave(level, placed);
                    });
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            awaitRed(scene);
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            world.getConnection().waitForChunksRender();
            ProcessorScene scene = new ProcessorScene(context, world);
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            awaitRed(scene);
            try (Restore _ = scene.hideReadouts()) {
                scene.scene.view(7.4, -60, -2.6, 4, -59.4, 1);
                scene.capture("f17_p04_old_sequencer");
            }
        }
    }

    private static void loadOldSave(ServerLevel level, SequencerBlockEntity sequencer) {
        var registries = level.registryAccess();
        CompoundTag saved = sequencer.saveWithFullMetadata(registries);
        saved.remove(Constants.MODID);
        saved.putString("dye_color", DyeColor.RED.getName());
        BlockEntity loaded =
                BlockEntity.loadStatic(MASTER, level.getBlockState(MASTER), saved, registries);
        require(
                loaded instanceof SequencerBlockEntity old && old.dye().body() == DyeColor.RED,
                "The old save lost its colour: " + loaded);
        level.setBlockEntity(loaded);
        loaded.setChanged();
        level.sendBlockUpdated(
                MASTER, loaded.getBlockState(), loaded.getBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void awaitRed(ProcessorScene scene) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                server.overworld().getBlockEntity(MASTER)
                                                instanceof SequencerBlockEntity sequencer
                                        && sequencer.dye().body() == DyeColor.RED,
                                "The server's Sequencer is not red"));
        scene.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                                && machine.dye().body() == DyeColor.RED
                                && MachineDyeCache.client().dye(MASTER).body() == DyeColor.RED,
                SYNC_TIMEOUT_TICKS);
        scene.context.waitTicks(2);
        scene.world.getConnection().waitForChunksRender();
    }

    private static void craftParts(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.scene.place(MASTER, Blocks.CRAFTING_TABLE);
            scene.scene.machines.view(4.5, -60, -2.5, 0.5);
            scene.command("gamemode survival @p");
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
            recipes().forEach(recipe -> craft(scene, recipe));
            refuseWrongItem(scene);
        }
    }

    private static List<Recipe> recipes() {
        return List.of(
                new Recipe("egg_printer_base", "IXIUUU...", part(EggPrinterMachine.BASE), 1),
                new Recipe("egg_printer_needle", ".O..R..I.", part(EggPrinterMachine.NEEDLE), 1),
                new Recipe(
                        "egg_printer_platform", "UUUIPI...", part(EggPrinterMachine.PLATFORM), 1),
                new Recipe("egg_printer_body", "QQQU.UIRI", part(EggPrinterMachine.BODY), 1),
                new Recipe("leveling_sensor", ".A.CRC.O.", ItemInit.LEVELING_SENSOR.get(), 1),
                new Recipe("bone_meal", "E........", Items.BONE_MEAL, 3));
    }

    private static Item part(int index) {
        return BlockInit.EGG_PRINTER.partItems().get(index).get();
    }

    private static ItemStack ingredient(char letter) {
        Item item =
                switch (letter) {
                    case 'I' -> Items.IRON_INGOT;
                    case 'X' -> Items.DROPPER;
                    case 'U' -> Items.QUARTZ_SLAB;
                    case 'O' -> Items.GOLD_INGOT;
                    case 'R' -> Items.REDSTONE;
                    case 'P' -> Items.PISTON;
                    case 'Q' -> Items.GLASS_PANE;
                    case 'A' -> Items.QUARTZ;
                    case 'C' -> Items.COPPER_INGOT;
                    case 'E' -> ItemInit.CRACKED_ARTIFICIAL_EGG.get();
                    default -> throw new IllegalArgumentException("No item for " + letter);
                };
        return new ItemStack(item);
    }

    /** Lays the grid from the inventory with the mouse at the opened crafting table. */
    private static void layGrid(ProcessorScene scene, String grid) {
        Map<Integer, ItemStack> ingredients = new HashMap<>();
        for (int cell = 0; cell < GRID_WIDTH * GRID_WIDTH; cell++) {
            if (grid.charAt(cell) != NOTHING) {
                ingredients.put(FIRST_STORAGE_SLOT + cell, ingredient(grid.charAt(cell)));
            }
        }
        scene.give(ingredients);
        scene.scene.machines.use(MASTER, Direction.NORTH);
        scene.context.waitForScreen(CraftingScreen.class);
        for (int storage : ingredients.keySet()) {
            int cell = storage - FIRST_STORAGE_SLOT;
            int gridSlot =
                    scene.context.computeOnClient(
                            client -> menu(client).getInputGridSlots().get(cell).index);
            scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(storage));
            scene.clickSlot(Panel.CRAFTING, gridSlot);
        }
        scene.parkMouse();
    }

    private static void craft(ProcessorScene scene, Recipe recipe) {
        layGrid(scene, recipe.grid());
        scene.context.waitFor(client -> menu(client).getResultSlot().hasItem(), SYNC_TIMEOUT_TICKS);
        scene.context.runOnClient(
                client -> requireResult(menu(client).getResultSlot().getItem(), recipe));
        scene.capture("f17_p04_craft_" + recipe.name());

        int resultSlot =
                scene.context.computeOnClient(client -> menu(client).getResultSlot().index);
        scene.clickSlot(Panel.CRAFTING, resultSlot);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    var player = scene.world.getConnection().getServerPlayer();
                    requireResult(player.containerMenu.getCarried(), recipe);
                    require(
                            player.gameMode() == GameType.SURVIVAL
                                    && player.containerMenu instanceof CraftingMenu menu
                                    && menu.getInputGridSlots().stream()
                                            .noneMatch(slot -> slot.hasItem())
                                    && player.getInventory().isEmpty(),
                            "Crafting " + recipe.name() + " did not take every ingredient");
                });
        scene.clickSlot(Panel.CRAFTING, scene.inventorySlot(FIRST_STORAGE_SLOT));
        scene.close();
    }

    private static void requireResult(ItemStack stack, Recipe recipe) {
        require(
                stack.is(recipe.result()) && stack.getCount() == recipe.count(),
                recipe.name() + " gives " + stack + ", not " + recipe.count());
    }

    private static void refuseWrongItem(ProcessorScene scene) {
        layGrid(scene, WRONG_BASE);
        scene.scene.machines.sync();
        scene.context.runOnClient(client -> {
            CraftingMenu menu = menu(client);
            require(
                    menu.getInputGridSlots().stream().filter(slot -> slot.hasItem()).count()
                            == WRONG_BASE.chars().filter(letter -> letter != NOTHING).count(),
                    "The wrong grid is not complete");
            require(
                    !menu.getResultSlot().hasItem(),
                    "A grid with a wrong item gives " + menu.getResultSlot().getItem());
        });
        scene.capture("f17_p04_craft_wrong_item");
        scene.close();
    }

    private static CraftingMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof CraftingScreen,
                "The crafting table screen is closed");
        return ((CraftingScreen) client.gui.screen()).getMenu();
    }

    /**
     * One craft.
     *
     * @param name the end of the picture's name
     * @param grid the nine places from the top left, each a letter or a dot for an empty one
     * @param result the crafted item
     * @param count how many of it one craft gives
     */
    private record Recipe(String name, String grid, Item result, int count) {}
}
