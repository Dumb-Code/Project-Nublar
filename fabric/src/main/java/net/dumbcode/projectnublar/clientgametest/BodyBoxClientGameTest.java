package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * The low box with which a dinosaur walks, and the whole body that a player can click and hit
 * (F2.2).
 *
 * <ul>
 *   <li>{@code f22_box_gap}: an adult Brachiosaurus walks through a gap 3 blocks wide and 6 high.
 *       Its neck and head are above the stone beam of the gap. The white outline round its legs and
 *       trunk is the box with which it walks: it ends below the beam. The red square in the air is
 *       the height of its eyes.
 *   <li>{@code f22_box_shadow}: an adult Gallimimus on the grass has its round shadow under it.
 * </ul>
 */
public final class BodyBoxClientGameTest implements FabricClientGameTest {
    private static final double ROW = 12.5;
    private static final int WALL_X = 20;
    private static final int BEAM_Y = GROUND_Y + 6;
    private static final int GAP_FIRST_Z = 11;
    private static final int GAP_LAST_Z = 13;
    private static final int WALK_TICKS = 900;
    private static final double AHEAD_BLOCKS = 5;

    private static final double PICK_ROW = 100.5;
    private static final double REACH_BLOCKS = 2;
    private static final double EYE_BLOCKS = 1.62;
    private static final int AIM_TICKS = 40;
    private static final int SETTLE_TICKS = 20;

    /** The members that see a newcomer. */
    private static final int HERD = 4;

    /** A look begins within 20 ticks of the join and lasts 40. */
    private static final int LOOK_TICKS = 60;

    /** Vanilla draws no shadow farther than 16 blocks from the camera. */
    private static final double SHADOW_BLOCKS = 8;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(BodyBoxClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                aBrachiosaurusWalksThroughALowGap(scene);
                eachAnimalHasItsShadow(scene);
                aClickAndAHitReachTheWholeBody(scene, EntityInit.BRACHIOSAURUS.get(), 1);
                aClickAndAHitReachTheWholeBody(scene, EntityInit.BRACHIOSAURUS.get(), 0.5);
                aClickAndAHitReachTheWholeBody(scene, EntityInit.GALLIMIMUS.get(), 1);
                aClickAndAHitReachTheWholeBody(scene, EntityInit.GALLIMIMUS.get(), 0.5);
                aHerdLooksAtANewcomer(scene);
            }
            scene.saveNotes("f22_box_notes");
        }
    }

    // The gap.

    private static void aBrachiosaurusWalksThroughALowGap(AnimalScene scene) {
        scene.look(
                new AABB(WALL_X - 5, GROUND_Y, ROW - 3, WALL_X + 5, GROUND_Y + 13, ROW + 3),
                new Vec3(0.9, 0.25, -1));
        scene.fill(
                new BlockPos(WALL_X, GROUND_Y, 4), new BlockPos(WALL_X, BEAM_Y, 20), Blocks.STONE);
        scene.fill(
                new BlockPos(WALL_X, GROUND_Y, GAP_FIRST_Z),
                new BlockPos(WALL_X, BEAM_Y - 1, GAP_LAST_Z),
                Blocks.AIR);
        UUID id =
                scene.spawnWithNoWill(
                        EntityInit.BRACHIOSAURUS.get(), 1, new Vec3(8.5, GROUND_Y, ROW), EAST);
        scene.context.waitTicks(SETTLE_TICKS);
        showBoxes(scene, true);
        try {
            int ticks = 0;
            while (scene.onClient(id, Dinosaur::getX) < WALL_X + 0.5) {
                require(ticks++ < WALK_TICKS, "It does not come into the gap");
                goEast(scene, id);
                scene.context.waitTick();
            }
            scene.context.runOnClient(StillAnimalScene::showHitboxes);
            scene.capture("f22_box_gap", id);
        } finally {
            showBoxes(scene, false);
        }
        AABB box = scene.onClient(id, Dinosaur::getBoundingBox);
        double drawnTop =
                scene.context.computeOnClient(
                        client -> DrawnAnimal.of(client, client.level.getEntity(id)).top());
        scene.note(
                "  in the gap its box is %.2f high and its drawn body %.2f"
                        .formatted(box.getYsize(), drawnTop));
        require(box.maxY < BEAM_Y, "Its box reaches into the beam: " + box);
        require(GROUND_Y + drawnTop > BEAM_Y + 1, "Its neck is not above the beam: " + drawnTop);
        int ticks = 0;
        while (scene.onClient(id, Dinosaur::getX) < WALL_X + 5) {
            require(ticks++ < WALK_TICKS, "It does not come out of the gap");
            goEast(scene, id);
            scene.context.waitTick();
        }
        scene.discard(id);
    }

    private static void showBoxes(AnimalScene scene, boolean isShown) {
        scene.context.runOnClient(client ->
                client.debugEntries.setStatus(
                        DebugScreenEntries.ENTITY_HITBOXES,
                        isShown ? DebugScreenEntryStatus.ALWAYS_ON : DebugScreenEntryStatus.NEVER));
        scene.context.waitTicks(2);
    }

    private static void goEast(AnimalScene scene, UUID id) {
        scene.runOnServer(
                id,
                animal ->
                        animal.getMoveControl()
                                .setWantedPosition(
                                        animal.getX() + AHEAD_BLOCKS, animal.getY(), ROW, 1));
    }

    // The shadow.

    private static void eachAnimalHasItsShadow(AnimalScene scene) {
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.GALLIMIMUS.get(), EntityInit.BRACHIOSAURUS.get())) {
            Vec3 feet = new Vec3(0.5, GROUND_Y, 60.5);
            scene.lookFrom(feet.add(0, 5, -SHADOW_BLOCKS), feet);
            UUID id = scene.spawnWithNoWill(type, 1, feet, EAST);
            scene.context.waitTicks(SETTLE_TICKS);
            List<Float> radii =
                    scene.context.computeOnClient(client ->
                            DrawnAnimal.of(client, client.level.getEntity(id)).shadowRadii());
            scene.note("  shadow of " + EntityType.getKey(type).getPath() + ": " + radii);
            float before = type == EntityInit.GALLIMIMUS.get() ? 0.4F : 1.4F;
            require(
                    radii.size() == 1 && Math.abs(radii.getFirst() - before) < 0.01F,
                    "Its shadow is " + radii + " and not " + before);
            if (type == EntityInit.GALLIMIMUS.get()) {
                scene.capture("f22_box_shadow", id);
            }
            scene.discard(id);
        }
    }

    // The newcomer.

    /**
     * An animal joins a herd of four that grazes. No head turn is drawn yet, so the point that the
     * look controls want is checked, for two members in the same tick: one can look at it by
     * chance.
     */
    private static void aHerdLooksAtANewcomer(AnimalScene scene) {
        scene.lookFrom(
                new Vec3(8, GROUND_Y + 10, HerdScene.MIDDLE - 16),
                new Vec3(12, GROUND_Y, HerdScene.MIDDLE));
        HerdScene herd = new HerdScene(scene, 40);
        herd.spawn(HERD, HERD + 1, 0);
        herd.formHerd();
        for (int tick = 0; tick < SETTLE_TICKS; tick++) {
            herd.tick();
        }
        herd.spawn(1, HERD + 1, 0);
        herd.formHerd();
        long most = 0;
        for (int tick = 0; tick < LOOK_TICKS && most < 2; tick++) {
            herd.tick();
            long looking = herd.onHerdServer(BodyBoxClientGameTest::countLooksAtTheLast);
            most = Math.max(most, looking);
        }
        require(most >= 2, "Only " + most + " of the herd looked at the newcomer");
        scene.note("  " + most + " of the herd looked at the newcomer");
    }

    private static long countLooksAtTheLast(List<Dinosaur> animals) {
        Vec3 eyes = animals.getLast().getEyePosition();
        return animals.subList(0, HERD).stream()
                .map(Dinosaur::getLookControl)
                .filter(LookControl::isLookingAtTarget)
                .filter(look ->
                        new Vec3(look.getWantedX(), look.getWantedY(), look.getWantedZ())
                                        .distanceTo(eyes)
                                < 0.5)
                .count();
    }

    // Clicks and hits.

    /**
     * Aims with the real crosshair at the body above the low box, at the head and at the side
     * beside the box, names the animal with a name tag and hits it, each through the part under the
     * crosshair.
     */
    private static void aClickAndAHitReachTheWholeBody(
            AnimalScene scene, EntityType<? extends Dinosaur> type, double fraction) {
        Vec3 feet = new Vec3(0.5, GROUND_Y, PICK_ROW);
        scene.lookFrom(feet.add(-12, 4, 0), feet);
        UUID id = scene.spawnWithNoWill(type, fraction, feet, EAST);
        scene.input.gameMode(GameType.CREATIVE);
        scene.context.waitTicks(SETTLE_TICKS);
        AABB body = scene.onClient(id, Dinosaur::bodyBoxInWorld);
        AABB box = scene.onClient(id, Dinosaur::getBoundingBox);
        String name = EntityType.getKey(type).getPath() + " of " + fraction;
        boolean isTall = body.maxY > box.maxY + 1;
        require(
                isTall || type != EntityInit.BRACHIOSAURUS.get(),
                "No neck above the box of " + name + ": " + body + ", " + box);
        if (isTall) {
            aim(scene, id, body, (box.maxY + body.maxY) / 2, 0, name + ", its neck");
            aim(scene, id, body, body.maxY - 0.3, 0, name + ", its head");
        }
        double beside = (box.maxX + body.maxX) / 2 - body.getCenter().x;
        boolean isLong = beside > box.getXsize() / 2 + 0.03;
        require(
                isLong || type != EntityInit.GALLIMIMUS.get(),
                "No side beside the box of " + name + ": " + body + ", " + box);
        if (isLong) {
            aim(scene, id, body, body.minY + body.getYsize() / 2, beside, name + ", its side");
        }
        clickAndHit(scene, id, name);
        scene.input.gameMode(GameType.SPECTATOR);
        scene.discard(id);
    }

    /**
     * Stands before the animal on a platform and looks at a place of its body, along the z axis.
     */
    private static void aim(
            AnimalScene scene, UUID id, AABB body, double y, double beside, String what) {
        double x = body.getCenter().x + beside;
        double z = body.minZ - REACH_BLOCKS;
        double feetY = Math.max(GROUND_Y, y - EYE_BLOCKS);
        int floor = (int) Math.floor(feetY) - 1;
        if (floor >= GROUND_Y) {
            BlockPos platform = BlockPos.containing(x, floor, z);
            scene.fill(platform.offset(-1, 0, -1), platform.offset(1, 0, 0), Blocks.BARRIER);
            feetY = floor + 1;
        } else {
            feetY = GROUND_Y;
        }
        scene.input.stand(new Vec3(x, feetY, z), new Vec3(x, y, body.getCenter().z));
        for (int tick = 0; !isOnPartOf(scene, id); tick++) {
            require(
                    tick < AIM_TICKS,
                    "The crosshair is not on a part of the "
                            + what
                            + ": "
                            + scene.context.computeOnClient(client -> client.hitResult));
            scene.context.waitTick();
        }
        scene.note("  the crosshair meets " + what);
    }

    private static boolean isOnPartOf(AnimalScene scene, UUID id) {
        return scene.context.computeOnClient(client ->
                client.hitResult instanceof EntityHitResult hit
                        && hit.getEntity() instanceof DinosaurPart part
                        && part.getParent() != null
                        && part.getParent().getUUID().equals(id));
    }

    private static void clickAndHit(AnimalScene scene, UUID id, String what) {
        require(isOnPartOf(scene, id), "The crosshair left the " + what);
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Daisy"));
        scene.input.give(Map.of(0, tag));
        scene.input.select(0);
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        scene.input.sync();
        String name =
                scene.onServer(
                        id,
                        animal ->
                                animal.getCustomName() == null
                                        ? "none"
                                        : animal.getCustomName().getString());
        require(name.equals("Daisy"), "The use did not reach the " + what + ", its name: " + name);
        float full = scene.onServer(id, Dinosaur::getHealth);
        // A use holds back the next hit for some ticks.
        scene.context.waitTicks(SETTLE_TICKS);
        require(isOnPartOf(scene, id), "The crosshair left the " + what + " before the hit");
        scene.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        scene.input.sync();
        float health = scene.onServer(id, Dinosaur::getHealth);
        require(health < full, "The hit did not reach the " + what + ": " + full + ", " + health);
        scene.note("  a use and a hit reach the " + what);
    }
}
