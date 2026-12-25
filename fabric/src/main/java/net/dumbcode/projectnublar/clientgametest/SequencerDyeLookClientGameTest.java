package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * F1.4 Task 9. A dyed Sequencer at noon, each look from the front and from its north-east corner.
 *
 * <p>{@code f14_t9_undyed_idle_powered}: a powered idle Sequencer with no colour, drawn by the lit
 * idle block model; its dye faces must draw nothing, so it looks as {@code f14_t7_idle_powered}.
 * {@code f14_t9_red_idle_powered}: a player has used a red dye on it. A dyed Sequencer at rest is
 * drawn by its renderer, and only the renderer paints: the roof, the stripes and the trim take the
 * dye (D539), and the screens, the vents, the lights, the "PN" logo and the hazard stripes keep
 * their colours. {@code f14_t9_blue_idle_powered}: a blue dye over the previous colour. {@code
 * f14_t9_blue_idle_unpowered}: no generator and an empty buffer, drawn by the renderer with the
 * dark texture, the dye only a little darker, as the housing (D540); the screens are black. {@code
 * f14_t9_blue_working}: rigged and working beside a Creative Generator, drawn by the renderer with
 * its tint pass and its glow. Each name ends in {@code _front} or {@code _corner}. The other dyes
 * use the same pair of pictures, named {@code f14_t9_<dye>_idle_powered_front} and {@code _corner}.
 * The roof, stripes and trim take the named dye, and the screens, vents, lamps, logo and hazard
 * stripes keep their colours in both views.
 *
 * <p>At each look the test also checks who draws the machine: the block model with no colour, the
 * renderer with one ({@code ANIMATED}), with the lit or the dark texture, after the motion of the
 * screens has ended. It also checks the client's dye cache: it holds the colour of each dye at the
 * master (the client's block entity writes it when the sync arrives), and nothing once the
 * Sequencer is broken (the removed block entity clears it).
 */
public final class SequencerDyeLookClientGameTest implements FabricClientGameTest {
    /** The master cell; the cells reach west, south and up, so the front faces north. */
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** The camera command: in front of the Sequencer, looking at its middle. */
    private static final String FRONT_VIEW =
            "execute anchored eyes run tp @p 4.0 -60 -3.2 facing 4.0 -59.2 1.0";

    /** Where the player stands to use a dye: in front of the master, within reach. */
    private static final String STAND_IN_FRONT = "tp @p 4.5 -60 -3.5";

    /** The camera command: off the Sequencer's north-east corner, a little above it. */
    private static final String CORNER_VIEW =
            "execute anchored eyes run tp @p 7.4 -58.6 -2.6 facing 4.0 -59.4 1.0";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            // The Sequencer and a Creative Generator east of it: an idle Sequencer with power.
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            Fixture.waitForMachine(context, MASTER.east(), BlockInit.CREATIVE_GENERATOR.get());
            waitForIdleLook(fixture, true, null);
            requireCachedColour(context, null);
            captureBothViews(fixture, "f14_t9_undyed_idle_powered");

            for (DyeColor colour : DyeColor.values()) {
                dye(fixture, colour);
                waitForIdleLook(fixture, true, colour);
                requireCachedColour(context, colour);
                captureBothViews(fixture, "f14_t9_" + colour.getName() + "_idle_powered");
            }

            dye(fixture, DyeColor.BLUE);
            waitForIdleLook(fixture, true, DyeColor.BLUE);
            requireCachedColour(context, DyeColor.BLUE);

            world.getServer()
                    .runOnServer(server -> {
                        server.overworld()
                                .setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                        sequencer(server.overworld()).getEnergyStorage().setEnergy(0);
                    });
            waitForIdleLook(fixture, false, DyeColor.BLUE);
            requireCachedColour(context, DyeColor.BLUE);
            captureBothViews(fixture, "f14_t9_blue_idle_unpowered");

            world.getServer()
                    .runOnServer(server -> {
                        server.overworld()
                                .setBlockAndUpdate(
                                        MASTER.east(),
                                        BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                    });
            SequencerPlayer.beginRiggedSynthesis(world, MASTER);
            Fixture.waitForMachine(context, MASTER.east(), BlockInit.CREATIVE_GENERATOR.get());
            context.waitFor(client ->
                    client.level.getBlockEntity(MASTER) instanceof SequencerBlockEntity sequencer
                            && sequencer.isActive()
                            && sequencer.isPowered()
                            && !sequencer.isDark()
                            && sequencer.dye().body() == DyeColor.BLUE
                            && sequencer.getBlockState().getValue(MachineBlock.ANIMATED));
            requireCachedColour(context, DyeColor.BLUE);
            captureBothViews(fixture, "f14_t9_blue_working");

            world.getServer().runOnServer(server -> server.overworld().destroyBlock(MASTER, false));
            context.waitFor(client -> client.level.getBlockEntity(MASTER) == null);
            requireCachedColour(context, null);
        }
    }

    /** Checks that the client's dye cache holds the colour at the master, or nothing for null. */
    private static void requireCachedColour(
            ClientGameTestContext context, @Nullable DyeColor colour) {
        DyeColor cached =
                context.computeOnClient(client -> MachineDyeCache.client().dye(MASTER).body());
        require(
                cached == colour,
                "The client's dye cache holds " + cached + " at the master, not " + colour);
    }

    /**
     * Uses one dye of the colour on the master's front face from in front of the Sequencer, as the
     * client sends a right-click (the client's {@code useItemOn}; a ray from the eyes meets another
     * cell of the machine first), then empties the hand so the pictures show no item.
     */
    private static void dye(Fixture fixture, DyeColor colour) {
        fixture.hold(new ItemStack(Items.DYE.pick(colour)));
        fixture.command(STAND_IN_FRONT);
        fixture.world.getConnection().waitForClientboundPackets();
        fixture.use(MASTER, Direction.NORTH);
        fixture.hold(ItemStack.EMPTY);
    }

    /**
     * Waits until the server and the client show the idle Sequencer with the given power look and
     * colour, drawn by its block model with no colour and by its renderer with one, and the changed
     * chunk is drawn again.
     */
    private static void waitForIdleLook(
            Fixture fixture, boolean powered, @Nullable DyeColor colour) {
        fixture.world
                .getServer()
                .waitFor(server -> showsIdleLook(server.overworld(), powered, colour));
        fixture.context.waitFor(client -> showsIdleLook(client.level, powered, colour));
        fixture.world.getConnection().waitForChunksRender();
        fixture.context.runOnClient(client ->
                require(
                        MachineAssemblyClientGameTest.isLit(client, MASTER) == powered,
                        "The Sequencer with the colour "
                                + colour
                                + " does not draw its "
                                + (powered ? "lit" : "dark")
                                + " look"));
    }

    private static boolean showsIdleLook(
            Level level, boolean powered, @Nullable DyeColor colour) {
        return level.getBlockEntity(MASTER) instanceof SequencerBlockEntity sequencer
                && sequencer.getBlockState().getValue(MachineBlock.ANIMATED) == (colour != null)
                && !ScreenTimes.inPowerMotion(
                        powered, sequencer.powerFlipGameTime(), level.getGameTime())
                && sequencer.isPowered() == powered
                && !sequencer.isDark()
                && sequencer.dye().body() == colour;
    }

    /** Takes one picture from the front and one from the north-east corner. */
    private static void captureBothViews(Fixture fixture, String name) {
        captureFrom(fixture, FRONT_VIEW, name + "_front");
        captureFrom(fixture, CORNER_VIEW, name + "_corner");
    }

    private static void captureFrom(Fixture fixture, String view, String screenshot) {
        fixture.command(view);
        fixture.world.getConnection().waitForClientboundPackets();
        fixture.world.getConnection().waitForChunksRender();
        fixture.context.waitTicks(2);
        fixture.context.runOnClient(client -> client.gui.toastManager().clear());
        ClientGameTestScreenshots.capture(fixture.context, screenshot);
    }

    private static SequencerBlockEntity sequencer(BlockGetter level) {
        BlockEntity blockEntity = level.getBlockEntity(MASTER);
        require(blockEntity instanceof SequencerBlockEntity, "Missing the Sequencer at " + MASTER);
        return (SequencerBlockEntity) blockEntity;
    }
}
