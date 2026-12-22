package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.Lifecycle;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.data.ReloadHooks;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PreyRules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LargeCarnivoreFight;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the prey lists and the clade tags (F2.1): which animals a Tyrannosaurus hunts. Run a
 * test with {@code /test run projectnublar:<name>}, where the name is the method name in lower
 * case.
 *
 * <p>The hunter has its AI and picks its target itself; the prey has none, so it stays in its
 * place. Each test needs an environment of its own: a hunter sees 35 blocks far, so it could find
 * the animals of a test that runs beside it. The three tests with a test data pack change the
 * clades of the whole server, so they run only on the GameTest server ({@link TestPack}).
 */
public final class PreyGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos HUNTER_POS = new BlockPos(12, FLOOR_Y, 12);
    private static final BlockPos PREY_POS = new BlockPos(6, FLOOR_Y, 12);
    private static final BlockPos NEARER_PREY_POS = new BlockPos(17, FLOOR_Y, 12);
    private static final BlockPos LATE_PREY_POS = new BlockPos(12, FLOOR_Y, 18);

    /** The two ends of the arena: 17 blocks apart, a run of more than 20 ticks. */
    private static final BlockPos WEST_POS = new BlockPos(3, FLOOR_Y, 12);

    private static final BlockPos EAST_POS = new BlockPos(20, FLOOR_Y, 12);

    /** Hungry (below 75 of 100), and far from starving. */
    private static final float HUNGRY = 50F;

    private static final float STARVING = 0F;

    /** How long a test watches that no target comes: five scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 100;

    /** The most ticks from a clade that changes to the end of the hunt. */
    private static final int DROP_TICKS = 20;

    /** The morning of day 0. The save data of {@link #loadHunter} is of the same day. */
    private static final long MORNING = 1_000L;

    private static final String HUNGER_BAR_KEY = "hunger_bar";
    private static final String DAY_COUNT_KEY = "day_count";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";

    private PreyGameTests() {
        throw new AssertionError("No PreyGameTests instances");
    }

    /**
     * The Velociraptor is the easier prey, so before the prey lists the hunter took it first. It
     * avoids the clade of the Velociraptor, so it takes the Triceratops.
     */
    public static void aHungryTyrannosaurusHuntsATriceratopsAndNotAVelociraptor(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Dinosaur triceratops =
                GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), PREY_POS, 1);
        Dinosaur raptor =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), NEARER_PREY_POS, 1);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.onEachTick(() -> assertDoesNotHunt(helper, hunter, raptor));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    DinoNeedsUtils.getHuntTargetValue(raptor)
                                            > DinoNeedsUtils.getHuntTargetValue(triceratops),
                                    "the Velociraptor is not the easier prey");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        })
                .thenWaitUntil(() -> assertHunts(helper, hunter, triceratops))
                .thenSucceed();
    }

    /** The same hunter leaves the Velociraptor alone while it is only hungry. */
    public static void aStarvingTyrannosaurusHuntsAVelociraptor(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1);
        Dinosaur hunter = loadHunter(helper, HUNGRY);
        helper.startSequence()
                .thenExecuteFor(WATCH_TICKS, () -> assertHuntsNothing(helper, hunter))
                .thenExecute(() -> DinoNeedsUtils.setCurrentHunger(hunter, STARVING))
                .thenWaitUntil(() -> assertHunts(helper, hunter, raptor))
                .thenSucceed();
    }

    /**
     * Not even when it starves. A cow that comes later is hunted, which proves that the hunter was
     * ready to hunt.
     */
    public static void aTyrannosaurusNeverHuntsATyrannosaurus(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Dinosaur other =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), PREY_POS, 1);
        Dinosaur hunter = loadHunter(helper, STARVING);
        Mob[] cow = new Mob[1];
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertHuntsNothing(helper, hunter);
                            helper.assertFalse(
                                    PreyRules.mayHunt(hunter, other),
                                    "the lists of a Tyrannosaurus allow a hunt of its own kind");
                        })
                .thenExecute(() -> cow[0] = spawnPrey(helper, EntityTypes.COW, LATE_PREY_POS))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow[0]))
                .thenSucceed();
    }

    /**
     * The fight over a place is no hunt, so the prey lists do not end it, although a Tyrannosaurus
     * never hunts a Tyrannosaurus.
     */
    public static void twoAdultTyrannosaurusStillFightOverTheirPlace(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Dinosaur rival =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), PREY_POS, 1);
        Dinosaur host = spawnHunter(helper, HUNTER_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertFalse(
                                    host.canTarget(rival),
                                    "the rival is prey, so this proves"
                                            + " nothing about the fight");
                            new TestFight(host, rival).doFight(host);
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertHasTarget(helper, host, rival);
                            helper.assertTrue(
                                    host.huntTarget() == null, "the rival is a hunt target");
                        })
                .thenSucceed();
    }

    /**
     * A data pack puts the pig into a clade that the Tyrannosaurus avoids, beside an optional
     * animal of a mod that is not there. The pig is nearer than the cow, and as easy to kill.
     */
    public static void
            aTestPackCladeKeepsAHungryTyrannosaurusOffAPigAndAnAbsentModEntryLoadsWithNoError(
                    GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Mob cow = spawnPrey(helper, EntityTypes.COW, PREY_POS);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, NEARER_PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.onEachTick(pack.step(() -> assertDoesNotHunt(helper, hunter, pig)));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        pack.step(() -> {
                            // The hook of a data load, so the test also needs its line for clades.
                            ReloadHooks.afterDataLoad(
                                    TestPack.load(
                                            Map.of(
                                                    "paraves",
                                                    """
                                                    {"values": ["minecraft:pig",
                                                      {"id": "othermod:deer", "required": false}]}
                                                    """)));
                            String clade = CladeResolution.cladeOf(pig);
                            // Not assertValueEqual: it throws on a null, which stops the server.
                            helper.assertTrue(
                                    "paraves".equals(clade), "the clade of a pig is " + clade);
                            helper.assertTrue(
                                    CladeResolution.cladeOf(cow) == null, "a cow has a clade");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        }))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /**
     * Two packs disagree about the pig: it counts as an animal with no clade, so it is hunted as
     * before, and the one warning names it and both tags.
     */
    public static void aPigInTwoCladeTagsHasNoCladeAndLogsOneWarning(GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        pack.step(() -> {
                            List<String> warnings = new ArrayList<>();
                            CladeResolution.rebuild(
                                    TestPack.load(
                                            Map.of(
                                                    "paraves",
                                                    TestPack.PIG_TAG,
                                                    "tyrannosauridae",
                                                    TestPack.PIG_TAG)),
                                    warnings::add);
                            helper.assertValueEqual(
                                    warnings,
                                    List.of(
                                            "minecraft:pig: in more than one clade tag, so it gets"
                                                    + " no clade: projectnublar:clade/paraves,"
                                                    + " projectnublar:clade/tyrannosauridae"),
                                    "the warnings");
                            helper.assertTrue(
                                    CladeResolution.cladeOf(pig) == null, "the pig has a clade");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        }))
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /** A reload in the middle of a hunt: the hunter gives up the pig and does not take it again. */
    public static void aPigThatEntersAnAvoidedCladeDuringAHuntIsDroppedWithin20Ticks(
            GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, EAST_POS);
        Dinosaur hunter = spawnHunter(helper, WEST_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY))
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig))
                .thenExecute(
                        pack.step(() ->
                                CladeResolution.rebuild(
                                        TestPack.load(Map.of("paraves", TestPack.PIG_TAG)))))
                .thenExecuteAfter(
                        DROP_TICKS,
                        pack.step(() -> {
                            // A dead pig would end the hunt too.
                            helper.assertTrue(
                                    pig.isAlive() && pig.getLastHurtByMob() == null,
                                    "the hunter has bitten the pig, so this proves nothing");
                            assertHuntsNothing(helper, hunter);
                        }))
                .thenExecuteFor(WATCH_TICKS, pack.step(() -> assertHuntsNothing(helper, hunter)))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /** Neither has a clade, so the prey lists say nothing about them. */
    public static void aHungryTyrannosaurusStillHuntsACowAndASurvivalPlayer(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Mob cow = spawnPrey(helper, EntityTypes.COW, PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runBeforeTestEnd(player::discard);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow))
                .thenExecute(() -> {
                    cow.discard();
                    Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(LATE_PREY_POS));
                    player.snapTo(at.x, at.y, at.z, 0F, 0F);
                    helper.getLevel().addFreshEntity(player);
                })
                .thenWaitUntil(() -> assertHunts(helper, hunter, player))
                // Vanilla's clean-up of a test leaves players in the world.
                .thenExecute(player::discard)
                .thenSucceed();
    }

    /**
     * An adult Tyrannosaurus with its AI and full need bars. It sets the clock to the morning,
     * because a hunter does not hunt in its sleep window and the clock of the test world goes on
     * from test to test. So the test needs a growth clock environment.
     */
    private static Dinosaur spawnHunter(GameTestHelper helper, BlockPos pos) {
        HerdGameTests.requireClockChangeAllowed(helper);
        helper.setTime(MORNING);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), pos, 1);
        hunter.setNoAi(false);
        return hunter;
    }

    /**
     * An adult Tyrannosaurus with its AI and this hunger, loaded from save data with no hunger tick
     * left on its day: a hunger tick kills an animal that starves. It sets the clock to that day,
     * so the test needs a growth clock environment.
     */
    private static Dinosaur loadHunter(GameTestHelper helper, float hunger) {
        helper.setTime(MORNING);
        CompoundTag tag = new CompoundTag();
        tag.putFloat(HUNGER_BAR_KEY, hunger);
        tag.putInt(DAY_COUNT_KEY, 0);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, List.of());
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, List.of());
        return HerdGameTests.loadDinosaur(
                helper, EntityInit.TYRANNOSAURUS_REX.get(), tag, HUNTER_POS);
    }

    /** An animal with no AI, so it stays in its place. */
    private static Mob spawnPrey(
            GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob prey = helper.spawn(type, pos);
        prey.setNoAi(true);
        return prey;
    }

    private static void assertHunts(GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        assertHasTarget(helper, hunter, prey);
        helper.assertTrue(hunter.huntTarget() == prey, "the hunt did not name its target: " + prey);
    }

    private static void assertDoesNotHunt(
            GameTestHelper helper, Dinosaur hunter, LivingEntity spared) {
        helper.assertFalse(
                BrainUtil.getTargetOfEntity(hunter) == spared, "the hunter hunts " + spared);
    }

    private static void assertHuntsNothing(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(hunter.isAlive(), "the hunter is dead");
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(target == null, "the hunter has the target " + target);
    }

    private static void assertHasTarget(
            GameTestHelper helper, Dinosaur hunter, LivingEntity expected) {
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(target == expected, "the target is " + target + ", not " + expected);
    }

    /**
     * The end of the turf war, which sets the attack target. No brain runs this behaviour yet, so
     * the test gives it its two animals.
     */
    private static final class TestFight extends LargeCarnivoreFight<Dinosaur> {
        private final Dinosaur host;
        private final Dinosaur rival;

        TestFight(Dinosaur host, Dinosaur rival) {
            this.host = host;
            this.rival = rival;
        }

        @Override
        public Dinosaur getHost() {
            return this.host;
        }

        @Override
        public Dinosaur getTarget() {
            return this.rival;
        }
    }

    /**
     * Gives the animals of the server the clades of a test data pack. The clades of the real data
     * load go back on every exit: after the last step ({@link #restore}), when a step fails ({@link
     * #step}) and one tick before the time limit.
     */
    private static final class TestPack {
        /** A clade tag with the pig. */
        static final String PIG_TAG = "{\"values\": [\"minecraft:pig\"]}";

        private static final String REFUSAL =
                "This test changes the clade of every pig. It runs only on the GameTest server.";

        private final GameTestHelper helper;

        /** Fails the test at once when its server is not the GameTest server. */
        TestPack(GameTestHelper helper) {
            if (!SpeciesRecordSwap.allowedOn(helper.getLevel().getServer().getClass())) {
                helper.fail(REFUSAL);
            }
            this.helper = helper;
            helper.runBeforeTestEnd(this::restore);
        }

        Runnable step(Runnable step) {
            return () -> {
                try {
                    step.run();
                } catch (RuntimeException e) {
                    restore();
                    throw e;
                }
            };
        }

        void restore() {
            CladeResolution.rebuild(this.helper.getLevel().registryAccess());
        }

        /**
         * The entity types of the game, with their tags as vanilla's tag loader reads them from a
         * data pack with these clade tags only. A tag that does not load is left out.
         *
         * @param cladeTags clade name to the text of its tag file
         */
        static HolderLookup.Provider load(Map<String, String> cladeTags) {
            MappedRegistry<EntityType<?>> types =
                    new MappedRegistry<>(Registries.ENTITY_TYPE, Lifecycle.stable());
            BuiltInRegistries.ENTITY_TYPE
                    .entrySet()
                    .forEach(type ->
                            types.register(
                                    type.getKey(), type.getValue(), RegistrationInfo.BUILT_IN));
            try (var packs =
                    new MultiPackResourceManager(
                            PackType.SERVER_DATA, List.of(new MemoryPack(cladeTags)))) {
                types.bindTags(
                        TagLoader.loadTagsForRegistry(
                                packs,
                                types.key(),
                                TagLoader.ElementLookup.fromWritableRegistry(types)));
            }
            types.freeze();
            return HolderLookup.Provider.create(Stream.of(types));
        }
    }

    /** A data pack in memory that holds clade tags only. */
    private static final class MemoryPack extends AbstractPackResources {
        private final Map<Identifier, String> files = new HashMap<>();

        /**
         * Makes the pack.
         *
         * @param cladeTags clade name to the text of its tag file
         */
        MemoryPack(Map<String, String> cladeTags) {
            super(
                    new PackLocationInfo(
                            "clade_test",
                            Component.literal("clade_test"),
                            PackSource.BUILT_IN,
                            Optional.empty()));
            cladeTags.forEach((clade, text) ->
                    this.files.put(
                            Constants.modLoc("tags/entity_type/clade/" + clade + ".json"), text));
        }

        @Override
        public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
            return null;
        }

        @Override
        public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
            String text = this.files.get(location);
            return text == null ? null : supplierOf(text);
        }

        @Override
        public void listResources(
                PackType type, String namespace, String directory, ResourceOutput output) {
            this.files.forEach((id, text) -> {
                if (id.getNamespace().equals(namespace)
                        && id.getPath().startsWith(directory + "/")) {
                    output.accept(id, supplierOf(text));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of(Constants.MODID);
        }

        @Override
        public void close() {}

        private static IoSupplier<InputStream> supplierOf(String text) {
            Objects.requireNonNull(text, "text");
            return () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        }
    }
}
