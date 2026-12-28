package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.gametest.EggPushGameTests;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * F1.9 P9 to P11, P12 (the hit) and P14: what a placed egg does, on the flat floor of the egg
 * pictures. The player places and hits each egg with the mouse buttons, where the line is about
 * that. P9 runs the real 60 seconds; its sounds and shell bits are in {@link
 * PlacedEggEffectsClientGameTest}. P14 needs the action bar line of Task 5.
 *
 * <ul>
 *   <li>{@code f19_p09_before}: 57 seconds after the right-click, one whole Triceratops egg on its
 *       side, with many cracks, alone on the floor.
 *   <li>{@code f19_p09_after}: one baby Triceratops on the same place, with no egg and no shell.
 *   <li>{@code f19_p10_push}: an adult Gallimimus from the side, its body against a small egg that
 *       lies on the floor.
 *   <li>{@code f19_p11_item_survival} and {@code f19_p11_item_creative}: the egg item lies on the
 *       floor where the egg stood, and no egg model stands there.
 *   <li>{@code f19_p12_item}: one Cracked Artificial Egg item on the floor, and no broken egg. The
 *       shell comes from a world from before F1.15.
 *   <li>{@code f19_p14_no_room}: a whole egg under a stone block, with the line "The egg has no
 *       room to hatch" above the hotbar.
 *   <li>{@code f19_p14_after}: one baby Brachiosaurus on that place, with no stone block and no
 *       whole egg.
 * </ul>
 */
public final class PlacedEggHatchClientGameTest implements FabricClientGameTest {
    private static final BlockPos FLOOR = new BlockPos(8, -61, -7);
    private static final Vec3 SPOT = Vec3.atBottomCenterOf(FLOOR.above());
    private static final Vec3 PLACE_FEET = SPOT.add(0, 0, -3);
    private static final Vec3 HIT_FEET = SPOT.add(0, 0, -2.5);
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);
    private static final int AIM_TIMEOUT_TICKS = 20;

    private static final int SECOND_TICKS = 20;
    private static final int HATCH_TICKS = 60 * SECOND_TICKS;

    /** The ticks that a packet or a finished wait can add to a read game time. */
    private static final int LATE_TICKS = 2;

    private static final double MAX_HATCH_OFFSET_BLOCKS = 0.5;
    private static final double SPEED_PERCENT = 30;

    /** Makes each Brachiosaurus hatchling higher than one block. */
    private static final double SIZE_PERCENT = 30;

    private static final float WALK_SPEED = 0.8F;
    private static final double WALK_BLOCKS = 4;
    private static final float EAST = -90;
    private static final int WALK_TIMEOUT_TICKS = 300;
    private static final double MIN_PUSH_BLOCKS = 0.3;
    private static final int SLIDE_TICKS = 20;
    private static final int REST_TIMEOUT_TICKS = 100;
    private static final double MAX_STEP_BLOCKS = 0.5;

    /** A step back of more than 0.05 blocks straight after a step of that size is a jitter. */
    private static final double MAX_BACK_STEP = 0.05 * 0.05;

    private static final double MAX_LIFT_BLOCKS = 0.05;
    private static final double CLEAR_STEP_BLOCKS = 0.02;

    private static final String NO_ROOM = "The egg has no room to hatch";
    private static final int STAND_STILL_TICKS = 60;
    private static final int RETRY_TIMEOUT_TICKS = 120;
    private static final int DROP_SETTLE_TICKS = 20;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.processor.window(WINDOW);
                    Restore _ = scene.narrowView()) {
                hatchAfterSixtySeconds(scene);
                push(scene);
                giveBack(scene, GameType.SURVIVAL);
                giveBack(scene, GameType.CREATIVE);
                hitBroken(scene);
                noRoom(scene);
            }
        }
    }

    /** P9: a right-click places the egg, and 1,200 ticks later a wild baby stands in its place. */
    private static void hatchAfterSixtySeconds(EggScene scene) {
        Egg egg =
                scene.sure(
                        placeByHand(
                                scene,
                                GameType.CREATIVE,
                                Species.TRICERATOPS,
                                Species.TRICERATOPS.stack(GenderChoice.MALE)));
        long start =
                scene.onServer(level -> {
                    PlacedEggEntity placed = EggScene.egg(level, egg.id());
                    require(
                            placed.getHatchGameTime() - placed.getStartGameTime() == HATCH_TICKS,
                            egg + " hatches at " + placed.getHatchGameTime());
                    return placed.getStartGameTime();
                });
        scene.input.gameMode(GameType.SPECTATOR);
        scene.look(AABB.ofSize(SPOT.add(0, 0.2, 0), 0.65, 0.4, 0.65), EggScene.FRONT);
        checkCracks(scene, egg, start + 19 * SECOND_TICKS, null);
        checkCracks(scene, egg, start + 21 * SECOND_TICKS, "crack_1");
        checkCracks(scene, egg, start + 39 * SECOND_TICKS, "crack_1");
        checkCracks(scene, egg, start + 41 * SECOND_TICKS, "crack_2");
        // Between two rocks, so that the egg lies still in the picture.
        checkCracks(scene, egg, start + 57 * SECOND_TICKS + 12, "crack_2");
        scene.requireLarge(List.of(egg), "f19_p09_before");
        scene.picture("f19_p09_before");

        UUID baby = EggHatch.babyId(egg.id());
        scene.world
                .getServer()
                .waitFor(server -> server.overworld().getEntity(baby) != null, HATCH_TICKS);
        onServer(
                scene,
                level -> {
                    long late = level.getGameTime() - (start + HATCH_TICKS);
                    require(
                            late >= 0 && late <= LATE_TICKS,
                            egg + " hatched " + late + " ticks after its 60 seconds");
                    checkHatch(level, egg, baby);
                });
        showBaby(scene, baby, "f19_p09_after");
        scene.clear();
    }

    /** Waits for a game time and requires the egg's model with exactly this crack, or none. */
    private static void checkCracks(
            EggScene scene, Egg egg, long gameTime, @Nullable String crack) {
        scene.context.waitFor(client -> client.level.getGameTime() >= gameTime, HATCH_TICKS);
        Set<Identifier> sprites =
                crack == null
                        ? Set.of(egg.sprite("shell"), egg.sprite("stamp"))
                        : Set.of(
                                egg.sprite("shell"),
                                egg.sprite("stamp"),
                                egg.sprite(crack),
                                egg.sprite(crack + "_highlight"));
        scene.faces(List.of(egg)).getFirst().requireSprites(sprites);
    }

    /** Requires one wild baby of the species at the egg's place and no egg. */
    private static void checkHatch(ServerLevel level, Egg egg, UUID baby) {
        Dinosaur animal = EggScene.dinosaur(level, baby);
        require(
                animal.getType() == egg.species().type()
                        && animal.isBaby()
                        && animal.getGrowthStage() == 1,
                egg + " hatched " + animal + " at growth stage " + animal.getGrowthStage());
        require(!animal.isTame() && animal.getOwner() == null, "The hatchling has an owner");
        require(
                animal.position().distanceTo(SPOT) <= MAX_HATCH_OFFSET_BLOCKS,
                "The hatchling is at " + animal.position() + ", not at " + SPOT);
        int babies = level.getEntities(egg.species().type(), Entity::isAlive).size();
        int eggs = level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive).size();
        require(
                babies == 1 && eggs == 0,
                "The hatch left " + babies + " animals and " + eggs + " eggs");
    }

    /** Holds the hatchling still, frames its whole body and saves a picture of it. */
    private static void showBaby(EggScene scene, UUID baby, String picture) {
        AABB body =
                scene.onServer(level -> {
                    Dinosaur animal = EggScene.dinosaur(level, baby);
                    animal.setNoAi(true);
                    double width = animal.modelBounds().width() * animal.scaleFactor();
                    double height = animal.modelBounds().height() * animal.scaleFactor();
                    Vec3 centre = animal.position().add(0, height / 2, 0);
                    return AABB.ofSize(centre, width, height, width);
                });
        // The shell pieces would hide a part of the baby.
        scene.context.waitFor(
                client ->
                        client.level.getEntity(baby) instanceof Dinosaur
                                && eggsOnClient(client).isEmpty()
                                && client.level
                                        .getEntitiesOfClass(EggShellEntity.class, body.inflate(8))
                                        .isEmpty(),
                EggOpening.LIFE_TICKS + 20);
        scene.input.gameMode(GameType.SPECTATOR);
        scene.look(body, EggScene.FRONT);
        ClientGameTestScreenshots.requireEntityInView(scene.context, baby, picture);
        scene.picture(picture);
    }

    /**
     * P10: a Gallimimus that walks straight at the egg moves it, and the egg stays on the floor
     * with no jitter.
     */
    private static void push(EggScene scene) {
        ItemStack stack = Species.VELOCIRAPTOR.stack(GenderChoice.MALE);
        Egg egg = scene.sure(placeByHand(scene, GameType.CREATIVE, Species.VELOCIRAPTOR, stack));
        scene.input.gameMode(GameType.SPECTATOR);
        scene.look(new AABB(SPOT.add(-2.5, 0, -0.6), SPOT.add(1.5, 2.6, 0.6)), EggScene.FRONT);
        EggPushGameTests.Pass pass =
                scene.onServer(level ->
                        new EggPushGameTests.Pass(
                                spawnWalker(level), EggScene.egg(level, egg.id())));
        UUID walker = pass.animalId();
        WalkTarget goal = new WalkTarget(SPOT.add(WALK_BLOCKS, 0, 0), WALK_SPEED, 0);

        List<Vec3> path = new ArrayList<>();
        boolean shown = false;
        boolean passed = false;
        for (int tick = 0; tick < WALK_TIMEOUT_TICKS && !passed; tick++) {
            passed =
                    scene.onServer(level -> {
                        pass.tick();
                        return walk(EggScene.dinosaur(level, walker), goal);
                    });
            scene.context.waitTick();
            path.add(clientPosition(scene, egg));
            if (!shown && path.getLast().distanceTo(SPOT) >= MIN_PUSH_BLOCKS) {
                ClientGameTestScreenshots.requireEntityInView(
                        scene.context, walker, "f19_p10_push");
                scene.picture("f19_p10_push");
                shown = true;
            }
        }
        Vec3 lastRead = path.getLast();
        for (int tick = 0; tick < SLIDE_TICKS; tick++) {
            onServer(scene, _ -> pass.tick());
            scene.context.waitTick();
            path.add(clientPosition(scene, egg));
        }
        // Before the check, so that a run that fails logs its numbers too.
        String read = String.format(Locale.ROOT, "%.3f", lastRead.distanceTo(SPOT));
        onServer(scene, _ -> pass.log("PlacedEggHatch, the client egg moved " + read));
        require(shown, "The Gallimimus moved the egg only to " + lastRead);
        checkSmooth(path);
        // The client follows a moving egg a few ticks late, so compare the two when it rests.
        Vec3 server = scene.onServer(level -> EggScene.egg(level, egg.id()).position());
        for (int tick = 0; tick < REST_TIMEOUT_TICKS; tick++) {
            if (server.distanceTo(path.getLast()) < EggScene.PLACE_TOLERANCE) {
                break;
            }
            scene.context.waitTick();
            path.add(clientPosition(scene, egg));
            server = scene.onServer(level -> EggScene.egg(level, egg.id()).position());
        }
        require(
                server.distanceTo(path.getLast()) < EggScene.PLACE_TOLERANCE,
                "The egg is at " + server + " and shows at " + path.getLast());
        scene.clear();
    }

    /**
     * Spawns the animal with its whole body toward the egg, so that its walk is a straight line
     * through the egg. A spawn gives a random heading, and from that the animal comes in a curve
     * and only brushes the egg. It must walk from its first tick: later its heading turns slowly.
     */
    private static Dinosaur spawnWalker(ServerLevel level) {
        var type = EntityInit.GALLIMIMUS.get();
        Dinosaur animal =
                type.spawn(level, FLOOR.above().west((int) WALK_BLOCKS), EntitySpawnReason.COMMAND);
        require(animal != null, "No Gallimimus spawned");
        animal.snapTo(SPOT.subtract(WALK_BLOCKS, 0, 0), EAST, 0F);
        animal.setYBodyRot(EAST);
        animal.setYHeadRot(EAST);
        animal.setDinoData(DefaultBase.cleanGenome(type));
        animal.setStartingNeeds(
                DinoNeedsUtils.getMaxHunger(animal),
                DinoNeedsUtils.getMaxThirst(animal),
                (float) animal.getSpeciesData().stats().energy());
        return animal;
    }

    /** Keeps the animal on its way past the egg; returns true when it is past. */
    private static boolean walk(Dinosaur animal, WalkTarget goal) {
        if (animal.getX() > SPOT.x + WALK_BLOCKS / 2) {
            return true;
        }
        // Its own behaviours clear or replace the target.
        if (BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) != goal) {
            BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, goal);
        }
        return false;
    }

    private static Vec3 clientPosition(EggScene scene, Egg egg) {
        return scene.context.computeOnClient(client -> EggScene.egg(client, egg.id()).position());
    }

    /** Requires no step off the floor, no jump, no step back and no stutter in the places. */
    private static void checkSmooth(List<Vec3> path) {
        List<Vec3> steps = new ArrayList<>();
        Vec3 before = SPOT;
        Vec3 stepBefore = Vec3.ZERO;
        for (Vec3 place : path) {
            require(
                    place.y >= EggScene.FLOOR_Y - EggScene.PLACE_TOLERANCE
                            && place.y <= EggScene.FLOOR_Y + MAX_LIFT_BLOCKS,
                    "The pushed egg leaves the floor: " + place);
            Vec3 step = place.subtract(before);
            require(
                    step.length() <= MAX_STEP_BLOCKS && step.dot(stepBefore) >= -MAX_BACK_STEP,
                    "The pushed egg moves " + stepBefore + " and then " + step);
            steps.add(step);
            before = place;
            stepBefore = step;
        }
        requireNoStutter(steps);
    }

    /**
     * Fails when the egg stands for one or two ticks between two clear steps. Friction slows a real
     * egg over more ticks than that, so such a stop is a place that the client got too late.
     */
    private static void requireNoStutter(List<Vec3> steps) {
        int lastClear = -1;
        for (int tick = 0; tick < steps.size(); tick++) {
            double length = steps.get(tick).length();
            if (length >= CLEAR_STEP_BLOCKS) {
                require(
                        lastClear < 0 || lastClear == tick - 1 || tick - lastClear > 3,
                        "The pushed egg stands still between the ticks "
                                + lastClear
                                + " and "
                                + tick
                                + " of "
                                + steps);
                lastClear = tick;
            } else if (length > 0) {
                lastClear = -1;
            }
        }
    }

    /**
     * P11: a hit gives the same egg back, now sure to hatch; picked up and placed again, it hatches
     * its animal.
     */
    private static void giveBack(EggScene scene, GameType mode) {
        DinoData genome =
                DefaultBase.cleanGenome(Species.TRICERATOPS.type())
                        .withGenderChoice(GenderChoice.MALE, true);
        genome.setGeneValue(GeneInit.SPEED.get(), SPEED_PERCENT);
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(stack);

        Egg egg = scene.sure(placeByHand(scene, mode, Species.TRICERATOPS, stack));
        ItemStack back = stack.copy();
        back.set(DataComponentInit.SURE_HATCH.get(), true);
        int left = scene.input.count(held -> held.is(ItemInit.INCUBATED_EGG.get()));
        require(
                left == (mode == GameType.CREATIVE ? 1 : 0),
                "In " + mode + " the right-click left " + left + " eggs in the inventory");
        scene.input.give(Map.of());
        hit(scene, egg);
        requireOnlyDrop(scene, back);
        showDrop(scene, "f19_p11_item_" + mode.getName());

        scene.input.gameMode(mode);
        scene.input.stand(SPOT, SPOT.add(0, 1, 1));
        scene.context.waitFor(
                client -> ItemStack.matches(client.player.getInventory().getItem(0), back));
        Egg again = useEgg(scene, Species.TRICERATOPS);
        UUID baby = scene.hatch(again);
        onServer(
                scene,
                level -> {
                    DinoData hatched = EggScene.dinosaur(level, baby).getDinoData();
                    require(
                            hatched.getAdvancedGenes().equals(genome.getAdvancedGenes())
                                    && hatched.gender() == Gender.MALE,
                            "The egg that was placed twice hatched " + hatched);
                });
        scene.clear();
    }

    /** P12: the broken egg of an old world stands still, and a hit gives one cracked egg. */
    private static void hitBroken(EggScene scene) {
        Egg broken = scene.fail(scene.place(Species.TYRANNOSAURUS, SPOT));
        scene.context.waitTicks(STAND_STILL_TICKS);
        scene.faces(List.of(broken)).getFirst().requireOnFloor();
        onServer(
                scene,
                level -> {
                    PlacedEggEntity egg = EggScene.egg(level, broken.id());
                    require(
                            egg.isBroken()
                                    && egg.position().distanceTo(SPOT) < EggScene.PLACE_TOLERANCE,
                            "The broken egg moved to " + egg.position());
                    int babies = level.getEntities(broken.species().type(), Entity::isAlive).size();
                    require(babies == 0, "The broken egg gave " + babies + " animals");
                });
        scene.input.gameMode(GameType.SURVIVAL);
        scene.input.give(Map.of());
        hit(scene, broken);
        requireOnlyDrop(scene, new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        showDrop(scene, "f19_p12_item");
        scene.clear();
    }

    /** P14: under a block the egg waits and says so; with the block gone, it hatches. */
    private static void noRoom(EggScene scene) {
        // The hatchling of a plain egg is 0.99 blocks high, more or less by its rolled size.
        DinoData genome =
                DefaultBase.cleanGenome(Species.BRACHIOSAURUS.type())
                        .withGenderChoice(GenderChoice.MALE, true);
        genome.setGeneValue(GeneInit.SIZE.get(), SIZE_PERCENT);
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        genome.saveTo(stack);
        UUID placed =
                scene.onServer(
                        level -> PlacedEggEntity.place(level, SPOT, stack).orElseThrow().getUUID());
        Egg egg = scene.sure(scene.await(placed, Species.BRACHIOSAURUS));
        BlockPos roof = FLOOR.above(2);
        scene.onServer(level -> level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState()));
        scene.input.gameMode(GameType.CREATIVE);
        scene.input.give(Map.of());
        scene.input.stand(PLACE_FEET, SPOT.add(0, 0.8, 0));
        scene.setAge(egg, HATCH_TICKS - SECOND_TICKS, HATCH_TICKS);
        scene.context.runOnClient(client ->
                require(!hudText(client).contains(NO_ROOM), "The line shows before the try"));
        scene.context.waitFor(client -> hudText(client).contains(NO_ROOM), 2 * SECOND_TICKS);
        UUID baby = EggHatch.babyId(egg.id());
        onServer(
                scene,
                level -> {
                    require(
                            !EggScene.egg(level, egg.id()).isBroken()
                                    && level.getEntity(baby) == null,
                            "The egg under the block did not wait");
                });
        ClientGameTestScreenshots.requireEntityInView(scene.context, egg.id(), "f19_p14_no_room");
        // With the HUD, which holds the line.
        scene.processor.capture("f19_p14_no_room");

        scene.onServer(level -> level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState()));
        scene.world
                .getServer()
                .waitFor(server -> server.overworld().getEntity(baby) != null, RETRY_TIMEOUT_TICKS);
        onServer(scene, level -> checkHatch(level, egg, baby));
        showBaby(scene, baby, "f19_p14_after");
        scene.clear();
    }

    private static void onServer(EggScene scene, Consumer<ServerLevel> step) {
        scene.world.getServer().runOnServer(server -> step.accept(server.overworld()));
    }

    /** Returns the text that the HUD draws in this frame. */
    private static List<String> hudText(Minecraft client) {
        GuiRenderState state = new GuiRenderState();
        client.gui.hud.extractRenderState(
                new GuiGraphicsExtractor(client, state, 0, 0), client.getDeltaTracker());
        return GuiProbe.text(state).stream().map(GuiProbe.DrawnText::value).toList();
    }

    /** Gives the player one egg and places it with a right-click on the floor. */
    private static Egg placeByHand(
            EggScene scene, GameType mode, Species species, ItemStack stack) {
        scene.input.gameMode(mode);
        scene.input.give(Map.of(0, stack));
        return useEgg(scene, species);
    }

    /** Places the egg of hotbar slot 0 with a right-click and requires one new egg there. */
    private static Egg useEgg(EggScene scene, Species species) {
        scene.input.select(0);
        scene.input.useOn(PLACE_FEET, FLOOR, Direction.UP);
        UUID id =
                scene.onServer(level -> {
                    var eggs = level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive);
                    require(
                            eggs.size() == 1
                                    && eggs.getFirst().position().distanceTo(SPOT)
                                            < EggScene.PLACE_TOLERANCE,
                            "The right-click on " + FLOOR + " placed " + eggs);
                    return eggs.getFirst().getUUID();
                });
        return scene.await(id, species);
    }

    /** Aims at the egg, presses the left mouse button once and waits until the egg is gone. */
    private static void hit(EggScene scene, Egg egg) {
        Vec3 target =
                scene.context.computeOnClient(
                        client -> EggScene.egg(client, egg.id()).getBoundingBox().getCenter());
        scene.input.stand(HIT_FEET, target);
        scene.context.waitFor(
                client ->
                        client.hitResult instanceof EntityHitResult hit
                                && hit.getEntity().getUUID().equals(egg.id()),
                AIM_TIMEOUT_TICKS);
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        scene.input.sync();
        scene.context.waitFor(client -> eggsOnClient(client).isEmpty(), AIM_TIMEOUT_TICKS);
    }

    private static List<? extends Entity> eggsOnClient(Minecraft client) {
        AABB place = AABB.ofSize(SPOT, 8, 4, 8);
        return client.level.getEntities(EntityInit.PLACED_EGG.get(), place, Entity::isAlive);
    }

    /** Requires exactly this stack on the floor and no egg in the world. */
    private static void requireOnlyDrop(EggScene scene, ItemStack expected) {
        onServer(
                scene,
                level -> {
                    List<ItemStack> drops = new ArrayList<>();
                    AABB place = AABB.ofSize(SPOT, 8, 4, 8);
                    for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, place)) {
                        drops.add(item.getItem());
                    }
                    require(
                            drops.size() == 1 && ItemStack.matches(drops.getFirst(), expected),
                            "The hit gave " + drops + ", not one " + expected);
                    int eggs =
                            level.getEntities(EntityInit.PLACED_EGG.get(), Entity::isAlive).size();
                    require(eggs == 0, "The hit left " + eggs + " eggs");
                });
    }

    /** Saves a picture of the dropped item; a spectator does not pick it up. */
    private static void showDrop(EggScene scene, String picture) {
        scene.input.gameMode(GameType.SPECTATOR);
        scene.context.waitTicks(DROP_SETTLE_TICKS);
        Vec3 item =
                scene.onServer(level ->
                        level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(SPOT, 8, 4, 8))
                                .getFirst()
                                .position());
        scene.look(AABB.ofSize(item.add(0, 0.3, 0), 0.6, 0.6, 0.6), EggScene.FRONT);
        scene.context.runOnClient(client ->
                require(
                        client.level
                                        .getEntitiesOfClass(
                                                ItemEntity.class, AABB.ofSize(item, 1, 1, 1))
                                        .size()
                                == 1,
                        picture + " shows no item"));
        scene.picture(picture);
    }
}
