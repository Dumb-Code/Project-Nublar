package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One herd of adult Gallimimus that goes from west to east over flat grass, seen from above. The
 * first animal leads. GameTest thread only: each method schedules its own work on the client or the
 * server.
 */
final class HerdScene {
    /** The row that the herd follows: the line between two rows of blocks, and so between walls. */
    static final double MIDDLE = 13;

    /** Between two animals of the start grid. */
    private static final double START_STEP = 2.4;

    private static final int START_ROWS = 6;
    private static final double LEADER_AGGRESSION = 50;
    private static final int FORMING_ROUNDS = 4;

    /** From here no way leads round the wall for the search of a leg. */
    private static final int WALL_HALF_LENGTH = 48;

    private static final int WALL_TOP = GROUND_Y + 3;

    /** The land that stays loaded reaches this far past the goal and beside the row. */
    private static final int LOADED_BLOCKS = 32;

    /** Two animals walk side by side when they are closer than this along the way. */
    private static final double ABREAST_BLOCKS = 1;

    /** The camera shows this much ground round the herd. */
    private static final double PICTURE_MARGIN = 6;

    final AnimalScene scene;
    private final List<UUID> ids = new ArrayList<>();
    private @Nullable BodySpine spine;

    HerdScene(AnimalScene scene, int goalX) {
        this.scene = scene;
        scene.input.command(
                "forceload add %d %d %d %d"
                        .formatted(
                                -LOADED_BLOCKS,
                                (int) MIDDLE - LOADED_BLOCKS,
                                goalX + LOADED_BLOCKS,
                                (int) MIDDLE + LOADED_BLOCKS));
    }

    // The place and the animals.

    /** Builds a wall across the way, with a gap 2 blocks wide in the middle. */
    void buildWall(int firstX, int lastX) {
        int gap = (int) MIDDLE;
        this.scene.fill(
                new BlockPos(firstX, GROUND_Y, gap - WALL_HALF_LENGTH),
                new BlockPos(lastX, WALL_TOP, gap - 2),
                Blocks.STONE);
        this.scene.fill(
                new BlockPos(firstX, GROUND_Y, gap + 1),
                new BlockPos(lastX, WALL_TOP, gap + WALL_HALF_LENGTH),
                Blocks.STONE);
    }

    /**
     * Adds animals from first to last of a grid that ends at x 14, the leader in the middle of its
     * east side.
     *
     * @param social the edit of the Social gene in percent
     */
    void spawn(int count, int gridSize, double social) {
        List<Vec3> places = startPlaces(gridSize);
        int first = this.ids.size();
        for (Vec3 place : places.subList(first, first + count)) {
            double aggression = this.ids.isEmpty() ? LEADER_AGGRESSION : 0;
            this.ids.add(
                    this.scene
                            .world
                            .getServer()
                            .computeOnServer(server ->
                                    spawn(server.overworld(), place, aggression, social)));
        }
        this.scene.context.waitFor(
                client -> this.ids.stream().allMatch(id -> client.level.getEntity(id) != null));
    }

    private static List<Vec3> startPlaces(int count) {
        List<Vec3> places = new ArrayList<>();
        int columns = Math.ceilDiv(count, START_ROWS);
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < START_ROWS; row++) {
                double beside = (row - (START_ROWS - 1) / 2.0) * START_STEP;
                places.add(new Vec3(14 - column * START_STEP, GROUND_Y, MIDDLE + beside));
            }
        }
        places.sort(
                Comparator.comparingDouble((Vec3 place) -> -place.x)
                        .thenComparingDouble(place -> Math.abs(place.z - MIDDLE)));
        return places;
    }

    private static UUID spawn(ServerLevel level, Vec3 place, double aggression, double social) {
        Dinosaur animal = EntityInit.GALLIMIMUS.get().create(level, EntitySpawnReason.EVENT);
        require(animal != null, "No Gallimimus");
        animal.snapTo(place.x, place.y, place.z, AnimalScene.EAST, 0F);
        animal.setYBodyRot(AnimalScene.EAST);
        animal.setYHeadRot(AnimalScene.EAST);
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.GALLIMIMUS.get());
        genome.setBasePercentage(100);
        genome.setGeneValue(GeneInit.GENDER.get(), 1D);
        genome.setGeneValue(GeneInit.AGGRESSION.get(), aggression);
        genome.setGeneValue(GeneInit.SOCIAL.get(), social);
        animal.prepareSpawn(genome, 1);
        require(level.addFreshEntity(animal), animal + " was not added");
        return animal.getUUID();
    }

    /**
     * Lets the animals join, as the behaviour of each does it, and checks that they are one herd.
     */
    void formHerd() {
        onHerdServer(animals -> {
            ServerLevel level = (ServerLevel) animals.getFirst().level();
            for (int round = 0; round < FORMING_ROUNDS; round++) {
                for (Dinosaur animal : animals) {
                    new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
                }
            }
            DinoGroup herd = GroupManager.groupOf(animals.getFirst());
            require(
                    herd != null
                            && herd.size() == animals.size()
                            && animals.stream()
                                    .allMatch(animal -> GroupManager.groupOf(animal) == herd),
                    "The " + animals.size() + " are not one herd");
            this.spine = animals.getFirst().bodySpine();
            return null;
        });
    }

    /** The leader sets off for the goal. */
    void startJourney(int goalX) {
        onHerdServer(animals -> {
            Dinosaur leader = animals.getFirst();
            require(GroupManager.isLeader(leader), "Another animal leads");
            require(
                    LeaderJourney.beginRoam(leader, new Vec3(goalX, GROUND_Y, MIDDLE)),
                    "The leader starts no journey");
            return null;
        });
    }

    /** Whether the leader is still on its way. */
    boolean isOnItsWay() {
        JourneyState.Phase phase = onHerdServer(animals -> herdOf(animals).journeyPhase());
        return phase != JourneyState.Phase.SETTLING && phase != JourneyState.Phase.NONE;
    }

    /** Waits one tick. Nobody gets hungry, thirsty or tired. */
    void tick() {
        onHerdServer(animals -> {
            for (Dinosaur animal : animals) {
                DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal));
                DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal));
                DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
            }
            return null;
        });
        this.scene.context.waitTick();
    }

    // What the server knows.

    /** Computes a value from the animals of the server, the leader first. */
    <T> T onHerdServer(Function<List<Dinosaur>, T> work) {
        return this.scene
                .world
                .getServer()
                .computeOnServer(server -> work.apply(find(server.overworld()::getEntity)));
    }

    private List<Dinosaur> find(Function<UUID, @Nullable Object> level) {
        List<Dinosaur> animals = new ArrayList<>();
        for (UUID id : this.ids) {
            require(level.apply(id) instanceof Dinosaur, "An animal of the herd is not there");
            animals.add((Dinosaur) level.apply(id));
        }
        return animals;
    }

    /** Returns the herd of the animals. Server thread only. */
    static DinoGroup herdOf(List<Dinosaur> animals) {
        DinoGroup herd = GroupManager.groupOf(animals.getFirst());
        require(herd != null, "The herd is gone");
        return herd;
    }

    /** Returns how far the follower is from its slot that is farthest from it, in blocks. */
    double farthestFromSlot() {
        return onHerdServer(animals -> {
            DinoGroup herd = herdOf(animals);
            double most = 0;
            for (Dinosaur animal : animals.subList(1, animals.size())) {
                double blocks = herd.blocksFromSlot(animal);
                most = Math.max(most, Double.isNaN(blocks) ? Double.MAX_VALUE : blocks);
            }
            return most;
        });
    }

    // What the client draws.

    /** One animal of a frame: its place, and the way that its drawn body faces. */
    record Drawn(double x, double z, double dirX, double dirZ) {}

    /** Returns where the client has each animal, the leader first. */
    List<Drawn> drawn() {
        return this.scene.context.computeOnClient(this::drawnIn);
    }

    private List<Drawn> drawnIn(Minecraft client) {
        List<Drawn> places = new ArrayList<>();
        for (Dinosaur animal : find(client.level::getEntity)) {
            double yaw = Math.toRadians(animal.yBodyRot);
            places.add(new Drawn(animal.getX(), animal.getZ(), -Math.sin(yaw), Math.cos(yaw)));
        }
        return places;
    }

    /**
     * Calls a check at the end of each tick of the client, also while a picture is taken, until
     * {@link #endClientTicks}.
     */
    void onEachClientTick(Consumer<List<Drawn>> check) {
        this.scene.context.runOnClient(_ ->
                ClientTickWatch.set(client -> {
                    if (client.level != null
                            && this.ids.stream()
                                    .allMatch(id -> client.level.getEntity(id) != null)) {
                        check.accept(drawnIn(client));
                    }
                }));
    }

    /** Ends the check of {@link #onEachClientTick}. */
    void endClientTicks() {
        this.scene.context.runOnClient(_ -> ClientTickWatch.set(null));
    }

    /** Requires that the animals between two places of the way walk one behind the other. */
    void requireOneFile(List<Drawn> animals, double fromX, double toX) {
        require(this.spine != null, "The herd is not formed");
        double trunk = this.spine.chestReach() + this.spine.hipReach();
        for (Drawn animal : animals) {
            if (animal.x < fromX || animal.x > toX) {
                continue;
            }
            require(Math.abs(animal.z - MIDDLE) < 1, animal + " is not between the walls");
            for (Drawn other : animals) {
                // One that is still before the walls can come close behind the last one inside.
                boolean isInside = other.x >= fromX && other.x <= toX;
                require(
                        other == animal || !isInside || Math.abs(other.x - animal.x) >= trunk,
                        "Two are side by side between the walls: " + animal + " and " + other);
            }
        }
    }

    /** Returns the most animals that stand side by side between two places of the way. */
    static int abreast(List<Drawn> animals, double fromX, double toX) {
        int most = 0;
        for (Drawn animal : animals) {
            int count = 0;
            for (Drawn other : animals) {
                boolean isIn = other.x >= fromX && other.x <= toX;
                count += isIn && Math.abs(other.x - animal.x) < ABREAST_BLOCKS / 2 ? 1 : 0;
            }
            most = Math.max(most, animal.x >= fromX && animal.x <= toX ? count : 0);
        }
        return most;
    }

    /**
     * Returns how deep the trunks of two drawn animals are in each other, in blocks; below 0 there
     * is room between them. Seen from above a trunk is a line from the hips to the chest with a
     * round body round it.
     */
    double overlap(Drawn a, Drawn b) {
        require(this.spine != null, "The herd is not formed");
        double least = Double.MAX_VALUE;
        // The nearest points of two lines that do not cross are at an end of one of them.
        for (double end : new double[] {this.spine.chestReach(), -this.spine.hipReach()}) {
            double trunkEnd = end - Math.signum(end) * this.spine.halfWidth();
            least =
                    Math.min(
                            least,
                            blocksToTrunk(a, b.x + b.dirX * trunkEnd, b.z + b.dirZ * trunkEnd));
            least =
                    Math.min(
                            least,
                            blocksToTrunk(b, a.x + a.dirX * trunkEnd, a.z + a.dirZ * trunkEnd));
        }
        return 2 * this.spine.halfWidth() - least;
    }

    private double blocksToTrunk(Drawn animal, double x, double z) {
        double along = (x - animal.x) * animal.dirX + (z - animal.z) * animal.dirZ;
        double onTrunk =
                Math.clamp(
                        along,
                        this.spine.halfWidth() - this.spine.hipReach(),
                        this.spine.chestReach() - this.spine.halfWidth());
        return Math.hypot(
                x - animal.x - animal.dirX * onTrunk, z - animal.z - animal.dirZ * onTrunk);
    }

    // The pictures.

    /** Looks down on the whole herd, with higher x on the right. */
    void lookDown() {
        double west = Double.MAX_VALUE;
        double east = -Double.MAX_VALUE;
        double north = MIDDLE;
        double south = MIDDLE;
        for (Drawn animal : drawn()) {
            west = Math.min(west, animal.x);
            east = Math.max(east, animal.x);
            north = Math.min(north, animal.z);
            south = Math.max(south, animal.z);
        }
        this.scene.look(
                new AABB(
                        west - PICTURE_MARGIN,
                        GROUND_Y,
                        north - PICTURE_MARGIN,
                        east + PICTURE_MARGIN,
                        GROUND_Y + 1,
                        south + PICTURE_MARGIN),
                // Not straight down: the view would have no upper side.
                new Vec3(0, 1, 0.05));
    }

    /** Saves a picture from above, and notes the place of each animal in it. */
    void capture(String name) {
        lookDown();
        StringBuilder note = new StringBuilder(name).append(':');
        for (Drawn animal : drawn()) {
            note.append(String.format(Locale.ROOT, " (%.1f, %.1f)", animal.x, animal.z));
        }
        this.scene.capture(name);
        this.scene.note(note.toString());
    }
}
