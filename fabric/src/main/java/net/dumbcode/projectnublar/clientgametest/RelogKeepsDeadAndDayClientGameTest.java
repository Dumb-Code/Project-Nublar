package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Saves and reopens a day-three world with two Velociraptors that have empty hunger bars. One is at
 * its last day without food and starves, and the log-out comes in the middle of its death: after the
 * log-in it does not live again, but goes on to die and becomes a carcass. The other one lives, with
 * the same needs as before.
 *
 * <ul>
 * <li>{@code m0fix_relog_before_living.png} shows the hungry, thirsty raptor standing.</li>
 * <li>{@code m0fix_relog_before_dead.png} shows the starved raptor as it falls.</li>
 * <li>{@code m0fix_relog_after_dead.png} shows the carcass of the starved raptor.</li>
 * <li>{@code m0fix_relog_after_living.png} shows the same living raptor standing.</li>
 * </ul>
 */
public final class RelogKeepsDeadAndDayClientGameTest implements FabricClientGameTest {
    private static final int DAY = 3;
    private static final int CLOCK_TICKS = 73_000;
    private static final long FUTURE_THIRST_TICK = 20_000L;
    private static final UUID STARVED_RAPTOR = new UUID(0, 1);
    private static final UUID LIVING_RAPTOR = new UUID(0, 2);
    private static final int DAYS_WITHOUT_FOOD = 2;
    /** The {@code max_days_without_food} of a Velociraptor: its next hunger tick kills it. */
    private static final int LAST_DAY_WITHOUT_FOOD = 7;
    private static final int DAYS_WITHOUT_WATER = 1;
    /** The death of a raptor, its clip of 35 ticks and 8 more: after it the raptor is a carcass. */
    private static final int DEATH_TICKS = 43;
    /** From the death to its picture: the raptor falls, and there is time left to save it as it dies. */
    private static final int DEATH_PICTURE_TICKS = 10;
    /** Longer than the death clip, so the raptor that was saved as it died is a carcass. */
    private static final int POSE_SETTLE_TICKS = 45;
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final List<String> SAVED_NEED_KEYS = List.of("day_count", "hunger_times",
            "thirst_times", "days_without_food", "days_without_water");

    /** Checks the same animals before saving and after reopening the single-player world. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(RelogKeepsDeadAndDayClientGameTest.class)) {
            checkRelog(context);
        }
        // Reports the template mismatches of the entrypoints up to this one, also when its world is
        // skipped. ConduitLookClientGameTest reports those of the F1.11 entrypoints after it.
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void checkRelog(ClientGameTestContext context) {
        TestWorldSave save;
        CompoundTag before;
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(settings -> {
                    ClientGameTestScreenshots.configureWorld(settings);
                    settings.getGameRules().set(GameRules.ADVANCE_TIME, false, null);
                })
                .create()) {
            setUpLivingRaptor(context, world);
            captureLiving(context, world, "m0fix_relog_before");
            before = readSavedState(world);
            checkFixture(before);
            // Last, because the raptor is a carcass soon after its death.
            starveRaptor(context, world);
            ClientGameTestScreenshots.requireEntityInView(context, STARVED_RAPTOR,
                    "m0fix_relog_before_dead");
            ClientGameTestScreenshots.capture(context, "m0fix_relog_before_dead");
            requireDying(world);
            save = world.getWorldSave();
        }

        try (TestSingleplayerContext world = save.open()) {
            waitForPose(context, world);
            CompoundTag after = readSavedState(world);
            checkPreservedNeeds(before, after);
            UUID carcass = requireCarcass(world);
            aimAtTheDead(context, world);
            ClientGameTestScreenshots.requireEntityInView(context, carcass, "m0fix_relog_after_dead");
            ClientGameTestScreenshots.capture(context, "m0fix_relog_after_dead");
            captureLiving(context, world, "m0fix_relog_after");
        }
    }

    private static void setUpLivingRaptor(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("tp @p -3.5 -60 -4.5 0 12");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("time set " + CLOCK_TICKS);
        // It has only future hunger times, so it does not starve.
        world.getServer().runCommand("summon projectnublar:velociraptor 3.5 -60 0.5"
                + " {UUID:[I;0,0,0,2],NoAI:1b,Rotation:[90.0f,0.0f],hunger_bar:0.0f,"
                + "day_count:" + DAY + ",hunger_times:[12000L,16000L],"
                + "thirst_times:[" + FUTURE_THIRST_TICK + "L],"
                + "days_without_food:" + DAYS_WITHOUT_FOOD
                + ",days_without_water:" + DAYS_WITHOUT_WATER + "}");
        waitForPose(context, world);

        // A real thirst tick establishes the flag independently of the reload code.
        world.getServer().runOnServer(server -> {
            VelociraptorEntity raptor = requireRaptor(server.overworld(), LIVING_RAPTOR);
            DinoNeedsUtils.tickThirst(raptor, DAYS_WITHOUT_WATER,
                    raptor.getSpeciesData().carriedOver().maxDaysWithoutWater());
        });
    }

    /** Aims the camera first, so that the picture comes while the raptor falls. */
    private static void starveRaptor(ClientGameTestContext context, TestSingleplayerContext world) {
        aimAtTheDead(context, world);
        // The due hunger tick starves this raptor at once.
        world.getServer().runCommand("summon projectnublar:velociraptor -3.5 -60 0.5"
                + " {UUID:[I;0,0,0,1],NoAI:1b,Rotation:[90.0f,0.0f],hunger_bar:0.0f,"
                + "day_count:" + DAY + ",hunger_times:[1000L],"
                + "days_without_food:" + LAST_DAY_WITHOUT_FOOD + "}");
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        context.waitTicks(DEATH_PICTURE_TICKS);
        // The starvation broadcast is expected. Clear it once after the death packet arrives.
        context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
    }

    private static void waitForPose(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getConnection().waitForChunksRender();
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        context.waitTicks(POSE_SETTLE_TICKS);
    }

    private static void aimAtTheDead(ClientGameTestContext context, TestSingleplayerContext world) {
        aimCamera(context, world, "tp @p -3.5 -60 -4.5 0 12");
    }

    private static void captureLiving(ClientGameTestContext context, TestSingleplayerContext world,
                                      String phase) {
        aimCamera(context, world, "tp @p 3.5 -60 -4.5 0 12");
        ClientGameTestScreenshots.requireEntityInView(context, LIVING_RAPTOR, phase + "_living");
        ClientGameTestScreenshots.capture(context, phase + "_living");
    }

    private static void aimCamera(ClientGameTestContext context, TestSingleplayerContext world,
                                  String command) {
        world.getServer().runCommand(command);
        world.getConnection().waitForClientboundPackets();
        context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    /** The starved raptor is dead, and its death clip is not over: the save holds it in this state. */
    private static void requireDying(TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            VelociraptorEntity dead = requireRaptor(server.overworld(), STARVED_RAPTOR);
            require(dead.isDeadOrDying() && !dead.isAlive() && dead.getHealth() == 0.0F,
                    "Expected the starved raptor to be dead with health 0, got "
                            + dead.getHealth() + " and isAlive=" + dead.isAlive());
            require(dead.deathTime > 0 && dead.deathTime < DEATH_TICKS,
                    "Expected the starved raptor in its " + DEATH_TICKS + " death ticks, got "
                            + dead.deathTime);
        });
    }

    /** The starved raptor is gone and left one carcass. Returns the UUID of the carcass. */
    private static UUID requireCarcass(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            ServerLevel level = server.overworld();
            require(level.getEntity(STARVED_RAPTOR) == null,
                    "The starved raptor is still in the world after the relog");
            List<? extends CarcassEntity> carcasses = level.getEntities(
                    EntityTypeTest.forClass(CarcassEntity.class),
                    carcass -> carcass.animalId().filter(STARVED_RAPTOR::equals).isPresent());
            require(carcasses.size() == 1,
                    "Expected one carcass of the starved raptor, got " + carcasses.size());
            return carcasses.getFirst().getUUID();
        });
    }

    /** Checks the clock and the living raptor, and returns the living raptor as the game saves it. */
    private static CompoundTag readSavedState(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            ServerLevel level = server.overworld();
            require(level.getOverworldClockTime() == CLOCK_TICKS,
                    "Expected day-three clock " + CLOCK_TICKS + ", got "
                            + level.getOverworldClockTime());
            VelociraptorEntity living = requireRaptor(level, LIVING_RAPTOR);
            require(living.isAlive(), "Expected the hungry raptor to live, health="
                    + living.getHealth());
            require(living.getBrain().hasMemoryValue(MemoryModuleTypeInit.IS_THIRSTY.get()),
                    "Expected IS_THIRSTY for the living raptor");

            TagValueOutput output = TagValueOutput.createWithContext(
                    ProblemReporter.DISCARDING, level.registryAccess());
            living.saveWithoutId(output);
            CompoundTag saved = output.buildResult();
            float hunger = saved.getFloatOr("hunger_bar", Float.NaN);
            float thirst = saved.getFloatOr("thirst_bar", Float.NaN);
            float maxThirst = DinoNeedsUtils.getMaxThirst(living);
            require(hunger == 0.0F, "Expected hunger_bar 0, got " + hunger);
            require(thirst > 0.0F && thirst < maxThirst,
                    "Expected thirst_bar between 0 and " + maxThirst + ", got " + thirst);
            ListTag thirstTimes = saved.getListOrEmpty("thirst_times");
            require(thirstTimes.size() == 1
                            && thirstTimes.get(0).equals(LongTag.valueOf(FUTURE_THIRST_TICK)),
                    "Expected thirst_times [" + FUTURE_THIRST_TICK + "], got " + thirstTimes);
            return saved;
        });
    }

    private static VelociraptorEntity requireRaptor(ServerLevel level, UUID id) {
        if (level.getEntity(id) instanceof VelociraptorEntity raptor) {
            return raptor;
        }
        throw new IllegalStateException("Missing Velociraptor UUID " + id);
    }

    private static void checkFixture(CompoundTag saved) {
        require(saved.getIntOr("day_count", -1) == DAY,
                "Expected day_count " + DAY + ", got " + saved.get("day_count"));
        require(saved.getIntOr("days_without_food", -1) == DAYS_WITHOUT_FOOD,
                "Unexpected days_without_food before relog: " + saved.get("days_without_food"));
        require(saved.getIntOr("days_without_water", -1) == DAYS_WITHOUT_WATER,
                "Unexpected days_without_water before relog: " + saved.get("days_without_water"));
        require(saved.getList("hunger_times").map(ListTag::size).orElse(-1) == 2,
                "Expected two future hunger_times, got " + saved.get("hunger_times"));
    }

    private static void checkPreservedNeeds(CompoundTag before, CompoundTag after) {
        for (String key : SAVED_NEED_KEYS) {
            Tag expected = before.get(key);
            Tag actual = after.get(key);
            require(expected != null && expected.equals(actual),
                    "Relog changed " + key + " from " + expected + " to " + actual);
        }
        float beforeThirst = before.getFloatOr("thirst_bar", Float.NaN);
        float afterThirst = after.getFloatOr("thirst_bar", Float.NaN);
        require(afterThirst >= beforeThirst,
                "Relog lowered thirst_bar from " + beforeThirst + " to " + afterThirst);
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }
}
