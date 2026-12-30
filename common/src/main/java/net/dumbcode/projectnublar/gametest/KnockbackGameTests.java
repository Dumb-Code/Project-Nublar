package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.BodyProfile;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the body mass and of the knockback that follows from it (F2.1, D741): a hit throws a
 * hatchling as far as a pig and does not move a grown Triceratops, and a blast and a wind charge
 * push by the same share. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>The animals stand on the flat floor of the arena and keep their body physics, but have no
 * goals and no behaviours, so only the push moves them.
 */
public final class KnockbackGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos FIRST_POS = new BlockPos(6, FLOOR_Y, 8);
    private static final BlockPos SECOND_POS = new BlockPos(6, FLOOR_Y, 16);

    /** Ticks for a new animal to stand still on the floor. */
    private static final int REST_TICKS = 10;

    /** Ticks from a hit to the measure of the way that it threw the animal. */
    private static final int THROW_TICKS = 10;

    /** The power of vanilla's knockback for a hit with a sword or a hand. */
    private static final double HIT_POWER = 0.4;

    private static final float HIT_DAMAGE = 1F;

    /** The way from the middle of a blast to each of its two animals, in blocks. */
    private static final double BLAST_SIDE = 1.5;

    private static final float BLAST_RADIUS = 4F;

    private KnockbackGameTests() {
        throw new AssertionError("No KnockbackGameTests instances");
    }

    /** 425 kg against 0.22 kg: the adult has a resistance of 0.66, the hatchling none. */
    public static void anAdultVelociraptorMovesLessThan45PercentOfItsHatchling(
            GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = atRest(GrowthGameTests.spawn(helper, type, FIRST_POS, 1));
        Dinosaur hatchling = atRest(GrowthGameTests.spawn(helper, type, SECOND_POS, 0));
        hitBothThen(
                helper,
                adult,
                hatchling,
                (adultWay, hatchlingWay) -> {
                    helper.assertTrue(
                            hatchlingWay > 0.5, "the hatchling moved only " + hatchlingWay);
                    helper.assertTrue(
                            adultWay < 0.45 * hatchlingWay,
                            "the adult moved " + adultWay + ", the hatchling " + hatchlingWay);
                });
    }

    /** A hatchling has no resistance, as a pig has none. */
    public static void aHatchlingMovesAsFarAsAPig(GameTestHelper helper) {
        Dinosaur hatchling =
                atRest(GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), FIRST_POS, 0));
        LivingEntity pig = atRest(helper.spawn(EntityTypes.PIG, SECOND_POS));
        hitBothThen(
                helper,
                hatchling,
                pig,
                (hatchlingWay, pigWay) ->
                        GrowthGameTests.assertNear(
                                helper,
                                hatchlingWay / pigWay,
                                1,
                                0.1,
                                "the way of the hatchling against the pig's " + pigWay));
    }

    /** 6,940 kg: a hit does not throw a grown Triceratops. */
    public static void anAdultTriceratopsBarelyMoves(GameTestHelper helper) {
        Dinosaur triceratops =
                atRest(GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), FIRST_POS, 1));
        LivingEntity pig = atRest(helper.spawn(EntityTypes.PIG, SECOND_POS));
        hitBothThen(
                helper,
                triceratops,
                pig,
                (way, pigWay) -> {
                    helper.assertTrue(pigWay > 0.5, "the same hit moved a pig only " + pigWay);
                    helper.assertTrue(way < 0.05, "the Triceratops moved " + way);
                });
    }

    /**
     * The own step of an animal takes nothing from a push. The ways were measured before the
     * animals had such a step (F2.2 W10). A hit moves no adult of the three heavier species.
     */
    public static void aKnockbackStillMovesItAsFarAsBefore(GameTestHelper helper) {
        List<Double> before = List.of(0.468, 0.345, 0.482);
        List<EntityType<? extends Dinosaur>> species =
                List.of(
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.DILOPHOSAURUS.get());
        List<Dinosaur> adults = new ArrayList<>();
        for (int i = 0; i < species.size(); i++) {
            BlockPos place = FIRST_POS.south(4 * i);
            adults.add(atRest(GrowthGameTests.spawn(helper, species.get(i), place, 1)));
        }
        List<Vec3> starts = new ArrayList<>();
        helper.startSequence()
                .thenExecuteAfter(REST_TICKS, () -> adults.forEach(adult -> starts.add(hit(adult))))
                .thenExecuteAfter(
                        THROW_TICKS,
                        () -> {
                            for (int i = 0; i < adults.size(); i++) {
                                double way = adults.get(i).position().distanceTo(starts.get(i));
                                GrowthGameTests.assertNear(
                                        helper,
                                        way,
                                        before.get(i),
                                        0.1 * before.get(i),
                                        "the way of the " + species.get(i));
                            }
                        })
                .thenSucceed();
    }

    /**
     * An explosion and a wind charge read another attribute than a hit does. Each animal stands
     * opposite a control of the same species and size with no resistance, on the other side of the
     * blast: the first one's impulse is that of the control times 1 less its resistance.
     */
    public static void aBlastAndAWindChargePushByTheSameShare(GameTestHelper helper) {
        checkBlastShare(helper, EntityInit.VELOCIRAPTOR.get(), 0, 1, 1.0E-6);
        checkBlastShare(helper, EntityInit.VELOCIRAPTOR.get(), 1, 0.35, 0.01);
        checkBlastShare(helper, EntityInit.TRICERATOPS.get(), 1, 0, 1.0E-6);
        helper.succeed();
    }

    private static void checkBlastShare(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            double fraction,
            double share,
            double tolerance) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = GrowthGameTests.spawn(helper, type, FIRST_POS, fraction);
        Dinosaur control = GrowthGameTests.spawn(helper, type, FIRST_POS, fraction);
        control.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        control.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(0);
        Vec3 middle = helper.absoluteVec(Vec3.atBottomCenterOf(FIRST_POS)).add(0, 0.1, 0);
        animal.setPos(middle.add(-BLAST_SIDE, -0.1, 0));
        control.setPos(middle.add(BLAST_SIDE, -0.1, 0));
        String who = " on " + type + " at growth " + fraction;

        level.explode(
                null,
                null,
                new SimpleExplosionDamageCalculator(
                        false, false, Optional.of(1F), Optional.empty()),
                middle.x,
                middle.y,
                middle.z,
                BLAST_RADIUS,
                false,
                Level.ExplosionInteraction.NONE,
                ParticleTypes.EXPLOSION,
                ParticleTypes.EXPLOSION_EMITTER,
                WeightedList.of(),
                SoundEvents.GENERIC_EXPLODE);
        checkImpulse(helper, animal, control, share, tolerance, "a blast" + who);

        new Burst(level, middle).burst(middle);
        checkImpulse(helper, animal, control, share, tolerance, "a wind charge" + who);
        GrowthGameTests.assertNear(
                helper,
                animal.getHealth(),
                animal.getMaxHealth(),
                0,
                "the health after the blasts" + who);
        animal.discard();
        control.discard();
    }

    /** Compares the two impulses, then stops both animals for the next blast. */
    private static void checkImpulse(
            GameTestHelper helper,
            Dinosaur animal,
            Dinosaur control,
            double share,
            double tolerance,
            String what) {
        double impulse = animal.getDeltaMovement().length();
        double full = control.getDeltaMovement().length();
        helper.assertTrue(full > 0.1, "the push of " + what + " with no resistance is " + full);
        GrowthGameTests.assertNear(
                helper, impulse / full, share, tolerance, "the share of the push of " + what);
        animal.setDeltaMovement(Vec3.ZERO);
        control.setDeltaMovement(Vec3.ZERO);
    }

    /** The mass comes from the size ratio, which does not depend on the size mode. */
    public static void theMassIsTheSameInBothSizeModes(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        for (boolean isScaleModeOn : new boolean[] {true, false}) {
            String mode = ", scale mode " + isScaleModeOn;
            Dinosaur hatchling = GrowthGameTests.spawnWithScaleMode(helper, type, 0, isScaleModeOn);
            helper.assertValueEqual(
                    hatchling.getEntityData().get(Dinosaur.SCALE_MODE),
                    isScaleModeOn,
                    "the size mode of the hatchling");
            GrowthGameTests.assertNear(
                    helper, BodyMass.sizeRatio(hatchling), 0.08, 1.0E-4, "hatchling size" + mode);
            GrowthGameTests.assertNear(
                    helper, BodyMass.currentKg(hatchling), 0.22, 0.01, "hatchling mass" + mode);
            Dinosaur adult = GrowthGameTests.spawnWithScaleMode(helper, type, 1, isScaleModeOn);
            GrowthGameTests.assertNear(
                    helper, BodyMass.sizeRatio(adult), 1, 1.0E-4, "adult size" + mode);
            GrowthGameTests.assertNear(
                    helper, BodyMass.currentKg(adult), 425, 1, "adult mass" + mode);
            hatchling.discard();
            adult.discard();
        }
        helper.succeed();
    }

    /**
     * A reload gives the weight class of an adult Velociraptor another mass, and its species file
     * names no mass of its own: the mass and both resistances follow within one growth pass, though
     * the size stays. At 6,940 kg, above the full mass, nothing pushes the animal.
     */
    public static void aNewClassMassChangesAnAnimalWithNoOverrideWithin8Ticks(
            GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur adult = GrowthGameTests.spawn(helper, type, FIRST_POS, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        SpeciesRecordSwap.restoringSpecies(
                                loaded,
                                () -> {
                                    checkMass(helper, adult, 425, 0.65);
                                    Map<EntityType<?>, SpeciesData> changed = new HashMap<>(loaded);
                                    changed.put(type, withMass(loaded.get(type), 6_940));
                                    SpeciesRegistry.replace(changed);
                                }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        () -> {
                            try {
                                checkMass(helper, adult, 6_940, 1);
                            } finally {
                                SpeciesRegistry.replace(loaded);
                            }
                        })
                .thenSucceed();
    }

    /** The record that a reload makes when the class of the species has another mass. */
    private static SpeciesData withMass(SpeciesData data, double massKg) {
        BodyProfile body = data.bodyProfile();
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                data.movement(),
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                new BodyProfile(
                        massKg, body.accelerationTicks(), body.wadeShare(), body.waterline()));
    }

    private static void checkMass(
            GameTestHelper helper, Dinosaur animal, double massKg, double resistance) {
        GrowthGameTests.assertNear(helper, BodyMass.currentKg(animal), massKg, 1, "the mass");
        GrowthGameTests.assertNear(
                helper,
                animal.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),
                resistance,
                0.01,
                "the resistance to a hit at " + massKg + " kg");
        GrowthGameTests.assertNear(
                helper,
                animal.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE),
                resistance,
                0.01,
                "the resistance to a blast at " + massKg + " kg");
    }

    /** 28.9 kg at birth: the largest hatchling is the only one with a resistance. */
    public static void aBrachiosaurusHatchlingHasALittleResistance(GameTestHelper helper) {
        Dinosaur hatchling =
                GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), FIRST_POS, 0);
        GrowthGameTests.assertNear(
                helper,
                hatchling.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),
                0.18,
                0.01,
                "the knockback resistance");
        helper.succeed();
    }

    /** Takes the goals and behaviours of an animal, which then only moves when it is pushed. */
    private static <T extends Mob> T atRest(T animal) {
        animal.setNoAi(false);
        animal.removeFreeWill();
        return animal;
    }

    /** Hits both animals in one tick, sideways, and gives the check the ways that they moved. */
    private static void hitBothThen(
            GameTestHelper helper, LivingEntity first, LivingEntity second, WayCheck check) {
        Vec3[] start = new Vec3[2];
        helper.startSequence()
                .thenExecuteAfter(
                        REST_TICKS,
                        () -> {
                            start[0] = hit(first);
                            start[1] = hit(second);
                        })
                .thenExecuteAfter(
                        THROW_TICKS,
                        () ->
                                check.accept(
                                        first.position().distanceTo(start[0]),
                                        second.position().distanceTo(start[1])))
                .thenSucceed();
    }

    /** Vanilla's knockback of one hit, towards +x; returns where the animal stood. */
    private static Vec3 hit(LivingEntity animal) {
        Vec3 start = animal.position();
        animal.knockback(HIT_POWER, -1, 0, animal.damageSources().generic(), HIT_DAMAGE);
        return start;
    }

    /** What a test does with the ways that the first and the second animal moved, in blocks. */
    @FunctionalInterface
    private interface WayCheck {
        void accept(double firstWay, double secondWay);
    }

    /** A real wind charge that bursts when the test says so. */
    private static final class Burst extends WindCharge {
        Burst(ServerLevel level, Vec3 at) {
            super(level, at.x, at.y, at.z, Vec3.ZERO);
        }

        void burst(Vec3 at) {
            explode(at);
        }
    }
}
