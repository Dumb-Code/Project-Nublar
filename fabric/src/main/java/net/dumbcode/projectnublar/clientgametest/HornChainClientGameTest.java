package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Line B7 of the 0.0.34 checklist: one chain from the horn pick of a Triceratops to the animal. A
 * creative player uses the tester commands where the checklist names them ({@code machine rig
 * sequencer}, {@code drive triceratops} and {@code machine finish}) and does every other step with
 * the mouse: he swaps the drive, picks the base, horn colour "black" and the third horn set,
 * presses Begin, carries the syringe and 16 bone meal to the Egg Printer and the egg to the
 * Incubator, places the incubated egg and looks at it for {@code finish}.
 *
 * <p>Two things are set for him, so that luck does not end the chain: the machines get a roll that
 * does not break the egg, and an egg that would fail to hatch is swapped for an equal one that
 * hatches. After each machine the item must hold the two picks, and the baby must too. Then the
 * test sets the growth of the same animal to adult.
 *
 * <ul>
 *   <li>{@code w34_b7_picked}: the Edit tab in the Advanced view; the third row of the horn set
 *       list has its tick, and the Triceratops of the preview has black horns.
 *   <li>{@code w34_b7_syringe}: the Synthesis tab with a dinosaur-embryo syringe in the output
 *       slot.
 *   <li>{@code w34_b7_printed}: the Egg Printer's screen with an egg in the upper output slot.
 *   <li>{@code w34_b7_incubated}: the Incubator's screen with one ready egg on the bed.
 *   <li>{@code w34_b7_baby}: the Triceratops hatchling on a light blue floor; its horns are too
 *       small to judge.
 *   <li>{@code w34_b7_adult}: the same animal as an adult, whole, from its front and side.
 *   <li>{@code w34_b7_adult_horns}: its head from near; the two brow horns and the nose horn are
 *       black and have the shape of the preview in {@code w34_b7_picked}.
 * </ul>
 */
public final class HornChainClientGameTest implements FabricClientGameTest {
    private static final String LINE = "B7";
    private static final BlockPos SEQUENCER = Fixture.MASTER;
    private static final BlockPos PRINTER = new BlockPos(11, -60, 0);
    private static final BlockPos INCUBATOR = new BlockPos(18, -60, 0);
    private static final BlockPos HATCH_FLOOR = new BlockPos(9, -61, -7);
    private static final Vec3 HATCH_FEET = new Vec3(9.5, -60, -9.5);

    private static final int HORN_SET = 2;
    private static final int HORN_COLOUR = HornLook.COLOURS.indexOf("black");

    /** The hotbar slot that stays empty, for the clicks on the machines. */
    private static final int EMPTY_HAND = 4;

    private static final int EGG_HAND = 0;

    /** The Incubator has one task for each egg place, in the order of the places. */
    private static final int FIRST_EGG_TASK = 0;

    private static final int BONE_INDEX = 21;
    private static final int LEAVES_INDEX = 22;
    private static final int OLD_DRIVE_INDEX = 25;
    private static final int INGREDIENTS = 16;
    private static final int START_TIMEOUT_TICKS = 200;
    private static final int END_TIMEOUT_TICKS = 100;

    /** Above every chance to break an egg. */
    private static final float SOUND_ROLL = 1;

    /** The head points to the north, the side of the camera. */
    private static final float NORTH_YAW = 180;

    private static final Vec3 FRONT_SIDE = new Vec3(-1, 0.25, -0.8);
    private static final Vec3 FACE = new Vec3(-0.7, 0.2, -1);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        LineFaults faults = new LineFaults();
        faults.part(
                LINE,
                () -> {
                    try (var world = ProcessorScene.createWorld(context)) {
                        var test = new Playtest(context, world);
                        try (Restore _ = test.scene.reducedMotion();
                                Restore _ = test.scene.window(Playtest.WIDE)) {
                            new Chain(test, faults).run();
                        }
                    }
                });
        faults.report();
    }

    /** The steps of the player, in their order. GameTest thread only. */
    private static final class Chain {
        private final Playtest test;
        private final ClientGameTestContext context;
        private final LineFaults faults;
        private final EggScene eggs;
        private final PlayerInput input;

        Chain(Playtest test, LineFaults faults) {
            this.test = test;
            this.context = test.context;
            this.faults = faults;
            this.eggs = new EggScene(test.context, test.world);
            this.input = this.eggs.input;
        }

        void run() {
            placeMachines();
            this.input.give(Map.of());
            this.input.select(EMPTY_HAND);
            pickHorns();
            synthesize();
            print();
            incubate();
            UUID baby = hatch();
            showAnimal(baby);
        }

        private void placeMachines() {
            onServer(level -> {
                MachineChainClientGameTest.placeSequencer(level, SEQUENCER);
                EggPrinterFixtures.place(level, PRINTER);
                IncubatorFixtures.place(level, INCUBATOR);
                for (BlockPos master : List.of(PRINTER, INCUBATOR)) {
                    level.setBlockAndUpdate(
                            master.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                }
            });
            Fixture.waitForMachine(this.context, SEQUENCER, BlockInit.SEQUENCER.block().get());
            Fixture.waitForMachine(this.context, PRINTER, BlockInit.EGG_PRINTER.block().get());
            Fixture.waitForMachine(this.context, INCUBATOR, BlockInit.INCUBATOR.block().get());
        }

        // ---- The Sequencer ---------------------------------------------------------------------

        /** Rigs the Sequencer, swaps its drive, and picks the base, the colour and the set. */
        private void pickHorns() {
            var player = new SequencerPlayer(this.input);
            this.input.stand(feet(SEQUENCER), PlayerInput.faceCentre(SEQUENCER, Direction.NORTH));
            asPlayer("machine rig sequencer");
            asPlayer("drive triceratops");
            this.input.sync();
            int drive = only(stack -> stack.is(ItemInit.HARD_DRIVE.get()), "Triceratops drive");
            player.open(SEQUENCER, feet(SEQUENCER));
            player.remove(
                    menu -> menu.storageDisplaySlot, menu -> menu.storageSlot, OLD_DRIVE_INDEX);
            player.insert(menu -> menu.storageDisplaySlot, drive);
            require(this.input.stack(drive).isEmpty(), "The drive did not go into the Sequencer");

            var type = EntityInit.TRICERATOPS.get();
            this.test.named("Edit");
            this.context.waitFor(client -> !Playtest.widgets(client, ShareSlider.class).isEmpty());
            this.test.addDonor(0);
            // The list cuts the name, so the row has no whole text to look for. It is the first
            // one: a Tyrannosaurus of the rig's sample comes after it by name.
            this.test.clickPickerRow(0);
            this.test.syncGenome(genome -> genome.getBaseDino() == type);
            this.test.named("Advanced");
            this.test.look(LookChoice.HORN_COLOUR);
            F15bTriceratopsHornsClientGameTest.pickRow(this.test, HORN_COLOUR);
            this.test.syncGenome(genome -> genome.lookChoices().hornColour().isPresent());
            // An outside click would only dismiss the colour panel.
            this.test.escape();
            this.test.look(LookChoice.HORN_SET);
            F15bTriceratopsHornsClientGameTest.pickRow(this.test, HORN_SET);
            this.test.syncGenome(HornChainClientGameTest::hasPicks);
            this.test.capture("w34_b7_picked");
            this.test.escape();
        }

        private void synthesize() {
            var player = new SequencerPlayer(this.input);
            player.tab(SequencerPlayer.SYNTHESIS_TAB_X);
            player.begin();
            onServer(level -> {
                require(
                        SequencerScreensClientGameTest.sequencer(level).isSynthesizing(),
                        "Begin did not start the synthesis");
            });
            awaitProgress("the synthesis", SEQUENCER, SequencerMachine.SYNTHESIS_TASK);
            asPlayer("machine finish");
            checkPicks(
                    "the syringe",
                    SEQUENCER,
                    SequencerMachine.SLOT_SYNTHESIS_OUTPUT,
                    DNADataItem::isDinoEmbryo);
            awaitClient(
                    "the syringe on the Synthesis tab",
                    client ->
                            SequencerPlayer.screen(client)
                                    .getMenu()
                                    .synthesisOutputDisplaySlot
                                    .hasItem());
            this.test.capture("w34_b7_syringe");
            this.input.shiftClickSlot(
                    this.context.computeOnClient(client ->
                            SequencerPlayer.screen(client)
                                    .getMenu()
                                    .synthesisOutputDisplaySlot
                                    .index));
            this.input.closeScreen();
        }

        // ---- The Egg Printer and the Incubator -------------------------------------------------

        private void print() {
            onServer(level -> {
                printer(level).queueRolls(new float[] {SOUND_ROLL});
            });
            this.input.put(Map.of(BONE_INDEX, new ItemStack(Items.BONE_MEAL, INGREDIENTS)));
            open(PRINTER, PlayerInput.faceCentre(PRINTER, Direction.NORTH), EggPrinterScreen.class);
            this.input.shiftClickSlot(
                    this.input.inventorySlot(only(DNADataItem::isDinoEmbryo, "embryo syringe")));
            this.input.shiftClickSlot(this.input.inventorySlot(BONE_INDEX));
            awaitProgress("the print", PRINTER, EggPrinterMachine.PRINT_TASK);
            asPlayer("machine finish");
            checkPicks(
                    "the printed egg",
                    PRINTER,
                    EggPrinterMachine.SLOT_EGG_OUTPUT,
                    stack -> stack.is(ItemInit.UNINCUBATED_EGG.get()));
            awaitSlot(EggPrinterMachine.SLOT_EGG_OUTPUT, ItemInit.UNINCUBATED_EGG.get());
            picture("w34_b7_printed");
            this.input.shiftClickSlot(EggPrinterMachine.SLOT_EGG_OUTPUT);
            this.input.closeScreen();
        }

        private void incubate() {
            this.input.put(Map.of(LEAVES_INDEX, new ItemStack(Items.OAK_LEAVES, INGREDIENTS)));
            // The pedestal stands in the cell west of the master.
            open(
                    INCUBATOR,
                    PlayerInput.faceCentre(INCUBATOR.west(), Direction.NORTH),
                    IncubatorScreen.class);
            onServer(level -> {
                incubator(level).queueRolls(new float[] {SOUND_ROLL});
            });
            this.input.shiftClickSlot(this.input.inventorySlot(LEAVES_INDEX));
            int printed = only(stack -> stack.is(ItemInit.UNINCUBATED_EGG.get()), "printed egg");
            this.input.clickSlot(this.input.inventorySlot(printed), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            GuiPoint corner =
                    this.context.computeOnClient(
                            client -> PlayerInput.corner((IncubatorScreen) client.gui.screen()));
            this.input.pointAtGui(
                    corner.x() + IncubatorMenu.PANE_X + IncubatorFixtures.MID_PX,
                    corner.y() + IncubatorMenu.PANE_Y + IncubatorFixtures.MID_PY);
            this.context.waitTick();
            this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            this.input.sync();
            this.input.parkMouse();
            awaitProgress("the incubation", INCUBATOR, FIRST_EGG_TASK);
            asPlayer("machine finish");
            checkPicks(
                    "the incubated egg",
                    INCUBATOR,
                    IncubatorMachine.SLOT_FIRST_EGG,
                    stack -> stack.is(ItemInit.INCUBATED_EGG.get()));
            awaitSlot(IncubatorMachine.SLOT_FIRST_EGG, ItemInit.INCUBATED_EGG.get());
            picture("w34_b7_incubated");
            this.input.clickSlot(IncubatorMachine.SLOT_FIRST_EGG, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            this.input.clickSlot(this.input.inventorySlot(EGG_HAND), GLFW.GLFW_MOUSE_BUTTON_LEFT);
            this.input.closeScreen();
            require(
                    this.input.stack(EGG_HAND).is(ItemInit.INCUBATED_EGG.get()),
                    "The hotbar holds " + this.input.stack(EGG_HAND) + ", not the incubated egg");
        }

        // ---- The egg and the animal ------------------------------------------------------------

        /** Places the egg with a right-click, looks at it and hatches it; returns the baby. */
        private UUID hatch() {
            this.input.select(EGG_HAND);
            this.input.useOn(HATCH_FEET, HATCH_FLOOR, Direction.UP);
            UUID egg =
                    this.eggs.onServer(level -> {
                        var placed =
                                level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive);
                        require(placed.size() == 1, "The right-click placed " + placed);
                        UUID own = placed.getFirst().getUUID();
                        UUID sure = EggTestSupport.sureEgg(placed.getFirst()).getUUID();
                        LineFaults.log(LINE, "the egg would hatch by itself: " + own.equals(sure));
                        return sure;
                    });
            awaitClient("the placed egg", client -> client.level.getEntity(egg) != null);
            this.input.stand(
                    HATCH_FEET,
                    this.context.computeOnClient(
                            client -> client.level.getEntity(egg).getBoundingBox().getCenter()));
            asPlayer("machine finish");
            UUID baby = EggHatch.babyId(egg);
            awaitClient(
                    "the hatchling", client -> client.level.getEntity(baby) instanceof Dinosaur);
            onServer(level -> {
                Dinosaur animal = EggScene.dinosaur(level, baby);
                animal.setNoAi(true);
                DinoData genome = animal.getDinoData();
                LineFaults.log(LINE, "the baby has " + genome.lookChoices());
                this.faults.check(
                        LINE,
                        animal.getType() == EntityInit.TRICERATOPS.get() && hasPicks(genome),
                        "The baby " + animal + " has the look " + genome.lookChoices());
            });
            return baby;
        }

        private void showAnimal(UUID id) {
            this.input.give(Map.of());
            this.input.gameMode(GameType.SPECTATOR);
            // The shell hides the hatchling until it goes.
            this.context.waitTicks(EggOpening.LIFE_TICKS + 1);
            faceNorth(id);
            try (Restore _ = this.eggs.narrowView()) {
                Vec3 feet = feetOf(id);
                double height =
                        this.context.computeOnClient(client ->
                                (double) EggScene.dinosaur(client.level, id).getBbHeight());
                this.eggs.look(
                        new AABB(feet, feet)
                                .inflate(1.3 * height, 0, 1.3 * height)
                                .expandTowards(0, 1.2 * height, 0),
                        FRONT_SIDE);
                requireInView(id, "w34_b7_baby");
                this.eggs.picture("w34_b7_baby");

                growUp(id);
                faceNorth(id);
                feet = feetOf(id);
                // The boxes are those of an adult of the species' own size; a clone rolls its size.
                double size = sizeOf(id);
                this.eggs.look(
                        new AABB(
                                feet.add(new Vec3(-1.6, 0, -4).scale(size)),
                                feet.add(new Vec3(1.6, 3.1, 4).scale(size))),
                        FRONT_SIDE);
                requireInView(id, "w34_b7_adult");
                this.eggs.picture("w34_b7_adult");
                this.eggs.look(
                        new AABB(
                                feet.add(new Vec3(-1.2, 0.8, -4).scale(size)),
                                feet.add(new Vec3(1.2, 3.2, -1.6).scale(size))),
                        FACE);
                this.eggs.picture("w34_b7_adult_horns");
                checkDrawnHorns(id);
            }
        }

        private void growUp(UUID id) {
            double wanted =
                    this.eggs.onServer(level -> {
                        Dinosaur animal = EggScene.dinosaur(level, id);
                        animal.setGrowthFraction(1);
                        this.faults.check(
                                LINE,
                                hasPicks(animal.getDinoData()),
                                "The adult has the look " + animal.getDinoData().lookChoices());
                        return (double) animal.getBbHeight();
                    });
            awaitClient(
                    "the size of the adult",
                    client ->
                            Math.abs(EggScene.dinosaur(client.level, id).getBbHeight() - wanted)
                                    < 0.01);
            LineFaults.log(LINE, "the adult is " + wanted + " blocks high");
        }

        /**
         * The renderer must show one horn layer on the client's animal: that of the picked set in
         * the picked colour. The art has a layer for each pair; "horn3" alone is the brown one.
         */
        private void checkDrawnHorns(UUID id) {
            List<String> drawn =
                    this.context.computeOnClient(client -> {
                        Dinosaur animal = EggScene.dinosaur(client.level, id);
                        return drawnHorns(client, animal);
                    });
            LineFaults.log(LINE, "the adult draws the horn layers " + drawn);
            String wanted = HornLook.SETS.get(HORN_SET) + "_" + HornLook.COLOURS.get(HORN_COLOUR);
            this.faults.check(
                    LINE,
                    drawn.equals(List.of(wanted)),
                    "The adult draws the horn layers " + drawn + ", not " + wanted);
        }

        private static List<String> drawnHorns(Minecraft client, Dinosaur animal) {
            var state =
                    (LivingEntityRenderState)
                            client.getEntityRenderDispatcher()
                                    .getRenderer(animal)
                                    .createRenderState(animal, 1);
            boolean[] visible =
                    state.getGeckolibData(F15bTriceratopsHornsClientGameTest.LAYER_VISIBLE);
            var layers =
                    SpeciesLayers.of(
                            Constants.modLoc("triceratops"),
                            VariantLayer.OWN_SET,
                            animal.getDinoData().gender());
            require(
                    visible != null && visible.length == layers.size(),
                    "The renderer gave no visibility of the Triceratops' layers");
            return IntStream.range(0, visible.length)
                    .filter(layer -> visible[layer])
                    .mapToObj(layer -> layers.get(layer).name())
                    .filter(name -> name.startsWith("horn"))
                    .toList();
        }

        /** Turns the still animal's head to the north on both sides, where the body eases to it. */
        private void faceNorth(UUID id) {
            awaitServer(
                    "the turn to the north on the server",
                    level -> turnNorth(level, id),
                    END_TIMEOUT_TICKS);
            awaitClient(
                    "the turn to the north on the client", client -> turnNorth(client.level, id));
        }

        private static boolean turnNorth(Level level, UUID id) {
            Dinosaur animal = EggScene.dinosaur(level, id);
            boolean isTurned =
                    Mth.degreesDifferenceAbs(animal.yBodyRot, NORTH_YAW) < 0.5F
                            && Mth.degreesDifferenceAbs(animal.yBodyRotO, NORTH_YAW) < 0.5F;
            animal.setYRot(NORTH_YAW);
            animal.setYBodyRot(NORTH_YAW);
            animal.setYHeadRot(NORTH_YAW);
            return isTurned;
        }

        private Vec3 feetOf(UUID id) {
            return this.context.computeOnClient(
                    client -> EggScene.dinosaur(client.level, id).position());
        }

        /**
         * Returns the drawn size of the client's animal, 1 for an adult of the species' own size.
         * The hitbox does not give it: with the size mode off it has other numbers.
         */
        private double sizeOf(UUID id) {
            double size =
                    this.context.computeOnClient(client -> {
                        Dinosaur animal = EggScene.dinosaur(client.level, id);
                        return (double) (animal.scaleFactor() / animal.adultScaleOffset());
                    });
            LineFaults.log(LINE, "the adult's size is " + size);
            return size;
        }

        private void requireInView(UUID id, String picture) {
            ClientGameTestScreenshots.requireEntityInView(this.context, id, picture);
        }

        // ---- The shared steps ------------------------------------------------------------------

        /** Runs a step on the server thread with the overworld. */
        private void onServer(Consumer<ServerLevel> step) {
            this.test.world.getServer().runOnServer(server -> step.accept(server.overworld()));
        }

        /** Runs a command of the mod as the player, from where he stands and looks. */
        private void asPlayer(String command) {
            this.input.command("execute as @p at @s run projectnublar " + command);
        }

        private static Vec3 feet(BlockPos master) {
            return Vec3.atBottomCenterOf(master).add(0, 0, -3);
        }

        private void open(BlockPos master, Vec3 target, Class<? extends Screen> screen) {
            this.input.select(EMPTY_HAND);
            this.input.useAt(
                    feet(master),
                    target,
                    hit ->
                            hit.getBlockPos().distManhattan(master) <= 2
                                    && hit.getBlockPos().getY() >= master.getY());
            this.context.waitForScreen(screen);
            this.input.parkMouse();
        }

        /** Returns the index of the one stack of the inventory that passes the check. */
        private int only(Predicate<ItemStack> check, String what) {
            List<Integer> found = this.input.slots(check);
            require(found.size() == 1, "The inventory has " + found.size() + " of: " + what);
            return found.getFirst();
        }

        /** Waits until a job works, because {@code finish} ends only a run that goes on. */
        private void awaitProgress(String job, BlockPos master, int task) {
            awaitServer(
                    "the start of " + job,
                    level -> machine(level, master).tasks().get(task).progressTicks() > 0,
                    START_TIMEOUT_TICKS);
        }

        /** Waits for a state of the server's world; a timeout names the step of the chain. */
        private void awaitServer(String step, Predicate<ServerLevel> state, int limitTicks) {
            var server = this.test.world.getServer();
            named(step, () -> server.waitFor(game -> state.test(game.overworld()), limitTicks));
        }

        /** Waits for a state of the client; a timeout names the step of the chain. */
        private void awaitClient(String step, Predicate<Minecraft> state) {
            named(step, () -> this.context.waitFor(state, END_TIMEOUT_TICKS));
        }

        private static void named(String step, Runnable wait) {
            try {
                wait.run();
            } catch (AssertionError timeout) {
                throw new IllegalStateException("Timed out waiting for " + step, timeout);
            }
        }

        private ItemStack awaitItem(
                String what, BlockPos master, int slot, Predicate<ItemStack> kind) {
            awaitServer(
                    what + " in slot " + slot,
                    level -> kind.test(machine(level, master).getItem(slot)),
                    END_TIMEOUT_TICKS);
            return this.eggs.onServer(level -> machine(level, master).getItem(slot).copy());
        }

        private void awaitSlot(int slot, Item item) {
            awaitClient(
                    item + " in slot " + slot + " of the open screen",
                    client -> client.player.containerMenu.getSlot(slot).getItem().is(item));
        }

        /** Waits for the item of a finished job and checks that its genome holds the two picks. */
        private void checkPicks(String what, BlockPos master, int slot, Predicate<ItemStack> kind) {
            ItemStack stack = awaitItem(what, master, slot, kind);
            DinoData genome = DinoData.fromStack(stack);
            require(genome != null, "No genome on " + what + ": " + stack);
            LineFaults.log(LINE, what + " has " + genome.lookChoices());
            this.faults.check(
                    LINE,
                    genome.getBaseDino() == EntityInit.TRICERATOPS.get() && hasPicks(genome),
                    what + " has the look " + genome.lookChoices());
        }

        private void picture(String name) {
            this.input.parkMouse();
            this.context.waitTicks(2);
            ClientGameTestScreenshots.capture(this.context, name);
        }
    }

    private static boolean hasPicks(DinoData genome) {
        var look = genome.lookChoices();
        return look.hornSet().filter(HornLook.SETS.get(HORN_SET)::equals).isPresent()
                && look.hornColour().filter(HornLook.COLOURS.get(HORN_COLOUR)::equals).isPresent();
    }

    private static MachineBlockEntity machine(ServerLevel level, BlockPos master) {
        require(
                level.getBlockEntity(master) instanceof MachineBlockEntity,
                "No machine at " + master);
        return (MachineBlockEntity) level.getBlockEntity(master);
    }

    private static EggPrinterBlockEntity printer(ServerLevel level) {
        return (EggPrinterBlockEntity) machine(level, PRINTER);
    }

    private static IncubatorBlockEntity incubator(ServerLevel level) {
        return (IncubatorBlockEntity) machine(level, INCUBATOR);
    }
}
