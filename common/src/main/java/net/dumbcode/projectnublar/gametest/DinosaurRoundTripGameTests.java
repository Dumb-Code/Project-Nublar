package net.dumbcode.projectnublar.gametest;

import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.gametest.RoundTripCases.Case;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * No value of a dinosaur gets lost at a restart: every saved key of {@link RoundTripCases} goes
 * through a save and a load, and the list has every key that the animal writes. The animals are not
 * in the world and never tick, so nothing changes a value between its load and the check.
 */
public final class DinosaurRoundTripGameTests {
    private static final BlockPos PLACE = new BlockPos(12, 1, 12);
    private static final String UNKNOWN_KEY = "a_key_of_a_newer_version";
    private static final int UNKNOWN_VALUE = 41;

    private DinosaurRoundTripGameTests() {
        throw new AssertionError("No DinosaurRoundTripGameTests instances");
    }

    /** One save and one load for each sample of each case. */
    public static void everySavedFieldComesBackAsItWasSet(GameTestHelper helper) {
        helper.assertFalse(
                RoundTripCases.genome().getAdvancedGenes().isEmpty(), "the genome has no gene");
        for (Case<?> saved : RoundTripCases.all()) {
            checkSamples(helper, saved);
        }
        helper.succeed();
    }

    private static <V> void checkSamples(GameTestHelper helper, Case<V> saved) {
        for (V sample : saved.samples()) {
            Dinosaur original = infant(helper, saved);
            saved.setter().accept(original, sample);
            Dinosaur loaded = loadAsRaptor(helper, GrowthGameTests.save(helper, original));
            helper.assertValueEqual(
                    saved.reader().apply(loaded), sample, saved + " after the load");
        }
    }

    /** The save holds the first sample of the case, and then loses its keys. */
    public static void everyAbsentFormGivesTheDefault(GameTestHelper helper) {
        for (Case<?> saved : RoundTripCases.all()) {
            checkAbsent(helper, saved);
        }
        helper.succeed();
    }

    private static <V> void checkAbsent(GameTestHelper helper, Case<V> saved) {
        Dinosaur original = infant(helper, saved);
        saved.setFirst(original);
        CompoundTag data = GrowthGameTests.save(helper, original);
        for (String path : saved.keyPaths()) {
            remove(helper, data, path);
        }
        Dinosaur loaded = loadAsRaptor(helper, data);
        V expected = saved.absent().apply(loaded);
        helper.assertValueEqual(
                saved.reader().apply(loaded), expected, saved + " with no key in the save");
        helper.assertFalse(
                saved.samples().getFirst().equals(expected),
                "the first sample of " + saved + " is the default");
    }

    private static void remove(GameTestHelper helper, CompoundTag data, String path) {
        String inContainer = NublarSaveContainer.KEY + ".";
        boolean isInContainer = path.startsWith(inContainer);
        CompoundTag holder =
                isInContainer ? data.getCompoundOrEmpty(NublarSaveContainer.KEY) : data;
        String key = isInContainer ? path.substring(inContainer.length()) : path;
        helper.assertTrue(holder.contains(key), "the save has no " + path);
        holder.remove(key);
    }

    /** Also the other way round: an animal with every sample set writes each key of the list. */
    public static void noSavedKeyPathIsMissingFromTheList(GameTestHelper helper) {
        Dinosaur animal = raptorInfant(helper);
        for (Case<?> saved : RoundTripCases.all()) {
            saved.setFirst(animal);
        }
        Set<String> written = keyPaths(RoundTripCases.ownData(animal));
        Set<String> listed = RoundTripCases.keyPaths();
        helper.assertTrue(
                listed.containsAll(written),
                "saved, but with no case in RoundTripCases: " + without(written, listed));
        helper.assertTrue(
                written.containsAll(listed),
                "in RoundTripCases, but not saved: " + without(listed, written));
        helper.succeed();
    }

    private static Set<String> keyPaths(CompoundTag data) {
        Set<String> paths = new TreeSet<>(data.keySet());
        paths.remove(NublarSaveContainer.KEY);
        for (String key : data.getCompoundOrEmpty(NublarSaveContainer.KEY).keySet()) {
            paths.add(NublarSaveContainer.KEY + "." + key);
        }
        return paths;
    }

    private static Set<String> without(Set<String> paths, Set<String> known) {
        Set<String> rest = new TreeSet<>(paths);
        rest.removeAll(known);
        return rest;
    }

    /**
     * The object that the constructor made stays, and with it a key that this version does not
     * know: after a load on the server, and after a load and three updates of the synced values on
     * a client.
     */
    public static void theSaveContainerIsMadeOnce(GameTestHelper helper) {
        CompoundTag data = GrowthGameTests.save(helper, raptorInfant(helper));
        data.getCompoundOrEmpty(NublarSaveContainer.KEY).putInt(UNKNOWN_KEY, UNKNOWN_VALUE);

        Dinosaur onServer =
                EntityInit.VELOCIRAPTOR.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
        helper.assertTrue(onServer != null, "no animal on the server");
        loadAndCheckContainer(helper, onServer, data);

        Dinosaur onClient =
                EntityInit.VELOCIRAPTOR
                        .get()
                        .create(new ClientSideLevel(helper.getLevel()), EntitySpawnReason.LOAD);
        helper.assertTrue(onClient != null, "no animal on the client");
        NublarSaveContainer made = loadAndCheckContainer(helper, onClient, data);
        for (int update = 1; update <= 3; update++) {
            onServer.getEntityData().set(Dinosaur.SIZE_RATIO, update / 4F);
            onServer.getEntityData().set(Dinosaur.IS_SWIMMING_STATE, update % 2 == 1);
            onClient.getEntityData().assignValues(onServer.getEntityData().packDirty());
            helper.assertValueEqual(
                    onClient.getEntityData().get(Dinosaur.SIZE_RATIO),
                    update / 4F,
                    "the size ratio on the client");
            checkContainer(helper, onClient, made);
        }
        helper.succeed();
    }

    private static NublarSaveContainer loadAndCheckContainer(
            GameTestHelper helper, Dinosaur animal, CompoundTag data) {
        NublarSaveContainer made = animal.saveContainer();
        animal.load(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), data));
        checkContainer(helper, animal, made);
        return made;
    }

    private static void checkContainer(
            GameTestHelper helper, Dinosaur animal, NublarSaveContainer made) {
        helper.assertTrue(animal.saveContainer() == made, "the animal has another save container");
        helper.assertValueEqual(
                RoundTripCases.ownData(animal)
                        .getCompoundOrEmpty(NublarSaveContainer.KEY)
                        .getIntOr(UNKNOWN_KEY, 0),
                UNKNOWN_VALUE,
                "the unknown key in the next save");
    }

    // The animals.

    private static Dinosaur raptorInfant(GameTestHelper helper) {
        return infant(helper, EntityInit.VELOCIRAPTOR.get());
    }

    private static Dinosaur infant(GameTestHelper helper, Case<?> saved) {
        return infant(helper, saved.savedAs().get());
    }

    private static Dinosaur infant(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = load(helper, type, new CompoundTag());
        animal.setGrowthFraction(RoundTripCases.FRACTION);
        return animal;
    }

    private static Dinosaur loadAsRaptor(GameTestHelper helper, CompoundTag data) {
        return load(helper, EntityInit.VELOCIRAPTOR.get(), data);
    }

    /** Loads an animal as a chunk does, but does not add it to the level. */
    private static Dinosaur load(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, CompoundTag data) {
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(PLACE));
        Entity loaded =
                EntityType.loadEntityRecursive(
                        type,
                        data,
                        helper.getLevel(),
                        EntitySpawnReason.LOAD,
                        entity -> {
                            entity.snapTo(at.x, at.y, at.z, 0F, 0F);
                            return entity;
                        });
        if (loaded instanceof Dinosaur animal) {
            return animal;
        }
        throw helper.assertionException(Component.literal("no dinosaur from " + data));
    }
}
