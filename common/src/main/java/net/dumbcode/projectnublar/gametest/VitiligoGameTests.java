package net.dumbcode.projectnublar.gametest;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Chimera;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.HalfLook;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook.Vitiligo;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoPattern;
import net.dumbcode.projectnublar.api.dinosaur.VitiligoRoll;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.PigmentRates;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

/**
 * GameTests of the vitiligo and of the chimeras (F2.4): the white flecks of some adults, and the
 * animals that look like two. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case.
 *
 * <p>An animal gets vitiligo by its id, so each test looks for an id with the days that it needs,
 * by the chances of the loaded server file.
 */
public final class VitiligoGameTests {
    private static final long DAY = GrowthCurve.TICKS_PER_DAY;

    /** One animal in 500 has its first hit on a given day. */
    private static final int MAX_IDS = 50_000;

    /** One egg in 500 is a chimera. */
    private static final int MAX_EGGS = 20_000;

    /** Some ticks after a load: more than one growth pass. */
    private static final int SETTLE_TICKS = 12;

    /** More damage than any animal has health. */
    private static final float DEADLY = 100_000F;

    private VitiligoGameTests() {
        throw new AssertionError("No VitiligoGameTests instances");
    }

    /**
     * An adult that gets vitiligo on day 2 has it from the start of that day, with the values of
     * its id, and the same one after a save and a load and on each later day. It did not hatch, so
     * it gets the strength for its eyes on that day too.
     */
    public static void anAdultWithAStartedVitiligoKeepsItOverSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = adult(helper, type, idWithHitOn(helper, type, 2, "started"));
        adult.shiftBirthStamp(DAY);
        helper.assertTrue(vitiligoOf(adult).isEmpty(), "vitiligo on day 1");
        adult.shiftBirthStamp(DAY + 700);

        Vitiligo started = theVitiligoOf(helper, adult, "on day 2");
        helper.assertValueEqual(
                started.startTick(), GrowthClock.now(helper.getLevel()) - 700, "the start");
        HalfLook look = adult.getDinoData().variation().pigmentLook().main();
        helper.assertTrue(look.strength() > 0, "an animal with no strength");
        Dinosaur loaded = GenomeHatchGameTests.reloadedAs(helper, type, adult, adult.getUUID());
        // Before its first growth pass, which would roll a lost vitiligo again with equal values.
        helper.assertValueEqual(
                theVitiligoOf(helper, loaded, "in the save"), started, "the saved vitiligo");
        helper.assertValueEqual(
                loaded.getDinoData().variation().pigmentLook().main(), look, "the saved look");

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    theVitiligoOf(helper, loaded, "after the load"),
                                    started,
                                    "the vitiligo after a load");
                            loaded.shiftBirthStamp(20 * DAY);
                            helper.assertValueEqual(
                                    theVitiligoOf(helper, loaded, "20 days later"),
                                    started,
                                    "the vitiligo 20 days later");
                        })
                .thenSucceed();
    }

    /**
     * An adult whose first hit is on day 4 has no vitiligo on day 3, and none after a save and a
     * load on that day, however often a growth pass asks. On day 4 it gets it.
     */
    public static void anAdultThatMissedTodayDoesNotRollAgainAfterSaveAndLoad(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = adult(helper, type, idWithHitOn(helper, type, 4, "missed"));
        adult.shiftBirthStamp(3 * DAY + 100);
        helper.assertTrue(vitiligoOf(adult).isEmpty(), "vitiligo on day 3");

        Dinosaur loaded = GenomeHatchGameTests.reloadedAs(helper, type, adult, adult.getUUID());

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            for (int pass = 0; pass < 1_000; pass++) {
                                loaded.shiftBirthStamp(0);
                            }
                            helper.assertTrue(
                                    vitiligoOf(loaded).isEmpty(), "vitiligo on day 3 by a load");
                            loaded.shiftBirthStamp(DAY);
                            theVitiligoOf(helper, loaded, "on day 4");
                        })
                .thenSucceed();
    }

    /** The first egg of a list of ids that hatches a chimera, and its animal after a load. */
    public static void aChimeraKeepsItsSecondHalfAndItsEyeOverSaveAndLoad(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        DinoData clone = chimeraClone(helper, type);
        Chimera second = clone.variation().pigmentLook().chimera().orElseThrow();
        helper.assertFalse(second.colours().isEmpty(), "a second half with no colours");
        helper.assertTrue(second.look().strength() > 0, "a second half with no strength");
        Dinosaur hatched = GenomeGameTests.hatch(helper, type, genome -> {});
        hatched.setDinoData(clone);

        Dinosaur loaded = GenomeHatchGameTests.reloadedAs(helper, type, hatched, UUID.randomUUID());

        Chimera kept =
                loaded.getDinoData()
                        .variation()
                        .pigmentLook()
                        .chimera()
                        .orElseThrow(() -> helper.assertionException("no chimera after the load"));
        helper.assertValueEqual(kept.eyeColour(), 0x8EDBEE, "the eye colour");
        helper.assertValueEqual(kept.eye(), second.eye(), "the eye");
        helper.assertValueEqual(kept.split(), second.split(), "the split");
        helper.assertValueEqual(kept, second, "the second half");
        helper.succeed();
    }

    private static DinoData chimeraClone(GameTestHelper helper, EntityType<?> type) {
        DinoData egg = DefaultBase.cleanGenome(type);
        SpeciesData species = SpeciesRegistry.get(type);
        for (int i = 0; i < MAX_EGGS; i++) {
            EggHatch.Result baby = EggHatch.roll(egg, species, id("chimera", i), EggOrigin.LAB);
            if (baby.hatched() && baby.rolled().variation().pigmentLook().chimera().isPresent()) {
                return baby.rolled();
            }
        }
        throw helper.assertionException("no chimera in " + MAX_EGGS + " eggs");
    }

    /**
     * A vitiligo that spreads by a step in 10,000 ticks is at step 2, and after a night of 30,000
     * skipped ticks at step 5: on the server, and on a client that knows only the synced genome,
     * the game time and the skipped ticks.
     */
    public static void theClientComputesTheSameStepAsTheServer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur adult =
                spreading(helper, EntityInit.VELOCIRAPTOR.get(), "client", 25_000, 160_000);
        checkStepOnBothSides(helper, adult, 2);

        GrowthGameTests.skipTicks(helper, 30_000);

        checkStepOnBothSides(helper, adult, 5);
        helper.assertTrue(GrowthClock.get(level.getServer()).skippedTicks() > 0, "no skip");
        helper.succeed();
    }

    private static void checkStepOnBothSides(GameTestHelper helper, Dinosaur adult, int step) {
        ServerLevel level = helper.getLevel();
        helper.assertValueEqual(stepOf(adult), step, "the step on the server");
        GrowthClock.acceptSynced(GrowthClock.get(level.getServer()).skippedTicks());
        try {
            Dinosaur copy =
                    (Dinosaur)
                            adult.getType()
                                    .create(new ClientSideLevel(level), EntitySpawnReason.LOAD);
            var synced = adult.getEntityData().getNonDefaultValues();
            helper.assertTrue(copy != null && synced != null, "no copy on a client");
            copy.getEntityData().assignValues(synced);
            helper.assertValueEqual(stepOf(copy), step, "the step on a client");
        } finally {
            GrowthClock.clearSynced();
        }
    }

    /**
     * An animal dies at step 5 of a spread with a step in each 100 ticks. It keeps that step from
     * its death on, also when many nights pass in its death clip. Its body has it after the clip,
     * after 300 more ticks and after a save and a load.
     */
    public static void aCarcassKeepsTheVitiligoStepOfTheDeath(GameTestHelper helper) {
        Dinosaur adult = spreading(helper, EntityInit.VELOCIRAPTOR.get(), "carcass", 590, 1_600);
        helper.assertValueEqual(stepOf(adult), 5, "the step at the death");
        ServerLevel level = helper.getLevel();
        adult.hurtServer(level, level.damageSources().genericKill(), DEADLY);
        helper.assertTrue(adult.isDeadOrDying(), "the animal lives");
        helper.assertValueEqual(
                adult.getDinoData()
                        .variation()
                        .pigmentLook()
                        .vitiligoStep(GrowthClock.now(level) + 10 * DAY),
                5,
                "the step of the dying animal ten nights later");

        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                CarcassGameTests.carcasses(helper).size(), 1, "the carcasses"))
                .thenExecute(() -> checkCarcass(helper, "after the death clip"))
                .thenExecuteAfter(300, () -> checkCarcass(helper, "300 ticks later"))
                .thenExecute(() -> CarcassGameTests.reload(helper))
                .thenExecuteAfter(SETTLE_TICKS, () -> checkCarcass(helper, "after a load"))
                .thenExecute(
                        () -> CarcassGameTests.carcasses(helper).forEach(CarcassEntity::discard))
                .thenSucceed();
    }

    private static void checkCarcass(GameTestHelper helper, String when) {
        List<CarcassEntity> carcasses = CarcassGameTests.carcasses(helper);
        helper.assertValueEqual(carcasses.size(), 1, "the carcasses " + when);
        PigmentLook look = carcasses.getFirst().displayGenome(0).variation().pigmentLook();
        helper.assertValueEqual(
                look.vitiligoStep(GrowthClock.now(helper.getLevel())), 5, "the step " + when);
    }

    /**
     * A Triceratops under a low roof has the age of an adult and the size of a young one. Its days
     * count by its age, so it gets its vitiligo on day 2 as every other adult.
     */
    public static void aHeldAnimalCountsItsAdultDaysByItsAge(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos roof = GrowthGameTests.MIDDLE.above(2);
        GrowthGameTests.placeRoof(helper, roof, Blocks.STONE.defaultBlockState());
        Dinosaur held = GrowthGameTests.create(helper, type);
        held.setUUID(idWithHitOn(helper, type, 2, "held"));
        GrowthGameTests.place(
                helper, held, GrowthGameTests.MIDDLE, DefaultBase.cleanGenome(type), 0.25);

        held.setGrowthFraction(1);
        held.shiftBirthStamp(DAY);
        helper.assertTrue(vitiligoOf(held).isEmpty(), "vitiligo on day 1");
        held.shiftBirthStamp(DAY);

        helper.assertTrue(held.getBbHeight() < 2, "the animal is " + held.getBbHeight() + " high");
        theVitiligoOf(helper, held, "of a held animal on day 2");
        helper.succeed();
    }

    // For this and other tests.

    /**
     * Returns a fixed id of an animal with an unedited genome that gets vitiligo first on this day
     * as an adult, by the chances of the loaded server file.
     *
     * @param day the day, or {@link VitiligoRoll#NO_DAY} for an animal that never gets it
     * @param name the name of the test: two animals of one level cannot have one id
     */
    static UUID idWithHitOn(GameTestHelper helper, EntityType<?> type, int day, String name) {
        DinoData genome = DefaultBase.cleanGenome(type);
        PigmentRates rates = NublarConfig.appearance().pigmentRates();
        int lastDay = rates.vitiligoWindowDays() - 1;
        for (int i = 0; i < MAX_IDS; i++) {
            UUID id = id("vitiligo-" + name, i);
            int hit =
                    VitiligoRoll.hitDay(
                            genome, id, lastDay, 1, NublarConfig.editing().gates(), rates);
            if (hit == day) {
                return id;
            }
        }
        throw helper.assertionException("no animal with its first hit on day " + day);
    }

    private static UUID id(String name, int number) {
        return UUID.nameUUIDFromBytes((name + "-" + number).getBytes(StandardCharsets.UTF_8));
    }

    /** The rolled values of an animal without the vitiligo that it got as an adult. */
    static CloneVariation withoutVitiligo(CloneVariation rolled) {
        PigmentLook look = rolled.pigmentLook();
        return new CloneVariation(
                rolled.statFactors(),
                rolled.sizeFactor(),
                rolled.gender(),
                rolled.riskBehaviour(),
                rolled.randomGenePercents(),
                rolled.layerColours(),
                rolled.horns(),
                rolled.yellowTips(),
                rolled.coloursEdited(),
                new PigmentLook(look.main(), Optional.empty(), look.chimera()));
    }

    /** An animal with this id on its first day as an adult. */
    private static Dinosaur adult(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, UUID id) {
        return adult(helper, type, id, DefaultBase.cleanGenome(type));
    }

    private static Dinosaur adult(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, UUID id, DinoData genome) {
        Dinosaur animal = GrowthGameTests.create(helper, type);
        animal.setUUID(id);
        return GrowthGameTests.place(helper, animal, GrowthGameTests.MIDDLE, genome, 1);
    }

    /** An adult whose vitiligo started some ticks ago. */
    private static Dinosaur spreading(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            String name,
            int ticksAgo,
            int spreadTicks) {
        long start = GrowthClock.now(helper.getLevel()) - ticksAgo;
        Vitiligo vitiligo = new Vitiligo(VitiligoPattern.FACE_FIRST, start, 9, 0.2, spreadTicks, 1);
        return adult(
                helper,
                type,
                id("spreading-" + name, 0),
                VitiligoRoll.with(DefaultBase.cleanGenome(type), vitiligo));
    }

    private static int stepOf(Dinosaur animal) {
        return animal.getDinoData()
                .variation()
                .pigmentLook()
                .vitiligoStep(GrowthClock.now(animal.level()));
    }

    private static Optional<Vitiligo> vitiligoOf(Dinosaur animal) {
        return animal.getDinoData().variation().pigmentLook().vitiligo();
    }

    private static Vitiligo theVitiligoOf(GameTestHelper helper, Dinosaur animal, String when) {
        return vitiligoOf(animal)
                .orElseThrow(() -> helper.assertionException("no vitiligo " + when));
    }
}
