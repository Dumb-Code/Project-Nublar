package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The floor, the camera and the animals of the growth and carcass playtests: still animals of a
 * known age on the flat floor of the egg pictures, at noon, seen from the side by a spectator with
 * no HUD. GameTest thread only, but for the static look-ups: each method schedules its own work on
 * the client or the server.
 */
final class StillAnimalScene {
    /** The middle of the animals' floor. */
    static final Vec3 SPOT = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);

    /** Across the view of the camera, with the head at the right of the picture. */
    static final float SIDE_ON = 90;

    private static final int CLIENT_TIMEOUT_TICKS = 60;
    private static final int DISPLAY_ID = -2;

    final EggScene eggs;

    /** What was wrong so far. The scene goes on, so that one run shows every fault. */
    private final List<String> faults = new ArrayList<>();

    StillAnimalScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.eggs = new EggScene(context, world);
        // Before the first animal: the growth clock counts a jump of the day time.
        this.eggs.input.command("time set noon");
        this.eggs.input.gameMode(GameType.SPECTATOR);
    }

    // The checks.

    /** Notes a fault when a check of the game did not pass; {@link #report} fails with it. */
    void check(boolean passed, String fault) {
        if (!passed) {
            Constants.LOG.error("Playtest fault: {}", fault);
            this.faults.add(fault);
        }
    }

    /**
     * Ends the scene.
     *
     * @throws IllegalStateException with every fault that {@link #check} noted
     */
    void report() {
        require(
                this.faults.isEmpty(),
                this.faults.size() + " faults:\n" + String.join("\n", this.faults));
    }

    // The settings of the pictures.

    /** Hides the HUD and the hand until the scene ends. */
    Restore noHud() {
        setHudHidden(true);
        return () -> setHudHidden(false);
    }

    private void setHudHidden(boolean hidden) {
        this.eggs.context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != hidden) {
                client.gui.hud.toggle();
            }
        });
        this.eggs.context.waitTick();
    }

    /** Shows the hitboxes as F3 + B does, until the scene ends. */
    Restore hitboxes() {
        DebugScreenEntryStatus before =
                this.eggs.context.computeOnClient(client ->
                        client.debugEntries.getStatus(DebugScreenEntries.ENTITY_HITBOXES));
        setHitboxes(DebugScreenEntryStatus.ALWAYS_ON);
        return () -> setHitboxes(before);
    }

    private void setHitboxes(DebugScreenEntryStatus status) {
        this.eggs.context.runOnClient(client ->
                client.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, status));
    }

    /**
     * Hands the lines of the hitboxes to the next frame. Fabric draws its picture outside of the
     * game's frame loop, where the game's own lines are kept for the tick and never drawn.
     */
    static void showHitboxes(Minecraft client) {
        if (!client.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
            return;
        }
        var camera = client.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        try (Gizmos.TemporaryCollection _ =
                client.levelExtractor.collectPerFrameMainThreadGizmos()) {
            client.levelExtractor.debugRenderer.emitGizmos(
                    camera.getCullFrustum(), eye.x, eye.y, eye.z, 1);
        }
    }

    /** Looks at a box from the north, level with its middle. */
    void lookLevel(AABB box) {
        this.eggs.look(box, new Vec3(0, 0, -1));
    }

    /** Looks at a box from the north, a little from above, so near that it fills the picture. */
    void look(AABB box) {
        this.eggs.look(box, EggScene.FRONT);
    }

    /** Saves a picture of this moment; no tick passes before it. */
    Path picture(String name) {
        this.eggs.context.runOnClient(client -> {
            // Each death of a dinosaur writes a line.
            client.gui.hud.getChat().clearMessages(false);
            showHitboxes(client);
        });
        return ClientGameTestScreenshots.capture(this.eggs.context, name);
    }

    // The animals.

    /** Spawns a still animal with a clean genome. */
    UUID spawn(Body body, double fraction, Vec3 feet) {
        return spawn(body, body.cleanGenome(), fraction, feet);
    }

    /**
     * Spawns a still animal of a growth fraction, side-on, and waits until the client shows it. It
     * plays its main idle clip only, with the head up, as an animal of a herd that travels does.
     */
    UUID spawn(Body body, DinoData genome, double fraction, Vec3 feet) {
        UUID id =
                this.eggs.onServer(level -> {
                    Dinosaur animal = body.type().create(level, EntitySpawnReason.COMMAND);
                    require(animal != null, "Could not make a " + body);
                    animal.snapTo(feet.x, feet.y, feet.z, SIDE_ON, 0);
                    // With no AI the server leaves the value of the herd as it is.
                    animal.setNoAi(true);
                    animal.getEntityData().set(Dinosaur.HERD_TRAVELS, true);
                    animal.prepareSpawn(genome, fraction);
                    require(level.addFreshEntity(animal), body + " did not spawn at " + feet);
                    return animal.getUUID();
                });
        this.eggs.context.waitFor(
                client -> client.level.getEntity(id) instanceof Dinosaur, CLIENT_TIMEOUT_TICKS);
        // The body eases into a turn on both sides.
        this.eggs
                .world
                .getServer()
                .waitFor(server -> turn(server.overworld(), id), CLIENT_TIMEOUT_TICKS);
        this.eggs.context.waitFor(client -> turn(client.level, id), CLIENT_TIMEOUT_TICKS);
        return id;
    }

    private static boolean turn(Level level, UUID id) {
        Dinosaur animal = EggScene.dinosaur(level, id);
        boolean isTurned =
                Mth.degreesDifferenceAbs(animal.yBodyRot, SIDE_ON) < 0.5F
                        && Mth.degreesDifferenceAbs(animal.yBodyRotO, SIDE_ON) < 0.5F;
        animal.setYRot(SIDE_ON);
        animal.setYBodyRot(SIDE_ON);
        animal.setYHeadRot(SIDE_ON);
        return isTurned;
    }

    /** Sets the size mode that new animals get; returns the one before. */
    boolean setScaleMode(boolean isOn) {
        return this.eggs.onServer(level -> {
            boolean before = NublarConfig.useScaleAttribute();
            NublarConfig.USE_SCALE_ATTRIBUTE.set(isOn);
            return before;
        });
    }

    /** Takes an animal out of the world and waits for the client. */
    void discard(UUID id) {
        change(id, Dinosaur::discard);
        this.eggs.context.waitFor(client -> client.level.getEntity(id) == null);
    }

    /** Changes a living animal on the server. */
    void change(UUID id, Consumer<Dinosaur> step) {
        change(level -> step.accept(EggScene.dinosaur(level, id)));
    }

    /** Changes the overworld on the server. */
    void change(Consumer<ServerLevel> step) {
        this.eggs.world.getServer().runOnServer(server -> step.accept(server.overworld()));
    }

    /** Runs a step on the client with a living animal. */
    <T> T onClient(UUID id, ClientStep<T> step) {
        return this.eggs.context.computeOnClient(
                client -> step.run(client, EggScene.dinosaur(client.level, id)));
    }

    /**
     * Waits until the hitbox of the client's animal, by which it walks, has this height.
     *
     * @throws IllegalStateException with the height that the client has, when it never gets there
     */
    void awaitHeight(UUID id, double blocks) {
        double tolerance = 0.002;
        double height = Double.NaN;
        for (int tick = 0; tick < CLIENT_TIMEOUT_TICKS; tick++) {
            height = onClient(id, (client, animal) -> (double) animal.getBbHeight());
            if (Math.abs(height - blocks) < tolerance) {
                return;
            }
            this.eggs.context.waitTick();
        }
        throw new IllegalStateException(
                "The hitbox on the client is " + height + " blocks high, not " + blocks);
    }

    /**
     * Makes an animal that is in no world, of the adult size of its species, with no clip playing.
     * Client thread only.
     */
    static Dinosaur display(Minecraft client, Body body, DinoData genome) {
        var made =
                body.type()
                        .create(client.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        require(made != null, "Could not make a " + body);
        made.setId(DISPLAY_ID);
        made.getEntityData().set(Dinosaur.SIZE_RATIO, 1F);
        made.setDinoData(genome);
        made.tickCount = 0;
        made.setYRot(SIDE_ON);
        made.yBodyRot = SIDE_ON;
        made.yBodyRotO = SIDE_ON;
        made.yHeadRot = SIDE_ON;
        made.yHeadRotO = SIDE_ON;
        return made;
    }

    /** Returns a genome of the species whose clone rolled this size. */
    static DinoData sized(Body body, double factor) {
        CloneVariation none = CloneVariation.EMPTY;
        return body.cleanGenome()
                .withVariation(
                        new CloneVariation(
                                none.statFactors(),
                                factor,
                                none.gender(),
                                none.riskBehaviour(),
                                none.randomGenePercents(),
                                none.layerColours()));
    }

    /**
     * Work on the client thread with one of its animals.
     *
     * @param <T> the type of the result
     */
    @FunctionalInterface
    interface ClientStep<T> {
        /** Runs with the game and the animal. */
        T run(Minecraft client, Dinosaur animal);
    }

    /**
     * The adult bodies of the seven species, in blocks. The numbers are written here, so that a wrong
     * number of the game does not check itself.
     */
    enum Body {
        TYRANNOSAURUS(3.81, 4.023, 6.194, 0.03, 0.01, 0.95),
        VELOCIRAPTOR(1.53, 2.094, 3.104, 0.1, 0.05, 0.4),
        DILOPHOSAURUS(2.43, 3.014, 4.129, 0.03, 0.01, 0.55),
        GALLIMIMUS(2.39, 3.301, 2.950, 0.03, 0.01, 0.4),
        TRICERATOPS(2.81, 2.992, 3.887, 0.03, 0.01, 0.85),
        BRACHIOSAURUS(5.96, 12.411, 7.816, 0.03, 0.01, 1.4),
        /** With the Tubicen crest, the highest one ({@link #cleanGenome}). */
        PARASAUROLOPHUS(3.77, 4.308, 5.820, 0.03, 0.01, 0.98);

        /** The height of the hitbox, by which the animal walks, in both size modes. */
        final double boxHeight;

        /** The height of the drawn model in its rest pose. */
        final double modelTop;

        /** From the middle of the animal to the farthest end of the model. */
        final double reach;

        /** How far the main idle clip moves the top of the model, as a share of its height. */
        final double idleHead;

        /** How far the main idle clip moves the lowest corner of the model, as such a share. */
        final double idleFeet;

        /** The radius of the shadow on the ground. */
        final double shadowRadius;

        Body(
                double boxHeight,
                double modelTop,
                double reach,
                double idleHead,
                double idleFeet,
                double shadowRadius) {
            this.boxHeight = boxHeight;
            this.modelTop = modelTop;
            this.reach = reach;
            this.idleHead = idleHead;
            this.idleFeet = idleFeet;
            this.shadowRadius = shadowRadius;
        }

        EntityType<? extends Dinosaur> type() {
            return switch (this) {
                case TYRANNOSAURUS -> EntityInit.TYRANNOSAURUS_REX.get();
                case VELOCIRAPTOR -> EntityInit.VELOCIRAPTOR.get();
                case DILOPHOSAURUS -> EntityInit.DILOPHOSAURUS.get();
                case GALLIMIMUS -> EntityInit.GALLIMIMUS.get();
                case TRICERATOPS -> EntityInit.TRICERATOPS.get();
                case BRACHIOSAURUS -> EntityInit.BRACHIOSAURUS.get();
                case PARASAUROLOPHUS -> EntityInit.PARASAUROLOPHUS.get();
            };
        }

        /** Returns a clean genome. The one of a Parasaurolophus names a crest, or the UUID picks. */
        DinoData cleanGenome() {
            DinoData genome = DefaultBase.cleanGenome(type());
            // The second of the three shapes.
            return CrestLook.withShownCrest(genome, new UUID(0, 1));
        }

        /** Returns the box round the model of an animal of a size ratio that stands side-on. */
        AABB sideView(Vec3 feet, double ratio) {
            double half = this.reach * ratio;
            double top = Math.max(this.boxHeight, this.modelTop) * ratio;
            double depth = half / 4;
            return new AABB(
                    feet.x - half,
                    feet.y,
                    feet.z - depth,
                    feet.x + half,
                    feet.y + top,
                    feet.z + depth);
        }
    }
}
