package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * What the server does with the word of a player's client about his place on a truck's deck: it
 * passes a true one on to whoever sees him, so that he is drawn on the deck, and drops a false one.
 * How he is drawn has the unit test {@code DeckPlaceTest}.
 */
public final class VehicleDeckPlaceGameTests {
    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);
    private static final BlockPos WATCHER = new BlockPos(4, 1, 4);

    /** The place of the rider: blocks ahead, up and to the left. */
    private static final Vec3 PLACE = new Vec3(-5.0, 1.94, 0.6);

    private VehicleDeckPlaceGameTests() {
        throw new AssertionError("No instances");
    }

    public static void aWatcherGetsThePlaceOfADeckRiderAndThatHeHasLeftIt(GameTestHelper helper) {
        Deck deck = new Deck(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> deck.tell(true, -5.0F, 0.6F, 1.94F))
                .thenExecuteAfter(
                        3,
                        () -> {
                            deck.assertHeard(true, -5.0F);
                            helper.assertFalse(
                                    deck.rider.sent().stream()
                                            .anyMatch(VehicleDeckPlaceGameTests::isWord),
                                    "he gets his own place back");
                            deck.watcher.sent().clear();
                            deck.tell(false, 0.0F, 0.0F, 0.0F);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            deck.assertHeard(false, 0.0F);
                            deck.watcher.sent().clear();
                            deck.tell(true, -5.0F, 0.6F, 1.94F);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            deck.assertHeard(true, -5.0F);
                            deck.watcher.sent().clear();
                            // With slow falling he can hang over the deck for more than a second.
                            deck.rider.walk(
                                    VehicleDeckGameTests.on(deck.truck, PLACE.add(0.0, 3.0, 0.0)),
                                    false);
                        })
                .thenExecuteAfter(25, () -> deck.tell(false, 0.0F, 0.0F, 0.0F))
                .thenExecuteAfter(3, () -> deck.assertHeard(false, 0.0F))
                .thenSucceed();
    }

    public static void ofManyPlacesInOneTickOnlyTheLastGoesOn(GameTestHelper helper) {
        Deck deck = new Deck(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        5,
                        () -> {
                            for (int i = 0; i <= 50; i++) {
                                deck.tell(true, -5.0F - 0.008F * i, 0.6F, 1.94F);
                            }
                        })
                .thenExecuteAfter(3, () -> deck.assertHeard(true, -5.4F))
                .thenSucceed();
    }

    /**
     * What a changed client can send: no number, a place off the truck, one far from him, and one
     * only a little beside him. The truck stands, so an honest client has him right to the digit.
     * One word per tick, because only the last one of a tick is looked at.
     */
    public static void aFalsePlaceOnTheDeckIsDropped(GameTestHelper helper) {
        Deck deck = new Deck(helper);
        VehicleTestGuest onFoot =
                VehicleTestGuest.join(helper, helper.absoluteVec(new Vec3(6.5, 1.0, 5.5)));
        List<Runnable> words =
                List.of(
                        () -> deck.tell(true, Float.NaN, 0.6F, 1.94F),
                        () -> deck.tell(true, -5.0F, Float.NaN, 1.94F),
                        () -> deck.tell(true, -5.0F, 0.6F, Float.NaN),
                        () -> deck.tell(true, -5.0F, 0.6F, Float.POSITIVE_INFINITY),
                        () -> deck.tell(true, Float.NEGATIVE_INFINITY, 0.6F, 1.94F),
                        () -> deck.tell(true, -5.0F, 2.7F, 1.94F),
                        () -> deck.tell(true, -8.0F, 0.6F, 1.94F),
                        () -> deck.tell(true, -5.0F, 0.6F, 5.0F),
                        () -> deck.tell(true, -5.8F, 0.6F, 1.94F),
                        () -> deck.tell(true, -5.0F, -0.2F, 1.94F),
                        () -> deck.tell(false, 0.0F, 0.0F, 0.0F),
                        () ->
                                new DeckPlacePayload(
                                                deck.truck.getId() + 1, true, -5.0F, 0.6F, 1.94F)
                                        .handle(deck.rider),
                        () ->
                                new DeckPlacePayload(deck.truck.getId(), true, -5.0F, 0.6F, 1.94F)
                                        .handle(onFoot));
        int[] next = new int[1];
        helper.startSequence()
                .thenIdle(5)
                .thenExecuteFor(
                        words.size(),
                        () -> {
                            List<DeckRiderPayload> heard = deck.heard();
                            helper.assertTrue(
                                    heard.isEmpty(),
                                    "after word " + next[0] + " the watcher heard " + heard);
                            words.get(next[0]).run();
                            next[0]++;
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertValueEqual(next[0], words.size(), "false words");
                            helper.assertTrue(
                                    deck.heard().isEmpty(), "the watcher heard " + deck.heard());
                            deck.tell(true, -5.0F, 0.6F, 1.94F);
                        })
                .thenExecuteAfter(3, () -> deck.assertHeard(true, -5.0F))
                .thenSucceed();
    }

    /**
     * A truck that drives leaves room for a late client, up to 2 blocks. A place on its bed under
     * the deck is nearer than that to one who stands on the deck, and so is one with his knees in
     * it. Over the deck he can be: he jumps.
     */
    public static void aPlaceInsideTheDeckOfADrivingTruckIsDropped(GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, 64);
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.TRUCK, 14.5, 12.5, -90.0F, 6.0);
        VehicleTestRig.mockDriver(helper, truck);
        Deck deck = new Deck(helper, truck);
        float[] inside = {0.0F, 0.9F, 1.4F};
        int[] next = new int[1];
        helper.startSequence()
                .thenExecuteFor(10, () -> deck.rider.walk(VehicleDeckGameTests.on(truck, PLACE)))
                .thenExecuteFor(
                        inside.length,
                        () -> {
                            deck.rider.walk(VehicleDeckGameTests.on(truck, PLACE));
                            deck.tell(true, -5.0F, 0.6F, inside[next[0]]);
                            next[0]++;
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(
                                    deck.heard().isEmpty(), "the watcher heard " + deck.heard());
                            deck.rider.walk(VehicleDeckGameTests.on(truck, PLACE));
                            deck.tell(true, -5.0F, 0.6F, 1.94F);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            deck.assertHeard(true, -5.0F);
                            deck.watcher.sent().clear();
                            deck.rider.walk(VehicleDeckGameTests.on(truck, PLACE));
                            deck.tell(true, -5.0F, 0.6F, 3.0F);
                        })
                .thenExecuteAfter(2, () -> deck.assertHeard(true, -5.0F))
                .thenSucceed();
    }

    private static boolean isWord(Packet<?> packet) {
        return packet instanceof ClientboundCustomPayloadPacket custom
                && custom.payload() instanceof DeckRiderPayload;
    }

    /** A truck, a player on its deck and one who watches him. */
    private static final class Deck {
        private final GameTestHelper helper;
        private final VehicleEntity truck;
        private final VehicleTestGuest rider;
        private final VehicleTestRig.Connected watcher;

        /** With a parked truck. */
        private Deck(GameTestHelper helper) {
            this(helper, VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, 0.0F));
        }

        private Deck(GameTestHelper helper, VehicleEntity truck) {
            this.helper = helper;
            this.truck = truck;
            rider = VehicleTestGuest.join(helper, VehicleDeckGameTests.on(truck, PLACE));
            watcher = VehicleTestRig.connectedPlayer(helper, WATCHER);
        }

        private void tell(boolean rides, float forward, float left, float up) {
            ServerPlayer sender = rider;
            new DeckPlacePayload(truck.getId(), rides, forward, left, up).handle(sender);
        }

        private List<DeckRiderPayload> heard() {
            return watcher.sentPayloads(DeckRiderPayload.class);
        }

        private void assertHeard(boolean rides, float forward) {
            List<DeckRiderPayload> heard = heard();
            helper.assertValueEqual(heard.size(), 1, "words for the watcher");
            DeckRiderPayload word = heard.getFirst();
            helper.assertValueEqual(word.playerId(), rider.getId(), "the player");
            helper.assertValueEqual(word.vehicleId(), truck.getId(), "the vehicle");
            helper.assertValueEqual(word.rides(), rides, "whether he rides");
            helper.assertTrue(
                    Math.abs(word.forward() - forward) < 0.001F,
                    "he is told to be at " + word.forward());
        }
    }
}
