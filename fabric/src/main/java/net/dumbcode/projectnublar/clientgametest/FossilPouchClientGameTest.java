package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.screen.FossilPouchScreen;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Plays the fossil pouch as a survival player in a flat world, for the four "Pouch" acceptance
 * lines (40 mined fossils go into the pouch and merge; a click puts a fossil or amber in and
 * refuses any other item; use on a Fossil Processor fills its input; a full pouch sends the rest
 * to the inventory), the bundle-style clicks (G9, Q6) and the Art row "Fossil pouch item".
 *
 * <p>Played through the client: the hotbar key that selects the pouch, using the pouch, every
 * inventory click (sent with the client game mode, as a mouse click on a slot sends it) and the
 * use on the Processor. <b>Staged on the server thread:</b> the mining progress (the server game
 * mode breaks each ore as a finished mining action does, with the diamond pickaxe in the hand,
 * through the ore's loot table), the walk to each drop (a teleport onto it), building the
 * Processor and filling the pouch for the full-pouch step.
 *
 * <p>Code checks: after 40 breaks (25 Common T. rex skull ores, then 15 Pristine Velociraptor
 * neck ores) the pouch holds exactly one stack of 25 and one of 15 and the rest of the inventory
 * is unchanged; in the open pouch screen a fossil and an amber click go in and a stick stays on
 * the cursor; in the inventory a fossil clicked on the pouch goes in and a right click on the
 * pouch puts its last stack on the cursor; using the pouch on the Processor opens no screen and
 * moves the first fossil kind into the input with no item lost; with all 27 slots at 64 the next
 * mined fossil lands in the inventory; the pouch item model draws {@code item/fossil_pouch}.
 *
 * <ul>
 * <li>{@code f1_1_pouch_screen.png} shows the Fossil Pouch screen: two leather-coloured trays,
 * the top one titled "Fossil Pouch" with three rows of nine slots, the bottom one the player
 * inventory. The first pouch row holds, left to right, a T. rex skull bone with 25, a neck bone
 * with 15, a neck bone with 4 and an orange amber piece with 2. The rest of the pouch is empty.
 * The cursor holds nothing.</li>
 * <li>{@code f1_1_inventory_pouch_sprite.png} shows the vanilla survival inventory. The hotbar
 * (bottom row) holds, left to right, a diamond pickaxe, the fossil pouch (a 16 by 16 sage,
 * grey-green pouch with a brown strap and a tan mark: the lead's pick Pouch D, not the vanilla
 * bundle), a stick, leather and a vanilla bundle. The pouch
 * sprite sits at the same size and style as the vanilla items beside it and shows no magenta and
 * black missing texture.</li>
 * </ul>
 *
 * <p>Golden templates (round 2, both judges passed): after its picture, the pouch screen compares
 * its upper part (title and pouch slots) and its lower part (inventory and hotbar) with
 * {@code templates/f1_1_pouch_screen_pouch} and {@code f1_1_pouch_screen_inventory}. The world
 * around the screen is left out. The inventory picture shows the player model and the world and
 * stays with the judges.
 */
public final class FossilPouchClientGameTest implements FabricClientGameTest {
    /** 40 mined fossils, split as in the plan's GameTest thePouchCollectsPickedUpFossils. */
    private static final int SKULL_BREAKS = 25;
    private static final int NECK_BREAKS = 15;
    private static final int PICKAXE_SLOT = 0;
    private static final int POUCH_SLOT = 1;
    private static final int STICK_SLOT = 2;
    private static final int LEATHER_SLOT = 3;
    private static final int BUNDLE_SLOT = 4;
    private static final int SCREEN_FOSSIL_SLOT = 9;
    private static final int SCREEN_AMBER_SLOT = 10;
    private static final int CLICK_FOSSIL_SLOT = 11;
    private static final int SCREEN_FOSSILS = 4;
    private static final int SCREEN_AMBER = 2;
    private static final int CLICK_FOSSILS = 3;
    private static final int LEFT_BUTTON = 0;
    private static final int RIGHT_BUTTON = 1;
    private static final int FULL_STACK = 64;
    // GUESS: 100 ticks (5 s) for a drop to be picked up; the pickup delay of a mined drop is
    // 10 ticks, so the rest is margin for a slow machine.
    private static final int PICKUP_TIMEOUT_TICKS = 100;
    private static final BlockPos STAND = new BlockPos(0, -60, 0);
    private static final BlockPos ORE = new BlockPos(0, -60, 1);
    private static final BlockPos PROCESSOR = new BlockPos(0, -60, 4);
    private static final Identifier TYRANNOSAURUS = Constants.modLoc("tyrannosaurus_rex");
    private static final Identifier VELOCIRAPTOR = Constants.modLoc("velociraptor");
    private static final Identifier POUCH_SPRITE = Constants.modLoc("item/fossil_pouch");
    /** The window size of the round-2 pictures the golden templates were cut from. */
    private static final int TEMPLATE_WINDOW_WIDTH = 854;
    private static final int TEMPLATE_WINDOW_HEIGHT = 480;
    private static final Template POUCH_PART =
            new Template("f1_1_pouch_screen_pouch", 252, 64, 348, 152);
    private static final Template INVENTORY_PART =
            new Template("f1_1_pouch_screen_inventory", 254, 218, 344, 192);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(FossilPouchClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(FossilPouchClientGameTest::configureSurvival)
                .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("difficulty peaceful");
            world.getServer().runCommand("time set noon");
            List<ItemStack> start = world.getServer().computeOnServer(
                    server -> fillInventory(world.getConnection().getServerPlayer()));
            standAtStart(world);

            selectSlot(context, world, PICKAXE_SLOT);
            mineForty(world, start);
            selectSlot(context, world, POUCH_SLOT);
            useScreen(context, world);
            useBundleClicks(context, world);
            fillProcessor(context, world);
            selectSlot(context, world, PICKAXE_SLOT);
            overflowFullPouch(world);
        }
    }

    private static void configureSurvival(WorldCreationUiState settings) {
        settings.setGameMode(SelectedGameMode.SURVIVAL);
        settings.setAllowCommands(true);
        settings.getGameRules().set(GameRules.SEND_COMMAND_FEEDBACK, false, null);
    }

    private static ItemStack skull(int count) {
        return FossilItem.create(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON,
                BiomeGroup.DESERT).copyWithCount(count);
    }

    private static ItemStack neck(int count) {
        return FossilItem.create(VELOCIRAPTOR, FossilPiece.NECK, Quality.PRISTINE,
                BiomeGroup.DESERT).copyWithCount(count);
    }

    private static List<ItemStack> fillInventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        inventory.setItem(PICKAXE_SLOT, new ItemStack(Items.DIAMOND_PICKAXE));
        inventory.setItem(POUCH_SLOT, new ItemStack(ItemInit.FOSSIL_POUCH.get()));
        inventory.setItem(STICK_SLOT, new ItemStack(Items.STICK));
        inventory.setItem(LEATHER_SLOT, new ItemStack(Items.LEATHER));
        inventory.setItem(BUNDLE_SLOT, new ItemStack(Items.BUNDLE));
        inventory.setItem(SCREEN_FOSSIL_SLOT, FossilItem.create(TYRANNOSAURUS, FossilPiece.NECK,
                Quality.PRISTINE, BiomeGroup.DESERT).copyWithCount(SCREEN_FOSSILS));
        inventory.setItem(SCREEN_AMBER_SLOT, AmberItem.create(DepthBand.CRETACEOUS,
                BiomeGroup.DESERT).copyWithCount(SCREEN_AMBER));
        inventory.setItem(CLICK_FOSSIL_SLOT, FossilItem.create(VELOCIRAPTOR,
                FossilPiece.VELOCIRAPTOR_SKULL, Quality.COMMON, BiomeGroup.DESERT)
                .copyWithCount(CLICK_FOSSILS));
        return snapshot(inventory);
    }

    private static List<ItemStack> snapshot(Inventory inventory) {
        List<ItemStack> copy = new ArrayList<>(inventory.getContainerSize());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            copy.add(inventory.getItem(slot).copy());
        }
        return copy;
    }

    private static void standAtStart(TestSingleplayerContext world) {
        world.getServer().runCommand("tp @p 0.5 -60 0.5 facing 0.5 -59.5 4.5");
        world.getConnection().waitForClientboundPackets();
    }

    /** Presses the hotbar key of this slot, as a player selects it. */
    private static void selectSlot(ClientGameTestContext context, TestSingleplayerContext world,
                                   int slot) {
        context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
        context.waitTicks(2);
        world.getConnection().waitForServerboundPackets();
        int selected = world.getServer().computeOnServer(server -> world.getConnection()
                .getServerPlayer().getInventory().getSelectedSlot());
        require(selected == slot, "The hotbar key of slot " + slot + " selected " + selected);
    }

    // --- 40 mined fossils go into the pouch and merge -------------------------------------

    private static void mineForty(TestSingleplayerContext world, List<ItemStack> start) {
        // The pickaxe mines; the pouch waits in its hotbar slot, as a player carries it.
        BlockState skullOre = ore(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON);
        BlockState neckOre = ore(VELOCIRAPTOR, FossilPiece.NECK, Quality.PRISTINE);
        for (int i = 0; i < SKULL_BREAKS + NECK_BREAKS; i++) {
            mineAndCollect(world, i < SKULL_BREAKS ? skullOre : neckOre);
        }
        world.getServer().runOnServer(server -> {
            Inventory inventory = world.getConnection().getServerPlayer().getInventory();
            requirePouch(inventory, List.of(skull(SKULL_BREAKS), neck(NECK_BREAKS)),
                    "after 40 mined fossils");
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (slot != POUCH_SLOT && slot != PICKAXE_SLOT) {
                    require(ItemStack.matches(inventory.getItem(slot), start.get(slot)),
                            "Inventory slot " + slot + " changed while mining: "
                                    + inventory.getItem(slot));
                }
            }
        });
    }

    private static BlockState ore(Identifier species, FossilPiece piece, Quality quality) {
        BlockState state = FossilBlocks.state(species, FossilBase.STONE, piece.getSerializedName(),
                quality, BiomeGroup.DESERT);
        require(state != null, "No stone ore for " + species + " " + piece);
        return state;
    }

    private static void mineAndCollect(TestSingleplayerContext world, BlockState ore) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            ServerPlayer player = world.getConnection().getServerPlayer();
            require(player.getMainHandItem().is(Items.DIAMOND_PICKAXE),
                    "The miner does not hold the pickaxe");
            level.setBlock(ORE, ore, Block.UPDATE_ALL);
            require(player.gameMode.destroyBlock(ORE) && level.getBlockState(ORE).isAir(),
                    "The survival player could not break " + ore);
        });
        // Walk onto the drop, as a player picks it up.
        world.getServer().runCommand("execute as @p at @s run tp @s"
                + " @e[type=minecraft:item,sort=nearest,limit=1]");
        world.getServer().waitFor(server -> !hasDrops(server.overworld()), PICKUP_TIMEOUT_TICKS);
        standAtStart(world);
    }

    private static boolean hasDrops(ServerLevel level) {
        return !level.getEntities(EntityTypes.ITEM, new AABB(ORE).inflate(4D), Entity::isAlive)
                .isEmpty();
    }

    // --- A click in the open pouch screen puts a fossil or amber in, never a stick ---------

    private static void useScreen(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.gameMode.useItem(client.player,
                InteractionHand.MAIN_HAND));
        world.getConnection().waitForServerboundPackets();
        context.waitForScreen(FossilPouchScreen.class);
        world.getConnection().waitForClientboundPackets();
        world.getServer().runOnServer(server -> {
            AbstractContainerMenu menu = world.getConnection().getServerPlayer().containerMenu;
            require(menu instanceof FossilPouchMenu pouchMenu
                            && pouchMenu.pouchSlot() == POUCH_SLOT,
                    "Using the pouch did not open its menu: " + menu);
        });

        clickInventory(context, world, SCREEN_FOSSIL_SLOT, LEFT_BUTTON);
        clickPouchSlot(context, world, 2);
        clickInventory(context, world, SCREEN_AMBER_SLOT, LEFT_BUTTON);
        clickPouchSlot(context, world, 3);
        List<ItemStack> expected = List.of(skull(SKULL_BREAKS), neck(NECK_BREAKS),
                screenFossil(), screenAmber());
        world.getServer().runOnServer(server -> {
            ServerPlayer player = world.getConnection().getServerPlayer();
            requirePouch(player.getInventory(), expected, "after the screen clicks");
            require(player.containerMenu.getCarried().isEmpty(),
                    "The cursor kept " + player.containerMenu.getCarried());
        });

        clickInventory(context, world, STICK_SLOT, LEFT_BUTTON);
        clickPouchSlot(context, world, 4);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = world.getConnection().getServerPlayer();
            requirePouch(player.getInventory(), expected, "after a stick click");
            require(player.containerMenu.getCarried().is(Items.STICK),
                    "The refused stick left the cursor: " + player.containerMenu.getCarried());
        });
        clickInventory(context, world, STICK_SLOT, LEFT_BUTTON);
        world.getServer().runOnServer(server -> require(world.getConnection().getServerPlayer()
                .getInventory().getItem(STICK_SLOT).is(Items.STICK), "The stick did not go back"));

        moveCursorAway(context);
        ClientGameTestScreenshots.capture(context, "f1_1_pouch_screen");
        assertTemplate(context, POUCH_PART);
        assertTemplate(context, INVENTORY_PART);
        closeScreen(context, world);
    }

    private static ItemStack screenFossil() {
        return FossilItem.create(TYRANNOSAURUS, FossilPiece.NECK, Quality.PRISTINE,
                BiomeGroup.DESERT).copyWithCount(SCREEN_FOSSILS);
    }

    private static ItemStack screenAmber() {
        return AmberItem.create(DepthBand.CRETACEOUS, BiomeGroup.DESERT)
                .copyWithCount(SCREEN_AMBER);
    }

    private static ItemStack clickFossil() {
        return FossilItem.create(VELOCIRAPTOR, FossilPiece.VELOCIRAPTOR_SKULL, Quality.COMMON,
                BiomeGroup.DESERT).copyWithCount(CLICK_FOSSILS);
    }

    // --- Bundle-style: a fossil clicked on the pouch goes in; a right click takes one out ---

    private static void useBundleClicks(ClientGameTestContext context,
                                        TestSingleplayerContext world) {
        context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
        context.waitForScreen(InventoryScreen.class);
        clickInventory(context, world, CLICK_FOSSIL_SLOT, LEFT_BUTTON);
        clickInventory(context, world, POUCH_SLOT, LEFT_BUTTON);
        List<ItemStack> withClick = List.of(skull(SKULL_BREAKS), neck(NECK_BREAKS),
                screenFossil(), screenAmber(), clickFossil());
        world.getServer().runOnServer(server -> {
            ServerPlayer player = world.getConnection().getServerPlayer();
            requirePouch(player.getInventory(), withClick, "after a fossil click on the pouch");
            require(player.containerMenu.getCarried().isEmpty(),
                    "The fossil stayed on the cursor: " + player.containerMenu.getCarried());
        });

        clickInventory(context, world, POUCH_SLOT, RIGHT_BUTTON);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = world.getConnection().getServerPlayer();
            require(ItemStack.matches(player.containerMenu.getCarried(), clickFossil()),
                    "A right click put " + player.containerMenu.getCarried()
                            + " on the cursor, not the last stack " + clickFossil());
            requirePouch(player.getInventory(), withClick.subList(0, withClick.size() - 1),
                    "after a right click on the pouch");
        });
        clickInventory(context, world, POUCH_SLOT, LEFT_BUTTON);
        world.getServer().runOnServer(server -> requirePouch(world.getConnection()
                .getServerPlayer().getInventory(), withClick, "after the stack went back"));

        context.runOnClient(FossilPouchClientGameTest::checkPouchSprite);
        moveCursorAway(context);
        ClientGameTestScreenshots.capture(context, "f1_1_inventory_pouch_sprite");
        closeScreen(context, world);
    }

    private static void checkPouchSprite(Minecraft client) {
        ItemStack pouch = client.player.getInventory().getItem(POUCH_SLOT);
        require(pouch.is(ItemInit.FOSSIL_POUCH.get()), "The client hotbar lacks the pouch");
        ItemStackRenderState state = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, pouch, ItemDisplayContext.GUI,
                client.level, client.player, 0);
        Material.@Nullable Baked material = state.pickParticleMaterial(RandomSource.create(0L));
        require(material != null, "The pouch has no item model layer");
        Identifier drawn = material.sprite().contents().name();
        require(drawn.equals(POUCH_SPRITE), "The pouch draws " + drawn + ", not " + POUCH_SPRITE);
    }

    // --- Use on a Fossil Processor moves the pouch's fossils into its input -----------------

    private static void fillProcessor(ClientGameTestContext context,
                                      TestSingleplayerContext world) {
        ProcessorBlockEntity processor = world.getServer().computeOnServer(
                server -> placeProcessor(server.overworld()));
        List<ItemStack> before = world.getServer().computeOnServer(server -> FossilPouchItem
                .contents(world.getConnection().getServerPlayer().getInventory()
                        .getItem(POUCH_SLOT)));
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(2);
        Vec3 front = Vec3.atBottomCenterOf(PROCESSOR).add(0D, 0.5D, -0.5D);
        context.runOnClient(client -> client.gameMode.useItemOn(client.player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(front, Direction.NORTH, PROCESSOR, false)));
        world.getConnection().waitForServerboundPackets();
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(2);
        boolean screenOpen = context.computeOnClient(client -> client.gui.screen() != null);
        require(!screenOpen, "Using the pouch on the Processor opened a screen");
        world.getServer().runOnServer(server -> checkProcessorInput(processor, before,
                FossilPouchItem.contents(world.getConnection().getServerPlayer().getInventory()
                        .getItem(POUCH_SLOT))));
    }

    private static ProcessorBlockEntity placeProcessor(ServerLevel level) {
        MultiEntityBlock machine = (MultiEntityBlock) BlockInit.PROCESSOR.get();
        BlockState state = machine.defaultBlockState().setValue(MultiBlock.FACING, Direction.NORTH);
        AABB footprint = machine.getFootprint(PROCESSOR, state);
        for (int row = 0; row < footprint.getYsize(); row++) {
            for (int column = 0; column < footprint.getXsize(); column++) {
                for (int depth = 0; depth < footprint.getZsize(); depth++) {
                    BlockPos pos = PROCESSOR.above(row).relative(Direction.WEST, column)
                            .relative(Direction.SOUTH, depth);
                    level.setBlockAndUpdate(pos, state.setValue(MultiBlock.ROWS, row)
                            .setValue(MultiBlock.COLUMNS, column)
                            .setValue(MultiBlock.DEPTH, depth));
                }
            }
        }
        require(level.getBlockEntity(PROCESSOR) instanceof ProcessorBlockEntity,
                "No Processor at " + PROCESSOR);
        ProcessorBlockEntity processor = (ProcessorBlockEntity) level.getBlockEntity(PROCESSOR);
        require(processor.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty(),
                "The new Processor input is not empty");
        return processor;
    }

    /**
     * The input takes the first fossil kind in slot order, up to its stack limit; every other
     * pouch slot keeps its stack and no item is lost.
     */
    private static void checkProcessorInput(Container processor, List<ItemStack> before,
                                            List<ItemStack> after) {
        ItemStack kind = ItemStack.EMPTY;
        for (ItemStack stack : before) {
            if (stack.is(ItemInit.FOSSIL_ITEM.get())) {
                kind = stack;
                break;
            }
        }
        require(!kind.isEmpty(), "The pouch held no fossil before the Processor use");
        int total = countOf(before, kind);
        int moved = Math.min(total, processor.getMaxStackSize(kind));
        ItemStack input = processor.getItem(ProcessorBlockEntity.SLOT_INPUT);
        require(ItemStack.matches(input, kind.copyWithCount(moved)), "The Processor input holds "
                + input + ", expected " + moved + " of " + kind);
        require(countOf(after, kind) == total - moved, "The pouch kept "
                + countOf(after, kind) + " of " + kind + ", expected " + (total - moved));
        for (int slot = 0; slot < before.size(); slot++) {
            if (!ItemStack.isSameItemSameComponents(before.get(slot), kind)) {
                require(ItemStack.matches(before.get(slot), after.get(slot)), "Pouch slot " + slot
                        + " changed from " + before.get(slot) + " to " + after.get(slot));
            }
        }
    }

    private static int countOf(List<ItemStack> stacks, ItemStack kind) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItemSameComponents(stack, kind)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    // --- A full pouch sends the rest to the inventory ---------------------------------------

    private static void overflowFullPouch(TestSingleplayerContext world) {
        int outsideBefore = world.getServer().computeOnServer(server -> {
            Inventory inventory = world.getConnection().getServerPlayer().getInventory();
            List<ItemStack> full = new ArrayList<>(FossilPouchItem.SLOTS);
            for (int slot = 0; slot < FossilPouchItem.SLOTS; slot++) {
                full.add(skull(FULL_STACK));
            }
            inventory.getItem(POUCH_SLOT).set(DataComponents.CONTAINER,
                    ItemContainerContents.fromItems(full));
            return fossilsOutsidePouch(inventory);
        });
        mineAndCollect(world, ore(TYRANNOSAURUS, FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON));
        world.getServer().runOnServer(server -> {
            Inventory inventory = world.getConnection().getServerPlayer().getInventory();
            for (ItemStack stack : FossilPouchItem.contents(inventory.getItem(POUCH_SLOT))) {
                require(ItemStack.matches(stack, skull(FULL_STACK)),
                        "The full pouch changed: " + stack);
            }
            int outside = fossilsOutsidePouch(inventory);
            require(outside == outsideBefore + 1, "The inventory holds " + outside
                    + " fossils outside the full pouch, expected " + (outsideBefore + 1));
        });
    }

    private static int fossilsOutsidePouch(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ItemInit.FOSSIL_ITEM.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    // --- Shared steps ------------------------------------------------------------------------

    private static void requirePouch(Inventory inventory, List<ItemStack> expected, String when) {
        ItemStack pouch = inventory.getItem(POUCH_SLOT);
        require(pouch.is(ItemInit.FOSSIL_POUCH.get()), "The pouch left its slot " + when);
        List<ItemStack> slots = FossilPouchItem.contents(pouch);
        for (int slot = 0; slot < slots.size(); slot++) {
            ItemStack want = slot < expected.size() ? expected.get(slot) : ItemStack.EMPTY;
            require(ItemStack.matches(slots.get(slot), want), "Pouch slot " + slot + " holds "
                    + slots.get(slot) + " " + when + ", expected " + want);
        }
    }

    private static void clickPouchSlot(ClientGameTestContext context,
                                       TestSingleplayerContext world, int pouchSlot) {
        click(context, world, new MenuSlot(Area.POUCH, pouchSlot), LEFT_BUTTON);
    }

    private static void clickInventory(ClientGameTestContext context,
                                       TestSingleplayerContext world, int inventorySlot,
                                       int button) {
        click(context, world, new MenuSlot(Area.INVENTORY, inventorySlot), button);
    }

    /** Clicks a slot of the open menu as a mouse click on it does. */
    private static void click(ClientGameTestContext context, TestSingleplayerContext world,
                              MenuSlot target, int button) {
        context.runOnClient(client -> {
            AbstractContainerMenu menu = client.player.containerMenu;
            int index = menuIndex(menu, client.player.getInventory(), target);
            client.gameMode.handleContainerInput(menu.containerId, index, button,
                    ContainerInput.PICKUP, client.player);
        });
        world.getConnection().waitForServerboundPackets();
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(1);
    }

    private static int menuIndex(AbstractContainerMenu menu, Inventory inventory,
                                 MenuSlot target) {
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot candidate = menu.slots.get(index);
            Area area = candidate.container == inventory ? Area.INVENTORY : Area.POUCH;
            if (area == target.area() && candidate.getContainerSlot() == target.slot()) {
                return index;
            }
        }
        throw new IllegalStateException("The open menu has no " + target);
    }

    private static void moveCursorAway(ClientGameTestContext context) {
        context.getInput().setCursorPos(2D, 2D);
        context.waitTicks(2);
    }

    private static void closeScreen(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.gui.screen().onClose());
        world.getConnection().waitForServerboundPackets();
        context.waitTicks(1);
    }

    /**
     * Compares one part of the screen with its golden template, a crop of a picture both judges
     * passed. The template is {@code templates/<name>.png} in the mod resources; it is the size of
     * the region, and the default comparison allows a mean squared difference of 0.005.
     */
    private static void assertTemplate(ClientGameTestContext context, Template template) {
        boolean sameWindow = context.computeOnClient(
                client -> client.getWindow().getWidth() == TEMPLATE_WINDOW_WIDTH
                        && client.getWindow().getHeight() == TEMPLATE_WINDOW_HEIGHT);
        require(sameWindow, "The window is not " + TEMPLATE_WINDOW_WIDTH + " by "
                + TEMPLATE_WINDOW_HEIGHT + ", the size the template " + template.name()
                + " was cut from");
        context.assertScreenshotEquals(TestScreenshotComparisonOptions.of(template.name())
                .withRegion(template.x(), template.y(), template.width(), template.height()));
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }

    /** Where a menu slot keeps its item: the open pouch, or the player's inventory. */
    private enum Area {
        POUCH, INVENTORY
    }

    /** A slot of the open menu, by its area and its index in that area's container. */
    private record MenuSlot(Area area, int slot) {
    }

    /** A golden template and the screenshot region, in window pixels, that it covers. */
    private record Template(String name, int x, int y, int width, int height) {
    }
}
