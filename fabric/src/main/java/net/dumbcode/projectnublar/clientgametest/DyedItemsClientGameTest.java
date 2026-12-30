package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * F1.14, audit 723, and F1.15 M2: a part of a dyed machine shows its colour in a slot, in the hand,
 * on the ground and in an item frame. Each picture shows one group of items, from left to right:
 *
 * <ul>
 *   <li>With no ending: the bases of the Sequencer, the Incubator, the Egg Printer and the Fossil
 *       Processor, the glass of the Incubator Lid and of the Egg Printer Body, the Basic Generator
 *       and the Chassis of the Advanced Generator.
 *   <li>{@code _parts}: the door and the computer of the Sequencer, the paint of the Incubator Lid,
 *       the arm base of the Incubator, the paint of the Egg Printer Body, the body and the lid of
 *       the Fossil Processor.
 *   <li>{@code _generator}: the Housing, the Power Rack, the Breaker Unit and the Control Console
 *       of the Advanced Generator.
 * </ul>
 *
 * <p>What to look for, in each group:
 *
 * <ul>
 *   <li>{@code f114_s5_slots}: the player's inventory. The upper row of the storage has the plain
 *       items with no dye on them, the middle row the same items red, the lower row blue. The
 *       colour lies on the places that take it on the machine: the stripe of the Sequencer Base,
 *       the pedestal of the Incubator Base, the dome or the lamp cap of the lid, the window or the
 *       shell of the Egg Printer Body, the shell or the frame of the others. The first two places
 *       of the hotbar have an Egg Printer Body with white and one with black glass: the inside of
 *       the body shows through both. The next two have an Incubator Lid and an Egg Printer Body
 *       with red paint and blue glass.
 *   <li>{@code f114_s5_world}: the items red in item frames on a white wall, and the same items
 *       blue on the floor below them. No item is plain, black and purple or missing.
 *   <li>{@code f114_s5_sheet}: three columns, each cut from one chest. From above to below, the
 *       first column has the undyed items and those in white, light gray, gray, black and brown;
 *       the second red, orange, yellow, lime, green and cyan; the third light blue, blue, purple,
 *       magenta and pink. This is the sheet for the lead. {@code f114_s5_sheet.txt} names the rows.
 *   <li>{@code f114_s5_sheet_page_1} to {@code _3}: the whole screens that the columns are cut
 *       from, each a chest with six rows of the items over an empty inventory. Each row has the one
 *       colour that the text file names, and the last columns are empty.
 * </ul>
 *
 * <p>{@code f115_t4_feeder_hand} and {@code f115_t4_feeder_slot} show the Carnivore Feeder. It is
 * not purple and black.
 *
 * <p>The machines in a second world were built from parts of different colours:
 *
 * <ul>
 *   <li>{@code f115_m2_mixed_front} and {@code f115_m2_mixed_back}: from west to east a blue
 *       Incubator with a red arm base; an Egg Printer with an orange base and a cyan body, lit; the
 *       same one without power; an Advanced Generator with a red chassis, a yellow housing, a blue
 *       power rack, a white breaker unit and a magenta console. Each part has one colour of its
 *       own, and no paint of one part lies on another.
 *   <li>{@code f115_m2_red_door_closed}, {@code _half}, {@code _open} and {@code _after}: a blue
 *       Sequencer with a red door. The red stripes are as bright as the door below them at each
 *       angle: they do not go dark on the way.
 * </ul>
 *
 * <p>Code checks, on what the game submits for drawing: a plain stack draws no face with a dye
 * mask, in each of the four places; a red and a blue one draw such faces with the colour of the dye
 * and give no other face a colour. In the slots, each red icon differs from the plain one and from
 * the blue one, and the white and the black window differ by no more than see-through glass can.
 */
public final class DyedItemsClientGameTest implements FabricClientGameTest {
    private static final DyedItem INCUBATOR_GLASS =
            glass(BlockInit.INCUBATOR.partItems().get(IncubatorMachine.LID));
    private static final DyedItem PRINTER_GLASS =
            glass(BlockInit.EGG_PRINTER.partItems().get(EggPrinterMachine.BODY));

    /** The groups of the pictures. A row of an inventory holds one group. */
    private static final List<Group> GROUPS =
            List.of(
                    new Group(
                            "",
                            body(BlockInit.SEQUENCER.partItems().get(SequencerMachine.BASE)),
                            body(BlockInit.INCUBATOR.partItems().get(IncubatorMachine.BASE)),
                            body(BlockInit.EGG_PRINTER.partItems().get(EggPrinterMachine.BASE)),
                            body(
                                    BlockInit.PROCESSOR_MACHINE
                                            .partItems()
                                            .get(ProcessorMachine.BASE)),
                            INCUBATOR_GLASS,
                            PRINTER_GLASS,
                            body(() -> BlockInit.BASIC_GENERATOR.get().asItem()),
                            body(ItemInit.ADVANCED_GENERATOR_CHASSIS)),
                    new Group(
                            "_parts",
                            body(BlockInit.SEQUENCER.partItems().get(SequencerMachine.DOOR)),
                            body(BlockInit.SEQUENCER.partItems().get(SequencerMachine.COMPUTER)),
                            body(BlockInit.INCUBATOR.partItems().get(IncubatorMachine.LID)),
                            body(BlockInit.INCUBATOR.partItems().get(IncubatorMachine.ARM_BASE)),
                            body(BlockInit.EGG_PRINTER.partItems().get(EggPrinterMachine.BODY)),
                            body(
                                    BlockInit.PROCESSOR_MACHINE
                                            .partItems()
                                            .get(ProcessorMachine.BODY)),
                            body(
                                    BlockInit.PROCESSOR_MACHINE
                                            .partItems()
                                            .get(ProcessorMachine.LID))),
                    new Group(
                            "_generator",
                            body(ItemInit.ADVANCED_GENERATOR_HOUSING),
                            body(ItemInit.ADVANCED_GENERATOR_POWER_RACK),
                            body(ItemInit.ADVANCED_GENERATOR_BREAKER_UNIT),
                            body(ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE)));

    /** Every item that keeps a colour. A part with paint and glass is here once for each. */
    static final List<DyedItem> ITEMS =
            GROUPS.stream().flatMap(group -> group.items().stream()).toList();

    /** A slot, the hand, the ground and an item frame. */
    private static final List<ItemDisplayContext> PLACES =
            List.of(
                    ItemDisplayContext.GUI,
                    ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                    ItemDisplayContext.GROUND,
                    ItemDisplayContext.FIXED);

    /** The two colours of the plan, as the game must tint with them. */
    private static final int RED_TINT = 0xFFB02E26;

    private static final int BLUE_TINT = 0xFF3C44AA;

    private static final int COLUMNS = 9;
    private static final int FIRST_STORAGE_SLOT = 9;
    private static final int WHITE_GLASS_SLOT = 0;
    private static final int BLACK_GLASS_SLOT = 1;
    private static final int TWO_COLOURS_SLOT = 2;

    /** The least pixels of an icon that a dye changes: less than the ten texels of the stripe. */
    private static final int MIN_DYED_PIXELS = 60;

    /**
     * White and black glass are 220 of 255 apart on a face in full light, such as the top of the
     * lid. The window's mask is 30 % solid, so one window makes them at most 67 apart and two, one
     * behind the other, 112. Glass that hides what is behind it keeps nearly the whole 220.
     */
    private static final int MOST_WINDOW_DIFFERENCE = 125;

    private static final int LEAST_WINDOW_DIFFERENCE = 12;
    private static final int MIN_WINDOW_PIXELS = 40;

    private static final int CHEST_ROWS = 6;
    private static final int CHEST_WIDTH = 176;
    private static final int CHEST_TOP_HEIGHT = 125;

    private static final int WALL_Z = 2;
    private static final int FRAME_Y = -58;
    private static final WindowSize WORLD_WINDOW = new WindowSize(1280, 560, 2);
    private static final AABB WORLD_VIEW = new AABB(0.9, -60, 0, 9.1, -56.9, WALL_Z);
    private static final int SETTLE_TICKS = 20;
    private static final int SYNC_TIMEOUT_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            context.runOnClient(DyedItemsClientGameTest::checkFaces);
            try (Restore _ = scene.processor.window(ProcessorScene.LARGE_ICONS)) {
                for (Group group : GROUPS) {
                    showSlots(scene, group);
                    showSheet(scene, group);
                }
                showFeeder(scene);
            }
            try (Restore _ = scene.processor.window(WORLD_WINDOW);
                    Restore _ = scene.narrowView()) {
                for (Group group : GROUPS) {
                    showWorld(scene, group);
                }
            }
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            MixedDyePictures.take(new EggScene(context, world));
        }
    }

    /** The masks and their colours in the four places, and all 16 dyes in a slot. */
    private static void checkFaces(Minecraft client) {
        for (DyedItem item : ITEMS) {
            for (ItemDisplayContext place : PLACES) {
                item.requirePlain(client, place);
                item.requireDyed(client, place, DyeColor.RED, RED_TINT);
                item.requireDyed(client, place, DyeColor.BLUE, BLUE_TINT);
            }
            for (DyeColor dye : DyeColor.values()) {
                int tint = ARGB.opaque(dye.getTextureDiffuseColor());
                item.requireDyed(client, ItemDisplayContext.GUI, dye, tint);
            }
        }
    }

    private static void showSlots(EggScene scene, Group group) {
        List<DyedItem> items = group.items();
        Map<Integer, ItemStack> stacks = new HashMap<>();
        stacks.put(WHITE_GLASS_SLOT, PRINTER_GLASS.stack(DyeColor.WHITE));
        stacks.put(BLACK_GLASS_SLOT, PRINTER_GLASS.stack(DyeColor.BLACK));
        stacks.put(TWO_COLOURS_SLOT, redWithBlueGlass(INCUBATOR_GLASS));
        stacks.put(TWO_COLOURS_SLOT + 1, redWithBlueGlass(PRINTER_GLASS));
        for (int item = 0; item < items.size(); item++) {
            stacks.put(slot(0, item), items.get(item).stack(null));
            stacks.put(slot(1, item), items.get(item).stack(DyeColor.RED));
            stacks.put(slot(2, item), items.get(item).stack(DyeColor.BLUE));
        }
        scene.input.gameMode(GameType.SURVIVAL);
        scene.input.give(stacks);
        scene.input.openInventory();
        scene.input.parkMouse();
        scene.context.waitTicks(2);
        BufferedImage picture =
                Pictures.read(scene.processor.capture("f114_s5_slots" + group.ending()));
        for (int item = 0; item < items.size(); item++) {
            BufferedImage red = icon(scene, picture, slot(1, item));
            requireChange(items.get(item), "a plain", red, icon(scene, picture, slot(0, item)));
            requireChange(items.get(item), "a blue", red, icon(scene, picture, slot(2, item)));
        }
        requireSeeThrough(
                icon(scene, picture, WHITE_GLASS_SLOT), icon(scene, picture, BLACK_GLASS_SLOT));
        scene.input.closeScreen();
        scene.input.give(Map.of());
    }

    /** The Carnivore Feeder in the hand and in the first slot of the hotbar. */
    private static void showFeeder(EggScene scene) {
        scene.input.gameMode(GameType.SURVIVAL);
        scene.input.give(Map.of(0, new ItemStack(BlockInit.CARNIVORE_FEEDER_ONE.get())));
        scene.context.waitTicks(SETTLE_TICKS);
        scene.processor.capture("f115_t4_feeder_hand");
        scene.input.openInventory();
        scene.input.parkMouse();
        scene.context.waitTicks(2);
        scene.processor.capture("f115_t4_feeder_slot");
        scene.input.closeScreen();
        scene.input.give(Map.of());
    }

    private static ItemStack redWithBlueGlass(DyedItem glass) {
        ItemStack stack = glass.stack(DyeColor.BLUE);
        stack.set(DataComponentInit.BODY_DYE.get(), DyeColor.RED);
        return stack;
    }

    private static int slot(int row, int item) {
        return FIRST_STORAGE_SLOT + row * COLUMNS + item;
    }

    /** Cuts the 16 x 16 GUI pixels of an inventory slot out of the picture of the open screen. */
    private static BufferedImage icon(EggScene scene, BufferedImage picture, int inventoryIndex) {
        int menuSlot = scene.input.inventorySlot(inventoryIndex);
        PixelBox box =
                scene.context.computeOnClient(client -> {
                    var centre = PlayerInput.slotCentre(client, menuSlot);
                    int scale = client.getWindow().getGuiScale();
                    int half = 8 * scale;
                    int x = centre.x() * scale;
                    int y = centre.y() * scale;
                    return new PixelBox(x - half, y - half, x + half, y + half);
                });
        return picture.getSubimage(
                box.left(), box.top(), box.right() - box.left(), box.bottom() - box.top());
    }

    private static void requireChange(
            DyedItem item, String other, BufferedImage red, BufferedImage second) {
        int changed = Pictures.changedPixels(red, second).size();
        require(
                changed >= MIN_DYED_PIXELS,
                "The icon of a red "
                        + item.name()
                        + " differs from "
                        + other
                        + " one in "
                        + changed
                        + " pixels only");
    }

    /** Requires a window through which the inside of the body shows, behind white and black. */
    private static void requireSeeThrough(BufferedImage white, BufferedImage black) {
        int window = 0;
        int most = 0;
        for (int y = 0; y < white.getHeight(); y++) {
            for (int x = 0; x < white.getWidth(); x++) {
                int difference = Difference.distance(white.getRGB(x, y), black.getRGB(x, y));
                most = Math.max(most, difference);
                window += difference >= LEAST_WINDOW_DIFFERENCE ? 1 : 0;
            }
        }
        require(
                window >= MIN_WINDOW_PIXELS && most <= MOST_WINDOW_DIFFERENCE,
                "The white and the black window of the Egg Printer Body differ in "
                        + window
                        + " pixels, by at most "
                        + most
                        + " of 255: nothing shows through them");
    }

    /** Three chests: the items in the columns, the undyed ones and the 16 dyes in the rows. */
    private static void showSheet(EggScene scene, Group group) {
        String sheet = "f114_s5_sheet" + group.ending();
        scene.input.gameMode(GameType.CREATIVE);
        List<BufferedImage> pages = new ArrayList<>();
        List<String> rows = new ArrayList<>();
        Path last = null;
        for (int first = 0; first < PictureSheet.DYE_ORDER.size(); first += CHEST_ROWS) {
            int end = Math.min(first + CHEST_ROWS, PictureSheet.DYE_ORDER.size());
            List<DyeColor> dyes = PictureSheet.DYE_ORDER.subList(first, end);
            int page = pages.size() + 1;
            last = chest(scene, group, dyes, sheet + "_page_" + page);
            pages.add(chestPart(scene, Pictures.read(last)));
            for (DyeColor dye : dyes) {
                rows.add("column " + page + ": " + PictureSheet.dyeName(dye));
            }
            scene.input.closeScreen();
        }
        require(last != null, "No page");
        PictureSheet.beside(last, sheet, pages.toArray(BufferedImage[]::new));
        PictureSheet.notes(last, sheet, rows);
    }

    /** Opens a chest with one row for each dye and saves the picture of its screen. */
    private static Path chest(EggScene scene, Group group, List<DyeColor> dyes, String name) {
        List<ItemStack> stacks = new ArrayList<>();
        for (DyeColor dye : dyes) {
            for (int column = 0; column < COLUMNS; column++) {
                boolean empty = column >= group.items().size();
                stacks.add(empty ? ItemStack.EMPTY : group.items().get(column).stack(dye));
            }
        }
        scene.world
                .getServer()
                .runOnServer(server -> {
                    SimpleContainer chest = new SimpleContainer(CHEST_ROWS * COLUMNS);
                    for (int slot = 0; slot < stacks.size(); slot++) {
                        chest.setItem(slot, stacks.get(slot).copy());
                    }
                    scene.input
                            .player()
                            .openMenu(
                                    new SimpleMenuProvider(
                                            (id, inventory, _) ->
                                                    ChestMenu.sixRows(id, inventory, chest),
                                            Component.empty()));
                });
        scene.context.waitForScreen(ContainerScreen.class);
        scene.context.waitFor(
                client -> {
                    var menu = client.player.containerMenu;
                    for (int slot = 0; slot < stacks.size(); slot++) {
                        if (!ItemStack.matches(menu.getSlot(slot).getItem(), stacks.get(slot))) {
                            return false;
                        }
                    }
                    return true;
                },
                SYNC_TIMEOUT_TICKS);
        scene.input.parkMouse();
        scene.context.waitTicks(2);
        return scene.processor.capture(name);
    }

    /** Cuts the chest's own rows out of the picture of its screen. */
    private static BufferedImage chestPart(EggScene scene, BufferedImage picture) {
        return scene.context.computeOnClient(client -> {
            var corner = PlayerInput.corner((ContainerScreen) client.gui.screen());
            int scale = client.getWindow().getGuiScale();
            return picture.getSubimage(
                    corner.x() * scale,
                    corner.y() * scale,
                    CHEST_WIDTH * scale,
                    CHEST_TOP_HEIGHT * scale);
        });
    }

    /** The red items in item frames on a wall and the blue ones on the floor in front of it. */
    private static void showWorld(EggScene scene, Group group) {
        scene.input.command("fill 0 -60 2 9 -56 2 minecraft:white_concrete");
        scene.input.gameMode(GameType.SPECTATOR);
        scene.world.getServer().runOnServer(server -> hang(server.overworld(), group.items()));
        scene.look(WORLD_VIEW, EggScene.FRONT);
        // The items fall to the floor.
        scene.context.waitTicks(SETTLE_TICKS);
        scene.context.waitFor(client -> showsAll(client, group.items()), SYNC_TIMEOUT_TICKS);
        scene.picture("f114_s5_world" + group.ending());
        scene.clear();
    }

    private static void hang(ServerLevel level, List<DyedItem> items) {
        for (int item = 0; item < items.size(); item++) {
            BlockPos place = new BlockPos(1 + item, FRAME_Y, WALL_Z - 1);
            ItemFrame frame = new ItemFrame(level, place, Direction.NORTH);
            frame.setItem(items.get(item).stack(DyeColor.RED), false);
            require(level.addFreshEntity(frame), "No item frame at " + place);
            Vec3 floor = Vec3.atBottomCenterOf(place.atY((int) EggScene.FLOOR_Y)).add(0, 0, -0.5);
            ItemStack blue = items.get(item).stack(DyeColor.BLUE);
            ItemEntity dropped = new ItemEntity(level, floor.x, floor.y, floor.z, blue, 0, 0, 0);
            dropped.setNeverPickUp();
            require(level.addFreshEntity(dropped), "No item at " + floor);
        }
    }

    /** Returns true when the client has each red item in a frame and each blue one on the floor. */
    private static boolean showsAll(Minecraft client, List<DyedItem> items) {
        List<ItemFrame> frames = client.level.getEntitiesOfClass(ItemFrame.class, WORLD_VIEW);
        List<ItemEntity> dropped = client.level.getEntitiesOfClass(ItemEntity.class, WORLD_VIEW);
        for (DyedItem item : items) {
            ItemStack red = item.stack(DyeColor.RED);
            ItemStack blue = item.stack(DyeColor.BLUE);
            if (frames.stream().noneMatch(frame -> ItemStack.matches(frame.getItem(), red))
                    || dropped.stream().noneMatch(one -> ItemStack.matches(one.getItem(), blue))) {
                return false;
            }
        }
        return true;
    }

    private static DyedItem body(Supplier<? extends Item> item) {
        return new DyedItem(item, false);
    }

    private static DyedItem glass(Supplier<? extends Item> item) {
        return new DyedItem(item, true);
    }

    /**
     * The items of one picture.
     *
     * @param ending the end of the names of its pictures
     * @param items at most eight items, as many as the wall in the world has room for
     */
    private record Group(String ending, List<DyedItem> items) {
        Group(String ending, DyedItem... items) {
            this(ending, List.of(items));
        }
    }

    /**
     * An item that keeps a colour of its machine.
     *
     * @param item the item
     * @param glass true when it keeps the colour of the glass, false for the colour of the body
     */
    record DyedItem(Supplier<? extends Item> item, boolean glass) {
        private static final int WHITE = 0xFFFFFFFF;

        /** Returns the item's id, for messages: its name can change. */
        String name() {
            return BuiltInRegistries.ITEM.getKey(this.item.get()).getPath();
        }

        /** Returns one item in this colour, or a plain one. */
        ItemStack stack(@Nullable DyeColor dye) {
            ItemStack stack = new ItemStack(this.item.get());
            if (dye != null) {
                var colour = this.glass ? DataComponentInit.GLASS_DYE : DataComponentInit.BODY_DYE;
                stack.set(colour.get(), dye);
            }
            return stack;
        }

        /** Requires a plain stack that draws no dye mask and no colour. Client thread only. */
        void requirePlain(Minecraft client, ItemDisplayContext place) {
            for (ItemQuads.Face face : ItemQuads.faces(client, stack(null), place)) {
                require(
                        !isMask(face) && face.tint() == WHITE,
                        "A plain "
                                + name()
                                + " draws "
                                + face.sprite()
                                + " with the colour "
                                + Integer.toHexString(face.tint())
                                + " in "
                                + place);
            }
        }

        /** Requires that the masks have this colour and that nothing else has one. */
        void requireDyed(Minecraft client, ItemDisplayContext place, DyeColor dye, int tint) {
            int masks = 0;
            for (ItemQuads.Face face : ItemQuads.faces(client, stack(dye), place)) {
                boolean mask = isMask(face);
                masks += mask ? 1 : 0;
                require(
                        face.tint() == (mask ? tint : WHITE),
                        "A "
                                + dye
                                + " "
                                + name()
                                + " draws "
                                + face.sprite()
                                + " with the colour "
                                + Integer.toHexString(face.tint())
                                + " in "
                                + place);
            }
            require(masks > 0, "A " + dye + " " + name() + " draws no dye mask in " + place);
        }

        private static boolean isMask(ItemQuads.Face face) {
            String path = face.sprite().getPath();
            return path.endsWith("_dye_mask")
                    || path.endsWith("_glass_mask")
                    || path.endsWith("_glass_item_mask");
        }
    }
}
