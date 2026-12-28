package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.RaisedToAdult;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the advancement "Raised to adult" (F2.1): the player who placed the egg gets it when
 * the animal is adult, also when he was away. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals have no AI. A test that waits has mock players on the server's player list for a
 * few ticks, so each test has an environment of its own.
 */
public final class RaisedToAdultGameTests {
    private static final String PLACED_BY_KEY = "placed_by";
    private static final String RAISED_BY_KEY = "raised_by";

    private static final Vec3 BESIDE = new Vec3(15.5, GenomeGameTests.ANIMAL_POS.getY(), 12.5);

    private static final Identifier HAD_BEFORE = Identifier.withDefaultNamespace("husbandry/root");

    /** In the End, outside the main island and the range in which players wake the dragon fight. */
    private static final Vec3 FAR_IN_THE_END = new Vec3(500.5, 100, 500.5);

    private RaisedToAdultGameTests() {
        throw new AssertionError("No RaisedToAdultGameTests instances");
    }

    /** At exactly 0.75 it is not adult yet. The advancements of the other species stay open. */
    public static void thePlayerWhoPlacedTheEggGetsItWhenTheAnimalIsAdult(GameTestHelper helper) {
        MockPlayers players = new MockPlayers(helper);
        players.guard(() -> growUpOnline(helper, players)).run();
    }

    private static void growUpOnline(GameTestHelper helper, MockPlayers players) {
        ServerPlayer placer = players.join("placer");
        Dinosaur animal = hatch(helper, eggOf(helper, placer));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        players.guard(() -> {
                            assertHasIt(helper, placer, false, "for a hatchling");
                            animal.setGrowthFraction(0.75);
                            assertHasIt(helper, placer, false, "at 0.75");
                            animal.setGrowthFraction(0.76);
                        }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        players.lastStep(() -> {
                            for (var species : EntityInit.DINOSAURS) {
                                boolean isRaised = species.get() == animal.getType();
                                assertHasIt(
                                        helper, placer, species.get(), isRaised, "one pass later");
                            }
                        }))
                .thenSucceed();
    }

    /** The animal grows up in the arena while the player is in the End. */
    public static void aPlayerInAnotherDimensionGetsItToo(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer placer = players.join(UUID.randomUUID(), "placer", end, FAR_IN_THE_END);
            Vec3 floor = Vec3.atBottomCenterOf(helper.absolutePos(GenomeGameTests.ANIMAL_POS));
            PlacedEggEntity egg =
                    PlacedEggEntity.place(
                                    helper.getLevel(),
                                    floor,
                                    eggStack(),
                                    UUID.randomUUID(),
                                    0F,
                                    placer.getUUID())
                            .orElseThrow();
            Dinosaur animal = hatch(helper, egg);

            animal.setGrowthFraction(1);

            helper.assertTrue(placer.level() != animal.level(), "both are in one dimension");
            assertHasIt(helper, placer, true, "in the End");
        }
        helper.succeed();
    }

    /**
     * He places the egg and leaves. The egg hatches, the animal grows up, and it is saved and
     * loaded. He comes back with another name. Another player is beside the animal all the time.
     */
    public static void aPlayerWhoWasAwayGetsItWhenHeIsBack(GameTestHelper helper) {
        MockPlayers players = new MockPlayers(helper);
        players.guard(() -> growUpWhileAway(helper, players)).run();
    }

    private static void growUpWhileAway(GameTestHelper helper, MockPlayers players) {
        ServerPlayer near = players.join("near");
        ServerPlayer placer = players.join("placer");
        UUID placerId = placer.getUUID();
        PlacedEggEntity egg = eggOf(helper, placer);
        players.leave(placer);
        Dinosaur grown = hatch(helper, egg);
        grown.setGrowthFraction(1);
        CompoundTag saved = GrowthGameTests.save(helper, grown);
        grown.discard();
        Dinosaur loaded = GrowthGameTests.load(helper, EntityInit.VELOCIRAPTOR.get(), saved);
        ServerPlayer[] back = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        players.guard(() -> {
                            assertNote(helper, loaded, placerId, "while he is away");
                            back[0] = players.join(placerId, "renamed");
                            assertHasIt(helper, back[0], false, "when he joins");
                        }))
                .thenExecuteAfter(
                        GrowthCurve.PASS_TICKS,
                        players.lastStep(() -> {
                            assertHasIt(helper, back[0], true, "one pass after he is back");
                            assertHasIt(helper, near, false, "for the player beside it");
                            assertNote(helper, loaded, null, "after the grant");
                        }))
                .thenSucceed();
    }

    /**
     * The animal ticks before the player does, right after his login. The client shows a toast only
     * for a packet that is not the first one, and that first one holds what he had before.
     */
    public static void aPlayerWhoJustLoggedInGetsTheToast(GameTestHelper helper) {
        AdvancementHolder advancement = advancement(helper, EntityInit.VELOCIRAPTOR.get());
        try (MockPlayers players = new MockPlayers(helper)) {
            List<Packet<?>> sent = new ArrayList<>();
            ServerPlayer placer = players.joinWithNoLogin("placer", sent);
            AdvancementHolder before =
                    helper.getLevel().getServer().getAdvancements().get(HAD_BEFORE);
            before.value()
                    .criteria()
                    .keySet()
                    .forEach(criterion -> placer.getAdvancements().award(before, criterion));

            hatch(helper, eggOf(helper, placer)).setGrowthFraction(1);
            // The end of his own first tick.
            placer.getAdvancements().flushDirty(placer, true);

            // The advancement is open in the first packet, and done in the last one that has it.
            ClientboundUpdateAdvancementsPacket last = null;
            for (Packet<?> packet : sent) {
                if (packet instanceof ClientboundUpdateAdvancementsPacket update
                        && update.getProgress().containsKey(advancement.id())) {
                    last = update;
                }
            }
            helper.assertTrue(last != null, "no packet has the advancement");
            helper.assertFalse(last.shouldReset(), "it is done in the first packet: no toast");
        }
        helper.succeed();
    }

    /** The missing note is the mark "given": an advancement that is taken away stays away. */
    public static void theNoteGoesAfterTheGrant(GameTestHelper helper) {
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer placer = players.join("placer");
            Dinosaur animal = hatch(helper, eggOf(helper, placer));
            assertNote(helper, animal, placer.getUUID(), "after the hatch");

            animal.setGrowthFraction(1);

            assertHasIt(helper, placer, true, "for an adult");
            assertNote(helper, animal, null, "after the grant");
            CompoundTag container =
                    GrowthGameTests.save(helper, animal)
                            .getCompoundOrEmpty(NublarSaveContainer.KEY);
            helper.assertFalse(container.contains(RAISED_BY_KEY), "the save still has the note");

            placer.getAdvancements()
                    .revoke(advancement(helper, animal.getType()), RaisedToAdult.CRITERION);
            animal.setGrowthFraction(1);

            assertHasIt(helper, placer, false, "a second time");
        }
        helper.succeed();
    }

    /** Only the player who placed the egg gets it, not the one who stands beside the animal. */
    public static void anotherPlayerNearGetsNothing(GameTestHelper helper) {
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer near = players.join("near");
            ServerPlayer placer = players.join("placer");
            Dinosaur animal = hatch(helper, eggOf(helper, placer));

            animal.setGrowthFraction(1);

            assertHasIt(helper, placer, true, "for the placer");
            assertHasIt(helper, near, false, "for the player beside it");
        }
        helper.succeed();
    }

    /**
     * An egg from a player who is not on the player list, as the one that a machine acts as, and a
     * bred young, whose parent has a note.
     */
    public static void anAnimalWithNoPlacerHasNoNote(GameTestHelper helper) {
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer near = players.join("near");
            PlacedEggEntity egg = EggTestSupport.useEgg(helper, eggStack());
            assertId(helper, egg.getPlacerId(), null, "the placer of the egg");
            helper.assertFalse(save(helper, egg).contains(PLACED_BY_KEY), "the egg saves a placer");
            Dinosaur animal = hatch(helper, egg);
            assertNote(helper, animal, null, "after the hatch");
            animal.setGrowthFraction(1);
            assertHasIt(helper, near, false, "for an animal with no placer");
            animal.discard();

            Dinosaur parent = hatch(helper, eggOf(helper, near));
            AgeableMob young = parent.getBreedOffspring(helper.getLevel(), parent);
            helper.assertTrue(young instanceof Dinosaur, "the young is " + young);
            assertNote(helper, parent, near.getUUID(), "on the parent");
            assertNote(helper, (Dinosaur) young, null, "on the bred young");
        }
        helper.succeed();
    }

    /** The loaded egg gives the note to its hatchling. A save from before the key has no placer. */
    public static void theEggKeepsItsPlacerInASave(GameTestHelper helper) {
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer placer = players.join("placer");
            PlacedEggEntity egg = eggOf(helper, placer);
            CompoundTag saved = save(helper, egg);
            egg.discard();

            PlacedEggEntity loaded = load(helper, saved);
            assertId(helper, loaded.getPlacerId(), placer.getUUID(), "the loaded placer");
            Dinosaur animal = hatch(helper, loaded);
            assertNote(helper, animal, placer.getUUID(), "after the load and the hatch");
            animal.discard();

            helper.assertTrue(saved.contains(PLACED_BY_KEY), "no placer in " + saved);
            saved.remove(PLACED_BY_KEY);
            Dinosaur old = hatch(helper, load(helper, saved));
            assertNote(helper, old, null, "from an old save");
        }
        helper.succeed();
    }

    /** A hit picks a winner up. The item has its mark and nothing of the first player. */
    public static void anEggPlacedAgainBelongsToTheLastPlacer(GameTestHelper helper) {
        try (MockPlayers players = new MockPlayers(helper)) {
            ServerPlayer first = players.join("first");
            ServerPlayer second = players.join("second");
            PlacedEggEntity egg = EggTestSupport.sureEgg(eggOf(helper, first));
            egg.hurtServer(helper.getLevel(), egg.damageSources().playerAttack(second), 1);
            helper.assertTrue(egg.isRemoved(), "the hit did not pick the egg up");
            ItemStack item =
                    helper.getEntities(EntityTypes.ITEM).stream()
                            .map(ItemEntity::getItem)
                            .findFirst()
                            .orElse(ItemStack.EMPTY);
            ItemStack expected = eggStack();
            expected.set(DataComponentInit.SURE_HATCH.get(), true);
            helper.assertTrue(ItemStack.matches(item, expected), "the item changed: " + item);

            Dinosaur animal = hatch(helper, EggTestSupport.useEgg(helper, second, item));
            animal.setGrowthFraction(1);

            assertHasIt(helper, second, true, "for the last placer");
            assertHasIt(helper, first, false, "for the first placer");
        }
        helper.succeed();
    }

    /** It was adult and waited for its player, who comes back after its death. */
    public static void aDeadAnimalGivesNothing(GameTestHelper helper) {
        MockPlayers players = new MockPlayers(helper);
        players.guard(() -> dieWhileAway(helper, players)).run();
    }

    private static void dieWhileAway(GameTestHelper helper, MockPlayers players) {
        ServerPlayer placer = players.join("placer");
        PlacedEggEntity egg = eggOf(helper, placer);
        players.leave(placer);
        Dinosaur animal = hatch(helper, egg);
        animal.setGrowthFraction(1);
        animal.kill(helper.getLevel());
        ServerPlayer back = players.join(placer.getUUID(), "placer");
        helper.startSequence()
                .thenExecuteAfter(
                        2 * GrowthCurve.PASS_TICKS,
                        players.lastStep(() -> {
                            animal.setGrowthFraction(1);
                            assertHasIt(helper, back, false, "for a dead animal");
                        }))
                .thenSucceed();
    }

    // The set-up.

    private static ItemStack eggStack() {
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        return stack;
    }

    /** A Velociraptor egg that the player placed by a use of the item. */
    private static PlacedEggEntity eggOf(GameTestHelper helper, ServerPlayer placer) {
        PlacedEggEntity egg = EggTestSupport.useEgg(helper, placer, eggStack());
        assertId(helper, egg.getPlacerId(), placer.getUUID(), "the placer of the egg");
        return egg;
    }

    private static Dinosaur hatch(GameTestHelper helper, PlacedEggEntity egg) {
        Dinosaur baby = EggTestSupport.hatch(helper, egg);
        baby.setNoAi(true);
        return baby;
    }

    private static CompoundTag save(GameTestHelper helper, PlacedEggEntity egg) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        egg.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        // A new egg of its own, so that the old one's removal cannot get in its way.
        tag.remove("UUID");
        return tag;
    }

    private static PlacedEggEntity load(GameTestHelper helper, CompoundTag saved) {
        Entity egg =
                EntityType.loadEntityRecursive(
                        EntityInit.PLACED_EGG.get(),
                        saved,
                        helper.getLevel(),
                        EntitySpawnReason.LOAD,
                        entity -> entity);
        helper.assertTrue(egg instanceof PlacedEggEntity, "no egg loaded from " + saved);
        helper.assertTrue(helper.getLevel().addFreshEntity(egg), "the egg is not in the world");
        return (PlacedEggEntity) egg;
    }

    // The checks.

    private static AdvancementHolder advancement(GameTestHelper helper, EntityType<?> species) {
        AdvancementHolder advancement =
                helper.getLevel()
                        .getServer()
                        .getAdvancements()
                        .get(RaisedToAdult.advancementId(species));
        helper.assertTrue(advancement != null, "no advancement for " + species);
        return advancement;
    }

    private static void assertHasIt(
            GameTestHelper helper, ServerPlayer player, boolean expected, String when) {
        assertHasIt(helper, player, EntityInit.VELOCIRAPTOR.get(), expected, when);
    }

    private static void assertHasIt(
            GameTestHelper helper,
            ServerPlayer player,
            EntityType<?> species,
            boolean expected,
            String when) {
        AdvancementHolder advancement = advancement(helper, species);
        helper.assertValueEqual(
                player.getAdvancements().getOrStartProgress(advancement).isDone(),
                expected,
                advancement.id() + " " + when);
    }

    /** Null stands for no note. */
    private static void assertNote(
            GameTestHelper helper, Dinosaur animal, @Nullable UUID expected, String when) {
        UUID note = animal.saveContainer().get(RAISED_BY_KEY, UUIDUtil.CODEC).orElse(null);
        assertId(helper, note, expected, "the note " + when);
    }

    private static void assertId(
            GameTestHelper helper, @Nullable UUID id, @Nullable UUID expected, String what) {
        helper.assertTrue(Objects.equals(id, expected), what + " is " + id + ", not " + expected);
    }

    /**
     * The mock players of one test, in creative mode, so that no animal hunts them. They must leave
     * at its end: the players of a test stay in the world.
     */
    private static final class MockPlayers implements AutoCloseable {
        private final GameTestHelper helper;
        private final PlayerList online;

        /** What takes each player off the list again. */
        private final Map<UUID, Runnable> leavers = new HashMap<>();

        MockPlayers(GameTestHelper helper) {
            this.helper = helper;
            this.online = helper.getLevel().getServer().getPlayerList();
        }

        /** A new player beside the animal. */
        ServerPlayer join(String name) {
            return join(UUID.randomUUID(), name);
        }

        ServerPlayer join(UUID id, String name) {
            return join(id, name, helper.getLevel(), helper.absoluteVec(BESIDE));
        }

        /**
         * Puts a player on the server's player list. On Fabric he logs in. NeoForge asks for a
         * channel set-up of its own before a mock player can do that.
         */
        ServerPlayer join(UUID id, String name, ServerLevel level, Vec3 at) {
            if (!"Fabric".equals(Services.PLATFORM.getPlatformName())) {
                return joinWithNoLogin(create(id, name, level, at), new ArrayList<>());
            }
            ServerPlayer player = create(id, name, level, at);
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            // The channel's activation hands itself to the connection.
            EmbeddedChannel channel = new EmbeddedChannel(connection);
            online.placeNewPlayer(connection, player, cookie(player));
            leavers.put(
                    id,
                    () -> {
                        online.remove(player);
                        channel.finishAndReleaseAll();
                    });
            return player;
        }

        /**
         * Puts a player beside the animal into the list's look-up by id only, so the server never
         * ticks him.
         *
         * @param sent gets each packet to the player
         */
        ServerPlayer joinWithNoLogin(String name, List<Packet<?>> sent) {
            return joinWithNoLogin(
                    create(UUID.randomUUID(), name, helper.getLevel(), helper.absoluteVec(BESIDE)),
                    sent);
        }

        private ServerPlayer joinWithNoLogin(ServerPlayer player, List<Packet<?>> sent) {
            // The listener's constructor sets itself as the player's connection.
            new ServerGamePacketListenerImpl(
                    helper.getLevel().getServer(),
                    new Connection(PacketFlow.SERVERBOUND),
                    player,
                    cookie(player)) {
                @Override
                public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
                    sent.add(packet);
                }
            };
            UUID id = player.getUUID();
            online.getPlayersByUUID().put(id, player);
            leavers.put(id, () -> online.getPlayersByUUID().remove(id));
            return player;
        }

        private static ServerPlayer create(UUID id, String name, ServerLevel level, Vec3 at) {
            ServerPlayer player =
                    new ServerPlayer(
                            level.getServer(),
                            level,
                            new GameProfile(id, name),
                            ClientInformation.createDefault()) {
                        @Override
                        public GameType gameMode() {
                            return GameType.CREATIVE;
                        }
                    };
            player.setPos(at);
            return player;
        }

        private static CommonListenerCookie cookie(ServerPlayer player) {
            return CommonListenerCookie.createInitial(player.getGameProfile(), false);
        }

        void leave(ServerPlayer player) {
            leavers.remove(player.getUUID()).run();
        }

        /**
         * The step, after which the players leave when it fails: a failed step ends the test. A
         * test that waits runs its set-up through this too.
         */
        Runnable guard(Runnable step) {
            return () -> {
                try {
                    step.run();
                } catch (RuntimeException e) {
                    close();
                    throw e;
                }
            };
        }

        Runnable lastStep(Runnable step) {
            return () -> {
                try {
                    step.run();
                } finally {
                    close();
                }
            };
        }

        @Override
        public void close() {
            leavers.values().forEach(Runnable::run);
            leavers.clear();
        }
    }
}
