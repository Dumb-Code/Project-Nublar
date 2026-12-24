package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_X;
import static net.dumbcode.projectnublar.block.entity.IncubatorMenu.PANE_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MAX_X;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MAX_Y;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MIN_X;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.PANE_MIN_Y;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * One Incubator and a player who works it by hand, for the exploratory F1.8 playtests. GameTest
 * thread only, except where a method names another thread.
 */
final class IncubatorPlay {
    static final BlockPos MASTER = ProcessorScene.MASTER;
    static final String TURN_INTERVAL = "incubation.arm_turn_interval_ticks";
    static final String PLANT_USE = "incubation.plant_matter_per_minute";

    /** What {@link #bed} gives for a place with no egg. */
    static final String EMPTY = "empty";

    /** A place number that no egg has. */
    static final int NONE = -1;

    /** The wishes for nine eggs: three rows of three that every egg model fits. */
    static final List<GuiPoint> NINE =
            List.of(
                    new GuiPoint(16, 90),
                    new GuiPoint(16, 60),
                    new GuiPoint(16, 30),
                    new GuiPoint(58, 90),
                    new GuiPoint(58, 60),
                    new GuiPoint(58, 30),
                    new GuiPoint(100, 90),
                    new GuiPoint(100, 60),
                    new GuiPoint(100, 30));

    /** All six species, then three of them again. */
    static final List<Species> NINE_SPECIES =
            List.of(
                    Species.BRACHIOSAURUS,
                    Species.TYRANNOSAURUS,
                    Species.TRICERATOPS,
                    Species.GALLIMIMUS,
                    Species.VELOCIRAPTOR,
                    Species.DILOPHOSAURUS,
                    Species.BRACHIOSAURUS,
                    Species.TRICERATOPS,
                    Species.GALLIMIMUS);

    private static final int SEARCH_STEP = 3;
    private static final int STAND_OFF_BLOCKS = 3;
    private static final int HOTBAR_SLOTS = 9;
    private static final int OPEN_TICKS = 10;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final ProcessorScene scene;
    final PlayerInput input;

    /** The camera and the blue floor of the egg playtests. */
    final EggScene pictures;

    IncubatorPlay(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.pictures = new EggScene(context, world);
        this.scene = pictures.processor;
        this.input = pictures.input;
    }

    /** Stops what would change a long run by itself: animals, the time of day and the weather. */
    void calmWorld() {
        for (String rule : List.of("advance_time", "advance_weather", "spawn_mobs")) {
            input.command("gamerule minecraft:" + rule + " false");
        }
        input.command("time set noon");
        input.command("weather clear");
    }

    /** Returns where a player stands to use the front of a machine that faces north. */
    static Vec3 standBefore(BlockPos master) {
        return Vec3.atBottomCenterOf(master).add(0, 0, -STAND_OFF_BLOCKS);
    }

    /** Returns the Incubator of a level. Only on the thread of the level. */
    static IncubatorBlockEntity machine(BlockGetter level) {
        return (IncubatorBlockEntity) ScreenFrames.machine(level, MASTER);
    }

    /** Returns the server's Incubator. Server thread only. */
    static IncubatorBlockEntity machine(MinecraftServer server) {
        return machine(server.overworld());
    }

    /** Puts a new, finished and full-powered Incubator in the place of the old one. */
    void renewMachine() {
        world.getServer()
                .runOnServer(server -> {
                    var level = server.overworld();
                    if (level.getBlockEntity(MASTER) instanceof IncubatorBlockEntity old) {
                        old.clearContent();
                    }
                    level.setBlockAndUpdate(MASTER, Blocks.AIR.defaultBlockState());
                });
        world.getConnection().waitForClientboundPackets();
        context.waitFor(client -> client.level.getBlockEntity(MASTER) == null);
        world.getServer()
                .runOnServer(server ->
                        ProcessorScene.charge(IncubatorFixtures.place(server.overworld(), MASTER)));
        Fixture.waitForMachine(context, MASTER, IncubatorFixtures.block());
        clearGround();
    }

    /** Discards every entity but the player. */
    void clearGround() {
        world.getServer()
                .runOnServer(server -> {
                    List<Entity> found = new ArrayList<>();
                    server.overworld().getAllEntities().forEach(found::add);
                    found.remove(input.player());
                    found.forEach(Entity::discard);
                });
        world.getConnection().waitForClientboundPackets();
    }

    /** Returns the item entities of a level that still lie there. Server thread only. */
    static List<ItemEntity> ground(ServerLevel level) {
        List<ItemEntity> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ItemEntity item && item.isAlive()) {
                found.add(item);
            }
        }
        return found;
    }

    /**
     * Opens the screen with the right mouse button on the pedestal, as a player does. A held
     * upgrade goes into the machine instead, so the player then tries the next hotbar slot.
     */
    void openByHand() {
        for (int slot = 0; slot < HOTBAR_SLOTS; slot++) {
            input.select(slot);
            input.useAt(
                    standBefore(MASTER),
                    PlayerInput.faceCentre(MASTER.west(), Direction.NORTH),
                    hit -> isCell(hit.getBlockPos()));
            for (int tick = 0; tick < OPEN_TICKS; tick++) {
                if (isOpen()) {
                    context.waitTick();
                    return;
                }
                context.waitTick();
            }
        }
        throw new IllegalStateException("No hotbar slot opened the Incubator's screen");
    }

    /** Returns whether a block belongs to the footprint of the Incubator at {@link #MASTER}. */
    static boolean isCell(BlockPos pos) {
        BlockPos from = pos.subtract(MASTER);
        return from.getZ() == 0
                && (from.getX() == 0 || from.getX() == -1)
                && (from.getY() == 0 || from.getY() == 1);
    }

    boolean isOpen() {
        return context.computeOnClient(client -> client.gui.screen() instanceof IncubatorScreen);
    }

    /** Closes any open screen and waits until both sides have closed it. */
    void closeAnyScreen() {
        if (context.computeOnClient(client -> client.gui.screen() != null)) {
            scene.close();
        }
        world.getServer()
                .waitFor(server -> input.player().containerMenu == input.player().inventoryMenu);
    }

    /** Returns the open Incubator menu of the client. Client thread only. */
    static IncubatorMenu menu(Minecraft client) {
        require(
                client.gui.screen() instanceof IncubatorScreen,
                "Expected the Incubator, found " + client.gui.screen());
        return ((IncubatorScreen) client.gui.screen()).getMenu();
    }

    /** Returns the top-left corner of the bed pane in GUI pixels of the window. */
    GuiPoint pane() {
        GuiPoint corner =
                context.computeOnClient(
                        client -> PlayerInput.corner((IncubatorScreen) client.gui.screen()));
        return new GuiPoint(corner.x() + PANE_X, corner.y() + PANE_Y);
    }

    /** Moves the mouse to a place of the bed pane. No tick passes. */
    void pointAtBed(int px, int py) {
        GuiPoint pane = pane();
        input.pointAtGui(pane.x() + px, pane.y() + py);
    }

    /**
     * Returns what each egg place shows, as text that is equal only for equal kinds, spots, species
     * and turns. Only on the thread of the machine's level.
     */
    static List<String> bed(IncubatorBlockEntity machine) {
        List<String> places = new ArrayList<>(EGG_PLACES);
        for (int place = 0; place < EGG_PLACES; place++) {
            places.add(
                    machine.eggKind(place) == EggKind.NONE
                            ? EMPTY
                            : machine.eggKind(place)
                                    + " "
                                    + machine.eggSpecies(place)
                                    + " "
                                    + machine.eggSpot(place)
                                    + " spin "
                                    + machine.eggSpin(place));
        }
        return List.copyOf(places);
    }

    /** Returns the spots of the eggs with no gap, but not the one of a place that is skipped. */
    static EggSpot[] spots(IncubatorBlockEntity machine, int skippedPlace) {
        List<EggSpot> found = new ArrayList<>(EGG_PLACES);
        for (int place = 0; place < EGG_PLACES; place++) {
            EggSpot spot = machine.eggSpot(place);
            if (spot != null && place != skippedPlace) {
                found.add(spot);
            }
        }
        return found.toArray(EggSpot[]::new);
    }

    /**
     * Puts one egg of an inventory slot on the bed with the mouse, at the free place nearest to a
     * wish, as a player looks for the green cue. The screen must be open and the cursor empty.
     *
     * @param inventoryIndex the inventory slot with one egg that can incubate
     * @return the egg place that took it
     */
    int placeEgg(int inventoryIndex, int wishPx, int wishPy) {
        ItemStack egg = input.stack(inventoryIndex);
        int shape =
                world.getServer()
                        .computeOnServer(server ->
                                EggShapes.byModelPath(
                                        Dinosaur.serverEggModel(
                                                        DinoData.fromStack(egg).getBaseDino())
                                                .getPath()));
        GuiPoint free = nearestFit(shape, wishPx, wishPy);
        List<String> before =
                world.getServer().computeOnServer(server -> bed(IncubatorPlay.machine(server)));
        int place = before.indexOf(EMPTY);
        input.clickSlot(input.inventorySlot(inventoryIndex), GLFW_MOUSE_BUTTON_LEFT);
        pointAtBed(free.x(), free.y());
        context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
        input.sync();
        context.waitFor(client ->
                machine(client.level).eggKind(place) == EggKind.INCUBATING
                        && menu(client).getSlot(place).hasItem()
                        && menu(client).getCarried().isEmpty());
        return place;
    }

    /** Returns the place of the pane nearest to a wish on which the screen shows a green cue. */
    private GuiPoint nearestFit(int shape, int wishPx, int wishPy) {
        List<GuiPoint> places = new ArrayList<>();
        for (int px = PANE_MIN_X; px <= PANE_MAX_X; px += SEARCH_STEP) {
            for (int py = PANE_MIN_Y; py <= PANE_MAX_Y; py += SEARCH_STEP) {
                places.add(new GuiPoint(px, py));
            }
        }
        places.sort(
                Comparator.comparingDouble(
                        place -> Math.hypot(place.x() - wishPx, place.y() - wishPy)));
        EggSpot[] eggs = context.computeOnClient(client -> spots(machine(client.level), NONE));
        return places.stream()
                .filter(place ->
                        ArmClearance.spotFits(
                                IncubatorRules.nestX(place.x()),
                                IncubatorRules.nestZ(place.y()),
                                shape,
                                eggs,
                                eggs.length))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No room on the bed for one more egg beside " + List.of(eggs)));
    }

    /**
     * Saves a picture of the world from the least distance at which the box fits, with no HUD, no
     * hover box and no status panel. The player is a spectator for it and then stands in front of
     * the machine again in the mode that it had.
     */
    Path worldPicture(String name, AABB box, Vec3 direction) {
        GameType mode = context.computeOnClient(client -> client.gameMode.getPlayerMode());
        input.gameMode(GameType.SPECTATOR);
        try (Restore _ = scene.hideReadouts();
                Restore _ = pictures.narrowView()) {
            pictures.look(box, direction);
            return pictures.picture(name);
        } finally {
            input.stand(standBefore(MASTER), Vec3.atCenterOf(MASTER));
            input.gameMode(mode);
        }
    }

    /** Returns whether an item is one of the three egg items that can lie on the bed. */
    static boolean isEgg(ItemStack stack) {
        return stack.is(ItemInit.UNINCUBATED_EGG.get())
                || stack.is(ItemInit.INCUBATED_EGG.get())
                || stack.is(ItemInit.CRACKED_ARTIFICIAL_EGG.get());
    }

    /** Sets whole numbers of the server config until the restore, as an edit of the file does. */
    Restore serverValues(Map<String, Integer> values) {
        var server = world.getServer();
        Map<ModConfigSpec.IntValue, Integer> before = new HashMap<>();
        server.runOnServer(s -> {
            values.forEach((key, value) -> {
                ModConfigSpec.IntValue setting = NublarConfig.SERVER_SPEC.getValues().get(key);
                before.put(setting, setting.getAsInt());
                setting.set(value);
            });
            RuleReloads.changed();
        });
        return () ->
                server.runOnServer(s -> {
                    before.forEach((setting, value) -> setting.set(value));
                    RuleReloads.changed();
                });
    }

    /** Returns whether any cell of a finished machine still stands at the master. */
    static boolean anyCellStands(BlockGetter level) {
        for (int cell = 0; cell < 4; cell++) {
            Block block = level.getBlockState(IncubatorFixtures.cell(MASTER, cell)).getBlock();
            if (block instanceof MachineBlock || block instanceof MachinePartBlock) {
                return true;
            }
        }
        return false;
    }
}
