package net.dumbcode.projectnublar.gametest.vehicle;

import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.allDropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.dropped;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.player;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.reload;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleBuildGameTests.withEntityDrops;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.BETWEEN_KEYS;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.LOG;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.MIDDLE;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.NORTH_SIDE;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.SOFT_TOP;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.SOUTH;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.assertHookedOn;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.jeepWithDriver;
import static net.dumbcode.projectnublar.gametest.vehicle.VehicleWinchGameTests.press;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The GameTests of the car radio and the soft top key (F4.3). The winch has a class of its own. */
public final class VehicleExtrasGameTests {
    private static final Vec3 BESIDE = new Vec3(18.5, 1.0, 12.5);

    private static final int OPEN = 3;

    /** The sections of the truck up to this one are its cab, and the deck begins with the next. */
    private static final int LAST_CAB_SECTION = 3;

    /** The middle of the piece that both of them cover, in blocks ahead of the truck's place. */
    private static final double BORDER_FORWARD = -1.89;

    /** The test song: half a second, and the pause of one second that vanilla adds. */
    private static final int SONG_TICKS = 30;

    private VehicleExtrasGameTests() {
        throw new AssertionError("No instances");
    }

    // ---- The radio ----

    public static void aDiscGoesInAndASecondDiscOfTheSameKindStartsTheSongAgain(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player player = player(helper, BESIDE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        click(player, jeep);
        helper.assertTrue(player.getVehicle() == null, "he got in with the disc");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the disc is still in his hand");
        helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "the disc is not in");
        helper.assertTrue(jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
        helper.assertValueEqual(jeep.radioStart(), (byte) 1, "the starts of the radio");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        click(player, jeep);
        helper.assertValueEqual(jeep.radioStart(), (byte) 2, "the starts of the radio");
        helper.assertValueEqual(jeep.disc().getCount(), 1, "discs in the radio");
        helper.assertValueEqual(
                player.getInventory().countItem(Items.MUSIC_DISC_CAT), 1, "discs that he has");

        // The first disc is in his hand again, so he puts it away.
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_BLOCKS));
        click(player, jeep);
        helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_BLOCKS), "the other disc is not in");
        helper.assertValueEqual(
                player.getInventory().countItem(Items.MUSIC_DISC_CAT), 1, "discs that he has");
        helper.succeed();
    }

    public static void atTheEndOfTheSongTheRadioBitGoesOffAndTheDiscStays(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player player = player(helper, BESIDE);
        helper.startSequence()
                .thenExecute(() -> putIn(player, jeep, shortDisc()))
                .thenExecuteAfter(
                        SONG_TICKS - 5,
                        () ->
                                helper.assertTrue(
                                        jeep.flag(VehicleEntity.RADIO_ON),
                                        "the song ended too early"))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertFalse(
                                    jeep.flag(VehicleEntity.RADIO_ON), "the song never ends");
                            helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "no disc");
                        })
                .thenExecute(() -> takeShortDiscAway(helper, player, jeep))
                .thenSucceed();
    }

    public static void aPlayerWhoStartsToTrackDuringTheSongGetsTheBitOn(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        VehicleTestRig.Connected[] newcomer = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () ->
                                newcomer[0] =
                                        VehicleTestRig.connectedPlayer(
                                                helper, new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> assertSees(helper, newcomer[0], jeep))
                .thenExecute(() ->
                        helper.assertTrue(
                                hearsRadio(newcomer[0], jeep),
                                "he does not know that the radio plays"))
                .thenSucceed();
    }

    public static void aPlayerWhoStartsToTrackAfterTheEndGetsTheBitOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player player = player(helper, BESIDE);
        putIn(player, jeep, shortDisc());
        VehicleTestRig.Connected[] newcomer = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SONG_TICKS + 5,
                        () ->
                                newcomer[0] =
                                        VehicleTestRig.connectedPlayer(
                                                helper, new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> assertSees(helper, newcomer[0], jeep))
                .thenExecute(() ->
                        helper.assertFalse(
                                hearsRadio(newcomer[0], jeep),
                                "the song starts for him after its end"))
                .thenExecute(() -> takeShortDiscAway(helper, player, jeep))
                .thenSucceed();
    }

    // ---- The disc and the goods of a truck (D1203) ----

    public static void sneakAndAnEmptyHandOnTheCabTakeTheDiscOut(GameTestHelper helper) {
        VehicleEntity truck = truckWithDisc(helper);
        for (Entity clicked : new Entity[] {truck.section(LAST_CAB_SECTION), truck}) {
            ServerPlayer player = sneaking(helper);
            clickBehindTheCab(player, truck, clicked);
            helper.assertTrue(
                    player.getMainHandItem().is(Items.MUSIC_DISC_CAT), "no disc in his hand");
            helper.assertTrue(truck.disc().isEmpty(), "the disc is still in");
            helper.assertFalse(truck.flag(VehicleEntity.RADIO_ON), "the radio plays on");
            assertGoodsAreOpen(helper, player, false);
            putIn(player, truck, new ItemStack(Items.MUSIC_DISC_CAT));
        }
        helper.succeed();
    }

    public static void sneakAndAnEmptyHandOnTheDeckOpenTheStorageAndTheDiscStays(
            GameTestHelper helper) {
        VehicleEntity truck = truckWithDisc(helper);
        int last = truck.spec().sections().size() - 1;
        for (int index : new int[] {LAST_CAB_SECTION + 1, last}) {
            ServerPlayer player = sneaking(helper);
            clickBehindTheCab(player, truck, truck.section(index));
            assertGoodsAreOpen(helper, player, true);
            player.closeContainer();
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the disc is in his hand");
            helper.assertTrue(truck.disc().is(Items.MUSIC_DISC_CAT), "the disc is out");
            helper.assertTrue(truck.flag(VehicleEntity.RADIO_ON), "the radio is off");
        }
        helper.succeed();
    }

    public static void onTheCabWithNoDiscTheStorageOpens(GameTestHelper helper) {
        VehicleEntity truck = truck(helper);
        ServerPlayer player = sneaking(helper);
        clickBehindTheCab(player, truck, truck.section(LAST_CAB_SECTION));
        assertGoodsAreOpen(helper, player, true);
        player.closeContainer();
        helper.succeed();
    }

    public static void aDiscInTheHandGoesInFromTheDeck(GameTestHelper helper) {
        VehicleEntity truck = truck(helper);
        ServerPlayer player = sneaking(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        clickBehindTheCab(player, truck, truck.section(LAST_CAB_SECTION + 1));
        helper.assertTrue(truck.disc().is(Items.MUSIC_DISC_CAT), "the disc is not in");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the disc is still in his hand");
        assertGoodsAreOpen(helper, player, false);
        helper.succeed();
    }

    public static void sneakWithAWrenchOnTheDeckStillTakesAPartOff(GameTestHelper helper) {
        VehicleEntity truck = truck(helper);
        ServerPlayer player = sneaking(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleInit.WRENCH.get()));
        clickBehindTheCab(player, truck, truck.section(LAST_CAB_SECTION + 1));
        int lastDoor = truck.spec().doorBit(false);
        helper.assertFalse(truck.hasPart(lastDoor), "the last door is still on");
        assertGoodsAreOpen(helper, player, false);
        helper.succeed();
    }

    private static VehicleEntity truck(GameTestHelper helper) {
        return VehicleTestRig.built(
                helper, VehicleKind.TRUCK, VehicleBuildGameTests.TRUCK_PLACE, SOUTH);
    }

    private static VehicleEntity truckWithDisc(GameTestHelper helper) {
        VehicleEntity truck = truck(helper);
        putIn(player(helper, BESIDE), truck, new ItemStack(Items.MUSIC_DISC_CAT));
        return truck;
    }

    /** A player whose screens open, with an empty hand. */
    private static ServerPlayer sneaking(GameTestHelper helper) {
        ServerPlayer player = VehicleTestRig.connectedPlayer(helper, MIDDLE).player();
        player.setPos(helper.absoluteVec(BESIDE));
        player.setShiftKeyDown(true);
        return player;
    }

    /**
     * Clicks where the last sections of the cab and the first ones of the deck lie over each other,
     * so that only the clicked one tells the two apart; a section farther back in its middle.
     */
    private static void clickBehindTheCab(Player player, VehicleEntity truck, Entity clicked) {
        Vec3 border =
                truck.position()
                        .add(
                                VehicleSpec.offsetX(BORDER_FORWARD, 0.0, SOUTH),
                                1.0,
                                VehicleSpec.offsetZ(BORDER_FORWARD, 0.0, SOUTH))
                        .subtract(clicked.position());
        boolean isAtTheBorder = Math.abs(border.z) <= clicked.getBbWidth() / 2.0;
        player.interactOn(
                clicked,
                InteractionHand.MAIN_HAND,
                isAtTheBorder ? border : new Vec3(0.0, 1.0, 0.0));
    }

    private static void assertGoodsAreOpen(
            GameTestHelper helper, ServerPlayer player, boolean areOpen) {
        helper.assertTrue(
                (player.containerMenu != player.inventoryMenu) == areOpen,
                areOpen ? "the goods stay shut" : "the goods opened");
    }

    /** Five hits, and {@code /kill}; each with the game rule for entity drops off. */
    public static void aBrokenJeepDropsItsDisc(GameTestHelper helper) {
        VehicleEntity hit = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleEntity killed =
                VehicleTestRig.built(helper, VehicleKind.JEEP, new BlockPos(5, 1, 5), SOUTH);
        Player player = player(helper, BESIDE);
        putIn(player, hit, new ItemStack(Items.MUSIC_DISC_CAT));
        putIn(player, killed, new ItemStack(Items.MUSIC_DISC_BLOCKS));
        VehicleSectionEntity section = hit.section(0);
        helper.startSequence()
                .thenExecuteAfter(1, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(2, () -> player.attack(section))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(allDropped(helper), 0, "drops too early");
                            withEntityDrops(helper, false, () -> player.attack(section));
                            helper.assertTrue(hit.isRemoved(), "five hits did not break it");
                            helper.assertValueEqual(
                                    dropped(helper, Items.MUSIC_DISC_CAT), 1, "discs");
                            withEntityDrops(helper, false, () -> killed.kill(helper.getLevel()));
                            helper.assertValueEqual(
                                    dropped(helper, Items.MUSIC_DISC_BLOCKS), 1, "discs");
                            helper.assertValueEqual(allDropped(helper), 2, "all drops");
                        })
                .thenSucceed();
    }

    public static void afterAReloadTheDiscIsInAndTheRadioIsOff(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        helper.assertTrue(jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
        VehicleEntity loaded = reload(helper, jeep);
        helper.assertTrue(loaded.disc().is(Items.MUSIC_DISC_CAT), "the disc is gone");
        helper.assertFalse(loaded.flag(VehicleEntity.RADIO_ON), "the radio plays after a reload");
        helper.succeed();
    }

    /** As an End gateway: the vehicle stays the same one, and the log is still in its reach. */
    public static void aPortalInsideOneLevelStopsTheMusicAndLetsTheHookGo(GameTestHelper helper) {
        VehicleEntity jeep = jeepWithDriver(helper, NORTH_SIDE);
        helper.setBlock(LOG, Blocks.OAK_LOG);
        putIn(player(helper, BESIDE), jeep, new ItemStack(Items.MUSIC_DISC_CAT));
        Vec3 to = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(17, 1, 7)));
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            press(jeep, VehicleActionPayload.WINCH);
                            assertHookedOn(helper, jeep, LOG);
                            helper.assertTrue(
                                    jeep.flag(VehicleEntity.RADIO_ON), "the radio is off");
                            jeep.setAsInsidePortal(
                                    new PortalExit.PortalTo(helper.getLevel(), to),
                                    jeep.blockPosition());
                        })
                .thenWaitUntil(() -> VehiclePortalGameTests.assertPlace(helper, jeep, to))
                .thenExecute(() -> {
                    helper.assertFalse(jeep.flag(VehicleEntity.RADIO_ON), "the music goes on");
                    helper.assertTrue(jeep.disc().is(Items.MUSIC_DISC_CAT), "the disc is gone");
                    helper.assertFalse(VehicleWinch.isHooked(jeep), "it holds on to the log");
                })
                .thenSucceed();
    }

    // ---- The soft top ----

    public static void theRoofKeyClosesAnOpenJeepAndOpensItToTheOpenFormAgain(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        jeep.setVariation(OPEN);
        helper.startSequence()
                .thenExecute(() -> {
                    press(jeep, VehicleActionPayload.ROOF);
                    helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
                })
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            press(jeep, VehicleActionPayload.ROOF);
                            helper.assertValueEqual(jeep.variation(), OPEN, "the roof");
                            jeep.setVariation(1);
                        })
                .thenExecuteAfter(BETWEEN_KEYS, () -> press(jeep, VehicleActionPayload.ROOF))
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
                            press(jeep, VehicleActionPayload.ROOF);
                            helper.assertValueEqual(jeep.variation(), 1, "the roll bar");
                        })
                .thenSucceed();
    }

    /** The open form after a new Jeep is the one with no roll bar, so this one must be saved. */
    public static void theOldFormOfTheRoofStaysAfterAReload(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        jeep.setVariation(1);
        press(jeep, VehicleActionPayload.ROOF);
        helper.assertValueEqual(jeep.variation(), SOFT_TOP, "the roof");
        driver.stopRiding();
        VehicleEntity loaded = reload(helper, jeep);
        VehicleTestRig.mockDriver(helper, loaded);
        press(loaded, VehicleActionPayload.ROOF);
        helper.assertValueEqual(loaded.variation(), 1, "the roll bar");
        helper.succeed();
    }

    /** A block is 2 blocks above the ground over the rear seat. */
    public static void theRoofStaysOpenUnderALowCeiling(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        VehicleTestRig.mockDriver(helper, jeep);
        helper.setBlock(new BlockPos(12, 3, 11), Blocks.STONE);
        press(jeep, VehicleActionPayload.ROOF);
        helper.assertValueEqual(jeep.variation(), 1, "the roof");
        helper.succeed();
    }

    public static void theRoofKeyDoesNothingOnATruck(GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, new BlockPos(12, 1, 14), SOUTH);
        VehicleTestRig.mockDriver(helper, truck);
        press(truck, VehicleActionPayload.ROOF);
        helper.assertValueEqual(truck.variation(), 1, "the form of the truck");
        helper.succeed();
    }

    public static void aClosedSoftTopStopsABite(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, SOUTH);
        Player driver = VehicleTestRig.mockDriver(helper, jeep);
        Mob rex =
                helper.spawn(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(12, 1, 20),
                        EntitySpawnReason.COMMAND);
        rex.setNoAi(true);
        press(jeep, VehicleActionPayload.ROOF);
        rex.doHurtTarget(helper.getLevel(), driver);
        helper.assertValueEqual(driver.getHealth(), 20.0F, "his health under the roof");
        helper.startSequence()
                .thenExecuteAfter(
                        BETWEEN_KEYS,
                        () -> {
                            press(jeep, VehicleActionPayload.ROOF);
                            rex.doHurtTarget(helper.getLevel(), driver);
                            helper.assertTrue(driver.getHealth() < 20.0F, "the bite hurts nobody");
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    private static void click(Player player, VehicleEntity vehicle) {
        player.interactOn(vehicle, InteractionHand.MAIN_HAND, new Vec3(0.0, 1.0, 0.0));
    }

    private static void putIn(Player player, VehicleEntity vehicle, ItemStack disc) {
        player.setItemInHand(InteractionHand.MAIN_HAND, disc);
        click(player, vehicle);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /**
     * A disc with a song of half a second. No registry knows the song, so the game cannot save the
     * disc: a test that uses it ends with {@link #takeShortDiscAway}.
     */
    private static ItemStack shortDisc() {
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_CAT);
        JukeboxSong song =
                new JukeboxSong(
                        SoundEvents.NOTE_BLOCK_BELL, Component.literal("A short song"), 0.5F, 1);
        disc.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(Holder.direct(song)));
        return disc;
    }

    /**
     * Takes the disc of {@link #shortDisc} out of the world. The game clears the place of a test
     * later: the disc would then drop, and the log would show an error when its chunk is saved.
     */
    private static void takeShortDiscAway(
            GameTestHelper helper, Player player, VehicleEntity vehicle) {
        player.setShiftKeyDown(true);
        click(player, vehicle);
        player.setShiftKeyDown(false);
        helper.assertTrue(vehicle.disc().isEmpty(), "the disc is still in");
    }

    private static void assertSees(
            GameTestHelper helper, VehicleTestRig.Connected player, VehicleEntity vehicle) {
        helper.assertTrue(
                player.sent().stream()
                        .anyMatch(packet ->
                                packet instanceof ClientboundAddEntityPacket add
                                        && add.getId() == vehicle.getId()),
                "he does not see the vehicle yet");
    }

    /** Returns whether a player was told that the radio plays. No other value has this bit. */
    private static boolean hearsRadio(VehicleTestRig.Connected player, VehicleEntity vehicle) {
        return player.sent().stream()
                .anyMatch(packet ->
                        packet instanceof ClientboundSetEntityDataPacket data
                                && data.id() == vehicle.getId()
                                && data.packedItems().stream()
                                        .anyMatch(item ->
                                                item.value() instanceof Integer bits
                                                        && (bits & VehicleEntity.RADIO_ON) != 0));
    }
}
